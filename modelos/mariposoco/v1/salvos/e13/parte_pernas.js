// Mariposocó #018 v1 — PERNAS, do zero pela ficha: pernas FINAS amarelo-laranja (de frente em |x| ≈ 2,5, de y 7 ao
// chão), coxa ameixa escondida debaixo da capa, pé de 3 dedos para a frente + 1 atrás com GARRA escura (#583c40).
// A cauda não aparece na ficha (as pontas das asas fazem a traseira): o osso "cauda" fica vazio, só para as animações.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 10, 5]);
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = v => s * v, lx = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(2.5), 9, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(2.5), 6, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(2.5), 1, -0.5]);
    C(`coxa_${l}`, [lx(1, 3), 5.5, -2], [3, 4, 3], (f, x, y) => L("mameixa", f === "down" ? 3.2 : f === "north" ? 1.6 : 2.2 + (y < 6.5 ? 0.5 : 0)), { nome: `coxa_${l}` });
    // canela 2 × 5 × 2 com as escamas em faixas de 1 px
    C(`canela_${l}`, [lx(1.5, 2), 1, -1.5], [2, 5, 2], (f, x, y) => L("mpata", (f === "north" ? 1 : f === "south" ? 2.6 : 1.8) + (Math.floor(y) % 2 ? 0.4 : 0)), { nome: `canela_${l}` });
    C(`pe_${l}`, [lx(1.5, 2), 0, -2], [2, 1, 2], (f) => L("mpata", f === "up" ? 1 : 2.4), { nome: `pe_${l}_palma` });
    // dedos 1 × 1 × 4 (a ponta de 1 u é a garra escura)
    const dedo = (z0) => (f, x, y, z) => (z < z0 + 1 ? L("mgarra", f === "up" ? 1 : 2.4) : L("mpata", f === "up" ? 1 : 2.2));
    const piv = [X(2.5), 0.5, -1.5];
    C(`pe_${l}`, [lx(2, 1), 0, -5.5], [1, 1, 4], dedo(-5.5), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [lx(2, 1), 0, -5.5], [1, 1, 4], dedo(-5.5), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 30, 0), pivo: piv });
    C(`pe_${l}`, [lx(2, 1), 0, -5.5], [1, 1, 4], dedo(-5.5), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: piv });
    C(`pe_${l}`, [lx(2, 1), 0, -0.5], [1, 1, 3], (f, x, y, z) => (z > 1.5 ? L("mgarra", 2) : L("mpata", 2.4)), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
