# COSMOCRAFT — instruções para agentes

## Leitura obrigatória

- Leia integralmente [Visão e qualidade](docs/VISAO_E_QUALIDADE.md) antes de avaliar ou propor mudanças na experiência.
- Preserve e siga as instruções existentes em [CLAUDE.md](CLAUDE.md), incluindo idioma, arquitetura, localização e validação.
- Consulte [DESIGN](docs/DESIGN.md), [ROADMAP](docs/ROADMAP.md) e [plano visual](docs/VISUAL_PLAN.md) para entender o que já existe. Itens marcados como feitos não comprovam qualidade da experiência.
- Consulte [Auditoria do Lançamento 1](docs/AUDITORIA_LANCAMENTO_1.md) para evidências, limitações, conflitos, backlog e método de avaliação.

## Escopo e precedência

A instrução atual do usuário prevalece. As diretrizes de visão e qualidade são a orientação criativa mais recente: Lançamento 1 completo até Saga, singleplayer e multiplayer privado; expansões não atrasam esse lançamento. Conflitos históricos com o DESIGN e a divulgação devem ser explicitados, sem apagar decisões anteriores silenciosamente.

Nesta primeira etapa de auditoria, altere somente documentação e artefatos de avaliação. Não modifique código de produção, balanceamento, recursos ou funcionamento do jogo sem aprovação. O fluxo autônomo de implementação/commit do CLAUDE.md não autoriza executar o backlog desta auditoria. Não avance para expansões porque o roadmap técnico parece concluído.

## Evidência e avaliação

- Distinga: observado dentro do jogo, confirmado pelo código, confirmado por teste automatizado, simulado e hipótese que precisa de validação.
- Uma captura histórica é evidência daquela imagem; não equivale a observação atual de movimento, áudio, combate ou diversão.
- Para cada problema, registre descrição, evidência, impacto, causa provável, arquivos/sistemas, proposta, esforço, prioridade, aceitação e validação in-game.
- Reutilize SelfTests, ClientAutoTest, comandos e capturas existentes antes de criar ferramentas.
- Execute testes em diretório descartável. ClientAutoTest com AUTOTEST_SEED apaga saves/SeedTest no diretório do jogo; sem seed usa CosmoTest por padrão. Nunca aponte esses cenários para saves pessoais.
- Build/GameTest aprovados comprovam apenas suas verificações. Não declare uma funcionalidade divertida, equilibrada ou visualmente aprovada sem evidência adequada.
- Priorize impacto e baixo esforço, preservando sistemas existentes. Ideias futuras são opções, não autorização de implementação.
