# Carangocó #014 — OFICIAL (v21), aprovado pelo dono em 06/12/2026

"Carangocó e libelocó aprovados, faça o commit!"

Galo-caranguejo de Água e Terra, Comum. Feito pela skill `galeto-3d` na linha de produção (molde Morcegalo), sobre a
ficha `modelos/referencias/014_carangoco_ficha_galetario.png`. As rodadas (e1–e6, com as provas do crítico) estão em
`modelos/carangoco/v21/`, fora do repositório. A oficial é a e6.

- Altura: 1,5 bloco no jogo; 33,6 u parado (`galeto.json`).
- Pinça grande em crescente (2 segmentos 5 × 5, dáctilo que abre na briga, faixa turquesa na beira) e pinça pequena;
  carapaça coral com 2 cracas; crista em onda em S; barbela pendurada da garganta, sob a base do bico (dono:
  "na ponta do bico parece uma língua"); cauda em vieira de 5 gomos azul-marinho com faixas douradas.
- 59 peças, textura 64 × 64, 4 animações (idle, walk, briga, dor). Crítico: 6/10 na e4; o dono aprovou na e6.
  Régua: 12 PASSA · 3 ATENÇÃO · 0 REPROVA. `galeto.json` tem `fora` com `pinca` (a pinça é membro, não tronco).
- No mod: praias, costões rochosos e mangues.

## Arquivos
- `carangoco_oficial_v21.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod.
- `blockbench/`: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','cabeca','asas','pincas','cauda','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: as 4 animações. `traducao.md`: cada traço da ficha. `vistas/e6_prancha.png`.
