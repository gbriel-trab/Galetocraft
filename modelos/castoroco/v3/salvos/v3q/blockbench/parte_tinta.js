// Castorocó #017 v2 (do zero, 07/12/2026) — rampas e pintores. Ficha: modelos/referencias/017_castoroco_ficha_galetario.png
// Paleta da ficha (amostras): creme #fddaad · marrom #90442e · marrom-escuro #633327 · laranja #d56d3b ·
// vermelho #bb312e · amarelo #feba39 · oliva #9e8c31 / #c0aa38 · cauda #a06535. Rampas de 5 tons, tom 2 ≈ a ficha.
// e27 (régua: 51 cores de uso real, teto 50): tons quase iguais de rampas diferentes viraram um só (cbig = ccremeL,
// claranja = casa, cpata/cpataL, cvermL/cverm, ccaudaS/ccaudaB, contornos = cescuro).
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    ccreme: ["#fff3e0", "#ffe6c4", "#fdd6a6", "#eebc88", "#d29c68"],   // bochechas, barriga (ficha #fddaad)
    cmarrom: ["#b86a4c", "#a4563c", "#8e4430", "#743628", "#5a2a1e"],  // corpo, cabeça (ficha #90442e)
    cescuro: ["#7e4a3a", "#6a3c30", "#583026", "#46261e", "#321a16"],  // babador, costas, sobrancelha (ficha #633327)
    claranja: ["#f49a5e", "#e8763a", "#d8622e", "#b8502a", "#8e3e24"], // asas (ficha #d56d3b)
    cverm: ["#ff7a66", "#e83a30", "#c82e2a", "#a02628", "#781a20"],   // e25 (crítico 9: a crista saía #9b2926, a ficha #dd3a36): base #e83a30, luz #ff7a66
    cpata: ["#ffe070", "#ffcc4c", "#fcb636", "#e8961c", "#c07410"],    // bico, pés (ficha #feba39)
    cfolha: ["#c8b848", "#b0a03c", "#9d8b30", "#857828", "#6e6020"],   // e29 (crítico 12: #e4d65a lia PALHA; a ficha #9d8b30): luz #c8b848, base #9d8b30, nervura #6e6020
    cpa: ["#e8a060", "#c88850", "#ae723d", "#8e5a30", "#46261e"],      // e29 (crítico 12): pá #ae723d, veios #8e5a30, contorno #46261e, lados do miolo #e8a060 (render ×0,6)   // e25 (crítico 9): luz #f0e47a, base #e4d65a, nervura #b4a03a, contorno #7a6c24 só embaixo
    claranjaL: ["#ffb478", "#ffa060", "#ff7a38", "#d8622e", "#b04a22"],   // e17c: linha #d8622e (com #c4552a o salto de luz passava de 22)   // e17 (crítico 4): laranja dos LADOS, base #ff7a38, luz #ffa060, linha #c4552a
    cfolhaL: ["#e8ea92", "#d8da70", "#c6c85a", "#a9ad3e", "#8c9232"],      // e12: folha dos planos de lado
    ccauda: ["#d49c64", "#c08450", "#b07444", "#8e5a34", "#8a4630"],   // e17c: nervura #8e5a34, contorno #8a4630 (salto de luz)   // e17b: base #b07444 (o render escurece a pá tombada a ×0,65; crítico 4 pediu #a06838), beira de cima #b87848, nervura #7a4a2a, contorno #803828 —   // e9: lisa, nervura #7a4e2e, borda #6e4428   // cauda em pá (ficha #a06535)
    cdente: ["#ffffff", "#f4f4ee", "#e6e6ee", "#8a6a50", "#583026"],   // e24 (crítico 8): frente #ffffff, baixo #e6e6ee
    crosto: ["#fff4e0", "#fbe9c8", "#f1dcb4", "#d9bf92", "#bfa072"],   // e9: creme do rosto/bigode (crítico 2)   // incisivos
    cvermL: ["#ff7a66", "#ff6a58", "#e0443a", "#b02c28", "#7a1e1e"],   // e19 (crítico 6): crista e barbela DE LADO (a luz 0,6 fazia #761f1d vinho)
    cpataL: ["#ffe070", "#ffc828", "#f0a818", "#d08810", "#a86a0a"],   // e19: bico de lado (saía cáqui #998849)
    ccremeL: ["#ffe8c0", "#ffd9a0", "#f4c488", "#e0ac74", "#a8845c"],  // e19: crescente e bigode de lado (cinza), entalhe #a8845c
    ccaudaT: ["#cc9058", "#b87a42", "#9a6236", "#7a4a26", "#46261e"],   // e24 (crítico 8): pá #b87a42, luz #cc9058, nervura #7a4a26, contorno #4a2a16
    cbico: ["#ffe070", "#ffc828", "#f0a818", "#d08810", "#8a5a20"],   // e25 (crítico 9): bico frente #ffc828, topo #ffe070, quinas de baixo #8a5a20
    ccaudaB: ["#d89a58", "#c88a50", "#bf7b42", "#a2643a", "#7e4824"],   // e26 (crítico 10: a pá saía bege #c39f71; a ficha #a66b39): render ≈ ×0,87 → base #bf7b42, luz #d89a58, espinha #7e4824
    ccaudaS: ["#d8a068", "#c88c58", "#b07444", "#a2643a", "#8e5530"],   // e26: lados do miolo da pá (#b07444 / #8e5530, crítico 10)
    casa: ["#f0884a", "#e8763a", "#d8622e", "#b8502a", "#a8441e"],     // e23 (crítico 7): coberteiras #f0884a, penas #e8763a → #b8502a, separador #a8441e
    cbig: ["#ffe8c0", "#ffe0b0", "#ffd9a0", "#f4c488", "#e0b07a"],   // e25 (crítico 9): tufos #e0b07a; e23: frente e baixo #ffe0b0, base #ffd8a4
    casaL: ["#ffc080", "#ffa050", "#f08a3c", "#e0782c", "#b85a24"],   // v3d (crítico 14): lado da asa (sai ×0,6)
    molho: ["#ffffff", "#c47a3e", "#8a4a24", "#3a1c14", "#1a0c08"],     // olho: branco, íris, pupila
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["ccreme", "cmarrom", "cescuro"]);   // e8: asa laranja sem salpico (crítico 1)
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
  V.GRAO = [];   // e2: sem grão (e1 lia sujeira no marrom)
  // e3 (régua: 60 % da área em face chapada): plano não leva matéria nem grão (V.C), então os pintores de plano usam
  // V.pl: o tom quebrado vira traços de 2 tons vizinhos (V.mix) + 1 traço de 2 px com o tom de cima a cada ~6 px
  V.pl = (r, t, a, b) => { const q = hs2(Math.floor((a + (Math.floor(b) % 2)) / 2) + 0.37, Math.floor(b) + 11.3);
    const m = V.mix(Math.max(0, Math.min(4, t)), a, b); return [r, q < 0.16 && m >= 1 ? m - 1 : m, "liso"]; };
  V.SEM_MATERIA = /^(cabeca|bico|maxila|crista|barbela|cauda|dente)/;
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
