# Plano do passe visual dos golpes (pedido do usuário, 01/12/2026)

**Objetivo:** os golpes de **todos** os Cavaleiros ficarem **mais amplos e chamativos**, fiéis ao anime e bons para clipes (TikTok/YouTube), no nível do que já ficou bom (Cólera do Dragão) e das correntes novas do Andrômeda. Este documento é a lista de trabalho; o ROADMAP aponta para cá (fase V.7).

## Regras de todo golpe
1. **Quatro camadas** (já é regra do DESIGN): preparação (Cosmo juntando, pose), execução, impacto (tremor, congelamento curto, clarão) e rastro.
2. **Ser o objeto do anime, não um projétil genérico.** Corrente é corrente de metal, dragão é dragão, pó de diamante são cristais, rosas são rosas, flechas são flechas. Usar os objetos 3D (`client/fx3d`: `Meshes`, `ObjectScripts`, `FxObjects.solid/glow/metal`) e o `FxObjects.metal` (opaco, com profundidade) para coisas de matéria (metal, gelo, pedra), `glow` só para energia.
3. **Escala:** o golpe precisa ocupar a tela. As supremas devem ter de 6 a 12 blocos de área visível, os golpes básicos pelo menos 3 a 5 blocos de rastro.
4. **Leitura em terceira pessoa e em primeira pessoa:**
   - O efeito não pode nascer escondido atrás do corpo. Sair da mão, na lateral, ou crescer acima do jogador.
   - Testar sempre as duas câmeras.
5. **Impacto forte:**
   - Clarão local (anel e estrelas).
   - Tremor proporcional ao golpe.
   - Partículas voando para fora.
   - Som físico (sem vozes, conforme a memória do projeto).
   - Nas supremas, o título com o nome do golpe e a constelação no céu (já existem).
6. **Respeitar as opções:** qualidade de partículas, desligar tremor e desligar clarão.
7. **Não mudar o dano** sem medir: o equilíbrio foi feito em 01/12/2026 (`tools/balance-techniques.mjs`, regras no DESIGN). Efeito visual pode crescer à vontade; a área de dano só cresce se o teste continuar no alvo.

## Como testar cada golpe
- Autoteste `AUTOTEST_ONLY=chains` (modelo em `ClientAutoTest`): veste uma armadura, coloca 3 zumbis em diagonal, dispara um golpe e fotografa em 3 momentos. A câmera está em primeira pessoa, sem a interface, e a janela vai em `AUTOTEST_SIZE=1280x720`.
- Para cada armadura, copiar o modo trocando a armadura e os slots.
- Fotografar também em terceira pessoa (`THIRD_PERSON_BACK`) com os inimigos em diagonal, para a corrente ou o raio não ficar atrás do corpo.
- `AUTOTEST_ONLY=promo` (com `AUTOTEST_SIZE=1600x900`) refaz as imagens de divulgação depois.

## Estado atual e o que fazer, armadura por armadura

Legenda: ✅ bom, 🔶 melhorar, ❌ refazer.

