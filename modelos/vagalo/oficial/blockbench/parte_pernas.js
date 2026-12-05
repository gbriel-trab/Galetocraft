// Vagaló #009 v20 — PERNAS: coxa verde-azulada de penas (3³), canela laranja 2 × 3 × 2, pé de 3 dedos para a frente + 1
// para trás, garras marrons. Ficha FRENTE: canela em |x| ~2,5 de y 4,4 a 1,2; pé de |x| 0,5 a 5,5.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(2.5), 5.5, 0]);
    G(`canela_${l}`, `coxa_${l}`, [X(2.5), 4, 0]);
    G(`pe_${l}`, `canela_${l}`, [X(2.5), 1, 0]);
    C(`coxa_${l}`, [ladoX(1, 3), 3.5, -1.5], [3, 3, 3], (f, x, y, z) => {
      if (y < 4.5 && f !== "up" && f !== "down") return ["vteal", Math.floor(f === "north" || f === "south" ? x : z) % 2 ? 3.4 : 2.2, "liso"];
      return ["vteal", f === "up" ? 2 : f === "down" ? 3.4 : 2.6];
    }, { nome: `coxa_${l}` });
    // e2: franja de penas da coxa por cima do joelho; c1 (crítico: escondia a canela, 1,5 u à vista): 4 × 2 (y 3,5–5,5)
    C(`coxa_${l}`, [ladoX(0.5, 4), 3.5, -1.6], [4, 2, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 0.5), j = Math.floor(5.5 - y);
      if (j === 1 && i % 2 === 0) return null;
      return ["vteal", j === 1 ? 1.4 : V.mix(2 + j * 0.6, x * 2, y), "liso"];
    }, { nome: `coxa_${l}_franja` });
    C(`canela_${l}`, [ladoX(1.5, 2), 1, -1], [2, 3, 2], (f, x, y) => ["vouro", f === "north" ? (Math.floor(y) % 2 ? 1.2 : 2) : f === "up" ? 1 : 2.2], { nome: `canela_${l}` });
    // c1 (crítico: 5 sólidos por pé liam chinelo e gastavam a régua): PÉ = 1 massa 5 × 1 × 4 com os 3 dedos pintados
    // (dedo, sulco escuro, dedo, sulco, dedo; garras marrons na frente) + o dedo de trás
    const col = (x) => Math.floor(s > 0 ? x : -x);
    C(`pe_${l}`, [ladoX(0, 5), 0, -4], [5, 1, 4], (f, x, y, z) => {
      const dedo = col(x) % 2 === 0;
      // c2 (prancha c1: sulco quase preto = "teclado"): o sulco é só o laranja 1 tom mais escuro
      // m2 (crítico: "teclado"): o sulco é o laranja 1 tom abaixo (#c9781c), a garra escura só na ponta do dedo
      if (f === "north") return dedo ? ["vmarrom", 3, "liso"] : ["vouro", 3.6, "liso"];
      if (f === "up") {
        if (z < -3) return dedo ? ["vmarrom", 3, "liso"] : ["vouro", 3.6, "liso"];
        return dedo ? ["vouro", V.mix(0.6 + (z + 3) * 0.25, x * 2, z * 2), "liso"] : ["vouro", 3.6, "liso"];
      }
      if (f === "down") return ["vouro", 3];
      return ["vouro", z < -3 ? 3 : 2.2, "liso"];
    }, { nome: `pe_${l}` });
    C(`pe_${l}`, [ladoX(1.5, 2), 0, 0], [2, 1, 2], (f, x, y, z) => (z > 1 && f !== "up" ? ["vmarrom", 3, "liso"] : ["vouro", f === "up" ? 0.8 : 2.2]), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
