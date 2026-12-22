// Cocórrego #002 v6 — CRISTA como MASSA (estudo 19/11). Receita do Cobblemon para cristas e chamas (Emboar,
// Braviary): um miolo sólido + o contorno RECORTADO em planos cruzados.
//   - massa em cunha 6 × 5 × 13 (baixa na testa, alta atrás) e base 10 × 2 × 9;
//   - 3 planos de perfil (20 × 12): 4 MECHAS a 45° que varrem para cima e para TRÁS, a última passando da nuca
//     (v19: as pontas subiam retas, "como grama"); os planos de fora 3 px mais baixos e abrindo 12°;
//   - 1 plano de frente (16 × 12): 3 folhas arredondadas (a do meio 6, as dos lados 4), sem dentes.
// Azul-escuro em 3 tons (pontas claras, raiz escura).
window.PARTE_crista = () => {
  const { G, C, tom, sv, frente } = PC;
  const T = k => tom("azul", Math.max(0, Math.min(4, k)));
  // massa: em cima as penas deitadas para trás (riscos escuros ao comprido, pontas claras no fim), lados em degradê
  const massa = (f, i, j, w, h) => {
    if (f === "up") return (i % 3 === 1) ? T(3) : T(j >= h - 2 ? 1 : 2);
    if (f === "down") return T(4);
    return sv("azul", 1.8 + 1.4 * (j + 0.5) / h, i, j);
  };
  const cor = ch => ch === "c" ? T(0) : ch === "b" ? T(2) : T(3);
  // v20 (revisão: o recorte em diagonais com vãos de 1 px virava "ruído em xadrez"): perfil SÓLIDO, 20 × 12.
  // 4 mechas em triângulo (frente inclinada, costas a prumo: barbatana varrida para trás), a mais alta na frente
  // e as outras descendo até passar da nuca. coluna 0 = testa, linha 0 = topo.
  const LADO = [
    ".........c..........",
    "........cb...c......",
    ".......bbb..cb......",
    "......bbbb.bbb...c..",
    ".....bbbbbbbbb..cb..",
    "....bbbbbbbbbb.bbb..",
    "...bbbbbbbbbbbbbbb.c",
    "..bbbbbbbbbbbbbbbbbb",
    ".bbbbbbbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbbbb.",
    "bbbbbbbbbbbbbbbbbb..",
    "ddddddddddddddddd...",
  ];
  LADO.forEach((l, k) => { if (l.length !== 20) throw new Error("LADO linha " + k + " " + l.length); });
  const lado = (f, i, j, w, h) => {
    const c = Math.floor((1 - frente(f, i, w)) * w), ch = LADO[j] && LADO[j][c];
    if (!ch || ch === ".") return null;
    return ch === "c" ? T(1) : ch === "d" ? tom("marinho", 2) : T(2);
  };
  // v24 (revisão: "espinhos dos lados de uma torre"): leque da frente 16 × 10 com 3 FOLHAS — a do meio com 6 de
  // largura e topo arredondado (2, 4, 6), as de lado com 4, inclinadas para fora; m = 1 px marinho entre as folhas
  const FRENTE = [
    ".......cc.......",
    "......cbbc......",
    ".....cbbbbc.....",
    ".....bbbbbb.....",
    ".cc..bbbbbb..cc.",
    "cbbc.bbbbbb.cbbc",
    "bbbbmbbbbbbmbbbb",
    "bbbbmbbbbbbmbbbb",
    ".bbbbmbbbbmbbbb.",
    "..dddddddddddd..",
  ];
  FRENTE.forEach((l, k) => { if (l.length !== 16) throw new Error("FRENTE linha " + k + " " + l.length); });
  const frenteP = (f, i, j) => {
    const ch = FRENTE[j] && FRENTE[j][i];
    if (!ch || ch === ".") return null;
    return ch === "m" ? tom("marinho", 2) : ch === "c" ? T(1) : cor(ch);
  };

  G("cocorrego", null, [0, 0, 0]);
  G("corpo", "cocorrego", [0, 10, 0]);
  G("cabeca", "corpo", [0, 40, -2]);
  G("crista", "cabeca", [0, 52, -3]);
  // MASSA em cunha: baixa na testa e alta atrás (rx + sobe a ponta de trás); os planos são só a franja dela
  C("crista", [-2, 52, -10], [4, 3, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 52, -10] });   // v23: 1 px mais baixa
  C("crista", [-5, 52, -8], [10, 2, 9], massa, { nome: "crista_base" });
  // planos de perfil: o do meio mais alto; os de fora 3 px mais baixos e abrindo para trás
  C("crista", [0, 52, -10], [0, 12, 20], lado, { nome: "crista_lado_m" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    // v23 (revisão: de frente apareciam de fio, "fiapos de 1 px"): abrem 25° para trás e sobem de novo — de frente
    // mostram a FACE (mechas largas dos dois lados da folha do meio) e de lado continuam varrendo para trás
    G(`crista_lado_${l}`, "crista", [3 * s, 52, -10], [0, 12 * s, 0]);   // v24: quase paralelos de novo, escondidos atrás do leque
    C(`crista_lado_${l}`, [3 * s, 47, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });   // 5 px abaixo do meio: de frente a folha do meio é a mais alta
  }
  // plano de frente (3 folhas), deitado para trás
  C("crista", [-8, 51.5, -7.5], [16, 10, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });
  return Cube.all.length;
};
"ok";
