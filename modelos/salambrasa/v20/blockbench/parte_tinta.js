// Salambrasa #012 v20 — TINTA: rampas da ficha (paleta do canto: 2 vinhos, 2 vermelhos, 2 laranjas, 2 amarelos)
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    smarrom: ["#7a4150", "#6e3747", "#5b2f3c", "#4d293b", "#3a1d2c"],   // corpo, cabeça, patas, cauda: AMEIXA medida na ficha (e8, crítico: o vinho saía marrom-tijolo)
    sverm: ["#e0583f", "#c8452f", "#a83628", "#8a2a22", "#6e211c"],     // barriga, peito, crista
    schama: ["#ffd84a", "#ffc23a", "#f59a2a", "#e8601f", "#c2341f"],    // gola, chama da cauda, manchas (e8: sem o creme, ponta #ffc23a)
    sbico: ["#ffd860", "#f0c040", "#e0a81e", "#b88514", "#8a6010"],   // e11 (crítico e10): o ouro #e0a81e da ficha     // bico (e8, crítico: saía mostarda e marrom)
    solho: ["#ffe27a", "#ffd23a", "#d99a2a", "#3a1810", "#1a0a08"],     // íris clara, íris, sombra, sobrancelha, pupila
    sbarb: ["#ff6a52", "#e8402f", "#c92e26", "#a3221f", "#7c1919"],     // barbela
    sgarra: ["#fbf0c8", "#f3e2b0", "#d9bf86", "#b08f58", "#8a6a3a"],    // garras creme-ouro (e8→e9, crítico: o amarelo vivo em listra lia pente)
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = R.schama.slice(0, 3);              // a gola, a chama e as manchas brilham (glowmask)
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["smarrom", "sverm"]);
  const hs2 = (i, j) => { const q = Math.sin(i * 12.9898 + j * 78.233) * 43758.5453; return q - Math.floor(q); };
  V.hs2 = hs2;
  V.materia = (r, t, f, i, j, w, h) => {
    if (h >= 6) t += (j / (h - 1) - 0.5) * Math.min(1.4, h / 6);
    const b = Math.floor(t), fr = t - b;
    if (fr < 0.2) return [r, b];
    if (fr > 0.8) return [r, b + 1];
    const lin = Math.floor((j + 7 * hs2(i, 3.1)) / 3);
    return [r, hs2(i, lin) < (fr - 0.2) / 0.6 ? b + 1 : b];
  };
  V.loc = (de, tam, fn, mat = false, grao = null) => (f, i, j, w, h) => {
    let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2;
    if (f === "north") { x = de[0] + i + 0.5; z = de[2]; }
    else if (f === "south") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + tam[2]; }
    else if (f === "east") { x = de[0]; z = de[2] + (w - 1 - i) + 0.5; }
    else if (f === "west") { x = de[0] + tam[0]; z = de[2] + i + 0.5; }
    else if (f === "up") { x = de[0] + i + 0.5; z = de[2] + j + 0.5; y = de[1] + tam[1]; }
    else { x = de[0] + i + 0.5; z = de[2] + (h - 1 - j) + 0.5; y = de[1]; }
    const r = fn(f, x, y, z);
    if (!r) return null;
    let m = r;
    if (mat && r[2] !== "liso" && V.MATERIA.has(r[0]) && (mat !== "oculta" || f === "up" || f === "down" || f === "south")) m = V.materia(r[0], r[1], f, i, j, w, r[2] === "dither" ? 0 : h);
    if (grao && grao.has(m[0]) && r[2] !== "liso") return T(m[0], (r[2] === "dither" ? V.graoClaro : V.grao)(Math.round(m[1]), i, j));
    return T(m[0], m[1]);
  };
  V.grao = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    if (q >= 0.2) return t;
    const sobe = hs2(j + 5.1, Math.floor((i + (j % 2)) / 2)) < 0.5;
    if (sobe && t - 1 >= 1) return t - 1;
    if (t + 1 <= 3) return t + 1;
    return t - 1 >= 1 ? t - 1 : t;
  };
  V.graoClaro = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    return q < 0.2 && t - 1 >= 0 ? t - 1 : t;
  };
  V.GRAO = [[/^(corpo|peito|pescoco|cauda)/, new Set(["smarrom"])], [/^cabeca$/, new Set(["smarrom"])]];
  // e3 (régua: 60 % da área em face chapada): plano não leva matéria nem grão (V.C), então os pintores de plano usam
  // V.pl: o tom quebrado vira traços de 2 tons vizinhos (V.mix) + 1 traço de 2 px com o tom de cima a cada ~6 px
  V.pl = (r, t, a, b) => { const q = hs2(Math.floor((a + (Math.floor(b) % 2)) / 2) + 0.37, Math.floor(b) + 11.3);
    const m = V.mix(Math.max(0, Math.min(4, t)), a, b); return [r, q < 0.16 && m >= 1 ? m - 1 : m, "liso"]; };
  V.SEM_MATERIA = /^(cabeca|bico|maxila|palpebra|crista|barbela|gola)/;
  V.C = (osso, de, tam, fn, o) => PC.C(osso, de, tam, V.loc(de, tam, fn,
    Math.min(...tam) === 0 || (o && o.semMateria) ? false : V.SEM_MATERIA.test(osso) ? "oculta" : true,
    Math.min(...tam) === 0 ? null : ((V.GRAO.find(([re]) => re.test(osso)) || [])[1] || null)), o);
  // MISTURA em traços verticais (para as faces sem matéria: rosto, planos): o tom quebrado vira 2 tons vizinhos
  V.mix = (t, a, b) => {
    const f = Math.floor(t), fr = t - f;
    if (fr < 0.2) return f;
    if (fr > 0.8) return f + 1;
    const i = Math.floor(a), lin = Math.floor((Math.floor(b) + 7 * hs2(i, 3.1)) / 3);
    return hs2(i, lin) < (fr - 0.2) / 0.6 ? f + 1 : f;
  };
  // c1 (régua: salto de luz 25 — rosto chapado em volta do olho de alto contraste): TRAÇO de matéria, colunas
  // alternadas de 2 tons vizinhos deslocadas a cada 2 fileiras (traços verticais de 2 px, nada de ruído solto)
  V.traco = (c, r) => (Math.floor(c) + Math.floor(r / 2)) % 2;
  V.liso = (r, t = 2) => () => [r, t];
  // MANCHA ACESA oval (e5, crítico: as manchas liam retângulo chapado): [centro a, centro b, meia-largura, meia-altura]
  // com o centro num centro de pixel; 5 × 3 com wa 2,5 e wb 1,5; miolo amarelo e borda laranja
  V.mancha = (L, a, b) => {
    for (const [ca, cb, wa, wb] of L) {
      const q = ((a - ca) / wa) ** 2 + ((b - cb) / wb) ** 2;
      if (q < 1) return ["schama", q < 0.2 ? 1 : 2, "liso"];
    }
    return null;
  };
  // e8→e9 (crítico: a oval 5 × 3 com miolo em cruz lia janela acesa): LENTE inclinada 5 × 2, miolo amarelo e pontas
  // laranja: [a0, b0 (beira de cima), espelha]; i = a − a0 (0…4), j = b0 − b (0…1)
  V.LENTE = [".oo..", "oYYo."];   // e14 (crítico e13: lia cruz): cúpula 4 × 2   // e12: anel laranja-escuro   // e11 (crítico e10: as lentes tortas liam raio): oval
  V.lente = (L, a, b) => {
    for (const [a0, b0, esp] of L) {
      const i = Math.floor(a - a0), j = Math.floor(b0 - b);
      if (i < 0 || i > 4 || j < 0 || j > 1) continue;
      const ch = V.LENTE[esp ? 1 - j : j][i];
      if (ch === "Y") return ["schama", 1, "liso"];   // e9: tons 1/3 (com 0/2 o salto de luz passou do teto)
      if (ch === "o") return ["schama", 3, "liso"];
    }
    return null;
  };
  V.face = (r, t = 2) => f => [r, f === "up" ? t - 1 : f === "down" ? t + 1 : f === "south" ? t + 0.6 : t];
  V.mapa = (linhas, xEsq, yTopo) => (x, y) => {
    const i = Math.floor(x - xEsq), j = Math.floor(yTopo - y);
    if (j < 0 || j >= linhas.length || i < 0 || i >= linhas[j].length) return null;
    return linhas[j][i];
  };
  // giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás):
  // rx > 0 leva o topo para trás; ry > 0 leva o +x para a frente; rz > 0 leva o topo para −x (sinais medidos 03/12)
  V.SG = window.V_SG || { x: -1, y: 1, z: -1 };
  V.R = (a, b, c) => [V.SG.x * a, V.SG.y * b, V.SG.z * c];

  // V.orienta(d, n0): o giro (sistema do modelo, ZYX, X primeiro) que leva o +y local do plano para d e a normal (+z
  // local) para n0 tirado o que for paralelo a d; devolve também os eixos (x' é a largura do plano)
  V.orienta = (d, n0) => {
    const nz = (v) => { const l = Math.hypot(v[0], v[1], v[2]); return v.map((c) => c / l); };
    const dot = (p, q) => p[0] * q[0] + p[1] * q[1] + p[2] * q[2];
    const cr = (p, q) => [p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]];
    const y = nz(d), k = dot(n0, y), z = nz(n0.map((c, i) => c - k * y[i])), x = cr(y, z);
    const g = (v) => Math.round((v * 180) / Math.PI / 2.5) * 2.5;
    return { rot: [g(Math.atan2(y[2], z[2])), g(Math.asin(Math.max(-1, Math.min(1, -x[2])))), g(Math.atan2(x[1], x[0]))], x, y, z };
  };
  return "tinta ok";
};
