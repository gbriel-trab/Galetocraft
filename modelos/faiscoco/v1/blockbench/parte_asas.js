// Faíscocó #015 v1 — ASAS marrom-escuras por baixo da capa (ficha: de frente aparecem abaixo das abas vermelhas, de
// costas entre a capa e a cauda). Modelo ABERTO: massa 1 × 9 × 11 no osso do ombro + RÊMIGES em plano 9 × 6 saindo da
// ponta para trás e para baixo; no idle a asa fica colada (a capa por cima), na briga ela abre para fora.
// A lib espelha o x: a face de fora do lado s > 0 é "west".
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w)), fora = s > 0 ? "west" : "east";
    const o = `asa_${l}`;
    G(o, "peito", [s * 4.5, 17, -4]);
    C(o, [ladoX(4, 1), 7, -6.5], [1, 9, 11], (f, x, y, z) => {
      const j = Math.floor(16 - y), k = Math.floor(z + 6.5);
      const pena = ((Math.floor(k / 2) + j) % 2) * 0.4;
      const t = 0.6 + j * 0.2 + ((k + j) % 2) * 0.8 + (k % 4 === 3 ? 0.5 : 0);   // e3: penas em traços (régua: face chapada)
      if (f === fora) return ["mesc", t, "liso"];
      if (f === "down") return ["mesc", 2.4, "liso"];
      if (f === "up") return ["mesc", 1, "liso"];
      return ["mesc", t + 0.6, "liso"];
    }, { nome: `${o}_massa` });
    // rêmiges: 6 penas de 2 px em dente, a de trás mais comprida
    const REM = ["XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", ".XX.XXXXX", ".X..XX.XX", "......X.."];
    C(o, [ladoX(4.5, 0), 3, -2.5], [0, 6, 9], (f, x, y, z) => {
      const k = Math.floor(z + 2.5), j = Math.floor(9 - y), L = REM[j];
      if (!L || L[k] !== "X") return null;
      return V.pl("mesc", 1 + j * 0.25 + (Math.floor(k / 2) % 2) * 0.4, k, j);
    }, { nome: `${o}_remiges`, rot: R(-15, 0, 0), pivo: [s * 4.5, 9, -2.5] });
  }
  return "asas ok";
};
