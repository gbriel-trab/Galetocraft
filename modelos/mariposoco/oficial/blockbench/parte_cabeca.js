// Mariposocó #018 v1 — CABEÇA, do zero pela ficha (grade 6,8 px/u). e5 (e1–e4: cabeça 9 × 7 lia caixote grande com
// "óculos pretos"; na ficha a cabeça tem 7 de largura contra 14–15 do colar):
// - 1 caixa 7 × 6 × 7 (y 26–32, z −5,5..1,5): rosto CREME, testa laranja (base da crista), MÁSCARA roxa de dominó em
//   y 28–31 que passa do olho e acaba em ponta atrás; olho PEQUENO (decisão do dono): 2 × 1 no lado (branco na frente,
//   lilás atrás) e 1 px de frente;
// - bico amarelo 2 × 2 × 3 logo abaixo da máscara; barbela vermelha de 2 lóbulos 4 × 4 NA GARGANTA (frente 1 u à
//   frente do rosto: regra barbela-na-garganta), na frente do colar;
// - crista LARANJA em CHAMA de 5 (nunca mais larga que a cabeça: crista larga = chapéu): plano de frente 5 × 4 + plano
//   de perfil 8 × 4 varrendo para a nuca em 3 pontas.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // e12 (ficha de perfil medida em ortográfica a 1 u: a cabeça do modelo ficava 3,5–4,5 u ATRÁS — o rosto 1,5 u atrás
  // da frente da juba, o bico na altura dela; a juba lia BARBA na frente do rosto): cabeça 3,5 u para a frente
  // (rosto em z −9, bico até −12), barbela em z −10..−9 (1 u à frente do rosto, regra barbela-na-garganta)
  G("cabeca", "peito", [0, 26, -5.5]);
  G("barbela", "cabeca", [0, 27, -9.5]);
  G("crista", "cabeca", [0, 32, -5.5]);
  const tr = (a, b) => V.traco(a, b) * 0.6;
  const COR = {
    C: (a, b) => L("mcreme", 0.4 + tr(a, b)),
    O: (a, b) => L("mlaranja", 1 + tr(a, b)),
    M: (a, b) => L("mroxo", 1 + tr(a, b) * 0.6),
    K: () => L("mroxo", 2.2),            // contorno da máscara
    W: () => L("molho", 0), P: () => L("molho", 2),
  };
  // frente 7 × 6 (y 32 → 26): testa laranja, máscara com o olho de 1 px na quina, ponte creme no meio, as pontas de
  // baixo da máscara sobem para o meio
  // e12 (ficha em close, cores amostradas: a máscara são 2 LÓBULOS ameixa #7f3a4b/#8c5072 com contorno #53202b,
  // separados no meio pelo V laranja da testa que desce até o bico; a faixa escura inteira lia ÓCULOS ESCUROS)
  const ROSTO = ["COOOOOC", "KKOOOKK", "WMMOMMW", "CKMMMKC", "CCCCCCC", "CCCCCCC"];
  // lado 7 (z −5,5 → 1,5) × 6: olho 2 × 1 (W na frente, P atrás) e a ponta da máscara correndo para trás
  const LADO = ["OOOOCCC", "KMMMMKC", "WPMMMMK", "MMMKCCC", "CCCCCCC", "CCCCCCC"];
  C("cabeca", [-3.5, 26, -9], [7, 6, 7], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(32 - y));
    if (f === "north") { const i = Math.floor(x + 3.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 9); const r = COR[LADO[j][k]](k, j);
      return r[0] === "mcreme" ? L("mcremeL", r[1]) : r; }
    if (f === "up") return z < -5.5 ? L("mlaranja", 1 + tr(x + 4, z + 6)) : L("mcreme", 0.6 + tr(x + 4, z + 6));
    if (f === "down") return L("mcreme", 2 + tr(x + 4, z + 6) * 1.4);
    return L("mcreme", 0.6 + j * 0.15 + tr(x + 4, j) * 1.4);
  }, { nome: "cabeca" });
  // bico: 2 × 2 × 3, ponta mais escura embaixo
  C("cabeca", [-1, 27, -12], [2, 2, 3], (f, x, y, z) => {
    if (f === "up") return L("mpata", 0.4);
    if (f === "down") return L("mpata", 2.6);
    if (f === "north") return L("mpata", y < 28 ? 2.2 : 0.8);
    return L("mpata", z < -11 && y < 28 ? 2.4 : y < 28 ? 1.4 : 0.4);
  }, { nome: "bico" });
  // barbela: 2 LÓBULOS (ficha: ~3,5 de largura, 3 de altura, o vinco do meio da metade para baixo, pontas redondas)
  // e12 (4 × 4 com o vinco de 2 px escuros lia CAIXA VERMELHA com listra): 5 × 4 × 1 — lóbulos de 2 px, vinco de 1 px
  // escuro no meio, pontas de baixo arredondadas (os cantos de fora e o meio da última fileira vazios)
  // e12c (".R.R." embaixo lia CALÇA vermelha): a última fileira inteira menos o meio, as quinas de fora 1 tom abaixo
  // e12f (o vinco ESCURO do alto a baixo + o entalhe liam CALÇA/portão): vinco só meio tom, nas 2 fileiras de baixo
  // e13 (crítico 2: lia CAIXA vermelha com moldura escura de frente e 1 px de perfil): 5 × 4 × 2 (z −10..−8; a frente
  // continua 1 u à frente do rosto) — 2 px de perfil; CORAÇÃO de ponta para baixo: alto ".RRR.", miolo claro nas
  // colunas 1 e 3, vinco de meio tom só nas 2 fileiras de baixo, colunas de fora sem moldura escura
  const BAR = [".RRR.", "RRRRR", "RRVRR", "RR.RR"];   // y 27 → 23, i 0 = x −2,5
  C("barbela", [-2.5, 23, -10.05], [5, 4, 2], (f, x, y, z) => {
    const j = Math.floor(27 - y);
    if (f === "up") return L("mverm", 1.2);
    if (f === "down") return L("mverm", 2.4);
    const i = f === "north" || f === "south" ? Math.floor(x + 2.5) : null;
    if (i === null) return L("mverm", 1.2 + j * 0.3);   // lados
    const ch = BAR[j][i];
    if (ch === ".") return null;
    if (ch === "V") return L("mverm", 1.6);
    const claro = i === 1 || i === 3;
    return L("mverm", j === 0 ? 1.4 : claro ? (j === 3 ? 1 : 0.4) : j === 3 ? 1.8 : 1.4);
  }, { nome: "barbela" });
  // crista de frente (z −8, 1 u atrás do rosto)
  // e6 (ficha em close: chama de 3 lóbulos, o do meio alto, os de lado de 2 px virando para fora, base na largura da
  // cabeça); e7: os vãos de 1 px entre os lóbulos liam COROA (lição do Faíscocó): CHAMA inteira, ponta no meio
  // e12 (crítico 1: lia PIRÂMIDE em degraus de 5 de altura; a ficha amostrada a 0,5 u: a crista tem só 3 u acima da
  // testa, ±3,7 de largura, 3 lóbulos redondos com contorno escuro — o do meio em GOTA, os de lado mais baixos virando
  // para fora): plano 8 × 4 (y 32–36): gota do meio de 2 → 4 → 2 px até y 36, lóbulos de lado de 2 px até y 34,
  // entalhe em V de 1 px entre eles; contorno de fora #d0621a, miolo claro #ffb45a
  // e12b: os entalhes fechados por cima liam 2 JANELAS (coroa furada): o entalhe abre para cima, os lóbulos de lado
  // são pontas de 1–2 px virando para fora em y 33–34
  // e12c (os degraus 2 → 4 → 8 liam PAGODE): 3 línguas — a do meio de 2 px até y 36,5, as de lado inclinadas para fora
  // (base em |x| 3–4, ponta em |x| 3,5–4 em y 35), entalhe aberto em cima e risco escuro (d) até a base
  // e12e (1 plano de 8: degraus = pagode, base cheia = torre; e a língua de 1 px fica abaixo dos 2 px do jogo): 3
  // LÍNGUAS em planos — a do meio em gota 4 × 5 (até y 36,5), as de lado 3 × 4 tombadas 25° para FORA a partir da
  // base (|x| 2,5, y 31,5), um pouco à frente da do meio; contorno #d0621a, miolo claro
  // e13 (crítico 2: de 3/4 FEIXE DE PALITOS; o "OYO" de 3 px com contorno dos 2 lados virava listra): contorno só em
  // cima e na beira de FORA (a do meio tem as 2 de fora), miolo cheio; as línguas tombam 10° para trás (pontas para a
  // nuca, como na ficha de perfil e de 3/4)
  const lingua = (M, i, j, soFora) => {
    const d = (ii, jj) => !!M[jj] && M[jj][ii] !== undefined && M[jj][ii] !== ".";
    if (!d(i, j)) return null;
    if (M[j][i] === "Y") return L("mlaranja", 0);
    const beira = !d(i, j - 1) || !d(i + 1, j) || (!soFora && !d(i - 1, j));
    return L("mlaranja", beira ? 2.8 : 0.6 + j * 0.25);
  };
  const CM = [".OO.", "OOOO", "OYYO", "OYYO", "OOOO"];   // y 36,5 → 31,5
  C("crista", [-2, 31.5, -8], [4, 5, 0], (f, x, y) => lingua(CM, Math.floor(x + 2), Math.floor(36.5 - y), false),
    { nome: "crista_frente", rot: R(10, 0, 0), pivo: [0, 31.5, -8] });
  // e12f (de 3/4 os 4 planos liam FEIXE DE PALITOS; lição do Faíscocó: núcleo sólido dentro das silhuetas): núcleo
  // 3 × 3 × 4 atrás da língua do meio (y 32–35, z −7,9..−3,9), dentro do perfil — dá o volume da gota de 3/4
  C("crista", [-1.5, 32, -7.9], [3, 3, 4], (f, x, y, z) => {
    if (f === "up") return L("mlaranja", 0.6 + V.traco(Math.floor(x + 4), Math.floor(z + 9)) * 0.6);
    if (f === "down") return L("mlaranja", 3);
    if (f === "north") return L("mlaranja", 0.4);
    return L("mlaranja", (y > 34 ? 1 : 1.6) + (z > -5.9 ? 0.6 : 0) + V.traco(Math.floor(z + 9), Math.floor(y)) * 0.4);
  }, { nome: "crista_nucleo" });
  const CL = [".O.", "OOO", "OOO", "OOO"];               // y 35,5 → 31,5
  for (const s of [-1, 1]) {
    C("crista", [s > 0 ? 1 : -4, 31.5, -8.1], [3, 4, 0], (f, x, y) => lingua(CL, Math.floor(Math.abs(x) - 1), Math.floor(35.5 - y), true),
      { nome: `crista_${s > 0 ? "e" : "d"}`, rot: R(10, 0, -s * 25), pivo: [s * 2.5, 31.5, -8.1] });
  }
  // crista de perfil (x 0, z −8,5..−1,5): a gota do meio na frente, 2 lóbulos baixos varrendo para a nuca
  const CP = ["OO.....", "OOO.O..", "OOOOOO.", "OOOOOOO", "OOOOOOO"];   // y 36,5 → 31,5, k 0 = frente
  const cpd = (k, j) => { const Ln = CP[j]; return !!Ln && Ln[k] === "O"; };
  C("crista", [0, 31.5, -8.5], [0, 5, 7], (f, x, y, z) => {
    const k = Math.floor(z + 8.5), j = Math.floor(36.5 - y);
    if (!cpd(k, j)) return null;
    const beira = !cpd(k, j - 1) || !cpd(k - 1, j) || !cpd(k + 1, j);
    // e13: rampa clara de lado (mlaranjaL), como o mcremeL — a luz de lado deixava o fogo marrom
    return L("mlaranjaL", beira ? 2.8 : 0.6 + j * 0.3 + (k > 3 ? 0.4 : 0));
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
