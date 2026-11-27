# Cocórion #005 — OFICIAL (v37), aprovado pelo dono em 23/11

"Está ótimo aprovado".

A v37 parte da v32, que o dono aprovou antes. Estas são as mudanças:
- **cabeça no estilo do Braviary**, sobre um **pescoço** curto:
  - juba de penas em leque (3 ossos);
  - crista em auréola, com laterais a ±55°;
  - leques nas bochechas e coroa em V vermelha;
  - olho 2×2 com pálpebras que piscam e sobrancelha;
  - bico em 3 peças, com a mandíbula num osso que abre na dor e "respira" na briga;
- **penas do Estudo 7** pelo corpo:
  - gola do pescoço, com 3 atrás e 1 de cada lado;
  - garganta, com 3 penas sob o bico;
  - cotovelos e punhos;
  - saia nas coxas;
- **penas na cabeça e na base do pescoço** (pedido do dono):
  - 2 por lado nas têmporas;
  - 3 deitadas na ligação da crista;
  - colar de 6 na base do pescoço;
- **pintura do Estudo 8**, a mesma receita da v32.

## O que tem aqui

| arquivo ou pasta | o que é |
|---|---|
| `cocorion_oficial_v37.bbmodel` | projeto do Blockbench: 129 peças (46 blocos + 83 planos de pena), 49 ossos, textura 128 × 128 |
| `saida/` | o que está no mod: `cocorion.geo.json`, `cocorion.png`, `cocorion_glowmask.png`, `cocorion.animation.json` |
| `blockbench/` | os scripts que geram exatamente esta versão (o `sessao.js` aponta as pastas para `../v20/`) |
| `prints/` | renders da v37 (`v37_*.png`) e as pranchas A/B da cabeça Braviary, das penas, do pescoço e das penas da cabeça |
| `anterior_v32/` | a v32, aprovada antes: .bbmodel, saida, scripts e prints |
| ficha | `modelos/referencias/005_cocorion_ficha_galetario_v2.png` |
| histórico (v20 → v37) | `modelos/cocorion/v20/NOTAS.md` |

Para gerar a v37 com os scripts de `blockbench/`, rode esta sequência no Blockbench:

```js
window.COCORION_RECEITA = true;
window.COCORION_PESCOCO_CURTO = true;
window.COCORION_GARGANTA = true;
window.COCORION_PENAS_CABECA = true;
RECARREGAR(['tinta','corpo','cabeca_d','gola_b','bracos','pernas','cauda_b','penas','nomes']);
// depois: template 16 → EXPORTAR()
```

A animação traz os ossos novos:
- `palpebras`: piscada no idle (3,6 s) e na briga (1,7 s), olhos fechados na dor;
- `mandibula`: abre 25° na dor e respira de 0 a 8° na briga.

## Pendente

- `ModEntidades.COCORION` continua comentado. A regra é registrar a espécie e escrever o habitat só depois do commit.
  Os atributos e a hitbox (0,9 × 2,4) são provisórios.
- Não foi testado no Minecraft, por ordem do dono de não abrir o jogo.

**Parte aprovada fica travada:** não mexer sem pedido do dono.
