// Castorocó #017 v2 — CABEÇA. e10 (crítico 3: bigode "papelão cinza/pente", dentes cinza que somem de perfil, crista
// "coroa de caixa" 75 % da cabeça, barbela "língua"; e9 com a cabeça 12 × 8 curta e o olho escondido de perfil) →
// refeita pela grade da ficha: cabeça 11 × 10 × 9 (y 15–25, |x| 5,5, z −6..3), afundada 2 u na bola.
// - olho pequeno no LADO (2 × 1, pupila na frente, 1 px branco na quina), sobrancelha escura em V por cima;
// - BIGODE = 1 caixa creme 6 × 5 × 4 por lado (|x| 2–8, y 15,5–20,5, 1,5 u à frente do rosto), a ponta de fora sobe
//   10° (a ficha: a ponta do bigode sobe a y 21,5 em |x| 8); creme pintado MAIS CLARO no lado (o motor escurece o lado
//   a 0,6: o creme de lado lia cinza); a bochecha creme continua no lado da cabeça até z 0 com 1 tufo para trás;
// - bico 5 × 2 × 3; 2 INCISIVOS brancos 2 × 3 px com fresta escura, 0,5 u atrás da ponta do bico (lêem de perfil);
// - barbela vermelha na garganta, debaixo dos dentes (frente 0,5 u à frente do rosto);
// - (e17: bigode, bico, dentes, barbela e crista refeitos pelo crítico 4 — ver os blocos abaixo)
// - CRISTA 7 de largura (≈ 60 % da cabeça, a ficha 52–60 %), 4,5 acima: lóbulo do meio sólido 3 × 4 × 4, 2 lóbulos
//   de lado sólidos 2 × 3 × 3 abrindo 17,5° (o entalhe entre eles é real, não pintado) + 1 plano de perfil com os
//   4 lóbulos que descem para a nuca.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 16, -1]);
  G("maxila", "cabeca", [0, 19, -6]);
  G("barbela", "cabeca", [0, 17, -6]);
  G("crista", "cabeca", [0, 24, -0.5]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const tr = V.traco;
  const COR = {
    // e14 (régua: salto de luz 73 no lado da cabeça — o tom quebrado arredondava e o lado ficava chapado, só com as
    // bordas duras creme/marrom): traço de matéria de 2 tons VIZINHOS inteiros no marrom, no creme e na nuca
    M: (a, b) => L("cmarrom", 1 + tr(a, b) + (b > 6 ? 0.4 : 0)),
    E: (a, b) => L("cmarrom", 3 + tr(a, b)),
    K: (a, b) => L("ccreme", 1 + tr(a, b + 1)),   // e11: creme quente (crosto lia cinza)
    D: () => L("molho", 3), W: () => L("molho", 0), P: () => L("molho", 3),
    T: () => L("cescuro", 2.2),   // e18: 1 px #5a2c20 na borda de cima do crescente, debaixo do olho
  };
  // frente 11 × 10 (y 25 → 15): sobrancelha em V que desce para dentro, 1 px branco do olho na quina; a parte de baixo
  // fica atrás do bigode, dos dentes e da barbela (creme entre eles)
  // e16 (close lado a lado: a cabeça 10 de altura deixava a crista pequena; na ficha a cabeça tem ~8,5): 9 de altura
  // e23 (crítico 7): sobrancelha de 3 px em V de verdade (a ficha: a ponta de dentro desce para o bico)
  const ROSTO = ["MMMMMMMMMMM", "DDMMMMMMMDD", "WMDMMMMMDMW", "MMMMMMMMMMM",
                 "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK"];
  // lado 9 (z −6 → 3) × 10: olho 2 × 1 em y 22–23, sobrancelha de 3 px em cima; bochecha creme y 15–21 até z 0 com o
  // tufo apontando para trás em y 18–19; nuca escura (E) nos 3 de trás
  // e18 (crítico 5: o creme enchia o lado em y 15–20 = focinheira): bochecha em CRESCENTE — creme z −3,5..−1 em y 17–20,
  // afinando até a ponta em z 1,5, y 19–20; y 15–17 marrom; 1 px escuro (T) na borda de cima, debaixo do olho
  const LADO = ["MMMMMMEEE", "DDDMMMEEE", "PWMMMMEEE", "MMMTTTTTE", "KKKKKKKKE",
                "KKKKKKKEE", "KKKKKKEEE", "KKKMMMEEE", "KKKMMMEEE"];
  C("cabeca", [-5.5, 15, -7], [11, 9, 9], (f, x, y, z) => {   // e17: 1 u à frente (de perfil o bigode não sobra = "focinheira")
    const j = Math.min(8, Math.floor(24 - y));
    if (f === "north") { const i = Math.floor(x + 5.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") {   // e12: o lado leva luz 0,6 do motor — marrom e creme 0,5 tom mais claros
      const k = Math.floor(z + 7), r = COR[LADO[j][k]](k, j);
      if (r[0] === "ccreme") return L("ccremeL", 1 + tr(k, j) * 0.6);   // e19 (crítico 6: o crescente saía cinza): #ffd9a0
      return r[0] === "cmarrom" ? [r[0], Math.max(0, r[1] - 1), "liso"] : r;
    }
    const a = Math.floor(x + 5.5), b = Math.floor(z + 7);
    if (f === "up") return L("cmarrom", 0.4 + tr(a, b) * 0.6 + (z > 0 ? 0.5 : 0) + Math.abs(x) * 0.08);
    if (f === "down") return L("cmarrom", 2.2 + Math.abs(x) * 0.12 + (z > 0 ? 0.4 : 0));
    // e12 (de costas a nuca era um retângulo escuro chapado): penas da nuca em V descendo, 1 risca de luz a cada 3 px,
    // clara em cima e escura embaixo
    const ri = (Math.floor(Math.abs(x) + j * 0.5) % 3) === 0;
    return L("cmarrom", 1.6 + j * 0.15 + (ri ? -0.4 : 0));
  }, { nome: "cabeca" });

  // ---- BIGODE: 2 segmentos sólidos por lado (o de e16, que de frente o crítico 4 aceitou) — e17: a cabeça foi 1 u para
  // a frente, então de perfil o bigode sai só 0,5 u do rosto (bochecha, não focinho); a ponta gira 20° para cima e 20°
  // para TRÁS (de perfil o creme corre para trás como o crescente da ficha). (O plano de 3 pontas lia "mão de papel".)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("cabeca", [s > 0 ? 2 : -6, 15.5, -7.5], [4, 5, 4], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 2), j = Math.floor(20.5 - y);
      if (f === "north") {
        if (i === 2 && j >= 3) return L("ccremeL", 4);   // e19 (crítico 6): entalhe 1 × 2 em |x| 4 → tufos
        const vinco = (i === 1 && j === 3) || (i === 2 && j === 2) || (i === 3 && j === 1);
        // e23 (crítico 7): base #ffd8a4, luz #ffe0b0
        return L("cbig", vinco ? 3 : j === 0 ? 1 : j === 4 ? 3 : 2);
      }
      if (f === "east" || f === "west") return L("ccremeL", j === 4 ? 2 : 1);
      if (f === "up") return L("cbig", 1);
      if (f === "down") return L("cbig", 1);
      return L("cbig", 3);
    }, { nome: `bigode_${l}` });
    // e19 (crítico 6: a ponta de 3 u tampava o crescente e lia caixinha): 2 u de altura, entalhe em |x| 7
    C("cabeca", [s > 0 ? 5.5 : -9.5, 17, -7], [4, 2, 3], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 5.5), j = Math.floor(19 - y);
      // e23 (crítico 7: a ponta para trás tampava o crescente): guinada 5°, sobe 30° (ponta em y 21–22), frente e
      // baixo #ffe0b0
      if (f === "north") return i === 1 && j === 1 ? L("ccremeL", 4) : L("cbig", j === 0 ? 0 : 1);
      if (f === "east" || f === "west") return L("ccremeL", j === 1 ? 2 : 1);
      if (f === "up") return L("cbig", 0);
      if (f === "down") return L("cbig", 1);
      return L("cbig", 2);
    }, { nome: `bigode_${l}_ponta`, rot: R(0, -s * 5, s * 30), pivo: [s * 5.5, 17, -5.5] });
  }

  // ---- BICO, INCISIVOS ----
  // e17 (crítico 4: "bico toco"): 5 × 3 × 4, sai 3 u à frente do bigode; o gancho é PINTADO (a ponta de baixo da frente
  // e o canto de cima da frente arredondado no lado), sem peça
  // e24 (crítico 8: bico de 5 u = "cubo amarelo"; a ficha dá 0,32 da cabeça): 4 de largura (|x| ≤ 2), inclinado 8°
  C("cabeca", [-2, 19.5, -10.5], [4, 3, 4], (f, x, y, z) => {
    const ax = Math.abs(x), j = Math.floor(22.5 - y);
    if (f === "up") return L("cpata", 0.6 + (ax > 1 ? 0.5 : 0) + (z > -7.5 ? 0.4 : 0));
    if (f === "down") return L("cpata", 2.6);
    if (f === "north") return L("cpata", j === 0 ? (ax > 1 ? 1.2 : 0.6) : j === 1 ? (ax > 1 ? 2 : 1) : ax < 1 ? 1.8 : 3.6);   // e17c: a fileira de baixo escura nas pontas = bico em V
    const k = Math.floor(z + 10.5);   // lado: k 0 = a ponta
    // e19 (crítico 6: de lado saía cáqui #998849): rampa clara dos lados, #ffc828 com a fileira de cima #ffe070
    if (j === 0) return L("cpataL", k === 0 ? 1 : 0);
    if (j === 1) return L("cpataL", 1);
    return L("cpataL", k === 0 ? 1 : k >= 2 ? 3 : 2);
  }, { nome: "bico", rot: R(-7.5, 0, 0), pivo: [0, 21, -6.5] });   // e23 (crítico 7): bico 15° para baixo, em gancho
  // e17: 2 de fundo (de perfil o branco lê, a ficha 1,6 × 1,7 u), 1 u atrás da ponta do bico, 2 u à frente do bigode
  // e24 (crítico 8: dentes 2 × 2 px atarracados; na ficha são mais altos que largos e têm a altura do bico): 5 × 4 × 2,
  // 1 u mais baixos (y 15,5–19,5): 3 px abaixo do bico
  C("cabeca", [-2.5, 15.5, -9.5], [5, 4, 2], (f, x, y, z) => {
    const i = Math.floor(x + 2.5);
    if (f === "north") return i === 2 ? L("cdente", 4) : L("cdente", y < 16.5 ? 1 : 0);
    if (f === "down") return L("cdente", 2);
    if (f === "east" || f === "west") return L("cdente", z < -8.5 ? 0 : 1);
    return L("cdente", 2);
  }, { nome: "dentes" });

  // ---- BARBELA na garganta (e17: de perfil, debaixo dos dentes, 0,5 u à frente do bigode) ----
  // e18 (crítico 5: de frente, pendurada debaixo dos dentes, lia LÍNGUA; na ficha ela só aparece de perfil): PLANO 0 × 4 × 3
  // em x 0, uma gota de 2 lóbulos — some de frente, lê de perfil e de 3/4
  // e19 (crítico 6: em z −9 ainda pendia debaixo da frente dos dentes = língua): z −8..−5 (frente 1 u à frente do rosto),
  // y 12,5–16,5, rampa clara dos lados (#ff6a58)
  // e23b (crítico 7: de perfil tem de mostrar ≥ 3 × 3 px vermelhos): 5 de altura, 2 lóbulos
  const BARB = ["XXX", "XXX", "XXX", "XX.", "XX."];   // y 16,5 → 11,5, k 0 = frente (z −8,5)
  C("barbela", [0, 10.5, -8.5], [0, 5, 3], (f, x, y, z) => {   // e24 (crítico 8): 1 u mais baixa, junto com os dentes
    const k = Math.floor(z + 8.5), j = Math.floor(15.5 - y), Ln = BARB[j];
    if (!Ln || Ln[k] !== "X") return null;
    const beira = j === 4 || k === 0 || !BARB[j + 1] || BARB[j + 1][k] !== "X";
    return L("cvermL", j === 0 ? 2 : beira ? 2 : 1);
  }, { nome: "barbela" });

  // ---- CRISTA (e17, crítico 4: 3 lóbulos sólidos = "3 torres, coroa") → massa 3 × 4 × 5 ESCONDIDA + 1 plano de frente
  // 9 × 6 com 3 lóbulos encostados (o do meio 1 u mais alto, entalhe de 1 px) + 1 plano de perfil 10 × 6 com 4 lóbulos
  // descendo para a nuca. Os lados da massa levam o mesmo desenho do perfil.
  // e17c: o desenho com entalhe recortado lia "3 torres" (coroa); a ficha tem 3 lóbulos ENCOSTADOS, redondos, separados
  // pelo contorno → mapa de tons: luz no alto de cada lóbulo (0), corpo (1), beira (2), VINCO escuro entre os lóbulos (3)
  // e18 (crítico 5: base de 11 a parte mais larga = pirâmide/chapéu): BASE ESTREITA (y 24–25 só |x| ≤ 2,5, y 25–26
  // |x| ≤ 4,5), largura toda em y 26–27, quinas de fora tiradas e entalhe de 1 px em y 27–28 entre o lóbulo do meio
  // (5 de largura até y 29, sem as quinas de cima, até y 30) e os de lado
  // e19 (crítico 6: de frente "candelabro" — lóbulos de lado de 1 px; de perfil "ameia" + o plano de frente visto de
  // quina como um FIO): lóbulos de lado de 3 px em y 27–29 (2 px em cima), vinco de 1 px #781a20, meio 5 px até y 29 e
  // 3 px até y 30; perfil em 3 lóbulos (o da frente cobre a quina do plano de frente: coluna 0 cheia até y 30), lados
  // na rampa clara cvermL
  // e23 (crítico 7: a base estreita + a faixa #781a20 liam PESCOÇO de cruz): base de 9 px em y 24–26, lóbulos de lado
  // até y 28, o do meio até y 30; o vinco só como 1 px na beira de cima + um traço curvo de 2 px #b02c28 por dentro
  // e23b (a crista saiu caixa de chapéu: lados retos de y 24 a 28): os lóbulos de lado ABAULAM 1 px para fora em
  // y 26–27 e o meio tem luz em cima
  // e24 (crítico 8: de frente "pagode" — fileira clara na base = aba, riscos escuros verticais = colunas): 9 px, 3
  // lóbulos de 3 px (o do meio até y 30, os de lado até y 29, quina de cima cortada), vão em V de 1 px até y 27, base de
  // 7 px em y 24–25 alargando 1:1; sombra só em meia-lua de 1 px na base de cada lóbulo (2). Tons: 0 luz, 1 base, 2 sombra
  const FRENTE = ["...101...", ".0.000.0.", "01.111.10", "221222122", "111111111", ".1111111."];
  const CP = ["02..202...", "11231112..", "1113111302", "2113111311", "2222222222", "33333333.."];
  const TOM = { 0: 0.3, 1: 1, 2: 1.8, 3: 4 }, TOML = { 0: 0, 1: 1, 2: 2, 3: 3 };
  const lobo = (M, i, j, tm = TOM) => { const Ln = M[j]; if (!Ln || i < 0 || Ln[i] === undefined || Ln[i] === ".") return null; return tm[Ln[i]]; };
  // e18: a crista toda 2 u para a FRENTE (estava atrás demais)
  C("crista", [-1.5, 24, -5], [3, 3, 5], (f, x, y, z) => {
    if (f === "east" || f === "west") {
      const t = lobo(CP, Math.floor(z + 6), Math.floor(30 - y), TOML);
      return L("cvermL", t === null ? 1.4 : t);
    }
    if (f === "up") return L("cverm", 0.6);
    if (f === "down") return L("cverm", 3);
    return L("cverm", 1.2 + Math.max(0, 27 - y) * 0.4);
  }, { nome: "crista_massa" });
  C("crista", [-4.5, 24, -5.1], [9, 6, 0], (f, x, y) => {
    const t = lobo(FRENTE, Math.floor(x + 4.5), Math.floor(30 - y));
    return t === null ? null : L("cverm", t);
  }, { nome: "crista_frente" });
  C("crista", [0, 24, -6], [0, 6, 10], (f, x, y, z) => {
    const t = lobo(CP, Math.floor(z + 6), Math.floor(30 - y), TOML);
    return t === null ? null : L("cvermL", t);
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
