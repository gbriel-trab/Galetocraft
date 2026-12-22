// Castorocó #017 v2 — ASAS. e10 (crítico 3: "caixa com mosaico de tijolo" de perfil) → a asa fechada da ficha é uma
// GOTA laranja no lado da bola (de perfil: estreita debaixo das folhas em y 13, larga em y 4–9 de z −5 a 3, as
// pontas das penas para baixo e para trás); de frente o laranja vai de |x| 6,5 a 10,5. Caixa 3 × 9 × 10 (|x| 7,5–10,5,
// y 4–13, metade dentro da bola) no osso do ombro; a gota é PINTADA no lado (fora da gota, o marrom do corpo),
// 3 penas grandes em faixas diagonais (a de cima mais clara), 1 linha escura só entre elas; plano das pontas embaixo.
// A ficha não mostra a asa aberta: abre na briga pela dobra do osso.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const hwG = y => Math.min(4.3, 1.4 + (12 - y) * 0.8);
  const gota = (z, y) => Math.abs(z + 0.8) < hwG(y);   // e12: topo em y 12
  const contorno = (z, y) => Math.abs(z + 0.8) > hwG(y) - 1;   // e14: 1 px #d4683c em volta (a ficha tem contorno)
  // e11 (e10: 5 tons em faixas liam mosaico): laranja #e6804a inteiro, 2 linhas #b4522e em diagonal (3 penas que
  // descem para trás), 1 px #f49a5e na beira de cima de cada pena; as coberteiras (y > 11) 1 tom mais escuras
  const pena = (z, y) => {
    const u = (z + 5.5) + (13 - y) * 0.9, w = u % 4.5, n = Math.floor(u / 4.5);
    // e12: o lado leva luz 0,6 do motor (o laranja lia marrom): tons 0–0,6, linhas 2
    if (contorno(z, y)) return L("claranjaL", 4);
    if (w < 0.8 && n > 0 && y < 10.5) return L("claranjaL", 3);
    if (y > 10) return L("claranjaL", 2 + V.traco(z, y));
    return L("claranjaL", w < 1.7 && n > 0 ? 0 : 1 + (y < 5.5 ? 1 : 0));
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    G(`asa_${l}`, "corpo", [s * 8, 11.5, -0.5]);
    C(`asa_${l}`, [s > 0 ? 7.5 : -10.5, 4, -5.5], [3, 8, 10], (f, x, y, z) => {
      if (f === fora) return gota(z, y) ? pena(z, y) : L("cmarrom", V.traco(z, y) + (y < 5 ? 1 : 0));
      if (f === "north") return y > 11.5 ? L("cmarrom", 1.4) : L("claranja", 1 + Math.max(0, 7 - y) * 0.2);
      if (f === "south") return y > 11 ? L("cmarrom", 1.6) : L("claranja", 1.8 + Math.max(0, 6 - y) * 0.2);
      if (f === "up") return L("cmarrom", 1);
      if (f === "down") return L("claranja", 3);
      return L("cmarrom", 2 + (12 - y) * 0.15);
    }, { nome: `asa_${l}` });
    // pontas de baixo: 2 penas de 2 px apontando para baixo, debaixo da caixa (z −2,5..4,5, y 2–4)
    const PO = ["XXXXXXX", ".XX.XX."];
    C(`asa_${l}`, [s * 10.45, 2, -2.5], [0, 2, 7], (f, x, y, z) => {
      const k = Math.floor(z + 2.5), j = Math.floor(4 - y), Ln = PO[j];
      if (!Ln || Ln[k] !== "X") return null;
      return L("claranja", 1.6 + j * 0.3 + (k % 3 === 0 ? 0.4 : 0));
    }, { nome: `asa_${l}_pontas` });
  }
  return "asas ok";
};
