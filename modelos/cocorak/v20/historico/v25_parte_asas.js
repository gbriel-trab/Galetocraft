// Cocórak v20 — ASAS (parte 4/6). Na ficha as asas estão FECHADAS nos lados do corpo (douradas, com o redemoinho roxo,
// ponta das rêmiges atrás e embaixo). Regra do Estudo 6: a GEOMETRIA é aberta (asa na horizontal, em T, como as aves
// do Cobblemon: ~85° no arquivo) e quem fecha a asa é a animação idle.
// Cada asa (osso asa_d / asa_e, pivô no ombro, por fora do corpo): cobertura 14 × 3 × 24 (a face de CIMA é a de fora
// quando fecha: leva o redemoinho) + rêmiges em plano 10 × 24 com as pontas em V na beira de fora.
// Fechada (idle), a asa desce do ombro (y 38) até y ≈ 14 e cobre o flanco: a largura de frente vai a ~±23 (ficha ±24).
window.PARTE_asas = () => {
  const { G, C, tom, X } = PC, K = window.K;
  const q = v => Math.max(0, Math.min(4, Math.round(v)));
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  const [ax, ay, az] = K.PIV.asa;
  // redemoinho da asa (12 × 10) na face de cima da cobertura, perto da ponta
  const RED = [
    "....#####...",
    "..###...##..",
    ".##..###.#..",
    ".#..#..#.#..",
    ".#...##..#..",
    ".##.....##..",
    "..###.###...",
    "....###.....",
    "...##.......",
    "............",
  ];
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const osso = `asa_${l}`;
    G(osso, "corpo", [s * ax, ay, az]);
    // pintura: na face de CIMA (a de fora quando a asa fecha) as fileiras correm ao longo do comprimento (que vira a
    // vertical): d = distância ao ombro; redemoinho roxo com borda dura; a frente/trás (de quina quando fecha) também
    // em mechas, 1 tom abaixo
    const red0 = (fora, jj) => { const c = Math.floor((fora - 3) / 1.3), r = Math.floor((jj - 4) / 1.5); return !!(RED[r] && RED[r][c] === "#"); };
    const red = (fora, jj) => red0(fora, jj) || red0(fora + 1, jj) || red0(fora, jj + 1);   // v22: traço 2 px (revisor)
    // v25 — revisor (asas 4,5 no jogo): "a asa tem a cor do corpo e vira ombro/braço". Contraste pela luz, sem peça
    // nova: o degradê corre pelo MUNDO (do ombro à ponta, contínuo nas 3 caixas da asa), topo 1 tom mais claro que o
    // corpo, beira de trás e de baixo 1 tom mais escuras, e 1 px de sombra (tom 4) na fileira que encosta no flanco
    const cob = (de) => (f, i, j, w, h) => {
      const fora = s > 0 ? i : w - 1 - i;                   // 0 = junto do ombro (no cubo: para o redemoinho)
      const foraW = Math.abs(de[0] + i + 0.5) - ax;         // distância ao ombro no mundo (0 → 18)
      let v = 0.4 + Math.max(0, foraW) / 18 * 2.0;
      if (foraW > 15.5) v += 1;                             // beira de baixo (asa fechada)
      if (f === "up") {
        if (red(fora, j)) {
          const borda = !red(fora + 1, j) || !red(fora - 1, j) || !red(fora, j + 1) || !red(fora, j - 1);
          return tom("kroxo", borda ? 3 : 2);
        }
        if (j >= h - 2) v += 1;                             // beira de trás
        return K.mecha("kouro", v, foraW, j, i, j, 6, 6);
      }
      if (f === "down") return tom("kouro", 3);
      if (f === "north" || f === "south") {
        if (j >= h - 1) return tom("kouro", 4);             // a fileira que encosta no flanco: sombra
        return K.mecha("kouro", v + (f === "north" ? 0.8 : 1.4), foraW, j * 3, i, j, 6, 6);
      }
      return tom("kouro", 3);
    };
    // a cobertura fica ACIMA do pivô: fechada pelo idle (giro de 88° em z), a grossura vai para FORA do flanco
    // v20 b: a asa de 3 de grossura lia TÁBUA solta ao lado do corpo; na ficha a asa fechada É a lateral do ovo.
    // Agora: cobertura 18 × 4 × 26 + BOJO de fora 14 × 2 × 20 (1 degrau: fechada, a asa fica redonda)
    // v20 c: fechada, a asa é vista DE QUINA de frente; com 4 de grossura lia tábua. 6 + bojo 2 (o corpo por baixo
    // estreitou 4 para a largura total ficar a da ficha, ±25)
    // v23 — revisor: "asa em placa": em GOTA — a cobertura plena só até 13 de comprimento; a ponta (5) mais estreita
    // atrás e na frente; + 3 penas longas na borda de trás (3 × 10), abertas 10° (quebram o retângulo)
    C(osso, [X(s, ax, ax + 13)[0], ay, -17], [13, 5, 27], cob([X(s, ax, ax + 13)[0], ay, -17]), { nome: `asa_${l}_cobertura` });
    C(osso, [X(s, ax + 13, ax + 18)[0], ay, -14], [5, 5, 20], cob([X(s, ax + 13, ax + 18)[0], ay, -14]), { nome: `asa_${l}_ponta` });
    C(osso, [X(s, ax + 2, ax + 16)[0], ay + 5, -14], [14, 2, 21], cob([X(s, ax + 2, ax + 16)[0], ay + 5, -14]), { nome: `asa_${l}_bojo` });
    // rêmiges: plano horizontal com 4 pontas em V para fora (e um tom mais escuro: ficam por baixo)
    // v22 — revisor: "asas como placas, sem pontas de pena": rêmiges mais longas (10) em penas de 4 u com PONTA em
    // V grande (4 u), uma por cima da outra (a beira de cada uma 1 tom mais escura)
    const remiges = (f, i, j, w, h) => {
      const fora = s > 0 ? i : w - 1 - i;                   // 0 = junto da cobertura
      const L = 4, k = (j + 0.5) % L, meio = Math.abs(k - L / 2) / (L / 2);
      const fim = w - 1 - Math.floor(meio * 4.5);
      if (fora > fim) return null;
      if (fora > fim - 1 || meio > 0.8) return tom("kouro", 4);
      return tom("kouro", fora < 3 ? 2 : 3);
    };
    C(osso, [X(s, ax + 16, ax + 26)[0], ay + 2.5, -14], [10, 0, 21], remiges, { nome: `asa_${l}_remiges` });
    const penaLonga = (w, h) => { const d = new PC.Des(w, h); d.lingua([s > 0 ? 0.3 : w - 0.3, h / 2], [s > 0 ? w - 0.4 : 0.4, h / 2], h * 0.95, { rampa: "kouro", tons: [3, 2, 2, 1], sombra: 1, perfil: "folha" }); return d.pintor(); };
    [7, 9.5, 12].forEach((z0, k) =>
      C(osso, [X(s, ax + 9, ax + 19 + k)[0], ay + 3 + k * 0.1, z0 - 1.5], [10 + k, 0, 3], penaLonga(10 + k, 3), { nome: `asa_${l}_pena_${k}`, rot: [0, 10 * s * (k + 1) / 2, 0], pivo: [s * (ax + 9), ay + 3, z0] }));
  }
  return Cube.all.length;
};
"ok";
