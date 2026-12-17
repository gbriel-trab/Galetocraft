# Cocórion V5.2 · Cabeça cúbica

Opus, esta é a revisão individual do #005. Compare a V5.1 na primeira linha com a V5.2 na segunda. As duas usam a mesma pose, câmera e escala. A V5.2 aguarda a avaliação visual do Rafael.

![Comparação de frente, em três quartos e de perfil](Cocorion_V5_2_Rosto.png)

A cabeça é um cubo de 9 × 9 × 9 no Blockbench. A textura em pixel art desenha o olhar verde ao redor das quinas, o V vermelho e as cicatrizes do lado direito. O bico tem dois blocos, com a mandíbula animada. A crista se projeta para trás em degraus. As 16 peças da cabeça, incluindo a pálpebra interna, têm volume e estão alinhadas aos eixos na pose neutra.

Confira o piscar em repouso, o perfil dos olhos e a abertura do bico no corte em X. O corpo preserva a geometria, os pivôs e a pintura das 61 peças da V5 e da V5.1, incluindo as lâminas, as garras, a faixa, a cauda e os efeitos. As sete animações também foram preservadas.

O modelo soma 55 volumes e 22 planos, distribuídos em 25 ossos. A altura visível na pose neutra continua em 63,5 unidades no editor e cerca de 2 blocos no cliente de referência.

![Vista geral e pose de ataque](Cocorion_V5_2_Vistas.png)

## Arquivos

- [Editar no Blockbench](Cocorion_V5_2.bbmodel) com a [textura de 128 × 128](cocorion.png) incorporada.
- [Inspecionar o GLB](Cocorion_V5_2.glb) para ver o modelo e as animações. A máscara de brilho das íris acompanha os arquivos do jogo.
- [Pacote de recursos para Minecraft Java 1.21.11](Galetocraft_Cocorion_V5.2_MC1.21.11.zip). No perfil de teste com Fabric, GeckoLib 5.4.5 e Galetocraft instalado, desative os pacotes anteriores do Cocórion, coloque o ZIP em `resourcepacks` e ative a V5.2. Em mundo criativo com comandos, use `/summon galetocraft:cocorion ~ ~ ~3`.
- [Manifesto de arquivos e destinos](manifesto.json). A geometria e as translações nos JSON de jogo já incorporam o fator 66,5 / 63,5. Ao reexportar o projeto do editor, aplique essa conversão uma só vez.

## Teste no código-fonte

Desative os pacotes de recursos do Cocórion para ver as alterações do mod. Escolha apenas um dos três patches na raiz de uma cópia limpa do repositório. Se a verificação falhar, confira o conteúdo de cada destino antes de prosseguir.

**Se o mod usa a V5.1**, aplique a atualização abaixo. Ela preserva o JSON de animações.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/v5_2_cubos/atualizar_v5_1.patch && git apply --index modelos/galetario_v5/005_cocorion/v5_2_cubos/atualizar_v5_1.patch
```

**Se o mod usa a V5**, aplique a atualização correspondente àquela versão.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/v5_2_cubos/atualizar_v5.patch && git apply --index modelos/galetario_v5/005_cocorion/v5_2_cubos/atualizar_v5.patch
```

**Se o mod ainda estiver na base de referência** `07c865844a2f8e364feb3389315bf5387e7b1d2e`, use o patch completo de quatro arquivos.

```sh
git apply --check --index modelos/galetario_v5/005_cocorion/v5_2_cubos/integrar.patch && git apply --index modelos/galetario_v5/005_cocorion/v5_2_cubos/integrar.patch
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

As imagens e o vídeo são renderizações externas do modelo. A revisão local incluiu a hierarquia, as UVs, os tempos de animação, a importação do GLB no Blender, os arquivos ZIP e a aplicação e reversão dos três patches em cópias isoladas. A abertura no Blockbench e o teste no cliente do Minecraft continuam pendentes.
