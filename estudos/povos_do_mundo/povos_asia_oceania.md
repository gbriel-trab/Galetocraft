# Povos da Ásia e da Oceania para as vilas

Pesquisa de 25/12/2026 para a Leva 5: sete povos, os mesmos oito assuntos em cada um, e a paleta de todos no fim.

## Antes de ler

- **De onde vem.** Link é informação de fora. As páginas não abriram nesta sessão (a rede daqui não alcança `whc.unesco.org`, `en.wikipedia.org` nem os museus): li os trechos que a busca devolve, e pus Wikipédia e UNESCO no endereço oficial quando a busca trouxe um espelho. "(sem fonte)" é conhecimento geral meu, que a busca não confirmou: confira antes de virar texto do jogo. Blocos, tamanhos, cores e desenho das casas são sugestão minha.
- **Medidas do gerador de hoje** (frente × fundo): casa até 17 × 21, quase todas com 13 de frente; casa grande 17 × 18 e 19 × 17; MARCO 21 × 19, até uns 42 de altura; terreiro e área verde 15 × 15; pracinha 17 × 17. A roda do meio da praça (raio 9,5) fica vazia. Rua de 9, com 5 de piso. **Para baixo só há 3 camadas** (`CHAO = 3`, em `kit.py`), e aumentar isso numa peça só não resolve: o jogo nivela o terreno em volta pelo fundo da peça (`Beardifier`: `minY + 1`), e um lote fundo abriria uma cratera na rua. Desça até 2 e suba a borda.
- **Blocos.** Conferi todos na lista da 1.21.11. No telhado, o nome da escada vale pela família inteira (escada e laje), e o número é o peso na mistura. Barro cozido, calcita, lã e cogumelo não têm escada nem laje. As letras de perfil (`b`, `t`, `e`, `E`) são as do `Telhado` de `kit.py`.
- **O ateliê já tem quase tudo:** telhado redondo (`chapeu`, em `kit.py`) para ger, cabana, fale e torre dos pombos; roda d'água de 9 (`roda`, em `fazenda.py`), a crescer até 17; `forno`, `poco`, `varal`, `poleiro` e `tapete` em `kit.py`; coqueiro, canoa e rede em `praia.py`; bananeira em `rio.py`. **Falta, e o combinado dos povos ainda não lista:** telhado em anel (tulou), telhado oval (fale comprido) e cerca de madeira diferente da viga (hoje `Estilo.cerca` copia `madeira`; Japão e China pedem bambu com viga escura).
- **Bioma.** Todo bioma comum já tem uma vila de hoje. A nova entra na mesma lista (`structure_set`) e divide o bioma com ela: não nascem mais vilas, só mais variadas. O peso decide quem aparece mais, e já está no combinado (povo novo 12, 8 e 4; os de hoje 3, 2 e 1).
- **Um `<id>` é um povo só.** No contrato dos povos (`frentes/D_povos.md`), roupa, nome e "oi" saem de listas separadas do mesmo arquivo. Se o Sudeste Asiático for um `<id>` só, uma moça de roupa do Vietnã vai se chamar Ligaya e dizer "Apa kabar?". Por isso eu começaria as seções 5, 6 e 7 por `vietna`, `persia` e `samoa`: cada uma diz quais casas completam a vila de um país só. Os outros países entram depois, com o seu `<id>`.
- **30 nomes e 30.** O contrato pede 30 de mulher e 30 de homem. Além dos 12 e 12, há em cada seção uma **Reserva** que completa a conta (sem fonte, menos onde digo): conhecimento geral meu, já sem divindade, rei, profeta e personagem que eu conheça.

### Nove regras que valem para os sete

