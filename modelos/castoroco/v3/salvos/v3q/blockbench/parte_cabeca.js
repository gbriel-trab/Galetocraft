// Castorocó #017 v3 — CABEÇA, do zero (07/12/2026, dono: "O castoroco não parece um galo em nada").
// A v2 tinha o "bigode" como uma barra creme NA FRENTE do rosto (de perfil: focinheira), a cabeça larga e achatada
// afundada na bola e a crista pequena em pontas (coroa). Ficha amostrada a 1 u (scratchpad amostra017.py):
// - cabeça marrom 10 × 8 × 10 (|x| 5, y 18,5–26,5, rosto em z −5,5), assentada no alto do corpo;
// - CRISTA grande e redonda: de frente cúpula de 8 (y 25,5–31,5) com o lóbulo do meio mais alto; de perfil 10 de
//   comprimento (z −4,5..5,5) com 4 lóbulos, o de trás caindo sobre a nuca;
// - BICO amarelo comprido: 4 × 2 × 4 à frente do rosto (ponta em z −9,5) com o gancho caído; 2 INCISIVOS brancos
//   debaixo dele (no osso da maxila); BARBELA vermelha na garganta (frente 1 u à frente do rosto);
// - BOCHECHAS creme = tufos NO LADO da cabeça (|x| 4–8, z −5..2), varrendo para fora e para cima (giro 7,5°), com
//   as pontas de cima para fora — não mais barra na frente do rosto;
// - olho pequeno no lado (2 × 1, decisão do dono), sobrancelha escura em V por cima, 1 px de pupila na frente.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 18.5, 0]);
  G("maxila", "cabeca", [0, 21.5, -8]);
  G("barbela", "cabeca", [0, 21, -6]);
  G("crista", "cabeca", [0, 26, 0]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const tr = V.traco;
  const COR = {
    M: (a, b) => L("cmarrom", 1 + tr(a, b) * 0.8),
    E: (a, b) => L("cmarrom", 2.6 + tr(a, b) * 0.6),
    K: (a, b) => L("ccreme", 0.8 + tr(a, b) * 0.6),
    D: () => L("cescuro", 4), B: (a, b) => L("cescuro", 1 + tr(a, b)), P: () => L("molho", 4), W: () => L("ccreme", 0), R: () => L("cverm", 2.4),
    S: () => L("cescuro", 3), O: () => L("cdente", 0), I: () => L("molho", 3),
  };
  // ---- cabeça: frente 10 × 8 (y 26,5 → 18,5), lado 10 (z −5,5 → 4,5) ----
  // v3d (crítico 14): os lóbulos de lado da crista descem sobre a testa só na pintura (R)
  // v3n (dono 07/12: "Melhore os olhos principalmente, os dentes e o bico"; ficha medida a 1 u): o rosto da ficha é
  // FRONTAL — os olhos ficam NA FRENTE, ao lado do alto do bico (|x| 2–4, y 23,5–25,5), 2 × 2 (o máximo da regra do
  // dono): branco por fora, íris/pupila por dentro (olhando para o bico), sobrancelha grossa #46261e por cima descendo
  // para o bico. O olho do lado saiu (um olho por lado, numa face só).
  // v3p (dono 07/12: "Garante um 8 para ele, tente deixar igual a imagem original"): a ficha de PERFIL mostra o olho
  // (2 de comprimento, 0,7–2,6 atrás da frente do rosto) e a de frente o mostra em |x| 2–4 — é UM olho que dobra a
  // quina de uma cara redonda. A cabeça vira ROSTO 8 × 8 × 2 (|x| ≤ 4, z −5,5..−3,5) + crânio 10 × 8 × 8 atrás: o olho
  // fica na quina do rosto (frente |x| 2–4, lado z −5,5..−4,5), a pupila SÓ na coluna da quina (frente + lado = uma
  // pupila: de frente olha para a frente, de perfil olha para o bico), o branco depois dela; sobrancelha #46261e por
  // cima dobrando a quina e descendo para o bico. De frente a quina do crânio (|x| 4–5) arredonda a cabeça.
  const ROSTO = ["SSSMMSSS", "OOSMMSOO", "POMMMMOP", "KKMMMMKK", "KKMMMMKK", "KKMMMMKK", "KKMMMMKK", "MKMMMMKM"];
  const QUINA = ["SS", "OM", "PM", "MM", "MM", "MM", "MM", "MM"];   // lado do rosto, k 0 = quina da frente
  const LADO = "MMMMMEEE";                                           // lado do crânio (z −3,5 → 4,5)
  const ladoCor = r => r[0] === "cmarrom" ? L("cmarrom", r[1] - 1) : r;   // o lado leva luz 0,6 do motor
  const tampa = (f, x, y, z) => {
    if (f === "up") return L("cmarrom", 1 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);   // 3 tons (régua: face chapada)
    if (f === "down") return L("cmarrom", 3 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);
    return L("cmarrom", 2 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(y)) % 3 + 3) % 3]);   // nuca em 3 tons
  };
  C("cabeca", [-4, 18.5, -5.5], [8, 8, 2], (f, x, y, z) => {
    const j = Math.min(7, Math.max(0, Math.floor(26.5 - y)));
    if (f === "north") { const i = Math.min(7, Math.floor(x + 4)); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") { const k = Math.min(1, Math.floor(z + 5.5)); return ladoCor(COR[QUINA[j][k]](k, j)); }
    return tampa(f, x, y, z);
  }, { nome: "rosto" });
  C("cabeca", [-5, 18.5, -3.5], [10, 8, 8], (f, x, y, z) => {
    const j = Math.min(7, Math.max(0, Math.floor(26.5 - y)));
    if (f === "north") return COR.M(Math.floor(x + 5), j);
    if (f === "east" || f === "west") { const k = Math.min(7, Math.floor(z + 3.5)); return ladoCor(COR[LADO[k]](k, j)); }
    return tampa(f, x, y, z);
  }, { nome: "cabeca" });

  // ---- bico (v3n, pela ficha: 4,5 de largura embaixo, 3 em cima, 3 de altura, 4 de comprimento, ponta redonda):
  // corpo 5 × 2 × 4 (y 21,5–23,5, ponta z −9,5) + topo 3 × 1 × 3 (y 23,5–24,5) — de frente trapézio, de perfil a ponta
  // de cima arredonda; narinas de 1 px no topo; a fileira de baixo da frente escurece (o gancho caindo sobre os dentes)
  C("cabeca", [-2.5, 21.5, -9.5], [5, 2, 4], (f, x, y, z) => {
    const i = Math.floor(x + 2.5), baixo = y < 22.5, ponta = z < -8.5;
    if (f === "north") return L("cbico", baixo ? (i === 0 || i === 4 ? 3 : 2) : (i === 0 || i === 4 ? 2 : 1));
    if (f === "up") return L("cbico", i === 0 || i === 4 ? 1 : 0);
    if (f === "down") return L("cbico", 3 + (i % 2));
    if (f === "south") return L("cbico", 2.4);
    return L("cpataL", ponta ? (baixo ? 3 : 2) : baixo ? 2 : 1);
  }, { nome: "bico" });
  C("cabeca", [-1.5, 23.5, -8.5], [3, 1, 3], (f, x, y, z) => {
    const i = Math.floor(x + 1.5), k = Math.floor(z + 8.5);
    if (f === "up") return L("cbico", (i === 0 || i === 2) && k === 1 ? 3 : 0);   // narinas
    if (f === "north") return L("cbico", 0);
    if (f === "down" || f === "south") return L("cbico", 2);
    return L("cpataL", 1);
  }, { nome: "bico_topo" });

  // ---- DENTÕES (osso da maxila: abrem na briga) — v3n, pela ficha: 2 dentes brancos de 2 × 2 com fresta escura de
  // 1 px no meio, logo embaixo da ponta do bico (frente 0,5 u atrás da ponta)
  C("maxila", [-2.5, 19.5, -9], [5, 2, 1], (f, x, y) => {
    const i = Math.floor(x + 2.5), j = Math.floor(21.5 - y);
    if (f === "north") {
      if (i === 2) return L("cdente", 4);                                   // fresta entre os dentes
      return L("cdente", j === 0 ? 0 : (i === 0 || i === 4 ? 2 : 1));      // quina de baixo arredondada
    }
    if (f === "down") return L("cdente", i === 2 ? 4 : 2);
    if (f === "up") return L("cdente", 3);
    return L("cdente", 1 + j);
  }, { nome: "dente" });

  // ---- barbela na garganta: 2 × 3 × 1, frente 1 u à frente do rosto ----
  // v3d (crítico 14: 1 px de perfil, batom de frente): 2 × 4 × 2 (y 16–20, z −6,5..−4,5), 2 lóbulos #e8402c, lado
  // #ff6a58 (sai ×0,6); o peito recuou 2 u para abrir a garganta
  C("barbela", [-1, 16, -6.5], [2, 4, 2], (f, x, y, z) => {
    const j = Math.floor(20 - y);
    if (f === "north") return L("cverm", j === 3 ? 2.2 : j === 0 ? 1.6 : 1);
    if (f === "down") return L("cverm", 2.6);
    if (f === "up" || f === "south") return L("cverm", 2.4);
    return L("cvermL", j === 3 ? 2 : j === 0 ? 1.6 : 1);
  }, { nome: "barbela" });

  // ---- bochechas: tufo sólido + plano da frente com a silhueta fofa (pontas para fora e para cima) ----
  // v3b (as pontas de cima liam ORELHAS/chifres): 1 ponta só, para fora, logo acima da caixa
  // v3d (crítico 14: retângulo horizontal = orelha de abano): plano 8 × 6 até |x| 11,5 em "~" — a ponta de dentro desce
  // até a base dos dentes, a de fora sobe (giro de 15°) até o topo do olho, 3 tufos redondos de 2 u embaixo
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";   // a lib espelha x
    G(`bochecha_${l}`, "cabeca", [s * 4, 21.5, -2], R(0, 0, s * 10));   // v3p: a ficha de frente sobe ~1,2 u para fora em 6 u (≈ 12°)
    // v3i (dono: "ele é para ser fofo"; a placa fina de 7 × 6 lia ORELHA levantada): almofada sólida 5 × 4 × 6
    // (|x| 4–9, y 19–23, z −5,5..0,5), toda creme por fora (de perfil a ficha tem o bigode creme cobrindo a bochecha)
    // v3l (dono: "muita coisa empilhada"): o bigode é UMA almofada 5 × 4 × 5 por lado (|x| 4–9, y 18,5–22,5,
    // 0,5 u à frente do rosto), sem placa por cima e sem giro; os tufos da ficha são pintura na fileira de baixo
    // v3p (ficha medida a 1 u: de frente o bigode vai de |x| 2,5 — encostado no bico — a 8,5, y 19,5–23,5, encostado
    // debaixo do olho; de perfil é um remendo creme NO LADO da cara de z −4,5 a +2,5, com a ponta para trás; o bigode
    // da v3o, 1 u mais baixo, curto e à frente do rosto, lia FOCINHEIRA de perfil): 6 × 4 × 8, z −6..2
    const FRENTE_B = ["111000", "100001", "111112", "231313"];   // dentro → fora; tufos na fileira de baixo
    const LADO_B = ["21100012", "10000001", "11000011", "23131323"];   // frente → trás
    C(`bochecha_${l}`, [s > 0 ? 2.5 : -8.5, 19.5, -6], [6, 4, 8], (f, x, y, z) => {
      const j = Math.min(3, Math.floor(23.5 - y)), i = Math.min(5, Math.floor(Math.abs(x) - 2.5)), k = Math.min(7, Math.floor(z + 6));
      if (f === "north") return L("cbig", +FRENTE_B[j][i]);
      if (f === fora) return L("ccremeL", +LADO_B[j][k]);
      if (f === "up") return L("cbig", (i + k) % 3 === 0 ? 1 : 0);
      if (f === "down") return L("cbig", 3 + (i % 2));
      if (f === "south") return L("ccreme", 3);
      return L("ccremeL", 2);
    }, { nome: `bochecha_${l}` });
  }

  // ---- CRISTA (v3d, crítico 14: "gorro de framboesa", sem lóbulo, fiapos de perfil): base 6 × 2 × 9 rente à testa
  // (y 25,5–27,5, z −5,5..3,5), o alto sólido saiu; o plano de perfil mostra 4 lóbulos (2, 3, 2, 2 u, descendo para a
  // nuca) com entalhes transparentes de 1 u; o da frente em z −5,55 tem 3 lóbulos com 2 entalhes 1 × 2 u. Pintura em
  // faixas: alto do lóbulo #ff7a66, meio #e83a30, base e vinco #a02628 (sem xadrez)
  const Lc = (lado, t) => L(lado ? "cvermL" : "cverm", t);
  // v3n: a base subiu para o alto da cabeça (y 26,5): em y 25,5 ela cobria a sobrancelha na frente
  C("crista", [-4.5, 26.5, -5.5], [9, 2, 9], (f, x, y, z) => {   // v3p: 9 de largura (o plano da frente de 9 tinha as pontas soltas)
    const fx = Math.floor(x + 20) % 2 * 0.5, fz = Math.floor(z + 20) % 2 * 0.5;   // v3f: faixas (régua: face chapada)
    if (f === "up") return Lc(false, 1 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);
    if (f === "north") return Lc(false, 1);
    if (f === "south") return Lc(false, 2.2 + fx);
    if (f === "down") return Lc(false, 3 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);
    return Lc(true, y < 26.5 ? 2 : 1);
  }, { nome: "crista_base" });
  const mapa = (M, i, j) => !!M[j] && M[j][i] !== undefined && M[j][i] !== ".";
  const tintaCrista = (M, i, j, lado) => {
    if (!mapa(M, i, j)) return null;
    if (M[j][i] === "v") return Lc(lado, 2);                      // v3j: vinco de 1 px, vermelho médio
    if (!mapa(M, i, j - 1)) return Lc(lado, 0);                   // alto do lóbulo
    return Lc(lado, M.length - 1 - j === 0 && !lado ? 2 : 1);     // meio liso, base escura
  };
  // frente 8 (x −4..4) × 5 (y 31,5 → 26,5)
  // v3e: os entalhes transparentes de frente liam COROA/tridente (a ficha de frente é cúpula de lóbulos): vinco escuro
  // v3p (a faixa de 3 fileiras com 3 dentes quadrados lia COROA; a ficha de frente: lóbulo do meio redondo e mais alto,
  // os de lado redondos e mais baixos, separados por vincos que descem até a base)
  const FR = ["....X....", "...XXX...", ".X.XXX.X.", "XXvXXXvXX", "XXXXXXXXX"];   // v3k: 3 lóbulos (2-3-2) com entalhe aberto, pintura lisa (a cúpula lia gorro)   // v3i: entalhes abertos para cima (fechado lia argola)   // v3h (fofo): cúpula de lóbulos redondos
  C("crista", [-4.5, 26.5, -5.55], [9, 5, 0], (f, x, y) => tintaCrista(FR, Math.floor(x + 4.5), Math.floor(31.5 - y), false),
    { nome: "crista_frente" });
  // perfil 11 (z −5,5 → 5,5) × 7 (y 31,5 → 24,5)
  const PF = ["....XX.....", "..X.XXX.X..", ".XXvXXXvXXX", "XXXXXXXXXXX", "XXXXXXXXXXX", ".........XX", "..........X"];   // v3h: entalhe de 1 u só no alto
  C("crista", [0, 24.5, -5.5], [0, 7, 11], (f, x, y, z) => tintaCrista(PF, Math.floor(z + 5.5), Math.floor(31.5 - y), true),
    { nome: "crista_perfil" });
  return "cabeca ok";
};
