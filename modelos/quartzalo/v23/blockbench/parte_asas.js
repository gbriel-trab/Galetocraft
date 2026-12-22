// Quartzaló #013 v23 — ASAS, do zero pela ficha (PERFIL + ASA COM GEODO).
// A lib espelha o x: a face de FORA da asa do lado s > 0 é "west" e a do lado s < 0 é "east".
// - ASA FECHADA (ficha perfil: do ombro em z −6, y 19 até a ponta em z +6, y 7, ~45°): sólido 2 × 6 × 11 girado 35°
//   com a LENTE escura do geodo (amêndoa, ~metade da face), o cristal branco em losango em pé, o veio dourado de 1 px
//   correndo para trás; coberteiras ferrugem em cima, beira creme embaixo. RÊMIGES num plano que leva a ponta até
//   z +6, y 7: marrom-escuro em cima, creme embaixo, a beira em dentes de 2 px.
// - ASA ABERTA (briga): 3 ossos; coberteiras ferrugem, o geodo no braço, as rêmiges compridas separadas na ponta.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t)), "liso"];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t)), "liso"];
  // face de fora 11 × 6 (k = z + 7, r = 19 − y). R ferrugem · r borda da lente · G lente · Q/q cristal · Y veio · C creme
  // d11 (estudo Unfezant/Talonflame): a ASA FECHADA é um PAINEL em gota COLADO no lado do corpo (plano recortado,
  // pintado com o geodo), mais um ombro 1 × 4 × 4 que dá a espessura de frente; a caixa 2 u espetada lia placa/maleta.
  // Painel 13 × 9 (k = z + 4 da frente para trás, j = 19 − y): R coberteiras · r borda escura · G lente do geodo ·
  // Q/q cristal · Y veio dourado · C pontas creme
  // e3: gota maior e mais alta (ficha: a asa cobre o lado do corpo do ombro, junto ao pescoço, até atrás da coxa)
  // e6 (crítico e5: "o geodo sumiu, o veio se perdeu"): LENTE em amêndoa diagonal ~12 × 5 do ombro à ponta, bem escura;
  // CRISTAL 4 × 6 (O contorno, Q faces, W miolo); VEIO contínuo de 1 px, sinuoso, do cristal até a ponta
  // e14 (crítico e13: "disco roxo lê olho/botão"): sem lente; metade de baixo marrom-escura, CRISTAL em losango
  // 3 × 4 com contorno de 1 px (O), branco (W) e lado lilás (Q); VEIO dourado (Y) em arco de 1 px
  const ASA = [
    "..RRRRRR.......",
    ".RRRRRRRRRR....",
    "RRRRRRRRRRRRR..",
    "RRRRRORRRRRRRR.",
    "RRRROWORRRRRRRR",
    "ddrOWQQOYdRRRRR",
    "dddOWQQOddYdrRR",
    "CdddOQOdddYYdrR",
    ".CdddOdddddYdd.",
    "..CCddddddddY..",
    "....CCCCCddY...",
  ];
  const pinta = (ch, k, j) => {
    if (ch === "W") return ["mcristal", 0, "liso"];
    if (ch === "Q") return ["mcristal", 1, "liso"];
    if (ch === "O") return ["mcristal", 2.8, "liso"];
    if (ch === "d") return ["mfer2", 1.6 + j * 0.08 + ((Math.floor(k / 2) + j) % 2) * 0.4, "liso"];   // e26: degraus mais curtos (salto de luz)
    if (ch === "Y") return ["mveio", 2, "liso"];
    if (ch === "r") return fer(1.8);
    if (ch === "C") return V.pl("mlilas", 0.6 + (k % 2) * 0.5, k, j);
    return V.pl("mroxo", 0.4 + j * 0.25 + (Math.floor(k / 2) % 2) * 0.5, k, j);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    const fora = s > 0 ? "west" : "east";
    // ---------------- ASA FECHADA ----------------
    const of = `asa_fechada_${l}`;
    G(of, "peito", [s * 4, 22, -5]);   // e22: ombro alto (ficha: a asa nasce na base do pescoço)
    const giro = { rot: R(22.5, 0, -s * 7.5), pivo: [s * 4, 22, -5] };   // e21: rz 15°, sino de frente (ponta em |x| ≈ 8,5)   // e17 (crítico e15: "pilar de frente"): a asa abre embaixo, em capa
    // MASSA da asa 2 × 7 × 12 por dentro do painel (de frente a asa tem espessura; o painel recortado dá o contorno)
    C(of, [ladoX(4, 2), 13, -3], [2, 6, 8], (f, x, y, z) => {   /* e31: massa 2 × 6 × 8 por dentro; a silhueta é o plano em gota */
      const j = Math.floor(22 - y), k = Math.floor(z + 5);
      const v = ((Math.floor(k / 2) + j + Math.floor(x)) % 3) * 0.5 + (j > 4 ? 0.3 : 0);   // matéria em traços (sem ela a régua dá área chapada)
      if (f === "north") return j === 6 && x * s > 0 ? ["mveio", 1, "liso"] : j >= 4 ? ["mfer2", 2.6 + v, "liso"] : fer(0.8 + j * 0.2 + v);   // e20: de frente marrom-escura com 1 px de veio
      if (f === "up") return fer(0.6 + v);
      if (f === "down") return ["mfer2", 2.8 + v, "liso"];
      if ((f === fora || f === "down" || f === "south") && (j - 5) * 2 + k > 15) return ["mfer2", 3.4 + v * 0.4, "liso"];   // e30 (crítico e29: "mala"): canto baixo-trás em degraus de 2 px, escuro sobre escuro (gota)
      if (f === fora) return ["mfer2", 2.2 + v * 0.6, "liso"];   // e31: escondida pela gota   /* e26: o creme fica nas rêmiges; veio mais fechado */   // e26: o geodo inteiro na massa (o painel por cima era remendo)
      return ["mfer2", 2.4 + v, "liso"];
    }, { nome: `asa_${l}_massa`, ...giro });
    // e31 (crítico e30: "maleta"): GOTA 12 × 10 em plano na face de fora, redonda no ombro, ponta para trás e para baixo
    const GOTA = ["..XXXXX.....", ".XXXXXXXX...", "XXXXXXXXXX..", "XXXXXXXXXXX.", "XXXXXXXXXXXX",
                  ".XXXXXXXXXXX", "..XXXXXXXXXX", "...XXXXXXXXX", ".....XXXXXXX", "........XXXX"];
    C(of, [ladoX(6.05, 0), 11, -5], [0, 10, 12], (f, x, y, z) => {
      const j = Math.floor(21 - y), k = Math.floor(z + 5), L = GOTA[j];
      if (!L || L[k] !== "X") return null;
      const c = (ASA[j + 1] || "")[k] || "d";
      return c === "Y" ? ["mveio", 2.8, "liso"] : pinta(c === "." || c === "C" ? "d" : c, k, j);
    }, { nome: `asa_${l}_gota`, ...giro });   // e14: 10°
    // e26: painel asa_dobrada apagado (plano sobre a massa = remendo, plano-alvo)
    // ombro: a espessura da asa de frente (coberteiras ferrugem), escondendo a raiz do painel
    C(of, [ladoX(3.5, 1), 17, -5], [1, 6, 5], (f, x, y, z) => {   // e3: ombro maior (de frente a asa aparece)
      if (f === fora) return pinta(ASA[Math.floor(23 - y)][Math.floor(z + 5)] || "R", Math.floor(z + 5), Math.floor(23 - y));
      if (f === "north") { const j = Math.floor(23 - y); return j >= 5 ? ["mfer2", 2.6, "liso"] : fer(1); }   // e14: borda da frente ferrugem   // e6: 3 px de veio de frente
      return fer(f === "up" ? 0.4 : f === "down" ? 2 : 1.2);
    }, { nome: `asa_${l}_ombro`, ...giro });
    // RÊMIGES creme saindo da ponta da gota para trás e para baixo, em ponta (ficha: as penas claras sob a lente)
    const REM = ["XXXXX", "XXXXX", ".XXXX", "..XX."];   // e27: 5 × 4 rente à asa (8 × 5 furava atrás do quadril)
    C(of, [s * 6, 11, 6], [0, 4, 5], (f, x, y, z) => {
      const k = Math.floor(z - 6), j = Math.floor(15 - y), L = REM[j];
      if (!L || L[k] !== "X") return null;
      const borda = !REM[j + 1] || REM[j + 1][k] !== "X" || L[k + 1] !== "X";
      return V.pl("mlilas", borda ? 2 : 0.6 + j * 0.25 + (Math.floor(k / 2) % 2) * 0.4, k, j);
    }, { nome: `asa_${l}_remiges`, ...giro });

    // ---------------- ASA ABERTA ----------------
    const o1 = `asa_aberta_${l}`, o2 = `${o1}_meio`, o3 = `${o1}_ponta`;
    G(o1, "peito", [s * 4, 19, -5]);
    G(o2, o1, [s * 9, 19, -5]);
    G(o3, o2, [s * 16, 19, -5]);
    // penas penduradas do osso: coberteiras ferrugem (3 px), depois as rêmiges creme com a ponta em dente; a ponta
    // da asa tem as rêmiges compridas e SEPARADAS (vão de 1 px a cada 3)
    const penas = (x0, W, H, cresce, mapa, separa, ext) => (f, x, y) => {
      const i = Math.floor(Math.abs(x) - x0), j = Math.floor(19 - y);
      const comp = H - 3 + Math.floor((i * cresce) / W) + (Math.floor(i / 2) % 2) + (ext && i >= W - 2 ? 2 : 0);   // e30: a última rêmige 2 u mais longa
      if (j < 0 || j >= comp) return null;
      if (ext !== undefined && j === comp - 1 && i % 2 === 1) return null;   // e30: ponta em dente de 2 px (rêmiges contáveis)
      if (separa && j > 4 && i % 3 === 2) return null;
      const ch = mapa && mapa[j] && mapa[j][i];
      if (ch === "Q") return ["mquartzo", 0.4, "liso"];
      if (ch === "W") return ["mcristal", 0, "liso"];
      if (ch === "O") return ["mcristal", 2.8, "liso"];
      if (ch === "Y") return ["mveio", 1, "liso"];
      if (ch === "G") return ["mfer2", 2.6, "liso"];
      if (j === 0) return fer(2.2);
      if (j <= 3) return fer(0.4 + (i % 2) * 0.5 + j * 0.15);
      if (j >= comp - 2) return cre(1.6);
      return V.pl("mlilas", 0.6 + (j - 4) * 0.15, i, j);
    };
    C(o1, [ladoX(4, 6), 10, -5], [6, 9, 0], penas(4, 6, 9, 1, ["", ".GOOG.", "GOWWOG", "GOWQOG", ".GOOGY", "..GYY."])   /* e32: geodo com cristal na asa aberta (briga) */, { nome: `${o1}_penas` });
    C(o2, [ladoX(9, 8), 8, -5], [8, 11, 0], penas(9, 8, 10, 2, null, false, false), { nome: `${o2}_penas` });
    C(o3, [ladoX(16, 8), 5, -5], [8, 16, 0], penas(16, 8, 10, 4, null, false, true), { nome: `${o3}_penas` });   // e20: rêmiges sem vão (lia rastelo)
  }
  return "asas ok";
};
