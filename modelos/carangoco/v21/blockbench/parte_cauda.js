// Carangocó #014 v21 — CAUDA EM LEQUE (ficha 014: concha de vieira azul-marinho com 2 faixas douradas, aberta em
// semicírculo ATRÁS e ACIMA das costas, maior que a carapaça: de frente aparece dos 2 lados do corpo).
// e2 (prancha e1: o plano 14 × 10 ficava escondido atrás da carapaça): 5 LÓBULOS em plano (um por gomo da concha),
// 5 × 13 cada, em leque de −60° a +60° a partir da raiz; faixas douradas pela distância da raiz, sulco escuro no meio
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 6, 3], R(0, 30, 0));   // e5 (crítico e4): base no quadril, 30° (de frente só de um lado)   // e4 (crítico e3): vieira compacta, virada 15° para a esquerda do bicho
  const LOB = [".XXX.", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", ".XXX.", ".XXX.", "..X..", "..X..", "..X.."];   // e5: 11 de altura, ponta redonda   // e4: gomo redondo
  [-27.5, -12.5, 0, 12.5, 27.5].forEach((a, n) =>
    C("cauda", [-2.5, 6, 4 + n * 0.05], [5, 11, 0], (f, x, y) => {
      const i = Math.floor(x + 2.5), j = Math.floor(17 - y);
      if (!LOB[j] || LOB[j][i] !== "X") return null;
      if (j === 0 || (j === 1 && (i === 0 || i === 4))) return ["mazul", 1.6, "liso"];   // e4: sem a franja escura
      if (i === 0 || i === 4 || (j === 0)) return ["mazul", 2.8, "liso"];   // e5: o contorno de cada gomo
      if (j === 2 || j === 5) return ["mouro", 1 + Math.abs(i - 2) * 0.4, "liso"];
      return ["mazul", 0.8 + (i === 2 ? 1 : Math.abs(i - 2) * 0.3) + j * 0.08, "liso"];
    }, { nome: `cauda_gomo_${n}`, rot: R(20, 0, -a), pivo: [0, 6, 4] }));
  return "cauda ok";
};
