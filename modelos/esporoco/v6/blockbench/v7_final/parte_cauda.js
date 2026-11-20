// Esporocó #003 v6 — CAUDA: o leque de penas claras e a assinatura dela, a FLOR em sino na ponta do cipó espinhoso.
//   - leque: UMA placa sálvia 16 × 11 × 4 inclinada para trás, com 2 marcas de olho nas costas e a borda de folhas
//     recortada (são as penas claras que aparecem por baixo e por trás das asas escuras);
//   - cipó: 2 segmentos retos 2 × 2 (sobe inclinado para trás, depois vira quase na horizontal), virado para a
//     direita dela; espinhos cor de vinho recortados em planos, 2 folhas;
//   - flor pendurada na ponta, sempre a prumo: haste, cálice, sino 6 × 5 × 6, boca aberta 8 × 2 × 8 rosa por dentro,
//     estames amarelos e os esporos caindo (os dois brilham no escuro).
// Curva sem corrente de gomos: 2 blocos com ângulo claro, como manda a skill.
window.PARTE_cauda = () => {
  const { G, C, tom, sv, frente } = PC;
  const E = window.EST;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const mapa = (M, cores, lado) => (f, i, j, w, h) => {
    const ch = M[j] && M[j][lado ? col(f, i, w) : i];
    return (!ch || ch === "." || !cores[ch]) ? null : tom(...cores[ch]);
  };

  // ---------- leque: 3 penas-folha recortadas (7 × 15), cada uma com a marca de olho ----------
  // s = sálvia, b = borda (contorno), h = halo, c = creme, e = pupila
  const PENA = [
    "..bsb..",
    ".bsssb.",
    ".bsssb.",
    "bsssssb",
    "bsshssb",
    "bshchsb",
    "bhcechb",
    "bhcechb",
    "bhcechb",
    "bshchsb",
    "bsshssb",
    ".bsssb.",
    ".bsssb.",
    "..bsb..",
    "...b...",
  ];
  // v4: pena-folha de PERFIL (6 × 15, coluna 0 = frente): de lado as 3 penas de trás ficavam de fio
  const PENA_L = [
    "sss.......", "ssss......", "bssss.....", "bsssss....", "bssssss...", "bssbssss..", "bssbsssss.", "bssb.bssss",
    ".bsb..bsss", ".bsb...bss", ".bsb....bs", "..bb.....b", "..b.......",
  ];
  const penaL = (f, i, j, w, h) => {
    const ch = PENA_L[j] && PENA_L[j][col(f, i, w)];
    if (!ch || ch === ".") return null;
    return ch === "b" ? tom("vmed", 2) : tom("salvia", j < 3 ? 3 : 2);
  };
  const pena = (f, i, j, w, h) => {
    const ch = PENA[j] && PENA[j][i];
    if (!ch || ch === ".") return null;
    if (ch === "s") return tom("salvia", j < 3 ? 3 : 2);              // raiz na sombra das asas
    if (ch === "b") return tom("vmed", 2);                             // contorno da folha
    return ch === "h" ? tom("vmed", 2) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);
  };

  // ---------- cipó ----------
  const cipo = (f, i, j, w, h) => {
    if (f === "up" || f === "down") return tom("cipo", 2);
    return tom("cipo", (j % 5 === 4) ? 3 : (f === "south" || f === "west") ? 3 : (i === 0 ? 1 : 2));
  };
  const VINHO = { t: ["vinho", 3], T: ["vinho", 1] };
  // espinhos do 1º segmento: 6 × 13 (o cipó ocupa as colunas 2 e 3)
  const ESP_A = [
    "......", "......", "....tT", "....t.", "......", "......", "Tt....", ".t....", "......", "......", "....tT", "....t.", "......",
  ];
  const ESP_B = ["......", "Tt....", ".t....", "......", "......", "Tt....", ".t...."];
  const FOLHA = { l: ["vmed", 2], L: ["vmed", 0], d: ["vmed", 3] };
  const FOLHA_M = [".ll.", "lLLd", ".dd.", "...."];

  // ---------- flor (v8c): sino em DEGRAUS — cálice 4, sino alto 6, sino baixo 8, boca 10 com a barra em gomos ----------
  const haste = () => tom("cipo", 2);
  const calice = (f, i, j, w, h) => f === "up" ? tom("vinho", 3) : f === "down" ? tom("vinho", 4) : tom("vinho", j === 0 ? 3 : 4);
  // sino alto: vinho escuro; a ponta da sépala desce no meio de cada face
  const sinoAlto = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 3);
    if (f === "down") return tom("vinho", 4);
    const m = Math.abs(i + 0.5 - w / 2);
    if (j === 0) return tom("vinho", 4);                               // sombra do cálice
    if (m < 1 && j === 1) return tom("vinho", 4);                      // ponta da sépala
    return tom("vinho", (i === 0 || i === w - 1) ? 3 : 2);
  };
  // sino baixo: o vermelho da ficha, com a dobra clara de cada pétala no meio da face
  const sinoBaixo = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 2);
    if (f === "down") return tom("vinho", 4);
    if (j === 0) return tom("vinho", 2);                               // sombra do degrau de cima
    if (i === 0 || i === w - 1) return tom("vinho", 2);                // quina
    if (i === w / 2) return tom("vinho", 0);                           // brilho da dobra
    return tom("vinho", 1);
  };
  const boca = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 1);
    if (f === "down") {
      const aro = Math.min(i, j, w - 1 - i, h - 1 - j);
      return aro === 0 ? tom("vinho", 1) : aro === 1 ? tom("rosa", 2) : aro === 2 ? tom("rosa", 3) : tom("vinho", 4);
    }
    return tom("vinho", j === 0 ? 0 : 1);                              // luz na dobra da boca
  };
  // barra em gomos (10 × 2): 3 gomos por lado, a ponta mais clara
  const GOMO = ["bbbbbbbbbb", ".bb.bb.bb."];
  const gomo = lado => (f, i, j, w, h) => {
    const ch = GOMO[j] && GOMO[j][lado ? col(f, i, w) : i];
    return (!ch || ch === ".") ? null : tom("vinho", j === 1 ? 0 : 1);
  };
  const AM = { a: ["amar", 3], A: ["amar", 1], o: ["amar", 1] };
  const ESTAME_1 = [".a.a", ".a.a", ".a.a", ".a.A", ".A.."];
  const ESTAME_2 = ["a.a.", "a.a.", "a.a.", "A.a.", "..A."];
  const ESPORO_1 = ["..o.", "....", "o...", "....", "..o."];
  const ESPORO_2 = [".o..", "....", "...o", "....", "...."];

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 12, 0]);
  // v3: 3 penas-folha em planos, deitadas 42° para trás (na ficha as penas claras continuam a diagonal das asas e
  // chegam a z +16, y 4); as de fora abrem em leque (giro e inclinação) e ficam 1 px à frente da do meio
  G("cauda", "corpo", [0, 15, 5], [42, 0, 0]);
  C("cauda", [-3.5, 0, 7], [7, 15, 0], pena, { nome: "cauda_pena_m" });
  C("cauda", [0, 2, 4], [0, 13, 10], penaL, { nome: "cauda_pena_perfil" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`cauda_${l}`, "cauda", [2 * s, 15, 6], [0, 24 * s, -16 * s]);
    C(`cauda_${l}`, [5 * s - 3.5, 1, 6], [7, 15, 0], pena, { nome: `cauda_pena_${l}` });
  }

  G("cipo", "corpo", [0, 17, 7], [0, -40, 0]);
  G("cipo1", "cipo", [0, 17, 7], [-25, 0, 0]);
  C("cipo1", [-1, 17, 6], [2, 15, 2], cipo, { nome: "cipo_a" });
  C("cipo1", [0, 18, 4], [0, 13, 6], mapa(ESP_A, VINHO, true), { nome: "cipo_espinhos_a" });
  C("cipo1", [-5, 24, 7], [4, 4, 0], mapa(FOLHA_M, FOLHA), { nome: "cipo_folha_a" });
  G("cipo2", "cipo1", [0, 32, 7], [-58, 0, 0]);
  C("cipo2", [-1, 32, 6], [2, 9, 2], cipo, { nome: "cipo_b" });
  C("cipo2", [0, 33, 4], [0, 7, 6], mapa(ESP_B, VINHO, true), { nome: "cipo_espinhos_b" });
  C("cipo2", [0, 33, 8], [0, 4, 4], mapa(FOLHA_M, FOLHA, true), { nome: "cipo_folha_b" });

  G("flor", "cipo2", [0, 41, 7], [83, 0, 0]);                          // desfaz −25 − 58: a flor pende a prumo
  C("flor", [-0.5, 39, 6.5], [1, 2, 1], haste, { nome: "flor_haste" });
  C("flor", [-2, 37, 5], [4, 2, 4], calice, { nome: "flor_calice" });
  C("flor", [-3, 34, 4], [6, 3, 6], sinoAlto, { nome: "flor_sino_alto" });
  C("flor", [-4, 31, 3], [8, 3, 8], sinoBaixo, { nome: "flor_sino_baixo" });
  C("flor", [-5, 29, 2], [10, 2, 10], boca, { nome: "flor_boca" });
  C("flor", [-5, 27, 2], [10, 2, 0], gomo(false), { nome: "flor_gomos_f" });
  C("flor", [-5, 27, 12], [10, 2, 0], gomo(false), { nome: "flor_gomos_t" });
  C("flor", [-5, 27, 2], [0, 2, 10], gomo(true), { nome: "flor_gomos_d" });
  C("flor", [5, 27, 2], [0, 2, 10], gomo(true), { nome: "flor_gomos_e" });
  G("estames_brilho", "flor", [0, 29, 7]);
  C("estames_brilho", [-2, 24, 7], [4, 5, 0], mapa(ESTAME_1, AM), { nome: "flor_estames_1" });
  C("estames_brilho", [0, 24, 5], [0, 5, 4], mapa(ESTAME_2, AM, true), { nome: "flor_estames_2" });
  G("esporos_brilho", "flor", [0, 24, 7]);
  C("esporos_brilho", [-2, 18, 7], [4, 5, 0], mapa(ESPORO_1, AM), { nome: "flor_esporos_1" });
  C("esporos_brilho", [0, 18, 5], [0, 5, 4], mapa(ESPORO_2, AM, true), { nome: "flor_esporos_2" });
  return Cube.all.length;
};
"ok";
