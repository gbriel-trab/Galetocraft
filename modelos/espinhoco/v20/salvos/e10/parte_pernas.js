// Espinhocó #011 v20 — PERNAS: a coxa marrom escondida na barriga, a canela amarela grossa com escamas, o pé chato e 4
// dedos amarelos com as GARRAS marrom-escuras da ficha (3 para a frente, 1 atrás).
// Ficha: canelas em |x| 2,5–4 de y 1,5 a 5; dedos abertos até ±6 com as garras.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(3.2), 6, 0]);
    G(`canela_${l}`, `coxa_${l}`, [X(3.2), 4.5, 0]);
    G(`pe_${l}`, `canela_${l}`, [X(3.2), 1, 0]);
    // e8 (régua: tons por face 3,6; a coxa era 1 tom por face): degradê pela altura e traço de matéria
    C(`coxa_${l}`, [ladoX(1.7, 3), 4, -1.5], [3, 3, 3], (f, x, y, z) => ["emarrom", f === "up" ? 1.6 + V.traco(x * 2, z) * 0.6 : f === "down" ? 3.6 : 1.8 + (7 - y) * 0.5 + V.traco(x + z, y) * 0.4], { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(2.2, 2), 1, -1], [2, 4, 2], (f, x, y) => {
      if (f === "up" || f === "down") return ["ebico", 2.4, "liso"];
      const esc = Math.floor(y) % 2 === 0;
      return ["ebico", (f === "north" ? 1.2 : f === "south" ? 2.6 : 1.8) + (esc ? 0.6 : 0) + (5 - y) * 0.12];
    }, { nome: `canela_${l}` });
    C(`pe_${l}`, [ladoX(2.2, 2), 0, -1], [2, 1, 2], (f) => ["ebico", f === "up" ? 1.2 : 2.6, "liso"], { nome: `pe_${l}_massa` });
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["egarra", f === "up" ? 0.6 : f === "down" ? 3 : 1.4, "liso"] : ["ebico", f === "up" ? 1 : 2.2, "liso"]);
    C(`pe_${l}`, [ladoX(2.7, 1), 0, -4], [1, 1, 3], dedo(-4), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(2.7, 1), 0, -4], [1, 1, 3], dedo(-4), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 35, 0), pivo: [X(3.2), 0.5, -1] });
    C(`pe_${l}`, [ladoX(2.7, 1), 0, -3.5], [1, 1, 3], dedo(-3.5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(3.2), 0.5, -1] });
    C(`pe_${l}`, [ladoX(2.7, 1), 0, 1], [1, 1, 2], (f, x, y, z) => (z > 2 ? ["egarra", 2, "liso"] : ["ebico", 2.2, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
