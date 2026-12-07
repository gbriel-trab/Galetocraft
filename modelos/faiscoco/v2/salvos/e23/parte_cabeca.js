// Faíscocó #015 v2 — CABEÇA, do zero pela ficha (close da frente e do perfil, 21 px/u): cabeça creme 6 × 6 × 6 em
// y 21–27, z −10..−4; olho amarelo bravo 2 × 1 no lado (pupila na frente) dobrando 1 px na frente, sobrancelha escura
// em V; bico ouro curto com gancho (até z −12); barbela vermelha (1 peça, entalhe na base) na GARGANTA; nuca e COSTELETAS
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
    C: (a, b) => L("fcreme", 1 + V.traco(a, b)),   // e23: creme #ffe8c8/#f8d4a4 (o #fff6e8 lia cinza junto ao bico)   // e9: degrau de tom alinhado com os pares de fileiras (sem pixel isolado)
  };
  const ROSTO = ["ERRRRE", "DCCCCD", "YCCCCY", "CCCCCC", "CCCCCC", "CCCCCC"];   // e23 (crítico 5: "óculos"): sobrancelha 1 px em cima do px amarelo
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre sobrancelha e olho por dentro;
  // a nuca 6 × 5 × 4 ("capacete") foi juntada na cabeça: 6 × 6 × 9, os 3 u de trás escuros
  const LADO = ["RRRRRREEE", "CDDCCEEEE", "PYCCCEEEE", "CCCCCEEEE", "CCCCCEEEE", "CCCCEEEEE"];   // e23: bochecha creme até z −6 (crítico 5)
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
  // BARBELA (e23, crítico 5: as 2 gotas liam "2 presas"): 1 peça 4 × 3 × 1 colada debaixo do bico (y 20–23), entalhe
  // escuro só no meio da base; 2 u de creme até a gola
  C("barbela", [-2, 20, -10.4], [4, 3, 1], (f, x, y) => {
    const ax = Math.abs(x), baixo = y < 21;
    if (f === "up") return L("fverm", 1);
    if (f === "down") return L("fverm", ax < 1 ? 3.4 : 2.6);
    if (f === "north" && baixo && ax < 1) return L("fverm", 3.2);   // entalhe: os 2 px do meio da base
    return L("fverm", 1 + (baixo ? 0.8 : 0) + (ax > 1 ? 0.5 : 0) + (y > 22 ? -0.3 : 0));
  }, { nome: "barbela" });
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
  // e23 (crítico 5): 0 × 4 × 5 abertas 55° (ponta em |x| ≈ 7), começando em z −6 (de perfil a bochecha à frente fica creme)
  const COST = ["EEEEE", "EEEE.", "EEEEE", "EEE.."];
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 22, -6], [0, 4, 5], (f, x, y, z) => {
      const k = Math.floor(z + 6), j = Math.floor(26 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "E") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "E";
      return L("fescuro", ponta ? 2.4 : 1.2 + (j % 2) * 0.5 + (k > 2 ? 0.4 : 0));
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 55, 0), pivo: [s * 3.05, 24, -6] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque de planos = coroa e paus de perfil; e14–e22 cúpula + tulipa + perfil = coroa de frente (aro reto + faixa
  // amarela horizontal), chapéu de copa reta de perfil, caixote de costas — crítico 5)
  // e23 (crítico 5): cúpula 6 × 2 × 5 RECUADA e escondida (sem miolo, sem degrau de trás); TULIPA de frente com amarelo
  // SÓ no miolo (chama vertical: 3 px em y 29, 2 px em y 32, 1 px em y 35,5), 1 px amarelo na beira de dentro de cada
  // lóbulo, sem faixa horizontal; contorno convexo de meia-largura 6 em y 29–31; pontas dos lóbulos em |x| 4, y 33,5,
  // inclinadas para DENTRO; PERFIL com a frente em z −8 (atrás da testa) e só 2 línguas de 3 px para trás (vão entre elas
  // só na ponta); BULBO de costas 11 × 9 tombado 20° com 3 pontas amarelas (meio y 36, lados y 33).
  const LADOf = f => f === "east" || f === "west";
  // e23d: PERFIL AMOSTRADO da ficha a 1 u (programa, célula por célula; z = 2 − x da ficha): o pico fica no MEIO
  // (z 0..3, y 35–36), a língua de cima vai até z 5 em y 34, um vão em y 32–33 atrás dela (o gancho) e a língua de
  // baixo corre para trás até z 10 em y 29–30 (o desenho antigo tinha o pico na frente = topete/chapéu)
  const PERFIL = {   // y → linha (z de −8 em diante, 1 u por letra): R vermelho, Y amarelo, D linha escura
    36: ".........YY........",
    35: "........RYYR.......",
    34: "......YYYYYYYR.....",
    33: "....RYYYYRR........",
    32: "...RRYYYRRR........",
    31: "..RRRYYYYYYYY......",
    30: ".RRRRRRRRRYYYYYYYYY",
    29: ".RRRRRRRRRRRYYYYYYR",
    28: ".RRRRRRDRRRRRRYYRR.",
    27: ".RRRRRRRRRRRRRRRRR.",
  };
  const perf = (z, y) => { const Ln = PERFIL[Math.floor(y)], k = Math.floor(z + 8);
    return Ln && k >= 0 && k < Ln.length && Ln[k] !== "." ? Ln[k] : null; };
  const corP = (ch, y, lado, borda) => ch === "D" ? L("fverm", 2.4) : ch === "Y" ? L("fouro", lado ? (y > 32 ? 0 : 0.4) : 0.6 + Math.max(0, 33 - y) * 0.25)
    : L("fverm", (lado ? 0.4 : 1) + (borda ? 0.6 : 0) + Math.max(0, 29 - y) * 0.35);
  const bordaP = (z, y) => !perf(z, y + 1) || !perf(z + 1, y) || !perf(z - 1, y);
  const ladoP = (f, x, y, z) => { const ch = perf(z, y); return ch ? corP(ch, y, true, bordaP(z, y)) : L("fverm", 1.6); };
  // e23c (close ficha × modelo, mesma escala): os lóbulos de lado eram espetos de 1 px e o meio uma torre de contorno
  // escuro = ameias de coroa. Na ficha são 3 LÍNGUAS EM TRIÂNGULO: a do meio é uma gota AMARELA grande (x −2,5..0,5
  // amarelo + x 0,5..2,5 vermelho, ponta em y 36,5), as de lado vermelhas com base de 3 u (y 31) afinando até a ponta
  // em (|x| 4,5, y 33) e 1 px amarelo na beira de dentro; os vãos em V descem a y 31,5; linhas escuras (D) separam os
  // lóbulos no bojo. Contorno escuro só em cima e nos lados (embaixo encosta na cabeça: lia aro de coroa).
  // e23d: TULIPA AMOSTRADA da ficha a 1 u e esticada 1 linha (traço de identidade ≥ ficha): gota AMARELA grande
  // inclinada no meio (6 px em y 32 afinando até 1 px em y 37), lóbulos de lado de 2 px com amarelo por dentro e ponta
  // de 1 px em y 34, vãos em V, linhas escuras D separando os lóbulos no bojo
  const TULIPA = { 37: "......Y.....", 36: "......YR....", 35: "......YYR...", 34: ".R...YYYR.R.",
                   33: "RY..YYYYR.YR", 32: "RY.YYYYRR.YR", 31: "RYDYYYYRDYRR", 30: "RRRYYYRRRRRR",
                   29: "RRRRRRRRRRRR", 28: ".RRRRRRRRRR.", 27: "..RRRRRRRR.." };
  const tul = (x, y) => { const Ln = TULIPA[Math.floor(y)], c = Ln && Ln[Math.floor(x + 6)]; return c && c !== "." ? c : null; };
  // e23d: de costas (ficha): bojo vermelho redondo com a gota amarela EM CIMA (espelhada da frente) e lóbulos de 2 px
  // com amarelo por dentro; a base cheia com 3 espetos finos lia coroa
  const BULBO = { 37: ".....Y.....", 36: "....RY.....", 35: "...RYY.....", 34: ".R.RYYY..R.",
                  33: "RY.RYYYY.YR", 32: "RY.RRYYYDYR", 31: "RYDRRRYRDYR", 30: "RRRRRRRRRRR",
                  29: "RRRRRRRRRRR", 28: ".RRRRRRRRR.", 27: "..RRRRRRR.." };
  const bul = (x, y) => { const Ln = BULBO[Math.floor(y)], c = Ln && Ln[Math.floor(x + 5.5)]; return c && c !== "." ? c : null; };
  // cúpula escondida: lados com o desenho do perfil, topo com chamas laranja correndo para trás
  C("crista", [-3, 27, -7.5], [6, 2, 5], (f, x, y, z) => {
    if (LADOf(f)) return ladoP(f, x, y, z);
    if (f === "up") { const a = Math.floor(x + 3), b = Math.floor(z + 7.5);
      return (a === 1 || a === 4) && b % 3 !== 2 ? L("fouro", b % 3 === 0 ? 3 : 2) : L("fverm", 0.6 + Math.max(0, Math.abs(x) - 1.5) * 0.4); }
    if (f === "down") return L("fverm", 2.8);
    return L("fverm", 1.6 + (29 - y) * 0.3);
  }, { nome: "crista_cupula" });
  // tulipa (y 27–36) num plano 0,1 u à frente da cúpula, tombado 12,5° (de perfil a quina fica DENTRO do perfil)
  C("crista", [-6, 27, -7.6], [12, 11, 0], (f, x, y) => {
    const yp = 27 + (y - 27) * Math.cos(12.5 * Math.PI / 180), ch = tul(x, yp);
    if (!ch) return null;
    if (ch === "D") return L("fverm", 2.4);
    const beira = !tul(x - 1, yp) || !tul(x + 1, yp) || !tul(x, yp + 1);
    return ch === "Y" ? L("fouro", (beira ? 0.6 : 0) + Math.max(0, 32 - yp) * 0.3)
      : L("fverm", beira ? 3 : 0.8 + Math.max(0, 30 - yp) * 0.35 + Math.max(0, Math.abs(x) - 4) * 0.3);
  }, { nome: "crista_tulipa", rot: R(12.5, 0, 0), pivo: [0, 27, -7.6] });
  // perfil (x 0; z −8 → 8, y 27 → 36)
  C("crista", [0, 27, -8], [0, 10, 19], (f, x, y, z) => { const ch = perf(z, y);
    return ch ? corP(ch, y, true, bordaP(z, y)) : null; }, { nome: "crista_perfil" });
  // bulbo de costas (11 × 9, tombado 20° para trás, logo atrás da cúpula)
  C("crista", [-5.5, 27, -2.4], [11, 11, 0], (f, x, y) => {
    const yp = 27 + (y - 27) * Math.cos(20 * Math.PI / 180), ch = bul(x, yp);
    if (!ch) return null;
    if (ch === "D") return L("fverm", 2.4);
    const beira = !bul(x - 1, yp) || !bul(x + 1, yp) || !bul(x, yp + 1);
    return ch === "Y" ? L("fouro", 0.4) : L("fverm", beira ? 2.6 : 1 + Math.max(0, 31 - yp) * 0.3 + Math.abs(x) * 0.1);
  }, { nome: "crista_bulbo", rot: R(20, 0, 0), pivo: [0, 27, -2.4] });
  return "cabeca ok";
};
