# Estudo: como deixar as animações dos golpes muito melhores (29/12/2026)

Pedido do dono, em 29/12/2026: "peço que estude animações em geral de modelos 3d voxel, pesquise afundo e veja como podemos melhorar ainda mais essa questão dentro do jogo, gostei das animações dos golpes mas acredito que ainda podem melhorar, não por agora mas com um bom estudo no futuro podemos deixar elas muito melhores".

**É só estudo: nada aqui mudou o jogo.** As animações aprovadas dos galetos continuam como estão.

**Limites da pesquisa:** a rede desta sessão não abre a maioria dos sites. As fontes foram lidas pelos resumos e trechos que a busca mostra, não pela página inteira. Onde uma fonte não confirmou, está escrito.

## Em uma frase

Os efeitos já são 3D e bonitos; o que falta é o **corpo** acompanhar: o galeto se preparar mais, a pancada "parar o tempo" por um instante, quem apanha sentir o peso, penas e crista continuarem balançando depois, e o golpe ser um gesto diferente quando o golpe é diferente.

## O que o jogo faz hoje

Medido em 29/12 por [`medir_clipes.py`](medir_clipes.py) e lido no código.

| O quê | Hoje |
|---|---|
| Clipes | 1.514 clipes, 40 galetos (cerca de 38 cada um) |
| De uma pose à outra | 97% em linha reta, com quadros bem juntinhos; 3% em curva |
| Gestos de golpe | **dois por galeto** (`ataque` e `ataque_investida`) para os 321 golpes do jogo |
| O bote | `ataque` dura 1,25 s e a parte mais rápida vem em 0,43 s; `ataque_investida`, 1,70 s e 0,63 s |
| Levar pancada | um clipe só (`dor`); a parte mais rápida já vem em 0,05 s, o que é bom |
| Na hora da batida | faíscas, anel, som e um tremor da câmera nos golpes fortes; **os corpos não param** |
| Depois da batida | rabo, crista e barbela só fazem o que está no clipe; nada balança por conta própria |
| Passo | a velocidade do clipe acompanha a velocidade real, o que evita pé escorregando |
| Vida | pisca, olha, boceja, cisca, exibe: já é o ponto forte |

## O que a pesquisa diz, e o que serve para nós

