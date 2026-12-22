// Libelocó #016 v20 — PERNAS: pequenas, marrons, encolhidas embaixo do tórax (a ficha paira com os pés pendurados).
window.PARTE_pernas = function () {
  const { G } = PC, { C } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(1.5), 12.5, -1]);
    G(`canela_${l}`, `coxa_${l}`, [X(1.5), 10.5, -1.5]);
    G(`pe_${l}`, `canela_${l}`, [X(1.5), 13.5, -1.5]);   // canela e pé fora do DY: +5 à mão
    C(`coxa_${l}`, [ladoX(0.5, 2), 10.5, -2], [2, 2, 2], (f) => ["vteal", f === "up" ? 1.6 : 2.6, "liso"], { nome: `coxa_${l}` });
    C(`canela_${l}`, [ladoX(1, 1), 13.5, -2], [1, 2, 1], () => ["vouro", 1.6, "liso"], { nome: `canela_${l}` });
    C(`pe_${l}`, [ladoX(0.5, 2), 12.5, -3], [2, 1, 2], (f) => ["vouro", f === "up" ? 1 : 2.4, "liso"], { nome: `pe_${l}` });
  }
  return "pernas ok";
};
