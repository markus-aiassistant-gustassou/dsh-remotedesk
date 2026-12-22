# Motor de protocolo: desenho da ponte própria

Este documento registra a decisão de arquitetura entre as nossas telas e o motor de protocolo aberto usado pelo aplicativo. Ele descreve comportamento e fronteiras. Nenhum trecho de código de terceiros é reproduzido aqui.

## Decisão

O motor principal é o FreeRDP, cliente RDP aberto mantido pela comunidade, usado como biblioteca com licença própria. O aplicativo nosso conversa com o motor só pela nossa interface interna, em `rdpbridge`. Se um dia o motor trocar, as telas não mudam.

## Prova concluída em 19 de dezembro de 2026

1. Revisão usada: `74a9473ea57bbd33928b28c688ccda69aa4254df`, do repositório público do FreeRDP.
2. Configuração mínima que compilou: somente arm64, com FFmpeg, OpenH264, Opus, WebP, JPEG e PNG desligados, e somente cJSON e OpenSSL ligados além do núcleo.
3. Resultado: o tipo `qa` do cliente Android de referência compilou neste ambiente até o APK arm64 de 58 MB, que foi assinado com a chave de depuração local só para o teste, instalado no aparelho de teste e aberto até a tela inicial dele sem travar. Depois disso o APK de prova foi desinstalado do aparelho.
4. Bibliotecas nativas principais geradas: `libfreerdp3.so` com 22 MB, `libwinpr3.so` e `libcrypto.so` com cerca de 6,3 MB cada, `libfreerdp-client3.so` com 4 MB, `libssl.so` com 1,3 MB e a camada Android com 498 KB.
5. Lições de ambiente registradas para a integração: o projeto de referência espera morar dentro da árvore completa do FreeRDP, precisa de `pkg-config` no hospedeiro, e o código Java atual dele exige a API 37 para compilar. A nossa integração usa a API 37 de compilação com mínimo 33 no aplicativo.
6. Decisão: seguir com o FreeRDP como motor. O IronRDP fica como plano B documentado, sem rodada própria nesta fase.
7. Atualização de 22 de dezembro de 2026: o OpenH264 foi ligado usando a biblioteca pré compilada que o próprio submódulo já traz versionada para arm64, sem ligar o FFmpeg. A compilação encontrou a biblioteca nas dependências externas do cliente Android, o log de abertura no aparelho passou a dizer que H264 é suportado, e o crescimento do APK de depuração ficou perto de 1 MB. A correção visual do quadro com H264 no PC real continua como conferência manual do mantenedor.

## Fronteira entre o nosso código e o motor

1. Criar: o nosso motor pede uma instância nova ao ligar a sessão e guarda o identificador opaco devolvido.
2. Configurar: o nosso código monta a configuração a partir do perfil guardado. Hospedeiro e porta vão para o alvo, usuário para `/u:`, domínio para `/d:`, senha para `/p:`, tamanho para `/size:larguraXaltura` e profundidade para `/bpp:32`. NLA entra por `/sec:nla`, com reserva para TLS quando o servidor pedir. O desenho gráfico entra por `/gdi:sw` no caminho inicial, igual ao caminho de software do cliente de referência.
3. Conectar: a chamada de conexão é bloqueante no motor, então ela roda numa rotina dedicada, nunca na rotina da interface. Cancelar significa pedir a desconexão nessa rotina.
4. Eventos: o motor chama de volta sucesso, falha, desconexão, pedido de credencial, verificação de certificado, redimensionamento gráfico, atualização de gráfico, mudança de área de transferência e mudança de ponteiro. A nossa ponte traduz esses eventos para o estado único `SessionUiState` e para ações nas telas.
5. Gráficos: a nossa tela dona é um `Bitmap` no formato ARGB_8888 criado no redimensionamento. Cada atualização de região é copiada do quadro nativo para esse bitmap pela chamada de atualização, e a vista redesenha só a região suja na rotina de interface.
6. Entrada: mouse e toque viram eventos de ponteiro com coordenadas no espaço do servidor. Tecla física vira evento de tecla com código virtual e texto unicode quando a tecla produz caractere. Texto digitado pelo teclado em tela entra como unicode, com o código da tecla junto para os atalhos funcionarem.
7. Área de transferência: texto remoto atualiza a área de transferência do Android quando a opção da conexão está ligada. Texto local novo é enviado ao servidor pela porta de clipboard.
8. Liberar: desconectar primeiro, esperar um instante o fim da rotina, e só então liberar a instância. A liberação é idempotente no nosso lado.
9. Contorno de configuração: com a configuração mínima arm64, o cliente de referência chega à conexão sem o caminho de configuração preenchido e sem o caminho do armazenamento de licenças, o que derruba a sessão logo no início do núcleo. A nossa ponte aponta os dois caminhos para dentro do diretório privado do aplicativo pelo mecanismo público de ajuste de opções do próprio cliente, antes de conectar.
10. Ciclo de vida da rotina: a chamada de conectar da biblioteca retorna logo depois de subir a rotina nativa dela, não no fim da sessão. A nossa rotina de conexão fica bloqueada esperando o evento terminal de desconexão ou de falha, e só depois libera a instância. Sem essa espera, a liberação antecipada derruba o contexto por baixo da rotina nativa.

## Certificado do servidor

1. Na primeira conexão a um hospedeiro, a verificação mostra hospedeiro, porta, assunto, emissor e impressão digital, e pede aceite explícito.
2. A impressão aceita fica guardada por hospedeiro e porta. Mudança posterior de impressão exige aceite novo, com a impressão antiga mostrada ao lado.
3. Confirmado no teste com servidor local: retornar 1 aceita a impressão e a conexão prossegue, e a impressão aceita fica guardada por hospedeiro e porta para não perguntar de novo.

## Licenças envolvidas

1. Nosso código: MIT, no arquivo `LICENSE`.
2. FreeRDP e utilitários dele: Apache License 2.0, com arquivos da camada Android sob Mozilla Public License 2.0 em alguns arquivos, conforme os cabeçalhos de cada arquivo usado.
3. OpenSSL e dependências opcionais desligadas na compilação mínima: avaliar caso a caso antes de ligar qualquer recurso que as traga.
4. OpenH264: biblioteca pré compilada incluída no submódulo do FreeRDP, sob licença BSD de 2 cláusulas com concessão de patente nos termos do projeto OpenH264, registrada em `NOTICES.md`.
4. Cada inclusão só entra depois de a licença aparecer em `NOTICES.md` com versão exata.
