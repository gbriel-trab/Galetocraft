// Faíscocó #015 v1 — CAUDA, do zero pela ficha: MASSA no uropígio + 5 FOICES DESENHADAS em plano (perfil da ficha:
// sobem atrás do corpo e caem em arco). De costas a ficha abre amarelo dos dois lados, vermelho no meio e escuro
// embaixo: a do meio vermelha (ry 0), o par amarelo aberto (ry ±30), o par escuro baixo e curto (ry ±12).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 12, 4]);
  C("cauda", [-3, 9.5, 3], [6, 6, 4], (f, x, y, z) => {
    const j = Math.floor(15.5 - y), g = ((Math.floor(x + 3) + j) % 2) * 0.3;
    if (f === "up") return ["mverm", 1.2 + g];
    if (f === "south") return j < 2 ? ["mverm", 1.4 + g] : ["mesc", 1 + j * 0.15 + g];
    if (f === "down") return ["mesc", 2.2];
    return j < 2 ? ["mverm", 1.6] : ["mesc", 1.2 + j * 0.12 + g];
  }, { nome: "cauda_massa" });
  // foice 16 × 13 (k = z − z0, j = topo − y): sobe do uropígio, passa por cima e cai afinando com a ponta para trás
  const FOICE = [
    ".....XXXXXX.....", "...XXXXXXXXXX...", "..XXXXXXXXXXXX..", ".XXXXXXXXXXXXXX.", "XXXXXX....XXXXXX",
    "XXXX.......XXXXX", "XXX.........XXXX", "X..........XXXXX", "..........XXXXXX", "..........XXXXX.",
    "...........XXX..", "............XXX.", ".............XX.",
  ];
  // [ry, x do pivô, cor, topo, z0, linhas usadas]
  const FOICES = [[0, 0, "mverm", 21, 5, 13], [30, 1, "mouro", 20, 5.5, 13], [-30, -1, "mouro", 20, 5.5, 13],
    [12, 0.5, "mesc", 16.5, 6, 11], [-12, -0.5, "mesc", 16.5, 6, 11]];
  FOICES.forEach(([ry, px, cor, topo, z0, n], m) => {
    const o = `cauda_${m}`, base = cor === "mouro" ? 0 : cor === "mverm" ? 0.6 : 0.8;   // e2: amarelo no tom claro (de lado a luz ×0,6 o deixava oliva)
    G(o, "cauda", [px, 13, 4], R(0, ry, 0));
    C(o, [px, topo - 13, z0], [0, 13, 16], (f, x, y, z) => {
      const k = Math.floor(z - z0), j = Math.floor(topo - y), L = FOICE[j];
      if (j >= n || !L || L[k] !== "X") return null;
      const baixo = !FOICE[j + 1] || j + 1 >= n || FOICE[j + 1][k] !== "X";
      const cima = !FOICE[j - 1] || FOICE[j - 1][k] !== "X";
      if (baixo) return [cor, base + 1.8, "liso"];   // contorno escuro embaixo
      if (cima) return [cor, Math.max(0, base - 0.4), "liso"];
      return V.pl(cor, base + 0.4 + j * 0.06, k, j);
    }, { nome: `${o}_foice` });
  });
  return "cauda ok";
};
