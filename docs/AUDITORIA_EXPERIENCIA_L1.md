# COSMOCRAFT — Segunda auditoria independente da experiência do Lançamento 1

03/12/2026, America/Sao_Paulo. Auditor: Codex. Base: `b9d3dae`, versão `1.0.0-beta.2`. Escopo: prólogo até Saga, singleplayer e multiplayer privado. **Nenhum código de produção, recurso, número de balanceamento ou funcionalidade foi alterado.**

## Parecer

As seis correções trazem avanços verificáveis, mas **não autorizam aprovar a experiência do lançamento**. O novo fluxo da coleção existe; o primeiro objetivo ficou legível no perfil novo; a promessa de servidor oficial saiu do menu; build e 43 GameTests passaram novamente. Permanecem problemas que a régua atual não captura: reconstrução potencialmente destrutiva, perda intermediária de recursos na troca de armadura, feedback de recusa fora do menu e correspondência incompleta entre espetáculo visual e acerto.

**A sessão natural de 30 minutos não foi concluída.** Executei um cliente normal, criei um mundo sem comandos e observei o nascimento. As entradas de movimento disponíveis não deslocaram o personagem, inclusive após uma tentativa de remapeamento pela interface. Interrompi a tentativa; não substituí sua progressão por teleporte, invulnerabilidade ou alteração de nível. Portanto não há resultado natural para primeira armadura, combate, evolução, técnica nova ou chefe. Os demais clientes desta auditoria são fixtures explicitamente separadas.

O próximo ciclo deve proteger o mundo e tornar a recompensa confiável, depois validar a jornada natural e o combate de Pégaso em tempo real. Novas sagas não resolvem essas lacunas.

## 1. Método, fontes e evidências

Categorias usadas: **Jogo** = observação atual no cliente, indicando fixture; **Código** = implementação examinada; **Teste** = asserção automatizada executada nesta sessão; **Histórico** = captura/log anterior, inspecionado como tal; **Simulação** = consequência calculada sem executar esse caso no jogo; **Hipótese** = interpretação ou risco que precisa de reprodução.

Fontes: `AGENTS.md`, `CLAUDE.md`, leitura integral de `VISAO_E_QUALIDADE.md`; consulta de DESIGN, ROADMAP, VISUAL_PLAN, auditoria inicial e registro de execução. O registro solicitado como `docs/EXECUCAO_BACKLOG_L1.md` está em [auditoria/EXECUCAO_BACKLOG_L1.md](auditoria/EXECUCAO_BACKLOG_L1.md). Foram examinados os seis commits, suas alterações de produção e os sistemas compartilhados relevantes: armaduras, dados/progressão, rede, terreno/builders, HUD/menu, técnicas, animações, VFX, combate, missões, SelfTests, ClientAutoTest, Gradle e CI. Isso não é uma segunda revisão linha a linha das 100 implementações nem da campanha inteira.

As notas recentes do DESIGN corrigem o escopo para Saga e preservam decisões antigas. Ainda há trechos antigos que falam em técnicas compradas com pontos, Ouro futuro e outros estágios. Nesta auditoria prevalecem visão atual, instrução do usuário e comportamento atual confirmado; não apagamos silenciosamente o histórico.

Evidências novas ficam em [auditoria/experiencia-20261203](auditoria/experiencia-20261203/). Os mundos ficam em diretórios distintos sob `run/experiencia-*-20261203`, ignorados pelo Git. O cliente natural usou `runClient`, sem `cosmocraft.autotest`; os cenários roteirizados usaram `runClientAutotest`. Nenhum cenário apontou para `run/saves` ou saves pessoais.

### Build e GameTests

Executado: `gradlew.bat build runGameTestServer --offline --no-configuration-cache -I docs/auditoria/experiencia-20261203/isolamento.init.gradle`. Resultado: **BUILD SUCCESSFUL, 43/43 obrigatórios aprovados**, 44 s de processo Gradle; oito tasks estavam up-to-date. Não foi build limpo. [Log](auditoria/experiencia-20261203/build-gametest.log).

A primeira tentativa restrita de iniciar o cliente encontrou acesso negado ao lock do cache Gradle; a repetição com acesso autorizado ao cache instalado funcionou. Não foi falha do mod. Computer Use foi usado pela skill `computer-use:computer-use`, via `@oai/sky`; menus, screenshots e F3 responderam, mas movimentação contínua não foi obtida. Não foi feito benchmark de desempenho, gravação contínua de vídeo ou avaliação auditiva.

### Cenários de cliente executados

| Ensaio separado | Resultado novo | O que comprova |
| --- | --- | --- |
| Cliente natural | Mundo criado; tentativa interrompida por controle inadequado | Chegada e layout no perfil novo; não progressão |
| `meteor` | PASS, 2 checks, 91/91 passos, 1 min 59 s de Gradle | Duas métricas específicas do cenário, sem aceite artístico |
| `moves`, Pégaso | NO_CHECKS, 0 checks, 88/88 passos, 2 min de Gradle; 44 capturas | Roteiro de captura concluído, sem asserção de qualidade |
| `collection` | PASS, 5 checks, 21/21 passos, 1 min 16 s de Gradle | Recusa fora do hub, vestir Leão, nível/maestria, peça e retorno a Pégaso |
| `hubterrain`, seed 12345 | PASS, 5 checks, **35/36 passos**, 2 min 9 s de Gradle | Cinco condições geométricas da régua existente; encerramento deixa uma ação enfileirada, ver Q02 |

Tempos acima incluem inicialização; não são duração de gameplay ou benchmark. Resultados textuais, logs e capturas estão na pasta de evidências. As folhas [Pégaso 1ª pessoa](auditoria/experiencia-20261203/pegaso-1p.png) e [3ª pessoa](auditoria/experiencia-20261203/pegaso-3p.png) preservam os 44 quadros; `w` indica preparo, `a/b/c/d` os ticks 2/6/14/24 após windup. A ordem das células segue técnica e preparo antes da execução, não necessariamente uma linha inteira por técnica. Originais permanecem em `run/experiencia-moves-20261203/screenshots`.

## 2. Etapa A — Revalidação dos seis commits

### Q01 — Coleção (`f58f2dc`): funcionalidade implementada; aceite de experiência parcial

