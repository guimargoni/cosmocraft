# Roadmap de remodelagem das 100 técnicas

## Retomada

**Próxima tarefa — 004 · Rolling Crash.** Este documento é o roteiro específico do novo passe artístico, mantendo o histórico de 17 e 18/12 na [matriz](TECHNIQUE_MATRIX.md). A ordem escolhida consolida primeiro os três conjuntos já capturados e depois avança pelas demais armaduras. Todos os 100 golpes têm o mesmo padrão de qualidade.

**Progresso — 4/100 neste passe.** Na abertura do roteiro, havia 9 técnicas com capturas de revisão, 6 com capturas do estudo intermediário e 85 ainda sem captura específica dessa rodada. Os recursos compartilhados remodelados já estão no código e devem ser reaproveitados. O build anterior foi aprovado e a aprovação artística individual continua pendente.

## Critérios para marcar cada golpe

- Compare a apresentação atual em duas câmeras com o alvo individual de [TECHNIQUE_TARGETS](TECHNIQUE_TARGETS.md) e com as referências artísticas do anime e de Saint Seiya Awakening. Desenvolva arte original.
- Confira silhueta, pose, preparação, execução, impacto, dissipação, paleta e áudio. O golpe deve ter identidade própria e transmitir potência, com leitura da mira e dos alvos.
- Use o ClientAutoTest em perfil descartável para capturas dos momentos principais, depois experimente o golpe pelo fluxo normal quando possível. Para buffs e passivas, observe também ativação e término. Registre o tipo de evidência e as limitações.
- Preserve dano, alcance, cooldown, custo, duração, progressão e demais regras. Respeite opções de qualidade, câmera e desempenho. Evite brilho excessivo e excesso de partículas.
- Atualize a caixa do golpe apenas após revisão satisfatória documentada. Registre os arquivos alterados, capturas antes/depois, build e pendências. Caso a aparência já esteja satisfatória, preserve e registre a evidência. Faça commit ao concluir a etapa.
- Ao receber "continue o roadmap de habilidades", abra este arquivo, encontre a primeira caixa aberta na ordem abaixo e retome. Em futuras sessões, siga o escopo solicitado e atualize o próximo ponto de retomada antes de encerrar.

## Legenda

**R** = captura de revisão em 18/12, **E** = captura do estudo intermediário em 18/12, **P** = captura individual desta rodada pendente. Todos os status exigem revisão individual antes do aceite. As ações abaixo recuperam o alvo artístico existente. Consulte a especificação completa em TECHNIQUE_TARGETS.md, incluindo os detalhes de técnicas com descrição em vários parágrafos.

## Pégaso

- [x] 001 · T1 — **Meteoro de Pégaso** (R) — preserve os 42 socos de luz. Cada soco deverá ter forma de punho reconhecível, com núcleo claro, contorno azul e rastro alongado. Organize a rajada paralela sem esconder a mira. Impactos principais devem corresponder aos contatos reais.
- [x] 002 · T2 — **Investida de Pégaso** (R) — asas luminosas abrem nas costas no início da investida. Durante o deslocamento, asas se retraem parcialmente e deixam penas azuis e linhas de velocidade. Dissolva as asas ao finalizar.
- [x] 003 · T3 — **Cometa de Pégaso** (E) — pequenos meteoros convergem em um núcleo central azul-prateado. O cometa deverá ter forma alongada de corpo celeste com cauda extensa e filamentos luminosos. Explosão localizada no contato, com anéis concêntricos.
- [ ] 004 · T4 — **Rolling Crash** (E) — espiral dupla de Cosmo acompanha os corpos durante agarrão e elevação. A queda gera um anel de pressão e fragmentos temporários no ponto de contato. Não represente impacto no chão antes da aterrissagem.
- [x] 005 · T5 — **Cosmo Ardente** (R) — asas de luz e um Pégaso tridimensional surgem atrás e acima do personagem no despertar. A criatura dissolve gradualmente, deixando chamas azuis estilizadas e penas durante o buff.

## Fênix

