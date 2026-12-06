# Checklist do Lançamento 1

Fonte: [LANCAMENTO_1_SPEC.md](LANCAMENTO_1_SPEC.md). Marque `[x]` só com evidência (commit, arquivo, teste ou vídeo).
Ao retomar, siga o primeiro item aberto. Registre bloqueios com a causa exata e avance no que for independente.

## 0. Base
- [x] Estado verificado (06/12/2026): `main` = `origin/main` (`ad4034c`), sem alterações locais além do Playtest Bridge
      não versionado (preservado). Versão 1.0.0-beta.2. FFmpeg 9.0.2 disponível; OBS ausente.
- [x] AGENTS.md, CLAUDE.md, VISAO_E_QUALIDADE.md e VISUAL_PLAN.md apontam para a especificação.

## 1. Hades e menu cinematográfico
- [ ] Modelo 3D original de Hades (corpo, cabelo, rosto, Sapuri por peças, asas segmentadas, espada) + fontes editáveis
- [ ] Textura 512×512 + máscara emissiva
- [ ] Idle de 8 s em laço (flutuação, respiração, asas, cabelo, espada, pulsação 2,5 s)
- [ ] Aura (véus, filamentos, partículas orbitando, rastros nas asas, brilho na espada)
- [ ] Eclipse e cenário do Submundo
- [ ] Layout 42/58, botões, textos PT/EN, rodapé com versão, sem splash, links só se configurados
- [ ] Opção gráfica para reduzir/desligar a animação
- [ ] Autoteste do título (PT/EN, 1920×1080 e tela estreita) sem sobreposição
- [ ] Vídeo `COSMOCRAFT_HADES_MENU_IDLE.mp4` (30 s)

## 2. Passe artístico (ordem da especificação)
- [ ] Matriz das 100 técnicas com classificação inicial ([TECHNIQUE_MATRIX.md](TECHNIQUE_MATRIX.md))
- [ ] Referência visual "antes" de cada grupo (autoteste)
- [ ] Virgem T1 — palma de cinco dedos
- [ ] Correntes de Andrômeda (T1–T5)
- [ ] Capricórnio (meia-lua de Excalibur e demais)
- [ ] Esquife de Gelo (Aquário T2, Cisne T3)
- [ ] Demais Bronze
- [ ] Prata
- [ ] Demais Ouro
- [ ] Gameplay idêntico (contratos de técnica e config comparados antes/depois)
- [ ] Desempenho medido antes/depois (mediano e p95)

## 3. Gravação
- [ ] Cenário `showcase` (palco, alvos, fixture identificada, determinístico)
- [ ] Câmera lateral de observador
- [ ] Captura 1920×1080 (exportação de quadros ou janela) + áudio quando possível
- [ ] 100/100 clipes em primeira pessoa
- [ ] 100/100 clipes laterais
- [ ] Manifesto validado por ffprobe
- [ ] Vídeos compilados: 100 técnicas, Bronze, Prata, Ouro, menu, antes/depois (0/6)

## 4. Correções críticas e campanha
- [ ] Revisar relatórios de auditoria para bloqueadores abertos
- [ ] Troca de armadura sem perda de Vida/Cosmo e sem acúmulo de buffs
- [ ] Campanha em lote: prólogo → primeira armadura → Guerra Galáctica → Fortaleza Negra → Prata → Ilha da Rainha da
      Morte → Ruínas → 12 Casas → Relógio de Fogo → Sétimo Sentido → Saga → recompensa → morte/retomada → reconexão
- [ ] Servidor dedicado

## 5. Distribuição
- [ ] JAR candidato sem ferramentas de desenvolvimento (conteúdo verificado)
- [ ] Teste em perfil limpo (singleplayer) e servidor dedicado
- [ ] Changelog, requisitos, controles, instalação
- [ ] Materiais CurseForge/Modrinth PT/EN (sem publicar)
- [ ] Procedência dos recursos e pendências de direitos

## Registro
- 06/12/2026 — especificação registrada; checklist criado.
