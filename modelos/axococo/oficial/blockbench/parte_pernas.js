// Axococó #008 v20 — PERNAS curtas (coxa lavanda escondida no corpo → canela laranja → pé de 3 dedos).
// Ficha FRENTE: canela laranja de ~2 u, visível de y ~1 a 3,5 em |x| 3–5; pé largo (~5 u), 3 dedos abertos.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(3.5), 5, -1]);
    G(`canela_${l}`, `coxa_${l}`, [X(4), 3.5, -1]);
    G(`pe_${l}`, `canela_${l}`, [X(4), 1, -1]);
    C(`coxa_${l}`, [ladoX(2.5, 3), 3, -2.5], [3, 3, 3], (f) => V.face("alav", 2.4)(f), { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(3, 2), 1, -2], [2, 3, 2], (f, x, y) => ["aamarelo", f === "north" ? (Math.floor(y) % 2 ? 1.2 : 2) : f === "up" ? 1 : 2], { nome: `canela_${l}` });
    const AMA = (f) => ["aamarelo", f === "up" ? 0.8 : f === "down" ? 3 : f === "north" ? 1.6 : 2.2];
    C(`pe_${l}`, [ladoX(2.5, 3), 0, -2.5], [3, 1, 3], AMA, { nome: `pe_${l}_massa` });
    const PIV = [X(4), 0.5, -2.5];
    const dedo = (zp) => (f, x, y, z) => (z < zp + 1 && f !== "up" ? ["aamarelo", 3] : AMA(f));
    C(`pe_${l}`, [ladoX(3, 2), 0, -5.5], [2, 1, 3], dedo(-5.5), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(3, 2), 0, -5], [2, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 32.5, 0), pivo: PIV });
    C(`pe_${l}`, [ladoX(3, 2), 0, -5], [2, 1, 3], dedo(-5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 32.5, 0), pivo: PIV });
  }
  return "pernas ok";
};
