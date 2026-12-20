# dsh-rd-windows

Notas de engenharia reversa fiel do Windows App para Android, pacote `com.microsoft.rdc.androidx`, versão `11.0.26101.14394`.

Este repositório guarda a especificação reconstruída a partir do pacote público do aplicativo e os programas pequenos que geraram os inventários. O objetivo da fase registrada aqui foi entender o aplicativo com a fidelidade mais alta que a evidência permite, antes de qualquer implementação nova.

## O que está aqui

1. `docs/ESPECIFICACAO-FIEL.md` é o documento consolidado da fase.
2. `docs/00-procedencia.md` registra hashes, cadeia de obtenção e assinatura declarada.
3. `docs/01-inventario.md` traz manifesto, permissões, bibliotecas, pacotes de código, textos por idioma e erros de descompilação, gerado por script.
4. `docs/02-fluxos.md` reconstrói abertura, login, feed, edição de conexão, arquivo rdp, sessão e serviço de permanência.
5. `docs/03-dados-seguranca.md` descreve o banco local, a criptografia de senha guardada, a detecção de root e a superfície exportada.
6. `docs/04-nativo.md` e `docs/04-nativo-jni-java.md` mapeiam a biblioteca nativa principal e a fronteira JNI.
7. `docs/05-desconhecidos-backlog.md` registra o que continua desconhecido e separa personalizações futuras por camada.
8. `scripts/` guarda os programas de inventário usados na investigação, sem caminhos de máquina.

## O que não está aqui

1. O APK do Windows App não está neste repositório.
2. Código descompilado, smali, bibliotecas nativas e despejos de textos do binário também não estão aqui.
3. Os arquivos acima são material da Microsoft Corporation e foram usados somente para análise local e pessoal. Este repositório guarda apenas as nossas notas, hashes de identificação e programas próprios de inventário.

## Como reproduzir os inventários

1. Obtenha uma cópia legítima do pacote Android do Windows App e descompile com o JADX em uma pasta sua.
2. Rode `python3 scripts/listar-apk.py caminho/do/aplicativo.apk`.
3. Rode `python3 scripts/gerar-inventario.py caminho/do/aplicativo.apk caminho/jadx-out caminho/saida.md`.
4. Confira o SHA256 antes de comparar qualquer número. O valor congelado desta investigação está em `docs/hashes.txt`.

## Estado

A fase fiel está concluída com análise estática. A observação do aplicativo rodando no aparelho continua pendente de uma etapa separada, com o aplicativo oficial instalado pelo dono do aparelho e login feito em mãos próprias.
