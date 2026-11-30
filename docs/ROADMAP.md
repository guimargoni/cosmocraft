# Roadmap de implementação

Lista de tarefas em ordem. O Claude Code marca `[x]` quando uma tarefa está pronta
(build passando e testada), e cada tarefa aponta a seção de `docs/DESIGN.md` que é a especificação.

Legenda: 🎮 = parar aqui e pedir para o usuário testar no jogo antes de seguir.

## Fase 0: Projeto base
- [x] 0.1 Baixar o MDK NeoForge 1.21.1 ModDevGradle (github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) para esta pasta, sem apagar CLAUDE.md nem docs/
- [x] 0.2 Configurar mod id `cosmocraft`, pacote `com.cosmocraft`, nome "Cosmocraft", versão 0.1.0
- [x] 0.3 Adicionar GeckoLib para 1.21.1 como dependência
- [x] 0.4 Iniciar repositório Git com .gitignore adequado e primeiro commit
- [x] 0.5 `build` e `runClient` funcionando, mod aparecendo na lista de mods 🎮

## Fase 1: Fundação (DESIGN: "Cosmo, níveis e atributos", "Movimentos universais", "Controles e interface")
- [x] 1.1 Arquivo de config (`ModConfigSpec`) com os números de balanceamento iniciais
- [x] 1.2 Data attachment do jogador: Cosmo atual/máximo, Fôlego, nível, XP, pontos, 8 atributos; persiste na morte; sincroniza com o cliente
- [x] 1.3 Regeneração de Cosmo e Fôlego no servidor
- [x] 1.4 XP por matar mobs (mobs do mod dão mais) e subida de nível com pontos; efeito de coluna de luz e som ao subir
- [x] 1.5 Aplicar os atributos via attribute modifiers (vida, dano físico, defesa, velocidade) e guardar os de Cosmo
- [x] 1.6 HUD: retrato com símbolo, barras de vida, Cosmo e Fôlego (canto superior esquerdo), seguindo o "Guia visual da interface"
- [x] 1.7 Movimentos universais iniciais: Dash e Salto de Cosmo, gastando Fôlego, com efeito visual
- [x] 1.8 Comandos de admin: definir nível, dar XP, dar pontos, resetar jogador 🎮

## Fase 2: Primeira armadura (DESIGN: "Armaduras", "Técnicas das armaduras de Bronze", "Efeitos visuais das técnicas", "Início do jogo", "Reroll")
- [x] 2.1 Registro de técnicas: custo de Cosmo, cooldown, efeito no servidor, efeito visual no cliente, teclas Z X C V B, payloads de rede
- [x] 2.2 Base de efeitos visuais reutilizável: partículas por cor de Cosmo, tremor de tela, hit-stop, câmera lenta curta, constelação no céu; opções de qualidade e de desligar tremor
- [x] 2.3 Armadura de Pégaso (modelo GeckoLib placeholder) e item urna que veste/guarda a armadura com animação
- [x] 2.4 Técnica Meteoro de Pégaso com as 4 camadas de efeito 🎮
- [x] 2.5 Demais técnicas de Pégaso (Investida, Cometa, Rolling Crash, Cosmo Ardente)
- [x] 2.6 HUD das 5 técnicas com cooldown
- [x] 2.7 Página de técnicas e status (desbloquear técnicas e gastar pontos em atributos)
- [x] 2.8 NPC Mestre e tela da roleta com raridades (chances na config), animação e anúncio de armadura de Ouro
- [x] 2.9 Pedra do Destino e reroll (mantém nível, devolve pontos, jogador escolhe entre a nova e a atual, pity) 🎮

