# Cocórrego Maré · Galetário #002

**Opus, integre esta versão em um ramo de teste e confira a aparência dentro do Minecraft.** O visual foi aprovado na prévia 3D. Preserve a crista, o rosto, o desenho do quimono, as penas das asas, a corda e as proporções. A versão v25 permanece em `modelos/cocorrego/oficial/`.

![Cocórrego Maré em diferentes ângulos](Cocorrego_Vistas.png)

## O que abrir

| Arquivo | Finalidade |
| --- | --- |
| [Cocorrego_Mare.bbmodel](Cocorrego_Mare.bbmodel) | Projeto editável do Blockbench com textura e quatro animações incorporadas |
| [Cocorrego_Mare.glb](Cocorrego_Mare.glb) | Inspeção 3D da silhueta e dos movimentos |
| [saida](saida/) | Geometria e animações GeckoLib, textura de 256 × 256 e máscara sem emissão |
| [integrar.patch](integrar.patch) | Quatro recursos do mod, ajuste da margem de renderização e teste no cliente |
| [manifesto.json](manifesto.json) | Caminhos de destino, arquivos modificados e hashes SHA-256 |

O modelo usa 22 ossos, 100 volumes e 20 planos. Os quatro movimentos são repouso (`idle`, 4 s), caminhada (`walk`, 1 s), postura de Rinha (`briga`, 2 s) e reação a dano (`dor`, 0,5 s).

## Integração

A base de preparação é [07c8658](https://github.com/gbriel-trab/Galetocraft/commit/07c865844a2f8e364feb3389315bf5387e7b1d2e) do ramo `claude/ecstatic-hypatia-2gscnk`. Use a versão de desenvolvimento que contém o mod em `galetocraft/`. Confirme que a pasta desta entrega está disponível e que a árvore de trabalho está limpa. Na raiz do repositório, crie um ramo de teste e confira a compatibilidade.

```sh
git switch -c teste/cocorrego-mare
git apply --check --index modelos/cocorrego/mare/integrar.patch
```

Se a conferência passar, aplique o patch uma vez. Os dois arquivos JSON e os dois PNG já estão no patch.

```sh
git apply --index modelos/cocorrego/mare/integrar.patch
git diff --cached --stat
```

Se houver conflito, compare a revisão atual com o manifesto antes de adaptar os trechos em Java. Preserve as alterações mais recentes da equipe. As mudanças de renderização valem somente para o Cocórrego. Mantenha a escala `44/64`, a colisão, os atributos e as regras de Rinha. Os arquivos em `saida/` são os usados no teste. Reexportar pelo Blockbench pode alterar os hashes.

## Teste no cliente

Use o JDK 25 do ambiente de desenvolvimento do projeto, com alvo Java 21, Fabric e GeckoLib 5.4.5 para Minecraft Java 1.21.11. Desative outros pacotes que substituam o Cocórrego. Em um terminal novo, execute uma das opções.

**Windows · Prompt de Comando**

```bat
cd galetocraft
set "GALETO_MARE=1"
gradlew.bat --no-daemon --no-configuration-cache assemble runClientGameTest
```

**Linux ou macOS**

```sh
cd galetocraft
GALETO_MARE=1 sh gradlew --no-daemon --no-configuration-cache assemble runClientGameTest
```

O teste compara os quatro arquivos carregados com os hashes de Maré, posiciona três exemplares e pede capturas de dia, à noite e em Rinha. Confira as imagens novas dessa execução. Para observar o movimento livre, use `runClient` em um mundo de teste com comandos habilitados e invoque `/summon galetocraft:cocorrego ~ ~ ~3`.

- Confira a silhueta de frente, perfil e costas com a prancha acima. A iluminação muda entre a prévia e o jogo.
- Observe o apoio dos pés e as transições de caminhada, repouso, Rinha e dano.
- Passe a crista e as pontas das asas pela borda da câmera. Verifique se o modelo desaparece antes de sair da tela.
- Registre a revisão testada, o resultado da compilação, as três capturas e qualquer divergência visual. Aguarde a avaliação do Rafael antes de substituir a versão oficial.

A preparação incluiu conferência dos arquivos, aplicação e reversão na base indicada e análise da sintaxe Java. A compilação e a avaliação dentro do Minecraft estão pendentes.

Para desfazer apenas o patch, antes de outras edições ou de um commit, volte à raiz e confira `git apply --reverse --check --index modelos/cocorrego/mare/integrar.patch`. Se passar, execute `git apply --reverse --index modelos/cocorrego/mare/integrar.patch`.
