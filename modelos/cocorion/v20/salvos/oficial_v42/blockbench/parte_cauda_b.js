// Cocórion #005 — CAUDA, variante B do teste A/B das penas (Estudo 7). Base igual à v30; as 3 penas largas viram um
// LEQUE de 5 penas ESTREITAS (1 plano = 1 pena, cheia, ponta recortada 1–2 px, sem contorno, miolo claro e beiras
// escuras) abrindo ~56°; a do meio em 2 elos (curva da foice). Continua CURTA e esmeralda (pedido do dono).
window.PARTE_cauda_b = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  G("cauda", "corpo", K.PIV.cauda);
  C("cauda", [-2.5, 18.5, 3.6], [5, 3.5, 3], K.liso("cverde", 3), { nome: "cauda_base" });
  // v38 (revisão: "de perfil vira bloco verde escuro"): penas 1 tom mais claras e a do meio com a foice mais longa e curva
  const V38 = window.COCORION_V38 === true;
  const pena = K.penaEstreita("cverde", V38 ? 0 : 1, { eixo: "j", raiz: "ini" });   // pendurada: raiz em cima, ponta embaixo
  // [x, largura, comprimento, guinada (leque), queda para trás]
  for (const [x, larg, L, guina, cai] of [[-1.2, 4.6, 12, -14, 58], [1.2, 4.6, 12, 14, 58], [-2, 4, 10, -28, 50], [2, 4, 10, 28, 50]]) {
    const g = `cauda_pena_${x < 0 ? "d" : "e"}${Math.abs(x) > 1.5 ? 1 : 0}`;
    G(g, "cauda", [x, 21, 5.4], [cai, guina, 0]);
    C(g, [x, 21 - L, 5.4 - larg / 2], [0, L, larg], pena, { nome: g });
  }
  // pena do meio em 2 elos: a 2ª dobra mais para baixo (curva de foice)
  G("cauda_pena_m0", "cauda", [0, 21.4, 5.6], [62, 0, 0]);
  C("cauda_pena_m0", [0, 13.4, 5.6 - 2.6], [0, 8, 5.2], K.penaEstreita("cverde", V38 ? 0 : 1, { eixo: "j", raiz: "ini", ponta: 0 }), { nome: "cauda_pena_m0" });
  G("cauda_pena_m1", "cauda_pena_m0", [0, 13.4, 5.6], [V38 ? 35 : 22, 0, 0]);
  const m1 = V38 ? 7.5 : 6;
  C("cauda_pena_m1", [0, 13.4 - m1, 5.6 - 2.2], [0, m1, 4.4], pena, { nome: "cauda_pena_m1" });
  return Cube.all.length;
};
"ok";
