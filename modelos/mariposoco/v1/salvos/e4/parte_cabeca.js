// Mariposocó #018 v1 — CABEÇA, do zero pela ficha (grade 6,8 px/u):
// - 1 caixa 9 × 7 × 8 (y 26–33, z −5..3): rosto CREME, topo laranja, MÁSCARA roxa de dominó em y 29–31 que passa
//   do olho e acaba em ponta atrás; olho PEQUENO (decisão do dono): 2 × 1 no lado (branco na frente, lilás atrás) e
//   1 px de frente;
// - bico amarelo 2 × 2 × 3 logo abaixo da máscara; barbela vermelha de 2 lóbulos NA GARGANTA (frente 1 u à frente do
//   rosto: regra barbela-na-garganta);
// - crista LARANJA pequena: plano de frente 9 × 4 (chama do meio até y 35,5, tufos de lado) + plano de perfil 10 × 4
//   varrendo para a nuca em 3 pontas (y 32–36).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cabeca", "peito", [0, 26, -1]);
  G("barbela", "cabeca", [0, 28, -5.5]);
  G("crista", "cabeca", [0, 33, -1]);
  const tr = (a, b) => V.traco(a, b) * 0.6;
  const COR = {
    C: (a, b) => L("mcreme", 0.6 + tr(a, b)),
    O: (a, b) => L("mlaranja", 1 + tr(a, b)),
    M: (a, b) => L("mroxo", 1.2 + tr(a, b) * 0.6),   // e3: a máscara lia óculos pretos
    K: () => L("mroxo", 2.8),            // contorno da máscara
    W: () => L("molho", 0), P: () => L("molho", 2),
  };
  // frente 9 × 7 (y 33 → 26)
  const ROSTO = ["OOOOOOOOO", "COOOOOOOC", "KMMMMMMMK", "MWMMCMMWM", "CKMCCCMKC", "CCCCCCCCC", "CCCCCCCCC"];
  // lado 8 × 7 (z −5 → 3): máscara com o olho 2 × 1 (W na frente, P atrás) e a ponta da máscara correndo para trás
  const LADO = ["OOOOOOOO", "COOOOOOO", "KMMMMKCC", "MWPMMMKC", "CMMMKCCC", "CCCCCCCC", "CCCCCCCC"];
  C("cabeca", [-4.5, 26, -5], [9, 7, 8], (f, x, y, z) => {
    const j = Math.min(6, Math.floor(33 - y));
    if (f === "north") { const i = Math.floor(x + 4.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 5); const r = COR[LADO[j][k]](k, j);
      return r[0] === "mcreme" ? L("mcremeL", r[1]) : r; }
    if (f === "up") return z < -1 ? L("mlaranja", 1 + tr(x + 5, z + 5)) : L("mcreme", 1 + tr(x + 5, z + 5));
    if (f === "down") return L("mcreme", 2.4);
    return L("mcreme", 1 + j * 0.1 + tr(x + 5, j));
  }, { nome: "cabeca" });
  // bico: 2 × 2 × 3, gancho escuro embaixo na ponta
  C("cabeca", [-1, 27.5, -8], [2, 2, 3], (f, x, y, z) => {
    if (f === "up") return L("mpata", 0.6);
    if (f === "down") return L("mpata", 2.6);
    if (f === "north") return L("mpata", y < 28.5 ? 2.4 : 1);
    return L("mpata", z < -7 && y < 28.5 ? 2.6 : y < 28.5 ? 1.6 : 0.6);
  }, { nome: "bico" });
  // barbela: 2 lóbulos (4 × 3 × 1, z −6..−5), entalhe no meio embaixo
  C("barbela", [-2, 25, -6], [4, 3, 1], (f, x, y) => {
    const ax = Math.abs(x), j = Math.floor(28 - y);
    if (j === 2 && ax < 1) return null;
    if (f === "up") return L("mverm", 1);
    if (f === "down") return L("mverm", 3);
    return L("mverm", (j === 0 ? 1.4 : j === 2 ? 2 : 1) + (ax > 1.5 ? 0.4 : 0) - (f === "north" && j === 1 && ax < 1.5 ? 0.6 : 0));
  }, { nome: "barbela" });
  // crista de frente (z −4,6, em cima da testa): chama do meio + tufos de lado
  const CF = ["....O....", "...OYO...", "..OOYOO..", ".OOOOOOO."];   // e2: sem pontas soltas de 1 px (liam coroa)   // y 36 → 33 (Y = miolo amarelo-laranja)
  C("crista", [-4.5, 32.5, -4.6], [9, 4, 0], (f, x, y) => {
    const i = Math.floor(x + 4.5), j = Math.floor(36.5 - y), Ln = CF[j];
    if (!Ln || Ln[i] === "." || Ln[i] === undefined) return null;
    if (Ln[i] === "Y") return L("mlaranja", 0);
    const beira = !CF[j - 1] || CF[j - 1][i] === "." || CF[j - 1][i] === undefined;
    return L("mlaranja", beira ? 1.6 : 1 + j * 0.2);
  }, { nome: "crista_frente" });
  // crista de perfil (x 0, z −5..5): varre para a nuca em 3 pontas
  const CP = [".OO.......", "OOOO.OO...", "OOOOOOOOO.", "OOOOOOOOOO"];   // y 36 → 33, k 0 = frente
  C("crista", [0, 32.5, -5], [0, 4, 10], (f, x, y, z) => {
    const k = Math.floor(z + 5), j = Math.floor(36.5 - y), Ln = CP[j];
    if (!Ln || Ln[k] !== "O") return null;
    const beira = !CP[j - 1] || CP[j - 1][k] !== "O";
    return L("mlaranja", beira ? 1.8 : 0.8 + j * 0.25 + (k % 3 === 2 ? 0.5 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
