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
    const c = Math.floor((x + 10) * 20 / 20), r = Math.floor((25 - y) * 14 / 14);
    return RED[r] && RED[r][c] === "#";
  };
  // pintura: penas em fileiras + volume do ovo inteiro (y 8 a 40) + o redemoinho roxo com borda dura na frente
  const roxo = K.marca(redemoinho);
  const comRoxo = (de, tam, base) => K.penas("kouro", de, tam, { y0: 8, y1: 40, base: base + 0.2, amp: 1.5,
    extra: (f, x, y) => f === "north" ? roxo(x, y) : null });
  const P = (nome, de, tam, base) => C("corpo", de, tam, comRoxo(de, tam, base), { nome });
  P("corpo_baixo", [-14, 8, -14], [28, 8, 28], 2);
  P("corpo_meio", [-19, 14, -18], [38, 14, 34], 2);   // v20 f: o mais largo DESCE para y 14–28 (a ficha é larga na barriga de baixo)   // v20 c: 38 → 34 (a asa grossa cobre o flanco)   // nome ≠ do osso "corpo" (a animação acha o osso pelo nome)
  P("corpo_alto", [-16, 28, -16], [32, 10, 29], 1);      // v20 c: 32 (a asa encosta sem vão no ombro)
  P("peito", [-13, 24, -21], [26, 14, 4], 1);            // v20 b: o peito estufado da ficha de perfil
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
  C("corpo", [-12, 23, -21.2], [24, 16, 0], peitilho, { nome: "peitilho" });
  return Cube.all.length;
};
"ok";
