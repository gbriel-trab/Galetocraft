// Espinhocó #011 v20 — ESPINHOS EM LEQUE (traço nº 1 da ficha) e o BROTO das costas.
// Os espinhos saem das costas num DOMO: 11 planos curvos (marrom avermelhado com a ponta creme), cada um no seu giro.
// Um leque chato (todos no mesmo plano) some de perfil; aqui cada espinho deita ±45° em volta do próprio eixo,
// alternando, para ler de frente, de perfil e de costas. A ponta curva para CIMA, como na ficha.
// Ficha: de frente as pontas a ±10,5 em y 15–17, ±7 em y 20–21 e a do meio em y 24 (atrás das folhas); de perfil as
// pontas para trás até z ≈ +13 em y 8–21; de costas o leque cobre a metade de cima do corpo.
window.PARTE_espinhos = function () {
  const { G } = PC, { C, R } = V;
  G("espinhos", "peito", [0, 12, 2]);
  G("broto", "peito", [2, 15, 3]);

  // e3→e4 (prancha e3: os espinhos torcidos ±25° alternando liam palitos soltos de costas; na ficha são PLUMAS largas
  // em leque arrumado): 15 plumas 7 × 13 (meio de 6 colunas), a face virada para quem as vê melhor (as do alto e dos
  // lados de costas/de frente, as de trás de perfil), sem torção alternada; creme só nas 3 fileiras da ponta
  const E13 = ["......X", ".....XX", "....XXX", "...XXXX", "..XXXXX", ".XXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", "XXXXXXX"];   // e11: lâmina CHEIA, 7 nas 7 fileiras da raiz   // e10: raiz de 5–6 (era 2–4: palito)
  const ESP = { 13: E13, 11: E13.filter((_, j) => j !== 3 && j !== 7) };
  const C0 = [0, 12, -0.5];   // e8 (crítico: o leque começava ~3 u atrás da nuca): nasce colado na nuca
  const rad = Math.PI / 180;
  // [azimute (0 = para trás, + = para a esquerda), elevação, comprimento]: o alto, o anel que contorna de costas e de
  // frente (até 95°, um pouco para a frente) e o anel de trás (o que se vê de perfil)
  const LISTA = [
    // e7→e8 (crítico: de perfil o leque lia rabo de peru em pé até y 27, de costas vassoura; na ficha é MEIA-LUA da
    // nuca até z ~+13 em y 9–24, de costas a coroa): o alto e os anéis de trás deitam (o alto 88° → 62°, ±35 66 → 45,
    // o de trás 55 → 38 e 25 → 12, ±30 38 → 20, ±55 16 → 0, ±20 6 → −12); ±70 e ±95 (a moldura de frente) ficam
    [0, 62, 11], [35, 45, 13], [-35, 45, 13], [70, 45, 13], [-70, 45, 13], [95, 22, 13], [-95, 22, 13],
    [0, 38, 13], [0, 12, 13], [30, 20, 13], [-30, 20, 13], [55, 0, 11], [-55, 0, 11], [20, -12, 11], [-20, -12, 11],
  ];
  LISTA.forEach(([fi, el, L], k) => {
    const d = [Math.sin(fi * rad) * Math.cos(el * rad), Math.sin(el * rad), Math.cos(fi * rad) * Math.cos(el * rad)];
    const sx = fi < 0 ? -1 : 1;
    // e11 (crítico: de costas as plumas viam-se de quina, palitos): o alto e os lados de face para trás; o anel deitado de face para o lado
    const s2 = fi === 0 ? (k % 2 ? 1 : -1) : sx;   // e12 (crítico e11: de perfil as de face para trás eram fio): giro de 35° alternado
    const o = V.orienta(d, el >= 38 || Math.abs(fi) >= 70 ? [s2 * 0.57, 0, 0.82] : [sx, 0, 0]), espelho = o.x[1] < 0;   // a ponta curva para cima: se o x local desce, espelha
    const raiz = [C0[0] + 2.5 * d[0], C0[1] + 2.5 * d[1], C0[2] + 2.5 * d[2]];
    const MAPA = ESP[L], creme = L === 13 ? 2 : 1;   // e11: creme só nas 3–4 fileiras da ponta (com a emenda)   // e10: ponta creme em 4 fileiras + 1 de emenda (era 15 % da pluma; 5 lia espanador creme)
    C("espinhos", [raiz[0] - 3, raiz[1], raiz[2]], [7, L, 0], (f, x, y) => {
      let i = Math.floor(x - (raiz[0] - 3));
      const j = Math.floor(raiz[1] + L - y);
      if (espelho) i = 6 - i;
      const lin = MAPA[j];
      if (!lin || lin[i] !== "X") return null;
      const a0 = lin.indexOf("X"), a1 = lin.lastIndexOf("X");
      const baixo = i === a0, cima = i === a1;
      // ponta creme, 1 fileira de transição; o resto marrom avermelhado com luz na beira de cima e sombra na de baixo
      if (j <= creme) return V.pl("ecreme", 0.2 + j * 0.4 + (baixo && j > 0 ? 0.8 : 0), x * 2 + k, y);
      if (j === creme + 1) return cima || i === a1 - 1 ? V.pl("ecreme", 1.6, x * 2, y) : V.pl("eesp", 0.4, x * 2 + k, y);
      return baixo ? V.pl("eesp", 4, x * 2, y) : V.pl("eesp", 0.6 + (j - creme - 2) * 0.22, x * 2 + k, y);   // e10: 1 px #50221f no lado de dentro da curva
    }, { nome: `espinho_${k}`, rot: R(...o.rot), pivo: raiz });
  });

  // BROTO (ficha 34 e ESPINHOS EM LEQUE: um raminho com 2 folhinhas saindo das costas): 2 planos 5 × 5 cruzados
  const BROTO = V.mapa(["XX.XX", ".XTX.", "..T..", "..T..", "..T.."], -0.5, 20);
  const pinta = (f, a, y) => {
    const ch = BROTO(a, y);
    if (!ch || ch === ".") return null;
    if (ch === "T") return V.pl("everdee", 1.2 + (20 - y) * 0.3, a * 2, y);
    return V.pl("everde", 0.5 + (20 - y) * 0.5, a * 2, y);
  };
  C("broto", [-0.5, 15, 3], [5, 5, 0], (f, x, y) => pinta(f, x, y), { nome: "broto_a" });
  C("broto", [2, 15, 0.5], [0, 5, 5], (f, x, y, z) => pinta(f, z - 3 + 2 - 0.5 + 0.5, y), { nome: "broto_b" });
  return "espinhos ok";
};
