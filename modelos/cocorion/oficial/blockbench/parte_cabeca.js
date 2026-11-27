// Cocórion #005 v80 — CABEÇA (27/11, do zero pelo método do Cocórak v80 / skill galeto-perfeito).
// Medido na grade da ficha (altura 60):
// - de frente: cara ±4,5 na altura dos olhos, bochecha ±5 (com pontinhas de pena a ±5,5); bico amarelo em triângulo
//   (±2 em cima, ponta em y 43,6); olhos verdes colados no bico (|x| 1,2–2,6), logo acima do topo do bico; o V
//   VERMELHO nasce em cima do bico e sobe para fora até |x| 3 (é a "sobrancelha brava"); crista de pontas de chama até
//   y 59 e uma mecha solta para o lado direito do bicho (até |x| 13);
// - de perfil: cara de águia — a testa na frente (z −7,5) e a bochecha recuada; bico de z −8,3 a −4,3 com o gancho
//   caindo na frente; o V vira uma faixa que sobe para trás por cima do olho até a coroa (z 0, y 54,5); 2–3
//   cicatrizes curtas atrás do olho; a crista varre para TRÁS em mechas longas (até z +15 em y 59 e z +20 em y 54) e a
//   nuca tem pontas de pena para trás;
// - de costas: massa de pontas brancas ±6,5 e a mecha para o lado.
// (frente e perfil da ficha discordam 2 u na altura do bico/olho: meio-termo — topo do bico em y 48, olho em y 48–49)
// Construção (Cocórak: cabeça compacta em degraus, Snorlax: degrau = linha de luz): BOCHECHA ±5,5 (y 44–48, recuada) ▸
// ROSTO ±4,5 (y 48–52, a testa 1,5 u à frente da bochecha) ▸ TOPO ±3,5 (y 52–54, raiz da crista). Rosto desenhado à
// mão no mundo; crista e pontas de pena = 2 planos recortados pela silhueta da PRÓPRIA ficha (frente e perfil).
window.PARTE_cabeca = () => {
  const { G, C, tom } = PC, K = window.K;
  // PESCOÇO (dono, 27/11: "notei que ele está sem pescoço"): a cabeça sentava direto na gola. Agora a cabeça inteira
  // (desenhada nas coordenadas medidas) é deslocada D = 3 u para cima e 1 u para a frente, e o pescoço branco aparece
  // entre a gola e a bochecha (de frente entre as lapelas, de perfil a garganta curva até o queixo, como na ficha). O
  // desenho do rosto (coordenadas do mundo) desconta D.
  const D = K.CAB_D || [0, 3, -1];
  K.CAB_DESLOC = D;   // (a plumagem da cabeça usa)
  K.OVO_CABECA = { c: [0, 49 + D[1], -2.5 + D[2]], r: [6.5, 6, 6.5] };
  G("pescoco", "peito", [0, 43, -1]);
  // pescoço: tronco do pescoço (±2,5) + garganta arredondando a frente; branco, sombra lilás logo abaixo da cabeça
  const pesc = (vista, X, Y, Z, f) => ["cbranco", Y > 45.5 ? 1.3 : 0.6];
  K.CP("pescoco", [-2.5, 41, -5], [5, 6.5, 6], { volume: K.OVO_CORPO, pinta: pesc }, { nome: "pescoco" });
  K.CP("pescoco", [-1.5, 42, -6.2], [3, 5, 1.6], { volume: K.OVO_CORPO, pinta: pesc }, { nome: "garganta" });
  G("cabeca", "pescoco", [0, 45, -2]);
  const BR = 0.6;
  const COR = {
    V: ["cverm", 1], S: ["ccicatriz", 2], G: ["colho", 1], g: ["colho", 2], L: ["cescuro", 3], P: ["cescuro", 4],
    W: ["cbranco", BR], w: ["cbranco", BR + 0.8],
  };
  // DE FRENTE: linha = y (floor), coluna = |x| arredondado (0 = meio). "." = branco.
  // (1ª: V de 2 px + pálpebra escura na mesma linha → faixa vermelha e preta de lado a lado, lia MÁSCARA/venda)
  // Agora 3 camadas como na ficha: o braço do V vermelho de 1 px sobe íngreme para fora; embaixo dele uma cunha branca;
  // a pálpebra escura quase deitada; o olho verde embaixo — tudo no ROSTO (y 47–52), sem degrau escondendo o olho
  // (testados 6 desenhos de olho em pixel lado a lado: "viseira", amêndoa, fenda, caída, 2×2, corte — o "corte" foi o
  // que leu bravo como a ficha) o V nasce no topo do bico (a ponta some atrás dele) e sobe 1 px por linha até a quina;
  // o olho verde fica por baixo do braço, com o canto de dentro escuro (a pálpebra que o V corta) e o canto de fora
  // escuro subindo. Cicatriz (rosada) só do lado ESQUERDO do bicho (x +), o lado que a ficha de perfil e o detalhe
  // CICATRIZES mostram; a mecha solta fica do lado direito (x −)
  const FRENTE = {
    51: "...SV",
    50: "...V.",
    49: "..V.L",
    48: ".VLGL",
    47: "V.GG.",
  };
  // DE LADO: coluna = unidades atrás da testa (z −7,5). O olho dobra a quina; o V vira a faixa que sobe para trás até a
  // coroa. (1ª: cicatrizes em tracinho vertical liam 2 OLHOS vermelhos no meio da cabeça) → 2 riscos diagonais curtos
  const LADO = {
    54: "....VV",
    53: "..VVV",
    52: ".VV",
    51: "V",
    // (detalhes, 27/11: riscos de 2–3 px liam PINTINHAS/brotoeja de perto) → 2 riscos de 4 e 3 px, paralelos
    51: ".......S",
    50: "......S..S",
    49: "LL...S..S",
    48: "GL..S..S",
    47: "G",
  };
  const pinta = (vista, X, Y, Z, f) => {
    Y -= D[1]; Z -= D[2];
    const row = Math.floor(Y);
    let k;
    if (f === "north") { const l = FRENTE[row]; k = l && l[Math.round(Math.abs(X) - 0.01)]; }
    else if (f === "east" || f === "west") { const l = LADO[row]; k = l && l[Math.floor(Z + 7.5)]; }
    if (k === "S" && X < 0) k = ".";
    if (k && k !== ".") return COR[k];
    // (penas pintadas em V na nuca, 3 fileiras de 4,5 u: testadas e DESCARTADAS — liam tricô/azulejo, não pena; a nuca
    // fica lisa com a franja de pontas embaixo, e a massa de penas vem das lâminas da crista)
    return ["cbranco", BR];
  };
  const cab = { pinta, volume: K.OVO_CABECA };
  // os blocos pintados por projeção guardam o "de" no pintor: depois de deslocar a cabeça, o "de" anda junto (senão a
  // posição no mundo de cada texel sai errada e o rosto desalinha)
  const desl = [];
  const CPc = (osso, de, tam, o, opts) => { desl.push(de); return K.CP(osso, de, tam, o, opts); };
  // BOCHECHA (y 44–47): a mais larga, 1,5 u atrás da testa
  // (dono, 27/11: "muito bochechudo, diferente da imagem") → a bochecha não passa mais do rosto: ±4,5 (era ±5,5), a cara
  // fica estreita de ave de rapina como a ficha; o volume de lado vem só do tufo de penas, mais curto
  // (dono, 27/11 de novo: "se perceber bem o rosto dele é até fino" — medido na ficha de frente: 8,3–8,7 u na altura
  // do bico, a cara afina em TRIÂNGULO do olho ao bico) → bochecha ±3,5: o rosto (±4,5) estreita embaixo
  CPc("cabeca", [-3.5, 44, -6], [7, 3, 8.5], cab, { nome: "cabeca_bochecha" });
  // (dono, 27/11: "ele é fino e vai aumentando levemente conforme vai subindo, tente replicar a imagem original") —
  // medido na ficha de frente: ±4,2 no bico (y 45), ±5 no olho (y 47–49), ±6–7 na testa (y 51–53, com as penas) e só
  // então a crista. A cabeça antiga fazia o contrário em cima (topo ±3,5, mais estreito). Agora os degraus ALARGAM
  // subindo, como um escudo de ponta para baixo: bochecha ±3,5 ▸ rosto ±4,5 ▸ testa ±5,5 ▸ topo ±4,5 (raiz da crista)
  // ROSTO (y 47–50): olhos e o V, testa na frente (z −7,5)
  CPc("cabeca", [-4.5, 47, -7.5], [9, 3, 10], cab, { nome: "cabeca_rosto" });
  // TESTA (y 50–53): a parte mais larga; a beira de baixo sobra 1 u sobre o olho (a sobrancelha brava da ficha)
  CPc("cabeca", [-5.5, 50, -7.5], [11, 3, 10], cab, { nome: "cabeca_testa" });
  // TOPO (y 53–55): raiz da crista, 1 u atrás da testa
  CPc("cabeca", [-4.5, 53, -6.5], [9, 2, 8.5], cab, { nome: "cabeca_topo" });

  // BICO: base presa debaixo da testa (±1,5, y 45,5–48, sai 3 u da bochecha) + gancho na frente caindo até y 44
  // (ficha de perfil: o gancho cai na frente da maxila); topo claro, lado médio, barriga e ponta escuras
  // (o lado escurece 0,6 no motor: com tom 2 lia marrom → lados no tom 0–1)
  const bico = (f, i, j, w, h) => f === "up" ? tom("camarelo", 0) : f === "down" ? tom("camarelo", 3)
    : (f === "east" || f === "west") && j === h - 1 ? tom("camarelo", 2) : tom("camarelo", f === "north" ? 1 : 0);
  // (1ª: o gancho começava 1,5 u abaixo do topo da base e saía 0,6 à frente — o topo claro dele lia uma 2ª caixa
  // empilhada, "pilha de caixas amarelas"). Agora o gancho é a FRENTE do bico, do topo da base (y 48) até a ponta caída
  // (y 44,2): de perfil lê bico de águia (base + gancho pendurado), de frente afina de 3 para 2
  // (2ª: base 3 u de comprido — de perfil o bico lia toco; a ficha tem bico de 4 × 4 com gancho)
  C("cabeca", [-1.5, 45, -9.5], [3, 3, 4], bico, { nome: "bico" });
  // (detalhes, 27/11: o gancho em pé na frente da base deixava o TOPO DO BICO RETO de ponta a ponta — no 3/4 lia
  // caixote amarelo) → gancho GIRADO 26° no topo da base (receita do Cocórak): o cúlmen desce curvo até a ponta e a
  // ponta do gancho volta para baixo e para trás, na frente da maxila
  C("cabeca", [-1, 44.6, -11.2], [2, 3.4, 2.6], (f, i, j, w, h) => {
    if (f === "up") return tom("camarelo", 0);
    if (f === "down") return tom("camarelo", 3);
    if (f === "north") return tom("camarelo", j >= h - 1 ? 3 : j >= h - 2 ? 2 : 1);
    return tom("camarelo", j >= h - 1 ? 3 : j >= h - 2 ? 1 : 0);
  }, { nome: "bico_gancho", rot: [K.BICO_GIRO ?? 26, 0, 0], pivo: [0, 48, -8.6] });
  G("maxila", "cabeca", [0, 45, -6]);
  C("maxila", [-1, 44.2, -9.2], [2, 0.8, 3.7], (f) => tom("camarelo", f === "up" ? 2 : 3), { nome: "maxila" });
  // BARBELAS (dono, 27/11: "adicione barbelas nele, que na imagem oficial não tem, mas foi erro meu não ter nela") —
  // receita do Cocórak (2 GOTAS de 2 blocos: em cima mais estreita e rasa, presa debaixo da BASE do bico; embaixo cheia),
  // na escala da cara fina do Cocórion (bochecha ±3,5): cada lóbulo 1,5 → 2 u de largura, pendendo até 3,6 u abaixo
  // da maxila, na frente da garganta; atrás da ponta da maxila (a boca abre na briga e na dor sem atravessar).
  // Pintada como gota: brilho no alto do meio, beiras e cantos de baixo mais escuros (cubo liso lia dado)
  const barb = (f, i, j, w, h) => {
    if (f === "up") return tom("cverm", 1);
    if (f === "down") return tom("cverm", 3);
    const u = (i + 0.5) / w, v = (j + 0.5) / h, b = Math.min(u, 1 - u);
    let t = 1.2 + v * 1.4;
    if (b > 0.28 && v > 0.15 && v < 0.5) t -= 1;          // brilho
    if (b < 0.2) t += 0.6;                                // beira
    if (v > 0.75 && b < 0.3) t += 0.9;                    // canto de baixo arredondado
    return tom("cverm", t);
  };
  G("barbelas", "cabeca", [0, 44, -7]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const xa = s > 0 ? 0.25 : -1.75, xb = s > 0 ? 0.1 : -2.1;
    C("barbelas", [xa, 42.4, -8.2], [1.5, 1.4, 2], barb, { nome: `barbela_${l}_alto` });
    C("barbelas", [xb, 40.2, -8.5], [2, 2.4, 2.5], barb, { nome: `barbela_${l}` });
  }
  // PÁLPEBRAS (piscar): placas brancas sobre o olho, escondidas 0,4 atrás da testa; o idle traz para a frente
  G("palpebras", "cabeca", [0, 48.5, -7.5]);
  for (const s of [-1, 1]) C("palpebras", [s > 0 ? 1.5 : -4.5, 47, -7.1], [3, 1, 0.6], (f, i, j) => tom("cbranco", 1), { nome: `palpebra_${s > 0 ? "e" : "d"}` });

  // CRISTA, MECHA E PONTAS DE PENA — PENAS DESENHADAS À MÃO em 2 planos cruzados (perfil em x 0, frente em z −1),
  // medidas na grade da ficha. (1ª: os planos recortados pelo mapa da ficha a 1 px/u saíam em fiapos picados — as
  // pontas da ficha têm 1–2 u de largura e o mapa não as segura.) Cada pena é um polígono com base cheia que nasce
  // dentro da coroa; o lado de baixo da pena (abaixo da espinha base→ponta) é lilás, como na ficha; a raiz meio tom.
  G("crista", "cabeca", [0, 52, -2]);
  const dentro = (u, v, pts) => {
    let c = false;
    for (let i = 0, j = pts.length - 1; i < pts.length; j = i++) {
      const [xi, yi] = pts[i], [xj, yj] = pts[j];
      if ((yi > v) !== (yj > v) && u < (xj - xi) * (v - yi) / (yj - yi) + xi) c = !c;
    }
    return c;
  };
  // pena: { p: polígono [[u, v]...], t: ponta [u, v], lado: +1 = lilás embaixo/à direita da espinha, −1 = do outro lado }
  const tonPena = (pn, u, v) => {
    const bx = pn.p.reduce((a, q) => a + q[0], 0) / pn.p.length, by = pn.p.reduce((a, q) => a + q[1], 0) / pn.p.length;
    const b0 = pn.b || [bx, by], ex = pn.t[0] - b0[0], ey = pn.t[1] - b0[1], L = Math.hypot(ex, ey);
    const along = ((u - b0[0]) * ex + (v - b0[1]) * ey) / (L * L);
    const lado = ((u - b0[0]) * ey - (v - b0[1]) * ex) / L * (pn.lado || 1);
    // (a sombra pela metade da pena cortava cada ponta em 2 palitos de 1 px: agora branco cheio, raiz meio tom e lilás
    // só na beira de baixo das lâminas largas, a mais de 1,2 u da espinha — como a ficha)
    if (along < 0.12 && !pn.semRaiz) return 1;   // (leque da testa sem raiz: a faixa de meio tom lia base de COROA)
    return lado > 1.2 ? 2 : 0;
  };
  const planoPenas = (osso, nome, de, tam, penas, eixo, opts = {}) => C(osso, de, tam, (f, i, j, w, h) => {
    const v = de[1] + tam[1] - j - 0.5;
    const u = eixo === "z" ? de[2] + (w - 1 - i) + 0.5 : de[0] + i + 0.5;
    for (const pn of penas) if (dentro(u, v, pn.p)) return tom("cbranco", tonPena(pn, u, v));
    return null;
  }, { nome, ...opts });
  K.planoPenas = planoPenas;   // (usado também pela gola)
  // (2ª: polígonos na medida exata da ficha num plano de perfil e num de frente — pontas de 1–2 u viravam PALITOS e a
  // crista lia "galho"/cabelo solto em cima de uma cabeça de topo chato.)
  // (3ª) memória do Cocórion antigo (22/11, "parece um cabelo à parte"): crista de PENAS é a plumagem da cabeça — leque
  // em chama RENTE À TESTA; de lado poucas LÂMINAS LARGAS (4–5 u na raiz) abertas em leque para trás e alternando de
  // lado, raiz dentro da cabeça, ponta que enrola; pontas na nuca. Nunca lâmina fina de perfil ("galho") nem base
  // larga deitada ("aba de chapéu"). Polígonos medidos na grade da ficha, engordados para 1 px/u.
  // LEQUE DA TESTA (frente, z −6,4, logo atrás da face da testa): 3 pontas de chama, base dentro do topo (|x| ≤ 3,5)
  const LEQUE = [
    // (montado, 27/11: as pontas eram pequenas perto da chama da ficha — mais largas e a do meio mais alta)
    // (detalhes, 27/11: as 3 pontas quase em pé, de beira vertical, liam AMEIA de castelo / coroa) → CHAMA aberta: as
    // de fora tombam ~40° para fora, a do meio sobe e pende para a direita do bicho, como a ficha de frente
    { p: [[-3.9, 54.6], [-0.5, 54.6], [-6.4, 59.4]], t: [-6.4, 59.4], lado: 1, semRaiz: true },
    { p: [[-2.1, 54.6], [2.7, 54.6], [2.4, 57.4], [2.6, 61.2]], t: [2.6, 61.2], lado: 1, semRaiz: true },
    { p: [[0.5, 54.6], [4, 54.6], [6.9, 59.6]], t: [6.9, 59.6], lado: -1, semRaiz: true },
  ];
  planoPenas("crista", "crista_leque", [-7.5, 52, -6.4], [15, 10, 0], LEQUE, "x");
  // 2ª FILEIRA atrás (z −3,5): 2 pontas entre as da frente — a crista ganha volume no 3/4 e de cima (a ficha é uma
  // MASSA de chamas, não uma cerca de uma fileira só)
  const LEQUE2 = [
    { p: [[-3.2, 54.6], [0.4, 54.6], [-3.4, 60.4]], t: [-3.4, 60.4], lado: 1, semRaiz: true },
    { p: [[0.6, 54.6], [4, 54.6], [3.9, 60.8]], t: [3.9, 60.8], lado: -1, semRaiz: true },
  ];
  planoPenas("crista", "crista_leque2", [-5, 52, -3.5], [11, 10, 0], LEQUE2, "x");
  // LÂMINAS DE PERFIL (u = z, v = y). Meio (x 0): as pontas da coroa inclinadas para a frente e as pontas da nuca
  const MEIO = [
    { p: [[-6, 54.6], [-2.6, 54.6], [-6.9, 58.4]], t: [-6.9, 58.4], lado: -1 },
    { p: [[-3, 54.6], [0.6, 54.6], [-2.6, 59.4]], t: [-2.6, 59.4], lado: -1 },
    { p: [[-0.2, 54.6], [3.2, 54.6], [1.8, 60]], t: [1.8, 60], lado: -1 },
    { p: [[1.5, 52], [2.5, 47.2], [8.8, 49.4]], t: [8.8, 49.4], lado: -1 },
    { p: [[2, 48.6], [2, 44.6], [7.4, 45.8]], t: [7.4, 45.8], lado: -1 },
  ];
  planoPenas("crista", "crista_meio", [0, 44, -8], [0, 17, 18], MEIO, "z");
  // mecha de CIMA (raiz 4 u, sobe para trás até z 15 / y 60,5, ponta enrolando para cima) — lado esquerdo, abre 6°
  const MECHA_A = [{ p: [[0, 54], [0.5, 58.6], [5, 59.7], [10, 60.3], [14, 61], [16.2, 61.3], [13, 59], [9, 57.2], [5, 55.6], [2, 53]], b: [1, 56], t: [16.2, 61.3], lado: -1 }];
  planoPenas("crista", "crista_mecha_cima", [1.5, 52, -1], [0, 10, 18], MECHA_A, "z", { rot: [0, 6, 0], pivo: [1.5, 56, 1] });
  // mecha de BAIXO (raiz 5,4 u, a mais comprida: até z 20,5 / y 54) — lado direito, abre 6°
  const MECHA_B = [{ p: [[1, 55.6], [7, 57], [13, 56.8], [18, 55.8], [21, 55], [17, 53.4], [12, 52.4], [7, 51.2], [2, 49.4]], b: [1.5, 53.5], t: [21, 55], lado: -1 }];
  planoPenas("crista", "crista_mecha_baixo", [-1.5, 48, 0], [0, 10, 22], MECHA_B, "z", { rot: [0, -6, 0], pivo: [-1.5, 52.5, 2] });
  // LADOS (z −1): a MECHA solta para o lado direito do bicho (x −), que sobe e cai em gancho (ponta x −12,9 / y 48), e
  // a pontinha do lado esquerdo. (as pontinhas da bochecha e as de lado da nuca, soltas num plano no meio da cabeça,
  // liam PEDAÇOS SOLTOS no 3/4 — saem daqui; a plumagem da bochecha entra presa na cabeça, como no Cocórak)
  const LADOS = [
    { p: [[-3.5, 54.2], [-6.5, 54.8], [-9.6, 53.5], [-11.6, 51], [-12.9, 48], [-10.2, 49.4], [-8, 50], [-5.5, 50.2], [-3.5, 49.8]], b: [-3.5, 52], t: [-12.9, 48], lado: -1 },
    { p: [[2.8, 54.6], [2.8, 51.6], [7, 54.2]], t: [7, 54.2], lado: 1 },
  ];
  planoPenas("crista", "crista_lados", [-13, 44, -1], [21, 11, 0], LADOS, "x");
  // NUCA (costas, z 2,6, logo atrás da cabeça): pontas para os lados e para baixo, como a ficha de costas
  // (bochecha ±4,5: as pontas de fora da nuca recolhidas para não aparecer dos lados da cara)
  const NUCA = [
    { p: [[-4.4, 45.2], [-2.6, 45.2], [-4.1, 42.6]], t: [-4.1, 42.6], lado: 1 },
    { p: [[-2.8, 45.2], [0, 45.2], [-1.6, 42.2]], t: [-1.6, 42.2], lado: 1 },
    { p: [[0, 45.2], [2.8, 45.2], [1.6, 42.2]], t: [1.6, 42.2], lado: -1 },
    { p: [[2.6, 45.2], [4.4, 45.2], [4.1, 42.6]], t: [4.1, 42.6], lado: -1 },
  ];
  planoPenas("crista", "crista_nuca", [-4.5, 42, 2.6], [9, 4, 0], NUCA, "x");   // (14 × 10 deixava um fio na beira, visto de frente ao lado da cabeça)
  // desloca a cabeça inteira (cubos e ossos abaixo de "cabeca") por D — os pintores guardaram as coordenadas medidas
  const sobe = (g) => {
    g.origin[0] -= D[0]; g.origin[1] += D[1]; g.origin[2] += D[2];
    g.children.forEach((ch) => {
      if (ch instanceof Group) sobe(ch);
      else { for (const k of ["from", "to", "origin"]) { ch[k][0] -= D[0]; ch[k][1] += D[1]; ch[k][2] += D[2]; } }
    });
  };
  sobe(Group.all.find((g) => g.name === "cabeca"));
  desl.forEach((de) => { de[0] += D[0]; de[1] += D[1]; de[2] += D[2]; });
  return Cube.all.length;
};
"ok";
