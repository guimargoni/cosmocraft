# Execução do backlog autorizado — Lançamento 1

Executor: Claude Code. Início: 02/12/2026. Autorização do usuário: Q01, Q13, Q04, Q14, Q02 e Q03 da
[Auditoria do Lançamento 1](../AUDITORIA_LANCAMENTO_1.md). Cada item tem commit próprio e fica disponível para
nova validação independente.

Categorias de evidência seguem a auditoria: **observado no jogo** (cliente executado e imagem inspecionada,
indicando quando a cena foi roteirizada), **confirmado pelo código**, **confirmado por teste automatizado**
(somente a asserção executada), **simulado**, **hipótese**.

Todas as execuções de cliente usaram diretório descartável (`tools/isolated-run.init.gradle`, variável
`AUTOTEST_DIR=run/validacao-*`). Nenhum save pessoal foi usado.

## Resumo para nova validação (02/12/2026)

| Item | Commit | Reproduzido antes | Depois | Como revalidar |
| --- | --- | --- | --- | --- |
| Q01 Coleção | `f58f2dc` | sem fluxo para vestir (código) | Álbum veste no Santuário; GameTest `collectionWear` | `AUTOTEST_ONLY=collection AUTOTEST_SEED=12345` |
| Q13 Terreno | `8acb7e6` | 5/5 seeds falham 3–4 de 5 verificações | 5/5 seeds passam 5/5 | `bash tools/hub-terrain-seeds.sh <dir> <tag> 12345 1 42 777 8675309` |
| Q04 Interface | `41267c3` | 5/6 falham (PT e EN) | 6/6 em 1280×720 EN e 1920×1080 PT | `AUTOTEST_ONLY=hudlayout AUTOTEST_SEED=12345 AUTOTEST_SIZE=...` |
| Q14 Meteoro | `ea14426` | 11,9–12,1% branco puro (1ª pessoa) | 7,0–8,7%, mesmo volume de efeitos | `AUTOTEST_ONLY=meteor AUTOTEST_SEED=12345` |
| Q02 Testes | `c806dec` | buffs "passavam" com dano do sol; falhas de cliente davam BUILD SUCCESSFUL | 100 contratos; 9 técnicas desligadas → 9 reprovadas; veredito do cliente | `gradlew runGameTestServer` |
| Q03 Visão | `302abfa` | menu e páginas prometiam servidor oficial | menu descreve a campanha; páginas sem servidor/metas | `AUTOTEST_ONLY=title` (sem seed) |

Comum a todos: `gradlew build runGameTestServer --offline` → 43/43. Os cenários de cliente gravam
`autotest-result.txt` no diretório do jogo e o Gradle reprova qualquer resultado diferente de PASS/NO_CHECKS.
Não implementado nesta etapa (como pedido): Poseidon, Hades, armaduras Divinas jogáveis e sistemas novos grandes.

---

## Q01 — Coleção utilizável

**Estado:** implementado; validado por GameTest e por cliente roteirizado. Falta sessão humana com drop real e
teste com dois jogadores em servidor dedicado.

### Problema reproduzido
Confirmado pelo código (base `99a4d98`): `HousesManager.giveCloth` e a roleta colocam a armadura em
`PlayerData.collection`, o Álbum só desenha a coleção, e o único pedido de rede do Santuário (`HubAction`) aceita
apenas `"reroll"`. Não havia payload, botão nem comando sem OP para vestir uma armadura da coleção. A promessa do
DESIGN (Reroll: "podem ser trocadas no Santuário sem reroll") não estava cumprida. Além disso, a Armadura de Lagarto
oferecida ao vencer Misty só entrava na coleção se o jogador aceitasse vesti-la naquele momento.

### Causa
Coleção (álbum) e troca de armadura foram feitas em etapas diferentes; a troca ficou só na roleta/Pedra do Destino.

