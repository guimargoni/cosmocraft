# Como publicar o Cosmocraft (passo a passo)

O arquivo do mod fica em `build/libs/cosmocraft-<versão>.jar` (hoje `cosmocraft-1.0.0-beta.2.jar`; a versão fica em `gradle.properties`, `mod_version`). Para gerar de novo, rode `gradlew.bat build`.

## Antes de publicar
1. Teste o jar num Minecraft de verdade, fora do ambiente de desenvolvimento:
   1. Instale o NeoForge 21.1.x pelo instalador do site do NeoForge.
   2. Coloque na pasta `mods` o jar do Cosmocraft e o da GeckoLib 4.9.5 ou mais nova (versão NeoForge 1.21.1).
   3. Crie um mundo novo e jogue os primeiros 10 minutos.
2. Crie a página de apoio (Ko-fi ou Patreon) e o servidor no Discord.
3. Coloque os links em `PAGINA_PT.md` e `PAGE_EN.md`, onde está escrito "preencher".
4. Coloque os mesmos links no jogo, em `config/cosmocraft-client.toml` (`supportUrl` e `discordUrl`). Ou me passe os links e eu deixo como padrão.

## CurseForge (curseforge.com)
1. Entre com sua conta e vá em "Create a Project". Escolha **Minecraft → Mods**.
2. **Nome:** Cosmocraft. **Resumo:** copie a linha "Resumo curto" de `PAGINA_PT.md` (ou da versão em inglês).
3. **Descrição:** cole o texto da página. O CurseForge aceita Markdown. Comece pelo inglês e coloque o português embaixo, ou faça o contrário.
4. **Ícone:** `images/icon_512.png`.
5. **Categorias:** Adventure and RPG, Armor/Tools/Weapons, Magic, Mobs.
6. **Licença:** "All Rights Reserved" (é a do projeto hoje), ou outra que você preferir.
7. **Arquivo:** envie o jar e preencha os campos:
   - **Release type:** Beta.
   - **Game version:** 1.21.1.
   - **Mod loader:** NeoForge.
   - **Changelog:** cole o `CHANGELOG.md`.
8. **Dependências:** adicione **GeckoLib** como "Required Dependency".
9. **Imagens:** envie as da pasta `images` na galeria, começando por `banner.jpg`.
10. Ative o programa de recompensas do CurseForge na sua conta de autor.

## Modrinth (modrinth.com)
1. Clique em "Create a project" e escolha o tipo **Mod**. O resto é parecido com o CurseForge: mesmo texto, ícone e imagens.
2. Na versão, preencha:
   - **Loader:** NeoForge.
   - **Versão do jogo:** 1.21.1.
   - **Canal:** Beta.
   - **Dependência obrigatória:** GeckoLib.
3. **Ambiente:** "Client and server", obrigatório nos dois lados.
4. O Modrinth revisa o projeto antes de publicar, o que leva de um a alguns dias.

## Depois de publicar
- Poste o trailer (roteiro em `TRAILER.md`) e as imagens nas redes, com o link do mod.
- No Discord, crie canais para anúncios, bugs, sugestões e votação do próximo arco.
- Lembre que o mod é e continua grátis. O apoio é voluntário e não dá vantagem no jogo. Não prometa servidor oficial, prêmios nem datas (decisão de 02/12/2026, auditoria Q03).
