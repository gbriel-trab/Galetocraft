# Taturico #007 — OFICIAL (v20), aprovado pelo dono em 05/12/2026

"Aprovado faça o commit"

Galo-tatu de Terra, Comum. Feito pela skill `galeto-3d` na linha de produção (molde Cocórvolt), sobre a ficha
`modelos/referencias/007_taturico_ficha_galetario.png`. O trabalho das rodadas (e1–e5, c1–c3, m1–m16, com as provas
do crítico) está em `modelos/taturico/v20/`, fora do repositório.

- Altura: 1,2 bloco no jogo; 26,1 u parado com a cauda (`galeto.json`, medida pelo `FOTOS_AUTO` no idle).
- Forma pelas decisões do dono: o casco é UMA caixa ("como o gengar foi adaptado") com a ABA fina na borda "no modelo
  do torkoal": casco pintado em cima, penas marrons embaixo, cabeça recolhida sob o capuz.
- 43 peças, textura 128 × 128. Crítico: 7,5/10 na m15 (pode mostrar); a m16 aplicou os 3 itens dele para o 8 (faixas
  convexas, sobrancelha em V de frente, crista em 3 lóbulos). Régua m16: 14 PASSA · 1 ATENÇÃO (planos da cabeça: 1
  caixa sob o capuz, como na ficha) · 0 REPROVA.

## Arquivos
- `taturico_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod (`geo`, `animation`, `png`, `glowmask`, pose aprovada).
- `blockbench/`: os scripts que geram esta versão: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','cabeca','cauda','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: idle, walk, briga e dor. `python -X utf8 animacoes.py`.
- `traducao.md`: cada traço da ficha e a decisão tomada. `vistas/`: prancha m16 (ficha × modelo) e GIF.
