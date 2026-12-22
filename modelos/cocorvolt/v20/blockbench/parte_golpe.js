// Cocórvolt #006 v20 — GOLPE: a eletricidade do ataque (pedido do dono, 05/12/2026, depois do "Aprovado": "Quero o
// efeito de eletricidade saindo do golpe dele").
// A ficha (EM RINHA) desenha a eletricidade como um raio ciano de miolo branco, todo em zigue-zague: sai da ponta da
// asa ERGUIDA, passa por cima do chapéu e desce até a ponta da asa ESTICADA, onde abre em 3–4 pontas. O golpe faz isso
// e depois DESCARREGA: da ponta da asa esticada um raio vai para a frente, onde fica o adversário.
// Tudo em planos no osso "golpe" (filho da raiz), escondido (escala 0) em todas as animações menos no ataque. As
// pontas foram medidas na pose da briga (anim_esboco.py), no mundo (+3,4 em y: a briga desce a raiz 3,4 u):
// asa erguida em (−21, 55,5, ~6); asa esticada em (44, 32, ~8,5). Cada raio tem 2 desenhos (A e B) que se alternam a
// cada 0,05 s no ataque (o raio "vivo"). Cores só da rampa vluz (o olho e a aba): todas entram na glowmask.
// Traço: miolo branco de ~2 tx e borda vluz 2 (≈ 3 tx = 2,4 px do jogo, o mínimo da lei 6); galhos e pontas em
// vluz 1 com borda vluz 3.
window.PARTE_golpe = function () {
  const { G } = PC, { C } = V;
  // ---- desenho do raio (sementes fixas: o mesmo desenho a cada RECARREGAR) ----
  const rnd = (s) => () => { s = (s + 0x6d2b79f5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  // pontos de passagem → zigue-zague: a cada ~passo u o ponto sai para um lado e para o outro da linha
  // (1ª versão, gp1: lances iguais de 4,5 u e desvio de 1,6 liam MACARRÃO ondulado; a ficha tem lances longos e
  // quebras secas) lances de 0,6 a 1,4 × o passo; o desvio alterna de lado, às vezes dobrado (a quebra)
  const zigue = (pts, passo, amp, r) => {
    const out = [pts[0]]; let lado = r() < 0.5 ? 1 : -1;
    for (let k = 0; k < pts.length - 1; k++) {
      const [ax, ay] = pts[k], [bx, by] = pts[k + 1], L = Math.hypot(bx - ax, by - ay);
      const nx = -(by - ay) / L, ny = (bx - ax) / L;
      let t = 0;
      while (true) {
        t += (passo * (0.6 + 0.8 * r())) / L;
        if (t >= 1 - (0.35 * passo) / L) break;
        const a = lado * amp * (r() < 0.25 ? 1.8 : 0.6 + 0.6 * r());
        out.push([ax + (bx - ax) * t + nx * a, ay + (by - ay) * t + ny * a]); lado = -lado;
      }
      out.push([bx, by]);
    }
    return out;
  };
  const dSeg = (px, py, [ax, ay], [bx, by]) => {
    const vx = bx - ax, vy = by - ay, L2 = vx * vx + vy * vy;
    const t = L2 ? Math.max(0, Math.min(1, ((px - ax) * vx + (py - ay) * vy) / L2)) : 0;
    return Math.hypot(px - ax - t * vx, py - ay - t * vy);
  };
  const dPoli = (px, py, poli) => { let d = 1e9; for (let k = 0; k < poli.length - 1; k++) d = Math.min(d, dSeg(px, py, poli[k], poli[k + 1])); return d; };
  // galho: nasce no ponto k do tronco, na direção (dx, dy), com comprimento L, em 2 lances tortos
  const galho = (tronco, k, dx, dy, L, r) => {
    const [x0, y0] = tronco[Math.min(k, tronco.length - 1)], n = Math.hypot(dx, dy);
    return zigue([[x0, y0], [x0 + (dx / n) * L, y0 + (dy / n) * L]], L / 2, 1.2, r);
  };
  // texel → tom: miolo branco e borda clara no tronco; galhos mais finos
  const tinta = (troncos, galhos) => (x, y) => {
    const dt = Math.min(...troncos.map(p => dPoli(x, y, p))), dg = galhos.length ? Math.min(...galhos.map(p => dPoli(x, y, p))) : 1e9;
    if (dt <= 0.62) return ["vluz", 0];
    if (dg <= 0.5) return ["vluz", 1];
    if (dt <= 1.3) return ["vluz", 2];
    if (dg <= 1.05) return ["vluz", 3];
    return null;
  };

  G("golpe", "cocorvolt", [0, 0, 0]);

  // ---- ARCO entre as asas (plano de frente, em z 7) ----
  const ARCO = [[-21, 55.5], [-14, 62], [-3, 65], [10, 64], [22, 59], [32, 51], [39, 43], [43, 36], [44, 32]];
  for (const [v, sem] of [["a", 11], ["b", 37]]) {
    const r = rnd(sem);
    const pts = ARCO.map(([x, y], i) => i === 0 || i === ARCO.length - 1 ? [x, y] : [x + (r() - 0.5) * 3, y + (r() - 0.5) * 3]);
    const tronco = zigue(pts, 7, 2.2, r), n = tronco.length;
    const galhos = [
      galho(tronco, Math.round(n * 0.22), -0.5 + r() * 0.4, 1, 5 + r() * 2, r),          // sobe da curva da esquerda
      galho(tronco, Math.round(n * 0.5), 0.6 + r() * 0.4, 0.8, 5 + r() * 2, r),           // sai de cima do chapéu
      galho(tronco, Math.round(n * 0.78), 1, 0.15 + r() * 0.3, 4 + r() * 2, r),           // sai da descida
      // a explosão na ponta da asa esticada (a ficha: 3–4 pontas para fora e para baixo)
      galho(tronco, n - 1, 1, -0.25, 6, r), galho(tronco, n - 1, 0.45, -1, 6, r),
      galho(tronco, n - 1, 1, 0.55, 5, r), galho(tronco, n - 1, -0.15, -1, 4.5, r),
    ];
    const pinta = tinta([tronco], galhos);
    G("golpe_arco_" + v, "golpe", [-21, 55.5, 7]);
    C("golpe_arco_" + v, [-26, 26, 7], [78, 42, 0], (f, x, y) => pinta(x, y), { nome: "golpe_arco_" + v });
  }

  // ---- DESCARGA da ponta da asa esticada até o adversário ----
  // 2 ossos: o de fora gira em y (125°) e aponta da ponta da asa (44, 32, 8,5) para a frente e para dentro; o de dentro
  // inclina 12,5° para BAIXO. O raio acaba em (~14, 20, −36), no flanco do adversário a ~1,8 bloco (55 u).
  // (gp1: reto na altura do peito, de 3/4 lia uma FAIXA atravessando o corpo; inclinado, sai da asa e desce no alvo)
  // 2 planos cruzados com o MESMO eixo: um em pé (lê de lado) e um deitado (lê de cima e do 3/4)
  const P2 = [44, 32, 8.5], LD = 55;
  for (const [v, sem] of [["a", 5], ["b", 23]]) {
    const r = rnd(sem);
    // em pé: (s, y − 32); deitado: (s, w), w = desvio de lado; o eixo em 0
    const pe = zigue([[0, 0], [LD * 0.5, (r() - 0.5) * 3], [LD, 0]], 7, 2.2, r);
    const deit = zigue([[0, 0], [LD * 0.5, (r() - 0.5) * 3], [LD, 0]], 7, 2.2, r);
    const ne = pe.length, nd = deit.length;
    const gPe = [galho(pe, Math.round(ne * 0.45), 0.7, 1, 4 + r() * 2, r), galho(pe, ne - 1, 1, 0.7, 5, r),
                 galho(pe, ne - 1, 1, -0.6, 5, r), galho(pe, ne - 1, 0.3, -1, 4, r)];
    const gDe = [galho(deit, Math.round(nd * 0.6), 0.7, -1, 4 + r() * 2, r), galho(deit, nd - 1, 1, 0.8, 5, r),
                 galho(deit, nd - 1, 1, -0.8, 5, r)];
    const pPe = tinta([pe], gPe), pDe = tinta([deit], gDe);
    G("golpe_desc_" + v, "golpe", P2, V.R(0, 125, 0));
    G("golpe_desc_" + v + "_inc", "golpe_desc_" + v, P2, V.R(0, 0, -12.5));
    C("golpe_desc_" + v + "_inc", [P2[0], P2[1] - 7, P2[2]], [LD, 14, 0], (f, x, y) => pPe(x - P2[0], y - P2[1]),
      { nome: "golpe_desc_pe_" + v });
    // face de cima: a lib espelha o x (x real = 2·de + largura − x)
    C("golpe_desc_" + v + "_inc", [P2[0], P2[1], P2[2] - 7], [LD, 0, 14], (f, x, y, z) => pDe(P2[0] + LD - x, z - P2[2]),
      { nome: "golpe_desc_deitado_" + v });
  }
  return "golpe ok";
};
