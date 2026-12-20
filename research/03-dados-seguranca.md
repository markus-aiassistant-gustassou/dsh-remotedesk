# Etapa 4. Dados salvos, identidade e segurança

Como ler este documento: o que foi lido no código está marcado como observado. Onde o código manda ler uma camada que ainda não foi aberta por dentro, o texto diz isso em vez de completar a frase por conta própria.

## 1. O banco local

1. Observado em `DatabaseImpl.java`: o banco é um `SQLiteOpenHelper` com nome `RDPConnection.db` e versão 39. O nome vem do módulo Hilt `RdpAndroidModule`, no método que fornece o nome do banco.
2. Observado no mesmo arquivo: as restrições de chave estrangeira são ligadas na configuração do banco.
3. Observado na criação do banco: são criadas as tabelas `credential_table`, `mohorousers`, `connection_table`, `trusted_certificates`, `trusted_certificate_hosts`, `trusted_no_ssl_hosts`, `remote_resources_table`, `gateway_table`, `screenshot_table`, `resolution_table`, `global_settings_table`, `redirection_warning_table`, `connection_time_table` e `pin_resource_table`.
4. Observado na criação do banco: a tabela de certificados confiáveis guarda o certificado codificado em blob, com índice pelo valor codificado. A tabela de hospedeiros confiáveis liga hospedeiro a certificado, com apagamento em cascata. A tabela de hospedeiros sem verificação de ssl guarda só o nome do hospedeiro.
5. Observado na criação do banco: a tabela de recursos remotos guarda endereço, identificador, data de atualização, códigos de erro, credencial ligada e usuário Mohoro ligado.
6. Observado na criação do banco: a tabela de avisos de redirecionamento guarda se determinado redirecionamento foi permitido e se vale sempre.
7. Observado na definição de colunas: a tabela de credenciais tem apenas identificador, nome de usuário e senha. A tabela de usuários Mohoro tem correio eletrônico, tipo de usuário, aceite de demonstração, local Mohoro, dica de declaração, cookie de descoberta de feed e identificador AAD.
8. Observado com atenção a um detalhe literal: na definição da tabela de recursos fixados, o nome da coluna de identificador do recurso está grafado `resouce_id`, sem o segundo r. É o nome real no banco, não um erro desta especificação.

## 2. O modelo de uma conexão

1. Observado na tabela de conexões: além de servidor e nome amigável, cada conexão guarda os modos de botões do mouse, console, cartão SD, microfone, câmera, área de transferência, som, localização, toque, desvio de gateway, autenticação AAD de RDS, origem da criação, ferramenta de autoria, resolução ligada, informação de balanceamento, identidade Entra do servidor e usuário Entra.
2. Observado em `Connection.java`: o tipo da conexão é um de três valores, área de trabalho local, aplicativo publicado ou área de trabalho publicada. O modo de toque é padrão, ponteiro de mouse ou multitoque. O nível de autenticação é exigido ou negociado.
3. Observado no método que monta o redirecionamento da conexão: seis chaves ligam e desligam recursos. Uma delas tem comportamento invertido, pois quando está desligada o código limpa o bit em vez de ligar.
4. Inferido pela ordem de declaração em `Redirection.java`: os recursos nomeados são armazenamento, microfone, área de transferência, câmera, localização, WebAuthn e USB. O mapa exato de bit para recurso segue inferido pela ordem, porque os valores são constantes embutidas na compilação e não aparecem como números no smali da classe interna.

## 3. Senha guardada: onde ela é cifrada

1. Observado em `CredentialProperties.java`: esta classe guarda a senha como texto e monta os valores do banco sem transformar a cadeia. Quem transforma é a camada de cima.
2. Observado nos apresentadores de credencial: antes de guardar, a senha passa pelo método `encrypt` do serviço de criptografia. Na leitura para a sessão, o apresentador de sessão chama o método `decrypt` sobre a senha guardada.
3. Observado em `EncryptionServiceKt.java`: o formato guardado é uma cadeia em Base64 sem quebra de linha, cujo primeiro byte depois de decodificar diz o modo, e o restante é o conteúdo. Se a decodificação é curta demais, a leitura devolve texto vazio em vez de texto parcial. A criptografia desejada é AES v2, com chave de 256 bits gerada por gerador seguro. Se a inicialização dessa criptografia falhar, o serviço cai para o modo texto puro, também sinalizado pelo mesmo primeiro byte.
4. Observado em `AESv2.java`: as chaves ficam no arquivo de preferências `encryption_service`, guardadas também em Base64, com índice corrente e idade de cada chave. Uma chave nova nasce quando falta a chave do índice corrente ou quando a idade passa de 94608000000 milissegundos, o equivalente a três anos. A operação de cifrar e decifrar em si é delegada à biblioteca nativa pela classe `EncryptionJNI`, que recebe a chave pelo provedor de chave desta mesma classe.
5. Observado com cautela: a chave AES fica em Base64 em preferências do próprio aplicativo, não em Keystore do Android segundo o que foi lido. Isso significa que quem tem acesso aos dados privados do aplicativo na desmontagem do aparelho leva a chave junto. Não é uma afirmação sobre exploração remota.
6. Observado em `Credentials.java` e em `CredentialProperties.java`: o método de representação textual das duas classes inclui a senha na cadeia montada. Não foi confirmado nesta leitura se alguma parte do aplicativo grava essa representação em log, então o risco fica registrado como código presente, uso em log não confirmado.