- [ ] 021 · T1 — **Ave Fênix** (R) — ave tridimensional de fogo com cabeça, bico, asas articuladas e cauda de penas flamejantes. Ela avança acompanhando o projétil e se desfaz em penas e brasas no contato.
- [ ] 022 · T2 — **Investida Flamejante** (E) — asas estreitas abrem durante o impulso. Uma trilha de chamas e penas flamejantes acompanha o percurso real.
- [ ] 023 · T3 — **Golpe Fantasma** (E) — punho espiritual violeta e vermelho avança brevemente. Ao atingir o alvo, surge uma silhueta espectral atrás dele, seguida por distorções localizadas. Não transforme em uma simples bola de fogo.
- [ ] 024 · T4 — **Chamas da Fênix** (R) — duas asas de fogo abrem nas costas. Durante a duração do buff, mantenha penas, pequenas chamas e pulsação localizada.
- [ ] 025 · T5 — **Renascer das Cinzas** (R) — na ativação real da ressurreição, o corpo é envolvido por penas flamejantes. Uma fênix sobe acima do personagem e dissolve enquanto a recuperação acontece. Não apresente a passiva como golpe manual.

## Virgem

- [ ] 066 · T1 — **Rendição Demoníaca** (R) — implementar uma palma aberta gigante de energia dourada.
- [ ] 067 · T2 — **Kahn** (R) — esfera defensiva translúcida, dourada, com superfície segmentada e padrões de mandala. Cada bloqueio gera uma ondulação localizada.
- [ ] 068 · T3 — **Seis Caminhos da Reencarnação** (R) — seis painéis espirituais dispostos em torno de uma mandala, apresentando símbolos distintos e movimento circular. A ativação correspondente deverá ser destacada visualmente.
- [ ] 069 · T4 — **Rendição dos Espíritos** (E) — formas espirituais humanoides semitransparentes surgem ao redor de Shaka e convergem sobre os alvos da área. Utilize silhuetas, braços, rostos sutis e filamentos dourados.
- [ ] 070 · T5 — **Tesouro do Céu** (E) — grande mandala tridimensional com roda segmentada e lótus. Pétalas e símbolos dourados se abrem progressivamente. A perda de sentidos deverá receber sinais visuais sincronizados com a mecânica existente, respeitando acessibilidade e opções gráficas.

## Dragão

- [ ] 006 · T1 — **Cólera do Dragão** (P) — preserve o dragão tridimensional emergindo do chão. Utilize como referência de qualidade. Não refaça gratuitamente.
- [ ] 007 · T2 — **Escudo do Dragão** (P) — escudo circular tridimensional à frente do personagem, com superfície metálica esverdeada e contorno de Cosmo. Cada bloqueio gera ondulações e faíscas localizadas.
- [ ] 008 · T3 — **Dragão Voador** (P) — a silhueta de um dragão verde envolve o jogador durante a investida, com cabeça visível à frente, corpo serpenteando e cauda acompanhando o trajeto.
- [ ] 009 · T4 — **Despertar do Dragão** (P) — desenho da tatuagem do dragão luminoso nas costas, quando visível, e silhueta espiritual de um dragão enrolando-se ao redor do corpo. Depois, mantenha apenas a aura indicadora do buff.
- [ ] 010 · T5 — **Cem Dragões de Rozan** (P) — uma cachoeira de Cosmo emerge atrás do jogador e vários dragões verdes avançam em trajetórias serpenteantes. Os dragões possuem cabeças reconhecíveis, corpos articulados e caudas diferenciadas. Utilize agrupamento e malhas simplificadas para manter desempenho.

## Cisne

