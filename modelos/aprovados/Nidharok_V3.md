# Nidhárok · O Devorador do Abismo

**V3 histórica · Lendário · Escuridão e Fogo**

Para integração, use a [V5 aprovada](Nidharok_V5.md). Esta ficha documenta a versão anterior.

[Blockbench](Nidharok_V3.bbmodel) · [GLB](Nidharok_V3.glb) · [Pacote para o Claude](Galetocraft_Nidharok_V3_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Nidharok_V3_MC1.21.11.zip)

![Nidhárok V3 em três quartos](Nidharok_V3.png)

## Escala e movimento

A altura visual é de **6 blocos** na pose de referência, do chão à ponta da asa erguida. A V3 usa 96 unidades no editor, com 16 unidades por bloco. A caixa de colisão é independente dessa medida.

[Quatro vistas](Nidharok_V3_Vistas.png) · [Régua com Renacocó V7.1](Nidharok_V3_Renacoco.png) · [Prévia em cenário fora do jogo](Nidharok_V3_Cenario.png)

![V2 e V3 do Nidhárok ao lado do Renacocó V7.1, na mesma escala](Nidharok_V3_Comparacao.png)

A V3 traz pescoço mais longo e articulado, cabeça menor e nova pintura para a crina, as membranas das asas, a fenda de fogo e a cauda de cristal. [Compare os perfis na mesma escala](Nidharok_V3_Perfil.png).

O modelo tem 49 ossos, 175 elementos da criatura e 38 dos efeitos. Esta versão usava a geometria, as animações e as texturas da V3 em conjunto. Preserve a articulação `arco_cervical` entre `pescoco` e `cabeca`. A [V2](Nidharok_V2.md) fica disponível para comparação.

[Visualizador 3D](Galetario_Nidharok_V3.html) · [Giro de 360°](Nidharok_V3_360.mp4) · [14 animações](Nidharok_V3_Animacoes.mp4) · [Impacto da Ruína Abissal](Nidharok_V3_Ruina.png)

Baixe o HTML e abra em um navegador com WebGL. No vídeo de animações, Devorador de Trevas começa aos 28,1 s e Ruína Abissal aos 31,5 s.

## Integração

Extraia o pacote para o Claude em uma pasta própria. Execute `python3 validar.py` e consulte `manifesto.json` e `Prompt_Opus.txt`. A pasta `recursos/assets/galetocraft` contém geometria, animações, textura de 512 × 512 pixels e máscara de brilho. Use `geometry.nidharok` e preserve os canais de escala dos efeitos e do piscar.

Os 14 clipes foram conferidos no Blender. A aprovação é visual. A abertura nativa no Blockbench e o teste no cliente Minecraft seguem pendentes. O Nidhárok ainda não recebeu número no Galetário.

## Integridade dos arquivos

| Arquivo | SHA-256 |
|---|---|
| [Galetario_Nidharok_V3.html](Galetario_Nidharok_V3.html) | `74cb506bf72370217cbf917d8f2334e0b874329300181fd4c48fedbd6a19237d` |
| [Galetocraft_Nidharok_V3_MC1.21.11.zip](Galetocraft_Nidharok_V3_MC1.21.11.zip) | `e0a9c956153ad84d5fcafb263349a3cf27b6dbb2af74af94b3f85a2f34c3385b` |
| [Galetocraft_Nidharok_V3_Opus.zip](Galetocraft_Nidharok_V3_Opus.zip) | `18116e98d3533547215db3d1a3ab9e5775746b45ff332bdaf2a5e0497dba04fc` |
| [Nidharok_V3.bbmodel](Nidharok_V3.bbmodel) | `dbbdac919f258b94373c815094240f175719dd7b5bf42235206ab7bee5b796bc` |
| [Nidharok_V3.glb](Nidharok_V3.glb) | `5739dffac4e2378a1dedb2f362d4801a7b5770d4ef53ad3983d236fcb8c0d9fe` |
| [Nidharok_V3.png](Nidharok_V3.png) | `6f933b3c40801d4e6004a6fb75a52e8df3566a0507de52f8991be75da2158541` |
| [Nidharok_V3_360.mp4](Nidharok_V3_360.mp4) | `a6a6ab634749d4f14e88e676c81978ff3ed9ff8f53963b12eb741d32caf9e003` |
| [Nidharok_V3_Animacoes.mp4](Nidharok_V3_Animacoes.mp4) | `22b03a9d135ddb92b9c2459ddb18454df3a1b07fc0d6ac7cdc430727f64b2124` |
| [Nidharok_V3_Cenario.png](Nidharok_V3_Cenario.png) | `baebe36a7baa278b416b85a6e6fd6e6dacdbee58ea0c3b4d46e8a066500693d4` |
| [Nidharok_V3_Comparacao.png](Nidharok_V3_Comparacao.png) | `cf409c3b61650043ea1e8fe07c8e09093b44fc97ce3b8d0a0729e944449ae225` |
| [Nidharok_V3_Perfil.png](Nidharok_V3_Perfil.png) | `e79322a4804e34da5f8ada1fdaeea2ec601ef06ee69e279914a01e9759bab5a6` |
| [Nidharok_V3_Renacoco.png](Nidharok_V3_Renacoco.png) | `478b6e0512fe383d433744666b7beeef5933cde161cf03b11dfd3d096151c094` |
| [Nidharok_V3_Ruina.png](Nidharok_V3_Ruina.png) | `615e809d96742da57201ae4dfa593c5d3775e40e3287bce5f9087355840fd0ef` |
| [Nidharok_V3_Vistas.png](Nidharok_V3_Vistas.png) | `f6bbed6dfb9bee4052bd896b1afdcac6971c50486053a2885d9a21e6da85f461` |
