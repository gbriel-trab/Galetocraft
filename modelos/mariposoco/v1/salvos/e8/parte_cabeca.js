// Mariposocó #018 v1 — CABEÇA, do zero pela ficha (grade 6,8 px/u). e5 (e1–e4: cabeça 9 × 7 lia caixote grande com
// "óculos pretos"; na ficha a cabeça tem 7 de largura contra 14–15 do colar):
// - 1 caixa 7 × 6 × 7 (y 26–32, z −5,5..1,5): rosto CREME, testa laranja (base da crista), MÁSCARA roxa de dominó em
//   y 28–31 que passa do olho e acaba em ponta atrás; olho PEQUENO (decisão do dono): 2 × 1 no lado (branco na frente,
//   lilás atrás) e 1 px de frente;
// - bico amarelo 2 × 2 × 3 logo abaixo da máscara; barbela vermelha de 2 lóbulos 4 × 4 NA GARGANTA (frente 1 u à
//   frente do rosto: regra barbela-na-garganta), na frente do colar;
// - crista LARANJA em CHAMA de 5 (nunca mais larga que a cabeça: crista larga = chapéu): plano de frente 5 × 4 + plano
//   de perfil 8 × 4 varrendo para a nuca em 3 pontas.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cabeca", "peito", [0, 26, -2]);
  G("barbela", "cabeca", [0, 27, -6]);
  G("crista", "cabeca", [0, 32, -2]);
  const tr = (a, b) => V.traco(a, b) * 0.6;
  const COR = {
    C: (a, b) => L("mcreme", 0.4 + tr(a, b)),
    O: (a, b) => L("mlaranja", 1 + tr(a, b)),
    M: (a, b) => L("mroxo", 1 + tr(a, b) * 0.6),
    K: () => L("mroxo", 2.6),            // contorno da máscara
    W: () => L("molho", 0), P: () => L("molho", 2),
  };
  // frente 7 × 6 (y 32 → 26): testa laranja, máscara com o olho de 1 px na quina, ponte creme no meio, as pontas de
  // baixo da máscara sobem para o meio
  const ROSTO = ["COOOOOC", "KMMMMMK", "WMMCMMW", "CMCCCMC", "CCCCCCC", "CCCCCCC"];
  // lado 7 (z −5,5 → 1,5) × 6: olho 2 × 1 (W na frente, P atrás) e a ponta da máscara correndo para trás
  const LADO = ["OOOOCCC", "MMMMMKC", "WPMMMMK", "MMMKCCC", "CCCCCCC", "CCCCCCC"];
  C("cabeca", [-3.5, 26, -5.5], [7, 6, 7], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(32 - y));
    if (f === "north") { const i = Math.floor(x + 3.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 5.5); const r = COR[LADO[j][k]](k, j);
      return r[0] === "mcreme" ? L("mcremeL", r[1]) : r; }
    if (f === "up") return z < -2 ? L("mlaranja", 1 + tr(x + 4, z + 6)) : L("mcreme", 0.6 + tr(x + 4, z + 6));
    if (f === "down") return L("mcreme", 2 + tr(x + 4, z + 6) * 1.4);
    return L("mcreme", 0.6 + j * 0.15 + tr(x + 4, j) * 1.4);
  }, { nome: "cabeca" });
  // bico: 2 × 2 × 3, ponta mais escura embaixo
  C("cabeca", [-1, 27, -8.5], [2, 2, 3], (f, x, y, z) => {
    if (f === "up") return L("mpata", 0.4);
    if (f === "down") return L("mpata", 2.6);
    if (f === "north") return L("mpata", y < 28 ? 2.2 : 0.8);
    return L("mpata", z < -7.5 && y < 28 ? 2.4 : y < 28 ? 1.4 : 0.4);
  }, { nome: "bico" });
  // barbela: 2 lóbulos 4 × 4 × 1 (z −6,5..−5,5), entalhe no meio embaixo
  // e8 (de frente lia caixa vermelha): 2 LÓBULOS — o vinco do meio escurece de cima a baixo e as 2 pontas de baixo
  // ficam separadas
  C("barbela", [-2, 23, -6.5], [4, 4, 1], (f, x, y) => {
    const ax = Math.abs(x), j = Math.floor(27 - y);
    if (j === 3 && ax < 1) return null;
    if (f === "up") return L("mverm", 1);
    if (f === "down") return L("mverm", 3);
    if (ax < 1) return L("mverm", j === 0 ? 1.4 : j === 1 ? 2 : 2.8);   // vinco entre os lóbulos
    return L("mverm", j === 0 ? 1.4 : j === 3 ? 2.2 : 0.6 + (f === "north" ? 0 : 0.6));
  }, { nome: "barbela" });
  // crista de frente (z −4,5): chama de 5, o meio mais alto
  // e6 (ficha em close: chama de 3 lóbulos, o do meio alto, os de lado de 2 px virando para fora, base na largura da
  // cabeça)
  // e7: os vãos de 1 px entre os lóbulos liam COROA (lição do Faíscocó): CHAMA inteira, ponta no meio, sem vão
  const CF = ["...O...", "..OYO..", ".OOYOO.", "OOOYOOO", ".OOOOO."];   // y 36,5 → 31,5
  C("crista", [-3.5, 31.5, -4.5], [7, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 3.5), j = Math.floor(36.5 - y), Ln = CF[j];
    if (!Ln || Ln[i] === "." || Ln[i] === undefined) return null;
    if (Ln[i] === "Y") return L("mlaranja", 0);
    const beira = !CF[j - 1] || CF[j - 1][i] === "." || CF[j - 1][i] === undefined;
    return L("mlaranja", beira ? 1.6 : 1 + j * 0.2);
  }, { nome: "crista_frente" });
  // crista de perfil (x 0, z −5..3): varre para a nuca em 3 pontas
  const CP = [".O......", ".OO.....", "OOOO.OO.", "OOOOOOOO", "OOOOOOOO"];   // y 36,5 → 31,5, k 0 = frente
  C("crista", [0, 31.5, -5], [0, 5, 8], (f, x, y, z) => {
    const k = Math.floor(z + 5), j = Math.floor(36.5 - y), Ln = CP[j];
    if (!Ln || Ln[k] !== "O") return null;
    const beira = !CP[j - 1] || CP[j - 1][k] !== "O";
    return L("mlaranja", beira ? 1.4 : 0.6 + j * 0.25 + (k % 3 === 2 ? 0.5 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
