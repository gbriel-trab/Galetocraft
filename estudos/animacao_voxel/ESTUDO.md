# Como se anima um galeto

Estudo de animação do Galetocraft. Primeira versão em 29/12/2026; esta, bem maior, em 30/12/2026, junto com a 0.17.0.

Pedido do dono: "quero algo INCRÍVEL, leve a sério esse trabalho de animar pois é a alma do projeto [...] quero cada movimento muito bem animado, nada feito às pressas".

O primeiro estudo dizia o que **dava** para melhorar. Este diz o que estava errado de verdade (olhando clipe por clipe), as regras que passaram a valer, o que foi feito nos 40 galetos e como conferir o próximo que entrar.

**Limite da pesquisa:** a rede desta sessão não abre a maioria dos sites. As fontes do fim foram lidas pelos resumos e trechos que a busca mostra, não pela página inteira. Onde uma fonte não confirmou, está escrito.

## Em uma frase

Um galeto parece vivo quando **o peso dele está em algum lugar**: o pé que pisa não escorrega, o corpo cede quando ele chega, a cabeça de ave fica parada no ar enquanto o corpo anda, e tudo que é mole chega atrasado.

## 1. O que estava errado

Os 1.514 clipes da 0.16.0 foram abertos num estúdio próprio (`ferramentas/estudio/`), que desenha o modelo como o jogo desenha, e olhados quadro a quadro. O que apareceu:

| O que se via | Por quê |
|---|---|
| Correr era andar mais depressa | a pose da corrida quase não se afastava da pose do andar (2,2% da altura) |
| Passinho miúdo, sem peso | passada de 21% da altura, corpo que não descia nem subia com o pé |
| O pé patinava no passeio | o clipe tocava a uma velocidade e o corpo ia a outra; e faltava um passo entre andar e correr |
| Dois gestos para 321 golpes | todo golpe usava `ataque` ou `ataque_investida` |
| Golpe sem preparo e sem volta | metade do clipe quase parada; o bote saía do nada e acabava seco |
| Golpe exclusivo com o corpo parado | o efeito era lindo e o galeto só olhava |
| Todos se apresentavam igual | as 22 apresentações eram praticamente a mesma |
| Dormiam em pé | vários só fechavam os olhos |
| Rabo, crista e leque ao contrário | mexiam para o lado errado nos 40: o rabo descia quando devia subir |
| Troca de movimento com corte seco | de um clipe para outro a pose pulava |
| Virava num estalo | meia-volta em dois décimos de segundo, rodando como estátua no prato |

## 2. As regras

Valem para qualquer galeto, de hoje e que ainda vai entrar. São as que o gerador segue.

### Pés e peso
1. **Pé no chão não anda.** Enquanto pisa, ele vai para trás exatamente na velocidade em que o corpo vai para a frente. A ficha de cada galeto guarda a velocidade natural de cada passo, e o jogo toca o clipe na velocidade em que ele está indo.
2. **O joelho é consequência.** Primeiro se decide onde o pé está; coxa e canela se dobram para chegar lá. É assim que perna curta e perna comprida andam bem com a mesma conta.
3. **O corpo cede quando o pé chega.** O ponto mais baixo vem logo depois da pisada, não junto. Pesado desce mais e volta devagar; leve quase não desce e sobe com pressa.
4. **Quatro andamentos, não dois:** virar no lugar (passinhos de marcar passo), andar, trotar e correr. O jogo escolhe pela velocidade, com uma folga para não ficar trocando.

### Cabeça de ave
5. **A cabeça fica e vai.** Andando, ela para no ar enquanto o corpo passa por baixo e depois salta para a frente, uma vez por passo. É o que mais diz "isto é um galo". Os nobres e os pesados fazem pouco; o Frankocó, quase nada.
6. **O olhar chega primeiro.** Na virada, a cabeça vai antes e o corpo vem atrás, com pressa e sem passar do ponto.
7. **Parado, a cabeça muda aos trancos:** quieta, um salto curto, quieta. Quem é nobre vira devagar.

