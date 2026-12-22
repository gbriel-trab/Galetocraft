// Vagaló #009 v20 — CABEÇA: 1 caixa 6 × 6 × 6 (y 11,5–17,5, z −7…−1; c1), rosto creme com o alto verde-azulado; olhos
// castanhos BRAVOS que DOBRAM A QUINA (lição do crítico do Axococó: de perfil o olho tem de aparecer; 1 olho e 1 pupila
// por lado); bico amarelo em gancho (2 peças), barbela vermelha; CRISTA vermelha de 3 lóbulos (raiz + 2 planos
// cruzados); 2 ANTENAS de vaga-lume com a ponta de luz; a JUBA verde-azulada espetada (1 plano atrás + 2 de lado).
// Ficha (10,7 px/u): cabeça ±3,5 (y 11,5–17,5), olhos y 14,7–16,3; bico y 13,1–14,5, 1,6 u para a frente; barbela
// y 11,4–12,9; crista ±2,5 até y 20; antenas da testa (±1,2, y 18) até a ponta (±4,2, y 22,5); juba de costas ±5,
// y 10,5–16,5; de perfil as pontas da nuca vão até z +1,8.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 11.5, -3.5]);
  G("maxila", "cabeca", [0, 13, -7]);
  G("crista", "cabeca", [0, 16.5, -4], R(40, 0, 0));   // e4 (crítico e3): enterrada 1 u, 40° para trás   // e3: a crista varre para trás (ficha)
  G("palpebra_d", "cabeca", [-2, 16.5, -6]);
  G("palpebra_e", "cabeca", [2, 16.5, -6]);

  // c1 (crítico: "testa verde que a ficha não tem", olho escuro de olheira, sobrancelha reta): cabeça 6 × 6 × 6
  // (y 11,5–17,5 como a ficha), rosto todo creme. OLHO 2 × 2: a coluna de fora toda branca, a de dentro preta em cima e
  // castanha embaixo; a SOBRANCELHA é 1 linha em V: o pixel de fora em cima do branco, o de dentro 1 abaixo (o preto
  // do olho continua a linha, descendo para o bico)
  const ROSTO = V.mapa([
    "MMMMMM",   // e3 (crítico e2: perdeu a máscara azul em V e o olho turquesa bravo)
    "BMMMMB",
    "IBMMBI",
    "IPMMPI",
    "MMMMMM",   // a garganta branca fica no tórax (o V branco)
    "MMMMMM",
  ], -3, 17.5);
  // m2 (crítico: "olheira/óculos escuros": preto em cima e marrom embaixo, o branco só no lado): olho 2 × 2 com o
  // BRANCO em cima-fora, a íris embaixo-fora, a pupila embaixo-dentro e creme em cima-dentro; sobrancelha preta de 1 tx
  // na fileira de cima, a ponta de dentro 1 tx mais baixa (V para o bico)
  // m2b (prancha m2: com a ponta de dentro na coluna do meio as 2 sobrancelhas emendavam numa faixa, "óculos"): a
  // sobrancelha é a diagonal de 2 tx marrom-escura (fora em cima, dentro 1 abaixo, sobre o olho); a pupila, preta
  const COR = { B: ["volive", 4, "liso"], K: ["volho", 4, "liso"], W: ["vluz", 0, "liso"], I: ["vluz", 0.8, "liso"], P: ["volive", 4, "liso"], M: ["vteal", 0.8, "liso"] };   // e3: máscara no azul claro (o salto de luz da face, só medida na cabeça, foi a 29)
  // creme em TRAÇOS (V.traco): 2 tons vizinhos alternando por coluna, 1 tom mais escuro a cada 2 fileiras para baixo
  const creme = (a, y, borda) => {
    const r = Math.floor(17.5 - y);
    return ["vcreme", Math.min(4, Math.floor(0.2 + r * 0.2 + borda) + V.traco(a + 3, r)), "liso"];
  };
  // LADO (k = z + 7, da frente para trás): o olho dobra a quina (íris castanha na 1ª coluna, branco na 2ª: de perfil
  // olha para a frente, como a ficha), a sobrancelha por cima; creme na frente e na bochecha, verde-azulado atrás
  const LADO = (z, y) => {
    const k = Math.floor(z + 7);
    if (y >= 14.5 && y < 16.5 && k <= 1) return k === 0 && y < 15.5 ? "P" : "I";
    if (y >= 16.5 && k <= 1) return "B";
    if (y >= 14.5 && k <= 3) return "T";   // a máscara azul dá a volta no olho
    if (k <= 2 || (y < 14.5 && k <= 4)) return "C";
    return "T";
  };
  C("cabeca", [-3, 11.5, -7], [6, 6, 6], (f, x, y, z) => {
    if (f === "north") {
      const c = ROSTO(x, y) || "C", r = Math.floor(17.5 - y);
      if (c === "M") return ["vteal", Math.max(0, 2.2 - r * 0.3 + V.traco(x + 3, r) * 0.5), "liso"];   // e3: máscara em traços (salto de luz)
      if (c === "B") return ["vteal", 2.6, "liso"];
      if (c === "I") return ["vluz", 2.4, "liso"];
      if (c === "C" && r >= 4) return ["vcreme", r === 4 ? 2.2 : 1.4, "liso"];
      return c === "C" ? creme(x, y, 0) : COR[c];
    }
    if (f === "east" || f === "west") {
      const c = LADO(z, y), k = z + 7;
      if (c === "T") return ["vteal", Math.floor(1 + k * 0.15 + (17.5 - y) * 0.1) + V.traco(k, 17.5 - y), "liso"];
      return c === "C" ? creme(z, y, 0.3 + k * 0.12) : COR[c];
    }
    if (f === "down") return z < -2.5 ? creme(x, 15, 0.8 + (z + 7) * 0.4) : ["vteal", 3, "liso"];
    if (f === "up") return false ? null : ["vteal", V.mix(0.8 + (z + 5) / 4 * 2, x * 2, z * 2), "liso"];
    return ["vteal", V.mix(1.4 + (17.5 - y) * 0.4, x * 2, y), "liso"];
  }, { nome: "cabeca" });
  // pálpebras: caixa 2 × 2 × 2 escondida na quina (a piscada a leva 0,15 para fora e 0,2 para a frente)
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -2.9 : 0.9, 14.5, -6.9], [2, 2, 2], () => ["vcreme", 1.6, "liso"], { nome: `palpebra_${l}`, inflate: 0.05 });

  // BICO em gancho: o de cima 2 × 2 × 2 (y 13–15, 2 u para a frente); c1: alto #ffe866, frente #ffd23a, lado #f5b324,
  // baixo #e0901c; a maxila 2 × 1 × 1 recuada (osso próprio)
  C("cabeca", [-1, 13, -9], [2, 2, 2], (f, x, y) => {
    if (f === "up") return ["vbico", 0, "liso"];
    if (f === "down") return ["vbico", 3, "liso"];
    if (f === "north") return ["vbico", y < 14 ? 1.4 : 1, "liso"];
    return ["vbico", y < 14 ? 2.4 : 2, "liso"];
  }, { nome: "bico" });
  C("maxila", [-1, 12, -8], [2, 1, 1], (f) => (f === "up" ? ["vverm", 3, "liso"] : ["vbico", f === "down" ? 3.4 : f === "north" ? 2.6 : 3, "liso"]), { nome: "maxila" });
  // BARBELA: gota vermelha pendurada debaixo do bico
  C("cabeca", [-1.5, 9, -7.25], [3, 3, 1]   /* e5 (dono 06/12: barbela na ponta do bico = língua): sob a base do bico, colada na garganta */, (f, x, y) => ["vverm", f === "north" ? (Math.abs(x) < 0.5 ? 3.4 : y > 11.5 ? 0.6 : 1.4) : f === "south" ? 2.6 : 1.8, "liso"], { nome: "barbela" });   // e4 (crítico e3: 1 px): 2 lobos com a fenda no meio

  // CRISTA (c1, crítico: "tijolo cor de telha" pousado = cabelo à parte; ficha: leque na testa, 0,21 da altura): sem
  // raiz; plano de FRENTE 6 × 5 encostado na testa (z −6,5), 3 lóbulos em alfa (o do meio 2 px e o mais alto, os de
  // lado 1 px mais baixos, entalhe de 1 px) + plano de PERFIL 7 × 5 também com 3 lóbulos
  const TONS = { a: 0, b: 1, c: 2, d: 4 };
  // m1 (prancha c3: a crista de frente lia COROA — os lóbulos de 1 px em ameia): 3 PÉTALAS em leque, cada uma um plano
  // com a ponta redonda: a do meio 4 × 5 (a mais alta), as de lado 3 × 4 abertas 20° para fora (ficha FRENTE: o trevo)
  const PETALA = (linhas, xEsq) => V.mapa(linhas, xEsq, 17.5 + linhas.length);
  // m2 (crítico: as 3 pétalas não se separavam de frente, "coroa serrilhada"): a do meio 2 tx mais alta que as de lado,
  // topo de cada uma com a quina cortada, o entalhe vermelho-escuro de 1 tx descendo 2 tx entre elas
  // m3b (crítico: "massa salmão da largura da cabeça, peruca"): as colunas de fora da pétala do meio, da 3ª fileira
  // para baixo, são o entalhe escuro (d) que separa os 3 lóbulos
  const MEIO = PETALA([".aa.", "aaba", "aabb", "dabd", "dabd", "dbbd", "dbbd", "dbbd"], -2);   // e3 (crítico e2): crista de 8 u
  C("crista", [-2, 17.5, -6.5], [4, 8, 0], (f, x, y) => {
    const ch = MEIO(x, y);
    return ch && ch !== "." ? ["vverm", TONS[ch], "liso"] : null;
  }, { nome: "crista_frente" });
  for (const s of [-1, 1]) {
    const LAT = PETALA(s < 0 ? [".aa", "aab", "abb", "abb", "bbb"] : ["aa.", "baa", "bba", "bba", "bbb"], s < 0 ? -3.5 : 0.5);
    C("crista", [s < 0 ? -3.5 : 0.5, 17.5, -6.4], [3, 5, 0], (f, x, y) => {
      const ch = LAT(x, y);
      return ch && ch !== "." ? ["vverm", TONS[ch] + 0.4, "liso"] : null;
    }, { nome: `crista_${s < 0 ? "d" : "e"}`, rot: R(0, 0, -s * 20), pivo: [s * 2, 17.5, -6.4] });
  }
  const PERFIL = V.mapa([
    "......aa",   // e3: 3 lâminas de 2 u varridas para trás, 8 u de altura
    "....aaab",
    "..aa.abb",
    ".aab.ab.",
    "aaab.bb.",
    "abbbbbb.",
    "bbcbbbb.",
    "bbcbbb..",
  ], -6.5, 25.5);
  C("crista", [0, 17.5, -6.5], [0, 8, 8], (f, x, y, z) => {
    const ch = PERFIL(z, y);
    return ch && ch !== "." ? ["vverm", TONS[ch], "liso"] : null;
  }, { nome: "crista_perfil" });

  // ANTENAS (c1, crítico: 6 sólidos grossos e curtos; o Volbeat tem antena fina e longa): 1 plano 4 × 7 por lado,
  // girado 35° (a ponta vai para trás: aparece de frente e de perfil), haste de 1 px marrom-escura curvando para fora
  // até |x| ~4, 2 u acima da crista, e a ponta 2 × 2 amarelo-pálida que brilha (PC.LUZ)
  // m2 (crítico: subiam retas e paralelas das quinas, "poste/pirulito", haste de 1 tx = fio; a ficha as tira do meio
  // da testa, por trás da crista, abrindo em V até (±4,2; +4,5)): 1 plano 4 × 6 por lado (Y 20°), haste de 2 tx em curva
  // de dentro-baixo para fora-cima, bulbo oval 3 × 2 amarelo-pálido que brilha (PC.LUZ)
  // m2b (prancha m2: 1 u acima da crista o bulbo lia chifre amarelo): 8 de altura, a haste em curva aparece ao lado
  // da pétala do meio e por cima dela, bulbo 2 × 2 (passa de 24 u: o crítico aceita, a massa vai a 22,5)
  const ANT = ["HH..", "HHH.", ".HHH", ".HHH", "..HH", "..HH", "..H.", "..H."];   // Libelocó: as antenas viram as PENAS da crista varridas para trás
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`antena_${l}`, "cabeca", [s * 1, 17.5, -5]);
    C(`antena_${l}`, [s < 0 ? -5 : 1, 17.5, -5], [4, 8, 0], (f, x, y) => {
      const i = Math.floor(s < 0 ? -1 - x : x - 1), j = Math.floor(25.5 - y);
      const ch = ANT[j] && ANT[j][i];
      if (!ch || ch === ".") return null;
      return ["vverm", j < 2 ? 0.4 : 1 + j * 0.3, "liso"];
    }, { nome: `antena_${l}`, rot: R(65, -s * 12.5, 0), pivo: [s * 1, 17.5, -5] });
  }

  // JUBA verde-azulada espetada (ficha COSTAS: ±5, y 10,5–16,5, pontas para fora e para baixo; FRENTE: pontas dos lados
  // da cabeça; PERFIL: pontas da nuca para trás até z +1,8): 1 plano atrás da cabeça + 2 planos de lado
  const JUBA = [
    "...TTTT...",
    "..TTTTTT..",
    "TTTTTTTTTT",
    ".TTTTTTTT.",
    "TTTTTTTTTT",
    ".TTTTTTTT.",
    ".TTTTTTTT.",
    "..T.TT.T..",
  ];
  const borda = (L, i, j) => !(L[j][i - 1] === "T" && L[j][i + 1] === "T" && L[j + 1] && L[j + 1][i] === "T");
  C("cabeca", [-5, 9.5, -0.9], [10, 8, 0], (f, x, y) => {
    const i = Math.floor(x + 5), j = Math.floor(17.5 - y);
    if (!JUBA[j] || JUBA[j][i] !== "T") return null;
    return ["vteal", borda(JUBA, i, j) ? 1 : V.mix(1.6 + j * 0.3, x * 2, y), "liso"];
  }, { nome: "juba" });
  const NUCA = [
    "TTT..",
    "TTTTT",
    "TTTT.",
    "TTTTT",
    "TTT..",
    "TTTT.",
  ];
  for (const s of [-1, 1])
    C("cabeca", [s * 3.1, 11.5, -2.5], [0, 6, 5], (f, x, y, z) => {
      const i = Math.floor(z + 2.5), j = Math.floor(17.5 - y);
      if (!NUCA[j] || NUCA[j][i] !== "T") return null;
      return ["vteal", NUCA[j][i + 1] !== "T" ? 1 : V.mix(1.8 + j * 0.3 + i * 0.1, z * 2, y), "liso"];
    // c1 (crítico: de frente o plano de quina virava fio): girado Y 30°, as pontas de trás saem para fora
    }, { nome: `juba_${s < 0 ? "d" : "e"}`, rot: R(0, s * 30, 0), pivo: [s * 3.1, 14.5, -2.5] });
  return "cabeca ok";
};
