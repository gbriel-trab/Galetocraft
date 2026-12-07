// Quartzaló #013 v23 — CAUDA (e26, plano-alvo único): DUAS CAMADAS, para ler cauda de perfil, de frente e de costas.
// Camada A: 3 foices de perfil em corrente de SÓLIDOS 2 × 3 (de costas dão 3 arcos de 2 u em x −2,5 / 0 / +2,5).
// Camada B: LEQUE de costas de 5 penas em plano deitado (base 5 × 8 a 45° + ponta 4 × 6 dobrada 35° para baixo, a
// foice), abertas em rz 0 / ±22,5 / ±47,5 em torno do eixo z, sobrepostas na raiz; cor alternada (como o Espinhocó).
// Coordenadas do script (o corpo sobe PC.DY = 3 no modelo).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 17, 4]);
  // e38 (crítico e37: "falta VOLUME", Estudo 12 forma dominante pintada): MASSA DA CAUDA 8 × 7 × 5 no uropígio, encostada
  // no corpo, creme atrás e nos lados com 2 arcos ferrugem de 2 px subindo para a direita; as foices saem dela
  C("cauda", [-4, 14, 3], [8, 7, 5], (f, x, y, z) => {
    const i = Math.floor(x + 4), j = Math.floor(21 - y), t = i + j * 0.7, g = ((i + j) % 2) * 0.3;
    if (f === "up") return ["mroxo", 0.8 + g];
    if (f === "down") return ["mcauda", 1.6 + g];
    if (f === "north") return ["mroxo", 1.6];
    if (f === "south" && ((t >= 3 && t < 4.6) || (t >= 6.5 && t < 8))) return ["mcauda", (t >= 3.5 && t < 4.1) || (t >= 7 && t < 7.5) ? 4 : 3, "liso"];   // arco em tom escuro da própria rampa (sem salto)
    if (f === "south") return ["mcauda", 0.3 + j * 0.2 + g, "liso"];
    const k = Math.floor(z - 3);
    return j <= 1 ? ["mroxo", 1 + k * 0.1] : ["mcauda", 0.6 + j * 0.15 + k * 0.1 + g, "liso"];
  }, { nome: "cauda_massa" });

  // e35 (críticos e30–e34: correntes de caixas liam tubo/vassoura/aranha; o Unfezant e o Staraptor fazem a cauda com
  // POUCOS PLANOS LARGOS de contorno pintado): 5 FOICES DESENHADAS, cada uma um plano 16 × 16 em pé (perfil da ficha:
  // arco subindo do uropígio, passando por cima e caindo atrás até o joelho), abertas em ry 0 / ±22,5 / ±45 em torno
  // do uropígio: de perfil leem a cascata, de costas o leque (a do meio ferrugem, as de fora creme)
  const FOICE = [   // e35b: faixa de 4 px (de costas a foice tem corpo, não fio)
    ".....XXXXXX.....", "...XXXXXXXXXX...", "..XXXXXXXXXXXX..", ".XXXXXXXXXXXXXX.", "XXXXXX....XXXXXX",
    "XXXX.......XXXXX", "XXX.........XXXX", "XX..........XXXX", "X...........XXXX", "...........XXXX.",
    "...........XXXX.", "..........XXXX..", "..........XXX...", "..........XXX...", ".........XXX....", ".........XX.....",
  ];
  // e36 (crítico e35: "C oco = braços"): nas de fora a QUEDA é cheia, 7 px (pluma, não mão na ponta de um arco)
  const FOICE_F = FOICE.slice(0, 7).concat([
    "X..........XXXXX", "..........XXXXXX", "..........XXXXX.", "...........XXX..", "............XXX.", ".............XX.",
  ]);   // e37 (crítico e36: "punho de manga"): 13 linhas, a queda afina 6 → 4 → 2 e a ponta curva para trás
  const FOICES = [[0, 0, "mroxo", 24, 6], [10, 1, "mcauda", 21, 7], [-10, -1, "mcauda", 21, 7], [20, 1, "mcauda", 19.5, 7.5], [-20, -1, "mcauda", 19.5, 7.5]];   // e38: as foices saem da massa (ry ±10/±20, quedas se tocando)   // e37b: o par de baixo creme (ferrugem lia pernas de aranha de costas e apagava o creme da ficha)   // e37 (crítico e36: "ombreira/casaco"): as de fora nascem no quadril (topos 19/17, abaixo da asa); o par de baixo ferrugem com ponta creme (ficha de perfil)   // e36b: cascata em degraus (de perfil cada foice tem a sua borda)   // e36: leque fechado (ry ±12/±24, pivô x ±1), topo y ≈ 24 (nasce na cintura)
  FOICES.forEach(([ry, px, cor, topo, z0], n) => {
    const o = `cauda_${n}`, creme = cor === "mcauda", M = n ? FOICE_F : FOICE;
    G(o, "cauda", [px, 18, 4], R(0, ry, 0));
    C(o, [px, topo - 16, z0], [0, 16, 16], (f, x, y, z) => {
      const k = Math.floor(z - z0), j = Math.floor(topo - y), L = M[j];
      if (!L || L[k] !== "X") return null;
      const fora = !M[j - 1] || M[j - 1][k] !== "X" || L[k + 1] !== "X";   // borda de cima / de trás
      const dentro = !M[j + 1] || M[j + 1][k] !== "X" || L[k - 1] !== "X";   // borda de baixo / da frente
      const ponta = j >= M.length - 3, base = n === 1 || n === 2 ? 0.3 : 0.9;   // creme alternado entre vizinhas
      if (creme) {
        if (ponta) return ["mroxo", 1 + (j - M.length + 3) * 0.3, "liso"];   // ponta na outra cor
        if (!M[j + 1] || M[j + 1][k] !== "X") return ["mcauda", 3, "liso"];   // e37: contorno escuro na borda de baixo
        if (fora) return ["mcauda", base + 1.6, "liso"];
        if (dentro) return ["mcauda", base + 1, "liso"];
        return V.pl("mcauda", base + j * 0.05, k, j);
      }
      if (ponta) return ["mcauda", 0.8 + (j - M.length + 3) * 0.3, "liso"];
      if (!M[j + 1] || M[j + 1][k] !== "X") return ["mroxo", 3, "liso"];   // e37: contorno escuro embaixo
      if (fora) return ["mroxo", 2.2, "liso"];
      if (dentro) return ["mcauda", 1.6, "liso"];   // ventre creme
      return V.pl("mroxo", 0.6 + j * 0.06, k, j);
    }, { nome: `${o}_foice` });
  });
  return "cauda ok";
};
