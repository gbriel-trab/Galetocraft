# Vagaló #009 — OFICIAL (v20), aprovado pelo dono em 05/12/2026

"Os outros 2 estão aprovados e já pode fazer o commit"

Galo-vaga-lume Elétrico, Comum. Feito pela skill `galeto-3d` na linha de produção (molde Cocórvolt), sobre a ficha
`modelos/referencias/009_vagalo_ficha_galetario.png`. O trabalho das rodadas (e1–e3, c1–c3, m1–m4) está em
`modelos/vagalo/v20/`, fora do repositório.

- É um MOB VOADOR (pedido do dono, 05/12): no idle e no walk ele paira 5 u acima do chão, asas abertas batendo e
  pernas penduradas. O voo é SÓ da animação: o mod ainda não tem movimento de voo (a entidade anda no chão).
- Altura: 1,2 bloco no jogo do chão ao topo, pairando; 29,2 u no idle (`galeto.json`). O abdômen e as pontas das
  antenas brilham no escuro (`glowmask`).
- 43 peças, textura 64 × 64. Crítico: 5,5/10 na m3; a m4 corrigiu os itens dele. Régua m4: 12 PASSA · 3 ATENÇÃO ·
  0 REPROVA.

## Arquivos
- `vagalo_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod.
- `blockbench/`: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','elitros','abdomen','cabeca','asas','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: idle e walk em voo, briga (voo inclinado) e dor. `python -X utf8 animacoes.py`.
- `traducao.md`: cada traço da ficha e a decisão tomada. `vistas/`: prancha m4 e GIF com chão e sombra.
