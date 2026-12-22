// Vagaló #009 v20 — TRONCO: corpo verde-azulado escuro debaixo dos élitros (9 × 7 × 9), o PEITO creme em V na frente
// (7 × 6 × 2) e a GOLA creme de penas em volta do pescoço (8 × 2 × 5).
// ESCALA (lei 1): 1 bloco × 16 × 1,25 = 20 u do chão ao alto da crista. Medidas da ficha (10,7 px/u, grade em
// scratchpad/vagalo_grade.png; z do modelo = 1 − x do perfil): frente: corpo ±5 (y 3,5–10,5), peito creme ±3,2 em y 10
// descendo em V até y 6,3; perfil: peito na frente até z −5,4, barriga y 3,5–4, élitros de z −2,6 a +10,7 (alto y 12
// em z +3,5), abdômen de luz z +4,2…+10,4, y 3–6,8; costas: élitros ±5,8.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  G("vagalo", null, [0, 0, 0]);
  G("corpo", "vagalo", [0, 5, 1]);
  // TRONCO: escondido em cima pelos élitros; aparece embaixo (barriga) e na frente, dos lados do peito. A beira de baixo
  // em pontas de pena (1 tx claro, 1 escuro), como a ficha FRENTE
  // e3 (régua: faces chapadas): degradê em traços em todas as faces
  const tm = (v, a, b) => ["vteal", V.mix(Math.max(0.5, Math.min(4, v)), a, b), "liso"];
  C("corpo", [-4.5, 3.5, -4], [9, 7, 9], (f, x, y, z) => {
    if (f === "down") return tm(2 + (z + 4) / 9 * 1.6 + Math.abs(x) / 4.5 * 0.5, x * 2, z * 2);
    if (f === "up") return tm(1.6 + (z + 4) / 9 * 1.8, x * 2, z * 2);
    if (y < 4.5 && f !== "south") return ["vteal", Math.floor(f === "north" ? x : z) % 2 ? 3.4 : 2.2, "liso"];
    if (f === "north" || f === "south") return tm(1.8 + (10.5 - y) / 6 * 1.4 + Math.abs(x) * 0.1 + (f === "south" ? 0.4 : 0), x * 2, y);
    return tm(1.6 + (10.5 - y) / 6 * 1.6 + (z + 4) / 9 * 0.6, z * 2, y);
  }, { nome: "tronco" });
  // PEITO creme em V (ficha FRENTE): largo em cima, ponta em y ~6,3, beira serrilhada; dos lados o creme só em cima
  const BIB = V.mapa([
    "CCCCCCC",
    "CCCCCCC",
    "cCCCCCc",
    "TcCCCcT",
    "TTcCcTT",
    "TTTcTTT",
  ], -3.5, 12);
  const CB = { C: ["vcreme", 1.2], c: ["vcreme", 2.6], T: ["vteal", 2.4] };
  C("corpo", [-3.5, 6, -5.5], [7, 6, 2], (f, x, y, z) => {
    if (f === "north") return CB[BIB(x, y) || "T"];
    if (f === "up") return ["vcreme", 1];
    if (f === "down") return ["vteal", 3.4];
    if (f === "east" || f === "west") return y > 9 + (Math.floor(z) % 2 ? 0 : 1) ? ["vcreme", 2.2] : ["vteal", 2.8];
    return ["vteal", 3];
  }, { nome: "peito" });
  // GOLA (e2: plano, era caixa): as penas creme do pescoço que passam por cima da frente dos élitros com as pontas para
  // trás (ficha PERFIL: em y 10–12,5 de z −5 a +1; 3/4: a gola fofa nos ombros). 1 plano por lado em |x| 4,1
  const GOLA = [
    "CCCCC...",
    "CCCCCCCc",
    "CCCCCc..",
    "cCCCCCc.",
    ".cC.c...",
  ];
  for (const s of [-1, 1])
    // e3: em |x| 5,1 (em 4,1 ficava dentro dos élitros): as pontas deitam no lado do alto da casca
    C("corpo", [s * 5.1, 8, -5], [0, 5, 8], (f, x, y, z) => {
      const i = Math.floor(z + 5), j = Math.floor(13 - y);
      const ch = GOLA[j] && GOLA[j][i];
      if (!ch || ch === ".") return null;
      return ["vcreme", V.mix(ch === "c" ? 2.2 : 0.6 + j * 0.3 + i * 0.08, z * 2, y), "liso"];
    // c1 (crítico: de frente o plano de quina virava fio): girada Y 25° (a frente entra para o pescoço, as pontas saem
    // sobre a casca) e Z 15° (o alto deita para dentro, sobre os élitros)
    }, { nome: `gola_${s < 0 ? "d" : "e"}`, rot: V.R(0, s * 25, s * 15), pivo: [s * 5.1, 10.5, -1] });
  // FRANJA da barriga (ficha FRENTE e PERFIL: penas verde-azuladas pontudas debaixo dos élitros, dos lados): 1 plano
  // por lado em |x| 4,6, as pontas para baixo
  for (const s of [-1, 1])
    C("corpo", [s * 4.6, 2.5, -4], [0, 4, 8], (f, x, y, z) => {
      const i = Math.floor(z + 4), j = Math.floor(6.5 - y), ponta = i % 2 === 0 ? 3 : 2;
      if (j > ponta) return null;
      return ["vteal", V.mix(j === ponta ? 1.2 : 2.2 + j * 0.4, z * 2, y), "liso"];
    // c1: girada Y 30° (a frente sai para fora): de frente as pontas aparecem dos lados das pernas
    }, { nome: `franja_${s < 0 ? "d" : "e"}`, rot: V.R(0, -s * 30, 0), pivo: [s * 4.6, 4.5, -1] });
  return "corpo ok";
};
