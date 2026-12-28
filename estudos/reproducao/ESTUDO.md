# Estudo: ideias para a reprodução (28/12/2026)

Pedido do dono, em 28/12/2026: "Veja tudo que já fizemos sobre o sistema de reprodução do jogo, procure ideias e faça uma pesquisa detalhada sobre o assunto, me mande aquela planilha de aprovar ou não".

São 16 ideias e 4 perguntas, na página privada "Sugestões para o terreiro".

## O que o dono respondeu (28/12/2026)

- **Sim (14):** `piso`, `previa`, `casais`, `anilha`, `pio`, `luz`, `familia`, `apressado`, `encomenda`, `presente`, `perdido`, `gemas`, `mestre` e `atras`.
- **Não (2):** `cestos` e `album`.
- **O que faz um galeto evoluir?** Nível e façanha, os dois juntos, com a ficha mostrando o que falta.
- **Onde aparece a primeira forma?** No ninho e no mato (no mato, mais rara).
- **Dá para segurar a evolução?** O jogo pergunta antes; quem diz não pode mudar depois, na ficha.
- **O tempo do ovo está bom?** Fica como está.

**Na versão 0.9.0** entraram treze das catorze, com o pio "de dentro da casca", que o dono escolheu entre três. `atras` espera as primeiras formas que ele vai fazer. O resto deste estudo é o texto de quando as ideias foram propostas.

 O que o ninho já faz está em [`JOGABILIDADE.md`](../../JOGABILIDADE.md), na seção "Reprodução: o ninho de choco".

**Limites da pesquisa:** quase nenhum fórum abre deste ambiente, então as fontes foram lidas pelos trechos que a busca mostra, não pela página inteira. As contas são de sorteio no computador, com as regras do jogo, e não de gente jogando.

## O que a conta mostrou

`simula_ninho.py` (nesta pasta) repete o sorteio de `NinhoRegras.filhote`: seis filhotes por geração, ficam os dois melhores, 4.000 linhagens. Uma segunda semente deu números iguais, com diferença de no máximo 1.

| Regra | Sangue do melhor, da geração 0 à 8 (de 240) | Piores que os dois pais: pais do mato | pais de 3 gerações | pais de 6 gerações |
|---|---|---|---|---|
| Hoje: 1 atributo certo | 147, 178, 188, 193, 196, 197, 199, 200, 200 | 28% | **67%** | 71% |
| Anilha: 2 certos | 147 a 213 | 14% | 66% | 68% |
| **Piso**: sorteio nunca abaixo do menor dos pais | 147, 184, 202, 212, 219, 223, 226, 228, 230 | 6% | **6%** | 3% |
| Anilha e piso | 147 a 231 | 1% | 3% | 2% |
| 3 certos | 147 a 220 | 5% | 60% | 66% |

"Pior" é a soma do Sangue menor que a do pai e que a da mãe. Garantir mais atributos (anilha) ajuda no começo, mas não resolve em linhagem longa; o piso resolve. A tabela do BALANCEAMENTO.md usa outra conta (10 galetos do mato e 3 ovos por geração), por isso os números de lá são diferentes.

## Casais: o que os dados dizem

29 das 31 espécies fazem ninho. Cocórion, Cocórvolt, Garnaparte, Alvorante e Esporacus só têm machos; Esporocó e Sirenocó, só fêmeas. Cocórion, Cocórvolt e Garnaparte só nascem de mãe Faíscocó. Hoje o jogo não mostra isso em lugar nenhum fora da tela do ninho.

## As dezesseis, em uma tabela

