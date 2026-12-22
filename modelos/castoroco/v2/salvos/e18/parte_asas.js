// Castorocó #017 v2 — ASAS. e10 (crítico 3: "caixa com mosaico de tijolo" de perfil) → a asa fechada da ficha é uma
// GOTA laranja no lado da bola (de perfil: estreita debaixo das folhas em y 13, larga em y 4–9 de z −5 a 3, as
// pontas das penas para baixo e para trás); de frente o laranja vai de |x| 6,5 a 10,5. Caixa 3 × 9 × 10 (|x| 7,5–10,5,
// y 4–13, metade dentro da bola) no osso do ombro; a gota é PINTADA no lado (fora da gota, o marrom do corpo),
// 3 penas grandes em faixas diagonais (a de cima mais clara), 1 linha escura só entre elas; plano das pontas embaixo.
// A ficha não mostra a asa aberta: abre na briga pela dobra do osso.
// e17 (crítico 4: a gota pintada com marrom em volta lia "losango cáqui" #906840; a ficha é laranja vivo #d86838 no
// lado inteiro, com penas em camadas que caem para TRÁS) → o lado todo laranja (rampa clara dos lados, base #ff7a38,
// luz #ffa060, linha #c4552a: com a luz 0,6 do motor fica laranja, matiz ≤ 22), 3 penas em faixas que descem para
// trás; a asa abre 10° para fora embaixo (pivô em cima, y 12); plano de 3 pontas de frente debaixo da asa (a ficha de
// frente: 3 pontas em |x| 8–12, y 3–5) e o plano de pontas de lado girando junto com a asa.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // e18 (crítico 5: a trama diagonal regular lia ENGRADADO/cesto): cobertura MARROM nas 3 fileiras de cima (#8e4430)
  // com a borda de baixo em serra de 3 dentes, e embaixo 3 PENAS em faixas de 2 px que descem para trás (#ffa060 em
  // cima, #ff7a38 embaixo, separador #d8622e), cada uma com a ponta na beira de trás
  const SERRA = ["BB.BB.BB..", ".B..B..B.."];   // fileiras 3 e 4 (k 0 = frente)
  const pena = (z, y) => {
    const j = Math.floor(12 - y), k = Math.floor(z + 5.5);
    if (j <= 2) return L("cmarrom", j === 0 ? 1 : 2);
    if (j <= 4 && SERRA[j - 3][k] === "B") return L("cmarrom", 2.6);
    const u = j - k * 0.5 + 1.5, w = ((u % 3) + 3) % 3;
    if (w < 1) return L("claranjaL", 1);
    if (w < 2) return L("claranjaL", 2);
    return L("claranjaL", 3);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    G(`asa_${l}`, "corpo", [s * 8, 11.5, -0.5]);
    const gira = { rot: R(0, 0, s * 10), pivo: [s * 7.5, 12, -0.5] };
    C(`asa_${l}`, [s > 0 ? 7.5 : -10.5, 4, -5.5], [3, 8, 10], (f, x, y, z) => {
      if (f === fora) return pena(z, y);
      if (f === "north") return L("claranja", 1 + Math.max(0, 7 - y) * 0.2 + (y > 11 ? 0.6 : 0));
      if (f === "south") return L("claranja", 1.8 + Math.max(0, 6 - y) * 0.2);
      if (f === "up") return L("cmarrom", 1);
      if (f === "down") return L("claranja", 3);
      return L("cmarrom", 2 + (12 - y) * 0.15);
    }, { nome: `asa_${l}`, ...gira });
    // pontas de lado: 2 penas de 2 px para baixo, debaixo da caixa (gira junto)
    const PO = ["XXXXXXX", ".XX.XX."];
    C(`asa_${l}`, [s * 10.45, 2, 1.5], [0, 2, 7], (f, x, y, z) => {   // e18: z 1,5..8,5 (de perfil as pontas saem 2 u atrás da bola)
      const k = Math.floor(z - 1.5), j = Math.floor(4 - y), Ln = PO[j];
      if (!Ln || Ln[k] !== "X") return null;
      return L("claranjaL", 2 + j * 0.6 + (k % 3 === 0 ? 0.6 : 0));
    }, { nome: `asa_${l}_pontas`, ...gira });
    // pontas de frente: 3 penas de 1 px debaixo da frente da asa (|x| 7,5–12,5, a de dentro some na bola)
    const PF = ["XXXXX", "XXXXX", "X.X.X"];
    C(`asa_${l}`, [s > 0 ? 7.5 : -12.5, 3, -5.6], [5, 3, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 7.5), j = Math.floor(6 - y), Ln = PF[j];
      if (!Ln || Ln[i] !== "X") return null;
      return L("claranja", 1 + j * 0.5 + (j === 1 && i % 2 ? 0.8 : 0));
    }, { nome: `asa_${l}_pontas_frente` });
  }
  return "asas ok";
};
