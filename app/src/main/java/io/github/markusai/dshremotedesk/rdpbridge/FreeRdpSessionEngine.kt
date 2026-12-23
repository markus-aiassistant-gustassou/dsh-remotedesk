package io.github.markusai.dshremotedesk.rdpbridge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.system.Os
import android.util.Log
import androidx.core.content.ContextCompat
import com.freerdp.freerdpcore.application.GlobalApp
import com.freerdp.freerdpcore.application.SessionState
import com.freerdp.freerdpcore.services.LibFreeRDP
import io.github.markusai.dshremotedesk.model.ConnectionProfile
import io.github.markusai.dshremotedesk.model.SessionSizePolicy
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ponte entre as nossas telas e a biblioteca aberta FreeRDP.
 *
 * A conexão do motor é bloqueante, então ela roda em rotina dedicada. Os
 * eventos da biblioteca chegam nas rotinas dela e são traduzidos para o
 * estado único que as telas observam.
 */
class FreeRdpSessionEngine(context: Context) : RemoteSessionEngine,
    LibFreeRDP.EventListener,
    LibFreeRDP.UIEventListener {

    private val appContext: Context = context.applicationContext
    private val mutableState = MutableStateFlow(SessionUiState())
    private val mutableBitmap = MutableStateFlow<Bitmap?>(null)
    private val mutableCertPrompt = MutableStateFlow<CertificatePrompt?>(null)

    override val state: StateFlow<SessionUiState> = mutableState.asStateFlow()
    override val frameBitmap: StateFlow<Bitmap?> = mutableBitmap.asStateFlow()
    override val certificatePrompt: StateFlow<CertificatePrompt?> = mutableCertPrompt.asStateFlow()

    private val instance = AtomicLong(0L)
    // Trava do ciclo de vida: tomada no connect() e liberada so depois do
    // freeSession na thread de conexao. Sem ela, duas chamadas rapidas de
    // connect() passam pela checagem de instance ainda zerada.
    private val sessionActive = AtomicBoolean(false)
    private val terminalLatch = AtomicReference<CountDownLatch?>(null)
    private val userDisconnecting = AtomicBoolean(false)
    internal val bitmapLock = Object()
    private val certLock = Object()
    private val mainHandler = Handler(Looper.getMainLooper())
    // Fila unica de entrada: LibFreeRDP.send* pode bloquear na thread
    // principal se a rede oscilar, e a ordem dos eventos precisa valer.
    private val inputExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "dsh-remotedesk-input").apply { isDaemon = true }
    }
    private val certPrefs = appContext.getSharedPreferences(CERT_PREFS, Context.MODE_PRIVATE)

    @Volatile private var sessionState: SessionState? = null
    @Volatile private var connectThread: Thread? = null
    @Volatile private var clipboardEnabled: Boolean = true
    @Volatile private var lastRemoteClipboard: String? = null
    @Volatile private var currentPassword: String = ""
    @Volatile private var currentProfile: ConnectionProfile? = null
    private var certAccepted: Boolean? = null

    @Volatile var onFrameUpdated: ((Int, Int, Int, Int) -> Unit)? = null

    @Volatile var onCursorUpdated: (() -> Unit)? = null
    @Volatile private var certRejected = false
    @Volatile var useAvc420: Boolean = false
    private val cursorLock = Object()
    private var cursorBitmap: Bitmap? = null
    private var cursorHotX = 0
    private var cursorHotY = 0
    private var cursorVisible = true
    private var cursorIsDefault = true

    fun cursorSnapshot(): RemoteCursor = synchronized(cursorLock) {
        RemoteCursor(cursorBitmap, cursorHotX, cursorHotY, cursorVisible, cursorIsDefault)
    }

    init {
        prepareNativeHome()
        LibFreeRDP.setEventListener(this)
    }

    private fun prepareNativeHome() {
        val configHome = File(appContext.filesDir, ".config").apply { mkdirs() }
        File(configHome, "freerdp").mkdirs()
        File(configHome, "FreeRDP").mkdirs()
        runCatching {
            Os.setenv("HOME", appContext.filesDir.absolutePath, true)
            Os.setenv("XDG_CONFIG_HOME", configHome.absolutePath, true)
        }
    }

    override fun connect(
        profile: ConnectionProfile,
        plaintextPassword: String,
        initialWidth: Int,
        initialHeight: Int,
    ): Boolean {
        if (!sessionActive.compareAndSet(false, true)) return false
        certRejected = false
        currentProfile = profile
        currentPassword = plaintextPassword
        clipboardEnabled = profile.clipboardEnabled
        userDisconnecting.set(false)
        mutableState.value = SessionUiState(
            status = SessionStatus.CONNECTING,
            profileId = profile.id,
        )
        val latch = CountDownLatch(1)
        terminalLatch.set(latch)
        val thread = Thread(
            {
                var inst = 0L
                try {
                    val uri = buildUri(profile, plaintextPassword, initialWidth, initialHeight)
                    if (!userDisconnecting.get()) {
                        val session = GlobalApp.createSession(uri, appContext)
                        sessionState = session
                        inst = session.instance
                        instance.set(inst)
                        if (userDisconnecting.get()) {
                            runCatching { LibFreeRDP.cancelConnection(inst) }
                        }
                        session.setUIEventListener(this)
                        val parsed = LibFreeRDP.setConnectionInfo(appContext, inst, uri)
                        Log.i(
                            LOG_TAG,
                            "parse=$parsed authority=${uri.authority} size=${uri.getQueryParameter("size")} params=${uri.queryParameterNames}",
                        )
                        val connected = LibFreeRDP.connect(inst)
                        Log.i(LOG_TAG, "connect=$connected")
                        if (connected) {
                            latch.await()
                        } else {
                            latch.countDown()
                        }
                    } else {
                        Log.i(LOG_TAG, "connect aborted before start")
                        latch.countDown()
                    }
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "connect failed", e)
                    if (!userDisconnecting.get()) {
                        classifyAndPublish(profile, inst)
                    }
                } finally {
                    latch.countDown()
                    terminalLatch.compareAndSet(latch, null)
                    if (inst != 0L) {
                        GlobalApp.freeSession(inst)
                        instance.set(0L)
                    }
                    sessionActive.set(false)
                    sessionState = null
                    currentPassword = ""
                }
            },
            "dsh-remotedesk-rdp",
        )
        connectThread = thread
        try {
            thread.start()
        } catch (e: Exception) {
            sessionActive.set(false)
            return false
        }
        return true
    }

    private fun classifyAndPublish(profile: ConnectionProfile, inst: Long) {
        logNativeLastError(inst)
        val reachable = tcpReachable(profile.host, profile.port)
        if (userDisconnecting.get()) return
        if (instance.get() != 0L && inst != instance.get()) return
        mutableState.value = SessionUiState(
            status = SessionStatus.FAILED,
            error = SessionErrorClassifier.classifyFailure(certRejected, reachable),
            profileId = profile.id,
        )
    }

    private fun tcpReachable(host: String, port: Int): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), TCP_PROBE_TIMEOUT_MS)
            true
        }
    }.getOrDefault(false)

    private fun logNativeLastError(inst: Long) {
        if (inst == 0L) return
        runCatching {
            val method = LibFreeRDP::class.java.getDeclaredMethod(
                "freerdp_get_last_error_string",
                Long::class.javaPrimitiveType,
            )
            method.isAccessible = true
            val text = method.invoke(null, inst) as? String
            if (!text.isNullOrBlank()) Log.i(LOG_TAG, "native error: $text")
        }
    }

    override fun disconnect() {
        userDisconnecting.set(true)
        // Acorda a thread nativa presa no dialogo de certificado: sem
        // isso ela esperaria o timeout de 120s mesmo com a sessao cancelada.
        respondToCertificate(false)
        val inst = instance.get()
        if (inst != 0L) {
            try {
                LibFreeRDP.cancelConnection(inst)
            } catch (e: Exception) {
                // A rotina de conexão relata o estado final.
            }
        }
        mutableState.value = SessionUiState(
            status = SessionStatus.DISCONNECTED,
            profileId = currentProfile?.id,
        )
    }

    override fun close() {
        disconnect()
        LibFreeRDP.setEventListener(null)
        inputExecutor.shutdownNow()
    }

    private fun enqueueInput(inst: Long, action: (Long) -> Unit) {
        try {
            inputExecutor.execute {
                // A sessao pode ter sido liberada entre o enqueue e a
                // execucao: o ponteiro so vale se ainda for o corrente.
                if (inst != 0L && instance.get() == inst) {
                    action(inst)
                }
            }
        } catch (e: Exception) {
            // Executor encerrado no close(): evento descartado.
        }
    }

    override fun sendPointer(x: Int, y: Int, action: PointerAction) {
        val inst = instance.get()
        if (inst == 0L) return
        val flags = when (action) {
            PointerAction.MOVE -> PTR_MOVE
            PointerAction.LEFT_DOWN -> PTR_LEFT or PTR_DOWN
            PointerAction.LEFT_UP -> PTR_LEFT
            PointerAction.RIGHT_DOWN -> PTR_RIGHT or PTR_DOWN
            PointerAction.RIGHT_UP -> PTR_RIGHT
            PointerAction.MIDDLE_DOWN -> PTR_MIDDLE or PTR_DOWN
            PointerAction.MIDDLE_UP -> PTR_MIDDLE
            PointerAction.SCROLL_UP -> PTR_WHEEL or WHEEL_NOTCH
            PointerAction.SCROLL_DOWN -> PTR_WHEEL or PTR_WHEEL_NEGATIVE or (255 - WHEEL_NOTCH + 1)
        }
        enqueueInput(inst) { LibFreeRDP.sendCursorEvent(it, x.coerceAtLeast(0), y.coerceAtLeast(0), flags) }
    }

    override fun sendKey(keyCode: Int, down: Boolean) {
        val inst = instance.get()
        if (inst == 0L) return
        enqueueInput(inst) { LibFreeRDP.sendKeyEvent(it, keyCode, down) }
    }

    override fun sendText(text: String) {
        val inst = instance.get()
        if (inst == 0L || text.isEmpty()) return
        enqueueInput(inst) { active ->
            for (char in text) {
                LibFreeRDP.sendUnicodeKeyEvent(active, char.code, true)
                LibFreeRDP.sendUnicodeKeyEvent(active, char.code, false)
            }
        }
    }

    override fun sendClipboardText(text: String) {
        val inst = instance.get()
        if (inst == 0L || !clipboardEnabled) return
        if (text == lastRemoteClipboard) return
        enqueueInput(inst) { LibFreeRDP.sendClipboardData(it, text) }
    }

    override fun respondToCertificate(accepted: Boolean) {
        synchronized(certLock) {
            certAccepted = accepted
            certLock.notifyAll()
        }
    }

    override fun resize(width: Int, height: Int) {
        val inst = instance.get()
        if (inst == 0L || width <= 0 || height <= 0) return
        enqueueInput(inst) { LibFreeRDP.sendMonitorLayout(it, width, height) }
    }

    // Eventos gerais da biblioteca.

    override fun OnPreConnect(instance: Long) = Unit

    override fun OnConnectionSuccess(instance: Long) {
        if (instance == this.instance.get()) {
            mutableState.value = SessionUiState(
                status = SessionStatus.CONNECTED,
                profileId = currentProfile?.id,
            )
        }
    }

    override fun OnConnectionFailure(instance: Long) {
        val profile = currentProfile
        if (instance == this.instance.get()) {
            if (!userDisconnecting.get()) {
                // Sincrono, nesta thread, antes do countDown: o erro nativo
                // e lido enquanto a sessao ainda existe. A thread de probe
                // antiga lia o ponteiro depois do freeSession.
                if (profile != null) {
                    classifyAndPublish(profile, instance)
                } else {
                    mutableState.value = SessionUiState(
                        status = SessionStatus.FAILED,
                        error = SessionError.UNKNOWN,
                        profileId = null,
                    )
                }
            }
            terminalLatch.get()?.countDown()
        }
    }

    override fun OnDisconnecting(instance: Long) = Unit

    override fun OnDisconnected(instance: Long) {
        if (instance == this.instance.get()) {
            mutableState.value = SessionUiState(
                status = SessionStatus.DISCONNECTED,
                profileId = currentProfile?.id,
            )
            terminalLatch.get()?.countDown()
        }
    }

    // Eventos de interface chamados pela biblioteca.

    override fun OnSettingsChanged(width: Int, height: Int, bpp: Int) {
        ensureBitmap(width, height, bpp)
    }

    override fun OnReconnecting() {
        mutableState.value = SessionUiState(
            status = SessionStatus.CONNECTING,
            profileId = currentProfile?.id,
        )
    }

    override fun OnAuthenticate(
        username: StringBuilder,
        domain: StringBuilder,
        password: StringBuilder,
    ): Boolean {
        val profile = currentProfile ?: return false
        if (username.isEmpty()) username.append(profile.username)
        if (domain.isEmpty()) domain.append(profile.domain)
        if (password.isEmpty()) password.append(currentPassword)
        return true
    }

    override fun OnGatewayAuthenticate(
        username: StringBuilder,
        domain: StringBuilder,
        password: StringBuilder,
    ): Boolean = OnAuthenticate(username, domain, password)

    override fun OnVerifiyCertificateEx(
        host: String,
        port: Long,
        commonName: String,
        subject: String,
        issuer: String,
        fingerprint: String,
        flags: Long,
    ): Int = handleCertificate(
        CertificatePrompt(host, port, commonName, subject, issuer, fingerprint),
    )

    override fun OnVerifyChangedCertificateEx(
        host: String,
        port: Long,
        commonName: String,
        subject: String,
        issuer: String,
        fingerprint: String,
        oldSubject: String,
        oldIssuer: String,
        oldFingerprint: String,
        flags: Long,
    ): Int = handleCertificate(
        CertificatePrompt(
            host = host,
            port = port,
            commonName = commonName,
            subject = subject,
            issuer = issuer,
            fingerprint = fingerprint,
            changed = true,
            oldFingerprint = oldFingerprint,
        ),
    )

    override fun OnExperimentalFeature(feature: Int): Boolean = true

    override fun OnGraphicsUpdate(x: Int, y: Int, width: Int, height: Int) {
        val inst = instance.get()
        if (inst == 0L) return
        var updated = false
        synchronized(bitmapLock) {
            val bitmap = mutableBitmap.value ?: return
            updated = LibFreeRDP.updateGraphics(inst, bitmap, x, y, width, height)
        }
        if (updated) {
            onFrameUpdated?.invoke(x, y, width, height)
        }
    }

    override fun OnGraphicsResize(width: Int, height: Int, bpp: Int) {
        ensureBitmap(width, height, bpp)
    }

    override fun OnRemoteClipboardChanged(data: String) {
        if (!clipboardEnabled) return
        lastRemoteClipboard = data
        // Este callback roda na thread nativa do FreeRDP; a escrita na
        // area de transferencia precisa acontecer na thread principal.
        mainHandler.post {
            val manager = appContext.getSystemService(ClipboardManager::class.java) ?: return@post
            manager.setPrimaryClip(ClipData.newPlainText("dsh-remotedesk", data))
        }
    }

    override fun OnRemoteClipboardHtmlChanged(text: String, html: String) = Unit

    override fun OnRemoteClipboardImageChanged(data: ByteArray) = Unit

    override fun OnPointerSet(pixels: IntArray, width: Int, height: Int, hotX: Int, hotY: Int) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        synchronized(cursorLock) {
            cursorBitmap = bitmap
            cursorHotX = hotX
            cursorHotY = hotY
            cursorVisible = true
            cursorIsDefault = false
        }
        onCursorUpdated?.invoke()
    }

    override fun OnPointerSetNull() {
        synchronized(cursorLock) {
            cursorVisible = false
        }
        onCursorUpdated?.invoke()
    }

    override fun OnPointerSetDefault() {
        synchronized(cursorLock) {
            cursorBitmap = null
            cursorVisible = true
            cursorIsDefault = true
        }
        onCursorUpdated?.invoke()
    }

    override fun OnRailWindowUpdate(windowId: Long, width: Int, height: Int, pixels: IntArray) = Unit

    override fun OnRailWindowMove(windowId: Long, x: Int, y: Int, w: Int, h: Int) = Unit

    override fun OnRailWindowHide(windowId: Long) = Unit

    override fun OnRailWindowDestroy(windowId: Long) = Unit

    override fun OnRailSessionEnd() = Unit

    override fun OnRailMonitoredDesktop(windowIds: LongArray, activeWindowId: Long) = Unit

    private fun buildUri(
        profile: ConnectionProfile,
        plaintextPassword: String,
        initialWidth: Int,
        initialHeight: Int,
    ): Uri {
        val (width, height) = if (initialWidth > 0 && initialHeight > 0) {
            SessionSizePolicy.sizeFor(profile.resolutionMode, initialWidth, initialHeight)
        } else {
            val metrics = appContext.resources.displayMetrics
            profile.targetSize(metrics.widthPixels, metrics.heightPixels)
        }
        val hostForAuthority = if (profile.host.contains(":") && !profile.host.startsWith("[")) {
            "[${profile.host}]"
        } else {
            profile.host
        }
        val authority = if (profile.port == ConnectionProfile.DEFAULT_PORT) {
            hostForAuthority
        } else {
            "$hostForAuthority:${profile.port}"
        }
        val logLevel = if ((appContext.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            "INFO"
        } else {
            "WARN"
        }
        return Uri.Builder()
            .scheme("freerdp")
            .authority(authority)
            .appendQueryParameter("u", profile.username)
            .apply {
                if (plaintextPassword.isNotEmpty()) appendQueryParameter("p", plaintextPassword)
                if (profile.domain.isNotBlank()) appendQueryParameter("d", profile.domain)
            }
            .appendQueryParameter("size", "${width}x${height}")
            .appendQueryParameter("bpp", "32")
            .appendQueryParameter("clipboard", if (profile.clipboardEnabled) "+" else "-")
            .apply {
                if (profile.soundEnabled) appendQueryParameter("sound", "")
                if (profile.microphoneEnabled) {
                    // A permissao pode ter sido revogada depois do perfil
                    // salvo: so redireciona o microfone se ainda concedida.
                    val granted = ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        appendQueryParameter("microphone", "")
                    } else {
                        Log.w(LOG_TAG, "microphone redirect skipped: permission not granted")
                    }
                }
            }
            .appendQueryParameter("network", "auto")
            .appendQueryParameter(
                "tune",
                "FreeRDP_ConfigPath:${configDir().absolutePath}," +
                    "FreeRDP_LicenseStorePath:${licenseStoreDir().absolutePath}",
            )
            .appendQueryParameter("disp", "")
            .appendQueryParameter("log-level", logLevel)
            .appendQueryParameter("rfx", "")
            .appendQueryParameter(
                "gfx",
                when {
                    !LibFreeRDP.hasH264Support() -> ""
                    useAvc420 -> "AVC420,RFX,progressive"
                    else -> "AVC444,AVC420,RFX,progressive"
                },
            )
            .build()
    }

    private fun configDir(): File =
        File(appContext.filesDir, ".config/freerdp").apply { mkdirs() }

    private fun licenseStoreDir(): File =
        File(configDir(), "licenses").apply { mkdirs() }

    private fun ensureBitmap(width: Int, height: Int, bpp: Int) {
        if (width <= 0 || height <= 0) return
        synchronized(bitmapLock) {
            val current = mutableBitmap.value
            if (current != null && current.width == width && current.height == height) return
            val config = if (bpp > 16) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            mutableBitmap.value = Bitmap.createBitmap(width, height, config)
        }
    }

    private fun handleCertificate(prompt: CertificatePrompt): Int {
        val key = "${prompt.host}:${prompt.port}"
        val stored = certPrefs.getString(key, null)
        if (!prompt.changed && stored == prompt.fingerprint) return 1
        // Se a impressao guardada diverge da recebida, o dialogo precisa
        // avisar a alteracao mesmo quando a biblioteca nao marcou changed.
        val effectivePrompt = if (!prompt.changed && stored != null && stored != prompt.fingerprint) {
            prompt.copy(changed = true, oldFingerprint = stored)
        } else {
            prompt
        }
        return synchronized(certLock) {
            certAccepted = null
            mutableCertPrompt.value = effectivePrompt
            val deadline = System.currentTimeMillis() + CERT_PROMPT_TIMEOUT_MS
            while (certAccepted == null) {
                val remaining = deadline - System.currentTimeMillis()
                if (remaining <= 0L) break
                certLock.wait(remaining)
            }
            val accepted = certAccepted == true
            certRejected = !accepted
            mutableCertPrompt.value = null
            if (accepted) {
                certPrefs.edit().putString(key, effectivePrompt.fingerprint).apply()
            }
            if (accepted) 1 else 0
        }
    }

    private companion object {
        const val LOG_TAG = "RemoteDeskBridge"
        const val CERT_PREFS = "certificates"
        const val CERT_PROMPT_TIMEOUT_MS = 120_000L
        const val TCP_PROBE_TIMEOUT_MS = 3000
        const val PTR_LEFT = 0x1000
        const val PTR_RIGHT = 0x2000
        const val PTR_MIDDLE = 0x4000
        const val PTR_DOWN = 0x8000
        const val PTR_MOVE = 0x0800
        const val PTR_WHEEL = 0x0200
        const val PTR_WHEEL_NEGATIVE = 0x0100
        const val WHEEL_NOTCH = 120
    }
}
