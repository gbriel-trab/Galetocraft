# Cocórak V5 · Galetário #004

Opus, use esta revisão individual de **O Colosso das Dunas** para o teste visual do Cocórak. A Esporocó V5 foi aprovada visualmente pelo Rafael após a publicação da pasta #003. O Pirococó V4 e a Esporocó V5 são as referências de acabamento. A aprovação do Cocórak continua pendente.

![Cocórak em repouso, em Rinha e nas vistas de frente, de perfil e de costas](Cocorak_V5_Vistas.png)

## Modelo

O [projeto do Blockbench](Cocorak_V5.bbmodel) tem textura incorporada, 26 ossos, 43 volumes e 27 planos, incluindo os três planos de areia. O [GLB](Cocorak_V5.glb) permite revisar os sete movimentos em um visualizador compatível com glTF. A pintura usa 39 cores visíveis em 128 × 128 pixels. O brilho dos olhos depende da máscara separada e do renderizador do mod.

Compare [as vistas de detalhe](Cocorak_V5_Detalhes.png) com a ficha 2D de crista vermelha e espirais violetas. As sobrancelhas e as garras dos pés têm volume. A cauda se articula na raiz, no leque e no topo. Alguns recortes de plumagem ficam finos quando vistos de quina. A onda de areia é um efeito visual.

Na pose neutra, a altura visível chega a 56,15 unidades. A largura frontal entre as extremidades das asas é 44 unidades e a cabeça sem crista mede 10,24 de largura. Mantenha o peito erguido e a posição dos olhos. A postura baixa acompanha a batida da investida.

## Teste visual

No perfil de teste do Galetocraft para Minecraft Java 1.21.11 com Fabric e GeckoLib 5.4.5, coloque [o pacote de recursos](Galetocraft_Cocorak_V5_1.21.11.zip) em `resourcepacks`. Ative o pacote acima dos demais e invoque `/summon galetocraft:cocorak ~ ~ ~3` em mundo criativo com comandos. Desative-o para voltar aos recursos anteriores. O mod deve ter a entidade registrada.

## Teste no código-fonte

O [manifesto](manifesto.json) lista os quatro destinos da espécie. Na revisão de referência `07c865844a2f8e364feb3389315bf5387e7b1d2e`, o renderizador usa 56 / 64. Os JSON de jogo já incorporam o fator de 64 / 56,154 na geometria e nas translações. A altura prevista é de 3,5 blocos. Confira a escala do cliente se a equipe tiver alterado o renderizador.

Use uma cópia de trabalho limpa com esta pasta presente. Desative o pacote de recursos antes de testar os arquivos do mod. A partir da raiz do repositório, confira o patch dos recursos e aplique-o se a conferência passar.

```sh
git apply --check --index modelos/galetario_v5/004_cocorak/integrar.patch
git apply --index modelos/galetario_v5/004_cocorak/integrar.patch
git diff --cached --stat
```

Na base de referência o controlador chama `idle`, `walk`, `briga` e `dor`. O ajuste opcional acrescenta `cocorak` às listas `ESPECIES_COM_CORRIDA` e `ESPECIES_COM_ATAQUE` de `GaloEntity.java` para liberar `corrida`, `ataque` e `ataque_investida`.

```sh
git apply --check --index modelos/galetario_v5/004_cocorak/ativar_movimentos.patch
git apply --index modelos/galetario_v5/004_cocorak/ativar_movimentos.patch
git diff --cached --stat
```

Se o Java já incluir as alterações do Pirococó ou da Esporocó, a conferência do patch opcional pode falhar. Nesse caso, preserve todos os registros anteriores e acrescente somente a entrada ausente de `cocorak` a cada lista. Se houver conflito no patch de recursos, compare os arquivos com os destinos no manifesto antes de atualizar a cópia de teste.

## Galeria

Com as dependências do projeto disponíveis, use o comando do cliente de teste para a espécie. No Linux ou macOS, a partir da raiz do repositório, execute

```sh
cd galetocraft
GALETO_GALERIA=cocorak sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

No Prompt de Comando do Windows, use

```bat
cd galetocraft
set "GALETO_GALERIA=cocorak"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

Confira a altura ao lado do jogador, a silhueta de perfil, as garras no chão, as faixas da cauda, o brilho dos olhos e o tempo da onda de areia. As prévias foram renderizadas fora do jogo. A validação local cobriu estrutura, textura, coordenadas UV, animações, importação GLB no Blender e aplicação e reversão dos dois patches. A compilação, a abertura no Blockbench e o teste no Minecraft continuam pendentes. Mostre as capturas ao Rafael para aprovação visual antes de integrar.
