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
  // e10 (crítico 3: no 3/4 sobrancelha + olho = faixa preta, "óculos"): 1 px creme entre a sobrancelha e o olho nas
  // colunas de dentro; nuca 6 × 5 × 4 juntada na cabeça (6 × 6 × 9, os 3 u de trás escuros)
  const LADO = ["RRRRRREEE", "CDDCEEEEE", "PYCCEEEEE", "CCCEEEEEE", "CCCEEEEEE", "CCEEEEEEE"];
  C("cabeca", [-3, 21, -10], [6, 6, 9], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 3), ch = ROSTO[j][i]; return COR[ch](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 10), ch = LADO[j][k]; return COR[ch](k, j); }
    if (f === "up") return z > -4 ? L("fescuro", 1.6) : L("fverm", 1 + ((Math.floor((x + 3) / 2) + Math.floor(z)) % 3 === 0 ? 1 : 0) + (z + 10) * 0.12);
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
  // e10 (crítico 3: costeleta = "capacete e pente"): 3 pontas LARGAS (base 2 px), y 21–27, giradas Y 25° e X +15°
  const COST = ["EEEEE...", "EEEEEEEE", "EEEEE...", "EEEEEEE.", "EEEE....", "EEEEEE.."];
  for (const s of [-1, 1])
    C("cabeca", [s * 3.05, 21, -6.5], [0, 6, 8], (f, x, y, z) => {
      const k = Math.floor(z + 6.5), j = Math.floor(27 - y), Ln = COST[j];
      if (!Ln || Ln[k] !== "E") return null;
      const ponta = !Ln[k + 1] || Ln[k + 1] !== "E";
      return L("fescuro", ponta ? 2.4 : 1.2 + (j % 2) * 0.6 + (k > 4 ? 0.4 : 0));
    }, { nome: `costeleta_${s < 0 ? "d" : "e"}`, rot: R(15, s * 25, 0), pivo: [s * 3.05, 24, -6.5] });

  // ---- CRISTA DE CHAMA (e10, crítico 3: 5 planos-cartaz liam coroa/cocar/cartola; "massa sólida com os planos
  // DENTRO", licoes §Reestudo): bloco A 10 × 4 × 8 (o bulbo, x ±5, y 26,5–30,5, z −10,5..−2,5) + bloco B 8 × 4 × 8
  // (y 30–34, z −7..+1, X +15°); 2 planos de PERFIL nos lados dando a silhueta medida na grade da ficha (frente
  // baixa curvando sobre a sobrancelha, pico y 36 em z ≈ −5, ~4 u ATRÁS do olho, desce a y 31 e a ponta vira para
  // cima em z +4), abertos 12,5° (de frente o bulbo chega a |x| ≈ 7, atrás fecham em |x| ≈ 3,4); 1 LEQUE na testa
  // deitado 40° para trás: língua amarela do meio e 2 chamas tombando para fora. Amarelo em rampa ouro-laranja.
  const Rv = (t) => L("fverm", t), Ou = (t) => L("fouro", t);
  C("crista", [-5, 26.5, -10.5], [10, 4, 8], (f, x, y, z) => {
    if (f === "up") return Math.abs(x) < 1.5 ? Ou(1.2) : Rv(0.8 + (z + 10.5) * 0.1);
    if (f === "down") return Rv(2.8);
    if (f === "north") return y > 29.5 && Math.abs(x) < 1 ? Ou(1.4) : Rv(1 + (30.5 - y) * 0.35 + (Math.abs(x) > 4 ? 0.5 : 0));
    return Rv(1.4 + (30.5 - y) * 0.3);
  }, { nome: "crista_a" });
  C("crista", [-4, 30, -7], [8, 4, 8], (f, x, y, z) => {
    if (f === "up") return Math.abs(x) < 1.5 ? Ou(1) : Rv(0.7 + (z + 7) * 0.12);
    if (f === "down") return Rv(2.8);
    if (f === "north") return Math.abs(x) < 1.5 && y > 31 ? Ou(1.2 + (34 - y) * 0.2) : Rv(0.9 + (34 - y) * 0.3);
    return Rv(1.3 + (34 - y) * 0.25);
  }, { nome: "crista_b", rot: R(15, 0, 0), pivo: [0, 30, -3] });
  const CIMA = [30.5, 32, 33.3, 34.3, 35.2, 35.8, 36, 36, 35.6, 35, 34.3, 33.6, 33, 32.4, 31.8, 32.6];
  const BAIXO = [28, 27, 27, 27, 27, 27, 27, 27, 27.5, 28, 28.5, 29, 29.4, 29.8, 30.2, 31];
  for (const s of [-1, 1])
    C("crista", [s * 5.05, 26, -11], [0, 10, 16], (f, x, y, z) => {
      const k = Math.floor(z + 11); if (k < 0 || k > 15) return null;
      const c = CIMA[k], b = BAIXO[k]; if (y > c || y < b) return null;
      // 2 faixas amarelas de 2 px seguindo a curva: a de cima 1 px abaixo do contorno (k 2–11), a do meio da varrida (k 8–15)
      const cima = k >= 2 && k <= 11 && c - y > 0.5 && c - y < 2.5;
      const meio = k >= 8 && Math.abs(y - (c + b) / 2 + 0.3) < 1;
      if (cima || meio) return Ou(1 + (k > 12 ? 0.6 : 0) + (c - y < 1.5 && cima ? 0 : 0.5));
      return Rv(1 + (c - y) * 0.18 + (y - b < 1 ? 0.9 : 0) + (k > 12 ? 0.4 : 0));
    }, { nome: `crista_lado_${s < 0 ? "d" : "e"}`, rot: R(0, -s * 12.5, 0), pivo: [s * 5.05, 31, -2.5] });
  const LQ = ["......R......", ".....RYR.....", ".....RYR.....", "R...RYYYR...R", "RY..RYYYR..YR", ".RY.RYYYR.YR.", "..RYRYYYRYR..", "...RRRYRRR..."];
  C("crista", [-6.5, 30, -10.6], [13, 8, 0], (f, x, y) => {
    const i = Math.floor(x + 6.5), j = Math.floor(38 - y), Ln = LQ[j];
    if (!Ln || Ln[i] === undefined || Ln[i] === ".") return null;
    if (Ln[i] === "Y") return Ou(j < 2 ? 0.6 : 1 + j * 0.1);
    const fora = !Ln[i - 1] || Ln[i - 1] === "." || !Ln[i + 1] || Ln[i + 1] === ".";
    return Rv(0.9 + j * 0.1 + (fora && j > 2 ? 0.6 : 0));
  }, { nome: "crista_leque", rot: R(40, 0, 0), pivo: [0, 30, -10.6] });
  return "cabeca ok";
};
