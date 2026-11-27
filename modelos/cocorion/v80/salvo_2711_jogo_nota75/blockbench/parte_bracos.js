// Cocórion #005 v80 — BRAÇOS (27/11, método do Cocórak v80 / skill galeto-perfeito). Tipo de corpo: COM BRAÇO
// (Blaziken/Decidueye). Geometria ABERTA em T (o braço sai reto para o lado); a pose da ficha vem do idle
// (ferramentas/animacoes.py: o ombro desce 36°, o cotovelo mais 54° → antebraço na vertical).
// Medido na grade da ficha (altura 60), de frente, com o braço pendurado:
// - OMBREIRA verde, grande e redonda (≈7 u, de perfil 7,5 × 8), sobre o ombro (|x| 5,5–12, y 33–39), com o EMBLEMA
//   branco (espiral quadrada) no lado de fora;
// - o braço desce 54° da vertical até o cotovelo (|x| 14, y 31); lá o TUFO BRANCO de penas (|x| 11–17, y 27,5–35,5);
// - ANTEBRAÇO e MÃO verdes descem retos (|x| 12,5–16,8) até y 19,5; GARRAS creme grandes, curvas para dentro;
// - PENAS-LÂMINA: 2 lâminas creme com beira verde que nascem do tufo, descem além da mão abrindo para fora (até |x|
//   23,7 em y 22) e voltam com a ponta em |x| 20,5 / y 6; de perfil aparecem estreitas atrás do antebraço (varrem um
//   pouco para trás).
// No T: u = distância ao longo do braço a partir do ombro (x = s·(5 + u)); "para cima" no T = para FORA pendurado;
// "para baixo" no T = para DENTRO (para o corpo).
window.PARTE_bracos = () => {
  const { G, C, tom } = PC, K = window.K;
  const X0 = 5, YB = 37.5;   // ombro: junto da lateral do peito (±4,5), na altura do alto do peito
  // pintura por face (o braço gira na pose: a luz vai por face, como no bico): cima do T = lado de fora pendurado
  const tons = (r, b) => (f) => tom(r, f === "up" ? b - 1 : f === "down" ? b + 1 : f === "south" ? b + 0.6 : b);
  // EMBLEMA da ombreira: espiral quadrada branca (ficha), 5 × 5, na face de FORA (cima do T)
  const EMB = ["WWWWW", "W....", "W.WWW", "W...W", "WWWWW"];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    const bx = (u0, u1) => (s > 0 ? [X0 + u0, X0 + u1] : [-(X0 + u1), -(X0 + u0)]);
    const box = (osso, nome, u0, u1, y0, y1, z0, z1, pintor, o = {}) => {
      const [x0, x1] = bx(u0, u1);
      return C(osso, [x0, y0, z0], [x1 - x0, y1 - y0, z1 - z0], pintor, { nome, ...o });
    };
    G(`ombro_${l}`, "peito", [s * X0, YB, 0]);
    // (1ª: ombreira 7³, tufo 5 × 7 × 7, antebraço e mão 4–5 de seção — de frente o braço lia o DOBRO da ficha, blocos
    // verdes e brancos grandes; agora na largura medida: ombreira 6, antebraço 3,5, mão 4,5)
    // OMBREIRA (u 0–6, 6 × 6,5 de seção) + tampa arredondando o lado de fora; EMBLEMA na frente, atrás e no lado de
    // fora (a ficha o mostra nas 3 vistas)
    const emb = (ii, jj) => { const lin = EMB[jj]; return lin && lin[ii] === "W"; };
    const verdeOmb = (f, i, j, w, h) => {
      // 5 × 5 centrado na face; na frente e atrás o desenho fica na metade de fora (u 1–6)
      if (f === "up" || f === "north" || f === "south") {
        const ii = (s > 0) === (f !== "south") ? i - (w - 5) + (f === "up" ? -0.5 : 0) | 0 : (w - 1 - i) - (w - 5) | 0;
        const jj = j - Math.floor((h - 5) / 2);
        if (ii >= 0 && ii < 5 && emb(ii, jj)) return tom("cbranco", f === "up" ? 0 : 1);
      }
      return tons("cverde", 1)(f);
    };
    box(`ombro_${l}`, `ombreira_${l}`, 0, 6, 34.5, 40.5, -3.25, 3.25, verdeOmb);
    // (tampa arredondando o lado de fora: testada e DESCARTADA — lia 2ª caixa empilhada em cima da ombreira)
    // BRAÇO (debaixo da ombreira e do tufo)
    box(`ombro_${l}`, `braco_${l}`, 5, 11, 35.75, 39.25, -1.75, 1.75, tons("cverde", 1.4));
    // COTOVELO: o tufo branco, o antebraço, a mão e as lâminas
    G(`cotovelo_${l}`, `ombro_${l}`, [s * (X0 + 11), YB, 0]);
    box(`cotovelo_${l}`, `tufo_${l}`, 10, 14, 35, 40, -2.5, 2.5, tons("cbranco", 1));
    // (conjunto, 27/11: antebraço 3,5 e mão 4,5 ficaram mais finos que a ficha — antebraço 4, mão 5 × 5, a medida dela)
    box(`cotovelo_${l}`, `antebraco_${l}`, 13.5, 17.5, 35.5, 39.5, -2, 2, tons("cverde", 1));
    G(`mao_${l}`, `cotovelo_${l}`, [s * (X0 + 17.5), YB, 0]);
    box(`mao_${l}`, `mao_${l}`, 17, 22, 35, 40, -2.5, 2.5, tons("cverde", 1));
    // GARRAS creme grandes (ficha: 3 garras curvas e o dedão), curvadas para DENTRO (para baixo no T), ponta escura
    const garra = (f, i, j, w, h) => tom("ccreme", f === "up" ? 0 : j >= h - 1 ? 3 : j >= h - 2 ? 2 : 1);
    // (1ª: 1,2 × 2,8 — de longe sumiam; a ficha tem garras grandes, quase do tamanho do dedo)
    // (animações: o giro maior aponta a garra mais para BAIXO — com 55° ainda entravam na coxa no balanço → 70°, ponta
    // para baixo com o gancho para dentro)
    [[-2.2, 0], [-0.7, 1], [0.8, 2]].forEach(([z0, n]) =>
      box(`mao_${l}`, `garra_${l}_${n + 1}`, 21.1, 22.5, 32.2, 35.8, z0, z0 + 1.4, garra, { rot: [0, 0, s * -70], pivo: [s * (X0 + 21.8), 35.8, z0 + 0.7] }));
    // dedão: na frente da mão, curvado para dentro
    box(`mao_${l}`, `garra_${l}_dedao`, 18.4, 19.8, 32.6, 35.6, -3.6, -2.2, garra, { rot: [0, 0, s * -70], pivo: [s * (X0 + 19.1), 35.6, -2.9] });
    // PENAS-LÂMINA: 2 lâminas LARGAS (3,5–4 u) que nascem no tufo (u 11), descem além da mão abrindo para FORA (para
    // cima no T) e voltam na ponta; creme, com 1 px verde só na beira de fora de cada uma (ficha), raiz meio tom.
    // (1ª: lâminas de 2–3 u com beira verde e meio tom alternados liam FITA LISTRADA)
    G(`laminas_${l}`, `cotovelo_${l}`, [s * (X0 + 12), YB, 0]);
    const LAM = [
      [[11, 39.4], [15, 43], [20, 46], [25, 47.2], [30, 46.4], [36, 43.6], [31, 43.2], [26, 43.4], [21, 42.4], [16, 40.2], [12, 38.4]],
      [[11.5, 38.6], [15, 40.6], [20, 42.6], [25, 43.6], [31.5, 42.4], [26, 40.8], [21, 39.8], [16, 38.8], [12.5, 37.8]],
    ];
    const dentro = (u, v, pts) => {
      let k = false;
      for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
        const [xa, ya] = pts[a], [xb, yb] = pts[b];
        if ((ya > v) !== (yb > v) && u < (xb - xa) * (v - ya) / (yb - ya) + xa) k = !k;
      }
      return k;
    };
    LAM.forEach((pts, n) => {
      const [x0, x1] = bx(10.5, 36.5), de = [x0, 37, n ? -0.3 : 0.3], tam = [x1 - x0, 11, 0];
      C(`laminas_${l}`, de, tam, (f, i, j, w, h) => {
        const x = de[0] + i + 0.5, v = de[1] + tam[1] - j - 0.5, u = Math.abs(x) - X0;
        if (!dentro(u, v, pts)) return null;
        if (!dentro(u, v + 1, pts)) return tom("cverde", 2);     // beira de fora (para cima no T) verde
        if (u < 14.5) return tom("ccreme", 2);                 // raiz (dentro do tufo)
        return tom("ccreme", n ? 1 : 0);                       // a de dentro meio tom (separa as duas)
      }, { nome: `lamina_${l}_${n + 1}`, rot: [s * (K.LAMINA_GIRO ?? 20), 0, 0], pivo: [s * (X0 + 12), YB, 0] });
    });
  }
  return Cube.all.length;
};
"ok";
