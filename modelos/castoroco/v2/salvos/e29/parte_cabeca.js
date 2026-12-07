// Castorocó #017 v2 — CABEÇA. e10 (crítico 3: bigode "papelão cinza/pente", dentes cinza que somem de perfil, crista
// "coroa de caixa" 75 % da cabeça, barbela "língua"; e9 com a cabeça 12 × 8 curta e o olho escondido de perfil) →
// refeita pela grade da ficha: cabeça 11 × 10 × 9 (y 15–25, |x| 5,5, z −6..3), afundada 2 u na bola.
// - olho pequeno no LADO (2 × 1, pupila na frente, 1 px branco na quina), sobrancelha escura em V por cima;
// - BIGODE = 1 caixa creme 6 × 5 × 4 por lado (|x| 2–8, y 15,5–20,5, 1,5 u à frente do rosto), a ponta de fora sobe
//   10° (a ficha: a ponta do bigode sobe a y 21,5 em |x| 8); creme pintado MAIS CLARO no lado (o motor escurece o lado
//   a 0,6: o creme de lado lia cinza); a bochecha creme continua no lado da cabeça até z 0 com 1 tufo para trás;
// - bico 5 × 2 × 3; 2 INCISIVOS brancos 2 × 3 px com fresta escura, 0,5 u atrás da ponta do bico (lêem de perfil);
// - barbela vermelha na garganta, debaixo dos dentes (frente 0,5 u à frente do rosto);
// - (e17: bigode, bico, dentes, barbela e crista refeitos pelo crítico 4 — ver os blocos abaixo)
// - CRISTA 7 de largura (≈ 60 % da cabeça, a ficha 52–60 %), 4,5 acima: lóbulo do meio sólido 3 × 4 × 4, 2 lóbulos
//   de lado sólidos 2 × 3 × 3 abrindo 17,5° (o entalhe entre eles é real, não pintado) + 1 plano de perfil com os
//   4 lóbulos que descem para a nuca.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 16, -1]);
  G("maxila", "cabeca", [0, 19, -6]);
  G("barbela", "cabeca", [0, 17, -6]);
  G("crista", "cabeca", [0, 24, -0.5]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const tr = V.traco;
  const COR = {
    // e14 (régua: salto de luz 73 no lado da cabeça — o tom quebrado arredondava e o lado ficava chapado, só com as
    // bordas duras creme/marrom): traço de matéria de 2 tons VIZINHOS inteiros no marrom, no creme e na nuca
    M: (a, b) => L("cmarrom", 1 + tr(a, b) + (b > 6 ? 0.4 : 0)),
    E: (a, b) => L("cmarrom", 3 + tr(a, b)),
    K: (a, b) => L("ccreme", 1 + tr(a, b + 1)),   // e11: creme quente (crosto lia cinza)
    D: () => L("molho", 4), W: () => L("ccreme", 0), P: () => L("molho", 4),   // e29 (crítico 12): #1a0c08
    T: () => L("cescuro", 2.2),   // e18: 1 px #5a2c20 na borda de cima do crescente, debaixo do olho
  };
  // frente 11 × 10 (y 25 → 15): sobrancelha em V que desce para dentro, 1 px branco do olho na quina; a parte de baixo
  // fica atrás do bigode, dos dentes e da barbela (creme entre eles)
  // e16 (close lado a lado: a cabeça 10 de altura deixava a crista pequena; na ficha a cabeça tem ~8,5): 9 de altura
  // e23 (crítico 7): sobrancelha de 3 px em V de verdade (a ficha: a ponta de dentro desce para o bico)
  // e25 (ficha na grade do modelo: sobrancelha logo debaixo da crista, olho na altura do topo do bico): 1 u mais altos
  // e26 (crítico 10: de frente a sobrancelha não faz V e some debaixo da crista): 3 px #3a1c14 descendo para o bico —
  // quina de cima, a do lado e 1 px mais para dentro e para baixo
  // e28 (crítico 11 = 4,0, "SEM OLHO": a ponta do bigode em y 24 cobria o olho do lado no 3/4): olho 2 × 2 PINTADO NA
  // FRENTE em |x| 3,5–5,5, y 22–24 — sobrancelha #3a1c14 em y 23–24, pupila #3a1c14 em |x| 3,5–4,5 (junto do bico) e
  // branco #fff3e0 em |x| 4,5–5,5 dobrando 1 px no lado; o olho do lado sai
  // e29 (crítico 12 = 4,0: no 3/4 o olho SUMIU e de frente era só barra escura; manda a decisão do dono, OLHO PEQUENO
  // NO LADO): olho no lado (x ±5,5), y 22–23, z −7..−5 — pupila #1a0c08 na frente, branco #fff3e0 atrás; sobrancelha
  // #1a0c08 em y 23–24 por cima dos dois, dobrando 2 px na frente (|x| 3,5–5,5); a pupila dobra 1 px na frente
  // (|x| 4,5–5,5, y 22–23); sem branco na frente
  const ROSTO = ["DDMMMMMMMDD", "PMMMMMMMMMP", "MMMMMMMMMMM", "MMMMMMMMMMM",
                 "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK", "KKKKKKKKKKK"];
  // lado 9 (z −6 → 3) × 10: olho 2 × 1 em y 22–23, sobrancelha de 3 px em cima; bochecha creme y 15–21 até z 0 com o
  // tufo apontando para trás em y 18–19; nuca escura (E) nos 3 de trás
  // e18 (crítico 5: o creme enchia o lado em y 15–20 = focinheira): bochecha em CRESCENTE — creme z −3,5..−1 em y 17–20,
  // afinando até a ponta em z 1,5, y 19–20; y 15–17 marrom; 1 px escuro (T) na borda de cima, debaixo do olho
  const LADO = ["DDMMMMEEE", "PWMMMMEEE", "MMMMMMEEE", "MMMTTTTTE", "KKKKKKKKE",
                "KKKKKKKEE", "KKKKKKEEE", "KKKMMMEEE", "KKKMMMEEE"];
  C("cabeca", [-5.5, 15, -7], [11, 9, 9], (f, x, y, z) => {   // e17: 1 u à frente (de perfil o bigode não sobra = "focinheira")
    const j = Math.min(8, Math.floor(24 - y));
    if (f === "north") { const i = Math.floor(x + 5.5); return COR[ROSTO[j][i]](i, j); }
    if (f === "east" || f === "west") {   // e12: o lado leva luz 0,6 do motor — marrom e creme 0,5 tom mais claros
      const k = Math.floor(z + 7), r = COR[LADO[j][k]](k, j);
      if (r[0] === "ccreme") return L("ccremeL", 1 + tr(k, j) * 0.6);   // e19 (crítico 6: o crescente saía cinza): #ffd9a0
      return r[0] === "cmarrom" ? [r[0], Math.max(0, r[1] - 1), "liso"] : r;
    }
    const a = Math.floor(x + 5.5), b = Math.floor(z + 7);
    if (f === "up") return L("cmarrom", 0.4 + tr(a, b) * 0.6 + (z > 0 ? 0.5 : 0) + Math.abs(x) * 0.08);
    if (f === "down") return L("cmarrom", 2.2 + Math.abs(x) * 0.12 + (z > 0 ? 0.4 : 0));
    // e12 (de costas a nuca era um retângulo escuro chapado): penas da nuca em V descendo, 1 risca de luz a cada 3 px,
    // clara em cima e escura embaixo
    const ri = (Math.floor(Math.abs(x) + j * 0.5) % 3) === 0;
    return L("cmarrom", 1.6 + j * 0.15 + (ri ? -0.4 : 0));
  }, { nome: "cabeca" });

  // ---- BIGODE: 2 segmentos sólidos por lado (o de e16, que de frente o crítico 4 aceitou) — e17: a cabeça foi 1 u para
  // a frente, então de perfil o bigode sai só 0,5 u do rosto (bochecha, não focinho); a ponta gira 20° para cima e 20°
  // para TRÁS (de perfil o creme corre para trás como o crescente da ficha). (O plano de 3 pontas lia "mão de papel".)
  // e25 (o crítico 9 pediu a ponta subindo 30° até y 23: saiu CHIFRE; a ficha amostrada na grade do modelo: o bigode é
  // uma massa larga em y 17–21, de |x| 2,5 (encostado nos dentes) até |x| ≈ 12 na altura y 19–20, a ponta só um pouco
  // para cima): massa 7 × 4 × 4 por lado (|x| 2,5–9,5) + ponta 3 × 3 × 3 subindo 15° e indo 20° para trás até |x| 12;
  // tufos marcados por traços #e0b07a em |x| 5, 7 e 9; moldura de 1 px #5a3a2a junto aos dentes
  // e26 (crítico 10: MEU DESVIO DA e25 ESTAVA ERRADO — a ficha de frente amostrada a 1 u dá o creme em y 19,5–24,5,
  // meia-largura ≈ 9 em y 22–23, pontas subindo até o olho; o |x| 12 da e25 lia GUIDÃO): massa 6 × 4 × 4 por lado em
  // |x| 2,5–8,5, y 18–22 (o topo logo abaixo do olho, sem rolar) + ponta 3 × 3 × 3 em |x| 7–10 subindo 30° até y ≈ 24
  // (|x| ≤ 9,6), sem girar para trás
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // e29 (crítico 12: a massa de 4 u de fundo lia CAIXA): 2 u de fundo (z −9..−7)
    C("cabeca", [s > 0 ? 2.5 : -8.5, 18, -9], [6, 4, 2], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 2.5), j = Math.floor(22 - y);
      if (f === "north") {
        if (i === 0 && j >= 1) return L("cdente", 4);                                  // moldura dos dentes
        // e28 (crítico 11: "bigode de papelão" — colunas claras de cima a baixo): 3 TUFOS — 2 entalhes #c08450 só em
        // y 18–19 (|x| 4,5–5,5 e 6,5–7,5), meio #ffd9a0, alto #ffe6c4
        if (j === 3 && (i === 2 || i === 4)) return L("ccauda", 1);
        return j === 0 ? L("ccreme", 1) : L("cbig", 2);
      }
      if (f === "east" || f === "west") return L("ccremeL", j === 3 ? 2 : 1);
      if (f === "up") return L("cbig", 0);
      if (f === "down") return L("cbig", 2);
      return L("cbig", 3);
    }, { nome: `bigode_${l}` });
    // e28 (crítico 11): ponta 3 × 2 × 3 em y 20,5–22,5, pivô (±7; 20,5), 30° → chega a |x| ≈ 9,6, y ≈ 23,7 (abaixo e por
    // fora do olho); frente #ffe6c4 com 1 px #fff3e0 na curva
    // e29 (crítico 12: a ponta a 30° tampava o olho — largura em y 24 de 17,9 u, a ficha 14,2): 10°, topo ≤ y 22,
    // 3 × 2 × 2 em z −9..−7
    C("cabeca", [s > 0 ? 7 : -10, 19.5, -9], [3, 2, 2], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 7), j = Math.floor(21.5 - y);
      if (f === "north") return j === 0 && i === 2 ? L("ccreme", 0) : j === 0 ? L("ccreme", 1) : L("cbig", 2);
      if (f === "east" || f === "west") return L("ccremeL", j === 1 ? 2 : 1);
      if (f === "up") return L("ccreme", 1);
      return L("cbig", 2);
    }, { nome: `bigode_${l}_ponta`, rot: R(0, 0, s * 10), pivo: [s * 7, 19.5, -8] });
  }

  // ---- BICO, INCISIVOS ----
  // e17 (crítico 4: "bico toco"): 5 × 3 × 4, sai 3 u à frente do bigode; o gancho é PINTADO (a ponta de baixo da frente
  // e o canto de cima da frente arredondado no lado), sem peça
  // e24 (crítico 8: bico de 5 u = "cubo amarelo"; a ficha dá 0,32 da cabeça): 4 de largura (|x| ≤ 2), inclinado 8°
  // e25 (crítico 9 pediu 7 de largura; o crítico 8 pediu 4; medido na ficha de frente: o amarelo tem 0,50 da largura da
  // cabeça = 5,5 u) → 6 × 3 × 4: frente #ffc828, topo #ffe070, fileira de baixo em V (quinas #8a5a20, ponta do gancho
  // no meio amarela)
  C("cabeca", [-3, 19.5, -10.5], [6, 3, 4], (f, x, y, z) => {
    const ax = Math.abs(x), j = Math.floor(22.5 - y);
    if (f === "up") return L("cbico", (z > -7.5 ? 0.6 : 0) + (ax > 2 ? 0.4 : 0));
    if (f === "down") return L("cbico", 2.6);
    // e26 (crítico 10: "cubo de manteiga" — a ficha tem o triângulo para baixo): V na face, 6 · 4 · 2 px #ffc828 de cima
    // para baixo; os pixels cortados na cor do rosto atrás (marrom)
    if (f === "north") { if (ax > 3 - j) return L("cmarrom", 1.4); return L("cbico", j === 0 && ax < 1 ? 0.5 : j === 2 ? 1.6 : 1); }
    const k = Math.floor(z + 10.5);   // lado: k 0 = a ponta
    if (j === 0) return L("cpataL", k === 0 ? 1 : 0);
    if (j === 1) return L("cpataL", 1);
    return L("cpataL", k === 0 ? 1 : k >= 2 ? 3 : 2);
  }, { nome: "bico", rot: R(-7.5, 0, 0), pivo: [0, 21, -6.5] });   // e23 (crítico 7): bico 15° para baixo, em gancho
  // e25 (crítico 9: "dentadura cinza"): 5 × 3 × 2 (y 16,5–19,5, colados debaixo do bico): branco|branco|fresta|branco|branco
  // e28 (crítico 11): dentes em z −9..−7
  C("cabeca", [-2.5, 16.5, -9], [5, 3, 2], (f, x, y, z) => {
    const i = Math.floor(x + 2.5);
    if (f === "north") return i === 2 ? L("cdente", 4) : L("cdente", y < 17.5 ? 1 : 0);
    if (f === "down") return L("cdente", 2);
    if (f === "east" || f === "west") return L("cdente", z < -8 ? 0 : 1);
    return L("cdente", 2);
  }, { nome: "dentes" });

  // ---- BARBELA na garganta (e17: de perfil, debaixo dos dentes, 0,5 u à frente do bigode) ----
  // e18 (crítico 5: de frente, pendurada debaixo dos dentes, lia LÍNGUA; na ficha ela só aparece de perfil): PLANO 0 × 4 × 3
  // em x 0, uma gota de 2 lóbulos — some de frente, lê de perfil e de 3/4
  // e19 (crítico 6: em z −9 ainda pendia debaixo da frente dos dentes = língua): z −8..−5 (frente 1 u à frente do rosto),
  // y 12,5–16,5, rampa clara dos lados (#ff6a58)
  // e23b (crítico 7: de perfil tem de mostrar ≥ 3 × 3 px vermelhos): 5 de altura, 2 lóbulos
  const BARB = ["XXX", "XXX", "XXX", "XX.", "XX."];   // y 16,5 → 11,5, k 0 = frente (z −8,5)
  // e25: sobe 1 u com os dentes (y 11,5–16,5) e a frente fica 1 u à frente do rosto (z −8)
  // e26 (crítico 10: o plano em x 0 virava FIO de 3/4): 2 planos 3 × 5 em V (±25° de guinada a partir da frente),
  // #e83a30 de frente e #ff6a58 de lado
  // e27 (e26 de frente: os 2 planos em V a ±25° mostravam 2 FIOS vermelhos pendurados debaixo dos dentes; a ficha de
  // frente não mostra barbela — os dentes a cobrem — e de perfil é uma gota pequena logo debaixo do bico): 2 planos
  // DE PERFIL (sem guinada) em x ±1, 3 × 4 (y 12,5–16,5, z −8..−5): de frente ficam de quina (somem), de perfil e de
  // 3/4 os dois juntos dão a gota de 2 lóbulos
  const BARB2 = ["XXX", "XXX", "XXX", "XX."];
  for (const s of [-1, 1])
    C("barbela", [s * 1, 12.5, -8], [0, 4, 3], (f, x, y, z) => {
      const k = Math.floor(z + 8), j = Math.floor(16.5 - y), Ln = BARB2[j];
      if (!Ln || Ln[k] !== "X") return null;
      const beira = j === 3 || !BARB2[j + 1] || BARB2[j + 1][k] !== "X";
      return L("cvermL", j === 0 ? 2 : beira ? 2 : 1);
    }, { nome: `barbela_${s < 0 ? "d" : "e"}` });

  // ---- CRISTA (e17, crítico 4: 3 lóbulos sólidos = "3 torres, coroa") → massa 3 × 4 × 5 ESCONDIDA + 1 plano de frente
  // 9 × 6 com 3 lóbulos encostados (o do meio 1 u mais alto, entalhe de 1 px) + 1 plano de perfil 10 × 6 com 4 lóbulos
  // descendo para a nuca. Os lados da massa levam o mesmo desenho do perfil.
  // e17c: o desenho com entalhe recortado lia "3 torres" (coroa); a ficha tem 3 lóbulos ENCOSTADOS, redondos, separados
  // pelo contorno → mapa de tons: luz no alto de cada lóbulo (0), corpo (1), beira (2), VINCO escuro entre os lóbulos (3)
  // e18 (crítico 5: base de 11 a parte mais larga = pirâmide/chapéu): BASE ESTREITA (y 24–25 só |x| ≤ 2,5, y 25–26
  // |x| ≤ 4,5), largura toda em y 26–27, quinas de fora tiradas e entalhe de 1 px em y 27–28 entre o lóbulo do meio
  // (5 de largura até y 29, sem as quinas de cima, até y 30) e os de lado
  // e19 (crítico 6: de frente "candelabro" — lóbulos de lado de 1 px; de perfil "ameia" + o plano de frente visto de
  // quina como um FIO): lóbulos de lado de 3 px em y 27–29 (2 px em cima), vinco de 1 px #781a20, meio 5 px até y 29 e
  // 3 px até y 30; perfil em 3 lóbulos (o da frente cobre a quina do plano de frente: coluna 0 cheia até y 30), lados
  // na rampa clara cvermL
  // e23 (crítico 7: a base estreita + a faixa #781a20 liam PESCOÇO de cruz): base de 9 px em y 24–26, lóbulos de lado
  // até y 28, o do meio até y 30; o vinco só como 1 px na beira de cima + um traço curvo de 2 px #b02c28 por dentro
  // e23b (a crista saiu caixa de chapéu: lados retos de y 24 a 28): os lóbulos de lado ABAULAM 1 px para fora em
  // y 26–27 e o meio tem luz em cima
  // e24 (crítico 8: de frente "pagode" — fileira clara na base = aba, riscos escuros verticais = colunas): 9 px, 3
  // lóbulos de 3 px (o do meio até y 30, os de lado até y 29, quina de cima cortada), vão em V de 1 px até y 27, base de
  // 7 px em y 24–25 alargando 1:1; sombra só em meia-lua de 1 px na base de cada lóbulo (2). Tons: 0 luz, 1 base, 2 sombra
  // e25 (crítico 9: "coroa vermelha"; a ficha amostrada na grade do modelo: 12 de largura × 7,5 de altura, o lóbulo do
  // MEIO estreito sobe 3 u acima dos de lado, que se abrem até a largura toda em y 26–27; a separação dos lóbulos é
  // linha por dentro, não recorte): 11 × 7, meio 3 → 5 px, lados com o alto redondo, entalhe de 1 px só no alto
  // e26 (crítico 10: "pirâmide em degraus", base 11 = largura da cabeça = chapéu): só alfa e pintura no plano de frente
  // — o do meio 3 px até y 30 e 1 px até y 31 (quinas de cima vazias), entalhe vazio de 1 px em |x| 2 de y 28 para cima,
  // lóbulos de lado de 3 px (|x| 2,5–5,5) com o alto redondo em y 29, base de 9 px (a cabeça aparece dos lados)
  // e27 (ficha de costas e de frente amostrada a 0,5 u: a crista tem 8,5–9 de largura em y 26–28, o lóbulo do meio
  // 3–4 de largura sobe a y 31, os de lado só até y 28,5–29, e a base AFINA onde encosta no alto redondo da cabeça —
  // nenhuma fileira de 11): 9 px no máximo (1 u da cabeça aparece de cada lado), base 7 → 5, meio 3 px até y 31,
  // entalhe vazio de 1 px em |x| 2 de y 28 para cima e vinco escuro de 1 px em y 27–28, lóbulos de lado 2 px no alto
  // e28 (crítico 11: lóbulos de lado só até y 29 com o vão até y 28 = coroa): 3 BOLAS ENCOSTADAS — entalhe vazio só em
  // y 29–30, risco #a02628 em y 28–29, quinas de fora do alto #a02628 (|x| 3,5–4,5 em y 29–30, |x| 0,5–1,5 em y 30–31)
  // e29 (crítico 12: em y 30 o modelo tinha 9,1 u e a ficha 3,9 — os lóbulos de fora subiam ao topo = AMEIA): coluna
  // |x| 3,5–4,5 até y 28, |x| 2,5–3,5 até y 29, entalhe |x| 1,5–2,5 até y 28, o meio igual (até y 31); as quinas
  // escuras viram vazio (o recorte arredonda, o tom escuro não); base y 24–25 em |x| ≤ 3,5
  const FRENTE = [".....0.....", "....111....", "..0.111.0..", ".112111211.", ".111111111.", ".211111112.", "..2222222.."];
  const CP = ["02........", "02..202...", "11231112..", "1113111302", "2113111311", "2222222222", "33333333.."];
  const TOM = { 0: 0, 1: 1, 2: 2, 3: 3 }, TOML = { 0: 0, 1: 1, 2: 2, 3: 3 };
  const lobo = (M, i, j, tm = TOM) => { const Ln = M[j]; if (!Ln || i < 0 || Ln[i] === undefined || Ln[i] === ".") return null; return tm[Ln[i]]; };
  // e18: a crista toda 2 u para a FRENTE (estava atrás demais)
  C("crista", [-1.5, 24, -5], [3, 3, 5], (f, x, y, z) => {
    if (f === "east" || f === "west") {
      const t = lobo(CP, Math.floor(z + 6), Math.floor(31 - y), TOML);
      return L("cvermL", t === null ? 1.4 : t);
    }
    if (f === "up") return L("cverm", 0.6);
    if (f === "down") return L("cverm", 3);
    return L("cverm", 1.2 + Math.max(0, 27 - y) * 0.4);
  }, { nome: "crista_massa" });
  C("crista", [-5.5, 24, -5.1], [11, 7, 0], (f, x, y) => {
    const t = lobo(FRENTE, Math.floor(x + 5.5), Math.floor(31 - y));
    return t === null ? null : L("cverm", t);
  }, { nome: "crista_frente" });
  C("crista", [0, 24, -6], [0, 7, 10], (f, x, y, z) => {
    const t = lobo(CP, Math.floor(z + 6), Math.floor(31 - y), TOML);
    return t === null ? null : L("cvermL", t);
  }, { nome: "crista_perfil" });
  return "cabeca ok";
};
