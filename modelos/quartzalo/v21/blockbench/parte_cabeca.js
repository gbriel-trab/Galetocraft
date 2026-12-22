// Quartzaló #013 (molde Morcegalo) v20 — CABEÇA: 1 caixa 6 × 5 × 5 (y 17–22, z −4,75…0,25) roxa; olhos amarelos BRAVOS que dobram a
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
    "DMMMMD",   // e9 (crítico e8: a máscara preta do molde lia óculos escuros; a ficha não tem máscara): sobrancelha marrom brava, olho amarelo direto no marrom
   // e6 (crítico e5: o amarelo 2 × 2 lia óculos de coruja): olho em FENDA 2 × 1 sob a pálpebra escura que desce para o bico; c18 (crítico c17: o preto dominava e lia óculos): olho 2 × 2 amarelo com a pupila embaixo-dentro, a sobrancelha em cima escura no lado de dentro (V)
    // c16 (de frente a faixa escura TKDDKT lia máscara): sobrancelha em V, o pixel de fora em cima e o de
    "YDMMDY",   // dentro cortando o canto de cima-dentro do olho; pupila embaixo-dentro; o meio no roxo da cara
    "YPMMPY",   // a fenda: amarelo por fora, a pupila no canto de dentro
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
    "DMMMM",   // e9: sem máscara; e6: a pálpebra escura por cima; c19 (dono: "arrume o olho dele de lado"): a quina continua o olho da frente (D em cima, 2 amarelos);
    "YDMMM",   // a sobrancelha escura passa POR CIMA do olho para trás, a pupila no meio do olho, sem o preto na quina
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

  // CRISTA DE QUARTZO (ficha 013: 4 cristais brancos em leque no alto da cabeça, os 2 do meio mais altos, inclinados
  // para trás): 4 sólidos 2 × h × 1 com a ponta recortada (o pixel de cima de um lado vazio), face clara à esquerda e
  // sombra à direita (faceta), lados lilás; giro X para trás e Z para fora
  const CRIST = [[-2.25, 4, 30, 1], [-0.75, 6, 12.5, 0], [0.75, 6, -12.5, 0], [2.25, 4, -30, 1]];   // v4: as do meio mais altas   // v21: 1 u menores   // e9 (crítico e8: de perfil viravam 1 feixe): quase em pé, os de fora 1 u atrás   // e6 (crítico e5: lia pente/chapéu de chef): maiores, leque aberto   // e1→e2: menores (lia coroa/pincel)
  CRIST.forEach(([cx, h, rz, dz], n) => {
    const x0 = cx - 1, y0 = 21.5, z0 = -2.5 + dz;
    C("crista", [x0, y0, z0], [2, h, 1], (f, x, y, z) => {
      const topo = y > y0 + h - 1, esq = x < cx;
      const ponta = topo && (cx < 0 ? esq : !esq);
      if (f === "up") return ponta ? null : ["mquartzo", 0.4, "liso"];
      if (f === "down") return ["mquartzo", 3.6, "liso"];
      if (f === "north" || f === "south") {
        if (ponta) return null;
        const clara = (cx < 0) === esq ? 0 : 1;   // a faceta de fora clara
        return ["mquartzo", Math.min(3.4, (clara ? 1.2 : 0) + (h - (y0 + h - y)) * 0.45 + (f === "south" ? 0.6 : 0)), "liso"];   // e6: base lilás, ponta branca
      }
      return ["mquartzo", 2.2 + (y0 + h - y) * 0.1, "liso"];
    }, { nome: `cristal_${n}`, rot: R(27.5, 0, rz), pivo: [cx, y0, z0 + 0.5] });   // v4: inclinados para trás (pétalas da ficha)
  });

  // TUFOS DA NUCA (ficha: a cabeça é eriçada, penas marrons pontudas saindo para trás e para os lados): 1 plano de lado
  // por lado com 3 pontas para trás, nos ossos orelha_* (as animações já os balançam)
  const TUFO = ["..XXX", "XXXXXX", ".XXXXXXX", "XXXXX", "..XX"];   // e3: mais curto (cruzava o tronco)
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`orelha_${l}`, "cabeca", [s * 3, 21, -1], R(0, 0, 0));
    C(`orelha_${l}`, [s * 3.05, 17.5, -2], [0, 5, 8], (f, x, y, z) => {
      const k = Math.floor(z + 2), j = Math.floor(22.5 - y), L = TUFO[j];
      if (!L || L[k] !== "X") return null;
      const fim = !L[k + 1] || L[k + 1] !== "X";
      return ["mroxo", fim ? 3.4 : 1 + k * 0.2 + j * 0.2, "liso"];
    }, { nome: `tufo_${l}`, rot: R(0, -s * 12.5, 0), pivo: [s * 3.05, 20, -2] });
    // e8 (crítico e7: "cabeça eriçada", tufos caindo junto das bochechas): 1 plano 3 × 4 por lado, 1 u para fora
    const BOCH = ["XXX", "XXX", "XX.", "X.."];
    C(`orelha_${l}`, [s * 4, 15.5, -6], [0, 4, 3], (f, x, y, z) => {
      const k = Math.floor(z + 6), j = Math.floor(19.5 - y), L = BOCH[j];
      if (!L || L[k] !== "X") return null;
      return ["mroxo", L[k + 1] === "X" ? 1.2 + j * 0.4 : 3, "liso"];
    }, { nome: `bochecha_${l}`, rot: R(0, 0, s * 12.5), pivo: [s * 4, 19.5, -4.5] });
  }
  // c8→c10 (dono 06/12: "quero barbelas nele, aquilo ali é uma gravata borboleta pequena no peitoral dele!!!"):
  // BARBELA vermelha em 2 lóbulos 2 × 3 × 2 logo abaixo do bico, fenda escura no meio, luz em cima-fora, fundo escuro
  for (const s of [-1, 1])
    // c12 (crítico c11: as 2 encostadas liam 1 bloco): 2 u de vão (|x| 1…3), o fundo arredondado na pintura
    // c13 (crítico c12: saltavam 2 u e liam luva de boxe): 1 u de fundo colada no queixo, 1,5 u de vão, gota pendurada
    // c16: menores (2 × 2) e num vermelho mais fundo que a gravata, penduradas do bico na frente da barba
    // c17 (crítico c16: o par 2 × 2 com vão lia 2ª gravata): 1 × 2 cada, juntas no meio, vermelho escuro, penduradas
    C("barbela", [s < 0 ? -1 : 0, 14, -5.75], [1, 3, 1]   /* e10 (dono 06/12: "na ponta do bico parece uma língua"): pendurada da garganta, colada na base do bico */   /* e7 (crítico e6: afastadas liam bigode): juntas no centro, 2 × 3 */, (f, x, y) => {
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
