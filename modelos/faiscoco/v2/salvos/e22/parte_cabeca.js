// Faíscocó #015 v2 — CABEÇA, do zero pela ficha (close da frente e do perfil, 21 px/u): cabeça creme 6 × 6 × 6 em
// y 21–27, z −10..−4; olho amarelo bravo 2 × 1 no lado (pupila na frente) dobrando 1 px na frente, sobrancelha escura
// em V; bico ouro curto com gancho (até z −12); barbela vermelha de 2 gotas na GARGANTA; nuca e COSTELETAS
// ameixa-escuras em pontas para fora e para trás; CRISTA de chama em topete (cúpula + tulipa de frente + perfil).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 21, -6]);
  G("maxila", "cabeca", [0, 24, -10.5]);
  G("barbela", "cabeca", [0, 22, -10]);
  G("crista", "cabeca", [0, 27, -6]);
  G("palpebra_d", "cabeca", [-2, 25, -10]);
  G("palpebra_e", "cabeca", [2, 25, -10]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const COR = {
    R: (a, b) => L("fverm", 1.4 + (a + b) % 2 * 0.4), D: () => L("fescuro", 4), Y: () => L("molho", 1),
    // e8 (régua: salto 28 — com o V creme da sobrancelha, o lado da cabeça só tinha trocas creme × escuro): traço de
    // matéria de 2 tons vizinhos no creme e no escuro (trocas pequenas dentro de cada região)
    P: () => L("molho", 4), E: (a, b) => L("fescuro", 1 + V.traco(a, b)),
    C: (a, b) => L("fcreme", (b > 1 ? 1 : 0) + V.traco(a, b)),   // e9: degrau de tom alinhado com os pares de fileiras (sem pixel isolado)
  };
  const ROSTO = ["ERRRRE", "DDCCDD", "YCCCCY", "CCCCCC", "CCCCCC", "CCCCCC"];
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre sobrancelha e olho por dentro;
  // a nuca 6 × 5 × 4 ("capacete") foi juntada na cabeça: 6 × 6 × 9, os 3 u de trás escuros
  const LADO = ["RRRRRREEE", "CDDCEEEEE", "PYCCEEEEE", "CCCEEEEEE", "CCCEEEEEE", "CCEEEEEEE"];
  C("cabeca", [-3, 21, -10], [6, 6, 9], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 3), ch = ROSTO[j][i]; return COR[ch](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 10), ch = LADO[j][k]; return COR[ch](k, j); }
    if (f === "up") return z > -4 ? L("fescuro", 1.6) : L("fverm", 1 + (z + 10) * 0.12);
    if (f === "down") return L("fcreme", 1.6 + ((Math.floor((x + 3) / 2) + Math.floor(z)) % 3 === 0 ? 1 : 0) + (z + 10) * 0.12);
    return L("fescuro", 1.4 + j * 0.2 + ((Math.floor((x + 3) / 2) + j) % 3 === 0 ? 0.6 : 0));
  }, { nome: "cabeca" });
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 1.9 : -2.9, 24, -9.5], [1, 2, 1], () => L("fcreme", 1.6), { nome: `palpebra_${s < 0 ? "d" : "e"}` });
  // BICO: de cima 2 × 2 × 2 (ouro, ponta mais escura), gancho 1 × 1 × 1 caindo na ponta, mandíbula 2 × 1 × 1 recuada
  C("cabeca", [-1, 24, -12], [2, 1, 2], (f, x, y, z) => L("fpata", f === "up" ? 0.6 : f === "down" ? 2.6 : z < -11 ? 1.6 : 1), { nome: "bico" });
  C("cabeca", [-0.5, 23, -12], [1, 1, 1], (f) => L("fpata", f === "up" ? 2 : 3.2), { nome: "bico_gancho" });
  C("maxila", [-1, 23, -11], [2, 1, 1], (f) => L("fpata", f === "down" ? 4 : 2.8), { nome: "maxila" });
  // BARBELA: 2 gotas 2 × 3 × 1 na garganta (frente 0,4 u à frente do rosto; a ponta do bico fica 1,6 u mais à frente)
  for (const s of [-1, 1])
    C("barbela", [s < 0 ? -2.2 : 0.2, 20.5, -10.4], [2, 3, 1], (f, x, y) => {   // e18 (crítico 4): y 20,5–23,5, creme até a gola
      const dentro = Math.abs(x) < 1.2, baixo = y < 21.5;
      if (f === "up") return L("fverm", 1);
      if (f === "down") return L("fverm", 3);
      return L("fverm", 1.4 + (dentro ? 0.8 : 0) + (baixo ? 0.8 : 0) + (y > 22.5 ? -0.4 : 0));
    }, { nome: s < 0 ? "barbela_d" : "barbela_e" });
  const NUC = ["EEEEEEE", "EEEEEEE", "EEEEEEE", "E.EEE.E", "..E.E.."];
  C("cabeca", [-3.5, 18, -0.9], [7, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 3.5), j = Math.floor(23 - y), Ln = NUC[j];
    if (!Ln || Ln[i] !== "E") return null;
    return V.pl("fescuro", 1.3 + j * 0.25 + (i % 2) * 0.4, i, j);
  }, { nome: "nuca_penas", rot: R(-10, 0, 0), pivo: [0, 23, -0.9] });
  // COSTELETAS: plano 8 × 6 por lado, da bochecha para trás, 3 pontas; aberto 25° (de frente saem até |x| ≈ 6)
  // e10 (crítico 3: pontas de 1 px = "pente"): 3 pontas largas, cada uma com base de 2 fileiras
  // e18 (crítico 4): 0 × 5 × 8 de y 22 a 27, 3 pontas de 2 px na beira de trás; aberta 30° (a 50° ia a |x| 9 e
  // lia rastelo; a ficha de frente vai a |x| ≈ 6,5–7); entalhes de 1 px (fundo raso, não pente)
  const COST = ["EEEEEEE.", "EEEEEEEE", "EEEEEEE.", "EEEEEEEE", "EEEEEE.."];
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 22, -7], [0, 5, 8], (f, x, y, z) => {
      const k = Math.floor(z + 7), j = Math.floor(27 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "E") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "E";
      return L("fescuro", ponta ? 2.4 : 1.2 + (j % 2) * 0.5 + (k > 4 ? 0.4 : 0));
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 30, 0), pivo: [s * 3.05, 24.5, -7] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque de planos = coroa e paus de perfil; e14–e17 cúpula + tulipa + perfil, abaixo)
  const LADOf = f => f === "east" || f === "west";
  // e14. e11 (só sólidos) lia BALDE/CANO; e12–e13 (leque de planos, Torchic) lia COROA de frente e PAUS de perfil.
  // A ficha 3/4 mostra um TOPETE VOLUMOSO de chamas varrido para trás; o Cobblemon faz chama volumosa como o
  // INFERNAPE (caixas que diminuem para trás + planos de perfil nas línguas). A grade da ficha a 1 u (amostrada da
  // ficha, não chutada): de frente a base tem |x| 5, o bulbo |x| 6 em y 28–30, entalhes em |x| 2–3 acima de y 31,
  // pontas de lado em |x| 4–5 até y 33 e a do meio até y 36 (amarela); de perfil a frente fica em z −11, o pico em
  // (z −3; y 35,5), a língua de cima até z 1 (y 34) e a de baixo varre BAIXO até z 6 (y 29–30), pendendo atrás da
  // nuca até y 26. Montagem: cúpula 8 × 3 × 7 + degrau 6 × 3 × 4 atrás + miolo 5 × 2 × 7 por cima, a TULIPA da
  // ficha num plano de frente tombado 12,5° e 1 plano de perfil (x 0) com o desenho inteiro; os lados das caixas
  // pintados com o MESMO desenho do perfil (o plano some dentro delas).
  const PERFIL = {   // y → [z0, linha]: R vermelho, Y amarelo, z de −11 em diante (1 u por letra)
    35: ".....RRRR..........",
    34: ".....YYYYYYYR......",
    33: "...RYYYYRR.........",
    32: "..RRYYYRR..........",
    31: ".RRRYYYYYYYY......R",   // a ponta da língua de baixo vira 1 px para cima
    30: ".RRRRRRRRYYYYR...YR",
    29: "RRRRRRRRRRRYYYYYYR.",
    28: "RRRRRRRRRRRRRYYRR..",
    27: "RRRRRRRRRRRRRRRR...",
    26: ".........RRRRRR....",
  };
  const perf = (z, y) => { const Ln = PERFIL[Math.floor(y)], k = Math.floor(z + 11);
    return Ln && k >= 0 && k < Ln.length && Ln[k] !== "." ? Ln[k] : null; };
  // tom: borda de cima e de trás mais escura, base escura, amarelo clareia para cima (chama)
  // de lado o amarelo fica no tom mais claro #ffe27c (a luz 0,6 do motor o deixava oliva — crítico 3)
  const corP = (ch, y, lado, borda) => ch === "Y" ? L("fouro", lado ? (y > 32 ? 0 : 0.4) : 0.6 + Math.max(0, 33 - y) * 0.25)
    : L("fverm", (lado ? 0.4 : 1) + (borda ? 0.6 : 0) + Math.max(0, 29 - y) * 0.35);
  const bordaP = (z, y) => !perf(z, y + 1) || !perf(z + 1, y) || !perf(z - 1, y);
  const ladoP = (f, x, y, z) => { const ch = perf(z, y); return ch ? corP(ch, y, true, bordaP(z, y)) : L("fverm", 1.6); };
  // e15 (e14 de frente/costas lia BALDE: faixa de 4 u de topo reto; a ficha tem os entalhes até y 30,3): cúpula
  // 10 × 3 × 7 (y 27–30) + degrau 7 × 3 × 4 atrás (as costas afinam como o Infernape: fire2 → fire3 → fire4) + miolo
  // 5 × 2 × 7 por cima; frente com a gota amarela do meio descendo a y 28 e as línguas de lado a y 29 (a ficha)
  // e16: a frente é a amostra da ficha a 1 u (x −6..6), ASSIMÉTRICA como a ficha: a chama do meio curva para a
  // direita (beira vermelha à direita, amarelo à esquerda) e o amarelo faz um S descendo para a esquerda — a
  // tulipa simétrica (e7–e15) lia coroa/brasão
  const TULIPA = { 35: "......YY....", 34: ".....RYY....", 33: ".....YYYR...", 32: ".R..RYYYR.R.",
                   31: ".YR.YYYYR.YR", 30: "RYYYYYYRRYYR", 29: "RRRYYYRRRRRR", 28: ".RRRRRRRRRR.", 27: "..RRRRRRRR.." };   // fundo em tigela (crítico 4)
  const tul = (x, y) => { const Ln = TULIPA[Math.floor(y)], c = Ln && Ln[Math.floor(x + 6)]; return c && c !== "." ? c : null; };
  const FR = { 29: TULIPA[29].slice(2, 10), 28: TULIPA[28].slice(2, 10), 27: TULIPA[27].slice(2, 10) };
  // topo: chamas amarelas correndo para TRÁS (faixas em z, de 1 px, como as línguas do perfil), beira escura
  const topo = (x, z, z0) => { const a = Math.floor(x + 6), b = Math.floor(z - z0);
    // e20 (régua: salto 98 no topo — amarelo puro sobre vermelho): a chama do topo em laranja #f08c12 → #ffb21e
    return (a === 4 || a === 7) && b % 3 !== 2 ? L("fouro", b % 3 === 0 ? 3 : 2) : L("fverm", 0.5 + Math.max(0, Math.abs(x) - 2) * 0.35); };
  const costas = (x, y, w) => L("fverm", 1.2 + Math.max(0, Math.abs(x) - (w - 2)) * 0.6 + (30 - y) * 0.3);
  C("crista", [-4, 27, -9.8], [8, 3, 7], (f, x, y, z) => {   // e18: 8 de largura (some atrás da tigela da tulipa)
    if (f === "north") return corP(FR[Math.floor(y)][Math.floor(x + 4)], y + 1, false, Math.abs(x) > 3);
    if (LADOf(f)) return ladoP(f, x, y, z);
    if (f === "up") return topo(x, z, -9.8);
    if (f === "down") return L("fverm", 2.8);
    return costas(x, y, 4);
  }, { nome: "crista_cupula" });
  C("crista", [-3, 27, -2.8], [6, 3, 4], (f, x, y, z) => {
    if (LADOf(f)) return ladoP(f, x, y, z);
    if (f === "up") return topo(x, z, -2.8);
    if (f === "down") return L("fverm", 2.8);
    return costas(x, y, 3);
  }, { nome: "crista_cupula_tras" });
  C("crista", [-2.5, 30, -8], [5, 2, 7], (f, x, y, z) => {
    if (LADOf(f)) return ladoP(f, x, y, z);
    if (f === "up") return topo(x, z, -8);
    if (f === "down") return L("fverm", 2.8);
    if (f === "north") return L("fouro", 1);
    return costas(x, y + 1, 2.5);
  }, { nome: "crista_miolo" });
  // e17 (e16: a emenda caixa | plano tombado 40° fazia uma BORDA DE VASO — "pote com fogo"): a tulipa inteira
  // (y 27–36) num plano só, 0,75 u à frente da cúpula, tombado 12,5° para trás como o leque do Torchic; cada fileira
  // projeta 0,98 u e a fileira da tulipa sai da altura projetada
  C("crista", [-6, 27, -10.55], [12, 9, 0], (f, x, y) => {
    const yp = 27 + (y - 27) * Math.cos(12.5 * Math.PI / 180), ch = tul(x, yp);
    if (!ch) return null;
    // contorno #a01f28 de 1 px no vermelho (crítico 4), alto das chamas claro
    const beira = !tul(x - 1, yp) || !tul(x + 1, yp) || !tul(x, yp + 1) || !tul(x, yp - 1);
    return ch === "Y" ? L("fouro", 0.2 + (36 - yp) * 0.12)
      : L("fverm", beira ? 3 : 1 + Math.max(0, 30 - yp) * 0.3);
  }, { nome: "crista_tulipa", rot: R(12.5, 0, 0), pivo: [0, 27, -10.55] });
  // perfil inteiro (x 0; z −11 → 8, y 26 → 36): fora das caixas é ele que faz o pico e as 2 línguas
  C("crista", [0, 26, -11], [0, 10, 19], (f, x, y, z) => { const ch = perf(z, y);
    return ch ? corP(ch, y, true, bordaP(z, y)) : null; }, { nome: "crista_perfil" });
  return "cabeca ok";
};
