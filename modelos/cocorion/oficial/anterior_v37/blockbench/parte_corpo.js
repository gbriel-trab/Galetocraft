// Cocórion #005 — TRONCO (parte 1/6). v30 — volta ao esboço: 4 peças (a v29 tinha 9) e pintura LISA.
// Ficha: tronco compacto, peito erguido mais largo afinando até a cintura com a FAIXA vermelha (2 pontas soltas do lado
// direito da figura). Frente: peitoral BRANCO (largo em cima, pontas embaixo) sobre o verde; cicatriz fina em X.
// Lados e baixo verdes; costas brancas em cima. Pintura: zonas lisas com degradê suave (claro em cima → escuro
// embaixo), nada de padrão de penas pelo corpo; detalhe só onde a ficha marca.
window.PARTE_corpo = () => {
  const { G, C, tom, sv } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  const lado = f => f === "north" ? 0 : f === "south" ? 0.7 : 0.35;
  const branco = (f, y, a, b) => sv("cbranco", 0.1 + (34 - y) / 11 * 1.4 + lado(f) * 0.6, a, b);
  const verde = (f, y, a, b) => sv("cverde", 0.8 + (34 - y) / 13 * 1.6 + lado(f), a, b);
  // CICATRIZ: um X fino (riscos de 1 px a 45°) no peitoral + 1 risco curto ao lado (assimetria da ficha), rosa claro
  const CIC = new Set([[-2, 32], [-1, 31], [0, 30], [1, 29], [2, 28], [2, 32], [1, 31], [-1, 29], [-2, 28], [3, 31], [4, 30]].map(p => p.join(",")));
  // posição de mundo do texel (frente/costas: x ao longo de i; lados: z)
  const pintor = (de, tam, zona) => (f, i, j, w, h) => {
    const x = de[0] + i + 0.5, y = f === "up" ? de[1] + tam[1] : f === "down" ? de[1] : de[1] + tam[1] - j - 0.5;
    if (f === "up") return tom("cbranco", 0);
    if (f === "down") return tom("cverde", 3);
    return zona(f, x, y, i, j, w, h);
  };
  // ESTUDO 8 (window.COCORION_RECEITA): branco e verde pela receita, com o degradê contínuo pelo tronco inteiro
  const RC = K.RECEITA;
  const rb = (de, tam) => K.receita("rbranco", { de, tam, y0: 23.5, y1: 34, base: 0.3, amp: 2.2 });
  const rv = (de, tam) => K.receita("rverde", { de, tam, y0: 20, y1: 34, base: 0.6, amp: 2.4 });
  // PEITO (y 27,5–34): peitoral branco no meio da frente, verde nos flancos; costas brancas em cima, verdes embaixo
  const P1 = [[-6, 27.5, -4], [12, 6.5, 8]];
  C("corpo", ...P1, pintor(...P1, (f, x, y, i, j, w, h) => {
    const B = () => RC ? rb(...P1)(f, i, j, w, h) : branco(f, y, i, j), V = () => RC ? rv(...P1)(f, i, j, w, h) : verde(f, y, i, j);
    const dente = RC && Math.floor(y) % 2 ? 0.6 : 0;                                  // receita: divisa serrilhada
    if (f === "north") {
      if (CIC.has(`${Math.floor(x)},${Math.floor(y)}`)) return tom("ccic", 0);
      if (Math.abs(x) < 4.6 + (y - 27.5) * 0.25 + dente) return B();
      return V();
    }
    if (f === "south") return y > 30.5 + dente ? B() : V();
    return V();
  }), { nome: "peito" });
  // PEITO DE BAIXO (y 23,5–27,7): o peitoral afina e termina em 3 pontas sobre o verde
  const P2 = [[-5, 23.5, -3.7], [10, 4.2, 7.4]];
  C("corpo", ...P2, pintor(...P2, (f, x, y, i, j, w, h) => {
    const B = () => RC ? rb(...P2)(f, i, j, w, h) : branco(f, y, i, j), V = () => RC ? rv(...P2)(f, i, j, w, h) : verde(f, y, i, j);
    if (f === "north") {
      const ponta = 1.8 * (1 - Math.min(1, Math.abs(((x + 4.5) % 3) - 1.5) / 1.5));   // pontas em x −3, 0, 3
      if (Math.abs(x) < 4.2 && y > 27.2 - ponta * 1.6 - (4.2 - Math.abs(x)) * 0.0) return B();
      if (Math.abs(x) < 4 && y > 25.6 - ponta) return B();
      return V();
    }
    return V();
  }), { nome: "peito_baixo" });
  // FAIXA enrolada: vermelho liso, 1 dobra diagonal mais escura por volta e o nó (2 tons) na frente direita
  C("corpo", [-5.2, 20, -4.1], [10.4, 3.5, 8.2], (f, i, j, w, h) => {
    const R = RC ? "rverm" : "cverm", d = RC && (f === "east" || f === "west") ? ((f === "east" ? w - 1 - i : i) / Math.max(1, w - 1) > 0.6 ? 1 : 0) : 0;
    if (f === "up") return tom(R, 1);
    if (f === "down") return tom(R, 3);
    const u = i + 0.5 + (j + 0.5) * 1.4;
    if (f === "north" && i < 3) return tom(R, (j === 0 ? 2 : 3) + d);                 // nó
    if (((u % 6) + 6) % 6 < 0.9) return tom(R, 3 + d);                                  // dobra
    return tom(R, (j === 0 ? 1 : 2) + d);
  }, { nome: "faixa" });
  // 2 PONTAS soltas num plano só, penduradas no quadril direito, abrindo para fora (a longa quase até o pé)
  const P = new PC.Des(7, 14);
  P.lingua([4.6, 0.2], [1.6, 13.6], 3.2, { rampa: "cverm", tons: [3, 2, 2, 1], sombra: 0, perfil: "ponta", ctrl: [4.4, 8] });
  P.lingua([2.6, 0.2], [0.6, 9.4], 2.6, { rampa: "cverm", tons: [3, 2, 1, 1], sombra: 0, perfil: "ponta", ctrl: [2.2, 6] });
  C("corpo", [-10.6, 7, 2.9], [7, 14, 0], P.pintor(), { nome: "faixa_pontas", rot: [0, 0, 20], pivo: [-6, 21, 2.9] });
  return Cube.all.length;
};
"ok";