### Correção
- `armor/ArmorCollection` (servidor): valida vivo, armadura existente, **na coleção**, diferente da atual, sem escolha
  de roleta pendente e **dentro do Santuário** (overworld, até `collectionSwapRadius` = 64 blocos da praça; config
  SERVER). Veste com `ArmorManager.switchArmor` sem tocar em nível, XP, pontos, atributos, técnicas liberadas por nível,
  maestria (é por técnica) ou recargas (por técnica; trocar e voltar não zera recarga).
- Payload novo `WearCollected` registrado em `ModNetwork` (único ponto de registro).
- Álbum: clique numa armadura conquistada veste; a atual tem moldura branca/dourada e ✔; dica "Clique para vestir
  (no Santuário, sem gastar Pedra do Destino)"; não obtidas explicam como conquistar. Recusas aparecem no chat (PT/EN).
  O contador da coleção saiu de cima da última linha de retratos.
- Lagarto oferecido ao vencer Misty entra na coleção mesmo que o jogador mantenha a sua armadura (foi conquistado).
- A roleta continua sendo a forma de ganhar armaduras novas; a troca só usa o que já é do jogador.

### Evidências
- Antes: confirmado pelo código (ver "Problema").
- Depois, confirmado por teste automatizado: GameTest `collectionWear` — recusa armadura não obtida, id desconhecido,
  fora do Santuário e com escolha pendente; aceita a obtida; nível 12, pontos, atributos e maestria iguais; mesma
  armadura duas vezes é recusada; volta para Pégaso; coleção, nível, maestria e armadura sobrevivem a salvar/carregar
  os dados (equivalente ao relog). Resultado: 43/43 GameTests.
- Depois, observado no jogo (cena roteirizada, seed 12345, 1280×720, EN): cenário `AUTOTEST_ONLY=collection`.
  Fixture marcada no log: Leão colocado na coleção como se viesse das Casas. Daí em diante, só cliques reais no Álbum
  (`KnightMenuScreen.mouseClicked`). Em Rodório: recusado, continua Pégaso. No Santuário: Leão vestido, peças no corpo,
  nível 14 e maestria mantidos. Novo clique em Pégaso: volta, Leão continua na coleção. `RESULT PASS (5 checks)`.
  Imagens: [recusa](evidencias/q01/collection_refused_album.jpg), [vestida no Álbum](evidencias/q01/collection_worn_album.jpg),
  [terceira pessoa](evidencias/q01/collection_worn_3p.jpg), [volta](evidencias/q01/collection_back_album.jpg),
  [log](evidencias/q01/client-log.txt).

### Testes executados
`gradlew build runGameTestServer --offline` (43/43); `runClientAutotest` cenário `collection` com
`AUTOTEST_SEED=12345` em `run/validacao-q01`.

### Limitações restantes
- Não houve drop real nas Casas nem sessão humana; o cliente roteirizado usa teleporte e invulnerabilidade.
- Não testado com dois clientes nem servidor dedicado (o pedido é validado no servidor, mas a sessão não foi feita).
- Relog validado por salvar/carregar o attachment no GameTest, não por desconectar o cliente.
- Decisão de design tomada: na troca pela coleção os pontos **não** são devolvidos (atributos são do jogador). Quem quiser
  redistribuir continua usando o reroll. Registrado no DESIGN.
- A tooltip das capturas mostra a posição do mouse real do sistema, não a célula clicada (artefato do roteiro).
- As capturas também mostram o toast vanilla cobrindo as abas do menu (tratado em Q04).

---

## Q13 — Terreno do Santuário

**Estado:** implementado; medido em 5 seeds (12345, 1, 42, 777, 8675309) antes e depois, com o mesmo cenário e a
mesma régua. Depois: as 5 seeds passam nas 5 verificações. Falta: visita humana e mundos já existentes (ver limitações).

