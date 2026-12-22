// Taturico #007 v20 — CABEÇA (1 caixa de massa com o rosto pintado), bico em 2 peças (maxila no próprio osso),
// barbela em 2 lóbulos, crista em 3 planos (perfil + 2 de lado, ficha FRENTE: 3 lóbulos), raiz da crista (a crista
// vermelha que desce pela testa até entre os olhos), babador de penas creme em plano recortado, pálpebras (piscada).
// Ficha (24 u): cabeça ~8 × 8, rosto de y 9 a 17, saindo 3 u à frente do capuz; olho ~2 × 2 a meia altura, bravo, com a
// sobrancelha escura descendo para o bico; bico amarelo 3 × 2, sai 2,5 u; barbela vermelha logo abaixo; babador creme
// serrilhado de y ~7,5 até o bico.
window.PARTE_cabeca = function () {
  // m3 (perfil m2: o capuz cobria o lado da cabeça e o olho sumia; ficha PERFIL: a cabeça sai 7 u à frente do casco,
  // de z −13 a −5, o olho inteiro à mostra): a cabeça inteira 2 u mais para a frente. Os números abaixo continuam os
  // da m2; G e C somam DZ no z (peças, pivôs) e o pintor recebe o z de volta sem ele
  const DZ = -2, { R } = V;
  const G = (n, p, piv, rot) => PC.G(n, p, [piv[0], piv[1], piv[2] + DZ], rot);
  const C = (osso, de, tam, fn, o) => V.C(osso, [de[0], de[1], de[2] + DZ], tam, (f, x, y, z) => fn(f, x, y, z - DZ),
    o && o.pivo ? Object.assign({}, o, { pivo: [o.pivo[0], o.pivo[1], o.pivo[2] + DZ] }) : o);
  G("cabeca", "corpo", [0, 11, -5]);
  G("maxila", "cabeca", [0, 13, -11]);
  G("crista", "cabeca", [0, 16, -9]);
  G("palpebra_d", "cabeca", [-3, 15, -10]);
  G("palpebra_e", "cabeca", [3, 15, -10]);

  // ROSTO de frente (face norte, x −4…4, y 17…9; coluna 0 = x −4). c1 (crítico: "cara neutra, vesga": branco para
  // dentro, sobrancelha reta, perfil sem olho): o olho é UM por lado, dobrando a quina, 2 × 2 em cada face (pupila P na
  // coluna da quina, íris castanha I para dentro, nada de branco); a sobrancelha B em diagonal de 3 tx desce até a base
  // do bico e cobre a fileira de cima do olho; o bege E da ficha em volta do olho (clareia o lado); a gota vermelha da
  // testa (R/r) com 4 tx no alto afinando; entre os lóbulos da barbela, o vão escuro (D)
  // c1b (close: a sobrancelha lia barra reta e o olho colado nela, "viseira"): olho no meio da altura (y 12–14), a
  // sobrancelha em diagonal clara (quina de fora em y 15–16, desce 1 fileira para dentro até encostar no bico)
  // m2 (crítico: "coruja assustada", sem branco; de perfil "olho morto" cinza): olho 2 × 2 na quina com o BRANCO em
  // cima-fora, a íris castanha embaixo-fora e em cima-dentro, a pupila preta embaixo-dentro; de lado, branco em cima e
  // íris embaixo na 1ª coluna, íris na 2ª
  const ROSTO = V.mapa([
    "MMRRRRMM",
    "BMRrrRMB",
    "MBMMMMBM",
    "PWBMMBWP",
    "PIEMMEIP",
    "EECDDCEE",
    "CCCDDCCC",
    "CCCDDCCC",
  ], -4, 17);
  // LADO (k = z + 11, da frente para trás; j = 17 − y): a sobrancelha por cima, o olho inteiro (pupila na quina, o brilho
  // W de 1 tx atrás dela, a íris), o bege em volta; o creme da bochecha e do babador embaixo na frente, em serra
  const LADO = (z, y) => {
    const k = Math.floor(z + 11), j = Math.floor(17 - y);
    // m11b (crítico m10: de perfil o olho era um borrão cinza): pupila 2 × 2 bem escura na quina da frente, o branco
    // logo atrás em cima e a íris embaixo; sobrancelha de 2 tx em diagonal descendo para o bico
    // m13 (crítico m12: no 3/4 a pálpebra reta lia sono): sobrancelha em diagonal de 2 degraus de 1 tx, descendo para o
    // bico e pousando na pupila
    // m14 (crítico m13: no 3/4 o olho tinha 2 PUPILAS — de frente pupila na col 1, de lado nas col 0–1): a pupila só na
    // coluna da QUINA dos 2 lados (de frente col 0 e 7, de lado k 0), o branco/íris logo depois = 1 pupila dobrando a quina
    if (j === 0 && (k === 4 || k === 5)) return "B";
    if (j === 1 && (k === 2 || k === 3)) return "B";
    if (j === 2 && k <= 1) return "B";
    if (j === 2 && k <= 3) return "E";
    if (j === 3 || j === 4) { if (k === 0) return "P"; if (k === 1) return j === 3 ? "W" : "I"; if (k <= 3) return "E"; }
    if (j === 5 && k <= 2) return "E";
    if (j >= 6 && k < 4 - (k % 2)) return "c";
    if (j >= 7) return "c";
    return "M";
  };
  // m16 (crítico m15: de frente a sobrancelha era uma faixa reta, "assustado"): em diagonal, col 0/7 duas linhas acima
  // do branco, col 1/6 uma, col 2/5 encostada no branco junto ao bico
  // m14 (crítico m13: sobrancelha 5a2217 sumia no 7a3e27 e mudava de cor com o grão): sobrancelha no 3a2218 do olho
  // (sem grão), a cara 1 passo mais clara (965b3c)
  const COR = { M: ["tmarrom", 0], C: ["tcreme", 1.4], c: ["tcreme", 1], P: ["tolho", 4], W: ["tolho", 0], I: ["tolho", 2],
                B: ["tolho", 3], E: ["tbege", 1.4], R: ["tverm", 1], r: ["tverm", 2], D: ["tmarrom", 4, "liso"] };
  C("cabeca", [-4, 9, -11], [8, 8, 8], (f, x, y, z) => {
    if (f === "north") return COR[ROSTO(x, y) || "M"];
    // m12 (crítico m11: de perfil tudo escuro, a pálpebra some): o marrom do lado 1 tom mais claro
    if (f === "east" || f === "west") return COR[LADO(z, y)];
    if (f === "down") return ["tcreme", 2.4];
    if (f === "up") return ["tmarrom", 1];
    return ["tmarrom", 2.4];
  }, { nome: "cabeca" });
  // pálpebras: placas no tom da cabeça logo atrás da face; o idle as traz 1,2 u para a frente na piscada
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -4 : 2, 12, -10.9], [2, 2, 1], () => ["tmarrom", 1.6, "liso"], { nome: `palpebra_${l}` });

  // BICO (2 peças): o de cima 3 × 2 × 3, com a ponta 1 tom mais escura e a risca da boca embaixo; a maxila 2 × 1 × 2
  C("cabeca", [-1.5, 13, -14], [3, 2, 3], (f, x, y, z) => {
    if (f === "up") return ["tbico", 0];
    if (f === "down") return ["tbico", 4];
    // c1 ("bico de pato"): de frente a fileira de baixo 1 tom mais escura e o pixel do meio mais escuro ainda (gancho)
    // m6 (crítico: "bico tampa" de base reta; ficha FRENTE: triângulo para baixo): de frente a fileira de cima clara e na
    // de baixo só o pixel do meio claro, as colunas de fora na sombra (triângulo 3 → 1)
    // m12 (crítico m11: "caixinha"): de frente os 2 cantos de baixo no tom mais escuro (ponta); de lado o tx de
    // baixo-trás escuro (gancho)
    // m13 (crítico m12: de lado "cubo de manteiga" e mostarda na luz 0,6): os lados no tom mais claro, o gancho de
    // 1 × 1 tx na ponta de baixo; de frente a fileira de cima clara e embaixo o meio no gancho
    // m15 (crítico m14: de lado chapado, sem gancho): de lado a linha de cima ffd060 e a de baixo f5b335 com o gancho
    // e07a14 na ponta; de frente a linha de baixo inteira e07a14
    if (f === "north") return y < 14 ? ["tbico", 4] : ["tbico", 1];
    if (y >= 14) return ["tbico", 0];
    return ["tbico", z < -13 ? 4 : 1];
  }, { nome: "bico" });
  // m13 (crítico m12): 1 linha escura entre o bico e a barbela — a maxila vira a risca da boca
  C("maxila", [-1, 12, -13], [2, 1, 2], () => ["tcasco", 0], { nome: "maxila" });
  // BARBELA: c1 (crítico: "1 risco", escondida atrás do papo): 2 lóbulos de 2 × 3 × 1 debaixo do bico, 1 u à frente do
  // rosto, com 1 u de vão entre eles (a face atrás é escura ali: D)
  // m11b (crítico m10: a barbela tinha ~2 bicos de largura, "cara de bobo"; ficha: ~0,9 do bico): 1 peça 3 × 3 × 1,
  // com 1 tx escuro no meio de baixo (os 2 lóbulos)
  C("cabeca", [-1.5, 9, -12], [3, 3, 1], (f, x, y) => {
    // m16 (crítico m15: o tx escuro solto lia "boca"): vinco vertical de 2 tx no meio, nas 2 linhas de baixo
    if (f === "north") return y < 11 && Math.abs(x) < 0.5 ? ["tverm", 4, "liso"] : y > 11 ? ["tverm", 2] : ["tverm", x < -0.5 ? 0.6 : 1];
    if (f === "down") return ["tverm", 3];
    return ["tverm", f === "south" ? 3 : 2];
  }, { nome: "barbela" });

  // CRISTA: raiz de 2 u de largura saindo da testa (de frente, a crista vermelha que desce até entre os olhos) e 3 planos
  // m6 (crítico m5: a gota da testa estava PERDIDA): a raiz vira a GOTA, 2 × 6 × 2, descendo até y 13,5 entre as
  // sobrancelhas, com 1 coluna clara (o risco de brilho)
  // m14 (crítico m13: a gota descia até o bico, "listra de nariz"; na ficha o vermelho acaba entre as sobrancelhas)
  C("crista", [-1, 15, -11.2], [2, 4, 2], (f, x, y) => f === "north" ? ["tverm", y < 16 ? 2 : x < 0 ? 0 : 1] : ["tverm", f === "up" ? 0 : 1], { nome: "crista_raiz" });   // m13: vermelho vivo (no render de lado lia a cor do casco)   // m12: de lado no tom da crista (era coluna escura, "pincel")
  // plano do meio (x = 0): c1 (crítico: crista em degraus "sangue seco"): 4 lóbulos arredondados de 2–3 tx, o da frente
  // mais baixo, o 3º o mais alto (ficha PERFIL); linhas de y 24 a 16, colunas de z −12 a −2
  // m6 (crítico m5: lóbulos em escada liam "espetos"; ficha PERFIL: 4 lóbulos REDONDOS, os do meio mais altos, topo
  // y ~21–23): 4 círculos de raio 1,7–1,9 tx sobre a base (z −12…−2,8, y 16–20)
  // m11b (crítico m10: de perfil a crista estava PERDIDA dentro da caixa, frente em z −7,5): 4 lóbulos em z −14…−7 do
  // mundo (aqui +2), o da frente em cima da base do bico, o topo 1 u acima da caixa (y ~22)
  // m11c (prancha m11: os 4 círculos de raio 1,5 fundiam num bloco vermelho): mapa de pixels 8 × 6 (z −14…−6 do mundo,
  // y 16–22), os 2 lóbulos do meio mais altos com 1 tx de entalhe entre eles, os das pontas 1 tx mais baixos
  // m12 (crítico m11: "pincel escuro"): 9 × 6 (z −15…−6 do mundo), 4 lóbulos CHEIOS no tom 1, brilho 0 na beira de cima
  // de cada um, entalhe vazio de 1 tx nas 2 linhas de cima, sombra só na linha da base
  // m12b (foto m12 de perfil: os entalhes de 1 tx em cima liam "borrão"; a ficha PERFIL é um leque que SOBE para trás,
  // passando ~2 u do alto do casco): 7 × 7 (z −14…−7 do mundo, de 1 u à frente da testa como a gota até a boca do
  // capuz; atrás disso a ponta saía solta em cima do casco), altura por coluna com 2 entalhes fundos = 3 lóbulos que
  // crescem para trás; o tx de cima de cada coluna no brilho, a 1ª linha à mostra na sombra
  // m13 (crítico m12: espetos de 1 tx e 2 "antenas" acima do casco no 3/4): 8 × 7 (z −14…−6), 3 lóbulos de 2 tx com
  // entalhe de 1 tx; corpo tverm 1, o tx de cima tverm 0, a base à mostra tverm 4
  // m14 (crítico m13: o lóbulo alto atrás saía como toco na quina; ficha PERFIL: o mais alto no meio): 4-5-4-6-7-7-5-5,
  // as 2 colunas de trás rentes à tampa (y 21)
  const CRISTA_H = [4, 5, 4, 6, 7, 7, 5, 5];
  // m13b (close 3/4: o lóbulo alto em z −7…−6 saía em cima do casco como "antena"): 1 u para a frente (z −15…−7), o
  // último lóbulo encosta na boca do capuz
  C("crista", [0, 16, -13], [0, 7, 8], (f, x, y, z) => {
    const c = Math.floor(z + 13), r = Math.floor(23 - y), h = CRISTA_H[c];
    if (h === undefined || r < 7 - h) return null;
    return ["tverm", r === 7 - h ? 0 : r >= 5 ? 4 : 1];
  }, { nome: "crista_meio" });
  // m5c (prancha m5: de frente a crista tinha ~3 u — os 2 planos de lado, girados 55° em volta do meio, cruzavam o
  // centro; a ficha FRENTE tem ~8 u, 3 lóbulos, o do meio mais alto, afinando em V até a testa): 1 plano virado para
  // a frente, 9 × 7, em z −8,5 (logo à frente da aba do capuz), no lugar dos 2 de lado (−1 peça)
  // m6 (crítico m5: 9 × 7 em pontas de escada lia COROA): 7 × 4, 3 lóbulos redondos, o do meio 1 tx mais alto
  // m12 (crítico m11: de frente lia cruz/"T"): lóbulos 2–3–2, o do meio 1 tx mais alto, cantos de cima vazios
  // m16 (crítico m15: de frente a crista + o vermelho da testa formavam uma "cruz"): o topo em 3 lóbulos, alturas por
  // coluna 2-3-2-4-2-3-2 (o do meio mais alto), o tx de cima de cada coluna no brilho; a gota 1 u mais baixa
  const FRENTEC = V.mapa([
    "...0...",
    ".0.1.0.",
    "0101010",
    "3333333",
  ], -3.5, 22);
  C("crista", [-3.5, 18, -8.5], [7, 4, 0], (f, x, y) => {
    const ch = FRENTEC(x, y);
    return ch && ch !== "." ? ["tverm", +ch] : null;
  }, { nome: "crista_frente" });

  // BABADOR: o PAPO creme em caixa debaixo da cabeça e as pontas num plano rente. c1 (crítico: "retângulo creme", ficha
  // = escudo em V de ~5 pontas): papo 9 de largura; na fileira de baixo 5 pontas creme (colunas pares) com o marrom da
  // barriga entre elas; o plano continua as 3 do meio, a do centro a mais comprida (o V). O lado 1 tom mais claro
  // m1 (prancha c3: as colunas marrons do papo liam "cerca", "dentes"): o papo é um ESCUDO EM V creme, sem riscas:
  // largo em cima, estreitando 1 coluna por lado a cada fileira, a beira em creme mais escuro e as pontas no plano
  // m2 (crítico: o plano das pontas pendia como placa no perfil): sem plano; as 5 pontas pintadas na fileira de baixo
  // m5 (prancha m4: o papo de 3 u lia placa; ficha FRENTE e PERFIL: o babador creme vai do bico a y ~4, entre as
  // pernas, com 3 pontas, a do meio a mais comprida): 6 u de altura, V serrilhado pintado
  // m13 (crítico m12: no 3/4 "dominó", marrom DENTRO do creme): 3 linhas creme cheias e 5 dentes que só descem
  // (1, 2, 3, 2, 1 tx), nenhum marrom com creme embaixo
  // m12 (crítico m11: "retângulo creme, avental"): V de 5 pontas — 2 linhas creme inteiras, dentes em x −4, −2, 0, 2, 4,
  // depois ±2,5, ±1,5 e a ponta de 1 tx; o resto marrom das penas da barriga
  const PAPO = V.mapa([
    "CCCCCCCCC",
    "CCCCCCCCC",
    "CCCCCCCCC",
    "CMCMCMCMC",
    "MMMMCMMMM",
    "MMMMMMMMM",
  ], -4.5, 10);
  const CP = { C: ["tcreme", 1], c: ["tcreme", 2.2], M: ["tmarrom", 2] };
  C("cabeca", [-4.5, 4, -10.5], [9, 6, 4], (f, x, y, z) => {
    if (f === "down") return ["tmarrom", 2.6];
    if (f === "north") return CP[PAPO(x, y) || "M"];
    // m5b (perfil m5: o papo de lado lia bloco creme): de lado uma CUNHA creme que afina para baixo (ficha PERFIL)
    if (f === "east" || f === "west") {
      // m13 (crítico m12: de perfil "placa de papelão" bege): o lado marrom, só a coluna da frente creme e serrilhada
      // m15 (crítico m14: de perfil e no 3/4 o peito creme SUMIA, 20 de 24 px marrons; ficha PERFIL: o peito creme
      // inteiro debaixo da cara): creme nas 3 colunas da frente, a divisa com a de trás serrilhada (3 e 2 colunas), a
      // linha de baixo e6a972
      const c = Math.floor(z + 10.5), lin = Math.floor(y);
      if (c < (lin % 2 ? 3 : 2)) return lin <= 4 ? ["tbege", 1] : CP.C;
      return CP.M;
    }
    return ["tcreme", f === "up" ? 1.6 : 1.4];
  }, { nome: "papo" });
  return "cabeca ok";
};
