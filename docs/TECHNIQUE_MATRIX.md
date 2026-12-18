# Matriz das 100 técnicas — Lançamento 1

Gerada por `node tools/technique-matrix.mjs` (as colunas de estado são preservadas). Direção artística de cada técnica:
[TECHNIQUE_TARGETS.md](TECHNIQUE_TARGETS.md) (seção 8 da especificação do usuário).
Estados: PRESERVAR, REFINAR, REFAZER VISUAL. Validação: "técnica" (build + contratos) e "humana" (vídeo aprovado pelo usuário).

| # | Armadura | Slot | ID | Estado inicial | Alteração | Evidência | Validação | Nome (PT) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 001 | Pégaso | T1 | pegasus_meteor | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Meteoro de Pégaso |
| 002 | Pégaso | T2 | pegasus_rush | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Investida de Pégaso |
| 003 | Pégaso | T3 | pegasus_comet | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Cometa de Pégaso |
| 004 | Pégaso | T4 | pegasus_rolling_crash | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Rolling Crash |
| 005 | Pégaso | T5 | pegasus_burning_cosmo | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Cosmo Ardente |
| 006 | Dragão | T1 | dragon_rising_dragon | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Cólera do Dragão |
| 007 | Dragão | T2 | dragon_shield | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Escudo do Dragão |
| 008 | Dragão | T3 | dragon_flying_dragon | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Dragão Voador |
| 009 | Dragão | T4 | dragon_awakening | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Despertar do Dragão |
| 010 | Dragão | T5 | dragon_hundred_dragons | REFINAR | cinco dragões extras saem de trás do cavaleiro e serpenteiam à frente | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Cem Dragões de Rozan |
| 011 | Cisne | T1 | cygnus_diamond_dust | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Pó de Diamante |
| 012 | Cisne | T2 | cygnus_aurora_thunder | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Trovão Aurora |
| 013 | Cisne | T3 | cygnus_ice_coffin | REFAZER VISUAL | bloco de gelo translúcido com moldura e rachaduras que sobe do chão; cristais ao redor menores; estilhaça ao fim | código | técnica | Esquife de Gelo |
| 014 | Cisne | T4 | cygnus_ice_hurricane | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Furacão de Gelo |
| 015 | Cisne | T5 | cygnus_aurora_execution | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Execução Aurora |
| 016 | Andrômeda | T1 | andromeda_nebula_chain | REFINAR | elos translúcidos rosa-prateados com contorno rosa emissivo (antes metal opaco) | código | técnica | Corrente Nebulosa |
| 017 | Andrômeda | T2 | andromeda_rolling_defense | REFINAR | elos translúcidos rosa-prateados com contorno rosa emissivo (antes metal opaco) | código | técnica | Defesa Circular |
| 018 | Andrômeda | T3 | andromeda_thunder_wave | REFINAR | elos translúcidos com contorno emissivo; arcos magenta entre elos vizinhos; rastro luminoso da ponta | código | técnica | Onda Relâmpago |
| 019 | Andrômeda | T4 | andromeda_chain_net | REFINAR | elos translúcidos rosa-prateados com contorno rosa emissivo (antes metal opaco) | código | técnica | Rede de Corrente |
| 020 | Andrômeda | T5 | andromeda_nebula_storm | REFINAR | véus curvos translúcidos girando em alturas e raios distintos (antes esferas de nuvem); anéis de elos translúcidos | código | técnica | Tempestade Nebulosa |
| 021 | Fênix | T1 | phoenix_phoenix_wing | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Ave Fênix |
| 022 | Fênix | T2 | phoenix_flaming_rush | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Investida Flamejante |
| 023 | Fênix | T3 | phoenix_phantom_fist | REFINAR | silhueta espectral violeta surge atrás do alvo | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Golpe Fantasma |
| 024 | Fênix | T4 | phoenix_phoenix_flames | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Chamas da Fênix |
| 025 | Fênix | T5 | phoenix_rebirth | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Renascer das Cinzas |
| 026 | Lagarto | T1 | lizard_wind_blade | REFINAR | meia-lua de ar comprimido translúcida com borda prateada e núcleo fino | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Lâmina de Vento |
| 027 | Lagarto | T2 | lizard_air_barrier | REFINAR | seis véus de ar translúcidos girando em volta do usuário | código | técnica | Barreira de Ar |
| 028 | Lagarto | T3 | lizard_agility | REFINAR | imagens residuais esverdeadas e traços de velocidade | código | técnica | Agilidade do Lagarto |
| 029 | Lagarto | T4 | lizard_marble_tripper | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Marble Tripper |
| 030 | Lagarto | T5 | lizard_marble_tornado | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Tornado de Mármore |
| 031 | Águia | T1 | eagle_claw | REFINAR | três cortes curvos finos lado a lado (garra) | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Garras da Águia |
| 032 | Águia | T2 | eagle_toe_flash | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Eagle Toe Flash |
| 033 | Águia | T3 | eagle_flight | REFINAR | asas de luz, penas soltas e linhas de vento | código | técnica | Voo da Águia |
| 034 | Águia | T4 | eagle_dive | REFINAR | ave de luz no mergulho, asas abertas e anel no impacto | código | técnica | Mergulho da Águia |
| 035 | Águia | T5 | eagle_meteor | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Meteoro da Águia |
| 036 | Corvo | T1 | crow_black_feathers | REFINAR | bando com batida de asas em fases diferentes | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Penas Negras |
| 037 | Corvo | T2 | crow_flock | REFINAR | bando com batida de asas em fases diferentes | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Bando de Corvos |
| 038 | Corvo | T3 | crow_flight | REFINAR | asas escuras e explosão de penas negras | código | técnica | Voo do Corvo |
| 039 | Corvo | T4 | crow_black_wing_shaft | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Black Wing Shaft |
| 040 | Corvo | T5 | crow_storm | REFINAR | 14 corvos de sombra orbitando + véus violeta | código | técnica | Tempestade de Corvos |
| 041 | Áries | T1 | aries_stardust_revolution | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Revolução da Poeira Estelar |
| 042 | Áries | T2 | aries_crystal_wall | REFINAR | cristal claro prismático com borda dourada; não escurece a visão em 1ª pessoa | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Parede de Cristal |
| 043 | Áries | T3 | aries_teleport | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Teletransporte |
| 044 | Áries | T4 | aries_crystal_net | REFINAR | fios prismáticos e dourados em dois anéis e ziguezague envolvendo o corpo | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Rede de Cristal |
| 045 | Áries | T5 | aries_starlight_extinction | REFINAR | órbitas inclinadas crescendo, estrelas lançadas e onda de luz no chão | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Extinção Estelar |
| 046 | Touro | T1 | taurus_great_horn | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Grande Chifre |
| 047 | Touro | T2 | taurus_bull_stance | REFINAR | touro espiritual translúcido com contorno dourado (antes bloco de brilho) | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Postura do Touro |
| 048 | Touro | T3 | taurus_bull_charge | REFINAR | cabeça de touro translúcida com contorno | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Investida do Touro |
| 049 | Touro | T4 | taurus_titans_nova | REFINAR | rochas explodem mais à frente em 1ª pessoa (cobriam a tela) | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Nova Titânica |
| 050 | Touro | T5 | taurus_supreme_great_horn | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Grande Chifre Supremo |
| 051 | Gêmeos | T1 | gemini_demon_emperor_fist | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Satã Imperial |
| 052 | Gêmeos | T2 | gemini_labyrinth | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Labirinto de Gêmeos |
| 053 | Gêmeos | T3 | gemini_another_dimension | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Outra Dimensão |
| 054 | Gêmeos | T4 | gemini_golden_triangle | REFINAR | lente escura do vazio dentro do triângulo, com estrelas afundando | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Triângulo Dourado |
| 055 | Gêmeos | T5 | gemini_galaxian_explosion | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Explosão Galáctica |
| 056 | Câncer | T1 | cancer_soul_fire | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Fogo-Fátuo |
| 057 | Câncer | T2 | cancer_dead_faces | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Rostos dos Mortos |
| 058 | Câncer | T3 | cancer_soul_grasp | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Mãos do Yomotsu |
| 059 | Câncer | T4 | cancer_yomotsu_gate | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Portão do Yomotsu |
| 060 | Câncer | T5 | cancer_underworld_waves | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Ondas do Inferno |
| 061 | Leão | T1 | leo_lightning_bolt | REFINAR | raio dourado ramificado e irregular saindo do punho | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Relâmpago de Leão |
| 062 | Leão | T2 | leo_lions_heart | REFINAR | cabeça de leão translúcida com contorno dourado; juba com faíscas | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Coração de Leão |
| 063 | Leão | T3 | leo_lightning_fang | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Presa Relâmpago |
| 064 | Leão | T4 | leo_lightning_plasma | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Relâmpago de Plasma |
| 065 | Leão | T5 | leo_photon_burst | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Explosão de Fótons |
| 066 | Virgem | T1 | virgo_demon_subjugation | REFAZER VISUAL | palma aberta 3D de cinco dedos (corpo translúcido âmbar + contornos e vincos emissivos), cruza o cone em 5 ticks e vira pó dourado; sem o feixe de chifre | autoteste showcase (quadros) | técnica | Rendição Demoníaca |
| 067 | Virgem | T2 | virgo_khan | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Kahn |
| 068 | Virgem | T3 | virgo_six_paths | REFINAR | painel espiritual translúcido por mundo, com símbolo, sobre a mandala | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Seis Caminhos da Reencarnação |
| 069 | Virgem | T4 | virgo_spirit_assault | REFINAR | espíritos humanoides translúcidos de contorno dourado sobem, giram e avançam | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Rendição dos Espíritos |
| 070 | Virgem | T5 | virgo_treasure_of_heaven | REFINAR | lótus dourado translúcido com contorno (antes massa branca); pétalas abrem em sequência | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Tesouro do Céu |
| 071 | Libra | T1 | libra_twin_swords | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Espadas Gêmeas |
| 072 | Libra | T2 | libra_shield | REFINAR | escudo redondo dourado com borda; baixo e discreto em 1ª pessoa | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Escudo de Libra |
| 073 | Libra | T3 | libra_trident | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Tridente de Libra |
| 074 | Libra | T4 | libra_tri_staff | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Bastão Triplo |
| 075 | Libra | T5 | libra_rozan_hundred_dragons | REFINAR | versão dourada dos Cem Dragões sob a constelação de Libra | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Cem Dragões de Rozan |
| 076 | Escorpião | T1 | scorpio_scarlet_needle | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Agulha Escarlate |
| 077 | Escorpião | T2 | scorpio_restriction | REFINAR | linhas escarlates como pernas de escorpião fecham sobre o corpo | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Restrição |
| 078 | Escorpião | T3 | scorpio_stinger_dash | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Ferrão Veloz |
| 079 | Escorpião | T4 | scorpio_fourteen_needles | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Catorze Agulhas |
| 080 | Escorpião | T5 | scorpio_antares | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Antares |
| 081 | Sagitário | T1 | sagittarius_golden_arrow | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Flecha Dourada |
| 082 | Sagitário | T2 | sagittarius_wings | REFINAR | asas mais leves e menores com borda (antes placas opacas em 3ª pessoa) | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Asas de Sagitário |
| 083 | Sagitário | T3 | sagittarius_atomic_thunderbolt | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Trovão Atômico |
| 084 | Sagitário | T4 | sagittarius_arrow_rain | REFINAR | cada flecha em inclinação própria e anel onde cai | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Chuva de Flechas |
| 085 | Sagitário | T5 | sagittarius_arrow_of_justice | REFINAR | arco monumental e flecha com rastro; em 1ª pessoa começam mais à frente | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Flecha da Justiça |
| 086 | Capricórnio | T1 | capricorn_excalibur | REFAZER VISUAL | meia-lua de luz dourada 3D (corpo translúcido + fio emissivo + núcleo) voa à frente do braço-lâmina e deixa um corte no chão; feixe de chifre trocado por pó dourado | autoteste (quadros) | técnica | Excalibur |
| 087 | Capricórnio | T2 | capricorn_jumping_stone | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Pedra Saltitante |
| 088 | Capricórnio | T3 | capricorn_sacred_sword | REFINAR | lâmina dourada no braço + pequena meia-lua de luz | código | técnica | Espada Sagrada |
| 089 | Capricórnio | T4 | capricorn_cross_cut | REFAZER VISUAL | duas meias-luas cruzadas em X (±45°) voando em ±22°; estilo de feixe 'blade' (sem chifre) | autoteste (quadros) | técnica | Corte em Cruz |
| 090 | Capricórnio | T5 | capricorn_holy_excalibur | REFINAR | meia-lua grande + duas meias-luas residuais cruzadas (±28°) | código | técnica | Excalibur Sagrada |
| 091 | Aquário | T1 | aquarius_diamond_dust | REFINAR | anel de rajada fria e cristais cintilando (antes pouco legível) | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Pó de Diamante |
| 092 | Aquário | T2 | aquarius_freezing_coffin | REFAZER VISUAL | bloco de gelo translúcido sobe do chão em volta do alvo, moldura, rachaduras finas e cristais nos cantos; estilhaça ao fim | autoteste (quadros) | técnica | Esquife de Gelo |
| 093 | Aquário | T3 | aquarius_cold_tornado | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Tornado Frio |
| 094 | Aquário | T4 | aquarius_ice_ring | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Anel de Gelo |
| 095 | Aquário | T5 | aquarius_aurora_execution | REFINAR | jarro de gelo translúcido com contorno (antes bola branca) e água de luz | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Execução Aurora |
| 096 | Peixes | T1 | pisces_royal_demon_rose | REFINAR | rosas maiores, legíveis em voo | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Rosas Diabólicas Reais |
| 097 | Peixes | T2 | pisces_rose_thorns | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Espinhos da Rosa |
| 098 | Peixes | T3 | pisces_piranha_rose | REFINAR | rosas negras maiores com contorno escuro | capturas agrupadas (artifacts/eval) + reverificação (artifacts/verify) | técnica + captura | Rosas Piranhas |
| 099 | Peixes | T4 | pisces_rose_garden | PRESERVAR | sem mudança; captura obstruída por um morador (rosas no chão não visíveis no quadro) | capturas agrupadas (artifacts/eval) | técnica (captura inconclusiva) | Jardim de Rosas |
| 100 | Peixes | T5 | pisces_bloody_rose | PRESERVAR | já expressiva nas capturas; sem mudança | capturas agrupadas (artifacts/eval) | técnica + captura | Rosa Sangrenta |

