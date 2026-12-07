// Faíscocó #015 v2 — ASAS: na ficha a asa fica toda sob a capa; só as penas ameixa-escuras aparecem por baixo
// (de frente em |x| 5–8,5, y 6–11; de perfil z −6..+3, y 6–9, 3 pontas). Plano 9 × 6 por lado no osso da asa (abre
// na briga), aberto como a capa.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const PENAS = ["EEEEEEE", "EEEEEEE", "EEEEEEE", "E.EE.EE", "..E..E."];   // e10 (crítico 3): 0 × 5 × 7, só as pontas sob a capa
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`asa_${l}`, "corpo", [s * 4.5, 16, -2]);
    C(`asa_${l}`, [s * 5.2, 7, -2], [0, 5, 7], (f, x, y, z) => {
      const k = Math.floor(z + 2), j = Math.floor(12 - y), Ln = PENAS[j];
      if (!Ln || Ln[k] !== "E") return null;
      return V.pl("fescuro", 1.2 + j * 0.25 + (k % 3 === 2 ? 0.6 : 0), k, j);
    }, { nome: `asa_${l}`, rot: R(0, s * 10, s * 12.5), pivo: [s * 4.5, 16, -2] });
  }
  return "asas ok";
};