**Código e Teste:** `WearCollected` segue pelo handler de servidor até `ArmorCollection.request`. Valida propriedade, ID, jogador vivo, armadura atual, escolha pendente, dimensão e proximidade do Santuário. Não exige OP. `requestAnywhere` é auxiliar de teste; não está exposto pelo payload de vestir. O GameTest novo passou novamente.

Nível, XP, pontos e atributos não são redefinidos pela troca; maestria e cooldown são por técnica. A técnica da nova armadura fica disponível conforme o nível. Misty adiciona Lagarto à coleção antes da escolha, preservando a conquista se o jogador mantiver a armadura anterior. Não há evidência de armadura não obtida sendo aceita pelo fluxo de rede examinado.

**Limites importantes:** o sucesso do GameTest usa `requestAnywhere`, não atravessa a regra espacial com resultado positivo. O teste de recusa fora do hub é condicional. A suposta reconexão é serialização/deserialização de `PlayerData`, sem sair do cliente ou reiniciar servidor. Não verifica XP, cada atributo, cooldown ativo e recursos com sentinelas independentes; usa total de pontos gastos e alguns estados. `copyOnDeath` e `CommonEvents.onRespawn` existem, mas morte, reconexão e sequência de trocas após morte não foram demonstradas por esse teste.

**Teste e Jogo atuais, fixture:** repeti `collection`, com Leão colocado artificialmente na coleção pelo próprio roteiro, nível 14 e invulnerabilidade. Depois da preparação, o roteiro chama os cliques do álbum; servidor recusou fora do Santuário, aceitou no hub e permitiu voltar a Pégaso, preservando Leão e maestria. Cinco checks passaram. [Resultado](auditoria/experiencia-20261203/collection-resultado.txt), [log](auditoria/experiencia-20261203/collection.log), [Leão equipado](auditoria/experiencia-20261203/collection/autotest_collection_worn_3p.png). A recusa foi inspecionada em [captura atual](auditoria/experiencia-20261203/collection/autotest_collection_refused_album.png): menu cobre boa parte do chat e o aviso vanilla ainda cobre abas. O tooltip na foto pertence à posição do mouse real, não à célula clicada pelo roteiro; não usá-lo para acusar falha de propriedade de Leão.

**Achados:** E02 descreve perda intermediária de vida/Cosmo; E03 descreve som de clique que sugere sucesso antes da resposta e recusa no chat; E04 descreve buffs de outra armadura que sobrevivem à troca. Não confundir esses casos com perda de nível ou maestria.

**Recompensa de Ouro:** há mensagem e título próprios em `HousesManager.giveCloth`, fanfarra na conclusão da Casa e montagem ao vestir. Não é correto afirmar que inexiste celebração. Entretanto, o álbum mostra retratos de constelações, sem comparação imediata do ganho de poder ou prévia do corpo equipado; a satisfação da conquista real não foi medida. Uma fixture que injeta Leão comprova uso, não o valor emocional de obtê-lo.

### Q13 — Santuário (`8acb7e6`): melhora geométrica; segurança e direção de arte não aprovadas

**Código:** platô até 46 blocos, transição até 90, preenchimento de apoios, estrada e recálculo de luz existem. A flag impede reconstrução automática do hub já existente. Isso preserva o estado antigo, mas também mantém seus problemas até uma intervenção explícita.

**Histórico inspecionado:** `depois_12345_air_nw.jpg` mostra estruturas apoiadas e uma área utilizável, mas também um grande disco gramado com borda regular, prédios isolados, pouca ligação por vegetação/decoração e uma escadaria com maciço suporte branco que domina a composição. A função dos serviços é legível pelas silhuetas; a composição ainda lembra um catálogo de instalações em torno de uma praça. É uma leitura artística daquela imagem, não uma nota global de qualidade nem observação de caminhada.

O critério de inclinação 1:1 impede saltos de dois blocos na régua; não comprova uma rota confortável para iniciantes, alternativas acessíveis, vistas bem compostas ou ambientação noturna. Iluminação de céu corrigida não equivale a iluminação cênica. A métrica mede raio 54, enquanto a intervenção chega a 90. As cinco seeds anteriores são evidência histórica; não foram repetidas todas nesta sessão.

**Teste atual, seed 12345:** PASS nas cinco verificações, com `floating=0`, `overLawn=0`, `walkSteps=0`, `roadSteps=0`, `stairHoles=0`; registrou também `darkTops=0` e 207 células de desnível íngreme. Isso não significa 207 falhas de caminho: a métrica de desnível também inclui relevo fora deles. [Resultado](auditoria/experiencia-20261203/hubterrain-resultado.txt), [log](auditoria/experiencia-20261203/hubterrain.log).

**Jogo atual, câmeras roteirizadas:** a [aérea](auditoria/experiencia-20261203/hubterrain/autotest_terrain_12345_air_nw.png) confirma a leitura de platô circular, grandes espaços gramados e escadaria maciça também nesta execução. A [vista ao nível do chão](auditoria/experiencia-20261203/hubterrain/autotest_terrain_12345_lawn_90.png) mostra campos de treino/barraca em frente a uma encosta de terra em degraus; orientação funcional e integração paisagística continuam sendo perguntas diferentes. Não caminhei esse percurso. Há pequenos objetos soltos visíveis no gramado; sua origem e duração não foram medidas, portanto não diagnostico duplicação ou vazamento de drops.

**Segurança:** E01 é mais amplo que a limitação já admitida de terra/pedra colocadas pelo jogador. `rebuild → build` refaz também escadaria e prédios com escritas incondicionais de blocos e AIR. A proteção do terreno não protege todo o comando. Não recomendar sua execução em mundo existente com a promessa de preservar qualquer construção.

### Q04 — Interface (`41267c3`): defeito inicial corrigido no caso observado; cobertura incompleta

**Jogo, perfil realmente novo, inglês, 1280×720:** o aviso de movimento ficou acima da missão; título, objetivo e distância eram simultaneamente legíveis. [Captura natural](auditoria/experiencia-20261203/inicio-natural.png). Essa é evidência independente do roteiro que adicionava um toast artificial.

**Código:** quebra de linhas e deslocamento dinâmico estão implementados. `QuestHud` se oculta em menus, mas isso não altera os toasts vanilla que podem cobrir as abas do Menu do Cavaleiro. A captura histórica da coleção já mostra essa colisão; não foi resolvida por mover somente o rastreador.