## Fase 3: Início do jogo e Bronze completo (DESIGN: "Início do jogo", "Campanha", "Interface: menu, mapa e marcador de missão", "Hub: o Santuário")
- [x] 3.1 Menu do Cavaleiro com animação da urna e páginas (começar com Status, Técnicas, Missões, Configurações)
- [x] 3.2 Sistema de missões: quest log, rastreador no canto superior direito, marcador losango no mundo com distância
- [x] 3.3 Estátuas de Atena: ativação, mapa com estátuas liberadas, destino da missão e estátua mais próxima destacada
- [x] 3.4 Prólogo: guia, quest de fast travel (menos de 1 minuto), Mestre, roleta, primeira técnica 🎮
- [x] 3.5 Armaduras de Dragão, Cisne, Andrômeda e Fênix com suas 5 técnicas e efeitos (uma armadura por tarefa)
- [x] 3.6 Movimentos universais restantes: Esquiva, Guarda, Contra-ataque, Corrida na parede, Aterrissagem de Cosmo 🎮

### Diretrizes da campanha (pedido do usuário, 29/11/2026)
- A campanha deve ter duração considerável, como os vários arcos do anime. Lançamento 1: do prólogo até a Batalha das 12 Casas (Guerra Galáctica, Cavaleiros Negros, Cavaleiros de Prata, 12 Casas).
- Só o prólogo é curto (fast travel em menos de 1 minuto). Depois dele, os pontos de missão ficam distantes entre si (centenas de blocos), para o jogador atravessar o mapa e matar mobs no caminho.
- A Pena Celeste (item de voo, 4.9) chega no meio do Ato 1 e facilita ir a lugares que ainda não têm estátua de Atena liberada.
- Arcos seguintes (Asgard, Poseidon, Hades) podem acontecer em outro mapa ou dimensão própria (Fase 5).
- O jogo completo vai até Hades em 3 regiões (Santuário, Mar com Asgard extra, Submundo) mais um endgame com o gacha Divino (DESIGN: "Estrutura do jogo"). O Lançamento 1 é a região do Santuário (até as 12 Casas). Sagas posteriores entram depois, em atualizações.
- Ritmo em dente de serra: trecho fácil, subida, muro (chefe/dungeon no nível recomendado), recompensa grande. Desafio extra só nos modos opcionais. Todo chefe ganha teste automático de balanceamento.
- Dificuldade crescente nas dungeons a partir do tier 2: inimigos mais fortes, puzzles, parkour e chefes com mecânicas (DESIGN: "Progressão de dificuldade"). A Ilha da Rainha da Morte é a régua do nível inicial.

## Fase 4: Mundo e Lançamento 1 (DESIGN: "Mundo", "Servidor sem blocos e crafting", "Elementos de RPG", "Modos especiais", "Ordens, postos e PvP")
- [x] 4.1 Mobs: Soldado renegado e Aprendiz caçador (dia e noite, grupos pequenos nas rotas) com drops
- [x] 4.2 Cavaleiro Negro (noite, ruínas)
- [x] 4.3 Menu de criação sem bancada, fusão automática de Fragmentos e receitas próprias do mod
- [x] 4.4 Dracmas, Loja (categorias, comprar/vender 1 a 64, vender tudo)
- [x] 4.5 Itens de Cosmo com raridade e tooltip de RPG
- [x] 4.6 Dungeon tier 1 (Ilha da Rainha da Morte): altar, boss, núcleo, chave do tesouro, sala do tesouro, nota S a D 🎮
- [x] 4.6b Níveis dos mobs por região (anéis em volta do spawn, um por arco) e teto de nível 50 no MVP
- [ ] 4.7 Dificuldades Normal, Difícil e Pesadelo; grupo de até 4; nível recomendado e Bênção de Atena após 3 derrotas; teste de balanceamento do chefe da Ilha
- [ ] 4.7b Arte: retratos e ícones de técnica com a constelação desenhada no lugar dos personagens
- [ ] 4.8 Dungeon 2 do Santuário (Ruínas de Prata: puzzles, parkour, chefe com mecânica) e Ato 2 da campanha
- [ ] 4.9 Ato 1 (Guerra Galáctica) e Pena Celeste
- [ ] 4.10 Aura de Cosmo e Explosão de Cosmo
- [ ] 4.11 Primeiras 3 Casas (Áries, Touro, Gêmeos) com Relógio de Fogo e Sétimo Sentido
- [ ] 4.12 World boss a cada 30 minutos (configurável)
- [ ] 4.13 Ordens com tag no chat e placa de nome; PvP por zonas e duelos
- [ ] 4.14 Mercado entre jogadores com correio
- [ ] 4.15 Hub do Santuário (estrutura) com NPCs, áreas e o gacha da região: Estátua de Atena com o Relógio de Fogo
- [ ] 4.16 Revisão geral, balanceamento e preparação do Lançamento 1 🎮

