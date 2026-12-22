// Axococó #008 v20 — ASAS (lei 5: modeladas ABERTAS, em T; o idle as baixa até a pose da ficha).
// Ficha FRENTE e PERFIL: asas pequenas, rosa, caídas e um pouco abertas dos lados do corpo, de y ~11 a ~4: no alto as
// coberteiras lavanda e embaixo 4 penas rosa compridas com a ponta arredondada. Aberta: o plano da asa é vertical, de
// frente (x × y), estendido para fora a partir do ombro (|x| 6, y 10,5); as penas pendem para baixo do "braço".
// 3 planos por asa: coberteiras (lavanda), penas da frente (rosa) e penas de trás (rosa mais escuro, 1 pena deslocada).
window.PARTE_asas = function () {
  const { G } = PC, { C } = V;
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", x0 = s < 0 ? -13 : 6;
    G(`asa_${l}`, "corpo", [s * 7, 10.5, -1]);   // c1: pivô em |x| 7 (fechada, a asa fica rente ao flanco, fora do corpo de 6,5)
    // penas: 4 penas de 2 tx de largura e comprimentos 7/6/5/4 do lado de fora para dentro, ponta arredondada (cada
    // pena com a beira de luz de 1 tx e a divisa escura); u = distância do ombro (0…7)
    const penas = (desl, tomBase) => (f, x, y) => {
      const u = Math.abs(x) - 6 + desl, k = Math.floor(u / 2), c = u - 2 * k;
      if (u < 0 || k > 3) return null;
      const comp = [4, 5, 6, 7][k], fundo = 10.5 - comp;                 // a ponta desce mais nas penas de fora
      if (y < fundo) return null;
      if (y < fundo + 1 && (c < 0.5 || c > 1.5)) return null;            // ponta arredondada
      // c1 (crítico: "cortina cor de vinho"): rampa clara; a pena da frente em ffd3e3/ffb3cf, a de trás (só as
      // separações aparecem) em f590b6
      if (tomBase > 2) return ["arosa", 4];
      return ["arosa", (c < 1 ? 0.6 : 2) + (y < fundo + 1 ? 0.6 : 0)];
    };
    C(`asa_${l}`, [x0, 3, -1.2], [7, 8, 0], penas(0, 2), { nome: `asa_${l}_penas` });
    C(`asa_${l}`, [x0, 3, -0.8], [7, 8, 0], penas(1, 3), { nome: `asa_${l}_penas_tras` });
    // coberteiras lavanda (a beira de baixo em 3 escamas)
    C(`asa_${l}`, [x0, 7, -1.4], [7, 4, 0], (f, x, y) => {
      const u = Math.abs(x) - 6;
      if (u > 6) return null;
      const fundo = 8 + (Math.floor(u) % 2 ? 0 : 1) - u * 0.15;
      return y < fundo ? null : ["alav", y < fundo + 1 ? 2.6 : 1.6];
    }, { nome: `asa_${l}_cobertas` });
  }
  return "asas ok";
};