### Problema reproduzido
Observado no jogo (cenário roteirizado `hubterrain`, código base `f58f2dc`, seed 12345 e mais 4): o hub era um disco
plano encaixado no relevo sem transição. Medido no servidor (raio de 54 blocos):

| Seed | Terra/rocha solta no ar | Rocha sobre o gramado | Células de paredão (≥3) | Superfície sem luz do céu | Degraus na estrada (últimos 54 blocos) |
| --- | --- | --- | --- | --- | --- |
| 12345 | 61 | 229 | 1184 | 620 | 6 |
| 1 | 240 | 954 | 1094 | 163 | 1 |
| 42 | 92 | 1496 | 1179 | 22 | 43 |
| 777 | 219 | 8885 | 1779 | 0 | 12 |
| 8675309 | 1653 | 13572 | 1843 | 0 | 38 (+1 buraco sob a escadaria) |

Nas imagens: paredões verticais de pedra cortados ao redor do gramado, fachadas e escadaria das 12 Casas entrando
na montanha, morros flutuando, a estrada de Rodório com degraus e terra de caminho por cima do arco de mármore.

### Causa
- `SanctuaryHub.ground` só aplainava um disco e "misturava" a borda com uma faixa estreita; rocha acima do gramado
  e buracos embaixo ficavam. O resto do relevo (até 90 blocos) não era tratado.
- A estrada era refeita sobre o relevo natural sem limite de inclinação, e pavimentava por cima de blocos construídos.
- Ao remover dezenas de milhares de blocos de uma vez, o motor de luz deixava faces a céu aberto com luz do céu 0
  (encostas pretas atrás da escadaria; confirmado no servidor: `sky=0` sem nenhum bloco acima).

### Correção
- `world/Terrain` (novo): distingue o que o gerador fez (pedra, terra, areia, plantas, árvores, água) do que foi
  construído. Só o natural é cortado ou coberto.
- `SanctuaryHub.ground` reescrito como um lugar planejado: platô na altura da praça até 46 blocos (gramado,
  preenchido até o chão firme), depois rampa de no máximo 1 bloco por bloco de volta ao relevo até 90 blocos; buracos
  e marquises sob a superfície da rampa são fechados; coluna com algo construído é deixada como está (registrada no
  log). Suportes da escadaria e do templo descem até o chão.
- Estrada de Rodório: no trecho do Santuário é nivelada (no máximo 1 bloco por bloco, cortando/aterrando só o
  natural) e nunca pavimenta blocos construídos.
- Ao fim da construção do hub, os chunks são iluminados de novo e reenviados a quem já os vê.
- Mundos existentes: o hub é construído uma vez (flag `sanctuary_hub`). **Nada muda num mundo onde o hub já existe**;
  só o comando de administrador `/cosmocraft hub` reconstrói. **Correção (06/12/2026, auditoria E01):** a frase anterior dizia que ele não remove blocos construídos, o que não era garantido; agora `/cosmocraft hub` só explica o escopo e pede backup, `/cosmocraft hub confirm` reconstrói substituindo os blocos da área, mas nunca blocos com conteúdo (baús, barris, fornalhas, placas); GameTest `hubRebuildKeepsContainers`.

### Evidências
- Depois (mesmo cenário, mesmas seeds): 0 blocos soltos, 0 rocha sobre o gramado, 0 degraus de 2+ nos caminhos
  para os 7 lugares e na estrada, 0 buracos sob a escadaria, 0–1 superfície sem luz; paredões 184–577 (era
  1094–1843; o que resta é relevo natural íngreme fora da rampa). `RESULT PASS (5 checks)` nas 5 seeds.
- Custo: 9.662–15.123 colunas tratadas em 295–815 ms, uma vez por mundo, depois que o chão foi gerado em segundo plano.
- Seed 8675309: uma vila vanilla na encosta foi preservada (o log lista as colunas mantidas: escadas de carvalho,
  plantações, feno).
