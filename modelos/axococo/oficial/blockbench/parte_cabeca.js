// Axococó #008 v20 — CABEÇA (1 caixa de massa, rosto pintado: capuz lavanda, rosto creme, olhos azuis grandes com
// cílio, bochecha rosada), bico amarelo aberto (sorrindo) em 2 peças, barbela coral, CRISTA de pétalas rosa (3 planos +
// a faixa que desce pelas costas) e as BRÂNQUIAS de axolote (3 ramos por lado, planos com frondes).
// Ficha (23 u): cabeça ~10 × 8 (y 11–19), olho ~2 × 3 em y 14–17, x ±2,5; crista até y 23, ~7 u de largura em y 20,
// varrendo para trás até z +5 de perfil; brânquias de |x| 5 a ~11, em leque (para cima, reto, para baixo).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "corpo", [0, 11, -1]);
  G("maxila", "cabeca", [0, 13, -6.5]);
  G("crista", "cabeca", [0, 18, -2]);
  G("palpebra_d", "cabeca", [-4, 16, -5.5]);
  G("palpebra_e", "cabeca", [4, 16, -5.5]);

  // ROSTO de frente (x −5…5, y 19…11; coluna 0 = x −5): L lavanda, C creme, N contorno/cílio azul-noite, W brilho,
  // P pupila, A íris azul, R bochecha
  // e4 (prancha: o rosto lia cabeça lavanda com uma faixa creme; a ficha FRENTE tem o rosto CREME do olho para baixo,
  // lavanda só no alto, olhos grandes): olho 2 × 3 (brilho em cima à esquerda, pupila, íris azul embaixo), cílio N
  // c1 (crítico: "de perfil não tem olho", olho preto de pinguim, 0,50 da altura): o olho DOBRA A QUINA — 2 colunas
  // na frente (0–1 e 8–9) e 2 no lado, linhas y 14–17 (0,375 da cabeça, ficha 0,37); azul dominante: cílio em cima,
  // brilho e pupila só na coluna de dentro da frente, íris azul no resto; de lado íris sem pupila. 1 olho por lado
  // m1 (dono: "dá para melhorar"; prancha c2: o olho lia escuro e pequeno, 2 × 2 debaixo do cílio): olho AZUL 2 × 3
  // (azul claro e brilho em cima, pupila no meio da coluna de dentro, azul embaixo) e o cílio na fileira de cima
  const ROSTO = V.mapa([
    "LLLLLLLLLL",
    "LLLLLLLLLL",
    "NLLLLLLLLN",
    "WWWCLLCWWW",
    "PaWCCCCWaP",
    "AAWCCCCWAA",
    "RRCCCCCCRR",
    "CCCCCCCCCC",
  ], -5, 19);
  // m4 (crítico m3: "sem branco e colado na quina: lê olho de peixe"; faixa creme na testa): olho 3 × 3 com o BRANCO
  // em cima e na coluna de dentro, íris e pupila na quina (o olho continua dobrando para o lado: lê de perfil); testa
  // toda lavanda
  const COR = { L: ["alav", 1.6], C: ["acreme", 1.3], N: ["aolho", 3], W: ["aolho", 0], P: ["aolho", 4], A: ["aolho", 2], a: ["aolho", 1], R: ["abochecha", 1] };
  const LADO = (z, y) => {
    const k = Math.floor(z + 6.5);
    // m2 (crítico: o cílio na fileira inteira lia "pálpebra pesada, sono"; o olho colado no alto): o olho desce 1 tx
    // (2 tx de lilás em cima), o cílio só no pixel de fora + 1 tx no lado
    if (k === 0 && y >= 16 && y < 17) return "N";
    if (k <= 1 && y >= 13 && y < 16) return y >= 15 ? "W" : y >= 14 ? (k === 0 ? "P" : "A") : "A";
    if (k === 0 && y >= 12 && y < 13) return "R";
    return z < -3.5 && y < 14 ? "C" : "L";
  };
  C("cabeca", [-5, 11, -6.5], [10, 8, 9], (f, x, y, z) => {
    // m2b (régua: salto 22,3 — creme e lilás lisos em volta do olho azul): traços verticais de 2 tons vizinhos
    if (f === "north") {
      const c = ROSTO(x, y) || "L", alt = (Math.floor(x + 5) + Math.floor((19 - y) / 2)) % 2;
      if (c === "C") return ["acreme", 1 + alt, "liso"];
      if (c === "L") return ["alav", 1 + alt, "liso"];
      return COR[c];
    }
    if (f === "east" || f === "west") { const c = LADO(z, y); return c === "L" ? ["alav", 1.8 + (z + 6.5) / 9 * 0.6] : COR[c]; }
    if (f === "down") return ["acreme", 2.4];
    if (f === "up") return ["alav", 1];
    return V.FAIXA(x, y) || ["alav", 2.4];
  }, { nome: "cabeca" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -4.9 : 1.9, 13, -6.4], [3, 3, 3], () => ["alav", 1.6, "liso"], { nome: `palpebra_${l}`, inflate: 0.05 });

  // BICO aberto (sorriso): o de cima 3 × 2 × 2, a maxila 3 × 1 × 2 (osso próprio, abre no idle)
  C("cabeca", [-1.5, 13, -8.5], [3, 2, 2], (f, x, y, z) => (f === "down" ? ["acoral", 4] : ["abico", f === "up" ? 0.6 : y < 14 ? 2 : 1]), { nome: "bico" });
  C("maxila", [-1.5, 12, -8.2], [3, 1, 2], (f) => (f === "up" ? ["acoral", 4] : ["abico", f === "down" ? 3 : 2]), { nome: "maxila" });
  // BARBELA coral: 2 lóbulos debaixo do bico, por cima do peito
  for (const [x0, l] of [[-2, "d"], [0, "e"]])
    C("cabeca", [x0, 9, -7.2], [2, 3, 1], (f, x, y) => (f === "north" && y > 10 && (l === "d" ? x < -1 : x < 1) ? ["acoral", 0.8] : ["acoral", f === "south" ? 3 : 2]), { nome: `barbela_${l}` });   // c1: 2 × 3, 1 u mais baixa

  // CRISTA: pétalas rosa translúcidas (de perfil uma chama que sobe da testa e varre para trás; de frente 3 pétalas)
  // plano do meio: z −6…+6, y 17…24 (linhas de cima para baixo; colunas de z −6 a +6)
  // e5 (perfil: a crista lia uma tenda pequena; a ficha PERFIL é um topete grande que sobe da testa e varre para trás
  // até passar da nuca): 14 colunas (z −6…+8), alto em y 25
  // c1 (crítico: "espanador salpicado", menor que a ficha): plano de perfil 16 × 10 (z −6…10, y 17…27), a pétala
  // principal sobe da testa até y 27, varre para trás passando ~5 u da nuca (z 2,5) e enrola a ponta para cima;
  // pintura em faixas: beira de cima ffc2d8, corpo ffb3cf, nervura f9a2c3, raiz f590b6 — nada salpicado
  // m2 (crítico: "espinhos e vidro quebrado cor de malva"; ficha: um penacho de CACHOS redondos): o plano de perfil é
  // feito de 3 cachos (círculos rasterizados: borda em degrau de 1 px, nada de ponta), o da frente na frente; base
  // #ffa9c6, metade de baixo de cada cacho #fc93b6, e o #dc6890 só na linha de 1 tx da divisa entre os cachos
  // m3 (dono: "dá para aprimorar todos"; os cachos redondos da m2 liam algodão-doce; a ficha ampliada mostra PÉTALAS
  // COMPRIDAS E CURVAS: de perfil 2 que sobem da testa e varrem para trás feito topete, de frente 1 grande enrolando
  // para um lado e 1 menor para o outro). Cada pétala = curva de Bézier (a, b = coordenadas do plano, b = y) com
  // largura que engrossa até 40 % e afina na ponta; beira de fora clara, o vinco no meio (tom 3), dentro tom 2
  // m3b (rascunho em Python: com a ponta afinando até 0,2 a pétala virava pixel solto, "vidro"): meia largura mínima
  // 1,2 tx; fixo = um tom só (a sombra entre as pétalas)
  // m4b: dc = tons a menos (o plano de perfil fica de lado para a luz e lia malva escuro; a ficha é rosa claro)
  V.petalas = (lista, minhw = 1.2, veia = true, dc = 0) => {
    const curvas = lista.map(([p0, p1, p2, w, fixo]) => {
      const S = [];
      for (let k = 0; k <= 32; k++) {
        const s = k / 32, u = 1 - s;
        S.push([u * u * p0[0] + 2 * u * s * p1[0] + s * s * p2[0], u * u * p0[1] + 2 * u * s * p1[1] + s * s * p2[1], s]);
      }
      return { S, w, fixo };
    });
    return (a, b) => {
      for (const { S, w, fixo } of curvas) {
        let best = 1e9, k0 = 0;
        for (let k = 0; k < S.length; k++) { const d = Math.hypot(a - S[k][0], b - S[k][1]); if (d < best) { best = d; k0 = k; } }
        const s = S[k0][2], hw = w / 2 * (s < 0.4 ? 0.7 + 0.75 * s : Math.max(minhw * 2 / w, (1 - s) / 0.6));
        if (best >= hw) continue;
        const T = (n) => ["arosa", Math.max(0, n - dc), "liso"];
        if (fixo !== undefined) return T(fixo);
        const q = S[Math.min(k0 + 1, S.length - 1)], o = S[Math.max(k0 - 1, 0)];
        const lado = (q[0] - o[0]) * (b - S[k0][1]) - (q[1] - o[1]) * (a - S[k0][0]);   // > 0: à esquerda do caminho
        if (s < 0.12) return T(2.4);
        if (veia && best < 0.5 && s > 0.15 && s < 0.85) return T(3);
        if (lado > 0) return T(best > hw * 0.55 ? 0 : 1);
        return T(2);
      }
      return null;
    };
  };
  // perfil (a = z, b = y): a de baixo na frente (tapa a raiz da de cima), as duas saindo da testa (z −3, y 19)
  // m3b: mais gordas (4,5 e 5,5) e a sombra (tom 3) entre elas: de perfil um topete em onda, sem buraco
  const PERFILP = V.petalas([[[-2, 18.5], [3, 22.5], [9.5, 19], 4.5], [[-3.5, 19.5], [-2, 28], [9.5, 22.5], 5.5],
                             [[-2.5, 19], [0, 25], [9.5, 20.5], 3, 3]], 1.2, false, 1);   // m4: sem o vinco do meio
  C("crista", [0, 17, -6], [0, 10, 16], (f, x, y, z) => {
    const r = PERFILP(z, y);
    if (r) return r;
    return y < 19.5 && z > -4 && z < 3 ? ["arosa", 2.4, "liso"] : null;
  }, { nome: "crista_meio", rot: R(-12.5, 0, 0), pivo: [0, 19, -3] });   // m4 (crítico): a ponta sobe 2,7 u, como na ficha
  // e1: de frente a crista lia 3 espinhos (o plano do meio some de quina). A ficha FRENTE é um penacho gordo: raiz rosa
  // em caixa (4 × 2 × 6) no alto da cabeça + pétalas de lado maiores, abertas ±40° e caídas 20° para fora
  // e3 (prancha e2: a raiz de 2 u lia um bloco rosa em cima da cabeça): 1 u de altura, só a base das pétalas
  C("crista", [-2, 19, -4.5], [4, 1, 6], (f, x, y, z) => ["arosa", f === "up" ? 1 : f === "south" ? 2.6 : 1.8], { nome: "crista_raiz" });
  // e3 (prancha e2/e3: de frente a crista lia coroa de espinhos; a ficha FRENTE é um PENACHO gordo de pétalas): 1 plano
  // virado para a frente, no meio da cabeça, com a silhueta da chama (6 de largura, a ponta curvando), inclinado 15° para
  // trás. Cruzado com o plano do meio (perfil), lê de frente e de lado
  // c1: plano da frente 6 × 9 em chama (base 6, ponta 2 enrolando para o lado, como na ficha FRENTE), até y 27
  // m2: o plano da FRENTE também em 3 cachos (o do meio mais alto na frente, os de lado mais baixos), base cheia
  // m3: de frente (a = x, b = y) a pétala grande sobe e enrola para a direita de quem olha, a menor cai para a esquerda
  // m3b (prancha: o gancho no alto lia o algarismo "5"): a grande é uma chama larga (6) que só vira na ponta
  // m4 (crítico m3: "a chama inteira virada para a frente, cheia, com 7 u ou mais"; prototipada em Python): plano 10 × 10,
  // a grande (7) sobe e enrola para a DIREITA de quem olha (x −), 2 menores abrindo dos lados, base cheia
  const FRENTEP = V.petalas([[[0, 19], [0.5, 25], [-2.5, 28], 7], [[1, 19], [3.5, 22], [4.6, 24.5], 4.5], [[-1, 19], [-3.8, 21.5], [-4.6, 23.5], 4]]);
  C("crista", [-5, 19, -2], [10, 10, 0], (f, x, y) => FRENTEP(x, y) || (Math.abs(x) < 3.5 && y < 20.5 ? ["arosa", 2.4, "liso"] : null),
    { nome: "crista_frente", rot: R(15, 0, 0), pivo: [0, 19, -2] });
  // pétalas de lado (volume de 3/4): uma pétala curta varrendo para trás em cada plano
  const LADOPP = V.petalas([[[-5, 17.8], [-3, 22.8], [2.5, 21.5], 3.5]]);
  for (const s of [-1, 1])
    C("crista", [0, 17, -6], [0, 6, 9], (f, x, y, z) => LADOPP(z, y),
      { nome: `crista_${s < 0 ? "d" : "e"}`, rot: R(0, s * 40, s * -20), pivo: [s * 1.5, 19, -2] });
  // c1: a FAIXA DAS COSTAS deixou de ser plano (de lado virava fio): V.FAIXA pinta a face de trás da cabeça e do corpo
  // BRÂNQUIAS: 3 ramos por lado, saindo do lado da cabeça (|x| 5, y 14,5–16,5) em leque: para cima 35°, reto 5°, para
  // baixo −25°, e varridos 35° para trás (leem de frente e de perfil). Cada ramo: plano 7 × 4 — haste coral de 2 tx no
  // meio e frondes alternadas de 1 tx em cima e embaixo, a ponta arredondada
  // e1 (prancha): 7 de comprido com fronde a cada 2 lia PENTE vermelho e passava da ficha (|x| 12 contra 9). Agora 5,
  // frondes a cada 3 alternando em cima e embaixo, haste que afina na ponta, coral mais claro
  // e3 (prancha e2: ainda pentes vermelho-escuros): haste coral viva de 2 tx que afina na ponta, frondes ROSA (a ficha
  // tem a ponta das brânquias rosada), nenhum tom escuro
  // c1 (crítico: "orelhinhas no alto da cabeça", metade da ficha, fio de perfil): plano 8 × 5, raízes na linha do
  // olho (y 14,5–16,5), varridas 40° para trás, leque 30°/0°/−30°; haste coral de 1 px e frondes rosa alternadas, com
  // vazio entre elas
  // m1 (prancha c2: de longe "fios vermelhos", bigode de gato): cada ramo é uma FOLHA DE SAMAMBAIA cheia — haste
  // coral de 1 px no meio, frondes coral dos 2 lados (fileiras 1 e 3) e as pontas rosa em dente (fileiras 0 e 4),
  // afinando para a ponta; perto da raiz só a haste
  // m2 (crítico: de frente saíam 0,45 da cabeça, a ficha ~0,95; as 3 fundiam num pompom com rosa solto): cada ramo
  // 11 × 6, recuo 30° (≈ 9,5 u de frente), leque de 35° (alfa entre eles); haste coral de 2 tx, folíolos de 1 tx em
  // diagonal para fora a cada 3 tx alternando em cima e embaixo; rosa só no último par e na ponta
  const ramo = (piv) => (f, x, y, z) => {
    const u = Math.abs(x) - 5, j = Math.floor(piv + 3 - y), k = Math.floor(u);
    if (u < 0 || u >= 11) return null;
    // m4 (crítico m3: "use o coral mais claro da ficha"): haste 1 → 0, folíolos 0 e 0,5
    if (j === 2 || j === 3) return k >= 10 ? (j === 2 ? ["arosa", 1, "liso"] : null) : ["acoral", k >= 8 ? 0 : 1, "liso"];
    // m2b (prancha m2: o folíolo em diagonal encostava só pela quina e lia pontinho solto): folíolo 2 × 2 colado na
    // haste, a quina de fora-dentro cortada (lóbulo redondo)
    const folha = (k0, fila) => (j === fila[0] && (k === k0 || k === k0 + 1)) || (j === fila[1] && k === k0 + 1);
    for (const k0 of [2, 5, 8]) if (folha(k0, [1, 0])) return k0 === 8 ? ["arosa", 1, "liso"] : ["acoral", 0, "liso"];
    for (const k0 of [3, 6, 9]) if (folha(k0, [4, 5])) return k0 === 9 ? ["arosa", 1, "liso"] : ["acoral", 0.5, "liso"];
    return null;
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    for (const [nm, piv, ang] of [["cima", 16.5, 35], ["meio", 15.5, 0], ["baixo", 14.5, -35]]) {
      // m4 (crítico m3: recuo 30° → 10°; m4b 22,5°: com 15° de perfil viravam uma risca vermelha atravessando a cabeça)
      G(`branquia_${l}_${nm}`, "cabeca", [s * 4.8, piv, -2], R(0, -s * 22.5, s * ang));
      C(`branquia_${l}_${nm}`, [s < 0 ? -16 : 5, piv - 3, -2], [11, 6, 0], ramo(piv), { nome: `branquia_${l}_${nm}` });
    }
  }
  return "cabeca ok";
};
