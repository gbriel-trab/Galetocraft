# Galetocraft (mod Fabric + GeckoLib)

Galos lendários para o Minecraft **1.21.11**.

Os modelos antigos foram retirados (continuam no histórico do git). As espécies novas chegam modeladas pelo
GPT Astra seguindo o [contrato de rig](../docs/animacao/CONTRATO_RIG.md) e são animadas com a ferramenta de
`../ferramentas/animacao/` (ver o [estudo de animação](../docs/animacao/ESTUDO_ANIMACAO_COBBLEMON.md) e o
[estudo de efeitos elementais](../docs/animacao/ESTUDO_EFEITOS_ELEMENTAIS.md)).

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

O arquivo do mod sai em `build/libs/galetocraft-0.1.0.jar`.

Para abrir o jogo de teste já com o mod: `gradlew runClient`.

## Jogar com o mod (instalação normal)
1. Instale o **Fabric Loader** para a 1.21.11 (https://fabricmc.net/use/installer/).
2. Coloque na pasta `mods` do Minecraft:
   - `galetocraft-0.1.0.jar` (deste projeto)
   - **Fabric API** para 1.21.11
   - **GeckoLib** (Fabric) 5.4.5 para 1.21.11
3. No jogo, os **ovos geradores** das espécies ficam na aba de ovos geradores do modo criativo.

## Onde fica cada coisa
| O quê | Arquivo |
|---|---|
| Comportamento de todo galo (IA, sono, golpes, qual animação toca) | `src/main/java/br/galetocraft/entidade/GaloEntity.java` |
| Lista de espécies (tamanho, vida, velocidade, dano) e ovos | `src/main/java/br/galetocraft/registro/` |
| Desenho, olhar, nível de detalhe, brilho | `src/client/java/br/galetocraft/client/` (`GaloRenderer`, `BrilhoParcialGeoLayer`) |
| Modelo 3D de cada espécie | `src/main/resources/assets/galetocraft/geckolib/models/entity/<id>.geo.json` |
| Animações de cada espécie | `src/main/resources/assets/galetocraft/geckolib/animations/entity/<id>.animation.json` |
| Textura / partes que brilham | `src/main/resources/assets/galetocraft/textures/entity/<id>.png` / `<id>_glowmask.png` |
| Nomes no jogo | `src/main/resources/assets/galetocraft/lang/pt_br.json` e `en_us.json` |

## Adicionar uma espécie
1. Copie para os lugares acima o `<id>.geo.json`, o `<id>.png` (e o `<id>_glowmask.png`, se houver) entregues pelo
   GPT Astra.
2. Registre em `ModEntidades.java` (o modelo da linha está comentado lá):
   `galo("<id>", largura, altura, imuneAFogo, vida, velocidade, dano)`.
3. Ponha o perfil de movimento da ficha da espécie em `PERFIS` no `../ferramentas/animacao/gerar.py` e gere as
   animações (na raiz do repositório):

   ```
   python ferramentas/animacao/gerar.py <id> --rig     # confere o rig
   python ferramentas/animacao/gerar.py <id>           # grava <id>.animation.json no mod
   ```
4. Revise com a prévia (`ferramentas/animacao/previa_anim.py`) e no jogo.
5. Ovo gerador (item `<id>_spawn_egg`): `items/<id>_spawn_egg.json` apontando para
   `galetocraft:item/<id>_spawn_egg`, `models/item/<id>_spawn_egg.json` (`"parent": "minecraft:item/generated"`,
   `layer0` = `galetocraft:item/<id>_spawn_egg`) e a textura `textures/item/<id>_spawn_egg.png` (16×16).
6. Nomes: `entity.galetocraft.<id>` e `item.galetocraft.<id>_spawn_egg` nos dois arquivos de idioma.

As animações também podem ser retocadas no **Blockbench** (plugin *GeckoLib Animation Utils*), na aba **Animar**;
mas, se forem geradas de novo, o retoque é perdido: o ajuste que deve ficar vai no perfil ou no gerador.
