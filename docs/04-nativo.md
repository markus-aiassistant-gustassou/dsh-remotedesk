# Etapa 5. Biblioteca nativa e fronteira JNI

## 1. Arquivos nativos no pacote

1. Observado no inventário: cada arquitetura traz seis bibliotecas, sendo a maior a `libRdpAndroidClientCore.so`, com 53783344 bytes em arm64, 56256960 bytes em armeabi v7a e 59368264 bytes em x86_64.
2. Observado no mesmo inventário: as outras são `libOneAuth.so` para identidade, `libmaesdk.so` de telemetria da Microsoft, `libc++_shared.so`, `liborigin.so` e uma biblioteca pequena de gráficos do AndroidX.
3. Observado no manifesto: o aplicativo declara extrair as bibliotecas nativas na instalação.
4. Observado no SHA256 calculado nesta etapa: a cópia arm64 da biblioteca principal tem SHA256 `eafff2a85203de378d2070d3898d9fce7eb88252a6135f7a301597eea563a45a`.

## 2. Como o Java carrega a biblioteca

1. Observado em `SoLibraryHelper.java`: na abertura do aplicativo, `loadLibrariesInBackground` carrega OneAuth, `RdpAndroidClientCore` e `c++_shared`, com o carregador fazendo `System.loadLibrary` para cada nome, em rotina de fundo.
2. Observado no smali de `AbstractAsyncEntitiesLoader`: a espera síncrona com o tempo padrão é de 5000 milissegundos, e a espera é sincronizada na instância do carregador.
3. Observado em `WindowsAPP_AndroidApp.java`: esse carregamento em segundo plano é disparado logo no `onMAMCreate`.
4. Observado em `EncryptionServiceKt.java`: o serviço de criptografia chama a espera pelo carregamento antes de inicializar o modo AES v2, então a sessão e a senha guardada dependem da mesma biblioteca ter subido.

## 3. Dependências e endurecimento da biblioteca arm64

1. Observado pela leitura de dependências do REA, evidência `ev_247c13717e5bad922ef9a70f38a9f084356bb9ef505607f20c3e8b1e9624c689`: são nove bibliotecas de sistema pedidas, `libOpenSLES.so`, `libandroid.so`, `liblog.so`, `libEGL.so`, `libGLESv3.so`, `libc++_shared.so`, `libm.so`, `libdl.so` e `libc.so`, com 809 importações no total.
2. Inferido das dependências: o caminho de áudio usa OpenSL ES e o caminho de vídeo usa EGL com GLESv3, o que combina com a renderização por hardware vista nas telas de sessão.
3. Observado pela leitura de endurecimento do REA, evidência `ev_1d2f52a1df093022331cda28f8cbfc4e255063571baddab2cbcc3a51643b1075`: NX ligado, RELRO completo com ligação imediata de símbolos, nenhum caminho de busca embutido, e nenhuma tabela de símbolos local, ou seja, a biblioteca está sem a tabela completa de símbolos de compilação.
4. Observado na mesma leitura: canário de pilha e fortificação ficaram desconhecidos porque a tabela dinâmica passa do limite de leitura da ferramenta. Limite de ferramenta não é prova de ausência.
5. Observado nas notas ELF, evidência `ev_98b3bf99403b055225af1568e57bda16e3b73cf963a407266381fbd3e6dd447f`: nota Android com API 29 e NDK r27d, mais o identificador de compilação GNU `50808b238d49e5af5c2f837d2b3ec0fe46a5776a`.
6. Observado nos textos da biblioteca: o compilador se apresenta como clang 18.0.3 da cadeia Android. Esse texto veio da extração local guardada em `native/arm64-textos-rede.txt`.

## 4. Fronteira JNI: o casamento completo

