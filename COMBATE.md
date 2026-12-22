# Guia do combate (revisão de 22/12/2026)

Este é o documento em vigor sobre a Rinha: regras, números, golpes e passivas. O `BALANCEAMENTO.md` (29/11) fica só como histórico.

**Onde se mexe:** os 278 golpes, as 24 passivas, os estados e os climas ficam em `ferramentas/revisao_golpes.py`. Depois de mudar, rode `python3 ferramentas/revisao_combate.py` (gera os dados do jogo) e `python3 ferramentas/revisao_combate.py --guia` (atualiza as listas deste arquivo). O texto do cartão nasce da mesma regra que o motor executa, então o cartão não tem como prometer o que o jogo não faz.

## Os números para guardar

| O quê | Valores usados |
|---|---|
| Porcentagens | 10, 25, 50 ou 100 |
| Exceção | 5% só no que se repete toda rodada ou se acumula; o veneno sobe 10 → 20 → 30 |
| Fôlego e poder | de 10 em 10 |
| Duração | "próximos ataques", "próximos golpes recebidos" ou "rodadas" |
| Climas e santuários | sempre 5 rodadas |

**Regra de ouro do poder:** `poder = fôlego + 50 − preço do efeito`. Quem faz mais, bate menos. Um golpe exclusivo pode ganhar um extra. O poder é calculado, não escrito à mão.

**Regra de desenho:** cada golpe tem um gancho só, e nenhum golpe repete outro (o teste `RevisaoTest` reprova golpe igual).

## A rodada

1. Trocas e captura acontecem antes dos golpes.
2. Quem tem mais Agilidade age antes. "Age primeiro" passa na frente; "age por último" fica para trás.
3. Golpe gasta fôlego. Todo galeto entra com 100 e recupera 20 por rodada. A Concentração não gasta nada, dá +40 e tem 50% de chance de tirar o estado negativo.
4. Dano = poder × ataque contra defesa, com vantagem de elemento (×2), desvantagem (metade), clima, bônus e estados.
5. No fim da rodada: estados, curas por rodada, climas e durações, nesta ordem. Quem acabou de entrar não sofre dano de estado nesse fim de rodada.

**Durações:**
- "2 próximos ataques" conta quando o galeto ataca. Usar um suporte não gasta.
- "2 próximos golpes recebidos" conta quando ele apanha.
- "2 rodadas" conta no fim de cada rodada, a partir da próxima.

**Bônus somam entre si.** Dano causado vai de −50% a +100%; dano recebido, de −50% a +50%.

**Preso:** não troca nem se esquiva; usa os golpes normalmente.

**Armadilhas:** ficam no terreiro do adversário e pegam quem atacar ou entrar. Cada disparo gasta 1 carga. Funcionam também contra indomado, que nunca troca.

## Estados (um de cada vez)

| Estado | O que faz |
|---|---|
| Chamusca | perde 10% do Vigor por rodada e causa 25% menos dano |
| Envenenamento | perde 10% do Vigor por rodada; a cada 2 rodadas piora: 20%, depois 30% |
| Afogamento | em vez de recuperar 20 de fôlego por rodada, perde 20 |
| Tontura | 25% de chance de errar o golpe e se machucar |
| Choque | 25% de chance de perder a vez e 25% menos Agilidade; facilita a captura |

## Climas e santuários (5 rodadas)

| Campo | Fortalece | Enfraquece | Extra |
|---|---|---|---|
| Ensolarado | Fogo +25%, Planta +10% | Água −25% | — |
| Chuva | Água +25%, Elétrico +10% | Fogo −25% | — |
| Ventania | Ar +25% | Planta −25% | galetos de Ar: +10% de Defesa Mágica |
| Tempestade de Areia | Terra +25% | Ar −25% | galetos de Terra: +10% de Defesa Física |
| Santuário das Raízes | Planta +25% | — | galetos de Planta recuperam 5% do Vigor por rodada |
| Santuário dos Raios | Elétrico +25% | — | galetos Elétricos ganham +10 de fôlego por rodada |

## A mania de cada elemento

- **Fogo:** queima e se arrisca.
- **Água:** mexe no fôlego e bate com a defesa.
- **Planta:** suga e envenena.
- **Terra:** derruba, prende e quebra.
- **Ar:** corre, se esquiva e repete.
- **Elétrico:** carrega e emenda um golpe no outro.
- **Sem elemento:** joga para a torcida.

## Torcida

| Lance | Pontos |
|---|---|
| Golpe que o bando ainda não usou nesta Rinha | +20 |
| Super eficaz, golpe forte (metade do Vigor ou mais), acertar com 25% de Vigor ou menos, esquiva, estado, nocaute | +10 cada |
| Perder um galeto | +50 |

Com 100, o Embalo: o próximo golpe de ataque age primeiro, causa +50% e não pode ser esquivado.

## Passivas

