// Quartzaló #013 v23 — PERNAS, do zero pela ficha: coxa ferrugem curta sob a asa (y 8–11), canela amarela 2 × 2
// até o joelho em y 9 com escamas, pé de 3 dedos abertos + 1 atrás com garras escuras. Coordenadas absolutas.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * (v + 1), ladoX = (x0, w) => (s > 0 ? x0 + 1 : -(x0 + 1 + w));   // e22: pés 1 u mais abertos (ficha ±5)
    G(`coxa_${l}`, "corpo", [X(2), 14, 0]);
    G(`canela_${l}`, `coxa_${l}`, [X(2), 10.5, 0]);
    G(`pe_${l}`, `canela_${l}`, [X(2), 1, -1.5]);
    C(`coxa_${l}`, [ladoX(0.5, 3), 9.5, -1.5], [3, 5, 3], (f, x, y) =>   // d6: coxa 3 × 5 × 3 até o joelho em y ≈ 10
      f === "north" ? ["mroxo", 1.2 + (14.5 - y) * 0.2] : ["mroxo", f === "up" ? 0.8 : f === "down" ? 2.6 : 1.2 + (14.5 - y) * 0.25],
      { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(1, 2), 1, -2.5], [2, 13, 2],   // e22: 13 (o corpo subiu 3)
    (f, x, y) => {   // d6: canela 2 × 10 × 2 inclinada 12°, joelho atrás
      if (f === "up" || f === "down") return ["mpata", 2.2, "liso"];
      const esc = Math.floor(y / 2) % 2 === 0 ? 0.25 : 0;   // d2: escama a cada 2 px (1 px lia listra de abelha)
      return ["mpata", (f === "north" ? 0.4 : f === "south" ? 2 : 1.2) + esc, "liso"];
    }, { nome: `canela_${l}`, rot: R(12, 0, 0), pivo: [X(2), 1, -1.5] });
    C(`pe_${l}`, [ladoX(1, 2), 0, -3], [2, 1, 2], (f) => ["mpata", f === "up" ? 0.8 : 2.2, "liso"], { nome: `pe_${l}_massa` });
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["mgarra", f === "up" ? 1 : 2.4, "liso"] : ["mpata", f === "up" ? 0.6 : 2, "liso"]);
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -7], [1, 1, 4], dedo(-7), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -6], [1, 1, 3], dedo(-6), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 30, 0), pivo: [X(2), 0.5, -3] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -6], [1, 1, 3], dedo(-6), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(2), 0.5, -3] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -1], [1, 1, 2], (f, x, y, z) => (z > 0 ? ["mgarra", 2, "liso"] : ["mpata", 2, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
