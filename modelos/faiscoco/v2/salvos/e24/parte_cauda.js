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
  for (const s of [-1, 1])
    // (e18–e23: 1 pena de 13 u a 40° caindo para a ponta — lia ombreira de costas e "rabo caído" de perfil)
    // e24 (crítico 6: "o rabo caiu de novo"; a ficha de perfil: o arco amarelo SOBE da capa e a ponta fica alta, y ≈ 18,
    // em z ≈ 13): faixa de 4 px que sobe da raiz (y 15–19) ao alto (y 17,5–21,5 em k 7) e afina na ponta (y 17–19); o
    // plano fica num osso guinado 40° (e24d: deitado 30° lia BEIRAL de costas → sem rolagem; no alto da capa lia CHIFRE
    // de costas → 3 u abaixo: raiz y 12–16 sob a barra da capa, alto y 19,5, ponta y 16–18)
    { const l = s < 0 ? "d" : "e";
      G(`cauda_arco_${l}`, "cauda", [s * 1, 14, 2.5], R(0, s * 40, 0));
      C(`cauda_arco_${l}`, [s * 1, 12, 2.5], [0, 8, 13], (f, x, y, z) => {
        const k = Math.floor(z - 2.5), kc = k + 0.5; if (k < 0 || k > 12) return null;
        const lin = (P) => { for (let i = 1; i < P.length; i++) if (kc <= P[i][0]) { const [a0, v0] = P[i - 1], [a1, v1] = P[i];
          return v0 + (v1 - v0) * (kc - a0) / (a1 - a0); } return P[P.length - 1][1]; };
        const t = lin([[0, 16], [3, 18.5], [6, 19.5], [9, 19], [11.5, 18], [13, 18]]), b = t - (kc > 10 ? 4 - (kc - 10) * 0.8 : 4);
        if (y < b || y > t) return null;
        return y - b < 1 ? L("fouro", 2.4) : L("fouro", t - y < 1 ? 0 : t - y < 2 ? 0.4 : 1);   // e24d: 1 tom mais claro (de lado virava oliva)
      }, { nome: `cauda_amarela_${l}` }); }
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
