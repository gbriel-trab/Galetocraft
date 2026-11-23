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
  return Cube.all.length;
};
"ok";
