# Pirococó #001 — OFICIAL: v120, o galo-fênix (no mod desde 30/11/2026)

Design aprovado pelo dono em 30/11/2026 ("O design dele está bom faça o commit") e colocado no jogo ("Coloque o novo").
Refeito do zero pela ficha galetário v3 (`ficha_001_pirococo_galetario_v3.png`), parte a parte, com o crítico.
O trabalho das rodadas está em `modelos/pirococo/v120/`.

**No jogo**
- 2 blocos de altura: `PirococoRenderer`, escala 32/63,9 (o topo da crista chega a 63,9 u em idle, walk e dor).
- Caixa 0,85 × 2,0.
- Folga de 3 blocos na caixa de desenho: a asa aberta da briga vai ~3 blocos para o lado.

**Animações provisórias.** O dono vai refazer a animação geral dos galos.
- A passagem de parado para briga atravessa: a garra voa do peito para a asa e a asa abre como espeto.
- Não há animação de ataque (o r22 também não tinha).

**Arquivos**
- `pirococo.bbmodel`: o modelo com idle, walk, briga e dor.
- `pirococo_parado_aprovado.bbmodel`: o parado aprovado.
- `pirococo.geo.json`, `pirococo.animation.json`, `pirococo.png` e `pirococo_glowmask.png`: iguais aos do mod.
- `blockbench/`: scripts por parte e `leque_ficha.js`, a projeção da ficha na asa aberta da briga.
- `ferramentas/animacoes.py`: gera o `pirococo.animation.json`.
- `vistas/`: prancha do modelo, bico e piscada, GIFs das animações e vistas da briga.

O oficial anterior (r22) está em `modelos/pirococo/salvos/oficial_r22/`.
