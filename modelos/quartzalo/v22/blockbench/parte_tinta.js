// Morcegalo #010 v20 (05/12/2026, linha de produção, molde Cocórvolt) — rampas e pintores do galeto.
// Ficha: modelos/referencias/010_quartzalo_ficha_galetario.png. Paleta dos círculos da ficha:
// creme #f8e2bd · lilás #c9a9da · lavanda #9a78b2 · roxo #55264b · roxo-escuro #351a30 · carmim #c8243e ·
// magenta #c94d7e · malva #a47884. Rampas de 5 tons (claro → escuro), passo de luminância ~14 (régua: salto ≤ 22).
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    mroxo: ["#d98f5c", "#c37345", "#a75b37", "#88462a", "#68341f"],   // v22: ferrugem quente e clara da ficha   // v21: ferrugem mais clara (a v20 lia escura)   // Quartzaló: marrom-ferrugem do corpo
    mlilas: ["#ffe4b0", "#ffd08c", "#f5b770", "#e49b58", "#c98044"],   // a4: pêssego mais saturado (na sombra lia cinza)   // v22: creme-pêssego luminoso (a v21 lia bege-cinza)   // e6: pêssego quente (crítico e5)   // creme-pêssego do peito, rosto e cauda (e5: o creme frio lia cinza)
    mrosa: ["#f2d6aa", "#e2bd8a", "#cfa26d", "#b48455", "#946641"],   // creme-tostado (asa aberta, cauda)
    mcre2: ["#fff0d6", "#ffe2bc", "#f6cc9c", "#e6b07c", "#cc935e"],   // c: creme claro das foices (crítico b3)
    mfer2: ["#a54a2c", "#8e3b22", "#76301c", "#5e2616", "#471c10"],   // c: ferrugem forte das foices
    mverm: ["#ff6a52", "#e8483a", "#cc3328", "#a82620", "#821b18"],   // barbela
    mbico: ["#f8cc55", "#f2b231", "#d98e1c", "#b87314", "#8a540e"],   // bico amarelo
    mquartzo: ["#f4f0f8", "#e6dcf0", "#c9b8dc", "#b09cc8", "#9482b0"],   // cristais de quartzo
    mveio: ["#fff2a0", "#ffd84a", "#f0b830", "#c88a20", "#8f5f16"],    // veios elétricos dourados
    mgeodo: ["#7a4733", "#633828", "#4e2b20", "#3b2018", "#2a1610"],   // a mancha escura da asa (geodo)
    molho: ["#fff59a", "#ffdc3c", "#e9b223", "#5a2236", "#1d0c16"],     // íris clara, íris, sombra da íris, contorno, pupila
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
  V.MATERIA = new Set(["mroxo", "mlilas", "mpata", "mrosa"]);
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
  V.GRAO = [[/^(corpo|peito|asa_fechada)/, new Set(["mroxo", "mlilas"])], [/^cabeca$/, new Set(["mroxo"])], [/^(coxa|canela)_/, new Set(["mroxo", "mpata"])]];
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
