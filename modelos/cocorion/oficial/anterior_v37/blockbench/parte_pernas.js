// Cocórion #005 — PERNAS (parte 5/6). v30 — volta ao esboço: 7 peças por perna (a v29 tinha 13). Ficha: coxa de
// plumagem branca volumosa ("coxinha": bojo em cima afinando no joelho), canela AMARELO-DOURADA fina, 3 dedos para a
// frente + 1 atrás com garra quase preta (pintada na ponta do dedo, sem peça à parte). Ossos: coxa ▸ canela ▸ pe.
window.PARTE_pernas = () => {
  const { G, C, tom, X, sv } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  // branco liso com degradê suave pelo y do mundo (claro em cima, lilás embaixo) e pontas lilás na beira de baixo
  const coxa = (de, tam) => K.RECEITA ? K.receita("rbranco", { de, tam, y0: 12.2, y1: 21.2, base: 0.3, amp: 2.4,
    extra: (f, x, y, z, i, j) => (f !== "up" && f !== "down" && de[1] < 14 && y < de[1] + 1 && (i % 3) !== 1) ? tom("rbranco", 4) : null }) :
    (f, i, j, w, h) => {
    if (f === "up") return tom("cbranco", 0);
    if (f === "down") return tom("cbranco", 3);
    const y = de[1] + tam[1] - j - 0.5;
    const ponta = (i % 3) === 1 ? 0 : 1;                                  // pontas de pena na beira de baixo
    if (y < de[1] + 1 && ponta && de[1] < 14) return tom("cbranco", 3);
    return sv("cbranco", 0.2 + (21 - y) / 10 * 1.6 + (f === "south" ? 0.6 : f === "north" ? 0 : 0.3), i, j);
  };
  const dourado = K.RECEITA ? K.receita("rdour", { base: 0.6, amp: 1.8 }) :
    (f, i, j, w, h) => tom("cdour", f === "up" ? 1 : f === "down" ? 3 : f === "south" ? 3 : 2);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const [cx, cy, cz] = K.PIV.coxa;
    G(`coxa_${l}`, "cocorion", [s * cx, cy, cz]);
    const dc = [X(s, 0.6, 8.2)[0], 15, -4], dj = [X(s, 1.4, 7.4)[0], 12.2, -3.2];
    C(`coxa_${l}`, dc, [7.6, 6.2, 8], coxa(dc, [7.6, 6.2, 8]), { nome: `coxa_${l}` });
    C(`coxa_${l}`, dj, [6, 3, 6.4], coxa(dj, [6, 3, 6.4]), { nome: `coxa_${l}_joelho` });
    const [nx, ny, nz] = K.PIV.canela;
    G(`canela_${l}`, `coxa_${l}`, [s * nx, ny, nz]);
    C(`canela_${l}`, [s * nx - 1, 1, -1], [2, 11.6, 2], dourado, { nome: `canela_${l}` });
    const [px, py, pz] = K.PIV.pe;
    G(`pe_${l}`, `canela_${l}`, [s * px, py, pz]);
    // dedos: dourado com a garra (último 1,6 u) quase preta com reflexo roxo
    const dedo = (comp) => (f, i, j, w, h) => {
      const u = f === "up" || f === "down" ? (j + 0.5) / h : f === "north" ? 1 : f === "south" ? 0 : (i + 0.5) / w;
      const naPonta = f === "north" || (f !== "south" && (f === "east" ? 1 - u : u) < 1.6 / comp);
      return naPonta ? tom("cgarra", f === "up" ? 1 : 2) : dourado(f, i, j, w, h);
    };
    [-30, 0, 30].forEach((yaw, k) =>
      C(`pe_${l}`, [s * px - 0.75, 0, -6.6], [1.5, 1.4, 5.6], dedo(5.6), { nome: `dedo_${l}_${k}`, rot: [0, yaw * s, 0], pivo: [s * px, 0.7, -1] }));
    C(`pe_${l}`, [s * px - 0.6, 0, -0.6], [1.2, 1.1, 3], (f, i, j, w, h) => f === "south" ? tom("cgarra", 2) : dourado(f, i, j, w, h),
      { nome: `dedo_${l}_tras` });
  }
  return Cube.all.length;
};
"ok";
