// Espinhocó #011 v20 — ASA FOLHOSA: cada asa é UMA folha verde grande em plano (6 × 11), presa no ombro e deitada no
// lado do corpo, com a ponta para trás e para baixo e abrindo um pouco para fora (de frente a ficha mostra as folhas
// pendendo dos 2 lados, ±4,5…9,5 em y 3,5–13; de perfil a folha vai do ombro, z −3,5 y 15, à ponta, z +8 y 7).
// A folha aberta e a fechada são a mesma peça (lei 5): na briga o osso a ergue para fora.
// Metade clara (a de cima) e metade escura, a nervura do meio escura, a beira 1 tom abaixo.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  // e3→e4 (prancha e3: de perfil a folha ficava atrás e embaixo; na ficha ela cobre o lado do corpo, do peito à
  // traseira, z −3,5…+8): folha 7 × 13 presa mais à frente, quase deitada, de lado com 30° para a frente
  const FOLHA = ["...X...", "..XXX..", ".XXXXX.", ".XXXXX.", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", ".XXXXX.", ".XXXXX.", "..XXX..", "...X..."];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", B = [s * 6.5, 14, -2.5];   // e10: raiz 2 u para trás (o peito creme fica à frente da folha)
    G(`asa_${l}`, "peito", B);
    // e4→e5 (prancha e4: de frente a folha sumia, de quina e indo para trás; na ficha de frente ela pende dos 2 lados):
    // desce mais (a ponta para baixo e para trás), a face 35° para a frente
    // e8 (crítico: de frente a folha de quina lia pente): abre a 45° até |x| ~10 em y ~5 (de frente, pera)
    const o = V.orienta([s * 0.52, -0.45, 0.72], [s * 0.82, 0.1, -0.57]), cima = o.x[1] >= 0;   // e10: eixo 30° abaixo da horizontal, face 20° para a frente
    C(`asa_${l}`, [B[0] - 3.5, B[1], B[2]], [7, 13, 0], (f, x, y) => {
      const i = Math.floor(x - (B[0] - 3.5)), j = Math.floor(B[1] + 13 - y);
      const ch = FOLHA[j] && FOLHA[j][i];
      if (!ch || ch === ".") return null;
      const clara = cima ? i >= 4 : i < 3, nervura = i === 3;
      const beira = i === FOLHA[j].indexOf("X") || i === FOLHA[j].lastIndexOf("X") || j === 0;
      if (nervura && j > 0) return V.pl("everde", 2.2 + j * 0.08, x * 2, y);
      return V.pl("everde", (clara ? 0.2 : 1.1) + j * 0.07 + (beira ? 0.7 : 0), x * 2, y);
    }, { nome: `asa_${l}_folha`, rot: R(...o.rot), pivo: B });
  }
  return "asas ok";
};