1. Observado pela leitura de exportações do REA, evidência pai `ev_2b8c9a364cff277be36ce41f4e07ae7467dd10b7645dc03cad789d0c523417c7`: a biblioteca arm64 exporta 91532 símbolos definidos, mas só 195 começam com `Java_`, que são as portas chamadas pelo Java e pelo Kotlin.
2. Observado no cruzamento feito nesta etapa e guardado em `04-nativo-jni-java.md`: as 195 portas casam uma a uma com declarações nativas encontradas no código descompilado. Nenhuma porta Java da biblioteca ficou sem declaração correspondente.
3. Observado no mesmo cruzamento: a varredura achou 1370 declarações com a palavra nativa no código de `com.microsoft` e `org.webrtc`. Dessas, 195 casam com a biblioteca principal, 15 com a `libmaesdk.so`, 1 com a `liborigin.so`, e o restante se divide entre falsas leituras da varredura, como a palavra em comentário ou texto, e declarações da biblioteca de identidade, cujos símbolos carregam sufixo de versão e nomes de invólucro C++ que o casamento simples não alcança.
4. Observado por contagem direta com a ferramenta de símbolos do sistema: a `libOneAuth.so` tem 982 símbolos `Java_` com sufixo de versão, e a `libmaesdk.so` tem 129. O casamento simples não vale para elas, mas a existência das portas está confirmada.
5. Limite registrado pelo próprio REA: símbolo exportado descreve a tabela dinâmica. Ele não prova que a função é alcançável ou chamada em um fluxo concreto.

## 5. As portas por assunto

1. Sessão principal, 68 portas na classe `NativeRdpConnectionJNI`: criar a sessão nativa, conectar, conectar com arquivo rdp, desconectar e liberar.
2. Credenciais e identidade da sessão: credenciais do usuário, credenciais de gateway, nome do usuário do token ADAL, identificador AAD, identificador do inquilino, identidade Entra do servidor, identificador da sessão, identificador da conexão e resposta ao desafio de senha.
3. Preparação da conexão: versão do cliente, servidor de gateway, modo de desvio de gateway, informação de balanceamento, ponto de montagem e remoção dele, fuso horário pelo nome Olson, modo console, modo de som, transporte UDP complementar do AVD, redirecionamento do Teams e bloqueio de captura de tela do MAM.
4. Entrada enviada à sessão: movimento, clique e ação de mouse, rolagem, contatos de caneta, ação multitoque, bateria, localização, amostras de câmera e de áudio, e confirmação de onda de áudio.
5. Telas e monitores: layout de monitores da sessão, ligação entre tela do aparelho e monitor remoto, captura de quadro em GPU, captura de foto da tela, troca de renderização por hardware, ligar e desligar renderização, transformação de conteúdo e contadores de desempenho gráfico.
6. Janelas de aplicativo remoto: ativar e fechar janelas no modo RAIL.
7. Recursos remotos publicados, 30 portas: descobrir e buscar o feed por endereço ou identificador, atualizar e cancelar a busca, nome, identificador, endereço de gateway, blob rdp e ícone de aplicativo e de área de trabalho, certificado e hospedeiro do certificado, avaliação de confiança, pastas, nome de Cloud PC e inscrição e cancelamento da inscrição.
8. Ações de aparelho Cloud PC, 13 portas: criar, provisionar, iniciar, renomear, reiniciar, redefinir, restaurar, diagnosticar e listar instantâneos.
9. Superfícies de tela, 8 portas: ligar e desligar tela, redesenho necessário, tamanho da tela, geometria em JSON e liberação do mecanismo de tela.
10. Loja de propriedades, 12 portas: ler e gravar inteiro, inteiro sem sinal, booleano, texto e dados crus, além de alocar e apagar o ponteiro do objeto Java. É a ponte genérica de configurações entre Java e nativo.
11. Global da biblioteca, 15 portas: nome do aparelho e do usuário, caminhos de dados e temporário, saídas de áudio externas, nível de log do núcleo, rastro com hub de eventos, agente do cliente, versão e número de compilação, saída de fone embutido e lançamento de aplicativo remoto.
12. Entrada, 11 portas na classe nova de entrada: tecla virtual, texto unicode inteiro e por partes, código de varredura uma vez e repetido, idioma ativo do teclado, subtipo de teclado e reinício do estado de teclado e mouse.
13. Área de transferência, 1 porta: ler o texto que está na área de transferência remota.
14. Criptografia local, 3 portas: cifrar, decifrar e validar a ida e volta, usada pelo serviço de senha guardada.
15. WebAuthn, 5 portas: iniciar, descartar e responder a criação de credencial e a asserção, com o erro correspondente.
16. Marca, saúde, crash e notificações: 2 portas de marca de Cloud PC, 1 de verificação de saúde, 2 do tratador de crash Breakpad e 4 de registro de notificação no lado nativo.
17. Preparação USB, 1 porta: a passagem de preparação devolve um estado simples, e o Java trata retorno diferente de um como problema de passagem, com captura de erro de ligação quando a entrada não existe.
18. Descoberta NetBIOS, 2 portas de ligar e desligar a descoberta na rede local.
19. WebRTC embutido: 16 portas sob `org.webrtc` moram na mesma biblioteca principal, o que explica parte do tamanho, em áudio, vídeo e histogramas dessa pilha.

