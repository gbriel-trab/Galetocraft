// Pirococó #001 v120 — PARTE 6: CAUDA TRIPLA DE GOTAS (29/11, rodada t12 — t11 em ../salvo_2911_cauda_t11.js, t10 em ../salvo_2911_cauda_t10.js, t9 em ../salvo_2911_cauda_t9.js, t8 em ../salvo_2911_cauda_t8.js, t7 em ../salvo_2911_cauda_t7.js; t7 pelo plano do modelo completo — PLANO_COMPLETO.md).
// O que já falhou (versões em ../salvo_2911_cauda_t*.js): t1 gotas encostadas = PAREDE; t3 chapa recortada = VARETA de
// perfil; t4 ombro claro + gargalo + conta em cima = GARRAFA COM ROLHA; t5 fio acima da conta = PAVIO; t5B sólido único =
// caixa/abóbora; t6 bulbo cúbico + gargalo largo = POTINHO, peças espaçadas em diagonal ligadas por fios = VARAL (a lição
// v91 "corrente de OSSOS com a geometria reta para baixo dentro de cada osso" não tinha sido aplicada).
// Receita do crítico (v120full):
// - cada cordão = 3 OSSOS encadeados (elo = conta + gota), pivô no alto da conta; só o osso gira (de fora 32/27/22°,
//   abrindo para o lado; do meio 46/41/36°, mais alto e mais para trás, nunca entre as coxas);
// - gota = 3 sólidos coaxiais: ESPINHA (W−2) × 0,75H, BOJO W × 0,42H com a base 1 u acima da base da espinha (fundo
//   redondo), PONTA 2 × ≤ 2,4 no topo (na G1 a espinha já é a ponta); G1 4,2 × 6,5 · G2 5 × 8 · G3 5,8 × 9,5;
// - contas 2 × 2 × 2 (debaixo do medalhão uma dupla 2 × 3,5 × 2), metidas 0,5 u; nenhum fio;
// - pintura sem canto preto: bojo ouro (frente 0,2, lados 0,3, topo 1,2) com a chama em U vermelho, miolo laranja e
//   1 px amarelo; espinha fora do bojo em ouro 1,4–1,8 (sombra quente); glowmask só no bojo (nomes cauda_*).
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  const contaP = (dupla) => (f, i, j, w, h) => {
    if (f === "up") return tom("plilas", 0);
    if (f === "down") return tom("plilas", 2);
    if (dupla && j === Math.floor(h / 2)) return tom("pvinho", 3);           // anel escuro: 2 contas
    return tom("plilas", j === 0 ? 1 : 1);
  };
  // OURO (t7 marrom/tampa; t8 cabo escuro = lanterninha; t9 tons quebrados arredondavam = manteiga chapada) → tons
  // INTEIROS da pouro: costas e topo 1 (#fdb23e, o ouro da ficha), lados e frente 2, baixo 2 com a beira 3
  const ouro = (f) => tom("pouro", f === "up" || f === "south" ? 1 : 2);
  // (crítico t10: o toco e a face de baixo em tom 3 apareciam de costas (o cordão inclina 16–48°) como FENDA de cofrinho /
  // base de garrafa) → baixo e toco em 2, o 3 só em 1 px da beira
  // (crítico t11: a moldura de 1 px em 3 na face de baixo, vista de costas pela inclinação, lia GAVETA/fundo de pote) →
  // lisa em 2, só a fileira da beira da FRENTE (j = h − 1: vira a linha de baixo da silhueta de costas) em 3
  const baixoP = (i, j, w, h) => tom("pouro", j === h - 1 ? 3 : 2);
  const espP = (k, H, we) => (f, i, j, w, h) => {
    if (f === "down") return baixoP(i, j, w, h);
    const yc = h - j - 0.5;                                                  // altura do texel desde a base da espinha
    if (f === "south" && k > 0) {
      const sobe = yc - (1 + 0.42 * H), n = k === 1 ? 2 : 3;
      if (sobe > -0.5 && sobe < n) {
        const meio = w % 2 ? [Math.floor(w / 2)] : (sobe > n - 1 ? [w / 2 - 1] : [w / 2 - 1, w / 2]);
        if (meio.includes(i)) return tom("plaranja", 2);                    // (t10: plaranja 1 sobre o ouro 1 tinha ΔV 2)
      }
    }
    return ouro(f);
  };
  // JUNTA (crítico t10: a conta e a ponta tinham o MESMO corte 2 × 2 e se cruzavam 0,5 u = Z-FIGHTING, listras piscando)
  // → conta + ponta = UMA peça por elo, altura inteira para o texel cair na grade: de fora 2 × 5 × 2 (3 px roxos: conta |
  // anel | conta, 2 px de ouro), meio 2 × 4 × 2 (2 roxos + 2 de ouro); só o ouro passa na glowmask (a cor roxa não passa
  // no limiar)
  const juntaP = (hRoxo) => (f, i, j, w, h) => {
    if (f === "up") return tom("plilas", 0);
    if (f === "down") return tom("pouro", 2);
    // (crítico t11: o anel no meio de 3 px roxos lia 2 contas/mola) → o escuro no TOPO (sombra debaixo da gota de cima) e
    // 2 px roxos = 1 conta
    if (j < hRoxo) return hRoxo >= 3 && j === 0 ? tom("pvinho", 3) : tom("plilas", 1);
    return ouro(f);
  };
  // CHAMA (t7: U nas 4 faces = 2 chamas; t8: ilha no lado = 2ª janelinha; t9: língua solta = cadeado; t10: de perfil a gota
  // era um FRASQUINHO liso e os 2 px amarelos puros liam botão aceso) → de costas: U vermelho com o fundo 1 px acima da
  // beira, miolo e língua em #f08230 (plaranja 2, o tom da ficha) do fundo do U até a espinha, sem amarelo; de LADO a
  // chama DOBRA a quina (marca que dobra a quina, nunca repetida inteira): 1 coluna vermelha a 1 px da quina de costas
  // na altura do U + o fundo do U seguindo 2 px = um "L"; o lado em 2 com as 2 colunas junto das costas em 1 (luz) e
  // 1 px de 3 na beira da frente e na fileira de baixo
  const bojoP = (fora) => (f, i, j, w, h) => {
    if (f === "down") return baixoP(i, j, w, h);
    if (f === "up") return tom("pouro", 1);
    const b = h - 1 - j, terco = Math.ceil(h * 2 / 3);
    if (f === "east" || f === "west") {
      const db = f === "east" ? i : w - 1 - i;                               // colunas a partir da quina de costas
      if (b === 1 && db <= 1) return tom("pcrista", 1);                      // fundo do U dobrando a quina
      if (db === 1 && b >= 1 && b < terco) return tom("pcrista", 1);         // braço do U no lado
      if (b === 0 || db === w - 1) return tom("pouro", 3);
      return tom("pouro", db <= 2 ? 1 : 2);
    }
    if (f !== "south") return tom("pouro", 2);
    const meio = w % 2 ? [Math.floor(w / 2)] : [w / 2 - 1, w / 2];
    if (b === 1 && i >= 1 && i <= w - 2) return tom("pcrista", 1);           // fundo do U
    if (b >= 1 && b < terco && (i === 1 || i === w - 2)) return tom("pcrista", 1);   // braços do U
    if (b >= 2 && meio.includes(i) && i > 1 && i < w - 2) return tom("plaranja", 2); // língua até o topo
    if (b >= 2 && b < terco && i > 1 && i < w - 2) return tom("plaranja", 2);
    if (b === 0) return tom("pouro", 2);
    if (b === h - 1 && i === (fora ? 0 : w - 1)) return tom("pouro", 0);    // brilho na quina de cima-fora
    return ouro(f);
  };
  // (t11: largura da FICHA, INVENTARIO ±2 / ±2,3 / ±2,5 → 4 / 4,6 / 5,2; com 4,2 / 5 / 5,8 as gotas vizinhas encostavam)
  const GOTAS = window.CAUDA_GOTAS ?? [[4, 6.5], [4.6, 8], [5.2, 9.5]];
  // (crítico t10: de costas a G3 do meio encostava nas G2 de fora (vão 0,5–1 u) = FAIXA) → medido no mapa de COSTAS da
  // ficha: centros dos cordões de fora em ±6 (y 29), ±6,3 (y 22), ±8 (y 13); medalhões em ±4,5–5 → cordões e medalhões
  // em ±5,5 abrindo 8° (centros 6,2 / 7,3 / 8,7; vão entre gotas vizinhas ≥ 2 no meio e embaixo, 1,55 logo abaixo dos
  // medalhões, onde a ficha também tem as contas juntas)
  const ABRE = window.CAUDA_ABRE ?? 8;
  const CORDOES = [
    // (crítico t7: voltar só 5° por elo dava VARA reta = "espetinho"; v91: "1º inclina, os outros voltam = curva da
    // gravidade") → ~30° de curva: de fora 48/32/16, meio 64/48/34 (arqueia alto)
    { n: "m", x: 0, ang: [64, 48, 34], abre: 0 },
    { n: "d", x: -(window.CAUDA_X ?? 5.5), ang: window.CAUDA_ANG ?? [48, 32, 16], abre: ABRE },   // (sinal medido no mundo: + abre o cordão de x− para fora)
    { n: "e", x: (window.CAUDA_X ?? 5.5), ang: window.CAUDA_ANG ?? [48, 32, 16], abre: -ABRE },
  ];
  G("cauda", "corpo", [0, 35.4, 7.2]);
  for (const cd of CORDOES) {
    let pai = "cauda", yT = 35.4;
    const x = cd.x, z = 7.2;
    for (let k = 0; k < 3; k++) {
      const osso = `cauda_${cd.n}_${k}`;
      const rel = k === 0 ? cd.ang[0] : cd.ang[k] - cd.ang[k - 1];
      G(osso, pai, [x, yT, z], [rel, 0, k === 0 ? cd.abre : 0]);
      const [W, H] = GOTAS[k], we = W - 2;
      let yb;
      if (k === 0) {
        C(osso, [x - 1, yT - 3.5, z - 1], [2, 3.5, 2], contaP(true), { nome: `conta_${cd.n}_${k}` });
        yb = yT - 3 - H;
        // (crítico t11: com a G1 em W 4 a espinha (W − 2 = 2) ficou com o MESMO corte 2 × 2 da conta e da junta de baixo =
        // Z-FIGHTING nas 2 juntas) → espinha da G1 2,4 (o bojo continua 4)
        const we1 = Math.max(we, 2.4);
        C(osso, [x - we1 / 2, yb, z - we1 / 2], [we1, H, we1], espP(k, H, we1), { nome: `gota_${cd.n}_${k}_esp` });
      } else {
        const hR = cd.n === "m" ? 2 : 3, Hc = hR + 2;
        C(osso, [x - 1, yT - Hc, z - 1], [2, Hc, 2], juntaP(hR), { nome: `gota_${cd.n}_${k}_ponta` });
        const topoEsp = yT - Hc + 0.3;                                       // espinha metida 0,3 u no ouro da junta
        yb = topoEsp - 0.75 * H;
        C(osso, [x - we / 2, yb, z - we / 2], [we, 0.75 * H, we], espP(k, H, we), { nome: `gota_${cd.n}_${k}_esp` });
      }
      C(osso, [x - W / 2, yb + 1, z - W / 2], [W, 0.42 * H, W], bojoP(x >= 0), { nome: `cauda_${cd.n}_${k}_bojo` });
      pai = osso; yT = yb + 0.5;                                              // o próximo elo pende do fundo da gota
    }
  }
  return Cube.all.length;
};
"ok";