### Golpe
8. **Quatro tempos que se leem de longe:** armar, bater, segurar, voltar. O armar é para o lado contrário e é devagar; o bater é curtíssimo; o segurar deixa a pose ser vista; o voltar passa um pouco do ponto. A luta é vista **de lado**: quem abre as asas gira o peito para um lado e para o outro, senão a plateia só vê uma tábua inclinada.
9. **O gesto é o golpe.** Fogo sai do bico de quem soprou; pedra sobe onde o pé bateu; lâmina de vento sai da asa. Quem é de contato vai até lá e encosta. E o efeito **sai da frente**: escudo que fecha em volta dele desce logo, para o galeto aparecer.
10. **A pancada para o tempo.** Quem acerta para por um instante, quem leva para um pouco menos e treme. São 0,07 s no golpe fraco, 0,11 s no normal e 0,18 s em cheio. E a pancada cai **na batida do gesto**: aviso de regra ("gastou 15 de Vigor", a Fúria) cabe enquanto ele arma, nunca entre o corpo e o dano.
11. **Quem apanha responde ao tamanho.** Golpe comum: a cabeça chicoteia e um passo segura. Em cheio: sai do chão, cai cambaleando e sacode a cabeça.

### O que é mole
12. **Chega atrasado e passa do ponto.** Rabo, crista, barbela, panos e correntes são puxados pelo lugar em que o galeto está no mundo, não só pelo clipe. Ao arrancar ficam para trás; ao frear, passam para a frente.
13. **Cada pedaço da corrente atrasa um pouco mais** que o anterior. Rabo que balança inteiro de uma vez é tábua.
14. **Nada atravessa o chão.** Penas e panos compridos se deitam em vez de entrar na terra.

### Passagens
15. **O movimento novo começa inteiro**, e a diferença para a última pose vista some aos poucos, com o embalo que ela tinha. Não se mistura metade de um clipe com metade do outro: a mistura de dois pés no chão é um pé que escorrega.
16. **Todo laço acaba onde começa**, e todo gesto começa e termina na guarda.

### Personagem
17. **O mesmo movimento, feito por gente diferente.** Peso, tamanho da passada, ginga, nervo, nobreza e jeito de correr são números de cada galeto (`mestre/jeitos.py`).
18. **Uma mania para cada um:** um gesto pequeno que só ele faz parado. É por ela que se reconhece quem é, de longe.
19. **Golpe exclusivo tem corpo exclusivo.**

### Voxel
20. **Esticar pouco, depressa e o corpo inteiro.** Até uns 14%, por poucos quadros. Uma peça só esticada entorta o "pixel" e parece defeito.
21. **Curva lisa.** Quadro "travado" de 12 por segundo fica bonito em jogo de luta desenhado para isso; ao lado dos bichos do Minecraft, parece jogo engasgando.
22. **A câmera chega perto.** Animação bonita vista de longe é só um pontinho. Na hora do golpe a câmera da Rinha anda até os dois encherem a cena (medido: os corpos ficam de 1,6 a 2 vezes maiores do que na hora de escolher), vira um pouco para quem age e volta para os olhos de quem joga na hora de escolher.

## 3. O que mudou, em números

Medido por [`medir_clipes.py`](medir_clipes.py) nas duas versões, no meio dos 40 galetos.

| | 0.16.0 | 0.17.0 |
|---|---|---|
| Clipes | 1.514 | 2.249 |
| Gestos de golpe por galeto | 2 | 16 (de 13 a 21) |
| Quanto a corrida se afasta do andar | 2,2% da altura | 7,6% |
| Passada andando | 21% da altura em 1,00 s | 28% em 0,88 s |
| Passada correndo | 25% em 0,65 s | 45% em 0,48 s |
| Golpe de corpo: a cabeça se arma | 6% da altura | 11% |
| Golpe de corpo: a cabeça viaja até bater | 14% da altura | 27% |
| Galetos com apresentação própria | 22, quase iguais | 40 |
| Memória que as animações ocupam no jogo | cerca de 150 MB (conta) | 222 MB (medido) |

Modelos e texturas não mudaram: os 120 arquivos continuam iguais aos aprovados, conferidos pelo `ferramentas/integrar_aprovados.py --conferir`.

## 4. Os 26 gestos de golpe