| Código | Ideia | Grupo | Tamanho | Ordem sugerida |
|---|---|---|---|---|
| `piso` | Filhote com piso | Menos sorte, mais escolha | Trabalho pequeno | 1 |
| `previa` | O que pode sair | Menos sorte, mais escolha | Trabalho pequeno | 2 |
| `casais` | Quem combina com quem | Menos sorte, mais escolha | Trabalho pequeno | 3 |
| `anilha` | Anilha no pé | Menos sorte, mais escolha | Trabalho médio | sem pressa |
| `pio` | O ovo responde | Enquanto choca | Trabalho pequeno | sem pressa |
| `luz` | Ovo contra a luz | Enquanto choca | Trabalho médio | sem pressa |
| `cestos` | Um ninho de cada povo | Enquanto choca | Trabalho médio | sem pressa |
| `familia` | Nome de família | Depois que nasce | Trabalho médio | 5 |
| `album` | Álbum da família | Depois que nasce | Trabalho médio | sem pressa |
| `apressado` | Filhote aprende depressa | Depois que nasce | Trabalho pequeno | sem pressa |
| `encomenda` | Encomenda de filhote | Depois que nasce | Trabalho médio | sem pressa |
| `presente` | Ovo de presente | Depois que nasce | Trabalho médio | sem pressa |
| `perdido` | Ovo perdido | Surpresas | Trabalho médio | 4 |
| `gemas` | Duas gemas | Surpresas | Trabalho pequeno | sem pressa |
| `mestre` | Ovo do Mestre | Surpresas | Trabalho médio | sem pressa |
| `atras` | Filhote atrás da mãe | Quando vierem as evoluções | Trabalho pequeno | sem pressa |

## Menos sorte, mais escolha

A queixa mais repetida de quem cria bicho: tudo depende de sorte.

### Filhote com piso (`piso`)

*Nenhum atributo sai abaixo do menor dos dois pais.*

Hoje, um atributo que não puxou a ninguém é sorteado de 1 a 40, mesmo com pais ótimos. Com o piso, se a mãe tem 30 e o pai tem 24, o filhote vem de 24 para cima.

- Vale para os cinco atributos que você não escolheu em "Puxou a quem?".
- Continua sorteio: ainda pode sair melhor que os dois.
- O melhor da oitava geração passa de 200 para 230 de Sangue. O máximo é 240.

**De onde veio.** No Palworld é a queixa mais comum: pelo menos dez tópicos. Pedem um ninho que garanta que o filho não nasça pior que os pais. Mas há quem discorde: bicho de ponta tem que dar trabalho.

**Cuidado.** Quem cria por muitas gerações fica mais forte do que hoje. Antes de ligar, eu refaço as contas da Rinha.

