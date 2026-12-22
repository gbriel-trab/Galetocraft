// Quartzaló #013 v23 — CORPO, do zero pela ficha PERFIL medida numa grade de 34 u (7,5 px/u):
// peito creme na frente até z −10,7 em y 14–21; barriga em y 9; costas em y 15–17 até z +4; pescoço 4 u de grosso em
// y 20–25, z −6..−10; crina ferrugem da nuca aos ombros. Sinal do giro: R(+θ) levanta a frente (−z).
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  PC.DY = 3; PC.OFF = {};   // e22: corpo 3 u mais alto, perna visível ≈ 33 % (ficha 36 %)
  G("quartzalo", null, [0, 0, 0]);
  G("corpo", "quartzalo", [0, 12, 0]);
  G("peito", "corpo", [0, 18, -6]);
  G("gravata", "peito", [0, 20, -8]);   // osso vazio (as animações citam)

  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t))];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t))];
  const dente = (v) => (Math.floor(v) % 2 ? 0.5 : 0);
  // escamas de pena no creme: meia-lua de 1 tom a cada 3 fileiras, deslocada a cada fileira de penas
  const pena = (a, b) => ((Math.floor(b / 3) % 2 ? a + 1 : a) % 3 === 0 && Math.floor(b) % 3 === 2 ? 0.5 : 0);

  const crm = (t) => ["mcreme", Math.max(0, Math.min(4, t))];
  // d11 (estudo Unfezant/Talonflame do Cobblemon: corpo em BLOCOS EMPILHADOS quase retos; o tronco único girado 35°
  // lia placa diagonal / peru): COSTAS-BARRIGA 6 × 7 × 10 girada 12° + PEITO 7 × 9 × 6 na frente, mais alto, com o topo
  // tombando 10° para trás; o creme do peito sobe contínuo pelo pescoço
  C("corpo", [-4, 9.5, -5], [8, 8, 9],   // e19: tronco LARGO (Unfezant/Staraptor; de frente o corpo com as asas = 2,5 × a cabeça)
    (f, x, y, z) => {   // e14: girado 40°, mais em pé (crítico e13: "peru deitado")   // e6: 9 de comprimento, girado 30° (ovo empinado)   // e2: massa maior (o meio do galo lia fino)
    const r = 17 - y;
    if (f === "north") return Math.abs(x) < 1.5 - r * 0.15 + dente(y) * 0.5 ? crm(2.4 + r * 0.1) : ["mfer2", 2 + Math.abs(x) * 0.2 + dente(x + y) * 0.5];   // e20: a ponta do V creme continua; os flancos marrom-escuros emendam nas asas (moldura da ficha)   // e12: sob o peito, ferrugem (as asas se encontram na frente, como na ficha)
    if (f === "down") return fer(1.8 + (z + 5) * 0.12 + Math.abs(x) * 0.15 + dente(x + z) * 0.6);   // e14: barriga entre as coxas ferrugem escura
    if (f === "up") return fer(0.6 + Math.abs(x) * 0.12 + (z > 1 ? 0.4 : 0));
    if (f === "south") return fer(1.4 + r * 0.12);
    return r > 5.5 && z < 0 ? crm(2 + (z + 5) * 0.1) : fer(0.8 + r * 0.15 + (z > 2 ? 0.4 : 0));
  }, { nome: "costas", rot: R(40, 0, 0), pivo: [0, 13.5, 0] });
  C("peito", [-3.5, 15, -12], [7, 9, 7],   /* e34: 1 u para trás (o pescoço creme aparece à frente) */   // e23: peito 1,5 u mais à frente (crítico e22: "tijolo")
    (f, x, y, z) => {   // e14: peito 1,5 u mais alto   // e10: peito é a maior massa da ficha (oval creme largo, à frente)   // e8: 6 × 8 × 5, mais estreito que o corpo (degrau = volume; 7 × 9 × 6 lia gaveta)
    const r = 24 - y;   // 0 no alto
    const largo = 2.4 - Math.max(0, r - 2) * 0.35;   // e4: V mais fechado (de frente o creme largo lia avental)   // V: largo no alto, estreito embaixo
    if (f === "north") { const a = Math.abs(x) + 0.5, d = a - (3.5 - r * 0.36) - dente(r + a) * 0.6;   /* e25: V de 7 px no alto a 1 px embaixo */ return d > 1 ? ["mfer2", 1.6 + r * 0.12 + dente(x + r) * 0.4] : d > 0 ? fer(0.4) : crm(0.1 + a * 0.28 + r * 0.12 + pena(x + 4, r)); }   // e17: creme em V afinando até a ponta embaixo, divisa serrilhada (crítico e15: "avental")   // e14: creme em OVO com a base em arco (crítico: "avental")   // e10: frente toda creme (oval da ficha), só as quinas de baixo ferrugem (as asas abraçam)   // e9: degraus creme → creme-sombra → ferrugem claro na divisa (salto de luz)
    if (f === "up") return crm(1.4 + (z + 12) * 0.22);   // e18: sem a "prateleira" clara (babador)   // e2: em cima todo creme (a divisa dava salto de luz; o pescoço cobre)
    if (f === "down") return crm(2.2);
    if (f === "south") return fer(1.4);
    return z < -10 + dente(y) * 0.5 ? crm(0.8 + (z + 12) * 0.5 + r * 0.06) : fer(0.8 + r * 0.12 + (z < -8 ? 0 : 0.3));   // e34 (crítico e33: "caixote"): lado ferrugem, 2 px de creme na borda da frente
  }, { nome: "peito", rot: R(25, 0, 0), pivo: [0, 15.5, -8] });

  // e23 (crítico e22: "faixa escura reta fecha o caixote"): DEGRAU da barriga 6 × 2 × 7 sob o tronco, ferrugem
  C("corpo", [-2, 8, -2], [4, 2, 3], (f, x, y, z) => f === "north" ? ["mfer2", 2.2 + dente(x) * 0.4] : fer(1.2 + Math.abs(x) * 0.2 + (z + 4) * 0.1 + dente(x + z) * 0.5),
    { nome: "barriga", rot: R(40, 0, 0), pivo: [0, 13.5, 0] });
  // PESCOÇO 4 × 7 × 4 nascendo do alto do peito, a ponta para a frente (o S com a cabeça); frente creme
  C("peito", [-2, 22, -9.5], [4, 8, 4], (f, x, y, z) => {   // e22: pescoço 4 × 8 (a altura vai para a perna)
    const r = 30 - y;
    if (f === "north") return crm(Math.abs(x) * 0.2 + r * 0.03);   // e25: garganta 2 tons mais clara (o motor acinzenta)
    if (f === "south") return fer(1 + r * 0.1);
    if (f === "up" || f === "down") return z < -7.5 ? crm(1) : fer(1.4);
    return z < -7.5 + dente(y) ? crm(0.6 + (z + 9.5) * 0.4) : fer(0.8 + r * 0.1);
  }, { nome: "pescoco", rot: R(-8, 0, 0), pivo: [0, 22, -7.5] });

  // CRINA (hackles, ficha: penas ferrugem compridas da nuca caindo sobre os ombros, pontas para trás e para baixo)
  // costas: plano 6 × 10; lados: plano 4 × 8 por lado, deixando a frente creme do pescoço à mostra de perfil
  const CRINA_C = [
    "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX",
    "XXXXXX", "XXXXXX", "XX.XXX", "X..X.X", "X..X..",
  ];
  C("peito", [-3, 20.5, -5.6], [6, 10, 0], (f, x, y) => {
    const i = Math.floor(x + 3), j = Math.floor(30.5 - y), L = CRINA_C[j];
    if (!L || L[i] !== "X") return null;
    const ponta = !CRINA_C[j + 1] || CRINA_C[j + 1][i] !== "X";
    return V.pl("mroxo", ponta ? 2 : 0.6 + j * 0.12 + (Math.floor(i / 2) % 2) * 0.5, i, j);
  }, { nome: "crina_costas", rot: R(-15, 0, 0), pivo: [0, 30.5, -5.6] });
  const CRINA_L = ["XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", ".XXXXX", ".XXXXX", "..XX.X", "...X.."];   // e18: 6 × 8 (crítico e17: "pescoço de ganso", a crina sumia)
  for (const s of [-1, 1])
    C("peito", [s * 2.3, 22, -8], [0, 8, 6], (f, x, y, z) => {
      const k = Math.floor(z + 8), j = Math.floor(29.5 - y), L = CRINA_L[j];
      if (!L || L[k] !== "X") return null;
      const ponta = !CRINA_L[j + 1] || CRINA_L[j + 1][k] !== "X";
      return V.pl("mroxo", ponta ? 1.8 : 0.6 + j * 0.12 + (Math.floor(k / 2) % 2) * 0.5, k, j);
    }, { nome: `crina_${s < 0 ? "d" : "e"}`, rot: R(-10, s * 5, 0), pivo: [s * 2.3, 30, -6] });   // e20: colada (abrindo lia orelha)
  return "corpo ok";
};