- Imagens (antes à esquerda/depois): [gramado seed 12345](evidencias/q13/comparar_12345_gramado.jpg),
  [aérea seed 777](evidencias/q13/comparar_777_aereo.jpg); aéreas de cada seed `antes_<seed>_air_nw.jpg` /
  `depois_<seed>_air_nw.jpg` e outras vistas da 12345 na pasta [q13](evidencias/q13/); números em
  [metricas.txt](evidencias/q13/metricas.txt).
- Régua: as medidas de caminho foram corrigidas durante a tarefa (a primeira versão contava arcos e telhados como
  chão). A linha de base acima foi medida de novo com a régua final, no código antigo (worktree em `f58f2dc`).

### Testes executados
`bash tools/hub-terrain-seeds.sh <dir> <tag> 12345 1 42 777 8675309` (cenário `hubterrain`, 1280×720, diretório
descartável) no código antigo e no novo; `gradlew build runGameTestServer --offline`.

### Limitações restantes
- Não houve visita humana a pé; as imagens são de câmera roteirizada.
- Mundos já criados mantêm o hub antigo. Reconstruir com `/cosmocraft hub` aplica o terreno novo, mas num mundo de
  sobrevivência uma construção do jogador feita só de terra/pedra natural seria tratada como relevo.
- A rampa de 1:1 vira uma encosta larga em seeds montanhosas (8675309); visualmente é uma tigela gramada, não um
  vale natural. Relevo íngreme além de 90 blocos não é tratado.
- A estrada passa por água como aterro de terra no trecho nivelado.

---

## Q04 — Interface inicial (tutorial × rastreador de missão)

**Estado:** implementado; validado por cliente roteirizado em 1280×720 (inglês) e 1920×1080 (português), escalas de
interface automática, 2, 3 e 4, com o aviso de tutorial, dois avisos empilhados e barra de chefe. Falta sessão humana
com perfil realmente novo.

### Problema reproduzido
Observado no jogo (cenário `hudlayout`, seed 12345, código base `8acb7e6` com instrumentação que só anota a posição
do quadro): o aviso vanilla "Move with W, A, S and D" (160×32 no canto superior direito) cobre o topo do rastreador,
que fica sempre em y=6. **5 de 6 verificações falham** nas duas resoluções/idiomas (todas as escalas e a pilha de
avisos com barra de chefe).

### Causa
`QuestHud` desenhava sempre no mesmo lugar do canto superior direito, que é a faixa dos avisos (toasts) do Minecraft;
não sabia que havia avisos nem barras de chefe na tela.

### Correção
- `QuestHud.trackerY`: o rastreador desce para baixo dos avisos visíveis (32 px por aviso) e, se encostaria na barra
  de chefe, para baixo das barras; volta ao topo quando eles somem, deslizando em vez de pular. Nada do Minecraft é
  escondido. Nas dungeons mantém o espaço da barra de chefe como antes.
- Textos longos (português, escala grande) quebram linha dentro de uma largura máxima (45% da tela, até 200 px), em
  vez de sair do quadro.
- Acesso de leitura (mixins `ToastComponentAccessor`, `BossHealthOverlayAccessor`) aos espaços ocupados pelos avisos
  e às barras de chefe.

### Evidências
- Antes/depois (esquerda/direita, mesmo cenário): [1280×720 EN escala auto](evidencias/q04/antes_depois_1280x720_en_us_gui0_toast.jpg),
  [1280×720 EN dois avisos + barra de chefe](evidencias/q04/antes_depois_1280x720_en_us_stack.jpg),
  [1920×1080 PT escala 2](evidencias/q04/antes_depois_1920x1061_pt_br_gui2_toast.jpg),
  [1920×1080 PT dois avisos + barra](evidencias/q04/antes_depois_1920x1061_pt_br_stack.jpg); outras escalas e a
  volta ao topo em `depois_*.jpg`; todas as verificações em [verificacoes.txt](evidencias/q04/verificacoes.txt).
