// Cocórak v20 — ASAS (parte 4/6). Na ficha as asas estão FECHADAS nos lados do corpo (douradas, com o redemoinho roxo,
// ponta das rêmiges atrás e embaixo). Regra do Estudo 6: a GEOMETRIA é aberta (asa na horizontal, em T, como as aves
// do Cobblemon) e quem fecha a asa é a animação idle.
// Coordenadas da asa ABERTA: d = distância ao ombro (|x| − ax; fechada vira ALTURA, d 0 no ombro y 38), y = grossura
// (fechada vira para FORA), z = fundo (frente −z, trás +z).
//
// v26 — dono: "foco maior nas asas"; revisor (asas 5): de lado a asa era um RETÂNGULO 27 × 20 colado no flanco e de
// frente duas tábuas. Na ficha de perfil e de 3/4 a asa fechada é uma GOTA: larga no ombro, afinando para trás e para
// baixo, em 3 camadas de penas com as pontas para trás/baixo, e o redemoinho corre em DIAGONAL (gancho no alto, perto
// do ombro, e o traço descendo para a ponta). Receita:
//   ▸ núcleo em gota: cobertura 13 × 3,5 × 22 (z −14 → 8) + ponta 5 × 3,5 × 12 encostada na beira de TRÁS + bojo
//     14 × 1,5 × 17; grossura de frente 5 (era 7) e pivô 1 u para dentro (x 17);
//   ▸ 3 CAMADAS de penas em plano por cima, cada uma 3 u mais para baixo e para trás que a de cima: coberteiras do ombro
//     (pontas de 3), secundárias (pontas de 4), rêmiges (pontas de 5, saem 5 u abaixo do núcleo) + 3 penas longas em
//     leque ±8°; contorno serrilhado com 1 px escuro, sombra de 1 px sob a beira de cada camada, pontas claras;
//   ▸ o idle fecha a 84° (a base abre ~2 u para fora, como os tufos da ficha de frente) e varre a asa 12° para trás
//     (a ponta passa ~4 u atrás da vertical do ombro).
window.PARTE_asas = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  const [ax, ay, az] = K.PIV.asa;
  // --- camadas: [d de cima, d onde começam as pontas, fundo da ponta, z0, z1, nº de pontas, y (para fora)]
  const CAM = [
    { nome: "coberteiras", d0: 0, dE: 8, T: 3, z0: -13, z1: 7, n: 3, y: ay + 5.9 },
    // v44 — dono (limpa): sem a camada do meio
    { nome: "remiges", d0: 9, dE: 18, T: 5, z0: -3, z1: 14, n: 4, y: ay + 5.1 },   // v30 — revisor: rêmiges 3 u mais para trás (a ponta sai junto da coxa)
  ];
  // contorno de uma camada no plano (d, z): dentro até a ponta em V
  const ponta = (L, d, z) => {
    if (z < L.z0 || z >= L.z1 || d < L.d0) return false;
    const p = (((z - L.z0) / ((L.z1 - L.z0) / L.n)) % 1 + 1) % 1;
    return d < L.dE + L.T * (1 - Math.abs(2 * p - 1));
  };
  // redemoinho em diagonal: o traço sobe da ponta (d 17, z 7) até o ombro-frente e enrola num gancho de ~7 × 7
  const TR = [[17, 7, 1.0], [14.5, 4.5, 1.5], [12, 2, 1.9], [9.5, -0.5, 2.2], [7.5, -3, 2.2]];   // v37 — revisor: traço de 4 px
  for (let k = 0; k <= 9; k++) {   // espiral: centro (4.5, −7.5), raio 3,4 → 1,2, girando 300°
    const a = (-30 - k * 30) * Math.PI / 180, r = 4.2 - k * 0.3;   // v37: gancho maior (~9 px)
    TR.push([4.5 + r * Math.cos(a) * 1.0, -7.5 - r * Math.sin(a) * 1.0, 2.1 - k * 0.1]);
  }
  const noTraco = (d, z) => {
    for (let k = 0; k + 1 < TR.length; k++) {
      const [ad, azz, ar] = TR[k], [bd, bz, br] = TR[k + 1], dd = bd - ad, dz = bz - azz;
      const t = Math.max(0, Math.min(1, ((d - ad) * dd + (z - azz) * dz) / (dd * dd + dz * dz)));
      if (Math.hypot(d - ad - t * dd, z - azz - t * dz) <= ar + t * (br - ar)) return true;
    }
    return false;
  };
  const roxo = K.marca(noTraco);
  // tom-base da asa pelo comprimento: claro no ombro (0,6) → 2,2 embaixo; a beira da frente 0,4 mais clara
  const base = (d, z) => 0.6 + Math.max(0, d) / 24 * 1.6 - (z < -11 ? 0.4 : 0);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const osso = `asa_${l}`;
    G(osso, "corpo", [s * ax, ay, az]);
    // (d, z) de um texel na face de cima de um cubo da asa. ATENÇÃO (v26): a lib espelha o x (x do script = −x do
    // Blockbench) e na face de cima o u cresce com o x do Blockbench: o texel i fica em x = de + (w − 1 − i). Até a v25
    // o degradê e o redemoinho da asa estavam ao contrário (cada caixa espelhada em torno do próprio centro).
    const dz = (de, i, j, w) => [Math.abs(de[0] + (w - 1 - i) + 0.5) - ax, de[2] + j + 0.5];
    // núcleo: a face de fora (up) leva o degradê e o traço; as outras, mechas 1 tom abaixo; a fileira que encosta no
    // flanco, sombra (tom 4)
    const nucleo = (de, comS = false, fim = 99) => (f, i, j, w, h) => {
      let [d, z] = dz(de, i, j, w);
      // v42 — revisor: a borda de BAIXO da asa fechada era reta (painel); serra de 2/3 px com 2 px de sombra acima
      if (f === "up" && fim < 99) {
        const dente = Math.floor((z + 20) / 2) % 2 ? 3 : 2, falta = fim - d;
        if (falta < dente) return tom("kouro", 4);
        if (falta < dente + 2) return tom("kouro", 3);
      }
      if (f === "north") d = Math.abs(de[0] + i + 0.5) - ax;            // frente: u cresce para −x do Blockbench
      if (f === "south") d = Math.abs(de[0] + (w - 1 - i) + 0.5) - ax;
      if (f === "up") {
        const r = roxo(d, z); if (r) return r;
        return K.mecha("kouro", base(d, z) + (z > 5 ? 0.8 : 0), d, z * 2, i, j, 6, 6);
      }
      if (f === "down") return tom("kouro", 3);
      if (f === "north" || f === "south") {
        if (j >= h - 1) return tom("kouro", 4);
        // v39 — revisor + ficha de FRENTE (marcas roxas curvas nos dois flancos): de frente, o flanco que aparece é a
        // beira da frente da asa fechada; um "S" roxo de ~3 px × 9 (d 4–13), com contorno
        // v40 — revisor: o S passava por peças em profundidades diferentes (pedaços soltos no 3/4): só na face da FRENTE
        // da cobertura (d 3–9, a que fica mais à frente)
        // v41 — revisor: só na cobertura (6 px) o S ficou fino e sumia de frente; volta a faixa da v39 (d 4–13) na
        // cobertura e no meio (sem o bojo nem o ombro, que davam os pedaços soltos)
        if (f === "north" && comS && d >= 4 && d <= 13) {
          const meio = 1.6 + 1.1 * Math.sin(2 * Math.PI * (d - 4) / 9), dist = Math.abs(j + 0.5 - meio);
          if (dist < 0.9) return tom("kroxo", 2);
          if (dist < 1.5) return tom("kroxo", 4);
        }
        return K.mecha("kouro", base(d, z) + (f === "north" ? 0.8 : 1.4), d, j * 3, i, j, 6, 6);
      }
      return tom("kouro", 3);
    };
    const N = (nome, de, tam) => C(osso, de, tam, nucleo(de, nome === "cobertura" || nome === "meio"), { nome: `asa_${l}_${nome}` });
    // gota de lado: a beira de TRÁS fica reta (z 8) e a da frente recua a cada trecho (−14 → −10 → −5): larga no
    // ombro, estreita embaixo — 3 trechos ao longo do comprimento (não é pilha: cada um continua o outro)
    // v39 — revisor: o canto de cima da frente (no ombro) era quina reta; chanfro de 3 u (o trecho do ombro começa em z −11)
    N("ombro", [X(s, ax, ax + 3)[0], ay, -11], [3, 3.5, 19]);
    N("cobertura", [X(s, ax + 3, ax + 9)[0], ay, -14], [6, 3.5, 22]);
    N("meio", [X(s, ax + 9, ax + 14)[0], ay, -10], [5, 3.5, 18]);
    C(osso, [X(s, ax + 14, ax + 18)[0], ay, -5], [4, 3.5, 13], nucleo([X(s, ax + 14, ax + 18)[0], ay, -5], false, 18), { nome: `asa_${l}_ponta` });
    N("bojo", [X(s, ax + 1, ax + 13)[0], ay + 3.5, -10], [12, 1.5, 16]);
    // camadas em plano (de baixo para cima: rêmiges, secundárias, coberteiras por cima)
    CAM.forEach((L, k) => {
      const de = [X(s, ax + L.d0, ax + L.dE + L.T)[0], L.y, L.z0], tam = [L.dE + L.T - L.d0, 0, L.z1 - L.z0];
      const cima = CAM.slice(0, k);                              // camadas POR CIMA desta (sombra projetada)
      const pintor = (f, i, j, w) => {
        const [d, z] = dz(de, i, j, w);
        if (!ponta(L, d, z)) return null;
        if (f === "down") return tom("kouro", 3);
        const r = roxo(d, z); if (r) return r;
        // sombra de 1 px logo abaixo da beira da camada de cima
        if (cima.some(U => !ponta(U, d, z) && ponta(U, d - 1, z))) return tom("kouro", 4);
        const borda = !ponta(L, d + 1, z) || !ponta(L, d, z + 1) || !ponta(L, d, z - 1);
        if (d >= L.dE - 0.5) return borda ? tom("kouro", 3) : tom("kcreme", d > L.dE + 1 ? 1 : 2);   // v30: pontas CREME claras, contorno escuro
        if (z >= L.z1 - 1) return tom("kouro", 3);              // beira de trás
        return K.mecha("kouro", base(d, z) + k * 0.6, d, z * 2, i, j, 6, 6);   // v30: camadas mais separadas pela luz (0,3 → 0,6 tom)
      };
      C(osso, de, tam, pintor, { nome: `asa_${l}_${L.nome}` });
    });
    // 3 penas longas: as pontas maiores das rêmiges, em leque (±8°), saindo atrás perto da coxa
    const penaLonga = (w, h) => { const P = new PC.Des(w, h); P.lingua([s > 0 ? w - 0.3 : 0.3, h / 2], [s > 0 ? 0.4 : w - 0.4, h / 2], h * 0.95, { rampa: "kouro", tons: [3, 2, 1, 0], sombra: 1, perfil: "folha" }); return P.pintor(); };
    if (false) [[5, 11, -8], [7.5, 12, 0], [10, 11.5, 8]].forEach(([z0, comp, giro], k) =>   // v44: sem as 3 penas longas
      C(osso, [X(s, ax + 13, ax + 13 + comp)[0], ay + 5.0, z0 - 1.5], [comp, 0, 3], penaLonga(comp, 3),
        { nome: `asa_${l}_pena_${k}`, rot: [0, giro * s, 0], pivo: [s * (ax + 13), ay + 5.0, z0] }));
  }
  return Cube.all.length;
};
"ok";
