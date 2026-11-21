# Scripts de medição do estudo

Os scripts esperam uma pasta de trabalho `<P>`, com os assets do Cobblemon extraídos das 3 árvores do repositório
público https://gitlab.com/cable-mc/cobblemon:

| pasta | o que vai nela | caminho no repositório |
|---|---|---|
| `<P>/repo/M` | modelos | `common/src/main/resources/assets/cobblemon/bedrock/pokemon/models` |
| `<P>/repo/P` | posers | `common/src/main/resources/assets/cobblemon/bedrock/pokemon/posers` |
| `<P>/repo/A` | animações | `common/src/main/resources/assets/cobblemon/bedrock/pokemon/animations` |
| `<P>/repo/R` | resolvedores | `common/src/main/resources/assets/cobblemon/bedrock/pokemon/resolvers` |
| `<P>/tex/T` | texturas | `common/src/main/resources/assets/cobblemon/textures/pokemon` |
| `<P>/sp/S` | dados de espécie | `common/src/main/resources/data/cobblemon/species` |

Cada árvore baixa em `.tar.gz` pela API do GitLab:

`https://gitlab.com/api/v4/projects/cable-mc%2Fcobblemon/repository/archive.tar.gz?sha=main&path=<caminho>`

Os scripts:

- `python -I medir_geral.py <P>`: estatística global (cubos, planos, rotações, inflate, texturas, nomes de ossos).
  Grava `<P>/stats.json`.
- `python -I medir_aves.py <P>`: tabela de aves e criaturas de fogo (tamanho, cubos, baseScale, altura no jogo).
  Usa o `stats.json` do script anterior.

Os renders do estudo foram feitos com `ferramentas/render_geo.py`, na pose do 1º quadro do `ground_idle`.

Os assets do Cobblemon têm licença Creative Commons não comercial e **não** são versionados aqui.

## Estudo 2 (21/11/2026): pintura, ossos, animação e 2D → 3D

Pasta de trabalho `<P>` com `M/models`, `A/animations` e `T/` (mesmas árvores acima, extraídas com
`--strip-components=9`). Os resultados ficam em `../dados_estudo2/`.

- `python -I medir_pintura.py <P>`: luz por face (UV de caixa ou por face), degradê vertical, contorno, rampas de
  cor (passo de luz, giro de matiz), cores e grão nas faces grandes, recorte dos planos. Grava `<P>/pintura.json`.
  Também roda nos nossos modelos: monte `<P>/M/models/<id>/<id>.geo.json` e `<P>/T/<id>/<id>.png`.
- `python -I medir_ossos_anim.py <P> [mínimo]`: esqueleto (pivôs, hierarquia, cadeias) e animação (duração,
  período, amplitude, atraso de fase nas cadeias). Aceita nomes em português (`idle`/`walk`, `corpo`, `cabeca`...).
  Use `mínimo` = 1 para um modelo só. Leva ~8 min nos 1.010 arquivos. Grava `<P>/ossos_anim.json`.
- `python -I medir_2d_3d.py <P> <arte> <ferramentas> <saída>`: paleta da arte 2D oficial × textura, caixas de
  cabeça e tronco, planos por categoria, e pranchas arte | 3/4 | lado. A arte vem de
  `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/<nº>.png`.
