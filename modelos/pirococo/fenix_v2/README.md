# Pirococó V2 · Galetário #001

**O galo-fênix • Fogo**  
Opus, esta é a versão de 34 peças com prioridade para a pintura. Teste a V2 em uma cópia limpa e mantenha a v120 e a V1 disponíveis para comparação. O alvo é o Galetocraft para Fabric com GeckoLib.

![Modelo do Pirococó em repouso, no ataque e em três vistas](Pirococo_V2_Vistas.png)

## O que conferir

- Abra [Pirococo_V2.bbmodel](Pirococo_V2.bbmodel) no Blockbench para editar o personagem. A textura está incorporada. O [Pirococo_V2.glb](Pirococo_V2.glb) permite inspecionar as seis animações com um visualizador glTF.
- Confira a viseira em V, a crista rubra, as duas garras de cada asa e a camada dourada revelada pelo leque esquerdo.
- O arquivo de edição abre com as duas asas estendidas. Selecione `animation.pirococo.idle` para recolhê-las. Os mesmos três planos de penas por asa formam a capa e o leque. Os pés e o elmo foram pintados diretamente sobre os volumes.
- Cada uma das três caudas tem um pivô próprio e três gotas pintadas na mesma peça. De perfil, um plano visto de quina pode ficar muito fino. Confira a leitura da cauda e das garras com a câmera em movimento.
- São 14 volumes, 20 planos incluindo duas chamas, 30 ossos e uma textura de 128 × 128 com 32 cores visíveis. A máscara acende apenas as partes claras das gotas e o fogo. Os efeitos de luta são visuais.

![Estudo da pintura e comparação com a primeira versão](Pirococo_V2_Pintura.png)

### Grade e escala

No Blockbench, os tamanhos são inteiros e cada unidade de uma face corresponde a um pixel na pose de edição. A altura nominal é 48 unidades. Para o renderizador existente, os dois JSON desta pasta já contêm o ajuste uniforme de 63,9 ÷ 48. A escala do Java continua em 32 ÷ 63,9 e o galo mede cerca de dois blocos. As pequenas variações de altura vêm do movimento. A colisão permaneceu igual.

Ao reexportar do Blockbench, multiplique as origens, os pivôs, os tamanhos e os canais de posição por 1,33125 uma única vez. Mantenha os mapas UV, as rotações, os canais de escala e a resolução do PNG. Se o renderizador já tiver mudado, confirme sua escala antes de usar os JSON. A geometria de edição em 48 unidades também está no projeto do Blockbench.

### Animações

| Movimento | Duração | Uso |
| --- | --- | --- |
| `idle` | 4 s | Respiração, olhar, piscada e oscilação das caudas |
| `walk` | 1 s | Marcha, apoio alternado e balanço das asas |
| `briga` | 2 s | Postura de Rinha com a asa esquerda aberta |
| `dor` | 1,25 s | Recuo, piscada e retorno à guarda |
| `ataque` | 1,25 s | Fogo na asa com golpe em 0,55 s |
| `ataque_investida` | 1,7 s | Preparação em movimento e golpe em 1 s |

## Como integrar na cópia de teste

A pasta fica na branch `entrega/pirococo-fenix`. Os patches se aplicam aos arquivos de origem do mod, sem o patch visual da V1 instalado. Caso a V1 já tenha sido integrada em outro ramo, compare os quatro recursos e use uma área de teste separada. A base de preparação é [07c8658](https://github.com/gbriel-trab/Galetocraft/commit/07c865844a2f8e364feb3389315bf5387e7b1d2e) de `gbriel-trab/Galetocraft`. Use o ramo de entrega ou uma cópia de desenvolvimento com esta pasta, na raiz do repositório. Confira se a árvore está limpa. Crie uma branch de teste.

```sh
git switch -c teste/pirococo-v2
git apply --check --index modelos/pirococo/fenix_v2/integrar.patch
```

Se a conferência passar, execute o comando a seguir. Ele substitui só a geometria, as animações, a textura e a máscara de brilho nos caminhos que o mod já lê.

```sh
git apply --index modelos/pirococo/fenix_v2/integrar.patch
```

### Ativação opcional dos dois ataques

O controle de animações na revisão de origem só libera golpes próprios para as espécies da lista `ESPECIES_COM_ATAQUE` em `GaloEntity.java`. Se o registro já existir, pule esta etapa. O patch separado acrescenta `pirococo` a essa lista. Confirme que o arquivo de animações novo já está instalado e que esta espécie ainda precisa do registro.

```sh
git apply --check --index modelos/pirococo/fenix_v2/ativar_ataques.patch
git apply --index modelos/pirococo/fenix_v2/ativar_ataques.patch
git diff --cached --stat
```

Se alguma conferência falhar, preserve o trabalho mais recente da equipe e compare a revisão atual com [manifesto.json](manifesto.json). A chama é visual. Os patches mantêm os valores de combate, a colisão e o renderizador do projeto.

## Conferência no cliente

Minecraft Java 1.21.11, Fabric Loader 0.20.1 e GeckoLib 5.4.5. Use o JDK 25 do projeto com alvo Java 21. Desative pacotes de recursos que sobrescrevam o Pirococó.

No Prompt de Comando do Windows, abra um terminal novo na raiz e rode os comandos abaixo.

```bat
cd galetocraft
set "GALETO_GALERIA=pirococo"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

Em Linux ou macOS, use um terminal novo na raiz.

```sh
cd galetocraft
GALETO_GALERIA=pirococo sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

A galeria deve gerar capturas de dia e de noite. Com os ataques habilitados, verifique a série `galeria_pirococo_ataque_*`. Para testar o deslocamento, use `runClient` e invoque `/summon galetocraft:pirococo ~ ~ ~3` em um mundo criativo com comandos. Confira também a entrada em Rinha, a investida e a reação a dano. Observe especialmente as pontas das asas, a distância entre as caudas e o chão e a visibilidade noturna.

Registre a revisão testada e envie ao Rafael as capturas com os resultados antes de promover a versão. A geometria exportada, os mapas UV, a textura incorporada e os movimentos foram verificados fora do jogo. A compilação, a abertura no Blockbench e a aparência no Minecraft ainda precisam de confirmação.
