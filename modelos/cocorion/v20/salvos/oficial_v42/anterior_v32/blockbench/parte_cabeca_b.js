// Cocórion #005 — CABEÇA, variante B do teste A/B das penas (Estudo 7). Igual à v30, só muda a CRISTA. v30 — VOLTA AO ESBOÇO (dono, 22/11: "não consigo sequer entender onde é o olho,
// a pintura está péssima, não precisaria de metade dos blocos, tinha começado tão bem no esboço"). Regras:
// - poucas peças: crânio, bico (2), bochechas (2 planos), crista (7) = 12 (a v29 tinha 30 só na cabeça);
// - o OLHO é a primeira coisa do rosto: 3 px na frente (branco por fora, íris verde, pupila), pálpebra preta de 3 px
//   em cima, lilás embaixo, FORA da área do bico (crânio 9 de largura: olho 3 | bico 3 | olho 3);
// - V vermelho fino que continua a pálpebra descendo até a raiz do bico (ficha de frente: a pálpebra preta segue no
//   traço vermelho até o bico); testa e rosto brancos lisos (a ficha tem pouca cor no rosto).
window.PARTE_cabeca_b = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  G("pescoco", "corpo", K.PIV.pescoco);
  G("cabeca", "pescoco", K.PIV.cabeca);
  // ---- CRÂNIO 9 × 7 × 7,5 (x ±4,5, y 36–43, z −4,5…3): frente 9 × 7, col 0 = x −4,5 = direita da figura ----
  // linhas: r0 y 42–43 · r1 41–42 · r2 40–41 · r3 39–40 … o bico (cols 3–5) cobre r3–r5
  // v30 b: com a pálpebra de 3 px em linha (+ o V pintado) o rosto lia ÓCULOS ESCUROS e o branco do olho sumia no
  // rosto branco. Agora o olho é uma AMÊNDOA inclinada: pálpebra preta alta por fora descendo para dentro, íris verde
  // em L sob ela (2 linhas) com a pupila no meio, branco só no canto de fora ENCOSTADO no preto. O V sai da pintura
  // (vira 2 traços planos rentes, abaixo) — testa branca entre os olhos.
  // v30 c: a amêndoa com pupila virou XADREZ verde/preto. Receita dos aprovados (Cocórrego, Cocórak, Cocórion antigo):
  // íris verde SÓLIDA 2 × 2 colada ao lado da raiz do bico + SOBRANCELHA preta em peça inclinada por cima (abaixo);
  // pálpebra de baixo lilás; branco do rosto em volta (sem branco de olho pintado, que some no rosto branco)
  const FRENTE = [
    "wwwwwwwww",
    "wwwwwwwww",
    "wGGwwwGGw",   // íris 2 × 2 (o canto de dentro de cima fica sob a ponta da sobrancelha)
    "wGDwwwDGw",   // D = verde escuro no canto de baixo de dentro (fundo do olho, olhar para a frente)
    "wLLwwwLLw",   // pálpebra de baixo lilás
    "wwwwwwwww",
    "wwwwwwwww",
  ];
  const cores = { w: ["cbranco", 0], G: ["colho", 2], D: ["colho", 3], L: ["cbranco", 3] };
  const CORES_R = { G: ["colho", 2], D: ["colho", 3], L: ["rbranco", 4] };   // receita: "w" vem do pintor de fundo
  // no lado o mesmo olho continua (não é 2º desenho): pálpebra em cima, branco e íris, fecho preto atrás
  const LADO = new Map([["0,1", ["cesc", 3]], ["1,1", ["cesc", 3]], ["2,1", ["cesc", 2]],
    ["0,2", ["colho", 2]], ["1,2", ["colho", 2]], ["2,2", ["cesc", 3]],
    ["0,3", ["colho", 3]], ["1,3", ["cbranco", 3]],
    ["0,4", ["cbranco", 3]]]);
  // uma cicatriz só no rosto (lado direito da figura, testa atrás do olho): risco fino rosa claro
  const CIC = new Set(["4,0", "5,1", "6,2"]);
  const cranio = (f, i, j, w, h) => {
    const row = Math.floor(j * 7 / h);
    // ESTUDO 8: o branco do rosto pela receita (os desenhos — olho, pálpebra — ficam como estão)
    const RB = K.RECEITA ? K.receita("rbranco", { base: 0.3, amp: 2 }) : null;
    if (f === "north") return RB ? K.mapa(FRENTE, CORES_R, RB)(f, i, j, w, h) : K.mapa(FRENTE, cores)(f, i, j, w, h);
    if (f === "east" || f === "west") {
      const c = f === "east" ? w - 1 - i : i, k = `${c},${row}`;
      if (LADO.has(k)) return tom(...LADO.get(k));
      if (f === "east" && CIC.has(k)) return tom("ccic", 1);
      return RB ? RB(f, i, j, w, h) : tom("cbranco", row > 4 ? 1 : 0);
    }
    if (RB) return RB(f, i, j, w, h);
    if (f === "down") return tom("cbranco", 2);
    return tom("cbranco", f === "up" ? 0 : 1);
  };
  C("cabeca", [-4.5, 36, -4.5], [9, 7, 7.5], cranio, { nome: "cabeca" });
  // ---- BICO: base 3 de largura colada na raiz do V, ponta em gancho para baixo ----
  G("bico", "cabeca", [0, 38.5, -4.5]);
  const bico = (f, i, j, w, h) => f === "up" ? tom("cbico", 0) : f === "down" ? tom("cbico", 3)
    : (f === "east" || f === "west") && j >= h - 1 ? tom("cbico", 4) : tom("cbico", 1);
  C("bico", [-1.5, 37, -6.5], [3, 3, 2], bico, { nome: "bico" });
  C("bico", [-1, 36.4, -8.2], [2, 2, 2], (f, i, j, w, h) => tom("cbico", f === "up" ? 1 : f === "down" ? 4 : 2),
    { nome: "bico_ponta", rot: [32, 0, 0], pivo: [0, 38.4, -6.5] });
  // ---- V VERMELHO: 2 traços planos rentes à testa (0,05 à frente), do canto da raiz do bico subindo para fora entre
  // os olhos até o alto da testa (em pixel o V de 1 px lia pontinhos/xadrez) ----
  for (const s of [-1, 1])
    C("cabeca", [X(s, 0.3, 3.3)[0], 39.9, s > 0 ? -4.55 : -4.57], [3, 0.6, 0], () => tom("cverm", 2),
      { nome: `marca_v_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 58], pivo: [s * 0.3, 39.9, s > 0 ? -4.55 : -4.57] });
  // ---- SOBRANCELHAS: régua preta inclinada por lado, alta por fora e descendo até encostar no V (olhar bravo) ----
  for (const s of [-1, 1])
    C("cabeca", [X(s, 1.3, 4.4)[0], 41.5, -4.95], [3.1, 0.8, 0.5], (f) => tom("cesc", f === "up" ? 2 : 3),
      { nome: `sobrancelha_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 24], pivo: [s * 4.4, 42.3, -4.7] });
  // ---- BOCHECHAS: 1 plano por lado, penas que terminam em pontas curtas para trás (abaixo do olho) ----
  for (const s of [-1, 1]) {
    const P = new PC.Des(8, 3);
    P.lingua([7.8, 1], [0.3, 0.9], 2.2, { rampa: "cbranco", tons: [1, 0, 0, 0], sombra: 0, perfil: "ponta" });
    P.lingua([7.8, 2.1], [1.8, 2.4], 1.8, { rampa: "cbranco", tons: [2, 1, 1, 1], sombra: 0, perfil: "ponta" });
    for (let i = 3; i < 8; i++) for (let j = 0; j < 3; j++) if (!P.get(i, j)) P.set(i, j, tom("cbranco", j === 2 ? 2 : 0));
    C("cabeca", [s * 4.54, 35.6, -3], [0, 3, 8], P.pintor(), { nome: `bochecha_${s > 0 ? "e" : "d"}`, rot: [0, 8 * s, 0], pivo: [s * 4.54, 37, -3] });
  }
  // ---- CRISTA B (Estudo 7, receita do Cobblemon): MASSA rente = 1 cubo-capuz sobre o crânio (a crista nunca fica
  // "pousada": sem os planos sobra o capuz, como no Braviary); PONTAS = planos ESTREITOS, 1 por pena, cheios, recorte de
  // 1–2 px na ponta, sem contorno: leque de 3 na testa (Combusken), 2 correntes de 3 elos que afinam varrendo para trás
  // com a ponta subindo (Pidgeot), 1 lateral por lado abrindo o contorno de frente ----
  G("penacho", "cabeca", K.PIV.penacho);
  C("penacho", [-3.5, 42.7, -3.2], [7, 1.2, 6], K.RECEITA ? K.receita("rbranco", { base: 0.6, amp: 1.2 }) :
    (f, i, j, w, h) => tom("cbranco", f === "up" ? 0 : f === "down" || f === "south" ? 2 : 1), { nome: "crista_capuz" });
  const pena = (w) => K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "fim" });
  // leque da testa: 3 penas de frente (plano z = 0), subindo e inclinando para trás, as de fora abrindo
  G("crista_m_1", "penacho", [0, 43.8, -2.6]);
  for (const [x, larg, L, lado, tras] of [[0, 3.2, 7, 0, 18], [-1.7, 2.6, 6, -26, 24], [1.7, 2.6, 6, 26, 24]])
    C("crista_m_1", [x - larg / 2, 43.8, -2.6], [larg, L, 0], pena(larg), { nome: `crista_leque_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [-tras, 0, lado], pivo: [x, 43.8, -2.6] });
  // plumas longas: correntes de planos de lado (plano x = 0) [largura z, comprimento, giro para trás relativo]
  const corrente = (nome, raiz, guinada, elos) => {
    let pai = "penacho"; const [x, y0, z] = raiz; let y = y0;
    elos.forEach(([larg, L, tras], k) => {
      const g = `crista_${nome}_${k}`, ult = k === elos.length - 1;
      G(g, pai, [x, y, z], k === 0 ? [-tras, guinada, 0] : [-tras, 0, 0]);
      // elos do meio sem ponta recortada (a pena é UMA só, a corrente só faz a curva); a raiz escura só no 1º elo
      C(g, [x, y - (k ? 0.3 : 0), z - larg / 2], [0, L + (k ? 0.3 : 0), larg],
        K.penaEstreita("cbranco", 0, { eixo: "j", raiz: "fim", ponta: ult ? undefined : 0, semRaiz: k > 0 }), { nome: g });
      pai = g; y += L;
    });
  };
  corrente("p1", [-0.6, 43.9, -0.6], -8, [[4, 6, 40], [3, 7, 38], [2, 5, -34]]);
  corrente("p2", [0.7, 43.4, 1.6], 10, [[3.6, 6, 62], [2.6, 6, 30], [1.8, 4, -28]]);
  // laterais: 1 pena de frente por lado, abrindo para fora e para trás
  // (1ª tentativa a 40°/48° lia vareta solta no 3/4: agora rente à cabeça)
  for (const s of [-1, 1])
    C("penacho", [s * 3.4 - 1.3, 43, -1.2], [2.6, 5, 0], pena(2.6), { nome: `crista_lateral_${s > 0 ? "e" : "d"}`, rot: [-32, s * 26, s * 26], pivo: [s * 3.4, 43, -1.2] });
  // NUCA: leque de 3 penas de frente na beira de trás do capuz, deitando para trás (de costas a crista lia caixa)
  for (const [x, larg, L, lado] of [[0, 3, 6, 0], [-2.2, 2.6, 5, -30], [2.2, 2.6, 5, 30]])
    C("penacho", [x - larg / 2, 43.4, 2.6], [larg, L, 0], pena(larg), { nome: `crista_nuca_${x < 0 ? "d" : x > 0 ? "e" : "m"}`, rot: [-32, 0, lado * 1.2], pivo: [x, 43.4, 2.6] });
  return Cube.all.length;
};
"ok";