- [ ] 011 · T1 — **Pó de Diamante** (P) — rajada em cone formada por cristais geométricos translúcidos, com brilhos pontuais e uma camada de vento frio ondulante. Preserve a visibilidade do alvo.
- [ ] 012 · T2 — **Trovão Aurora** (P) — corredor de energia gelada com faixas verdes, azuis e violetas ondulando ao redor do fluxo. Pequenos cristais giram e se fragmentam no impacto.
- [ ] 013 · T3 — **Esquife de Gelo** (P) — prisma retangular translúcido, com bordas congeladas e alvo visível no interior. O gelo cresce de baixo para cima e se fragmenta quando o controle termina.
- [ ] 014 · T4 — **Furacão de Gelo** (P) — tornado composto por fitas helicoidais translúcidas, cristais orbitando e pequenos flocos. A base indica o centro da técnica e o topo permanece aberto.
- [ ] 015 · T5 — **Execução Aurora** (P) — vaso de Aquário estilizado em energia cristalina durante a preparação, seguido por uma rajada glacial volumétrica com três faixas de aurora. O impacto produz expansão de gelo e cristais, sem saturar a tela de branco.

## Andrômeda

- [ ] 016 · T1 — **Corrente Nebulosa** (P) — a corrente se estende da mão em direção ao alvo, com elos acompanhando uma curva suave. A ponta atinge o inimigo antes do retorno. Sincronize o contato com a mecânica existente.
- [ ] 017 · T2 — **Defesa Circular** (P) — corrente rosada enrola-se em espiral horizontal ao redor do jogador. Um segundo anel gira discretamente acima. Nos bloqueios, os elos próximos ao contato brilham e produzem pequenas ondulações.
- [ ] 018 · T3 — **Onda Relâmpago** (P) — corrente com ponta triangular avançando em zigue-zague, com descargas elétricas magenta entre os elos e rastro luminoso.
- [ ] 019 · T4 — **Rede de Corrente** (P) — rede tridimensional de elos rosados formando um padrão geométrico no chão. Correntes emergem nos alvos efetivamente controlados e permanecem durante o efeito.
- [ ] 020 · T5 — **Tempestade Nebulosa** (P) — grandes véus de energia rosa e violeta espiralam ao redor do campo. Elos translúcidos formam círculos em alturas distintas. A nebulosa deve possuir profundidade e movimento, sem se transformar em fumaça opaca.

## Lagarto

- [ ] 026 · T1 — **Lâmina de Vento** (P) — crescente fino de vento translúcido, com borda prateada e linhas curvas acompanhando o deslocamento.
- [ ] 027 · T2 — **Barreira de Ar** (P) — superfície curva e translúcida de vento comprimido. Impactos causam ondulações circulares no ponto bloqueado.
- [ ] 028 · T3 — **Agilidade do Lagarto** (P) — deslocamento rápido com silhuetas residuais discretas e fitas de vento acompanhando o corpo.
- [ ] 029 · T4 — **Marble Tripper** (P) — círculo de pressão no chão, seguido por uma coluna de vento composta por lâminas curvas ascendentes.
- [ ] 030 · T5 — **Tornado de Mármore** (P) — grande tornado semitransparente com correntes de ar helicoidais, lâminas cortantes e pequenos fragmentos de pedra orbitando. Preserve leitura do centro e dos inimigos.

## Águia

- [ ] 031 · T1 — **Garras da Águia** (P) — grupos de três cortes curvos e finos, semelhantes a marcas de garras, projetados à frente.
- [ ] 032 · T2 — **Eagle Toe Flash** (P) — asas luminosas e silhueta de garras envolvendo a região dos pés durante o avanço.
- [ ] 033 · T3 — **Voo da Águia** (P) — asas de energia abertas nas costas, penas claras flutuando e pequenas linhas de vento durante a duração da habilidade.
- [ ] 034 · T4 — **Mergulho da Águia** (P) — águia espiritual acompanha a descida do personagem, com asas recolhidas e garras estendidas. Impacto abre as asas e gera pressão radial.
- [ ] 035 · T5 — **Meteoro da Águia** (P) — rajada de projéteis semelhantes a penas e garras luminosas, culminando em uma grande águia branca e dourada.

## Corvo

