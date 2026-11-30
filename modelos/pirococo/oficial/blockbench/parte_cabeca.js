// Pirococó #001 v120 — PESCOÇO, CABEÇA, ELMO, CHIFRES, CRISTA E CABELO (28/11 noite, DO ZERO pela ficha galetário v3
// "O galo-fênix"; método do Cocórak v80 / skill galeto-perfeito, com o crítico).
// Dono, ao cancelar o v110: "eu não gosto desses olhos gigantes e sempre preferi simplificados e respeitando o tamanho na
// imagem original". Medido nas grades revisao/grade_{frente,perfil,costas}_cab.png e grade_{frente,perfil}_crista.png e
// na ficha a 1 px/u (revisao/ficha_olho_frente.png): de frente o olho é 2–3 × 1 px (x ±0,8..±3,3) com a pálpebra escura
// por cima; de perfil ~2 px. É ESSE o tamanho do olho aqui — nada de máscara, moldura ou olho 3 × 2.
// Medidas da ficha (u do modelo): cara creme ±3,3 de y 46 a 51; bico de frente triângulo ±1,3 (y 50 → 47), de perfil
// base alta (y 48,3–51) até o gancho (z −8,8, y 47); barbela ±0,9 de y 48 a 43,2; elmo: losango roxo (±1,6 em y 54,
// topo 56,4, ponta 50,7 entre os olhos) na viseira prata em asa de gaivota; guarda dourada em "J" atrás do olho subindo
// no chifre em meia-lua (ponta em ±5,9 / y 58,4 / z +7,6); crista de 3 chamas (a do meio até y 63); cabelo em meia-lua
// até ±10,5 com a ponta para cima, varrendo para trás até z +12, de costas um cogumelo.
// Rodadas c1–c6 (eu): elmo caixa → pirâmide; chifre L → orelha → poste → plano (retângulo) → 3 segmentos; crista em
// cacos → planos cruzados; cachos braços → punho → garra. Versão c6 em ../salvo_2811_cabeca_c6.js.
// CRÍTICO c6 (4/10, revisao/critico/v120c6_*): olho no tamanho certo (V1); mas "frango de BONÉ cinza com FONE de ouvido
// dourado, ANTENA e a LÍNGUA de fora; o cabelo virou OMBREIRA". Esta rodada (c7) segue os 5 passos dele:
// 1. rosto: viseira prata em V descendo até o bico, delineado subindo para fora, risco escuro separando o olho do ouro;
//    bico de base alta com gancho a 30° (escuro só na linha de baixo da frente); barbela presa DEBAIXO da base do bico;
//    pescoço 1 u atrás do queixo e mais estreito, na sombra;
// 2. elmo em 2 peças (casco + pico), losango 1·3·5·3·1 sem haste, faixa prata varrendo de lado até o chifre;
// 3. cabelo: nuca + 1 meia-lua por lado (a quina de fora sobe e vira a ponta), topo na sombra, sulcos pintados;
// 4. chifre em 2 sólidos nascendo DENTRO da guarda; guarda pintada como "J" de ouro com a placa prata dentro;
// 5. crista: massa sólida (raiz + chama do meio) + plano de lado deitado 35° com as chamas de base ≥ 3 px + plano de
//    perfil desenhado pixel a pixel (2 plumas de 3 px, 1 px de vão).
// REGRA (licoes v90, cobrada pelo crítico): o motor escurece o LADO a 0,6 — ouro, prata, creme e olho de lado são
// pintados MAIS CLAROS que a frente (tom 0,3–0,4), nunca mais escuros (lia marrom, concreto, papelão e oliva).
window.PARTE_cabeca = () => {
  const { G, C, tom } = PC, K = window.K;
  K.MEIO_VOLUME = [...new Set([...K.MEIO_VOLUME, "pescuro", "polho", "pcreme", "pcara", "plilas", "pprata", "pouro"])];
  // CRÍTICO c9b: "lados mais claros no mesmo matiz" não bastou — na foto o lado saía creme CINZA (#988b75), prata
  // CONCRETO (#8f8d95), ouro MOSTARDA (#98722a), vermelho TIJOLO (#7b2823) e o olho de lado da cor do bico. Snorlax §4: a
  // sombra GIRA o matiz → rampas só de LADO (o motor multiplica por 0,6): creme → laranja (H 33, S 0,42), ouro → H 33,
  // prata → lilás (S ≥ 0,15), vermelho → carmim (H 350), olho → amarelo-limão (separado do ouro do bico)
  const hx = h => [1, 3, 5].map(k => parseInt(h.slice(k, k + 2), 16));
  Object.assign(PC.RAMPA, {
    pcremeL: ["#ffe2a8", "#ffd394", "#f7bd78", "#e8a160", "#d0844a"].map(hx),
    pouroL: ["#ffc04a", "#ffa63a", "#f58c26", "#e07016", "#c45808"].map(hx),
    pprataL: ["#ece0ff", "#d8c8f4", "#c2b0e8", "#a898d6", "#8c80c0"].map(hx),
    pcristaL: ["#ff5a78", "#f03454", "#d82444", "#b81c3a", "#901430"].map(hx),
    pchifre: ["#ffb347", "#f58f33", "#cc6221", "#964b28", "#6e361e"].map(hx),   // chifre (crítico c12: rampa da ficha, H33 → H19; × 0,8 de costas = cobre)
    polhoL: ["#ffd040", "#ffc020", "#f5a810", "#e08c08", "#c07006"].map(hx),   // (crítico c11: o limão H53 × 0,6 lia OLIVA de perfil → âmbar H45, × 0,6 = ocre)
  });
  Object.assign(K.QUENTE, { pcreme: ["pcremeL", 0, 1], pouro: ["pouroL", 0, 1], polho: ["polhoL", 0, 1],
    pprata: ["pprataL", 0, 1], pcrista: ["pcristaL", 0, 1] });
  // (crítico r4: de perfil bico, cara, J e pescoço saíam TODOS em V 58–60 / H 33–39 = "não consigo entender o rosto dele"
  // — o motor deixa o lado em 0,6, clarear não separa; quem separa é SATURAÇÃO e MATIZ) → a cara tem rampa própria
  // (pcara = o creme da frente, o mesmo do decote; de LADO o pêssego APAGADO pcaraL, S ~27 na foto, como a sombra do
  // creme do Snorlax); o creme do corpo (pcreme, travado) não muda
  PC.RAMPA.pcara = PC.RAMPA.pcreme.map(c => c.slice());
  PC.RAMPA.pcaraL = ["#ffe0c4", "#ffd7b5", "#f5c49c", "#e8ad84", "#d4946c"].map(hx);
  K.QUENTE.pcara = ["pcaraL", 0, 1];
  K.OVO_CABECA = { c: [0, 50, -1.5], r: [6, 6.5, 7], gy: [57, 44, 0.5] };
  const OVO_CAB = { c: [0, 48, 4], r: [12, 6, 9], gy: [53, 42, 0.6] };
  const LADO = (f) => f === "east" || f === "west";
  const rotDe = (d) => { const n = Math.hypot(...d), [dx, dy, dz] = d.map(v => v / n);
    return [-Math.asin(dz) * 180 / Math.PI, 0, Math.atan2(dx, dy) * 180 / Math.PI]; };
  const SEG = (osso, base, dir, L, w, d, nome, o) =>
    K.CP(osso, [base[0] - w / 2, base[1], base[2] - d / 2], [w, L, d], o, { nome, rot: rotDe(dir), pivo: base });
  const fim = (b, d, L) => { const n = Math.hypot(...d); return b.map((v, k) => v + d[k] / n * L); };
  // plano desenhado PIXEL A PIXEL (crítico c6: polígono a 1 px/u deixa texel solto e palito): mapa { y: "linha" } com a
  // 1ª coluna em u0 (u = x para eixo "x", z para eixo "z"); cada caractere → [rampa, tom] em cores
  const planoMapa = (osso, nome, de, tam, eixo, u0, mapa, cores, opts = {}) => C(osso, de, tam, (f, i, j, w, h) => {
    const v = Math.floor(de[1] + tam[1] - j - 0.5), u = eixo === "z" ? de[2] + (w - 1 - i) + 0.5 : de[0] + i + 0.5;
    const l = mapa[v]; if (!l) return null;
    const ch = l[Math.floor(u - u0)]; if (!ch || ch === ".") return null;
    return tom(...cores[ch]);
  }, { nome, ...opts });

  // ---------------- PESCOÇO (1 u atrás do queixo, ±2,5, na sombra) ----------------
  G("pescoco", "peito", [0, 40, -1]);
  const pescP = (v, X, Y, Z, f) => (f === "south" || Z > 0.2) ? ["pcabelo", 2]
    : Y > 43.5 ? ["pcara", 2.4, true] : ["pcara", 1, true];   // (parte 3: tom fixo, o mesmo do decote no peito)   // (crítico c6: pescoço na mesma frente e largura do queixo = POSTE)
  K.CP("pescoco", [-2.5, 39.5, -3], [5, 6, 4.5], { pinta: pescP, volume: K.OVO_CABECA }, { nome: "pescoco" });
  // COLO (crítico r4: entre o pescoço (frente z −3) e o peito aparecia o topo do corpo_alto em vinho = COLEIRA de frente e
  // no 3/4, e um FURO branco dos 2 lados do pescoço no 3/4; o corpo está travado — "nunca pintar parte travada para
  // esconder o vão de outra") → 1 peça no osso do pescoço: ±3,9, y 39,8 → 42, z −5,9 → 2,9 (0,1 para dentro de cada face
  // do corpo_alto, sem piscar); frente no creme do decote (pcara 1 = pcreme 1, sem costura), |x| > 3 no tom 2; topo creme
  // na frente (z < −3) e cabelo atrás; lados pêssego (pcaraL pelo K.QUENTE) até z 0 e cabelo atrás
  // (crítico r5: ±3,9 com o topo claro e as pontas no tom 2 lia CAIXA/BANDEJA — "o pescoço enfiado num pedestal", uma
  // flange mais larga que o pescoço e o peito; o topo era a faixa mais clara debaixo da barbela; a tira de 0,1 vinho do
  // corpo_alto ficava à frente = COSTURA; cobria o roxo da gola A) → largura da FICHA ±3,2 (o peito embaixo tem ±3,1: a
  // frente do colo e o peito viram uma superfície só), frente 0,1 à frente do corpo_alto (z −6,1), frente toda em pcara 1
  // (como o peito), topo na SOMBRA (pcara 3 na frente, cabelo atrás), lados e baixo escuros
  // (medido r6: os 0,1 u da frente à frente do corpo_alto viravam um risco escuro visto de BAIXO — face de baixo × 0,65)
  // → frente RENTE à do corpo_alto (z −6,0) e o colo começando em cima dele (y 40,0): planos empilhados, sem sobra nem
  // sobreposição (sem costura e sem piscar)
  const CL = window.COLO ?? { x: 3.2, y0: 40, y1: 42, z0: -6.0, z1: 2.9 };
  // (crítico r6: o topo em pcara 3 saía CARAMELO #c59768 (S 0,47 contra 0,28 da frente) = TAMPA/degrau de caixa no 3/4;
  // o limite Z < −3 caía no meio de um texel e deixava 0,1 u escuro à frente do pescoço = FIO tracejado; o baixo em
  // pcara 3 virava risco marrom de baixo; o lado escuro à frente do pescoço cortava a garganta de perfil) → topo no MESMO
  // creme um degrau abaixo (cor fixa #c3ac89: a face de cima pega luz 1,0) para Z < −2 (o texel −3,1 → −2,1 inteiro);
  // baixo no creme da frente; lado à frente do pescoço (Z < −3) no creme (pêssego de lado pelo K.QUENTE), atrás o cabelo
  // (medido r6: a face de cima sai × 0,84 — #c3ac89 virou #a49073, V 0,64 → textura #e3c8a0 para V ~0,75 na foto)
  Object.assign(PC.RAMPA, { pcaraT: ["#e3c8a0", "#c3ac89", "#a38c6c", "#937c5e", "#836c50"].map(hx) });
  const coloP = (v, X, Y, Z, f) => {
    if (f === "north") return Math.abs(X) > 3.2 ? ["pcabelo", 3, true] : ["pcara", 1, true];
    if (f === "up") return (Z < -2 && Math.abs(X) <= 3.2) ? ["pcaraT", 0, true] : ["pcabelo", 3, true];
    if (f === "down") return ["pcara", 1, true];
    if (LADO(f)) return Z < -3 ? ["pcara", 1, true] : ["pcabelo", 3, true];
    return ["pcabelo", 3, true];
  };
  // (animação: o colo fica no osso do PEITO, junto do corpo_alto em que encosta — no pescoço, a respiração abria fresta)
  K.CP("peito", [-CL.x, CL.y0, CL.z0], [2 * CL.x, CL.y1 - CL.y0, CL.z1 - CL.z0], { pinta: coloP }, { nome: "pescoco_colo" });
  G("cabeca", "pescoco", [0, 45.5, -1]);

  // ---------------- ROSTO: olho do tamanho da ficha + viseira em V ----------------
  // S = prata clara da viseira, M = ponta roxa do losango, K = pálpebra/delineado escuro, L = canto de dentro escuro,
  // G = olho amarelo, C = creme. Olho na linha y 50, pálpebra em y 51; o delineado sobe para fora (col 1 em y 50 → cols
  // 2–3 em y 51 → col 4 em y 52 no elmo). Frente: coluna = |x| arredondado (0 = meio, 3 = quina); lado: coluna =
  // round(z) + 4 (0 = quina da frente). UM olho por lado dobrando a quina (crítico c6: V1, o do Cocórion).
  // (crítico c9b: de perfil 1 px da cor do bico cercado de 6 escuros = ÓCULOS/olho preto; entre os olhos "s M s / K s K"
  // = XADREZ) → de lado 2 px amarelos (olho-limão de lado, rampa polhoL) com 1 escuro atrás; o roxo desce até y 50
  // entre os 2 cantos escuros; o gancho do J dourado passa debaixo do olho (linha 48, "o")
  // (DONO, 28/11: "ele está sem pupila" — o canto de dentro escuro do V1 não lê pupila) → opções do MESMO tamanho:
  // A = pupila no MEIO de frente (G P G), de lado 2 px amarelos sem pupila (no 3/4 uma pupila só);
  // B = pupila DOBRANDO A QUINA (1 px de frente + 1 px de lado): de perfil olha para a frente, no 3/4 uma pupila de 2 px
  //     no meio do olho, de frente a pupila fica no canto de fora
  const OLHOS = {
    V1: { F: { 51: "MSKK", 50: "MLGG" }, L: { 51: "KK", 50: "GGK", 48: "coo" } },
    A: { F: { 51: "MSKK", 50: "MGPG" }, L: { 51: "KK", 50: "GGK", 48: "coo" } },
    B: { F: { 51: "MSKK", 50: "MLGP" }, L: { 51: "KK", 50: "PGK", 48: "coo" } },
  };
  // DONO (28/11): "prefiro a A com brilho" → olho A (pupila no meio de frente) e o amarelo do olho na glowmask (sessao_v80)
  const OLHO = OLHOS[window.TESTE_OLHO || K.OLHO || "A"];
  const COR = { M: ["plilas", 1, true], S: ["pprata", 0.3, true], K: ["pescuro", 1, true], L: ["pescuro", 2, true],
    G: ["polho", 1, true], P: ["pescuro", 3, true], C: ["pcara", 1], c: ["pcara", 1], o: ["pchifre", 1, true],
    B: ["pcara", 0, true] };   // (r4a: B = bochecha clara ao lado do bico, o creme-luz; o gancho 'o' do J na rampa do chifre)   // (P sumiu na c10: a pupila caía na cor da ficha, laranja)   // g: olho de lado puxado para H≈42 (crítico: de lado lia OLIVA)
  const FR = { 48: "CCBB", 49: "CCBB", ...OLHO.F };
  const LA = { 49: "ccc", 48: "ccc", ...OLHO.L };
  const rostoP = (v, X, Y, Z, f) => {
    const row = Math.floor(Y);
    let k;
    if (f === "north") { const l = FR[row]; k = l && l[Math.round(Math.abs(X))]; }
    else if (LADO(f)) { const l = LA[row]; k = l && l[Math.round(Z) + 4]; if ((!k || k === ".") && Z < -1) k = "c"; }
    else if (f === "down") k = "C";
    if (k && k !== ".") return COR[k];
    return ["pcabelo", 2];   // atrás (coberto pelo cabelo e pela guarda)
  };
  // (r4a: a cara de frente era bege uniforme do olho ao queixo; na ficha ela AFINA para a barbela) → no queixo de frente a
  // coluna |x| 1,5–2,5 no tom 1 e a 2,5–3 no tom 2 (fixos)
  const queixoP = (v, X, Y, Z, f) => (f === "south" || Z > 0) ? ["pcabelo", 2] : f === "down" ? ["pcara", 3]
    : (f === "north" && Math.abs(X) > 2.5) ? ["pcara", 2, true] : (f === "north" && Math.abs(X) > 1.5) ? ["pcara", 1, true] : ["pcara", 1];
  K.CP("cabeca", [-3, 45, -4], [6, 3, 7], { pinta: queixoP, volume: K.OVO_CABECA }, { nome: "queixo" });
  K.CP("cabeca", [-3.5, 48, -4.5], [7, 4, 8], { pinta: rostoP, volume: K.OVO_CABECA }, { nome: "rosto" });
  // PÁLPEBRAS (DONO, 29/11 noite: "ele piscando") → 1 caixa por lado ESCONDIDA dentro do rosto (x 0,05–3,45, y 50–51, z
  // −4,45 → −1,5: a frente 0,05 atrás da face da frente e o lado 0,05 dentro da face de lado); na piscada o osso anda 0,5
  // para a FRENTE e para FORA e as 2 faces cobrem o olho de frente (G P G) e de lado (2 px âmbar) — um risco escuro, o olho
  // fechado debaixo da viseira. Parado não aparece nada
  // (crítico an1: a pálpebra ESCURA cobrindo a linha do olho debaixo do V escuro da viseira lia TARJA/óculos escuros, e
  // andando 0,5 sobrava 0,45 u para fora da cara = TÁBUA saindo do contorno; os aprovados pintam a pálpebra na COR DA
  // CARA: Cocórion cbranco, Cocórak kcreme) → pálpebra creme (pcara 1 com a luz do rosto; de lado o pêssego pelo
  // K.QUENTE), começando em |x| 0,5 (o roxo do meio fica), e a piscada anda só 0,15 (0,1 u diante da face)
  const lidP = (v, X, Y, Z, f) => ["pcara", 1];
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d";
    G(`palpebra_${l}`, "cabeca", [s * 1.75, 50.5, -3]);
    // (crítico an2: com a altura exata do olho e a beira de dentro em 0,5, andando 0,15 sobrava um FIO amarelo dos 2 lados
    // do roxo e embaixo — e o amarelo acende na glowmask) → margem: x 0,3 → 3,45 e y 49,8 → 51,1 (parada continua 0,05
    // dentro da cara)
    K.CP(`palpebra_${l}`, [s > 0 ? 0.3 : -3.45, 49.8, -4.45], [3.15, 1.3, 2.95], { pinta: lidP, volume: K.OVO_CABECA }, { nome: `palpebra_${l}` });
  }

  // ---------------- BICO (base alta + gancho a 30°) e BARBELA presa debaixo da base ----------------
  // (crítico c6: base de 2 u reta = CIGARRO de perfil; o escuro embaixo e do lado do gancho lia BOCA aberta e a barbela
  // solta embaixo, LÍNGUA de fora) → base 3 × 2,5, gancho girado 30°, escuro só na linha de baixo da FRENTE do gancho,
  // lado claro (tom 0,4); barbela presa dentro da base, sem creme entre as duas
  // (crítico c9b: de perfil um TOQUINHO de ~4 u; a ficha vai da cara z −5 à ponta z −11 / y 46,8) → base 3 × 2,5 × 3,3
  // (z −4,5 → −7,8) + gancho 2 × 2,2 × 2,6 a 35°; 1 px escuro só na quina de baixo e da frente das faces de LADO do gancho
  // (crítico r1: o bico saía OCRE/mostarda (#d0a945, H43) de frente e de perfil marrom #996423, da MESMA cor da guarda e
  // do J ("não entendo o rosto, tudo mesma cor", r12); de perfil um CHARUTO reto até z −9,9; de frente o gancho marrom
  // + a barbela com a fileira de baixo escura = LÍNGUA DE FORA) → rampa própria do bico H 30–34 (lado em pbicoL, o motor
  // escurece a 0,6); base 3 × 2,5 × 2,6 (z −4,5 → −7,1); gancho 2 × 2,2 × 2,4 com pivô (0; 50; −7,1) girado 52°: frente
  // em z ~−8,6 e a ponta curvando para trás e para baixo como a ficha (−8,8; 47); o topo do gancho (o que se vê de
  // frente) no tom 0, nada marrom de frente; risco da BOCA de 1 px escuro só nas faces de lado em y 48,3 (cima tom 0,
  // mandíbula 1); escuro só na fileira da ponta da face da frente do gancho (que agora olha para baixo)
  Object.assign(PC.RAMPA, {
    pbico: ["#ffb347", "#f59a30", "#e07c1c", "#c0601a", "#8f4414"].map(hx),
    pbicoL: ["#ffaf26", "#ffa21e", "#f58c18", "#e07012", "#c0580e"].map(hx),   // (r4a: o lado saía CAQUI #99783a S62 → o laranja mais saturado da cara, S ≥ 80)
  });
  Object.assign(K.QUENTE, { pbico: ["pbicoL", 0, 1] });
  // (crítico r3: a 52° o canto de baixo do gancho girava para DEBAIXO da base = SETA "<" de perfil; o risco da boca de 1 px
  // (= 1 u num lado de 2,5) era FENDA preta = bico aberto; a última fileira escura da frente do gancho com a barbela logo
  // embaixo = LÍNGUA DE FORA) → gancho a 30° no mesmo pivô (ponta = ponto mais baixo, 1 u à frente da base); a frente do
  // gancho inteira no tom 0; a ponta escura só nos LADOS (o texel da frente-de-baixo das faces east/west, como a ponta
  // cinza da ficha de perfil); o lado da base em degradê 0 / 0 / 2 de cima para baixo, sem risco (o bico do Cocórion)
  const R4 = window.BICO_R4 ?? true;
  const bicoP = (v, X, Y, Z, f) => {
    if (f === "up") return ["pbico", 0, true];
    if (f === "down") return ["pbico", 2, true];
    if (LADO(f)) return R4 ? ["pbico", Y < 48.3 ? 2 : 0] : (Math.abs(Y - 48.3) < 0.45 ? ["pescuro", 1, true] : ["pbico", Y > 48.3 ? 0 : 1]);
    return ["pbico", 0, true];
  };
  // (DONO, 29/11 noite: "Quero bico abrindo e ele piscando, faça o necessário") → a base do bico virou a parte de CIMA
  // (y 48,3–50) e a MAXILA (y 47,5–48,3, ±1,4 para não ficar coplanar com os lados da base, frente 0,2 atrás) gira no
  // osso "maxila" (pivô no fundo da boca, (0; 48,3; −4,5); x + abre); fechada fica igual à aprovada (a faixa de baixo do
  // lado em pbico 2 era essa altura). Por dentro: o céu da boca (baixo da base) e a língua (cima da maxila) em vinho
  // escuro. A barbela pende da maxila (no galo ela vem do maxilar de baixo)
  // (crítico an2: na dor, de frente e com a cabeça para trás, o céu escuro aparecia dos 2 lados do gancho (±1) = 2 PONTOS
  // PRETOS ao lado do bico) → escuro só na largura do gancho; as beiras (|x| 1–1,4) no laranja de sombra do bico
  const ceuP = (X) => Math.abs(X) < 1 ? ["pvinho", 3, true] : ["pbico", 0, true];   // (pbico 3 na face de baixo saía marrom (100, 50, 13): ainda 2 pontos → o tom mais claro)
  K.CP("cabeca", [-1.5, 48.3, -7.1], [3, 1.7, 2.6], { pinta: (v, X, Y, Z, f) => (f === "down" && Math.abs(X) < 1.4 && Z > -6.9) ? ceuP(X) : bicoP(v, X, Y, Z, f), volume: K.OVO_CABECA }, { nome: "bico" });   // (o céu da boca escuro só onde a maxila cobre: a beira de 0,1 que sobra em volta aparecia de baixo)
  G("maxila", "cabeca", [0, 48.3, -4.5]);
  // (crítico an1: a língua em pcrista 3 saía #aa1222, o vermelho e o brilho da barbela = LÍNGUA/batom no 3/4) → a boca
  // por dentro toda no vinho escuro do céu da boca (pvinho 3, V 32 %)
  const maxP = (v, X, Y, Z, f) => f === "up" ? ["pvinho", 3, true] : f === "north" ? ["pbico", 0, true] : ["pbico", 2, LADO(f) ? false : true];
  K.CP("maxila", [-1.4, 47.5, -6.9], [2.8, 0.8, 2.4], { pinta: maxP, volume: K.OVO_CABECA }, { nome: "bico_maxila" });
  const pontaP = (v, X, Y, Z, f) => f === "up" ? ["pbico", 0, true] : LADO(f) ? ["pbico", 0] : ["pbico", 1, true];
  K.CP("cabeca", [-1, 47.8, -9.5], [2, 2.2, 2.4], { pinta: pontaP, volume: K.OVO_CABECA,
    localPinta: (f, i, j, w, h) => {
      if (R4) {
        if (f === "north") return ["pbico", 0, true];
        if (j === h - 1 && ((f === "east" && i === w - 1) || (f === "west" && i === 0))) return ["pescuro", 1, true];
        return f === "down" ? ["pbico", 1, true] : null;
      }
      return f === "north" ? (j === h - 1 ? ["pbico", 4, true] : ["pbico", 0, true]) : f === "down" ? ["pbico", 1, true] : null;
    } },
    { nome: "bico_gancho", rot: [window.BICO_GIRO_T ?? (R4 ? 30 : 52), 0, 0], pivo: [0, 50, -7.1] });
  G("barbela", "maxila", [0, 47.8, -5.2]);
  if (window.BARB_B ?? true) {
    // (crítico r3: a régua de 2 u da mesma largura do gancho, com o brilho SALMÃO (#bd5145, cor de língua), lia LÍNGUA;
    // de perfil havia 0,6 u de vão até o pescoço) → teste B: 2,2 × 4 × 2,2 girada 45° em y, pivô no centro (0; 45,6;
    // −4,45): de frente ±1,55, mais larga que o gancho (±1), aresta da frente em z −6 e a de trás em −2,9 (0,1 dentro do
    // pescoço); pintada pelo x e z do MUNDO: face da esquerda de quem olha (x do arquivo < 0) com a coluna da aresta em
    // pcristaL 0 (carmim) e a de fora em pcrista 1; a da direita em 2 com a de fora em 3; nada de pcrista 0 (salmão) e
    // nenhuma fileira de baixo escura
    // (crítico r7: de frente 4 listras iguais (#a8243b | #b23f54 | #a1161b | #8f0f1d) liam FAIXA listrada/gravata; a ficha
    // é uma GOTA com 1 brilho no meio e o fundo arredondado) → 3 tons: brilho só na coluna da aresta do lado claro, a BASE
    // nas 2 colunas do meio-fora (a aresta do lado escuro sobe para o tom da base), o escuro só na beira de fora da direita;
    // as 2 quinas de baixo (a fileira de baixo das colunas de fora) no carmim escuro = o fundo redondo
    const barbB = (v, X, Y, Z, f) => {
      if (f === "up" || f === "down" || Z > -4.45) return ["pcrista", 2, true];
      // (crítico r8: a aresta escura subida para pcrista 1 virou listra TOMATE (H 2°) — a face da direita não pega o
      // K.QUENTE e a da esquerda pega; e o brilho descia até a última fileira) → PÉTALA pintada por fileira, as 2 faces na
      // MESMA rampa (pcristaL): B = base 1, L = brilho 0 só nas fileiras do meio, D = 3 na beira direita e na ponta de baixo
      const c = X < -0.78 ? 1 : X < 0 ? 2 : X < 0.78 ? 3 : 4;
      const r = Y < 43.6 ? 0 : Y < 44.6 ? 1 : Y < 45.6 ? 2 : Y < 46.6 ? 3 : 4;
      const PETALA = { 4: "BBBD", 3: "BLBD", 2: "BLBD", 1: "BBBD", 0: "DBBD" };
      const k = PETALA[r][c - 1];
      return ["pcristaL", k === "L" ? 0 : k === "D" ? 3 : 1, true];
    };
    // (crítico r4: curta ~1 u — na ficha a barbela tem 1,4× a altura do bico de frente) → 2,2 × 5 × 2,2 (y 42,6–47,6)
    K.CP("barbela", [-1.1, 42.6, -5.55], [2.2, 5, 2.2], { pinta: barbB }, { nome: "barbela", rot: [0, 45, 0], pivo: [0, 45.1, -4.45] });
  } else {
    const barbP = (v, X, Y, Z, f) => f === "down" ? ["pcrista", 2] : ["pcrista", f === "north" ? 1 : LADO(f) ? 1 : 2];
    K.CP("barbela", [-1, 43.6, -5.7], [2, 4.2, 2], { pinta: barbP, volume: K.OVO_CABECA,
      localPinta: (f, i, j, w, h) => {
        if (f !== "north") return null;
        if (j === 0) return ["pcrista", 2, true];
        if (j === h - 1 && i === w - 1) return ["pcrista", 3, true];
        if (i === 0) return ["pcrista", 0, true];
        return ["pcrista", 1, true];
      } },
      { nome: "barbela" });
  }

  // ---------------- ELMO: casco + pico (crítico c6: o 3º degrau lia bolo/boné) ----------------
  // Frente: losango roxo 1·3·5·3·1 SEM haste (a ponta de 1 px fica no rosto, em y 51), metade esquerda de quem olha
  // clara; 1 px de prata clara contornando a metade de baixo; uma faixa clara de 1 px subindo do losango para a quina de
  // fora (a "asa" da viseira); o delineado do olho continua 1 px escuro na coluna 4 em y 52. Lado: roxo no terço da
  // frente com a beira em diagonal (z −6, y 53) → (z +1, y 55,5), faixa prata clara logo abaixo varrendo até o chifre,
  // 1 px escuro na beira de baixo sobre o olho.
  // (c7: 3·5·3 com o contorno claro lia CRUZ; c8: 1·1·3·3·1 também lia cruz) → 1·3·5·3·1 do crítico SEM contorno claro, em
  // FACETAS (metade de quem olha à esquerda clara, coluna do meio média, direita escura) — lê gema facetada, não sinal de +
  // (crítico c9b: 1·3·5·3·1 lia CRUZ — a linha de 5 faz os braços e o 1 px do pico a haste; medido de novo na
  // grade_frente_cab: ±1,0 em y 55,5, ±1,6 em 54,5, ±1,3 em 53,5, ±0,8 em 52,5, ponta em 50,7 = 3·3·3·1·1, LARGO EM
  // CIMA e ponta para baixo, como um escudo) → pico inteiro roxo (3 px), linhas 55–53 com 3 px em facetas, linhas 52–50
  // com 1 px; a asa prata clara em DIAGONAL descendo para fora ((±2; 55) → (±3; 54) → (±4; 53)); o delineado escuro em
  // y 52 na coluna 4 dos DOIS lados (colunas por Math.round, crítico: assimetria). Lado: prata puxada para o lilás.
  const ASA = { 55: 2, 54: 3, 53: 4 };
  const faceta = (col) => ["plilas", col < 0 ? 0.4 : col > 0 ? 1.8 : 1, true];
  const elmoP = (v, X, Y, Z, f) => {
    const col = Math.round(X), ac = Math.abs(col), row = Math.round(Y);   // (crítico c10: floor de y = 52,0 exato trocava de linha só de um lado = ASSIMETRIA)
    if (f === "north") {
      // (crítico r1: o losango pintado + o pico roxo liam ESPADA/gravata; o delineado solto da coluna 4 virava "3º olho" no
      // 3/4) → o losango é uma GEMA em peça (abaixo); atrás dela prata lisa; sem o ponto escuro da coluna 4
      if (row === 52 && ac === 0) return faceta(0);
      if (ASA[row] === ac) return ["pprata", 0, true];
      return ["pprata", 1];
    }
    if (f === "up") return (Math.abs(X) < 1.6 && Z < 0) ? ["plilas", 1] : ["pprata", 0.8];
    if (f === "down") return ["pprata", 3];
    if (LADO(f)) {
      const yb = 53 + (Z + 6) * (2.5 / 7);                                 // beira do roxo em diagonal
      if (Y > yb) return ["plilas", 0.8];
      if (Y > yb - 1.6) return ["pprata", 0, true];                        // faixa prata clara varrendo até o chifre
      return ["pprata", 1];
    }
    return ["pprata", 1.2];
  };
  // (c10: o pico inteiro roxo somava 5 linhas de 3 px = FAIXA/gravata roxa) → no pico só a coluna do meio roxa: a ponta
  // de cima do losango (y 56,4 na ficha); losango 1·1·3·3·3·1·1·1 (ponta em cima, largo em y 53–55, ponta comprida embaixo)
  const picoP = (v, X, Y, Z, f) => ["pprata", f === "up" ? 0.8 : 1];   // (r2: sem a coluna roxa — com a gema ela voltava a ESPADA)
  K.CP("cabeca", [-4.5, 52, -6], [9, 3.5, 10], { pinta: elmoP, volume: K.OVO_CABECA }, { nome: "elmo" });
  K.CP("cabeca", [-1.5, 55.5, -5], [3, 1.3, 5], { pinta: picoP, volume: K.OVO_CABECA }, { nome: "elmo_pico" });
  // VISEIRA EM V EM PEÇA (crítico r1: pintado a 1 px/u o V vira FAIXA — a própria ficha reduzida a 1 px/u lê faixa no olho;
  // lição v90 "pintadas num aro reto, liam robô"; os olhos liam ÓCULOS) → uma lâmina por lado 4,2 × 2 × 2, girada ~28° em
  // z (sobe para fora; sinal medido no mundo: −s·ang): beira de baixo de (±0,6; 50,7) a (±4,3; 52,7), fundo z −6,3 → −4,3 (metida 0,2 no rosto); a
  // fileira de baixo escura = a PÁLPEBRA brava, o resto prata clara; a ponta de dentro cobre o terço de cima do olho de
  // dentro (o olho A fica igual)
  // (medido: com x0 0,6 as 2 lâminas se CRUZAVAM no meio no mesmo plano (z-fighting) → x0 1,0, L 3,8, 30°: as quinas
  // de cima só se encostam no meio, debaixo da gema; a ponta de fora em (±4,3; 52,6))
  const VIS = window.VISEIRA ?? { x0: 1.0, y0: 50.7, L: 3.8, ang: 30, z0: -6.3, z1: -4.3, h: 2 };
  // (crítico r2: a face da ponta de DENTRO, de lado, em prata 0 saía CINZA (× 0,6) = triângulo/"dente de lata" entre os
  // olhos no 3/4, tapando a ponta da gema) → essa face no ROXO da gema (plilas 0): no 3/4 vira a ponta comprida do escudo.
  // Medido pela normal no mundo: olha para o meio a east na viseira_e e a west na viseira_d
  const visP = (s) => (f, i, j, w, h) => f === "north" ? (j === h - 1 ? tom("pescuro", 1) : tom("pprata", 0))
    : f === "down" ? tom("pescuro", 1) : f === (s > 0 ? "east" : "west") ? tom("plilas", 0) : tom("pprata", 0);
  for (const s of [1, -1]) {
    C("cabeca", [s > 0 ? VIS.x0 : -VIS.x0 - VIS.L, VIS.y0, VIS.z0], [VIS.L, VIS.h, VIS.z1 - VIS.z0], visP(s),
      { nome: `viseira_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * VIS.ang], pivo: [s * VIS.x0, VIS.y0, (VIS.z0 + VIS.z1) / 2] });
  }
  // GEMA (crítico r1: o losango pintado lia espada; lição v90: gema SALTADA) → 2,4 × 2,4 × 0,8 girada 45° em z, centro
  // (0; 54; −6,35): ±1,7 de y 52,3 a 55,7; facetas por x do mundo (esquerda de quem olha clara, meio, direita escura);
  // a ponta de baixo continua em 1 px roxo pintado no rosto (linhas 50–51), entre as lâminas
  const gemaP = (v, X, Y, Z, f) => f === "north" ? ["plilas", X < -0.45 ? 0.4 : X > 0.45 ? 1.8 : 1, true]
    : f === "up" ? ["plilas", 0.4, true] : ["plilas", 1.8, true];
  // (crítico r2: com 2,4 a ponta parava em 52,3 e o encontro das quinas das lâminas (52,43) fazia uma PINÇA prata que
  // partia a gema em losango + haste = alfinete/gravata) → 2,6 × 2,6 com o mesmo centro: ±1,84, y 52,16–55,84 (cobre o
  // encontro; o topo encosta no pico como a ficha, 56,4); a face da frente com 3 × 3 texels (facetas claro/meio/escuro)
  K.CP("cabeca", [-1.3, 52.7, -6.75], [2.6, 2.6, 0.8], { pinta: gemaP }, { nome: "elmo_gema", rot: [0, 0, 45], pivo: [0, 54, -6.35] });

  // ---------------- GUARDA DOURADA EM "J" + CHIFRE EM 2 SÓLIDOS ----------------
  // (crítico c6: guarda = quadrado de ouro = FONE de ouvido; chifre nascendo FORA da guarda deixava o fundo marrom à
  // mostra de frente; ponta 1 × 1,1 = VARETA; lado do ouro mais escuro que a frente lia MARROM) → face de lado pintada
  // como o J da ficha (ouro na coluna da frente e na linha de baixo, ponta na maçã do rosto; dentro prata clara com um
  // risco vermelho-escuro de 2 px); risco escuro na frente, junto da cara, em y 50–51 (separa o olho amarelo do ouro);
  // chifre em 2 sólidos (base 2,5 → ponta 2) nascendo dentro da guarda: de frente UM "(" da maçã do rosto até a ponta
  // (crítico r4: a frente do J saía da MESMA cor do bico e o chifre de outra = não lia contínuo) → o J na rampa do CHIFRE
  // (pchifre, tom fixo): frente 1, coluna de lado 1, topo 0, baixo 3; mais vermelho (H 28–31) que o bico (H 35–38)
  const guardaP = (v, X, Y, Z, f) => {
    if (f === "north") return ["pchifre", 1, true];   // (crítico r1: o risco escuro na frente da guarda, y 50–52, era ponto escuro solto na linha do olho no 3/4)
    if (f === "up") return ["pchifre", 0, true];
    if (f === "down") return ["pchifre", 3, true];
    if (LADO(f)) {
      if (Z < -1.2) return ["pchifre", 1, true];   // o J: coluna da frente (crítico c9b: a linha de baixo para trás fazia um "L" espelhado; o gancho do J passa para a FRENTE, debaixo do olho, no lado do rosto)                    // o J: coluna da frente + linha de baixo
      return ["pprata", 0, true];                                          // placa prata dentro do J
    }
    if (f === "south") return ["pprata", 1];   // (crítico c13: 1 texel de ouro solto no canto entre o elmo e a nuca, de costas)
    return ["pouro", 1];
  };
  const chifreP = (v, X, Y, Z, f) => f === "up" ? ["pouro", 0.3] : f === "down" ? ["pouro", 2]
    : f === "north" ? ["pouro", 0.6] : f === "south" ? ["pouro", 1.4] : ["pouro", 1];
  // (crítico c9b: tampa clara na ponta = LÁPIS; c10: tampa escura + última linha clara = ANEL atravessado, BAMBU e
  // DINAMITE de costas) → DEGRADÊ contínuo ao longo do sólido (j = 0 na ponta): t0 na raiz → t1 na ponta, a face do fim
  // no tom da ponta; o segmento seguinte começa no tom em que o anterior acabou (junta sem faixa)
  const grad = (rampa, t0, t1) => (f, i, j, w, h) => f === "up" ? [rampa, t1] : f === "down" ? [rampa, t0 + 0.4]
    : [rampa, t0 + (t1 - t0) * (1 - j / Math.max(1, h - 1))];
  for (const s of [1, -1]) {
    const L = s > 0 ? "e" : "d";
    K.CP("cabeca", [s > 0 ? 3.5 : -5, 48, -2], [1.5, 4.5, 4], { pinta: guardaP, volume: K.OVO_CABECA }, { nome: `elmo_face_${L}` });
    // (crítico c9b: chifre RETO 49°/45° = BASTÃO de perfil) → a base nasce no topo da coluna de ouro e vai para trás a
    // ~30° de elevação até (±6,1; 55,3; 3,8); a ponta SOBE a ~50° até (±5,6; 59; 7) — a meia-lua da ficha de perfil
    // (crítico c11: o degradê até o tom 0 (#ffcf55, H43) lia OLIVA/cáqui de costas — a ficha de costas fica em H 21–34)
    // → o chifre nunca passa do tom 1 (H37 de frente, H33 de lado): base 2 → 1,4, ponta 1,4 → 1
    // (crítico c13: com a rampa cobre a base virou MARROM/chocolate de perfil e de costas, V42–60; o mais escuro da ficha é
    // #b65b22, V71 — causa: o grad 1,8 valia para todas as faces e somava o ovo, que escurece atrás da cabeça) → SEM o
    // ovo (tom fixo) e tom POR FACE: lados (de perfil) base 0,6 → ponta 0,1; frente e costas 1,0 → 0,3; o escuro
    // #964b28 só na face de baixo. O segmento da ponta começa no tom em que a base acabou.
    const gradF = (l0, l1, f0, f1) => (f, i, j, w, h) => {
      if (f === "down") return ["pchifre", 3, true];
      const u = 1 - j / Math.max(1, h - 1);                                   // 0 na raiz → 1 na ponta
      if (f === "up") return ["pchifre", f1, true];
      if (f === "east" || f === "west") return ["pchifre", l0 + (l1 - l0) * u, true];
      return ["pchifre", f0 + (f1 - f0) * u, true];
    };
    const ocb = { pinta: chifreP, localPinta: gradF(0.6, 0.35, 1, 0.65) };
    const ocp = { pinta: chifreP, localPinta: gradF(0.35, 0.1, 0.65, 0.3) };
    const b1 = [s * 4.6, 52.3, -1.3], d1 = [s * 1.5, 3.0, 5.1], L1 = 6.3;
    const b2 = [s * 6.1, 55.1, 3.6], d2 = [-s * 1.5, 3.7, 3.2], L2 = 5;   // (crítico c10: a ponta fecha para dentro = "( )")
    SEG("cabeca", b1, d1, L1, 2.5, 2.5, `chifre_base_${L}`, ocb);
    SEG("cabeca", b2, d2, L2, 2, 2, `chifre_ponta_${L}`, ocp);
  }

  // ---------------- CRISTA: massa sólida + 2 planos desenhados pixel a pixel ----------------
  // (crítico c6: chamas de 1–2 px = PALITOS; o plano da frente visto de perfil = FIO vermelho; texels soltos) →
  // raiz 3,5 × 3 × 4 + chama do meio SÓLIDA 2,5 × 4,5 × 2,5 (30° para trás, 15° para x+); chamas de lado num plano
  // DEITADO 35° para trás, metido na massa, base 3 px; perfil em 2 plumas de 3 px com 1 px de vão
  G("crista", "cabeca", [0, 56, 0]);
  const crP = (v, X, Y, Z, f) => ["pcrista", f === "north" || f === "up" ? 0.6 : f === "south" || f === "down" ? 2 : 1];
  const ocr = { pinta: crP, volume: K.OVO_CABECA };
  const ocr1 = { pinta: crP, volume: K.OVO_CABECA, localPinta: grad("pcrista", 1.6, 0.9) };
  const ocr2 = { pinta: crP, volume: K.OVO_CABECA, localPinta: grad("pcrista", 0.9, 0.2) };
  const ocr3 = { pinta: crP, volume: K.OVO_CABECA, localPinta: grad("pcrista", 1.6, 0.4) };
  K.CP("crista", [-1.75, 55.5, -2], [3.5, 3, 4], ocr, { nome: "crista_raiz" });
  // (c7: a pluma de perfil num plano a 1 px/u saía PICADA/bloco com furos) → pluma do meio SÓLIDA em 2 segmentos (sobe e
  // varre para trás até z ~6 / y 62,4, como a pena de cima da ficha de perfil) + a pluma de baixo sólida (até z ~6 / y 60)
  const m1 = [0.2, 57, 0], dm1 = [0.2, 1, 0.7];
  SEG("crista", m1, dm1, 4, 2.5, 2.5, "crista_meio", ocr1);
  SEG("crista", fim(m1, dm1, 3.6), [0.25, 0.6, 1], 4.6, 2, 2, "crista_meio_ponta", ocr2);
  // (crítico c9b: o plano deitado ainda virava FIO de perfil e SERROTE no 3/4; tubos com degrau na junta = JOELHO DE
  // CANO) → as 2 chamas de lado SÓLIDAS 2 × 5,5 × 2, de (±1,2; 57; 0,5) às pontas (±3,4; 60; 4,5): ~36° para fora de
  // frente, ~37° para trás de perfil; em todos os sólidos a face do fim escura e a última linha dos lados clara
  for (const s of [1, -1]) SEG("crista", [s * 1.2, 57, 0.5], [s * 2.2, 3, 4], 5.5, 2, 2, `crista_${s > 0 ? "e" : "d"}`, ocr3);


  // ---------------- CABELO: nuca + 1 meia-lua por lado ----------------
  // (crítico c6: 3 blocos por lado = OMBREIRAS de frente, MOCHILA COM PUNHO de perfil, CAIXA COM BRAÇOS de costas; topo
  // claro = tampa) → 1 bloco 7 × 4,5 × 4,5 por lado no osso do cacho (42° para trás) girado 20° na raiz: a quina de cima
  // e de fora sobe a y ~50,9 e VIRA a ponta (lição v91: a quina da peça inclinada já faz a ponta). Topo na sombra
  // (pcabelo 2), 2 sulcos escuros na face de fora seguindo a curva, a beira de baixo com 2 entalhes em V, a quina clara.
  G("cabelo", "cabeca", [0, 50, 2]);
  // (crítico c10: nuca 9 × 10,5 × 9 = CAIXOTE/mochila de perfil e no 3/4 de costas; de frente o cabelo parava em y 44
  // com ar embaixo — na ficha cai até a gola, y ~40) → NUCA EM 2 DEGRAUS como o Cocórak: a de cima 9 × 6 × 6 rente
  // debaixo do elmo, a de baixo MAIS LARGA 11 × 5 × 6 girada 15° com a beira de trás descendo — de costas um SINO/
  // cogumelo, de frente o cabelo caindo ao lado do pescoço até y 41, de perfil um degrau descendo para trás.
  // Costas: risca no meio, mechas em V descendo para fora a partir dela, beira de baixo com 3 pontas em V (o escuro
  // entre as pontas). Lados lisos com 1 sulco diagonal — nada de retângulo escuro (lia papelão/bolso).
  const nucaP = (v, X, Y, Z, f) => {
    if (f === "up") return ["pcabelo", 2];
    if (f === "down") return ["pcabelo", 2.6];
    const ax = Math.abs(X);
    if (f === "south") {
      return ["pcabelo", 1.2];   // (o desenho das costas vai pelo índice do texel: costasCima / costasBaixo)
    }
    if (LADO(f) && Math.abs((Y - 41) - (Z - 2) * 0.9 - 3) < 0.45) return ["pcabelo", 2.2];   // 1 sulco diagonal
    return ["pcabelo", 1.2];
  };
  // (crítico c11: as mechas a 0,35 u/u saíam 2 TRACINHOS verticais = par de OLHINHOS na nuca; as 3 pontas no escuro do
  // ovo não apareciam — a costas lisa #3c1634 = mochila) → pintura de costas pelo ÍNDICE do texel (sem o desvio do giro):
  // risca no meio; 1 mecha por lado em diagonal CONTÍNUA da risca (|x| 0,5; y 52) até a quina do bloco de baixo,
  // 0,58 u/u, degraus encostados pela aresta; embaixo 3 PONTAS em V de 3 linhas (3 · 1 · 1 px) claras (tom 1 fixo) com o
  // escuro (tom 3 fixo) entre elas
  // (crítico c12: "d <= (r >= 2 ? 1 : 0)" pintava barra de 3 px em cima e 1 px embaixo = as 3 pontas liam letras "T T T"
  // / cruzes de cemitério; o null devolvia o texel ao ovo, que fazia "Γ" claros nos cantos e uma pirâmide escura e
  // engolia a mecha; o topo do degrau de baixo saía preto; a coluna de ouro do J sobrava 0,5 u para fora da nuca de
  // cima) → costas das 2 nucas em tom FIXO por fileira (degradê leve 1,2 em cima → 1,8 embaixo, sem o ovo); risca de
  // 1 px e 1 mecha por lado no tom 3,2, contínua, degraus encostados pela aresta, terminando na ponta de fora (|x| 4);
  // embaixo DENTE DE SERRA: a ponta no tom da massa e os entalhes vindo de baixo (r 0: escuro em |x| 1, 2, 3, 5, 6;
  // r 1: em |x| 2 e 6) = 3 pontas em V em x 0 e ±4. Nuca de cima 11 de largura (cobre a coluna de ouro de costas), a de
  // baixo 13 (o sino continua abrindo).
  // (c13: risca + mechas coladas no topo = coluna escura de 3 px, lia SETA/árvore) → só o Λ: as 2 mechas saem do
  // MESMO pixel no topo (a divisão das 2 metades da ficha de costas) e abrem até a ponta de fora
  // (crítico c13: o topo 1 px + barra de 3 px fazia ponta de SETA logo debaixo do elmo; na k 8 sobravam 2 quadrados
  // escuros em |x| 4) → o Λ começa em k 2 (o domo debaixo do elmo fica liso, como a ficha) e acaba em k 7
  // (crítico r8: de costas o cabelo ±5,5, mais largo que a faixa do elmo ±4,5, fazia do elmo uma TAMPA, as 2 mechas em
  // diagonal liam ALÇAS, o 2º caixote só 1 u mais largo com dente de serra lia tijolo/camuflagem e o Λ lia pinheiro/
  // letra A = "pote roxo com tampa e alças"; a ficha de costas é um SINO: ±4,5 em y 52, ±5,5 em y 50, a massa de baixo
  // ±9–10 de y 43 a 47) → nuca de cima ESTREITA ±3,5 (o elmo vira coroa; atrás aparecem os ganchos prata da guarda) e
  // a saia LARGA ±9 (o mesmo giro −15°); pintura de costas em tons inteiros: risca de 1 px no meio da nuca de cima
  // (tom 3 nas 3 fileiras de cima, 2 na 4ª), saia com a quina de cima em LUZ (tom 0, as 2 colunas de fora 1), o meio 1 e
  // as 2 de baixo 2; 3 lobos opcionais (entalhes em r0 |X| 4,5 e 5,5, r1 |X| 5,5). Nada de 2 riscos diagonais (viram
  // sobrancelhas na nuca) nem px escuro saindo de um vértice comum (c11–c13)
  // (crítico r9: a nuca ±3,5 caiu no MESMO PLANO do lado do rosto (±3,5) = Z-FIGHTING de perfil; a saia ±9 de y 39,4 lia
  // LAJE/mesa (tampo claro, friso de gaveta que não chegava às beiras), tampava a cúpula roxa do arco e entrava nas
  // ombreiras; os 3 lobos de 1 px viravam quadradinhos — a ficha tem 2 LOBOS (as 2 metades) com um V no meio) → nuca
  // ±4,5 (a largura do elmo) sem a risca, metades em 2 tons (X > 0 claro); saia ±8, y 43–48, giro −6 (base de costas
  // y ~42,3, como a ficha), sentada no aro; topo na sombra (2), fileira de cima da face de trás em luz (0) na largura
  // TODA, metades 1/2, V escuro no meio de baixo (r0 |X| ≤ 1,5, r1 |X| = 0,5)
  const costasCima = (f, i, j, w, h) => {
    if (f !== "south") return null;
    const X = (w - 1) / 2 - i;
    return ["pcabelo", X >= 0 ? 1 : 2, true];
  };
  // (crítico r10: a fileira de LUZ na largura toda + o topo visível de costas liam ABA de chapéu (lição v91: topo de degrau
  // claro = bandeja); a base em 42,3 cobria a fileira de prata do aro) → topo da saia na SOMBRA (3 no meio |X| ≤ 4,5, 2
  // fora), sem fileira de luz (a luz fica só na beira da meia-lua: raiz e ponta), a fileira de baixo escura (3) na
  // largura toda (o lado de baixo dos lobos, que separa do aro), o V uma fileira acima (r1 |X| ≤ 1,5, r2 |X| = 0,5)
  const costasBaixo = (f, i, j, w, h) => {
    const X = (w - 1) / 2 - i, ax = Math.abs(X);
    if (f === "up") return ["pcabelo", ax <= 4.5 ? 3 : 2, true];
    if (f === "north") return ["pcabelo", 2, true];
    if (f !== "south") return null;
    const r = h - 1 - j;
    if (r === 0) return ["pcabelo", 3, true];
    if ((r === 1 && ax <= 1.5) || (r === 2 && ax === 0.5)) return ["pcabelo", 3, true];
    return ["pcabelo", X > 0 ? 1 : 2, true];
  };
  const NC = window.CAB_NUCA ?? { cima: [[-4.5, 46, 1], [9, 6, 6]], baixo: [[-7, 44, 3], [14, 5, 7]], giro: -6 };   // (crítico r10: ±7, base de costas 43,3 → frente 49: os degraus descem como o sino e o aro de prata aparece)
  K.CP("cabelo", NC.cima[0], NC.cima[1], { pinta: nucaP, localPinta: costasCima, volume: OVO_CAB }, { nome: "cabelo_nuca" });
  // (o dono escolheu esta nuca na versão 4 — travada; a armadura se ajusta a ela, não o contrário: crítico a5)
  K.CP("cabelo", NC.baixo[0], NC.baixo[1], { pinta: nucaP, localPinta: costasBaixo, volume: OVO_CAB },
    { nome: "cabelo_nuca_baixo", rot: [window.NUCA_GIRO_T ?? NC.giro ?? -15, 0, 0], pivo: [0, 46, 3] });
  // (crítico c10: sulcos + entalhes em retângulos escuros liam PAPELÃO/bolso) → topo na sombra, 1 sulco só ao longo do
  // cacho, nada de entalhe
  // (crítico r8: a raiz 4 × 4 com o SULCO escuro horizontal no meio lia almofada de FONE com costura; a ponta quase cúbica
  // lia LUVA com polegar de frente e PUNHO de perfil; a meia-lua parava em ±9,5, a ficha vai a ±11,5) → raiz 5,5 × 3,5 × 4,
  // ponta 5 × 2,5 × 2,5 a +40° (o v4 do dono: raiz baixa, ponta para cima); faces largas com a fileira de cima ACESA
  // (tom 0, a beira da meia-lua contínua da raiz à ponta), o meio 1 e a de baixo 2; sem o sulco
  const cachoL = (parte) => (f, i, j, w, h) => {
    if (f === "up") return ["pcabelo", parte === "ponta" ? 1 : 2, true];
    if (f === "down") return ["pcabelo", 1, true];
    if (f === "east" || f === "west") return ["pcabelo", parte === "ponta" ? 2 : 1, true];
    return ["pcabelo", j === 0 ? 0 : j === h - 1 ? 2 : 1, true];
  };
  for (const s of [1, -1]) {
    const L = s > 0 ? "e" : "d";
    G(`mecha_${L}`, "cabelo", [s * 3.5, 47, 2.75], [0, -s * 42, 0]);   // o osso do cacho já vira 42° para trás
    // (c7/c8: 1 bloco girado 20° = barra subindo reta para fora, lia OMBRO/asa levantada de frente) → medido na ficha de
    // frente, a linha de centro do cacho é quase DEITADA ((5, 47,7) → (9, 46,8)) e só a ponta sobe ((10,4, 50)): raiz
    // reta 4 × 6,5 (y 44–50,5) + ponta 3,8 × 4 girada 25° para cima na ponta da raiz → a beira de cima afunda e sobe na
    // ponta (meia-lua), a de baixo sobe de y 44 a ~46,6
    const oclR = { pinta: (v, X, Y, Z, f) => ["pcabelo", 1], localPinta: cachoL("raiz"), volume: OVO_CAB };
    // (crítico r9: a ponta nascia colada na coluna (|x| 5,8) = BRACINHO de costas, toco/cano no 3/4 de costas e braço com
    // PUNHO de perfil; a ficha: a raiz vai até a ponta da saia (|x| 8–9,5) e a ponta sobe ~50° de costas/frente e só ~38°
    // PARA TRÁS de perfil, afinando) → raiz 7,4 de comprido (y 43,5–47,8) no osso de 42°, a ponta de ≈ (±9; 46; 7,7);
    // ponta = LÂMINA 2,5 × 2,5 no osso do cabelo, da raiz (±9,3; 45,8; 7,5) à ponta (±11,7; 48,7; 11,2), afinando na
    // pintura: fileira de cima em luz até a ponta, a última coluna em 2, a face do fim em 3, o topo da ponta em 2
    const MR = window.CAB_RAIZ ?? [[3.5, 43.5, 0.75], [7.4, 4.3, 4]];
    K.CP(`mecha_${L}`, [s > 0 ? MR[0][0] : -MR[0][0] - MR[1][0], MR[0][1], MR[0][2]], MR[1], oclR, { nome: `cabelo_mecha_${L}` });
    // (crítico r10: com o eixo indo mais para TRÁS do que para fora a ponta era TOCO de costas e POLEGAR de perfil (38°))
    // → eixo (±9; 45,8; 7,5) → (±10,8; 49,4; 10,5): de costas 4 u a 63°, de perfil 4,7 u a 50°; a face do fim clara (1)
    const PB = window.CAB_PONTA_B ?? [9.0, 45.8, 7.5], PTT = window.CAB_PONTA_T ?? [10.8, 49.4, 10.5];   // (medido: com o eixo em 11,7 a face de fora ia a |x| 13,2; em 10,6 o topo fica em (11,5; 49,8), a ficha (11,8; 49,3))
    const pontaD = (tt, vv, f) => {
      if (f === "east") return ["pcabelo", 1, true];                     // a face do fim (ponta) (r10: no 3 lia cano cortado)
      if (tt > 0.8) return ["pcabelo", f === "up" ? 2 : 2, true];
      if (vv > 0.2) return ["pcabelo", 0, true];                         // a beira de cima acesa até a ponta
      return ["pcabelo", f === "down" ? 2 : 1, true];
    };
    K.lamina("cabelo", `cabelo_ponta_${L}`, [s * PB[0], PB[1], PB[2]], [s * PTT[0], PTT[1], PTT[2]], [s, 0.3, 0], 2.5, 2.5, pontaD, (q) => q.y);
  }
  return Cube.all.length;
};
"ok";
