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
  const GRANDE = ["...XXXXX...", ".XXXXXXXXX.", "VVVVVVVVVVX", "XXXXXXXXXX.", ".XXXXXXXX..", "...XXXX...."];
  const PEQ = ["..XXXX..", ".XXXXXX.", "VVVVVVVX", ".XXXXXX.", "...XX..."];
  const vazio = (M, i, j) => !M[j] || M[j][i] === undefined || M[j][i] === ".";
  const tinta = (M, i, j) => {
    if (vazio(M, i, j)) return null;
    const nerv = M.findIndex(r => r.includes("V"));
    if (M[j][i] === "V") return L("cfolha", vazio(M, i + 1, j) ? 2 : 3);
    if (j > nerv && vazio(M, i, j + 1)) return L("cfolha", 4);                      // contorno só embaixo
    if (vazio(M, i, j - 1) || vazio(M, i + 1, j)) return L("cfolha", 3);   // beira de cima e ponta: #b4a03a (a amêndoa recortada)
    return L("cfolha", j < nerv ? 0 : 1 + V.traco(i, j) * 0.4);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`ombro_${l}`, "corpo", [s * 6, 16.5, -0.5]);
    const folha = (nome, M, raiz, rumo) => {
      const n = M[0].length, h = M.length, [ax, ay, az] = raiz, osso = `folha_${l}_${nome}`;
      G(osso, `ombro_${l}`, raiz);
      C(osso, [s > 0 ? ax : ax - n, ay - h / 2, az], [n, h, 0], (f, x, y) =>
        tinta(M, Math.floor(Math.abs(x) - Math.abs(ax)), Math.floor(ay + h / 2 - y)),
        { nome: osso, rot: R(rumo[0], s * rumo[1], s * rumo[2]), pivo: raiz });
    };
    folha("grande", GRANDE, [s * 4, 15.5, -1.5], [45, 25, -20]);   // e25: debaixo do bigode (a ficha: as folhas saem de baixo dele)
    folha("pequena", PEQ, [s * 4, 15, 2], [45, -30, -20]);
  }
  return "ombros ok";
};
