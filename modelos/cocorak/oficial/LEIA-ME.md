# Cocórak #004 — OFICIAL (v50), aprovado pelo dono em 22/11

"Está aprovado" — depois de "só melhore a cauda dele e o modelo estará aprovado".

- `cocorak_oficial_v50.bbmodel` — projeto do Blockbench (modelo, textura 512 × 512, animações idle e walk)
- `saida/` — o que está no mod: `cocorak.geo.json`, `cocorak.animation.json`, `cocorak.png`, `cocorak_glowmask.png`
- `blockbench/` — os scripts das partes (sessao.js, lib.js, parte_*.js) que geram exatamente esta versão:
  `RECARREGAR(['tinta','corpo','cabeca','gola','asas','cauda','pernas','nomes'])` → template 16 → `EXPORTAR()`
- prints no jogo: `0003_tela_inicial.png` (asas fechadas na escolha do primeiro galeto), `0004_galeria_cocorak_dia.png`,
  `0005_galeria_cocorak_noite.png`; `v50_lado.png`, `v50_costas_3-4.png`; estudo da cauda: `estudo_cauda_ficha.png`
- ficha: `modelos/referencias/004_cocorak_ficha_galetario_v2.png`
- histórico completo (v20 → v50) em `modelos/cocorak/v20/NOTAS.md`; versões guardadas em `modelos/cocorak/v20/salvos/`

Resumo: 111 peças, 28 ossos, 3,5 blocos (escala de desenho 56/64). Corpo em ovo de caixas com chanfro, coxas grandes
à mostra, asas que vão do topo do ombro ao fim da coxa (camadas de penas pontudas, 3 rêmiges para trás), cauda em
pluma comprida (8 elos curtos em curva, 3 faixas roxas largas, balanço em onda), pintura limpa pela receita do
Estudo 2 do Cobblemon. Parte aprovada fica travada: não mexer sem pedido do dono.
