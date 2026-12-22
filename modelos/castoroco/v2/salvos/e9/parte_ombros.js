// Castorocó #017 v2 — OMBROS FOLHOSOS (detalhe da ficha). e4 (e2/e3: folhas deitadas no ombro sumiam de frente e
// liam palha): de frente a ficha mostra a FACE das folhas — 2 por ombro sobre a quina do peito (uma para fora e para
// baixo até |x| 12,5 / y 12,5, outra para baixo e para dentro sobre o peito) e 1 atrás (de costas). Planos XY em pé
// 0,2 u à frente (ou atrás) do corpo, girados no próprio plano (Z) e abertos para trás (Y) acompanhando o ombro.
window.PARTE_ombros = function () {
  const { G } = PC, { C, R } = V;
  // folha deitada ao longo de +x: 9 de comprimento (base → ponta) × 5 de largura, nervura escura no meio
  // e9 (crítico 2: "espigas espetadas até |x| 13"): folha 7 × 4 com ponta aguda, plano DEITADO (XZ) rente ao ombro,
  // caindo 25° para fora (ponta em |x| ≈ 10), uma para a frente e uma para trás; metade clara #c2c457, base #a9ad3e,
  // metade de baixo #8c9232, só a nervura central #5f6a22
  const FOLHA = ["..XXX..", "VVVVVVX", "XXXXXX.", ".XXX..."];
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const pinta = (f, i, j) => {
    const Ln = FOLHA[j]; if (!Ln || Ln[i] === undefined || Ln[i] === ".") return null;
    if (f === "down") return L("cfolha", 3);
    if (Ln[i] === "V") return L("cfolha", 3);
    return L("cfolha", j === 0 ? 0 : j === 1 ? 1 : j === 2 ? 1.6 + (i > 3 ? 0.4 : 0) : 2.2);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`ombro_${l}`, "corpo", [s * 5, 16.5, -2]);
    const folha = (nome, z0, ry) => C(`ombro_${l}`, [s > 0 ? 4.2 : -11.2, 16.5, z0], [7, 0, 4], (f, x, y, z) => {
      const i = s > 0 ? Math.floor(x - 4.2) : Math.floor(-4.2 - x), j = Math.floor(z - z0);
      return pinta(f, i, j);
    }, { nome: `folha_${l}_${nome}`, rot: R(0, ry, -s * 25), pivo: [s * 4.2, 16.5, z0 + 2] });
    folha("frente", -6, s * 25);
    folha("tras", -1, -s * 25);
  }
  return "ombros ok";
};
