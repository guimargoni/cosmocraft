# COSMOCRAFT — Auditoria inicial do Lançamento 1

Data: 02/12/2026, America/Sao_Paulo. Base: commit `3af3463`, versão `1.0.0-beta.2`. Auditor: Codex, avaliação independente. Escopo: prólogo até Saga; sem implementação de melhorias de produção nesta etapa.

## Parecer

Existe uma base substancial: 20 armaduras, 100 técnicas registradas, campanha até Saga, três dungeons, mecânicas próprias nas Casas, progressão, comércio, sistemas sociais e apresentação própria. Não é correto tratar esses sistemas como ausentes.

**Ainda não há evidência suficiente para aprovar o lançamento pela qualidade da experiência.** A maior lacuna é a distância entre verificar sistemas isolados e avaliar uma jornada real, sem invulnerabilidade, teleporte ou dano administrativo. O backlog deve começar pela recompensa utilizável, pelo início e pela medição do combate existente; não por novas sagas ou sistemas grandes.

Build e 42 GameTests passaram nesta auditoria. Isso não equivale a 100 técnicas aprovadas visualmente, campanha equilibrada ou cooperação validada. Não atribuo notas de diversão, fidelidade, áudio ou retenção sem observação suficiente.

## 1. Fontes, execução e limites

### Documentação e instruções

Leitura de `CLAUDE.md`, `docs/DESIGN.md`, `docs/ROADMAP.md`, `docs/VISUAL_PLAN.md`, `CHANGELOG.md`, `MDK_README.md`, documentos em `docs/release/` (PT, EN, publicação e trailer), configuração Gradle, workflow e lançador local. Documentos extensos foram consultados em trechos, incluindo o histórico de decisões; uma pendência histórica não foi automaticamente considerada pendência atual. Scripts e rascunhos de `tools/out/` são auxiliares históricos, não especificação vigente. Não havia AGENTS.md na raiz na inspeção inicial; o arquivo criado referencia e preserva CLAUDE.md.

Código examinado: inicialização/registros, configurações, rede, dados/progressão, armaduras/roleta, registro e implementações das 100 técnicas, combate compartilhado, missões, carregamento de áreas, encontros, hub, dungeons/Casas, chefes, infraestrutura de teste e camadas de apresentação. A matriz ao final é um levantamento individual inicial, não certificação completa de todos os caminhos do código.

Recursos inspecionados: organização de modelos, geometrias, animações, idiomas, partículas, texturas e sons; captura histórica `docs/prototype/metal_bronze.png`; capturas atuais geradas pelo cliente descartável. Não realizei avaliação auditiva: existência de arquivos e chamadas de som não comprova timbre, mixagem ou sincronismo percebido.

### Categorias de evidência

| Categoria | Significado neste relatório |
| --- | --- |
| Observado dentro do jogo | Cliente atual executado e imagem inspecionada; indicar quando a cena foi roteirizada |
| Confirmado pelo código | Comportamento ou limitação explícita da implementação consultada |
| Confirmado por teste automatizado | Somente a asserção efetivamente executada e aprovada |
| Simulado | Cálculo/modelo simplificado, sem equivalência automática com uma partida |
| Hipótese que precisa de validação | Risco ou interpretação ainda não demonstrada na experiência |

Captura histórica e declaração do roadmap são identificadas como tal; não se convertem em observação atual. Uma proposta de teste também não conta como teste realizado.

### Execução desta auditoria

- JDK local: Temurin 21.0.13; Minecraft 1.21.1, NeoForge 21.1.268, GeckoLib 4.9.5, Gradle 9.2.1.
- Comando executado: `gradlew.bat build runGameTestServer --offline`. Resultado: BUILD SUCCESSFUL; 42/42 testes obrigatórios aprovados. Log local: `tools/out/auditoria-gradle.log`.
- O primeiro comando restrito falhou ao abrir o lock do cache Gradle do usuário. A repetição com acesso autorizado ao cache funcionou; não foi necessário baixar dependências.
- Cliente: `runClientAutotest --offline --no-configuration-cache -I tools/out/auditoria-isolada.init.gradle`, com `AUTOTEST_ONLY=newworld`, `AUTOTEST_SEED=12345`, `AUTOTEST_SIZE=1280x720`.
- O init script muda apenas o diretório dessa execução para `run/auditoria-20261202`. Os saves existentes de `run/saves` não foram usados pelo cenário. Mundo criado: `run/auditoria-20261202/saves/SeedTest`.
- Computer Use disponível via skill `computer-use:computer-use` e `@oai/sky`: janela do Minecraft identificada, ativada e inspecionada. A tela inicial de acessibilidade do Minecraft exigiu clicar em Continue para o autoteste prosseguir. Nenhuma configuração do usuário foi alterada; o perfil de jogo é descartável.
- A observação atual cobre o início e as cenas indicadas no registro de execução, não uma campanha humana completa. Não houve validação com dois clientes, servidor dedicado normal, pacote instalado via launcher, nem sessão de 30 minutos sem atalhos.

Os horários dos logs estão em UTC nesta máquina. Por exemplo, 20:09 UTC corresponde a 17:09 em São Paulo; não confundir o tempo de log com duração da experiência.

## 2. Arquitetura e conteúdo implementado

271 arquivos Java em `src/main/java`. Núcleo em `com.cosmocraft`, mod id `cosmocraft`; Java 21 e ModDevGradle. Não há `src/test`; os testes atuais ficam no source set principal, ativados pela infraestrutura de desenvolvimento.

| Sistema | Arquivos/pacotes | O que existe / fronteira da verificação |
| --- | --- | --- |
| Inicialização | `Cosmocraft`, `core/ModRegistries`, `ModSounds`, `CosmoConfig`, `CommonEvents` | Registros, eventos, configs SERVER/CLIENT e agendador; servidor calcula regras |
| Jogador | `player/PlayerData`, `PlayerProgress`, `CosmoAttribute` | Attachment persistente, XP, nível, 8 atributos, coleção, maestria, progresso e sincronização |
| Comunicação | `network/ModNetwork`, `Payloads`, `VfxSender` | Pedidos do cliente e respostas de dados/VFX centralizados; handlers delegam às regras do servidor |
| Armaduras | `armor/CosmoArmors`, `ArmorManager`, `Roulette` | 5 Bronze + 3 Prata + 12 Ouro, vestir R, raridades, reroll com escolha, pity e manutenção de nível |
| Técnicas | `technique/TechniqueRegistry`, `TechniqueManager`, `TechniqueStats`, `impl/`, `kind/` | 100 técnicas, classes individuais, custo, recarga, preparo, buffs, passiva, projéteis, áreas e deslocamentos |
| Combate | `technique/Combat`, `entity/MobCombat`, `cosmo/MovementHandler` | Consultas de alvo, dano, hitstop no alvo, deslocamento, guarda/esquiva/contra-ataque; não demonstra profundidade por si só |
| Cosmo e sentidos | `CosmoTicker`, `CosmoModes`, `SeventhSense` | Aura, Explosão, Fôlego e Sétimo Sentido; maestria por uso já implementada |
| Missões | `quest/Quests`, `QuestManager`, `QuestState` | Cadeia do prólogo aos três atos, objetivos de fala/viagem/combate/nível/dungeon; três secundárias em Rodório |
| Mundo | `world/PrologueSetup`, `HomeFinder`, builders, `Rodorio`, `SanctuaryHub` | Locais construídos, população/rotinas, serviços, terreno por seed, marcadores e viagem |
| Encontros e boss mundial | `Encounters`, `MobLevels`, `MobSpawns`, `WorldBoss`, `KrakenBoss` | Spawns diurnos/noturnos por região, zonas seguras e Isaak de Kraken já implementado |
| Campanha | `world/act1`, `world/act2` | Torneio, roubo, fortaleza, posto, duelo e ligação às dungeons |
| Dungeons | `world/dungeon/*Manager`, `*Builder`, `DungeonDifficulty` | Ilha, Ruínas e 12 Casas em dimensão própria, até 4 participantes, Normal/Difícil/Pesadelo, notas e loot |
| Clímax | `HousesManager`, `HousesBuilder`, `GoldSaints`, `GoldSaintBoss` | 13 etapas (12 Casas + Salão), 12 chamas, checkpoints, retomada, quebra de mecânicas e fim do Ato 3 |
| Economia | `economy/` | Dracmas, loja, receitas sem bancada, equipamentos, forja, mercado persistente/correio e transferências |
| Social | `social/Orders`, `OrderData`, `Pvp` | Ordens, convites, cargos, tags, PvP opt-in e duelos; não exige servidor oficial |
| Apresentação | `client/screen`, `Hud`, `QuestHud`, `anim`, `render`, `vfx`, `fx3d`, mixin humanoide | Menu, mapa, roleta, montagem, poses, metal/brilho, aura, objetos 3D, câmera e música |
| Recursos/ferramentas | `assets/cosmocraft`, `tools/Gen*.java`, `synth-*.mjs`, `Montage.java` | Modelos e arte gerados, sons/músicas sintetizados, montagens; não executar geradores ou patches na auditoria |

Pontos positivos sustentados pelo código: inimigos das Casas têm regras distintas; a retomada existe; a falha do relógio não encerra a campanha; solo está contemplado; coleta e maestria já têm dados persistentes. Esses são fundamentos promissores, sem nota estética implícita.

## 3. Testes existentes e o que realmente comprovam

| Ferramenta | Uso e cobertura | Limitação |
| --- | --- | --- |
| `build` | Compilação, recursos e jar | A task `test` não substitui GameTests; não há suíte JUnit no repositório |
| `runGameTestServer` / `core/SelfTests` | 42 testes: 20 armaduras, contato do Meteoro, roleta/reroll, Fênix, prólogo, mobs, economia/itens, níveis/poções/desbloqueios, Ilha, balanceamentos, mercado e PvP | Servidor de GameTest não é instalação dedicada com dois clientes; o teste da Ilha usa overworld se a dimensão estiver ausente |
| `armorTest` | Equipa, dispara cinco slots, registra dano, detecta erros do agendador | Não exige dano positivo por técnica nem verifica utilidade de buffs/passivas. Ausência de exceção pode aprovar golpe sem efeito esperado |
| Testes de balanceamento | Pégaso em nível recomendado com distribuição fixa; boss sem IA e posição reimposta; calcula/extrapola tempo para matar | Não mede esquiva, deslocamento, alvo móvel, fases, interrupção, cooperação ou todas as armaduras; tempos são estimativas |
| `ClientAutoTest` | Cenas `newworld`, `start`, `act1`, `act2`, `dungeon`, `ruins`, `houses`, `houses2..5`, `resume`, `moves`, `shine`, `assembly`, `faces`, `respawn`, `lag`, `market`, `hub`, `kraken`, `title`, `promo` etc. | Cenários usam teleporte, invulnerabilidade, reset, dano enorme, alteração de vida e chamadas diretas. Alguns só fotografam; exceções são registradas e o roteiro continua |
| `moves` | Slots selecionáveis; alvo parado, fotos de preparo/execução em 1ª e 3ª pessoa | Esconde HUD; não mede leitura de recarga/recursos. Fênix T5 neste cenário reproduz VFX, sem provocar morte real |
| `tools/balance-techniques.mjs` | Recalibra dano básico/supremas a partir de `tools/out/st_now.txt` | É ferramenta de escrita em produção/config local, não teste; dado histórico e alvo parado não comprovam equilíbrio atual. Não executada |
| Admin e depuração | `/cosmocraft level`, `xp`, `points`, `reset`, `armor`, `refill`, `unlockall`, `dungeon`, `worldboss`, `hub`, `master`, `info` | Úteis para reprodução isolada; não usar para medir progressão natural |
| Capturas/logs | `run/screenshots`, `run/logs`, protótipos, logs de `tools/out` | Captura não demonstra fluidez ou áudio; log antigo não é resultado desta revisão |
| CI | `.github/workflows/build.yml`: somente `./gradlew build` | Não executa explicitamente `runGameTestServer` nem valida experiência visual |

