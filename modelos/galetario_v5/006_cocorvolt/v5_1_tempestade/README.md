# Galetário 006 · Cocórvolt V5.1 · O Senhor da Tempestade

Opus, esta é a revisão individual do Cocórvolt, ainda em avaliação visual. Rafael aprovou o [Cocórion V5.2](../../005_cocorion/v5_2_cubos/) como referência de estilo para o rosto cúbico e a pintura em pixel art. Os arquivos desta pasta alteram apenas o #006.

![Cocórvolt em repouso, na Rinha e em três vistas](Cocorvolt_V5_1_Vistas.png)

## O que mudou em relação à V5

Abra a [comparação na mesma escala](Cocorvolt_V5_1_Comparacao.png). A aba ficou mais larga e a copa afunila em sete degraus, com os raios pintados na faixa. Os talismãs foram recuados para liberar o perfil. A pintura azul dos olhos acompanha a quina da cabeça. O bico desce na ponta e as duas barbelas se abrem para os lados.

A gola deixa a borda dourada da túnica à vista. As penas de cobertura são mais claras que as penas longas. Uma pluma central acompanha os dois leques da cauda. O ataque abre as asas em alturas diferentes e liga as pontas por um arco elétrico. A variação no total de peças foi de 61 para 62.

## Modelo e pintura

- [Projeto do Blockbench](Cocorvolt_V5_1.bbmodel) com [textura de 128 × 128](cocorvolt.png) incorporada e seis animações.
- [Modelo animado em GLB](Cocorvolt_V5_1.glb) para revisão. A [máscara de brilho](cocorvolt_glowmask.png) é um recurso separado para o renderizador do mod.
- A cabeça mede 10 × 10 × 10. Os olhos atravessam as quinas na textura e a mandíbula abre durante a descarga. Os dois talismãs têm pivôs próprios.
- O modelo usa 41 volumes e 21 planos, incluindo quatro para o golpe elétrico. Conserve os ossos com sufixo `_brilho`, as UVs por face e a transparência das penas.
- A altura em repouso é de aproximadamente 52 unidades, ou 2,6 blocos com a escala atual do cliente. A geometria já usa essa escala de trabalho. O raio se estende acima do chapéu durante o ataque.

![Chapéu, olhos, medalhão, cauda e descarga elétrica](Cocorvolt_V5_1_Detalhes.png)

## Teste rápido com pacote de recursos

Use um perfil de Minecraft Java 1.21.11 com Fabric, GeckoLib 5.4.5 e Galetocraft instalado. Coloque [Galetocraft_Cocorvolt_V5_1_MC1.21.11.zip](Galetocraft_Cocorvolt_V5_1_MC1.21.11.zip) em `resourcepacks`. Ative o pacote acima de outros que alterem o Cocórvolt. Em um mundo de teste com comandos, invoque a entidade com `/summon galetocraft:cocorvolt ~ ~ ~3`.

Confira a silhueta de perfil, a separação entre a cauda e a aba do chapéu, o piscar, a oscilação dos talismãs, a faixa solta e o brilho sob pouca luz. Verifique a Rinha com um alvo próximo.

| Clipe | Duração | O que observar |
| --- | --- | --- |
| `idle` | 4 s | Respiração, piscar e talismãs |
| `walk` | 1 s | Alternância das patas e balanço das asas |
| `briga` | 2 s | Base mais aberta e guarda assimétrica |
| `dor` | 1,25 s | Recuo e retorno à guarda |
| `ataque` | 1,25 s | Arco de asa a asa e descarga por volta de 0,55 s |
| `ataque_investida` | 1,70 s | Avanço seguido da descarga por volta de 1,00 s |

## Integração no código-fonte

O [patch](integrar.patch) foi produzido para a base `07c865844a2f8e364feb3389315bf5387e7b1d2e`. Em uma cópia limpa, desative os pacotes que sobrescrevem o Cocórvolt. Na raiz do repositório, execute

```sh
git apply --check --index modelos/galetario_v5/006_cocorvolt/v5_1_tempestade/integrar.patch && git apply --index modelos/galetario_v5/006_cocorvolt/v5_1_tempestade/integrar.patch
git diff --cached --stat
```

Confira os quatro destinos no [manifesto](manifesto.json). Se a base tiver mudado, compare as versões antes de integrar. O controlador existente já chama os seis clipes. A revisão não modifica código Java, atributos ou habilidades.

Para testar a galeria em Linux ou macOS, use

```sh
cd galetocraft
GALETO_GALERIA=cocorvolt sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

No Prompt de Comando do Windows, use

```bat
cd galetocraft
set "GALETO_GALERIA=cocorvolt"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

A conferência local cobriu as UVs, a hierarquia, as animações, a importação do GLB no Blender, os ZIPs e a aplicação e reversão do patch. As prévias foram renderizadas fora do jogo. A abertura no Blockbench e o teste no Minecraft seguem pendentes. O ambiente não conseguiu baixar a distribuição do Gradle.
