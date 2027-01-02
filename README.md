# Galetocraft

> **Aqui a Rinha é fantasia.** Os galetos lutam por turnos porque gostam. Na luta, ninguém sangra, ninguém morre e não há aposta. Quem perde vê estrelas, levanta e sacode as penas. Rinha de verdade é crueldade, e somos contra.
>
> Uma palavra do jogo pode confundir: **Sangue**, aqui, é o que o galeto traz de família (seis números de 1 a 40, como o talento de cada um). Não tem nada a ver com machucado.

> **In this mod, the Rinha is pure fantasy.** Galetos battle in turns because they enjoy it. Nobody bleeds, nobody dies, and there is no betting. The loser sees stars, gets back up and shakes its feathers. Real cockfighting is cruelty, and we stand against it.
>
> One word may be misleading: a galeto's **Bloodline** is what it inherits from its family (six numbers from 1 to 40, like talents). It has nothing to do with injuries.

Projeto Galetocraft: código, modelos, ferramentas e acervo documental.

Todos os direitos reservados. O que pode e o que não pode está em [`galetocraft/LICENSE`](galetocraft/LICENSE).

## Dados e documentos

O acervo documental de 17/11/2026 está na seção [Releases](https://github.com/gbriel-trab/Galetocraft/releases/tag/acervo-documental-2026-11-17), com 1.636 arquivos identificados do projeto, inventário e somas SHA-256. Os pacotes são arquivos ZIP independentes: extraia todos na mesma pasta para reconstruir a organização original. Os arquivos relacionados que estavam fora da pasta Galetocraft são preservados na raiz da extração.

- **Galetocraft_00_Base_Vigente.zip**: banco vigente, manual, atualizador, verificação e índices.
- **Galetocraft_NN_Acervo.zip**: demais documentos, artes, scripts, propostas, estudos e históricos.
- **INVENTARIO_GALETOCRAFT.json**: caminho, tamanho, SHA-256 e pacote de cada arquivo.
- **SHA256SUMS.txt**: verificação dos pacotes ZIP.
- **DADOS_VIGENTES_CONSULTA.json**: exportação legível da camada atual; arquivo derivado, não uma base concorrente.

## Fonte de verdade

A única base documental vigente é `Galetocraft/Base_Atual/Galetocraft.sqlite`. Consulte `current_*` e `v_current_*`; a tabela `species` é legada. Betas, ramos R, propostas e ensaios são evidências históricas, mesmo quando o nome original contém 'oficial'. Em conflitos, prevalecem a camada vigente e as decisões posteriores comprovadas.

O banco exportado passou em `PRAGMA integrity_check` e contém 23 espécies, 690 vínculos de golpes e 21 artes (o Wukocó, #024, ainda não está nele). SHA-256: `9dd2253deabb2732cb8815a6cb7a50944bca29a57cb0bf421cf1d48e89e5aa3c`.

## Implementação e atualização

No mod (`galetocraft`) estão as **44 espécies adultas**: as 24 da coleção oficial, do Pirococó (#001) ao Wukocó (#024), as sete de 27/12 (Garnaparte, Karakanto, Alvorante, Esporacus e Kintsugema, #025 a #029, e os iniciais de Gelo e de Escuridão, Cisnevão e Corvéu, #030 e #031) o Alectarion (#032), de 28/12, o Vésperon (#041), de 30/12, e as dez de 01/01/2027 (Tartugalo, Polvocó, Baiacó, Martélion, Morsgard, Medusíria, Abissolume, Glacibala, Orcarrasco e Nidhárok, #042 a #051), as três últimas com a ficha ainda provisória, e o **Abissário** (#052), de 02/01/2027, também com ficha provisória. O Pirococó usa o modelo V10 e o Vésperon o V5. Estão também as **primeiras formas** dos oito iniciais, de 28/12: Cinerim, Marulino, Oleana, Dunico, Ventisco, Trovim, Cisneve e Corvino (#033 a #040), ainda com ficha provisória. É com uma delas que se começa o jogo, e desde a 0.13.0 elas evoluem no nível 20 (desde a 0.21.0, na hora que a pessoa escolher). Estes são os números de criação, os mesmos das pastas; o lugar de cada um no Galetário é outro e está na tabela do [LEIAME](galetocraft/LEIAME.md#os-dois-números-de-cada-galeto). Todas usam os modelos de [`modelos/aprovados`](modelos/aprovados/README.md). Os arquivos aprovados entram no jogo sem nenhuma mudança:

- `python ferramentas/integrar_aprovados.py` copia modelo, textura e brilho dos aprovados. Com `--conferir`, só compara o mod com a coleção.
- As animações do jogo são feitas por `ferramentas/animacao/mestre/gerar_galetos.py` (todas em cerca de um minuto; um galeto só, em segundos) e vistas em `ferramentas/estudio/`. O porquê de cada escolha está em [estudos/animacao_voxel/ESTUDO.md](estudos/animacao_voxel/ESTUDO.md).
- `python ferramentas/completar_dados.py` completa a ficha, os golpes, os habitats e o aprendizado das espécies #019 a #024, que o banco ainda não traz por inteiro. Rode depois dos três exportadores (`exportar_dados_jogo.py`, `exportar_aprendizado.py` e `exportar_suportes.py`). Depois dele, rode `revisao_combate.py`, `textos_dados.py` e `idiomas.py`: sem o primeiro, os golpes voltam aos números antigos; sem os outros dois, os cartões ficam com o texto antigo.

[`JOGABILIDADE.md`](JOGABILIDADE.md) conta as regras do jogo, onde mora cada ideia aprovada e o que ainda é provisório; [`COMBATE.md`](COMBATE.md) explica a Rinha e lista os golpes; [`estudos/feedback_jogadores/ESTUDO.md`](estudos/feedback_jogadores/ESTUDO.md) guarda as ideias tiradas de comentários de jogadores e a resposta do dono a cada uma; [`estudos/ideias_dezembro/ESTUDO.md`](estudos/ideias_dezembro/ESTUDO.md) guarda as vinte ideias de chefes, missões, eventos e exploração e a resposta do dono a cada uma; `docs/animacao` tem os estudos de animação e o contrato de rig dos modelos 3D. As pastas `modelos`, `ferramentas` e `benchmark` foram preservadas. A publicação documental não comprova que todas as regras do banco já estejam implementadas no Minecraft.

O acervo em Releases é uma fotografia dos arquivos identificados e acessíveis em 17/11/2026; o mod e os documentos deste repositório continuam mudando depois disso. Não configura sincronização automática. Não inclui conversas não exportadas nem anexos cuja relação com o projeto não pôde ser identificada. Para atualizar dados, siga `LEIA_ME_Base_Unica.md`, preserve a identidade da base e registre fonte, revisão e validações.

