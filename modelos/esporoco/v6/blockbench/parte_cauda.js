// Esporocó #003 v6 — CAUDA: o leque de penas claras e a assinatura dela, a FLOR em sino na ponta do cipó espinhoso.
// v8 (1ª nota do revisor: "dois paus retos, braço de guindaste, e um sino em cartola colado no ombro"):
//   - leque: 3 penas-folha sálvia recortadas (7 × 16), cada uma com a marca de olho, deitadas 44° e bem abertas, e
//     1 pena de perfil — agora que as asas são estreitas, o leque participa da silhueta;
//   - cipó em ARCO de 4 trechos 2 × 2 (13, 6, 5 e 3 px; inclinados 18°, 60°, 110° e 160° da vertical): sobe pelas
//     costas, passa da altura do topo da cabeça e desce em "?", virado 28° para a direita dela; espinhos cor de
//     vinho e 2 folhas em planos;
//   - flor MENOR que a cabeça, pendurada a prumo: haste, cálice 3 × 2 × 3, sino 5 × 4 × 5, boca 7 × 2 × 7 e 4 pétalas
//     em plano (7 × 3) abertas 30° para fora — é a pétala que abre a boca do sino, não uma aba de chapéu;
//     estames amarelos em 2 planos cruzados e os esporos caindo (os dois brilham no escuro).
window.PARTE_cauda = () => {
  const { G, C, tom, frente } = PC;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const mapa = (M, cores, lado) => (f, i, j, w, h) => {
    const ch = M[j] && M[j][lado ? col(f, i, w) : i];
    return (!ch || ch === "." || !cores[ch]) ? null : tom(...cores[ch]);
  };

  // ---------- leque: penas-folha (s = sálvia, b = contorno, h = halo, c = creme, e = pupila) ----------
  const PENA = [
    "..bsb..", ".bsssb.", ".bsssb.", "bsssssb", "bsssssb", "bshhhsb", "bhhchhb", "bhcechb", "bhcechb", "bhcechb", "bhhchhb",
    "bshhhsb", ".bsssb.", ".bsssb.", "..bsb..", "...b...",
  ];
  const pena = (f, i, j, w, h) => {
    const ch = PENA[j] && PENA[j][i];
    if (!ch || ch === ".") return null;
    if (ch === "s") return tom("salvia", j < 3 ? 3 : 2);              // raiz na sombra das asas
    if (ch === "b") return tom("vmed", 2);                             // contorno da folha
    return ch === "h" ? tom("vmed", 2) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);
  };
  // pena de PERFIL (10 × 13, coluna 0 = frente): 2 lâminas abrindo
  const PENA_L = [
    "sss.......", "ssss......", "bssss.....", "bsssss....", "bssssss...", "bssbssss..", "bssbsssss.", "bssb.bssss",
    ".bsb..bsss", ".bsb...bss", ".bsb....bs", "..bb.....b", "..b.......",
  ];
  const penaL = (f, i, j, w, h) => {
    const ch = PENA_L[j] && PENA_L[j][col(f, i, w)];
    if (!ch || ch === ".") return null;
    return ch === "b" ? tom("vmed", 2) : tom("salvia", j < 3 ? 3 : 2);
  };

  // ---------- cipó ----------
  const cipo = (f, i, j, w, h) => {
    if (f === "up" || f === "down") return tom("cipo", 3);          // v10: escuro em cima (claro lia "alça")
    return tom("cipo", (j % 4 === 3) ? 3 : (f === "south" || f === "west") ? 3 : (i === 0 ? 1 : 2));
  };
  const VINHO = { t: ["vinho", 3], T: ["vinho", 1] };
  // espinhos (planos 6 de largura; o cipó ocupa as colunas 2 e 3)
  const ESP_A = ["......", "....tT", "....t.", "......", "......", "Tt....", ".t....", "......", "......", "....tT", "....t."];
  const ESP_B = ["Tt....", ".t....", "......", "......"];
  // par de espinhos visto de FRENTE (6 × 2; o cipó ocupa as colunas 2 e 3)
  // v11: maiores (8 × 3; o cipó ocupa as colunas 3 e 4)
  const ESP_PAR = ["T......T", ".t....t.", "..t..t.."];
  const FOLHA = { l: ["vmed", 2], L: ["vmed", 0], d: ["vmed", 3] };
  const FOLHA_M = [".ll.", "lLLd", ".dd.", "...."];

  // ---------- flor ----------
  const haste = () => tom("cipo", 2);
  const calice = (f, i, j, w, h) => f === "up" ? tom("vinho", 3) : f === "down" ? tom("vinho", 4) : tom("vinho", j === 0 ? 3 : 4);
  // sino: vinho escuro em cima, com a ponta da sépala descendo no meio de cada face, sobre o vermelho da ficha
  const sino = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 3);
    if (f === "down") return tom("vinho", 4);
    const meio = i === Math.floor(w / 2);
    if (j === 0) return tom("vinho", 3);
    if (j === 1 && meio) return tom("vinho", 3);                       // ponta da sépala
    if (i === 0 || i === w - 1) return tom("vinho", 2);                // quina
    return tom("vinho", j === h - 1 ? 0 : 1);                          // clareia para a boca
  };
  const boca = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 1);
    if (f === "down") {
      const aro = Math.min(i, j, w - 1 - i, h - 1 - j);
      return aro === 0 ? tom("vinho", 1) : aro === 1 ? tom("rosa", 2) : tom("vinho", 4);
    }
    return tom("vinho", j === 0 ? 0 : 1);
  };
  // pétala 7 × 3: 2 gomos por lado, a ponta rosada
  const PETALA = ["ppppppp", "ppp.ppp", ".p...p."];
  const petala = lado => (f, i, j, w, h) => {
    const ch = PETALA[j] && PETALA[j][lado ? col(f, i, w) : i];
    return (!ch || ch === ".") ? null : j === 2 ? tom("rosa", 2) : tom("vinho", j === 0 ? 1 : 0);
  };
  const AM = { a: ["amar", 3], A: ["amar", 1], o: ["amar", 1] };
  const ESTAME_1 = [".a.a", ".a.a", ".a.a", ".a.A", ".A.."];
  const ESTAME_2 = ["a.a.", "a.a.", "a.a.", "A.a.", "..A."];
  const ESPORO_1 = ["..o.", "....", "o...", "....", "..o."];
  const ESPORO_2 = [".o..", "....", "...o", "....", "...."];

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 13, 0]);
  G("cauda", "corpo", [0, 14, 4], [44, 0, 0]);
  C("cauda", [-3.5, -2, 6], [7, 16, 0], pena, { nome: "cauda_pena_m" });
  // v9: as 2 penas de fora giram 58° como portas (a dobradiça é a borda de dentro): de lado mostram a FACE com a
  // marca de olho e continuam a diagonal da asa; a pena de perfil fina ("ramos") saiu
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`cauda_${l}`, "cauda", [2 * s, 16, 5.5], [0, 58 * s, -10 * s]);
    C(`cauda_${l}`, [s > 0 ? 2 : -9, 0, 5.5], [7, 16, 0], pena, { nome: `cauda_pena_${l}` });   // 1 px acima: no andar a ponta passava 0,65 do chão
  }

  // cipó: cada trecho começa 1 px dentro do anterior (fecha a quina de fora da dobra)
  G("cipo", "corpo", [0, 20, 5], [0, -45, 0]);
  G("cipo1", "cipo", [0, 20, 5], [-18, 0, 0]);
  C("cipo1", [-1, 20, 4], [2, 13, 2], cipo, { nome: "cipo_a" });
  C("cipo1", [0, 21, 2], [0, 11, 6], mapa(ESP_A, VINHO, true), { nome: "cipo_espinhos_a" });
  C("cipo1", [-5, 25, 5], [4, 4, 0], mapa(FOLHA_M, FOLHA), { nome: "cipo_folha_a" });
  C("cipo1", [-4, 27, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_a" });
  G("cipo2", "cipo1", [0, 33, 5], [-42, 0, 0]);
  C("cipo2", [-1, 32, 4], [2, 7, 2], cipo, { nome: "cipo_b" });
  C("cipo2", [0, 34, 2], [0, 4, 6], mapa(ESP_B, VINHO, true), { nome: "cipo_espinhos_b" });
  C("cipo2", [-4, 35, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_b" });
  G("cipo3", "cipo2", [0, 39, 5], [-50, 0, 0]);
  C("cipo3", [-1, 38, 4], [2, 9, 2], cipo, { nome: "cipo_c" });        // v10: 8 px (eram 5)
  C("cipo3", [0, 40, 6], [0, 4, 4], mapa(FOLHA_M, FOLHA, true), { nome: "cipo_folha_c" });
  C("cipo3", [-4, 43, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_c" });
  G("cipo4", "cipo3", [0, 47, 5], [-50, 0, 0]);
  C("cipo4", [-1, 46, 4], [2, 4, 2], cipo, { nome: "cipo_d" });

  G("flor", "cipo4", [0, 50, 5], [160, 0, 0]);                         // desfaz −18 − 42 − 50 − 50: a flor pende a prumo
  C("flor", [-0.5, 48, 4.5], [1, 2, 1], haste, { nome: "flor_haste" });
  C("flor", [-1.5, 46, 3.5], [3, 2, 3], calice, { nome: "flor_calice" });
  C("flor", [-2.5, 42, 2.5], [5, 4, 5], sino, { nome: "flor_sino" });
  C("flor", [-3.5, 40, 1.5], [7, 2, 7], boca, { nome: "flor_boca" });
  C("flor", [-3.5, 37, 1.5], [7, 3, 0], petala(false), { nome: "flor_petala_f", rot: [-30, 0, 0], pivo: [0, 40, 1.5] });
  C("flor", [-3.5, 37, 8.5], [7, 3, 0], petala(false), { nome: "flor_petala_t", rot: [30, 0, 0], pivo: [0, 40, 8.5] });
  C("flor", [-3.5, 37, 1.5], [0, 3, 7], petala(true), { nome: "flor_petala_d", rot: [0, 0, 30], pivo: [-3.5, 40, 5] });
  C("flor", [3.5, 37, 1.5], [0, 3, 7], petala(true), { nome: "flor_petala_e", rot: [0, 0, -30], pivo: [3.5, 40, 5] });
  G("estames_brilho", "flor", [0, 40, 5]);
  C("estames_brilho", [-2, 35, 5], [4, 5, 0], mapa(ESTAME_1, AM), { nome: "flor_estames_1" });
  C("estames_brilho", [0, 35, 3], [0, 5, 4], mapa(ESTAME_2, AM, true), { nome: "flor_estames_2" });
  G("esporos_brilho", "flor", [0, 35, 5]);
  C("esporos_brilho", [-2, 29, 5], [4, 5, 0], mapa(ESPORO_1, AM), { nome: "flor_esporos_1" });
  C("esporos_brilho", [0, 29, 3], [0, 5, 4], mapa(ESPORO_2, AM, true), { nome: "flor_esporos_2" });
  return Cube.all.length;
};
"ok";
