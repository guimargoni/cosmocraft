# Operação Lançamento 1 — especificação definitiva (usuário, 06/12/2026)

Resumo fiel da especificação enviada pelo usuário. É a ordem de trabalho atual e prevalece sobre o ROADMAP antigo
(fases 5–7 continuam suspensas). Progresso e evidências: [RELEASE_CHECKLIST](RELEASE_CHECKLIST.md) e
[matriz das 100 técnicas](TECHNIQUE_MATRIX.md).

## Correção de 06/12/2026 (usuário)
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

- **Decisão do usuário (06/12/2026, depois):** não gravar mais os vídeos (200 clipes, compilações e referência
  "antes"): dá trabalho demais. Seção "Gravação automatizada" fica **cancelada**; a ferramenta `showcase` permanece
  para uso opcional. Prioridade: terminar os ajustes propostos para o lançamento (passe visual, correções, JAR, textos).

## Missão e limites
- Lançamento 1 = campanha até as 12 Casas e Saga + técnicas muito expressivas + menu cinematográfico com Hades
  levitando diante de um eclipse. Não expandir o escopo.
- **Não desenvolver:** Poseidon, Hades jogável/chefe/técnicas/espada usável/armadura obtível/saga, Asgard, Sapuris
  e Escamas jogáveis, Armaduras Divinas usáveis, Banner Divino, novas dimensões, novas dungeons, servidor oficial,
  torneios novos, novos sistemas de progressão, técnicas além das 100.
- Hades é só teaser: modelo, espada, idle, Cosmo e cena do menu. Recursos organizados para reuso futuro.
- Sem publicação externa, monetização ou ação destrutiva sem autorização. Não mexer em saves pessoais.
  Preservar todos os arquivos do Playtest Bridge (`tools/playtest-bridge`, `docs/auditoria/playtest-bridge-*`).
- Commits por etapa/grupo; push das alterações concluídas; vídeos e quadros fora do Git e do JAR.
- Relatórios curtos: resultados, evidências, problemas e decisões.

## Referências artísticas
- Principal: Saint Seiya Awakening (poses, composição, impacto, dissipação). Secundária: Jujutsu Craft (escala,
  silhuetas, presença no cenário, velocidade, clareza para espectadores). Interna: **Cólera do Dragão** (preservar).
- Nunca copiar modelos, texturas, áudio, animações ou código proprietários; produzir recursos originais.

## Direção global
- Anime 3D dentro do Minecraft: personagens geométricos; efeitos de Cosmo podem ter curvas e formas suaves.
- O elemento principal comunica o golpe sem texto: corrente = corrente, espada = lâmina, palma = mão, esquife =
  bloco de gelo, explosão galáctica = fenômeno cósmico. Esfera genérica ou só partícula vanilla não substitui.
- Quatro materiais: **sólido** (pedra, arma, pétala), **metálico** (armadura, arma: sombra/superfície/reflexo),
  **translúcido** (gelo, correntes de energia, barreiras, mãos espirituais), **emissivo** (contornos, núcleos,
  estrelas, raios). Sem emissivo uniforme; translúcido deixa ver o que está atrás; aditivos não podem virar mancha branca.
- Animação interpolada e independente de FPS; rastros seguem a trajetória real; fitas/curvas 3D para energia,
  vento, lâminas e correntes.
- Reaproveitar `client/fx3d` (Meshes, ObjectScripts, FxObjects), TechniquePoses, CosmoProjectileRenderer,
  ProjectileVisuals, VfxSender/VfxType, ClientAutoTest, GeckoLib 4 e os geradores existentes.

## Fases de toda técnica
Preparação (pose, antecipação, Cosmo convergindo, respeita o tempo de gameplay) → Execução (elemento 3D
reconhecível, origem na mão/arma/corpo, escala e direção claras) → Impacto (só no contato/ativação real; clarão local,
tremor/hitstop proporcionais e configuráveis; nunca simular acerto inexistente) → Dissipação (fade, fragmentação
conforme o material, rastro breve, remoção total). Defesas, buffs, movimentos e passivas mostram ativação, duração,
funcionamento e encerramento (sem explosão forçada).

