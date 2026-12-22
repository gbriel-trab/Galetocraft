// Castorocó #017 v2 — CABEÇA. e10 (crítico 3: bigode "papelão cinza/pente", dentes cinza que somem de perfil, crista
// "coroa de caixa" 75 % da cabeça, barbela "língua"; e9 com a cabeça 12 × 8 curta e o olho escondido de perfil) →
// refeita pela grade da ficha: cabeça 11 × 10 × 9 (y 15–25, |x| 5,5, z −6..3), afundada 2 u na bola.
// - olho pequeno no LADO (2 × 1, pupila na frente, 1 px branco na quina), sobrancelha escura em V por cima;
// - BIGODE = 1 caixa creme 6 × 5 × 4 por lado (|x| 2–8, y 15,5–20,5, 1,5 u à frente do rosto), a ponta de fora sobe
//   10° (a ficha: a ponta do bigode sobe a y 21,5 em |x| 8); creme pintado MAIS CLARO no lado (o motor escurece o lado
//   a 0,6: o creme de lado lia cinza); a bochecha creme continua no lado da cabeça até z 0 com 1 tufo para trás;
// - bico 5 × 2 × 3; 2 INCISIVOS brancos 2 × 3 px com fresta escura, 0,5 u atrás da ponta do bico (lêem de perfil);
// - barbela vermelha na garganta, debaixo dos dentes (frente 0,5 u à frente do rosto);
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
  C("cabeca", [-5.5, 15, -6], [11, 9, 9], (f, x, y, z) => {
    const j = Math.min(8, Math.floor(24 - y));
    if (f === "north") { const i = Math.floor(x + 5.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") {   // e12: o lado leva luz 0,6 do motor — marrom e creme 0,5 tom mais claros
      const k = Math.floor(z + 6), r = COR[LADO[j][k]](k, j);
      return r[0] === "cmarrom" || r[0] === "ccreme" ? [r[0], Math.max(0, r[1] - 1), "liso"] : r;
    }
    const a = Math.floor(x + 5.5), b = Math.floor(z + 6);
    if (f === "up") return L("cmarrom", 0.4 + tr(a, b) * 0.6 + (z > 0 ? 0.5 : 0) + Math.abs(x) * 0.08);
    if (f === "down") return L("cmarrom", 2.2 + Math.abs(x) * 0.12 + (z > 0 ? 0.4 : 0));
    // e12 (de costas a nuca era um retângulo escuro chapado): penas da nuca em V descendo, 1 risca de luz a cada 3 px,
    // clara em cima e escura embaixo
    const ri = (Math.floor(Math.abs(x) + j * 0.5) % 3) === 0;
    return L("cmarrom", 1.6 + j * 0.15 + (ri ? -0.4 : 0));
  }, { nome: "cabeca" });

  // ---- BIGODE (e11: 1 caixa lia "papelão"; a ficha é um guidão que alarga e SOBE para fora): 2 segmentos por lado —
  // a massa 4 × 5 × 4 (|x| 2–6, y 15,5–20,5) e a ponta 3 × 3 × 3 girada 20° para cima (vai a |x| 8,3, y 20,9);
  // creme QUENTE (ccreme #ffe6c4 / #fdd6a6, a ficha #f7dcb5), o lado mais claro que a frente
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    C("cabeca", [s > 0 ? 2 : -6, 15.5, -7.5], [4, 5, 4], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 2), j = Math.floor(20.5 - y);
      if (f === "north") {
        const vinco = (i === 1 && j === 3) || (i === 2 && j === 2) || (i === 3 && j === 1);
        return L("ccreme", vinco ? 2 : j === 0 ? 0.6 : j === 4 ? 2 : j === 3 && i === 0 ? 1.6 : 1.1);
      }
      if (f === fora || f === "east" || f === "west") return L("ccreme", j === 4 ? 1.4 : 0.6);
      if (f === "up") return L("ccreme", 0.5);
      if (f === "down") return L("ccreme", 2.6);
      return L("ccreme", 1.6);
    }, { nome: `bigode_${l}` });
    // e16: a ponta 4 de comprido (a ficha: o bigode vai a |x| 9,5, quase 2× a cara), base em y 16,5 para o topo
    // girado ficar em y 20,7, abaixo do olho (y 21) — senão tapa o olho de perfil
    C("cabeca", [s > 0 ? 5.5 : -9.5, 16.5, -7], [4, 3, 3], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 5.5), j = Math.floor(19.5 - y);
      if (f === "north") return L("ccreme", j === 0 ? 0.6 : j === 2 ? 1.8 : (i === 0 ? 1.6 : 1));
      if (f === "east" || f === "west") return L("ccreme", j === 2 ? 1.2 : 0.5);
      if (f === "up") return L("ccreme", 0.4);
      if (f === "down") return L("ccreme", 2.4);
      return L("ccreme", 1.6);
    }, { nome: `bigode_${l}_ponta`, rot: R(0, 0, s * 20), pivo: [s * 5.5, 16.5, -5.5] });
  }

  // ---- BICO e INCISIVOS ----
  C("cabeca", [-2.5, 20, -9], [5, 2, 3], (f, x, y, z) =>
    L("cpata", f === "up" ? 0.6 + (Math.abs(x) > 1.5 ? 0.5 : 0) : f === "down" ? 2.4
      : f === "north" ? (y < 21 ? 1.8 : 1) + (Math.abs(x) > 1.5 ? 0.5 : 0) : 0.8 + (y < 21 ? 0.6 : 0)), { nome: "bico" });
  // e16: o gancho do bico cai por cima do meio dos dentes (como na ficha de frente)
  C("cabeca", [-1.5, 19, -9], [3, 1, 1], (f) => L("cpata", f === "up" ? 1.4 : f === "north" ? 2 : 1.6), { nome: "bico_gancho" });
  C("cabeca", [-2.5, 17, -8.5], [5, 3, 1], (f, x, y) => {
    const i = Math.floor(x + 2.5);
    if (f === "north") return i === 2 ? L("cdente", 4) : L("cdente", y < 18 ? 1 : 0);
    if (f === "down") return L("cdente", 2);
    return L("cdente", f === "south" ? 2 : 0);
  }, { nome: "dentes" });

  // ---- BARBELA na garganta ----
  C("barbela", [-1, 14, -7], [2, 3, 2], (f, x, y) =>   // e12: sem faixas; e15: frente em z −7 (em −6,5 brigava com a frente da bola e listrava)
    L("cverm", f === "up" ? 1 : f === "down" ? 3 : f === "north" ? (y < 15 ? 2 : 1.2) : (y < 15 ? 1.4 : 0.6)), { nome: "barbela" });

  // ---- CRISTA: 3 lóbulos sólidos + plano de perfil ----
  // e12: lóbulo arredondado na pintura — a fileira de cima clara no meio e escura nas quinas; o lado mais claro
  const crS = (base, x0, w, ytopo) => (f, x, y, z) => {
    if (f === "up") return L("cverm", base - 0.7);
    if (f === "down") return L("cverm", 3);
    const topo = y > ytopo - 1, quina = f === "north" || f === "south" ? (x < x0 + 1 || x > x0 + w - 1) : false;
    return L("cverm", base + (f === "south" ? 0.6 : f === "north" ? 0 : -0.5) + Math.max(0, ytopo - 2 - y) * 0.35 + (topo ? (quina ? 0.8 : -0.5) : 0));
  };
  // e16 (close: a crista da ficha é do tamanho da cabeça, fofa): meio 3 × 5 × 5, lados 3 × 4 × 4, perfil 10 × 6
  C("crista", [-1.5, 24, -2.5], [3, 5, 5], crS(1.1, -1.5, 3, 29), { nome: "crista_meio" });
  for (const s of [-1, 1]) C("crista", [s > 0 ? 1 : -4, 24, -2], [3, 4, 4], crS(1.3, s > 0 ? 1 : -4, 3, 28),   // e11: 2 × 3 lia dedo
    { nome: `crista_${s > 0 ? "e" : "d"}`, rot: R(0, 0, -s * 15), pivo: [s * 1, 24, 0] });
  // perfil 10 (z −4 → 6) × 6 (y 30 → 24): lóbulo da testa, o de cima (z 0), 2 descendo para a nuca
  const CP = ["...XX.X...", "..XXXXXX..", ".XXXXXXXX.", "XXXXXXXXXX", "XXXXXXXX..", "XXXXXXX..."];
  C("crista", [0, 24, -4], [0, 6, 10], (f, x, y, z) => {
    const k = Math.floor(z + 4), j = Math.floor(30 - y), Ln = CP[j];
    if (!Ln || Ln[k] !== "X") return null;
    const cima = j === 0 || CP[j - 1][k] !== "X";
    return L("cverm", (cima ? 0.6 : 1.3) + j * 0.2 + (k > 6 ? 0.5 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
