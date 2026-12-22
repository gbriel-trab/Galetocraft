// Mariposocó #018 v1 — CORPO, do zero pela ficha (grade 6,8 px/u, 38 u até a ponta das antenas):
// - tronco AMEIXA 10 × 14 × 11 (y 6–20): de frente a barriga ameixa entre as asas (|x| ≤ 4, y 7–14,5) e, em cima,
//   o V creme do colar descendo até a ponta em y 14,5;
// - COLAR creme 12 × 8 × 11 (y 18–26) em volta do pescoço: de frente vai a |x| 8,5 com tufos que caem para fora
//   (y 20–25), de costas desce em V até y 20 — os tufos são PLANOS recortados (ponta de silhueta = plano).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 0; PC.OFF = {};
  G("mariposoco", null, [0, 0, 0]);
  G("corpo", "mariposoco", [0, 9, 0]);
  G("peito", "corpo", [0, 18, -2]);
  const cl = (t) => Math.max(0, Math.min(4, t));
  const am = (t) => ["mameixa", cl(t)], cr = (t) => ["mcreme", cl(t)];
  // V do colar na frente do tronco: creme acima da linha y = 14,5 + 0,85·|x|
  const vee = (x, y) => y > 14.5 + Math.abs(x) * 0.85;
  C("corpo", [-5, 6, -6], [10, 14, 11], (f, x, y, z) => {
    if (f === "north") {
      if (vee(x, y)) { const b = y - (14.5 + Math.abs(x) * 0.85); return b < 1 ? cr(3) : cr(1 + (Math.floor(x + 5) % 2) * 0.6); }
      return am(1.2 + Math.abs(x) * 0.18 + (y < 9 ? 0.6 : 0));
    }
    if (f === "down") return am(3);
    if (f === "up") return cr(1.6);
    if (f === "south") return am(1.6 + (20 - y) * 0.04);
    return am(1.4 + (20 - y) * 0.06);
  }, { nome: "tronco", rot: R(4, 0, 0), pivo: [0, 8, 0] });
  // colar: creme com penas em escama (fileiras de 3 px com a beira de baixo mais escura)
  const esc = (a, y) => { const j = Math.floor(26 - y), k = Math.floor(a + (Math.floor(j / 3) % 2) * 1.5);
    return j % 3 === 2 ? 1.6 : (k % 3 === 0 ? 0.2 : 0.6); };   // e4: creme 0,5 tom mais claro (o render deixava bege)
  C("peito", [-6, 18, -7], [12, 8, 11], (f, x, y, z) => {
    if (f === "north") return cr(esc(x + 6, y) + (y < 19 ? 0.4 : 0));
    if (f === "south") return cr(esc(x + 6, y) + 0.3);
    if (f === "up") return cr(0.4);
    if (f === "down") return cr(2.4);
    return ["mcremeL", Math.max(0, Math.min(4, esc(z + 7, y) + 0.2))];   // e3: lado na rampa clara
  }, { nome: "colar" });
  // TUFOS do colar (planos de frente, z −7,05): saem dos lados do colar até |x| 8,5 e caem em 2 pontas
  const TUFO = ["XXX..", "XXXX.", "XXXXX", ".XXXX", "..XXX", "...XX", "....X"];   // y 25 → 19, a de |x| 5,5 para fora
  for (const s of [-1, 1]) {
    C("peito", [s > 0 ? 5.5 : -10.5, 18, -7.05], [5, 7, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 5.5), j = Math.floor(25 - y), Ln = TUFO[j];
      if (!Ln || Ln[a] !== "X") return null;
      const beira = !TUFO[j + 1] || TUFO[j + 1][a] !== "X";
      return V.pl("mcreme", beira ? 2.6 : 0.8 + j * 0.15, a, j);
    }, { nome: `colar_tufo_${s < 0 ? "d" : "e"}`, rot: R(0, -s * 20, 0), pivo: [s * 5.5, 22, -7.05] });
  }
  // (o V creme de costas é pintado no alto do sino das asas fechadas: parte_asas.js)
  return "corpo ok";
};