O novo cenário de coleção reproduziu essa sobreposição das abas: é agora **observação atual em fixture**, além de evidência histórica. A mensagem de sucesso também aparece sobre a faixa de ícones das técnicas quando o roteiro fecha o menu para mostrar Leão; o chat ocupa a mesma região. Isso não prova ilegibilidade durante combate natural, mas demonstra que Q04 resolveu uma colisão específica, não todo o sistema de mensagens.

Há ainda duas lacunas: `shownY` interpola pela região ocupada ao surgir novo toast; e não há limite vertical considerando a altura do painel. `checkTrackerClear` espera 40 ticks, testa limites horizontais e colisões com toasts/boss bars, mas não exige `y + altura <= altura da tela`. São riscos confirmados na lógica e casos de reprodução pendentes, não recidiva comprovada no primeiro spawn observado.

O HUD de combate ainda precisa de prova de leitura durante esquiva, dano, título de ultimate e avisos inimigos. Os ícones têm identidade, porém muita informação de nível, pontos, missão, alimento, recarga e teclas compete pelo quadro. As imagens de fixture sustentam essa disputa visual; não medem carga cognitiva de um iniciante.

### Q14 — Meteoro (`ea14426`): melhora local; aprovação artística pendente

**Código:** a alteração mantém dano, custo, contagem e áudio do servidor. Diminui o núcleo branco do estilo METEOR e altera os streaks/cabeças da camada decorativa. Também afeta outras técnicas e inimigos que reutilizam METEOR; a revalidação não pode se limitar a Pégaso.

**Teste atual:** cenário `meteor`, seed 12345, duas câmeras, palco plano e hub, alvos com IA, 12 usos roteirizados; **PASS, 2 checks, 91/91 passos**. O jogador está invulnerável, em nível 25, com recursos/recargas repostos. [Resultado](auditoria/experiencia-20261203/meteor-resultado.txt), [log](auditoria/experiencia-20261203/meteor.log), [quadros do palco plano](auditoria/experiencia-20261203/meteoro-contato.png).

**Jogo/quadros atuais:** na primeira pessoa é possível distinguir o zumbi próximo e os alvos mais afastados em alguns quadros; ainda há emissão intensa ao redor da mira. Na terceira pessoa o brilho e o corpo do próprio jogador continuam disputando o alvo central. A mudança não demonstrou solução equivalente nas duas câmeras. As imagens históricas lado a lado mostram redução local de saturação; não reexecutei o código anterior.

Não uso porcentagem de branco como aceite artístico. Os dois checks não medem alvo reconhecível, pose, correspondência de impacto, repetição agradável, áudio ou fidelidade. O cenário só fotografa ticks 3/5/8 depois do preparo; não cobre por si a sequência inteira, preparação e recuperação. Detalhamento na Etapa D e E06.

### Q02 — Contratos (`c806dec`): avanço real; título do commit promete mais que a cobertura

**Código e Teste:** 100 entradas explícitas de contrato, validação por função, proteção contra dano solar do dummy, captura de falhas de roteiro, veredito e GameTests na CI estão presentes. Os 43 testes passaram nesta execução. O log histórico de neutralização mostra nove contratos reprovados, além de cinco testes correlatos; é evidência útil de que desligar completamente aqueles efeitos foi detectado. Não repeti a mutação em produção.

Os testes ainda podem passar com comportamento incorreto. Exemplos verificáveis pela leitura dos predicados:

| Técnica/contrato | Alteração incorreta que a asserção não distingue | Extensão pequena e útil |
| --- | --- | --- |
| Meteoro — DAMAGE | Uma rajada perder quase todos os acertos, mantendo ≥1 de dano | Faixa de dano, número de acertos e distâncias mínima/média; controle de aleatoriedade |
| Rolling Crash — DAMAGE | Causar dano sem agarrar, elevar ou arremessar | Medir posições relativas, subida e evento de aterrissagem, com teto/desnível |
| Cosmo Ardente — EMPOWER | Multiplicador 1,02 em vez de 1,4; duração/velocidade ausentes | Valor esperado, duração/expiração e atributo de ataque |
| Outra Dimensão — CONTROL | Prender, mas remover dano e transporte | Verificar altura/destino e saída segura, além do controle |
| Rostos dos Mortos — DAMAGE | Drenar sem curar o usuário ferido | Vida antes/depois com alvo válido e sem alvo |
| Antares — DAMAGE | Dano constante sem relação com marcas | Comparar 0, poucas e 14 marcas; consumo/limpeza |
| Defesas — BLOCK_PROJECTILE | Cancelar evento sem devolver o projétil quando a técnica promete reflexão | Distinguir parar de refletir, direção/dono e dano de retorno |
| Controles — CONTROL | Apenas fraqueza breve satisfazer uma prisão prometida | Tipo e duração por função específica, não qualquer debuff |
| Movimento — MOVE | Deslocar através de parede | Usar colisão real; a sonda atual emula movimento com `setPos` |

Esses são **contraexemplos por análise de código**, não mutações executadas nem afirmação de que todas essas técnicas estão quebradas. `cast` só exige algum cooldown no futuro; não comprova custo, recarga exata, rejeição por recurso insuficiente ou ausência de uso durante cooldown. `TURN` verifica alvo diferente do jogador, sem demonstrar a duração ou agressão ao alvo esperado. A passiva da Fênix continua no teste próprio.

O veredito `NO_CHECKS` é corretamente distinto de PASS, mas o Gradle aceita ambos; uma task verde de `moves` é captura concluída, não comportamento aprovado. Evitar reescrever o sistema: acrescentar verificações específicas a `ContractProbe` e aos testes próprios, começando por Pégaso. O ajuste de posição de Áries está no código de produção deste commit e merece teste com cliente real e obstáculos; FakePlayer não valida sozinho essa mudança.

**Lacuna reproduzida nesta execução:** `hubterrain` gravou PASS com `steps=35/36`. A sequência contém `add(5, () -> hideHud(false))`; `hideHud` enfileira uma ação com `add`, em vez de aplicá-la imediatamente. Assim a restauração do HUD fica depois do `finish` já existente. `finish` marca `completed=true` sem exigir esgotar a fila; o jogo encerra antes dessa última ação. As cinco asserções geométricas aconteceram e não são anuladas por isso. Entretanto, o veredito não garante executar todos os passos: um caso concreto contraria essa interpretação de PASS. Corrigir agendamento/restauração e exigir uma condição coerente de conclusão, distinguindo ações opcionais. Não declarar qualquer passo omitido como aceitável apenas porque neste exemplo é restauração visual.