## Menu de Hades (obrigatório)
- Modelo original do **verdadeiro corpo** de Hades (não Shun possuído): adulto, cabelos longos negros, olhos claros,
  Sapuri divina com peitoral, ombreiras, braçadeiras, cintura, grevas e botas modelados; pontas/ornamentos; asas negras
  segmentadas articuladas; espada com lâmina, guarda, punho e ornamentos. Sem armadura vanilla recolorida.
  Textura principal alvo 512×512 + máscara emissiva separada; fontes editáveis preservadas.
- Paleta: #100E18, #302C40, #77718D, #9E57E8, #D2B3FF, #E5D2FF. Armadura continua negra com reflexos.
- Pose: levitando, tronco ereto, cabeça levemente baixa olhando o observador, pernas relaxadas, asas abertas, espada
  na mão direita apontada diagonalmente para baixo, braço esquerdo relaxado.
- Idle ~8 s em laço sem salto: flutuação ±0,15 bloco, respiração, asas 4–7°, cabelo, espada sutil, Cosmo pulsando ~2,5 s.
- Aura: véus violeta ascendentes, filamentos finos nos contornos, partículas orbitando, rastros leves nas asas,
  emissão discreta na espada. Sem névoa opaca nem bolas genéricas.
- Cenário: céu preto/azul/violeta, eclipse solar monumental (disco negro, coroa dourado-queimado/vermelho/violeta,
  pulsação leve), nebulosa discreta, estrelas, silhuetas do Submundo embaixo.
- Composição: 42% esquerda (logo dourado COSMOCRAFT, "DESPERTE O SEU COSMO", Jogar, Multijogador, Opções, Sair,
  Discord, Apoie o projeto) / 58% direita (Hades + eclipse, "HADES / EM BREVE" — EN "COMING SOON").
  Rodapé "Lançamento I — A Saga do Santuário" / "Release I — The Sanctuary Saga" + versão. Sem splash. Botões escuros
  semitransparentes, borda dourada discreta, destaque no hover. Acessibilidade e idioma preservados. Tela estreita
  escala tudo. Links Discord/apoio só aparecem se configurados (nunca inventar), com confirmação de link externo.
- Implementação: dentro do `CosmoTitleScreen`, renderizador só do cliente, sem entidade registrada, sem mundo/servidor
  oculto; restaurar estados de render; liberar recursos; funciona offline e sem shaders; opção gráfica para reduzir ou
  desligar a animação mantendo a pose.

## Direção individual das 100 técnicas
Ver [TECHNIQUE_TARGETS.md](TECHNIQUE_TARGETS.md) (seção 8 original, transcrita) e a [matriz](TECHNIQUE_MATRIX.md).
Destaques obrigatórios: palma gigante de cinco dedos (Virgem T1), correntes semitransparentes de elos definidos
(Andrômeda), meia-lua afiada a partir da malha CRESCENT (Capricórnio T1), prisma de gelo de seis faces crescendo de
baixo para cima e fragmentando na expiração (Aquário T2, refinado; Cisne T3).

## Gameplay intocável
Dano, alcance, área, recarga, custo, número de acertos, durações, probabilidades, progressão e recompensas não mudam.
O visual se sincroniza com os eventos reais do servidor; nada de entidade de gameplay só para efeito.

## Escala e desempenho
- Básicas 1–3 blocos, intermediárias 2–5, supremas 5–12 (visual, não hitbox); diferença de importância vem da
  composição, preparação, movimento e impacto.
- Primeira pessoa: mira livre, nada gigante dentro da câmera, alvo visível. Observador: pose, origem, silhueta e
  trajetória legíveis.
