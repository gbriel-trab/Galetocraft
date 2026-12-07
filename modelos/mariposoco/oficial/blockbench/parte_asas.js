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
  const { MF, MC, MP, PROJ } = V;   // e10: mapas da ficha projetada (parte_corpo)
  // e13 (crítico 2: as penas eram colunas de 1 px = SAIA DE PALHA; e o plano de lado rolado 10° visto quase de quina
  // de frente e de costas virava fios): LÍNGUAS de chama de P u — cheias até 4 px da ponta, ponta de 1 px, contorno
  // laranja escuro de 1 px, folha verde 2 × 4 em diagonal numa língua sim, outra não. u ao longo do plano, j para
  // baixo a partir de y 10; varre = quanto a ponta puxa para +u por fileira
  const chama = (u, j, P, LEN, n0, varre) => {
    const n = Math.floor(u / P), Lt = LEN[n]; if (Lt === undefined || j > Lt) return null;
    const c = u - (n + 0.5) * P - varre * j, hw = Math.max(0.5, (P / 2) * Math.min(1, (Lt - j) / 4));
    if (Math.abs(c) > hw) return null;
    const jf = Lt - 4.5;
    if ((n + n0) % 2 === 1 && Math.abs(j - jf) < 2 && Math.abs(c - (j - jf) * 0.5) < 1) return L("mfolha", c < 0 ? 1.2 : 2);
    if (Math.abs(c) > hw - 1 || j > Lt - 1) return L("mlaranja", 3);
    return L("mlaranja", c < 0 ? 0.8 : 1.6);
  };
  // a beira de baixo da capa vista de frente e de costas: o tronco acaba em y 7 (|x| < 9); a caixa rolada da asa em
  // y 10 − 0,414·(14 − |x|) — as línguas começam escondidas atrás do debrum
  const yBeira = (ax) => ax < 9 ? 7.5 : 10 - 0.414 * (14 - ax);
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // ---------- FECHADA (e10, crítico 1 = 5: "ovelha de babador com saia; de lado pinha") ----------
    // e10b (a 1ª e10 em 3 degraus empilhados leu BOLO DE ANDAR/caixote): o corpo é o tronco largo (parte_corpo, pintado
    // pela ficha projetada) e cada asa fechada são 2 CAIXAS de 4 u INCLINADAS por fora dele — a de cima entra 15° no
    // ombro, a de baixo recolhe 22,5° na barra: de frente o OVO da ficha (±10,7 no ombro em y 21,7, ±13 em y 13,
    // ±10,7 em y 7,4; crítico 1: ±10,5 em y 20, 13 em y 16, 13,4 em y 12, 11 em y 8). Ocelo em amêndoa no lado da de
    // cima (centro z 1,5, y 18,5, subindo para a frente a 45°, só o miolo aceso); debrum de 4 escamas de 4 px na de baixo.
    // e11 (e10 de perfil = CAIXA lisa: o ocelo e a barra iam para a face de dentro — "east"/"west" trocados; e as 2
    // caixas retas davam retângulo onde a ficha tem GOTA inclinada para trás): 1 CAIXA de volume por asa (5 × 11 × 11,
    // y 10–21, z −2..9) rolada 22° com o alto para dentro (de frente a pera: |x| 14 em y 10 → ≈ 9,5 em y 21) e por fora
    // dela 1 PLANO em gota com a silhueta da ficha de perfil amostrada a 1 u (topo z 0,5–5,5 em y 23, frente z −4 em
    // y 19–20, traseira descendo até z 15,5 em y 10): ameixa com o ocelo em amêndoa (centro z 3,5, y 18,5, subindo para
    // a frente a 40°), barra creme em escamas embaixo e subindo pela beira de trás, contorno vinho de 1 px
    G(`asa_fechada_${l}`, "corpo", [s * 6, 23, 0]);
    const fora = s > 0 ? "west" : "east";   // e11: a lib espelha x (x+ = face "west")
    const GOTA = { 23: [0.5, 5.5], 22: [-1.5, 7.5], 21: [-3.5, 8.5], 20: [-4, 9.5], 19: [-4, 10.5], 18: [-3.5, 11.5],
      17: [-3.5, 11.5], 16: [-2.5, 12.5], 15: [-2, 12.5], 14: [-1, 13.5], 13: [-1, 13.5], 12: [-0.5, 14.5],
      11: [0, 14.5], 10: [2, 15.5] };
    const dentro = (z, y) => { const g = GOTA[Math.floor(y)]; return g && z >= g[0] && z < g[1]; };
    // e13 (crítico 2: de perfil a faixa segue a beira de y 9 a 16, com 5 px): debrum de 5 px acima da beira de baixo
    // da gota (escamas de 5 ao longo de z) e 3 px subindo pela beira de trás até y 16,5; o vão entre as escamas é
    // vazio no plano (plano = true) e laranja na caixa por trás dele
    const y0 = (zc) => { for (let yy = 10; yy <= 23; yy++) { const g = GOTA[yy]; if (g && zc >= g[0] && zc < g[1]) return yy; } return 99; };
    const lado = (z, y, plano) => {
      const zc = Math.floor(z) + 0.5, yc = Math.floor(y) + 0.5;
      const db = V.debrum5(((Math.floor(z + 20) % 5) + 5) % 5, Math.floor(yc - y0(zc)), 5, plano ? null : L("mlaranja", 2.6));
      if (!dentro(z, y)) return null;
      const borda = !dentro(z - 1, y) || !dentro(z + 1, y) || !dentro(z, y + 1) || !dentro(z, y - 1);
      const o = ocelo(z, y, 3.5, 18.5, 4.2, 2.5, -40); if (o) return o;
      const g = GOTA[Math.floor(y)];
      if (db !== undefined) return db;
      if (zc > g[1] - 3 && yc < 16.5) return L("mcreme", zc > g[1] - 1 ? 2.4 : 0.8);   // sobe pela beira de trás
      if (borda) return L("mameixa", 4);
      return L("mameixa", 2.2 + V.traco(Math.floor(z + 20), Math.floor(y)) * 0.5 + (y > 20 ? -0.5 : y < 14 ? 0.4 : 0));
    };
    const ROL = { rot: R(0, 0, s * 22.5), pivo: [s * 14, 10, 3] };
    C(`asa_fechada_${l}`, [s > 0 ? 9 : -14, 10, -2], [5, 11, 11], (f, x, y, z) => {
      if (f === fora) return lado(z, y, false) || L("mameixa", 2.6);
      if (f === "up") return L("mameixa", 1.8 + V.traco(Math.floor(z + 20), Math.floor(x + 20)) * 0.6);
      if (f === "north" || f === "south") {
        // e13: a frente e as costas da caixa (|x| 9–14) = 1 escama de 5 no debrum de 5 px (y local 10–15)
        const h = V.debrum5(Math.floor(Math.abs(x) - 9), Math.floor(y - 10), 5, L("mlaranja", 2.6));
        return h || ["mameixa", V.mix(2.5 + (21 - y) * 0.03 + (f === "south" ? 0.2 : 0), Math.floor(x + 20), Math.floor(y)), "liso"]; }
      if (f === "down") return L("mcreme", 3);
      return L("mameixa", 3.4);
    }, { nome: `asa_fechada_${l}_cima`, ...ROL });
    C(`asa_fechada_${l}`, [s * 14.06, 10, -5], [0, 14, 21], (f, x, y, z) => lado(z, y, true), { nome: `asa_fechada_${l}_gota`, ...ROL });
    // penas laranja por baixo da asa: de frente sob a frente da asa (|x| 9–14), de lado da beira de baixo para trás
    // (abrindo 10° embaixo), de costas sob a traseira
    // e13: FRENTE — 2 línguas de 5 (|x| 4–9 até y 3, |x| 9–14 com a folha até y 1,5), pontas abrindo para fora; o plano
    // fica atrás da frente do tronco (z −6,8) e acaba na beira de baixo da capa
    C(`asa_fechada_${l}`, [s > 0 ? 4 : -14, 1, -6.8], [10, 9, 0], (f, x, y) => {
      const ax = Math.abs(x), yc = Math.floor(y) + 0.5; if (yc > yBeira(Math.floor(ax) + 0.5)) return null;
      return chama(Math.floor(ax - 4) + 0.5, 10 - yc, 5, [7, 8.5], 0, 0.25);
    }, { nome: `asa_fechada_${l}_penas_frente` });
    // LADO (sem o rolamento de 10°: de frente e de costas fica de quina, sem fios): 3 línguas de 5 em z −1..14,
    // crescendo para trás (pontas em y 5 · 3 · 1,5) e varrendo para trás, folha na 1ª e na 3ª
    C(`asa_fechada_${l}`, [s * 14.05, 1, -1], [0, 9, 15], (f, x, y, z) =>
      chama(Math.floor(z + 1) + 0.5, 10 - (Math.floor(y) + 0.5), 5, [5, 7, 8.5], 1, 0.3), { nome: `asa_fechada_${l}_penas` });
    // COSTAS: 2 línguas de 5 (|x| 4–14), folha na de dentro; z 9,8 = atrás da face de trás do tronco (z 10): em cima dela
    // some, embaixo da capa aparece
    C(`asa_fechada_${l}`, [s > 0 ? 4 : -14, 1, 9.8], [10, 9, 0], (f, x, y) => {
      const ax = Math.abs(x), yc = Math.floor(y) + 0.5; if (yc > yBeira(Math.floor(ax) + 0.5)) return null;
      return chama(Math.floor(ax - 4) + 0.5, 10 - yc, 5, [7, 8.5], 1, 0.25);
    }, { nome: `asa_fechada_${l}_costas_penas` });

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
