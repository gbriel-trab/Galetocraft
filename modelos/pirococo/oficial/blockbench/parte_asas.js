// Pirococó #001 v10 — ASAS fechadas em manto (esboço, 20/11/2026), no molde das asas da Esporocó v12.
// Ficha de frente: as asas pendem dos ombros, abrem até ±11,5 na altura 19 e terminam em penas pontudas na altura
// ~6 (as de fora mais longas); por dentro, junto das pernas, aparecem as penas cobre. De lado a asa deita para trás.
// A GARRA DA ASA (mão de ouro com 2 unhas escuras) fica na frente da barriga, nos lados do peito creme.
//   - cobertura 6 × 9 × 9 e penas 6 × 17 × 12 RECORTADA em penas (e1: caixa + 2 planos de pontas liam "laje" com
//     o fundo reto);
//   - garra: mão 2 × 2 × 2 + plano 3 × 4 à frente dela com os dedos de ouro e as 2 unhas em gancho.
// O osso pende do ombro a prumo (aberta 4° ela ia a ±12,8 embaixo = "manto em trapézio"; a ficha desce quase reta em
// ±11,5) e deita 10° para trás. A asa é GROSSA (6 de largura, |x| 4,5–11): de frente ela
// envolve o lado do corpo até perto do peito, como o manto da ficha (com 4 de largura ela lia "manga solta").
window.PARTE_asas = () => {
  const { G, C, X, tom } = PC;
  const L = (r, t = 2) => (f) => tom(r, f === "up" ? t - 1 : f === "down" ? t + 1 : t);

  // PENAS = 1 caixa 6 × 17 × 12 com a metade de baixo de cada face RECORTADA em penas de 3 px (ponta de 1 px no
  // centro, linha escura entre as penas). De qualquer lado aparece a silhueta de penas soltas, e pelos vãos aparece
  // o avesso da face oposta (outra camada de penas). Sem tampa embaixo. Comprimentos (em linhas, de cima):
  //   frente: pena de fora 17 (até o chão da asa), de dentro 13 com a pena cobre por dentro (como na ficha);
  //   lado: 12, 14, 16, 17 (da frente para trás: as de trás mais longas); costas: 17, 15.
  // Pintura (rodada 2): PC.penaLonga (borda clara, sombra entre penas, ponta clara, vermelho → carmim pela altura do
  // mundo) e, na cobertura, PC.coberta (escamas). A face de dentro fica 1 tom mais escura.
  const fora = (s, f) => (s < 0 && f === "east") || (s > 0 && f === "west");
  const penas = (s) => (f, i, j, w, h) => {
    const y = 21 - j - 0.5;
    if (f === "down") return null;
    if (f === "up") return tom("verm", 1);
    if (f === "north") return PC.penaLonga(s < 0 ? i : w - 1 - i, [17, 13], i, j, y, { cobre: 2 });   // r8: a pena cobre aparece desde a altura da garra, como na ficha
    if (f === "south") return PC.penaLonga(s < 0 ? w - 1 - i : i, [17, 15], i, j, y);
    const u = Math.floor((1 - PC.frente(f, i, w)) * w);          // 0 = coluna da frente
    return PC.penaLonga(u, [12, 14, 16, 17], i, j, y, fora(s, f) ? {} : { esc: 1 });
  };
  // r7: o topo é pena vista de cima (fileiras de pontas, 1 tom abaixo), sem a linha clara de quina: liso e claro
  // ele lia "tampa de caixa" em 3/4
  const cobertura = (s) => (f, i, j, w, h) => {
    const y = 29 - j - 0.5;
    if (f === "up") return tom("verm", (j % 3 === 2 && i % 3 !== 1) ? 3 : 2);
    if (f === "down") return tom("verm", 3);
    if (f === "north") return PC.coberta(s < 0 ? i : w - 1 - i, j, y);
    if (f === "south") return PC.coberta(i, j, y, { desl: 1 });
    const u = Math.floor((1 - PC.frente(f, i, w)) * w);
    return PC.coberta(u, j, y, fora(s, f) ? {} : { esc: 1 });
  };
  // mão da garra: ouro com a luz em cima e a sombra embaixo
  const mao = (f, i, j, w, h) => tom("ouro", f === "up" ? 0 : f === "down" ? 3 : f === "north" ? (j === 0 ? 1 : 2) : 3);
  // unhas da garra (3 × 4, u = 0 na borda de fora): 2 ganchos escuros curvando para dentro, À FRENTE da mão (na e3
  // ficavam atrás dela e a mão lia "punho")
  // r6: 4 × 5, só as 2 unhas escuras LONGAS em gancho saindo da mão (com dedos de ouro no plano a mão lia "bloco
  // de ouro"; o revisor via "cubo dourado")
  const UNHAS = ["D.D.", "D.D.", "d.d.", ".d.d", ".d.d"];
  const unhas = (s) => (f, i, j, w, h) => { const ch = UNHAS[j][s < 0 ? i : w - 1 - i]; return ch === "d" ? tom("marrom", 4) : ch === "D" ? tom("marrom", 1) : ch === "g" ? tom("ouro", 2) : null; };

  G("pirococo", null, [0, 0, 0]);
  G("corpo", "pirococo", [0, 14, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const a = `asa_${l}`;
    // r6: gira 12° em torno do eixo vertical (a borda de dentro vem para a frente): a asa ABRAÇA o corpo como na
    // ficha 3/4 e de frente mostra uma fatia do lado (o revisor lia "manto reto")
    G(a, "corpo", [6.5 * s, 29.5, -0.5], [10, -12 * s, 0]);
    C(a, [X(s, 4.5, 10.5)[0], 20, -5], [6, 9, 9], cobertura(s), { nome: `${a}_cobertura` });
    // penas e pontas num osso próprio que deita mais 6° (de lado a asa varre para trás, sem virar laje)
    const pn = `${a}_penas`;
    G(pn, a, [8 * s, 21, -0.5], [6, 0, 3 * s]);   // e fecha 3° embaixo: a borda de fora arredonda como na ficha
    C(pn, [X(s, 5, 11)[0], 4, -6.5], [6, 17, 12], penas(s), { nome: `${a}_penas` });
    C(a, [X(s, 3, 5)[0], 21, -8.5], [2, 2, 2], mao, { nome: `${a}_garra` });
    C(a, [X(s, 2, 6)[0], 17, -8.6], [4, 5, 0], unhas(s), { nome: `${a}_unhas` });
  }
  return Cube.all.length;
};
"ok";
