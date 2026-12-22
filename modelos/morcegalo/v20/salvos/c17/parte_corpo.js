// Morcegalo #010 v20 — CORPO: o tronco por baixo da capa (2 caixas que sobem e afinam: só aparece com as asas abertas),
// a BARBA lilás em V (bloco + ponta em plano), a GRAVATA vermelha (sólido fino com o aperto do laço em alfa) e a GOLA
// de tufos (2 planos de lado lilás na frente e roxos atrás + 1 plano roxo na nuca).
// Ficha (9,93 px/u, 27 u até a ponta das orelhas): ombros |x| 3,8 em y 16; barba de y 17 a ponta em y 12,8 (±3,3 no
// alto); gravata ±2,2 em y 16,7–18; tufos da gola ±3,5 em y 15,5–19; de costas a nuca escura em y 15–19,5.
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  G("morcegalo", null, [0, 0, 0]);
  G("corpo", "morcegalo", [0, 5, 0]);
  G("peito", "corpo", [0, 15, -1]);
  G("gravata", "peito", [0, 16, -6.5]);

  // TRONCO: escuro, com a frente um pouco mais clara no alto (de asa aberta a ficha EM RINHA mostra o peito roxo)
  // e4 (régua: as faces do tronco, as únicas ≥ 6 px, estavam em 2–3 cores): a luz desce 1,5 tom de cima para baixo e
  // escurece nas quinas; em cima e embaixo, por x e z
  // c12 (crítico c11: a barba lia babador; na ficha é um V felpudo que nasce nas bochechas): o V lilás pintado na frente
  // do tronco alto, de ±3,5 em cima afinando até a ponta, beira em dentes de 2 px; nos lados a frente de cima em lilás
  const barbaV = (f, x, y, z) => {
    const dente = Math.floor(y) % 2 ? 0.5 : 0;
    if (f === "north" && Math.abs(x) < 3.5 - (16 - y) * 0.55 + dente) return ["mlilas", 0.6 + Math.abs(x) * 0.7 + (16 - y) * 0.15, "liso"];   // c13: claro no meio, escuro na beira
    if ((f === "east" || f === "west") && y > 13 && z < -2.5 - (16 - y) * 0.6 + dente) return ["mlilas", 2 + (16 - y) * 0.3, "liso"];
    return null;
  };
  const tronco = (y1) => (f, x, y, z) => {
    // c17 (crítico c16: o lilás pintado no tronco fazia o avental): o V é só o bloco da barba
    if (f === "up") return ["mroxo", 1.1 + Math.abs(x) * 0.25 + (z + 4) * 0.12];
    if (f === "down") return ["mroxo", 2.7 + Math.abs(x) * 0.2 + Math.abs(z) * 0.1];
    const a = f === "north" || f === "south" ? Math.abs(x) : Math.abs(z);
    return ["mroxo", Math.min(4, 0.8 + (y1 - y) * 0.28 + (a > 2.5 ? 0.6 : 0) + (f === "south" ? 0.4 : f === "north" ? 0 : 0.2))];
  };
  C("corpo", [-3, 6, -3], [6, 4, 6], tronco(10), { nome: "corpo_baixo" });   // c14: 2 u mais alto (as pernas aparecem)
  C("peito", [-3.5, 10, -4], [7, 6, 7], tronco(16), { nome: "corpo_alto" });

  // BARBA lilás em V (e1→e2, prancha e1: o bloco 6 × 4 lia babador retangular): bloco 6 × 2 × 2 logo abaixo do bico
  // (y 15–17) + o V em plano 6 × 4 (y 11–15), as pontas de pelo na beira; mechas verticais (V.traco) clareando no alto
  const lilas = (x, y, base) => ["mlilas", Math.max(0, Math.min(4, base + V.traco(x + 3, 17 - y) * 0.8)), "liso"];
  C("peito", [-3, 15, -6], [6, 2, 2], (f, x, y, z) => {
    if (f === "up") return ["mlilas", 0.6 + V.traco(x + 3, z) * 0.8, "liso"];
    if (f === "down") return ["mlilas", 3.4, "liso"];
    if (f === "north") return ["mlilas", 0.9 + Math.abs(x) * 0.3 + (17 - y) * 0.4];
    if (f === "south") return ["mlilas", 3];
    return ["mlilas", 1.7 + (z + 6) * 0.45];
  }, { nome: "barba" });
  // c1 (crítico: "babador": o retângulo lilás): o V afina já da 2ª fileira e desce até y 10
  // c2→c3 (crítico 2: de perfil o plano de quina lia palito lilás): SÓLIDO 4 × 5 × 2 embaixo do bloco 6 × 2 (de frente
  // 6 → 4 já afina); o V pintado na frente (as 2 colunas de fora mais escuras embaixo), os lados serrilhados em lilás
  // c6→c7 (crítico 3: de frente lia babador): o V de verdade, ponta em y 11; o que não é barba vira o roxo da capa; a
  // barba avança 1 u (de perfil, a proa lilás da ficha) e a gravata vai junto
  // c15 (crítico c14: lia placa): 6 de largura, desce por baixo da gravata até 3 pontas (a do meio mais longa)
  // c16 (dono: "não está nada legal"): UMA forma no peito — a barba em V de 8 (mais larga que a cara, como a ficha),
  // degraus de 1 px por fileira (serrilhado de pelo) até a ponta em y 8; fora do V é o ameixa do corpo
  const L_BARBA = ["XXXXXXXX", ".XXXXXX.", ".XXXXXX.", "..XXXX..", "..XXXX..", "...XX..."];
  C("peito", [-4, 8, -7.6], [8, 6, 2], (f, x, y, z) => {   // c16: topo em y 14 (as barbelas penduram do bico acima)
    const j = Math.floor(14 - y), i = Math.floor(x + 4);
    if (f === "up") return ["mlilas", 1.2, "liso"];
    if (f === "down") return ["mlilas", 3.4, "liso"];
    if (f === "south") return ["mlilas", 3.2, "liso"];
    if (f === "north") {
      if (L_BARBA[j][i] !== "X") return ["mroxo", 2.6, "liso"];
      const beira = L_BARBA[j][i - 1] !== "X" || L_BARBA[j][i + 1] !== "X";
      return ["mlilas", beira ? 2.6 : 0.6 + Math.abs(x) * 0.3 + j * 0.2, "liso"];
    }
    // lados: serrilhado de pelo (a quina de baixo-trás mais escura, fileiras alternando)
    const k = z + 7.6, serra = (j + Math.floor(k * 2)) % 2;
    if (j >= 2) return ["mroxo", 2.6, "liso"];
    return ["mlilas", Math.min(1.8, 0.8 + k * 0.3 + serra * 0.4), "liso"];
  }, { nome: "barba_v" });

  // GRAVATA (e1→e2: 5 × 3 lia 2 blocos vermelhos, a ficha tem 4,4 × 1,4). e8→e9 (close: o sólido 5 × 2 lia barra):
  // o LAÇO é pano, então plano 5 × 3 com a silhueta de borboleta (as 2 asas largas nas pontas, o meio apertado) logo
  // abaixo do bico, encostado na barba; o NÓ é 1 sólido 1 × 1 × 1 (dá o volume de perfil). As asas clareiam para fora
  // c1 (crítico: 13 px, 2,3× a ficha, 4,4 × 1,3 u): 7 px em borboleta, descida para y 13–16 (embaixo do bico baixado);
  // o nó em 3,4, o brilho na ponta de cima-fora de cada asa do laço
  // c2→c3 (crítico 2: de perfil o laço em plano lia palito): SÓLIDO 5 × 3 × 1 com a borboleta pintada (o aperto do
  // meio em lilás, a cor da barba atrás) e o nó 1 × 1 × 1 à frente
  // c7→c8 (crítico: lia H/moldura; o nó da ficha é vermelho escuro): borboleta cheia com o nó e o aperto em tom 4, o
  // brilho no pixel de cima-fora de cada asa; 1 u mais alta, encostada embaixo do bico
  // c10 (dono: "uma gravata borboleta PEQUENA no peitoral"): o laço desce para o peito, abaixo das barbelas, 5 × 2 × 1
  // c12 (crítico c11: o 5 × 2 lia cinto): 5 × 3, as abas afinam para o nó (canto de dentro escuro), brilho na ponta
  // c14 (crítico c13: o 5 × 3 com X escuro lia caixa de presente): borboleta de verdade, as abas em triângulo (a coluna
  // de fora cheia, a de dentro só no meio, cantos vazados), o nó 1 × 1; encostada embaixo das barbelas
  // c16: PEQUENA (dono), 5 × 3 em borboleta ▶◀ logo abaixo das barbelas, sobre a barba lilás (os vãos mostram a barba)
  const LACO = V.mapa(["L...L", "LLKLL", "L...L"], -2.5, 14.5);   // c17: colada sob as barbelas
  const asa = (x, y) => ["mverm", Math.abs(x) > 1.5 && y > 12 ? 0.3 : Math.abs(x) > 1.5 ? 1.4 : 2.2, "liso"];
  C("gravata", [-2.5, 11.5, -8.6], [5, 3, 1], (f, x, y) => {
    if (f === "east" || f === "west") return asa(x, y);
    if (f === "south") return LACO(x, y) === "." ? null : ["mverm", 3.4, "liso"];
    if (f === "up" || f === "down") return Math.abs(x) > 1.5 ? ["mverm", f === "up" ? 0.6 : 3.4, "liso"] : null;
    const ch = LACO(x, y);
    if (ch === "K" || ch === "D") return ["mverm", 4, "liso"];
    if (!ch || ch === ".") return null;
    return ["mverm", Math.abs(x) > 1.5 && y > 13 ? 0.6 : 1.6, "liso"];   // c14: aba clara, contorno escuro só na beira de fora
  }, { nome: "gravata" });

  // GOLA: tufos pontudos em plano. De lado (x ±3,2, z −4,5…+1,5, y 14,5–18,5), girados 30° (as pontas de trás saem para
  // fora): lilás na frente (continua a bochecha e a barba), roxo atrás (a nuca da ficha COSTAS)
  // e5→e6 (prancha e5: a gola lia cinza e pequena; a ficha tem a juba lilás larga dos 2 lados do rosto): 5 de altura,
  // 6 colunas de lilás na frente, pontas para baixo e para fora. e8→e9 (close de perfil: a faixa lilás atravessava o
  // pescoço inteiro; na ficha o lilás é a bochecha e a frente): lilás só nas 3–4 colunas da frente
  // c2→c3 (crítico 2: girados 30°, os tufos de trás viravam placas escuras dos lados do rosto e a silhueta na altura do
  // bico tinha 93 % do ombro, ficha 48 %): 5 de fundo, giro 8°, em |x| 3 (nada além de 3,5 entre y 15 e 21)
  const TUFO = [
    ".LLPP",   // c14 (crítico c13: a barba tem de passar da cara, felpuda): 2–3 colunas lilás na frente
    "LLLPP",
    "LLPPP",
    ".LPPP",
    "..P.P",
  ];
  for (const s of [-1, 1])
    C("peito", [s * 3, 14.5, -4.5], [0, 5, 5], (f, x, y, z) => {
      const i = Math.floor(z + 4.5), j = Math.floor(19.5 - y);
      const ch = TUFO[j] && TUFO[j][i];
      if (!ch || ch === ".") return null;
      const beira = !(TUFO[j + 1] && TUFO[j + 1][i] && TUFO[j + 1][i] !== ".");
      if (ch === "L") return V.pl("mlilas", beira ? 2.5 : 1.1 + j * 0.45, z * 2, y);
      return V.pl("mroxo", beira ? 3.5 : 1.7 + j * 0.5, z * 2, y);
    }, { nome: `gola_${s < 0 ? "d" : "e"}`, rot: R(0, s * 15, 0), pivo: [s * 3, 16.5, -2] });
  // nuca: tufos roxos para baixo (ficha COSTAS: ±3,5, de y 19,5 até as pontas em y 15)
  const NUCA = [
    "PPPPPPP",
    "PPPPPPP",
    "PPPPPPP",
    "PP.PP.P",
    ".P..P..",
  ];
  C("peito", [-3.5, 14.5, 0.6], [7, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 3.5), j = Math.floor(19.5 - y);
    const ch = NUCA[j] && NUCA[j][i];
    if (!ch || ch === ".") return null;
    return ["mroxo", f === "north" ? 4 : V.mix(1.6 + j * 0.45, x * 2, y), "liso"];
  }, { nome: "nuca", rot: R(-15, 0, 0), pivo: [0, 19, 0.6] });
  return "corpo ok";
};