1. **Um povo por casa e por morador.** Sudeste Asiático, mundo árabe com Pérsia e Polinésia são vários povos. Cada casa, roupa, nome e "oi" sai de um só, com o povo escrito no dado. O "asiático" ou o "árabe" misturado é o erro mais comum.
2. **Nada escrito.** Tradução ruim e árabe escrito ao contrário são queixa antiga nos jogos ([Axios](https://www.axios.com/2021/07/15/video-games-arab-stereotypes-diversity)). Placa e bandeira levam desenho.
3. **Desenhos que não entram em lugar nenhum:** cruz (nem em estampa, nem em canal de jardim visto de cima), suástica, estrela de seis pontas solta, lua crescente, nó sem fim, om, letra sagrada, torii, corda sagrada, altar, estátua de divindade.
4. **O mesmo olho para todo mundo.** Nada de traço puxado. O povo aparece na roupa, no cabelo, no nome e no ofício.
5. **Roupa cruzada fecha sempre para o mesmo lado** no Japão, na China e na Mongólia: a aba esquerda de quem veste fica por cima. Vista de frente, a linha desce do alto à direita para baixo à esquerda, como um "y".
6. **Falta um tom de pele.** O mais claro de hoje é CLARA #D8A27C. Para o leste da Ásia, a Mongólia e a Pérsia, sugiro mais um, AREIA #E6BC94. Nunca amarelo.
7. **O botequim vira casa de chá ou de café**, sem álcool. Nada de porco na vila árabe, nada de boi na do Rajastão.
8. **O "oi" vai em letra latina, com o sentido do lado.** Medi a fonte do jogo: ela desenha todos os acentos dos nomes daqui e o cirílico, mas japonês, chinês, tailandês, árabe, devanágari e tifinague caem na letra fina de reserva.
9. **Nada valioso na parede** (ferro, ouro, cobre bruto, lápis-lazúli): alguém leva.

### Blocos que resolvem

| Para imitar | Bloco | Cor medida | Material na obra |
|---|---|---|---|
| Taipa clara, reboco de barro com palha | `brown_mushroom_block[down=false,east=false,north=false,south=false,up=false,west=false]`: com os seis lados desligados mostra só o miolo. Daqui para baixo, **miolo de cogumelo** | #CAAA78 | barro |
| Feltro em dobras (e não pega fogo, como a lã) | `mushroom_stem` | #CBC5BA | pano |
| Esteira trançada (tatame, parede de bambu, chão de fale) | `bamboo_mosaic` | #C0AC4F | madeira |
| Treliça de pedra | `waxed_copper_grate` | #C26D51 | metal |
| Lanterna vermelha de papel | `shroomlight` entre dois `dark_oak_trapdoor` | #F29C5E | luz |
| Lanterna de seda em três cores | `ochre_froglight`, `pearlescent_froglight`, `verdant_froglight` | #F6EBBC, #EDE4E6, #D7ECD5 | luz |
| Folha de taro | `big_dripleaf` | #739234 | planta |
| Corrente | `iron_chain` (o nome antigo, chain, não existe mais) | #363C4C | metal |

### Ligação com os galetos que trabalham

- **Casas das vilas mais baratas para o Castorocó erguer** (casca, piso e telhado, contagem aproximada): cabana redonda do Rajastão, 120 blocos; ger de 11, 280; casinha filipina sobre postes, 330; fale de 13 × 9, 340. A 3 blocos por segundo, de 40 segundos a 2 minutos. São quatro formas bem diferentes, sem material raro: boas para serem as primeiras que a pessoa aprende numa vila.
- **O material da última coluna acima** é a minha sugestão para a conta da obra: pela família do nome, alguns podem cair no lugar errado (cogumelo não é madeira).
- **Marcos em tamanho real:** a torre de vento de Yazd (34 de altura), a canoa dupla (19 de comprimento) e o ger na carroça (uns 9 de largura no relato antigo; aqui, 11) cabem no lote de 21 × 19.
- **Roupas que faltam** em `gente_roupas.py`: roupa cruzada; faixa larga na cintura; túnica comprida com ou sem capuz; canga (homem e mulher); chapéu cônico, chato e alto; gorro. Com essas seis e as de hoje, os sete povos se vestem.

## 1. Japão antigo (Edo, 1603 a 1868)

Bairro de ofícios e roça: madeira escura, reboco branco, telha cinza, pano índigo.

### 1.1 Arquitetura
- Casa-loja (machiya): uns 6 m de frente, lote fundo, corredor de terra batida de ponta a ponta, depósito atrás, reboco e telha ([JAANUS](https://projects.mcah.columbia.edu/jaanus/node/2637)). Uma delas tem 6,8 m de frente e 58 de fundo ([MLIT](https://www.mlit.go.jp/tagengo-db/en/R3-00668.html)).
- Casa de roça (minka): fogo no meio do chão, parte de terra batida, varanda ([JAANUS](https://projects.mcah.columbia.edu/jaanus/node/3759)).
- Gasshō: telhado de palha a uns 60 graus ([Agência de Cultura do Japão](https://online.bunka.go.jp/suisensyo/shirakawago/MAINTEXT/outline4.html)). No sótão em andares se criava bicho-da-seda, com janela na empena para luz e vento ([MLIT](https://www.mlit.go.jp/tagengo-db/common/001548802.docx)).
- Depósito (kura) com pé de ladrilho preto e junta branca alta ([JAANUS](https://projects.mcah.columbia.edu/jaanus/node/2172)).
- Casinhas em fila (nagaya), de 2,7 × 3,6 m, dividiam um poço, e a conversa ali ganhou nome: idobata-kaigi ([Japanese Wiki Corpus](https://japanese-wiki-corpus.github.io/building/Nagaya%20%28long%20house%29.html)).

| Parte | Blocos |
|---|---|
| Parede | `calcite` no alto, `spruce_planks` embaixo; treliça da loja `dark_oak_trapdoor`; pé do depósito `deepslate_tiles` com risco de `calcite` |
| Telhado | Telha: `deepslate_tile_stairs` 5, `deepslate_brick_stairs` 1. Palha velha: `mud_brick_stairs` 3, `spruce_stairs` 3, `oak_stairs` 1. Cumeeira `deepslate_brick_slab` |
| Madeira | Postes e vigas `stripped_spruce_log`, `stripped_dark_oak_log` |
| Janela e porta | `white_stained_glass_pane` (papel) atrás de `spruce_trapdoor`; `spruce_door`; pano de porta `blue_wall_banner` |
| Piso e base | Quarto `bamboo_mosaic` (tatame); corredor `packed_mud`; varanda `spruce_slab`; base `cobblestone` 3, `andesite` 2 |
| Cerca | `bamboo_fence`, `bamboo_fence_gate`; muro `calcite` com capa `deepslate_tile_slab` |
| Luz | `lantern`; luminária de papel: `ochre_froglight` entre dois `dark_oak_trapdoor` |
| Rua e praça | Rua `packed_mud` 3, `gravel` 2, `coarse_dirt` 1; aro e pedra de passo `polished_andesite`; roda `packed_mud` |
| Plantas | `cherry_leaves`, `pink_petals`, `bamboo`, `fern`, `azalea`, `moss_carpet` |

- **4 cores** (faixa / porta / pano): `spruce_planks` / `dark_oak_door` / azul; `brown_terracotta` / `spruce_door` / marrom; `cyan_terracotta` / `dark_oak_door` / cinza; `deepslate_tiles` / `spruce_door` / branco. São sóbrias de propósito: a lei segurava o luxo, e o povo inventou "48 marrons e 100 cinzas" ([Niponica](https://web-japan.org/niponica/niponica30/en/feature/feature04-2.html)).

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa-loja | 9 × 20 × 11 | Dois andares, beiral para a rua, treliça e pano na frente; corredor de barro de ponta a ponta; pátio de 3 × 4 com bacia de pedra; depósito no fundo |
| Casa de roça | 15 × 17 × 11 | Um andar, quatro águas de palha grossa, varanda em L, tacho na `iron_chain` sobre o fogo do meio |
| Casa de telhado alto | 13 × 18 × 18 | Parede de 3 e telhado de perfil `E`, que sobe 2 por passo (63 graus); sótão de 3 andares com `white_wool` de casulo; janela na empena |
| Depósito com quarto | 11 × 15 × 12 | Caixa branca de pé preto, parede grossa, janelinha de folha dupla; livro ou louça embaixo |

- **MARCO: torre de vigia de incêndio** (hi-no-mi yagura). Quatro pernas que se inclinam para dentro, sino no alto, uns 9 m, uma a cada dez quarteirões ([JAANUS](https://projects.mcah.columbia.edu/jaanus/node/4095)); outra fonte fala em 18,5 m ([Samurai Archives](https://samurai-archives.com/wiki/Special:MobileDiff/38153)). O toque do sino avisava do fogo ([Old Photos of Japan](https://oldphotosjapan.substack.com/p/1880s-japanese-firefighting)). No jogo: pé 9 × 9, alto 5 × 5, 22 de altura, `bell`, escada de mão, telhadinho; embaixo, o galpão dos bombeiros com pilha de `barrel`. É torre civil, não de templo.
- **Praça e água:** terra batida, uma cerejeira grande, bancos baixos com `red_carpet`; poço quadrado de tábua com telhadinho, balde na `iron_chain` e quatro bancos em volta, para a conversa de poço.
- **Porteira:** portão com folhas de madeira e telhadinho. Cada bairro tinha o seu (kido), com porteiro, fechado de noite ([JAANUS](https://projects.mcah.columbia.edu/jaanus/node/3120)).
- **Resto:** fila de casinhas com beco e poço (19 × 17); estalagem com casa de chá (17 × 18); cura na casa de banho público (sentō), de todo dia para a gente comum de Edo ([Nippon.com](https://www.nippon.com/en/japan-topics/g01098)); terreiro com cestos de bambu emborcados; verdes: cerejeiras com esteira de piquenique e bambuzal.

### 1.2 Bioma
`cherry_grove` (hoje da serra). A casa de telhado alto em `snowy_taiga`, `old_growth_spruce_taiga` (da colônia) ou `grove` (sem vila hoje).

### 1.3 Gente

| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Casaco curto aberto ([hanten](https://en.wikipedia.org/wiki/Hanten)), avental justo e calça colada, tudo índigo; lenço de algodão torcido na testa; sandália de palha ([catálogo Gunsaulus](https://www.cuttersguide.com/pdf/Catalogues/Japanese%20costume%20by%20Gunsaulus,%20Helen%20Cowen.pdf)) | Quimono de listra fina cinza ou marrom, casaco liso por cima, cinto estreito |
| Mulher | Quimono de algodão com mangas presas por cordão, avental azul, lenço cobrindo o cabelo | Quimono com estampa só na barra, cinto largo de outra cor, pente de madeira |
| Velho, velha | Quimono cinza ou cor de chá, colete acolchoado, bengala | Casaco escuro liso, leque fechado |
| Criança | Quimono curto de folha de cânhamo (asanoha), estampa de criança para crescer forte ([Nippon.com](https://www.nippon.com/en/japan-data/h00478/traditional-japanese-patterns.html)); faixa vermelha | O mesmo, com pião ou pipa na mão |

- **Estampa e cabelo:** listra de 1 pixel, folha de cânhamo repetida, escama de onda. Cabelo preto: homem de alto da cabeça raspado e coque dobrado em cima ([Chonmage](https://en.wikipedia.org/wiki/Chonmage)); o lenço na testa cobre o raspado e deixa claro que é gente de ofício. Mulher de coque alto, um de moça e outro de casada ([penteados](https://japanese-wiki-corpus.github.io/culture/Japanese%20Coiffure.html)); criança de franja reta (sem fonte). **Pele:** AREIA, CLARA, MORENA, PARDA.
- **Não usar:** samurai, ninja, gueixa, lutador de sumô, roupa branca e vermelha de santuário, maquiagem branca, bandeira do sol com raios, brasão de família.

### 1.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Cozinheira de soba | `quitutes` | Soba, tempurá no espeto. Soba, enguia, tempurá e sushi eram comida de barraca ([Metropolis](https://metropolisjapan.com/edo-period-food/)) |
| Vendedor de batata assada | `bodega` | Batata-doce, vela, corda, vassoura |
| Arrozeiro | `racao` | Arroz, farelo, ração |
| Ferreiro | `ferraria` | Enxada, faca de cozinha, sino |
| Tintureira de índigo | `armarinho` | Pano azul, lenço, pano de porta |
| Oleiro | `olaria` | Tigela, vaso, bule |
| Livreiro de porta em porta | `cordel` | Livro alugado e gravura. Edo teve 655 dessas casas ([Modern Asian Studies](https://cambridge.org/core/journals/modern-asian-studies/article/publishers-gobetween-kashihonya-in-the-meiji-period/CC1EAEB86DF9BAB156ECE23E2A32CED1)) |
| Vendedora de peixinho e sino de vento | `mascate` | Peixe-dourado em balde ([Biblioteca da Dieta](https://www.ndl.go.jp/en/imagebank/column/kingyo)), sino de vento ([o verão em Edo](https://www.ndl.go.jp/en/imagebank/column/natsuedo)) |

- **Comidas:** tigela de soba (tigela escura, fio cinza, cebolinha); bolinho de arroz (triângulo branco, faixa preta); espetinho de três cores (rosa, branco, verde); batata-doce assada (casca roxa, miolo amarelo, [vendida desde uns 1793](https://www.nippon.com/en/japan-topics/g02454/)); tempurá no espeto; sushi de barraca (fatia sobre arroz, [anos 1820](https://www.nippon.com/en/japan-topics/g00962/)).
- **Galetos no serviço:** Castorocó (Obra) refaz o telhado de palha; Mariposocó (Plantio) cuida das amoreiras do bicho-da-seda; Vagaló, que vara a noite, vigia a torre e toca o sino.

### 1.5 Nomes e "oi"
- Mulher: Haru, Natsu, Kiku, Ume, Fumi, Tsuru, Some, Chiyo, Tama, Ito, Kinu, Mitsu
- Homem: Heisuke, Kichibei, Tarobei, Sakichi, Matsukichi, Tokubei, Kinji, Kyūsaku, Genzō, Jinpachi, Shinpachi, Yohei
- Nome de mulher com duas sílabas, às vezes com O- na frente ([Issendai](https://issendai.com/names/japanese-names/early-edo-womens-names/)); de homem com final -kichi, -saku ou -zaemon ([Issendai](https://issendai.com/names/japanese-names/edo-era-names/)), e também -bei. Gente comum não podia usar sobrenome oficialmente ([Myōji taitō](https://japanese-wiki-corpus.github.io/history/Myojitaito.html)): um nome só basta.
- Reserva, mulher: Kame, Shizu, Matsu, Kiyo, Toyo, Yasu, Hisa, Masa, Shige, Riyo, Hatsu, Fusa, Kuni, Nobu, Tsune, Suzu, Koto, Yuki
- Reserva, homem: Genbei, Rokubei, Seibei, Ihei, Kihei, Zenbei, Jinsuke, Kinsuke, Yosuke, Tasuke, Shōsuke, Kihachi, Yohachi, Tomekichi, Kumakichi, Shinkichi, Eikichi, Matsuzō
- **Konnichiwa** (con-ni-tchi-UÁ): "boa tarde", pedaço de uma frase que quer dizer "como vai você hoje?" ([Konnichiwa](https://en.wikipedia.org/wiki/Konnichiwa)).

### 1.6 Música, brincadeira e festa
Shamisen, de três cordas, da cultura popular das cidades ([Samurai Archives](https://samurai-archives.com/wiki/Shamisen)). Festa: hanami, o piquenique debaixo das cerejeiras; o morro de Asukayama abriu ao povo em 1737 ([Biblioteca da Dieta](https://ndl.go.jp/kaleido/e/entry/9/1.html)). Brinquedos: pião, pipa e hanetsuki, a peteca de pena com raquete ([Web Japan](https://web-japan.org/kidsweb/virtual/fukuwarai/fukuwarai01.html)).

### 1.7 Galo
O onagadori de Tosa tem cauda de 1,5 m a mais de 10 m e é monumento natural desde 1952 ([Onagadori](https://en.wikipedia.org/wiki/Onagadori)): vira pintura de biombo e um `galetocraft:galo_do_telhado` de cauda comprida. Brinquedo de papel machê (hariko) é arte popular ([Smithsonian](https://festival.si.edu/storied-objects/hariko-dolls)); em forma de galo, sem fonte.

### 1.8 Três erros
1. Torii ou corda sagrada de enfeite: eles marcam lugar sagrado ([Torii](https://en.wikipedia.org/wiki/Torii), [Shimenawa](https://en.wikipedia.org/wiki/Shimenawa)). Dois postes com duas travessas já parecem torii: use portão com telhadinho.
2. Quimono fechado ao contrário (direita por cima): é roupa de morto ([funeral japonês](https://en.wikipedia.org/wiki/Japanese_funeral)).
3. Todo mundo samurai, ninja ou gueixa, ou misturado com a China (dragão, lanterna vermelha, ponta de telhado virada).

## 2. China, aldeia Hakka (tulou)

Casa de clã em anel, taipa clara, telha escura, horta e chá em volta.

### 2.1 Arquitetura
- São 46 tulou na lista da UNESCO, dos séculos 15 a 20, redondos ou quadrados, virados para dentro, com até 800 moradores ([UNESCO](https://whc.unesco.org/en/list/1113/)).
- Taipa de 1,2 a 1,8 m, cozinha e despensa embaixo, quartos em cima, beiral de uns 2 m, porta única com moldura de granito, poço no pátio ([Fujian tulou](https://en.wikipedia.org/wiki/Fujian_tulou)). De 3 a 5 andares ([Tulou](https://www.wikiwand.com/en/articles/Tulou)).
- O mais famoso, Chengqilou, é de 1709, com quatro anéis e uns 400 quartos ([governo de Fujian](https://fujian.gov.cn/english/cultureandtravel/attractions/202501/t20250107_6619446.htm)). O diâmetro muda de 62,6 para 73 m conforme a fonte ([Tour Beijing](https://www.tour-beijing.com/blog/chengqilou-gaobei-tulou-cluster-fujian-tulou)).
- Casa das cinco fênix (Fuyulou, 1880): baixa na frente, alta no fundo, beirais em camadas como asas abertas ([China Discovery](https://www.chinadiscovery.com/fujian-tulou/yongding-tulou.html)).
- Ponte coberta de madeira: o povo senta, toma chá e se refresca ([UNESCO](https://ich.unesco.org/en/RL/traditional-design-and-practices-for-building-chinese-wooden-arch-bridges-02156)).

| Parte | Blocos |
|---|---|
| Parede | Por fora, taipa: miolo de cogumelo 4, `packed_mud` 1, com o alto em `calcite`; por dentro, galeria de `spruce_planks` |
| Telhado | `deepslate_tile_stairs` 4, `deepslate_brick_stairs` 2, `cobbled_deepslate_stairs` 1. Curva leve, perfil `b t e E`: abre na beira e fica em pé perto da cumeeira |
| Madeira | `stripped_dark_oak_log`, `stripped_spruce_log`, sem pintura vermelha |
| Janela e porta | Só nos andares de cima: `glass_pane` com `dark_oak_trapdoor`; `dark_oak_door` em moldura de `polished_andesite` |
| Piso e base | Pátio `cobblestone` com faixa de `stone_bricks`; quarto `spruce_planks`; base `cobblestone` 3, `mossy_cobblestone` 1, `andesite` 1 |
| Cerca | Muro baixo `cobblestone_wall`; horta com `bamboo_fence` |
| Luz | `lantern`; lanterna de papel com `shroomlight` |
| Rua e praça | Rua `cobblestone` 3, `packed_mud` 2, `mossy_cobblestone` 1; aro `polished_andesite`; roda `packed_mud` |
| Plantas | `bamboo`, `dark_oak_leaves`, `azalea` (chá em fileira), `fern`, `wildflowers` |

- **4 cores** (faixa / porta / pano): `spruce_planks` / `dark_oak_door` / azul; `stone_bricks` / `spruce_door` / preto; `mud_bricks` / `dark_oak_door` / verde; `bricks` / `mangrove_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Tulou quadrado pequeno | 17 × 17 × 14 | Três andares em volta de um pátio de 5 × 5, uma porta só, galeria de madeira por dentro |
| Casa das cinco fênix | 17 × 20 × 15 | Baixa na frente, alta no fundo, uma ala de cada lado como asa; sem o salão dos antepassados |
| Casa do oleiro | 13 × 20 × 10 | Casa baixa e, do lado, forno-dragão: túnel comprido de `bricks`; o de verdade sobe a ladeira a 10 a 16 graus, este sobe 4 blocos num aterro ([forno-dragão](https://en.wikipedia.org/wiki/Dragon_kiln)) |
| Casa do pátio de secar | 15 × 16 × 9 | Um andar em U; no pátio, peneiras de bambu com caqui secando ao sol ([China Daily](https://global.chinadaily.com.cn/a/202211/03/WS63637c45a310fd2b29e80239.html)) |

- **MARCO: o tulou redondo.** Anel de 19 de largura, 5 andares, uns 24 de altura, pátio de 7 no meio, uma porta, galerias de madeira em cada andar. É o maior prédio redondo do mapa, e dá para entrar e subir.
- **Praça e água:** laje de pedra em volta da roda; poço redondo de borda baixa (`stone_brick_wall`), peneiras de secagem no canto. **Porteira:** portão de pedra com telhadinho e dois bancos.
- **Resto:** ponte coberta com banco dos dois lados (19 × 17); casa de chá (17 × 18); cura na casa de ervas com gaveteiro (`barrel`, `chiseled_bookshelf`); terreiro murado de taipa; verdes: terraço de chá e pomar de caqui.

### 2.2 Bioma
`bamboo_jungle` (hoje do rio), `windswept_hills` e `windswept_forest` (da serra), `forest` (da fazenda), `old_growth_birch_forest` (sem vila hoje).

### 2.3 Gente

| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Camisa de algodão azul-escura ou preta com nós de pano, calça larga, chapéu de bambu, sandália de palha | Túnica lisa cinza ou azul até a canela, colete escuro |
| Mulher | Blusa azul comprida de manga larga, fechada perto da clavícula direita ([Culture Trip](https://theculturetrip.com/asia/china/articles/an-introduction-to-hakka-traditional-dress)), calça preta, avental; chapéu liangmao: disco chato de bambu, furo no meio, franja preta de uns 15 cm ([Liangmao](https://en.wikipedia.org/wiki/Liangmao), [V&A](https://collections.vam.ac.uk/item/O483024/liangmao-hat-unknown/)) | Blusa vinho ou azul-forte de debrum largo, coque com pente |
| Velho, velha | Jaqueta acolchoada azul, calça escura, bengala | Jaqueta vinho com nós de pano |
| Criança | Colete acolchoado vermelho, calça azul | O mesmo, com peteca ou papel recortado na mão |

- As mulheres Hakka em geral não enfaixavam os pés e trabalhavam na roça ([World History](https://worldhistory.us/?p=1553)): ponha mulher na taipa, na roça e na ponte. **Época:** do século 20 para cá, homem de cabelo curto. **Cabelo:** preto liso; mulher de coque baixo ou trança. **Pele:** AREIA, CLARA, MORENA, PARDA.
- **Estampa:** debrum de 1 pixel, nós de pano, flor miúda.
- **Não usar:** trança com testa raspada, imposta à força em 1645 ([Queue](https://en.wikipedia.org/wiki/Queue_%28hairstyle%29)); dragão de cinco garras e amarelo vivo, do imperador ([V&A](https://collections.vam.ac.uk/item/O14542/dragon-robe-unknown/)); roupa toda branca, de luto na família ([Dignity Memorial](https://www.dignitymemorial.com/memorial-services/funeral-traditions/chinese-funeral-etiquette-and-superstitions)); vestido justo de filme.

### 2.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Oleira da tigela de galo | `olaria` | Tigela de galo, vaso, bule |
| Moedora de chá | `botequim` | Chá moído na tigela, com amendoim e folha |
| Cozinheira de tofu | `quitutes` | Tofu recheado, arroz de broto de bambu |
| Quitandeiro | `bodega` | Caqui, broto, verdura seca, vela |
| Fazedor de guarda-chuva | `armarinho` | Guarda-chuva de papel: vareta de bambu, sumo de caqui e óleo de tungue ([Taiwan Today](https://taiwantoday.tw/AMP/culture/taiwan-review/140373/)) |
| Mestre de taipa | `ferraria` | Pá, pilão; ensina a planta da casa ao Castorocó (ideia) |
| Recortador de papel | `cordel` | Galo de papel vermelho, história |
| Vendedora de milho e farelo | `racao` | Milho, farelo, ração |

- **Comidas:** tofu recheado (três cubos creme com miolo marrom); chá moído na tigela, o lei cha (tigela marrom, caldo verde, grãos claros); arroz com broto de bambu (tigela branca, lascas amarelas); verdura seca com arroz (monte verde-escuro) ([cozinha Hakka](https://www.travelchinaguide.com/hakka-cuisine.htm)); caqui de Yongding (fruta laranja vista de lado, folha verde) ([Yongding](https://www.travelchinaguide.com/cityguides/fujian/yongding.htm)); bolinho de arroz no vapor, o hee pan (dois bolinhos cor-de-rosa) ([Hee pan](https://en.wikipedia.org/wiki/Hee_pan)).
- **Galetos no serviço:** Castorocó (Obra) soca a taipa; Salambrasa (Fogo) cuida do forno-dragão; Taturico (Mina) cava a argila. O Wukocó nasceu desta cultura: a vila conta a história dele, sem templo.

### 2.5 Nomes e "oi"
- Mulher: Xiulan, Yulan, Xiuying, Guiying, Guilan, Chunmei, Qiuju, Caiyun, Lianxiang, Meihua, Yuezhen, Xiaomei
- Homem: Qingshan, Heping, Dazhu, Daniu, Fusheng, Yongfu, Shuigen, Tiezhu, Jinshui, Wenbin, Guangming, Dashan
- Comuns de verdade, na grafia do mandarim: Xiulan, Yulan, Xiuying, Guiying ([Behind the Name](https://www.behindthename.com/bb/fact/5627983)); de roça, Daniu ("boi grande") e Dazhu ("pilar grande") ([nomes chineses](https://en.wikipedia.org/wiki/Chinese_given_name)). Fora nomes de política, moda nos anos 1950, como Jianguo e Weiguo ([The World of Chinese](https://theworldofchinese.com/2017/03/naming-trends-across-the-decades)), e Laifu e Wangcai, que são nome de cachorro (sem fonte).
- Reserva, mulher (as quatro primeiras são do mesmo relatório de nomes): Xiuzhen, Fengying, Yuzhen, Yuying, Guizhen, Guifang, Fenglan, Shulan, Shuying, Lanying, Yuehua, Chunlan, Qiulan, Dongmei, Caifeng, Jinlan, Aizhen, Shuixian
- Reserva, homem: Shuisheng, Huosheng, Linsheng, Jinsheng, Changsheng, Yongsheng, Tiansheng, Mugen, Yonglin, Fulin, Dafu, Dacheng, Qingquan, Qinghe, Wenlin, Wenliang, Zhiming, Guanghui
- **Ngi ho** em hakka (nhi-HÔ, com h soprado), **Nǐ hǎo** em mandarim (ni-HÁU): "você, bem" ([Omniglot](https://omniglot.com/language/phrases/hakka.php)).

### 2.6 Música, brincadeira e festa
Canto de montanha Hakka, improvisado na roça, sozinho ou em dupla, para aliviar o serviço; em Meixian há concurso ([Hakka hill song](https://en.wikipedia.org/wiki/Hakka_hill_song)): serve de desafio de canto entre galetos. Festa: a secagem de outono (shai qiu), quando a aldeia espalha a colheita em peneiras no telhado do tulou e torce por fartura ([China Daily](https://global.chinadaily.com.cn/a/202211/03/WS63637c45a310fd2b29e80239.html)). Brincadeira: jianzi, a peteca de pena de galo presa numa moeda, jogada com o pé ([Universidade de Hong Kong](https://learning.hku.hk/ccch9051/group-64/items/show/20)).

### 2.7 Galo
**A tigela de galo** (gongji wan) é o melhor achado da pesquisa: galo de rabo preto, peônia e folha de bananeira, criada por oleiros Hakka de Guangdong há mais de cem anos e feita também em Lampang, na Tailândia ([Rooster bowl](https://en.wikipedia.org/wiki/Rooster_bowl), [Google](https://doodles.google/doodle/celebrating-the-lampang-rooster-bowl/)). Pode ser a louça da vila inteira. Galo recortado em papel vermelho: "galo" soa como "boa sorte" ([Asian Art Museum](https://asianart.org/wp-content/uploads/2021/01/Hidden-Meanings-in-Chinese-Art.pdf)).

### 2.8 Três erros
1. Tratar o tulou como templo ou fortaleza secreta: é casa de muita família. O salão dos antepassados fica fora.
2. Trança, imperador, dragão e luta em tudo. Ponta de telhado muito virada (rabo de andorinha) é dos Hoklo, de casa oficial e templo ([Hoklo architecture](https://en.wikipedia.org/wiki/Hoklo_architecture)).
3. Em inglês, "coolie hat": a palavra é ofensa ([NPR](https://www.npr.org/sections/codeswitch/2013/11/25/247166284/a-history-of-indentured-labor-gives-coolie-its-sting)). Escreva "bamboo hat".

## 3. Índia, Rajastão

Cidade rosa de arenito no seco: poço em degraus, janelas de treliça, turbantes coloridos.

### 3.1 Arquitetura
- Poço em degraus: Chand Baori tem 13 níveis e 3.500 degraus, boca quadrada, 19,5 m de fundo ([governo da Índia](https://www.indianculture.gov.in/3d-Explorations/virtual-walkthrough)); outra fonte diz uns 30 ([Chand Baori](https://en.wikipedia.org/wiki/Chand_Baori)). Fica ao lado de um templo: copie só o poço.
- Fachada das janelas: Hawa Mahal, 1799, 953 balcõezinhos fechados (jharokha; o número muda conforme a fonte) de treliça de pedra (jali), que deixam o vento passar ([Hawa Mahal](https://en.wikipedia.org/wiki/Hawa_Mahal), [Sahapedia](https://www.sahapedia.org/hawa-mahal-more-just-breezy-affair)).
- Cada cidade tem sua cor: Jaipur rosa, Jodhpur azul, Jaisalmer dourada, Udaipur branca ([Outlook Traveller](https://www.outlooktraveller.com/explore/story/73006/4-coloured-coded-cities-of-rajasthan)).
- No deserto, cabanas redondas de tijolo de barro e palha ([Universidade de Sydney](https://openjournals.library.sydney.edu.au/SSSC/article/view/8056/8193)), juntas em volta de um pátio ([Story at Every Corner](https://storyateverycorner.com/villages-in-the-thar-desert/)) e frescas no calor ([Down To Earth](https://www.downtoearth.org.in/environment/earthen-embrace-rajasthans-thatched-mud-houses-provide-cool-comfort-from-scorching-heat)).

| Parte | Blocos |
|---|---|
| Parede | Cidade: `terracotta` 3, `pink_terracotta` 2, com filete branco de `calcite`. Cabana: `packed_mud` 3, `mud_bricks` 1 |
| Telhado | Terraço plano com mureta; beiral `smooth_red_sandstone_stairs`. Cabana: `mud_brick_stairs` 3, `bamboo_mosaic_stairs` 2, `spruce_stairs` 1 |
| Madeira | Viga `stripped_acacia_log`; coluna `cut_red_sandstone` |
| Janela e porta | Treliça `waxed_copper_grate` sobre `smooth_red_sandstone_slab`; `acacia_door`, `dark_oak_door` |
| Piso e base | `smooth_sandstone` com quadro de `polished_granite`; base `red_sandstone` 2, `cut_sandstone` 1 |
| Cerca | Mureta `terracotta` com capa `smooth_red_sandstone_slab`; no sítio, `acacia_fence` com `dead_bush` |
| Luz | `waxed_copper_lantern`, `lantern` |
| Rua e praça | Rua `packed_mud` 3, `smooth_sandstone` 2; praça `cut_red_sandstone` e `smooth_sandstone` em losango; roda `packed_mud` |
| Plantas | `acacia_leaves`, `orange_tulip`, `dead_bush`, `cactus`, `short_dry_grass` |

- **4 cores, as quatro cidades** (faixa / porta / pano): `pink_terracotta` / `acacia_door` / laranja; `light_blue_concrete` / `dark_oak_door` / amarelo; `cut_sandstone` / `jungle_door` / vermelho; `calcite` / `warped_door` / rosa.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Casa de pátio (haveli) | 15 × 18 × 14 | Dois andares em volta de um pátio de 5 × 5; balcão de treliça sobre a porta; terraço com dois quiosques de cúpula |
| Casa-loja de arcada | 11 × 17 × 12 | Arcos na calçada, loja aberta embaixo, janela de treliça em cima, terraço para soltar pipa |
| Sítio de cabanas | 17 × 17 × 8 | Três cabanas redondas (7, 7 e 5) em volta do pátio de barro, cerca de galho, cisterna redonda |
| Casa dourada | 13 × 17 × 13 | `cut_sandstone` e `chiseled_sandstone`, fachada em relevo, cama de corda no terraço |

- **MARCO: relógio de sol gigante** (Samrat Yantra, no observatório de Jaipur). O de verdade tem 27 m, é de uns 1734, lê a hora com erro de uns 2 segundos e fica entre 19 instrumentos de astronomia ([Jantar Mantar](https://en.wikipedia.org/wiki/Jantar_Mantar,_Jaipur)). No jogo: escada-rampa de 19 de fundo e 3 de largura, dois arcos de `smooth_sandstone` dos lados, quiosque no alto, 23 de altura. Clicar nele diz a hora do mundo.
- **Água: poço em degraus como pracinha** (17 × 17): pirâmide ao contrário, lances em zigue-zague de `smooth_red_sandstone_stairs`, água no fundo. Cabem 2 degraus para baixo; o resto sobe: borda de 3 de altura com escada por fora, e o poço parece ter 5 níveis. Vale o trabalho: é a cara desta vila.
- **Praça e porteira:** piso em losango, sombra de pano listrado; arco largo com dois balcõezinhos, sem figura.
- **Resto:** a fachada das janelas como loja de tecido, 5 andares na frente e pátio atrás (19 × 17); pousada de caravana (17 × 18); cura na casa de óleos e ervas; terreiro com fieiras de galinhos de pano; verdes: roça de milhete e canteiro de flor laranja.

### 3.2 Bioma
`savanna`, `savanna_plateau`, `badlands`, `desert` (hoje do sertão); `windswept_savanna` e `eroded_badlands` não têm vila.

### 3.3 Gente

| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Túnica curta cruzada branca, pano enrolado (dhoti), turbante liso de cor viva, sapato bordado de ponta | Túnica comprida, turbante de ondas diagonais (leheriya), faixa na cintura |
| Mulher | Saia rodada de barra larga (ghagra), blusa solta, véu leve de pintinhas (odhni em bandhani), pulseiras de laca | Saia mais cheia com barra amarela, véu vermelho e amarelo |
| Velho, velha | Branco com turbante colorido, bigode grisalho, bengala; velha de saia escura | Turbante de pintinhas |
| Criança | Túnica curta e calça; saia curta e trança com fita | Cores vivas, boneco de fio na mão |

- As peças vêm de [IIAD](https://www.iiad.edu.in/the-circle/traditional-attire-in-rajasthan-explore-the-rich-textile-heritage/) e [Culture Trip](https://theculturetrip.com/asia/india/articles/an-introduction-to-rajasthans-traditional-dress). O turbante é honra, e a cor muda com a região e a ocasião; branco e cáqui são de luto ([Pagri](https://en.wikipedia.org/wiki/Pagri_%28turban%29)).
- **Estampa:** pintinha em anel, onda diagonal, florzinha de carimbo em fundo branco (Sanganer) ou escuro (Bagru). **Pele:** MORENA, PARDA, CANELA, NEGRA. **Cabelo:** preto; mulher de trança comprida; bigode em alguns homens, não em todos.
- **Não usar:** marca na testa, cordão sagrado, om, suástica, roupa açafrão de monge, turbante sikh, faquir, encantador de cobra, marajá, nome de casta.

### 3.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Estampadora de carimbo | `armarinho` | Pano de Sanganer e Bagru, turbante |
| Ceramista azul | `olaria` | Vaso azul de Jaipur ([artesanato do Rajastão](https://rajras.in/ras/pre/rajasthan/art-culture/handicrafts/)) |
| Lapidadora de pedra | `garimpo` | Quartzo, ametista, pedra polida; em Jaipur ainda há artesão que lapida do jeito antigo ([GIA](https://www.gia.edu/gems-gemology/winter-2016-jaipur-india)) |
| Titereiro | `cordel` | Boneco de fio (kathputli), história |
| Doceiro | `quitutes` | Ghevar, kachori |
| Mercadora de especiaria | `raizes` | Pimenta, cúrcuma, cominho |
| Sapateiro e pulseireira | `bodega` | Sapato bordado, pulseira de laca, vela |
| Casa de chá | `botequim` | Chá com leite e especiaria |

- **Comidas:** bolinha assada com lentilha (tigela amarela, duas bolas douradas) ([dal baati](https://en.wikipedia.org/wiki/Dal_baati)); favo doce, o ghevar (disco dourado de furinhos, pistache); pimenta empanada (casquinha dourada, cabinho verde); pastel redondo de cebola (disco inchado); pão de milhete (disco marrom-cinza com manteiga) ([cozinha do Rajastão](https://en.wikipedia.org/wiki/Rajasthani_cuisine)); chá com especiaria (copinho de barro sem alça, fumaça) ([Kulhar](https://en.wikipedia.org/wiki/Kulhar)).
- **Galetos no serviço:** Quartzaló (Mina) corta pedra; Axococó (Rega) cuida da água do poço em degraus; Espinhocó (Plantio) cuida da roça seca.

### 3.5 Nomes e "oi"
- Mulher: Bhanwari, Gulab, Kesar, Champa, Chameli, Imarti, Badami, Asha, Kiran, Phooli, Nargis, Rehana
- Homem: Ratan, Moti, Heera, Bhanwar, Sohan, Roshan, Deepak, Amar, Anand, Jeevan, Salim, Rafiq
- Bhanwari é mamangava, Gulab rosa, Kesar açafrão, Ratan joia ([FirstCry](https://parenting.firstcry.com/articles/rajasthani-baby-girl-boy-names-with-meanings-npc/)). Muito nome indiano é de divindade: nada de Krishna, Lakshmi, Ram, Shiva, Ganesh. Nargis, Rehana, Salim e Rafiq são de família muçulmana, que também é do Rajastão. Fora Dhapu, Antima e Ramghani: são nomes de quem a família não queria, por já ter filhas demais ([News India Times](https://newsindiatimes.com/unveiling-deep-societal-issues-through-the-unusual-names-of-girls-in-rajasthan)).
- Reserva, mulher: Kanchan, Suman, Roshni, Sapna, Megha, Komal, Kavita, Mamta, Manju, Neelam, Poonam, Chandni, Sarita, Kusum, Lata, Sajni, Zarina, Rukhsana
- Reserva, homem: Dungar, Hemraj, Magan, Pannalal, Chandan, Badal, Sagar, Gulshan, Umang, Nihal, Prakash, Vinod, Naveen, Prem, Kamal, Sunil, Aslam, Iqbal
- **Khamma ghani** (CÂ-ma GÂ-ni), saudação da terra; a resposta é "Ghani khamma", e com "sa" no fim para os mais velhos ([Inditales](https://inditales.com/?p=30079)). A origem é discutida ([Rajput Info](https://rajput-info.blogspot.com/2018/06)).

### 3.6 Música, brincadeira e festa
Músicos Manganiyar e Langa, de família em família: kamaicha (rabeca), khartal (castanhola de madeira), dholak (tambor) ([Manganiar](https://en.wikipedia.org/wiki/Manganiar), [Google Arts](https://artsandculture.google.com/story/YAUxHbfg_k0gNA)). Festa: teatro de boneco de fio na praça. Brincadeira: pipa do terraço; em 14 de janeiro Jaipur inteira solta ([turismo da Índia](https://www.incredibleindia.gov.in/en/festivals-and-events/rajasthan/kite-festival)). Lá se usa linha cortante para derrubar a pipa dos outros ([Deccan Herald](https://www.deccanherald.com/features/kite-flying-here-serious-business-2469773)); a pipa do jogo só dança.

### 3.7 Galo
"Bell tota": fieira de passarinhos de pano recheado, com contas e um guizo na ponta, feita por artesãs ([Tilonia](https://www.tilonia.com/products/tiarbetoflof)). No jogo, fieira de galinhos de pano na porta das casas; o guizo já é item do mod.

### 3.8 Três erros
1. Religião de enfeite: marca na testa, om, divindade, o templo do lado do poço. A pintura branca de chão (mandana) também fica fora: é feita em festas e para receber os deuses em casa ([Mandana](https://en.wikipedia.org/wiki/Mandana_painting)).
2. Reduzir a Índia a marajá, elefante, cobra e pobreza.
3. Turbante de piada (caindo, roubado, em galeto) ou igual em todo mundo.

## 4. Mongólia, gers na estepe

Acampamento que se monta e desmonta: feltro branco, porta pintada, céu grande, nenhuma árvore.

### 4.1 Arquitetura
- O ger é parede de treliça, varas e feltro amarrado com corda; montar e desmontar é sempre serviço da família; patrimônio da UNESCO desde 2013 ([UNESCO](https://ich.unesco.org/en/RL/traditional-craftsmanship-of-the-mongol-ger-and-its-associated-customs-00872)). O comum tem uns 5 m de largura, e as fontes vão de 3,6 a 9 ([Yurt](https://en.wikipedia.org/wiki/Yurt), [Universidade de Washington](https://depts.washington.edu/silkroad/culture/dwellings/dwellings.html)).
- Porta para o sul, fogão no meio, lugar de honra no fundo. Não se pisa na soleira nem se passa entre as duas colunas ([Eternal Landscapes](https://eternal-landscapes.co.uk/the-mongolian-ger/), [National Geographic](https://www.nationalgeographic.org/encyclopedia/yurt/)).
- No século 13, um viajante mediu 20 pés entre as rodas de uma carroça que levava um ger inteiro, com 5 pés sobrando de cada lado, puxada por 22 bois ([Rubruck](https://depts.washington.edu/silkroad/texts/rubruck.html)).

| Parte | Blocos |
|---|---|
| Parede | Feltro: `mushroom_stem` 3, `calcite` 1; corda `brown_terracotta`; barra colorida no alto |
| Telhado | Cone baixo: `pale_oak_stairs` 4, `smooth_quartz_stairs` 2; coroa de `orange_terracotta` com `spruce_trapdoor` aberto no meio |
| Madeira | `stripped_spruce_log`; colunas pintadas de `orange_terracotta` |
| Janela e porta | Nenhuma janela, só a coroa; porta baixa: `acacia_door`, `warped_door`, `mangrove_door` |
| Piso e base | `spruce_planks` com `white_carpet`, `brown_carpet` e `orange_carpet` em desenho de chifre; anel de `spruce_slab` sobre `coarse_dirt` |
| Cerca | Curral `spruce_fence`, `spruce_fence_gate` |
| Luz | `lantern` em poste baixo; `campfire` no fogão do meio |
| Rua e praça | Trilha `dirt_path` 3, `coarse_dirt` 1, `grass_block` 1; aro de pedra baixa `andesite`; roda `packed_mud` |
| Plantas | `short_grass`, `tall_grass`, `cornflower`, `oxeye_daisy`, `wildflowers` |

- **4 cores** (barra e porta / pano): `orange_terracotta` e `acacia_door` / laranja; `blue_concrete` e `warped_door` / azul; `green_concrete` e `spruce_door` / verde; `red_terracotta` e `mangrove_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Ger da família | 13 × 17 × 8 | Um ger de 11, fogão no meio, duas camas, baú pintado; carrocinha e curral pequeno no quintal |
| Ger duplo | 17 × 20 × 8 | Um de 9 para dormir e um de 7 de cozinha, ligados por corredor de feltro; queijo secando ao sol no telhado ([Selena Travel](https://www.selenatravel.com/blog/a-country-made-of-milk)) |
| Casa de inverno | 13 × 19 × 9 | No acampamento de inverno há abrigo e curral construídos ([Kazato](https://dlc.dlib.indiana.edu/dlc/handle/10535/1882)); a casa baixa de tora com terra no telhado é desenho meu |
| Tenda de ofício | 13 × 18 × 9 | Toldo branco e azul na frente, ferramentas na sombra, ger de 7 atrás (desenho meu) |

- **MARCO: o ger gigante na carroça.** Estrado de 17 × 9 sobre seis rodas de 5 (`dark_oak_planks`, `spruce_trapdoor`), ger de 11 em cima, mastro com o `galetocraft:galo_do_telhado`, 18 de altura. Na planície se vê de longe. Os bichos do Minecraft ficam fora do jogo: quem puxa a carroça é galeto.
- **Praça e água:** grama batida, sem calçamento; poço de pedra com cocho comprido (`water_cauldron`, `stone_brick_slab`) e alavanca. **Porteira:** dois postes de 4 com `iron_chain` esticada no alto, lembrando a linha de amarrar cavalo dos acampamentos ([The Diplomat](https://thediplomat.com/2016/07/the-herding-life-in-mongolia/)).
- **Resto:** ger grande da música, de 15 (17 × 18); pátio do feltro, com rolo de lã puxado por galeto (19 × 17); cura no ger do leite quente; terreiro redondo com `hay_block` contra o vento; verdes: campo de flor e campo de jogos.

### 4.2 Bioma
`plains` (hoje da fazenda), `meadow` (da serra), `snowy_plains` (da colônia), `windswept_gravelly_hills` (sem vila). É o povo que mais muda a cara do começo do jogo, porque muita gente nasce na planície.

### 4.3 Gente

| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Deel marrom ou cinza, cruzado e abotoado do lado direito, faixa laranja enrolada na cintura, calça, bota de ponta virada | Deel de seda azul, verde ou vinho, faixa de cor contrária, chapéu de seis gomos |
| Mulher | Deel verde-escuro mais estreito, faixa, lenço na cabeça | Deel claro de barra bordada, trança, brinco |
| Velho, velha | Deel forrado com gola de pele de ovelha, gorro de feltro | Deel azul-escuro, colete sem manga |
| Criança | Deel curto de cor viva, gorro de orelha | Deel vermelho, fita no cabelo |

- As peças vêm de [Deel](https://en.wikipedia.org/wiki/Deel_%28clothing%29) e [Facts and Details](https://factsanddetails.com/central-asia/Mongolia/sub8_2c/entry-4590.html). Uma função só, a da roupa cruzada, veste Japão, China e Mongólia.
- **Estampa:** chifre em voluta e martelo em grega ([Horseback Mongolia](https://mongolia-trips.com/mongolian-ornaments)). Nunca o nó sem fim, que é emblema budista ([Endless knot](https://en.wikipedia.org/wiki/Endless_knot)). **Pele:** AREIA, CLARA, MORENA, PARDA, com bochecha corada de leve. **Cabelo:** preto liso; mulher de uma ou duas tranças; homem de cabelo curto.
- **Não usar:** armadura, Gêngis Khan, estandarte de crina, fantasia de xamã, faixa azul khadag, caçador com águia (é costume dos cazaques do oeste do país: [Google Arts](https://artsandculture.google.com/story/_wUxkHYlDdsjLQ)).

### 4.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Feltreira | `armarinho` | Feltro, tapete costurado ([Museu de Cambridge](https://collections.maa.cam.ac.uk/objects/485015)) |
| Marceneiro de ger | `ferraria` | Porta pintada, vara; ensina a planta do ger ao Castorocó (ideia) |
| Queijeira | `bodega` | Queijo seco, nata, leite |
| Cozinheira de trouxinha | `quitutes` | Buuz, khuushuur |
| Pastor | `racao` | Feno, ração, corda |
| Tenda do chá | `botequim` | Chá com leite e sal |
| Rabequeiro | `cordel` | Morin khuur, canção comprida |
| Ervateira | `raizes` | Erva da estepe |

- **Comidas:** trouxinha no vapor, o buuz (bolinha branca franzida em cima); pastel frito, o khuushuur (dourado, borda trançada); biscoito frito, o boortsog (três losangos dourados); queijo seco, o aaruul (quadradinhos creme num fio); chá com leite e sal (tigela de madeira, líquido creme); nata (tigela azul, disco branco dobrado). Fontes: [Universidade Nacional da Austrália](https://mongoliainstitute.anu.edu.au/content-centre/article/series/white-foods) e [Wikibooks](https://en.wikibooks.org/wiki/Cookbook:Cuisine_of_Mongolia).
- **Galetos no serviço:** Castorocó (Obra) monta e desmonta o ger; Morcegalo (Carga) leva o feltro e, como vara a noite, fica de vigia; Faíscocó (Fogo) cuida do fogão.

### 4.5 Nomes e "oi"
- Mulher: Sarnai, Tsetseg, Altantsetseg, Narantsetseg, Solongo, Oyuun, Nomin, Enkhtuya, Bayarmaa, Uyanga, Saran, Odval
- Homem: Bat-Erdene, Ganzorig, Ganbold, Bold, Chuluun, Tulga, Otgon, Zorig, Bayar, Enkhbold, Batbold, Sükh
- Tsetseg é flor, Altantsetseg flor de ouro ([nomes mongóis](https://en.wikipedia.org/wiki/Mongolian_name)). Muito nome comum é de divindade tibetana: fora Damdin, Dulma, Dorj. Também fora Temüjin, Börte, Khulan.
- Reserva, mulher: Narantuya, Sarantuya, Sarangerel, Narangerel, Odgerel, Gerelmaa, Tuya, Bolormaa, Ariunaa, Khongorzul, Oyuunchimeg, Erdenechimeg, Enkhjargal, Tungalag, Uurtsaikh, Sarantsetseg, Möngöntsetseg, Zolzaya
- Reserva, homem: Baatar, Batsaikhan, Batzorig, Boldbaatar, Chinbat, Chinzorig, Enkhbat, Otgonbayar, Erdenebat, Ganbaatar, Ganbat, Gansükh, Gantulga, Jargal, Mönkhbat, Mönkhbayar, Naranbaatar, Tömörbaatar
- **Sain baina uu?** (SÉM BÉ-nu), Сайн байна уу?: "você está bem?"; responde-se "Sain" ([Omniglot](https://omniglot.com/language/phrases/mongolian.php)).

### 4.6 Música, brincadeira e festa
Morin khuur (rabeca de cabeça de cavalo), canto comprido e canto de garganta aparecem no Naadam, a festa de julho com corrida, luta e arco ([UNESCO](https://ich.unesco.org/en/RL/naadam-traditional-festival-00395)). Brincadeira: ossinhos atirados com o dedo num alvo ([UNESCO](https://ich.unesco.org/en/RL/mongolian-knuckle-bone-shooting-00959)).

### 4.7 Galo
Os rebanhos da estepe são cinco: cavalo, camelo, iaque com vaca, ovelha e cabra ([Eternal Landscapes](https://www.eternal-landscapes.co.uk/the-five-snouts-of-mongolias-herders/)). Galinha não está na conta: na vila, o galeto é a novidade que chegou de carroça. A ave entra pelos doze animais do calendário ([Mongolian Store](https://mongolianstore.com/?p=10499)) e pelos quebra-cabeças de madeira de encaixe, que têm forma de bicho ([Atlas Obscura](https://www.atlasobscura.com/places/international-intellectual-museum)): um galo de encaixar é o brinquedo da vila.

### 4.8 Três erros
1. Monte de pedra com fitas (ovoo) e faixa azul de enfeite: são sagrados ([Ovoo](https://en.wikipedia.org/wiki/Ovoo)).
2. Horda bárbara e Gêngis Khan em todo canto. É gente de rebanho, música e cidade.
3. Em português, "mongol" e "mongoloide" viraram insulto contra quem tem síndrome de Down; a OMS largou o termo em 1965, a pedido da Mongólia ([Wikipédia](https://en.wikipedia.org/wiki/Mongolian_idiocy)). Escreva "da Mongólia" ou "da estepe".

## 5. Sudeste Asiático (Tailândia, Vietnã, Filipinas, Indonésia)

Vila de encontro na beira do arrozal: quatro casas, cada uma de um país, com gente daquele país dentro.

### 5.1 Arquitetura
- **Tailândia:** casa de madeira a 2 m ou mais do chão, telhado íngreme, módulos juntos num terraço ([Thailand Foundation](https://thailandfoundation.or.th/?p=530402), [casa tailandesa](https://en.wikipedia.org/wiki/Traditional_Thai_house)).
- **Filipinas:** bahay kubo, a "casa cubo", sobre postes; no vão de baixo ficam ferramentas e criação ([Bahay kubo](https://en.wikipedia.org/wiki/Bahay_kubo), [Seasia](https://seasia.co/2026/10/04/the-bahay-kubo-a-filipino-traditional-house-designed-for-the-tropical-climate)).
- **Vietnã:** Hội An, porto de casas-loja de madeira dos séculos 15 a 19 ([UNESCO](https://whc.unesco.org/en/list/948)), famoso pelas lanternas de seda ([National Geographic](https://www.nationalgeographic.com/travel/article/explore-how-contemporary-hoi-ans-creative-scene-is-lighting-up-vietnam)).
- **Indonésia:** a casa grande Minangkabau (rumah gadang) tem telhado de pontas como chifres e passa de mãe para filha ([Rumah gadang](https://en.wikipedia.org/wiki/Rumah_Gadang)); na frente, celeiros sobre postes ([Rangkiang](https://en.wikipedia.org/wiki/Rangkiang)).
- Terraços de arroz dos Ifugao, nas Filipinas, que seguem a curva dos morros; a UNESCO fala em 2.000 anos ([UNESCO](https://whc.unesco.org/en/list/722/)).

| Parte | Blocos |
|---|---|
| Parede | Bambu trançado `bamboo_mosaic`, `bamboo_planks`; teca `mangrove_planks`, `jungle_planks`; Vietnã `yellow_terracotta` |
| Telhado | Folha de palmeira: `mud_brick_stairs` 3, `spruce_stairs` 2, `jungle_stairs` 1. Telha: `brick_stairs` 3, `granite_stairs` 1. Chifres: `dark_oak_stairs` |
| Madeira | Postes de 3: `stripped_jungle_log`, `stripped_mangrove_log`, `bamboo_block` |
| Janela e porta | `bamboo_trapdoor`, `jungle_trapdoor`; `bamboo_door`, `mangrove_door` |
| Piso e base | `bamboo_planks`, `jungle_planks`, esteira `bamboo_mosaic_slab`; pedra sob o poste `mossy_cobblestone` |
| Cerca | `bamboo_fence`, `jungle_fence` |
| Luz | `lantern`; seda: `ochre_froglight`, `pearlescent_froglight`, `verdant_froglight` |
| Rua e praça | Na água, passarela de `bamboo_planks` e `jungle_slab`; na terra, `mud_bricks` 3, `packed_mud` 1; roda `packed_mud` |
| Plantas | `bamboo`, `jungle_leaves`, `lily_pad`, `mangrove_roots`; arroz: `wheat` em `farmland` entre canais |

- **4 cores, uma por país** (faixa / porta / pano): Tailândia `mangrove_planks` / `mangrove_door` / azul; Filipinas `bamboo_planks` / `bamboo_door` / verde; Vietnã `yellow_terracotta` / `dark_oak_door` / amarelo; Indonésia `dark_oak_planks` / `jungle_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Tailândia: casa de teca | 15 × 18 × 14 | Duas casinhas de telhado íngreme e um terraço entre elas, tudo a 3 do chão; tábua curva na empena |
| Filipinas: bahay kubo | 11 × 15 × 12 | Cubo de 7 × 8 a 3 do chão, telhado alto de folha; o vão cercado de bambu é **o poleiro dos galetos** |
| Vietnã: casa-loja | 7 × 20 × 10 | Estreita e funda, sem janela dos lados, pátio no meio ([casas de Hội An](https://heritagevietnamairlines.com/en/heritage-houses/)); parede amarela ([Culture Trip](https://theculturetrip.com/asia/vietnam/hoi-an/articles/hoi-an-exploring-vietnams-yellow-city)), lanternas de seda, loja na frente, cozinha no fundo |
| Indonésia: casa de chifres | 13 × 17 × 15 | Um lance só, telhado em sela de pontas viradas, parede de madeira com friso de folha |

- **MARCO: roda d'água gigante de bambu.** Rodas assim sobem a água do rio até os terraços dos Thai, Muong, Nùng e Tày, nas montanhas do Vietnã ([VNA](https://vietnam.vnanet.vn/english/long-form/a-living-tradition-the-water-wheels-of-vietnams-thai-people-448765.html), [Nhân Dân](https://en.nhandan.vn/unique-bamboo-waterwheels-in-lai-chau-post109452.html)). No jogo: 17 de diâmetro, 3 de largura, copos de bambu na borda, calha no alto levando água para a praça, 20 de altura.
- **Praça e água:** terra batida e sombra; tanque com calha de bambu e jarros (`decorated_pot`). **Porteira:** arco de bambu raspado em cachos, o singkaban das Filipinas ([Inquirer](https://newsinfo.inquirer.net/1163105/singkaban-festival-gets-rolling-in-bulacan)).
- **Vila de um país só: eu começaria pelo Vietnã** (`vietna`), de onde já vêm o marco, a gravura de galo e os bonecos na água. Casas: a casa-loja; a casa de três vãos do norte, com o do meio maior (15 × 15 × 8, sem o altar dos antepassados) ([VinWonders](https://vinwonders.com/en/wonderpedia/news/vietnamese-houses-things-to-know-about-tradition-and-architecture/)); a casa sobre estacas dos Tày (13 × 17 × 11) ([Vietnam Airlines](https://www.vietnamairlines.com/en/useful-information/travel-guide/traditional-vietnamese-house)); a casa de folha de nipa do delta (11 × 13 × 8) ([Universidade de Cần Thơ](https://ctujs.ctu.edu.vn/index.php/ctujs/article/download/843/693/5320)). Praça com figueira grande e poço ([Seasia](https://seasia.co/2026/02/11/vietnams-ancient-villages-where-banyan-trees-bamboo-gates-and-craft-traditions-preserve-the-nations-soul)), entrada com portão de arco coberto ([VietnamNet](https://vietnamnet.vn/en/the-village-gates-in-vietnam-culture-E141740.html)). Quatro cores (faixa / porta / pano): `yellow_terracotta` / `dark_oak_door` / amarelo; `bricks` / `mangrove_door` / vermelho; `warped_planks` / `warped_door` / azul; `bamboo_planks` / `jungle_door` / verde. Filipinas, Tailândia e Indonésia vêm depois.
- **Resto:** rumah gadang inteira com dois celeiros (19 × 17); mercado sobre a água (17 × 18); cura na casa de ervas; terreiro no vão da casa; verdes: arrozal de quatro degraus e coqueiral.

### 5.2 Bioma
`jungle`, `sparse_jungle`, `swamp`, `mangrove_swamp` (hoje do rio). As passarelas da vila do rio servem.

### 5.3 Gente

| País | Homem | Mulher | Velho e criança |
|---|---|---|---|
| Tailândia | Camisa índigo ([mo hom](https://en.wikipedia.org/wiki/Mo_hom)), pano xadrez na cintura ([pha khao ma](https://thailandfoundation.or.th/?p=529070)), calça larga. Festa: camisa branca | Blusa clara, saia-tubo com barra (pha sin). Festa: barra larga, flor no cabelo | Velho com o xadrez no ombro; criança de camisa índigo |
| Vietnã | [Áo bà ba](https://en.wikipedia.org/wiki/%C3%81o_b%C3%A0_ba) preto ou marrom, dois bolsos, calça preta. Festa: túnica comprida azul | Áo bà ba, lenço xadrez, chapéu cônico (nón lá). Festa: túnica comprida lisa | Velha de coque e marrom; criança de camisa clara |
| Filipinas | Camisa solta, calça dobrada, chapéu [salakot](https://en.wikipedia.org/wiki/Salakot). Festa: camisa clara fina bordada | Blusa e saia xadrez. Festa: blusa de manga larga, saia listrada | Velho de camisa branca; criança de camiseta e calção |
| Indonésia | Camisa e sarongue de batik (fora dos desenhos da corte) | [Kebaya](https://ich.unesco.org/en/RL/kebaya-knowledge-skills-traditions-and-practices-02090) e sarongue; festa: kebaya bordada | Velha de xale; criança de sarongue curto |

- **Estampa:** xadrez de 3 pixels; flor, folha e nuvem no batik. Parang, kawung e outros desenhos eram só da corte de Java: não use ([Australian Museum](https://australian.museum/learn/cultures/international-collection/balinese/batik-the-forbidden-designs-of-java/)). **Pele:** CLARA, MORENA, PARDA, CANELA. **Cabelo:** preto, liso ou ondulado; coque baixo, ou solto com flor.
- **Não usar:** Buda, roupa de monge, coroa de dançarina, punhal keris, cocar, tatuagem de povo, farda, "caçador de cabeças".

### 5.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Plantadora de arroz (Filipinas) | `racao` | Arroz, farelo, ração |
| Barqueira do mercado (Tailândia) | `bodega` | Fruta, corda, vela |
| Oleira da tigela de galo (Tailândia) | `olaria` | Tigela de Lampang, jarro |
| Fazedora de batik (Indonésia) | `armarinho` | Pano, sarongue, faixa |
| Trançador de rotim (Filipinas) | `ferraria` | Cesto, armadilha de peixe, bola de rotim |
| Gravador de Đông Hồ (Vietnã) | `cordel` | Gravura de galo, história |
| Modelador de tò he (Vietnã) | `quitutes` | Bichinho de massa de arroz, klepon |
| Casa do café (Vietnã) | `botequim` | Café de filtro com leite condensado ([Vietnam Airlines](https://www.vietnamairlines.com/vn/en/useful-information/travel-guide/vietnamese-drip-coffee)) |

- **Comidas:** arroz doce com manga (Tailândia; monte branco, três fatias amarelas; [Will Fly for Food](https://www.willflyforfood.net/thai-desserts/)); arroz na folha, o suman (Filipinas; rolinho verde amarrado; [TasteAtlas](https://www.tasteatlas.com/best-rated-dishes-with-glutinous-rice)); panqueca crocante, a bánh xèo (Vietnã; dobrada, amarela, camarão rosa; [Bánh](https://en.wikipedia.org/wiki/B%C3%A1nh)); bolinho de coco, o klepon (Indonésia; três bolinhas verdes com coco branco; [Klepon](https://en.wikipedia.org/wiki/Klepon)); espetinho com amendoim, o sate (Indonésia; dois espetos, molho marrom; [molho de amendoim](https://en.wikipedia.org/wiki/Peanut_sauce)); sopa de macarrão de arroz, o phở (Vietnã; tigela branca, fio claro, folha verde; [Pho](https://en.wikipedia.org/wiki/Pho)).
- **Galetos no serviço:** Libelocó (Rega) gira a roda d'água; Carangocó (Pesca) tira peixe do arrozal alagado; Castorocó (Obra) levanta poste e degrau de terraço.

### 5.5 Nomes e "oi"
- Mulher: Malee, Dao, Ploy, Lan, Mai, Hoa, Ligaya, Luningning, Marikit, Melati, Sari, Wati
- Homem: Somchai, Anan, Niran, Minh, Sơn, Hải, Isagani, Bayani, Danilo, Budi, Slamet, Joko
- De três em três: Tailândia, Vietnã, Filipinas, Indonésia. Lan é orquídea, Mai flor de damasqueiro, Sơn montanha, Hải mar ([nomes vietnamitas](https://www.behindthename.com/names/language/vietnamese)); Ligaya alegria, Bayani herói ([nomes tagalos](https://www.behindthename.com/names/usage/tagalog)); Slamet é "a salvo", Joko "rapaz" ([nomes javaneses](https://behindthename.com/names/usage/javanese)). Fora Tala, Dewi, Sri, Hùng (divindade ou rei).
- Reserva do Vietnã, mulher (com Lan, Mai e Hoa, 30): Châu, Cúc, Đào, Diệp, Hạnh, Hiền, Hồng, Huệ, Hương, Liên, Loan, Ngân, Ngọc, Nhung, Oanh, Phương, Quỳnh, Sen, Thảo, Thu, Thúy, Trâm, Trang, Tuyết, Uyên, Vân, Yến
- Reserva do Vietnã, homem (com Minh, Sơn e Hải, 30): An, Bảo, Bình, Cường, Đông, Đức, Giang, Hiếu, Hòa, Khánh, Khoa, Kiên, Lâm, Long, Nam, Nghĩa, Phong, Quân, Quang, Tâm, Thành, Thắng, Tiến, Trung, Tuấn, Tùng, Vinh. Dũng e Phúc ficaram fora: em inglês, sem o acento, viram piada
- **Sawatdee** (sa-uát-DÍ), Tailândia: "bem-estar", palavra criada nos anos 1930 e oficial em 1943 ([The Nation](https://www.nationthailand.com/life/art-culture/40051517)); mulher termina com "khâ", homem com "khráp" ([Thailand Foundation](https://thailandfoundation.or.th/how-to-use-krub-and-kha-in-the-thai-language/)). **Xin chào** (sin TCHÀO), Vietnã. **Kumusta?** (cu-mus-TÁ), Filipinas: "como vai?". **Apa kabar?** (Á-pa CÁ-bar), Indonésia: ao pé da letra, "que notícia?" ([Omniglot](https://www.omniglot.com/language/phrases/hello2.htm)).

### 5.6 Música, brincadeira e festa
Angklung: chocalho de bambu com uma nota só, tocado em grupo, uma nota por pessoa ([UNESCO](https://ich.unesco.org/en/RL/00393)); cabe certinho numa bandinha de galetos. Brincadeira: bola de rotim que não pode cair, só com o pé ([sepak takraw](https://en.wikipedia.org/wiki/Sepak_takraw), [sipa](https://en.wikipedia.org/wiki/Sipa)). Festa: teatro de bonecos na água ([bonecos na água](https://en.wikipedia.org/wiki/Water_puppetry)) e tinikling, a dança entre varas de bambu que imita uma ave ([Tinikling](https://en.wikipedia.org/wiki/Tinikling)).

### 5.7 Galo
Gravura de galo de Đông Hồ, em papel com brilho de concha e tinta natural ([Dong Ho](https://en.wikipedia.org/wiki/Dong_Ho_painting)); a arte entrou na lista de salvaguarda urgente em dezembro de 2025 ([UNESCO](https://ich.unesco.org/en/USL/craft-of-making-dong-ho-folk-woodblock-printings-01737)). Galinho de tò he, massa de arroz colorida no palito ([Tò he](https://en.wikipedia.org/wiki/T%C3%B2_he)). A tigela de galo de Lampang liga esta vila à dos Hakka.

### 5.8 Três erros
1. Buda como enfeite, em roupa ou no chão: é ofensa séria na Tailândia ([The World](https://theworld.org/stories/2021/03/09/thai-organization-s-crusade-against-blaspheming-buddha)).
2. Casa, roupa e nome de países misturados na mesma pessoa.
3. Ligar a Rinha às brigas de galo de verdade da região (aposta, lâmina, os nomes locais): a do jogo não tem sangue nem aposta.

## 6. Pérsia e mundo árabe (Irã, Iêmen, Marrocos)

Cidade de caravana: barro claro, sombra, água escondida no pátio, feira coberta. Cada casa é de um país.

### 6.1 Arquitetura
- **Irã:** Yazd é cidade de terra, com água de canais subterrâneos (qanat), torres de vento e casas de pátio, alguns rebaixados; UNESCO, 2017 ([UNESCO](https://whc.unesco.org/en/list/1544)). A torre mais alta, a do jardim Dowlatabad, tem 33,8 m ([Dowlatabad](https://en.wikipedia.org/wiki/Dowlatabad_Garden)) e oito lados ([universidade de Praga](https://tzb.fsv.cvut.cz/files/vyuka/se20/web/iran/6.html)).
- **Iêmen:** as casas-torre de Saná são de terra, tijolo e friso de gesso branco ([Middle East Eye](https://www.middleeasteye.net/discover/yemen-sanaa-old-city-threatened-war-neglect)); embaixo, quase sem janela, depósito e bicho ([Architecture of Yemen](https://en.wikipedia.org/wiki/Architecture_of_Yemen)); sobre a janela, meio círculo de vidro colorido em gesso, a qamariya ([Yemen Times](https://yementimes.com/?p=63085)).
- **Marrocos:** Aït Ben Haddou é uma aldeia de terra com torres nos cantos, celeiro de todos e pousada de caravana ([UNESCO](https://whc.unesco.org/en/list/444/)). O riad é liso por fora, quase sem janela, com pátio e fonte dentro ([Riad](https://en.wikipedia.org/wiki/Riad_%28architecture%29)).

| Parte | Blocos |
|---|---|
| Parede | Irã: miolo de cogumelo 3, `packed_mud` 1. Iêmen: `stone_bricks` embaixo; em cima `bricks` 2, `mud_bricks` 1, friso `calcite`. Marrocos: `terracotta` 2, `packed_mud` 2 |
| Telhado | Terraço plano com mureta; beiral `mud_brick_stairs` 4, `sandstone_stairs` 1; pátio marroquino com beiral `dark_prismarine_stairs` |
| Madeira | `stripped_oak_log`, `dark_oak_planks` |
| Janela e porta | Treliça `dark_oak_trapdoor`; meio círculo de `orange_stained_glass_pane`, `light_blue_stained_glass_pane`, `lime_stained_glass_pane`; `dark_oak_door`, `warped_door` |
| Piso e base | Pátio com quadro de `cyan_glazed_terracotta` e `white_glazed_terracotta`; sala `smooth_sandstone` com tapete; base `stone_bricks` 2, `cobblestone` 1 |
| Cerca | Muro `mud_bricks` com capa `mud_brick_slab` |
| Luz | `waxed_copper_lantern`, `lantern` |
| Rua e praça | Rua `packed_mud` 3, `smooth_sandstone` 1, coberta de viga e pano (`white_wool`, `orange_wool`); aro `mud_bricks`; roda `packed_mud` |
| Plantas | Tamareira de `jungle_log` e `jungle_leaves`; romã `flowering_azalea`; `rose_bush`; hortelã `fern` |

- **4 cores** (faixa / porta / pano): Irã `cyan_glazed_terracotta` / `warped_door` / ciano; Iêmen `calcite` / `dark_oak_door` / branco; riad `white_terracotta` / `warped_door` / azul; oásis `terracotta` / `jungle_door` / vermelho.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Irã: casa de pátio | 17 × 20 × 14 | Pátio 2 abaixo da rua (o que o chão de hoje deixa), com tanque e romãs; sala aberta em arco; torre de vento pequena |
| Iêmen: casa-torre | 9 × 11 × 27 | Seis andares; pedra sem janela embaixo; friso branco em cada andar; vidro colorido; a sala boa no alto |
| Marrocos: riad | 15 × 17 × 11 | Lisa por fora, uma porta só; dentro, fonte, dois canteiros compridos e galeria em cima |
| Marrocos: casa do oásis | 13 × 17 × 14 | Quatro torres de canto que afinam, topo em dentes, risco geométrico no barro |

- **MARCO: torre de vento em tamanho real.** Pavilhão de 17 × 17 com tanque dentro, torre de oito lados com 9 de largura, 34 de altura, fendas compridas em todas as faces. Sem varanda, cúpula nem ponta no alto: assim ninguém confunde com minarete. Embaixo dela venta (poeira de vento e galeto de Ar descansando).
- **Praça e água:** sombra de pano; fonte baixa de ladrilho na pracinha; cisterna com cúpula, escada que desce 2 e torre de vento, que guarda água fria ([torres e cisternas](https://cleantechnica.com/2018/04/28/yakhchals-ab-anbars-wind-catchers-passive-cooling-refrigeration-technologies-of-greater-iran-persia)). **Porteira:** arco simples entre duas torres de taipa.
- **Terreiro: torre dos pombos.** Em volta de Isfahan há torres redondas de tijolo de barro, de uns 18 a 20 m ou mais, com milhares de ninhos por dentro; o esterco adubava os melões ([Archnet](https://www.archnet.org/sites/2888), [AramcoWorld](https://archive.aramcoworld.com/issue/201102/castles.of.the.fields.htm)). É o galinheiro perfeito: 13 de largura, 14 de altura, nichos na parede, e os galetos rendem adubo.
- **Vila de um país só: eu começaria pela Pérsia** (`persia`), dona do marco, da torre dos pombos, do tapete de galinhas e das festas. Casas: a casa de pátio; a casa de barro vermelho de Abyaneh, com balcão de madeira ([Abyaneh](https://en.wikipedia.org/wiki/Abyaneh)), onde o telhado de uma é o quintal da outra (11 × 17 × 11) ([Tehran Times](https://www.tehrantimes.com/news/436381/Tehran%20Times)); a casa do norte chuvoso, com varanda alta ([Iran Daily](https://newspaper.irandaily.ir/8002/7/20425)) e telhado de palha de arroz ([Iranica](https://www.iranicaonline.org/articles/gilan-xii-rural-housing/)) (13 × 15 × 11); a tenda preta de pelo de cabra dos nômades (13 × 13 × 6) ([Iranica](https://www.iranicaonline.org/articles/tent-cador-i-general-survey/)). Quatro cores: `cyan_glazed_terracotta` / `warped_door` / ciano; `red_terracotta` / `jungle_door` / vermelho; `blue_glazed_terracotta` / `dark_oak_door` / azul; `orange_terracotta` / `oak_door` / açafrão. Marrocos e Iêmen vêm depois.
- **Resto:** feira coberta com oito bancas e luz por furos no teto (19 × 17); pousada de caravana (17 × 18); cura no banho de vapor (hammam), que também era ponto de encontro ([Hammam](https://en.wikipedia.org/wiki/Hammam)); verdes: tamareiral e jardim de romã com um canal só (dois canais cruzados desenham uma cruz).

### 6.2 Bioma
`desert`, `badlands`, `wooded_badlands` (hoje do sertão); `eroded_badlands` e `windswept_savanna` não têm vila.

### 6.3 Gente

| País | Homem | Mulher | Velho e criança |
|---|---|---|---|
| Irã | Camisa clara, colete, calça larga, faixa, gorro de feltro, sapato de pano ([Leiden](https://trc-leiden.nl/trc-digital-exhibition/index.php/beyond-the-chador-regional-dress-from-iran/item/258-6-southwestern-mountains-of-iran)) | Qashqai: saias franzidas em camadas, túnica com fenda dos lados, casaquinho, lenço claro ([Iranica](https://www.iranicaonline.org/?p=9832)) | Velho de colete de feltro; menina de saia rodada |
| Iêmen | Saia-canga listrada (futa, ma'awaz), camisa, pano enrolado na cabeça ([roupa do Iêmen](https://nationalclothing.org/middle-east/41-yemen/58-yemeni-traditional-dress-yemen-is-a-country-with-a-remarkably-diverse-fashion.html)) | Vestido colorido; na roça, chapéu alto de palha de tamareira ([Madhalla](https://en.wikipedia.org/wiki/Madhalla)) | Velho de xale; criança de canga curta |
| Marrocos | Djellaba de capuz, lisa ou de listra fina, babucha ([Djellaba](https://en.wikipedia.org/wiki/Jellaba)) | No norte, pano listrado vermelho e branco na cintura e chapéu de palha com pompons de lã ([mendil](https://www.moroccancorridor.com/blogs/the-label/mendil-masterpiece-of-weaving-in-the-jbala-region)) | Velho de djellaba crua; criança de túnica curta |

- **Festa:** a mesma roupa em cor mais viva; Marrocos com túnica comprida e cinto (caftan); Irã com barra brilhante. **Estampa:** listra fina, losango, galinha de tapete. Estrela de oito pontas só como ladrilho de canto e sem bolinha no meio, porque com ela vira marca do Alcorão ([Rub el Hizb](https://en.wikipedia.org/wiki/Rub_el_Hizb)).
- **Pele:** todas, de AREIA a RETINTA. **Cabelo:** do preto ao castanho, liso a crespo; barba em alguns homens. Metade das mulheres com lenço, metade sem, e nenhum texto comenta isso.
- **Não usar:** punhal jambiya, cimitarra, véu de rosto como mistério, dança do ventre, harém, gênio de lâmpada, tapete voador, xeique, mão de Fátima, minarete.

### 6.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Cavador de qanat (Irã) | `garimpo` | Pedra, balde, lamparina. Os muqanni cavam em dupla, com molinete, e acertam o rumo por duas lamparinas ([Qanat](https://www.worldhistory.org/qanat/)) |
| Tecelã do tapete de galinhas (Irã) | `armarinho` | Tapete, pano |
| Ladrilheiro de zellige (Marrocos) | `olaria` | Ladrilho, vaso ([National Geographic](https://www.nationalgeographic.com/travel/article/inside-guide-fez-moroccos-historic-second-city)) |
| Caldeireiro de cobre (Marrocos) | `ferraria` | Tacho e lanterna; a praça deles em Fez martela até hoje ([Barceló](https://www.barcelo.com/guia-turismo/en/morocco/fez/things-to-do/medina-fez/)) |
| Contador de histórias (Marrocos) | `cordel` | História de roda, como na praça Jemaa el-Fna ([UNESCO](https://ich.unesco.org/en/RL/cultural-space-of-jemaa-el-fna-square-00014)) |
| Mercadora de especiaria (Irã) | `raizes` | Açafrão, água de rosas, cominho |
| Vendedora de tâmara (Marrocos) | `bodega` | Tâmara, romã, vela, corda |
| Cafeteiro de Moca (Iêmen) | `botequim` | Café e chá de casca de café; o porto de Moca deu nome à bebida ([JSTOR Daily](https://daily.jstor.org/why-coffee-is-sometimes-called-mocha/)) |

- **Comidas:** tâmaras (três, marrons e brilhantes); cuscuz de sêmola com legumes (monte amarelo em prato de barro), patrimônio da UNESCO desde 2020 ([UNESCO](https://ich.unesco.org/en/RL/knowledge-know-how-and-practices-pertaining-to-the-production-and-consumption-of-couscous-01602)); bolo folhado de mel do Iêmen (disco dourado em fatias, fio de mel) ([bint al-sahn](https://en.wikipedia.org/wiki/Bint_al-sahn)); romã aberta (casca vermelha, grãos rosa); chá de hortelã (copinho de vidro, chá âmbar, folha) ([Marrocos](https://en.wikipedia.org/wiki/Maghrebi_mint_tea)); sangak, o pão do Irã assado em cima de pedrinhas (comprido, com covinhas e gergelim) ([Sangak](https://en.wikipedia.org/wiki/Sangak)). O mod já tem um cuscuz, o nordestino: este precisa de outro nome.
- **Galetos no serviço:** Taturico (Mina) cava o qanat com o muqanni; Salambrasa (Fogo) assa o pão; Quartzaló (Mina) corta ladrilho.

### 6.5 Nomes e "oi"
- Mulher: Samira, Yasmina, Amal, Salma, Najat, Izza, Parvaneh, Laleh, Nasrin, Golnar, Roya, Taraneh
- Homem: Tariq, Rashid, Said, Nabil, Anwar, Itri, Omid, Navid, Behrouz, Farzad, Shahram, Houshyar
- Nas duas listas: cinco nomes árabes (Iêmen e Marrocos), um amazigh (Marrocos) e seis persas (Irã). Parvaneh é borboleta, Laleh tulipa, Omid esperança, Navid boa notícia ([MIT](https://web.mit.edu/persian/5-2008/www/WWWFILES/links-girlnames.html)). Itri é "estrela" em tamazight ([nomes amazigh](https://www.momjunction.com/articles/berber-amazigh-names-for-boys-and-girls_00423932)). Amal é esperança, Said feliz. Fora nomes de profeta, de rei (Cyrus, Dariush) e de herói de poema (Rostam, Kaveh, Farhad, Ramin); Soroush é anjo ([MIT](https://web.mit.edu/persian/5-2008/www/WWWFILES/links-boynames.html)).
- Reserva da Pérsia, mulher (com as seis persas, 30): Bahar, Banafsheh, Donya, Farzaneh, Forough, Goli, Jaleh, Shahla, Ladan, Mahin, Mahtab, Mojgan, Morvarid, Nasim, Negar, Niloufar, Pari, Pegah, Sepideh, Setareh, Shabnam, Shadi, Simin, Ziba
- Reserva da Pérsia, homem (com os seis persas, 30): Arman, Arvin, Behnam, Behzad, Farbod, Farrokh, Farshid, Farhang, Kamran, Kamyar, Keyvan, Mehran, Nima, Payam, Pedram, Pejman, Peyman, Pouya, Ramtin, Rouzbeh, Saman, Sepehr, Shahin, Shayan
- **Marhaban** (MÁR-ha-ban, com h soprado), árabe, serve para qualquer pessoa ([Preply](https://preply.com/en/blog/arabic-greetings)). **Dorud** (do-RÚD), persa: "saúde, bem-estar" ([Wiktionary](https://en.wiktionary.org/wiki/%D8%AF%D8%B1%D9%88%D8%AF)). **Azul** (a-ZÚL), tamazight: "olá" ([Museu de Princeton](https://artmuseum.princeton.edu/story/azul-amazigh-indigenous-relationality)). "As-salamu alaykum" fica fora, por ser saudação religiosa ([Wikipédia](https://en.wikipedia.org/wiki/As-salamu_alaykum)).

### 6.6 Música, brincadeira e festa
Alaúde árabe (oud), patrimônio da UNESCO de 2022, com Irã e Síria ([UNESCO](https://ich.unesco.org/en/RL/crafting-and-playing-the-oud-01867)). Festa: Nowruz, o ano-novo no primeiro dia da primavera ([ONU](https://www.un.org/en/observances/international-nowruz-day)); e a noite mais comprida do ano, Yalda, também de 2022 na UNESCO ([Yalda](https://worldculturalheritagevoices.org/yalda-has-been-recognized-by-the-unesco/)), com romã, melancia e poesia em família ([Canadian Encyclopedia](https://thecanadianencyclopedia.ca/en/article/yalda-night)): boa para a noite do solstício no jogo. Brincadeira: nard, o parente persa do gamão, sem aposta ([Nard](https://en.wikipedia.org/wiki/Nard_%28game%29)).

### 6.7 Galo
Os tapetes "murghi" das tribos Khamseh, no Irã, são cobertos de galinhas pequenas em volta de losangos ([Claremont](https://www.claremontrug.com/antique-rugs-information/antique-persian-rug-guide/antique-persian-khamseh-rugs/)): é o tapete, a bandeira e o capacho da vila. A pintura persa de flor e pássaro, em caixa e estojo laqueado, serve para o baú ([World History](https://www.worldhistory.org/Persian_Rose-and-Nightingale_Paintings/)).

### 6.8 Três erros
1. Chamar persa ou amazigh (berbere) de árabe. Língua, nome e "oi" são outros.
2. Letra árabe falsa, ao contrário ou no chão: pode formar palavra sagrada.
3. Mundo de lâmpada mágica, harém e bandido, ou só guerra e pobreza: é queixa antiga sobre a região nos jogos ([Cambridge](https://www.cambridge.org/core/journals/international-journal-of-middle-east-studies/article/200million-student-classroom-teaching-islamicate-history-one-video-game-at-a-time/8F4DB03AEA109C3F5AF21226C3F026BC)). Aqui a vila é oficina, água e feira.

## 7. Polinésia e Māori (Samoa, Tonga, Aotearoa)

Vila de praia sem parede em volta da canoa grande. A Māori é outra vila, menor e de costa fria.

### 7.1 Arquitetura
- **Samoa:** o fale tele, casa de reunião, é redondo ou oval, com postes, cúpula e nenhuma parede; o fale afolau é comprido. Tudo amarrado com ʻafa, corda de fibra de coco: de 9 a 15 km dela numa casa comum, e nenhum prego ([arquitetura de Samoa](https://en.wikipedia.org/wiki/Architecture_of_Samoa), [UNESCO, The Samoan fale](https://unesdoc.unesco.org/ark:/48223/pf0000139897)). Esteiras que sobem e descem fazem as vezes de parede; a cobertura é de folha de cana ou de coqueiro ([Buck, NZETC](https://nzetc.victoria.ac.nz/tm/scholarly/tei-BucSamo-t1-body1-d2-d7-d1.html)).
- **Canoa dupla:** a Hōkūleʻa, de 1975, tem perto de 19 m por 5 e foi do Havaí ao Taiti em 1976 sem instrumento nenhum ([Hōkūleʻa](https://en.wikipedia.org/wiki/Hokulea), [PBS](https://www.pbs.org/wayfinders/polynesian8.html)).
- **Māori:** casa de dormir (wharepuni) de madeira, junco e palha, com varanda na frente; cozinha simples e separada (kāuta); despensa sobre postes (pātaka) ([Te Ara](https://teara.govt.nz/en/maori-architecture-whare-maori)).

| Parte | Blocos |
|---|---|
| Parede | Samoa: nenhuma; esteira de `bamboo_trapdoor` a meia altura. Māori: junco `stripped_bamboo_block`, `packed_mud`, `spruce_planks` |
| Telhado | Folha seca: `mud_brick_stairs` 3, `jungle_stairs` 2, `spruce_stairs` 1, em cúpula. Māori: `spruce_stairs` 3, `mud_brick_stairs` 2, duas águas baixas |
| Madeira | Postes `stripped_jungle_log`; anel de amarração `stripped_mangrove_log` |
| Janela e porta | Samoa: nenhuma. Māori: `spruce_door` e uma janela baixa `spruce_trapdoor` |
| Piso e base | Pedra miúda com esteira `bamboo_mosaic_slab`; plataforma de pedra preta `smooth_basalt` 2, `cobblestone` 2, `mossy_cobblestone` 1 |
| Cerca | Muro seco `cobblestone_wall`; cerca viva `flowering_azalea`; Māori: estacas `spruce_fence` |
| Luz | `torch`, `lantern`, `campfire` do forno de chão |
| Rua e praça | `dirt_path` 3, `smooth_sandstone` 2 (areia de coral); aro `smooth_basalt`; roda `packed_mud` |
| Plantas | Coqueiro (já existe em `praia.py`), `big_dripleaf` (taro), `flowering_azalea`; Māori: `fern`, `large_fern` |

- **4 cores** (plataforma / pano): `smooth_basalt` / vermelho; `mossy_cobblestone` / verde; `smooth_sandstone` / azul; `packed_mud` / marrom.

| Casa | Frente × fundo × altura | Como é |
|---|---|---|
| Samoa: fale redondo | 13 × 15 × 10 | Oval de 13 × 9 sobre pedra preta, postes de 2 em 2, esteira a meia altura, dá para ver tudo dentro |
| Samoa: casa comprida | 13 × 20 × 10 | Fale afolau de pontas redondas, o fundo com esteiras baixas para dormir |
| Samoa: cozinha e quarto | 15 × 17 × 8 | Duas casinhas; em cima do chão, o umu: pedra quente coberta de folha, com `campfire`. Enterrado é o hāngī māori ([The Spinoff](https://thespinoff.co.nz/kai/27-03-2023/how-to-prepare-a-samoan-umu)) |
| Māori: casa de dormir | 11 × 16 × 7 | Parede de 2, varanda na frente, chão 1 abaixo; no quintal, despensa lisa sobre postes, sem entalhe |

- **MARCO: canoa dupla de vela em tamanho real.** 19 de comprimento, 7 de largura, dois cascos de `jungle_planks` e `dark_oak_planks`, plataforma com casinha, duas velas altas de `white_wool` com borda `brown_wool`, 22 de altura, sobre rolos de tronco na praia. A casinha é o abrigo da navegadora. Samoa ([ʻalia](https://blog.tepapa.govt.nz/2012/05/31/the-alia-double-hulled-sailing-canoe-of-samoa/)), Tonga ([kalia](https://teara.govt.nz/mi/artwork/40453/double-hulled-waka-tonga-1790s)) e Māori ([waka hourua](https://teara.govt.nz/en/waka-canoes/page-1?setlang=en)) têm canoa dupla na história, então o mesmo marco serve às vilas de todos.
- **Praça e água:** gramado com aro de pedra preta; piscina de nascente com muro baixo de pedra. Há vilas de Samoa com piscina assim; numa delas, quem cuida são as mulheres da vila ([Mata o le Alelo](https://en.wikipedia.org/wiki/Mata_o_le_Alelo)). **Porteira:** dois coqueiros e arco de folha trançada, sem estátua.
- **Terreiro: casa de pedra dos galetos**, inspirada nas hare moa de Rapa Nui, de pedra seca e topo chato. O nome quer dizer casa de galinha, mas o uso é discutido, e uma pode ter virado ossuário ([Ferdon](https://evols.library.manoa.hawaii.edu/items/bf9936e9-ab24-4e85-98bc-a9ceef1b9eec)): use só a forma, sem osso nem moai.
- **Vila de um país só: eu começaria por Samoa** (`samoa`): as três casas dela e, no lugar da māori, o galpão da canoa (11 × 19 × 9), que deu a forma do afolau (Buck, acima). Tonga e Aotearoa vêm depois, cada uma com a sua.
- **Resto:** fale tele da vila (17 × 18 × 14); galpão das canoas com casco pela metade (19 × 17); cura na casa do óleo de coco; verdes: taro alagado e coqueiral.

### 7.2 Bioma
Samoa e Tonga: `beach` (hoje da praia), `sparse_jungle` (do rio). Māori: `stony_shore` (da praia), `windswept_forest` (da serra), `forest` (da fazenda).

### 7.3 Gente

| Quem | Trabalho | Festa |
|---|---|---|
| Homem | Samoa: canga lisa até o joelho ([lavalava](https://en.wikipedia.org/wiki/Lavalava)) e camiseta. Māori: camisa de algodão, saia curta de fibra, capa de chuva de folhas de linho ([Te Ara](https://teara.govt.nz/en/maori-clothing-and-adornment-kakahu-maori)) | Samoa: canga com bolso (ʻie faitaga) e camisa estampada. Māori: camisa, colete, lenço no pescoço |
| Mulher | Canga estampada e blusa; Māori: saia comprida e xale | Túnica e saia da mesma estampa ([puletasi](https://en.wikipedia.org/wiki/Puletasi)) |
| Velho, velha | Canga escura, camisa branca, cesto trançado | Colar de sementes, leque de palha |
| Criança | Canga curta de cor viva, descalça | Flor atrás da orelha, pipa na mão |

- **Estampa:** folha enrolada de pandano (faʻa masina) e pegada de passarinho (faʻa vae tuli) do pano de casca siapo ([serviço de parques dos EUA](https://www.nps.gov/teachers/classrooms/siapo-the-traditional-fabric-of-the-samoa-islands.htm)). **Pele:** MORENA, PARDA, CANELA, NEGRA. **Cabelo:** grosso, ondulado ou crespo, coque alto.
- **Não usar:** tatuagem samoana ou māori, tiki, moai, pingente hei-tiki, capa de penas ou de chefe ([só chefes usavam](https://teara.govt.nz/en/maori-clothing-and-adornment-kakahu-maori)), pena na cabeça, haka como golpe, cerimônia da kava, saia de palha com sutiã de coco.

### 7.4 Ofícios e comidas

| Ofício | Banca de hoje | O que vende |
|---|---|---|
| Pescador | `bodega` | Peixe, corda, anzol, vela |
| Cozinheiro do forno de chão | `quitutes` | Palusami, taro, peixe na folha |
| Roceira de taro | `racao` | Taro, coco, ração |
| Trançadora e fazedora de siapo | `armarinho` | Esteira, cesto, pano de casca |
| Mestre de canoa | `ferraria` | Enxó, corda de coco; ensina a planta do fale ao Castorocó (ideia) |
| Entalhador de cuia e tambor | `olaria` | Tigela de madeira, cuia, pātē |
| Navegadora das estrelas | `cordel` | Mapa, notícia de outra ilha, história |
| Erveira do óleo de coco | `raizes` | Óleo, folha, flor |

- **Comidas:** palusami, folha de taro com creme de coco e cebola (trouxinha verde aberta, creme branco) ([Polynesian Cultural Center](https://www.polynesia.com/blog/palusami-recipe)); taro assado (rodela lilás, casca marrom); batata-doce do forno de chão māori (metades laranja e roxa) ([hāngī](https://en.wikipedia.org/wiki/H%C4%81ng%C4%AB)); fruta-pão assada (bola verde tostada, miolo creme); coco verde (com canudo de bambu); peixe na folha (peixe prateado, folha verde). Fruta-pão e peixe na folha saem do umu ([serviço de parques dos EUA](https://www.nps.gov/npsa/learn/historyculture/samoan-food-and-culture.htm), [turismo de Samoa](https://samoa.travel/experience/foodies/foods-to-try)).
- **Galetos no serviço:** Carangocó (Pesca) puxa a rede; Castorocó (Obra) talha a canoa; Axococó (Rega) cuida do taro alagado.

### 7.5 Nomes e "oi"
- Mulher: Aroha, Ngaio, Hana, Mere, Whetū, Anahera, Fetu, Malia, Lupe, Sefina, Mele, ʻAna
- Homem: Wiremu, Hemi, Nikau, Rawiri, Hoani, Mikaere, Ioane, Tavita, Pita, Sione, Viliami, Semisi
- Mulher: seis māori, quatro de Samoa (de Fetu a Sefina), duas de Tonga. Homem: seis māori, três de Samoa (Ioane, Tavita, Pita), três de Tonga. Aroha é amor, Mere é Maria, Hemi é Tiago, Wiremu é Guilherme ([nomes māori](https://behindthename.com/names/usage/maori)); Aroha, Nikau, Rawiri e Anahera estão entre os mais dados na Nova Zelândia ([registro civil](https://www.dia.govt.nz/press.nsf/d77da9b523f12931cc256ac5000d19b6/434fd4c6a5227d6ccc258b4d001392cd!OpenDocument)). Lupe é pomba ([dicionário](https://kaikki.org/dictionary/Samoan/meaning/l/lu/lupe.html)). Fora Māui, Tāne, Rangi, Tangaroa, Hina, Sina.
- Reserva de Samoa, mulher (com as quatro, 30): Alofa, Masina, Teuila, Penina, Filemu, Elena, Emele, Eseta, Fiafia, Ianeta, Lagi, Lina, Lita, Losa, Luisa, Makerita, Manaia, Mareta, Miriama, Naomi, Pua, Selina, Sose, Talia, Telesia, Tiresa. Alofa é amor ([Behind the Name](https://www.behindthename.com/name/alofa)), Masina lua, Teuila a flor do gengibre-vermelho
- Reserva de Samoa, homem (com os três, 30): Iosefa, Siaosi, Viliamu, Falaniko, Aleki, Paulo, Petelo, Timoteo, Toma, Uili, Mikaele, Filipo, Feleti, Etuale, Atonio, Alapati, Apelu, Sefo, Semi, Simi, Ropati, Afa, Kalolo, Lui, Mareko, Malo, Peniamina
- **Tālofa** (TÁ-lo-fa), Samoa, ligado a "amor" ([Coconet](https://www.thecoconet.tv/coco-talanoa/pacific-blog/lets-start-with-talofa)). **Mālō e lelei** (MÁ-lô é le-LÊI), Tonga ([Omniglot](https://omniglot.com/language/phrases/tongan.php)). **Kia ora** (KÍ-a Ó-ra), māori: "tenha vida, saúde" ([Omniglot](https://www.omniglot.com/language/phrases/maori.php)).

### 7.6 Música, brincadeira e festa
Pātē, o tambor de tronco com fenda, que também serve de aviso ([Pate](https://en.wikipedia.org/wiki/Pate_%28instrument%29)). O ukulele nasceu no Havaí do machete dos portugueses da Madeira, que chegaram em 1879 ([Met](https://www.metmuseum.org/toah/works-of-art/89.4.727)). Brincadeira māori: varinhas jogadas em dupla no ritmo (tī rākau) e figuras de barbante (whai) ([Te Ara](https://teara.govt.nz/en/traditional-maori-games-nga-takaro)). Festa: corrida de canoa comprida com 50 remadores e um tambor ([fautasi](https://en.wikipedia.org/wiki/Fautasi)) e o kilikiti, críquete em que joga a vila inteira ([RNZ](https://www.rnz.co.nz/news/pacific/543831/kilikiti-a-game-about-community-and-culture-shining-on-the-big-stage)).

### 7.7 Galo
Em māori, "manu" quer dizer pássaro e pipa, e muitas pipas tinham forma de ave ([Te Ara](https://teara.govt.nz/en/kites-and-manu-tukutuku/page-1)): a pipa-galeto é o brinquedo da vila. A pegada de passarinho do siapo vira pegada de galeto. E a galinha é viajante de verdade: foi de canoa por boa parte da Polinésia, com plantas, porco e cachorro ([PBS](https://www.pbs.org/wayfinders/polynesian6.html)). A história da vila pode começar aí.

### 7.8 Três erros
1. Tatuagem de povo como enfeite. Em 2016 a Disney recolheu uma fantasia infantil de Maui, com pele e tatuagem, depois da crítica ([Time](https://time.com/4505299/disney-pulls-moana-costume)). Na Nova Zelândia há guia oficial para uso de arte māori ([IPONZ](https://www.iponz.govt.nz/get-ip/maori-ip/concepts-to-understand/)).
2. Bar tiki: máscara, tocha, abacaxi e "ilha de férias" ([NPR](https://npr.org/sections/thesalt/2016/09/07/492974870/lets-talk-tiki-bars-harmless-fun-or-exploitation)).
3. Misturar Samoa, Havaí, Rapa Nui e Aotearoa num "polinésio" só. A casa de reunião entalhada māori é dos antepassados: não faça versão dela.

## Tabela-resumo: seis cores por povo

As cores com bloco são a média medida na textura. "Pano" é cor de roupa, bandeira e louça, escolhida por mim.

| Povo | Cor 1 | Cor 2 | Cor 3 | Cor 4 | Cor 5 | Cor 6 |
|---|---|---|---|---|---|---|
| Japão (Edo) | #E0E1DE `calcite` | #745632 `spruce_planks` | #39393A `deepslate_tiles` | #C0AC4F `bamboo_mosaic` | #2E3B5F índigo, pano | #E9B1CC `cherry_leaves` |
| China (Hakka) | #CAAA78 miolo de cogumelo | #442C15 `dark_oak_planks` | #4B4B4B `deepslate_bricks` | #848384 `cobblestone` | #2F4A73 azul, pano | #C23B2E papel vermelho |
| Índia (Rajastão) | #A24E4F `pink_terracotta` | #B66220 `smooth_red_sandstone` | #E0D6AB `smooth_sandstone` | #E0E1DE `calcite` | #1F6FB0 azul de Jaipur | #F2B01E amarelo, pano |
| Mongólia | #CBC5BA `mushroom_stem` | #E5DBDA `pale_oak_planks` | #A25426 `orange_terracotta` | #7D5A3F `coarse_dirt` | #2F5FA8 azul, pano | #7A2433 vinho, pano |
| Sudeste Asiático | #C4AF52 `bamboo_planks` | #773932 `mangrove_planks` | #8B6950 `mud_bricks` | #996559 `bricks` | #BA8523 `yellow_terracotta` | #739234 `big_dripleaf` |
| Pérsia e mundo árabe | #CAAA78 miolo de cogumelo | #996559 `bricks` | #E0E1DE `calcite` | #4F8288 `cyan_glazed_terracotta` | #324D98 `blue_glazed_terracotta` | #E08A1E açafrão, pano |
| Polinésia e Māori | #8B6950 `mud_bricks` | #AC8555 `stripped_jungle_log` | #4B4B4F `smooth_basalt` | #E0D6AB `smooth_sandstone` | #739234 `big_dripleaf` | #C8322B hibisco, pano |

| Povo | Marco | Terreiro e ave | Bioma de entrada | Galetos que moram lá; visita mítica, de vez em quando | Dificuldade |
|---|---|---|---|---|---|
| Japão (Edo) | Torre de vigia de incêndio | Galo de cauda comprida | `cherry_grove` | Castorocó, Mariposocó, Vagaló; Esporocó | Média: quatro telhados diferentes |
| China (Hakka) | Tulou redondo de 5 andares | Tigela de galo | `bamboo_jungle` | Castorocó, Salambrasa, Taturico; Wukocó | Alta: parede redonda com quartos por dentro |
| Índia (Rajastão) | Relógio de sol gigante | Fieira de galinhos de pano | `savanna` | Quartzaló, Axococó, Espinhocó; Cocórak | Alta: poço que desce, fachada em relevo |
| Mongólia | Ger gigante na carroça | Galo de encaixar | `plains` | Castorocó, Morcegalo, Faíscocó; Cocórion | Baixa: uma forma em três tamanhos |
| Sudeste Asiático | Roda d'água de bambu | Vão da bahay kubo, gravura de Đông Hồ | `jungle` | Libelocó, Carangocó, Castorocó; Cocórrego | Alta: quatro casas de quatro países |
| Pérsia e mundo árabe | Torre de vento de 34 | Torre dos pombos, tapete de galinhas | `desert` | Taturico, Salambrasa, Quartzaló; Renacocó | Média: paredes retas, muito terraço |
| Polinésia e Māori | Canoa dupla em tamanho real | Casa de pedra, pipa-galeto | `beach` | Carangocó, Castorocó, Axococó; Sirenocó | Baixa: sem parede, cúpula de folha |

**Prato de cada um, sem repetir efeito (sugestão):** Japão, soba, pressa nos pés; China, tofu recheado, pressa para cavar; Rajastão, pimenta empanada, resistência ao fogo; Mongólia, buuz, resistência (já no contrato); Vietnã, phở, visão no escuro; Pérsia, sangak, queda macia; Samoa, peixe na folha, respirar na água. **Nomes de arquivo:** `edo`, `hakka`, `rajastao`, `estepe`, `vietna`, `persia`, `samoa`.

**Ordem que eu faria:** Mongólia (já em obra), Pérsia, Japão e Samoa primeiro. As quatro cobrem planície, deserto, cerejeiras e praia, biomas que todo mundo encontra, e duas delas são as mais baratas de fazer. Depois China, Vietnã e Índia. Os doze galetos comuns e raros aparecem todos em alguma vila daqui; os míticos são só visita.