### Bronze
| Armadura | Golpe | Estado | O que fazer |
| --- | --- | --- | --- |
| Pégaso | Meteoro (T1) | 🔶 | Mais meteoros e maiores, em leque, cada um com rastro; a constelação de Pégaso pisca atrás no começo; impactos em cadeia |
| Pégaso | Investida (T2) | 🔶 | Rastro de penas maior; asas de luz abrindo atrás no arranque |
| Pégaso | Cometa (T3) | 🔶 | Uma esfera única grande, com cauda longa e explosão em anel |
| Pégaso | Rolling Crash (T4) | 🔶 | Espiral de luz bem visível girando os dois corpos até o alto e queda com cratera de luz |
| Pégaso | Cosmo Ardente (T5) | 🔶 | Aura alta em chamas azuis, o cavalo alado de luz atrás do jogador, a constelação no céu |
| Dragão | Cólera do Dragão (T1) | ✅ | Referência de qualidade |
| Dragão | Escudo (T2) | 🔶 | Escudo redondo 3D grande à frente e faíscas ao bloquear |
| Dragão | Dragão Voador (T3) | 🔶 | O corpo vira um dragão de luz verde na investida |
| Dragão | Despertar (T4) | 🔶 | Tatuagem do dragão brilhando nas costas e aura verde |
| Dragão | Cem Dragões (T5) | ✅/🔶 | Mais dragões e a cachoeira de luz atrás |
| Cisne | Pó de Diamante (T1) | 🔶 | Rajada larga de cristais 3D girando, o chão congelando no rastro |
| Cisne | Trovão Aurora (T2) | 🔶 | Feixe com as três cores da aurora boreal, ondulando |
| Cisne | Esquife de Gelo (T3) | 🔶 | O esquife 3D (já existe) maior, com estilhaços ao quebrar |
| Cisne | Furacão de Gelo (T4) | 🔶 | Tornado branco alto e visível, com cristais orbitando |
| Cisne | Execução Aurora (T5) | 🔶 | As mãos unidas no alto, o vaso de cristal atrás e um feixe gigante de zero absoluto |
| Andrômeda | Corrente Nebulosa (T1) | ✅ | Feito em 01/12: corrente de metal real (`chainStrike`) |
| Andrômeda | Defesa Circular (T2) | 🔶 | Corrente de metal girando (já é metal); adicionar a corrente redonda de defesa e faíscas ao bloquear |
| Andrômeda | Onda Relâmpago (T3) | ✅/🔶 | Feito: corrente em zigue-zague. Adicionar raios elétricos rosados nas curvas |
| Andrômeda | Rede de Corrente (T4) | 🔶 | Correntes de metal saindo em estrela para cada inimigo e o desenho da rede no chão |
| Andrômeda | Tempestade Nebulosa (T5) | 🔶 | Nebulosa rosa enorme e correntes de metal girando dentro dela |
| Fênix | Ave Fênix (T1) | 🔶 | A ave de fogo 3D maior, com asas batendo e rastro de chamas |
| Fênix | Investida Flamejante (T2) | 🔶 | Linha de fogo no chão mais longa e alta |
| Fênix | Punho Fantasma (T3) | 🔶 | O raio na testa do inimigo e uma distorção roxa na tela dele |
| Fênix | Chamas da Fênix (T4) | 🔶 | Aura de fogo com asas abertas atrás |
| Fênix | Renascer (T5) | 🔶 | Explosão de penas de fogo e a fênix subindo ao céu |

### Prata
| Armadura | O que fazer |
| --- | --- |
| Lagarto | Lâmina de Vento como crescentes brancos visíveis (hoje usa o cristal); Marble Tripper com círculo no chão e coluna de vento; tornado com detritos |
| Águia | Garras como cortes em X; Eagle Toe Flash com o rastro em forma de águia; Meteoro da Águia terminando numa águia de fogo grande (hoje a ave usa o estilo da Fênix) |
| Corvo | Penas negras 3D (mesh de pena), corvos 3D com asas batendo (base: `BIRD_BODY` e `WING` em escuro), Black Wing Shaft como asa negra gigante |

### Ouro (12)
Para cada um, usar a cena do anime como referência:

| Cavaleiro | Referências do anime |
| --- | --- |
| Áries | Revolução Estelar (chuva de estrelas), Parede de Cristal (painel 3D grande), Extinção Estelar (mar de luz) |
| Touro | Grande Chifre (onda de pressão em forma de chifre); a suprema com três ondas e o touro de luz |
| Gêmeos | Explosão Galáctica (planetas e galáxia entre as mãos, explosão que cobre a tela); Outra Dimensão (rasgo no espaço) |
| Câncer | Ondas do Inferno (almas subindo e o portal do Yomotsu) |
| Leão | Relâmpago (cabeça de leão de luz); Plasma (rede de raios em leque) |
| Virgem | Tesouro do Céu (a roda com os seis caminhos), Kahn (esfera dourada) |
| Libra | As armas de Libra 3D girando; os Cem Dragões de Rozan |
| Escorpião | Agulha Escarlate (traço vermelho e as 14 estrelas marcando o corpo); Antares |
| Sagitário | Flecha dourada 3D grande; chuva de flechas |
| Capricórnio | Excalibur (corte de luz rasgando o chão até longe) |
| Aquário | Esquife de gelo e Execução Aurora com o vaso |
| Peixes | Rosas 3D (vermelhas, negras e a branca), o jardim de rosas |

## Feito nesta conversa (01/12/2026)
- Correntes do Andrômeda de metal real (opacas, saindo da mão e voltando) e Onda Relâmpago em zigue-zague.
- Brilho dourado do Sétimo Sentido na tela.
- Cena de montagem da armadura (`ClothAssemblyScreen`).

## Ordem sugerida
1. Os 5 Bronze, o começo do jogo: Pégaso, Cisne, Fênix, Dragão (T2 a T4) e Andrômeda (T2, T4 e T5).
2. As supremas de Ouro mais vistas: Explosão Galáctica, Excalibur, Agulha Escarlate e Rosas.
3. Prata.
4. O resto do Ouro.
