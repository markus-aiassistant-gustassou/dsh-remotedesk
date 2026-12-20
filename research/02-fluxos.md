# Etapa 3. Fluxos principais reconstruídos do código

Como ler este documento: cada item começa com a classe ou arquivo onde a evidência foi vista. Texto marcado como observado vem de código lido nesta investigação. Texto marcado como inferido é a leitura mais provável do fluxo, mas ainda não foi visto rodando.

## 1. Abertura do aplicativo

1. Observado em `WindowsAPP_AndroidApp.java`: a classe de aplicação estende a cadeia gerada pelo Hilt sobre `RdpAndroidApp`, que por sua vez chega à classe de aplicação do Intune MAM. O método `onMAMCreate` é o ponto de partida.
2. Observado no mesmo arquivo: na abertura, o aplicativo dispara em segundo plano o carregamento das bibliotecas nativas, ajusta configurações da sessão legada, lê o identificador do aparelho, grava um ponto de telemetria, inicia a migração de dados antiga, instala o tratador global de exceção e marca se está em Chromebook pela característica `org.chromium.arc`.
3. Observado em `SoLibraryHelper.java`: a lista de bibliotecas carregadas em segundo plano é OneAuth, `RdpAndroidClientCore` e `c++_shared`, nesta ordem no código.
4. Observado no smali de `AbstractAsyncEntitiesLoader`: quem chama a espera com o tempo padrão espera 5000 milissegundos. O valor hexadecimal no smali é `0x1388`.
5. Observado no manifesto: a inicialização por `androidx.startup` também dispara inicializadores de saída de processo, telemetria WebAuthn, módulo de entrada, carregador de imagens Coil, detecção de root, registro de log Timber, EmojiCompat, ciclo de vida e instalador de perfil.

## 2. Migração de dados antigos

1. Observado em `WindowsAPP_AndroidApp.java`: o `DataMigrationHelper` é injetado e o método `startMigration` é chamado na abertura.
2. Observado em `DatabaseImpl.java`: se existir a marca `render_migration` em preferências, a criação do banco migra valores antigos de `webfeed_manager_prefs`, `connection_manager_prefs` e `mohoro_manager_prefs` para o SQLite e apaga os arquivos antigos ao fim.
3. Observado na mesma criação: a porta padrão de servidor é 3389 e a porta padrão de gateway é 443 quando o valor antigo está ausente.

## 3. Tela inicial e navegação

1. Observado em `HomeActivity.java`: a atividade é um hospedeiro Compose com Hilt. Os modelos de tela injetados são Feed, Banner, HealthCheck, Account, Home, Resource e Flight.
2. Observado nas injeções da mesma classe: `SessionManager`, `AdalAuthenticator`, ajudante de desligamento automático, monitor de rede, provedor de configuração MDM, solicitante de permissão de notificação, gerenciador de registro de aparelho para notificações, fábrica de serviços Google e remetente de telemetria.
3. Observado nos imports da mesma classe: parsers de arquivo rdp e de esquema rdp, o que indica recebimento da intenção externa já na tela inicial.
4. Inferido pelo conjunto: a tela inicial reúne contas, feed de recursos remotos, dispositivos fixados e uma verificação de saúde da conexão, com ações de lançamento de sessão delegadas ao `SessionLaunchHelper`.

## 4. Login e contas

1. Observado no manifesto: a atividade `BrowserTabActivity` do MSAL é exportada e recebe o esquema `msauth` com hospedeiro igual ao pacote do aplicativo.
2. Observado em `AdalAuthenticator.java`: o autenticador legado por trás do feed tenta primeiro obter a credencial em silêncio para a conta conhecida. Se não der, ele parte para a interação com a atividade de contexto OneAuth, marca uma nova tentativa quando voltar do navegador e registra a saída silenciosa.
3. Observado nos parâmetros desse autenticador: recurso, escopo e autoridade vêm do objeto `LoginInformation`, ou seja, o destino decide o pedido de token.
4. Observado no manifesto: o aplicativo declara conseguir enxergar Authenticator, Company Portal e aplicativos de teste e simulação da Microsoft, além de um serviço de compartilhamento de token entre aplicativos Microsoft.
5. Inferido: contas pessoais não são o caminho principal descrito neste código. O fluxo centro é conta corporativa ou de escola, coerente com a documentação pública do produto.

## 5. Recursos remotos, gateways e credenciais

1. Observado no manifesto: há uma atividade exportada de edição de recursos remotos, com ação própria, e telas internas de lista de gateways e lista de credenciais.
2. Observado em `GatewayRepository.smali` e `CredentialRepository.smali`: os repositórios guardam, buscam, salvam e apagam por meio do `IStorageManager`, com retorno por função de retorno de chamada em vez de valor direto.
3. Observado nas classes `gateway` e `credential` do domínio: o gateway guarda nome do hospedeiro e um vínculo opcional com uma credencial. A credencial guarda identificador, nome de usuário e senha.
4. Observado nos apresentadores de credencial: a senha passa pelo serviço de criptografia antes de ser guardada. O detalhe completo está no documento de dados e segurança.