Resultado atual dos testes de balanceamento: Ilha 77 s, Ruínas 88 s, Mu 101 s, Kraken 179 s. **São estimativas do cenário automatizado**, não lutas reais cronometradas. Roleta: 20.000 sorteios com seed fixa, Ouro 5,1%. O teste ainda comenta uma época sem Prata e aceita 5–8,5%: a faixa precisa refletir a configuração atual, não validar um peso antigo.

### Observações atuais no cliente

- **Observado dentro do jogo, cena roteirizada:** Rodório tem praça, fachadas, vegetação, NPC guia e marcador com distância. A captura `autotest_newworld_born.png` mostra o objetivo a 10 m; permite identificar o próximo destino sem abrir menu.
- **Observado dentro do jogo:** toast vanilla de movimentação cobre a parte superior do rastreador de missão em 1280×720 e escala automática do perfil novo. Evidência preservada no conjunto de capturas da auditoria. Não é apenas uma previsão de layout.
- **Confirmado pelo teste automatizado, por log:** primeiro spawn sem colisão com blocos; viagem ao Santuário; renascimento e recuperação de queda abaixo do mundo; dois bandidos mortos antes da chegada contaram para o treino; três bandidos repostos após afastamento. O roteiro registra esses estados; não faz asserções duras para todos eles.
- **Limite:** as cenas de viagem forçadas mostram a apresentação, mas não demonstram que todas as viagens reais estão livres de travamento. Também não significam que o tutorial foi compreendido por um iniciante.

## 4. Jornada, campanha e diferentes jogadores

### Primeiros 30 minutos: medir antes de prometer

| Marco | Implementação confirmada | Tempo natural nesta auditoria | Meta proposta para testar, não resultado |
| --- | --- | --- | --- |
| Primeira armadura | Guia → estátua → viagem → Mestre → roleta | Não medido sem atalhos | Até 5 min após ganhar controle, mediana; investigar qualquer sessão acima de 8 min |
| Entender HUD e objetivo | Barras, slots, dicas, marcador, menus | Compreensão não medida; sobreposição observada | Jogador explica vida/Cosmo e próximo destino sem ajuda |
| Primeiro golpe | T1 por nível e missão de técnica | Não medido | Até 1 min após receber armadura; acerto reconhecido pelo jogador |
| Experimentar Cosmo | Recurso de técnicas; Aura por nível, Explosão posteriormente | Não medido | Gasto/regeneração compreendidos no primeiro combate; Aura apresentada quando liberar |
| Primeiro nível | Recompensas diretas + poções; objetivo de nível no treino | Não medido | Até 10 min; poção deve ser descoberta sem orientação externa |
| Desafio interessante | Treino, três duelos do torneio e roubo | Não medido | Decisão de combate significativa antes de 15 min, além de repetir T1 |
| Grande objetivo | Campanha aponta às 12 Casas | Não medido | Antes de 30 min o jogador descreve por que deseja subir as Casas |

As metas são critérios candidatos de pesquisa; ajustar após observar cinco iniciantes. Não converter um roteiro acelerado em duração de campanha. A Pena Celeste é concedida ao retornar do Ato 1 (`ACT1_RETURN`), embora partes da documentação a descrevam no meio do ato/~20 min. Cronometrar essa promessa.

### Perspectivas e riscos a validar

| Jogador | O que procurar na sessão | Hipótese e ação de avaliação |
| --- | --- | --- |
| Nunca viu o anime | Entende Cosmo, armadura, Atena e motivo do conflito? | Nomes canônicos podem exigir contexto curto; pedir que explique o objetivo com suas palavras |
| Fã exigente | Reconhece técnicas, personagens, cerimônia da armadura e clímax? | A fidelidade deve ser reconhecida em vídeo curto, sem depender do nome escrito |
| Experiente em mods | Descobre controles e entende config/multiplayer? | Muitas teclas e menus podem conflitar com outros mods; testar perfil limpo e uma combinação representativa |
| Casual | Aprende poções, atributos, defesa e retoma após morrer? | Portões de nível e pistas em chat podem interromper a fantasia; observar sem dar instrução |
| Solo | Vence puzzles/chefes Normal com Bronze sem farm repetitivo obrigatório? | Código prevê solo; jornada de ponta a ponta ainda não comprovada |
| Amigos | Todos entendem chave, entrada, checkpoint, recompensa e progresso? | Escala de vida não garante justiça; testar grupo misto, atrasado, morto e desconectado |
| Criador | Consegue produzir momento legível de 3–15 s com HUD e sem shaders? | Ouro, Sétimo Sentido e Saga têm ganchos; medir reconhecimento e enquadramento, não presumir viralização |

### As 12 Casas: identidade existe, qualidade de cada encontro ainda precisa de sessão real

Evidência abaixo: **confirmado pelo código** em `entity/GoldSaints.java`, `world/dungeon/HousesManager.java` e builders; salvo indicação posterior, não observado em combate natural nesta auditoria.

| Etapa | Identidade implementada | Risco específico a validar no jogo |
| --- | --- | --- |
| Áries | Parede refletora, teleporte, estrelas; restaura vida/Cosmo e desperta Sétimo Sentido | Reflexão de frente é percebida antes de punir? Despertar tem pausa emocional suficiente? |
| Touro | Guarda frontal, abertura após Grande Chifre, quebra do chifre | A janela é clara para quem joga corpo a corpo e para quem usa projétil? |
| Gêmeos | Labirinto e duas ilusões com ressurreição temporizada | Solo consegue coordenar as duas vidas sem informação externa? Mensagem aparece a tempo? |
| Câncer | Yomotsu e retorno por plataformas; almas curam o chefe | Separação do grupo, retorno e custo de falha são legíveis? |
| Leão | Plasma em leque; cristais removem controle mental e imunidade | Fica óbvio trocar alvo do chefe para os cristais em meio aos efeitos? |
| Virgem | Supressão de sentidos, Kahn e Tesouro do Céu | Remover som/HUD preserva pistas alternativas e acessibilidade? |
| Libra | Aura derrete esquife; guardas; armas temporárias | Há decisão suficiente além de manter Aura perto? Testar solo com baixo Cosmo |
| Escorpião | Marcas, Antares e limpeza com Explosão de Cosmo | Jogador sabe segurar G para limpar? Distingue marcas, prazo e risco? |
| Sagitário | Flechas anunciadas, buracos e mensagem de Aiolos | Serve de respiro sem parecer corredor punitivo ou Casa sem recompensa? |
| Capricórnio | Linhas e X de Excalibur, golpe ascendente | Dano corresponde ao desenho e permite fuga por habilidade? |
| Aquário | Congelamento ao ficar parado, gelo e Execução | Jogador identifica a relação imobilidade/congelamento sem depender de chat? |
| Peixes | Roseiras protetoras/curativas, veneno e Rosa Sangrenta | Alvos destruíveis são distinguíveis do cenário e dos VFX? |
| Saga | Revelação a 60%, portal, Explosão; imunidade a 20%, escudo de Atena e purificação | Clímax é aprendido jogando? Quebra de fase, estátua e conclusão não podem parecer travamento |

Relógio: 300 s por chama na configuração padrão; 12 chamas e 13 etapas. `finish` calcula nota pelo número de etapas restantes, incluindo o Salão; isso não usa exatamente a mesma duração das 12 chamas. **Hipótese:** bônus/nota e ficção do relógio podem transmitir regras diferentes. Testar limites de tempo e explicar a regra; não alterar números sem avaliação. Retomada e dificuldade já existem; não propor reconstruí-las.

### Pós-Saga e retenção

Existem desbloqueio de dificuldade, notas S–D, subida completa com bônus de armadura, coleção, maestria por técnica, loot de equipamentos, Kraken e atividades sociais opcionais. Não existe evidência de que isso sustente retenção por dias; também não é um endgame vazio por definição.

Proposta mínima: tornar explícitos três objetivos opcionais usando o que existe — vencer Difícil/Pesadelo, completar parte da coleção e superar a própria subida completa. Resolver primeiro a utilização da coleção (Q01). Adiar torre, companheiros, novos eventos, torneio ampliado e evolução de armaduras. A mensagem de Poseidon já está no fim; uma cena breve só deve vir depois de aprovação e teste da conclusão atual.

## 5. Backlog de problemas e melhorias

Estimativas em dias de trabalho de um desenvolvedor familiarizado com o projeto, incluindo validação básica; são faixas preliminares, não compromissos. P0 = bloqueio comprovado de lançamento; P1 = alto impacto antes do lançamento; P2 = polimento após os principais riscos. Não há P0 de crash/perda de save reproduzido nesta sessão. Uma lacuna de evidência pode impedir aprovação de qualidade sem significar bug confirmado.

Ordem sugerida: reproduzir Q01 e corrigir os defeitos visuais Q13/Q14; fechar Q02/Q03/Q04; depois Q05/Q06/Q09/Q10. Q07/Q08/Q11/Q12 seguem os resultados. Esta lista não autoriza implementação.

| Prioridade | Itens | Motivo / dependência |
| --- | --- | --- |
| P1, defeito observado ou lacuna funcional concreta | Q01, Q03, Q04, Q13, Q14 | Recompensa utilizável, promessa correta e primeira impressão; Q01 requer confirmação do fluxo na UI |
| P1, evidência necessária para liberar | Q02, Q05, Q06, Q09, Q10 | Confiança dos testes, jornada natural, combate, clímax e cooperação |
| P1 de diagnóstico, implementação condicionada | Q07, Q08 | Medir saturação/desempenho e reproduzir interação com obstáculos |
| P2 | Q11, Q12 | Orientação pós-campanha e polimento audiovisual; elevar defeito crítico reproduzido |

### Q01 — Armadura conquistada pode ficar restrita ao álbum

> **Execução (Claude, 02/12/2026):** reproduzido pelo código e corrigido — Álbum veste qualquer armadura da coleção no Santuário, validação no servidor, GameTest `collectionWear` e cenário de cliente `collection` aprovados. Pendente: drop real, sessão humana e dois clientes. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q01--coleção-utilizável).

- **Descrição/evidência:** confirmado pelo código: `HousesManager.giveCloth` adiciona à coleção e anuncia a conquista. O álbum exibe propriedade/tooltip; `HubAction` atende somente reroll. Busca dos pontos de troca encontrou roleta, escolha, admin e urna (troca de outra armadura restrita ao criativo). Não encontrei fluxo normal para vestir uma conquista do álbum.
- **Impacto:** a promessa de conquistar Ouro pode terminar numa imagem sem uso; enfraquece o maior prêmio e a rejogabilidade.
- **Causa provável:** coleção visual e troca de armaduras foram desenvolvidas em etapas separadas.
- **Arquivos/sistemas:** `HousesManager.giveCloth`, `KnightMenuScreen.renderAlbum`, `SanctuaryHub.action`, `ModNetwork`, `ArmorManager`, `UrnItem`; DESIGN, seção Reroll.
- **Proposta:** fechar o fluxo de troca das armaduras conquistadas no Santuário, com autorização no servidor e conservação de nível/maestria. Definir se vale só para conquistas das Casas ou todas as já obtidas; a segunda opção amplia a regra e precisa de aprovação.
- **Esforço/prioridade:** 1–3 dias; P1, primeira reprodução funcional.
- **Aceitação:** em Aventura, sem OP, obter Ouro das Casas, vestir no Santuário, retornar à anterior e reconectar mantendo propriedade e progressão; tentativa de vestir armadura não obtida é rejeitada.
- **Validação in-game:** conquista real ou fixture explicitamente identificada para acelerar o drop, depois somente interface normal; repetir com cliente não administrador e dois jogadores. Confirmar primeiro a ausência do fluxo na UI para fechar a reprodução.

