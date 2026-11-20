// Esporocó #003 v6 — CABEÇA (v8). Crânio creme 10 × 8 × 8 sobre o pescoço longo; a crina tem só 1 px de cada lado
// (a v7 era um "capacete" de 16 de largura com uma janela de rosto).
// O que carrega o OLHAR da ficha ("de quem já escolheu o alvo", pedido do dono: ar de sensualidade):
//   - olho em FENDA OBLÍQUA (v9): o cílio preto em degrau (2 px altos do lado de fora, 2 px baixos do lado do
//     bico, com a pálpebra malva por cima), e a fenda de 1 px subindo para fora: branco e íris escura embaixo do
//     lado do bico, íris clara e branco em cima do lado de fora. É a inclinação que lê "já escolheu o alvo";
//   - rubor de 2 px na maçã do rosto;
//   - a mecha grossa da crina cobre o terço de fora do olho DIREITO dela (parte_crina.js).
// Bico amarelo em gancho (2 de largura) e barbela em 2 gotas penduradas sob o bico, na frente do pescoço.
// Pálpebras: 2 planos 4 × 2 guardados dentro da cabeça; a animação traz para a frente e ela pisca devagar.
window.PARTE_cabeca = () => {
  const { G, C, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);     // coluna a partir da frente
  // rosto 10 × 8 (linha 0 = topo; coluna 0 = lado direito dela, à esquerda de quem olha de frente)
  const ROSTO = [
    "..........",
    "mm......mm",
    "kkmm..mmkk",
    "WGkk..kkGW",
    "..PW..WP..",
    ".rr....rr.",
    "..........",
    "...dddd...",
  ];
  ROSTO.forEach((l, k) => { if (l.length !== 10) throw new Error("ROSTO linha " + k + " " + l.length); });
  const olho = ch => ch === "k" ? tom("pretoc", 4) : ch === "m" ? tom("malva", 1) : ch === "W" ? tom("alvo", 0)
    : ch === "G" ? tom("iris", 1) : ch === "P" ? tom("iris", 3) : ch === "g" ? tom("iris", 0) : ch === "r" ? tom("corado", 1) : null;
  const cranio = (f, i, j, w, h) => {
    if (f === "up") return tom("crina", 2);
    if (f === "down") return tom("cre", 3);
    if (f === "south") return tom("crina", 3);
    if (f === "north") {
      const ch = ROSTO[j][i];
      const o = olho(ch);
      if (o) return o;
      return tom("cre", ch === "d" ? 2 : 1);                         // creme LISO
    }
    const k = col(f, i, w);
    if (k >= 5) return tom("crina", 3);                              // debaixo da crina
    // de lado (v10b): o cílio de fora dobra a quina (2 px) e sobe (o "gatinho"); embaixo, o canto branco e 1 px de
    // íris escura — de perfil ela tem olho, como na ficha
    if (j === 2 && k <= 1) return tom("pretoc", 4);
    if (j === 1 && k === 2) return tom("pretoc", 4);
    if (j === 1 && k <= 1) return tom("malva", 1);                   // a pálpebra também dobra a quina
    if (j === 3 && k === 0) return tom("alvo", 0);
    if (j === 3 && k === 1) return tom("iris", 3);
    return tom("cre", k >= 4 ? 2 : j >= 6 ? 2 : 1);                  // sombra junto da crina e no queixo
  };
  // fechada: a pálpebra malva em cima e a linha de cílios embaixo
  const palpebra = (f, i, j, w, h) => j === 0 ? tom("malva", 0) : tom("pretoc", 4);
  const bico = ponta => (f, i, j, w, h) => {
    if (f === "up") return tom("amar", ponta ? 1 : 0);
    if (f === "down") return tom("amar", 4);
    if (ponta) return tom("amar", j === 0 ? 2 : 3);                  // a ponta do gancho escurece
    return tom("amar", j === 0 ? 1 : 3);                             // em cima claro; embaixo a mandíbula
  };
  const gota = (f, i, j, w, h) => {
    if (f === "up") return tom("crina", 1);
    if (f === "down") return tom("crina", 4);
    if (f === "north") return tom("crina", j === 0 ? 1 : j === h - 1 ? 3 : 2);
    return tom("crina", j === h - 1 ? 4 : 3);
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 13, 0]);
  G("cabeca", "corpo", [0, 28, -3]);
  C("cabeca", [-5, 28, -7], [10, 8, 8], cranio, { nome: "cabeca" });
  G("palpebras", "cabeca", [0, 32, -7]);
  C("palpebras", [-5, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_e" });
  G("bico", "cabeca", [0, 31, -7]);
  C("bico", [-1, 30, -9], [2, 2, 2], bico(false), { nome: "bico" });
  C("bico", [-1, 29, -10], [2, 2, 1], bico(true), { nome: "bico_ponta", rot: [12, 0, 0], pivo: [0, 31, -9] });
  G("barbela", "cabeca", [0, 29.5, -8]);
  C("barbela", [-1, 26.5, -8.5], [1, 3, 1], gota, { nome: "barbela_d", rot: [0, 0, 6], pivo: [0, 29.5, -8] });
  C("barbela", [0, 26.5, -8.5], [1, 3, 1], gota, { nome: "barbela_e", rot: [0, 0, -6], pivo: [0, 29.5, -8] });
  return Cube.all.length;
};
"ok";
