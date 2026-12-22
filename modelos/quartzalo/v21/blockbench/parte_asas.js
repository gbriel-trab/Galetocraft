// Quartzaló #013 v21 — ASAS (refeitas: a capa de morcego da v20 virou bloco escuro).
// - ASA FECHADA (idle/andar): a asa de galo dobrada ao lado do corpo, 1 sólido 2 × 5 × 9 que desce para trás (giro
//   12,5°), com o GEODO da ficha na face de fora: lente marrom-escura em diagonal, o cristal branco em losango no meio
//   e o VEIO dourado cruzando; as RÊMIGES em plano saindo para trás e para baixo, alternando marrom e creme.
// - ASA ABERTA (briga): a asa de penas de verdade (3 ossos: braço, antebraço, mão), planos com as coberteiras marrons
//   em cima, o geodo no braço e as pontas creme serrilhadas embaixo.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const marrom = (t) => ["mroxo", Math.max(0, Math.min(4, t))];
  const creme = (t) => ["mlilas", Math.max(0, Math.min(4, t)), "liso"];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    const fora = s > 0 ? "east" : "west";
    // ---------------- ASA FECHADA ----------------
    const of = `asa_fechada_${l}`;
    G(of, "peito", [s * 3, 15, -1]);
    const giro = { rot: R(12.5, 0, s * 15), pivo: [s * 3.5, 14, -3.5] };   // v4: abre mais (borda de baixo a 15°)   // v3: a beira de baixo abre (de frente a asa aparece dos 2 lados, como a ficha)
    // geodo na face de fora: k = z + 3,5 (0 frente … 8 trás), r = 14 − y (0 alto … 4 baixo)
    const GEO = [
      ".........",   // v4 (crítico v3: o geodo sumia no 3/4): lente 7 × 4 em diagonal, losango 3 × 3, veio até a ponta
      "....GGGG.",
      "..GGGQGG.",
      ".GGQQQGYY",
      ".GGGQGG..",
      "..GGG....",
    ];
    C(of, [ladoX(4, 2), 8, -3.5], [2, 6, 9], (f, x, y, z) => {
      const k = Math.floor(z + 3.5), r = Math.floor(14 - y) - (y < 9 ? 0 : 0);
      if (f === fora) {
        const ch = GEO[r] && GEO[r][k];
        if (ch === "Q") return ["mquartzo", r === 3 ? 2.8 : 3.6, "liso"];   // v3: menos salto de luz (48 → ≤ 23)
        if (ch === "Y") return ["mveio", 3, "liso"];
        if (ch === "G") return ["mgeodo", 0, "liso"];
        if (r === 0) return marrom(1.2 + (k % 2) * 0.6);                  // as coberteiras de cima
        return marrom(1.4 + r * 0.2 + ((k + r) % 2) * 0.6 + (k > 6 ? 0.4 : 0));   // v3: mais perto do tom do geodo
      }
      if (f === "up") return marrom(0.6 + (k % 2) * 0.3);
      if (f === "down") return creme(2.4);
      if (f === "north") { const r = Math.floor(14 - y); return r >= 2 && r <= 4 ? (r === 3 && Math.abs(Math.abs(x) - 5) < 0.6 ? ["mquartzo", 2.4, "liso"] : ["mgeodo", 0, "liso"]) : marrom(1.4); }   // v4: a lente vista de frente
      if (f === "south") return marrom(2);
      return marrom(3);                                                  // a face de dentro (encostada no corpo)
    }, { nome: `asa_${l}_dobrada`, ...giro });
    // rêmiges: plano de lado 0 × 6 × 7 saindo da ponta de trás, 3 penas compridas (2 colunas cada), creme na ponta
    const REM = [
      "XXXXXXX",
      "XXXXXXX",
      "XXXXXX.",
      ".XXXXX.",
      ".XXXX..",
      "..XX...",
    ];
    C(of, [s * (s > 0 ? 4.4 : 4.4), 8, 4], [0, 6, 7], (f, x, y, z) => {
      const k = Math.floor(z - 4), j = Math.floor(14 - y), L = REM[j];
      if (!L || L[k] !== "X") return null;
      const ponta = !L[k + 1] || L[k + 1] !== "X";
      if (k >= 4 || ponta) return creme(0.6 + j * 0.25);
      return marrom(1 + j * 0.25 + (j % 2) * 0.3);
    }, { nome: `asa_${l}_remiges`, ...giro });

    // ---------------- ASA ABERTA ----------------
    const o1 = `asa_aberta_${l}`, o2 = `${o1}_meio`, o3 = `${o1}_ponta`;
    G(o1, "peito", [s * 3.5, 15.5, -0.5]);
    G(o2, o1, [s * 8.5, 15.5, -0.5]);
    G(o3, o2, [s * 16.5, 16, -0.5]);
    // plano de penas: H linhas a partir de yTopo; a linha 0 é o osso (marrom-escuro), as 2 seguintes as coberteiras,
    // depois o marrom e as pontas creme; a beira de baixo serrilhada, 1 pena = 2 colunas, cada pena um pouco mais
    // comprida para fora (a ponta da asa)
    const penas = (x0, W, yTopo, H, cresce, geo) => (f, x, y) => {
      const i = Math.floor(Math.abs(x) - x0), j = Math.floor(yTopo - y);
      const comp = H - 2 + Math.floor((i * cresce) / W) + (Math.floor(i / 2) % 2);
      if (j < 0 || j >= Math.min(H, comp)) return null;
      if (geo) {
        const ch = geo[j] && geo[j][i];
        if (ch === "Q") return ["mquartzo", 0.4, "liso"];
        if (ch === "Y") return ["mveio", 1, "liso"];
        if (ch === "G") return ["mgeodo", 1.4, "liso"];
      }
      if (j === 0) return marrom(2.8);
      if (j <= 2) return marrom(1.4 + (i % 2) * 0.4);
      if (j >= comp - 3) return creme(0.8 + (j - comp + 3) * 0.5);
      return marrom(0.8 + (i % 2) * 0.3 + j * 0.1);
    };
    C(o1, [ladoX(3.5, 5), 8, -0.5], [5, 8, 0], penas(3.5, 5, 16, 8, 0, ["", "", ".GGG.", "GGQGY", ".GGG."]), { nome: `${o1}_penas` });
    C(o2, [ladoX(8.5, 8), 6, -0.5], [8, 10, 0], penas(8.5, 8, 16, 9, 1), { nome: `${o2}_penas` });
    C(o3, [ladoX(16.5, 8), 4, -0.5], [8, 12, 0], penas(16.5, 8, 16, 9, 3), { nome: `${o3}_penas` });
  }
  return "asas ok";
};
