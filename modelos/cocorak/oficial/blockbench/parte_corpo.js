// Cocórak v80 — TRONCO (23/11, refeito com calma, só ele). Dono: "o tronco parece muito curto ainda, está curto e largo".
// Medido: a largura de frente já batia com a ficha (±24 no meio, ±21 em cima e embaixo); o que lia curto é que na
// ficha o tronco SOBE SEM QUEBRA até a cabeça (bola dourada + juba creme até y ≈ 45) e no modelo ele parava em y 38,
// com peças soltas em cima (gola girada, papo, babado, contornos) = remendo.
// Agora o empilhamento do Snorlax, cada bloco no seu osso, mais estreito e recuado que o de baixo:
//   base 28 (y 10–15) ▸ barriga 34 (y 13–32) ▸ peito 30 (y 31–40) ▸ gola 24 (y 39–47, parte_juba) ▸ cabeça 16.
// A pintura é a ficha projetada (o V creme da juba fica PINTADO no peito e na gola, atravessando os blocos).
window.PARTE_corpo = () => {
  const { G } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", [0, 16, 0]);
  const tronco = { so: ["kouro", "kcreme", "kroxo"], volume: K.OVO_CORPO };   // volume pintado: o tronco é UM ovo   // o vermelho da barbela da ficha não vaza para o topo do peito
  K.CP("corpo", [-14, 10, -11], [28, 5, 24], tronco, { nome: "corpo_base" });       // y 10–15: o fundo da bola afina
  // (23/11, melhorias por conta própria) a barriga era UM bloco de ±17 de y 13 a 32: o fundo lia caixote no 3/4. Na
  // ficha a barriga é um ovo que fecha embaixo: 2 degraus — a barriga (y 18–32) e o fundo 1,5 u mais estreito e recuado
  // em volta (y 12,5–18,5), como o Snorlax (degraus pequenos + pintura atravessando)
  // (23/11, liberdade do dono) no 3/4 a barriga ainda lia caixa pelas 4 quinas em pé. Seção em CRUZ, como a cauda: o
  // bloco largo (±17) fica 2 u mais raso na frente e atrás, e um bloco mais estreito (±14,5) dá o fundo todo — cada
  // quina vira 2 degraus (com o bojo, 3 na frente): de cima a barriga é um octógono, não um retângulo
  K.CP("corpo", [-17, 18, -13], [34, 14, 26], tronco, { nome: "corpo_barriga" });   // y 18–32, z −13..13
  K.CP("corpo", [-14.5, 18, -15], [29, 14, 30], tronco, { nome: "corpo_barriga_cruz" });   // z −15..15
  K.CP("corpo", [-15.5, 12.5, -13.5], [31, 6, 27], tronco, { nome: "corpo_barriga_baixo" });   // y 12,5–18,5
  // BOJO (23/11): no 3/4 o que lia caixa era a quina vertical da frente da barriga (±17, z −15, y 18–32). A ficha tem a
  // barriga redonda, mais para a frente no meio: um bloco mais estreito (±13) 1,5 u à frente, na altura do meio (y 19–31)
  // — a frente vira 2 degraus também vista de cima e de perfil o meio da barriga estufa
  K.CP("corpo", [-13, 19, -16.5], [26, 12, 10], tronco, { nome: "corpo_bojo" });
  G("peito", "corpo", [0, 31, 0]);
  K.CP("peito", [-15, 31, -13], [30, 9, 26], tronco, { nome: "corpo_peito" });      // y 31–40, 2 u para dentro em volta
  return Cube.all.length;
};
"ok";
