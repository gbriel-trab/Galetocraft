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
    R: (a, b) => L("fverm", 1.4 + (a + b) % 2 * 0.4), D: () => L("fescuro", 3), Y: () => L("molho", 1),   // e24 (crítico 6): sobrancelha #4a3036, mais clara que a pupila
    // e8 (régua: salto 28 — com o V creme da sobrancelha, o lado da cabeça só tinha trocas creme × escuro): traço de
    // matéria de 2 tons vizinhos no creme e no escuro (trocas pequenas dentro de cada região)
    P: () => L("molho", 4), E: (a, b) => L("fescuro", 1 + V.traco(a, b)),
    C: (a, b) => L("fcreme", 1 + V.traco(a, b)),   // e23: creme #ffe8c8/#f8d4a4 (o #fff6e8 lia cinza junto ao bico)   // e9: degrau de tom alinhado com os pares de fileiras (sem pixel isolado)
  };
  // e24 (crítico 6): o vermelho da crista desce pela testa até a sobrancelha em V de 2 px
  const ROSTO = ["RRRRRR", "DCRRCD", "YCCCCY", "CCCCCC", "CCCCCC", "CCCCCC"];   // e23 (crítico 5: "óculos"): sobrancelha 1 px em cima do px amarelo
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre sobrancelha e olho por dentro;
  // a nuca 6 × 5 × 4 ("capacete") foi juntada na cabeça: 6 × 6 × 9, os 3 u de trás escuros
  // e24 (crítico 6: sobrancelha em V, 1 linha): desce para a frente — (k2, fileira 0) → (k1, k0, fileira 1) por cima
  // do olho 2 × 1 (pupila preta na coluna da frente, íris amarela atrás)
  const LADO = ["RRDRRREEE", "DDCCCEEEE", "PYCCCEEEE", "CCCCCEEEE", "CCCCCEEEE", "CCCCEEEEE"];   // e23: bochecha creme até z −6 (crítico 5)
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
  // e24 (crítico 6: as costeletas a 55° liam orelha reta): plano 6 × 7 que DESCE para trás (ficha 3/4: a mancha escura
  // nasce atrás do olho e cai pela bochecha até o pescoço em 2 pontas de 2 px, a de baixo em y ≈ 20,5), aberto 40°
  const COST = ["XXX...", "XXXX..", "XXXXXX", "XXXXX.", "XXXXXX", ".XXXXX", "...XXX"];   // y 27 → 20, k 0 = z −6
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 20, -6], [0, 7, 6], (f, x, y, z) => {
      const k = Math.floor(z + 6), j = Math.floor(27 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "X") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "X", baixo = !COST[j + 1] || COST[j + 1][k] !== "X";
      return L("fescuro", ponta || baixo ? 2.4 : 1 + (j % 2) * 0.5 + k * 0.1);
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 40, 0), pivo: [s * 3.05, 24, -6] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque = coroa e paus; e14–e22 cúpula + tulipa + perfil = coroa/chapéu/caixote; e23 tulipa e bulbo amostrados =
  // "taça de fogo com coroa", "boné com aba" — crítico 6)
  // e24 (crítico 6): 3 peças — a cúpula escondida, UM plano de frente/costas (tulipa na frente, a mesma de costas
  // espelhada) e o perfil. Frente: base na largura da cabeça (±3,5), a GOTA amarela no meio (ponta em y 38 puxando
  // para a direita), 2 px de vermelho entre a gota e o amarelo dos lóbulos, os lóbulos de fora CURVAM PARA FORA (topo
  // em y 36, ponta em |x| 6, y 32), vãos em V; o amarelo é a rampa vluz (glowmask: miolo aceso).
  const LADOf = f => f === "east" || f === "west";
  const FRENTE = {   // y → 13 colunas, x de −6,5 a 6,5 (e24d: 1 u mais baixa, topo y 37 como a ficha)
    // e24c (close e24b: os lóbulos altos nas quinas liam COROA; a ficha amostrada a 1 u: bulbo largo embaixo, os
    // lóbulos de lado BAIXOS com a ponta em y 35 virando para DENTRO, a gota amarela alta no meio; o vão entre os
    // lóbulos é 1 px de vermelho-escuro, não buraco)
    36: "......Y......", 35: ".....YYR.....", 34: "..RY.RYYR.YR.", 33: ".RYYKRYYYKYR.",
    32: ".RRYRYYYYRYR.", 31: "RRRYRYYYYRYRR", 30: "RRRRRYYYRRRRR", 29: ".RRRRRRRRRRR.",
    28: "..RRRRRRRRR..", 27: "...RRRRRRR..." };
  const fr = (x, y) => { const Ln = FRENTE[Math.floor(y)], c = Ln && Ln[Math.floor(x + 6.5)]; return c && c !== "." ? c : null; };
  // PERFIL: 17 u (z −10..+7). e24c (a ficha de perfil: domo vermelho redondo na testa, a língua amarela sobe da frente
  // para o alto de TRÁS e a ponta enrola para baixo, com um vão embaixo dela — onda, não boné)
  const PERFIL = {   // y → 17 colunas, z de −10 em diante
    36: ".........YYYY....", 35: ".......RRYYYYYY..", 34: "...RRRRYYYYYYYYY.", 33: "..RRRYYYYYYRRYYYY",
    32: ".RRRYYYYYRRRR..YY", 31: ".RRYYYYRRRRRR...Y", 30: "RRRYYRRRRRRRR....", 29: "RRRRRRRRRRRR.....",
    28: "RRRRRRRRRRRR.....", 27: "RRRRRRRRRRR......" };
  const perf = (z, y) => { const Ln = PERFIL[Math.floor(y)], k = Math.floor(z + 10);
    return Ln && k >= 0 && k < Ln.length && Ln[k] !== "." ? Ln[k] : null; };
  // cor: Y aceso (vluz #ffb636, miolo #ffde66), R com luz em cima e beira 1 tom abaixo
  const cor = (M, x, y, ch, lado) => {
    const beira = !M(x, y + 1) || !M(x + 1, y) || !M(x - 1, y);
    if (ch === "Y") return L("vluz", beira ? 3.6 : M(x, y + 1) === "Y" && M(x, y - 1) === "Y" ? 2 : 3);
    if (ch === "K") return L("fverm", 3.4);
    // de lado (luz 0,6) o vermelho 1 tom mais claro, senão vira vinho
    return L("fverm", (beira ? 2.4 : 0.8 + Math.max(0, 30 - y) * 0.3) - (lado ? 0.8 : 0));
  };
  // cúpula escondida (volume entre os planos e a cabeça): lados com o desenho do perfil
  C("crista", [-2.5, 27, -7.5], [5, 2, 6], (f, x, y, z) => {   // e24b: 5 × 2 × 6, recuada (de lado lia boné)
    if (LADOf(f)) { const ch = perf(z, y); return ch ? cor(perf, z, y, ch, true) : L("fverm", 1.2); }
    if (f === "up") return L("fverm", 0.6 + Math.max(0, Math.abs(x) - 1.5) * 0.4);
    if (f === "down") return L("fverm", 2.8);
    return L("fverm", 1.2 + (29 - y) * 0.4);
  }, { nome: "crista_cupula" });
  // frente e costas num plano só em z −9,5, deitado 20° (as costas espelhadas: a ponta puxa para a direita dos 2 lados)
  C("crista", [-6.5, 27, -9.5], [13, 10, 0], (f, x, y) => {
    const xx = f === "south" ? -x : x, yp = 27 + (y - 27), ch = fr(xx, yp);
    return ch ? cor(fr, xx, yp, ch) : null;
  }, { nome: "crista_frente", rot: R(20, 0, 0), pivo: [0, 27, -9.5] });   // e24c: na testa (z −9,5), 20°
  // perfil (x 0; z −10 → 7, y 27 → 38)
  C("crista", [0, 27, -10], [0, 10, 17], (f, x, y, z) => { const ch = perf(z, y);
    return ch ? cor(perf, z, y, ch, true) : null; }, { nome: "crista_perfil" });
  return "cabeca ok";
};
