// Cocórion #005 — CABEÇA + PESCOÇO, variante D: ESTILO BRAVIARY (dono, 23/11: "Não ficou muito bom, use o estilo de
// cabeça do braviary nele, e adicione pescoço também"). Construção copiada da cabeça do Braviary do Cobblemon,
// com as cores e marcas da ficha do Cocórion:
// - PESCOÇO visível: 2 caixas brancas (Braviary: neck1 + neck2) subindo da gola e inclinando para a frente;
// - CARA pequena (Braviary 6×5×6 → 7×6×7,5) com o bico GRANDE em gancho na metade de baixo (placa + cunha de cima
//   girada + gancho) e a MANDÍBULA em osso próprio;
// - olhos 2×2 em peça (verde), sobrancelha preta curta, pálpebras de piscar;
// - V VERMELHO como PENAS que nascem na raiz do bico e sobem para fora passando da testa (as penas vermelhas do
//   Braviary formam a "coroa" em V);
// - AURÉOLA branca em volta da cara: pena do meio subindo da testa, 2 laterais abertas a ±55°, leque de 3 penas em cada
//   bochecha varrendo para trás (Braviary: head_crest, head_feathers);
// - JUBA: 3 caixas em corrente varrendo para trás e para cima (Braviary: hair, hair2, hair3) com franjas de penas
//   (planos com dentes) nas beiras, terminando nas 2 PLUMAS longas da ficha (ponta subindo).
window.PARTE_cabeca_d = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  G("pescoco", "corpo", K.PIV.pescoco);
  const hexA = hx => [parseInt(hx.slice(1, 3), 16), parseInt(hx.slice(3, 5), 16), parseInt(hx.slice(5, 7), 16)];
  // v38 (revisão completa da v37, window.COCORION_V38): bico na cor da ficha (#f3b40f/#fbb605, base 6–9 % mais escura
  // e mais saturada, Estudo 8) e mais estreito (Estudo 9: ~0,43 da cabeça = 3 u, afinando 3 → 2); ponta do V vermelho
  // deitada sobre a crista (não "chifre"); juba em fileiras de penas serrilhadas + 2 tiras embaixo (Braviary: hair2
  // com tiras nas costas) no lugar dos anéis; sai a pena de baixo de cada bochecha (coberta pelas da têmpora)
  const V38 = window.COCORION_V38 === true;
  PC.RAMPA.rbico = (V38 ? ["#fcd23c", "#f6be1e", "#eaa60c", "#d48a0e", "#b26c14"] : ["#f9e06a", "#f6cf45", "#f2ba26", "#e59e14", "#c97f10"]).map(hexA);
  const RC = K.RECEITA, BR = RC ? "rbranco" : "cbranco";
  const branco = (base = 0.3, amp = 2) => RC ? K.receita("rbranco", { base, amp }) : (f) => tom("cbranco", f === "up" ? 0 : f === "down" ? 2 : 1);
  const pena = (rampa = "cbranco", base = 0, o = {}) => K.penaEstreita(rampa, base, Object.assign({ eixo: "j", raiz: "fim" }, o));
  // ---------- PESCOÇO ----------
  C("pescoco", [-2.8, 33, -3.0], [5.6, 5.5, 5.4], branco(0.8, 1.8), { nome: "pescoco_base" });
  G("pescoco2", "pescoco", [0, 38, -0.3], [12, 0, 0]);
  // v36 (dono: "diminua um pouco o pescoço"): com window.COCORION_PESCOCO_CURTO o pescoço de cima tem 2,5 em vez de
  // 5 e a cabeça inteira desce 2,5 (o pescoço à mostra acima da gola cai de ~7,5 para ~5)
  const CURTO = window.COCORION_PESCOCO_CURTO === true, DY = CURTO ? -2.5 : 0;
  C("pescoco2", [-2.3, 37.6, -2.6], [4.6, CURTO ? 2.6 : 5, 4.6], branco(0.5, 1.8), { nome: "pescoco_alto" });
  // ---------- CARA (endireitada −8° sobre o pescoço inclinado) ----------
  G("cabeca", "pescoco2", [0, 42.4, -0.3], [-8, 0, 0]);
  // frente 7 × 6: linhas y 48→42; olhos em peça em y 44–46 (linhas 2–3); pálpebra de baixo lilás na linha 4
  const FRENTE = ["wwwwwww", "wwwwwww", "wwwwwww", "wwwwwww", "LLwwwLL", "wwwwwww"];
  const LADO = new Map([["0,1", ["cesc", 3]], ["1,1", ["cesc", 3]], ["0,2", ["colho", 2]], ["1,2", ["colho", 2]], ["2,2", ["cesc", 3]],
    ["0,3", ["colho", 3]], ["1,3", ["colho", 1]], ["2,3", ["cesc", 2]], ["0,4", [BR, 4]], ["1,4", [BR, 4]]]);
  const CIC = new Set(["4,1", "5,2", "6,3"]);
  const B0 = branco(0.3, 2);
  C("cabeca", [-3.5, 42, -5.5], [7, 6, 7.5], (f, i, j, w, h) => {
    if (f === "north") return K.mapa(FRENTE, { L: [BR, RC ? 4 : 3] }, B0)(f, i, j, w, h);
    if (f === "east" || f === "west") {
      const c = f === "east" ? w - 1 - i : i, row = Math.floor(j * 6 / h), k = `${c},${row}`;
      if (LADO.has(k)) return tom(...LADO.get(k));
      if (f === "east" && CIC.has(k)) return tom("ccic", 1);
    }
    return B0(f, i, j, w, h);
  }, { nome: "cabeca" });
  // olhos 2 × 2 em peça: verde, pupila escura em cima do lado de dentro, reflexo claro embaixo
  for (const s of [-1, 1]) {
    const dentro = (i) => (s > 0 ? i === 0 : i === 1);
    C("cabeca", [X(s, 1.2, 3.2)[0], 44, -5.52], [2, 2, 0], (f, i, j) => dentro(i) ? tom("colho", j === 0 ? 4 : 1) : tom("colho", 2), { nome: `olho_${s > 0 ? "e" : "d"}` });
  }
  G("palpebras", "cabeca", [0, 45, -5.5]);
  for (const s of [-1, 1])
    C("palpebras", [X(s, 1.15, 3.25)[0], 43.95, -5.1], [2.1, 2.1, 0], (f, i, j) => j === 1 ? tom("cesc", 2) : tom(BR, 1), { nome: `palpebra_${s > 0 ? "e" : "d"}` });
  // sobrancelha preta curta descendo para o bico (olhar bravo)
  for (const s of [-1, 1])
    C("cabeca", [X(s, 0.9, 3.6)[0], 46.2, -5.85], [2.7, 0.6, 0.4], (f) => tom("cesc", f === "up" ? 2 : 3),
      { nome: `sobrancelha_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 22], pivo: [s * 3.6, 46.8, -5.7] });
  // ---------- V VERMELHO em penas (coroa do Braviary): da raiz do bico subindo para fora e passando da testa ----------
  for (const s of [-1, 1]) {
    const l = s > 0 ? "e" : "d";
    G(`v_${l}`, "cabeca", [s * 0.7, 44.6, -5.7], [-12, 0, -s * 34]);
    C(`v_${l}`, [s * 0.7 - 1.1, 44.6, -5.7], [2.2, 5.5, 0], pena(RC ? "rverm" : "cverm", 1, { ponta: 0 }), { nome: `v_${l}` });
    G(`v_${l}_ponta`, `v_${l}`, [s * 0.7, 50.1, -5.7], [V38 ? -44 : -18, 0, -s * 8]);
    C(`v_${l}_ponta`, [s * 0.7 - 0.7, 49.8, -5.7], [1.4, V38 ? 3 : 4.3, 0], pena(RC ? "rverm" : "cverm", 1, { semRaiz: true }), { nome: `v_${l}_ponta` });
  }
  // ---------- AURÉOLA branca ----------
  G("penacho", "cabeca", [0, 48, -2]);
  G("crista_m_0", "penacho", [0, 47.6, -4.4], [-30, 0, 0]);
  C("crista_m_0", [-1.3, 47.6, -4.4], [2.6, 3, 0], pena(), { nome: "crista_m_0" });
  G("crista_m_1", "crista_m_0", [0, 50.6, -4.4], [-30, 0, 0]);
  C("crista_m_1", [-1.3, 50.3, -4.4], [2.6, 7.3, 0], pena("cbranco", 0, { semRaiz: true }), { nome: "crista_m_1" });
  for (const s of [-1, 1]) {
    const l = s > 0 ? "e" : "d";
    G(`crista_lado_${l}`, "penacho", [s * 2.6, 46.6, -4.6], [-2, s * 11, s * 55]);
    C(`crista_lado_${l}`, [s * 2.6 - 1, 46.6, -4.6], [2, 3.4, 0], pena(), { nome: `crista_lado_${l}` });
    G(`crista_lado_${l}2`, `crista_lado_${l}`, [s * 2.6, 50, -4.6], [-40, 0, 0]);
    C(`crista_lado_${l}2`, [s * 2.6 - 1, 49.7, -4.6], [2, 4.3, 0], pena("cbranco", 0, { semRaiz: true }), { nome: `crista_lado_${l}2` });
    // leque da bochecha: 3 penas de lado varrendo para trás (de cima para baixo)
    G(`bochecha_${l}`, "cabeca", [s * 3.55, 43.6, -3.2], [0, 0, 0]);
    [[7, -28, 30], [6, -70, 24], [5, -112, 16]].slice(0, V38 ? 2 : 3).forEach(([L, rx, ry], k) =>
      C(`bochecha_${l}`, [s * 3.55, 43.1, -3.2 - L], [0, 2.2, L], K.penaEstreita("cbranco", 0, { eixo: "i", raiz: "fim" }),
        { nome: `bochecha_${l}_${k}`, rot: [rx, s * ry, 0], pivo: [s * 3.55, 44.2, -3.2] }));
  }
  // ---------- JUBA: 3 caixas em corrente varrendo para trás e para cima + franjas + 2 plumas longas ----------
  // v38: a divisa de cada fileira é SERRILHADA (px alternados entre 2 linhas, Estudo 8 §4) — anel reto lia "tromba"
  const serra = (f, x, y, z, i, j) => f === "down" ? null : ((j % 3 === 2 && i % 2 === 0) || (j % 3 === 0 && j > 0 && i % 2 === 1)) ? tom("rbranco", 3) : null;
  const listra = (base, amp) => RC ? K.receita("rbranco", { base, amp, extra: V38 ? serra : (f, x, y, z, i, j) => (f !== "down" && j % 3 === 2) ? tom("rbranco", 3) : null })
    : (f, i, j) => tom("cbranco", j % 3 === 2 ? 3 : f === "up" ? 0 : 1);
  const franja = K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "fim", dentes: "fim" });
  G("juba", "penacho", [0, 47.4, 0.6], [-56, 0, 0]);   // 1ª: −58/−24/−18 caía no fim (ficha: varre e a ponta sobe)
  C("juba", [-3.2, 47, -1.6], [6.4, 5, 4.4], listra(0.2, 1.6), { nome: "juba" });
  C("juba", [-3.2, 52, -1.6], [6.4, 2.6, 0], franja, { nome: "juba_franja", rot: [-18, 0, 0], pivo: [0, 52, -1.6] });
  G("juba2", "juba", [0, 51.8, 0.6], [-16, 0, 0]);
  C("juba2", [-4.2, 51.4, -1.9], [8.4, 6, 5], listra(0.4, 1.8), { nome: "juba2" });
  C("juba2", [-4.2, 57.4, -1.9], [8.4, 2.8, 0], franja, { nome: "juba2_franja", rot: [-20, 0, 0], pivo: [0, 57.4, -1.9] });
  for (const s of [-1, 1])
    C("juba2", [s * 4.2, 52.2, -1.6], [0, 4, 5], K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "fim", dentes: "ini" }),
      { nome: `juba2_lado_${s > 0 ? "e" : "d"}`, rot: [6, 0, s * 14], pivo: [s * 4.2, 54, 0.9] });
  if (V38) {   // 1 FILEIRA de pontas (Estudo 7: franja = 1 plano com as pontas recortadas) saindo das costas de juba e
    // juba2 (o lado de baixo do arco no perfil), em x = 0: dentes de serrote com a ponta para o fim da juba, quebrando o
    // contorno liso que lia "tromba". Plano de lado: i = 0 na beira de fora (+z), j = 0 no fim da corrente.
    const serrote = (f, i, j, w, h) => {
      const q = w - 1 - i, p = j % 3, lim = p === 0 ? w - 1 : p === 1 ? w - 2 : 1;
      return q > lim ? null : tom("rbranco", p === 2 ? 3 : q >= w - 2 ? 1 : 2);
    };
    [["juba", 47.2, 5, 2.8], ["juba2", 51.6, 6, 3.1]].forEach(([osso, y, alt, zf]) =>
      C(osso, [0, y, zf - 1], [0, alt, 4.6], serrote, { nome: `${osso}_pontas`, rot: [15, 0, 0], pivo: [0, y + alt / 2, zf] }));
  }
  G("juba3", "juba2", [0, 57.2, 0.6], [-8, 0, 0]);
  C("juba3", [-3.2, 56.8, -1.5], [6.4, 4, 4.2], listra(0.6, 1.6), { nome: "juba3" });
  // plumas longas da ficha na ponta da juba (ponta subindo); nomes da animação: crista_p1_0/1, crista_p2_0/1
  const corrente = (nome, pai0, raiz, guinada, elos) => {
    let pai = pai0; const [x, y0, z] = raiz; let y = y0;
    elos.forEach(([larg, L, tras], k) => {
      const g = `crista_${nome}_${k}`, ult = k === elos.length - 1;
      G(g, pai, [x, y, z], k === 0 ? [-tras, guinada, 0] : [-tras, 0, 0]);
      C(g, [x, y - (k ? 0.3 : 0), z - larg / 2], [0, L + (k ? 0.3 : 0), larg],
        K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "fim", ponta: ult ? undefined : 0, semRaiz: k > 0 }), { nome: g });
      pai = g; y += L;
    });
  };
  corrente("p1", "juba3", [-1, 60.4, 0.6], -10, [[3.4, 7, 4], [2.2, 5.5, -44]]);
  corrente("p2", "juba3", [1.2, 59.8, 1.4], 12, [[3, 6, 22], [2, 4.5, -38]]);
  // ---------- BICO grande em gancho (Braviary): placa + cunha de cima girada + gancho; MANDÍBULA própria ----------
  G("bico", "cabeca", [0, 44.4, -5.5]);
  const lado = (f) => f === "east" || f === "west";
  const pBico = (f, i, j, w, h) => f === "up" ? tom("rbico", 0) : f === "down" ? tom("rbico", 3)
    : lado(f) ? (j >= h - 1 ? tom("rbico", 4) : tom("rbico", 1 + j * 0.8)) : tom("rbico", 1 + j * 0.6);
  const bl = V38 ? 3 : 3.6, ml = V38 ? 2.4 : 2.8;   // v38: 3,6 → 3 (0,43 da cabeça), mandíbula 2,8 → 2,4
  C("bico", [-bl / 2, 43.2, -8.4], [bl, 1.3, 2.9], pBico, { nome: "bico" });
  C("bico", [-bl / 2, 44.2, -8.4], [bl, 0.9, 2.9], pBico, { nome: "bico_cunha", rot: [20, 0, 0], pivo: [0, 45.1, -5.5] });
  // v38b (2ª revisão): de frente, o topo do gancho (tom 0, o mais claro) lia "outro bloco"/"língua" sob o bico; agora
  // o gancho continua o bico: topo no tom 1, frente descendo 2 → 3, lado com a linha da boca escura
  const pGancho = V38 ? (f, i, j, w, h) => f === "up" ? tom("rbico", 1) : f === "down" ? tom("rbico", 4)
    : lado(f) ? (j >= h - 1 ? tom("rbico", 4) : tom("rbico", 2 + j * 0.6)) : tom("rbico", 2 + j * 0.8) : pBico;
  C("bico", [-1, 42.4, -10], [2, 1.9, 2.3], pGancho, { nome: "bico_gancho", rot: [34, 0, 0], pivo: [0, 44.3, -7.9] });
  G("mandibula", "bico", [0, 43.2, -5.5]);
  C("mandibula", [-ml / 2, 42.4, -8], [ml, 0.8, 2.5], (f) => tom("rbico", f === "up" ? 3 : f === "down" ? 4 : lado(f) ? 3 : 2), { nome: "mandibula" });
  if (DY) {   // desce a cabeça inteira (cubos e pivôs do osso "cabeca" e filhos), como o SUBIR_CORPO da sessão
    const desce = (g) => { g.origin[1] += DY; g.children.forEach(ch => { if (ch instanceof Group) desce(ch); else { ch.from[1] += DY; ch.to[1] += DY; ch.origin[1] += DY; } }); };
    desce(Group.all.find(g => g.name === "cabeca"));
  }
  return Cube.all.length;
};
"ok";
