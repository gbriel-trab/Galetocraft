// Castorocó #017 v2 — OMBROS FOLHOSOS (quadro de detalhe da ficha). e10 (crítico 3: as folhas deitadas viravam FIO de
// frente e de costas; e4/e8 "espigas") → a ficha mostra a FACE das folhas de frente, de perfil e de costas: 2 folhas
// por vista em cada ombro, saindo de baixo do bigode e caindo por cima da quina da bola.
// e12 (e10–e11: folha desenhada na diagonal dentro de um plano reto saía em escada, lia borrão/capim) → CADA FOLHA
// É UM PLANO com o desenho de folha RETO (8 × 4: raiz, nervura de 1 px, ponta), e o PLANO é que gira até a diagonal
// da ficha. Frente e costas: planos XY 0,4 u fora da bola (a de fora a 35° para baixo, a de dentro a 75°); lado:
// planos YZ 0,4 u fora da bola, a da frente descendo 40° para a frente, a de trás 35° para trás. A raiz fica debaixo
// do bigode. Metade de cima #c2c457, de baixo #a9ad3e, nervura #8c9232; nos planos de lado a rampa clara (luz 0,6).
window.PARTE_ombros = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const GRANDE = ["..XXX...", ".XXXXXX.", "VVVVVVVX", ".XXXXX.."];
  const PEQ = [".XXXX.", "VVVVVX", "..XXX."];
  const tinta = (M, i, j, rampa) => {
    const Ln = M[j]; if (!Ln || i < 0 || Ln[i] === undefined || Ln[i] === ".") return null;
    if (Ln[i] === "V") return L(rampa, i === 0 ? 2.6 : 2);
    return L(rampa, j < M.length / 2 - 0.6 ? (j === 0 ? 0 : 0.4) : 1.2);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`ombro_${l}`, "corpo", [s * 6, 16.5, -0.5]);
    // plano XY de folha: raiz em (|x| = ax, y = ay), aponta para fora (|x| cresce) e desce a graus
    const xy = (nome, M, ax, ay, z, graus) => {
      const n = M[0].length, h = M.length;
      C(`ombro_${l}`, [s > 0 ? ax : -ax - n, ay - h / 2, z], [n, h, 0], (f, x, y) =>
        tinta(M, Math.floor(Math.abs(x) - ax), Math.floor(ay + h / 2 - y), "cfolha"),
        { nome: `folha_${l}_${nome}`, rot: R(0, 0, -s * graus), pivo: [s * ax, ay, z] });
    };
    xy("frente", GRANDE, 4.6, 16.4, -6.9, 35);
    xy("frente_dentro", PEQ, 4.4, 16.8, -6.95, 75);
    xy("costas", GRANDE, 4.6, 16.4, 6.9, 35);
    xy("costas_dentro", PEQ, 4.4, 16.8, 6.95, 75);
    // plano YZ de folha no lado: raiz em (z = rz0, y = ay); dir −1 aponta para a frente, +1 para trás
    const yz = (nome, M, rz0, ay, dir, graus) => {
      const n = M[0].length, h = M.length, z0 = dir < 0 ? rz0 - n : rz0;
      C(`ombro_${l}`, [s * 8.4, ay - h / 2, z0], [0, h, n], (f, x, y, z) =>
        tinta(M, Math.floor(dir < 0 ? rz0 - z : z - rz0), Math.floor(ay + h / 2 - y), "cfolhaL"),
        { nome: `folha_${l}_${nome}`, rot: R(dir * graus, 0, 0), pivo: [s * 8.4, ay, rz0] });
    };
    yz("lado_frente", PEQ, -0.8, 16.6, -1, 40);
    yz("lado_tras", GRANDE, 0, 16.6, 1, 35);
  }
  return "ombros ok";
};
