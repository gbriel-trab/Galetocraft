// Espinhocó #011 v20 — CABEÇA: 1 caixa 6 × 5 × 5 (y 14–19) com o alto marrom e o rosto creme; olhos laranja BRAVOS na
// receita do Cocórvolt (sobrancelha em V de 2 fileiras, a pupila embaixo-dentro, dobra a quina); bico amarelo em gancho
// (2 peças, a maxila abre); BARBELA vermelha em 2 lóbulos; BOCHECHAS de pelo creme em plano; CRISTA DE FOLHAS: 4 folhas
// em plano (a do alto, as 2 de lado e a da frente, que faz a aba sobre os olhos de perfil).
// Ficha: cabeça ±3, olhos y 16–16,8 em |x| 1–2,3; bico ±0,8, y 15–16,8, 2 u à frente; barbela ±1,8 em y 12–15,5;
// folhas da base no alto da cabeça (y 18,5) até y 24,5 (a do meio) e ±5,5 em y 20,5 (as de lado).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 14, -4]);
  G("maxila", "cabeca", [0, 14, -7.5]);
  G("barbela", "cabeca", [0, 13.5, -7.5]);
  G("crista", "cabeca", [0, 18.5, -5]);
  G("palpebra_d", "cabeca", [-2, 18, -7.5]);
  G("palpebra_e", "cabeca", [2, 18, -7.5]);

  // ROSTO (frente, x −3…3, y 19 → 14): M marrom, K sobrancelha (contorno), O laranja claro, o laranja, P pupila, C creme
  // e5→e6 (crítico: de frente a sobrancelha e a pupila caíam na mesma coluna e formavam uma barra escura; de lado a
  // bochecha cobria o olho de 1 coluna): V de 3 px sobre um olho 2 × 2 (3 px de laranja, a pupila embaixo-dentro)
  // e7→e8 (crítico: o Γ de 3 px lia óculos escuros e o laranja do olho emendava no bico): a sobrancelha vira a
  // diagonal \ / da ficha (1 px por fileira) e o bico, a maxila e a barbela descem 1 u (marrom entre os olhos)
  const ROSTO = V.mapa([
    "MMMMMM",   // e13 (crítico e12: marrom com faixa laranja lia coruja de óculos; K nos cantos = 4 pontos pretos):
    "KKMMKK",   // sobrancelha colada no olho, creme do olho para baixo e entre os olhos
    "OKCCKO",   // e14 (crítico e13: lia sono/óculos): a ponta de dentro da sobrancelha desce 1 px (V bravo)
    "oPCCPo",
    "CCCCCC",
  ], -3, 19);
  const COR = {
    K: ["eolho", 3.8, "liso"], O: ["eolho", 1, "liso"], o: ["eolho", 1.7, "liso"], P: ["eolho", 4, "liso"],   // e7: o laranja de cima lia creme
  };
  const marrom = (a, y, base) => ["emarrom", Math.max(0, Math.min(4, base + (19 - y) * 0.2 + V.traco(a + 4, 19 - y) * 0.6)), "liso"];
  const creme = (a, y, base) => ["ecreme", Math.max(0, Math.min(4, base + V.traco(a + 4, 19 - y) * 0.5)), "liso"];
  // LADO (k = z + 7,5 da frente para trás): o olho dobra a quina; o creme da bochecha embaixo, indo para trás
  const LADO = V.mapa([
    "MMMMM",
    "KKMMM",
    "OKCMM",
    "PoCCC",   // e14: creme do olho até a nuca de perfil
    "CCCCC",
  ], -7.5, 19);
  C("cabeca", [-3, 14, -7.5], [6, 5, 5], (f, x, y, z) => {
    if (f === "north") { const c = ROSTO(x, y) || "M"; return c === "M" ? marrom(x, y, 1 + Math.abs(x) * 0.15) : c === "C" ? creme(x, y, 0.6 + Math.abs(x) * 0.25) : COR[c]; }
    if (f === "east" || f === "west") { const c = LADO(z, y) || "M"; return c === "M" ? marrom(z, y, 1.4 + (z + 7.5) * 0.2) : c === "C" ? creme(z, y, 1.4 + (z + 7.5) * 0.3) : COR[c]; }
    if (f === "up") return ["emarrom", V.mix(0.8 + (z + 7.5) * 0.25, x * 2, z * 2), "liso"];
    if (f === "down") return ["ecreme", 2.6, "liso"];
    return marrom(x, y, 2);
  }, { nome: "cabeca" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -2.9 : 0.9, 15, -7.4], [2, 2, 2], () => ["ecreme", 1.2, "liso"], { nome: `palpebra_${l}`, inflate: 0.05 });

  // BICO em gancho (ficha: amarelo-laranja, a ponta para baixo): 2 × 2 × 2 em y 15–17 + a maxila 2 × 1 × 1 embaixo
  C("cabeca", [-1, 14, -10.5], [2, 2, 3], (f, x, y, z) => {   // e14: bico 1 u mais longo
    if (f === "up") return ["ebico", 0.4 + (z + 10.5) * 0.3, "liso"];
    if (f === "down") return ["ebico", 3.4, "liso"];
    if (f === "north") return ["ebico", y < 15 ? 2.4 : 0, "liso"];
    if (f === "south") return ["ebico", 3, "liso"];
    return ["ebico", y < 15 ? (z < -9.5 ? 2.8 : 2) : 1 + (z + 10.5) * 0.25, "liso"];
  }, { nome: "bico" });
  C("maxila", [-1, 13, -8.5], [2, 1, 1], (f) => (f === "up" ? ["everm", 3.4, "liso"] : ["ebico", f === "down" ? 3.6 : 2.4, "liso"]), { nome: "maxila" });

  // BARBELA: 2 lóbulos 2 × 3 × 2 lado a lado logo abaixo do bico; a fenda do meio e o fundo escuros, a luz em cima-fora
  for (const s of [-1, 1])
    // e8 (crítico: lia 1 bloco 4 × 3): cada lóbulo gira 12,5° com a ponta de baixo para fora (2 gotas, fenda em V)
    // e13 (crítico e12: lia 1 caixa maior que o bico): 2 × 3 × 2 em y 10,5–13,5, 2 gotas pintadas (cantos escuros)
    C("barbela", [s < 0 ? -2 : 0, 9.5, -8.5], [2, 4, 2], (f, x, y) => {   // e14: 4 de altura, gota mais alta que larga
      const fora = Math.abs(x) > 1, j = Math.floor(13.5 - y);
      if (f === "up") return ["everm", 1.4, "liso"];
      if (f === "down") return ["everm", 3.6, "liso"];
      if (f === "north") {
        if (Math.abs(x) < 1) return ["everm", j === 2 ? 4 : 3, "liso"];
        if (fora && (j === 0 || j === 3)) return ["everm", 4, "liso"];
        return ["everm", j === 1 && fora ? 0 : 1 + j * 0.35, "liso"];
      }
      if (f === "south") return ["everm", 2.6 + j * 0.3, "liso"];
      return ["everm", 1.6 + j * 0.5, "liso"];
    }, { nome: `barbela_${s < 0 ? "d" : "e"}` });

  // BOCHECHAS: tufos de pelo creme dos 2 lados do rosto (ficha FRENTE: ±4,5 em y 12–16, pontas para trás e para baixo)
  const TUFO = ["...C.", "...CC", "CCCC.", "CC.C.", "C...."];   // e6: as 2 fileiras de cima liberam o olho
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 12, -7.5], [0, 5, 5], (f, x, y, z) => {
      const i = Math.floor(z + 7.5), j = Math.floor(17 - y);
      const ch = TUFO[j] && TUFO[j][i];
      if (!ch || ch === ".") return null;
      const fim = !(TUFO[j + 1] && TUFO[j + 1][i] === "C") || !(TUFO[j][i + 1] === "C");
      return V.pl("ecreme", 1 + j * 0.3 + (fim ? 0.4 : 0), z * 2, y);   // e10: degradê de cima para baixo (as listras liam papelão)
    }, { nome: `bochecha_${s < 0 ? "d" : "e"}`, rot: R(0, s * 25, 0), pivo: [s * 3.05, 14.5, -7.5] });

  // CRISTA DE FOLHAS: folha em plano 5 × 8 (e1→e2: a 4 × 7 escura lia "salada"; a ficha tem folhas grandes verde-claro
  // com a ponta fina): a nervura na coluna do meio, metade clara (a de cima do giro) e metade 1 tom abaixo, o talo embaixo
  const FOLHA = ["..X..", ".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX.", ".XXX.", "..X.."];   // e11: amêndoa 1-3-5-5-5-3-3-1
  const folha = (nome, base, d, n0, L) => {
    const o = V.orienta(d, n0), cima = o.x[1] >= 0;
    C("crista", [base[0] - 2.5, base[1], base[2]], [5, L, 0], (f, x, y) => {
      const i = Math.floor(x - (base[0] - 2.5)), j = Math.floor(base[1] + L - y);
      const ch = FOLHA[j] && FOLHA[j][i];
      if (!ch || ch === ".") return null;
      if (j === 7) return V.pl("everdee", 1.2, x * 2, y);
      // e9→e10 (crítico: sem borda as 4 folhas viravam moita): contorno #4a6824, nervura #6a8628, o claro só numa metade
      const beira = j === 0 || i === FOLHA[j].indexOf("X") || i === FOLHA[j].lastIndexOf("X");
      if (beira) return V.pl("everdee", 0.6, x * 2, y);
      if (i === 2 && j >= 4) return V.pl("everdee", 1, x * 2, y);   // e12: nervura só da metade para baixo (inteira lia capim)
      const clara = cima ? i > 2 : i < 2;
      return V.pl("everde", (clara ? 0 : 1.4) + j * 0.08, x * 2, y);
    }, { nome, rot: R(...o.rot), pivo: base });
  };
  // e5→e6 (crítico: de perfil as folhas de quina liam capim): a face gira para o lado, cada folha mostra ≥ 3 colunas
  folha("crista_alto", [0, 18.5, -5], [0, 1, -0.2], [0.6, 0, -0.8], 8);
  folha("crista_e", [1, 18.5, -4.5], [0.7, 0.7, 0.15], [0.35, 0, -0.94], 8);   // e12: 45° para fora, de face para a frente (ficha FRENTE)   // e11: de face no perfil, deitada 25° para trás   // e10: a face 35° mais para o lado (de perfil lia fio)
  folha("crista_d", [-1, 18.5, -4.5], [-0.7, 0.7, 0.15], [-0.35, 0, -0.94], 8);
  // e8 (crítico: a folha da testa apontava para a frente como aba de boné e de frente virava fio): deita para cima e
  // para trás, como na ficha de perfil
  folha("crista_frente", [0, 18.5, -6], [0, 0.6, 0.8], [0.85, 0.3, -0.4], 8);
  return "cabeca ok";
};
