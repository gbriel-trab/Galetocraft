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
  G("crista", "cabeca", [0, 27, -10]);   // e28: sem giro (o perfil já tem a forma)
  G("palpebra_d", "cabeca", [-2, 25, -10]);
  G("palpebra_e", "cabeca", [2, 25, -10]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const COR = {
    R: () => L("fverm", 2), D: () => L("fescuro", 3), Y: () => L("molho", 1),
    P: () => L("molho", 4), E: (a, b) => L("fescuro", 1 + V.traco(a, b)),
    C: (a, b) => L("fcreme", b <= 3 ? 0 : 1),   // e28 (crítico 10: o xadrez lia papelão cinza): degraus por fileira
    // e29 (crítico 11: a linha escura de |x| 1 a 4 emendada na costeleta lia ÓCULOS/máscara; a ficha tem a testa
    // VERMELHA descendo em V até o bico e a sobrancelha só sobre o olho)
    e: () => L("fescuro", 2), d: () => L("fescuro", 3), r: () => L("fverm", 2), v: () => L("fverm", 3),
  };
  // e26 (crítico 8: "a cara some debaixo do chapéu", cara 6 de largura para uma crista de 13 — na ficha 7,7 para 12,1;
  // de perfil o creme cobria ~20 % do lado, na ficha ~55 %): cabeça 8 × 6 × 9; de frente o olho é o 1 px #ffd84a na
  // quina com a sobrancelha de 2 px EM CIMA dele (nada escuro ao lado: lia óculos); de lado creme de z −10 a −4 e
  // escuro só de −4 a −1
  // e27 (crítico 9: "olhos nas têmporas, cara larga" — na ficha o olho cola na base do bico e o creme vai só a ±2,5–3):
  // colunas |x| 3–4 escuras (raiz da costeleta) de y 21 a 26, olho de 1 px em |x| 2–3 (y 24–25) e a sobrancelha em
  // diagonal: 2 px em cima do olho e 1 px descendo ao lado do bico
  const ROSTO = ["eRRRRRRe", "edrvvrde", "EYDCCDYE", "ECCCCCCE", "CCCCCCCC", "CCCCCCCC"];   // e28: abaixo do bico o creme vai à largura toda (ficha: ±4 em y 21–22)
  const LADO = ["RRRRRRRRR", "DDDCCCEEE", "PYCCCCEEE", "CCCCCCEEE", "CCCCCCEEE", "CCCCCEEEE"];
  C("cabeca", [-4, 21, -10], [8, 6, 9], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 4), ch = ROSTO[j][i]; return COR[ch](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 10), ch = LADO[j][k];
      return ch === "C" ? L("fcreme", 1) : COR[ch](k, j); }   // e29: lado creme #ffe8c8 (o #fff6e8 saía cinza na luz do lado)
    if (f === "up") return L("fverm", 1.2 + (z + 10) * 0.25);   // e28: o alto todo vermelho (raiz da crista)
    if (f === "down") return L("fcreme", 1.6 + (z + 10) * 0.12);
    return L("fescuro", 1.4 + j * 0.2 + ((Math.floor((x + 4) / 2) + j) % 3 === 0 ? 0.6 : 0));
  }, { nome: "cabeca" });
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 2.9 : -3.9, 24, -9.5], [1, 2, 1], () => L("fcreme", 1.6), { nome: `palpebra_${s < 0 ? "d" : "e"}` });
  // BICO: de cima 2 × 2 × 2 (ouro, ponta mais escura), gancho 1 × 1 × 1 caindo na ponta, mandíbula 2 × 1 × 1 recuada
  // e29 (crítico 11: o bico saía OCRE no motor): bico #ffc63a, gancho #f5a21e
  // e30 (crítico 12: de perfil o bico de 2 u = 45 % da ficha, "toco"): bico 2 × 1 × 3 (z −13..−10), gancho em z −13..−12
  // caindo a y 23, maxila 2 × 1 × 2
  C("cabeca", [-1, 24, -13], [2, 1, 3], (f, x, y, z) => L("fpata", f === "down" ? 2 : f === "up" ? 0 : 0.6), { nome: "bico" });
  C("cabeca", [-0.5, 23, -13], [1, 1, 1], (f) => L("fpata", f === "down" ? 2.6 : 2), { nome: "bico_gancho" });
  C("maxila", [-1, 23, -12], [2, 1, 2], (f) => L("fpata", f === "down" ? 4 : 2.8), { nome: "maxila" });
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
  const NUC = ["EEEEEEEEE", "EEEEEEEEE", "EEEEEEEEE", "EE.EEE.EE", ".E..E..E."];
  C("cabeca", [-4.5, 18, -0.9], [9, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 4.5), j = Math.floor(23 - y), Ln = NUC[j];
    if (!Ln || Ln[i] !== "E") return null;
    return V.pl("fescuro", 1.3 + j * 0.25 + (i % 2) * 0.4, i, j);
  }, { nome: "nuca_penas", rot: R(-10, 0, 0), pivo: [0, 23, -0.9] });
  // COSTELETAS (e26, crítico 8: as fileiras horizontais liam PAUS): plano por lado nascendo em z −4, com 3 PONTAS que
  // descem 30° para trás (a de cima nasce em y 26, a de baixo acaba em y ≈ 20,5), cada pena afinando até a ponta
  // e27 (crítico 9: a ponta maior tem de ficar no ALTO, |x| 6 em y 23–26; com 30° de queda e 25° de guinada ia a
  // |x| 7,4 em y 21,6): queda 15°, guinada 20°, penas 8 · 6,5 · 5 → a de cima acaba em |x| ≈ 6,7, y ≈ 23,5
  // e28 (crítico 10: de frente as costeletas eram um fio de 1 px; na ficha são a parte mais larga da cabeça, pontas em
  // |x| 6–6,5 em y 26, 24 e 22,7): plano de 4 de fundo girado 45° para fora, pontas 3,5 · 4 · 2,5
  // e29 (crítico 11: de frente "abafador de ouvido", as pontas para BAIXO; a ficha: 3 pontas na borda de FORA, |x| 7–7,5,
  // apontando para FORA em y 25,5 · 24 · 22,5, 1,5–2 u, entalhe de 1 u): penas retas (sem queda), 3,7 u, mais finas
  const PENAS = [[25.5, 3.7], [24, 3.7], [22.5, 3.4]], dz = 1, dy = 0;
  for (const s of [-1, 1])
    C("cabeca", [s * 4.05, 19, -4], [0, 8, 4], (f, x, y, z) => {
      for (const [y0, n] of PENAS) {
        const a = z + 4, b = y - y0, t = a * dz + b * dy, p = -a * dy + b * dz;
        if (t < -0.2 || t > n) continue;
        const w = 1.3 * (1 - t / (n + 0.4));   // e29: entalhe de ~1 u entre as pontas
        if (Math.abs(p) > w) continue;
        return L("fescuro", Math.abs(p) > w - 0.6 ? 2.6 : 1 + t * 0.12);
      }
      return null;
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(0, s * 60, 0), pivo: [s * 4.05, 23, -4] });

  // ---- CRISTA DE CHAMA ---- (histórico: e1–e10 planos = coroa/tiara/cartola; e11 sólidos = balde/cano; e12–e13
  // leque = coroa e paus; e14–e22 cúpula + tulipa + perfil = coroa/chapéu/caixote; e23 tulipa e bulbo amostrados =
  // "taça de fogo com coroa", "boné com aba" — crítico 6)
  // e24 (crítico 6): 3 peças — a cúpula escondida, UM plano de frente/costas (tulipa na frente, a mesma de costas
  // espelhada) e o perfil. Frente: base na largura da cabeça (±3,5), a GOTA amarela no meio (ponta em y 38 puxando
  // para a direita), 2 px de vermelho entre a gota e o amarelo dos lóbulos, os lóbulos de fora CURVAM PARA FORA (topo
  // em y 36, ponta em |x| 6, y 32), vãos em V; o amarelo é a rampa vluz (glowmask: miolo aceso).
  // e28 (crítico 10 = 4,0: "fez/coroa de 6 pontas; boné de lado" — as 6 pontas eram o mesmo desenho pintado 3 vezes,
  // na base (z −10), na massa (z −9) e no leque (z −4): de frente a perspectiva desencontrava as cópias; a base 8 × 3 × 13
  // com frente reta e fundo chato era a aba do boné): SEM CAIXA DE BASE. A crista é de planos cruzados, como as chamas
  // do Cobblemon, pela ficha amostrada a 1 u (frente com o centro em x 674 px, perfil com a testa em z −10 e a nuca em
  // z −1, escala 0,82 em z): LEQUE da frente (z −4) e LEQUE de trás (z −0,5: o bulbo da ficha de costas, que desce até
  // y 26 sobre a nuca) com a MESMA silhueta (de frente um esconde o outro), PERFIL em x 0 (a onda: frente subindo da
  // testa, língua de cima com a ponta em z +1, y 34, língua comprida com a ponta virada em z +6, y 31) e uma massa
  // 6 × 3 × 3 escondida entre os leques; a raiz é a pintura vermelha do alto da cabeça. 3 chamas de frente (lóbulos de
  // 2 px com o contorno vermelho por fora e o amarelo por dentro, pontas virando para dentro; a do meio até y 37),
  // amarelo em 35 % da área; o vermelho em degradê de faixas serrilhadas de 2 px (sem manchas soltas: "sujeira").
  // e28b (prévia em Python ao lado da ficha: o 1º mapa lia velas): base em tigela (±4 em y 27, ±5 em y 28), lóbulos de
  // fora com a borda de fora reta e a de dentro abrindo em V, o amarelo em S (do lóbulo esquerdo desce e sobe pela chama
  // do meio), 40 % da área
  // e28f (prancha e28: de frente a base lia bloco retangular até y 33 — entalhes de 1 px): entalhes de 2 px abertos
  // em V de y 31/32 para cima, lóbulos com a ponta para FORA (x −6 / +5 em y 34), chama do meio afinando de y 34
  // e29 (crítico 11 = 5,0: "coroa de frente" — paredes retas em ±6 de y 29 a 33 com as pontas na quina de fora e a
  // faixa vermelha reta na testa = aro; amarelo em colunas): o desenho em y do MUNDO (o leque tomba 25°: y_mundo =
  // 26 + (y − 26) · cos 25°) — parede ±6 só em y 29, ±5 em y 30–32, pontas de lado em |x| 4–5 (y 33) virando 1 px para
  // fora (y 34), entalhes abertos até y 31,5 em |x| 2–3, chama do meio |x| ≤ 2 com a ponta em x −1..0, y 36–37, base em
  // tigela; amarelo em S de (−2; 31) a (+1; 34) e de volta à ponta
  // e29b: as pontas de lado em |x| 3–4 (y 33) → 4–5 (y 34), nada em ±6
  // e30 (crítico 12 = 5,5: "coroa de frente, boné de perfil, cesta de costas" — os desenhos eram feitos à mão e o de
  // perfil estava INVERTIDO; agora a ficha AMOSTRADA a 1 u, c12_mapas_crista): LEQUE 14 de largura (x −7..+7) tombado
  // 35°, em y do mundo, lóbulos de 2 px na parede de fora (|x| 5–7), chama do meio de 6 px, 34 % de amarelo; d =
  // contorno #a01f28
  const FR = { 37: ".......dd.....", 36: ".......YYd....", 35: ".......YYY....", 34: "......YYYYR...", 33: ".dd.dYYYYYR.d.",
    32: ".RY.YYYYYRR.YR", 31: "RRYYYYYYRRRYRR", 30: "RRRRYYYYRRRRRR", 29: ".RRRRRRYRRRRRR", 28: ".RRRRRRRRRRRRR",
    27: "..RRRRRRRRRRR." };
  const COS35 = Math.cos(35 * Math.PI / 180);
  const fr = (x, yw) => { const Ln = FR[Math.floor(yw)], c = Ln && Ln[Math.floor(x + 7)]; return c && c !== "." ? c : null; };
  // e29 (crítico 11: de perfil o leque a 25° aparecia como 2 FIOS — o perfil não tinha o bulbo da frente; o topo
  // amarelo reto lia boné): perfil de z −11 a +7 — frente em z −10 (y 27), −11 (y 29–33), −10 (y 34), −9 (y 35), −8
  // (y 36); topo y 37 de z −6 a −2; língua de cima até (+2; 35), a ponta virando 1 px (y 34); entalhe em V aberto
  // para trás em (+2; 34) → língua comprida até (+7; 32,5); borda de baixo em y 28; amarelo numa faixa em S de 2 u de
  // (−9; 35) até a ponta comprida; a parte de baixo da frente vermelho cheio
  // e30: PERFIL pela ficha amostrada (z −12..+8): faixas [z0, z1) por fileira e o amarelo — a língua de cima amarela,
  // a de baixo GROSSA e BAIXA, deitada na nuca (acaba o boné)
  const PZ = { 37: [[-5, -1]], 36: [[-8, 1]], 35: [[-9, -1]], 34: [[-11, -2]], 33: [[-11, 0]], 32: [[-11, 2], [7, 8]],
    31: [[-12, 8]], 30: [[-12, 7]], 29: [[-12, 7]], 28: [[-12, 6]], 27: [[-11, 5]], 26: [[-1, 3]] };
  const PY = { 37: [[-99, 99]], 36: [[-7, 1]], 35: [[-8, -3]], 34: [[-9, -5]], 33: [[-9, 0]], 32: [[-9, 1]], 31: [[-2, 7]],
    30: [[0, 6]], 29: [[1, 5]] };
  const em = (T, z, y) => (T[Math.floor(y)] || []).some(r => z >= r[0] && z < r[1]);
  const pf = (z, y) => !em(PZ, z, y) ? null : em(PY, z, y) ? "Y" : "R";
  // vermelho: degradê de baixo (escuro, junto da cabeça) para cima (claro), as divisas deslocadas meia faixa a cada 2 px
  // (serrilha); a borda da silhueta 1 tom mais escura (o contorno da ficha)
  const verm = (u, y, borda, lado) => L("fverm", Math.round(Math.max(0, 2.2 - (y - 27) * 0.34
    + (Math.floor(u / 2) % 2 ? 0.25 : -0.25))) + (borda ? 1 : 0) + (lado ? 0.6 : 0));
  const amar = (ok1, ok2) => L("vluz", !ok1 ? 1 : !ok2 ? 3 : 2);   // ponta clara, junto do vermelho mais quente
  const leque = (f, x, y) => {
    const yw = 26 + (y - 26) * COS35, ch = fr(x, yw); if (!ch) return null;
    if (ch === "d") return L("fverm", 3);
    const viz = [fr(x - 1, yw), fr(x + 1, yw), fr(x, yw + 1), fr(x, yw - 1)];
    if (ch === "Y") return amar(viz[2], viz.every(v => v === "Y" || v === null));
    return verm(x + 20, yw, !viz[0] || !viz[1] || !viz[2], false);   // a beira de baixo não escurece (lia aba)
  };
  // o leque NA TESTA (z −10,05) tombado 35° para trás no pé; 15 de altura para a ponta chegar a y 38 no mundo
  C("crista", [-7, 26, -10.05], [14, 15, 0], leque, { nome: "crista_leque", rot: R(35, 0, 0), pivo: [0, 26, -10.05] });
  // e29 (crítico 11, item 4): no lugar do leque de trás (de costas era o aro ±6), NÚCLEO sólido 5 × 6 × 6 tombado 30°
  // para trás no pé da testa — paralelogramo inclinado dentro das 2 silhuetas, sem linha nivelada; vermelho #c42c30 →
  // #a01f28 sem amarelo (o crítico pediu 8 de fundo: com 8 a quina de trás saía 2 u atrás do perfil, sobre a nuca)

  const corP = (z, y, lado) => {
    const ch = pf(z, y); if (!ch) return null;
    const viz = [pf(z - 1, y), pf(z + 1, y), pf(z, y + 1), pf(z, y - 1)];
    if (ch === "Y") return amar(viz[2], viz.every(v => v === "Y" || v === null));
    return verm(z + 20, y, viz.some(v => !v), lado);
  };
  C("crista", [0, 26, -12], [0, 12, 20], (f, x, y, z) => corP(z, y, false), { nome: "crista_perfil" });
  // e30 (crítico 12: de costas o núcleo 5 × 6 × 6 xadrez lia CESTA): sem sólido — 2 LÂMINAS da língua de baixo, planos
  // 5 × 12 (y 27–32, z −5..+7) em x ±1 com guinada de 30° no pé: a ponta de trás vai a |x| ≈ 7, z ≈ +5,4 (o bulbo ±6,5
  // da ficha de costas sob as chamas do leque); pintura das fileiras 27–31 do perfil
  for (const s of [-1, 1])
    C("crista", [s * 1, 27, -5], [0, 5, 12], (f, x, y, z) => corP(z, y, true),
      { nome: `crista_lamina_${s > 0 ? "e" : "d"}`, rot: R(0, s * 30, 0), pivo: [s * 1, 27, -5] });
  // e28e: sem massa (de perfil e de quina a caixa lia o bloco do boné)
  return "cabeca ok";
};
