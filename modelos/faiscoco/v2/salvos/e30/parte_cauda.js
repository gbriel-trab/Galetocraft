// Faíscocó #015 v2 — CAUDA em leque compacto subindo para trás (ficha perfil: arco AMARELO em cima, VERMELHAS no
// meio até z ≈ 13, foices ESCURAS embaixo até z 14; de costas: os 2 arcos amarelos abrem até |x| ≈ 10 com a ponta
// caindo, as vermelhas pendem no meio em 3 pontas até y ≈ 5, as escuras saem por baixo dos lados).
// e2 (e1: arcos finos = chifres de costas, vermelhas sumidas): MASSA vermelha 7 × 7 × 5 no uropígio com as 3 pontas
// penduradas atrás; arcos amarelos grossos e baixos (topo y 19), abertos 60°.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 14, 2]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  C("cauda", [-3.5, 8, 1], [7, 7, 5], (f, x, y, z) => {
    if (f === "down") return L("fescuro", 2.4);
    if (f === "south") { const v = (Math.abs(x) + (15 - y) * 0.7) % 2.5 < 0.8; return L("fverm", 1.3 + (15 - y) * 0.12 + (v ? 0.7 : 0)); }
    const q = (Math.floor(z / 2) + Math.floor(y)) % 3 === 0 ? 0.5 : 0;
    return y < 10 ? L("fescuro", 1.6 + q) : L("fverm", 1.2 + (15 - y) * 0.15 + q);
  }, { nome: "cauda_massa", rot: R(-15, 0, 0), pivo: [0, 12, 1] });
  const pena = (mapa, rampa, base) => (z0, ytopo, eixo) => (f, x, y, z) => {
    const k = Math.floor((eixo === "x" ? x : z) - z0), j = Math.floor(ytopo - y), Ln = mapa[j];
    if (!Ln || Ln[k] === "." || Ln[k] === undefined) return null;
    const borda = !mapa[j + 1] || mapa[j + 1][k] === "." || mapa[j + 1][k] === undefined;
    return V.pl(rampa, base + (borda ? 0.9 : 0) + (Ln[k] === "o" ? 0.9 : 0), k, j);
  };
  // e18: 3 PÉTALAS vermelhas de costas (a ficha: a do meio grande em ponta descendo a y ≈ 6,5, 2 de lado em folha
  // apontando para baixo e para fora, debaixo do crescente) — plano XY 13 × 10 colado atrás da massa
  // e27 (crítico 9: de costas "avental" — as pétalas penduradas retas, as laterais por DENTRO das foices; a ficha: as
  // laterais abrem POR FORA, ponta em |x| 8,5, y 7, e as foices escuras aparecem entre elas e a do meio): plano 17 × 7
  // (no mundo y ≈ 6–13 depois dos −15°), pétala do meio ±2,5 de y 12,5 a 6, vazio em |x| 2,5–5 abaixo de y 10,
  // laterais em |x| 5,5–8,5 com a ponta em y 7; vinco (o) entre a do meio e as de lado
  const PETALAS = ["....XXXXXXXXX....", "..XXXXoXXXoXXXX..", ".XXXXXoXXXoXXXXX.", "XXX...XXXXX...XXX",
    "XXX...XXXXX...XXX", "XX....XXXXX....XX", ".......XXX......."];
  C("cauda", [-8.5, 4.5, 6.1], [17, 7, 0], pena(PETALAS, "fverm", 1.2)(-8.5, 11.5, "x"),
    { nome: "cauda_petalas", rot: R(-15, 0, 0), pivo: [0, 12, 1] });
  // VERMELHAS de perfil (11 × 10): para trás, 2 pontas
  // e23 (crítico 5: de perfil as pontas de 1 px liam varetas): 2 pontas de 3 px
  const VERM = ["XXXXX......", "XXXXXXXX...", "XXXXXXXXXX.", "XXXXXXXXXXX", "XXXXXXXXXX.", "XXXXXXX....",
    "XXXXXXXXXX.", "XXXXXXXXXXX", "XXXXXXXXX..", "XXXXX......"];
  for (const s of [-1, 1])
    // e19 (de costas as vermelhas subiam a y 19 e tapavam o crescente; na ficha o arco amarelo é o alto da cauda e o
    // vermelho fica embaixo dele, de perfil e de costas): 4 u mais baixas
    C("cauda", [s * 1.5, 5, 3], [0, 10, 11], pena(VERM, "fverm", 1.4)(3, 15),
      { nome: `cauda_vermelha_${s < 0 ? "d" : "e"}`, rot: R(-17.5, 0, 0), pivo: [s * 1.5, 10, 3] });   // e28 (crítico 10): sem guinada — de costas viram linha e o ∩ aparece inteiro   // e24: ponta de cima em y ≈ 13 no idle
  // ARCO AMARELO (histórico: e3–e9 arcos 12 × 10 = guidão, dragona, tiras; e10 crescente; e25 telhado em 2 penas
  // guinadas = "suspensório" de costas, crítico 8)
  // e26 (crítico 8, item 4, conferido na ficha de costas amostrada a 1 u): de COSTAS um arco ∩ — alto em y 18 no meio
  // (|x| ≤ 4), 17 em |x| 4–6, 16 em 6–8, 15 em 8–9, ponta em y 12 em |x| ≈ 9,5; faixa de 3 u e 2 nas pontas, por cima da
  // barra da capa — num plano XY atrás da capa (z 6: na frente da massa e das pétalas, que sobem a y ≈ 16 em z ≈ 5,1); de PERFIL uma pena só em x 0, de y 17 a 21 por 10 u atrás do
  // corpo (z 3 → 13), o alto em z 6–9 e a ponta curvando 1 u para cima. Planos cruzados: cada um some de quina na
  // vista do outro.
  // e27 (crítico 9: o arco lia CABIDE — reto com degrau de 90°; a ficha: crescente ∩ grosso no meio, 1 u mais baixo):
  // topo y 16 em |x| ≤ 4, 15 em |x| 5–6, 14 em |x| 7, 13 em 8, 12 na ponta |x| 9 (y 10–12); meio com 4 px, pontas 2
  // e29 (crítico 11: de costas o ∩ achatado lia PRATELEIRA/cinto; a ficha de costas cai 10,5 u em 21 de largura): topo
  // y 18 em |x| ≤ 3, 17 em |x| 5, 15,5 em 7, 13 em 9, ponta em |x| 10,5 → y 10; faixa de 3 u no meio e 2 na ponta
  // e30 (crítico 12: de costas uma ALÇA fina; a ficha é um crescente GORDO — 5,3 u no meio, 3,2 em |x| 6, 1,5 em 10):
  // faixa de 5 u em |x| ≤ 2, 4 em 3–4, 3 em 5–6, 2,5 em 7–8, 1,5 em 9–10 e ponta em |x| 11; topo y 18 · 17,5 · 16,5 ·
  // 15 · 13 em |x| 2 · 4 · 6 · 8 · 10
  const TOPO = [[0, 18], [2, 18], [4, 17.5], [6, 16.5], [8, 15], [10, 13], [11, 11.5]];
  const ESP = (a) => a <= 2 ? 5 : a <= 4 ? 4 : a <= 6 ? 3 : a <= 8 ? 2.5 : a <= 10 ? 1.5 : 1;
  const topo = (ax) => { for (let i = 1; i < TOPO.length; i++) if (ax <= TOPO[i][0]) { const [a0, v0] = TOPO[i - 1], [a1, v1] = TOPO[i];
    return v0 + (v1 - v0) * (ax - a0) / (a1 - a0); } return 9; };
  const ARCO = [...Array(11)].map((_, a) => { const t = topo(a + 0.5); return [t, t - ESP(a)]; });   // |x| a..a+1: [topo, base]
  // e27b (de costas o crescente 2 u mais baixo ficava ATRÁS da massa da cauda, que a −15° chega a z 6,4–6,9 em y 8–10,
  // e só as pontas apareciam): plano em z 7, à frente da massa e da raiz das pétalas (z 5–6), como a ficha (o crescente
  // passa por cima da raiz das pétalas)
  C("cauda", [-11, 8, 7], [22, 10, 0], (f, x, y) => {
    const a = Math.floor(Math.abs(x)), c = ARCO[a]; if (!c || y > c[0] || y < c[1]) return null;
    const deBaixo = y - c[1] < 1, deCima = c[0] - y < 1;
    return L("vluz", (deBaixo ? 3 : deCima ? 1.4 : 2.1) + (f === "south" ? 0 : 0.6));
  }, { nome: "cauda_arco" });
  const PLUMA = ["...XXXX....", "..XXXXXXX.X", "XXXXXXXXXXX", "XXXXXXXXXX.", "XXXXXX....."];   // y 21 → 16, k = z − 3
  C("cauda", [0, 16, 3], [0, 5, 11], (f, x, y, z) => {
    const k = Math.floor(z - 3), j = Math.floor(21 - y), Ln = PLUMA[j];
    if (!Ln || Ln[k] !== "X") return null;
    const fora = (kk, jj) => !PLUMA[jj] || PLUMA[jj][kk] !== "X";
    if (fora(k, j - 1)) return L("vluz", 1.4);
    if (fora(k, j + 1) || fora(k + 1, j)) return L("vluz", 3);
    return L("vluz", 2 + (j === 3 ? 0.4 : 0));
  }, { nome: "cauda_pluma" });
  // FOICES ESCURAS (12 × 9): saem de baixo, para trás e para fora
  // e10: as foices com vão de 1 px liam pernas de aranha de frente; de volta à cunha da e9
  // e23 (crítico 5): 2 pontas de 3 e 2 px (as de 1 px liam vassoura)
  // e26: guinada 35° → 25° (de costas abriam a |x| ≈ 12, saia/"avental"; a ficha de costas: escuras em |x| 2–8)
  const ESC = ["XXXXXXXXXX..", "XXXXXXXXXXXX", "XXXXXXXXXXX.", "XXXXXXXX....", "XXXXXXXXXX..", "XXXXXXXXX...",
    "XXXXXX......", "XXXX........", "XX.........."];
  for (const s of [-1, 1])
    C("cauda", [s * 2.5, 2, 3], [0, 9, 12], pena(ESC, "fescuro", 1.2)(3, 11),   // e18 (crítico 4): y 2–10
      { nome: `cauda_escura_${s < 0 ? "d" : "e"}`, rot: R(-10, s * 25, 0), pivo: [s * 2.5, 9, 3] });
  return "cauda ok";
};
