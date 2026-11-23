// Cocórion #005 — GOLA, variante B do teste A/B das penas (Estudo 7). Pescoço e anel iguais à v30; as lapelas, as
// abas dos ombros e o V das costas viram TIRAS ESTREITAS (1 plano = 1 pena, cheia, recorte de 1–2 px na ponta,
// sem contorno) em leques de 2–3 abrindo ~65°, por cima do anel (receita do Cobblemon: Torchic, Blaziken).
window.PARTE_gola_b = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  G("pescoco", "corpo", K.PIV.pescoco);
  C("pescoco", [-2.5, 33.5, -3.2], [5, 3, 5], K.liso("cbranco", 2), { nome: "pescoco" });
  C("pescoco", [-5, 32.5, -4.2], [10, 2.5, 8.4], K.liso("cbranco", 0), { nome: "gola" });
  // pena pendurada (raiz em cima): plano de frente [larg, comp, 0]
  const desce = K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "ini" });
  // LAPELAS: 2 penas por lado penduradas na frente do anel, as pontas fechando para o meio (V que mostra o peitoral)
  for (const s of [-1, 1])
    for (const [x, larg, L, gira] of [[3.2, 3, 7.5, 16], [5, 2.6, 6, 30]])
      C("pescoco", [s * x - larg / 2, 34.6 - L, -4.4], [larg, L, 0], desce,
        { nome: `gola_lapela_${s > 0 ? "e" : "d"}_${x < 4 ? 0 : 1}`, rot: [-6, 0, -s * gira], pivo: [s * x, 34.6, -4.4] });
  // ABAS DOS OMBROS: 2 penas deitadas por lado (plano y = 0), da beira do anel para fora, caindo sobre o ombro verde
  const deita = (s) => K.penaEstreita("cbranco", 0, { eixo: "i", raiz: s > 0 ? "ini" : "fim" });
  for (const s of [-1, 1])
    for (const [z, larg, L, abre] of [[-1.6, 3, 9, -10], [1.4, 3, 8, 12]])
      C("pescoco", [s > 0 ? 4.4 : -4.4 - L, 34.4, z - larg / 2], [L, 0, larg], deita(s),
        { nome: `gola_aba_${s > 0 ? "e" : "d"}_${z < 0 ? 0 : 1}`, rot: [0, s * abre, s * 24], pivo: [s * 4.4, 34.4, z] });
  // V DAS COSTAS: 3 penas penduradas atrás, a do meio comprida, as de fora fechando para o meio
  for (const [x, larg, L, gira] of [[0, 3.4, 9, 0], [-3.4, 3, 7.5, -24], [3.4, 3, 7.5, 24]])
    C("pescoco", [x - larg / 2, 35 - L, 4.35], [larg, L, 0], desce,
      { nome: `gola_costas_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [8, 0, gira], pivo: [x, 35, 4.35] });
  return Cube.all.length;
};
"ok";
