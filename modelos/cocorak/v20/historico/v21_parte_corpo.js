// Cocórak v20 — CORPO (parte 1/6). Ficha de frente, em faixas de 4 u: ombros 39–40, barriga 45–48 (a mais larga,
// y 16–28, contando as asas fechadas), coxas 43. Ovo em 3 caixas com 1 degrau de cada lado (régua: arredondar = 1
// degrau por caixa, nunca escada de fatias):
//   corpo_baixo 32 × 10 × 30 (y 10–20) ▸ corpo 38 × 14 × 34 (y 18–32, o mais largo) ▸ corpo_alto 30 × 7 × 27 (y 32–39).
// PEITILHO: lâmina creme em V na frente do peito (as mechas pontudas da ficha), ponta em y ≈ 24.
// Roxo do esboço: o redemoinho da barriga (frente) — as listras das costas são da cauda.
window.PARTE_corpo = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  // redemoinho tribal da barriga em coordenadas do mundo (x −10..10, y 11..25), 20 × 14
  const RED = [
    "......######........",
    "....##########......",
    "...###......###.....",
    "..###........###....",
    "..##....#####.##....",
    "..##...##...####....",
    "..###...............",
    "...####........###..",
    ".....###########....",
    "..........####......",
    ".........###........",
    "........###.........",
    ".......##...........",
    "....................",
  ];
  const redemoinho = (x, y) => {
    const c = Math.floor((x + 13) * 20 / 26), r = Math.floor((30 - y) * 14 / 19);   // v21: redemoinho maior (26 × 19)
    return RED[r] && RED[r][c] === "#";
  };
  // pintura: penas em fileiras + volume do ovo inteiro (y 8 a 40) + o redemoinho roxo com borda dura na frente
  const roxo = K.marca(redemoinho);
  const comRoxo = (de, tam, base) => K.penas("kouro", de, tam, { y0: 8, y1: 40, base: base + 0.2, amp: 1.5,
    extra: (f, x, y) => f === "north" ? roxo(x, y) : null });
  const P = (nome, de, tam, base) => C("corpo", de, tam, comRoxo(de, tam, base), { nome });
  // v21 — revisor (corpo 3/10) e dono ("muitos blocos empilhados"): as 3 caixas empilhadas (28 → 38 → 32) liam
  // prateleiras. Agora um OVO como no Cobblemon: uma caixa-núcleo + abaulamentos de 1 degrau NAS FACES (lados,
  // frente/trás, em cima, embaixo), todos cobrindo a mesma altura — sem degrau de pilha. A parte mais larga fica
  // embaixo (lados y 12–28), como na ficha.
  P("corpo_nucleo", [-18, 10, -16], [36, 26, 30], 2);          // y 10–36
  P("corpo_lados", [-20, 12, -13], [40, 16, 24], 2);           // ±20 na barriga (a parte mais larga)
  P("corpo_frente", [-15, 12, -19], [30, 22, 36], 2);          // frente/trás: o ovo de perfil
  P("corpo_alto", [-14, 36, -13], [28, 4, 24], 1);             // tampa de cima (arredonda o ombro)
  P("corpo_baixo", [-14, 7, -13], [28, 3, 24], 2);             // fundo
  // PEITILHO em V (creme): borda de baixo em mechas pontudas que descem para o meio
  const peitilho = (f, i, j, w, h) => {
    const x = -12 + i + 0.5, y = 39 - j - 0.5;
    const L = 4, k = ((x + 12) % L + L) % L, meio = Math.abs(k - L / 2) / (L / 2);
    const fundo = 24 + Math.abs(x) * 0.9 + meio * 2.2;          // o V + o dente de cada mecha
    if (y < fundo) return null;
    if (y < fundo + 1) return tom("kcreme", 3);                  // contorno de baixo (sombra)
    // mecha: meio claro, beiradas 1 tom abaixo, divisa escura; mais escuro perto da gola (em cima) e claro na ponta
    const v = 1.1 + meio * 1.1 + (y - fundo) / 16 * 0.6;
    if (meio > 0.85) return tom("kcreme", 3);
    return PC.sv("kcreme", v, i, j, 11);
  };
  // v21: o peitilho virou mechas em plano na parte da gola (juba caindo no peito)
  return Cube.all.length;
};
"ok";
