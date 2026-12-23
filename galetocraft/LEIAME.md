# Galetocraft (mod Fabric + GeckoLib)

Galos lendários para o Minecraft **1.21.11**: 24 espécies, do **Pirococó** (#001) ao **Wukocó** (#024), com captura,
Rinha por turnos, Mestres e Galetário.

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

O arquivo do mod sai em `build/libs/galetocraft-0.2.0.jar`.

Para abrir o jogo de teste já com o mod: `gradlew runClient`.

## Jogar com o mod (instalação normal)
1. Instale o **Fabric Loader** para a 1.21.11 (https://fabricmc.net/use/installer/).
2. Coloque na pasta `mods` do Minecraft:
   - `galetocraft-0.2.0.jar` (deste projeto; se houver um `galetocraft` mais antigo na pasta, apague)
   - **Fabric API** para 1.21.11
   - **GeckoLib** (Fabric) 5.4.5 para 1.21.11
3. No jogo, os ovos geradores das 24 espécies ficam na aba de ovos geradores do modo criativo. Para testar os encontros
   raros: `/galetos encontro <especie>` (operador).

## Onde fica cada coisa
| O quê | Arquivo |
|---|---|
| Comportamento no mundo (passeio, sono, voo, sons, desmaio) | `src/main/java/br/galetocraft/entidade/GaloEntity.java` |
| Registro das espécies (tamanho, vida, velocidade) e dos ovos | `src/main/java/br/galetocraft/registro/` |
| Rinha (regras, passivas, clipe de cada golpe) | `src/main/java/br/galetocraft/rinha/` |
| Surgimento e encontros raros | `src/main/java/br/galetocraft/spawn/` |
| Desenho, tamanho, olhar e brilho | `src/client/java/br/galetocraft/client/GaloRenderer.java` |
| Fichas, golpes, habitats e lista de clipes | `src/main/resources/galetocraft_dados/` |
| Modelo 3D aprovado (formato GeckoLib/Bedrock) | `src/main/resources/assets/galetocraft/geckolib/models/entity/<id>.geo.json` |
| Animações aprovadas | `src/main/resources/assets/galetocraft/geckolib/animations/entity/<id>.animation.json` |
| Animações de complemento (dormir, piscar, corrida, desmaio…) | `…/animations/entity/<id>_vida.animation.json` |
| Textura e partes que brilham no escuro | `src/main/resources/assets/galetocraft/textures/entity/<id>.png` e `<id>_glowmask.png` |
| Nome no jogo | `src/main/resources/assets/galetocraft/lang/pt_br.json` |

## Atualizar um modelo
A coleção oficial fica em `../modelos/aprovados/` (manifesto com SHA-256, `.bbmodel`, `.glb` e os 4 arquivos de cada
espécie em `recursos/`). Não edite os arquivos dentro do mod: troque na coleção e rode, na raiz do repositório:

```
python modelos/aprovados/validar.py
python ferramentas/integrar_aprovados.py
```

O segundo comando copia tudo sem mudar nada nos aprovados e refaz só os complementos e a lista de clipes
(`galetocraft_dados/animacoes.json`). O tamanho no jogo vem da altura registrada em `ModEntidades.java`: o modelo pode vir em
qualquer escala.

## Testar
- `gradlew test`: regras e dados, sem abrir o jogo.
- `gradlew runClientGameTest`: abre o jogo e tira fotos de cada espécie (`GALETO_GALERIA=wukoco,sirenoco` escolhe quais).
- `GALETO_VIDA=mundo`: passeio, voo, sono, dor, desmaio e encontros raros. `GALETO_VIDA=rinha`: os golpes com animação própria.
- `GALETO_JOGABILIDADE=1` e `GALETO_SUPORTES=1`: telas, captura, Mestres e golpes de suporte.
