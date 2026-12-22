// Taturico #007 v20 (05/12/2026, linha de produção, molde Cocórvolt) — rampas e pintores do galeto.
// Ficha: modelos/referencias/007_taturico_ficha_galetario.png. Paleta medida nos círculos da ficha:
// creme #fbdab4 · bege #e3a677 · ferrugem #a75135 · marrom #82442b · vermelho #c83b30 · ameixa #68383d · ouro #fca936.
// Rampas de 5 tons (claro → escuro): tom 2 = a cor da ficha ~6 % mais escura e ~7 % mais saturada; a luz puxa para o
// amarelo e a sombra para o vermelho/roxo (pintura.md §2–3), nunca cinza.
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  // e5 (régua: salto de luz 27): as rampas tinham passo de ~20 de luminância; agora 14 (Cobblemon: salto 16), geradas
  // a partir do tom 2 com o giro de matiz (luz → amarelo, sombra → vermelho)
  const R = {
    tcasco: ["#ba6a47", "#af5a3b", "#a24b30", "#963b27", "#892c1f"],    // placas da carapaça (ficha #a75135)
    tfaixa: ["#ffc27a", "#fdae58", "#f89c40", "#e3842f", "#c96d25"],   // m6 (crítico: o ouro #f8ae37, matiz 37°, lia ocre): o laranja da ficha (248, 156, 64) no tom 2;    // faixas da carapaça, anéis da cauda (ficha #fca936)
    tperna: ["#fabf41", "#f4ac33", "#ee9a26", "#e9871b", "#e57311"],    // canela, pé e dedos (ouro um passo mais amarelo)
    tmarrom: ["#965b3c", "#894c31", "#7a3e27", "#6b2f1f", "#5a2217"],   // cabeça, barriga, coxa (ficha #82442b)
    tcreme: ["#ffeed1", "#fddcae", "#f2cca2", "#e7bc97", "#dbac8c"],    // babador e bochecha (ficha #fbdab4)
    tbege: ["#efb97e", "#e6a972", "#dc9866", "#d2875c", "#c87652"],     // contorno do olho (ficha #e3a677)
    tverm: ["#f46a4a", "#e8503c", "#d84a38", "#cd4536", "#bb2221"],     // crista e barbela (crítico c1: vermelho vivo, sem o #892c1f do casco)
    tbico: ["#ffd762", "#fcc039", "#f6ae2c", "#f19b21", "#ec8717"],     // bico
    tgarra: ["#87545a", "#77474e", "#663a42", "#542e37", "#40222b"],    // garras (ficha #68383d)
    tolho: ["#ffffff", "#f3e6d8", "#9a6236", "#3a2218", "#1c100c"],     // branco, brilho, íris castanha, pupila, contorno
  };
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  PC.LUZ = [];                       // o Taturico não brilha
  const T = (r, t) => PC.tom(r, t);
  const V = window.V = {};
  V.T = T;

  // MATÉRIA (pintura.md §5): nas rampas de massa o tom quebrado vira traços verticais de 1–3 px misturando os 2 tons
  // vizinhos, e a face alta (≥ 6 tx) clareia em cima e escurece embaixo (a luz de cima)
  V.MATERIA = new Set(["tcasco", "tmarrom", "tperna", "tcreme"]);
  const hs2 = (i, j) => { const q = Math.sin(i * 12.9898 + j * 78.233) * 43758.5453; return q - Math.floor(q); };
  V.hs2 = hs2;
  V.materia = (r, t, f, i, j, w, h) => {
    if (h >= 6) t += (j / (h - 1) - 0.5) * Math.min(1.4, h / 6);
    const b = Math.floor(t), fr = t - b;
    if (fr < 0.1) return [r, b];
    if (fr > 0.9) return [r, b + 1];
    const lin = Math.floor((j + 7 * hs2(i, 3.1)) / 3);
    return [r, hs2(i, lin) < (fr - 0.1) / 0.8 ? b + 1 : b];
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
    // "dither": a peça já traz a luz (o casco, pela normal do domo): só a mistura dos 2 tons vizinhos, sem o degradê da face
    if (mat && r[2] !== "liso" && V.MATERIA.has(r[0]) && (mat !== "oculta" || f === "up" || f === "down" || f === "south")) m = V.materia(r[0], r[1], f, i, j, w, r[2] === "dither" ? 0 : h);
    if (grao && grao.has(m[0])) return T(m[0], (m[0] === "tcasco" ? V.graoClaro : V.grao)(Math.round(m[1]), i, j));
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
  // e4 (régua: salto de luz 30,6, vizinhos que mudam 24,8 %): o grão é por OSSO; casco, barriga, cauda e pernas
  // c1 (crítico: manchas escuras soltas no casco = "lixa"): no casco e na cauda o grão é só CLARO (brilho de placa
  // polida), 22 % dos pixels, em traços de 2 px; a luz deles vem da normal do domo
  V.graoClaro = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    return q < 0.22 && t - 1 >= 0 ? t - 1 : t;
  };
  V.GRAO = [[/^corpo$/, new Set(["tcasco", "tmarrom"])], [/^coxa_/, new Set(["tmarrom"])], [/^canela_/, new Set(["tperna"])],
            [/^cauda/, new Set(["tcasco"])], [/^cabeca$/, new Set(["tmarrom"])]];
  V.SEM_MATERIA = /^(cabeca|bico|maxila|barbela|palpebra|crista)/;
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
  V.SG = window.V_SG || { x: -1, y: 1, z: -1 };
  V.R = (a, b, c) => [V.SG.x * a, V.SG.y * b, V.SG.z * c];

  // ---------------- CARAPAÇA: a forma dominante pintada ----------------
  // c1 (crítico 3,5: "caixote listrado", "pagode", faixas de ouro nos degraus = "andares", manchas = "lixa"): a pintura
  // do casco agora é feita num DOMO LISO imaginário (elipsoide com centro (0, 8, 3) e raios 10,5 × 14 × 10,5) e
  // projetada nos blocos: cada pixel é levado ao domo pela direção a partir do centro.
  //  · LUZ: cada face escurece onde a normal do domo se afasta da normal da face (as quinas ~2 tons): os blocos em
  //    degrau leem como uma superfície redonda só (Snorlax, Estudo 12).
  //  · FAIXAS: anéis em volta de um eixo inclinado (a frente para baixo, 37°): de perfil descem do alto da frente para a
  //    base de trás; de costas o 3º anel faz o arco ∩ em volta do alto das costas (ficha COSTAS). Cada faixa: 2 tx de
  //    ouro (claro e médio) e 1 tx de sombra ferrugem logo atrás (a placa da frente sobrepõe a de trás).
  // m3: o domo da luz acompanha o casco novo (y 6–21, z −9…12, meia largura 10)
  const EC = [0, 13, 2], ER = [10.5, 8, 10];   // m9: a bola da caixa única (±10,5, y 5–21, z −8…12)
  const EC_m8 = [0, 11, 1], ER_m8 = [10.5, 10.5, 10.5];   // m5: o ovo do casco novo (z −10…11, y 5–20); m8: y 5–21, z −9…11
  const EA = (() => { const a = [0, -0.6, -0.8], m = Math.hypot(...a); return a.map(v => v / m); })();
  V.domo = (x, y, z) => {
    const u = [(x - EC[0]) / ER[0], (y - EC[1]) / ER[1], (z - EC[2]) / ER[2]], m = Math.hypot(...u) || 1;
    for (let k = 0; k < 3; k++) u[k] /= m;
    const n = [u[0] / ER[0], u[1] / ER[1], u[2] / ER[2]], mn = Math.hypot(...n);
    return { n: n.map(v => v / mn), t: Math.acos(Math.max(-1, Math.min(1, u[0] * EA[0] + u[1] * EA[1] + u[2] * EA[2]))) * 180 / Math.PI };
  };
  // c1b (prancha c1: o 3º anel fazia um U nas costas, lido como "andares"): ficam 2 faixas (crítico) nos lados e por
  // cima; nas faces de TRÁS, o arco ∩ da ficha COSTAS desenhado na própria face (elipse com centro (0, 8), raios
  // 8,5 × 10,5: de |x| 8,5 em y 8 até o alto, y 18,5)
  V.FAIXAS = [90, 117];
  // m6 (crítico m5: de costas o ∩ sumiu, "cômoda com gavetas"; ficha COSTAS: 2 arcos que seguem a borda do ovo): d = u
  // até a borda do ovo de costas; laranja de 2 tx a 1,5 u e a 4 u da borda, com 0,6 de sombra por dentro
  V.ARCO = (x, y) => {
    if (y < 7) return null;
    const d = (1 - Math.hypot(x / 10.5, (y - 5) / 15.5)) * 13;
    for (const d0 of [1.5, 4]) {
      if (d >= d0 && d < d0 + 1) return ["tfaixa", 1, "liso"];
      if (d >= d0 + 1 && d < d0 + 2) return ["tfaixa", 2, "liso"];
      if (d >= d0 + 2 && d < d0 + 2.6) return ["tcasco", 4, "liso"];
    }
    return null;
  };
  V.ARCO_m5 = (x, y) => {
    if (y < 8) return null;
    const r = Math.hypot(x / 8.5, (y - 8) / 10.5);
    return r >= 1 && r < 1.11 ? ["tfaixa", 0, "liso"] : r >= 1.11 && r < 1.22 ? ["tfaixa", 1, "liso"] : r >= 1.22 && r < 1.3 ? ["tfaixa", 4, "liso"] : r >= 1.3 && r < 1.4 ? ["tcasco", 4, "liso"] : null;
  };
  const NF = { north: [0, 0, -1], south: [0, 0, 1], east: [-1, 0, 0], west: [1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
  const BASE = { up: 0.8, down: 3.2, north: 1.3, south: 1.6, east: 1.3, west: 1.3 };
  // arranhões claros da ficha: 4 traços de 2 px, em lugares fixos (lado: y, z0; costas: y, x0)
  const RISCOS = [["lado", 10.5, -2], ["lado", 16.5, 4], ["costas", 9.5, -6], ["costas", 12.5, 4]];
  // m3 (dono: "principalmente o taturico"; ficha PERFIL ampliada com grade: as faixas DESCEM NA DIAGONAL do alto da
  // frente às costas, "\"; os arcos da m2 em volta da cara liam barras em pé, "barril"): faixa = s = y + 0,63 z + 0,035 x²
  // (o x² curva a faixa para baixo nos lados); a de cima passa no lado por (z −4, y 19,5) e (z 12, y 9,5), a de baixo
  // por (z −6, y 15) e (z 9, y 5). A largura é medida em tx na própria face (gradiente no plano da face): 1 tx ouro
  // claro, 1 ouro, 1 ouro escuro e 1 de sombra ferrugem atrás (a placa da frente sobrepõe a de trás).
  // BEIRA DO CAPUZ (ficha FRENTE): arco em volta da cara nas faces da frente (centro (0, 8), raios 7 × 10,5), por
  // dentro a sombra do capuz; nas faces de lado, a 1ª coluna atrás da frente do degrau (de perfil, atrás do olho).
  // Costas: o arco ∩ (V.ARCO) no lugar das diagonais.
  // m4 (crítico m3: "de perfil 4–5 faixas tracejadas, zebra; o ouro nas quinas desenha os andares; baú"): SÓ 2 faixas,
  // planos s = y + 0,75 z sem o x² (de perfil a faixa passa de um degrau ao outro sem quebrar), pela grade do PERFIL:
  // faixa 1 de (z −4, y 19,5) a (z 11, y 7), faixa 2 de (z −7, y 14,5) a (z 8, y 4,5); só nas faces de LADO (frente =
  // beira do capuz, costas = arco ∩, cima dos degraus = o tom do lado: sem ouro nas quinas). 2 tx laranja + 0,7 de sombra.
  // Cantos de baixo pintados de marrom-barriga em quarto de círculo (4 tx atrás, 2 na frente): o contorno lê ovo
  // m5: as 2 faixas da grade do PERFIL da ficha, cada uma com a sua inclinação (y + k z = s0): a 1ª sai de trás do olho
  // (z −10, y 16) e desce até a perna da frente (z 6, y 4); a 2ª sai do alto (z −3,5, y 20) e desce até (z 11, y 7)
  // m5b (prancha m5: retas paralelas liam listra de zebra numa caixa): cada faixa é um ARCO de círculo pelos 3 pontos
  // dela na grade do PERFIL — a 1ª (−10, 16) (0, 10,5) (6, 4): centro (z −19,9, y −13,9), raio 31,5; a 2ª (−3,5, 20)
  // (6, 15) (11, 7): centro (−7,4, 1,1), raio 19,3 (segue o contorno do ovo, como na ficha)
  const FX = [[-19.9, -13.9, 31.5], [-7.4, 1.1, 19.3]];
  const faixa = e => e < 0 ? null : e < 1 ? ["tfaixa", 1, "liso"] : e < 2 ? ["tfaixa", 2, "liso"] : e < 2.7 ? ["tcasco", 4, "liso"] : null;
  const CANTO = (f, x, y, z) => {
    if (y >= 10) return null;
    if (f === "east" || f === "west") {
      if (z > 8 && Math.hypot(z - 8, y - 10) > 4) return ["tmarrom", 2.6, "liso"];     // m9: costas em z 12
      if (z < -5 && y < 8 && Math.hypot(z + 5, y - 8) > 2) return ["tmarrom", 2.6, "liso"];   // m9: frente em z −8
    }
    if (f === "south" && Math.abs(x) > 6 && Math.hypot(Math.abs(x) - 6, y - 10) > 4) return ["tmarrom", 2.6, "liso"];
    if (f === "north" && Math.abs(x) > 8 && y < 8 && Math.hypot(Math.abs(x) - 8, y - 8) > 2) return ["tmarrom", 2.6, "liso"];
    return null;
  };
  // m5d (prancha m5c: a luz por face — BASE[f] + desvio da normal — acendia cada andar como uma placa e o casco lia
  // tijolo): LUZ DE CIMA contínua pelo ovo inteiro (meia-Lambert na normal do domo): claro no alto, médio no meio do
  // lado, escuro embaixo e atrás, atravessando os blocos (Estudo 12: forma pintada atravessando blocos)
  const LUZ = [0, 1, -0.3].map((c, i, v) => c / Math.hypot(...v));
  const SOMBRA = (n) => Math.min(3.4, 0.6 + 3 * (0.5 - 0.5 * (n[0] * LUZ[0] + n[1] * LUZ[1] + n[2] * LUZ[2])));
  V.casco = (x, y, z, f, degrau, zf) => {
    const d = V.domo(x, y, z);
    const cn = CANTO(f, x, y, z); if (cn) return cn;
    // m9b (caixa única): a QUINA de cada face, fora do oval que passa pelo meio das 4 beiradas, no tom mais escuro: o
    // contorno da bola pintado dentro da caixa (oitavado em cada face). As faixas param nela, como na borda da ficha
    if (Math.hypot(x / 10.5, (y - 13) / 8, (z - 2) / 10) > 1.5) return ["tcasco", 4, "liso"];
    if (f === "south") {
      // m5b: sombra de contato em volta da cauda (ficha COSTAS: o cone tem contorno escuro sobre o casco)
      if (y < 21 && Math.abs(x) < (y < 11 ? 5 : y < 16 ? 4 : 3.5)) return ["tcasco", 4, "liso"];   // m6: cauda nova
      const a = V.ARCO(x, y); if (a) return a;
    }
    else if (f === "north") {
      // m9c (caixa única: a beira só aparecia dos lados da cabeça, "suspensório"; ficha FRENTE: o arco passa POR CIMA
      // da cabeça, logo abaixo da crista): o oval sobe até y 18,5 (a cabeça vai a 17)
      const r = y >= 8 ? Math.hypot(x / 6.5, (y - 8) / 10.5) : Math.abs(x) / 6.5;   // m5: a boca do capuz até y 16; a aba (y 15–18) é a beira de ouro
      if (r < 1) return ["tcasco", 2.8, "dither"];   // m4: o fundo do capuz em traços de 2–3 (sem o bordô do 3,6)
      const b = faixa((r - 1) * Math.hypot(x, Math.max(0, y - 8)) / r);
      if (b) return b;
    } else if (f === "east" || f === "west") {
      if (zf != null && z - zf < 1.7) return z - zf < 1 ? ["tfaixa", 1, "liso"] : ["tcasco", 4, "liso"];
      for (const [a, b0, r] of FX) { const b = faixa(Math.hypot(z - a, y - b0) - r); if (b) return b; }
    }
    // m2: a face de cima do degrau fica só 1 tom acima do lado naquele ponto (era o brilho 0,6: lia contorno)
    // m4: a face de cima do degrau no MESMO tom do lado naquele ponto (1 tom acima desenhava os andares)
    // m5: as faixas continuam por cima (anéis que cruzam o domo, como na ficha 3/4)
    // m6: a beira do capuz também por cima (a aba vista de 3/4)
    if (f === "up" && zf != null && z - zf < 1.2) return ["tfaixa", 1, "liso"];
    if (f === "up") for (const [a, b0, r] of FX) { const b = faixa(Math.hypot(z - a, y - b0) - r); if (b) return b; }
    // m9 (caixa única, Voltorb/Gengar): cada face escurece onde a normal da bola se afasta da dela — a borda da face
    // fica ~1 tom abaixo do meio e a quina ~1,5: o cubo lê bola (a m5d tirou isso porque com degraus acendia andares)
    const N = NF[f], c = Math.abs(d.n[0] * N[0] + d.n[1] * N[1] + d.n[2] * N[2]), borda = 2 * (1 - c);
    if (degrau && f === "up") return ["tcasco", Math.min(3.4, SOMBRA(d.n) + borda), "dither"];
    for (const [onde, ry, r0] of RISCOS) {
      if (onde === "lado" && (f === "east" || f === "west") && Math.floor(y) === Math.floor(ry) && z >= r0 && z < r0 + 2) return ["tcasco", 0, "liso"];
      if (onde === "costas" && f === "south" && Math.floor(y) === Math.floor(ry) && Math.abs(x) >= Math.abs(r0) && Math.abs(x) < Math.abs(r0) + 2) return ["tcasco", 0, "liso"];
    }
    return ["tcasco", Math.min(3.4, SOMBRA(d.n) + borda), "dither"];   // m4: até 3,4 (o 3,8 pontilhava bordô; 3 deixava a face chapada); m5c: 1,7 → 2,3 (o arredondado lia fraco: caixa)
  };
  return "tinta ok";
};
