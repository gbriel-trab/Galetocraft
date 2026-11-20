// Esporocó #003 v6 — CRINA DE PÉTALAS (a maior identidade dela: 1/4 da altura fica acima da testa e, de frente,
// a crina é mais larga que o rosto dos dois lados).
// Receita da régua (crista do Cocórrego): MASSA + planos recortados cruzados.
//   - massa: capa 14 × 3 × 11 no alto da cabeça, nuca 14 × 9 × 4, 2 cortinas 3 × 10 × 5 ao lado do rosto;
//   - franja recortada na frente da testa: bico de viúva no meio e a mecha que cai sobre o olho DIREITO dela;
//   - 2 mechas recortadas que abrem para fora sobre os ombros (a esquerda dela mais comprida, como na ficha);
//   - topete: miolo em cunha + 1 plano de perfil (pétalas subindo para trás e a mecha que vira para a frente),
//     2 planos de lado mais baixos e 1 leque de frente 24 × 13 (pétala do meio alta, a GRANDE virando para a
//     direita dela, uma menor para a esquerda);
//   - juba das costas em 2 degraus (18 → 10 de largura) com as pontas recortadas.
// v2: sem riscos ondulados (viravam chuvisco): vermelho em faixas lisas e 1 risco reto de mecha a cada 4 px.
window.PARTE_crina = () => {
  const { G, C, X, tom, sv, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const T = k => tom("crina", Math.max(0, Math.min(4, k)));
  const cor = ch => ch === "c" ? T(1) : ch === "d" ? T(3) : ch === "m" ? T(3) : T(2);
  const mapa = (M, lado) => (f, i, j, w, h) => {
    const c = lado ? col(f, i, w) : i;
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };
  const confere = (M, n, nome) => M.forEach((l, k) => { if (l.length !== n) throw new Error(nome + " linha " + k + " tem " + l.length); });
  const tomY = y => 1.4 + 1.4 * (37 - y) / 24;                        // 1,4 no alto da cabeça … 2,8 na ponta da juba

  // ---------- massas: faixas lisas por altura + 1 risco de mecha a cada 4 px ----------
  const massa = (y1, fase = 0, x0 = null) => (f, i, j, w, h) => {
    const y = y1 - j - 0.5;
    if (f === "up") return ((i + fase) % 4 === 3) ? T(3) : T(2);
    if (f === "down") return T(4);
    const v = tomY(y) + (f === "south" ? 0.3 : 0);
    if (f === "south") {
      // de costas (v8b): mechas largas pelo x do MUNDO (continuam de uma peça para a outra), em S: a separação anda
      // 1 px a cada 4 px de altura; um brilho só, na altura da nuca
      const xm = (x0 === null ? i : x0 + w - 1 - i) + 40 + (Math.floor(y / 4) % 2);
      const k = xm % 5;
      if (k === 4) return T(Math.min(4, Math.round(v) + 1));
      if (y > 30 && y < 32 && k !== 3) return T(Math.max(0, Math.round(v) - 1));
      return T(Math.round(v));
    }
    const k = (((i + fase) % 4) + 4) % 4;
    if (k === 3 && j > 0) return T(Math.min(4, Math.round(v) + 1));
    return T(Math.round(v));                                           // faixas LISAS (sem pontilhado)
  };

  // ---------- franja: 14 × 6 (coluna 0 = lado direito dela) ----------
  // v7: a MECHA cai em diagonal sobre o olho direito dela (esconde a metade de fora) e desce pela maçã do rosto;
  // do lado esquerdo o cílio puxado (k) passa por cima da crina, como na ficha. c = brilho da mecha
  const FRANJA = [
    "bbbbbbbbbbbbbb",
    "bbcbbbbbbbbbkb",
    "bbcbbd......bb",
    "bbcbd.......db",
    "bbcd........db",
    "bbcd........db",
    "bbbd........db",
    "bbbd........db",
    "bbbbd......dbb",
    "bbbbbd....dbbb",
  ];
  confere(FRANJA, 14, "FRANJA");
  const franja = (f, i, j, w, h) => {
    const ch = FRANJA[j] && FRANJA[j][i];
    if (!ch || ch === ".") return null;
    return ch === "k" ? tom("pretoc", 4) : cor(ch);
  };
  // mechas que continuam as da moldura do rosto por cima dos ombros (3 de largura): a ponta vira para FORA
  // v7b: mecha em S (coluna 0 = junto do pescoço): abre para fora, volta e termina em ponta virada para dentro
  const PONTA_LONGA = [".bbb.", "cbbbd", "cbbbd", ".cbbb", ".cbbb", "..cbb", "..cbb", ".cbbd", "cbbb.", "cbbd.", "bbd..", "bd..."];
  const PONTA_CURTA = [".bbb", "cbbd", ".cbb", ".cbb", "cbbd", "bbd.", "d..."];
  const pontaMecha = (M, s) => (f, i, j, w, h) => {
    const c = s > 0 ? i : w - 1 - i;
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };
  const mechaOmbro = (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(4);
    if (f === "north") return i === 0 ? T(1) : i === w - 1 ? T(3) : T(2);     // brilho de um lado, sombra do outro
    return T(3);
  };

  // ---------- topete ----------
  // perfil 22 × 14 (coluna 0 = frente, linha 0 = topo): 3 pétalas subindo para trás (m = vão entre pétalas) e a
  // mecha da frente descendo diante da testa
  const PERFIL = [
    "..........bb..........",
    ".........cbb..........",
    ".........bbbb....bb...",
    "........cbbbb...cbb...",
    ".......cbbbbbb..bbb...",
    "......cbbbbbbb.dbbbb..",
    ".....cbbbbbbbbbdbbbb.b",
    "....cbbbbbbbbbdbbbbdbb",
    "...cbbbbbbbbbbdbbbbdbb",
    "..bbbbbbbbbbbbbbbbbbb.",
    ".cbbbdbbbbbbbbbbbbbb..",
    "cbbbd.dddddddddddd....",
    "bbbd..................",
    ".bb...................",
  ];
  confere(PERFIL, 22, "PERFIL");
  // leque de frente 24 × 13 (coluna 0 = x −13, o lado direito dela)
  const LEQUE = [
    ".............bb.........",
    "............cbb.........",
    "...........cbbb.........",
    "....bbb....cbbbb....b...",
    "..cbbbbb..cbbbbb...bb...",
    ".cbbbbbbb.cbbbbbb.cbb...",
    "cbbbbbbbbdbbbbbbbdbbbb..",
    "bbb.bbbbbdbbbbbbbdbbbbb.",
    "bb..bbbbbbdbbbbbdbbbbbb.",
    "b....bbbbbdbbbbbdbbbbb..",
    "......bbbbbbbbbbbbbbb...",
    ".......bbbbbbbbbbbbb....",
    "........dddddddddddd....",
  ];
  confere(LEQUE, 24, "LEQUE");

  // ---------- mechas dos ombros (5 de largura; a ponta vira para FORA) ----------
  const MECHA_CURTA = ["bbbb.", "bbbbb", ".bbbb", "..bbc", "...dc"];
  const MECHA_LONGA = ["bbbb.", "bbbbb", "bbbbb", ".bbbb", ".bbbb", "..bbc", "...bc", "....d"];
  const mecha = (M, s) => (f, i, j, w, h) => {
    const c = s > 0 ? i : w - 1 - i;                                  // coluna 0 = junto do pescoço
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };

  // ---------- juba: pontas ----------
  const PONTA = [
    "bbbbbbbbbbbb",
    ".bbbbbbbbbb.",
    ".bbdbbbbbb..",
    "..b..bbbb...",
    "......bd....",
  ];
  confere(PONTA, 12, "PONTA");
  const CANTO = ["bbbb", "bbbb", ".bbb", "..bb", "...d"];                // ponta de mecha: a ponta fica do lado de FORA
  const canto = s => (f, i, j, w, h) => {
    const c = s > 0 ? i : w - 1 - i;
    const ch = CANTO[j] && CANTO[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 12, 0]);
  G("cabeca", "corpo", [0, 26, -2]);
  G("crina", "cabeca", [0, 35, -1]);
  C("crina", [-7, 34, -6], [14, 3, 11], massa(37, 1), { nome: "crina_capa" });
  C("crina", [-7, 25, 1], [14, 9, 4], massa(34, 1, -7), { nome: "crina_nuca" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("crina", [X(s, 5, 8)[0], 24, -2], [3, 10, 4], massa(34, 2), { nome: `crina_lado_${l}` });
  // v5: a franja desce pelos 2 lados do rosto e fecha o queixo em bico (rosto de coração, 8 px de largura)
  C("crina", [-7, 26, -7.3], [14, 10, 0], franja, { nome: "crina_franja" });

  G("topete", "crina", [0, 37, -2]);
  // v3: miolo maior (8 × 5 × 9) e SEM os 2 planos de lado (em 3/4 viravam um monte de espinhos)
  C("topete", [-4, 36, -5], [8, 5, 9], massa(41, 0), { nome: "topete_massa", rot: [12, 0, 0], pivo: [0, 37, -5] });
  C("topete", [0, 33, -12], [0, 14, 22], mapa(PERFIL, true), { nome: "topete_perfil" });
  // v4: o leque fica NA FRENTE do miolo (o miolo tapava o meio do desenho)
  C("topete", [-13, 34, -5.6], [24, 13, 0], mapa(LEQUE), { nome: "topete_leque", rot: [-10, 0, 0], pivo: [0, 36, -5.6] });

  // juba das costas: presa ao corpo (não entra nas asas quando a cabeça mexe)
  // v4: a juba cai 8° para trás (deita sobre as costas em vez de descer a prumo)
  G("juba", "corpo", [0, 26, 4], [8, 0, 0]);
  C("juba", [-9, 18, 3], [18, 8, 4], massa(26, 3, -9), { nome: "juba_meio" });
  C("juba", [-6, 13, 5], [12, 6, 3], massa(19, 1, -6), { nome: "juba_baixo" });
  C("juba", [-6, 8, 8], [12, 5, 0], mapa(PONTA), { nome: "juba_ponta" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 6, 10)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });
  // v7: crina LONGA caindo por cima dos ombros, na frente das asas (deitada 12° como elas)
  G("mecha_e", "corpo", [8, 26, -8.6], [12, 0, 0]);
  C("mecha_e", [6, 14, -8.6], [5, 12, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e" });
  G("mecha_d", "corpo", [-8, 26, -8.6], [12, 0, 0]);
  C("mecha_d", [-10, 19, -8.6], [4, 7, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d" });
  return Cube.all.length;
};
"ok";
