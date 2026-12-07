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
  const ROSTO = ["RRRRRR", "DCRRCD", "YDCCDY", "CCCCCC", "CCCCCC", "CCCCCC"];   // e25 (crítico 7): sobrancelha diagonal 2 px   // e23 (crítico 5: "óculos"): sobrancelha 1 px em cima do px amarelo
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre sobrancelha e olho por dentro;
  // a nuca 6 × 5 × 4 ("capacete") foi juntada na cabeça: 6 × 6 × 9, os 3 u de trás escuros
  // e24 (crítico 6: sobrancelha em V, 1 linha): desce para a frente — (k2, fileira 0) → (k1, k0, fileira 1) por cima
  // do olho 2 × 1 (pupila preta na coluna da frente, íris amarela atrás)
  const LADO = ["RRDRRRRRR", "DDCCCEEEE", "PYCCCEEEE", "CCCCCEEEE", "CCCCCEEEE", "CCCCEEEEE"];   // e23: bochecha creme até z −6 (crítico 5)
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
  C("barbela", [-1.5, 20, -10.4], [3, 3, 1], (f, x, y) => {   // e25 (crítico 7): |x| ≤ 1,5
    const ax = Math.abs(x) * 1.33, baixo = y < 21;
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
  // e25 (crítico 7): y 20–25, abertas 25°, 2 pontas 2 u atrás da nuca; começa em z −6 (de perfil a bochecha creme
  // atrás do olho continua à vista)
  const COST = ["XXXXXXX.", "XXXXXXXX", "XXXXX...", "XXXXXXXX", "..XXXXX."];   // y 25 → 20, k 0 = z −6
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 20, -6], [0, 5, 8], (f, x, y, z) => {
      const k = Math.floor(z + 6), j = Math.floor(25 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "X") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "X", baixo = !COST[j + 1] || COST[j + 1][k] !== "X";
      return L("fescuro", ponta || baixo ? 2.4 : 1 + (j % 2) * 0.5 + k * 0.1);
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 25, 0), pivo: [s * 3.05, 23, -6] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque = coroa e paus; e14–e22 cúpula + tulipa + perfil = coroa/chapéu/caixote; e23 tulipa e bulbo amostrados =
  // "taça de fogo com coroa", "boné com aba" — crítico 6)
  // e24 (crítico 6): 3 peças — a cúpula escondida, UM plano de frente/costas (tulipa na frente, a mesma de costas
  // espelhada) e o perfil. Frente: base na largura da cabeça (±3,5), a GOTA amarela no meio (ponta em y 38 puxando
  // para a direita), 2 px de vermelho entre a gota e o amarelo dos lóbulos, os lóbulos de fora CURVAM PARA FORA (topo
  // em y 36, ponta em |x| 6, y 32), vãos em V; o amarelo é a rampa vluz (glowmask: miolo aceso).
  const LADOf = f => f === "east" || f === "west";
  // e25 (crítico 7: "coroa/cartola" — o plano da frente colado na testa e deitado lia tiara): mapas AMOSTRADOS da ficha
  // na grade do modelo e conferidos por cima dela (frente: bulbo ±3 → ±6,5 → ±6, lóbulos de 2 px em y 34 virados para
  // dentro, talho de 1 px até y 32, chama 5 → 3 → 1 px com a ponta +1 em x; perfil: domo na testa, a fita amarela desce
  // do alto pela frente e volta pelo meio até a ponta em gancho em z +7, borda de baixo subindo para trás) e os 2 planos
  // em CRUZ: o da frente em pé no MEIO da crista (z −5), o perfil em x 0 — de 3/4 lê volume, não tiara colada
  const FRENTE = {   // y → 13 colunas, x de −6,5 a 6,5
    37: ".......Y.....", 36: "......Y......", 35: "......YY.....", 34: "..RR.YYY.RR..", 33: ".RYR.YYY.RYR.",
    32: "RRYRYYYYYRYRR", 31: "RRRRYYYYYRRRR", 30: "RRRRRYYYRRRRR", 29: ".RRRRRRRRRRR.", 28: "..RRRRRRRRR..",
    27: "...RRRRRRR..." };
  const fr = (x, y) => { const Ln = FRENTE[Math.floor(y)], c = Ln && Ln[Math.floor(x + 6.5)]; return c && c !== "." ? c : null; };
  const PERFIL = {   // y → 18 colunas, z de −10,5 a 7,5 (centro da coluna k = z −10 + k)
    36: ".....RYYYYR.......", 35: "...RYYYYYYRR......", 34: "..RRYYYYR.........", 33: ".RRYYYYRYY........",
    32: "RRRYYYYYYYYY.....Y", 31: "RRRRRRRRRYYYYYRRYY", 30: "RRRRRRRRRRRYYYYYYR", 29: "RRRRRRRRRRRRRRRR..",
    28: ".RRRRRRRRRRRRR....", 27: ".RRRRRRRRRRR......" };   // e25b: borda de baixo sobe para trás (sem "aba")
  const perf = (z, y) => { const Ln = PERFIL[Math.floor(y)], k = Math.floor(z + 10.5);
    return Ln && k >= 0 && k < Ln.length && Ln[k] !== "." ? Ln[k] : null; };
  // cor: amarelo #ffde66 por dentro e 1 tom só na beira de fora (sem px laranja solto); R com luz em cima
  // e25 (régua: salto de luz 23+ nas faces das caixas): entre o amarelo e o vermelho 1 px de transição — o amarelo
  // encostado no vermelho vira laranja #ffb636, o vermelho encostado no amarelo fica 1 tom mais claro
  const cor = (M, x, y, ch, lado) => {
    const viz = [M(x, y + 1), M(x + 1, y), M(x - 1, y), M(x, y - 1)];
    const vazio = viz.some(v => !v), encR = viz.some(v => v === "R"), encY = viz.some(v => v === "Y");
    if (ch === "Y") return L("vluz", vazio ? 2.6 : encR ? 3 : 1.8);
    if (ch === "K") return L("fverm", 3.4);
    // de lado (luz 0,6) o vermelho 1 tom mais claro, senão vira vinho
    const beira = !M(x, y + 1) || !M(x + 1, y) || !M(x - 1, y);
    const g = V.traco(Math.floor(x + 20), Math.floor(y)) * 0.45;   // grão de matéria (régua: salto de luz)
    return L("fverm", (beira ? 2.4 : encY ? 0.2 + g : 0.8 + g + Math.max(0, 30 - y) * 0.3) - (lado ? 0.8 : 0));
  };
  // e25 (crítico 7: "coroa/cartola"; testadas 3 montagens lado a lado — planos rentes à testa = tiara de papel no 3/4,
  // caixas de 13 de largura = tambor/chapéu; ficou a CEBOLA, como o topete de chama do Infernape no Cobblemon): MASSA
  // em caixas que afinam para trás na largura da cabeça (bulbo 9 × 5 × 6, domo 7 × 8 × 6, degrau 5 × 3 × 4), cada face
  // pintada com o mapa da sua vista; os LÓBULOS (|x| ≥ 4,5) e a chama (y ≥ 32) num plano colado na frente do bulbo,
  // deitado 12,5°; o perfil em x 0 dá o alto, o gancho e a fita de trás
  const escuro = L("fverm", 2.6);
  // dentro do bulbo (|x| ≤ 4,5, y < 32, z −10,5..−4,5) a face não aparece: vermelho liso
  const dentro = (x, y, z) => Math.abs(x) <= 4.5 && y < 32 && z > -10.5 && z < -4.5;
  const face = (f, x, y, z, nome) => {
    if (f === "down") return L("fverm", 3);
    if (nome !== "bulbo" && dentro(x, y, z)) return L("fverm", 1.2);
    if (LADOf(f)) { const ch = perf(z, y); return ch ? cor(perf, z, y, ch, true) : escuro; }
    if (f === "north") { const ch = fr(x, y); return ch ? cor(fr, x, y, ch) : escuro; }
    if (f === "south") { const ch = fr(-x, y); return ch ? cor(fr, -x, y, ch) : escuro; }
    if (f === "down") return L("fverm", 3);
    return null;
  };
  // topo: fita amarela no meio, 1 px laranja de transição, vermelho com grão
  const topo = (x, z, w) => { const ax = Math.abs(x), g = V.traco(Math.floor(x + 20), Math.floor(z + 20));
    if (ax < w) return L("vluz", 2 + g * 0.4);
    if (ax < w + 1) return L("vluz", 3.1 + g * 0.3);
    return L("fverm", 0.3 + (ax - w - 1) * 0.35 + g * 0.5); };
  C("crista", [-4.5, 27, -10.5], [9, 5, 6], (f, x, y, z) => face(f, x, y, z, "bulbo") || topo(x, z, z > -9 ? 1.5 : 0.5),
    { nome: "crista_bulbo" });
  C("crista", [-3.5, 27, -8], [7, 8, 6], (f, x, y, z) => face(f, x, y, z) || topo(x, z, 1.5), { nome: "crista_domo" });
  C("crista", [-2.5, 28, -2], [5, 3, 4], (f, x, y, z) => face(f, x, y, z) || topo(x, z, 0.5), { nome: "crista_degrau" });
  C("crista", [-6.5, 27, -10.6], [13, 11, 0], (f, x, y) => {
    const xx = f === "south" ? -x : x;
    if (Math.abs(xx) < 4.5 && y < 32) return null;   // o bulbo é a caixa
    const ch = fr(xx, y); return ch ? cor(fr, xx, y, ch) : null;
  }, { nome: "crista_pontas", rot: R(12.5, 0, 0), pivo: [0, 27, -10.6] });
  C("crista", [0, 27, -10.5], [0, 10, 18], (f, x, y, z) => { const ch = perf(z, y);
    return ch ? cor(perf, z, y, ch, true) : null; }, { nome: "crista_perfil" });
  return "cabeca ok";
};
