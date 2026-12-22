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
  // e9: o V creme da frente saiu da pintura do tronco e virou o ESCUDO da juba (plano recortado na frente)
  C("corpo", [-5, 6, -6], [10, 14, 11], (f, x, y, z) => {
    if (f === "north") return am(1.2 + Math.abs(x) * 0.18 + (y < 9 ? 0.6 : 0) + V.traco(x + 5, y) * 0.5);
    if (f === "down") return am(2.6 + V.traco(x + 5, z + 6) * 0.8);
    if (f === "up") return cr(1.2 + V.traco(x + 5, z + 6) * 0.8);
    if (f === "south") return am(1.6 + (20 - y) * 0.04);
    return am(1.4 + (20 - y) * 0.06);
  }, { nome: "tronco", rot: R(4, 0, 0), pivo: [0, 8, 0] });
  // e9 (e1–e8: o colar 14 × 8 lia CAIXA de frente, de lado e de costas; na ficha é uma JUBA de penas em camadas que
  // abraça a cabeça): a caixa encolhe para 11 × 7 × 9 (só o volume, escondida) e a juba é feita de planos recortados —
  // ESCUDO na frente (do queixo, y 27, até a ponta no peito, y 13; lóbulos até |x| 9), MANTO de lado por cima do ombro
  // (rolado 30° como a capa, 1,6 u por fora dela, tufos para trás), MANTO de costas (beira de cima em tufos atrás da
  // cabeça) e os RUFOS das bochechas
  const esc = (a, y) => { const j = Math.floor(26 - y), r = Math.floor(j / 3), v = j - r * 3;
    const q = a + (r % 2) * 1.5, u = q - Math.floor(q / 3) * 3;
    if (v === 2) return u >= 0.5 && u < 2.5 ? 2 : 1.2;
    return u < 1 ? 1 : 0.3; };
  C("peito", [-5.5, 19, -5.5], [11, 7, 9], (f, x, y, z) => {
    if (f === "north" || f === "south") return cr(esc(x + 7, y) + 0.2);
    if (f === "up") return cr(0.4 + V.traco(x + 7, z + 6) * 0.8);
    if (f === "down") return cr(2 + V.traco(x + 7, z + 6) * 0.8);
    return ["mcremeL", Math.max(0, Math.min(4, esc(z + 6, y) + 0.2))];
  }, { nome: "colar" });
  // pena da juba: beira 1 tom mais escura; por dentro riscos em V (chevron que desce para o meio) a cada 3 px
  const pena = (M, i, j, a, ramp, base, risco = 1.1) => {
    const Ln = M[j]; if (!Ln || Ln[i] !== "X") return null;
    const fora = (ii, jj) => !M[jj] || M[jj][ii] !== "X";
    if (fora(i, j + 1)) return [ramp, base + 2, "liso"];
    const v = j + a * 0.7, w = v - Math.floor(v / 3) * 3;
    return [ramp, Math.max(0, Math.min(4, base + j * 0.1 + (w < 1 ? risco : 0) + V.traco(i, j) * 0.4)), "liso"];
  };
  // ESCUDO (frente, z −6,3): metade de |x| 0 a 9 por fileira, y 27 → 13
  const ESC = ["XXXX.....", "XXXXXX...", "XXXXXXX..", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXX.", "XXXXXXXX.",
    "XXXXXXXXX", "XXXXXXX..", "XXXXXX...", "XXXXXX...", "XXXXX....", "XXXX.....", "XXX......"];
  C("peito", [-9, 13, -6.3], [18, 14, 0], (f, x, y) => {
    const a = Math.floor(Math.abs(x)), j = Math.floor(27 - y);
    return pena(ESC, a, j, a, "mcreme", 0.2);
  }, { nome: "juba_frente" });
  // RUFOS das bochechas: sobem até y 29 dos 2 lados do rosto, girados 25° para abraçar a cabeça
  const RC = ["...XX", "..XXX", ".XXXX", "XXXXX", "XXXXX", "XXXXX", "X.XX.", "..X.."];   // y 29 → 22, a de |x| 3 para fora
  // MANTO de lado (YZ, y 28 → 18, k de z −6,5 para trás): lóbulos embaixo, tufos para trás
  // e9c: topo sobe atrás da cabeça (a ficha de perfil), 2 tufos para trás, lóbulos embaixo descendo para a frente
  const ML = [".......XXX....", "....XXXXXXXX..", "..XXXXXXXXXXXX", "XXXXXXXXXXXXX.", "XXXXXXXXXXXXXX",
    "XXXXXXXXXXXX..", "XXXXXXXXXXX...", "XXXXXXXXX.....", "XXXX.XXX......", ".XX...X......."];
  // MANTO de costas (XY, z 3,8, y 31 → 20, a de |x| 0 a 8): tufos em cima, lóbulos dos lados; embaixo o sino da capa
  // (a ficha de costas: a juba cobre a nuca até debaixo da crista → sobe a y 31)
  const MC = ["XXX.....", "XXXX....", "XXXXX.X.", "XXXXXXX.", "XXXXXXXX", "XXXXXXXX", "XXXXXXX.", "XXXXXXXX",
    "XXXXXXX.", "XXXXXX..", "XXXXX..."];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("peito", [s > 0 ? 3 : -8, 22, -6.2], [5, 8, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 3), j = Math.floor(29 - y), Ln = RC[j];
      if (!Ln || Ln[a] !== "X") return null;
      const beira = !RC[j + 1] || RC[j + 1][a] !== "X";
      return V.pl("mcreme", beira ? 2.4 : 0.4 + (a + j) % 3 * 0.3, a, j);
    }, { nome: `rufo_${l}`, rot: R(0, -s * 25, 0), pivo: [s * 3, 25, -6.2] });
    // e9c: de perfil a luz do lado (~0,5) virava os riscos em lama: lado quase liso, claro em cima, beira 1 tom
    C("peito", [s * 5.6, 18, -6.5], [0, 10, 14], (f, x, y, z) => {
      const k = Math.floor(z + 6.5), j = Math.floor(28 - y), Ln = ML[j];
      if (!Ln || Ln[k] !== "X") return null;
      const beira = !ML[j + 1] || ML[j + 1][k] !== "X" || (k < 13 && Ln[k + 1] !== "X");
      return ["mcreme", beira ? 1.6 : Math.max(0, j * 0.08 + V.traco(k, j) * 0.4), "liso"];
    }, { nome: `juba_lado_${l}`, rot: R(0, 0, s * 30), pivo: [s * 5.6, 27, 0] });
    C("peito", [s > 0 ? 0 : -8, 20, 3.8], [8, 11, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x)), j = Math.floor(31 - y);
      return pena(MC, a, j, a, "mcreme", 0.4);
    }, { nome: `juba_costas_${l}` });
  }
  return "corpo ok";
};
