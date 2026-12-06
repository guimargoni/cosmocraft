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
- [ ] Matriz das 100 técnicas com classificação inicial (esqueleto com os 100 IDs feito; classificação pendente) ([TECHNIQUE_MATRIX.md](TECHNIQUE_MATRIX.md))
- [~] Referência visual "antes" de cada grupo — cancelada junto com a gravação
- [x] Virgem T1 — palma de cinco dedos (6c6032d)
- [x] Correntes de Andrômeda (T1–T5) (6c6032d)
- [x] Capricórnio (meia-lua de Excalibur, Corte em Cruz, Espada Sagrada, Excalibur Sagrada)
- [x] Esquife de Gelo (Aquário T2, Cisne T3): bloco translúcido que sobe do chão e estilhaça
- [ ] Demais Bronze
- [~] Prata (Barreira de Ar, Agilidade, Voo da Águia, Mergulho, Voo do Corvo, Tempestade de Corvos feitos; resto a avaliar)
- [ ] Demais Ouro
- [ ] Gameplay idêntico (contratos de técnica e config comparados antes/depois)
- [ ] Desempenho medido antes/depois (mediano e p95)

## 3. Gravação — CANCELADA pelo usuário (06/12/2026); ferramenta `showcase` pronta para uso opcional
- [x] Cenário `showcase` (palco, alvos, fixture identificada, determinístico) — commit 4f3bbda
- [x] Câmera lateral de observador
- [x] Captura 1920×1080 de vídeo (FrameCapture + FFmpeg)
- [x] Áudio do jogo nos clipes (OpenAL wave + tools/showcase-mux.mjs)
- [~] Clipes, manifesto e compilações — cancelados pelo usuário (só o vídeo do menu existe)

## 4. Correções críticas e campanha
- [ ] Revisar relatórios de auditoria para bloqueadores abertos
- [x] Troca de armadura sem perda de Vida/Cosmo e sem acúmulo de buffs (GameTest armorSwapKeepsVitals; 44/44)
- [ ] Campanha em lote: prólogo → primeira armadura → Guerra Galáctica → Fortaleza Negra → Prata → Ilha da Rainha da
      Morte → Ruínas → 12 Casas → Relógio de Fogo → Sétimo Sentido → Saga → recompensa → morte/retomada → reconexão
- [x] Servidor dedicado: sobe em pasta descartável (modo Aventura, offline), carrega o mod e as dimensões (inclusive dungeons), desliga limpo, sem erros

## 5. Distribuição
- [x] JAR candidato sem ferramentas de desenvolvimento (conteúdo verificado: 1009 entradas, 0 classes de autoteste/captura/vitrine; Playtest Bridge e vídeos fora)
- [ ] Teste em perfil limpo (singleplayer) e servidor dedicado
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
