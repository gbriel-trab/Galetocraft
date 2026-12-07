// Espinhocó #011 v20 — CORPO: a bola marrom em 3 blocos que sobem e afinam (Snorlax), o PEITO CREME pintado na frente
// (largo em cima, afinando em ponta para baixo) e a franja de baixo do peito em plano (pelo = plano, lei 4).
// Ficha (8,9 px/u, 25 u até a folha mais alta): corpo marrom ±6,5 em y 7–12 (fora as folhas e os espinhos), barriga
// até y 4,5; peito creme ±4,5 em y 13 afinando até a ponta em y 5,5; de perfil o corpo vai de z −6,5 a +6,5.
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  G("espinhoco", null, [0, 0, 0]);
  G("corpo", "espinhoco", [0, 5, 0]);
  G("peito", "corpo", [0, 12, 0]);

  // largura do creme na frente em cada altura (a ficha: ±2,8 em y 7 → ±4,5 em y 13), a beira serrilhada
  const larg = (y) => 2.6 + (y - 7) * 0.33;
  const creme = (x, y, t) => ["ecreme", Math.max(0, Math.min(4, t))];
  const marrom = (t) => ["emarrom", Math.max(0, Math.min(4, t))];
  // pintor do tronco: luz em cima, escurece para baixo e nas quinas; a frente leva o peito creme
  // e3→e4 (régua e3: 3,0 tons por face). e5→e6 (crítico: os 4 andares com sulco escuro liam caixote, e de costas na
  // briga o corpo fica à mostra): UMA rampa pela altura no mundo (y 15 claro → y 4 escuro, sem recomeçar em cada bloco),
  // a fileira de cima de cada bloco é 1 px de brilho (degrau = linha de brilho, Estudo 12), quinas 1 tom abaixo
  const alt = (y) => (15 - y) * 0.29;
  const tronco = (y1, zf) => (f, x, y, z) => {
    const topo = y > y1 - 1 ? -0.7 : 0;
    // e7 (régua e6: 3,4 tons por face; as faces de cima e de baixo, as maiores, tinham 1–2 tons): o domo clareia no meio
    // e8→e9 (régua e8: 3,6 tons; as faces de baixo tinham 3 tons e a de cima do bloco 8 × 8, 3): a rampa vai pelo raio
    // de CADA bloco (centro → quina), assim todo bloco passa por 4–5 tons, com o traço de pena por cima
    const r = Math.hypot(x, z) / (-zf * 1.2);
    if (f === "up") return marrom(r * 3.2 + V.traco(x + 7, z + 7) * 0.5);
    if (f === "down") return marrom(1 + r * 3.4 + V.traco(x + 7, z + 7) * 0.5);
    if (f === "north") {
      const L = larg(y) + (V.traco(x + 7, y) ? 0.4 : 0);
      if (Math.abs(x) < L) return creme(x, y, 0.8 + Math.abs(x) * 0.18 + (y1 - y) * 0.15);
      return marrom(alt(y) + topo + Math.abs(x) * 0.12);
    }
    if (f === "south") return marrom(alt(y) + 0.3 + topo + Math.abs(x) * 0.12);
    // lados: a frente (2 colunas) ainda creme acima de y 9 (de perfil a ficha mostra o peito)
    const k = z - zf;
    if (k < 1.6 && y > 9) return creme(x, y, 1.8 + k * 0.4);
    return marrom(alt(y) + topo + Math.abs(z) * 0.1);
  };
  // e2→e3 (prancha e2: a laje 13 × 5 × 13 lia caixa; a ficha é uma bola): 4 blocos que sobem alargando e depois afinam
  C("corpo", [-4, 4, -4], [8, 2, 8], tronco(6, -4), { nome: "corpo_baixo" });
  C("corpo", [-5.5, 6, -5.5], [11, 2, 11], tronco(8, -5.5), { nome: "corpo_meio_baixo" });
  C("corpo", [-6.5, 8, -6.5], [13, 4, 13], tronco(12, -6.5), { nome: "corpo_meio" });
  C("peito", [-5.5, 12, -6], [11, 3, 11], tronco(15, -6), { nome: "corpo_alto" });

  // franja do peito: plano 8 × 4 com a ponta no meio (ficha: a ponta do creme em y 5,5), deitado 25° para trás embaixo
  // para encostar na barriga
  const FRANJA = V.mapa(["XXXXXXXX", ".XXXXXX.", "..XXXX..", "...XX..."], -4, 8);
  C("corpo", [-4, 4, -6.6], [8, 4, 0], (f, x, y) => {
    const ch = FRANJA(x, y);
    if (!ch || ch === ".") return null;
    const fim = FRANJA(x, y - 1) !== "X";
    return V.pl("ecreme", fim ? 2.6 : 1.2 + (8 - y) * 0.35 + Math.abs(x) * 0.1, x * 2, y);
  }, { nome: "peito_franja", rot: R(-25, 0, 0), pivo: [0, 8, -6.6] });
  return "corpo ok";
};