- [ ] 036 · T1 — **Penas Negras** (P) — penas tridimensionais escuras giram e avançam com contornos violetas discretos. Evite projéteis esféricos.
- [ ] 037 · T2 — **Bando de Corvos** (P) — pequeno grupo de corvos tridimensionais, com asas batendo de maneira defasada, seguindo a trajetória do ataque.
- [ ] 038 · T3 — **Voo do Corvo** (P) — asas escuras se abrem durante o deslocamento e se desfazem em penas após a conclusão.
- [ ] 039 · T4 — **Black Wing Shaft** (P) — uma asa negra gigante realiza um movimento de varredura na direção do golpe, soltando penas cortantes.
- [ ] 040 · T5 — **Tempestade de Corvos** (P) — revoada de corvos orbitando em trajetórias variadas, com penas e correntes de vento violeta no centro. Simplifique os corvos distantes para preservar desempenho.

## Áries

- [ ] 041 · T1 — **Revolução da Poeira Estelar** (P) — estrelas tridimensionais surgem e avançam em espiral, com rastros semelhantes a pequenas órbitas planetárias.
- [ ] 042 · T2 — **Parede de Cristal** (P) — painel retangular de cristal translúcido, com padrões prismáticos e bordas douradas. Impactos se propagam pela superfície.
- [ ] 043 · T3 — **Teletransporte** (P) — o personagem se dissolve em pontos luminosos e fragmentos prismáticos na origem. No destino real, os fragmentos convergem rapidamente para reconstruir sua silhueta.
- [ ] 044 · T4 — **Rede de Cristal** (P) — fios prismáticos e dourados formam uma rede geométrica envolvendo os alvos controlados.
- [ ] 045 · T5 — **Extinção Estelar** (P) — concentração de estrelas ao redor das mãos, seguida por uma expansão cósmica composta por estrelas, curvas orbitais e ondas luminosas que se dissolvem progressivamente.

## Touro

- [ ] 046 · T1 — **Grande Chifre** (P) — dois chifres tridimensionais de energia avançam à frente do personagem, acompanhados por uma onda de pressão em arco.
- [ ] 047 · T2 — **Postura do Touro** (P) — contorno espiritual de um touro robusto aparece atrás do jogador. Durante a defesa, mantenha chifres luminosos e pequenas ondulações nos bloqueios.
- [ ] 048 · T3 — **Investida do Touro** (P) — cabeça de touro tridimensional, com chifres definidos, envolve a frente do personagem durante a corrida.
- [ ] 049 · T4 — **Nova Titânica** (P) — compressão de energia e fragmentos rochosos no centro real da técnica, seguida por uma expansão de pressão e destroços temporários. Posicione o efeito sem bloquear a primeira pessoa.
- [ ] 050 · T5 — **Grande Chifre Supremo** (P) — touro colossal de energia dourada, com cabeça, chifres e ombros definidos, avança junto de sucessivas ondas de pressão.

## Gêmeos

- [ ] 051 · T1 — **Satã Imperial** (P) — raio fino e concentrado em tons violeta e magenta dirigido ao alvo. Um padrão luminoso semelhante a um olho ou selo mental aparece durante o controle.
- [ ] 052 · T2 — **Labirinto de Gêmeos** (P) — painéis prismáticos, reflexos e corredores ilusórios semitransparentes aparecem ao redor dos alvos afetados. Não coloque blocos reais.
- [ ] 053 · T3 — **Outra Dimensão** (P) — o espaço racha como vidro, revelando um portal escuro com estrelas e galáxia interna. Fragmentos de energia são sugados enquanto ocorre o transporte real. O portal fecha por retração das bordas.
- [ ] 054 · T4 — **Triângulo Dourado** (P) — três arestas douradas formam uma estrutura triangular espacial, com interior escuro e distorção visual concentrada.
- [ ] 055 · T5 — **Explosão Galáctica** (P) — planetas tridimensionais orbitam acima das mãos durante a preparação. A execução concentra a energia em uma esfera cósmica que viaja até o alvo. O impacto apresenta expansão galáctica, estrelas, fragmentos planetários e anéis de energia. Preserve a boa base existente.

## Câncer

