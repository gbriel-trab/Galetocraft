// Carangocó #014 v21 — PINÇAS de caranguejo (ficha 014: a do lado ESQUERDO do bicho é enorme, coral com o miolo
// creme e a ponta de fora turquesa, chega quase ao chão; a direita é pequena, na altura da barriga). Cada pinça: braço
// do ombro, a "mão" (palma) e o dedo de cima (dáctilo) em osso próprio, que abre na briga.
window.PARTE_pincas = function () {
  const { G } = PC, { C, R } = V;
  const coral = (t) => ["mrosa", Math.max(0, Math.min(4, t))];
  for (const [s, l, g] of [[1, "e", 1], [-1, "d", 0]]) {        // g = 1: a grande
    const ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`pinca_${l}`, "peito", [s * 4, 14, -2]);
    G(`pinca_${l}_dedo`, `pinca_${l}`, [s * 5, g ? 10 : 10, -6]);
    // braço 2 × 4 × 2 descendo do ombro para a frente
    C(`pinca_${l}`, [ladoX(3.5, 2), 10, -4], [2, 4, 2], (f) => coral(f === "up" ? 1 : f === "down" ? 3.4 : 2), { nome: `pinca_${l}_braco`, rot: R(-20, 0, 0), pivo: [s * 4.5, 14, -3] });
    const W = g ? 5 : 3, H = g ? 5 : 4, D = g ? 5 : 3, x0 = g ? 3 : 3.5, y0 = g ? 4 : 6.5, z0 = g ? -7 : -6;   // e5 (crítico e4: "bota reta"): a grande em CRESCENTE, 2 segmentos 5 × 5   // e4 (crítico e3: a grande com 35 % lia caixa): do ombro ao chão
    // palma: coral por fora, o miolo creme na face de dentro e embaixo, a ponta de fora turquesa (só a grande)
    C(`pinca_${l}`, [ladoX(x0, W), y0, z0], [W, H, D], (f, x, y, z) => {
      const fora = (f === "east" && s < 0) || (f === "west" && s > 0), dentro = (f === "east" && s > 0) || (f === "west" && s < 0);
      if (dentro || f === "down") return ["mlilas", 1.2 + (y0 + H - y) * 0.15, "liso"];
      if (false) return null;
      if (f === "up") return coral(0.8);
      const brilho = fora && Math.abs(z - (z0 + D / 2)) < 1 && y > y0 + H - 3 ? -0.8 : 0;
      return coral(1.2 + (y0 + H - y) * 0.2 + brilho + (f === "south" ? 0.6 : 0));
    }, { nome: `pinca_${l}_palma`, ...(g ? { rot: R(0, 0, s * 15), pivo: [s * 4.5, 9, -4.5] } : {}) });
    // dáctilo: a garra de cima, curva para a frente e para baixo (o vão da pinça embaixo dele)
    C(`pinca_${l}_dedo`, [ladoX(x0 + 1, W - 2), y0 + H - (g ? 2 : 1), z0 - (g ? 6 : 2)], [W - 2, g ? 2 : 1, g ? 6 : 2], (f, x, y, z) => {
      if (f === "down") return ["mlilas", 1.4, "liso"];
      if (z < z0 - (g ? 5 : 1.5)) return ["mteal", 1, "liso"];   // a ponta creme
      return coral(f === "up" ? 0.6 : 1.4);
    }, { nome: `pinca_${l}_dactilo`, rot: R(g ? -20 : -15, 0, 0), pivo: [s * 5, y0 + H, z0] });   // e5: colado à palma, aberto 20°
    // e5: o segmento de baixo da grande, girado 30° para a frente com a ponta subindo (o crescente da ficha); a faixa
    // turquesa só na beira de fora de trás, nos 4 u de baixo; o miolo creme na face de dentro
    if (g) C(`pinca_${l}`, [ladoX(x0, W), y0 - 5, z0 + 0.5], [W, 5, 4], (f, x, y, z) => {
      const fora = (f === "east" && s < 0) || (f === "west" && s > 0), dentro = (f === "east" && s > 0) || (f === "west" && s < 0);
      if (dentro || f === "down" || f === "north") return ["mlilas", 1.4 + (y0 - y) * 0.15, "liso"];
      if (fora && z > z0 + 3.5) return ["mteal", 1.2, "liso"];
      return coral(f === "up" ? 0.8 : 1.6 + (y0 - y) * 0.2 + (f === "south" ? 0.6 : 0));
    }, { nome: `pinca_${l}_crescente`, rot: R(30, 0, s * 15), pivo: [s * 5.5, y0, z0 + 2.5] });
    if (!g) // o dedo de baixo (fixo): sai da palma para a frente, embaixo
    C(`pinca_${l}`, [ladoX(x0 + 0.5, W - 1), y0, z0 - (g ? 3 : 2)], [W - 1, 1, g ? 3 : 2], (f, x, y, z) => (f === "up" ? ["mlilas", 1, "liso"] : z < z0 - (g ? 2 : 1) ? ["mlilas", 0.8, "liso"] : coral(1.8)), { nome: `pinca_${l}_polegar` });
  }
  return "pincas ok";
};
