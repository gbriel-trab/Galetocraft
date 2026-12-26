# Povos da África, da Europa, das Américas e do Ártico, e a vila do amanhã

Pesquisa de 25/12/2026 para a Leva 5: nove povos e uma vila inventada, os mesmos oito assuntos em cada um, e a paleta de todos no fim. É o par de `povos_asia_oceania.md`: marcos, pratos e efeitos foram escolhidos para não repetir os de lá.

## Antes de ler

- **De onde vem.** Link é informação de fora. Nenhuma página abriu nesta sessão (UNESCO, Wikipédia, Met e os outros estão fora da rede permitida aqui): li só os trechos que a busca devolve, e onde ela não separou de qual página veio, eu digo. "(sem fonte)" é conhecimento geral meu, que a busca não confirmou: confira antes de virar texto do jogo. Blocos, tamanhos, cores e desenho das casas são sugestão minha.
- **Medidas, letras de perfil do telhado e as nove regras** são as da outra pesquisa ("Antes de ler", no começo dela) e valem aqui. O essencial: casa até 17 × 21, uma das quatro até 13 × 17; casas grandes 17 × 18 e 19 × 17; MARCO 21 × 19; terreiro e verdes 15 × 15; só 3 camadas para baixo (desça até 2). Bloco novo de rua (tábua, calcita) entra em `CHAO_DE_RUA`, de `montagem.py`.
- **Nomes.** O pedido desta pesquisa era 12 e 12; a frente dos povos precisa de 30 e 30. A linha "Reserva" traz candidatos a mais, **todos (sem fonte)**, para chegar lá: passe cada um por uma busca. Em nenhum povo entra nome de divindade, profeta, rei ou herói de história.
- **Dez corpos.** Cada tabela de gente rende os 10 que o dado pede: moça, mulher, velha, moço, homem e velho na roupa de trabalho; uma mulher e um homem na de festa; duas crianças. Chapéu só em cima de cabelo baixo: o volumoso atravessa. Tons de pele, com os nomes de `gente_roupas.py`: AREIA #E6BC94 (novo), CLARA #D8A27C, MORENA #BC8258, PARDA #A8683F, CANELA #8F5836, NEGRA #704529, RETINTA #5E3B25.
- **Prato.** Nenhum leva frango, peru, pato ou ovo: é um jogo de galetos. Sem álcool.

### Mais seis regras, só daqui

