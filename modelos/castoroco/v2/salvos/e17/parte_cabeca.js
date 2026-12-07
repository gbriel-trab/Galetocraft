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
    D: () => L("cescuro", 4), W: () => L("molho", 0), P: () => L("molho", 3),
  };
  // frente 11 × 10 (y 25 → 15): sobrancelha em V que desce para dentro, 1 px branco do olho na quina; a parte de baixo
  // fica atrás do bigode, dos dentes e da barbela (creme entre eles)
  // e16 (close lado a lado: a cabeça 10 de altura deixava a crista pequena; na ficha a cabeça tem ~8,5): 9 de altura
  const ROSTO = ["MMMMMMMMMMM", "DMMMMMMMMMD", "WDMMMMMMMDW", "MMMMMMMMMMM",
                 "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK"];
  // lado 9 (z −6 → 3) × 10: olho 2 × 1 em y 22–23, sobrancelha de 3 px em cima; bochecha creme y 15–21 até z 0 com o
  // tufo apontando para trás em y 18–19; nuca escura (E) nos 3 de trás
  const LADO = ["MMMMMMEEE", "DDDMMMEEE", "PWMMMMEEE", "MMMMMMEEE", "KKKKKMEEE",
                "KKKKKKKEE", "KKKKKKEEE", "KKKKKMEEE", "KKKKMMEEE"];
  C("cabeca", [-5.5, 15, -7], [11, 9, 9], (f, x, y, z) => {   // e17: 1 u à frente (de perfil o bigode não sobra = "focinheira")
    const j = Math.min(8, Math.floor(24 - y));
    if (f === "north") { const i = Math.floor(x + 5.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") {   // e12: o lado leva luz 0,6 do motor — marrom e creme 0,5 tom mais claros
      const k = Math.floor(z + 7), r = COR[LADO[j][k]](k, j);
      return r[0] === "cmarrom" || r[0] === "ccreme" ? [r[0], Math.max(0, r[1] - 1), "liso"] : r;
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
        const vinco = (i === 1 && j === 3) || (i === 2 && j === 2) || (i === 3 && j === 1);
        return L("ccreme", vinco ? 2 : j === 0 ? 0.6 : j === 4 ? 2 : j === 3 && i === 0 ? 1.6 : 1.1);
      }
      if (f === "east" || f === "west") return L("ccreme", j === 4 ? 1.4 : 0.6);
      if (f === "up") return L("ccreme", 0.5);
      if (f === "down") return L("ccreme", 2.6);
      return L("ccreme", 1.6);
    }, { nome: `bigode_${l}` });
    C("cabeca", [s > 0 ? 5.5 : -9.5, 16.5, -7], [4, 3, 3], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 5.5), j = Math.floor(19.5 - y);
      if (f === "north") return L("ccreme", j === 0 ? 0.6 : j === 2 ? 1.8 : (i === 0 ? 1.6 : 1));
      if (f === "east" || f === "west") return L("ccreme", j === 2 ? 1.2 : 0.5);
      if (f === "up") return L("ccreme", 0.4);
      if (f === "down") return L("ccreme", 2.4);
      return L("ccreme", 1.6);
    }, { nome: `bigode_${l}_ponta`, rot: R(0, -s * 20, s * 20), pivo: [s * 5.5, 16.5, -5.5] });
  }

  // ---- BICO, INCISIVOS ----
  // e17 (crítico 4: "bico toco"): 5 × 3 × 4, sai 3 u à frente do bigode; o gancho é PINTADO (a ponta de baixo da frente
  // e o canto de cima da frente arredondado no lado), sem peça
  C("cabeca", [-2.5, 19.5, -10.5], [5, 3, 4], (f, x, y, z) => {
    const ax = Math.abs(x), j = Math.floor(22.5 - y);
    if (f === "up") return L("cpata", 0.6 + (ax > 1.5 ? 0.5 : 0) + (z > -7.5 ? 0.4 : 0));
    if (f === "down") return L("cpata", 2.6);
    if (f === "north") return L("cpata", j === 0 ? (ax > 1.5 ? 1.2 : 0.6) : j === 1 ? (ax > 1.5 ? 2 : 1) : ax < 1.5 ? 1.8 : 3.6);   // e17c: a fileira de baixo escura nas pontas = bico em V
    const k = Math.floor(z + 10.5);   // lado: k 0 = a ponta
    if (j === 0) return L("cpata", k === 0 ? 2 : 0.8);
    if (j === 1) return L("cpata", 1.2);
    return L("cpata", k === 0 ? 1.4 : k >= 2 ? 2.8 : 1.8);   // ponta do gancho clara, a boca atrás dela escura
  }, { nome: "bico" });
  // e17: 2 de fundo (de perfil o branco lê, a ficha 1,6 × 1,7 u), 1 u atrás da ponta do bico, 2 u à frente do bigode
  C("cabeca", [-2.5, 16.5, -9.5], [5, 3, 2], (f, x, y, z) => {
    const i = Math.floor(x + 2.5);
    if (f === "north") return i === 2 ? L("cdente", 4) : L("cdente", y < 17.5 ? 1 : 0);
    if (f === "down") return L("cdente", 2);
    if (f === "east" || f === "west") return L("cdente", z < -8.5 ? 0 : 1);
    return L("cdente", 2);
  }, { nome: "dentes" });

  // ---- BARBELA na garganta (e17: de perfil, debaixo dos dentes, 0,5 u à frente do bigode) ----
  C("barbela", [-1, 13.5, -8], [2, 3, 2], (f, x, y) =>
    L("cverm", f === "up" ? 1 : f === "down" ? 3 : f === "north" ? (y < 14.5 ? 2 : 1.2) : (y < 14.5 ? 1.4 : 0.6)), { nome: "barbela" });

  // ---- CRISTA (e17, crítico 4: 3 lóbulos sólidos = "3 torres, coroa") → massa 3 × 4 × 5 ESCONDIDA + 1 plano de frente
  // 9 × 6 com 3 lóbulos encostados (o do meio 1 u mais alto, entalhe de 1 px) + 1 plano de perfil 10 × 6 com 4 lóbulos
  // descendo para a nuca. Os lados da massa levam o mesmo desenho do perfil.
  // e17c: o desenho com entalhe recortado lia "3 torres" (coroa); a ficha tem 3 lóbulos ENCOSTADOS, redondos, separados
  // pelo contorno → mapa de tons: luz no alto de cada lóbulo (0), corpo (1), beira (2), VINCO escuro entre os lóbulos (3)
  const FRENTE = ["....202....", "...20002...", ".203111302.", "21131113112", "22221112222", ".333333333."];   // e17c: lóbulo do meio 5 de largura e 2 u mais alto (a ficha)
  const CP = ["...202....", "20.111.02.", "1131113112", "2223111232", "2222222222", "33333333.."];
  const TOM = { 0: 0.3, 1: 1, 2: 1.8, 3: 3 };
  const lobo = (M, i, j) => { const Ln = M[j]; if (!Ln || i < 0 || Ln[i] === undefined || Ln[i] === ".") return null; return TOM[Ln[i]]; };
  C("crista", [-1.5, 24, -3], [3, 3, 5], (f, x, y, z) => {
    if (f === "east" || f === "west") {
      const t = lobo(CP, Math.floor(z + 4), Math.floor(30 - y));
      return L("cverm", t === null ? 1.4 : t);
    }
    if (f === "up") return L("cverm", 0.6);
    if (f === "down") return L("cverm", 3);
    return L("cverm", 1.2 + Math.max(0, 27 - y) * 0.4);
  }, { nome: "crista_massa" });
  C("crista", [-5.5, 24, -3.1], [11, 6, 0], (f, x, y) => {
    const t = lobo(FRENTE, Math.floor(x + 5.5), Math.floor(30 - y));
    return t === null ? null : L("cverm", t);
  }, { nome: "crista_frente" });
  C("crista", [0, 24, -4], [0, 6, 10], (f, x, y, z) => {
    const t = lobo(CP, Math.floor(z + 4), Math.floor(30 - y));
    return t === null ? null : L("cverm", t + (z > 3 ? 0.3 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
