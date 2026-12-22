// Morcegalo #010 v20 — CABEÇA: 1 caixa 6 × 5 × 5 (y 17–22, z −4,75…0,25) roxa; olhos amarelos BRAVOS que dobram a
// quina (1 pupila por lado, na coluna de dentro); bico creme em gancho (2 peças) que abre no grito; bochecha lilás
// embaixo dos olhos; CRISTA vermelha pequena (plano de frente + plano de perfil); 2 ORELHAS de morcego grandes, cada
// uma um plano em folha (rosa por dentro com a beira roxa, roxa por fora) no seu osso ("orelhas móveis" da ficha).
// Ficha (9,93 px/u): cabeça ±3, olhos y 19,3–20,3 em |x| 0,9–2,6; bico ±0,7, y 17,8–19,5, ponta 1 u à frente;
// crista ±1,5, y 20,5–23,3; orelhas da quina do alto (|x| 2,5, y 20) até a ponta (|x| 6,7, y 26,5; de perfil z +4,5).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 17, -2]);
  G("maxila", "cabeca", [0, 17, -4.75]);
  G("barbela", "cabeca", [0, 16, -5.5]);
  G("crista", "cabeca", [0, 22, -3]);
  G("palpebra_d", "cabeca", [-2, 21, -4.75]);
  G("palpebra_e", "cabeca", [2, 21, -4.75]);

  // ROSTO (frente, x −3…3, y 22 → 17): M roxo, D roxo escuro (o V entre as sobrancelhas), K contorno quase preto,
  // Y amarelo, y amarelo na sombra, P pupila, L lilás
  // e8→e9 (close do rosto: o amarelo lia barra na quina e a coluna de dentro toda escura, a faixa "KDDK" lia máscara):
  // a receita aprovada do Cocórvolt — SOBRANCELHA em V de 2 fileiras (o pixel de fora em cima do olho, o de dentro 1
  // abaixo, descendo para o bico), olho amarelo com a pupila embaixo-dentro, roxo liso entre os olhos; o preto é o
  // quase-preto (molho 4), que contrasta com o roxo
  // c1 (crítico: "lê óculos": o amarelo na coluna de fora, preto em cima das 2 colunas e o bico na linha do olho):
  // olho 2 × 2 TODO acima do bico (y 19–21), a pupila embaixo-dentro; a sobrancelha em V que FECHA no meio (o pixel de
  // dentro de cada olho em cima, as 2 colunas do meio 1 abaixo); embaixo dos olhos a bochecha lilás
  // c2→c3 (crítico 2: o V preto sumia sobre a testa quase preta; de perfil o olho era 1 coluna): testa T em mroxo 2,5;
  // no lado, nos 2 px da frente, a sobrancelha desce para o bico, o olho 2 × 2 com a pupila na frente
  // c6→c7 (crítico 3: o ponto mais escuro era a ponte entre os olhos e a pupila quase roxa: lia óculos): o meio vira
  // roxo escuro (D), o preto fica só na pupila e no pixel de sobrancelha sobre a coluna de dentro
  const ROSTO = V.mapa([
    "DKMMKD",   // c18 (crítico c17: o preto dominava e lia óculos): olho 2 × 2 amarelo com a pupila embaixo-dentro, a sobrancelha em cima escura no lado de dentro (V)
    // c16 (de frente a faixa escura TKDDKT lia máscara): sobrancelha em V, o pixel de fora em cima e o de
    "YYMMYY",   // dentro cortando o canto de cima-dentro do olho; pupila embaixo-dentro; o meio no roxo da cara
    "YPMMPY",
    "llMMll",
    "llMMll",
  ], -3, 22);
  const COR = {
    D: ["mroxo", 4, "liso"], T: ["mroxo", 1.5, "liso"], K: ["molho", 4, "liso"], Y: ["molho", 0.6, "liso"], y: ["molho", 2, "liso"],
    P: ["molho", 4, "liso"], L: ["mlilas", 1.6, "liso"], l: ["mlilas", 2.6, "liso"],
  };
  const roxo = (a, y, base) => ["mroxo", Math.max(0, Math.min(4, base + (22 - y) * 0.25 + V.traco(a + 4, 22 - y) * 0.7)), "liso"];
  // LADO (k = z + 4,75, da frente para trás): o amarelo dobra a quina na 1ª coluna; a bochecha lilás embaixo
  const LADO = V.mapa([
    "DKKMM",   // c19 (dono: "arrume o olho dele de lado"): a quina continua o olho da frente (D em cima, 2 amarelos);
    "YYMMM",   // a sobrancelha escura passa POR CIMA do olho para trás, a pupila no meio do olho, sem o preto na quina
    "YyMMM",   // c20 (dono: "pq tem duas pupilas?": no 3/4 a pupila do lado somava à da frente): a pupila fica só na frente; de lado o fundo do olho no amarelo de sombra
    "LLlMM",
    "LLLlM",
  ], -4.75, 22);
  C("cabeca", [-3, 17, -4.75], [6, 5, 5], (f, x, y, z) => {
    if (f === "north") { const c = ROSTO(x, y) || "M"; return c === "M" ? roxo(x, y, 1.2 + Math.abs(x) * 0.15) : COR[c]; }
    if (f === "east" || f === "west") { const c = LADO(z, y) || "M"; return c === "M" ? roxo(z, y, 1.6 + (z + 4.75) * 0.2) : COR[c]; }
    if (f === "up") return ["mroxo", V.mix(0.8 + (z + 4.75) * 0.3, x * 2, z * 2), "liso"];
    if (f === "down") return z < -2.5 ? ["mlilas", 2.6, "liso"] : ["mroxo", 3.6, "liso"];
    return roxo(x, y, 2.2);
  }, { nome: "cabeca" });
  // pálpebras: caixa 2 × 2 × 2 escondida na quina do olho (a piscada a leva para fora)
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -2.9 : 0.9, 19, -4.65], [2, 2, 2], () => ["mroxo", 2, "liso"], { nome: `palpebra_${l}`, inflate: 0.05 });
  // c7→c8 (crítico: sem cara de brava; Estudo 9: pálpebra de expressão em peça): placa 2 × 1 × 1 sobre cada olho, 0,1 u
  // à frente da cara, girada 25° na quina de cima-fora (a ponta de dentro desce sobre o olho); embaixo o traço preto
  if (false) for (const s of [-1, 1])   // c11: placas fora (crítico c8/c9: "aba de cartola"); o V vai pintado
    C("cabeca", [s < 0 ? -3 : 1, 21, -5.85], [2, 1, 1], (f, x) => {
      if (f === "down") return ["molho", 4, "liso"];
      if (f === "north") return Math.abs(x) < 2 ? ["mroxo", 3.4, "liso"] : ["mroxo", 2, "liso"];
      return ["mroxo", f === "up" ? 1.4 : 2.4, "liso"];
    }, { nome: `sobrancelha_${s < 0 ? "d" : "e"}`, rot: R(0, 0, s * 25), pivo: [s * 3, 22, -5.35] });

  // BICO em gancho: o de cima 2 × 2 × 2 (y 18–20, 2 u à frente da cara), a fileira de baixo da frente mais escura (a
  // ponta virada para baixo); a MAXILA 2 × 1 × 1 embaixo, recuada, no osso próprio (abre no grito do sonar)
  // c1 (crítico: o bico na linha do olho e de topo reto lia torneira; o tom 1,6+ lia ocre): 1 u mais baixo (y 17–19),
  // girado 20° com a ponta para baixo (gancho) em volta da quina de cima-trás; frente e cima claros, só a fileira de
  // baixo da frente escura
  C("cabeca", [-1, 17, -6.75], [2, 2, 2], (f, x, y, z) => {
    if (f === "up") return ["mbico", 0, "liso"];
    if (f === "down") return ["mbico", 2.4, "liso"];
    if (f === "north") return ["mbico", y < 18 ? 3 : 1, "liso"];   // c8: a fileira de baixo é o gancho
    if (f === "south") return ["mbico", 2, "liso"];
    return ["mbico", y < 18 ? 1.4 : 1, "liso"];
  }, { nome: "bico", rot: R(-20, 0, 0), pivo: [0, 19, -4.75] });
  // c2→c3 (crítico 2: "toco de cachimbo", a maxila cáqui à frente): recuada 1 u, embaixo do gancho, nos tons claros
  C("maxila", [-1, 16, -5.75], [2, 1, 1], (f) => (f === "up" ? ["mverm", 3.4, "liso"] : ["mbico", f === "down" ? 2.4 : f === "north" ? 1.6 : 2, "liso"]), { nome: "maxila" });

  // CRISTA vermelha (ficha: trevo de 3 lóbulos no alto da testa, o da frente o mais alto)
  // c2→c3 (crítico 2: de frente 1 ponta só, contra 3 da ficha; o plano de perfil de 0 u lia antena no 3/4; o tom 2,4+
  // lia tijolo): o perfil vira SÓLIDO de 1 u (lóbulos "X.X.X" sobre a base, o da frente mais alto) e a frente um plano
  // 3 × 2 "X.X" sobre "XXX": com o meio do sólido subindo acima, de frente é o trevo; tons do vermelho da gravata
  const PERFIL = V.mapa(["X....", "X.X.X", "XXXXX"], -5, 25);
  const tom = (y) => (y > 24 ? 0.2 : y > 23 ? 0.8 : 1.6);
  C("crista", [-0.5, 22, -5], [1, 3, 5], (f, x, y, z) => {
    if (f === "up") return PERFIL(z, 24.5) === "X" ? ["mverm", 0, "liso"] : null;
    if (f === "down") return ["mverm", 2.4, "liso"];
    const ch = PERFIL(z, y);
    if (!ch || ch === ".") return null;
    return ["mverm", tom(y) + (f === "south" ? 0.6 : 0), "liso"];
  }, { nome: "crista_perfil" });
  // c12 (crítico c11: o 3 × 3 lia cubo): LEQUE 5 × 3, o lobo do meio com 3, os de lado com 2, vão entre os lobos
  // c16: LEQUE de 3 lobos redondos com o pé estreito (ficha: o do meio mais alto); 1 px escuro entre os lobos
  const FRENTE = V.mapa(["..X..", "X.X.X", "XXXXX"], -2.5, 25);   // c18 (crítico c17: pirâmide de 1 ponta): 3 lóbulos, o do meio mais alto   // c17 (crítico c16: lia cruz +): leque 5 × 3, o do meio no alto do perfil, os de fora arredondados
  C("crista", [-2.5, 22, -4], [5, 3, 0], (f, x, y) => {
    if (FRENTE(x, y) === "r") return ["mverm", 2.2, "liso"];
    const ch = FRENTE(x, y);
    if (ch === "d") return ["mverm", 4, "liso"];
    const topo = !(FRENTE(x, y + 1) === "X");
    return ch && ch !== "." ? ["mverm", (topo ? 0 : tom(y) + 0.4) + (f === "south" ? 0.8 : 0), "liso"] : null;
  }, { nome: "crista_frente" });

  // ORELHAS: plano em folha 5 × 9 (i de dentro para fora, j de cima para baixo), a ponta em cima e para fora; giradas
  // para trás (X 36°) e para fora (Z 37°): o eixo da orelha vai da base (|x| 2,5; y 21) à ponta (|x| 6,7; y 26,9; z +4,5)
  // como a ficha; a face de dentro fica de frente, para cima e para fora (de frente e de perfil o rosa, de costas o roxo).
  // e1→e2 (prancha e1: as orelhas em pé, estreitas): o giro em Y levava a ponta para dentro e anulava o Z; folha 6 × 9
  // ORELHAS (e2→e7): o giro sai de uma busca no próprio Blockbench (passos de 2,5°) para o eixo base→ponta da ficha
  // (|x| 2,5; y 20,5 → |x| ~7; y ~26,8; z +4,7) com a face de dentro virada para a FRENTE e um pouco para fora (normal
  // 0,43 / 0,29 / −0,85: de frente o rosa inteiro, de perfil ainda rosa, de costas o verso): X 30°, Y −7,5°, Z −45°.
  // Nesse giro o x local de fora (i alto) vai para fora e para BAIXO: a beira escura grossa fica nele (a beira de fora
  // da ficha) e na ponta; a de cima-dentro (i baixo) é rosa escuro. A folha é simétrica no eixo (coluna 3 = pivô): com a
  // ponta fora do eixo a orelha deitava (e6, "asa de avião"). O GeckoLib desenha os 2 lados do plano com a mesma
  // pintura: o verso roxo é um 2º plano 0,1 u atrás
  // e9→e10 (prancha e9: de frente 2 diamantes deitados, ±9 contra ±7,3 da ficha). e10→e11 (a folha 5 × 9 afinava
  // cedo e lia palito): folha 6 × 9 LARGA (a orelha de morcego da ficha é uma concha), a ponta de 2 px no eixo (coluna
  // 2|3 = pivô, x −0,5…5,5) e a base larga, sem afinar
  // c1 (crítico: "pá de pingue-pongue" de base fina; de perfil o plano de quina vira fio; a beira grossa da ficha é só
  // por fora): folha 7 × 9, base de 4, 7 de largura no meio, afinando até 1 px na ponta, que sai 1 px para fora; 1 pique
  // na beira de fora; o giro em Y passa de 7,5° para 20° e o Z de 45° para 50° (c1→c2: com Y 40° a orelha ficava de quina
  // de frente e lia escura): de frente a face mostra 81 %, de perfil 57 %, o eixo a ~39° da vertical (a abertura de
  // frente continua a da ficha: o eixo a ~35° da vertical)
  // c2→c3 (crítico 2: a ponta mal passava da crista e com Z 50° o texel virava losango, a beira lia "cacho
  // espinhoso"). c3→c5 (régua c4: a ponta de fora erguia a caixa do plano até 31 u, 1,55 texel por pixel; e, medida de
  // novo na ficha de frente, a orelha é um TRIÂNGULO: base de ~3,3 u da crista à quina da cabeça, ponta no alto-fora a
  // ~39° da vertical, ~7,5 u de comprimento, beira de fora mais em pé e com 1 pique): a folha simétrica girada lia
  // losango. Agora o triângulo é desenhado no mapa, de frente (sem giro em Z: o texel fica quadrado), girado só 15° para
  // trás e 25° para fora (de perfil ainda mostra a face); a ponta é o canto da caixa (a caixa não passa da orelha)
  // c5→c6 (prancha c5: o triângulo de 2–4 px com a beira escura lia chifre fino): concha LARGA 8 × 9 (base de 5–6,
  // lei 6: traço de identidade igual ou maior que a ficha), a ponta no alto-fora, 1 pique na beira de fora
  // c16 (dono: "não está nada legal"; de frente as orelhas liam tufo fino): CONCHA LARGA 8 × 10, maior que a cabeça
  // como na ficha (a orelha é o traço nº 1 da silhueta): base de 6 da crista à quina, ponta no alto-fora
  const FOLHA = [
    "......XX",
    ".....XXX",
    "....XXXX",
    "...XXXXX",
    "..XXXXXX",
    ".XXXXXXX",
    "XXXXXXXX",
    "XXXXXXX.",
    "XXXXXX..",
    ".XXXX...",
  ];
  const cheio = (i, j) => FOLHA[j] && FOLHA[j][i] === "X";
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`orelha_${l}`, "cabeca", [s * 2, 22, -1.5], R(15, -s * 25, 0));
    const ij = (x, y) => [Math.floor((s < 0 ? -x : x) - 1.5), Math.floor(28.5 - y)];
    const x0 = s < 0 ? -9.5 : 1.5;
    C(`orelha_${l}`, [x0, 18.5, -1.5], [8, 10, 0], (f, x, y) => {
      const [i, j] = ij(x, y);
      if (!cheio(i, j)) return null;
      // c7 (crítico 3: as listras diagonais liam pena): beira mroxo 3 contínua (2 px na de fora, com o pique) e o miolo
      // rosa CONCÊNTRICO: claro no eixo base→ponta, médio fora dele, escuro na base
      // (c7: a beira em todos os lados tomava a folha estreita, de frente quase sem rosa → 1 px roxo fora, rosa escuro dentro)
      // c11 (crítico c9: a escada da beira roxa lia xadrez): beira em rosa 3,6, miolo em degradê contínuo
      // c16: beira roxa de 1 px por fora (o contorno da ficha), miolo rosa claro no eixo, mais escuro na base
      if (!cheio(i + 1, j) || !cheio(i, j - 1)) return ["mroxo", 2, "liso"];
      if (!cheio(i - 1, j)) return ["mrosa", 3, "liso"];
      const eixo = 1 + (9 - j) * 6 / 9, d = Math.abs(i - eixo);
      return ["mrosa", Math.min(3.2, d * 0.6 + Math.max(0, j - 6) * 0.6), "liso"];
    }, { nome: `orelha_${l}` });
    C(`orelha_${l}`, [x0, 18.5, -1.4], [8, 10, 0], (f, x, y) => {
      const [i, j] = ij(x, y);
      if (!cheio(i, j)) return null;
      const beira = !cheio(i - 1, j) || !cheio(i + 1, j) || !cheio(i, j - 1) || !cheio(i, j + 1);
      return beira ? ["mrosa", 2.6, "liso"] : V.pl("mroxo", 1.7 + j * 0.2, x * 2, y);   // c12: beira rosa no dorso (o 3/4 lia chapéu de bruxa)
    }, { nome: `orelha_${l}_verso` });
    // c6→c7 (crítico 3: de perfil a orelha virava chifre fino; na ficha de perfil a concha rosa tem ~5,5 u): LÂMINA DE
    // LADO 5 × 9 na beira de dentro da folha, da base rente ao crânio (|x| 3, y 21, z −1,5…+3,5) até a ponta, com o
    // topo 35° para fora (a ponta encontra a da folha); rosa por fora com beira roxa, roxo no verso (0,1 u para dentro)
    // c7→c8 (crítico: de perfil espinho de 2,6 u; na ficha a concha tem ~6 u): 6 × 9, frente reta, barriga larga no meio
    const LADO_OR = ["X.....", "XX....", "XXXX..", "XXXXX.", "XXXXXX", "XXXXXX", "XXXXX.", "XXXX..", "XXX..."];
    const cl = (k, j) => LADO_OR[j] && LADO_OR[j][k] === "X";
    const kj = (z, y) => [Math.floor(z + 1.5), Math.floor(30 - y)];
    const giro = { rot: R(0, 0, -s * 35), pivo: [s * 3, 21, -1.5] };
    C(`orelha_${l}`, [s * 3, 21, -1.5], [0, 9, 6], (f, x, y, z) => {
      const [k, j] = kj(z, y);
      if (!cl(k, j)) return null;
      if (!cl(k + 1, j)) return ["mrosa", 3.6, "liso"];
      const d = Math.abs(k - j / 4);
      return ["mrosa", Math.min(3.2, d * 0.8 + Math.max(0, j - 5) * 0.6), "liso"];
    }, { nome: `orelha_${l}_lado`, ...giro });
    C(`orelha_${l}`, [s * 2.9, 21, -1.5], [0, 9, 6], (f, x, y, z) => {
      const [k, j] = kj(z, y);
      if (!cl(k, j)) return null;
      return ["mroxo", 1.5 + j * 0.15, "liso"];
    }, { nome: `orelha_${l}_lado_verso`, rot: R(0, 0, -s * 35), pivo: [s * 2.9, 21, -1.5] });
  }
  // c8→c10 (dono 06/12: "quero barbelas nele, aquilo ali é uma gravata borboleta pequena no peitoral dele!!!"):
  // BARBELA vermelha em 2 lóbulos 2 × 3 × 2 logo abaixo do bico, fenda escura no meio, luz em cima-fora, fundo escuro
  for (const s of [-1, 1])
    // c12 (crítico c11: as 2 encostadas liam 1 bloco): 2 u de vão (|x| 1…3), o fundo arredondado na pintura
    // c13 (crítico c12: saltavam 2 u e liam luva de boxe): 1 u de fundo colada no queixo, 1,5 u de vão, gota pendurada
    // c16: menores (2 × 2) e num vermelho mais fundo que a gravata, penduradas do bico na frente da barba
    // c17 (crítico c16: o par 2 × 2 com vão lia 2ª gravata): 1 × 2 cada, juntas no meio, vermelho escuro, penduradas
    C("barbela", [s < 0 ? -1.5 : 0.5, 15, -6.8], [1, 2, 1], (f, x, y) => {
      const fora = false, j = Math.floor(17 - y) + 1;   // c18 (crítico c17: 1 gota lia língua; dono: DUAS): 2 gotas com 1 u de vão
      if (f === "north" && j === 2 && fora) return ["mverm", 4, "liso"];
      if (f === "up") return ["mverm", 1.2, "liso"];
      if (f === "down") return ["mverm", 3.6, "liso"];
      if (f === "north") return ["mverm", j === 2 ? 3.4 : (fora ? 1.6 : 0.6) + j * 0.6, "liso"];
      if (f === "south") return ["mverm", 3, "liso"];
      return ["mverm", 1.4 + j * 0.5, "liso"];
    }, { nome: `barbela_${s < 0 ? "d" : "e"}` });
  return "cabeca ok";
};
