// Salambrasa #012 v20 — 4 PATAS de lagarto abertas para fora (ficha: o braço sai do lado do corpo na horizontal, o
// antebraço desce em pé até o chão, o pé chato aponta para fora e para a frente com as GARRAS creme).
// Ficha (9,9 px/u): dianteiras em z −4,5 (ombro |x| 4, cotovelo |x| 6,5, pé até |x| ~10), traseiras em z +3,5 (quadril
// |x| 4,5); garras em leque até ±11 de frente.
// Ossos: coxa_<l><f|t> no ombro/quadril, canela_<l><f|t> no cotovelo/joelho, pe_<l><f|t> no pulso (l = e/d, f = frente,
// t = trás). Modelo aberto: as patas já na pose da ficha; a animação gira a coxa em Y (o passo) e em Z (ergue o pé).
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  const pata = (s, ft, pai, zc) => {
    const l = (s > 0 ? "e" : "d") + ft, X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    // e1→e2 (prancha e1: antebraço em pé lia perna de mesa; na ficha o antebraço desce ABERTO, o pé bem para fora):
    // o ombro desce 1 u com o tronco, o antebraço gira 25° com o pé para fora; o pulso fica em |x| ~8,4
    const ombro = ft === "f" ? 4 : 4.5, cot = ft === "f" ? 6.75 : 7, pulso = cot + 1.7;
    // e4→e5 (crítico: de perfil as patas liam pé de mesa; a ficha tem o Z de lagarto): o antebraço da frente desce para a
    // frente (X 20°) e a canela de trás para trás (X −15°); o pé vai junto (4 u × sen)
    const ax = ft === "f" ? 20 : -15, zp = zc + (ft === "f" ? -1.4 : 1);
    G(`coxa_${l}`, pai, [X(ombro), 4.5, zc]);
    G(`canela_${l}`, `coxa_${l}`, [X(cot), 4.5, zc]);
    G(`pe_${l}`, `canela_${l}`, [X(pulso), 1, zp], R(0, -s * 20, 0));   // e9: o pé vira 20° para fora no osso
    // braço/coxa: vinho, a luz em cima, o vermelho da barriga por baixo
    C(`coxa_${l}`, [ladoX(ombro - 0.5, 4), 3, zc - 1.5], [4, 3, 3], (f, x, y) => {
      if (f === "up") return ["smarrom", 0.8 + V.traco(x * 2, zc) * 0.4];
      if (f === "down") return ["sverm", 2];
      return ["smarrom", (f === "south" ? 2 : 1.3) + (6 - y) * 0.3];
    }, { nome: `coxa_${l}` });
    // antebraço/canela em pé
    // e8 (crítico: o antebraço de 2 era vareta de 1,35 px do jogo): 3 de largura
    C(`canela_${l}`, [ladoX(cot - 1.5, 3), 0.5, zc - 1], [3, 4, 2], (f, x, y) => {
      if (f === "up" || f === "down") return ["smarrom", 2.6, "liso"];
      return ["smarrom", (f === "north" ? 1.2 : f === "south" ? 2.4 : 1.7) + (4.5 - y) * 0.2];
    }, { nome: `canela_${l}`, rot: R(ax, 0, s * 25), pivo: [X(cot), 4.5, zc] });
    // pé chato 7 × 1 × 4 virado 20° para fora (e4→e5, crítico: a ficha tem 4 GARRAS douradas e dedos vermelhos; o pé
    // vinho com 3 garras creme lia dente): 4 garras douradas pintadas na frente, separadas por 1 texel de dedo vermelho,
    // e o plano no chão à frente recortado em 4 pontas
    // e8→e9 (crítico: tábua vermelha com pente amarelo): o pé ameixa com só as 2 fileiras da frente vermelhas (os dedos)
    // e 4 GARRAS sólidas 2 × 1 × 3 (2 u para fora do pé) abertas em leque, creme-ouro da raiz para a ponta
    // e9→e10 (crítico: 4 garras 2 × 1 × 3 encostadas = franja/chinelo): placa 5 × 1 × 4 e 4 garras 1 × 1 × 2 com 1 u de
    // vão, a ponta descendo 30°, creme #f3e2b0 com a ponta #8a6a3a
    const x0 = ladoX(pulso - 2.5, 5);
    C(`pe_${l}`, [x0, 0, zp - 2.5], [5, 1, 4], (f, x, y, z) => {
      const dedo = z < zp - 0.5, tr = V.traco(x * 2, z * 2) * 0.4;
      if (f === "up") return dedo ? ["sverm", 1 + tr, "liso"] : ["smarrom", 2 + tr, "liso"];
      if (f === "north") return ["sverm", 2, "liso"];
      if (f === "down") return ["smarrom", 3.6, "liso"];
      return dedo ? ["sverm", 2.4, "liso"] : ["smarrom", 2.6, "liso"];
    }, { nome: `pe_${l}_massa` });
    [7.5, 2.5, -2.5, -7.5].forEach((ang, k) => {
      const cx = x0 - 1 + 0.5 + k * 2;
      C(`pe_${l}`, [cx - 0.5, 0.4, zp - 4.5], [1, 1, 2], (f, x, y, z) => {
        const ponta = z < zp - 3.5;
        if (f === "north" || f === "down") return ["sgarra", 4, "liso"];
        if (f === "up") return ["sgarra", ponta ? 3 : 1, "liso"];
        return ["sgarra", ponta ? 3.4 : 1.8, "liso"];
      }, { nome: `pe_${l}_garra${k}`, rot: R(-30, ang, 0), pivo: [cx, 1.4, zp - 2.5] });
    });
  };
  for (const s of [1, -1]) {
    pata(s, "f", "peito", -5);
    pata(s, "t", "corpo", 4.5);
  }
  return "pernas ok";
};
