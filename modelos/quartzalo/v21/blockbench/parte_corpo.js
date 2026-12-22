// Quartzaló #013 v21 — CORPO (refeito: dono 06/12 "está nada a ver, tem muito a melhorar"; a v20 herdava a capa e o
// tronco do Morcegalo e lia bloco escuro). Ficha 013: galo ESGUIO e alto — pernas ~40 % da altura, corpo em ovo
// inclinado, PEITO CREME grande que sobe pela frente do pescoço até o bico, CRINA marrom de penas pontudas caindo da
// nuca sobre as costas e os ombros.
// Coordenadas do script: o chão no 0 só para os pés; tudo o mais sobe PC.DY (pernas longas).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 5;   // v2: 1 u das pernas vai para o pescoço
  PC.OFF = { cabeca: [0, 5, -3], maxila: [0, 5, -3], barbela: [0, 5, -3], crista: [0, 5, -3], palpebra_d: [0, 5, -3], palpebra_e: [0, 5, -3], orelha_d: [0, 5, -3], orelha_e: [0, 5, -3] };
  G("quartzalo", null, [0, 0, 0]);
  G("corpo", "quartzalo", [0, 5, 0]);
  G("peito", "corpo", [0, 15, -1]);
  G("gravata", "peito", [0, 16, -6.5]);   // osso vazio (as animações do molde o citam)

  const marrom = (t) => ["mroxo", Math.max(0, Math.min(4, t))];
  const creme = (t) => ["mlilas", Math.max(0, Math.min(4, Math.round(t * 2) / 2)), "liso"];
  // TRONCO em 2 caixas (o ovo): embaixo 5 × 4 × 7, em cima 6 × 5 × 7; a frente creme, lados e costas marrons com a
  // luz em cima; o creme dobra a quina da frente nos lados (1–2 colunas)
  const tronco = (y1, zf) => (f, x, y, z) => {
    const r = y1 - y;
    if (f === "north") { const v = Math.abs(x) < 3 - (y1 - y) * 0.35 + (Math.floor(y) % 2) * 0.5; return v ? creme(0.6 + Math.abs(x) * 0.3 + r * 0.1) : marrom(1.2 + r * 0.2); }   // v4: V creme com a divisa serrilhada
    if (f === "up") return z < zf + 1.5 ? creme(1.2) : marrom(0.8 + Math.abs(x) * 0.25);
    if (f === "down") return z < zf + 2 ? creme(2.4) : marrom(3.2);
    if (f === "south") return marrom(1.8 + r * 0.25);
    const k = z - zf;
    if (k < 1.5) return creme(1.4 + r * 0.15);
    return marrom(1 + r * 0.25 + (k > 5.5 ? 0.6 : 0) + Math.floor(k) % 2 * 0.3);
  };
  C("corpo", [-2.5, 6, -3], [5, 4, 7], tronco(10, -3), { nome: "corpo_baixo" });
  C("peito", [-3, 10, -4], [6, 5, 7], tronco(15, -4), { nome: "corpo_alto", rot: R(-12.5, 0, 0), pivo: [0, 10, 0] });   // v2: o peito sobe (ovo inclinado)
  // v4 (crítico v3: o papo em bloco lia avental): sem papo; o creme é o V pintado no tronco e no pescoço
  // PESCOÇO 3 × 5 × 3: creme na frente (o creme sobe até o bico), marrom atrás, levemente para a frente
  C("peito", [-1.5, 14, -5.5], [3, 9, 3], (f, x, y, z) => {
    if (f === "north") return creme(0.4 + Math.abs(x) * 0.5 + (23 - y) * 0.1);
    if (f === "east" || f === "west") return z < -4 ? creme(1.4) : marrom(1.4 + (23 - y) * 0.15);
    return f === "south" ? marrom(1.8) : marrom(2.4);
  }, { nome: "pescoco", rot: R(-10, 0, 0), pivo: [0, 14, -3.5] });

  // CRINA (hackles): penas marrons pontudas caindo da nuca. 1 plano de costas 6 × 9 sobre o alto das costas e 1 plano
  // por lado 5 × 8 ao lado do pescoço; as pontas de baixo serrilhadas (1 pena = 2 colunas), mais escuras na raiz
  const CRINA_T = [
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "X.XXX.",
    "X..X..",
    "...X..",
  ];
  C("peito", [-3, 13, 0.6], [6, 9, 0], (f, x, y) => {
    const i = Math.floor(x + 3), j = Math.floor(22 - y), L = CRINA_T[j];
    if (!L || L[i] !== "X") return null;
    const ponta = !CRINA_T[j + 1] || CRINA_T[j + 1][i] !== "X";
    if (f === "south") return marrom(ponta ? 2.6 : 0.6 + j * 0.2 + (i % 2) * 0.4);
    return marrom(2.8);
  }, { nome: "crina_costas", rot: R(20, 0, 0), pivo: [0, 22, 0.6] });
  const CRINA_L = [
    "XXXXX",
    "XXXXX",
    "XXXXX",
    "XXXXX",
    "XXXXX",
    ".XXXX",
    ".X.XX",
    "...X.",
  ];
  for (const s of [-1, 1])
    C("peito", [s * 1.6, 14, -3.5], [0, 8, 5], (f, x, y, z) => {
      const k = Math.floor(z + 3.5), j = Math.floor(22 - y), L = CRINA_L[j];
      if (!L || L[k] !== "X") return null;
      const ponta = !CRINA_L[j + 1] || CRINA_L[j + 1][k] !== "X";
      return marrom(ponta ? 2.4 : 0.8 + j * 0.2 + (k === 0 ? 0.6 : 0) + (k % 2) * 0.3);
    }, { nome: `crina_${s < 0 ? "d" : "e"}`, rot: R(0, s * 10, s * 10), pivo: [s * 1.6, 22, -1] });
  return "corpo ok";
};
