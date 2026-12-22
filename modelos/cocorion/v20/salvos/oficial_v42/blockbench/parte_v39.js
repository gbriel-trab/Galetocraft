// Cocórion #005 — v39: FIDELIDADE À FICHA (auditoria 2D → Cobblemon do revisor, REVISOR.md §10; dono, 23/11: "muitos
// traços do original acabaram se perdendo"). Roda DEPOIS de todas as partes e antes de "nomes", só quando a sessão
// inclui 'v39'. Troca pintores e peças existentes pelo nome; as partes aprovadas ficam como estão.
// Traços A/B recuperados (ficha: frente / costas / detalhes):
//  - TRONCO: o branco da frente é uma FAIXA ESTREITA no meio (~1/3) com a REDE vermelha de cicatrizes, flancos verdes,
//    e a faixa termina em ponta sobre a cunha verde antes da faixa vermelha (o branco cobria quase toda a frente);
//  - ROSTO: o V vermelho PINTADO na cara, da testa ao bico, por cima dos olhos (a máscara da ficha; a coroa em peças fica);
//  - GOLA: as pontas brancas dos ombros viram planos DE FRENTE abrindo para os lados (eram deitados = de perfil na
//    frente); lapelas curtas abrindo; o V das costas mais largo (ficha: capa branca de ombro a ombro);
//  - LÂMINAS: 3 penas em foice (ficha: 2 grandes + 1 menor), mais curtas: terminam no joelho, não no chão;
//  - SAIA VERDE: 2 penas verdes pontudas penduradas da faixa vermelha na frente (+2 peças);
//  - CICATRIZ do rosto de volta na pena da têmpora (sumiu coberta na v37);
//  - CAUDA: o leque sai mais alto (queda 58/50/62 → 46/40/50).
window.PARTE_v39 = () => {
  const { C, tom, X } = PC, K = window.K;
  const acha = n => Cube.all.find(c => c.name === n);
  const tira = n => { const c = acha(n); if (c) { PC.pintores.delete(c.uuid); c.remove(); } };
  const embrulha = (n, f) => { const c = acha(n); if (!c) return; const velho = PC.pintores.get(c.uuid); PC.pintores.set(c.uuid, f(velho)); };
  const md = (a, m) => ((a % m) + m) % m;
  // ---------- TRONCO ----------
  const rb = (de, tam) => K.receita("rbranco", { de, tam, y0: 23.5, y1: 34, base: 0.3, amp: 2.2 });
  const rv = (de, tam) => K.receita("rverde", { de, tam, y0: 20, y1: 34, base: 0.6, amp: 2.4 });
  const pint = (de, tam, zona) => (f, i, j, w, h) => {
    const x = de[0] + i + 0.5, y = f === "up" ? de[1] + tam[1] : f === "down" ? de[1] : de[1] + tam[1] - j - 0.5;
    if (f === "up") return tom("cbranco", 0);
    if (f === "down") return tom("cverde", 3);
    return zona(f, x, y, i, j, w, h);
  };
  const P1 = [[-6, 27.5, -4], [12, 6.5, 8]];
  embrulha("peito", () => pint(...P1, (f, x, y, i, j, w, h) => {
    const B = () => rb(...P1)(f, i, j, w, h), V = () => rv(...P1)(f, i, j, w, h);
    const dente = Math.floor(y) % 2 ? 0.6 : 0;
    if (f === "north") {
      if (Math.abs(x) < 2.3 + (y - 27.5) * 0.3 + dente) {                              // faixa branca do peito
        const a = Math.floor(x), b = Math.floor(y);
        if (y > 28 && y < 33.6 && (md(a + b, 4) === 0 || md(a - b, 4) === 0)) return tom("ccic", 1);   // rede
        return B();
      }
      return V();
    }
    if (f === "south") return y > 30.5 + dente ? B() : V();
    return V();
  }));
  const P2 = [[-5, 23.5, -3.7], [10, 4.2, 7.4]];
  embrulha("peito_baixo", () => pint(...P2, (f, x, y, i, j, w, h) =>
    (f === "north" && Math.abs(x) < 2.3 - (27.7 - y) * 0.9) ? rb(...P2)(f, i, j, w, h) : rv(...P2)(f, i, j, w, h)));
  // ---------- ROSTO: V vermelho pintado na frente da cara (7 × 6; linha 0 = testa) ----------
  const VR = new Set(["0,0", "1,0", "5,0", "6,0", "1,1", "2,1", "4,1", "5,1", "3,2"]);
  embrulha("cabeca", velho => (f, i, j, w, h) => (f === "north" && VR.has(`${i},${j}`)) ? tom("rverm", j === 0 ? 2 : 1) : velho(f, i, j, w, h));
  // cicatriz (2 riscos de 1 px) na pena de cima da têmpora de um lado só, junto da raiz
  embrulha("pena_tempora_e_0", velho => (f, i, j, w, h) => ((i === w - 2 && j === 0) || (i === w - 3 && j === 1)) ? tom("ccic", 1) : velho(f, i, j, w, h));
  // ---------- GOLA ----------
  const BR = "cbranco";
  for (const l of ["d", "e"]) for (const k of [0, 1]) { tira(`gola_aba_${l}_${k}`); tira(`gola_lapela_${l}_${k}`); }
  for (const l of ["d", "m", "e"]) tira(`gola_costas_${l}`);
  for (const s of [-1, 1]) {
    const l = s > 0 ? "e" : "d";
    // PONTAS DOS OMBROS: planos de frente, da beira da gola para fora, a ponta subindo um pouco (ficha: colarinho alto)
    [[-1.9, 3, 9.5, 8], [1.3, 2.6, 8.5, -2]].forEach(([z, alt, L, sobe], k) =>
      C("pescoco", [s > 0 ? 4.2 : -4.2 - L, 33.6, z], [L, alt, 0], K.penaEstreita(BR, 0, { eixo: "i", raiz: s > 0 ? "ini" : "fim" }),
        { nome: `gola_aba_${l}_${k}`, rot: [0, s * 10, s * sobe], pivo: [s * 4.2, 35.1, z] }));
    // LAPELAS curtas abrindo para fora (a beira da frente do colarinho em V)
    [[2.6, 3, 4.6, 30], [4.4, 2.6, 4, 54]].forEach(([x, larg, L, gira], k) =>
      C("pescoco", [s * x - larg / 2, 34.6 - L, -4.4], [larg, L, 0], K.penaEstreita(BR, 0, { eixo: "j", raiz: "ini" }),
        { nome: `gola_lapela_${l}_${k}`, rot: [-6, 0, -s * gira], pivo: [s * x, 34.6, -4.4] }));
  }
  // V DAS COSTAS: capa de ombro a ombro (a do meio mais longa, as de fora abertas)
  for (const [x, larg, L, gira] of [[0, 4.4, 11, 0], [-6, 4, 10.5, -56], [6, 4, 10.5, 56]])
    C("pescoco", [x - larg / 2, 35 - L, 4.35], [larg, L, 0], K.penaEstreita(BR, 0, { eixo: "j", raiz: "ini" }),
      { nome: `gola_costas_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [8, 0, gira], pivo: [x, 35, 4.35] });
  // ---------- LÂMINAS: 3 penas em foice, terminando no joelho ----------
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
  const L1 = lamina(20, 11, 7, by - 0.5), L2 = lamina(16.5, 7, 5.6, by + 0.5), L3 = lamina(12.5, 3.4, 4.4, by + 1.2);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    tira(`laminas_${l}_plano`);
    const de = [X(s, wx - 1, wx + 20)[0], by - 4.5, -0.1];
    C(`laminas_${l}`, de, [21, 17, 0], (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + h - j - 0.5;
      return L1(x, y) || L2(x, y) || L3(x, y);
    }, { nome: `laminas_${l}_plano` });
  }
  // ---------- SAIA VERDE: 2 penas pontudas penduradas da faixa vermelha, na frente ----------
  for (const s of [-1, 1])
    C("corpo", [s * 1.6 - 1.6, 13.2, -4.12], [3.2, 7, 0], K.penaEstreita("cverde", 0, { eixo: "j", raiz: "ini" }),
      { nome: `saia_verde_${s > 0 ? "e" : "d"}`, rot: [-8, 0, -s * 8], pivo: [s * 1.6, 20.2, -4.12] });
  // ---------- AURÉOLA: a pena do meio 7,3 → 4,6 (cabeça + crista ocupavam 0,38 da altura contra 0,31 na ficha;
  // de costas era a "antena") ----------
  { const c = acha("crista_m_1"); if (c) { c.to[1] = c.from[1] + 4.6; c.preview_controller.updateGeometry(c); } }
  // ---------- CAUDA mais alta ----------
  for (const [n, cai] of [["cauda_pena_d0", 46], ["cauda_pena_e0", 46], ["cauda_pena_d1", 40], ["cauda_pena_e1", 40], ["cauda_pena_m0", 50]]) {
    const g = Group.all.find(x => x.name === n); if (g) g.rotation[0] = -cai;
  }
  return Cube.all.length;
};
"ok";
