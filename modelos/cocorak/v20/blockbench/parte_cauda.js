// Cocórak — CAUDA (parte 5/6). v50 — dono: "só melhore a cauda dele e o modelo estará aprovado: deixe algo mais
// natural e harmônico com o resto do corpo, a cauda é a arma principal dele então tem que ser comprida e forte".
//
// Estudo da ficha (perfil, costas, rinha e o detalhe "CAUDA"): uma PLUMA grossa e cheia, quase da largura do corpo,
// que nasce baixa nas costas, sobe para trás e cuja ponta curva PARA A FRENTE na altura da crista; de costas, um ovo
// grande com faixas roxas largas que dão a volta; na rinha, comprida para trás. A v49 era 3 caixas + um disco de planos.
// Tentativas da v50: (a) corrente de 5 elos girados — forma certa, quinas nas dobras; (b) caixas retas em degrau —
// lia BAÚ de gavetas (historico/v50a, v50b). Final: corrente de 8 elos CURTOS seguindo uma curva suave (passo de giro
// pequeno → quase sem quina), seção em cruz (chanfro), 4 ossos para o balanço em onda.
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  // linha do centro (z, y) e espessura (w em x, h no perfil) nas juntas
  const P = [
    [10, 24, 20, 20],     // raiz, dentro das costas baixas
    [19, 27, 23, 23],
    [28, 31, 25, 25],
    [35, 37, 26, 26],     // o mais grosso
    [39.5, 43.5, 25, 25],
    [41.5, 50, 22, 22],
    [40.5, 55.5, 18, 18], // começa a curvar para a frente
    [35, 60, 13, 13],
    [28, 63, 8, 8],       // ponta, na altura da crista, apontando para a frente
  ];
  const OSSO = k => ["cauda", "cauda", "cauda2", "cauda2", "cauda3", "cauda3", "cauda4", "cauda4"][k];
  // 3 FAIXAS roxas largas definidas no MUNDO: cada uma é um corte transversal da curva (ponto Q + direção da curva u);
  // um texel de qualquer elo dentro do corte (± meia largura, com uma curvinha) é roxo — dão a volta inteira e não somem
  // atrás do elo vizinho
  const dir = (a, b) => { const dz = b[0] - a[0], dy = b[1] - a[1], n = Math.hypot(dz, dy); return [dz / n, dy / n]; };
  const meio = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
  // espaçadas por igual ao longo da curva (~17 u): na v50 c a 2ª e a 3ª ficavam a 9 u e se juntavam num "Y"
  const em = (k, t) => [P[k][0] + (P[k + 1][0] - P[k][0]) * t, P[k][1] + (P[k + 1][1] - P[k][1]) * t];
  const FX = [
    { q: em(1, 0.66), u: dir(P[1], P[2]) },
    { q: em(3, 0.55), u: dir(P[3], P[4]) },
    { q: em(5, 0.9), u: dir(P[5], P[6]) },
  ];
  const roxo = (X, Y, Z) => {            // X = x do mundo, (Z, Y) no perfil
    for (const { q, u } of FX) {
      const dz = Z - q[0], dy = Y - q[1], al = dz * u[0] + dy * u[1], tr = -dz * u[1] + dy * u[0];
      if (Math.abs(tr) > 17) continue;
      const curva = 1.4 * Math.cos(Math.PI * X / 28) + 0.9 * Math.sin(Math.PI * tr / 30);
      const d = Math.abs(al - curva);
      if (d < 2.8) return d > 1.9 ? 3 : 2;
    }
    return 0;
  };
  const dente = (u, Pd, A) => { const p = ((u / Pd) % 1 + 1) % 1; return A * (1 - Math.abs(2 * p - 1)); };
  let pai = "corpo", feito = new Set();
  for (let k = 0; k + 1 < P.length; k++) {
    const [z0, y0, w0, h0] = P[k], [z1, y1, w1, h1] = P[k + 1];
    const osso = OSSO(k);
    if (!feito.has(osso)) { G(osso, pai, [0, y0, z0]); pai = osso; feito.add(osso); }
    const dz = z1 - z0, dy = y1 - y0, dist = Math.hypot(dz, dy), th = Math.atan2(dy, dz) * 180 / Math.PI;
    const ultimo = k + 2 === P.length;
    // largura alternada (+0,8 nos elos pares, os das faixas): os lados de elos vizinhos ficavam no MESMO plano e um
    // apagava o outro (faixas sumindo, listras de z-fighting do lado de dentro da curva)
    const w = (w0 + w1) / 2 + (k % 2 === 0 ? 0.8 : 0), h = (h0 + h1) / 2 + (k % 2 === 0 ? 0.6 : 0), sob = Math.min(h0, h1) * 0.3;
    const L = dist + sob * (ultimo ? 1 : 2);
    const ux = dz / dist, uy = dy / dist, desl = ultimo ? -sob / 2 : 0;
    const cz = (z0 + z1) / 2 + ux * desl, cy = (y0 + y1) / 2 + uy * desl;
    const rot = [th, 0, 0], pivo = [0, cy, cz];   // sinal medido: eixo comprido do elo no mundo = (dz, dy) da curva
    const tg0 = k / (P.length - 1), tg1 = (k + 1) / (P.length - 1);
    const pinta = (LL, cw, ch) => (f, i, j, ww, hh) => {
      let zl, c, xl = 0, yl = 0;
      if (f === "east" || f === "west") { zl = (f === "east" ? ww - 1 - i : i) + 0.5; c = 1 - (j + 0.5) / hh; xl = (f === "east" ? -1 : 1) * cw / 2; yl = ch / 2 - (j + 0.5); }
      else if (f === "up" || f === "down") { zl = j + 0.5; c = (i + 0.5) / ww; xl = (i + 0.5) - cw / 2; yl = (f === "up" ? 1 : -1) * ch / 2; }
      else { zl = f === "north" ? 0 : LL; c = 1 - (j + 0.5) / hh; xl = (i + 0.5) - cw / 2; yl = ch / 2 - (j + 0.5); }
      // posição no mundo do texel (o elo é girado em x: eixo comprido u, perpendicular n)
      const zr = zl - LL / 2, Z = cz + zr * ux - yl * uy, Y = cy + zr * uy + yl * ux;
      const t = roxo(xl, Y, Z); if (t) return tom("kroxo", t);
      let v = 2.2 - 1.3 * (tg0 + (tg1 - tg0) * Math.min(1, Math.max(0, zl / LL)));
      if (f === "up") v -= 0.8; else if (f === "down") v += 0.8; else if (f === "north" || f === "south") v += 0.3;
      else v += (0.5 - c) * 0.9;
      return PC.sv("kouro", v, i, j);
    };
    const caixa = (nome, cw, ch, cl) => C(osso, [-cw / 2, cy - ch / 2, cz - cl / 2], [cw, ch, cl], pinta(cl, cw, ch), { nome, rot, pivo });
    // seção em cruz com chanfro de 3,5 u (v50 b: com 2 u, de trás em 3/4 os lados largos liam BARRIL)
    const ch = Math.min(3.5, w * 0.16);
    caixa(`cauda_elo_${k}`, w, h - 2 * ch, L);
    caixa(`cauda_elo_${k}_b`, w - 2 * ch, h, L - 0.6);
    // franja na borda de FORA da curva (lado −y local): pontas de pena de 4 u apontando para fora, sem contorno
    if (k >= 2 && k <= 6) {
      const fl = L - 1.5;
      C(osso, [0, cy - h / 2 - 4, cz - fl / 2], [0, 4.5, fl], (f, i, j, ww, hh) => {
        const zl = (ww - 1 - i) + 0.5, e = j + 0.5;   // e: 0 junto do elo → 4,5 na ponta
        if (e > 0.6 + dente(zl, 4.5, 3.9)) return null;
        return tom("kouro", e > 2.5 ? 1 : 2);
      }, { nome: `cauda_franja_${k}`, rot, pivo });
    }
    if (ultimo)   // pena-ponta: continua a curva para a frente e afina
      C(osso, [0, cy - 4, cz + L / 2 - 1.5], [0, 8, 8], (f, i, j, ww, hh) => {
        const zz = (ww - 1 - i) + 0.5, meia = 3.6 * Math.pow(Math.max(0, 1 - zz / 8.3), 0.75);
        if (Math.abs(j + 0.5 - hh / 2) > meia) return null;
        return tom("kouro", zz > 4 ? 0 : 1);
      }, { nome: "cauda_ponta_pena", rot, pivo });
  }
  return Cube.all.length;
};
"ok";
