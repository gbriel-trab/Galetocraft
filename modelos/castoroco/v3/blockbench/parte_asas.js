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
    const j = Math.floor(16 - y), k = Math.floor(z + 5.5);   // v3h: y 6–14 · e26: asa em y 7–15 (as 2 fileiras de cima da e25 ficam de fora)
    // e24 (crítico 8: de perfil a asa era almofada retangular): o triângulo de baixo-frente (escada 1:1 de 4 px) e a quina
    // de cima-trás no marrom do lado do corpo — o laranja vira leque descendo para trás a 40°
    if (k + (9 - j) < 4 || (j === 0 && k >= 8) || (j === 1 && k === 9)) return L("cmarrom", 2 + (12 - y) * 0.15);
    // v3r (crítico 15: o veio diagonal lia TÁBUA): 3 fileiras de penas (j 2–3, 5–6, 8–9), cada uma com pontas de 2 px
    // caindo para trás e para baixo na fileira de baixo, e laranja escuro debaixo de cada fileira
    // v3s (as fileiras retas com traços liam TIJOLO): as fileiras descem 1 px a cada 4 para trás (leque caindo para trás),
    // a sombra embaixo de cada uma e a ponta de 2 px da pena de cima na quina de trás de cada degrau
    const jj = j - Math.floor(k / 4), ponta = k % 4 >= 2;
    if (jj <= 2) return L("casaL", jj <= 1 ? 0 : 1);
    if (jj === 3) return L("casaL", ponta ? 1 : 4);
    if (jj <= 5) return L("casaL", 2);
    if (jj === 6) return L("casaL", ponta ? 2 : 4);
    return L("casaL", 3);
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
    // v3h (fofo): colada no lado da bola larga (|x| 12–14, y 6–14), rolada 7,5° com o pé para DENTRO (fecha a bola embaixo)
    G(`asa_${l}_rol`, `asa_${l}`, [s * 12, 14, -0.5]);   // v3l: sem rolamento (a quina de cima lia prateleira)
    C(`asa_${l}_rol`, [s > 0 ? 11 : -13, 6, -5.5], [2, 8, 10], (f, x, y, z) => {
      if (f === fora) return pena(z, y);
      if (f === "north") {   // e23: a frente no mesmo desenho (coberteiras lisas, penas em degradê)
        const j = Math.floor(16 - y), i = Math.floor(Math.abs(x) - 11);
        if (j <= 2) return L("casa", 0);
        const w = (((j + i * 0.84) % 4) + 4) % 4;
        return L("casa", w < 1 ? 4 : j <= 4 ? 1 : j <= 6 ? 2 : 3);
      }
      if (f === "south") return L("casa", 2 + (y < 7 ? 1 : 0));
      if (f === "up") return L("casa", 1);
      if (f === "down") return L("casa", 3);
      return L("cmarrom", 1 + Math.floor((15 - y) / 3));   // dentro: 3 tons em faixas
    }, { nome: `asa_${l}` });
    // v3l: as pontas de lado saíram (mais uma camada empilhada); as penas ficam na pintura da asa
    // v3h: as pontas de frente saíram (ficavam dentro da bola larga; a pintura da asa já desce em penas)
  }
  return "asas ok";
};
