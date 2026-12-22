// Morcegalo #010 v20 — PERNAS: coxa roxa de penas (escondida pela capa; aparece na briga), canela malva fina 2 × 4 × 2
// com escamas, pé de 3 dedos abertos + 1 atrás, as GARRAS DE POUSO creme nas pontas (detalhe da ficha).
// Ficha FRENTE (9,93 px/u): canela |x| 1,5–2,8 de y 3,5 a 1; dedos de |x| 0,5 a 4,5, garras compridas.
window.PARTE_pernas = function () {   // Quartzaló: canela 4 + DY (pernas longas da ficha)
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(2), 7, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(2), 4.5, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(2), 1, -0.5]);
    C(`coxa_${l}`, [ladoX(0.5, 3), 3, -2], [3, 4, 3], (f) => ["mroxo", f === "up" ? 2 : f === "down" ? 3.6 : 2.5], { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(1.5, 1), 1, -1], [1, 4 + (PC.DY || 0), 1], (f, x, y) => {
      if (f === "up" || f === "down") return ["mpata", 2.4, "liso"];
      const esc = Math.floor(y) % 2 === 0;
      return ["mpata", (f === "north" ? 1.3 : f === "south" ? 2.6 : 2) + (esc ? 0.6 : 0) + (5 + (PC.DY || 0) - y) * 0.12];
    }, { nome: `canela_${l}` });
    C(`pe_${l}`, [ladoX(1, 2), 0, -2], [2, 1, 2], (f) => ["mpata", f === "up" ? 1.4 : 2.6, "liso"], { nome: `pe_${l}_massa` });
    // dedos 1 × 1 × 3; a ponta da frente é a garra creme
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 ? ["mgarra", f === "up" ? 0.6 : f === "down" ? 3 : 1.6, "liso"] : ["mpata", f === "up" ? 1.2 : 2.4, "liso"]);
    // c1 (crítico: "pantufa creme"): dedos 1 u mais longos, o creme só no último pixel (a garra)
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -6], [1, 1, 4], dedo(-6), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -6], [1, 1, 4], dedo(-6), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 35, 0), pivo: [X(2), 0.5, -2] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, -4.5], [1, 1, 3], dedo(-4.5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(2), 0.5, -2] });
    C(`pe_${l}`, [ladoX(1.5, 1), 0, 0], [1, 1, 2], (f, x, y, z) => (z > 1 ? ["mgarra", 2, "liso"] : ["mpata", 2.4, "liso"]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
