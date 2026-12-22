// Cocórvolt #006 v20 — TRONCO (manto, faixa, medalhão, tabardo, saia de penas).
// ESCALA (portão 1): 2,6 blocos do chão à ponta do chapéu × 16 × 1,25 = 52 u. Medidas pela grade da ficha
// (traducao.md). z negativo = frente; x positivo = lado esquerdo do bicho; z = 0 no meio do tronco.
window.PARTE_corpo = function () {
  const { G } = PC, { C, face } = V;
  G("cocorvolt", null, [0, 0, 0]);
  G("corpo", "cocorvolt", [0, 11, 0]);
  G("peito", "corpo", [0, 23, 0]);
  G("tabardo", "corpo", [0, 22.5, -6.6]);

  // cintura (y 11–23): o MANTO marinho continua abaixo da faixa e abre em V invertido (ficha FRENTE; crítico 03/12,
  // 3ª passada: o marinho tinha sumido): debrum de ouro de 2 tx centrado em |x| 4 (y 21) → 7 (y 12), passo de 1 px a cada
  // 3 linhas; dentro da abertura o roxo (a saia de penas), fora o marinho (3 u de cada lado embaixo da faixa); o
  // tabardo (|x| 3) pende no meio
  // o vão entre os 2 planos da asa fechada (o lado do tronco do z −3 para trás): a DOBRA da própria asa — lavanda um tom
  // abaixo dos planos, com as mesmas 2 fileiras de pontas e as rêmiges roxas embaixo. Com roxo chapado e a faixa marrom
  // à mostra no vão, de perfil a asa ficava cortada em duas e o alto lia uma laje cinza solta (03/12)
  // RODADA w (04/12): a asa fechada tomba 15° para trás (parte_asas) e de perfil deixa à mostra, na frente dela, o
  // manto e a faixa, e em cima dela a CAVA de ouro em arco (ficha PERFIL). BEIRA = a beira da frente da asa de perfil
  // (mundo: z −0,4 em y 27 → 4,5 em y 8); TOPO_ASA = o alto da asa = o ARCO da cava (V.ARCO_CAVA, parte_tinta)
  const BEIRA = (y) => -0.4 + (27 - y) * 0.259, TOPO_ASA = (z) => V.ARCO_CAVA(z);
  // rodada u (asa): a dobra levava 0,4 de tom e a matéria dos sólidos virava o fracionário em traços soltos — de costas e
  // no 3/4 de costas a asa lia penugem malhada entre os planos. Agora 1 tom inteiro abaixo, sem matéria (3º item
  // "liso": V.loc não aplica a matéria)
  const dobra = (y, z) => {
    if (y < 8) return ["vroxo", 2, "liso"];
    const p = V.penaAsa(z + 3, y, 1);
    return p ? [p[0], p[1], "liso"] : ["vroxo", 2, "liso"];
  };
  C("corpo", [-8, 11, -6], [16, 12, 12], (f, x, y, z) => {
    if (f === "north") {
      const ax = Math.abs(x), c = 4 + (21.5 - y) / 3;
      // MATÉRIA (rodada do tronco): o debrum clareia em cima; na abertura, as penas roxas da saia com a sombra de 2 px
      // debaixo da beira do manto; o manto escurece para baixo e na quina (traços verticais de pano, V.mat)
      if (Math.abs(ax - c) < 1) return V.mat("vouro", 0.9 + (21.5 - y) * 0.09, x, y);
      // m1 (crítico e2, traço nº 43; ficha FRENTE medida a 4,76 px/u): entre o tabardo e o debrum é o MARINHO do manto
      // (#454a80 em |x| 2,5–6, y 12–20) e, por fora do debrum até a asa, o ROXO-ESCURO das penas (#3c2d4a, ~2,5 u). Estava
      // trocado (roxo dentro, marinho fora): de frente o manto lia um retângulo azul chapado até a asa
      if (ax < c) return V.mat("vmarinho", 1.8 + (21.5 - y) * 0.06 + (ax > c - 2 ? 0.3 : 0), x, y);
      return V.mat("vroxo", 1.8 + (ax > c + 2 ? 0.3 : 0), x, y);   // mn1: 1 tom mais claro, como o peito
    }
    if ((f === "east" || f === "west") && z >= BEIRA(y) + 0.5) return dobra(y, z);
    if (f === "east" || f === "west") return V.mat("vmarinho", 2 + (21.5 - y) * 0.08, z, y);
    // s2 (crítico s1: com o par de baixo da cauda tombado, de COSTAS o vão entre os 2 pares mostrava 2 triângulos do
    // manto azul, 4 443 px contra 532): a face de trás em PENAS roxo-escuras, como a ficha COSTAS — fileiras de 4 linhas
    // de penas de 3 px desencontradas, corpo vcauda 3, quinas de baixo vcauda 4, ponta para baixo 1 tom mais clara. Leque
    // e corpo leem um sino de penas só. Os lados ficam no manto
    if (f === "south") {
      const r = Math.floor(23 - y), k = Math.floor(r / 4), j = r % 4;
      const u = (((Math.floor(x + 8) + (k % 2 ? 1 : 0)) % 3) + 3) % 3;
      if (j <= 1) return ["vcauda", 3];
      if (j === 2) return ["vcauda", u === 1 ? 3 : 4];
      return ["vcauda", u === 1 ? 2 : 4];
    }
    return face("vmarinho")(f);
  }, { nome: "cintura" });
  // peito (y 23–31): manto marinho, peito estufado (1 u à frente da cintura), a gola e o V dourado.
  // Perfil da ficha: a frente do manto desce para a frente, de z −3,7 na gola (y 31) a −6,7 na faixa (~20°) — a peça
  // gira 15° com o topo para trás em volta da quina de baixo da frente (+4° do idle). Na frente, y do mundo = 23 +
  // (y − 23) · cos 15°
  C("peito", [-8, 23, -7], [16, 8, 13], (f, x, y, z) => {
    const ax = Math.abs(x);
    if (f === "north") {
      const yw = 23 + (y - 23) * 0.966;
      // a GOLA (V.gola, no mundo) por cima; embaixo dela, o V DOURADO de 2 tx, de (±7, y 30) até o medalhão (±3,
      // y 26,5), com marinho dentro e fora — a forma dominante da frente (crítico 03/12, 3ª passada: lia blocos de ouro)
      const g = V.gola(x, yw);
      if (g) return g;
      const xv = 3 + (yw - 26.5) * (4 / 3.5);
      if (yw < 29.6 && Math.abs(ax - xv) < 1) return ["vouro", 1];    // nasce debaixo da gola (sem "chifre" de ouro)
      // MATÉRIA: o peito estufado pega luz em cima e junto do V (1 px claro do lado de fora do debrum); escurece para a
      // faixa e para a quina
      // m1 (traço nº 43): por fora do V, de |x| 6,5 à asa, o roxo-escuro da ficha (#2d2435 em y 26); em |x| 5,5–6,5 o
      // marinho 1 tom abaixo (o degrau entre os 2)
      if (ax >= 6.5) return V.mat("vroxo", 1.8 + (31 - yw) * 0.03, x, yw);   // mn1 (crítico as4): 1 tom mais claro (ficha 67,54,68)
      const v = 1.5 + (31 - yw) * 0.1 + (ax >= 5.5 ? 1 : 0) - (yw < 29.6 && ax > xv + 1 && ax < xv + 2 ? 0.4 : 0);
      return V.mat("vmarinho", Math.min(v, 3.2), x, yw);
    }
    // o lado: a asa fechada cobre do z −3 para trás e, de perfil, o sino é estreito no ombro — o alto do lado é o ombro da
    // asa pintado (lavanda, com a fileira de pontas), o resto o roxo debaixo da asa; na frente da raiz, a CAVA: linha de
    // ouro vivo de 2 tx (o tom claro: de lado a luz do jogo é ~0,6); na frente dela, o manto (crítico 03/12, 3ª passada:
    // a laje ocre de 6 × 3,5 lia ombreira)
    // RODADA w: o lado em coordenadas do MUNDO (a peça gira 15° com o topo para trás em volta de y 23, z −7). Atrás da
    // asa, as costas roxas; por cima do alto da asa, a CAVA em arco de 2 tx (de z −2 a 7,5, como a ficha PERFIL: o arco
    // de ouro desce do ombro para as costas); debaixo do alto, a dobra (o V por dentro); o resto, o manto marinho
    // (o ouro claro, vouro 0, saía OLIVA de lado (#998849, crítico 03/12, 4ª passada); o amarelo de raio também
    // (#957611, 5ª passada: o matiz 46° escurecido lê oliva) — o amarelo-alaranjado de lado, matiz 38°)
    if (f === "east" || f === "west") {
      const zw = -7 + (z + 7) * 0.966 + (y - 23) * 0.259, yw = 23 + (y - 23) * 0.966 - (z + 7) * 0.259, top = TOPO_ASA(zw);
      if (zw > 7.2) return ["vroxo", 2.8];
      if (zw >= 3.6 && zw <= 7.5 && yw >= top && yw < top + 1.6) return ["vlado", 1];   // o7: só a perna de trás (o resto da cava está no bloco do ombro)
      if (zw >= BEIRA(yw) + 0.5 && yw < top) return dobra(yw, zw);
      return V.mat("vmarinho", 1.8 + (31 - y) * 0.08, z, y);
    }
    // em cima: na frente do pescoço (z < −3), a gola (a linha de cima do desenho, y 30,7); o resto marinho
    // (rodada w: a cava agora é o arco do lado, por cima da asa — a tira de ouro aqui em cima ficava solta) (lavanda aqui em cima lia
    // uma caixa de ombreira no 3/4)
    // atrás do pescoço (z ≥ −3), o roxo-escuro das costas: de costas ele aparece pelos vãos entre as pontas da juba, e o
    // marinho claro lia 2 tiras azuis acima da faixa (rodada e7; a ficha COSTAS é #31253a ali)
    if (f === "up") {
      if (z < -3) return V.gola(x, 30.5) || ["vmarinho", 1];
      return ["vroxo", 3];
    }
    // as costas: roxo-escuro, como a ficha COSTAS entre a juba e a faixa (#31253a). Com o marinho, o V escuro entre as
    // pontas da juba ficava solto sobre o azul e as 3 pontas liam um rosto (2 traços e um nariz)
    if (f === "south") return ["vroxo", 2.8];
    return face("vmarinho")(f);
  }, { nome: "peito", rot: V.R(15, 0, 0), pivo: [0, 23, -7] });
  // OMBROS DO MANTO (rodada o; dono, 04/12: "Tem muito a melhorar principalmente nos ombros"). Ficha FRENTE (chão 413,
  // 4,76 px/u), meia largura da silhueta: 9,35 em y 31,3 · 10 em 30 · 10,4 em 28,8 · 10,8 em 27,5 · 11,9 em 26,3 — uma
  // CÚPULA escura (81–103, 65–84, 93–118) de |x| 6 a 9,4 em 30–31,7, e a asa lavanda só de 28,8 para baixo. O ombro era a
  // quina do peito (|x| 8 de y 27 a 31, quadrada) e a asa começava em 27: de frente, caixa com 2 pompons pregados.
  // o3 (laje 19 × 2 de topo reto): crítico REPROVADO — prateleira de frente, quina de caixa no 3/4 ("ombreira de topo
  // chato lê CAIXA", lição do Pirococó v110). o4: 2 blocos INCLINADOS, um por lado, 7 × 3 × 9 de |x| 3 a 10 (z −4,9 a
  // 4,1: o talismã pende em z 5), girados 15° com o lado de fora para baixo em volta da quina de cima de dentro (|x| 3,
  // y 32,1). O pivô fica 0,4 acima da conta do crítico (31,7): a quina de cima da frente do peito (|x| 8, y 30,73)
  // furava o alto do bloco. Com 7 de largo a face de fora, girada, recolhe para DENTRO embaixo (quina de baixo em 8,98 /
  // 27,4): medido por raio de frente no parado, meia largura 9,55 em 29,5 · 9,35 em 28,8 · 9,1 em 28 (ficha 10,2 / 10,4 /
  // 10,6), um entalhe debaixo do ombro. Com 8 (|x| 3 a 11): quina de cima de fora 10,73 / 30,0, de baixo 9,95 / 27,1.
  // Pintura no MUNDO (o giro em volta de z):
  // em cima, marinho com o brilho da cúpula (1 tom mais claro no meio da rampa) e 2 tx de fora 1 tom abaixo;
  // de fora, 1 tom abaixo do alto, com a cava de ouro (V.ARCO_CAVA) e, debaixo dela, 2 tx de roxo-escuro (vcauda 4: o
  // alto da raiz da asa na ficha PERFIL e na arte 3/4); de frente, a cúpula marinho-escura e, acima do peito, a gola
  // ob1 (crítico rc1, ombros 8: "de frente o alto é reto, um caixote; na ficha o ombro cai em curva do pescoço à asa" —
  // a queixa do dono). Medido na ficha FRENTE, o alto do manto: y 34 em |x| 6,5 · 32 em 8 · 31,5 em 9 · 30 em 10 · 29 em
  // 10,5 (a asa por baixo) — cai ~47° do pescoço à asa. O bloco de 15° saía do pescoço em 32,25 e ficava 2 u ABAIXO da
  // ficha em |x| 6,5–8, reto, com a quina quadrada em (10,73; 30). Agora o MESMO bloco (um por lado), 8 × 3 × 9, girado
  // 47,5° em volta da quina de cima de dentro (|x| 6, y 34,3): o alto passa a 0,5 u da ficha de |x| 6 a 10,5 e a ponta
  // de fora (11,4; 28,4) encosta na asa. A/B: ob1A com 7 de comprido deixava uma fresta branca entre a ponta e a asa.
  // De frente, a parte de dentro (|x| < 5,5) é a gola; de |x| 5,5 para fora, o capuz roxo (ficha: gola até |x| ~5,25)
  // ob2 (crítico rc3: no 3/4 um VÃO preto entre a ponta de dentro, a gola e a barbela — o bloco de 15° ia até |x| 2,75;
  // e a ponta fazia bico com fresta branca sobre a asa): 1 u mais comprido PARA DENTRO (9) e a ponta 0,5 mais baixa,
  // em (11,4; 27,9). Pivô (5,3; 34,5); o alto fica a ≤ 1 u da ficha FRENTE de |x| 6 a 10,5
  const OMB = 47.5, OPY = 34.5, OPX = 5.3, OL = 9, oc = Math.cos(OMB * Math.PI / 180), os = Math.sin(OMB * Math.PI / 180);
  for (const s of [1, -1]) {
    const mundo = (x, y) => {                              // local → mundo (giro de s·(−OMB) em volta de z, pivô (s·OPX, OPY))
      const dx = x - s * OPX, dy = y - OPY;
      return [s * OPX + dx * oc + s * dy * os, OPY - s * dx * os + dy * oc];
    };
    C("peito", [s > 0 ? OPX : -OPX - OL, OPY - 3, -4.9], [OL, 3, 9], (f, x, y, z) => {
      const [xw, yw] = mundo(x, y), ax = Math.abs(xw);
      if (f === "north") {
        if (yw > 30.6 && ax < 5.5) return V.gola(xw, 30.6) || ["vmarinho", 1.6];   // acima do peito: a gola sobe ao pescoço
        // om1 (crítico as4): por fora de |x| 6,5 a frente do ombro é ROXA, como a cúpula da ficha FRENTE (92,75,109), 1 tom
        // mais clara que o lado do manto embaixo (vroxo 1,8 desde a mn1; era 2,8 na mt1): o marinho ali lia "ombreira" azul. A/B (om1A_ × om1B_ ×
        // om1C_): o alto do ombro em roxo também virava uma mancha acinzentada no 3/4 — o alto fica marinho (o7)
        if (ax >= 5.5) return V.mat("vroxo", 1.0 + (ax > 9.6 ? 0.5 : 0), xw, yw);
        return V.mat("vmarinho", 2.4 + (ax > 9.6 ? 0.5 : 0), xw, yw);
      }
      // o7 (crítico o6): em cima, marinho todo — a gola aqui lia MANCHA ROSA no 3/4 e no perfil, e o roxo de trás um
      // RISCO ESCURO no alto do ombro no pixel do jogo (o roxo fica só na face de trás)
      // ob2 (crítico rc3: inclinada a 47,5°, a face de cima ficava do lado da luz e lia OMBREIRA marinho lisa no 3/4, no
      // perfil e na rinha, tapando a gola até a barbela). Agora as camadas da ficha PERFIL (medidas em x 900–924) e da
      // arte 3/4, em y do MUNDO: acima de 31,2 a gola lavanda (a borda de baixo em tufos de 2 tx, 1,4 u mais baixos a
      // cada 4 colunas), de 31,2 a 29,6 o manto na sombra (marinho 2,5 / 3,0) e embaixo a cava de ouro
      if (f === "up") {
        // na face de CIMA a lib dá o x espelhado (memória pintura-espelho-face-up): o texel i está em de + (w − 1 − i)
        const de = s > 0 ? OPX : -OPX - OL, yw = mundo(2 * de + OL - x, y)[1];
        const u = Math.floor(z + 4.9 + 1e-6), tufo = u % 4 === 1 || u % 4 === 2, yb = 31.2 - (tufo ? 1.4 : 0);
        if (yw > yb) return ["vlavanda", yw < yb + 0.75 ? 2 : 1];
        // rc6: a faixa RETA (A/B rc6A × rc6B: o arco, com as 2 colunas da frente e as 2 de trás 1 linha abaixo, lia escadinha)
        if (yw > 29.6) return V.mat("vmarinho", yw > 30.4 ? 2.5 : 3.0, xw, z);
        return ["vouro", 1];
      }
      if ((s > 0 && f === "west") || (s < 0 && f === "east")) {      // a face de FORA (V.loc: "west" = x máximo)
        // rc6 (crítico rc5): girada 47,5°, esta face (a PONTA, 3 × 9) olha para fora e para BAIXO — o ouro da cava aqui saía
        // OCRE (127,86,15) e, com a beira escura, a cava de perfil virava 2 listras. A cava agora é só a faixa de ouro da face
        // de cima (que sai com o ouro certo); a ponta é o manto na sombra (o mapa de pixels da cava da o8, para a face de
        // fora de pé, saiu: está no scratchpad/rc2_bak)
        return ["vmarinho", 3];
      }
      // o7: a face de DENTRO (a fenda entre os 2 blocos, debaixo da barbela) é a gola lavanda, como a ficha — inteira
      if (f === "east" || f === "west") return V.gola(xw, Math.max(yw, 30.6)) || ["vlavanda", 1];
      // ob2 (raio da câmera no 3/4: o VÃO preto do crítico rc3 era esta face): girada 47,5°, a face de BAIXO do ombro vira
      // para dentro e aparece sobre o pescoço, vista do outro lado; no roxo 3, na sombra, lia buraco. A gola, 1 tom abaixo
      if (f === "down") return ["vlavanda", 2];
      // o7: atrás, as costas em PENAS (a ficha COSTAS), não tijolo: 1 tx claro no alto e a fileira de pontas embaixo
      if (f === "south") {
        const lin = Math.floor(OPY - y), u = Math.floor(Math.abs(x - s * OPX)) % 3;
        if (lin <= 0) return ["vcauda", 2];
        if (lin === 1) return ["vcauda", 3];
        return ["vcauda", u === 1 ? 3 : 4];
      }
      return ["vroxo", 3];
    }, { nome: s > 0 ? "ombro_e" : "ombro_d", rot: V.R(0, 0, -s * OMB), pivo: [s * OPX, OPY, 0] });
  }
  // faixa de corda: 3 voltas de 1 tx (claro/escuro alternados). Pintura no corpo, não peça que salta (partes.md §12):
  // rente ao tronco (|x| 8 + 0,05; z −7,5 a 7,5), some debaixo da asa como na ficha (crítico 03/12, 3ª passada: com
  // 17 × 15 passava por cima da asa como uma tábua). Atrás vai até z 7,5: as costas do peito girado inclinam para trás
  // (z 6,2 em y 22 → 7,0 em y 25) e, com a faixa em z 6,5, tapavam o alto dela — de costas só 1,3 u à mostra (4ª passada)
  // (dos lados, do z −3 para trás, a faixa passa debaixo da asa: ali é a dobra da asa)
  // MATÉRIA (rodada do tronco): CORDA torcida — fios em diagonal de 4 px de passo (escuro, médio, claro, claro),
  // deslocados 1 px por volta: cada fio tem sombra e brilho, como a corda enrolada da ficha; a volta de baixo 1 tom
  // abaixo. (1 px escuro a cada 3 lia xadrez: diagonal de 1 px vira pontos soltos, pintura.md §6)
  C("corpo", [-8, 22, -7.5], [16, 3, 15], (f, x, y, z) => {
    if ((f === "east" || f === "west") && z >= BEIRA(y) + 0.5) return dobra(y, z);
    if (f === "up" || f === "down") return ["vmarrom", f === "up" ? 1 : 3];
    const a = f === "north" || f === "south" ? x : z, vol = Math.floor(y - 22);   // vol 0 = a de baixo
    const k = ((Math.floor(a) + vol) % 4 + 4) % 4;
    return ["vmarrom", [2.8, 1.8, 0.8, 1][k] + (vol === 0 ? 0.6 : 0)];
  }, { nome: "faixa", inflate: 0.05 });
  // medalhão (ficha): ANEL dourado + miolo marrom-escuro + raio AMARELO. 6 × 6, pixel a pixel; escolhido entre 4
  // desenhos testados lado a lado no tamanho de jogo (revisao/simbolos_teste.png, M3)
  // rodada do 9 (crítico: o miolo quadrado de 4 × 4 lia FIVELA; a ficha tem um DISCO): os 4 cantos do miolo no ouro
  // da borda (disco de 12 tx) e o raio nos 2 × 4 do meio, longe dos cantos
  const MEDALHAO = [
    "cooooc",
    "oodYoo",
    "odYYdo",
    "oYYddo",
    "ooYdoo",
    "cooooc",
  ];
  // n9 (crítico n9d: as 2 linhas do meio iguais faziam uma barra em pé, "fenda de olho de gato"): o degrau do ⚡ — a
  // linha de baixo do meio desce para a esquerda (cima à direita, baixo à esquerda)
  const med = V.mapa(MEDALHAO, -3, 26.5);
  C("corpo", [-3, 20.5, -8.5], [6, 6, 1], (f, x, y) => {
    if (f !== "north") return ["vouro", 2.6];
    const ch = med(x, y);
    // miolo no marrom medido na ficha (mediana (112, 67, 52) = vmarrom 2; o vmarrom 4 quase preto ficava 1 tom e meio
    // mais escuro e dava o maior salto de luz do modelo, Etapa 10); as quinas no ouro escuro da borda (e4, crítico e3: no
    // vouro 4 liam marrom, 4 pontos soltos)
    return ch === "c" ? ["vouro", 2] : ch === "d" ? ["vmarrom", 2] : ch === "Y" ? ["vraio", 1] : ["vouro", y > 24 ? 1 : 2];
  }, { nome: "medalhao" });
  // tabardo: azul-ardósia com borda dourada de 1 tx, ponta em V e o RAIO DA FICHA pixel a pixel: cunha de 3 tx em
  // cima, degrau, cauda fina em ponta. 6 u (|x| 3; ficha 5 u com a borda, +20 % para caber a cunha) — crítico 03/12,
  // 3ª passada: com 9 u o manto sumia. Raio no amarelo do medalhão (vraio 1): os 3 raios do bicho num amarelo só.
  // (g borda, . ardósia, # raio, espaço = vazio). As linhas 0–2 ficam atrás da faixa e do medalhão.
  const TABARDO = [
    "g....g",
    "g....g",
    "g....g",
    "g.###g",
    "g.##.g",
    "g##..g",
    "g####g",
    "g..##g",
    "g.##.g",
    "g.#..g",
    "g#...g",
    "g....g",
    "gg..gg",
    " g..g ",
    " gggg ",
    "  gg  ",
  ];
  const tab = V.mapa(TABARDO, -3, 23);
  C("tabardo", [-3, 7, -6.6], [6, 16, 0], (f, x, y) => {
    const ch = tab(x, y);
    if (!ch || ch === " ") return null;
    if (ch === "g") return ["vouro", 1];
    if (ch === "#") return ["vraio", 1];
    return ["vardosia", y > 15 ? 1.6 : 2.2];
  }, { nome: "tabardo" });
  // saia: pontas de penas roxas abaixo da cintura (frente dos lados, lados, costas)
  const pontas = (n, larg) => (f, x, y, z) => {
    const u = (f === "east" ? z + 6 : x + 8) / larg, s = V.serra(u, n);
    if (y <= 8 + 3.2 * s) return null;
    // MATÉRIA (pintura.md §8): o miolo da pena mais claro, a beira (junto do entalhe) mais escura, a raiz no tom do manto
    return V.mat("vroxo", 1.9 + s * 1.1 + (y > 11 ? 0.4 : 0), f === "east" ? z : x, y, 2);
  };
  C("corpo", [4, 8, -6.05], [4, 4, 0], pontas(4, 16), { nome: "saia_fe" });
  C("corpo", [-8, 8, -6.05], [4, 4, 0], pontas(4, 16), { nome: "saia_fd" });
  C("corpo", [8.05, 8, -6], [0, 4, 12], pontas(4, 12), { nome: "saia_le" });
  C("corpo", [-8.05, 8, -6], [0, 4, 12], pontas(4, 12), { nome: "saia_ld" });
  // (a saia de trás saiu: a massa da cauda, encostada nas costas do manto, cobre esse lugar)
  return "corpo ok";
};