### Q02 — A automação pode aprovar uma técnica sem provar sua função

> **Execução (Claude, 02/12/2026):** confirmado e corrigido — contrato por função para as 100 técnicas (dano, controle, virar o alvo, movimento, redução de dano, bloqueio de projétil, fortalecimento, espinhos, mobilidade, marcas, passiva) no GameTest das armaduras; desligar 9 técnicas de propósito reprovou exatamente essas 9. Chances da roleta conferidas contra a configuração. Cenários de cliente gravam veredito (PASS/FAIL/INCOMPLETE/NO_CHECKS) e o Gradle reprova falhas; GameTests na CI. Revelou e corrigiu o Teletransporte de Áries no teste. Pendente: contratos não medem alcance, área nem visual. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q02--confiabilidade-dos-testes).

- **Descrição/evidência:** confirmado pelo código e teste executado: `SelfTests.armorTest` termina com sucesso se não houve erro de tarefa; dano por slot só é registrado. Buff/passiva não têm contrato individual ali. `ClientAutoTest.tick` captura exceção e continua.
- **Impacto:** falsa confiança em 100 técnicas e regressões silenciosas de controle, defesa ou acerto.
- **Causa provável:** a suíte começou como smoke test e passou a ser interpretada como aceite de experiência.
- **Arquivos/sistemas:** `SelfTests.armorTest`, `ClientAutoTest.tick`, `TechniqueManager`, `.github/workflows/build.yml`.
- **Proposta:** manter smoke test; adicionar contratos por função (dano/acerto, bloqueio, teleporte seguro, controle, buff e revive), resultado agregado que falha em erro de roteiro e GameTests explícitos no CI. Não exigir dano de buff ou passiva como critério genérico.
- **Esforço/prioridade:** 2–4 dias para primeira cobertura dos contratos críticos; P1.
- **Aceitação:** neutralizar propositalmente o efeito de uma técnica em branch de teste faz a verificação correspondente falhar; CI executa GameTests. Medições não são rotuladas como asserções.
- **Validação in-game:** escolher um ataque, uma defesa, um controle e a passiva; comparar estado/efeito esperado com vídeo e HUD. Cobrir depois os 100 itens da matriz.

### Q03 — Promessa pública diverge da visão atual

> **Execução (Claude, 02/12/2026):** corrigido — o menu descreve a campanha (até as 12 Casas, sozinho ou com amigos) em PT/EN, opção renomeada `showTitleNotice`; páginas PT/EN sem servidor oficial, metas de doação ou datas; guia de publicação com o jar beta.2; notas datadas no DESIGN e no ROADMAP preservando o histórico. Apoio/Discord seguem configuráveis, sem monetização nova. Validado no menu com configuração limpa e antiga. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q03--alinhamento-da-visão).

- **Descrição/evidência:** confirmado pelo código: `CosmoTitleScreen.render`, `ClientConfig.showServerNotice=true` e idioma PT/EN exibem servidor oficial condicionado a doações. Páginas públicas repetem a promessa. DESIGN ainda contém MVP de três Casas e futuras armaduras que já existem; guia cita beta.1.
- **Impacto:** expectativas erradas, escopo disperso e decisões de implementação contraditórias.
- **Causa provável:** documentação acumulativa sem reconciliação por decisão vigente.
- **Arquivos/sistemas:** `CLAUDE.md`, DESIGN, ROADMAP, `docs/release/*`, `CosmoTitleScreen`, ClientConfig e idiomas.
- **Proposta:** após aprovação, atualizar mensagem do menu e divulgação para a campanha completa atual e apoio voluntário, sem previsão de servidor. Manter decisões antigas como histórico datado. Opções detalhadas na seção de conflitos.
- **Esforço/prioridade:** 0,5–1 dia; P1, alto retorno por esforço.
- **Aceitação:** PT/EN e menu descrevem o mesmo escopo, versão e disponibilidade; nenhum anúncio promete servidor ou datas indefinidas.
- **Validação in-game:** abrir menu com configuração limpa e antiga, nas duas línguas; conferir links e créditos sem publicar nada.

### Q04 — Rastreador inicial é encoberto pelo tutorial vanilla

> **Execução (Claude, 02/12/2026):** reproduzido (5 de 6 verificações falham no código antigo) e corrigido — o rastreador desce para baixo dos avisos do Minecraft e das barras de chefe e volta ao topo quando somem; textos longos quebram linha. Validado em 1280×720 EN e 1920×1080 PT, escalas auto/2/3/4. Pendente: perfil realmente novo e sessão humana. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q04--interface-inicial-tutorial--rastreador-de-missão).

- **Descrição/evidência:** observado dentro do jogo em 1280×720, perfil novo, inglês e escala automática: toast “Move with W, A, S and D” sobrepõe o topo da missão. Captura `autotest_newworld_born.png`.
- **Impacto:** o primeiro objetivo perde contexto justo na sessão de maior risco de abandono.
- **Causa provável:** HUD próprio e toasts vanilla usam a mesma faixa superior direita.
- **Arquivos/sistemas:** `client/QuestHud`, `Hud`, integração de GUI/toasts; opções de escala.
- **Proposta:** reservar espaço ou reposicionar dinamicamente o rastreador sem suprimir informação útil do Minecraft. Priorizar hierarquia visual de objetivo/ação.
- **Esforço/prioridade:** 0,5–1,5 dia; P1.
- **Aceitação:** missão e toast legíveis simultaneamente em 1280×720 e 1920×1080, PT/EN, escalas suportadas; sem sobrepor boss bar ou menus.
- **Validação in-game:** perfil novo de verdade com tutorial vanilla ativo; foto e vídeo do primeiro spawn, recebimento de missão e nível.

### Q05 — Ritmo natural e grind ainda não estão demonstrados

- **Descrição/evidência:** confirmado pelo código: XP de mortes é poção por padrão; há gates de nível, técnicas em 1/5/10/15/25 e curva `40 × nível^1,5`. Roteiros alteram nível, posição e missões; portanto não provam as metas de tempo do DESIGN. O ROADMAP registra uma simulação histórica `pace` com cerca de 1.800 XP faltando/~8 min de encontros antes da fortaleza; esse resultado antigo é um sinal de risco, não medição atual. Há tensão explícita com a promessa “sem grind obrigatório”.
- **Impacto:** possível repetição precoce, poções acumuladas sem consumo, dificuldade por build e objetivos pouco claros.
- **Causa provável:** validação por marcos acelerados e balanceamento de dano isolado.
- **Arquivos/sistemas:** `Quests`, `QuestManager`, `PlayerProgress`, `XpPotionItem`, `CosmoConfig`, Act1/Act2, `ShopCatalog`.
- **Proposta:** cinco sessões de 30 min sem intervenção; depois campanha solo completa. Registrar XP obtido/usado, pontos gastos, deslocamento, mortes, espera e repetições. Ajustar recompensas/pistas existentes antes de criar atividades.
- **Esforço/prioridade:** 1–2 dias para primeira rodada, mais duração da campanha; P1. Alteração de números só após resultado.
- **Aceitação:** marcos da seção 4 medidos; caminho Normal demonstrado com Bronze sem farm repetitivo obrigatório; jogadores entendem poções e o próximo objetivo.
- **Validação in-game:** perfis limpos com pelo menos Bronze de ataque, controle e defesa; uma sessão com Ouro inicial e uma com Prata, mantendo o sorteio normal nas sessões de descoberta.

### Q06 — Equilíbrio e identidade não cabem numa régua de dano

- **Descrição/evidência:** confirmado pelo código: quatro testes de boss usam Pégaso e boss sem IA; `balance-techniques.mjs` calibra por DPS básico/dano de suprema e pula exceções. Há técnicas de controle, buff, passiva e deslocamento cuja utilidade não cabe nessa comparação.
- **Impacto:** Bronze pode ser viável só no alvo parado, Ouro pode trivializar cedo; suporte pode parecer fraco e variantes podem ter a mesma decisão de uso.
- **Causa provável:** métrica útil de dano foi usada como aproximação de experiência completa.
- **Arquivos/sistemas:** SelfTests, TechniqueStats, implementações, `Combat`, `MobCombat`, `MovementHandler`, GoldSaints.
- **Proposta:** validar papéis usando três situações: alvo móvel, grupo com obstáculos e boss com mecânica. Medir dano por Cosmo, tempo útil, defesa/controle, exposição e combos; não equalizar todas as técnicas.
- **Comparação concreta de identidade:** Dragão T2, Áries T2, Libra T2 e Lagarto T2 usam `Buff.REFLECT_SHIELD`; há diferenças de visual/custo/preparo/duração, mas é preciso demonstrar uma decisão distinta no contexto de cada kit. Reutilização técnica é legítima; não comprova nem invalida identidade sozinha.
- **Esforço/prioridade:** 3–6 dias para primeira matriz de sessões; P1.
- **Aceitação:** cada armadura tem pelo menos uma decisão tática distintiva demonstrada; nenhuma é incapaz de concluir Normal por desenho. Diferenças numéricas justificadas por função, sem buff de tier automático para mascarar falha de acerto.
- **Validação in-game:** a matriz das 100 técnicas, com HUD, 1ª/3ª pessoa, alvos móveis, distância mínima/máxima, grupo e obstáculos. Para defesa testar dano evitado; para Fênix provocar morte real.

### Q07 — Legibilidade e desempenho de VFX em combate de grupo não medidos

- **Descrição/evidência:** confirmado pelo código: `FxObjects` limita a 600 objetos (200 em LOW), sem orçamento por custo da malha ou prioridade de perigo. Redução de efeitos de outros jogadores atua na contagem de partículas; não encontrei filtragem equivalente por dono em `FxObjects.add`. A foto histórica de metal mostra diferenciação de silhuetas, mas não prova leitura em movimento.
- **Impacto:** hipótese de saturação visual, perda de avisos inimigos e queda de FPS quando vários golpes se acumulam.
- **Causa provável:** polimento por técnica isolada e orçamento global simples.
- **Arquivos/sistemas:** `FxObjects`, `ObjectScripts`, `Meshes`, `P`, ClientConfig, `CosmoShineLayer`, `CosmoGlow`.
- **Proposta:** medir antes de mudar. Se necessário, priorizar avisos inimigos e impactos importantes, reduzir VFX secundário por distância/dono/custo; preservar assinatura de cada técnica e opções existentes.
- **Esforço/prioridade:** 1 dia de diagnóstico; 2–4 dias de ajuste se confirmado; P1 de validação, P2 de implementação enquanto não houver falha medida.
- **Aceitação:** em quatro jogadores, perigo e alvo continuam reconhecíveis; perfis LOW/HIGH e redução de terceiros produzem diferença mensurável sem esconder mecânicas; registrar hardware, FPS/frame times e MSPT.
- **Validação in-game:** spam controlado de supremas em Mu, Shaka e Saga, com avisos ativos; comparar vídeo e métricas sem shaders externos.