<!-- PASSIVAS: gerado -->
| Espécie | Passiva | O que faz |
|---|---|---|
| #001 Pirococó | Chama Reencarnada | Uma vez por Rinha, ao cair, o Pirococó renasce com 10% do Vigor e causa +25% de dano nos 3 próximos ataques. |
| #002 Cocórrego | Maré de Refluxo | Recebe 10% menos dano. A cada golpe que aguenta, recupera 10 de fôlego. Na Chuva, recupera 5% do Vigor por rodada. |
| #003 Esporocó | Simbiose Venenosa | Sempre que um inimigo sofre dano de veneno, a Esporocó recupera 10% do Vigor. |
| #004 Cocórak | Fúria do Deserto | Cada ataque físico gasta 10% do Vigor do Cocórak e causa +25% de dano. Na Tempestade de Areia, não gasta Vigor. |
| #005 Cocórion | Dançarino dos Ventos | +25% de esquiva. Depois de se esquivar, o próximo ataque causa +50% de dano. |
| #006 Cocórvolt | Senhor da Tempestade | Quando um ataque Elétrico acerta 2 vezes, o adversário fica em Choque. Causa +25% de dano em quem está em Choque. |
| #007 Taturico | Carapaça Reativa | A carapaça segura 25% do dano de todo golpe físico. |
| #008 Axococó | Memória das Brânquias | No começo da próxima ação, recupera 25% do dano que levou (50% na Chuva). |
| #009 Vagaló | Código Luminescente | Entra em campo com 1 luz e acende mais 1 a cada golpe (até 3). Cada luz dá +25% de dano. Na troca, quem entra leva as luzes por 2 ataques. |
| #010 Morcegalo | Sonar Predatório | Ao entrar em campo, marca o adversário como Presa Localizada por 3 rodadas: ele não esquiva e recebe +25% de dano do bando inteiro. |
| #011 Espinhocó | Espinheiro Territorial | Cada golpe físico recebido tira 10% do Vigor de quem bateu e deixa espinhos: quem entrar por troca perde 5% por espinho (até 25%). |
| #012 Salambrasa | Pele de Brasa | Cada golpe recebido tem 25% de chance de deixar Chamusca em quem bateu. |
| #013 Quartzaló | Quartzo Energizado | Golpes mágicos de Terra e de Elétrico causam +25% de dano. |
| #014 Carangocó | Pinças de Sedimento | Cada golpe físico que acerta abre a armadura do adversário: ele recebe +10% de dano físico (até +50%), até sair de campo. |
| #015 Faíscocó | Indução Incandescente | Entra na Rinha com 1 carga: o próximo golpe mágico de Fogo ou Elétrico causa +50% de dano e devolve 10 de fôlego. Recarrega ao levar um golpe ou ao atacar sem carga com esses elementos. |
| #016 Libelocó | Voo de Remanso | Golpes de suporte gastam metade do fôlego. |
| #017 Castorocó | Barragem Reforçada | Aprende com a pancada: golpes do mesmo tipo (físico ou mágico) do último que levou causam 25% menos dano. |
| #018 Mariposocó | Escamas de Brasa | Golpes mágicos causam +50% de dano em quem está com Chamusca ou Envenenado. |
| #019 Renacocó | Três Chamas da Vida | No fim de cada rodada em campo, recupera 5% do Vigor. As curas dele rendem +25%. |
| #020 Frankocó | Instinto de Reconstrução | Abaixo da metade do Vigor, causa +25% de dano. Uma vez por Rinha, ao chegar a 25% do Vigor, ganha um escudo de 10%. |
| #021 Cabacocó | Maldição do Lar Faminto | O Sussurro do Assoalho deixa o Selo da Cabana por 2 rodadas: o adversário recupera metade do Vigor nas curas e perde 5% por rodada. |
| #022 Sirenocó | Partitura das Marés | Cada golpe é uma nota (+5 de fôlego): Água mágica é Dó, Ar mágico é Ré, suporte é Mi. Dó-Ré-Mi: próximo golpe mágico +25%. Ré-Dó-Mi: o adversário perde 20 de fôlego. Mi-Dó-Ré: os 2 próximos golpes recebidos causam 25% menos dano. Duas melodias diferentes preparam o Grande Finale (+50%). |
| #023 Quetzalcocó | Soberania dos Ventos Eternos | Ao entrar em campo pela primeira vez, chama uma Ventania sem fim. Na Ventania, golpes mágicos causam +10% de dano e os de Planta não enfraquecem. |
| #024 Wukocó | Bastão que Cresce | Cada golpe físico que acerta faz o bastão crescer: +10% de dano físico (até +50%), até sair de campo. |
<!-- fim PASSIVAS -->

## Medição

Feita com `ferramentas/simular_rinha.sh`, que usa o motor do jogo: 1 contra 1 entre as 24 espécies no mesmo nível, 30 a 40 lutas por par. Quem luta escolhe sempre o golpe de maior efeito imediato, então suportes de plano longo valem mais na mão de uma pessoa do que aqui.

**Ritmo**

| Nível | Rodadas antes | Rodadas agora | Com 1,0 na fórmula | Acabam em 1 rodada: antes → agora → com 1,0 |
|---|---|---|---|---|
| 12 | 4,2 | 3,9 | 4,5 | 3% → 3% → 2% |
| 25 | 2,6 | 2,6 | 3,0 | 18% → 16% → 11% |
| 50 | 2,4 | 2,6 | 3,1 | 35% → 30% → 21% |

**Suportes no 3 contra 3 (nível 50):** abrir a luta com um suporte aumenta a chance de vencer em 33% dos casos; antes, 18%. Na média, atacar logo ainda é melhor.

**Vitórias por espécie (média contra as outras 23)**

| Espécie | Nv 12 antes → agora | Nv 25 antes → agora | Nv 50 antes → agora |
|---|---|---|---|
| Pirococó | 63% → 74% | 61% → 56% | 84% → 79% |
| Cocórrego | 49% → 50% | 74% → 71% | 82% → 73% |
| Esporocó | 56% → 57% | 55% → 59% | 56% → 53% |
| Cocórak | 57% → 60% | 64% → 60% | 77% → 69% |
| Cocórion | 70% → 76% | 72% → 68% | 72% → 72% |
| Cocórvolt | 47% → 55% | 52% → 66% | 50% → 50% |
| Taturico | 26% → 23% | 42% → 43% | 31% → 27% |
| Axococó | 31% → 25% | 44% → 42% | 44% → 36% |
| Vagaló | 15% → 20% | 20% → 27% | 4% → 19% |
| Morcegalo | 36% → 35% | 38% → 39% | 50% → 50% |
| Espinhocó | 34% → 33% | 32% → 36% | 36% → 41% |
| Salambrasa | 41% → 39% | 27% → 29% | 43% → 37% |
| Quartzaló | 35% → 33% | 39% → 44% | 23% → 24% |
| Carangocó | 24% → 24% | 27% → 23% | 35% → 34% |
| Faíscocó | 41% → 40% | 50% → 51% | 41% → 36% |
| Libelocó | 29% → 25% | 32% → 28% | 33% → 29% |
| Castorocó | 36% → 34% | 32% → 39% | 24% → 29% |
| Mariposocó | 41% → 39% | 29% → 27% | 25% → 26% |
| Renacocó | 94% → 93% | 58% → 51% | 77% → 75% |
| Frankocó | 77% → 78% | 64% → 61% | 65% → 67% |
| Cabacocó | 71% → 68% | 53% → 59% | 48% → 52% |
| Sirenocó | 65% → 66% | 70% → 66% | 62% → 64% |
| Quetzalcocó | 87% → 87% | 84% → 81% | 80% → 85% |
| Wukocó | 76% → 78% | 76% → 76% | 59% → 64% |

