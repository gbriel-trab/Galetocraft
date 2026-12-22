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
  const PETALAS = ["....XXXXX....", "....XXXXX....", "...XXXXXXX...", "X..XXXXXXX..X", "XX..XXXXX..XX",
    "XXX.XXXXX.XXX", ".XX.XXXXX.XX.", ".XX..XXX..XX.", "..X..XXX..X..", "......X......"];
  C("cauda", [-6.5, 5, 6.1], [13, 10, 0], pena(PETALAS, "fverm", 1.2)(-6.5, 15, "x"),
    { nome: "cauda_petalas", rot: R(-15, 0, 0), pivo: [0, 12, 1] });
  // VERMELHAS de perfil (11 × 10): para trás, 2 pontas
  // e23 (crítico 5: de perfil as pontas de 1 px liam varetas): 2 pontas de 3 px
  const VERM = ["XXXXX......", "XXXXXXXX...", "XXXXXXXXXX.", "XXXXXXXXXXX", "XXXXXXXXXX.", "XXXXXXX....",
    "XXXXXXXXXX.", "XXXXXXXXXXX", "XXXXXXXXX..", "XXXXX......"];
  for (const s of [-1, 1])
    // e19 (de costas as vermelhas subiam a y 19 e tapavam o crescente; na ficha o arco amarelo é o alto da cauda e o
    // vermelho fica embaixo dele, de perfil e de costas): 4 u mais baixas
    C("cauda", [s * 1.5, 5, 3], [0, 10, 11], pena(VERM, "fverm", 1.4)(3, 15),
      { nome: `cauda_vermelha_${s < 0 ? "d" : "e"}`, rot: R(-17.5, s * 15, 0), pivo: [s * 1.5, 10, 3] });   // e24: ponta de cima em y ≈ 13 no idle
  // ARCO AMARELO (histórico: e3–e9 arcos 12 × 10 = guidão, dragona, tiras; e10 crescente a 65° baixo e curto)
  // e25 (crítico 7: de costas o arco lia BEIRAL/chifre; a ficha de costas: um ARCO ∩ — as pontas baixas fora do corpo
  // em |x| ≈ 10, y ≈ 10, o alto no meio de trás em y ≈ 19–20; de perfil sobe da capa até a ponta alta atrás): TELHADO —
  // cada pena nasce do lado (|x| 8,5, y 10–13, z 3) e vai para trás e para DENTRO (guinada 32,5°) até o cume em
  // |x| ≈ 0,5, y 21, z ≈ 15,5, onde cai em gancho de 2 px; a ponta de fora cai 2 px para fora (como a ficha de costas);
  // faixa 3 → 4 → 3 → 2 px; amarelo claro (nada mais escuro que #e8a92c no render)
  const TOPO = [10, 12, 13, 14, 15, 16, 17, 18, 18, 19, 19, 20, 20, 21, 21, 21, 21, 20, 19];   // k −2 → 16
  const GROS = [1, 2, 3, 4, 4, 5, 5, 5, 5, 5, 4, 4, 4, 3, 3, 2, 2, 2, 2];   // e25b: 5 px no meio (de costas lia arame)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`cauda_arco_${l}`, "cauda", [s * 8.5, 11.5, 3], R(0, -s * 32.5, 0));
    C(`cauda_arco_${l}`, [s * 8.5, 8, 1], [0, 14, 19], (f, x, y, z) => {
      const k = Math.floor(z - 3), i = k + 2; if (i < 0 || i >= TOPO.length) return null;
      const t = TOPO[i], b = t - GROS[i]; if (y < b || y > t) return null;
      const deBaixo = y - b < 1, deCima = t - y < 1;
      // e25b: amarelo ACESO (rampa vluz, a da crista) — de lado a fouro virava mostarda
      return L("vluz", deBaixo ? 3 : deCima ? 1.6 : 2.2);
    }, { nome: `cauda_amarela_${l}` });
  }
  // FOICES ESCURAS (12 × 9): saem de baixo, para trás e para fora
  // e10: as foices com vão de 1 px liam pernas de aranha de frente; de volta à cunha da e9
  // e23 (crítico 5): 2 pontas de 3 e 2 px (as de 1 px liam vassoura)
  const ESC = ["XXXXXXXXXX..", "XXXXXXXXXXXX", "XXXXXXXXXXX.", "XXXXXXXX....", "XXXXXXXXXX..", "XXXXXXXXX...",
    "XXXXXX......", "XXXX........", "XX.........."];
  for (const s of [-1, 1])
    C("cauda", [s * 2.5, 2, 3], [0, 9, 12], pena(ESC, "fescuro", 1.2)(3, 11),   // e18 (crítico 4): y 2–10
      { nome: `cauda_escura_${s < 0 ? "d" : "e"}`, rot: R(-10, s * 35, 0), pivo: [s * 2.5, 9, 3] });
  return "cauda ok";
};
