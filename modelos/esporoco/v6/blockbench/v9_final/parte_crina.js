// Esporocó #003 v6 — CRINA DE PÉTALAS (v9, depois da 2ª nota do revisor: "cabelo liso em tábuas").
//   - CABEÇA: capa fina 12 × 2 × 12 e nuca 12 × 8 × 4 (cabeça com cabelo: 12 de largura);
//   - CORTINAS laterais 1 × 11 × 3 abrindo 12° para fora embaixo, cada uma com 2 pontas recortadas virando para
//     fora em alturas diferentes: a crina fica mais larga na altura do ombro (~17) que na cabeça;
//   - franja recortada só na linha do cabelo e nos cantos do queixo (rosto de coração);
//   - a MECHA SOBRE O OLHO em S: 2 trechos afinando (4 × 5 × 2 a 20° e 3 × 5 × 2 voltando) e a ponta recortada;
//     cobre só o terço de fora do olho direito dela;
//   - TOPETE em 3 PÉTALAS recortadas (planos em profundidades diferentes): a do meio em chama (base 5, altura 10,
//     a ponta dobrando para um lado), a GRANDE em folha deitada 55° para a direita dela com a ponta em gancho, a
//     menor em folha 50° para a esquerda; mais o plano de perfil e um calombo de base;
//   - JUBA das costas em cascata: 12 (nuca) → 10 → 6 de largura, o último trecho caindo 10° para trás, ponta recortada;
//   - 1 mecha longa em S recortada descendo pelo ombro esquerdo dela.
// Pintura de pétala: nervura clara no meio, borda escura. Nas massas, 1 risco escuro e 1 filete de brilho na vertical.
window.PARTE_crina = () => {
  const { G, C, X, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const T = k => tom("crina", Math.max(0, Math.min(4, k)));
  // c = nervura/brilho, l = borda clara, b = base, d = borda escura, e = sombra funda
  const cor = ch => ch === "c" ? T(0) : ch === "l" ? T(1) : ch === "d" ? T(3) : ch === "e" ? T(4) : T(2);
  const mapa = (M, lado, espelho) => (f, i, j, w, h) => {
    let c = lado ? col(f, i, w) : i;
    if (espelho) c = w - 1 - c;
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };
  const confere = (M, n, nome) => M.forEach((l, k) => { if (l.length !== n) throw new Error(nome + " linha " + k + " tem " + l.length); });

  // massa de mechas: a cada `per` colunas, 1 risco escuro e, ao lado, 1 filete de brilho
  const mecha = (per = 4, fase = 0) => (f, i, j, w, h) => {
    if (f === "down") return T(4);
    const k = (((i + fase) % per) + per) % per;
    if (f === "up") return k === per - 1 ? T(3) : T(2);
    if (k === per - 1) return T(3);
    if (k === 0 && j > 0 && j < h - 1) return T(1);
    return T(2);
  };
  // costas: mechas pelo x do MUNDO (continuam de uma peça para a outra), em S (a separação anda 1 px a cada 4 px)
  const costas = (x0, y1) => (f, i, j, w, h) => {
    if (f === "down") return T(4);
    if (f === "up") return T(2);
    if (f !== "south") return i === w - 1 ? T(3) : T(2);
    const y = y1 - j - 0.5;
    const k = (x0 + w - 1 - i + 40 + (Math.floor(y / 4) % 2)) % 5;
    if (k === 4) return T(3);
    if (k === 0) return T(1);
    return T(y < 18 ? 3 : 2);                                         // a ponta da juba escurece
  };
  // cortina: 1 px de espessura; de fora, brilho na frente e sombra atrás
  const cortina = (f, i, j, w, h) => {
    if (f === "down") return T(4);
    if (f === "up") return T(2);
    if (f === "north") return T(1);
    if (f === "south") return T(3);
    const k = col(f, i, w);
    return T(k === 0 ? 1 : k === w - 1 ? 3 : 2);
  };

  // ---------- franja: 12 × 8 (coluna 0 = x −6, o lado direito dela; coluna c = coluna c − 1 do rosto) ----------
  const FRANJA = [
    "bbbbbddbbbbb",
    "b....dd....b",
    "b..........b",
    "b..........b",
    "b..........b",
    "bd........db",
    "bbd......dbb",
    "bbbd....dbbb",
  ];
  confere(FRANJA, 12, "FRANJA");
  // painel de mecha da cortina (coluna 0 = junto do pescoço): alarga, varre para fora e termina em ponta
  const PAINEL_F = ["bb..", "bbd.", "bbd.", "bcbd", "bcbd", "bcbd", "bcbd", "bcbd", ".bcd", ".bcd", ".bcd", ".bbd", "..bd", "..bd", "...d"];
  const PAINEL_T = ["bb..", "bbd.", "bcbd", "bcbd", "bcbd", "bcbd", ".bcd", ".bcd", ".bcd", ".bbd", "..bd", "..bd", "...d"];

  // ---------- a mecha sobre o olho ----------
  const mechaOlho = (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(4);
    if (f === "north") return i === 0 ? T(1) : i === w - 1 ? T(3) : (w > 3 && i === 1) ? T(0) : T(2);   // nervura clara
    return T(3);
  };
  const PONTA_OLHO = ["lbd", "lb.", "b.."];                           // vira para fora (coluna 0 = x menor = fora, no lado direito dela)

  // ---------- topete ----------
  // perfil 20 × 11 (coluna 0 = frente): a pétala alta do meio e 2 pétalas varrendo para trás (a última passa da nuca)
  const PERFIL = [
    "......bb............",
    ".....lbbb...........",
    ".....lbbb....bb.....",
    "....lbbbbb..lbbb....",
    "....lbbbbbd.lbbb..b.",
    "...lbbbbbbdlbbbb.lb.",
    "...lbbbbbbdbbbbbdbbb",
    "..lbbbbbbdbbbbbbdbbb",
    "..bbbbbbbbbbbbbdbbb.",
    ".bbbbbbbbbbbbbbbbb..",
    ".ddddddddddddddd....",
  ];
  confere(PERFIL, 20, "PERFIL");
  // pétala do MEIO em chama (5 × 10): afina 5 → 1 e a ponta dobra para a esquerda dela
  // v9b: 7 de largura, vermelho liso com contorno escuro (d) e 1 nervura clara (c)
  const CHAMA = [".....dd", "....dbd", "...dbbd", "...dbbd", "..dbcbd", "..dbcbd", ".dbbcbd", "dbbbcbd", "dbbbcbd", "dbbbcbd"];
  // GRANDE pétala em folha (7 × 11, linha 0 = ponta): 4 px na raiz, 7 no meio, ponta em gancho
  const FOLHA_G = ["dd.....", "dbd....", "dbbd...", "dbbbd..", "dbbcbd.", "dbbcbbd", "dbbcbbd", "dbbcbbd", ".dbcbbd", ".dbcbd.", "..dcbd."];
  // pétala menor em folha (6 × 8), a ponta para o outro lado
  const FOLHA_P = ["....dd", "...dbd", "..dbbd", ".dbcbd", "dbbcbd", "dbbcbd", ".dbcbd", ".dbcd."];
  confere(CHAMA, 7, "CHAMA"); confere(FOLHA_G, 7, "FOLHA_G"); confere(FOLHA_P, 6, "FOLHA_P");

  // ---------- juba e mecha do ombro ----------
  const PONTA_JUBA = ["lbbbbd", ".lbbd.", "..bd..", "..d..."];
  const MECHA_LONGA = [".bbb.", "lbbbd", "lbcbd", ".lcbb", ".lcbb", "..lcb", "..lcb", ".lcbd", "lbcb.", "lbbd.", "bbd..", "bd..."];
  const mechaOmbro = (M, s) => (f, i, j, w, h) => {
    const c = s > 0 ? i : w - 1 - i;                                  // coluna 0 = junto do pescoço
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 13, 0]);
  G("cabeca", "corpo", [0, 28, -3]);
  G("crina", "cabeca", [0, 36, -2]);
  C("crina", [-6, 35, -7.5], [12, 2, 12], mecha(4, 1), { nome: "crina_capa" });
  C("crina", [-6, 27, 0.5], [12, 8, 4], costas(-6, 35), { nome: "crina_nuca" });
  C("crina", [-6, 28, -7.3], [12, 8, 0], mapa(FRANJA), { nome: "crina_franja" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    // cortina: abre 12° para fora; 2 pontas recortadas em alturas diferentes (a de trás 2 px mais alta)
    const c = `cortina_${l}`;
    G(c, "crina", [5.5 * s, 36, -1], [0, 0, -12 * s]);
    C(c, [X(s, 5, 6)[0], 24, -2.5], [1, 11, 3], cortina, { nome: `crina_lado_${l}` });
    C(c, [X(s, 5, 9)[0], 20, -2.6], [4, 15, 0], mapa(PAINEL_F, false, s < 0), { nome: `crina_lado_${l}_painel_f` });
    C(c, [X(s, 5, 9)[0], 22, 0.6], [4, 13, 0], mapa(PAINEL_T, false, s < 0), { nome: `crina_lado_${l}_painel_t` });
  }

  // a mecha sobre o olho: nasce no topete, cai 20° para fora e volta 28° (S), terminando em ponta
  G("mecha_olho", "crina", [-4, 36, -8], [0, 0, 20]);
  C("mecha_olho", [-6, 31, -9], [4, 5, 2], mechaOlho, { nome: "crina_mecha_olho" });
  G("mecha_olho2", "mecha_olho", [-4, 31, -8], [0, 0, -28]);
  C("mecha_olho2", [-5.5, 26, -9], [3, 5, 2], mechaOlho, { nome: "crina_mecha_olho_2" });
  C("mecha_olho2", [-5.5, 23, -8], [3, 3, 0], mapa(PONTA_OLHO), { nome: "crina_mecha_olho_ponta" });

  G("topete", "crina", [0, 37, -3]);
  C("topete", [-4, 36, -7], [8, 2, 8], mecha(4, 0), { nome: "topete_base" });
  C("topete", [0, 35, -9], [0, 11, 20], mapa(PERFIL, true), { nome: "topete_perfil" });
  // pétala do meio: chama alta, um pouco deitada para trás
  G("topete_m", "topete", [0, 36, -3], [-8, 0, 0]);
  C("topete_m", [-3.5, 36, -3], [7, 10, 0], mapa(CHAMA), { nome: "topete_petala_meio" });
  // a GRANDE pétala: folha deitada 55° para a direita dela, na frente da do meio
  G("topete2", "topete", [-2, 37, -5], [0, 0, -55]);
  C("topete2", [-5.5, 36, -5], [7, 11, 0], mapa(FOLHA_G), { nome: "topete_petala_grande" });
  // a pétala menor: folha 50° para a esquerda dela, atrás da do meio
  G("topete_e", "topete", [2, 37, -2], [0, 0, 50]);
  C("topete_e", [-1, 36, -2], [6, 8, 0], mapa(FOLHA_P), { nome: "topete_petala_esq" });

  // juba das costas: presa ao corpo; cai 6° para trás e o último trecho mais 10°
  G("juba", "corpo", [0, 28, 3], [6, 0, 0]);
  C("juba", [-5, 19, 2.5], [10, 9, 3], costas(-5, 28), { nome: "juba_meio" });
  G("juba2", "juba", [0, 20, 4], [10, 0, 0]);
  C("juba2", [-3, 13, 3.5], [6, 7, 2], costas(-3, 20), { nome: "juba_baixo" });
  C("juba2", [-3, 9, 5.5], [6, 4, 0], mapa(PONTA_JUBA), { nome: "juba_ponta" });
  // mecha longa em S descendo pelo ombro esquerdo dela, deitada sobre a frente da asa
  G("mecha_e", "corpo", [6, 26, -7.6], [20, 0, 0]);
  C("mecha_e", [4, 14, -7.6], [5, 12, 0], mechaOmbro(MECHA_LONGA, 1), { nome: "mecha_e" });
  return Cube.all.length;
};
"ok";
