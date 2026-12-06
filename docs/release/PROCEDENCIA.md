# Procedência dos recursos — Cosmocraft 1.0.0-beta.2

Tudo o que vai no JAR foi produzido para este projeto. Nenhum modelo, textura, áudio, animação ou código foi
copiado de jogos, animes ou outros mods. O Saint Seiya Awakening e o anime serviram **só como referência visual**
(silhuetas, cores, composição dos golpes), sem extrair ou redesenhar arquivos deles.

| Recurso | Como foi feito | Onde |
| --- | --- | --- |
| Código Java | escrito para o projeto | `src/main/java` |
| Modelos 3D das armaduras, mobs, NPCs e chefes (GeckoLib) | gerados por código próprio (cubos montados) | `tools/GenCloths.java`, `tools/GenAssets.java`, `tools/GenHades.java` → `assets/cosmocraft/geo`, `animations` |
| Texturas das armaduras, mobs, blocos, itens, partículas | pintadas por código próprio (pixel a pixel) | `tools/GenAssets.java`, `tools/GenCloths.java`, `tools/GenGlow.java`, `tools/GenRelief.java` |
| Efeitos 3D das técnicas (palma, correntes, meias-luas, gelo, asas…) | malhas geradas em tempo de jogo | `client/fx3d/Meshes.java`, `ObjectScripts.java` |
| Retratos das 20 armaduras e dos NPCs (moradores, guia, mestre, anfitrião), 100 ícones das técnicas, ícone da estátua, pergaminho do mapa, fundo antigo do título | **gerados por IA** (OpenAI Images API), redimensionados; os pedidos citam o estilo do anime dos anos 80 | `tools/gen-images.mjs`, `tools/ResizeArt.java` → `textures/gui` |
| Menu do Hades (céu, disco, coroa e modelo) | código próprio | `tools/GenHades.java`, `textures/gui/hades_*` |
| Efeitos sonoros | sintetizados por código (osciladores, ruído, filtros), sem amostras | `tools/synth-sounds.mjs` |
| Músicas (Rodório, batalha, Santuário) | compostas e sintetizadas por código, melodias originais | `tools/synth-music.mjs` |
| Imagens de divulgação | capturas do próprio jogo (autoteste `promo`) | `docs/release/images` |

Dependências (não vão dentro do JAR): NeoForge (LGPL-2.1) e GeckoLib 4 (MIT), baixadas pelo jogador.

## Fora do JAR e do Git
Vídeos, quadros brutos, capturas de teste e temporários ficam em `artifacts/` e `run/` (ignorados pelo Git). As
ferramentas de desenvolvimento (autoteste, captura de quadros, câmera de vitrine e o Playtest Bridge) não entram no
JAR (verificado: 0 classes dessas ferramentas no `cosmocraft-1.0.0-beta.2.jar`).

## Pendências de direitos (decisão do autor)
1. **Propriedade intelectual de Saint Seiya** (nomes, personagens, armaduras, golpes): pertence a Masami Kurumada /
   Toei Animation / Shueisha. O mod é de fã, gratuito, sem vínculo oficial, e diz isso no menu, no `neoforge.mods.toml`
   e nas páginas. Não há licença dos detentores; eles podem pedir a retirada a qualquer momento.
2. **Arte gerada por IA:** os retratos e ícones listados acima foram gerados por IA a partir de descrições de
   personagens do anime, pedindo explicitamente o estilo visual da série. É o ponto de maior risco de direitos. Vale declarar isso na página e conferir as regras atuais do CurseForge e do Modrinth sobre arte de IA
   e os termos do serviço usado. Se quiser evitar o tema, eles podem ser trocados por arte própria depois.
3. **Apoio financeiro:** com propriedade intelectual de terceiros, doações ligadas ao mod são uma zona cinzenta.
   Nenhum link foi preenchido; nada é vendido e nenhum apoio dá vantagem no jogo.
4. **Licença do mod:** está como "All Rights Reserved". Confirme se é isso que você quer antes de publicar.

---

# Asset provenance (EN summary)
Everything in the JAR was made for this project: code, procedurally generated models, textures, sounds and music.
NPC portraits, technique icons and the map parchment were generated with an AI image API. Saint Seiya Awakening and
the anime were used only as visual reference; no files were copied. Saint Seiya is © Masami Kurumada / Toei Animation;
this is an unofficial, free fan mod. Open rights questions: third-party IP, AI-generated art disclosure, donations,
and the mod license (currently "All Rights Reserved").
