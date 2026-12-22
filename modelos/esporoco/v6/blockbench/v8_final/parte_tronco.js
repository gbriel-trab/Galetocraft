// Esporocó #003 v6 — TRONCO (v8: proporções refeitas depois da 1ª nota do revisor — a v7 lia "gnominha de capa").
// A linha em S da ficha, de lado: PEITO à frente, PESCOÇO longo voltando para trás, cabeça por cima.
//   ventre 8 × 5 × 8 (verde-médio)  →  torso 10 × 9 × 10  →  peito creme em CUNHA 6 × 8 × 2 inclinado 18° (o alto é o
//   ponto mais avançado do corpo)  →  pescoço creme 4 × 7 × 4 inclinado 22° para trás.
// Rosto, pescoço e peito formam uma peça creme contínua, do queixo à ponta do babador (1 tufo em V recortado).
// As asas (parte_asas.js) cobrem os lados do torso; a juba (parte_crina.js) cobre as costas.
window.PARTE_tronco = () => {
  const { G, C, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);     // coluna a partir da frente, nas faces de lado

  const ventre = (f, i, j, w, h) => {
    if (f === "down") return tom("vesc", 4);
    if (f === "up") return tom("vmed", 3);
    if (f === "north") return tom("vmed", j < 2 ? 3 : 2);             // sombra do tufo do peito em cima
    return tom("vesc", j < 3 ? 2 : 3);
  };
  const torso = (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (f === "north") return (i >= 2 && i < w - 2) ? tom("cre", 3) : tom("vesc", 2);   // atrás da cunha do peito
    return tom("vesc", j < 5 ? 2 : 3);
  };
  // peito: cunha creme LISA (pontinhos liam "botões" e 2 marcas simétricas viravam uma "carinha"); luz no alto,
  // 1 linha de sombra na base
  const peito = (f, i, j, w, h) => {
    if (f === "up") return tom("cre", 1);
    if (f === "down") return tom("cre", 3);
    if (f === "north") {
      if (j === 0) return tom("cre", 0);
      return tom("cre", j >= h - 1 ? 2 : 1);
    }
    return tom("cre", 2);
  };
  // 6 × 4: UM tufo em V (linha 0 colada na base do peito)
  const TUFO = ["cccccc", ".cccc.", "..cc..", "..d..."];
  const tufo = (f, i, j) => {
    const ch = TUFO[j] && TUFO[j][i];
    if (!ch || ch === ".") return null;
    return tom("cre", ch === "d" ? 2 : 1);
  };
  const pescoco = (f, i, j, w, h) => {
    if (f === "north") return tom("cre", j < 2 ? 2 : 1);              // sombra do queixo e da barbela em cima
    if (f === "south") return tom("crina", 3);
    if (f === "up" || f === "down") return tom("cre", 2);
    return tom("cre", col(f, i, w) < 3 ? 2 : 3);                      // de lado: 1 tom abaixo da frente
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 13, 0]);
  C("corpo", [-4, 10, -3], [8, 5, 8], ventre, { nome: "ventre" });
  C("corpo", [-5, 14, -6], [10, 9, 10], torso, { nome: "torso" });
  C("corpo", [-3, 15, -8], [6, 8, 2], peito, { nome: "peito", rot: [18, 0, 0], pivo: [0, 15, -7] });
  C("corpo", [-3, 11, -8.2], [6, 4, 0], tufo, { nome: "peito_tufo" });
  // v8b: o pescoço nasce do alto do peito e sobe 30° para trás até a cabeça (a linha em S fica contínua)
  C("corpo", [-2, 21, -10], [4, 8, 4], pescoco, { nome: "pescoco", rot: [-30, 0, 0], pivo: [0, 21, -8] });
  return Cube.all.length;
};
"ok";
