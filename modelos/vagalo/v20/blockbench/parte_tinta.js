// Vagaló #009 v20 (05/12/2026, linha de produção, molde Cocórvolt) — rampas e pintores do galeto.
// Ficha: modelos/referencias/009_vagalo_ficha_galetario.png. Paleta dos círculos da ficha:
// verde-azulado escuro #103436 · verde-azulado #337c7f · creme #fee3b2 · ouro #f5b32d · vermelho #e96351 ·
// marrom #664429 · oliva #63703b · luz #def33a.
// Rampas de 5 tons (claro → escuro), passo de luminância ~14 (régua: salto de luz ≤ 22).
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  // m3b (crítico: crista salmão "peruca", asa bege "papelão"): crista em coral saturado, asa âmbar
  const R = {
    vteal: ["#357f7c", "#2c7171", "#225f60", "#1a4d50", "#133c42"],     // corpo, élitros, alto da cabeça, juba
    vcreme: ["#fff0d8", "#f6dfc0", "#f2d0a4", "#e8be8a", "#d9a872"],   // m2 (crítico: o creme lia bege-acinzentado na luz): mais saturado   // c1 (crítico: de perfil lia cinza #98886b)    // rosto, peito, gola
    vverm: ["#ff7c5e", "#f4563f", "#e04336", "#c2312f", "#a3262b"],     // c1 (crítico: crista lia telha #ae403a)     // crista e barbela
    vouro: ["#f8c63e", "#f5b32d", "#e89c28", "#d88624", "#c47020"],     // pernas e pés
    vbico: ["#ffe866", "#ffd23a", "#f5b324", "#e0901c", "#c47b20"],     // c1: alto, frente, lado, baixo (lia oliva)     // bico
    vmarrom: ["#8a6a44", "#765535", "#664429", "#523520", "#3d2618"],   // antenas, garras, sobrancelha
    vasa: ["#ffe3a0", "#f9cc72", "#efb24c", "#d99434", "#bf7a28"],      // c1: membrana, nervura #d9a441, contorno #c9953c      // asas membranosas (âmbar translúcido)
    vluz: ["#f4ffb8", "#e6fa6e", "#d4ee3a", "#c4df36", "#b0cb30"],      // abdômen e ponta das antenas (BRILHAM)
    volive: ["#87974f", "#748443", "#636f3b", "#525c31", "#424a28"],    // divisas do abdômen
    volho: ["#f4f1ea", "#c08a4c", "#8a4a1e", "#4a2c16", "#1c110a"],
    vbrilho: ["#a6e0d6", "#74bdb4", "#5aa39c", "#458a85", "#357370"],   // c1: realce de 2 px na casca
    vbeira: ["#93a070", "#7d8a5a", "#67734a", "#525c31", "#424a28"],    // c1: beira de 1 px (asa dobrada)
    vponta: ["#fff6c0", "#f7e48a", "#eed062", "#e0bc48", "#cca43a"],    // c1: ponta das antenas (amarelo-pálido; brilha)     // branco, íris clara, íris, pálpebra, pupila
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = R.vluz.concat(R.vponta);           // o abdômen e as pontas das antenas brilham (glowmask)
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): o tom quebrado vira traços verticais de 1–3 px com os 2 tons vizinhos; a face alta clareia
  // em cima e escurece embaixo. "dither": a peça já traz a luz (élitros, pela normal do domo), só a mistura
  V.MATERIA = new Set(["vteal", "vcreme", "vouro"]);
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
  // élitros: só o grão CLARO (brilho de casca polida), 20 %, em traços de 2 px (lição do Taturico: mancha escura = lixa)
  V.graoClaro = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    return q < 0.2 && t - 1 >= 0 ? t - 1 : t;
  };
  V.GRAO = [[/^corpo$/, new Set(["vteal", "vcreme"])], [/^elitro_/, new Set(["vteal"])], [/^coxa_/, new Set(["vteal"])],
            [/^canela_/, new Set(["vouro"])], [/^cabeca$/, new Set(["vteal"])]];
  V.SEM_MATERIA = /^(cabeca|bico|maxila|barbela|palpebra|crista|antena|abdomen)/;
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

  // ---------------- ÉLITROS: a forma dominante (casca de besouro, verde-azulada e lustrosa) ----------------
  // e3 (prancha e2: "laje" lisa, o domo projetado não aparecia): pintura por região, como na ficha — a FAIXA DE BRILHO
  // corre no alto do lado de fora (o lado do bloco de cima e a 1ª fileira do de baixo), o alto clareia numa listra
  // ao longo do meio de cada metade, tudo escurece para baixo, para a ponta de trás e para a divisa escura do meio; a
  // beira de baixo é a asa dobrada (oliva). Sempre em traços de 2 tons vizinhos (V.mix): nada de face chapada
  V.elitro = (s) => (f, x, y, z) => {
    const ax = Math.abs(x), atras = z > 6 ? (z - 6) * 0.25 : 0, frente = z < 0 ? -z * 0.3 : 0;
    const t = (v, a, b) => ["vteal", V.mix(Math.max(0, Math.min(4, v)), a, b), "liso"];
    if (f !== "down" && f !== "east" && f !== "west") {
      if (ax < 0.5) return ["vteal", 4, "liso"];                       // a divisa do meio (1 tx)
      if (ax < 1.5 && f === "up") return ["vteal", 3, "liso"];
    }
    if (f === "east" || f === "west") {
      // c1 (crítico: "trapézio em degraus", tons 3,9): a beira de 1 px da asa dobrada, o REALCE de 2 px num arco que
      // atravessa os 2 blocos (alto no meio, desce na frente e atrás) e 5 tons da rampa escurecendo para baixo
      if (y >= 6 && y < 7 && z > -1.5) return ["vbeira", 1, "liso"];
      const yh = 9.6 + 1.6 * Math.sin(Math.PI * Math.min(1, Math.max(0, (z + 2) / 12)));
      if (Math.abs(y - yh) < 1) return ["vbrilho", 1, "liso"];
      const v = y > yh ? 0.4 + (y - yh - 1) * 0.6 : 1 + (yh - 1 - y) * 0.85;
      return t(v + atras + frente, z * 2, y);
    }
    if (f === "up") return t(0.3 + Math.abs(ax - 2.8) * 0.55 + atras + (y < 11 ? 1 : 0), x * 2, z * 2);
    // m1 (prancha c3: de costas a casca lia caixa; a ficha COSTAS tem 2 metades REDONDAS): cada metade pinta uma oval
    // (centro |x| 3, y 8,6; raios 3 × 3,6) atravessando os 2 blocos, as quinas fora dela na sombra mais funda (arredondam
    // a silhueta) e o brilho no alto, puxado para dentro
    if (f === "south") {
      const ex = (ax - 3) / 3, ey = (y - 8.6) / 3.6, r = Math.hypot(ex, ey);
      if (r > 1) return ["vteal", 4, "liso"];
      if (r > 0.8) return t(3.2, x * 2, y);
      const hl = Math.hypot(ex + 0.2, ey - 0.35);
      // m2 (crítico): o brilho #74bdb4 em ARCO no alto de cada oval
      if (r > 0.48 && r < 0.72 && ey < -0.1) return ["vbrilho", 1, "liso"];
      return t(0.8 + hl * 1.8, x * 2, y);
    }
    if (f === "north") return t(1.4 + (12 - y) * 0.3 + Math.abs(ax - 3) * 0.15, x * 2, y);
    return t(2.4 + (z + 2) / 12 * 1.2 + ax * 0.08, x * 2, z * 2);                 // por baixo
  };

  // ---------------- ABDÔMEN LUMINOSO: gomos de luz ----------------
  // e3 (prancha e2: tijolo verde-limão): 1 bloco, os gomos pintados — de lado 2 em fila, de trás 2 lado a lado, por
  // baixo 4; cada gomo com o miolo claro no alto (o brilho da ficha), a beira verde-limão e a divisa oliva (não brilha)
  V.lobo = (de, tam) => (f, x, y, z) => {
    const c = [de[0] + tam[0] / 2, de[1] + tam[1] / 2, de[2] + tam[2] / 2], h = [tam[0] / 2, tam[1] / 2, tam[2] / 2];
    const div = ["volive", 2, "liso"];
    let uu, vv;
    if (f === "east" || f === "west") {
      if (Math.abs(z - c[2]) < 0.5) return div;
      uu = (Math.abs(z - c[2]) - h[2] / 2) / (h[2] / 2); vv = (y - c[1]) / h[1];
    } else if (f === "north" || f === "south") {
      if (Math.abs(x) < 0.5) return div;
      uu = (Math.abs(x) - h[0] / 2) / (h[0] / 2); vv = (y - c[1]) / h[1];
    } else {
      // c1 (régua: salto de luz): em cima e embaixo (quase escondidas pelos élitros) a divisa é o tom escuro da luz
      if (Math.abs(x) < 0.5 || Math.abs(z - c[2]) < 0.5) return ["vluz", 4, "liso"];
      uu = (Math.abs(x) - h[0] / 2) / (h[0] / 2); vv = (Math.abs(z - c[2]) - h[2] / 2) / (h[2] / 2);
    }
    if (Math.max(Math.abs(uu), Math.abs(vv)) > 0.86) return ["vluz", 4, "liso"];
    if (Math.abs(uu) > 0.5 && Math.abs(vv) > 0.45) return ["vluz", 3, "liso"];   // m2: quinas 1 tom abaixo (gomo redondo)
    const r = Math.hypot(uu, (vv - 0.3) * 0.9);
    return ["vluz", r < 0.35 ? 0 : r < 0.62 ? 1 : r < 0.85 ? 2 : 3, "liso"];
  };
  return "tinta ok";
};