- Depois: `RESULT PASS (6 checks)` nas duas configurações; o Gradle registrou `Client autotest PASS: checks=6, steps=17/17`.

### Testes executados
`runClientAutotest` cenário `hudlayout` (`AUTOTEST_SEED=12345`, `AUTOTEST_SIZE=1280x720` com `lang:en_us` e
`1920x1080` com `lang:pt_br`, diretórios `run/validacao-q04-*`), no código antigo e no novo; `gradlew build`.

### Limitações restantes
- O perfil de teste já tinha feito o tutorial: o cenário adiciona o mesmo aviso de movimento que um jogador novo vê.
  Não foi feita sessão com perfil novo de verdade nem com outros mods que desenham no mesmo canto.
- A janela de 1920×1080 ficou 1920×1061 (barra de título do Windows).
- Com o aviso na tela, o rastreador fica ~30 px mais baixo; não foi medido se isso cobre algo do jogo naquele ponto.

---

## Q14 — Legibilidade do Meteoro de Pégaso

**Estado:** implementado só na parte visual; medido por cliente roteirizado (plano aberto e Santuário, 1ª e 3ª
pessoa, 3 usos cada, alvos com IA em movimento, HUD ligado, sem shaders). Falta o olhar humano em vídeo/tempo real.

### Problema reproduzido
Observado no jogo (cenário `meteor`, seed 12345, 1280×720, código base `41267c3`): em primeira pessoa, nos primeiros
quadros da rajada, os núcleos brancos de dezenas de socos e as esferas brancas de impacto se somam num clarão em volta
da mira; o zumbi a 8 blocos some dentro dele. Medida: 11,9% do centro da tela (40%×50%) em branco puro, em média, nos
9 quadros de 1ª pessoa no plano aberto (máximo 18%).

### Causa
Os efeitos usam mistura aditiva: cada soco tinha cabeça branca (3 em cada 4), núcleo branco do tamanho do próprio
brilho, fio branco largo no rastro e uma esfera branca ao morrer. Muitos juntos saturam em branco, qualquer que seja a
cor do Cosmo.

### Correção (só visual; dano, número de socos, alcance, recarga, som, constelação e punhos de luz mantidos)
- `ObjectScripts` "pegasus_meteor": cabeças na cor do Cosmo clareada (branco só 1 em cada 6), um pouco menores e
  mais transparentes; esfera de impacto na cor clareada e menor; em 1ª pessoa os socos saem de um anel em volta da
  mira (o centro do círculo fica livre), em 3ª pessoa o círculo continua cheio.
- `CosmoProjectileRenderer` (estilo METEOR): núcleo branco com 55% do tamanho e 85% de opacidade dentro do brilho
  colorido; fio branco do rastro mais fino.
- `ProjectileVisuals` (estilo METEOR): o primeiro ponto de brilho do rastro passa de branco para a cor clareada.
- Cenário `meteor` ganhou duas verificações: branco médio em 1ª pessoa no plano < 10% e volume de efeitos ≥ 110
  objetos (para a legibilidade não ser comprada tirando o espetáculo).

### Evidências
- Medidas lado a lado em [medidas.txt](evidencias/q14/medidas.txt). Média do branco puro em 1ª pessoa no plano:
  **antes 11,9% → depois 7,0% e 8,7%** (duas rodadas; há variação aleatória). Objetos de efeito: 121–127 antes e
  depois. Em 3ª pessoa no plano: 9,9% → 9,7% (praticamente igual). No Santuário, 1ª pessoa: 3,1% → 2,4%.
