// Quartzaló #013 v22 — PERNAS (ficha: longas e finas, ~40 % da altura; coxa de penas ferrugem curta, canela amarela
// de escamas, pé de 3 dedos abertos + 1 atrás com GARRAS escuras compridas). Coordenadas absolutas.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * (v + 0.5), ladoX = (x0, w) => (s > 0 ? x0 + 0.5 : -(x0 + 0.5 + w));   // c: pernas abertas ±1 u
    G(`coxa_${l}`, "corpo", [X(2), 14, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(2), 11, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(2), 1, -0.5]);
    // coxa: penas ferrugem 3 × 4 × 3, a frente creme (continua a barriga)
    C(`coxa_${l}`, [ladoX(0.5, 3), 10, -2], [3, 4, 3], (f, x, y) => (f === "north" ? ["mlilas", 2 + (14 - y) * 0.2, "liso"] : ["mroxo", f === "up" ? 1 : f === "down" ? 3 : 1.6 + (14 - y) * 0.25, "liso"]), { nome: `coxa_${l}` });
    // canela 2 × 10 × 2 (b: 1 u lia palito) com escamas (1 tom a cada 2 px)
    C(`canela_${l}`, [ladoX(1, 2), 1, -1.5], [2, 10, 2], (f, x, y) => {
      if (f === "up" || f === "down") return ["mpata", 2.4, "liso"];
      const esc = Math.floor(y) % 2 === 0 ? 0.6 : 0;
      return ["mpata", (f === "north" ? 0.6 : f === "south" ? 2.2 : 1.4) + esc, "liso"];
    }, { nome: `canela_${l}` });
    C(`pe_${l}`, [ladoX(1, 2), 0, -2], [2, 1, 2], (f) => ["mpata", f === "up" ? 1 : 2.4, "liso"], { nome: `pe_${l}_massa` });
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["mgarra", f === "up" ? 1 : 2.4, "liso"] : ["mpata", f === "up" ? 0.8 : 2.2, "liso"]);
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -6], [1, 1, 4], dedo(-6), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -5], [1, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 35, 0), pivo: [X(2), 0.5, -2] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -5], [1, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(2), 0.5, -2] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, 0], [1, 1, 2], (f, x, y, z) => (z > 1 ? ["mgarra", 2, "liso"] : ["mpata", 2.2, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