### Q03 — Visão (`302abfa`): alinhamento textual confirmado

**Jogo atual, inglês:** menu descreve campanha até as 12 Casas e jogo solo/com amigos. **Código/diff:** traduções PT/EN, configuração, páginas e guia de publicação foram alinhados; notas históricas preservadas. Não houve publicação nesta sessão. Não repeti migração de configuração antiga, PT no cliente ou links de apoio preenchidos; esses resultados continuam sendo do executor anterior.

A promessa de campanha completa indica escopo; não é certificação independente de que toda ela já tenha qualidade de lançamento. O menu usa fundo e logo próprios, mas mantém splash aleatório vanilla (observei “Leveraging synergy!” e “Yay, puppies for everyone!”), que quebra a solenidade proposta. É oportunidade pequena de direção de arte, não falha funcional impeditiva.

## 3. Etapa B — Linha do tempo da tentativa natural

Perfil novo, mundo `Auditoria Natural L1`, geração normal, Sobrevivência/Normal, **Allow Commands OFF**. Não houve comandos administrativos, fixtures, nível artificial, reposição de Cosmo ou intervenção no save para progredir. A escolha padrão de Sobrevivência é parte do fluxo observado de criação; não comprova validação em Aventura.

| Marco | Horário de São Paulo | Tempo desde clique Criar | Evidência/limite |
| --- | --- | --- | --- |
| Clique em Criar Novo Mundo | 12:42:52,586 | 00:00 | Registro de Computer Use |
| Confirmação de recursos experimentais | 12:43:06,773 | 00:14,187 | Tela vanilla; aceitação de mundo descartável |
| Entrada do jogador no log | 12:43:20 | ~00:27 | Log; não é tempo exato do primeiro controle disponível |
| Primeiro cenário observado | 12:43:25,823 | 00:33,237 | Praça, guarda, moradores, missão a 10 m |
| Primeira captura preservada | 12:43:32 | ~00:39 | F2; missão abaixo do toast |
| Falha de deslocamento confirmada e tentativa interrompida | 12:44:47,680 | 01:55,094 | F3: posição ainda −364,500 / 68 / −159,500; guarda a 10 m |
| Primeiro diálogo | Não alcançado | Não medido | Não houve aproximação adequada |
| Primeira armadura | Não alcançada | Não medido | Não substituir por resultado da fixture |
| Primeiro combate | Não alcançado | Não medido | Idem |
| Primeira evolução | Não alcançada | Não medido | Idem |
| Primeira técnica nova | Não alcançada | Não medido | Idem |
| Primeiro desafio significativo | Não alcançado | Não medido | Idem |
| Primeiro chefe | Não alcançado | Não medido | Idem |
| Próximo objetivo imediato | Visível no primeiro quadro | 00:33,237 | Falar com guarda; compreensão humana não medida |
| Próximo grande objetivo | Não avaliado | Não medido | Menu menciona 12 Casas; isso não prova motivação de campanha |

Foram tentados W/w (incluindo 35 toques sequenciais e 12 com W), depois remapeamento normal para Up e 35 toques. F3 confirmou ausência de deslocamento. F2, Escape e cliques em menus funcionaram. A API documentada oferece toques e drag, mas não um controle de tecla sustentada para este ensaio; não foi obtido controle adequado de locomoção/câmera/combate. A tentativa de remapeamento gerou uma identificação inválida de tecla no perfil descartável; o cenário `meteor` herdou esse texto de tutorial, que é **artefato da automação**, não defeito de tradução original. Nos cenários seguintes o forward foi restaurado para W.

O período após o primeiro quadro contém diagnóstico do controle e menus pausados. **Não é tédio observado do jogo nem sessão de 30 minutos.** Sem deslocamento válido não é possível concluir nada sobre grind, duração de viagem, repetição de encontros ou ritmo real. O tempo de geração inclui a interação com a tela experimental e os intervalos entre observações; não é benchmark de carregamento.

### O que a primeira cena permite avaliar

**Jogo:** o jogador nasceu em pé numa praça construída, olhando para o guarda e seu marcador. Há moradores andando e mudando de posição, flores, casas, barracas, fumaça e animais no enquadramento. Rodório não parece um spawn vazio nessa vista. O próximo passo imediato está escrito e indicado espacialmente.

**Leitura artística limitada à vista:** branco, telha, azul e vegetação formam uma paleta reconhecível; altura e ocupação das fachadas variam. A estátua dourada e o feixe funcionam como marcos. O chat de boas-vindas ocupa uma grande faixa inferior enquanto HUD, toast e missão já pedem atenção. Após o fade do chat, a leitura fica mais limpa. Não avaliei interiores, ciclo noturno, conversas ou exploração livre.

### Como fechar a prioridade criativa

Uma sessão humana contínua de 30 minutos deve retomar a mesma intenção, em outro mundo novo e sem coaching. Registrar vídeo com áudio, horário, pausas, XP em poções usado/guardado, mortes, tempo andando, esperando e repetindo a mesma ação. Pedir ao participante que explique o próximo objetivo após armadura, treino e torneio. Não inferir tempos a partir de scripts `pace`, `act1` ou comandos. Repetir depois com perfis de Bronze de ataque/controle e sorteios naturais de Prata/Ouro; não forçar esses resultados na sessão de descoberta.

## 4. Etapa C — Arte, diversão e oportunidades além de bugs

Sem notas numéricas: não houve experiência suficiente para pontuar diversão, áudio, animação contínua ou fidelidade global.

