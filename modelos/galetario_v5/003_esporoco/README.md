# Esporocó V5 · Galetário #003

Opus, esta é a revisão individual da guardiã das plantas tóxicas. Use esta versão para avaliar a Esporocó no lugar do exemplar do lote V4. O Pirococó V4 continua sendo a referência de estilo. Mantenha os demais Cocorídeos como estão. A aprovação visual do Rafael está pendente.

![Esporocó em proteção, ataque e três vistas](Esporoco_V5_Vistas.png)

## Modelo

- Edite [Esporoco_V5.bbmodel](Esporoco_V5.bbmodel) no Blockbench. Ele incorpora a textura e contém 31 ossos, 35 volumes e 35 planos. A textura de 128 × 128 usa 45 cores visíveis. A máscara de brilho fica separada.
- Inspecione [Esporoco_V5.glb](Esporoco_V5.glb) com um visualizador que permita escolher os oito clipes. O GLB usa unidades métricas, filtro de vizinho mais próximo e transparência por recorte. O efeito de brilho usa o renderizador do mod.
- Compare a crina, a franja, as duas faces da asa e a flor com [os detalhes](Esporoco_V5_Detalhes.png). De frente em repouso, a largura da cabeça sem crina é 9 de 52,58 unidades de altura visível. O bico fica a aproximadamente 64% da altura. Preserve a postura alta. A crina e as pontas das asas usam planos texturizados que ficam finos quando vistos de quina.
- A asa esquerda revela o leque claro com dois olhos em Rinha. A flor com três estames acompanha o cipó pelo arco. Os esporos rosados são apenas um efeito visual.

## Como testar no mod

Use Minecraft Java 1.21.11 com Galetocraft, Fabric e GeckoLib 5.4.5. Para comparar o visual, coloque [Galetocraft_Esporoco_V5_1.21.11.zip](Galetocraft_Esporoco_V5_1.21.11.zip) na pasta `resourcepacks` do perfil de teste e ative-o acima de outros pacotes de criaturas. Em um mundo criativo com comandos, use `/summon galetocraft:esporoco ~ ~ ~3`. Desative o pacote para voltar ao modelo instalado. Ele requer a entidade já registrada no mod.

O arquivo [manifesto.json](manifesto.json) relaciona os quatro recursos aos destinos no mod. A revisão de referência é `07c865844a2f8e364feb3389315bf5387e7b1d2e`. Os JSON de jogo já usam escala uniforme de 46 / 52,58 na geometria e nos deslocamentos. Com a escala de 28 / 46 do renderizador de referência, a altura prevista é 1,75 bloco. Se o cliente mudou, confira a escala antes de editar a geometria.

Para testar no código-fonte, use uma cópia de trabalho limpa na raiz do repositório. Desative o pacote de recursos durante este teste. Com a pasta desta entrega presente, aplique os quatro recursos com

```sh
git apply --check --index modelos/galetario_v5/003_esporoco/integrar.patch
git apply --index modelos/galetario_v5/003_esporoco/integrar.patch
git diff --cached --stat
```

A base chama `idle`, `walk`, `briga` e `dor`. O patch opcional abaixo adiciona somente `esporoco` aos conjuntos `ESPECIES_COM_CORRIDA` e `ESPECIES_COM_ATAQUE` de `GaloEntity.java`. Isso permite ao controlador chamar `corrida`, `ataque` e `ataque_investida` com os recursos V5 instalados. O oitavo clipe, `protecao`, é uma pose em laço disponível para prévia e não tem gatilho automático.

```sh
git apply --check --index modelos/galetario_v5/003_esporoco/ativar_movimentos.patch
git apply --index modelos/galetario_v5/003_esporoco/ativar_movimentos.patch
git diff --cached --stat
```

Se uma conferência falhar, pare a aplicação daquele patch e compare a base atual com os destinos do manifesto. Preserve os registros de outras espécies, inclusive os do Pirococó. Se o projeto tiver avançado, acrescente apenas os registros ausentes e substitua somente os quatro recursos da Esporocó em uma cópia de teste.

## Conferência

Use a galeria do mod para limitar a inspeção à Esporocó. No terminal, a partir da raiz do repositório, execute em Linux ou macOS

```sh
cd galetocraft
GALETO_GALERIA=esporoco sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

No Prompt de Comando do Windows, use

```bat
cd galetocraft
set "GALETO_GALERIA=esporoco"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

Verifique a íris de perfil, a abertura da asa, a flor durante o disparo, o brilho à noite e os pés na caminhada. As prévias foram renderizadas fora do jogo. Foram conferidos os UVs, a textura, os ossos, os clipes, a importação GLB no Blender e a aplicação e reversão dos patches em uma cópia temporária. Faltam o teste no Blockbench, a compilação do mod e a conferência dentro do Minecraft. Envie as capturas ao Rafael para avaliação antes de integrar.
