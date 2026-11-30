# Pirococó #001 v120 — o galo-fênix (design aprovado em 30/11/2026)

Refeito do zero pela ficha `modelos/referencias/001_pirococo_ficha_galetario_v3.png`, parte a parte, com o crítico.
O dono: "O design dele está bom, faça o commit."

**Status**
- O modelo (forma e pintura) está aprovado.
- As animações são provisórias. O dono vai refazer a animação geral dos galos mais para frente.
- Problemas conhecidos nas animações:
  - a passagem de parado para briga atravessa: a garra voa do peito para a asa e a asa abre como espeto;
  - não há animação de ataque.
- **Não está no jogo.** O mod continua com o Pirococó r22 (`modelos/pirococo/oficial/`).

**Arquivos**
- `pirococo_v120_APROVADO_modelo.bbmodel`: o modelo aprovado, parado.
- `pirococo_v120_animado_a13_leque_ficha.bbmodel`: o mesmo modelo com idle, walk, briga e dor.
  - Pálpebras e bico que abre.
  - Na briga: a asa esquerda em leque, pintada pela projeção do quadro EM RINHA (osso `leque_e`, escala 0 fora da briga).
- `saida/`: `pirococo.geo.json`, `pirococo.animation.json`, `pirococo.png` e `pirococo_glowmask.png`.
- `blockbench/`: um script por parte (`sessao_v80.js`, `lib.js`, `parte_*.js`) e `leque_ficha.js`, a projeção da ficha na asa aberta.
- `ferramentas/`:
  - `animacoes.py` gera `saida/pirococo.animation.json`;
  - `sobrepor_ficha.py` e `montar_gif.py` são ferramentas de conferência.
- `PLANO_COMPLETO.md`: histórico de cada rodada e decisão. `INVENTARIO.md`: inventário da ficha.
- `vistas/`: prancha do modelo, bico e piscada, GIFs de cada animação e as vistas da briga.

As rodadas de trabalho (`revisao/`, `salvo_*` e os `.bbmodel` intermediários) ficam só nesta máquina.