**O que isso mostra:** a revisão deixou os golpes mais claros e variados, mas a força de cada espécie continua vindo dos atributos dela. O Vagaló foi quem mais ganhou (4% → 19% no nível 50). O **Renacocó ganha 93% dos duelos no nível 12** e já era assim antes: ele junta cura por rodada, golpe que suga e golpe que protege quando os outros ainda têm poucos golpes.

## O que ainda falta ou pede decisão

**Decisões do dono:**

1. **Ritmo.** No nível 50, 30% das lutas 1 contra 1 ainda acabam em 1 rodada, e isso tira espaço dos suportes. Trocar 1,2 por 1,0 na fórmula de dano dá cerca de meia rodada a mais em todos os níveis e quase não muda quem ganha de quem (tabela acima). Não foi aplicado porque o teste `equilibrioPorNivel` guarda o balanço aprovado em 21/11.
2. **Nocaute duplo.** Se os dois últimos galetos caem juntos, a vitória é do jogador. Pode continuar assim ou virar empate.
3. **Raridade.** No nível 50, um Caipira ganha de 19% a 50% dos duelos; a Lenda, 85%. É o esperado pela soma dos atributos. Se os Caipiras devem ter vida longa no bando, o caminho é dar a eles um papel (Vagaló passa luzes, Axococó cura), e não mais atributos.
4. **Renacocó no começo do jogo.** Para baixar os 93% do nível 12, a ideia mais simples é ele aprender o Bico Luminar (que suga) mais tarde.

**O que mais faz falta, em ordem:**

1. **Um hábito para cada indomado.** Hoje ele escolhe ao acaso. Com um hábito por espécie ("abre sempre com Chamusca", "guarda fôlego e solta o golpe caro"), o jogador aprende a ler o adversário.
2. **Mestre que troca de galeto** quando está em desvantagem de elemento. Hoje ele só usa suportes (30% das vezes).
3. **Rinha sempre acelerada**, como opção. Hoje é preciso clicar em "acelerar" a cada rodada.
4. **Rinha entre jogadores.** É onde prender, armadilhas, limpar bônus e revezar valem mais.
5. **Itens segurados**, com a mesma régua de números.
6. **Têmpera** (treino), que ainda fica em 0.

## Os 278 golpes

<!-- GOLPES: gerado -->
### Ar · ataques (23)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Asa Riscante | 0 | 25 físico | Acerta 2 vezes. |
| Bicada Turbilhão | 30 | 70 físico | +25% de dano a cada uso seguido (até +100%). |
| Corte de Corrente | 30 | 70 físico | Na Ventania, age primeiro. |
| Pluma de Corte | 30 | 70 físico | Não pode ser esquivado. |
| Rasante Ressonante | 30 | 60 físico | O próximo ataque causa +50% de dano. |
| Chute dos Céus | 40 | 80 físico | 25% de chance de Tontura. |
| Lâminas de Vento | 40 | 80 físico | 50% de chance de acertar 2 vezes. |
| Rasante Pacificador | 40 | 70 físico | Os 2 próximos ataques do adversário causam 25% menos dano. |
| Salto da Nuvem Dourada | 40 | 70 físico | Age primeiro. +25% de esquiva por 2 rodadas. |
| Rasgo de Altitude | 50 | 80 físico | +50% de esquiva por 1 rodada. |
| Dança dos Vendavais | 60 | 100 físico | Os 2 próximos ataques causam +25% de dano. +25% de Agilidade por 2 rodadas. |
| Queda do Falcão | 60 | 100 físico | +50% de dano em quem está abaixo da metade do Vigor. |
| Julgamento dos Céus | 80 | 150 físico | +25% de dano se tiver 50% mais Agilidade que o adversário. |
| Sopro Circular | 0 | 40 mágico | +50% de dano na Ventania. |
| Assobio Rasante | 20 | 60 mágico | O adversário perde 10 de fôlego. |
| Espinho de Pressão | 30 | 70 mágico | +50% de dano se o adversário tiver menos fôlego que o usuário. |
| Pluma Vazia | 30 | 70 mágico | +50% de dano se sobrar menos de 50 de fôlego. |
| Colapso Sonoro | 40 | 70 mágico | 50% de chance de Tontura. |
| Contraponto dos Ventos | 40 | 80 mágico | O próximo ataque do adversário causa 25% menos dano (50% se usar o Eco Submerso). |
| Pena de Eco | 40 | 70 mágico | No fim da próxima rodada, o eco repete 50% do dano. |
| Cone de Vácuo | 50 | 90 mágico | +50% de dano se houver um clima ativo, e o clima acaba. |
| Cataclismo Celeste | 60 | 100 mágico | Na Ventania, ignora 25% da defesa. |
| Aurora do Zênite | 70 | 110 mágico | Tira o estado negativo do usuário. |

