// Cocórak v80 — GOLA + NUCA (23/11). O 4º bloco do tronco empilhado (parte_corpo): é a juba creme da ficha em volta da
// base da cabeça. Pintura = ficha projetada (só creme e dourado).
// Dono, 23/11: "o grande retângulo na nuca dele ficou como um espaço vago gigante e estranho" (o topo reto da gola,
// 24 × 18 de fundo, deixava uma mesa atrás da cabeça). 1ª troca: uma rampa de 40° da nuca às costas — dono: "ficou
// estranha essa nuca" (lia escorregador / tábua cinza de perfil, retângulo liso de costas).
// Agora: a gola só abraça a cara (fundo z −8 a 3) e a NUCA é uma CAPA de penas em 2 degraus que descem da cabeça até
// as costas (Snorlax: degraus pequenos, cada um mais baixo e mais para trás), da largura da cabeça, e a capa termina em
// PONTAS de pena caindo sobre as costas (ficha de costas e de perfil: as penas da nuca acabam em pontas).
window.PARTE_juba = () => {
  const { G, C, tom } = PC, K = window.K;
  G("pescoco", "peito", [0, 40, 0]);
  // gola em seção de CRUZ (como a barriga): no 3/4 a quina da frente da gola, ao lado das bochechas, lia caixa — o bloco
  // largo (±12) recua 2 u na frente e um mais estreito (±10) dá a frente toda
  const gola = { rampa: "kcreme", base: 1, so: ["kcreme", "kouro"], volume: K.OVO_CORPO };
  K.CP("pescoco", [-12, 39, -6], [24, 8, 9], gola, { nome: "juba" });
  K.CP("pescoco", [-10, 39, -8], [20, 8, 11], gola, { nome: "juba_frente" });
  // (testado e tirado, 23/11: plano de pontas da juba recortado pela ficha de frente — a ficha a 1 px/u perde as pontas
  // finas no filtro e o que sobrava ficava atrás do ombro da asa; peça sem efeito)
  // capa: o perfil da ficha tem a nuca creme logo atrás da cabeça (mesmo deslocamento da cabeça: 7,5 atrás, 1,5 acima)
  // + penas da nuca pintadas em camadas (compridas e estreitas, caindo) — de costas a capa lia coluna de blocos lisos
  const capa = { rampa: "kouro", base: 1.5, so: ["kcreme", "kouro"], desloca: { frente: [0, 0, 0], perfil: [0, 1.5, 7.5], costas: [0, 0, 0] },
    tom: K.penasTom({ y0: 53, fl: 6, fw: 6 }), volume: K.OVO_CORPO };
  K.CP("pescoco", [-8.5, 41, -2], [17, 11, 7.5], capa, { nome: "nuca" });        // y 41–52, z −2 a 5,5
  K.CP("pescoco", [-9, 39, 4.5], [18, 7.5, 9], capa, { nome: "nuca_baixo" });    // y 39–46,5, z 4,5 a 13,5
  // pontas da capa sobre as costas: plano virado para trás, 0,1 atrás da costa do peito, 6 u para baixo da capa
  C("pescoco", [-9, 33, 13.6], [18, 6.5, 0], (f, i, j, w, h) => {
    const P = 4.5, k = (((i + 0.5 + 1) % P) + P) % P / P, ponta = 6 * (1 - Math.abs(2 * k - 1)), d = j + 0.5;   // d: de cima para baixo
    if (d > ponta + 0.3) return null;
    return tom("kouro", d > ponta - 1.5 ? 1 : 2);
  }, { nome: "nuca_pontas" });
  // PLUMAGEM DA JUBA (dono, 23/11: "faça a plumagem, desde que seja bem feito"). Na ficha a juba creme abre em PONTAS em
  // volta do rosto: por cima dos ombros (de frente, |x| 12–17, y 40–48) e para trás sobre a nuca (de perfil). Estudo 7 e
  // a lição do "remendo": plano SÓ no contorno, RENTE à face da gola (nunca solto), na cor e no volume da gola por
  // baixo — onde o plano cobre a gola ele some na mesma cor; só as pontas que passam da silhueta aparecem.
  // 1ª tentativa (leque de dentes finos em volta do pescoço): pontas finas e claras liam bigode / ancinho. Agora TUFOS
  // grandes e triangulares, poucos (3 de frente, 3 de lado por lado), como na ficha: raiz na cor da gola, ponta meio tom
  // mais clara e a beira de baixo de cada tufo 1 tom mais escura (pena sobre pena).
  const tri = (P, A, B, C) => {
    const d = (p, q, r) => (p[0] - r[0]) * (q[1] - r[1]) - (q[0] - r[0]) * (p[1] - r[1]);
    const d1 = d(P, A, B), d2 = d(P, B, C), d3 = d(P, C, A);
    return !((d1 < 0 || d2 < 0 || d3 < 0) && (d1 > 0 || d2 > 0 || d3 > 0));
  };
  // dentro de qual tufo está o ponto (u, v)? → { ponta: perto da ponta, beira: junto da beira de baixo }
  const tufo = (TUFOS) => (u, v) => {
    for (const [A, B, T] of TUFOS) {
      if (!tri([u, v], A, B, T)) continue;
      const bx = (A[0] + B[0]) / 2, by = (A[1] + B[1]) / 2, L = Math.hypot(T[0] - bx, T[1] - by);
      const alongT = ((u - bx) * (T[0] - bx) + (v - by) * (T[1] - by)) / (L * L);   // 0 na raiz, 1 na ponta
      const baixo = A[1] < B[1] ? A : B;                                            // a beira de baixo vai da raiz mais baixa à ponta
      const ex = T[0] - baixo[0], ey = T[1] - baixo[1], el = Math.hypot(ex, ey);
      const dist = Math.abs((u - baixo[0]) * ey - (v - baixo[1]) * ex) / el;
      return { ponta: alongT > 0.55, beira: dist < 0.9 };
    }
    return null;
  };
  const plumaTom = (m) => m.beira ? ["kcreme", 2.2] : ["kcreme", m.ponta ? 0.8 : 1.2];
  // (os tufos da frente saíram daqui: viraram penas da BOCHECHA, presas na cabeça — parte_cabeca.js; dono: "essas
  // penas soltas ao lado do rosto não deveriam estar coladas nele? e apontadas levemente para trás")
  // (testado e tirado: tufos de lado, plano em |x| 10,5 atrás da cara — ficavam por cima da nuca, na mesma cor
  // tostada, e não mudavam a silhueta de perfil; peça sem efeito)
  return Cube.all.length;
};
"ok";
