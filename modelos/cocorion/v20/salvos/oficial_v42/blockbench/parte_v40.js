// Cocórion #005 — v40: 2ª rodada de FIDELIDADE (2ª auditoria do revisor, REVISOR.md §10; dono, 23/11: "Mais uma").
// Roda depois de 'v39' e antes de 'nomes'. Medido na v39: a "cabeça alta" (0,38 da altura até o colarinho, ficha 0,31)
// vinha do PESCOÇO À MOSTRA (gola em y 35, queixo em ~39,5) — na ficha o colarinho alto cobre o pescoço — e das plumas.
//  - PLUMAS da juba mais curtas (o ponto mais alto do modelo): 2º elo 5,5 → 3,5 e 4,5 → 3;
//  - GOLA ALTA: as 4 pontas dos ombros sobem 2,8 u e abrem mais para cima (até o queixo); lapelas sobem junto;
//  - CAPA DAS COSTAS: as 3 penas em V viram 1 TRIÂNGULO branco cheio de ombro a ombro (ficha), borda serrilhada (−2);
//  - LÂMINAS mais curtas (17 / 14 / 10,5) — terminavam abaixo do joelho e largas demais embaixo;
//  - CAUDA ainda mais alta (queda 46/40/50 → 34/28/38; foice do meio 35° → 22°): leque quase horizontal de perfil;
//  - SAIA: as 2 penas da frente das coxas (as de dentro) ficam verdes → 4 pontas verdes sob a faixa, como na ficha;
//  - PÉS: dedos da frente 5,6 → 7 u (a garra escura continua no último ~30 %): o pé da ficha é grande.
window.PARTE_v40 = () => {
  const { C, tom, X } = PC, K = window.K;
  const acha = n => Cube.all.find(c => c.name === n);
  const tira = n => { const c = acha(n); if (c) { PC.pintores.delete(c.uuid); c.remove(); } };
  const estica = (c, eixo, de, ate) => { if (!c) return; c.from[eixo] = de; c.to[eixo] = ate; c.preview_controller.updateGeometry(c); };
  // ---------- PLUMAS ----------
  for (const [n, L] of [["crista_p1_1", 3.5], ["crista_p2_1", 3]]) { const c = acha(n); if (c) estica(c, 1, c.from[1], c.from[1] + L + 0.3); }
  // ---------- GOLA ALTA (recria as pontas e as lapelas da v39 mais altas) ----------
  const BR = "cbranco";
  for (const l of ["d", "e"]) for (const k of [0, 1]) { tira(`gola_aba_${l}_${k}`); tira(`gola_lapela_${l}_${k}`); }
  for (const s of [-1, 1]) {
    const l = s > 0 ? "e" : "d";
    [[-1.9, 3, 9.5, 20], [1.3, 2.6, 8.5, 12]].forEach(([z, alt, L, sobe], k) =>
      C("pescoco", [s > 0 ? 4 : -4 - L, 36.2, z], [L, alt, 0], K.penaEstreita(BR, 0, { eixo: "i", raiz: s > 0 ? "ini" : "fim" }),
        { nome: `gola_aba_${l}_${k}`, rot: [0, s * 10, s * sobe], pivo: [s * 4, 37.7, z] }));
    [[2.6, 3, 5.6, 26], [4.4, 2.6, 5, 48]].forEach(([x, larg, L, gira], k) =>
      C("pescoco", [s * x - larg / 2, 36.6 - L, -4.4], [larg, L, 0], K.penaEstreita(BR, 0, { eixo: "j", raiz: "ini" }),
        { nome: `gola_lapela_${l}_${k}`, rot: [-6, 0, -s * gira], pivo: [s * x, 36.6, -4.4] }));
  }
  // ---------- CAPA DAS COSTAS: 1 triângulo cheio de ombro a ombro, ponta para baixo ----------
  for (const l of ["d", "m", "e"]) tira(`gola_costas_${l}`);
  C("pescoco", [-8, 25, 4.38], [16, 11, 0], (f, i, j, w, h) => {
    const meia = (w / 2) * Math.pow(1 - j / h, 0.9), x = Math.abs(i + 0.5 - w / 2);
    const serra = (i + j) % 2 ? 0.5 : 0;                                           // borda serrilhada a cada pixel
    if (x > meia - serra) return null;
    const borda = x > meia - 1.5;
    return tom("rbranco", (borda ? 2 : 1) + (j > h * 0.6 ? 1 : 0));
  }, { nome: "gola_capa", rot: [6, 0, 0], pivo: [0, 36, 4.38] });
  // ---------- LÂMINAS mais curtas ----------
  const wx = K.PIV.mao[0], by = K.PIV.braco[1];
  const lamina = (comp, fora, larg, y0) => (x, y) => {
    const t = (Math.abs(x) - (wx - 1)) / comp, v = y - y0;
    if (t < 0 || t > 1) return null;
    const vc = fora * Math.pow(t, 1.6), meia = larg / 2 * (t < 0.25 ? 0.5 + 2 * t : Math.pow((1 - t) / 0.75, 0.85));
    const d = v - vc;
    if (Math.abs(d) > meia) return null;
    if (d > meia - 0.9) return tom("cverde", 3);
    if (d > meia - 1.8 && t < 0.6) return tom("cverde", 1);
    if (d < 0.9 - meia) return tom("clam", 3);
    return tom("clam", Math.abs(d) < meia * 0.35 ? 2 : 1);
  };
  const L1 = lamina(17, 9.5, 7, by - 0.5), L2 = lamina(14, 6, 5.6, by + 0.5), L3 = lamina(10.5, 3, 4.4, by + 1.2);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    tira(`laminas_${l}_plano`);
    const de = [X(s, wx - 1, wx + 17)[0], by - 4.5, -0.1];
    C(`laminas_${l}`, de, [18, 15, 0], (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + h - j - 0.5;
      return L1(x, y) || L2(x, y) || L3(x, y);
    }, { nome: `laminas_${l}_plano` });
  }
  // ---------- CAUDA ainda mais alta ----------
  for (const [n, cai] of [["cauda_pena_d0", 34], ["cauda_pena_e0", 34], ["cauda_pena_d1", 28], ["cauda_pena_e1", 28], ["cauda_pena_m0", 38], ["cauda_pena_m1", 22]]) {
    const g = Group.all.find(x => x.name === n); if (g) g.rotation[0] = -cai;
  }
  // ---------- SAIA: as penas de dentro da frente das coxas ficam verdes ----------
  for (const l of ["d", "e"]) { const c = acha(`pena_coxa_${l}_frente_0`); if (c) PC.pintores.set(c.uuid, K.penaEstreita("cverde", 0, { eixo: "j", raiz: "ini" })); }
  // ---------- PÉS: dedos da frente mais longos (a garra é a mesma fração da ponta) ----------
  for (const l of ["d", "e"]) for (const k of [0, 1, 2]) { const c = acha(`dedo_${l}_${k}`); if (c) estica(c, 2, c.from[2] - 1.4, c.to[2]); }
  return Cube.all.length;
};
"ok";