## 6. O que a desmontagem de duas funções mostrou

1. Observado na desmontagem guardada em `native/objdump-createNativeRDPSession-arm64.txt`: a porta de criar sessão primeiro garante uma instância única do gerenciador de renderização, inicializa esse gerenciador com um booleano e um objeto Java, constrói o invólucro nativo da sessão com uma estrutura de ponteiro compartilhado e o retém, devolvendo o ponteiro cru ao Java. Há conferência de canário de pilha no caminho de saída e no caminho de erro dessa função.
2. Observado na desmontagem guardada em `native/objdump-connectWithRDPFile-arm64.txt`: a porta de conectar com arquivo rdp copia as cadeias vindas do Java para cadeias próprias, monta um descritor de Cloud PC quando aplicável, chama o método interno de conexão do invólucro com a cadeia e o descritor, e trata exceção com registro em log antes de limpar as cópias.
3. Limite honesto: duas funções de invólucro foram lidas em desmontagem. O miolo da conexão, que fica atrás dessas portas, ainda não foi descompilado função a função.

## 7. Textos internos que revelam a arquitetura nativa

1. Observado na extração guardada em `native/arm64-textos-rede.txt`, com 1217 textos selecionados por palavras de rede e gateway.
2. Observado nos caminhos de origem gravados na biblioteca: módulos com nomes `gateway/librdp`, `gateway/librdpclient`, `stack/librdcorea3`, `stack/libtermsrv/gateway` e a pasta externa `basix-s/security` com os arquivos de CredSSP.
3. Observado nos textos: nomes de propriedades de configuração da sessão no formato `TS_PROPNAME`, incluindo conexão ser WVD, identificador do conjunto de hospedeiros, geografia do conjunto, última dica de atividade, suporte a CredSSP e desativação do gateway de websocket local.
4. Observado nos textos: sufixos de domínio de conjuntos WVD para os ambientes comercial, governamental dos Estados Unidos, China e nuvem soberana, além do cabeçalho de dica de atividade no formato MS WVD.
5. Observado nos textos: registros de falha ao ligar NLA, ao gravar credenciais de gateway e ao gravar o nome do servidor de gateway, e uma linha que anuncia a tentativa direta por TCP antes da conexão por gateway quando aplicável.
6. Inferido com cuidado: a biblioteca concentra o cliente de protocolo, o cliente de gateway com transporte por websocket e por RPC sobre HTTP, a negociação CredSSP e NLA e a orquestração de conexão AVD. O formato de fio exato de cada etapa continua não confirmado sem descompilação interna ou observação de rede autorizada.

## 8. Desconhecidos da camada nativa

1. O REA desta sessão está sem Ghidra, Hopper, IDA e Kuna utilizáveis, porque nenhum deles está configurado no processo que já subiu. Instalar o Ghidra localmente não muda a configuração do servidor já em execução, então a descompilação completa de funções internas ficou fora desta fase e está registrada como próximo passo técnico quando houver tempo dedicado.
2. O desmontador local comum não conhece arm64, mas a versão específica para a arquitetura funcionou e foi usada nas duas funções acima. O Rizin também não está instalado neste ambiente.
3. Funções grandes como a de completar o desafio de senha, com 4688 bytes na porta JNI, e a de conectar com arquivo rdp, com 2724 bytes, merecem leitura própria em uma rodada seguinte, com descompilador, em vez de desmontagem crua.
4. A tabela de exportações inclui milhares de símbolos C++ de bibliotecas embutidas como WebRTC e JSON. Eles ajudam a reconhecer componentes, mas não foram classificados um a um.
