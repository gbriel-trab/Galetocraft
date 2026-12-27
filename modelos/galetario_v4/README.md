# Galetário V4 · #003 a #023

Opus, comece pela **#003 Esporocó** e siga a ordem da tabela. Os 21 modelos estão separados por número. O #001 Pirococó V4 é a referência aprovada. Preserve o #002 Cocórrego. As demais espécies estão em revisão visual.

![Prancha com os 21 modelos](Galetario_V4_003-023.png)

## Como abrir

Cada ZIP contém uma pasta com o arquivo editável do Blockbench, a textura incorporada, um GLB animado, a prancha de vistas e os quatro recursos da espécie na árvore `assets/galetocraft`. Abra o arquivo .bbmodel no Blockbench. No GLB, selecione um clipe por vez. A escala da prancha é individual.

- A textura usa 128 × 128 pixels, com UV por face. As penas finas usam planos de duas faces. Preserve a transparência recortada e o filtro de vizinho mais próximo.
- A geometria do editor usa a escala de pintura. Os JSON em `assets` já incluem o ajuste uniforme para o renderizador. Para reexportar, use o fator em `medidas.json` nos pivôs, nas origens, nas dimensões dos cubos e nas posições animadas. Mantenha a rotação e os UVs.
- A máscara de brilho só tem cor nas partes luminosas. Mantenha o sufixo `_brilho` nos ossos correspondentes.
- Os sete clipes são `idle`, `walk`, `corrida`, `briga`, `dor`, `ataque` e `ataque_investida`. O código da base escolhe os clipes disponíveis durante o jogo. Corrida e ataque especial dependem da habilitação da espécie no controlador de animação.

## Teste no mod

A base de referência é o commit `07c865844a2f8e364feb3389315bf5387e7b1d2e`, Fabric 1.21.11 e GeckoLib 5.4.5. Teste em uma cópia limpa do projeto.

1. Para as 16 entidades registradas de #003 a #018, ative [o pacote de recursos](Galetocraft_Galetario_V4_003-018_1.21.11.zip) no cliente com o mod instalado. Verifique a Esporocó com `/summon galetocraft:esporoco`. Para desfazer, desative o pacote.
2. Para integrar ao código, use o [patch de recursos](integrar_003-018.patch) na raiz que contém `galetocraft/`. Rode primeiro `git apply --check caminho/integrar_003-018.patch`. Aplique com `git apply caminho/integrar_003-018.patch` se a base for compatível. O patch preserva os registros, os atributos, o combate e as espécies #001 e #002. Se a base mudou, compare os arquivos antes de substituir os recursos correspondentes.
3. **#019 a #023** têm recursos preparados em pastas individuais. O registro do Renacocó está comentado nessa base. Os outros quatro precisam de registro. Confirme as alturas provisórias, as caixas de colisão e a escala do renderizador antes de habilitá-los. Os JSON dessas cinco espécies pressupõem escala de renderização 1.
4. Confira a franja e a flor da Esporocó, o movimento da cauda do Cocórak, as garras do Cocórion e os talismãs do Cocórvolt. Verifique também a passada de quatro patas do Salambrasa, a cauda tripla do Renacocó e a abertura das asas dos dois últimos. A escala do Cocórion inclui folga sob o teto de dois blocos nas poses amostradas.

## Índice

As alturas indicam blocos em repouso. O primeiro número da coluna de peças conta volumes sólidos e o segundo conta planos pintados.

| Nº | Modelo | Elementos | Volumes + planos | Altura |
|---|---|---|---:|---:|
| #003 | [Esporocó](003_Esporoco_V4.zip) | Planta | 34 + 41 | 1.75 |
| #004 | [Cocórak](004_Cocorak_V4.zip) | Terra | 30 + 23 | 3.50 |
| #005 | [Cocórion](005_Cocorion_V4.zip) | Ar | 40 + 20 | 1.94 |
| #006 | [Cocórvolt](006_Cocorvolt_V4.zip) | Elétrico | 30 + 27 | 2.60 |
| #007 | [Taturico](007_Taturico_V4.zip) | Terra | 30 + 7 | 1.20 |
| #008 | [Axococó](008_Axococo_V4.zip) | Água | 43 + 14 | 1.15 |
| #009 | [Vagaló](009_Vagalo_V4.zip) | Elétrico | 30 + 15 | 1.20 |
| #010 | [Morcegalo](010_Morcegalo_V4.zip) | Ar | 22 + 13 | 1.25 |
| #011 | [Espinhocó](011_Espinhoco_V4.zip) | Planta | 20 + 30 | 1.25 |
| #012 | [Salambrasa](012_Salambrasa_V4.zip) | Fogo | 35 + 13 | 1.10 |
| #013 | [Quartzaló](013_Quartzalo_V4.zip) | Terra + Elétrico | 23 + 22 | 1.50 |
| #014 | [Carangocó](014_Carangoco_V4.zip) | Água + Terra | 38 + 12 | 1.50 |
| #015 | [Faíscocó](015_Faiscoco_V4.zip) | Fogo + Elétrico | 29 + 17 | 1.55 |
| #016 | [Libelocó](016_Libeloco_V4.zip) | Água + Ar | 25 + 9 | 1.50 |
| #017 | [Castorocó](017_Castoroco_V4.zip) | Planta + Terra | 27 + 11 | 1.34 |
| #018 | [Mariposocó](018_Mariposoco_V4.zip) | Fogo + Planta | 26 + 19 | 1.65 |
| #019 | [Renacocó](019_Renacoco_V4.zip) | Fogo | 30 + 25 | 2.50 |
| #020 | [Frankocó](020_Frankoco_V4.zip) | Terra + Elétrico | 36 + 26 | 2.88 |
| #021 | [Cabacocó](021_Cabacoco_V4.zip) | Planta + Terra | 52 + 24 | 2.69 |
| #022 | [Sirenocó](022_Sirenoco_V4.zip) | Água + Ar | 39 + 42 | 2.44 |
| #023 | [Quetzacocó](023_Quetzacoco_V4.zip) | Ar + Planta + Nexo | 39 + 41 | 3.25 |

## Verificações

Os 21 GLBs foram importados no Blender 4.3.2. Foram conferidos hierarquia, UVs, textura, máscara, chaves de animação e fechamento dos ciclos. A aplicação e a reversão do patch foram verificadas em uma cópia dos recursos de referência. O [manifesto](manifesto.json) registra medidas e hashes dos arquivos. O teste visual no Blockbench e a execução no Minecraft permanecem pendentes.
