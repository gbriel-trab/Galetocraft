// Faíscocó #015 v2 — CAPA e LANTERNA, do zero pela ficha. e3 (e2: caixas de 1 u liam placas e ombreira quadrada):
// a capa é PANO = planos recortados (lei 4) num cone que cai do pescoço: ombros em rampa de 30° (do pescoço |x| 1
// até |x| 6,2 em y 17,5), painel da frente 7 × 11 a 42,5° com a ESPIRAL em losango (aparece de frente e de perfil),
// painel de lado 6 × 9 atrás dele, costas 15 × 9 em trapézio (estreita no pescoço, |x| 7,5 embaixo), barra de baixo
// ondulada e beira 1 tom mais escura. Gola 6 × 2 × 6 em volta do pescoço segura a LANTERNA (y 11–19).
window.PARTE_capa = function () {
  const { G } = PC, { C, R } = V;
  G("gola", "peito", [0, 20, -3]);
  G("capa_e", "gola", [3, 20, -8]);
  G("capa_d", "gola", [-3, 20, -8]);
  G("capa_costas", "gola", [0, 21, 2]);
  G("lanterna", "gola", [0, 18.5, -11]);
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // e9 (crítico 2: de perfil o losango de 1 px saía pontilhado/xadrez): losango de 8 px com traço de 2 px em degraus
  // 2 × 1 (centro numa quina de pixel: dx, dy em meios), anel vermelho, miolo 2 × 2 e o gancho até a moldura
  // e18 (crítico 4, 3ª reprovação da espiral: sol, pontilhada, xadrez): GREGA QUADRADA 7 × 7 — moldura de 1 px
  // #ffd23a, 1 px vermelho, por dentro um gancho em C que entra até o miolo
  const GREGA = ["YYYYYYY", "Y.....Y", "Y.YYY.Y", "Y.YY..Y", "Y.YYY.Y", "Y.....Y", "YYYYYYY"];
  const espiral = (dx, dy) => {
    const i = Math.round(dx) + 3, j = Math.round(-dy) + 3;
    if (i < 0 || i > 6 || j < 0 || j > 6) return null;
    return GREGA[j][i] === "Y" ? "Y" : "R";
  };
  // pano: dobras verticais a cada 3 colunas (+0,4), escurece para baixo, barra ondulada e beira escura
  const pano = (forma, a, b, esp) => {
    const Ln = forma[b]; if (!Ln || Ln[a] !== "X") return null;
    if (esp) { const e = espiral(esp[0], esp[1]); if (e === "Y") return L("fouro", 1); if (e === "R") return L("fverm", 1.2); }
    const beira = !forma[b + 1] || forma[b + 1][a] !== "X";
    if (beira) return L("fverm", 2.8);
    // e8 (crítico e7: o #c42c30 dominava e virava vinho na sombra): base #dc3c3c, #c42c30 só nas dobras e na metade
    // de baixo, #f05a50 na fileira de cima
    if (b === 0 || !forma[b - 1] || forma[b - 1][a] !== "X") return L("fverm", 0);
    return L("fverm", 1 + (a % 3 === 1 ? 1 : 0) + (b >= forma.length / 2 ? 0.6 : 0));
  };
  C("gola", [-3, 18.5, -9.5], [6, 2, 6], (f, x, y, z) => L("fverm", (f === "up" ? 0.8 : f === "down" ? 2.6 : y < 19.5 ? 2.4 : 1.6) + ((Math.floor((x + 3) / 2) + Math.floor(z)) % 3 === 0 ? 1 : 0) + (f === "up" || f === "down" ? (z + 9.5) * 0.12 : 0)), { nome: "capa_gola" });
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // OMBRO em rampa (plano XZ 6 × 10)
    C(`capa_${l}`, [s < 0 ? -7 : 1, 20.5, -7.5], [6, 0, 10], (f, x, y, z) => L("fverm", 0.8 + (Math.abs(x) - 1) * 0.15 + (Math.floor(z) % 3 === 0 ? 0.4 : 0)),
      { nome: `capa_${l}_ombro`, rot: R(0, 0, -s * 30), pivo: [s * 1, 20.5, -2] });
    // FRENTE (plano YZ 7 × 11): o alto cai para trás (encontra o ombro), canto de baixo da frente arredondado
    // e9: painel 9 de largura (cabe o losango de 8), barra em DIAGONAL (a frente sobe a y 15 junto da lanterna, atrás
    // fica em y 9), aberto 20°
    // e18: a grega 7 × 7 inteira com 1 px de margem (k 1–7, b 2–8): o alto corta menos e a barra diagonal desce de
    // y 12 (frente) a y 9 (trás)
    // e23 (crítico 5: 2 placas retangulares com moldura = escudos): painel em TRIÂNGULO — topo de 4 px no ombro, alarga
    // até 9, a barra de baixo corta em diagonal até a ponta de fora (|x| ≈ 10, y 9); pano LISO (sem dobras) com contorno
    // #a01f28 de 1 px em volta; a borda de dentro (k 0) com o giro de 20° desce de |x| 2,5 (y 20) a ≈ 6 (y 10): o creme
    // do peito abre em ∧
    const FR = ["XXXX.....", "XXXXXXX..", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX",
      "XXXXXXXXX", "..XXXXXXX", ".....XXXX"];
    const liso = (a, b, esp) => {
      const Ln = FR[b]; if (!Ln || Ln[a] !== "X") return null;
      const e = espiral(esp[0], esp[1]); if (e === "Y") return L("fouro", 1);
      const fora = (aa, bb) => !FR[bb] || FR[bb][aa] !== "X";
      if (fora(a - 1, b) || fora(a + 1, b) || fora(a, b - 1) || fora(a, b + 1)) return L("fverm", 3);
      return L("fverm", b < 2 ? 0.5 : 1);
    };
    C(`capa_${l}`, [s * 2.5, 9, -8], [0, 11, 9], (f, x, y, z) => liso(Math.floor(z + 8), Math.floor(20 - y), [z + 3.5, y - 14.5]),
      { nome: `capa_${l}_frente`, rot: R(0, s * 42.5, s * 20), pivo: [s * 2.5, 20, -8] });
    // LADO (plano YZ 6 × 9), atrás da frente
    const LD = ["XXXXX...", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXX."];   // e18: 8 (crítico 4)
    C(`capa_${l}`, [s * 7.2, 8.5, -4], [0, 9, 8], (f, x, y, z) => pano(LD, Math.floor(z + 4), Math.floor(17.5 - y), null),
      { nome: `capa_${l}_lado`, rot: R(0, 0, s * 30), pivo: [s * 7.2, 17.5, -1] });   // e8: +10° (canto de baixo |x| 8,8 → 10,3, ficha de frente)
  }
  // COSTAS (plano XY 15 × 9) em trapézio, abrindo 15° para trás embaixo
  // e10 (crítico 3: de costas um tapete vermelho de y 4 a 21 escondia o crescente): a barra da capa fica em y ≥ 14, 3 bicos
  // e18 (crítico 4): a barra sobe a y 17,5 no meio (abre um ∩ que mostra a raiz do crescente), os lados descem em bico
  const CO = [".....XXXXX.....", "...XXXXXXXXX...", ".XXXXXXXXXXXXX.", "XXXXXX...XXXXXX", "XXXXX.....XXXXX",
    ".XXX.......XXX.", "..X.........X.."];
  C("capa_costas", [-7.5, 14, 2.2], [15, 7, 0], (f, x, y) => pano(CO, Math.floor(x + 7.5), Math.floor(21 - y), null),
    { nome: "capa_costas", rot: R(-15, 0, 0), pivo: [0, 21, 2.2] });
  // LANTERNA: vidro aceso 3 × 4 × 3 com base de madeira, tampa 3 × 1 × 3, argola 3 × 3
  const MAD = (f) => L("fmadeira", f === "up" ? 1 : f === "down" ? 3.4 : 2);
  C("lanterna", [-1.5, 15, -12.6], [3, 1, 3], MAD, { nome: "lanterna_tampa" });
  C("lanterna", [-1.5, 11, -12.6], [3, 4, 3], (f, x, y, z) => {
    if (f === "up" || f === "down") return L("fmadeira", 3);
    if (y < 12) return L("fmadeira", 2.6);
    const c = f === "north" || f === "south" ? Math.abs(x) : Math.abs(z + 11.1);
    if (c > 0.6) return L("vluz", y > 13 && y < 14 ? 2.6 : 3.4);
    return L("vluz", y > 13 && y < 14 ? 0 : 1.4);
  }, { nome: "lanterna_vidro", inflate: 0.02 });
  C("lanterna", [-1.5, 16, -11.1], [3, 3, 0], (f, x, y) => (Math.abs(x) < 0.6 && y > 17 && y < 18 ? null : L("fouro", 2.4)), { nome: "lanterna_argola", rot: R(0, 45, 0), pivo: [0, 17.5, -11.1] });   // e10: de perfil não vira vareta
  return "capa ok";
};