### Ar · suportes (15)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Assobio dos Quatro Ventos | 20 | Invoca a Ventania por 5 rodadas. |
| Corrente de Evasão | 30 | +25% de esquiva por 3 rodadas. Cada esquiva devolve 20 de fôlego. |
| Ruído Branco | 30 | O próximo ataque do adversário causa 50% menos dano. |
| Túnel de Retorno | 30 | Age primeiro. Troca por um aliado da reserva, que entra com +25% de Agilidade por 2 rodadas. |
| Vórtice de Passagem | 30 | Varre as armadilhas do seu lado. Troca por um aliado da reserva. |
| Brisa Despertadora | 40 | Tira o estado negativo do usuário ou de um aliado da reserva, que ganha +25% de Agilidade por 2 rodadas. |
| Caçada Cortavento | 40 | O próximo ataque age primeiro e causa +50% de dano. |
| Dança do Zênite | 40 | Só funciona na Ventania. +50% de Agilidade por 3 rodadas. +25% de esquiva por 3 rodadas. |
| Escolta das Nuvens | 40 | O próximo aliado a entrar ganha +25% de esquiva e de Agilidade por 3 rodadas. |
| Passo de Vendaval | 40 | +50% de Agilidade até sair de campo. |
| Redemoinho de Penas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar perde 20 de fôlego. |
| Rugido de Sufoco | 40 | Os 3 próximos ataques do adversário causam 25% menos dano. |
| Tempestade Interior | 40 | Só funciona na Ventania. Os 3 próximos ataques causam +50% de dano. |
| Ruído de Barragem | 50 | Tontura garantida no adversário. |
| Vácuo de Eco | 50 | Só funciona na Ventania. Os 2 próximos golpes mágicos no adversário causam +50% de dano. |

### Elétrico · ataques (21)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bicada Elétrica | 0 | 40 físico | +50% de dano em quem está em Choque. |
| Bico de Bobina | 20 | 60 físico | O próximo ataque causa +25% de dano. |
| Choque Estático | 30 | 40 físico | Choque garantido. |
| Espora de Cobre | 30 | 70 físico | 25% de chance de Choque. |
| Trava de Indução | 30 | 70 físico | O adversário perde 10 de fôlego. |
| Curto Galvânico | 40 | 80 físico | O próximo ataque do adversário gasta 10 de fôlego a mais (20 se o usuário estiver abaixo da metade do Vigor). |
| Investida do Dínamo | 40 | 80 físico | Recupera 20 de fôlego. |
| Relé Luminoso | 40 | 90 físico | Depois de bater, volta e um aliado da reserva entra no lugar. |
| Cascata de Centelhas | 50 | 50 físico | Acerta 2 vezes. |
| Choque dos Rebites | 50 | 90 físico | +50% de dano se o próximo ataque dele estiver mais caro. |
| Coração da Última Tempestade | 70 | 120 físico | +25% de dano se levou um golpe desde a última ação. Nesse caso, também ganha um escudo de 10% do Vigor. |
| Martelo do Trovão | 70 | 110 físico | +50% de dano na Chuva. |
| Arco de Faísca | 0 | 40 mágico | Recupera 10 de fôlego. |
| Fio de Ionização | 30 | 60 mágico | Os 2 próximos golpes mágicos no adversário causam +25% de dano. |
| Pulso Condutor | 30 | 70 mágico | O próximo ataque age primeiro. |
| Círculo Voltaico | 40 | 80 mágico | +50% de dano se o golpe anterior também foi Elétrico. |
| Estalo Voltaico | 40 | 40 mágico | Acerta 2 vezes. |
| Faíscas do Geodo | 40 | 80 mágico | 25% de chance de Tontura. |
| Rede de Relâmpagos | 50 | 90 mágico | +50% de dano em quem perdeu Agilidade. |
| Ruptura de Alta Tensão | 70 | 110 mágico | +50% de dano no Santuário dos Raios. |
| Julgamento dos Raios | 80 | 140 mágico | +50% de dano em quem está em Choque, e o Choque passa. |

### Elétrico · suportes (19)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Bateria Compartilhada | 0 | Recupera 20 de fôlego. O próximo ataque causa +25% de dano. |
| Bobina de Reserva | 20 | +20 de fôlego no começo das próximas 3 rodadas. |
| Cântico dos Condutores | 20 | Invoca o Santuário dos Raios por 5 rodadas. |
| Descarga Depuradora | 20 | Troca o estado negativo do usuário por 40 de fôlego. |
| Captador de Faíscas | 30 | O próximo golpe recebido causa 25% menos dano e devolve 20 de fôlego. |
| Circuito Auxiliar | 30 | O próximo aliado a entrar gasta 30 de fôlego a menos em cada um dos 2 primeiros ataques. |
| Escudo Galvânico | 30 | O próximo golpe mágico recebido causa 25% menos dano e deixa Choque em quem bateu. |
| Foco Centelhante | 30 | O próximo ataque mágico causa +50% de dano. |
| Rede de Estática | 30 | Só funciona no Santuário dos Raios. O adversário perde 50% de Agilidade por 3 rodadas. Recupera 10 de fôlego. |
| Ímã de Retenção | 30 | Quem der o próximo golpe físico no usuário perde 50% de Agilidade por 3 rodadas. |
| Apagão de Circuitos | 40 | Só funciona se o adversário tiver um estado negativo. O adversário perde 50 de fôlego. |
| Arco de Interferência | 40 | O adversário não recupera fôlego por 3 rodadas. |
| Campo de Centelhas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica em Choque. |
| Cortina Cintilante | 40 | Troca por um aliado da reserva, que recebe 50% menos dano no próximo golpe. |
| Ferrugem de Espora | 40 | Os 3 próximos golpes físicos no adversário causam +25% de dano. |
| Pico Voltaico | 40 | Só funciona no Santuário dos Raios. Os 3 próximos ataques mágicos causam +50% de dano. +25% de Agilidade por 3 rodadas. |
| Polaridade de Retorno | 40 | No próximo golpe mágico recebido, 25% menos dano e metade do dano volta para quem bateu. |
| Sinal de Revezamento | 40 | O próximo aliado a entrar causa +25% de dano nos 3 primeiros ataques. |
| Descarga Sináptica | 50 | Os 2 próximos ataques acertam mais 1 vez, com metade do dano. |

