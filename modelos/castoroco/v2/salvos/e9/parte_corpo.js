// Castorocó #017 v2 — CORPO, do zero pela ficha (grade 1 u = 8 px, 28 u): bola larga e baixa em 3 caixas — base
// 12 × 1 × 11 (y 2–3), meio 19 × 8 × 15 (y 3–11, |x| 9,5, z −8,5..6,5: de frente a barriga é a parte mais larga),
// alto 16 × 6 × 12 (y 11–17). Pintura da ficha: babador marrom-escuro em V com pontas no peito, barriga creme em
// 2 lóbulos (o bico do babador desce no meio até y ≈ 7), lados marrons, capa escura nas costas com pontas.
// Penugem de baixo dos lados em plano (pontas da ficha de frente em |x| 9–10, y 1,5–4).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 0; PC.OFF = {};
  G("castoroco", null, [0, 0, 0]);
  G("corpo", "castoroco", [0, 6, 0]);
  const cl = t => Math.max(0, Math.min(4, t));
  const M = t => ["cmarrom", cl(t)], E = t => ["cescuro", cl(t)], K = t => ["ccreme", cl(t)];
  const serra = v => (((Math.floor(v) % 2) + 2) % 2);
  // e9 (crítico 2: caixote em degraus, creme em "fralda" com escorridos): creme só em |x| ≤ 6, 2 lóbulos até y 10,5,
  // borda lisa; babador #583026 em V com 5 pontas de 2 px (a do meio em y 8); de frente |x| 6–10,5 é laranja da asa
  const fundoBab = x => { const ax = Math.abs(x), zig = Math.abs(((ax + 1.2) % 2.4) - 1.2); return 8 + ax * 0.4 + zig * 1.2; };
  const creme = (x, y) => Math.abs(x) < 6 - Math.max(0, 4.5 - y) * 0.8 && y < Math.min(fundoBab(x), 10.8 - 0.04 * x * x);
  const bab = (x, y) => !creme(x, y) && Math.abs(x) < 5.5 - Math.max(0, y - 14) * 0.5 && y >= fundoBab(x) - 0.01 && y < 17.5;
  const barriga0 = (x, y) => {
    // e8 (crítico 1: creme em faixa de 17 % = "fralda"): os 2 lóbulos sobem até y ≈ 11, o bico do babador desce a y ≈ 8
    const topo = 11.4 - 0.06 * x * x - Math.max(0, 3.4 - Math.abs(x - 0.3) * 0.85) - serra(x) * 0.7;
    return y < topo && Math.abs(x) < 7.4 - Math.max(0, 4.5 - y) * 1.1;
  };
  const babador = (x, y) => !barriga(x, y) && Math.abs(x - 0.3) < Math.min(5, (y - 5.8) * 0.62) + serra(y) * 0.6;   // e3: no alto só |x| ≤ 5
  // e2 (e1 lia caixote): a frente escurece para as beiradas (|x|² e alto/baixo), o bojo da barriga sai 1 u à frente
  const redondo = (x, y) => 1.3 * (x / 9.5) * (x / 9.5) + Math.max(0, 5 - y) * 0.18 + Math.max(0, y - 14.5) * 0.2;
  const frente = (x, y, base) => creme(x, y) ? K(0.6 + Math.abs(x) * 0.1 + Math.max(0, 5 - y) * 0.25)
    : bab(x, y) ? E(2 + Math.max(0, y - 13) * 0.1) : Math.abs(x) > 6 && y > 4.5 && y < 11.5 ? ["claranja", 1 + Math.max(0, 6.5 - y) * 0.15]
    : M(base + redondo(x, y));
  const barriga = creme;
  // e5 (e3/e4: caixote — ombro reto em y 12,5 e lados retos): BLOCOS EMPILHADOS como o Snorlax, subindo e afinando
  // pela silhueta da ficha de frente (|x| 6 → 8 → 11 com as asas → 8,5 → 6,5) e de perfil (z −5,5 → −9,5 no bojo
  // → −6,5 no alto); o lado do meio é a asa
  const caixa = (de, tam, nome, base) => C("corpo", de, tam, (f, x, y, z) => {
    if (f === "north") return frente(x, y, base);
    if (f === "east" || f === "west") return z < de[2] + 1.5 && barriga(x * 0.7, y) ? K(1.6) : z > 1.5 + serra(y) * 0.8 && y > 11 ? E(1.3 + (17 - y) * 0.08) : M(1.4 + (y < 5 ? 0.6 : 0) + (y > 14 ? -0.3 : 0));
    if (f === "south") return y > 11 + Math.abs(x) * 0.45 + serra(x) * 1 ? E(1.2 + (17 - y) * 0.1)   /* e9: capa escura em V até y 11 (ficha de costas) */ : M(1.5 + (y < 5 ? 0.6 : 0) + (x / 9.5) * (x / 9.5));
    if (f === "up") return babador(x, y) && z < de[2] + 2 ? E(1) : M(0.7 + (x / 9.5) * (x / 9.5));
    return z < -3 && barriga(x, 4) ? K(2.8) : M(3);
  }, { nome });
  caixa([-6, 2.5, -5.5], [12, 1, 10], "tronco_base", 1.4);
  caixa([-7.5, 3, -7.5], [15, 2, 13], "tronco_baixo", 1.2);   // e9 (crítico 2): 19 virou caixote; a bola é mais larga em y 5–11 (com a asa)
  caixa([-7.5, 4.5, -8.5], [15, 7, 15], "tronco", 1);
  caixa([-6.5, 4.5, -9.5], [13, 6, 1], "tronco_bojo", 0.8);
  caixa([-8.5, 11.5, -7.5], [17, 3, 13], "tronco_alto", 0.9);
  caixa([-5.5, 14.5, -6.5], [11, 3, 11], "tronco_ombro", 0.9);   // e8: 13 → 11, o alto fecha em bola
  // e5: a penugem de lado saiu (as pontas da asa já fazem a beira de baixo)
  return "corpo ok";
};
