# Cocórion V5 · Galetário #005

Opus, use esta pasta para revisar **O Espadachim dos Vendavais**. Rafael aprovou o Cocórak V5. O Cocórion aguarda avaliação individual. Mantenha a revisão isolada até a aprovação visual.

![Galetário 005 · Cocórion em repouso, corte em X e três vistas](Cocorion_V5_Vistas.png)

## Arquivos para revisão

- Abra o [modelo do Blockbench](Cocorion_V5.bbmodel) para editar. A textura de 128 × 128 com 39 cores está incorporada. São 47 cuboides, 32 planos de duas faces e 25 ossos. Um dos planos contém o rastro temporário do golpe.
- Veja as sete animações no [GLB](Cocorion_V5.glb) com um visualizador compatível ou no Blender. No Minecraft, a máscara de brilho usa só os reflexos verdes das íris.
- Compare [os detalhes](Cocorion_V5_Detalhes.png) com a ficha da cauda esmeralda curta. Confira o V vermelho, as cicatrizes finas, os olhos verdes sobre faces inclinadas e a crista que se curva para trás. Preserve a altura das pernas, os três dedos com unhas em blocos por mão e as duas penas-lâmina por pulso. As pontas recortadas da crista, as lâminas, a faixa e a cauda usam planos que afinam quando vistos de quina.

## Teste rápido no mod

No perfil de teste de Minecraft Java 1.21.11 com Galetocraft, Fabric e GeckoLib 5.4.5, coloque [o pacote de recursos](Galetocraft_Cocorion_V5_1.21.11.zip) em `resourcepacks`. Ative-o acima dos demais. Em mundo criativo com comandos, use `/summon galetocraft:cocorion ~ ~ ~3`. A entidade precisa estar registrada no mod. Desative o pacote para recuperar o visual anterior.

## Integração na cópia de trabalho

O [manifesto](manifesto.json) lista os quatro arquivos, seus destinos e as durações dos movimentos. A revisão de referência é `07c865844a2f8e364feb3389315bf5387e7b1d2e`. Nela o cliente usa `32f / 66.5f`. Os JSON de jogo já incorporam a conversão de 63,5 para 66,5 unidades nas dimensões, nos pivôs e nas translações. A altura prevista na pose neutra é de 2 blocos. Ao reexportar do editor, reaplique o fator de 66,5 / 63,5 apenas uma vez.

Na raiz de uma cópia de trabalho limpa, com esta pasta presente, valide o patch. Aplique-o se a conferência passar. Em caso de divergência, confira os quatro destinos no manifesto antes de fazer a atualização manual. Desative o pacote de recursos ao testar os arquivos do mod.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/integrar.patch
git apply --index modelos/galetario_v5/005_cocorion/integrar.patch
git diff --cached --stat
```

O controlador de referência já inclui `cocorion` em `ESPECIES_COM_CORRIDA` e `ESPECIES_COM_ATAQUE`. O patch altera somente os recursos do #005. Confira a postura no repouso, na caminhada e na guarda da Rinha. Na corrida, os braços se estendem para trás. No ataque, as lâminas cruzam em X a 0,55 s. Na investida, o corte ocorre a 1 s e o deslocamento no mundo fica a cargo do mod. Teste também a reação ao dano.

## Galeria

No Linux ou macOS, a partir da raiz do repositório, execute

```sh
cd galetocraft
GALETO_GALERIA=cocorion sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

No Prompt de Comando do Windows, use

```bat
cd galetocraft
set "GALETO_GALERIA=cocorion"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

As imagens e o vídeo são renderizações externas do modelo. A revisão local incluiu a hierarquia, as UVs, os tempos de animação, a importação do GLB no Blender, os arquivos ZIP e a aplicação e reversão do patch em uma cópia isolada. A abertura no Blockbench e o teste no cliente do Minecraft continuam pendentes. O ambiente de geração ficou sem acesso ao servidor de distribuição do Gradle.