- [ ] 056 · T1 — **Fogo-Fátuo** (P) — pequenas almas flamejantes com silhueta facial sutil, cauda espectral e trajetória ondulante.
- [ ] 057 · T2 — **Rostos dos Mortos** (P) — rostos semitransparentes orbitam o personagem e representam a drenagem e recuperação efetivamente realizadas. Utilize filamentos conectando a origem ao destino.
- [ ] 058 · T3 — **Mãos do Yomotsu** (P) — mãos espectrais com dedos definidos emergem do chão e envolvem os inimigos afetados.
- [ ] 059 · T4 — **Portão do Yomotsu** (P) — portal circular escuro, cercado por bordas espectrais e almas girando ao redor. A abertura e encerramento acompanham a duração real.
- [ ] 060 · T5 — **Ondas do Inferno** (P) — grande corrente de almas e energia sobrenatural percorre a área da técnica, com rostos, mãos espectrais e espirais de Cosmo. A abertura do Yomotsu complementa o efeito principal.

## Leão

- [ ] 061 · T1 — **Relâmpago de Leão** (P) — raio dourado ramificado, concentrado na direção do alvo. Utilize uma geometria irregular, semelhante a eletricidade, não um feixe cilíndrico genérico.
- [ ] 062 · T2 — **Coração de Leão** (P) — silhueta espiritual de um leão surge atrás do personagem. A juba luminosa se dissolve em eletricidade que acompanha o buff.
- [ ] 063 · T3 — **Presa Relâmpago** (P) — investida acompanhada por cabeça de leão dourada, presas luminosas e linhas elétricas de velocidade.
- [ ] 064 · T4 — **Relâmpago de Plasma** (P) — grande conjunto de raios dourados forma uma trama de ataques luminosos à frente do jogador. Os contatos reais deverão produzir faíscas localizadas.
- [ ] 065 · T5 — **Explosão de Fótons** (P) — núcleo solar dourado se concentra durante a preparação e avança com filamentos elétricos orbitando. No impacto, o núcleo se expande e libera uma coroa de energia, preservando contorno e contraste.

## Libra

- [ ] 071 · T1 — **Espadas Gêmeas** (P) — duas espadas tridimensionais luminosas acompanham os movimentos do jogador, deixando rastros curvos de corte.
- [ ] 072 · T2 — **Escudo de Libra** (P) — escudo dourado com geometria e ornamentos próprios. O ponto de contato produz faíscas metálicas e ondulações.
- [ ] 073 · T3 — **Tridente de Libra** (P) — tridente tridimensional dourado avança na direção da técnica, com três pontas claramente distinguíveis.
- [ ] 074 · T4 — **Bastão Triplo** (P) — arma com três segmentos articulados, girando ao redor do personagem e acompanhando a trajetória real do ataque.
- [ ] 075 · T5 — **Cem Dragões de Rozan** (P) — múltiplos dragões verde-esmeralda e dourados surgem de uma cascata cósmica. Diferencie visualmente da versão de Bronze pelo acabamento dourado, maior composição e presença da constelação de Libra.

## Escorpião

- [ ] 076 · T1 — **Agulha Escarlate** (P) — a unha do indicador brilha em vermelho e dispara uma agulha luminosa estreita. O alvo recebe uma estrela na constelação correspondente à marca real.
- [ ] 077 · T2 — **Restrição** (P) — linhas escarlates semelhantes às patas de um escorpião envolvem o alvo, comunicando visualmente a restrição.
- [ ] 078 · T3 — **Ferrão Veloz** (P) — deslocamento acompanhado por um rastro curvo escarlate e silhueta de ferrão no final da trajetória.
- [ ] 079 · T4 — **Catorze Agulhas** (P) — rajada rápida de agulhas vermelhas distintas. Cada marca realmente aplicada acende a estrela correspondente. Não represente marcas que não foram concedidas.
- [ ] 080 · T5 — **Antares** (P) — a constelação de Escorpião aparece sobre o alvo. A última estrela, correspondente a Antares, brilha intensamente em vermelho. Um pulso percorre as linhas da constelação e produz o impacto final sincronizado.

## Sagitário

