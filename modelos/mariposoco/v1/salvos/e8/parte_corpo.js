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
    // e8b (régua: faces de cima e de baixo chapadas): traço de matéria de 2 tons vizinhos
    if (f === "down") return am(2.6 + V.traco(x + 5, z + 6) * 0.8);
    if (f === "up") return cr(1.2 + V.traco(x + 5, z + 6) * 0.8);
    if (f === "south") return am(1.6 + (20 - y) * 0.04);
    return am(1.4 + (20 - y) * 0.06);
  }, { nome: "tronco", rot: R(4, 0, 0), pivo: [0, 8, 0] });
  // colar: creme com penas em escama (fileiras de 3 px com a beira de baixo mais escura)
  // e8 (de lado as fileiras retas liam ATADURA): ESCAMAS de penas 3 × 3 alternadas, a beira de baixo em U escura
  const esc = (a, y) => { const j = Math.floor(26 - y), r = Math.floor(j / 3), v = j - r * 3;
    const q = a + (r % 2) * 1.5, u = q - Math.floor(q / 3) * 3;
    if (v === 2) return u >= 0.5 && u < 2.5 ? 2 : 1.2;
    return u < 1 ? 1 : 0.3; };
  // e5: 14 de largura (a ficha 14–15, a cabeça 7), frente em z −6 (rente ao tronco; a barbela fica na frente dele)
  C("peito", [-7, 18, -6], [14, 8, 10], (f, x, y, z) => {
    if (f === "north") return cr(esc(x + 7, y) + (y < 19 ? 0.4 : 0));
    if (f === "south") return cr(esc(x + 7, y) * 1.4 + 0.2);   // e7: escamas mais marcadas nas costas (lia placa lisa)
    if (f === "up") return cr(0.2 + V.traco(x + 7, z + 6) * 0.8 + (Math.abs(x) > 5.5 ? 0.6 : 0));
    if (f === "down") return cr(2 + V.traco(x + 7, z + 6) * 0.8);
    return ["mcremeL", Math.max(0, Math.min(4, esc(z + 6, y) + 0.2))];   // e3: lado na rampa clara
  }, { nome: "colar" });
  // TUFOS do colar (planos de frente, z −7,05): saem dos lados do colar até |x| 8,5 e caem em 2 pontas
  const TUFO = ["XXX..", "XXXX.", "XXXXX", ".XXXX", "..XXX", "...XX", "....X"];   // y 25 → 19, a de |x| 5,5 para fora
  for (const s of [-1, 1]) {
    C("peito", [s > 0 ? 6.5 : -11.5, 18, -6.05], [5, 7, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 6.5), j = Math.floor(25 - y), Ln = TUFO[j];
      if (!Ln || Ln[a] !== "X") return null;
      const beira = !TUFO[j + 1] || TUFO[j + 1][a] !== "X";
      return V.pl("mcreme", beira ? 2.6 : 0.8 + j * 0.15, a, j);
    }, { nome: `colar_tufo_${s < 0 ? "d" : "e"}`, rot: R(0, -s * 20, 0), pivo: [s * 6.5, 22, -6.05] });
  }
  // (o V creme de costas é pintado no alto do sino das asas fechadas: parte_asas.js)
  // e6 (o colar lia CAIXA de frente e de lado; a ficha é um rufo de penas em camadas): planos recortados que quebram
  // o contorno — RUFO de cima dos 2 lados da cabeça (sobe até y 29 em volta do rosto, pontas para cima e para fora,
  // girado 25° para abraçar a cabeça) e RUFO de lado pendurado por cima do ombro da asa (4 pontas para baixo)
  const RC = ["...XX", "..XXX", ".XXXX", "XXXXX", "XXXXX", "XXXXX", "X.XX.", "..X.."];   // y 29 → 22, a de |x| 3 para fora
  const RL = ["XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "X.XX.XX.X", "..X..X..."];   // y 19 → 15, k de z −5 para trás
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("peito", [s > 0 ? 3 : -8, 22, -6.2], [5, 8, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 3), j = Math.floor(29 - y), Ln = RC[j];
      if (!Ln || Ln[a] !== "X") return null;
      const beira = !RC[j + 1] || RC[j + 1][a] !== "X";
      return V.pl("mcreme", beira ? 2.4 : 0.4 + (a + j) % 3 * 0.3, a, j);
    }, { nome: `rufo_${l}`, rot: R(0, -s * 25, 0), pivo: [s * 3, 25, -6.2] });
    C("peito", [s * 7.05, 15, -5], [0, 5, 9], (f, x, y, z) => {
      const k = Math.floor(z + 5), j = Math.floor(20 - y), Ln = RL[j];
      if (!Ln || Ln[k] !== "X") return null;
      const beira = !RL[j + 1] || RL[j + 1][k] !== "X";
      return ["mcremeL", beira ? 2.4 : 0.6 + (k % 3 === 1 ? 0.6 : 0), "liso"];
    }, { nome: `rufo_lado_${l}`, rot: R(0, 0, s * 15), pivo: [s * 7.05, 19, 0] });
  }
  return "corpo ok";
};
