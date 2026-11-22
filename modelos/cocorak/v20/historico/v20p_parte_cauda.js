// Cocórak v20 — CAUDA (parte 5/6). Ficha: penacho ENORME que nasce baixo nas costas, sobe até a altura da crista e
// dobra para a frente no alto; dourado com 3 faixas roxas (de trás, o "ovo listrado" da vista de costas é a cauda).
// Corrente de 3 ossos (cauda ▸ cauda2 ▸ cauda3), pivô na base de cada elo, para o balanço do idle:
//   base 16 × 16 × 14 (y 15–31) ▸ meio 20 × 22 × 20 (y 26–48, o bojo) ▸ alto 16 × 12 × 18 (y 46–58) + ponta 12 × 6 × 12
//   (y 56–62) dobrando para a frente. As pontas das penas entram na pintura (esboço: só as massas e as faixas).
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  // faixas roxas em y do mundo (antes dos giros) — 3 faixas de 4 u, como na ficha
  const FAIXAS = [[24, 28], [38, 42], [52, 56]];
  // pintura: penas em fileiras (volume da cauda inteira, y 15 a 64) + faixas roxas em DIAGONAL (y + 0,5·(z − 20)) com
  // borda dura (a linha de cima e a de baixo de cada faixa 1 tom mais escuras)
  const naFaixa = (y, z) => { const yd = y + 0.5 * (z - 20); return FAIXAS.some(([a, b]) => yd >= a && yd < b); };
  const massa = (de, tam, base = 2) => K.penas("kouro", de, tam, { y0: 15, y1: 64, base: base - 0.3, amp: 1.2,
    extra: (f, x, y, z) => {
      if (f === "up" || f === "down") return null;
      if (!naFaixa(y, z)) return null;
      const borda = !naFaixa(y + 1, z) || !naFaixa(y - 1, z);
      return tom("kroxo", borda ? 3 : (f === "south" ? 2 : 2));
    } });
  const q = v => Math.max(0, Math.min(4, Math.round(v)));
  const M = (osso, de, tam, o = {}) => C(osso, de, tam, massa(de, tam, o.base ?? 2), o);
  // 2ª montagem: a 1ª (3 caixas de 13 de fundo, giradas) lia PILHA DE CAIXOTES de lado e a franja em arco ficava
  // solta. A ficha de perfil é uma GOTA: estreita na base, funda no meio (~20), ponta dobrando para a frente no alto.
  // v20 g — comparação de perfil (IoU 0,64): a cauda era PEQUENA. Na ficha o penacho é do tamanho do corpo: sobe até
  // a altura da crista e a ponta dobra para a frente POR CIMA DAS COSTAS.
  G("cauda", "corpo", K.PIV.cauda);
  M("cauda", [-9, 15, 10], [18, 16, 20], { nome: "cauda_base" });
  G("cauda2", "cauda", [0, 28, 22]);
  M("cauda2", [-11, 26, 14], [22, 24, 26], { nome: "cauda_meio" });
  G("cauda3", "cauda2", [0, 49, 22]);
  M("cauda3", [-9, 48, 6], [18, 12, 26], { nome: "cauda_alto", base: 1 });
  M("cauda3", [-7, 58, 2], [14, 6, 18], { nome: "cauda_ponta", base: 1 });
  // franja de penas de LADO (plano x = 0) em cada bloco: o contorno do penacho em pontas, 3 u além da caixa atrás e
  // em cima (de trás e de frente fica de quina: não aparece)
  const franja = (de, tam) => (f, i, j, w, h) => {
    const z = de[2] + (w - 1 - i) + 0.5, y = de[1] + h - j - 0.5;     // z de trás, y do mundo
    const dz = z - (de[2] + tam[2]), dy = y - (de[1] + tam[1]);       // >0 = além da caixa (atrás / em cima)
    const fora = Math.max(dz, dy);
    if (fora <= 0) return tom("kouro", 2);
    const dente = Math.abs((((dz > dy ? y : z) % 5) + 5) % 5 - 2.5) / 2.5;   // 0 no bico da pena
    if (fora > 3 * (1 - dente)) return null;
    return tom("kouro", dente < 0.4 ? 1 : 3);
  };
  for (const [osso, de, tam] of [["cauda2", [0, 26, 14], [0, 24, 26]], ["cauda3", [0, 48, 6], [0, 12, 26]]])
    C(osso, [0, de[1], de[2]], [0, tam[1] + 3, tam[2] + 3], franja(de, tam), { nome: `${osso}_franja` });
  return Cube.all.length;
};
"ok";
