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
  };
  // ---- cabeça: frente 10 × 8 (y 26,5 → 18,5), lado 10 (z −5,5 → 4,5) ----
  // v3d (crítico 14): os lóbulos de lado da crista descem sobre a testa só na pintura (R)
  const ROSTO = ["MRRRMMRRRM", "BMRMMMMRMB", "PMMMMMMMMP", "MMMMMMMMMM",
                 "KKMMMMMMKK", "KKKMMMMKKK", "KKKMMMMKKK", "MKKMMMMKKM"];
  const LADO = ["MMMMMMMEEE", "BBMMMMMEEE", "PWMMMMMEEE", "MMMMMMMEEE",
                "KKKKKKKMEE", "KKKKKKKMEE", "KKKKKKMMEE", "MKKKKMMMEE"];
  C("cabeca", [-5, 18.5, -5.5], [10, 8, 10], (f, x, y, z) => {
    const j = Math.min(7, Math.max(0, Math.floor(26.5 - y)));
    if (f === "north") { const i = Math.min(9, Math.floor(x + 5)); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") {   // o lado leva luz 0,6 do motor: marrom 1 tom e creme na rampa clara
      const k = Math.min(9, Math.floor(z + 5.5)), r = COR[LADO[j][k]](k, j);
      if (r[0] === "ccreme") return L("ccremeL", 1 + tr(k, j) * 0.6);
      return r[0] === "cmarrom" ? L("cmarrom", r[1] - 1) : r;
    }
    if (f === "up") return L("cmarrom", 1 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);   // 3 tons (régua: face chapada)
    if (f === "down") return L("cmarrom", 3 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(z + 20)) % 3 + 3) % 3]);
    return L("cmarrom", 2 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(y)) % 3 + 3) % 3]);   // nuca em 3 tons
  }, { nome: "cabeca" });

  // ---- bico: 4 × 2 × 4, gancho 2 × 1 × 1 caído na ponta ----
  C("cabeca", [-2, 21.5, -9.5], [4, 2, 4], (f, x, y, z) => {
    const ponta = z < -8.5, baixo = y < 22.5;
    if (f === "up") return L("cbico", z < -6.5 && Math.abs(x) < 1 ? 0 : 0.6 + Math.floor(z + 20) % 2 * 0.4);
    if (f === "down") return L("cbico", 3);
    if (f === "north") return L("cbico", baixo ? 2.2 : 1);
    if (f === "south") return L("cbico", 2.4);
    return L("cpataL", ponta && baixo ? 3 : baixo ? 2 : 1);
  }, { nome: "bico" });
  C("cabeca", [-1, 20.5, -9.5], [2, 1, 1], (f) => L("cbico", f === "up" ? 2 : f === "north" ? 2.4 : 3), { nome: "bico_gancho" });

  // ---- incisivos (osso da maxila: abrem na briga) ----
  C("maxila", [-2, 19.5, -8.5], [4, 2, 1], (f, x, y) => {
    const i = Math.floor(x + 2), j = Math.floor(21.5 - y);
    if (f === "north") return L("cdente", (i % 2 ? 2 : 0) + (j ? 0.6 : 0));
    if (f === "down") return L("cdente", 2);
    return L("cdente", 1 + j * 0.4);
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
  const TUFO = ["....XXX", "XXXXXXX", "XXXXXXX", "XXXXXXX", ".XX.XX."];   // v3j: y 23 → 18 (as placas até y 24 liam mãos/orelhas)   // v3h (fofo): almofada redonda   // v3e: 7 de largura (|x| 10,5)   // y 24 → 18 (local), i 0 = |x| 3,5
  const tufoD = (i, j) => !!TUFO[j] && TUFO[j][i] === "X";
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";   // a lib espelha x
    G(`bochecha_${l}`, "cabeca", [s * 4.5, 20.5, -2.5], R(0, 0, s * 5));
    // v3i (dono: "ele é para ser fofo"; a placa fina de 7 × 6 lia ORELHA levantada): almofada sólida 5 × 4 × 6
    // (|x| 4–9, y 19–23, z −5,5..0,5), toda creme por fora (de perfil a ficha tem o bigode creme cobrindo a bochecha)
    C(`bochecha_${l}`, [s > 0 ? 4 : -9, 19, -5.5], [5, 3, 6], (f, x, y, z) => {
      const j = Math.floor(22 - y);
      if (f === "up") return L("cbig", (Math.floor(z + 20) % 3 === 0) ? 1 : 0);
      if (f === "down") return L("cbig", 3 + (Math.floor(x + 20) % 2));
      if (f === "south") return L("ccreme", 3);
      if (f === fora) return L("ccremeL", j === 2 ? 2 : j === 0 ? 0 : 1);
      if (f === "north") return L("cbig", j);
      return L("ccremeL", 2);
    }, { nome: `bochecha_${l}` });
    C(`bochecha_${l}`, [s > 0 ? 3.5 : -10.5, 18, -5.6], [7, 5, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 3.5), j = Math.floor(23 - y);
      if (!tufoD(i, j)) return null;
      const beira = !tufoD(i, j + 1) || (!tufoD(i + 1, j) && j > 1);   // contorno só embaixo e na ponta de fora
      return L("cbig", beira ? 2.4 : j <= 2 ? 0 : 1);
    }, { nome: `bochecha_${l}_frente` });
  }

  // ---- CRISTA (v3d, crítico 14: "gorro de framboesa", sem lóbulo, fiapos de perfil): base 6 × 2 × 9 rente à testa
  // (y 25,5–27,5, z −5,5..3,5), o alto sólido saiu; o plano de perfil mostra 4 lóbulos (2, 3, 2, 2 u, descendo para a
  // nuca) com entalhes transparentes de 1 u; o da frente em z −5,55 tem 3 lóbulos com 2 entalhes 1 × 2 u. Pintura em
  // faixas: alto do lóbulo #ff7a66, meio #e83a30, base e vinco #a02628 (sem xadrez)
  const Lc = (lado, t) => L(lado ? "cvermL" : "cverm", t);
  C("crista", [-3, 25.5, -5.5], [6, 2, 9], (f, x, y, z) => {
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
  const FR = ["...XXX...", "XX.XXX.XX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX"];   // v3k: 3 lóbulos (2-3-2) com entalhe aberto, pintura lisa (a cúpula lia gorro)   // v3i: entalhes abertos para cima (fechado lia argola)   // v3h (fofo): cúpula de lóbulos redondos
  C("crista", [-4.5, 26.5, -5.55], [9, 5, 0], (f, x, y) => tintaCrista(FR, Math.floor(x + 4.5), Math.floor(31.5 - y), false),
    { nome: "crista_frente" });
  // perfil 11 (z −5,5 → 5,5) × 7 (y 31,5 → 24,5)
  const PF = ["....XX.....", ".XX.XXX.XX.", "XXXXXXXXXXX", "XXXXXXXXXXX", "XXXXXXXXXXX", ".........XX", "..........X"];   // v3h: entalhe de 1 u só no alto
  C("crista", [0, 24.5, -5.5], [0, 7, 11], (f, x, y, z) => tintaCrista(PF, Math.floor(z + 5.5), Math.floor(31.5 - y), true),
    { nome: "crista_perfil" });
  return "cabeca ok";
};
