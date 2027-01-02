# Estudo: o nível dos selvagens em outros jogos de criaturas (02/01/2027)

Pedido do dono: "pesquise os níveis dos selvagens em jogos nesse estilo, principalmente cobblemon e pixelmon, veja como funciona para eles e replique".

## Como foi feito

- **Cobblemon:** lido no código e nos dados da versão 1.8.4 (a mais nova, de 27/10/2026), que são públicos. Só as regras foram estudadas: nenhum código, texto ou arquivo deles entrou no Galetocraft.
- **Pixelmon:** o código é fechado e o site não abre daqui. O que está aqui veio de trechos da wiki oficial, lidos pela busca. Os números podem ter mudado em versões recentes.
- **Galetocraft:** medido com o motor do jogo, 2.000 a 3.000 lutas por linha, Bando sem dano e sem comida.

## Como funciona em cada um

| | Cobblemon 1.8.4 | Pixelmon | Galetocraft até a 0.27.1 |
|---|---|---|---|
| De onde sai o nível | do **mais forte do time**, 5 para cima ou para baixo | perto do nível do time (ligado por padrão) | sorteio que não olha ninguém; 70 em 100 saem do 1 ao 20 |
| Quem está começando | nunca passa do 10 | com o mais forte no 5, ninguém passa do 15 | até o 8 perto do começo do mundo |
| Limite de cada espécie | cada uma tem a sua faixa | cada uma tem a sua faixa | só um teto por raridade: 19, 30, 40 e 50 |
| Fora da faixa | se o time é fraco demais, o quarto de baixo da faixa; se é forte demais, o quarto de cima | não encontrado | não existe |
| Distância do começo do mundo | não conta | opcional e desligada: 1 nível a cada 30 blocos, até o 60 | conta: 1 nível a cada 30 blocos |
| Bandos | manadas de 3 a 8, com níveis até 3 acima ou abaixo; a luta é contra um de cada vez | não encontrado | três podem chegar juntos, mas a luta é contra um só |
| Chefes | muito acima: 100 é o nível mais alto de quase todos | de 5 a 75 níveis acima do mais forte do time | nível fixo: 15, 30, 50 e mais |

**As faixas do Cobblemon, na mediana de cada raridade:** comum 10 a 44, incomum 16 a 47, raro 24 a 49, muito raro 16 a 50. Espécie que evolui tem faixa curta e baixa na primeira forma (Pidgey 1 a 25) e alta na última (Pidgeot 36 a 48). **Quem não evolui, como os nossos Caipiras, tem uma janela de uns 25 níveis** (Farfetch'd 13 a 38, Tauros 24 a 49).

**Nos jogos de Pokémon de console,** o nível é fixo por região, e não acompanha ninguém. Isso funciona em mapa feito à mão, com caminho certo; num mundo sem fim, não.

## O que o nosso sorteio causava

Três galetos do mesmo nível contra quem aparece no mato, na mistura real de raridades:

| Nível do Bando | Vence apertando qualquer ataque | Vence com o golpe mais forte | Rodadas |
|---|--:|--:|--:|
| 10 | 89% | 93% | 6 |
| 20 | 98% | 99% | 3 |
| 30 | 100% | 100% | 2 |
| 50 | 100% | 100% | 2 |

## O que foi testado antes de escolher

Só trocar o nível não basta, porque continuam sendo três contra um:

| Nível 30, todos do mesmo nível | Qualquer ataque | O mais forte |
|---|--:|--:|
| três contra um | 99% | 100% |
| três contra dois | 91% | 97% |
| três contra três | 66% | 83% |

## O que foi replicado, e o que é nosso

1. **Igual ao Cobblemon:** nível em volta do mais forte do Bando (5 para cima ou para baixo), cruzado com a faixa da raridade, e o quarto de baixo ou de cima da faixa para quem está fora dela.
2. **Faixas** tiradas das medianas de lá, sem passar do teto de 50 que o dono escolheu em 24/12: Caipira 1 a 44, Raçudo 8 a 47, Campeão 16 a 49, Encantado 24 a 50. A Lenda continua no 50.
3. **Igual ao Pixelmon:** o começo do mundo continua manso para quem é novo (1 nível a cada 30 blocos). Para quem já é forte, ele não segura mais.
4. **Nosso:** a turma do mato luta junta. É o que traz perigo de verdade, e nenhum dos dois faz isso por padrão.

**Como as turmas ficaram**, medidas com os níveis de verdade do mato (três galetos da pessoa, todos no nível da linha; 400 lutas por conta):

| Nível | Contra um | Contra dois | Contra três |
|---|--:|--:|--:|
| 10 | 98% / 99% | 84% / 96% | 72% / 88% |
| 20 | 97% / 99% | 82% / 93% | 75% / 86% |
| 30 | 98% / 99% | 92% / 96% | 73% / 89% |
| 40 | 99% / 99% | 89% / 96% | 76% / 86% |
| 50 | 100% / 100% | 95% / 99% | 93% / 96% |

O primeiro número é de quem dá qualquer ataque; o segundo, de quem dá sempre o mais forte. No nível 50 fica fácil porque o Caipira para no 44.

**O que isto muda de decisões antigas.** Em 30/12 o dono quis os galetos chegando "um de cada vez, espalhados": a maioria continua assim, e a turma fica a 5 a 9 blocos uns dos outros. Em 24/12 o dono pediu níveis "completamente aleatórios" até o 50. O teto de 50 e o sorteio ficam; o sorteio agora acontece em volta do Bando.

## Fontes

- Cobblemon 1.8.4: [nível em volta do time](https://gitlab.com/cable-mc/cobblemon/-/blob/1.8.4/common/src/main/kotlin/com/cobblemon/mod/common/api/spawning/influence/PlayerLevelRangeInfluence.kt), [manadas](https://gitlab.com/cable-mc/cobblemon/-/blob/1.8.4/common/src/main/kotlin/com/cobblemon/mod/common/api/spawning/detail/PokemonHerdSpawnDetail.kt), [faixas das espécies](https://gitlab.com/cable-mc/cobblemon/-/tree/1.8.4/common/src/main/resources/data/cobblemon/spawn_pool_world)
- Pixelmon: [Config](https://pixelmonmod.com/wiki/Config), [NPC Trainer](https://pixelmonmod.com/wiki/NPC_Trainer)
- Pokémon Scarlet e Violet: [GamesRadar](https://www.gamesradar.com/turns-out-pokemon-scarlet-and-violet-do-have-level-scaling-but-not-for-you)
