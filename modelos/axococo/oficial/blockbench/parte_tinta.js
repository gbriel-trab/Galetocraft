// Axococó #008 v20 (05/12/2026, linha de produção, molde Cocórvolt) — rampas e pintores do galeto.
// Ficha: modelos/referencias/008_axococo_ficha_galetario.png. Paleta medida nos círculos da ficha:
// creme #fee1cf · pêssego #fcb4ab · lavanda #a481bd · roxo #675290 · rosa #fd9bb8 · coral #e56267 · azul #2170b5 ·
// azul-claro #a1dbf5 · laranja #fcad2d · amarelo #fecd59.
// Rampas de 5 tons (claro → escuro), passo de luminância 14 (régua: salto de luz ≤ 22), tom 2 = a cor da ficha ~6 %
// mais escura; luz → amarelo, sombra → vermelho/roxo (pintura.md §2–3).
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R = {
    alav: ["#bb89d7", "#ab7cca", "#9b6fbc", "#8963ae", "#78579e"],      // e3: +saturação (o render lia cinza)      // corpo e alto da cabeça (ficha #a481bd)
    aroxo: ["#8366aa", "#73599c", "#634c8c", "#52407b", "#413469"],     // sombra das costas, cílio (ficha #675290)
    acreme: ["#fff7f0", "#ffe7d4", "#f6d6c2", "#eac7b6", "#ddb8aa"],    // barriga e rosto (ficha #fee1cf)
    arosa: ["#ffc6da", "#ffa9c6", "#fc93b6", "#ef7ca3", "#dc6890"],     // m1 (prancha c2: o rosa claro lia cinza-rosado):     // c1 (crítico: f882ab na luz 0,6 do jogo lia vinho): rosa claro; crista, asas, faixa
    acoral: ["#ff8e8c", "#fd6e70", "#ef5f66", "#dd5160", "#ca445a"],    // brânquias e barbela (ficha #e56267)
    aamarelo: ["#ffc940", "#fab832", "#f5a524", "#f19219", "#ed7e0f"],  // pernas e pés (ficha #fcad2d)
    abico: ["#ffe58c", "#ffd76f", "#fcc24a", "#f5b03f", "#ef9d35"],     // bico (ficha #fecd59)
    // cauda-nadadeira: do azul-claro da ficha (#a1dbf5) na beira ao azul (#2170b5) no meio e ao azul fundo na raiz
    aazul: ["#b8e8ff", "#80ccf8", "#4aa7ee", "#2c80d6", "#1f60b4"],
    abochecha: ["#ffc9c1", "#ffb9b1", "#fca29c", "#f29191", "#e28388"], // bochecha (ficha #fcb4ab)
    aolho: ["#ffffff", "#9fd4f6", "#2f6fc8", "#1c2f6e", "#0e1430"],     // branco, azul claro, íris azul, azul-noite, pupila
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = [];                       // o Axococó não brilha
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): nas rampas de massa o tom quebrado vira traços verticais de 1–3 px misturando os 2 tons
  // vizinhos, e a face alta (≥ 6 tx) clareia em cima e escurece embaixo (a luz de cima)
  V.MATERIA = new Set(["alav", "acreme", "aroxo", "aamarelo"]);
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
  // pintor por COORDENADA da peça (convenção Bedrock, antes do giro): fn(f, x, y, z) → [rampa, tom, "liso"?] | null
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
    if (mat && r[2] !== "liso" && V.MATERIA.has(r[0]) && (mat !== "oculta" || f === "up" || f === "down" || f === "south")) m = V.materia(r[0], r[1], f, i, j, w, h);
    if (grao && grao.has(m[0])) return T(m[0], V.grao(Math.round(m[1]), i, j));
    return T(m[0], m[1]);
  };
  // GRÃO: ~20 % dos pixels 1 tom acima ou abaixo, em manchas de 1–2 px na horizontal; nunca os extremos
  V.grao = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    if (q >= 0.2) return t;
    const sobe = hs2(j + 5.1, Math.floor((i + (j % 2)) / 2)) < 0.5;
    if (sobe && t - 1 >= 1) return t - 1;
    if (t + 1 <= 3) return t + 1;
    return t - 1 >= 1 ? t - 1 : t;
  };
  V.GRAO = [[/^corpo$/, new Set(["alav", "acreme"])], [/^cabeca$/, new Set(["alav"])], [/^canela_/, new Set(["aamarelo"])]];
  V.SEM_MATERIA = /^(cabeca|bico|maxila|barbela|palpebra|crista|branquia)/;
  V.C = (osso, de, tam, fn, o) => PC.C(osso, de, tam, V.loc(de, tam, fn,
    Math.min(...tam) === 0 || (o && o.semMateria) ? false : V.SEM_MATERIA.test(osso) ? "oculta" : true,
    Math.min(...tam) === 0 ? null : ((V.GRAO.find(([re]) => re.test(osso)) || [])[1] || null)), o);
  V.liso = (r, t = 2) => () => [r, t];
  V.face = (r, t = 2) => f => [r, f === "up" ? t - 1 : f === "down" ? t + 1 : f === "south" ? t + 0.6 : t];
  // mapa de caracteres (linhas de cima para baixo, coluna 0 = x mais negativo, como se vê de FRENTE)
  V.mapa = (linhas, xEsq, yTopo) => (x, y) => {
    const i = Math.floor(x - xEsq), j = Math.floor(yTopo - y);
    if (j < 0 || j >= linhas.length || i < 0 || i >= linhas[j].length) return null;
    return linhas[j][i];
  };
  // giros na mão direita do sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás):
  // rx > 0 leva o topo para trás; ry > 0 leva o +x para a frente; rz > 0 leva o topo para −x (sinais medidos 03/12)
  // c1 (crítico: o plano da faixa virava fio de lado): a faixa em S é pintada nas faces de TRÁS da cabeça e do corpo
  V.FAIXA = (x, y) => {
    if (y > 19 || y < 6) return null;
    // m2 (crítico: de costas a faixa lia lilás): 4 tx de largura da nuca ao rabo, no rosa do penacho (#fc93b6)
    const c = 1.5 * Math.sin((19 - y) / 3.6), meia = 2, d = Math.abs(x - c);
    return d > meia ? null : ["arosa", d > meia - 0.8 ? 3 : 2];
  };
  V.SG = window.V_SG || { x: -1, y: 1, z: -1 };
  V.R = (a, b, c) => [V.SG.x * a, V.SG.y * b, V.SG.z * c];

  return "tinta ok";
};
