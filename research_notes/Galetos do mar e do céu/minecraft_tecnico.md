# Como povoar o mar e o céu do Minecraft Java 1.21.11 (Fabric + GeckoLib)

Como ler: **[código]** = conferido no bytecode oficial da 1.21.11 com os mapeamentos da Mojang, ou nos JSON do jar. **[fonte do mod]** = lido no código-fonte do mod no GitHub. **[busca]** = só o trecho mostrado pela busca, página não aberta (minecraft.wiki e a API do Modrinth estão bloqueados na rede desta sessão). Contas feitas aqui estão marcadas como "conta".

## 1. O que a 1.21.11 já tem no mar e no céu, e o que está vazio

### Takeaway
O mar tem pouca variedade e as regras do próprio jogo deixam o meio e o fundo quase sem vida. O céu aberto do Overworld não tem estrutura nenhuma, e a única criatura que nasce lá em cima é o phantom, à noite. Papagaio nasce no chão da selva e o happy ghast não nasce em bioma nenhum.

### Cited Findings
**Mar**
- [código] Nascimento por bioma (peso; mínimo e máximo do grupo). Oceano e oceano profundo: bacalhau 10 (3–6), lula 1 (1–4), golfinho 1 (1–2), nautilus 5 (1), lula brilhante 10 (4–6), afogado 5 (1). Oceano morno: peixe tropical 25 (8), baiacu 15, lula 10, golfinho 2, nautilus 5. Oceano congelado: salmão 15, lula 1, nautilus 2, urso-polar 1. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar) (`data/minecraft/worldgen/biome/*.json`)
- [código] Bacalhau, salmão, baiacu, lula e golfinho só nascem perto da superfície, de **Y 50 a 61** na prática: `WaterAnimal.checkSurfaceWaterAnimalSpawnRules` (e o equivalente de `AgeableWaterCreature`) exige `seaLevel-13 <= y <= seaLevel` (nível do mar 63), com água acima e abaixo. O peixe tropical segue a mesma faixa, menos em `lush_caves`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Nautilus: Y 38 a 58 (`AbstractNautilus.checkNautilusSpawnRules`, `seaLevel-25` a `seaLevel-5`). Lula brilhante: Y 30 para baixo e escuridão total (`GlowSquid.checkGlowSquidSpawnRules`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Afogado no oceano: `y < seaLevel-5`, sorteio de 1 em 40 e escuridão (`Drowned.checkDrownedSpawnRules`). Se nascer com tridente, tem 50% de chance de vir montado num nautilus zumbi (fora de rios e se não for filhote). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Guardiões só aparecem pela lista própria do monumento (`spawn_overrides` em `structure/monument.json`: guardião, grupo 2–4). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Estruturas de água, com espaçamento médio em chunks: ruína oceânica 20, naufrágio 24, monumento 32; tesouro enterrado é por sorteio de 1% por chunk. Ruína e naufrágio têm `spawn_overrides` vazio, ou seja, **nenhuma criatura própria**. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar) (`worldgen/structure_set`, `worldgen/structure`)
- [código] Nautilus é montaria de mar: 15 de vida, disparada (dash) com recarga de 40 ticks, e dá ao cavaleiro o efeito `BREATH_OF_THE_NAUTILUS`, renovado enquanto montado (`AbstractNautilus.applyEffects`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [busca] A 1.21.11 (Mounts of Mayhem, 09/12/2025) trouxe nautilus, nautilus zumbi, armadura de nautilus, camel husk, parched e lança. — [changelog oficial](https://feedback.minecraft.net/hc/en-us/articles/41809981427213-Minecraft-Java-Edition-1-21-11-Mounts-of-Mayhem)

**Céu**
- [código] Nenhum bioma de pico tem criatura voadora: `jagged_peaks` e `frozen_peaks` têm cabra; `stony_peaks` não tem nenhum animal. O morcego está na lista dos biomas de superfície conferidos, mas `Bat.checkBatSpawnRules` recusa qualquer posição na superfície ou acima dela. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Happy ghast e phantom não estão na lista de nenhum bioma; papagaio só nas selvas (`jungle`, `bamboo_jungle`), com posição `ON_GROUND`. O happy ghast tem 20 de vida, leva até 4 passageiros (`canAddPassenger`), fica num raio de 64 blocos da "casa" sem arreio (32 com arreio ou filhote) e se cura mais rápido nas nuvens ou na chuva (1 ponto a cada 20 ticks, contra 600). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [busca] O happy ghast chegou na 1.21.6 (Chase the Skies), com arreio e até quatro jogadores; as nuvens passaram a ir até o horizonte. — [changelog oficial](https://feedback.minecraft.net/hc/en-us/articles/37432144057997-Minecraft-Java-Edition-1-21-6-Chase-the-Skies)
- [código] O mundo vai de Y -64 a 319; as nuvens ficam em Y 192,33 (`dimension_type/overworld.json`). A lista de 34 estruturas do jogo não tem nenhuma aérea no Overworld; a única que flutua é a cidade do End. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

**Versões depois da 1.21.11**
- [código] A mais nova é a 26.4.1 (17/12/2026); em 2026 saíram 26.1, 26.2, 26.3 e 26.4. — [manifesto de versões da Mojang](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- [busca] 26.1 refez os filhotes, 26.2 trouxe o Sulfur Cube e as Sulfur Caves. — [Beebom](https://beebom.com/minecraft-26-1-update/amp/), [GuruGamer](https://gurugamer.com/pc-console/minecraft-2026-year-in-review-all-new-blocks-mobs-biomes-and-updates-27731). A 26.4 trouxe cavernas de gelo e zumbi congelado. — [BisectHosting](https://www.bisecthosting.com/blog/minecraft-26-4-update-release-date-patch-notes-winter-game-drop-snapshots-ice-caves-frostbite-zombie)
- [busca] Jogadores dizem que o céu acima de Y 200 é quase vazio, pedem ilhas com saque próprio e se decepcionaram por o happy ghast não ter vindo com nada no céu. — [post 1](https://feedback.minecraft.net/hc/en-us/community/posts/39277267352333/comments/39277271129485), [post 2](https://feedback.minecraft.net/hc/en-us/community/posts/41715072323085--Floating-Islands), [Sportskeeda](https://www.sportskeeda.com/minecraft/there-whole-layer-minecraft-waiting-updated)

### Inferences
- **O maior vazio do mar é por regra, não por falta de espaço.** De Y 31 a 37 nenhum animal pacífico do oceano pode nascer, e abaixo de Y 50 só nautilus e lula brilhante. É a faixa ideal para galetos abissais.
- Naufrágio e ruína já existem, são comuns e não têm dono: são os lugares mais baratos para um galeto guardião.
- O céu está livre: qualquer criatura diurna ou ilha ali não disputa espaço com nada oficial.

### Gaps
- Não achei fonte oficial listando mudanças de mar ou céu nas versões 26.x, e as páginas de fãs se contradizem sobre 26.3 e 26.4. Ausência não confirmada.

## 2. Como funciona o nascimento natural na água e no ar

### Takeaway
O sorteio de altura termina **1 bloco acima do bloco mais alto da coluna**. Em céu aberto, nada nasce pelo sistema normal. Água funciona pelo sistema normal; ar exige gerador próprio, nascer no chão e decolar, ou estrutura.

### Cited Findings
- [código] `NaturalSpawner.getRandomPosWithin` sorteia X e Z no chunk e Y com `Mth.randomBetweenInclusive(minY, getHeight(WORLD_SURFACE, x, z) + 1)`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Depois, `spawnCategoryForPosition` faz 3 séries de tentativas andando até 5 blocos para os lados e **mantém o mesmo Y**. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Distâncias: recusa a menos de 24 blocos do jogador (`576.0` ao quadrado) ou do ponto de renascimento. O chunk precisa ter o centro a menos de 128 blocos na horizontal (`ChunkMap.playerIsCloseEnoughForSpawning`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] `MobCategory` na 1.21.11: — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

| Categoria | Limite | Pacífica | Persistente | Some de vez a |
|---|---|---|---|---|
| MONSTER | 70 | não | não | 128 |
| CREATURE | 10 | sim | sim | 128 |
| AMBIENT | 15 | sim | não | 128 |
| AXOLOTLS | 5 | sim | não | 128 |
| UNDERGROUND_WATER_CREATURE | 5 | sim | não | 128 |
| WATER_CREATURE | 5 | sim | não | 128 |
| WATER_AMBIENT | 20 | sim | não | **64** |

- [código] O limite global é `limite × chunks que geram ÷ 289` (`SpawnState.canSpawnForCategoryGlobal`), e há também um limite por jogador (`LocalMobCapCalculator`). Criaturas persistentes não contam (`createState`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Categorias persistentes (CREATURE) só tentam nascer a cada 400 ticks (`ServerChunkCache.tickChunks`). As outras tentam todo tick. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Na geração do chunk, só CREATURE nasce (`spawnMobsForChunkGeneration`). Peixes e afins nunca vêm "de fábrica". — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] `SpawnPlacementTypes.IN_WATER` exige água na posição e que o bloco de cima não seja sólido. `ON_GROUND` exige chão válido e dois blocos livres. `NO_RESTRICTIONS` aceita tudo. Tipo sem registro cai em `NO_RESTRICTIONS` e sem regra nenhuma. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Armadilha da água:** `Mob.checkSpawnObstruction` recusa quem nasce encostado em líquido. `WaterAnimal` e `AbstractNautilus` sobrescrevem o método para olhar só colisão. Quem estende `PathfinderMob` precisa fazer o mesmo. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Phantom:** `PhantomSpawner.tick` ignora o `NaturalSpawner`. A cada 60–119 s, para cada jogador ao ar livre e acima do nível do mar, com chance ligada às horas sem dormir, escolhe um ponto **20 a 34 blocos acima do jogador** e até 10 para os lados, confere `NaturalSpawner.isValidEmptySpawnBlock` e chama `addFreshEntityWithPassengers`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Existe a interface `net.minecraft.world.level.CustomSpawner`**, com um método: `tick(ServerLevel, boolean spawnEnemies)`. `MinecraftServer.createLevels` monta uma lista **imutável** (`ImmutableList.of`) com 5: phantom, patrulha, gato, cerco à vila e mercador. `ServerLevel.tickCustomSpawners` percorre essa lista. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Estruturas podem ter lista própria de criaturas por `spawn_overrides`, com `bounding_box` `full` ou `piece`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

### Inferences
- **Conta, mar aberto:** com a superfície em Y 62, o sorteio cobre 128 alturas. A faixa dos peixes acerta em torno de 9% das tentativas, a do nautilus 16%, e uma regra de Y 31–49 acertaria 15% onde houver água nessa altura. Galetos de fundo aparecem sem truque.
- **Ilhas flutuantes mudam o sorteio:** o `WORLD_SURFACE` da coluna sobe até o topo da ilha. Criaturas `NO_RESTRICTIONS` passam a poder nascer no ar entre o chão e a ilha, e as `ON_GROUND` em cima dela. Povoar ilha é bem mais simples que povoar céu vazio.
- Como a lista de `CustomSpawner` é imutável, o caminho limpo é implementar a interface e chamá-la pelo tick do Fabric (seção 3), sem mixin.
- Em `ocean`, os pesos de WATER_CREATURE somam 7. Um galeto com peso 3 já seria 30% dos sorteios, mas dividiria um limite de 5 com nautilus, golfinho e lula.

### Gaps
- Nada disto foi testado com o jogo rodando: são leituras de código. A 1.21.11 usa os nomes da Mojang (`SpawnPlacements`, `MobCategory`); tutoriais antigos com nomes Yarn chamam os mesmos de `SpawnRestriction` e `SpawnGroup`.

## 3. O que o Fabric, a navegação e o GeckoLib 5 oferecem

### Takeaway
Para o mar há API pronta. Para o céu, um gerador próprio chamado por `ServerTickEvents.END_WORLD_TICK` resolve. O GeckoLib tem animações de nado e voo prontas, mas `isMoving()` ignora movimento vertical se a entidade não for `FlyingAnimal`.

### Cited Findings
**Fabric (versão usada no projeto, 0.141.6+1.21.11)**
- [código] `BiomeModifications.addSpawn(seletor, categoria, tipo, peso, mín, máx)`; recusa `MISC` e tipo não registrado. Seletores úteis: `BiomeSelectors.tag(...)`, `includeByKey(...)`, `foundInOverworld()`, `spawnsOneOf(...)`. Também há `addFeature`. — [fabric-biome-api-v1 17.1.1, sources](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-biome-api-v1/17.1.1+4fc5413f3e/fabric-biome-api-v1-17.1.1+4fc5413f3e-sources.jar)
- [código] Regra de nascimento: `FabricEntityType.Builder.createMob(fábrica, categoria, mob -> mob.spawnRestriction(tipoDePosição, heightmap, regra).defaultAttributes(...))`. O `FabricEntityTypeBuilder` antigo está obsoleto. — [fabric-object-builder-api-v1 21.1.40, sources](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-object-builder-api-v1/21.1.40+4fc5413f3e/fabric-object-builder-api-v1-21.1.40+4fc5413f3e-sources.jar)
- [código] `ServerTickEvents.END_WORLD_TICK` roda por dimensão e serve para o gerador próprio. — [fabric-lifecycle-events-v1 2.6.15, sources](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-lifecycle-events-v1/2.6.15+4ebb5c083e/fabric-lifecycle-events-v1-2.6.15+4ebb5c083e-sources.jar)
- [página lida no GitHub] A documentação do Fabric cobre primeira entidade e features (feature → posicionamento → modificação de bioma). Não achei nela página de estrutura, dimensão ou nascimento por bioma. — [Fabric Docs, first entity](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/develop/entities/first-entity.md), [Fabric Docs, features](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/develop/data-generation/features.md)

**Lugares por datapack**
- [código] Estrutura jigsaw: `start_height` aceita altura absoluta (as trial chambers usam -40 a -20), `size` até 20 e tamanho horizontal até 128 blocos contando a adaptação de terreno (`JigsawStructure.verifyRange`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] O jogo já traz `noise_settings/floating_islands.json`, com ruído de ilhas flutuantes pronto para uma dimensão. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] A névoa da água é dado de bioma: `minecraft:visual/water_fog_color` e `water_fog_end_distance` (o pântano multiplica por 0,85). Dá para fazer mar escuro sem código. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

**Navegação e movimento**
- [código] `WaterBoundPathNavigation`: só calcula caminho dentro d'água. **Saltar para fora só é liberado se o tipo for `EntityType.DOLPHIN`** (`createPathFinder`); um galeto saltador precisa de subclasse com `new SwimNodeEvaluator(true)`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] `SmoothSwimmingMoveControl(mob, giroX, giroY, velÁgua, velFora, flutua)`: golfinho usa `(85, 10, 0.02, 0.1, true)`, nautilus `(85, 10, 0.011, 0, true)`, os dois com `SmoothSwimmingLookControl(mob, 10)`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Golfinho, nautilus e peixes também sobrescrevem `travelInWater(Vec3, double, boolean, double)` com `moveRelative` + arrasto 0,9. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] `AmphibiousPathNavigation`: anda e nada sem trocar de navegador. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] `FlyingPathNavigation` + `FlyingMoveControl(mob, giro, ficaParadoNoAr)`: papagaio `(10, false)`, abelha e allay `(20, true)`. No ar usa o atributo `FLYING_SPEED`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Ghast, happy ghast adulto e phantom **não passeiam por busca de caminho**: usam `MoveControl` próprio. `Ghast.RandomFloatAroundGoal(mob, distânciaDeBlocos)` sorteia destino a até 16 blocos em cada eixo, com até 64 tentativas; o segundo número limita quanto ele pode se afastar de blocos (0 = livre). `travelFlying` aplica arrasto 0,91. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] O custo da busca de caminho cresce com o alcance: nós visitados = `FOLLOW_RANGE × 16` (`updatePathfinderMaxVisitedNodes`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Cardume: `AbstractSchoolingFish` + `FollowFlockLeaderGoal` já faz grupo com líder. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

**GeckoLib 5**
- [código] `isMoving()` para seres vivos compara `walkAnimation.speed()` com `getMotionAnimThreshold` (0,015). — [GeckoLib 5.4.5, sources](https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/software/bernie/geckolib/geckolib-fabric-1.21.11/5.4.5/geckolib-fabric-1.21.11-5.4.5-sources.jar), [GeckoLib, AnimationTest e GeoRenderer](https://github.com/bernie-g/geckolib/tree/17222bbc65fd4aca264f76a30386de2a9b024711/common/src/main/java/software/bernie/geckolib)
- [código] O jogo só soma o Y nessa velocidade quando a entidade implementa `FlyingAnimal` (`LivingEntity.calculateEntityAnimation(this instanceof FlyingAnimal)`). — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] Prontos em `DefaultAnimations`: `SWIM` (`move.swim`), `FLY` (`move.fly`), `IDLE_FLYING` (`misc.idle.flying`), `DIVE`, `genericSwimIdleController()`, `genericFlyIdleController()` e `genericWalkFlyIdleController(mob)`. — [GeckoLib, DefaultAnimations](https://github.com/bernie-g/geckolib/blob/17222bbc65fd4aca264f76a30386de2a9b024711/common/src/main/java/software/bernie/geckolib/constant/DefaultAnimations.java)
- [código] O estado de desenho traz `VELOCITY` e `ENTITY_PITCH`, úteis para inclinar o corpo ao mergulhar. — [GeckoLib 5.4.5, sources](https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/software/bernie/geckolib/geckolib-fabric-1.21.11/5.4.5/geckolib-fabric-1.21.11-5.4.5-sources.jar)

**O que falta no código atual do mod** (`GaloEntity.java`, `ModEntidades.java`)
- Tudo usa `MobCategory.CREATURE`, navegação de chão padrão, `FloatGoal`, `WaterAvoidingRandomStrollGoal` e só animações `idle` e `walk`. Não há regra de nascimento nem `BiomeModifications`: hoje nenhum galeto nasce sozinho. — leitura local de `/home/user/Galetocraft/galetocraft/src/main/java/br/galetocraft/`
- `GaloEntity` estende `PathfinderMob`, que herda `removeWhenFarAway = true`; `Animal` devolve `false` ([jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)). Ou seja, **um galeto pacífico some como monstro** quando o jogador se afasta.
- Falta respirar na água: `canBreatheUnderwater` lê a tag `minecraft:can_breathe_under_water`; a tag `minecraft:aquatic` faz o Impaling funcionar. São dois JSON. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

### Inferences
- Melhor desenho: três classes-base, em vez de uma com muitos "ifs". `GaloEntity` (chão), `GaloAquatico` (nado, respira, regra de água) e `GaloVoador implements FlyingAnimal` (voo livre no estilo ghast ou voo curto no estilo papagaio).
- Nos aquáticos, usar `getDeltaMovement()` no controlador em vez de `isMoving()`, senão um galeto que só sobe ou desce toca a animação parado.
- Para voo alto em céu aberto, `MoveControl` direto é mais barato que `FlyingPathNavigation`. Esta serve para voo curto perto de blocos.

### Gaps
- Dimensão própria: não verifiquei portal nem viagem entre dimensões na 1.21.11.

## 4. O que os mods elogiados fizeram

### Takeaway
Três padrões se repetem: categoria de criatura própria, para não brigar pelo limite do jogo; criaturas de céu que nascem **no chão** e decolam; e chefes raros postos na geração do mundo. A crítica mais repetida é excesso de criaturas.

### Cited Findings
| Mod | O que faz | Fabric / 1.21.11 |
|---|---|---|
| Hybrid Aquatic | mais próximo do nosso caso: criaturas marinhas em Fabric | código-fonte em 1.21.1 ([Hybrid Aquatic, gradle.properties](https://github.com/hybridlabs/hybrid-aquatic/blob/9eab8e2e23321b5cd15fa92abf0a7ac0acf88df6/gradle.properties)); nenhuma 1.21.11 achada |
| Alex's Mobs | baleia, orca, ave gigante de altitude | código oficial em 1.20, Forge |
| Alex's Caves | bioma abissal com submarino | ports não oficiais Fabric; [um deles](https://modrinth.com/mod/alexs-caves-(unofficial-port)/version/yzfs5wQG) lista o Abyssal Chasm como inacabado [busca] |
| Ice and Fire | serpente marinha, aves em bando | [Community Edition](https://www.curseforge.com/minecraft/mc-mods/iceandfire-ce) em Fabric 1.21.1 [busca] |
| The Aether | dimensão de ilhas | [Fabric 1.21.1](https://modrinth.com/mod/aether/version/1.21.1-1.5.9-fabric?dep=1) [busca]; Aether II tem 1.21.11 só em [NeoForge](https://www.curseforge.com/minecraft/mc-mods/aether-ii/files/7927552) [busca] |
| Upgrade Aquatic | peixes e o Thrasher | [NeoForge 1.21.1](https://modrinth.com/mod/upgrade-aquatic), sem Fabric achado [busca] |
| Aquamirae | labirinto de gelo com chefe | [Fabric 1.20.1](https://www.curseforge.com/minecraft/mc-mods/aquamirae-fabric) [busca] |
| L_Ender's Cataclysm | Leviathan na Sunken City | [Forge 1.20.1](https://modrinth.com/mod/l_enders-cataclysm/version/TasHF6T9); Fabric não confirmado [busca] |
| Deeper and Darker | dimensão sombria | [Fabric 1.21 a 1.21.1](https://modrinth.com/mod/deeperdarker/version/1.3.0-fabric+1.21); 1.21.11 não confirmado [busca] |
| Cobblemon | captura | [1.7](https://wiki.cobblemon.com/index.php?title=1.7.0) trouxe montaria e bandos [busca] |

**Técnicas lidas no código**
- [fonte do mod] **Categoria própria.** Hybrid Aquatic cria 10 (peixe 10, tubarão 4, mamífero 2, minichefe 4…) com mixin no enum `MobCategory` em Fabric. — [Hybrid Aquatic, HASpawnGroup](https://github.com/hybridlabs/hybrid-aquatic/blob/9eab8e2e23321b5cd15fa92abf0a7ac0acf88df6/common/src/main/java/dev/hybridlabs/aquatic/utils/HASpawnGroup.java), [Hybrid Aquatic, SpawnGroupMixin (Fabric)](https://github.com/hybridlabs/hybrid-aquatic/blob/9eab8e2e23321b5cd15fa92abf0a7ac0acf88df6/fabric/src/main/java/dev/hybridlabs/aquatic/mixin/SpawnGroupMixin.java). Alex's Caves cria `deep_sea_creature` com limite 20. — [Alex's Caves, ACEntityRegistry](https://github.com/AlexModGuy/AlexsCaves/blob/4718f4287c65b810aecb211789b45f54d405a94d/src/main/java/com/github/alexmodguy/alexscaves/server/entity/ACEntityRegistry.java). The Aether cria uma só para a baleia do céu, com **limite 1**, e outra para monstros do céu, com 4. — [The Aether, enumextensions.json](https://github.com/The-Aether-Team/The-Aether/blob/e07d30e16fbd0f09cc067b39594035e395dcf996/src/main/resources/META-INF/enumextensions.json)
- [fonte do mod] **Céu: nascer no chão e subir.** A Aerwhale usa `ON_GROUND`, precisa de luz e céu aberto e passa num sorteio de 1 em 40. — [The Aether, Aerwhale](https://github.com/The-Aether-Team/The-Aether/blob/e07d30e16fbd0f09cc067b39594035e395dcf996/src/main/java/com/aetherteam/aether/entity/passive/Aerwhale.java), [The Aether, AetherEntityTypes](https://github.com/The-Aether-Team/The-Aether/blob/e07d30e16fbd0f09cc067b39594035e395dcf996/src/main/java/com/aetherteam/aether/entity/AetherEntityTypes.java). A Sunbird do Alex's Mobs nasce sem restrição de lugar e depois **escolhe destino entre Y 230 e 269**. — [Alex's Mobs, EntitySunbird](https://github.com/AlexModGuy/AlexsMobs/blob/09755dade2cfbdf14839e026d3af446f9d3ff843/src/main/java/com/github/alexthe666/alexsmobs/entity/EntitySunbird.java), [Alex's Mobs, AMEntityRegistry](https://github.com/AlexModGuy/AlexsMobs/blob/09755dade2cfbdf14839e026d3af446f9d3ff843/src/main/java/com/github/alexthe666/alexsmobs/entity/AMEntityRegistry.java)
- [fonte do mod] **Chefe raro na geração.** A serpente do Ice and Fire é uma `Feature` que sorteia 1 em 251 a cada tentativa de geração, longe do ponto inicial, e põe a criatura em água real, a até 29 blocos do fundo. — [Ice and Fire, SpawnSeaSerpent](https://github.com/AlexModGuy/Ice_and_Fire/blob/02b2922003cbce3c67dad55dfea79acf1721e0db/src/main/java/com/github/alexthe666/iceandfire/world/feature/SpawnSeaSerpent.java), [Ice and Fire, IafConfig](https://github.com/AlexModGuy/Ice_and_Fire/blob/02b2922003cbce3c67dad55dfea79acf1721e0db/src/main/java/com/github/alexthe666/iceandfire/IafConfig.java). A ave em bando nasce no mesmo sistema, em grupos de 4 a 7. — [Ice and Fire, SpawnStymphalianBird](https://github.com/AlexModGuy/Ice_and_Fire/blob/02b2922003cbce3c67dad55dfea79acf1721e0db/src/main/java/com/github/alexthe666/iceandfire/world/feature/SpawnStymphalianBird.java)
- [fonte do mod] **Evento.** A baleia encalhada do Alex's Mobs só aparece em tempestade, com gerador próprio e tempo salvo no mundo. — [Alex's Mobs, BeachedCachalotWhaleSpawner](https://github.com/AlexModGuy/AlexsMobs/blob/09755dade2cfbdf14839e026d3af446f9d3ff843/src/main/java/com/github/alexthe666/alexsmobs/world/BeachedCachalotWhaleSpawner.java)
- [fonte do mod] **Profundidade separada.** Hybrid Aquatic tem regras diferentes para raso, normal, noturno e fundo. — [Hybrid Aquatic, SpawnRestrictionRegistry](https://github.com/hybridlabs/hybrid-aquatic/blob/9eab8e2e23321b5cd15fa92abf0a7ac0acf88df6/common/src/main/kotlin/dev/hybridlabs/aquatic/entity/SpawnRestrictionRegistry.kt). E coloca tubarão-branco em naufrágio. — [Hybrid Aquatic, structure_spawn_modifier/shipwreck.json](https://github.com/hybridlabs/hybrid-aquatic/blob/9eab8e2e23321b5cd15fa92abf0a7ac0acf88df6/fabric/src/generated/resources/data/hybrid_aquatic/hybrid_aquatic/structure_spawn_modifier/shipwreck.json)
- [fonte do mod] **Mar escuro como lugar.** O Abyssal Chasm usa água quase preta (`water_fog_color` 3623), som ambiente próprio, fumarolas e ossadas de baleia. — [Alex's Caves, abyssal_chasm.json](https://github.com/AlexModGuy/AlexsCaves/blob/4718f4287c65b810aecb211789b45f54d405a94d/src/main/resources/data/alexscaves/worldgen/biome/abyssal_chasm.json). O submarino tem farol que liga e desliga. — [Alex's Caves, SubmarineEntity](https://github.com/AlexModGuy/AlexsCaves/blob/4718f4287c65b810aecb211789b45f54d405a94d/src/main/java/com/github/alexmodguy/alexscaves/server/entity/item/SubmarineEntity.java)
- [busca] O Hullbreaker ataca submarinos com o farol ligado: ver melhor custa ser visto. — [wiki do Alex's Caves](https://alexscaves.wiki.gg/wiki/Hullbreaker)
- [busca] Cobblemon separa nascimento em chão, submerso e superfície; o tutorial não mostra contexto de ar. — [tutorial oficial](https://wiki.cobblemon.com/index.php/Tutorials/Creating_Custom_Spawns)
- [busca] A Sunken City fecha a luta numa cúpula com blocos que o Leviathan não quebra. — [guia de fãs](https://www.minecraft-guides.com/wiki/cataclysm/sunken-city/leviathan/)

**O que os jogadores dizem**
- [busca] Alex's Mobs: a queixa mais comum é nascer demais e ocupar o limite de criaturas do jogo; há críticas de lag e de "quantidade acima de qualidade", e elogios à variedade que combina com o estilo do jogo. — [MMC Reviews](https://mmcreviews.com/all/mods/alexs-mobs), [ModDex](https://moddex.gg/mod/alexs-mobs)
- [busca] Datapack de ilhas que mudou de ideia: o Revamped Floating Islands removeu vilas e postos no ar. — [Modrinth](https://modrinth.com/mod/revamped-floating-islands/version/F0LEtBcI). O Floating Isles (Fabric, 1.21.11) só gera vila onde a ilha aguenta. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/floating-isles). Lost Sky Islands cobre 1.21.1 a 26.3. — [Modrinth](https://modrinth.com/mod/lost-sky-islands)

### Inferences
- Poucos galetos, cada um com um comportamento marcante, devem agradar mais que muitas espécies parecidas.
- "Farol que atrai o predador" e "baleia encalhada na tempestade" são ideias de comportamento baratas e na linha de tensão de Dark Souls.
- Categoria própria é o melhor seguro contra a queixa número um, mas exige mixin em enum. Começar com as do jogo e pesos baixos, e criar a categoria quando houver várias espécies.

### Gaps
- Não achei avaliação de jogadores sobre Ice and Fire no mar, Cataclysm, Hybrid Aquatic, Aquamirae ou Aether. Unusual Fish não foi pesquisado. As versões marcadas [busca] devem ser reconferidas na aba "Versions" de cada página.

## 5. Limites de desempenho e de jogabilidade

### Takeaway
No céu, o problema é ver a criatura: abaixo de uns 3 blocos de tamanho ela some de vista antes de o jogador chegar. No mar, o problema é enxergar e respirar.

### Cited Findings
- [código] **Sumir:** acima da distância da categoria (128, ou 64 para WATER_AMBIENT) a criatura some na hora; além de 32 blocos, após 600 ticks parada, há 1 chance em 800 por tick (`Mob.checkDespawn`). A distância é em 3D. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Desenhar:** some de vista além de `tamanho médio da caixa × 64 × escala` (`Entity.shouldRenderAtSqrDistance`). O phantom sobrescreve e devolve sempre `true`. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar). A escala é `limite(distância de renderização ÷ 8, 1, 2,5) × opção de distância de entidades` (`LevelRenderer`). — [jar do cliente 1.21.11](https://piston-data.mojang.com/v1/objects/ba2df812c2d12e0219c489c4cd9a5e1f0760f5bd/client.jar)
- [código] **Enviar ao cliente:** só a distância horizontal conta (`ChunkMap.TrackedEntity.updatePlayer`). O padrão do `EntityType.Builder` é 5 chunks (80 blocos); ghast, happy ghast, nautilus e lula brilhante usam 10; peixes, 4. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar). Alex's Mobs usa 12 a 14 para aves. — [Alex's Mobs, AMEntityRegistry](https://github.com/AlexModGuy/AlexsMobs/blob/09755dade2cfbdf14839e026d3af446f9d3ff843/src/main/java/com/github/alexthe666/alexsmobs/entity/AMEntityRegistry.java)
- [código] **Ver debaixo d'água:** a névoa termina em 96 blocos por padrão, multiplicada pela adaptação do olho: começa em 25% (24 blocos), chega a 60% em 5 s e a 100% em 30 s (`WaterFogEnvironment.setupFog`, `LocalPlayer.getWaterVision`). — [jar do cliente 1.21.11](https://piston-data.mojang.com/v1/objects/ba2df812c2d12e0219c489c4cd9a5e1f0760f5bd/client.jar)
- [código] **Fôlego:** 300 ticks (15 s). Minerar submerso rende 20%, e um quinto disso sem pisar no chão. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Luta na água:** a flecha guarda só 60% da velocidade por tick; o tridente, 99%. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)
- [código] **Chegar ao céu:** happy ghast com `FLYING_SPEED` 0,05 e multiplicador 3,9 ao montar. — [jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)

### Inferences
- **Conta:** galeto com 1,2 de tamanho médio some a cerca de 77 blocos (renderização 8) ou 115 (renderização 12). Com 3 blocos: 192 ou mais, já limitado pelo envio de 10 chunks (160).
- Para o céu: sobrescrever `shouldRenderAtSqrDistance`, usar `clientTrackingRange(10)` ou mais e fazer silhueta grande.
- Quem está no chão (Y 64) não mantém viva uma criatura acima de Y 192. Voo visível do chão deve ficar entre Y 90 e 170; o resto deve ser ligado a ilhas.
- **Conta:** o happy ghast voa a cerca de 3,6 blocos/s. Ele serve para passear e subir, não para perseguir um galeto rápido. Combate aéreo deve vir até o jogador ou acontecer numa plataforma.
- Predador de fundo deve avisar por som e brilho: com 24 blocos de visão no mergulho, ataque silencioso parece injusto. O material que brilha, já suportado pelo mod, ajuda muito no escuro.
- Chefe de mar precisa dar ar na arena (bolhas, bolsão ou item) ou deixar lutar do barco e do nautilus.

### Gaps
- Não medi desempenho. O custo real de muitos modelos GeckoLib na água ou no céu precisa de teste no jogo.

## 6. Caminho recomendado e ordem de implementação

### Takeaway
Começar pelo mar, que funciona com as peças prontas do jogo e do Fabric. Fazer o céu depois, primeiro com aves que decolam do chão, depois com gerador próprio e ilhas. Dimensão nova fica por último.

### Cited Findings
- A ordem se apoia nos achados acima: água cabe em `IN_WATER` + `BiomeModifications.addSpawn` ([jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar), [fabric-biome-api-v1 17.1.1, sources](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-biome-api-v1/17.1.1+4fc5413f3e/fabric-biome-api-v1-17.1.1+4fc5413f3e-sources.jar)), e o ar livre não é alcançado pelo `NaturalSpawner` ([jar do servidor 1.21.11](https://piston-data.mojang.com/v1/objects/64bb6d763bed0a9f1d632ec347938594144943ed/server.jar)).

### Inferences
| Ordem | Passo | Dificuldade | Por quê |
|---|---|---|---|
| 1 | Base de nascimento: `spawnRestriction`, `BiomeModifications`, decidir `removeWhenFarAway` | fácil | sem isto nenhum galeto aparece sozinho |
| 2 | `GaloAquatico`: nado do nautilus, `checkSpawnObstruction`, tags, animação `swim` | médio | classe-base de todos os galetos do mar |
| 3 | Primeiro galeto de superfície e um de fundo (Y 31–49), com brilho | fácil, depois do 2 | ocupa a faixa que o jogo deixa vazia |
| 4 | Cardume de galetos pequenos (WATER_AMBIENT) | médio | dá sensação de mar vivo com pouca arte |
| 5 | Guardião de naufrágio ou ruína | médio | usa lugares que já existem e não têm dono |
| 6 | `GaloVoador` que nasce no pico e decola, `FlyingAnimal`, animações `fly` e planar | médio | primeiro céu vivo, sem gerador especial |
| 7 | Gerador aéreo próprio (`CustomSpawner` pelo `END_WORLD_TICK`): bandos e um gigante raro | médio | único jeito de encher céu aberto |
| 8 | Ilhas e ninhos no céu do Overworld (feature ou jigsaw, Y 150–200) | médio a difícil | dá destino para o happy ghast |
| 9 | Montaria de mar ou de céu | difícil | controle, câmera e equilíbrio com nautilus e happy ghast |
| 10 | Bioma ou estrutura abissal com chefe | difícil | arena, ar, partes de corpo e IA |
| 11 | Dimensão de céu própria | difícil | muito conteúdo; as ilhas do passo 8 entregam boa parte |

- Categoria própria de criatura (mixin no enum) entra quando houver umas 4 ou 5 espécies de mar: médio.
- Regras de ouro: peso baixo, uma ideia forte por criatura, arquivo de configuração para frequência e nada de destruir construção do jogador.
- **Ilhas no Overworld antes de dimensão:** aparecem no caminho de todo jogador e usam happy ghast e elytra que já existem. A dimensão só compensa quando houver bastante galeto de céu.

### Gaps
- Dificuldades são julgamento meu a partir do código lido, sem protótipo.
