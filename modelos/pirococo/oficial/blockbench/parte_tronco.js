// Pirococó #001 v10 — TRONCO (esboço, 20/11/2026). Feito do zero sobre a ficha Galetário v3
// (modelos/referencias/001_pirococo_ficha_galetario_v3.png), pela régua do Cocórrego v25 no modo econômico.
//
// ESCALA: 48 unidades = 2 blocos no jogo (dimensoes.py) → densidade 1,5 (Decidueye 1,54 com 48,5 u para 1,97 bloco).
// Razões medidas na vista de frente da ficha (altura total 48 com a crista):
//   crista 48 · topo do elmo 44 · queixo 33,6 · ombreiras 28,7–33,2 (±10,5) · ponta do V da gola 25 ·
//   garras da asa 21–25,5 · asas mais largas em 19 (±11,5) · ponta do creme 14 · tufos 5–9 · pés 0–2.
// Corpo de ave esbelta (não caixote): ventre ameixa estreito, torso com o V creme, peito creme saliente, pescoço
// creme à mostra, gola em V de 2 barras (como as lapelas do Cocórrego), ombreiras de prata caídas para fora.
window.PARTE_tronco = () => {
  const { G, C, X, tom, sv, frente, penaLonga, coberta } = PC;
  // PINTURA (rodada 2): volume pela altura do mundo, sem granulado; pontilhado só na transição (sv)
  const vEsc = (y, yA, yB, a, b) => a + (b - a) * Math.max(0, Math.min(1, (yA - y) / (yA - yB)));

  // o V creme da ficha: largo no alto do peito, fechando em ponta na altura 14, com a borda em DENTE de pena
  // (1 px alternado por linha); creme claro em cima, 1 tom abaixo perto da ponta; ameixa em volta
  const vCreme = (y0, y1) => (f, i, j, w, h) => {
    const y = y1 - (j + 0.5);
    if (f === "up") return tom("ameixa", 2);
    if (f === "down") return tom("ameixa", 4);
    if (f !== "north") return sv("ameixa", vEsc(y, 27, 11, 2.2, 3.2), i, j);
    const dx = Math.abs(i + 0.5 - w / 2);
    let meia = y <= 14 ? -1 : y < 17 ? 2.5 * (y - 14) / 3 : 2.5 + 1.5 * (y - 17) / 10;
    if (y < 21) meia += (j % 2) * 0.5;                                 // borda em dente
    if (dx < meia) return (dx > meia - 1 && y < 20) || y < 16.5 ? tom("cre", 2) : tom("cre", 1);   // liso (r3: o pontilhado lia "chuvisco")
    return tom("ameixa", y > 19 ? 2 : 3);
  };
  // peito: creme LISO com a sombra da gola em cima e 1 tom abaixo na base (r4: as marquinhas em "v" liam manchas)
  const peito = (f, i, j, w, h) => {
    if (f === "south") return tom("cre", 3);
    if (f === "down") return tom("cre", 3);
    if (f === "up") return tom("cre", 2);
    if (f !== "north") return tom("cre", 2);
    return tom("cre", j === 0 || j === h - 1 ? 2 : 1);
  };
  const pescoco = (f, i, j, w, h) => {
    if (f === "south") return tom("ameixa", 3);
    if (f === "north") return j < 2 ? tom("cre", 2) : tom("cre", 1);   // sombra da barbela em cima
    if (f === "up" || f === "down") return tom("cre", 2);
    return tom("cre", Math.floor((1 - frente(f, i, w)) * w) < 2 ? 2 : 3);
  };
  // gola: barra roxa com o aro de prata na borda de fora (em cima), filete claro ao lado do aro e a ponta mais escura
  const barraGola = (s) => (f, i, j, w, h) => {
    if (f === "up") return tom("prata", 1);
    if (f === "down") return tom("roxo", 4);
    if (f === "north" || f === "south") {
      const u = s < 0 ? i : w - 1 - i;                                   // 0 = aro de prata de fora
      if (u === 0) return tom("prata", j < 2 ? 0 : 1);
      if (u === w - 1) return tom("prata", 2);                           // r19: filete de prata também por dentro
      if (j >= h - 2) return tom("roxo", 3);
      return tom("roxo", u === 1 ? 1 : 2);
    }
    return tom("prata", 2);
  };
  // ombreira: concha de prata com a placa roxa por cima, aro de prata em volta; de frente e de trás o roxo aparece
  // por dentro do aro (r10, como na ficha), e o lado de fora é a borda de prata
  const ombreira = (s) => (f, i, j, w, h) => {
    if (f === "up") return (i === 0 || i === w - 1 || j === 0 || j === h - 1) ? tom("prata", 0) : tom("roxo", i === 1 || j === 1 ? 1 : 2);
    if (f === "down") return tom("prata", 4);
    if (f === "north" || f === "south") {
      const u = (f === "north") === (s < 0) ? w - 1 - i : i;            // 0 = ponta de dentro (junto do pescoço)
      if (j === 0) return tom("prata", 0);
      if (j === h - 1) return tom("prata", 3);
      return u >= 1 && u <= w - 3 ? tom("roxo", f === "north" ? 1 : 2) : tom("prata", 1);
    }
    return tom("prata", j === 0 ? 1 : 2);
  };
  // r21 (ficha: a ombreira é PRATA POR FORA e LILÁS POR DENTRO; no jogo a borda de prata da folha, com os cantos
  // recortados, virava um fio branco serrilhado e de frente a ombreira lia "degraus cinza"): a folha de cima é uma
  // placa ROXA inteira (topo e lados roxos, sem aro próprio) — o aro de prata é a borda da concha de baixo, que sobra
  // 1 px em volta dela; só os 4 cantos de 1 px recortados, nas 3 faces que se encontram ali
  const ombreiraTopo = (f, i, j, w, h) => {
    if (f === "up") {
      if ((i === 0 || i === w - 1) && (j === 0 || j === h - 1)) return null;
      return tom("roxo", i === 1 && j > 0 && j < h - 2 ? 0 : 1);
    }
    if (f === "east" || f === "west") return (i === 0 || i === w - 1) ? null : tom("roxo", 2);
    if (f === "north" || f === "south") return (i === 0 || i === w - 1) ? null : tom("roxo", f === "north" ? 1 : 2);
    return tom("roxo", 3);
  };
  // faixa das costas: roxa com aro de prata em cima (claro) e embaixo (escuro), filete roxo claro.
  // r21 (ficha de costas: um ARCO largo, da largura da ponta de baixo da juba, com os 3 cones pendurados nele; a
  // r19 de 11 × 4 sumia embaixo da juba nova): 13 × 5, arco em 2 degraus (3 px e 1 px recortados nas pontas de cima),
  // 0,5 para trás das penas das costas (sem face coincidente) e na frente das pontas da juba
  const cima = (i, w) => (i < 1 || i >= w - 1) ? 2 : (i < 3 || i >= w - 3) ? 1 : 0;   // 1ª linha pintada da coluna
  const faixa = (f, i, j, w, h) => {
    if (f === "up") return (i < 3 || i >= w - 3) ? null : tom("prata", 0);
    if (f === "down") return tom("prata", 4);
    if (f !== "south" && f !== "north") return j < 2 ? null : tom("prata", 2);
    const c = cima(i, w);
    if (j < c) return null;
    if (j === c) return tom("prata", 0);
    if (j === h - 1) return tom("prata", 3);
    return tom("roxo", j === c + 1 ? 1 : 2);
  };
  G("pirococo", null, [0, 0, 0]);
  G("corpo", "pirococo", [0, 14, 0]);
  C("corpo", [-4, 11, -4], [8, 6, 7], vCreme(11, 17), { nome: "ventre" });
  C("corpo", [-5, 16, -5], [10, 11, 9], vCreme(16, 27), { nome: "torso" });
  // peito creme saliente: gira pelo alto (o alto é o ponto mais à frente do corpo)
  C("corpo", [-3, 18, -6.5], [6, 8, 2], peito, { nome: "peito", rot: [8, 0, 0], pivo: [0, 26, -5.5] });
  C("corpo", [-2, 26.5, -4.5], [4, 7, 4], pescoco, { nome: "pescoco", rot: [6, 0, 0], pivo: [0, 27, -2.5] });
  // gola em V: 2 barras que nascem nos ombros e se encontram na ponta (y 24), desencontradas 0,1 em z
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const z = s < 0 ? -6.7 : -6.6;
    // r8: barras de 4 (aro de prata + 3 de roxo): na ficha a gola em V é uma placa larga, não um filete
    // r19 (revisor: o V da ficha é largo e cobre quase o peito todo): barras de 5
    C("corpo", [-2.5, 24, z], [5, 8, 2], barraGola(s), { nome: `gola_${l}`, rot: [0, 0, 37 * s], pivo: [0, 24, z + 1] });
    // r10 (dono: "a ombreira está estranha, na imagem oficial ela fica acima das asas"): concha 7 × 3 × 10 POR CIMA
    // do ombro, caída só 18°, cobrindo o alto da asa inteiro (|x| 4,5–11,5, de frente a trás). A 35° ela afundava
    // dentro da asa e o canto vermelho da asa aparecia por cima dela. (e3: 5 × 3 × 7 a 38°; r7: 6 × 3 × 8 a 35°)
    C("corpo", [X(s, 4.5, 11.5)[0], 30, -5.5], [7, 3, 10], ombreira(s), { nome: `ombreira_${l}`, rot: [0, 0, 18 * s], pivo: [4.5 * s, 33, -0.5] });
    // r19 (revisor: "caixa reta caída"): 2º degrau por cima — a folha roxa 5 × 1 × 8 com aro de prata — e a ombreira
    // vira CONCHA (1 degrau, régua §3)
    C("corpo", [X(s, 5, 10)[0], 33, -4.5], [5, 1, 8], ombreiraTopo, { nome: `ombreira_${l}_topo`, rot: [0, 0, 18 * s], pivo: [4.5 * s, 33, -0.5] });
  }
  C("corpo", [-6.5, 26, 4.5], [13, 5, 2], faixa, { nome: "costas_faixa" });
  // costas: 1 caixa 12 × 21 × 2 com a face de trás recortada em 4 penas (19, 21, 21, 19)
  // pintura: escamas de cobertura nas 7 linhas de cima, penas longas embaixo (mesmos pintores das asas)
  const costas = (f, i, j, w, h) => {
    const y = 27 - j - 0.5;
    if (f === "down") return null;
    if (f === "up") return tom("verm", 1);
    if (f !== "south" && f !== "north") return j < h - 3 ? sv("verm", PC.tPena(y), i, j) : null;
    if (j < 7) return coberta(i, j, y, { h: 7 });
    return penaLonga(i, [19, 21, 21, 19], i, j, y);
  };
  C("corpo", [-6, 6, 4], [12, 21, 2], costas, { nome: "costas_penas" });
  return Cube.all.length;
};
"ok";
