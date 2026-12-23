# Regras do R8 para o release.
# A biblioteca nativa do FreeRDP chama metodos Java por nome e le campos
# por reflexao: sem estes keeps, a ofuscacao quebra a conexao.
-keep class com.freerdp.freerdpcore.services.LibFreeRDP { *; }
-keep class com.freerdp.freerdpcore.application.GlobalApp { *; }
-keep class com.freerdp.freerdpcore.application.SessionState { *; }
-keep class io.github.markusai.dshremotedesk.rdpbridge.FreeRdpSessionEngine { *; }
-keep class io.github.markusai.dshremotedesk.RemoteDeskApplication { *; }
-keepattributes Signature