## 6. Abertura de arquivo rdp e de esquema rdp

1. Observado no manifesto: a atividade transparente `RdpFileUriLaunchActivity` é exportada e aceita o tipo `application/rdp`, o esquema `rdp` e arquivos cujo caminho casa com padrões de extensão rdp guardados em textos do aplicativo.
2. Observado em `RdpFileUriLaunchActivity.java`: ela não processa o arquivo ali. Ela recria a intenção apontando para a `HomeActivity`, com flags de tarefa nova e limpa a pilha, abre a tela inicial e encerra a si mesma.
3. Inferido: o trabalho de ler o arquivo ou o esquema acontece na tela inicial, pelos parsers importados por ela.

## 7. Lançamento e tela da sessão

1. Observado em `BaseNativeRdpConnection.java`: se a criação imediata estiver ligada, o construtor chama a criação da sessão nativa com o invólucro de retorno de chamada, um identificador de sessão derivado do relógio do aparelho, o idioma ativo, o modo de código de tecla e o modo de renderização por hardware. Se estiver desligada, o ponteiro nativo fica zero e a conexão de entrada é um objeto nulo seguro.
2. Observado no mesmo arquivo: a sessão guarda um ponteiro nativo longo e todo acesso passa por esse ponteiro. A liberação zera o ponteiro e troca a conexão de entrada pelo objeto nulo.
3. Observado em `SessionActivity.java`: a tela da sessão recebe motivos de desconexão por retorno de chamada do protocolo e decide por código simples de motivo. O código 89 abre uma caixa de sessão bloqueada com reconectar ou fechar, usando o fragmento de erro de conexão. O código 102, para conexão publicada, envia a ação `ACTION_SHOW_ERROR` com o tipo `cloud_app_max_limit` e o identificador do recurso, e encerra a sessão.
4. Observado na mesma classe: há suporte a tela externa e a múltiplos monitores, geometria de viewport de GPU, alternância para renderização por hardware quando ela não está efetiva e detector de modo desktop para aparelhos estilo zebra.
5. Observado no manifesto: existem três telas de sessão declaradas, a comum exportada, a de Chromebook e a de tela externa de Chromebook, estas duas não exportadas.

## 8. Entrada, áudio e vídeo na sessão

1. Observado nos imports de `SessionActivity.java`: a entrada passa por `SessionViewContainer`, teclado auxiliar com modelo de tela próprio, tratador de toque da sessão e registro de superfícies pela JNI.
2. Observado no smali de `PanControl.smali`: o controle de arrastar a área de trabalho usa rolagem animada, rastreador de velocidade, ouvinte de toque e estado de tela com zoom.
3. Observado no smali de `AudioPlayer.smali`: o áudio recebido é tocado por uma `AudioTrack` do Android, com uma laço de escrita em rotina, reconstrução quando a rota de áudio muda, volume com mudo, conferência de formato renderizável e um resumo de descartes de áudio.
4. Observado na fronteira JNI: o Java envia mouse, toque com caneta, áudio, câmera e localização para a biblioteca nativa, e recebe de volta quadros por superfície registrada.

## 9. Sessão em segundo plano

1. Observado em `KeepAliveService.java`: quando há pelo menos uma sessão ativa, um serviço em primeiro plano sobe com uma notificação contando as sessões. O toque na notificação abre a ação `SESSION_START` marcada como vinda do serviço de permanência.
2. Observado no manifesto: esse serviço é exportado, encerra com a tarefa e declara os tipos de primeiro plano câmera e sincronização de dados.
3. Observado no código do serviço: com permissão de câmera concedida, o tipo de primeiro plano soma câmera. Sem ela, fica só a sincronização de dados.

## 10. Desligamento automático, notificações e saúde

1. Observado no manifesto: há um serviço interno de desligamento automático declarado, e a tela inicial injeta o ajudante correspondente.
2. Observado no manifesto: o recebimento de mensagens push usa um serviço próprio do Windows App sobre o Firebase, ao lado do serviço genérico da biblioteca.
3. Observado na fronteira JNI: existe uma operação nativa de verificação de saúde e a tela inicial injeta o modelo de tela de health check, o que indica uma rotina de diagnóstico de conexão dentro do aplicativo.
4. Observado no smali de erro do JADX: a classe `FileLoggingTree` falhou na descompilação, então o destino exato dos arquivos de log pede leitura em smali pontual antes de qualquer afirmação sobre o formato.

## 11. Desconhecidos deste documento

1. O conteúdo visual exato de cada tela composta não foi confirmado em tempo real. Os nomes vêm do manifesto, dos modelos de tela e dos textos.
2. A ordem completa das chamadas nativas antes do conectar comum está no mapa da fronteira JNI, mas a sequência fina de preparação de uma sessão nasce de várias classes de sessão, e só a leitura conjunta delas fecha o passo a passo.
3. O que acontece depois do desligamento automático e do registro de aparelho para notificações fica para a leitura dirigida dessas duas classes na fase de consolidação.