### 1. Preparar, bater, voltar
O olho lê o golpe em três poses: preparo, batida e volta. Preparo maior faz a batida parecer mais forte, e o bote em si pode durar pouquíssimos quadros. A silhueta tem de ser clara em cada pose. ([12 princípios nos jogos](https://www.gamedeveloper.com/production/the-12-principles-of-animation-in-video-games), [antecipação](https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-2-anticipation), [ataque em Dark Souls 3](https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3), [silhueta](https://gamedeveloper.com/design/why-one-developer-says-fighting-game-devs-need-to-think-about-silhouettes))

**Para nós:** a Rinha é por turnos, então ninguém precisa reagir em tempo real. Dá para segurar o preparo um pouco mais nos golpes fortes, sem atrapalhar.

### 2. A congelada da batida
Na pancada, os **dois** corpos param por um instante. Fraco: 2 ou 3 quadros. Forte: 60 a 120 milésimos de segundo já bastam; mais de um terço de segundo parece defeito. Sakurai (Smash Bros.) acrescenta: quem apanha treme mais do que quem bate; no chão treme para os lados, no ar para cima e para baixo; o tremor vai diminuindo. ([coluna do Sakurai](https://sourcegaming.info/2015/11/11/thoughts-on-hitstop-sakurais-famitsu-column-vol-490-1/), [oito técnicas](https://www.gonintendo.com/contents/13581-sakurai-s-latest-game-dev-video-features-8-hit-stop-techniques), [ataques estalados](https://www.gonintendo.com/contents/13757-sakurai-details-the-process-of-making-snappy-attack-animations))

**Para nós:** é a melhoria **mais barata e que mais aparece**. Não mexe em clipe nenhum: só segura o relógio dos dois por um instante.

### 3. Esticar e achatar
Corpo que estica no bote e achata na queda parece vivo, desde que o volume não mude e dure poucos quadros. Em Guilty Gear Xrd as partes do corpo mudam muito de tamanho entre uma pose-chave e outra. ([12 princípios para jogos](https://www.gamedeveloper.com/game-platforms/12-principles-for-game-animation), [movimento com sumo](https://developer.amazon.com/docs/gamemaker/juicing-your-movements.html), [palestra de Guilty Gear Xrd, PDF](https://www.ggxrd.com/Motomura_Junya_GuiltyGearXrd.pdf))

**Para nós:** em voxel, esticar uma peça muito deixa o "pixel" torto. Então: pouco (até uns 15%), rápido, e no corpo inteiro, não numa peça só.

### 4. O borrão do golpe rápido
Desenho animado usa o "smear": a coisa se alonga, aparece repetida ou vira riscos no caminho. ([o que é smear](https://en.wikipedia.org/wiki/Smear_frame), [SMEAR, SIGGRAPH 2024](https://blog.siggraph.org/?p=18894))

**Para nós:** o risco no caminho nós já temos (as lâminas 3D). Falta a repetição: duas ou três cópias transparentes do galeto no caminho do bote. O jogo já desenha uma "sombra" de galeto nas corridas; é o mesmo caminho.

### 5. O que balança sozinho
Rabo, crista, barbela e penas do pescoço ganham peso quando seguem o corpo com atraso e passam um pouco do ponto, como uma mola. Três números bastam: rapidez, quanto demora a parar e quanto antecipa. ([notas do vídeo do t3ssel8r](https://www.patreon.com/posts/procedural-video-82487305), [exemplo de código](https://gist.github.com/Andicraft/ab605dda924a0321e755abf8f573ebd7))

**Para nós:** vale para tudo, não só golpe: andar, frear, cair, virar. É feito na hora de desenhar, por cima do clipe aprovado, do mesmo jeito que o galeto já vira a cabeça para olhar a pessoa.

### 6. Um gesto para cada tipo de golpe
A maior reclamação sobre as batalhas de Pokémon é ver o mesmo gesto em golpes diferentes, golpe de contato que não encosta, e golpe exclusivo de lendário repetido em outro. Muita gente aceita gesto comum em golpe comum; em golpe exclusivo, não. ([contato que não encosta](https://www.gamesradar.com/fans-think-pokemon-scarlet-and-violets-battle-animations-are-a-downgrade-from-legends-arceus), [golpes exclusivos repetidos](https://jamtest.dexerto.com/pokemon/pokemon-scarlet-and-violet-players-react-to-apparent-re-use-of-moves-animations-2163693), [por que gesto comum é aceitável](https://https.www.smogon.com/forums/goto/post?id=8971174))

**Para nós:** é a melhoria **mais trabalhosa e a que mais muda a cara do jogo**. Oito gestos cobrem quase tudo (ver a etapa 4).

### 7. Como um galo briga e anda de verdade
Antes da briga: pescoço esticado e penas do pescoço armadas, um de frente para o outro. No bote: pulo, os dois pés para a frente e as asas batendo para empurrar. Na corte, o galo baixa uma asa e anda de lado (a "valsa"). Andando, a cabeça fica parada no ar e depois salta para a frente, no tempo do passo. ([comportamentos medidos 1](https://pmc.ncbi.nlm.nih.gov/articles/PMC5737892/table/pone.0188931.t002), [2](https://pmc.ncbi.nlm.nih.gov/articles/PMC8839409/table/nutrients-14-00661-t001), [3](https://pmc.ncbi.nlm.nih.gov/articles/PMC6157887/table/pone.0204303.t001), [resumo popular da briga](https://scienceinsights.org/how-do-chickens-fight-weapons-warnings-pecking-order/), [a cabeça da codorna no passo](https://pmc.ncbi.nlm.nih.gov/articles/PMC3987125/))

**Para nós:** é o que nenhum outro jogo de monstrinho tem. O pulo com as esporas para a frente devia ser **o** golpe físico da Rinha.

### 8. Quadro a quadro ou esqueleto
Fugl troca o modelo voxel inteiro a cada quadro (4 a 6 por volta): bonito, com cara de massinha, mas consome muito tempo. Esqueleto é mais leve e deixa misturar. ([Fugl](https://www.gamedeveloper.com/art/art-design-deep-dive-the-gorgeous-voxel-creatures-of-i-fugl-i-), [estilos de voxel](https://gamedeveloper.com/art/voxelart-styles-in-video-games), [stop motion](https://www.sketchfab.com/blogs/community/animating-voxels-sketchfab-stop-motion))

**Para nós:** continuar com esqueleto. No filme do Minecraft também: os animadores ganharam esqueletos que deixam separar as peças quando duas se atravessam. ([Digital Domain](https://awn.com/vfxworld/digital-domain-gets-combat-ready-minecraft-movie))

### 9. O efeito tem de ajudar a ler
Guia de efeitos do League of Legends: primeiro a jogada, depois brilho, cor, forma e tempo; preparo, clímax e sumiço; sem poluir. ([guia da Riot](https://nexus.leagueoflegends.com/en-us/2017/10/dev-leagues-vfx-style-guide/), [dez dicas](https://www.vfxapprentice.com/blog/10-league-of-legends-vfx-design-tips))

**Para nós:** os 321 efeitos já seguem isso. O ganho agora é **juntar** corpo e efeito: hoje a bola de fogo nasce no ar, na frente do galeto; devia sair do bico aberto.

### 10. Vida nas horas paradas
Fresh Animations, um pacote de animação do Minecraft, aposta em respiração, piscada e pequenos gestos, sem mudar o desenho do bicho. O Cobblemon tem "manias" com intervalo e um grito que toca por cima do parado. ([Fresh Animations](https://modrinth.com/resourcepack/fresh-animations), [Cobblemon: Poser](https://wiki.cobblemon.com/index.php/Poser))

**Para nós:** já temos. Falta pouco: mais variedade dentro da Rinha enquanto a pessoa escolhe o golpe.

## O plano, em etapas

Cada etapa funciona sozinha e pode ser a última. As três primeiras **não tocam em nenhuma animação aprovada**.

| Etapa | O que a pessoa vê | O que muda por dentro | Tamanho | Mexe em clipe aprovado? |
|---|---|---|---|---|
| **1. A pancada para o tempo** | na batida os dois congelam um instante; quem apanha treme e a câmera dá um tranco para o lado do golpe | o relógio da animação dos dois segura por 40, 80 ou 120 ms (fraco, forte, em cheio); a linha do tempo da Rinha espera junto | pequena | não |
| **2. Rabo, crista e penas com peso** | tudo que é mole balança ao andar, frear, pular e apanhar | uma mola por peça mole, somada no desenho; some de longe e com "efeitos leves" | média | não |
| **3. O bote com rastro** | duas ou três sombras do galeto no caminho; corpo estica no bote e achata na chegada | cópias transparentes e escala do corpo, por 3 a 5 quadros | pequena | não |
| **4. Oito gestos de golpe** | bicada, esporada no ar, asa, rabada, sopro ou canto, pisão, guarda e concentração | clipes **novos**, feitos por cima dos aprovados, começando com três galetos | grande | não muda os que existem; **cada galeto novo passa por aprovação** |
| **5. Assinaturas** | os golpes exclusivos dos Míticos e da Lenda têm gesto e câmera só deles | um clipe e um caminho de câmera por golpe | grande, dá para fazer um por vez | idem |
| **6. A espera viva** | enquanto a pessoa escolhe, eles se medem: rodeiam, armam as penas, batem o pé | manias da Rinha, sorteadas | média | idem |

**Recomendação:** começar pela etapa 1, depois a 3 e a 2. São de código, valem para os 40 galetos de uma vez e para os que ainda vierem. A 4 vem depois, com um **piloto de três galetos de corpos bem diferentes** (Pirococó, Wukocó e Cisnevão), para aprovar o jeito antes de fazer os outros.

### Os oito gestos da etapa 4

| Gesto | Para golpes de | A pose que se lê de longe |
|---|---|---|
| Bicada | bico, picada, raio reto | pescoço recolhido, depois esticado como lança |
| Esporada | espora, garra, corte | pulo, dois pés à frente, asas abertas |
| Asa | vento, lâmina, tapa | asa armada atrás, varrida para a frente |
| Rabada | chicote, onda, varredura | corpo gira e o rabo passa na altura do outro |
| Canto ou sopro | som, fogo, água, gelo | peito enche, cabeça para trás, bico aberto para a frente |
| Pisão | terra, rocha, raízes | um pé alto, corpo achatado na batida |
| Guarda | escudo, defesa | asas fechadas na frente, corpo baixo |
| Concentração | cura, clima, força | penas do corpo armadas, olhos fechados, sobe na ponta dos pés |

## O que eu não faria

- **Animação "travadinha" de 12 ou 15 quadros por segundo.** Fica linda em jogo de luta desenhado para isso; ao lado dos bichos lisos do Minecraft, parece jogo travando. (Que Guilty Gear Xrd use 15 quadros não foi confirmado nas fontes lidas.)
- **Um modelo por quadro.** São 40 galetos; o trabalho seria enorme, e o esqueleto já resolve.
- **Boneco mole de física (ragdoll) no desmaio.** Nesses modelos as peças se atravessam, e a queda atual é aprovada.
- **Refazer os clipes aprovados.** Tudo aqui soma por cima.

## Como saber se melhorou

1. O mesmo golpe filmado antes e depois, lado a lado, para o dono escolher.
2. **Teste da silhueta:** o quadro da batida pintado de preto; se não dá para dizer qual é o golpe, o gesto está fraco.
3. Tempo da luta: uma Rinha não pode ficar mais do que 5% mais longa.
4. Quadros por segundo com dez galetos na tela: não pode cair com as molas ligadas.
5. Nada treme para quem desligou o "Efeito de dano na tela" do Minecraft.
