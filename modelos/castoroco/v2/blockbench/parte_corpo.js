// Castorocó #017 v2 — CORPO. e10 (críticos 1–3 deram 4: "caixote em degraus", "faixa + gravata + fralda") → refeito
// como as aves REDONDAS do Cobblemon (estudo de 07/12 no render: Spheal = 1 caixa 14³, Natu 8 × 7 × 8, Jigglypuff 1
// caixa, Rowlet 13 × 11 × 12 + cintura): a BOLA é 1 CAIXA 16 × 15 × 13 (y 2–17, |x| 8, z −6,5..6,5). A redondeza vem
// da pintura (escurece para as beiradas) e das peças que quebram a silhueta (folhas, asas, bigode, cauda); a cabeça
// afunda 2 u na bola (nada de prateleira de ombro: as folhas cobrem a quina).
// Pintura pela ficha de frente: babador marrom-escuro em V (5 pontas, a do meio em y 7,5), barriga creme em 2 lóbulos
// (|x| ≤ 6, y 2,5–10,2) sem costura, lados marrons, laranja da asa em |x| > 6,5; de lado a barriga dobra a quina;
// de costas a capa escura em V com pontas até y ~12.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  PC.DY = 0; PC.OFF = {};
  G("castoroco", null, [0, 0, 0]);
  G("corpo", "castoroco", [0, 6, 0]);
  const cl = t => Math.max(0, Math.min(4, t));
  const M = t => ["cmarrom", cl(t)], E = t => ["cescuro", cl(t)], K = t => ["ccreme", cl(t)];
  const Ol = t => ["claranja", cl(t), "liso"];
  const fr = v => v - Math.floor(v);
  // borda de baixo do babador: V (sobe 1,05 por u) com dentes de serra a cada 2,4 u (a ponta de cada dente para baixo)
  const fundoBab = x => { const a = Math.abs(x); return 7.5 + a * 1.05 + fr((a + 0.6) / 2.4) * 1.5; };
  const creme = (x, y) => {
    const a = Math.abs(x);
    if (y < 2 || a > (y < 3 ? 3 : y < 4 ? 4.5 : y < 5 ? 5.5 : 6)) return false;   // e19: fundo em U (crítico 6)
    return y < Math.min(fundoBab(x), 10.3 - 0.05 * x * x);
  };
  const bab = (x, y) => !creme(x, y) && y >= fundoBab(x) && Math.abs(x) < 6.6 - Math.max(0, 15 - y) * 0.12;
  // e29 (crítico 12 = 4,0: "caixote/poltrona, largo em cima e reto embaixo; a ficha é BOLA"; e "o peito #5a2a1e chapado
  // sai quase preto — na ficha o peito é o MESMO marrom do corpo, o V e a capa são só CONTORNO"): a bola em 3 caixas —
  // PÉ 16 × 3 × 13 (y 2–5), BARRIGA 22 × 9 × 16 (y 5–14), OMBRO 18 × 4 × 13 (y 14–18); de frente, ficha × modelo:
  // y 6 = 23 · y 8 = 25 · y 10–12 = 26 (com a asa colada em |x| 11–13) · y 14 = 23,7 · y 18 = 20. O babador e a capa:
  // contorno serrilhado de 1 px #5a2a1e (5 pontas na frente, 3 atrás) sobre o mesmo marrom
  const capaB = (a) => Math.min(11.5 + 0.917 * a, 13.5 + 1.2 * Math.abs(a - 4));   // beira de baixo da capa (a ≤ 6)
  const laranja = (x, y) => Math.abs(x) > 7.4 - fr(y / 2) * 0.8 && y > 4 && y < 15;
  const corpo = (u, v) => M(1 + V.traco(Math.floor(u + 20), Math.floor(v + 20)) * 0.6);
  const frente = (x, y) => {
    const a = Math.abs(x), fb = fundoBab(x);
    if (creme(x, y)) return K(0.5 + a * 0.08 + Math.max(0, 5 - y) * 0.3);
    if (a < 6.6 && y >= fb && y < fb + 1) return M(4);                   // contorno do V do babador
    if (laranja(x, y)) return Ol(1 + Math.max(0, 7 - y) * 0.2 + (a > 9 ? 0.4 : 0));
    return corpo(x, y);
  };
  const costas = (x, y) => {
    const a = Math.abs(x);
    if (a <= 6 && y >= capaB(a) && y < capaB(a) + 1) return M(4);         // contorno da capa em V
    return corpo(x, y);
  };
  // lado: a barriga creme dobra a quina da frente embaixo, o resto marrom 0,5 tom mais claro (luz 0,6 do motor)
  const lado = (y, z, zf) => {
    if (z < zf + 1.6 && y > 2.6 && y < 9.6) return K(0.2 + Math.max(0, 4.5 - y) * 0.3);
    return M(0.5 + V.traco(Math.floor(z + 20), Math.floor(y)) * 0.5 + Math.max(0, 4 - y) * 0.3);
  };
  const mk = (zf) => (f, x, y, z) => {
    if (f === "north") return frente(x, y);
    if (f === "south") return costas(x, y);
    if (f === "east" || f === "west") return lado(y, z, zf);
    if (f === "up") return corpo(x, z);
    return M(2.4);
  };
  C("corpo", [-8, 2, -6.5], [16, 3, 13], mk(-6.5), { nome: "tronco_pe" });
  C("corpo", [-11, 5, -8], [22, 9, 16], mk(-8), { nome: "tronco" });
  C("corpo", [-9, 14, -6.5], [18, 4, 13], mk(-6.5), { nome: "tronco_topo" });
  return "corpo ok";
};