### Fogo · ataques (29)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bico de Brasas | 0 | 40 físico | +50% de dano em quem está com Chamusca. |
| Bico Luminar | 20 | 60 físico | Recupera 25% do dano causado. |
| Espora Incandescente | 30 | 70 físico | 25% de chance de Chamusca. |
| Toque da Brasa | 30 | 70 físico | O próximo golpe de suporte gasta 20 de fôlego a menos. |
| Arrasto Magmático | 40 | 70 físico | +100% de dano em quem está com Chamusca, e a Chamusca passa. |
| Brasa de Rebate | 40 | 80 físico | No próximo golpe recebido, metade do dano volta para quem bateu. |
| Dentada de Carvão | 40 | 70 físico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Galope de Carvão | 40 | 70 físico | Quanto mais ferido o usuário, mais forte: até +100% de dano. |
| Garra de Escória | 40 | 70 físico | O adversário perde 10% do Vigor por rodada, por 2 rodadas. |
| Investida das Três Caudas | 40 | 90 físico | Marca com a Brasa Regeneradora: o próximo golpe físico diferente que acertar recupera 10% do Vigor. |
| Rastro das Caudas | 40 | 30 físico | Acerta 3 vezes. |
| Asa da Aurora | 50 | 70 físico | Cura 10% do Vigor do mais ferido do bando. |
| Chicote da Aurora | 50 | 90 físico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Garra Vulcânica | 50 | 80 físico | Os 2 próximos golpes físicos no adversário causam +25% de dano. |
| Quebra-Forja | 60 | 100 físico | Quebra proteções, escudos e bônus de defesa antes de bater: +50% de dano se havia algum. |
| Faísca de Terreiro | 0 | 40 mágico | 25% de chance de Chamusca. |
| Sopro de Cinzas | 20 | 60 mágico | O adversário perde 10 de fôlego (30 se estiver com Chamusca). |
| Clarão de Pólen | 30 | 70 mágico | Age primeiro. |
| Cocócombustão | 30 | 70 mágico | 50% de chance de Chamusca. |
| Rosácea de Fagulhas | 30 | 40 mágico | Acerta 2 vezes. |
| Brilho de Carvão | 40 | 80 mágico | No Ensolarado, recupera 20 de fôlego. |
| Cinza Desarmadora | 40 | 70 mágico | Os 2 próximos ataques do adversário causam 25% menos dano. |
| Manto de Cinza Viva | 40 | 70 mágico | O próximo golpe recebido causa 50% menos dano. |
| Coração de Fornalha | 50 | 90 mágico | +50% de dano se tiver menos Vigor (em %) que o adversário. |
| Estouro de Magma | 50 | 100 mágico | Gasta todo o fôlego (mínimo 50). O poder é 50 mais o fôlego gasto. |
| Floração da Fornalha | 50 | 90 mágico | +50% de dano em quem está Envenenado. |
| Tormenta do Anel Rubro | 50 | 80 mágico | Invoca o Ensolarado por 5 rodadas. |
| Penas de Brasa | 60 | 40 mágico | Acerta 3 vezes. Cada acerto tem 25% de chance de Chamusca. |
| Ave Fênix | 80 | 150 mágico | +50% de dano depois de renascer. |

### Fogo · suportes (23)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Chamado do Meio-Dia | 20 | Invoca o Ensolarado por 5 rodadas. |
| Cinza nos Olhos | 30 | Rouba 25 de Torcida do adversário. O próximo ataque do adversário causa 25% menos dano. |
| Cinzas da Discórdia | 30 | Chamusca garantida no adversário. |
| Guarda da Primeira Luz | 30 | O próximo estado negativo não pega e volta para o adversário. |
| Pacto da Retomada | 30 | O próximo aliado a entrar recupera 25% do Vigor quando acertar o primeiro ataque. |
| Retorno de Cinzas | 30 | O próximo golpe físico recebido causa 25% menos dano e deixa Chamusca em quem bateu. |
| Asas da Vigília | 40 | Se o próximo golpe fosse derrubar o usuário, ele fica com 1 de Vigor. |
| Brasa Compartilhada | 40 | Dá 25% do próprio Vigor para curar 50% do Vigor do aliado mais ferido da reserva. |
| Chama Reparadora | 40 | Passa o estado negativo do usuário para o adversário. Sem estado, recupera 25% do Vigor. |
| Coração de Duas Chamas | 40 | Os 2 próximos ataques causam +50% de dano. Cada um custa 10% do Vigor. |
| Descanso na Brasa | 40 | Recupera 50% do Vigor. O usuário fica com Chamusca. |
| Forja das Esporas | 40 | Os 3 próximos ataques físicos causam +25% de dano. O próximo golpe físico recebido causa 25% menos dano. |
| Fornalha Resguardada | 40 | Os 3 próximos golpes mágicos recebidos causam 25% menos dano. Imune a Chamusca por 3 rodadas. |
| Manto da Fornalha | 40 | Só funciona no Ensolarado. Os 2 próximos golpes recebidos causam 50% menos dano. Imune a Chamusca por 3 rodadas. |
| Ninho das Cinzas | 40 | Ninho por 4 rodadas: quem estiver em campo do seu lado recupera 5% do Vigor em cada uma, mesmo depois de trocar. |
| Ninho de Passagem | 40 | O aliado mais ferido da reserva ganha um escudo de 25% do Vigor até ele quebrar. |
| Oração do Retorno | 40 | O próximo aliado a entrar recebe 50% menos dano nos 2 próximos golpes. |
| Reacender | 40 | Recupera 25% do Vigor (50% no Ensolarado). |
| Alvorada Purificadora | 50 | Tira o estado negativo do bando inteiro. Cura 25% do Vigor do mais ferido do bando. |
| Armadura de Brasa | 50 | Quem bater no usuário perde 10% do Vigor, por 4 rodadas. |
| Fogo de Amparo | 50 | Recupera 25% do Vigor. O próximo golpe recebido causa 25% menos dano. |
| Coro das Três Chamas | 60 | Cura 10% do Vigor do bando inteiro. +25 na sua Torcida. |
| Juramento da Fênix | 70 | Uma vez por Rinha: um aliado caído volta para a reserva com 50% do Vigor. Custa 50% do Vigor do Renacocó. |