| Dimensão | Evidência disponível | Avaliação e próxima decisão |
| --- | --- | --- |
| Mundo vivo | Moradores se deslocam na cena natural; rotinas e falas por papel no código | Boa base local. Falta observar se ações e falas criam relações memoráveis após sair da praça |
| Personalidade | Nomes, papéis, diálogos e secundárias existem | Não substituir conversa por contagem de NPCs. Testar se alguém lembra um morador e sua necessidade |
| Estruturas | Vista natural de Rodório; aéreas históricas do hub | Vila tem contexto cotidiano; hub ainda pede costura entre volumes, bordas e caminhos |
| Identidade de UI | Noite estrelada, greca, dourado, retratos de constelação | Vocabulário visual consistente. Priorizar objetivo e resposta da ação; reduzir concorrência de painéis |
| Cosmo impressionante | Quadros do Meteoro e sequência roteirizada de Pégaso | Formas grandes existem; escala e brilho sozinhos não comprovam impacto. Preservar silhueta do inimigo |
| Recompensa e expectativa | Títulos de Ouro, coleção, modelos e bônus de tier | Demonstrar mudança no corpo/uso e próximo desejo; observar conquista real antes de redesenhar celebração |
| Curiosidade de progressão | Técnicas 1/5/10/15/25, campanha, mapa e coleção | Ver se o jogador entende a próxima técnica e por que a quer; não aumentar grind para gerar expectativa |
| Espontaneidade | Animais/moradores e encontros existentes | Interação casual foi vista, combate emergente não. Não declarar mundo sistêmico rico só por haver spawns |
| Exploração fora da campanha | Vila, secundárias, serviços e conteúdo repetível no código | Medir desvios voluntários; aproveitar locais atuais antes de criar eventos ou mapas novos |
| Quem nunca viu o anime | Objetivo “falar com guarda” claro na primeira vista | Falta descobrir se entende Atena, Cosmo e o conflito sem conhecimento externo |

Oportunidades pequenas para testar: mostrar uma utilidade concreta da próxima técnica no contexto do combate; fazer o retorno a um morador reconhecer uma ação já feita; conduzir a primeira vista do Santuário por enquadramento do caminho; no álbum, ligar “obtida” a “posso usar aqui” com estado visível e prévia. São propostas condicionadas, não implementação autorizada. Nenhuma requer nova saga, torre, companheiro ou sistema de eventos.

## 5. Etapa D — Pégaso como referência de qualidade

### Kit, recursos e decisões

Valores do código padrão, sem atributos/equipamentos/maestria extra; dano é base por aplicação, não dano final garantido. Ticks convertidos supondo 20 TPS; não são medição da animação percebida.

| Técnica | Preparo; custo; recarga | Função e identidade existentes | O que falta para referência de excelência |
| --- | --- | --- | --- |
| T1 Meteoro | 8 ticks (0,4 s); 15; 3 s | 15 emissões × 2 projéteis, velocidade 2,2; dano base 1,63 por acerto; rajada/punhos e constelação | Alvo rastreável, mão e mira coerentes, impacto verdadeiro distinguível dos brilhos decorativos; uso repetido com som e alvo móvel |
| T2 Investida | 5 ticks (0,25 s); 20; 6 s | 6 ticks a velocidade 1,7, dano base 7 uma vez por alvo; janela de proteção; asas/penas, aproximação e saída | Colisão real em porta, muro, escada e borda; distância previsível, controle da recuperação e leitura de perigo durante avanço |
| T3 Cometa | 14 ticks (0,7 s); 35; 10 s | Projétil lento (0,9), explosão raio 4 com queda de dano, base 14; esfera/cauda/anéis | Acerto e área visível coerentes em alvo que se desloca e com cobertura; distinguir erro de mira de falha de efeito |
| T4 Rolling Crash | 4 ticks (0,2 s); 40; 16 s | Busca até 5 blocos, eleva por 12 ticks e dá dano base 18 após mais 5; espiral e queda | Agarrão, subida, contato com chão e dano na mesma história visual; comportamento seguro em teto baixo, escada e boss |
| T5 Cosmo Ardente | 14 ticks (0,7 s); 80; 60 s | Buff de 200 ticks (10 s), dano ×1,4, Haste III e velocidade II; cavalo/constelação/chamas | Janela ativa e fim legíveis, bom momento de uso, benefício em combate real e visão preservada durante os 10 s |

### Leitura das cinco técnicas nos quadros atuais

Evidência **Jogo, fixture `moves`**: nível 25, invulnerabilidade, alvos sem IA, HUD oculto e recursos/recargas repostos entre usos. Não usar esta sequência como ensaio de tomada de decisão ou balanceamento.

- **T1:** a rajada deixa rastro azul e pontos luminosos; nas duas câmeras o pico ainda concentra branco perto da direção do alvo. O último quadro mostra dissipação mais discreta. O zumbi próximo não pode ser considerado sempre rastreável só porque reaparece ao final.
- **T2:** asas brancas abertas e penas dão identidade clara em terceira pessoa. O avanço muda muito o enquadramento entre quadros; em um deles um NPC próximo ocupa boa parte da câmera externa. Isso pede ensaio de obstáculos/câmera, sem concluir colisão defeituosa a partir da foto.
- **T3:** esfera/anel, deslocamento e explosão deixam a técnica distinguível da rajada. O preparo e a cauda existem nos quadros; o clarão externo perto do corpo ainda disputa a silhueta. Fotografias não confirmam se a explosão parece pesada ao ouvir/jogar.
- **T4:** a mudança de altura, espiral e proximidade do alvo são visíveis; na vista externa de impacto há um clarão amplo sobre o jogador. A primeira pessoa sobe com o agarrão e perde a referência horizontal do solo. Confirmar em vídeo conforto, aterrissagem e leitura do contato, especialmente com teto.
- **T5:** o cavalo alado/constelação cria um marco grande e diferente dos disparos. Na câmera externa, a emissão ao redor do corpo cobre grande parte da própria armadura nos quadros de execução. A primeira pessoa mantém mais do chão/ambiente visível, com a figura acima. Falta observar o restante dos dez segundos e a expiração com HUD: o roteiro termina as fotos muito antes disso.

Há material visual suficiente para uma sessão de direção artística concreta; não há evidência para carimbar as cinco como referência final. A melhoria deve preservar essas assinaturas e reduzir competição entre personagem, alvo, perigo e espetáculo.

**Verificação importante:** `DIG_SPEED` não é prova de que o bônus de ataque esteja errado. O fonte local do Minecraft 1.21.1 confirma que Haste modifica `ATTACK_SPEED` em 0,1 por nível; amplifier 2 fornece três níveis. Portanto não registro “T5 só acelera mineração” como bug. O contrato EMPOWER, porém, não verifica essa parte válida da implementação nem sua duração.

**Simulação de orçamento:** Bronze padrão equipado tem 120 Cosmo, regen de 3/s andando e 6/s parado. T5 deixa 40 antes da regeneração; T1+T2+T3+T4 custam 110. É uma escolha de janela/recursos, não prova de que o combo é inviável. Repetir T1 a cada 3 s custa 5/s, acima da regen andando e abaixo da parada: investigar incentivo a ficar imóvel e repetir a técnica. Não diagnosticar “combate tedioso” sem jogar.

