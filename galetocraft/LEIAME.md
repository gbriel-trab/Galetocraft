# Galetocraft (mod Fabric + GeckoLib)

Galos lendários para o Minecraft **1.21.11**: 44 espécies adultas e oito primeiras formas, do **Cinerim** (001 no Galetário) ao **Nidhárok** (052), com captura,
Rinha por turnos, Mestres, Galetário, mapa e vilas com lojas.

## Versões
| Item | Versão |
|---|---|
| Minecraft | 1.21.11 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.141.6+1.21.11 |
| GeckoLib (Fabric) | 5.4.5 |
| Java para rodar o Gradle | 25 (Eclipse Temurin), exigido pelo Loom 1.19 |
| Java do mod (alvo) | 21, o mesmo do Minecraft 1.21.11 |

## Compilar
No terminal, dentro desta pasta, com o Java 25 ativo:

```
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot
gradlew build
```

O arquivo do mod sai em `build/libs/galetocraft-0.28.0.jar`.

Para entregar, vale apertar o arquivo sem mudar nada por dentro (uns 4 MB a menos): `pip install pyoxipng deflate pillow` e depois
`python ../ferramentas/enxugar_jar.py ENTRADA.jar SAIDA.jar`. Ele só grava se cada arquivo abrir igualzinho ao de antes.

Para abrir o jogo de teste já com o mod: `gradlew runClient`.