### Neutro · ataques (16)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bicada de Chamada | 0 | 40 físico | Age primeiro. |
| Garra Afiada | 0 | 50 físico | Golpe simples, sem efeito. Não gasta fôlego. |
| Corte do Manto | 20 | 60 físico | O próximo golpe recebido causa 25% menos dano. |
| Patada Rasteira | 20 | 60 físico | +50% de dano se o adversário for mais ágil. |
| Asa Desparafusadora | 30 | 100 físico | Custa 10% do Vigor do usuário. |
| Choque de Ombros | 30 | 70 físico | +50% de dano na primeira ação depois de entrar em campo. |
| Garra do Recomeço | 30 | 70 físico | +50% de dano abaixo da metade do Vigor. |
| Punho dos Rebites | 30 | 60 físico | Ganha um escudo de 10% do Vigor até ele quebrar. |
| Quebra-Postura | 30 | 60 físico | Os 2 próximos golpes no adversário causam +25% de dano. |
| Giro de Esporas | 40 | 80 físico | Varre as armadilhas do seu lado. |
| Impacto de Peito | 40 | 110 físico | O próximo golpe recebido causa +25% de dano. |
| Investida de Terreiro | 50 | 120 físico | O usuário perde 25% do dano que causar. |
| Crina Poderosa | 0 | 50 mágico | Golpe simples, sem efeito. Não gasta fôlego. |
| Eco do Cocoricó | 0 | 40 mágico | +10 na sua Torcida. |
| Grito Harmônico | 40 | 80 mágico | +50% de dano com 50 ou mais de Torcida. |
| Palma Celeste | 50 | 100 mágico | Acerta sempre a defesa mais fraca do adversário. |

### Neutro · suportes (8)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Soltura de Engrenagens | 0 | Recupera todo o fôlego. O próximo golpe recebido causa +50% de dano. |
| Troca Ensaiada | 20 | Troca por um aliado da reserva. +25 na sua Torcida. |
| Cinza da Trégua | 30 | Trégua: os 2 próximos ataques de cada lado causam 50% menos dano. |
| Dissipação Absoluta | 30 | Só funciona se o adversário tiver um bônus. Rouba todos os bônus do adversário. |
| Pouso Estratégico | 30 | Recupera 10% do Vigor. +25 na sua Torcida. |
| Instinto de Briga | 40 | Os 3 próximos ataques causam +50% de dano. Os 3 próximos golpes recebidos causam +25% de dano. |
| Refúgio do Manto | 40 | Nos 3 próximos golpes recebidos, recupera 10% do Vigor depois de cada um. |
| Silêncio do Selo | 40 | O adversário não pode repetir o último golpe por 3 rodadas. |

### Nexo · ataques (1)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Ascensão do Nexo | 60 | 60 mágico | +50% de Ataque Mágico e de Agilidade até sair de campo (até 2 vezes). |

### Planta · ataques (18)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Chicotada de Talos | 0 | 40 físico | +50% de dano em quem está Envenenado. |
| Ferrão de Trepadeira | 20 | 60 físico | 25% de chance de Envenenamento. |
| Casco de Bromélia | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Espinho Venenoso | 30 | 40 físico | Envenenamento garantido. |
| Arranco de Tronco | 40 | 70 físico | Os 2 próximos golpes recebidos causam 25% menos dano. |
| Tesoura de Folhas | 50 | 90 físico | Acerta 2 vezes quem está Envenenado (a 2ª com metade do dano). |
| Broca de Raiz | 60 | 90 físico | Ignora 50% da defesa do adversário. |
| Semente Atirada | 0 | 40 mágico | Recupera 25% do dano causado. |
| Perfume Ácido | 20 | 60 mágico | 25% de chance de Tontura. |
| Pólen de Cinzas | 30 | 60 mágico | 50% de chance de Chamusca. |
| Sussurro do Assoalho | 30 | 60 mágico | 50% de chance de Envenenamento. Se já estiver Envenenado, o veneno piora na hora. |
| Esporos Venenosos | 40 | 60 mágico | Envenenamento garantido. |
| Néctar Corrosivo | 40 | 70 mágico | Os 2 próximos golpes no adversário causam +25% de dano. |
| Arrebento de Raiz-Pedra | 50 | 90 mágico | +50% de dano em quem perdeu Agilidade. |
| Espiral de Clorofila | 50 | 90 mágico | +50% de dano no Santuário das Raízes. |
| Rajada de Espinhos | 50 | 50 mágico | Acerta 2 vezes. |
| Eclosão das Mil Coroas | 60 | 100 mágico | Invoca o Santuário das Raízes por 5 rodadas. |
| Chuva de Folhas-Lança | 70 | 40 mágico | Acerta 3 vezes. |

