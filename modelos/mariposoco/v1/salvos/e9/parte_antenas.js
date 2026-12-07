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
      // e9 (e8 de frente lia PENTE seco: barbas de 1–2 px com franja alternada): PLUMA CHEIA como na ficha — corpo de
      // barbas 3 px por cima e 2 por baixo (afina na raiz e na ponta), riscos de barba em diagonal 1 tom abaixo e só a
      // beira de fora recortada
      const meio = Math.min(1, a / 3, (16.5 - a) / 3.5);            // 0 na raiz e na ponta, 1 no meio
      const cima = 1 + 2.2 * meio, baixo = 0.8 + 1.4 * meio;
      if (d >= -0.5 && d < 0.5) return L("mcreme", 2.2);                                   // raque
      if (d >= 0.5 && d < 0.5 + cima) {
        const borda = d >= cima - 0.5;
        if (borda && col % 2 === 1) return null;                                          // beira recortada
        return L("mcreme", (Math.floor(col + d) % 3 === 0 ? 1.4 : 0.3) + (borda ? 0.6 : 0));
      }
      if (d < -0.5 && d >= -0.5 - baixo) {
        const borda = d < -baixo + 0.5;
        if (borda && col % 2 === 0) return null;
        return L("mcreme", (Math.floor(col - d) % 3 === 0 ? 1.8 : 0.8) + (borda ? 0.6 : 0));
      }
      return null;
    }, { nome: `antena_${l}` });
  }
  return "antenas ok";
};