## 4. Identidade, feed e gestão empresarial

1. Observado no manifesto: o retorno de login do MSAL usa o esquema `msauth` com o pacote do aplicativo como hospedeiro, e o manifesto guarda um caminho com cara de hash de assinatura, típico do cadastro de aplicativo no provedor de identidade. Esse caminho faz parte do vínculo entre pacote e assinatura, e é um dos pontos que uma remarcação pode quebrar.
2. Observado nos pacotes: o login corporativo combina MSAL e OneAuth, e a biblioteca OneAuth é nativa, carregada pelo ajudante de bibliotecas na abertura.
3. Observado na tabela de usuários Mohoro e no repositório de recursos: há um conceito próprio de usuário de feed, com local, dica de declaração e cookie de descoberta, além do identificador AAD. O feed de recursos remotos é buscado e atualizado a partir de endereços guardados nessa tabela.
4. Observado no manifesto: o SDK do Intune MAM está na versão 12.4.0 declarada, com a marca de múltiplas identidades ligada. Há atividades de bloqueio por conformidade, de corrida sem conexão e um serviço de notificação exportado do MAM.
5. Inferido: em aparelho gerenciado por uma organização, a gestão pode impor bloqueio e desligamento automático mesmo quando o aplicativo, sozinho, não bloquearia nada.

## 5. Detecção de root nesta versão

1. Observado no manifesto: um inicializador de detecção de root roda na abertura.
2. Observado em `RootDetectionInitializer.java`: depois de um atraso pela fila principal, um trabalho em segundo plano agenda um trabalhador de detecção.
3. Observado em `RootDetectionHelper.java`: a resposta vem do provedor de origem do dispositivo da biblioteca de detecção do Intune, lida por reflexão ao campo interno que guarda o modelo do provedor. Em caso de qualquer falha dessa leitura, o valor é menos um.
4. Observado em `RootDetectionWorker.java`: o valor menos um vira estado incapaz de verificar. Zero vira sem root. Qualquer outro valor vira com root. O trabalhador ainda lê a data de primeira instalação e de última atualização do próprio aplicativo e envia um evento de telemetria com o estado traduzido, uma única vez por tentativa.
5. Observado em `RootDetectionPresenter.java`: o apresentador ligado por injeção nesta versão apenas grava o estado em log. Não há caixa de diálogo, bloqueio de tela nem encerramento nesta classe.

## 6. Superfície exposta a outros aplicativos

1. Observado no manifesto: são exportadas com valor literal as atividades do retorno de login, a tela inicial, a tela de sessão comum, a edição de recursos remotos, a abertura de arquivo rdp e a de atalho, além de serviços e receptores de biblioteca como WorkManager, Firebase, Intune e o serviço de compartilhamento de token.
2. Observado no manifesto: a tela de sessão comum é exportada apesar de receber uma sessão por estado interno. Quem chama de fora consegue pedir a tela, mas o trabalho real depende do objeto de sessão já criado pela tela inicial.
3. Observado no manifesto: o provedor de arquivos é não exportado, com permissão de concessão por URI para os caminhos declarados.
4. Observado no manifesto: o backup do aplicativo está desativado e o tráfego comum sem criptografia está desativado, ambos como declaração do próprio aplicativo.

## 7. Endurecimento da biblioteca nativa

1. Observado pela leitura de endurecimento do REA sobre a biblioteca arm64: NX ligado, RELRO completo com ligação imediata, e sem tabela de símbolos local, o que confirma a biblioteca sem a tabela completa de símbolos de compilação.
2. Observado na mesma leitura: a nota de BTI e PAC do arm64 está ausente, e não há caminho de busca de bibliotecas embutido.
3. Observado na mesma leitura: canário de pilha e fortificação ficam desconhecidos nesta ferramenta, porque a tabela de símbolos dinâmica passa do limite de leitura dela. Isso é limite da ferramenta, não prova de ausência das proteções.
4. Observado nas notas ELF: a biblioteca foi montada com NDK r27d para API Android 29 em diante, com identificador de compilação GNU registrado no arquivo de especificação ao lado.

## 8. O que não foi afirmado

1. Não foi afirmado que a senha está em texto puro no banco. A cadeia que chega ao banco já passou pelo serviço de criptografia na camada de apresentação, e o formato tem byte de modo, inclusive com reserva de modo texto puro como reserva de falha.
2. Não foi afirmado que a detecção de root bloqueia o uso. Nesta versão, o caminho lido termina em telemetria e em uma linha de log.
3. Não foi afirmado nenhum comportamento que só apareceria com o aplicativo rodando, como ordem exata de telas, textos mostrados ou reações a erro de rede.
