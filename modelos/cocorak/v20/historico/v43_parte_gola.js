// Cocórak v20 — GOLA (parte 3/6): o colar creme felpudo em volta da cabeça, que desce para o peitilho.
// Ficha de frente: a gola creme abre nas bochechas (largura ~27 em y 40–46) e cai em mechas pontudas sobre o peito e os
// ombros. Sem caixa de apoio nem telha no ombro (lição da v16 d: lia "dois blocos estranhos no trapézio"): uma massa
// em volta do pescoço + 2 ANÉIS de penas em plano, cada pena pendurada pela raiz, inclinada para fora e virada para o
// lado de fora do anel; a frente do rosto fica aberta. Sinal do giro conferido na v19 b (−1: a ponta sai para fora).
window.PARTE_gola = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  G("pescoco", "corpo", K.PIV.pescoco);
  C("pescoco", [-11, 35, -14], [22, 11, 23], (f, i, j, w, h) => {
    // v35 — revisor: a nuca lia placa CINZA fria no jogo; creme quente em cima → dourado embaixo (encontra o dorso),
    // 1 px de sombra na junção com a cabeça (topo)
    if (f === "up") return tom("kcreme", 2);
    if (f === "down") return tom("kouro", 3);
    if (j < 1) return tom("kouro", 3);
    return PC.sv(j < h * 0.45 ? "kcreme" : "kouro", j < h * 0.45 ? 2 : 1 + (j / h) * 1.2, i, j, 3);
  }, { nome: "gola" });   // v34 — revisor + perfil (azul na nuca): gola 3 u mais para trás e até y 46
  const ANEIS = [
    { nome: "gola_alta", y: 47, rx: 9.5, rz: 8.5, zc: -11, n: 10, w: 9, h: 8,   /* v43 (teste do dono): menos penas e mais largas */ incl: 34, frente: 72, base: 1, ritmo: [1, 0.75] },   // v20 i: abre na frente (rosto e bochechas à mostra)
    { nome: "gola_baixa", y: 42, rx: 13.5, rz: 11, zc: -5, n: 10, w: 14, h: 12,   /* v43: 16 → 10, 10 → 14 de largura */ incl: 50, frente: 28, base: 1, ritmo: [1, 0.72, 0.88] },
  ];
  for (const A of ANEIS)
    for (let k = 0; k < A.n; k++) {
      const th = (k + 0.5) * 360 / A.n - 180;           // 0 = frente (−z)
      if (Math.abs(th) < A.frente) continue;
      const t = th * Math.PI / 180, x = A.rx * Math.sin(t), z = A.zc - A.rz * Math.cos(t);
      const h = Math.max(5, Math.round(A.h * A.ritmo[k % A.ritmo.length]));
      C("pescoco", [x - A.w / 2, A.y - h, z], [A.w, h, 0], K.contorno(K.pena("kcreme", A.w, h, A.base + (k % 2 ? 1.2 : 0)), "kouro", 2),   /* v42 — revisor: ritmo de tons alternados + contorno */
        { nome: `${A.nome}_${k}`, rot: [-A.incl, -th, 0], pivo: [x, A.y, z] });
    }
  // v21 — revisor (gola 4/10): o peitilho era um painel creme liso. Agora a JUBA desce pelo peito em mechas pontudas
  // sobrepostas (como na ficha): 5 penas em plano na frente do peito, a do meio a mais comprida, caindo de y 43 até
  // y ~26, inclinadas 10° para a frente; cobrem também o degrau entre a gola e o corpo.
  G("peitilho", "corpo", [0, 43, -19]);
  // v22 — revisor: juba com mais contraste (creme claro, tom 0) e mechas mais finas (5 u), 6 delas, até o redemoinho
  // v29 — revisor (gola 5,7: "juba curta, quase não separa do peito"): mechas +2 (a ficha cobre o peito até o redemoinho)
  [[-10, 11, 0], [-6, 14, 0], [-2, 19, 0], [2, 19, 0], [6, 14, 0], [10, 11, 0]].forEach(([cx, h, base], k) => {   // v39 — revisor: mechas irregulares (as do meio mais longas)
    const w = 5;
    C("peitilho", [cx - w / 2, 43 - h, -19.3 - k % 2 * 0.2], [w, h, 0], K.contorno(K.pena("kcreme", w, h, [1, 0, 1, 1, 0, 1][k] + 0.4), "kouro", 2),   /* v35: contorno de 1 px entre as mechas */   // v28 — revisor: contraste entre as mechas (vizinhas alternam 1 tom)
      { nome: `peitilho_${k}`, rot: [-10, 0, 0], pivo: [cx, 43, -19.3] });
  });
  // v22: 2 TUFOS creme subindo pelas bochechas (ficha de frente), dos lados do rosto
  for (const s of [-1, 1])
    C("pescoco", [s > 0 ? 7.5 : -12.5, 42, -15.5], [5, 9, 0], K.pena("kcreme", 5, 9, 0), { nome: `tufo_bochecha_${s > 0 ? "e" : "d"}`, rot: [0, 0, 160 * s], pivo: [s * 10, 46, -15.5] });
  // v29: TUFOS creme sobre os ombros (revisor) testados e desfeitos: de frente saíam para os lados como duas MÃOS
  // brancas e a faixa dos ombros ficou 18% larga demais (frente 0,793 → 0,780)
  return Cube.all.length;
};
"ok";
