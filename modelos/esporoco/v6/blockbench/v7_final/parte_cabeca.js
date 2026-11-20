// Esporocó #003 v6 — CABEÇA. Rosto creme 10 × 9 emoldurado pela crina (parte_crina.js).
// O que identifica o rosto na ficha, em ordem de leitura:
//   1. o OLHAR: pálpebra preta grossa e quase reta (olho meio fechado, "de quem já escolheu o alvo"), com o cílio
//      subindo no canto de fora; íris verde com a pupila do lado do bico; branco dos dois lados;
//   2. bico amarelo pequeno em gancho (2 de largura = 1/5 do rosto), em 2 blocos;
//   3. barbela vermelha em 2 gotas penduradas sob o bico.
// Sem sobrancelha em relevo: o rosto dela é liso (a moldura é a crina).
window.PARTE_cabeca = () => {
  const { G, C, tom, sv, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);     // coluna a partir da frente
  // rosto 10 × 9 (linha 0 = topo; coluna 0 = lado direito dela, à esquerda de quem olha de frente)
  // k = pálpebra/cílio, W = branco, G = íris clara, P = pupila (íris escura), d = sombra, . = creme
  // v7 (pedido do dono: "ar de sensualidade"): OLHAR SEMICERRADO. e = pálpebra aparente, k = linha de cílios,
  // o olho é uma fenda de 1 px (W branco, G íris clara, P pupila), r = rubor. Fica 1 linha acima do bico.
  const ROSTO = [
    "..........",
    "keee..eeek",
    "Wkkk..kkkW",
    "WGPW..WPGW",
    ".r......r.",
    "..........",
    "..........",
    "..........",
    "...dddd...",
  ];
  ROSTO.forEach((l, k) => { if (l.length !== 10) throw new Error("ROSTO linha " + k + " " + l.length); });
  const olho = ch => ch === "k" ? tom("pretoc", 4) : ch === "W" ? tom("alvo", 0) : ch === "G" ? tom("iris", 1) : ch === "P" ? tom("iris", 2)
    : ch === "e" ? tom("corado", 1) : ch === "r" ? tom("corado", 1) : null;
  const cranio = (f, i, j, w, h) => {
    if (f === "up") return tom("crina", 2);
    if (f === "down") return tom("cre", 4);
    if (f === "south") return tom("crina", 3);
    if (f === "north") {
      const ch = ROSTO[j][i];
      const o = olho(ch);
      if (o) return o;
      if (ch === "d") return tom("cre", 2);
      return tom("cre", 1);                                          // v3: creme LISO (o pontilhado manchava o rosto)
    }
    const k = col(f, i, w);
    if (k >= 5) return tom("crina", 3);                              // debaixo da cortina da crina
    // a pálpebra dobra a quina e termina no cílio (2 px + 1 px subindo); o branco aparece no canto
    if (j === 1 && k <= 1) return tom("pretoc", 4);                  // de lado: o delineado dobra a quina…
    if (j === 0 && k === 2) return tom("pretoc", 4);                 // …e sobe (o cílio puxado)
    if ((j === 2 || j === 3) && k === 0) return tom("alvo", 0);      // canto branco do olho
    return tom("cre", k >= 4 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo
  };
  const bico = ponta => (f, i, j, w, h) => {
    if (f === "up") return tom("amar", ponta ? 1 : 0);
    if (f === "down") return tom("amar", 4);
    if (ponta) return tom("amar", j === 0 ? 2 : 3);                  // a ponta do gancho escurece
    return tom("amar", j === 0 ? 1 : 3);                             // em cima claro; embaixo a mandíbula
  };
  // gota da barbela: brilho em cima do lado de fora, sombra embaixo
  const gota = s => (f, i, j, w, h) => {
    if (f === "up") return tom("crina", 1);
    if (f === "down") return tom("crina", 4);
    if (f === "north") return tom("crina", j === 0 ? 1 : j === h - 1 ? 3 : 2);
    return tom("crina", j === h - 1 ? 4 : 3);
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 12, 0]);
  G("cabeca", "corpo", [0, 26, -2]);
  C("cabeca", [-5, 26, -7], [10, 9, 9], cranio, { nome: "cabeca" });
  // pálpebras: 2 planos 4 × 1 na altura do olho, guardados 0,4 px DENTRO da cabeça; a animação traz para a
  // frente (z −0,6) para ela piscar devagar. No repouso não aparecem.
  const palpebra = (f, i, j, w, h) => tom("corado", 1);
  G("palpebras", "cabeca", [0, 31.5, -7]);
  C("palpebras", [-5, 31, -6.6], [4, 1, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 31, -6.6], [4, 1, 0], palpebra, { nome: "palpebra_e" });
  G("bico", "cabeca", [0, 30, -7]);
  C("bico", [-1, 29, -9], [2, 2, 2], bico(false), { nome: "bico" });
  C("bico", [-1, 28, -10], [2, 2, 1], bico(true), { nome: "bico_ponta", rot: [12, 0, 0], pivo: [0, 30, -9] });
  G("barbela", "cabeca", [0, 27.5, -7]);
  // v2: 2 gotas separadas por 1 px e abertas em V invertido (juntas liam "língua")
  // v3: no pescoço, 1 px abaixo do bico (em 3/4 as gotas ao lado do bico liam "presas"); encostadas em cima
  C("barbela", [-1, 24.5, -7.6], [1, 3, 1], gota(-1), { nome: "barbela_d", rot: [0, 0, 6], pivo: [0, 27.5, -7] });
  C("barbela", [0, 24.5, -7.6], [1, 3, 1], gota(1), { nome: "barbela_e", rot: [0, 0, -6], pivo: [0, 27.5, -7] });
  return Cube.all.length;
};
"ok";
