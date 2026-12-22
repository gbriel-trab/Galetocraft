// Esporocó #003 v6 — PERNAS (v8: 8 px de perna à mostra; na v7 eram ~5 e a ave lia atarracada).
// Coxa emplumada verde-escura 4 × 4 × 5 aparecendo sob o ventre, canela amarela comprida 2 × 7 × 2 e o pé de ave:
// almofada 3 × 1 × 3, 3 dedos 1 × 1 × 4 abertos em leque (±30°) e o dedo de trás. As pernas ficam juntas (±2,5):
// passo de desfile.
window.PARTE_pernas = () => {
  const { G, C, tom } = PC;
  const coxa = (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (j === h - 1) return tom("vesc", i % 2 === 0 ? 4 : 3);          // barra de penugem
    return tom("vesc", j === 0 ? 4 : 3);                               // sombra do ventre em cima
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
    const cx = 2.5 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "esporoco", [cx, 10, 0]);
    C(pn, [cx - 2, 7, -2], [4, 4, 5], coxa, { nome: `${pn}_coxa` });
    C(pn, [cx - 1, 1, -1], [2, 7, 2], canela, { nome: `${pn}_canela` });
    G(p, pn, [cx, 1, 0]);
    C(p, [cx - 1.5, 0, -2], [3, 1, 3], pe, { nome: p });
    [-30 * s, 0, 30 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 0.5, -1], [0, yaw, 0]);
      C(d, [cx - 0.5, 0, -6], [1, 1, 4], dedo, { nome: d });          // começa na frente da almofada (sem faces no mesmo plano)
    });
    C(p, [cx - 0.5, 0, 1], [1, 1, 2], dedo, { nome: p + "_dedo_tras" });
  }
  return Cube.all.length;
};
"ok";