1. **O marco é obra de trabalho.** Nada de pirâmide, esfinge, obelisco, templo, igreja, cúpula em forma de cebola, totem, kiva, inuksuk, quadra de bola.
2. **Nenhuma letra antiga de enfeite:** hieróglifo, runa, glifo maia, letra grega ou cirílica. Sai errado, e a runa hoje tem uso político.
3. **Povo vivo se conta no presente.** Kassena, maias, quéchuas, pueblos e kalaallit estão aí. Nunca "civilização perdida".
4. **Desenho que tem dono não se copia:** corte de Tiébélé, bordado de uma comunidade maia, sol zia, Taos Pueblo. Invente um no mesmo jeito.
5. **Nada na cabeça que seja de chefe ou de cerimônia.** Cocar, máscara, coroa e tatuagem de rosto ficam fora; arma, escudo, elmo e arpão também.
6. **Todos os tons de pele em toda vila**, e aqui a história ajuda: a arte egípcia mostra muitos tons ([Coia, Brown University](https://archaeology.brown.edu/sites/default/files/papers/Coia2026.pdf)), e 442 genomas da era viking mostram gente de várias origens ([Cambridge](https://www.cam.ac.uk/research/news/worlds-largest-ever-dna-sequencing-of-viking-skeletons-reveals-they-werent-all-scandinavian)).

### Blocos que resolvem, e armadilhas

| Para imitar | Bloco | Cuidado |
|---|---|---|
| Barro liso e tijolo cru | `packed_mud` #8F6B50, `mud_bricks` #8B6950 | São quase da mesma cor: separe os dois com faixa clara, ou a casa vira uma mancha só |
| Palha velha | `mud_brick_stairs` 3, `spruce_stairs` 2, `oak_stairs` 1 | Palha nova: `bamboo_mosaic_stairs` |
| Triângulo pintado | Bandeira de parede com desenho de triângulos | Barro cozido (`*_terracotta`) não tem escada: na parede só sai xadrez e dente de 1 bloco |
| Telhado de grama | `grass_block`, `moss_block`, beira de `rooted_dirt` | Bloco opaco em cima mata a grama |
| Gelo de escorregar | `packed_ice` #8EB4FB | `ice` derrete perto de lâmpada |
| Água em terra de neve | Fonte e poço com telhadinho e `lantern` do lado | Água a céu aberto, com luz de bloco menor que 10, congela da beira para dentro em `grove`, `ice_spikes` e todo bioma `snowy_` |
| Painel de sol | `daylight_detector[inverted=true]` #767D88 | Solta sinal de redstone e faz conta a cada segundo: até uns 40 por vila, longe de porta, trilho e `copper_bulb` |
| Cobre | `waxed_cut_copper` e `waxed_copper_grate` | `waxed_copper_block` volta a ser lingote: alguém leva |
| Robô | Um corpo de gente a mais, pintado de lata | `copper_golem_statue`, até a encerada, vira o bicho do Minecraft: basta raspar com machado (`WeatheringCopperGolemStatueBlock`) |
| Moita com frutinha | `bush` | `sweet_berry_bush` e `cactus` machucam quem passa, morador e galeto |
- **Falta no ateliê:** telhado oval (casa maia, igual ao fale comprido da outra pesquisa), casco de barco grande (nórdicos, e a canoa de Samoa da outra pesquisa, a partir da de `praia.py`) e ponte com barriga (Andes). Parede redonda, cúpula, cone, arco, pátio, pórtico e escadaria já estão no pedido da frente D. `renda` (`colonia.py`), `arrimo` (`serra.py`), `fachada` e `toldo` (`sertao.py`) e `forno` (`kit.py`) servem como estão.

## 1. Egito antigo (vila de artesãos e roceiros do Nilo)
Recorte: Império Novo, uns 3.300 anos atrás, no jeito de Deir el-Medina e de Amarna. Gente comum: sem faraó, sem tumba.

### 1.1 Arquitetura
- Casas em fila na rua, com 4 ou 5 cômodos um atrás do outro: entrada, sala, dois quartinhos, cozinha meio aberta no fundo, porão, escada para o telhado, onde se dormia. Base de pedra, chão de terra ([World History](https://www.worldhistory.org/Deir_el-Medina/), [Deir el-Medina](https://en.wikipedia.org/wiki/Deir_el-Medina)). Em Amarna, uns 5 × 10 m ([Amarna](https://en.wikipedia.org/wiki/Workmen%27s_Village,_Amarna)).
- Sobrado de cidade: há maquete antiga de dois andares, com telhado usado e janela gradeada ([maquete de calcário](https://artsandculture.google.com/asset/limestone-model-of-a-town-house/7AF3nETILFrrAg)).
- Silo de tijolo cru em cilindro, cone ou cúpula ([estudo do CNRS](https://halshs.archives-ouvertes.fr/hal-04544285v1/file/09_The%20Egyptian%20mud-brick%20silo.%20Technical%20and%20functional%20analysis%20of%20a%20grain%20storage%20device.pdf)); há maquete de celeiro com gente medindo grão ([Met](https://metmuseum.org/toah/works-of-art/20.3.11)).
- Horta regada com picota, a vara comprida de contrapeso e balde ([Shadoof](https://en.wikipedia.org/wiki/Shadoof)), pintada no jardim de Ipuy ([Nile Scribes](https://nilescribes.org/2021/05/01/ancient-egyptian-gardens/)). Parede caiada, porta vermelha e pega-vento: (sem fonte).

| Parte | Blocos |
|---|---|
| Parede | `packed_mud` 4, `mud_bricks` 1; sobrado caiado `calcite` 4, `white_terracotta` 1; faixa pintada na altura do peito |
| Telhado | Reto: `mud_brick_slab`, mureta `mud_brick_wall`, pontas de viga `stripped_jungle_log`; sombra de esteira `bamboo_mosaic_slab` sobre `bamboo_fence` |
| Janela e porta | Janela alta e pequena de `acacia_trapdoor` (grade só de pé, nunca cruzada); `acacia_door`, `mangrove_door` |
| Piso e base | `packed_mud` 3, `smooth_sandstone` 1; esteira `bamboo_mosaic`; base `cut_sandstone`, `cobblestone` |
| Cerca e luz | `mud_brick_wall`; horta `bamboo_fence`; `lantern`, lamparina `candle` |
| Rua e praça | `packed_mud` 3, `smooth_sandstone` 1, `coarse_dirt` 1; aro `cut_sandstone`; toldo de pano de uma casa à outra |
| Plantas | Palmeira, `sugar_cane` (papiro), `lily_pad`, `blue_orchid`, `vine` em pérgola, `wheat` |
- **4 cores** (faixa / porta / pano): `white_terracotta` / `acacia_door` / branco; `yellow_terracotta` / `mangrove_door` / amarelo; `light_blue_terracotta` / `acacia_door` / azul; `orange_terracotta` / `jungle_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa de artesão | 9 × 20 × 8 | Estreita e funda, cinco cômodos em fila; oficina na sala da frente; cozinha sem teto no fundo, com forno redondo; terraço com esteira de dormir |
| Casa da tecelã | 13 × 17 × 8 | Dois cômodos largos, tear deitado no pátio, varal de linho branco |
| Casa do jardim | 15 × 19 × 9 | Tanque retangular com `lily_pad` na frente, canteiros em quadrados, pérgola de uva, picota |
| Sobrado de terraço | 13 × 18 × 13 | Dois andares, loja embaixo, terraço com toldo listrado e jarros |
- **MARCO: os silos e a picota.** Três silos em forma de colmeia (9, 7 e 7 de largura; 16, 13 e 11 de altura) de `packed_mud` com topo claro, rampa em volta e, do lado, uma picota gigante de `stripped_jungle_log` com a ponta a 20 de altura. De longe: três ovos de barro e uma vara cortando o céu.
- **Praça e água:** tanque com degraus e marcas na pedra, como o nilômetro, que media a cheia do rio ([Nilometer](https://en.wikipedia.org/wiki/Nilometer)). **Porteira:** dois muros grossos e uma trave com esteira enrolada, sem cara de portal de templo.
- **Resto:** celeiro com mesa de quem conta o grão (17 × 18); três casas de artesão em fila (19 × 17); cura na casa das ervas; terreiro com chocadeira de barro (ver 1.7); verdes: palmeiral com canal e horta em quadrados.
### 1.2 Bioma
`desert` (hoje do sertão; a outra pesquisa quer a Pérsia ali: os três dividem). `areia: true` no dado.

### 1.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Saiote de linho cru até o joelho ou túnica curta, faixa na cintura, sandália de junco | Túnica branca plissada, faixa de franja, colar largo de contas |
| Mulher | Vestido reto de alças largas, linho cru, lenço no cabelo | Vestido branco plissado, xale fino, colar azul, vermelho e amarelo |
| Velho, velha | Túnica solta, cabelo branco curto, cesto ou bengala | O mesmo com manto e contas |
| Criança | Saiote ou túnica curta, trança comum | Túnica limpa, pulseira de contas |
- Peças: [World History](https://www.worldhistory.org/article/1037/fashion--dress-in-ancient-egypt/), [Clothing in ancient Egypt](https://en.wikipedia.org/wiki/Clothing_in_ancient_Egypt). Quase tudo branco: a cor fica nas contas, em 1 pixel cada. Olho com risco preto em homem e mulher (sem fonte). Cabelo crespo ou ondulado, curto, ou em trancinhas. **Pele:** MORENA, PARDA, CANELA, NEGRA, RETINTA.
- **Não usar:** pano listrado de faraó, coroa, cobra na testa, barba postiça, cetro, olho de Hórus, ankh, escaravelho, múmia, máscara de bicho; a trança de um lado só, ligada ao deus menino ([British Museum](https://www.britishmuseum.org/blog/wigs-and-hairstyles-ancient-egypt) mostra o penteado).

### 1.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Padeira | `quitutes` | Pão chato, bolo de junça, tâmara |
| Oleiro | `olaria` | Jarro, tigela, lamparina |
| Carpinteira | `ferraria` | Banco, baú, cabo de ferramenta, picota |
| Tecelã de linho | `armarinho` | Linho branco, esteira, corda |
| Fazedor de contas | `garimpo` | Conta de faiança azul, colar, espelho |
| Escriba de aluguel | `cordel` | Carta ditada, papiro, mapa do rio |
| Perfumista | `raizes` | Óleo de flor, mel, erva |
| Barqueira | `bodega` | Peixe seco, sal, cebola, rede |
- Ofícios em [PBS](https://www.pbs.org/empires/egypt/newkingdom/workers.html) e [Australian Museum](https://australian.museum/learn/cultures/international-collection/ancient-egyptian/artisans-of-ancient-egypt/). **Comidas** ([World History](https://www.worldhistory.org/article/2494/food--drink-in-ancient-egypt/)): pão chato (disco dourado com furinhos); bolo de junça com mel (triângulo marrom, fio amarelo); tâmaras (três ovais marrons); figo (roxo, aberto, miolo rosa); peixe assado com cebola (peixe e rodela branca); caldo de lentilha (tigela laranja).
- **Galetos no serviço:** Axococó (Rega) mexe a picota; Salambrasa (Fogo) cuida do forno; Taturico (Mina) cava barro para tijolo; Libelocó (Carga) leva grão ao silo.

### 1.5 Nomes e "oi"
- Mulher: Merit, Iyneferti, Naunakhte, Khanub, Henshene, Nefret, Henut, Rennefer, Ruiu, Hatnefer, Hunero, Wabet
- Homem: Kha, Sennedjem, Nakht, Ipuy, Menna, Baki, Nebnefer, Kaha, Huy, Hay, Ankhu, Senbi
- Com fonte: Kha e Merit ([TT8](https://en.wikipedia.org/wiki/TT8)), Sennedjem e Iyneferti ([Sennedjem](https://en.wikipedia.org/wiki/Sennedjem)), Naunakhte, que deixou [testamento](https://en.wikipedia.org/wiki/Will_of_Naunakhte), e as filhas Khanub e Henshene, Rennefer, Ruiu e Baki ([família no Met](https://metmuseum.org/art/collection/search/591184)), Hatnefer ([Met](https://www.metmuseum.org/essays/the-housemistress-in-new-kingdom-egypt-hatnefer)), Menna ([TT69](https://en.wikipedia.org/wiki/TT69)), os mestres de obra Kaha e Nebnefer (da busca que traz [Paneb](https://en.wikipedia.org/wiki/Paneb) e a lista de Davies), Nefret, Henut e Nakht ([Behind the Name](https://www.behindthename.com/names/usage/ancient-egyptian)), Ipuy (o do jardim). Os outros, (sem fonte). Fora todo nome com deus dentro (Ra, Amon, Mut, Hátor, Ptah, Ísis, Hórus, Meret).
- Reserva, de várias épocas: mulher Tawy, Tjepu, Nebet, Itet, Tanefert, Baket, Iy, Katebet, Takabuti, Asru, Sennuwy, Hetepet, Maia, Peseshet, Senebtisi, Ipi, Nebetta, Senen; homem Kasa, Penbuy, Qen, Irynefer, Khawy, Ineni, Djar, Nefer, Ani, Roy, Tjay, Neferrenpet, Kheruef, Benia, Pairi, Nebseny, Kenna, Nebi. O livro para conferir é o "Who's Who at Deir el-Medina", de Davies.
- **"Em hotep!"** (em RRÓ-tep): "em paz"; [hotep](https://en.wikipedia.org/wiki/Hotep) é paz, e também oferenda. Mais comprido, "Ii-wy em hotep" (i-UI em RRÓ-tep), "bem-vindo, em paz": achei só no site de uma religião de hoje que revive o Egito ([Kemet](https://kemet.org/taxonomy/term/126)), e não numa gramática. Trate como reconstrução. As vogais são convenção: a escrita antiga não marcava.
### 1.6 Música, brincadeira e festa
Harpa, alaúde e flauta dupla ([música de banquete](https://encyclopedia.com/humanities/culture-magazines/banquet-music-during-new-kingdom)). Cabo de guerra, pula-sela e malabarismo com bola ([World History](https://www.worldhistory.org/article/1036/games-sports--recreation-in-ancient-egypt/), [Nile Scribes](https://nilescribes.org/2022/03/10/how-kids-had-fun-in-ancient-egypt/)). Festa (inventada): a Chegada da Água, quando se abrem os canais e ganha quem encher o jarro primeiro. Fora: sistro e senet, que têm ligação com culto e tumba.
### 1.7 Galo
Um artesão rabiscou num caco de pedra um galo de peito estufado, quando galinha era raridade no Egito, e assim ficou até uns 50 a.C. ([British Museum](https://www.britishmuseum.org/collection/object/Y_EA68539)): naquela vila o galeto é a novidade que veio de longe, e todo mundo para e olha. O forno egípcio de chocar ovos também é antigo, uns 4 séculos a.C. ([egg oven](https://en.wikipedia.org/wiki/Egyptian_egg_oven), [Atlas Obscura](https://www.atlasobscura.com/articles/egypt-egg-ovens); as datas das fontes não casam bem): o terreiro tem uma chocadeira de barro, com cúpula e furinho de luz.
### 1.8 Três erros
1. Reduzir o Egito a pirâmide, múmia e faraó. A vila real tinha roupa no varal, recado escrito em caco e a primeira greve registrada, porque o grão do salário atrasou ([greve de Deir el-Medina](https://en.wikipedia.org/wiki/Deir_el-Medina_strikes)). Dá um pedido do quadro: "leve o grão que faltou".
2. Todo mundo da mesma cor, seja qual for. A arte da época mostra muitos tons (regra 6).
3. Hieróglifo de mentira na parede e "foram escravos que fizeram as pirâmides" (sem fonte): nenhum dos dois entra.

## 2. África Ocidental: o povo kassena (as casas pintadas)
Recorte: os kassena dos dois lados da fronteira de Burkina Faso com Gana (Tiébélé, Navrongo, Paga), hoje. Escolhi um povo só, em vez de um "africano" misturado: é o das casas pintadas, e as mulheres são as donas da arte. Djenné e Axante ficam na reserva, no fim da seção.

### 2.1 Arquitetura
- A corte de Tiébélé é patrimônio da UNESCO desde 2024. Os homens constroem, as mulheres pintam e guardam o saber, e o conjunto tem casas, depósitos, celeiros e **galinheiros em forma de cone** ([decisão](https://whc.unesco.org/en/decisions/8600), [ficha](https://whc.unesco.org/fr/list/1713/)).
- Três formas: em oito (dinia), retangular (mangolo) e redonda ([Bradt](https://www.bradtguides.com/kassena-architecture/), [Field Study of the World](https://fieldstudyoftheworld.com/painted-earth-architecture-of-the-kassena-people/)). **A forma diz quem mora:** velhos, viúvas e crianças na de oito, casal novo na retangular, moço solteiro na redonda ([Earth Architecture](https://eartharchitecture.org/?p=2385); as fontes brigam em detalhe).
- Muro em volta de tudo, e teto reto onde se seca milhete e se dorme ([Google Arts](https://artsandculture.google.com/asset/kassena-domestic-compound/DAHw9wHRB1dhog)).
- A pintura chama-se dora: vermelho de laterita, branco de caulim, preto de grafite ou basalto, polida com pedra e fechada com caldo de vagem de néré, em mutirão, todo ano perto de maio, antes da chuva ([Sidwaya](https://www.sidwaya.info/peinture-murale-kassena-le-dora-une-prouesse-artistique-feminine-a-lepreuve-du-temps/), [Afrik](https://www.afrik.com/burkina-faso-tiebele-l-art-a-fleur-de-murs)).

| Parte | Blocos |
|---|---|
| Parede | `packed_mud` 4, `mud_bricks` 1, um pouco mais grossa no pé; quina e topo com `mud_brick_slab` |
| Pintura | Em faixas de 1 bloco: `red_terracotta` embaixo, xadrez e dentes de `black_terracotta` e `white_terracotta` no meio, `brown_terracotta` no alto; um triângulo grande em bandeira de parede |
| Telhado | Reto: `mud_brick_slab` sobre `stripped_acacia_log`, mureta `mud_brick_wall`. Chapéu de palha: `mud_brick_stairs` 3, `oak_stairs` 2 |
| Porta | Baixa (2 de altura), com soleira; `acacia_door`, `mangrove_door`; quase sem janela |
| Piso e base | `packed_mud`, `mud_bricks`; pé de parede `granite` |
| Cerca e luz | Muro redondo `packed_mud` com capa `mud_brick_slab`; `lantern`; fogo de chão `campfire` |
| Rua e praça | Sem calçada: `packed_mud` 3, `coarse_dirt` 2; aro `red_terracotta`; casas em roda, e não em fila |
| Plantas | Uma acácia grande de sombra, `tall_dry_grass`, `bush`, `wheat` (milhete), `pumpkin` (cabaça) |
- **4 cores** (faixa / porta / pano): `red_terracotta` / `acacia_door` / branco; `black_terracotta` / `mangrove_door` / azul; `white_terracotta` / `acacia_door` / vermelho; `brown_terracotta` / `jungle_door` / amarelo.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa em oito | 13 × 17 × 7 | Dois redondos colados, entrada baixa, sala e cozinha com pedra de moer, terraço de mureta; a mais pintada de todas |
| Casa reta | 13 × 16 × 6 | Um cômodo comprido, escada por fora, terraço com milhete secando |
| Casa redonda | 11 × 13 × 10 | Um cômodo, faixa pintada, chapéu de palha |
| Pátio de família | 17 × 21 × 9 | Três casinhas e dois celeiros em roda, muro baixo ligando tudo, árvore, fogo e galinheiro de cone no meio |
- **MARCO: o celeiro pintado.** Cilindro de 11 de largura sobre pés de pedra, 24 de altura, três faixas pintadas, porta só no alto com `ladder`, chapéu de palha de 15. Metade da pintura está nova e a outra em obra, com andaime e potes de tinta: é a marca `lida_obra` da vila.
- **Praça e água:** árvore grande com bancos de tronco; poço de borda pintada, `decorated_pot` e cuia. **Porteira:** dois pilares redondos pintados e muro baixo.
- **Resto:** fila de celeiros (17 × 18); duas casas retas de terraço emendado (19 × 17); cura na casa do karité; terreiro com três galinheiros de cone; verdes: roça de milhete e pomar de karité.
### 2.2 Bioma
`windswept_savanna` (sem vila hoje) e `savanna` (hoje do sertão).

### 2.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Camisa de algodão sem manga, calça curta larga, chapéu de palha de aba | Bata curta e rodada de tiras listradas (fugu), gorro mole |
| Mulher | Blusa lisa, pano enrolado na cintura, lenço, mão suja de tinta | Blusa e pano do mesmo listrado, brinco, colar de contas |
| Velho, velha | Bata comprida lisa, chapéu de palha, bengala | Bata listrada com mais tiras |
| Criança | Camiseta com calção ou pano curto | Pano de listra miúda |
- O fugu é de tiras tecidas à mão, de homem e de mulher ([Ghana Culture](https://ghanaculture.gov.gh/?p=17493), [Ghanaian smock](https://en.wikipedia.org/wiki/Ghanaian_smock)); do lado de Burkina, o faso dan fani, algodão listrado ([Ethical Fashion Initiative](https://ethicalfashioninitiative.org/faso-danfani/)). Não achei roupa só kassena: estas são da região. **Estampa:** listras em pé de 1 e 2 pixels, branco, índigo e preto. **Cabelo:** crespo curto, trança rente, lenço. **Pele:** CANELA, NEGRA e RETINTA, com todos os tons entre elas.
- **Não usar:** amuleto na bata (é a de guerreiro), máscara de madeira, marca no rosto, saia de palha, osso, lança.

### 2.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Pintora de casas | `garimpo` | Laterita, caulim, grafite, pedra de polir |
| Oleira | `olaria` | Pote, tigela, cuia pintada |
| Tecelão de tiras | `armarinho` | Pano listrado, fugu, fio de algodão |
| Trançadora | `bodega` | Cesto, chapéu, esteira, corda ([cestos do norte de Gana](https://www.graphic.com.gh/features/features/basket-weaving-ancient-business-in-upper-east-region.html)) |
| Cozinheira | `quitutes` | Tô, bolinho de feijão, dégué |
| Plantador de milhete | `racao` | Milhete, sorgo, amendoim, ração |
| Dona do karité | `raizes` | Manteiga de karité, folha de baobá, néré |
| Flautista que conta história | `cordel` | Flauta, história, notícia |
- **Comidas** ([cozinha de Burkina Faso](https://en.wikipedia.org/wiki/Burkinabe_cuisine)): tô com quiabo (bolo branco liso, molho verde); bolinho de feijão (três bolas douradas); molho de amendoim com arroz (tigela laranja); inhame frito (palitos claros); dégué (copo branco com grãos); bissap (copo vermelho-escuro). Sem dolo, a cerveja de sorgo.
- **Galetos no serviço:** Castorocó (Obra) sobe parede com o mutirão; Faíscocó (Fogo) queima os potes; Taturico (Mina) cava a terra vermelha; Espinhocó (Plantio) cuida do milhete.

### 2.5 Nomes e "oi"
- Mulher: Kadoa, Kachana, Kayè, Poko, Hado, Tani, Talata, Lariba, Lamisi, Azumi, Asibi, Lahari
- Homem: Agao, Anao, Raogo, Arzuma, Larba, Sibiri, Lamoussa, Adongo, Bukari, Seydou, Hamidou, Lassané
- **Só cinco são kassena com fonte:** Agao, Anao, Kadoa e Kachana (estudo de Awedoba, citado [aqui](https://ugspace.ug.edu.gh/server/api/core/bitstreams/b395e91b-f035-4186-867f-51560884d0de/content), que diz também que nome kassena não marca homem ou mulher) e Kayè, de uma mestra da pintura ([Sidwaya](https://www.sidwaya.info/cour-royale-de-tiebele-kaye-tintama-la-gardienne-de-la-tradition-et-du-dora/)). Os outros são de povos vizinhos: nomes de dia da semana ([dagomba](https://en.wikipedia.org/wiki/Naming_customs_of_the_Dagomba_people), [mossi](https://www.encyclopedia.com/humanities/encyclopedias-almanacs-transcripts-and-maps/mossi)) e nomes comuns em Burkina (sem fonte).
- **Armadilhas:** a lista kassena do [Behind the Name](https://www.behindthename.com/submit/names/usage/kassena) tem nomes que lembram caçadores de escravos (Kagwala, Gwalajori, Badigwala, Afagache). E a sílaba "We" é o nome do Criador (Webedouh, Wepouli) ([Kassena](https://en.wikipedia.org/wiki/Kassena)).
- Reserva, de Burkina em geral: mulher Zalissa, Rasmata, Alima, Bibata, Fati, Salamata, Zenabo, Safi, Maimouna, Abiba, Rokia, Sanata, Assétou, Nafissatou, Ramata, Kadi, Fanta, Djeneba; homem Ousmane, Rasmané, Abdou, Ali, Dramane, Oumarou, Moumouni, Tasséré, Madi, Kassoum, Sidiki, Siaka, Lamine, Bila, Tiga, Nobila, Kouka, Pousga.
- **"De zaanem!"** (dê za-NEM, leitura minha): "bem-vindo", em kasem. "De N zezenga" é "bom dia" ([guia de frases](https://en.wikivoyage.org/wiki/Kasem_phrasebook)).
### 2.6 Música, brincadeira e festa
Flautas tocadas de três em três (wua), tambores de cabaça (gulu), danças jongo e nagila ([glossário de Koetting, Brown](https://library.brown.edu/cds/koetting/glossary.html)). Brincadeira: oware, tabuleiro de duas fileiras de seis covas com sementes ([Oware](https://en.wikipedia.org/wiki/Oware)). Festa: o mutirão da pintura, em que uma pinta, outra pole e quem passa ganha pincel. Fora: o festival Fao, que é agradecimento aos deuses.
### 2.7 Galo
O galinheiro de cone está no dossiê da UNESCO: o terreiro já nasce certo. E entre os desenhos das paredes há a asa do gavião: um guia de Tiébélé explica que ela chama todos a proteger os pintinhos ([Sidwaya](https://www.sidwaya.info/peinture-murale-kassena-le-dora-une-prouesse-artistique-feminine-a-lepreuve-du-temps/)). No jogo, a asa pintada em cima do terreiro quer dizer "olho no céu". Pegada de galinha também se pinta, mas um texto de viagem (provavelmente o do [Daily Geek Show](https://dailygeekshow.com/tiebele-peintures-murales/); a busca não separou) liga a galinha às oferendas: use a pegada dos nossos galetos.
### 2.8 Três erros
1. Tratar casa de barro como pobreza. É técnica, com receita de tinta, dona e calendário.
2. Copiar a corte de Tiébélé, que tem túmulos e lugares sagrados ([Royal Court](https://en.wikipedia.org/wiki/Royal_Court_of_Ti%C3%A9b%C3%A9l%C3%A9)), ou os bichos dela: a tartaruga é totem da família real. Alguns desenhos são chamado aos antepassados. Fique na geometria e na cuia: sem flecha (casa de guerreiro), estrela, lua, cobra ou crocodilo.
3. "Tribo africana" genérica: leão, tambor, máscara e deserto juntos.

**Reserva.** Djenné, no Mali: sobrados de adobe com fachada em degraus e paus à mostra ([Djenné](https://en.wikipedia.org/wiki/Djenn%C3%A9)), só as casas, nunca a mesquita; "I ni ce" é olá em bambara ([Omniglot](https://omniglot.com/language/phrases/bambara.htm)). Axante: casa de pátio fechado (fihankra), mas as que restam são santuários ([Google Arts](https://artsandculture.google.com/story/OQXhXNTXlxt6BA)): mais difícil de fazer sem ofender.

## 3. Nórdicos da era viking (roça, porto e barco de carga)
Recorte: séculos 9 e 10, na costa da Noruega, na Dinamarca e na Islândia. Gente que planta, tece, pesca e troca. Sem guerra, sem deus, sem saque.

### 3.1 Arquitetura
- Casa comprida, com fogo no meio do chão de ponta a ponta; a reconstruída em Fyrkat tem 28,5 m ([Google Arts](https://artsandculture.google.com/asset/longhouse-reconstruction-at-fyrkat-based-on-archaeological-excavations-and-informed-by-viking-longhouse-tradition-viking-age-ring-fortresses/zwHyxL0rooFzRw), [The History of Art](https://www.thehistoryofart.org/architecture/traditions/viking/)).
- Casa de cidade, em Ribe: 17 × 5,25 m, parede de vara trançada e barro ([casas de Ribe](https://www.ribevikingecenter.dk/en/explore/ripa-townhouses)). Rua de tábua, porque o chão virava lama ([Ribe, ano 825](https://www.ribevikingecenter.dk/en/explore/ripa-town)). Cada lote tinha casa, oficina e horta.
- Casa de turfa na Islândia: base de pedra, armação de madeira, parede e teto de torrão com grama viva ([Icelandic turf house](https://en.wikipedia.org/wiki/Icelandic_turf_house), [Hurstwic](https://hurstwic.org/history/articles/daily_living/text/Turf_Houses.htm)).
- Barco de carga (Skuldelev 1): 15,84 × 4,8 m, vela de uns 90 m², 6 a 8 pessoas ([Museu dos Barcos Viking](https://vikingeskibsmuseet.dk/en/visit-the-museum/exhibitions/the-five-viking-ships/skuldelev-1)). Cabe no lote do marco em tamanho real.

| Parte | Blocos |
|---|---|
| Parede | Tábua em pé: `spruce_planks` 3, `dark_oak_planks` 1, quina `stripped_spruce_log`; cidade: miolo de cogumelo entre postes `stripped_oak_log`; turfa: `rooted_dirt` 2, `moss_block` 1 sobre `cobblestone` |
| Telhado | Tabuinha: `spruce_stairs` 4, `dark_oak_stairs` 2, íngreme; grama: `grass_block` com `short_grass`; cumeeira `dark_oak_slab` |
| Janela e porta | Quase sem janela (`spruce_trapdoor` pequeno); `dark_oak_door`, com barra entalhada colorida em volta |
| Piso e base | `packed_mud`; fogo comprido de `campfire` e `cobblestone`; bancos de `spruce_slab` nos dois lados; base `cobblestone`, `stone` |
| Cerca e luz | `spruce_fence`, muro `cobblestone_wall`; `lantern`, `campfire` |
| Rua e praça | Passarela: `spruce_planks` 3, `dark_oak_planks` 1, beira `gravel`; aro `cobblestone`; roda `packed_mud` |
| Plantas | Abeto e bétula, `fern`, `bush`, `short_grass`; roça de `wheat` (cevada), `carrots`, `beetroots` |
- **4 cores** (faixa / porta / pano): `red_terracotta` / `dark_oak_door` / vermelho; `yellow_terracotta` / `spruce_door` / amarelo; `light_blue_terracotta` / `dark_oak_door` / azul; `green_terracotta` / `spruce_door` / verde. Eles gostavam de cor viva ([The Collector](https://www.thecollector.com/what-did-the-vikings-look-like)).

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa comprida | 13 × 21 × 11 | Parede com um pouco de barriga, telhado quase até o chão, fogo comprido, cama e banco dos dois lados, tear em pé |
| Casa-oficina da cidade | 11 × 17 × 9 | Loja na frente, para a rua de tábua, quarto atrás, hortinha no fundo |
| Casa de turfa | 13 × 16 × 8 | Uma casa e um anexo, frente de madeira, teto de grama que encosta no morro dos lados |
| Despensa sobre pedras | 11 × 13 × 11 | Casinha alta sobre quatro pedras chatas, para rato não subir; escada solta; lenha embaixo (sem fonte) |
- **MARCO: o barco em obra.** Casco de 19 × 7 na carreira: metade pronta, de `spruce_planks` e `dark_oak_stairs`, metade ainda em costelas de `stripped_spruce_log`, com andaime e guindaste de corda (`lida_obra`, `lida_carga`). Proa e popa altas, de ponta enrolada; mastro de 22 com a vela quadrada de listras, `red_wool` e `white_wool`, levantada para provar. A canoa de Samoa, da outra pesquisa, está pronta e tem dois cascos: assim ninguém confunde. Sem escudo na borda e sem cabeça de dragão: é barco de mercador. (`lightning_rod` no mastro, não: chama raio para uma vila de madeira.)
- **Praça e água:** poço de tábua com tampa e balde; cocho de tronco. **Porteira:** dois postes de ponta enrolada, com lanterna e galo de telhado.
- **Resto:** armazém do porto com rede, barril e fardo de lã (17 × 18); duas casas de cidade com horta no meio (19 × 17); cura na casa do banho quente; terreiro com abrigo de turfa; verdes: cevada e horta de repolho.
### 3.2 Bioma
`taiga` e `old_growth_pine_taiga` (hoje da colônia), `stony_shore` (da praia) e `grove` (sem vila hoje).

### 3.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Túnica de lã até a coxa, calça, cinto, gorro ou capuz, bota baixa | Túnica azul ou vermelha de barra tecida, capa presa por um broche num ombro só |
| Mulher | Vestido comprido de linho, avental de lã de alças, lenço | Vestido de alças com dois broches ovais e um fio de contas coloridas entre eles |
| Velho, velha | Manto cinza com capuz, bengala | Manto de barra tecida, broche |
| Criança | Túnica curta, calça, gorro | Túnica de cor viva, cinto tecido |
- Peças do [Museu Nacional da Dinamarca](https://en.natmus.dk/historical-knowledge/denmark/prehistoric-period-until-1050-ad/the-viking-age/the-people/clothes-and-jewellery). **Estampa:** barra de losango ou zigue-zague de 2 pixels. **Cabelo:** castanho, preto, louro e ruivo, penteado, com trança; barba curta e penteada. **Pele:** AREIA, CLARA e MORENA, e gente dos portos de longe em todos os tons (regra 6).
- **Não usar:** chifre, elmo, escudo, machado de guerra, malha, runa, martelo de Thor, valknut, corvo, caveira, pele de urso como capa.

### 3.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Fazedor de pentes | `barbearia` | Pente, sabão, corte de barba |
| Ferreira | `ferraria` | Prego, tesoura, chave, faca de cozinha |
| Tecelã de vela | `armarinho` | Lã, fita tecida, pano de vela |
| Vidreiro de contas | `garimpo` | Conta de vidro, âmbar, broche |
| Construtora de barco | `bodega` | Corda, remo, rede, prego de casco |
| Cozinheiro do porto | `quitutes` | Pão chato, arenque, mingau |
| Abelheira | `raizes` | Mel, cera, zimbro, angélica |
| Contador de sagas | `cordel` | História, notícia de outro porto, jogo de tabuleiro |
- Os ofícios das primeiras cidades aparecem em [ASNC, Cambridge](https://asncvikingage.com/town). **Comidas** ([Sea Museum](https://www.sea.museum/article/what-the-vikings-really-ate), [National Geographic](https://www.nationalgeographic.com/history/article/eat-like-viking-food-cooking-diet-fare)): mingau com mel e fruta (tigela bege, três bagas); pão chato de cevada (disco com furo no meio); arenque (dois peixes prateados no espeto); salmão na tábua (posta rosa); queijo fresco com amora (tigela branca); pão de centeio com manteiga (fatia escura, quadrado amarelo).
- **Galetos no serviço:** Castorocó (Obra) prega o casco; Carangocó (Pesca) puxa a rede; Vagaló (Energia) segura as lanternas na noite comprida; Salambrasa (Fogo) cuida do fogo do meio.

### 3.5 Nomes e "oi"
- Mulher: Aud, Dagny, Gro, Halldis, Helga, Jorunn, Ragna, Rannveig, Sigrid, Solveig, Steinunn, Oddny
- Homem: Arne, Ari, Bjorn, Egil, Einar, Gunnar, Hallvard, Ivar, Ketil, Leif, Orm, Ulf
- O livro da colonização da Islândia cita mais de 3.500 pessoas ([Landnámabók](https://en.wikipedia.org/wiki/Landn%C3%A1mab%C3%B3k)), e quase todos os nomes de homem mais comuns das sagas ainda se usam lá ([Tomasson](https://ans-names.pitt.edu/ans/article/download/804/803/1610)). Com fonte: Arne, Bjorn, Ivar, Leif e Ulf ([Life in Norway](https://www.lifeinnorway.net/viking-names/)), Gro e Sigrid ([Danishnet](https://danishnet.com/vikings/names-men-women)) e Aud, a colonizadora mais conhecida ([Aud](https://en.wikipedia.org/wiki/Aud_the_Deep-Minded_(Ketilsd%C3%B3ttir))); os outros, (sem fonte). Fora Thor-, Frey-, Ing-, Ás- e Guð-, que levam nome de deus (até Toke vem de Thor: [Museu Nacional da Dinamarca](https://en.natmus.dk/historical-knowledge/denmark/prehistoric-period-until-1050-ad/the-viking-age/the-people/names/)), e Ragnar, Harald, Olaf, Knut, Sigurd (reis e heróis).
- Reserva: mulher Alfhild, Arnora, Arnbjorg, Bera, Dalla, Finna, Gyda, Hallbera, Hallgerd, Hallveig, Hrefna, Jodis, Kolfinna, Ragnhild, Steinvor, Ulfhild, Valgerd, Vigdis; homem Audun, Bard, Bersi, Brand, Eyvind, Finn, Geir, Hall, Hauk, Kol, Odd, Ottar, Runolf, Skuli, Stein, Steinar, Ogmund, Vermund.
- **"Velkomin!"** (VÉL-co-min; para um homem só, "Velkominn"): "bem-vindo", em islandês, a língua viva mais perto da antiga; "Góðan dag" (GÔU-than dag) é "bom dia" ([Omniglot](https://omniglot.com/language/phrases/icelandic.php)). **Armadilha:** "Heil og sæl", tentadora num viking, foi a saudação do partido nazista norueguês ([Heil og sæl](https://en.wikipedia.org/wiki/Heil_og_s%C3%A6l)). Não use.
### 3.6 Música, brincadeira e festa
Flauta de pã de madeira do século 10, achada em York, e flauta de osso de ave ([York Archaeology](https://research.yorkarchaeology.co.uk/historic-pastimes-musical-instruments/)). Jogos de tabuleiro (hnefatafl e trilha), boneco e barquinho de madeira ([Museu Nacional da Dinamarca](https://en.natmus.dk/historical-knowledge/denmark/prehistoric-period-until-1050-ad/the-viking-age/the-people/games-and-entertainment/)), patins de osso. Festa (inventada): a Chegada do Barco, com corrida de patins no gelo e sopa para a vila toda. Fora: sacrifício, hidromel, barco em chamas.
### 3.7 Galo
A galinha dos colonos da Islândia vive lá até hoje, em todas as cores e desenhos ([Icelandic chicken](https://en.wikipedia.org/wiki/Icelandic_chicken), [Slow Food](https://www.fondazioneslowfood.com/en/slow-food-presidia/settlers-icelandic-hen/)): "aqui não há duas penas iguais" é a frase da vila. O galo de telhado gira no alto do mastro. Fora: Gullinkambi, o galo do Valhalla.
### 3.8 Três erros
1. Capacete com chifre: é figurino de ópera de 1876 ([Horned helmet](https://en.wikipedia.org/wiki/Horned_helmet), [History](https://www.history.com/news/did-vikings-really-wear-horned-helmets)).
2. Guerreiro louro, sujo e bravo. A maioria era de roça (sem fonte), pente era objeto de todo dia (sem fonte), e o DNA mostra mistura e muito cabelo castanho ([estudo](https://pubmed.ncbi.nlm.nih.gov/32939067/)).
3. Runa, martelo e valknut de enfeite: são de religião, e grupos de ódio usam hoje (sem fonte).

## 4. Grécia antiga (casa de cidade, oficina e mercado)
Recorte: gente comum de Olinto e de Atenas, séculos 5 e 4 a.C. Sem templo, sem deus, sem soldado.

### 4.1 Arquitetura
- Casa de Olinto: uns 17 × 17 m, pátio dentro, varanda coberta (pastas) de um lado dele, sala de receber de 4,4 × 4,5 m com chão de mosaico ([Casa das Muitas Cores, MIT](https://web.mit.edu/21h.405/www/olynthos/homc.html), [Olynthos Project](https://sites.lsa.umich.edu/olynthos-project/olynthian-houses/)). É quase o tamanho do nosso lote. Tijolo cru rebocado sobre base de pedra e telha de barro: (sem fonte).
- **Tinha cor.** Estátua e prédio eram pintados, e não brancos ([NPR](https://www.npr.org/2022/07/12/1109995973/we-know-greek-statues-werent-white-now-you-can-see-them-in-color), [Smithsonian](https://www.smithsonianmag.com/smart-news/see-the-vibrant-long-overlooked-colors-of-classical-sculptures-180980321/)).
- Oficina e casa juntas: a do sapateiro Simão, com tachas de sandália no chão, foi achada na beira da praça de Atenas ([Simon](https://en.wikipedia.org/wiki/Simon_the_Shoemaker)); oleiros e marmoristas tinham bairro próprio ([FHW](https://www.fhw.gr/chronos/05/en/society/craft_workshops.html)).

| Parte | Blocos |
|---|---|
| Parede | Reboco `calcite` 3, `white_terracotta` 1; barra pintada de 2 de altura (`red_terracotta` ou `yellow_terracotta`); base `stone_bricks`, `andesite` |
| Telhado | Telha: `brick_stairs` 4, `granite_stairs` 1, pouco inclinado, com beiral; cumeeira `brick_slab` |
| Coluna | Varanda: `stripped_oak_log`; pórtico da praça: `quartz_pillar` com pé `red_terracotta` e risco azul no alto |
| Janela e porta | Alta e pequena, `oak_trapdoor`; `oak_door`, `dark_oak_door`, pintadas |
| Piso | Mosaico de seixo: `cobblestone`, `calcite`, `deepslate_tiles` em quadrados e ondas; quartos `packed_mud` |
| Cerca e luz | Muro `calcite` com capa `brick_slab`; horta `oak_fence`; `lantern`, lamparina `candle` |
| Rua e praça | `smooth_sandstone` 2, `gravel` 2, `packed_mud` 1; aro `stone_bricks`; roda `smooth_sandstone` |
| Plantas | Oliveira (`oak_log` torto, `azalea_leaves`), parreira de `vine`, cipreste fino de `spruce_leaves`, `allium`, `oxeye_daisy` |
- **4 cores** (faixa / porta / pano): `red_terracotta` / `oak_door` / vermelho; `yellow_terracotta` / `dark_oak_door` / amarelo; `light_blue_terracotta` / `oak_door` / azul; `brown_terracotta` / `spruce_door` / branco.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa de pátio | 17 × 17 × 9 | Pátio com cisterna no meio, varanda de quatro colunas, sala de receber com sofás na parede e mosaico, tear no andar de cima |
| Casa-loja | 13 × 17 × 10 | Duas portas na rua: a da loja e a da casa; andar de cima de madeira |
| Casa do oleiro | 13 × 18 × 9 | Forno redondo no pátio, vasos secando em fila, telheiro |
| Casa do azeite | 13 × 16 × 9 | Barra azul, prensa com `grindstone` e barril, jarros grandes, redes na parede |
- **MARCO: a Torre do Tempo**, tirada da Torre dos Ventos de Atenas: oito lados, uns 13,5 m, relógio de sol em cada face, relógio de água dentro e catavento de bronze em cima ([World History](https://www.worldhistory.org/article/1044/tower-of-the-winds), [Tower of the Winds](https://en.wikipedia.org/wiki/Tower_of_the_Winds)). Ela é mais nova que o recorte. No jogo: 11 de largura, 20 de altura, telhado de cone, faixa pintada onde a original tem os deuses do vento, e o **galo de telhado** no lugar do catavento. O relógio gigante do Rajastão, da outra pesquisa, já diz a hora: aqui o galo aponta **o tempo que vem** (sol, chuva ou trovoada).
- **Praça e água:** casa de fonte com três bicas e jarros (sem fonte). **Porteira:** dois postes pintados e uma trave com parreira, sem estátua.
- **Resto:** pórtico comprido com lojas (19 × 17) e mercado coberto (17 × 18); cura na casa da parteira; terreiro debaixo de uma oliveira; verdes: olival e horta com parreira (uva é fruta e suco).
### 4.2 Bioma
`stony_shore` (hoje da praia), `windswept_hills` (da serra) e `flower_forest` (da fazenda).

### 4.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Túnica curta presa só no ombro esquerdo (exômide), cinto, gorro de feltro | Túnica de barra colorida e manto jogado no ombro; na estrada, chapéu de aba larga (pétaso) |
| Mulher | Vestido de lã preso nos dois ombros (peplo), cinto, touca de pano | Túnica de linho plissada, manto de cor, faixa no cabelo; às vezes chapéu de aba reta e copa em ponta |
| Velho, velha | Manto comprido liso, bengala | Manto amarelo ou vermelho-escuro, barba branca |
| Criança | Túnica curta | Túnica com barra, bola ou ioiô na mão |
- Peças e cor viva no [Met](https://www.metmuseum.org/essays/ancient-greek-dress). **Estampa:** grega (o caminho quadrado) de 2 pixels, onda, ovinho. **Cabelo:** castanho, preto ou louro, cacheado, preso baixo com faixa. **Pele:** AREIA, CLARA, MORENA, PARDA, e gente do Egito e da Núbia, que Atenas era porto.
- **Não usar:** armadura, lança, coroa de louro, folha de parreira, lençol branco, toga (é de Roma), estátua de deus, cobra no cabelo.

### 4.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Oleiro | `olaria` | Jarro, taça, lamparina, bichinho de barro |
| Azeiteira | `bodega` | Azeite, azeitona, mel, figo seco |
| Sapateira | `ferraria` | Sandália, bota, correia, tacha |
| Peixeiro | `quitutes` | Peixe na brasa, broa, queijo |
| Tecelã | `armarinho` | Pano tingido, faixa, fuso |
| Marmorista | `garimpo` | Peso, pedra de moer, reloginho de sol |
| Barbeiro | `barbearia` | Corte, óleo perfumado, pente |
| Professora de adivinhas | `cordel` | História, rolo, adivinha |
- **Comidas** ([cozinha grega antiga](https://en.wikipedia.org/wiki/Ancient_Greek_cuisine)): broa de cevada (bolinho bege); azeitonas (três, verdes e pretas); figo aberto; queijo de cabra com mel (cunha branca, fio dourado); peixe com orégano; barrinha de gergelim com mel (retângulo dourado com pontinhos).
- **Galetos no serviço:** Libelocó (Rega) enche os jarros; Mariposocó (Plantio) cuida da oliveira; Quartzaló (Mina) corta mármore; Carangocó (Pesca) traz a rede. Sirenocó, que nasceu dessas histórias, aparece de visita.

### 4.5 Nomes e "oi"
- Mulher: Myrrhine, Nikarete, Archippe, Lysimache, Kleo, Philippe, Aristomache, Philoumene, Hedeia, Hegeso, Phanostrate, Mnesarete
- Homem: Philon, Kallias, Nikias, Sostratos, Lysias, Straton, Timon, Ariston, Glaukon, Simon, Xenon, Damon
- Os nove primeiros de mulher e os quatro primeiros de homem estão entre os mais comuns da Ática, na contagem do léxico de Oxford repassada pelo Behind the Name ([moças](https://www.behindthename.com/bb/fact/11520), [moços](https://www.behindthename.com/bb/fact/11512)); Hegeso está numa [estela famosa](https://en.wikipedia.org/wiki/Grave_Stele_of_Hegeso), e Phanostrate era parteira, com estela dela ([tese de Sheffield](https://etheses.whiterose.ac.uk/id/eprint/23455/1/Sawtell%2C%20Carrie%20%282018%29%20Non-Citizen%20Commemoration%20in%20Fifth%20and%20Fourth%20Century%20BC%20Attica.%20PhD%20thesis%2C%20University%20of%20Sheffield.pdf) ou outra da mesma busca): é a dona certa para a casa de cura. Os outros, (sem fonte). O campeão era Dionysios, "de Dioniso": nome com deus dentro era comum, e fica fora, como Demetrios, Apollonios e Eirene.
- Reserva: mulher Theano, Korinna, Myrto, Phile, Glykera, Kallistrate, Chrysis, Timarete, Plathane, Nikomache, Nikostrate, Aristonike, Malthake, Pamphile, Melitta, Lysilla, Eukoline, Timo; homem Leon, Kriton, Lykon, Menon, Mikion, Nikon, Phaidon, Phanias, Sosias, Sosibios, Theron, Kleon, Konon, Euphron, Aristion, Moschion, Philistos, Eukrates.
- **"Khaîre!"** (KHÁI-re), para muitos **"Khaírete!"**: "alegre-se" ([Suda](https://cs.uky.edu/~raphael/sol/sol-entries/chi/162), [Wiktionary](https://en.wiktionary.org/wiki/χαίρετε)). Vinha até pintado em taça ([Museu Carlos](https://collections.carlos.emory.edu/objects/23879/blackfigure-little-master-cup-inscribed-on-either-side-cha)). Serve para chegar e para ir embora.
### 4.6 Música, brincadeira e festa
Lira, cítara e aulo, as duas flautas tocadas juntas ([Met](https://www.metmuseum.org/essays/music-in-ancient-greece)). Efedrismo: quem perde leva o outro de cavalinho; pião; ioiô de disco, com uns 2.500 anos ([Google Arts](https://artsandculture.google.com/story/GwUhghZPSDq9pg), [Greek Reporter](https://greekreporter.com/2026/07/22/the-ancient-greek-boy-and-his-yo-yo/)). Festa (inventada): a Primeira Azeitona, com corrida de revezamento pela vila. Fora: festa de deus, banquete com vinho, ossinho de adivinhar.
### 4.7 Galo
A cidade de Himera, na Sicília, cunhava moeda com um galo andando, uns 500 anos a.C. ([Museu de Cleveland](https://www.clevelandart.org/art/1917.989.a), [Numista](https://en.numista.com/168844)): o galo de perfil dentro de um círculo vira o desenho dos jarros, das portas e dos pesos da vila.
### 4.8 Três erros
1. Tudo branco. O mármore branco é o que sobrou depois que a tinta caiu.
2. Templo em toda esquina e gente de lençol. A vila é barro, telha, pátio, tear e azeite.
3. Grego = soldado de Esparta ou deus do Olimpo; e misturar com Roma (toga, arena, arco).

## 5. Europa do leste (a izbá entalhada do norte)
Recorte: aldeias de madeira do norte da Rússia e da Carélia (Kizhi e Zaonejie), século 19. **Não é** a casa ucraniana (khata), de barro caiado e palha ([khata](https://en.wikipedia.org/wiki/Ukrainian_khata)), que merece vila própria. Sem igreja, sem cúpula, sem estrela, sem bandeira. No jogo, a vila se chama "das Bétulas", sem país.

### 5.1 Arquitetura
- Tora encaixada, quase sem prego; fogão que ocupa até um quarto do chão, com cama em cima ([Izba](https://en.wikipedia.org/wiki/Izba), [Russian Life](https://russianlife.com/magazine/mar-apr-2002/the-magical-izba/)).
- Casa, depósito e curral debaixo de um telhado só. A dos Oshevnev, de 1876: bichos embaixo, família em cima, rampa de tora até o palheiro ([Museu de Kizhi](https://site.kizhi.karelia.ru/journey/html/zao/oshevnevo_en.html), [as casas de Kizhi](https://www.rbth.com/articles/2012/07/14/the_log_houses_of_kizhi_karelias_treasured_legacy_16351)).
- Moldura de janela entalhada (nalichnik): tapa a fresta entre a tora, que assenta com o tempo, e a janela. Em relevo ou vazada como renda; a cor é gosto do dono, sem código ([Gateway to Russia](https://gw2ru.com/arts/72909-russian-window-decoration-nalichniki), [Calvert Journal](https://www.calvertjournal.com/articles/show/11565/nalichniki-traditional-russian-windows)).
- Telhado sem prego: paus finos de abeto com a raiz em gancho seguram a calha, e chamam-se **"galinhas"** (kuritsy); no alto, um tronco oco termina em cabeça de cavalo ou de **ave** ([Booksite](https://booksite.ru/enciklopedia/house/4.htm), [Izba](https://en.wikipedia.org/wiki/Izba)).

| Parte | Blocos |
|---|---|
| Parede | Tora deitada: `stripped_spruce_log` 3, `spruce_log` 1, com as pontas cruzadas saindo na quina; empena de `birch_planks` |
| Telhado | `spruce_stairs` 4, `dark_oak_stairs` 1, bem íngreme; tábua de ponta em renda (`renda`, de `colonia.py`); cumeeira `stripped_spruce_log` com cabeça de galo |
| Janela | `glass_pane` com moldura de alçapões abertos (`pale_oak_trapdoor`, `birch_trapdoor`, `warped_trapdoor`) e `birch_stairs` em cima |
| Porta | `spruce_door`; varandinha com escada coberta de lado |
| Fogão | `calcite` 2, `bricks` 1, boca de `smoker`, cama em cima com tapete |
| Piso e base | `spruce_planks`; base `cobblestone`, `andesite` |
| Cerca e luz | `spruce_fence`; `lantern` |
| Rua e praça | Tábua: `spruce_planks` 2, `stripped_spruce_log` 1; beira `coarse_dirt`, `gravel`; aro `cobblestone` |
| Plantas | Bétula, `fern`, `brown_mushroom`, `red_mushroom`, `sunflower`, `beetroots`, `lily_of_the_valley` |
- **4 cores** (faixa da moldura / porta / pano): `pale_oak_planks` / `spruce_door` / branco; `light_blue_terracotta` / `birch_door` / azul; `green_terracotta` / `warped_door` / verde; `red_terracotta` / `mangrove_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Izbá do norte | 13 × 21 × 14 | Tudo debaixo de um telhado; rampa de tora no fundo para o palheiro; fogão no meio da sala |
| Izbá pequena | 11 × 15 × 11 | Três janelas de moldura na frente, varandinha, horta de repolho |
| Casa da varanda alta | 13 × 17 × 12 | Varanda de colunas no segundo andar, escada coberta |
| Sobrado do balcão | 15 × 19 × 16 | Balcão entalhado na empena, molduras de quatro cores, casa de chá embaixo |
- **MARCO: a montanha de gelo**, avó da montanha-russa: escorregador de madeira e gelo, de 21 a 24 m, para gente de toda idade, no fim do inverno ([história](https://en.wikipedia.org/wiki/History_of_the_roller_coaster), [Gateway to Russia](https://www.gw2ru.com/history/3422-russian-mountains-roller-coaster)). No jogo: torre de `spruce_log` de 22, mirante entalhado, escada atrás e pista de `packed_ice` em dois lances, com trenó de `spruce_trapdoor`. Dá para descer de verdade, sozinho ou com galeto.
- **Praça e água:** poço de tora com telhadinho e manivela; mesa comprida com samovar. **Porteira:** portão largo de madeira com telhado entalhado.
- **Resto:** celeiro sobre tocos (17 × 18); duas izbás de parede-meia (19 × 17); cura na casa de banho a vapor, com ramo de bétula; verdes: bosque de bétula com cogumelo e repolhal. No terreiro, o galinheiro fica em cima de dois tocos com raiz e **parece ter pés de galinha**: é o jeito real de guardar farinha longe do chão e a casa do conto (sem fonte), e é a casa do Cabacocó.
### 5.2 Bioma
`old_growth_birch_forest` (sem vila hoje), `birch_forest` (da fazenda), `snowy_taiga` (da colônia).

### 5.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Camisa de linho por fora da calça, cinto tecido, sapato de casca trançada ou bota | Camisa de gola de lado, vermelha ou branca bordada, colete, bota alta, boné |
| Mulher | Camisa branca de manga larga, sarafan azul liso, avental, lenço | Sarafan vermelho ou de chita, camisa bordada, contas, lenço florido |
| Velho, velha | Casaco comprido de lã, gorro de feltro, bota de feltro | Xale florido grande |
| Criança | Camisa comprida com cinto | O mesmo em chita, fita na trança |
- Peças: [Met](https://www.metmuseum.org/art/collection/search/157136), [Sarafan](https://en.wikipedia.org/wiki/Sarafan), [Museu de Kizhi, em russo](https://kizhi.karelia.ru:8080/media/info/files/attached/1807/m.guseva-traditsionnyij_kostyum_zaonezhya.pdf), [sapato de casca](https://crees.ku.edu/birch); criança, lenço e gorro (sem fonte). **Estampa:** bordado vermelho em branco, com galo, losango e flor de 5 pixels. **Cabelo:** louro, castanho, ruivo ou preto; moça de trança única. **Pele:** AREIA, CLARA, MORENA, PARDA.
- **Não usar:** farda, gorro de pelo com estrela, foice e martelo, urso, garrafa, ícone, cruz na empena.

### 5.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Ferreiro | `ferraria` | Fechadura, maçaneta, dobradiça ([forjas do norte](https://kenozero.ru/en/o-parke/kulturnoe-nasledie/arkhitektura-kenozerya/promyshlennaya-arkhitektura/test-arkhitektura-2/)) |
| Trançadora de bétula | `bodega` | Caixa e cesto de casca, corda, vela |
| Bordadeira | `armarinho` | Toalha bordada, lenço, fita |
| Oleira de brinquedo | `olaria` | Apito de barro em forma de galo, vaso |
| Padeiro de pryanik | `quitutes` | Pão de mel, pirojok, panqueca |
| Dona do samovar | `botequim` | Chá, geleia, suco de frutinha |
| Catador de cogumelo | `raizes` | Cogumelo seco, mel, ramo de bétula |
| Vendedora de gravura | `cordel` | Gravura colorida, conto, cartilha |
- **Comidas** ([Google Arts](https://artsandculture.google.com/story/5gVhH-huQztGkg)): pryanik (pão de mel marrom com desenho carimbado); pirojok (pastel assado dourado); kacha (tigela marrom, quadradinho de manteiga); shchi (sopa de repolho, verde-clara); panquecas empilhadas com mel; petushok, o **galinho de açúcar no palito**, vermelho e transparente ([Mel](https://mel.fm/zhizn/retsepty/1826470-kak-prigotovit-petushka-na-palochke-doma-i-nemnogo-istorii-legendarnogo-deserta)).
- **Galetos no serviço:** Castorocó (Lenha) corta a tora; Cabacocó (Obra) mora no terreiro e carrega a parede inteira; Salambrasa (Fogo) dorme do lado do fogão; Espinhocó (Plantio), o ouriço, cuida da horta. Renacocó é a visita, como o pássaro de fogo dos contos.

### 5.5 Nomes e "oi"
- Mulher: Praskovya, Matryona, Pelageya, Avdotya, Marfa, Nastasya, Darya, Ulyana, Akulina, Fyokla, Agafya, Klavdiya
- Homem: Yefim, Prokhor, Kuzma, Stepan, Yegor, Gordey, Trofim, Savely, Nikita, Timofey, Ignat, Arkhip
- Com fonte: Pelageya, Avdotya e Nastasya, de Anastasiya ([Doukhobor](https://doukhobor.org/guidenames/)); Praskovya e Klavdiya ([Moscow Times](https://www.themoscowtimes.com/2015/01/26/tsarist-era-russian-names-making-a-comeback-a43242)); Darya e Fyokla, nomes de roça, Gordey e Arkhip (textos populares em russo que a busca juntou). Os nomes vinham do calendário da igreja, iguais para todos. Fora Ilya, Vasilisa e Yemelyan (profeta e heróis de conto).
- Reserva: mulher Varvara, Stepanida, Aksinya, Ustinya, Tatyana, Natalya, Anisya, Arina, Glafira, Domna, Lukerya, Malanya, Fedosya, Anfisa, Zinaida, Lidiya, Yefrosinya, Nadezhda; homem Potap, Terenty, Prokop, Pakhom, Gerasim, Anton, Fyodor, Semyon, Grigory, Vasily, Rodion, Nazar, Kirill, Demyan, Yermolay, Maksim, Anisim, Afanasy.
- **"Dobro pojalovat!"** (da-BRÓ pa-JÁ-la-vat): "seja bem-vindo"; "Zdravstvuite!" (ZDRÁST-vui-tie): olá, e no fundo "tenha saúde" ([Omniglot](https://omniglot.com/language/phrases/russian.php)).
### 5.6 Música, brincadeira e festa
Balalaica, de três cordas, citada desde 1688 ([Balalaika](https://en.wikipedia.org/wiki/Balalaika)). Gorodki: derrubar montinhos de pau com um bastão ([Gorodki](https://en.wikipedia.org/wiki/Gorodki)); lapta, de bola e taco ([Lapta](https://en.wikipedia.org/wiki/Lapta_%28game%29)). Festa: o Fim do Inverno, com panqueca, trenó e montanha de gelo, tirado da Maslenitsa sem a parte religiosa e sem queimar boneco.
### 5.7 Galo
É o povo com mais galo desta lista. O telhado de pé por causa das "galinhas" é uma fala pronta para o Castorocó. Mais: galo na ponta da cumeeira; galo pintado de Gorodets, com rosa e folha ([Gorodets](https://en.wikipedia.org/wiki/Gorodets_painting)); apito de barro de Dymkovo ([história](https://weekend.rambler.ru/items/50436567-istoriya-sozdaniya-dymkovskoy-igrushki/)); e o galinho de açúcar.
### 5.8 Três erros
1. Igreja de cúpula colorida, ícone, urso e garrafa: o cartão-postal, e não a aldeia.
2. Chamar de "russo" tudo o que fica no leste. Carélia, Ucrânia, Belarus e Polônia têm casa, roupa e língua próprias, e há guerra hoje: nada de país no nome da vila.
3. Símbolo soviético ou militar em qualquer lugar.

## 6. Mesoamérica: os maias do Yucatán
Recorte: maias do Yucatán de hoje, com a praça e o arco de antes. **Por que maia, e não asteca:** são um povo vivo, com língua, casa e roupa em uso que dá para mostrar no dia a dia; a floresta casa com um bioma do jogo; e do asteca quase tudo o que chega aos jogos é guerra e templo. O Quetzalcocó tem nome da língua dos astecas (náuatle): diga que ele é "da Mesoamérica", e não "maia".

### 6.1 Arquitetura
- A casa (na): um cômodo só, pontas arredondadas, porta no meio, madeira amarrada com cipó, sem prego, parede de vara e barro, chão de calcário batido, telhado alto de palma ([Reed College](https://www.reed.edu/uxmal/galleries/Thumbnails/Labna/Labna-Huts.htm), [Yucatán Today](https://yucatantoday.com/en/the-traditional-maya-house)). Muro de pedra seca e estrada branca de calcário: (sem fonte).
- Arco de Labná: passagem para um grupo de casas, com duas casinhas de palha esculpidas em cima ([Labna](https://en.wikipedia.org/wiki/Labna), [Reed College](https://www.reed.edu/uxmal/galleries/Thumbnails/Labna/Labna-Arch.htm)). O arco de verdade tem máscara de deus: ela fica fora.
- Torre do palácio de Palenque: quatro andares, para vigiar ou olhar o céu; o palácio era casa e governo, e não templo ([EBSCO](https://www.ebsco.com/research-starters/anthropology/astronomical-observatory-palenque), [Simon Fraser](https://www.sfu.ca/archaeology-old/museum/laarch/tour/palenque/palenque2.html)).
- Os murais de Calakmul mostram uma feira: gente de chapéu de aba servindo mingau de milho ([Chiik Naab](https://en.wikipedia.org/wiki/Chiik_Naab_murals)).

| Parte | Blocos |
|---|---|
| Parede | Vara e barro: `packed_mud` 3, `stripped_jungle_log` 1 em pé; caiada: `calcite` 3, `white_terracotta` 1 |
| Telhado | Palma alta, que sobe 2 por passo: `mud_brick_stairs` 3, `oak_stairs` 2, `jungle_stairs` 1; cumeeira `mud_brick_slab` |
| Porta | Uma na frente e uma atrás, na mesma linha, para o vento passar; `jungle_door`; sem janela |
| Piso e base | `calcite`, `smooth_sandstone`; base arredondada `cobblestone`, `diorite` |
| Cerca e luz | Pedra seca: `cobblestone_wall` 2, `diorite_wall` 1, `mossy_cobblestone_wall` 1; `lantern`; fogo de três pedras |
| Rua e praça | Estrada branca: `calcite` 3, `smooth_sandstone` 1, `diorite` 1, um pouco mais alta que o mato; aro `mossy_cobblestone` |
| Plantas | `cocoa` em `jungle_log`, `pumpkin`, `melon`, `wheat` (milho), `vine`, `orange_tulip`, `red_tulip`, palmeira |
- **4 cores** (faixa / porta / pano): `white_terracotta` / `jungle_door` / branco; `yellow_terracotta` / `jungle_door` / amarelo; `light_blue_terracotta` / `acacia_door` / ciano; `red_terracotta` / `mangrove_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa e cozinha | 13 × 20 × 10 | Duas casas ovais, uma atrás da outra; quintal com poço e canteiro alto; rede de dormir |
| Casa da bordadeira | 13 × 16 × 10 | Uma casa oval e um alpendre com tear de cintura |
| Casa do abelheiro | 13 × 18 × 10 | Casa e telheiro com troncos deitados em pilha, cada um com uma tampa: as colmeias |
| Casa de pedra | 17 × 20 × 11 | Três salas caiadas em volta de um pátio, teto reto, banco comprido, faixa vermelha |
- **MARCO: o arco das duas casas**, tirado do de Labná. Arco em degraus de 21 de largura, 9 de fundo e 15 de altura, vão de 7 × 11 para passar por baixo, `calcite` com treliça de `smooth_sandstone` e faixa `red_terracotta`. Em cima, uma de cada lado, duas casinhas de palha de verdade, onde se sobe para olhar longe: 22 de altura no total. De noite, Vagaló acende as duas. Sem a máscara, sem pirâmide, sem escadaria de templo. (A torre de Palenque é a reserva: torre já há três nas duas pesquisas.)
- **Praça e água:** feira coberta de palma; poço natural raso, redondo, com `lily_pad` e borda de `mossy_cobblestone`. **Porteira:** muro de pedra seca dos dois lados e um telhadinho de palma no meio.
- **Resto:** paiol de milho (17 × 18); duas casas ovais no mesmo quintal (19 × 17); cura na casa das ervas; verdes: milpa (milho, feijão e abóbora juntos; na vida real ela leva oferenda ([estudo de 2024](https://www.redalyc.org/journal/7238/723879721002/723879721002.pdf)): mostre só a roça) e pomar de cacau.
### 6.2 Bioma
`jungle` e `sparse_jungle` (hoje do rio; a outra pesquisa quer o Sudeste Asiático na `jungle`: dividam).

### 6.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Camisa branca, calça de manta, avental de listra fina, sandália, chapéu de palma | Calça e camisa brancas de gola alta, chapéu claro, lenço vermelho no pescoço |
| Mulher | Hipil: vestido branco solto com flores bordadas na gola e na barra; coque | Terno: três peças brancas com bordado largo, xale, fita no cabelo |
| Velho, velha | O mesmo, com xale ou bengala | O mesmo, com chapéu novo ou xale de franja |
| Criança | Hipil curto; camisa branca e calção | Hipil de bordado colorido |
- Peças: [hipil, UNAM](https://www.gaceta.unam.mx/el-hipil/), [avental de cotim](https://www.mexicodesconocido.com.mx/delantal-de-cotin.html), [traje do Yucatán](https://culturacolectiva.com/historia/traje-tipico-de-yucatan-caracteristicas-historia-vestuario-de-hombre-y-mujer/). O bordado diz de que comunidade a pessoa é ([Huipil](https://en.wikipedia.org/wiki/Huipil)): **desenhe um nosso**, flor de 3 × 3 em vermelho, rosa, azul e verde. **Cabelo:** preto, liso, coque baixo ou trança. **Pele:** MORENA, PARDA, CANELA.
- **Não usar:** cocar, tanga, corpo pintado, máscara de onça, caveira, jade de rei, cena de sacrifício.

### 6.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Abelheiro | `raizes` | Mel de abelha sem ferrão, cera, erva |
| Bordadeira | `armarinho` | Hipil, lenço, fita |
| Trançador | `bodega` | Rede de dormir, chapéu de palma, corda |
| Cozinheira | `quitutes` | Tamal, tortilha, atole |
| Oleira | `olaria` | Ocarina, prato, vaso |
| Plantador da milpa | `racao` | Milho, feijão, abóbora, ração |
| Moleira de cacau | `botequim` | Chocolate quente, pozol, suco de chaya |
| Professora do céu | `cordel` | Mapa do céu, história, calendário da chuva |
- As abelhas sem ferrão (xunan kab) moram em tronco oco ([Mongabay](https://news.mongabay.com/2019/01/house-of-the-royal-lady-bee-maya-revive-native-bees-and-ancient-beekeeping/)); nada de `bee_nest`, que é de bicho do Minecraft. **Comidas** ([Yucatán Today](https://yucatantoday.com/en/blog/flavors-of-yucatan)): tamal (folha verde aberta, massa amarela); tortilhas (discos dourados); atole (cuia creme); pasta de semente de abóbora, sikil pak (tigela verde-clara; sem fonte); chocolate quente com espuma; suco de chaya (copo verde).
- **Galetos no serviço:** Mariposocó (Plantio) na milpa; Vagaló (Energia) nas casinhas do arco; Axococó (Cuidado) no poço; Taturico (Mina) no calcário. O Quetzalcocó é a Lenda: aqui ele só existe em história e em bordado.

### 6.5 Nomes e "oi"
- Mulher: Nicté, Sasil, Yatzil, Juanita, Mayra, Candelaria, Socorro, Fidencia, Paulina, Rosario, Feliciana, Margarita
- Homem: Yaxkin, Nahil, Kante, Kaknab, Fermín, Eleuterio, Marcelino, Valerio, Crescencio, Isidro, Wilberth, Santos
- Nicté é flor, Sasil é luz, Yatzil é "coisa amada" ([Trendencias, meninas](https://www.trendencias.com/familia-maternidad-y-ninos/nombres-mayas-nina-significado)); Yaxkin, "sol nascente", Kante, árvore, Kaknab, mar ([meninos](https://www.trendencias.com/familia-maternidad-y-ninos/nombres-mayas-nino-significado)). São listas de nome de bebê, fonte fraca. Juanita e Mayra são de bordadeiras de hoje ([Por Esto](https://www.poresto.com/yucatan/2026/4/14/con-sus-manos-crea-obras-valuadas-en-25-mil-pesos-juanita-may-mantiene-vivo-el-bordado-de-punta-de-cruz.html), [Diario de Yucatán](https://www.yucatan.com.mx/merida/2025/07/21/de-hoctun-a-peru-el-arte-del-punto-de-cruz-vive-en-las-manos-de-mayra-chi.html)); os outros, (sem fonte). Na vida real muita gente maia tem primeiro nome em espanhol, e o maia no sobrenome (sem fonte): por isso a mistura. Desde 2023 o Yucatán registra nascimento em maia ([El Universal](https://www.eluniversal.com.mx/estados/historico-entregan-las-primeras-actas-de-nacimiento-en-lengua-maya-en-yucatan/)).
- Fora: Ixchel, Itzamná, Kinich, Chac, Hunab (deuses), **Itzel**, que está em toda lista de nome maia e pode ser uma forma de Ixchel ([Behind the Name](https://behindthename.com/names/usage/mayan)), Pakal e Canek (reis), Xóchitl e Citlali (náuatle).
- Reserva: mulher Leydi, Neidi, Landy, Gladys, Marcelina, Eusebia, Herculana, Dominga, Basilia, Teodora, Celia, Addy, Nelly, Genoveva, Isidra, Martina, Victoria, Elsy; homem Gaspar, Gonzalo, Anastasio, Bernardino, Edilberto, Elmer, Feliciano, Pascual, Primitivo, Severiano, Teodoro, Venancio, Timoteo, Rufino, Benigno, Emilio, Audomaro, Aurelio.
- **"Bix a beel?"** (BICH a BÊL): "como vai o seu caminho?", o "tudo bem?" de lá; responde-se "Ma'alob" (ma-a-LÔB), "bem". "Ma'alob k'iin" é "bom dia" ([Tulum Times](https://tulumtimes.com/how-do-i-say-hello-in-mayan-language), [Omniglot](https://omniglot.com/language/phrases/yucatec-maya.php)). A escrita muda de lugar para lugar.
### 6.6 Música, brincadeira e festa
Ocarina de barro feita em casa ([Penn Museum](https://www.penn.museum/sites/paintedmetaphors/music.php)); marimba, que provavelmente veio da África ([Marimba](https://en.wikipedia.org/wiki/Marimba)). Kimbomba, de rebater um pauzinho com outro, e tinjoroch, o disco que zune no barbante ([Yucatán Today](https://yucatantoday.com/en/blog/playing-maya-games/)). Festa (inventada): a Noite do Bordado, com feira, dança e lanterna. Fora: tambor tunkul (festa religiosa), jogo de bola, banho temazcal.
### 6.7 Ave
Pluma de quetzal valia muito, e conta-se que tiravam as compridas e soltavam a ave; a prova é fraca, mas a pena também se junta do chão, na muda ([ABC](https://abcbirds.org/birds/resplendent-quetzal/), [Scientific American](https://www.scientificamerican.com/blog/extinction-countdown/resplendent-quetzal/)). É a nossa pluma que cai: a vila junta as caídas e borda um estandarte no arco, nunca um cocar. Peru já se criava em terra maia há uns 2.000 anos ([El Mirador](https://pmc.ncbi.nlm.nih.gov/articles/PMC3414452)).
### 6.8 Três erros
1. "Os maias sumiram." Estão lá, falando maia, e o registro civil prova.
2. Misturar maia com asteca: pedra do sol, nome em náuatle, deus com pluma.
3. Pirâmide, sacrifício, fim do mundo, extraterrestre.

## 7. Andes: os quéchuas da serra de Cusco
Recorte: comunidades quéchuas de hoje, com terraço, água na pedra e ponte de corda que vêm de antes dos espanhóis. Sem rei inca, sem ouro, sem lhama (bicho do Minecraft).

### 7.1 Arquitetura
- Kancha: muro alto com um portão só e casas de um cômodo em volta do pátio, como em Ollantaytambo ([Inca kancha](https://en.wikipedia.org/wiki/Inca_kancha)); porta em trapézio, viga e palha ([World History](https://www.worldhistory.org/Inca_Architecture)).
- Q'eswachaka: ponte de capim trançado de 28 × 1,2 m; quatro comunidades a refazem em junho, em três dias, e as duas turmas se encontram no meio ([UNESCO](https://ich.unesco.org/en/RL/knowledge-skills-and-rituals-related-to-the-annual-renewal-of-the-qeswachaka-bridge-00594), [Queshuachaca](https://en.wikipedia.org/wiki/Queshuachaca)). Mulheres e meninas trançam a corda ([Smithsonian](https://festival.si.edu/2015/peru/traditional-knowledge/qeswachaka-bridge/smithsonian)). Torre de pedra de cada lado ([Discover](https://www.discovermagazine.com/perus-incan-rope-bridges-are-hanging-by-a-thread-42752)).
- Celeiro (qollqa): redondo para milho, retangular para batata seca, em fila na encosta, com entrada de vento embaixo e saída no teto ([Qullqa](https://en.wikipedia.org/wiki/Qullqa)). Moray: terraços em roda, com uns 30 m de fundo ([Moray](https://en.wikipedia.org/wiki/Moray_%28Inca_ruin%29)).

| Parte | Blocos |
|---|---|
| Parede | Pedra até 3 de altura: `cobblestone` 3, `andesite` 2, `stone_bricks` 1; adobe em cima: `packed_mud` 3, `mud_bricks` 2; parede que inclina um pouco para dentro |
| Telhado | Palha de ichu: `mud_brick_stairs` 3, `oak_stairs` 2, `bamboo_mosaic_stairs` 1, íngreme; cumeeira `mud_brick_slab` |
| Porta e nicho | Trapézio: duas `stone_brick_stairs` de cabeça para baixo no alto; `spruce_door`; nicho cego do mesmo jeito |
| Piso | `packed_mud`, `stone_bricks`, `gravel` |
| Cerca e luz | `cobblestone_wall` 2, `andesite_wall` 1; `lantern` |
| Rua e praça | Escada de pedra (`cobblestone_stairs`, `andesite`, `stone`) com canaleta de água de 1 bloco do lado; aro `stone_bricks` |
| Plantas | Terraços de `potatoes`, `wheat` (quinua), `beetroots`; `tall_dry_grass` (ichu), `red_tulip` (cantuta), `allium` |
- **4 cores** (faixa / porta / pano): `red_terracotta` / `spruce_door` / vermelho; `magenta_terracotta` / `oak_door` / magenta; `orange_terracotta` / `spruce_door` / laranja; `cyan_terracotta` / `warped_door` / ciano. A casa é cor de terra; quem brilha é o pano.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Pátio de família | 17 × 17 × 8 | Muro alto, portão em trapézio, três casinhas em volta, pedra de moer, varal de lã tingida |
| Casa de dois andares | 13 × 17 × 12 | Depósito embaixo, quarto em cima, escada de pedra por fora |
| Casa da tecelã | 13 × 15 × 8 | Alpendre com tear de cintura, tacho de tinta, novelos |
| Casa com celeiros | 13 × 19 × 9 | Casa na frente; atrás, dois celeiros redondos de chapéu de palha e batata secando na esteira |
- **MARCO: a ponte de corda.** Duas torres de pedra (5 × 5, 16 e 14 de altura) com portal em trapézio e, entre elas, uma ponte de 11 de vão que faz barriga: piso de `bamboo_mosaic_slab`, corrimão de `bamboo_fence`, laços de `iron_chain`. Panos compridos coloridos no alto das torres, para ver de longe. Escada por dentro; dá para atravessar. Embaixo passa o canal, e do lado gente trança a corda nova (`lida_obra`).
- **Praça e água:** fonte de pedra com três bicas e canaleta em volta (água nunca sai da peça). **Porteira:** portal de pedra em trapézio, com moldura dupla.
- **Resto:** fila de celeiros (17 × 18); duas casas com pátio no meio (19 × 17); cura na casa das ervas; terreiro em dois terraços; verdes: três terraços de batata de cores e jardim de cantuta.
### 7.2 Bioma
`stony_peaks` (sem vila hoje, íngreme: só sítio), `windswept_gravelly_hills` (a estepe já entra lá), `meadow` e `windswept_hills` (da serra).

### 7.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Calça preta até o joelho, camisa branca, colete, sandália, chullo (gorro de orelhas) | Poncho vermelho de listras, chullo de borlas, faixa tecida |
| Mulher | Saia rodada escura de barra bordada, casaquinho, manto (lliclla) preso na frente, com bebê ou batata nas costas, chapéu | Duas saias, casaquinho de botões, manto novo, chapéu raso de franja |
| Velho, velha | Poncho marrom, chapéu de feltro, bengala | Poncho de listras |
| Criança | Chullo, ponchinho; saia e mantinho | O mesmo em cor viva |
- Peças: [Smithsonian](https://www.smithsonianmag.com/travel/weaving-women-ausangate-peru-textiles-tradition-quechua-identity-180956468/), [Folklife](https://folklife.si.edu/magazine/quechua-women-weavers-peru), [traje de Cusco](https://theculturetrip.com/south-america/peru/articles/a-brief-history-of-traditional-cusco-dress). **Estampa:** listras largas e, no meio, faixa de losango ou escadinha de 3 pixels; vermelho, magenta, laranja, verde, turquesa. **Cabelo:** preto, liso, duas tranças compridas. **Pele:** MORENA, PARDA, CANELA.
- **Não usar:** coroa ou manto de Inca, disco de ouro, máscara de diabo, bastão de autoridade, flauta em toda mão.

### 7.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Tecelã | `armarinho` | Manto, faixa, novelo tingido |
| Mestre de ponte | `bodega` | Corda de capim, rede, cesto; ensina a ponte ao Castorocó |
| Plantadora de batata | `racao` | Batata de toda cor, quinua, ração |
| Canteiro | `garimpo` | Pedra cortada, pedra de moer, cristal |
| Oleira | `olaria` | Jarro, prato, apito |
| Cozinheiro | `quitutes` | Humita, sopa de quinua, batata assada |
| Erveira | `raizes` | Muña, camomila, pomada |
| Fazedor de charango | `cordel` | Quena, charango, história |
- **Comidas:** batatas assadas (uma roxa, uma amarela, uma rosa); chuño, a batata seca no gelo da noite (bolinhas pretas e brancas) ([Atlas Obscura](https://www.atlasobscura.com/foods/chunos-potatoes-feet)); sopa de quinua (tigela creme com pontinhos); humita (trouxinha de palha de milho); milho de grão grande com queijo (sem fonte); mingau de milho roxo (copo roxo; sem fonte). Quinua, oca e olluco em [Ethnobiology](https://link.springer.com/article/10.1186/s13002-024-00705-9).
- **Galetos no serviço:** Castorocó (Obra) na ponte; Quartzaló (Mina) na pedra; Libelocó (Rega) abre as canaletas; Espinhocó (Plantio) nos terraços.

### 7.5 Nomes e "oi"
- Mulher: Killari, Sami, Illari, Asiri, Urpi, Suyana, Sisa, Wayta, T'ika, Alejandrina, Justina, Nilda
- Homem: Wayra, Waman, Wayna, Rumi, Samin, Antay, Victoriano, Eleuterio, Timoteo, Mariano, Benito, Santos
- Killari é luar, Illari é amanhecer, Asiri é sorriso, Urpi é pomba, T'ika é flor; Wayra é vento, Waman é falcão, Rumi é pedra ([Behind the Name](https://behindthename.com/names/usage/quechua), [lista de usuários](https://behindthename.com/submit/names/usage/quechua), [Trendencias](https://www.trendencias.com/familia-maternidad-y-ninos/nombres-indigenas-para-ninas)). Nome em espanhol é comum: Victoriano, Eleuterio e Alejandrina são de gente que faz a ponte ([Smithsonian](https://festival.si.edu/2015/peru/traditional-knowledge/qeswachaka-bridge/smithsonian), [Arizapana](https://en.wikipedia.org/wiki/Victoriano_Arizapana)).
- Fora: Inti, Killa, Ch'aska (deuses), Tupaq, Qhapaq, Sinchi, Inka, Ayar (reis e mito), Mallki, que é árvore e também a múmia do antepassado (sem fonte).
- Reserva: mulher Hilda, Cipriana, Victoria, Gregoria, Benita, Lucía, Marcelina, Saturnina, Julia, Fortunata, Eulalia, Rufina, Aurelia, Paulina, Nieves, Yolanda, Flora, Juana; homem Fortunato, Nazario, Aquilino, Leonidas, Gregorio, Cirilo, Wilber, Hipólito, Mario, Pascual, Teodoro, Julián, Anselmo, Damián, Felipe, Hilario, Lucio, Víctor.
- **"Allillanchu?"** (a-lhi-LHAN-tchu): "você está bem?"; responde-se "Allillanmi" ([Quechua Tinkuy](https://quechuatinkuy.coerll.utexas.edu/en/yachana-4)). "Rimaykullayki" (ri-mai-cu-LHAI-qui) é um "olá" cheio de respeito ([Omniglot](https://omniglot.com/language/phrases/quechua.php)).
### 7.6 Música, brincadeira e festa
Siku, a flauta de tubos, quena e charango, que nasceu depois da chegada dos espanhóis ([Andean music](https://en.wikipedia.org/wiki/Andean_music)). Pião de fieira ([Trompo](https://en.wikipedia.org/wiki/Trompo)). Festa: o Dia da Ponte: trançar, puxar, encontrar no meio e atravessar dançando. A de verdade tem oferenda: mostre só o trabalho e a alegria.
### 7.7 Ave
O tunki, galo-da-serra andino, é a ave nacional do Peru: laranja-vivo, com crista em leque ([Andean cock-of-the-rock](https://en.wikipedia.org/wiki/Andean_cock-of-the-rock), [ABC](https://abcbirds.org/birds/andean-cock-of-the-rock/)). A tecelã põe o tunki de 7 pixels na faixa e jura que ele é primo dos galetos.
### 7.8 Três erros
1. "Os incas sumiram." O quéchua é língua viva, e a ponte continua sendo feita todo ano.
2. A bandeira de quadradinhos ou de arco-íris como "bandeira inca": é moderna ([Wiphala](https://en.wikipedia.org/wiki/Wiphala)). Não use nenhuma.
3. Sagrado como enfeite: relógio de sol de Machu Picchu, oferenda à Pachamama, touro de telhado, que é proteção.

## 8. Povos Pueblo (casa de adobe em degraus)
**Dá para fazer com respeito? Dá, com três condições, e por último na fila.**
1. **Nenhum lugar real.** O site oficial de Taos Pueblo exige aprovação antes, e taxa, até para representação feita por artista ([Taos Pueblo](https://taospueblo.com/visiting-taos-pueblo/)). A casa daqui é inventada, torta de propósito, e não imita Taos, Acoma nem outro pueblo.
2. **Só vida de todo dia:** parede, forno, roça, pote, cobertor. Nada de kiva, katsina, dança, máscara, sol zia, nome ou palavra indígena, porque ninguém de lá conferiu.
3. **Nome neutro:** "Vila de Adobe" no jogo; nos créditos, "inspirada na arquitetura dos povos pueblo". Antes de publicar com nome de povo, alguém de um pueblo olha (há [guia de como escrever](https://indianpueblo.org/wp-content/uploads/Pueblo-Native-American-Etiquette-Writing-Guide.pdf) do centro cultural deles). Sem isso, solte só as casas, ou pule este povo.

Exemplos: um jogo que se chamaria "Kachina" foi criticado por usar o sagrado hopi e virou "Donut County" ([história](https://en.wikipedia.org/wiki/Donut_County)). "Never Alone" foi feito com umas três dúzias de pessoas nativas do Alasca, e deu certo ([Cultural Survival](https://www.culturalsurvival.org/publications/cultural-survival-quarterly/making-never-alone-kisima-innitchuna-celebrating-people)).

### 8.1 Arquitetura
- Adobe em degraus, até cinco andares, parede que afina de 70 para 35 cm, reboco de lama refeito todo ano, numa cerimônia da aldeia, cada casa com sua porta ([UNESCO](https://whc.unesco.org/en/list/492/), [serviço de parques dos EUA](https://www.nps.gov/articles/000/taos-pueblo-world-heritage-site.htm)). Vigas de tronco saem da parede.
- O forno redondo (horno) veio com os espanhóis e ficou ([NPS](https://www.nps.gov/petr/planyourvisit/hornos.htm)).

| Parte | Blocos |
|---|---|
| Parede | `packed_mud` 5, `mud_bricks` 1, com quina macia de `mud_brick_slab`; um remendo mais claro em cada casa |
| Telhado | Terraço `mud_brick_slab`, mureta `mud_brick_wall`; pontas de viga `stripped_spruce_log` para fora |
| Janela e porta | Moldura `white_terracotta`; `spruce_door`, `oak_trapdoor`; `ladder` de um terraço para o outro |
| Piso, base e forno | `packed_mud`, `smooth_red_sandstone`; base `cobblestone`, `granite`; forno de cúpula 3 × 3 `mud_bricks` |
| Cerca e luz | `mud_brick_wall`, `spruce_fence`; `lantern`, `campfire` |
| Rua e praça | `packed_mud` 3, `coarse_dirt` 2, `smooth_red_sandstone` 1; aro `granite` |
| Plantas | `short_dry_grass`, `bush`, pinheiro baixo, `sunflower`, `pumpkin`, `wheat` (milho azul) |
- **4 cores** (faixa / porta / pano): `white_terracotta` / `spruce_door` / branco; `yellow_terracotta` / `oak_door` / amarelo; `cyan_terracotta` / `spruce_door` / ciano; `red_terracotta` / `mangrove_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa de um andar | 13 × 17 × 7 | Dois cômodos, telheiro na frente, forno do lado |
| Casa de dois degraus | 13 × 18 × 11 | Terraço com milho secando e escada de mão |
| Casa da oleira | 13 × 16 × 10 | Bancada no telheiro, potes na mureta, queima de chão no fundo |
| Casa de três degraus | 17 × 20 × 14 | Três casas numa, cada uma com porta e escada próprias |
- **MARCO: o casarão em degraus.** 21 × 19, cinco níveis de tamanhos diferentes, 19 de altura, escadas de mão, terraços com milho, abóbora e cobertor ao sol. Cada degrau é a casa de uma família. Uma parede em reboco novo (`lida_obra`).
- **Praça e água:** praça de terra com dois fornos num canto, cisterna de pedra; nenhum buraco redondo com escada, que é cara de kiva. **Porteira:** dois muros baixos e uma trave.
- **Resto:** depósito de milho (17 × 18); casas emendadas (19 × 17); cura na casa das ervas; verdes: roça de milho, feijão e abóbora, e bosque de pinhão.
### 8.2 Bioma
`eroded_badlands` (sem vila hoje, íngreme: só sítio), `badlands` e `wooded_badlands` (hoje do sertão).

### 8.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Camisa de algodão, colete, calça jeans, bota, chapéu de aba | Camisa de cor lisa bem passada, cinto, colar de turquesa simples |
| Mulher | Vestido florido de algodão, avental, xale | Vestido de cor, xale de franja, brinco de turquesa |
| Velho, velha | Camisa xadrez, xale ou suspensório | O mesmo, com lenço novo |
| Criança | Camiseta, jeans, tênis | Camisa lisa, laço |
- É roupa de hoje e de ontem (sem fonte), de propósito: o vestido-manta e a faixa tecida ([Penn Museum](https://www.penn.museum/sites/expedition/waha-belash-adi-kwan-tsaawa-butterflies-and-blue-rain/)) são hoje roupa de dia de dança (sem fonte), e ficam fora. **Cabelo:** preto, liso, preso atrás. **Pele:** MORENA, PARDA, CANELA.
- **Não usar:** cocar (nem é de lá), pena no cabelo, pintura no rosto, franja de couro de filme, máscara, machadinha.

### 8.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Oleira | `olaria` | Pote preto ou creme, de desenho nosso |
| Forneiro | `quitutes` | Pão de forno, ensopado, mingau azul |
| Joalheira | `garimpo` | Colar, pedra polida |
| Tecelão | `armarinho` | Cobertor, faixa, algodão |
| Roceira | `racao` | Milho azul, feijão, abóbora, ração |
| Mestre de reboco | `ferraria` | Colher de pedreiro, balde, palha; ensina a casa em degraus ao Castorocó |
| Catador de pinhão | `raizes` | Pinhão, chá, mel |
| Contadora de histórias | `cordel` | Livro, notícia, história de hoje |
- **Comidas** ([Crow Canyon](https://crowcanyon.org/EducationProducts/pueblo_history_kids/modern_food.php), [New Mexico](https://www.newmexico.org/a-native-table/)): pão de forno (redondo, dourado); ensopado de pimenta verde com batata (tigela verde); mingau de milho azul (tigela azul-acinzentada); abóbora assada (meia-lua laranja); pinhões torrados (punhado marrom); milho assado. Fora: piki, o pão fininho, que é de casamento e cerimônia.
- **Galetos no serviço:** Taturico (Mina) amassa a lama; Faíscocó (Fogo) esquenta o forno; Morcegalo (Carga) sobe milho ao terraço; Espinhocó (Lenha).

### 8.5 Nomes e "oi"
- Mulher: Maria, Santana, Margaret, Lucy, Emma, Marie, Rose, Helen, Pablita, Geronima, Tonita, Carmelita
- Homem: Julian, Crescencio, Alfonso, Abel, Romando, Fred, Otis, Tony, Lorenzo, Santiago, Ramon, Ernest
- São primeiros nomes de uso público, em espanhol e inglês, como os das oleiras Maria, Margaret, Lucy e Emma ([NMWA](https://nmwa.org/blog/pottery-by-american-indian-women/)); os outros, (sem fonte). Nunca com sobrenome. Nome em língua pueblo não se usa sem licença. Reserva: mulher Anita, Clara, Rosalie, Frances, Juanita, Cecilia, Dolores, Ramona, Evelyn, Agnes, Josephine, Lena, Ida, Florence, Grace, Virginia, Isabel, Stella; homem Pete, Albert, Ben, Frank, Manuel, Vicente, Tomas, Luis, Henry, Edward, Martin, Leonard, Robert, Raymond, George, Patrick, Victor, Charles.
- **"Bem-vindo!"**, na língua de quem joga. Os pueblos falam várias línguas; para keres e tewa não achei nada, e para zuni só fonte fraca. Melhor nenhuma palavra do que uma errada.
### 8.6 Música, brincadeira e festa
Violão e gaita: flauta e tambor são muitas vezes de cerimônia. Corrida, cabo de guerra e esconde-esconde estão no material de escola do [NPS](https://www.nps.gov/azru/learn/education/upload/PuebloGamesTeachersGuideInstructions2025.docx). Festa (inventada): o Dia do Pão, com todos os fornos acesos e uma fornada para quem passar. **Não faça festa do reboco:** em Taos ele é parte de cerimônia (8.1); aqui, parede em obra é só trabalho.
### 8.7 Ave
Um cobertor de 800 anos tem 11.500 penas de peru, de 4 a 10 aves, colhidas na muda, sem dor ([Washington State](https://news.wsu.edu/2020/11/25/ancient-blanket-made-11500-turkey-feathers/), [Smithsonian](https://www.smithsonianmag.com/smart-news/800-year-old-blanket-holds-clues-turkey-farming-american-southwest-180976438/)). É o pedido perfeito do quadro: junte pluma caída e a tecelã faz o cobertor do poleiro. Fora: a "corrida do galo", que existiu e machucava.
### 8.8 Três erros
1. Copiar lugar ou símbolo com dono. O sol zia é sagrado para Zia Pueblo, que pede licença ([relatório](https://www.nmlegis.gov/handouts/IAC%20092914%20Item%206%20FINAL%20REPORT%20Zia%20Sun%20Symbol%20ekm%209%2029%202014.pdf)).
2. "Anasazi" e "povo que sumiu": o nome não se usa entre os pueblos ([IPCC](https://indianpueblo.org/?p=87675)), e os descendentes moram lá.
3. O "índio de filme": tenda, cocar, totem e casa de adobe na mesma vila.

## 9. Ártico: os kalaallit, inuit da Groenlândia
Recorte: um povo só, em vez de "Ártico". Vila pequena de hoje, na beira do gelo, com casa pintada, casa de turfa preservada, barco e estufa. Os yupik (Alasca e Sibéria) têm outra língua e outro nome: ficam para outra vez.

### 9.1 Arquitetura
- As casas de tábua vieram desmontadas em navio, a partir de 1721, e **a cor dizia o que era**: vermelho, loja; amarelo, hospital; azul, fábrica de peixe. Hoje cada um pinta como quer ([ExplorersWeb](https://explorersweb.com/greenlands-color-coded-houses/), [East Greenland](https://eastgreenland.com/faq/what-is-the-story-behind-the-colourful-houses-in-east-greenland/)). Verde e preto: não confirmei.
- Casa de turfa: baixa, de pedra e torrão, viga de madeira trazida pelo mar, corredor de entrada mais baixo, que prende o ar frio ([Visit Greenland](https://visitgreenland.com/?p=55712), [Cardiff](https://blogs.cardiff.ac.uk/arctic-relations/the-inuulluni-project-inuit-perspectives-of-the-winter-house-and-greenlandic-landscape)).
- Casa de neve só no extremo norte, como abrigo de viagem ([Visit Greenland](https://visitgreenland.com/?p=55712)). Umiaq: barco aberto de família, de até 18 m, a remo ou vela ([Smithsonian Ocean](https://www.ocean.si.edu/node/110667)).

| Parte | Blocos |
|---|---|
| Parede | Tábua pintada: `red_concrete`, `yellow_concrete`, `light_blue_concrete`, `green_concrete`; quina e moldura brancas de `calcite` e `pale_oak_trapdoor` |
| Turfa | `rooted_dirt` 2, `moss_block` 1, `cobblestone` 1; teto `grass_block` |
| Telhado | Bem íngreme, para a neve cair: `deepslate_tile_stairs` 4, `dark_oak_stairs` 1 |
| Janela e porta | `glass_pane` num vão só, sem caixilho em cruz, moldura branca, luz amarela dentro; `birch_door`, `pale_oak_door`; vestíbulo contra o vento |
| Piso e base | `spruce_planks`; casa em cima da rocha: `stone`, `tuff`, `cobblestone`, com deque `spruce_slab` |
| Cerca e luz | Corrimão `spruce_fence`; `lantern` |
| Rua e praça | Passarela e escada de madeira (`spruce_planks`, `spruce_stairs`), `gravel`, `snow_block`; aro `stone` |
| Plantas | `moss_block`, `short_grass`, `wildflowers`, `bush`; na estufa `potatoes`, `beetroots` |
- **4 cores** (faixa / porta / pano), **nesta ordem**, porque a casa de cura usa a 2ª e a 4ª cor (`obra.py:99`) e fica amarela, como lá: `red_concrete` / `pale_oak_door` / vermelho; `yellow_concrete` / `birch_door` / amarelo; `light_blue_concrete` / `pale_oak_door` / azul; `yellow_terracotta` / `birch_door` / branco; e uma 5ª, `green_concrete` / `spruce_door` / verde.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa vermelha | 11 × 14 × 11 | Dois andares pequenos, telhado íngreme, vestíbulo, vasos na janela |
| Casa na rocha | 13 × 17 × 13 | Base de pedra, deque com escada, caiaque embaixo |
| Casa de turfa | 13 × 16 × 7 | Corredor de entrada, um cômodo, banco largo de dormir, janela pequena |
| Casa da estufa | 13 × 18 × 11 | Estufa de `glass` do lado com batata e morango; varal de peixe secando |
- **MARCO: o rochedo das cores.** Pedra de `stone`, `tuff` e `andesite`, 21 × 19 na base e 12 de altura, com quatro casinhas pintadas em quatro alturas (vermelha, amarela, azul e verde), escada e passarela de madeira em zigue-zague e, no alto, um mastro com uma lâmpada grande de `waxed_copper_bulb` a 24: a luz que não apaga na noite comprida, e o posto do Vagaló (`lida_energia`). As cidades de lá são assim, casas de cor na encosta de pedra ([Qaqortoq](https://visitgreenland.com/destinations/qaqortoq/)); a escadaria, (sem fonte). No pé, o umiaq virado de boca para baixo sobre postes: em terra ele servia de abrigo ([Museu Canadense de História](https://www.historymuseum.ca/cmc/exhibitions/aborig/watercraft/wau03eng.html)).
- **Praça e água:** casinha azul de onde se busca água (sem fonte), com bica, baldes e telhado, para não congelar. **Porteira:** dois mastros de madeira com pano liso. Osso de baleia, não.
- **Resto:** loja vermelha (17 × 18); casas em fila de cores (19 × 17); cura amarela; terreiro com galinheiro de vidro aquecido; verdes: campo de flores do verão e plantação de batata, que existe no sul ([Pulitzer Center](https://pulitzercenter.org/stories/greenland-fewer-fish-more-vegetables)).
### 9.2 Bioma
`ice_spikes` e `snowy_slopes` (sem vila hoje), `snowy_plains` (da colônia), `snowy_beach` (da praia).

### 9.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Anorak azul ou verde de capuz, calça grossa, bota, gorro | Anorak branco de capuz, calça preta ou azul, bota de pele (kamik) de barra bordada |
| Mulher | Suéter de gola redonda desenhada, colete, bota | Traje: gola larga de contas, calção curto, botas altas brancas com tira de flores |
| Velho, velha | Suéter, colete acolchoado, bengala | Anorak branco; gola de contas |
| Criança | Macacão de neve de cor viva, gorro de pompom | O traje em tamanho pequeno, como no primeiro dia de escola |
- Traje em [Visit Greenland](https://visitgreenland.com/activities/traditional-clothing/) e [Matador](https://matadornetwork.com/read/greenlands-national-costume); roupa de trabalho (sem fonte). A cor da bota muda com a idade e a região, e as fontes brigam: fique na branca com flores. O traje é orgulho nacional: inteiro e certo, ou nenhum. Se não couber em pixel, fique no anorak branco. **Estampa:** contas de 1 pixel em degraus. **Cabelo:** preto ou castanho, liso. **Pele:** AREIA, CLARA, MORENA, PARDA. **O mesmo olho de todo mundo.**
- **Não usar:** iglu como casa, "beijo de esquimó", arpão, bicho caçado, tatuagem de rosto, tupilak, inuksuk.

### 9.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Lojista da casa vermelha | `bodega` | Linha, anzol, corda, vela, chá |
| Cozinheira do kaffemik | `quitutes` | Bolo, sopa, pão de centeio |
| Construtor de caiaque | `ferraria` | Remo, casco, ferramenta de madeira |
| Costureira de contas | `armarinho` | Gola de contas, lã, anorak |
| Dona da estufa | `racao` | Batata, nabo, morango, ração |
| Catador da costa | `raizes` | Alga, angélica, frutinha preta |
| Entalhadora de pedra | `olaria` | Ursinho e passarinho de pedra-sabão, lamparina |
| Radialista | `cordel` | Notícia, tempo de amanhã, música |
- **Comidas** ([cozinha da Groenlândia](https://en.wikipedia.org/wiki/Greenlandic_cuisine)): ammassat (três peixinhos secos em fila); suaasat, feita com peixe, batata e cevada (tigela clara) ([Suaasat](https://en.wikipedia.org/wiki/Suaasat)); bolo de kaffemik (fatia com fruta vermelha) ([Visit Greenland](https://visitgreenland.com/activities/kaffemik/)); frutinha preta (tigela roxa); batata com manteiga; pão escuro com peixe.
- **Galetos no serviço:** Vagaló (Energia), Axococó (Pesca) e Morcegalo (Carga) varam a noite, e ali a noite dura semanas; Carangocó (Obra) conserta o deque. Cocórvolt visita quando há aurora. Sirenocó, não: pareceria brincadeira com a Mãe do Mar, que é sagrada.

### 9.5 Nomes e "oi"
- Mulher: Ivalu, Paneeraq, Natuk, Pipaluk, Ivaana, Malu, Nivi, Naja, Paninnguaq, Aviaaja, Arnannguaq, Tupaarnaq
- Homem: Malik, Norsaq, Inunnguaq, Maligiaq, Inuk, Aputsiaq, Salik, Minik, Nuka, Ujarneq, Miki, Angutimmarik
- Com fonte: os quatro primeiros de mulher e os cinco primeiros de homem, dos mais dados em 2015 ([Stat Greenland](https://stat.gl/publ/en/BE/201603/contents/Most%20popular%20given%20names%20in%202015.htm)); Ivaana, Malu e Nivi ([Nancy](https://www.nancy.cc/2019/07/29/popular-baby-names-greenland/)); Aputsiaq, "floco de neve" ([Behind the Name](https://behindthename.com/names/tag/top_10_in_greenland)); Naja, "irmã caçula de um menino", Paninnguaq, "filhinha", Aviaaja, Minik e Nuka ([lista do mesmo site](https://behindthename.com/names/usage/greenlandic)); Salik ([Universidade de Copenhague](https://nors.ku.dk/nyheder/nfi/gronlandsk-navngivning/Navngivning.pdf)); Angutimmarik. O resto confira no **buscador oficial de nomes** ([Oqaasileriffik](https://oqaasileriffik.gl/en/personal-names/search/)). Fora Sassuma Arnaa, Sedna, Malina, Ajuna, Anningaaq (mito).
- Reserva, com os dinamarqueses que também se usam: mulher Aleqa, Arnaq, Qupanuk, Uiloq, Pilunnguaq, Ivalo, Najannguaq, Karla, Kristine, Bodil, Sofie, Amalie, Else, Juliane, Laila, Karoline, Regine, Johanne; homem Aqqaluk, Aqqalu, Kunuk, Inuuteq, Pavia, Pele, Jens, Ole, Karl, Lars, Kristian, Rasmus, Knud, Otto, Mikkel, Peter, Johan, Nikolaj.
- **"Aluu!"** (a-LÚ): olá. **"Tikilluarit!"** (ti-qui-SLU-a-rit; o "ll" é um "l" soprado): "bem-vindo"; para muitos, "Tikilluaritsi". "Qujanaq" (cu-ia-NÁC): obrigado ([Omniglot](https://omniglot.com/language/phrases/greenlandic.php)).
### 9.6 Música, brincadeira e festa
Polca com sanfona, a kalattuut (sem fonte). Figura de barbante (ajaraaq) ([vídeos](https://inuinnaqtun.ca/collection/string-figure-tutorials/), do Canadá). Festa: 21 de junho, o dia mais comprido, data nacional, com caiaque e **kaffemik**: a casa abre a porta, e quem passa come bolo ([data](https://www.holidayscalendar.com/event/national-day-in-greenland)). Bom de jogar: porta aberta, bolo na mesa, uma fala. A dança do tambor é patrimônio da UNESCO e se faz em reunião comum, mas tem passado espiritual ([UNESCO](https://ich.unesco.org/en/RL/inuit-drum-dancing-and-singing-01696)): deixe para quando alguém de lá puder conferir.
### 9.7 Ave
A perdiz-das-neves (aqisseq) vive na Groenlândia inteira ([Visit Greenland](https://visitgreenland.com/articles/birds/)); branca no inverno, marrom no verão (sem fonte). O galo de telhado da vila faz igual: com neve no chão, branco; sem neve, marrom. Se der trabalho, vira bordado: metade branca, metade marrom.
### 9.8 Três erros
1. "Esquimó". O conselho dos inuit pede "inuit" ([resolução de 2010](https://www.inuitcircumpolar.com/wp-content/uploads/2019/01/iccexcouncilresolutiononterminuit.pdf)); e yupik não é inuit.
2. Todo mundo em iglu, vestido de pele, esfregando o nariz.
3. Congelar o povo no passado: ali há rádio, futebol, barco a motor, escola e estufa.

## 10. A Vila do Amanhã (futurista e otimista)
Recorte: um lugar daqui a uns cem anos, inventado por nós: energia limpa, estufa, trilho, robô com nome e gente do mundo todo. Não é nenhum país. Sem ruína, sem neon na chuva, sem vigilância, sem arma.

### 10.1 Arquitetura
- O estilo existe e se chama solarpunk: nome de 2008, imagem de uns 2014, curvas de art nouveau, arte africana do futuro, planta em tudo ([Solarpunk](https://en.wikipedia.org/wiki/Solarpunk), [Arizona State](https://hieroglyph.asu.edu/2014/09/solarpunk-notes-toward-a-manifesto/)).
- Quase tudo daqui já foi feito de verdade: casa de terra impressa em 3D, em 200 horas e 350 camadas ([Dezeen](https://www.dezeen.com/2021/04/23/mario-cucinella-architects-wasp-3d-printed-housing/)); prédio com mais de 800 árvores nas varandas ([Bosco Verticale](https://en.wikipedia.org/wiki/Bosco_Verticale)); horta debaixo de painel solar ([UC Davis](https://www.ucdavis.edu/magazine/can-solar-cells-help-crops-grow-save-water-and-create-energy)); ilha que faz com vento toda a luz que gasta ([Samsø](https://rmi.org/resources/blog_2013_10_23_a_high-renewables_tomorrow_today_samso_denmark/)); trilho com grama, mais fresco e mais quieto ([Green track](https://en.wikipedia.org/wiki/Green_track)); café onde vizinhos consertam coisas ([Repair Café](https://www.repaircafe.org/en/about/)).

| Parte | Blocos |
|---|---|
| Parede | Terra impressa em anéis: `packed_mud` e `mud_bricks`, uma camada de cada; branca: `calcite`, `smooth_quartz` |
| Telhado | Cúpula de terra; laje verde `moss_block` com `azalea_leaves`; painel `daylight_detector[inverted=true]` sobre `waxed_cut_copper_slab` |
| Metal e vidro | `waxed_cut_copper`, `waxed_oxidized_cut_copper`, `waxed_copper_grate`; `glass`, `lime_stained_glass`, `light_blue_stained_glass` |
| Porta | `waxed_copper_door`, `bamboo_door`; vão redondo |
| Piso | `bamboo_mosaic`, `smooth_quartz`; rampa em toda porta, para cadeira de rodas |
| Cerca e luz | Canteiro de `azalea`, `waxed_copper_bars`; `ochre_froglight`, `verdant_froglight`, `sea_lantern`, `waxed_copper_bulb` |
| Rua e praça | `grass_block` com `rail` de enfeite no meio (nada de `powered_rail`, que leva ouro) e calçada de `calcite` e `smooth_sandstone`; aro `waxed_oxidized_cut_copper` |
| Plantas | `flowering_azalea_leaves`, `cave_vines` com fruta, `torchflower`, `wildflowers`, `sunflower` |
- **4 cores** (faixa / porta / pano): `calcite` / `waxed_copper_door` / branco; `yellow_terracotta` / `bamboo_door` / amarelo; `waxed_oxidized_cut_copper` / `warped_door` / ciano; `pink_terracotta` / `cherry_door` / rosa.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa impressa | 13 × 15 × 8 | Duas cúpulas de terra coladas, claraboia, parede em anéis; a mais simples de construir |
| Estufa de morar | 13 × 18 × 11 | Abóbada de vidro com a cozinha no meio da horta |
| Sobrado-bosque | 13 × 17 × 20 | Quatro andares em degraus, uma árvore em cada varanda, lavanderia dividida embaixo |
| Oficina de conserto | 17 × 19 × 11 | Telhado em serra com painel, bancadas, robô no conserto, estante de peças |
- **MARCO: a árvore de sol**, tirada das de Singapura, que têm de 25 a 50 m, plantas no tronco e, em sete delas, painel ([Gardens by the Bay](https://gardensbythebay.com.sg/en/things-to-do/attractions/supertree-grove.html)). No jogo: tronco de `waxed_cut_copper` com trepadeira, 32 de altura, copa de 19 em anéis de painel, mirante no meio, e de noite a copa acende de verde.
- **Praça e água:** lago que limpa a água, com `lily_pad` e `sugar_cane`, bica e banco em volta. **Porteira:** arco redondo de madeira e planta com um painel em cima.
- **Resto:** estação do trilho com carga (17 × 18); casas de telhado verde em fila (19 × 17); cura na clínica-jardim, com folha verde na placa (**nunca cruz vermelha**); terreiro em cúpula com teto que abre; verdes: horta debaixo de painel e praça de brincar.
### 10.2 Bioma
`mushroom_fields` (sem vila hoje, mas raro e quase sempre ilha), mais `plains` e `sunflower_plains` (da fazenda), com peso baixo para continuar surpresa.

### 10.3 Gente
| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Macacão leve de bolsos, colete com painel nas costas, tênis | Casaco comprido sem gola, com barra do pano da família dele |
| Mulher | Jardineira, camisa de manga arregaçada, viseira | Vestido reto de faixas, xale fino |
| Velho, velha | Cardigã, óculos redondos, bengala que acende | Casaco bordado, broche de folha |
| Criança | Camiseta de cor, bermuda, mochila com crista de galeto | Capa clara, bota de cor |
- **Pele e cabelo:** todos os tons, todos os cabelos (crespo solto, trança, liso, careca, um ou outro colorido). Gente gorda, magra, velha; cadeira de rodas, perna mecânica e aparelho de ouvido como coisa normal. **Estampa:** cada um traz uma listra dos outros povos desta pesquisa; folha, sol e onda de 5 pixels.
- **Robôs:** dois corpos de lata, rosto de tela com dois pontos e um sorriso. Têm nome, ofício e folga. **Não usar:** uniforme igual para todos, capacete que esconde o rosto, arma, robô criado ou ameaça.

### 10.4 Ofícios e comidas
| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Consertadora | `ferraria` | Peça, ferramenta refeita, sino consertado |
| Jardineiro da estufa | `racao` | Alface, tomate, broto, ração |
| Cozinheira do mundo | `quitutes` | Um prato de cada povo que você já visitou |
| Impressor de casa | `olaria` | Vaso em anéis, tijolo; ensina a cúpula ao Castorocó |
| Tecelã de fibra | `armarinho` | Pano, capa, fio de algodão |
| Caçadora de faísca | `garimpo` | Cristal, fio de cobre, lâmpada |
| Robô das ervas | `raizes` | Chá, pomada, curativo |
| Bibliotecário de sementes | `cordel` | Semente rara, mapa, livro |
- **Comidas** (inventadas): pão de sol (redondo, com raios); salada da estufa (tigela verde e vermelha); bolinho de alga (verde-escuro com gergelim); sopa de cogumelo (tigela creme); espeto de frutas de três cores; sorvete de pétala (rosa).
- **Galetos no serviço:** Quartzaló e Vagaló (Energia) limpam e carregam os painéis; Faíscocó (Fogo) solda na oficina; Libelocó (Rega) na estufa; Frankocó (Carga) é o ajudante querido de todos. Cocórvolt visita em dia de tempestade.

### 10.5 Nomes e "oi"
- Mulher: Aiko, Amara, Anouk, Beatriz, Elif, Farida, Leilani, Linh, Nadia, Priya, Ximena, Zofia
- Homem: Akira, Andrei, Ayo, Caio, Cem, Diego, Farid, Jin, Kofi, Lars, Samir, Viktor
- De todos os continentes, sem divindade, profeta ou rei (sem fonte). Robôs: Parafuso, Latinha, Bipe, Rosca, Faísca, Tico.
- Reserva: mulher Camila, Chiara, Delfina, Hana, Ilse, Kaia, Leila, Mei, Mira, Nia, Olga, Rania, Samira, Talia, Valentina, Yasmin, Yuna, Zuri; homem Bruno, Emil, Enzo, Felix, Gael, Hugo, Ivan, Kai, Kenji, Luca, Nilo, Otto, Pavel, Sami, Tariq, Rui, Tomás, Zaki.
- **"Bom sol!"**, e a resposta é **"E boa sombra!"**. Inventado: deseja energia e descanso, os dois juntos. Gesto: abrir a mão como girassol. À noite: "Boa lanterna!".
### 10.6 Música, brincadeira e festa
Órgão de vento, que toca quando a turbina gira, e marimba de vidro (invenção). Corrida de robozinho de corda; pipa com luz na ponta. Festa: o Dia do Conserto, em que cada um traz uma coisa quebrada e sai com ela inteira.
### 10.7 Galo
Turbina de eixo em pé gira com vento de qualquer lado ([Savonius](https://en.wikipedia.org/wiki/Savonius)): a da vila tem forma de galo e fica no alto da oficina. De manhã, é o canto do galeto que abre os painéis: a vila inteira acorda com ele, e não com despertador.
### 10.8 Três erros
1. Futuro de um povo só, ou "Ásia de neon". Aqui o mundo inteiro mora na mesma rua.
2. Futuro sem velho, sem corpo diferente, sem cheiro de comida. Tem sopa, remendo e horta.
3. Máquina no lugar de gente e de galeto. O robô ajuda; quem canta, planta e escolhe são eles.

## Tabela-resumo: seis cores por povo

As cores com bloco são a média medida na textura, pela mesma conta da outra pesquisa. "Pano" é cor de roupa, bandeira e louça, escolhida por mim.

| Povo | Cor 1 | Cor 2 | Cor 3 | Cor 4 | Cor 5 | Cor 6 |
|---|---|---|---|---|---|---|
| Egito | #8F6B50 `packed_mud` | #E0D6AA `smooth_sandstone` | #E0E1DE `calcite` | #A95B33 `acacia_planks` | #97C36B `sugar_cane` | #2F7FA8 faiança, pano |
| Kassena | #8F6B50 `packed_mud` | #8F3D2F `red_terracotta` | #251710 `black_terracotta` | #D2B2A1 `white_terracotta` | #4D3324 `brown_terracotta` | #2B3A6B índigo, pano |
| Nórdicos | #745631 `spruce_planks` | #442C15 `dark_oak_planks` | #838383 `cobblestone` | #5A6F2E `moss_block` | #A12823 `red_wool` | #EAEDED `white_wool` |
| Grécia | #E0E1DE `calcite` | #986558 `bricks` | #8F3D2F `red_terracotta` | #BA8523 `yellow_terracotta` | #5D762C `azalea_leaves` | #3E6FA3 azul, pano |
| Leste (Bétulas) | #745A35 `stripped_spruce_log` | #C2B17A `birch_planks` | #E5DBDA `pale_oak_planks` | #2D6D67 `warped_planks` | #8EB4FB `packed_ice` | #B3262B bordado, pano |
| Maias | #E0E1DE `calcite` | #8B6950 `mud_bricks` | #AC8555 `stripped_jungle_log` | #8F3D2F `red_terracotta` | #3FA7A3 azul maia, pano | #D8336B flor bordada, pano |
| Andes | #838383 `cobblestone` | #8F6B50 `packed_mud` | #C0AC4F `bamboo_mosaic` | #B8243A cochonilha, pano | #C2347A magenta, pano | #E07A1F laranja do tunki, pano |
| Pueblo (Adobe) | #8F6B50 `packed_mud` | #B56220 `smooth_red_sandstone` | #745A35 `stripped_spruce_log` | #D2B2A1 `white_terracotta` | #2F9C95 turquesa, pano | #5D6B8C milho azul |
| Groenlândia | #8E2121 `red_concrete` | #F1AF15 `yellow_concrete` | #2489C7 `light_blue_concrete` | #495B24 `green_concrete` | #E0E1DE `calcite` | #393939 `deepslate_tiles` |
| Amanhã | #E0E1DE `calcite` | #8F6B50 `packed_mud` | #C16C53 `waxed_cut_copper` | #519C81 `waxed_oxidized_cut_copper` | #5D762C `azalea_leaves` | #D6ECD4 `verdant_froglight` |

## Para o dado de cada povo

`id` só tem letras de a a z. "Planta" é a casinha que o Castorocó levanta, menor que a da vila, com a conta aproximada de blocos (parede, piso e telhado; o plano pede de 150 a 400). O efeito do prato é ideia minha; os dez são diferentes entre si e dos sete da outra pesquisa (`speed`, `haste`, `fire_resistance`, `resistance`, `night_vision`, `slow_falling`, `water_breathing`).

| Povo | `id` | Marco | Bioma livre ou de entrada | Galetos que moram lá; visita | Prato e efeito | Planta | Dificuldade |
|---|---|---|---|---|---|---|---|
| Egito | `nilo` | Silos e picota | `desert` | Taturico, Axococó, Salambrasa, Libelocó; Cocórak | Bolo de junça, sorte na pescaria (`luck`) | Silo, 150 | Baixa: parede reta e cúpula |
| Kassena | `kassena` | Celeiro pintado | `windswept_savanna` (livre) | Espinhocó, Faíscocó, Castorocó, Taturico; Pirococó | Tô com quiabo, mutirão: galeto por perto trabalha mais depressa (efeito novo, do mod) | Casa redonda, 250 | Média: redondo, e a pintura tem de ser boa |
| Nórdicos | `fiorde` | Barco em obra | `grove` (livre), `taiga` | Castorocó, Carangocó, Vagaló, Salambrasa; Cocórrego | Arenque, nado de golfinho (`dolphins_grace`) | Despensa sobre pedras, 270 | Média: o casco |
| Grécia | `egeu` | Torre do Tempo | `stony_shore` | Libelocó, Mariposocó, Quartzaló, Carangocó; Sirenocó | Barrinha de gergelim, enche a barriga de vez (`saturation`, 1 s) | Telheiro do oleiro, 280 | Média: colunas e mosaico |
| Leste | `betula` | Montanha de gelo | `old_growth_birch_forest` (livre) | Castorocó, Cabacocó, Salambrasa, Espinhocó; Renacocó | Pryanik, corações dourados (`absorption`) | Izbá de 7 × 8, 370 | Alta: entalhe em toda janela |
| Maias | `maia` | Arco das duas casas | `sparse_jungle` | Mariposocó, Vagaló, Axococó, Taturico; Esporocó | Chocolate quente, vida maior (`health_boost`) | Casa oval, 320 | Média: telhado oval |
| Andes | `andes` | Ponte de corda | `stony_peaks` (livre), `windswept_hills` | Castorocó, Quartzaló, Libelocó, Espinhocó; Cocórion | Batata de três cores, pulo (`jump_boost`) | Celeiro redondo, 170 | Média: terraço na ladeira |
| Pueblo | `adobe` | Casarão em degraus | `eroded_badlands` (livre), `badlands` | Taturico, Faíscocó, Morcegalo, Espinhocó | Pão de forno, força (`strength`) | Casa de um andar, 340 | Baixa de fazer, alta de cuidado |
| Groenlândia | `groenlandia` | Rochedo das cores | `ice_spikes`, `snowy_slopes` (livres) | Vagaló, Axococó, Morcegalo, Carangocó; Cocórvolt | Suaasat, cura devagar (`regeneration`) | Casa vermelha de 7 × 8, 380 | Baixa: caixa colorida e telhado íngreme |
| Amanhã | `amanha` | Árvore de sol | `mushroom_fields` (livre), `plains` | Quartzaló, Faíscocó, Vagaló, Libelocó, Frankocó; Cocórvolt | Bolinho de alga, cavar no fundo d'água (`conduit_power`) | Casa impressa, 300 | Alta: tudo novo |

**Ordem que eu faria, com as duas pesquisas juntas** (quinze povos, cinco por vez, um de cada canto do mundo já na primeira leva): **1ª**, Japão, Samoa, Kassena, Groenlândia e a Vila do Amanhã; **2ª**, Egito, Pérsia, Bétulas, Andes e Vietnã; **3ª**, Maias, Nórdicos, Grécia, China e Índia. Egito e Pérsia dividem o deserto: feitos na mesma leva, saem diferentes. Pueblo fica fora dos quinze até alguém de lá olhar (seção 8). Os doze galetos comuns e raros aparecem todos em alguma vila daqui.