- LOW mantém o elemento principal e corta secundários (Cólera do Dragão nunca vira partícula genérica).
- Medir FPS/tempo de quadro mediano e p95 antes/depois no mesmo cenário; >15% de piora no mediano = investigar.

## Ordem do passe artístico
1 Hades e menu → 2 Virgem T1 → 3 correntes de Andrômeda → 4 Capricórnio → 5 Esquife (Aquário e Cisne) →
6 demais Bronze → 7 Prata → 8 demais Ouro → 9 correções dos vídeos. Antes de cada grupo: referência visual pelo
autoteste; classificar PRESERVAR / REFINAR / REFAZER VISUAL; matriz com armadura, slot, ID, estado, alteração,
evidência, validação.

## Gravação automatizada (obrigatória)
- Cenário de desenvolvimento `showcase` (ClientAutoTest): mundo descartável, piso neutro, dia fixo, sem chuva, alvos
  reais, nível/equipamento para os 5 slots (fixture identificada), técnicas pelo fluxo normal cliente→servidor.
- Câmera A: primeira pessoa real, HUD ligado, FOV ~75. Câmera B: lateral a ~90°, altura 2,5–4, distância 10–18
  (maior para técnicas grandes), inclinação ~10°, FOV 65, jogador à esquerda disparando para a direita, HUD desligado.
- Duas execuções determinísticas (mesma seed/estado/sequência por tick) alinhadas pelo tick de ativação; nunca
  chamar de simultâneas.
- 1920×1080, 60 FPS (ou 30 estável, informado), sem interpolação; ≥1 s antes da ativação até o fim da dissipação;
  áudio do jogo. H.264 yuv420p CRF 18–20. Saída `artifacts/showcase/raw/<armadura>/<armadura>_tNN_{1p,side}.mp4`,
  `combined/`, `menu/`, `showcase_manifest.csv`. Retomável. FFmpeg/OBS nunca são dependência do mod.
- Vídeos finais: `COSMOCRAFT_100_TECNICAS_DUAL_VIEW.mp4` (2560×1440, 1p à esquerda, lateral à direita, faixa com
  armadura/golpe/slot/contador/câmeras, ordem Pégaso→Peixes, áudio da 1p, cortes secos), `COSMOCRAFT_BRONZE_/PRATA_/
  OURO_DUAL_VIEW.mp4` (reuso, sem rodar o jogo), `COSMOCRAFT_HADES_MENU_IDLE.mp4` (30 s do menu real),
  `COSMOCRAFT_VFX_ANTES_DEPOIS.mp4` (só comparações válidas; ausências declaradas).
- Manifesto validado por ffprobe: 100 IDs únicos, 20 armaduras × 5, 200 clipes, sem vazios/duplicados, ordem e nomes.

## Correções críticas e campanha
Crashes, perda de progresso, mundos corrompidos, bloqueios de campanha, recompensas inutilizáveis, perda de
Vida/Cosmo ou acúmulo de buffs ao trocar armadura, sobreposição de interface, JAR mal instalado, servidor dedicado.
Campanha Rodório→Saga validada por cenários automatizados em lote; fixtures identificadas; nunca afirmar sessão
natural completa sem ter ocorrido.

## Distribuição
JAR candidato (MC 1.21.1, NeoForge, Java 21, GeckoLib atual) testado em perfil limpo e servidor dedicado; sem
Playtest Bridge, ferramentas, capturas, vídeos, temporários, scripts ou credenciais. Descrições PT/EN, changelog,
requisitos, controles, instalação, materiais CurseForge/Modrinth (sem publicar), procedência dos recursos, pendências
de direitos explícitas. Se não justificar estável, beta pública identificada.

## Acompanhamento
Reportar com critérios verificáveis: preparação do lançamento, Hades, menu, técnicas avaliadas/preservadas/
refinadas/refeitas, gravadas 1p/lateral, vídeos compilados X/6, bloqueadores.
