// Cocórion #005 v80 — GOLA E CAPA (27/11, método do Cocórak v80 / skill galeto-perfeito). Carregar depois de corpo e
// cabeca (usa K.planoPenas da cabeça).
// Medido na grade da ficha (altura 60):
// - de frente: gola branca ABERTA na frente (o painel do peito aparece entre as lapelas); 2 pontas por lado — a de
//   cima até ±9,4 (y 44,3), a de baixo, mais larga, até ±12,4 (y 41,3); as LAPELAS descem ao lado do painel (|x| 3,3–6)
//   até uma ponta em y 33,5, lilás do lado de dentro;
// - de costas: a MESMA estrela de pontas (±9,4 / ±12,8) e embaixo dela a CAPA em V (o V de cima termina em y 38,3, o de
//   baixo em y 34), lilás na beira de baixo de cada V;
// - de perfil: a gola dá a volta no pescoço e as pontas vão para trás (z +10,5 a +11,5).
// (1ª, descartada antes de mostrar: anel de blocos ±7,5 em volta do pescoço + pontas em planos a 55° para trás — de
// frente lia CAIXA branca em volta do pescoço e as pontas, vistas de quina, viravam tocos.)
// Agora: a estrela igual de frente e de costas é uma GOLA ALTA EM LEQUE atrás do pescoço (2 metades abertas 20° para
// trás: de frente as pontas aparecem quase inteiras dos lados da cabeça, de perfil vão para trás até z ~10,6, a ficha); os lados
// finos da gola ligam o leque às LAPELAS da frente; a capa desce em degraus rente às costas.
window.PARTE_gola = () => {
  const { G, C, tom } = PC, K = window.K;
  G("gola", "peito", [0, 42, 0]);
  const BR = 0.6, ABRE = K.GOLA_ABRE ?? 20;   // (30°: no 3/4 de costas as metades liam ASINHAS; 20° dá z 10,6 de perfil, a ficha)
  // desenho dos blocos: branco; lilás na beira de dentro das lapelas e no V de baixo da capa
  const desenho = (vista, X, Y, Z, f) => {
    const ax = Math.abs(X);
    if (f === "north" && Y < 41 && ax < 4.5) return ["cbranco", BR + 1.2];            // lapela: lado de dentro
    if (f === "south") {
      const v2 = 34.5 + ax * (4 / 6.5);                                           // V de baixo (capa)
      if (Y >= v2 - 1 && Y < v2) return ["cbranco", BR + 1.2];
    }
    return ["cbranco", BR];
  };
  const gola = { volume: K.OVO_CORPO, pinta: desenho };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // LADO DA GOLA: fino, em volta do pescoço (|x| 3,5–5,5), da frente (z −5) até o leque atrás (2ª: ±6,5 escondia a
    // raiz das pontas do leque, de frente)
    // (pescoço, 27/11: a beira de cima desceu de y 44,5 para 43,5 — o pescoço aparece entre a gola e a bochecha)
    K.CP("gola", [s > 0 ? 3.5 : -5.5, 40, -5], [2, 3.5, 7.5], gola, { nome: `gola_lado_${l}` });
    // LAPELA: desce rente à frente do peito ao lado do painel (|x| 3,5–6,5, y 35–39,5)
    // (2ª: 2 u de fundo, saindo 1 u do peito, lia CAIXINHA/bolso no 3/4 — agora placa rente, 1,1 u à frente do peito)
    K.CP("gola", [s > 0 ? 3.5 : -6.5, 35, -5.6], [3, 4.5, 1.6], gola, { nome: `gola_lapela_${l}` });
  }
  // atrás do pescoço (até o leque)
  K.CP("gola", [-5.5, 40, 2.5], [11, 4.5, 3], gola, { nome: "gola_costas" });
  // CAPA em degraus (V para baixo), rente às costas: ±6,5 (y 37,5–40) ▸ ±4,5 (35,5–37,5) ▸ ±2,5 (34–35,5)
  // (detalhes, 27/11: os degraus da capa ficam ESCONDIDOS atrás do leque, que agora desce em V até y 33,6 — eles só
  // dão a espessura vista de lado; recuados para não aparecer degrau abaixo da beira do V)
  K.CP("gola", [-6.5, 37.5, 4], [13, 2.5, 1.5], gola, { nome: "capa_1" });
  K.CP("gola", [-3.5, 36, 4], [7, 1.5, 1.5], gola, { nome: "capa_2" });
  K.CP("gola", [-1.5, 34.5, 4], [3, 1.5, 1.5], gola, { nome: "capa_3" });

  // LEQUE DA GOLA: metade = polígono no plano (u = distância do meio, ao longo do plano; v = y), medido na ficha de
  // costas e dividido por cos 30° (as pontas aparecem encurtadas de frente). Branco; 1 px lilás em TODA beira de baixo
  // (o lilás da ficha mora embaixo de cada ponta e do V)
  const c = Math.cos(ABRE * Math.PI / 180);
  // (2ª: pontas na espessura da ficha, 2–2,5 u, viravam riscos de 2 px com a faixa lilás — agora ~3,3 u na raiz)
  // (detalhes, 27/11: a beira de baixo do leque era quase reta em y 38 — de costas lia BARRA/tampo de mesa com pontas, e
  // a capa em degraus, branco no branco, sumia) → como a ficha de costas: leque e capa são UMA FLECHA — a beira de
  // baixo desce reta da ponta de baixo (±12,6 / y 41,4) até o bico do V no meio (y 33,6), com o V de dentro pintado
  const LEQUE = [[0, 45.6], [4.5, 45.4], [9.4 / c, 44.8], [7 / c, 41.8], [12.6 / c, 41.4], [0, 33.6]];
  const vV = (u) => 33.6 + u * (41.4 - 33.6) / (12.6 / c);   // beira de baixo do V (u no plano)
  const dentro = (u, v, pts) => {
    let k = false;
    for (let i = 0, j = pts.length - 1; i < pts.length; j = i++) {
      const [xi, yi] = pts[i], [xj, yj] = pts[j];
      if ((yi > v) !== (yj > v) && u < (xj - xi) * (v - yi) / (yj - yi) + xi) k = !k;
    }
    return k;
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", L = 15, Z0 = 5.6;
    const de = [s > 0 ? 0 : -L, 33, Z0], tam = [L, 13, 0];
    C("gola", de, tam, (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, v = de[1] + tam[1] - j - 0.5, u = Math.abs(x);
      if (!dentro(u, v, LEQUE)) return null;
      if (!dentro(u, v - 1, LEQUE)) return tom("cbranco", 2);
      const vi = vV(u) + 2.6;                                   // V de dentro (a dobra da capa), 1 px
      if (u < 8.6 && v >= vi - 0.5 && v < vi + 0.5) return tom("cbranco", 1.6);
      return tom("cbranco", 0);
    }, { nome: `gola_leque_${l}`, rot: [0, -s * ABRE, 0], pivo: [0, 41, Z0] });
  }
  // PONTA DAS LAPELAS: triângulo para baixo, rente à frente da lapela (z −5,6)
  for (const s of [-1, 1]) {
    const PL = [{ p: [[s * 3.5, 35.4], [s * 6.5, 35.4], [s * 4.2, 33]], t: [s * 4.2, 33], lado: s }];
    K.planoPenas("gola", `gola_lapela_ponta_${s < 0 ? "d" : "e"}`, [s > 0 ? 3.5 : -6.5, 33, -5.7], [3, 2.5, 0], PL, "x");
  }
  return Cube.all.length;
};
"ok";
