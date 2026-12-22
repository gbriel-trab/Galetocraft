// Cocórak v20 — CABEÇA (parte 2/6): crânio, rosto, bico, barbela, olhos, sobrancelhas e CRISTA.
// Ficha: cabeça pequena para o corpo (crânio ~0,2 da altura), rosto creme com MÁSCARA ROXA (2 faixas que saem dos olhos
// para baixo e para fora, como pintura de guerra), olho amarelo bravo, bico amarelo curto em gancho, barbela vermelha
// em 2 lóbulos, crista vermelha ENORME de 3 lóbulos (o do meio alto e curvando para trás, 2 laterais abertos).
// Receita de rostos (estudo 4): máscara escura + creme encostado + moldura (crista vermelha em cima, gola creme
// em volta); olho de 3 × 2 com a pupila do lado de FORA; sobrancelha baixa no canto de dentro (bravo); barbela dos
// lados, nada solto no meio embaixo do bico.
// Medidas: crânio 16 × 13 × 14 (y 42–55; era 13 × 11 — "a cabeça me parece pequena"); bico 5 × 4 × 6; crista a partir
// de y 55 (lóbulos mais baixos para o topo não passar de ~70).
window.PARTE_cabeca = () => {
  const { G, C, tom } = PC, K = window.K;
  const q = v => Math.max(0, Math.min(4, Math.round(v)));
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  G("pescoco", "corpo", K.PIV.pescoco);
  G("cabeca", "pescoco", K.PIV.cabeca);
  // pescoço escondido dentro da gola (liga a cabeça ao corpo)
  C("pescoco", [-7, 35, -15], [14, 9, 12], K.liso("kcreme", 2), { nome: "pescoco" });
  // CRÂNIO: frente creme com a máscara roxa; lados creme na frente e dourado atrás; topo dourado
  // pintura (fase 2): mapa da frente no tamanho do crânio novo (16 × 13). Máscara roxa em faixa diagonal saindo do olho
  // para baixo e para fora (P = borda escura, p = roxo), creme encostado (c), sombra do queixo (d), topo dourado (o)
  // v21 — pelo detalhe "OLHAR" da ficha: máscara roxa contornando o olho por FORA e descendo pela bochecha de trás
  // (P = roxo escuro junto do olho, p = roxo), SOBRANCELHA creme clara pintada (b), descendo para o lado do bico
  // (cara brava), creme na bochecha de dentro (c), queixo em sombra (d), topo dourado (o). Simétrico.
  // v28 — revisor ("máscara fina e plana") conferido com a ficha de FRENTE e 3/4: a faixa roxa sai do canto de fora do
  // olho e DESCE pela bochecha em cunha (não sobe para a testa, como ele sugeriu: a ficha não mostra); a cabeça inteira
  // é CREME na ficha (topo e lados; o dourado é do corpo)
  const MASC = [
    "bbbbbbbbbbbbbbbb",
    "cccccccccccccccc",
    "pbbbccccccccbbbp",
    "ppPbbbccccbbbPpp",
    "pPPPPPbccbPPPPPp",
    "pPPPPPPccPPPPPPp",
    "ppccccccccccccpp",
    "pPPPPPccccPPPPPp",
    "ppPPPPccccPPPPpp",
    "pppPPccccccPPppp",
    "ppPccccccccccPpp",
    "ppccccccccccccpp",
    "dddddddddddddddd"
  ];   // v29 — revisor + recorte "OLHAR": MANCHA roxa larga logo abaixo do olho (1 px de creme entre os dois), ligada à faixa que desce
  const LADO = [                      // lado 14 (frente → trás) × 13: cunha roxa descendo do olho para trás (ficha 3/4)
    "bbbbbbbbbbbbbb",
    "bbcccccccccccc",
    "bbbccccccccccc",
    "PPPpcccccccccc",
    "PPPPpccccccccc",
    "pPPPPpcccccccc",
    "cpPPPPpccccccc",
    "ccpPPPPpbbbbuc",
    "cccpPPPPcbbbbu",
    "ccccpPPPpcbbbu",
    "cccccpPPpcbbuc",
    "ccccccpPpccbuc",
    "ddddddddpddddd"
  ];   // v32 — revisor + "OLHAR": tufos creme claros (b) com contorno (u) na bochecha, atrás da faixa roxa
  const cores = { u: ["kcreme", 3], c: ["kcreme", 1], b: ["kcreme", 0], d: ["kcreme", 3], o: ["kouro", 2], p: ["kroxo", 2], P: ["kroxo", 3] };
  const cranio = (f, i, j, w, h) => {
    if (f === "north") return K.mapa(MASC, cores)(f, i, j, w, h);
    if (f === "east" || f === "west") {
      const c = f === "east" ? w - 1 - i : i;          // c = 0 na frente (conferido na vista de lado)
      const L = LADO[Math.floor(j * LADO.length / h)] || "";
      const ch = L[Math.min(L.length - 1, Math.floor(c * L.length / w))];
      if (ch === "c" && c > w * 0.55) return PC.sv("kcreme", 1.2 + j / h * 1.4, i, j, 2);   // nuca creme com volume
      return tom(...(cores[ch] || cores.o));
    }
    if (f === "up") return tom("kcreme", 0);   // v38 — revisor: topo 1 tom mais claro que a juba
    if (f === "down") return tom("kcreme", 3);
    return tom("kcreme", 2);
  };
  C("cabeca", [-8, 42, -19], [16, 13, 14], cranio, { nome: "cabeca" });   // v20 i — dono: "a cabeça me parece pequena"; ficha: rosto ~16 × 13
  // OLHOS: 3 × 2 amarelos com a pupila do lado de fora; pálpebra (osso próprio, para piscar) atrás
  G("palpebras", "cabeca", [0, 50, -19]);
  for (const s of [-1, 1]) {
    const olho = (f, i, j, w, h) => {
      const c = s > 0 ? i : w - 1 - i;                      // c = 0 do lado do bico, 3 = de fora
      const M = ["YYDW", "yyDy"];   // v40 — revisor: 1 px de brilho (W) junto da pupila                           // v21: pupila em FENDA vertical (ficha "OLHAR"); Y claro, y âmbar
      const ch = (M[j] || "")[c];
      return ch === "W" ? tom("kcreme", 0) : ch === "Y" ? tom("kamarelo", 1) : ch === "y" ? tom("kamarelo", 3) : ch === "D" ? tom("kescuro", 2) : tom("kescuro", 4);
    };
    C("cabeca", [s > 0 ? 2 : -6, 49, -19.05], [4, 2, 0], olho, { nome: `olho_${s > 0 ? "e" : "d"}` });   // v20 i: 4 × 2 no rosto maior
    C("palpebras", [s > 0 ? 2 : -6, 49, -18.9], [4, 2, 0], () => tom("kroxo", 3), { nome: `palpebra_${s > 0 ? "e" : "d"}` });
    // v21: a sobrancelha em cubo lia "barra cinza solta" (revisor); agora é pintada no rosto (b no mapa)
  }
  // v29 — revisor + "OLHAR": penas creme em ponta sobre a sobrancelha, saindo para trás dos lados da cabeça (plano de
  // lado, raiz na frente, ponta para trás e um pouco para fora/cima)
  if (false) for (const s of [-1, 1]) {   // v44: sem as penas da sobrancelha (a sobrancelha é pintada)
    const P = new PC.Des(7, 3);
    P.lingua([6.7, 1.6], [0.4, 0.8], 2.8, { rampa: "kcreme", tons: [2, 1, 0, 0], sombra: 1, perfil: "folha" });
    C("cabeca", [s * 8.1, 51.5, -18], [0, 3, 7], P.pintor(), { nome: `pena_sobrancelha_${s > 0 ? "e" : "d"}`, rot: [-15, 20 * s, 0], pivo: [s * 8.1, 53, -18] });
  }
  // BICO amarelo curto + gancho; maxila embaixo
  G("bico", "cabeca", [0, 47, -19]);
  // v40 — revisor: bico em 2 tons (topo claro, base escura) e 1 px escuro na linha da boca (embaixo, nos lados e na frente)
  C("bico", [-2.5, 45, -25], [5, 4, 6], (f, i, j, w, h) => f === "up" ? tom("kamarelo", 0) : f === "down" ? tom("kamarelo", 3) : j >= h - 1 ? tom("kmarrom", 4) : tom("kamarelo", j < h / 2 ? 1 : 2), { nome: "bico" });
  C("bico", [-1.5, 43.5, -25.5], [3, 2, 2], K.liso("kamarelo", 3), { nome: "bico_gancho", rot: [30, 0, 0], pivo: [0, 45, -25] });
  G("maxila", "cabeca", [0, 45, -19]);
  C("maxila", [-2, 44, -23], [4, 1, 4], K.liso("kamarelo", 3), { nome: "maxila" });
  // BARBELA: 2 lóbulos vermelhos DOS LADOS, embaixo do bico
  G("barbela", "cabeca", [0, 44, -20]);
  for (const s of [-1, 1])
    C("barbela", [s > 0 ? 0.6 : -3.6, 39.5, -21.5], [3, 5, 2], K.liso("kverm", 2), { nome: `barbela_${s > 0 ? "e" : "d"}`, rot: [0, 0, 10 * s], pivo: [s * 2, 44, -20.5] });   // vão de 1,2 entre os lóbulos
  // CRISTA: massa central (de frente aparece como coluna vermelha) + lóbulo do meio alto curvando para trás + 2 lóbulos
  // laterais abertos (planos girados: de frente abrem a crista para os lados, como na ficha)
  G("crista", "cabeca", K.PIV.crista);
  C("crista", [-2.5, 55, -16], [5, 3, 11], K.liso("kverm", 3), { nome: "crista_base" });
  // v22 — revisor (crista 5): "um retângulo vermelho"; a ficha é uma foice de 3 LÂMINAS varrendo para trás
  // v27 — revisor (crista 5,5: "tufo curto"; ficha 3/4 e perfil: a foice VARRE sobre a nuca): lâminas mais longas
  // (13/17/14) e mais deitadas (−32/−50/−66°), afinando: base 5 de largura (60% do comprimento) + ponta 3 × 4
  [[-19, 13, -38], [-12, 17, -56], [-8, 12, -72]].forEach(([z0, h, rx], k) => {   // v41 — revisor: +6° para trás (varre sobre a nuca)   // v34: alongar frente/meio (revisor) deixou o modelo mais alto e as 2 comparações caíram (frente 0,795 → 0,782) — desfeito   // v30 — revisor (perfil: falta crista sobre a testa): a da frente 3 u para a frente, a de trás 14 → 12   // v24: +3 para cima
    // v42 — revisor: luz POR FACE (topo claro, frente média, lado escuro, base mais escura) + contorno escuro
    const lam = (f, i, j, w, hh) => f === "up" ? tom("kverm", 1) : f === "down" ? tom("kverm", 4) : (i === 0 || i === w - 1) ? tom("kverm", 4) /* v31: 1 px escuro separa as lâminas */ : j < 1 ? tom("kverm", 0) : j >= hh - 1 ? tom("kverm", 4) : (f === "east" || f === "west") ? PC.sv("kverm", 2.4 + j / hh * 1.2, i, j, 4 + k) : f === "south" ? PC.sv("kverm", 2.8 + j / hh, i, j, 4 + k) : PC.sv("kverm", 0.3 + j / hh * 3.4 + (f === "south" ? 0.4 : 0), i, j, 4 + k);   // v25 — revisor: de longe a crista sumia; vermelho escuro na raiz → vivo na ponta + 1 px claro em cima
    // v23: em LEQUE de frente (a da frente abre para um lado, a de trás para o outro)
    const hb = h;   // v44 — dono (limpa): lâmina inteira, sem a ponta solta
    const lw = [6, 7, 6][k];   // v38: frente e trás 5 → 6   // v36 — revisor + ficha de frente: a lâmina do MEIO é a mais larga (7, afinando para 3 na ponta)
    C("crista", [-lw / 2, 56, z0], [lw, hb, 6], lam,   /* v24: 6 de fundo (+ para trás) */ { nome: `crista_lamina_${k}`, rot: [rx, 0, [8, 0, -8][k]], pivo: [0, 56, z0 + 2] });
    if (h > hb) C("crista", [-1.5, 56 + hb, z0 + 1], [3, h - hb, 4], (f, i, j, w, hh) => f === "up" || j < 1 ? tom("kverm", 0) : f === "down" ? tom("kverm", 3) : (i === 0 || i === w - 1) ? tom("kverm", 4) : PC.sv("kverm", 0.2 + j / hh * 1.2, i, j, 7 + k),
      { nome: `crista_lamina_${k}_ponta`, rot: [rx, 0, [8, 0, -8][k]], pivo: [0, 56, z0 + 2] });
  });
  // v23: 2 pontas vermelhas escuras saindo para os lados do topo (ficha de frente)
  if (false) for (const s of [-1, 1])   // v44: sem as 2 pontas soltas dos lados
    C("crista", [s > 0 ? 2 : -7, 61, -13], [5, 3, 4], (f) => tom("kverm", f === "up" ? 2 : 3), { nome: `crista_ponta_${s > 0 ? "e" : "d"}`, rot: [0, 0, -45 * s], pivo: [s * 2, 61, -11] });   // v24: pontas maiores e mais abertas
  const lobulo = (w, h, base) => {
    const d = new PC.Des(w, h);
    d.lingua([w * 0.25, h - 0.5], [w - 0.5, 0.6], Math.min(w, h) * 0.75, { rampa: "kverm", tons: [q(base + 2), q(base + 1), q(base - 1), q(base - 2)], sombra: -1   /* v25: raiz escura → ponta viva */, perfil: "folha", ctrl: [w * 0.25, h * 0.25] });
    return d.pintor();
  };
  // lóbulo do meio: plano de lado (YZ), sobe e cai para trás
  C("crista", [0, 56, -16], [0, 11, 18], lobulo(18, 11, 2), { nome: "crista_meio" });   // v21: o lóbulo do meio é o maior
  // lóbulos laterais: de frente a ficha mostra a crista ABERTA (~28 de largura). 1ª tentativa (planos de lado girados
  // 35°) lia coluna fina; agora são planos de FRENTE (XY) abertos 30° para fora e girados 25° para trás, maiores
  for (const s of [-1, 1])
    C("crista", [s > 0 ? 1 : -11, 54, -12], [10, 8, 0], lobulo(10, 8, 2), { nome: `crista_${s > 0 ? "e" : "d"}`, rot: [0, -15 * s, 30 * s]   /* v29 — revisor: de frente a crista ABRE em 2 lâminas para os lados (ficha de frente); 12° → 30° */   /* v20 j: 25° abria como chifre na horizontal (topo +121%); mais curto e mais em pé. v20 i: com −58° os 2 lóbulos CRUZAVAM o centro (cada um tombava para o lado oposto); agora abrem para fora */, pivo: [s * 1, 55.5, -12] });   // v20 e: crista 24% estreita na comparação
  return Cube.all.length;
};
"ok";
