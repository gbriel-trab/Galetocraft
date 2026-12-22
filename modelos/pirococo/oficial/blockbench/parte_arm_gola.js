// Pirococó #001 v120 — ARMADURA, peça 1: PEITORAL EM V (29/11, refeito pela receita do crítico a5).
// Medido na ficha (INVENTARIO.md, grade_*_armadura.png): 2 FOLHAS de prata com UMA amêndoa roxa cada, em V limpo da ponta
// de cima debaixo da ombreira (±5,9; y 42) até a ponta do V (0; y 32,8); de perfil a folha é a peça mais visível: saltada
// em z −8,5 embaixo e recuando para z −4 no ombro (giro de ~37°). Entre as folhas, acima do encontro (y 36,2), o decote
// creme (pintado no tronco).
// CRÍTICO a5 (3/10): a gola da v91 em 4 chapas recortadas viradas só 12° lia LAPELA de paletó no 3/4, GRAVATA no meio
// (coluna prata de 2 u) e FIAPOS de perfil (plano de quina). → cada folha = 1 LÂMINA SÓLIDA 3 × 1,5 (K.lamina) da raiz
// (±0,8; 34; −9) à ponta (±5,9; 42; −4,5), com a face larga a ~40° da frente (nunca de quina de frente, de perfil ou no
// 3/4); a PONTA do V = 1 cubo de prata girado 45° (losango) que esconde o cruzamento das 2 lâminas. Pintura: UMA amêndoa
// roxa por folha (meio da largura, fecha 1 px antes das pontas), brilho de 1 px na beira de dentro só na parte larga,
// prata clara na beira de dentro e escura na de fora; nada de coluna clara no meio.
window.PARTE_arm_gola = () => {
  const { C, tom } = PC, K = window.K;
  const G0 = window.GOLA || {};
  K.ossoArm("arm_gola", [0, 36, -8]);
  // (a6: com 3 u e a face a 40° a folha aparecia com ~2 u de frente = 2 RIPAS finas) → 4 u
  // (CRÍTICO a7, 3,5: a ±40° a folha de LÁ ficava de quina no 3/4 = vareta, a de cá régua — cabide; de perfil prancha com
  // ar embaixo) → face a 18°, ESPESSURA 3 (a frente fica onde estava: B e T 0,75 u para trás), as 2 faces compridas de
  // espessura (beira de dentro e de fora) pintadas prata clara | roxo | prata escura em t 0,25–0,8 (no 3/4 a folha de lá
  // mostra a beira com o roxo), pontas recortadas em amêndoa (t < 0,15 e > 0,85: 4 → 2 u)
  // (CRÍTICO a9: espessura 3 com roxo nas beiras = listras, viga = suspensório) → espessura 2, roxo só na frente
  // (CRÍTICO a11: o toco quadrado de 2 px nas pontas lia ponta de TÁBUA e punho; roxo em ~25 % = tábua com risco) →
  // CONTORNO DE FOLHA por transparência (|v| > 0,5·sen(πt)^0,6 some: 4 px no meio, 2 em t ≈ 0,1 e 0,9, 1 na ponta);
  // roxo nas 2 colunas do meio em t 0,2–0,8 (~45 % da face); prata clara 1 px na beira de dentro, escura na de fora
  const folha = (t, v, f, wz) => {
    const m = 0.5 * Math.pow(Math.sin(Math.PI * Math.max(0.02, Math.min(0.98, t))), 0.6);
    if (Math.abs(v) > m + 0.01) return null;
    if (f === "south") return ["pprata", 2.4];
    if (f === "up" || f === "down") return ["pprata", v > 0 ? 0.3 : 1.6];
    if (f !== "north") return ["pprata", 1.4];
    if (v > m - 0.25) return ["pprata", 0];
    if (v < -m + 0.25) return ["pprata", 2.2];
    return (t > 0.2 && t < 0.8) ? ["plilas", v > 0 ? 0.6 : 1.5] : ["pprata", 0.6];
  };
  const dentroRef = (q) => -Math.abs(q.x);
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d";
    const B = [s * (G0.bx ?? 0.8), G0.by ?? 34, G0.bz ?? -8.75], T = [s * (G0.tx ?? 5.9), G0.ty ?? 42, G0.tz ?? -4.25];
    const ang = (G0.ang ?? 18) * Math.PI / 180;
    K.lamina("arm_gola", `gola_${l}`, B, T, [s * Math.sin(ang), 0, -Math.cos(ang)], G0.w ?? 4, G0.d ?? 2, folha, dentroRef);
  }
  // PONTA do V: losango de prata (cubo girado 45° em z), vértice de baixo em (0; 32,8)
  const r = 3.2, cy = 32.8 + r * Math.SQRT1_2;   // (crítico a9: 3,2 — o topo vai a ~37,3 e fecha a janela/fivela)
  C("arm_gola", [-r / 2, cy - r / 2, -10], [r, r, 3.5],   // (crítico a7: fundo 3,5, encosta no peito — sem ar de perfil)
    (f, i, j, w, h) => tom("pprata", f === "north" ? (i + j <= 1 ? 0 : 0.8) : f === "south" ? 2.4 : 1.4),
    { nome: "gola_ponta", rot: [0, 0, 45], pivo: [0, cy, -9] });
  return Cube.all.length;
};
"ok";
