// Faíscocó #015 v2 — CORPO, do zero pela ficha (grade 7 px/u, 36 u): tronco creme 8 × 10 × 8 (y 7–17, z −6..+2),
// bojo do peito 6 × 7 × 3 na frente (z −10..−7: de perfil o peito passa à frente da capa), pescoço 5 × 6 × 5 com a
// frente creme e a trás escura (as costeletas descem da nuca).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 0; PC.OFF = {};
  G("faiscoco", null, [0, 0, 0]);
  G("corpo", "faiscoco", [0, 9, 0]);
  G("peito", "corpo", [0, 15, -4]);
  const cre = (t) => ["fcreme", Math.max(0, Math.min(4, t))];
  const esc = (t) => ["fescuro", Math.max(0, Math.min(4, t))];
  C("corpo", [-4, 7, -6], [8, 10, 8], (f, x, y, z) => {
    const r = 17 - y;
    if (f === "north") return cre(0.8 + Math.abs(x) * 0.25 + r * 0.12);
    if (f === "down") return cre(2.6 + Math.abs(x) * 0.12);
    if (f === "up" || f === "south") return esc(1 + r * 0.15 + Math.abs(x) * 0.15 + ((Math.floor(x / 2) + Math.floor((y + z) / 2)) % 3 === 0 ? 0.7 : 0));
    return cre(0.3 + r * 0.1 + (z + 6) * 0.1);   // e18 (crítico 4: lado cinza): o motor acende o lado a 0,6 — creme 1 tom acima
  }, { nome: "tronco", rot: R(8, 0, 0), pivo: [0, 8, -2] });
  C("peito", [-4, 9, -10], [8, 8, 4], (f, x, y, z) => {
    const r = 17 - y;
    if (f === "north") return cre(0.3 + Math.abs(x) * 0.3 + Math.max(0, r - 5) * 0.35 + (Math.floor((x + r) / 2) % 3 === 0 && r > 2 ? 0.4 : 0));
    if (f === "down") return cre(2.6);
    if (f === "up") return cre(1);
    return cre(0.1 + (z + 10) * 0.15 + r * 0.06);   // e10 (crítico 3): creme vivo nas 5 colunas da frente do lado
  }, { nome: "peito", rot: R(6, 0, 0), pivo: [0, 9, -8] });
  C("peito", [-2.5, 16, -9], [5, 6, 5], (f, x, y, z) => {
    if (f === "north") return cre(0.4 + Math.abs(x) * 0.3 + (22 - y) * 0.08);
    if (f === "south" || f === "up") return esc(1.4);
    if (f === "down") return cre(2);
    return z < -6.5 ? cre(0.8 + (z + 9) * 0.4) : esc(1.2 + (22 - y) * 0.1);
  }, { nome: "pescoco", rot: R(-6, 0, 0), pivo: [0, 16, -6.5] });
  return "corpo ok";
};
