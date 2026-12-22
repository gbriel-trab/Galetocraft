// Quartzaló #013 v22 — CABEÇA do zero pela ficha (CRISTA DE QUARTZO, rosto do PERFIL e do 34).
// Cabeça PEQUENA (5 × 5 × 5, ~14 % da altura) ferrugem com bochecha e garganta creme; olho amarelo 2 × 2 bravo que
// dobra a quina (pupila só na frente), sobrancelha ferrugem-escura em V; bico amarelo em GANCHO (2 peças + maxila);
// barbela vermelha de 2 gotas pendurada da GARGANTA, sob a base do bico (dono 06/12: na ponta lê língua); CRINA da
// cabeça em planos varrendo para trás; CRISTA de 4 cristais em pétala inclinados para trás, os do meio mais altos.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 26, -5]);
  G("maxila", "cabeca", [0, 27.5, -9]);
  G("barbela", "cabeca", [0, 27, -8.75]);
  G("crista", "cabeca", [0, 31, -6]);
  G("palpebra_d", "cabeca", [-2, 28, -8.5]);
  G("palpebra_e", "cabeca", [2, 28, -8.5]);

  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t)), "liso"];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t)), "liso"];
  // FRENTE 5 × 5 (i = x + 2,5; j = 31 − y). M ferrugem · D sobrancelha · Y íris · P pupila · C creme
  const ROSTO = ["MMMMM", "DMMMD", "YDMDY", "YCCCY", "CCCCC"];   // b: olho de lado (de frente lia coruja)
  // LADO 5 × 5 (k = z + 8,5 da frente para trás): o olho dobra a quina (2 colunas), sem pupila; creme na bochecha
  const LADO = ["MMMMM", "DDDMM", "YPMMM", "YYCMM", "CCCMM"];   // b: 1 pupila, só no lado
  const COR = {
    D: ["mroxo", 4, "liso"], Y: ["molho", 1, "liso"], y: ["molho", 2, "liso"], P: ["molho", 4, "liso"],
  };
  C("cabeca", [-2.5, 26, -8.5], [5, 5, 5], (f, x, y, z) => {
    const j = Math.floor(31 - y);
    if (f === "north") {
      const ch = ROSTO[j][Math.floor(x + 2.5)];
      if (ch === "M") return fer(0.8 + Math.abs(x) * 0.2);
      if (ch === "C") return cre(0.6 + Math.abs(x) * 0.3);
      return COR[ch];
    }
    if (f === "east" || f === "west") {
      const k = Math.floor(z + 8.5), ch = LADO[j][k];
      if (ch === "M") return fer(1 + k * 0.2 + j * 0.15);
      if (ch === "C") return cre(1 + k * 0.3);
      return COR[ch];
    }
    if (f === "up") return fer(0.4 + Math.abs(x) * 0.2);
    if (f === "down") return z < -6 ? cre(1.6) : fer(2.4);
    return fer(1.6 + j * 0.15);
  }, { nome: "cabeca" });
  // pálpebras (a piscada as leva para fora): 1 × 2 × 1 escondidas logo atrás do olho da frente
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 1.5 : -2.5, 27, -8.45], [1, 2, 1], () => fer(1.4), { nome: `palpebra_${s < 0 ? "d" : "e"}` });

  // BICO em gancho: o alto 2 × 2 × 2 saindo da cara, a ponta 2 × 1 × 1 caindo na frente-embaixo; maxila 2 × 1 × 1
  C("cabeca", [-1, 28, -10.5], [2, 2, 2], (f, x, y, z) => ["mbico", f === "up" ? 0 : f === "down" ? 3 : f === "north" ? 1 : y > 29 ? 1 : 1.8, "liso"], { nome: "bico" });
  C("cabeca", [-1, 27, -11.5], [2, 2, 1], (f, x, y) => ["mbico", f === "up" ? 0.4 : y < 28 ? 3 : 1.4, "liso"], { nome: "bico_gancho" });
  C("maxila", [-1, 27, -10.5], [2, 1, 2], (f) => ["mbico", f === "down" ? 3.4 : 2.4, "liso"], { nome: "maxila" });

  // BARBELA: 2 gotas 1 × 3 × 1 juntas, presas na garganta logo abaixo da base do bico (frente em z −9,25: 0,75 u à
  // frente da cara, atrás da ponta do bico em −11,5); luz em cima, fundo escuro
  for (const s of [-1, 1])
    C("barbela", [s < 0 ? -1 : 0, 24, -9.25], [1, 3, 1], (f, x, y) => {
      const j = Math.floor(27 - y);
      if (f === "up") return ["mverm", 1, "liso"];
      if (f === "down") return ["mverm", 3.4, "liso"];
      return ["mverm", 0.8 + j * 0.8 + (f === "north" ? 0 : 0.4), "liso"];
    }, { nome: `barbela_${s < 0 ? "d" : "e"}` });

  // CRINA DA CABEÇA (ficha CRISTA DE QUARTZO: mechas ferrugem varrendo da testa para trás e para os lados, por cima da
  // nuca): 1 plano por lado 9 × 8 colado ao lado da cabeça, atrás do olho, as pontas saindo para trás; nos ossos
  // orelha_* (as animações os balançam)
  const MECHA = [
    "..XXXXX",
    ".XXXXXX",
    "XXXXXXX",
    ".XXXX.X",
    "..XXX..",
  ];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`orelha_${l}`, "cabeca", [s * 2.5, 29, -5]);
    C(`orelha_${l}`, [s * 2.6, 26, -6], [0, 5, 7], (f, x, y, z) => {
      const k = Math.floor(z + 6), j = Math.floor(31 - y), L = MECHA[j];
      if (!L || L[k] !== "X") return null;
      const ponta = !L[k + 1] || L[k + 1] !== "X";
      return fer(ponta ? 2.2 : 0.6 + j * 0.2 + (Math.floor(k / 2) % 2) * 0.5);
    }, { nome: `mecha_${l}`, rot: R(0, s * 20, 0), pivo: [s * 2.6, 28, -6] });
  }

  // CRISTA DE QUARTZO: 4 pétalas 2 × h × 1 em leque, inclinadas 25° para trás, as do meio mais altas; face clara de um
  // lado e lilás do outro (faceta), a ponta cortada em diagonal
  // b: 4 cristais 2 × h × 2 (de perfil cada um mostra a folha), em leque para os lados (rz) e para trás (rx); os de
  // fora mais deitados para trás, os do meio mais altos. Faces de lado nos tons 0–1 (o motor escurece o lado ×0,6)
  const CRIST = [[-2, 4, 30, 50, 1], [-0.75, 5, 10, 35, -1], [0.75, 5, -10, 42.5, 0], [2, 4, -30, 55, 1.5]];   // c: pétalas 35–55° para trás
  CRIST.forEach(([cx, h, rz, rx, dz], n) => {
    const x0 = cx - 1, y0 = 30.5, z0 = -6.5 + dz;
    C("crista", [x0, y0, z0], [2, h, 2], (f, x, y, z) => {
      const topo = y > y0 + h - 1, ponta = topo && (z > z0 + 1);
      if (ponta && f !== "down") return null;
      if (f === "up") return ["mquartzo", 0, "liso"];
      if (f === "down") return ["mquartzo", 3, "liso"];
      const sobe = (y0 + h - y) / h;
      if (f === "north") return ["mquartzo", (x < cx ? 0 : 1) + sobe, "liso"];
      if (f === "south") return ["mquartzo", 1.6 + sobe, "liso"];
      return ["mquartzo", 2 + sobe * 0.6, "liso"];   // c: lado lilás
    }, { nome: `cristal_${n}`, rot: R(rx, 0, rz), pivo: [cx, y0, z0 + 1] });
  });
  return "cabeca ok";
};
