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
    // e10 (crítico 1: só o MIOLO aceso, ≤ 3 × 2 #fec24e; anel #f17a26 + #b95423; contorno #653044; ameixa em volta)
    if (d < 0.6) return L("mameixa", 4);
    if (d < 1.1) return L("mlaranja", 3);
    if (d < 1.6) return L("mlaranja", 2);
    return L("vluz", 2);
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
  const { MF, MC, MP, PROJ } = V;   // e10: mapas da ficha projetada (parte_corpo)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // ---------- FECHADA (e10, crítico 1 = 5: "ovelha de babador com saia; de lado pinha") ----------
    // e10b (a 1ª e10 em 3 degraus empilhados leu BOLO DE ANDAR/caixote): o corpo é o tronco largo (parte_corpo, pintado
    // pela ficha projetada) e cada asa fechada são 2 CAIXAS de 4 u INCLINADAS por fora dele — a de cima entra 15° no
    // ombro, a de baixo recolhe 22,5° na barra: de frente o OVO da ficha (±10,7 no ombro em y 21,7, ±13 em y 13,
    // ±10,7 em y 7,4; crítico 1: ±10,5 em y 20, 13 em y 16, 13,4 em y 12, 11 em y 8). Ocelo em amêndoa no lado da de
    // cima (centro z 1,5, y 18,5, subindo para a frente a 45°, só o miolo aceso); debrum de 4 escamas de 4 px na de baixo.
    G(`asa_fechada_${l}`, "corpo", [s * 6, 23, 0]);
    const fora = s > 0 ? "east" : "west";
    C(`asa_fechada_${l}`, [s > 0 ? 9 : -13, 13, -5], [4, 9, 14], (f, x, y, z) => {
      if (f === fora) { const o = ocelo(z, 23 - y, 1.5, 4.5, 4.5, 2.6, 45); return o || PROJ(MP, -z, y, -0.8); }
      if (f === "up") return L("mameixa", 1.8 + V.traco(Math.floor(z + 20), Math.floor(x + 20)) * 0.6);
      if (f === "north") return L("mameixa", 2.4 + (22 - y) * 0.05);
      if (f === "south") return PROJ(MC, -x, y, 0);
      return L("mameixa", 3.4);
    }, { nome: `asa_fechada_${l}_cima`, rot: R(0, 0, s * 15), pivo: [s * 13, 13, 2] });
    const hem = (k, y, base) => {   // debrum: creme abaixo da beira em escama (período 4), contorno de 1 px por cima
      const m = ((k % 4) + 4) % 4, topo = 10.5 + (m === 1 || m === 2 ? 1 : 0);
      if (y < 9 && m === 3) return L("mameixa", 4);   // vão entre as escamas, embaixo
      if (y < topo - 1) return L("mcreme", 0.6 + (y < 9 ? 0.6 : 0) + base);
      if (y < topo) return L("mcreme", 2.4 + base);
      return null;
    };
    C(`asa_fechada_${l}`, [s > 0 ? 9 : -13, 8, -6], [4, 5, 17], (f, x, y, z) => {
      if (f === fora) { const h = hem(Math.floor(z + 6), y, -0.6); return h || PROJ(MP, -z, y, -0.8); }
      if (f === "north") { const h = hem(Math.floor(Math.abs(x)), y, 0); return h || L("mameixa", 2.6); }
      if (f === "south") { const h = hem(Math.floor(Math.abs(x)), y, 0.4); return h || PROJ(MC, -x, y, 0); }
      if (f === "down") return L("mcreme", 3);
      return L("mameixa", 3.4);
    }, { nome: `asa_fechada_${l}_baixo`, rot: R(0, 0, -s * 22.5), pivo: [s * 13, 13, 2] });
    // penas laranja por baixo da capa (a ficha: frente |x| 6–13 até y 3–4; lado até y 2–3; costas |x| 6–10)
    C(`asa_fechada_${l}`, [s > 0 ? 4 : -14, 2, -9.2], [10, 8, 0], (f, x, y) => penas(Math.floor(Math.abs(x) - 4), Math.floor(10 - y), 0, [6, 7]),
      { nome: `asa_fechada_${l}_penas_frente` });
    C(`asa_fechada_${l}`, [s * 13.05, 0, -6], [0, 8, 16], (f, x, y, z) => penas(Math.floor(z + 6), Math.floor(8 - y), 1, [5, 7, 7]),
      { nome: `asa_fechada_${l}_penas`, rot: R(0, 0, -s * 22.5), pivo: [s * 13, 13, 2] });
    C(`asa_fechada_${l}`, [s > 0 ? 2 : -12, 2, 10.2], [10, 8, 0], (f, x, y) => penas(Math.floor(Math.abs(x) - 2), Math.floor(10 - y), 1, [6, 7]),
      { nome: `asa_fechada_${l}_costas_penas` });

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
