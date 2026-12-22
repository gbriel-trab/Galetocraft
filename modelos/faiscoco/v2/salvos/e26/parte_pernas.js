// Faíscocó #015 v2 — PERNAS, do zero pela ficha: coxa ouro-alaranjada 3 × 4 × 3 sob o corpo (y 5–9), canela amarela
// 2 × 5 × 2 (y 1–6) com o joelho para trás, pé de 3 dedos abertos + 1 atrás com garras ameixa (de frente |x| ≤ 6).
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, lx = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(3), 9, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(3.5), 6, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(3.5), 1, -1]);
    C(`coxa_${l}`, [lx(1.5, 3), 5, -2], [3, 4, 3], (f, x, y) =>
      ["fpata", f === "up" ? 2 : f === "down" ? 3.6 : 2.6 + (9 - y) * 0.2 + (f === "south" ? 0.3 : 0)], { nome: `coxa_${l}` });
    C(`canela_${l}`, [lx(2.5, 2), 1, -1.5], [2, 5, 2], (f, x, y) =>
      ["fpata", (f === "north" ? 0.8 : f === "south" ? 2.2 : 1.4) + (Math.floor(y) % 2 ? 0.3 : 0), "liso"],
      { nome: `canela_${l}`, rot: R(10, 0, 0), pivo: [X(3.5), 1, -0.5] });
    C(`pe_${l}`, [lx(2.5, 2), 0, -2], [2, 1, 2], (f) => ["fpata", f === "up" ? 1 : 2.4, "liso"], { nome: `pe_${l}_massa` });
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["fgarra", f === "up" ? 1 : 2.2, "liso"] : ["fpata", f === "up" ? 0.8 : 2.2, "liso"]);
    C(`pe_${l}`, [lx(3, 1), 0, -6], [1, 1, 4], dedo(-6), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [lx(3, 1), 0, -5], [1, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 32.5, 0), pivo: [X(3.5), 0.5, -2] });
    C(`pe_${l}`, [lx(3, 1), 0, -5], [1, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 32.5, 0), pivo: [X(3.5), 0.5, -2] });
    C(`pe_${l}`, [lx(3, 1), 0, 0], [1, 1, 2], (f, x, y, z) => (z > 1 ? ["fgarra", 2, "liso"] : ["fpata", 2.2, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
