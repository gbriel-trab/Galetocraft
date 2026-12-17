# Pirococó V4 · Galetário #001

**O galo-fênix • Fogo**  
Opus, esta é a revisão de 62 peças com as proporções da ficha 2D e as quatro garras das asas em blocos. Teste a V4 em uma cópia limpa e preserve as versões anteriores para comparação. O alvo é o Galetocraft para Fabric com GeckoLib.

![Modelo do Pirococó em repouso, no ataque e em três vistas](Pirococo_V4_Vistas.png)

## O que conferir

- Abra [Pirococo_V4.bbmodel](Pirococo_V4.bbmodel) no Blockbench para editar o personagem. A textura está incorporada. O [Pirococo_V4.glb](Pirococo_V4.glb) permite inspecionar as seis animações com um visualizador glTF.
- O GLB começa com as asas recolhidas. O projeto de edição no Blockbench começa de asas abertas. Selecione `animation.pirococo.idle` para ver a capa fechada e `animation.pirococo.briga` para abrir o leque da asa esquerda. Os mesmos três planos de penas formam as duas poses de cada asa.
- A V4 tem 39 volumes e 23 planos, incluindo dois para o efeito de fogo. São 33 ossos e uma textura de 128 × 128 com 32 cores visíveis. A máscara de brilho destaca partes das gotas e a chama. O efeito do ataque é visual.
- Observe a cauda de costas e em movimento. Cada cordão tem uma articulação e três gotas desenhadas. Os planos ficam finos quando vistos de quina. As garras são sólidas e permanecem visíveis de perfil.

## Padrão visual definido pelo Rafael

Para os próximos Cocorídeos, preserve o estilo da V3 do Pirococó. Dê prioridade à pintura em pixel art e use poucas peças. A ficha 2D aprovada de cada espécie determina a anatomia. Preserve o tamanho relativo da cabeça, a altura do pescoço, as larguras dos ombros e da cintura, o comprimento das pernas e a posição dos membros. Evite aumentar a cabeça, encurtar o tronco ou rebaixar a postura ao adaptar o desenho.

Antes da entrega, alinhe os pés e o ponto mais alto da silhueta numa comparação em vista frontal ortográfica. Confira a profundidade e a postura de perfil. Em repouso e com as asas abertas, verifique as formas que precisam aparecer em vários ângulos. A proporção de 25% abaixo pertence ao Pirococó. Cada nova espécie pede uma medição da própria ficha.

### O que mudou na V4

![Comparação frontal da ficha, da V3 e da V4 e aproximações das garras](Pirococo_V4_Proporcoes.png)

- A comparação usa os modelos no instante 2,02 s de `idle`, com os pés na mesma linha e altura aparente igual. A largura entre os extremos dourados do elmo, dividida pela altura dos pés à crista, mede aproximadamente 25% na ficha (68 ÷ 270), 45% na V3 (21,35 ÷ 47,85) e 25% na V4 (13,05 ÷ 52,45). São medidas de projeção, arredondadas. A oscilação altera ligeiramente esses valores.
- A cabeça foi remodelada, o pescoço ficou mais exposto e os ombros, os pés e o comprimento das penas foram ajustados. A largura dos ombros na pose neutra corresponde a cerca de 43% da altura. O peito em V, a pintura e as três caudas preservam a identidade da V3.
- Cada asa tem uma palma dourada, uma garra maior e uma menor. Cada garra tem uma base e uma ponta em cubos sólidos. Os cinco blocos acompanham o pulso `mao_d` ou `mao_e`. Os dois planos de garras da V3 deram lugar a dez blocos. O total passou de 54 para 62 peças.
- A geometria e o mapa UV da V4 formam um conjunto. Instale também as animações e as duas texturas correspondentes. Evite misturar recursos entre as revisões.

### Grade e escala

No Blockbench, os tamanhos são inteiros e cada unidade de uma face corresponde a um pixel na pose de edição. A altura nominal é 52 unidades. Para o renderizador existente, os dois JSON desta pasta já contêm o ajuste uniforme de 63,9 ÷ 52. A escala do Java continua em 32 ÷ 63,9 e o galo mede cerca de dois blocos. As pequenas variações de altura vêm do movimento. A colisão permaneceu igual.

Ao reexportar do Blockbench, multiplique as origens, os pivôs, os tamanhos e os canais de posição por 63,9 ÷ 52 uma única vez. Mantenha os mapas UV, as rotações, os canais de escala e a resolução do PNG. Se o renderizador já tiver mudado, confirme sua escala antes de usar os JSON. A geometria de edição em 52 unidades também está no projeto do Blockbench.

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

A pasta fica na branch `entrega/pirococo-fenix`. Os patches se aplicam aos arquivos de origem do mod, antes da integração dos patches visuais. Caso uma revisão anterior já esteja integrada em outro ramo, compare os quatro recursos e use uma área de teste separada. A base de preparação é [07c8658](https://github.com/gbriel-trab/Galetocraft/commit/07c865844a2f8e364feb3389315bf5387e7b1d2e) de `gbriel-trab/Galetocraft`. Use o ramo de entrega ou uma cópia de desenvolvimento com esta pasta, na raiz do repositório. Confira se a árvore está limpa. Crie uma branch de teste.

```sh
git switch -c teste/pirococo-v4
git apply --check --index modelos/pirococo/fenix_v4/integrar.patch
```

Se a conferência passar, execute o comando a seguir. Ele substitui só a geometria, as animações, a textura e a máscara de brilho nos caminhos que o mod já lê.

```sh
git apply --index modelos/pirococo/fenix_v4/integrar.patch
```

### Ativação opcional dos dois ataques

O controle de animações na revisão de origem só libera golpes próprios para as espécies da lista `ESPECIES_COM_ATAQUE` em `GaloEntity.java`. Se o registro já existir, pule esta etapa. O patch separado acrescenta `pirococo` a essa lista. Confirme que o arquivo de animações novo já está instalado e que esta espécie ainda precisa do registro.

```sh
git apply --check --index modelos/pirococo/fenix_v4/ativar_ataques.patch
git apply --index modelos/pirococo/fenix_v4/ativar_ataques.patch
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

A galeria deve gerar capturas de dia e de noite. Com os ataques habilitados, verifique a série `galeria_pirococo_ataque_*`. Para testar o deslocamento, use `runClient` e invoque `/summon galetocraft:pirococo ~ ~ ~3` em um mundo criativo com comandos. Confira também a entrada em Rinha, a investida e a reação a dano. Observe especialmente o apoio das duas garras em cada asa, as pontas das penas, a distância entre as caudas e o chão e a visibilidade noturna.

Registre a revisão testada e envie ao Rafael as capturas com os resultados antes de promover a versão. A geometria exportada, os mapas UV e a textura incorporada foram verificados fora do jogo. O GLB foi importado no Blender com os seis movimentos. As prévias são renderizações externas e a iluminação do jogo pode mudar as cores percebidas. A compilação, a abertura no Blockbench e a aparência no Minecraft ainda precisam de confirmação.
