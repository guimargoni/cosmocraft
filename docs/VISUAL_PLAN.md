# Plano do passe visual dos golpes (pedido do usuário, 01/12/2026)

**Objetivo:** os golpes de **todos** os Cavaleiros ficarem **mais amplos e chamativos**, fiéis ao anime e bons para clipes (TikTok/YouTube), no nível do que já ficou bom (Cólera do Dragão) e das correntes novas do Andrômeda. Este documento é a lista de trabalho; o ROADMAP aponta para cá (fase V.7).

> **06/12/2026:** este plano foi absorvido pela [Operação Lançamento 1](LANCAMENTO_1_SPEC.md). A direção por
> técnica, o estado (PRESERVAR/REFINAR/REFAZER) e as evidências ficam em [TECHNIQUE_MATRIX.md](TECHNIQUE_MATRIX.md).
> Regras novas: quatro materiais (sólido, metálico, translúcido, emissivo), fases preparação/execução/impacto/
> dissipação, escala básica 1–3, intermediária 2–5, suprema 5–12 blocos (visual), e gameplay intocável.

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
- Autoteste genérico `AUTOTEST_ONLY=moves AUTOTEST_ARMOR=pegasus AUTOTEST_SIZE=1280x720` (opcional `AUTOTEST_SLOTS=0,2`): para cada golpe, 3 zumbis em diagonal (no T4 um deles fica perto, para golpes de agarrar), dispara em primeira pessoa e de novo em terceira pessoa (de costas), 3 fotos cada (`autotest_<armadura>_t<n>_1p_a.png`...).
- Folha de contato: `java tools/Montage.java saida.png 3 560 fotos...` junta as fotos numa imagem só para comparar.
- O autoteste `moves` também tira uma foto da carga (`_w`) quando ela é longa (supremas).
- Lição do Cisne: muitas peças de brilho (glow) em fila na direção do olhar somam o brilho e viram uma bola branca no meio da tela; faixas e anéis ao longo de feixes devem ser sólidos (translúcidos).
- Lição do Pégaso: em terceira pessoa a câmera fica bem atrás da cabeça, então tudo que voa na altura dos olhos some atrás do corpo. Os golpes de disparo devem sair acima dos ombros ou para os lados, e objetos colados no próprio jogador (asas, espirais, chamas) não podem aparecer na frente da câmera em primeira pessoa (`ownFirstPerson`).
- Brilho somado: muitos objetos `glow` juntos (cada um com seu bloom) estouram a tela de branco. Para coisas de matéria (penas) usar `solid`.
- `AUTOTEST_ONLY=promo` (com `AUTOTEST_SIZE=1600x900`) refaz as imagens de divulgação depois.

## Estado atual e o que fazer, armadura por armadura

Legenda: ✅ bom, 🔶 melhorar, ❌ refazer.