## Fase V: Polimento visual (intercalada com as fases 3 e 4; DESIGN: "Efeitos visuais das técnicas")
- [x] V.1 Partículas próprias com brilho aditivo (orbe, faísca, pena de luz, cristal de gelo, elo de corrente, chama, estrela, anel)
- [x] V.2 Feixes e raios renderizados como geometria brilhante (não partículas enfileiradas)
- [ ] V.3 Animações do corpo do jogador nos golpes (soco, braços cruzados, mãos sobre a cabeça)
- [ ] V.4 Modelo próprio por armadura (asas do Pégaso, escudo do Dragão, chifres de Áries e Touro, elmo de Gêmeos...) e animação de montagem saindo da urna
- [ ] V.5 Shaders de tela: tingimento dourado do Sétimo Sentido e flash das supremas

## Fase 5: Região do Mar (Poseidon, com Asgard extra)
Planejar em detalhe ao terminar a fase 4: região 50–75, gacha das Escamas (Pilar Central) e dos Robes (Yggdrasil), 3 dungeons + raide dos 7 Pilares, Generais Marinas com mecânicas.

## Fase 6: Região do Submundo (Hades)
Região 75–100, gacha das Súplicas (Muro das Lamentações), 3 dungeons + raide, Juízes, Hypnos e Thanatos (mecânica dos gêmeos), Hades.

## Fase 7: Endgame
Gacha Divino (Templo Divino: Kamui de Atena, Poseidon, Hades, Odin), world bosses, modos Pesadelo e conteúdo repetível.

## Registro de progresso
(O Claude Code adiciona aqui uma linha por tarefa concluída: data, tarefa, observações.)

