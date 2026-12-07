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
  // pano liso: contorno de 1 px #a01f28 em toda beira, fileira de cima 1 tom mais clara
  const liso = (M, a, b) => {
    const Ln = M[b]; if (!Ln || Ln[a] !== "X") return null;
    const fora = (aa, bb) => !M[bb] || M[bb][aa] !== "X";
    if (fora(a, b - 1) || fora(a + 1, b) || fora(a, b + 1) || fora(a - 1, b)) return L("fverm", 3);
    return L("fverm", (b < 2 ? 0.5 : 1) + b * 0.08);
  };
  // e26: gola 1 u mais baixa (crítico 8: 1 u de creme entre a barbela e a capa)
  C("gola", [-3, 17.5, -9.5], [6, 2, 6], (f, x, y, z) => L("fverm", (f === "up" ? 0.8 : f === "down" ? 2.6 : y < 18.5 ? 2.4 : 1.6) + ((Math.floor((x + 3) / 2) + Math.floor(z)) % 3 === 0 ? 1 : 0) + (f === "up" || f === "down" ? (z + 9.5) * 0.12 : 0)), { nome: "capa_gola" });
  // e27 (crítico 9, item 5: de frente o fecho 3 × 6 virava FAIXA e as 2 gregas da ficha sumiam): a ABA DA FRENTE é um
  // triângulo 6 × 7 pendurado no pescoço — beira de dentro em |x| 2 (y 19 → 12), beira de baixo em y 12 até a ponta
  // em |x| 8, hipotenusa do pescoço à ponta — com a espiral quadrada 4 × 4 ouro em |x| 3–7, y 12–16 (a ficha de frente)
  const ABAF = ["XX....", "XXX...", "XXXX..", "XXXXX.", "XXXXXX", "XXXXXX", "XXXXXX"];   // y 19 → 12, i = |x| − 2
  const ESP = ["YYYY", "Y..Y", "Y.YY", "Y..."];   // espiral quadrada, j 3–6, i 1–4
  // e26 (crítico 8, item 5: a aba lia retângulo de lado; a ficha de PERFIL é um LOSANGO com a grega em losango —
  // ponta de cima no ombro, de baixo em y ≈ 10, da frente na lanterna e de trás junto da cauda; de 3/4 a aba cai em
  // ponta para baixo e para trás). A ABA é um QUADRADO 9 × 9 girado 45° no próprio plano (pixel quadrado e grega de
  // traço reto, sem a diagonal pontilhada dos críticos 2–4), num osso com guinada 70° e inclinação 32,5° (o alto entra
  // para o pescoço, a ponta de baixo sai): conta feita contra a ficha de frente e de perfil (aba_fit.py) — topo
  // (|x| 3,3, y 20,6, z −3), baixo (|x| 9,8, y 9,9, z −5,3), frente (|x| 4,4, y 15,2, z −10,1, encosta no fecho),
  // trás (|x| 8,7, y 15,2, z 1,9). Substitui a aba de 50° e o painel de lado.
  const GR5 = ["YYYYY", "Y...Y", "Y.Y.Y", "Y...Y", "YYYYY"];   // grega em anéis (vira losango concêntrico, como a ficha)
  const aba = (s) => (f, x, y) => {
    const i = Math.floor(s > 0 ? x - (s * 6.55 - 4.5) : (s * 6.55 + 4.5) - x), j = Math.floor(15.25 + 4.5 - y);
    if (i < 0 || i > 8 || j < 0 || j > 8) return null;
    if (i === 0 || i === 8 || j === 0 || j === 8) return L("fverm", 3);
    const gi = i - 2, gj = j - 2;
    if (gi >= 0 && gi < 5 && gj >= 0 && gj < 5 && GR5[gj][gi] === "Y") return L("fouro", f === "north" ? 1 : 1.8);
    // luz do alto (o canto i 8, j 0 é a ponta de cima) para a ponta de baixo (i 0, j 8)
    return L("fverm", 0.5 + (j - i + 8) / 16 * 1.1 + (f === "north" ? 0 : 0.8));
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    C(`capa_${l}`, [s < 0 ? -7 : 1, 20.5, -7.5], [6, 0, 10], (f, x, y, z) => L("fverm", 0.8 + (Math.abs(x) - 1) * 0.15 + (Math.floor(z) % 3 === 0 ? 0.4 : 0)),
      { nome: `capa_${l}_ombro`, rot: R(0, 0, -s * 30), pivo: [s * 1, 20.5, -2] });
    C(`capa_${l}`, [s > 0 ? 2 : -8, 12, -10.3], [6, 7, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 2), j = Math.floor(19 - y), e = ESP[j - 3];
      if (ABAF[j] && ABAF[j][i] === "X" && e && e[i - 1] === "Y") return L("fouro", f === "north" ? 1 : 1.8);
      return liso(ABAF, i, j);
    }, { nome: `capa_${l}_fecho` });
    G(`capa_${l}_aba`, `capa_${l}`, [s * 6.55, 15.25, -4.1], R(32.5, -s * 70, 0));
    C(`capa_${l}_aba`, [s * 6.55 - 4.5, 10.75, -4.1], [9, 9, 0], aba(s),
      { nome: `capa_${l}_losango`, rot: R(0, 0, s * 45), pivo: [s * 6.55, 15.25, -4.1] });
  }
  // COSTAS (crítico 8, item 4: o painel estreito lia SUSPENSÓRIO/avental; a ficha de costas, amostrada a 1 u: sino
  // vermelho da nuca, |x| ≤ 3 em y 21–22, abrindo 1 u por fileira até ±6,5 em y 17–18, e o arco amarelo da cauda
  // cobrindo a barra): plano 13 × 7 que desce da nuca (y 22, z −0,5, atrás da nuca escura) tombado 30° para trás sobre
  // o lombo (barra em y ≈ 16, z 3)
  const CO = ["...XXXXXXX...", "..XXXXXXXXX..", ".XXXXXXXXXXX.", "XXXXXXXXXXXXX", "XXXXXXXXXXXXX", "XXXXXXXXXXXXX",
    "XXXXXXXXXXXXX"];
  C("capa_costas", [-6.5, 15, -0.5], [13, 7, 0], (f, x, y) => liso(CO, Math.floor(x + 6.5), Math.floor(22 - y)),
    { nome: "capa_costas", rot: R(-30, 0, 0), pivo: [0, 22, -0.5] });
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
