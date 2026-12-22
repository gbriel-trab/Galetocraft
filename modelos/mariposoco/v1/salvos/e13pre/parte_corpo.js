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
  // e10: as 3 vistas da ficha amostradas a 1 u (38 u de altura; coluna = x + 15; de perfil a coluna = −z + 15, frente
  // para a direita). P ameixa · p ameixa clara · M sombra · K quase preto · C creme · c creme sombra · O laranja ·
  // Y amarelo · R vinho · G folha
  const MF = { 22: "        KcCCCCCCCCCCCCcK       ", 21: "        PKCCCcCCCCCCCCCP       ", 20: "       pPKKKcCCCCCCcKKKPP      ",
    19: "      MMPPKKCCCCCCcCKKPPPP     ", 18: "     MPPPPPKCCCCCcCCKPPPPPP    ", 17: "    PPPPPPPKCCcCCcCCPPPPPPP    ",
    16: "   PPPPPPPPKKCCccCCKPPPPPPPP   ", 15: "   PPPMMPPCKKKCCCCKKCCPPPPPP   ", 14: "  PPPPpMMCCKPKCCCCKKKCCPPpPPP  ",
    13: "  PPCCCCCCCPPPKCCKKKRCCCCCCpp  ", 12: "  CCCCCCCCROPPPKKPPRORCCCCCCC  ", 11: " CCCCCCCRROOPKPKKPKOOORRCCCCCC ",
    10: " CCKKRRRRGOOOKKKPKKOOGGRPRRKCC ", 9: " CKKOOOOGGOOOKKKKKKOOOGGOORKKC ",
    8: "    OOOGGOOOKKKKKKKKOOGGGOOO   ", 7: "    OOOGOOO  KKKKKK  OOOGOOR   " };
  const MC = { 23: "        ccCCKCCCCCCKcCCK       ", 22: "        KKKKKKCCCCKKKKK        ", 21: "        PPPPPPKCCKPPPPPP       ",
    20: "       pMPPPPPKKKKPPPPPpp      ", 19: "      ppPPPPPPPKKPPPPPPPP      ", 18: "     PPPPPPPPPPPPPPPPPPPPP     ",
    17: "     PPPPPPPPPPPPPPPPPPPPPP    ", 16: "    PPPPPPPPPPPPPPPPPPPPPPP    ", 15: "    PPPPPPPPPPPPPPPPPPPPPPPP   ",
    14: "   pPpPPPPPPPPPPPPPPPPPPPPPP   ", 13: "   ppppPPPPPPPPPPPPPPPPPPPPC   ", 12: "   CCCCCPPPPPPPPPPPPPPPPCCCC   ",
    11: "   CCCCCCMMMPPPPPPPPPPPCCCCC   ", 10: "   CCCKCCCCCPPPPPMPCCCCCCCCC   ", 9: "     RRCCCCCCppMppCCCCCCRPK    ",
    8: "     RORCCCCCCpppCCCCCCROR     ", 7: "     OOORRRRCCCCCCCRRRROOO     " };
  const MP = { 23: "            PPPPPPKKKKCCCCCC   ", 22: "          pPPPPPPPPPKKCCCCCCC  ", 21: "         pPPPPPPPPPPPPKCCCcCC  ",
    20: "        PPPPPPPPPPPPPPPcCCccC  ", 19: "       PPPPPPPPPPPPPPPPCccCcc  ", 18: "      PPPPPPPPPPPPPPPPPCCCccc  ",
    17: "      PPPPPPPPPPPPPPPPPCCCCC   ", 16: "     CCPPPPPPPPPPPPPPCKcKCCC   ", 15: "     CPPPPPPPPPPPPPPCCKKKKC    ",
    14: "    CPPPPPPPPPPPPPPCCKKPPKc    ", 13: "    CPPPPPPPPPPCCCCCCRPPPK     ", 12: "   CCPPPCCPPPCCCCCCCROPPPK     ",
    11: "   CCCCCCCCCCCCCCCRROKPKK      ", 10: "  cCCCCCCCCCCCRRRROOOKKKK      ", 9: "  ccCCKKPPPRRROGGOOOKKKK       ",
    8: "  cPKP  PPROOOGGGOOOKKK        ", 7: "  PPK  PPOOOOGGGOOOKKK         " };
  // (no perfil o ocelo amostrado foi trocado por ameixa: ele é pintado pela amêndoa, mais limpa)
  const CL = { P: ["mameixa", 3], p: ["mameixa", 2], M: ["mameixa", 4], K: ["mroxo", 3], C: ["mcreme", 0.6], c: ["mcreme", 2.2],
    O: ["mlaranja", 2], Y: ["vluz", 1.6], R: ["mvinho", 1.6], G: ["mfolha", 2] };
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const PROJ = (M, u, y, lado) => {
    const yy = Math.round(y - 0.5), Ln = M[yy] || M[yy + 1] || M[yy - 1], ch = Ln ? Ln[Math.floor(u) + 15] : " ";
    const q = CL[ch] || CL.P, tr = V.traco(Math.floor(u + 20), yy) * 0.45;
    const t = q[1] + (q[0] === "mameixa" ? tr - (y > 15 ? 0.4 : 0) : 0) + (q[0] === "mameixa" || q[0] === "mcreme" ? lado : 0);
    // e11 (régua: salto de luz 34 — as costas do tronco com ameixa e creme CHAPADOS, só mudando na divisa entre eles):
    // ameixa e creme em traços de 2 tons vizinhos (V.mix), meio tom mais claro
    if (q[0] === "mameixa" || q[0] === "mcreme")
      return [q[0], V.mix(Math.max(0, Math.min(4, t - (q[0] === "mameixa" ? 0.5 : 0))), Math.floor(u + 20), yy), "liso"];
    return L(q[0], t);
  };
  Object.assign(V, { MF, MC, MP, PROJ });
  const cl = (t) => Math.max(0, Math.min(4, t));
  const am = (t) => ["mameixa", cl(t)], cr = (t) => ["mcreme", cl(t)];
  // V do colar na frente do tronco: creme acima da linha y = 14,5 + 0,85·|x|
  const vee = (x, y) => y > 14.5 + Math.abs(x) * 0.85;
  // e9: o V creme da frente saiu da pintura do tronco e virou o ESCUDO da juba (plano recortado na frente)
  // e10 (crítico 1): o TRONCO é o peito escuro debaixo da juba (a ficha de frente: K quase preto em |x| ≤ 4 de y 6 a 15;
  // de perfil a frente do peito fica em z ≈ −9, 2 u à frente da capa); a capa (asas fechadas) faz o ovo por fora
  const pe = (t) => ["mroxo", cl(t)];
  // e10b: TRONCO LARGO (o ovo da capa por dentro): 18 × 13 × 19 (|x| ≤ 9, y 7–20, z −9..10) pintado pela ficha
  // projetada — de frente ameixa dos lados, peito escuro no meio, debrum creme; de costas o sino ameixa com o V
  // e12 (ficha de perfil em ortográfica: a frente de baixo do peito RECUA — 1,5 u atrás da juba em y 14, 4,5 u em
  // y 8; a frente reta em z −9 até y 7 lia caixote/barraca): frente em z −7
  C("corpo", [-9, 7, -7], [18, 13, 17], (f, x, y, z) => {
    if (f === "north") return V.PROJ(V.MF, x, y, 0);
    if (f === "south") return V.PROJ(V.MC, -x, y, 0);
    if (f === "up") return am(1.8 + V.traco(x + 9, z + 9) * 0.6);
    if (f === "down") return am(4);
    return V.PROJ(V.MP, -z, y, -0.8);
  }, { nome: "tronco" });
  // e9 (e1–e8: o colar 14 × 8 lia CAIXA de frente, de lado e de costas; na ficha é uma JUBA de penas em camadas que
  // abraça a cabeça): a caixa encolhe para 11 × 7 × 9 (só o volume, escondida) e a juba é feita de planos recortados —
  // ESCUDO na frente (do queixo, y 27, até a ponta no peito, y 13; lóbulos até |x| 9), MANTO de lado por cima do ombro
  // (rolado 30° como a capa, 1,6 u por fora dela, tufos para trás), MANTO de costas (beira de cima em tufos atrás da
  // cabeça) e os RUFOS das bochechas
  const esc = (a, y) => { const j = Math.floor(26 - y), r = Math.floor(j / 3), v = j - r * 3;
    const q = a + (r % 2) * 1.5, u = q - Math.floor(q / 3) * 3;
    if (v === 2) return u >= 0.5 && u < 2.5 ? 2 : 1.2;
    return u < 1 ? 1 : 0.3; };
  // e10 (crítico 1: juba = CAIXA 13 × 7 × 10 em y 19–26 com tufos de 4 tons, planos só no contorno; a ficha de perfil:
  // o creme vai de z −12 a z 0 em y 24–27)
  // e12: a frente da caixa em z −9 (atrás da barbela; a cabeça veio 3,5 u para a frente) — em y 23–26 ela é a
  // garganta creme em volta da barbela, embaixo fica atrás do escudo
  C("peito", [-6.5, 19, -9], [13, 7, 9], (f, x, y, z) => {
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
  // e10: o V da frente pela ficha amostrada (±6 y 26, ±8 y 23–24, ±6 y 21–22, ±4 y 18–20, ±3 y 16–17, ±2 y 14–15,
  // ponta ±1 em y 13), plano 0,3 à frente da juba e 1,3 à frente do peito
  // e12: o escudo começa em y 23 (de y 23 a 27 ele tampava a barbela; ali o creme é a garganta da caixa e os rufos) e
  // DEITA 15° para trás embaixo (ficha de perfil: a frente da juba recua 2,5 u de y 23 a y 13)
  const ESC = ["XXXXXXXX.", "XXXXXXX..", "XXXXXX...", "XXXXX....", "XXXX.....", "XXXX.....", "XXX......",
    "XXX......", "XX.......", "X........"];
  C("peito", [-9, 13, -10.3], [18, 10, 0], (f, x, y) => {
    const a = Math.floor(Math.abs(x)), j = Math.floor(23 - y);
    return pena(ESC, a, j, a, "mcreme", 0.2);
  }, { nome: "juba_frente", rot: R(-15, 0, 0), pivo: [0, 23, -10.3] });
  // RUFOS das bochechas: sobem até y 29 dos 2 lados do rosto, girados 25° para abraçar a cabeça
  // e12 (ficha de frente medida: em y 28 só a cabeça, ±3,6; y 26 ±5,7; y 24 ±8,6 — os rufos subiam a y 29 em |x| 6–8):
  // y 27 → 20, mais largos em y 23–25
  const RC = ["XX...", "XXX..", "XXXXX", "XXXXX", "XXXX.", "XXX..", "X.X.."];
  // MANTO de lado (YZ, y 28 → 18, k de z −6,5 para trás): lóbulos embaixo, tufos para trás
  // e9c: topo sobe atrás da cabeça (a ficha de perfil), 2 tufos para trás, lóbulos embaixo descendo para a frente
  // MANTO de costas (XY, z 3,8, y 31 → 20, a de |x| 0 a 8): tufos em cima, lóbulos dos lados; embaixo o sino da capa
  // (a ficha de costas: a juba cobre a nuca até debaixo da crista → sobe a y 31)
  // e12: 13 fileiras (j 0 na nuca), meia largura a de 0 a 9: ±6 atrás da cabeça, ±9 nos ombros, 3 tufos de lado
  // (a 4–5, 6–7, 8–9 acabando em j 9, 10, 11 — a beira sobe para fora) e a ponta do V (a 0–1) em j 12
  const JC = ["XXXXXXX...", "XXXXXXXX..", "XXXXXXXXX.", "XXXXXXXXXX", "XXXXXXXXXX", "XXXXXXXXXX", "XXXXXXXXXX",
    "XXXXXXXXXX", "XXXXXXXXXX", "XXXXXXXX.X", "XXXXXX.XX.", "XXXX.XX...", "XX........"];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("peito", [s > 0 ? 3 : -8, 20, -8.7], [5, 7, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 3), j = Math.floor(27 - y), Ln = RC[j];
      if (!Ln || Ln[a] !== "X") return null;
      const beira = !RC[j + 1] || RC[j + 1][a] !== "X";
      return V.pl("mcreme", beira ? 2.4 : 0.4 + (a + j) % 3 * 0.3, a, j);
    }, { nome: `rufo_${l}`, rot: R(0, -s * 25, 0), pivo: [s * 3, 24, -8.7] });
    // e9c: de perfil a luz do lado (~0,5) virava os riscos em lama: lado quase liso, claro em cima, beira 1 tom
    // e10 (crítico 1): sem o manto de lado (juba_lado) — o lado é a caixa da juba
    // e10 (crítico 1: 3 tufos na nuca; a ficha de costas: creme até y 23 com a ponta do V em y 21–22): plano 8 × 8 por
    // lado deitado 47,5° da nuca (y 27, z 0,3) sobre o alto da capa (y ≈ 21,6, z ≈ 6)
    // e12 (de costas lia ABAJUR/MESA: a beira de baixo reta em y 22 em cima da linha reta do alto ameixa ±10; ficha de
    // costas a 1 u: creme ±7–8 em y 23–26, beira em ondas, ponta do V em y 20,5 por CIMA do ameixa): 10 × 13 por lado
    // a 52,5° da nuca (y 27, z −0,5) até z ≈ 9,8 em y 19,3 — passa POR FORA das costas da asa (z 9) e cobre a linha
    // de cima do ameixa; beira em 3 tufos de cada lado e a ponta do V no meio
    // e12c: a face do plano é a "north"; deitado −52,5° ela olha para BAIXO e a luz (do Blockbench e do jogo) a
    // escurecia — de costas lia faixa marrom. O plano sobe da nuca (y 27 → 40) e gira +127,5°: cai no mesmo lugar com
    // a face olhando para cima e para trás
    C("peito", [s > 0 ? 0 : -10, 27, -0.5], [10, 13, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x)), j = Math.floor(y - 27);
      return pena(JC, a, j, a, "mcreme", 0.4);
    }, { nome: `juba_costas_${l}`, rot: R(127.5, 0, 0), pivo: [0, 27, -0.5] });
  }
  return "corpo ok";
};
