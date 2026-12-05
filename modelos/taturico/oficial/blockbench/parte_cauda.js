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
  // m11b (crítico m10: cauda MENOR que a ficha, de costas "chaminé", de perfil "escadinha"; ficha PERFIL: cone 8 → 2
  // que sai de baixo do casco e passa ~2,5 u do alto dele, a ponta virando para a frente): base 8 × 6 × 5 com 4,5 u
  // fora da parede (z 10…15, y 6–12), 6 → 4 → 2, 10° + 10° para trás, ponta −30° (para a frente)
  G("cauda", "corpo", [0, 6, 13]);
  // m12 (crítico m11: a ponta só 3 u acima do casco, a ficha pede ~0,20 H; em "C" para a frente): o meio 20° para trás
  // (desgruda da parede), o alto 7 u e −10° (volta), a ponta −35°: chega a y ~26
  G("cauda_2", "cauda", [0, 12, 13], R(20, 0, 0));
  G("cauda_3", "cauda_2", [0, 17, 13], R(-10, 0, 0));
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
    // m15 (crítico m14: xadrez ffc27a/fdae58 nos anéis, "bolo de andares"): sem a alternância — a linha de cima do anel
    // ffc27a, a de baixo fdae58; a ferrugem 963b27 lisa
    // m16 (crítico m15: o ffc27a no meio virava "etiqueta"): o claro só nas 2 colunas do lado da luz
    if (o) { const cima = r === Math.max(...ouro), luz = (f === "south" || f === "north") && x > hw - 4;   // (de costas a esquerda da foto é +x)
      return ["tfaixa", luz ? (cima ? 0 : 1) : cima ? 1 : 2, "liso"]; }
    return ["tcasco", f === "north" ? 3.4 : 3, "liso"];   // m11b: ferrugem ~2 tons abaixo das costas   // m5d: de lado mais claro (sumia no dorso escuro)
  };
  // m6: 3 anéis laranja de 2 tx com ferrugem de 2–3 tx entre eles (os filetes liam "gaveta")
  C("cauda", [-4, 6, 10], [8, 6, 5], anel(6, [3, 4], 4), { nome: "cauda_base" });          // y 6–12, laranja 9–11
  C("cauda_2", [-3, 12, 11], [6, 5, 4], anel(12, [1, 2], 3), { nome: "cauda_meio" });     // y 12–17, laranja 13–15
  C("cauda_3", [-2, 17, 11.5], [4, 7, 3], anel(17, [4, 5], 2), { nome: "cauda_alto" });   // y 17–24, laranja 21–23 (m14: acima da caixa no 3/4)
  C("cauda_3", [-1, 24, 12], [2, 2, 2], anel(24, []), { nome: "cauda_ponta", rot: R(-35, 0, 0), pivo: [0, 24, 13] });
  return "cauda ok";
};
