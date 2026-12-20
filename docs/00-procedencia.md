# Etapa 1. Procedência e congelamento do alvo

Data do registro: 19 de dezembro de 2026.

## Alvo congelado

1. Aplicativo: Windows App para Android.
2. Pacote: `com.microsoft.rdc.androidx`.
3. Versão: `11.0.26101.14394`, código `214394`.
4. Arquivo local: `com.microsoft.rdc.androidx-11.0.26101.14394.apk`.
5. Tamanho: 103276548 bytes.
6. MD5: `02985e66c3b5946414120dffcf48e945`.
7. SHA256: `930d9f512a36a395f0f66478756be277091fb3ea0608451fae5f4ee812e29e4a`.
8. Regra permanente desta investigação: o APK original nunca é editado. Toda leitura parte de cópias ou de saídas de ferramentas. Antes de cada etapa nova, o SHA256 acima é recalculado e comparado.

## Cadeia de procedência

1. A [documentação oficial da Microsoft](https://learn.microsoft.com/en-us/windows-app/get-started-connect-devices-desktops-apps) aponta a página da Play Store do pacote `com.microsoft.rdc.androidx` como a forma de obter o Windows App no Android.
2. A Play Store dentro do Moto G52 apresentou estado não autenticado. Não foi digitada nenhuma senha nem dado de conta.
3. O mesmo pacote, na mesma versão, foi localizado na [ficha pública da Aptoide](https://ws2.aptoide.com/api/7/apps/search/query=com.microsoft.rdc.androidx/limit=5), com tamanho 103276548, MD5 `02985e66c3b5946414120dffcf48e945`, versão `11.0.26101.14394` e código `214394`.
4. A [página da Xiaomi GetApps](https://global.app.mi.com/details?id=com.microsoft.rdc.androidx) lista o mesmo pacote, a mesma versão e o mesmo tamanho, com a Aptoide como editora da listagem e a Microsoft Corporation como desenvolvedora.
5. O download direto do espelho reproduziu exatamente o tamanho e o MD5 da ficha.

## Assinatura declarada dentro do APK

Fonte: leitura do REA sobre o arquivo, evidência `ev_d0f79beeb0fc078bd1ba5fd1f482246d89c524a1ccc37ce7c6b28d3dcec47ee3` e vista `ev_b2be4e39421f8c3c355aac5a1336948e7868f30a1858ea8eeba3126145400ae9`.

1. Esquemas presentes: v1 e v2, com um signatário em cada esquema e o mesmo certificado nos dois.
2. Assunto do certificado: `OU=Microsoft Remote Desktop for Android`, `O=Microsoft Corporation`, `CN=Microsoft Corporation Third Party Marketplace (Do Not Trust)`, com localidades Redmond e Washington, país US.
3. Serial do certificado: `52378F53`.
4. Validade declarada: de 2013-09-16 a 2036-11-07 em UTC.
5. Impressão SHA256 do certificado: `802477238a2158846843af80d7fc823d366caa3d0f26f96da4f8e22e85f1d2f5`.
6. Limite registrado: o REA não verifica a assinatura de forma criptográfica completa. A confiança de procedência aqui vem da soma de ficha, MD5, tamanho, versão e certificado declarado.

## Como este alvo foi obtido sem tocar no celular

1. No PC Windows, a busca por um Windows App novo instalado não encontrou o aplicativo. Só existia o antigo Conexão de Área de Trabalho Remota.
2. No Moto G52, buscas de pacotes por `windows`, `microsoft`, `365`, `rdclient` e `remote` não encontraram o Windows App. A busca por `microsoft` voltou vazia com cobertura completa.
3. Por isso, nenhum arquivo foi retirado do celular e nenhum aplicativo foi instalado nele durante a obtenção do APK.