- Código antigo com as verificações novas: `CHECK FAIL meteor 1p: middle of the screen readable (0.121)`, `RESULT FAIL` — o Gradle reprova a execução.
- Imagens antes/depois (esquerda/direita), mesmo uso: [1ª pessoa, quadro 3](evidencias/q14/antes_depois_flat_1p_c0_f3.jpg),
  [quadro 5](evidencias/q14/antes_depois_flat_1p_c0_f5.jpg), [quadro 8](evidencias/q14/antes_depois_flat_1p_c0_f8.jpg),
  [3ª pessoa](evidencias/q14/antes_depois_flat_3p_c0_f5.jpg), [Santuário 1ª](evidencias/q14/antes_depois_hub_1p_c0_f5.jpg)
  e [3ª](evidencias/q14/antes_depois_hub_3p_c0_f5.jpg).

### Testes executados
`runClientAutotest` cenário `meteor` (`AUTOTEST_SEED=12345`, 1280×720) no código antigo e no novo;
`gradlew build runGameTestServer --offline` com o código final (o Meteoro continua passando no GameTest próprio e no contrato DAMAGE do Q02; a mudança é só no cliente).

### Limitações restantes
- A medida é de pixels brancos no centro; não mede se um jogador acha o golpe mais bonito ou forte. Precisa de vídeo
  e de opinião humana.
- A 3ª pessoa praticamente não mudou: o brilho em volta do corpo (aura + saída dos socos) continua cobrindo parte do
  alvo colado no jogador.
- O núcleo menor do projétil METEOR vale também para quem usa o mesmo estilo (Garra e Meteoro da Águia, Cavaleiros
  Negros, lutadores da arena): ficam um pouco menos brancos.
- Não foi testado com shaders externos nem com qualidade de partículas reduzida.

---

## Q02 — Confiabilidade dos testes

**Estado:** implementado; os 100 contratos rodam nos GameTests (43/43) e o desligamento proposital de 9 técnicas
foi detectado. Falta: os contratos medem a função no servidor, não a leitura visual nem o equilíbrio.

### Problema reproduzido
Confirmado pelo código (base `f58f2dc`): `SelfTests.armorTest` só reprovava se houvesse exceção no agendador; o
dano por técnica era apenas escrito no log. Leitura do log de antes: técnicas de buff apareciam com "dano" 2–5
(ex.: `pegasus_burning_cosmo`), que era o boneco zumbi queimando ao sol — ou seja, o número nem media a técnica.
`ClientAutoTest.tick` capturava a exceção de um passo e seguia; ações no servidor (`server(...)`) eram silenciosamente
puladas sem jogador; muitos cenários terminavam sem veredito e o Gradle sempre terminava com sucesso.
`rouletteOdds` usava uma faixa fixa (5–8,5% de Ouro) que não dependia da configuração.

### Causa
A suíte começou como teste de fumaça ("não quebra") e passou a ser lida como aceite de função.

### Correção
- `core/TechniqueContracts`: tabela explícita das 100 técnicas com o que cada uma tem de provar: DAMAGE (o alvo
  perde vida), CONTROL (efeito de controle ou alvo preso — detectado empurrando o boneco e vendo se volta), TURN (o
  monstro deixa de mirar no jogador — Satã Imperial), MOVE (o jogador anda ≥ 2,5 blocos), REDUCE (o evento real de
  dano do mod reduz o golpe de um monstro), BLOCK_PROJECTILE (o evento real de projétil cancela uma flecha), EMPOWER
  (multiplicador de dano > antes), THORNS (quem bate se fere), MOBILITY (salto + queda lenta), MARKS (marcas da
  Agulha Escarlate), PASSIVE (não pode ser usada; o renascimento tem GameTest próprio). Buffs e passivas não
  precisam dar dano.
- `SelfTests.armorTest` reescrito: zumbi-alvo com capacete (sem queimar ao sol), efeitos e buffs limpos entre
  técnicas, movimento do cliente emulado (um FakePlayer não se move sozinho), confirma que a técnica foi usada
  (recarga iniciada), lista todas as quebras e reprova. Uma técnica sem linha na tabela também reprova. Todos os
  passos agendados no início (agendar de dentro de um passo derruba o servidor de testes — encontrado nesta etapa).