Cada um dos 321 golpes aponta para um gesto (`galetocraft_dados/gestos.json`, feito por `mestre/golpes.py`).

| Gesto | O que se vê | Golpes |
|---|---|---|
| Bicada | o pescoço arma como mola, o corpo inteiro vira uma linha e crava | 8 |
| Esporada | a voadora do galo: agacha, sobe batendo asa, as duas esporas para a frente, uma depois da outra | 9 |
| Asada | torce com a asa lá atrás e descarrega do pé até a ponta das penas | 17 |
| Patada | num pé só, a garra corta o ar de baixo para cima e pisa | 7 |
| Investida | risca o chão, baixa a cabeça e vira projétil; bate, achata e é jogado para trás | 14 |
| Rabada | gira o corpo todo e a cauda chega como chicote | 3 |
| Pisão | sobe com os joelhos no peito e cai com o peso inteiro | 3 |
| Pancada de cima | ergue as duas asas, arqueia para trás e desaba | 9 |
| Estocada | recolhe a asa como espada e se atira num passo enorme | 10 |
| Pião | salta e dá duas voltas com tudo girando junto | 4 |
| Queda do falcão | some para o alto, para um instante no céu e despenca | 3 |
| Pinça | abre os braços ao máximo e fecha com estalo | 4 |
| Sopro | enche o papo até quase cair para trás e despeja | 12 |
| Arremesso | recolhe a força na asa, gira o quadril e solta | 26 |
| Rajada | três batidas de asa, cada uma mais forte, o corpo recuando | 8 |
| Descarga | fecha as asas em volta da força, treme com ela e abre o peito | 10 |
| Chamado | as asas sobem devagar puxando o céu e descem de uma vez | 38 |
| Do chão | bate tudo na terra e empurra a força por baixo | 24 |
| Grito | o canto virado arma: estica o pescoço para o rival e sustenta | 11 |
| Guarda | finca os pés, cruza as asas como escudo, afunda a cabeça | 34 |
| Força | encolhe tremendo e estoura para cima | 13 |
| Cura | abraça o próprio corpo, embala de olhos fechados e abre as asas | 20 |
| Canto | três notas de lado a lado, a última para o céu | 14 |
| Provocação | de lado, a asa arrastando, e um bote que não acerta ninguém | 3 |
| Dança | uma volta inteira na ponta do pé e um pouso com floreio | 10 |
| Foco | recolhe um pé, como garça, fecha os olhos e crava o pé de volta | 7 |

Além deles, **32 atuações exclusivas** (`mestre/truques.py`): o Alectarion ergue a lâmina volta por volta e na oitava ela desce uma vez só; o Corvéu rege o bando e ergue o eclipse atrás de si; o Cabacocó levanta a casa nas pernas, range e senta em cima do assunto. O efeito aprovado ficou como era, no tempo dele; a atuação é nova.

## 5. Quem é quem

