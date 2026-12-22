// Morcegalo #010 v20 (05/12/2026, linha de produção, molde Cocórvolt) — rampas e pintores do galeto.
// Ficha: modelos/referencias/010_morcegalo_ficha_galetario.png. Paleta dos círculos da ficha:
// creme #f8e2bd · lilás #c9a9da · lavanda #9a78b2 · roxo #55264b · roxo-escuro #351a30 · carmim #c8243e ·
// magenta #c94d7e · malva #a47884. Rampas de 5 tons (claro → escuro), passo de luminância ~14 (régua: salto ≤ 22).
// Espinhocó #011 v20 — TINTA: rampas da ficha (paleta do canto: creme, laranja, 2 marrons, 2 vermelhos, 2 verdes)
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    emarrom: ["#a8623e", "#8e4f33", "#77412b", "#603424", "#4a281d"],   // corpo, alto da cabeça
    eesp: ["#8e3a33", "#7a2e2a", "#682c26", "#55231f", "#401a17"],   // e11 (crítico: malva desbotado; o vinho da ficha é mais escuro que o tronco)      // espinhos (marrom avermelhado da ficha)
    ecreme: ["#fff0d0", "#fad0a1", "#eebb88", "#d99c6c", "#b87a50"],   // peito, rosto, ponta dos espinhos (e6: o pêssego da ficha; lia bege-cinza)
    everde: ["#c4dc6c", "#a6c244", "#88a632", "#6a8628", "#4f671e"],    // folhas (e8, crítico: o sálvia tinha sat 0,34; a ficha #7f942b, 0,55)
    everdee: ["#56702f", "#435a25", "#33471c", "#253514", "#1a260e"],   // nervura e talo (e8: 1 degrau abaixo)
    ebico: ["#ffd25a", "#f6b52a", "#f0a81c", "#c8761a", "#9a5814"],     // bico e pernas (e16, crítico e15: amarelo-laranja saturado da ficha)
    eolho: ["#ffd27a", "#f5a63a", "#d9812a", "#3a2216", "#1a0f0a"],     // íris clara, íris, sombra, contorno, pupila
    everm: ["#ff6a52", "#e8402f", "#c92e26", "#a3221f", "#7c1919"],     // barbela
    egarra: ["#8a6a5a", "#6e5246", "#563e35", "#422e28", "#2e1f1b"],    // garras
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = [];
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["emarrom", "ecreme", "ebico"]);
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
  V.GRAO = [[/^(corpo|peito)/, new Set(["ecreme"])], [/^cabeca$/, new Set(["emarrom"])]];
  // e3 (régua: 60 % da área em face chapada): plano não leva matéria nem grão (V.C), então os pintores de plano usam
  // V.pl: o tom quebrado vira traços de 2 tons vizinhos (V.mix) + 1 traço de 2 px com o tom de cima a cada ~6 px
  V.pl = (r, t, a, b) => { const q = hs2(Math.floor((a + (Math.floor(b) % 2)) / 2) + 0.37, Math.floor(b) + 11.3);
    const m = V.mix(Math.max(0, Math.min(4, t)), a, b); return [r, q < 0.16 && m >= 1 ? m - 1 : m, "liso"]; };
  V.SEM_MATERIA = /^(cabeca|bico|maxila|palpebra|crista|barbela|bochecha)/;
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
