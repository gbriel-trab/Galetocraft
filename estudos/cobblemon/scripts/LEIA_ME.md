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

## Estudo 3 (21/11/2026): animação de combate

Na pasta de trabalho `<P>`, além de `A/` e `P/`, a pasta `AE/action_effects` (copiada de
`common/src/main/resources/data/cobblemon/action_effects`; o caminho longo do arquivo baixado passa do limite do
Windows, por isso fica num caminho curto).

- `python -I medir_combate.py <P>`: linhas do tempo dos golpes (tempos de impacto e da barra de vida, cadeias de
  reserva, partículas), fases das animações de batalha (pico, preparação, volta, avanço) e posers (curvas, poses de
  batalha, quirks). Grava `<P>/combate.json`.
- `molang_amostra.py`: funções compartilhadas (categoria do osso pelo nome e amostragem de canais com Molang ou
  quadros-chave), as mesmas do `medir_ossos_anim.py`.

## Estudo 7 (22/11/2026): penas

Pasta de trabalho `<P>` com `M/<id>/`, `T/<id>/` e `A/<id>/` (um modelo por pasta; ex.: `M/0018_pidgeot/pidgeot.geo.json`).
Os assets saíram do jar do Cobblemon 1.6.1 instalado no computador (`.minecraft/versions/.../mods/Cobblemon-fabric-*.jar`),
26 aves; a arte 2D oficial (PokeAPI) fica em `<arte>/<nº>.png`. Resultados em `../dados_estudo7/`.

- `python -I medir_penas.py <P> <saida.json>`: cada peça (plano / fino / volume) por região do corpo, leques (planos
  irmãos girados), correntes (planos em ossos encadeados) e a pintura de cada plano (cobertura, pontas, contorno,
  degradê, cores). Lê nomes de osso em inglês e em português (roda nos nossos modelos também).
- `python -I medir_penas_extra.py <P> <penas.json> <ferramentas/> <saida.json>`: parte da silhueta que vem dos planos
  (render com e sem planos) e amplitude das penas no `ground_idle`.
- `python -I prancha_penas.py <P> <penas.json> <ferramentas/> <saida/> <arte/>`: pranchas por espécie (texturas dos
  planos ampliadas; arte | 3/4 | lado | 3/4 sem planos). As que têm arte oficial NÃO vão para o repositório.

## Estudo 8 (22/11/2026): pintura pixel a pixel

Mesma pasta de trabalho dos estudos anteriores (`M/models`, `T`) e a arte oficial de 18 espécies. Resultados em
`../dados_estudo8/`. `prancha_pintura_util.py` guarda as funções comuns (UV em caixa, materiais e tons).

- `python -I medir_pintura_fina.py <M> <T> <saida.json> <n_sorteados> [ids fixos]`: por face sólida ≥ 6×6 — cores,
  tons por material, saltos entre vizinhos, manchas (tamanho e direção), xadrez, posição do tom claro/escuro,
  serrilhado da fronteira, brilho pontual. Roda nos nossos também (pasta `M/<id>`, `T/<id>`).
- `python -I medir_posicao_tom.py <M> <T> <n_sorteados> [ids fixos]`: tom médio por faixa de altura e do meio para a
  beira, quina × beira × miolo e o degradê frente → trás das faces de lado.
- `python -I medir_2d_3d_cor.py <M> <T> <arte/> <saida.json> <paletas.png>`: materiais da arte × rampa da textura
  (tons, faixa de luz, giro de matiz, saturação, base). A prancha de paletas NÃO vai para o repositório.
- `python -I prancha_pintura.py <M> <T> <saida/> <ids> [M_nossos T_nossos ids_nossos]`: faces ampliadas (pixels |
  mapa de tons | pixels isolados) e olhos.
- `python -I prancha_receita_pintura.py <M_cob> <T_cob> <M_nossos> <T_nossos> <saida.png>`: demonstração da receita
  nas faces do peito do Cocórion.

## Estudo 9 (23/11/2026): cabeças, olhos e bicos

Mesma pasta de trabalho (`M/models`, `T`, `A/animations`) e arte oficial. Resultados em `../dados_estudo9/`.

- `python -I medir_cabecas.py <M> <T> <saida.json>`: por modelo com osso `head` (ou `cabeca`): caixa da massa da
  cabeça, nº de cubos, peças por categoria (olho, pálpebra, boca, bico, orelha, topo), olho (tamanho, direção,
  posição, separação, pintura) e bico (peças, comprimento, largura, gancho, mandíbula, luz por face, linha da boca).
- `python -I resumo_cabecas.py <cabecas.json>`: as medianas (todos e só aves).
- `python -I prancha_cabecas.py <M> <T> <A> <ferramentas/> <cabecas.json> <saida/> <arte/> <rascunho/> [ids_nossos]`:
  só o osso da cabeça (sem os cubos dos ossos acima dela), frente | 3/4 | lado; olhos; bicos; arte × cabeça (a prancha
  com arte oficial vai para o rascunho). Com `ids_nossos`, só a prancha das nossas cabeças.

## Estudo 10 (23/11/2026): anatomia parte por parte

Assets tirados do jar instalado (`Cobblemon-fabric-1.6.1+1.21.1.jar`): `M` (modelos), `T` (texturas), `A` (animações) e
`S` (`data/cobblemon/species`, para separar adulto × filhote). Uma pasta por espécie (`M/0257_blaziken/...`).
Resultados em `../dados_estudo10/`.

