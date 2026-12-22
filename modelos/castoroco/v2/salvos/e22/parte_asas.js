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
    // e20b (no 3/4 a faixa marrom de cima + o topo liam braço de sofá): coberteiras LARANJA-CLARAS em cima, serra
    // #d8622e, penas em diagonal embaixo
    if (j <= 2) return L("claranjaL", j === 0 ? 0 : 0.6 + (k % 3 === 2 ? 0.6 : 0));
    if (j <= 4 && SERRA[j - 3][k] === "B") return L("claranjaL", 3);
    // e19 (crítico 6: as faixas de 1 px liam tijolo/ripa): penas em DIAGONAL de 40° descendo para trás, 3 px de pena
    // (1 de luz + 2 de base) e 1 px de separador #d8622e
    const u = j - k * 0.84 + 20, w = ((u % 4) + 4) % 4;
    if (w < 1) return L("claranjaL", 1);
    if (w < 3) return L("claranjaL", 2);
    return L("claranjaL", 3);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    G(`asa_${l}`, "corpo", [s * 8, 11.5, -0.5]);
    // e19 (crítico 6): 4 de largura, 1,4 u enterrada no lado (|x| 6,6–10,6): rolada 10° com a base para fora, encosta na
    // bola embaixo sem vão de frente
    // e20b: 3 de largura, rolada 20° com o alto DENTRO da bola (|x| 5,5–8,5 em y 12): o topo some, a face de fora
    // desce em saia (de frente a pera abre até |x| ≈ 11), o pé de dentro encosta na bola
    const gira = { rot: R(0, 0, s * 20), pivo: [s * 5.5, 12, -0.5] };
    C(`asa_${l}`, [s > 0 ? 5.5 : -8.5, 4, -5.5], [3, 8, 10], (f, x, y, z) => {
      if (f === fora) return pena(z, y);
      if (f === "north") {   // e20 (no 3/4 a frente lisa lia porta): cobertura marrom em cima, penas em diagonal embaixo
        const j = Math.floor(12 - y), i = Math.floor(Math.abs(x) - 5.5);
        if (j <= 2) return L("claranja", 0.6 + (i === 0 ? 0.6 : 0));
        const w = (((j + i * 0.84) % 4) + 4) % 4;
        return L("claranja", (w < 1 ? 0.6 : w < 3 ? 1.4 : 3) + (i === 0 ? 0.6 : 0));
      }
      if (f === "south") return L("claranja", 1.8 + Math.max(0, 6 - y) * 0.2);
      if (f === "up") return L("claranja", 0.6);
      if (f === "down") return L("claranja", 3);
      return L("cmarrom", 2 + (12 - y) * 0.15);
    }, { nome: `asa_${l}`, ...gira });
    // pontas de lado: 2 penas de 2 px para baixo, debaixo da caixa (gira junto)
    // e19 (crítico 6): 3 PONTAS que saem da beira de trás e de baixo da asa ~3,5 u para trás, descendo a 35°, afinando
    const LIN = [[4.5, 9.5, 4.5], [4.5, 6.5, 4.5], [3, 4.5, 4]], dz = Math.cos(35 * Math.PI / 180), dy = -Math.sin(35 * Math.PI / 180);
    C(`asa_${l}`, [s * 8.55, 1, 2.5], [0, 10, 7], (f, x, y, z) => {
      for (const [z0, y0, n] of LIN) {
        const a = z - z0, b = y - y0, t = a * dz + b * dy, p = -a * dy + b * dz;
        if (t < -0.3 || t > n) continue;
        const w = 1.25 * (1 - t / (n + 0.4));
        if (Math.abs(p) > w) continue;
        if (z < 4.5 && y > 4) return null;   // em cima da face da asa: a face já pinta
        return L("claranjaL", Math.abs(p) > w - 0.7 ? 3 : t > n - 1.2 ? 2.4 : 1.6);
      }
      return null;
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
