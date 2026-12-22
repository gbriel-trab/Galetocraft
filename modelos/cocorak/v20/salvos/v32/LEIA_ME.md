# Cocórak v32 — versão GUARDADA (22/11)

Pedido do dono: "Sim, mas salve esse modelo acima" — antes de liberar geometria nova (leque da cauda e coxa visível).
Revisor: geral 7,2 (na v31; a v32 só acrescentou pintura). Comparação com a ficha: frente 0,794, perfil 0,721.

- `cocorak_v32.bbmodel` — projeto do Blockbench (modelo, textura e animações idle/walk)
- `saida/` — o que vai para o mod: `cocorak.geo.json`, `cocorak.animation.json`, `cocorak.png`, `cocorak_glowmask.png`
- `blockbench/` — os scripts das partes (sessao.js, lib.js, parte_*.js) exatamente como geraram esta versão
- prints no jogo: `0004_galeria_cocorak_dia.png` e a comparação `no_jogo_v24_x_v32.png`

Para voltar a esta versão no mod: copiar `saida/cocorak.geo.json` para
`galetocraft/src/main/resources/assets/galetocraft/geckolib/models/entity/`, a animação para `.../animations/entity/` e
o `cocorak.png` para `.../textures/entity/`.
