# Checklist do Lançamento 1

Fonte: [LANCAMENTO_1_SPEC.md](LANCAMENTO_1_SPEC.md). Marque `[x]` só com evidência (commit, arquivo, teste ou vídeo).
Ao retomar, siga o primeiro item aberto. Registre bloqueios com a causa exata e avance no que for independente.

## 0. Base
- [x] Estado verificado (06/12/2026): `main` = `origin/main` (`ad4034c`), sem alterações locais além do Playtest Bridge
      não versionado (preservado). Versão 1.0.0-beta.2. FFmpeg 9.0.2 disponível; OBS ausente.
- [x] AGENTS.md, CLAUDE.md, VISAO_E_QUALIDADE.md e VISUAL_PLAN.md apontam para a especificação.

## 1. Hades e menu cinematográfico
- [x] Modelo 3D original de Hades (corpo, cabelo, rosto, Sapuri por peças, asas segmentadas, espada) + fontes editáveis
- [x] Textura 512×512 + máscara emissiva
- [x] Idle de 8 s em laço (flutuação, respiração, asas, cabelo, espada, pulsação 2,5 s)
- [x] Aura (véus, filamentos, partículas orbitando, rastros nas asas, brilho na espada)
- [x] Eclipse e cenário do Submundo
- [x] Layout 42/58, botões, textos PT/EN, rodapé com versão, sem splash, links só se configurados
- [x] Opção gráfica para reduzir/desligar a animação
- [x] Autoteste do título (PT/EN, 1920×1080 e tela estreita) sem sobreposição
- [x] Vídeo `COSMOCRAFT_HADES_MENU_IDLE.mp4` (30 s)

## 2. Passe artístico (ordem da especificação)
- [x] Matriz das 100 técnicas classificada pelas capturas agrupadas (artifacts/eval): 54 PRESERVAR, 46 REFINAR/REFAZER ([TECHNIQUE_MATRIX.md](TECHNIQUE_MATRIX.md))
- [~] Referência visual "antes" de cada grupo — cancelada junto com a gravação
- [x] Virgem T1 — palma de cinco dedos (6c6032d)
- [x] Correntes de Andrômeda (T1–T5) (6c6032d)
- [x] Capricórnio (meia-lua de Excalibur, Corte em Cruz, Espada Sagrada, Excalibur Sagrada)
- [x] Esquife de Gelo (Aquário T2, Cisne T3): bloco translúcido que sobe do chão e estilhaça
- [x] Demais Bronze (Cem Dragões, Punho Fantasma; demais preservadas pelas capturas)
- [x] Prata (Barreira de Ar, Agilidade, Voo da Águia, Mergulho, Voo do Corvo, Tempestade de Corvos, Lâmina de Vento, Garra da Águia, Penas e Bando do Corvo)
- [x] Demais Ouro (Áries, Touro, Gêmeos, Leão, Virgem, Libra, Escorpião, Sagitário, Aquário, Peixes; reverificação em artifacts/verify)
- [x] Gameplay idêntico: as mudanças do passe ficaram em ObjectScripts/Meshes (cliente, só visual) e no estilo do feixe de Sagitário; dano, alcance, recarga e custo intocados; GameTests 45/45
- [~] Desempenho antes/depois: não medido formalmente (limitação registrada); efeitos respeitam a qualidade de partículas

## 3. Gravação — CANCELADA pelo usuário (06/12/2026); ferramenta `showcase` pronta para uso opcional
- [x] Cenário `showcase` (palco, alvos, fixture identificada, determinístico) — commit 4f3bbda
- [x] Câmera lateral de observador
- [x] Captura 1920×1080 de vídeo (FrameCapture + FFmpeg)
- [x] Áudio do jogo nos clipes (OpenAL wave + tools/showcase-mux.mjs)
- [~] Clipes, manifesto e compilações — cancelados pelo usuário (só o vídeo do menu existe)

## 4. Correções críticas e campanha
- [x] Auditoria revisada: E01 (travamento da tela de viagem), E02 (reconstrução do Santuário com confirmação e preservação de contêineres, GameTest hubRebuildKeepsContainers), E03 (resposta do álbum), E04 feitos; E05/E09 ficam como limitações (contratos de teste e ritmo humano)
- [x] Troca de armadura sem perda de Vida/Cosmo e sem acúmulo de buffs (GameTest armorSwapKeepsVitals; 44/44)
- [x] Campanha em lote (autoteste isolado, seed 424242; newworld, start, act1, fortress, silver, act2, ruins, dungeon 84/84, houses e houses2–5, seventh, respawn, resume: todos completos): prólogo → primeira armadura → Guerra Galáctica → Fortaleza Negra → Prata → Ilha da Rainha da
      Morte → Ruínas → 12 Casas → Relógio de Fogo → Sétimo Sentido → Saga → recompensa → morte/retomada → reconexão
