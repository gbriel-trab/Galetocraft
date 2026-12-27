# Um povo novo

Um povo é um punhado de arquivos só dele. Dos arquivos comuns, só um muda: o desenho dele no estandarte, em `ferramentas/estandartes/povos.py`. `<id>` só tem letras de a a z.

| Arquivo | O que tem |
|---|---|
| `ferramentas/vilas/estilos/<id>.py` | a arquitetura: casas, praça, marco, árvores, barracas, plantas de obra |
| `ferramentas/povos/<id>.py` | a gente (um corpo por linha), os dois aprendizes, o prato, a parede da loja |
| `galetocraft_dados/povos/<id>.json` | o que o jogo lê: galetos da terra, quem mora, nomes, prato, o que cada banca tem |
| `ferramentas/idiomas/povo_<id>.json` | todos os textos, em português e inglês |

Os modelos prontos são `estepe`, `nilo`, `edo` e `amanha`. A pesquisa de cada povo, com os endereços, está em `estudos/povos_do_mundo/`.

## A ordem

1. Ler a pesquisa do povo e escolher uma época, um lugar e um jeito de trabalhar. País e língua, um só.
2. Escrever o estilo. Olhar cada peça sem abrir o jogo:
   - `python3 ver_vila.py <id> folha saida.png [hora] [peça…]` (peça = nome da função, com `:1`, `:2` ou `:3` para as outras cores; também `banca:quitutes`, `poco`, `fonte`, `parado`, `poste`, `arvore`…);
   - `python3 ver_vila.py <id> sitio|vila|cidade [semente] saida.png [dia|tarde|noite] [plano|ladeira|morro|rio]`.
3. `python3 gerar_vilas.py --provar <id>` diz tudo o que está errado sem escrever nada. Com zero erros, `python3 gerar_vilas.py <id>` grava as peças e o índice `povos.json`.
4. Escrever a gente, o prato e a parede: `python3 gerar_povos.py --ver folha.png <id>` mostra, `python3 gerar_povos.py <id>` grava.
5. Desenhar o `povo_<id>` em `estandartes/povos.py` (é o prêmio de quem vence cinco vezes o aprendiz de lá) e rodar `python3 gerar_estandarte.py`.
6. Escrever o `.json` e os textos, e rodar `python3 idiomas.py`.
7. Testes: `ConferirVilasTest`, `PovosTest`, `GaletosDaVilaTest`, `AprendizesTest`, `PlantasTest`, `LinhaSoTest`, `TextosDasTelasTest`.
8. No jogo: cena Vila com `GALETO_ESTILO=<id>` nos três tamanhos, cena Povos com `GALETO_POVO=<id>` e cena Aprendiz com `GALETO_ESTILO=<id>`.

## O estilo

`CHAO = 3`: o chão fica em y = 3 e os pés em y = 4. A frente da peça é o norte (z = 0), e x cresce para a esquerda de quem olha da rua. O meio da frente (`x = largura // 2, z = 0, y = 4`) é do encaixe com a rua.

O que o arquivo entrega no fim: `BIOMAS`; `CASAS` (quatro funções que recebem a cor de 0 a 3, até 17 de frente e 21 de fundo, uma delas até 13 × 17); `GRANDES` (duas); `MARCO`; `TERREIRO` (com poleiro); `VERDES` (duas); `BENZEDEIRA` (a casa de cura); `PRACINHA`; `PLANTAS` (casinhas soltas, de 150 a 400 blocos contados do chão para cima, sem capacho, banca, poleiro nem nada que caia).

Toda casa tem `capacho`, `lampiao`, marcas de lugar (`ponto`, `banco`, `quintal`, `porta`) e um pouco de serviço para os galetos (`servico`).

**O largo é igual em todo povo** (27 × 27, 39 × 39 e 57 × 49, com a roda livre de raio 9,5 no meio). Também ficam livres os lugares do quadro de pedidos e das coisas dele (`galetocraft_dados/pedidos.json`): o `--provar` recusa quem põe alguma coisa ali.

O que mais dá errado:

