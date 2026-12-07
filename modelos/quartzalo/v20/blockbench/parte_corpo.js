// Morcegalo #010 v20 — CORPO: o tronco por baixo da capa (2 caixas que sobem e afinam: só aparece com as asas abertas),
// a BARBA lilás em V (bloco + ponta em plano), a GRAVATA vermelha (sólido fino com o aperto do laço em alfa) e a GOLA
// de tufos (2 planos de lado lilás na frente e roxos atrás + 1 plano roxo na nuca).
// Ficha (9,93 px/u, 27 u até a ponta das orelhas): ombros |x| 3,8 em y 16; barba de y 17 a ponta em y 12,8 (±3,3 no
// alto); gravata ±2,2 em y 16,7–18; tufos da gola ±3,5 em y 15,5–19; de costas a nuca escura em y 15–19,5.
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 5;   // e7 (crítico e6: canela grossa lia pata de pato): canela 1 × 9, coxa marrom 3 × 4 por cima
  //   // Quartzaló #013: pernas ~35 % da altura (ficha), o corpo sobe 3 u
  // e6 (crítico e5: a cabeça afundada no tronco; na ficha o pescoço sobe em S): a cabeça sobe 3 u e avança 2 u
  PC.OFF = { cabeca: [0, 3, -2], maxila: [0, 3, -2], barbela: [0, 3, -2], crista: [0, 3, -2], palpebra_d: [0, 3, -2], palpebra_e: [0, 3, -2], orelha_d: [0, 3, -2], orelha_e: [0, 3, -2] };
  G("quartzalo", null, [0, 0, 0]);
  G("corpo", "quartzalo", [0, 5, 0]);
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
  // PESCOÇO (e6): 4 × 4 × 4 entre o peito e a cabeça avançada, creme na frente, marrom atrás
  C("peito", [-2, 16, -5.5], [4, 4, 4], (f, x, y, z) => {
    if (f === "north") return ["mlilas", 0.8 + Math.abs(x) * 0.4 + (20 - y) * 0.15, "liso"];
    if (f === "east" || f === "west") return z < -4 ? ["mlilas", 1.8, "liso"] : ["mroxo", 1.6 + (20 - y) * 0.2];
    if (f === "up" || f === "down") return ["mroxo", 2.4];
    return ["mroxo", 2];
  }, { nome: "pescoco" });
  C("corpo", [-2, 6, -2], [4, 4, 4], tronco(10), { nome: "corpo_baixo" });   // e6 (crítico e5): cintura em V   // c14: 2 u mais alto (as pernas aparecem)
  C("peito", [-3.5, 10, -4], [7, 6, 7], tronco(16), { nome: "corpo_alto" });

  // BARBA lilás em V (e1→e2, prancha e1: o bloco 6 × 4 lia babador retangular): bloco 6 × 2 × 2 logo abaixo do bico
  // (y 15–17) + o V em plano 6 × 4 (y 11–15), as pontas de pelo na beira; mechas verticais (V.traco) clareando no alto
  const lilas = (x, y, base) => ["mlilas", Math.max(0, Math.min(4, Math.round(base * 2) / 2)), "liso"];   // e7 (crítico e6: xadrez sujo lia terra): faixas limpas
  // c18 (crítico c17: o bloco 6 × 2 + o 8 × 6 de frente liam prateleira + avental retangular): a barba é UM V em degraus
  // de massa, 6 → 4 → 2 de largura (y 17 → 8), todos com a frente no mesmo z −7 (sem quina de prateleira); a frente com
  // mechas, a coluna de fora serrilhada no tom escuro, o degrau de cima de cada nível no lilás de sombra
  const NIVEIS = [[3, 14, 3], [2, 11, 3], [1, 8, 3]];   // meia-largura, y0, altura
  NIVEIS.forEach(([w, y0, h], n) => C("peito", [-w, y0, -6], [2 * w, h, 3], (f, x, y, z) => {
    const j = Math.floor(y0 + h - y), fora = Math.abs(x) > w - 1;
    if (f === "up") return ["mlilas", n === 0 ? 1 : 2.8, "liso"];
    if (f === "down") return ["mlilas", 3.4, "liso"];
    if (f === "south") return ["mlilas", 3.2, "liso"];
    if (f === "north") {
      const serra = fora && (j + n) % 2 === 1;
      return serra ? ["mlilas", 2.8, "liso"] : lilas(x, y, 0.5 + Math.abs(x) * 0.35 + n * 0.45 + j * 0.15);
    }
    return ["mlilas", Math.min(3.4, 1.6 + (z + 6) * 0.5 + n * 0.3), "liso"];
  }, { nome: `barba_${n}` }));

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
  const LACO = V.mapa(["LL.LL", "LLKLL", "LL.LL"], -2.5, 15);   // c18 (crítico c17: lia H): borboleta com o entalhe só em cima e embaixo do nó   // c17: colada sob as barbelas
  const asa = (x, y) => ["mverm", Math.abs(x) > 1.5 && y > 14 ? 0.3 : Math.abs(x) > 1.5 ? 1.4 : 2.2, "liso"];
  if (false) C("gravata", [-2.5, 12, -6.8], [5, 3, 1], (f, x, y) => {
    if (f === "east" || f === "west") return asa(x, y);
    if (f === "south") return LACO(x, y) === "." ? null : ["mverm", 3.4, "liso"];
    if (f === "up" || f === "down") return Math.abs(x) > 1.5 ? ["mverm", f === "up" ? 0.6 : 3.4, "liso"] : null;
    const ch = LACO(x, y);
    if (ch === "K" || ch === "D") return ["mverm", 4, "liso"];
    if (!ch || ch === ".") return null;
    return ["mverm", Math.abs(x) > 1.5 ? (y > 14 ? 0.6 : 1.4) : 2.2, "liso"];   // c14: aba clara, contorno escuro só na beira de fora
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
