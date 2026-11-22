// Cocórak — CAUDA (parte 5/6). v50 — dono: "só melhore a cauda dele e o modelo estará aprovado: deixe algo mais
// natural e harmônico com o resto do corpo, a cauda é a arma principal dele então tem que ser comprida e forte".
//
// Estudo da ficha (perfil, costas, rinha e o detalhe "CAUDA"): uma PLUMA grossa e cheia, quase da largura do corpo,
// que nasce baixa nas costas, sobe para trás e cuja ponta curva PARA A FRENTE na altura da crista; de costas, um oval
// grande com faixas roxas largas que dão a volta; na rinha, comprida para trás. A v49 era 3 caixas + um disco de
// planos (lia pilha de caixas com um leque colado).
//
// Agora: uma CORRENTE de 5 elos grossos seguindo uma curva contínua (z, y) da raiz (dentro do corpo) até a ponta, cada
// elo num osso próprio (o idle balança em onda). Os 3 elos maiores têm a seção em cruz (2 caixas: chanfro, como o
// corpo). Pintura limpa (zonas + degradê, estudo 2), 3 faixas roxas largas que dão a volta em cada elo marcado, franja
// de pontas de pena na borda de FORA da curva e uma pena-ponta no fim.
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  // linha do centro (z, y) e espessura (w em x, h no perfil) em cada junta
  const P = [
    [10, 24, 20, 20],     // raiz, dentro do corpo (costas baixas)
    [23, 29, 24, 24],
    [35, 38, 26, 26],     // o mais grosso
    [40, 49, 22, 22],
    [37, 58, 16, 16],     // começa a curvar para a frente
    [29, 64, 9, 8],       // ponta, na altura da crista, apontando para a frente
  ];
  const BANDA = { 1: 0.5, 2: 0.78, 4: 0.3 };   // elo → posição da faixa roxa ao longo do elo (0–1)
  let pai = "corpo";
  for (let k = 0; k + 1 < P.length; k++) {
    const [z0, y0, w0, h0] = P[k], [z1, y1, w1, h1] = P[k + 1];
    const osso = k ? `cauda${k + 1}` : "cauda";
    G(osso, pai, [0, y0, z0]); pai = osso;
    const dz = z1 - z0, dy = y1 - y0, dist = Math.hypot(dz, dy), th = Math.atan2(dy, dz) * 180 / Math.PI;
    const ultimo = k + 2 === P.length;
    const w = (w0 + w1) / 2, h = (h0 + h1) / 2, sob = Math.min(h0, h1) * 0.42;   // sobreposição nas juntas
    const L = dist + sob * (ultimo ? 1 : 2);
    const ux = dz / dist, uy = dy / dist, desl = ultimo ? -sob / 2 : 0;
    const cz = (z0 + z1) / 2 + ux * desl, cy = (y0 + y1) / 2 + uy * desl;
    const rot = [th, 0, 0], pivo = [0, cy, cz];   // sinal medido: eixo comprido do elo no mundo = (dz, dy) da curva
    // pintor do elo: degradê da raiz (dourado mais fundo) à ponta (claro); luz fraca por face; faixa roxa que dá a volta
    const pinta = (LL) => (f, i, j, ww, hh) => {
      let zl, c;
      if (f === "east" || f === "west") { zl = (f === "east" ? ww - 1 - i : i) + 0.5; c = 1 - (j + 0.5) / hh; }
      else if (f === "up" || f === "down") { zl = j + 0.5; c = (i + 0.5) / ww; }
      else { zl = f === "north" ? 0 : LL; c = 1 - (j + 0.5) / hh; }
      const tg = (k + Math.min(1, zl / LL)) / (P.length - 1);
      if (BANDA[k] !== undefined && f !== "north" && f !== "south") {
        const zc = BANDA[k] * LL + 1.8 * Math.sin(Math.PI * (c - 0.5)), dd = Math.abs(zl - zc);
        if (dd < 2.7) return tom("kroxo", dd > 1.8 ? 3 : 2);
      }
      let v = 2.2 - 1.3 * tg;
      if (f === "up") v -= 0.8; else if (f === "down") v += 0.8; else if (f === "north" || f === "south") v += 0.3;
      else v += (0.5 - c) * 0.9;
      return PC.sv("kouro", v, i, j);
    };
    const caixa = (nome, cw, ch, cl) => C(osso, [-cw / 2, cy - ch / 2, cz - cl / 2], [cw, ch, cl], pinta(cl), { nome, rot, pivo });
    if (w > 15) {                                   // seção em cruz: 2 caixas (chanfro de 2 u nas quinas)
      caixa(`cauda_elo_${k}`, w, h - 4, L);
      caixa(`cauda_elo_${k}_b`, w - 4, h, L - 0.6);
    } else caixa(`cauda_elo_${k}`, w, h, L);
    // franja na borda de FORA da curva (lado −y local): pontas de pena de 4 u, sem contorno
    if (k >= 1 && k <= 3) {
      const fl = L - 2;
      C(osso, [0, cy - h / 2 - 4, cz - fl / 2], [0, 4.5, fl], (f, i, j, ww, hh) => {
        const zl = (ww - 1 - i) + 0.5, e = j + 0.5 - 0.5, p = ((zl / 5) % 1 + 1) % 1, dente = 1 - Math.abs(2 * p - 1);
        if (hh - e > 0.5 && (hh - 0.5 - e) > 4 * dente + 0.6) return null;
        return tom("kouro", j < 1 ? 2 : 1);
      }, { nome: `cauda_franja_${k}`, rot, pivo });
    }
    // pena-ponta no fim (aponta para a frente, como a ponta da ficha)
    if (ultimo) {
      C(osso, [0, cy - 4, cz + L / 2 - 1], [0, 8, 8], (f, i, j, ww, hh) => {
        const zz = (ww - 1 - i) + 0.5, meia = 3.8 * Math.pow(Math.max(0, 1 - zz / 8.2), 0.8);
        if (Math.abs(j + 0.5 - hh / 2) > meia) return null;
        return tom("kouro", zz > 4 ? 0 : 1);
      }, { nome: "cauda_ponta_pena", rot, pivo });
    }
  }
  return Cube.all.length;
};
"ok";
