# Guia do combate (revisão de 22/12/2026, com as Rinhas novas de 23/12, a comida de 24/12 e as passivas de 01/01/2027)

Este é o documento em vigor sobre a Rinha: regras, números, golpes e passivas. O `BALANCEAMENTO.md` (29/11) fica só como histórico, menos as contas da XP do Bando, dos compadres, da captura e das grandes simulações (0.23.0 e 0.24.0), no fim dele.

**Números:** o que vem com # é o de criação, o mesmo da pasta do modelo e dos golpes. O lugar no Galetário é outro, e a tabela com os dois está no [galetocraft/LEIAME.md](galetocraft/LEIAME.md).

**Primeiras formas:** as dos oito iniciais, de Cinerim a Corvino (#033 a #040), usam os golpes da forma adulta, menos os três que são só dela, têm uma das passivas divididas e ainda não têm hábito: a ficha delas é provisória (ver [JOGABILIDADE.md](JOGABILIDADE.md)).

**Onde se mexe:** os 353 golpes, os hábitos e os climas ficam em `ferramentas/revisao_golpes.py`. Das 27 passivas, dos estados e de alguns golpes originais (de #019 a #032), lá fica só o texto: o número está no código (`Passivas.java`, `Especiais.java`, `Novatos.java` e `Rinha.java`, na pasta `rinha/`, e `dados/Regras.java`). Depois de mudar, rode nesta ordem: `python3 ferramentas/revisao_combate.py` (gera os dados do jogo), `python3 ferramentas/textos_dados.py` (leva os textos novos para `ferramentas/idiomas` e lista o que falta em inglês; escreva o inglês lá), `python3 ferramentas/idiomas.py` (põe os textos no jogo) e `python3 ferramentas/revisao_combate.py --guia` (atualiza as listas deste arquivo). Sem o segundo e o terceiro, o cartão continua com o texto antigo. Na maioria dos golpes, o texto do cartão nasce da mesma regra que o motor executa. Em uns 60 golpes, nas passivas, nos hábitos e nos estados, a frase é escrita à mão: ao mudar um número, mude a frase junto.

## Os números para guardar

| O quê | Valores usados |
|---|---|
| Porcentagens | 10, 25, 50 ou 100 |
| Exceção | 5% só no que se repete toda rodada ou se acumula; o veneno sobe 10 → 20 → 30 |
| Fôlego e poder | de 10 em 10 |
| Duração | "próximos ataques", "próximos golpes recebidos" ou "rodadas" |
| Climas e santuários | sempre 5 rodadas |

**Regra de ouro do poder:** `poder = fôlego + 50 − preço do efeito`. Quem faz mais, bate menos. Um golpe original da espécie (★) pode ganhar um extra. O poder é calculado, não escrito à mão.

**Regra de desenho:** cada golpe tem um gancho só, e nenhum golpe repete outro (o teste `RevisaoTest` reprova golpe igual).

## A rodada

1. Trocas, captura e comida acontecem antes dos golpes.
2. Quem tem mais Agilidade age antes e pode acertar 2 vezes (15% a 50% de chance; a segunda com metade do dano). "Age primeiro" passa na frente; "age por último" fica para trás. Todo ataque pode ser esquivado: 5% a 10% de chance, maior para o mais ágil.
3. Golpe gasta fôlego. Todo galeto entra com 100 e recupera 20 por rodada. A Concentração não gasta nada, dá +40 e tem 50% de chance de tirar o estado negativo.
4. Dano = poder × ataque ÷ (ataque + 1,5 × defesa) × fator do nível de quem ataca (0,25 no nível 1, 1 no 50, 1,5 no 100), com vantagem de elemento (×2), desvantagem (metade), clima, bônus e estados.
5. **Resguardo:** quem usa um golpe de apoio recebe metade do dano até agir de novo (0.28.0). Vale para os dois lados e multiplica por fora dos bônus. A Concentração é descanso, e não protege. Depois da rodada 30 ninguém mais se resguarda, para que dois galetos que só se cuidam não lutem para sempre.
6. No fim da rodada: estados, curas por rodada, climas e durações, nesta ordem. Quem entra no lugar de um galeto que caiu não sofre dano de estado nesse fim de rodada. Quem entra por troca sofre.

**Durações:**
- "2 próximos ataques" conta quando o galeto ataca. Usar um suporte não gasta.
- "2 próximos golpes recebidos" conta quando ele apanha.
- "2 rodadas" conta no fim de cada rodada, a partir da próxima. Clima, santuário e o que age no fim da rodada (cura, dreno, fôlego) já contam a rodada em que começaram.

**Bônus de golpes somam entre si.** Dano causado vai de −50% a +100%; dano recebido, de −50% a +50%. Passiva, clima, Embalo, Chamusca e proteção entram por fora, multiplicando.

**Nocaute duplo:** se os dois últimos galetos caem juntos, a vitória é do jogador.

**Preso:** não troca nem se esquiva; usa os golpes normalmente.

**Armadilhas:** ficam no terreiro do adversário e pegam quem atacar ou entrar. Cada disparo gasta 1 carga. Funcionam também contra indomado, que nunca troca.

## Quem vence quem

São oito elementos desde 27/12/2026, quando entraram **Gelo** e **Escuridão**. Cada um vence 3, perde para 3 e empata com 1. Entre os seis de antes nada mudou.

| Elemento | Vence (×2) | Perde para (metade) | Empata |
|---|---|---|---|
| Fogo | Planta, Ar, **Gelo** | Água, Terra, **Escuridão** | Elétrico |
| Água | Fogo, Terra, **Escuridão** | Planta, Elétrico, **Gelo** | Ar |
| Planta | Água, Elétrico, **Escuridão** | Fogo, Ar, **Gelo** | Terra |
| Terra | Fogo, Elétrico, **Gelo** | Água, Ar, **Escuridão** | Planta |
| Ar | Planta, Terra, **Escuridão** | Fogo, Elétrico, **Gelo** | Água |
| Elétrico | Água, Ar, **Gelo** | Planta, Terra, **Escuridão** | Fogo |
| **Gelo** | Água, Planta, Ar | Fogo, Terra, Elétrico | Escuridão |
| **Escuridão** | Fogo, Terra, Elétrico | Água, Planta, Ar | Gelo |

**Para guardar:** o Gelo congela o que vive e corre (rio, folha e asa) e quebra com calor e pancada (fogo, pedra e raio). A Escuridão é o espelho dele: engole as luzes (chama e raio) e manda debaixo da terra, mas perde para o céu aberto (o vento que leva as nuvens, a água que espelha a lua, o broto que fura o escuro).

- **Na roda do Galetário**, quem empata fica de frente um para o outro. É a roda de antes, com o Gelo no alto e a Escuridão embaixo.
- **O Nexo saiu do jogo** em 28/12/2026, a pedido do dono. Era só do Quetzalcocó, que agora é Ar e Planta e segue a conta de todos: leva 4× de Fogo e de Gelo, 2× de Ar, metade de Água, Planta e Terra e um quarto de Escuridão. Para ele não cair, a passiva ganhou o vento que desvia: na Ventania, golpe super eficaz causa 50% menos dano nele (Fogo e Gelo ficam em 2×, e Ar em 1×). Quem troca o clima vê os 4×. A Ascensão, o golpe que era de Nexo, virou de Ar com os mesmos números.
- **Escuridão tem cinco galetos** (os quatro primeiros decididos pelo dono em 27/12): Vagaló (Elétrico e Escuridão), Morcegalo (Ar e Escuridão), Alvorante (Ar e Escuridão), Cabacocó (Planta e Escuridão, no lugar de Planta e Terra) e o Corvéu, só de Escuridão. Os golpes dela estão na lista do fim.
- **Gelo tem um galeto**, o Cisnevão, que é o inicial dele. Desde 28/12 o elemento tem dez golpes: sete ataques e três suportes. O Corvéu entrou junto, como inicial de Escuridão. Escada, dicas, filtros e balaio já contam o Gelo.

**Por que esta combinação.** Para cada um dos seis ganhar uma vantagem e uma desvantagem, o que o Gelo vence tem de vencer a Escuridão. Com o Fogo derretendo o Gelo, sobram 10 combinações. Medida: o mesmo galeto veste um elemento de cada vez e enfrenta o elenco de hoje (nível 50, 1 contra 1).

| Quem vence o Gelo, com o Fogo | Gelo | Escuridão | Diferença |
|---|---|---|---|
| **Terra e Elétrico (a escolhida)** | 40,8% | 40,1% | 0,7 |
| Planta e Ar (planta vencendo gelo não faz sentido) | 42,3% | 41,9% | 0,4 |
| Água e Terra | 36,2% | 39,8% | 3,6 |
| Água e Ar | 47,4% | 40,2% | 7,2 |
| Água e Planta | 45,8% | 37,6% | 8,2 |
| Planta e Terra | 37,3% | 47,7% | 10,4 |
| Terra e Ar | 34,2% | 45,6% | 11,4 |
| Ar e Elétrico | 47,8% | 36,4% | 11,4 |
| Planta e Elétrico | 48,5% | 36,0% | 12,5 |
| Água e Elétrico | 51,2% | 31,9% | 19,3 |

Na mesma medida, com mais lutas: Fogo 40,7%, Água 44,7%, Planta 43,8%, Terra 44,5%, Ar 51,7%, Elétrico 40,4%, Gelo 40,6% e Escuridão 40,3%. Refaz com `ferramentas/simular_rinha.sh elementos 10`. A matriz fica em `ferramentas/completar_dados.py` (`com_gelo_e_escuridao`), e o teste `ElementosTest` reprova se algum elemento deixar de ter 3 e 3.

## Estados (um de cada vez)

| Estado | O que faz |
|---|---|
| Chamusca | perde 10% do Vigor por rodada e causa 25% menos dano |
| Envenenamento | perde 10% do Vigor por rodada; a cada 2 rodadas piora: 20%, depois 30% |
| Afogamento | em vez de recuperar 20 de fôlego por rodada, perde 20 |
| Tontura | 25% de chance de o golpe falhar; se for um ataque, ele perde Vigor |
| Choque | 25% de chance de perder a vez e 25% menos Agilidade |
| Congelamento | perde a próxima rodada e descongela. Golpe de Fogo derrete antes da hora. Quem acabou de descongelar não congela de novo por 3 rodadas |

Qualquer um deles facilita a captura do indomado, todos na mesma medida (+10 na conta da Pena).

## Climas e santuários (5 rodadas)

| Campo | Fortalece | Enfraquece | Extra |
|---|---|---|---|
| Ensolarado | Fogo +25%, Planta +10% | Água −25% | — |
| Chuva | Água +25%, Elétrico +10% | Fogo −25% | — |
| Ventania | Ar +25% | Planta −25% | galetos de Ar: +10% de Defesa Mágica |
| Tempestade de Areia | Terra +25% | Ar −25% | galetos de Terra: +10% de Defesa Física |
| Nevasca | Gelo +25% | Terra −25% | galetos de Gelo: +10% de Defesa Física |
| Santuário das Raízes | Planta +25% | — | galetos de Planta recuperam 5% do Vigor por rodada |
| Santuário dos Raios | Elétrico +25% | — | galetos Elétricos ganham +10 de fôlego por rodada |
| Santuário das Sombras | Escuridão +25% | — | galetos de Escuridão: +10% de Agilidade |

**Chuva do céu.** Se está chovendo em cima da roda, a Rinha já começa com Chuva, pelas mesmas 5 rodadas. Debaixo de telhado, na neve, no deserto e na primeira Rinha do jogador, não. A luta nunca muda o tempo do mundo.

## A mania de cada elemento

- **Fogo:** queima e se arrisca.
- **Água:** mexe no fôlego e bate com a defesa.
- **Planta:** suga e envenena.
- **Terra:** derruba, prende e quebra.
- **Ar:** corre, se esquiva e repete.
- **Elétrico:** carrega e emenda um golpe no outro.
- **Escuridão:** some de vista, espera a hora e dá o bote.
- **Gelo:** cobre de Geada, segura e congela.
- **Sem elemento:** joga para a torcida.

## Torcida

| Lance | Pontos |
|---|---|
| Golpe que o bando ainda não usou nesta Rinha | +20 |
| Super eficaz, golpe forte (metade do Vigor ou mais), acertar com 25% de Vigor ou menos, esquiva, estado, nocaute | +10 cada |
| Perder um galeto | +50 |

Com 100, acende o botão EMBALO!. Ligado, o próximo golpe de ataque age primeiro, causa +50% e não pode ser esquivado. O Mestre usa assim que a Torcida dele enche.

## Passivas

**Quem tem qual (01/01/2027, versão 0.23.0, pedido do dono).** Caipiras, Raçudos e primeiras formas dividem **oito passivas simples**, de uma frase: quem aprende uma reconhece em todos. De Campeão para cima, cada galeto tem a **dele**. O Kintsugema é o único Raçudo com passiva própria, porque dois golpes só dele gastam as Emendas de Ouro. No código, a dividida mora em `DIVIDIDAS` e quem a usa em `QUEM_DIVIDE`, os dois em `ferramentas/revisao_golpes.py`.

| Passiva | O que faz | Quem tem |
|---|---|---|
| **Osso Duro** | Uma vez por Rinha, aguenta com 1 de Vigor o golpe que o derrubaria. | Tartugalo, Castorocó, Morsgard |
| **Cura Ligeira** | Recupera 5% do Vigor por rodada. | Marulino, Oleana, Axococó, Medusíria |
| **Sangue Quente** | Abaixo da metade do Vigor, causa +50% de dano. | Salambrasa, Esporacus, Martélion |
| **Oportunista** | Causa +50% de dano em quem está abaixo da metade do Vigor. | Ventisco, Mariposocó, Morcegalo, Abissolume |
| **Bicada Dupla** | 50% de chance de bater duas vezes (a 2ª com metade do dano). | Trovim, Polvocó, Libelocó, Faíscocó |
| **Casca Grossa** | Golpe físico causa metade do dano nele. | Cinerim, Dunico, Cisneve, Carangocó, Taturico |
| **Pequeno Valente** | Causa +50% de dano em galeto mais pesado que ele. | Corvino, Garnaparte, Vagaló |
| **Espinhos** | Quem acerta um golpe físico nele perde 10% do Vigor. | Baiacó, Espinhocó, Quartzaló |

Quando uma passiva age, uma **fita com o nome dela** desce embaixo do cartão de quem a tem, dos dois lados. O Pirococó tem cena própria: cai, as cinzas esquentam, e ele levanta em chamas com o carimbo RENASCEU! (o Vigor com que volta é o do texto: 10%).

<!-- PASSIVAS: gerado -->
| Espécie | Passiva | O que faz |
|---|---|---|
| 001 Cinerim | Casca Grossa | Golpe físico causa metade do dano nele. |
| 002 Pirococó | Chama Reencarnada | Uma vez por Rinha, ao cair, o Pirococó renasce com 10% do Vigor e causa +25% de dano nos 3 próximos ataques. |
| 003 Marulino | Cura Ligeira | Recupera 5% do Vigor por rodada. |
| 004 Cocórrego | Maré de Refluxo | Guarda 25% do dano que leva. O próximo ataque dele que acertar devolve tudo. |
| 005 Oleana | Cura Ligeira | Recupera 5% do Vigor por rodada. |
| 006 Esporocó | Simbiose Venenosa | Ataques de Planta dela têm 25% de chance de Envenenamento. Sempre que o veneno fere o adversário, ela recupera 10% do Vigor. |
| 007 Dunico | Casca Grossa | Golpe físico causa metade do dano nele. |
| 008 Cocórak | Fúria do Deserto | Cada ataque físico gasta 5% do Vigor do Cocórak e causa +50% de dano. Na Tempestade de Areia, não gasta Vigor. |
| 009 Ventisco | Oportunista | Causa +50% de dano em quem está abaixo da metade do Vigor. |
| 010 Cocórion | Dançarino dos Ventos | +25% de esquiva. Depois de se esquivar, o próximo ataque causa +50% de dano. |
| 011 Trovim | Bicada Dupla | 50% de chance de bater duas vezes (a 2ª com metade do dano). |
| 012 Cocórvolt | Senhor da Tempestade | Um acerto Elétrico chama a nuvem; o seguinte derruba o raio: o adversário perde 10% do Vigor e fica em Choque. |
| 013 Cisneve | Casca Grossa | Golpe físico causa metade do dano nele. |
| 014 Cisnevão | Zero Absoluto | Cada golpe mágico que acerta deixa o adversário com Geada por 2 rodadas: ele recebe +25% de dano do bando inteiro e causa 25% menos. Trocar de galeto tira a Geada. |
| 015 Corvino | Pequeno Valente | Causa +50% de dano em galeto mais pesado que ele. |
| 016 Corvéu | Ilusão de Penas | Entra na Rinha com uma ilusão no lugar dele: o próximo golpe que levaria acerta nela e não causa dano. Quando ela se desfaz, o próximo ataque dele causa +50% de dano. |
| 017 Salambrasa | Sangue Quente | Abaixo da metade do Vigor, causa +50% de dano. |
| 018 Mariposocó | Oportunista | Causa +50% de dano em quem está abaixo da metade do Vigor. |
| 019 Axococó | Cura Ligeira | Recupera 5% do Vigor por rodada. |
| 020 Polvocó | Bicada Dupla | 50% de chance de bater duas vezes (a 2ª com metade do dano). |
| 021 Baiacó | Espinhos | Quem acerta um golpe físico nele perde 10% do Vigor. |
| 022 Carangocó | Casca Grossa | Golpe físico causa metade do dano nele. |
| 023 Tartugalo | Osso Duro | Uma vez por Rinha, aguenta com 1 de Vigor o golpe que o derrubaria. |
| 024 Libelocó | Bicada Dupla | 50% de chance de bater duas vezes (a 2ª com metade do dano). |
| 025 Espinhocó | Espinhos | Quem acerta um golpe físico nele perde 10% do Vigor. |
| 026 Castorocó | Osso Duro | Uma vez por Rinha, aguenta com 1 de Vigor o golpe que o derrubaria. |
| 027 Taturico | Casca Grossa | Golpe físico causa metade do dano nele. |
| 028 Garnaparte | Pequeno Valente | Causa +50% de dano em galeto mais pesado que ele. |
| 029 Quartzaló | Espinhos | Quem acerta um golpe físico nele perde 10% do Vigor. |
| 030 Morcegalo | Oportunista | Causa +50% de dano em quem está abaixo da metade do Vigor. |
| 031 Vagaló | Pequeno Valente | Causa +50% de dano em galeto mais pesado que ele. |
| 032 Esporacus | Sangue Quente | Abaixo da metade do Vigor, causa +50% de dano. |
| 033 Faíscocó | Bicada Dupla | 50% de chance de bater duas vezes (a 2ª com metade do dano). |
| 034 Martélion | Sangue Quente | Abaixo da metade do Vigor, causa +50% de dano. |
| 035 Medusíria | Cura Ligeira | Recupera 5% do Vigor por rodada. |
| 036 Morsgard | Osso Duro | Uma vez por Rinha, aguenta com 1 de Vigor o golpe que o derrubaria. |
| 037 Abissolume | Oportunista | Causa +50% de dano em quem está abaixo da metade do Vigor. |
| 038 Kintsugema | Emendas de Ouro | Cada golpe que aguenta vira uma Emenda de Ouro: recebe 10% menos dano por emenda (até 50%), até sair de campo. |
| 039 Orcarrasco | Passiva a escolher | Este galeto ainda não tem passiva: ela vai ser escolhida. |
| 040 Glacibala | Passiva a escolher | Este galeto ainda não tem passiva: ela vai ser escolhida. |
| 041 Karakanto | Laca Venenosa | Cada golpe físico recebido tem 25% de chance de deixar Envenenado quem bateu. Quem está Envenenado perde 25% de Agilidade enquanto ele estiver em campo. |
| 042 Cabacocó | Maldição do Lar Faminto | Ataques de Escuridão dele deixam o Selo da Cabana por 3 rodadas: o adversário perde 5% do Vigor por rodada e as curas dele valem metade. |
| 043 Frankocó | Instinto de Reconstrução | Uma vez por Rinha, quando um golpe o deixa abaixo da metade do Vigor, ele se costura e recupera 25%. |
| 044 Renacocó | Três Chamas da Vida | Tem 3 chamas por Rinha. No fim da rodada, queima uma e cura 10% do Vigor do mais ferido do Bando, em campo ou na reserva. |
| 045 Sirenocó | Partitura das Marés | Golpe mágico de Água, golpe mágico de Ar e suporte são notas. Com as três, em qualquer ordem, a melodia encanta o adversário: ele perde a próxima vez. |
| 046 Abissário | Passiva a escolher | Este galeto ainda não tem passiva: ela vai ser escolhida. |
| 047 Alectarion | Adaptação | Depois do primeiro golpe de um elemento, recebe 25% menos dano dele; depois do segundo, 50%. Golpe Neutro fura. Um estado negativo dura só 1 rodada, e depois não pega mais. Perde tudo ao sair de campo. |
| 048 Alvorante | Eclipse Total | Entra em campo com a Lua no céu. Ataque físico que acerta acende o Sol; mágico, a Lua. Com os dois, recupera 40 de fôlego, e o próximo ataque causa +100% de dano e ninguém esquiva. Se derrubar, o Eclipse continua. |
| 049 Vésperon | Asa Caída | Abaixo da metade do Vigor, a asa acorda: todo ataque físico que acerta ganha um golpe dela, com metade do dano, e nenhuma cura funciona nele. Uma vez por Rinha, o golpe que o derrubaria com a asa dormindo o deixa de joelhos, com 1 de Vigor. Sair de campo põe a asa para dormir. |
| 050 Quetzalcocó | Soberania dos Ventos Eternos | Ao entrar em campo pela primeira vez, chama uma Ventania sem fim. Na Ventania, golpes mágicos causam +10% de dano, os de Planta não enfraquecem e golpes super eficazes causam 50% menos dano nele. |
| 051 Wukocó | Bastão Indomável | Nenhum estado negativo pega nele. Cada golpe físico que acerta e cada estado negativo que tentam pôr nele fazem o bastão crescer: +25% de dano físico, depois +50%, até sair de campo. |
| 052 Nidhárok | Passiva a escolher | Este galeto ainda não tem passiva: ela vai ser escolhida. |
<!-- fim PASSIVAS -->

## Comida, marmita e adereço

O que ajuda um galeto na Rinha vem em três jeitos, que não se misturam. Os números ficam em `galetocraft_dados/itens.json`, e o jogo lê de lá; as frases, em `idiomas/itens.json`, são escritas à mão: ao mudar um número, mude a frase junto. O que cada um faz está em `rinha/Agrados.java` e, a comida, em `Rinha.comer`.

| Jeito | Quando age | Quantos |
|---|---|---|
| **Comida** | no meio da luta, pelo botão ITENS | duas por Rinha, nunca duas iguais |
| **Marmita** | vai com o galeto; ele come ao entrar em campo na próxima Rinha que vale, e ela acaba | uma por galeto, no lugar do adereço |
| **Adereço** | fica com o galeto em toda Rinha, até você tirar | um por galeto, no lugar da marmita |

| Item | Jeito | O que faz |
|---|---|---|
| Broa de Fubá | comida | devolve 50% do Vigor; gasta a vez |
| Caldo de Cana | comida | enche o fôlego; **não** gasta a vez |
| Chá de Boldo | comida | tira o estado negativo, devolve 25% do Vigor e protege de estado por 3 rodadas; gasta a vez |
| Angu Reforçado | marmita | +10% de Vigor |
| Pimenta-Malagueta | marmita | o primeiro ataque que acertar causa +25% de dano |
| Rapadura | marmita | 30 de fôlego por rodada, em vez de 20 |
| Guizo | adereço | os 3 primeiros ataques agem primeiro |
| Chapéu de Palha | adereço | o primeiro golpe que acertar nele causa 25% menos dano |
| Lenço no Pescoço | adereço | barra o primeiro estado negativo |
| Botina | adereço | +20% de Agilidade; nenhuma armadilha pega nele e ele nunca fica Preso |
| Matraca | adereço | +50 de Torcida quando ele entra |
| Caneleira de Chumbo | adereço | ganha o dobro de XP e fica com 25% menos Agilidade |
| Cofrinho de Barro | adereço | dobra os Grãos da vitória; não muda nada na luta |

### Os 30 itens de combate (31/12, versão 0.22.0)

O dono pediu pelo menos 20 itens de combate, "cada um com efeitos únicos e exclusivos", e aprovou os 30 da lista um a um. Os números estão em `galetocraft_dados/itens.json`; de onde cada um vem, em `povos/*.json` (campo `guarda`), `chefoes.json`, `achados.json`, `premios.json` e `comercio.json`. A regra `DeOndeVemTest` confere que nenhum item fica sem caminho e que o texto dele diz o lugar certo.

**Para carregar** (23 adereços: um por galeto, ficam com ele até você tirar):

| Item | O que faz | De onde vem |
|---|---|---|
| Cantil de Couro | Com menos de 25% do Vigor, ele bebe sozinho e recupera 25%. Uma vez por Rinha. | Vença o rival da vila do Nilo para ganhar. |
| Tambor Taiko | Tum, tum, TUM! De cada 3 ataques dele, o terceiro causa +50% de dano. | Vença o rival da vila do Japão Antigo para ganhar. |
| Espelho de Obsidiana | O estado negativo que pegar nele pega também em quem o causou. | Vença o rival da vila do Yucatán para ganhar. |
| Chifre de Banquete | Cada adversário que ele derruba devolve 25% do Vigor dele. | Vença o rival da vila do Fiorde para ganhar. |
| Antolhos de Couro | +50% de dano, mas ele só usa o primeiro golpe que escolheu até sair de campo. | Vença o rival da vila da Estepe para ganhar. |
| Poncho de Lhama | Todo golpe dói 25% menos, mas ele não usa golpes de suporte. | Vença o rival da vila dos Andes para ganhar. |
| Ampulheta | O clima que ele chama dura o dobro: 10 rodadas em vez de 5. | Vença o rival da vila da Pérsia para ganhar. |
| Sombrinha de Papel | Chuva, areia, nevasca e ventania não machucam nem enfraquecem ele. | Vença o rival da vila do Vietnã para ganhar. |
| Luneta de Capitão | Mostra o golpe que o adversário vai usar nesta rodada. | Vença o rival da vila de Samoa para ganhar. |
| Óculos de Aviador | Ninguém esquiva dos golpes dele. | Vença o rival da Vila do Amanhã para ganhar. |
| Dominó de Osso | Se ele derruba com sobra, o resto do dano cai no próximo que entrar. | Vem dos chefões de ouro e dos tesouros enterrados. |
| Bumerangue | O primeiro ataque depois de entrar em campo bate de novo, com metade da força. | Vem dos chefões de prata e dos portais em ruínas. |
| Máscara de Baile | O primeiro golpe forte contra o elemento dele bate como um golpe comum. | Vem dos chefões de ouro e das mansões da floresta. |
| Caixinha de Música | Se ele cair, o próximo galeto já entra no EMBALO. | Vem dos chefões de ouro e das bibliotecas das fortalezas. |
| Fieira de Bombinhas | Se ele cair, as bombinhas tiram 25% do Vigor de quem o derrubou. | Vem dos chefões de prata e dos postos de saqueadores. |
| Gongo de Bronze | Quando ele entra em campo, o susto tira 20 de Fôlego do adversário. | Vem dos chefões de prata e das cidades ancestrais. |
| Cata-vento | Uma vez por Rinha, trocar para ele não gasta a sua vez. | Vem dos chefões de bronze e das Câmaras do Desafio. |
| Âncora de Bolso | Quando ele bate por último na rodada, causa +25% de dano. | Vem dos chefões de bronze e dos navios naufragados. |
| Cuia de Mate | Quando ele usa Concentração, também recupera 10% do Vigor. | Vem dos chefões de bronze e dos iglus. |
| Trevo de Quatro Folhas | Dobra a sorte dos golpes dele: chance de 25% vira 50%. | Vem dos chefões de bronze e dos templos da selva. |
| Pedra de Amolar | Golpe fraco contra o elemento do adversário bate com a força inteira. | Vem dos chefões de prata e das minas abandonadas. |
| Moeda de Duas Caras | Os golpes dele usam sempre a maior força que ele tem: a física ou a mágica. | Vem dos chefões de prata e dos bastiões do Nether. |
| Pipa de Combate | Com o Fôlego cheio, o golpe dele causa +25% de dano. | Vem dos chefões de prata e das cidades do End. |

**Para usar no meio da Rinha** (7, pelo botão ITENS; duas coisas por Rinha, nunca duas iguais):

| Item | O que faz | De onde vem |
|---|---|---|
| Sais de Cheiro | Acorda um galeto que caiu, com metade do Vigor. | Vem dos chefões de ouro e das terras com dono. |
| Sopa de Pedra | Devolve 50% do Vigor de um galeto que está no banco. | Ponha uma pedra para assar na fogueira! |
| Disco Riscado | Obriga o adversário a repetir o último golpe. Não gasta a vez. | Vem das ruínas e das masmorras. |
| Limão em Conserva | No adversário, o que tinha subido desce, e o que tinha descido sobe. | Feito com garrafa, 2 bagas brilhantes e alga seca; também nas pirâmides do deserto e em ninhos do seco. |
| Quebra-queixo | Gruda no bico do adversário, que fica 3 rodadas sem golpe de suporte. | Não gasta a vez. |
| Tinta de Lula | O próximo ataque do adversário tem 50% de chance de errar. | Não gasta a vez. Vem da pescaria. |
| Gengibre Cristalizado | O próximo golpe dele não gasta Fôlego. Não gasta a vez. | À venda nos botequins das vilas e em ninhos da mata. |

**Detalhes que decidem nos 30:**
- **Gastam a vez:** Sais de Cheiro, Sopa de Pedra e Limão em Conserva. **Não gastam:** Disco Riscado, Quebra-queixo, Tinta de Lula e Gengibre.
- **Sais e Sopa** pedem para escolher um galeto do banco: a tela mostra só quem pode receber.
- **Bombinhas** podem derrubar quem derrubou: aí caem os dois, e os dois lados mandam outro.
- **Cantil** bebe depois do golpe, e só se o galeto ficou de pé.
- **Dominó** passa a sobra para o próximo que entrar, seja qual for.
- **Antolhos** trava no primeiro golpe escolhido, ataque ou suporte; a Concentração continua liberada. Trocar de galeto solta.
- **Moeda** compara a força física com a mágica do galeto e usa a maior; a defesa do outro lado continua sendo a do tipo do golpe.
- **Luneta** mostra o golpe numa plaquinha em cima do Vigor do adversário, antes de você escolher.
- Todo item que age aparece: a figura 3D dele salta de quem o carrega, com som e brilho próprios (`client/golpe/ItemNoAr`).

**Detalhes que decidem nos itens de antes:**
- **Onde vale:** no mato, contra o rival, contra galista, no treino e na revanche de Mestre, e na estreia. Na escada, no espantalho e na Noite dos nove é só galeto contra galeto: o botão ITENS fica apagado, o adereço não age e a marmita não se gasta.
- O adversário nunca usa item.
- Quem come fica exposto: ele come antes e o outro lado golpeia depois. O Caldo é a exceção: bebeu, continua na vez.
- **Guizo:** cada ataque gasta um dos três toques, mesmo que erre; suporte não gasta. Contra outro "age primeiro", ou contra o Embalo do outro lado, decide a Agilidade.
- **Pimenta e Chapéu** esperam um golpe que acerte. Pimenta entra por fora dos bônus, como o Embalo.
- **Lenço** não se gasta quando outra proteção já barrou o estado.
- **Botina** só pula armadilha ruim: o ninho que cura o seu lado continua valendo.
- **Matraca:** uma por lado em cada Rinha. Com a Torcida cheia, ela espera. Quem foge devolve os 50.
- O Vigor que veio de comida não conta para a volta por cima nem para vencer com folga na Cartela.
- Numa Rinha de três, cada galeto come a marmita dele quando entra. Quem não entrou guarda a sua.

**Quanto cada um pesa.** Pontos de vitória a mais, medidos com o motor do jogo (`ferramentas/simular_rinha.sh itens 400`), sempre no mesmo nível: um contra um no mato e três contra três no treino com Mestre. Nas três colunas de cada lado, níveis 12, 25 e 50. Para comparar: sem nada, o jogador do simulador vence 65%, 58% e 62% no mato e 81%, 65% e 74% contra Mestre.

| Item | Mato 12 | Mato 25 | Mato 50 | Mestre 12 | Mestre 25 | Mestre 50 |
|---|---|---|---|---|---|---|
| Broa de Fubá | +8,8 | +3,6 | +3,7 | +5,2 | +3,5 | +2,6 |
| Caldo de Cana | 0 | +0,4 | +2,5 | 0 | +1,3 | +2,9 |
| Chá de Boldo | +1,1 | +2,4 | +1,3 | +2,1 | +4,4 | +2,7 |
| Angu Reforçado | +3,4 | +2,3 | +2,4 | +4,6 | +4,2 | +3,2 |
| Pimenta-Malagueta | +1,7 | +2,6 | +3,5 | +2,9 | +4,4 | +4,4 |
| Rapadura | 0 | +0,4 | +1,9 | 0 | +1,0 | +3,3 |
| Guizo | −0,1 | +1,8 | +2,4 | +1,5 | +3,8 | +5,3 |
| Chapéu de Palha | +1,4 | +1,6 | +2,8 | +2,9 | +4,2 | +4,2 |
| Lenço no Pescoço | +1,2 | +2,0 | +1,3 | +2,4 | +6,1 | +3,7 |
| Botina | +2,3 | +2,1 | +2,4 | +3,5 | +3,5 | +2,8 |
| Matraca | +1,7 | +2,4 | +2,9 | +0,6 | +1,8 | +1,8 |
| Angu, Broa e Chá juntos | +13,5 | +9,2 | +8,0 | +9,8 | +11,7 | +9,3 |

**Quanto pesam os 30 da 0.22.0** (`ferramentas/simular_rinha.sh itens 200`; no treino com Mestre, os três do bando levam o mesmo item, o que exagera o efeito):

| Item | Mato 12 | Mato 25 | Mato 50 | Mestre 12 | Mestre 25 | Mestre 50 |
|---|---|---|---|---|---|---|
| Cantil de Couro | +7,8 | +3,8 | +1,7 | +6,8 | +4,7 | +3,1 |
| Tambor Taiko | +5,3 | +3,6 | +2,4 | +4,5 | +5,1 | +3,4 |
| Espelho de Obsidiana | +1,6 | +2,3 | +0,8 | +1,1 | +3,1 | +2,8 |
| Chifre de Banquete | 0 | 0 | 0 | +6,1 | +4,8 | +3,9 |
| Antolhos de Couro | +15,0 | +10,3 | +8,1 | +9,1 | +10,2 | +7,3 |
| Poncho de Lhama | +10,0 | +7,0 | +5,9 | +8,4 | +9,0 | +9,3 |
| Ampulheta | 0 | 0 | 0 | 0 | 0 | 0 |
| Sombrinha de Papel | +0,3 | +0,3 | +0,4 | +0,5 | +0,6 | +0,6 |
| Luneta de Capitão | 0 | 0 | 0 | 0 | 0 | 0 |
| Óculos de Aviador | +3,8 | +2,1 | +2,3 | +4,7 | +5,2 | +4,9 |
| Dominó de Osso | 0 | 0 | 0 | +2,0 | +3,2 | +6,4 |
| Bumerangue | +3,4 | +3,8 | +4,9 | +3,6 | +6,3 | +6,7 |
| Máscara de Baile | +2,2 | +2,7 | +3,6 | +3,4 | +5,8 | +5,9 |
| Caixinha de Música | 0 | 0 | 0 | +3,9 | +6,0 | +6,9 |
| Fieira de Bombinhas | +12,2 | +8,2 | +7,8 | +9,7 | +11,6 | +11,6 |
| Gongo de Bronze | 0 | +0,4 | +2,3 | 0 | +0,9 | +1,0 |
| Cata-vento | 0 | 0 | 0 | 0 | 0 | 0 |
| Âncora de Bolso | +4,5 | +2,7 | +2,2 | +4,0 | +3,4 | +3,3 |
| Cuia de Mate | 0 | +0,1 | +0,9 | 0 | +0,3 | +2,0 |
| Trevo de Quatro Folhas | +0,3 | +0,3 | +0,7 | +0,3 | +0,9 | +1,1 |
| Pedra de Amolar | +0,3 | +4,2 | +2,7 | +1,1 | +7,5 | +6,6 |
| Moeda de Duas Caras | 0 | +0,1 | +0,3 | +0,1 | +0,1 | 0 |
| Pipa de Combate | +9,5 | +3,5 | +3,4 | +8,1 | +5,9 | +5,3 |
| Sais de Cheiro | 0 | 0 | 0 | +5,5 | +6,6 | +7,4 |
| Sopa de Pedra | 0 | 0 | 0 | 0 | 0 | 0 |
| Disco Riscado | +1,2 | +1,3 | +4,1 | +1,3 | +2,0 | +2,3 |
| Limão em Conserva | −0,5 | −0,3 | +0,2 | −0,4 | −0,7 | −0,3 |
| Quebra-queixo | 0 | +0,2 | 0 | −0,3 | 0 | +0,1 |
| Tinta de Lula | +1,2 | +3,3 | +5,4 | +1,5 | +1,5 | +2,9 |
| Gengibre Cristalizado | 0 | +0,2 | +3,7 | 0 | +1,0 | +3,6 |

- **Os três mais fortes** são os Antolhos, as Bombinhas e o Poncho, acima do teto de 8 pontos combinado para adereço. Os números deles são os que o dono aprovou na lista, e por isso ficaram; baixar é mudar uma linha em `itens.json`.
- **Zero não quer dizer inútil.** O simulador não troca de galeto por conta própria, não usa a informação da Luneta e não monta time em volta de um clima: Cata-vento, Luneta, Ampulheta e Sopa de Pedra só mostram o que valem na mão de gente.
- **O Quebra-queixo** ia gastar a vez e tirava 7 pontos de quem o usava. Agora não gasta.

O teto combinado é de 8 pontos para adereço e 10 para marmita: item ajuda, mas não ganha luta sozinho. Caldo e Rapadura crescem com o nível, porque dependem de golpe caro: até o 35 mudam pouco; no 40 já dão perto de +1 no mato e de +2 contra Mestre.

## Como o adversário joga

**Hábitos.** Cada espécie tem um jeito de brigar, escrito na aba Adversário da Rinha e no Galetário (para quem já encontrou a espécie). Vale para o indomado e para os galetos dos Mestres. Fora do hábito, ele se cura quando está mal, se concentra quando falta fôlego ou ataca ao acaso. Indomado muito novo, que ainda não aprendeu os golpes do hábito, ataca ao acaso.

<!-- HABITOS: gerado -->
| Espécie | Jeito de brigar |
|---|---|
| 001 Cinerim | à espera da ficha do dono |
| 002 Pirococó | Abre chamando o Ensolarado. No sol, usa sempre o golpe mais forte. |
| 003 Marulino | à espera da ficha do dono |
| 004 Cocórrego | Se protege do tipo de golpe que acabou de levar. Alterne físico e mágico. |
| 005 Oleana | à espera da ficha do dono |
| 006 Esporocó | Se você está sem estado negativo, tenta te envenenar. |
| 007 Dunico | à espera da ficha do dono |
| 008 Cocórak | Só quer o golpe mais caro: junta fôlego parado até poder usar. |
| 009 Ventisco | à espera da ficha do dono |
| 010 Cocórion | Quando você cai abaixo da metade do Vigor, mergulha com o golpe mais forte. |
| 011 Trovim | à espera da ficha do dono |
| 012 Cocórvolt | Se você está em Choque, solta o golpe mais forte. |
| 013 Cisneve | à espera da ficha do dono |
| 014 Cisnevão | Cobre você de Geada e guarda fôlego até poder soltar a Aurora de Diamante. Troque de galeto para tirar a Geada antes. |
| 015 Corvino | à espera da ficha do dono |
| 016 Corvéu | Refaz a ilusão sempre que ela some e ataca de trás dela. Fure com golpes que acertam mais de uma vez. |
| 017 Salambrasa | Se você está com Chamusca, morde e te prende em campo. |
| 018 Mariposocó | Primeiro te deixa com um estado negativo, depois usa o golpe mais forte. |
| 019 Axococó | Sem Chuva, chama a Chuva antes de qualquer coisa. |
| 020 Polvocó | Depois de apanhar, some de vista. O ataque seguinte dele sempre sai primeiro. |
| 021 Baiacó | Primeiro infla, depois estoura em quem bateu nele. Use golpe mágico enquanto ele está cheio. |
| 022 Carangocó | Teimoso: repete o mesmo golpe até você trocar de galeto. |
| 023 Tartugalo | Sem pressa: abaixo da metade do Vigor, se fecha no casco e só depois volta a bater. |
| 024 Libelocó | Depois de apanhar, tenta sair do alcance antes de atacar de novo. |
| 025 Espinhocó | Abre com uma armadilha e só depois ataca. |
| 026 Castorocó | Construtor: refaz a proteção sempre que ela acaba. Quebre com vários golpes seguidos. |
| 027 Taturico | Abaixo da metade do Vigor, se enrola na casca entre um ataque e outro. |
| 028 Garnaparte | Abre com o Canto Imperial e depois só quer saber do golpe mais forte. |
| 029 Quartzaló | Alterna os elementos: depois de Terra vem Elétrico, depois de Elétrico vem Terra. |
| 030 Morcegalo | Quando você cai abaixo da metade do Vigor, sente o cheiro de sangue e só usa o golpe mais forte. |
| 031 Vagaló | Se você está sem estado negativo, tenta te deixar em Choque. |
| 032 Esporacus | Só revida de verdade: depois de apanhar, usa o golpe mais forte. |
| 033 Faíscocó | Tem fôlego de sobra e não economiza: usa sempre o golpe mais forte que puder. |
| 034 Martélion | Entra desafiando: você só consegue atacar. Abaixo da metade do Vigor, só usa o golpe mais forte. |
| 035 Medusíria | Se você está sem estado negativo, dança até te deixar em Choque. |
| 036 Morsgard | Levanta a muralha para deixar você lento e depois morde com as duas presas. |
| 037 Abissolume | Acende a luz para te prender e depois morde. Quem troca antes da luz escapa. |
| 038 Kintsugema | Junta 3 Emendas de Ouro e devolve tudo na Maré de Ouro. Termine antes ou se proteja do golpe mágico. |
| 039 Orcarrasco | Quando você cai abaixo da metade do Vigor, vem para a Execução. |
| 040 Glacibala | Abaixo da metade do Vigor, canta para se curar. |
| 041 Karakanto | Só ataca com o palco armado: arma uma armadilha e, com ela no chão, usa o golpe mais forte. Varra o terreiro para atrasá-lo. |
| 042 Cabacocó | Põe o Selo da Cabana em você e depois solta o golpe mais forte. Troque para se livrar do Selo. |
| 043 Frankocó | Abaixo da metade do Vigor, fica furioso: só usa o golpe mais forte. |
| 044 Renacocó | Abaixo da metade do Vigor, para de atacar e se cura. |
| 045 Sirenocó | Canta a melodia inteira: um golpe de Água, um de Ar e um suporte. Derrube-a antes da terceira nota. |
| 046 Abissário | Primeiro prende você na pinça, depois solta a maré. Troque de galeto antes de ele fechar a pinça. |
| 047 Alectarion | Estudioso: primeiro se adapta ao seu elemento, depois junta fôlego e solta o golpe mais forte. Bata com golpe Neutro ou troque por um galeto de outro elemento. |
| 048 Alvorante | Alterna físico e mágico. No Eclipse Total, solta o golpe mais forte. Derrube-o antes ou troque por quem aguenta magia. |
| 049 Vésperon | Duelista: primeiro uiva e acorda a asa, depois vem com o golpe mais forte. Bata nele enquanto uiva. |
| 050 Quetzalcocó | Na Ventania, prepara o Cataclismo Celeste. Troque o clima para enfraquecê-lo. |
| 051 Wukocó | Exibido: com o bastão pequeno, usa golpes baratos. No tamanho máximo, perde uma rodada se gabando e depois só solta o golpe mais forte. |
| 052 Nidhárok | Só quer o golpe mais caro: junta fôlego parado até poder usar. |
<!-- fim HABITOS -->

**Turmas do mato (0.28.0).** Quem desafia um galeto que anda em turma enfrenta todos, um de cada vez, na ordem de quem está mais perto. Nunca vêm mais do que os galetos que a pessoa leva, e só depois que ela tem um no nível 10. Eles não trocam no meio da luta. A Pena só serve no último, e cada um que cai dá XP, Têmpera e os despojos dele. Quem foge deixa a turma livre onde ela estava.

**Kit automático.** Quem não escolheu os golpes leva a Concentração, os golpes que o hábito pede, os ataques mais novos até somar 3 e o suporte mais novo. Antes eram só os 4 últimos aprendidos, e um Vagaló de nível 50 saía com um ataque fraco e três suportes que o indomado nem usa.

**Mestres que pensam (0.28.0).** Com 0 a 2 Plumas, a pessoa encontra os Mestres de sempre: o hábito do galeto ou um ataque ao acaso. Com 3 a 5, em 15 de cada 100 vezes o Mestre faz a conta e dá o golpe de mais dano; com 6 ou mais, em 30. Vale no treino, na cadeira e para os galistas de passagem (`comandantes.json`). A Escada já tinha os degraus dela.

**Mestres.** O trio tem dois parceiros do elemento dele, sem repetir, e um coringa Caipira ou Raçudo na reserva, que vence um elemento que vence o do Mestre. O Mestre Terreiro não tem elemento: traz três quaisquer, sem coringa. Em desvantagem de elemento, o Mestre chama o galeto de volta e manda outro melhor: até 2 vezes por treino, só depois que o galeto agiu uma vez, nunca antes de demonstrar o golpe e nunca se ele estiver Preso. A troca acontece antes dos golpes, então o seu golpe acerta quem entrou.

## Têmpera

- Cada galeto derrotado dá **+10 de Têmpera** no atributo mais alto da espécie dele, para cada galeto seu que entrou em campo.
- Cada atributo guarda até **100**, que valem +5 na ficha (0,5 × √Têmpera). É um tempero: ajuda, mas não decide luta sozinho.
- Quer treinar Agilidade? Procure espécies ágeis. A ficha do galeto mostra a Têmpera de cada atributo.

## XP

- **Venceu:** quem entrou em campo ganha a XP da vitória. O resto do Bando assistiu e ganha a metade; o jogador pode desligar essa divisão. Quem está na Caixa não ganha.
- **Quanto vale:** `3 × (25 + 15 × o maior dos dois níveis) × raridade × ajuste`. O "3 ×" é da 0.21.0: subir de nível estava difícil demais. O ajuste é 1 contra alguém do mesmo nível e muda 3% por nível de diferença, de 0,5 (ele é bem mais fraco) a 1,5 (bem mais forte). Assim o mato, que para no 50, continua valendo depois disso (24/12, resposta do dono: "Pagar melhor no mato").
- **Um trio paga os três.** Cada galeto que o Mestre, o galista ou o espantalho traz conta como uma vitória, como já contava na Têmpera.
- **Capturou com a Pena:** espécie nova no Galetário vale uma vitória inteira contra aquele galeto; repetida, 50% de uma conta menor, que só olha o nível dele: captura não custa luta. A divisão é a mesma, e fora da Rinha o primeiro do Bando conta como quem lutou. O recém-capturado não ganha.
- **Espigas e Milho Dourado** (0.21.0): dão XP, ou um nível inteiro, sem Rinha nenhuma. Vencer uma Rinha no mundo tem 25% de chance de deixar uma Espiga Pequena.
- **Trabalhar também ensina** (0.21.0): cada serviço na base vale 1% de uma vitória contra um Caipira do nível dele.
- **Não paga ninguém:** Rinha de nível fixo e desafio sem XP. Derrota e fuga também não.
- **Cartela do terreiro:** três em linha dá a cada um do Bando a XP de vencer um Caipira do nível do mais forte dele, depois da cena final. Só carimba Rinha que dá XP e que vai até o fim. Quem está no nível 100 não ganha.
- Os números ficam em `galetocraft_dados/xp_bando.json`. Quantas vitórias isso dá por nível está no fim do `BALANCEAMENTO.md`.

## Depois da Rinha

Na vitória e na derrota, a tela fecha na hora e o jogador já sai andando. A arena fica de pé por uns 7 segundos: quem caiu vê estrelas, levanta e sacode as penas. Se quem venceu tem uma Pena, o indomado fica tonto por 8 segundos (a Lenda, por 20) e a Pena tem uma última tentativa; depois ele corre para o mato e não luta mais nem pode ser capturado. O seu volta para o Bando; o do adversário volta para o dono. Quem venceu canta, e a arquibancada festeja. Captura, fuga e Rinha interrompida acabam direto, sem cena.

## Rinhas com regra própria (23/12)

O motor da luta é sempre o mesmo. Muda quem vem, como ele joga e o que a vitória paga.

| Rinha | Quem vem | O que muda | O que paga |
|---|---|---|---|
| Estreia do inicial | 1 Caipira sem vantagem de elemento, com 85% do Vigor | a tela ensina uma coisa por vez; com metade do Vigor ou menos, a Pena pega com certeza | XP e Têmpera |
| Treino com Mestre | o trio dele, no nível do mais forte do seu Bando | ele mostra o golpe que você escolheu | XP, Têmpera e o golpe; na primeira vitória, a pluma dele |
| Galista de passagem | 2 galetos, na média de nível dos três que lutam por você | — | XP, Têmpera e um segredo |
| Mestre na cadeira | o trio dele, no nível do mais forte do seu Bando | um dos dois motes da noite, ou nenhum | XP e Têmpera na primeira vitória da noite contra ele |
| Noite dos nove | 3 dos 9 Mestres, sorteados, um depois do outro | todos no nível 50, dos dois lados, com cópias | a festa, o cordel com o seu nome e um presente, à sua escolha entre os dos três vencidos |
| Escada do galinheiro | um trio sorteado, no nível do seu Bando: metade a média dos três que lutam por você, metade o mais forte deles | a cada trecho o jogo escolhe galetos mais raros e joga melhor | o recorde e a cor da fita; na primeira vez de cada cor, um desenho para o estandarte |
| Espantalho | a cópia do trio do dono | joga como um Mestre, mesmo com o dono fora | XP e Têmpera na primeira vitória do dia contra cada dono, tenha ele quantos espantalhos tiver |

**O que é da luta do chefe é dele.** O couro do Nidhárok, a zanga dos chefões e a nuvem do Wukocó não podem ser roubados, arrancados nem virados do avesso. Os bônus que o chefe ganha lutando podem. Travar o último golpe dele também funciona: ele solta outro. A Concentração ninguém trava.

**Um contra um na porta.** No *Ô de casa!*, quem espera na fila não conta como aliado de quem luta: golpes e passivas que olham para o time do outro lado só enxergam quem está em campo.

**Os dez motes** (cada Mestre oferece dois por noite, iguais para todos; em cinco noites ele passa por todos):

| Mote | Regra, para os dois lados |
|---|---|
| Só Caipira | só luta galeto Caipira |
| Só um elemento | só luta galeto do elemento do Mestre; o do Mestre Terreiro muda a cada noite |
| Dois de cada lado | dois galetos em vez de três |
| Porteira fechada | ninguém troca; só entra outro quando um cai |
| Só no bico | só golpe de ataque e Concentração |
| Torcida quente | as duas Torcidas começam em 50 |
| Chuva sem fim | Chuva até o fim; nenhum outro clima pega. O Mestre que teria o Cocórrego leva a Sirenocó: dois Cocórregos na chuva se curam sem parar e a luta não acaba |
| Sem repetir | o mesmo golpe não sai duas vezes seguidas |
| Meio fôlego | todo galeto entra em campo com 50 de fôlego |
| Devagar na frente | quem tem menos Agilidade age primeiro |

**Compadres de espiga.** Dois galetos do Bando dividem uma espiga de milho e cada um aprende um golpe do outro. Só passa golpe simples: ataque com poder até 60 ou suporte de até 35 de fôlego. Cada galeto guarda um golpe assim; dividir de novo troca o antigo. A conta do limite está no `BALANCEAMENTO.md`.

**Amigo na arquibancada.** Até três amigos sentam no feno do seu lado. Cada um grita uma vez por Rinha, o que vale +10 na Torcida. Se você vencer, o Bando de quem gritou ganha metade da XP (no máximo a de vencer um Caipira do nível do mais forte dele), desde que ele tenha sentado antes da metade da luta. Contra o espantalho de outro jogador, o grito conta. Na Rinha entre jogadores, quando existir, não vai contar.

## Rinha acelerada

O botão ▶▶, ao lado da Ajuda, passa as mensagens mais rápido em todas as Rinhas (cerca de 2 segundos por rodada em vez de 6). A escolha fica guardada no computador do jogador (`config/galetocraft_rinha_acelerada.txt`).

## Medição

Feita com `ferramentas/simular_rinha.sh`, que usa o motor do jogo: 1 contra 1 entre as 24 espécies de 22/12, no mesmo nível, 40 lutas por par. Quem luta escolhe sempre o golpe de maior efeito imediato, então suportes de plano longo valem mais na mão de uma pessoa do que aqui.

**Ritmo** ("antes" é o combate de antes de 22/12)

| Nível | Rodadas: antes → agora | Lutas que acabam em 1 rodada: antes → agora |
|---|---|---|
| 12 | 4,2 → 4,4 | 3% → 2% |
| 25 | 2,6 → 2,9 | 18% → 11% |
| 50 | 2,4 → 2,6 | 35% → 24% |

**Suportes no 3 contra 3 (nível 50, medido na primeira parte da revisão):** abrir a luta com um suporte aumenta a chance de vencer em 33% dos casos; antes, 18%. Na média, atacar logo ainda é melhor.

**Força de cada galeto:** a grande simulação, galeto por galeto, está no [BALANCEAMENTO.md](BALANCEAMENTO.md) (01/01/2027). Em resumo, de quanto em 100 Rinhas cada um vence, somando duelo, mato e 3 contra 3 nos níveis 12, 25 e 50:

<!-- FAIXAS: da grande simulação -->
| Raridade | Do mais fraco ao mais forte | Média |
|---|---|---|
| Caipiras | 26 a 39 | 34 |
| Raçudos | 36 a 50 | 43 |
| Campeões | 52 a 59 | 55 |
| Encantados | 52 a 66 | 60 |
| Lendas | 82 a 84 | 83 |
<!-- fim FAIXAS -->

A média de cada raridade fica bem acima da anterior. Só as pontas se encostam: o Caipira mais forte empata com o Raçudo mais fraco, e o Campeão mais forte vence mais do que o Encantado mais fraco.

**Jogador contra o indomado do mesmo nível** (com os hábitos): o jogador vence 62% no nível 12, 55% no 25 e 58% no 50. Antes dos hábitos e do kit novo era 59%, 54% e 53%: eles dão personalidade, não dificuldade.

**Treino com os Mestres (nível 25, bando sorteado):** a troca em desvantagem baixa a vitória do jogador de 67% para 61%, com 0,7 troca por treino.

## O que ainda falta ou pede decisão

**Escuridão (27/12): quem a carrega, decidido pelo dono.** Medido contra as outras 28 espécies (1 contra 1, antes → depois):

| Galeto | Elementos | O que mudou nos golpes | Nível 12 | Nível 25 | Nível 50 |
|---|---|---|---|---|---|
| Vagaló | Elétrico e Escuridão | **Bote no Breu** no 21 e **Luz Apagada** no 44, dois golpes novos; a Corrente de Evasão passou do 21 para o 33 | 18% → 20% | 24% → 28% | 23% → 33% |
| Morcegalo | Ar e Escuridão | Rasante Ressonante e Ruído Branco viraram de Escuridão | 40% → 43% | 42% → 51% | 48% → 51% |
| Alvorante | Ar e Escuridão | Noite ao Meio-Dia virou de Escuridão | 64% → 66% | 63% → 64% | 60% → 77% |
| Cabacocó | Planta e Escuridão (era Planta e Terra) | **Vulto na Janela** no 9, **Vela Soprada** no 21 e **Troco no Escuro** no 44, três golpes novos; Ruído Branco no 13; Pátio Sem Saída e Veredito da Porta Fechada viraram de Escuridão | 69% → 67% | 55% → 60% | 60% → 48% |

- **O Cabacocó entrou depois** (a linha dele compara com os outros três já prontos). Saíram da grade dele quatro golpes de Terra por nível: Lodo Pressurizado, Tambor da Areia, Pedra da Impaciência e Ondulação Rochosa. Ficaram o Ninho de Pedregulhos (47) e os três de Terra que ele já treinava com Mestre.
- **No nível 50 o Cabacocó cai por causa da roda, não dos golpes:** agora apanha em dobro de Planta, e só empata com ela. Contra Terra e Elétrico ele manda. Quem quiser cobrir a falha treina com o Mestre o Sopro de Cinzas, o Cone de Vácuo ou a Aurora do Zênite. Na média dos três níveis (58%), continua com os outros Campeões.
- **Vagaló, Morcegalo e Alvorante não perderam golpe.** Os golpes de Escuridão que não são assinatura entram no treino dos quatro, para quem não os tem por nível. O Colapso Sonoro do Morcegalo continua de Ar: de Escuridão, ele chegaria a 60% no nível 50.
- **Quem sentiu:** os de Fogo, Terra e Elétrico, que a Escuridão vence, caem até 9 pontos (Quartzaló, Salambrasa, Faíscocó e Frankocó); os de Água e Ar sobem até 4.
- **Reajustado por causa disso**, para cada luta continuar na faixa de antes: na estreia, o Pirococó encontra o Espinhocó e o Cocórvolt encontra o Axococó (o Vagaló e o Morcegalo passaram a ter vantagem sobre eles); o Kimulimuli chama o Mariposocó e tem Vigor de 5 galetos; o Paniki chama o Castorocó; na Noite dos nove, o trio do Vagaló leva o Cocórrego como coringa, e o Frankocó entra no lugar do Cabacocó no trio do Mestre Cascalho; e a casa da mata passou de 2 para 2,5 galetos de Vigor.
- **O que já conta a Escuridão:** o balaio da manhã, a Cartela, os filtros da Caixa e da Galolpeteca, a estátua, os coringas dos Mestres e da escada.
- **O que continua com os seis de antes:** a Lenda. (O estandarte e os Mestres passaram a nove na 0.27.0.) O clima, o santuário e os Mestres de Gelo e Escuridão chegaram na 0.16.0.

**As cinco fichas do dono (28/12):** Wukocó (agora Lenda), Karakanto, Alvorante, Cisnevão e Corvéu lutam como está nas fichas deles ([Wukocó](FICHA_WUKOCO.md), [Karakanto](FICHA_KARAKANTO.md), [Alvorante](FICHA_ALVORANTE.md), [Cisnevão](FICHA_CISNEVAO.md) e [Corvéu](FICHA_CORVEU.md)). As medidas estão no fim do [BALANCEAMENTO.md](BALANCEAMENTO.md). O Alectarion (#032) também luta como está na ficha dele ([Alectarion](FICHA_ALECTARION.md)). A Cartela ainda não pede vitória sobre galeto de Gelo, porque só o Cisnevão tem esse elemento e ele é raro no mato: a meta entra quando houver mais um. **A decidir com o dono:** se Gelo e Escuridão ganham clima, santuário e Mestre.

**Pedido pelo dono em 24/12:** refazer os itens. A comida da Rinha, a marmita e o adereço estão na seção deles, acima; os efeitos e os números são proposta, medida com o motor, e esperam o olhar dele.

**Decidido pelo dono em 23/12:** Renacocó com 160 de Vigor.

**Decidido pelo dono em 22/12:** ritmo mais longo (fórmula sem o ×1,2), Renacocó com o Bico Luminar mais tarde, tamanhos de #019 a #024 e nocaute duplo com vitória do jogador.

**Espera o dono:**

1. **A força das cinco fichas novas**, medida no fim do [BALANCEAMENTO.md](BALANCEAMENTO.md): o Wukocó ficou acima do Quetzalcocó, o Corvéu no topo dos Encantados, e o Karakanto caiu. O Alvorante, que também tinha caído, já foi ajustado.
2. **Rinha entre jogadores.** Falta escolher as regras: 3 contra 3, níveis iguais ou como estão, e se vale XP e Têmpera. Aposta não entra no jogo, em Rinha nenhuma.

## Os 353 golpes

<!-- GOLPES: gerado -->
### Ar · ataques (24)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Asa Riscante | 0 | 25 físico | Acerta 2 vezes. |
| Bicada Turbilhão | 30 | 70 físico | +25% de dano a cada uso seguido (até +100%). |
| Corte de Corrente | 30 | 70 físico | Na Ventania, age primeiro. |
| Pluma de Corte | 30 | 70 físico | Não pode ser esquivado. |
| Chute dos Céus | 40 | 80 físico | 25% de chance de Tontura. |
| Estocada da Alvorada | 40 | 80 físico | Age primeiro se o Sol não estiver no céu. |
| Lâminas de Vento | 40 | 80 físico | 50% de chance de acertar 2 vezes (a 2ª com metade do dano). |
| Rasante Pacificador | 40 | 70 físico | Os 2 próximos ataques do adversário causam 25% menos dano. |
| Salto da Nuvem Dourada | 40 | 70 físico | Age primeiro. +25% de esquiva por 2 rodadas. |
| Rasgo de Altitude | 50 | 80 físico | +50% de esquiva por 1 rodada. |
| Dança dos Vendavais | 60 | 100 físico | Os 2 próximos ataques causam +25% de dano. +25% de Agilidade por 2 rodadas. |
| Queda do Falcão | 60 | 100 físico | +50% de dano em quem está abaixo da metade do Vigor. |
| Julgamento dos Céus | 80 | 150 físico | +25% de dano se tiver pelo menos 50% mais Agilidade que o adversário. |
| Sopro Circular | 0 | 40 mágico | +50% de dano na Ventania. |
| Assobio Rasante | 20 | 60 mágico | O adversário perde 10 de fôlego. |
| Espinho de Pressão | 30 | 70 mágico | +50% de dano se o adversário tiver menos fôlego que o usuário. |
| Pluma Vazia | 30 | 70 mágico | +50% de dano se o golpe deixar o usuário com menos de 50 de fôlego. |
| Colapso Sonoro | 40 | 70 mágico | 50% de chance de Tontura. |
| Contraponto dos Ventos | 40 | 80 mágico | O próximo ataque do adversário causa 25% menos dano (50% se usar o Eco Submerso). |
| Pena de Eco | 40 | 70 mágico | No fim da próxima rodada, o eco repete 50% do dano. |
| Cone de Vácuo | 50 | 90 mágico | +50% de dano se houver um clima ativo, e o clima acaba. |
| Ascensão | 60 | 60 mágico | +50% de Ataque Mágico e de Agilidade até sair de campo (até 2 vezes). |
| Cataclismo Celeste | 60 | 100 mágico | Na Ventania, ignora 25% da defesa. |
| Aurora do Zênite | 70 | 110 mágico | Tira o estado negativo do usuário. |

### Ar · suportes (15)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Assobio dos Quatro Ventos | 20 | Invoca a Ventania por 5 rodadas. |
| Corrente de Evasão | 30 | +25% de esquiva por 3 rodadas. Cada esquiva devolve 20 de fôlego. |
| Túnel de Retorno | 30 | Age primeiro. Troca por um aliado da reserva, que entra com +25% de Agilidade por 2 rodadas. |
| Vórtice de Passagem | 30 | Varre as armadilhas do seu lado. Troca por um aliado da reserva. |
| Brisa Despertadora | 40 | Tira o estado negativo do usuário ou de um aliado da reserva. Quem se curou ganha +25% de Agilidade por 2 rodadas. |
| Caçada Cortavento | 40 | O próximo ataque age primeiro e causa +50% de dano. |
| Dança do Zênite | 40 | Só funciona na Ventania. +50% de Agilidade por 3 rodadas. +25% de esquiva por 3 rodadas. |
| Escolta das Nuvens | 40 | O próximo aliado a entrar ganha +25% de esquiva e de Agilidade por 3 rodadas. |
| Passo de Vendaval | 40 | +50% de Agilidade até sair de campo. |
| Redemoinho de Penas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar perde 20 de fôlego. |
| Rugido de Sufoco | 40 | Os 3 próximos ataques do adversário causam 25% menos dano. |
| Sol Parado | 40 | Age primeiro. O próximo golpe recebido causa 50% menos dano. O Eclipse Total vale por 2 ataques. |
| Tempestade Interior | 40 | Só funciona na Ventania. Os 3 próximos ataques causam +50% de dano. |
| Ruído de Barragem | 50 | Tontura garantida no adversário. |
| Vácuo de Eco | 50 | Só funciona na Ventania. Os 2 próximos golpes mágicos no adversário causam +50% de dano. |

### Elétrico · ataques (22)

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
| Choque dos Rebites | 50 | 90 físico | +50% de dano se o próximo ataque do adversário estiver mais caro. |
| Coração da Última Tempestade | 70 | 120 físico | +25% de dano se levou um golpe desde a última ação. Nesse caso, também ganha um escudo de 10% do Vigor. |
| Martelo do Trovão | 70 | 110 físico | +50% de dano na Chuva. |
| Arco de Faísca | 0 | 40 mágico | Recupera 10 de fôlego. |
| Fio de Ionização | 30 | 60 mágico | Os 2 próximos golpes mágicos no adversário causam +25% de dano. |
| Pulso Condutor | 30 | 70 mágico | O próximo ataque age primeiro. |
| Círculo Voltaico | 40 | 80 mágico | +50% de dano se o golpe anterior também foi Elétrico. |
| Estalo Voltaico | 40 | 40 mágico | Acerta 2 vezes. |
| Faíscas do Geodo | 40 | 80 mágico | 25% de chance de Tontura. |
| Dança Voltaica | 50 | 80 mágico | 50% de chance de Choque. |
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
| Arco de Interferência | 40 | Por 3 rodadas, o adversário começa a rodada sem recuperar fôlego. |
| Campo de Centelhas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica em Choque. |
| Cortina Cintilante | 40 | Troca por um aliado da reserva, que recebe 50% menos dano no próximo golpe. |
| Ferrugem de Espora | 40 | Os 3 próximos golpes físicos no adversário causam +25% de dano. |
| Pico Voltaico | 40 | Só funciona no Santuário dos Raios. Os 3 próximos ataques mágicos causam +50% de dano. +25% de Agilidade por 3 rodadas. |
| Polaridade de Retorno | 40 | No próximo golpe mágico recebido, 25% menos dano e metade do dano volta para quem bateu. |
| Sinal de Revezamento | 40 | O próximo aliado a entrar causa +25% de dano nos 3 primeiros ataques. |
| Descarga Sináptica | 50 | Os 2 próximos ataques acertam mais 1 vez, com metade do dano. |

### Escuridão · ataques (16)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Carta na Manga | 0 | 40 físico | +50% de dano se o último ataque do adversário não acertou o usuário. |
| Bote no Breu | 30 | 70 físico | +50% de dano em quem está com um estado negativo. |
| Rasante Ressonante | 30 | 60 físico | O próximo ataque causa +50% de dano. |
| Mordida Abissal | 40 | 80 físico | +50% de dano em quem está Preso. |
| Voo Noturno | 40 | 80 físico | Age primeiro. |
| Devorador de Trevas | 50 | 80 físico | Recupera 50% do dano causado. |
| Luz Apagada | 50 | 80 físico | +50% de esquiva por 1 rodada. |
| Queda do Abismo | 70 | 110 físico | Atravessa proteções, escudos e bônus de defesa. |
| Maré Abissal | 80 | 130 físico | Afogamento garantido em quem está Preso. |
| Revoada do Eclipse | 80 | 130 físico | Acerta 2 vezes se tiver uma ilusão (a 2ª com metade do dano). |
| Três Quedas | 80 | 130 físico | Acerta 3 vezes, cada queda mais forte: 20, 40 e 70 de poder. |
| Vulto na Janela | 30 | 70 mágico | O próximo ataque do adversário causa 25% menos dano. |
| Troco no Escuro | 40 | 80 mágico | +50% de dano se levou um golpe desde a última ação. |
| Vela Soprada | 40 | 80 mágico | +50% de dano em quem está abaixo da metade do Vigor. |
| Veredito da Porta Fechada | 70 | 120 mágico | +50% de dano em quem tem o Selo da Cabana, e o Selo se desfaz. |
| Noite ao Meio-Dia | 80 | 130 mágico | No Eclipse Total, atravessa proteções, escudos e bônus de defesa. |

### Escuridão · suportes (9)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Cai a Noite | 20 | Invoca o Santuário das Sombras por 5 rodadas. |
| Ruído Branco | 30 | O próximo ataque do adversário causa 50% menos dano. |
| Fumaça e Espelhos | 40 | Por 3 rodadas, os ataques do adversário têm 25% de chance de errar. |
| Luz que Chama | 40 | O adversário fica Preso por 2 rodadas: não troca nem esquiva. Os 2 próximos golpes no adversário causam +25% de dano. |
| Ordem de Abordagem | 40 | Os 3 próximos ataques causam +25% de dano. O próximo ataque age primeiro. |
| Presságio | 40 | Cria uma ilusão: o próximo golpe recebido acerta nela. Não pode ser usado duas vezes seguidas. |
| Pátio Sem Saída | 40 | O adversário fica Preso por 3 rodadas: não troca nem esquiva. Enquanto isso, perde 5% do Vigor por rodada. |
| Truque Trocado | 40 | Age primeiro. Troca por um aliado da reserva, que entra com uma ilusão. |
| Uivo da Véspera | 40 | Acorda a asa caída na hora, mesmo sem estar ferido. Invoca o Santuário das Sombras por 5 rodadas. |

### Fogo · ataques (33)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bico de Brasas | 0 | 40 físico | +50% de dano em quem está com Chamusca. |
| Bico Luminar | 20 | 60 físico | Recupera 25% do dano causado. |
| Espora Incandescente | 30 | 70 físico | 25% de chance de Chamusca. |
| Fogo-Fátuo | 30 | 60 físico | 25% de chance de Chamusca. Garantida se tiver uma ilusão. |
| Toque da Brasa | 30 | 70 físico | O próximo golpe de suporte gasta 20 de fôlego a menos. |
| Arrasto Magmático | 40 | 70 físico | +100% de dano em quem está com Chamusca, e a Chamusca passa. |
| Brasa de Rebate | 40 | 80 físico | No próximo golpe recebido, metade do dano volta para quem bateu. |
| Dentada de Carvão | 40 | 70 físico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Galope de Carvão | 40 | 70 físico | Quanto menos Vigor o usuário tem, mais forte: até +100% de dano. |
| Garra de Escória | 40 | 70 físico | O adversário perde 10% do Vigor por rodada, por 2 rodadas. |
| Investida das Três Caudas | 40 | 90 físico | Deixa a Brasa Regeneradora por 2 rodadas: o próximo golpe físico diferente que acertar recupera 10% do Vigor. |
| Rastro das Caudas | 40 | 30 físico | Acerta 3 vezes. |
| Asa da Aurora | 50 | 70 físico | Quem tem menos Vigor no bando recupera 10%. |
| Chicote da Aurora | 50 | 90 físico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Garra Vulcânica | 50 | 80 físico | Os 2 próximos golpes físicos no adversário causam +25% de dano. |
| Quebra-Forja | 60 | 100 físico | Quebra proteções, escudos e bônus de defesa antes de bater: +50% de dano se havia algum. |
| Espeto da Fuga | 70 | 120 físico | +25% de dano por aliado caído (até +100%). |
| Erupção de Vapor | 80 | 110 físico | 50% de chance de Chamusca. |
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
| Ruína Abissal | 80 | 50 mágico | Acerta 3 vezes. |

### Fogo · suportes (25)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Chamado do Meio-Dia | 20 | Invoca o Ensolarado por 5 rodadas. |
| Cinza nos Olhos | 30 | Rouba 25 de Torcida do adversário. O próximo ataque do adversário causa 25% menos dano. |
| Cinzas da Discórdia | 30 | Chamusca garantida no adversário. |
| Guarda da Primeira Luz | 30 | O próximo estado negativo não pega e volta para o adversário. |
| Pacto da Retomada | 30 | O próximo aliado a entrar recupera 25% do Vigor quando acertar o primeiro ataque. |
| Retorno de Cinzas | 30 | O próximo golpe físico recebido causa 25% menos dano e deixa Chamusca em quem bateu. |
| Asas da Vigília | 40 | O próximo golpe que fosse derrubar o usuário o deixa com 1 de Vigor. |
| Brasa Compartilhada | 40 | Dá 25% do próprio Vigor, e o aliado da reserva com menos Vigor recupera 50%. |
| Chama Reparadora | 40 | Passa o estado negativo do usuário para o adversário. Sem estado, recupera 25% do Vigor. |
| Coração de Duas Chamas | 40 | Os 2 próximos ataques causam +50% de dano. Cada um custa 10% do Vigor. |
| Descanso na Brasa | 40 | Recupera 50% do Vigor. O usuário fica com Chamusca. |
| Forja das Esporas | 40 | Os 3 próximos ataques físicos causam +25% de dano. O próximo golpe físico recebido causa 25% menos dano. |
| Fornalha Resguardada | 40 | Os 3 próximos golpes mágicos recebidos causam 25% menos dano. Imune a Chamusca por 3 rodadas. |
| Manto da Fornalha | 40 | Só funciona no Ensolarado. Os 2 próximos golpes recebidos causam 50% menos dano. Imune a Chamusca por 3 rodadas. |
| Ninho das Cinzas | 40 | Ninho por 4 rodadas: quem estiver em campo do seu lado recupera 5% do Vigor em cada uma, mesmo depois de trocar. |
| Ninho de Passagem | 40 | O aliado da reserva com menos Vigor ganha um escudo de 25% do Vigor até ele quebrar. |
| Oração do Retorno | 40 | O próximo aliado a entrar recebe 50% menos dano nos 2 próximos golpes. |
| Reacender | 40 | Recupera 25% do Vigor (50% no Ensolarado). |
| Sentença | 40 | O adversário só pode atacar ou se concentrar por 2 rodadas. Os 2 próximos golpes no adversário causam +25% de dano. |
| Somos Todos Esporacus! | 40 | +25 na sua Torcida. Os 2 próximos aliados a entrar causam +50% de dano no primeiro ataque. |
| Alvorada Purificadora | 50 | Tira o estado negativo do bando inteiro. Quem tem menos Vigor no bando recupera 25%. |
| Armadura de Brasa | 50 | Por 4 rodadas, cada golpe que acertar o usuário tira 10% do Vigor de quem bateu. |
| Fogo de Amparo | 50 | Recupera 25% do Vigor. O próximo golpe recebido causa 25% menos dano. |
| Coro das Três Chamas | 60 | Cura 10% do Vigor do bando inteiro. +25 na sua Torcida. |
| Juramento da Fênix | 70 | Uma vez por Rinha: um aliado caído volta para a reserva com 50% do Vigor. Custa 50% do Vigor do Renacocó. |

### Gelo · ataques (10)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Espora de Granizo | 40 | 30 físico | Acerta 3 vezes. |
| Estocada do Inverno | 40 | 80 físico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Impacto Glacial | 50 | 80 físico | 25% de chance de Congelamento. |
| Lasca de Gelo | 0 | 40 mágico | +50% de dano em quem perdeu Agilidade. |
| Sopro Polar | 20 | 60 mágico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Voo Glacial | 20 | 60 mágico | Age primeiro. |
| Estalactite | 30 | 60 mágico | 25% de chance de Congelamento. |
| Dorso de Iceberg | 40 | 80 mágico | O próximo golpe recebido causa 25% menos dano. |
| Avalanche | 50 | 90 mágico | +50% de dano se agir depois do adversário. |
| Aurora de Diamante | 80 | 120 mágico | Congelamento garantido em quem está com Geada. |

### Gelo · suportes (5)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Primeira Neve | 20 | Invoca a Nevasca por 5 rodadas. |
| Espelho de Gelo | 40 | No próximo golpe mágico recebido, 50% menos dano e metade do dano volta para quem bateu. |
| Guarda da Aurora | 40 | Por 3 rodadas, quem estiver em campo do seu lado recebe 25% menos dano, mesmo depois de trocar. |
| Muralha do Fiorde | 40 | Ganha um escudo de 25% do Vigor por 3 rodadas. O adversário perde 25% de Agilidade por 3 rodadas. |
| Inverno nos Ossos | 50 | Congelamento garantido no adversário. |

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
| Silêncio do Selo | 40 | O último golpe do adversário fica travado por 3 rodadas. |

### Planta · ataques (20)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Chicotada de Talos | 0 | 40 físico | +50% de dano em quem está Envenenado. |
| Ferrão de Trepadeira | 20 | 60 físico | 25% de chance de Envenenamento. |
| Casco de Bromélia | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Espinho Venenoso | 30 | 40 físico | Envenenamento garantido. |
| Espora de Bronze | 30 | 70 físico | Tira os redutores do usuário e o solta, se estiver Preso. |
| Ferrão de Laca | 30 | 60 físico | 50% de chance de Envenenamento. Garantido se o adversário for menos ágil. |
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

### Planta · suportes (13)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Hino das Raízes | 20 | Invoca o Santuário das Raízes por 5 rodadas. |
| Resina nas Articulações | 30 | O adversário perde 50% de Agilidade por 3 rodadas. |
| Armadilha de Cipós | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Preso por 2 rodadas e perde 25% de Agilidade. |
| Armadilha de Pólen | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Envenenado. |
| Casca Compartilhada | 40 | Os 3 próximos golpes recebidos causam 25% menos dano. |
| Cipó Descascador | 40 | Arranca as proteções, o escudo e os bônus de defesa do adversário. Os 2 próximos golpes nele causam +25% de dano. |
| Círculo de Rebentos | 40 | Os 2 próximos aliados a entrar recuperam 25% do Vigor. |
| Fotossíntese de Poleiro | 40 | Recupera 25% do Vigor (50% no Santuário das Raízes). |
| Pétalas de Conquista | 40 | Só no Santuário das Raízes. Os 2 próximos ataques causam +50% de dano. Recupera 10% do Vigor no fim das 3 próximas rodadas. |
| Pólen Desarmônico | 40 | Os 3 próximos golpes mágicos no adversário causam +25% de dano. |
| Raízes na Espora | 40 | O adversário perde 10% do Vigor por rodada e o usuário recupera o mesmo, por 3 rodadas. |
| Teatro de Fios | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar perde 50% de Agilidade por 2 rodadas. |
| Seiva de Ferro | 50 | Recebe 25% menos dano até sair de campo. Ignora redutores até sair de campo. |

### Sem elemento · suportes (11)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Concentração | 0 | Recupera 40 de fôlego. 50% de chance de tirar o estado negativo. |
| Terreiro Purificado | 20 | Limpa o terreiro: tira clima, santuário e as armadilhas do seu lado. Se tirou algo, recupera 20 de fôlego. |
| Cocoricó Desafiador | 30 | O adversário só pode atacar ou se concentrar por 3 rodadas. +25 na sua Torcida. |
| Guarda do Tatu | 30 | Age primeiro. No próximo golpe recebido, 50% menos dano e 25% do dano volta para quem bateu. |
| Passo Firme | 30 | Tira todos os redutores do usuário e o solta, se estiver Preso. +25% de Agilidade por 3 rodadas. |
| Coro das Dunas | 40 | Invoca a Tempestade de Areia por 5 rodadas. Os 2 próximos ataques causam +25% de dano. |
| Cuidado de Plumagem | 40 | Tira o estado negativo do bando inteiro. |
| Elo Regenerativo | 40 | Recupera 10% do Vigor no fim das 4 próximas rodadas. |
| Pólen Revigorante | 50 | Cura 25% do Vigor do bando inteiro. |
| Revide das Marés | 50 | O próximo golpe físico recebido causa 50% menos dano e não derruba. Esse dano volta para quem bateu. |
| Jardim da Discórdia | 80 | Deixa o adversário Envenenado. O próximo ataque dele causa 25% menos dano. Invoca o Santuário das Raízes por 5 rodadas. |

### Terra · ataques (37)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Chute de Cascalho | 0 | 40 físico | +50% de dano em quem está Tonto. |
| Bico de Baioneta | 30 | 70 físico | No próximo golpe físico recebido, 25% menos dano e metade do dano volta para quem bateu. |
| Cabeçada de Basalto | 30 | 70 físico | +50% de dano se tiver mais Vigor (em %) que o adversário. |
| Costura Tectônica | 30 | 70 físico | +50% de dano se levou um golpe desde a última ação. |
| Impacto Blindado | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Lascas de Quartzo | 30 | 40 físico | Acerta 2 vezes. |
| Marreta de Barro | 30 | 60 físico | O adversário perde 50% de Agilidade por 2 rodadas. |
| Pedrada de Seiva | 30 | 60 físico | Recupera 50% do dano causado. |
| Pisada de Lastro | 30 | 100 físico | Sempre age por último. |
| Cinzel Quebra-Manto | 40 | 70 físico | Ignora 50% da defesa do adversário. |
| Giro do Bastão Dourado | 40 | 80 físico | O bastão cresce 2 tamanhos de uma vez. |
| Giro do Casco | 40 | 80 físico | Usa a Defesa Física no lugar do Ataque. +50% de dano se agir depois do adversário. |
| Golpe de Martelo | 40 | 80 físico | 25% de chance de Tontura. |
| Martelo de Estratos | 40 | 80 físico | O próximo golpe físico no adversário causa +25% de dano. |
| Ombro de Cascalho | 40 | 80 físico | O próximo ataque do adversário causa 25% menos dano. |
| Passo do Peregrino | 40 | 70 físico | Os 2 próximos golpes físicos recebidos causam 25% menos dano. |
| Pena-Lâmina | 40 | 80 físico | +50% de dano se o adversário for de um elemento a que ele já se adaptou. |
| Pisada de Ancoragem | 40 | 70 físico | O próximo golpe recebido causa 50% menos dano. |
| Prisão das Areias | 40 | 80 físico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Cerco das Pinças | 50 | 50 físico | Acerta de 1 a 5 vezes: cada acerto tem 50% de chance de puxar o próximo. |
| Pisão Sísmico | 50 | 80 físico | Na próxima rodada, o adversário age por último. |
| Colisão de Pedreira | 60 | 110 físico | Abaixo da metade do Vigor, gasta só 30 de fôlego. |
| Lança de Obsidiana | 60 | 100 físico | Atravessa proteções, escudos e bônus de defesa. |
| Punho das Dunas | 60 | 90 físico | 50% de chance de Tontura. |
| Ato Final | 70 | 100 físico | Dispara na hora todas as armadilhas que estão no terreiro do adversário. |
| Avante, Meu Bando! | 70 | 120 físico | +10% de dano por aliado de pé na reserva (até +50%). |
| Queda da Montanha | 70 | 120 físico | Com o bastão no tamanho máximo, não pode ser esquivado. |
| Oitava Volta | 80 | 130 físico | Bate com o elemento que mais machuca o adversário, entre Terra e os elementos a que ele já se adaptou. |
| Sepultamento do Deserto | 80 | 130 físico | +50% de dano em quem está Preso. Invoca a Tempestade de Areia por 5 rodadas. |
| Grão de Pedra | 0 | 40 mágico | +50% de dano na Tempestade de Areia. |
| Caco de Porcelana | 30 | 80 mágico | Usa a Defesa Mágica no lugar do Ataque. |
| Lodo Pressurizado | 30 | 60 mágico | Os 2 próximos golpes mágicos no adversário causam +25% de dano. |
| Ondulação Rochosa | 40 | 80 mágico | +50% de dano se o adversário for mais ágil. |
| Pedra da Impaciência | 40 | 70 mágico | +100% de dano se o último golpe do adversário foi de suporte. |
| Fenda da Garganta | 50 | 90 mágico | 25% de chance de Tontura. |
| Tempestade Cristalina | 50 | 80 mágico | Invoca a Tempestade de Areia por 5 rodadas. |
| Erupção de Geodo | 70 | 130 mágico | Não pode ser usado duas vezes seguidas. |

### Terra · suportes (22)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Tambor da Areia | 20 | Invoca a Tempestade de Areia por 5 rodadas. |
| Chassi de Argila | 30 | Os 4 próximos golpes mágicos recebidos causam 25% menos dano. |
| Fivelas de Reserva | 30 | Nenhum dos 2 próximos golpes recebidos tira mais que 25% do Vigor. |
| Muralha Escavada | 30 | O próximo golpe físico recebido causa 50% menos dano. |
| Ombreira de Cascalho | 30 | O próximo golpe físico recebido causa 25% menos dano. Depois dele, o próximo ataque do usuário causa +50%. |
| Pedra de Revezamento | 30 | Troca por um aliado da reserva, que recebe todos os bônus do usuário. |
| Quebra-Ímpeto | 30 | O adversário perde 30 de fôlego. |
| Selo Antissutura | 30 | O adversário não recupera Vigor por 3 rodadas. O próximo golpe no adversário causa +25% de dano. |
| Areia nos Encaixes | 40 | O adversário perde 25% de Agilidade por 3 rodadas. Os 2 próximos golpes físicos no adversário causam +25% de dano. |
| Campo de Fendas | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Tonto. |
| Canto Imperial | 40 | O adversário só pode atacar ou se concentrar por 2 rodadas. Os 2 próximos ataques do adversário causam 50% menos dano. |
| Coluna de Guarda | 40 | Os 3 próximos golpes recebidos causam 50% menos dano. Fica Preso por 3 rodadas: não troca nem esquiva. |
| Couraça de Lodo | 40 | Os 2 próximos golpes recebidos causam 50% menos dano. Perde 25% de Agilidade por 3 rodadas. |
| Couraça do Subsolo | 40 | Recebe 25% menos dano físico até sair de campo. |
| Desafio da Arena | 40 | O adversário só pode atacar ou se concentrar por 2 rodadas. Os 2 próximos ataques causam +25% de dano. |
| Fissura Absoluta | 40 | Só funciona se o adversário tiver um estado negativo. Os 2 próximos golpes no adversário causam +50% de dano. |
| Fúria da Bigorna | 40 | O próximo ataque físico causa +100% de dano. Até lá, os golpes recebidos causam +25%. |
| Guarda de Porcelana | 40 | Age primeiro. O próximo golpe recebido causa 50% menos dano. Ele vale por 2 Emendas de Ouro. |
| Ninho de Pedregulhos | 40 | Armadilha (3 cargas): o adversário que atacar ou entrar perde 10% do Vigor. |
| Rebitagem de Emergência | 40 | Ganha um escudo de 25% do Vigor até ele quebrar. |
| Trono de Cascalho | 40 | Só funciona na Tempestade de Areia. +50% de dano nos próximos 3 ataques físicos e 25% menos nos próximos 2 golpes recebidos. |
| Véu de Penas | 40 | Ele se adapta uma vez ao elemento do adversário, sem precisar apanhar. |

### Água · ataques (32)

| Golpe | Fôlego | Poder | O que faz |
|---|---|---|---|
| Bico de Marola | 0 | 40 físico | +50% de dano em quem está Afogado. |
| Cauda de Ressaca | 20 | 60 físico | O adversário perde 25% de Agilidade por 2 rodadas. |
| Pancada de Maré | 30 | 80 físico | Usa a Defesa Física no lugar do Ataque. |
| Pinçada da Ressaca | 30 | 70 físico | O próximo ataque do adversário causa 25% menos dano. |
| Açoite de Corredeira | 40 | 70 físico | O adversário perde 20 de fôlego (40 se estiver Afogado). |
| Execução | 40 | 80 físico | +50% de dano em quem está abaixo da metade do Vigor. |
| Fôlego de Ressaca | 40 | 70 físico | Rouba 10 de fôlego do adversário. |
| Pinça do Capitão | 40 | 70 físico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Espirro de Espinhos | 50 | 30 físico | Acerta 3 vezes. Cada acerto tem 25% de chance de Envenenamento. |
| Quebra-Cais | 60 | 100 físico | Usa a Defesa Física no lugar do Ataque. +50% de dano se o adversário tiver mais fôlego que o usuário. |
| Boca do Abismo | 70 | 100 físico | Recupera 50% do dano causado. |
| Estouro do Balão | 70 | 110 físico | Usa a Defesa Física no lugar do Ataque. +50% de dano se levou um golpe desde a última ação. |
| Maré do Navegante | 70 | 130 físico | Sempre age por último. Recupera 25% do dano causado. |
| Punho da Fortaleza | 70 | 120 físico | Usa a Defesa Física no lugar do Ataque. O próximo golpe recebido causa 25% menos dano. |
| Virada do Gladiador | 70 | 110 físico | +50% de dano se tiver menos Vigor (em %) que o adversário. |
| Presas do Fiorde | 80 | 60 físico | Acerta 2 vezes. +50% de dano em quem perdeu Agilidade. |
| Gota Disparada | 0 | 40 mágico | Age primeiro. |
| Orvalho Cortante | 20 | 60 mágico | Na Chuva, recupera 10% do Vigor. |
| Arpejo da Ressaca | 30 | 70 mágico | Deixa o Eco Submerso no adversário por 2 rodadas: o próximo golpe mágico de Ar do usuário causa +25% de dano. |
| Coluna de Espuma | 30 | 60 mágico | 50% de chance de Afogamento. |
| Estalo das Brânquias | 30 | 70 mágico | +50% de dano se recuperou Vigor desde a última ação. |
| Jato de Tinta | 30 | 60 mágico | Por 2 rodadas, os ataques do adversário têm 25% de chance de errar. |
| Pressão do Manancial | 30 | 70 mágico | +50% de dano em quem tem menos de 50 de fôlego. |
| Dilúvio Branquial | 50 | 90 mágico | Na Chuva, acerta 2 vezes (a 2ª com metade do dano). |
| Espiral de Monção | 50 | 90 mágico | +50% de dano se houver um clima ativo. |
| Vórtice Azul | 50 | 80 mágico | O adversário fica Preso por 2 rodadas: não troca nem esquiva. |
| Prisão Abissal | 60 | 50 mágico | Afogamento garantido. Invoca a Chuva por 5 rodadas. |
| Maré de Ouro | 70 | 120 mágico | Gasta as Emendas de Ouro: +25% de dano por emenda (até +100%). |
| Redemoinho de Oito Braços | 70 | 30 mágico | Acerta 4 vezes. |
| Tsunami de Bolhas | 70 | 120 mágico | +25% de dano na Chuva. |
| Último Ato das Marés | 70 | 110 mágico | +50% de dano se o adversário for menos ágil. |
| Maré Glacial | 80 | 110 mágico | 25% de chance de Congelamento. |

### Água · suportes (19)

| Golpe | Fôlego | O que faz |
|---|---|---|
| Canto das Nuvens | 20 | Invoca a Chuva por 5 rodadas. |
| Camuflagem | 30 | +50% de esquiva por 1 rodada. O próximo ataque age primeiro. |
| Maré Entorpecente | 30 | Afogamento garantido no adversário. |
| Neblina de Contrafoco | 30 | Os 3 próximos ataques do adversário gastam 10 de fôlego a mais. |
| Névoa Protetora | 30 | O próximo golpe mágico recebido causa 50% menos dano. |
| Redoma de Orvalho | 30 | Imune a estados negativos por 4 rodadas. |
| Casco Fechado | 40 | Ganha um escudo de 25% do Vigor até ele quebrar. Tira o estado negativo do usuário. |
| Inflar | 40 | O próximo golpe físico recebido causa 50% menos dano e deixa Envenenamento em quem bateu. |
| Lama de Passagem | 40 | O adversário fica Preso por 3 rodadas: não troca nem esquiva. O adversário perde 25% de Agilidade por 3 rodadas. |
| Maré de Retirada | 40 | Troca por um aliado da reserva, que recupera 25% do Vigor. |
| Passo de Balé | 40 | +25% de esquiva por 3 rodadas. +25% de Agilidade por 3 rodadas. |
| Redemoinho Exaustivo | 40 | Armadilha (2 cargas): o adversário que atacar ou entrar fica Afogado. |
| Véu de Maré | 40 | Recebe 25% menos dano mágico até sair de campo. |
| Ária da Maré Eterna | 40 | Ganha um escudo de 25% do Vigor por 2 rodadas (50% se fechar uma melodia). |
| Banho Reparador | 50 | Quem tem menos Vigor no bando recupera 50%. |
| Banho Sereno | 50 | Recupera 25% do Vigor. Tira o estado negativo do usuário. |
| Canto da Ilha | 50 | Recupera 25% do Vigor. Os 2 próximos golpes recebidos causam 25% menos dano. |
| Maré da Consciência | 50 | Os 3 próximos ataques mágicos causam +25% de dano. Os 3 próximos golpes mágicos recebidos causam 25% menos dano. |
| Coroa de Aguaceiro | 60 | Invoca a Chuva por 5 rodadas. Recupera 10% do Vigor no fim de cada rodada de Chuva. |
<!-- fim GOLPES -->