- `rouletteOdds`: a chance esperada de cada raridade vem dos pesos em vigor na configuração (ignorando raridades sem
  armaduras), tolerância de 5 desvios-padrão; agora também confere Bronze e Prata.
- `ClientAutoTest`: falha de passo e falha de ação no servidor contam como falha; contadores seguros entre as duas
  threads; ao fechar o jogo (também depois de crash) grava `autotest-result.txt` na pasta do jogo com
  `PASS` / `FAIL` / `INCOMPLETE` (roteiro não chegou ao fim) / `NO_CHECKS` (só capturas). `build.gradle` faz
  `runClientAutotest` falhar se o arquivo faltar ou não for `PASS`/`NO_CHECKS`.
- CI (`.github/workflows/build.yml`): passo `runGameTestServer` depois do build.
- Duas correções que os contratos revelaram:
  - Teletransporte de Áries: no teste o jogador não se movia (MOVE 0,0) porque a conexão falsa do FakePlayer ignora
    `teleportTo`. No jogo real funcionava. A técnica agora também grava a posição no servidor (`moveTo` antes de
    `teleportTo`), idêntico para o jogador real e verificável pelo teste.
  - Satã Imperial: o contrato inicial (CONTROL) estava errado para monstros; a função real é virar o alvo contra
    outra criatura. Contrato TURN criado.

### Evidências
- Antes: confirmado pelo código e pelo log de antes (dano de buff = sol).
- Depois, confirmado por teste automatizado: `gradlew build runGameTestServer` com o código final — `All 43 required tests passed`, cada armadura
  registra `contracts: all kept` e o dano como leitura. Chances da roleta: Bronze 0,696 / Prata 0,253 / Ouro 0,051
  contra 0,70 / 0,25 / 0,05 da configuração.
- Prova de que o teste pega regressão (patch temporário, não commitado, que pulava `execute` de 9 técnicas):
  `14 required tests failed`, com o motivo certo em cada uma — `pegasus_meteor: DAMAGE (0.0)`,
  `dragon_shield: REDUCE, BLOCK_PROJECTILE`, `cygnus_ice_coffin: DAMAGE, CONTROL`, `leo_lions_heart: EMPOWER`,
  `lizard_agility: MOVE (0.0)`, `pisces_rose_thorns: THORNS`, `scorpio_restriction: CONTROL`,
  `eagle_flight: MOBILITY`, `gemini_demon_emperor_fist: DAMAGE, TURN`. (Os outros 5 reprovados são testes próprios
  dessas técnicas, como o do Meteoro.) Log: [q02-neutralized.log](evidencias/q02/q02-neutralized.log).
- Veredito do cliente, observado nas execuções desta etapa: com o código antigo, `hubterrain` (Q13), `hudlayout` (Q04) e `meteor` (Q14) gravaram `FAIL` e o Gradle terminou com `Client autotest FAIL` / `BUILD FAILED`; com o código novo, `Client autotest PASS: checks=6, steps=17/17` (hudlayout) e `checks=2, steps=91/91` (meteor). Antes desta mudança as mesmas falhas terminavam com `BUILD SUCCESSFUL`. Um cenário só de capturas termina `NO_CHECKS` (aceito, mas identificado). O caso `INCOMPLETE` (jogo fechado/crash antes do fim) foi conferido pelo código, não provocado.

### Testes executados
`gradlew build runGameTestServer --offline` (43/43); execução com as 9 técnicas neutralizadas (14 reprovados);
cenários de cliente citados acima.

### Limitações restantes
- Os contratos provam a função no servidor contra um alvo parado a 2,5 blocos. Não medem alcance máximo, área,
  acerto em alvo em movimento, equilíbrio de dano nem a parte visual.
- O teste de teletransporte prova que o jogador sai do lugar, não que nunca entra numa parede (o código procura
  espaço livre, mas não há cenário com obstáculos).
