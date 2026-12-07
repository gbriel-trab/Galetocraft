// Faíscocó #015 v2 — CABEÇA, do zero pela ficha (close da frente e do perfil, 21 px/u): cabeça creme 6 × 6 × 6 em
// y 21–27, z −10..−4; olho amarelo bravo 2 × 1 no lado (pupila na frente) dobrando 1 px na frente, sobrancelha escura
// em V; bico ouro curto com gancho (até z −12); barbela vermelha de 2 gotas na GARGANTA; nuca e COSTELETAS
// ameixa-escuras em pontas para fora e para trás; CRISTA de chama: massa vermelha rente à cabeça + coroa em plano de
// frente (5 pontas) + perfil em plano varrendo para trás até z +9,5 + 2 línguas de lado.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 21, -6]);
  G("maxila", "cabeca", [0, 24, -10.5]);
  G("barbela", "cabeca", [0, 22, -10]);
  G("crista", "cabeca", [0, 27, -6]);
  G("palpebra_d", "cabeca", [-2, 25, -10]);
  G("palpebra_e", "cabeca", [2, 25, -10]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const COR = {
    R: (a, b) => L("fverm", 1.4 + (a + b) % 2 * 0.4), D: () => L("fescuro", 4), Y: () => L("molho", 1),
    // e8 (régua: salto 28 — com o V creme da sobrancelha, o lado da cabeça só tinha trocas creme × escuro): traço de
    // matéria de 2 tons vizinhos no creme e no escuro (trocas pequenas dentro de cada região)
    P: () => L("molho", 4), E: (a, b) => L("fescuro", 1 + V.traco(a, b)),
    C: (a, b) => L("fcreme", (b > 1 ? 1 : 0) + V.traco(a, b)),   // e9: degrau de tom alinhado com os pares de fileiras (sem pixel isolado)
  };
  const ROSTO = ["ERRRRE", "DDCCDD", "YCCCCY", "CCCCCC", "CCCCCC", "CCCCCC"];
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre sobrancelha e olho por dentro;
  // a nuca 6 × 5 × 4 ("capacete") foi juntada na cabeça: 6 × 6 × 9, os 3 u de trás escuros
  const LADO = ["RRRRRREEE", "CDDCEEEEE", "PYCCEEEEE", "CCCEEEEEE", "CCCEEEEEE", "CCEEEEEEE"];
  C("cabeca", [-3, 21, -10], [6, 6, 9], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 3), ch = ROSTO[j][i]; return COR[ch](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 10), ch = LADO[j][k]; return COR[ch](k, j); }
    if (f === "up") return z > -4 ? L("fescuro", 1.6) : L("fverm", 1 + (z + 10) * 0.12);
    if (f === "down") return L("fcreme", 1.6 + ((Math.floor((x + 3) / 2) + Math.floor(z)) % 3 === 0 ? 1 : 0) + (z + 10) * 0.12);
    return L("fescuro", 1.4 + j * 0.2 + ((Math.floor((x + 3) / 2) + j) % 3 === 0 ? 0.6 : 0));
  }, { nome: "cabeca" });
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 1.9 : -2.9, 24, -9.5], [1, 2, 1], () => L("fcreme", 1.6), { nome: `palpebra_${s < 0 ? "d" : "e"}` });
  // BICO: de cima 2 × 2 × 2 (ouro, ponta mais escura), gancho 1 × 1 × 1 caindo na ponta, mandíbula 2 × 1 × 1 recuada
  C("cabeca", [-1, 24, -12], [2, 1, 2], (f, x, y, z) => L("fpata", f === "up" ? 0.6 : f === "down" ? 2.6 : z < -11 ? 1.6 : 1), { nome: "bico" });
  C("cabeca", [-0.5, 23, -12], [1, 1, 1], (f) => L("fpata", f === "up" ? 2 : 3.2), { nome: "bico_gancho" });
  C("maxila", [-1, 23, -11], [2, 1, 1], (f) => L("fpata", f === "down" ? 4 : 2.8), { nome: "maxila" });
  // BARBELA: 2 gotas 2 × 3 × 1 na garganta (frente 0,4 u à frente do rosto; a ponta do bico fica 1,6 u mais à frente)
  for (const s of [-1, 1])
    C("barbela", [s < 0 ? -2.2 : 0.2, 19.5, -10.4], [2, 3, 1], (f, x, y) => {
      const dentro = Math.abs(x) < 1.2, baixo = y < 20.5;
      if (f === "up") return L("fverm", 1);
      if (f === "down") return L("fverm", 3);
      return L("fverm", 1.4 + (dentro ? 0.8 : 0) + (baixo ? 0.8 : 0) + (y > 21.5 ? -0.4 : 0));
    }, { nome: s < 0 ? "barbela_d" : "barbela_e" });
  const NUC = ["EEEEEEE", "EEEEEEE", "EEEEEEE", "E.EEE.E", "..E.E.."];
  C("cabeca", [-3.5, 18, -0.9], [7, 5, 0], (f, x, y) => {
    const i = Math.floor(x + 3.5), j = Math.floor(23 - y), Ln = NUC[j];
    if (!Ln || Ln[i] !== "E") return null;
    return V.pl("fescuro", 1.3 + j * 0.25 + (i % 2) * 0.4, i, j);
  }, { nome: "nuca_penas", rot: R(-10, 0, 0), pivo: [0, 23, -0.9] });
  // COSTELETAS: plano 8 × 6 por lado, da bochecha para trás, 3 pontas; aberto 25° (de frente saem até |x| ≈ 6)
  // e10 (crítico 3: pontas de 1 px = "pente"): 3 pontas largas, cada uma com base de 2 fileiras
  const COST = ["EEEEE...", "EEEEEE..", "EEEEEEE.", "EEEEEEE.", "EEEEEE..", "EEEE...."];   // e10: 1 massa em ponta (pontas de 1 px liam pente)
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 20, -6.5], [0, 6, 8], (f, x, y, z) => {
      const k = Math.floor(z + 6.5), j = Math.floor(26 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "E") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "E";
      return L("fescuro", ponta ? 2.4 : 1.2 + (j % 2) * 0.5 + (k > 4 ? 0.4 : 0));
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(-15, s * 35, 0), pivo: [s * 3.05, 23, -6.5] });   // e8: 35° (ficha de frente: costeletas até |x| 6,5, emendando no bulbo da crista)

  // ---- CRISTA DE CHAMA ----
  // e3 (e2: coroa com a base cheia = "coroa de rei"; perfil esfiapado): as chamas são LÍNGUAS desenhadas por função
  // (largura ∝ √ da distância à ponta, núcleo amarelo de 60 % da largura), base vermelha só até y 30 e entalhes entre
  // as línguas; sombra por fileira, sem ruído
  const fogo = (ch, b, t0) => ch === "Y" ? L("fouro", 0.8 + b * 0.12) : L("fverm", t0 + b * 0.14);
  // e5 (e4: faixa vermelha reta de 13 u entre y 28 e 30 = "chapéu"): cada língua nasce na sua base (yb) e afina até a
  // ponta; abaixo das bases só o bulbo redondo da testa (meias-larguras por fileira)
  const lingua = (T, x, y, bulbo) => {
    const yb0 = bulbo[0];
    if (y < yb0) return null;
    for (const [cx, yb, tip, w0, lean] of T) {
      if (y < yb || y > tip) continue;
      const w = w0 * Math.sqrt((tip - y) / (tip - yb)), d = Math.abs(x - (cx + lean * (y - yb)));
      // e7 (e6: amarelo largo embaixo lia mitra dourada): núcleo amarelo em forma de chama, 0 na base e na ponta,
      // 65 % da largura no meio da língua (a ficha: vermelho embaixo e por fora, amarelo por dentro no alto)
      const rel = (y - yb) / (tip - yb), nuc = 0.68 * Math.sin(Math.PI * Math.min(1, Math.max(0, (rel - 0.14) / 0.78)));
      if (d < w) return d < w * nuc ? "Y" : "R";
    }
    const meia = bulbo[1 + Math.floor(y - yb0)];
    if (meia !== undefined && Math.abs(x) <= meia) return "R";
    return null;
  };
  // e10 (crítico 3: o ponto mais alto estava na FRENTE; na ficha o pico fica ~4,5 u atrás do olho, a frente baixa
  // curvando sobre a sobrancelha a y 30–31): massa 6 × 4 × 8 da largura da cabeça (sem aba), a tulipa vai para o pico
  // (z −5,5) e o perfil sobe da testa ao pico e varre para trás com a ponta virando para cima; saíram o plano de
  // trás e as 2 línguas (as "ripas" do 3/4): de costas aparece o verso da tulipa
  C("crista", [-2, 26.5, -8.5], [4, 3, 8], (f, x, y, z) =>
    L("fverm", f === "up" ? 0.8 + (z + 8.5) * 0.1 : f === "down" ? 2.6 : 1.6 + (29.5 - y) * 0.2), { nome: "crista_massa" });   // miolo escondido, liso
  // e8 (crítico e7, 5,5: "coroa com aba" — linha reta vermelha de 13 px e 5 pontas com amarelo na ponta, como
  // joias): TULIPA de 3 línguas desenhada pixel a pixel pela grade da ficha (o bulbo largo É da ficha; a aba era a
  // fileira reta + pontas iguais), línguas de lado viradas para fora, entalhes entre as línguas, amarelo DENTRO de
  // cada língua com contorno vermelho; vermelho base #dc3c3c
  // medida na grade da ficha (1 u por célula): bulbo de 13 u em y 28–31 com o fundo arredondado (base 9 u em y 26–27),
  // entalhes em |x| ≈ 3 até y 30, línguas de lado com a ponta em |x| ≈ 5,5 / y 33, a do meio até y 36; o amarelo
  // é a chama DE DENTRO de cada língua, descendo em cunha até o bulbo (nada de faixa reta nem amarelo na ponta)
  // e9 (crítico 2: a beira de baixo reta ainda lia coroa; amarelo só ~15 %): no meio a tulipa desce até a sobrancelha
  // (y 27,5), em |x| ≥ 4 a base sobe a y 29 (canto apagado); lóbulos de fora tombando ~45° (ponta em |x| 6,5 / y 32);
  // chama amarela do meio CHEIA (5 px em y 30–32, 3 px em y 33, ponta em y 34) e cunhas amarelas contínuas de 2 px
  // nos lóbulos de fora: o amarelo chega a ~40 % da crista de frente
  // e9b (eu, antes do crítico 3: de frente ainda lia COROA — base estreita e pontas soltas em |x| 6): pela grade da
  // ficha o bulbo é MAIS LARGO EMBAIXO (13 u em y 28–31, 11 u em y 27,5), entalhes em |x| 3 só até y 31, as 2 línguas
  // de lado presas ao bulbo com a ponta em |x| 4 / y 33,5 e a cunha amarela do lado de dentro descendo para o meio
  // e10: amarelo GRANDE (a chama de dentro da ficha, não "joias" de 1 px): miolo da língua do meio 3 px de y 30 a 34,
  // faixa de 2–3 px por dentro das línguas de lado; fundo do bulbo arredondado
  const CR = [
    "......R......",
    ".....RYR.....",
    "..R..RYR..R..",
    ".RY.RYYYR.YR.",
    "RYY.RYYYR.YYR",
    "RRYRRYYYRRYRR",
    "RRRRYYYYYRRRR",
    "RRRRRYYYRRRRR",
    ".RRRRRYRRRRR.",
    "...RRRRRRR...",
  ];
  const tulipa = (i, j) => { const Ln = CR[j]; if (!Ln || Ln[i] === undefined || Ln[i] === ".") return null;
    if (Ln[i] === "Y") return L("fouro", 0.5 + j * 0.1);
    if (Ln[i] === "r") return L("fverm", 2.8);   // fundo do entalhe (a cunha amarela de lado sobe em diagonal)
    const fora = !Ln[i - 1] || Ln[i - 1] === "." || !Ln[i + 1] || Ln[i + 1] === ".";
    return L("fverm", 0.9 + j * 0.08 + (fora && j > 3 ? 0.5 : 0) + (j === 0 ? -0.6 : 0)); };
  // e8: 0,3 u à frente do rosto (o bulbo desce até a sobrancelha, como na ficha; atrás do rosto a base virava aba)
  C("crista", [-6.5, 26, -10.1], [13, 10, 0], (f, x, y) => tulipa(Math.floor(x + 6.5), Math.floor(36 - y)),
    { nome: "crista_coroa", rot: R(30, 0, 0), pivo: [0, 26, -10.1] });   // e10: 30° para trás — a ponta fica no pico (z ≈ −5), ~4,5 u atrás do olho   // e9: topo 15° para trás (a frente curva do perfil)
  const BK = ["..R.....R..", ".RYR...RYR.", ".RYRRRRRYR.", "RRYRRRRRYRR", "RRRRRRRRRRR", "RRRRRRRRRRR", ".RRRRRRRRR.", "..RRRRRRR..", "...RRRRR..."];
  C("crista", [-5.5, 25.5, -2.5], [11, 9, 0], (f, x, y) => {
    const i = Math.floor(x + 5.5), j = Math.floor(34.5 - y), Ln = BK[j];
    if (!Ln || Ln[i] === undefined || Ln[i] === ".") return null;
    if (Ln[i] === "Y") return L("fouro", 1 + j * 0.15);
    return L("fverm", 1 + j * 0.1 + (!Ln[i - 1] || Ln[i - 1] === "." || !Ln[i + 1] || Ln[i + 1] === "." ? 0.5 : 0));
  }, { nome: "crista_tras", rot: R(35, 0, 0), pivo: [0, 25.5, -2.5] });
  // PERFIL (plano YZ em x 0, 20 × 10): contorno de cima e de baixo medidos na ficha (21 px/u), caracol amarelo no
  // alto da frente, entalhe em z 0,5, varrida para trás até a ponta em z 9,5; listra amarela no meio da varrida
  // e9 (crítico 2: laje reta de perfil): ONDA — a frente sobe a y 36 sobre o olho, a ponta desce a y 30 em z ≈ +9
  const CIMA = [30, 31.5, 32.8, 33.8, 34.6, 35.2, 35.5, 35.4, 35, 34.5, 34, 33.4, 32.9, 32.4, 32.1, 32, 32, 32, 32.3, 33];
  const BAIXO = [28, 27, 27, 27, 27, 27, 27, 27, 27, 27.5, 28.3, 28.8, 29, 29.1, 29.2, 29.3, 29.4, 29.6, 30, 30.8];
  C("crista", [0, 26, -10], [0, 10, 20], (f, x, y, z) => {
    const k = Math.floor(z + 10); if (k < 0 || k > 19) return null;
    const c = CIMA[k], b = BAIXO[k];
    if (y > c || y < b) return null;
    const meio = (c + b) / 2;
    // e10: o amarelo é chama DE DENTRO (1 px vermelho por cima), não friso dourado na beira
    const ch = (k <= 10 && c - y >= 1 && c - y < 2.6 && k >= 2) || (k >= 11 && Math.abs(y - meio) < 0.6) ? "Y" : "R";
    return fogo(ch, Math.floor(36 - y), 0.9 + (k > 14 ? 0.4 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