- `python -I medir_anatomia.py <M> <T> <A> <saida.json> [--nossos]`: por modelo, cada parte do corpo — cabeça
  (encaixe), pescoço, tronco (caixas, perfil, fundo, inclinação), barriga pintada (mancha clara na frente), ombro,
  braço/antebraço/mão/dedos, asa fechada, coxa, canela, pé e dedos, cauda — e as formas de cada parte (sólidos,
  planos, girados, inflate). Repouso = geometria; jogo = 1º quadro do idle. `--nossos` lê os nomes em português e o
  `.idle` dos galetos.
- `python -I resumo_anatomia.py <anatomia.json> <anatomia_nossos.json> <saida.txt> <saida.json> [<S>]`: medianas por
  grupo (bípedes, humanoides, aves, aves com asa, aves com braço; com `<S>`, também adultos e filhotes) com os nossos ao
  lado.
- `python -I prancha_anatomia.py <M> <T> <A> <ferramentas/> <saida/> <ids> [--nossos]`: uma prancha por parte, só os
  ossos daquela parte (pescoço, tronco, braço, asa, pernas, pés, cauda).
- `python -I prancha_molde.py <ferramentas/> <saida.png>`: o molde de proporção montado em caixas com as medianas dos
  adultos.

## Estudo 14 (03/12/2026): a divergência dos nossos oficiais × Cobblemon

Pasta `estudo14/`. Resultados em `../estudo_14_divergencia/` (`ESTUDO_DIVERGENCIA.md`, `dados/`, `fidelidade/`).

Antes de rodar:
1. extrair o Cobblemon instalado para FORA do repositório: `python -I extrair_cobblemon.py <Cobblemon-fabric-*.jar> <pasta>`
   (cria `M`, `T`, `A`, `S`);
2. apontar as pastas: `$env:COBBLEMON_EXTRAIDO = "<pasta>"` e `$env:E14_SAIDA = "<pasta de saída, fora do repositório>"`;
3. rodar de dentro de `estudo14/`, sem `-I` (os scripts importam uns aos outros e o `ferramentas/render_geo.py`).

Renders e texturas do Cobblemon têm licença não comercial: as pranchas ficam em `E14_SAIDA`, nunca no repositório.
No repositório só entram números (`dados/*.json`) e as pranchas ficha × modelo dos NOSSOS galetos.

- `python medir_divergencia.py <saida.json> nome1,nome2,…`: escala (unidades, blocos, texel por pixel do jogo),
  geometria (peças, planos, finas, tamanho quebrado, giradas, sobreposição), silhueta e pintura (cores, faces chapadas,
  vizinhos que mudam de cor, salto de luz). Nomes dos nossos 5 ou de modelos do Cobblemon. → `dados/nossos.json`,
  `dados/cobblemon.json`.
- `python medir2.py <saida.json> nomes`: natureza da pintura (degradê × ruído × chapado), borda das faces, pixel
  esticado, `inflate`, passo dos giros, tons por material. → `dados/pintura_uv.json`.
- `python resumo.py`: mínimo, quartis, mediana e máximo do Cobblemon ao lado dos nossos 5 (lê `dados/`).
- `python partes.py nosso:cobblemon,nosso:cobblemon,… [zoom]`: o DESMONTE. Cada parte (cabeça, tronco, asa ou braço,
  perna, cauda) sozinha, nossos × Cobblemon, na escala do jogo, e a tabela de proporções por parte. → `dados/partes.json`.
- `python escala_jogo.py <lista> <saida.png> [zoom] [giro inclinação] [--rascunho RÓTULO GEO PNG BLOCOS] [--anim RÓTULO ARQ NOME]`:
  **a prancha de escala do jogo** (todos com o mesmo número de pixels de tela por pixel do Minecraft, com régua de
  blocos). Com `--rascunho` entra um modelo que ainda não está no mod. É o portão nº 1 da skill `galeto-3d`.
- `python lado_a_lado.py <lista> <saida.png> [zoom]`: frente, 3/4, perfil e costas com o mesmo renderizador e o mesmo
  tamanho de texel.
- `python texturas.py <lista> <saida.png> [zoom] [colunas]`: os atlas de textura ampliados, todos com a mesma ampliação.
- `python ficha_x_modelo.py <nome> <ficha.png> <saida.png> [escala] [altura] [x0,y0,x1,y1]`: prancha ficha 2D × modelo
  em 4 vistas, para a auditoria de fidelidade. → `fidelidade/f_<id>.jpg` (só dos nossos).
- `python ossos.py <lista> [profundidade]`: a árvore de ossos com o número de peças de cada um.
- `python validar_regua.py [saida.json]`: roda a régua da skill (`.claude/skills/galeto-3d/scripts/medir_estilo.py`)
  nos 24 modelos da amostra e nos nossos 5 e mostra o placar. **Rodar de novo sempre que um portão mudar**: se um
  modelo do Cobblemon reprovar, o portão está errado. → `dados/regua.json`.
- `python asas_abertas.py [nomes]`: o adendo "modelo aberto". Envergadura das asas ou dos braços na geometria e em cada
  pose ÷ largura do corpo, peças e planos, ossos em corrente, se há dois conjuntos (`wing_open` + `wing_closed`) e, nos
  nossos, o que cada animação esconde. Sem nomes, roda 12 modelos do Cobblemon e os nossos 5.
