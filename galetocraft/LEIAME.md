# Galetocraft (mod Fabric + GeckoLib)

Galos lendários para o Minecraft **1.21.11**: 33 espécies adultas e oito primeiras formas, do **Pirococó** (#001) ao **Vésperon** (#041), com captura,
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

O arquivo do mod sai em `build/libs/galetocraft-0.23.0.jar`.

Para entregar, vale apertar o arquivo sem mudar nada por dentro (uns 4 MB a menos): `pip install pyoxipng deflate pillow` e depois
`python ../ferramentas/enxugar_jar.py ENTRADA.jar SAIDA.jar`. Ele só grava se cada arquivo abrir igualzinho ao de antes.

Para abrir o jogo de teste já com o mod: `gradlew runClient`.

## Jogar com o mod (instalação normal)
1. Instale o **Fabric Loader** para a 1.21.11 (https://fabricmc.net/use/installer/).
2. Coloque na pasta `mods` do Minecraft:
   - `galetocraft-0.23.0.jar` (deste projeto; se houver um `galetocraft` mais antigo na pasta, apague)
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
| Mestres, fogueira, cadeira na calçada e Noite dos sete | `src/main/java/br/galetocraft/mestre/` |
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
