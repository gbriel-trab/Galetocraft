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
  const espiral = (dx, dy) => {
    const d = Math.abs(dx) + Math.abs(dy);
    if (d > 4.01) return null;
    if (d >= 2.99) return "Y";
    if (d < 1.01) return "Y";
    return "R";   // e10 (crítico 3): moldura 2 px, anel vermelho 1 px, miolo amarelo; sem o gancho de 1 px (xadrez no 3/4)
  };
  // pano: dobras verticais a cada 3 colunas (+0,4), escurece para baixo, barra ondulada e beira escura
  const pano = (forma, a, b, esp) => {
    const Ln = forma[b]; if (!Ln || Ln[a] !== "X") return null;
    if (esp) { const e = espiral(esp[0], esp[1]); if (e === "Y") return L("fouro", esp[1] > 1 ? 1 : 1.6); if (e === "R") return L("fverm", 1.2); }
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
    const FR = ["XX.......", "XXXX.....", "XXXXXX...", "XXXXXXXX.", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX", "XXXXXXXXX"]
      .map((Ln, b) => [...Ln].map((c, k) => (20 - b - 0.5 < 9 + Math.max(0, 8 - k) * 0.75 ? "." : c)).join(""));
    C(`capa_${l}`, [s * 2.5, 9, -8], [0, 11, 9], (f, x, y, z) => pano(FR, Math.floor(z + 8), Math.floor(20 - y), [z + 3.5, y - 14.5]),
      { nome: `capa_${l}_frente`, rot: R(0, s * 42.5, s * 20), pivo: [s * 2.5, 20, -8] });
    // LADO (plano YZ 6 × 9), atrás da frente
    const LD = ["XXXX..", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXXX", "XXXXX."];
    C(`capa_${l}`, [s * 7.2, 8.5, -4], [0, 9, 6], (f, x, y, z) => pano(LD, Math.floor(z + 4), Math.floor(17.5 - y), null),
      { nome: `capa_${l}_lado`, rot: R(0, 0, s * 30), pivo: [s * 7.2, 17.5, -1] });   // e8: +10° (canto de baixo |x| 8,8 → 10,3, ficha de frente)
  }
  // COSTAS (plano XY 15 × 9) em trapézio, abrindo 15° para trás embaixo
  // e10 (crítico 3: de costas um tapete vermelho de y 4 a 21 escondia o crescente): a barra da capa fica em y ≥ 14, 3 bicos
  const CO = [".....XXXXX.....", "...XXXXXXXXX...", ".XXXXXXXXXXXXX.", "XXXXXXXXXXXXXXX", "XXXXXXXXXXXXXXX",
    ".XXX..XXX..XXX.", "..X....X....X.."];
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
