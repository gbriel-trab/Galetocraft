// Libelocó #016 v20 (molde Vagaló) — TÓRAX: corpo azul fino de libélula (4 × 6 × 5, y 12–18), o PEITO branco em V
// na frente (o babador da ficha, do bico até o meio do tórax). Paira: as pernas pequenas pendem, a cauda vai ao chão.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  PC.DY = 5;   // e2 (prancha e1: a cauda curta; na ficha ela é ~metade da altura): o corpo sobe 5 u
  PC.OFF = { cabeca: [0, 6.5, 1], maxila: [0, 6.5, 1], crista: [0, 6.5, 1], palpebra_d: [0, 6.5, 1], palpebra_e: [0, 6.5, 1], antena_d: [0, 6.5, 1], antena_e: [0, 6.5, 1] };
  G("libeloco", null, [0, 0, 0]);
  G("corpo", "libeloco", [0, 13, 0]);
  C("corpo", [-2, 12, -3], [4, 6, 5], (f, x, y, z) => {
    if (f === "north") {
      const v = Math.abs(x) < 2.1 - (18 - y) * 0.22;         // e4 (crítico e3: faixa cinza de 2 u): babador creme de 4 u em V
      return v ? ["vcreme", 0.2 + Math.abs(x) * 0.25 + (18 - y) * 0.12, "liso"] : ["vteal", 1.2 + (18 - y) * 0.2, "liso"];
    }
    if (f === "up") return ["vteal", 0.8, "liso"];
    if (f === "down") return ["vteal", 3.2, "liso"];
    if (f === "south") return ["vteal", 2.4, "liso"];
    return z < -2 && y > 15 ? ["vcreme", 1.6, "liso"] : ["vteal", 1 + (18 - y) * 0.25 + (z + 3) * 0.12, "liso"];
  }, { nome: "torax" });
  // ombro: 1 bloco 6 × 2 × 4 por cima (onde nascem as 4 asas), o azul mais claro
  C("corpo", [-3, 16, -2.5], [6, 2, 4], (f, x, y, z) => ["vteal", f === "up" ? 0.4 : f === "down" ? 3 : 1, "liso"], { nome: "ombro" });
  return "corpo ok";
};
