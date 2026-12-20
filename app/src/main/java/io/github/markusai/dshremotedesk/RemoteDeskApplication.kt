package io.github.markusai.dshremotedesk

import android.app.Application
import android.util.Log
import com.freerdp.freerdpcore.application.GlobalApp
import com.freerdp.freerdpcore.application.SessionState
import java.util.Collections

/**
 * Application nossa com uma única responsabilidade de integração: preparar o
 * mapa estático de sessões que a biblioteca FreeRDP Android usa para rotear
 * os eventos de interface. O restante da classe deles cuida de impressão,
 * receptor de tela e preferências próprias, que esta versão não usa.
 */
class RemoteDeskApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeFreeRdpSessionMap()
    }

    private fun initializeFreeRdpSessionMap() {
        try {
            val field = GlobalApp::class.java.getDeclaredField("sessionMap")
            field.isAccessible = true
            if (field.get(null) == null) {
                val initialized = Collections.synchronizedMap(HashMap<Long, SessionState>())
                field.set(null, initialized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not initialize FreeRDP session map", e)
        }
    }

    private companion object {
        const val TAG = "RemoteDeskApp"
    }
}
