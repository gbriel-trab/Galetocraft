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
    // PINTURA NO ESTILO ESTUDADO (Estudo 8 + volume do Cocórak, 27/11): cada peça do braço é pintada com o VOLUME da
    // própria caixa na pose (ovo automático, luz de cima e da frente) — degradê do alto claro à base escura, o lado com a
    // frente mais clara, passagem em traços — em vez de 1 cor chapada por face; o desenho (emblema, nós) segue o volume
    const boxV = (osso, nome, u0, u1, y0, y1, z0, z1, desenho, o = {}) => {
      const [x0, x1] = bx(u0, u1);
      return K.CP(osso, [x0, y0, z0], [x1 - x0, y1 - y0, z1 - z0], { volume: "auto", ovoEsc: o.ovoEsc ?? 1.6, gy: [41, 19, 1], localPinta: desenho }, { nome, ...o });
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
      return null;
    };
    const ombDes = (f, i, j, w, h) => { const c = verdeOmb(f, i, j, w, h); return c ? ["cbranco", f === "up" ? 0 : 0.6, true] : ["cverde", 1]; };
    boxV(`ombro_${l}`, `ombreira_${l}`, 0, 6, 34.5, 40.5, -3.25, 3.25, ombDes);
    // (tampa arredondando o lado de fora: testada e DESCARTADA — lia 2ª caixa empilhada em cima da ombreira)
    // BRAÇO (debaixo da ombreira e do tufo)
    boxV(`ombro_${l}`, `braco_${l}`, 5, 11, 35.75, 39.25, -1.75, 1.75, () => ["cverde", 1.4]);
    // COTOVELO: o tufo branco, o antebraço, a mão e as lâminas
    G(`cotovelo_${l}`, `ombro_${l}`, [s * (X0 + 11), YB, 0]);
    boxV(`cotovelo_${l}`, `tufo_${l}`, 10, 14, 35, 40, -2.5, 2.5, () => ["cbranco", 0.6]);
    // (conjunto, 27/11: antebraço 3,5 e mão 4,5 ficaram mais finos que a ficha — antebraço 4, mão 5 × 5, a medida dela)
    boxV(`cotovelo_${l}`, `antebraco_${l}`, 13.5, 17.5, 35.5, 39.5, -2, 2, () => ["cverde", 1]);
    G(`mao_${l}`, `cotovelo_${l}`, [s * (X0 + 17.5), YB, 0]);
    // MÃO (detalhes, 27/11: caixa verde lisa lia LUVA/mitene) → punho: a linha dos NÓS clara em u 20 e os dedos dobrados
    // 1 tom abaixo; no lado de fora (cima do T) 2 sulcos entre os 3 dedos
    boxV(`mao_${l}`, `mao_${l}`, 17, 22, 35, 40, -2.5, 2.5, (f, i, j, w, h) => {
      if (f === "north" || f === "south") {
        const x = f === "north" ? (s > 0 ? X0 + 17 : -(X0 + 22)) + i + 0.5 : (s > 0 ? X0 + 17 : -(X0 + 22)) + (w - 1 - i) + 0.5;
        const u = Math.abs(x) - X0;
        if (u > 19.5 && u < 20.5) return ["cverde", 0.2];   // a linha dos nós, com luz
        if (u > 20.5) return ["cverde", 1.6];               // os dedos dobrados
      }
      if (f === "up" && (j === 1 || j === 3)) {
        const x = (s > 0 ? X0 + 17 : -(X0 + 22)) + (w - 1 - i) + 0.5, u = Math.abs(x) - X0;
        if (u > 19.5) return ["cverde", 2.2];               // sulcos entre os dedos
      }
      return ["cverde", 1];
    });
    // GARRAS creme grandes (ficha: 3 garras curvas e o dedão), curvadas para DENTRO (para baixo no T), ponta escura
    // (detalhes, 27/11: creme com a ponta escura lia OSSINHO bege) → como a ficha: raiz ROSADA, corpo creme claro, ponta
    // 1 tom (a garra da ficha é clara até a ponta)
    const garra = (f, i, j, w, h) => f === "down" ? tom("ccreme", 2) : j === 0 ? tom("ccicatriz", 0)
      : tom("ccreme", f === "up" ? 0 : j >= h - 1 ? 1.4 : 0.6);
    // (1ª: 1,2 × 2,8 — de longe sumiam; a ficha tem garras grandes, quase do tamanho do dedo)
    // (animações: o giro maior aponta a garra mais para BAIXO — com 55° ainda entravam na coxa no balanço → 70°, ponta
    // para baixo com o gancho para dentro)
    [[-2.2, 0], [-0.7, 1], [0.8, 2]].forEach(([z0, n]) =>
      box(`mao_${l}`, `garra_${l}_${n + 1}`, 21.1, 22.5, 32.2, 35.8, z0, z0 + 1.4, garra, { rot: [0, 0, s * -70], pivo: [s * (X0 + 21.8), 35.8, z0 + 0.7] }));
    // dedão: na frente da mão, curvado para dentro
    box(`mao_${l}`, `garra_${l}_dedao`, 18.4, 19.8, 32.6, 35.6, -3.6, -2.2, garra, { rot: [0, 0, s * -70], pivo: [s * (X0 + 19.1), 35.6, -2.9] });
    // PENAS-LÂMINA: 2 lâminas que nascem no tufo (u 11), descem além da mão abrindo para FORA (para cima no T) e voltam
    // na ponta (foice). (1ª: lâminas de 2–3 u com beira verde e meio tom alternados liam FITA LISTRADA)
    // (rodada de detalhes, 27/11 — dono 7,5: "cada pequeno detalhe ainda tem como aprimorar"): os polígonos a 1 px/u
    // davam beira em ESCADA (degraus de 1 e 2 px misturados) e as 2 lâminas encostadas, com a beira verde de uma colada
    // na outra, liam ESCADA DE MÃO listrada creme/verde. Agora cada lâmina é DESENHADA PIXEL A PIXEL (topo e base de
    // cada coluna, degraus regulares de 2–3 px), com 1 px VAZIO entre as duas e a linha verde na beira de DENTRO
    // (côncava), como no detalhe PENAS-LÂMINA da ficha; a ponta é creme (a ponta afiada lê, não some no verde).
    G(`laminas_${l}`, `cotovelo_${l}`, [s * (X0 + 12), YB, 0]);
    // coluna c = u − 11 (u inteiro); linha = 0 em v 47,5 … 11 em v 36,5 (cima do T = para fora pendurado)
    const LAMS = [
      { c0: 0, corpo: 0,
        t: [8, 8, 7, 7, 6, 6, 5, 5, 4, 4, 3, 3, 3, 2, 2, 2, 2, 1, 1, 1, 1, 1, 1, 2, 3],
        b: [10, 10, 9, 9, 9, 9, 8, 8, 7, 7, 6, 6, 6, 5, 5, 5, 4, 4, 3, 3, 3, 2, 2, 3, 3] },
      { c0: 2, corpo: 1,
        t: [10, 10, 10, 10, 10, 10, 9, 9, 8, 8, 8, 7, 7, 7, 6, 6, 6, 7],
        b: [11, 11, 11, 11, 11, 11, 11, 11, 10, 10, 10, 9, 9, 9, 8, 7, 7, 7] },
    ];
    LAMS.forEach((lm, n) => {
      const [x0, x1] = bx(10.5, 36.5), de = [x0, 36, n ? -0.3 : 0.3], tam = [x1 - x0, 12, 0];
      C(`laminas_${l}`, de, tam, (f, i, j, w, h) => {
        const u = Math.abs(de[0] + i + 0.5) - X0, c = Math.round(u - 11) - lm.c0;
        if (c < 0 || c >= lm.t.length || j < lm.t[c] || j > lm.b[c]) return null;
        if (u < 13) return tom("ccreme", 2);                                    // raiz (dentro do tufo)
        if (j === lm.b[c] && c < lm.t.length - 1) return tom("cverde", 1);      // linha verde na beira de dentro
        if (j === lm.t[c]) return tom("ccreme", 0);                             // beira de fora com luz
        return tom("ccreme", lm.corpo);                                         // a de dentro meio tom (separa as duas)
      }, { nome: `lamina_${l}_${n + 1}`, rot: [s * (K.LAMINA_GIRO ?? 20), 0, 0], pivo: [s * (X0 + 12), YB, 0] });
    });
  }
  // RASTRO DO CORTE EM X (dono, 27/11: "ataque avançando com um corte em X usando as duas lâminas"; ficha EM RINHA: o
  // rastro verde-claro do golpe): plano na frente do peito com 2 ARCOS cruzados, grossos no meio e finos nas pontas.
  // Só aparece no golpe — scale 0 em todas as animações e 1 entre 0,55 e 0,7 s do "ataque"
  G("rastro", "cocorion", [0, 32, -11]);
  {
    // (30 × 30 não cabia na textura de 128 e dobrava a folha para 256 → 22 × 22)
    const de = [-11, 21, -11], tam = [22, 22, 0];
    const arco = (x, y, sx) => {
      // diagonal de (−10·sx, 42) a (10·sx, 22), curvada 1,8 u para cima no meio; espessura 2 no meio → 0,6 nas pontas
      const t = (x * sx + 10) / 20; if (t < 0 || t > 1) return null;
      const yc = 42 - 20 * t + 1.8 * Math.sin(Math.PI * t), d = Math.abs(y - yc), e = 0.6 + 1.4 * Math.sin(Math.PI * t);
      return d <= e ? (d <= e * 0.45 ? 0 : 1) : null;
    };
    C("rastro", de, tam, (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + tam[1] - j - 0.5;
      const a = arco(x, y, 1), b = arco(x, y, -1);
      if (a === null && b === null) return null;
      return tom("colho", Math.min(a ?? 9, b ?? 9));
    }, { nome: "rastro_x" });
  }
  return Cube.all.length;
};
"ok";
