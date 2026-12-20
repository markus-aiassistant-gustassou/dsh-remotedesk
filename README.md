# dsh-remotedesk

Cliente aberto de Área de Trabalho Remota para Android, escrito do zero pela nossa equipe, sob a licença MIT no nosso código.

A primeira versão conecta direto em um PC Windows comum, pela rede local ou pelo Tailscale, sem conta Microsoft, sem Azure e sem gateway. O projeto nasceu de uma especificação comportamental construída por engenharia reversa em ambiente de pesquisa, e o aplicativo é uma reimplementação limpa a partir dessa especificação.

## Estrutura do repositório

1. `app/` guarda o aplicativo Android em Kotlin e Jetpack Compose.
2. `research/` guarda as notas da fase fiel de estudo sobre o aplicativo de referência, com hashes e inventários reproduzíveis.
3. `scripts/research/` guarda os programas pequenos que geraram os inventários da fase de estudo.

## Limites de origem

1. Nenhum código, texto, imagem, ícone ou nome de classe de produto de terceiro entra no código do aplicativo.
2. A pasta `research/` existe como registro de estudo. Ela descreve comportamentos observados e aponta as fontes com arquivo e linha, sem copiar o código estudado.
3. O APK estudado, o código descompilado e as bibliotecas nativas dele não estão neste repositório.

## Licenças

1. O código escrito por nós está sob a licença MIT, no arquivo `LICENSE`.
2. Bibliotecas de terceiros mantêm as licenças delas, listadas em `NOTICES.md`.
3. Nenhuma biblioteca de terceiro entra no código do aplicativo antes de a licença dela aparecer nos avisos.

## Estado

Fase de pesquisa concluída com análise estática. A construção do aplicativo está em andamento, começando pela base Android e pela prova do motor de protocolo aberto.
