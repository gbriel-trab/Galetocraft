// Cocórion #005 — PENAS (Estudo 7) por cima da v34 (dono, 23/11: "com base no nosso estudo detalhado sobre as penas,
// coloque as penas no modelo atual"). Regras do estudo: pena que FAZ SILHOUETA vira plano ESTREITO (1 plano = 1 pena,
// cheio, recorte de 1–2 px na ponta, faixas ao longo, raiz 1 tom mais escura, sem contorno), em LEQUES de 2–3; o corpo
// fica só na pintura. Crista, juba, gola e cauda já seguem o estudo; aqui entram as que faltavam:
//  - PESCOÇO (a "gola" do galo): leque de 3 penas penduradas atrás e 1 de cada lado, do alto do pescoço descendo
//    sobre ele (o pescoço deixa de ser um pilar liso);
//  - BRAÇOS: tufo de 2 penas saindo do cotovelo e 1 no punho (na pose do jogo apontam para fora), como na ficha;
//  - COXAS: saia de 4 penas pontudas penduradas da beira de baixo da coxa (2 na frente, 1 de fora, 1 atrás).
// Roda DEPOIS de cabeca_d, bracos e pernas (os ossos já existem; G devolve o osso existente).
window.PARTE_penas = () => {
  const { G, C, tom, X } = PC, K = window.K;
  const BR = K.RECEITA ? "rbranco" : "cbranco";
  const desce = K.penaEstreita(BR, 0, { eixo: "j", raiz: "ini", ponteira: 2 });     // pendurada: raiz em cima
  const sobe = K.penaEstreita(BR, 0, { eixo: "j", raiz: "fim", ponteira: 2 });      // em pé: raiz embaixo
  // ---------- PESCOÇO: penas da gola do galo ----------
  // o alto do pescoço e a base da cabeça lidos dos cubos (v36: pescoço mais curto, cabeça 2,5 mais baixa)
  const topo = Cube.all.find(c => c.name === "pescoco_alto").to[1] - 0.2;            // 42,4 (v35) ou 39,9 (v36)
  const k = Math.min(1, (topo - 37.4) / 5);                                           // penas encolhem com o pescoço
  for (const [x, larg, L, gira] of [[0, 2.6, 6, 0], [-1.8, 2.4, 5.4, -22], [1.8, 2.4, 5.4, 22]])
    C("pescoco2", [x - larg / 2, topo - Math.max(3.6, L * k), 2.08], [larg, Math.max(3.6, L * k), 0], desce,
      { nome: `pena_pescoco_tras_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [10, 0, gira], pivo: [x, topo, 2.08] });
  for (const s of [-1, 1])
    C("pescoco2", [s * 2.38, topo - Math.max(3.4, 5.2 * k), -1.6], [0, Math.max(3.4, 5.2 * k), 2.6], desce,
      { nome: `pena_pescoco_lado_${s > 0 ? "e" : "d"}`, rot: [8, 0, -s * 14], pivo: [s * 2.38, topo, -0.3] });
  // v36 — GARGANTA (ficha: penas brancas pontudas sob o bico descendo pela garganta; no 3D a frente do pescoço era um
  // pilar liso): leque de 3 penas estreitas penduradas da base da cabeça, por trás da mandíbula, sobre a frente do pescoço
  if (window.COCORION_GARGANTA === true) {
    const cab = Cube.all.find(c => c.name === "cabeca"), yb = cab.from[1] + 0.3;     // base da cabeça
    for (const [x, larg, L, gira] of [[0, 2.8, 4.6, 0], [-1.9, 2.4, 3.8, 20], [1.9, 2.4, 3.8, -20]])
      C("cabeca", [x - larg / 2, yb - L, -4.2], [larg, L, 0], desce,
        { nome: `pena_garganta_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [16, 0, gira], pivo: [x, yb, -4.2] });
  }
  // v37 (dono: "na base do pescoço dele, e nas laterais da cabeça e a parte que liga a crista dele") — liga com
  // window.COCORION_PENAS_CABECA. Medidas lidas dos cubos (cabeça e pescoço já na posição final).
  if (window.COCORION_PENAS_CABECA === true) {
    const cab = Cube.all.find(c => c.name === "cabeca"), pb = Cube.all.find(c => c.name === "pescoco_base");
    const hy0 = cab.from[1], hy1 = cab.to[1], hx = (cab.to[0] - cab.from[0]) / 2, hz0 = cab.from[2], hz1 = cab.to[2];
    const deLado = K.penaEstreita(BR, 0, { eixo: "i", raiz: "fim", ponteira: 2 });   // pena de lado: raiz na frente
    // LATERAIS DA CABEÇA: 2 penas por lado atrás do olho, em camadas, varrendo para trás até a base da juba
    // v38 (window.COCORION_V38, revisão: máscara do Estudo 4 + "delineador" da ficha): a beira de baixo da pena de cima
    // fica escura (cesc) da raiz, junto do canto do olho, até ~1/3 da ponta, 2 px na raiz e 1 px depois: o traço do olho
    // continua para trás e sobe com a pena, e o rosto ganha o escuro que faltava de longe
    // v38b (2ª revisão: "de perfil a ponta vira um bloco escuro solto"): traço mais curto (da raiz até a metade) e
    // só 1 px de engrossamento, colado no olho, terminando em ponta
    const delineador = (f, i, j, w, h) => ((j === h - 1 && i >= Math.floor(w * 0.5)) || (j === h - 2 && i === w - 1))
      ? tom("cesc", j === h - 1 ? 2 : 3) : deLado(f, i, j, w, h);
    for (const s of [-1, 1]) {
      const l = s > 0 ? "e" : "d";
      [[hy0 + 3.6, 2.4, 6.2, 12, -16], [hy0 + 2.0, 2.0, 5.2, 18, -6]].forEach(([y, alt, L, abre, sobe_], k) =>
        C("cabeca", [s * (hx + 0.06), y, hz0 + 2.6], [0, alt, L], (window.COCORION_V38 === true && k === 0) ? delineador : deLado,
          { nome: `pena_tempora_${l}_${k}`, rot: [sobe_, s * abre, 0], pivo: [s * (hx + 0.06), y + alt / 2, hz0 + 2.6] }));
    }
    // LIGAÇÃO DA CRISTA: leque de 3 penas deitadas para trás sobre o alto da cabeça, cobrindo a base da juba
    for (const [x, larg, L, gira] of [[0, 3, 5.4, 0], [-2.2, 2.6, 4.8, -10], [2.2, 2.6, 4.8, 10]])
      C("cabeca", [x - larg / 2, hy1 - 0.3, hz0 + 3.2], [larg, L, 0], sobe,
        { nome: `pena_nuca_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [-62, 0, gira], pivo: [x, hy1 - 0.3, hz0 + 3.2] });
    // BASE DO PESCOÇO: colar de 6 penas saindo do pescoço logo acima da gola, abrindo para fora sobre ela
    const ny = pb.to[1] - 1.2, nx = (pb.to[0] - pb.from[0]) / 2, nz0 = pb.from[2], nz1 = pb.to[2];
    for (const [x, z, f] of [[-1.5, nz0 - 0.05, -1], [1.5, nz0 - 0.05, -1], [-1.5, nz1 + 0.05, 1], [1.5, nz1 + 0.05, 1]])
      C("pescoco", [x - 1.3, ny - 4, z], [2.6, 4, 0], desce,
        { nome: `pena_colar_${f < 0 ? "frente" : "tras"}_${x < 0 ? "d" : "e"}`, rot: [f * 28, 0, x < 0 ? 10 : -10], pivo: [x, ny, z] });
    for (const s of [-1, 1])
      C("pescoco", [s * (nx + 0.05), ny - 4, (nz0 + nz1) / 2 - 1.4], [0, 4, 2.8], desce,
        { nome: `pena_colar_lado_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 28], pivo: [s * (nx + 0.05), ny, (nz0 + nz1) / 2] });
  }
  // ---------- BRAÇOS (geometria aberta em T ao longo de x; +y local = para FORA com o braço baixado) ----------
  const ex = K.PIV.antebraco[0], wx = K.PIV.mao[0];
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    // cotovelo: 2 penas subindo do alto do antebraço, abertas em leque (uma para a mão, outra para o ombro)
    [[ex + 0.6, 2.4, 4.4, 14, -18], [ex + 2.2, 2.2, 3.8, -10, -28]].forEach(([x, larg, L, abre, tras], k) =>
      C(`antebraco_${l}`, [s * x - larg / 2, 34.9, 0.2], [larg, L, 0], sobe,
        { nome: `pena_cotovelo_${l}_${k}`, rot: [tras, 0, s * abre], pivo: [s * x, 34.9, 0.2] }));
    // punho: 1 pena curta onde nascem as penas-lâmina
    C(`mao_${l}`, [s * (wx + 0.2) - 1, 35, 0.3], [2, 3.2, 0], sobe, { nome: `pena_punho_${l}`, rot: [-22, 0, -s * 6], pivo: [s * (wx + 0.2), 35, 0.3] });
  }
  // ---------- COXAS: saia de penas pontudas na beira de baixo do bojo (y 15) ----------
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    for (const [x, gira] of [[2.6, 6], [5.6, -8]])                                   // 2 na frente
      C(`coxa_${l}`, [s * x - 1.3, 11.2, -4.06], [2.6, 3.8, 0], desce,
        { nome: `pena_coxa_${l}_frente_${x < 4 ? 0 : 1}`, rot: [-12, 0, s * gira], pivo: [s * x, 15, -4.06] });
    C(`coxa_${l}`, [s * 8.24, 11.2, -1.4], [0, 3.8, 2.8], desce,                     // 1 de fora
      { nome: `pena_coxa_${l}_fora`, rot: [0, 0, -s * 14], pivo: [s * 8.24, 15, 0] });
    C(`coxa_${l}`, [s * 4.4 - 1.3, 11.2, 4.06], [2.6, 3.8, 0], desce,                // 1 atrás
      { nome: `pena_coxa_${l}_tras`, rot: [12, 0, -s * 6], pivo: [s * 4.4, 15, 4.06] });
  }
  return Cube.all.length;
};
"ok";
