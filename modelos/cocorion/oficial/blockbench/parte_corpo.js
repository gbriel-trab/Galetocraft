// Cocórion #005 v80 — TRONCO (27/11, do zero pelo método do Cocórak v80 / skill galeto-perfeito).
// Medido na ficha 005_cocorion_ficha_galetario_v2 (grade em unidades, altura 60 até a ponta da crista):
// - de frente: painel branco do peito ±3,3 (y 34–41) com a treliça vermelha, que desce em V até a faixa (ponta em y 31);
//   em volta, o colete VERDE (cintura ±3,7 em y 31–34); faixa vermelha ±4,5 em y 28–31; quadril de penas brancas que
//   abre de ±5,2 (y 27) a ±8,5 (y 21) — embaixo de y 22 viram as duas coxas (parte das pernas); franja verde no meio
//   (pena central até y 21, pontas dos lados até y 24,5);
// - de costas: branco até a faixa (a capa da gola cobre o alto), com um V verde pequeno no meio, logo acima da faixa;
// - de perfil: peito de pombo (frente em z −6 em y 35–40), costas em z +4,5, cintura de z −4 a +4,5.
// 1ª tentativa (27/11, descartada antes de mostrar): cintura ±7 e quadril ±7,8 — o dobro da ficha; pintura pela
// projeção da ficha, que no tronco pega as lapelas da gola (branco onde o corpo é verde) e virou cinza; treliça de
// período 3,2 virou xadrez. Agora: medidas da grade, desenho à mão no mundo (formas simples e simétricas) e treliça
// desenhada pixel a pixel (rede de período 4, a única que lê "rede" a 1 px/u — testada contra X e losango).
// PIXEL ALINHADO: x de meio em meio (larguras ímpares, coluna do meio em x = 0), y inteiro, z de meio em meio — as
// faces coplanares de bloco e cruz caem na mesma grade (sem cintilar) e o desenho fica simétrico.
window.PARTE_corpo = () => {
  const { G } = PC, K = window.K;
  // volume pintado do tronco: um ovo alto e estreito (quadril ao pescoço)
  // (pintura no estilo estudado, 27/11: + degradê vertical do alto do peito à base das coxas, Estudo 8)
  K.OVO_CORPO = { c: [0, 32, 0], r: [8.5, 13, 7.5], gy: [43, 21, 0.8] };   // (até a base das coxas deixava as coxas lilás-cinza: lia calção → o tronco até o quadril; as coxas têm o seu)
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", [0, 24, 0]);
  G("peito", "corpo", [0, 31, 0]);

  // ---- DESENHO DO TRONCO no mundo (devolve [rampa, tom antes do volume]) ----
  const BR = 0.6;   // branco: a luz da frente fica no tom 0 (o motor escurece a frente a 0,8: com tom 1 lia cinza)
  const TRELICA = [".R...R.", "R.R.R.R", "...R...", "R.R.R.R", ".R...R.", "R.R.R.R"];   // y 40,5 → 35,5; x −3 → 3
  const zb = (Y) => -0.5 + (41 - Y) * 0.2;      // divisa verde (frente) / branco (costas) no lado do corpo
  const painel = (Y) => (Y >= 34 ? 3.3 : 3.3 * (Y - 31) / 3);   // painel branco do peito, em V até a faixa
  const desenho = (vista, X, Y, Z, f) => {
    if (f === "up") Y -= 0.5; else if (f === "down") Y += 0.5;
    const ax = Math.abs(X), yc = Math.floor(Y) + 0.5;
    // FAIXA: 3 linhas, a de cima com luz e a de baixo na dobra
    if (Y >= 28 && Y < 31) return ["cverm", yc === 30.5 ? 0.6 : yc === 28.5 ? 1.6 : 1];
    if (Y >= 31) {
      const frente = Z < -2.5;
      if (frente && ax <= painel(Y)) {
        if (f === "north" && Y >= 35 && Y < 41) {
          const lin = TRELICA[Math.floor(41 - Y)], ch = lin && lin[Math.round(X) + 3];
          if (ch === "R") return [K.COR_TRELICA || "ccicatriz", K.TOM_TRELICA ?? 2];
        }
        return ["cbranco", BR];
      }
      if (Y >= 41) return ["cbranco", BR];                         // base do pescoço (debaixo da gola)
      // (dono, 27/11: "aparecendo partes verdes no peitoral") — 2 tiras do colete escapavam ao lado do painel: a LATERAL
      // do peito de pombo (bojo, 1 u à frente do peito, vista no 3/4 entre o painel e a lapela) e a linha logo ACIMA da
      // lapela (vão de 0,5 u até a gola). Na ficha ali é painel e gola: branco
      if (frente && Y >= 35 && (f === "east" || f === "west") && Z < -5.4) return ["cbranco", BR];
      if (frente && Y >= 39 && ax <= 4.6) return ["cbranco", BR];
      if (Z >= zb(Y)) {
        // (detalhes, 27/11: de costas a capa em V sumia — branco sobre branco) → 1 px de sombra lilás logo abaixo da beira
        // do V da gola (y 33,6 no meio subindo 0,62 por u): a sombra que a capa projeta, como o contorno da ficha
        if (f === "south") { const vb = 33.6 + 0.619 * ax; if (Y >= vb - 1 && Y < vb) return ["cbranco", BR + 1.4]; }
        if (f === "south" && Y < 33 && ax <= 33 - Y) return ["cverde", 1];   // V verde das costas, acima da faixa
        return ["cbranco", BR];
      }
      return ["cverde", 1];
    }
    // QUADRIL: penas brancas (a franja verde da frente é o plano "franja", abaixo)
    // (detalhes, 27/11: a franja pintada no quadril — faixa cheia + tira no meio — lia CALÇÃO verde com cueca branca)
    // (penas pintadas no quadril, pontas em V a cada 3,5 × 4 u: testadas e DESCARTADAS — a 1 px/u liam tracinhos
    // soltos, granulado de pedra; a pena do quadril vem da plumagem na beira de baixo e das coxas)
    return ["cbranco", BR];
  };
  const tronco = { volume: K.OVO_CORPO, pinta: desenho };

  // QUADRIL (y 21–28, sobe afinando): bloco largo e raso + cruz estreita e funda em cada degrau
  K.CP("corpo", [-7.5, 21, -4.5], [15, 4, 10], tronco, { nome: "corpo_quadril" });
  K.CP("corpo", [-6.5, 21, -5.5], [13, 4, 12], tronco, { nome: "corpo_quadril_cruz" });
  K.CP("corpo", [-5.5, 25, -4.5], [11, 3, 10], tronco, { nome: "corpo_quadril_alto" });
  K.CP("corpo", [-4.5, 25, -5.5], [9, 3, 12], tronco, { nome: "corpo_quadril_alto_cruz" });
  // FAIXA (y 28–31): mais estreita que o alto do quadril, mais larga que a cintura — lê cinto amarrado
  K.CP("corpo", [-4.5, 28, -4.5], [9, 3, 9], tronco, { nome: "corpo_faixa" });
  K.CP("corpo", [-3.5, 28, -5.5], [7, 3, 11], tronco, { nome: "corpo_faixa_cruz" });
  // CINTURA (y 31–34): a parte mais fina, verde, com a ponta do V branco
  K.CP("peito", [-3.5, 31, -3.5], [7, 3, 7], tronco, { nome: "corpo_cintura" });
  K.CP("peito", [-2.5, 31, -4.5], [5, 3, 9], tronco, { nome: "corpo_cintura_cruz" });
  // PEITO (y 34–41) e o PEITO DE POMBO à frente (bojo, y 35–40, até z −6,5); costas em z +4,5 (ficha)
  K.CP("peito", [-4.5, 34, -4.5], [9, 7, 8], tronco, { nome: "corpo_peito" });
  K.CP("peito", [-3.5, 34, -5.5], [7, 7, 10], tronco, { nome: "corpo_peito_cruz" });
  // (bojo ±2,5 partia a treliça em dois planos — as colunas de fora ficavam 1 u atrás: agora o bojo é o painel inteiro)
  K.CP("peito", [-3.5, 35, -6.5], [7, 6, 3], tronco, { nome: "corpo_bojo" });
  // ALTO DO PEITO / BASE DO PESCOÇO (y 41–44), debaixo da gola
  K.CP("peito", [-3.5, 41, -4.5], [7, 3, 8], tronco, { nome: "corpo_alto" });

  // NÓ DA FAIXA nas costas (ficha de costas: no meio, y 27–29,5, saindo 1 u da faixa) e as 2 PONTAS penduradas que
  // descem em diagonal para fora sobre o quadril (ficha de costas: de ±2 em y 28 a ±6,5 em y 23; de frente aparecem na
  // beira do quadril). Pontas = planos de pano (contorno), cada uma no seu osso para balançar no andar
  const pano = (vista, X, Y, Z, f) => ["cverm", 1];
  K.CP("corpo", [-1.5, 27, 4.5], [3, 3, 2], { volume: K.OVO_CORPO, pinta: (v, X, Y) => ["cverm", Y < 28 ? 1.6 : Math.abs(X) < 1 ? 1.4 : 0.8] }, { nome: "faixa_no" });
  for (const s of [-1, 1]) {
    // (1ª: saíam do nó, ±1,6 → liam Λ no meio, onde a cauda vai ficar; a ficha as mostra saindo das quinas da faixa)
    // (cauda, 27/11: a raiz da cauda (±3) nasce logo abaixo do nó — as pontas saem das QUINAS da faixa, por fora dela,
    // como na ficha de costas)
    const lado = s < 0 ? "d" : "e", px = 4.2 * s, piv = [px, 28.6, 6.6];
    G("faixa_ponta_" + lado, "corpo", piv);
    // plano de 2 × 6,5, virado para trás (ry 180) e inclinado para fora; a coluna de dentro 1 tom mais escura (dobra)
    K.CP("faixa_ponta_" + lado, [px - 1, 22.1, 6.6], [2, 6.5, 0], {
      volume: K.OVO_CORPO,
      pinta: (v, X, Y) => ["cverm", Math.abs(X) < Math.abs(px) + 0.42 * (28.6 - Y) ? 1.6 : 1],
    }, { nome: "faixa_ponta_" + lado, rot: [0, 180, -16 * s], pivo: piv });   // (24° saía do quadril e flutuava)
  }
  // FRANJA (detalhes, 27/11): 3 FOLHAS verdes pontudas penduradas da faixa, como a ficha de frente — a do meio desce
  // entre as coxas até y 17,6, as dos lados até y 22,4; plano rente à frente do quadril (z −5,65); verde cheio, 1 px
  // mais escuro na beira de baixo e o talo do meio 1 tom mais claro
  {
    const dentro = (u, v, pts) => {
      let k = false;
      for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
        const [xa, ya] = pts[a], [xb, yb] = pts[b];
        if ((ya > v) !== (yb > v) && u < (xb - xa) * (v - ya) / (yb - ya) + xa) k = !k;
      }
      return k;
    };
    // (1ª: folhas encostadas em cima e talo claro no meio — lia CALÇÃO com listra; 2ª: vão de 1 px desde a faixa — lia
    // AVENTAL LISTRADO verde e branco) → como a ficha: uma barra verde de 2 u debaixo da faixa que se abre em 3 PONTAS,
    // com entalhes em V entre elas (o branco da saia só aparece abaixo de y 25,6)
    const FOLHAS = [[
      [-5, 28], [5, 28], [4.8, 25], [3.6, 22.2], [2.5, 25.6], [1.9, 24.5], [0.7, 20], [0, 17.4],
      [-0.7, 20], [-1.9, 24.5], [-2.5, 25.6], [-3.6, 22.2], [-4.8, 25],
    ]];
    const de = [-5, 17, -5.65], tam = [10, 11, 0];
    PC.C("corpo", de, tam, (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + tam[1] - j - 0.5;
      for (const pts of FOLHAS) {
        if (!dentro(x, y, pts)) continue;
        if (!dentro(x, y - 1, pts) && y < 27) return PC.tom("cverde", 2);
        return PC.tom("cverde", 1);
      }
      return null;
    }, { nome: "franja" });
  }
  return Cube.all.length;
};
"ok";