- 29/11/2026 — 0.1: MDK 1.21.1 ModDevGradle (NeoForge 21.1.268, Gradle 9.2.1) mesclado na pasta; README do MDK renomeado para `MDK_README.md`. JDK 21 (Temurin 21.0.13) instalado via winget.
- 29/11/2026 — 0.2: mod id `cosmocraft`, pacote `com.cosmocraft`, nome "Cosmocraft", versão 0.1.0. Classes de exemplo do MDK mantidas como placeholder (`Cosmocraft`, `CosmocraftClient`, `Config`); `pt_br.json` criado.
- 29/11/2026 — 0.3: GeckoLib 4.9.5 (`geckolib-neoforge-1.21.1`, repositório Cloudsmith) como dependência obrigatória. Build e runClient OK: Cosmocraft e GeckoLib carregados no log; falta o teste do usuário (0.5).
- 29/11/2026 — 0.4: repositório Git (branch main) com .gitignore do MDK + logs e segredos; primeiro commit.
- 29/11/2026 — 0.5: build e runClient OK; Cosmocraft e GeckoLib carregam (teste do usuário pendente).
- 29/11/2026 — Fase 1 (1.1–1.8): `CosmoConfig` (SERVER, sincronizada) com todo o balanceamento; `PlayerData` em attachment (copyOnDeath, sync por payload); regen de Cosmo (2× parado) e Fôlego; XP por kill (mobs do mod ×3, bosses ×10) com coluna de luz ao subir; 8 atributos via attribute modifiers; HUD com retrato, vida, Cosmo, Fôlego, XP e pontos; Dash (Alt ou Shift duplo) e Salto de Cosmo; comandos `/cosmocraft level|xp|points|reset|armor|refill|unlockall|master|info`.
- 29/11/2026 — Fase 2 (2.1–2.9): registro próprio de técnicas (`cosmocraft:techniques`, uma classe por técnica), teclas Z X C V B, maestria (5 níveis); efeitos com as 4 camadas (preparação com constelação atrás do jogador, execução, impacto com tremor + hit-stop no alvo + zoom curto, rastro no chão), constelação no céu e câmera lenta real nas supremas (só singleplayer), qualidade de partículas e tremor desligável; modelo GeckoLib placeholder compartilhado (textura por armadura) e urna que veste/guarda (R) com efeito de montagem; Menu do Cavaleiro (K/J) com Status e Técnicas; Grande Mestre (aparece na 1ª entrada) com diálogo e roleta animada; Pedra do Destino com escolha nova/atual, devolução de pontos e pity de 10.
- 29/11/2026 — 3.5 adiantada: Dragão, Cisne, Andrômeda e Fênix com as 5 técnicas cada. Extra do Lançamento 1: armaduras de Ouro de Áries, Touro e Gêmeos com 5 técnicas cada (as Casas/dungeons em si continuam na 4.11). Prata ainda sem armaduras: a roleta ignora o peso de Prata até existir uma.
- 29/11/2026 — Testes: 12 GameTests (`gradlew runGameTestServer`: todas as 40 técnicas contra um alvo, chances da roleta, reroll, Renascer da Fênix, XP) e autoteste visual do cliente (`gradlew runClientAutotest`, screenshots em run/screenshots). Artes (retratos e 40 ícones) geradas com a API de imagens via `tools/gen-images.mjs` + `tools/ResizeArt.java`; modelo/texturas placeholder por `tools/GenAssets.java`.
- 29/11/2026 — V.1 e V.2: 8 partículas próprias (orbe, faísca, pena, cristal, elo, chama, estrela, anel) com mistura aditiva e brilho máximo, sprites gerados em `tools/GenAssets.java`; feixes (Trovão Aurora, Execução Aurora, Grande Chifre, Golpe Fantasma, Extinção Estelar...) renderizados como fitas de luz com núcleo branco. Partículas a menos de 3 blocos da câmera são ignoradas e há no máximo 1 clarão por tick.
- 29/11/2026 — Fase 3 (3.1–3.4, 3.6): Menu do Cavaleiro com animação da urna abrindo e páginas Status, Técnicas, Missões (rastrear) e Opções (qualidade de partículas, tremor, etc., salvas na config do cliente). Sistema de missões (`quest/`: objetivos falar, ativar estátua, viajar, despertar, técnica, matar, nível; recompensas em XP/pontos), rastreador no canto superior direito, losango dourado no mundo com distância (só olhando na direção) e seta na borda da tela. Estátuas de Atena como entidades (funcionam em Aventura), mapa com estátuas ativadas/apagadas, destino da missão, distância de cada estátua até ele e a mais próxima em dourado; viagem pelo mapa ou tecla M (recarga configurável). Prólogo montado automaticamente no mundo novo (guarda + estátua de Rodório no spawn, estátua do Santuário + Grande Mestre a 220 blocos, configurável) com a cadeia guarda → estátua → viagem → Mestre → roleta → primeira técnica → "Treino de campo". Movimentos: esquiva no dash (nível 5, esquiva perfeita dá Cosmo), guarda com botão direito de mão vazia (nível 10), contra-ataque na guarda no instante do golpe (nível 12, provisório até existir o treino com um mestre), corrida na parede (nível 15) e Aterrissagem de Cosmo com Shift no ar (nível 20). GameTest do prólogo inteiro (13 testes passando). Esquiva, guarda, parede e aterrissagem compilam e rodam no servidor, mas ainda não foram testados jogando.
- 29/11/2026 — Efeitos e sons (pedido do usuário: efeitos com cara de anime, não de partícula de Minecraft, e bons sons). Visual: projéteis desenhados como luz (núcleo brilhante, clarão girando e rastro em fita), anéis de onda de choque e clarões de explosão renderizados, aura em pilar de luz em volta do corpo (carga, buffs, nível, montagem da armadura, renascer), vinheta na cor do Cosmo ao carregar, clarão de tela em impactos fortes e o mundo escurecendo nas supremas (o golpe continua brilhando), gemas e frisos das armaduras brilhando no escuro (glowmask do GeckoLib); opção "Clarões na tela" para desligar. Som: 35 efeitos sonoros próprios sintetizados por código em `tools/synth-sounds.mjs` (carga e carga suprema com coral, meteoros, raios, gelo, fogo, corrente, dragão, impactos leves/fortes, explosão cósmica, montagem da armadura, fanfarra do Ouro, estátua, teleporte, roleta, menu...), misturados com sons do Minecraft; legendas em pt/en. Sem vozes de personagens (decisão do usuário).
- 29/11/2026 — Revisão golpe a golpe (pedido do usuário: os golpes devem parecer os do anime e o som não pode soar a laser). Meteoro de Pégaso com 30 meteoros grossos de cauda curta e as 13 estrelas acendendo uma a uma na preparação; Cólera do Dragão com dragão serpenteando em espiral; Cem Dragões com corpos ondulantes; Escudo do Dragão como disco de luz e Parede de Cristal como parede hexagonal (só os outros veem em primeira pessoa); Pó de Diamante como rajada em cone de cristais, neve e névoa; Grande Chifre como muralha de pressão em leque; Ave Fênix maior, com asas de chama batendo. Sons refeitos sem tons eletrônicos: soco cortando o ar, rugido de energia nos raios, vento na carga, rajada gelada. Próximo passo combinado: objetos 3D (dragão, touro dourado, punho de energia, gelo de verdade).
- 29/11/2026 — V.3 parcial: sistema de objetos 3D animados (`client/fx3d`: malhas em cubos com sombreamento, objetos com movimento, giro, crescimento e fade, render types aditivo e translúcido) e um roteiro por técnica em `ObjectScripts`: punhos de luz no Meteoro, asas no Pégaso, cavalo alado no Cosmo Ardente, dragão em espiral, escudo redondo, tatuagem do dragão, cristais de gelo de verdade, esquife que estilhaça, correntes com elos e ponta triangular, ave fênix com asas batendo, chamas, estrelas, parede de cristal hexagonal, silhueta no teletransporte, touro dourado investindo, punho gigante da Nova Titânica com rochas, espelhos de Gêmeos, portal de Outra Dimensão, triângulo dourado e planetas da Explosão Galáctica. Projéteis desenhados com modelo (cabeça e corpo de dragão, ave, estrela, cristal, esfera, corrente). Regra registrada: todo golpe novo ganha o seu roteiro.
- 29/11/2026 — 4.1 e 4.2: Soldado renegado (dia e noite, grupos de 2–3, espada, solta Fragmento de Estrela, Erva de Rodório e pepitas), Aprendiz caçador (só de dia, mantém distância e atira flechas de Cosmo) e Cavaleiro Negro (só à noite, mais raro, armadura negra GeckoLib com brilho roxo, Meteoro Negro com punhos sombrios e Investida Sombria, solta Fragmentos Sombrios). Spawn natural com chance configurável de dia e de noite, nunca a menos de 48 blocos (configurável) das estátuas de Atena; ovos de spawn no criativo. Itens: Fragmento de Estrela, Fragmento Sombrio e Erva de Rodório (cura e recupera Cosmo). GameTest dos monstros (14 testes passando).
- 29/11/2026 — 4.3 e 4.4: Dracmas salvos no jogador (HUD e carteira), caindo dos monstros (os do mod pagam mais; valores na config). Menu de criação próprio (tecla N, sem bancada, receitas em `CosmoRecipes`, mostra o que falta e crafta com um clique): Chave da Ilha da Rainha da Morte (9 Fragmentos de Estrela), Erva de Rodório e Essência de Cosmo (enche o Cosmo). Fusão automática: com 9 Fragmentos aparece um aviso e o botão direito forma a chave. Loja do Santuário (tecla L) com categorias Comida, Drops, Materiais e Consumíveis, comprar/vender ×1–×64, vender tudo e preços de compra e venda de cada item na config. GameTest da economia (15 testes passando).
- 29/11/2026 — 4.5: Itens de Cosmo (amuleto, bracelete, relíquia) com raridade Comum/Raro/Épico/Lendário, 1 a 4 atributos sorteados (Cosmo máximo, Cosmo/s, redução de recarga, dano de Cosmo, vida, defesa, velocidade), nome e lore próprios, gema tingida pela raridade e brilho nos épicos+. Três espaços de equipamento (botão direito equipa, devolve o anterior), página Itens no Menu do Cavaleiro, bônus aplicados de fato. Caem de Cavaleiros Negros (15%) e raramente de soldados e caçadores; os comuns são vendidos na Loja (atributos revelados ao equipar). GameTest (16 testes passando).
- 29/11/2026 — 4.6: Ilha da Rainha da Morte numa dimensão própria (`cosmocraft:dungeons`, céu de noite, vazio embaixo), uma ilha nova por grupo: entrada, Arena 1 (soldados e caçadores), Arena 2 (Cavaleiros Negros), muralhas com portões de grade que fecham durante a luta e abrem quando a arena fica livre, arena do chefe ao pé do vulcão e sala do tesouro selada. Altar 3D (pedestal negro e dourado com cristal roxo girando) ao lado da estátua do Santuário, colocado também em mundos antigos; aceita a Chave ou 9 Fragmentos e leva até 4 jogadores próximos. Chefe Líder dos Cavaleiros Negros com barra de chefe e 3 fases (Meteoro Negro e Investida Sombria; Ave Fênix Negra e chamado de 2 Cavaleiros Negros; enfurecido com salto e onda de choque), vida escala com o grupo. Solta Núcleo da Ilha, Chave do Tesouro (abre a sala com 2 baús de loot), fragmentos, item de Cosmo e chance de Pedra do Destino. Nota S–D por tempo e mortes, Dracmas e XP pela nota, volta para casa em 45 s ou pelo altar dourado da entrada. Queda da ilha e morte voltam ao último ponto de controle. Valores na config (seção dungeons). Comando `/cosmocraft dungeon` para teste. Decisão técnica: o NeoForge mostra uma vez por mundo o aviso de "configurações experimentais" por causa da dimensão nova; basta confirmar. GameTests (18 passando) e autoteste com screenshots do altar, arenas, chefe e tesouro.
- 29/11/2026 — Correções da Ilha após teste do usuário: inimigos e chefe nascem só em chão firme e livre (sem lava, sem dentro de pilar); base do vulcão não invade mais a arena do chefe; inimigos e chefe arremessados para fora da arena ou da ilha (ou caídos na lava) voltam para dentro; chefe imune a fogo; Chave do Tesouro vai direto para o inventário de cada jogador; muros com barreira invisível até 40 blocos e também sobre o vazio (sem pular por cima nem contornar); dentro da dungeon não dá para quebrar nem colocar blocos. Som do dragão trocado pelo rugido do dragão do Minecraft (mais agudo) com som de água correndo. Atalho `Jogar Cosmocraft.bat` na pasta do projeto.
- 29/11/2026 — Correções da Ilha (2º teste do usuário): um golpe de avanço levava o jogador para além de um portão fechado e, ao morrer, ele voltava para trás de outro portão, sem alcançar os inimigos (ciclo infinito). Agora quem passa da área da etapa atual volta para a luta, e o ponto de renascimento é sempre dentro da arena em andamento. Barra de vida com nome e números acima dos monstros (verde/amarelo/vermelho, até 24 blocos, opção nas configurações; chefes usam a barra do topo). Porta do tesouro virou um portal dourado com colunas, arco, caminho de ouro, lanternas, placa flutuante e pilar de luz pulsando depois do chefe.
- 29/11/2026 — Pedidos do usuário: ao morrer na dungeon aparece a tela "Continuar na Ilha" ou "Desistir e voltar para casa" (perde a chave usada). Poções de Experiência (Menor/Comum/Maior/Suprema, XP na config) substituem o XP direto das mortes: os mobs soltam poções somando o XP que valem; clique bebe uma na hora, Shift + clique bebe todas; vendidas na Loja; pilhas de 64 no criativo para testes. Opção `xpAsPotions` na config volta ao XP direto. DESIGN atualizado. GameTest das poções (19 passando).
- 29/11/2026 — Poções de Experiência à venda na Loja (Consumíveis) por 1 Dracma por XP (10/50/200/1000) e compradas por 1/5 disso; chaves e Pedras do Destino continuam fora da Loja (decisão do usuário). Quests seguem dando XP direto.
- 29/11/2026 — 4.6b (aprovado pelo usuário): mundo dividido em anéis em volta do spawn, um por arco (0–350 blocos: Nv. 1–8; 350–800: 6–15; 800–1400: 15–28; 1400–2400: 28–50; além: 50; outras dimensões: 25), tudo na config. Todo monstro hostil ganha nível ao nascer, salvo nele: +8% de vida, +5% de dano (inclusive técnicas) e +10% de XP por nível. Barra de vida mostra "Nv. X". Mobs da Ilha nível 10; o chefe mantém os números próprios. Teto de nível do jogador agora 50 (sobe a cada saga). Decisão técnica: por enquanto as regiões são anéis por distância; quando as estruturas de cada arco forem construídas, os anéis passam a seguir os lugares delas. GameTest (20 passando).
- 29/11/2026 — Correção de crash (relatado pelo usuário): abrir o inventário do criativo fechava o jogo porque as Poções de Experiência entravam na aba com 64 unidades (o Minecraft só aceita 1). Corrigido e criado o GameTest creativeTab, que monta as abas do criativo e pegaria esse erro (21 testes passando).
- 29/11/2026 — Balanceamento (usuário no nível 31 sem vencer a Ilha). Análise do save: só a técnica 1 da Fênix desbloqueada (90 pontos foram todos para atributos) e a armadura saía ao morrer, então cada volta na dungeon era sem armadura. Correções: (1) rajadas dos monstros respeitam o tempo de invulnerabilidade do jogador, como flechas (o Meteoro Negro deixa de acertar 15 golpes cheios); (2) quem morre vestido renasce vestido; (3) ao subir de nível, aviso quando há pontos para a próxima técnica ("Nova técnica disponível... K → Técnicas").
- 29/11/2026 — Técnicas liberadas por nível (pedido do usuário): T1 nv 1, T2 nv 5, T3 nv 10, T4 nv 15, T5 nv 25 (config `unlockLevels`). Menu mostra "Nível X" nas bloqueadas; aviso e som ao liberar; pontos agora só para atributos; quem pagou técnicas com pontos recebe de volta uma vez ao entrar. GameTest unlockByLevel (22 passando) e screenshot do menu conferido.
- 29/11/2026 — Estrutura do jogo aprovada pelo usuário e registrada no DESIGN ("Estrutura do jogo"): 3 regiões até Hades com gacha próprio e marco visual, 3 dungeons + raide por região, chefes com mecânicas, arte de constelações no lugar dos personagens, monetização sem pay-to-win e regra de ritmo em dente de serra. ROADMAP reorganizado (fases 5, 6 e 7; tarefas 4.7, 4.7b, 4.8 e 4.15 ampliadas).
