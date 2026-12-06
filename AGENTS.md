# COSMOCRAFT — instruções para agentes

## Leitura obrigatória

- Leia integralmente [Visão e qualidade](docs/VISAO_E_QUALIDADE.md) antes de avaliar ou propor mudanças na experiência.
- Preserve e siga as instruções existentes em [CLAUDE.md](CLAUDE.md), incluindo idioma, arquitetura, localização e validação.
- Consulte [DESIGN](docs/DESIGN.md), [ROADMAP](docs/ROADMAP.md) e [plano visual](docs/VISUAL_PLAN.md) para entender o que já existe. Itens marcados como feitos não comprovam qualidade da experiência.
- Consulte [Auditoria do Lançamento 1](docs/AUDITORIA_LANCAMENTO_1.md) para evidências, limitações, conflitos, backlog e método de avaliação.

## Escopo e precedência

A instrução atual do usuário prevalece. As diretrizes de visão e qualidade são a orientação criativa mais recente: Lançamento 1 completo até Saga, singleplayer e multiplayer privado; expansões não atrasam esse lançamento. Conflitos históricos com o DESIGN e a divulgação devem ser explicitados, sem apagar decisões anteriores silenciosamente.

A etapa somente de auditoria terminou. A ordem de trabalho atual é a [Operação Lançamento 1](docs/LANCAMENTO_1_SPEC.md)
(06/12/2026): menu cinematográfico de Hades, passe artístico das 100 técnicas existentes, gravação automatizada,
correções críticas, validação da campanha e JAR candidato. Ela autoriza implementar esses itens de forma autônoma, com
commits por etapa, sem alterar gameplay (dano, alcance, recarga, custo, durações, probabilidades, progressão) e sem
expandir escopo (nada de Poseidon, Hades jogável, Asgard, Divinas usáveis, sistemas novos). Progresso em
[RELEASE_CHECKLIST](docs/RELEASE_CHECKLIST.md) e [matriz das técnicas](docs/TECHNIQUE_MATRIX.md).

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

## Evidência e avaliação

- Distinga: observado dentro do jogo, confirmado pelo código, confirmado por teste automatizado, simulado e hipótese que precisa de validação.
- Uma captura histórica é evidência daquela imagem; não equivale a observação atual de movimento, áudio, combate ou diversão.
- Para cada problema, registre descrição, evidência, impacto, causa provável, arquivos/sistemas, proposta, esforço, prioridade, aceitação e validação in-game.
- Reutilize SelfTests, ClientAutoTest, comandos e capturas existentes antes de criar ferramentas.
- Execute testes em diretório descartável. ClientAutoTest com AUTOTEST_SEED apaga saves/SeedTest no diretório do jogo; sem seed usa CosmoTest por padrão. Nunca aponte esses cenários para saves pessoais.
- Build/GameTest aprovados comprovam apenas suas verificações. Não declare uma funcionalidade divertida, equilibrada ou visualmente aprovada sem evidência adequada.
- Priorize impacto e baixo esforço, preservando sistemas existentes. Ideias futuras são opções, não autorização de implementação.
