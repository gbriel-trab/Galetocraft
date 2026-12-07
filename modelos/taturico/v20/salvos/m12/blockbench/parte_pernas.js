// Taturico #007 v20 — PERNAS e PÉS ESCAVADORES (coxa → canela → pé; pivô em cada junta; ossos filhos do corpo).
// Ficha FRENTE: as pernas saem debaixo da beira do casco em |x| ~6–9 e abrem para fora; canela ouro grossa (~3 u) com
// escamas; pé enorme: 3 dedos grossos para a frente, cada um com uma GARRA ameixa comprida e curva (~2 u) que cai até
// o chão, e o dedo de trás. Perfil: a coxa é penas marrons debaixo do casco.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(6), 7, -1]);
    G(`canela_${l}`, `coxa_${l}`, [X(7), 4.5, -1]);
    G(`pe_${l}`, `canela_${l}`, [X(7.5), 2, -1]);
    // coxa: penas marrons (só aparece debaixo da beira do casco)
    C(`coxa_${l}`, [ladoX(4.5, 4), 3.5, -3], [4, 4, 4], (f) => V.face("tmarrom", 2.4)(f), { nome: `coxa_${l}` });
    // e4: a "calça" de penas marrons da ficha (34 e PERFIL) cai em pontas por cima do alto da canela: 2 planos
    // serrilhados (frente e lado de fora), pontas de 2 tx a cada 2
    const franja = (u0) => (f, x, y, z) => {
      const u = Math.floor((f === "north" ? x : z) - u0), j = Math.floor(4.5 - y);
      if (j === 0) return ["tmarrom", 2];
      if (j === 1) return ["tmarrom", u % 2 ? 2.6 : 2];
      return u % 2 ? null : ["tmarrom", 3];
    };
    C(`coxa_${l}`, [ladoX(4.5, 4), 1.5, -3.1], [4, 3, 0], franja(s > 0 ? 4.5 : -8.5), { nome: `coxa_${l}_franja` });
    C(`coxa_${l}`, [X(8.6), 1.5, -3], [0, 3, 4], franja(-3), { nome: `coxa_${l}_franja_lado` });
    // canela: ouro com anéis de escama em arco na frente (1 tx a cada 2, 1 tom abaixo); lados lisos com grão
    C(`canela_${l}`, [ladoX(5.5, 4), 1.5, -3], [4, 3, 4], (f, x, y) => {
      if (f === "up" || f === "down") return ["tperna", 2];
      if (f === "north") return ["tperna", Math.floor(y) % 2 === 0 ? 2.2 : 1.2, "liso"];
      return ["tperna", 1.6];
    }, { nome: `canela_${l}` });
    // pé: massa 4 × 2 × 4; dedos 2 × 2 × 4 (do meio reto, os de lado abertos 30°); a garra é a ponta escura de 1 u e
    // um plano em gancho que cai até o chão à frente de cada dedo (ficha: garra ~40 % do dedo)
    const LADO = (f) => f === "east" || f === "west";
    const AMA = (f) => (LADO(f) ? ["tperna", 2] : ["tperna", f === "up" ? 1 : f === "down" ? 3 : 2.2]);
    const dedo = (zp) => (f, x, y, z) => {
      if (f === "north") return ["tgarra", y < 1 ? 3 : 2];
      if (f !== "up" && f !== "down" && z < zp + 1) return ["tgarra", y < 1 ? 3 : 1];
      if (f === "up" && z < zp + 1) return ["tgarra", 1];
      return AMA(f);
    };
    C(`pe_${l}`, [ladoX(5.5, 4), 0, -3.5], [4, 2, 4], AMA, { nome: `pe_${l}_massa` });
    const PIV = [X(7.5), 1, -3.5];
    C(`pe_${l}`, [ladoX(6.5, 2), 0, -7.5], [2, 2, 4], dedo(-7.5), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(6.5, 2), 0, -7], [2, 2, 4], dedo(-7), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 32.5, 0), pivo: PIV });
    C(`pe_${l}`, [ladoX(6.5, 2), 0, -7], [2, 2, 4], dedo(-7), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 32.5, 0), pivo: PIV });
    // m12 (crítico m11: de lado o pé de 13,5 u lia "mesa de um pé só"): dedo de trás 2 × 2 × 1 e garra em z 0,5…2,5
    C(`pe_${l}`, [ladoX(6.5, 2), 0, 0], [2, 2, 1], (f, x, y, z) => (f === "south" ? ["tgarra", 2] : AMA(f)), { nome: `pe_${l}_dedo_tras` });
    // e4: a garra do dedo de trás (ficha PERFIL), gancho para trás até o chão
    C(`pe_${l}`, [X(7.5), 0, 0.5], [0, 2, 2], (f, x, y, z) => (y >= 1 ? ["tgarra", 1] : z >= 1.5 ? ["tgarra", 2] : null), { nome: `pe_${l}_garra_tras` });
    // garra em gancho (plano a prumo no eixo do dedo): a fileira de cima sai 2 tx à frente, a de baixo desce ao chão
    const GARRA = ["LL.", ".D."];
    const garraPlano = (zp) => (f, x, y, z) => {
      const ch = (GARRA[1 - Math.floor(y)] || "")[Math.floor(z - (zp - 2))];
      return ch === "L" ? ["tgarra", 1] : ch === "D" ? ["tgarra", 2] : null;
    };
    for (const [nm, zp, rot] of [["meio", -7.5, null], ["fora", -7, R(0, -s * 32.5, 0)], ["dentro", -7, R(0, s * 32.5, 0)]])
      C(`pe_${l}`, [X(7.5), 0, zp - 2], [0, 2, 3], garraPlano(zp), Object.assign({ nome: `pe_${l}_garra_${nm}` },
        rot ? { rot, pivo: PIV } : {}));
  }
  return "pernas ok";
};
