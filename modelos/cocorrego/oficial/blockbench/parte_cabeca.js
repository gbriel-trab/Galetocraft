// Cocórrego #002 v6 — CABEÇA (v19: larga como na ficha, 18 × 13 × 14, com as bochechas 1 px para fora nos 7 px de
// baixo). O rosto se lê pelas formas GRANDES da ficha:
//   1. sobrancelhas em V em GEOMETRIA (barra 7 × 2 × 1 inclinada: preto embaixo, vermelho em cima), do bico até o
//      canto da cabeça, continuando numa pena vermelha que entra na crista;
//   2. bico saliente em 2 blocos (base 4 × 3 × 3 + ponta 2 × 2 × 3 curvada para baixo);
//   3. barbela vermelha em 2 lóbulos 3 × 5 × 3 (papo de lado) com a barba preta recortada embaixo;
//   4. bochechas em degrau com a marca em espiral (linhas pálidas, sem fundo).
// Olho 2 × 2 (branco + pupila do lado do bico), logo abaixo da sobrancelha. Sem granulado.
window.PARTE_cabeca = () => {
  const { G, C, X, tom, sv, frente } = PC;
  const L = (v, i, j) => sv("azulclaro", v, i, j);
  // rosto 18 × 13 (linha 0 = topo). B = raiz da crista, W/P = olho, k = sombra sob a sobrancelha,
  // l = penugem clara do queixo, d = sombra, . = azul-claro da cabeça
  const ROSTO = [
    ".......BBBB.......",
    "........BB........",
    "..................",
    "...Wk........kW...",
    "...WPk......kPW...",
    "...WWW......WWW...",
    "...ddd......ddd...",
    "..................",
    "..................",
    "......llllll......",
    ".....llllllll.....",
    "....ldlllllldl....",
    "...lldlllllldll...",
  ];
  ROSTO.forEach((l, k) => { if (l.length !== 18) throw new Error("ROSTO linha " + k + " " + l.length); });
  // espiral da bochecha: só as linhas pálidas (sem disco de fundo), 5 × 5
  const MARCA = [".###.", "#...#", "#.##.", "#....", ".####"];
  // nuca: raiz da crista (azul) em folha no meio, descendo em V; o resto azul-claro
  const NUCA = (i, j, w) => Math.abs(i + 0.5 - w / 2) < 5 - j * 0.6;
  const cranio = (f, i, j, w, h) => {
    if (f === "up") return sv("azul", 2.2, i, j);                 // alto da cabeça azul (raiz da crista)
    if (f === "down") return tom("azulclaro", 4);
    if (f === "north") {
      // v21: sem a espiral de frente (2 caracóis nas bochechas liam "tonto"); ela fica só de lado, na bochecha
      const ch = ROSTO[j][i];
      if (ch === "B") return tom("azul", 2);
      // v21b: o olho tem de LER (lição do Pirococó r13: fenda escura não serve): branco no tom mais claro, íris
      // castanho-avermelhada (não preta, para não fundir com a pálpebra) e a pálpebra no preto da sobrancelha
      if (ch === "W") return tom("branco", 0);
      if (ch === "P") return tom("verm", 4);
      if (ch === "k") return tom("pretoc", 3);
      if (ch === "l") return L(1 + (j - 9) * 0.25, i, j);
      if (ch === "d") return tom("azulclaro", 3);
      return L(1.5 + j * 0.12, i, j);
    }
    if (f === "south") return NUCA(i, j, w) ? sv("azul", 1.8 + j * 0.15, i, j) : L(2 + j * 0.1, i, j);
    const k = Math.floor((1 - frente(f, i, w)) * w);               // 0 = coluna da frente
    if (k <= 5) {                                                  // v22: continuação da sobrancelha, pintada
      const lp = 2 - Math.floor(k / 2);
      if (j === lp) return tom("pretoc", 3);
      if (j < lp) return tom("verm", 1);
    }
    if (j <= 1 && k >= 2) return sv("azul", 2, i, j);              // alto da cabeça desce 2 px de lado
    return L(1.6 + j * 0.12, i, j);
  };
  const topo = (f, i, j, w, h) => sv("azul", f === "up" ? 1.6 : 2.2, i, j);
  const bochecha = s => (f, i, j, w, h) => {
    // v20: mesmo degradê do crânio (a bochecha começa na linha 6 da cabeça): não vira placa clara de lado
    if (f === "up") return tom("azulclaro", 4);                   // v22: escura (a luz de cima clareava a borda)
    if (f === "down") return tom("azulclaro", 4);
    if (f === "east" || f === "west") {
      const k = Math.floor((1 - frente(f, i, w)) * w);             // 0 = frente
      const m = MARCA[j] && MARCA[j][k - 2];                       // v22: nas 5 linhas de cima (o rolo da gola cobria a de baixo)
      if (m === "#") return tom("azulclaro", 0);
      return L(1.6 + (j + 4) * 0.12, i, j);
    }
    return L(1.5 + (j + 4) * 0.12, i, j);
  };
  const bico = ponta => (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", ponta ? 0 : 1);
    if (f === "down") return tom("ouroc", 4);
    if (ponta) return tom("ouroc", j === h - 1 ? 4 : j === 0 ? 1 : 2);   // gancho: escurece até a ponta
    if (j === h - 1) return tom("ouroc", 3);                       // linha da boca
    return tom("ouroc", j === 0 ? 1 : 2);
  };
  // lóbulo: brilho no canto de cima de fora, sombra embaixo e do lado de dentro
  const lobulo = s => (f, i, j, w, h) => {
    if (f === "up") return tom("verm", 0);
    if (f === "down") return tom("verm", 4);
    if (f === "north") {
      const fora = s < 0 ? i === 0 : i === w - 1, dentro = s < 0 ? i === w - 1 : i === 0;
      if (j === h - 1) return tom("verm", dentro ? 3 : 2);
      if (dentro) return tom("verm", 2);
      return tom("verm", (fora && j < 2) ? 0 : 1);
    }
    return tom("verm", j === h - 1 ? 3 : 2);
  };
  const BARBA = ["kkkk", "kKKk", ".KK."];
  const barba = (f, i, j) => { const ch = BARBA[j] && BARBA[j][i]; return (!ch || ch === ".") ? null : tom("pretoc", ch === "K" ? 3 : 2); };
  const sobr = s => (f, i, j, w, h) => {
    if (f === "down") return tom("pretoc", 3);
    if (f === "up") return tom("verm", 0);
    if (f === "north" || f === "south") return j === h - 1 ? tom("pretoc", 3) : tom("verm", j === 0 ? 0 : 1);
    return tom("verm", 1);
  };
  // pena vermelha que continua a sobrancelha para trás, entrando na crista (plano de lado): linha 0 = em cima
  const PENA = ["RRRRRRr..", "RRRRRRRRr", "KKKKKKK.."];
  const penaVerm = (f, i, j, w, h) => {
    const k = Math.floor((1 - frente(f, i, w)) * w);
    const ch = PENA[j] && PENA[j][k];
    if (!ch || ch === ".") return null;
    return ch === "K" ? tom("pretoc", 3) : tom("verm", ch === "r" ? 0 : 1);
  };

  G("cocorrego", null, [0, 0, 0]);
  G("corpo", "cocorrego", [0, 10, 0]);
  G("cabeca", "corpo", [0, 40, -2]);
  C("cabeca", [-9, 39, -11], [18, 13, 14], cranio, { nome: "cabeca" });
  C("cabeca", [-7, 52, -9], [14, 1, 11], topo, { nome: "cabeca_topo" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    C("cabeca", [X(s, 9, 10)[0], 39, -10], [1, 9, 10], bochecha(s), { nome: `bochecha_${l}` });   // v22: até a altura do olho
    // sobrancelha: ponta de dentro junto ao bico (x ±2,5, y 49), sobe para fora até o canto da cabeça
    C("cabeca", [X(s, 1, 9)[0], 47, -11.8], [8, 3, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -25 * s], pivo: [1 * s, 48.5, -11.3] });
  }
  G("bico", "cabeca", [0, 47, -11]);
  C("bico", [-2, 45, -15], [4, 3, 4], bico(false), { nome: "bico" });
  C("bico", [-1, 43, -16.5], [2, 4, 2], bico(true), { nome: "bico_ponta", rot: [14, 0, 0], pivo: [0, 47, -15.5] });
  G("barbela", "cabeca", [0, 45, -12]);
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("barbela", [s < 0 ? -3 : 0, 40, -14], [3, 5, 3], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -3 * s], pivo: [1.5 * s, 45, -12.5] });
  C("barbela", [-2, 37, -14], [4, 3, 0], barba, { nome: "barbela_barba" });
  return Cube.all.length;
};
"ok";
