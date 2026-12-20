# Windows App para Android. Especificação fiel reconstruída

Documento consolidado da fase de engenharia reversa fiel, sem nenhuma modificação no aplicativo. Cada afirmação vem de código, manifesto, recursos ou binário lidos nesta investigação. O que é inferência está marcado como inferência dentro dos documentos detalhados.

## Documentos desta fase

1. [Procedência e congelamento](00-procedencia.md): hashes, cadeia de obtenção e assinatura declarada.
2. [Inventário completo](01-inventario.md): manifesto, permissões, bibliotecas, pacotes de código, textos por idioma e erros do JADX, gerado por script.
3. [Fluxos principais](02-fluxos.md): abertura, login, feed, edição de conexão, arquivo rdp, sessão, entrada, áudio e serviço de permanência.
4. [Dados, identidade e segurança](03-dados-seguranca.md): banco `RDPConnection.db` na versão 39, criptografia de senha guardada, detecção de root e superfície exportada.
5. [Biblioteca nativa e fronteira JNI](04-nativo.md): carregamento, dependências, endurecimento, as 195 portas Java e a leitura em desmontagem de duas delas.
6. [Desconhecidos e backlog](05-desconhecidos-backlog.md): etapa de observação em tempo real aguardando autorização, registro de desconhecidos e personalizações separadas por camada.

## O aplicativo por dentro, em uma página

1. É um cliente de área de trabalho remota com três andares. Em cima, Java e Kotlin cuidam de telas, listas, login e preferências. No meio, a biblioteca `libRdpAndroidClientCore.so` cuida da sessão. Embaixo, bibliotecas de identidade, gestão, notificações e telemetria dão suporte.
2. A tela inicial é um hospedeiro Compose que recebe contas, feed de recursos remotos e atalhos, e aceita arquivo rdp e esquema rdp vindos de fora.
3. O login corporativo usa MSAL e OneAuth, com retorno pelo navegador no esquema `msauth`, e o feed de recursos mantém usuários próprios guardados no banco local.
4. Cada conexão guarda servidor, credencial ligada, gateway ligado, modos de redirecionamento e resolução. A senha é cifrada antes de ir ao banco, no formato Base64 com byte de modo, chave AES de 256 bits guardada no arquivo de preferências `encryption_service`, com rotação de chave em três anos e reserva para texto puro em caso de falha de inicialização.
5. A sessão nasce de uma porta nativa de criação que inicializa o gerenciador de renderização e retém um invólucro nativo compartilhado. Depois o Java prepara a conexão por dezenas de chamadas de configuração e só então pede a conexão, que pode vir de um arquivo rdp inteiro.
6. Entrada, áudio e vídeo percorrem caminhos separados: mouse, caneta e teclado pelas portas de entrada, áudio tocado por `AudioTrack` no Android com reconstrução quando a rota muda, e quadros de vídeo por superfície registrada com suporte a EGL e GLESv3.
7. Com sessão ativa, um serviço em primeiro plano mantém a notificação de sessões e volta à tela de sessão pelo toque.
8. A detecção de root roda na abertura por trabalhador agendado, lê o estado pela biblioteca de origem do dispositivo do Intune e, nesta versão, termina em telemetria e log, sem bloquear a tela no caminho lido.

## Números que sustentam a especificação

1. Manifesto decodificado por dois caminhos com o mesmo resultado: 39 atividades, 17 serviços, 13 receptores e 3 provedores, 72 declarações no total.
2. Permissões declaradas: 24. Recursos de hardware declarados: 14, todos facultativos.
3. Textos: 1551 entradas na pasta padrão, 1375 na pasta do português brasileiro e somente 89 na pasta genérica de português.
4. Código descompilado: 23483 classes processadas pelo JADX, com 195 erros registrados pelo descompilador, e 282 arquivos com alguma marca de erro na leitura reproduzível, dos quais 46 são do código próprio da Microsoft.
5. Fronteira nativa: 195 portas Java na biblioteca principal, todas com declaração correspondente no código descompilado. As outras bibliotecas têm 982 portas de identidade na `libOneAuth.so` e 129 de telemetria na `libmaesdk.so`, fora o casamento simples por sufixo de versão.
6. APK conferido no início e no fim: SHA256 `930d9f512a36a395f0f66478756be277091fb3ea0608451fae5f4ee812e29e4a`, sem divergência.

## O que continua desconhecido, em ordem de importância para o seu uso

1. O miolo do protocolo dentro da biblioteca nativa. As portas e duas funções de invólucro estão lidas. A máquina interna da conexão pede uma rodada própria com descompilador nativo.
2. As telas em tempo real. A ordem exata de abertura, pedidos de permissão e textos só se confirmam com o aplicativo instalado por você e observado com a sua autorização.
3. As 46 classes próprias com erro no JADX que ainda não foram lidas em smali, fora as seis já conferidas nesta fase.
4. O comportamento de confiança de certificado diante do usuário e as variações de login com broker, passkey e chave física.
5. A comparação com uma cópia oficial baixada da Play Store com a sua conta, hoje dispensável pela cadeia de procedência já fechada.

## Próxima fase, quando você quiser

A fase de implementação não começa modificando este APK por atacado. O caminho curto e seguro é um aplicativo companheiro seu que acorda o PC, abre o arquivo rdp certo e chama a tela inicial do oficial, sem tocar na assinatura da Microsoft. Remendo no APK só entra depois de um teste isolado mostrar que o login continua inteiro com a nossa assinatura, porque o vínculo de login amarra pacote e assinatura. O detalhamento por camada está no documento de desconhecidos e backlog.
