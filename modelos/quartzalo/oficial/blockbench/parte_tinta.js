// Quartzaló #013 v23 (do zero, 06/12/2026) — rampas e pintores. Ficha: modelos/referencias/013_quartzalo_ficha_galetario.png
// Paleta da ficha: creme #f7e3c9 · pêssego #e9c39a · ferrugem #a24a2c · marrom-escuro #6b3626 · vermelho #b8331d ·
// ouro #f2b33a · quartzo #ece6f0. Rampas de 5 tons (claro → escuro), passo de luminância ~14 (régua: salto ≤ 22).
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    mroxo: ["#d06a3e", "#b45632", "#984529", "#7a3721", "#5e2a19"],   // d6: ferrugem da ficha (crítico d5: #A24A2A/#7E3420)
    mlilas: ["#ffe8c2", "#ffd6a2", "#f9bf86", "#eda46c", "#d78a56"],   // v23 d2: creme-pêssego (no lado ×0,6 não acinzenta)
    mrosa: ["#f2d6aa", "#e2bd8a", "#cfa26d", "#b48455", "#946641"],   // creme-tostado (asa aberta, cauda)
    mcre2: ["#fff0d6", "#ffe2bc", "#f6cc9c", "#e6b07c", "#cc935e"],   // c: creme claro das foices (crítico b3)
    mfer2: ["#b85a34", "#a24a2a", "#7e3420", "#622818", "#4a1e12"],   // d6: ferrugem das foices
    mcreme: ["#ffdcb0", "#f8cc9c", "#eebb88", "#dca274", "#c08660"],   // e32: creme quente (crítico e31: garganta lia cinza)   // e12: mais saturado (sob a luz ×0,6 o creme sem cor lia cinza)   // e10: mais claro (o render escurece ×0,67 e o peito lia cáqui)   // e6: creme do peito (crítico e5)
    mcristal: ["#ffffff", "#e4d6fa", "#c4b2e6", "#9e8cc4", "#7a6a9a"],   // e6: cristal do geodo (miolo, faces, contorno)
    mcauda: ["#ffd29c", "#f9c48c", "#eeb07a", "#d89a66", "#b87c50"],   // e38: creme quente da ficha (lia cáqui)   // e18: pêssego (no jogo lia cáqui)   // e12: pêssego saturado   // e10: mais claro (lia cinza)   // d6: creme das foices
    mverm: ["#ff5a44", "#e03028", "#c02420", "#a01818", "#7a1010"],   // e6: barbela #E03028, base #A01818
    mbico: ["#ffd060", "#f2b83a", "#dc9e26", "#c88a1e", "#a06c12"],   // e32: ouro vivo (crítico e31: "mostarda")   // e6: bico #FFC828 / lado #E0A018 / baixo #C88410
    mquartzo: ["#f4ecf4", "#f8e6f0", "#e4cce8", "#ccb0dc", "#ac90c6"],   // e18: branco-rosado e lilás da ficha (lia cinza frio)   // d6: quartzo, lado #E8E0EE/#C8B8D8
    mveio: ["#fff4a0", "#ffe050", "#f0b830", "#c88a20", "#8f5f16"],   // e6: veio #FFE050
    mgeodo: ["#80493a", "#6e3d2f", "#5c3226", "#4a281e", "#381e16"],   // e8: marrom-escuro da ficha (a lente preta lia buraco/olho na asa)
    molho: ["#fff59a", "#f5c518", "#e9b223", "#5a2236", "#1a1010"],   // d6: olho #F5C518, pupila #1A1010
    mpata: ["#f8cc55", "#f2b231", "#d98e1c", "#b87314", "#8a540e"],   // pernas amarelas
    mgarra: ["#8a6a5a", "#6e5246", "#563e35", "#402e28", "#2e211d"],   // garras marrom-escuras
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = R.molho.slice(0, 3);              // os olhos amarelos brilham de leve no escuro (glowmask)
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["mroxo", "mlilas", "mpata", "mrosa", "mcreme"]);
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
  V.GRAO = [[/^(corpo|peito)$/, new Set(["mroxo", "mcreme"])], [/^cabeca$/, new Set(["mroxo"])]];   // e9: grão leve também no creme do corpo e no ferrugem da cabeça (régua: 25 % chapado)   // d11: grão leve só no ferrugem do corpo (sem ele a régua reprova área chapada; o creme fica limpo)
  // e3 (régua: 60 % da área em face chapada): plano não leva matéria nem grão (V.C), então os pintores de plano usam
  // V.pl: o tom quebrado vira traços de 2 tons vizinhos (V.mix) + 1 traço de 2 px com o tom de cima a cada ~6 px
  V.pl = (r, t, a, b) => { const q = hs2(Math.floor((a + (Math.floor(b) % 2)) / 2) + 0.37, Math.floor(b) + 11.3);
    const m = V.mix(Math.max(0, Math.min(4, t)), a, b); return [r, q < 0.16 && m >= 1 ? m - 1 : m, "liso"]; };
  V.SEM_MATERIA = /^(cabeca|bico|maxila|palpebra|crista|orelha|gravata|cauda|asa)/;   // v22: penas lisas, sem grão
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

  return "tinta ok";
};