## Remodelagem de 18/12/2026

A tabela acima conserva as decisões do passe de 17/12. A revisão abaixo substitui “sem mudança” nos recursos atingidos. Uma malha compartilhada afeta várias técnicas. A lista identifica o que foi alterado e separa as amostras vistas no cliente das demais mudanças.

| Grupo | Modelagem e movimento |
|---|---|
| Pégaso | T1 com punhos arredondados e três caudas curvas por meteoro, T2 com duas camadas de penas e T5 com silhueta equina em galope e luz reduzida |
| Virgem | T1 com dedos contínuos, selo e auréola giratória, T2 com pétalas curvas e esfera mais transparente, T3 com roda ornamentada e lótus de luz contida, T4 com espíritos de cauda fluida, T5 com nova roda e lótus |
| Fênix | Corpo com bico recurvado, crista e cauda de cinco penas, asas em camadas, fogo com núcleo amarelo e bordas curvas. Faíscas e brasas nos efeitos de fogo |
| Dragão, Touro e Leão | Focinhos, presas, juba e chifres modelados por perfis, segmentos de dragão afilados e pernas de touro em passada |
| Cisne e Aquário | Flocos ramificados de seis pontas no Pó de Diamante. Contornos de gelo reativados |
| Libra, Escorpião e Sagitário | Lâmina com nervura, tridente curvo, bastão com ponteiras, agulha com farpas e flecha com aletas |
| Demais usos compartilhados | Penas e pássaros, máscaras e espíritos, estrelas de pontas finas, filamentos helicoidais nos feixes largos. O passe de luz volta a desenhar bordas já definidas em correntes, cortes, cristais e outros objetos |

### Evidência e limites

As imagens locais em `artifacts/vfx-20261218/estudo` vêm do cenário preparado `moves` de ClientAutoTest, com as cinco técnicas de Pégaso, Virgem e Fênix em duas câmeras. A pasta `revisao` guarda a repetição de um subconjunto após ajustes. Essas capturas usam preparação artificial, alvos estáticos e HUD oculto. Não integram a sessão natural de [Playtest Bridge](PLAYTEST_BRIDGE.md). O veredito NO_CHECKS significa execução para imagens sem asserções visuais. Não houve gravação de vídeo.

O carregamento das 61 malhas públicas de Meshes produziu 7.121 quadriláteros com coordenadas finitas. Esse número soma as definições, sem medir custo por quadro. A revisão individual das 100 técnicas continua aberta, assim como a legibilidade em combate multiplayer e a medição de desempenho. Conferir em especial a sobreposição de luz em ataques simultâneos e o recorte das formas grandes perto do solo.