| Galeto | Como ele se move | A mania |
|---|---|---|
| Pirococó | peito aberto, passo gingado de lutador | estala os punhos |
| Cocórrego | desliza, as mãos quase não balançam | recolhe as mãos nas mangas e respira |
| Esporocó | leve e saltitante | deixa a flor dar uma volta |
| Cocórak | pisa pesado, corre duro como pedra | bate o pé para acertar o chão |
| Cocórion | baixo, asas para trás, corre como ninja | confere se tem alguém atrás |
| Cocórvolt | desliza sob o chapéu, imóvel | leva um choquinho debaixo do chapéu |
| Renacocó | passo alto de garça | uma prece curta |
| Sirenocó | rebola devagar | ajeita o cabelo |
| Quetzalcocó | passada longa de rei | uma onda corre do rabo à crista |
| Wukocó | não para quieto | coça a cabeça |
| Alvorante | ereto, de perfil, como esgrimista | testa o fio da lâmina no ar |
| Cisnevão | desliza de cabeça alta | arruma uma pena da asa |
| Corvéu | inclinado, espreitando | a cabeça pula de um ângulo para outro |
| Alectarion | quase imóvel; o mundo é que anda | fecha os olhos. Só isso |
| Taturico | miudinho; correndo, vira bola | recolhe a cabeça no casco e espia |
| Axococó | bamboleia feliz | sorri e abana o rabo |
| Vagaló | elétrico de nervoso | dois sinais com o rabo aceso |
| Morcegalo | curvado, asas para trás | se embrulha nas asas |
| Espinhocó | passinho rápido, arisco | fareja |
| Salambrasa | quatro patas, espinha de lagarto | chicoteia o rabo de fogo |
| Quartzaló | peito na frente, passo de gorila | uma batida no peito |
| Carangocó | de lado e gingando | estala as pinças |
| Faíscocó | quica o tempo todo | não consegue ficar com os pés no chão |
| Libelocó | não pisa: paira e se atira | troca de lugar num piscar e volta |
| Castorocó | bamboleia, corre duro | tamborila o rabo |
| Mariposocó | macio, na ponta do pé | abre e fecha as asas pintadas |
| Frankocó | braços à frente, corpo travado | o pescoço dá um tranco e ele põe de volta |
| Cabacocó | pernas de ave carregando uma casa | a casa range |
| Garnaparte | marcha, o joelho alto | a asa dentro da farda e o queixo para o alto |
| Karakanto | solto, puxado por fios | dedilha fios que ninguém vê |
| Esporacus | passo de arena | estala o pescoço de um lado e do outro |
| Kintsugema | medido, como quem carrega porcelana | um estalo, e ele se endireita como se nada |
| Cinerim | marcha de miniatura | soluço de fumaça |
| Marulino | balança como barquinho | se equilibra numa onda de mentira |
| Oleana | rebola depressa | roda a saia de folhas |
| Dunico | bamboleia de bebê gordinho | um passo de sumô |
| Ventisco | corridinha inclinada | dois socos no vento |
| Trovim | cuidadoso com o chapéu | o chapéu cai nos olhos e ele empurra de volta |
| Cisneve | delicada | sobe na pontinha dos pés |
| Corvino | encolhido, olhando por baixo | se esconde na capa e espia |

## 6. O que o jogo faz na hora

O clipe é metade do trabalho. A outra metade é feita ao desenhar, porque depende do que está acontecendo (`client/movimento/Maciez`):

- **Passagem macia** entre qualquer clipe e outro (regra 15).
- **Congelada e tremida** da batida (regra 10).
- **Balanço** do rabo, da crista e dos panos (regra 12); corpo que se inclina até 14° na curva e amassa um pouco ao pousar.
- **Virada com a cabeça na frente** (regra 6).
- **Longe, nada disso é feito:** o balanço para a 28 blocos e o resto a 48.

A Rinha não ficou mais longa: a batida do golpe continua no mesmo instante de antes, e o gesto foi feito para caber nele.

## 7. Para animar o próximo galeto

1. O modelo entra como sempre, no [contrato dos ossos](../../docs/animacao/CONTRATO_RIG.md).
2. Uma linha em `mestre/jeitos.py`: peso, passada, nervo, nobreza, como corre, a guarda.
3. Uma mania em `mestre/manias.py`. Se tem golpe só dele, uma atuação em `mestre/truques.py`.
4. `python3 gerar_galetos.py nome` (em `ferramentas/animacao/mestre`) faz todos os clipes em poucos segundos.
5. **Olhar**, no estúdio, cada clipe de lado e de frente. Número certo com pose feia é pose feia.
6. As provas (`AnimacoesTest`) conferem o que o olho não pega: pé que patina, laço que não fecha, bicada que não chega ao chão.
7. No Minecraft, a cena `Movimento` filma o galeto andando, virando, descendo degrau e lutando.

## 8. O que eu não faria

- **Um modelo por quadro.** Bonito, com cara de massinha, mas são 40 galetos; o esqueleto resolve.
- **Boneco mole no desmaio.** As peças se atravessam. A queda animada diz mais sobre quem caiu.
- **Sombras do galeto no caminho do bote.** O golpe já deixa riscos de vento; com sombras, sujava a leitura.
- **Esticar muito.** Ver a regra 20.

## 9. O que ainda dá para fazer

