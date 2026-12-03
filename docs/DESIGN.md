# Mod Cavaleiros do Zodíaco — Documento de Design

Versão de 29/11/2026

## Visão geral

Um mod RPG de Cavaleiros do Zodíaco que segue a fórmula do Black Clover Republic, trocando grimórios e magias por armaduras e técnicas de Cosmo.

- **Referência:** [Black Clover Republic](https://www.curseforge.com/minecraft/mc-mods/black-clover-republic). A versão atual roda em NeoForge 1.21.1 e foi refeita do zero (a antiga era Forge 1.16.5).
- **Plataforma:** NeoForge 1.21.1, com GeckoLib para os modelos e animações das armaduras.
- **Ferramentas:** Claude Code ou Codex para o código; Blockbench para modelos e texturas.
- **Distribuição:** gratuita (CurseForge e Modrinth), como mod de fã. A obra pertence à Toei e a Masami Kurumada, então nada de vender o mod nem vantagens ligadas a ele.

| Black Clover Republic | Este mod |
| --- | --- |
| Grimório | Armadura (urna) |
| Magia / spells | Técnicas de Cosmo |
| Mana | Cosmo |
| Mana Skin / Mana Zone | Aura de Cosmo / Explosão de Cosmo |
| Spirit Drive, modo demônio | Sétimo e Oitavo Sentido |
| Guildas | Facções (Santuário, Poseidon, Hades, Asgard) |

## O que o Black Clover Republic faz hoje

A versão atual é um RPG completo: gacha de grimórios por raridade, história com quest log, dungeons em grupo com tiers e muito loot. Fontes: a [página no CurseForge](https://www.curseforge.com/minecraft/mc-mods/black-clover-republic), a [wiki do mod](https://bcrepublic.fandom.com/wiki/BCRepublic_Wiki) (feita para a versão 1.16.5) e a sua experiência jogando.

| Sistema | Como funciona no Black Clover Republic | O que vamos usar |
| --- | --- | --- |
| Grimórios | Mais de 30 tipos de magia e mais de 200 spells. Raridades de Comum até Mítico, com reroll para tentar algo melhor | Roleta de armaduras com raridade e item de reroll |
| Personagem | Humano, elfo ou demônio, com criação de visual (cabelo, olhos, marcas). Um item refaz só o visual | Sem raças, mas com escolha de visual. O personagem não pode ser refeito |
| Começo | Quest curta de fast travel e depois o NPC que entrega o grimório (pelo seu relato) | Igual |
| História | Campanha com NPCs, diálogos e quest log com cara de páginas do grimório. Bosses como o Demônio Ancestral | Campanha do Santuário com quest log em forma de pergaminho |
| Mobs no mapa | Bandidos, lobos, magos e espadachins aparecem no caminho entre as quests, inclusive de dia (pelo seu relato e pela wiki) | Patrulhas leves entre os pontos de interesse |
| Chaves de dungeon | A primeira chave sai de 9 núcleos dropados por bandidos. O boss de cada dungeon dropa o núcleo da próxima e a chave do tesouro | Mesma cadeia de chaves |
| Dungeons | Em grupo, do tier Jungle até o Gravito. Cada tier bate mais forte e paga mais, com sala do tesouro escalonada | Dungeons por tier e dificuldade |
| Locomoção | Vassoura que voa por 2 minutos ao usar, obtida no começo do jogo (cerca de 20 minutos, pelo seu relato) | Item de voo temporário cedo, voo permanente depois |
| Loot | Mais de 70 ferramentas mágicas e armas com tooltip de RPG mostrando atributos e raridade. Estação de forja e mochilas | Itens de Cosmo com raridade e forja |
| Outros | World bosses, PvP | Igual |

Não encontrei em nenhuma fonte o que o reroll faz com o nível e os pontos do jogador. A proposta deste mod está em Reroll, logo abaixo.

## Início do jogo

**Ambientação do início (feedback do usuário, 30/11/2026):** o jogador não pode sentir que está "no meio do nada". Rodório é uma vila grega pequena em volta da estátua (praça, fonte, casas brancas de telhado laranja, barracas de mercado). Uma estrada iluminada liga Rodório ao Santuário, que tem uma entrada de mármore com colunas e a fachada do templo onde começam as 12 Casas. O treino acontece num acampamento de bandidos marcado na tela, ao lado da estrada, com 5 soldados renegados nível 1. O jogador começa com comida (16 pães, 8 carnes, 6 maçãs). Quem tem armadura aguenta 6 blocos a mais de queda sem dano, por causa do pulo alto. **Rodório com vida (pedido do usuário, 01/12/2026):** vila grega maior: praça com fonte de mármore, bancos, canteiros, sino coberto, poço e postes; rua principal de pedra rumo ao Santuário com 4 barracas de feira (toldos listrados e mercadorias à mostra); 10 casas brancas de tamanhos diferentes (algumas de 2 andares com sacada), portas azuis, telhado de telha ou terraço com varal, chaminés com fumaça e cômodos mobiliados (taverna, ferraria, padaria, costureira e casas); um pequeno templo de Atena com velas; horta, cercado de ovelhas, oliveiras, flores, gatos e galinhas. O jogador nasce na praça olhando para o guia (raio de nascimento 0). **Moradores de Rodório (pedido do usuário, 01/12/2026: "pobre de NPC"):** 11 moradores com roupa grega, nome e falas próprias: Bóreas, o ferreiro; Hélia, a padeira (na barraca de pão); Teo, o peixeiro; Dafne, a costureira; Estácio, o taverneiro (dá dicas de onde treinar); o Velho Nestor (conta a história de Atena e dos Cavaleiros, em ordem); Íris, sacerdotisa de Atena (no templo); 2 guardas na entrada leste; e as crianças Lico e Mira, que brincam na praça. De dia cada um fica no seu trabalho andando um pouco em volta; à noite vão para casa abrindo as portas (os guardas, o taverneiro e a sacerdotisa continuam no posto). Missões secundárias (aparecem como "Missão secundária"): "As carroças do ferreiro" (derrotar 6 soldados renegados; 80 Dracmas e 2 Poções de XP menores), "A farinha roubada" (derrotar 4 aprendizes caçadores; 40 Dracmas, 12 pães e 2 Ervas de Cura) e "Um recado para a taverna" (levar um recado ao taverneiro; 50 Dracmas). As duas de combate só são oferecidas a quem já tem armadura.

O jogador começa com uma quest curta que ensina o fast travel e depois recebe a armadura por roleta, como no Black Clover Republic.

1. **Chegada ao Santuário.** O jogador nasce numa área inicial com um NPC guia (um soldado do Santuário).
2. **Quest de fast travel.** O guia pede para ativar uma estátua de Atena logo ao lado e viajar até o Santuário com ela. A quest inteira leva menos de 1 minuto: o que prende o jogador é ganhar a primeira armadura.
3. **O Mestre.** Ao terminar, o jogador fala com o Mestre do Santuário, que pergunta se ele quer despertar seu Cosmo.
4. **Roleta das constelações.** Uma tela mostra as constelações girando no céu e para numa delas. Essa é a armadura do jogador, entregue dentro da urna.
5. **Primeira técnica.** Com a armadura vem a técnica 1 desbloqueada (as outras chegam com o nível) e a barra de Cosmo aparece na tela.

**Regras da roleta**

- **Qualquer armadura pode sair**, como no Black Clover Republic, até uma de Ouro logo no começo. Isso é o que deixa a roleta empolgante.
- **Raridades sugeridas:** Bronze comum (cerca de 70%), Prata rara (cerca de 25%), Ouro lendária (cerca de 5%, dividida entre as 12). Os números ficam num arquivo de configuração para ajustar depois.
- **A tela da roleta mostra a raridade** com cor e som (bronze, prata, dourado), como um gacha.
- **O personagem não pode ser refeito.** A única forma de trocar de armadura é o item de reroll ou a conquista nas dungeons.
- Comando de admin para definir a armadura de um jogador (útil para testes e servidores).
- Em multiplayer, duas pessoas podem ter a mesma armadura, para não travar servidores pequenos.

## Reroll

Proposta: o reroll troca a armadura mas mantém o nível do jogador e devolve todos os pontos para redistribuir. Assim ninguém tem medo de usar e o grind não é perdido.

- **Item:** Pedra do Destino. Cai dos bosses de dungeon (mais chance nos tiers altos) e raramente de world bosses. Nunca é vendida nem craftada.
- **Ao usar:** a roleta gira de novo com as mesmas chances. O jogador vê o resultado e escolhe ficar com a armadura nova ou manter a atual (a pedra é gasta de qualquer jeito). Isso evita a frustração de perder uma armadura boa.
- **Nível:** mantido.
- **Pontos:** todos devolvidos (atributos e técnicas). As técnicas da armadura nova começam com a T1 liberada.
- **Pity:** a cada 10 rerolls sem Ouro, o próximo tem Ouro garantido. É a regra de gacha que mais evita frustração.
- **Armaduras conquistadas** (roleta, 12 Casas, Lagarto de Misty) ficam salvas numa coleção e podem ser trocadas no Santuário sem reroll. **Implementado em 02/12/2026 (auditoria Q01):** clique no Álbum, só dentro do Santuário; nível, pontos, atributos, técnicas e maestria são mantidos (os pontos não são devolvidos: para redistribuir, use o reroll). A roleta continua sendo a forma de ganhar armaduras novas.

## Campanha (modo história)

O jogador é um novo Cavaleiro que vive os grandes arcos do anime ao lado dos protagonistas. Cada ato abre uma região, termina num boss e libera o próximo tier de dungeon. Como no Black Clover Republic, a história é contada com NPCs, diálogos e um quest log, aqui com cara de pergaminho do Santuário.

| Ato | Arco | O que acontece | Fecha com | Libera |
| --- | --- | --- | --- | --- |
| Prólogo | Chegada ao Santuário | Fast travel (menos de 1 minuto), Mestre e roleta da armadura | Primeira técnica | Mundo aberto, quadro de missões rank D |
| 1 | Guerra Galáctica | Lutas de arena contra NPCs. Os Cavaleiros Negros roubam uma armadura de Ouro durante o torneio | Perseguição e luta contra o líder dos Cavaleiros Negros | Pena Celeste (por volta dos 20 minutos de jogo) e dungeon tier 1 |
| 2 | Cavaleiros de Prata | O Santuário envia Cavaleiros de Prata para caçar os rebeldes: vencer a Ilha da Rainha da Morte, o posto dos Soldados de Prata e o duelo com Misty de Lagarto no penhasco (ele foge ferido) | Misty nas Ruínas de Prata | Dungeon tier 2, Explosão de Cosmo (nível 15) |
| 3 | As 12 Casas | Subida das Casas com o Relógio de Fogo: cada chama apaga depois de alguns minutos | Boss de cada Casa, final no topo | Sétimo Sentido, armaduras de Ouro |
| 4 | Asgard | Os Guerreiros Deuses ameaçam o norte gelado | Boss em Valhalla | Dungeon de Asgard |
| 5 | Poseidon | Invasão pelo mar e os 7 Pilares submarinos | Boss no Templo de Poseidon | Dungeon do Santuário Submarino |
| 6 | Hades | Descida ao Inferno pelas provações dos Juízes | Boss final | Oitavo Sentido, armadura Divina, modo Pesadelo |

Detalhes do Ato 1 (ajustados após o teste do usuário em 01/12/2026): cada luta do torneio só começa quando o jogador fecha a fala do apresentador, com contagem "3, 2, 1, Lutem!" (o adversário fica parado e invencível durante a contagem). No roubo, 4 Cavaleiros Negros (nível 4, dano ×0,6, na config) atacam, no máximo 2 ao mesmo tempo, e ficam presos dentro do Coliseu: não perseguem o jogador para fora nem esperam por ele na estátua. Depois, a missão "Para onde foram?" manda falar com o apresentador, que explica quem são os Cavaleiros Negros, para onde fugiram e avisa para ficar mais forte antes de ir. Ao renascer, o jogador fica 4 segundos sem tomar dano. **Fortaleza dos Cavaleiros Negros** (pedido do usuário, 01/12/2026: o acampamento antigo era igual ao dos bandidos): paliçada quadrada de troncos negros sobre base de pedra-negra, quatro torres de vigia com fogo azul de alma no topo e bandeira roxa, portão com torres, grade levantada e o emblema de caveira, estandartes roxos com caveira negra, caveiras em estacas na estrada de chegada, chão queimado, alojamento, forja, uma jaula vazia e, no fundo, um altar com a urna de Sagitário roubada. O pátio do meio fica livre para a luta. Dois guardas (Cavaleiros Negros nível 10) esperam no portão e não perseguem o jogador para longe; o Líder só aparece quando o jogador entra, junto ao altar, com 2 Cavaleiros nível 10. Os Cavaleiros da fortaleza batem com dano ×0,5 (config): um jogador nível 10 de armadura, parado, perde cerca de metade da vida em 5 segundos contra os guardas e contra o Líder com a escolta. A fronteira entre a região do Ato 1 e a do Ato 2 passou de 800 para 940 blocos, porque a fortaleza (a uns 860–930 blocos do início) caía na região do Ato 2, com monstros nível 15 a 18 em volta.

**Regras da campanha**

- **Ritmo:** o primeiro ato inteiro cabe em cerca de 30 minutos. Os atos seguintes duram de 1 a 3 horas cada, com o grind de nível acontecendo no caminho.
- **Relógio de Fogo (ato 3):** 12 chamas no céu marcam o tempo. Terminar antes da última apagar dá um baú bônus; atrasar não reprova o jogador. É o momento mais memorável da campanha.
- **Continuar a subida (pedido do usuário, 30/11/2026):** o jogo lembra a última Casa vencida por cada jogador. Ao entrar de novo, a subida continua na primeira Casa ainda não vencida (num grupo, na do jogador mais atrasado), com as Casas anteriores abertas e o Relógio aceso a partir da chama daquela Casa. No altar dá para escolher a **subida completa** desde Áries: só ela dá nota S e 1,5× a chance de armadura de Ouro. O modo Pesadelo é sempre subida completa. Depois de vencer todas as Casas liberadas, a próxima entrada recomeça em Áries.
- **Multiplayer:** a campanha é individual, mas o grupo pode fazer os bosses de ato juntos. Cada um recebe o progresso.
- **Diálogos:** caixas de texto com retrato do NPC e escolhas simples de resposta. Sem cutscenes longas: no máximo uma câmera de apresentação do boss.
- **Quests secundárias** espalhadas pelas vilas, com recompensa em XP, itens de Cosmo e Fragmentos.
- **História rejogável no endgame:** depois do ato 6, os bosses de ato voltam em versão Pesadelo.

## Cosmo, níveis e atributos

O jogador sobe de nível em combate e gasta pontos em técnicas novas ou em 8 atributos, espelhando o sistema do Black Clover Republic.

- **XP:** como no Black Clover Republic, matar mobs não dá XP direto: eles soltam **Poções de Experiência** (Menor 10, Comum 50, Maior 200, Suprema 1000 XP, valores na config), somando o XP que o mob vale. Um clique bebe uma na hora (sem tempo de beber), Shift + clique bebe a pilha toda. Dá para guardar, vender na Loja (1/5 do valor) e comprar na Loja, mais caro (1 Dracma por XP), e no futuro negociar no Mercado. Chaves de dungeon e Pedras do Destino nunca são vendidas na Loja. Mobs do mod e bosses valem bem mais que os vanilla. Quests e dungeons continuam dando XP direto. (Mudança pedida pelo usuário em 29/11/2026.)
- **Pontos:** cada nível dá pontos para subir atributos.
- **Técnicas por nível (pedido do usuário, 29/11/2026):** as 5 técnicas de cada armadura são liberadas de graça ao chegar no nível: T1 no 1, T2 no 5, T3 no 10, T4 no 15, T5 no 25 (config). No menu, cada técnica bloqueada mostra o nível que falta. Quem tinha gastado pontos em técnicas recebe esses pontos de volta uma vez.
- **Cosmo:** é o recurso gasto pelas técnicas. Regenera com o tempo, mais rápido parado ou com a Aura ativa.

| Atributo | Efeito |
| --- | --- |
| Cosmo máximo | Tamanho da barra de Cosmo |
| Regeneração de Cosmo | Cosmo recuperado por segundo |
| Vida | Corações extras |
| Dano de Cosmo | Dano das técnicas |
| Resistência de Cosmo | Redução de dano de técnicas inimigas |
| Força física | Dano de socos e armas |
| Defesa física | Armadura extra, somada à do equipamento |
| Velocidade | Movimento e velocidade do dash |

Pontos em aberto: nível máximo, pontos por nível e se haverá reset de atributos (com item ou NPC).

## Armaduras

As armaduras ocupam o lugar dos grimórios: cada uma tem um conjunto próprio de técnicas e um bônus de atributos que cresce com o tier.

| Tier | Como se obtém | Bônus base | Técnicas |
| --- | --- | --- | --- |
| Bronze | Roleta (comum) | Baixo | 5 |
| Prata | Roleta (rara) ou derrotando o Cavaleiro de Prata dono dela | Médio | 5 |
| Ouro | Roleta (lendária, cerca de 5%) ou derrotando o guardião da Casa correspondente | Alto | 5 + modo especial |
| Divina | Endgame: evolução de uma Bronze, após o boss final | Muito alto | Herda as da Bronze + 1 |

**Lançamento 1 (escopo mínimo)**

- Bronze: Pégaso, Dragão, Cisne, Andrômeda, Fênix
- Prata: 2 ou 3 (por exemplo Lagarto, Águia, Corvo). **Feitas em 01/12/2026:** Lagarto (Misty, Cosmo verde-menta): Lâmina de Vento, Barreira de Ar, Agilidade do Lagarto, Marble Tripper, Tornado de Mármore (suprema). Águia (Marin, Cosmo vermelho): Garras da Águia, Eagle Toe Flash, Voo da Águia, Mergulho da Águia, Meteoro da Águia (suprema). Corvo (Jamian, Cosmo violeta): Penas Negras, Bando de Corvos (cega), Voo do Corvo, Black Wing Shaft, Tempestade de Corvos (suprema). Força entre Bronze e Ouro (medida no teste automático). Ao vencer as Ruínas de Prata, a armadura de Lagarto pode ser oferecida (20% vezes a recompensa do modo, na config), com a escolha de vesti-la ou manter a sua, como no reroll; não é oferecida a quem já tem Ouro
- Ouro: as das Casas que entrarem como dungeon no lançamento (ver Mundo)

**Expansões depois:** o resto dos Bronze (Unicórnio, Lobo, Urso, Leão Menor, Hidra), mais Pratas e os 12 Ouros completos.

**Mecânicas da armadura**

- **Sem item de urna (decisão do usuário, 30/11/2026):** a armadura vive no Cosmo do jogador; a tecla R veste e guarda. A urna aparece só como animação 3D ao abrir o menu (caixa dourada que gira, treme, abre a tampa e solta feixes de luz na cor do Cosmo).
- Com a armadura vestida, as técnicas ficam disponíveis e o bônus de atributos é aplicado. Sem ela, o jogador luta só com socos e Cosmo básico.
- **Durabilidade:** a armadura quebra em combate e pode ser restaurada num NPC ferreiro (em Jamiel, no lore) com materiais.
- **Trocar de armadura:** ao conquistar uma nova, o jogador escolhe qual usar. As técnicas desbloqueadas ficam salvas por armadura.

**Arte:** os modelos 3D das armaduras são o maior custo do projeto. Comece com os 5 Bronze.

## Técnicas das armaduras de Bronze

Cada armadura tem 5 técnicas: a T1 vem liberada, as T2 a T4 custam pontos e a T5 é a ultimate. Cada técnica gasta Cosmo e tem cooldown.

| Armadura | # | Técnica | Efeito no jogo |
| --- | --- | --- | --- |
| Pégaso | T1 | Meteoro de Pégaso | Rajada rápida de pequenos projéteis à frente |
| Pégaso | T2 | Investida de Pégaso | Dash para a frente que causa dano a quem atravessa |
| Pégaso | T3 | Cometa de Pégaso | Um projétil grande e lento com explosão |
| Pégaso | T4 | Rolling Crash | Agarra o alvo, salta e o arremessa contra o chão |
| Pégaso | T5 | Cosmo Ardente | Buff: dano e velocidade de ataque aumentados por alguns segundos |
| Dragão | T1 | Cólera do Dragão | Soco ascendente que lança o alvo para cima |
| Dragão | T2 | Escudo do Dragão | Bloqueio ativo que reduz dano e reflete projéteis |
| Dragão | T3 | Dragão Voador | Investida aérea em linha reta |
| Dragão | T4 | Despertar do Dragão | Com vida baixa, ganha força e resistência |
| Dragão | T5 | Cem Dragões | Ultimate: várias rajadas de dragão em área à frente |
| Cisne | T1 | Pó de Diamante | Projétil de gelo que causa lentidão |
| Cisne | T2 | Trovão Aurora | Raio contínuo que congela aos poucos |
| Cisne | T3 | Esquife de Gelo | Prende um alvo num bloco de gelo por alguns segundos |
| Cisne | T4 | Furacão de Gelo | Tornado que puxa e congela inimigos próximos |
| Cisne | T5 | Execução Aurora | Ultimate: feixe gigante de zero absoluto |
| Andrômeda | T1 | Corrente Nebulosa | Ataque de corrente à média distância |
| Andrômeda | T2 | Defesa Circular | Corrente gira em volta e bloqueia projéteis |
| Andrômeda | T3 | Onda Relâmpago | Corrente teleguiada que persegue o alvo |
| Andrômeda | T4 | Rede de Corrente | Prende vários inimigos no lugar |
| Andrômeda | T5 | Tempestade Nebulosa | Ultimate: vendaval em área que empurra e causa dano |
| Fênix | T1 | Ave Fênix | Rajada de fogo que incendeia os alvos |
| Fênix | T2 | Investida Flamejante | Dash que deixa um rastro de fogo |
| Fênix | T3 | Golpe Fantasma | Ilusão: deixa o alvo cego e confuso |
| Fênix | T4 | Chamas da Fênix | Aura de fogo que queima quem chega perto |
| Fênix | T5 | Renascer das Cinzas | Passiva ultimate: revive uma vez ao morrer (cooldown longo) |

As técnicas das armaduras de Prata e Ouro seguem o mesmo molde e entram junto com cada armadura.

**Regras de equilíbrio (pedido do usuário, 01/12/2026):** medido no teste automático (dano de cada golpe num alvo, com a armadura vestida). Golpe básico: dano por segundo contando a recarga de cerca de 18 no Bronze, 22 na Prata e 27 no Ouro. Suprema: cerca de 110 no Bronze, 135 na Prata e 165 no Ouro. Cada tipo de armadura dá mais força (bônus de dano: Prata +25%, Ouro +50%, além de mais vida, defesa e Cosmo), para o sorteio ter propósito sem deixar o Bronze inútil. Um golpe pode bater menos que o de outro Cavaleiro do mesmo tipo se tiver algo a mais (lentidão, congelar, prender, recarga menor, alcance). Antes desse ajuste o golpe básico do Pégaso e do Cisne causava 7 vezes mais dano que o do Andrômeda, do Dragão e da Fênix. Ferramenta: `tools/balance-techniques.mjs`.

## Efeitos visuais das técnicas

Os efeitos são o chamariz do mod: cada técnica tem que ser reconhecível num clipe de 3 segundos. Toda técnica segue as mesmas 4 camadas, e cada armadura tem uma cor de Cosmo própria.

**As 4 camadas de toda técnica**

1. **Preparação (0,2 a 0,5 s):** aura acende na cor da armadura, a constelação brilha fraca atrás do jogador e o som carrega. Avisa os outros jogadores do que vem, o que deixa o PvP justo.
2. **Execução:** o golpe em si, com rastro de partículas e animação de corpo (soco, braços abertos, giro).
3. **Impacto:** faísca ou explosão, tremor de tela proporcional à força, congelamento de 2 a 4 ticks (hit-stop) e som pesado.
4. **Rastro:** o que fica no chão por alguns segundos (gelo, fogo, marcas, poeira dourada).

**Cor de Cosmo por armadura**

| Armadura | Cor | Assinatura visual |
| --- | --- | --- |
| Pégaso | Azul claro e branco | Rastros de meteoro e penas de luz |
| Dragão | Verde esmeralda | Silhueta de dragão chinês e água |
| Cisne | Branco e azul gelo | Cristais de gelo e neve girando |
| Andrômeda | Rosa | Correntes de luz e redemoinho nebuloso |
| Fênix | Laranja e vermelho | Chamas e silhueta de ave de fogo |
| Ouro (todas) | Dourado | Partículas douradas e símbolo do signo |

**Técnicas de Bronze**

| Técnica | Preparação | Execução | Impacto e rastro |
| --- | --- | --- | --- |
| Meteoro de Pégaso | Braço recua, 13 pontos de luz da constelação acendem | Dezenas de socos/riscos de luz azul saem de um círculo invisível em pé à frente do corpo (dos pés à cabeça), retos e paralelos, como por um tubo invisível (pedido do usuário em 01/12) | Faíscas em cada acerto, tremor leve e contínuo |
| Investida de Pégaso | Agacha, aura brilha | Rastro de penas de luz | Onda de choque circular no fim do dash |
| Cometa de Pégaso | Os riscos se juntam numa esfera na mão | Esfera grande com cauda de cometa | Explosão azul, cratera de partículas, tremor forte |
| Rolling Crash | Agarra o alvo | Os dois sobem girando num espiral de luz | Queda com onda de poeira e tremor forte |
| Cosmo Ardente | Constelação inteira aparece no céu | Aura alta e chamejante em volta do corpo | Partículas sobem do jogador enquanto dura |
| Cólera do Dragão | Dragão verde se forma atrás do jogador | Soco para cima, o dragão sobe junto | Alvo lançado, espiral de água verde, tremor médio |
| Escudo do Dragão | Escudo brilha | Barreira verde em forma de escudo redondo | Projéteis refletidos com faísca verde |
| Dragão Voador | Corpo se inclina, aura em forma de dragão | O jogador vira um risco verde com cabeça de dragão | Impacto com onda verde |
| Despertar do Dragão | Tatuagem de dragão brilha nas costas | Aura verde pulsa no ritmo do coração | Contorno verde no jogador enquanto dura |
| Cem Dragões | Câmera lenta, constelação no céu | Dezenas de dragões verdes avançam em ondas | Explosões em cadeia na área, tremor muito forte |
| Pó de Diamante | Neve começa a girar na mão | Rajada de cristais brilhantes | Alvo fica com geada azul (lentidão visível) |
| Trovão Aurora | Braços se cruzam, ar condensa | Feixe contínuo com cores de aurora boreal | Gelo cresce aos poucos no alvo |
| Esquife de Gelo | Círculo de gelo no chão sob o alvo | Cristal gigante sobe do chão | Alvo preso dentro do cristal; estilhaça ao sair |
| Furacão de Gelo | Vento gelado gira em volta | Tornado branco com cristais | Chão congela num raio, neve cai |
| Execução Aurora | Câmera lenta, mãos unidas acima da cabeça, constelação no céu | Feixe enorme de zero absoluto | Tudo na linha congela e estilhaça, tremor muito forte |
| Corrente Nebulosa | Corrente brilha rosa | Corrente estica em linha reta | Faísca e som metálico no acerto |
| Defesa Circular | Corrente se solta | Espiral de corrente gira em volta do jogador | Projéteis bloqueados com faísca rosa |
| Onda Relâmpago | Corrente vibra | Corrente faz curvas teleguiadas, como um raio | Choque elétrico rosa no alvo |
| Rede de Corrente | Correntes se espalham no chão | Teia de correntes prende os alvos | Alvos presos com brilho rosa |
| Tempestade Nebulosa | Câmera lenta, nebulosa rosa gira no céu | Vendaval rosa em área | Inimigos arremessados, tremor muito forte |
| Ave Fênix | Asas de fogo se abrem atrás do jogador | Ave de fogo voa até o alvo | Explosão de chamas, fogo no chão |
| Investida Flamejante | Corpo pega fogo | Dash com rastro de fogo | Linha de fogo no chão por alguns segundos |
| Golpe Fantasma | Dedo aponta, brilho roxo | Feixe fino e rápido | Tela do alvo distorce e escurece (efeito de ilusão) |
| Chamas da Fênix | Fogo sobe dos pés | Aura de fogo em volta | Quem chega perto pega fogo |
| Renascer das Cinzas | Corpo vira cinzas ao morrer | Cinzas giram e formam uma fênix | O jogador renasce numa explosão de fogo |

**Ultimates (T5) e momentos épicos**

- Meio segundo de câmera lenta e a constelação da armadura desenhada no céu, linha por linha.
- Texto grande e estilizado com o nome da técnica na tela de quem usa (desativável).
- Sétimo Sentido: tela tinge de dourado por um instante, aura dourada alta e som de coro.
- Morte de boss: câmera lenta, explosão de luz e a armadura dele brilhando no chão como loot.

**Desempenho e configuração**

- Opção de qualidade de partículas (baixa, média, alta) e opção de desligar o tremor de tela.
- Em multiplayer, os efeitos de outros jogadores podem ser reduzidos para não pesar em lutas grandes.
- Ferramentas: GeckoLib para modelos e animações, AAA Particles para partículas, shaders de pós-processamento do próprio Minecraft para o tingimento da tela.

**Música (01/12/2026, revisão pedida pelo usuário):** três músicas originais compostas e sintetizadas pelo próprio projeto (`tools/synth-music.mjs`, sem samples nem melodias de outras obras): Rodório (lira dedilhada, flauta e tambor de mão, Ré menor, 84 BPM), Batalha (tambores, cordas em ostinato, metais e coro, 138 BPM) e Santuário (coro solene e sinos, 66 BPM). A batalha toca perto de um chefe ou numa luta do torneio; Rodório na vila; Santuário perto do Santuário e nas dungeons; no resto do mundo, a música do Minecraft. Volume pelo controle "Música" do jogo e opção de desligar no menu do Cavaleiro. São placeholders até haver trilha feita por um músico.

## Modos especiais

Quatro modos desbloqueados em sequência fazem o papel de Mana Skin, Mana Zone e Spirit Drive.

| Modo | Como desbloqueia | Efeito |
| --- | --- | --- |
| Aura de Cosmo | Nível inicial (tutorial) | Liga e desliga. Gasta Cosmo continuamente em troca de mais defesa e regeneração |
| Explosão de Cosmo | Nível médio | Onda em área que empurra inimigos e recarrega um pouco do Cosmo dos aliados |
| Sétimo Sentido | Derrotar o primeiro Cavaleiro de Ouro | Transformação temporária: atributos dobrados e técnicas sem cooldown por alguns segundos |
| Oitavo Sentido | Endgame (Inferno) | Permite entrar na dungeon do Inferno e resistir ao dano de alma dos Espectros |

O Sétimo Sentido é o momento épico do mod: merece um efeito visual forte (brilho dourado, partículas, som).

## Movimentos universais

Além das técnicas da armadura, todo Cavaleiro tem movimentos padrão de locomoção e defesa, como os movimentos comuns a qualquer grimório no Black Clover Republic. Lá você viu 2 até agora; aqui começamos com 2 e liberamos o resto aos poucos, para a progressão de movimento também dar sensação de crescimento.

Os movimentos gastam **Fôlego**, uma barra pequena que recarrega rápido, separada do Cosmo. Assim o jogador não precisa escolher entre fugir e atacar.

| Movimento | Tecla sugerida | Efeito | Libera |
| --- | --- | --- | --- |
| Dash | Shift duplo ou tecla própria | Avanço rápido na direção do movimento, com rastro na cor do Cosmo | Início |
| Salto de Cosmo | Espaço no ar | Segundo pulo com uma pequena explosão de luz nos pés | Início |
| Esquiva | Dash no momento do golpe | Os primeiros instantes do dash deixam o jogador invulnerável. Esquiva perfeita dá um pouco de Cosmo | Nível 5 |
| Guarda | Segurar botão direito sem item | Braços cruzados reduzem o dano recebido, gastando Fôlego | Nível 10 |
| Contra-ataque | Guarda no instante do golpe | Bloqueio perfeito atordoa o inimigo por um instante | Treino com um mestre |
| Corrida na parede | Correr contra uma parede | Corre alguns blocos pela parede | Nível 15 |
| Aterrissagem de Cosmo | Agachar no ar | Desce rápido e causa um pequeno impacto em área, sem dano de queda | Nível 20 |
| Teleporte curto | Dash duplo | Some e reaparece alguns blocos à frente | Sétimo Sentido |

- Cada movimento tem efeito visual próprio, sempre na cor do Cosmo da armadura.
- O Fôlego aparece no HUD como uma barra fina abaixo do Cosmo.
- Na Arena, os movimentos são iguais para todos, para a luta depender de habilidade.

## Estrutura do jogo: regiões, gachas, dungeons e ritmo (aprovado pelo usuário em 29/11/2026)

Esta seção manda sobre as anteriores quando houver conflito (ela substitui a tabela de regiões e o teto de nível por saga de "Mundo").

**Escopo do jogo completo:** do prólogo até a saga de Hades, em 3 regiões. Asgard entra como conteúdo extra dentro da região do Mar. Se o mod fizer sucesso, sagas seguintes viram atualizações.

| Região | Sagas | Níveis | Teto de nível ao terminar | Gacha da região (marco visual no mundo) |
| --- | --- | --- | --- | --- |
| 1. Santuário | Prólogo, Guerra Galáctica, Cavaleiros Negros, Prata, 12 Casas | 1–50 | 50 | **Estátua de Atena com o Relógio de Fogo**: armaduras de Bronze, Prata e Ouro |
| 2. Mar | Poseidon (Asgard como ilha gelada extra) | 50–75 | 75 | **Pilar Central com o Tridente**: Escamas. **Árvore Yggdrasil** em Asgard: Robes dos Guerreiros Deuses |
| 3. Submundo | Hades | 75–100 | 100 | **Muro das Lamentações em chamas roxas**: Súplicas (Radamanthys, Minos, Aiacos e outros) |
| Endgame | — | 100 | — | **Templo Divino**: Kamui de Atena, Poseidon, Hades e Odin, o gacha mais raro do jogo |

- Cada gacha é um lugar marcante no mundo, que o jogador reconhece de longe (luz, chamas, estátua gigante).
- A moeda de cada gacha vem das dungeons e chefes daquela região. Farmar uma região leva ao gacha dela.
- O lançamento 1 é a região do Santuário inteira. Mar e Submundo vêm em atualizações.

**Dungeons por região:** cada região tem a própria escada de **3 dungeons + 1 raide final**. Os tiers sobem dentro da região, e a primeira dungeon da região seguinte é mais forte que a raide da anterior. A chave de cada dungeon vem do chefe da anterior (como na Ilha). Na região do Santuário: Ilha da Rainha da Morte → Ruínas de Prata → Templo de Prata → raide das 12 Casas.

**Chefes com mecânicas próprias:** nenhum chefe é só "bater até cair". Exemplos aprovados:

| Chefe | Mecânica |
| --- | --- |
| Gêmeos (Saga bom e Saga mau) | Dois corpos. Derrotado um, o outro tem poucos segundos antes de reviver o primeiro com vida cheia (implementado: 15 s, config) |
| Mu de Áries | Teleporta pela arena; Parede de Cristal devolve 30% dos golpes de frente (implementado) |
| Hypnos e Thanatos | A mesma regra dos gêmeos, em versão divina |
| Shaka | A cada fase tira um sentido: tela escura, som desligado, HUD escondido |
| Aldebaran | O Grande Chifre bloqueia golpes de frente; só leva dano depois de "quebrar o chifre" |
| Milo | A Agulha Escarlate empilha marcas; na 15ª vem a Antares, a menos que o jogador limpe as marcas |
| Camus | O chão congela; quem fica parado vira gelo |
| Afrodite | Campo de rosas venenosas que precisa ser destruído |
| Sorento | Notas da flauta invertem os controles; dá para cortá-las no ar |
| Minos | A Marionete Cósmica controla o movimento do jogador |

**As 12 Casas na ordem do anime (pedido do usuário, 30/11/2026).** A subida segue exatamente a ordem da série, e a chama i do Relógio de Fogo é a da Casa i. Quando a Casa no anime não tem luta de verdade, o jogo segue o espírito do episódio:

| # | Casa | Guardião | O que acontece (fiel ao anime) | Mecânica no jogo |
| --- | --- | --- | --- | --- |
| 1 | Áries | Mu | Mu deixa passar e conserta as armaduras | Teste de força de Mu (feito): Parede de Cristal, teleporte. Ao vencer, todos recuperam vida e Cosmo ("ele conserta a armadura") |
| 2 | Touro | Aldebaran | Seiya quebra o chifre do elmo | Feito: guarda de frente, Grande Chifre anunciado, chifre quebra na 3ª abertura |
| 3 | Gêmeos | (ilusão) | A Casa é um labirinto de ilusões criado por alguém de longe | Feito: labirinto de vidro e os dois Sagas de ilusão. O Saga verdadeiro é o Grande Mestre no topo |
| 4 | Câncer | Máscara da Morte | Ondas do Inferno mandam o oponente à colina do Yomotsu | Ser puxado para uma arena de almas (outra plataforma) e voltar subindo; rostos nas paredes |
| 5 | Leão | Aiolia | Aiolia controlado pelo Punho Diabólico do Mestre | Relâmpagos de Plasma em leque; quebrar o controle mental (marca na testa) para terminar |
| 6 | Virgem | Shaka | Tira os sentidos um a um; Tesouro do Céu | Cada fase tira um sentido: tela escura, som desligado, HUD escondido |
| 7 | Libra | (vazia) | Hyoga preso no esquife de gelo; a armadura de Libra dá as armas | Puzzle: derreter o esquife de gelo com Cosmo; recompensa temporária de armas de Libra |
| 8 | Escorpião | Milo | Agulha Escarlate, 14 picadas + Antares | Marcas acumulam; na 15ª vem a Antares, a menos que o jogador limpe as marcas |
| 9 | Sagitário | (vazia) | Armadilhas e a mensagem de Aiolos na parede | Corredor de armadilhas e flechas; a mensagem de Aiolos aparece no fim |
| 10 | Capricórnio | Shura | Excalibur corta tudo | Cortes de Excalibur atravessam a arena em linhas anunciadas |
| 11 | Aquário | Camus | Execução Aurora, zero absoluto | Chão congela; quem fica parado vira gelo |
| 12 | Peixes | Afrodite | Rosas Demoníacas, Piranhas e Sangrentas | Campo de rosas venenosas para destruir; caminho de rosas até a saída |
| Topo | Salão do Grande Mestre | Saga | O Mestre era Saga de Gêmeos | Chefe final do MVP: Saga com Outra Dimensão e Explosão Galáctica; a estátua de Atena e o escudo no fim |

Ajuste registrado para Áries e Gêmeos: Mu continua como teste de força (não é inimigo) e os dois Sagas de Gêmeos são ilusões; o Saga verdadeiro é o chefe final no Salão do Grande Mestre.

**Aparência dos personagens (pedido do usuário, 30/11/2026):** todo personagem do anime no jogo (Cavaleiros, chefes, NPCs) se parece com o do anime: cor de pele, cor e corte de cabelo, olhos e marcas (pontos na testa do Mu, Shaka de olhos fechados com a marca vermelha), além da armadura certa. Os Cavaleiros de Ouro lutam sem elmo para mostrar o rosto, exceto Aldebaran (o elmo de chifres é a marca dele).

**Modelos das armaduras de Ouro (pedido do usuário, 30/11/2026):** cada armadura de Ouro tem modelo próprio (elmo, ombreiras, chifres, símbolo do signo em relevo, saiotes) com textura detalhada, e capa branca. **Libra e Sagitário não têm capa** (as armas de Libra e as asas de Sagitário ocupam as costas). Os Cavaleiros de cabelo longo têm mechas em 3D caindo sobre a capa; Aldebaran é mais largo que os outros. Referência de estilo: arte enviada pelo usuário (Aldebaran e Mu em estilo Minecraft).

**Começo em terra firme (pedido do usuário, 30/11/2026):** em qualquer mundo novo, o mod escolhe sozinho uma área de terra firme para toda a campanha (Rodorio, Santuário, Coliseu, acampamentos) e move o nascimento do mundo para lá, então qualquer seed funciona. **Marcador da quest:** desenhado na tela por cima de tudo, com a distância, e preso na borda quando fora da tela; coluna de luz dourada no local.

**Relógio de Fogo no céu:** durante a subida, as 12 chamas ficam num círculo dourado no céu à frente, visível de qualquer Casa.

**Arte:** retratos e ícones mostram a **constelação desenhada** (um Pégaso, um Cisne, um Dragão em estrelas), não o rosto dos personagens. Os nomes continuam.

**Monetização (decisão):** mod gratuito; renda pelo programa de recompensas do CurseForge, pela monetização do Modrinth e por doações (Patreon/Ko-fi). Nada que dê vantagem de jogo é vendido por dinheiro real (regras de uso comercial do Minecraft). O usuário está ciente do risco de marca registrada.

**Visão vigente (02/12/2026, auditoria Q03):** o foco é singleplayer e multiplayer privado (amigos, LAN, servidor próprio). Não há servidor oficial previsto: o menu e as páginas não prometem servidor, eventos, prêmios ou datas ligados a doações. Os links de apoio e Discord continuam configuráveis (`supportUrl`, `discordUrl`; vazio esconde o botão). Nenhuma monetização nova. A ideia antiga do aviso "servidor oficial se as doações permitirem" (ROADMAP 4.17) fica só como histórico.

### Ritmo e dificuldade (preocupação principal do usuário)

O jogo precisa ser difícil o bastante para prender ("quero ficar forte para liberar tal coisa"), mas não pode ser difícil o tempo todo, senão fica maçante. A regra é a **curva em dente de serra**:

1. **Começo de trecho fácil:** cada ato ou região começa com o jogador se sentindo forte, com ferramentas novas e inimigos que ele vence com folga.
2. **Subida:** os inimigos e as missões vão apertando aos poucos.
3. **Muro:** um chefe ou dungeon exige que o jogador esteja no nível recomendado, com as técnicas liberadas e um pouco de equipamento. É o momento "preciso ficar mais forte".
4. **Recompensa grande:** vencer o muro dá um salto de poder visível (técnica nova, armadura de tier maior, sentido novo, item raro). O trecho seguinte parece fácil por um tempo, e o ciclo recomeça.

Regras práticas:
- **Nível recomendado** aparece em toda missão, dungeon e chefe. No Normal, quem está no nível recomendado com as técnicas liberadas vence sem precisar de sorte.
- **Desafio opcional** para quem quer sofrer: modos Difícil e Pesadelo, notas S, segredos e chefes opcionais. O caminho principal não depende deles.
- **Ajuda depois de falhar:** após 3 derrotas seguidas num chefe, o jogador recebe a Bênção de Atena (+10% de dano e vida contra aquele chefe, configurável). Ninguém fica preso para sempre.
- **Respiros:** entre os muros há momentos sem pressão: vilas, missões secundárias, coleção de armaduras, Loja.
- **Sem grind obrigatório:** a história principal leva o jogador ao nível certo de cada muro com as missões e os mobs do caminho. O grind extra deixa tudo mais fácil, mas não é exigido.
- **Medir, não chutar:** cada chefe ganha um teste automático de balanceamento: o tempo para matar e o dano recebido de um jogador no nível recomendado precisam ficar dentro de uma faixa.

## Mundo

O Santuário é o centro do mundo: tem o fast travel, os NPCs e as 12 Casas como dungeon principal.

**Fast travel**

- Pontos de viagem (estátuas de Atena) espalhados pelo mundo. O jogador ativa cada um ao chegar perto.
- Um menu lista os pontos ativados. Viajar tem cooldown curto.

**Locomoção (o equivalente à vassoura)**

- Por volta dos 20 minutos de jogo, uma quest da campanha entrega a **Pena Celeste**: ao usar, o jogador voa por 2 minutos, com recarga.
- A Pena tem raridades (comum até lendária) que aumentam a duração e a velocidade. Raridades melhores caem nas dungeons.
- No endgame, a armadura Divina dá voo permanente.

**Mobs**

Poucos inimigos aparecem de dia também, em grupos pequenos nas rotas entre as quests. Assim o jogador sobe um pouco de nível e junta drops no caminho, sem ficar parado farmando.

| Mob | Quando e onde | Drops |
| --- | --- | --- |
| Soldado renegado | Dia e noite, grupos de 2 ou 3 perto de estradas e vilas | Poções de XP, Fragmentos de Estrela (9 formam a primeira chave), materiais de forja |
| Aprendiz caçador | Dia, perto de ruínas | Poções de XP, itens de cura, Fragmentos de Estrela |
| Cavaleiro Negro | Noite e em ruínas, mais raro | Muitas Poções de XP, Fragmentos Sombrios, chance de item de Cosmo |
| Marina menor | Litoral | Escamas (materiais do tier marinho) |
| Espectro menor | Noite, depois do midgame | Essência do Inferno |

A taxa de spawn de dia fica baixa e configurável, para não virar incômodo.

**Encontros (01/12/2026):** o spawn natural do Minecraft só cria monstros no escuro, então o mod tem um sistema próprio de encontros. A cada 25 segundos (config), com 45% de chance de dia e 70% à noite, um grupo de 1 a 3 inimigos do mod nasce a 18–30 blocos do jogador. Nunca perto das estátuas de Atena, nunca em dungeons, e só se não houver 4 ou mais por perto. São bandidos e caçadores; Cavaleiros Negros só à noite e nas regiões de nível 6 para cima. O nível segue a região.

**Regiões por arco e nível dos mobs (aprovado pelo usuário em 29/11/2026)**

O mundo final será enorme e cresce a cada saga. Ele é dividido em regiões, uma por arco, cada vez mais longe do Santuário. Cada região tem seus "mobs comuns" e uma faixa de nível. O mod constrói as estruturas principais nos mesmos lugares em toda seed (abordagem "seed oficial + o mod constrói"), e estruturas novas aparecem sozinhas em mundos antigos.

| Região (arco) | Nível dos mobs | Mobs comuns (exemplos) |
| --- | --- | --- |
| Rodório e arredores do Santuário (Prólogo) | 1–8 | Soldados renegados, aprendizes caçadores |
| Coliseu da Guerra Galáctica (Ato 1) | 6–15 | Lutadores de arena, Cavaleiros Negros à noite |
| Terras de Prata (Ato 2) | 15–28 | Soldados do Santuário, aprendizes de Prata, Cavaleiros Negros |
| Montanha das 12 Casas (Ato 3, fim do MVP) | 28–50 | Guardas do Santuário, servos das Casas |
| Asgard (saga futura) | 50–65 | Guerreiros do gelo, lobos de Asgard |
| Mares de Poseidon (saga futura) | 65–80 | Soldados marinas, criaturas do mar |
| Inferno (saga futura) | 80–100 | Espectros, esqueletos do Hades |

- O nível do mob aparece na barra de vida ("Nv. 12 Soldado Renegado"). Vida, dano e XP crescem com o nível (porcentagens na config). O mesmo mob pode existir em várias regiões com níveis diferentes.
- Assim o grind acontece andando pelo mapa da história, como pedem as diretrizes da campanha, e quem volta a uma região fácil não upa nela.
- As sagas futuras podem ser regiões distantes no mesmo mundo ou dimensões próprias. As duas formas cabem nesse modelo.

**Nível máximo por saga (aprovado)**

O teto de nível sobe a cada saga, como as expansões de um MMO: o jogador nunca fica muito acima do conteúdo que existe.

| Até | Nível máximo |
| --- | --- |
| 12 Casas (MVP) | 50 |
| Asgard | 65 |
| Poseidon | 80 |
| Hades | 100 |

Hoje a curva pede cerca de 276 mil XP até o nível 50. Com o XP dos mobs crescendo pelo nível da região, isso dá algumas horas de jogo ao longo da campanha. Os números serão ajustados em testes.

**World bosses**

Como no Black Clover Republic, a cada 30 minutos (configurável) um world boss surge perto dos jogadores: um General Marina, um Guerreiro Deus de Asgard ou um Juiz do Inferno. Eles dão muito XP e Pedras do Destino.

No lançamento 1.0 (escolha do usuário): **Isaak de Kraken, General Marina**, que antecipa a saga de Poseidon.
- Surge a 22–36 blocos de um jogador aleatório no mundo normal (nunca perto das estátuas de Atena), com aviso no chat (com as coordenadas), feixe de luz e som para todos. Só um por vez; volta para o mar depois de 10 minutos sem ser derrotado ou 1 minuto sem ninguém por perto.
- Vida 900 para um jogador, +60% para cada jogador a mais por perto quando ele surge (acima de 1024 vira resistência).
- Ataques, todos com aviso: **Aurora Boreal** (carrega, depois um feixe congelante que gira devagar atrás do alvo: correr de lado escapa; lentidão), **Tentáculos do Kraken** (círculos vermelhos sob os jogadores e, um instante depois, tentáculos de gelo saem do chão e jogam para cima) e **Anel de Gelo** (quando cercado: empurra e deixa lento). Abaixo de metade da vida fica mais rápido e solta tentáculos extras.
- Recompensa para **todos que causaram dano**: 3000 XP, 400 Dracmas e 25% de chance de Pedra do Destino cada um; no chão caem um equipamento e Fragmentos Sombrios. Tudo configurável (`worldBoss` na config do servidor). Comando de teste: `/cosmocraft worldboss`.

**Dungeons**

As dungeons formam uma escada de tiers. O boss de cada uma dropa duas coisas: a chave do tesouro daquela dungeon e o núcleo que, junto com drops de mobs, crafta a chave da próxima. É a mesma cadeia do Black Clover Republic.

| Tier | Dungeon | Chave de entrada | Boss | Destaques do tesouro |
| --- | --- | --- | --- | --- |
| 1 | Ilha da Rainha da Morte | 9 Fragmentos de Estrela | Líder dos Cavaleiros Negros | Itens de Cosmo comuns, primeira chance de Pedra do Destino |
| 2 | Ruínas de Prata | Núcleo 1 + Fragmentos Sombrios | Um Cavaleiro de Prata | Armadura de Prata do boss (chance) |
| 3 | 12 Casas | Núcleo 2 (abre Áries, cada Casa abre a seguinte) | Um Cavaleiro de Ouro por Casa | Armadura de Ouro daquela Casa |
| 4 | Asgard | Núcleo 3 + materiais de gelo | Guerreiros Deuses | Itens lendários |
| 5 | Santuário Submarino | Núcleo 4 + Escamas | Generais Marinas nos 7 Pilares | Materiais de restauração |
| 6 | Inferno | Núcleo 5 + Essência do Inferno + Oitavo Sentido | Juízes do Inferno | Evolução para armadura Divina |

**Dificuldade:** cada dungeon tem os modos Normal, Difícil e Pesadelo. Quanto mais difícil, mais vida e dano nos inimigos e melhor o loot, com mais chance de Pedra do Destino. O modo só libera depois de vencer o anterior.

**Grupo:** as dungeons são feitas para até 4 jogadores, com a vida dos bosses aumentando por jogador.

**Tesouro:** a chave do tesouro abre uma sala no meio da dungeon com 1 ou 2 baús.

**Progressão de dificuldade (pedido do usuário, 29/11/2026):** a Ilha da Rainha da Morte é a régua do nível mais fácil: arenas, ondas e um chefe. A partir do tier 2, cada dungeon fica mais difícil em tudo, e nenhuma pode ser só "arena + chefe":

| Tier | Inimigos | Puzzles | Parkour e terreno | Chefe |
| --- | --- | --- | --- | --- |
| 1 Ilha | Ondas simples | Nenhum (só a sala do tesouro) | Caminho plano | 3 fases, ataques simples |
| 2 Ruínas de Prata | Elites com escudo e combos, atiradores atrás de cobertura, emboscadas | Constelação: ativar pilares na ordem certa; alavancas e placas de pressão (funcionam no modo Aventura) | Plataformas que desmoronam, saltos sobre o vazio, armadilhas de dardos | Ataques anunciados no chão, invoca ajudantes, fase com escudo que exige puzzle |
| 3 12 Casas | Guardas fortes por Casa, minichefes | Um puzzle temático por Casa (ex.: labirinto de ilusões de Gêmeos, espelhos de luz, estrelas de Áries) | Escadarias longas, plataformas móveis, lava subindo | Um Cavaleiro de Ouro por Casa, cada um com mecânica própria |
| 4+ (sagas futuras) | Mais elites e combinações | Puzzles em várias etapas e em grupo | Parkour difícil com tempo | Bosses de raide |

- Os números (vida, dano, quantidade de inimigos, tempo) ficam na config por tier e por modo (Normal, Difícil, Pesadelo).
- Tudo continua funcionando no modo Aventura: puzzles usam botões, alavancas, placas de pressão e entidades, nunca quebrar ou colocar blocos.
- Quem fica fraco sempre pode desistir (volta para casa e perde a chave) e voltar mais forte.

No lançamento 1, só os tiers 1 e 2, as 3 primeiras Casas (Áries, Touro e Gêmeos) e um world boss.

## Controles e interface

Todas as teclas são reconfiguráveis no menu de controles do Minecraft. Estas são as padrão sugeridas.

| Tecla | Ação |
| --- | --- |
| Z, X, C, V, B | Técnicas 1 a 5 |
| R | Vestir ou guardar a armadura |
| G | Ligar ou desligar a Aura de Cosmo |
| Segurar G | Explosão de Cosmo |
| H | Sétimo Sentido (quando disponível) |
| K | Menu de status e atributos |
| J | Menu de técnicas |
| M | Menu de fast travel |
| Alt esquerdo ou Shift duplo | Dash (investida) |

**HUD:** barra de Cosmo dourada acima da barra de fome, ícones das 5 técnicas com o cooldown e o símbolo da constelação do jogador. **Ao lado das técnicas** (pedido do usuário, 02/12/2026), as teclas da investida, da Aura de Cosmo (com "segure: Explosão" a partir do nível da Explosão; amarela quando a Aura está ligada) e do Sétimo Sentido (quando liberado), para ninguém descobrir por acaso.

**Renascer com a armadura** (pedido do usuário, 02/12/2026): quem tem armadura sempre renasce vestido com ela, mesmo que a tenha guardado com R antes de morrer.

**Aura do Cosmo como no anime** (pedido do usuário, 02/12/2026, com referência da cena do Meteoro de Pégaso): névoa de luz suave e fluida em volta do corpo, nada pontudo nem agressivo. Branco-azulado colado no corpo, a cor do Cosmo ficando mais forte para fora; nuvens macias subindo devagar e balançando, um pouco mais altas sobre a cabeça e os ombros; contorno de luz colado na silhueta, armadura banhada na cor e luz no chão. Acende ao preparar um golpe, com a Aura de Cosmo ligada, no Sétimo Sentido e nas auras dos golpes; em primeira pessoa só a parte de baixo, para não cobrir a tela.

As teclas K, J, M e N são atalhos que abrem direto a página correspondente do Menu do Cavaleiro (abaixo).

## Interface: menu, mapa e marcador de missão

O Black Clover Republic não tem mapa aberto: tudo passa por um menu em forma de livro, pelo mapa das estátuas de fast travel e por um marcador de missão sempre ativo. Vamos seguir o mesmo modelo, que mantém o jogador focado na história.

**O que o Black Clover Republic mostra (pelas suas fotos do servidor oficial)**

- O menu é o grimório, com páginas de pergaminho. O sumário tem 18 entradas: Stats, Spells, Events, Quests, Guild, Battlepass, Shop, Dashboard, Magic Tools, Store, Arena, Settings, Party, Codex, Modes, Brooms, Alerts e Gamemodes.
- A loja usa uma moeda própria (Yul), mostra a carteira e tem categorias: comida, drops de mobs, blocos, especialidades, ferramentas mágicas, materiais, transferência de Yul e Black Market. Cada item tem botões de comprar e vender 1, 8, 16, 32 ou 64 e um botão de vender tudo.
- O HUD mostra retrato, barra de vida, barra de mana e uma terceira barra no canto superior esquerdo. No canto superior direito fica o rastreador da missão principal, com o objetivo e a distância.
- No mundo, um losango dourado com a distância em metros aparece sobre o destino da missão quando o jogador olha para aquela direção.

**Menu do Cavaleiro (equivalente ao grimório)**

- Abre com uma animação da urna da armadura: a tampa se abre, sai luz na cor do Cosmo do jogador e as páginas aparecem como placas de mármore ou pergaminhos gregos.
- A capa mostra a constelação do jogador, o nível e o posto.

| Página | Conteúdo |
| --- | --- |
| Status | Atributos e pontos para distribuir |
| Técnicas | As 5 técnicas, maestria e desbloqueio |
| Missões | Campanha, secundárias e quadro por rank, com botão para rastrear |
| Eventos | World bosses e eventos de mundo ativos, com horário |
| Ordem | Membros, cargos, missões e baú da Ordem |
| Grupo | Convidar jogadores e entrar em dungeons juntos |
| Loja | Itens padrão comprados e vendidos com a moeda do jogo |
| Mercado | Loja entre jogadores (ver abaixo) |
| Criação | O menu de crafting sem bancada |
| Itens de Cosmo | Equipar e ver os itens de Cosmo |
| Armaduras | Coleção e álbum de constelações |
| Atlas | Descobertas, segredos, bosses vencidos e lore (o Codex do Black Clover) |
| Arena | Fila da Guerra Galáctica e ranking |
| Locomoção | Penas Celestes e outras montarias |
| Configurações | Partículas, tremor de tela, HUD, alertas |

**Moeda e lojas**

- **Moeda:** Dracmas, que caem de mobs, missões e dungeons e são ganhas vendendo itens na Loja.
- **Loja:** mesmo modelo do Black Clover Republic, com categorias (comida, drops, materiais, consumíveis, itens de Cosmo comuns) e botões de 1 a 64 e vender tudo.
- **Mercado:** cada jogador anuncia itens com preço e o anúncio fica visível para todos. Tem busca por nome e filtro por raridade, taxa de 5% sobre a venda para tirar Dracmas da economia e prazo de 48 horas por anúncio. Itens não vendidos voltam por uma caixa de correio no menu.
- **Transferência de Dracmas** entre jogadores, com confirmação.
- A Pedra do Destino não pode ser vendida no Mercado, para o reroll continuar vindo de conteúdo.
- **Como ficou no 1.0:** o Mercado abre pelo botão "Mercado" na Loja (tecla L). Abas Comprar (busca pelo nome e filtro Todas/Comum/Incomum/Raro/Épico), Vender (clicar no item da mochila, quantidade e preço total, mostra quanto você recebe com a taxa), Meus anúncios (cancelar) e Correio (pegar um ou tudo). Até 10 anúncios por jogador, preço máximo 100 milhões. Quem vende recebe na hora se estiver online, senão pelo Correio. As armaduras também não podem ser vendidas. Transferência: `/pagar <jogador> <quantia>` (ou `/pay`) pede confirmação com um botão no chat. Tudo configurável (`market` na config do servidor).

**Mapa das estátuas de fast travel**

- Clicar numa estátua abre um mapa ilustrado com as estátuas liberadas e o local da próxima missão da história.
- **Melhoria:** cada estátua mostra a distância até a missão, e a mais próxima fica destacada, para o jogador não precisar calcular.
- Estátuas ainda não ativadas aparecem apagadas, como incentivo para explorar.

**Marcador de missão**

- Um losango no mundo marca o destino, com a distância em metros, e só aparece quando o jogador olha para aquela direção.
- Rastreador no canto superior direito com o ato, o objetivo e a distância.
- **Melhoria:** cor do marcador por tipo de missão (dourado para história, prateado para secundárias, cor da Ordem para missões de Ordem) e uma opção de seta na borda da tela quando o destino está fora da visão.

**HUD**

- Canto superior esquerdo: retrato com o símbolo da constelação, vida, Cosmo e uma barra de fôlego para o dash.
- Embaixo: as 5 técnicas com cooldown.
- O Black Clover Republic tem Battlepass e Store no servidor oficial. Num mod de fã de Cavaleiros do Zodíaco, a recomendação é não vender nada por dinheiro real (direitos da obra e regras da Mojang). Um passe de temporada gratuito, com recompensas cosméticas por jogar, mantém o engajamento sem esse risco.

### Tela de carregamento das viagens (pedido do usuário em 30/11/2026)

Nas viagens longas (estátuas de Atena, entrar e sair de dungeons, renascer longe) aparece uma tela própria no lugar do mundo vazio carregando:

- Céu estrelado, "Viajando para <lugar>" em dourado no alto.
- No meio, uma cena parada em moldura dourada, como uma splash art (pedido do usuário: imagem, não animação), montada com os modelos do mod: um Cavaleiro de Bronze acertando um inimigo com sua técnica, congelado no impacto. São 5 cenas sorteadas: Meteoro de Pégaso (Seiya x Cavaleiro Negro), Cólera do Dragão (Shiryu x soldado de Prata), Pó de Diamante (Hyoga x Misty), Corrente Nebulosa (Shun x bandido) e Ave Fênix (Ikki x líder Negro). Cada uma tem o céu na cor do Cosmo do herói, a constelação dele, linhas de velocidade saindo do impacto, colunas do Santuário ao fundo e o nome da técnica no canto.
- Embaixo, um quadro com uma dica do jogo (sorteada entre 22, com as teclas atuais do jogador) e uma barra de carregamento.
- A tela fica no mínimo 3 segundos (opção do cliente) e só some quando o destino já está carregado e desenhado, então o jogador nunca cai nem vê o mundo vazio. Enquanto ela aparece (6 segundos, na config), o jogador não toma dano.
- Opções do cliente: desligar a tela e mudar o tempo mínimo. Os Cavaleiros de Bronze do torneio e das cenas usam rosto e cabelo próprios (Seiya, Shiryu com cabelo longo em 3D, Hyoga, Shun, Ikki).

## Hub: o Santuário

O Santuário é o hub: é onde o jogador nasce e onde ficam todos os serviços, a no máximo 30 segundos de caminhada da praça central. A Escadaria das 12 Casas sobe a montanha ao fundo e aparece de qualquer ponto do hub, lembrando o jogador do objetivo maior.

Mapa do hub (Praça de Atena no centro, caminhos diretos para as outras 8 áreas):

| | | |
| --- | --- | --- |
| Templo do Mestre: roleta das armaduras, missões da campanha | Escadaria das 12 Casas: entrada do ato 3, visível de todo o hub | Salão das Ordens: criar e gerir Ordens, ranking |
| Loja e Mercado: loja, mercado, correio, transferência de Dracmas | **Praça de Atena (centro): spawn, estátua de viagem, quadro de missões por rank** | Arena Guerra Galáctica: fila de PvP, duelos, placar semanal |
| Forja: ferreiro, restauração, criação sem bancada | Portão das Dungeons: altares por tier, formar grupo | Campos de Treino: bonecos, minigames, mestres de técnicas |

A Praça de Atena fica no centro, com caminhos diretos para as outras 8 áreas.

**Regras do hub**

- **Sem PvP e sem mobs.** É área segura, em modo Aventura.
- **Placas e marcos visuais:** cada área tem uma estátua ou um braseiro da cor dela e o nome flutuando na entrada. Quem entra pela primeira vez se orienta sem ler um tutorial.
- **NPCs com ícone acima da cabeça:** ponto de exclamação dourado para missão de história, prateado para secundária, saco de moedas para lojas, bigorna para a forja.
- **Quadros vivos:** placares de ranking da Arena, das Ordens e do nível mais alto atualizados em tempo real na praça. Mostram para os novatos o que dá para conquistar.
- **Anúncios no céu:** quando um world boss surge ou alguém tira uma armadura de Ouro na roleta, aparece uma mensagem no chat e um feixe de luz sobe no Templo do Mestre.
- **Roleta do Templo:** a estátua de Atena gigante do Templo do Relógio de Fogo fica no meio das 12 chamas. O Oráculo, aos pés dela, gira a roleta com uma Pedra do Destino (o mesmo reroll da pedra). Clicar na estátua também chama o Oráculo.
- **Bonecos de treino** no Campo de Treino: aguentam qualquer golpe e nunca caem.
- **Desempenho:** o hub é construído para ficar leve com muitos jogadores. Se lotar, o servidor pode abrir uma segunda cópia do hub.
- **Outros hubs menores** em cada região (Asgard, Santuário Submarino) seguem o mesmo padrão: estátua de viagem, loja e quadro de missões.

## Guia visual da interface

Toda a interface segue uma identidade só, para o mod parecer um jogo e não um conjunto de menus soltos.

**Identidade**

- **Materiais:** mármore branco, detalhes em ouro e fundo azul-noite com estrelas. As bordas usam a greca grega (padrão em zigue-zague).
- **Tipografia:** fonte pixelada com serifa para títulos e a fonte padrão do Minecraft para textos longos, para manter a leitura fácil.
- **Constelações** como decoração: pontos ligados por linhas finas nos fundos, nos cantos e nos carregamentos.

**Cores de raridade** (itens, armaduras na roleta, Mercado)

| Raridade | Cor |
| --- | --- |
| Comum | Branco |
| Incomum | Verde |
| Rara | Azul |
| Épica | Roxo |
| Lendária | Dourado |
| Mítica | Vermelho com brilho animado |

**Animações e som**

- Toda tela abre e fecha com animação curta (no máximo 0,3 s): a urna para o menu, um pergaminho desenrolando para o quest log.
- Botões reagem ao passar o mouse (brilho dourado) e ao clicar (som de metal suave).
- **Notificações** no canto superior direito, com ícone e uma linha de texto: missão atualizada, item raro recebido, nível novo. Somem sozinhas depois de 4 segundos.
- **Subir de nível:** coluna de luz na cor do Cosmo e um som curto. Visível para quem está perto.

**Elementos de combate**

- **Números de dano** flutuando sobre o alvo, maiores e dourados nos críticos (com opção de desligar).
- **Barra de boss** no topo da tela com nome, título ("Cavaleiro de Ouro de Áries") e marcas de fase.
- **Placa de nome** acima dos jogadores com Ordem, posto e nível.
- **Tooltips de RPG** nos itens: raridade, atributos e uma linha de lore em itálico.

**Telas especiais**

- **Tela de carregamento** com uma constelação e uma dica de jogo.
- **Tela de morte** com o nome de quem derrotou o jogador e um botão para voltar à estátua mais próxima.
- **Roleta da armadura:** fundo de céu estrelado, as constelações passando e desacelerando, e a armadura sorteada se montando na tela com a cor da raridade.

**Acessibilidade**

- Escala da interface ajustável e modo de alto contraste.
- Raridades com ícone além da cor, para quem tem daltonismo.

## Servidor sem blocos e crafting

No servidor, ninguém coloca nem quebra blocos, como no servidor oficial do Black Clover Republic. Por isso todo o crafting do mod funciona sem bancada no mundo.

- **Modo Aventura:** o servidor roda em modo Aventura, que já impede colocar e quebrar blocos sem precisar de plugin. Uma regra do mod também pode bloquear isso, para quem quiser no Sobrevivência.
- **Menu de criação próprio:** uma tecla (sugestão: N) abre o menu do mod com as receitas desbloqueadas: chaves, itens de Cosmo e consumíveis. Mostra o que falta de cada material e crafta com um clique. Não depende de nenhum bloco.
- **Fusão automática:** ao juntar 9 Fragmentos de Estrela no inventário, aparece um aviso e um clique com o botão direito nos fragmentos forma a chave.
- **Altar da dungeon:** a entrada de cada dungeon tem um altar. Quem chega com os materiais certos pode entregar direto ali, sem precisar fazer a chave antes.
- **NPCs de serviço nos hubs:** o ferreiro de Jamiel (forja e restauração) e um mercador ficam em locais fixos, perto das estátuas de fast travel.
- **Receitas só do mod:** as receitas usam um tipo próprio, então não aparecem na bancada vanilla e o vanilla não interfere.

## Ordens, postos e PvP

As Ordens são as guildas do mod. Cada jogador mostra a Ordem e o posto ao lado do nome, no chat global e acima da cabeça, como no servidor do Black Clover Republic.

**Formato no chat:** `[Ordem de Pégaso] [Ouro] Nome: mensagem`. A cor da tag segue o posto.

**Dois tipos de posto**

| Posto | Como sobe | Mostra |
| --- | --- | --- |
| Hierarquia do Santuário (individual) | Aspirante, Cavaleiro de Bronze, Prata, Ouro e, no topo do servidor, Grande Mestre. Sobe pelo tier da armadura e por mérito (estrelas ganhas em missões e dungeons) | Tag de posto no chat |
| Cargo na Ordem | Líder, Vice-líder, Veterano, Membro. Definido pelo líder | Ícone ao lado do nome dentro da Ordem |

**Ordens**

- Criadas com um item ou NPC no Santuário, com nome, cor e símbolo de constelação.
- Limite de membros configurável (sugestão: 20).
- Chat próprio da Ordem e convite por comando ou menu.
- Missões de Ordem: metas semanais (por exemplo, derrotar 50 Cavaleiros Negros) que dão estrelas e um baú coletivo.
- Ranking de Ordens por estrelas, exibido num quadro no Santuário.

**PvP**

Não achei detalhes de como o PvP funciona no Black Clover Republic. A proposta é PvP por zonas, para não punir quem só quer jogar a campanha.

| Zona | Regra |
| --- | --- |
| Santuário e hubs | Sem PvP |
| Mundo aberto | PvP só entre quem ligou o modo PvP (com tempo mínimo para desligar, para evitar fuga em luta) |
| Duelo | Convite de 1 contra 1 em qualquer lugar, os dois aceitam |
| Arena da Guerra Galáctica | Torneio com ranking e recompensa semanal. Atributos nivelados para o nível não decidir sozinho |
| Guerra de Ordens | Evento agendado: Ordens disputam o controle de uma das 12 Casas por uma semana, com bônus para a vencedora |

Ninguém perde itens ao morrer em PvP. O vencedor ganha pontos de ranking e, no mundo aberto, uma parte pequena do XP do perdedor.

**Como ficou no Lançamento 1.0**
- Comandos em português e inglês: `/ordem` (`criar`, `convidar`, `aceitar`, `sair`, `expulsar`, `promover`, `rebaixar`, `cor`, `info`, `lista`, `chat`) ou `/order`; `/oc <mensagem>` fala no chat da Ordem. Convites e duelos têm botão clicável [Aceitar] no chat.
- Fundar uma Ordem custa 500 Dracmas; até 20 membros; 10 cores. Líder e Vice convidam e expulsam; só o Líder promove, rebaixa e troca a cor; promover o Vice passa a liderança. Se o Líder sai, o cargo mais alto assume.
- Chat: `<[Ordem] [Posto] Nome> mensagem`, na cor da Ordem e do posto. Lista do Tab com o nível. Placa acima da cabeça: `[Ordem] [Posto] Nome Nv 25` e ⚔ vermelho quando o PvP está ligado.
- Posto do Santuário pelo tier da armadura: Aspirante (sem armadura), Bronze, Prata, Ouro. Grande Mestre, mérito por estrelas, missões semanais, baú e ranking de Ordens ficam para depois do 1.0.
- PvP: `/pvp` liga e desliga (fica ligado pelo menos 60 s e não desliga até 15 s depois do último golpe entre jogadores). Nunca no Santuário, perto das estátuas de Atena ou nas instâncias do mod (dungeons, Casas); nunca entre membros da mesma Ordem.
- Duelo: `/duelo <jogador>`, o outro aceita, contagem de 3 segundos, ninguém de fora interfere, ninguém morre (quem cairia perde e fica com 30% da vida). Empate se passar de 5 minutos ou se os dois se afastarem mais de 48 blocos; quem sai do jogo perde.
- No mundo aberto, quem vence leva 3% do XP do próximo nível do perdedor e 1 ponto de PvP; os itens ficam com o perdedor. Tudo configurável (`social` na config do servidor).

## Elementos de RPG

O loot e a progressão seguem o modelo do Black Clover Republic, que tem mais de 70 ferramentas mágicas com tooltip de RPG, forja e mochilas.

- **Itens de Cosmo** (o equivalente às ferramentas mágicas): amuletos, braceletes e relíquias com raridade (comum, rara, épica, lendária) e bônus como Cosmo máximo, regeneração e redução de cooldown. O tooltip mostra os atributos e a raridade.
- **Forja em Jamiel:** um NPC ferreiro restaura armaduras e melhora itens usando materiais das dungeons.
- **Mochila:** item de inventário extra, com tamanhos maiores por raridade.
- **Quest log** com cara de pergaminho do Santuário, listando a campanha e as quests secundárias.
- **Visual do personagem:** cabelo, olhos e marcas escolhidos ao entrar. Um item permite mudar só o visual depois.

## Melhorias em relação ao Black Clover Republic

A proposta é manter a fórmula e corrigir os pontos que mais frustram em jogos de gacha e RPG.

| Melhoria | Por que vale a pena |
| --- | --- |
| Reroll com escolha e pity (ver Reroll) | O jogador nunca perde uma armadura boa por azar, e todo mundo sabe que um dia sai Ouro |
| Reroll mantém o nível e devolve os pontos | Ninguém precisa recomeçar do zero para experimentar outra armadura |
| Maestria de técnica: usar uma técnica sobe o nível dela (mais dano, menos cooldown) | Dá motivo para usar todas as técnicas, não só a mais forte |
| Queimar o Cosmo: segurar a tecla carrega a técnica para um golpe mais forte | Deixa o combate mais habilidoso e com a cara do anime |
| Dungeons com mecânicas, não só arena de boss: o labirinto de ilusões em Gêmeos, armadilhas, salas de desafio | Um review do Black Clover Republic reclama que a dungeon é basicamente uma arena com um boss |
| Bosses com fases e ataques anunciados (aviso visual antes do golpe) | Luta justa e mais divertida em grupo |
| Bônus de grupo por constelações: Pégaso, Dragão, Cisne, Andrômeda e Fênix juntos ganham um buff | Incentiva jogar com amigos e combinar armaduras |
| Regiões do mapa por faixa de nível | O jogador sabe para onde ir e os mobs do caminho têm o nível certo |
| Arena da Guerra Galáctica: torneio PvP com ranking e recompensa semanal | Conteúdo repetível depois de terminar a campanha |
| Álbum de constelações com as armaduras já obtidas | Objetivo de colecionador, que combina com gacha |
| Tudo configurável: chances da roleta, spawn de dia, dificuldade | Donos de servidor ajustam sem mexer no código |

## Ideias de outros mods e servidores de sucesso

As melhores ideias vêm de quatro referências: as dungeons do Hypixel SkyBlock, o MMORPG Wynncraft e os mods de anime mais baixados (Dragon Block C, Jujutsu Craft e os de Naruto).

| Origem | Mecânica | Como entra no nosso mod |
| --- | --- | --- |
| [Hypixel SkyBlock (Catacombs)](https://hypixelskyblock.minecraft.wiki/w/Master_Mode) | Andares em sequência; vencer o último libera o Master Mode | Vencer o Inferno libera o modo Pesadelo de todas as dungeons |
| [Hypixel SkyBlock (Classes)](https://hypixelskyblock.minecraft.wiki/w/Classes) | Classes de dungeon: Tank, Berserk, Mage, Healer, Archer | Função no grupo escolhida na entrada (Ataque, Defesa, Suporte), com bônus pequeno. Combina com armaduras como Andrômeda (suporte) e Dragão (defesa) |
| Hypixel SkyBlock (Pontuação) | Nota por run com segredos, tempo e mortes; baús extras exigem nota alta | Nota de S a D no fim de cada dungeon. Segredos escondidos e salas opcionais aumentam a nota e o loot |
| [Hypixel SkyBlock (Bênçãos)](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Blessing) | Bênçãos achadas na dungeon dão atributos ao grupo até o fim da run | Bênçãos de Atena escondidas nas dungeons |
| [Wynncraft](https://wynncraft.wiki.gg/wiki/Version_History) | Eventos de mundo; raids com sala de instrução antes de cada desafio; dificuldade opcional por mais recompensa | Eventos de mundo (invasão de Espectros num vilarejo). Uma sala de instrução antes de cada mecânica nova de boss |
| [Wynncraft](https://www.wynncraft.com) | Guildas capturam territórios | Guerra de Ordens pelas 12 Casas (já no documento) |
| Wynncraft (Content Book) | Livro que lista quests, descobertas, segredos e cavernas para completar | Atlas do Santuário: registra descobertas, segredos, bosses e armaduras vistas |
| Dragon Block C e addons | Pontos de treino ao causar dano; treinos específicos; mestres que ensinam técnicas | Locais de treino (cachoeira, geleira, ilha vulcânica) com minigames curtos e mestres que ensinam técnicas extras |
| [Jujutsu Craft](https://www.curseforge.com/projects/471288) | Expansão de Domínio, Black Flash, técnicas lendárias liberadas por condições | Choque de Cosmo: quando duas ultimates se encontram, os jogadores disputam apertando a tecla. Golpe crítico com timing perfeito |
| [Addons do Jujutsu Craft](https://www.curseforge.com/minecraft/mc-mods/jujutsu-mission) | Mestres NPCs ensinam as técnicas lendárias por missões, em vez de liberar por grind | O Sétimo e o Oitavo Sentido são liberados por cadeias de missões com um mestre |
| [Mods de Naruto](https://www.curseforge.com/minecraft/mc-mods/naruto-unleashed) | Postos de Genin a Kage e missões por rank D, C, B, A e S | Missões do quadro do Santuário por rank, liberadas pelo posto |
| [Chakra: Bound](https://www.curseforge.com/minecraft/mc-mods/chakra-bound) | Movimento ninja (escalar parede, dash, salto de chakra, andar na água) e equipamento de treino | Movimento de Cavaleiro: dash, salto duplo com Cosmo e corrida pelas paredes |

**Efeitos visuais que fazem diferença** (padrão nos mods de anime mais populares)

- Partículas fortes por técnica, com a cor da armadura. O [Naruto: New Shinobi Era](https://modrinth.com/mod/nnse) usa a biblioteca AAA Particles junto com GeckoLib, uma opção para o nosso mod.
- Tremor de tela e um congelamento rápido no impacto dos golpes fortes.
- Câmera lenta de meio segundo e a constelação aparecendo no céu atrás do jogador ao usar uma ultimate.
- Brilho dourado e som marcante ao despertar o Sétimo Sentido.
- Aura de Cosmo visível para os outros jogadores, mais intensa conforme o nível.

## Roadmap e prompts

O mod sai em 5 fases. Cada uma termina com algo jogável e testado antes de começar a próxima.

1. Fundação: projeto NeoForge 1.21.1, Cosmo, níveis, atributos, HUD e dados do jogador salvos
2. Primeira armadura: Pégaso completa (urna, 5 técnicas com efeitos visuais, Mestre, roleta com raridades e reroll)
3. Início do jogo: quest de fast travel, pontos de viagem e as outras 4 armaduras de Bronze
4. Mundo: mobs de dia e noite, chaves, dungeons tiers 1 e 2, 3 Casas, Pena Celeste, world boss → **Lançamento 1**

> **Atualização 02/12/2026 (auditoria Q03):** o plano original acima (Lançamento 1 com 3 Casas) é histórico. O Lançamento 1 real é a campanha completa até Saga, com as 12 Casas, 20 armaduras (5 Bronze, 3 Prata, 12 Ouro) e 100 técnicas. A prioridade agora é a qualidade desse conteúdo; Poseidon, Hades, Asgard e armaduras Divinas jogáveis ficam para depois, sem data.
5. Expansões: Pratas, Ouros restantes, Poseidon, Asgard, Inferno e armaduras Divinas

As fases 1 a 4 formam o Lançamento 1. A fase 5 entra em atualizações.

**Como pedir ao Claude Code ou ao Codex**

- Um pedido por funcionalidade, sempre colando a seção correspondente deste documento.
- Peça para rodar `gradlew build` e `gradlew runClient` e corrigir os erros antes de encerrar.
- Ao fim de cada fase, faça um commit no Git para poder voltar atrás.

**Exemplos de prompt**

1. Fase 1: "Crie um mod NeoForge 1.21.1 chamado cosmocraft. Adicione um sistema de Cosmo por jogador (atual, máximo, regeneração), nível, XP e pontos, salvos com data attachments e sincronizados com o cliente. Mostre uma barra de Cosmo dourada no HUD. Use a seção Cosmo, níveis e atributos como especificação."
2. Fase 1: "Adicione o menu de status na tecla K com os 8 atributos da tabela, permitindo gastar pontos. Aplique os bônus via attribute modifiers."
3. Fase 2: "Crie o sistema de técnicas: registro de técnicas com custo de Cosmo e cooldown, teclas Z X C V B, pacotes cliente-servidor. Implemente as 5 técnicas de Pégaso da tabela."
4. Fase 2: "Crie o item urna da armadura e o NPC Mestre com a roleta de constelações descrita em Início do jogo. A armadura usa modelo GeckoLib; deixe um modelo placeholder até eu enviar o meu."
