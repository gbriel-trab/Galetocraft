// Salambrasa #012 v20 — CORPO de salamandra: o tronco deitado em 2 blocos (o peito na frente, o quadril atrás, um pouco
// mais largo), o PESCOÇO que sobe da frente em 2 blocos, a GOLA DE BRASA (chamas laranja-amarelas dos 2 lados do pescoço,
// 2 planos por lado) e a PELE INCANDESCENTE: manchas laranja acesas (glowmask) no flanco, no dorso e na garupa.
// Ficha (9,9 px/u): tronco y 3–8,5, z −7…+6, ±4 (quadril ±4,5); barriga e peito vermelhos; pescoço y 7–15; gola ±6,5 em
// y 10–16 de frente, para trás e para baixo de perfil; manchas: 3 no flanco, 2 na garupa (costas).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  G("salambrasa", null, [0, 0, 0]);
  G("corpo", "salambrasa", [0, 5.5, 0]);
  G("peito", "corpo", [0, 6, -4]);
  // e7→e8 (crítico: o pescoço reto punha a cabeça em cima das patas; na ficha ela vai à frente em S): o pescoço inclina
  // 25° para a frente (a cabeça avança ~3 u) e a cabeça volta 25° (fica nivelada)
  G("pescoco", "peito", [0, 8, -6], R(-25, 0, 0));

  const vinho = (t) => ["smarrom", Math.max(0, Math.min(4, t))];
  const verm = (t) => ["sverm", Math.max(0, Math.min(4, t))];
  // MANCHAS ACESAS ovais (e5, crítico: retângulo chapado → oval 5 × 3 com miolo amarelo, V.mancha), centro em centro de
  // pixel: no lado (a = z, b = y) 1 no peito e 1 no quadril; em cima (a = x, b = z) 2 na garupa e 1 no peito
  const LADO = [[-4.5, 6, 2.5, 1.5], [2.5, 5.5, 2.5, 1.5]];
  const CIMA = [[2, 3.5, 1.5, 2.5], [-2, 3.5, 1.5, 2.5], [0, -4.5, 2, 1.5]];
  // tronco: a faixa vermelha no meio do dorso (ficha: "dorso avermelhado"; e5, crítico), vinho dos lados com a fileira
  // de cima vermelha escura, a barriga vermelha nas fileiras de baixo e embaixo
  const tronco = (y0, y1, zf) => (f, x, y, z) => {
    const tr = V.traco(x + 5, z);
    if (f === "up") return V.mancha(CIMA, x, z) || (Math.abs(x) < 2 ? verm(1.2 + Math.abs(x) * 0.3 + tr * 0.5) : vinho(0.4 + (Math.abs(x) - 2) * 0.4 + tr * 0.5));
    if (f === "down") return verm(1.6 + Math.abs(x) * 0.2);
    // e8 (crítico: o vermelho da frente era 15 % da largura, na ficha 31 %): ESCUDO contínuo do pescoço à barriga, 4 de
    // largura na fileira de cima e 6 no resto; miolo claro, borda escura
    if (f === "north") { const w = y > y1 - 1 ? 2 : 3, ax = Math.abs(x);
      return ax < w ? verm(ax < 1 ? 0.6 : ax < 2 ? 1 : 2) : vinho(1.4 + ax * 0.2); }
    if (f === "south") return y < y0 + 1.5 ? verm(2) : y > y1 - 1 ? verm(2.6) : vinho(1.6 + Math.abs(x) * 0.2 + (y1 - y) * 0.2);
    if (y < y0 + 1.5) return verm(1.4 + (y0 + 1.5 - y) * 0.6);
    return V.mancha(LADO, z, y) || (y > y1 - 1 ? verm(2.6 + V.traco(z * 2, y) * 0.4) : vinho(0.6 + (y1 - 1 - y) * 0.5 + Math.abs(z - zf) * 0.06));
  };
  // e1→e2 (prancha e1: o tronco 13 × 5,5 alto lia cachorro de pé; a ficha é comprida e baixa, a barriga quase no chão):
  // 15 de comprimento, 1 u mais baixo
  C("peito", [-4, 2.5, -8], [8, 5, 7], tronco(2.5, 7.5, -8), { nome: "corpo_frente" });
  C("corpo", [-4.5, 2, -1], [9, 5, 8], tronco(2, 7, -1), { nome: "corpo_tras" });

  // PESCOÇO: a frente vermelha (o peito sobe até a barbela), o resto vinho
  const pesc = (y1) => (f, x, y, z) => {
    if (f === "north" && Math.abs(x) < 1 && y > 9.5 && y < 12.5) return vinho(3.2);   // e5: a fenda entre os lóbulos
    if (f === "north") return Math.abs(x) < 2 ? verm(0.6 + Math.abs(x) * 0.35 + (y1 - y) * 0.1) : vinho(1.6);
    if (f === "up") return vinho(1);
    if (f === "down") return verm(2.4);
    if (f === "south") return vinho(1.6 + (y1 - y) * 0.15);
    return z < -7 ? verm(1.6) : vinho(1.2 + (y1 - y) * 0.2);
  };
  C("pescoco", [-2.5, 7, -8], [5, 5, 4], pesc(12), { nome: "pescoco_baixo" });
  C("pescoco", [-2, 11, -8.5], [4, 4, 4], pesc(15), { nome: "pescoco_alto" });

  // GOLA DE BRASA: o plano de frente (as línguas abrem para fora e para baixo; de frente ±2,5 → ±8) e o de lado (as
  // línguas para trás); a base laranja escura junto do pescoço, as pontas amarelas
  // e1→e2 (prancha e1: as chamas 6 × 6 claras liam fagulhas soltas; a ficha tem um leque grande de pétalas de fogo,
  // laranja na base e amarelo só na ponta): 8 × 7 de frente e 7 × 6 de lado, a base laranja-avermelhada
  // e4→e5 (crítico: amarelo salpicado lia chuvisco/palha; a ficha tem 4–5 línguas com a base vermelho-laranja e a ponta
  // amarela): 3 línguas de frente (para cima-fora, para fora, para baixo-fora) e 2 de lado (para trás), cada uma com
  // 2 px de base e a ponta em degrau (todo pixel com 2 vizinhos); degradê limpo pela distância do pescoço, sem grão
  // e7→e8 (crítico: as línguas de 1–2 texels liam abas): 3 línguas de frente de 5–6 texels, 2 de base afinando para
  // 1, com 1 fileira vazia entre elas (para cima-fora, para fora, para baixo-fora passando da barbela); o plano subiu
  // 1 u (y 9–18) para a de cima emoldurar o olho. De lado, 2 línguas para trás no mesmo desenho
  const FRENTE = [
    ".....XX.",
    "...XXXX.",
    "XXXXX...",
    "XX......",
    "XXXXXXXX",
    "XXXXXXX.",
    "XX......",
    "XXXXXXX.",
    "..XXXXXX",
  ];
  const TRAS = [
    "XXXXXX.",
    "XXXXXXX",
    "XX.....",
    "XXXXXX.",
    "XXXXXXX",
    "XXX....",
  ];
  const cheio = (M, i, j) => M[j] && M[j][i] === "X";
  const chama = (M, i, j, passo) => (cheio(M, i, j) ? ["schama", Math.max(1, Math.min(4, Math.round(4 - i * passo))), "liso"] : null);
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C("pescoco", [s < 0 ? -10 : 2, 9, -7.5], [8, 9, 0], (f, x, y) => {
      const i = Math.floor((s < 0 ? -x : x) - 2), j = Math.floor(18 - y);
      return chama(FRENTE, i, j, 0.5);
    }, { nome: `gola_${l}_frente`, rot: R(0, -s * 20, 0), pivo: [s * 2, 13, -7.5] });
    C("pescoco", [s * 2.6, 11.5, -7], [0, 6, 7], (f, x, y, z) => {
      const i = Math.floor(z + 7), j = Math.floor(17.5 - y);
      return chama(TRAS, i, j, 0.5);
    }, { nome: `gola_${l}_lado`, rot: R(0, s * 20, 0), pivo: [s * 2.6, 13, -7] });
  }
  return "corpo ok";
};
