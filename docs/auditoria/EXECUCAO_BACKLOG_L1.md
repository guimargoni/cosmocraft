# Execução do backlog autorizado — Lançamento 1

Executor: Claude Code. Início: 02/12/2026. Autorização do usuário: Q01, Q13, Q04, Q14, Q02 e Q03 da
[Auditoria do Lançamento 1](../AUDITORIA_LANCAMENTO_1.md). Cada item tem commit próprio e fica disponível para
nova validação independente.

Categorias de evidência seguem a auditoria: **observado no jogo** (cliente executado e imagem inspecionada,
indicando quando a cena foi roteirizada), **confirmado pelo código**, **confirmado por teste automatizado**
(somente a asserção executada), **simulado**, **hipótese**.

Todas as execuções de cliente usaram diretório descartável (`tools/isolated-run.init.gradle`, variável
`AUTOTEST_DIR=run/validacao-*`). Nenhum save pessoal foi usado.

---

## Q01 — Coleção utilizável

**Estado:** implementado; validado por GameTest e por cliente roteirizado. Falta sessão humana com drop real e
teste com dois jogadores em servidor dedicado.

### Problema reproduzido
Confirmado pelo código (base `99a4d98`): `HousesManager.giveCloth` e a roleta colocam a armadura em
`PlayerData.collection`, o Álbum só desenha a coleção, e o único pedido de rede do Santuário (`HubAction`) aceita
apenas `"reroll"`. Não havia payload, botão nem comando sem OP para vestir uma armadura da coleção. A promessa do
DESIGN (Reroll: "podem ser trocadas no Santuário sem reroll") não estava cumprida. Além disso, a Armadura de Lagarto
oferecida ao vencer Misty só entrava na coleção se o jogador aceitasse vesti-la naquele momento.

### Causa
Coleção (álbum) e troca de armadura foram feitas em etapas diferentes; a troca ficou só na roleta/Pedra do Destino.

### Correção
- `armor/ArmorCollection` (servidor): valida vivo, armadura existente, **na coleção**, diferente da atual, sem escolha
  de roleta pendente e **dentro do Santuário** (overworld, até `collectionSwapRadius` = 64 blocos da praça; config
  SERVER). Veste com `ArmorManager.switchArmor` sem tocar em nível, XP, pontos, atributos, técnicas liberadas por nível,
  maestria (é por técnica) ou recargas (por técnica; trocar e voltar não zera recarga).
- Payload novo `WearCollected` registrado em `ModNetwork` (único ponto de registro).
- Álbum: clique numa armadura conquistada veste; a atual tem moldura branca/dourada e ✔; dica "Clique para vestir
  (no Santuário, sem gastar Pedra do Destino)"; não obtidas explicam como conquistar. Recusas aparecem no chat (PT/EN).
  O contador da coleção saiu de cima da última linha de retratos.
- Lagarto oferecido ao vencer Misty entra na coleção mesmo que o jogador mantenha a sua armadura (foi conquistado).
- A roleta continua sendo a forma de ganhar armaduras novas; a troca só usa o que já é do jogador.

### Evidências
- Antes: confirmado pelo código (ver "Problema").
- Depois, confirmado por teste automatizado: GameTest `collectionWear` — recusa armadura não obtida, id desconhecido,
  fora do Santuário e com escolha pendente; aceita a obtida; nível 12, pontos, atributos e maestria iguais; mesma
  armadura duas vezes é recusada; volta para Pégaso; coleção, nível, maestria e armadura sobrevivem a salvar/carregar
  os dados (equivalente ao relog). Resultado: 43/43 GameTests.
- Depois, observado no jogo (cena roteirizada, seed 12345, 1280×720, EN): cenário `AUTOTEST_ONLY=collection`.
  Fixture marcada no log: Leão colocado na coleção como se viesse das Casas. Daí em diante, só cliques reais no Álbum
  (`KnightMenuScreen.mouseClicked`). Em Rodório: recusado, continua Pégaso. No Santuário: Leão vestido, peças no corpo,
  nível 14 e maestria mantidos. Novo clique em Pégaso: volta, Leão continua na coleção. `RESULT PASS (5 checks)`.
  Imagens: [recusa](evidencias/q01/collection_refused_album.jpg), [vestida no Álbum](evidencias/q01/collection_worn_album.jpg),
  [terceira pessoa](evidencias/q01/collection_worn_3p.jpg), [volta](evidencias/q01/collection_back_album.jpg),
  [log](evidencias/q01/client-log.txt).

### Testes executados
`gradlew build runGameTestServer --offline` (43/43); `runClientAutotest` cenário `collection` com
`AUTOTEST_SEED=12345` em `run/validacao-q01`.

### Limitações restantes
- Não houve drop real nas Casas nem sessão humana; o cliente roteirizado usa teleporte e invulnerabilidade.
- Não testado com dois clientes nem servidor dedicado (o pedido é validado no servidor, mas a sessão não foi feita).
- Relog validado por salvar/carregar o attachment no GameTest, não por desconectar o cliente.
- Decisão de design tomada: na troca pela coleção os pontos **não** são devolvidos (atributos são do jogador). Quem quiser
  redistribuir continua usando o reroll. Registrado no DESIGN.
- A tooltip das capturas mostra a posição do mouse real do sistema, não a célula clicada (artefato do roteiro).
- As capturas também mostram o toast vanilla cobrindo as abas do menu (tratado em Q04).
