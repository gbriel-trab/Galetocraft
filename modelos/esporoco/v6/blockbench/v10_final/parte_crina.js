// Esporocó #003 v6 — CRINA DE PÉTALAS (v10, depois da 3ª nota do revisor: "topete em hélice simétrica, cabelo
// listrado"). A marca da crina na ficha é a ASSIMETRIA: uma pluma grande que sobe e cai para um lado.
//   - CABEÇA: capa fina 12 × 2 × 12 e nuca 12 × 8 × 4 (cabeça com cabelo: 12 de largura);
//   - CORTINAS laterais 1 × 11 × 3 abrindo 12° para fora, cada uma com 2 painéis de mecha recortados que terminam
//     em alturas diferentes (4 × 15 na frente, 4 × 11 atrás): ~18 de largura no ombro;
//   - franja recortada só na linha do cabelo e nos cantos do queixo (rosto de coração);
//   - TOPETE: a GRANDE PLUMA em folha 9 × 13, mais em pé (35° para a direita dela), com a ponta em gancho caindo
//     para o lado da mecha do olho e a raiz encostada na raiz dela — topete e mecha formam um S contínuo;
//     a chama do meio (7 × 10) inclinada 10° para o lado da pluma; a folha pequena (4 × 6) deitada 40° para trás
//     (quase some de frente); o plano de perfil e um calombo de base;
//   - a MECHA SOBRE O OLHO em S: 2 trechos afinando (4 × 5 × 2 a 20° e 3 × 5 × 2 voltando) e a ponta recortada;
//   - JUBA das costas em cascata: 12 (nuca) → 10 → 6 de largura, ponta recortada;
//   - 1 mecha longa em S recortada descendo pelo ombro esquerdo dela.
// Pintura: 2 tons lisos (claro em cima, escuro embaixo) e 1 px escuro entre mechas. Nervura clara (1 tom acima,
// metade do comprimento) SÓ nas 3 mechas maiores: a grande pluma, a mecha do olho e a mecha central das costas.
// Contornos em degraus de 2–3 px.
window.PARTE_crina = () => {
  const { G, C, X, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const T = k => tom("crina", Math.max(0, Math.min(4, k)));
  // c = nervura (1 tom acima), b = base, d = escuro (borda / metade de baixo), e = sombra funda
  const cor = ch => ch === "c" ? T(1) : ch === "d" ? T(3) : ch === "e" ? T(4) : T(2);
  const mapa = (M, lado, espelho) => (f, i, j, w, h) => {
    let c = lado ? col(f, i, w) : i;
    if (espelho) c = w - 1 - c;
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };
  const confere = (M, n, nome) => M.forEach((l, k) => { if (l.length !== n) throw new Error(nome + " linha " + k + " tem " + l.length); });

  // massa: vermelho liso com 1 px escuro entre mechas (a cada `per` colunas)
  const mecha = (per = 4, fase = 0) => (f, i, j, w, h) => {
    if (f === "down") return T(4);
    const k = (((i + fase) % per) + per) % per;
    return k === per - 1 ? T(3) : T(2);
  };
  // costas: mechas pelo x do MUNDO (continuam de uma peça para a outra), em S (a separação anda 1 px a cada 4 px);
  // claro em cima, escuro embaixo; a nervura só na mecha central, na metade de cima
  const costas = (x0, y1) => (f, i, j, w, h) => {
    if (f === "down") return T(4);
    if (f === "up") return T(2);
    if (f !== "south") return i === w - 1 ? T(3) : T(2);
    const y = y1 - j - 0.5, x = x0 + w - 1 - i + 0.5;
    const k = (x0 + w - 1 - i + 40 + (Math.floor(y / 4) % 2)) % 5;
    if (k === 4) return T(y < 21 ? 4 : 3);                            // 1 px escuro entre mechas
    if (Math.abs(x) < 1 && y > 24 && y < 33) return T(1);              // nervura da mecha central
    return T(y < 21 ? 3 : 2);
  };
  // cortina: 1 px de espessura; de fora, claro em cima e escuro embaixo
  const cortina = (f, i, j, w, h) => (f === "down" || f === "south") ? T(4) : T(j < 6 ? 2 : 3);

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
  // painéis de mecha da cortina (coluna 0 = junto do pescoço): alargam, varrem para fora e terminam em ponta;
  // 2 tons lisos e a borda de fora escura; o de trás termina 4 px acima do da frente
  const PAINEL_F = ["bb..", "bbd.", "bbd.", "bbbd", "bbbd", "bbbd", "bbbd", ".dde", ".dde", ".dde", ".dde", "..de", "..de", "...e", "...e"];
  const PAINEL_T = ["bb..", "bbd.", "bbbd", "bbbd", "bbbd", ".dde", ".dde", ".dde", "..de", "..de", "...e"];

  // ---------- a mecha sobre o olho (nervura só no 1º trecho) ----------
  const mechaOlho = (f, i, j, w, h) => {
    if (f === "up") return T(2);
    if (f === "down") return T(4);
    if (f === "north") {
      if (i === w - 1) return T(3);                                    // sombra junto do rosto
      if (w > 3 && i === 1 && j >= 1 && j <= 3) return T(1);           // nervura
      return T(w > 3 ? 2 : 3);                                         // o 2º trecho já é a metade escura
    }
    return T(3);
  };
  const PONTA_OLHO = ["ddd", "dd.", "d.."];                           // vira para fora (coluna 0 = fora, no lado direito dela)

  // ---------- topete ----------
  // perfil 20 × 11 (coluna 0 = frente): a pétala alta do meio e 2 pétalas varrendo para trás (a última passa da nuca)
  const PERFIL = [
    "......bb............",
    "......bb............",
    ".....bbbb....bb.....",
    ".....bbbb....bb.....",
    "....bbbbbbd.bbbb..b.",
    "....bbbbbbd.bbbb..b.",
    "...bbbbbbbdbbbbbdbbb",
    "...bbbbbbbdbbbbbdbbb",
    "..bbbbbbbbbbbbbdbbb.",
    ".bbbbbbbbbbbbbbbbb..",
    ".ddddddddddddddd....",
  ];
  confere(PERFIL, 20, "PERFIL");
  // chama do MEIO (7 × 10): contorno em degraus de 2 linhas; a ponta dobra para a esquerda dela
  const CHAMA = ["....dd.", "....dbd", "...dbbd", "...dbbd", "..dbbbd", "..dbbbd", ".dbbbbd", ".dbbbbd", "dbbbbbd", "dbbbbbd"];
  // a GRANDE PLUMA em folha (9 × 13, linha 0 = ponta): raiz de 4 px, 9 no meio, ponta em gancho de 2 px
  const PLUMA = [
    "dd.......",
    "dbd......",
    "dbbd.....",
    "dbbbdd...",
    "dbbbbbd..",
    "dbbbcbbd.",
    "dbbbcbbbd",
    "dbbbcbbbd",
    ".dbbcbbbd",
    ".dbbcbbbd",
    "..dbbbbd.",
    "..dbbbbd.",
    "...dbbd..",
  ];
  // a folha pequena (4 × 6), que fica deitada para trás
  const FOLHA_P = ["..dd", ".dbd", "dbbd", "dbbd", "dbbd", ".dd."];
  confere(CHAMA, 7, "CHAMA"); confere(PLUMA, 9, "PLUMA"); confere(FOLHA_P, 4, "FOLHA_P");

  // ---------- juba e mecha do ombro ----------
  const PONTA_JUBA = ["dddddd", "eddde.", ".edde.", "..de..", "..e..."];
  const MECHA_LONGA = [".bbb.", "bbbbd", "bbbbd", ".bbbd", ".bbbd", "..bbd", "..dde", ".ddde", "ddde.", "ddde.", "dde..", "de..."];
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
    const c = `cortina_${l}`;
    G(c, "crina", [5.5 * s, 36, -1], [0, 0, -12 * s]);
    C(c, [X(s, 5, 6)[0], 24, -2.5], [1, 11, 3], cortina, { nome: `crina_lado_${l}` });
    C(c, [X(s, 5, 9)[0], 20, -2.6], [4, 15, 0], mapa(PAINEL_F, false, s < 0), { nome: `crina_lado_${l}_painel_f` });
    C(c, [X(s, 5, 9)[0], 24, 0.6], [4, 11, 0], mapa(PAINEL_T, false, s < 0), { nome: `crina_lado_${l}_painel_t` });
  }

  // a mecha sobre o olho: nasce junto da raiz da grande pluma, cai 20° para fora e volta 28° (S), terminando em ponta
  G("mecha_olho", "crina", [-4, 36, -8], [0, 0, 20]);
  C("mecha_olho", [-6, 31, -9], [4, 5, 2], mechaOlho, { nome: "crina_mecha_olho" });
  G("mecha_olho2", "mecha_olho", [-4, 31, -8], [0, 0, -28]);
  C("mecha_olho2", [-5.5, 26, -9], [3, 5, 2], mechaOlho, { nome: "crina_mecha_olho_2" });
  C("mecha_olho2", [-5.5, 23, -8], [3, 3, 0], mapa(PONTA_OLHO), { nome: "crina_mecha_olho_ponta" });

  G("topete", "crina", [0, 37, -3]);
  C("topete", [-4, 36, -7], [8, 2, 8], mecha(4, 0), { nome: "topete_base" });
  C("topete", [0, 35, -9], [0, 11, 20], mapa(PERFIL, true), { nome: "topete_perfil" });
  // chama do meio: alta, deitada 8° para trás e inclinada 10° para o lado da pluma
  G("topete_m", "topete", [0, 36, -3], [-8, 0, -10]);
  C("topete_m", [-3.5, 36, -3], [7, 10, 0], mapa(CHAMA), { nome: "topete_petala_meio" });
  // a GRANDE PLUMA: sobe 35° para a direita dela, na frente da chama; o gancho cai para o lado da mecha do olho
  G("topete2", "topete", [-1, 36, -6], [0, 0, -35]);
  C("topete2", [-5.5, 36, -6], [9, 13, 0], mapa(PLUMA), { nome: "topete_pluma" });
  // a folha pequena: para a esquerda dela e deitada 40° para trás
  G("topete_e", "topete", [3, 36, -1], [-40, 0, 20]);
  C("topete_e", [1, 36, -1], [4, 6, 0], mapa(FOLHA_P), { nome: "topete_petala_esq" });

  // juba das costas: presa ao corpo; cai 6° para trás e o último trecho mais 10°
  G("juba", "corpo", [0, 28, 3], [6, 0, 0]);
  C("juba", [-5, 19, 2.5], [10, 9, 3], costas(-5, 28), { nome: "juba_meio" });
  G("juba2", "juba", [0, 20, 4], [10, 0, 0]);
  C("juba2", [-3, 13, 3.5], [6, 7, 2], costas(-3, 20), { nome: "juba_baixo" });
  C("juba2", [-3, 8, 5.5], [6, 5, 0], mapa(PONTA_JUBA), { nome: "juba_ponta" });
  // mecha longa em S descendo pelo ombro esquerdo dela, deitada sobre a frente da asa
  G("mecha_e", "corpo", [6, 26, -7.6], [20, 0, 0]);
  C("mecha_e", [4, 14, -7.6], [5, 12, 0], mechaOmbro(MECHA_LONGA, 1), { nome: "mecha_e" });
  return Cube.all.length;
};
"ok";
