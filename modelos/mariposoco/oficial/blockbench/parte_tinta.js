// Mariposocó #018 v1 (do zero, 07/12/2026) — rampas e pintores (os pintores genéricos vêm da ferramenta do molde).
// Ficha: modelos/referencias/018_mariposoco_ficha_galetario.png. Paleta da ficha (amostras dos quadrinhos): creme
// #f5e3c8 · bege #e2c39c · ameixa #6b2c45 · roxo da máscara #5d3570 · laranja #ee8a24 · ferrugem #c0581e · amarelo
// #f8c43c · verde #7f9b35. Rampas de 5 tons (claro → escuro), tom 2 ≈ a cor da ficha; sombra puxa para o roxo/vinho.
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    mcreme: ["#ffe6bc", "#ffd8a4", "#f4c48c", "#e0aa74", "#c08c5c"],    // colar, rosto, antenas, debrum das asas (ficha #f5e3c8)
    // e5: o render do jogo multiplica ~0,65 (frente) a ~0,5 (capa de lado): a ameixa da ficha #82364e sai de #b44e78
    // e7: creme mais quente (o render ×0,65 deixava #fff0d4 cinza; o crítico 7 do Castorocó pediu base #ffd8a4)
    mcremeL: ["#ffd8a0", "#ffc98a", "#f4b878", "#e0a064", "#c08450"],   // e3: creme dos LADOS e das plumas (a luz 0,6 deixava o creme cinza)
    mameixa: ["#c8608a", "#b44e78", "#9a3e64", "#7e3050", "#60243c"],   // asas de cima, corpo, coxas (ficha #6b2c45)
    mroxo: ["#9a5a7a", "#7a3e5e", "#5e2a44", "#481e34", "#321424"],     // máscara (ficha #5d3570)
    mlaranja: ["#ffb45a", "#fc9a38", "#ee7e22", "#d0621a", "#a44812"],  // penas de baixo, crista (ficha #ee8a24)
    mlaranjaL: ["#ffd08a", "#ffbe6a", "#ffa84a", "#f08a30", "#c86a20"], // e13 (crítico 2: a crista de perfil ficava MARROM com a luz 0,5): lado da crista
    mfolha: ["#bcd468", "#a0bc4c", "#84a23a", "#64822c", "#4a6220"],    // marcas verdes das penas (ficha #7f9b35)
    mvinho: ["#c8503a", "#b03c2c", "#922c22", "#70201a", "#521612"],    // contorno do ocelo
    mpata: ["#ffd25e", "#ffbc34", "#f5a21e", "#d88412", "#ac640a"],     // pernas, bico (ficha #f8b030)
    mgarra: ["#8a6464", "#704e50", "#583c40", "#422c30", "#2e1e22"],    // garras
    mverm: ["#f05a50", "#dc3c3c", "#c42c30", "#a01f28", "#7a161e"],     // barbela (ficha #d4332f)
    molho: ["#ffffff", "#f2e6ff", "#c8a6ee", "#5a2c6c", "#2a1434"],     // olho branco-lilás
    vluz: ["#fffbe0", "#fff27a", "#ffd23a", "#ffa21e", "#f07414"],      // brasa do ocelo (glowmask: "OCELOS DE BRASA")
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["mcreme", "mameixa", "mlaranja"]);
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
  V.GRAO = [[/^(corpo|peito)$/, new Set(["mameixa"])]];   // e9: grão leve também no creme do corpo e no ferrugem da cabeça (régua: 25 % chapado)   // d11: grão leve só no ferrugem do corpo (sem ele a régua reprova área chapada; o creme fica limpo)
  // e3 (régua: 60 % da área em face chapada): plano não leva matéria nem grão (V.C), então os pintores de plano usam
  // V.pl: o tom quebrado vira traços de 2 tons vizinhos (V.mix) + 1 traço de 2 px com o tom de cima a cada ~6 px
  // e9 (crítico 2: pixel isolado 16 %, costeletas e nuca salpicadas = ouriço): só a mistura em traços verticais
  V.pl = (r, t, a, b) => [r, V.mix(Math.max(0, Math.min(4, t)), a, b), "liso"];
  V.SEM_MATERIA = /^(cabeca|bico|palpebra|crista|barbela|antena|cauda|asa)/;   // v22: penas lisas, sem grão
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
