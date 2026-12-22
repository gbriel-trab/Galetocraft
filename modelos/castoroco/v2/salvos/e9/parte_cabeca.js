// Castorocó #017 v2 — CABEÇA, do zero pela ficha (grade 1 u): cabeça marrom 12 × 8 × 10 (y 15,5–23,5, z −6,5..3,5);
// BOCHECHAS creme em "bigode" 4 × 5 × 8 de cada lado do bico (|x| 3,5–7,5, y 16–21, 1 u à frente do rosto) com as
// pontas em plano para trás e para fora; olho pequeno (2 × 1 no lado, 1 px de frente) logo acima da bochecha, com
// sobrancelha escura em V (cara de determinado); bico amarelo 5 × 2 × 4 com gancho; os 2 INCISIVOS brancos 4 × 3 sob
// o bico (traço de identidade, maior que na ficha); mandíbula atrás dos dentes; barbela vermelha na GARGANTA (frente
// 1 u à frente do rosto, nunca na ponta do bico); CRISTA vermelha fofa em 5 lóbulos (base, meio, 2 lados, nuca).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 16, -1]);
  G("maxila", "cabeca", [0, 17, -6.5]);
  G("barbela", "cabeca", [0, 16, -6.5]);
  G("crista", "cabeca", [0, 23.5, -1]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const tr = V.traco;
  const COR = {
    M: (a, b) => L("cmarrom", 1 + tr(a, b) + (b > 4 ? 0.6 : 0)), E: (a, b) => L("cmarrom", 3 + b * 0.12),   // e9: nuca em degradê (sem xadrez)
    K: (a, b) => L("crosto", 1.6 + (b > 5 ? 0.6 : 0) + (a === 0 || a === 11 ? 0.4 : 0)), O: () => L("cdente", 4),
    D: () => L("cescuro", 4), W: () => L("molho", 0), P: () => L("molho", 3),
  };
  // e8 (crítico 1: olho de frente lia "óculos", sumia no perfil): OLHO DE VOLTA AO LADO (memória olho pequeno):
  // 2 × 1 em y 20,5–21,5 — pupila #321a16 na frente, branco atrás e 1 px branco na quina da frente; sobrancelha de
  // 3 px por cima, o pixel de dentro (na frente) desce 1 px: cara de bravo
  // e9 (crítico 2: as caixas do bigode liam "mãos/chifres" e "osso no bico"): o BIGODE é pintado de creme na própria
  // cabeça (frente |x| 2–6 e os 6 u da frente de cada lado, y 15,5–20,5, topo serrilhado) + 1 plano de pontas por lado
  const ROSTO = ["MMMMMMMMMMMM", "DMMMMMMMMMMD", "WDMMMMMMMMDW", "KMKMMMMMMKMK", "KKKOMMMMOKKK", "KKKOMMMMOKKK", "KKKKOOOOKKKK", "KKKKMMMMKKKK"];
  const LADO = ["MMMMMMMEEE", "DDDMMMMEEE", "PWMMMMMEEE", "KMKMKMEEEE", "KKKKKKEEEE", "KKKKKKEEEE", "KKKKKMEEEE", "KKKKMMEEEE"];
  C("cabeca", [-6, 15.5, -6.5], [12, 8, 10], (f, x, y, z) => {
    const j = Math.min(7, Math.floor(23.5 - y));
    if (f === "north") { const i = Math.floor(x + 6); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 6.5); return COR[LADO[j][k]](k, j); }
    const a = Math.floor(x + 6), b = Math.floor(z + 6.5);
    if (f === "up") return L("cmarrom", 0.6 + tr(a, b) + (z > 1 ? 0.6 : 0));
    if (f === "down") return L("cmarrom", 2.4 + tr(a, b));
    return L("cmarrom", 3 + j * 0.12);   // e9: nuca em degradê #743628 → #5a2a1e
  }, { nome: "cabeca" });
  // 1 plano 5 × 8 por lado em pé, a face para a frente, da quina da cabeça (|x| 6) para fora e para trás (Y 30°,
  // Z 5°): 3 pontas na beira de fora — a de cima até y 22,5, a do meio para fora, a de baixo para baixo
  const PT = ["....X", "...XX", "XXXX.", "XXXXX", "XXXX.", "XXX..", "XXXX.", "..X.."];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("cabeca", [s > 0 ? 6 : -11, 14.5, -6.6], [5, 8, 0], (f, x, y) => {
      const i = s > 0 ? Math.floor(x - 6) : Math.floor(-6 - x), j = Math.floor(22.5 - y), Ln = PT[j];
      if (!Ln || Ln[i] !== "X") return null;
      return L("crosto", (j < 2 ? 0.8 : j < 4 ? 1.4 : 2) + (i === 0 ? 0.4 : 0));
    }, { nome: `bigode_${l}`, rot: R(0, -s * 30, s * 5), pivo: [s * 6, 18.5, -6.6] });
  }
  // BICO amarelo 5 de largura (= os 2 dentes + fresta) com gancho
  C("cabeca", [-2.5, 20, -10.5], [5, 2, 4], (f, x, y, z) =>
    L("cpata", f === "up" ? 0.6 + (Math.abs(x) > 1.5 ? 0.6 : 0) : f === "down" ? 2.6 : f === "north" ? 1.4 + (Math.abs(x) > 1.5 ? 0.6 : 0) : 1 + (z < -9.5 ? 0.6 : 0) + (y < 21 ? 0.4 : 0)), { nome: "bico" });
  C("cabeca", [-1.5, 19, -10.5], [3, 1, 1], (f) => L("cpata", f === "up" ? 1.6 : 2.4), { nome: "bico_gancho" });
  // e8 (crítico 1: xadrez cinza = "dentadura de robô"): 2 INCISIVOS de 2 × 3 px brancos com fresta de 1 px #8a6a50
  C("cabeca", [-2.5, 17, -7.5], [5, 3, 1], (f, x, y) => {
    const i = Math.floor(x + 2.5);
    if (f === "north") return L("cdente", i === 2 ? 4 : (y < 18 ? 2 : 1));
    return L("cdente", 4);   // e9: beira #5a3a2a (contorno no 3/4 e no perfil)
  }, { nome: "dentes" });
  // e8: a mandíbula amarela embaixo dos dentes saiu (faixa amarela); o osso maxila fica para a briga
  // BARBELA na garganta, embaixo dos dentes (frente 1 u à frente do rosto): de frente a face é a sombra marrom do
  // queixo (a ficha de frente não mostra a barbela, os dentes cobrem); de perfil e 3/4 lê vermelha
  C("barbela", [-1, 14, -7.5], [2, 3, 2], (f, x, y) =>
    f === "north" ? L("cmarrom", 2.6) : L("cverm", f === "up" ? 1 : f === "down" ? 3 : 1.2 + (17 - y) * 0.35), { nome: "barbela" });

  // ---- CRISTA vermelha (e8, crítico 1: 5 caixas de topo chato = cartola/coroa/boné): 1 caixa de massa 4 × 3 × 6 e
  // 2 PLANOS EM CRUZ recortados — de frente 3 lóbulos (o do meio mais alto), de perfil 4 (o de trás desce na nuca);
  // risca escura de 1 px no fundo de cada entalhe
  const CF = ["...XXX...", ".X.XXX.X.", "XXkXXXkXX", "XXkXXXkXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX"];
  const CP = ["..XXX.....", ".XXXXX.XX.", "XkXXXXkXXX", "XXXXXXXXXX", "XXXXXXXXXX", "XXXXXXXXXX", "........XX", "........XX"];
  const lob = (M, i, j) => {
    const Ln = M[j]; if (!Ln || Ln[i] === undefined || Ln[i] === ".") return null;
    if (Ln[i] === "k") return L("cverm", 3.2);
    const cima = !M[j - 1] || M[j - 1][i] === "." || M[j - 1][i] === undefined;
    const lado = !Ln[i - 1] || Ln[i - 1] === "." || !Ln[i + 1] || Ln[i + 1] === ".";
    return L("cverm", 0.9 + j * 0.25 + (cima ? -0.5 : 0) + (lado && !cima ? 0.6 : 0));
  };
  C("crista", [-2, 23.5, -4], [4, 2, 6], (f, x, y, z) =>
    L("cverm", f === "up" ? 0.8 : f === "down" ? 2.6 : f === "north" ? 1.2 + (25.5 - y) * 0.3 : 1.5 + (25.5 - y) * 0.3), { nome: "crista_massa" });
  C("crista", [-4.5, 23, -1], [9, 7, 0], (f, x, y) => lob(CF, Math.floor(x + 4.5), Math.floor(30 - y)), { nome: "crista_frente" });
  C("crista", [0, 21.5, -5], [0, 8, 10], (f, x, y, z) => lob(CP, Math.floor(z + 5), Math.floor(29.5 - y)), { nome: "crista_perfil" });
  return "cabeca ok";
};
