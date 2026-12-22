# Axococó #008 — OFICIAL (v20), aprovado pelo dono em 05/12/2026

"Os outros 2 estão aprovados e já pode fazer o commit"

Galo-axolote de Água, Comum. Feito pela skill `galeto-3d` na linha de produção (molde Cocórvolt), sobre a ficha
`modelos/referencias/008_axococo_ficha_galetario.png`. O trabalho das rodadas (e1–e4, c1–c2, m1–m4, com as provas
do crítico) está em `modelos/axococo/v20/`, fora do repositório.

- Altura: 1,15 bloco no jogo; 30,3 u parado com o penacho (`galeto.json`, medida pelo `FOTOS_AUTO` no idle).
- 41 peças, textura 64 × 64. Crítico: 5,5/10 na m3; a m4 corrigiu os itens dele (olho com branco, penacho em chama
  cheia, brânquias claras com recuo de 22,5°). Régua m4: 14 PASSA · 1 ATENÇÃO (1,61 texel/px) · 0 REPROVA.

## Arquivos
- `axococo_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod (`geo`, `animation`, `png`, `glowmask`, pose aprovada).
- `blockbench/`: os scripts que geram esta versão: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','cabeca','asas','cauda','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: idle, walk, briga (de costas na água, patas pedalando) e dor. `python -X utf8 animacoes.py`.
- `traducao.md`: cada traço da ficha e a decisão tomada. `vistas/`: prancha m4 (ficha × modelo) e GIF.
