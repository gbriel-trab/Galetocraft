// Esporocó #003 v6 — PERNAS. Coxa emplumada verde-escura 5 × 4 × 6 saindo do ventre, canela amarela 2 × 5 × 2 e o
// pé de ave: almofada 3 × 1 × 3, 3 dedos 1 × 1 × 4 abertos em leque (±30°) e o dedo de trás.
window.PARTE_pernas = () => {
  const { G, C, tom, sv } = PC;
  const coxa = (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (j === h - 1) return tom("vesc", i % 2 === 0 ? 4 : 3);          // barra de penugem
    return sv("vesc", 2.2 + 0.8 * (j + 0.5) / h, i, j);
  };
  const canela = (f, i, j, w, h) => {
    if (f === "up") return tom("amar", 1);
    if (f === "down") return tom("amar", 4);
    if (f === "south") return tom("amar", 3);
    return tom("amar", j === 0 ? 3 : j % 2 === 0 ? 3 : 2);            // sombra da coxa em cima + escamas
  };
  const pe = (f, i, j, w, h) => f === "up" ? tom("amar", 1) : f === "down" ? tom("amar", 4) : tom("amar", 3);
  const dedo = (f, i, j, w, h) => {
    if (f === "up") return tom("amar", j === 0 ? 3 : 1);               // a garra escurece na ponta
    if (f === "down") return tom("amar", 4);
    return tom("amar", 3);
  };
  G("esporoco", null, [0, 0, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const cx = 3 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "esporoco", [cx, 9, 0]);
    C(pn, [cx - 2.5, 6, -3], [5, 4, 6], coxa, { nome: `${pn}_coxa` });
    C(pn, [cx - 1, 1, -1], [2, 5, 2], canela, { nome: `${pn}_canela` });
    G(p, pn, [cx, 1, 0]);
    C(p, [cx - 1.5, 0, -2], [3, 1, 3], pe, { nome: p });
    [-30 * s, 0, 30 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 0.5, -1], [0, yaw, 0]);
      C(d, [cx - 0.5, 0, -5], [1, 1, 4], dedo, { nome: d });
    });
    C(p, [cx - 0.5, 0, 1], [1, 1, 2], dedo, { nome: p + "_dedo_tras" });
  }
  return Cube.all.length;
};
"ok";
