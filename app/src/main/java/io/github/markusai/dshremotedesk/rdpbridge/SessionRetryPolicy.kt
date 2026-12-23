package io.github.markusai.dshremotedesk.rdpbridge

/**
 * Politica pura das repeticoes automaticas de uma abertura de tela.
 *
 * Uma falha rapida logo ao abrir costuma ser corrida de rede/tunel ainda
 * subindo, entao antes de mostrar o popup a tela tenta de novo. O
 * orcamento vale so enquanto a sessao nunca conectou nesta abertura:
 * depois de conectar uma vez, uma queda mostra o popup na hora. E so
 * falha de rede repete sozinha: senha errada repetida pode bloquear a
 * conta no Windows, e certificado rejeitado reabriria o dialogo a toa.
 */
object SessionRetryPolicy {

    const val MAX_AUTO_RETRIES = 2

    fun shouldAutoRetry(
        everConnected: Boolean,
        retriesUsed: Int,
        error: SessionError?,
    ): Boolean =
        !everConnected && retriesUsed < MAX_AUTO_RETRIES &&
            error == SessionError.NETWORK_UNREACHABLE

    fun backoffMs(retriesUsed: Int): Long = when (retriesUsed) {
        0 -> 1000L
        else -> 2500L
    }
}
