# Salambrasa #012 — OFICIAL (v20), aprovada pelo dono em 06/12/2026

"Os outros 2 estão aprovados e já pode fazer o commit"

Galo-salamandra de Fogo, Comum, o 1º quadrúpede. Feita pela skill `galeto-3d` na linha de produção (molde Cocórvolt,
rig de 4 patas do zero: coxa/canela/pe_<e|d><f|t>, trote em diagonal), sobre a ficha
`modelos/referencias/012_salambrasa_ficha_galetario.png`. As rodadas (e1–e14) estão em `modelos/salambrasa/v20/`,
fora do repositório.

- Altura: 1,1 bloco no jogo; 25,5 u parado com a cauda (`galeto.json`, medida pelo `FOTOS_AUTO` no idle).
- Pele lisa ameixa com a faixa vermelha no dorso e manchas acesas em cúpula (glowmask); juba de chama colada à
  bochecha; crista carmim em vírgula; olho amarelo com o escuro junto do lado de dentro; bico ouro; barbela em 2
  lóbulos; cauda alta com a ponta curvada para a frente e a chama em 1 língua; 4 patas com garras creme-ouro.
- 51 peças, textura 64 × 64, 4 animações. Crítico: 7/10 na e14. Régua: 13 PASSA · 2 ATENÇÃO (planos ÷ peças: pele
  sem pena, `"sem_pena"` no galeto.json; garras e crista são objeto duro) · 0 REPROVA.

## Arquivos
- `salambrasa_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod (`geo`, `animation`, `png`, `glowmask`, pose aprovada).
- `blockbench/`: os scripts desta versão: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','cabeca','cauda','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: idle, walk (trote), briga e dor. `traducao.md`: cada traço da ficha e a decisão.
- `vistas/`: prancha e14 (ficha × modelo).
