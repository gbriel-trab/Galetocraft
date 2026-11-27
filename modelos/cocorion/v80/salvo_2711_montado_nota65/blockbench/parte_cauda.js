// Cocórion #005 v80 — CAUDA (27/11, método do Cocórak v80 / skill galeto-perfeito).
// Medido na grade da ficha (altura 60):
// - de perfil: leque de PENAS EM FOICE verdes que nasce do traseiro (z ~8, logo abaixo do nó da faixa), arqueia para
//   trás e cai: a de cima vai até z 21,3 e enrola a ponta para baixo (y 23,4); a do meio termina em z 17,2 / y 17; a
//   de baixo em z 13,3 / y 19,3; beira de cima em y 30,6; brilho CREME na barriga das pontas;
// - de costas: OVAL verde ±5,5 que pende do nó (y 28) até y 16,3, as penas convergem embaixo; 2 ovais creme por dentro
//   (|x| 1,5–4, y 17–22); de cada lado do nó saem as pontas da faixa (a cauda passa entre elas).
// Construção (receita do Cocórak: a pluma nasce do TRASEIRO, blocos em corrente com o volume + planos de contorno
// recortados): raiz metida no quadril, massa e ponta (osso cauda2, balança com atraso); 3 planos de perfil (x 0 e
// ±2,2 abertos 8°) com as foices desenhadas à mão a partir da grade.
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  K.OVO_CAUDA = { c: [0, 23, 12], r: [6, 8, 7] };
  G("cauda", "corpo", [0, 27, 5.5]);
  G("cauda2", "cauda", [0, 22, 12.5]);
  // (1ª, descartada antes de mostrar: massa ±4 retangular — de costas lia CAIXA verde; 3 foices em 3 planos, a de baixo
  // escondida na massa e as dos lados saindo como dedos no 3/4)
  // COSTAS como a ficha: OVAL (raiz ±3 em cima, massa ±5,5 no meio, ponta ±3,5 embaixo) com 4 penas — riscas verde-
  // escuras no meio (x 0) e entre as penas (|x| 3), e nesses vãos, embaixo, o BRANCO da saia aparecendo (os "ovais
  // brancos" da ficha); as penas de fora mais claras que as do meio
  // (2ª: riscas VERTICAIS em x 0 e |x| 3 liam cortina listrada) → como a ficha: as penas CONVERGEM para a ponta de
  // baixo — riscas em V (|x| = (y − 15,5)·0,5) e a risca do meio; o branco nos vãos embaixo
  const desenho = (vista, X, Y, Z, f) => {
    const ax = Math.abs(X), v = (Y - 15.5) * 0.5;
    if (f === "south") {
      if (Math.abs(ax - v) < 0.5) return Y >= 18 && Y < 21.5 ? ["cbranco", 0.8] : ["cverde", 2.4];
      if (ax < 0.5) return ["cverde", 2.4];
      return ["cverde", ax > v ? 0.6 : 1.2];
    }
    return ["cverde", 1];
  };
  const cauda = { volume: K.OVO_CAUDA, pinta: desenho };
  K.CP("cauda", [-3, 22, 4.5], [6, 5.5, 4.5], cauda, { nome: "cauda_raiz" });
  K.CP("cauda", [-5.5, 18, 8], [11, 7, 5], cauda, { nome: "cauda_massa" });
  K.CP("cauda2", [-3.5, 15.5, 9], [7, 4, 4.5], cauda, { nome: "cauda_ponta" });
  // FOICES de perfil (u = z, v = y): verde, beira de baixo 1 tom mais escura, brilho creme na barriga perto da ponta
  const dentro = (u, v, pts) => {
    let k = false;
    for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
      const [xa, ya] = pts[a], [xb, yb] = pts[b];
      if ((ya > v) !== (yb > v) && u < (xb - xa) * (v - ya) / (yb - ya) + xa) k = !k;
    }
    return k;
  };
  const F1 = [[8, 27], [9, 30.2], [13, 31], [17, 30.6], [20, 28.5], [21.6, 25.5], [21.3, 23.2], [19.8, 26], [17.5, 27.6], [14, 28.2], [10, 26.6]];
  const F2 = [[9, 26.4], [13, 27], [16, 25.2], [17.9, 21.5], [17.5, 16.6], [16, 20], [14, 22.6], [11, 23.4], [9, 22.8]];
  const F3 = [[9, 23.2], [11.5, 23.2], [13.7, 21.5], [13.7, 18.8], [12.5, 20.4], [10, 21], [9, 20.4]];
  const plano = (nome, x, penas, rot) => {
    const de = [x, 15.5, 7], tam = [0, 16, 15.5];
    return C("cauda", de, tam, (f, i, j, w, h) => {
      const z = de[2] + (w - 1 - i) + 0.5, y = de[1] + tam[1] - j - 0.5;
      for (const [pts, ponta] of penas) {
        if (!dentro(z, y, pts)) continue;
        const t = (z - 8) / (ponta[0] - 8);                               // ao longo da pena
        // (2ª: beira escura em toda a volta + creme espalhado = foice picada) → verde cheio, 1 px de sombra na beira de
        // baixo, brilho creme só na ponta
        if (t > 0.82 && !dentro(z, y - 1.5, pts)) return tom("ccreme", 1);
        if (!dentro(z, y - 1, pts)) return tom("cverde", 2);
        return tom("cverde", t < 0.3 ? 1.4 : 0.8);
      }
      return null;
    }, { nome, rot, pivo: [x, 26, 8] });
  };
  // 2 foices (a de cima arqueia até z 21,6 e enrola; a do meio cai até y 16,6) — só a parte que sai da massa aparece
  plano("cauda_foice_meio", 0, [[F1, [21.3, 23.2]], [F2, [17.5, 16.6]]], [0, 0, 0]);
  // (planos dos lados, x ±3,5 abertos 10°: DESCARTADOS — no 3/4 liam um monte de dedos picados)
  return Cube.all.length;
};
"ok";