### Planta · suportes (12)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Hino das Raízes | 20 | Invoca o Santuário das Raízes por 5 rodadas. |
| Resina nas Articulações | 30 | O adversário perde 50% de Agilidade por 3 rodadas. |
| Armadilha de Cipós | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Preso por 2 rodadas e perde 25% de Agilidade. |
| Armadilha de Pólen | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Envenenado. |
| Casca Compartilhada | 40 | Os 3 próximos golpes recebidos causam 25% menos dano. |
| Cipó Descascador | 40 | Arranca as proteções, o escudo e os bônus de defesa do adversário. Os 2 próximos golpes no adversário causam +25% de dano. |
| Círculo de Rebentos | 40 | Os 2 próximos aliados a entrar recuperam 25% do Vigor. |
| Fotossíntese de Poleiro | 40 | Recupera 25% do Vigor (50% no Santuário das Raízes). |
| Pétalas de Conquista | 40 | Só funciona no Santuário das Raízes. Os 2 próximos ataques causam +50% de dano. Recupera 10% do Vigor no fim de cada rodada, por 3 rodadas. |
| Pólen Desarmônico | 40 | Os 3 próximos golpes mágicos no adversário causam +25% de dano. |
| Raízes na Espora | 40 | O adversário perde 10% do Vigor por rodada e o usuário recupera o mesmo, por 3 rodadas. |
| Seiva de Ferro | 50 | Recebe 25% menos dano até sair de campo. Ignora redutores até sair de campo. |

### Sem elemento · suportes (11)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Concentração | 0 | Recupera 40 de fôlego. 50% de chance de tirar o estado negativo. |
| Terreiro Purificado | 20 | Limpa o terreiro: tira clima, santuário e as armadilhas do seu lado. Se tirou algo, recupera 20 de fôlego. |
| Cocoricó Desafiador | 30 | O adversário só pode atacar ou se concentrar por 3 rodadas. +25 na sua Torcida. |
| Guarda do Tatu | 30 | Age primeiro. No próximo golpe recebido, 50% menos dano e 25% do dano volta para quem bateu. |
| Passo Firme | 30 | Tira todos os redutores do usuário. +25% de Agilidade por 3 rodadas. |
| Coro das Dunas | 40 | Invoca a Tempestade de Areia por 5 rodadas. Os 2 próximos ataques causam +25% de dano. |
| Cuidado de Plumagem | 40 | Tira o estado negativo do bando inteiro. |
| Elo Regenerativo | 40 | Recupera 10% do Vigor no fim de cada rodada, por 4 rodadas. |
| Pólen Revigorante | 50 | Cura 25% do Vigor do bando inteiro. |
| Revide das Marés | 50 | O próximo golpe físico recebido causa 50% menos dano, não derruba e volta inteiro para quem bateu. |
| Jardim da Discórdia | 80 | Envenenamento garantido no adversário. O próximo ataque do adversário causa 25% menos dano. Invoca o Santuário das Raízes por 5 rodadas. |

### Terra · ataques (30)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Chute de Cascalho | 0 | 40 físico | +50% de dano em quem está Tonto. |
| Cabeçada de Basalto | 30 | 70 físico | +50% de dano se tiver mais Vigor (em %) que o adversário. |
| Costura Tectônica | 30 | 70 físico | +50% de dano se levou um golpe desde a última ação. |
| Impacto Blindado | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Lascas de Quartzo | 30 | 40 físico | Acerta 2 vezes. |
| Marreta de Barro | 30 | 60 físico | O adversário perde 50% de Agilidade por 2 rodadas. |
| Pedrada de Seiva | 30 | 60 físico | Recupera 50% do dano causado. |
| Pisada de Lastro | 30 | 100 físico | Sempre age por último. |
| Cinzel Quebra-Manto | 40 | 70 físico | Ignora 50% da defesa do adversário. |
| Giro do Bastão Dourado | 40 | 90 físico | 25% de chance de Tontura. |
| Martelo de Estratos | 40 | 80 físico | O próximo golpe físico no adversário causa +25% de dano. |
| Ombro de Cascalho | 40 | 80 físico | O próximo ataque do adversário causa 25% menos dano. |
| Passo do Peregrino | 40 | 70 físico | Os 2 próximos golpes físicos recebidos causam 25% menos dano. |
| Pisada de Ancoragem | 40 | 70 físico | O próximo golpe recebido causa 50% menos dano. |
| Prisão das Areias | 40 | 80 físico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Cerco das Pinças | 50 | 50 físico | Acerta de 1 a 5 vezes: cada acerto tem 50% de chance de puxar o próximo. |
| Pisão Sísmico | 50 | 80 físico | Na próxima rodada, o adversário age por último. |
| Colisão de Pedreira | 60 | 110 físico | Abaixo da metade do Vigor, gasta 30 de fôlego. |
| Lança de Obsidiana | 60 | 100 físico | Atravessa proteções, escudos e bônus de defesa. |
| Punho das Dunas | 60 | 90 físico | 50% de chance de Tontura. |
| Queda da Montanha | 70 | 120 físico | O bônus de dano do bastão vale o dobro neste golpe. |
| Sepultamento do Deserto | 80 | 130 físico | +50% de dano em quem está Preso. Invoca a Tempestade de Areia por 5 rodadas. |
| Grão de Pedra | 0 | 40 mágico | +50% de dano na Tempestade de Areia. |
| Lodo Pressurizado | 30 | 60 mágico | Os 2 próximos golpes mágicos no adversário causam +25% de dano. |
| Ondulação Rochosa | 40 | 80 mágico | +50% de dano se o adversário for mais ágil. |
| Pedra da Impaciência | 40 | 70 mágico | +100% de dano se o último golpe dele foi de suporte. |
| Fenda da Garganta | 50 | 90 mágico | 25% de chance de Tontura. |
| Tempestade Cristalina | 50 | 80 mágico | Invoca a Tempestade de Areia por 5 rodadas. |
| Erupção de Geodo | 70 | 130 mágico | Não pode ser usado duas vezes seguidas. |
| Veredito da Porta Fechada | 70 | 120 mágico | +50% de dano em quem tem o Selo da Cabana, e o Selo se desfaz. |

