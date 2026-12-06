// Libelocó #016 v20 — ASAS DE TRÁS (as 2 menores): lâmina 12 × 4 varrida 25° para trás, erguida 10°.
// V.membrana: o mapa da asa de libélula (raiz estreita, ponta arredondada), a nervura da frente escura, as nervuras
// longas e a malha clara entre elas, a ponta com a mancha (pterostigma) azul.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  V.membrana = (s, L, W, x0, z0) => (f, x, y, z) => {
    const i = Math.floor(s > 0 ? x - x0 : -x - x0), k = Math.floor(z - z0);   // i: da raiz para a ponta; k: frente → trás
    const meio = (W - 1) / 2, larg = i < 2 ? 1 : Math.min(meio + 0.5, 0.8 + (L - 1 - i) * 0.55);   // e4: folha em losango alongado
    if (Math.abs(k - meio) > larg) return null;
    if (k === 0 || Math.abs(k - meio) > larg - 1 || i >= L - 1) return ["vasa", 4, "liso"];   // e3 (crítico e2): beira de 1 px no tom mais escuro da asa (azul e marinho saltavam a luz: 29)   // beira da frente e da ponta
    if (i >= L - 4 && i <= L - 2 && k <= 2) return ["vteal", 1.6, "liso"];   // e3: mancha da ponta maior                           // pterostigma
    if (i % 4 === 0 || k === Math.round(meio)) return ["vasa", 2.4, "liso"];                       // nervuras
    return ["vasa", 0.4 + (i < 3 ? 1 : 0) + k * 0.1, "liso"];
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`asa_${l}`, "corpo", [s * 2.5, 13.5, 0.5], R(-40, -s * 25, -s * 15));   // e3 (crítico e2: asas em X, o par de trás desce 15°)
    C(`asa_${l}`, [s < 0 ? -16.5 : 2.5, 13.5, -2], [14, 0, 6], V.membrana(s, 14, 6, 2.5, -2), { nome: `asa_tras_${l}` });
  }
  return "asas ok";
};
