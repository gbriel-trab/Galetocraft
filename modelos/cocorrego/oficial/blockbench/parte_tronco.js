// Cocórrego #002 v6 — TRONCO, refeito do zero na escala do estudo de 19/11 (~61 u de altura, 1,39 px por pixel do
// Minecraft). Silhueta em PERA por degraus, como os corpulentos do Cobblemon (Empoleon, Snorlax):
//   ombros 24 → peito 26 → faixa 29 → saia 28 → barra 30.
// Gola reforçada em volume (anel + 2 lapelas cruzando até a faixa), capuz caído atrás em 2 degraus (ponta),
// faixa de corda com nó, 2 laços e 2 borlas. Pintura por volume (claro em cima → escuro embaixo, contínuo do
// ombro à barra), estampas grandes: 1 tomoe de cada lado, onda na barra, nuvem grande nas costas.
window.PARTE_tronco = () => {
  const { G, C, X, tom, sv, frente } = PC;
  const E = window.EST;
  const Y0 = 9, Y1 = 40;
  const lz = y => 0.9 * ((Y0 + Y1) / 2 - y) / ((Y1 - Y0) / 2);     // −0,9 no ombro … +0,9 na barra
  const LAR = (y, i, j, d = 0) => sv("laranja", 2 + lz(y) * 0.6 + d, i, j);   // v25: degradê mais curto (liso na saia)
  const MAR = (y, i, j, d = 0) => sv("marinho", 2 + lz(y) * 0.6 + d, i, j);
  const xw = (f, i, w, x0) => f === "south" ? x0 + w - i - 0.5 : x0 + i + 0.5;   // x do mundo do texel

  // lapela: do pescoço (±8, 39) até cruzar no meio da faixa (∓1, 25)
  const xL = (y, s) => s * (8 - (39 - y) * 9 / 14);
  const frenteAlta = (x, y, i, j) => {
    const d = Math.min(Math.abs(x - xL(y, -1)), Math.abs(x - xL(y, 1)));
    if (d <= 2.6) return tom("marinho", 2);                        // debaixo da lapela 3D
    if (y > 27 && Math.abs(x) < xL(y, 1) - 2.5) {                  // V do peito: penugem azul-clara
      const fila = Math.floor((39 - y) / 3);
      const marca = (39 - y) % 3 < 1 && (Math.floor(x + 20) + fila * 2) % 4 === 0;
      return marca ? tom("azulclaro", 3) : sv("azulclaro", 1.6 + (39 - y) * 0.08, i, j);
    }
    const ax = Math.abs(x);
    if (ax > 6 && ax < 12 && y > 27 && y < 33) {                   // símbolo 6 × 6 de cada lado, fora da lapela
      const t = E.tomoe(Math.floor(ax - 6), Math.floor(33 - y));
      if (t) return t;
    }
    return LAR(y, i, j, y < 27 ? 0.6 : 0);                         // sombra logo acima da faixa
  };
  const costas = (x, y, i, j) => {
    const yb = 38 - (13 - Math.abs(x)) / 1.625;                    // borda de baixo do capuz (triângulo)
    if (Math.abs(x) < 13 && y < yb - 0.3 && y > yb - 1.8 && y > 26) return tom("marinho", 4);   // sombra do capuz no painel
    if (y < 20 && y > 10) {                                        // nuvem grande (22 × 10)
      const ch = E.nuvem(Math.floor(x + 11), Math.floor(20 - y));
      if (ch) return ch === "w" ? tom("branco", y < 12 ? 2 : 1) : tom("marinho", 2);
    }
    return MAR(y, i, j);
  };
  const lado = (f, i, j, w, y) => frente(f, i, w) < 0.28 ? MAR(y, i, j, frente(f, i, w) < 0.06 ? 1 : 0) : LAR(y, i, j);

  const torso = (f, i, j, w, h) => {
    const y = 38 - j - 0.5;
    if (f === "up") return tom("laranja", 1);
    if (f === "down") return tom("laranja", 4);
    if (f === "north") return frenteAlta(xw(f, i, w, -13), y, i, j);
    if (f === "south") return costas(xw(f, i, w, -13), y, i, j);
    return lado(f, i, j, w, y);
  };
  const barriga = (f, i, j, w, h) => {
    if (f === "north") return frenteAlta(xw(f, i, w, -13), 37 - j - 0.5, i, j);
    if (f === "up") return tom("laranja", 1);
    if (f === "down") return tom("laranja", 4);
    return tom("laranja", 2);
  };
  const ombros = (f, i, j, w, h) => {
    const y = 40 - j - 0.5;
    if (f === "up") return (i < 2 || i >= w - 2) ? tom("laranja", 0) : tom("marinho", 1);
    if (f === "north") return frenteAlta(xw(f, i, w, -12), y, i, j);
    if (f === "south") return MAR(y, i, j);
    return lado(f, i, j, w, y);
  };
  const abertura = y => 1.5 + (16 - y) * 0.45;                     // meia largura da abertura da frente (hakama)
  // saia + barra numa caixa só (30 × 14 × 24): em cima laranja com o debrum no meio; nos 7 px de baixo a barra
  // (1 linha laranja, a onda de 4 px e 2 linhas marinho) e a abertura da frente mostrando o hakama
  const saia = (f, i, j, w, h) => {
    const y = 23 - j - 0.5, jb = j - 7;                           // jb = linha dentro da barra (0..6)
    if (f === "up") return tom("laranja", 2);
    if (f === "down") return tom("marinho", 4);
    if (f === "south") return costas(xw(f, i, w, -15), y, i, j);
    let u = i;
    if (f === "north") {
      const x = xw(f, i, w, -15), ax = Math.abs(x), ow = y > 16 ? 1 : abertura(y);
      if (ax < ow) return tom("marinho", y > 16 ? 2 : 3);          // debrum em cima, hakama na abertura embaixo
      if (y <= 16 && ax < ow + 1) return tom("marinho", 1);
      if (y > 17 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // v25: prega do tecido (1 tom abaixo)
      u = Math.floor(ax);                                           // espelhado: as ondas viram para o meio
    } else if (frente(f, i, w) < 0.28) return MAR(y, i, j);
    if (jb >= 5) return tom("marinho", jb === 6 ? 3 : 2);
    const ch = jb >= 0 ? E.onda(u + 2, jb, Math.floor((u + 2) / 8) % 2 === 0) : null;   // gancho em arcos alternados
    if (ch) return ch === "w" ? tom("branco", jb >= 3 ? 2 : 1) : tom("marinho", 2);
    if (jb >= 0) return tom("laranja", 2);                          // laranja LISO junto da espuma
    return LAR(y, i, j, j === 0 ? 0.8 : 0);                         // sombra sob a faixa
  };
  const gola = (f, i, j, w, h) => {
    if (f === "up") return (i < 2 || i >= w - 2 || j < 2 || j >= h - 2) ? tom("marinho", 0) : tom("marinho", 1);   // v25: no jogo ficava quase preta
    if (f === "down") return tom("marinho", 4);
    return sv("marinho", 1.4 + 1.2 * (j + 0.5) / h, i, j);
  };
  const lapela = s => (f, i, j, w, h) => {
    if (f === "up") return tom("marinho", 1);
    if (f !== "north") return tom("marinho", 3);
    const dentro = s < 0 ? i === w - 1 : i === 0;                   // borda de dentro (para o peito): filete claro
    const fora = s < 0 ? i === 0 : i === w - 1;
    return tom("marinho", dentro ? 0 : fora ? 3 : (j < 4 ? 1 : 2));
  };
  // v25: CAPUZ das costas como na ficha — um TRIÂNGULO largo de ombro a ombro que termina em ponta no meio das
  // costas, mais claro que o painel de trás (antes: placa retangular do mesmo tom com um V riscado).
  // Em cima, o rolo (caixa 26 × 5 × 3); embaixo, o pano em plano recortado 26 × 10.
  const capuz = (f, i, j, w, h) => {
    if (f === "up") return tom("marinho", 0);
    if (f === "down") return tom("marinho", 3);
    if (f === "south") return tom("marinho", j === 0 ? 0 : 1);     // borda de cima clara (rolo)
    return tom("marinho", 1);
  };
  const ponta = (f, i, j, w, h) => {
    const passo = w / 2 / h, hw = w / 2 - j * passo, m = Math.abs(i + 0.5 - w / 2);   // meia largura: 13 → 1,6
    if (m > hw) return null;
    if (m > hw - passo || j === h - 1) return tom("marinho", 0);   // borda de baixo clara (sem linha riscada por dentro)
    return tom("marinho", 1);
  };
  const faixa = (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", 1);
    if (f === "down") return tom("ouroc", 4);
    return E.corda(i, j, h);
  };
  const no = (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", 0);
    if (f === "down") return tom("ouroc", 4);
    if (f !== "north") return tom("ouroc", 2);
    if (j === h - 1) return tom("ouroc", 3);
    return tom("ouroc", (i === 0 || i === w - 1) ? 2 : (j === 0 ? 0 : 1));
  };
  const laco = (f, i, j, w, h) => {                                // laço: aro de corda com o miolo em sombra
    if (f === "up") return tom("ouroc", 0);
    if (f === "down") return tom("ouroc", 4);
    if (f !== "north") return tom("ouroc", 2);
    const borda = i === 0 || i === w - 1 || j === 0 || j === h - 1;
    return tom("ouroc", borda ? (j === 0 ? 0 : 1) : 3);
  };
  const borla = (f, i, j, w, h) => {
    if (f === "down") return tom("ouroc", 4);
    if (f === "up") return tom("ouroc", 2);
    if (j < 2) return tom("ouroc", j === 1 ? 4 : 2);              // amarração
    if (j === h - 1) return tom("ouroc", 3);                      // ponta da franja
    return tom("ouroc", i === 1 ? 0 : 1);                         // fio claro no meio
  };

  G("cocorrego", null, [0, 0, 0]);
  G("corpo", "cocorrego", [0, 10, 0]);
  C("corpo", [-15, 9, -12], [30, 14, 24], saia, { nome: "saia" });
  C("corpo", [-13, 23, -11], [26, 15, 21], torso, { nome: "torso" });
  C("corpo", [-12, 37, -9], [24, 3, 18], ombros, { nome: "ombros" });
  C("corpo", [-13, 26, -12], [26, 11, 1], barriga, { nome: "barriga" });
  C("corpo", [-16, 21, -13], [32, 5, 26], faixa, { nome: "faixa" });
  // gola reforçada: anel em volta do pescoço + 2 lapelas cruzando (a da direita do bicho por cima)
  C("corpo", [-12.5, 38, -9.5], [25, 5, 20], gola, { nome: "gola" });   // meio px para fora dos ombros (as faces coincidiam e cintilavam)
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const z = s < 0 ? -13.4 : -13;
    C("corpo", [8 * s - 2.5, 23.5, z], [5, 16, 1], lapela(s), { nome: `gola_lapela_${l}`, rot: [0, 0, 32.7 * s], pivo: [8 * s, 39, z + 0.5] });
  }
  // capuz caído: rolo atrás do pescoço + a ponta pendurada
  G("capuz", "corpo", [0, 42, 13], [-8, 0, 0]);                  // pendurado no rolo da gola: grosso em cima, encosta nas costas embaixo
  C("capuz", [-13, 38, 10], [26, 4, 3], capuz, { nome: "capuz" });
  C("capuz", [-13, 30, 13], [26, 8, 0], ponta, { nome: "capuz_ponta" });   // a ponta para 4 px acima da corda
  // nó, laços e borlas
  C("corpo", [-2, 21.5, -16], [4, 4, 3], no, { nome: "faixa_no" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`laco_${l}`, "corpo", [2 * s, 24, -14.5], [0, 0, -22 * s]);
    C(`laco_${l}`, [X(s, 2, 7)[0], 22.5, -15], [5, 4, 1], laco, { nome: `faixa_laco_${l}` });
    const x0 = s < 0 ? -3.2 : 0.2;
    G(`borla_${l}`, "corpo", [x0 + 1.5, 21.5, -14.5], [3, 0, -7 * s]);
    C(`borla_${l}`, [x0, 13.5, -15.5], [3, 8, 2], borla, { nome: `borla_${l}` });
  }
  return Cube.all.length;
};
"ok";