### Q08 — Colisão/controle precisam de contrato explícito contra obstáculos e chefes

- **Descrição/evidência:** confirmado pelo código: `Combat.alongLine/inCone/inRadius` não verificam bloqueio por terreno por si; algumas técnicas limitam com `clearDistance`, outras não (ex.: Excalibur). `Combat.lock` repete teleporte e parada da navegação. Isso não prova bug: Excalibur pode ter penetração intencional.
- **Impacto:** hipótese de dano sem leitura correspondente, controle excessivo de boss ou travessia de fase/parede, com inconsistência entre armaduras.
- **Causa provável:** consultas compartilhadas dependem da técnica escolher sua política de obstáculos e controle.
- **Arquivos/sistemas:** Combat, DashTechnique, impl de feixes/áreas/agarrões, GoldSaintBoss e controle de portões.
- **Proposta:** definir por técnica se atravessa terreno, alvos e barreiras; reproduzir antes de corrigir. Diferenciar imunidade/resistência de boss de controle normal sem eliminar a utilidade das armaduras.
- **Esforço/prioridade:** 1–2 dias de reprodução; P1 se permitir pular mecânica/etapa, caso contrário P2.
- **Aceitação:** dano/alcance correspondem ao efeito e à regra declarada; nenhum dash/agarrão ultrapassa portão obrigatório; boss não fica permanentemente sem ação por loop não intencional.
- **Validação in-game:** paredes finas/grossas, portas fechadas, desnível, alvo colado, alvo atrás, imobilização em fase e dois jogadores alternando controles.

### Q09 — Casas e Saga precisam de aceite por aprendizado e ritmo

- **Descrição/evidência:** confirmado pelo código: existem mecânicas exclusivas, checkpoints e mensagem final. Os roteiros históricos usam chamadas que removem inimigos/vida; não há nesta auditoria prova de vitória solo natural em cada Casa, nem comparação coop.
- **Impacto:** imunidades podem parecer bugs, pistas em chat podem sumir em VFX e a subida pode cansar antes do clímax.
- **Causa provável:** validar transição de estado é mais fácil que validar como alguém aprende a luta.
- **Arquivos/sistemas:** GoldSaints, HousesManager/Builder, `ClientSenses`, `FireClockHud`, `SkyFireClock`, idiomas.
- **Proposta:** sessões por encontro com jogador sem explicação; polir avisos, pistas ambientais e recuperação antes de aumentar dificuldade. Avaliar celebração de Saga e apresentação do escudo usando o material existente.
- **Esforço/prioridade:** 2–4 dias de avaliação e priorização, correções conforme achados; P1.
- **Aceitação:** cada jogador consegue explicar causa de sua morte e ação de resposta; todos os puzzles funcionam solo em Aventura; conclusão do Salão compreendida; relógio/nota/checkpoint comunicam a mesma regra.
- **Validação in-game:** tabela das 13 etapas, Bronze solo e grupo de 2/4; morte, saída, retomada, perda das chamas e estágios finais de Saga.

### Q10 — Falta comprovar cooperação e recuperação no pacote distribuível

- **Descrição/evidência:** confirmado por inspeção da infraestrutura: não há ensaio de dois clientes nesta execução; registros de runs usam estruturas em memória e progresso permanente separado. GameTest usa FakePlayers e pode substituir dimensão ausente.
- **Impacto:** hipóteses de perda de participação/recompensa, retomada confusa ou problema de instalação fora de desenvolvimento.
- **Causa provável:** foco no singleplayer integrado e smoke tests de servidor.
- **Arquivos/sistemas:** CommonEvents, DungeonManager/RuinsManager/HousesManager, PlayerData, Market/Data, rede, jar e docs de instalação.
- **Proposta:** instalar o jar gerado em perfil limpo e servidor dedicado descartável; testar dois clientes, depois quatro. Reaproveitar comandos para preparar somente fixtures e jogar as transições com UI normal.
- **Esforço/prioridade:** 1–3 dias; P1 antes da distribuição.
- **Aceitação:** entrada/saída/morte/relogin/restart não duplicam loot ou cobrança; progressos distintos respeitados; não administrador participa; mercado e correio persistem; sem classe de cliente no dedicado.
- **Validação in-game:** disconnect durante boss, líder sai, grupo misto de progresso, inventário cheio, compra simultânea, retomada após reiniciar servidor. Não afirmar falha antes de reproduzir.

### Q11 — Falta um convite claro para continuar depois da conclusão

- **Descrição/evidência:** confirmado pelo código: fim entrega nota, loot e mensagens; sistemas repetíveis já existem. Não observei o comportamento de um jogador pós-Saga para afirmar abandono.
- **Impacto:** hipótese de jogador encerrar sem descobrir dificuldades, coleção ou subida completa.
- **Causa provável:** recompensa/encerramento e orientação de endgame tratados em sistemas diferentes.
- **Arquivos/sistemas:** HousesManager.finish, AltarScreen, álbum, dificuldades e missões.
- **Proposta:** apresentar três metas opcionais com recompensas visíveis, usando o que já existe. Não bloquear expansão, criar torre ou impor farm novo. Depende de Q01.
- **Esforço/prioridade:** 0,5–2 dias; P2.
- **Aceitação:** após encerrar, jogador aponta duas atividades disponíveis e por que quer fazê-las; pode sair satisfeito com uma campanha concluída.
- **Validação in-game:** deixar o jogador agir por 10–15 min depois de Saga sem dicas externas; registrar escolhas e clareza, não inventar taxa de retenção.

### Q12 — Polimento audiovisual precisa de revisão temporal e acessível

- **Descrição/evidência:** confirmado pelo código: poses, sons próprios, música, metal/aura e toggles existem. Capturas históricas não mostram fluidez; não houve escuta nesta auditoria. VISUAL_PLAN registra preocupação com objetos cobrindo a câmera.
- **Impacto:** hipótese de ataques fortes sem peso percebido, áudio concorrente e efeitos que escondem a ação; brilho excessivo reduz contraste e desejo pela armadura.
- **Causa provável:** revisão por frame e síntese de áudio sem avaliação conjunta documentada.
- **Arquivos/sistemas:** TechniquePoses, ObjectScripts, Meshes, render da armadura/aura, ScreenFx, CameraShake, ModMusic, ModSounds e arquivos OGG.
- **Proposta:** rever vídeo com áudio das técnicas, incluindo preparo, acerto/erro, resposta do inimigo e recuperação. Comparar metal de dia/noite, andando e em combate; graduar intensidade. Testar opções de desligar flash/tremor e pistas visuais sem som.
- **Esforço/prioridade:** 1–2 dias de avaliação amostral, depois produção apenas nos defeitos confirmados; P2, elevada a P1 se esconder perigo/objetivo.
- **Aceitação:** atacante, alvo e espectador reconhecem início/acerto/fim; nenhum frame crítico encobre a resposta; legendas e opções funcionam; fanfarra e montagem distinguem uma conquista de combate comum.
- **Validação in-game:** 1ª/3ª pessoa com HUD, ruído de quatro jogadores, volume de música normal/zero, flash/tremor off, PT/EN e cenas diurnas/noturnas.

### Q13 — Hub corta construções e deixa terreno exposto na seed 12345

> **Execução (Claude, 02/12/2026):** reproduzido e medido em 5 seeds (12345, 1, 42, 777, 8675309) e corrigido — terreno do hub refeito como platô + rampa de 1:1 até 90 blocos, só relevo natural é cortado, estrada nivelada, luz recalculada. Depois: 0 blocos soltos, 0 rocha sobre o gramado, 0 degraus de 2+ nas 5 seeds. Mundos com hub já construído não mudam. Pendente: visita humana. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q13--terreno-do-santuário).

- **Descrição/evidência:** observado dentro do jogo, cenário `moves` no mundo novo da auditoria: a área em frente aos serviços apresenta um grande corte no terreno; atrás do golpe há fachadas/colunas interrompidas, terra e pedra expostas e pedaços de terreno suspensos. Capturas `pegasus_t1_1p_b` e `pegasus_t1_3p_b`. Não foi usado comando de reconstrução do hub nem mod de terreno.
- **Impacto:** o centro da experiência parece construção quebrada, prejudica navegação e reduz a credibilidade da apresentação. Não confirmei bloqueio de campanha: tratar como defeito de acabamento/integração, não perda de mundo.
- **Causa provável:** `SanctuaryHub.ground` altera um anel de raio 19–46 e limpa 22 blocos de altura; mistura com a entrada construída antes e relevo alto. `HomeFinder` avalia biomas, não amplitude do relevo. Atribuição exata ainda precisa de inspeção espacial antes/depois.
- **Arquivos/sistemas:** `SanctuaryHub.ground/build`, `SanctuaryDecor`, `PrologueBuilder`, `Act1Builder.blendEdge`, `HomeFinder`, ordem de construção em `AreaLoader`.
- **Proposta:** proteger volumes das construções existentes e integrar o terreno do hub por um plano de altura/fundação coerente; verificar footprint real e limites verticais. Não recomendar apenas ampliar a limpeza, pois pode apagar mais partes do templo.
- **Esforço/prioridade:** 1–3 dias; P1, acima de um teaser novo de menu.
- **Aceitação:** seed 12345 e mais quatro seeds com declive não exibem cortes em fachadas, blocos suspensos ou travessia obrigatória insegura; serviços continuam acessíveis em Aventura; mundo antigo não recebe correção destrutiva indiscriminada.
- **Validação in-game:** mundo descartável novo, aguardar hub pronto, caminhar da estátua aos sete serviços e filmar 360° de dia/noite; comparar volumes do templo antes e depois da construção do hub.

### Q14 — Meteoro perde detalhe num núcleo branco em primeira pessoa

