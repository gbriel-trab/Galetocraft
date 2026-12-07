// Cocórvolt #006 v20 — CAUDA: cúpula de foices roxo-escuras com 2 raios amarelos (traço A).
// Crítico 03/12, 4ª passada: as foices de curva com largura em fórmula davam contorno serrilhado, ganchos de 1 px e
// vãos entre elas ("espinhos"), e os raios saíam bolotas. Agora o perfil é um MAPA PIXEL A PIXEL tirado da ficha PERFIL
// (projetada na grade do modelo: alt 52, z do modelo = z da projeção − 5, que põe a ponta de trás em z ~28 como antes):
// 5 foices largas em cúpula — F1 arqueia até y 35 e enrola a ponta para baixo em z 24; F2 (raio 1) e F3 (raio 2) caem
// para trás até z 26–27; F4 desce até y 3; F5, junto da asa, até y 6. Cada foice com a ponta em degraus (4 → 3 → 2 px)
// CAINDO; entre as foices empilhadas, 1 px escuro DENTRO da forma (a beira de baixo de cada uma) e 1 px claro em cima
// da de baixo; só entre as PONTAS penduradas há vão, como na ficha. Nenhuma foice em z < 10 acima de y 24 (a sela).
// Rodada c4 (crítico, c3): de costas e no 3/4 de costas as pontas de baixo dos planos de ±32° (2 px de largura, até
// y 3) viravam FIOS pendurados até o chão. Agora F3, F4 e F5 terminam no tornozelo (y 8, 6 e 7), com 3 px de largura,
// as pontas curvando para TRÁS como na ficha PERFIL.
// Construção (rodada c1, 04/12): a massa numa caixa pequena (no osso do corpo) e o mapa repartido num LEQUE de 4
// planos (ver o comentário do LEQUE, embaixo). O sino de costas saiu.
// Raios (crítico 03/12, 5ª passada): o N1 de traços horizontais com um degrau lia "Z de escada" e, em z 13–22, sumia
// atrás da asa no 3/4 (a câmera a 45° só vê a cauda além da beira da asa onde x + z > ~18). Agora o ⚡ da ficha: 2
// cunhas DIAGONAIS (a de cima sobe da ponta fina de trás até o bico, a de baixo desce até a ponta da frente), 12 × 6,
// escolhido entre 9 desenhos no tamanho de jogo (scratchpad teste_raio3/4: A6; o N4 lia barra "/").
// Rodada e7: o A6 de 12 × 6 em z 15–26 mostrava 22 dos 30 texels no 3/4 (1 300 px amarelos; meta do crítico ≥ 1 800 e
// 1 ⚡ inteiro). Projetando cada pixel da cauda da foto 3/4 de volta no plano, a câmera só vê a F2 inteira até a coluna
// 10–11 (z ≥ 18–19).
// Rodada e8 (crítico 03/12, 6ª passada): o A6 em 9 × 5, com as 2 cunhas descendo até os 2 cantos, lia COROA (∧) e o
// espelhado GAIVOTA (∨). Agora o ⚡ da ficha como ela é: o raio clássico DEITADO — o traço de TRÁS sai da ponta fina de
// trás e desce até o dente de BAIXO (a ponta dele); o traço da FRENTE nasce no dente de CIMA (a ponta para cima e para
// trás) e desce em diagonal até a ponta da frente; entre os dois, a dobra (o canto de baixo vazio entre o dente e a
// ponta). [rc1: trocado pelo K15, ver o MAPA] Desenho H2+, 10 × 6 (24 texels; o traço de trás com 2 px de grosso até a ponta e o da frente ligado à barra pela face, não pela quina — no close lia pingo solto, crítico 7ª passada), escolhido no tamanho de jogo contra a ficha, o A6, o N1, o R2 e o R3 do
// crítico (os 2 com os dentes trocados de lado: liam avião ou espada) e o H1 de 12 × 6 (o mais fiel, mas a frente some
// atrás da capa no 3/4: 1 390 px) — scratchpad r8/raios_AB. Raio 1 na F2: z 16–26, y 22–28, 1 px dentro da beira, só a
// ponta da frente (2 texels) atrás da capa no 3/4; o 2º, o 1º espelhado na altura (como a ficha), na F3 em z 15–25,
// y 14–20. No amarelo do medalhão (vraio 1), na glowmask.
// Os 2 leques de antes (28 texels opacos cada: uma linha de 1 px, fio pendurado na briga) saíram.
// A frente das foices F2 e F3 desce 1 u (z 10 → 9) de y 21 a 27 (acima, no parado, entraria no pescoço): de perfil
// ficava uma fresta de fundo de 1 u entre a
// beira de trás da asa fechada (z ~9) e a cauda (320 px nos 2 perfis, rodada e7); na ficha PERFIL a asa encosta na cauda.
window.PARTE_cauda = function () {
  const { G } = PC, { C } = V;
  G("cauda", "corpo", [0, 22, 6]);
  // linha 0 = y 36 (36–37) … linha 36 = y 0; coluna 0 = z 29 (29–30) … coluna 21 = z 8. 1–3: as meias-luas claras;
  // x, y: a sombra debaixo da F1 e da F2; 4, 5: as foices de baixo, na sombra; a, b: raios (na F2 e na F3); . vazio
  // RODADA d1 (04/12, "tem detalhes a melhorar ainda"): de perfil a cauda lia um LUVÃO de faixas horizontais com dedos
  // pendurados (revisao/d1_cauda_*). A ficha PERFIL, separada pelo contorno (scratchpad d1/seg), é um LEQUE de 3
  // meias-luas claras saindo da raiz — F1 em cima com a ponta virando para baixo, F2 com o raio 1 e a ponta mais para
  // trás (z 28), F3 com o raio 2 e a ponta embaixo — separadas por SOMBRA escura (nunca vão branco), com ENTALHE branco
  // só entre as pontas; embaixo, 2 foices escuras (4, 5) com as pontas para o chão (y 5–6, 3 px: de costas, mais fino
  // lia fio). Os raios são o desenho H2+ aprovado, só mudados de lugar para dentro da F2 e da F3
  // RODADA DO 9 (crítico: de perfil lia BLOCO de foices largas empilhadas com a ponta quadrada; na ficha PERFIL são
  // foices SEPARADAS que afinam até a ponta curva, com vão claro entre elas): as pontas de baixo (F3, F4, F5) afinam de
  // 4–5 para 2 px nas últimas 4–5 linhas, com 2 px de vão TRANSPARENTE entre elas; a ponta da F2 solta da F3 (2 px de
  // vão no lugar da sombra); a ponta da F1 cai 1 linha a mais, com 2 px de vão até a F2. Nada abaixo de 2 px (de costas
  // a ±32° ponta fina vira fio, r11)
  // t9 (crítico t5/v8, cauda 7: de perfil lia BLOCO com dentes): o alto em CÚPULA — a beira de trás recua 5 u em y 29
  // (z 23) e 10 u em y 32 (z 18), a F1 arqueia até y 33 e cai em gancho (3 → 2 px) em z 23–24; a divisa F2/F3 em ARCO
  // (sobe no meio, cai na frente); embaixo 3 pontas (4 → 3 → 2 px) caindo quase a prumo (puxadas 2 col. para trás liam FIO no perfil), como a ficha PERFIL
  // t10b (crítico t10: as pontas de 3 px andando 1 col. para trás por linha liam ESPORÃO de perfil e FIO no 3/4 de
  // costas): F3, F4 e F5 em GANCHO curto para BAIXO — 5 px na base (y 10), 4, 3 na ponta (y 8), 1–3 px de vão
  // k5 (crítico k3: no 3/4 de costas o plano de baixo, de quina, terminava em 2 TIRAS — pelo raio, as pontas da F3 e
  // da F4 em y 8): F3 e F4 1 linha mais curtas (5 px em y 10, 3 px em y 9); a F5 (atrás da lâmina) segue até y 8. O toco
  // pedido (base 6 px em y 11, ponta em y 10, k4) tirava os ganchos do perfil: a beira de baixo virava reta (BLOCO)
  // rc1 (crítico rf1, para o 9: os raios não liam raio no 3/4 de costas nem de costas — de costas o plano a ±15°
  // encolhe o desenho a ~0,3 na largura, e o H2+ de 10 × 6, gordo e curto, virava bolota). Raio novo K15, 11 × 5,
  // tirado da ficha PERFIL na grade do modelo (4,84 px/u: traço longo para a ponta de trás, dente para cima, degrau, traço
  // da frente descendo até a ponta). rc2 (crítico rc1): o de baixo é IGUAL ao de cima, dente para cima — na ficha PERFIL
  // e no quadro CAUDA ENERGIZADA os 2 são o mesmo raio (espelhado lia pistola); na F3, linhas 17–21, col. 7–17. O K3 do crítico (o mesmo
  // desenho com traço de 1 px) lia fio e ficava abaixo do mínimo de 2 px (lei 6): o K15 tem o corpo e os 2 dentes com
  // 2 px e só as pontas com 1. Encolhido de costas, o zigue-zague continua (scratchpad rc2_cmp_cauda)
  const MAPA = [
    "......................",
    "......................",
    "......................",
    "............111111....",
    "...........111111111..",
    ".........11111111111..",
    "........111xxxxx1111..",
    "......111.222xxxx1111.",
    "......11.2222222xx111.",
    ".....11.22aa22222xx11.",
    ".....2aaaaaa2222222xx.",
    "....2222aaaaaaaa222xx.",
    "...22222222aa2aa222xx.",
    "..2222222222222aa22xx.",
    "..22222222222222222xx.",
    ".2222222222yyyyyy2222.",
    ".2222222yyy333333yyyy.",
    ".2222..yy33bb333333yy.",
    ".222..ybbbbbb333333yy.",
    ".22...333bbbbbbbb33yy.",
    ".....3333333bb3bb33yy.",
    "...3333333333333bb555.",
    "...333333333333355555.",
    "...333333333335555555.",
    "...333333333445555555.",
    "...333333334445555555.",
    "...333333444445555555.",
    "...33333.44444.55555..",
    "....333...444...5555..",
    "................555...",
    "......................",
    "......................",
    "......................",
    "......................",
    "......................",
    "......................",
    "......................",
  ];
  const cel = (z, y) => (MAPA[Math.floor(37 - y)] || "")[Math.floor(30 - z)] || ".";
  const pena = (ch) => (ch === "a" ? "2" : ch === "b" ? "3" : ch);
  // raiz da cauda (uropígio): |x| 3, y 13–21, z 6–11, no osso do CORPO (na briga a cauda gira e a massa ficava
  // furando o resto). De costas é a base de onde o leque abre
  // Agora à mostra de costas entre as 2 metades do leque: as penas curtas do uropígio, 2 fileiras desencontradas de
  // penas de 3 px com a ponta para baixo (beira de cima clara, ponta no meio, quinas escuras). Lisa no vcauda 3 lia
  // um túnel escuro entre as foices
  C("corpo", [-3, 13, 6], [6, 8, 5], (f, x, y, z) => {
    if (f === "up") return ["vcauda", 2];
    if (f === "down" || f === "north") return ["vcauda", 4];
    const a = f === "south" ? x + 3 : z - 6, r = Math.floor(21 - y), k = Math.floor(r / 4), j = r % 4;
    const u = (((Math.floor(a) + (k % 2 ? 1 : 0)) % 3) + 3) % 3;          // 0, 1, 2 através da pena; 1 = o meio
    if (j === 0) return ["vcauda", 1.4];
    if (j === 3) return ["vcauda", u === 1 ? 2.6 : 4];
    return ["vcauda", u === 1 ? 1.8 : 2.4];
  }, { nome: "cauda_massa" });
  // LEQUE (rodada c1, 04/12). O dono: "Ele de costas está estranho, na imagem oficial mostra as costas dele
  // completamente lisa sem a cauda, não leve isso em consideração dentro do modelo assim, é para mostrar ele de costas
  // sem a cauda, mas ela faz parte do design dele". A vista de COSTAS da ficha tira a cauda só para mostrar as costas:
  // o SINO de pétalas copiado dela (um plano rente atrás da faixa) saiu, e a cauda, que era UM plano no meio (de
  // costas, de quina, sumia), virou um leque de 4 planos (partes.md §9: ave de asa, leque de 3–5 planos), como a arte
  // grande e o EM RINHA. O mapa do perfil continua o mesmo, repartido: as foices de CIMA (F1 e F2, com o raio 1) num
  // par aberto ±12°, as de BAIXO (F3 com o raio 2, F4 e F5) num par aberto ±25°, cada plano com a raiz dentro da massa
  // e a ponta de trás para fora. Projetado de lado, cada plano cai em cima do mapa do perfil: o plano tem o
  // comprimento do mapa ÷ cos(abertura), arredondado para inteiro, e cada coluna lê o mapa em z = 8 + d·cos
  // pinta(grupo, sobra): só as foices do grupo; com sobra, os planos de CIMA pintam também as 2 linhas logo abaixo da
  // fronteira (a sombra y): de perfil, o par de baixo aberto e tombado não encosta no de cima e abria um vão branco
  const pinta = (grupo, sobra) => (zm, y) => {
    const ch = cel(zm, y);
    if (ch === ".") return null;
    const k = pena(ch), dele = (c) => grupo.includes(pena(c));
    if (!dele(ch) && !(sobra && (dele(cel(zm, y + 1)) || dele(cel(zm, y + 2))))) return null;
    if (ch === "a" || ch === "b") return ["vraio", 1];
    // s1 (nuca de costas, para o 9): debaixo da juba o alto da F1 junto do pescoço (y ≥ 31, z < 17) fica na SOMBRA — de
    // costas é o fundo onde caem as pontas das pétalas da nuca (na ficha COSTAS, folhas claras sobre o pescoço escuro);
    // claro, as pontas sumiam nele
    if (ch === "1" && y >= 31 && zm < 17) return ["vcauda", 4];
    if (k === "x" || k === "y") return ["vcauda", 4];               // a sombra entre as meias-luas
    const acima = pena(cel(zm, y + 1)), abaixo = pena(cel(zm, y - 1));
    if ("123".includes(k)) {
      if (acima !== k) return ["vcauda", 1];                         // beira de cima: a luz
      if (abaixo !== k) return ["vcauda", 3];                        // beira de baixo, sobre a sombra
      return ["vcauda", 2];
    }
    if (abaixo !== k) return ["vcauda", 4];                          // 4, 5: na sombra; a beira de baixo e a ponta escuras
    if (acima !== k) return ["vcauda", 2];                           // e a beira de cima com um fio de luz
    return ["vcauda", 3];
  };
  // [nome, foices, |x| da raiz, abertura (graus), comprimento do plano, tombo para fora (graus), y do pivô]
  // r12 (crítico, r11): no 3/4 de costas o par de baixo, aberto 32°, ficava a ~13° da câmera de 45° e lia lâmina fina
  // com um risco amarelo descendo abaixo do pé ("fio"); abrir mais ou menos em y não resolvia (24° testado). Agora o
  // par de baixo também TOMBA para fora (giro em z, pivô na raiz, y 22): a parte de baixo abre como o leque da arte
  // grande e a câmera de 3/4 vê a face. Testados 17,5° e 30°: com 30° o 3/4 de costas mostra a face do par de baixo
  // com os raios inteiros e, de costas, o leque abre como saia de penas; de lado a projeção quase não muda
  // d2 (04/12): o tombo de 30° pendurava o par de baixo PARA FORA da asa — de frente, 2 panos roxos abaixo da asa até
  // |x| ~20 (o sino lia 42 u de largura embaixo; a ficha FRENTE mede 32,6 e não mostra a cauda). Com o mapa novo a
  // parte de baixo é larga (F3, F4, F5) e não lê fio: testados 30, 12,5 e 0 (revisao/t0_*, t12_*): sem tombo a frente
  // fica a da ficha, de costas o leque continua à mostra com os 2 raios e de perfil a projeção é o mapa exato
  // t10 (crítico w4: no 3/4 de costas o par de baixo a ±32° fica de quina — lâmina e fios até o pé). Medido: a câmera
  // de 3/4 de costas olha a 45° do eixo de trás, então um plano aberto perto de 45° fica de quina (normal·câmera: 0,22 a
  // 32°, 0,09 a 40° — o pedido de 40° piorava). A/B: 20° mostra a face e o raio inteiro de 3/4 de costas, mas o raio
  // some no 3/4 de FRENTE (a vista principal: 2 794 → 1 685 px amarelos). Fica 32°; as 3 pontas de baixo agora
  // terminam com 3 px (com 2 viravam fio)
  // s1 (dono: "quero um 9"; crítico k5: no 3/4 de costas o par de baixo, de quina, lia LÂMINA com a ponta pendurada
  // ao lado da perna — o gancho do perfil é a mesma coluna de texels): o par de baixo TOMBA 24° para fora e abre 26°.
  // A/B no tamanho do jogo (abertura/tombo · amarelo no 3/4 de frente, k5 = 10 713): 24/22 · 10 395 (a pena de costas
  // mais larga); 32/18 · 11 050 e 30/24 · 11 108 (de costas a pena ainda estreita, a saia de costas mais aberta);
  // 26/24 · 10 700 — o 3/4 de costas mostra a FACE (raio e ganchos), de frente nada aparece além das asas, o perfil
  // mantém os 3 ganchos. (r12 tinha 32/30: de frente abria 2 abas até |x| ~20; d1–d4 tiraram o tombo)
  // s2 (crítico s1: de COSTAS a 26/24 abria em saia, as pontas 26 px além das asas a y 740 e o manto azul à mostra
  // entre os pares): 24/22 — 13 px além das asas, o amarelo no 3/4 de frente 10 395 (−3 %, não se vê)
  const LEQUE = window.LEQUE_T || [["cima", "12x", 1, 15, 23, 0, 22], ["baixo", "345y", 2, 24, 24, 22, 22]];
  // Cada plano no seu osso: o osso dá a abertura (giro em y) e o plano tomba no PRÓPRIO comprimento (giro em z, aplicado
  // antes da abertura). Com os 2 giros no mesmo cubo o Blockbench aplica o z por último, em volta do eixo do mundo, e a
  // ponta de trás subia ~3,5 u (o perfil desalinhava)
  for (const [nome, grupo, x0, ang, L, tombo, py] of LEQUE) for (const s of [1, -1]) {
    const cs = Math.cos(ang * Math.PI / 180), p = pinta(grupo, nome === "cima"), l = s > 0 ? "e" : "d", osso = `leque_${nome}_${l}`;
    G(osso, "cauda", [s * x0, py, 8], V.R(0, s * ang, 0));
    C(osso, [s * x0, 0, 8], [0, 37, L], (f, x, y, z) => p(8 + (z - 8) * cs, y),
      { nome: `cauda_${nome}_${l}`, rot: V.R(0, 0, s * tombo), pivo: [s * x0, py, 8] });
  }
  return "cauda ok";
};
