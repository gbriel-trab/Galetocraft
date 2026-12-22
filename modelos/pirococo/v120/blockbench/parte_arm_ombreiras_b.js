// Pirococó #001 v120 — ARMADURA, peça 2, VARIANTE B: OMBREIRAS com a COR e a PONTA da ficha (29/11, crítico a12: a A
// lia CAIXA cinza com adesivo roxo — na ficha a cúpula do ombro é ROXA com friso de prata e a prata é o CRESCENTE
// embaixo, terminando em ponta). Base: parte_arm_ombreiras.js (variante A).
// Ficha: CRESCENTE DE PRATA pontudo — de frente a ponta vai para fora e para baixo até (±13,4; y 36,3), de perfil para
// trás e para baixo até (z +5,8; y 35,7); o ROXO só no alto, |x| 6,5–10.
// CRÍTICO a5 (3/10): a ombreira da v91 r1 (tampa roxa 7 × 3 × 10 + degrau) lia ALMOFADA / tampa de caixa / bolo de 2
// andares, a prata era só uma faixa, e a face da frente coplanar com a asa piscava (z-fighting). → tampa roxa só em
// |x| 6,5–10,5, caída 25°, frente em z −4,4 (0,4 à frente da asa); sem o degrau; + 1 LÂMINA-FOLHA de prata sólida em
// CRESCENTE (grossa no meio, fina nas 2 pontas, recortada em todas as faces) da quina de dentro da frente da tampa
// (|x| 7; y 42; z −3,6) até a ponta (|x| 13,4; y 36,3; z +5,8), com a face a ~40° de frente, de lado e de cima
// (K.lamina). Pintura: beira de cima clara, de baixo escura, a ponta clara; roxo só na tampa.
window.PARTE_arm_ombreiras_b = () => {
  const { G, C, tom } = PC, K = window.K;
  const O = window.OMB2 || {};
  const CAI = O.cai ?? 25;
  // crescente: a linha do meio curva para cima (c) e a meia-largura afina nas 2 pontas
  const cres = (t) => ({ c: 0.12 * Math.sin(Math.PI * t), m: t < 0.12 ? 0.3 + t * 1.6 : 0.5 * Math.pow(Math.max(0, 1 - Math.pow((t - 0.12) / 0.88, 1.6)), 0.6) });
  const folha = (t, v, f) => {
    const { c, m } = cres(t);
    if (Math.abs(v - c) > m + 0.001) return null;
    if (f === "south") return ["pprata", 2.4];
    if (f !== "north") return ["pprata", f === "up" ? 0.6 : 1.6];
    if (t > 0.86) return ["pprata", 0];                                   // ponta clara
    if (v > c + m - 0.3) return ["pprata", 0];                            // beira de cima com luz
    if (v < c - m + 0.3) return ["pprata", 2.2];                          // beira de baixo escura
    return ["pprata", 0.8];
  };
  // (a8: a lâmina-folha por fora da tampa ficava SOLTA = garra; a9: borda de prata + tampa roxa por cima lia TAMPA/livro em
  // bandeja, bolo de 2 andares, e só caía 2,6 u — a ficha cai 6–6,6 u; versões em ../salvo_2911_ombreiras_*.js)
  // → CRÍTICO a9: CASCA ∩ de 2 blocos de PRATA, sem bloco roxo: TOPO 6 × 2 × 10 (|x| 7–13, y 41–43, z −4,4 → 5,6) quase
  // reto (cai 7° para fora e 12° para trás), com a AMÊNDOA roxa PINTADA na face de cima (|x| 7,5–10,5 × z −3,5 → 2,5;
  // 3 px no meio, 1 px nas pontas, 1 px de prata clara em volta); + ABA de fora 2 × 6 × 10,5 (|x| 12,5–14,5, y 37–43),
  // metida 0,5 u no topo, encostada por fora da asa, girada para a quina de baixo e de trás cair em (z ~6; y ~35,8) —
  // de frente a ponta fica em (±13,5; 37). Lados em tom 0,3–0,4 (o motor escurece o lado).
  // (CRÍTICO a11, 4/10: o ∩ de 2 blocos lisos lia CAIXA/cofrinho — 2 u de vão até a asa na frente e ~4,7 atrás (o giro de
  // 15° com pivô na frente levantava a traseira); a aba era retângulo de perfil; a amêndoa da aba lia ESTRELA e a do topo
  // FENDA) → giro de 8° com pivô na quina de TRÁS e de baixo do topo (a frente desce e senta na asa); a aba vira CHAPA
  // RECORTADA (K.chapa) pelo arco da ficha de perfil — beira de cima reta, ponta de trás descendo, a quina de baixo da
  // frente (~3 × 3,5 u) transparente em degraus, o vermelho aparece debaixo do arco; amêndoa da aba em LENTE horizontal
  // 7 × 3 u; a do topo com 4 px no meio e 2 nas pontas (~metade da face)
  // TOPO = a cúpula ROXA: face de cima (plilas 0,6) e da frente (1,0) roxas; prata só num friso de 1 px nas beiras de
  // fora e de trás da face de cima
  const topoP = (s) => (f, i, j, w, h) => {
    if (f === "down") return tom("plilas", 3);
    if (f === "north") return tom("plilas", j === 0 ? 0.6 : 1);
    if (f === "up") {
      const fora = s > 0 ? i === 0 : i === w - 1;                        // up: x = de + (w − 1 − i) → i 0 = x maior
      return (fora || j === h - 1) ? tom("pprata", 0) : tom("plilas", 0.6);
    }
    if (f === "south") return tom("pprata", 0.6);
    return tom("plilas", 1.6);
  };
  // ABA = o CRESCENTE de prata: a beira de baixo desce em ARCO da frente (y ~41) até a ponta de trás (z ~6; y ~35,5);
  // sem a lente roxa (lia mancha); face de fora clara (0,2–0,3) e o escuro só em 1 px na beira de baixo
  const lower = (lz) => { const u = Math.max(0, Math.min(1, (lz + 4.4) / 10.5)); return 37 + 4.2 * Math.pow(1 - u, 1.8); };
  const abaF = (X, Y, Z, f, lx, ly, lz) => {
    if (ly < lower(lz)) return null;
    if (f === "down") return ["pprata", 2.4];
    if (f === "up") return ["pprata", 0.2];
    if (f === "north") return ["pprata", 0.4];
    if (f === "south") return ["pprata", 1.2];
    if (Math.abs(lx) < 13.5) return ["pprata", 1];                       // face de dentro
    if (ly < lower(lz) + 1) return ["pprata", 1.8];                        // 1 px escuro na beira de baixo
    if (ly > 42.9) return ["pprata", 0];
    return ["pprata", 0.25];
  };
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d";
    K.ossoArm(`arm_ombreira_${l}`, [7 * s, 41, 5.6]);
    G(`ombreira_${l}`, `arm_ombreira_${l}`, [7 * s, 41, 5.6], [O.tras ?? 8, 0, s * (O.cai ?? 7)]);
    C(`ombreira_${l}`, [s > 0 ? 7 : -13, 41, -4.4], [6, 2, 10], topoP(s), { nome: `ombreira_${l}_topo` });
    G(`ombreira_aba_${l}`, `ombreira_${l}`, [13.5 * s, 43, -4.4], [O.abaTras ?? -5, 0, 0]);
    K.chapa(`ombreira_aba_${l}`, `ombreira_${l}_aba`, [s > 0 ? 12.5 : -14.5, 37, -4.4], [2, 6.5, 10.5], abaF, { borda: true });
  }
  return Cube.all.length;
};
"ok";
