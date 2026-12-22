// Libelocó #016 v20 — CAUDA ANELADA: o abdômen de libélula, fino (2 × 2), sai de baixo do tórax e desce até o chão
// (ficha: ~45 % da altura), curvando para trás na ponta; anéis azul-marinho com 2 anéis turquesa largos, ponta fina.
window.PARTE_abdomen = function () {
  const { G } = PC, { C, R } = V;
  G("abdomen", "corpo", [0, 12, 0]);
  const anel = (y0) => (f, x, y) => {
    const j = Math.floor(y0 - y);                      // de cima para baixo, contínuo entre os segmentos
    const turq = j % 3 === 1 && j < 16;   // e3 (crítico e2): 5 anéis turquesa de 1 u
    if (f === "up" || f === "down") return ["volive", 2.4, "liso"];
    const lado = f === "east" || f === "west" ? 0.6 : f === "south" ? 1 : 0;
    return turq ? ["vluz", 2 + lado * 0.5, "liso"] : ["volive", 0.6 + lado, "liso"];
  };
  // e2: 8 + 7 + ponta (y 12 → −5 no script; com o DY de 5 vai do tórax ao chão)
  C("abdomen", [-1, 4, -1], [2, 8, 2], anel(12), { nome: "cauda_1" });
  C("abdomen", [-1, -3, -0.5], [2, 7, 2], (f, x, y, z) => anel(12)(f, x, y), { nome: "cauda_2", rot: R(-12.5, 0, 0), pivo: [0, 4, 0] });
  C("abdomen", [-0.5, -5, 0.5], [1, 2, 1], () => ["volive", 2.8, "liso"], { nome: "cauda_ponta", rot: R(-30, 0, 0), pivo: [0, -3, 0.5] });
  return "abdomen ok";
};
