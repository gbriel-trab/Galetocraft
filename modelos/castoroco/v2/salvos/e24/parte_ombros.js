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
  const GRANDE = ["..XXXXX..", ".XXXXXXX.", "VVVVVVVVX", ".XXXXXXX.", "..XXXXX.."];
  const PEQ = [".XXXX..", "VVVVVVX", ".XXXXX.", "..XXX.."];
  const tinta = (M, i, j) => {
    const Ln = M[j]; if (!Ln || i < 0 || Ln[i] === undefined || Ln[i] === ".") return null;
    const nerv = M.findIndex(r => r.includes("V"));
    const fim = i === 0 || Ln[i + 1] === undefined || Ln[i + 1] === "." || Ln[i - 1] === ".";
    const borda = fim || !M[j - 1] || M[j - 1][i] === "." || M[j - 1][i] === undefined || !M[j + 1] || M[j + 1][i] === "." || M[j + 1][i] === undefined;
    if (Ln[i] === "V") return L("cfolha", borda && i > 0 ? 4 : 3);
    if (borda) return L("cfolha", 4);
    return L("cfolha", j < nerv ? 0 : 1.4);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`ombro_${l}`, "corpo", [s * 6, 16.5, -0.5]);
    const folha = (nome, M, raiz, rumo) => {
      const n = M[0].length, h = M.length, [ax, ay, az] = raiz, osso = `folha_${l}_${nome}`;
      // e24 (crítico 8): a face olha para FORA, para CIMA e para a FRENTE por igual (a pequena: para trás) — aparece a
      // ~0,6 de frente, de perfil e de cima, como nas 3 vistas da ficha (ângulos resolvidos por conta, passo 2,5°)
      G(osso, `ombro_${l}`, raiz);
      C(osso, [s > 0 ? ax : ax - n, ay - h / 2, az], [n, h, 0], (f, x, y) =>
        tinta(M, Math.floor(Math.abs(x) - Math.abs(ax)), Math.floor(ay + h / 2 - y)),
        { nome: osso, rot: R(rumo[0], s * rumo[1], s * rumo[2]), pivo: raiz });
    };
    folha("grande", GRANDE, [s * 4.5, 19, -3], [-130, -25, -25]);   // ponta em |x| 11,9, y 15,6; frente da raiz z −4,7   // e23b: 1 u mais alta e 1 u para trás (de perfil tampava a barbela)   // e23 (crítico 7): raiz z −3, guinada 40°, ponta caindo 20°   // e17c: raiz na quina do ombro, debaixo da bochecha (de perfil a ficha: z +1,5 → −2,3, y 16,5 → 13)
    folha("pequena", PEQ, [s * 4.5, 17.5, 3.5], [-50, 25, -25]);
  }
  return "ombros ok";
};
