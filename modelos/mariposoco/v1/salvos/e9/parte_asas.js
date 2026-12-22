// Mariposocó #018 v1 — ASAS DE MARIPOSA (lei 5: dois conjuntos, porque a capa fechada não sai da dobra de uma asa
// rígida — como o Cocórvolt):
// FECHADA (parado): capa de mariposa — ver o bloco "FECHADA" abaixo (lado em amêndoa rolado 30°, meio-sino de costas
//   tombado 35°, penas laranja penduradas por baixo; OCELO DE BRASA com o miolo amarelo NA GLOWMASK).
// ABERTA (briga, ficha EM RINHA): asa de cima 22 × 19 de frente (debrum creme na beira de cima e de fora, ocelo no
//   meio) + asa de baixo em leque de 4 penas laranja com marcas verdes.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // ocelo: amêndoa (pontas finas) com 3 anéis; devolve null fora dela
  const ocelo = (u0, v0, uc, vc, A, B, ang) => {
    const c = Math.cos(ang * Math.PI / 180), s = Math.sin(ang * Math.PI / 180);
    const du = u0 - uc, dv = v0 - vc, u = (du * c + dv * s) / A, v = (-du * s + dv * c);
    if (Math.abs(u) > 1) return null;
    // e9 (e8 de perto lia BARRA DE OURO: amêndoa cheia demais e miolo amarelo grande): amêndoa de pontas finas
    const lim = B * (1 - u * u); if (Math.abs(v) > lim) return null;
    const borda = lim - Math.abs(v), fim = (1 - Math.abs(u)) * A;
    const d = Math.min(borda, fim * 0.7);
    // e2 (o anel vinho largo some na ameixa): contorno escuro de 0,6, anel LARANJA vivo largo, miolo amarelo aceso
    // e9: anéis da ficha — contorno vinho, LARANJA largo (escuro por fora), amarelo aceso por dentro e o miolo claro
    // e9b (o laranja escuro sumia na sombra e o amarelo aceso dominava): o anel laranja também ACENDE (vluz laranja)
    if (d < 0.6) return L("mvinho", 3);
    if (d < 1.2) return L("mlaranja", 2.6);
    if (d < 2.2) return L("vluz", 3.6);
    return L("vluz", Math.abs(v) < 0.6 && Math.abs(u) < 0.4 ? 0.6 : 2);
  };
  // debrum creme em escamas: devolve o tom ou null (vão) para a fileira b contada da beira (0 = a última)
  const debrum = (b, k) => {
    const m = ((k % 4) + 4) % 4;
    if (b === 0) return m === 3 ? null : L("mcreme", m === 1 ? 1 : 1.6);
    if (b <= 2) return L("mcreme", b === 2 && (m === 0 || m === 3) ? 2.4 : 0.6 + b * 0.2);
    return undefined;
  };
  // penas laranja em ponta (plano): k ao longo, j para baixo a partir do alto do plano
  // e2 (e1: penas de 4 px lidas como espinhos miúdos): penas de 5 px em CHAMA, a ponta afina nos últimos 4 px e
  // puxa para trás; contorno #d0621a de 1 px; folha VERDE em amêndoa (3 × 4) no meio das penas alternadas
  const penas = (k, j, n0, pontas) => {
    const W = 5, q = k + j * 0.3, n = Math.floor(q / W), w = q - n * W, c = w - W / 2;
    const ponta = pontas[n]; if (ponta === undefined) return null;
    const meia = Math.min(W / 2, (ponta - j) * 0.7);
    if (j > ponta || Math.abs(c) > meia) return null;
    if ((n + n0) % 2 === 1 && Math.abs(c) < 1.6 - Math.abs(j - (ponta - 4.5)) * 0.45 && Math.abs(j - (ponta - 4.5)) < 2.6)
      return L("mfolha", 1.6 + (c < 0 ? -0.6 : 0.4));
    if (Math.abs(c) > meia - 0.8) return L("mlaranja", 3);
    return L("mlaranja", c < -0.6 ? 0.6 : 1.6);
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // ---------- FECHADA (capa de mariposa) ----------
    // Ficha de perfil: a asa de cima é uma AMÊNDOA comprida do ombro (z −5, y 23) até a ponta atrás-embaixo (z ≈ 16,
    // y ≈ 7,5), o ocelo no meio (centro z 4, y 18,5, subindo para a frente), debrum creme em escamas na beira de baixo e
    // na ponta; de frente ela abre em saia do ombro (|x| 6) até |x| ≈ 13 embaixo; de costas as 2 asas fazem um SINO
    // ameixa com o debrum creme embaixo. Lado = plano YZ rolado 30° (o pé vai para fora); costas = meio-sino XY tombado
    // 35° (o alto para a frente); penas laranja penduradas por baixo (lado e costas), pontas para baixo.
    G(`asa_fechada_${l}`, "corpo", [s * 6, 23, 0]);
    const C30 = Math.cos(30 * Math.PI / 180);
    const dTop = (z) => (z <= 4 ? (z < -4 ? 1 : 0) : Math.pow(z - 4, 1.4) * 0.55);
    const dBot = (z) => 14 + Math.max(0, z - 2) * 0.3;
    C(`asa_fechada_${l}`, [s * 6, 4, -5], [0, 19, 21], (f, x, y, z) => {
      const k = Math.floor(z + 5), zc = z, d = 23 - y, t0 = dTop(zc), t1 = dBot(zc);
      if (d < t0 || d > t1) return null;
      const b = t1 - d;   // distância até a beira de baixo
      if (b < 3) { const r = debrum(Math.floor(b), k); if (r !== undefined) return r; }
      if (zc > 9 && d - t0 < 1.2) return L("mcreme", 1.2);   // fio creme na beira de cima da ponta
      const o = ocelo(zc, d, 4, 5.6, 7.2, 4.2, 28); if (o) return o;   // e6: 13 × 7 (a ficha ~40 % da altura da asa)
      return L("mameixa", 0.3 + Math.min(1, d * 0.07) + (d - t0 < 1 ? 0.6 : 0) + (zc > 11 ? 0.4 : 0));   // e4: a capa de lado pega luz ~0,6: tons claros
    }, { nome: `asa_fechada_${l}`, rot: R(0, 0, s * 30), pivo: [s * 6, 23, 0] });
    // penas laranja do lado: plano |x| 9,5 rolado 10°, y 2–13, z −4..10, 5 penas em ponta com a marca verde
    C(`asa_fechada_${l}`, [s * 9.5, 2, -4], [0, 11, 14], (f, x, y, z) => penas(Math.floor(z + 4), Math.floor(13 - y), 0, [10, 11, 10]),
      { nome: `asa_fechada_${l}_penas`, rot: R(0, 0, s * 10), pivo: [s * 9.5, 13, 0] });
    // FRENTE (e3: de frente a capa de lado aparecia de quina, triângulo fino; na ficha as asas fecham como CAPA na
    // frente — ameixa de |x| 3,5 a 13 com o debrum creme embaixo): painel XY 9 × 13 (|x| 4–13, y 9–22) em z −5,5,
    // a beira de fora vai 30° para trás; contorno: estreito em cima (debaixo do colar), abre embaixo
    const FR = (d) => 4 + d * 0.62;   // meia-largura até onde vai (|x|) na fileira d (0 = y 22)
    C(`asa_fechada_${l}`, [s > 0 ? 4 : -13, 9, -5.5], [9, 13, 0], (f, x, y) => {
      const a = Math.abs(x), d = 22 - y, lim = FR(d), k = Math.floor(a - 4);
      if (a > lim) return null;
      const b = Math.floor(y - 9);   // 0 = a última fileira
      if (b < 3) { const r = debrum(b, k + (s > 0 ? 0 : 1)); if (r !== undefined) return r; }
      return L("mameixa", 0.5 + Math.min(1, d * 0.07) + (a > lim - 1 ? 0.8 : 0) + (a < 4.6 ? 0.6 : 0));
    }, { nome: `asa_fechada_${l}_frente`, rot: R(0, -s * 30, 0), pivo: [s * 4, 15, -5.5] });
    // penas laranja de frente: |x| 5–13, y 2–11, viradas 20° para fora
    // e5: atrás do painel (0,7 u, o mesmo giro), o alto em y 10: o debrum creme do painel fica por cima
    C(`asa_fechada_${l}`, [s > 0 ? 5 : -15, 0, -4.8], [10, 10, 0], (f, x, y) => penas(Math.floor(Math.abs(x) - 5), Math.floor(10 - y), 1, [9, 10]),
      { nome: `asa_fechada_${l}_penas_frente`, rot: R(0, -s * 30, 0), pivo: [s * 4, 6, -5.5] });
    // costas: meio-sino tombado 35° (alto em y 21, z 5,5; o pé em y ≈ 8, z ≈ 13), com o V creme do colar pintado no alto
    const SINO = (d) => 6.5 + d * 0.55;
    C(`asa_fechada_${l}`, [s > 0 ? 0 : -16, 5, 5.5], [16, 16, 0], (f, x, y) => {
      const a = Math.abs(x), d = 21 - y, w = SINO(d), k = Math.floor(a);
      if (a > w) return null;
      const b = 16 - d;
      if (b < 3) { const r = debrum(Math.floor(b), k + 1); if (r !== undefined) return r; }
      // e9: o V creme da juba desce até y 13,5 no meio (a ficha: ~45 % das costas) com a beira em LÓBULOS de penas
      const wl = a - Math.floor(a / 2.6) * 2.6, lv = 7.5 - a * 0.95 - (wl - 1.3) * (wl - 1.3) * 0.6;
      if (d < lv) { const v = d + a * 0.9, w = v - Math.floor(v / 3) * 3;
        return L("mcreme", d > lv - 1 ? 2.4 : 0.5 + (w < 1 ? 1.1 : 0) + V.traco(k, Math.floor(d)) * 0.3); }
      if (a < 0.5) return L("mameixa", 3);   // a costura das 2 asas
      return L("mameixa", 0.6 + Math.min(1, d * 0.07) + (a > w - 1 ? 0.8 : 0));
    }, { nome: `asa_fechada_${l}_costas`, rot: R(-35, 0, 0), pivo: [0, 21, 5.5] });
    // penas laranja de costas: |x| 4–14, y 2–10, debaixo do sino
    C(`asa_fechada_${l}`, [s > 0 ? 4 : -14, 2, 11.5], [10, 8, 0], (f, x, y) => penas(Math.floor(Math.abs(x) - 4), Math.floor(10 - y), 1, [7.5, 8]),
      { nome: `asa_fechada_${l}_costas_penas`, rot: R(-15, 0, 0), pivo: [0, 10, 11.5] });
    // ---------- ABERTA ----------
    G(`asa_aberta_${l}`, "corpo", [s * 6, 22, 0]);
    // silhueta da asa de cima: para cada coluna a (0 = no corpo), o alto e o baixo
    const TOP = [24, 25, 26, 27, 28, 29, 29.5, 30, 30.5, 31, 31.5, 32, 32, 32.5, 32.5, 32.5, 32.5, 32, 31.5, 30.5, 29, 26];
    const BAI = [17, 16.5, 16, 16, 16, 16, 16, 16.5, 16.5, 17, 17, 17.5, 18, 18, 18.5, 19, 19.5, 20, 20.5, 21.5, 22.5, 24];
    C(`asa_aberta_${l}`, [s > 0 ? 6 : -28, 14, 0.5], [22, 19, 0], (f, x, y) => {
      const a = Math.floor(Math.abs(x) - 6); if (a < 0 || a > 21) return null;
      if (y > TOP[a] || y < BAI[a]) return null;
      const dTop = TOP[a] - y, dFora = 21.5 - a, b = Math.min(Math.floor(dTop), a > 15 ? Math.floor(dFora) : 9);
      if (b <= 2) { const d = debrum(2 - b, a + Math.floor(y)); if (d !== undefined && d !== null) return d; if (d === null) return L("mcreme", 2.4); }
      const o = ocelo(a + 0.5, y, 12.5, 24.5, 5, 2.6, 20); if (o) return o;
      return L("mameixa", 1.2 + (25 - Math.min(25, y)) * 0.1 + (a < 2 ? 0.6 : 0));
    }, { nome: `asa_aberta_${l}` });
    C(`asa_aberta_${l}`, [s > 0 ? 6 : -24, 3, 0.7], [18, 17, 0], (f, x, y) => {
      const a = Math.abs(x) - 6, dy = 19 - y, r = Math.hypot(a, dy), th = Math.atan2(a, dy) * 180 / Math.PI;
      const ANG = [22, 40, 58, 76], LEN = [15, 16.5, 16, 13.5];
      for (let n = 0; n < 4; n++) {
        const dth = Math.abs(th - ANG[n]); if (dth > 9) continue;
        if (r > LEN[n] - dth * 0.55) continue;
        if (n % 2 === 0 && dth < 3.5 && r > LEN[n] - 8 && r < LEN[n] - 3) return L("mfolha", 2);
        return L("mlaranja", dth > 7.5 ? 3 : th < ANG[n] ? 1 : 1.8);
      }
      return null;
    }, { nome: `asa_aberta_${l}_baixo` });
  }
  return "asas ok";
};
