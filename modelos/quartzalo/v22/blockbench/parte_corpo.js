// Quartzaló #013 v22 (rodada b) — CORPO refeito do zero pela ficha PERFIL/34.
// Crítico a5 (4/10): "caixote deitado, cabeça sem pescoço". Causa: o peito girava R(−15), que ABAIXA a frente
// (convenção do script: R(+θ) levanta a frente −z e tomba o topo para trás).
// Agora: OVO em pé inclinado 30° (peito alto na frente, traseiro baixo atrás das pernas), PEITO creme alto saindo na
// frente, PESCOÇO creme 4 × 6 × 4 visível de perfil (a crina só na metade de trás), cabeça recuada sobre o peito.
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 0; PC.OFF = {};
  G("quartzalo", null, [0, 0, 0]);
  G("corpo", "quartzalo", [0, 13, 0]);
  G("peito", "corpo", [0, 18, -1]);
  G("gravata", "peito", [0, 20, -5]);       // osso vazio (as animações citam)

  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t))];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t))];
  const dente = (v) => (Math.floor(v) % 2 ? 0.5 : 0);

  // OVO 7 × 7 × 13 girado 30°: frente (north) = peito creme; lados com o creme no terço da frente (divisa serrilhada);
  // em cima (vira as costas) ferrugem; embaixo creme na frente, ferrugem atrás; traseira (south) ferrugem
  C("corpo", [-3.5, 12.5, -5.5], [7, 7, 13], (f, x, y, z) => {
    const r = 19.5 - y;
    if (f === "north") return cre(0.6 + Math.abs(x) * 0.2 + r * 0.1);
    if (f === "up") return z < -3.5 + dente(x) ? cre(1) : fer(0.6 + Math.abs(x) * 0.15 + (z > 3 ? 0.4 : 0));
    if (f === "down") return z < 1 + dente(x) ? cre(1.8 + Math.abs(x) * 0.1) : fer(2.6);
    if (f === "south") return fer(1.8 + r * 0.15);
    return z < -2 - r * 0.25 + dente(y) ? cre(1.2 + (z + 5.5) * 0.25) : fer(1 + r * 0.2 + (z > 3 ? 0.5 : 0));
  }, { nome: "tronco", rot: R(30, 0, 0), pivo: [0, 16, 1] });

  // PEITO creme 6 × 6 × 3 saindo na frente e no alto do ovo (o "peito de galo de rinha" da ficha)
  C("peito", [-3, 14, -9], [6, 8, 3], (f, x, y, z) => {   // c: 8 de altura, 3 de saliência
    const r = 22 - y;
    if (f === "south") return fer(1.6);
    if (f === "up") return cre(0.6);
    if (f === "down") return cre(2.2);
    if (f === "north") return cre(0.4 + Math.abs(x) * 0.25 + r * 0.12);
    return cre(1.2 + r * 0.12);
  }, { nome: "peito", rot: R(10, 0, 0), pivo: [0, 18, -7.5] });

  // PESCOÇO 4 × 6 × 4: frente e metade da frente dos lados creme, atrás ferrugem; inclina a ponta para a frente
  C("peito", [-2, 21, -7], [4, 6, 4], (f, x, y, z) => {
    const r = 27 - y;
    if (f === "north") return cre(0.4 + Math.abs(x) * 0.3 + r * 0.06);
    if (f === "south") return fer(1.2 + r * 0.12);
    if (f === "up" || f === "down") return z < -5 ? cre(1.2) : fer(1.6);
    return z < -5 + dente(y) ? cre(1 + r * 0.08) : fer(1 + r * 0.12);
  }, { nome: "pescoco", rot: R(-10, 0, 0), pivo: [0, 21, -5] });

  // CRINA (hackles): só na metade de TRÁS do pescoço, para o creme da frente aparecer de perfil.
  // Costas: plano 6 × 8 da nuca caindo sobre os ombros, a ponta solta para trás. Lados: plano 4 × 6 por lado.
  const CRINA_C = [
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XXXXXX",
    "XX..XX",
    "X....X",
  ];
  C("peito", [-3, 19, -2.9], [6, 8, 0], (f, x, y) => {
    const i = Math.floor(x + 3), j = Math.floor(27 - y), L = CRINA_C[j];
    if (!L || L[i] !== "X") return null;
    const ponta = !CRINA_C[j + 1] || CRINA_C[j + 1][i] !== "X";
    return fer(ponta ? 2.4 : 0.6 + j * 0.15 + (Math.floor(i / 2) % 2) * 0.5);
  }, { nome: "crina_costas", rot: R(-20, 0, 0), pivo: [0, 27, -2.9] });
  const CRINA_L = [
    "XXXX",
    "XXXX",
    "XXXX",
    "XXXX",
    ".XXX",
    "..XX",
  ];
  for (const s of [-1, 1])
    C("peito", [s * 2.1, 21, -4.5], [0, 6, 4], (f, x, y, z) => {
      const k = Math.floor(z + 4.5), j = Math.floor(27 - y), L = CRINA_L[j];
      if (!L || L[k] !== "X") return null;
      const ponta = !CRINA_L[j + 1] || CRINA_L[j + 1][k] !== "X";
      return fer(ponta ? 2.2 : 0.8 + j * 0.15 + (Math.floor(k / 2) % 2) * 0.5);
    }, { nome: `crina_${s < 0 ? "d" : "e"}`, rot: R(0, s * 10, 0), pivo: [s * 2.1, 27, -2.5] });
  return "corpo ok";
};
