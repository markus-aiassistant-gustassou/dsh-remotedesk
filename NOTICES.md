# Avisos de terceiros

Neste momento, este repositório não contém código de terceiros no aplicativo. A fase de pesquisa guarda somente notas próprias e programas próprios de inventário.

Antes de qualquer biblioteca de terceiros entrar no código do aplicativo, cada entrada abaixo será completada com nome, versão exata, licença integral ou endereço oficial do texto dela, e o modo de inclusão.

Motor de protocolo incluído como submódulo Git:

1. FreeRDP, na revisão `74a9473ea57bbd33928b28c688ccda69aa4254df`, sob Apache License 2.0. Arquivos da camada Android do projeto trazem cabeçalhos Mozilla Public License 2.0, preservados nos arquivos originais do submódulo.
2. OpenSSL, compilado pelo sistema de dependências do FreeRDP na configuração mínima, sob Apache License 2.0.
3. cJSON, compilado na configuração mínima, sob licença MIT.
4. uriparser, compilado na configuração mínima, sob sua licença indicada no projeto dele.
5. OpenH264, biblioteca pré compilada para arm64 que acompanha o cliente Android do FreeRDP no submódulo, sob licença BSD de 2 cláusulas com concessão de patente nos termos do projeto OpenH264, criado pela Cisco e contribuidores. O uso continua condicionado aos termos de patente daquele projeto, e o texto integral acompanha a fonte dele.

Os textos integrais de cada licença acompanham as fontes no submódulo e nas dependências baixadas na compilação.

Bibliotecas padrão do Android, como AndroidX e Jetpack Compose, também serão listadas aqui com as licenças delas quando entrarem nas dependências do aplicativo.
