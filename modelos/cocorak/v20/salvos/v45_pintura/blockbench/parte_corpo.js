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
  // v22 — revisor: o redemoinho lia "rabisco" de traço fino; agora o traço é engrossado 1 px (dilatação)
  const redemoinho = (x, y) => redemoinhoFino(x, y) || redemoinhoFino(x + 1, y) || redemoinhoFino(x - 1, y) || redemoinhoFino(x, y - 1);   // v37: traço ~4 px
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
  const redemoinhoFino = (x, y) => {
    const c = Math.floor((x + 10) * 20 / 20), r = Math.floor((29 - y) * 14 / 15);   // v37 — revisor: 20 × 15 (y 29–14), alto e grosso como na ficha; o gancho fica fora das mechas   // v36: 20 × 16 com o alto por baixo da juba (revisor) escondia o gancho e lia pedaço; inteiro e à mostra, mais largo: 24 × 13 (y 28,5–15,5)
    return RED[r] && RED[r][c] === "#";
  };
  // pintura: penas em fileiras + volume do ovo inteiro (y 8 a 40) + o redemoinho roxo com borda dura na frente
  const roxo = K.marca(redemoinho);
  // v23 — revisor: mais contraste de luz: topo claro, barriga em dourado quente (amplitude 1,5 → 2,4 tons)
  const comRoxo = (de, tam, base) => K.penas("kouro", de, tam, { y0: 6, y1: 40, base: base - 0.1, amp: 2.4,
    extra: (f, x, y) => {
      if (f !== "north") return null;
      const r = roxo(x, y); if (r) return r;
      if (y < 15.5 && Math.abs(x) < 11.5) return tom("kouro", 4);   // v41 — revisor: sombra entre as coxas (fundo da barriga)
      // v32 — revisor: 2 px de sombra no peito logo abaixo da ponta de cada mecha da juba (pontas em y 43 − 12/15/17)
      const ax = Math.abs(x), ponta = 43 - (ax < 6.5 ? 17 : ax < 12.5 ? 11 : 99);   // v44: 4 mechas
      if (y < ponta + 0.5 && y > ponta - 3) return tom("kouro", y > ponta - 0.5 ? 2 : y > ponta - 1.5 ? 3 : 4);   // v40: degradê de 3 tons
      return null;
    } });
  const P = (nome, de, tam, base) => C("corpo", de, tam, comRoxo(de, tam, base), { nome });
  // v21 — revisor (corpo 3/10) e dono ("muitos blocos empilhados"): as 3 caixas empilhadas (28 → 38 → 32) liam
  // prateleiras. Agora um OVO como no Cobblemon: uma caixa-núcleo + abaulamentos de 1 degrau NAS FACES (lados,
  // frente/trás, em cima, embaixo), todos cobrindo a mesma altura — sem degrau de pilha. A parte mais larga fica
  // embaixo (lados y 12–28), como na ficha.
  // v22 — revisor (corpo 5): "cantos retos, de lado quase um retângulo". Arredondado em degraus de 2 u (chanfro) nas
  // arestas verticais E horizontais; barriga mais larga EMBAIXO (40) que em cima (36); costas em curva.
  P("corpo_nucleo", [-16, 15, -15], [32, 22, 25], 2);   // v33 — dono liberou geometria: o corpo SENTA nas coxas (ficha: barriga termina acima das coxas grandes) y 9 → 15           // y 9–37; v31 — revisor (costas em caixote): as quinas de trás recuam 3 (o meio das costas segue no corpo_frente)
  P("corpo_lados", [-20, 15, -12], [40, 11, 22], 2);           // barriga: o mais largo (y 15–26); v28 — revisor + medida (de frente 10% largo demais embaixo): a barriga arredonda embaixo, y 12 → 15
  P("corpo_lados_alto", [-18, 26, -11], [36, 10, 20], 2);      // flanco de cima: 2 u mais estreito
  P("corpo_frente", [-14, 16, -19], [28, 15, 36], 2);          // v27 — revisor + medida (perfil 28% largo demais em y 8–16): a quina de baixo da frente e de trás sobe 2 (chanfro)          // frente/trás da barriga (y 11–31)
  P("corpo_frente_alto", [-12, 31, -17], [24, 6, 28], 2);      // peito em cima; v23: as COSTAS recuam 4 u (o dorso desce em rampa para a cauda)
  P("barriga_caida", [-13, 15, -20], [26, 9, 5], 2);   /* v35: a frente em z −19 ficava no MESMO plano do peito (piscava no jogo): −20 */   // v34 — revisor + perfil (vermelho no peito): o peito recua 2           // v23: a barriga cai para a frente embaixo (2 u, alta: não lê "gaveta")
  P("corpo_alto", [-12, 37, -12], [24, 3, 18], 1);             // tampa (recuada atrás)
  P("corpo_baixo", [-11, 12, -12], [22, 3, 22], 2);   // v33: o fundo da barriga entre as coxas             // fundo
  // v21: o peitilho virou mechas em plano na parte da gola (juba caindo no peito)
  return Cube.all.length;
};
"ok";
