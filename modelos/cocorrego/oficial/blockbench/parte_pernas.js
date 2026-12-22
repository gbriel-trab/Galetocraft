// Cocórrego #002 v6 — PERNAS e PATAS (escala do estudo). Calça marinho 8 × 7 × 8 saindo da barra, tornozeleira
// 9 × 2 × 9 e a PATA ROBUSTA da ficha: base 8 × 4 × 8 amarela, 3 dedos GROSSOS 3 × 3 × 5 abertos em leque (±30°)
// com garra preta 2 × 2 × 2, e o dedo de trás. As patas têm 1/4 da largura do corpo cada, como na ficha.
window.PARTE_pernas = () => {
  const { G, C, tom, sv } = PC;
  const calca = (f, i, j, w, h) => {
    if (f === "up") return tom("marinho", 2);
    if (f === "down") return tom("marinho", 4);
    if (i === 2 || i === w - 3) return tom("marinho", 3);        // 2 pregas do hakama
    return sv("marinho", 1.8 + 1.0 * (j + 0.5) / h, i, j);
  };
  const cuff = (f, i, j, w, h) => f === "up" ? tom("marinho", 1) : f === "down" ? tom("marinho", 4) : tom("marinho", j === 0 ? 1 : 3);
  const pe = (f, i, j, w, h) => {
    if (f === "up") return sv("ouroc", 1.2, i, j);
    if (f === "down") return tom("ouroc", 4);
    return sv("ouroc", 1.4 + 1.6 * (j + 0.5) / h, i, j);
  };
  const dedo = (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", j === 2 ? 3 : 1);          // 1 sulco (junta) no topo
    if (f === "down") return tom("ouroc", 4);
    return tom("ouroc", j === h - 1 ? 3 : 2);
  };
  const garra = (f, i, j, w, h) => f === "up" ? tom("pretoc", 0) : f === "down" ? tom("pretoc", 4) : tom("pretoc", j === 0 ? 2 : 3);
  G("cocorrego", null, [0, 0, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    // v19: pata ROBUSTA (a de 8 × 4 sumia sob o corpo): base 10 × 5 × 9 e dedos 3 × 3 × 6 abertos ±28°
    const cx = 7 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "cocorrego", [cx, 10, 0]);
    C(pn, [cx - 4, 5, -4], [8, 6, 8], calca, { nome: `${pn}_calca` });
    C(pn, [cx - 4.5, 4.5, -4.5], [9, 2, 9], cuff, { nome: `${pn}_tornozeleira` });
    G(p, pn, [cx, 5, 0]);
    C(p, [cx - 5, 0, -5], [10, 5, 9], pe, { nome: p });
    [-28 * s, 0, 28 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 1.5, -4], [0, yaw, 0]);
      C(d, [cx - 1.5, 0, -10], [3, 3, 6], dedo, { nome: d });
      C(d, [cx - 1, 0, -12], [2, 2, 2], garra, { nome: d + "_garra" });
    });
    C(p, [cx - 1.5, 0, 4], [3, 2, 3], dedo, { nome: p + "_dedo_tras" });
  }
  return Cube.all.length;
};
"ok";