- Quintal fechado por muro: só passa se a porta dos fundos estiver marcada.
- Banco e ponto têm de ser alcançáveis a pé por fora. Banco de varanda conta.
- Lanterna pendurada só embaixo de bloco cheio ou de laje de cima.
- Casa sem janela fica escura de dia: pôr janela ou lanterna acesa.
- Escada de mão precisa de bloco inteiro atrás.
- Tapete embaixo ou ao lado de viga a dois blocos do chão: ninguém consegue sair de lá.
- Folha de janela aberta na altura do rosto, bem no lugar de quem vende.
- Folha de árvore em cima da roda do largo: `p.na_roda(x, z)` diz o que é da roda.
- Janela ou estampa em "+" parece cruz; flor de cinco pétalas miúda parece caveira.
- Bloco de planta que dá coisa de valor precisa de custo em `obra.json`.

## A gente

Dez corpos ou mais: pelo menos quatro mulheres, quatro homens e duas crianças. **Todos os tons de pele em toda vila**, e o mesmo desenho de olho para todo mundo. As peças de roupa que servem a vários povos estão em `roupeiro.py`; as que são só de um, no arquivo dele.

**Os aprendizes** (`APRENDIZ`, uma moça e um moço): são os jovens que querem ser Galistas. O roupeiro veste cada um três vezes, de `roupa` com o chapéu `grande` emprestado, depois com o lenço vermelho, e por fim com a roupa de `festa`, o chapéu da `cabeca` e a `pena`. O chapéu grande não pode tapar os olhos de quem olha de frente.

São 30 nomes de mulher e 30 de homem (até 16 letras), de gente comum: nada de divindade, profeta, rei ou personagem.

## Os dados

- `galetos`: quatro Caipiras e no máximo um mais raro.
- `peso`: `{"sitio": 12, "vila": 8, "cidade": 4}`. O bioma pode repetir em vários povos.
- `prato`: fome 6, um efeito de 10 a 60 segundos que nenhum outro prato tem.
- `lanterna`: o que a gente dali leva na mão nas noites de lua cheia: um bloco que acende (luz 9 ou mais) e que nenhum outro povo leva. Tocha vai em pé, segura pelo cabo; o resto pende da mão.
- O celeiro do povo fica em `galetocraft_dados/trio.json` (a `cor` do grão, que tem de se ver no chão dos biomas dele) e no texto `trio.grao.<id>` de `eventos.json` ("a cevada", "the barley").
- O caixote do concurso de canto, com o pano do povo, é uma função em `ferramentas/gerar_palco.py` com o nome dele (`CantoTest` cobra).
- O fundo das fotos tiradas lá é uma função em `ferramentas/gerar_fundos.py` com o nome dele (`python3 gerar_fundos.py <id>`; para ver antes, `--ver FOLHA.png`). As figuras da gente e dos aprendizes nas fotos saem de `python3 gerar_fotos.py gente` (`FotoTest` cobra as duas coisas).
- `bancas`: de três a seis coisas por ofício. Tudo precisa de preço em `comercio.json`, ou da forma `{"8 minecraft:bamboo": 10}`. Quem compra e vende nunca pode dar lucro sem trabalho: a venda custa pelo menos o dobro do que alguém paga.

## Os textos

`povo.<id>`; `povo.<id>.oi.1–8` (o cumprimento na língua dele, em letra latina, com o sentido dentro da frase); `povo.<id>.prosa.1–6.a` e `.b`; `vila.nome.<id>.{sitio,vila,cidade}.0–2`; `vila.lugar.<id>.0–17`; `comercio.fala.terra.<id>.1–7`; `oficio.<oficio>.<id>` para os que mudam de nome; `planta.<id>.<casa>`; o prato e a dica dele; `estandarte.desenho.povo_<id>` e `estandarte.como.povo_<id>` (em `idiomas/estandarte.json`). O jogo conta quantos há de cada família.

## Com respeito

- Gente que trabalha, conversa e recebe bem. Sem caricatura e sem traje de cerimônia como fantasia: nada de cocar, coroa ou máscara. Arma também não.
- Nenhum símbolo religioso e nenhuma letra antiga de enfeite: cruz, estrela, crescente, suástica, nó sem fim, portal de santuário, altar, estátua de divindade.
- Nada escrito nas placas: elas levam desenho.
- Povo vivo se conta no presente. Desenho que tem dono não se copia.
- O marco da vila é obra de trabalho: torre de vigia, silo, moinho, relógio de sol.
- Prato sem frango, peru, pato ou ovo. O botequim é casa de chá ou de café.
- Um povo não pode ficar parecido com outro: a silhueta da casa, vista de longe, tem de ser só dele.
