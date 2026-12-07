// Castorocó #017 v2 — CAUDA EM PÁ (quadro de detalhe da ficha). e10 (crítico 3: de perfil "remo/pá de forno num
// cabo, solta do chão"; de costas "cesto/waffle" escuro; na ficha ela é MAIS CLARA que o corpo e encosta no chão) →
// sem cabo: a pá nasce direto no pé das costas da bola (y 1,5, z 6,5), estreita na raiz e larga em cima (folha), e
// sobe para trás 32,5° (a ficha de perfil: o eixo da pá sai de (z 7, y 2) a (z 12,5, y 12,5), ~28°; de costas ela
// fica de pé, 11 × 10). Oval = 3 caixas de 2 u em cruz (11 × 5, 9 × 8, 5 × 12). Pintura clara: base #b47a48, luz em
// cima, nervura e 3 pares de veios em V de 1 px (como a ficha de costas), beira de 1 px escura; por baixo losangos.
// e17 (crítico 4: de costas "cesto escuro" — quadriculado e base escura; a ficha é caramelo #a06838 liso com nervura
// e veios, contorno só na beira; o oval é LARGO EM CIMA e tem PONTA EMBAIXO) → 3 caixas: 11 × 6 (y 6,5–12,5),
// 9 × 10 (y 3,5–13,5), 5 × 13 (y 1,5–14,5: a ponta de baixo e a tampa redonda de cima); de costas: base #a06838 em
// ≥ 60 %, nervura + 2 pares de veios em V #7a4a2a, contorno #803828 só na beira; lados #a06838, topo #b87848;
// sem losangos por baixo.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 1.5, 6.5]);
  const dentro = (x, y) => (Math.abs(x) < 5.5 && y > 6.5 && y < 12.5) || (Math.abs(x) < 4.5 && y > 3.5 && y < 13.5) || (Math.abs(x) < 2.5 && y > 1.5 && y < 14.5);
  const beira = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  const pa = (f, x, y) => {
    if (f === "up") return L("ccauda", 1);
    if (f === "down") return L("ccauda", 3);
    if (f !== "north" && f !== "south") return L("ccauda", 2);
    if (f === "north") return L("ccauda", beira(x, y) ? 2.6 : 2);   // por baixo: liso (sem contorno duro)
    if (beira(x, y)) return L("ccauda", 4);
    if (f === "south") {
      const ax = Math.abs(x);
      if (ax < 0.5 && y > 2.5 && y < 13.5) return L("ccauda", 3);   // nervura
      for (const y0 of [5.5, 9]) if (ax > 0.5 && ax < 4.5 && Math.abs(y - (y0 + ax * 0.75)) < 0.5) return L("ccauda", 3);
      return L("ccauda", x < -1.5 && y > 9.5 ? 0.4 : 1);   // e17c: base #c08450 (o render escurece a pá tombada a ×0,65: com #b07444 de costas ficava mais escura que o corpo; a ficha é mais CLARA)
    }
    return L("ccauda", 2);
  };
  const o = { rot: R(32.5, 0, 0), pivo: [0, 1.5, 6.5] };
  C("cauda", [-5.5, 6.5, 6.5], [11, 6, 2], pa, { nome: "cauda_pa_a", ...o });
  C("cauda", [-4.5, 3.5, 6.5], [9, 10, 2], pa, { nome: "cauda_pa_b", inflate: 0.025, ...o });
  C("cauda", [-2.5, 1.5, 6.5], [5, 13, 2], pa, { nome: "cauda_pa_c", inflate: 0.05, ...o });
  return "cauda ok";
};