**Fontes:** [Palworld, fórum Steam: pedem ninho que garanta](https://steamcommunity.com/app/1623730/discussions/0/4203616172203401534/); [Palworld, fórum Steam: filhote com atributo pior](https://steamcommunity.com/app/1623730/discussions/0/510695796907269645/); [Pokémon, PokéCommunity: criar é inútil?](https://www.pokecommunity.com/threads/is-breeding-pointless-can-it-be-fixed.446365/).

### O que pode sair (`previa`)

*Antes de gastar o milho, a tela mostra o que o filhote pode ter.*

Uma linha para cada atributo: "24 ou mais", "38 certo". Você decide se vale os 5 milhos.

- Trocou a mãe ou o pai, os números mudam na hora.
- O atributo escolhido em "Puxou a quem?" aparece em ouro.

**De onde veio.** Em Pokémon, jogadores pedem para ver o ovo antes de chocar. No Palworld, um artigo chama a criação de funda e mal explicada.

**Cuidado.** Só presta junto com o piso. Sem ele, cinco das seis linhas diriam sempre "1 a 40".

**Antes.** Precisa do Filhote com piso.

**Fontes:** [Pokémon X, GameFAQs: ver o ovo antes de chocar](https://gamefaqs.gamespot.com/boards/696959-pokemon-x/67055470); [Palworld, artigo no Medium: criação funda e mal explicada](https://medium.com/worth-playing-pc/why-your-palworld-breeding-farm-is-a-massive-waste-of-time-and-how-to-fix-it-6a9a0ce5343f).

### Quem combina com quem (`casais`)

*A página de cada galeto mostra com quem ele faz ninho.*

Hoje só se descobre testando no ninho. E há casos difíceis de adivinhar: Cocórvolt, Cocórion e Garnaparte só nascem de mãe Faíscocó.

- Uma fileira de carinhas na página do Galetário.
- Galeto que você ainda não conhece aparece só como sombra.
- Espécie que só tem macho, ou só fêmea, ganha um aviso.

**De onde veio.** É o defeito que apontam na criação do Palworld: funda, mas mal explicada.

**Cuidado.** Quase nenhum. É mostrar o que o jogo já sabe.

**Fontes:** [Palworld, artigo no Medium: criação funda e mal explicada](https://medium.com/worth-playing-pc/why-your-palworld-breeding-farm-is-a-massive-waste-of-time-and-how-to-fix-it-6a9a0ce5343f).

### Anilha no pé (`anilha`)

*Um anel no pé da mãe ou do pai garante um segundo atributo.*

Você põe a anilha em um dos dois antes do ovo. O filhote herda dele mais um atributo, à sua escolha.

- Uma anilha por ovo. Depois ela vai para o pé do filhote.
- De cobre, ferro ou ouro: só muda a cor.

**De onde veio.** No Palworld pedem itens que segurem o que os pais têm de bom, como os que o Pokémon já tem.

**Cuidado.** Sozinha ajuda pouco: 67 de cada 100 filhotes continuam saindo piores. Com o piso, são 3. Por isso eu faria o piso primeiro.

**Antes.** Melhor depois do Filhote com piso.

**Fontes:** [Palworld, fórum Steam: itens para ajudar a criação](https://steamcommunity.com/app/1623730/discussions/0/4361243264666857113/); [Palworld, fórum Steam: por que é tão aleatório?](https://steamcommunity.com/app/1623730/discussions/0/596288556263124293/).

## Enquanto choca

Esperar só é chato quando não acontece nada.

### O ovo responde (`pio`)

*No último minuto o ovo pia, e a mãe responde.*

O ovo pronto hoje só balança. Com o pio, você sabe que está na hora sem abrir tela nenhuma.

- Os pios começam espaçados e vão ficando mais próximos.
- A mãe canta de volta, se estiver no ninho.

**De onde veio.** É assim de verdade: o pintinho pia dentro da casca antes de nascer, e a galinha conversa com ele.

**Cuidado.** O som do pio é novo. Só entra depois que você ouvir e aprovar.

**Fontes:** [Universidade de Bristol: sons do pintinho no ovo](https://vocal-communication.bio.bris.ac.uk/pdfs/Early-life_chick_acoustics.pdf); [Cackle Hatchery: por que o pintinho pia antes de nascer](https://www.cacklehatchery.com/why-chicks-peep-before-hatching/).

### Ovo contra a luz (`luz`)

*De noite, com a lanterna, dá para espiar o ovo.*

Da metade do choco em diante, clique no ninho com a lanterna na mão. A sombra dentro do ovo mostra se é macho ou fêmea, e se tem pena dourada.

- É o que o criador de verdade faz para ver o ovo por dentro.
- Macho ou fêmea passa a ser decidido quando o ovo é posto. Espiar não muda nada.

**De onde veio.** Junta dois pedidos: ter o que fazer na espera e saber antes o que vem.

**Cuidado.** Tira um pouco da surpresa. Por isso só vale da metade em diante e não mostra os atributos.

**Fontes:** [Creatures.com: olhar o ovo contra a luz](https://creatures.com/species/chicken/broody-hen-guide); [Pokémon X, GameFAQs: ver o ovo antes de chocar](https://gamefaqs.gamespot.com/boards/696959-pokemon-x/67055470); [ARK, fórum Steam: a espera da criação](https://steamcommunity.com/app/346110/discussions/0/596274133248025651).

### Um ninho de cada povo (`cestos`)

*O mesmo ninho, com a cara de cada vila.*

Cada vila que já existe vende o seu cesto. É motivo para viajar e para o seu galinheiro não ficar igual ao do vizinho.

- Só muda a aparência: o ovo choca igual.
- Nenhuma vila nova: são as onze que já estão no jogo.

**De onde veio.** Na página de pedidos do Minecraft há gente querendo ninho para a galinha, com ovos diferentes.

**Cuidado.** Cada cesto precisa de um modelo próprio. Na foto só pus uma cor por cima do ninho de hoje.

**Fontes:** [Minecraft, página de pedidos: ninhos e ovos diferentes](https://feedback.minecraft.net/hc/en-us/community/posts/43194376396813-Chicken-Nests-with-Egg-Variants).

## Depois que nasce

Para o filhote virar história, não número.

### Nome de família (`familia`)

*Você dá nome e cor à família, e os descendentes levam.*

O nome aparece na ficha, na Linhagem e na entrada da Rinha: "Taturico, da Família Trovoada".

- Abre quando nasce o seu primeiro neto.
- Pai de uma família e mãe de outra? Você escolhe o nome ao abrir o ovo.

**De onde veio.** No Niche, jogadores anotam os nomes e as famílias num caderno, fora do jogo.

**Cuidado.** Em servidor, o dono pode deixar só nomes prontos, como já é no nome de guerra.

**Fontes:** [Niche, fórum Steam: anotam a família no caderno](https://steamcommunity.com/app/440650/discussions/1/152391246766374997/).

### Álbum da família (`album`)

*A Linhagem olha para os avós. O álbum olha para os filhos e netos.*

Uma página por geração, com o retrato de cada filhote. Toque num retrato e abre a ficha.

- O melhor de cada geração ganha uma moldura.
- Quem você soltou ou trocou fica marcado, não some.

**De onde veio.** No The Monster Breeder reclamam que não há como ver a árvore da família. No Niche ela existe e vira bagunça: por isso lista por geração.

**Cuidado.** O ovo de hoje só anota a espécie e o nome dos pais. O álbum contaria a partir dos ovos novos.

**Fontes:** [The Monster Breeder, avaliações Steam: falta a árvore](https://steamcommunity.com/app/1192440/reviews/?browsefilter=toprated); [Niche, fórum Steam: anotam a família no caderno](https://steamcommunity.com/app/440650/discussions/1/152391246766374997/).

### Filhote aprende depressa (`apressado`)

*XP em dobro até a metade do nível dos pais.*

O filhote nasce no nível 1. Se os pais estão no 40, ele corre até o 20 e depois segue como todo mundo.

- Vale o nível do mais fraco dos dois pais.
- A ficha mostra até onde vai o dobro.

**De onde veio.** Esta é ideia minha: não achei ninguém pedindo.

**Cuidado.** Pais de nível 100 dariam um atalho grande demais. Eu poria um teto no nível 30.

### Encomenda de filhote (`encomenda`)

*A vila pede um filhote, paga em Grãos, e ele vai morar lá.*

O papel no quadro diz a espécie e, às vezes, o que ele precisa ter: "Axococó com Vigor 25 ou mais".

- Depois você vê o filhote pela rua, com o nome que deu.
- Filhote com mais gerações de ninho vale mais.

**De onde veio.** Quem cria muito fica com sobra. No Palworld, vender é mais bem aceito do que abater.

**Cuidado.** É dar adeus a um galeto. A tela pergunta duas vezes, e ninguém é obrigado.

**Fontes:** [Palworld, fórum Steam: vender ou abater as sobras](https://steamcommunity.com/app/1623730/discussions/0/4361242944250853687/).

### Ovo de presente (`presente`)

*Dê um ovo a um amigo. A Linhagem conta quem deu.*

O ovo vai com o tempo parado e volta a chocar no ninho do amigo. É ele quem escolhe "Puxou a quem?".

- Na ficha do filhote fica escrito de quem veio.
- Ovo dado abre a vaga: o limite de três é de cada pessoa.

**De onde veio.** Numa comunidade de Pokémon, a troca de ovos já teve treze edições. Muita gente prefere o ovo porque o bicho nasce seu.

**Cuidado.** O jogo com duas pessoas de verdade eu nunca testei. Vou precisar da sua ajuda.

**Fontes:** [Pokémon, PokéCommunity: a grande troca de ovos, 13ª edição](https://www.pokecommunity.com/threads/start-hatching-the-great-egg-swap-xiii-detective-pikachu-edition.423517/); [Pokémon, PokéCommunity: ovos e troca](https://www.pokecommunity.com/threads/eggs-and-trading.85151/).

## Surpresas

Nem todo ovo precisa ser planejado.

### Ovo perdido (`perdido`)

*De vez em quando, um ninho do mato tem um ovo de verdade.*

Leve para o seu ninho e choque. É mais um motivo para explorar: cada lugar dá ovo dos galetos dali.

- 5 de cada 100 ninhos do mato.
- O galeto que anda com você já fareja ninho cheio de longe.
- Um dos atributos vem sempre de 30 para cima.

**De onde veio.** No Monster Hunter Stories, sair atrás de ovo é parte central do jogo, e o cheiro e o peso dizem se ele é bom.

**Cuidado.** Só de espécie que você já pegou. No Palworld, jogadores dizem que criar bicho nunca capturado estraga a caçada.

**Fontes:** [Monster Hunter Stories 2, PC Gamer: cheiro e peso do ovo](https://www.pcgamer.com/uk/monster-hunter-stories-2-egg-rare-smell-weight); [Palworld, fórum Steam: criar sem ter capturado](https://steamcommunity.com/app/1623730/discussions/0/4203615689063737028/).

### Duas gemas (`gemas`)

*5 de cada 100 ovos trazem gêmeos.*

Só se descobre ao abrir: a casca racha e saem dois. "Puxou a quem?" e o primeiro golpe valem para os dois. O resto é sorteado para cada um.

- Na Linhagem, um aparece ao lado do outro.
- Se o Bando está cheio, eles vão para o Plantel, como sempre.

**De onde veio.** O que as pessoas mais lembram de Monster Rancher é a surpresa de não saber o que ia sair.

**Cuidado.** Galeto demais também cansa. Por isso a chance é baixa.

**Fontes:** [Monster Rancher, ResetEra: a graça da surpresa](https://www.resetera.com/threads/how-good-were-the-monster-rancher-games.13957/page-2); [Dragon Quest Monsters, GameFAQs](https://gamefaqs.gamespot.com/boards/411190-dragon-quest-monsters-the-dark-prince/80636273).

### Ovo do Mestre (`mestre`)

*Vença um Mestre sem perder nenhum galeto e ganhe um ovo dele.*

Vale na revanche da cadeira, com um mote escolhido. Se todos os seus acabarem de pé, ele deixa um ovo do Bando dele.

- Uma vez por Mestre: são sete ovos no jogo inteiro.
- Na Linhagem do filhote, a mãe é a galeta do Mestre.

**De onde veio.** No Monster Sanctuary, o ovo do campeão pede nota máxima. Tem gente que tenta sete ou oito vezes.

**Cuidado.** Também há quem reclame da dificuldade. Aqui não tranca nada: é só um troféu vivo.

**Fontes:** [Monster Sanctuary, fórum Steam: o ovo do campeão](https://steamcommunity.com/app/814370/discussions/0/6741370072208610260/).

## Quando vierem as evoluções

Fica guardada até você fazer as primeiras formas.

### Filhote atrás da mãe (`atras`)

*No primeiro dia, ele segue a mãe pelo terreiro.*

Aonde ela vai, ele vai. Com três filhotes, vira fila.

- Dura um dia do jogo. Depois ele anda sozinho.
- Se a mãe sai com você, ele espera no ninho.

**De onde veio.** Esta é ideia minha: não achei ninguém pedindo.

**Cuidado.** Na foto usei galetos encolhidos, só para mostrar a ideia. Não vou inventar forma nenhuma.

**Antes.** Espera as suas primeiras formas.

## Quatro perguntas

### O que faz um galeto evoluir? (`evolui`)

Nível é simples e todo mundo entende. Façanha é uma tarefa com a cara da família: vencer dez Rinhas na chuva, trabalhar três dias, vencer um Mestre.

**O que eu acho.** Os dois juntos, com a ficha mostrando sempre o que falta. Não saber o que falta é a queixa que mais se repete.

Opções: Só nível; Só façanha; Os dois juntos.

**Fontes:** [Digimon Time Stranger, fórum Steam: o que falta para evoluir](https://steamcommunity.com/app/1984270/discussions/0/601917463282628162/); [Digimobs, Minecraft Forum: evolução com vários pedidos](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/wip-mods/1439034-wip-1-11-2-10-9-17-digimobs-0-9-9-pre-release?page=296); [Pokémon BDSP, GameFAQs: evoluir por amizade](https://gamefaqs.gamespot.com/boards/314255-pokemon-brilliant-diamond/79804282); [Cobblemon, registro do time: evoluir só por troca](https://gitlab.com/cable-mc/cobblemon/-/issues/821).

### Onde aparece a primeira forma? (`onde`)

Se ela só sai do ovo, o ninho vira obrigatório para completar o Galetário. Se também aparece no mato, o ninho é uma escolha.

**O que eu acho.** No mato também, mais rara. Assim quem não gosta de criar não fica preso.

Opções: Só no ninho; No ninho e no mato.

**Fontes:** [Palworld, fórum Steam: criar sem ter capturado](https://steamcommunity.com/app/1623730/discussions/0/4203615689063737028/); [Pokémon, PokéCommunity: criar é inútil?](https://www.pokecommunity.com/threads/is-breeding-pointless-can-it-be-fixed.446365/).

### Dá para segurar a evolução? (`segura`)

Tem gente que se apega à forma pequena.

**O que eu acho.** O jogo pergunta. Quem disser não pode mudar de ideia depois, na ficha.

Opções: Evolui sozinho; O jogo pergunta.

### O tempo do ovo está bom? (`tempo`)

Hoje são 10, 15, 20 ou 30 minutos, pela raridade, e a metade com fogo por perto.

**O que eu acho.** Está bom. Em Palworld e Pixelmon, a espera longa faz muita gente encurtar o choco nas configurações.

Opções: Está bom assim; Mais rápido; Mais devagar.

**Fontes:** [Palworld, fórum Steam: o ovo demora demais](https://steamcommunity.com/app/1623730/discussions/0/4203616172206723045/); [Palworld, fórum Steam: tempo de choco](https://steamcommunity.com/app/1623730/discussions/0/4297068274227658353/); [Pixelmon: servidores que encurtam a espera](https://pixelmonmod.com/viewtopic.php?f=85&t=22321).

## O que ficou de fora

- **Cuidar com hora marcada.** No ARK isso prende a pessoa ao jogo e tira a graça.
- **Ovo que se perde ou é roubado.** O nosso nunca se perde, e é bom assim.
- **Limite de ninhadas por galeto.** No Temtem isso divide os jogadores.
- **Chocar no bolso, andando.** Tira o motivo de ter um ninho bonito em casa.
- **Soltar para repovoar o mato.** Já existe: são os Redutos.
- **Misturar duas espécies numa nova.** Pediria modelos novos, e modelo é com você.

## Outras páginas consultadas

- [ARK: tempo de choco e cuidado](https://steamcommunity.com/app/346110/discussions/0/596274133248025651)
- [Temtem: fertilidade](https://steamcommunity.com/app/745920/discussions/0/3191362449926773462/)
- [Pokémon Scarlet: criação](https://gamefaqs.gamespot.com/boards/359435-pokemon-scarlet/80291029)
- [Pokémon: mudanças pedidas na criação](https://www.pokecommunity.com/threads/changes-to-breeding.366225/)
- [Smogon: como não enlouquecer criando](https://www.smogon.com/forums/threads/how-do-you-stay-sane-while-breeding.3502234/)
- [Monster Crown, crítica](https://www.nookgaming.com/monster-crown-review/)
- [Chao Garden: como nasce](https://chao-island.com/info-center/life-cycle/hatching.html)
- [Minecraft: criação de cavalos](https://minecraft.wiki/w/Horse)
- Mods de criação do Cobblemon: [Cobbreeding](https://modrinth.com/mod/cobbreeding), [DaycarePlus](https://github.com/Provismet/DaycarePlus), [CobbleSafari](https://modrinth.com/mod/cobblesafari), [CobbleGenetics](https://github.com/zacharyd3/CobbleGenetics)
- [Cor da casca dos ovos](https://agrilifetoday.tamu.edu/2025/04/01/why-are-eggs-different-colors/)

As fotos dos cartões saíram da cena `VitrineNinhoCena` (`GALETO_MODULO=VitrineNinho`): são montagens com o que o mod já tem.