### Bronze
| Armadura | Golpe | Estado | O que fazer |
| --- | --- | --- | --- |
| Pégaso | Meteoro (T1) | ✅ | Refeito a pedido do usuário: 42 socos de luz saindo de um círculo invisível em pé à frente do corpo (pés à cabeça; o círculo não aparece, só guia a saída), retos e paralelos como um tubo; os projéteis reais saem do mesmo círculo; constelação à frente, clarões nos impactos |
| Pégaso | Investida (T2) | ✅ | Feito: asas de penas abrindo nas costas, penas ficando no ar e passando pela câmera |
| Pégaso | Cometa (T3) | ✅ | Feito: meteoros se juntando na esfera, cauda longa, explosão com anéis finos e estrelas |
| Pégaso | Rolling Crash (T4) | ✅ | Feito: espiral dupla subindo com os dois corpos, cratera de anéis, coluna de luz e pedras na queda |
| Pégaso | Cosmo Ardente (T5) | ✅ | Feito: chamas azuis subindo, asas nas costas, o cavalo alado empinando sobre o campo e a constelação 3D no céu |
| Dragão | Cólera do Dragão (T1) | ✅ | Referência de qualidade |
| Dragão | Escudo (T2) | ✅ | Escudo redondo 3D grande à frente e faíscas ao bloquear |
| Dragão | Dragão Voador (T3) | ✅ | O corpo vira um dragão de luz verde na investida |
| Dragão | Despertar (T4) | ✅ | Tatuagem do dragão brilhando nas costas e aura verde |
| Dragão | Cem Dragões (T5) | ✅ | Mais dragões e a cachoeira de luz atrás |
| Cisne | Pó de Diamante (T1) | ✅ | Feito: rajada que gira e abre em cone, cheia de cristais e brilhos; de fora sai do punho erguido acima da cabeça; o chão congela em placas no caminho |
| Cisne | Trovão Aurora (T2) | ✅ | Feito: três faixas da aurora (verde, azul, violeta) ondulando em volta do feixe, anéis de gelo correndo por ele, cristais nascendo onde bate |
| Cisne | Esquife de Gelo (T3) | ✅ | Feito: espiral de gelo da mão até o alvo, chão congelado, cristais subindo em volta, esquife fechando e explodindo em pedaços grandes |
| Cisne | Furacão de Gelo (T4) | ✅ | Feito: tornado de anéis finos que balançam e alargam para cima, cristais e linhas de vento girando, anel de gelo no chão mostrando o alcance |
| Cisne | Execução Aurora (T5) | ✅ | Feito: na carga, mãos unidas no alto, o vaso de Aquário aparece acima (à frente em 1ª pessoa) e o frio é sugado para as mãos; no golpe, feixe gigante com as três faixas da aurora, anéis e cristais |
| Andrômeda | Corrente Nebulosa (T1) | ✅ | Feito em 01/12: corrente de metal real (`chainStrike`) |
| Andrômeda | Defesa Circular (T2) | ✅ | Feito: corrente enrolada em espiral no chão (como no anime) e anel de corrente girando na cintura; faíscas de metal a cada golpe e a cada projétil bloqueado |
| Andrômeda | Onda Relâmpago (T3) | ✅ | Feito: corrente em zigue-zague com raios elétricos rosados pulando nas curvas (02/12) |
| Andrômeda | Rede de Corrente (T4) | ✅ | Feito: a rede desenhada no chão em corrente de metal (8 raios e 2 anéis) e correntes prendendo cada inimigo |
| Andrômeda | Tempestade Nebulosa (T5) | ✅ | Feito: nebulosa rosa em véus finos girando alto (sem bolas brancas na tela), estrelas e três anéis de corrente de metal girando em alturas e velocidades diferentes |
| Fênix | Ave Fênix (T1) | ✅ | A ave de fogo 3D maior, com asas batendo e rastro de chamas |
| Fênix | Investida Flamejante (T2) | ✅ | Linha de fogo no chão mais longa e alta |
| Fênix | Punho Fantasma (T3) | ✅ | O raio na testa do inimigo e uma distorção roxa na tela dele |
| Fênix | Chamas da Fênix (T4) | ✅ | Aura de fogo com asas abertas atrás |
| Fênix | Renascer (T5) | ✅ | Explosão de penas de fogo e a fênix subindo ao céu |

### Prata
| Armadura | O que fazer |
| --- | --- |
| Lagarto | ✅ Lâmina de Vento: crescente branco de vento voando deitado (02/12); Marble Tripper com círculo no chão e coluna de lâminas de vento subindo; Marble Tornado com tornado de lâminas e pedras girando |
| Águia | ✅ Meteoro da Águia termina numa águia de luz (asas brancas, rastro de estrelas), não mais a ave de fogo da Fênix (02/12); garras como cortes de luz em X; Eagle Toe Flash com águia de luz no corpo |
| Corvo | ✅ Penas negras 3D voando girando e bando de corvos negros 3D com asas batendo e penas caindo (02/12); Black Wing Shaft como asa negra gigante soltando penas |

### Ouro (12)
Para cada um, usar a cena do anime como referência:

