// Axococó #008 v20 — TRONCO: ovo em 2 blocos que sobem e afinam (lavanda), com a BARRIGA creme em oval pintada na
// frente (forma dominante, ficha FRENTE: oval de y ~3,5 a ~10, ~10 u de largura).
// ESCALA (lei 1): 1,15 bloco × 16 × 1,25 = 23 u do chão ao alto da crista. Medidas da ficha (px/u 10):
//   frente: corpo ±6,5 (y 3–9), ±5,5 (y 9–12); cabeça ±5 (y 11–19); perfil: barriga até z −7 (y 9), costas z +4.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  G("axococo", null, [0, 0, 0]);
  G("corpo", "axococo", [0, 6, 0]);
  // barriga: oval creme na frente (centro (0, 6,8), raios 5,2 × 4,6), que dobra 1–2 tx para os lados; o resto lavanda,
  // as costas 1 tom mais escuras (aroxo no pé das costas)
  const OVAL = (x, y) => Math.hypot(x / 5.2, (y - 6.8) / 4.6);
  const pele = (zFrente) => (f, x, y, z) => {
    if (f === "down") return ["alav", 3.2];
    if (f === "north") {
      const r = OVAL(x, y);
      if (r < 1) return ["acreme", 1.2 + 1.2 * r * r];
      return ["alav", 1.8 + 0.8 * (Math.abs(x) / 6.5) ** 2];
    }
    // c1 (crítico: de perfil a barriga sumia): o creme dobra 3 tx nos lados, arredondado em cima e embaixo
    const rb = Math.abs((y - 6.8) / 4.6);
    if ((f === "east" || f === "west") && rb < 0.95 && z < zFrente + 3 - 1.6 * rb * rb) return ["acreme", z < zFrente + 1.5 ? 2.2 : 2.6];
    if (f === "up") return ["alav", 1.4];
    if (f === "south") return V.FAIXA(x, y) || (y < 5 ? ["aroxo", 1.4] : ["alav", 2.8]);
    return ["alav", 2 + 0.6 * ((z - zFrente) / 11)];
  };
  C("corpo", [-6.5, 3, -7], [13, 7, 11], pele(-7), { nome: "corpo_baixo" });
  C("corpo", [-5.5, 10, -6], [11, 2, 9], pele(-6), { nome: "corpo_alto" });
  return "corpo ok";
};
