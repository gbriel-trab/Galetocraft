// Castorocó #017 v2 — OMBROS FOLHOSOS (quadro de detalhe da ficha). e17 (crítico 4: 4 folhas por ombro de frente
// liam "capim nos ombros"; a ficha tem 2 por ombro em cada vista) → 2 FOLHAS por ombro, 1 plano cada, saindo da quina
// de cima da bola (|x| 6, y 18) debaixo do bigode:
// - a GRANDE 8 × 4 aponta para fora e para a FRENTE (40°) e desce 25°: de frente vai de |x| 6 a ≈ 11,5, y 18 → 14,5
//   (a ficha 3,5 → 11,5, y 15,5 → 14); de perfil a ponta chega a z ≈ −6,5;
// - a PEQUENA 6 × 3 aponta para fora e para TRÁS (40°): de costas vai a |x| ≈ 10, de perfil a ponta em z ≈ +5 (a ficha
//   +4,9);
// - cada folha é um plano DE PÉ girado 45° no rumo (e17b: tombada 45° no eixo comprido ela olhava para cima e de frente
//   lia fio): a 45° a face lê a 71 % de frente, de lado e de costas (o GeckoLib desenha os 2 lados).
// O giro é em 2 passos para ficar exato: o osso da folha gira o rumo (y) e o plano desce (z) dentro dele.
// Desenho de amêndoa recortada: metade de cima #c2c457, nervura #8c9232, metade de baixo #a9ad3e, contorno #5f6a22
// nas pontas e na beira de baixo.
window.PARTE_ombros = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // e18 (crítico 5: folhas menores que a ficha, caídas e oliva): grande 9 × 5, pequena 7 × 4, quase na horizontal
  // (queda 12°, pontas a |x| ≈ 12,5 como a ficha), raiz em y 16,5 (saem de baixo da ponta do bigode)
  // e19 (crítico 6: de frente os recortes em degrau liam capim serrilhado): LENTE lisa, alturas 1-3-5-5-5-(5-5)-3-1
  // e23 (crítico 7: de pé liam "capim nos ombros"): lentes 9 × 4 e 7 × 3 com nervura #a4a83c, DEITADAS
  // e24 (crítico 8: espigas limão saindo na horizontal; de perfil lâmina cruzando o pescoço): LENTES 9 × 5 e 7 × 4
  // e25 (crítico 9: "palha nos ombros", folhas pequenas e escuras): GRANDE 11 × 6 e PEQUENA 8 × 5, DEITADAS a 30° da
  // horizontal (o plano gira 60° no eixo comprido: a face olha para cima e para a frente) sobre o ombro da asa, a
  // grande para fora e para a FRENTE (25°), a pequena para fora e para TRÁS (30°), as duas caindo 20° até a ponta em
  // |x| ≈ 13 (a raiz fica escondida no lado da cabeça). Amêndoa: metade de cima #f0e47a, de baixo #e4d65a, nervura
  // #b4a03a, contorno #7a6c24 SÓ na beira de baixo (a ficha); nada abaixo de #a09838 no resto.
  // e29 (crítico 12: "palha" — #e4d65a; a ficha #9d8b30): a grande com a face para frente-fora (30° de giro), 60° do
  // chão, ponta caindo 20°, assentada no ombro em y 17–18 de |x| 5,5 a ≈ 13,5 (10 × 6); a pequena igual, para trás
  // v3r (crítico 15: listras diagonais = ESPIGA de milho; espetadas a 45° no 3/4): oval pontudo liso (larguras
  // 1-3-5-5-5-5-3-1), oliva com a borda 1 tom mais clara e UMA nervura no meio; a grande 8 × 5, a pequena 6 × 3
  const GRANDE = ["..XXXX..", ".XXXXXX.", "VVVVVVVX", ".XXXXXX.", "..XXXX.."];
  const PEQ = [".XXXX.", "VVVVVX", ".XXXX."];
  const vazio = (M, i, j) => !M[j] || M[j][i] === undefined || M[j][i] === ".";
  const tinta = (M, i, j) => {
    if (vazio(M, i, j)) return null;
    const nerv = M.findIndex(r => r.includes("V"));
    if (M[j][i] === "V") return L("cfolha", 3);                                      // a nervura
    const borda = vazio(M, i, j - 1) || vazio(M, i, j + 1) || vazio(M, i + 1, j) || vazio(M, i - 1, j);
    return L("cfolha", (j < nerv ? 1 : 2) - (borda ? 1 : 0));   // liso: metade de cima 1, de baixo 2, borda 1 tom mais clara
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`ombro_${l}`, "corpo", [s * 6, 18, -0.5]);
    const folha = (nome, M, raiz, rumo) => {
      const n = M[0].length, h = M.length, [ax, ay, az] = raiz, osso = `folha_${l}_${nome}`;
      G(osso, `ombro_${l}`, raiz);
      C(osso, [s > 0 ? ax : ax - n, ay - h / 2, az], [n, h, 0], (f, x, y) =>
        tinta(M, Math.floor(Math.abs(x) - Math.abs(ax)), Math.floor(ay + h / 2 - y)),
        { nome: osso, rot: R(rumo[0], s * rumo[1], s * rumo[2]), pivo: raiz });
    };
    // v3r (crítico 15): deitada no alto do ombro, ~20° abaixo da horizontal, apontando para fora (não pendurada sob o bico)
    folha("grande", GRANDE, [s * 5.5, 18.5, -6], [15, 20, -25]);   // v3s: deitada a 45° sumia (palha); quase de pé, 15° para cima   // v3k: na FRENTE do ombro (z −6,5; atrás sumia no corpo largo)   // v3j: a grande de frente, a pequena de lado   // v3i: em pé a 45° (de 30° de queda lia palha)   // v3h: pousa no ombro novo (y 17)   // v3d (crítico 14): 50° no eixo vertical, ≥ 3 u de face de perfil
    // v3l: 1 folha por lado (a pequena empilhava)
    // v3p (a ficha de frente, de perfil e no 3/4: 2 folhas por ombro, a grande para a frente e a pequena para TRÁS): a
    // pequena volta, separada da grande (raiz 4 u atrás, rumo −40°), sem cobrir nada
    folha("pequena", PEQ, [s * 6, 18.5, -2], [15, -40, -25]);
  }
  return "ombros ok";
};
