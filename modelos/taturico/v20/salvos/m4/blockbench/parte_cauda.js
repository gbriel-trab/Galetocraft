// Taturico #007 v20 — CAUDA ANELADA: um cone em 3 elos (6 → 4 → 2 de largura) que sai da face de TRÁS do casco, embaixo,
// sobe inclinado para trás e curva a ponta para a frente. Cada elo com 1 anel de ouro de 2 tx (ficha COSTAS: 3 anéis).
// c1 (crítico: "a cauda sumiu": de costas um toco de 2 u em cima, de perfil um galho quebrado em 3 pedaços): a base
// agora sai de y 6 na face de trás (z 12), o 1º elo 6 × 7 × 6 inteiro à mostra e inclinado 25° para trás; o 2º a 15°,
// o 3º a −10° (a ponta para a frente), cada um entrando 1 u no anterior. Ponta em y ~21 (ficha PERFIL ~22; ficha
// COSTAS: o cone ocupa ~30 % da largura, de y 6 para cima).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  // m4 (crítico m3: "rabo de escorpião", sai solto atrás com um trecho na horizontal; ficha PERFIL: o cone sai do alto
  // das costas, z 10–13, y 13–17, e sobe até y 22,5): a raiz em y 11–17, 3 u dentro do degrau 2 (o 1º elo fica quase
  // todo no casco), e só o 2º e o 3º elo aparecem acima do dorso, a ponta curvando para a frente
  G("cauda", "corpo", [0, 12, 8], R(10, 0, 0));
  G("cauda_2", "cauda", [0, 17, 8], R(-5, 0, 0));
  G("cauda_3", "cauda_2", [0, 21, 8], R(-30, 0, 0));
  // anel: pela altura do pixel no elo (y local, antes do giro); ouro em 2 fileiras, ferrugem no resto
  // m1 (prancha c3: de costas a cauda some no casco, só 1 anel de ouro por elo): anéis de 2 tx alternando ouro e
  // ferrugem escura em todo o cone (ficha COSTAS: as listras laranja e marrom do mesmo tamanho)
  // m1b (régua: salto 24 — as faces do elo, só com troca de anel, tinham degrau duro em toda troca): dentro de cada
  // anel, traços verticais de 2 tons vizinhos (coluna alternada, deslocada a cada anel): a troca dura fica só na beira
  const anel = (y0, ouro) => (f, x, y, z) => {
    const r = Math.floor(y - y0), o = ouro.includes(r);
    const col = Math.floor((f === "east" || f === "west" ? z : x) + 20), alt = (col + Math.floor(r / 2)) % 2;
    if (f === "down") return ["tcasco", 3.2];
    if (f === "up") return o ? ["tfaixa", 0.6, "liso"] : ["tcasco", 2.6, "liso"];
    if (o) return ["tfaixa", (f === "south" ? 0 : 1) + alt, "liso"];
    return ["tcasco", (f === "north" ? 2.6 : 2) + alt, "liso"];
  };
  C("cauda", [-3, 11, 5], [6, 6, 6], anel(11, [2, 3]), { nome: "cauda_base" });
  C("cauda_2", [-2, 17, 6], [4, 4, 4], anel(17, [0, 1]), { nome: "cauda_meio" });
  C("cauda_3", [-1, 21, 7], [2, 3, 2], anel(21, [0, 1]), { nome: "cauda_ponta" });
  return "cauda ok";
};
