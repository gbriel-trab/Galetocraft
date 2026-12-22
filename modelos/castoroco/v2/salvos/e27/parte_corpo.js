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
  const laranja = (x, y) => Math.abs(x) > 6.6 - fr(y / 2) * 0.8 && y > 3.5 && y < 13.5;
  // e25 (crítico 9: "geladeira marrom"; a ficha de frente é PERA, larga embaixo): 2 caixas empilhadas — BASE 18 × 9 × 15
  // (y 2–11, |x| 9, z −7,5..7,5) e TOPO 14 × 6 × 12 (y 11–17, |x| 7, z −6..6); a cabeça afunda 2 u no topo. Mesmo
  // pintor nas 2 (a frente pinta por x, y); hw = meia largura, zf = frente da caixa
  const mk = (hw, zf, base) => (f, x, y, z) => {
    const borda = 1.1 * (x / hw) * (x / hw) + Math.max(0, 4 - y) * 0.25;   // a bola escurece para as beiradas
    if (f === "north") {
      if (y < 4 && Math.abs(x) > hw - 2.5) return E(2.4);   // quinas de baixo escuras
      if (creme(x, y)) return K(0.5 + Math.abs(x) * 0.08 + Math.max(0, 5 - y) * 0.3);
      if (bab(x, y)) return E(1.6 + (Math.abs(x) > 4 ? 0.4 : 0));
      if (laranja(x, y)) return Ol(1 + Math.max(0, 7 - y) * 0.2 + (Math.abs(x) > 7.5 ? 0.4 : 0));
      return M(1.2 + borda);
    }
    if (f === "east" || f === "west") {
      if (y < 4 && Math.abs(z) > 5.5) return E(2.4);
      // o lado clareia (o motor escurece o lado a 0,6): creme da barriga dobrando a quina da frente, capa atrás
      if (z < zf + 1.9 + Math.max(0, y - 8) * 0.6 && y > 2.6 && y < 9.6) return K(0.2 + Math.max(0, 4.5 - y) * 0.3);
      if (z > 2.5 + fr(y / 2) * 1.2 && y > 12) return E(1 + (17 - y) * 0.06);
      return M(0.5 + Math.max(0, 4 - y) * 0.3 + Math.max(0, z - 3) * 0.12 + Math.max(0, y - 14.5) * 0.35);
    }
    if (f === "south") {
      const capa = y > 11.6 + Math.abs(x) * 0.3 + fr((Math.abs(x) + 0.5) / 2.2) * 1.4;
      return capa ? E(1 + (17 - y) * 0.08) : M(1.3 + 1.1 * (x / hw) * (x / hw));
    }
    // o degrau da pera (em cima da base, na frente do topo) continua a pintura da frente
    if (f === "up" && base && z < -6) return mk(hw, zf, base)("north", x, 10.9, zf);
    if (f === "up") return M(0.6 + (x / hw) * (x / hw) * 0.8);
    return M(2.4 + Math.abs(x) * 0.1 + Math.abs(z) * 0.06);
  };
  // e26 (crítico 10: a base abria em SAIA a ±13; a ficha de costas é OVO — ±8,5 em y 5, a asa em |x| 7–12 em y 7–15):
  // base 17 (±8,5) e topo 15 (±7,5, encosta na asa)
  C("corpo", [-8.5, 2, -7.5], [17, 9, 15], mk(8.5, -7.5, true), { nome: "tronco" });
  C("corpo", [-7.5, 11, -6], [15, 6, 12], mk(7.5, -6, false), { nome: "tronco_topo" });
  return "corpo ok";
};
