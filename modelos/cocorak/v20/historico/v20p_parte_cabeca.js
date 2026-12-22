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
  const MASC = [
    "oooooooooooooooo",
    "cccccccccccccccc",
    "cccccccccccccccc",
    "PPccccccccccccPP",
    "ppPcccccccccccPpp",
    "pppPccccccccPppp",
    "Pppppcccccccpppp",
    "cPpppPccccPppPPc",
    "ccPppPccccPppPcc",
    "cccPpPccccPpPccc",
    "ccccPccccccPcccc",
    "cccccccccccccccc",
    "dddddddddddddddd",
  ];
  const LADO = [                      // lado 12 (frente → trás) × 11
    "oooooooooooo",
    "ccccccoooooo",
    "ccccccoooooo",
    "pppppppoooooo",
    "ppppppppoooo",
    "cppppppppooo",
    "ccppppppoooo",
    "cccccccooooo",
    "ccccccoooooo",
    "cccccooooooo",
    "ccccoooooooo",
  ];
  const cores = { c: ["kcreme", 1], d: ["kcreme", 3], o: ["kouro", 2], p: ["kroxo", 2], P: ["kroxo", 3] };
  const cranio = (f, i, j, w, h) => {
    if (f === "north") return K.mapa(MASC, cores)(f, i, j, w, h);
    if (f === "east" || f === "west") {
      const c = f === "east" ? w - 1 - i : i;          // c = 0 na frente (conferido na vista de lado)
      const L = LADO[Math.floor(j * LADO.length / h)] || "";
      const ch = L[Math.min(L.length - 1, Math.floor(c * L.length / w))];
      if (ch === "o") return PC.sv("kouro", 1.6 + j / h * 1.2, i, j, 2);   // nuca dourada com volume
      return tom(...(cores[ch] || cores.o));
    }
    if (f === "up") return tom("kouro", 1);
    if (f === "down") return tom("kcreme", 3);
    return tom("kouro", 2);
  };
  C("cabeca", [-8, 42, -19], [16, 13, 14], cranio, { nome: "cabeca" });   // v20 i — dono: "a cabeça me parece pequena"; ficha: rosto ~16 × 13
  // OLHOS: 3 × 2 amarelos com a pupila do lado de fora; pálpebra (osso próprio, para piscar) atrás
  G("palpebras", "cabeca", [0, 50, -19]);
  for (const s of [-1, 1]) {
    const olho = (f, i, j, w, h) => {
      const c = s > 0 ? i : w - 1 - i;                      // c = 0 do lado do bico, 3 = de fora
      const M = ["YYDD", "yYDd"];                           // Y claro, y âmbar, D pupila, d pupila funda
      const ch = (M[j] || "")[c];
      return ch === "Y" ? tom("kamarelo", 1) : ch === "y" ? tom("kamarelo", 3) : ch === "D" ? tom("kescuro", 2) : tom("kescuro", 4);
    };
    C("cabeca", [s > 0 ? 2 : -6, 49, -19.05], [4, 2, 0], olho, { nome: `olho_${s > 0 ? "e" : "d"}` });   // v20 i: 4 × 2 no rosto maior
    C("palpebras", [s > 0 ? 2 : -6, 49, -18.9], [4, 2, 0], () => tom("kroxo", 3), { nome: `palpebra_${s > 0 ? "e" : "d"}` });
    // sobrancelha creme: ponta de dentro BAIXA (cara brava), sobe para fora
    C("cabeca", [s > 0 ? 1.5 : -7, 51, -19.6], [5.5, 1, 1], () => tom("kcreme", 0), { nome: `sobrancelha_${s > 0 ? "e" : "d"}`, rot: [0, 0, 18 * s], pivo: [s * 1.5, 51.5, -19] });
  }
  // BICO amarelo curto + gancho; maxila embaixo
  G("bico", "cabeca", [0, 47, -19]);
  C("bico", [-2.5, 45, -25], [5, 4, 6], K.liso("kamarelo", 2), { nome: "bico" });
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
  C("crista", [-2, 58, -14], [4, 7, 8], (f, i, j, w, h) => f === "up" ? tom("kverm", 0) : f === "down" ? tom("kverm", 4) : PC.sv("kverm", 1 + j / h * 1.6 + (f === "south" ? 0.5 : 0), i, j, 4), { nome: "crista_massa" });   // v20 j: o lóbulo do MEIO é o mais alto (ficha)
  const lobulo = (w, h, base) => {
    const d = new PC.Des(w, h);
    d.lingua([w * 0.25, h - 0.5], [w - 0.5, 0.6], Math.min(w, h) * 0.75, { rampa: "kverm", tons: [q(base + 1), q(base), q(base - 1), q(base - 1)], sombra: -1, perfil: "folha", ctrl: [w * 0.25, h * 0.25] });
    return d.pintor();
  };
  // lóbulo do meio: plano de lado (YZ), sobe e cai para trás
  C("crista", [0, 56, -15], [0, 10, 14], lobulo(14, 10, 2), { nome: "crista_meio" });
  // lóbulos laterais: de frente a ficha mostra a crista ABERTA (~28 de largura). 1ª tentativa (planos de lado girados
  // 35°) lia coluna fina; agora são planos de FRENTE (XY) abertos 30° para fora e girados 25° para trás, maiores
  for (const s of [-1, 1])
    C("crista", [s > 0 ? 1 : -12, 54, -12], [11, 9, 0], lobulo(11, 9, 2), { nome: `crista_${s > 0 ? "e" : "d"}`, rot: [0, -15 * s, 12 * s]   /* v20 j: 25° abria como chifre na horizontal (topo +121%); mais curto e mais em pé. v20 i: com −58° os 2 lóbulos CRUZAVAM o centro (cada um tombava para o lado oposto); agora abrem para fora */, pivo: [s * 1, 55.5, -12] });   // v20 e: crista 24% estreita na comparação
  return Cube.all.length;
};
"ok";
