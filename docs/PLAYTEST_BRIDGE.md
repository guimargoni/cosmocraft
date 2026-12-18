# Playtest Bridge — controle local em desenvolvimento

## Diagnóstico

No cliente 1.21.1 com foco e mouse capturado, W físico emulado pelo Computer Use gerou GLFW 87, scancode 17, press e release separados por 1,7492 ms no tick 341. A posição não mudou. KeyboardHandler atualiza o KeyMapping nos dois eventos, mas KeyboardInput.tick lê isDown uma vez por tick (nominalmente 50 ms). Nesse caso nenhum tick amostrou W ativo. F3 e botões respondem a eventos discretos. MouseHandler.grabMouse sincroniza o teclado ao recapturar. Arrastar com coordenadas absolutas virou a câmera até o chão. O controle relativo foi impreciso. Foco sozinho não resolveu. Uma API com keyDown/keyUp separados seria a alternativa externa mais simples.

ClientAutoTest já agenda ações e salva imagens, mas seus cenários podem preparar armadura, horário e mundo pelo servidor. Servem para regressão visual controlada. Para medir progressão, separei o controle de entradas em um mod cliente opcional, sem cenários nem chamadas ao servidor. O cliente normal envia as solicitações e o servidor decide.

## Reprodução local

Use uma cópia descartável de um mundo próprio, com comandos desligados, em run/playtest-prototype-20261203/saves/Bridge Natural. O init de diagnóstico usa run/playtest-bridge-20261203 para comparar sem o mod. Não use saves pessoais nem AUTOTEST_SEED. Na raiz, execute em dois terminais PowerShell.

~~~powershell
.\gradlew.bat runClient --offline --no-configuration-cache -PplaytestBridge -I tools/playtest-bridge/bridge.init.gradle
~~~

~~~powershell
& tools/playtest-bridge/send.ps1 -Action snapshot -Full
& tools/playtest-bridge/send.ps1 -Action hold -Keys forward -Ticks 30
& tools/playtest-bridge/send.ps1 -Action turn -YawPerTick 3 -Ticks 10
& tools/playtest-bridge/send.ps1 -Action hold -Keys use
& tools/playtest-bridge/send.ps1 -Action screenshot -Name dialogo
~~~

O source set só existe com o init e a propriedade. O mod recusa produção e não opera com ClientAutoTest. Sem portas, console ou API administrativa. Arquivos locais em playtest-bridge dentro do perfil, com sessão, sequência, validade e uma ação por vez. Não compartilhar essa pasta. A pausa por perda de foco fica desativada durante o teste. O controlador segura KeyMapping por 1–100 ticks, ajusta a visão por turn, libera ao terminar ou mudar de contexto e aceita release. Para interfaces, click usa coordenadas da GUI e ui_key aceita apenas teclas previstas. state.json mostra posição, mira, vida, Cosmo, fôlego, missão, recargas, entidades e widgets. events.jsonl registra ações e amostras cronológicas. Coordenadas e entidades com linha de visão podem revelar mais que a câmera. Não medir descoberta espontânea com esse auxílio.

## Evidências

[Capturas e trechos cronológicos](auditoria/playtest-bridge-20261203/). Primeira sessão em 03/12, recorte até o tick 2540. Retomada em 18/12 em arquivo separado. Não atribuir ao agente a evolução entre as sessões.

| Entrada | Resultado observado |
|---|---|
| W 30 ticks e mais 6 | 6,47 blocos no primeiro trecho, depois guarda na mira |
| Usar, clicar e girar | Diálogo do guarda, 10 XP e objetivo da estátua |
| Usar estátua, clique externo no mapa | Viagem normal ao Santuário, 30 XP. O mapa depende do cursor real durante o desenho |
| Andar até o Mestre, usar e confirmar | Roleta concedeu Virgem, nível 2 e missão da primeira técnica |
| Retomada já no nível 15, giro e corrida | Aproximação dos bonecos do Santuário em 49 ticks |
| Técnica 1 | Cosmo de 249,67 para 224,67, recarga ativa, boneco 53 de 1000 para 848,77 de vida |
| Salto e ataque básico | Altura 65,70 partindo de 63, fôlego 76,75. Ataque enviado sem acerto confirmado |
| ui_key sem tela | Rejeitado como previsto |

O boneco é um alvo de treino. Faltam combate contra inimigo que reaja, esquiva, defesa, cooperação e uma campanha contínua sob controle do agente. Recomendo manter esta ponte mínima e o cursor externo para telas personalizadas. Próximo teste em mundo novo com registro até o primeiro renegado, comparando a leitura do HUD com a telemetria. Sem navegação automática ou alterações de progressão.
