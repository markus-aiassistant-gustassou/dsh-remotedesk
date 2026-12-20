# Etapa 6 registrada e Etapa 7. Desconhecidos, backlog e verificação

## Etapa 6. Observação em tempo real, ainda não executada

1. Estado confirmado nesta etapa: o Windows App continua ausente do Moto G52. A busca por pacotes com o termo microsoft voltou vazia com cobertura completa no aparelho, nos mesmos moldes da primeira busca.
2. Motivo de não ter sido executada: a Play Store do aparelho apresentou tela de login. Nenhuma senha foi digitada por mim e nenhuma senha será pedida a você neste chat.
3. Quando for executada, o roteiro é curto: você instala o aplicativo oficial pela loja com a sua conta, abre uma vez, e eu observo as telas pelo conjunto Android já disponível, comparando cada tela com o inventário estático.
4. Nesse mesmo momento entra a regra de captura protegida: se uma captura de tela vier vazia, trato a tela como protegida, não insisto por captura nem por despejo de interface, e sigo pela árvore de acessibilidade ou pelo seu relato.
5. O registro de rede continua fora desta fase. Ele exigiria captura própria ou autorização expressa naquele momento, e a ferramenta de campos do tshark depende de configuração que hoje não está presente no REA.

## Registro de desconhecidos

1. Miolo nativo do protocolo. As portas JNI e duas funções de invólucro foram lidas. A máquina de estados interna da conexão, o formato de fio e os detalhes de negociação seguem desconhecidos. As portas grandes pedem rodada própria com descompilador, começando pela de completar desafio de senha, com 4688 bytes, e pela de conectar com arquivo rdp, com 2724 bytes.
2. Descompilador nativo no REA. O servidor já estava em execução sem Ghidra, Hopper, IDA ou Kuna configurados. Instalar um deles no disco não muda a configuração do processo já vivo. A leitura nativa desta fase usou as ferramentas de inventário do REA e o desmontador específico para arm64 instalado no sistema.
3. Classes com erro no JADX. São 282 arquivos com marca de erro no total, sendo 46 no código próprio da Microsoft. Já conferidas em smali nesta fase: áudio, arrastar de tela, repositórios de gateway e de credencial, e o carregador assíncrono de bibliotecas. Ainda pedem leitura dirigida quando um recurso cair nelas: `FeedViewModel`, `MainScreenKt`, `AccountRepository`, `PinResourceRepository`, `TouchpadIdleHandler`, `ChallengePresentHelper`, `SessionEventCollector`, `BrandingRepository`, `FcmTokenManager`, as classes de voo `FlightManager` e `ECSRemoteFlightProvider`, e a operação WebAuthn de asserção.
4. Telas em tempo real. A ordem exata das telas, o momento de cada pedido de permissão e os textos mostrados só a observação autorizada confirma. Os nomes atuais vêm de manifesto, modelos de tela e textos.
5. Variações de login. Broker instalado, passkey, WebAuthn com chave física e conta corporativa com gestão podem mudar o caminho. O manifesto declara atividades de YubiKit e de broker, mas o comportamento de cada variação não foi observado.
6. Confiança de certificado. O banco guarda certificados confiáveis e hospedeiros dispensados de verificação, e a fronteira nativa pergunta ao Java sobre o certificado do servidor. Quando a pergunta aparece para o usuário, com qual texto e com qual persistência, só o uso real confirma.
7. Arquivo de preferências das configurações legadas. O nome do banco e o nome do arquivo de chaves de criptografia foram confirmados. O nome do arquivo de preferências lido pelo objeto `Migration` na criação do banco não foi localizado nesta leitura.
8. Mapa exato de bits do redirecionamento. A ordem dos nomes na classe `Redirection` é observada. Os valores numéricos são constantes embutidas na compilação, então a ligação de cada bit ao seu recurso segue como inferência declarada.
9. Procedência contra a loja oficial. A cadeia de espelho, ficha, MD5, tamanho e certificado está fechada. A comparação arquivo a arquivo com uma cópia baixada da Play Store com a sua conta continua pendente e é opcional.
10. Telemetria. Há pontos de telemetria, provedor de eventos da Microsoft e rastro nativo com hub de eventos. O catálogo completo de eventos enviados não foi levantado nesta fase.
11. Variantes de aparelho. Chromebook, tela externa, Quest e modo desktop aparecem em manifesto, classes e inicializadores. O comportamento delas não foi observado e não é o centro do seu uso no celular.

## Backlog de personalizações, separado por camada

1. Camada de recursos visuais. Ícone, nome, cores e textos moram em recursos, com leitura e remontagem pelo apktool já instalado. Observação útil: a pasta genérica de português tem só 89 textos, enquanto a pasta do português brasileiro tem 1375, então o ganho de um retoque em português passa pela pasta brasileira.
2. Camada Java e Kotlin. Atalhos para a conexão favorita, resolução padrão, ordem das telas iniciais e atalhos de sessão moram aqui, porque a tela inicial já recebe arquivo rdp e esquema rdp e já conversa com o gerenciador de sessões.
3. Camada de entrada e sessão. Gestos, teclado e clipboard passam pelas portas JNI de entrada e pela porta única de leitura da área de transferência remota. Mexer aqui é mexer na conversa com a biblioteca nativa, não só na tela.
4. Aplicativo companheiro fora do original. Um lançador seu pode mandar acordar o PC, abrir o arquivo rdp certo e chamar a tela inicial, sem tocar na assinatura do aplicativo da Microsoft. A atividade de atalho e o recebimento de arquivo rdp já existentes tornam esse caminho curto.
5. Camada nativa profunda. Qualquer mudança no protocolo em si mora na biblioteca principal. É a camada mais cara e a última a abrir, porque mistura sessão, gráfico, áudio e segurança no mesmo binário.

## Decisão que a fase de implementação precisa tomar

1. Remarcar o APK com a nossa própria assinatura tende a quebrar a continuidade de atualizações pela loja, o vínculo de retorno de login que amarra pacote e assinatura, o compartilhamento de token entre aplicativos Microsoft e qualquer checagem de gestão.
2. Manter o aplicativo oficial intacto e somar um companheiro preserva login e atualizações, ao custo de duas peças na tela inicial.
3. Rodar torção em tempo de execução no seu aparelho esbarra em root ou em ambiente especial, que hoje não fazem parte do seu cenário.
4. Recomendação registrada para a próxima fase: provar primeiro o caminho do companheiro, depois medir se alguma vontade sua realmente exige remendo no APK, e só então discutir remarcação com um teste isolado, sem tocar no aplicativo que você usa.

## Verificação de aceite feita nesta fase

1. Manifesto conferido nos dois decodificadores, JADX e apktool, com as mesmas 72 declarações por tipo. A única diferença é a notação de classe interna, com ponto no JADX e cifrão no apktool, nos cinco receptores do WorkManager.
2. Fronteira JNI conferida nos dois sentidos: 195 de 195 portas Java da biblioteca principal com declaração correspondente no código descompilado.
3. Erros do JADX conferidos por contagem reproduzível por script, com lista completa guardada no inventário.
4. Números de permissões, componentes, textos por idioma e bibliotecas gerados por script a partir dos arquivos, guardados no inventário da Etapa 2.
5. Hash do APK original recalculado ao final e comparado com o valor congelado da Etapa 1. O resultado dessa conferência está registrado no documento de especificação.
