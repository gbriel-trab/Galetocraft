// Morcegalo #010 v20 — CAUDA: 3 penas magenta em folha (planos de perfil), saindo de baixo da capa atrás (y 7,5,
// z 2) e abrindo em leque para trás e para baixo; de costas as 2 de lado cruzam em V (ficha COSTAS).
// Ficha PERFIL (9,93 px/u): a maior vai de (z 2,3; y 8) até a ponta (z 8,8; y 4), a de baixo até (z 6; y 2,7).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 7.5, 2]);
  // folha 7 × 3 (k da base para a ponta, j de cima para baixo): a nervura do meio escura, a beira de cima clara, a base
  // roxa (sai de baixo da capa)
  // c1 (crítico: leque chapado com ~22 % da altura; a ficha tem 3 penas separadas com ~30 %): cada pena +3 u e o leque
  // de 15° a 50°, com vão entre as pontas
  const FOLHA = ["....XXX...", "XXXXXXXXXX", "XXXXXXXXX.", "....XXX..."];   // c8: foice (base 2, meio 4, ponta 1–2)
  const pena = (comp) => (f, x, y, z) => {
    const k = Math.floor(z - 2), j = Math.floor(9.5 - y);
    const L = comp === 10 ? FOLHA : FOLHA.map((r) => r.slice(0, 2) + r.slice(3));
    const ch = L[j] && L[j][k];
    if (!ch || ch === ".") return null;
    if (k < 1) return V.pl("mroxo", 3, z * 2, y);
    if (j === 2 && k < 3) return V.pl("mrosa", 3.1 - k * 0.12, z * 2, y);   // c7: a nervura só na base (inteira lia tábua)
    return V.pl("mrosa", j === 0 ? 0.6 + (k < 3 ? 0.7 : 0) + k * 0.05 : 1.9 + k * 0.1, z * 2, y);
  };
  // c6→c7 (crítico 3: de perfil o leque lia tábua/vassoura): o leque passa para o plano do perfil, 5° / 30° / 55°, os
  // lados só 12,5°: 3 pontas separadas de perfil
  const PENAS = [[0.5, -10, 7.5, 10, "cima"], [-0.5, 20, -7.5, 10, "meio"], [0, 50, 0, 9, "baixo"]];   // c8: a de cima sobe ~10°
  for (const [x, rx, ry, comp, nm] of PENAS)
    C("cauda", [x, 5.5, 2], [0, 4, comp], pena(comp), { nome: `cauda_${nm}`, rot: R(rx, ry, 0), pivo: [x, 7.5, 2] });
  return "cauda ok";
};
