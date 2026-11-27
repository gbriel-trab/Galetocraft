// Cocórion #005 v80 — PLUMAGEM (27/11, Etapa 7 do método do Cocórak v80). Carregar por ÚLTIMO (usa os ossos de todas
// as partes e K.CAB_DESLOC da cabeça).
// Regra (lições do Cocórak): poucos tufos grandes de base cheia, na cor da peça; NADA de placa solta por cima de bloco.
// Técnica do POMPOM: planos cruzados DENTRO do bloco, com a silhueta espetada um pouco maior que ele — o bloco esconde o
// miolo e só as PONTAS aparecem no contorno, de qualquer ângulo.
// - coxas: pontas embaixo (a ficha: beira serrilhada em y 16–17,5) e do lado de fora (|x| até ~9,8);
// - quadril (saia): pontas do lado de fora, do alto da coxa até a faixa;
// - tufos do cotovelo: pompom espetado para todos os lados (na ficha, o tufo branco eriçado);
// - bochechas: um leque por lado, PRESO no osso da cabeça, deitado 62° para trás, 3 tufos paralelos (receita aprovada
//   do Cocórak: "nunca brânquia de axolote").
window.PARTE_plumagem = () => {
  const { G, C, tom } = PC, K = window.K;
  const dentro = (u, v, pts) => {
    let k = false;
    for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
      const [xa, ya] = pts[a], [xb, yb] = pts[b];
      if ((ya > v) !== (yb > v) && u < (xb - xa) * (v - ya) / (yb - ya) + xa) k = !k;
    }
    return k;
  };
  // plano de penas: eixo "x" (plano de frente, u = x), "z" (plano de lado, u = z) ou "y" (plano deitado, u = x, v = z);
  // branco; 1 px lilás na beira de baixo de cada ponta; ponta mais clara
  const pluma = (osso, nome, de, tam, polys, eixo, opts = {}, rampa = "cbranco", base = 0.6) => C(osso, de, tam, (f, i, j, w, h) => {
    let u, v;
    if (eixo === "z") { u = de[2] + (w - 1 - i) + 0.5; v = de[1] + tam[1] - j - 0.5; }
    else if (eixo === "y") { u = de[0] + i + 0.5; v = de[2] + j + 0.5; }
    else { u = de[0] + i + 0.5; v = de[1] + tam[1] - j - 0.5; }
    for (const pts of polys) {
      if (!dentro(u, v, pts)) continue;
      if (eixo !== "y" && !dentro(u, v - 1, pts)) return tom(rampa, base + 1.4);
      return tom(rampa, base);
    }
    return null;
  }, { nome, ...opts });
  // triângulo de ponta: base (a, b) e ponta t
  const P = (a, b, t) => [a, b, t];

  // ---- COXAS ----
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", ox = (x) => s * x;
    // de frente (z 0,5): pontas embaixo (|x| 2,5 / 4,5 / 6,5 / 8,3 até y 15) e do lado de fora (até |x| 9,8)
    const FR = [
      [[ox(1.6), 17], [ox(8.4), 17], [ox(8.4), 23], [ox(1.6), 23]],
      // (2ª: 5 pontas de base 2,5 — fora do bloco sobrava só 1–2 px de cada, calombinho) → 2 embaixo + 1 do lado, base 3+
      P([ox(1.8), 17], [ox(5.2), 17], [ox(3.4), 13.2]),
      P([ox(4.8), 17], [ox(8.4), 17], [ox(7), 13.4]),
      P([ox(8.2), 17.2], [ox(8.2), 21.4], [ox(11.2), 17.8]),
    ];
    pluma(`coxa_${l}`, `coxa_pluma_frente_${l}`, [s > 0 ? 1 : -11, 13, 0.5], [10, 11, 0], FR, "x");
    // de lado (x ±5): pontas embaixo e atrás (até z 6,6)
    const LD = [
      [[-3.4, 17], [4.4, 17], [4.4, 23], [-3.4, 23]],
      P([-3.4, 17], [0.4, 17], [-1.4, 13.2]),
      P([0, 17], [4.2, 17], [2.4, 13.4]),
      P([4.2, 17.4], [4.2, 21.8], [7.8, 18.4]),
    ];
    pluma(`coxa_${l}`, `coxa_pluma_lado_${l}`, [s * 5, 13, -4], [0, 11, 12], LD, "z");
  }

  // ---- QUADRIL (saia): pontas do lado de fora, de frente e de costas (plano de frente em z 0,5, dentro do quadril)
  {
    const SA = [];
    for (const s of [-1, 1]) {
      const ox = (x) => s * x;
      SA.push([[ox(5), 21.5], [ox(7.4), 21.5], [ox(7.4), 25], [ox(5.4), 25], [ox(5.4), 27.6], [ox(4.4), 27.6], [ox(4.4), 21.5]]);
      SA.push(P([ox(7.4), 21.6], [ox(7.4), 24.4], [ox(9.8), 21.6]));
      SA.push(P([ox(5.4), 24.6], [ox(5.4), 27.4], [ox(8), 25]));
    }
    pluma("corpo", "saia_pluma", [-9.5, 21, 0.5], [19, 7, 0], SA, "x");
  }

  // ---- TUFOS DO COTOVELO (geometria em T: u = distância ao longo do braço, tufo em u 10–14, y 35–40, z −2,5..2,5)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", X0 = 5, ux = (u) => s * (X0 + u);
    // plano no (u, y), em z 0: estrela de pontas em volta do tufo
    const EST = [
      [[ux(10.4), 35.4], [ux(13.6), 35.4], [ux(13.6), 39.6], [ux(10.4), 39.6]],
      // (2ª: pontas de base 1,6–2,2 viravam calombinhos) → 2 para fora (cima do T), 2 para dentro, 1 para a ponta, base 3+
      P([ux(10.2), 39.4], [ux(13.6), 39.4], [ux(12.6), 43]),
      // (braço vivo, 27/11: com a pose nova o cotovelo fica junto do quadril e a ponta "para dentro" entrava nele — ela
      // ficava contra o corpo, sem efeito na silhueta: saiu)
      P([ux(13.4), 35.6], [ux(13.4), 39.4], [ux(16.8), 37.2]),
    ];
    const [a0, a1] = s > 0 ? [X0 + 9.5, X0 + 17] : [-(X0 + 17), -(X0 + 9.5)];
    pluma(`cotovelo_${l}`, `tufo_pluma_${l}`, [a0, 35.5, 0], [a1 - a0, 8, 0], EST, "x");
    // plano deitado (u = x, v = z) em y 37,5: pontas para a frente e para trás
    const EST2 = [
      [[ux(10.4), -2.2], [ux(13.6), -2.2], [ux(13.6), 2.2], [ux(10.4), 2.2]],
      P([ux(10.2), -2.2], [ux(13.6), -2.2], [ux(12.6), -5.6]),
      P([ux(10.2), 2.2], [ux(13.6), 2.2], [ux(12.6), 5.6]),
    ];
    pluma(`cotovelo_${l}`, `tufo_pluma2_${l}`, [a0, 37.5, -5.5], [a1 - a0, 0, 11], EST2, "y");
  }

  // ---- PENAS DA BOCHECHA (presas no osso da cabeça; coordenadas medidas + o deslocamento da cabeça)
  {
    const D = K.CAB_DESLOC || [0, 0, 0];
    // (u = para fora a partir da raiz ao longo do plano, v = y); 3 tufos penteados para trás e levemente para baixo
    // (detalhes, 27/11: 3 tufos com vão entre eles — de frente liam 3 TRACINHOS cinza soltos dos lados da cara e de costas
    // 3 barras, brânquia) → 1 tufo de base CHEIA com 2 pontas, a de baixo mais comprida (a bochecha eriçada da ficha)
    const TUF = [
      // (dono: "muito bochechudo") → tufo mais curto (pontas em 5,4 e 5,8, eram 6,2 e 7) e raiz recolhida com a bochecha
      [[0, 49.6], [0, 44.2], [3, 44.4], [5.8, 44.9], [3.6, 46.6], [5.4, 48.1], [3, 49]],
    ];
    const RAIZ = 3.2, ZR = -4.5, ABRE = 62;   // (raiz 4,6 com a bochecha ±5,5; 3,8 com ±4,5; agora ±3,5)
    for (const s of [-1, 1]) {
      const L = 8, de = [s > 0 ? RAIZ : -RAIZ - L, 43 + D[1], ZR + D[2]], tam = [L, 7.5, 0];
      C("cabeca", de, tam, (f, i, j, w, h) => {
        const x = de[0] + i + 0.5, y = de[1] + tam[1] - j - 0.5 - D[1], u = s > 0 ? x - RAIZ : -RAIZ - x;
        for (const pts of TUF) {
          if (!dentro(u, y, pts)) continue;
          if (!dentro(u, y - 1, pts) && u > 2.4) return tom("cbranco", 2);
          return tom("cbranco", 0);
        }
        return null;
      }, { nome: `penas_bochecha_${s > 0 ? "e" : "d"}`, rot: [0, -s * ABRE, 0], pivo: [s * RAIZ, 46 + D[1], ZR + D[2]] });
    }
  }
  return Cube.all.length;
};
"ok";
