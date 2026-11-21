// Pirococó #001 v10 — PERNAS (esboço, 20/11/2026), no molde das pernas da Esporocó v12.
// Ficha: canelas marrom-escuras à mostra abaixo das asas, um TUFO vermelho espetado no tornozelo (altura 5–9) e o pé
// marrom grande com garras de ouro. Pernas em ±3 (ficha ±2,9).
//   coxa ameixa 4 × 4 × 4 (quase toda sob as asas) · canela 3 × 7 × 3 · tufo = 1 caixa 5 × 5 × 5 com as faces de lado
//   recortadas em espinhos (a coroa de penas aparece de todos os lados com 1 peça) · pé: almofada 3 × 1 × 3,
//   3 dedos 2 × 1 × 4 abertos em leque (±30°) com a garra de ouro pintada na ponta e o dedo de trás.
window.PARTE_pernas = () => {
  const { G, C, X, tom } = PC;
  const L = (r, t = 2) => (f) => tom(r, f === "up" ? t - 1 : f === "down" ? t + 1 : t);
  // tufo: 2 penas abrindo para fora com o V no meio (simétrico: os vãos das faces opostas se alinham); pontas claras,
  // base na sombra, 1 linha escura no meio; sem tampa
  const ESP = ["x...x", "xx.xx", "xxxxx", "xxxxx"];
  const tufo = (f, i, j, w, h) => {
    if (f === "up" || f === "down") return null;
    if (!(ESP[j] && ESP[j][i] === "x")) return null;
    if (j <= 1) return tom("verm", j === 0 ? 0 : 1);
    if (i === 2) return tom("verm", 3);
    return tom("verm", j === h - 1 ? 3 : 2);
  };
  const coxa = (f, i, j, w, h) => {
    if (f === "up") return tom("ameixa", 2);
    if (f === "down") return tom("ameixa", 4);
    if (j === h - 1) return tom("ameixa", i % 2 ? 4 : 3);                // franja de penugem
    return tom("ameixa", j === 0 ? 4 : 3);                               // sombra da asa em cima
  };
  // canela: marrom com escamas (linha mais escura a cada 2) e a luz na quina da frente
  const canela = (f, i, j, w, h) => {
    if (f === "up") return tom("marrom", 1);
    if (f === "down") return tom("marrom", 4);
    if (f === "south") return tom("marrom", 3);
    if (j % 2 === 1) return tom("marrom", 3);
    if (f === "north") return tom("marrom", i === 0 ? 1 : 2);
    return tom("marrom", 2);
  };
  const almofada = (f) => tom("marrom", f === "up" ? 2 : f === "down" ? 4 : 3);
  // dedo marrom com a GARRA de ouro só na ponta (de frente o pé todo dourado lia "tábua")
  const dedo = (f) => tom("marrom", f === "up" ? 1 : f === "down" ? 4 : f === "north" ? 3 : 2);
  const garra = (f) => tom("ouro", f === "up" ? 0 : f === "down" ? 3 : f === "north" ? 1 : 2);
  G("pirococo", null, [0, 0, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const cx = 3 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "pirococo", [cx, 12, 0]);
    C(pn, [X(s, 1, 5)[0], 9, -2], [4, 4, 4], coxa, { nome: `${pn}_coxa` });
    C(pn, [X(s, 1.5, 4.5)[0], 1, -1.5], [3, 8, 3], canela, { nome: `${pn}_canela` });
    C(pn, [X(s, 0.5, 5.5)[0], 5, -2.5], [5, 4, 5], tufo, { nome: `${pn}_tufo` });
    G(p, pn, [cx, 1, 0]);
    C(p, [X(s, 1.5, 4.5)[0], 0, -2], [3, 1, 3], almofada, { nome: p });
    [-35 * s, 0, 35 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 0.5, -1.5], [0, yaw, 0]);
      C(d, [cx - 1, 0, -5.5], [2, 1, 4], dedo, { nome: d });
      // r6: a GARRA de ouro é uma peça (1 × 1 × 2) na ponta do dedo: pintada lia "garras minúsculas"
      C(d, [cx - 0.5, 0, -7.5], [1, 1, 2], garra, { nome: d + "_garra" });
    });
    C(p, [cx - 0.5, 0, 1], [1, 1, 2], dedo, { nome: p + "_dedo_tras" });
    C(p, [cx - 0.5, 0, 3], [1, 1, 1], garra, { nome: p + "_garra_tras" });
  }
  return Cube.all.length;
};
"ok";
