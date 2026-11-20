// Esporocó #003 v6 — ASAS fechadas em manto (ficha: "asas largas, com penas em forma de folhas; fechadas, as
// marcas claras lembram botões de flor").
// v5 (prancha v4 × ficha): de frente o corpo da ficha é um "A" — ombros estreitos e as asas abrindo até a barra de
// folhas. Cada asa tem DEGRAUS, como manda a régua:
//   - ombro 5 × 7 × 12 (|x| 4…9), com a barra em escamas de folha;
//   - penas 8 × 8 × 14 (|x| 4…12), 3 px mais para fora e 2 px mais para trás: 3 penas-folha largas, 2 botões creme;
//   - folhas escuras recortadas (4 px) descendo sobre a camada de baixo;
//   - camada de baixo 6 × 6 × 12 em verde-OLIVA (v6: nas vistas fechadas da ficha as penas compridas de baixo são
//     verde-médio; o sálvia com olhos é o lado de dentro), com as folhas recortadas (3 px) clareando na ponta.
// O osso pende do ombro, abre 5° para fora e deita 12° para trás (de lado a asa da ficha é um losango deitado).
// A face de dentro das penas é sálvia com a marca de olho: é o desenho que aparece quando ela abre a asa.
window.PARTE_asas = () => {
  const { G, C, X, tom, sv, frente } = PC;
  const E = window.EST;
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);
  const foraDe = (lado, f) => (lado === "d" && f === "east") || (lado === "e" && f === "west");
  const dentroDe = (lado, f) => (lado === "d" && f === "west") || (lado === "e" && f === "east");
  const uFrente = (lado, i, w) => lado === "d" ? i : w - 1 - i;        // de frente: 0 = borda de fora

  // ombro: verde-escuro liso com a luz na borda de cima; embaixo, escamas de folha (4 px) sobre as penas
  const ombro = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 1);
    if (f === "down") return tom("vesc", 4);
    if (dentroDe(lado, f)) return tom("vesc", 4);
    const u = foraDe(lado, f) ? col(f, i, w) : (f === "north" ? uFrente(lado, i, w) : i);
    if (j === 0) return tom("vesc", 1);
    if (j === h - 1) return tom("vesc", u % 4 === 3 ? 4 : 3);          // sombra das escamas sobre as penas
    if (j === h - 2) return tom("vesc", u % 4 === 3 ? 3 : 2);
    return tom("vesc", 2);
  };
  // penas: 3 penas-folha largas (separação escura + filete claro) e 2 botões creme no alto
  const penas = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("vesc", 2);
    if (f === "down") return tom("vesc", 4);
    if (dentroDe(lado, f)) {                                           // por dentro: penas claras com o olho
      const o = E.olho(col(f, i, w) - 5, j - 1);
      return o || tom("salvia", 3);
    }
    if (foraDe(lado, f)) {
      const k = col(f, i, w);
      const b = E.botao(k - 3, j) || E.botao(k - 8, j);
      if (b) return b;
      if (k === 2 || k === 7 || k === 12) return tom("vesc", 3);       // separação das penas-folha
      if ((k === 3 || k === 8 || k === 13) && j >= 5) return tom("vesc", 1);   // filete de luz
      return tom("vesc", 2);
    }
    if (f === "north") {
      const u = uFrente(lado, i, w);
      const b = E.botao(u - 1, j) || E.botao(u - 5, j);
      if (b) return b;
      if (u === 4) return tom("vesc", 3);
      return tom("vesc", 2);
    }
    if (i % 5 === 2 && j > 1) return tom("vesc", 4);                   // costas: mais escuras
    return tom("vesc", 3);
  };
  // camada de baixo: verde-oliva, mais escuro em cima (sombra das folhas) e claro para a ponta
  const baixo = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("vmed", 3);
    if (f === "down") return tom("vmed", 4);
    if (dentroDe(lado, f)) return tom("vmed", 4);
    const u = (f === "north" || f === "south") ? uFrente(lado, i, w) : col(f, i, w);
    if (u % 4 === 3) return tom("vmed", 3);                            // separação das penas
    return tom("vmed", j < 3 ? 3 : 2);
  };
  // folha com a ponta puxada para o lado (para trás de lado, para fora de frente): linha 0 = raiz
  const FOLHA_E = ["eeeee", "eeee.", ".eee.", "..ee."];
  const FOLHA_S = ["ssss", ".sss", "..ss"];
  const borda = (M, rampa, lado2, lado, desl) => (f, i, j, w, h) => {
    const p = M[0].length;
    const u = (lado2 ? col(f, i, w) : (lado === "d" ? w - 1 - i : i)) + desl;   // de frente: 0 = junto do corpo
    const ch = M[j] && M[j][((u % p) + p) % p];
    if (!ch || ch === ".") return null;
    const ponta = !M[j + 1] || M[j + 1][((u % p) + p) % p] === ".";
    if (rampa === "vesc") return tom("vesc", ponta ? 3 : 2);
    return tom("vmed", ponta ? 0 : 1);                                 // as penas de baixo clareiam na ponta
  };

  G("esporoco", null, [0, 0, 0]);
  G("corpo", "esporoco", [0, 12, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const a = `asa_${l}`;
    G(a, "corpo", [6 * s, 23, -1], [12, 0, -5 * s]);
    C(a, [X(s, 4, 9)[0], 17, -8], [5, 7, 12], ombro(l), { nome: `${a}_ombro` });
    C(a, [X(s, 4, 12)[0], 10, -8], [8, 8, 14], penas(l), { nome: `${a}_penas` });
    C(a, [12 * s, 6, -8], [0, 4, 14], borda(FOLHA_E, "vesc", true, l, 2), { nome: `${a}_folhas_fora` });
    C(a, [X(s, 4, 12)[0], 6, -8], [8, 4, 0], borda(FOLHA_E, "vesc", false, l, 0), { nome: `${a}_folhas_frente` });
    C(a, [X(s, 5, 11)[0], 5, -7], [6, 6, 12], baixo(l), { nome: `${a}_baixo` });
    C(a, [11 * s, 2, -7], [0, 3, 12], borda(FOLHA_S, "vmed", true, l, 0), { nome: `${a}_claras_fora` });
    C(a, [X(s, 5, 11)[0], 2, -7], [6, 3, 0], borda(FOLHA_S, "vmed", false, l, 0), { nome: `${a}_claras_frente` });
  }
  return Cube.all.length;
};
"ok";