- [ ] 081 · T1 — **Flecha Dourada** (P) — arco e flecha tridimensionais de energia, com ponta definida e rastro dourado fino. Alinhe o disparo com a direção real.
- [ ] 082 · T2 — **Asas de Sagitário** (P) — asas douradas tridimensionais abrem nas costas e permanecem durante a habilidade. Utilize penas segmentadas e emissão seletiva nas bordas.
- [ ] 083 · T3 — **Trovão Atômico** (P) — rajada de energia dourada composta por feixes irregulares e projéteis alongados semelhantes a flechas luminosas.
- [ ] 084 · T4 — **Chuva de Flechas** (P) — flechas douradas descem sobre a área real da técnica, com trajetórias individualizadas e pequenos círculos de impacto.
- [ ] 085 · T5 — **Flecha da Justiça** (P) — arco cósmico monumental aparece durante a preparação. A flecha principal possui corpo dourado, ponta ornamentada e energia convergindo ao seu redor. O disparo deixa um rastro longo e produz impacto radial no alvo real.

## Capricórnio

- [ ] 086 · T1 — **Excalibur** (P) — a assinatura visual será um crescente de energia dourada em formato de meia-lua.
- [ ] 087 · T2 — **Pedra Saltitante** (P) — movimento corporal correspondente ao arremesso existente, com rastro curto em arco e fragmentos temporários de pedra no impacto real.
- [ ] 088 · T3 — **Espada Sagrada** (P) — lâmina dourada estendida ao longo do braço durante a investida, deixando um rastro afiado e uma pequena meia-lua ao concluir.
- [ ] 089 · T4 — **Corte em Cruz** (P) — duas lâminas em meia-lua cruzam-se formando um X tridimensional, com bordas definidas e rastros independentes.
- [ ] 090 · T5 — **Excalibur Sagrada** (P) — versão monumental de Excalibur, com lâmina dourada mais longa e ampla, um crescente principal e cortes residuais mais finos. A fenda visual no terreno acompanha o caminho, sem alterar blocos reais.

## Aquário

- [ ] 091 · T1 — **Pó de Diamante** (P) — cone de vento glacial com cristais tridimensionais de diferentes tamanhos, refinado para parecer uma rajada de gelo e não uma nuvem de partículas vanilla.
- [ ] 092 · T2 — **Esquife de Gelo** (P) — requisito obrigatório de revisão.
- [ ] 093 · T3 — **Tornado Frio** (P) — tornado de vento glacial com faixas ciano translúcidas, cristais orbitando e pequenos fragmentos de gelo.
- [ ] 094 · T4 — **Anel de Gelo** (P) — anel cristalino cresce sobre a superfície da área afetada, formando bordas geométricas congeladas e cristais voltados para cima.
- [ ] 095 · T5 — **Execução Aurora** (P) — vaso de Aquário tridimensional e ornamentado surge durante a preparação. A energia converge para as mãos unidas e é liberada em um fluxo glacial gigantesco, com faixas de aurora e cristais. Diferencie da versão de Cisne pela escala, acabamento do vaso e composição mais monumental.

## Peixes

- [ ] 096 · T1 — **Rosas Diabólicas Reais** (P) — rosas vermelhas tridimensionais com pétalas, caule, folhas e espinhos. Durante o voo, desprendem algumas pétalas e um rastro delicado de névoa venenosa.
- [ ] 097 · T2 — **Espinhos da Rosa** (P) — hastes espinhosas e rosas crescem visualmente ao redor do corpo. Os contatos defensivos produzem pétalas e faíscas de energia.
- [ ] 098 · T3 — **Rosas Piranhas** (P) — rosas negras tridimensionais, com pétalas afiadas e rastros violeta escuro. Atingem os alvos com fragmentação de pétalas negras.
- [ ] 099 · T4 — **Jardim de Rosas** (P) — rosas tridimensionais aparecem na área real da técnica, acompanhadas por pétalas flutuantes e névoa rosa translúcida. Não transforme o jardim em uma nuvem opaca.
- [ ] 100 · T5 — **Rosa Sangrenta** (P) — uma rosa branca tridimensional recebe destaque durante a preparação. Ela avança com rastro fino e pétalas claras. A transformação para vermelho deverá acompanhar a mecânica real da técnica, sem introduzir nova regra de dano ou drenagem.

