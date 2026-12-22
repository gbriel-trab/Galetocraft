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
  C("capa", [-5, 18.5, -9], [10, 0, 11], (f, x, y, z) => Math.abs(x) < 2.5 && z < -4 ? null : V.pl("mverm", 0.6 + Math.abs(x) * 0.12 + (z + 9) * 0.06, x + 5, z + 9), { nome: "capa_gola" });   // e2: plano (tronco ≤ 6 sólidos), vazado no pescoço
  // ABAS LATERAIS: abrem embaixo (rz 15°), emblema na face de fora, barra de baixo em dentes de 2 px
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", fora = s > 0 ? "west" : "east";
    C(`capa_${l}`, [s * 5.5, 7, -9.5], [0, 11, 13],   /* e2: plano */ (f, x, y, z) => {
      const k = Math.floor(z + 9.5), j = Math.floor(18 - y);
      if (j === 10 && Math.floor(k / 2) % 2) return null;   // dentes na barra
      {
        const e = (EMB[j - 2] || "")[k - 3];
        if (e === "Y") return ["mouro", 1 + (j - 2) * 0.1, "liso"];
        return ver(0.6 + j * 0.15 + (k > 9 ? 0.4 : 0) + (Math.floor(k / 2) % 2) * 0.2);
      }
      if (f === "up") return ver(0.6);
      if (f === "down") return ver(2.8);
      if (f === "north" || f === "south") return ver(1.8);
      return ver(2.6);   // forro
    }, { nome: `capa_${l}_aba`, rot: R(0, 0, s * 25), pivo: [s * 5, 18.5, -4] });   // e2 (sinal medido: -s fechava para dentro): abre mais (de frente a ficha alarga até |x| ≈ 10)
  }
  // FRENTE (e3, de frente a capa sumia: as abas ficavam de fio): 2 painéis em plano caindo dos ombros, a borda de
  // dentro em diagonal (abre o V do peito creme embaixo), emblema pequeno não (a ficha só tem o emblema nas abas)
  const FR = ["..XXX", "..XXX", ".XXXX", ".XXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXX.", "XXX..", "X.X.."];
  for (const s of [1, -1])
    C(`capa_${s > 0 ? "e" : "d"}`, [s > 0 ? 3 : -8, 7, -10.6], [5, 11, 0], (f, x, y) => {
      const i = s > 0 ? Math.floor(7.99 - x) : Math.floor(x + 8), j = Math.floor(18 - y), L = FR[j];
      if (!L || L[4 - i] !== "X") return null;
      return V.pl("mverm", 0.8 + j * 0.12 + (i === 0 ? 0.6 : 0), i, j);
    }, { nome: `capa_${s > 0 ? "e" : "d"}_frente`, rot: R(-10, 0, 0), pivo: [0, 18, -10.6] });
  // PAINEL DE TRÁS: cobre as costas, abre um pouco embaixo
  C("capa", [-5.5, 7, 5.5], [11, 11, 0],   /* e2: plano */ (f, x, y) => {
    const j = Math.floor(18 - y), i = Math.floor(x + 5.5);
    if (j === 10 && Math.floor(i / 2) % 2) return null;
    if (f === "south") return ver(0.8 + j * 0.15 + (Math.floor(i / 2) % 2) * 0.3);
    return ver(2.4);
  }, { nome: "capa_costas", rot: R(-15, 0, 0), pivo: [0, 18, 5.5] });   // e3: fora do corpo (z 5,5), aparece de costas

  // LANTERNA: argola + corrente 1 × 2 × 1, tampa 2 × 1 × 2, corpo 3 × 4 × 3 com a janela acesa, base 2 × 1 × 2
  const bz = (t) => ["mbronze", t, "liso"];
  C("lanterna", [0, 14, -12.5], [0, 3, 1], () => bz(2.4), { nome: "lanterna_corrente" });   // e2: corrente em plano
  C("lanterna", [-1, 14, -13], [2, 1, 2], (f) => bz(f === "up" ? 0.8 : 2), { nome: "lanterna_tampa" });
  C("lanterna", [-1.5, 10, -13.5], [3, 4, 3], (f, x, y, z) => {
    if (f === "up" || f === "down") return bz(f === "up" ? 1.2 : 3);
    const a = f === "north" || f === "south" ? x : z + 12;
    const janela = Math.abs(a) < 1 && y > 10.5 && y < 13.5;
    if (janela) return ["mluz", y > 12 ? 0 : 1, "liso"];
    return bz(1.2 + (y < 11 ? 0.8 : 0));
  }, { nome: "lanterna_corpo" });
  return "capa ok";
};