| Cavaleiro | Referências do anime |
| --- | --- |
| Áries | Revolução Estelar (chuva de estrelas), Parede de Cristal (painel 3D grande), Extinção Estelar (mar de luz) |
| Touro | Grande Chifre (onda de pressão em forma de chifre); a suprema com três ondas e o touro de luz |
| Gêmeos | ✅ Explosão Galáctica feita em 02/12: sete planetas (um com anéis) girando sobre as mãos erguidas, colidem num clarão de estrelas e, no alvo, a galáxia explode em espiral de estrelas com núcleo brilhante e planetas lançados; Outra Dimensão: o espaço racha como vidro atrás do alvo, um rasgo escuro de bordas roxas abre num vazio com estrelas e uma pequena galáxia, cacos voam e são sugados, e o rasgo se fecha num clarão |
| Câncer | Ondas do Inferno (almas subindo e o portal do Yomotsu) |
| Leão | ✅ Plasma com leque de raios dourados quebrados (02/12); raios de Leão e Sagitário sem os elos de corrente antigos. Falta: cabeça de leão mais detalhada |
| Virgem | Tesouro do Céu (a roda com os seis caminhos), Kahn (esfera dourada) |
| Libra | As armas de Libra 3D girando; os Cem Dragões de Rozan |
| Escorpião | ✅ Agulha Escarlate feita em 02/12: a unha vermelha cresce no indicador e a ferroada voa como um traço vermelho; cada marca acende uma estrela da constelação de Escorpião no corpo do alvo, ligadas por linhas vermelhas (até 14); Antares acende a estrela do coração e a constelação inteira |
| Sagitário | Flecha dourada 3D grande; chuva de flechas |
| Capricórnio | ✅ Excalibur feita em 02/12: lâmina de luz no braço erguido que cai num golpe, crescente de luz e o chão rachando em linha reta até o alcance, com lâminas de luz e pedras saindo da fenda; na Excalibur Sagrada a fenda é gigante e atravessa o campo |
| Aquário | Esquife de gelo e Execução Aurora com o vaso |
| Peixes | ✅ Rosas feitas em 02/12: modelo novo de rosa (três camadas de pétalas em concha, botão, sépalas, caule com espinhos e folha), rosas soltando pétalas no voo e saindo mais à frente em primeira pessoa; Jardim de Rosas com rosas maiores, pétalas girando no ar e névoa rosa fraca do veneno |

## Feito em 02/12/2026
- Pégaso completo (T1 a T5). Peças novas reutilizáveis: `Meshes.WING_BACK` (asa de penas vista de costas), `STREAK` (meteoro), `FEATHER`, `RING_THIN`; `ObjectScripts.constellation` (constelação 3D) e `starBurst`.
- A constelação das supremas no céu agora é 3D (estrelas grandes e feixes), para todas as armaduras.

## Feito nesta conversa (01/12/2026)
- Correntes do Andrômeda de metal real (opacas, saindo da mão e voltando) e Onda Relâmpago em zigue-zague.
- Brilho dourado do Sétimo Sentido na tela.
- Cena de montagem da armadura (`ClothAssemblyScreen`).

## Ordem sugerida
1. Os 5 Bronze, o começo do jogo: Pégaso, Cisne, Fênix, Dragão (T2 a T4) e Andrômeda (T2, T4 e T5).
2. As supremas de Ouro mais vistas: Explosão Galáctica, Excalibur, Agulha Escarlate e Rosas.
3. Prata.
4. O resto do Ouro.

## Primeira pessoa (02/12/2026)
- O brilho (bloom) some quando a câmera está dentro dele: acabou a tela branca em vários golpes de Ouro.
- Touros, cabeça de leão, sol do Leão, Fogo-Fátuo, Trovão Atômico e Execução Aurora nascem mais à frente quando o jogador olha pelos próprios olhos; asas de Sagitário e lótus de Virgem não tapam a visão.
- Ainda cobrem a tela em primeira pessoa: a pedra da Nova Titânica (Touro) e uma forma laranja num golpe de Câncer.
