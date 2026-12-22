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
    "BMMrrMMB",
    "EBBrrBBE",
    "WIEMMEIW",
    "IPEMMEPI",
    "EECDDCEE",
    "CCCDDCCC",
    "CCCDDCCC",
  ], -4, 17);
  // LADO (k = z + 11, da frente para trás; j = 17 − y): a sobrancelha por cima, o olho inteiro (pupila na quina, o brilho
  // W de 1 tx atrás dela, a íris), o bege em volta; o creme da bochecha e do babador embaixo na frente, em serra
  const LADO = (z, y) => {
    const k = Math.floor(z + 11), j = Math.floor(17 - y);
    if (j === 1 && k <= 2) return "B";
    if (j === 2 && k <= 2) return "E";
    if (j === 3 || j === 4) { if (k === 0) return j === 3 ? "W" : "I"; if (k === 1) return "I"; if (k === 2) return "E"; }
    if (j === 5 && k <= 2) return "E";
    if (j >= 6 && k < 4 - (k % 2)) return "c";
    if (j >= 7) return "c";
    return "M";
  };
  const COR = { M: ["tmarrom", 1.6], C: ["tcreme", 1.4], c: ["tcreme", 1], P: ["tolho", 4], W: ["tolho", 0], I: ["tolho", 2],
                B: ["tmarrom", 4, "liso"], E: ["tbege", 1.4], R: ["tverm", 1], r: ["tverm", 2], D: ["tmarrom", 4, "liso"] };
  C("cabeca", [-4, 9, -11], [8, 8, 8], (f, x, y, z) => {
    if (f === "north") return COR[ROSTO(x, y) || "M"];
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
    if (f === "up") return ["tbico", 0.8];
    if (f === "down") return ["tbico", 3.4];
    // c1 ("bico de pato"): de frente a fileira de baixo 1 tom mais escura e o pixel do meio mais escuro ainda (gancho)
    if (f === "north") return y < 14 ? ["tbico", Math.abs(x) < 0.5 ? 3.4 : 2.4] : ["tbico", 1];
    if (z < -13) return ["tbico", y < 14 ? 3 : 2.2];         // a ponta
    if (y < 14) return ["tbico", 2.2];
    return ["tbico", 1.2];
  }, { nome: "bico" });
  C("maxila", [-1, 12, -13], [2, 1, 2], (f) => ["tbico", f === "up" ? 3 : 2.4], { nome: "maxila" });
  // BARBELA: c1 (crítico: "1 risco", escondida atrás do papo): 2 lóbulos de 2 × 3 × 1 debaixo do bico, 1 u à frente do
  // rosto, com 1 u de vão entre eles (a face atrás é escura ali: D)
  for (const [x0, l] of [[-2.5, "d"], [0.5, "e"]])
    C("cabeca", [x0, 9, -12], [2, 3, 1], (f, x, y) => {
      if (f === "north") return y > 11 ? ["tverm", 2] : (l === "d" ? x < -1.5 : x > 1.5) && y > 10 ? ["tverm", 0] : ["tverm", 1];
      if (f === "down") return ["tverm", 3];
      return ["tverm", f === "south" ? 3 : 2];
    }, { nome: `barbela_${l}` });

  // CRISTA: raiz de 2 u de largura saindo da testa (de frente, a crista vermelha que desce até entre os olhos) e 3 planos
  C("crista", [-1, 15.5, -11.3], [2, 4, 3], (f, x, y) => ["tverm", f === "up" ? 1 : y < 16.5 ? 2.6 : 2], { nome: "crista_raiz" });
  // plano do meio (x = 0): c1 (crítico: crista em degraus "sangue seco"): 4 lóbulos arredondados de 2–3 tx, o da frente
  // mais baixo, o 3º o mais alto (ficha PERFIL); linhas de y 24 a 16, colunas de z −12 a −2
  const LOBOS = V.mapa([
    "......1...",
    ".....121..",
    "...1.122.1",
    "..12122212",
    "1122222222",
    "2222222222",
    "3333333333",
    "3333333333",
  ], -12, 24);
  C("crista", [0, 16, -12], [0, 8, 10], (f, x, y, z) => {
    const ch = LOBOS(z, y);
    return ch && ch !== "." ? ["tverm", +ch] : null;
  }, { nome: "crista_meio" });
  // planos de lado (ficha FRENTE: um lóbulo de cada lado do do meio, mais baixos): 5 × 6, girados ±35° em y
  const LADOC = V.mapa([
    "..11..",
    ".1221.",
    "112221",
    "122222",
    "222222",
    "333333",
    "333333",
  ], -11.5, 23);
  for (const s of [-1, 1])
    C("crista", [0, 16, -11.5], [0, 7, 6], (f, x, y, z) => {
      const ch = LADOC(z, y);
      return ch && ch !== "." ? ["tverm", +ch] : null;
    }, { nome: `crista_${s < 0 ? "d" : "e"}`, rot: R(0, s * 55, 0), pivo: [0, 16, -9] });

  // BABADOR: o PAPO creme em caixa debaixo da cabeça e as pontas num plano rente. c1 (crítico: "retângulo creme", ficha
  // = escudo em V de ~5 pontas): papo 9 de largura; na fileira de baixo 5 pontas creme (colunas pares) com o marrom da
  // barriga entre elas; o plano continua as 3 do meio, a do centro a mais comprida (o V). O lado 1 tom mais claro
  // m1 (prancha c3: as colunas marrons do papo liam "cerca", "dentes"): o papo é um ESCUDO EM V creme, sem riscas:
  // largo em cima, estreitando 1 coluna por lado a cada fileira, a beira em creme mais escuro e as pontas no plano
  // m2 (crítico: o plano das pontas pendia como placa no perfil): sem plano; as 5 pontas pintadas na fileira de baixo
  const PAPO = V.mapa([
    "cCCCCCCCc",
    "CCCCCCCCC",
    "CMCMCMCMC",
  ], -4.5, 10);
  const CP = { C: ["tcreme", 1], c: ["tcreme", 2.2], M: ["tmarrom", 2.4] };
  C("cabeca", [-4.5, 7, -10.5], [9, 3, 4], (f, x, y, z) => {
    if (f === "down") return ["tcreme", 2.6];
    if (f === "north") return CP[PAPO(x, y) || "M"];
    return ["tcreme", f === "up" ? 1.6 : 1.4];
  }, { nome: "papo" });
  return "cabeca ok";
};
