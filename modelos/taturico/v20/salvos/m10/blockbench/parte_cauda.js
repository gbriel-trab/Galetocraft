// Taturico #007 v20 — CAUDA ANELADA: um cone em 3 elos (6 → 4 → 2 de largura) que sai da face de TRÁS do casco, embaixo,
// sobe inclinado para trás e curva a ponta para a frente. Cada elo com 1 anel de ouro de 2 tx (ficha COSTAS: 3 anéis).
// c1 (crítico: "a cauda sumiu": de costas um toco de 2 u em cima, de perfil um galho quebrado em 3 pedaços): a base
// agora sai de y 6 na face de trás (z 12), o 1º elo 6 × 7 × 6 inteiro à mostra e inclinado 25° para trás; o 2º a 15°,
// o 3º a −10° (a ponta para a frente), cada um entrando 1 u no anterior. Ponta em y ~21 (ficha PERFIL ~22; ficha
// COSTAS: o cone ocupa ~30 % da largura, de y 6 para cima).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  // m5 (ficha COSTAS: cone listrado grande no meio das costas). m6 (crítico m5: "toco" de lado, some de costas): base e
  // meio 4 u para fora da parede, o alto 5 × 5 × 4 inclinado +15°, a ponta 3 × 3 × 3 enrolando −35° até y ~24
  // m7: as costas da esfera de voxel (z 11 em y 7–14, z 8 embaixo e em cima): a cauda encosta nelas, 3 u para fora
  // m9 (caixa única, costas em z 12; m10: 11): a cauda recua 3 u e sai das costas (ficha PERFIL: o cone fica atrás do casco)
  G("cauda", "corpo", [0, 5, 13]);
  // m9c (prancha m9: de costas a ponta passava do alto da caixa, "chaminé"): o cone curva mais para trás (12° + 30°),
  // a ponta fica na altura do alto do casco, atrás dele (ficha PERFIL: gancho para trás)
  G("cauda_2", "cauda", [0, 11, 13], R(12, 0, 0));
  G("cauda_3", "cauda_2", [0, 16, 12], R(40, 0, 0));   // m10b: 40° (de costas a ponta passava do alto da caixa)
  // anel: pela altura do pixel no elo (y local, antes do giro); ouro em 2 fileiras, ferrugem no resto
  // m1 (prancha c3: de costas a cauda some no casco, só 1 anel de ouro por elo): anéis de 2 tx alternando ouro e
  // ferrugem escura em todo o cone (ficha COSTAS: as listras laranja e marrom do mesmo tamanho)
  // m1b (régua: salto 24 — as faces do elo, só com troca de anel, tinham degrau duro em toda troca): dentro de cada
  // anel, traços verticais de 2 tons vizinhos (coluna alternada, deslocada a cada anel): a troca dura fica só na beira
  const anel = (y0, ouro, hw = 99) => (f, x, y, z) => {
    const r = Math.floor(y - y0), o = ouro.includes(r);
    const col = Math.floor((f === "east" || f === "west" ? z : x) + 20), alt = (col + Math.floor(r / 2)) % 2;
    if (f === "down") return ["tcasco", 3.2];
    if (f === "up") return o ? ["tfaixa", 0.6, "liso"] : ["tcasco", 2.6, "liso"];
    // m5b (prancha m5: de costas o cone na cor do casco sumia): a coluna de fora do elo escura (contorno), o ferrugem
    // 1 tom abaixo
    // m6 (crítico): as 2 colunas de fora de cada face mais escuras (contorno do cone)
    if ((f === "south" || f === "north") && Math.abs(x) > hw - 1) return o ? ["tfaixa", 3, "liso"] : ["tcasco", 4, "liso"];
    if ((f === "south" || f === "north") && Math.abs(x) > hw - 2) return o ? ["tfaixa", 2, "liso"] : ["tcasco", 3.4, "liso"];
    if (o) return ["tfaixa", (f === "south" ? 0 : 1) + alt, "liso"];
    return ["tcasco", (f === "north" ? 3.2 : f === "south" ? 2.6 : 1.8) + alt * 0.8, "liso"];   // m5d: de lado mais claro (sumia no dorso escuro)
  };
  // m6: 3 anéis laranja de 2 tx com ferrugem de 2–3 tx entre eles (os filetes liam "gaveta")
  C("cauda", [-4, 5, 10], [8, 6, 6], anel(5, [3, 4], 4), { nome: "cauda_base" });           // y 5–11, laranja 8–10
  C("cauda_2", [-3, 11, 10], [6, 5, 6], anel(11, [1, 2], 3), { nome: "cauda_meio" });     // y 11–16, laranja 12–14
  C("cauda_3", [-2.5, 16, 10], [5, 5, 4], anel(16, [1, 2], 2.5), { nome: "cauda_alto" });   // y 16–21, laranja 17–19
  C("cauda_3", [-1, 21, 11], [2, 2, 2], anel(21, []), { nome: "cauda_ponta", rot: R(-35, 0, 0), pivo: [0, 21, 12] });   // m10b: ponta 2³
  return "cauda ok";
};