> **Execução (Claude, 02/12/2026):** reproduzido e medido (cenário `meteor`: 11,9% do centro da tela em branco puro em 1ª pessoa) e corrigido só na parte visual — menos branco somado (cabeças e impactos na cor do Cosmo clareada, núcleo branco menor, fio mais fino) e o centro da mira livre em 1ª pessoa, mesmo número de socos e de objetos de efeito. Depois: 7,0–8,7%; verificação nova reprova o código antigo. 3ª pessoa quase igual. Pendente: vídeo e opinião humana. Detalhes em [Execução do backlog](auditoria/EXECUCAO_BACKLOG_L1.md#q14--legibilidade-do-meteoro-de-pégaso).

- **Descrição/evidência:** observado em captura atual do jogo, cenário `moves`, sem shaders: `pegasus_t1_1p_b` mostra um núcleo branco largo na direção do ataque, ocultando detalhe dos socos e do centro da ação; a câmera externa também mostra emissão branca intensa. O Cometa em `pegasus_t3_1p_c` soma explosão e formas cinzentas volumosas. Isso comprova o frame, não a duração do encobrimento.
- **Impacto:** o espetáculo tem energia, mas a identidade dos punhos e a leitura do alvo se perdem no pico. É especialmente importante por ser T1 de uma armadura inicial, usada repetidamente.
- **Causa provável:** soma de bloom/partículas/objetos de origem e impacto; a posição dos alvos nesse palco irregular também pode intensificar a composição. Não atribuir tudo ao dano ou ao shader.
- **Arquivos/sistemas:** `ObjectScripts`/roteiro do Meteoro, `FxObjects.bloom`, `ProjectileVisuals`, `P`, `VolleyTechnique` e `PegasusMeteor`.
- **Proposta:** preservar os 42 socos e a direção aprovada, separar silhueta/núcleo/rastro e reduzir sobreposição luminosa; medir primeiro com bloom ligado/desligado e em palco plano. Não alterar hitbox/dano nesta etapa.
- **Esforço/prioridade:** 0,5–2 dias de ajuste após comparar vídeo; P1 de legibilidade visual.
- **Aceitação:** punhos e alvo reconhecíveis nos frames de pico em 1ª/3ª pessoa, com bloom padrão, HUD e inimigo móvel; brilho não mascara o aviso de um inimigo próximo. Comparar também visão de quem recebe o golpe.
- **Validação in-game:** vídeo completo de cinco lançamentos com alvo próximo/médio/distante em terreno plano e no hub; mesmo seed/config antes/depois, teste com e sem bloom e sem shaders externos.

## 6. Conflitos documentais e opções

| Conflito | Evidência | Opções e recomendação |
| --- | --- | --- |
| “Fonte da verdade” e sequência autônoma do CLAUDE versus nova direção | CLAUDE manda seguir primeira tarefa, implementar/commitar; pedido atual proíbe produção nesta etapa | Preservar CLAUDE; AGENTS explicita a precedência da instrução atual e exige consultar a nova visão. Não executar backlog sem aprovação |
| Escopo antigo de três Casas versus campanha completa | DESIGN/Mundo e fases finais antigas; ROADMAP 4.11f e `AVAILABLE=13` | Recomendo consolidar L1 até Saga e arquivar o MVP de três Casas como histórico; não retirar conteúdo existente |
| Terceira dungeon “Templo de Prata” versus escada existente | DESIGN/Estrutura pede 3 dungeons + raide; código e divulgação têm Ilha → Ruínas → Casas | A: acrescentar dungeon (custo/risco alto); B: reconhecer escada atual e lapidar (recomendado, coerente com qualidade sobre quantidade) |
| Asgard e tetos futuros contraditórios | DESIGN usa Asgard 50–65/Poseidon 65–80 e depois Mar 50–75/Asgard extra; nova visão organiza quatro etapas | Adiar decisão numérica/Asgard; registrar como opcional futuro. Não cortar Kraken já aprovado, nem implementar a região do Mar nesta auditoria |
| Divino antigo versus nova ambição | DESIGN fala Kamui no endgame; visão pede banner separado, Divinas Bronze e possível Ouro | Registrar nova direção; teaser pode ser visual. Sem implementar armadura jogável ou prometer disponibilidade |
| “Ocupa a tela” versus leitura da ação | VISUAL_PLAN pede escala muito ampla; visão exige legibilidade/impacto | Preservar espetáculo, mas priorizar alvo e resposta ao perigo. Validar vídeo com HUD antes de ampliar efeitos |
| Coleção trocável versus álbum atual | DESIGN/Reroll promete troca no Santuário; fluxo encontrado só registra/exibe conquista | Reproduzir Q01; fechar promessa existente antes de propor arsenal de escopo maior |
| Apoio e servidor oficial | Menu, idiomas e release PT/EN vinculam doação a servidor/eventos/prêmios | Recomendo retirar promessa pública após aprovação; manter apoio voluntário, créditos e Discord. Nenhuma data ou vantagem paga |
| Versão/instalação | gradle.properties beta.2; COMO_PUBLICAR aponta jar beta.1 | Atualizar exemplo e conferir jar real; sem publicar automaticamente |
| Itens concluídos versus evidência qualitativa | ROADMAP marca V.7/4.17; VISUAL_PLAN e feedback histórico citam problemas de câmera/arte | Manter histórico técnico; criar aceite de experiência separado. Não trocar todos os checks por “incompleto” nem aceitar qualidade só pelo check |

Não reescrevi DESIGN/ROADMAP ou textos públicos para impor decisões. As diretrizes recebidas foram preservadas integralmente em `VISAO_E_QUALIDADE.md` e referenciadas pelo AGENTS.

### Distribuição e apoio

Fontes primárias consultadas em 02/12/2026: [Minecraft EULA](https://www.minecraft.net/en-us/eula) e [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines). As políticas distinguem mod original de redistribuição do jogo e têm condições específicas para usos comerciais e doações em servidores. A permissão de doar para um servidor não deve ser generalizada como autorização de qualquer monetização de um mod.

Essas fontes não concedem licença de Saint Seiya. O aviso de fã e a gratuidade não demonstram autorização sobre personagens, marcas ou material audiovisual. Antes de divulgação/apoio, confirmar procedência/licenças dos assets e a forma de distribuição; não assumir que créditos resolvem a questão. Não houve parecer jurídico ou verificação de autorização da franquia nesta auditoria. Recomendo manter acesso gratuito e apoio sem recompensas exclusivas, conforme a decisão do usuário, e revisar o formato concreto de apoio antes de ativá-lo.

## 7. Método permanente de avaliação in-game

### Ciclo de trabalho

1. **Congelar a referência:** commit, versão, hashes do jar/config, seed, modo, dificuldade, idioma, resolução/escala, hardware, mods instalados. Backup ou diretório descartável; nunca save pessoal para roteiros destrutivos.
2. **Verificar regressão:** build + GameTests explícitos. Revisar asserções e log, não apenas exit code. Falha de roteiro invalida o cenário mesmo com imagem gerada.
3. **Isolar a funcionalidade:** ClientAutoTest e comandos para preparar a cena. Testar 1ª/3ª pessoa, HUD ligado/desligado e configuração visual baixa/alta. Explicar quais privilégios foram usados.
4. **Jogar sem facilitação:** sessão com objetivo e estado inicial definidos, sem godmode, teleporte, refill, kill administrativo ou explicação do avaliador. Cronometrar tempo com controle do personagem separado de carregamento/menu.
5. **Avaliar por evidência:** vídeo com áudio para impacto/sincronismo; fotos para composição; métricas para desempenho; entrevista curta para clareza/diversão. Registrar o que falta, sem substituir um tipo por outro.
6. **Decidir e corrigir:** uma hipótese por melhoria, comparar antes/depois no mesmo cenário; mudanças de regra exigem aprovação. Repetir regressões relevantes e a sessão afetada.
7. **Registrar aceite:** problema, clip/tempo, build, categoria, impacto, proposta, prioridade, esforço, critério e resultado. “Implementado”, “teste aprovado” e “experiência aprovada” são estados diferentes.

### Amostra de sessões

- Cinco iniciantes de perfis distintos nos primeiros 30 min (incluindo alguém sem anime e alguém casual), com consentimento para gravar. Não coletar telemetria remota automaticamente.
- Campanha solo até Saga com Bronze; sessões dirigidas de Prata e Ouro para comparação e Ouro inicial. Perfis artificiais podem acelerar ensaios isolados, mas não medir tempo de progressão.
- Cooperação com 2 e 4 jogadores, progressos diferentes e não administrador.
- Pós-Saga de 10–15 min para descoberta de objetivos existentes; retorno voluntário em outro dia para retenção real. Não usar intenção declarada como taxa de retenção.
- Avaliação do fã em clipes de 3 s sem nome da técnica; avaliação do criador em clipes de 15 s com HUD. São pesquisas propostas, não resultados obtidos.

### Ficha de qualidade

Avaliar diversão, impacto, visual, áudio, animação, fidelidade, clareza, profundidade, identidade, balanceamento, ritmo, recompensa, exploração, rejogabilidade, retenção, potencial de compartilhamento, desempenho e estabilidade. Usar “não avaliado” quando faltar evidência. Se for necessário pontuar: 1 = falha demonstrada; 3 = cumpre a função com limitações documentadas; 5 = desempenho consistente em múltiplas sessões/perfis. Toda nota exige evidência e confiança; média não pode esconder bloqueio crítico.

Para cada combate: tempo até entender, mortes por erro compreendido/não compreendido, causa de dano, uso dos cinco slots, defesa, Cosmo gasto/ocioso, tempo de espera, acertos/erros e utilidade de controles. Para progressão: XP ganho/consumido, compras, sorteios/duplicatas, nível por marco, recompensas usadas e repetições não desejadas. Para mundo: desvios voluntários, descobertas, NPCs lembrados e tempo sem objetivo claro.

Desempenho: registrar FPS/frame time mediano/p95/p99 e MSPT em hardware definido, idealmente com F3, profiler/JFR e `/debug start`/`/debug stop` onde disponíveis no ambiente. São alternativas de instrumentação a confirmar no runtime, não medições já feitas. O autoteste `lag` e logs de `AreaLoader` já ajudam. Meta candidata: servidor próximo de 20 TPS sem pausas de segundos; orçamento do cliente definido pelo hardware de referência, não um FPS universal inventado.

### Critérios de liberação propostos

- Zero bloqueios reproduzidos de campanha, perda de save, duplicação de recompensa ou impossibilidade de concluir solo em Aventura.
- Q01 resolvido ou promessa/recompensa explicitamente reconciliada; início com objetivos legíveis; campanha Normal concluída sem facilitação.
- Matriz de 100 técnicas com contratos relevantes validados; nenhuma técnica aprovada só porque não lançou exceção.
- As 13 etapas validadas por aprendizado, recuperação, recompensa e ritmo; Saga com encerramento compreendido.
- Dois clientes em dedicado, perfil distribuível e PT/EN conferidos; desempenho medido e problemas críticos corrigidos.
- Aceite audiovisual por vídeo/áudio, com opções de acessibilidade. Não exigir futuras sagas, teaser Divino ou sistemas opcionais para lançar.

## 8. Matriz individual das técnicas

Preenchimento inicial por código, configuração e log da execução atual. Nenhuma linha equivale a aprovação estética. Os valores de dano são leituras brutas do alvo do smoke test em janela de aproximadamente 105 ticks após o disparo, com alvo a 2,5 blocos; não são DPS, não representam o total garantido e podem incluir efeitos persistentes. Em buffs, mobilidade e passiva, **não usar esse valor para avaliar a função**.

Cada linha relaciona a classe real, custo/recarga padrão, leitura do teste e o próximo ensaio funcional. Além do ensaio indicado, aplicar a todas: preparo → execução → impacto → recuperação, pose, áudio, acerto/erro, HUD, 1ª/3ª pessoa, sem shaders e redução de efeitos. Estado qualitativo inicial: **pendente**, salvo observações amostrais explicitadas no registro de execução.


### pegasus

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Meteoro de Pégaso (pegasus_meteor) | [PegasusMeteor.java](../src/main/java/com/cosmocraft/technique/impl/PegasusMeteor.java) / VolleyTechnique | 15 / 3 | 45.9 | Acertar alvo colado e móvel; distinguir socos de origem e impacto |
| T2 — Investida de Pégaso (pegasus_rush) | [PegasusRush.java](../src/main/java/com/cosmocraft/technique/impl/PegasusRush.java) / DashTechnique | 20 / 6 | 2.0 | Dano no caminho, parada e portão fechado; diferenciar de esquiva universal |
| T3 — Cometa de Pégaso (pegasus_comet) | [PegasusComet.java](../src/main/java/com/cosmocraft/technique/impl/PegasusComet.java) / ProjectileTechnique | 35 / 10 | 15.8 | Explosão e raio real com alvo móvel e cobertura |
| T4 — Rolling Crash (pegasus_rolling_crash) | [PegasusRollingCrash.java](../src/main/java/com/cosmocraft/technique/impl/PegasusRollingCrash.java) / Technique | 40 / 16 | 23.7 | Agarrar, subir e aterrissar com teto baixo; não atravessar barreira |
| T5 — Cosmo Ardente (pegasus_burning_cosmo) | [PegasusBurningCosmo.java](../src/main/java/com/cosmocraft/technique/impl/PegasusBurningCosmo.java) / BuffTechnique | 80 / 60 | 5.0 | Medir ganho real durante o buff e reconhecer início/fim; não comparar dano do dummy |

### dragon

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Cólera do Dragão (dragon_rising_dragon) | [DragonRisingDragon.java](../src/main/java/com/cosmocraft/technique/impl/DragonRisingDragon.java) / Technique | 18 / 4 | 67.4 | Acerto curto e lançamento; acertar após aproximação sem depender de alvo parado |
| T2 — Escudo do Dragão (dragon_shield) | [DragonShield.java](../src/main/java/com/cosmocraft/technique/impl/DragonShield.java) / BuffTechnique | 25 / 14 | 4.0 | Refletir projétil e medir dano evitado; comparar com Libra/Áries |
| T3 — Dragão Voador (dragon_flying_dragon) | [DragonFlyingDragon.java](../src/main/java/com/cosmocraft/technique/impl/DragonFlyingDragon.java) / DashTechnique | 25 / 8 | 3.0 | Acertar durante avanço aéreo e recuperar controle na aterrissagem |
| T4 — Despertar do Dragão (dragon_awakening) | [DragonAwakening.java](../src/main/java/com/cosmocraft/technique/impl/DragonAwakening.java) / BuffTechnique | 40 / 45 | 5.0 | Comparar acima/abaixo de metade da vida e risco do uso |
| T5 — Cem Dragões de Rozan (dragon_hundred_dragons) | [DragonHundredDragons.java](../src/main/java/com/cosmocraft/technique/impl/DragonHundredDragons.java) / Technique | 90 / 60 | 107.8 | Conferir ondas completas, hitbox e campo visual do alvo |

### cygnus

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Pó de Diamante (cygnus_diamond_dust) | [CygnusDiamondDust.java](../src/main/java/com/cosmocraft/technique/impl/CygnusDiamondDust.java) / VolleyTechnique | 15 / 3 | 51.8 | Cone útil a curta distância, lentidão percebida e cristais legíveis |
| T2 — Trovão Aurora (cygnus_aurora_thunder) | [CygnusAuroraThunder.java](../src/main/java/com/cosmocraft/technique/impl/CygnusAuroraThunder.java) / Technique | 30 / 10 | 23.2 | Seguir mira móvel durante canalização; medir controle e consumo |
| T3 — Esquife de Gelo (cygnus_ice_coffin) | [CygnusIceCoffin.java](../src/main/java/com/cosmocraft/technique/impl/CygnusIceCoffin.java) / Technique | 35 / 18 | 14.8 | Prisão/fim do gelo e dano; boss resistente e aliado ao lado |
| T4 — Furacão de Gelo (cygnus_ice_hurricane) | [CygnusIceHurricane.java](../src/main/java/com/cosmocraft/technique/impl/CygnusIceHurricane.java) / Technique | 40 / 16 | 18.6 | Atração e alcance visíveis; verificar empurrão/controle em sequência |
| T5 — Execução Aurora (cygnus_aurora_execution) | [CygnusAuroraExecution.java](../src/main/java/com/cosmocraft/technique/impl/CygnusAuroraExecution.java) / Technique | 90 / 60 | 108.0 | Preparação, linha, obstáculos e estilhaçamento sem encobrir alvo |

### andromeda

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Corrente Nebulosa (andromeda_nebula_chain) | [AndromedaNebulaChain.java](../src/main/java/com/cosmocraft/technique/impl/AndromedaNebulaChain.java) / Technique | 12 / 2.5 | 44.5 | Ponta chega junto do dano; seleção curta e distância limite |
| T2 — Defesa Circular (andromeda_rolling_defense) | [AndromedaRollingDefense.java](../src/main/java/com/cosmocraft/technique/impl/AndromedaRollingDefense.java) / BuffTechnique | 25 / 14 | 26.5 | Bloqueio real e faísca no acerto; medir área protegida |
| T3 — Onda Relâmpago (andromeda_thunder_wave) | [AndromedaThunderWave.java](../src/main/java/com/cosmocraft/technique/impl/AndromedaThunderWave.java) / Technique | 25 / 6 | 17.8 | Escolha de alvo no cone com vários inimigos e retorno da corrente |
| T4 — Rede de Corrente (andromeda_chain_net) | [AndromedaChainNet.java](../src/main/java/com/cosmocraft/technique/impl/AndromedaChainNet.java) / Technique | 35 / 16 | 7.9 | Prender vários alvos; confirmar duração e escape/resistência de boss |
| T5 — Tempestade Nebulosa (andromeda_nebula_storm) | [AndromedaNebulaStorm.java](../src/main/java/com/cosmocraft/technique/impl/AndromedaNebulaStorm.java) / Technique | 90 / 60 | 106.2 | Pulsos completos, arremesso e leitura da área por terceiros |

### phoenix

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Ave Fênix (phoenix_phoenix_wing) | [PhoenixPhoenixWing.java](../src/main/java/com/cosmocraft/technique/impl/PhoenixPhoenixWing.java) / ProjectileTechnique | 18 / 4 | 65.8 | Ave incendeia e explode no alvo móvel; leitura em primeira pessoa |
| T2 — Investida Flamejante (phoenix_flaming_rush) | [PhoenixFlamingRush.java](../src/main/java/com/cosmocraft/technique/impl/PhoenixFlamingRush.java) / DashTechnique | 22 / 7 | 6.0 | Dano do avanço e rastro após passar; distinguir área visual/danosa |
| T3 — Golpe Fantasma (phoenix_phantom_fist) | [PhoenixPhantomFist.java](../src/main/java/com/cosmocraft/technique/impl/PhoenixPhantomFist.java) / Technique | 30 / 15 | 7.9 | Dano, cegueira/fraqueza e recuperação; diferença entre jogador e mob |
| T4 — Chamas da Fênix (phoenix_phoenix_flames) | [PhoenixPhoenixFlames.java](../src/main/java/com/cosmocraft/technique/impl/PhoenixPhoenixFlames.java) / BuffTechnique | 35 / 20 | 17.3 | Dano de proximidade, resistência ao fogo e expiração |
| T5 — Renascer das Cinzas (phoenix_rebirth) | [PhoenixRebirth.java](../src/main/java/com/cosmocraft/technique/impl/PhoenixRebirth.java) / Technique | 0 / 300 | 12.6 | Provocar morte real; revive, vida, cooldown e segunda morte; moves só simula VFX |

### lizard

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Lâmina de Vento (lizard_wind_blade) | [LizardWindBlade.java](../src/main/java/com/cosmocraft/technique/impl/LizardWindBlade.java) / VolleyTechnique | 16 / 3 | 67.1 | Rajada acertável e aparência de vento distinta de meteoro |
| T2 — Barreira de Ar (lizard_air_barrier) | [LizardAirBarrier.java](../src/main/java/com/cosmocraft/technique/impl/LizardAirBarrier.java) / BuffTechnique | 25 / 13 | 2.0 | Reflexão e duração; justificar uso distinto dos outros escudos |
| T3 — Agilidade do Lagarto (lizard_agility) | [LizardAgility.java](../src/main/java/com/cosmocraft/technique/impl/LizardAgility.java) / DashTechnique | 18 / 5 | 5.0 | Mobilidade segura, alcance e utilidade além do dash universal |
| T4 — Marble Tripper (lizard_marble_tripper) | [LizardMarbleTripper.java](../src/main/java/com/cosmocraft/technique/impl/LizardMarbleTripper.java) / Technique | 38 / 14 | 27.4 | Coluna/lançamento correspondem ao alcance do chão |
| T5 — Tornado de Mármore (lizard_marble_tornado) | [LizardMarbleTornado.java](../src/main/java/com/cosmocraft/technique/impl/LizardMarbleTornado.java) / Technique | 95 / 60 | 133.2 | Atração e pulsos contra vários móveis sem prisão permanente |

### eagle

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Garras da Águia (eagle_claw) | [EagleClaw.java](../src/main/java/com/cosmocraft/technique/impl/EagleClaw.java) / VolleyTechnique | 15 / 3 | 63.8 | Verificar identidade de garras apesar da base VolleyTechnique |
| T2 — Eagle Toe Flash (eagle_toe_flash) | [EagleToeFlash.java](../src/main/java/com/cosmocraft/technique/impl/EagleToeFlash.java) / DashTechnique | 24 / 7 | 7.0 | Acerto durante avanço e leitura do golpe corporal |
| T3 — Voo da Águia (eagle_flight) | [EagleFlight.java](../src/main/java/com/cosmocraft/technique/impl/EagleFlight.java) / BuffTechnique | 20 / 20 | 5.0 | Comparar buff de salto/movimento/queda com Sagitário; não presumir voo livre |
| T4 — Mergulho da Águia (eagle_dive) | [EagleDive.java](../src/main/java/com/cosmocraft/technique/impl/EagleDive.java) / Technique | 32 / 10 | 23.2 | Mergulho em diferentes alturas e área de impacto; retorno do controle |
| T5 — Meteoro da Águia (eagle_meteor) | [EagleMeteor.java](../src/main/java/com/cosmocraft/technique/impl/EagleMeteor.java) / VolleyTechnique | 95 / 60 | 134.2 | Rajada e águia reconhecíveis; conferir alvo em movimento |

### crow

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Penas Negras (crow_black_feathers) | [CrowBlackFeathers.java](../src/main/java/com/cosmocraft/technique/impl/CrowBlackFeathers.java) / VolleyTechnique | 16 / 3 | 66.4 | Precisão/dispersão e penas distinguíveis do cenário escuro |
| T2 — Bando de Corvos (crow_flock) | [CrowFlock.java](../src/main/java/com/cosmocraft/technique/impl/CrowFlock.java) / ProjectileTechnique | 26 / 9 | 16.1 | Cegueira/lentidão e término; reconhecer corvos e resposta disponível |
| T3 — Voo do Corvo (crow_flight) | [CrowFlight.java](../src/main/java/com/cosmocraft/technique/impl/CrowFlight.java) / DashTechnique | 18 / 5 | 4.0 | Avanço aéreo seguro e utilidade distinta de voo/buff de outras armaduras |
| T4 — Black Wing Shaft (crow_black_wing_shaft) | [CrowBlackWingShaft.java](../src/main/java/com/cosmocraft/technique/impl/CrowBlackWingShaft.java) / Technique | 36 / 12 | 25.7 | Comprimento limitado por obstáculo e área da asa correspondentes |
| T5 — Tempestade de Corvos (crow_storm) | [CrowStorm.java](../src/main/java/com/cosmocraft/technique/impl/CrowStorm.java) / Technique | 95 / 60 | 137.3 | Área, pulsos e cegueira; visibilidade para grupo e alvo |

### aries

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Revolução da Poeira Estelar (aries_stardust_revolution) | [AriesStardustRevolution.java](../src/main/java/com/cosmocraft/technique/impl/AriesStardustRevolution.java) / VolleyTechnique | 25 / 4 | 99.0 | Dispersão e dano útil com alvo móvel, não só um dummy |
| T2 — Parede de Cristal (aries_crystal_wall) | [AriesCrystalWall.java](../src/main/java/com/cosmocraft/technique/impl/AriesCrystalWall.java) / BuffTechnique | 30 / 14 | 5.0 | Reflexão efetiva, direção e fim; comparar Dragão/Libra |
| T3 — Teletransporte (aries_teleport) | [AriesTeleport.java](../src/main/java/com/cosmocraft/technique/impl/AriesTeleport.java) / Technique | 15 / 4 | 2.0 | Destino livre com parede/desnível; impedir salto de etapa |
| T4 — Rede de Cristal (aries_crystal_net) | [AriesCrystalNet.java](../src/main/java/com/cosmocraft/technique/impl/AriesCrystalNet.java) / Technique | 40 / 16 | 29.6 | Prisão e pulsos de dano; expiração e alvo morto/desconectado |
| T5 — Extinção Estelar (aries_starlight_extinction) | [AriesStarlightExtinction.java](../src/main/java/com/cosmocraft/technique/impl/AriesStarlightExtinction.java) / Technique | 100 / 60 | 157.2 | Ponto da mira, atraso e explosão correspondem ao aviso |

### taurus

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Grande Chifre (taurus_great_horn) | [TaurusGreatHorn.java](../src/main/java/com/cosmocraft/technique/impl/TaurusGreatHorn.java) / Technique | 25 / 4 | 105.1 | Cone real versus pressão visível; custo de errar em alcance curto |
| T2 — Postura do Touro (taurus_bull_stance) | [TaurusBullStance.java](../src/main/java/com/cosmocraft/technique/impl/TaurusBullStance.java) / BuffTechnique | 25 / 14 | 3.0 | Redução/resistência e duração; medir benefício defensivo |
| T3 — Investida do Touro (taurus_bull_charge) | [TaurusBullCharge.java](../src/main/java/com/cosmocraft/technique/impl/TaurusBullCharge.java) / DashTechnique | 25 / 7 | 2.0 | Colisão no caminho, limite de arena e diferenciação da investida |
| T4 — Nova Titânica (taurus_titans_nova) | [TaurusTitansNova.java](../src/main/java/com/cosmocraft/technique/impl/TaurusTitansNova.java) / Technique | 45 / 14 | 26.6 | Raio no chão, altura e pedra fora da câmera em primeira pessoa |
| T5 — Grande Chifre Supremo (taurus_supreme_great_horn) | [TaurusSupremeGreatHorn.java](../src/main/java/com/cosmocraft/technique/impl/TaurusSupremeGreatHorn.java) / Technique | 100 / 60 | 83.5 | Três ondas e cobertura útil; não concluir total por janela curta |

### gemini

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Satã Imperial (gemini_demon_emperor_fist) | [GeminiDemonEmperorFist.java](../src/main/java/com/cosmocraft/technique/impl/GeminiDemonEmperorFist.java) / Technique | 30 / 16 | 10.9 | T1 solo sem outro mob: utilidade do controle versus dano; IA retoma alvo? |
| T2 — Labirinto de Gêmeos (gemini_labyrinth) | [GeminiLabyrinth.java](../src/main/java/com/cosmocraft/technique/impl/GeminiLabyrinth.java) / Technique | 35 / 16 | 10.4 | Confusão/cegueira e área: existe decisão além do dano? |
| T3 — Outra Dimensão (gemini_another_dimension) | [GeminiAnotherDimension.java](../src/main/java/com/cosmocraft/technique/impl/GeminiAnotherDimension.java) / Technique | 40 / 18 | 13.9 | Prisão e destino de retorno seguro; portal não pula etapa |
| T4 — Triângulo Dourado (gemini_golden_triangle) | [GeminiGoldenTriangle.java](../src/main/java/com/cosmocraft/technique/impl/GeminiGoldenTriangle.java) / Technique | 45 / 16 | 38.4 | Atração e explosão com alvo fugindo; leitura do centro |
| T5 — Explosão Galáctica (gemini_galaxian_explosion) | [GeminiGalaxianExplosion.java](../src/main/java/com/cosmocraft/technique/impl/GeminiGalaxianExplosion.java) / ProjectileTechnique | 110 / 60 | 164.3 | Planetas/carga e impacto legíveis para usuário e alvo |

### cancer

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Fogo-Fátuo (cancer_soul_fire) | [CancerSoulFire.java](../src/main/java/com/cosmocraft/technique/impl/CancerSoulFire.java) / VolleyTechnique | 25 / 4 | 104.8 | Dispersão, dano efetivo e formas fora da câmera em primeira pessoa |
| T2 — Rostos dos Mortos (cancer_dead_faces) | [CancerDeadFaces.java](../src/main/java/com/cosmocraft/technique/impl/CancerDeadFaces.java) / BuffTechnique | 30 / 16 | 11.2 | Benefício da aura e duração; leitura das almas perto do corpo |
| T3 — Mãos do Yomotsu (cancer_soul_grasp) | [CancerSoulGrasp.java](../src/main/java/com/cosmocraft/technique/impl/CancerSoulGrasp.java) / Technique | 40 / 12 | 32.7 | Atração até explosão e resistência em boss; correspondência das mãos |
| T4 — Portão do Yomotsu (cancer_yomotsu_gate) | [CancerYomotsuGate.java](../src/main/java/com/cosmocraft/technique/impl/CancerYomotsuGate.java) / Technique | 45 / 15 | 39.9 | Área persistente e lentidão; identificar onde é perigoso |
| T5 — Ondas do Inferno (cancer_underworld_waves) | [CancerUnderworldWaves.java](../src/main/java/com/cosmocraft/technique/impl/CancerUnderworldWaves.java) / Technique | 100 / 60 | 74.7 | Prisão, elevação e dano tardio; controle útil sem bloquear boss para sempre |

### leo

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Relâmpago de Leão (leo_lightning_bolt) | [LeoLightningBolt.java](../src/main/java/com/cosmocraft/technique/impl/LeoLightningBolt.java) / ProjectileTechnique | 25 / 4 | 101.4 | Projétil e impacto reconhecíveis em movimento e sem excesso de brilho |
| T2 — Coração de Leão (leo_lions_heart) | [LeoLionsHeart.java](../src/main/java/com/cosmocraft/technique/impl/LeoLionsHeart.java) / BuffTechnique | 30 / 18 | 5.0 | Ganho de dano e expiração; comunicar janela de agressão |
| T3 — Presa Relâmpago (leo_lightning_fang) | [LeoLightningFang.java](../src/main/java/com/cosmocraft/technique/impl/LeoLightningFang.java) / DashTechnique | 25 / 7 | 3.0 | Dano de aproximação e recuperação; utilidade além do dash |
| T4 — Relâmpago de Plasma (leo_lightning_plasma) | [LeoLightningPlasma.java](../src/main/java/com/cosmocraft/technique/impl/LeoLightningPlasma.java) / VolleyTechnique | 45 / 12 | 38.2 | Leque de rajadas acerta dispersos; áudio e brilho não saturam |
| T5 — Explosão de Fótons (leo_photon_burst) | [LeoPhotonBurst.java](../src/main/java/com/cosmocraft/technique/impl/LeoPhotonBurst.java) / ProjectileTechnique | 100 / 60 | 157.1 | Preparação/impacto distintos de Relâmpago; alvo móvel e cobertura |

### virgo

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Rendição Demoníaca (virgo_demon_subjugation) | [VirgoDemonSubjugation.java](../src/main/java/com/cosmocraft/technique/impl/VirgoDemonSubjugation.java) / Technique | 25 / 4 | 102.2 | Cone, alcance e resposta do alvo; distinguir pressão de dano genérico |
| T2 — Kahn (virgo_khan) | [VirgoKhan.java](../src/main/java/com/cosmocraft/technique/impl/VirgoKhan.java) / BuffTechnique | 30 / 16 | 4.0 | Redução real e duração; clareza de quando atacar/defender |
| T3 — Seis Caminhos da Reencarnação (virgo_six_paths) | [VirgoSixPaths.java](../src/main/java/com/cosmocraft/technique/impl/VirgoSixPaths.java) / Technique | 40 / 12 | 19.8 | Prisão e deslocamento no ponto da mira; resistência e saída de boss |
| T4 — Rendição dos Espíritos (virgo_spirit_assault) | [VirgoSpiritAssault.java](../src/main/java/com/cosmocraft/technique/impl/VirgoSpiritAssault.java) / Technique | 45 / 14 | 18.7 | Sequência de áreas e impacto; leitura para quem está dentro |
| T5 — Tesouro do Céu (virgo_treasure_of_heaven) | [VirgoTreasureOfHeaven.java](../src/main/java/com/cosmocraft/technique/impl/VirgoTreasureOfHeaven.java) / Technique | 100 / 60 | 67.9 | Controle, cegueira/fraqueza e fim; pistas alternativas para jogador atingido |

### libra

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Espadas Gêmeas (libra_twin_swords) | [LibraTwinSwords.java](../src/main/java/com/cosmocraft/technique/impl/LibraTwinSwords.java) / DashTechnique | 25 / 5 | 5.0 | Armas e passagem com dano; diferenciar de avanço genérico |
| T2 — Escudo de Libra (libra_shield) | [LibraShield.java](../src/main/java/com/cosmocraft/technique/impl/LibraShield.java) / BuffTechnique | 30 / 16 | 4.0 | Reflexão e função distinta de Dragão; duração e câmera do escudo |
| T3 — Tridente de Libra (libra_trident) | [LibraTrident.java](../src/main/java/com/cosmocraft/technique/impl/LibraTrident.java) / Technique | 35 / 9 | 24.6 | Linha e perfuração coerentes com tridente/obstáculo |
| T4 — Bastão Triplo (libra_tri_staff) | [LibraTriStaff.java](../src/main/java/com/cosmocraft/technique/impl/LibraTriStaff.java) / Technique | 40 / 12 | 15.4 | Área ao redor e leitura do alcance durante giro |
| T5 — Cem Dragões de Rozan (libra_rozan_hundred_dragons) | [LibraRozanHundredDragons.java](../src/main/java/com/cosmocraft/technique/impl/LibraRozanHundredDragons.java) / VolleyTechnique | 100 / 60 | 152.2 | Rajadas e utilidade distintas dos Cem Dragões de Dragão |

### scorpio

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Agulha Escarlate (scorpio_scarlet_needle) | [ScorpioScarletNeedle.java](../src/main/java/com/cosmocraft/technique/impl/ScorpioScarletNeedle.java) / ProjectileTechnique | 15 / 1 | 28.1 | Marca real no alvo e retorno visual de contagem |
| T2 — Restrição (scorpio_restriction) | [ScorpioRestriction.java](../src/main/java/com/cosmocraft/technique/impl/ScorpioRestriction.java) / Technique | 30 / 14 | 9.9 | Prisão abre janela para marcas; não impede resposta indefinidamente |
| T3 — Ferrão Veloz (scorpio_stinger_dash) | [ScorpioStingerDash.java](../src/main/java/com/cosmocraft/technique/impl/ScorpioStingerDash.java) / DashTechnique | 25 / 6 | 2.0 | Marca no avanço, alvo correto e colisão de arena |
| T4 — Catorze Agulhas (scorpio_fourteen_needles) | [ScorpioFourteenNeedles.java](../src/main/java/com/cosmocraft/technique/impl/ScorpioFourteenNeedles.java) / VolleyTechnique | 40 / 12 | 52.4 | Acertos reais versus marcas geradas; conferir alvo móvel |
| T5 — Antares (scorpio_antares) | [ScorpioAntares.java](../src/main/java/com/cosmocraft/technique/impl/ScorpioAntares.java) / Technique | 100 / 50 | 236.9 | Comparar zero/poucas/muitas marcas; dano não interpretado fora do combo |

### sagittarius

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Flecha Dourada (sagittarius_golden_arrow) | [SagittariusGoldenArrow.java](../src/main/java/com/cosmocraft/technique/impl/SagittariusGoldenArrow.java) / ProjectileTechnique | 25 / 4 | 107.5 | Precisão e flecha distinguível; dano em distância e cobertura |
| T2 — Asas de Sagitário (sagittarius_wings) | [SagittariusWings.java](../src/main/java/com/cosmocraft/technique/impl/SagittariusWings.java) / BuffTechnique | 25 / 20 | 5.0 | Buff de locomoção e fim; comparar com Águia e proibição em dungeon |
| T3 — Trovão Atômico (sagittarius_atomic_thunderbolt) | [SagittariusAtomicThunderbolt.java](../src/main/java/com/cosmocraft/technique/impl/SagittariusAtomicThunderbolt.java) / VolleyTechnique | 40 / 10 | 49.9 | Dispersão, acerto útil e diferença de Plasma do Leão |
| T4 — Chuva de Flechas (sagittarius_arrow_rain) | [SagittariusArrowRain.java](../src/main/java/com/cosmocraft/technique/impl/SagittariusArrowRain.java) / Technique | 45 / 14 | 13.2 | Aviso da área e acertos em alvo que sai; cobertura/teto |
| T5 — Flecha da Justiça (sagittarius_arrow_of_justice) | [SagittariusArrowOfJustice.java](../src/main/java/com/cosmocraft/technique/impl/SagittariusArrowOfJustice.java) / Technique | 100 / 60 | 159.7 | Linha e penetração de barreiras correspondem ao desenho |

### capricorn

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Excalibur (capricorn_excalibur) | [CapricornExcalibur.java](../src/main/java/com/cosmocraft/technique/impl/CapricornExcalibur.java) / Technique | 25 / 4 | 99.1 | Política de atravessar terreno e corte correspondem à área real |
| T2 — Pedra Saltitante (capricorn_jumping_stone) | [CapricornJumpingStone.java](../src/main/java/com/cosmocraft/technique/impl/CapricornJumpingStone.java) / Technique | 20 / 6 | 18.8 | Alcance curto e lançamento criam combo sem controle infinito |
| T3 — Espada Sagrada (capricorn_sacred_sword) | [CapricornSacredSword.java](../src/main/java/com/cosmocraft/technique/impl/CapricornSacredSword.java) / DashTechnique | 25 / 6 | 6.0 | Corte durante avanço e alvo lateral; portão fechado |
| T4 — Corte em Cruz (capricorn_cross_cut) | [CapricornCrossCut.java](../src/main/java/com/cosmocraft/technique/impl/CapricornCrossCut.java) / Technique | 40 / 10 | 28.0 | Duas linhas acertam conforme X; conferir paredes |
| T5 — Excalibur Sagrada (capricorn_holy_excalibur) | [CapricornHolyExcalibur.java](../src/main/java/com/cosmocraft/technique/impl/CapricornHolyExcalibur.java) / Technique | 100 / 60 | 85.9 | Alcance e largura versus T1; visual grande sem acerto injustificado |

### aquarius

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Pó de Diamante (aquarius_diamond_dust) | [AquariusDiamondDust.java](../src/main/java/com/cosmocraft/technique/impl/AquariusDiamondDust.java) / Technique | 25 / 4 | 100.7 | Cone e lentidão distinguem-se do Cisne, sem só mudar cor/dano |
| T2 — Esquife de Gelo (aquarius_freezing_coffin) | [AquariusFreezingCoffin.java](../src/main/java/com/cosmocraft/technique/impl/AquariusFreezingCoffin.java) / Technique | 35 / 14 | 22.7 | Prisão e dano imediato distinguem-se do Cisne; resistência de boss |
| T3 — Tornado Frio (aquarius_cold_tornado) | [AquariusColdTornado.java](../src/main/java/com/cosmocraft/technique/impl/AquariusColdTornado.java) / Technique | 40 / 12 | 15.8 | Pulsos/elevação e área útil; diferenciar do Furacão do Cisne |
| T4 — Anel de Gelo (aquarius_ice_ring) | [AquariusIceRing.java](../src/main/java/com/cosmocraft/technique/impl/AquariusIceRing.java) / Technique | 40 / 14 | 15.8 | Prisão em área e duração dão função distinta ao kit |
| T5 — Execução Aurora (aquarius_aurora_execution) | [AquariusAuroraExecution.java](../src/main/java/com/cosmocraft/technique/impl/AquariusAuroraExecution.java) / Technique | 100 / 60 | 158.7 | Feixe/linha e lentidão; diferenciar da Execução do Cisne |

### pisces

| Slot / técnica | Classe / base | Cosmo / recarga (s) | Dano bruto no smoke test | Ensaio individual pendente |
| --- | --- | --- | --- | --- |
| T1 — Rosas Diabólicas Reais (pisces_royal_demon_rose) | [PiscesRoyalDemonRose.java](../src/main/java/com/cosmocraft/technique/impl/PiscesRoyalDemonRose.java) / VolleyTechnique | 25 / 4 | 101.9 | Veneno e rosa distinguíveis; acerto direto e efeito após sair |
| T2 — Espinhos da Rosa (pisces_rose_thorns) | [PiscesRoseThorns.java](../src/main/java/com/cosmocraft/technique/impl/PiscesRoseThorns.java) / BuffTechnique | 30 / 18 | 4.0 | Benefício defensivo/retorno de dano sob ataque e fim |
| T3 — Rosas Piranhas (pisces_piranha_rose) | [PiscesPiranhaRose.java](../src/main/java/com/cosmocraft/technique/impl/PiscesPiranhaRose.java) / VolleyTechnique | 35 / 9 | 47.6 | Rajadas e identidade das rosas negras; alvo móvel |
| T4 — Jardim de Rosas (pisces_rose_garden) | [PiscesRoseGarden.java](../src/main/java/com/cosmocraft/technique/impl/PiscesRoseGarden.java) / Technique | 45 / 14 | 15.5 | Área e veneno persistentes; separar decoração e dano |
| T5 — Rosa Sangrenta (pisces_bloody_rose) | [PiscesBloodyRose.java](../src/main/java/com/cosmocraft/technique/impl/PiscesBloodyRose.java) / Technique | 100 / 60 | 159.2 | Dano tardio/condição de alvo e leitura da rosa branca |


## 9. Registro complementar da execução

### Resultados encerrados

| Execução | Resultado | Limite |
| --- | --- | --- |
| Build + GameTests | BUILD SUCCESSFUL em 24 s; 42/42 obrigatórios aprovados | Compilação majoritariamente up-to-date; não foi build limpo. A janela de 4,199 s reportada pelo GameTest é tempo de execução acelerado, não duração de partida |
| Cliente `newworld` | BUILD SUCCESSFUL em 3 min 58 s, seed 12345; spawn livre de blocos, viagem e respawn em chão, recuperação do vazio, contagem/reposição dos bandidos e encontros diurnos registrados | Inclui inicialização e espera no onboarding; roteiro usa intervenções. Não mediu tempo para armadura/primeiro combate natural |
| Cliente `moves`, Pégaso T1–T5 | BUILD SUCCESSFUL em 1 min 44 s; 44 capturas nas duas câmeras, incluindo preparação longa | Nível 25, alvos sem IA, invulnerabilidade e HUD oculto; não demonstra fluidez/áudio ou balanceamento |

O log do hub confirma 169 chunks solicitados, terreno pronto em 4.911 ms e construção em 316 ms. Isso não é medição de pior tick nem FPS; não usar para afirmar ausência de pausas. O código já tem carregamento assíncrono, mas mantém fallback de construção após 90 s (`AreaLoader`); o cenário `lag` existente deve testar essa condição separadamente.

### Capturas inspecionadas e preservadas

![Início: toast vanilla sobre a missão](auditoria/evidencias/inicio-hud.png)

![Meteoro em primeira pessoa: núcleo branco e hub cortado](auditoria/evidencias/meteoro-1p-hub.png)

![Meteoro em terceira pessoa: silhueta, terreno e fachada](auditoria/evidencias/meteoro-3p-hub.png)

As cinco técnicas de Pégaso foram inspecionadas em dez quadros comparativos (duas câmeras), mais um quadro de impacto do Cometa. [Folha de contato](auditoria/evidencias/pegasus-contato.png). Observações adicionais limitadas a imagens: asas de T2 distinguem o avanço na câmera externa; T4 apresenta espiral; T5 mostra criatura/constelação e grande emissão branca na câmera externa. Não conceder aprovação global pela existência dessas formas. O palco irregular interfere na análise de acerto e precisa ser repetido em plano.

Evidência histórica inspecionada separadamente: `docs/prototype/metal_bronze.png` mostra quatro armaduras com silhuetas e cores distintas e pintura de reflexo. Não serve para julgar o metal em movimento nem a aura atual. Não comparei auditivamente os sons ou aprovei os rostos novos.

### Reproduzir com a infraestrutura existente

No PowerShell, a partir da raiz do projeto, com JDK 21 no PATH:

```powershell
.\gradlew.bat build runGameTestServer --offline
$env:AUTOTEST_ONLY = 'newworld'
$env:AUTOTEST_SEED = '12345'
$env:AUTOTEST_SIZE = '1280x720'
.\gradlew.bat runClientAutotest --offline --no-configuration-cache -I docs/auditoria/evidencias/auditoria-isolada.init.gradle
```

O init script preservado define `gameDirectory=run/auditoria-20261202`. **Este cenário apaga apenas o `saves/SeedTest` dentro desse diretório** ao recriá-lo; não reutilizar o nome para jogo pessoal. O script é um adaptador de execução da auditoria, não alteração de build de produção. Não remover `-I` em ensaios com seed: sem isolamento, ClientAutoTest apaga `run/saves/SeedTest`, que já existia na máquina.

Depois de o primeiro cliente encerrar, o ensaio de Pégaso reutiliza o mundo descartável:

```powershell
Remove-Item Env:AUTOTEST_SEED -ErrorAction SilentlyContinue
$env:AUTOTEST_WORLD = 'SeedTest'
$env:AUTOTEST_ONLY = 'moves'
$env:AUTOTEST_ARMOR = 'pegasus'
.\gradlew.bat runClientAutotest --offline --no-configuration-cache -I docs/auditoria/evidencias/auditoria-isolada.init.gradle
```

Capturas completas ficam em `run/auditoria-20261202/screenshots`. Os logs completos desta sessão estão em `tools/out/auditoria-gradle.log`, `auditoria-cliente.log` e `auditoria-moves-pegasus.log`. Essas pastas são ignoradas pelo Git; por isso os trechos de resultado e hashes foram preservados em [execucao.txt](auditoria/evidencias/execucao.txt), junto com as imagens críticas e o adaptador de isolamento. Para novos cenários, preferir outro diretório datado e não sobrescrever a referência desta auditoria.

### Trabalho que permanece para a avaliação seguinte

Sessões naturais de 30 minutos e campanha até Saga; confirmação do uso da coleção pela UI; combate com alvo móvel; filmes com áudio das 100 técnicas; avaliação dos rostos, metal/aura em movimento; ensaio de acessibilidade; servidor dedicado com dois/quatro clientes; pacote instalado fora do ambiente de desenvolvimento; desempenho em hardware de referência e retenção real. São limites declarados da auditoria inicial, não tarefas de produção executadas ou aprovações presumidas.
