# Pirococó · Galetário #001

**O galo-fênix • Fogo**  
Opus, esta é a proposta para teste baseada na ficha do Rafael. Preserve a v120 enquanto ele avalia a nova versão no Minecraft.

![Modelo do Pirococó em repouso, no ataque e em três vistas](Pirococo_Vistas.png)

## O que conferir

- Abra [Pirococo_Fenix.bbmodel](Pirococo_Fenix.bbmodel) no Blockbench para editar o personagem. A textura está incorporada. O [Pirococo_Fenix.glb](Pirococo_Fenix.glb) permite inspecionar as seis animações com um visualizador glTF.
- Confira a viseira em V, a crista rubra, as duas garras de cada asa e a camada dourada revelada pelo leque esquerdo.
- As três caudas têm três elos articulados cada. As nove gotas contêm partes emissivas. A máscara do GeckoLib dá brilho também às chamas do ataque.
- A base usa 223 volumes e 32 planos em 61 ossos, com textura de 256 × 256. Em repouso a crista chega a 63,9 unidades, com a escala original de dois blocos. A colisão continua com 0,85 × 2 blocos.

| Movimento | Duração | Uso |
| --- | --- | --- |
| `idle` | 4 s | Respiração, olhar, piscada e oscilação das caudas |
| `walk` | 1 s | Marcha, apoio alternado e balanço das asas |
| `briga` | 2 s | Postura de Rinha com a asa esquerda aberta |
| `dor` | 1,25 s | Recuo, piscada e retorno à guarda |
| `ataque` | 1,25 s | Fogo na asa com golpe em 0,55 s |
| `ataque_investida` | 1,7 s | Preparação em movimento e golpe em 1 s |

## Como integrar na cópia de teste

A base de preparação é [07c8658](https://github.com/gbriel-trab/Galetocraft/commit/07c865844a2f8e364feb3389315bf5387e7b1d2e) de `gbriel-trab/Galetocraft`. Use o ramo de entrega ou uma cópia de desenvolvimento com esta pasta, na raiz do repositório. Confira se a árvore está limpa. Crie uma branch de teste.

```sh
git switch -c teste/pirococo-fenix
git apply --check --index modelos/pirococo/fenix/integrar.patch
```

Se a conferência passar, execute o comando a seguir. Ele substitui só a geometria, as animações, a textura e a máscara de brilho nos caminhos que o mod já lê.

```sh
git apply --index modelos/pirococo/fenix/integrar.patch
```

### Ativação opcional dos dois ataques

O controle de animações na revisão de origem só libera golpes próprios para as espécies da lista `ESPECIES_COM_ATAQUE` em `GaloEntity.java`. O patch separado acrescenta `pirococo` a essa lista. Confirme que o arquivo de animações novo já está instalado e que esta espécie ainda precisa do registro.

```sh
git apply --check --index modelos/pirococo/fenix/ativar_ataques.patch
git apply --index modelos/pirococo/fenix/ativar_ataques.patch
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