## Validação final do conjunto

- [ ] Rever os 100 resultados registrados, incluindo técnicas que compartilham malhas e ataques de chefes que usam os mesmos efeitos.
- [ ] Exercitar combinações e ataques simultâneos em singleplayer e multiplayer privado. Verificar legibilidade, desempenho e opções gráficas.
- [ ] Validar build, testes existentes e JAR de distribuição. Registrar limitações e gerar o resumo de progresso.

## Registro de etapas

| Data | Técnicas aceitas | Evidência e alterações | Próxima tarefa |
| --- | --- | --- | --- |
| 18/12/2026 | 0/100 | Planejamento com base na remodelagem anterior e nas 15 técnicas capturadas | 001 — Meteoro de Pégaso |
| 18/12/2026 | 001 | 42 punhos em 14 ondas, sem explosões artificiais no fim do rastro. Cenário meteor aprovado em 2 verificações. | 002 — Investida de Pégaso |
| 18/12/2026 | 002, 003, 005 | Revisão em duas câmeras após ajustes. 004 em validação. | 004 — Rolling Crash |

### Pégaso — observações da revisão

- **001**. Quatro dedos, polegar e punho em perspectiva, com contorno azul e cauda tripla. A distribuição por ângulo áureo reduz sobreposição. Os 42 socos visuais acompanham a velocidade dos projéteis. O servidor dispara 15 pares. Só os contatos do jogo comandam os impactos. No cenário preparado com HUD, 3,2% de branco intenso no centro em média e 157 objetos visuais em primeira pessoa no palco plano. Também foram inspecionados quadros no Santuário e em terceira pessoa. Os alvos próximos podem encobrir parte da rajada.
- **002**. As asas azul-prateadas abrem e recolhem ao longo dos seis ticks da investida. Na primeira captura uma pena atravessou a mira. A revisão deslocou penas e rastros para as laterais. Mira livre nas imagens de primeira pessoa. Abertura e retração visíveis na sequência externa.
- **003**. Quatorze rastros convergem em torno do núcleo alongado. Cinco filamentos acompanham o projétil e encolhem perto da câmera. A primeira versão saturava o núcleo. A redução das partículas revelou a espiral em primeira pessoa. Em terceira pessoa, o alinhamento com a cabeça do jogador ainda dificulta a leitura frontal.
- **004 em aberto**. A dupla espiral agora depende do evento de agarrão confirmado. A camada de pedras e anéis consulta o solo. Na imagem externa do tick 24, o clarão ainda aparece acima do jogador. O teste usa alvo com IA desligada. O servidor dispara a onda e a explosão em tempo fixo. Próxima ação — verificar a queda com alvo móvel e observar o contato de lado, inclusive em desnível, antes de fechar a sincronização visual.
- **005**. O espírito de Pégaso ficou mais distante e ligeiramente mais baixo para caber no enquadramento. As duas câmeras mostram o cavalo e a armadura no despertar. A soltura de penas começa no tick 43 pelo código. A última captura do cenário ocorre no tick 24, portanto ainda falta observar a dissipação em movimento.

**Evidências locais** em `artifacts/roadmap-habilidades/pegasus/` e `revisao/`. Comparação anterior em `artifacts/vfx-20261218/`. Cenários preparados meteor e moves, este último com capturas sem asserções. Build aprovado. Malhas em CosmoForms e Meshes, coreografia em ObjectScripts e VfxManager, voo em CosmoProjectileRenderer e ProjectileVisuals. Revisão de quadros estáticos. Áudio, fluidez e combate em grupo permanecem para validação em jogo.
- **005 · Revisão de anatomia**. Pernas dianteiras e traseiras com articulações próprias, cascos em alturas diferentes e duas asas ligadas aos ombros. Conferido em primeira e terceira pessoa no cenário moves. Capturas locais em `artifacts/roadmap-habilidades/pegasus/anatomia/`. A próxima tarefa segue sendo 004.
