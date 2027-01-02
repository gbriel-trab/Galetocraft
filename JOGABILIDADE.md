# Galetocraft — roteiro da jogabilidade

Fonte das regras: o banco vigente `Galetocraft.sqlite`. Ele é lido por `ferramentas/exportar_dados_jogo.py`, que gera os arquivos em `galetocraft/src/main/resources/galetocraft_dados/`. Quando o banco mudar, rode nesta ordem, em `ferramentas/`: `exportar_dados_jogo.py`, `exportar_aprendizado.py`, `exportar_suportes.py`, `completar_dados.py` (o que o banco ainda não tem das espécies #019 a #024, ver "As 24 espécies no jogo"), `revisao_combate.py` (os golpes em vigor), `textos_dados.py` e `idiomas.py` (os textos).

## Nomenclatura do jogo (21/11)

O banco de design continua com os nomes técnicos. No jogo, o jogador vê estes (`dados/Nomes.java` faz a troca, inclusive nas descrições dos golpes):

| Banco / antes | No jogo |
|---|---|
| Treinador | **Galista** |
| Equipe (os 5 que carrega) | **Bando** |
| Reservas (guardados) | **Caixa** (até a 0.12.0, **Plantel**) |
| Selvagem | **Indomado** |
| HP | **Vigor** (sigla Vig) |
| Velocidade | **Agilidade** (sigla Agi) |
| Energia | **Fôlego** (custo "25 Fôl") |
| Queimadura | **Chamusca** |
| Paralisia | **Choque** |
| Comum / Raro / Épico / Mítico / Lendário | **Caipira / Raçudo / Campeão / Encantado / Lenda** |
| IV / EV | **Sangue (SG) / Têmpera (TP)** |

| Fase | O que entra | Situação |
|---|---|---|
| 1. Base de dados | 44 espécies e oito primeiras formas, matriz elemental com tipagem dupla, curva de nível 1–100, XP T(N), as fichas de golpe de cada espécie e fórmulas de dano e captura. Cada galo nasce com nível, sexo e Sangue, que ficam salvos no mundo. | **Feita e testada no jogo (21/11).** Testes de unidade com `gradlew test`. |
| 2. Surgimento natural | Cada espécie aparece no habitat que combina com o que ela é, sem tabela de elemento por bioma (pedido do dono em 21/11). O habitat leva em conta horário, céu aberto, água por perto, raridade e distância de outro igual. Os dados estão em `galetocraft_dados/habitats.json` (proposta, ajustável). **Desde 23/12 eles chegam de visita** (ver "Visitas", abaixo), não pela lista de animais do bioma. | **Feita e testada no jogo (21/11; visitas em 23/12).** Testes automáticos: `GALETO_MODULO=Visitas gradlew runClientGameTest` e `GALETO_JOGABILIDADE=1 gradlew runClientGameTest`. |
| 3. Pena de Captura | Clique direito com a pena, de perto ou mirando de até 12 blocos, sem arremesso e com linha de visão livre. O feixe do rubi prende o galeto por 1,5 segundo e então sai o resultado: três tentativas por galeto, e no terceiro erro ele cisma. A pena sobe do nível 1 ao 5 com as espécies capturadas. No sucesso o galeto vai para o Bando (5 vagas) ou para a Caixa (sem limite). `/galetos` mostra o bando. Há mais 11 penas especiais. Tudo em "Captura e penas", abaixo. | **Refeita em 24/12 (versão 0.4.0).** |
| 4a. Bando e Caixa | Tecla **G** abre o Bando numa página só (refeito na 0.19.0): os cinco à esquerda, o escolhido no meio, o que importa dele à direita e os botões embaixo. A **Caixa de Galetos** (um bloco, desde a 0.13.0) organiza quem anda no Bando e quem fica guardado: trocar, levar, guardar e pôr na frente (quem entra primeiro na Rinha), conferido no servidor. | **Feita e testada no jogo (21/11).** |
| 4b. Galetário | Livro antigo (tecla **H**). **Começo**: roda dos elementos e a lição "em desvantagem, troque!". **Espécies**: por descoberta (desconhecida, encontrada, capturada); a página da espécie mostra ficha, modelo que gira e golpes por nível e com Mestre (os que faltam viram um número: "+9 por descobrir"). **Galolpeteca**: os 278 golpes, filtro por elemento e quem aprende. | **Feita e testada no jogo (21/11).** A aba das fotos chegou em 27/12 (ver "O fotógrafo da praça"). Falta Linhagem. |
| 4c. Golpes da Rinha | Tela de golpes (livro): Concentração fixa + 4 escolhidos entre os aprendidos (nível e Mestre). Golpe assinatura só de Mítico para cima; Épico só 1; Comum e Raro compartilham por elemento (banco rev. 3). | **Feita e testada no jogo (21/11).** |
| 5. Rinha 3v3 | Combate por turnos, 1 ativo por lado e 2 na reserva: Fôlego, Torcida e Embalo (desde 03/12, no lugar da Mira, da Guarda e da Pena de Ritmo), estados, climas, trocas, captura e XP. Interface no terreiro: vida e status nos cantos de cima, faixa de ações no pé, livro de Detalhes (tecla D). | **Feita e testada no jogo (21/11).** |
| 5b. Mestres Elementais | Os 9 Mestres surgem perto do jogador no bioma do habitat de cada um (classe Instrutor 65% / Veterano 25% / Mestre 10%). Conversar revela o treino das espécies do bando. Treino 3 × 3: o Mestre demonstra o golpe escolhido; golpe de dano precisa acertar o aprendiz, de suporte basta ver; vencendo na mesma batalha, o galeto aprende. Grátis e repetível. `/galetos mestre <id>` traz um Mestre (operador). | **Primeira versão feita e testada no jogo (21/11).** Só surgem os que têm parceiros no jogo: com as 24 espécies, os 7 têm. Provisório: frequência de surgimento, biomas de cada habitat e aparência dos Mestres (sem arte aprovada). Faltam as estruturas (Altar de Cinzas etc.). |
| 6. Depois | Rinha entre jogadores e as primeiras formas dos outros galetos. (Já entraram: a evolução dos oito iniciais, em 29/12; climas e santuários, em 29/11; itens que o galeto leva para a Rinha, os adereços, em 24/12; reprodução, ninhos e o golpe que vem dos pais, em 28/12.) | Várias partes ainda pendentes no banco. |

## Três galetos refeitos para brilhar (02/01/2027, versão 0.28.0, pedido do dono)

O dono pediu: "Pegue os modelos novos que estão no GitHub, e principalmente o novo do Pirococó que está maravilhoso, nele você vai fazer as melhores animações possíveis, mesmo que tenha que estudar mais, eu quero ele muito bem animado, da melhor forma que você conseguir" e depois "aplique essas animações a todos os 3". Aprovou também as quatro perguntas da entrega anterior.

### Os três

| Galeto | Modelo | Clipes | O jeito dele |
|---|---|---|---|
| **Pirococó** | V10 | 71 | as asas são uma capa: fechada, esconde; jogada para trás, ameaça; aberta inteira, é a fênix. O peito respira em brasa e a cauda acende da base para a ponta |
| **Vésperon** | V5 | 74 | duelista: a asa direita é lâmina, a esquerda arrasta fumaça, a capa chega sempre depois do corpo |
| **Abissário** (novo) | V1 | 71 | capitão velho: anda com balanço de convés, a maré das costas recua antes de bater, a garra de caranguejo fala por ele, e nada com a onda de vela |

Geometria e textura são as aprovadas, sem nenhuma mudança (`ferramentas/integrar_aprovados.py --conferir`). Só entraram as pálpebras, para eles piscarem. O jeito de cada um mora em `ferramentas/animacao/mestre/`: `brasa.py` é do Pirococó e `capitao.py`, do Abissário. Os gestos do dia a dia (cantar, bocejar, dar nota, sacudir, se exibir) são do corpo inteiro nos três: a capa sobe com o canto, as penas abrem em leque e a garra do capitão estala (`presenca.py`).

### O Abissário no mundo

O Capitão dos Naufrágios: **Encantado** (Mítico), **Água e Escuridão**, 046 no Galetário. Tem tudo o que os outros têm: ovo, estátua, retrato, constelação, estandarte, quadro, pluma viva, ícone do mapa, apelidos, o que deixa e trabalho na base. **A ficha é provisória e é do dono:** [FICHA_ABISSARIO.md](FICHA_ABISSARIO.md).

- **O evento dele é o Navio naufragado**, de noite, na praia nevada ou na costa de pedra. Um casco encalhado aparece no meio. A pessoa recebe na mão a bússola do capitão, e a seta vermelha aponta para a lanterna enterrada mais perto. Cada lanterna desenterrada voa para o navio e acende; a cada uma ele se endireita e ganha um pano de vela. Com as quatro, o navio se abre e o capitão chega.
- **Três golpes só dele:** Pinça do Capitão (17), Ordem de Abordagem (37) e Maré Abissal (50).

### As quatro respostas aprovadas

| Ponto | Como ficou |
|---|---|
| Versos do Granizo, da Penumbra e da Noite dos nove | estão no jogo: as duas folhas da história, as duas estrofes de vitória e a estrofe que chama os nove |
| Mais golpes de Gelo | o Mestre Granizo ensina golpes novos a 18 galetos: de 11 para 43 aprendizados |
| Morsgard no time do Granizo | fica, nos dois trios |
| Selo da Cabana (Cabacocó) | dura 3 rodadas, como já durava; o texto é que dizia 2 |

**Golpes que não cansam a vista:** três golpes deles piscavam um pouco além da régua da casa (2,8% da tela) e foram acalmados. De quebra, na Rinha acelerada o branco dos efeitos agora puxa a cor do elemento: a espuma fica azul-clara e a faísca, alaranjada, onde antes ficavam cinza.

Provas: `EspeciaisTest`, `NarracaoEmInglesTest`, `VozesTest`, `QuadrosDasAlasTest`, `PistasTest`; cenas Encantados, Golpes, Movimento, Mar, Vestidos e Claroes.

## O mato com perigo, e o começo mais leve (02/01/2027, versão 0.28.0, pedido do dono)

O dono pediu: *"pesquise os níveis dos selvagens em jogos nesse estilo, principalmente cobblemon e pixelmon, veja como funciona para eles e replique. Após isso veja os nossos pontos fracos em geral e corrija"*. A pesquisa está em [estudos/niveis_do_mato/ESTUDO.md](estudos/niveis_do_mato/ESTUDO.md), e as medidas, no fim do [BALANCEAMENTO.md](BALANCEAMENTO.md).

| O que mudou | Como se vê | Código e dados | Cena |
|---|---|---|---|
| **Nível em volta do Bando** | O galeto do mato nasce até 5 níveis acima ou abaixo do mais forte do Bando de quem está mais perto, dentro da faixa da raridade dele. Perto do começo do mundo, quem está começando só encontra gente fraca. | `spawn/NiveisDoMato`, `niveis_do_mato.json` | Niveis |
| **Turmas do mato** | Um em cada quatro Caipiras, e um em cada cinco Raçudos, chega com mais um ou dois da mesma espécie, a 5 a 9 blocos uns dos outros. Quem desafia um enfrenta todos, um de cada vez. A mira avisa antes: "turma de 3". A Pena só serve no último. | `spawn/TurmasDoMato`, `rinha/TurmaNaRinha`, `turmas.json` | TurmaNaRinha, Turmas, Visitas |
| **O botão diz o que o golpe faz** | Três barrinhas mostram se o ataque é leve, forte ou muito forte. O coração é de quem cura, e a estrela, de quem ajuda. Não precisa passar o mouse. | `client/tela/{Simples,TelaRinha}` | Simples |
| **Mestres que pensam** | A cada três Plumas da pessoa, os Mestres e os galistas de passagem escolhem melhor o golpe. Os primeiros continuam como eram. | `rinha/Comandante`, `comandantes.json` | |
| **Resguardo** | Quem usa um golpe de apoio recebe metade do dano até agir de novo. A Concentração não conta, e depois da rodada 30 ninguém mais se resguarda. | `dados/Regras`, `rinha/Rinha` | |
| **Iniciais mais próximos** | Cinerim e Dunico passam a ter a Casca Grossa, e a Pequeno Valente (Corvino, Vagaló e Garnaparte) sobe de +25% para +50%. | `ferramentas/revisao_golpes.py` | |
| **O livro se abre aos poucos** | Quem começa vê cinco metas e uma coleção. A cada três metas cumpridas, quaisquer que sejam, aparecem mais cinco, e as outras coleções vêm junto. O que a pessoa já fez nunca some. | `meta/Caderneta`, `client/tela/TelaCaderneta` | Agora, Orelhas |

**Travamento consertado:** vencer um Dono de terra derrubava o jogo. Enquanto a cena da vitória corria, `chefe/Donos` procurava quem estava lutando, e já não havia ninguém. Acontecia desde 01/01 (versões 0.26.1 a 0.27.1). A cena Donos prova.

**O galo sem sono dorme no largo:** às vezes o chão do largo ainda não tinha carregado quando ele caía, e ele deitava no meio do mato. Agora ele procura a cama outra vez enquanto boceja.

**Duas decisões antigas do dono mudaram em parte:**

- Em 24/12, os níveis do mato eram "completamente aleatórios" até o 50. O teto de 50 e o sorteio ficam, agora em volta do Bando.
- Em 30/12, os galetos passaram a chegar "um de cada vez, espalhados". A maioria continua assim. As turmas são a minoria, não ficam coladas e só existem para quem leva três galetos e já tem um no nível 10. Para desligar, é só pôr 0 nas duas chances do `turmas.json`.

## Nove Mestres, e galetos que trabalham com personalidade (01/01/2027, versão 0.27.0, pedido do dono)

O dono pediu: "Agora tem que arrumar os 7 mestres, que deveriam se tornar 9 né agora, arrume tudo relacionado a eles e passe para 9!!!! Cada mestre só pode ensinar golpes do próprio elemento, lembre disso !! Os galetos trabalham, estude ao máximo sobre isso em jogos que já fazem e/ou propostas e ideias para melhorar isso ao máximo dentro do galetocraft, lembre sempre que eu prezo pela animação e beleza, mas sempre com muita funcionalidade, faça algo perfeito e deixe com muita personalidade dentro do jogo".

### Os nove Mestres

Mestre Granizo (Gelo) e Mestra Penumbra (Escuridão) agora são Mestres por inteiro.

| Onde | Como ficou |
|---|---|
| Plumas, Pena Mestra e estandarte | nove plumas, com as duas novas desenhadas |
| Noite dos nove | três dos nove vêm lutar e oito assistem sentados; estrofes, motes, presentes e cadeiras próprias dos dois novos |
| Acampamento | os dois acampam pelo mundo, no bioma deles, como os outros |
| História dos santuários, mapa, Galetário e guia | nove lugares, nove folhas, nove plumas |
| Enfeites | cadeira e boneco de barro do Granizo e da Penumbra |
| Casas no mundo | as nove nascem longe de vilas e cidades, e não mais em cima delas (vale para terreno novo) |

**Cada Mestre só ensina golpes do próprio elemento.** O Mestre Terreiro ensina os Neutros e os que não têm elemento. Vale na tela e no servidor: um pedido de golpe de outro elemento é recusado. A tela já abre no galeto do Bando que tem o que aprender ali. Quem não tem nada a aprender ainda pode lutar com o Mestre pela pluma.

Onde mora cada coisa: `mestre/Plumas` (a lista dos nove), `mestre/NoiteDosMestres` e `noite_dos_mestres.json`, `aprendizado.json` (quem ensina o quê). Provas: `MestresTest`, `NoiteTest`, `HistoriaTest`; cenas Noite, Plumas, SeteCasos, Estandarte, CasasDosMestres e Telas.

### O trabalho dos galetos

O estudo, com o que Palworld, Pikmin, Dwarf Fortress, Dragon Quest Builders, MineColonies, Pokopia e os cantos de trabalho de verdade ensinam, está em [estudos/trabalho_dos_galetos](estudos/trabalho_dos_galetos/README.md).

- **Chapéu do ofício.** Quem trabalha põe o chapéu daquele trabalho: são dez, em 3D, e servem nas 52 espécies. Quem virou mestre do ofício tem uma pena dourada no chapéu.
- **Jeito.** Cada galeto tem um jeito só dele, para sempre. Ele se vê no corpo, entre uma batida e outra, e está na ficha.

| Jeito | O que faz |
|---|---|
| Caprichoso | a Pancada de Mestre dele pega um bloco a mais |
| Ligeiro | trabalha 10% mais rápido |
| Cantador | a toada dele enche em dobro |
| Comilão | a comida do cocho vale em dobro para ele |
| Curioso | de vez em quando acha uma coisinha para você |
| Dorminhoco | volta da soneca com a toada cheia |
| Amigão | quem trabalha perto dele enche a toada mais depressa |
| Corujão | vara a noite trabalhando |

- **Toada e Pancada de Mestre.** Quem trabalha perto bate no mesmo compasso, com notinhas. Cada batida enche a toada, e mais depressa em companhia ou com você trabalhando ao lado. Cheia, sai a Pancada de Mestre: um golpe no trabalho, com o efeito do elemento do galeto, que vale por três blocos.
- **Obra-prima.** Com 300 serviços num ofício, o galeto vira mestre dele. Quando você chega perto, ele faz a obra-prima na sua frente: a peça nasce no chão e cresce a cada batida. São dez peças, uma por ofício, com o nome de quem fez e o dia. Na base, a peça deixa aquele ofício 5% mais rápido.
- **Pilha na cabeça.** Ele leva até quatro coisas empilhadas, equilibrando.
- **Baú com moldura.** Pendure uma moldura com um item num baú: quem tem Carga guarda ali tudo da mesma família (minérios, pedras, terra, madeira, roça, comida, peixe, penas) e, quando não há mais o que levar, arruma o que está nos outros baús. A família mais miúda manda: peixe vai para o baú do peixe e, só se não houver um, para o da comida. Num baú com moldura vazia ninguém mexe.
- **Fim do expediente.** Quando o dia acaba, um cartão mostra o que o terreiro fez e quem foi o galeto do dia. Ele usa uma estrela no peito e trabalha 25% mais rápido até o próximo. Não é o mesmo dois dias seguidos, se outro também trabalhou.
- **Balão em cima dele.** Parou? O desenho diz por quê. Com uma estrela, ele quer mostrar uma coisa: chegue perto.

Nada disso pede cuidado: não há fome, cansaço nem castigo.

**Animação.** Nove clipes novos para cada uma das 51 espécies: a Pancada de Mestre, a obra-prima, o aplauso e as manias dos jeitos (enxugar a testa, admirar o serviço, arrumar o chapéu, bater na barriga, espiar, esticar).

**Números:** `base.json`, parte `oficio` (toada 30 batidas, Ligeiro 10%, obra-prima 5%, galeto do dia 25%, achadinho 1 em 50). O dono pode mudar.

Onde mora cada coisa: `trabalho/{Jeito,Toada,Labuta}`, `trabalho/obraprima/`, `trabalho/base/{Expediente,Achadinho}`, `trabalho/Baus`; no cliente, `client/itens/ItemNoCorpo`, `client/trabalho/{CargaNaCabeca,PecaNascendo}`, `client/tela/FimDoExpediente`. Arte: `ferramentas/oficios3d.py` e `ferramentas/animacao/mestre/oficio.py`. Provas: `JeitoTest`, `BausTest`; cena Oficios.

## Todas as mecânicas revisitadas (01/01/2027, versão 0.26.1, pedido do dono)

O dono pediu: "Vou te dar uma função agora de revisitar todas as mecânicas aprovadas no jogo até agora, você vai revisar cada uma e ver o que está errado ou com bugs."

Cada mecânica deste documento foi lida contra o código, em oito partes. Só entrou na lista o que se confirmou no código, e o conserto foi sempre para o jogo fazer o que já estava combinado: o que mudaria uma regra está em "Para o dono decidir", no fim.

**Nada mais some do bico do galeto.** Era o pior: o que ele carregava sumia em cinco situações.

| O que estava errado | Como ficou | Código | Prova |
|---|---|---|---|
| Recolher o companheiro, sair do mundo ou começar uma Rinha com ele trabalhando na Estaca | Vai para o baú da Estaca. Se ela não está mais lá, cai no chão. | `trabalho/area/{Servente,Construtor}`, `ComServico` | NadaSome (`recolher`, `muro`) |
| Recolher o companheiro com a árvore ainda caindo | As toras vão para a pessoa | `trabalho/{Companheiro,Tombo}`, `Papo` | NadaSome (`arvore`) |
| Morrer com o companheiro carregado | Cai no chão junto com as coisas da pessoa (ou fica com ela, se o mundo guarda o inventário) | `Papo`, `Cata` | NadaSome (`morte`) |
| Quebrar a Estaca sem baú ao lado, com o galeto carregado | Cai no chão | `trabalho/base/Estaca` | NadaSome (`estaca quebrada`) |
| Fechar o mundo com os moradores da base no meio do serviço | Vai para o baú antes de o mundo gravar | `casa/Moradores`, `PoleiroMemoria` | NadaSome, com `GALETO_REABRE` |

**Trabalho e base**

- **Z sem mirar em nada** para o galeto de verdade: ele voltava sozinho à Estaca um segundo depois.
- A Estaca dizia "falta gente" com o companheiro trabalhando nela, e ficava travada de cheia mesmo depois de ganhar um baú ao lado.
- Com um item a mais de 32 blocos, o galeto ia e voltava sem se decidir. Agora ele deixa esse e segue.
- **Prancheta:** limpar o terreno só com o companheiro destruía os minérios, e o que sobrava na caixa ficava preso nela depois de "Parar".
- A aba Base mandava fazer a Pedreira e o Toco do Lenhador, aposentados na 0.14.0.

**Rinha**

- **O que é da luta do chefe é dele:** o couro do Nidhárok, a zanga dos chefões e a nuvem do Wukocó podiam ser roubados, arrancados ou virados do avesso. Os bônus que o chefe ganha lutando continuam à mercê de todo mundo.
- **Silêncio do Selo** não travava o Nidhárok nem o golpe que um Mestre ensina. E a Concentração, que ninguém pode travar, agora avisa isso em vez de deixar uma trava que não faz nada.
- Quem volta pelo **Juramento da Fênix** e cai outra vez conta como outro nocaute, como já era com os Sais de Cheiro.
- O pedido **Todos de pé**, do velho do Fim, recusava os Sais de Cheiro, mas deixava passar o Juramento da Fênix, que faz o mesmo.
- Com a cura cortada (Selo Antissutura), o Frankocó gastava a costura e o Renacocó as chamas sem recuperar nada. Agora eles guardam. Também sumiu o aviso "recupera 0 de Vigor".
- No **Ô de casa!**, quem esperava na fila contava como aliado de quem lutava. Agora é um contra um.
- **Bumerangue:** dizia "bateu duas vezes" mesmo quando o primeiro acerto já derrubava, e não voltava quando um golpe em sequência parava no meio (o Cerco das Pinças). **Dominó:** não passava adiante o que sobrava da asa do Vésperon.

**Nível de quem está do outro lado:** a Escada, o galista e o aprendiz olhavam para os três primeiros do Bando, e não para os três que lutam.

**Mundo, chefes e eventos**

- O **dono do ninho** se acalmava em dois segundos no sol. Agora fica 30 segundos atrás de quem mexeu no ninho, como combinado.
- O **ímã** e o galeto de carga puxavam prêmios reservados para outra pessoa.
- **Galeto famoso:** pagava duas vezes se fosse capturado depois de vencido, e o chefe de terra pagava também o prêmio de famoso.
- **Chefe de terra** capturado sem Rinha não contava: a terra continuava brava e nascia outro.
- **Redutos no mar aberto** nunca traziam ninguém.
- **Chefe de todos:** quem estava na tela de morte na hora da vitória ficava sem o prêmio. Agora ele espera a pessoa voltar.
- **O galo que não dorme:** descansava quando se curava na luta, e, depois de cair, voltava a ficar de pé se mais alguém tivesse entrado para ajudar.
- **Encantado do evento:** o evento podia acabar sozinho quando ele passeava até o terreno vizinho, e o aviso sumia para quem saía do jogo e voltava.
- **Presente da terra amiga:** quem saía do jogo dentro dela e voltava noutro dia não o recebia.
- **O trio atrapalhado:** quem perdeu a sua Rinha e ficou por perto agora também vence junto com quem vence depois. O texto já dizia isso: "quem topou e está por perto na hora da vitória vence junto".
- **Donos e chefões:** na cena do fim da luta apareciam dois do mesmo.
- **Mestre Granizo e Mestra Penumbra** acampavam pelo mundo, fora do combinado de 29/12. (Desde a 0.27.0, acampam de verdade.)
- **Capim alto:** dava Milho no dobro do combinado (10 em 100, no lugar de 5), porque cada metade sorteava a sua espiga.

**Vilas, casa e telas**

- **Nada mais nasce em cima de vila:** as maravilhas, as terras e as casas dos Mestres só se afastavam das cidades. Uma Esfinge-Galo podia cair no meio da rua de uma vila. Agora elas ficam longe das vilas e dos sítios também, e mais longe das cidades. Vale para terreno novo: o que já está construído fica, e a terra que já tinha estátua, ou cujo chefe alguém venceu, continua sendo terra. Quem põe uma delas com `/place` escolhe o lugar, e ali a distância não conta.
- **A Rinha acelerada piscava demais:** com um golpe em cima do outro, uns 15 deles passavam do limite de três clarões por segundo numa parte grande da tela (a régua das páginas da internet, para quem é sensível à luz). Na acelerada, os desenhos grandes agora trocam de quadro mais devagar e têm menos contraste, e o carimbo "2º acerto!" não cresce de novo a cada pancada. As ondas, as marcas e os rastros do chão escapavam dessa regra e continuavam quase brancos (com o Quetzalcocó, que é enorme, passavam bem embaixo da câmera); desde a 0.27.1, obedecem também. Na velocidade normal, os mesmos desenhos calmos valem só para os 18 golpes que passavam do limite ou chegavam perto (a lista está em `ferramentas/efeitos_golpes.py`), e três ficaram também com menos coisas em volta do galeto: **Relé Luminoso**, **Dança Voltaica** e **Cataclismo Celeste**. A Dança Voltaica ainda encosta no limite de vez em quando, pela câmera que passa diante da arquibancada clara, e não pelo desenho. A cena Claroes mede agora as duas velocidades.
- Quebrar o pano do **estúdio do fotógrafo** enquanto ele andava até o posto derrubava o servidor.
- O papel de quem quer um **filhote** fechava sozinho, e o **baú do mapa rasgado** podia ser quebrado por outra pessoa, e o dono perdia o que havia nele. Agora só o dono o quebra antes de abrir.
- **Compadres** deixavam de ser compadres quando um mudava de nome ou evoluía. Os antigos voltam a ser, desde que ainda estejam como no dia.
- No criativo, com a mochila cheia, o **ovo** sumia. A Linhagem escrevia nomes como "=Bolinha=".
- A **Caixa** avisava "Bando cheio" quando não era o caso, e a **Balança** ignorava um segundo galeto escolhido depressa.
- No **Concurso de canto**, dois cliques rápidos ao inscrever o galeto fechavam a tela. E a **roda** do galeto, ao voltar da ficha, achava que a tecla ainda estava segurada.

**Textos corrigidos aqui:** os prêmios da Copa, a tabela dos Ninhos do mato, a Pena Pintada (vale o galeto escolhido) e a espécie do filhote, que não batiam com o jogo.

Provas novas: `AcertosDoMotorTest` (12 casos da Rinha), `CompadresTest` e as cenas NadaSome e Acertos (ninho, ímã, prêmio na tela de morte, baú do mapa, Estaca cheia e capim alto). A cena VilaNoMundo agora confere também que nada nasce em cima das vilas de uma região inteira.

**Para o dono decidir:**

- **Selo da Cabana**, do Cabacocó: o texto diz 5% por rodada, por 2 rodadas, mas ele tira em 3 fins de rodada, 15% no total. Está no jogo como sempre esteve. Acertar para 10% enfraquece o Cabacocó; a outra saída é acertar o texto.
- **Mestre Granizo** levava o Cisneve, que é uma primeira forma; os outros Mestres só levam galetos formados. Pus o Morsgard no lugar dele; se o dono preferir outro, é só dizer.

## Telas mais bonitas e mais úteis (01/01/2027, versão 0.26.0, pedido do dono)

O dono pediu um estudo sobre menus e interfaces, com beleza **e** função em tudo. O estudo está em `estudos/interface/ESTUDO.md`. A identidade (madeira, pano de penas, dourado), os textos, as teclas, os sons e a tela da Rinha continuam como estavam.

| O que mudou | Como se usa | Código | Cena |
|---|---|---|---|
| **O galeto no lugar dele** | No Bando, na Caixa, no Galetário, na ficha, no ninho, nos retratos e no Atlas, o galeto aparece na paisagem da região onde mora. São 15 paisagens, com a luz da hora do mundo e o que voa por lá; elas andam um pouco com o mouse. Com gente, a paisagem é a de onde você está. | `client/tela/Cenario`, `ferramentas/gerar_cenarios.py` | Telas |
| **Peças novas** | Painel com cantoneiras de latão, cartão e nicho: três alturas de madeira. O botão que a tela quer que se aperte é verde, o de apagar é vermelho, o resto é madeira, e todos afundam ao apertar. | `client/tela/Terreiro`, `ferramentas/gerar_pecas.py` | Telas |
| **Movimento** | A tela sobe e assenta em 200 ms; a página seguinte vem da direita, e a anterior, da esquerda; barras enchem devagar. Atrás, o mundo fica escuro e macio, com penas caindo. Quem não quer desliga em Ajustes > Ajuda > Movimento. | `client/tela/{Movimento,TelaBase}`, `Opcoes.movimento` | Telas |
| **Conhecer sem abrir** | Na Caixa, com a janela larga, o galeto sob o mouse aparece num painel do lado: paisagem, raridade, elementos, com quem é bom, com quem tomar cuidado e os quatro golpes. | `client/tela/PainelDoGaleto` | Plantel |
| **A cara da caixa** | O lápis no título da Caixa: dê um nome (até 16 letras) e escolha a paisagem. Só valem as regiões que você já conheceu, então explorar também enfeita a Caixa. Em "Todas", cada tampa mostra o nome e a paisagem. | `captura/Capas`, `client/tela/TelaCapa` | Plantel (`capa`) |
| **Arrumar** | Um botão na Caixa: arruma só aquela caixa, por número, nível, elemento ou raridade. Cada toque passa para a ordem seguinte. | `captura/Capas.ordenar`; `CaixasTest` | Plantel (`ordenar`) |
| **Sem espaço vazio** | Dividir a espiga começa por cartões grandes do Bando. No Livro de Plantas e na Prancheta, a casa aparece na paisagem de onde você está. O posto com alguém trabalhando mostra a paisagem da base. No diário do Mestre Terreiro, que luta com qualquer um, os galetos se revezam quatro por vez (eram todos amontoados). | `TelaCompadres`, `TelaPrancheta`, `TelaPosto`, `TelaMestre` | Telas |
| **Tela de fora** | O time, os avisos, o guia e as ajudas são plaquinhas de madeira com filete e pregos de latão; o galeto escolhido fica na plaquinha dourada. | `AjudaNaTela.placa`, `TimeNaTela` | Time |

## O Ô de casa! numa luta só, e na porta de verdade (01/01/2027, versão 0.26.0, pedido do dono)

O dono pediu: "Veja a mecânica do Ô de casa dentro do mod, sinto ela meio bugada, os galetos aparecendo muito longe e que poderia ser um combate sequencial."

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Os moradores ficam na porta** | O dono e os moradores apareciam a 14, 20 e até 26 blocos da parede, e na torre, a uns 45 do meio dela. Agora, em 13 ruínas de um mundo de verdade, 8 ficam a 9 blocos, 2 a 11, e as outras a 13, 15 e 20 (esta numa mansão cercada de mata fechada). Na torre foi de 22 para 9. O jogo errava a medida da torre (contava como parede as tendas e gaiolas espalhadas em volta) e só procurava chão a partir de 11 blocos. Os mundos já abertos escolhem o lugar de novo. | `chefe/Ruinas` (`caixa`, `porOnde`, `emVolta`, `rodaPerto`), `ruinas.json` (`aneis`); prova `RuinasTest` | Ruina, com `GALETO_MUNDO=inteiro` |
| **Cinco lutas, uma Rinha** | Cai um, entra o próximo, sem voltar à porta entre eles. O fôlego volta e a primeira troca de cada luta é de graça; o Vigor não volta. A porta mostra a fila inteira, e é ali que se escolhe quem atende em cada luta. | `rinha/Desafio.Seguidas`, `Rinha.entreLutas`, `client/tela/TelaRuina`; prova `SeguidasTest` | Ruina |
| **Cada vitória é sua na hora** | Quem perde ou foge no meio fica com a XP, a Têmpera e os Grãos de cada um que já caiu. Ao voltar, a visita segue da luta em que parou. | `EventosRinha.Resultado.premiadas` | Ruina (`parar`) |
| **A luta é onde eles estão** | A roda se abre no terreiro deles, mesmo que o galeto tenha sido lançado de longe. Os moradores só voltam a aparecer depois da cena do fim: antes, surgiam no meio da festa. | `Ruinas.roda`, `Ruinas.quemLuta` | Ruina |

## Cada região com os seus galetos, e a base que conta por onde você andou (01/01/2027, versão 0.25.0, pedido do dono)

O dono pediu: separar bem os galetos por bioma, sem redundância, para o jogador ter de explorar; ligar as mecânicas que já existem, com tudo natural e com significado; e focar na criação de base, fácil, útil, pessoal e diferente do comum.

A ideia que liga tudo: **explorar → conhecer uma região → trazer coisas dela → montar um recanto na base → os galetos de lá se sentem em casa, trabalham melhor e chamam visita.**

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **Quinze regiões** | O mundo inteiro é dividido em 15 regiões, e cada bioma está em uma só. Cada galeto mora em um ou dois biomas; dois da mesma raridade nunca são donos do mesmo bioma (conferido em `VisitasTest`). Quem mora é dono do lugar: de cada quatro Caipiras que chegam, três são dele, e um está só de passagem, vindo da mesma região ou, mais raro, da vizinha. | `regioes.json`, `habitats.json`, `regiao/Regioes`, `spawn/HabitatGaletos` | Visitas, Mato |
| **Atlas** | Uma orelha nova no livro (tecla H). As regiões se pintam conforme você pisa nelas; a página de cada uma mostra quem mora lá, os lugares que faltam e como montar o recanto dela. Região nova dá Grãos e um letreiro. | `regiao/Andancas`, `client/tela/TelaAtlas`, `ferramentas/gerar_regioes.py` | Telas (`atlas`) |
| **Marco do Recanto** | Um bloco só, perto do poleiro. Ele conta o que há em volta e reconhece sozinho a região: três pedidos, três estrelas. ★ os galetos de lá ficam em casa (+25% no trabalho) e passeiam no recanto; ★★ um Caipira ou Raçudo de lá que você já encontrou vem visitar, um por dia; ★★★ a base ganha o dom da região. Cabe um recanto por nível da base. O ar do lugar muda: pétalas, neve, brasas, vaga-lumes. | `regiao/{Recanto,MarcoBlock,MarcoMemoria}`, `trabalho/base/RecantosDaBase`, `client/golpe/ArDoRecanto`, `client/tela/TelaMarco` | Recantos |
| **Mimos** | Cinco blocos comuns do Minecraft que, a até 12 blocos do poleiro, os moradores usam no descanso: cochilam no **fardo de feno**, deitam em volta da **fogueira** acesa (os de Gelo não), tomam banho na **água aberta** (os de Fogo não), dançam com a **caixa de música** e treinam os golpes no **alvo**, que dá sinal de redstone a cada acerto. Cada mimo diferente soma 5% ao ritmo da base toda. A aba Base mostra os cinco: aceso, tem; apagado, falta. | `trabalho/base/{Mimo,MimosDaBase}`, `casa/Lida` (`NoMimo`), `client/tela/TelaTurma`; número em `base.json`, `pressa_em_cem.mimo` | Mimos |
| **Viagens** | Terceira aba do poleiro. Escolha uma região que você já conhece e até três galetos parados na Caixa. Eles partem a pé, voltam no outro dia com o que trouxeram na cabeça e deixam no balaio. Quem é de lá traz e aprende o dobro. Às vezes contam de um galeto que viram. | `casa/{Jornada,Jornadas}`, `client/tela/TelaViagem`; números em `base.json`, `viagem` | Recantos (`viagem`) |
| **Foco** | A bandeirinha ao lado de cada posto: aquele trabalho vem primeiro. | `Base.foco`, `Turma.escalar` | Recantos (`pessoal`) |
| **Ânimo às claras** | Aponte para um posto: a lista diz quanto ele rende a mais, e por quê (nível, mimos, cocho, em casa, dom, dínamo, compadre, cuidado). Só existe bônus: nada na base castiga. | `Turma.animo`, `TelaTurma` | Recantos (`pessoal`) |
| **Quem constrói manda** | Dá para pôr bloco onde há um morador: ele pula para o lado, com penas. E a base nota na hora o posto e o marco que o dono põe. | `GaloEntity.cederLugar`, `PoleiroVida.desentalar`, `Turma.notar` | Mimos |
| **Nome do terreiro** | O lápis da tela do poleiro. O nome vira o título da tela, aparece no mapa e, grande, para quem chega. Há um dado com ideias. Com a regra `so_nomes_prontos` ligada, ninguém escreve. | `casa/NomeDoTerreiro`, `client/tela/TelaBatizar` | Recantos (`pessoal`) |
| **Metas da base** | Três das metas de nível agora pedem recanto montado e região conhecida: para a base crescer, é preciso sair dela. | `base.json`, `niveis` | – |
| **Guia e "Agora"** | O guia do começo ganhou o passo "Monte um recanto" (quem monta o poleiro ganha o Marco). O "Agora" sugere conhecer uma região nova e mandar uma turma viajar. | `guia/Passo`, `meta/Proximo`, `client/tela/{Agora,Ideia}` | Guia, Agora |

**O dom de cada região** (três estrelas):

| Região | Quem mora lá | Dom |
|---|---|---|
| **Campina** | Libelocó, Garnaparte, Alvorante | Plantio rende 25% mais na base toda. |
| **Bosque** | Vagaló, Castorocó, Mariposocó | Lenha rende 25% mais na base toda. |
| **Mata Escura** | Espinhocó, Oleana, Cabacocó, Esporocó | Os ovos da base chocam 25% mais depressa. |
| **Brejo** | Axococó, Carangocó, Libelocó, Kintsugema | Rega rende 25% mais na base toda. |
| **Taiga** | Castorocó, Esporacus, Corvino, Corvéu | Obra rende 25% mais na base toda. |
| **Neve** | Garnaparte, Cisneve, Cisnevão, Vésperon | Cuidado rende 25% mais na base toda. |
| **Picos** | Quartzaló, Ventisco, Trovim, Frankocó, Cocórion, Cocórvolt, Alectarion, Wukocó | Energia rende 25% mais na base toda. |
| **Savana** | Taturico, Faíscocó, Cinerim, Pirococó | Fogo rende 25% mais na base toda. |
| **Terras Secas** | Taturico, Salambrasa, Cinerim, Dunico, Pirococó, Cocórak, Alectarion | Mina rende 25% mais na base toda. |
| **Selva** | Espinhocó, Esporacus, Karakanto, Quetzalcocó | Os moradores deixam presentes melhores no balaio. |
| **Mar Quente** | Carangocó, Tartugalo, Baiacó, Marulino, Medusíria, Cocórrego, Sirenocó, Abissário | Pesca rende 25% mais na base toda. |
| **Mar Frio** | Polvocó, Martélion, Morsgard, Abissolume, Glacibala, Orcarrasco | Carga rende 25% mais na base toda. |
| **Cavernas** | Axococó, Morcegalo, Kintsugema | Trabalhar na base dá o dobro de XP. |
| **Nether** | Renacocó, Nidhárok | A base inteira trabalha de noite também. |
| **O Fim** | só quem está de passagem | Todo trabalho da base rende 10% mais. |

As Lendas e a Sirenocó têm terras mais largas (`#is_jungle`, `#is_mountain`, `#is_ocean`, `#is_beach`) e só aparecem nos eventos delas.


**O que se respeitou:** recanto, mimo, viagem e foco só somam. Base sem nada disso funciona como antes, e um mundo antigo abre sem perder nada.

## O Vésperon equilibrado e o Pirococó mais alto (01/01/2027, versão 0.24.1, pedido do dono)

O dono pediu: "Pode equilibrar bem o vésperon, com isso aumente a altura do Pirococó também ele está muito baixinho quero da mesma altura do renacocó."

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Vésperon equilibrado** | Bate tão forte quanto antes, mas aguenta menos pancada e é mais lento. O Corte do Manto, que o protegia toda rodada desde o nível 9, vem mais tarde. Ele luta como os outros Encantados em todos os níveis, e a asa dele decide mais. Os números estão no [BALANCEAMENTO.md](BALANCEAMENTO.md) e na [ficha](FICHA_VESPERON.md). | `ferramentas/completar_dados.py`, `especies.json`, `aprendizado.json`; prova `EquilibrioTest` | Passivas (`asa`), Telas |
| **Pirococó da altura do Renacocó** | Cresceu de 2 para 2,5 blocos até a crista. O modelo e a textura são os mesmos, e todos os movimentos foram gravados de novo para o tamanho novo: o passo é mais largo e os pés não escorregam. Quem monta nele senta mais alto e, em primeira pessoa, não vê a crista, que taparia a mira. Como o Renacocó e quase todos os Encantados, agora ele precisa de três blocos de altura para passar: numa porta comum, de dois, não cabe mais. | `registro/ModEntidades`, `pirococo.animation.json`, `colo_e_montaria.json`; provas `TamanhosTest`, `ColoFichasTest` | LadoALado, MontariaFotos, Montaria, Golpes |
| **Vaga de golpe nunca fica vazia** | Se um golpe escolhido não vale mais (mudou de nível numa versão nova, ou o galeto luta num nível menor, como na Noite dos nove), entra no lugar dele um golpe do kit automático, de ataque primeiro. Antes, ele lutava com menos golpes. | `dados/Aprendizado`; prova `AprendizadoTest` | – |

## Dez galetos do mar e do abismo, o Pirococó novo e o Galetário em ordem (01/01/2027, versão 0.24.0, pedido do dono)

O dono pediu: todos os modelos novos do GitHub no jogo, com liberdade total nos Caipiras e Raçudos; Campeões e Lenda com a ficha dele, que vem depois; o modelo novo do Pirococó; todas as animações, com as do Pirococó e do Nidhárok no nível das do Vésperon; e o Galetário renumerado, com os iniciais no começo, a forma pequena antes da final e as Lendas por último.

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **Sete galetos por inteiro** | Tartugalo, Polvocó e Baiacó (Caipiras); Martélion, Morsgard, Medusíria e Abissolume (Raçudos). Atributos, passiva das divididas, 3 golpes próprios, 27 comuns, jeito de brigar, casa, trabalho, despojos, apelidos. | `ferramentas/completar_dados.py`, `dados/*.json` | Golpes, Passivas, Oficina |
| **Três à espera da ficha do dono** | Glacibala e Orcarrasco (Campeões) e Nidhárok (Lenda) já vivem no mundo, lutam e têm golpes próprios. Atributos, golpes e a passiva "a escolher" são **provisórios**. | `FICHA_{GLACIBALA,ORCARRASCO,NIDHAROK}.md` | Golpes, Abismo |
| **Pirococó V8** | O modelo novo, com todos os movimentos refeitos para ele. A Chama Reencarnada agora se vê no corpo: ele vira cinzas e renasce delas. | `ferramentas/animacao/mestre/brasa.py`, `GaloEntity.virarCinzas` | Passivas (`renasce`), Camara |
| **O mar tem dono** | Nove deles nadam: boiam deitados, passeiam pela superfície e dormem na água. O Polvocó fica verde perto das algas e rosado perto dos corais. | `entidade/Nado`, `spawn/Lugares` | Mar |
| **Rinha no mar** | Em água funda a luta acontece em cima de uma jangada. Quem lança de dentro da água ganha uma barrica para sentar. No fim tudo some, e cada um volta para onde estava. | `rinha/ArenaTerreiro` | Mar |
| **A luta do Devorador** | O Nidhárok do mato é chefe em três partes, e cada uma é um golpe dele. De couro duro ele sofre metade do dano; no fim o peito se abre, e ele sofre +50%. Provisória, como a ficha. | `rinha/Chefes.Abismo` | Abismo |
| **Galetário renumerado** | 001 a 016 são os oito iniciais, cada um seguido da forma final. Depois Caipiras, Raçudos, Campeões, Encantados, e as Lendas fecham o livro. | `ferramentas/galetario.py`, `Especie.lugar()` | Telas |
| **Noite das Lendas** | O álbum ganhou uma quinta página, só para as Lendas, com moldura própria. Ninguém perde moldura que já ganhou. | `foto/Album` | Fotografo |
| **Gigante cabe na tela** | Nos golpes especiais a câmera se afasta do galeto grande, procura o lado em que ele aparece inteiro e tira o treinador da frente. Nas telas, o tamanho do desenho manda no quadro. | `CamaraDaRinha`, `TelaBase` | Camara, Telas |
| **"Golpe forte" de verdade** | Quem acerta três vezes aparece com a força das três somadas, e não com a de uma só. | `Suportes.poderInteiro` | Telas |
| **Bocarra do abismo** | Quem vence o Nidhárok ganha no estandarte um troféu só desta luta. | `Trofeus.daLenda`, `ferramentas/estandartes/lenda.py` | Estandarte, Abismo |
| **Item no lugar certo** | Máscara, óculos, chapéu, poncho e guizo têm medida própria em quem tem corpo diferente: Pirococó V8, Cocórvolt, Orcarrasco, Glacibala, Medusíria, Abissolume e Nidhárok. | `client/itens/ItemNoCorpo` | Vestidos |
| **Chefe encostado no risco** | Chefe que chegou ao fim de uma parte da luta não se cura mais para trás do risco: o que a pessoa conquistou fica. | `Combatente.curar` | Chefes, Abismo |

**Dois números, de propósito.** O `numero` de cada espécie é o de criação: é o da pasta do modelo no GitHub e o dos golpes dele, e **nunca muda**. O `galetario` é o lugar no livro, e sai sozinho de uma regra só (`ferramentas/galetario.py`): galeto novo entra no lugar certo sem ninguém renumerar à mão. A tabela com os dois está no [galetocraft/LEIAME.md](galetocraft/LEIAME.md).

**Consertos achados provando a versão no jogo:**

- Bloco posto em cima de um galeto que trabalha na vila podia fechar o jogo, quando ele não conseguia mais voltar ao serviço (`casa/Lida.viver`). A cena `VidaNaVila` agora cerca um galeto de tábuas em cada vila e confere que ele sai.
- A ficha aberta mostra na hora o nome novo e o item que o galeto ganhou; antes, só fechando e abrindo de novo (`client/tela/TelaGaleto`).
- O desenho do Ar quase sumia no papel do livro: ganhou contorno mais escuro, e o nome "Ar" usa a mesma tinta das outras telas.
- A dica da mira ("Rinha!", "Capturar") fica abaixo do nome do galeto e ocupa só duas linhas, com os elementos dele ao lado (`client/tela/AjudaNaTela`).

### A asa do Vésperon (ficha fechada com o dono em 30/12, no jogo desde a 0.24.0)

O dono fechou a ficha do Vésperon (#041) parte por parte: "uma máquina de dano bruto", que fica mais forte com pouca vida. A ficha inteira está em [FICHA_VESPERON.md](FICHA_VESPERON.md).

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Passiva Asa Caída** | Abaixo da metade do Vigor a asa acorda: sai fumaça dela, e o gelo nasce nos pés dele. Todo ataque físico que acerta ganha mais uma pancada, a da asa, com metade do dano. Nenhuma cura funciona nele. Sair de campo põe a asa para dormir. | `rinha/{Novatos,Rinha}`, `client/golpe/Permanentes` | Passivas (`asa`) |
| **De joelhos** | Uma vez por Rinha, o golpe que o derrubaria com a asa dormindo o deixa com 1 de Vigor: ele crava a espada, cai de joelhos, e a asa explode em fumaça. Vale só para golpe: veneno, armadilha e dano devolvido derrubam. | `Rinha.aparar`, `Rinha.feriu` | Passivas (`asa`) |
| **Uivo da Véspera** | Acorda a asa na hora, mesmo inteiro, e chama o Santuário das Sombras. | `Novatos.uivar` | Passivas (`golpes`) |
| **Três Quedas** | São três pancadas de verdade, de 20, 40 e 70 de poder, cada uma na hora em que ele cai. A asa bate uma vez, com metade das três somadas. | regra `quedas` em `ataques.json`; `ClipesRinha.Clipe.outros` | Passivas (`golpes`) |
| **Atributos, golpes comuns e hábito** | Os da ficha. O indomado uiva primeiro e depois vem com o golpe mais forte. | `ferramentas/{completar_dados,revisao_golpes}.py` | – |
| **Segunda ala** | Arcanos: ele entrou no quadro da turma, na pedra ao lado do Corvéu. | `ferramentas/gerar_quadros.py` | – |

- **Dois gestos novos**, sem mexer no modelo: a asa que passa por cima da cabeça e desaba no adversário, e ele de joelhos.
- **O tom do canto** desceu um pouco (de 0,58 para 0,549), para não soar igual ao Karakanto, que agora é da mesma ala. Uma voz só dele fica para quando o dono quiser ouvir e escolher.
- **Força medida** (simulador, nível 50, entre os 51): 1 contra 1 ele vence 78% (2º lugar, atrás só do Wukocó); em bando, 60% (7º); indomado, o jogador vence 38%. Nos níveis baixos ele sobra mais: 94% no nível 12 e 90% no 25. Nenhum número dele foi mudado: a ficha é do dono, e o ajuste também.

## Passivas sem repetição e cada raridade na sua faixa (01/01/2027, versão 0.23.0, pedido do dono)

O dono pediu uma grande simulação com todos os galetos, menos passivas repetidas, Caipiras e Raçudos sem passiva exclusiva e cada um equilibrado dentro da proposta dele, com a raridade de cima se sobressaindo. As contas estão no [BALANCEAMENTO.md](BALANCEAMENTO.md) e as regras no [COMBATE.md](COMBATE.md).

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **Oito passivas divididas** | Caipiras, Raçudos e primeiras formas têm uma destas: Casca Grossa, Espinhos, Sangue Quente, Pequeno Valente, Oportunista, Bicada Dupla, Cura Ligeira, Osso Duro. Uma frase cada, igual em todos. | `rinha/Passivas`, `passiva_id` em `especies.json` | Passivas |
| **Oito exclusivas refeitas** | Cocórrego devolve parte do que apanhou, Esporocó envenena e se cura, Cocórak paga pouco e bate muito, Cocórvolt chama nuvem e raio, Renacocó aquece o mais ferido do Bando, Frankocó se costura, Cabacocó amaldiçoa, Sirenocó encanta. | `rinha/{Passivas,Especiais}` | Passivas |
| **Cada raridade na faixa dela** | Os atributos de 16 galetos foram redistribuídos, com a mesma soma para todos da mesma raridade. Os galetos que a pessoa já tem mudam sozinhos. | `ATRIBUTOS` em `ferramentas/revisao_combate.py` | – |
| **Passiva à vista** | O coração de sobra do Osso Duro, que se quebra; a nuvem do Cocórvolt; a água guardada do Cocórrego; as notas em volta do encantado; a mira no ferido diante de um Oportunista. | `rinha/Auras`, `client/golpe/Permanentes` | Golpes (`auras`, `passivas`) |
| **Jeito de brigar** | Morcegalo, Faíscocó, Cabacocó e Sirenocó ganharam hábito que combina com a passiva nova. | `HABITOS` em `ferramentas/revisao_golpes.py` | – |

**Decisões:** o Kintsugema fica com as Emendas de Ouro, porque dois golpes só dele gastam as emendas. O Vésperon continua sem passiva, à espera da ficha do dono. Nenhum golpe mudou de regra, e modelos e texturas não foram tocados.

## Trinta itens de combate, o tesouro de cada vila e baús que valem abrir (31/12, versão 0.22.0, pedido do dono)

O dono respondeu à lista da 0.21.0: aprovou os 30 itens de combate e as duas recompensas que dependiam deles.

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **23 itens para carregar** | Um por galeto, pela ficha dele ou clicando com o item na mão. Cada um faz uma coisa que nenhum outro faz, e aparece no corpo do galeto. | `itens/ItemDeRinha`, `rinha/Agrados`, `client/itens/ItemNoCorpo` | Vestidos, ItensDeCombate |
| **7 itens para usar na Rinha** | Botão ITENS, duas coisas por Rinha. Os que ajudam um galeto do banco abrem a escolha de quem recebe. | `rinha/Rinha`, `client/tela/RinhaItens` | ItensDeCombate |
| **O tesouro de cada vila** | Vencer o rival de uma vila pela primeira vez dá o item que só aquele povo tem. São 11 vilas e 11 itens. Quem já tinha vencido antes ganha na próxima vitória. Até ganhar, o item gira na conversa com o rival, com a plaquinha "Vença e leve!". | `vila/Aprendizes`, `povos/*.json` (`guarda`), `client/tela/TelaConversa` | Aprendiz, Telas |
| **Baús que valem abrir** | Cada tipo de baú do Minecraft pode trazer Espigas e um item de combate só dele. O mesmo vale para os ninhos do mato, e a pescaria às vezes traz Tinta de Lula. | `dados/achados.json` | Sobrevivencia |
| **Chefões** | Bronze, prata e ouro têm cada um a sua lista de itens de combate, sem repetir. | `dados/chefoes.json` | Chefoes, Premios |
| **Mochila com muitos itens** | Em "Dar item", passando de 24 itens a lista ganha folhas: setas no canto ou a roda do mouse. | `client/tela/TelaEquipe` | Roda |
| **O item aparece quando age** | A figura 3D salta do galeto com um gesto próprio (gira, sacode, bate, entorna, vai e volta), som e brilho. | `client/golpe/ItemNoAr` | ItensDeCombate |

Consertado de passagem, achado nas provas:

- **Invasão de terra**: em muitas terras o invasor nunca chegava, porque ali só morava o dono (desde que os Encantados passaram a vir só nos eventos). Agora vem um forasteiro do bioma vizinho. O invasor e o chefe não dormem mais no meio da disputa, e o invasor só chega onde o chefe o alcança.
- **Briga e pega-pega no mato**: quando um dos dois não chegava a começar, o outro ficava preso para sempre na brincadeira que não houve.
- **Vésperon**: a sela e os itens das costas e do pescoço não apareciam nele.
- **Item para quem está no banco**: aceso é quem pode receber.
- **O galo que não dorme**: com pouca distância de visão, ele dormia na beira da estrada. Agora vai sempre até o largo da vila.
- **Sela de Corrida**: saltava no chão, e quem cruzava a chegada a galope passava direto por ela. Agora vai para a mochila, com aviso.

A tabela com os 30, o efeito de cada um e de onde vem está no [COMBATE.md](COMBATE.md#os-30-itens-de-combate-3112-versão-0220).

## Itens de verdade, prêmios de galeto e os Encantados como evento (31/12, versão 0.21.0, pedido do dono)

O dono pediu itens novos, prêmios que envolvam os galetos ("invés de derrotar um boss e ganhar diamante"), XP mais fácil, cada Mítico como um evento especial do mapa, a evolução no jeito do Cobblemon e os itens mais bonitos e organizados. Ele aprovou um a um os 13 itens úteis e as 8 recompensas; os 30 itens de combate da mesma lista ele aprovou depois, e entraram na 0.22.0 (acima).

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **Espigas e Milho Dourado** | Clique com o item na mão e escolha quem come. As Espigas dão 500, 2.500 ou 10.000 de XP; o Milho Dourado sobe 1 nível, em qualquer nível. A tela mostra antes o nível em que ele vai ficar. | `itens/Trato`, `client/tela/TelaAgrado` | Uteis |
| **Itens de ajudar** | Bússola de Pluma, Rede de Descanso, Corneta do Céu, Paraquedas, Ímã, Sela, Bolsa de Água Quente, Banho de Folhas e Purpurina (tabela abaixo). | `itens/Uteis`, `itens/{RedeDeDescanso,CornetaItem,PlumaViva}`, `client/itens/` | Uteis |
| **Baú do chefão** | Todo chefão deixa um baú da cor da coroa. Aberto, três prêmios sobem de dentro dele e a pessoa leva um. Fechar sem escolher não gasta nada. | `chefe/BauDoChefe`, `client/tela/TelaBau` | Premios, Chefoes |
| **Prêmio em tudo** | Mestres, ruínas, Donos, terras, vilas, Copa, corridas, ninhos e baús do Minecraft dão coisas de galeto. A cada 5 espécies novas, o Galetário dá um prêmio, e o próximo aparece no pé da página. | `itens/Premios`, `dados/{premios,achados,chefoes,copa}.json` | Premios |
| **Encantados só como evento** | Nenhum Mítico aparece mais à toa. De tempos em tempos um evento com o tema dele se arma no mundo, com aviso, desenho no mapa e uma tarefa; quem a cumpre faz o Encantado chegar (ver "Os eventos dos Encantados"). Fora disso, só como chefão. | `evento/encantado/`, `dados/encantados.json` | Encantados |
| **Evolução no jeito do Cobblemon** | Chegou ao nível, ele fica pronto: um sinal aparece na cara dele, na barra da esquerda, e a pessoa evolui quando quiser, na barra ou na ficha. A troca acontece no mundo, sem tela nenhuma na frente, com a luz do elemento dele. | `evolucao/`, `client/golpe/Evoluindo`, `client/tela/EvolucaoNaTela` | Evolucao |
| **XP mais fácil** | Vencer dá o triplo de antes. Capturar de novo uma espécie já conhecida e trabalhar na base também dão XP. Do 5 ao 20 são 16 vitórias, contra 48 antes (contas no `BALANCEAMENTO.md`). | `rinha/XpBando`, `dados/xp_bando.json` | Xp |
| **Itens no corpo e em ordem** | O que o galeto leva aparece nele: chapéu na cabeça, guizo no pescoço, botina no pé. No criativo, os itens ficam em seis abas por assunto; parar o mouse num item mostra uma ficha com ele em 3D e o que ele faz, em uma linha. | `client/itens/ItemNoCorpo`, `client/tela/FichaNaTela`, `registro/AbaDoMod` | Vestidos, Fichas |

### Os itens úteis

| Item | O que faz | De onde vem |
|---|---|---|
| Milho Dourado | sobe 1 nível | 1ª vitória sobre cada Mestre, chefão de ouro, Galetário, baús raros |
| Espiga Pequena, Média, Grande | 500, 2.500 e 10.000 de XP | quase toda recompensa; 25% de chance de uma Pequena em qualquer Rinha vencida |
| Banho de Folhas | zera a Têmpera de um atributo e devolve tudo em Ração | feito com tigela, folhas e flores |
| Rede de Descanso | cura o Bando inteiro, em qualquer lugar, uma vez por dia | Galetário (10 espécies) |
| Bússola de Pluma | a pluma aponta para o galeto mais perto que a pessoa ainda não tem, até 128 blocos | Galetário (5 espécies) |
| Corneta do Céu | começa na hora o evento de um Encantado | chefão de ouro, Galetário |
| Pluma Viva | cinco da mesma espécie chamam o evento daquele Encantado | cada evento, chefão Encantado de ouro |
| Bolsa de Água Quente | o ovo do ninho choca na metade do tempo; uma por ovo | pedidos das vilas, chefão de prata |
| Caneleira de Chumbo | adereço: dobro de XP, 25% mais lento na Rinha | feita com ferro, couro e linha |
| Cofrinho de Barro | adereço: dobro dos Grãos da vitória | vilas de Kassena |
| Sela de Corrida | montado, 25% mais rápido | corridas: bater a própria marca ou uma sombra |
| Paraquedas de Plumas | na mão, cai devagar e não se machuca | feito com penas, linha e lã |
| Ímã de Ferradura | puxa o que está caído a até 6 blocos; agachado, para | feito com ferro e redstone |
| Purpurina | ele anda soltando brilhos da cor do elemento; outra tira | Copa, concurso de canto, chefão de prata |

Para o Cofrinho ter o que dobrar, vencer uma Rinha passou a dar Grãos: 2, mais 1 a cada 10 níveis do adversário. A Espiga Grande da revanche sai uma vez por dia com cada Mestre.

### Os prêmios, lugar por lugar

| Onde | O que se ganha além do que já havia |
|---|---|
| Mestre | Milho Dourado na primeira vitória; Espiga Grande na revanche |
| Dono | 2 Espigas Grandes na primeira vez; 1 Média nas outras |
| Terra dominada | um ovo da espécie que manda ali; depois, 1 Espiga por dia |
| Ruína | Espiga Grande na primeira vez; Média nas outras |
| Mutirão, galo sem sono, trio | Espiga Grande, Milho Dourado, Espiga Média |
| Velho do Fim | Milho Dourado, Corneta e Espigas entre os presentes de escolher |
| Copa dos Espantalhos | Espigas pelo caminho; Milho Dourado ou Purpurina para quem ganha |
| Pedido das vilas | Bolsa de Água Quente ou Espiga Pequena |
| Baús do Minecraft | Espigas em todos; Milho Dourado nos mais raros (mansão, bastião, cidade antiga, cidade do Fim, câmaras) |
| Ninhos do mato | Espigas no lugar de diamante, ouro e esmeralda |

### Os eventos dos Encantados

O primeiro vem no segundo dia, e os outros a cada dia e meio, mais ou menos. Cada um dura até 12 minutos, fica de 140 a 520 blocos da pessoa, e o mapa mostra onde. Quem chega vê o cenário se montar, e a tarefa aparece escrita em uma linha.

| Encantado | O evento | A tarefa |
|---|---|---|
| Pirococó | ninho em brasa | levar os gravetos para o ninho |
| Cocórrego | conchas da maré | pegar as conchas antes da onda |
| Esporocó | jardim de cogumelos | pular em cima dos cogumelos |
| Cocórak | areia que anda | alcançar o monte que corre |
| Cocórion | argolas de vento | passar por dentro da argola acesa |
| Cocórvolt | hastes da tempestade | acender as quatro hastes juntas |
| Renacocó | as três chamas (no Nether) | repetir a ordem das chamas |
| Sirenocó | música da maré | siga a música, de nota em nota |
| Alvorante | eclipse | pule quando o Sol e a Lua se juntarem |
| Cisnevão | luz da aurora | ande junto com a luz |
| Corvéu | roda de corvos | encoste no que olha para você |
| Alectarion | o general de olhos cobertos | chegue perto dele agachado, sem barulho |
| Vésperon | velas da véspera | acenda as velas que se apagarem |
| Abissário | navio naufragado | siga a bússola e acenda as lanternas do navio |

Todos os números estão em `dados/encantados.json`. Para testar: `/galetos encantado <espécie>`.

## Terra de verdade: brigas, chefões e um mundo espalhado (30/12, versão 0.20.0, pedido do dono)

O dono pediu briga territorial, apelidos com a cara de cada galeto, chefões pelo mapa com recompensa, o mod mais leve **sem perder animação**, e que os galetos parassem de aparecer uns por cima dos outros ("igual ao Cobblemon, que é mais simples").

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Um de cada vez, espalhados** | Os galetos do mato chegam sozinhos (desde a 0.28.0, um em cada quatro ou cinco traz a turma dele), de 24 a 64 blocos da pessoa, e quem não é da mesma turma nunca aparece a menos de 16 blocos de outro (8 na caverna); cabem até 20 em volta de cada um. No mapinha os desenhos são menores, e quem ficaria um em cima do outro vira um só, com o número. Nas terras, a guarda do chefe fica numa roda larga em volta dele. Ninguém mais nasce em bolo nem vem andando atrás de quem joga: cada um passeia em volta do seu lugar. | `spawn/{Visitas,Lugares}`, `mato/vida/PassearGoal`, `client/mapa/{Mapinha,Radar}` | Visitas, Mapa |
| **Briga por território** | Um canta, o vizinho responde, os dois se encaram e trocam golpes de verdade, com os gestos e os efeitos da Rinha. Quem perde larga penas e foge. Quem ganha canta, vira o dono do pedaço e fica cansado por um minuto: quem o desafiar nessa hora o encontra com metade do Vigor. | `mato/vida/{BrigaGoal,Conversa}`, `mato/Famosos`, `rinha/GolpeSolto` | Brigas |
| **Invasão** | De vez em quando, um galeto de fora entra numa terra dominada e briga com o chefe dela, na frente de todos, até alguém ajudar um dos lados. Expulsar o invasor rende grãos e a amizade daquela terra. | `terra/Terras` | Terras |
| **Chefões** | Galetos enormes, de coroa, espalhados pelo mundo. A coroa diz a força (tabela abaixo) e aparece no mapa. Na metade da Vida ele se zanga e bate mais forte. | `chefe/Chefoes`, `dados/chefoes.json` | Chefoes |
| **Apelidos com a cara de cada um** | Ao dar nome a um galeto, o dado sugere nomes da espécie dele: o Pirococó pode ser Brasa ou Vulcão; o Cocórrego, Cascata ou Pororoca. São oito por espécie em português e oito em inglês. | `captura/Apelidos`, `dados/apelidos.json` | Nome |
| **Câmera dos golpes especiais** | Nos golpes que só uma espécie sabe, a câmera corta para perto de quem ataca e as placas saem da frente; na batida, corta para quem leva, e volta. Só na primeira vez de cada golpe em cada Rinha. Quem mexe na câmera, ou pediu golpes leves em Ajustes, não é interrompido. | `client/tela/CamaraDaRinha` | Camara |
| **R pula o fim da Rinha** | Depois do último nocaute aparece um botão "R Pular". Um toque acaba com as mensagens, a festa e a espera da última Pena, e o galeto volta para a pessoa em menos de um segundo; XP e prêmios saem na hora. Com uma Pena na mochila, quem pula as mensagens ainda vê o vencido tonto e escolhe: capturar ou R de novo. Se é uma Lenda, que a Pena pega com certeza, o jogo avisa antes de deixá-la ir. Quem sai andando para longe também encerra a festa. | `rinha/CenaFinal.pular`, `rinha/Rinha.pular`, `client/tela/PularFesta` | CenaFinal (`GALETO_PARTE=pular`) |
| **Arrastar no Bando** | Segure um galeto e solte-o em outro lugar para mudar a ordem do time (ou Shift com as setas). O escolhido continua o mesmo. | `client/tela/TelaEquipe`, `captura/OrganizarBando` | Time |
| **Menos telas** | Ficha, Golpes e Linhagem viraram três páginas com as mesmas fitas. Quem quer conversar (galista, aprendiz, celeiro) usa uma tela só. Começo e metas cabem numa página cada. | `client/tela/{PaginaDoGaleto,TelaConversa,PaginaComeco}` | Telas, Galista, Aprendiz |
| **Começo que fala menos** | Quatro avisos repetiam na conversa o que o cartão do guia já mostra: saíram. Enquanto ele ensina a lutar e a capturar, o canto da tela é só dele: metas e receitas valem, mas não aparecem por cima. A cartela se apresenta com os três primeiros carimbos, num aviso só. Na primeira tela, cada galeto diz o que tem de melhor em duas palavras ("Muita força", "Muita magia"). | `guia/Guia`, `client/tela/GuiaNaTela`, `client/mixin/ToastManagerMixin` | Estreia, PrimeiraHora |
| **Mais leve** | As mesmas animações, os mesmos desenhos, com menos trabalho: ossos prontos uma vez só, animações guardadas em menos memória, brilho desenhado só onde há brilho, e um `.jar` mais apertado. A cena `Leveza` confere que nenhum movimento mudou. | `client/{OssoPronto,AnimacoesLeves,BrilhoParcialGeoLayer}`, `ferramentas/enxugar_jar.py` | Leveza |

### Os chefões

O mundo de cima é dividido em quadrados de 384 blocos, e em cada um cabe um chefão, nunca a menos de 200 blocos do começo do mundo. Quem chega a 192 blocos fica sabendo dele, e o ícone entra no mapa. Três dias depois de cair, outro toma o lugar.

| Coroa | Nível | Quem é | O que deixa |
|---|---|---|---|
| Bronze | 15 | Caipira ou Raçudo dali | 30 grãos, 3 Penas de Primeira e o Baú de Bronze: Espigas ou itens simples |
| Prata | 30 | Raçudo ou Campeão dali | 60 grãos, 5 Penas de Primeira e o Baú de Prata: Espigas Médias, um item útil ou um adereço |
| Ouro | 50 | Campeão ou Encantado dali | 120 grãos, 8 Penas de Primeira e o Baú de Ouro: 2 Milhos Dourados, um ovo da espécie dele, ou a Corneta / 3 Plumas Vivas |

No baú, a pessoa escolhe 1 de 3 (0.21.0). Todos deixam também o item raro da espécie e experiência do Minecraft (as bolinhas verdes). Perto do começo só há bronze; quanto mais longe, mais prata e ouro. Os números estão em `dados/chefoes.json`; mudou nível ou Vigor, meça de novo com `ferramentas/simular_rinha.sh chefes 300 chefao`.

**Com amigos:** cada chefão luta com uma pessoa por vez, e quem está a até 48 blocos também ganha a recompensa.

## Mandar no galeto sem abrir nada, e o Vésperon (30/12, versão 0.19.0, pedido do dono)

O dono pediu "menus simplificados e objetivos", trocar o galeto da barra da esquerda sem abrir a mochila, botões que digam o que cada coisa faz e um botão de voltar. O estudo, com as regras e a conta de cliques, está em [estudos/menus_simples/ESTUDO.md](estudos/menus_simples/ESTUDO.md).

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Trocar o escolhido** | Seta para cima ou para baixo, ou **R** apertado e a roda do mouse. A barra abre por um instante com os nomes. É ele que sai, luta, ajuda e recebe item. | `captura/Escolhido`, `client/tela/Escolhendo` | Time |
| **Roda de ações** | Segurando **R**, o escolhido aparece no meio e em volta dele oito botões: Soltar ou Guardar (ou Rinha!, com um indomado na mira), Montar ou Levar, Dar item, Golpes, Ficha, Nome, Ajudar e Bando. Cada um sempre no mesmo lugar. Levar o mouse para o lado e soltar a tecla já escolhe. | `client/tela/{TelaRoda,Acoes}` | Roda |
| **Bando novo (G)** | Uma página só: os cinco à esquerda, o escolhido de corpo inteiro no meio, e à direita "Bom contra", "Cuidado com", o jeito dele e os golpes, em desenho. Embaixo, os botões. "Dar item" abre ali mesmo o que serve para ele. | `client/tela/TelaEquipe` | Time, Telas |
| **Setinha de vantagem** | Com um indomado na mira, cada um da barra mostra se leva a melhor (verde) ou a pior (vermelha). Conta só os elementos. | `dados/Vantagem` | Time |
| **Voltar** | Uma seta no canto de cima, à esquerda, em toda tela. Leva à página anterior; na primeira página, fecha. | `client/tela/TelaBase` | Telas |
| **Guia** | Ganhou o passo de trocar de galeto. | `guia/Passo` | Guia |

### O Vésperon (#041)

O Cavaleiro da Asa Caída: **Encantado** (Mítico), **Escuridão e Gelo**. O modelo é o aprovado V4, sem nenhuma mudança. Ele tem tudo o que os outros têm: animações, ovo, retrato, estátua, constelação, estandarte, quadro da ala, trabalho, habitat e despojos.

- **A espada pesa.** A asa direita dele é uma lâmina, e a esquerda não obedece: arrasta, chega sempre atrasada e só acorda quando a escuridão manda. Isso vale em todos os movimentos dele. Ele não tomba de lado como os outros: crava a espada, aguenta de joelhos e só então desaba.
- **Quatro artes que só ele faz:** três cambalhotas com a espada, cada uma mais alta (**Três Quedas**); a estocada comprida com o rasgo para cima (**Estocada do Inverno**); duas voltas de lâmina e a asa caída que desaba no chão (**Bote no Breu**); e o uivo de joelhos (**Uivo da Véspera**). O efeito acompanha cada pancada, e não só a última.
- **A ficha entrou na 0.20.0** (a seção de cima). Na 0.19.0 os números eram provisórios, e ele ainda não tinha passiva.

## Golpes de outro nível, e passivas que se veem (30/12, versão 0.18.0, pedido do dono)

O dono pediu: "melhore eles ao máximo, aproveite das animações dos galetos também [...] isso se inclui as passivas". Os efeitos dos 321 golpes foram refeitos ou revistos um a um; nenhum número do combate mudou. O estudo, com as regras, está em [estudos/efeitos_golpes/ESTUDO.md](estudos/efeitos_golpes/ESTUDO.md).

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Cada elemento com vida própria** | O fogo estoura, esfria e vira fuligem; a onda quebra; o gelo racha; o cipó cresce; o raio se abre em galhos. São 96 filmes de cubinhos no lugar de formas que só cresciam. | `ferramentas/efeitos_filmes.py`, `client/golpe/Modelo` | Golpes |
| **Sai do corpo** | Bicada nasce no bico, asada na asa, pisão no pé, e o rastro segue o corpo. Quem prepara vai ficando aceso na cor do golpe. | `client/golpe/{Pontas,Rastro,Corpo}` | Golpes |
| **O chão sente** | Os blocos pulam em onda, voam cacos do próprio chão e fica uma marca que some: queimado, geada, poça, musgo, sol riscado. | `client/golpe/Chao` | Golpes |
| **Luz de verdade** | O golpe clareia o ar e o chão em volta. De dia quase não se nota; à noite e na caverna, manda. O fogo de um também clareia o corpo do outro. | `client/golpe/{Luz,Corpo}` | Golpes (`GALETO_HORA=midnight`) |
| **Palco** | Nos golpes grandes, no golpe-marca de cada galeto adulto e nas passivas do Pirococó, do Alvorante e do Alectarion, o mundo atrás da luta escurece devagar e volta. | `client/golpe/Palco` | Golpes |
| **O galeto aparece** | Escudo, chama e "ficou mais forte" não cobrem mais o corpo: fecham e logo descem, ou são finos. O golpe que passa rente à câmera encolhe, e nunca tapa a tela. | `client/golpe/{Gestos,Peca}` | Golpes, Passivas |
| **A passiva à vista** | O que está valendo fica em volta do galeto, com a conta certa: as chamas do Renacocó, as emendas do Kintsugema, a água guardada do Cocórrego, e também veneno, queimadura, tontura e barragem. | `rinha/Auras`, `client/golpe/Permanentes` | Golpes (`auras`), Passivas |
| **A passiva que age** | Cada passiva tem um estouro só dela na hora em que muda a luta. | sinais `passiva_<passiva>` | Golpes (`passivas`) |

O jeito **Leves** (e o automático, quando o jogo engasga) mostra os mesmos golpes com menos cubinhos.

## A alma do galeto: todas as animações refeitas (30/12, versão 0.17.0, pedido do dono)

O dono pediu: "quero cada movimento muito bem animado, nada feito às pressas". Todos os clipes dos 40 galetos daquela versão foram refeitos; modelo e textura não mudaram. O estudo, com as regras e as medidas, está em [estudos/animacao_voxel/ESTUDO.md](estudos/animacao_voxel/ESTUDO.md).

| O que mudou | Como se vê | Código | Cena |
|---|---|---|---|
| **Andar, trotar, correr, virar** | O pé que pisa não escorrega, o corpo cede no passo, a cabeça fica parada no ar e salta para a frente. Entrou o passo do meio, o trote. Para virar, a cabeça vai antes e os pés marcam passo. | `entidade/GaloEntity`, `dados/Animacoes.passo` | Movimento |
| **26 gestos de golpe** | Cada um dos 321 golpes tem um gesto de corpo: bicada, esporada, asada, sopro, pisão, guarda... Antes eram dois para todos. | `dados/GestosDoCorpo`, `gestos.json`, `rinha/ClipesRinha` | Golpes, Movimento |
| **Golpes exclusivos** | 32 atuações que só um galeto faz. O efeito é o mesmo; o corpo agora atua junto. | `ferramentas/animacao/mestre/truques.py` | Golpes |
| **A pancada pesa** | Na batida os dois param um instante e quem levou treme. Em cheio, sai do chão e cai cambaleando. | `client/golpe/EfeitosDosGolpes.sentir` | Movimento |
| **Rabo, crista e panos soltos** | Balançam de verdade ao arrancar, frear, virar e cair. O corpo se inclina na curva. | `client/movimento/Maciez` | Movimento |
| **Nada pula** | De um movimento para outro, a pose passa macia. | `client/movimento/Maciez` | Movimento |
| **Cada um é cada um** | Peso, passo e jeito de correr próprios (o Taturico vira bola), e uma mania só dele quando está parado. | `mestre/{jeitos,manias}.py` | Movimento |

De longe (28 a 48 blocos), o balanço e as passagens não são calculados. A duração da Rinha não mudou: a batida continua no mesmo instante.

## Tudo em 3D (29/12, versão 0.15.0, pedido do dono)

O dono pediu uma revisão geral, com atenção aos efeitos dos golpes, e foi claro: figura (PNG) como animação num jogo 3D fica tosco. As animações dos galetos não mudaram, só os efeitos.

| O que mudou | Como ficou | Código | Cena |
|---|---|---|---|
| **Os golpes** | Cada um dos 318, mais a Concentração, tem um efeito próprio: o preparo em quem usa, o caminho até o outro, a batida e o que sobra. Tudo é modelo 3D de cubinhos (80 modelos: bico, garra, onda, chama, raio, gelo, fênix…), com luz e sombra nos lados. Nada de figura virada para a câmera. | `client/golpe/`, receitas em `ferramentas/efeitos_golpes.py`, modelos em `ferramentas/efeitos_modelos.py` | Golpes, Passivas (`golpes`) |
| **Os sinais** | Cura, queimadura, gelo, tontura, escudo, clima e os outros avisos da Rinha usam os mesmos modelos. São 37. | `rinha/RedeRinha.Efeito` | Golpes (`sinais`) |
| **As coisas miúdas** | Fumacinha, coração, nota, chama, faísca, gota, estrela de quem caiu, pena solta e pena dourada também são 3D, no mod inteiro. As penas que giram na captura, também. | `efeito/Miudos`, `client/golpe/Soltas` | Miudos, Captura |
| **Metas numa página só** | As metas, a cartela, as coleções, a escada e os pedidos das vilas moram na orelha "Metas". A página que se abre dali tem uma orelha para voltar. | `client/tela/{Marcadores,TelaCaderneta}` | Orelhas, Telas |
| **Ajustes** | A engrenagem do livro abre Sons, Mapa, Ajuda e **Mundo**. | `client/tela/TelaSons` | Ajustes |
| **O mundo do jeito de cada um** | Na parte Mundo, sem comando: quantos galetos no mato, se há bravos, Rinhas fáceis (o adversário bate com 75%), XP normal, dobro ou triplo, dias especiais e galetos no mapa. Só o dono do mundo muda; no servidor, quem tem permissão de operador. | `jogador/AjustesDoMundo`, `registro/ModRegras` | Ajustes |
| **Na captura** | A plaquinha da mira some enquanto o feixe segura o galeto. | `client/tela/AjudaNaTela` | Captura |

**Como mexer num efeito:** a receita é uma linha em `ferramentas/efeitos_golpes.py` (`ID | paleta miúdo | gesto; gesto; gesto`); rode o arquivo e ele grava os dados. O vocabulário dos gestos está em `client/golpe/Gestos.java`. `EfeitosTest` cobra uma receita para cada golpe do jogo.

## Planejado e de perto (29/12, versão 0.14.0, pedido do dono)

O dono viu um galeto quebrando blocos longe dele e itens que não caíam, e pediu: trabalho natural, bloco por bloco, na frente do galeto; uma área escolhida pela pessoa para cada trabalho; e o jogo todo mais fácil de aprender.

| O que mudou | Como ficou | Código | Cena |
|---|---|---|---|
| **De perto** | O serviço andava pelo relógio, sem esperar o corpo. Agora nada se quebra enquanto o galeto não chega e não fica de frente. Vale para a tecla Z, a base e a Prancheta. | `trabalho/AteOBloco`, `Bicada`, `Tombo` | Companheiro, Postos, Obra |
| **Os itens** | O que ele quebra cai no chão, e ele recolhe com o bico e entrega. Nada some, nem no criativo; o que cairia num buraco ele puxa. | `trabalho/companheiro/{Papo,Catar}`, `Cata` | Companheiro |
| **A área** | A Estaca de Trabalho: cavar, lenha, roça e construir, com corda e bandeirinhas. | `trabalho/area/`, `client/obra/{Demarcar,Cercado}`, `client/tela/TelaArea` | Area |
| **Só quando pedem** | De fábrica, ele não continua mais sozinho o que a pessoa começou. | `jogador/Preferencias` | Companheiro (`quieto`) |
| **Menos coisa repetida** | Pedreira e Toco do Lenhador aposentados; as teclas N e B saem vazias. | `registro/AbaDoMod`, `client/mapa/Mapa` | Mapa |
| **O livro cresce** | O Galetário começa com a caderneta e o mapa. As outras orelhas nascem quando há o que ver nelas: recados no primeiro recado, cartela com 3 espécies, coleções com 5, estandarte no primeiro degrau ou na primeira pluma, plantas depois do poleiro, álbum na primeira foto. | `client/tela/Marcadores` | Telas (`orelhas`) |
| **"E agora?" numa tecla só** | Enquanto se aprende, J abre "Como se joga". Quando os 14 passos acabam, o cartão diz uma ideia do que fazer, e J leva à página em que o galeto a aponta; em "Como se joga" há um botão para lá. | `client/tela/{GuiaNaTela,TelaGuia}` | Guia |
| **Livro de receitas** | As sete penas ficam num botão só, e as três anilhas noutro. | `data/galetocraft/recipe` | — |
| **O guia** | Um passo novo, "Dê um trabalho a ele": quem pede a primeira ajuda ganha uma Estaca. Quem monta o poleiro ganha a Prancheta de Obra. São 14 passos. | `guia/Passo` | Guia |

## Mais simples, mais vivo (29/12, versão 0.13.0, pedidos do dono)

O dono pediu: inicial na primeira forma, evolução no nível 20, mecânicas que uma criança entenda, um tutorial, soltar o galeto com o R, câmera livre na Rinha, um mundo cheio de galetos vivendo, construções e regiões com dono, o time na tela, nome para o galeto, uma caixa enorme e um curador, os dois feitos na mesa de trabalho, e níveis que não assustem.

| O que mudou | Como se joga | Código | Cena |
|---|---|---|---|
| **Começo e evolução** | Escolhe-se uma das oito primeiras formas. No nível 20 ele fica pronto, e a pessoa evolui quando quiser (jeito novo na 0.21.0, ver acima; antes o jogo perguntava numa tela). Nível, Sangue, Têmpera, golpes, nome e história continuam. | `evolucao/`, `captura/EscolhaInicial` | Evolucao, Estreia |
| **O guia** | Um cartão no lado direito diz uma coisa por vez, com a tecla desenhada e uma seta que aponta para onde ir. São 13 passos, cada um com um presente. A tecla **J** ("Como se joga") mostra os treze, com desenho; dá para pular um passo ou esconder o guia. | `guia/`, `client/tela/GuiaNaTela`, `client/tela/TelaGuia` | Guia, PrimeiraHora |
| **O time na tela** | Os cinco do Bando, embaixo do mapinha: cara, nome, nível, Vigor e quanto falta para subir. Dourado é quem sai primeiro, verde é quem está solto, apagado é quem descansa. | `client/tela/TimeNaTela` | Time |
| **O time na mochila (E)** | Os mesmos cinco ao lado da janela. Clicar abre o Bando nele, com tudo o que é dele; o botão direito só o escolhe. | `client/tela/TimeNaMochila` | Time |
| **Nome** | Na ficha, clicar no nome (ou no lápis). Até 14 letras, com um dado que sorteia ideias. Solto no mundo, ele anda com o nome em cima da cabeça. O nome de guerra continua existindo ao lado. A regra `galetocraft:so_nomes_prontos` desliga a escrita. | `captura/Renomear`, `client/tela/TelaRenomear` | Time |
| **Vigor entre as lutas** | Depois de uma luta no mato, o Vigor fica como estava. Volta sozinho (do zero ao inteiro em 5 minutos), dormindo na cama ou no **Curador**. Com menos de 20% o galeto descansa e não entra na Rinha. Lutas de Mestre, escada, Copa e as outras com regra própria começam sempre inteiras. | `cura/Saude` | Time |
| **Curador** | Bloco: três Grãos, um lingote de ferro e tábuas. Um clique cura os cinco, e os ovinhos acendem um por um. | `cura/CuradorBlock` | Time |
| **Caixa de Galetos** | Bloco: tábuas, um baú e um lingote de ferro. É só por ela que se troca quem está guardado. São 50 caixas de 30 lugares (1.500), e aparece mais uma quando a última enche. | `registro/CaixaBlock`, `captura/Caixas`, `client/tela/TelaCaixa` | Plantel, Time |
| **Soltar com o R** | Sem galeto na mira, o **R** solta o escolhido do Bando para passear junto, e o recolhe. Com um indomado na mira, começa a Rinha. | `rinha/GerenciadorRinhas`, `casa/ColoEMontaria` | Solto |
| **Rinha para assistir** | A câmera gira com o mouse em volta da luta e chega mais perto com a roda. As placas ficaram pequenas e nos cantos, cada golpe tem a sua cor e diz se é forte ou fraco, e a luta conta em frases curtas o que aconteceu. | `client/tela/CamaraDaRinha`, `client/tela/TelaRinha` | Camara, Narracao |
| **Jeito simples** | O galeto é contado em quatro coisas com estrelas (Vida, Força, Defesa e Rapidez), e a força do golpe em palavras. O Embalo se usa sozinho. Quem gosta de números liga em **Z** → Opções → Fichas. | `client/tela/Simples`, `Opcoes.detalhes` | Simples |
| **Mato cheio** | Os galetos chegam em turmas com um chefe: seguem, brincam de pega-pega, ciscam, bebem, medem forças, chegam perto de quem passa e debandam juntos. | `spawn/Visitas`, `mato/vida/` | Turmas |
| **Terras com dono** | Pedaços do mapa em que uma espécie manda, com uma estátua gigante no meio e um chefe bem maior que os outros. Quem o vence fica amigo da terra: ganha um prêmio e, a cada dia em que volta, um presente. | `terra/Terras`, `terra/TerraEstrutura` | Terras |
| **Treze maravilhas** | Construções soltas pelo mapa: Labirinto Verde, Ninho Gigante, Galo de Pedra, Balão-Galo, Moinho Velho, Torre do Vigia, Acampamento Vazio, Navio Encalhado, Casa na Árvore, Esfinge-Galo, Ovo de Gelo, Carroça Tombada e Pegada Gigante. Cada achado dá Grãos e entra no mapa; as treze dão uma Pena Mestra. | `terra/Maravilhas`, `terra/Solta`; desenho em `ferramentas/` | Terras |
| **Níveis do mato** | Até 5 níveis acima ou abaixo do mais forte do Bando, dentro da faixa de cada raridade (Caipira até o 44, Encantado até o 50), e a Lenda sempre no 50. Perto do começo do mundo, quem está começando só encontra gente fraca. | `spawn/NiveisDoMato`, `niveis_do_mato.json` | Niveis |

## Só galetos aprovados no jogo

Por pedido do dono (21/11), só entram no jogo as espécies com modelo oficial aprovado e commitado. Desde 22/12 são as **24** da coleção oficial `modelos/aprovados`; em 27/12 chegaram mais **5** (ver "Os cinco galetos de 27/12") e, à noite, os **2** iniciais dos elementos novos. Para acrescentar uma, registre-a em `ModEntidades.java` e dê um habitat a ela em `habitats.json`. Sem habitat ela fica no jogo, mas não surge sozinha no mundo, e o log avisa ("está no jogo sem habitat").

## Os cinco galetos de 27/12

Garnaparte, Karakanto, Alvorante, Esporacus e Kintsugema entraram a pedido do dono, com o modelo, a textura e as animações dos pacotes dele, sem mudança. Número, raridade, peso, atributos, golpes, onde vive e no que trabalha foram proposta. Em 27/12 o dono aprovou as fichas do Garnaparte, do Esporacus e do Kintsugema e pediu mudança nas do Karakanto e do Alvorante. As fichas novas dos dois ([Karakanto](FICHA_KARAKANTO.md) e [Alvorante](FICHA_ALVORANTE.md)) entraram no jogo em 28/12, e a tabela já mostra os números delas.

| Nº | Galeto | Elemento | Raridade | Peso | Ataque / Magia / Defesa / Def. Mágica / Vigor / Agilidade | Onde vive | Trabalha em | Colo ou montaria |
|---|---|---|---|---|---|---|---|---|
| 025 | Garnaparte | Terra | Caipira | 4,0 kg | 80 / 20 / 55 / 50 / 75 / 90 | planícies (também as nevadas) | obra 2, cuidado 1 | vai no braço |
| 026 | Karakanto | Planta e Terra | Campeão | 9,2 kg | 98 / 42 / 112 / 72 / 105 / 76 | selva de bambu, bosque de cerejeiras | lenha 3, obra 2, plantio 1 (vara a noite) | leva uma pessoa |
| 027 | Alvorante | Ar e Escuridão | Encantado | 9,0 kg | 124 / 118 / 64 / 71 / 78 / 95 | planícies de girassóis e prados, de dia e com céu limpo | carga 3, plantio 2 | leva uma pessoa |
| 028 | Esporacus | Fogo e Planta | Raçudo | 6,9 kg | 110 / 30 / 65 / 55 / 80 / 90 | floresta varrida pelo vento, selva esparsa | fogo 2, lenha 2 | vai no braço |
| 029 | Kintsugema | Terra e Água | Raçudo | 13,5 kg | 35 / 85 / 95 / 90 / 95 / 30 | cavernas verdejantes, rios | rega 2, mina 2 | vai no braço |

- **Passivas e golpes exclusivos:** ver as listas do [COMBATE.md](COMBATE.md). O código está em `rinha/Novatos.java` e as provas em `NovatosTest`.
- **Movimentos próprios na Rinha** (`rinha/ClipesRinha.java`): o banquinho do Garnaparte (Canto Imperial), o ferrão e o teatro do Karakanto, a estocada e o voo do Alvorante, a espora e o espeto do Esporacus, a guarda e a maré do Kintsugema. Eles também têm um passo de esquiva e um de vitória.
- **Voz:** cada um tem a sua, aprovada pelo dono em 27/12 (`galetocraft_dados/vozes.json`).
- **Alas:** Garnaparte é Galiforme; Karakanto, Arcano e Zoomorfo; Alvorante, Arcano e Galiforme; Esporacus, Galiforme e Fitomorfo; Kintsugema, Arcano e Couraçado. Os quadros dessas alas foram repintados com eles.

**Cocórvolt V7.1.** O modelo antigo saiu e entrou o novo, com o Julgamento dos Raios animado. No pacote, as peças vieram numa escala e os movimentos em outra (12,5 e 20 pontos por metro): sem acerto, asa e chapéu se soltavam do corpo. A cópia do jogo põe as peças na escala do modelo mostrado ao dono (`ESCALA_DAS_PECAS`, em `ferramentas/integrar_aprovados.py`); o arquivo aprovado continua como veio.

## Os iniciais de Gelo e de Escuridão (27/12, versão 0.6.0)

O Cisnevão, "O Guardião da Aurora", e o Corvéu, "O Senhor dos Corvos", entraram a pedido do dono, com o modelo, a textura e as animações aprovados, sem mudança. A escolha do começo passou de seis para **oito iniciais**, um de cada elemento.

As fichas dos dois ([Cisnevão](FICHA_CISNEVAO.md) e [Corvéu](FICHA_CORVEU.md)) foram fechadas com o dono em 27/12 e entraram no jogo em 28/12: atributos, passiva, golpes, hábito e a grade de cada nível. Peso, onde vive e trabalho continuam como proposta.

| Nº | Galeto | Elemento | Raridade | Peso | Ataque / Magia / Defesa / Def. Mágica / Vigor / Agilidade | Onde vive | Trabalha em | Colo ou montaria |
|---|---|---|---|---|---|---|---|---|
| 030 | Cisnevão | Gelo | Encantado | 7,4 kg | 48 / 148 / 106 / 84 / 104 / 60 | espinhos de gelo e encostas de neve | cuidado 3, obra 2 | leva uma pessoa |
| 031 | Corvéu | Escuridão | Encantado | 5,4 kg | 128 / 74 / 61 / 83 / 82 / 122 | taigas antigas, de noite | carga 3, mina 2 (vara a noite) | leva uma pessoa |

- **Movimentos próprios na Rinha:** a Aurora de Diamante e o voo do Cisnevão; o Presságio, a Revoada e o voo do Corvéu.
- **Passiva:** o Cisnevão tem o Zero Absoluto e o Corvéu, a Ilusão de Penas (ver [COMBATE.md](COMBATE.md)). Com o Cisnevão entrou também um estado novo, o **Congelamento**.
- **Voz:** o cacarejo de sempre, cada um no seu tom, até as vozes novas serem feitas e ouvidas.
- **Estreia:** o Cisnevão encontra o Libelocó, e o Corvéu, o Vagaló.
- **Alas:** o Cisnevão é Couraçado e o Corvéu é Arcano. Os quadros das duas alas foram repintados com eles.

## Casas dos Mestres, Gelo e Escuridão completos e itens em 3D (29/12, versão 0.16.0)

**Cada Mestre tem uma casa no mundo.** São nove, uma de cada jeito, e nascem em terra nova:

| Mestre | Casa | Como é | Onde |
|---|---|---|---|
| Braseiro | Altar de Cinzas | uma garra de basalto que segura uma chama | deserto e badlands |
| Maré | Pavilhão das Marés | um pavilhão debaixo de uma onda de vidro | praias e manguezais |
| Verdejar | Jardim das Raízes | uma árvore velha que levantou as raízes | florestas e selvas |
| Cascalho | Pedreira | um guindaste, blocos cortados e uma gruta | montanhas e costa de pedra |
| Ventania | Torre dos Ventos | um cata-vento gigante, com birutas em volta | campos, campinas e colinas |
| Faísca | Oficina do Raio | uma bobina de cobre com raios de vidro | colinas de vento e planaltos de savana |
| Terreiro | Dojo de Campo | um dojo de palha com varanda | campos e savana |
| Granizo | Oficina de Gelo | um iglu ao lado de um galo de gelo quase pronto | campos, taigas e encostas de neve |
| Penumbra | Teatro de Sombras | um palco com cortina roxa e um galo de sombra na tela | florestas escuras, taigas e jardins pálidos |

- **O Mestre mora lá.** Fica sentado, repara em quem chega e ensina como no acampamento. O treino é no terreiro da frente da casa, e depois ele volta a sentar.
- **Achar a casa** dá 25 Grãos, um recado, o nome dela na tela e um ponto no mapa. Dentro há um baú.
- **O acampamento continua.** O Mestre não acampa perto da própria casa, e ela fica vazia na Noite dos nove.
- **Nenhuma árvore do Minecraft nasce dentro** (`vila/Clareira`).
- **Onde mora cada coisa:** `ferramentas/gerar_casas_dos_mestres.py` (as nove construções), `terra/CasasDosMestres`, `mestre/MestreEntity` (`morar`), `casas_dos_mestres.json`.

**Gelo e Escuridão ficaram completos,** como os outros seis elementos:

- **Nevasca**, o clima do Gelo, e **Santuário das Sombras**, da Escuridão (números em [COMBATE.md](COMBATE.md)).
- **Dois golpes que os chamam:** Primeira Neve e Cai a Noite. Só se aprendem com Mestre, para não mexer na ficha de ninguém.
- **Dois Mestres novos:** Mestre Granizo, Escultor do Inverno Longo, e Mestra Penumbra, Titereira das Sombras. Desde a 0.27.0 eles são Mestres como os outros: acampam, entram no estandarte, na Noite dos nove, na história e nos enfeites.
- **É tudo proposta:** nomes, visual, números e golpes esperam a opinião do dono (`ferramentas/gelo_e_escuridao.py`).

**Os itens são 3D.** As 45 comidas, bebidas, enfeites e ferramentas que eram um desenho chato, e os ovos de todas as espécies, agora são esculturas de cubinhos na mão, no chão, na estante e na cabeça do galeto que carrega. Na mochila e no quadro continua o desenho de sempre. Cada um tem uma receita em `ferramentas/itens3d_receitas.py`, e `ferramentas/itens3d.py --ver folha.png` mostra todos.

**Efeitos dos golpes:** na engrenagem do livro há três jeitos, **Cheios**, **Automáticos** e **Leves**. No automático, o jogo tira peças dos efeitos se o computador começar a engasgar, e devolve quando folga.

## As primeiras formas dos oito iniciais (28/12, versões 0.11.0 e 0.12.0)

Entraram os oito modelos aprovados, sem nenhuma mudança neles, com as 13 animações de cada um: Cinerim, Marulino e Oleana na **V2** (0.11.0) e Dunico, Ventisco, Trovim, Cisneve e Corvino na **V1** (0.12.0). Pelas cores, pelas roupas e pelos elementos, cada uma é a primeira forma de um dos oito iniciais.

| Nº | Primeira forma | Vira, no nível 20 | Elemento | Peso | Ataque / Magia / Defesa / Def. Mágica / Vigor / Agilidade | Onde vive | Trabalha em |
|---|---|---|---|---|---|---|---|
| 033 | Cinerim | Pirococó | Fogo | 2,9 kg | 30 / 145 / 45 / 75 / 70 / 65 | savana e badlands, de dia | fogo 2 |
| 034 | Marulino | Cocórrego | Água | 4,0 kg | 35 / 35 / 105 / 85 / 120 / 50 | praia e costa de pedra | rega 2, pesca 1, carga 1 |
| 035 | Oleana (só fêmeas) | Esporocó | Planta | 2,5 kg | 20 / 90 / 50 / 115 / 95 / 60 | floresta escura e pântano | plantio 2, cuidado 1 |
| 036 | Dunico | Cocórak | Terra | 5,0 kg | 140 / 20 / 60 / 55 / 110 / 45 | deserto | mina 2, carga 1 |
| 037 | Ventisco (só machos) | Cocórion | Ar | 1,9 kg | 120 / 25 / 50 / 45 / 60 / 130 | colinas varridas pelo vento e picos de pedra | lenha 2 |
| 038 | Trovim (só machos) | Cocórvolt | Elétrico | 2,6 kg | 20 / 120 / 45 / 50 / 80 / 115 | picos irregulares e campina | energia 2 |
| 039 | Cisneve | Cisnevão | Gelo | 3,7 kg | 40 / 115 / 85 / 65 / 80 / 45 | espinhos de gelo e encostas de neve | cuidado 2, obra 1 |
| 040 | Corvino | Corvéu | Escuridão | 2,7 kg | 100 / 60 / 45 / 65 / 65 / 95 | taigas antigas, de noite | carga 2, mina 1 |

**O que é do dono:** o modelo, o nome, o elemento, a raridade e a conta dos atributos (29/12: "de raridade Raro, e se transformam em Míticos ao evoluir; siga a base de um Raro, com as proporções do que eles já possuem na forma final").

- **Raridade:** Raro (na tela, Raçudo). Ao evoluir vira Mítico (Encantado), e a tela da evolução mostra a troca. Isso muda sozinho a captura, o XP e o nível no mato: hoje elas aparecem até o nível 19.
- **Atributos:** somam 430, a soma de todo Raro do jogo, divididos na proporção da forma adulta (que soma 550), de 5 em 5 (`ferramentas/primeiras_formas.py`).

**O que ainda é provisório:**

- **Peso:** a metade do da adulta. **Tempo do ovo:** continua o da família, 30 minutos, porque o dono já tinha dito que o tempo do ovo fica como está.
- **Golpes:** os mesmos da adulta, nos mesmos níveis, menos os três que são só dela.
- **Passiva:** desde a 0.23.0, uma das oito divididas entre Caipiras, Raçudos e primeiras formas (ver [COMBATE.md](COMBATE.md)). Ao evoluir, ganha a da adulta. **Hábito:** nenhum.
- **Número:** o fim da lista, para não mudar o número de ninguém.

**Como estão no jogo:**

- **No mato**, nos mesmos lugares da adulta e bem mais raras (o dono pediu: "mais rara no mato"). Vão no colo, trabalham, têm página, foto, ovo, estandarte e ícone no mapa.
- **No ninho**, do ovo sai sempre a primeira forma da família: de um casal de Pirococós nasce um Cinerim (`NinhoRegras.nasce`).
- **A escolha do começo** é entre as oito primeiras formas, desde a 0.13.0.
- **Ficam de fora:** os times dos Mestres, da Escada, da Copa, dos galistas e das vilas (são mais fracas de propósito), os quadros das alas, as constelações e as estátuas. Quem já tinha completado uma coleção dessas não perde nada.
- **Movimento próprio na Rinha:** a Primeira Chama do Cinerim, no Sopro de Cinzas e no Estouro de Magma; a Onda do Marulino, na Pancada de Maré e na Coluna de Espuma; o Pólen da Oleana, no Perfume Ácido e na Armadilha de Pólen; a Espiral de Areia do Dunico, no Tambor da Areia e no Pisão Sísmico; o Corte de Vento do Ventisco, na Pluma de Corte e no Rasgo de Altitude; o Arco Elétrico do Trovim, no Pulso Condutor e na Ruptura de Alta Tensão; o Cisne de Gelo da Cisneve, no Sopro Polar e na Avalanche; o Eclipse do Corvino, no Ruído Branco e na Luz Apagada. É só visual.
- **Voz:** o cacarejo de sempre, fininho, até a voz nova ser feita e ouvida.
- **A pálpebra delas** se esconde encolhendo, e não recuando como nos outros. Se duas animações fechassem o olho ao mesmo tempo, ela ficaria gigante: o jogo agora segura o tamanho dela (`GaloRenderer.noTamanho`).

## O jogo sem o Nexo (28/12, versão 0.10.1)

- **O elemento Nexo saiu**, a pedido do dono. Ficam os oito da roda e o Neutro.
- **Quetzalcocó** é Ar e Planta. A passiva dele ganhou uma parte nova, também a pedido do dono: na Ventania, golpes super eficazes causam 50% menos dano nele. A lista de efeitos da Rinha mostra isso enquanto a Ventania dura.
- **Ascensão** (era Ascensão do Nexo): agora é de Ar, com os mesmos números. Quem já tinha o golpe continua com ele.
- **A luta da Lenda:** o terceiro canto é o do céu, com o mesmo efeito de antes.
- **Saíram junto:** a fita roxa da taça da Copa, que ninguém conseguia ganhar, a tira roxa do pedestal da estátua do Quetzalcocó e a luz do rubi na coroa do Alectarion.

## O Alectarion e os modelos V7.5 (28/12, versão 0.10.0)

Entraram três modelos aprovados novos, sem nenhuma mudança neles: o **Cisnevão V7.5** e o **Corvéu V7.5**, no lugar das versões de 27/12, e o **Alectarion V7.5** (#032), "O General das Oito Voltas". Ovo, retrato, quadro, constelação, estandarte, estátua, fotos e ícone do mapa foram feitos a partir dos modelos novos.

| Nº | Galeto | Elemento | Raridade | Peso | Ataque / Magia / Defesa / Def. Mágica / Vigor / Agilidade | Onde vive | Trabalha em | Colo ou montaria |
|---|---|---|---|---|---|---|---|---|
| 032 | Alectarion | Terra | Encantado | 64 kg | 90 / 30 / 130 / 105 / 150 / 45 | colinas de cascalho e badlands erodidas | lenha 3, mina 2 | leva uma pessoa |

- **Ficha:** a que o dono fechou em 28/12 ([Alectarion](FICHA_ALECTARION.md)). A altura no jogo é a do modelo, 3,08 blocos com a coroa (a ficha dizia 3,2, a confirmar com o modelo).
- **Passiva:** a Adaptação (ver [COMBATE.md](COMBATE.md)). O Véu de Penas se adapta uma vez a cada elemento do adversário. O estado negativo faz o que faz uma vez, passa no fim da rodada e não pega mais.
- **A coroa acende:** cada uma das oito pedras é um elemento, na ordem da roda do Galetário. Ela brilha fraco com 25% e forte com 50%. O rubi do meio não acende. As luzes são uma camada por cima da textura aprovada (`client/CoroaAcesa`, `ferramentas/gerar_coroa.py`).
- **Oitava Volta:** o cartão do golpe já mostra o elemento com que ele vai sair contra aquele adversário.
- **Movimentos próprios na Rinha:** a Adaptação, no Véu de Penas, e a Oitava Volta.
- **Voz:** o cacarejo de sempre, bem grosso, até a voz nova ser feita e ouvida.
- **Despojos:** 1 ou 2 esmeraldas, e o raro é 1 molde de armadura Enfeite da Sentinela. Proposta: o dono pode trocar.
- **Alas:** Colossais e Couraçados. Quem ainda não tinha o quadro de uma das duas precisa agora dele também; quem já tinha não perde nada.

## As 24 espécies no jogo (22/12)

As duas versões do mod foram juntadas: a que tinha telas, Rinha, Mestres e captura e a que tinha as animações de vida no mundo. Os modelos e as texturas aprovados estão no jogo sem nenhuma mudança (`integrar_aprovados.py --conferir` prova). As animações foram refeitas na 0.17.0, a pedido do dono (ver "A alma do galeto", acima).

**Animações próprias**, e quando tocam:

| Espécie | Animação | Quando toca |
|---|---|---|
| Esporocó | proteção | golpes que protegem ou aumentam a defesa |
| Renacocó | cura | Alvorada Purificadora, Juramento da Fênix e golpes de cura |
| Frankocó | costura tectônica | golpe Costura Tectônica |
| Cabacocó | veredito da porta fechada | golpe de mesmo nome |
| Sirenocó | canto e voo | golpes de música e de suporte; voa pelo mundo |
| Quetzalcocó | tempestade e voo | Cataclismo Celeste e golpes que chamam o clima; voa pelo mundo |
| Wukocó | bastão, solo e voo | golpes do bastão; anda no chão e sobe na nuvem |
| Todos com `apresentacao` | apresentação | ao entrar na Rinha |

**Riscos piscando nas penas.** Vinham das duas faces de cada placa fina disputando o mesmo lugar. O jogo agora desenha só a face que está virada para a câmera.

**Passivas e golpes originais de #019 a #024** funcionam na Rinha (`rinha/Especiais.java`), com teste automático para cada um. A **Ventania do Quetzalcocó** não acaba sozinha: aparece com "∞" na tela, até outro clima entrar.

**Visitas** (23/12, ideia 2): os galetos são a única vida do mundo e chegam perto de cada jogador, um de cada vez (desde a 0.28.0, às vezes em turma). Explorando, até metade do teto, a 24–48 blocos e fora da vista. A cada amanhecer e anoitecer (dormindo também), até três chegam cantando a 12–24 blocos; se não houver vaga, os mais antigos vão embora. De manhã, um galo puxa o outro (cartão aprovado em 23/12): quem já está por ali, até 64 blocos, canta numa fila com as visitas que chegam, do mais longe ao mais perto, um de cada vez, até 8 em uns 10 segundos, e quem fecha é o que dormiu no alto do poleiro. Uma fila por manhã, a mesma para os amigos que estão juntos; debaixo da terra ou numa Rinha não se ouve. Quem vem é quem mora no bioma, pela raridade (peso × chance num sorteio de 10); o que sobra do sorteio é de Caipiras de passagem, no máximo 3 por vez; desde 27/12 a planície tem morador, o Garnaparte, e eles fazem companhia a ele. No fundo da caverna só vem quem é de caverna. O teto é a regra do mundo `galetocraft:visitas_por_jogador` (0 a 10; 0 = ninguém chega, nem os raros).

**Encontros raros** (campo `encontro` do `habitats.json`): Renacocó no Nether, Frankocó na tempestade das montanhas, Sirenocó no mar à noite com chuva, e as duas Lendas: o Quetzalcocó, que só desce na tempestade para quem já tem galetos dos 6 elementos, e o Wukocó, que só vem quando ela acaba. Os três primeiros chegam cantando (23/12, ideia 6): cada um tem a sua melodia, ouvida a até 80 blocos, e penas douradas voam por 5 segundos na direção dele, uma vez por encontro. As melodias estão em `mundo/CantoRaro`.

**A Lenda** (pedido do dono, 25/12: *"Quero deixar os lendários como uma aparição extremamente rara, realmente a captura apenas com a batalha é algo muito bom, e dificultar a batalha com ele"* e *"Não numere ele, apenas deixe muito raro de aparecer, e quando aparecer deixe uma mensagem no chat"*). Não é mais uma só por mundo: vem em uma de cada dez tempestades, perto de quem está em selva ou montanha, uma de cada vez. Quando ela desce, todos leem na conversa, e quem está no mesmo mundo lê também para que lado ela está. Ela espera 5 minutos, mesmo se a tempestade acabar antes. Só aceita a Pena depois de vencida, e aí é captura certa. Quem lança um galeto contra ela sem Pena no inventário é avisado uma vez e pode lutar assim mesmo. Perder não a transforma em rival: ela continua ali, e dá para tentar de novo enquanto não vai embora. Na Rinha, ela tem três vezes o Vigor de uma Lenda e muda de canto a cada barra que cai.

**A segunda Lenda, o Wukocó** (ficha fechada com o dono em 27/12, no jogo desde 28/12). Quando a tempestade termina de dia, uma em cada dez vezes ele desce da nuvem, nas montanhas ou na selva de bambu, a céu aberto, para quem já tem um galeto de nível 50 ou mais. Vem no máximo uma vez por tempestade. O jogo dá 5 minutos depois que a chuva para: se ninguém estiver no lugar certo, ele não vem. A luta é dele, em três barras: na **Nuvem**, tem +25% de esquiva; na **Montanha**, a Tempestade de Areia toma a roda; no **Rei**, o bastão já está no tamanho máximo e ele não para para se gabar. A captura segue a regra da outra Lenda: só depois de vencido.

**Vozes** (23/12, ideia 10; aprovadas uma a uma em 27/12): as 29 primeiras espécies têm voz própria, feita do zero por conta (`ferramentas/sons/voz.py`, com uma receita por espécie em `receitas.py`), sem nenhum som gravado de ninguém. São seis sons por espécie: dois chamados à toa, o cocoricó, a dor, a queda e a alegria. Quem já vale está em `galetocraft_dados/vozes.json`; uma espécie nova fica fora dessa lista, e usa o cacarejo do jogo no seu tom, até o dono ouvir a voz dela. O volume das vozes, da bandinha e o botão do canto raro ficam nas **Opções do terreiro** (a fita ♪ do Galetário), e cada jogador mexe no seu. Com muitos galetos juntos, cada um canta menos vezes: dez fazem tanto barulho quanto um.

**Aprovado pelo dono em 22/12:** o tamanho de #019 a #024.

**Aprovadas pelo dono em 23/12**, as artes do terreiro: poleiro, escada do galinheiro, espantalho, sete cadeiras de macarrão, quatro galistas, plumas e estandarte, fogueira e acampamento dos Mestres, ícones da caderneta, lugares dos Mestres, placas dos motes e fitas da escada. Só mudam se o dono pedir.

**Provisório, à espera do dono:**
- **Chance dos encontros raros** e biomas deles.
- **Golpes de suporte adaptados** (dependiam de regras que o jogo não tem):
  - G082 e N014 ganharam um efeito parecido.
  - "No próprio ou num aliado da reserva" (Renacocó e Frankocó): vai para quem mais precisa, sem perguntar em quem.
  - "+N de energia" para a reserva: vira desconto. Quem entrar gasta 30 de fôlego a menos em cada um dos 2 primeiros ataques, porque todo galeto já entra com o fôlego cheio.
  - Brisa Despertadora: tira qualquer estado negativo, do usuário ou de um aliado da reserva, e quem se curou ganha +25% de Agilidade por 2 rodadas (não existe Sono no jogo).
  - Silêncio do Selo: trava o último golpe do adversário por 3 rodadas (desde 22/12; não existe "defesa especial" no jogo).
- **Aprendizado** de #019 a #022 e #024: a ordem dos golpes por nível é proposta, no mesmo molde das outras espécies (originais nos níveis 17, 37 e 50). Está em `GRADE_PROVISORIA`, no `ferramentas/completar_dados.py`.

**Passivas de #006 a #018** foram refeitas em 01/01/2027 (0.23.0) e estão listadas no COMBATE.md (`rinha/Passivas.java`), com teste automático para cada uma. O resto deste parágrafo é histórico. A Maré de Refluxo do Cocórrego ganhou a parte que faltava na Chuva: recupera 5% do Vigor por rodada. Com ou sem chuva, recebe 10% menos dano e ganha 10 de fôlego a cada golpe que aguenta.

**Todo golpe de suporte que um galeto pode aprender** tem efeito na Rinha.

**Peso:** nenhum golpe depende mais do peso. Os que dependiam (G031, G051, N013 e N017) ganharam outro efeito em 22/12.

## Revisão do combate (22/12, pedido do dono: "elimine redundâncias e torne cada um mais único", "números fáceis")

O guia completo, com regras, passivas e todos os golpes, está em [COMBATE.md](COMBATE.md). Os números e os efeitos dos golpes nas seções mais antigas deste arquivo ficaram como histórico: **quando houver diferença, vale o COMBATE.md.**

- **Números:** porcentagens só 10, 25, 50 ou 100 (5% no que se repete), fôlego e poder de 10 em 10, climas sempre com 5 rodadas.
- **Golpes:** um gancho por golpe e nenhum golpe igual a outro.
- **Texto = regra:** o cartão nasce da regra que o motor executa. Antes, 25 ataques prometiam um efeito que não existia.
- **Fonte:** `ferramentas/revisao_golpes.py`, aplicada por `ferramentas/revisao_combate.py` depois dos exportadores.
- **Medição:** `ferramentas/simular_rinha.sh` luta milhares de Rinhas com o motor do jogo.

**Segunda parte (22/12, "de resto aplique e faça o ajuste necessário"):**

- **Ritmo:** a fórmula do dano perdeu o ×1,2. As lutas duram de 0,2 a 0,3 rodada a mais (tabela no COMBATE.md).
- **Hábitos:** as 32 espécies adultas têm cada uma um jeito de brigar, escrito na tela. O do Wukocó entrou com a ficha do dono, em 28/12.
- **Kit automático:** quem não escolheu golpes leva pelo menos 2 ataques de verdade e o golpe do hábito.
- **Mestres:** o trio não repete galeto, tem um coringa, e o Mestre troca quando está em desvantagem.
- **Têmpera** por vitória e botão de **Rinha acelerada**.
- **Renacocó:** o Bico Luminar passou do nível 5 para o 21 e a passiva virou 3 chamas por Rinha.
- **Ficou para depois, porque depende de escolha do dono:** Rinha entre jogadores. (Os itens que o galeto leva entraram em 24/12: veja "Comida, marmita e adereço".)

## Ideias aprovadas no jogo (23/12)

O dono aprovou 28 ideias da primeira lista do estudo de comentários de jogadores e 14 da gaveta, três delas com mudança. O [ESTUDO.md](estudos/feedback_jogadores/ESTUDO.md) conta como cada uma ficou; aqui está onde cada uma mora, para ajustar depois. Três não estão na tabela: o Vigor do Renacocó, que se muda em `ferramentas/revisao_combate.py`; a licença, em `galetocraft/LICENSE`; e o Aviso na porta, no começo do `README.md`, na descrição do `fabric.mod.json` e em `PAGINA_DO_MOD.md`.

- **Números:** os arquivos `.json` da tabela ficam em `galetocraft/src/main/resources/galetocraft_dados/` e podem ser mudados à mão. Os outros dessa pasta (golpes, espécies, captura e mais alguns) são refeitos por programa: o que você mudar neles se perde quando ele rodar de novo.
- **Textos:** ficam em `ferramentas/idiomas/`, português e inglês na mesma linha.
- **Uma vez por dia:** galista, prêmio da cadeira, espantalho, balaio do poleiro, reduto e Noite dos nove perguntam o dia a `mundo/Dia`, que conta dias de jogo. Com o relógio do mundo parado, o dia continua virando.
- **Um lugar de cada vez:** cada Mestre está no acampamento, na cadeira ou na roda dos Mestres, nunca em dois lugares perto um do outro. Enquanto ele está fora, o acampamento fica aceso e vazio. Cada galeto também está em um lugar só: quem sai no braço, de montaria, para ajudar (tecla Z) ou para a Rinha some do terreiro enquanto você está por ali (até 64 blocos) e volta depois. Em servidor, com os jogadores longe um do outro, o mesmo Mestre pode sentar na casa dos dois na mesma noite.
- **Teste no Minecraft:** `GALETO_MODULO=<cena> gradlew runClientGameTest` (várias cenas: separe com vírgula; em inglês, some `GALETO_LINGUA=en_us`). `GALETO_ANTIGO=1` abre um mundo salvo pela versão 0.1.0 e confere que nada do jogador se perde.

| Ideia | Código | Números e textos | Cena |
|---|---|---|---|
| Visitas dos galetos | `spawn/Visitas`, `spawn/Encontros` | `habitats.json`; regra `galetocraft:visitas_por_jogador` | Visitas |
| Canto do galeto raro | `mundo/CantoRaro`, `mundo/PenaDourada` | melodias no próprio `CantoRaro` | Canto |
| Galeto de pena dourada | `mundo/PenaDourada`; a marca em `galo/Individuo`, sorteada em `GaloEntity.finalizeSpawn` | `pena_dourada.json` (um em cada 100, o passo entre as penas), `idiomas/pena_dourada.json`; desenhos em `ferramentas/gerar_pena_dourada.py` | PenaDourada |
| Galo do telhado | `mundo/GaloDoTelhado*`, `mundo/BuscaDeLugares`, `mundo/GiroDoGalo`; desenho em `ferramentas/arte_blocos.py` | `galo_do_telhado.json`, `idiomas/galo_do_telhado.json` | GaloDoTelhado; com `GALETO_MUNDO=normal`, GaloNoMundo |
| Vozes | `entidade/Vozes` | `idiomas/base.json` (Opções do terreiro, página Sons) | Canto |
| Só galetos no mundo | `mundo/SemBichos`, pacote de dados `so_galetos` | — | SemBichos |
| Sacode a poeira | `rinha/CenaFinal`; clipe `levantar` | — | CenaFinal, Levantar |
| XP do Bando e da captura | `rinha/XpBando` | `xp_bando.json` | Xp |
| Níveis do mato | `spawn/NiveisDoMato`; o nível de quem está na mira em `client/NivelNaMira` e `client/GaloRenderer` | `niveis_do_mato.json`, `idiomas/niveis.json` | Niveis |
| Bater fora da Rinha: ele só foge | `entidade/FugirGoal`, `GaloEntity.hurtServer` | — | SoFoge |
| Rival de topete | `rival/Rivais` | `rival.json` | Rival, RivalPoses |
| Nome de guerra | `captura/NomeDeGuerra`, `rinha/Facanha` | `facanhas.json`, `idiomas/apelidos.json`; regra `galetocraft:so_nomes_prontos` | Nome, NomeRetratos |
| Plumas dos Mestres | `mestre/Plumas`, `mestre/LequeDePlumas` | `idiomas/plumas.json` | Plumas |
| Estandarte do terreiro | `rinha/Estandarte` (`DESENHOS` são de todos, `PRENDAS` vêm das fitas), `rinha/ArenaTerreiro.hastear`; tela `TelaEstandarte` | `ferramentas/gerar_estandarte.py` (desenhos), `idiomas/estandarte.json` (nomes prontos); regra `galetocraft:so_nomes_prontos` | Estandarte |
| Choveu, molhou a Rinha | `rinha/ChuvaDoCeu` | rodadas e bônus da Chuva em `campos.json`, `idiomas/rinha.json` | ChuvaNaRinha |
| Fogueira do Mestre | `mestre/Acampamento` | `acampamento.json` | Fogueira |
| Galista de passagem | `galista/` | `galistas.json`, `idiomas/galista.json` | Galista |
| Caderneta do galista | progressos em `data/galetocraft/advancement/caderneta`; no Galetário, `client/tela/TelaCaderneta` | `ferramentas/gerar_caderneta.py`, `idiomas/caderneta.json` | Caderneta, Agora |
| O bilhete "Agora" (o próximo passo) | `meta/Proximo` (a ordem dos passos), `client/tela/Agora` (o que ele diz e a tela que abre) | `idiomas/agora.json` | Agora |
| Recados | `jogador/Recados` (quem avisa chama `Recados.avisar`); tela `client/tela/TelaRecados` | `idiomas/agora.json` | Agora |
| Cartela do terreiro | `meta/Cartela` (sorteio e linhas), `meta/MetaDaCartela` (as 31 metas e o que conta), `meta/Cartelas` (carimbo, prêmio e festa); tela `TelaCartela`; os fatos da luta em `rinha/Feitos` | `cartela.json`, `idiomas/cartela.json`; desenhos em `ferramentas/gerar_cartela.py` | Cartela |
| A Pena que volta | `jogador/PenaDoJogador`, `jogador/PenaQueVolta` | nível em `penas.json` | Pena |
| A Caixa e os Bandos prontos | `captura/Caixas`, `captura/FiltroPlantel`, `captura/BandosProntos`, `registro/CaixaBlock` | desenho em `ferramentas/gerar_curador.py`, `idiomas/time.json` | Plantel, Time, Sincronia |
| Estreia do inicial | `estreia/`, `rinha/GerenciadorRinhas.estrear`; tela `TelaConvite` | `estreia.json`, `idiomas/festa.json` | Estreia |
| Poleiro | `casa/Poleiro*`, `casa/Moradores` | `poleiro.json`, `idiomas/poleiro.json` | Poleiro |
| Balaio da manhã | `casa/Balaio`, `casa/BalaioRegras`; dica em `client/tela/BalaioDica` | `balaio.json`, `idiomas/balaio.json` | Balaio |
| Canto da manhã em fila | `spawn/FilaDeCantos` (o som em `entidade/Vozes.cantarPara`) | `canto_da_manha.json` | FilaDeCantos |
| Saudade do dono: 1 dia longe, vem um; 3, três; 7, o poleiro inteiro. Quem está no alto do poleiro desce de um pulo; quem não acha caminho a tempo aparece no lugar, com penas | `casa/Saudade`, `casa/UltimaVez` | `saudade.json`, `idiomas/saudade.json` | Saudade |
| Arrasta-pé (disco numa jukebox a até 10 blocos do poleiro) | `casa/Danca`; clipes `dancar` e `dancar_par`, feitos por `ferramentas/animacao/mestre/servico.py` | distância, espera e folga no alto de `casa/Danca`; a festa da saudade passa na frente da dança | ArrastaPe, TerreiroJunto |
| Galeto no braço e montaria | `casa/Colo*`, `casa/Montaria` | `colo_e_montaria.json`, `idiomas/colo.json` | Colo, Montaria |
| Compadres | `lacos/Compadres` | `lacos.json`, `idiomas/lacos.json` | Compadres |
| De volta ao mato | `lacos/Mato`, `lacos/Redutos` | `lacos.json`, `idiomas/lacos.json` | Mato |
| Troca entre amigos | `lacos/Troca` | `lacos.json`, `idiomas/lacos.json` | Troca |
| Bandinha da Torcida | `banda/`, `client/banda/` | `banda.json`; para ouvir sem abrir o jogo, `ferramentas/previa_banda.py` | Bandinha |
| Amigo na arquibancada | `rinha/Arquibancada` | `xp_bando.json`, `idiomas/festa.json` | Arquibancada |
| Cadeira na calçada e motes | `mestre/Cadeiras`, `mestre/Motes`, `rinha/Mote` | `cadeira.json`, `idiomas/cadeira.json` | Cadeira |
| Noite dos nove | `mestre/NoiteDosMestres`, `mestre/Noite*` | `noite_dos_mestres.json`, `idiomas/noite.json` | Noite, SeteCasos |
| Escada do galinheiro (o trio vem no meio do caminho entre a média e o mais forte dos três que lutam) | `desafio/Escada*`, `desafio/TrioDaEscada`, `rinha/Comandante` | `escada.json`, `idiomas/desafios.json` | Escada |
| Espantalho desafiante | `desafio/Espantalho*`, `desafio/Bilhete` | `idiomas/desafios.json` | Espantalho |
| Quadros das alas | `captura/QuadrosDasAlas`, `mixin/PaintingMixin` (voltar igual da parede); tela `TelaAlas` | `idiomas/alas.json`; as pinturas saem de `ferramentas/gerar_quadros.py`, e o tamanho na parede mora ali também | Quadros; `GALETO_QUADROS=1` (mundo antigo) |
| Português e inglês | `texto/Textos` | `ferramentas/idiomas/*.json` e `GLOSSARIO.md`; depois de mudar, `ferramentas/idiomas.py` | TelasLingua, Narracao |

**Sem os bichos do Minecraft** (pedido do dono: "deixe só os galetos"), estas coisas do jogo original mudam:

- lã, couro, carne, ovos, penas, flechas e pérolas de Ender não vêm mais de bicho. Desde a versão 0.7.0 vêm dos **galetos**: carne e penas de todos, couro do Castorocó, lã da Mariposocó, linha do Morcegalo, pérolas do Vagaló, do Alvorante e do Corvéu, ovos das fêmeas do poleiro e dos ninhos (ver "Sobrevivência"). Continuam também nos baús, no balaio do poleiro, no armarinho e na ferraria das vilas. A cama passa a ser feita com 3 fardos de feno em cima de 3 tábuas;
- varas de blaze vêm da Salambrasa e do Faíscocó (o raro deles), de quem é vencido no Nether, dos ninhos de lá e do balaio do poleiro (um Encantado de Fogo com Sangue 150 ou mais traz uma vara ou três pós de blaze por dia; sem esse Sangue, um pó ou creme de magma);
- aldeões e trocas: não há mais aldeão. No lugar das vilas dele nascem as vilas do mod, com gente e comércio (ver "Vilas e cidades"). As vilas que já existem num mundo antigo continuam lá, vazias;
- o dragão: o portal de volta do End abre sozinho;
- 82 metas do Minecraft que pediam bichos ficam escondidas na tela Progressos;
- as colmeias ficam sem abelha e sem mel. Na Câmara do Desafio os geradores ficam apagados, mas os baús e os potes continuam cheios. Na Cidade Ancestral a tela ainda escurece, mas o Sentinela não vem.

Em mundos antigos, os bichos somem ao carregar. Os que tinham nome ou dono ficam copiados num arquivo na pasta do mundo (`galetocraft_bichos_guardados.txt`), e o que carregavam (o baú do burro, a sela, a coleira, a espada que o zumbi apanhou) fica no chão, no lugar deles, sem prazo para sumir. As galinhas da torcida são do próprio mod e continuam.

## Comida, marmita e adereço (24/12)

Três jeitos de ajudar um galeto, sem misturar um com o outro. Números, detalhes e medições estão no [COMBATE.md](COMBATE.md).

- **Comida** (Broa de Fubá, Caldo de Cana, Chá de Boldo): fica na mochila e se usa na luta, pelo botão ITENS. Cabem duas por Rinha, nunca duas iguais.
- **Marmita** (Angu Reforçado, Pimenta-Malagueta, Rapadura): vai com o galeto. Ele come ao entrar em campo na próxima Rinha, e ela acaba.
- **Adereço** (Guizo, Chapéu de Palha, Lenço no Pescoço, Botina, Matraca): fica com o galeto até você tirar.

Cada galeto leva uma coisa só, marmita ou adereço, salva junto com ele.

**Dar e tirar.** Com o item na mão, um clique no ar abre a escolha: o Bando de corpo inteiro, e um clique (ou as teclas 1 a 5) entrega. O que ele levava volta para a mochila. Se ainda sobra item na mão, a tela continua aberta para dar a outro. Na ficha do galeto, no canto do retrato, a medalha mostra o que ele leva; "Tirar" devolve, e com um item na mão dá para clicar na medalha vazia. Soltar no mato ou trocar com um amigo devolve o item ao dono. Soltar e trocar avisam isso na própria tela. Quem está na Caixa não recebe, mas guarda o que já levava.

**Ração de Treino.** Na mesma tela, com mais uma pergunta: qual atributo ganha +10 de Têmpera. No teto de 100, a ração não se gasta.

**O menu ITENS da Rinha.** Uma prateleira com quatro itens por página, em desenho grande: número da tecla, quantos há na mochila e o resultado embaixo ("40→90%"). No pergaminho ao lado, o que ele faz, a barra de antes e depois e se gasta a vez. O que não serve agora fica apagado, e o pergaminho diz por quê. Setas andam, Enter usa, os números (de cima ou do teclado numérico) usam direto (se o item está em outra página, o primeiro toque só mostra), e PgUp e PgDn trocam de página. A marmita ou o adereço de quem luta aparece numa medalha ao lado de "Seu galeto": ela salta quando age, conta os toques do Guizo e se apaga quando já fez a sua parte.

**A câmera acompanha o golpe.** Na hora de escolher, você vê a luta de onde está. Quando os golpes acontecem, a câmera anda para a frente até os dois encherem a cena, vira um pouco para quem age e depois volta. Quem abriu a Rinha de longe também vê tudo de perto. Quem prefere outro ângulo aperta C ou arrasta o mouse, e ela obedece.

**Outras teclas da Rinha.** E liga e desliga o Embalo. F1 tira a tela da frente enquanto os golpes acontecem, para assistir ou filmar; na hora de escolher, ela volta sozinha. FUGIR pede dois toques: no primeiro o botão avisa "Aperte de novo para fugir" e espera 3 segundos. Segurar uma tecla vale por um toque só.

**Receitas**

| Item | Na bancada |
|---|---|
| Broa de Fubá | 2 trigos e 1 açúcar |
| Caldo de Cana | 2 canas e 1 frasco de vidro |
| Chá de Boldo | 2 folhas ou flores e 1 frasco de vidro |
| Angu Reforçado | 2 trigos, 1 cenoura e 1 tigela |
| Rapadura | 4 açúcares, dois em cima e dois embaixo |
| Quirera (rende 4) | 3 sementes e 1 trigo |
| Chapéu de Palha | 5 trigos, na forma de um capacete |
| Guizo | 1 pepita de ferro com 4 pepitas de ouro em volta |

Pimenta-Malagueta, Lenço, Botina, Matraca e Ração de Treino vêm dos comerciantes.

**Onde mora.** Regras fora da luta em `itens/Itens` e na luta em `rinha/Agrados`; telas `client/tela/TelaAgrado`, `RinhaItens` e `Medalha`; números em `itens.json`; textos em `idiomas/itens.json` e `idiomas/agrados.json`; receitas em `data/galetocraft/recipe`; cena Itens.

## O mapa (24/12, pedido do dono)

O pedido: "um mapa no jogo também, que mostre nele os galetos que tem pelo mundo e estão por perto do jogador, apenas um pequeno ícone deles na localização".

| Tecla | O que faz |
|---|---|
| **M** | Abre e fecha o mapa grande. Ele também está na orelha **Mapa** do Galetário |
| *(sem tecla)* | Trocar a distância do mapinha, ou escondê-lo: em Opções do terreiro, Mapa |
| *(sem tecla)* | Marcar o lugar onde você está: no mapa grande, clicando nele |

Desde a 0.14.0 as duas últimas saem sem tecla, para haver menos o que decorar. Quem gosta escolhe uma em Opções › Controles.

**Os galetos por perto** aparecem no mapinha e no mapa grande, no lugar em que estão, até 128 blocos: os do mato, os do seu reduto, o seu rival e o da estreia. Os seus, os da vila, os de outro jogador, o rival de outro jogador e os que estão numa Rinha não aparecem.

| No mapa | O que quer dizer |
|---|---|
| Figurinha do galeto num medalhão creme | Espécie que você já encontrou |
| Vulto com "?" | Espécie que você nunca encontrou |
| Anel dourado com brilhos | Encantado |
| Sol com raios | Lenda |
| Anel vermelho com pontas | O seu rival. O de palha é o rival que você já venceu |
| Anel fino que pulsa | O que o Apito achou. De longe, ele fica na beira do mapinha |
| Anel branco | O que você está seguindo |
| ▲ ou ▼ | Está 8 blocos ou mais acima ou abaixo de você |
| ×3 | São três quase no mesmo ponto |

**O mapinha** fica no alto, à esquerda, dentro de uma peneira. Quem escolhe um canto da direita continua vendo o placar e as legendas do Minecraft: enquanto eles ocupam aquele canto, o mapinha passa para o outro da direita e, se nem ali couber, para a esquerda. E quem deixa uma linha do F3 sempre na tela (quadros por segundo, coordenadas) vê o mapinha começar embaixo dela. O galo do telhado marca o norte. Ele some com F1, com F3, com qualquer tela aberta, na Rinha, em volta da fogueira da Noite dos nove e enquanto os cartões de uma troca entre amigos estão no ar, para não tapar ninguém. A pena dourada não aparece no mapa: quem quer uma tem de olhar o rastro.

**Lugares.** O servidor conta a cada jogador só o que ele já sabe.

| Desenho | Lugar | Quando entra no mapa |
|---|---|---|
| Fogueira | Acampamento de um Mestre | Quem ouviu o berrante ou passou a 32 blocos |
| Cadeira listrada | Mestre na sua cadeira | Enquanto ele está sentado |
| Chapéu de palha | Galista de passagem | Depois que você o vê, a até 40 blocos |
| Cabeça de galo | O seu rival | Depois que ele venceu, até a revanche |
| Ninho | O seu reduto | Sempre |
| Poleiro | O seu poleiro | Sempre |
| Trouxa vermelha | Onde você caiu | Até você voltar lá |
| Casinhas | Vila | Quando você a acha ou ouve falar dela. A de que só ouviu falar fica no mapa até você chegar lá |
| Barraca | Comerciante | Vem com a vila, depois que você a acha |
| Caixote | Mascate, regatão ou feira no sino | Depois que você os vê, a até 40 blocos (a feira, quando o sino toca), até irem embora |

O que está longe espera na beira do mapa, mostrando o lado: o que você está seguindo, os Mestres, a vila mais perto e as suas marcas mais perto, até seis ao todo. Numa cidade cheia, as bancas que ficariam uma em cima da outra só aparecem com o mapa mais perto.

**O mapa grande** guarda todo o chão por onde você passou, em cada mundo e em cada dimensão. Arraste para andar e use a roda para chegar perto ou longe. Com o mouse em cima, tudo diz o nome e a distância; o nível do galeto aparece quando ele está perto o bastante para a mira também mostrar. Clicar abre um cartão:

- **Mostrar o caminho:** por cinco segundos, penas douradas voam para lá.
- **Seguir:** o lugar ou o galeto ganha um anel e fica na beira do mapinha, com quantos blocos faltam, até você chegar.
- **Marcar este lugar:** em qualquer ponto do chão.

A coluna da direita liga e desliga cada tipo de desenho, e a faixa **Por perto**, embaixo, mostra cada espécie que está em volta, da mais perto para a mais longe; se não cabem todas, ficam as raras, e um número diz quantas faltaram. Clicar numa leva o mapa até ela. Dá para usar tudo só com o teclado: as setas ou W A S D andam pelo mapa com uma mira no meio, o Enter abre o que está na mira, e o Tab passa pelos botões.

**Marcas:** até 50 por jogador, cada uma com nome e um de oito desenhos. A tecla de marcar, para quem escolheu uma, marca na hora, com o nome do bioma. Só você vê as suas.

**Opções do terreiro** (a fita ♪ do Galetário, que antes só tinha os sons) ganhou a página **Mapa**: ligar o mapinha, escolher o canto, o tamanho, se em cima fica o norte ou a sua frente, as coordenadas e o que aparece. O mapinha muda ali do lado, na hora. Quem já usa outro mod de mapa começa com o nosso mapinha desligado; a tecla M continua valendo.

**Em servidor:** a regra `/gamerule galetocraft:mapa_mostra_galetos false` esconde os galetos do mapa de todo mundo. Os do Apito continuam aparecendo.

**Para ajustar:** os números ficam em `galetocraft_dados/mapa.json` (até onde um galeto aparece, quantas marcas, a que distância um Mestre é notado) e os textos em `ferramentas/idiomas/mapa.json`. As figurinhas saem da arte aprovada dos 24 por `ferramentas/gerar_icones_mapa.py`; nenhuma foi desenhada à mão. Uma parte nova do jogo que queira pôr um lugar no mapa chama `mapa/Lugares.fonte(...)`. O chão visto fica na pasta do jogo, em `galetocraft_mapa/`; apagar essa pasta só faz o mapa começar em branco.

**Quanto pesa** (medido no Minecraft, com 24 galetos de espécies diferentes em volta e o mapinha no tamanho grande; um tique tem 50 ms):

| O quê | Tempo |
|---|---|
| Desenhar o mapinha | 0,03 ms por quadro (a meta era menos de 1) |
| Desenhar o mapa grande, só enquanto ele está aberto | 1,4 ms por quadro |
| Achar os galetos e manter o chão em dia | 0,2 ms por tique |
| Pintar o chão quando um lugar novo carrega | 0,4 a 0,7 ms por tique; o pior de todos foi 2,2 ms |
| Juntar os lugares, no servidor | 0,002 a 0,004 ms por jogador, a cada 2 segundos |

O quadro inteiro do jogo foi de 37,3 ms sem o mapinha para 38,9 ms com ele. Essa conta foi feita numa máquina sem placa de vídeo, em que o processador faz o papel dela e desenha bem mais devagar; numa placa de verdade ainda não foi medido. O chão visto ocupa até 14 MB da memória jogando e até 130 MB com o mapa grande aberto bem de longe; no disco, cada quadrado de 256 blocos tem de 3 a 80 KB.

**Teste no Minecraft:** `GALETO_MODULO=Mapa`; com biomas de verdade, `GALETO_MUNDO=normal GALETO_MODULO=MapaFotos`; sair do servidor e voltar, `GALETO_DEDICADO=Mapa`.

## Captura e penas (24/12, versão 0.4.0)

Pedido do dono: *"Quero que refaça as penas de captura dentro do jogo, deixe elas mais bonitas visualmente e equilibradas na gameplay"*. Ficaram de fora, por decisão dele, porcentagem na mira e bônus por agachar, dormir ou semente. A soma inteira, o que ela dá em cada situação e as horas da Lenda estão no [BALANCEAMENTO.md](BALANCEAMENTO.md), em "Captura com a Pena".

**No mato**

- O feixe do rubi prende o galeto por 1,5 segundo. Ele bate as asas, as penas giram em volta e o rubi pulsa três vezes, cada vez mais agudo. Nesse tempo ele não anda, não some e ninguém mais tenta nele.
- **Pegou:** uma explosão de plumas da cor do elemento dele, e ele corre pelo feixe para dentro do rubi. Espécie nova solta também plumas douradas.
- **Escapou:** o feixe se parte, ele se sacode e corre. Cada erro ajuda a tentativa seguinte. São três por galeto e por jogador.
- **No terceiro erro ele cisma:** vira as costas para aquele jogador, a plaquinha da mira ganha a palavra "cismado", e a Pena não tenta mais até o outro amanhecer ou até ele comer Quirera. A Rinha continua valendo, e ele não some por isso.
- Sair do mundo, morrer ou ir longe demais desfaz a tentativa sem gastar.
- **Forte demais** (a soma dá menos de 10) nem tenta, e avisa. **Lenda** também não: só depois de vencida.

**Na Rinha**

- Mais três tentativas, novas em cada Rinha. Cada uma custa a vez. O Vigor baixo e os estados ruins ajudam muito, e a cisma não conta.
- **Última Pena:** o galeto do mato que perdeu fica tonto por 8 segundos, com a Pena e um anel de tempo por cima dele. Quem venceu tem mais uma tentativa, com 40 a mais, mesmo se ele estava cismado. A Lenda espera 20 segundos, e a Pena a pega com certeza. Se quem venceu sai do mundo nesse tempo com uma Pena na mochila, a Lenda vai junto, e um recado conta na volta. Nesse tempo nenhuma tela abre sozinha: a tábua do nome de guerra, por exemplo, espera ele sair de cena.
- Continuam certas a revanche do rival de crista baixa e a estreia do inicial.

**A Pena de Captura** nunca se gasta e sobe um nível a cada 5 espécies diferentes capturadas (5, 10, 15 e 20). Quem já tinha nível maior, do tempo da XP da Pena, fica com ele. **As especiais** só se gastam quando pegam; na hora errada dizem por quê, e não contam tentativa.

| Pena especial | Quando serve | O que faz |
|---|---|---|
| do Sereno | à noite | +30 |
| de Toca | caverna (debaixo de pedra ou terra, sem luz do céu) ou Nether | +30 |
| Molhada | ele está na água, ou na chuva a céu aberto | +30 |
| de Chumbo | galeto de 10 kg ou mais | +30 |
| Pé de Vento | Agilidade 100 ou mais | +30 |
| Figurinha | espécie que você já capturou | +30 |
| Pintada | mesmo elemento do galeto escolhido (o da barrinha de baixo) | +30 |
| Teimosa | ele já escapou de você | +30 |
| de Primeira | só na primeira tentativa | +50; se errar, ele cisma na hora |
| de Cafuné | sempre | não soma nada, mas ele chega com 20 de Têmpera no melhor atributo |
| Mestra | sempre, menos em Lenda | captura certa |

A **Pena Mestra** vem uma na primeira vitória sobre cada Mestre. Quem já tinha plumas num mundo antigo recebe as que faltam ao entrar, uma vez só.

**Coisas do mato**

- **Quirera:** jogada no chão, chama o galeto do mato mais perto (até 16 blocos). Ele come por 10 segundos, esquece a cisma e a Pena volta a ter três tentativas. Cada galeto come uma vez por dia. Sem ninguém para comer, ela não se gasta.
- **Café Coado:** 10 minutos de jogo com Raçudos e Campeões em dobro para quem bebeu, nas visitas e nos encontros raros. O tempo aparece na tela e continua de onde parou quando o jogador sai e volta.
- **Vassoura Atrás da Porta:** bloco de parede, feito com 3 trigos e 2 gravetos. Enquanto está pendurada, nenhuma visita do mato chega a 32 blocos dela, nem os encontros raros. Quem já está por perto fica.
- **Apito de Taquara:** penas douradas voam para o lado do galeto do mato mais perto, até 64 blocos, e o mapa o destaca por um minuto. Não se gasta, e descansa um minuto.

| O quê | Código | Números e textos | Cena |
|---|---|---|---|
| A conta | `captura/ContaDaPena` | `penas.json`, `idiomas/captura.json`; `ferramentas/conta_captura.py` | — |
| Tentativa, suspense e resultado | `captura/CapturaPena`, `captura/Tentativas` | `penas.json` | Captura |
| Cisma | `captura/Cisma`, `captura/CismaGoal` | — | Captura |
| Penas especiais | `captura/PenaEspecial`, `captura/PenasMestras` | `penas.json`; desenhos em `ferramentas/gerar_penas_especiais.py` | Captura, RetratosPena |
| O que se vê e se ouve | `client/captura/` (feixe, plumas, braço, marca da última Pena) | sons em `sounds.json`, `registro/ModSons` | Captura |
| Quirera, Café, Vassoura e Apito | `captura/Quirera*`, `CafeCoado`, `VassouraBlock`, `ApitoItem`; na tela, `client/captura/MatoNaTela` | `penas.json`; desenhos em `ferramentas/arte_do_mato.py` | CoisasDoMato |

## Sistemas que melhoraram (24/12, versão 0.4.0)

Pedido do dono: "conserte e/ou adapte sistemas que já temos e que podem melhorar com certeza".

- **XP no mato:** a vitória vale pelo nível de quem luta, e o trio do Mestre paga os três. A conta está no COMBATE.md (seção XP) e as tabelas no fim do BALANCEAMENTO.md.
- **Lado do galeto:** o seu luta sempre à esquerda, embaixo do cartão dele (ver "Câmera", na interface da Rinha).
- **O reduto cresce.** Com 3 iguais soltos vem um por dia; com 6, dois; com 10, um dos dois vem com Sangue melhor (o maior de dois sorteios em cada atributo). A página da espécie e a tela de soltar mostram a conta, um ninho por tamanho. Reduto de mundo antigo conta como 3 soltos. Onde dois da mesma espécie se encontram, o solto vai para o que ainda cresce. Números em `lacos.json`.
- **O Mestre espera.** Ele só acampa perto de quem tem três galetos no Bando, e nunca enquanto os três da estreia estão ali ou a caminho: antes, podia chegar para quem ainda nem tinha com quem treinar. O Mestre que já está acampado continua treinando qualquer um.
- **A estreia não insiste.** O convite do atrevido toma a tela só até você responder ou fechar com Esc. Quem fecha responde quando quiser: é mirar nele e apertar R, e a barra lembra uma vez por minuto. Depois de cinco minutos os três desistem e vão embora. Antes, quem fechava o convite ficava sem Mestre, sem mascate e sem galista enquanto os três estivessem por perto, e a tela se abria de novo a cada encontro.
- **O galista não vai embora de mãos vazias.** Com o Galetário completo não há mais segredo para contar: ele deixa quatro punhados de quirera.
- **O Galetário diz o que fazer agora.** O bilhete "Agora", na orelha nova da Caderneta, mostra sempre o próximo passo (no começo do livro quem fala é o compadre, ver "E agora, compadre?"): escolher o parceiro, vencer a primeira Rinha (ou juntar três no Bando só capturando), pedir a primeira ajuda com a tecla Z, juntar três no Bando, montar o poleiro, achar uma vila, encher o Bando, vencer os Mestres, chamar os sete, vencer os Donos do Pedaço, completar o Galetário, subir a escada e, por último, a Lenda. Depois dela, ele diz quantas metas ainda faltam na Caderneta, e só com as vinte é festa. Ele conta como se faz, e um toque abre a tela que ajuda (com uma fogueira de Mestre acesa, o mapa já aberto nela; com galeto esperando na Caixa, a página do guia que ensina a fazê-la). Achar a vila e montar o poleiro são convites: quem segue sem eles não fica preso. Na mesma página ficam as cinco metas grandes (galetos, plumas, quadros, cartelas e escada), com quanto falta para a próxima prenda, e as vinte linhas da Caderneta, que antes só apareciam na tela Progressos.
- **Os avisos grandes ficam guardados.** Mestre acampado, visita na cadeira, reduto que cresceu, Pena que voltou, rival à espera, segredo de galista, fita, quadro, nome de guerra, a Lenda que desceu ou foi embora: os vinte últimos estão na orelha dos Recados, com o dia, e o que fala de um lugar abre o mapa nele. O ponto vermelho na orelha é recado novo.
- **O diário do Mestre mostra o Mestre.** O retrato é de pé e de frente, sem o acampamento na frente dele, com o time dos dois lados. O do Terreiro luta com qualquer um, então aparecem todos.
- **Nada cortado no meio.** No espantalho só aparecem bilhetes inteiros. Texto que não cabe termina em reticências, e a dica diz tudo. Nome de guerra comprido quebra em outro lugar do cartão. A dica nunca passa da beira da janela, e a de uma linha ou de um botão aparece em cima ou embaixo dele, sem tapar o que está escrito.
- **Os avisos dizem para onde ir.** O berrante conta para que lado o Mestre acampou; a nona pluma explica como chamar os nove; o primeiro carimbo diz onde fica a cartela; e o fim da primeira Rinha manda abrir o Galetário para ver o próximo passo.
- **Os blocos do terreiro se explicam.** Poleiro, escada, espantalho, cadeiras e galo do telhado dizem na dica do item para que servem e como se usam. A página da espécie diz que Mestre ensina cada golpe, a das plumas conta do galo do telhado, e a meta dos compadres diz onde fica a fita.
- **Cada fita da escada dá um desenho.** A fita ganhou a sétima cor, a estrelada, no degrau 30 (`desafio/Fita`). Na primeira vez de cada cor vem um desenho novo para o estandarte: escada (5), ferradura (10), viola (15), cata-vento (20), galinheiro (25) e coroa (30). Vale o recorde, então quem já tinha subido recebe tudo na hora. O que falta aparece apagado na página do estandarte, com a fita e o degrau. É enfeite, nunca força.
- **Cartelas fechadas mudam o carimbo.** Com 5, 10, 25 e 50 cartelas o carimbo fica azul, verde, dourado e de festa (`meta/Tinta`). O rodapé da cartela diz com quantas vem a próxima tinta.
- **A Noite dos nove dá presente.** Depois do cordel, cada um dos três vencidos mostra na mão o que trouxe, e você fica com um só: algo para a Rinha, algo para o mato ou o boneco de barro de quem o traz. O primeiro clique diz o que é; o segundo leva. Na primeira vitória são um adereço que você não tem, uma Pena Mestra ou o boneco; nas outras, três marmitas, duas penas especiais ou um boneco que falta na sua estante. Quem não escolhe em um minuto e meio, ou vai embora antes, leva o que estava olhando ou o boneco. Código em `mestre/Presentes` e `mestre/BonecoBlock`; os sete bonecos saem do corpo de cada Mestre (`ferramentas/gerar_bonecos.py`) e não têm receita.

### Telas sem mouse (24/12)

Toda tela do mod, menos a da Rinha, que tem as teclas dela, funciona também só com o teclado. O mouse continua fazendo tudo o que fazia.

| Tecla | O que faz |
|---|---|
| **Tab** e **Shift+Tab** | Vai para a coisa seguinte ou para a anterior. Passa também pelo que só se lê: a dica aparece como se o mouse estivesse ali |
| **Setas** | Vai para a coisa mais perto naquele lado. Na beira de uma lista comprida, a lista rola |
| **Enter** ou **espaço** | Aciona. Nos botões de segurar, segure |
| **Shift+Enter** | Faz o mesmo que o botão direito (abrir a ficha, ver um golpe) |
| **Page Up** e **Page Down** | Andam uma página da lista, e viram a página da Galolpeteca |
| **Esc** | Volta, igual à seta do canto de cima. Com um galeto na mão, na Caixa, só devolve ele |

- Quem está escolhido pelo teclado ganha um contorno dourado. O mouse andou, quem manda é ele.
- **Listas:** a roda do mouse, as setinhas ▲ ▼ que se clicam e a espiga de milho que se puxa.
- **Caixa de escrever:** as letras são dela e nenhuma tecla fecha a tela. O Tab, a seta para cima e a seta para baixo saem dela para a coisa mais perto. O cursor só entra nela quando a pessoa pede (Enter ou clique), ou numa tela que já abre para escrever.
- **A Caixa sem mouse:** Enter pega o galeto, ele flutua em cima do lugar escolhido, e Enter de novo solta.
- **Som:** clique na madeira, folha virando no livro e pano no estandarte.
- **Orelhas do Galetário:** quando sobra lugar ao lado do livro, o nome vai escrito nelas; em janela pequena ele fica na dica.
- **Galolpeteca:** clicar em quem aprende o golpe abre a página da espécie.

Código: `client/tela/Areas` (o que se toca e se lê), `client/tela/Rolagem` (as listas) e `client/tela/TelaBase` (entrega o mouse e as teclas às duas). Tela nova: `toque.comecar()` no começo do desenho; um `toque.por(nome, …)` para cada coisa que se toca e um `toque.ler(nome, …)` para cada coisa que só tem dica; `toque.contorno(g)` no fim, antes da dica. As linhas de uma lista vão entre `toque.lista(rolagem)` e `toque.lista(null)`. Orelha nova: uma linha em `Marcadores.Orelha`, o desenho `galetario/orelha_<nome>` e os textos `orelha.<nome>` e `<nome>.titulo`. Ponha a tela na cena `Telas`: ela confere, nas duas línguas, que o teclado chega a tudo e que nada sai da janela.

## Grãos e comércio (24/12, versão 0.4.0)

Clicar em quem tem um ofício abre a loja: o retrato de quem vende atrás da banca, o balão de fala, a prateleira, o que ela compra e o seu Papo. É uma tela só para todos os ofícios (`client/tela/TelaLoja`); o que muda é o cenário, o pano, o varal de coisas no alto, a voz e o modo de falar. Tudo funciona com o mouse e pelo teclado (Tab e setas escolhem, Enter compra), e segurar compra mais.

**A moeda** é o **Grão**, milho dourado guardado no **Papo**. O Papo é um número do jogador: não ocupa a mochila, não se perde ao morrer e só ele vê. O item Punhado de Grãos vale 10: usar guarda um (agachado, a pilha toda), e na loja há "Tirar um punhado", para dar a um amigo. **A Rinha nunca paga nem cobra Grão.** Ganha-se de três jeitos:

- **boas-vindas:** 50 na primeira conversa com qualquer comerciante, uma vez só;
- **vendendo o que sobra:** cada comerciante gasta até 50 por dia com você. Coisa com nome, encanto ou estampa ele não aceita, para ninguém vender sem querer;
- **contando histórias** ao cordelista: 25 por espécie capturada, uma vez cada, até cinco por conversa.

**O preço** é sempre 10, 20, 50, 100 ou 200. Ninguém paga multa, só ganha desconto, e vale o maior:

| Desconto | Quanto | Quando |
|---|---|---|
| da terra | 20% | a coisa é típica daquela região |
| freguês | 10% e 20% | depois de 3 e de 10 dias diferentes de negócio na mesma loja (é o cartão de carimbos da tela) |
| oferta do dia | 30% | uma coisa por loja, por dia |
| xepa | 50% | só comida, das 15h às 17h |

**A prateleira** tem as coisas de sempre e duas que giram (três no cordel): cada uma volta em até cinco dias, e nenhuma aparece em dois dias seguidos. O sorteio sai do mundo, da loja e do dia, então é igual para todo mundo e não precisa ser guardado. Cada pessoa leva por dia 5 vezes o que custa 10 ou 20, 2 vezes o que custa 50 e uma vez o que custa 100 ou 200.

| Ofício | Horas | O que faz |
|---|---|---|
| Bodega | 7h às 20h | o de todo dia: café, vassoura, tocha, balde, pão; compra colheita |
| Banca de Quitutes | 5h30 às 20h | comida e a Pena de Cafuné; compra peixe, cana e cacau |
| Casa de Ração | 5h30 às 17h | quirera, ração de treino, feno, sementes; compra trigo |
| Ferraria | 7h às 17h | ferro, malha, guizo, Pena de Chumbo; compra minério e **conserta**: 10 Grãos por quarto de desgaste |
| Banca de Raízes | 7h às 17h | chá, pimenta, mel, planta difícil de achar; compra flor e alga |
| Armarinho | 7h às 17h | adereço, lã, couro, estandarte e a Pena Pintada; compra tinta e bambu |
| Olaria | 7h às 17h | vaso e azulejo; compra argila e areia |
| Barbearia | 7h às 18h | **notícias**: onde mora um galeto que falta, quem é o Mestre acampado (a fogueira ganha nome no mapa), a vila mais perto. A primeira do dia é de graça, as outras custam 10. Sem novidade, ele não cobra |
| Banca de Cordel | 10h às 22h | quadros, discos, matraca, apito; **compra histórias** |
| Garimpo | 7h às 17h | Pena de Toca, bússola, luneta, etiqueta; compra esmeralda, ouro, quartzo |
| Botequim | 18h às 2h | café, petisco e a Pena do Sereno, à noite; compra peixe |
| Mascate e Regatão | quando passam | **só trocam**: a Pena Teimosa, a Figurinha, a de Primeira e uma raridade. O que eles pedem muda todo dia |
| Benzedeira | 6h às 18h | não cobra: uma vez por dia cura você, mata a fome, tira efeito ruim e deixa uma palavra boa para o Bando |

**Fora de hora** ninguém fica na mão: a pessoa atende pela janela, de touca, pelo preço de sempre (sem oferta nem xepa), e conta a que horas abre.

**Não se vende** diamante, esmeralda, netherita, elytra, totem, maçã encantada, estrela do Nether, ovo, vara ou pó de blaze, pérola do Ender, Pena de Captura, Pena Mestra nem galeto. Quem vende cobra pelo menos o dobro do que alguém paga: `LucroTest` procura lucro com todas as receitas do jogo (bancada, fornalha, cortador de pedra, ferraria) e falha se achar algum.

**Para ajustar:**

- **números, mercadorias e horas:** `galetocraft_dados/comercio.json`, escrito à mão, com a explicação de cada campo no começo. Item que ainda não existe no jogo é pulado, não quebra a loja;
- **falas e textos da tela:** `ferramentas/idiomas/comercio.json`. A fala sai de três baldes (o que ela repara em você, o dia ou a região, o ofício) e não se repete no mesmo dia. Os nomes de gente estão em `galetocraft_dados/gente.json`;
- **desenhos:** `ferramentas/gerar_lojas.py` (cenário, toldo, varal, janela de noite, etiquetas, galinha do Papo);
- **código:** `comercio/Comercio` decide tudo no servidor; o pacote do cliente é só um pedido, conferido de novo (distância, preço, estoque, Papo). `Comercio.conversar` começa a conversa com uma pessoa, `Comercio.atender` com uma loja sem ninguém à vista.

Testes: regras em `ComercioTest` e `LucroTest`; no Minecraft, `GALETO_MODULO=Comercio` joga tudo e `GALETO_MODULO=Lojas` fotografa cada ofício nas duas línguas e de noite.

## Vilas e cidades (24/12, pedido do dono: "um mundo mais vivo, adicione vilas/cidades com comerciantes")

No lugar das vilas de aldeão, o mundo novo tem três tamanhos de lugar com gente:

| Tamanho | O que tem | Quanto se acha |
|---|---|---|
| Sítio | 3 casas, 2 bancas, um poleiro com galetos da terra | o mais comum |
| Vila | 6 casas, 6 bancas e a casa da benzedeira, com o marco do lugar na beira da praça | quase tão comum |
| Cidade | umas 22 casas, 11 bancas e a benzedeira, praça calçada com a sua fonte, o marco do lugar e uma pracinha | rara |

- **Onde:** cada lugar do mundo tem o seu jeito de construir. Os povos do mundo, que desde a 0.5.0 são a maioria, estão na seção "Povos do mundo, galetos nas vilas, quadro de pedidos e aprendizes". Os seis primeiros continuam por aí: a **fazenda**, nos campos e bosques, com paiol de roda d'água; a **praia**, na areia, de casa listrada, varanda de palha, passarela de tábua e farol; a **beira do rio**, na selva, no pântano e no mangue, de casa pintada em cima de estacas, rua de toras deitadas e porto com um vapor de roda; a **colônia**, na taiga e na neve, de casa de madeira cruzada com renda branca no beiral, moinho de vento, parreiral, araucárias e salão de baile; o **sertão**, no deserto, na savana e nas terras vermelhas, de fachada colorida com o alto recortado em desenho branco, cisterna no quintal, mandacaru em flor, um galinheiro com cara de galo e a caixa-d'água pintada, que se vê de longe; e a **serra do casario**, no prado alto, no bosque de cerejeira e no morro de vento, de sobrado branco com cada janela de uma cor, rua de pé de moleque, ipê-rosa, entrada por um aqueduto e torre do sino, que toca de manhã, ao meio-dia e às 18h.
- **No morro:** o chão se ajeita para receber a vila, e cada casa fica no seu degrau, com alicerce. Onde a encosta foge de baixo de uma casa, a terra do lugar sobe até o quintal e desce em volta como um ombro de morro; onde o morro é mais alto, ele é cortado até a altura dos telhados. A rua sobe com o terreno, em degraus, corta o barranco e passa por cima da grota numa ponte: dá para ir a pé a toda porta e a toda banca. Onde a vila nasce não nasce árvore, bambu, cacto nem poça de lava do Minecraft, e a pedra das casas não vira carvão nem cascalho. No pé de uma montanha oca, a estalagmite da caverna também fica fora da rua, do quintal e das casas.
- **Na neve:** o povo varre. A rua, a praça e a roda ficam limpas até na nevasca; o quintal, a cerca viva e as árvores ficam brancos.
- **O largo:** toda praça tem no meio nove blocos livres, com um ladrilho de galo no centro, para uma Rinha. Quem está passeando vem ver.
- **A gente:** cada banca tem um dono, e cada casa tem moradores. É sempre a mesma pessoa no mesmo lugar, com o mesmo nome, e na mesma vila ninguém se chama como outro. De dia elas passeiam, trabalham na roça, compram nas bancas e dão bom-dia. No fim da tarde sentam nos bancos. Com chuva ou de noite, entram em casa. As janelas acendem às 18h e apagam uma a uma. O mundo tem no máximo 120 pessoas na rua ao mesmo tempo. Num servidor com jogadores em muitas vilas, quem vende sempre tem lugar, e os que passeiam se repartem entre elas.
- **Os vizinhos:** são dezoito pessoas diferentes: o pescador, a lavadeira, o vaqueiro, o vovô da bengala, a professora, o carteiro, a menina dos ovos, o sanfoneiro, a rendeira... Num sítio ou numa vila ninguém é igual a ninguém. Cada um tem as suas prosas: a primeira conversa do dia é da vida dele, e as outras são do que todo mundo comenta.
- **O largo nunca fica vazio de dia:** sempre há alguém nele, dois a dois, de prosa. Quem passa a menos de seis blocos às vezes ouve o que é (doze conversas, no balão): quem está de prosa só acena e segue falando, e entre um bom-dia e outro sobra um tempo para escutar.
- **As bancas:** abrem e fecham na hora do ofício. Comida abre de madrugada e fecha às 20h; a maioria atende das 7h às 17h; o botequim começa às 18h. Fechada, a banca diz a que horas abre.
- **O nome:** cada vila tem o seu, escrito na placa da entrada. Na primeira visita uma tábua desce no alto da tela, o achado fica nos Recados, e a vila passa a existir no mapa de quem a achou, com as bancas dela.
- **A primeira vila:** quem já tem três galetos no Bando e nunca viu uma vila fica sabendo, uma vez só, para que lado fica a mais perto (até uns 1.600 blocos). Ela entra no mapa, e o bilhete "Agora" diz o rumo. Num mundo antigo em que você já andou muito para todo lado, o aviso pode não vir: as vilas só nascem em terra nova, então caminhe para fora do que já conhece.
- **Os galetos da terra** moram no poleiro da beira do largo, trabalham e passeiam com a gente dali. São da vila: não vão embora com ninguém.
- **Mestres** não acampam a menos de 48 blocos de uma banca.

Onde mora cada coisa:

- **Desenho das casas, praças e ruas:** `ferramentas/vilas/` (um arquivo por estilo em `estilos/`). `ferramentas/gerar_vilas.py` escreve tudo em `data/galetocraft/` e, no fim, confere cada arquivo com `ferramentas/conferir_vilas.py`: um arquivo de mundo errado impediria qualquer mundo de abrir. Para olhar sem abrir o jogo, `ferramentas/ver_vila.py`.
- **Quanto se acha:** no alto de `ferramentas/vilas/obra.py` (`ESPALHA`).
- **Horas, distâncias, quanta gente e quantos ficam no largo:** `vilas.json`. A hora das bancas com loja vem de `comercio.json`.
- **Nomes e falas:** `idiomas/vilas.json`; nomes de gente em `gente.json`; as prosas de cada vizinho em `idiomas/comercio.json` (`comercio.fala.gente.morador.` e o número do corpo).
- **Os corpos:** `ferramentas/gente_do_povo.py` desenha quem vende e seis vizinhos, e `ferramentas/gente_dos_vizinhos.py` os outros doze (`python3 gente_do_povo.py morador --ver PASTA` só mostra; sem `--ver`, grava). Vizinho novo entra no fim da lista, com o tratamento em `gente.json`, três prosas e o número em `Oficio`.
- **Código:** `vila/`. `Povo` diz quem está na rua, `Rotina` (com `Vendedor` e `Morador`) o que cada um faz, `Vilas` em qual vila se está e quais o jogador já achou, `BuscaDeVilas` acha a mais perto sem criar terreno. Na hora de o mundo nascer, `Nivel` e `Calcamento` escrevem a rua no morro (a mesma conta de `ferramentas/vilas/estrada.py`, que desenha e confere), `Clareira` não deixa o mato nem os veios do Minecraft nascerem dentro da vila, `Alicerce` leva a terra até embaixo das casas, `ChaoDoLugar` põe no quintal o chão que já estava ali (é do sertão, que mora em areia, capim e barro) e `Varrida` cuida da neve.
- **Cenas:** Vila (`GALETO_VILA=sitio,vila,cidade,lotada,peso,custo,muitas,manhas` escolhe quais; `peso` mede só quanto a cidade cheia custa ao servidor, `manhas` passa três manhãs seguidas e conta quem não chega à banca, `lotada` enche o mundo de gente até o máximo, `custo` compara o trabalho de gerar com o da vila do Minecraft, vinte vezes cada, e `muitas` põe vinte jogadores em vinte vilas), VilaNoMundo com `GALETO_MUNDO=inteiro`, o único mundo de teste que nasce com construções (`GALETO_VILA=ladeira,agua,mata,cidade` escolhe quais; `caminhos` visita muitas vilas e conta a quantas portas e bancas se chega a pé) e, com `GALETO_REABRE=1`, o mundo fechado e aberto de novo com a mesma gente. `GALETO_ESTILO=praia` faz tudo com as vilas daquele estilo, e aí `GALETO_VILA` também aceita o nome de um bioma (`GALETO_ESTILO=sertao GALETO_VILA=desert,badlands`).

A carne de boi e a de carneiro só vinham do baú do açougueiro das vilas antigas: em terra nova elas não têm mais de onde vir. A bodega e as bancas vendem comida no lugar delas.

## Gente de passagem (24/12, versão 0.4.0)

Quem mora longe de vila também recebe visita.

| Quem | Como chega | O que faz |
|---|---|---|
| **Mascate** | por terra, montado num Cabacocó com manta, balaios, panelas e a mala | apeia perto do jogador, abre a mala e a toalha no chão e vende até o fim da tarde, com o galeto esperando logo atrás. Sem um canto plano em que caibam os dois, vende de cima da sela |
| **Regatão** | por rio, lago ou mar, remando uma canoa de tolda com carranca de galeto | encosta de lado na água mais perto e vende dali mesmo |
| **Feira no sino** | três ou quatro feirantes a pé, com a barraca enrolada nas costas | armam em volta do sino, cada um com o toldo do ofício dele, e ao entardecer desmontam, um depois do outro |

- **Quando:** um dia em cada três vem o mascate ou o regatão, um dos dois, entre 6h30 e 14h30. Quem tem a vez é sorteado; se o lugar não deixa (não há água, não há caminho), vem o outro. Cada sino tem o dia dele, também um em cada três.
- **Chegam de verdade:** saem de um lugar que ninguém está vendo, a 32 a 48 blocos, vêm devagar e gritam o pregão de longe ("Olha a panela!"). Quem está de viagem os encontra pela frente. Às 17h arrumam tudo, acenam e pegam a estrada, e só somem quando ninguém está olhando. Se alguém está com a loja deles aberta, esperam até um minuto; depois se despedem e a loja se fecha.
- **O galista também:** antes ele só vinha até quem estava parado por ali. Agora encontra pela frente quem está de viagem, como o mascate.
- **Um de cada vez:** eles não chegam junto com um galista, com um Mestre nem com a roda da Noite dos nove. Dois jogadores perto um do outro recebem o mesmo.
- **Comprar:** clicar na pessoa, no galeto carregado, na canoa, na toalha ou no balcão abre a mesma loja. O mascate e o regatão só trocam; os da feira vendem por Grãos, como nas bancas das vilas.
- **Quem conta:** parado para conversar, o mascate ou o regatão diz que um sino no terreiro chama feira. A ferraria das vilas vende um por 100 Grãos, nos dias em que ele está na prateleira.
- **O sino:** vale qualquer um, o das vilas vazias do Minecraft em mundo antigo ou um que você pôs no seu terreiro. O primeiro feirante que chega toca, e a linha de aviso diz "Tem feira no sino!". Precisa de lugar plano para pelo menos duas barracas, a 4 a 10 blocos do sino e onde se chegue a pé dele: ninguém arma no telhado nem do outro lado do muro. Num quintal murado, eles aparecem quando você não está olhando; com o sino no alto de uma torre, a feira arma no pé dela e o sino toca pela corda. Tirou o sino, a feira vai embora. As nossas vilas têm bancas, então nelas o sino não chama ninguém.
- **Não mexem em nada:** toalha, barracas e canoa são desenho. Nenhum bloco muda, e o balcão some com a pessoa.
- **No mapa:** aparecem depois que você os vê, até irem embora.
- **Quem sai e volta** no mesmo dia os encontra no mesmo lugar. Fechar o mundo com o mascate por perto pode fazer com que ele já tenha ido quando você voltar.

Onde mora cada coisa:

- **Números** (dias, horas, distâncias, passos, tamanho da feira): `passagem.json`. **Falas e pregões:** `idiomas/passagem.json`.
- **Código:** `vila/passagem/`. `Passagem` diz quem vem e quando, `Viagem` é o dia de cada um (com `Mascate`, `Regatao` e `Feirante`), `Feira` escolhe quem vem e os cantos, `Canto` acha chão plano, `Aguas` acha o caminho da canoa.
- **Quem chega a pé e vai embora** (galista, mascate, feirantes) usa `vila/Estrada`: de onde sair sem ser visto, o encontro com quem viaja e como sumir. O que o galista, os Mestres e o povo têm em comum (não levam dano, não são empurrados, não vão embora num barco) fica em `vila/GenteEntity`.
- **Desenho:** `client/vila/passagem/`. A carga, a toalha, a canoa e as barracas saem de `ferramentas/gente_de_passagem.py`; o balcão é o das bancas das vilas.
- **Comandos de operador:** `/galetos passagem mascate`, `regatao` ou `feira`.
- **Cenas:** Passagem (`GALETO_PASSAGEM=mascate,regatao,feira...` escolhe as partes) e, com `GALETO_MUNDO=normal`, PassagemNoMundo.

## Galetos que trabalham (25/12, versão 0.5.0, pedido do dono: "galetos ajudarem na criação de base, mineração e tudo mais")

Toda espécie sabe de um a três trabalhos, de nível 1 a 4: obra, lenha, mina, plantio, rega, fogo, energia, carga, pesca e cuidado. O nível do galeto apressa o trabalho, e quem faz 300 serviços do mesmo tipo sobe um nível nele, uma vez só. Nada disso mexe na ficha de Rinha. A tabela é `talentos.json`; aparece na ficha do galeto, na página da espécie e no filtro da Caixa.

### O companheiro (tecla Z)

- **Z olhando para alguma coisa** chama do Bando quem sabe fazer aquilo: árvore (o tronco ou a copa; se já falta um pedaço do tronco, ele cuida do que ficou em cima e do toco), veio, corredor na pedra, roça, água, fornalha, baú, muro para completar, casa para medir. Ao lado da mira, uma plaquinha diz a tecla, o trabalho e quem iria.
- **Ele trabalha de perto, um bloco por vez:** anda até o bloco, fica de frente, bica até rachar e só então passa ao seguinte. A árvore, depois da última bicada, tomba inteira; se é baixinha, ele tira antes as folhas do caminho até o tronco. O que cai fica no chão e ele recolhe com o bico; no fim, entrega.
- **Ele só trabalha quando pedem.** Quem gosta que ele continue sozinho o que a pessoa começou liga isso em Opções do terreiro, Ajuda ("Sozinho").
- **Z sem mirar em nada** manda ele de volta; segurar também. Um quadradinho ao lado da barra de itens mostra quem está fora e quanto falta.
- **Por perto, sem pedir nada:** quem é de carga puxa o que caiu no chão e leva um alforje; quem é de fogo ou energia clareia o escuro; quem é de mina fareja veio debaixo da terra; quem é de cuidado cura quem parou de apanhar.
- **Cuidados dele:** não encosta em bloco com lava ao lado, não quebra parede de toras nem copa posta à mão, e só mexe onde a pessoa pode mexer.

### A Estaca de Trabalho: escolher a área (29/12, versão 0.14.0)

Feita de uma pena, dois gravetos e duas toras. Fincar abre quatro desenhos: **Cavar**, **Lenha**, **Roça** e **Construir**. Escolhido um, aponta-se no mundo o canto oposto da área (até 32 por 32), a roda do mouse (ou o R) muda o fundo ou a altura, um clique marca e Shift com clique desiste.

| Área | O que fazem nela | Acaba? |
|---|---|---|
| **Cavar** (azul) | Tiram a terra e a pedra camada por camada, de cima para baixo, até 32 de fundo, e deixam uma escadinha encostada na parede para subir. Fundo 0 só aplaina o que passa do chão. | Sim |
| **Lenha** (vermelha) | Derrubam as árvores que crescerem ali e plantam as mudas em fileiras | Não |
| **Roça** (amarela) | Aram, semeiam, colhem e replantam | Não |
| **Construir** (roxa) | Levantam um muro em volta, até 16 de altura, ou um piso (altura 0), com os blocos que a pessoa pôs na estaca ou no baú ao lado | Sim |

- **Quem trabalha:** quem está com a pessoa e sabe o ofício começa na hora. Perto de um poleiro, os moradores que sabem vão para lá, até três numa área grande. Quem anda com a pessoa volta sozinho à área quando há serviço de novo (a roça amadureceu, puseram mudas ou blocos na estaca), enquanto ela estiver a até 32 blocos; Z na estaca o faz parar.
- **Onde vai o que sai:** para o baú a até três blocos da estaca, ou para a caixa dela.
- **Como se vê:** estacas nos cantos, corda e bandeirinhas da cor do serviço. Quando acaba, elas somem e a estaca mostra uma bandeira de pronto.
- **Longe dali**, a conta continua: ao voltar, os blocos que cabiam naquele tempo foram feitos.

### A base em volta do poleiro

Cada poleiro com moradores é o meio de uma base. Quem mora nele assume sozinho o posto em que é melhor; o dono pode prender um galeto num posto (toque no galeto e no posto, na aba **Base** do poleiro).

| Posto | Trabalho | O que faz |
|---|---|---|
| Estaca de Trabalho | mina, lenha, plantio ou obra | cuida da área marcada (a parte de cima) |
| Bica de Bambu | rega | molha a roça e faz crescer mais depressa |
| Fole | fogo | mantém até 4 fornalhas acesas sem carvão |
| Dínamo | energia | apressa os postos a até 12 blocos e acende as lâmpadas à noite |
| Pesqueiro | pesca | peixe o dia inteiro |
| Prancheta de Obra | obra | levanta casas (a parte seguinte) |

- **A Pedreira e o Toco do Lenhador saíram** das receitas e da aba do criativo na 0.14.0: davam pedra e tora do nada, e a Estaca faz o mesmo no mundo de verdade. Quem já tem um continua com ele funcionando.
- **Carga e cuidado** não têm posto: quem é de carga leva o que os postos fazem até os baús, e quem é de cuidado cura quem está na base e deixa todos 10% mais rápidos.
- **O Cocho** alimenta todos de manhã: a base rende 25% mais naquele dia.
- **De noite** só trabalha quem vara a noite. **Longe da base** a conta anda: ao voltar, o que foi feito está nos baús.
- **Cinco níveis**, cada um com três metas. O alcance vai de 12 a 32 blocos, e o ritmo ganha até 20%.

### A obra

1. A **Prancheta de Obra** abre o livro de plantas: 8 casas para começar e todas as casas das vilas do mundo, um povo por página. As que faltam aparecem em sombra.
2. **Aprender uma planta** é olhar para uma casa de vila e apertar Z: o construtor do Bando a mede com risquinhos de giz. Sem construtor, agachar e clicar nela com a prancheta na mão faz o mesmo. A planta fica na cor em que a pessoa a viu; na prancheta dá para trocar a cor.
3. **Encaixar no terreno:** a casa aparece meio transparente para onde se olha. R vira (ou Shift com a roda do mouse), um clique constrói, Shift com clique desiste. Se algo atrapalha ela fica vermelha e diz o que é. Chão torto ganha alicerce de pedra.
4. **A turma levanta bloco por bloco**, com o material dos baús: madeira, pedra, barro, vidro, pano, metal e luz. Quem não tem base chama o companheiro. Faltou material, a tela diz quanto, e dá para entregar da mochila.
5. **Desfazer** tira só o que os galetos puseram e devolve o material. Baú com coisa dentro e bloco que alguém pôs ficam.

Até três constroem ao mesmo tempo, a obra fica a até 32 blocos da prancheta, e ninguém constrói na base de outra pessoa.

### As estátuas dos galetos

A segunda orelha do Livro de Plantas, "Estátuas", guarda uma planta para cada galeto, na ordem do Galetário. A turma ergue a estátua como ergue uma casa.

- **Como se ganha:** o velho do Fim dá uma a cada três vitórias (a do primeiro do Bando que ainda não tem a dele, então quem escolhe é a pessoa, pondo o galeto na frente), e a Copa dos Espantalhos dá a do galeto campeão. As que faltam aparecem em sombra.
- **Como são:** pintadas, de blocos coloridos inteiros (concreto, terracota, tábua, vidro), tiradas dos próprios modelos aprovados por `ferramentas/gerar_estatuas.py`, que só lê os modelos. Têm de 16 a 27 blocos de altura com o pedestal, que leva a cor do elemento e quatro lanternas.
- **Quanto custam:** de uns 430 (Libelocó) a uns 2.000 (Abissolume) blocos de material, quase tudo pedra e barro. A maior casa de vila pede 3.399.

### Onde mora cada coisa

- **Números:** `talentos.json`, `companheiro.json`, `base.json` e `obra.json`, todos escritos à mão e explicados neles mesmos.
- **Textos:** `ferramentas/idiomas/` em `trabalho.json`, `companheiro.json`, `postos.json` e `obra.json` (os nomes das casas de vila moram aqui também).
- **Código:** `trabalho/` (talentos e mãos), `trabalho/companheiro/` (cada ordem é um arquivo), `trabalho/base/` (cada posto é um arquivo), `trabalho/area/` (cada faina é um arquivo; `AteOBloco`, `Bicada` e `Tombo`, em `trabalho/`, são o passo, a bicada e a queda da árvore de todos), `trabalho/obra/` (`Canteiro` é a conta da obra, `Vistoria` diz se a casa cabe) e, no jogo de quem vê, `client/trabalho/` e `client/obra/`.
- **Plantas do começo:** desenhadas em `ferramentas/gerar_plantas.py`. As das vilas são lidas das próprias peças: vila nova já traz as plantas dela.
- **Cenas:** Companheiro (`GALETO_PARTE=lenha,mina,roca...`), Postos (`GALETO_POSTOS=dia,noite,longe...`) e Obra (`GALETO_OBRA=telas,encaixe,levantar,falta,volta,morro,ajuda,aprender,custo,estatua,galeria`) e Area (`GALETO_AREA=cavar,morro,lenha,roca,muro,piso,base,mudar`).

## Povos do mundo, galetos nas vilas, quadro de pedidos e aprendizes (26/12, versão 0.5.0)

Pedido do dono: "use diferentes culturas e pessoas ao redor do mundo" e "quero algo vivo, que o jogador veja que os galetos coexistem com os seres humanos no nosso mundo".

### Os povos

Os seis jeitos de construir da seção "Vilas e cidades" continuam no jogo, mas num mundo novo aparecem bem menos do que os povos daqui: cada povo do mundo tem quatro vezes o peso de um deles (a Vila do Amanhã é rara de propósito).

| Povo | De onde vem | Onde fica | O que se vê | Prato (1 minuto) |
|---|---|---|---|---|
| Estepe | os pastores nômades da Mongólia | planície, prado alto, planície nevada e morro de cascalho | tendas redondas de feltro com porta pintada, e uma tenda inteira em cima de uma carroça | Buuz: Resistência |
| Nilo | o Egito antigo, uns 3.300 anos atrás | deserto | casas caiadas de terraço, silos redondos e a picota que tira água do canal | Bolo de Junça: Absorção |
| Japão Antigo | o tempo de Edo, uns 250 anos atrás | bosque de cerejeira, floresta e floresta de flores | madeira escura, telha cinza, casa de banho e a torre de vigia do sino | Soba: Velocidade |
| Kassena | o povo Kassena de hoje, no sul de Burkina Faso e no norte de Gana | savana e savana de vento | casas redondas e quadradas de barro com as paredes pintadas à mão em preto, branco e vermelho, terraços e celeiros de chapéu de palha | Tô com Quiabo: Vida Extra |
| Andes | os povos quéchuas de hoje, na serra de Cusco, no Peru | picos de pedra, morros de vento e prado alto | pedra encaixada sem massa, adobe, telhado íngreme de palha e uma ponte trançada de corda | Batata de Três Cores: Supersalto |
| Fiorde | os nórdicos dos séculos 9 e 10, de roça, tear e porto, na Noruega, na Dinamarca e na Islândia | bosque de neve, taiga e taiga antiga de pinheiro | casa comprida, casa de turfa com grama no teto, rua de tábua, casa do banho e um barco de carga pela metade | Arenque Defumado: Dádiva Marinha |
| Samoa | as ilhas de Samoa, hoje | praia | fale redondo e fale comprido, casas de palha sem parede em cima de pedra preta, em volta de um gramado; forno de pedra, taro, campo de kilikiti e uma canoa dupla de vela em bico | Peixe na Folha: Respiração Aquática |
| Vietnã | o Vietnã, hoje | selva, pântano e manguezal | casa-tubo com loja na rua e pátio no meio, casa de três vãos, casa de estacas da serra e casa de folha do delta, embaixo de lanternas de seda; arrozal em degraus, lago de lótus com teatro de bonecos na água e uma roda d'água de bambu | Phở: Visão Noturna |
| Pérsia | o planalto do Irã | deserto e terras áridas | casa de pátio com torrinha de vento, casa vermelha de barro com balcão de madeira, casa da chuva e tenda preta dos pastores, ligadas por uma rua de arcos; torre de vento de 34 blocos em cima de um tanque, torre dos pombos, romãs e açafrão | Sangak: Queda Lenta |
| Yucatán | os maias de hoje | selva e clareira da selva | casa oval de vara e barro com telhado alto de palma, casa de pedra caiada com pátio e paiol de milho, ligadas pela estrada branca; arco com duas casinhas em cima, poço de água azul, milpa, cacau e abelha sem ferrão | Chocolate da Mata: Força |
| Vila do Amanhã | o futuro | ilha de cogumelos e, mais rara, planície e campo de girassóis | casa impressa em terra, prédio-bosque, estufa, bonde e uma árvore que recolhe sol; nenhuma porta tem degrau | Sorvete de Névoa: Invisibilidade |

- **Gente:** cada povo tem de dez a doze pessoas desenhadas, de várias idades e tons de pele, e sessenta nomes. Os bons-dias, as conversas, o nome das vilas e o das lojas são daquele povo. Em toda vila há também quem veio de outro lugar.
- **Lojas:** as bancas vendem coisas daquela terra e o prato dela, que não existe em nenhuma outra.
- **Plantas de casa:** cada povo tem duas casas próprias para a base, além das que se aprende olhando (seção "Galetos que trabalham").
- **De onde saiu cada desenho:** a pesquisa, com os endereços, está em `estudos/povos_do_mundo/`. Povo novo segue o roteiro de `ferramentas/vilas/POVO_NOVO.md`: nada escrito nas placas, nenhum símbolo religioso, nenhuma roupa sagrada, comida sem ave nem ovo.

### Os galetos que moram nas vilas

- **Quem são:** quase sempre Caipiras daquela terra; um em cada quatro é mais raro, e Lenda não mora em vila. São cinco num sítio, oito numa vila e quatorze numa cidade, sempre os mesmos, cada um com o seu apelido. Têm dono: não se deixam capturar.
- **O que fazem:** cada elemento ajuda no que é seu. Fogo e Elétrico acendem os lampiões do largo no fim da tarde e cuidam do forno; Água rega; Planta e Terra cuidam da horta; outros racham lenha, carregam caixas de uma banca para a outra, pescam ou ajudam na obra. Cada um fica um ou dois minutos num serviço e troca. De vez em quando alguém tira folga e passeia.
- **Com as pessoas:** uma em cada quatro tem um galeto que anda atrás dela, deita ao lado do banco quando ela senta e entra em casa com ela. Criança brinca de pega-pega com o seu. Nas bancas de comida, ferro, barro, pedra, ração, raízes e pano, quem vende tem um ajudante ao lado do balcão. Duas pessoas conversando às vezes falam do galeto, pelo apelido.
- **O canto:** de manhã eles saem do poleiro e cantam; quando alguém vence uma Rinha no largo, os que estão por perto cantam também.

### O quadro de pedidos

Todo largo tem um quadro com três papéis novos por dia. Quem mora ali pede uma ajuda, e a coisa que precisa de conserto fica no largo, com a pessoa ao lado dela.

1. Pegue o papel no quadro, ou clicando na própria coisa. Ele diz de que galeto se precisa, quanto paga e quem do seu Bando serve.
2. Clique na coisa: o galeto que serve sai do Bando, faz e volta. Quem está triste e o bebê que não dorme se consolam com um galeto no seu braço; a encomenda se leva a pé até a outra vila, com a caixa na cabeça do galeto.
3. O prêmio cai no Papo, a coisa fica pronta até o fim do dia, e quem pediu agradece.

| Pedido | O que serve | Grãos |
|---|---|---|
| Forno, cisterna, muda, buraco, varal, lampião | um galeto do elemento | 20 |
| Lenha, carroça, parede, pedra, peixe, canteiro, flores, bolinhos, joelho ralado | um galeto que saiba o trabalho (nível 2: paga 50) | 30 |
| Ponte, pipa, balança da feira | um galeto do peso certo (o peso dele, não o da espécie): 9 kg ou mais, menos de 6 kg, uns 6 kg | 30 |
| Dia triste, bebê que não dorme | um galeto pequeno, no braço | 20 |
| Sino, palco, canto novo | qualquer galeto que cante | 20 |
| Encomenda para a vila vizinha | uma caminhada | 50 |

- Cada pessoa pega até três papéis por dia, somando todas as vilas, e guarda até três. Não há prazo nem multa: dá para largar.
- Os três do dia são de tipos diferentes e nunca pedem o que não vive por perto. Nenhum pede Rinha.
- Sem ninguém que sirva no Bando, o papel diz o que falta. O que você pegou aparece no mapa.
- Para outra pessoa que pegou o mesmo papel, a coisa volta a precisar de ajuda um minuto depois.

### O aprendiz de cada vila

Pedido do dono: "Quero esse tipo de rivais podendo aparecer sempre em todas as vilas!!"

Em toda vila há alguém jovem, sempre de um povo do mundo, que quer ser Galista. Fica no largo treinando com o galeto dele e chama quem passa a até 9 blocos, uma vez por visita. Não anda atrás de ninguém; um clique também abre a conversa.

- **Os cinco encontros:** o primeiro é na hora; entre um e outro ele treina dois dias. O time vai de 1 a 3 galetos (1, 2, 2, 3 e 3), nunca mais do que você tem no Bando, no nível dele. No primeiro luta o galeto que anda com ele; do segundo em diante vem na frente um da espécie que você mais usa nas Rinhas.
- **A roupa conta a história:** chapéu emprestado, enorme, nos dois primeiros; chapéu quase servindo e lenço vermelho no terceiro e no quarto; roupa de festa da terra dele no quinto. Cada pessoa vê o aprendiz como ele está na história dela.
- **Perder também conta:** quem perde ouve uma dica verdadeira, tirada das contas da Rinha: um galeto do seu Bando que ficou de fora e daria trabalho, ou o elemento que faltou.
- **Prêmios:** a primeira vitória dá duas Penas do Cafuné; a terceira, uma Rapadura e um Angu Reforçado; a quinta, um desenho do estandarte que é só daquele povo (se você já tem, uma Pena de Primeira). Grão, nunca.
- **Depois do quinto** ele vira Galista: pede revanche uma vez por dia e às vezes é ele quem aparece na estrada, no lugar do galista de passagem. Quem ainda não tem as cinco vitórias completa nas revanches.
- Rinha interrompida (alguém saiu do jogo) não conta. Fugir conta como encontro, sem vitória.

### Onde mora cada coisa

- **Números:** `vilas.json` (quantos galetos, horas dos lampiões, quem ajuda em que banca), `pedidos.json` (os 24 pedidos, quanto pagam e onde ficam no largo), `aprendiz.json` (encontros, dias de treino, tamanho do time e prêmios) e `povos/<povo>.json` (gente, nomes, bancas, prato e galetos). O peso de cada povo no mundo também mora neste último.
- **Textos:** `ferramentas/idiomas/pedidos.json`, `aprendiz.json` e `povo_<povo>.json`, na mesma pasta.
- **Desenhos:** `ferramentas/gerar_pedidos.py` (as coisas e o quadro), `ferramentas/vilas/estilos/<povo>.py` (casas), `ferramentas/povos/<povo>.py` (gente, aprendizes, prato e parede da loja) e `ferramentas/estandartes/povos.py` (o desenho do estandarte).
- **Código:** `vila/GaletosDaVila` (quem mora), `LidaDaVila` (quem faz o quê), `Compadre` (o galeto de uma pessoa), `Lampioes`, `Coro`; `QuadroMemoria` (os papéis e as coisas de uma vila), `Quadro` (o que cada pessoa pegou e fez) e `client/tela/TelaQuadro`; `Aprendizes` (quem é, a história com cada pessoa, o time e os prêmios), `Aprendiz` (o dia dele no largo), `Rivalidade` (o que fica guardado) e `client/tela/TelaAprendiz`.
- **Cenas:** VidaNaVila (`GALETO_GALETOS=sitio,vila,cidade`), Quadro (`GALETO_QUADRO=papeis,banco,fazer,colo,levar,amanha,antiga,todas` e `GALETO_TAMANHO=sitio|vila|cidade`), Aprendiz (`GALETO_APRENDIZ=largo,sem_galeto,vitoria,derrota,roupas,quinto,revanche,saidas,estrada`) e Povos (`GALETO_POVO=<povo>`). `GALETO_ESTILO=<povo>` vale para as três primeiras e para Vila.

## Chefes (26/12, versão 0.5.0)

As fichas aprovadas estão em `estudos/ideias_dezembro/ESTUDO.md`. Vale para todos: a regra do chefe cabe numa frase, está escrita antes de a luta começar e continua escrita na Rinha; quem perde não perde nada; nenhum chefe persegue pessoa nem quebra bloco; e a Rinha não paga nem cobra Grão.

### Os seis Donos do Pedaço

Caipira também manda. Seis galetos da espécie mais comum possível, um para cada um dos seis primeiros elementos, têm cada um o seu canto no mundo, de duas a cinco vezes o Vigor e uma regra própria, igual para os dois lados. O nome de cada um é o do bicho em que a espécie se inspira, numa língua do mundo.

| Dono | Espécie e nível | O nome | Onde fica | A regra |
|---|---|---|---|---|
| Kimulimuli | Vagalo, 50, só à noite | vaga-lume, em suaíli | florestas de flores e de bétula | as duas Torcidas começam em 50 |
| Siili | Espinhocó, 60 | ouriço, em finlandês | floresta escura, taiga e bétulas antigas | ninguém troca |
| Quirquincho | Taturico, 70 | tatu, palavra que veio do quéchua | savanas e terras áridas | quem tem menos Agilidade age primeiro |
| Paniki | Morcegalo, 80 | morcego, em tagalo | morros de vento, perto de boca de caverna | o mesmo golpe não sai duas vezes seguidas |
| Semender | Salambrasa, 90 | salamandra, em turco | terras áridas e deserto | todos entram com 50 de fôlego |
| Ajolote | Axococó, 100 | axolote, no espanhol do México (do náuatle) | pântano e manguezal | chuva até o fim |

1. Quem chega a 200 blocos do canto de um Dono lê na conversa quem manda ali, e o lugar entra no mapa.
2. Clicar nele, ou lançar um galeto contra ele, abre a placa: a regra, o Vigor dele em pedaços, o amigo que ele chama e o prêmio. Você escolhe quem luta. Ele aparece 1,5 vez maior do que a espécie.
3. Na metade do Vigor ele chama um amigo de outra espécie, que briga no lugar dele até cair. Aí ele volta com o que tinha.

- **Prêmio:** um desenho do estandarte com a cara dele. Quem vence os seis ganha um sétimo.
- **Revanche:** quantas quiser; uma por dia dá XP e Têmpera. Quem já o venceu ganha um aceno quando passa.
- **Uma luta de cada vez:** se alguém está lutando com ele, os outros leem com quem.
- **O galo do telhado aponta os Donos** depois que os nove Mestres já têm pluma, a partir de um galeto de nível 40 no Bando.
- **Onde moram:** a procura acontece uma vez em cada mundo, a mais de 300 blocos do começo e a mais de 250 um do outro, sempre num pedaço grande do bioma dele e fora das vilas. Medido em doze mundos: o mais perto fica a uns 330 blocos na metade deles, e o mais longe (o Semender) a uns 2.500.
- **Quanto se vence** (300 lutas do simulador, no mesmo nível, sem comida): de 49 a 68 em cada 100 com um Bando qualquer, de 87 a 99 com o elemento certo.

**Onde mora cada coisa:** números em `donos.json`; código em `chefe/Donos`, `DonosRegras` e `Clareira` (que escolhe o chão); tela em `client/tela/TelaDono`; desenhos em `ferramentas/estandartes/donos.py`; textos em `ferramentas/idiomas/donos.json`.

### A casa que não estava ali ontem

Floresta escura (ou jardim pálido), de noite. Um rangido de porta, uma fumaça de chaminé e uma janela acesa num canto que estava vazio: é uma cabana, e ela é um Cabacocó sentado.

1. **Quando ela vem:** a cada três noites, no máximo, para quem anda de noite na mata com três galetos ou mais no Bando. Aparece de 30 a 50 blocos, ao lado ou atrás de quem passa, nunca na frente dos olhos. Não está no mapa, e a mira não conta quem é: a surpresa é dela. Ao amanhecer, some em fumaça.
2. **Toc, toc, toc:** clicar nela, ou lançar um galeto, é bater na porta. Ela abre os olhos, fica de pé e a Rinha começa, no nível médio dos três que vão lutar e com o Vigor de dois galetos e meio.
3. **A regra é a janela.** Acesa, porta aberta: pode bater. Apagada, porta fechada: os golpes quase não passam, e ela não ataca. É a hora de respirar, comer ou se curar.
4. **Vencida, ela escolhe com você:** *Vem comigo* (entra no Bando ou na Caixa, no máximo no nível 50, sem gastar a Pena, mas é preciso ter uma) ou *Vai morar na vila* (senta na beira da vila conhecida mais perto que ainda não tem casa assim, com a janela acesa toda noite e um bom-dia para quem passa). Sem pressa: ela lembra que está esperando, e, se você for embora sem responder, volta noutra noite, em qualquer lugar.

- **Prêmio:** o desenho *Casa que anda* para o estandarte, na primeira vitória.
- **Quanto se vence** (300 lutas do simulador, no mesmo nível, sem comida): 76 em cada 100 com um Bando qualquer que lê a janela, 56 com o que bate na porta fechada, 95 a 99 com o elemento certo.
- **Onde ela cabe:** medido na mata de um mundo de verdade, ela acha uma clareira em 1 de cada 3 tentativas; numa noite inteira na mata são umas quinze.

**Onde mora cada coisa:** números em `casa.json`; código em `chefe/CasaDaMata`, `CasaRegras` e `CasasNasVilas`; tela em `client/tela/TelaCasa` (fundos pintados por `ferramentas/gerar_casa.py`); desenho em `ferramentas/estandartes/casa.py`; textos em `ferramentas/idiomas/casa_ruina.json`.

### Ô de casa! (galetos morando nas ruínas)

O templo do deserto, o casarão da mata, o navio encalhado e a torre de vigia do Minecraft têm galeto morando. Nada é construído nem quebrado: o jogo só anota onde a construção está e escolhe, do lado de fora, um chão bom para lutar.

1. **Achar:** ao chegar a uns 70 blocos, um recado diz quem mora ali e a ruína entra no mapa. O dono e três moradores ficam num terreiro colado na construção, diante da porta: o jogo procura chão a partir de 8 blocos da parede e só se afasta se ali não houver lugar (numa mansão no meio de mata fechada, pode ficar a 20). No navio e na torre, que não têm uma porta certa, é do lado por onde a pessoa chega.
2. **Bater:** tocar em qualquer um deles, ou lançar um galeto, abre a porta. Ela mostra a fila inteira: em cada uma das quatro primeiras lutas a pessoa escolhe entre dois moradores, e o dono vem por último.
3. **Cinco lutas seguidas, numa Rinha só, com três galetos.** Cai um, entra o próximo, na mesma roda e sem voltar à porta. Nenhum deles troca com quem espera na fila.
   - **Entre uma luta e outra:** o fôlego volta, e o estado negativo passa. O Vigor fica como está. A primeira troca de cada luta não gasta a vez, para a pessoa escolher quem recebe o que chegou.
   - **Só cabem duas comidas** na visita inteira.
   - **A quinta é o dono**, com o Vigor de três galetos.
4. **Parar é livre:** cada um que cai já deu o que vale (XP, Têmpera, Grãos), mesmo que a pessoa perca ou vá embora depois. Quem foge no meio volta à mesma luta até o fim do dia; *Parar por aqui* encerra a visita. Perdeu, nada se perde: é só bater de novo.
5. **Nunca é igual:** os moradores mudam a cada cinco dias. O dono, nunca.

| Ruína | Dono | Nível do dono | Prêmio da primeira vitória |
|---|---|---|---|
| Templo do deserto | Cocórak | 0,86 da média do time | Relógio de Sol: a sombra gira com a hora |
| Casarão da mata | Esporocó | 0,72 | Vitral de Cogumelos: acende sozinho de noite |
| Navio encalhado | Cocórrego | 0,80 | Sino de Bordo: toca ao amanhecer e ao anoitecer |
| Torre de vigia | Cocórion | 0,74 | Biruta: murcha com sol, se estica na chuva, endoida na trovoada, e diz quanto falta para o tempo virar |

- **Os moradores** são os doze Caipiras e Raçudos, no nível 0,7 da média do time.
- **Também na primeira vitória:** o desenho daquela ruína para o estandarte. Depois, vencer o dono dá um prato de algum povo do mundo, uma vez por dia em cada ruína.
- **XP:** cada uma das cinco lutas paga uma vez por dia em cada ruína.
- **Quanto se vence a visita inteira** (300 visitas do simulador em cada ruína; média das quatro, em 100):

| Nível do time | Time comum, sem comer | Time comum, com as duas comidas | Time escolhido, sem comer | Time escolhido, com as duas comidas |
|---|---|---|---|---|
| 20 | 55 | 71 | 92 | 96 |
| 50 | 62 | 75 | 92 | 96 |
| 80 | 49 | 62 | 88 | 92 |

  Quase todo mundo chega ao dono (de 98 a 99 em 100): quem decide é a última luta. A mais mansa é o templo (76 em 100 no nível 50, sem comer) e a mais dura é o navio (50; no nível 80, só 22).

**Onde mora cada coisa:** números em `ruinas.json`; código em `chefe/Ruinas` e `RuinasRegras`; as lutas seguidas em `rinha/Desafio.Seguidas` e `Rinha.entreLutas`; enfeites em `registro/EnfeitesDoDia` e `ContasDoDia` (modelos por `ferramentas/gerar_enfeites.py`); tela em `client/tela/TelaRuina` (quadros pintados por `ferramentas/gerar_ruinas.py`); desenhos em `ferramentas/estandartes/ruinas.py`; textos em `ferramentas/idiomas/casa_ruina.json`.

### Mutirão: o Empacado

De tempos em tempos um galeto teimoso deita na saída de uma vila e não sai mais. O sino toca, uma linha na conversa chama todos, e de 1 a 4 pessoas tentam ao mesmo tempo, cada uma na sua roda, com o seu Bando e no nível do seu time.

| Teimoso | Elemento | Vigor que cada pessoa põe na barra |
|---|---|---|
| Mariposocó | Fogo e Planta | 4 galetos |
| Quartzaló | Terra e Elétrico | 4,5 |
| Castorocó | Planta e Terra | 5 |
| Libelocó | Água e Ar | 5 |
| Carangocó | Água e Terra | 5,5 |
| Faíscocó | Fogo e Elétrico | 5,5 |

1. **Quando vem:** de cinco em cinco dias, no máximo, a uma das três vilas conhecidas mais perto de alguém que tenha três galetos no Bando (o primeiro vem dois dias depois). Fica três dias. Se ninguém o vence, levanta e vai embora andando.
2. **Onde deita:** fora da porteira, no primeiro lugar em que caibam duas rodas ou mais. No mapa, uma coroa mostra a saída certa.
3. **Uma barra só para todos.** Cada pessoa que entra deixa a barra maior; quem foge leva embora a parte que trouxe. Quem derruba, derruba para todos, na mesma hora.
4. **Um ajuda o outro:** quando o galeto de alguém entra em Embalo, os outros ganham 20 de Torcida. Quem já caiu, ou nem lutou, pode sentar no feno e gritar.
5. **Uma tentativa por dia** para cada pessoa. Caíram todos? Ele cochila meio minuto, a barra volta cheia, e quem ainda não tentou pode ir.

- **A teima dele:** os golpes machucam 50% a mais. Num time abaixo do nível 25 a barra é menor (0,7 no nível 1, subindo aos poucos).
- **Prêmio inteiro para todos os que tentaram**, até para quem caiu antes ou já saiu do jogo (chega quando a pessoa volta): XP de vitória, um prato da terra, o desenho daquele teimoso para o estandarte e o nome na placa da entrada da vila, que mostra os últimos doze.
- **Quanto se vence** (simulador, time comum, sem comida, em cada 100):

| Nível do time | 1 pessoa | 2 | 3 | 4 |
|---|---|---|---|---|
| 10 | 59 | 70 | 79 | 85 |
| 50 | 66 | 81 | 88 | 93 |

  Com o elemento certo, sozinho, são 97. Medido em oito vilas de um mundo de verdade: ele achou onde deitar em todas, com duas a quatro rodas em volta.

**Onde mora cada coisa:** números em `mutirao.json`; código em `chefe/Mutirao`, `MutiraoRegras`, `DeTodos` (a barra e as rodas, que servem a qualquer chefe de todos), `Prendas` (o prêmio que espera por quem saiu) e `desafio/Rodas`; tela em `client/tela/TelaDeTodos`; desenhos em `ferramentas/estandartes/mutirao.py`; textos em `ferramentas/idiomas/mutirao_insone.json`.

### O galo que não dorme

Um trovão acordou um Frankocó, e ele esqueceu como se dorme. Por três noites anda de vila em vila, cantando fora de hora. Cansar o coitado é fazer um favor ao mundo inteiro.

1. **Quando vem:** de dez em dez dias, ao anoitecer (a primeira vez, cinco dias depois), a uma das três vilas conhecidas mais perto de alguém. Todos ouvem o trovão.
2. **Por onde anda:** passa a noite na saída da vila e, quando amanhece, vai a pé para a mais perto em que ainda não esteve, até 1.500 blocos. No mapa, a figurinha dele anda junto. Se alguém chega perto, ele para e espera; não foge de ninguém.
3. **O cansaço é um só para o mundo todo:** o Vigor de 10 galetos ou, com mais de duas pessoas que já o cansaram, 5 por pessoa. **O que se tira não volta**, nem de uma noite para a outra, nem se a luta foi perdida ou largada no meio. Pode-se tentar quantas vezes quiser, até quatro ao mesmo tempo.
4. **Quando o cansaço acaba**, ele boceja, vai devagar até o largo da vila, deita e dorme um dia inteiro. Depois canta na hora certa e vai embora.
5. **Prêmio para todos os que o cansaram**, nem que seja um pouco: uma **rede** para o terreiro, o desenho da touca de dormir para o estandarte, um prato da terra e o nome na placa da vila. Quem não estava no jogo recebe quando voltar.
6. **Ninguém ajudou?** Na terceira noite ele acha um canto quieto e dorme sozinho. Nada quebra, mas não há prêmio.

- **A teima dele:** os golpes machucam 50% a mais, no nível do time de quem luta.
- **Quantas Rinhas uma pessoa sozinha precisa** (simulador, 40 vezes cada): 4 com um time comum (de 2 a 6) e cerca de 3 com o elemento certo. Em quatro pessoas, 2 de cada uma.

**A rede** pede exatamente 3 blocos livres entre dois apoios: postes de cerca, muros, troncos ou paredes. Clique num deles, ou no chão entre os dois. Tirou um apoio, ela cai inteira. De noite dorme-se nela sem mudar o lugar de renascer; de dia, senta-se de lado. Um galeto pequeno deita junto (o que estiver no braço ou ao lado, ou o primeiro pequeno do Bando) e volta para onde estava quando a pessoa se levanta. Não tem receita: é prêmio.

**Onde mora cada coisa:** números em `insone.json`; código em `chefe/Insone`, `InsoneRegras`, `Passada` (o andar de um corpo guiado), `NaSaida` (o chão na saída da vila) e `VaiEmbora`; rede em `casa/RedeBlock` e `casa/Cochilo` (modelo por `ferramentas/gerar_rede.py`); desenho em `ferramentas/estandartes/mutirao.py`; textos em `ferramentas/idiomas/mutirao_insone.json`.

### O velho do Fim

Na beira da ilha do meio do Fim há alguém sentado numa pedra, de costas para quem chega, olhando o escuro. O manto dele tem um retalho de cada povo do jogo. Não diz o nome, e o jogo não avisa que ele existe: depois da Noite dos nove, um galista de passagem e o quadro de pedidos de uma vila cochicham uma vez cada um, e só.

1. **Quem ele recebe:** quem já venceu a Noite dos nove. Os outros ganham uma frase e as costas dele. Depois da primeira conversa ele entra no mapa.
2. **A Rinha grande:** 5 contra 5, os dele no nível 100, sem comida nem adereço. O primeiro é da espécie que a pessoa escolheu no começo do jogo; depois vêm Frankocó, Castorocó, Salambrasa e Libelocó. A cada revanche há uma regra nova riscada na roda à frente dele. Com dez vitórias, o Bando dele passa a ser o da pessoa, igualzinho.
3. **O pedido de hoje:** um por dia do jogo, o mesmo para todos, com prêmio próprio. Em nove dias saem os nove.
4. **Olhar o céu:** sentando na pedra ao lado, acendem-se 29 constelações, uma por espécie, tiradas do contorno dos próprios modelos. A de quem a pessoa já teve brilha inteira e, olhada, conta uma história de duas linhas; a que falta é só um pontinho. Cada um vê o seu céu.
5. **Um gosto de longe:** ele pede o prato de um povo que a pessoa já visitou. Prato entregue, retalho aceso (para quem o trouxe).

| Pedido do dia | A regra | Prêmio |
|---|---|---|
| Só Caipira | 3 contra 3, só Caipiras | 2 Penas de Cafuné |
| Um contra três | um galeto só contra três, que vêm bem mais fracos (55% do seu nível) | 1 Pena de Primeira |
| Doze rodadas | 3 contra 2, vencer até a rodada 12 | 3 Penas Pé de Vento |
| Mesa vazia | 3 contra 3, sem comida nem adereço | 3 pratos de um povo |
| Os galetos dele | 3 contra 3, com os três que ele empresta, no nível 100 | 2 Penas Pintadas |
| Uma família só | 3 contra 3, três galetos com um elemento em comum | 2 Penas do Sereno |
| Porteira fechada | 3 contra 3, ninguém troca | 2 Penas de Chumbo |
| Todos de pé | 3 contra 2, e nenhum dos seus pode cair | 2 Penas de Toca |
| Quem sair, vai | 3 contra 3, com três do seu Bando que ele sorteou | 2 rapaduras e 2 angus reforçados |

- **Prêmios da Rinha grande** (nunca Grão): na primeira vitória, o desenho *Céu de retalhos* para o estandarte; a cada três vitórias, escolher um entre três presentes (uma Pena especial, um prato do mundo ou a planta da estátua de um galeto seu; quem já tem as do Bando inteiro escolhe uma marmita no lugar dela); com dez, a **Roda Riscada**, para o chão do terreiro.
- **Manto inteiro:** com um prato de cada povo, o **Manto de Retalhos**, para a parede, e uma Pena Mestra. Povo que entrar depois ganha o retalho dele.
- **XP:** a Rinha grande rende uma vez por dia; o pedido, na vez em que é cumprido. Com galeto emprestado, os da pessoa só assistem.
- **Onde ele fica:** a uns 50 blocos do meio, do lado oposto à plataforma de chegada e por fora das torres, que tapariam as estrelas. O mundo guarda o lugar. Medido em doze mundos: em onze ele achou chão na primeira tentativa, e no outro na segunda.
- **Quanto se vence a Rinha grande** (300 lutas do simulador, em cada 100):

| Nível do time | Bando qualquer | Bando escolhido |
|---|---|---|
| 70 | 6 | 9 |
| 80 | 16 | 27 |
| 90 | 33 | 42 |
| 100 | 54 | 64 |

  Nos pedidos do dia, com um Bando qualquer, de 42 a 77 em cada 100 (o mais duro é a Mesa vazia).

**Onde mora cada coisa:** números em `velho_do_fim.json` e estrelas em `constelacoes.json` (tiradas dos modelos por `ferramentas/constelacoes.py`); código em `chefe/VelhoDoFim`, `VelhoRegras` e `VelhoEntity`; o que o motor ganhou em `rinha/Desafio` (`comAte`, `emprestando`, `pedindo`, `comAgrados`); enfeites em `registro/EnfeitesDoVelho`; no cliente, `TelaVelho`, `VelhoRenderer` e `CeuDoVelho`; corpo, manto e retalhos por `ferramentas/gerar_velho.py`; desenho em `ferramentas/estandartes/fim.py`; textos em `ferramentas/idiomas/velho_copa.json`.

### A Copa dos Espantalhos

No largo de toda cidade há um espantalho segurando uma lousa. Um clique nele abre a chave: oito Bandos, três lutas seguidas (quartas, semifinal e final), sem inscrição nem aposta, quantas vezes a pessoa quiser.

1. **Quem compete:** cópias dos Bandos de quem joga neste mundo, estejam as pessoas no jogo ou não (até seis), e, no que faltar, gente dos povos, com os galetos da terra de cada um. Pelo menos um é sempre da própria cidade. No lugar de um amigo fica um espantalho com o nome dele. O mundo lembra os três que lutam por cada um (o escolhido e mais dois), dos 32 que jogaram por último.
2. **O que se sabe antes:** quem são os oito, os três galetos de cada um e a regra (o mote) de cada fase. Os golpes ficam em segredo.
3. **Entre uma luta e outra:** a pessoa vê quem vem e escolhe outros três, do Bando ou da Caixa, na ordem em que entram. O Bando volta inteiro, os do outro lado vêm no nível do trio, e não vale comida nem adereço.
4. **As outras lutas** se resolvem sozinhas, com o mesmo motor, no nível de quem joga. Quem cai vê a Copa chegar até o fim e começa outra quando quiser. Só não conta a luta que o próprio mundo atrapalhou.

| Até onde foi | O que leva (cada prêmio sai uma vez por semana do jogo) |
|---|---|
| Semifinal | 1 prato do povo de quem ela venceu e 2 Espigas pequenas |
| Vice | 2 pratos, 1 Espiga média e, à escolha, 2 Espigas médias, 1 Purpurina ou 2 Penas de Cafuné |
| Campeã | a **Taça da Copa**, o desenho *Taça de palha* do estandarte, a planta da estátua do galeto do último golpe e, à escolha, 1 Milho Dourado, 2 Purpurinas ou 1 adereço |

- **A taça** tem na chapa o nome de quem ganhou e o do galeto do último golpe, e na alça uma fita da cor do elemento dele. Quebrada, volta para a mochila com tudo escrito. O nome do último campeão fica também na plaqueta do espantalho daquela cidade, para todos.
- **A estátua:** se a do galeto do último golpe já está no Livro de Plantas, vem a de outro do time; se estão todas, 2 Espigas grandes no lugar.
- **XP e Têmpera:** cada fase rende na primeira vitória da semana. Grão, nunca.
- **No mapa:** a cidade fica marcada enquanto há uma Copa no meio ou um prêmio esperando.
- **Como jogam os outros:** quanto mais perto da taça, melhor eles escolhem golpes e trocam de galeto (`fases`, em `copa.json`).
- **Chance de levar a taça**, em cada 100 Copas (simulador, de 200 a 400 por nível). O combinado era 25 e 50:

| Nível do time | Os mesmos três nas três lutas | Três escolhidos a cada luta |
|---|---|---|
| 10 | 26 | 64 |
| 50 | 26 | 54 |
| 80 | 23 | 53 |

**Onde mora cada coisa:** números em `copa.json` e o lugar no largo em `pedidos.json` (campo `copa`); código em `desafio/` (`Copa`, `Chave`, `CopaRegras`, `CopaBlock`, `TacaBlock`), a luta por conta em `rinha/Disputa` e quem vem das vilas em `vila/Competidores`; no cliente, `TelaCopa` (que divide a folha do time com a `TelaNoite`, em `TelaDeTrio`), `CopaRenderer` e `TacaRenderer`; espantalho, taça e os rostos da chave por `ferramentas/gerar_copa.py` (povo novo pede para rodá-lo de novo); desenho em `ferramentas/estandartes/copa.py`; textos em `ferramentas/idiomas/velho_copa.json`.

## Eventos (26/12, versão 0.5.0)

O mundo tem um calendário que dá a volta em cinco dias e começa no quarto dia do mundo. Cada evento tem o seu dia nessa volta, e dois dias são sempre livres: é neles que o Mutirão e o galo que não dorme chegam. Nunca duas coisas no mesmo dia. Ninguém é cobrado por não ir: o que não deu hoje volta outro dia.

**Quem conta da véspera:** a barbearia, a casa de chá ou café (o botequim) e um papelzinho preso no quadro do largo. No dia, sai uma linha na conversa, uma vez só. A regra do mundo `galetocraft:eventos` desliga tudo isso.

### A lua cheia

De oito em oito noites, a mesma do céu do Minecraft.

- **Os três da noite saem em dobro:** Vagaló, Cabacocó e Sirenocó.
- **Pena dourada:** 1 em cada 50 nascidos nessa noite, em vez de 1 em 100.
- **O mato canta:** quem dorme acorda para cantar para a lua.
- **As vilas não se recolhem cedo:** a gente fica na rua até quase meia-noite, com lanterna na mão, e as janelas demoram a apagar. Cada povo tem a sua: cobre na Estepe, tocha no Nilo, papel no Japão antigo, luz do mar no Amanhã, cabaça acesa nos Kassena, ferro nos Andes, lume azul no Fiorde, concha acesa em Samoa, lanterna verde no Vietnã, lanterna de cobre azulado na Pérsia, lanterna de cobre gasto no Yucatán.

### A revoada

Doze Caipiras da mesma espécie atravessam o mundo a pé, em fila torta, do nascer ao pôr do sol. As onze espécies se revezam.

1. **Por onde passam:** a uns 50 a 120 blocos de alguém que esteja no jogo, pelo caminho com menos água entre doze. O aviso diz o rumo e a distância, e a fileira anda no mapa.
2. **Como andam:** o primeiro puxa, os outros vêm pelo rastro dele. Param para ciscar, bebem quando há água, e ao meio-dia cantam os doze, um depois do outro. **Ninguém fica para trás:** se um é preso por uma Pena, leva um susto ou entra numa Rinha, os outros esperam (na Rinha, fazem roda e assistem).
3. **Cada pessoa captura até três.** No quarto a Pena nem tenta, e o jogo diz por quê. Lutar pode à vontade; o vencido vai para o seu mato e a fila se fecha.
4. **Ninguém se assusta** com quem anda no meio deles, e um em cada 25 nasce de pena dourada.
5. **Perdeu?** Cinco dias depois passa outra, de outra espécie.

- **Passo:** de 1 a 2 blocos por segundo, conforme as pernas da espécie. Contando as paradas, a viagem anda uns 60% disso.
- **Sem ninguém por perto** os doze não têm corpo: o mundo só faz a conta de onde estariam. Quem chega encontra os mesmos doze, na mesma ordem, também depois de fechar e abrir o mundo.
- **Rio, lago ou barranco no caminho:** passam batendo asa, um atrás do outro, num voo baixo que escolhe antes por onde não há galho nem pedra. Se a água vai mais longe que uns 70 blocos, eles somem em fumaça e a viagem continua do outro lado.

### Sumiu o milho!

O celeiro da vila amanheceu vazio. Foi o Trio do Papo Furado: três trapalhões, um plano ruim e um saco com um furo no fundo.

**Quem são:** Shirin (alta, brava, de casacão verde-azulado, com um Espinhocó), Otto (o que carrega o saco, com um Libelocó) e Ndidi (a chefe, com o mapa e um Frankocó). Cada um vem de um canto do mundo.

1. **O pedido:** no dia deles, em toda vila que alguém visita, quem cuida do celeiro fica no largo chamando quem passa. "Hoje não" também é resposta, e encerra o assunto até a próxima vez.
2. **A trilha:** quem topa vê o grão que caiu do saco, da porteira da vila até o esconderijo, de 60 a 120 blocos. Não é item, não é bloco e não aparece no mapa: a graça é seguir com os olhos. O que cada vila guarda muda com o povo: batata nos Andes, lentilha no Nilo, arroz no Japão antigo, sorgo nos Kassena, cevada na Estepe, ervilha no Fiorde, taro em Samoa, semente de lótus no Vietnã, uva-passa na Pérsia, milho azul no Yucatán, grão-de-bico no Amanhã.
3. **O plano infalível:** os três contam o plano, um por vez, e a tela mostra o desenho dele e a única regra que ele muda. São oito, em rodízio, sem repetir em seguida:

| Plano | O que muda na Rinha |
|---|---|
| da Moita | o primeiro galeto deles finge que é moita e passa a primeira rodada parado |
| da Rede | os galetos deles entram com metade do Fôlego |
| do Rodízio | a cada rodada eles trocam de galeto, queiram ou não |
| do Sabão | dos dois lados, quem tem menos Agilidade age primeiro |
| da Chuva | chove do começo ao fim, e nenhum clima entra no lugar |
| da Claque | a sua Torcida já começa cheia |
| da Cantiga | de três em três rodadas o galeto deles cochila |
| da Fantasia | os três deles vêm da mesma espécie dos seus |

4. **A Rinha:** três contra três, todos no nível de quem luta, com quem a pessoa escolher do Bando ou da Caixa. Vencer varia com o plano: de 50 a 89 lutas em cada 100 com um bando comum, do nível 10 ao 80. O do Sabão é o mais difícil, porque é o que quase dá certo.
5. **Venceu:** eles juram que o próximo é infalível e fogem tropeçando. O saco volta à vila com a pessoa, e quem cuida do celeiro agradece com três pratos da terra. Na primeira vez, o troféu do saco furado. **Perdeu:** o saco furou, e eles também ficam sem nada; quem volta para contar ganha um prato.

- **Mais de uma pessoa:** quem topou e está por perto na hora da vitória vence junto. Se alguém perde e outra pessoa ainda não lutou, eles esperam por ela.
- **O que é da pessoa ninguém toca.** Eles só mexem no celeiro da vila.
- **O dia acabou?** O rastro some. Quem já tinha lutado e não voltou recebe o prato de manhã, onde estiver.

### Segura a nota!

O largo de toda vila vira palco. Não é Rinha: o galeto sobe num caixote e canta. Quanto mais ele segura a nota, mais ponto faz, e mais perto fica de desafinar.

1. **Onde se inscreve:** no Caixote do Canto, que fica num canto do largo com o pano do povo dali. No dia do concurso sobem notas dele, até o fim da tarde (17h). Uma vez por dia em cada vila.
2. **Quem canta:** três da vila, cada um com o seu galeto e o dono ao lado, e o de quem se inscreveu por último, sabendo quanto precisa fazer. São três rodadas, e o povo vem em volta ouvir.
3. **O pedido:** antes de cada rodada alguém do povo grita o que quer:

| Pedido | O que muda |
|---|---|
| Comprido | do terceiro fôlego em diante, cada um vale 20 |
| Forte | o primeiro fôlego vale 30 |
| Engraçado | desafinar vale 40 |

4. **Segurar ou parar:** cada fôlego vale 10, até cinco. A chance de desafinar é 0, 10, 20, 30 e 40%, e quem desafina zera a rodada. A tela não mostra o número: mostra uma corda, que afina e balança mais a cada fôlego. Quem responde antes de o fôlego acabar emenda um no outro.
5. **Quem ganha:** quem somar mais. No empate ganham todos os da frente. O nome do galeto fica na tábua do caixote até o próximo concurso, e a primeira vitória dá o troféu *Nota comprida*.

- **Nível não conta:** um Caipira de nível 5 pode ganhar da Lenda.
- **Quanto se ganha**, em cada 100 concursos: 29 segurando sempre três fôlegos, 45 ouvindo o que o povo pede, 57 ouvindo e olhando o placar.
- **Pressa?** Na vez dos outros há um botão que resolve de uma vez os que faltam naquela rodada, com a mesma sorte.
- **Sair pela tela gasta a vez** naquela vila; o que o mundo atrapalhou (cair do servidor, ser levado para longe) não gasta.

**Onde mora cada coisa:** o calendário em `mundo/Calendario`; a lua em `mundo/LuaCheia` e a pena dourada em `pena_dourada.json`; a revoada em `evento/Revoada` e `evento/RevoadaRegras`, com os números em `revoada.json`; o Trio em `evento/Trio`, `evento/CenaDoTrio`, `evento/Esconderijo` e `rinha/Plano`, com o que cada vila guarda em `trio.json`, os corpos e o saco em `ferramentas/gerar_trio.py` e os desenhos dos planos em `ferramentas/gerar_planos.py`; o concurso em `evento/Canto` (quando e quem) e `evento/Concurso` (o largo), com os números em `canto.json`, o caixote de cada povo em `ferramentas/gerar_palco.py`, o lugar dele em `pedidos.json` (campo `palco`), os sons em `ferramentas/sons/concurso.py` e o povo que vem ouvir em `vila/Ouvintes`; o que a vila conta em `evento/Vespera`; a lanterna de cada povo no campo `lanterna` do json dele, desenhada por `client/vila/LanternaNaMao`; as fileiras do mapa por `ferramentas/gerar_icones_mapa.py`; textos em `ferramentas/idiomas/eventos.json`.

## Coleção e curiosidade (26/12, versão 0.5.0)

### A balança do largo

"O seu Taturico pesa 9,4 quilos? Vai para o quadro!" Dois Taturicos nunca pesam igual, e no largo de toda vila há uma balança para tirar a dúvida.

1. **O peso é de cada um:** vai até 25% para mais ou para menos do peso da espécie. O Taturico (7,5 kg) vai de 5,6 a 9,4. Quase todos ficam perto do meio; os muito leves e os muito pesados são raros (uns 2 em cada 100 de cada lado).
2. **De onde ele sai:** do Sangue com que o galeto nasceu. Por isso nunca muda, treinar não engorda, e vale até para quem já estava guardado antes de existir balança.
3. **Como se pesa:** clique na balança e escolha um do Bando. Ele pula no estrado, o tampo afunda, o ponteiro gira (uma volta a cada 10 kg, com um estalo por quilo) e pára no peso dele. A régua da tela mostra onde ele ficou entre o mais leve e o mais pesado que um da espécie pode ser.
4. **O livro do mundo:** guarda o mais pesado e o mais levinho de cada espécie, com o nome de quem trouxe: 58 recordes. Ele já começa com marcas de gente das vilas, fáceis de bater (de 8 a 20 em cada 100 galetos já batem uma delas); só a Lenda começa em branco. Empate não tira o nome de ninguém. Na página dos recordes, os seus ficam em dourado, e a espécie que você ainda não viu aparece só como sombra.
5. **Conversa de largo:** bateu um recorde, toca o sino, o galeto canta, o quadrinho da balança mostra quem foi e quem está por perto comenta. Durante uma semana do jogo, quem atende nas lojas também. Não há prêmio nem aviso para quem está longe.
6. **Em casa:** bússola, lingote de cobre e placa de pressão pesada fazem uma balança igual, ligada ao mesmo livro. Ela ocupa dois blocos: o estrado e a coluna ao lado.

Peso não dá força, não muda preço e não aparece na hora da captura. A ficha do galeto mostra o peso dele; a página da espécie, o natural. Os pedidos do quadro que falam de peso olham o peso daquele galeto. O tamanho na tela não muda.

**Onde mora cada coisa:** a conta em `galo/Peso`; o livro em `balanca/Recordes` (dado do mundo `galetocraft_balanca`); o bloco e a pesagem em `balanca/`; os lugares do largo em `pedidos.json` (`balanca`); a arte em `ferramentas/gerar_balanca.py`; a tela em `TelaBalanca`. Prova no jogo: cena `Balanca` (`GALETO_BALANCA=largo,pesa,recorde,livro,troca,dois,grandes,casa,antiga`).

### A corrida da porteira

Monte no galeto e vença a própria sombra. Espalhe porteiras numeradas pelo terreno e pronto: é uma pista.

1. **Montar a pista:** gravetos e lã fazem duas porteiras (quatro gravetos e uma lã), e o armarinho vende quatro por 20 Grãos. São de 4 a 12, com até 64 blocos de uma à seguinte e pelo menos 8 entre duas quaisquer. Cada uma pega sozinha o próximo número; a 1, de faixa quadriculada, é a largada e a chegada. O aviso em cima da barra diz o que falta. Corante muda o pano. Tirou uma do meio? A próxima que você puser entra no lugar dela, ou o quadro oferece "Fechar a fila". Num barranco os mastros descem até o chão.
2. **Correr:** clique na porteira 1, escolha um dos grandes do Bando (os doze que levam gente) e a sombra que vai do seu lado. Três, dois, um, já: passe por todas na ordem, por baixo do arco. A seta aponta a próxima, que acende os lampiões e um facho de luz, e o relógio conta os centésimos.
3. **Sem sorte:** o que decide é a curva e o pulo. O tempo é contado pelos passos do galeto, e não pelo relógio da rede: conexão lenta não rouba nem dá tempo a ninguém. Uma volta de 300 blocos leva de 26 a 46 segundos em linha reta, conforme a Agilidade da espécie (de 6,5 a 11,5 blocos por segundo). Nível não conta.
4. **A sombra:** é a volta de verdade de quem a fez, azulada e transparente, com o nome por cima. Ela some quando encosta em você, para não tapar a vista. Dá para correr sem ela.
5. **As melhores:** a pista guarda a melhor volta de 5 pessoas, separadas por espécie: o Cabacocó não apanha do Cocórion. Dá para correr contra quem nem está jogando. Mudou uma porteira de lugar? As marcas são daquele desenho: voltam se ela voltar, e somem quando alguém completa a primeira volta no desenho novo.
6. **Jogando só:** se você está em primeiro na sua pista, de manhã alguém das vilas corre nela também, uns 3% mais depressa, até três pessoas por espécie. Um recado conta quem foi.
7. **Prêmio:** duas fitas para o estandarte: baixar a própria melhor volta e vencer a sombra de outra pessoa. Ninguém aposta nada.

A volta acaba no meio se você desce, se alguém mexe na pista, ou se fica longe demais (ou um minuto inteiro) sem passar por uma porteira.

**Onde mora cada coisa:** as contas em `corrida/` (`Porteira`, `Pista`, `Cronometro`, `Rastro`); o livro em `corrida/Pistas` (dado do mundo `galetocraft_pistas`); a volta em `corrida/Corrida`; a sombra e o relógio em `client/corrida/` e `PlacaDaCorrida`; o quadro em `TelaPista`; a arte em `ferramentas/gerar_porteira.py`. Prova no jogo: cena `Corrida` (`GALETO_CORRIDA=monta,corre,outra,vizinho,para,quem,torta,grandes`; com `GALETO_MUNDO=normal`, no terreno de verdade).

### O mapa rasgado

Quatro pedaços de papel e um X num lugar de verdade do seu mundo.

1. **Os pedaços:** aparecem no fundo do balaio do poleiro (um em cada quatro, no máximo um por dia), com um galista de passagem vencido (um em cada dois), no embrulho da primeira troca do dia com um mascate ou um regatão, e no bico de um galeto da Revoada, quando ela para. Usar um pedaço o põe na mesa. O primeiro escolhe o lugar: a 200 a 600 blocos dali, em chão firme, longe de vila, e sempre com água ou mudança de mata por perto, para dar para reconhecer.
2. **A mesa:** arraste cada pedaço para a moldura e clique para girar. Quando os quatro fecham o desenho, o papel vira um só.
3. **O papel no mapa:** ele vai para cima do mapa do jogo, no tamanho certo para o zoom. Arraste até o desenho bater com o chão. Dois círculos vermelhos mostram onde vale procurar. Encaixou, o X vira uma marca no mapa. Onde o mapa ainda está em branco não há com o que comparar: a tela avisa.
4. **Arriscar antes:** quem reconhece o lugar com um pedaço só pode ir. A 40 blocos do X os riscos aparecem no chão, com uma pena fincada no meio, só para quem tem o papel.
5. **Cavar:** com a pá, com a mão ou com a tecla Z (um galeto que minera cava). Embaixo está o baú que um galeto enterrou, só da pessoa que tem o papel.
6. **O que vem:** um enfeite que não tem receita, um bilhete de quem o enterrou e, na primeira vez, um desenho de estandarte. São oito, e primeiro saem os que faltam. O enfeite vem sempre de longe: no deserto não sai o do Egito.

Sem seta e sem prazo. Dá para jogar o mapa fora na mesa e começar outro. Num lugar em que nada se reconhece (um mundo plano, por exemplo), fechar os quatro já põe o X no mapa.

| Enfeite | De onde | O que faz | Quem enterrou |
|---|---|---|---|
| Cata-vento de papel | Japão | Gira com o vento, mais depressa na chuva; um clique sopra | Cocórion |
| Matriosca de galetos | Rússia | Cada clique tira mais um de dentro, até quatro | Esporocó |
| Barquinho de papiro | Egito antigo | Fica na mesa ou boia na água | Axococó |
| Marionete do Rajastão | Índia | Dança quando se clica | Mariposocó |
| Vaso dos dois galos | Grécia antiga | Guarda um ramo de trigo | Quartzaló |
| Flauta dos Andes | Andes | Toca uma de três frases | Libelocó |
| Canoa dupla de Samoa | Samoa | Fica na mesa ou boia na água | Carangocó |
| Jardim no vidro | Vila do Amanhã | Acende sozinho de noite | Vagaló |

**Onde mora cada coisa:** os números em `galetocraft_dados/rasgado.json`; a escolha do lugar em `rasgado/Procura` e `rasgado/Sondagem` (o próprio gerador do mundo, fora da linha do jogo e sem criar terreno: menos de um segundo); a mesa em `rasgado/Mesa`; o resto em `rasgado/Rasgado` e `rasgado/BauBlock`; o desenho do papel em `client/rasgado/Cartografo` e `Papel`; as telas em `TelaMesa`, `PapelNoMapa` e `TelaAchado`; os enfeites em `registro/EnfeitesDoMapa`; a arte em `ferramentas/gerar_mapa_rasgado.py`, `gerar_enfeites_do_mapa.py` e `estandartes/mapa.py`. Prova no jogo: cena `MapaRasgado` (`GALETO_RASGADO=usa,mesa,teclado,mapa,cova,alheio,galeto,fontes,enfeites`, e num terreno de verdade com `GALETO_MUNDO=normal`).

### E agora, compadre?

Aprovada pelo dono em 25/12. Na primeira página do Galetário, o primeiro galeto do Bando aponta com o bico **uma** coisa para fazer: um quadrinho com ele, a coisa e uma frase num balão.

- **Uma coisa por vez, na ordem do jogo:** a estreia, a primeira ajuda (tecla Z), encher o Bando, o poleiro, a primeira vila, as nove plumas, a Noite dos nove, os Donos do Pedaço, o Galetário, a escada e a Lenda.
- **Três carimbos trocam a ideia:** uma para lutar, uma para passear, uma para cuidar. Tocar de novo no carimbo aceso dá outra do mesmo tipo.
- **"Ver o caminho":** penas douradas voam para lá por alguns segundos, o mapa marca o lugar com uma pena e o livro se fecha. Quando a coisa se faz numa tela, o botão a abre. Tocar no quadrinho faz o mesmo que o botão.
- **O segredo continua:** espécie que a pessoa nunca encontrou aparece só como vulto, com um "?". Da que ela só encontrou, ele mostra o caminho, sem dizer a lista de lugares.
- **Não cobra nada:** não apita, não abre sozinho, não conta ponto e não dá prêmio. O "×" esconde a página, e uma linha no mesmo lugar a traz de volta.
- **Onde fica cada coisa:** o servidor procura a terra do Mestre, a da espécie, o Dono, a vila e o povo que falta, um pouco por tick e sem criar terreno (`meta/Caminhos`; até 6.400 blocos, ou uns 1.500 para as vilas). A resposta serve por dois minutos, ou até a pessoa andar 200 blocos; depois disso o livro aberto pergunta de novo.

Código: `meta/Proximo` (a ordem e as três vontades), `meta/Caminhos` (a procura), `client/tela/Compadre` (a página), `client/tela/Ideia` (o que cada passo mostra), `client/tela/Achados` (as respostas). Arte: `ferramentas/gerar_compadre.py`. Textos: `ferramentas/idiomas/agora.json`. Provas: `ProximoTest`, `CaminhosTest` e a cena `Compadre`.

### O fotógrafo da praça

Olha o passarinho! Em toda vila e cidade há um estúdio no largo: um pano pintado com a terra do povo dali, uma máquina de tripé e uma pessoa daquele povo que fotografa. (No sítio não há espaço.)

1. **No estúdio:** clique no pano, na máquina ou em quem fotografa. Chame um do Bando para o tapete e escolha uma de dez poses: olhando em volta, cantando, se exibindo, dançando, pronto para a Rinha, voando, ciscando, bocejando, deitado ou dormindo. É de graça, quantas vezes quiser. Quem fotografa trabalha de manhã até as seis da tarde, e espera quem ainda estiver posando.
2. **A máquina emprestada:** um botão do estúdio dá uma máquina para levar. Clique para olhar pela janelinha, aproxime com a roda do mouse (até 4 vezes) e bata. Ela enxerga até 40 blocos e não assusta: dá para fotografar um indomado sem lutar. Perdeu a máquina? É só pedir outra.
3. **O álbum:** a orelha da câmera, na beira esquerda do Galetário, abre o álbum: 40 retratos, um por espécie, e 12 cenas para descobrir. A primeira foto de cada lugar se cola sozinha. As 8 últimas ficam no rolo, e qualquer uma delas pode tomar o lugar da que está colada.
4. **As cenas:** um galeto dormindo no poleiro, dois dançando, o Vagaló aceso no escuro, um trabalhando, o primeiro canto do dia, a fila da Revoada, um galeto ao lado de gente da vila, um banho, um voo, um chefe de perto, um canto na lua cheia e penas na neve. Quando o momento está na janelinha, ela diz o nome da cena.
5. **As molduras:** cada página cheia dá uma: palha, barro pintado, mosaico, latão, laca e ouro (a dos galetos do nº 25 ao 36) e casca de ovo (a do nº 37 em diante). A escolhida vale para o álbum inteiro.

Não há nota, nem estrela, nem prêmio. A espécie que você ainda não encontrou sai na foto como "???": fotografar não conta como encontro.

A foto não é uma cópia da tela. O jogo guarda a espécie, a pose, o lugar, a hora e o tempo que fazia, e desenha de novo com o modelo aprovado, sobre um fundo pintado: a terra de cada povo dentro das vilas e 14 paisagens fora delas. Por isso um álbum cheio ocupa menos de 16 KB.

**Onde mora cada coisa:** o que vale para cada cena em `foto/Olhar`; o álbum em `foto/Album` (dado do jogador `album`); o estúdio em `foto/Estudio` e `foto/Sessao`; quem fotografa em `vila/Fotografo`; os lugares do largo em `pedidos.json` (`estudio`); os biomas de cada fundo e o alcance da máquina em `galetocraft_dados/foto.json`. A revelação está em `client/foto/Revelar`, e a câmera do estúdio em `client/foto/Enquadramento`. Telas: `TelaRetratista`, `TelaAlbum` e o visor em `client/foto/Visor`. Arte: `ferramentas/gerar_fotografo.py`, `gerar_fundos.py` e `gerar_fotos.py`. Prova no jogo: cena `Fotografo` (`GALETO_FOTO=largo,estudio,grandes,dois,antiga,mato,cenas,album`).

## A história (aprovada em 27/12, versão 0.5.0)

**A manhã em que o galo não cantou** é uma história em oito folhas, nas duas línguas.

1. **Cada Mestre sabe um pedaço.** Quem o vence ouve a folha dele ali mesmo, uma vez só. Dá para pular, e ela espera se você estiver escolhendo um nome de guerra.
2. **O fim se ouve na Noite dos nove.** O primeiro galeto do seu Bando canta, a roda se cala, e lá do alto alguém responde.
3. **As folhas ficam no Galetário**, na página da pluma de cada Mestre, para reler quando quiser. Quem já tinha vencido um Mestre antes da 0.5.0 encontra a folha dele lá.

Nada no jogo depende dela, e ela não dá prêmio. **Onde mora:** `mestre/Historia`, `mestre/Resposta` e `client/tela/TelaFolha`; os versos em `ferramentas/idiomas/historia.json`; as gravuras saem de `ferramentas/gerar_historia.py`; a chave que liga e desliga tudo é `galetocraft_dados/historia.json`. Prova no jogo: módulo `Historia`.

## Sobrevivência (28/12, versão 0.7.0)

Pedido do dono: "Faça modificações que facilitem e atraiam jogadores do modo survival […] coisas no geral que deem vontade ao jogador de explorar o mundo e ser recompensado por isso". A ideia que amarra tudo: **cada galeto e cada lugar do mundo têm uma coisa que os outros não têm**, e o jogo diz onde ela está.

### Os despojos: o que um galeto do mato deixa

| Como | O que vem |
|---|---|
| Vencer na Rinha | carne, 1 a 3 penas, o material dele, talvez o raro, e XP de gente (a do encantamento) |
| Espantar um bravo na espada ou na flecha | só carne, penas e 5 de XP: ele foge vivo |
| Bater num que está calmo | nada além de uma pena por dia: ele leva um susto e foge, sem se machucar (decisão do dono em "Bater no galeto do mato": "ele só foge") |
| Capturar no meio da Rinha | só a XP: ele veio com você |

- **Carne:** 1 até 6 kg, 2 até 14 kg, 3 para os maiores. Quem é de Fogo já deixa a carne assada.
- **Material:** ganha mais um a cada 25 níveis.
- **Onde cai:** a dois passos de quem venceu, para o lado do vencido (nunca dentro da lava, da água ou da parede: aí cai aos pés). O de um bravo espantado na mão cai de onde ele estava.
- **Raro:** Caipira 10 em 100, Raçudo 25, Campeão e Encantado 50, Lenda sempre. De um bravo, a chance dobra.
- **XP de gente:** 5, e mais um a cada 5 níveis do vencido.
- **Outros mundos:** quem é vencido no Nether ou no Fim deixa também uma coisa de lá.
- A página da espécie no Galetário mostra os dois ícones, o de sempre e o raro (com moldura dourada), de quem a pessoa já conhece.

| Galeto | Sempre | Raro |
|---|---|---|
| Pirococó | 1-2 Pó de Blaze | 1 Totem da Imortalidade |
| Cocórrego | 1-2 Concha de Náutilo | 1 Coração do Mar |
| Esporocó | 2-3 Bola de Slime | 1 Maçã Dourada |
| Cocórak | 2-3 Ouro Bruto | 1 molde de armadura Enfeite de Dunas |
| Cocórion | 2-3 Projétil de Vento | 1 molde de armadura Enfeite de Fluxo |
| Cocórvolt | 3-5 Pó de Redstone | 1 molde de armadura Enfeite de Parafuso |
| Taturico | 1-2 Ferro Bruto | 1 Esmeralda |
| Axococó | 1-2 Bola de Slime | 1 Esponja |
| Vagaló | 1-2 Pó de Pedra-Luminosa | 1 Pérola de Ender |
| Morcegalo | 1-2 Linha | 1 Membrana de Espectro |
| Espinhocó | 2-3 Farinha de Osso | 1 Cenoura Dourada |
| Salambrasa | 1-3 Carvão | 1 Vara de Blaze |
| Quartzaló | 2-3 Quartzo do Nether | 4 Fragmento de Ametista |
| Carangocó | 1-2 Fragmento de Prismarinho | 1 Escama de Tartaruga |
| Faíscocó | 1-2 Pólvora | 1 Vara de Blaze |
| Libelocó | 1-2 Bolsa de Tinta | 1 Membrana de Espectro |
| Castorocó | 1-2 Couro | 1 Sela |
| Mariposocó | 1-2 Lã Branca | 3 Frasco d'Encantamento |
| Renacocó | 1-2 Lágrima de Ghast | 1 Estrela do Nether |
| Frankocó | 2-4 Lingote de Cobre | 1 Cabeça de Creeper |
| Cabacocó | 1-2 Osso | 1 Crânio de Esqueleto |
| Sirenocó | 1-2 Cristais de Prismarinho | 1 Tridente |
| Quetzalcocó | 3-5 Esmeralda | 1 Élitros |
| Wukocó | 3-5 Lingote de Ouro | 1 Maçã Dourada Encantada |
| Garnaparte | 2-3 Pepita de Ouro | 1 Luneta |
| Karakanto | 1-2 Favo de Mel | 1 Etiqueta |
| Alvorante | 1-2 Pérola de Ender | 2 Fragmento de Eco |
| Esporacus | 1-2 Pólvora | 1 Figura para Estandarte |
| Kintsugema | 2-4 Lápis-Lazúli | 3 Lingote de Ouro |
| Cisnevão | 1-2 Gelo Azul | 1 molde de armadura Enfeite de Maré |
| Corvéu | 1-2 Pérola de Ender | 2 Fragmento de Eco |
| Alectarion | 1-2 Esmeralda | 1 molde de armadura Enfeite da Sentinela |
| Cinerim | 1 Pó de Blaze | 1 Totem da Imortalidade |
| Marulino | 1 Concha de Náutilo | 1 Coração do Mar |
| Oleana | 1-2 Bola de Slime | 1 Maçã Dourada |
| Dunico | 1-2 Ouro Bruto | 1 molde de armadura Enfeite de Dunas |
| Ventisco | 1-2 Projétil de Vento | 1 molde de armadura Enfeite de Fluxo |
| Trovim | 2-3 Pó de Redstone | 1 molde de armadura Enfeite de Parafuso |
| Cisneve | 1 Gelo Azul | 1 molde de armadura Enfeite de Maré |
| Corvino | 1 Pérola de Ender | 1 Fragmento de Eco |

### Galetos bravos

Chegam no escuro, querendo briga com quem joga. Só Caipira e Raçudo.

- **Quantos:** de noite ao ar livre, 50 em 100 dos que chegam; no fundo da caverna, 50; no Nether e no Fim, todos. **Tocha protege:** com luz acima de 7 (11 no Nether), ninguém chega bravo.
- **O que fazem:** correm um pouco menos que uma pessoa correndo, armam a bicada (meio segundo para erguer o escudo ou sair da frente) e tiram 1 coração, mais meio a cada 10 níveis. No máximo dois avançam ao mesmo tempo.
- **Como resolver:** a Rinha (que dá tudo), a espada (ele cansa e foge vivo) ou a luz do dia. Quem ainda não tem galeto não leva bicada.
- **Sossego:** 6 segundos depois de cada Rinha ou de cada fuga.
- **Como saber:** o corpo pulsa em vermelho, e a mira escreve "bravo".
- **Para desligar:** `/gamerule galetocraft:bravos false`, ou a dificuldade Pacífico.

### Ninhos do mato

Nascem no chão do mundo, em **terreno novo**: na superfície, nas cavernas, no Nether e no Fim. Cada um dá duas coisas comuns do lugar; 25 em 100 têm uma boa, 5 em 100 uma ótima (cada lugar guarda um disco de música só dele), e 25 em 100 têm um dono que volta bravo. O galeto que anda ao lado avisa quando há um ninho cheio a até 32 blocos.

| Lugar | Duas destas | 25 em 100 | 5 em 100 |
|---|---|---|---|
| Fim | 1-2 Pérola de Ender, 2-4 Fruta-do-Coro, 2-4 Pena, 1-2 Membrana de Espectro | 1 Casco de Shulker, 1-2 Bafo do Dragão, 1-2 Espiga Média, 1 Sais de Cheiro | 1 Pena de Cafuné, 1 Espiga Grande, 1 disco C418 – 11 |
| Nether | 2-4 Quartzo do Nether, 3-6 Pepita de Ouro, 1-2 Fungo do Nether, 1-2 Creme de Magma, 1-3 Pó de Pedra-Luminosa, 1-2 Bola de Fogo | 1 Vara de Blaze, 1 Espiga Média, 1 Lágrima de Ghast, 1 Pimenta-Malagueta | 1 Detritos Ancestrais, 1 Crânio de Esqueleto-Wither, 1 disco C418 – mall |
| Fundo da terra (abaixo de 0) | 1-3 Ferro Bruto, 2-4 Pó de Redstone, 2-4 Lápis-Lazúli, 1-2 Ouro Bruto, 3-5 Tocha | 1 Espiga Média, 1 Pena de Toca, 2-4 Fragmento de Ametista, 1 Disco Riscado | 1 Espiga Grande, 1-2 Fragmento de Eco, 1 disco C418 – 13 |
| Caverna | 1-3 Carvão, 1-2 Ferro Bruto, 1-3 Cobre Bruto, 1-2 Linha, 2-4 Tocha | 1 Pena de Toca, 2-4 Pó de Redstone, 1-2 Espiga Pequena, 1 Sopa de Pedra | 1 Espiga Grande, 1 Etiqueta, 1 disco C418 – cat |
| Neve e gelo | 1-2 Pele de Coelho, 1-2 Couro, 1-3 Bagas Doces, 1-3 Pena, 1-2 Ovo | 1 Pena de Chumbo, 1-2 Espiga Pequena, 2-4 Gelo Compactado, 1 Chá de Boldo | 1 Espiga Grande, 1 Pena Pintada, 1 disco C418 – wait |
| Montanha | 1-3 Carvão, 1-3 Sílex, 1-2 Ferro Bruto, 1-3 Pena, 1-2 Ovo | 1 Pena de Chumbo, 1-2 Espiga Pequena, 1-2 Ouro Bruto, 1 Angu Reforçado | 1 Espiga Grande, 3 Esmeralda, 1 disco C418 – stal |
| Deserto e savana | 1-3 Cobre Bruto, 2-4 Pepita de Ouro, 1-2 Osso, 1-2 Pele de Coelho, 1-3 Pena | 1 Pena Pé de Vento, 1-2 Espiga Pequena, 1 Escama de Tatu, 1 Limão em Conserva | 1 Pé de Coelho, 1 Espiga Grande, 1 disco C418 – strad |
| Praia, rio e mangue | 1-3 Bola de Argila, 1-2 Bacalhau Cru, 1-2 Bola de Slime, 1-2 Bolsa de Tinta, 1-2 Fragmento de Prismarinho, 1-3 Pena | 1 Pena Molhada, 1 Escama de Tartaruga, 1 Concha de Náutilo, 1 Tinta de Lula | 1 Espiga Grande, 1 Coração do Mar, 1 disco C418 – mellohi |
| Floresta, taiga e selva | 1-2 Maçã, 1-3 Bagas Doces, 1-3 Pena, 1-2 Ovo, 1-2 Favo de Mel, 2-4 Graveto | 1 Pena do Sereno, 1 Quirera, 1-2 Espiga Pequena, 1 Gengibre Cristalizado | 1 Espiga Grande, 1 Sela, 1 disco C418 – chirp |
| Campo e o resto | 1-3 Milho, 1-3 Sementes de Trigo, 1-3 Pena, 1-2 Ovo, 1-2 Cenoura, 1-2 Batata | 1 Quirera, 1 Pena Pintada, 1-2 Espiga Pequena, 1 Rapadura | 1 Espiga Grande, 1 Etiqueta, 1 disco C418 – far |


### Minerar

- **Quem mora embaixo da terra** deixa minério: Taturico (ferro), Cocórak (ouro), Quartzaló (quartzo e ametista), Frankocó (cobre), Cocórvolt (redstone), Kintsugema (lápis-lazúli).
- **Andarilhos:** o fundo da terra, o Nether e o Fim, onde quase ninguém morava, agora recebem visita. Ninguém mudou de casa: é outro lugar para encontrar, com despojos próprios.
- **Penas de oficina:** as penas especiais continuam feitas com pena de galeto e minério, e a **Ração de Treino** pede quirera, ferro, cobre, redstone e lápis-lazúli.
- **Baús do Minecraft:** 19 construções ganharam coisas do mod, cada uma a sua pena (mina: Toca; masmorra: Sereno; pirâmide: Pé de Vento; naufrágio: Molhada…). A Pena Mestra aparece em 5 a 10 de cada 100 baús dos lugares mais difíceis.

### A roça

- **Milho:** a primeira espiga sai do capim (5 em 100), de um ninho do campo ou da Casa de Ração. Planta-se em terra arada, cresce em oito tamanhos e aceita farinha de osso. Come-se assado, vira quirera (2 espigas = 4) e serve no lugar do trigo na broa de fubá e no angu reforçado.
- **Os galetos** plantam, regam e colhem o milho como as outras plantas.
- **Ovo:** cada fêmea que mora no poleiro deixa um por dia, junto com o presente.

### A trilha do mato

Catorze metas novas na tela de Progressos do Minecraft (tecla L), da primeira carne à visita ao Fim. Vencer todas as espécies ou achar ninho nos dez tipos de lugar dá uma Pena Mestra. O compadre do Galetário também sugere procurar ninhos.

### A aba do criativo

Tudo o que é do mod está numa aba só, **Galetocraft**, em ordem: penas e exploração, milho e treino, itens da Rinha, comida, base e postos de trabalho, desafios, os outros blocos, os quadros das alas e os ovos. Um **botão com a Pena**, à esquerda da tela do criativo, abre a aba direto. As penas aparecem também em Ferramentas, as comidas em Comida e os ovos em Ovos. Item novo entra sozinho: uma prova confere que nenhum ficou de fora e que nenhum está sem desenho.

**Onde mora cada coisa:** `mato/Despojos` + `despojos.json`; `mato/Bravos` e `mato/BravoGoal` + `bravos.json`; `mato/Achados` e `mato/NinhoDoMatoBlock` + `achados.json`; `mato/Milho`; `mato/Trilha`; os andarilhos em `habitats.json`; a aba em `registro/AbaDoMod` (a ordem está no alto do arquivo); os ninhos do mundo em `worldgen/placed_feature/ninho_*.json`. Cenas: Sobrevivencia e SobrevivenciaMundo (`GALETO_MUNDO=normal`).

## Reprodução: o ninho de choco (28/12, versões 0.8.0 e 0.9.0)

Pedido do dono: "Pode começar a reprodução dos galetos". No meio do caminho ele mudou o rumo: "esqueça sobre os pintinhos, mais para frente farei as primeiras formas de diversos galetos que temos no jogo. O jogo terá evoluções !!". Por isso **não há pintinho**: do ovo sai o galeto na forma que já existe, no nível 1.

### Como se joga

1. **Ninho de choco:** 3 trigos, 2 penas e 4 gravetos. Um toque nele abre a tela.
2. **O casal:** uma fêmea e um macho seus, do Bando ou da Caixa, que tenham uma **ala em comum** (a do Galetário). A tela apaga quem não combina e diz por quê. Lenda não faz ninho.
3. **O ovo** custa 5 espigas de milho. Os dois continuam com você, livres para lutar.
4. **O choco:** 10 minutos para Comum, 15 para Raro, 20 para Épico e 30 para Mítico. Com calor, metade: fogueira, fogo, lava, magma, fornalha acesa e parecidos encostados no ninho; um galeto de Fogo por perto; ou a mãe ser de Fogo. No criativo são 10 segundos.
5. **Enquanto ele choca**, a mãe deita ao lado do ninho (de noite, dorme), se não estiver com você, na Rinha nem no poleiro. E você escolhe duas coisas, que pode mudar até abrir:
   - **Puxou a quem?** Um atributo que o filhote herda da mãe ou do pai, com certeza. É obrigatório.
   - **Primeiro golpe.** A mãe, o pai ou outro galeto do Bando ensina um golpe a ele. Se for outro galeto, vira **padrinho** e canta ao lado do ninho no dia. É opcional.
6. **O nascimento:** o jogo avisa quando o ovo está pronto. Você toca em "Abrir o ovo", a casca racha, e o filhote canta. Tocar nele abre a ficha.

### As regras

- **Espécie:** a da mãe. Se a espécie do pai só tem machos no jogo (Ventisco, Trovim), a dele, senão ela nunca nasceria.
- **Sangue:** o atributo escolhido é garantido. Cada um dos outros cinco tem 50 em 100 de sair igual ao da mãe ou ao do pai; se não sair, é sorteado, mas **nunca abaixo do mais fraco dos dois** (0.9.0). Antes de gastar o milho, a tela mostra o que pode sair em cada atributo ("24+").
- **Pena dourada:** se a mãe ou o pai tem, 10 em 100.
- **O golpe ensinado** ocupa a vaga de compadre. O filhote pode trocá-lo depois, dividindo espiga, como qualquer galeto.
- **Limites:** até 3 ovos por pessoa, um por ninho, e cada mãe choca um por vez. Só quem pôs o ninho mexe nele.
- **O ovo não se perde.** Se quebram o ninho, se ele explode ou some, o ovo fica guardado com você, com o tempo parado, e volta a chocar no próximo ninho que você puser.
- **XP em dobro:** o filhote ganha o dobro de XP até a metade do nível do mais fraco dos pais (no máximo até o 30). A ficha mostra até onde: "×2 até 12".
- **O tempo passa com você longe**, mas só com o mundo aberto (num servidor, só com ele ligado).

### Linhagem

Quem nasceu no ninho tem a fita azul **Linhagem** na ficha: a árvore com mãe, pai e os quatro avós, a quem puxou e quem ensinou o primeiro golpe. Quem veio do mato não tem família conhecida. A linhagem acompanha o galeto na troca.

Duas metas novas na Trilha: o primeiro filhote e o primeiro com avós conhecidos. O ninho com ovo aparece no mapa, e a tela Agora lembra do ninho quando você tem um casal ou um ovo pronto.

### O que entrou na 0.9.0

O dono aprovou 14 das 16 ideias do estudo ([`estudos/reproducao/ESTUDO.md`](estudos/reproducao/ESTUDO.md)). Treze estão no jogo:

- **Filhote com piso** e **o que pode sair:** ver as regras, acima.
- **Quem combina com quem:** na página da espécie no Galetário, a fita **Ninho** mostra com quem ela faz par. Quem você ainda não conhece aparece só como sombra, e quem só tem macho ou só fêmea traz o aviso.
- **Anilha:** um anel de cobre, ferro ou ouro (quatro lingotes; muda só a cor). Ponha na mãe ou no pai antes do ovo e escolha **mais um atributo** daquele lado. É uma por ovo, e depois ela fica no pé do filhote. O Libelocó não tem perna, então nele ela só aparece na ficha.
- **Ovo contra a luz:** da metade do choco em diante, de noite, clique no ninho com um lampião na mão. A sombra mostra se é macho ou fêmea e se tem pena dourada. Espiar não muda nada.
- **O ovo responde:** no último minuto do choco o ovo pia, cada vez mais depressa, e a mãe ao lado canta de volta. Pronto, ele se cala. O som é o "de dentro da casca", escolhido pelo dono entre três (`ferramentas/sons/pio.py`); `"pio": false` em `ninho.json` o desliga.
- **Duas gemas:** 5 em 100 ovos trazem dois filhotes. Só se descobre ao abrir. O que você escolheu vale para os dois, e quem não couber no Bando vai para a Caixa.
- **Nome de família:** quando nasce o primeiro neto, você escolhe nome e cor da família. Aparece na ficha, na Linhagem e na entrada da Rinha. Se o pai e a mãe são de famílias diferentes, você escolhe qual fica ao abrir o ovo.
- **Filhote aprende depressa:** o XP em dobro das regras, acima.
- **Ovo de presente:** "Levar o ovo" o põe na mochila, com o tempo parado. Quem o receber põe num ninho dele e escolhe a quem puxou. A ficha conta de quem veio, e o ovo dado abre a sua vaga.
- **Ovo perdido:** 5 em 100 ninhos do mato guardam um ovo de galeto dali, de uma espécie que você já pegou. Ninguém sabe quem são os pais, e um dos seis atributos vem com 30 de Sangue ou mais.
- **Ovo do Mestre:** vença a revanche da cadeira **com um mote**, com todos os seus de pé, e ele deixa um ovo do Bando dele. É um por Mestre, sete no jogo. Os pais têm 20 de Sangue ou mais em tudo.
- **Encomenda de filhote:** de três em três dias, o quadro da vila pede um filhote de ninho, às vezes com um atributo de 25 ou mais. Paga 60 Grãos, mais 20 se ele tem avós de ninho e mais 20 pelo atributo pedido. Ele passa a morar no poleiro da vila, com o nome que você deu. A tela pede para **segurar** o botão, porque ele não volta.

- **Filhote atrás da mãe** (0.16.0): quem nasce anda atrás da mãe no terreiro do poleiro até o fim do dia seguinte, se ela mora ali. Com irmãos, vira fila. No mato, a primeira forma que nasceu com a adulta por perto também vai atrás dela. Ela anda, ele anda; ela para, ele cisca (`mato/vida/AtrasDaMaeGoal`, `atras_da_mae` em `ninho.json`).

**Não entram:** *um ninho de cada povo* e *álbum da família*, que o dono recusou.

### Para as evoluções

O dono já decidiu quatro pontos (28/12):

- **O que faz evoluir:** nível e façanha, **os dois juntos**, com a ficha sempre mostrando o que falta. (Para os oito iniciais o dono simplificou em 29/12: só o nível 20.)
- **Onde aparece a primeira forma:** no ninho **e** no mato, mais rara no mato.
- **Segurar a evolução:** desde a 0.21.0 nada acontece sozinho: ele fica pronto e espera o quanto a pessoa quiser.
- **O tempo do ovo** fica como está.

As dos oito iniciais já chegaram (ver "As primeiras formas"). Desde a 0.13.0 elas evoluem, e o ovo dá a primeira forma da família. **Um lugar só decide quem nasce:** `NinhoRegras.nasce(mae, pai)`. Tudo o mais (tela, cor do ovo, tempo, ficha) já lê a resposta dele.

**Onde mora cada coisa:** `ninho/NinhoRegras` + `ninho.json` (todos os números), `ninho/Ninhada` (os ovos da pessoa e os pedidos da tela), `ninho/Ovo`, `ninho/NinhoDeChocoBlock` e `NinhoMemoria` (o bloco), `ninho/Choca` (a mãe e o nascimento), `captura/Linhagem` e `Assinatura`, `client/tela/TelaNinho` e `TelaLinhagem`, `client/ninho/NinhoRenderer` (o ovo no mundo). Da 0.9.0: `ninho/Anilha`, `ninho/Segredo` (o que já está decidido dentro do ovo), `ninho/OvoItem`, `ninho/Surpresas` (ovo perdido e do Mestre), `ninho/Familias` e `captura/Familia`, `ninho/Pio`, `vila/PedeFilhote`, `client/tela/TelaFamilia` e `TelaFilhote`, `client/ninho/AnilhaNoPe`. O caixote e os ovos saem de `ferramentas/gerar_ninho.py`; o que esquenta está na etiqueta `esquenta_ninho`. Provas: `NinhoTest`, `SurpresasTest`, `PedeFilhoteTest` e as cenas `Ninho`, `Quadro` (parte `filhote`) e `Cadeira`.

## O que falta

- **Rinha:** todo golpe das 32 espécies funciona por inteiro. Faltam a Rinha entre jogadores e o peso na Rinha (nenhum golpe do jogo depende mais dele).
- **Evoluções:** os oito iniciais evoluem no nível 20. Faltam as primeiras formas dos outros 24, que são do dono.
- **Vozes:** faltam a do Cisnevão, a do Corvéu, a do Alectarion e as das oito primeiras formas. As receitas estão prontas em `ferramentas/sons/receitas.py`; só entram no jogo depois de o dono ouvir e aprovar.
- **Servidores:** os ajustes do mundo já se mudam pela engrenagem do livro (0.15.0), e cada um é também uma regra do jogo (`/gamerule`).
- **Mestres:** os dois novos (Granizo e Penumbra), as nove casas e o que se ganha nelas são propostas e esperam a opinião do dono. A frequência dos acampamentos se muda em `acampamento.json`.
- **Fase 6:** Rinha entre jogadores.
- **Espécies:** as 32 e as oito primeiras formas estão no jogo; ver acima o que ainda é provisório nas #019 a #024, nas cinco de 27/12 e nos dois iniciais novos (#030 e #031).

## Escolhas provisórias da Fase 1 (o banco não fecha estes pontos)

- **Arredondamento dos atributos:** piso, com mínimo 1. A regra "progressao" ainda diz "PENDENTE_DE_HOMOLOGACAO".
- **Sangue — SG** (genética; nome nosso para o que o Pokémon chama de IV): o que o galeto herda da linhagem, "galo de sangue bom". Sorteado de 1 a 40 por atributo (regra `galeria_ivs` do banco), passado aos filhotes na reprodução. Soma 0,5 por ponto ao valor da ficha.
- **Têmpera — TP** (treino; nome nosso para o EV): o que o galeto ganha treinando e lutando; como o aço, ganha têmpera na lida e na Rinha. Soma 0,5 × √Têmpera. Desde 22/12, cada galeto derrotado dá +10 no atributo mais alto dele a quem lutou (máximo 100).
- **Vigor:** substituído pelo equilíbrio de 21/11 (ver abaixo).
- **Nível dos indomados:** sorteado, com um teto por raridade (ver "Indomados", abaixo).
- **Vida no mundo** (corações do Minecraft): continua com os valores provisórios de antes. O Vigor da ficha é o da Rinha.
- **Aprendizado por nível:** todas as espécies já têm. De #001 a #012 vem do banco; de #013 a #018 e #023, da proposta aprovada; de #019 a #022 e #024 ainda é proposta provisória (ver "As 24 espécies no jogo"), assim como a de #025 a #029 (ver "Os cinco galetos de 27/12"); a de #042 a #051 é de 01/01/2027, e a dos três últimos é provisória.

## Escolhas provisórias das Fases 2 e 3

- **Habitats:** o banco não define onde cada espécie vive, então os habitats são proposta minha.
  - Fora os encontros raros, cada galeto mora em 1 a 3 biomas (o dono pediu 1 ou 2 em 21/11; seis Caipiras moram em 3). Nos outros lugares, os Caipiras só passam de visita.
  - Pirococó: savana e badlands, só de dia e com céu aberto.
  - Cocórrego: praia e costa de pedra, com água a até 6 blocos.
  - Esporocó: floresta escura e pântano.
  - Cocórion (23/11): colinas varridas pelo vento e picos de pedra, a céu aberto.
  - Cocórak (29/11): deserto, a céu aberto ("o Colosso das Dunas" da ficha). Ficou sem habitat de 22/11 a 29/11 e por isso não surgia sozinho.
  - Todos são Encantados: desde a 0.21.0 não entram no sorteio das visitas. O habitat diz que evento combina com o lugar.
- **Como o jogador ganha a Pena:** o banco não diz. Ela é entregue na primeira entrada no mundo e, se for perdida, o primeiro galeto do Bando deixa outra no chão quando o jogador acorda (23/12). Também está na aba de ferramentas do criativo.
- **Avisos na tela:** cada tentativa diz o resultado, quantas ainda restam e, quando a Pena não pode ser usada, o motivo.
- **Sem espera após falha:** o dono retirou a espera da v1259 em 21/11, e ela não voltou. O que há desde 24/12 é o próprio suspense de 1,5 segundo e um segundo de fôlego depois dele.
- **Galeto capturado:** ele sai do mundo e fica guardado no jogador. O que aparece no braço, na montaria, no poleiro e na Rinha é uma cópia: nada do que acontece com ela muda o galeto de verdade. Soltar de vez é só no lugar onde a espécie vive (23/12).

## Fase 5: interface da Rinha (referência do dono, 21/11)

A imagem oficial está em `modelos/referencias_jogo/interface_rinha_dono.png`. O dono descreveu assim: *"ao entrar em combate é só jogar o seu galeto em outro, e aí abrirá essa interface interativa. O player ficará completamente parado até o fim do combate"*.

**Como começa:** o jogador arremessa o seu galeto do bando num galeto indomado. A partir daí:
- a Rinha começa ali mesmo, no mundo, sem arena separada;
- o jogador fica totalmente parado (sem andar, girar, atacar ou usar itens) até o combate acabar;
- a interface abre por cima da visão normal do jogo.

**Painel do canto superior esquerdo ("SEU GALETO"):**
- retrato hexagonal do galeto;
- nome, Nv. e ícone com o nome do elemento;
- linha da passiva (ex.: "Sonar Predatório") e do efeito ativo com a duração (ex.: "Presa Localizada · 3 ações");
- barras de Vigor (%), EN (100/100) e EXP;
- 3 ícones dos galetos do bando da Rinha (3v3).

**Painel do canto superior direito ("ADVERSÁRIO"):** igual ao do jogador, espelhado, mas só com a barra de Vigor (%) e os 3 ícones do bando dele.

**Painel de baixo**, com moldura azul neon:
- **4 botões:**
  - RINHA, com as garras vermelhas: os golpes;
  - GALETOS, com o galo amarelo: trocar de galeto;
  - ITENS, com a bolsa roxa: inclui a Pena de Captura, que gasta a ação do turno;
  - FUGIR, com o galo verde.
- **Caixa "Mira anatômica"**, com a Guarda (ex.: "Guarda neutra") e a "Pena de Ritmo 0/1" (Concentração V2.3).
- **Caixa de mensagens** à direita, com o turno ("Turno 1") e o narrador ("Vai, Morcegalo!").

**Regras:** já estão no banco (`combat_rules`, `team_formats`, `concentracao`, `golpe_duplo`, `mira` e as regras de captura na Rinha). Fôlego começa em 100 e ganha +20 por rodada. São 5 golpes equipados, com Concentração fixa. Dano = max(1, ceil(1,2·poder·atk/(atk+1,5·def))) × elemento. Há esquiva e Golpe Duplo por agilidade. A XP vem de Rinha vencida (v1260) e, desde 23/12, também da captura.

### Estado da Rinha (21/11)

**Pronto e testado no jogo:**
- **Início:** a tecla **R** arremessa o galeto escolhido (até 20 blocos) no indomado da mira, e ele solta penas da cor dele pelo caminho. O seu galeto surge diante do outro e os dois se encaram.
- **Jogador travado:** fica parado, sem levar dano e com a câmera virada para o combate até o fim. A interface aparece por cima do mundo. Quem lança no meio de um pulo termina de cair antes de travar.
- **Sair no meio:** a Rinha é interrompida, sem prêmio e sem castigo. Se o último galeto de um dos lados já tinha caído, o resultado vale mesmo com a conexão caindo. Na Escada, sair no meio conta como perder: desce um degrau.
- **Painéis do topo:** "SEU GALETO" tem retrato, nome, Nv., elemento, passiva, barras de Vigor, EN e EXP e os 3 ícones do bando. "ADVERSÁRIO" tem Vigor e bando.
- **Botões:** RINHA (5 golpes com fôlego), GALETOS (troca), ITENS (Pena de Captura) e FUGIR, com ícones em pixel art. Também estão as mensagens do turno. A caixa da Mira, da Guarda e da Pena de Ritmo saiu em 03/12; no lugar dela está a Torcida, no alto.
- **Regras aplicadas:**
  - fôlego 100, +20 por rodada, teto 100;
  - trocas e captura agem antes dos golpes, e os golpes seguem a ordem de agilidade;
  - dano oficial × elemento, esquiva de 5–10% e golpe duplo por agilidade;
  - Concentração (+40 de fôlego e 50% de chance de tirar o estado negativo; não cria mais a Pena de Ritmo);
  - troca obrigatória quando o galeto é derrotado, e derrota quando todos caem;
  - captura na Rinha (desde 24/12, a soma de "Captura e penas": o Vigor baixo e os estados ruins ajudam);
  - XP da vitória pela v1260 para quem entrou em campo, com subida de nível. Desde 23/12 o resto do Bando ganha a metade, e capturar também dá XP ([COMBATE.md](COMBATE.md), seção XP).

**Provisório (o banco não define):**
- **Golpes equipados:** ~~os 5 originais da espécie~~ — superado em 21/11 pela tela de golpes (fase 4c): Concentração + os 4 escolhidos pelo jogador.
- **Suportes:** feitos em 29/11. Todo golpe de suporte tem efeito.
- **Depois da Rinha:** o Vigor volta cheio, e fugir de indomado sempre funciona.
- **IA do indomado:** desde 22/12 segue o hábito da espécie. Fora dele, se cura quando está mal, se concentra quando falta fôlego ou ataca ao acaso.
- **Ícones do bando:** o ícone oficial da espécie; enquanto ele não chega, o retrato tirado do modelo (`textures/gui/retrato`, feito por `ferramentas/gerar_retratos.py`).

**Problema de balanceamento (resolvido em 21/11: o dano também cresce com o nível, ver "Equilíbrio de combate"):** o dano oficial depende só da razão ataque/defesa, então não muda com o nível. Já o Vigor segue a curva (25% do valor-base no nível 1). Resultado: abaixo do nível ~30 quase todo golpe forte derruba o alvo de uma vez. A regra de Vigor entre níveis está pendente no banco (R13).

### Rinha modernizada (21/11, pedido do dono: "mais simples e receptivo")

**Interface:**
- **Cartões:** são arredondados. Os títulos SEU GALETO e ADVERSÁRIO têm cor própria, e o retrato ganha um anel na cor do elemento. Desde 24/12 o retrato (nos cartões, na faixa VS e na tela do nome) mostra sempre o rosto: `GaloRenderer.rosto()` acha a cabeça no modelo de cada espécie e escolhe o tamanho do quadro.
- **Etiquetas:** de elemento, passiva, estado e efeitos ativos. Passar o mouse mostra o que cada uma faz.
- **Barras:** Vigor e fôlego descem suavemente, com um rastro claro mostrando quanto caiu. O número de dano ou cura flutua na tela e o cartão treme.
- **Botões grandes:** RINHA, GALETOS, ITENS e FUGIR, cada um com uma explicação curta e atalhos 1–4.
- **Golpes:** cartões com a cor do elemento e o custo de fôlego. Passar o mouse mostra a descrição completa, o poder e a categoria. A prévia de efetividade não foi feita, porque o dono recusou (GC-BAT-038).
- **Mensagens:** aparecem letra por letra, com dicas para quem está começando.
- **Detalhes (tecla D):**
  - aba "Seu galeto": atributos, passiva, estado e os 5 golpes com descrição;
  - aba "Adversário": os golpes que ele já usou nesta Rinha e o jeito de brigar da espécie; os atributos, só depois da captura;
  - aba "Como jogar".

**Combate:**
- **Linha do tempo:** cada mensagem e cada efeito acontecem em sequência, cerca de 1 s por passo.
- **No mundo:** o atacante avança e volta, o alvo pisca vermelho e solta partículas do elemento. Os dois galetos ficam lado a lado na tela, um de frente para o outro.
- **Estados:** Chamusca (5% do Vigor por rodada e −20% nos ataques), Envenenamento (10% → 20% → 30%) e Afogamento (−20 de fôlego em vez de +20). A Concentração tem 40% de chance de curar.
- **Passivas:** Chama Reencarnada (renasce com 15% e ganha +20% de AtM), Maré de Refluxo (−10% de dano e +20 de fôlego) e Simbiose Venenosa (cura 10% quando o inimigo sofre veneno).
- **Golpes especiais:** Pólen Revigorante (cura 25%), Punho da Fortaleza (usa a DfF) e Jardim da Discórdia (−20% nos ataques, acumula até 3, e 30% de chance de veneno).
- **IA do indomado:** cura quando está mal e usa Concentração quando falta fôlego.
- ~~Ainda em desenvolvimento: Revide das Marés, Chuva e Santuário.~~ Feitos em 29/11 (ver "Golpes de suporte, climas e santuários").

**Textos:** desde 22/12, os textos de golpes e passivas de todas as espécies nascem de `ferramentas/revisao_golpes.py` (ver "Onde se mexe" no COMBATE.md). O arquivo antigo, `ferramentas/textos_rinha.json`, não muda mais o que o jogo mostra.

### Torcida do Terreiro (03/12, no lugar da Mira)

**Por que a Mira saiu:** medida em `ferramentas/medir_mira.py`, ela não decidia lutas. Tirar a Mira mudava a vitória em poucos pontos, e a melhor estratégia era sempre o Tronco. Mirar para romper perdia 5 a 8 pontos, porque 14% dos ataques erravam e perdiam a ação. O dono concordou: a Mira serve para combates longos, e as nossas lutas têm a duração das de Pokémon.

**Como ficou:** a Mira, a Guarda e a Pena de Ritmo estão desligadas (`Regras.MIRA_ATIVA = false`). O código continua lá; para voltar, basta trocar para `true`.

**Como funciona a Torcida:**
- **Quem tem torcida:** cada galista tem a sua, de 0 a 100. O indomado não tem, porque é bicho do mato. A do jogador acompanha o galista de uma Rinha para outra (anexo persistente); a do Mestre começa vazia em cada treino.
- **O que enche a torcida** (pontos de 03/12; os de hoje estão no COMBATE.md, em "Torcida"):

  | Lance | Pontos |
  |---|---|
  | Golpe que o bando ainda não usou nesta Rinha | +15 |
  | Super eficaz | +10 |
  | Golpe forte (35% ou mais do Vigor do alvo) | +10 |
  | Bravura (acertar com 30% ou menos de Vigor) | +10 |
  | Nocaute | +10 |
  | Esquiva | +8 |
  | Estado aplicado | +8 |
  | Perder um galeto (a torcida abraça o azarão) | +50 |

- **Embalo:** com a torcida cheia, acende o botão EMBALO!, no painel TORCIDA do alto (no rodapé, só em tela estreita). O jogador liga o botão e escolhe um golpe de ataque: ele age primeiro, causa +50% e não pode ser esquivado. Depois a torcida volta a zero. O Mestre usa o Embalo assim que a torcida dele enche.
- **Na tela (pedido do dono em 03/12: "explícito e visual"):**
  - **painel TORCIDA no alto,** entre os dois cartões, com uma flâmula, a corneta e uma barra dourada grande; embaixo dela aparece "faltam N";
  - **cheia:** a tábua brilha, a barra pisca e o botão vira **EMBALO!**;
  - **ganhos:** cada ponto sobe flutuando da barra ("+20 golpe inédito", "+10 super eficaz");
  - **no treino,** a barra do Mestre fica embaixo, em vermelho;
  - **tela estreita:** se o painel não couber entre os cartões, a barra vai para o rodapé;
  - o golpe sai direto, sem "Onde mirar?";
  - a ajuda e a tela de boas-vindas falam da Torcida.
- **No mundo (`rinha/Plateia`):** galinhas da torcida em arco atrás da rinha.
  - **Quantas:** umas 6 com a torcida vazia e 40 ou mais com ela cheia (no treino, cada lado fica com a metade). Quem chegou fica até a arena se desmontar.
  - **Quem mais assiste (23/12):** os galetos do Bando que ficaram de fora da Rinha, cópias que pulam com a torcida e cantam na vitória. O pequeno senta no feno; o grande fica de pé ao lado, atrás da cerca. Sem lugar para a arquibancada, ninguém assiste.
  - **Reações:** pulam, batem asa e soltam notas musicais a cada ganho; com a torcida cheia, fazem festa com corações; no Embalo, saem faíscas e o estouro de fogos de artifício.
  - **Onde ficam:** contra indomado, a sua torcida ocupa o arco todo; no treino, cada torcida fica do lado do seu galeto.
  - **Segurança:** são galinhas sem IA, invulneráveis e marcadas, e somem com a arena. Se o servidor fechar no meio, as que sobrarem somem quando o mundo carregar de novo.
- **Golpes que conversam com ela:**
  - animam a torcida: Eco do Cocoricó (+10), Troca Ensaiada, Pouso Estratégico, Coro das Três Chamas e Cocoricó Desafiador (+25 cada);
  - esfria a torcida do adversário: Cinza nos Olhos;
  - fica mais forte com a torcida em 50 ou mais: Grito Harmônico.

  Os outros golpes que usavam pressão, precisão de região ou Guarda foram redesenhados. A lista está no [BALANCEAMENTO.md](BALANCEAMENTO.md), com o motivo "a Mira saiu do jogo".

**Medição** (`ferramentas/simular_torcida.py`, kits do nível 35):
- **Contra indomado:** um Embalo a cada 2 ou 3 Rinhas e uns 5 pontos a mais de vitória (59% → 63–65%).
- **Treino 3×3:** cerca de 1,3 Embalo por lado.
- **Testado e descartado:**
  - a corda única, de cabo de guerra, ficava sempre no meio e nunca enchia;
  - os três gritos (Pra cima!, Vaia!, Respira!) não renderam mais que o Embalo sozinho.
- **O que a Torcida não é:** um pilar estratégico. É um momento que volta de tempos em tempos e premia variar o kit e ter coragem, sem um clique a mais por ataque.

### Mira anatômica e Guarda (21/11, regra "mira" V1.5 do banco; DESLIGADA em 03/12)

**Como se joga:**
- **Mirar:** ao escolher um golpe de ataque, abre a tela "Onde mirar?". Ela mostra 4 regiões (Cabeça 78%, Asas 86%, Tronco 100% "nunca erra" e Pernas 90%), com a precisão, a barra de pressão do adversário e a silhueta do galo, que acende ao passar o mouse e diz o que acontece se aquela parte romper. O Tronco vem escolhido e as teclas 1–4 também funcionam.
- **Guarda:** no rodapé, "Guarda: neutra" abre a escolha (Neutra, Cabeça, Asas, Tronco ou Pernas). A tela mostra a sua silhueta com o escudo e explica o risco.
- **Pena de Ritmo:** tem 3 modos. "Não usar"; "no ataque", com +12% de dano e +6 de pressão; e "na guarda", com +15 de fôlego se a Guarda acertar.
- **Cartões:** ganham etiquetas como "Asas expostas" e "Cabeça rompida", com explicação ao passar o mouse.
- **Detalhes:** a janela mostra a pressão no corpo de cada lado.
- **Indomado:** mira de preferência em regiões expostas ou rompidas e protege a região mais pressionada.

**Regra aplicada:**
- **Pressão:** 18 + 200 × dano/Vigor máx., multiplicada pelo fator da região, com no máximo 65 por ação. Com 50 a região fica **exposta** (+15% de dano ali); com 100 ela **rompe** (Cabeça −45% AtM, Asas −40% Vel, Tronco −30% DfF e DfM, Pernas −45% AtF) por 2 oportunidades.
- **Golpe final:** na região rompida e desprotegida, +25%. Os bônus anatômicos não se acumulam e têm teto de 1,4.
- **Ruptura única:** só uma por vez; as outras regiões ficam limitadas a 99.
- **Decaimento:** sem acerto, a pressão cai 10.
- **Guarda certa:** 65% do dano e 20% da pressão. **Guarda errada:** 110% do dano e +10 de pressão.
- **Leitura Perfeita:** dá +8 de pressão no próximo ataque.
- **Troca:** o galeto mantém metade da pressão e perde a ruptura.

**Interpretação:** o banco chama a precisão de cada região de `hit_multiplier`. Tratei como chance de acertar a região mirada; se errar, a mensagem é "Errou a mira".

### Identidade visual "Terreiro" (21/11, pedido do dono: "mais colorido, com a identidade do mod", sem o azul)

**Paleta:** a mesma nas três telas (Rinha, Bando e Ficha).
- **Fundos:** madeira de galinheiro, marrom quente.
- **Textos:** creme de casca de ovo.
- **Destaques e seleções:** dourado do bico.
- **Ataque, Vigor baixo e adversário:** vermelho da crista.
- **ITENS e XP:** rubi da Pena de Captura.
- **Vigor:** verde do capim.
- **Fôlego:** laranja de milho.
- **Silhueta da mira:** tons de pena.

**Toques de identidade:**
- um brilho quente no alto dos cartões;
- o galo ao lado do turno;
- títulos SEU GALETO (dourado) e ADVERSÁRIO (crista).

**Para quem está começando:** a primeira Rinha abre o cartão "Bem-vindo à Rinha!", com 3 passos ilustrados (golpe, torcida e vitória), o lembrete da tecla D e o botão "Vamos lá!". Ele aparece uma vez só e fica lembrado em `config/galetocraft_boas_vindas.txt`.

### Golpes vistos do adversário (21/11)

Na janela Detalhes, a aba "Adversário" lista os golpes que o indomado já usou nesta Rinha, com a descrição, a categoria, o poder e o fôlego. Os outros aparecem como "??? · ainda não usado", com a contagem ("2 de 5"). Atributos e Sangue continuam escondidos até a captura.

### Menos texto, mais imagem (21/11, pedido do dono: "muito texto empilhado distancia o jogador")

**Regra para todas as telas:** ícones e quadros, no máximo uma frase curta visível. O texto completo aparece só ao passar o mouse.

- **Como jogar:** 10 quadros ilustrados (Atacar, Fôlego, Duração, Elementos, Estados, Armadilha e Preso, Torcida e Embalo, Ler o adversário, Trocar, Capturar e fugir), cada um com ícone, título e 2 ou 3 palavras.
- **Detalhes, aba Seu galeto:** atributos em barras coloridas, golpes em quadros com a cor do elemento e o fôlego, e a passiva numa etiqueta. As descrições aparecem ao passar o mouse.
- **Detalhes, aba Adversário:** golpes vistos em quadros e os desconhecidos como "???", mais a etiqueta "Atributos: só depois da captura".
- **Boas-vindas:** 3 quadros ("1 · Golpe", "2 · Torcida", "3 · Vença!") e o botão "Vamos lá!".
- **Mirar:** a silhueta e etiquetas ("Acerta 78%", "Rompe: −45% AtM").
- **Guarda:** etiquetas verde e vermelha ("Ele mira aqui: 65% do dano", "Mira em outra: 110%").
- **Itens:** etiquetas ("Nv 1", "melhor com Vigor baixo", "gasta o turno").
- **Golpe sob o mouse:** etiquetas e no máximo 2 linhas.
- **Ficha (tecla G):** golpes em quadros, com a descrição e a passiva ao passar o mouse.

### Interface em coluna à direita e HUD escondido (21/11, pedido do dono)

O dono reclamou que a tela de combate tampava quase tudo.

- **Coluna à direita (não é mais assim):** hoje o seu cartão fica no canto de cima à esquerda, o do adversário à direita, a Torcida no meio e os botões no pé da tela. Em 21/11, tudo ficava numa coluna do lado direito, de cima para baixo:
  - cartão ADVERSÁRIO;
  - cartão SEU GALETO;
  - painel com mensagens ou detalhes, os botões e o rodapé (Guarda, Pena, ⓘ Ajuda).

  As bolinhas do bando ficam na borda esquerda de cada cartão.
- **Câmera (mudou em 24/12):** o galista olha para o meio da luta. O seu galeto fica sempre à esquerda, embaixo do cartão dele, e o adversário à direita, no mato como contra os Mestres (resposta do dono: "Trocar de lado"). O estandarte, as plumas, a fita da escada e a sua torcida vieram para a esquerda também. Até a 0.3.0 a câmera girava 28° para a direita, sobra da coluna antiga.
- **Onde o galeto pousa:** à esquerda do galeto do mato. Com parede, água ou barranco ali, mais perto dele, mais para trás ou, no meio do caminho, um passo só para a esquerda (é o que serve num corredor). À direita, só quando nem um passo cabe; num túnel de um bloco, na frente do outro. Nunca dentro da pedra.
- **Quem lança se ajeita:** de perto demais, o galista recua até o rosto de um galeto alto sair de trás do cartão (até 8,5 blocos do adversário); e, se o galeto dele fosse tapar o outro num lugar apertado, chega um passo para a direita. No mato, com uma árvore na frente de um dos dois, o galeto pousa noutro lugar ou o galista dá até três passos para o lado, até os dois aparecerem inteiros (numa mata de teste, isso acontecia em 72 de cada 100 lutas; agora, em 91). Só em chão firme e à vista. Com espaço e um galeto baixinho, ele fica onde está.
- **Nas Rinhas marcadas** (Mestre, galista, escada, espantalho, cadeira, Noite dos nove), o jogador assiste até três blocos mais à direita (quatro, com o Cocórak ou o Quetzalcocó no time), e por isso o galeto dele aparece do rosto aos pés, entre o cartão e o painel, sem tapar o outro; no fim, volta para onde estava. Se ali alguma coisa ficaria na frente (o espantalho ou a escada, para quem clica de perto), ele anda menos e a arena é que vai o resto para a esquerda. A arena abre no chão seco: em cima da água, só quando não há outro lugar.
- **Luz da arena (24/12):** de noite, na trovoada ou dentro de uma caverna, os lampiões dos estandartes clareiam os galetos e a arena. A luz só existe no jogo de quem vê (`client/mundo/LuzDaRinha`), se apaga quando a arena vai embora e não muda nada no mundo.
- **HUD escondido:** a barra de itens, a vida, a fome e a XP somem durante a Rinha (o galista fica invencível) e voltam ao fechar, como na tecla F1.
- **Mirar e Guarda:** o painel cresce para caber a silhueta. Em telas pequenas ele cobre um pouco do cartão SEU GALETO.

## Golpes de suporte, climas e santuários (29/11)

Antes, todo golpe sem dano gastava fôlego e não fazia nada. Agora os 61 suportes que os 5 galetos do jogo aprendem (por nível ou com Mestre) funcionam, e também o Revide das Marés.

**De onde vêm os números:**
- **Climas e santuários:** tabela `environmental_fields` do banco (oficial em 09/11), exportada para `galetocraft_dados/campos.json`.
- **Suportes:** o banco descreve o efeito só em texto. Desde 22/12, os efeitos que valem (de suportes, ataques e climas) estão em `ferramentas/revisao_golpes.py`. O `ferramentas/exportar_suportes.py` faz só a primeira versão de `galetocraft_dados/suportes.json`, que o `revisao_combate.py` troca inteira. Cada golpe guarda um trecho do texto do banco: se a descrição mudar, o exportador avisa "REVER". Ele também avisa se algum suporte que um galeto do jogo aprende ficar sem efeito.

**Climas e santuários:**

| Campo | O que faz |
|---|---|
| Ensolarado | golpes de Fogo +25%, Planta +10%, Água −25% |
| Chuva | golpes de Água +25%, Elétrico +10%, Fogo −25% |
| Ventania | golpes de Ar +25%, Planta −25%; galetos de Ar com DfM +10% |
| Tempestade de Areia | golpes de Terra +25%, Ar −25%; galetos de Terra com DfF +10% |
| Santuário das Raízes | golpes de Planta +15%; galeto de Planta em campo recupera 4% por rodada |
| Santuário dos Raios | golpes Elétricos +15%; galeto Elétrico em campo ganha +10 de fôlego por rodada |

- Duram 5 rodadas, contando a da invocação. Um clima e um santuário podem estar ativos juntos, e valem para os dois lados. O novo substitui o anterior do mesmo tipo, e continuam depois das trocas.
- São invocados por seis suportes: Chamado do Meio-Dia, Canto das Nuvens, Assobio dos Quatro Ventos, Tambor da Areia, Hino das Raízes e Cântico dos Condutores. Cada espécie aprende o seu entre o nível 9 e o 41, ou com Mestre. Também pelos golpes de assinatura com invocação integrada: Prisão Abissal (Chuva), Jardim da Discórdia (Santuário das Raízes) e Sepultamento do Deserto (Tempestade de Areia). Nestes, vale mesmo se o golpe errar.
- **Chuva do céu:** se está chovendo na roda, a Rinha já começa com Chuva, pelas mesmas 5 rodadas. Debaixo de telhado, na neve, no deserto e na primeira Rinha do jogador, não. A luta nunca muda o tempo do mundo.
- **Na tela:** ícone do elemento e as rodadas que faltam, embaixo do selo do turno; o detalhe aparece ao passar o mouse. Partículas discretas na entrada e a cada rodada (estilo "A discreto" do banco).

**Tipos de efeito:**
- **Bônus e redutores de atributo** por N ações do afetado. "Por 2 ações próprias" conta as 2 ações depois da ativação. Reaplicar o mesmo golpe renova o efeito; golpes diferentes somam.
- **Curas**, próprias ou num aliado (inclusive na reserva).
- **Proteções** contra o próximo golpe (Névoa Protetora, Muralha Escavada, Guarda do Tatu...). Algumas devolvem dano.
- **Esquiva extra** e efeitos que disparam ao esquivar (Corrente de Evasão, Passo de Vendaval, Caçada Cortavento).
- **Condições:** clima ou santuário ativo, alvo com estado negativo, alvo que usou golpe físico. Sem a condição, o golpe aparece apagado e a tela diz o motivo ("precisa de Ensolarado").
- **Golpes de troca** (Maré de Retirada, Pedra de Revezamento, Túnel de Retorno): o jogador escolhe quem entra.
- **Armadilhas e Pátio Sem Saída:** a armadilha pega quem entra e também quem ataca, então funciona até contra o indomado, que nunca troca. Quem fica Preso não troca nem se esquiva; contra os Mestres, que trocam de galeto, isso ajuda ainda mais.

**Revide das Marés** (Cocórrego), pelo núcleo do banco:
- Postura até a próxima ação: o próximo golpe físico recebido causa 45% menos dano.
- Esse golpe não tem esquiva, e o dano sofrido volta inteiro para o atacante.
- O golpe coberto não derruba o Cocórrego ("hp_minimo_golpe_coberto": 1). Isso lembra a Firmeza que o dono recusou em 21/11, mas aqui é o efeito oficial de um golpe específico. O dono decidiu: fica.

**Escolhas provisórias (o banco não define):**
- Redutores no adversário podem ser esquivados, como o Jardim da Discórdia.
- "Um aliado" na cura é o mais ferido do time, em % de Vigor.
- Proteções "num aliado" vão no galeto em campo.
- A soma dos bônus de suporte num atributo fica entre −60% e +100%.
- Bônus de clima e santuário multiplicam o dano depois do elemento, como as outras notas.
- Golpe que perde a condição no meio da Rinha (só o Mestre, ao demonstrar) gasta o fôlego e não faz nada.
- Desde 22/12 o indomado também usa suporte quando o hábito da espécie pede (o Pirococó abre chamando o Ensolarado). Desde 29/11, os Mestres usam suportes de vez em quando.

**Partes que faltavam e golpes sem descrição no banco:** todos resolvidos no grande balanceamento de 29/11 (seção abaixo). Os 5 suportes sem descrição vigente (Instinto de Briga, Coroa de Aguaceiro, Maré Entorpecente, Neblina de Contrafoco e Lama de Passagem) ganharam efeito. Nenhum golpe tem mais o campo "falta": as 24 espécies estão no jogo e todos os efeitos funcionam.

**Golpes de ataque com regra própria** (29/11, Cocórak e Cocórion):
- **Do núcleo estruturado do banco:**
  - Prisão das Areias prende o alvo: ele não troca por vontade própria nas 2 ações seguintes, sem renovar nem empilhar.
  - Sepultamento do Deserto tem poder 240 contra alvo preso.
  - Lâminas de Vento têm 25% de chance própria de segundo golpe.
  - Julgamento dos Céus tem poder 200 com 1,5× a Agilidade do alvo.
  - Impacto Blindado usa 80% da Defesa Física como ataque.
- **Dos textos do banco** (tabela `ATAQUES` em `ferramentas/exportar_suportes.py` → `galetocraft_dados/ataques.json`, conferida como os suportes):
  - poder condicional: Cabeçada de Basalto, Asa Riscante, Rasgo de Altitude, Queda do Falcão, Bicada Elétrica, Investida do Dínamo, Patada Rasteira, Lança de Obsidiana, Galope de Carvão e Choque de Ombros;
  - redutores no alvo depois do dano: Marreta de Barro, Giro de Esporas, Quebra-Postura, Pluma de Corte, Cascata de Centelhas, Espora Incandescente e os de 25% de chance;
  - fôlego: Pisão Sísmico, Espora de Cobre, Bicada Turbilhão e Quebra-Forja;
  - Garra Vulcânica desfaz o bônus de Defesa Física mais recente;
  - Lança de Obsidiana e Quebra-Forja ignoram parte dos bônus de defesa.
- **Pirococó, Cocórrego e Esporocó** (29/11), na mesma tabela, 36 golpes. Exemplos:
  - Sopro de Cinzas tem poder 80 sob Chuva e, com chuva, não queima;
  - Estouro de Magma só queima no Ensolarado e, sem sol, tira fôlego;
  - Cauda de Ressaca, Néctar Corrosivo e Vórtice Azul têm redutor depois do dano;
  - Gota Disparada e Estalo das Brânquias ficam mais fortes depois de receber cura;
  - Espiral de Clorofila fica mais forte depois de curar a reserva;
  - Arrasto Magmático e Floração da Fornalha dão dano extra contra estado;
  - Manto de Cinza Viva cria uma proteção mesmo se errar;
  - Chuva de Folhas-Lança passa o redutor do usuário para o alvo;
  - golpes de Mestre ganham a chance de estado que o texto dá e a tabela não tem.
- O exportador confere a cobertura: avisa se algum golpe de ataque dos 5 galetos tiver texto de regra própria fora da tabela.
- **Faltavam** peso, marcas de alvo, Marca de Sutura, Selo da Cabana, Quebra-Cais e Rosácea de Fagulhas: redesenhados no balanceamento de 29/11.

**Pontos do banco que estavam pendentes:** resolvidos no grande balanceamento de 29/11 (seção abaixo).
- Revide das Marés fica como o banco (decisão do dono).
- Custos de fôlego: Prisão Abissal 60, Jardim da Discórdia 65 e Sepultamento do Deserto 90.
- As 8 chances de estado divergentes, a Rosácea de Fagulhas e o Cerco das Pinças foram redesenhados.

## Grande balanceamento dos golpes (29/11, pedido do dono: "total liberdade")

O dono pediu para rever todos os golpes para o meta do jogo. Golpes repetidos ganham outra função, e as mecânicas sem nenhum golpe passam a ser usadas. As assinaturas mudam pouco e mantêm a ideia.

- **O que mudou:** 148 dos 155 golpes que os 5 galetos aprendem. A lista completa, antes → depois e o porquê, está em [BALANCEAMENTO.md](BALANCEAMENTO.md).
- **De onde vem:** a tabela `ferramentas/balanceamento.py` é aplicada por cima do banco pelos exportadores. O banco não foi alterado. Cada golpe guarda o valor antigo em `"banco"` nos JSON do jogo.

**Por que mudou (o meta medido):**
- **Suportes não compensavam.** Uma luta dura cerca de 3 ações de cada lado. Os suportes davam +12% a +28% num atributo por 1 ou 2 ações, e o dano cresce menos que o atributo (fórmula ataque/(ataque + 1,5·defesa)). Na prática, +28% de Ataque ≈ +15% de dano.
- **Golpes baratos rendiam pouco.** Os de 25–30 de fôlego davam menos poder por fôlego que os médios.
- **Golpes repetidos.** 9 básicos faziam a mesma coisa (+10 de poder com uma condição). Havia 7 proteções, 11 redutores de 12–25% e 18 bônus em si mesmo.

**Regras novas:**
- **Curva de poder** (golpe sem efeito): 0 → 40, 25 → 75, 30 → 80, 35 → 90, 45 → 100, 50 → 110, 55 → 115, 70 → 130, 75 → 135, 90 → 155. Efeitos custam poder.
- **Bônus em % de dano.** Os bônus dos suportes agora são em % de dano ("+40% de dano por 3 ações") e de dano recebido ("−30% de dano recebido"), não em % de atributo: é linear e fácil de ler.
  - Teto do dano causado: +100%, piso −60%.
  - Dano recebido: entre −60% e +50%.
- **Suportes que valem a ação.** Curas de 35–40%, proteções de 50%, estados garantidos e bônus fortes.
- **Clima e santuário dedicados:** custam 20 de fôlego (valor do banco para invocar) e duram 5 rodadas. Os que vêm junto de um ataque duram as 4 do banco.
- **Mecânicas que ganharam golpes:**
  - **Mira anatômica:** pressão extra (Chute de Cascalho, Pancada de Maré, Espinho de Pressão), pressão em todo o corpo (Pisão Sísmico) e numa região fixa (Patada Rasteira).
    - Mira sem errar: Eco do Cocoricó, Pluma de Corte e Instinto de Briga.
    - Atravessar a Guarda: Grito Harmônico, Bicada Turbilhão, Lança de Obsidiana e Chicotada de Talos. Tirar a Guarda do adversário: Cinza nos Olhos.
    - Menos precisão para o adversário: Sopro de Cinzas e Neblina de Contrafoco.
    - Finalizar região exposta: Cabeçada de Basalto. Expor: Pólen Desarmônico. Romper na hora: Fissura Absoluta. Aliviar a pressão: Pouso Estratégico.
  - **Choque:** 6 golpes Elétricos aplicam Choque (antes nenhum golpe aplicava). Também entrou a regra do banco: Agilidade × 0,75 em quem está com Choque.
  - **Prioridade** (age antes, seja qual for a Agilidade): Choque de Ombros, Bicada de Chamada, Gota Disparada, Clarão de Pólen, Guarda do Tatu e Túnel de Retorno.
  - **Golpes múltiplos:** Asa Riscante, Rosácea de Fagulhas, Giro de Esporas, Lascas de Quartzo e Rajada de Espinhos acertam 2 vezes; o Dilúvio Branquial acerta 2 vezes na Chuva. O Cerco das Pinças é em sequência: até 5 acertos (100/70/50/30/15%).
  - **Outros:**
    - Recuo (Investida de Terreiro), dreno (Semente Atirada) e mais dano com o Vigor baixo (Coração de Fornalha, Galope de Carvão).
    - Revide (Costura Tectônica), golpe de finalizar (Queda do Falcão) e golpe que cresce depois do renascimento (Ave Fênix).
    - Golpes de corpo que usam a Defesa Física (Cauda de Ressaca, Pancada de Maré, Quebra-Cais) e golpe que quebra defesas (Quebra-Forja).
    - Estado garantido: Cinzas da Discórdia, Maré Entorpecente e Ruído de Barragem (70%).
    - Imunidade a estados (Redoma de Orvalho) e a redutores (Seiva de Ferro).
    - Cura por rodada (Elo Regenerativo, Coroa de Aguaceiro) e semente sugadora (Raízes na Espora).
    - Cura dos estados do bando (Cuidado de Plumagem), revezamento que passa os bônus (Pedra de Revezamento), carga no próximo golpe (Fúria da Bigorna, Foco Centelhante) e limpeza de clima e santuário (Terreiro Purificado).
  - **Armadilhas:** pegam também quem entra depois de um nocaute (Ninho, Cipós, Pólen, Redemoinho). O Círculo de Rebentos é uma armadilha a favor, no próprio lado.
- **Passivas oficiais que faltavam no jogo** (banco, `passives`, 11–12/11):
  - **Fúria do Deserto (Cocórak):** a cada golpe físico, sacrifica 10% do Vigor (mínimo 1) e causa +30% de dano (+40% na Tempestade de Areia).
  - **Dançarino dos Ventos (Cocórion):** 25% de esquiva extra depois do teste normal. Depois de esquivar, o próximo golpe físico causa +20%. O 2º golpe da ação tem 75% do poder.
- **Mestres:** de vez em quando (30%) usam um suporte que ainda não está valendo. Desde 22/12 o indomado também usa suporte, quando o hábito da espécie pede.

**Medição** (`ferramentas/simular_kits.py`: duelos 1×1 com os kits padrão, 400 por par, os 25 pares):

| Kit do nível | Mediana de rodadas (antes → depois) | Luta mais longa (antes → depois) |
|---|---|---|
| 20 | 2,6 → 2,2 | 14,4 → 7,3 |
| 35 | 2,3 → 2,2 | 11,7 → 6,1 |
| 50 | 2,3 → 2,0 | 5,6 → 5,1 |

- **As lutas arrastadas do Cocórrego acabaram.** Ele ganhou golpes de corpo que usam a Defesa Física; antes só tinha Ataque 45.
- **Equilíbrio entre as espécies:** parecido com o de antes, com vitória média de 31% a 61% contra os 5 no nível 50.
- **Esporocó:** é a mais fraca no 1×1 (cerca de 31%). Dos 4 adversários do jogo, 2 têm vantagem de elemento sobre ela (Fogo e Ar) e o Cocórak bate forte no físico. A força dela é o veneno e as curas no bando. Deve melhorar quando entrarem espécies de Água e Elétrico.
- **Sepultamento:** com a Fúria (+30%), o poder 200 derrubava de um golpe só. Baixou para 180 (220 contra alvo preso).

## Equilíbrio de combate (21/11, pedido do dono: "equilibrado, progressivo e competitivo")

**O problema:** o dano oficial depende só da razão ataque/defesa e o Vigor seguia a curva (25% no nível 1). Com isso quase todo golpe forte derrubava de uma vez, e a Mira não tinha tempo de agir.

**Fórmulas novas** (em `Regras`, testadas em `RegrasTest.equilibrioPorNivel`):

| O quê | Fórmula |
|---|---|
| Atributos | (ficha + 0,5·SG + 0,5·√TP) × fator(L), com piso. SG 40 = +20 na ficha. |
| Vigor | (1,4 × (ficha + 0,5·SG) + 30) × fator(L) + 10. Pirococó: 49 no nível 1, 166 no 50, 244 no 100. |
| Dano | fórmula oficial × fator(L do atacante). **No nível 50 o fator é 1: a fórmula do banco fica idêntica.** |
| Amortecimento | a parte de um único golpe acima de 35% do Vigor do alvo vale 40%. Nenhum golpe final derruba de uma vez com Vigor cheio, nem com vantagem de elemento (simulação: mínimo de 3 rodadas). |

**Resultado:**
- **Espelho:** Penas de Brasa tira cerca de 37% do Vigor, e isso vale em **qualquer nível**. O golpe grátis tira cerca de 16%, e a Ave Fênix (100 EN) é amortecida.
- **Duração:** cerca de 4 rodadas no espelho.
- **Progressão:** 5 níveis acima dá bem mais dano e mais Vigor.
- **Mira:** um golpe forte leva cerca de 60 de pressão, então a região fica exposta no 1º acerto e rompe no 2º. A Mira decide lutas.
- **Tanques:** o Cocórrego é muito resistente (espelho longo). A Mira, rompendo o Tronco (−30% nas duas Defesas), é a ferramenta contra tanques. O Revide das Marés, que faltava ao kit ofensivo dele, entrou em 29/11.

**Indomados** (02/01/2027, pedido do dono: "veja como funciona no Cobblemon e no Pixelmon e replique"): o nível fica em volta do mais forte do Bando de quem está mais perto, **até 5 acima ou abaixo**, e quem está começando encontra do 1 ao 10. Cada raridade tem a sua faixa: Caipira do 1 ao 44, Raçudo do 8 ao 47, Campeão do 16 ao 49, Encantado do 24 ao 50. Quem é forte demais para o Bando sai do quarto de baixo da faixa dele, e quem é fraco demais, do quarto de cima. Perto do começo do mundo é manso para quem está começando: até 160 blocos, quem está abaixo do nível 8 só encontra até o 8, e daí em diante cabe um nível a mais a cada 30 blocos. A Lenda é sempre 50. Até a 0.27.1 o nível era sorteado sem olhar ninguém, e o mato não dava trabalho a partir do nível 20 (a pesquisa e as medidas estão em `estudos/niveis_do_mato/ESTUDO.md`). Os números estão em `niveis_do_mato.json`; o que isso faz com a XP está no `BALANCEAMENTO.md`.

## Escolha do inicial (21/11)

- **Na primeira entrada:** abre a tela "Escolha seu primeiro galeto!" com os 8 iniciais (#001 a #006, #030 e #031), um de cada elemento, cada um com modelo, elemento e papel ("Ataque mágico", "Muita vida", "Resistente", "Veloz"…). O escolhido entra no **nível 1**.
- **Ainda não aprovados:** os iniciais sem modelo aprovado aparecem como silhueta "Em breve" e ficam disponíveis sozinhos quando entrarem no jogo.
- **Escolher depois:** dá para fechar e escolher mais tarde, com a tecla G ("Escolher meu inicial") ou `/galetos inicial`, mesmo depois de já ter capturado outros (23/12). O inicial entra na frente do Bando; com o Bando cheio, vai para a Caixa e a estreia não acontece. Cada jogador escolhe uma vez.

### Sem "esponjas de dano" (21/11, receio do dono)

A primeira versão do Vigor (2,2·ficha + 80) foi medida simulando os 36 confrontos entre os iniciais. Cada lado usa o melhor golpe que pode pagar, com o fôlego real. A regra foi trocada:

| Regra de Vigor | Mediana de rodadas | Pior | Lutas > 10 rodadas | Nocaute no 1º turno |
|---|---|---|---|---|
| 2,2·ficha + 80 | 8 | 21 | 12 de 36 | 0 |
| **1,4·ficha + 30 (adotada)** | **5** | 12 | **2 de 36** | **0** |
| 1,2·ficha + 20 | 4 | 11 | 1 | 3 |

- **Espelho:** cerca de 4 rodadas.
- **Vantagem forte de elemento:** 2 rodadas.
- **Lutas longas:** só as contra o Cocórrego, que é o tanque. O Revide das Marés entrou em 29/11.
- **Simulação:** hoje é `ferramentas/simular_rinha.sh`, que usa o motor do jogo (o `.py` daquela época não existe mais).

### Ajuste fino: tudo se encaixando (21/11, pedido do dono)

O pedido foi: indomados sem lutas chatas, duelos ofensivos rápidos, Mira funcionando e estados com efeito de verdade. A medição agora é feita com **duelos completos simulados** (`ferramentas/simular_duelos.py`): os dois lados agem, com fôlego real, Mira, estados e passivas, e cada duelo roda 300 vezes.

**Regras finais:**
- **Vigor** = (1,1 × ficha + 20) × fator(L) + 10. Pirococó: 40 no nível 1 e 129 no 50.
- **Sem amortecimento e sem "Firmeza":** os golpes valem por inteiro. A Firmeza (aguentar com 1 de Vigor) foi testada e **retirada a pedido do dono** em 21/11.
- **Chamusca:** cerca de 8% (1/12) do Vigor por rodada, mais −20% nos ataques (hoje 10% e −25%, ver COMBATE.md).
- **Tontura:** 30% de chance de se atrapalhar (hoje 25%, ver COMBATE.md). O golpe falha e, se for ofensivo, o usuário leva 50% do dano.
- **Choque** (Paralisia no banco): 20% de chance de perder a vez, sem gastar fôlego (hoje 25%, e −25% de Agilidade, ver COMBATE.md). Na captura valia S = 1,25; desde 24/12, qualquer estado ruim soma 10 pontos.
- **Ritmo:** 14 ticks por mensagem, e **clicar acelera** o turno ("▶▶ clique para acelerar").

**Resultado dos duelos simulados:**

| Duelo | Rodadas |
|---|---|
| Pirococó × Cocórion | 1,2 (vantagem de elemento: 91% acaba no 1º golpe) |
| Cocórion × Cocórvolt | 1,2 (idem) |
| Espelho Pirococó | 3,2 (53% × 47%) |
| Indomados (2 níveis abaixo) | 1,3 com vantagem de elemento; cerca de 2,5 sem |
| Tanque × ofensivo | 2,3 |
| Tanque × tanque | 8,3 |

**Golpe forte no espelho:** cerca de 53% do Vigor (2 acertos). Com vantagem de elemento (×2) o golpe forte passa de 100%: quem tem a vantagem e age primeiro vence num golpe, como no Pokémon. A resposta a isso é a troca de galeto. Com isso a Mira expõe a região no 1º acerto, e a Guarda (65% ou 110%) pesa em cada golpe.

**Observação para o dono:** o Cocórrego vence o Cocórion em 99% dos duelos. O Punho da Fortaleza usa a Defesa Física dele (135) como ataque, e o Cocórion é atacante físico. É o kit oficial; fica registrado como ponto de balanceamento de espécie.
