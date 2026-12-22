// Axococó #008 v20 — CAUDA-NADADEIRA: a nadadeira azul translúcida de axolote, uma onda que sai de trás do corpo, vai
// para trás e sobe curvando a ponta para a frente (ficha PERFIL: de z +4 a +12 atrás, ponta em y ~16; arte grande: sobe
// até perto da cabeça). Raiz em caixa (lavanda passando para o azul) + 1 plano de perfil com a silhueta da onda: beira
// de fora azul-clara (o brilho translúcido da ficha), meio azul, raiz azul fundo.
window.PARTE_cauda = function () {
  const { G } = PC, { C } = V;
  G("cauda", "corpo", [0, 7, 3]);
  G("cauda_ponta", "cauda", [0, 7, 7]);   // e6: a onda inteira num osso só (a emenda em z 9 abria no balanço)
  // e1: a raiz de 5 de largura com a face de trás azul lia um quadrado azul de costas: 3 de largura, lavanda
  // passando ao azul só no fim de cada lado
  C("cauda", [-1.5, 4, 2], [3, 5, 5], (f, x, y, z) => {
    if (f === "south") return ["alav", 3];
    if (z > 5.5) return ["aazul", 2.4];             // e5: a raiz escura lia uma caixa azul-marinho
    return ["alav", f === "up" ? 1.8 : 2.6];
  }, { nome: "cauda_raiz" });
  // e5 (ficha PERFIL de novo: a cauda é uma ONDA grossa — sai de trás do corpo embaixo, vai para trás, sobe e a crista
  // dobra para a frente, por cima das costas; por dentro é azul-clara translúcida, por fora azul fundo). Desenhada por
  // ângulo em volta de (z 9,5, y 10,5): de −150° (a raiz, junto do corpo) passando por baixo (−90°), por trás (0°) e por
  // cima (90°) até a ponta em 140°; raio de fora 7,5, de dentro 2,5 (faixa de 5), que fecha na ponta
  // c1 (crítico: o C oco colado na nuca lia "alça de caneca"): o miolo é pintado (azul-claro translúcido da ficha) e
  // a ponta de cima foi cortada (para em t 122°, ~3 u atrás da cabeça)
  const ONDA = (z, y) => {
    const dz = z - 8.5, dy = y - 11.5, r = Math.hypot(dz, dy);
    let t = Math.atan2(dy, dz) * 180 / Math.PI;
    if (t > 160) t -= 360;
    if (t < -135 || t > 122) return null;
    const rout = t > 100 ? 7.5 - (t - 100) / 22 * 2.5 : 7.5;
    if (r >= rout) return null;
    if (r >= rout - 1) return 3;                 // beira de fora, azul fundo
    if (t < -115) return 2.6;                    // a raiz
    if (r < 2.5) return 0;                       // o miolo, translúcido
    return r < 4.5 ? 0.6 : r < 5.8 ? 1.2 : 2;
  };
  const pinta = (zMin, zMax) => (f, x, y, z) => {
    if (z < zMin || z >= zMax) return null;
    const t = ONDA(z, y);
    return t === null ? null : ["aazul", t];
  };
  // m2 (crítico: de costas a onda de quina virava um fio azul cortando as costas): 2 planos em V estreito (±8°), que de
  // costas abrem uma barbatana de 3–4 tx (+1 peça: muda a silhueta)
  for (const s of [-1, 1])
    C("cauda_ponta", [0, 4, 2], [0, 16, 15], pinta(2, 17), { nome: `cauda_onda_${s < 0 ? "d" : "e"}`, rot: V.R(0, s * 8, 0), pivo: [0, 7, 3] });
  return "cauda ok";
};
