# Morcegalo #010 — OFICIAL (v20), aprovado pelo dono em 06/12/2026

"Aprovado e faça commit"

Galo de Ar, Comum, "uma das caras do jogo". Feito pela skill `galeto-3d` na linha de produção (molde Cocórvolt),
sobre a ficha `modelos/referencias/010_morcegalo_ficha_galetario.png`. As rodadas (e1–e11, c1–c20, com as provas do
crítico) estão em `modelos/morcegalo/v20/`, fora do repositório. A oficial é a c20.

- Altura: 1,25 bloco no jogo; 28 u parado (`galeto.json`).
- Orelhas de morcego em concha (8 × 10), crista de 3 lóbulos, olho amarelo 2 × 2 bravo (pupila só na frente),
  bico creme em gancho; 2 barbelas e gravata-borboleta PEQUENA no peito (pedido do dono); barba lilás em V de
  massa 6 → 4 → 2; capa de asas fechada no idle e asa de membrana aberta na briga; cauda de 3 penas em foice.
- 65 peças, textura 64 × 64, 4 animações (idle, walk, briga, dor). Crítico: 6,5/10 na c18 (o dono aprovou na c20
  depois de corrigir o olho de lado). Régua: 14 PASSA · 1 ATENÇÃO (tons por face nos planos de 1 u da capa).

## Arquivos
- `morcegalo_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod (`geo`, `animation`, `png`, `glowmask`, pose aprovada).
- `blockbench/`: `sessao.js`, `sessao_v80.js`, `ciclo.js`, depois
  `CICLO({partes:['tinta','corpo','cabeca','asas','cauda','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: as 4 animações. `traducao.md`: cada traço da ficha e a decisão.
- `vistas/c20_prancha.png`: ficha × modelo.
