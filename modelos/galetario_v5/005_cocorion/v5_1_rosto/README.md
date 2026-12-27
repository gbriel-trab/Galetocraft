# Cocórion V5.1 · Revisão do rosto

Opus, use esta pasta para avaliar a revisão do #005. A primeira linha da imagem mostra a V5. A segunda mostra a V5.1 nas mesmas condições. A decisão visual de Rafael sobre esta revisão ainda está pendente.

![Comparação de frente, em três quartos e de perfil](Cocorion_V5_1_Rosto.png)

O contorno dos olhos se afina perto da raiz do bico. A íris verde e a parte branca permanecem visíveis em três quartos. O bico ficou mais curto e inclinado. A crista recua sobre a testa e deixa os cantos dos olhos livres. Confira as cicatrizes no lado direito do personagem, o piscar em repouso e a abertura do bico durante o corte em X.

A geometria, os pivôs e a pintura do corpo, incluindo as garras, as lâminas, a cauda e a faixa, permanecem iguais aos da V5. As sete animações também foram preservadas. São 46 volumes, 32 planos e 25 ossos. A altura visível na pose neutra continua em 63,5 unidades no editor e cerca de 2 blocos no cliente da revisão de referência.

![Vista geral e pose de ataque](Cocorion_V5_1_Vistas.png)

## Arquivos

- [Editar no Blockbench](Cocorion_V5_1.bbmodel) com a [textura de 128 × 128](cocorion.png) incorporada.
- [Inspecionar o GLB](Cocorion_V5_1.glb) para ver o modelo e as animações. A máscara de brilho das íris acompanha os arquivos do jogo.
- [Pacote de recursos para Minecraft Java 1.21.11](Galetocraft_Cocorion_V5.1_MC1.21.11.zip). No perfil de teste com Fabric, GeckoLib 5.4.5 e Galetocraft instalado, desative o pacote da V5, coloque o ZIP em `resourcepacks` e ative a V5.1. Em mundo criativo com comandos, use `/summon galetocraft:cocorion ~ ~ ~3`.
- [Manifesto de arquivos e destinos](manifesto.json). A geometria e as translações nos JSON de jogo já incorporam o fator 66,5 / 63,5. Ao reexportar o projeto do editor, aplique essa conversão uma só vez.

## Teste no código-fonte

Desative os pacotes de recursos do Cocórion para ver as alterações do mod. Escolha apenas um dos dois patches na raiz de uma cópia limpa do repositório. Se a verificação falhar, confira o conteúdo de cada destino antes de prosseguir.

**Se o mod já recebeu os recursos da V5**, aplique a atualização de três arquivos. Ela mantém o JSON de animações intacto.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/v5_1_rosto/atualizar_v5.patch && git apply --index modelos/galetario_v5/005_cocorion/v5_1_rosto/atualizar_v5.patch
```

**Se o mod ainda estiver na base de referência** `07c865844a2f8e364feb3389315bf5387e7b1d2e`, use o patch completo de quatro arquivos.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/v5_1_rosto/integrar.patch && git apply --index modelos/galetario_v5/005_cocorion/v5_1_rosto/integrar.patch
```

Confira `git diff --cached --stat`. A mudança deve se limitar ao Cocórion. O controlador de referência já ativa a corrida e o ataque dessa espécie.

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

As imagens e o vídeo são renderizações externas do modelo. A revisão local incluiu a hierarquia, as UVs, os tempos de animação, a importação do GLB no Blender, os arquivos ZIP e a aplicação e reversão dos dois patches em cópias isoladas. A abertura no Blockbench e o teste no cliente do Minecraft continuam pendentes. O ambiente de geração ficou sem acesso ao servidor de distribuição do Gradle.
