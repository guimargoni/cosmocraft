# Cosmocraft — mod RPG de Cavaleiros do Zodíaco

Mod de fã para Minecraft, inspirado na fórmula do Black Clover Republic:
o jogador ganha uma armadura por roleta (gacha), sobe de nível, gasta pontos em atributos
e técnicas de Cosmo, segue uma campanha e faz dungeons em grupo.

## Arquivos de planejamento (leia sempre)
- `docs/DESIGN.md`: documento de design completo. É a fonte da verdade para regras,
  números, conteúdo, efeitos visuais e interface.
- `docs/ROADMAP.md`: lista de tarefas em ordem, com o que já foi feito marcado `[x]`.

## Operação Lançamento 1 (prioridade atual, 06/12/2026)
- A especificação [docs/LANCAMENTO_1_SPEC.md](docs/LANCAMENTO_1_SPEC.md) prevalece sobre o ROADMAP antigo.
  Ao retomar ("continue"), leia `docs/RELEASE_CHECKLIST.md` e siga o primeiro item aberto; não pare nas tarefas 🎮
  do ROADMAP antigo enquanto houver itens automatizáveis do checklist.
- **Execução contínua (regra permanente do usuário, 06/12/2026):** execute todas as etapas da especificação sem
  esperar "continue" nem aprovações intermediárias. Ao concluir uma tarefa: atualize o checklist, faça commit e avance
  na hora. Só pare quando tudo estiver concluído, quando houver decisão que dependa exclusivamente do usuário, quando um
  bloqueador impedir também as tarefas independentes, ou num limite obrigatório do ambiente. Relatórios curtos.
- **As 100 técnicas têm a mesma importância:** avalie cada uma individualmente (referência do Saint Seiya Awakening e do
  anime, comparação com a apresentação real gravada), melhore o necessário e verifique (gravação de vídeos cancelada pelo usuário em 06/12/2026).
  Nenhuma armadura recebe tratamento superficial.
- **Saint Seiya Awakening é a referência artística central** (silhuetas, poses, composição, materiais, transparência,
  luz, impacto, dissipação, grandiosidade), com recursos originais em estilo Minecraft; o foco é a qualidade das
  técnicas e o Hades, sem reformular indiscriminadamente os outros modelos.
- Passe artístico: só visual. Gameplay (dano, alcance, área, recarga, custo, acertos, durações) não muda.
- Hades é apenas teaser do menu. Vídeos e quadros ficam em `artifacts/` (fora do Git e do JAR).

## Modo de trabalho autônomo
O usuário não quer copiar e colar prompts. Quando ele disser "continue", "próximo passo"
ou algo parecido, ou abrir uma sessão nova sem pedido específico:
1. Leia `docs/ROADMAP.md` e pegue a primeira tarefa não marcada.
2. Leia em `docs/DESIGN.md` as seções indicadas para aquela fase.
3. Implemente a tarefa, rode o build e corrija todos os erros.
4. Faça um commit no Git com mensagem clara.
5. Marque a tarefa com `[x]` no ROADMAP e adicione uma linha no "Registro de progresso".
6. Siga para a próxima tarefa da mesma fase sem perguntar.
7. Pare quando chegar numa tarefa marcada com 🎮: explique em português, de forma simples,
   como testar no jogo (`runClient`, o que fazer, o que deve acontecer) e espere o usuário
   dizer se funcionou.
- Se o usuário relatar um bug ou mandar um log de crash, corrija antes de seguir.
- Se uma decisão não estiver no DESIGN e mudar a experiência do jogador, pergunte.
  Decisões técnicas pequenas, decida sozinho e anote no registro de progresso.
- Se mudar alguma regra de design a pedido do usuário, atualize também o `docs/DESIGN.md`.

## Idioma
- Responda e explique em português.
- Código, nomes de classes, métodos e variáveis em inglês.
- Textos que o jogador vê vão nos arquivos de idioma: `pt_br.json` e `en_us.json`.

## Tecnologia
- Minecraft 1.21.1, NeoForge, ModDevGradle (MDK oficial).
- Java 21.
- GeckoLib para modelos e animações de armaduras, mobs e bosses.
- Mod id: `cosmocraft` (pacote base `com.cosmocraft`).

## Comandos
- Compilar: `./gradlew build` (no Windows: `gradlew.bat build`)
- Testar no jogo: `./gradlew runClient`
- Servidor de teste: `./gradlew runServer`
- Depois de qualquer mudança, rode o build e corrija os erros antes de dizer que terminou.

## Regras de arquitetura
- **O servidor manda.** Cosmo, nível, pontos, cooldowns, roleta e loot são calculados no servidor.
  O cliente só mostra e envia pedidos (tecla apertada, botão clicado).
- Dados do jogador (Cosmo, nível, XP, pontos, armadura, técnicas, maestria, Ordem, Dracmas)
  ficam em data attachments do NeoForge, persistem na morte e sincronizam com o cliente
  por payloads de rede.
- Toda comunicação cliente/servidor usa `CustomPacketPayload` registrados num único lugar.
- Números de balanceamento (chances da roleta, custos, cooldowns, spawn de mobs de dia)
  ficam em arquivos de configuração (`ModConfigSpec`), nunca fixos no código.
- O mod precisa funcionar num servidor em modo Aventura: nada pode exigir colocar ou
  quebrar blocos. O crafting do mod usa um menu próprio, não a bancada vanilla.
- Técnicas são registradas num registro próprio (uma classe por técnica, com custo de Cosmo,
  cooldown, efeito no servidor e efeito visual no cliente).

## Organização sugerida de pacotes
- `core` (registro, config, eventos principais)
- `player` (data attachments, nível, atributos)
- `cosmo` (barra de Cosmo, Fôlego, regeneração)
- `armor` (armaduras, urna, roleta, reroll)
- `technique` (técnicas, cooldowns, maestria)
- `network` (payloads)
- `client` (HUD, telas, teclas, partículas, efeitos de câmera)
- `entity` (mobs, NPCs, bosses)
- `world` (dungeons, estátuas de fast travel, estruturas)
- `economy` (Dracmas, Loja, Mercado)

## Efeitos visuais
Os efeitos das técnicas são o chamariz do mod. Toda técnica tem 4 camadas:
preparação, execução, impacto (com tremor de tela e hit-stop) e rastro.
Cada armadura tem uma cor de Cosmo própria. Detalhes técnica por técnica estão no documento.
Sempre respeite as opções de qualidade de partículas e de desligar o tremor de tela.

## Regras gerais
- Não apague nem reescreva sistemas que já funcionam sem o usuário pedir.
- O usuário não é programador: explique o que foi feito em poucas linhas, sem jargão.
- Use texturas e modelos placeholder simples até o usuário enviar a arte final,
  e liste os assets que faltam no registro de progresso.
