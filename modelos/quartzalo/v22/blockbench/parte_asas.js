// Quartzaló #013 v22 — ASAS do zero pela ficha (ASA COM GEODO).
// ATENÇÃO (bug da v21): a lib espelha o x (script +x = Blockbench −x). A face de FORA da asa do lado s > 0 é "west"
// e a do lado s < 0 é "east"; na v21 o geodo foi pintado do lado de dentro e nunca aparecia.
// - ASA FECHADA: a gota grande que cobre o lado do corpo (ficha PERFIL: do ombro até atrás da coxa), 1 sólido
//   2 × 7 × 10 descendo para trás, com o GEODO grande (~1/3 da asa) na face de fora: lente marrom-escura em diagonal,
//   o cristal branco em losango e o veio dourado saindo para a ponta; coberteiras ferrugem em cima, a beira creme
//   embaixo; as RÊMIGES em plano saindo para trás, creme com a raiz ferrugem.
// - ASA ABERTA (briga): asa de penas em 3 ossos, coberteiras ferrugem, o geodo no braço, pontas creme.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t)), "liso"];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t)), "liso"];
  // rodada b: LENTE do geodo grande (~50 % da face), amêndoa com as pontas finas, cristal branco-lilás em losango
  // 3 × 4, veio dourado contínuo de 1 px saindo do cristal até a ponta de trás; sem pontos amarelos soltos
  const GEO = [
    "RRRRRRRRRRR",   // c: cristal em losango VERTICAL 3 × 5 (o "+" lia cruz), veio de 1 px até a ponta
    "RRrGGQGrrRR",
    "RrGGQQqGGrR",
    "rGGGQQqGGGr",
    "RrGGQqqYGGr",
    "CRrGGqGGYYr",
    "CCCrrrrrrYC",
  ];
  const geo = (ch, k, r) => {
    if (ch === "Q") return ["mquartzo", 0, "liso"];
    if (ch === "q") return ["mquartzo", 2, "liso"];
    if (ch === "Y") return ["mveio", 1, "liso"];
    if (ch === "G") return ["mgeodo", 1 + (r % 2) * 0.4, "liso"];   // b3: lente bem escura (no tom 0 sumia no ferrugem)
    if (ch === "r") return fer(3.4);   // a3: borda da lente (degrau intermediário)
    if (ch === "C") return cre(1 + (k % 2) * 0.5);
    return fer(0.4 + r * 0.35 + (k % 2) * 0.4);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    const fora = s > 0 ? "west" : "east", dentro = s > 0 ? "east" : "west";
    // ---------------- ASA FECHADA ----------------
    const of = `asa_fechada_${l}`;
    G(of, "peito", [s * 4, 21, -2]);
    // a gota desce para trás acompanhando o ovo (giro 22°: a ponta de trás cai)
    const giro = { rot: R(30, 0, s * 5), pivo: [s * 4.5, 20, 1] };
    // b2: a gota em 2 sólidos (frente 2 × 7 × 6, trás 2 × 5 × 6 afinando em cima e embaixo): a caixa única lia maleta
    const pinta = (f, x, y, z) => {
      const k = Math.floor(z), r = Math.floor(21 - y);
      if (f === fora) return geo(GEO[r][k], k, r);
      if (f === "north") return r >= 5 ? cre(1.4) : fer(0.8 + r * 0.3);
      if (f === "up") return fer(0.2 + (Math.floor(k / 2) % 2) * 0.4);
      if (f === "down") return cre(1.8);
      if (f === dentro) return fer(2.6);
      return fer(1.8);
    };
    C(of, [ladoX(3.5, 2), 14, 0], [2, 7, 6], pinta, { nome: `asa_${l}_dobrada`, ...giro });
    C(of, [ladoX(3.5, 2), 15, 6], [2, 5, 5], pinta, { nome: `asa_${l}_ponta`, ...giro });
    // rêmiges: plano 7 × 8 saindo da ponta de trás, creme com a raiz ferrugem, a beira de baixo em dentes de 2 px
    const REM = [
      "XXXXXXXX",
      "XXXXXXXX",
      "XXXXXXXX",
      "XXXXXXXX",
      "..XXXXXX",
      "....XXXX",
      "......XX",
    ];
    C(of, [s * 5.6, 10, 9], [0, 9, 8], (f, x, y, z) => {
      const k = Math.floor(z - 9), j = Math.floor(19 - y), L = REM[j] || (j < 9 ? REM[REM.length - 1] : null);
      if (!L || L[k] !== "X") return null;
      if (j <= 1) return fer(1 + (Math.floor(k / 2) % 2) * 0.4);
      const borda = !REM[j + 1] || REM[j + 1][k] !== "X";
      return cre(borda ? 2 : 1 + (Math.floor(k / 2) % 2) * 0.3);
    }, { nome: `asa_${l}_remiges`, ...giro });

    // ---------------- ASA ABERTA ----------------
    const o1 = `asa_aberta_${l}`, o2 = `${o1}_meio`, o3 = `${o1}_ponta`;
    G(o1, "peito", [s * 4, 20, -1]);
    G(o2, o1, [s * 9, 20, -1]);
    G(o3, o2, [s * 17, 20.5, -1]);
    const penas = (x0, W, yTopo, H, cresce, mapa) => (f, x, y) => {
      const i = Math.floor(Math.abs(x) - x0), j = Math.floor(yTopo - y);
      const comp = H - 2 + Math.floor((i * cresce) / W) + (Math.floor(i / 2) % 2);
      if (j < 0 || j >= Math.min(H, comp)) return null;
      const ch = mapa && mapa[j] && mapa[j][i];
      if (ch === "Q") return ["mquartzo", 0.4, "liso"];
      if (ch === "Y") return ["mveio", 1, "liso"];
      if (ch === "G") return ["mgeodo", 1, "liso"];
      if (j === 0) return fer(2.4);
      if (j <= 2) return fer(0.6 + (i % 2) * 0.5);
      if (j >= comp - 3) return cre(0.4 + (j - comp + 3) * 0.4);
      return fer(1 + (i % 2) * 0.4);
    };
    C(o1, [ladoX(4, 5), 12, -1], [5, 8, 0], penas(4, 5, 20, 8, 0, ["", "", ".GGG.", "GGQGY", ".GGG."]), { nome: `${o1}_penas` });
    C(o2, [ladoX(9, 8), 10, -1], [8, 10, 0], penas(9, 8, 20, 9, 1), { nome: `${o2}_penas` });
    C(o3, [ladoX(17, 8), 8, -1], [8, 12, 0], penas(17, 8, 20.5, 9, 3), { nome: `${o3}_penas` });
  }
  return "asas ok";
};
