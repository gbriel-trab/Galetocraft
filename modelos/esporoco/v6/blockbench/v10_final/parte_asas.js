// Esporocó #003 v6 — ASAS fechadas em manto (ficha: "asas largas, com penas em forma de folhas; fechadas, as
// marcas claras lembram botões de flor").
// v8 (1ª nota do revisor: "laje retangular, sem a forma de folha pontuda; o corpo é um sino"): as placas ficam
// ESTREITAS e quem abre a silhueta são as FOLHAS recortadas.
//   - ombro 4 × 7 × 11 (|x| 3…7) e penas 6 × 7 × 13 (|x| 3…9), com 2 botões creme em amêndoa de lado e 1 de frente;
//   - 3 folhas escuras longas e pontudas por baixo (planos), escalonadas (a da frente mais curta) e com a ponta
//     puxada para trás;
//   - por dentro delas, 1 px atrás e 2 px mais compridas, as folhas verde-oliva que clareiam na ponta.
// O osso pende do ombro, abre 13° para fora e deita 20° para trás (de lado a asa é uma folha com a ponta atrás das
// pernas). A face de dentro das penas é sálvia com a marca de olho: aparece quando ela abre a asa.
window.PARTE_asas = () => {
  const { G, C, X, tom, frente } = PC;
  const E = window.EST;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const foraDe = (lado, f) => (lado === "d" && f === "east") || (lado === "e" && f === "west");
  const dentroDe = (lado, f) => (lado === "d" && f === "west") || (lado === "e" && f === "east");
  const uFrente = (lado, i, w) => lado === "d" ? i : w - 1 - i;        // de frente: 0 = borda de fora

  // ombro: verde-escuro com a luz na borda de cima; embaixo, as pontas de 2 folhas largas (5 px) caem sobre as
  // penas — o vão entre as pontas fica em sombra
  const ombro = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 1);
    if (f === "down") return tom("vesc", 4);
    if (dentroDe(lado, f)) return tom("vesc", 4);
    if (j === 0) return tom("vesc", 1);
    const u = foraDe(lado, f) ? col(f, i, w) : (f === "north" ? uFrente(lado, i, w) : i);
    const k = ((u % 5) + 5) % 5;
    if (j >= h - 3 && k === 4) return tom("vesc", 3);                  // separação das folhas
    if (j === h - 1 && k === 0) return tom("vesc", 3);                 // canto arredondado da ponta
    if (j >= h - 3 && k === 2) return tom("vesc", 1);                  // nervura
    return tom("vesc", 2);
  };
  const penas = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (dentroDe(lado, f)) return E.olho(col(f, i, w) - 4, j) || tom("salvia", 3);
    if (foraDe(lado, f)) {
      const k = col(f, i, w);
      const b = E.botao(k - 2, j - 1) || E.botao(k - 7, j - 1);
      if (b) return b;
      if (j === 0) return tom("vesc", 3);                              // sombra das folhas do ombro
      if (k === 4 || k === 9) return tom("vesc", 3);                   // separação das folhas (continua nos planos)
      if ((k === 2 || k === 7 || k === 12) && j >= 5) return tom("vesc", 1);   // nervura, abaixo do botão
      return tom("vesc", 2);
    }
    if (f === "north") {
      const b = E.botao(uFrente(lado, i, w) - 2, j - 1);
      return b || tom("vesc", 2);
    }
    return tom("vesc", 3);                                             // costas
  };
  // folha longa: unidade de 5 colunas (4 de folha + 1 de vão), a ponta puxada para o lado
  const UNI_E = ["eeeee", "eeeee", ".eeee", ".eee.", "..ee.", "...e."];
  const UNI_S = ["sssss", "sssss", "sssss", ".ssss", ".ssss", ".sss.", "..ss.", "...s."];
  const folhas = (U, rampa, lado2, lado, desl, escal) => (f, i, j, w, h) => {
    const u = (lado2 ? col(f, i, w) : (lado === "d" ? w - 1 - i : i)) + desl;   // de frente: 0 = junto do corpo
    const cheio = (uu, jj) => {
      const n = Math.floor(uu / 5), c = ((uu % 5) + 5) % 5;
      const q = jj + (escal ? Math.max(0, 2 - n) : 0);                 // escalonadas: a 1ª folha 2 px mais curta
      return !!(U[q] && U[q][c] && U[q][c] !== ".");
    };
    if (!cheio(u, j)) return null;
    const borda = !cheio(u, j + 1) || !cheio(u - 1, j) || !cheio(u + 1, j);
    if (rampa === "vesc") return tom("vesc", borda ? 3 : 2);
    return tom("vmed", !cheio(u, j + 2) ? 0 : borda ? 2 : 1);          // as de baixo clareiam na ponta
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 13, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const a = `asa_${l}`;
    G(a, "corpo", [5 * s, 23, -1], [20, 0, -13 * s]);   // v9a: abre 13° (o "A" da ficha de frente; o ventre aparece entre as asas)
    C(a, [X(s, 3, 7)[0], 16, -7], [4, 7, 11], ombro(l), { nome: `${a}_ombro` });
    C(a, [X(s, 3, 9)[0], 10, -7], [6, 7, 13], penas(l), { nome: `${a}_penas` });
    // as folhas de fora têm osso próprio (balançam) e abrem mais 4°
    G(`${a}_folhas`, a, [9 * s, 10, -1], [0, 0, -4 * s]);
    C(`${a}_folhas`, [9 * s, 4, -7], [0, 6, 13], folhas(UNI_E, "vesc", true, l, 0, true), { nome: `${a}_folhas_fora` });
    C(a, [X(s, 3, 9)[0], 4, -7], [6, 6, 0], folhas(UNI_E, "vesc", false, l, 4, false), { nome: `${a}_folhas_frente` });
    C(`${a}_folhas`, [8 * s, 2, -6], [0, 8, 13], folhas(UNI_S, "vmed", true, l, 2, false), { nome: `${a}_claras_fora` });
    C(a, [X(s, 3, 9)[0], 2, -6], [6, 8, 0], folhas(UNI_S, "vmed", false, l, 1, false), { nome: `${a}_claras_frente` });
  }
  return Cube.all.length;
};
"ok";
