// Pirococó #001 v120 — ARMADURA, peça 1, VARIANTE B: PEITORAL EM CHAPA COLADA E PINTADA (29/11).
// CRÍTICO a12 (peitoral 3,5 depois de 6 rodadas em lâminas sólidas, cada uma lendo outra coisa: ripa, cabide,
// suspensório, viga, tábua, punho / braço cruzado): "ajustar a lâmina chegou ao teto" → como o Snorlax (§5.1) e o
// Estudo 13 (armadura lida pelo contorno, o desenho é pintura): 1 CHAPA de 1 u COLADA na frente do peito (só as faces
// largas: sem espessura, sem serrinha de perfil), levemente deitada para acompanhar o peito (frente do peito em z −7 em
// y 32 e −6 em y 40), com o V desenhado PIXEL A PIXEL pela ficha a 1 px/u; a ponta do V é pintura (sem o losango).
// Cada folha: 4 px de largura no meio, afinando até a ponta; roxo enchendo, 1 px de prata clara na beira de dentro e
// 1 px escura na de fora; uma crista de prata de 1 px no meio descendo até a ponta. O decote creme entre as folhas é a
// pintura do tronco (a chapa é transparente ali). As pontas de cima entram debaixo da beira de dentro da ombreira.
// A variante A (lâminas sólidas) está em parte_arm_gola.js. Montar a B com window.CRUZ_Z = −6,8 ANTES do RECARREGAR (a cruz do
// peito recua para a chapa ficar na frente).
window.PARTE_arm_gola_b = () => {
  const { G } = PC, K = window.K;
  // linhas = y do mundo (floor); colunas = |x| (0 = coluna do meio); L = prata clara, S = prata, D = prata escura,
  // P = roxo, p = roxo claro (brilho de cima), . = transparente
  const V = {
    39: "..LpPD.",
    38: ".LpPPD.",
    37: ".LpPD..",
    36: "SLPPD..",
    35: "SPPD...",
    34: "SPD....",
    33: "SD.....",
    32: "D......",
  };
  const COR = { L: ["pprata", 0], S: ["pprata", 0.6], D: ["plilas", 3.6], P: ["plilas", 1.4], p: ["plilas", 0.6] };   // (b1: D em prata 2,2 saía lilás claro — a ponta lia "T"; o contorno da ficha é escuro)
  const forma = (X, Y, Z, f, lx, ly) => {
    const l = V[Math.floor(ly)], ch = l && l[Math.round(Math.abs(lx))];
    if (!ch || ch === ".") return null;
    return f === "south" ? ["pprata", 2.4] : COR[ch];
  };
  // (crítico b2: a 0,7 u no ar = FIOS de perfil; b3: encostada e deitada 7,5° ela ENTRAVA no peito acima de y 33 e o V
  // sumia de frente) → sem giro, em 2 DEGRAUS que seguem a frente do tronco: y 32–37 em z −7,15 (peito em −7) e y 37–40 em
  // z −6,15 (corpo_alto em −6); o desenho é pelo y do mundo, então o degrau não aparece de frente
  K.ossoArm("arm_gola", [0, 32, -7.2]);
  K.chapa("arm_gola", "gola_b", [-6.5, 32, -7.15], [13, 5, 1], forma);
  K.chapa("arm_gola", "gola_b_cima", [-6.5, 37, -6.15], [13, 3, 1], forma);
  return Cube.all.length;
};
"ok";
