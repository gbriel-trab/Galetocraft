// Pirococó #001 v120 (pernas da parte 1 + BOTAS DE PENAS da parte 5, 29/11) — PERNAS E PÉS (28/11, ficha nova; molde do Cocórion v80). Geometria RETA; a abertura da ficha e
// o pé virado para fora vêm do idle.
// Medido na grade da ficha (altura 64):
// - COXA: penas vermelhas cheias (|x| 1,5–7,5, y 13,5–23; de perfil z −5 a +3), a beira de baixo em PONTAS (y 13–15);
// - CANELA dourada grossa (~2,8 u) de y 14 a 3, abrindo para fora (pé em |x| ~7);
// - PÉ: 3 dedos dourados grossos para a frente (pontas em z −11 de perfil) e 1 para trás, separados e arqueados, GARRAS
//   pretas grandes no chão (pé de ave do Cobblemon, nunca prancha).
window.PARTE_pernas = () => {
  const { G, C, tom } = PC, K = window.K;
  // coxa: vermelho com o volume do corpo e o degradê próprio; a beira de baixo em pontas (sombra entre as pontas)
  // (crítico p8: sem a franja a coxa voltou à beira RETA + retângulo escuro no meio = CALÇÃO com bolso; na ficha cada coxa
  // é uma PLUMA vinho que termina em ponta para baixo) → só pintura: nas 4 últimas fileiras o vinho afina 1 coluna por
  // fileira até 2 px na beira (ponta 1 tom mais clara), os cantos quase no marrom da canela; sem o retângulo
  const coxaPinta = (vista, X, Y, Z, f) => {
    if (f === "down") return ["pvinho", 3.6, true];
    if (Y < 17.5 && f !== "up") {
      const lado = f === "east" || f === "west";
      const u = lado ? Math.abs(Z + 1) : Math.abs(Math.abs(X) - 4.5);
      const hw = 0.6 + 0.55 * (Y - 13.5);                          // (coxa_v: com 1 + (Y − 13,5) a ponta quase não afinava) → 2 px embaixo, cheia em y ~17
      if (u > hw) return ["pvinho", 3.8, true];
      if (Y < 15) return ["pvinho", 0.6];                           // ponta mais clara
    }
    return ["pvinho", 1];
  };
  const A_COXA = window.COXA_X ?? [1.0, 4.9, 1.6, 4.5];
  const coxa = { volume: { ...K.OVO_CORPO, gy: [23, 13, 0.6] }, pinta: coxaPinta, semTracos: true };
  const ouV = (base) => ({ volume: "auto", ovoEsc: 1.6, gy: [15, 0, 1], localPinta: () => ["pmarrom", base], semTracos: true });
  const hx = h => [1, 3, 5].map(k => parseInt(h.slice(k, k + 2), 16));
  PC.RAMPA.pdedo = ["#7a4848", "#633939", "#4e2c2c", "#3a2020", "#281616"].map(hx);       // dedos (ficha #633939)
  PC.RAMPA.pgarra = ["#ffc23a", "#fcaa2c", "#e88c1e", "#c06a16", "#8c4610"].map(hx);   // (crítico p7: S ≥ 75 %, a garra lia bege/mostarda)       // garras do pé (ficha #fcb84a → #c8762a)
  // ponta da garra (a face de baixo e a última fileira de cada face) laranja-queimado; frente e lados claros (não mostarda)
  const garraPe = (f, i, j, w, h) => f === "up" ? tom("pgarra", 0) : f === "down" ? tom("pgarra", 3) : (f === "north" || j === h - 1) ? tom("pgarra", 3) : tom("pgarra", 0.4);
  const dedoP = (f, i, j, w, h) => tom("pdedo", f === "up" ? 0.6 : f === "down" ? 3 : f === "north" ? 1 : 1.4);
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", X = (a, b) => (s > 0 ? [a, b - a] : [-b, b - a]);
    G(`coxa_${l}`, "pirococo", [s * 4.5, 21, -1]);
    // (n4: coxa de largura igual até embaixo lia BERMUDA) → coxinha: o bloco largo para em y 16,5 e só a cruz estreita desce
    // (w15: medido no mapa da FRENTE da ficha, em y 17–20 as coxas ameixa vão só até |x| ~5, as penas de dentro da asa
    // (vermelho/laranja) ficam em |x| 6–7 e a asa em 8–14; a coxa ia até 7,5 e a asa fechada no "C" da ficha a atravessava)
    // → coxa até |x| 4,9 (cruz 4,5), estreitando por fora; canela e bota no lugar
    { const [x0, w] = X(A_COXA[0], A_COXA[1]); K.CP(`coxa_${l}`, [x0, 16.5, -5], [w, 6.5, 8], coxa, { nome: `coxa_${l}` }); }
    { const [x0, w] = X(A_COXA[2], A_COXA[3]); K.CP(`coxa_${l}`, [x0, 13.5, -6], [w, 9.5, 10], coxa, { nome: `coxa_cruz_${l}` }); }
    // (crítico p5/p7: a franja em plano na frente da coxa virava FIAPOS de perfil — plano visto de quina) → fora; a coxa
    // termina na cruz; a bota de penas fica logo abaixo
    G(`canela_${l}`, `coxa_${l}`, [s * 4.5, 15, -1]);
    { const [x0, w] = X(3.1, 5.9); K.CP(`canela_${l}`, [x0, 3.5, -2.4], [w, 12, 2.8], ouV(1), { nome: `canela_${l}` }); }
    // junta grossa logo abaixo das penas (o "joelho" de trás da ave; canela reta saindo da coxa lia palito)
    { const [x0, w] = X(2.5, 6.5); K.CP(`canela_${l}`, [x0, 11.5, -3], [w, 3, 4], ouV(1), { nome: `junta_${l}` }); }
    // BOTA DE PENAS (parte 5, 29/11; ficha v3, revisao/grade_{frente,perfil}_pe.png): colar de penas VERMELHAS pontudas em
    // volta da canela, y 7 → 12 (|x| 1,5–6 de frente; z −2 → +5 de perfil), 5 pontas para cima e para fora, a canela
    // marrom aparecendo abaixo (y 3,5–7). Receita: 1 SÓLIDO 5 × 5 × 5 girado 45° em y (as quinas apontam para frente, trás
    // e lados = pontas na silhueta de todo ângulo), recortado por transparência (K.chapa com borda): a beira de cima de
    // cada face em 2 pontas (dente de 2,4 u), tons de pena (ponta clara, base escura, risco no meio)
    {
      // (p5a: cubo 5 × 5 com dentes de 2,6 lia FAIXA/coroa; p5b: cone recortado com pontas de 1 px lia SAIA DE FRANJA — a
      // ficha tem poucas pontas LARGAS) → anel vermelho 4,4 × 2,4 em volta da canela (y 7–9,4) + 4 PONTAS SÓLIDAS largas
      // (2,2 → 1,6, 2 segmentos) abrindo para cima e para fora: frente, trás e os 2 lados — de frente lê a flor de pontas
      // da ficha (centro para cima, lados para fora), de perfil a frente e a trás
      const rotDe = (d) => { const n = Math.hypot(...d), [dx, dy, dz] = d.map(v => v / n);
        return [-Math.asin(dz) * 180 / Math.PI, 0, Math.atan2(dx, dy) * 180 / Math.PI]; };
      const fimP = (bb, d, Lq) => { const n = Math.hypot(...d); return bb.map((v, q) => v + d[q] / n * Lq); };
      // (p5a faixa/coroa; p5b saia de franja; p5c bonequinho de braços; p6 copo com CORAÇÃO — 4 tentativas, o crítico pediu
      // OPÇÕES ao dono) → window.BOTA_OPC: A = tulipa de 5 pontas por vista (anel + 8 pontas de 1 segmento: frente/trás 8°
      // c. 4, diagonais 30° c. 3,4, lados 50° c. 2,4); B = tulipa leve (anel + 4 pontas diagonais 2 × 3,4 a 30°).
      // Pintura nas duas: degradê ao longo da ponta (base 2,4 → ponta 0,6, 1 px claro), topo na sombra, anel liso 2,4
      const cx = s * 4.5, cz = -1;
      C(`canela_${l}`, [cx - 1.8, 7, cz - 1.8], [3.6, 1.6, 3.6], (f, i, j, w, h) => tom("pasa", 2.4), { nome: `bota_${l}` });
      const pontaB = (f, i, j, w, h) => f === "up" ? tom("pasa", 2) : f === "down" ? tom("pasa", 2.8)
        : tom("pasa", j === 0 ? 0.2 : 2.4 - 1.8 * (1 - j / Math.max(1, h - 1)));
      // (crítico p7: tirar a A — 18 peças lendo cupcake, tapava o V) → B (4 pontas diagonais de 1 segmento) × D (as mesmas
      // 4 pontas em 2 ELOS, raiz 2,2 → ponta 1,3 que curva 25° mais para fora: a receita do cacho e do chifre desta v120)
      const opc = window.BOTA_OPC || "D";
      const seg = (t0, t1) => (f, i, j, w, h) => f === "up" ? tom("pasa", 1.4) : f === "down" ? tom("pasa", 2.8)
        : tom("pasa", t0 + (t1 - t0) * (1 - j / Math.max(1, h - 1)));
      [[1, -1], [-1, -1], [1, 1], [-1, 1]].forEach(([hx, hz], q) => {
        const n = Math.SQRT2, ux = hx / n, uz = hz / n;
        if (opc === "B") {
          const a1 = 30 * Math.PI / 180, b0 = [cx + ux * 1.4, 8.2, cz + uz * 1.4], d0 = [ux * Math.sin(a1), Math.cos(a1), uz * Math.sin(a1)];
          C(`canela_${l}`, [b0[0] - 1, b0[1], b0[2] - 1], [2, 3.4, 2], pontaB, { nome: `bota_${l}_p${q}`, rot: rotDe(d0), pivo: b0 });
          return;
        }
        const a1 = 22 * Math.PI / 180, a2 = 47 * Math.PI / 180;
        const b0 = [cx + ux * 1.2, 8.2, cz + uz * 1.2], d0 = [ux * Math.sin(a1), Math.cos(a1), uz * Math.sin(a1)];
        C(`canela_${l}`, [b0[0] - 1.1, b0[1], b0[2] - 1.1], [2.2, 2.4, 2.2], seg(2.4, 1.6), { nome: `bota_${l}_p${q}`, rot: rotDe(d0), pivo: b0 });
        const b1 = fimP(b0, d0, 2.1), d1 = [ux * Math.sin(a2), Math.cos(a2), uz * Math.sin(a2)];
        C(`canela_${l}`, [b1[0] - 0.65, b1[1], b1[2] - 0.65], [1.3, 2.4, 1.3], seg(1.6, 0.6), { nome: `bota_${l}_p${q}b`, rot: rotDe(d1), pivo: b1 });
      });
    }
    // PÉ (crítico p6: dedo deitado no chão + garra curta a 20° = FÓSFORO de perfil, TECLAS de frente; pé reto) → receita
    // do Cocórak aprovado: osso do pé girado 12° para fora; dedos saem do ALTO do tornozelo (pivô y 3), arqueados 15°, em
    // leque ±30°; a garra 2 × 1,8 × 3,6 continua a linha do dedo com a ponta no chão, afinada por transparência
    // (garraPonta); topo e lados claros, o tom 3 só na ponta e embaixo
    G(`pe_${l}`, `canela_${l}`, [s * 4.5, 3.5, -1], [0, -12 * s, 0]);
    { const [x0, w] = X(2.8, 6.2); K.CP(`pe_${l}`, [x0, 1.2, -3], [w, 2.8, 4], ouV(1), { nome: `pe_${l}` }); }
    // (crítico p7: o garraPonta do Cocórak a 2 texels de largura apagava fileiras inteiras = buracos e pontilhado; garra 2 ×
    // 3,6 lia DADO na ponta do dedo) → molde do Cocórion: garra 1,6 × 1,4 × 4 (≥ 3× a espessura), raiz 0,6 DENTRO do dedo,
    // girada 20° para o chão; topo e lados no tom 0, ponta e baixo no 2,5 (sem transparência)
    const garraC = (f, i, j, w, h) => {
      const fz = f === "east" ? i : f === "west" ? w - 1 - i : (f === "up" || f === "down") ? h - 1 - j : -1;   // 0 = ponta
      if (f === "north" || f === "down" || fz === 0) return tom("pgarra", 2.5);
      return tom("pgarra", 0);
    };
    [-30, 0, 30].forEach((yaw, k) => {
      const d = `dedo_${l}_${k + 1}`, px = s * 4.5;
      G(d, `pe_${l}`, [px, 3, -2.5], [window.DEDO_ARCO_T ?? 15, yaw * s, 0]);
      C(d, [px - 1.1, 1.8, -8], [2.2, 2.2, 5.5], dedoP, { nome: d });
      // (medido no mundo: com o dedo já arqueado 15°, a garra a 20° descia a y −1,43, enterrada; a 0° a ponta fica em y ~−0,2)
      G(`${d}_g`, d, [px, 2.7, -7.4], [window.GARRA_PE_T ?? 0, 0, 0]);
      C(`${d}_g`, [px - 0.8, 2.15, -11.4], [1.6, 1.4, 4], garraC, { nome: `unha_${l}_${k + 1}` });
    });
    G(`dedo_${l}_tras`, `pe_${l}`, [s * 4.5, 1.4, 0.5]);
    K.CP(`dedo_${l}_tras`, [s * 4.5 - 0.9, 0.4, 0.5], [1.8, 1.5, 3.2], ouV(1), { nome: `dedo_${l}_tras` });
    G(`dedo_${l}_tras_g`, `dedo_${l}_tras`, [s * 4.5, 1.1, 3.2], [-20, 0, 0]);
    C(`dedo_${l}_tras_g`, [s * 4.5 - 0.7, 0.5, 3.2], [1.4, 1.2, 2.6], (f, i, j, w, h) => tom("pgarra", f === "south" || f === "down" ? 2.5 : 0.4), { nome: `unha_${l}_tras` });
  }
  return Cube.all.length;
};
"ok";