### Terra · suportes (19)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Tambor da Areia | 20 | Invoca a Tempestade de Areia por 5 rodadas. |
| Chassi de Argila | 30 | Os 4 próximos golpes mágicos recebidos causam 25% menos dano. |
| Fivelas de Reserva | 30 | Nenhum dos 2 próximos golpes recebidos tira mais que 25% do Vigor. |
| Muralha Escavada | 30 | O próximo golpe físico recebido causa 50% menos dano. |
| Ombreira de Cascalho | 30 | O próximo golpe físico recebido causa 25% menos dano, e o próximo ataque do usuário causa +50%. |
| Pedra de Revezamento | 30 | Troca por um aliado da reserva, que recebe todos os bônus do usuário. |
| Quebra-Ímpeto | 30 | O adversário perde 30 de fôlego. |
| Selo Antissutura | 30 | O adversário não recupera Vigor por 3 rodadas. O próximo golpe no adversário causa +25% de dano. |
| Areia nos Encaixes | 40 | O adversário perde 25% de Agilidade por 3 rodadas. Os 2 próximos golpes físicos no adversário causam +25% de dano. |
| Campo de Fendas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Tonto. |
| Coluna de Guarda | 40 | Os 3 próximos golpes recebidos causam 50% menos dano. Fica Preso por 3 rodadas: não troca nem esquiva. |
| Couraça de Lodo | 40 | Os 2 próximos golpes recebidos causam 50% menos dano. Perde 25% de Agilidade por 3 rodadas. |
| Couraça do Subsolo | 40 | Recebe 25% menos dano físico até sair de campo. |
| Fissura Absoluta | 40 | Só funciona se o adversário tiver um estado negativo. Os 2 próximos golpes no adversário causam +50% de dano. |
| Fúria da Bigorna | 40 | O próximo ataque físico causa +100% de dano. Até lá, os golpes recebidos causam +25%. |
| Ninho de Pedregulhos | 40 | Armadilha (3 cargas): o adversário que atacar ou entrar perde 10% do Vigor. |
| Pátio Sem Saída | 40 | O adversário fica Preso por 3 rodadas: não troca nem esquiva. Enquanto isso, perde 5% do Vigor por rodada. |
| Rebitagem de Emergência | 40 | Ganha um escudo de 25% do Vigor até ele quebrar. |
| Trono de Cascalho | 40 | Só funciona na Tempestade de Areia. Os 3 próximos ataques físicos causam +50% de dano. Os 2 próximos golpes recebidos causam 25% menos dano. |

### Água · ataques (19)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bico de Marola | 0 | 40 físico | +50% de dano em quem está Afogado. |
| Cauda de Ressaca | 20 | 60 físico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Pancada de Maré | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Pinçada da Ressaca | 30 | 70 físico | O próximo ataque do adversário causa 25% menos dano. |
| Açoite de Corredeira | 40 | 70 físico | O adversário perde 20 de fôlego (40 se estiver Afogado). |
| Fôlego de Ressaca | 40 | 70 físico | Rouba 10 de fôlego do adversário. |
| Quebra-Cais | 60 | 100 físico | Usa a Defesa Física no lugar do Ataque. +50% de dano se o adversário tiver mais fôlego que o usuário. |
| Punho da Fortaleza | 70 | 120 físico | Usa a Defesa Física no lugar do Ataque. O próximo golpe recebido causa 25% menos dano. |
| Gota Disparada | 0 | 40 mágico | Age primeiro. |
| Orvalho Cortante | 20 | 60 mágico | Na Chuva, recupera 10% do Vigor. |
| Arpejo da Ressaca | 30 | 70 mágico | Deixa o Eco Submerso por 2 rodadas: o próximo golpe mágico de Ar causa +25% de dano. |
| Coluna de Espuma | 30 | 60 mágico | 50% de chance de Afogamento. |
| Estalo das Brânquias | 30 | 70 mágico | +50% de dano se recuperou Vigor desde a última ação. |
| Pressão do Manancial | 30 | 70 mágico | +50% de dano em quem tem menos de 50 de fôlego. |
| Dilúvio Branquial | 50 | 90 mágico | Na Chuva, acerta 2 vezes (a 2ª com metade do dano). |
| Espiral de Monção | 50 | 90 mágico | +50% de dano se houver um clima ativo. |
| Vórtice Azul | 50 | 80 mágico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Prisão Abissal | 60 | 50 mágico | Afogamento garantido. Invoca a Chuva por 5 rodadas. |
| Tsunami de Bolhas | 70 | 120 mágico | +25% de dano na Chuva. |

### Água · suportes (14)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Canto das Nuvens | 20 | Invoca a Chuva por 5 rodadas. |
| Maré Entorpecente | 30 | Afogamento garantido no adversário. |
| Neblina de Contrafoco | 30 | Os 3 próximos ataques do adversário gastam 10 de fôlego a mais. |
| Névoa Protetora | 30 | O próximo golpe mágico recebido causa 50% menos dano. |
| Redoma de Orvalho | 30 | Imune a estados negativos por 4 rodadas. |
| Lama de Passagem | 40 | O adversário fica Preso por 3 rodadas: não troca nem esquiva. O adversário perde 25% de Agilidade por 3 rodadas. |
| Maré de Retirada | 40 | Troca por um aliado da reserva, que recupera 25% do Vigor. |
| Redemoinho Exaustivo | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Afogado. |
| Véu de Maré | 40 | Recebe 25% menos dano mágico até sair de campo. |
| Ária da Maré Eterna | 40 | Ganha um escudo de 25% do Vigor por 2 rodadas (50% se fechar uma melodia). |
| Banho Reparador | 50 | Cura 50% do Vigor do mais ferido do bando. |
| Banho Sereno | 50 | Recupera 25% do Vigor. Tira o estado negativo do usuário. |
| Maré da Consciência | 50 | Os 3 próximos ataques mágicos causam +25% de dano. Os 3 próximos golpes mágicos recebidos causam 25% menos dano. |
| Coroa de Aguaceiro | 60 | Invoca a Chuva por 5 rodadas. Recupera 10% do Vigor no fim de cada rodada de Chuva. |
<!-- fim GOLPES -->