- Câmera própria nos golpes exclusivos dos Míticos e da Lenda.
- Os dois galetos se **olharem** e se medirem em volta da roda enquanto a pessoa escolhe o golpe.
- Um galeto reagir ao outro no terreiro: um canta, o vizinho vira a cabeça e responde.

## 10. De onde veio

**Princípios nos jogos:** [os 12 princípios](https://www.gamedeveloper.com/production/the-12-principles-of-animation-in-video-games) · [antecipação](https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-2-anticipation) · [acompanhamento e atraso](https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-5-follow-through-overlap) · [anatomia de um ataque em Dark Souls 3](https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3) · [silhueta](https://gamedeveloper.com/design/why-one-developer-says-fighting-game-devs-need-to-think-about-silhouettes) · [Guilty Gear Xrd, PDF](https://www.ggxrd.com/Motomura_Junya_GuiltyGearXrd.pdf)

**A pancada:** [Sakurai sobre a parada da batida](https://sourcegaming.info/2015/11/11/thoughts-on-hitstop-sakurais-famitsu-column-vol-490-1/) · [oito técnicas](https://www.gonintendo.com/contents/13581-sakurai-s-latest-game-dev-video-features-8-hit-stop-techniques) · [ataques estalados](https://www.gonintendo.com/contents/13757-sakurai-details-the-process-of-making-snappy-attack-animations)

**Passagem macia (inercialização):** [palestra na GDC, Gears of War](https://gdcvault.com/play/1025165/Inertialization-High-Performance-Animation-Transitions) · [resumo no SIGGRAPH, PDF](https://history.siggraph.org/wp-content/uploads/2022/09/2017-Talks-Bollo_High-Performance-Animation-in-Gears-of-War-4.pdf) · [quanto custa uma passagem](https://theorangeduck.com/page/inertialization-transition-cost)

**Molas:** [notas do vídeo do t3ssel8r](https://www.patreon.com/posts/procedural-video-82487305) · [exemplo de código](https://gist.github.com/Andicraft/ab605dda924a0321e755abf8f573ebd7)

**A cabeça da ave:** [codorna andando](https://pmc.ncbi.nlm.nih.gov/articles/PMC3987125/) · [cabeça e passo](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12162510/) · [resumo na SICB](https://sicb.org/?p=25934) · [estabilizar o olhar, PDF](https://par.nsf.gov/servlets/purl/10072602) · [o pescoço das aves](https://pmc.ncbi.nlm.nih.gov/articles/PMC7617636)

**Como galo briga e se mostra:** [comportamentos medidos 1](https://pmc.ncbi.nlm.nih.gov/articles/PMC5737892/table/pone.0188931.t002) · [2](https://pmc.ncbi.nlm.nih.gov/articles/PMC6157887/table/pone.0204303.t001) · [3](https://pmc.ncbi.nlm.nih.gov/articles/PMC8997090/table/animals-12-00870-t003) · [4](https://pmc.ncbi.nlm.nih.gov/articles/PMC4460094/table/pone.0129040.t001) · [galinhas de raça antiga](https://heritagechickens.ualberta.ca/?p=3068). O canto do galo foi feito de observação geral: não achei fonte boa sobre a postura.

**Batalhas repetidas em outros jogos:** [contato que não encosta](https://www.gamesradar.com/fans-think-pokemon-scarlet-and-violets-battle-animations-are-a-downgrade-from-legends-arceus) · [golpe exclusivo repetido](https://jamtest.dexerto.com/pokemon/pokemon-scarlet-and-violet-players-react-to-apparent-re-use-of-moves-animations-2163693)

**Voxel e vida parada:** [Fugl](https://www.gamedeveloper.com/art/art-design-deep-dive-the-gorgeous-voxel-creatures-of-i-fugl-i-) · [estilos de voxel](https://gamedeveloper.com/art/voxelart-styles-in-video-games) · [Fresh Animations](https://modrinth.com/resourcepack/fresh-animations) · [formato dos clipes no Cobblemon](https://wiki.cobblemon.com/index.php/Tutorials/Animation_Replacement)

**Efeito que ajuda a ler:** [guia da Riot](https://nexus.leagueoflegends.com/en-us/2017/10/dev-leagues-vfx-style-guide/)
