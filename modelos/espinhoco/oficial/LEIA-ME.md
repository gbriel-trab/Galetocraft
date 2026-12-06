# Espinhocó #011 — OFICIAL (v20), aprovado pelo dono em 06/12/2026

"Os outros 2 estão aprovados e já pode fazer o commit"

Galo de Planta, Comum. Feito pela skill `galeto-3d` na linha de produção (molde Cocórvolt), sobre a ficha
`modelos/referencias/011_espinhoco_ficha_galetario.png`. As rodadas (e1–e17, com as provas do crítico) estão em
`modelos/espinhoco/v20/`, fora do repositório. A oficial é a e16 (a e17 do crítico baixou a nota e foi descartada).

- Altura: 1,25 bloco no jogo; 27,4 u parado (`galeto.json`, medida pelo `FOTOS_AUTO` no idle).
- Crista de 3 folhas grandes (a do meio cruzada, de face para a frente e para o perfil), rosto creme do olho para
  baixo com a sobrancelha em diagonal, barbela em 2 gotas, bico laranja; leque de 15 plumas com a ponta creme; asas
  em folha; peito creme.
- 51 peças, textura 128 × 128, 4 animações. Crítico: 7,5/10 na e16. Régua: 15 PASSA · 0 ATENÇÃO · 0 REPROVA.

## Arquivos
- `espinhoco_oficial_v20.bbmodel`: o projeto do Blockbench (modelo, textura, 4 animações).
- `saida/`: os arquivos que estão no mod (`geo`, `animation`, `png`, `glowmask`, pose aprovada).
- `blockbench/`: os scripts desta versão: `sessao.js`, `sessao_v80.js`, `ciclo.js` da skill, depois
  `CICLO({partes:['tinta','corpo','cabeca','espinhos','asas','pernas'], anim:true, checar:true})`.
- `ferramentas/animacoes.py`: idle, walk, briga e dor. `traducao.md`: cada traço da ficha e a decisão.
- `vistas/`: prancha e16 (ficha × modelo).
