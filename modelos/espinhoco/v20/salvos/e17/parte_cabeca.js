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
    "KMMMMK",   // e15 (crítico e14: o K em bloco lia óculos escuros): sobrancelha de 1 px na diagonal, de fora
    "OMMMMO",   // e17 (crítico e16: lia surpreso): o canto de cima-dentro do olho em marrom faz a pálpebra brava
    "OPCCPO",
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
    "KMMMM",
    "OKMMM",
    "OPCCC",   // e14: creme do olho até a nuca de perfil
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
    if (f === "north") return ["ebico", y < 15 ? 3.4 : 0, "liso"];   // e15: a ponta de baixo escura (gancho)
    if (f === "south") return ["ebico", 3, "liso"];
    return ["ebico", y < 15 ? (z < -9.5 ? 2.8 : 2) : 1 + (z + 10.5) * 0.25, "liso"];
  }, { nome: "bico" });
  C("maxila", [-1, 13, -8.5], [2, 1, 1], (f) => (f === "up" ? ["everm", 3.4, "liso"] : ["ebico", f === "down" ? 3.6 : 2.4, "liso"]), { nome: "maxila" });

  // BARBELA: 2 lóbulos 2 × 3 × 2 lado a lado logo abaixo do bico; a fenda do meio e o fundo escuros, a luz em cima-fora
  for (const s of [-1, 1])
    // e8 (crítico: lia 1 bloco 4 × 3): cada lóbulo gira 12,5° com a ponta de baixo para fora (2 gotas, fenda em V)
    // e13 (crítico e12: lia 1 caixa maior que o bico): 2 × 3 × 2 em y 10,5–13,5, 2 gotas pintadas (cantos escuros)
    C("barbela", [s < 0 ? -2 : 0, 10, -9.5], [2, 4, 2], (f, x, y) => {   // e17: encostada no bico (sem creme entre os dois)   // e14: 4 de altura, gota mais alta que larga
      const fora = Math.abs(x) > 1, j = Math.floor(13.5 - y);
      if (f === "up") return ["everm", 1.4, "liso"];
      if (f === "down") return ["everm", 3.6, "liso"];
      if (f === "north") {
        // e15 (crítico e14: o miolo em xadrez lia boca): fenda #7c1919 inteira, 2 tons chapados, fundo arredondado
        // e16 (crítico e15: o miolo escuro lia boca gritando): 2 gotas vivas unidas em cima, fenda de 1 px só embaixo
        if (x >= -1 && x < 0 && j >= 2) return ["everm", 3.6, "liso"];
        if (j === 3 && fora) return ["everm", 3.4, "liso"];
        if (j === 0 && fora) return ["everm", 0, "liso"];
        return ["everm", 1.2 + j * 0.3, "liso"];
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
  // e15 (crítico e14: o tufo de 4 folhas lia abacaxi): 3 FOLHAS grandes, a do meio 5 × 9 inclinada 10° para a frente, as
  // de lado 5 × 7 abertas 35° e caídas para a frente sobre a testa; 2 verdes chapados (metade clara), nervura só da metade
  // para baixo, ponta clara, beira escura de 1 px
  const AMENDOA = { 9: ["..X..", ".XXX.", ".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX.", ".XXX.", "..X.."], 7: ["..X..", ".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX.", "..X.."] };
  const folha = (nome, base, d, n0, L) => {
    const o = V.orienta(d, n0), cima = o.x[1] >= 0, F = AMENDOA[L];
    C("crista", [base[0] - 2.5, base[1], base[2]], [5, L, 0], (f, x, y) => {
      const i = Math.floor(x - (base[0] - 2.5)), j = Math.floor(base[1] + L - y);
      const ch = F[j] && F[j][i];
      if (!ch || ch === ".") return null;
      if (j === L - 1) return ["everdee", 1.4, "liso"];
      const beira = i === F[j].indexOf("X") || i === F[j].lastIndexOf("X");
      if (j <= 1) return ["everde", 0, "liso"];
      if (beira) return ["everdee", 0.6, "liso"];
      if (i === 2 && j >= L / 2) return ["everdee", 1, "liso"];
      return ["everde", (nome.startsWith("crista_alto") || (cima ? i > 2 : i < 2)) ? 0.3 : 1.3, "liso"];   // e17: a do meio clara como as de lado
    }, { nome, rot: R(...o.rot), pivo: base });
  };
  // e16 (crítico e15: de frente a do meio era palito e de perfil "vaso de planta"): pivô na beira da frente da testa, a
  // do meio tomba 38° para a frente (chapéu) e ganha o par cruzado de face para a frente; as de lado descem 1 u
  // e17 (crítico e16: o tombo de 38° descolava a folha, "brócolis na vareta"): 16°, a base no alto do crânio
  folha("crista_alto", [0, 19, -6], [0, 0.96, -0.28], [1, 0, 0], 9);
  folha("crista_alto_frente", [0, 19, -6.05], [0, 0.96, -0.28], [0, 0.28, 0.96], 9);
  folha("crista_e", [1.5, 17.5, -7], [0.57, 0.72, -0.4], [0.3, 0.25, -0.92], 7);
  folha("crista_d", [-1.5, 17.5, -7], [-0.57, 0.72, -0.4], [-0.3, 0.25, -0.92], 7);
  return "cabeca ok";
};
