// Faíscocó #015 v2 — CABEÇA, do zero pela ficha (close da frente e do perfil, 21 px/u): cabeça creme 6 × 6 × 6 em
// y 21–27, z −10..−4; olho amarelo bravo 2 × 1 no lado (pupila na frente) dobrando 1 px na frente, sobrancelha escura
// em V; bico ouro curto com gancho (até z −12); barbela vermelha (1 peça, entalhe na base) na GARGANTA; nuca e COSTELETAS
// ameixa-escuras em pontas para fora e para trás; CRISTA de chama em topete (cúpula + tulipa de frente + perfil).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 21, -6]);
  G("maxila", "cabeca", [0, 24, -10.5]);
  G("barbela", "cabeca", [0, 22, -10]);
  // e27 (crítico 9 = 5,0: "fez" de frente, "boné" de perfil — fundo chato 8 × 3,5 atrás da nuca, frente reta y 27–33):
  // osso da crista +12,5° em X no pivô da testa — a traseira desce a y ≈ 24,5 em z ≈ +2 (o coque da ficha de costas)
  // e o alto da frente recua ~2 u (a ficha de perfil: vertical só 3 u acima da testa, depois recua)
  G("crista", "cabeca", [0, 27, -10], R(12.5, 0, 0));
  G("palpebra_d", "cabeca", [-2, 25, -10]);
  G("palpebra_e", "cabeca", [2, 25, -10]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const COR = {
    R: (a, b) => L("fverm", 1.4 + (a + b) % 2 * 0.4), D: () => L("fescuro", 3), Y: () => L("molho", 1),
    P: () => L("molho", 4), E: (a, b) => L("fescuro", 1 + V.traco(a, b)),
    C: (a, b) => L("fcreme", 1 + V.traco(a, b)),
  };
  // e26 (crítico 8: "a cara some debaixo do chapéu", cara 6 de largura para uma crista de 13 — na ficha 7,7 para 12,1;
  // de perfil o creme cobria ~20 % do lado, na ficha ~55 %): cabeça 8 × 6 × 9; de frente o olho é o 1 px #ffd84a na
  // quina com a sobrancelha de 2 px EM CIMA dele (nada escuro ao lado: lia óculos); de lado creme de z −10 a −4 e
  // escuro só de −4 a −1
  // e27 (crítico 9: "olhos nas têmporas, cara larga" — na ficha o olho cola na base do bico e o creme vai só a ±2,5–3):
  // colunas |x| 3–4 escuras (raiz da costeleta) de y 21 a 26, olho de 1 px em |x| 2–3 (y 24–25) e a sobrancelha em
  // diagonal: 2 px em cima do olho e 1 px descendo ao lado do bico
  const ROSTO = ["RRRRRRRR", "EDDCCDDE", "EYDCCDYE", "ECCCCCCE", "ECCCCCCE", "ECCCCCCE"];
  const LADO = ["RRRRRREEE", "DDDCCCEEE", "PYCCCCEEE", "CCCCCCEEE", "CCCCCCEEE", "CCCCCEEEE"];
  C("cabeca", [-4, 21, -10], [8, 6, 9], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 4), ch = ROSTO[j][i]; return COR[ch](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 10), ch = LADO[j][k]; return COR[ch](k, j); }
    if (f === "up") return z > -4 ? L("fescuro", 1.6) : L("fverm", 1 + (z + 10) * 0.12);
    if (f === "down") return L("fcreme", 1.6 + (z + 10) * 0.12);
    return L("fescuro", 1.4 + j * 0.2 + ((Math.floor((x + 4) / 2) + j) % 3 === 0 ? 0.6 : 0));
  }, { nome: "cabeca" });
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 2.9 : -3.9, 24, -9.5], [1, 2, 1], () => L("fcreme", 1.6), { nome: `palpebra_${s < 0 ? "d" : "e"}` });
  // BICO: de cima 2 × 2 × 2 (ouro, ponta mais escura), gancho 1 × 1 × 1 caindo na ponta, mandíbula 2 × 1 × 1 recuada
  C("cabeca", [-1, 24, -12], [2, 1, 2], (f, x, y, z) => L("fpata", f === "up" ? 0.6 : f === "down" ? 2.6 : z < -11 ? 1.6 : 1), { nome: "bico" });
  C("cabeca", [-0.5, 23, -12], [1, 1, 1], (f) => L("fpata", f === "up" ? 2 : 3.2), { nome: "bico_gancho" });
  C("maxila", [-1, 23, -11], [2, 1, 1], (f) => L("fpata", f === "down" ? 4 : 2.8), { nome: "maxila" });
  // BARBELA (e26, crítico 8: com 1 u de fundo sumia de perfil e de frente emendava na capa = babador): 3 × 4 × 2
  // (y 20,5–24,5, z −10,4..−8,4), a gola desceu 1 u: 1 u de creme entre as duas
  // e27 (crítico 9: topo em y 23, hoje 24,5; a ficha tem 2 LÓBULOS em y 20–22): 3 × 3 × 2 em y 20–23 (0,5 u acima da
  // gola), o px do meio da base escuro = entalhe entre os 2 lóbulos
  C("barbela", [-1.5, 20, -10.4], [3, 3, 2], (f, x, y) => {
    const ax = Math.abs(x) * 1.33, baixo = y < 21;
    if (f === "up") return L("fverm", 1);
    if (f === "down") return L("fverm", ax < 1 ? 3.4 : 2.6);
    if (f === "north" && baixo && ax < 1) return L("fverm", 3.2);   // entalhe: os 2 px do meio da base
    return L("fverm", 1 + (baixo ? 0.8 : 0) + (ax > 1 ? 0.5 : 0) + (y > 22.5 ? -0.3 : 0));
  }, { nome: "barbela" });
  const NUC = ["EEEEEEEEE", "EEEEEEEEE", "EEEEEEEEE", "E.EEEEE.E", "..E.E.E.."];
  C("cabeca", [-4.5, 18, -0.9], [9, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 4.5), j = Math.floor(23 - y), Ln = NUC[j];
    if (!Ln || Ln[i] !== "E") return null;
    return V.pl("fescuro", 1.3 + j * 0.25 + (i % 2) * 0.4, i, j);
  }, { nome: "nuca_penas", rot: R(-10, 0, 0), pivo: [0, 23, -0.9] });
  // COSTELETAS (e26, crítico 8: as fileiras horizontais liam PAUS): plano por lado nascendo em z −4, com 3 PONTAS que
  // descem 30° para trás (a de cima nasce em y 26, a de baixo acaba em y ≈ 20,5), cada pena afinando até a ponta
  // e27 (crítico 9: a ponta maior tem de ficar no ALTO, |x| 6 em y 23–26; com 30° de queda e 25° de guinada ia a
  // |x| 7,4 em y 21,6): queda 15°, guinada 20°, penas 8 · 6,5 · 5 → a de cima acaba em |x| ≈ 6,7, y ≈ 23,5
  const PENAS = [[25.6, 8], [24, 6.5], [22.4, 5]], dz = Math.cos(Math.PI / 12), dy = -Math.sin(Math.PI / 12);
  for (const s of [-1, 1])
    C("cabeca", [s * 4.05, 19, -4], [0, 8, 9], (f, x, y, z) => {
      for (const [y0, n] of PENAS) {
        const a = z + 4, b = y - y0, t = a * dz + b * dy, p = -a * dy + b * dz;
        if (t < -0.2 || t > n) continue;
        const w = 1.3 * (1 - t / (n + 0.6));
        if (Math.abs(p) > w) continue;
        return L("fescuro", Math.abs(p) > w - 0.6 ? 2.6 : 1 + t * 0.12);
      }
      return null;
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 20, 0), pivo: [s * 4.05, 23, -4] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque = coroa e paus; e14–e22 cúpula + tulipa + perfil = coroa/chapéu/caixote; e23 tulipa e bulbo amostrados =
  // "taça de fogo com coroa", "boné com aba" — crítico 6)
  // e24 (crítico 6): 3 peças — a cúpula escondida, UM plano de frente/costas (tulipa na frente, a mesma de costas
  // espelhada) e o perfil. Frente: base na largura da cabeça (±3,5), a GOTA amarela no meio (ponta em y 38 puxando
  // para a direita), 2 px de vermelho entre a gota e o amarelo dos lóbulos, os lóbulos de fora CURVAM PARA FORA (topo
  // em y 36, ponta em |x| 6, y 32), vãos em V; o amarelo é a rampa vluz (glowmask: miolo aceso).
  const LADOf = f => f === "east" || f === "west";
  // e26 (crítico 8 = 4,5: a CEBOLA de caixas lia turbante/capacete — bloco largo de topo chato = chapéu, 3ª vez) e
  // e26b (a e26 pelos números do crítico 8 começava em y 28–30 e a cabeça acaba em y 27: a crista FLUTUAVA, de perfil uma
  // tábua sobre a cabeça): ficha AMOSTRADA a 1 u (perfil k = z + 10,5; frente x −6..6) e a crista ASSENTADA na cabeça
  // como cabeleira de fogo (capuz rente — lição da crista integrada):
  // - BASE 8 × 3 × 13 em cima da cabeça (y 27–30, z −10,5 → 2,5: passa 0,5 da testa e 3,5 da nuca, como a ficha);
  // - MASSA 5 × 2 × 12 (y 30–32) para o volume da chama;
  // - PERFIL (plano em x 0, z −10,5 → 4,5): a chama sobe na frente-meio até y 36 (k 4–9) e a cauda da crista sai atrás
  //   até z 4,5 em y 29–31; a fita amarela corre em diagonal da cauda (y 29–31) à ponta de cima (y 33–35);
  // - FRENTE (plano XY): ±5 em y 27–29, ±6 em y 29–31, lóbulos de fora com ponta em |x| 5, y 32–33, talho em |x| 2–3,
  //   chama central de 4 px até y 35 e 2 px no alto. Lados e costas das caixas pintados pelo mesmo mapa (sem emenda).
  const PERF = { 35: "....YYYYYY.....", 34: "..RYYYYRR......", 33: ".RYYYYRR.......", 32: "RRYYYYYYYY.....",
    31: "RRRYRRRRYYYYY..", 30: "RRRRRRRRRYYYYYY", 29: "RRRRRRRRRRRYYYY", 28: "RRRRRRRRRRRRRRR", 27: "RRRRRRRRRRRRRR." };
  // e27: o mapa do perfil 0,5 u para trás (a base começa em z −10, a massa em −9: crítico 9)
  const pf = (z, y) => { const Ln = PERF[Math.floor(y)], c = Ln && Ln[Math.floor(z + 10)]; return c && c !== "." ? c : null; };
  // e26c: FRENTE = a ficha de frente amostrada tal como é (chama em S: o amarelo sai do lóbulo esquerdo e sobe ao meio)
  // e27 (crítico 9: o leque era xadrez com aba ±1,5 sobrando e o lóbulo esquerdo de borda amarela): fundo REDONDO
  // (y 27 ±4, y 28 ±5, y 29–30 ±6), 2 ENTALHES vazios de 1 u em |x| 2–3 de y 31 para cima entre os lóbulos e a chama do
  // meio (ponta em y 36, x 0..1), contorno vermelho POR FORA de cada lóbulo (amarelo só por dentro), pontas de lado em
  // y 33 (esquerda) e 32 (direita) — a ficha amostrada
  // e27b (a 1ª e27 de frente: lóbulos de 1 px EM PÉ = espetos de coroa; na ficha eles CURVAM para fora, grossos):
  // lóbulos de 2 px subindo em diagonal para fora (o de fora vermelho, o de dentro amarelo), pontas em y 33 / 32
  const FRENTE = { 36: "......Y.....", 35: ".....YY.....", 34: ".....RYR....", 33: "R...RYYR....", 32: "RY..RYYR...R",
    31: ".RY.RYYR..RR", 30: "RRRRRRRRRRRR", 29: "RRRRRRRRRRRR", 28: ".RRRRRRRRRR.", 27: "..RRRRRRRR.." };
  const fr = (x, y) => { const Ln = FRENTE[Math.floor(y)], c = Ln && Ln[Math.floor(x + 6)]; return c && c !== "." ? c : null; };
  const corF = (x, y, ch) => {
    if (ch === "Y") return L("vluz", fr(x, y + 1) ? 1.8 : 2.4);
    // e27 (crítico 9: trocar o xadrez por faixas — clara no alto, escura só junto da cabeça); e27b (régua: 3 faixas lisas
    // = 27 % de face chapada e salto 25): degradê de 4 tons com divisa serrilhada (manchas de 1 px a cada 5)
    const fl = ((Math.floor(x + 20) * 7 + Math.floor(y) * 3) % 5 === 0) ? 0.5 : 0;
    return L("fverm", 0.9 + (31 - y) * 0.32 + fl);
  };
  const corP = (z, y, lado) => {
    if (pf(z, y) === "Y") return L("vluz", pf(z, y + 1) ? 2.1 : 1.6);
    // e27b: o mesmo degradê da frente (de lado, luz 0,6 do motor, 1 tom mais claro)
    const fl = ((Math.floor(z + 20) * 7 + Math.floor(y) * 3) % 5 === 0) ? 0.5 : 0;
    return L("fverm", 0.9 + (31 - y) * 0.32 + fl - (lado ? 0.8 : 0));
  };
  const caixa = (f, x, y, z) => {
    // e27b (régua: a face de cima lisa com amarelo direto no vermelho = salto 110, a de baixo de 1 cor = chapada):
    // degradê da frente para trás com manchas de 1 px, sem amarelo (o amarelo fica no perfil e no leque)
    const fl2 = ((Math.floor(x + 20) * 7 + Math.floor(z + 20) * 3) % 5 === 0) ? 0.5 : 0;
    if (f === "down") return L("fverm", 2.4 + (z + 10) * 0.08 + fl2);
    if (LADOf(f)) return corP(z, y, true);
    if (f === "north" || f === "south") { const xx = f === "south" ? -x : x, ch = fr(xx, y); return ch ? corF(xx, y, ch) : L("fverm", 1.2); }
    if (f === "up") return L("fverm", 0.5 + (z + 10) * 0.1 + fl2);
  };
  C("crista", [-4, 27, -10], [8, 3, 13], caixa, { nome: "crista_base" });
  C("crista", [-2, 30, -9], [4, 2, 12], caixa, { nome: "crista_massa" });   // e27b: 4 de largura = a chama do meio (os entalhes em |x| 2–3 ficam vazios)
  // e26c: o LEQUE (plano XY) fica no MEIO da crista (z −4), não na testa: de frente e de costas as caixas mostram o mesmo
  // desenho nas faces e o leque dá só o que passa delas (lóbulos e chama) — de costas a crista lê a mesma chama da ficha
  C("crista", [-6, 27, -4], [12, 10, 0], (f, x, y) => {
    const xx = f === "south" ? -x : x, ch = fr(xx, y);
    return ch ? corF(xx, y, ch) : null;
  }, { nome: "crista_leque" });
  C("crista", [0, 27, -10], [0, 9, 15], (f, x, y, z) => (pf(z, y) ? corP(z, y, true) : null), { nome: "crista_perfil" });
  return "cabeca ok";
};