Movimentos universais usam Fôlego: dash/salto e, por nível, esquiva, guarda e outras respostas. O kit não precisa receber outra técnica para ter mobilidade. Validar o aprendizado dessas respostas e seu encaixe com a T2; não equiparar avanço ofensivo e esquiva apenas porque ambos deslocam.

### Meteoro: sequência completa, análise por camada

| Camada | O que está sustentado | Juízo e limite |
| --- | --- | --- |
| Preparação | `Technique.prepare`/VFX, som de carga e pose; windup de 8 ticks | Existe antecipação técnica; o cenário meteor não fotografa essa janela. Leitura e ritmo ainda pendentes |
| Pose | `TechniquePoses` usa BARRAGE, alterna os braços e oscila o tronco; duração 26 ticks | Vocabulário de rajada existe; precisa de filme para julgar fluidez, pés e recuperação, especialmente em movimento |
| Punhos de luz | Script cria 42 streaks; FIST em parte deles quando a câmera é externa | Terceira pessoa tem punhos explícitos; primeira pessoa omite essas malhas. Reconhecimento sem nome na tela precisa de avaliação |
| Trajetória | Servidor lança 30 projéteis em disco; efeito cliente usa 42 objetos, velocidade 1,6 e, em 1ª pessoa, anel deslocado à frente | Camadas não são a mesma trajetória física. A alteração Q14 acentua a diferença disco/anel. E06 propõe verificar correspondência sem eliminar volume |
| Contato | Projétil real e tratamento point-blank chamam dano/impacto do servidor | Teste point-blank passou; não prova todas as distâncias, perseguição ou paredes |
| Impacto | `Combat.hit` emite efeito/som no dano; script também emite estrela/esfera quando expira objeto decorativo | Efeito no fim da vida pode parecer acerto no vazio. Não tratar toda explosão visual como confirmação de dano |
| Recuperação | Pose mistura saída; rajada agendada termina independentemente do cooldown | Não há vídeo com entradas repetidas para avaliar resposta, cansaço sonoro ou cancelamento. Testar 10 usos contínuos sem refill |

**Fidelidade:** rajada azul, alternância de socos, punhos e constelação são sinais compatíveis com a intenção documentada para Pégaso. Não fiz comparação quadro a quadro com material do anime; fidelidade artística plena não foi concedida. **Poder percebido e prazer de repetição:** sem aprovação; exigem movimento e áudio. **Visão do inimigo:** há evidência parcial favorável em 1ª pessoa e preocupação persistente em 3ª. **Sincronismo:** chamadas corretas existem, mas as camadas decorativas independentes exigem revisão; não escutei o resultado.

### Relação com inimigos e padrão proposto

Contra Mu, a rajada frontal encontra parede que reflete dano: a T2 pode servir para reposicionar, mas a decisão só funciona se parede, aviso e alvo continuarem legíveis. Contra Aldebaran, espera de abertura e flanqueamento devem valer mais que segurar T1 de frente. Contra Camus, ficar parado para regenerar contradiz o perigo de congelamento, oferecendo uma decisão potencialmente boa. Contra Shaka/Saga, preservar pistas e perigos é prioritário sobre o próprio brilho. Essas relações vêm do código de `GoldSaints`, não de vitórias naturais nesta sessão.

Padrão de aceite proposto: filmar T1–T5 com HUD em primeira/terceira pessoa, alvo móvel, grupo, boss e obstáculos; mostrar erro e acerto, preparo, execução, contato e recuperação; conferir dano/áudio no mesmo evento e opções LOW/HIGH, tremor/clarão desligados. Registrar recursos, distâncias, repetição e decisão do jogador. Jogador novo deve reconhecer o acerto e explicar quando prefere cada técnica. **Aplicar esse método às outras 19 armaduras posteriormente; as demais 95 técnicas não estão visualmente aprovadas.**

## 6. Backlog priorizado e recomendações concretas

Esforço estimado para um desenvolvedor familiarizado: P = até 1 dia, M = 1–3 dias, G = 3–6 dias; incluem validação focal, não campanha inteira. P1 = resolver/validar antes de aprovar lançamento; P2 = polimento ou hipótese sem defeito grave reproduzido. Não há P0 de corrupção de save reproduzida. A ordem abaixo considera impacto e esforço, sem autorização implícita de implementar.

### E01 — Reconstrução não garante preservação de construções (P1, P–M)

- **Descrição/evidência:** Código. `ModCommands` exige permissão 2, mas chama `SanctuaryHub.rebuild` diretamente, sem prévia ou confirmação. `build` executa builders que usam `setBlock` incondicional. Exemplo: `stairway` limpa cinco blocos acima de cada degrau e o volume da Casa do topo. A heurística `Terrain` também não distingue pedra/terra/toras colocadas pelo jogador de geração natural. Parte é risco preexistente do builder; a nova classificação não torna o comando seguro globalmente.
- **Impacto/causa:** perda de intervenções locais e de blocos com conteúdo; inferência de segurança baseada apenas no recorte do terreno.
- **Arquivos:** `world/SanctuaryHub.java` (`rebuild`, `build`, `stairway`, `set`), `world/Terrain.java`, `core/ModCommands.java`; afirmação de preservação no relatório anterior.
- **Proposta:** primeiro corrigir a descrição de segurança; depois preparar prévia de região/conflitos e opt-in explícito para reconstrução, ou restringir a migração às áreas cuja propriedade o mod conhece. Não ampliar silenciosamente o recorte de mundo.
- **Aceitação:** reconstrução informa escopo e não apaga construção/contêiner fora da substituição explicitamente aceita; reinício sem comando não migra hub antigo inesperadamente.
- **Validação in-game:** clone descartável, com baú com itens e blocos artificiais sobre um degrau (`centro + 18,4,0`), na rampa e nos prédios; executar reconstrução e comparar blocos/inventários antes/depois. Não executado nesta auditoria.

### E02 — Troca pode gastar vida e Cosmo ao passar pelo estado sem armadura (P1, P)