- Renascimento da Fênix continua coberto pelo GameTest próprio, não pelo contrato.
- A CI só roda os GameTests; os cenários de cliente precisam de tela e continuam manuais (com veredito gravado).

---

## Q03 — Alinhamento da visão

**Estado:** implementado; menu validado em inglês e português, com configuração limpa e com a configuração antiga.
Nada foi publicado.

### Problema reproduzido
Observado no jogo (cenário `title`, código base `c806dec`, português): a linha do topo do menu dizia "Servidor
oficial com eventos e prêmios, se as doações permitirem." Confirmado pelo código: `ClientConfig.showServerNotice`
(padrão ligado) e `title.cosmocraft.notice` em PT/EN. As páginas de divulgação (`PAGINA_PT.md`, `PAGE_EN.md`)
prometiam "servidor oficial com eventos e prêmios" como meta de doação; `COMO_PUBLICAR.md` apontava o jar beta.1;
o DESIGN ainda descrevia o Lançamento 1 como "3 Casas".

### Causa
Documentação e textos acumulados de fases anteriores, sem reconciliar com a visão atual (`docs/VISAO_E_QUALIDADE.md`:
singleplayer e multiplayer privado, sem servidor oficial previsto).

### Correção
- Menu: a linha agora descreve a campanha — PT "Campanha completa até a Batalha das 12 Casas • Sozinho ou com
  amigos", EN "Full campaign up to the Battle of the 12 Houses • Solo or with friends". A opção passou a se chamar
  `showTitleNotice` (a antiga `showServerNotice` é descartada sozinha pelo NeoForge ao abrir uma configuração velha).
- Botões de apoio e Discord continuam como estavam: só aparecem se `supportUrl`/`discordUrl` forem preenchidos.
  Nenhuma monetização nova.
- Páginas PT/EN: seção de apoio sem servidor oficial, sem metas de doação e sem datas; pergunta nova "Single ou
  multiplayer?" explicando que a campanha funciona sozinho ou com amigos em servidor privado/LAN.
- `COMO_PUBLICAR.md`: nome do jar pela versão atual (`beta.2`, lida de `gradle.properties`) e lembrete de não
  prometer servidor, prêmios nem datas.
- DESIGN: nota datada "Visão vigente" na monetização e nota datada no plano de fases (o Lançamento 1 real é a
  campanha até Saga; o plano de 3 Casas fica como histórico). ROADMAP 4.17 recebeu nota datada (texto antigo mantido).
- Cenário `title` do teste de cliente: verifica que o menu é o do Cosmocraft, que a linha não fala de servidor,
  doação ou prêmio, e grava veredito (antes ficava sem veredito por rodar fora da lista de passos); não tenta mais
  abrir um mundo pela partida rápida.

### Evidências
- [Antes × depois do topo do menu (PT)](evidencias/q03/antes_depois_topo_pt_br.jpg); telas inteiras
  `antes_menu_pt_br.jpg`, `depois_menu_en_us-limpa.jpg`, `depois_menu_pt_br-limpa.jpg`, `depois_menu_pt_br-antiga.jpg`.
- Depois: `Client autotest PASS: checks=3` nas três execuções ([verificacoes.txt](evidencias/q03/verificacoes.txt));
  com a configuração antiga, o arquivo ficou só com `showTitleNotice = true`.

### Testes executados
`runClientAutotest` cenário `title` em `run/validacao-q03-{en_us-limpa,pt_br-limpa,pt_br-antiga}`; captura do código
antigo em diretório descartável; `gradlew build`.

### Limitações restantes
- Links de apoio e Discord continuam vazios (decisão do usuário); com links preenchidos, os botões não foram
  conferidos nesta etapa.
- O DESIGN mantém o restante do texto histórico (fases, Asgard/Poseidon, Divinas) com as notas datadas; não foi
  reescrito.
- Páginas públicas não foram publicadas nem revisadas por outra pessoa.
