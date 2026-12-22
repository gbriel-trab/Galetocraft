// Faíscocó #015 v1 — PERNAS, do zero pela ficha: coxa emplumada creme-escura 3 × 5 × 4 sob o corpo, canela amarela
// grossa 2 × 7 × 2 inclinada (joelho atrás), pé de 3 dedos abertos + 1 atrás com garras escuras.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(2.5), 11, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(2.5), 7, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(2.5), 0.5, -1.5]);
    C(`coxa_${l}`, [ladoX(1, 3), 6.5, -2.5], [3, 5, 4], (f, x, y, z) => {
      const j = Math.floor(11.5 - y);
      if (f === "north") return ["mcreme", 1 + j * 0.2];
      return z < -1 ? ["mcreme", 1.4 + j * 0.2] : ["mesc", 1.2 + j * 0.2];
    }, { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(1.5, 2), 0.5, -2.5], [2, 7, 2], (f, x, y) => {
      if (f === "up" || f === "down") return ["mpata", 2.2, "liso"];
      const esc = Math.floor(y / 2) % 2 === 0 ? 0.25 : 0;
      return ["mpata", (f === "north" ? 0.4 : f === "south" ? 2 : 1.2) + esc, "liso"];
    }, { nome: `canela_${l}`, rot: R(10, 0, 0), pivo: [X(2.5), 0.5, -1.5] });
    C(`pe_${l}`, [ladoX(1.5, 2), 0, -3], [2, 1, 2], (f) => ["mpata", f === "up" ? 0.8 : 2.2, "liso"], { nome: `pe_${l}_massa` });
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["mgarra", f === "up" ? 1 : 2.4, "liso"] : ["mpata", f === "up" ? 0.6 : 2, "liso"]);
    C(`pe_${l}`, [ladoX(2, 1), 0, -7], [1, 1, 4], dedo(-7), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(2, 1), 0, -6], [1, 1, 3], dedo(-6), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 30, 0), pivo: [X(2.5), 0.5, -3] });
    C(`pe_${l}`, [ladoX(2, 1), 0, -6], [1, 1, 3], dedo(-6), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(2.5), 0.5, -3] });
    C(`pe_${l}`, [ladoX(2, 1), 0, -1], [1, 1, 2], (f, x, y, z) => (z > 0 ? ["mgarra", 2, "liso"] : ["mpata", 2, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