## Jogar com o mod (instalação normal)
1. Instale o **Fabric Loader** para a 1.21.11 (https://fabricmc.net/use/installer/).
2. Coloque na pasta `mods` do Minecraft:
   - `galetocraft-0.28.0.jar` (deste projeto; se houver um `galetocraft` mais antigo na pasta, apague)
   - **Fabric API** para 1.21.11
   - **GeckoLib** (Fabric) 5.4.5 para 1.21.11
3. No jogo, os ovos geradores de todas as espécies ficam na aba de ovos geradores do modo criativo. Para testar os encontros
   raros: `/galetos encontro <especie>` (operador).

## Onde fica cada coisa
| O quê | Arquivo |
|---|---|
| Comportamento no mundo (passeio, sono, voo, sons, desmaio) | `src/main/java/br/galetocraft/entidade/GaloEntity.java` |
| Registro das espécies (tamanho, vida, velocidade) e dos ovos | `src/main/java/br/galetocraft/registro/` |
| Rinha (regras, passivas, clipe de cada golpe, chuva do céu, estandarte) | `src/main/java/br/galetocraft/rinha/` |
| Visitas, encontros raros, a Lenda, níveis do mato e canto da manhã | `src/main/java/br/galetocraft/spawn/` |
| Mestres, fogueira, cadeira na calçada e Noite dos nove | `src/main/java/br/galetocraft/mestre/` |
| Poleiro, balaio da manhã, arrasta-pé, saudade, galeto no braço e montaria | `src/main/java/br/galetocraft/casa/` |
| Vilas, sítios e cidades: casas, moradores, rotina do dia, galetos que moram lá, quadro de pedidos | `src/main/java/br/galetocraft/vila/`; as construções saem de `../ferramentas/gerar_vilas.py` e os onze povos do mundo ficam em `galetocraft_dados/povos/` |
| Galetos na base: talentos, companheiro, postos e Prancheta de Obra | `src/main/java/br/galetocraft/trabalho/`; quem sabe o quê fica em `galetocraft_dados/talentos.json` |
| Chefes: chefões de coroa, Donos do Pedaço, casa que anda, ruínas, Mutirão, galo sem sono e velho do Fim | `src/main/java/br/galetocraft/chefe/`; os números dos chefões ficam em `galetocraft_dados/chefoes.json` |
| Vida no mato (passeio, turmas, briga por território) e terras dominadas (chefe, invasor) | `src/main/java/br/galetocraft/mato/vida/` e `terra/` |
| Revoada, Trio do Papo Furado e concurso de canto | `src/main/java/br/galetocraft/evento/` |
| Fotógrafo, corrida montada, balança e mapa rasgado | `src/main/java/br/galetocraft/{foto,corrida,balanca,rasgado}/` |
| Lojas, Grãos, falas, notícias e histórias | `src/main/java/br/galetocraft/comercio/`; os preços ficam em `galetocraft_dados/comercio.json` |
| Mapa, mapinha, marcas e lugares | `src/main/java/br/galetocraft/mapa/` e `src/client/java/br/galetocraft/client/mapa/` |
| Comida, marmita e adereço da Rinha | `src/main/java/br/galetocraft/itens/`; os números ficam em `galetocraft_dados/itens.json` |
| Recados guardados, preferências e a Pena do jogador | `src/main/java/br/galetocraft/jogador/` |
| Cartela do terreiro, caderneta e o bilhete "Agora" | `src/main/java/br/galetocraft/meta/` |
| Bando, Plantel, captura, penas especiais e quadros das alas | `src/main/java/br/galetocraft/captura/`; as chances ficam em `galetocraft_dados/penas.json` |
| Galo do telhado, canto raro e pena dourada | `src/main/java/br/galetocraft/mundo/` |
| Escada do galinheiro, espantalho desafiante e Copa dos Espantalhos | `src/main/java/br/galetocraft/desafio/` |
| Compadres, de volta ao mato e troca entre amigos | `src/main/java/br/galetocraft/lacos/` |
| Rival, galista de passagem, bandinha e estreia | `src/main/java/br/galetocraft/{rival,galista,banda,estreia}/` |
| Desenho, tamanho, olhar e brilho | `src/client/java/br/galetocraft/client/GaloRenderer.java` |
| Fichas, golpes, habitats, lista de clipes e os números de cada novidade | `src/main/resources/galetocraft_dados/` |
| Modelo 3D aprovado (formato GeckoLib/Bedrock) | `src/main/resources/assets/galetocraft/geckolib/models/entity/<id>.geo.json` |
| Animações | `src/main/resources/assets/galetocraft/geckolib/animations/entity/<id>.animation.json`, feitas por `../ferramentas/animacao/mestre/gerar_galetos.py`: não edite o arquivo à mão, mude o gerador |
| Que gesto do corpo cada golpe usa | `src/main/resources/galetocraft_dados/gestos.json`, feito por `../ferramentas/animacao/mestre/golpes.py` |
| Textura e partes que brilham no escuro | `src/main/resources/assets/galetocraft/textures/entity/<id>.png` e `<id>_glowmask.png` |
| Textos do jogo, em português e em inglês | `../ferramentas/idiomas/*.json`; depois rode `python ferramentas/idiomas.py` na raiz do repositório, que refaz `lang/pt_br.json` e `lang/en_us.json`. O português de golpes, passivas, hábitos, estados, climas e Mestres vem dos dados: mude lá e rode antes `python ferramentas/textos_dados.py` |

## Os dois números de cada galeto
O **número de criação** é o da pasta do modelo em `../modelos/aprovados/`, o da ficha e o dos golpes: nunca muda. O **número do
Galetário** é o lugar no livro, e sai sozinho de uma regra só (`../ferramentas/galetario.py`): primeiro os oito iniciais, cada um
com a forma pequena antes da final; depois, por raridade, do mais comum ao mais raro; as Lendas fecham o livro. Galeto novo entra no
lugar certo quando se roda `revisao_combate.py`. Para ver esta tabela de novo: `python ferramentas/galetario.py --tabela`.

| Galetário | Nome | Raridade | Elementos | Nº de criação |
|---|---|---|---|---|
| 001 | Cinerim | Raro | Fogo | #033 |
| 002 | Pirococó | Mítico | Fogo | #001 |
| 003 | Marulino | Raro | Água | #034 |
| 004 | Cocórrego | Mítico | Água | #002 |
| 005 | Oleana | Raro | Planta | #035 |
| 006 | Esporocó | Mítico | Planta | #003 |
| 007 | Dunico | Raro | Terra | #036 |
| 008 | Cocórak | Mítico | Terra | #004 |
| 009 | Ventisco | Raro | Ar | #037 |
| 010 | Cocórion | Mítico | Ar | #005 |
| 011 | Trovim | Raro | Elétrico | #038 |
| 012 | Cocórvolt | Mítico | Elétrico | #006 |
| 013 | Cisneve | Raro | Gelo | #039 |
| 014 | Cisnevão | Mítico | Gelo | #030 |
| 015 | Corvino | Raro | Escuridão | #040 |
| 016 | Corvéu | Mítico | Escuridão | #031 |
| 017 | Salambrasa | Comum | Fogo | #012 |
| 018 | Mariposocó | Comum | Fogo e Planta | #018 |
| 019 | Axococó | Comum | Água | #008 |
| 020 | Polvocó | Comum | Água | #043 |
| 021 | Baiacó | Comum | Água | #044 |
| 022 | Carangocó | Comum | Água e Terra | #014 |
| 023 | Tartugalo | Comum | Água e Terra | #042 |
| 024 | Libelocó | Comum | Água e Ar | #016 |
| 025 | Espinhocó | Comum | Planta | #011 |
| 026 | Castorocó | Comum | Planta e Terra | #017 |
| 027 | Taturico | Comum | Terra | #007 |
| 028 | Garnaparte | Comum | Terra | #025 |
| 029 | Quartzaló | Comum | Terra e Elétrico | #013 |
| 030 | Morcegalo | Comum | Ar e Escuridão | #010 |
| 031 | Vagaló | Comum | Elétrico e Escuridão | #009 |
| 032 | Esporacus | Raro | Fogo e Planta | #028 |
| 033 | Faíscocó | Raro | Fogo e Elétrico | #015 |
| 034 | Martélion | Raro | Água e Terra | #045 |
| 035 | Medusíria | Raro | Água e Elétrico | #047 |
| 036 | Morsgard | Raro | Água e Gelo | #046 |
| 037 | Abissolume | Raro | Água e Escuridão | #048 |
| 038 | Kintsugema | Raro | Terra e Água | #029 |
| 039 | Orcarrasco | Épico | Água e Fogo | #050 |
| 040 | Glacibala | Épico | Água e Gelo | #049 |
| 041 | Karakanto | Épico | Planta e Terra | #026 |
| 042 | Cabacocó | Épico | Planta e Escuridão | #021 |
| 043 | Frankocó | Épico | Terra e Elétrico | #020 |
| 044 | Renacocó | Mítico | Fogo | #019 |
| 045 | Sirenocó | Mítico | Água e Ar | #022 |
| 046 | Abissário | Mítico | Água e Escuridão | #052 |
| 047 | Alectarion | Mítico | Terra | #032 |
| 048 | Alvorante | Mítico | Ar e Escuridão | #027 |
| 049 | Vésperon | Mítico | Escuridão e Gelo | #041 |
| 050 | Quetzalcocó | Lendário | Ar e Planta | #023 |
| 051 | Wukocó | Lendário | Ar e Terra | #024 |
| 052 | Nidhárok | Lendário | Escuridão e Fogo | #051 |

## Atualizar um modelo
A coleção oficial fica em `../modelos/aprovados/` (manifesto com SHA-256, `.bbmodel`, `.glb` e os 4 arquivos de cada
espécie em `recursos/`). Não edite os arquivos dentro do mod: troque na coleção e rode, na raiz do repositório:

```
python modelos/aprovados/validar.py
python ferramentas/integrar_aprovados.py
```

O segundo comando copia modelo, textura e brilho sem mudar nada neles. As animações vêm depois, em
`ferramentas/animacao/mestre`: `python3 gerar_galetos.py <id>`, que também refaz a lista de clipes
(`galetocraft_dados/animacoes.json`). O tamanho no jogo vem da altura registrada em `ModEntidades.java`: o modelo pode vir em
qualquer escala.

## Testar
- `gradlew test`: regras e dados, sem abrir o jogo.
- `gradlew runClientGameTest`: abre o jogo e tira fotos de cada espécie (`GALETO_GALERIA=wukoco,sirenoco` escolhe quais).
- `GALETO_VIDA=mundo`: passeio, voo, sono, dor, desmaio e encontros raros. `GALETO_VIDA=rinha`: os golpes com animação própria.
- `GALETO_JOGABILIDADE=1` e `GALETO_SUPORTES=1`: telas, captura, Mestres e golpes de suporte.
- `GALETO_MODULO=Estreia,Poleiro`: só essas cenas (a lista está em `src/gametest/java/br/galetocraft/teste/cena/`); com
  `GALETO_LINGUA=en_us`, em inglês.
- `GALETO_DEDICADO=Reentrada,Troca`: essas cenas num servidor dedicado, com o jogador entrando pela rede (junto com `GALETO_MODULO`,
  que pode ficar vazio). O servidor de teste sobe com o contrato do Minecraft aceito (<https://aka.ms/MinecraftEULA>).
- `GALETO_MUNDO=normal`: o jogo de teste num mundo com relevo e biomas, sem construções; `GALETO_MUNDO=inteiro`: com as vilas
  nascendo junto (é o que a cena `VilaNoMundo` pede).
- `GALETO_ANTIGO=1`: abre um mundo salvo pela versão 0.1.0 e confere que nada do jogador se perde.
