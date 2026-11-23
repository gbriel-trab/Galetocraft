// Cocórak v80 — CABEÇA (23/11, refeita). Dono: "ele é um galo primeiramente, essa cabeça quadrada não combina muito bem
// com ele, a cabeça dele sobe afinando, ele tem uma leve bochecha também, e as marcações azuis estão formando um
// sorriso estranho nele". Depois, sobre o capuz de placas em triângulo (2 placas a 45° da gola até a crista): "esquece
// esse formato de triângulo, está assombroso" — saiu inteiro (placas, pontas, nuca).
// Agora: cabeça COMPACTA de galo em 3 blocos que afinam de leve para cima (Snorlax: degrau = linha de luz):
//   BOCHECHA 19 (y 42–48, a mais larga: a "leve bochecha") ▸ ROSTO 15 (y 47–53) ▸ TOPO 11 (y 53–55, raiz da crista).
// Medido na ficha (grade em unidades): olho colado no bico (|x| 1,5–3,5, y 48–49,5); sobrancelha brava em V que se
// encontra em cima do bico e sobe para fora; raiz vermelha da crista entre elas; a marca roxa CONTORNA o canto de fora
// do olho e DESCE pela beira da bochecha, levemente para fora — nunca vira para o bico (era isso o "sorriso"); de
// perfil o olho fica logo atrás da base do bico e a marca corre para trás e para baixo, com a cunha de cima subindo
// para a nuca. Pintura em coordenadas do mundo (atravessa os blocos sem emenda): rosto à mão, o resto creme da ficha.
window.PARTE_cabeca = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cabeca", "pescoco", [0, 46, -4]);
  const COR = {
    V: ["kverm", 1], v: ["kverm", 2], B: ["kcreme", 0], b: ["kcreme", 1], c: ["kcreme", 2], s: ["kcreme", 3],
    L: ["kescuro", 2], P: ["kescuro", 4], Y: ["kamarelo", 0], y: ["kamarelo", 1], o: ["kamarelo", 3],
    R: ["kroxo", 2], r: ["kroxo", 3],
  };
  // DE FRENTE: linha = y (de 54 a 43), coluna = |x| arredondado (0 = meio). "." = creme da ficha.
  // marca: cunha de 2 px colada no canto de fora do olho (y 48–50), afina para 1 px e desce pela beira da bochecha
  // (|x| 6 → 7) até y 43 — "lágrima de guerra", não colchete nem sorriso
  const FRENTE = {
    54: "VVbbbb",
    53: "VVVbbb",
    52: "VVVbBBbb",
    51: "VVBBBBbb",
    50: "VbbLLRRR",
    49: "..LPYRRR",
    48: "..coyrRR",
    47: "..cbcbRRR",
    46: "..cbbccRRb",
    45: "..cbbccRRb",
    44: "..ccccccRR",
    43: "..ccccccRr",
    42: "..sssssssr",
  };
  // DE LADO: linha = y, coluna = t (unidades atrás da frente do rosto, z = −10,5). Olho na quina da frente, sobrancelha
  // por cima; a marca sai de trás do olho: a cunha de cima sobe para a nuca e a faixa desce para trás pela bochecha
  const LADO = {
    52: "bbbbRRR",
    51: "BBbRRR",
    50: "LLRRR",
    49: "PYRR",
    48: "yyrRR",
    47: "cccRR",
    46: "cbbRRR",
    45: "cbbbRR",
    44: "cbbbRRR",
    43: "cccccRR",
    42: "ssssssr",
  };
  const pinta = (vista, X, Y, Z, f) => {
    const row = Math.floor(Y);
    let k;
    if (vista === "frente" && f === "north") { const l = FRENTE[row]; k = l && l[Math.round(Math.abs(X) - 0.01)]; }
    else if (vista === "perfil" && (f === "east" || f === "west")) { const l = LADO[row]; k = l && l[Math.floor(Z + 10.5)]; }
    return k && k !== "." ? COR[k] : undefined;
  };
  // o resto é o creme da ficha (rosto centrado em x 1,5: espelho do lado esquerdo; de perfil 7,5 atrás e 1,5 acima)
  const base = { pinta, espelho: 1.5, desloca: { frente: [0, 0, 0], perfil: [0, 1.5, 7.5], costas: [0, 0, 0] }, rampa: "kcreme", volume: K.OVO_CABECA };
  // BOCHECHA 19 × 6 × 10 (y 42–48), 0,5 atrás da frente do rosto: a massa de penas creme em volta da cara (na ficha o
  // creme das bochechas vai a ±9,5) — a mais larga; a marca desce pela beira
  K.CP("cabeca", [-9.5, 42, -10], [19, 6, 10], { ...base, so: ["kcreme"], luzExtra: { down: 0.6 } }, { nome: "bochecha" });
  // ROSTO 15 × 6 × 9,5 (y 47–53): olhos, sobrancelha, raiz da crista; nuca dourada atrás
  K.CP("cabeca", [-7.5, 47, -10.5], [15, 6, 9.5], { ...base, so: ["kcreme", "kverm", "kouro"] }, { nome: "rosto" });
  // TOPO 11 × 2 × 7,5 (y 53–55), 1 u atrás da frente: a cabeça afina para a crista
  K.CP("cabeca", [-5.5, 53, -9.5], [11, 2, 7.5], { ...base, so: ["kcreme", "kverm"] }, { nome: "topo" });
  // PENAS DA BOCHECHA (dono, 23/11: "essas penas soltas ao lado do rosto não deveriam estar coladas nele? e apontadas
  // levemente para trás"). Antes: plano solto 4 u atrás da cara, no pescoço, apontando reto para o lado. Agora cada lado
  // é um plano PRESO na lateral da bochecha (a raiz entra 1,5 u na cabeça), no osso da cabeça (vira com ela), e girado
  // para TRÁS: de frente os tufos saem ao lado do rosto, de perfil varrem para trás por cima da juba (ficha de perfil).
  // 3 tufos grandes que nascem de uma base cheia; raiz no creme da cara, ponta mais clara, beira de baixo mais escura.
  const triP = (P, A, B, Cc) => {
    const d = (p, q, r) => (p[0] - r[0]) * (q[1] - r[1]) - (q[0] - r[0]) * (p[1] - r[1]);
    const d1 = d(P, A, B), d2 = d(P, B, Cc), d3 = d(P, Cc, A);
    return !((d1 < 0 || d2 < 0 || d3 < 0) && (d1 > 0 || d2 > 0 || d3 > 0));
  };
  // (u = para fora a partir da raiz, v = y)
  // (2ª, dono: "deixe mais apontado para trás, ficou parecendo brânquias de axolote": 3 tufos em leque — para cima, para
  // fora e para baixo — liam brânquia) agora os 3 tufos apontam JUNTOS para trás e levemente para baixo, penteados
  const TUF = [
    [[0, 55.5], [0, 51.5], [11, 52.5]],       // de cima, atrás do olho
    [[0, 52.5], [0, 48], [13, 48.5]],         // do meio, o mais comprido
    [[0, 49], [0, 44.5], [11.5, 44]],         // de baixo
    [[0, 55.5], [0, 44.5], [4.5, 45]],        // base cheia (metade de baixo)
    [[0, 55.5], [4.5, 54], [4.5, 45]],        // base cheia (metade de cima)
  ];
  const penaBoch = (u, v) => {
    for (const [A, B, T] of TUF) {
      if (!triP([u, v], A, B, T)) continue;
      const bx = (A[0] + B[0]) / 2, by = (A[1] + B[1]) / 2, L2 = (T[0] - bx) ** 2 + (T[1] - by) ** 2;
      const along = ((u - bx) * (T[0] - bx) + (v - by) * (T[1] - by)) / L2;
      const lo = A[1] < B[1] ? A : B, ex = T[0] - lo[0], ey = T[1] - lo[1];
      const dist = Math.abs((u - lo[0]) * ey - (v - lo[1]) * ex) / Math.hypot(ex, ey);
      return dist < 0.9 && A[0] === B[0] && T[0] > 4.5 ? 2.3 : along > 0.6 ? 0.3 : 1;
    }
    return null;
  };
  // 1ª: raiz em z −6 e 32° para trás → o tufo entrava na gola (|x| 12, z −6 a 3) e sumia quase inteiro. Agora a raiz
  // fica 2,5 u mais à frente na bochecha (z −8,5) e abre só 22°: o tufo passa À FRENTE da gola e só a ponta vai por cima
  // deitadas 62° para trás, quase rentes à lateral da cabeça; raiz em |x| 7 (dentro do rosto, 7,5, e da bochecha, 9,5)
  const RAIZ = 7, ABRE = 62, ZR = -7.5;
  for (const s of [1, -1]) {
    const L = 14, de = [s > 0 ? RAIZ : -RAIZ - L, 43, ZR], tam = [L, 14, 0];
    C("cabeca", de, tam, (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + tam[1] - j - 0.5, u = s > 0 ? x - RAIZ : -RAIZ - x;
      const t = penaBoch(u, y);
      return t === null ? null : tom("kcreme", t);
    }, { nome: `penas_bochecha_${s > 0 ? "e" : "d"}`, rot: [0, -s * ABRE, 0], pivo: [s * RAIZ, 46, ZR] });
  }
  // SOBRANCELHAS (dono: "acima dos olhos tem uma leve sobrancelha e já sobe para a crista"): peça creme clara em ângulo
  // BRAVO (ponta de dentro baixa, encontra a outra em cima do bico; sobe 17° para fora), 0,7 à frente do rosto — lê de
  // frente, de perfil (aba sobre o olho) e no 3/4; osso próprio para a expressão na Rinha
  G("sobrancelhas", "cabeca", [0, 50.5, -10.5]);
  for (const s of [1, -1]) {
    C("sobrancelhas", [s > 0 ? 0.5 : -7, 50, -11.2], [6.5, 1.5, 1.7], (f, i, j, w, h) =>
      f === "down" ? tom("kcreme", 3) : f === "up" ? tom("kcreme", 0) : tom("kcreme", j === 0 ? 0 : 1),
      { nome: `sobrancelha_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 17], pivo: [s * 0.5, 50.2, -10.5] });
  }
  // BICO grande e curvo (ficha de perfil: base 3,5 de altura, 6 de comprido, ponta caída): mandíbula de cima + gancho
  const bico = (f, i, j, w, h) => f === "up" ? tom("kamarelo", 0) : f === "down" ? tom("kamarelo", 3)
    : (f === "east" || f === "west") && j === h - 1 ? tom("kamarelo", 4) : tom("kamarelo", f === "north" ? 1 : 2);
  // (23/11, liberdade do dono) a ponta era uma caixinha reta na frente da base (pilha de caixas amarelas). Agora o
  // GANCHO da ficha: a base presa no rosto (5 × 3, y 47–50) e o gancho girado 30° no topo da base, a ponta caindo por
  // cima da mandíbula de baixo; topo claro, ponta e barriga do gancho mais escuras
  C("cabeca", [-2.5, 47, -14], [5, 3, 3.5], bico, { nome: "bico" });
  C("cabeca", [-1.75, 45.5, -17], [3.5, 3.5, 3.5], (f, i, j, w, h) => {
    if (f === "up") return tom("kamarelo", 0);
    if (f === "down" || f === "north") return tom("kamarelo", f === "north" && j < h - 1 ? 2 : 3);
    return tom("kamarelo", j >= h - 1 ? 3.6 : j === 0 ? 1 : 2);
  }, { nome: "bico_ponta", rot: [30, 0, 0], pivo: [0, 49.5, -14] });
  G("maxila", "cabeca", [0, 47, -10.5]);
  C("maxila", [-1.5, 45.5, -14], [3, 1, 3.5], (f) => tom("kamarelo", f === "up" ? 2 : 3), { nome: "maxila" });
  // BARBELA: 2 lóbulos grandes pendurados debaixo da base do bico, livres na frente da gola
  // (23/11) lia 2 dados vermelhos: pintada como GOTA — brilho no alto do meio, beiras e cantos de baixo mais escuros
  const barb = (f, i, j, w, h) => {
    if (f === "up") return tom("kverm", 1);
    if (f === "down") return tom("kverm", 3);
    const u = (i + 0.5) / w, v = (j + 0.5) / h, b = Math.min(u, 1 - u);
    let t = 1.2 + v * 1.4;
    if (b > 0.28 && v > 0.15 && v < 0.5) t -= 1;          // brilho
    if (b < 0.2) t += 0.6;                                // beira
    if (v > 0.75 && b < 0.3) t += 0.9;                    // canto de baixo arredondado
    return tom("kverm", t);
  };
  // (23/11, "subir a nota") cada lóbulo era um cubo: agora GOTA de 2 blocos — o de cima mais estreito e raso (preso
  // debaixo do bico), o de baixo cheio (ficha: os lóbulos pendem mais gordos embaixo)
  for (const [x0, l] of [[-4, "d"], [0.25, "e"]]) {
    C("cabeca", [x0 + 0.5, 43.6, -14], [2.75, 2.2, 3.5], barb, { nome: `barbela_${l}_alto` });
    C("cabeca", [x0, 40.6, -14.5], [3.75, 3.4, 4.5], barb, { nome: `barbela_${l}` });
  }
  // PÁLPEBRAS (piscar): placas creme sobre o olho (|x| 2,5–4,5, y 48–50), escondidas 0,4 atrás da face; o idle traz 0,5
  G("palpebras", "cabeca", [0, 49, -10.5]);
  for (const s of [-1, 1]) C("palpebras", [s > 0 ? 2.5 : -4.5, 48, -10.1], [2, 2, 1], (f, i, j) => tom("kcreme", j === 0 ? 0 : 1), { nome: `palpebra_${s > 0 ? "e" : "d"}` });
  // CRISTA: as 3 penas de chama da ficha em 2 planos cruzados, cada um recortado pela silhueta da própria ficha.
  G("crista", "cabeca", [0, 56, -4]);
  const cristaProj = (vista) => K.proj({ vista, so: ["kverm"], transparente: true, semLuz: true, desloca: [0, 0, 6] });
  const pf = cristaProj("frente"), pp = cristaProj("perfil");
  const cf = C("crista", [-16, 52, -5], [32, 16, 0], pf, { nome: "crista_frente" }); pf.cubo = cf; pf.de = [-16, 52, -5]; pf.tam = [32, 16, 0];
  const cp = C("crista", [0, 52, -19], [0, 16, 30], pp, { nome: "crista_perfil" }); pp.cubo = cp; pp.de = [0, 52, -19]; pp.tam = [0, 16, 30];
  return Cube.all.length;
};
"ok";
