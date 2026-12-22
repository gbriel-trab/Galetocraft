// Mariposocó #018 v1 — ANTENAS PLUMOSAS (quadro de detalhe da ficha): 2 plumas creme que saem do alto da cabeça
// (|x| 1,5, y 33), sobem em arco até y ≈ 38,5 e caem para fora com a ponta enrolada em (|x| ≈ 12, y ≈ 31,5); de
// perfil varrem para TRÁS. Cada pluma é 1 PLANO 17 × 9 girado 45° no rumo (fora e para trás): de frente lê a 71 %
// (ponta em |x| ≈ 12), de perfil a 71 % (ponta ≈ 12 u atrás). Desenho: raque bege de 1 px no meio de uma faixa de
// barbas creme (2 px por cima, 1 px por baixo) com a beira em PENTE (1 coluna sim, 1 não).
window.PARTE_antenas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r === "mcreme" ? "mcremeL" : r, Math.max(0, Math.min(4, t)), "liso"];   // e3: rampa clara (as plumas ficam de lado para a luz)
  const P = [[0, 31.5], [3, 34], [7, 35.5], [11, 35.2], [14, 33.5], [16.5, 30.5]];   // e5: a cabeça desceu 1 u
  const yc = (a) => { for (let i = 1; i < P.length; i++) if (a <= P[i][0]) { const [a0, v0] = P[i - 1], [a1, v1] = P[i];
    return v0 + (v1 - v0) * (a - a0) / (a1 - a0); } return P[P.length - 1][1]; };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`antena_${l}`, "cabeca", [s * 1.5, 32, -2], R(0, -s * 45, 0));
    C(`antena_${l}`, [s > 0 ? 1.5 : -18.5, 28, -2], [17, 11, 0], (f, x, y) => {
      const a = Math.abs(x) - 1.5, c = yc(a), d = y - c, col = Math.floor(a);
      // e2 (e1 lia espinha de peixe): pluma FOFA — barbas de cima 2 px cheias + franja, de baixo 1 px + franja; afina na
      // ponta (os últimos 3 u só a raque e 1 px de barba)
      const fino = a > 14;
      if (d >= -0.5 && d < 0.5) return L("mcreme", 2.6);                                   // raque
      if (d >= 0.5 && d < (fino ? 1.5 : 2.5)) return L("mcreme", d < 1.5 ? 0.6 : 1);        // barbas de cima
      if (!fino && d >= 2.5 && d < 3.5) return col % 2 === 0 ? L("mcreme", 1.8) : null;    // franja de cima
      if (d >= -1.5 && d < -0.5) return L("mcreme", 1.6);                                  // barbas de baixo
      if (!fino && d >= -2.5 && d < -1.5) return col % 2 === 1 ? L("mcreme", 2.4) : null; // franja de baixo
      return null;
    }, { nome: `antena_${l}` });
  }
  return "antenas ok";
};
