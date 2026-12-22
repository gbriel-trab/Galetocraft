// Esporocó #003 v6 — TRONCO. Ave esguia de peito estufado (ficha: o peito é o ponto mais à frente do corpo).
// Silhueta em degraus, de baixo para cima:
//   ventre 10 × 6 × 9 (verde-médio)  →  torso 12 × 10 × 12  →  peito creme 8 × 7 × 2 saltado  →  pescoço 6 × 5 × 6.
// O babador creme termina em 3 tufos recortados (o do meio mais comprido), sobre o ventre verde.
// As asas (parte_asas.js) cobrem os lados do torso; a juba (parte_crina.js) cobre as costas.
window.PARTE_tronco = () => {
  const { G, C, tom, sv, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);     // coluna a partir da frente, nas faces de lado
  const lz = y => (23 - y) / 15;                                      // 0 no ombro … 1 na base do ventre

  const ventre = (f, i, j, w, h) => {
    const y = 14 - j - 0.5;
    if (f === "down") return tom("vesc", 4);
    if (f === "up") return tom("vmed", 2);
    if (f === "north") {
      const x = -5 + i + 0.5;
      if (Math.abs(x) < 1 && j === 2) return tom("vmed", 4);          // o "umbigo" da ficha: 2 px escuros
      return sv("vmed", 1.7 + 1.6 * lz(y), i, j);
    }
    return sv("vesc", 1.6 + 1.6 * lz(y), i, j);
  };
  const torso = (f, i, j, w, h) => {
    const y = 23 - j - 0.5;
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (f === "north") {
      const x = -6 + i + 0.5;
      if (Math.abs(x) < 4) return y > 15 ? tom("cre", 3) : sv("vmed", 1.7 + 1.6 * lz(y) + (y > 14 ? 1 : 0), i, j);   // sombra sob o peito
      return sv("vesc", 1.8 + 1.4 * lz(y), i, j);
    }
    return sv("vesc", 1.8 + 1.4 * lz(y), i, j);
  };
  // peito: creme claro em cima, penugem em V de 3 em 3 linhas, sombra na base
  const peito = (f, i, j, w, h) => {
    if (f === "up") return tom("cre", 0);
    if (f === "down") return tom("cre", 4);
    if (f === "north") {
      const m = Math.abs(i + 0.5 - w / 2);
      if (j % 3 === 2 && Math.floor(m) % 2 === (Math.floor(j / 3) % 2)) return tom("cre", 2);   // marcas de penugem
      return sv("cre", 0.7 + 0.8 * (j + 0.5) / h, i, j);
    }
    return sv("cre", 1.3 + 0.8 * (j + 0.5) / h, i, j);
  };
  // 10 × 5: tufos do babador (linha 0 em cima, colada na base do peito)
  const TUFO = [
    "cccccccccc",
    ".cccccccc.",
    ".cc.cc.cc.",
    "..d.cc.d..",
    "....dd....",
  ];
  const tufo = (f, i, j) => {
    const ch = TUFO[j] && TUFO[j][i];
    if (!ch || ch === ".") return null;
    return tom("cre", ch === "d" ? 2 : 1);
  };
  const pescoco = (f, i, j, w, h) => {
    if (f === "up") return tom("cre", 1);
    if (f === "down") return tom("cre", 4);
    if (f === "north") return sv("cre", 1.7 - 0.6 * (j + 0.5) / h, i, j);      // sombra do queixo em cima
    if (f === "south") return tom("crina", 3);
    return col(f, i, w) < 4 ? sv("cre", 1.6, i, j) : tom("crina", 3);          // atrás já é crina
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 12, 0]);
  C("corpo", [-5, 8, -4], [10, 6, 9], ventre, { nome: "ventre" });
  C("corpo", [-6, 13, -7], [12, 10, 12], torso, { nome: "torso" });
  // v7: peito 1 px mais à frente (na ficha de lado é o ponto mais avançado do corpo: postura de peito aberto)
  C("corpo", [-4, 16, -10], [8, 7, 3], peito, { nome: "peito", rot: [8, 0, 0], pivo: [0, 16, -7] });
  C("corpo", [-5, 12, -10.2], [10, 5, 0], tufo, { nome: "peito_tufos" });
  C("corpo", [-3, 22, -6], [6, 5, 6], pescoco, { nome: "pescoco" });
  return Cube.all.length;
};
"ok";
