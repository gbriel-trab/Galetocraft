// Faíscocó #015 v1 — CAPA e LANTERNA, do zero pela ficha.
// CAPA vermelha sobre os ombros e as costas, aberta na frente (o peito creme aparece em V): gola 10 × 1 × 11 em cima,
// abas laterais 1 × 11 × 13 abrindo embaixo (de frente a capa alarga até |x| ≈ 9, como na ficha), painel de trás
// 10 × 11 × 1; EMBLEMA amarelo em espiral quadrada no meio de cada aba; barra de baixo em dentes.
// LANTERNA de bronze pendurada no peito pela corrente da gola, com a janela acesa (brilha).
window.PARTE_capa = function () {
  const { G } = PC, { C, R } = V;
  G("capa", "peito", [0, 18.5, -4]);
  G("capa_e", "capa", [5, 18.5, -4]);
  G("capa_d", "capa", [-5, 18.5, -4]);
  G("lanterna", "peito", [0, 16.5, -12]);

  const ver = (t) => ["mverm", Math.max(0, Math.min(4, t))];
  // emblema 7 × 7 (k da frente para trás, j de cima para baixo): espiral quadrada amarela
  const EMB = ["YYYYYYY", "Y.....Y", "Y.YYY.Y", "Y.Y.Y.Y", "Y.Y...Y", "Y.YYYYY", "Y......"];
  // GOLA: o topo da capa sobre os ombros, contornando o pescoço
  C("capa", [-5, 17.5, -9], [10, 1, 11], (f, x, y, z) => {
    if (f === "up") return Math.abs(x) < 2.5 && z < -4 ? ver(2.2) : ver(0.6 + Math.abs(x) * 0.1 + (z + 9) * 0.05);
    if (f === "north") return ver(1.6);
    return ver(2);
  }, { nome: "capa_gola" });
  // ABAS LATERAIS: abrem embaixo (rz 15°), emblema na face de fora, barra de baixo em dentes de 2 px
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", fora = s > 0 ? "west" : "east";
    C(`capa_${l}`, [s > 0 ? 5 : -6, 7, -9.5], [1, 11, 13], (f, x, y, z) => {
      const k = Math.floor(z + 9.5), j = Math.floor(18 - y);
      if (j === 10 && Math.floor(k / 2) % 2) return null;   // dentes na barra
      if (f === fora) {
        const e = (EMB[j - 2] || "")[k - 3];
        if (e === "Y") return ["mouro", 1 + (j - 2) * 0.1, "liso"];
        return ver(0.6 + j * 0.15 + (k > 9 ? 0.4 : 0) + (Math.floor(k / 2) % 2) * 0.2);
      }
      if (f === "up") return ver(0.6);
      if (f === "down") return ver(2.8);
      if (f === "north" || f === "south") return ver(1.8);
      return ver(2.6);   // forro
    }, { nome: `capa_${l}_aba`, rot: R(0, 0, -s * 15), pivo: [s * 5, 18.5, -4] });
  }
  // PAINEL DE TRÁS: cobre as costas, abre um pouco embaixo
  C("capa", [-5, 7, 3], [10, 11, 1], (f, x, y) => {
    const j = Math.floor(18 - y), i = Math.floor(x + 5);
    if (j === 10 && Math.floor(i / 2) % 2) return null;
    if (f === "south") return ver(0.8 + j * 0.15 + (Math.floor(i / 2) % 2) * 0.3);
    return ver(2.4);
  }, { nome: "capa_costas", rot: R(-12.5, 0, 0), pivo: [0, 18, 3] });

  // LANTERNA: argola + corrente 1 × 2 × 1, tampa 2 × 1 × 2, corpo 3 × 4 × 3 com a janela acesa, base 2 × 1 × 2
  const bz = (t) => ["mbronze", t, "liso"];
  C("lanterna", [-0.5, 15, -12.5], [1, 2, 1], () => bz(2.4), { nome: "lanterna_corrente" });
  C("lanterna", [-1, 14, -13], [2, 1, 2], (f) => bz(f === "up" ? 0.8 : 2), { nome: "lanterna_tampa" });
  C("lanterna", [-1.5, 10, -13.5], [3, 4, 3], (f, x, y, z) => {
    if (f === "up" || f === "down") return bz(f === "up" ? 1.2 : 3);
    const a = f === "north" || f === "south" ? x : z + 12;
    const janela = Math.abs(a) < 1 && y > 10.5 && y < 13.5;
    if (janela) return ["mluz", y > 12 ? 0 : 1, "liso"];
    return bz(1.2 + (y < 11 ? 0.8 : 0));
  }, { nome: "lanterna_corpo" });
  C("lanterna", [-1, 9, -13], [2, 1, 2], (f) => bz(f === "down" ? 3.2 : 2), { nome: "lanterna_base" });
  return "capa ok";
};
