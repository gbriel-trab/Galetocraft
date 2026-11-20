// Esporocó #003 v6 — CRINA DE PÉTALAS (v8, depois da 1ª nota do revisor: a v7 era "capuz liso com um chapéu de bobo").
//   - CABEÇA: capa fina 12 × 2 × 12, nuca 12 × 9 × 4 e 1 px de crina de cada lado do rosto (cabeça com cabelo: 12);
//   - franja recortada só na linha do cabelo e nos cantos do queixo (rosto de coração);
//   - a MECHA SOBRE O OLHO: caixa grossa 4 × 9 × 2 a 14°, cruzando o terço de fora do olho direito dela e terminando
//     em ponta abaixo do olho;
//   - TOPETE: UMA grande mecha em 3 caixas (6 × 4 × 7 na testa → 5 × 5 × 6 subindo 35° para a direita dela →
//     3 × 5 × 4 deitada) com a ponta em pétala recortada virando para baixo; uma mecha menor para a esquerda; a
//     pétala alta do meio e o perfil em planos;
//   - JUBA das costas em cascata: 12 (nuca) → 10 → 6 de largura, o último trecho caindo 10° para trás, ponta recortada;
//   - 2 mechas em S recortadas descendo pelos ombros (a esquerda dela mais comprida).
// Pintura: vermelho liso; em cada mecha 1 risco escuro e 1 filete de brilho na VERTICAL. Nada de faixa horizontal.
window.PARTE_crina = () => {
  const { G, C, X, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const T = k => tom("crina", Math.max(0, Math.min(4, k)));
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

  // ---------- a mecha sobre o olho ----------
  const mechaOlho = (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(4);
    if (f === "north") return i === 0 ? T(1) : i === w - 1 ? T(3) : T(2);     // brilho por fora, sombra junto do rosto
    return T(3);
  };
  const PONTA_OLHO = ["lbbd", ".lbd", ".bd.", "..d."];

  // ---------- topete ----------
  // perfil 16 × 11 (coluna 0 = frente): a pétala alta do meio e 2 pétalas atrás
  const PERFIL = [
    "......bb........",
    ".....lbbb.......",
    ".....lbbb...bb..",
    "....lbbbbb.lbb..",
    "....lbbbbbdbbbb.",
    "...lbbbbbbdbbbbb",
    "...lbbbbbdbbbbbb",
    "..lbbbbbbdbbbbb.",
    "..bbbbbbbbbbbbb.",
    ".bbbbbbbbbbbbb..",
    ".dddddddddddd...",
  ];
  confere(PERFIL, 16, "PERFIL");
  // pétala: placa lisa; nas faces largas a borda de um lado clara e a do outro escura (volume de pétala)
  const petala = claro => (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(3);
    if (f === "north" || f === "south") {
      const u = f === "north" ? i : w - 1 - i;
      if (u === (claro === "e" ? w - 1 : 0)) return T(1);
      if (u === (claro === "e" ? 0 : w - 1)) return T(3);
      return T(2);
    }
    return T(3);
  };
  const PONTA_MEIO = ["..bb..", ".lbbd.", "lbbbbd"];
  // gancho da grande pétala (6 × 4, linha 0 = ponta): vira para baixo na ponta de fora
  const GANCHO = ["b.....", "lb....", "lbbb..", "lbbbbd"];
  const PONTA_ESQ = [".bb..", "lbbd.", "lbbbd"];

  // ---------- juba e mechas dos ombros ----------
  const PONTA_JUBA = ["lbbbbd", ".lbbd.", "..bd..", "..d..."];
  const MECHA_LONGA = [".bbb.", "lbbbd", "lbbbd", ".lbbb", ".lbbb", "..lbb", "..lbb", ".lbbd", "lbbb.", "lbbd.", "bbd..", "bd..."];
  const MECHA_CURTA = [".bbb", "lbbd", ".lbb", ".lbb", "lbbd", "bbd.", "d..."];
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
  C("crina", [-6, 27, 0.5], [12, 9, 4], costas(-6, 36), { nome: "crina_nuca" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("crina", [X(s, 5, 6)[0], 28, -2], [1, 8, 3], mecha(3, 0), { nome: `crina_lado_${l}` });
  C("crina", [-6, 28, -7.3], [12, 8, 0], mapa(FRANJA), { nome: "crina_franja" });

  // a mecha cai 14° para fora, do alto da testa até abaixo do olho direito dela
  G("mecha_olho", "crina", [-4.5, 37, -8]);
  C("mecha_olho", [-6.5, 28, -9], [4, 9, 2], mechaOlho, { nome: "crina_mecha_olho", rot: [0, 0, 14], pivo: [-4.5, 37, -8] });
  C("mecha_olho", [-6.5, 24, -8], [4, 4, 0], mapa(PONTA_OLHO), { nome: "crina_mecha_olho_ponta", rot: [0, 0, 14], pivo: [-4.5, 37, -8] });

  G("topete", "crina", [0, 37, -3]);
  C("topete", [-4, 36, -7], [8, 2, 8], mecha(4, 0), { nome: "topete_base" });
  C("topete", [0, 35, -9], [0, 11, 16], mapa(PERFIL, true), { nome: "topete_perfil" });
  // pétala do meio: alta e a prumo (um pouco deitada para trás)
  G("topete_m", "topete", [0, 37, -3], [-8, 0, 0]);
  C("topete_m", [-3, 37, -4], [6, 6, 2], petala("d"), { nome: "topete_petala_meio" });
  C("topete_m", [-3, 43, -3], [6, 3, 0], mapa(PONTA_MEIO), { nome: "topete_petala_meio_ponta" });
  // a GRANDE pétala: deita 55° para a direita dela; a ponta em gancho vira mais 60° para baixo
  G("topete2", "topete", [-2, 37, -5], [0, 0, -55]);
  C("topete2", [-5, 37, -6], [6, 7, 2], petala("d"), { nome: "topete_petala_grande" });
  G("topete3", "topete2", [-2, 44, -5], [0, 0, -60]);
  C("topete3", [-5, 44, -5], [6, 4, 0], mapa(GANCHO), { nome: "topete_gancho" });
  // a pétala menor, 55° para a esquerda dela
  G("topete_e", "topete", [2, 37, -2], [0, 0, 55]);
  C("topete_e", [0, 37, -3], [5, 4, 2], petala("e"), { nome: "topete_petala_esq" });
  C("topete_e", [0, 41, -2], [5, 3, 0], mapa(PONTA_ESQ), { nome: "topete_petala_esq_ponta" });

  // juba das costas: presa ao corpo; cai 6° para trás e o último trecho mais 10°
  G("juba", "corpo", [0, 28, 3], [6, 0, 0]);
  C("juba", [-5, 19, 2.5], [10, 9, 3], costas(-5, 28), { nome: "juba_meio" });
  G("juba2", "juba", [0, 20, 4], [10, 0, 0]);
  C("juba2", [-3, 13, 3.5], [6, 7, 2], costas(-3, 20), { nome: "juba_baixo" });
  C("juba2", [-3, 9, 5.5], [6, 4, 0], mapa(PONTA_JUBA), { nome: "juba_ponta" });
  // mechas em S descendo pelos ombros, deitadas sobre a frente das asas
  G("mecha_e", "corpo", [6, 26, -7.6], [14, 0, 0]);
  C("mecha_e", [4, 14, -7.6], [5, 12, 0], mechaOmbro(MECHA_LONGA, 1), { nome: "mecha_e" });
  G("mecha_d", "corpo", [-6, 26, -7.6], [14, 0, 0]);
  C("mecha_d", [-8, 19, -7.6], [4, 7, 0], mechaOmbro(MECHA_CURTA, -1), { nome: "mecha_d" });
  return Cube.all.length;
};
"ok";
