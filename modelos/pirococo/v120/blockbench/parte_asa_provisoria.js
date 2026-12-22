// Pirococó #001 v120 (vinda da v91) — ASA PROVISÓRIA (só para ver o encaixe da armadura; NÃO é a asa do modelo, que é parte do corpo e
// vem depois). Na ficha a ombreira é a tampa do ombro, apoiada na capa de asas vermelha: sem nada embaixo ela fica
// solta no ar. Bloco liso vermelho do ombro até a cintura, um pouco aberto para fora.
window.PARTE_asa_provisoria = () => {
  const { G, C, tom } = PC, K = window.K;
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`asa_prov_${l}`, window.ARM_PAI || null, [7 * s, 39, 1], [0, 0, s * 6]);
    C(`asa_prov_${l}`, [s > 0 ? 6.5 : -12.5, 22, -4], [6, 18.5, 9.5],   // (crítico a11: topo em y 40,5 — a ombreira senta nela)
      (f, i, j, w, h) => tom("pverm", f === "up" ? 1 : f === "north" ? 1.4 + j / h : 2 + j / h), { nome: `asa_prov_${l}` });
  }
  return Cube.all.length;
};
"ok";
