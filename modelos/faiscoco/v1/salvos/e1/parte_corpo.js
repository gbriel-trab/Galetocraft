// Faíscocó #015 v1 — CORPO, do zero pela ficha PERFIL medida numa grade de 34 u (7,15 px/u, chão em y 0):
// peito creme grande na frente (z −10,5), ventre em y 4,5, costas e flanco de baixo marrom-escuros (as asas), pescoço
// creme na frente com a crina escura atrás. R(+θ) levanta a frente (−z).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 0; PC.OFF = {};
  G("faiscoco", null, [0, 0, 0]);
  G("corpo", "faiscoco", [0, 10, 0]);
  G("peito", "corpo", [0, 14, -4]);

  const crm = (t) => ["mcreme", Math.max(0, Math.min(4, t))];
  const esc = (t) => ["mesc", Math.max(0, Math.min(4, t))];
  const dente = (v) => (Math.floor(v) % 2 ? 0.5 : 0);

  // VENTRE 9 × 8 × 10, girado 15°: creme embaixo e na frente, marrom-escuro atrás (as asas e a cauda nascem ali)
  C("corpo", [-4.5, 4.5, -5], [9, 8, 10], (f, x, y, z) => {
    const r = 12.5 - y;
    if (f === "north") return crm(0.6 + Math.abs(x) * 0.18 + r * 0.08);
    if (f === "down") return z < 1 + dente(x) ? crm(1.4 + Math.abs(x) * 0.15) : esc(1.4 + (z - 1) * 0.15);
    if (f === "up") return esc(1 + Math.abs(x) * 0.12);
    if (f === "south") return esc(1.6 + r * 0.1 + dente(x + y) * 0.4);
    return z < -1 + dente(y) - r * 0.25 ? crm(0.8 + (z + 5) * 0.3 + r * 0.06) : esc(1 + r * 0.12 + dente(z + y) * 0.4);
  }, { nome: "barriga", rot: R(15, 0, 0), pivo: [0, 9, 0] });

  // PEITO 8 × 10 × 7, girado 20°: o ovo creme da ficha, à frente e mais alto
  C("peito", [-4, 8, -10.5], [8, 10, 7], (f, x, y, z) => {
    const r = 18 - y;
    if (f === "north") return crm(0.2 + Math.abs(x) * 0.2 + r * 0.07 + ((Math.floor(x + 4) + Math.floor(r / 3)) % 3 === 0 && Math.floor(r) % 3 === 2 ? 0.5 : 0));
    if (f === "south") return esc(1.4);
    if (f === "up") return crm(1 + (z + 10.5) * 0.2);
    if (f === "down") return crm(1.8);
    return z < -6 + dente(y) * 0.5 ? crm(0.6 + (z + 10.5) * 0.3 + r * 0.05) : esc(1.2 + r * 0.1);
  }, { nome: "peito", rot: R(20, 0, 0), pivo: [0, 13, -7] });

  // PESCOÇO 5 × 7 × 5: frente creme, atrás a crina marrom-escura (ficha: penas escuras da nuca até a capa)
  C("peito", [-2.5, 16, -10.5], [5, 7, 5], (f, x, y, z) => {
    const r = 23 - y;
    if (f === "north") return crm(0.2 + Math.abs(x) * 0.2 + r * 0.05);
    if (f === "south") return esc(1.2 + r * 0.1);
    if (f === "up" || f === "down") return z < -8 ? crm(1) : esc(1.4);
    return z < -8 + dente(y) * 0.5 ? crm(0.6 + (z + 10.5) * 0.35) : esc(0.8 + r * 0.12 + dente(z + y) * 0.4);
  }, { nome: "pescoco", rot: R(-10, 0, 0), pivo: [0, 16, -8] });

  // CRINA escura da nuca: plano 6 × 8 atrás do pescoço, pontas em dente caindo sobre a capa
  const CRINA = ["XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "X.XX.X", "X..X.."];
  C("peito", [-3, 15, -5.4], [6, 8, 0], (f, x, y) => {
    const i = Math.floor(x + 3), j = Math.floor(23 - y), L = CRINA[j];
    if (!L || L[i] !== "X") return null;
    return V.pl("mesc", 0.6 + j * 0.15 + (Math.floor(i / 2) % 2) * 0.5, i, j);
  }, { nome: "crina", rot: R(-12, 0, 0), pivo: [0, 23, -5.4] });
  return "corpo ok";
};