- **Descrição/evidência:** Código + simulação. `switchArmor` chama `unequip(false)`, que aplica modificadores e limita vida/Cosmo ao máximo sem armadura, antes de equipar a próxima. Com defaults e sem pontos: Bronze cheio 24/120 passa por máximo 20/100; duas armaduras de Ouro passam por 20/100 entre máximos 34/240. Valores finais podem regenerar depois, mas a perda intermediária já ocorreu. Não é reset de atributos.
- **Impacto/causa:** experimentar coleção penaliza o jogador sem aviso; reutilização de uma troca em duas fases com clamp em ambas.
- **Arquivos:** `armor/ArmorCollection.java`, `armor/ArmorManager.java`, `player/PlayerProgress.java`.
- **Proposta:** calcular a transição entre estados finais em uma operação; definir conservação absoluta ou proporcional sem criar cura/refill por alternância. Não simplesmente restaurar ao máximo a cada troca.
- **Aceitação:** troca entre tiers iguais não reduz recursos; tier diferente segue regra explícita; alternar repetidamente não gera vida/Cosmo.
- **Validação in-game:** vida/Cosmo cheios e parciais, Bronze↔Bronze, Ouro↔Ouro e Bronze↔Ouro; medir imediatamente antes/depois, com regen considerada; reconectar e morrer após alternar.

### E03 — Ação da coleção responde fora do contexto visual (P1, P)

- **Descrição/evidência:** Código e Jogo atual em fixture. Clique solicita som de equipar imediatamente, mesmo antes da aceitação do servidor; recusa/sucesso chegam no chat enquanto o menu continua aberto. Toast vanilla cobre abas na captura atual da coleção, pois Q04 só move `QuestHud`. O som foi confirmado pela chamada de código, não ouvido nesta auditoria.
- **Impacto/causa:** ação aparentemente aceita pode falhar sem razão clara; comunicação dividida entre tela ativa e chat.
- **Arquivos:** `client/screen/KnightMenuScreen.java`, `armor/ArmorCollection.java`, integração de toasts/menu.
- **Proposta:** estado de pedido e resposta visível no álbum, motivo de indisponibilidade, som de sucesso após confirmação; acomodar toast nas telas mais afetadas sem esconder aviso útil.
- **Aceitação:** jogador identifica em até uma tentativa se vestiu, onde pode trocar e por que houve recusa; abas e ação visíveis no perfil novo.
- **Validação in-game:** cliente sem OP dentro/fora do Santuário e com escolha pendente, PT/EN; observar sem explicar o funcionamento; testar latência e cliques repetidos.

### E04 — Buffs de outra armadura continuam após trocar (P1 de investigação, P–M)

- **Descrição/evidência:** Código. A troca mantém `data.buffs` e efeitos ativos; `BuffTechnique` verifica vida/tempo, não a armadura de origem. `buffDamageMultiplier` multiplica buffs distintos. **Hipótese de exploit:** encadear benefícios de várias armaduras na borda do hub e sair com combinação que um kit isolado não teria. Não reproduzido em combate nesta sessão; pode requerer uma regra de design, não remoção cega de todo estado.
- **Impacto/causa:** possível vantagem cumulativa e identidade de kit diluída; nova troca reutiliza estados globais sem política de persistência.
- **Arquivos:** `ArmorCollection`, `ArmorManager`, `TechniqueManager`, `BuffTechnique`, `PlayerData`, efeitos individuais.
- **Proposta:** definir quais buffs pertencem à armadura e como expiram ao trocar; manter cooldown/maestria e distinguir efeitos recebidos de aliados.
- **Aceitação:** resultado consistente e documentado; nenhuma combinação não intencional por troca rápida, nem limpeza de buff legítimo recebido de outro jogador.
- **Validação in-game:** Leão/Fênix/Dragão e defesas, troca antes/durante/depois do cast, saída do raio, morte e relog; medir multiplicador e duração, sem conceder progressão natural à fixture.

### E05 — Contratos aprovam funções parciais (P1, M)

- **Descrição/evidência:** Código e testes atuais aprovados, contraexemplos na seção Q02; também **Teste reproduzido: hubterrain PASS com 35/36 passos**, por restauração de HUD acrescentada depois do encerramento. Dano mínimo, qualquer controle e movimento emulado cobrem presença básica; não a promessa inteira.
- **Impacto/causa:** regressões de utilidade, custo e acerto continuam verdes; contratos por categoria muito amplos.
- **Arquivos:** `core/TechniqueContracts.java`, `core/SelfTests.java`, `ClientAutoTest`, `build.gradle`.
- **Proposta:** corrigir o agendamento/conclusão do caso 35/36 e ampliar os cinco contratos de Pégaso e quatro exemplos de função composta; incluir testes negativos de custo/cooldown e um caso com parede. Manter infraestrutura e distinguir NO_CHECKS na comunicação de resultado.
- **Aceitação:** passos obrigatórios restantes impedem PASS; remover agarrão da T4, reduzir buff fora da tolerância, remover cura/destino e atravessar parede fazem o teste correto falhar; casos válidos continuam aprovados.
- **Validação in-game:** reproduzir cada efeito com HUD e estado inicial anotado; registrar mutações somente em cópia descartável de avaliação e nunca distribuir esse artefato.

### E06 — Clarão decorativo não identifica necessariamente um acerto (P1, M)

- **Descrição/evidência:** Código. Meteoro tem camada física e decorativa independentes; `FxObjects` movimenta até expirar, e o script gera `starBurst`/esfera em `onDeath` de parte dos streaks. Em 1ª pessoa a saída decorativa ainda difere da física. **Hipótese perceptiva:** parecer acertar quando o inimigo não tomou dano, ou continuar voando após contato.
- **Impacto/causa:** enfraquece precisão e impacto, apesar de screenshot chamativa; espetáculo e confirmação de dano compartilham sinais.
- **Arquivos:** `PegasusMeteor`, `VolleyTechnique`, `ObjectScripts`, `FxObjects`, `CosmoProjectile`, `Combat`.
- **Proposta:** preservar punhos/volume e separar rastro dissipando de impacto confirmado; aproximar tempos, direção e origem das camadas. Não reduzir tudo a percentual de branco.
- **Aceitação:** observador identifica acerto/erro sem olhar número de dano; impacto principal acompanha o contato real nas duas câmeras.
- **Validação in-game:** dez usos com alvo móvel e sem alvo, parede próxima e alvo colado, vídeo com áudio e HUD; repetir METEOR nos inimigos/Águia afetados pelo renderer compartilhado.

### E07 — Layout mede posição estável e não a jornada do painel (P2, P–M)