- [x] Servidor dedicado: sobe em pasta descartável (modo Aventura, offline), carrega o mod e as dimensões (inclusive dungeons), desliga limpo, sem erros

## 5. Distribuição
- [x] JAR candidato sem ferramentas de desenvolvimento (conteúdo verificado: 1009 entradas, 0 classes de autoteste/captura/vitrine; Playtest Bridge e vídeos fora)
- [x] Servidor dedicado de produção limpo (instalador oficial NeoForge 21.1.268, só o JAR final + GeckoLib 4.9.5, mundo novo, modo Aventura): sobe em 7,7 s, salva e desliga em 1 s, 0 erros. Cliente: validado no ambiente de desenvolvimento isolado; teste no launcher real fica com o usuário (a pasta .minecraft não é tocada)
- [x] Changelog, requisitos, controles, instalação (CHANGELOG.md; docs/release/PAGINA_PT.md e PAGE_EN.md)
- [x] Materiais CurseForge/Modrinth PT/EN (sem publicar): docs/release/
- [x] Procedência dos recursos e pendências de direitos (docs/release/PROCEDENCIA.md)

## Registro
- 06/12/2026 — especificação registrada; checklist criado.
- 06/12/2026 — Hades e menu: modelo original (tools/GenHades.java → geo/animação/textura/glowmask, 223 cubos, 20 ossos),
  refinado com a referência visual do Hades do Saint Seiya Awakening a pedido do usuário (asas de penas em camadas,
  metal preto com reflexo prateado, saia de placas, crista para trás, espada larga), sem copiar recursos. Renderizador
  próprio do cliente (GeoMenuModel, formato GeckoLib 4), cena HadesTitleScene, tela 42/58. Autoteste `title`: PASS em
  PT 1920×1080 e EN 1280×1024. Evidências: docs/evidencias-l1/menu/.
- 06/12/2026 — Captura: FrameCapture (lê o framebuffer, envia ao FFmpeg; inerte sem CAPTURE_DIR). Janela 1920×1061
  (barra de título) completada com faixas pretas para 1920×1080, sem escala. Menu: 32 s, 59,5 FPS reais, 0 quadros
  perdidos. **Sem áudio** (o jogo toca no OpenAL; captura de áudio ainda não implementada — pendência).
- Decisão: menu tem botão "Mods" (NeoForge) e ícones de idioma/acessibilidade; Realms removido. Linha "mod de fã, sem
  vínculo oficial" mantida sob o subtítulo.
- Pendência conhecida: em 1280×1024 a linha de copyright da Mojang encosta na linha do NeoForge (layout vanilla).
- 06/12/2026 — Showcase pronto (2 câmeras, áudio, fim automático do clipe). Usuário cancelou a gravação dos 200 clipes:
  seguir só com os ajustes do lançamento.
- 06/12/2026 — Capricórnio (meias-luas 3D de luz dourada), Esquife de Gelo (bloco translúcido que sobe e estilhaça),
  6 técnicas de Prata e troca de armadura (mantém a fração de Vida/Cosmo, limpa buffs exceto Sétimo Sentido e Armas de
  Libra). Build + GameTests 44/44. Gameplay das técnicas inalterado (só Fx/estilo de feixe).
- 17/12/2026 — Passe artístico concluído com as capturas agrupadas (100 técnicas classificadas; refinamentos só visuais,
  reverificados em artifacts/verify). Travamento ao entrar nas Ruínas (tela de viagem dentro da tarefa de respawn)
  corrigido; desligamento cancela construções pendentes; `/cosmocraft hub` exige `confirm` e preserva contêineres.
  Álbum responde na tela. Build + GameTests 45/45. JAR candidato final: 0 classes de teste; servidor limpo aprovado.
- 18/12/2026 — Nova modelagem de ataques no cliente. Geometria curva, contornos luminosos, feixes e chamas.
  [Escopo e evidências](TECHNIQUE_MATRIX.md#remodelagem-de-18122026). Cenário visual preparado de Pégaso, Virgem e
  Fênix em duas câmeras, com revisão de nove técnicas. Um cliente de revisão falhou ao carregar ToastComponentAccessor
  durante builds simultâneos. Repetição sequencial concluída. Sem mudança de regras. Aprovação individual das 100,
  desempenho e legibilidade em grupo continuam em aberto. As validações de 17/12 referem-se ao JAR anterior.

- Novo passe artístico solicitado pelo usuário: acompanhar [ROADMAP_HABILIDADES.md](ROADMAP_HABILIDADES.md). Planejamento pronto, primeira tarefa 001 aguardando pedido de implementação.
- 18/12/2026 — Pégaso, 001, 002, 003 e 005 revisadas em duas câmeras. Build aprovado, meteor 2/2. Retomar [004 — Rolling Crash](ROADMAP_HABILIDADES.md) para conferir o impacto na queda.
- 18/12/2026 — Cosmo Ardente, revisão das patas e asas do Pégaso. Build e capturas nas duas câmeras concluídos.
