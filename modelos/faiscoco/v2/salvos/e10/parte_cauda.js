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
  // 3 PONTAS vermelhas penduradas na traseira da massa (plano XY 7 × 5)
  const PONTAS = ["XXXXXXX", "XXXXXXX", ".XXXXX.", ".X.X.X.", "...X..."];
  C("cauda", [-3.5, 4, 6.05], [7, 5, 0], pena(PONTAS, "fverm", 1.4)(-3.5, 9, "x"),
    { nome: "cauda_pontas", rot: R(-15, 0, 0), pivo: [0, 12, 1] });
  // VERMELHAS de perfil (11 × 10): para trás, 2 pontas
  const VERM = ["XXXX.......", "XXXXXXX....", "XXXXXXXXXX.", "XXXXXXXXXXX", "XXXXXXXXX..", "XXXXXXXXXX.",
    "XXXXXXXXXXX", "XXXXXXXX...", "XXXXXX.....", "XXXX......."];
  for (const s of [-1, 1])
    C("cauda", [s * 1.5, 9, 3], [0, 10, 11], pena(VERM, "fverm", 1.4)(3, 19),
      { nome: `cauda_vermelha_${s < 0 ? "d" : "e"}`, rot: R(-12.5, s * 15, 0), pivo: [s * 1.5, 14, 3] });
  // ARCO AMARELO grosso (12 × 8): sobe da base, curva e cai na ponta; aberto 60° (de costas vai a |x| ≈ 10)
  // e4 (e3: de costas os arcos liam guidão reto): arco 12 × 10 que cai mais na ponta (até y 9), aberto 45°
  const AMAR = ["..XXXXX.....", ".XXXXXXXX...", "XXXXXXXXXX..", "XXXXXXXXXXX.", "XXXooooXXXXX", "XXo....ooXXX",
    "Xo.......XXX", ".........XXX", "..........XX", "...........X"];
  for (const s of [-1, 1])
  // e8 (crítico e7: de frente os arcos saíam por cima dos ombros = "dragona"): abertos ±30°, 2 u mais baixos e a
  // ponta 20° para baixo (ficha de frente: nenhum amarelo para fora da capa)
  // e9 (crítico 2: caídos, os arcos penduravam atrás das pernas e de costas viravam tiras): de volta SUBINDO 12,5°
  // (e7), a raiz no topo da massa logo abaixo da barra da capa e 2 u atrás das costas dela, abertos ±40°; a ponta de
  // fora cai 3 px (a meia-lua de costas)
  // (o topo do arco fica em y ≈ 17, abaixo do ombro da capa: de frente não aparece amarelo por cima dela)
  // e10 (crítico 3: de costas o crescente sumia): os 2 arcos formam UM crescente de 20 u — raiz em |x| 1 / z +5,
  // abertos 65°, meia-lua de y 11 no meio a y 17 em |x| 10; beira de baixo 1 tom mais escura, ponta clara
    C("cauda", [s * 1, 7, 5], [0, 10, 10], (f, x, y, z) => {
      const k = Math.floor(z - 5), kc = k + 0.5; if (k < 0 || k > 9) return null;
      const b = 11 + 0.06 * kc * kc, t = Math.min(17, b + 3 - kc * 0.1);
      if (y < b || y > t) return null;
      return L("fouro", (y - b < 1 ? 2.2 : 1) + (k < 3 ? 0.6 : 0) + (k === 9 && t - y < 1 ? -1 : 0));
    }, { nome: `cauda_amarela_${s < 0 ? "d" : "e"}`, rot: R(0, s * 65, 0), pivo: [s * 1, 12, 5] });
  // FOICES ESCURAS (12 × 9): saem de baixo, para trás e para fora
  // e10: as foices com vão de 1 px liam pernas de aranha de frente; de volta à cunha da e9
  const ESC = ["XXXXXXXXX...", "XXXXXXXXXXXX", "XXXXXXXXX...", "XXXXXXXXXX..", "XXXXXXXX....", "XXXXXX......",
    "XXXX........", "XXX.........", ".X.........."];
  for (const s of [-1, 1])
    C("cauda", [s * 2.5, 4, 3], [0, 9, 12], pena(ESC, "fescuro", 1.2)(3, 13),
      { nome: `cauda_escura_${s < 0 ? "d" : "e"}`, rot: R(-10, s * 35, 0), pivo: [s * 2.5, 11, 3] });
  return "cauda ok";
};