- **Descrição/evidência:** Código. Movimento interpolado atravessa regiões antes ocupadas; ausência de clamp vertical e de asserção inferior; menus não entram na régua do rastreador.
- **Impacto/causa:** possível encobrimento temporário ou texto fora da tela em UI grande; teste de captura tardia.
- **Arquivos:** `QuestHud.trackerY`, `ClientAutoTest.checkTrackerClear`, menus e HUD.
- **Proposta:** validar surgimento/saída quadro a quadro, altura integral do painel e mais de dois avisos; acomodar colisões antes de animar.
- **Aceitação:** nenhuma informação essencial fica sobreposta/cortada durante transições, em PT/EN e escalas suportadas.
- **Validação in-game:** toast que aparece no meio de combate, objetivo longo, boss bar, título de ultimate e abertura do álbum; foto não substitui filme da transição.

### E08 — Hub apoiado ainda precisa de composição e passeio (P2, M–G)

- **Descrição/evidência:** Jogo atual em fixture, Histórico e Código. Platô/encosta regular e volumes separados, escadaria massiva; testes só atestam condições geométricas. Segurança E01 deve vir antes de reconstruir mundos para polimento.
- **Impacto/causa:** primeira chegada pode parecer seleção de serviços em palco, em vez de lugar habitado; otimização por régua de relevo.
- **Arquivos:** `SanctuaryHub`, `SanctuaryDecor`, caminhos e builders existentes.
- **Proposta:** preservar prédios e reorganizar a ligação visual com canteiros, bordas, ritmo de postes, respiros e vistas; começar por uma rota estátua→Mestre→treino→Casas. Revisar o suporte branco da escadaria sem redesenhar todo o mapa.
- **Aceitação:** jogador percorre os serviços sem salto obrigatório e identifica o marco das Casas; cenas de chegada, retorno e noite têm foco claro e perigos/caminhos legíveis.
- **Validação in-game:** caminhada real em pelo menos seed plana e montanhosa, dia/noite, sem voo; fotos ao nível dos olhos e relato de orientação.

### E09 — Ritmo e vontade de continuar ainda sem prova (P1 de avaliação, M)

- **Descrição/evidência:** tentativa natural interrompida por controle; scripts usam fixtures. T1 disponível por vários níveis e recompensas/poções não provam ritmo agradável.
- **Impacto/causa:** risco central de retenção continua aberto; marcos acelerados substituíram observação de descoberta.
- **Arquivos/sistemas:** sessão de pesquisa; `Quests`, poções, progressão, encontros, tutorial e rotas apenas se o ensaio demonstrar problema.
- **Proposta:** executar as sessões naturais descritas na Etapa B; corrigir instrução/recompensa existente conforme causa observada antes de criar conteúdo.
- **Aceitação:** linha do tempo completa, períodos de espera/repetição identificados, jogador explica próximo objetivo e escolhe continuar sem instrução externa. Não prometer percentuais de retenção a partir de poucas sessões.
- **Validação in-game:** 30 minutos contínuos com áudio, sem OP, seguidos de campanha solo até Saga e comparação com grupo privado.

### E10 — Recompensa pode comunicar melhor a fantasia de coleção (P2, P–M)

- **Descrição/evidência:** Código/Histórico. Ouro tem título e uso real, mas álbum não demonstra imediatamente visual no corpo e utilidade da conquista; satisfação ainda é hipótese.
- **Impacto/causa:** prêmio pode soar como mais uma célula; interface prioriza inventário da coleção sobre antecipação de uso.
- **Arquivos:** álbum, fluxo de conquista e montagem existentes.
- **Proposta:** testar primeiro prévia e informação breve de disponibilidade/utilidade, usando modelos atuais; preservar celebração existente e evitar texto longo ou cerimônia obrigatória em toda troca.
- **Aceitação:** jogador reconhece a conquista, encontra como vestir e descreve uma razão para testá-la; ainda consegue trocar rapidamente depois.
- **Validação in-game:** drop real de Ouro e retorno ao hub, com jogador sem conhecimento do fluxo; fixture só para testar UI separadamente.

### Sequência recomendada do próximo ciclo

1. Corrigir a alegação de segurança e reproduzir E01 em clone; reproduzir E02 e fechar a política de troca/buffs (E04).
2. Ajustar a resposta contextual do álbum (E03) e adicionar os contratos focais de Pégaso (E05).
3. Validar sessão natural de 30 min com controle humano adequado (E09), sem mascarar progresso por fixture.
4. Fazer sessão de direção de combate com vídeo/áudio das cinco técnicas, duas câmeras e inimigos reais; resolver E06 e achados de timing/recuperação.
5. Polir um percurso do Santuário (E08) e transições do HUD (E07); avaliar Ouro real antes de investir em nova celebração (E10).

Esse ciclo reaproveita todos os sistemas centrais. As estimativas não incluem campanha completa de várias horas, servidor dedicado com 2/4 clientes ou produção de arte final.

## 7. Limitações e aceite humano ainda necessário

- Sessão natural: somente chegada observada; os 30 minutos e todos os marcos seguintes continuam pendentes. A ferramenta limitou o controle; isso não é bug de movimento do mod comprovado.
- Coleção: sem conquista real de Ouro, morte/reconexão ponta a ponta ou abuso reproduzido; persistência em dados e UI roteirizada não bastam para esse aceite.
- Santuário: sem passeio natural ou iluminação noturna julgada nesta sessão; imagens anteriores são históricas. Reconstrução em mundo com alterações do usuário ainda precisa do ensaio destrutivo exclusivamente em clone.
- Pégaso: quadros roteirizados e análise de código não aprovam fluidez contínua, timbre, mixagem, sincronismo percebido ou diversão repetida. Sem vídeo representativo preservado; não houve captura de áudio utilizável para avaliação.
- Sem validação visual das outras 95 técnicas, quatro jogadores, desempenho de referência, acessibilidade completa, pacote distribuído ou campanha natural até Saga.
- As propostas acima não são autorização para código, balanceamento, expansão, publicação ou reconstrução de saves existentes.

O aceite humano deve decidir se há vontade de continuar após o treino, se o Meteoro é reconhecível e agradável após dez usos, se cada técnica oferece uma decisão útil, se Ouro é uma conquista desejada e se Saga conclui satisfatoriamente a campanha. Nenhum desses resultados pode ser deduzido de 43 testes verdes.
