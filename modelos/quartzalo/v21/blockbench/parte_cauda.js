// Quartzaló #013 v20 — CAUDA: o leque grande de galo em foices (ficha 013: ~6 foices alternando marrom e creme, que
// sobem da garupa até a altura da cabeça e caem em arco para trás). Cada foice é um plano de perfil 4 × L, girado em X
// (− sobe) em leque de 0° a −75°, com a ponta curvando para baixo pintada no mapa.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 9, 2]);
  // e2→e3 (prancha e2: as foices retas liam vassoura e o creme na sombra lia cinza): cada foice é um ARCO pintado num
  // plano 8 × L (sobe da raiz, faz a curva a ~45 % e cai na ponta), grossura 3 → 1; creme na luz (tom 0–1)
  const dentro = (L, k, r) => {
    const u = k / (L - 1), c = 6.5 - 18 * (u - 0.45) * (u - 0.45), g = 5.2 - 1.6 * u;   // v4 (crítico v3: lâminas finas liam peru): foice LARGA 5 → 3,5 u   // v21: arco mais alto (plano 10)   // e8: sem serrilhado de 1 px   // e4: mais grossa (e3 lia arame pontilhado)
    return Math.abs(r + 0.5 - c) < g / 2 + 0.1;
  };
  const pena = (L, cor) => (f, x, y, z) => {
    const k = Math.floor(z - 2), r = Math.floor(y - 5);
    if (k < 0 || k >= L || !dentro(L, k, r)) return null;
    const cima = !dentro(L, k, r + 1), baixo = !dentro(L, k, r - 1);
    if (k < 2) return ["mroxo", 2.4, "liso"];                       // a raiz marrom sai do corpo
    if (cima) return [cor, 0, "liso"];
    if (baixo) return [cor, cor === "mlilas" ? 1.4 : 3, "liso"];
    return [cor, (cor === "mlilas" ? 0.2 : 1.3) + k * 0.04, "liso"];
  };
  // [x, giro X (− sobe), giro Y (abre o leque para os lados, visto de costas), comprimento, rampa]
  // e9 (crítico e8: o leque radial lia peru): as 3 de cima 20–30° acima da horizontal para trás, as 3 de baixo caindo
  // 30–55°, abertura lateral pequena (±5–12,5°), creme pêssego claro
  const FOICES = [
    // v21 (ficha: a cauda é do tamanho do corpo + pescoço; as foices de cima sobem acima das costas e caem em cascata
    // até perto do chão): mais compridas, 2 mais altas
    // v4 (crítico v3): 5 foices largas sobrepostas, arqueando para trás e caindo, abertas ±25° (massa de costas),
    // creme por fora e por cima
    [0.4, -40, 25, 18, "mlilas"], [-0.4, -40, -25, 18, "mlilas"], [0, -27.5, 0, 18, "mroxo"],   // v4b: o arco sobe acima das costas antes de cair
    [0.3, -10, 12.5, 16, "mlilas"], [-0.3, 5, -12.5, 15, "mroxo"],
  ];
  FOICES.forEach(([x, rx, ry, L, cor], n) =>
    C("cauda", [x, 5, 2], [0, 10, L], pena(L, cor), { nome: `cauda_${n}`, rot: R(rx, ry, 0), pivo: [x, 9, 2] }));
  return "cauda ok";
};
