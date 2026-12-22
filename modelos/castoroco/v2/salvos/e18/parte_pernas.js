// Castorocó #017 v2 — PERNAS, do zero pela ficha: coxa marrom 4 × 3 × 4 dentro do corpo (osso para o passo), canela
// amarela curta 2 × 3 × 2 (y 1–4; de frente aparece só embaixo da barriga), PÉ DE PATO grande: palma 4 × 1 × 3,
// 3 dedos 1 × 1 × 4 abertos (de frente o pé vai de |x| 2 a 9, como na ficha) e a membrana em plano entre eles.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const TEIA = ["........", ".WW.WWW.", "WWWWWWWW", "WWWWWWWW", ".WWWWWW.", "..WWWW.."];   // z −8 → −2 (s = +1; espelha no outro lado)
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = v => s * v, lx = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(4.5), 5, -0.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(4.5), 3.5, -0.5]);
    G(`pe_${l}`, `canela_${l}`, [X(4.5), 1, -0.5]);
    C(`coxa_${l}`, [lx(2.5, 4), 2.5, -2.5], [4, 3, 4], (f) => L("cmarrom", f === "down" ? 3 : 2), { nome: `coxa_${l}` });
    C(`canela_${l}`, [lx(3.5, 2), 1, -1.5], [2, 3, 2], (f, x, y) => L("cpata", (f === "north" ? 1 : f === "south" ? 2.4 : 1.6) + (Math.floor(y) % 2 ? 0.3 : 0)), { nome: `canela_${l}` });
    C(`pe_${l}`, [lx(2.5, 4), 0, -2.5], [4, 1, 3], (f) => L("cpata", f === "up" ? 1 : 2.2), { nome: `pe_${l}_palma` });
    const dedo = (f, x, y, z) => L("cpata", f === "up" ? 0.8 + (z < -6.5 ? 0.6 : 0) : 2.2 + (z < -6.5 ? 0.5 : 0));
    const piv = [X(4.5), 0.5, -2.5];
    C(`pe_${l}`, [lx(3.5, 2), 0, -7.5], [2, 1, 5], dedo, { nome: `pe_${l}_dedo_meio` });   // e2: dedos de 2 (pé de pato grande da ficha)
    C(`pe_${l}`, [lx(3.5, 2), 0, -7.5], [2, 1, 5], dedo, { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 32.5, 0), pivo: piv });
    C(`pe_${l}`, [lx(3.5, 2), 0, -7.5], [2, 1, 5], dedo, { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 27.5, 0), pivo: piv });
    C(`pe_${l}`, [lx(0.5, 8), 0.5, -8], [8, 0, 6], (f, x, y, z) => {
      let i = Math.floor(x - lx(0.5, 8)); if (s < 0) i = 7 - i;
      const k = Math.floor(z + 8), Ln = TEIA[k];
      if (!Ln || Ln[i] !== "W") return null;
      return V.pl("cpata", 1.6 + (k < 2 ? 0.5 : 0), i, k);
    }, { nome: `pe_${l}_membrana` });
  }
  return "pernas ok";
};
