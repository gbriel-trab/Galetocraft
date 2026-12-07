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
  // e23 (crítico 7: o xadrez das coberteiras e as faixas de 3 tons liam "tapete de vime"): coberteiras #f0884a lisas
  // no terço de cima com a beira de baixo em SERRA de 3 dentes de 2 px; embaixo 3 penas de 3 px a 40° separadas por
  // 1 px #a8441e, cada pena um degradê CONTÍNUO ao longo dela #e8763a → #d8622e → #b8502a
  const SERRA = ["XXX.XXX.XX", ".X...X...X"];   // fileiras 3 e 4 (k 0 = frente)
  const pena = (z, y) => {
    const j = Math.floor(17 - y), k = Math.floor(z + 5.5);   // e26: asa em y 7–15 (as 2 fileiras de cima da e25 ficam de fora)
    // e24 (crítico 8: de perfil a asa era almofada retangular): o triângulo de baixo-frente (escada 1:1 de 4 px) e a quina
    // de cima-trás no marrom do lado do corpo — o laranja vira leque descendo para trás a 40°
    if (k + (9 - j) < 4 || (j === 0 && k >= 8) || (j === 1 && k === 9)) return L("cmarrom", 2 + (12 - y) * 0.15);
    if (j <= 2 || (j <= 4 && SERRA[j - 3][k] === "X")) return L("casaL", 0);
    const u = j - k * 0.84 + 20, w = ((u % 4) + 4) % 4;
    if (w < 1) return L("casaL", 4);
    return L("casaL", j <= 4 ? 1 : j <= 6 ? 2 : 3);
  };   // e25: a asa tem 10 de altura (j 0–9)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    G(`asa_${l}`, "corpo", [s * 9, 15, -0.5]);
    // e19 (crítico 6): 4 de largura, 1,4 u enterrada no lado (|x| 6,6–10,6): rolada 10° com a base para fora, encosta na
    // bola embaixo sem vão de frente
    // e20b: 3 de largura, rolada 20° com o alto DENTRO da bola (|x| 5,5–8,5 em y 12): o topo some, a face de fora
    // desce em saia (de frente a pera abre até |x| ≈ 11), o pé de dentro encosta na bola
    // e23: o rolamento de 20° passou para um osso de dentro (as pontas giram por conta própria dentro dele)
    // e25 (crítico 9: de frente "geladeira"; a ficha é PERA com a asa abrindo embaixo): rola 25°, 10 de altura, o pé de
    // fora em |x| ≈ 12, y ≈ 4,2 e o de dentro encostado na base da pera (|x| 9,2, y 2,9)
    // e26 (crítico 10: o pé de fora em |x| 12, y 4 fazia SAIA; a ficha de frente e de costas amostrada a 1 u: a asa
    // laranja fica em |x| 7–12 de y 7 a 15, larga em cima, e o corpo embaixo é o ovo ±8,5): caixa 3 × 8 × 10 em
    // |x| 9–12, y 7–15, rolada 10° com o PÉ PARA DENTRO (pivô no alto de fora): silhueta ±12 em y 14,7 → ±10,6 em y 7
    // e29 (crítico 12: a asa de 3 u por fora da caixa lia BRAÇO DE POLTRONA no 3/4): 2 × 8 × 10 colada na barriga
    // (|x| 11–13, y 7–15), rolada 5° com o pé para FORA (pivô no alto de dentro)
    G(`asa_${l}_rol`, `asa_${l}`, [s * 11, 15, -0.5], R(0, 0, s * 5));
    C(`asa_${l}_rol`, [s > 0 ? 11 : -13, 7, -5.5], [2, 8, 10], (f, x, y, z) => {
      if (f === fora) return pena(z, y);
      if (f === "north") {   // e23: a frente no mesmo desenho (coberteiras lisas, penas em degradê)
        const j = Math.floor(17 - y), i = Math.floor(Math.abs(x) - 11);
        if (j <= 2) return L("casa", 0);
        const w = (((j + i * 0.84) % 4) + 4) % 4;
        return L("casa", w < 1 ? 4 : j <= 4 ? 1 : j <= 6 ? 2 : 3);
      }
      if (f === "south") return L("casa", 2 + (y < 7 ? 1 : 0));
      if (f === "up") return L("casa", 0);
      if (f === "down") return L("casa", 3);
      return L("cmarrom", 1 + Math.floor((15 - y) / 3));   // dentro: 3 tons em faixas
    }, { nome: `asa_${l}` });
    // pontas de lado: 2 penas de 2 px para baixo, debaixo da caixa (gira junto)
    // e19 (crítico 6): 3 PONTAS que saem da beira de trás e de baixo da asa ~3,5 u para trás, descendo a 35°, afinando
    // e23 (crítico 7): as línguas descem a 60° e o plano abre 25° para fora a partir da beira de trás da asa
    // e25: as 3 línguas saem todas da beira de TRÁS da asa (y 9, 5,5 e 4), descendo a 60° para trás; o plano fica atrás
    // da asa (z 4,5–7,5) e abre 25° para fora
    const LIN = [[4.5, 14, 4.5], [4.5, 10.5, 4.5], [4.5, 9, 3]], dz = Math.cos(60 * Math.PI / 180), dy = -Math.sin(60 * Math.PI / 180);
    C(`asa_${l}_rol`, [s * 13.05, 3.5, 4.5], [0, 12, 3], (f, x, y, z) => {
      for (const [z0, y0, n] of LIN) {
        const a = z - z0, b = y - y0, t = a * dz + b * dy, p = -a * dy + b * dz;
        if (t < -0.3 || t > n) continue;
        const w = 1.25 * (1 - t / (n + 0.4));
        if (Math.abs(p) > w) continue;
        return L("casa", Math.abs(p) > w - 0.7 ? 4 : t > n - 1.2 ? 3 : t > n * 0.4 ? 2 : 1);
      }
      return null;
    }, { nome: `asa_${l}_pontas`, rot: R(0, s * 25, 0), pivo: [s * 13.05, 11, 4.5] });
    // pontas de frente (e25, crítico 9: o plano das 3 pontas CAI 45° para baixo e para fora): no osso rolado (25°) + 20°
    // próprios; pontas em (|x| 9,4, y 1,2), (10,8, 2,7), (12,3, 4,1), cada uma apontando 45° para baixo e para fora
    const PF = ["XXXXX", "XXXXX", "X.X.X"];
    // e26: debaixo da frente da asa nova (pontas em y ≈ 6, |x| 6,5–11 depois do rolamento)
    // e29: debaixo da asa colada (|x| 9–14, y 4–7), à frente dela
    C(`asa_${l}_rol`, [s > 0 ? 9 : -14, 4, -5.6], [5, 3, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 9), j = Math.floor(7 - y), Ln = PF[j];
      if (!Ln || Ln[i] !== "X") return null;
      return L("casa", 1 + j + (j === 1 && i % 2 ? 1 : 0));
    }, { nome: `asa_${l}_pontas_frente` });
  }
  return "asas ok";
};
