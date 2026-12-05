// Cocórvolt #006 v20 (03/12/2026, do zero, skill galeto-3d) — rampas e pintores do galeto.
// ESBOÇO (etapa 3): cores lisas da ficha por material, mais as marcas que fazem ler (olho, raio, debrum).
// A matéria (pintura.md §5) entra parte por parte, nas rodadas 4–9.
window.PARTE_tinta = function () {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  // rampas de 5 tons (claro → escuro); tom 2 = cor da paleta da ficha ~7 % mais escura e ~8 % mais saturada,
  // passo de luz ~6 %, matiz girando 3–5° por passo (sombra colorida, nunca cinza)
  const R = {
    vroxo: ["#7c5a80", "#62466c", "#483452", "#3a2646", "#2a1a36"],     // cabeça e saia (ficha #504058)
    // cauda: plano visto de LADO (luz ~0,6) e sino de COSTAS (~0,75) — com o vroxo o perfil saía (44, 31, 52), quase
    // preto, contra a ficha medida (70, 52, 72) no meio, (98, 73, 100) na beira clara e (42, 33, 46) no contorno; esta
    // rampa, vezes a luz, dá esses três (tom 2, 1 e 4). Matiz da ficha: R ≈ B (roxo avermelhado), sombra para o azul
    vcauda: ["#ac80ac", "#946c98", "#7c5a80", "#62466c", "#483452"],
    // asas, gola e peito. Rodada da asa (04/12): o lavanda da ficha é ROSADO — asa fechada #b699ad e #b996ac, 2ª fileira
    // #a38699, peito #b08ea6, arte grande (187, 154, 175): matiz ~320°. A rampa antiga (#c0afd0, matiz 271°) saía
    // cinza-azulada; esta é a mesma rampa com o matiz em 315° e a saturação × 0,9 (mesma luz)
    vlavanda: ["#e2cbdc", "#d0b2c9", "#ba96b1", "#a47c9a", "#836a80"],
    vmarinho: ["#646aa2", "#52578f", "#42457c", "#343668", "#272852"],  // manto (ficha #505080)
    vardosia: ["#8496c6", "#6f82b6", "#646aa2", "#485a90", "#384876"],  // tabardo (azul-ardósia da ficha)
    vouro: ["#ffe27a", "#fcca4c", "#f0b030", "#d48e1e", "#ae6a14"],     // debrum, talismã, raios, pernas, bico (ficha #f8c048)
    vpalha: ["#fff3dc", "#fbe6c2", "#f0d2a6", "#dcb886", "#c09868"],    // palha do chapéu (ficha #f8e0c0)
    vchapeu: ["#7a5668", "#674656", "#553646", "#442836", "#341c28"],   // topo escuro do chapéu
    vmarrom: ["#925c40", "#925c40", "#7a4a34", "#62382a", "#62382a"],   // faixa de corda (ficha #805040)
    vverm: ["#f0584a", "#dc3c32", "#c42a26", "#a01e20", "#7a161a"],     // barbelas (ficha #c83028)
    vmalva: ["#c8b0c0", "#ba96b1", "#a47c9a", "#836a80", "#7c5a80"],    // bochecha, garganta, gola (ficha #a3889d–#b299a9)
    vluz: ["#ffffff", "#d6f2ff", "#8ed2ff", "#3f9cf6", "#1d5fd6"],      // olho, borda da aba, faíscas (glowmask)
    // amarelo de raio, mais saturado que o ouro: tons 0–1 brilham (raios da cauda, na glowmask: de lado o amarelo lia
    // OLIVA); o tom 2 não brilha (raio do tabardo)
    // rc2 (crítico rc1): o tom 1 era #ffe03c, amarelo-LIMÃO (matiz 50°); a ficha mede um dourado-âmbar só, matiz 41°
    // (cauda 252,194,66; quadro 254,201,83; medalhão 245,199,71). Agora #fcc242, a 18 do vouro 1 (o ouro não brilha)
    vraio: ["#fff3a6", "#fcc242", "#f8c41c", "#d89c10", "#b07808"],
    // amarelo-ALARANJADO das faces de lado (bico, maxila, cava, canela): crítico 03/12, 5ª passada — o amarelo de matiz
    // 46° vezes a luz do lado (~0,6) lia OLIVA (#957611). Matiz 36–38°, S ≥ 80 %: o tom 1 (#ffad1f) sai (153, 104, 19)
    // de lado, G/R 0,68
    vlado: ["#ffc65a", "#ffad1f", "#f09612", "#d4780c", "#ae5a08"],
    // garras (rodada das pernas, 04/12): marrom da ficha FRENTE — mediana (92, 63, 55), brilho (118, 82, 71), sombra
    // (56, 38, 41); o vescuro quase preto lia "dedos pretos" no jogo
    vgarra: ["#b88a78", "#9c7468", "#7c5446", "#62382a", "#40292a"],
    vescuro: ["#5a4648", "#442836", "#34282c", "#261c20", "#181214"],   // garras, raio do talismã
    // a aba por baixo (arte grande: #533e3b–#754a44; a face de baixo recebe ~0,55 de luz, por isso a rampa é mais clara)
    vaba: ["#b08878", "#9c7468", "#8a6458", "#76544a", "#5e443c"],
  };
  // PALETA (régua nova, 04/12: o 10 é o Cobblemon, mediana de 23 cores; aqui eram 47 de uso real, 22 só de roxo e
  // malva, 10 pares a menos de 15 RGB um do outro). Cada par quase igual virou o tom mais usado do par — roxo 1–2 = cauda
  // 3–4, malva 1–2 = lavanda 2–3, lavanda 4 = malva 3, malva 4 = roxo 0 = cauda 2, ardósia 2 = marinho 0, garra 1 = aba
  // 1, garra 3 = marrom 3, escuro 1 = chapéu 3. A olho não muda; as rampas viram uma família. O chapéu fica no VINHO QUENTE da
  // ficha (copa R > B, (96–112, 64–72, 72–80)): no roxo 2–3 a copa renderizava (68, 49, 77) e lia "chapéu roxo", fundida
  // com a nuca e a cauda (crítico c2). Para seguir em 35, a corda perde os 2 extremos (marrom 0 = 1, 4 = 3: ~50 px cada)
  for (const k in R) PC.RAMPA[k] = R[k].map(hex);
  const T = (r, t) => PC.tom(r, t);

  // V.loc: pintor por COORDENADA da peça (convenção Bedrock, antes do giro da peça): fn(f, x, y, z) → [rampa, tom]
  // | null (transparente). Mesmo mapeamento face → coordenada do K.proj do molde.
  const V = window.V = {};
  V.T = T;
  // MATÉRIA (Etapa 10, 04/12: a régua reprovava 4 portões de pintura — 61 % de face chapada, 2,8 tons por face, 12 % de
  // vizinhos mudando, salto de luz 24,7). Nas rampas de MASSA (penas, manto, cauda, palha, canela), fora da cabeça:
  // (1) degradê em cada face com 6 tx ou mais de altura — o alto mais claro que o pé (até 1,6 tom; 1,2 deixava o salto
  // de luz em 24: as marcas da ficha no peito e no medalhão dominam), a luz de cima (pintura.md §4); (2) o tom quebrado (1,4, 2,6…) deixa de ser arredondado (o PC.tom arredondava e a
  // pintura saía chapada): vira TRAÇOS verticais de 1–3 px misturando os 2 tons vizinhos, como o V.mat do manto. As
  // marcas (raio, debrum, olho, brilho) ficam de borda firme
  V.MATERIA = new Set(["vlavanda", "vroxo", "vmarinho", "vcauda", "vmalva", "vpalha", "vchapeu", "vlado", "vardosia", "vmarrom"]);
  const hs2 = (i, j) => { const q = Math.sin(i * 12.9898 + j * 78.233) * 43758.5453; return q - Math.floor(q); };
  V.materia = (r, t, f, i, j, w, h) => {
    if (h >= 6 && r !== "vlado") t += (j / (h - 1) - 0.5) * Math.min(1.6, h / 6);           // nas faces de cima/baixo, de trás p/ frente
    const b = Math.floor(t), fr = t - b;
    if (fr < 0.2) return [r, b];
    if (fr > 0.8) return [r, b + 1];
    const lin = Math.floor((j + 7 * hs2(i, 3.1)) / 3);
    return [r, hs2(i, lin) < (fr - 0.2) / 0.6 ? b + 1 : b];
  };
  V.loc = (de, tam, fn, mat = false, grao = null) => (f, i, j, w, h) => {
    let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2;
    if (f === "north") { x = de[0] + i + 0.5; z = de[2]; }
    else if (f === "south") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + tam[2]; }
    else if (f === "east") { x = de[0]; z = de[2] + (w - 1 - i) + 0.5; }
    else if (f === "west") { x = de[0] + tam[0]; z = de[2] + i + 0.5; }
    else if (f === "up") { x = de[0] + i + 0.5; z = de[2] + j + 0.5; y = de[1] + tam[1]; }
    else { x = de[0] + i + 0.5; z = de[2] + (h - 1 - j) + 0.5; y = de[1]; }
    const r = fn(f, x, y, z);
    if (!r) return null;
    let m = r;
    if (mat && r[2] !== "liso" && V.MATERIA.has(r[0]) && (mat !== "oculta" || f === "up" || f === "down" || f === "south")) m = V.materia(r[0], r[1], f, i, j, w, h);
    if (grao && grao.has(m[0])) return T(m[0], V.grao(Math.round(m[1]), i, j));
    return T(m[0], m[1]);
  };
  // GRÃO (régua nova, 04/12; crítico: o Blaziken tem grão fino de baixo contraste no corpo todo, o manto e as pernas do
  // Cocórvolt eram lisos — vizinhos mudando 29 % contra 45 % no Cobblemon). ~20 % dos pixels 1 tom acima ou abaixo, em
  // manchas de 1–2 px na horizontal; nunca o tom 4 (o extremo escuro) nem o 0. Só nos sólidos de pano e de perna (V.GRAO):
  // planos, marcas, debrum, corda e a dobra da asa ficam de fora
  V.grao = (t, i, j) => {
    const q = hs2(Math.floor((i + (j % 2)) / 2) + 0.37, j + 11.3);
    if (q >= 0.2) return t;
    const sobe = hs2(j + 5.1, Math.floor((i + (j % 2)) / 2)) < 0.5;
    if (sobe && t - 1 >= 1) return t - 1;
    if (t + 1 <= 3) return t + 1;
    return t - 1 >= 1 ? t - 1 : t;
  };
  V.GRAO = [[/^(corpo|peito)$/, new Set(["vmarinho"])], [/^coxa_/, new Set(["vroxo"])], [/^canela_/, new Set(["vlado"])]];
  // caixa: cria a peça já com o pintor por coordenada
  // na cabeça (rosto, olho, bico, barbelas, pálpebras afinados pelo crítico) a matéria só nas faces escondidas (alto,
  // nuca, baixo: debaixo do chapéu e da juba); nos talismãs, nada
  // planos (penas, cauda, juba) ficam sem a matéria: o pontilhado apagava as fileiras de penas; a régua só mede sólidos
  V.SEM_MATERIA = /^(cabeca|maxila|barbela|palpebra|talisma)/;
  V.C = (osso, de, tam, fn, o) => PC.C(osso, de, tam, V.loc(de, tam, fn,
    window.MATERIA_OFF === true || Math.min(...tam) === 0 || (o && o.semMateria) || /^talisma/.test(osso) ? false
      : V.SEM_MATERIA.test(osso) ? "oculta" : true,
    Math.min(...tam) === 0 || window.MATERIA_OFF === true ? null : ((V.GRAO.find(([re]) => re.test(osso)) || [])[1] || null)), o);
  V.liso = (r, t = 2) => () => [r, t];
  // luz fraca por face (pintura.md §4: topo +1, costas −1, base −1); o motor faz o resto
  V.face = (r, t = 2) => f => [r, f === "up" ? t - 1 : f === "down" ? t + 1 : f === "south" ? t + 0.6 : t];
  // serra de pontas: fração 0..1 ao longo da beira → profundidade do entalhe (0 na ponta, 1 no fundo do V)
  V.serra = (u, n) => { const k = ((u * n) % 1 + 1) % 1; return Math.abs(k - 0.5) * 2; };
  // ASA FECHADA (rodada da asa, 04/12): 3 fileiras de penas compridas com a ponta em V para baixo (ficha FRENTE e
  // PERFIL: as coberteiras curtas no ombro, a fileira do meio e as penas longas até o joelho). Cada fileira:
  // [y da ponta, largura da pena, fundo do V, tom do corpo, deslocamento]. O pixel é da 1ª fileira (de cima para baixo)
  // cujo contorno de pontas fica abaixo dele; logo abaixo da ponta de cima, 1 tx de sombra; em cada pena, 1 tx escuro
  // de divisa e 1 tx claro ao lado (a beira que pega luz); a ponta com 1 tx mais escuro. a = posição ao longo da beira
  // (u), d = tons a somar (luz de cada superfície). null = abaixo da última fileira
  // (penas de 3 tx com divisa escura e beira clara liam FRANJA de listras, revisao/asa1*: a pena da ficha é larga e
  // longa, 2–3 por fileira na largura da asa; agora 5–5,5 tx, divisa e beira com contraste menor)
  // rodada u: a face da asa fechada tem só 11 × 26 tx — 3 fileiras de penas de 5–6 tx viravam mosaico (u1). Agora 2:
  // as coberteiras curtas em cima (y 22–30) e as PENAS-LÂMINA longas (14 tx, de y 22 às pontas em 8–12), como as
  // penas compridas da ficha; 5 tx de largura (3 de luz, 2 de sombra), ~2 por plano
  // u3: medido de frente, linha a linha (meia largura, % da altura do topo): a ficha é um SINO — 45 %: 9,1 · 55 %: 13,3 ·
  // 65 %: 16,0 · 70 %: 16,4 · 80 %: 15,1 · 85 %: 14,7 (as penas lavanda chegam ao joelho em toda a largura) —; o modelo
  // era uma BOLA — 50 %: 13,6 · 60 %: 15,5 · 75 %: 11,7 · 85 %: 8,4: as lâminas acabavam em y 8–12 do plano e embaixo só
  // ficavam as rêmiges roxas no terço de dentro. As lâminas agora descem até y 6 (pontas 6–10 do plano, ~7–11 no mundo)
  V.TALISMA_COR = ["vmarrom", 3];   // o raio do talismã (parte_chapeu). A/B t6 no jogo: #7a4a34 lia fraco, vescuro 1 frio; #62382a = ficha (108, 70, 64)
  // RODADA v (crítico na u4: "CONTAGEM ERRADA" — a ficha tem 3 andares; a penugem vinha dos 5 tons em manchas, não das
  // 3 fileiras). De volta a 3 andares, em lâminas de 2 tons: coberteiras com ponta em y 22, médias em 14 (desencontradas
  // meia pena), longas em 6 (a beira de baixo). A/B (revisao/v2*, v3*): penas de 5 tx com V de 3 linhas e sombra roxa
  // liam ESCAMA/camuflagem no jogo (cada andar uma corrente de chevrons escuros); 6 tx com V de 5 linhas são as folhas
  // compridas e pontudas da ficha 3/4
  // a1 (crítico mt1/o6: "pano manchado", as fileiras não liam; salto 21): as 3 fileiras em DEGRAU de 1 tom (0, 1, 2),
  // a de cima a mais clara, como a ficha (coberteiras claras, longas na sombra)
  V.FILAS_ASA = [[22, 6, 5, 0, 0], [14, 6, 5, 1, 3], [6, 6, 5, 2, 0]];
  // o ARCO da cava (ficha PERFIL, no mundo): o ouro do manto por cima da asa fechada — z −1 / y 26,2 → ápice z 1 / y 26,5
  // → z 4 / 25,75 → z 6,5 / 24 (rodada w). parte_asas corta o alto da asa por ele; parte_corpo pinta o ouro em cima
  // DESCER um osso inteiro (peças e ossos filhos) depois de montado: a pintura usa as coordenadas do script (V.loc),
  // então desce junto sem mudar nada. RODADA h (04/12): a cabeça com o chapéu desce V.DESCE_CABECA — de perfil o olho
  // (40,5), o bico (37–39,6) e a aba da frente (46) ficavam 1,5 u acima da ficha PERFIL (39 · 36–38,9 · 44,5) e o galeto
  // passava do alvo de 52 u
  V.DESCE_CABECA = -1;
  V.DESCER = (nome, dy) => {
    const vai = (g) => { g.origin[1] += dy; g.children.forEach(ch => { if (ch instanceof Group) vai(ch); else { ch.from[1] += dy; ch.to[1] += dy; ch.origin[1] += dy; } }); };
    const g = Group.all.find(g => g.name === nome); if (g) vai(g);
  };
  // o1 (dono, 04/12: "Tem muito a melhorar principalmente nos ombros"): medido de novo na grade da ficha PERFIL (chão 414,
  // 4,84 px/u; a faixa da ficha cai em 20,7–24,0, a do modelo em 22–25: a grade bate), o ARCO de ouro vai de z −2,1 /
  // y 27,5 (frente) ao ápice z 1,6 / 29,3 e desce a z 6,4 / 25,3 (costas), com o ouro de 28,1 a 29,3 no ápice — 1 u mais
  // alto e mais curvo que o de antes (27 − 0,083·(z − 1)²). Aqui é a BEIRA DE BAIXO do ouro (o alto da asa)
  V.ARCO_CAVA = (z) => 28.1 - 0.155 * (z - 1.3) * (z - 1.3);
  // RODADA u (04/12, dono: "Precisamos de upgrade principalmente na asa dele"). A asa fechada lia PENUGEM (de frente um
  // pompom cinza, de 3/4 uma placa borrada): cada pena tinha 5 tons em manchas (listra de 1 tx, cálamo de 2 tx, alto mais
  // claro, divisa, sombra) e, com a asa a 50°, isso virava ruído; no jogo não se via pena nenhuma. A ficha (arte 3/4,
  // FRENTE, PERFIL) tem PENAS-LÂMINA grandes e lisas: cada uma com 1 lado claro e 1 lado de sombra, ponta em V, e a
  // fileira de cima deixando sombra sobre a de baixo. Agora é isso, em 2 tons por pena + a ponta 1 tom abaixo: luz em 4 de
  // 6 tx, sombra em 2 (o lado de trás da lâmina), a ponta (2 linhas) 1 tom mais escura, e 1 tx serrilhado de sombra
  // logo abaixo das pontas da fileira de cima. 2 fileiras (eram 3), penas de 5 tx com ponta mais funda (V de 2,5 e 4). Mesmo tamanho e
  // mesmo contorno da q0 (o dono não quis a asa mais fina e espetada da q4: "piorou a asa"). Tons inteiros da mesma
  // rampa: nenhuma cor nova
  V.penaAsa = (a, y, d = 0) => {
    const F = V.FILAS_ASA, tt = (v) => ["vlavanda", Math.max(0, Math.min(4, v + d))];
    let ant = null;
    for (const [yb, w, vd, tom, off] of F) {
      const u = (((a + off) / w) % 1 + 1) % 1, borda = yb + vd * Math.abs(u - 0.5) * 2;
      // t8 (crítico na v5): a linha da ponta do V tinha 1 tx e as longas acabavam em fios; o V começa na 2ª linha (2 tx)
      if (y >= borda && y >= yb + 1) {
        // sombra serrilhada sob as pontas de cima, 2 tx: o tom mais escuro da lavanda e, embaixo, o 3 (o crítico pediu o
        // roxo 1: no A/B v3 ele fazia a corrente de chevrons escuros; o roxo 0 em 1 tx ficava no meio; o lavanda 4 + 3 lê a
        // fileira de cima por cima da de baixo sem manchar — e não some de lado como o tom + 2 da u4)
        // a1 (crítico mt1): a sombra de 2 linhas (lavanda 4 e 3) debaixo das pontas de cima encostava o tom 4 no 0 — manchas
        // escuras soltas pelo plano a 50° ("pano manchado"). Agora a DIVISÓRIA de 1 tx, 2 tons abaixo do corpo da fileira de
        // baixo (1 abaixo do lado de sombra da lâmina). A/B (revisao/as1_ × as1b_): com 1 tom abaixo as fileiras sumiam
        // (a asa lia lisa); com 2, cada ponta em V vira um contorno fino, como as lâminas da ficha 3/4
        if (ant !== null && y >= ant - 1) return tt(tom + 2);
        // v1: a ponta 1 tom abaixo, com a sombra roxa de 2 tx e o lado de sombra, picava cada pena em 3 manchas (close
        // 3/4 lia escama): a lâmina fica em 2 tons, luz e o lado de sombra
        const sombra = u * w >= w - 2;
        return tt(tom + (sombra ? 1 : 0));
      }
      ant = borda;
    }
    return null;
  };
  // raio em zigue-zague (3 traços): ponto (a, b) numa caixa [0..1]² → dentro do raio?
  V.raio = (a, b, esp = 0.22) => {
    const seg = [[0.62, 0.0, 0.30, 0.52], [0.30, 0.52, 0.66, 0.48], [0.66, 0.48, 0.36, 1.0]];
    for (const [x0, y0, x1, y1] of seg) {
      const dx = x1 - x0, dy = y1 - y0, t = Math.max(0, Math.min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy)));
      if (Math.hypot(a - (x0 + t * dx), (b - (y0 + t * dy)) * 0.75) < esp) return true;
    }
    return false;
  };
  // MAPA DE CARACTERES (crítico 03/12: todo raio desenhado PIXEL A PIXEL, nunca por fórmula): linhas de cima para baixo,
  // como se vê de FRENTE (coluna 0 = x mais negativo, o lado direito do bicho, que fica à esquerda de quem olha).
  // V.mapa(linhas, xEsq, yTopo)(x, y) → o caractere do pixel | null fora do mapa
  V.mapa = (linhas, xEsq, yTopo) => (x, y) => {
    const i = Math.floor(x - xEsq), j = Math.floor(yTopo - y);
    if (j < 0 || j >= linhas.length || i < 0 || i >= linhas[j].length) return null;
    return linhas[j][i];
  };
  // traço reto entre centros de pixel (raio das foices): o pixel está a menos de esp da poligonal?
  V.linha = (pts, a, b, esp) => {
    for (let k = 0; k + 1 < pts.length; k++) {
      const [x0, y0] = pts[k], [x1, y1] = pts[k + 1], dx = x1 - x0, dy = y1 - y0;
      const t = Math.max(0, Math.min(1, ((a - x0) * dx + (b - y0) * dy) / (dx * dx + dy * dy || 1)));
      if (Math.hypot(a - (x0 + t * dx), b - (y0 + t * dy)) < esp) return true;
    }
    return false;
  };
  // GIROS: todos os scripts deste galeto escrevem o giro na convenção da MÃO DIREITA no sistema do modelo (x + = lado
  // esquerdo do bicho, y para cima, z + = para trás): rx > 0 leva o topo para trás (a ponta de baixo para a frente);
  // ry > 0 leva o +x para a frente (−z); rz > 0 leva o topo para −x. V.R converte para o que o PC.G/PC.C e a animação
  // esperam, com os sinais MEDIDOS no Blockbench (window.V_SG, conferido pela posição das peças no mundo).
  // medido em 03/12 (peças de teste): o PC.C/PC.G com rx > 0 leva a ponta de baixo para TRÁS e com rz > 0 leva a ponta de
  // baixo para −x (os dois contra a mão direita); ry segue a mão direita
  V.SG = window.V_SG || { x: -1, y: 1, z: -1 };
  V.R = (a, b, c) => [V.SG.x * a, V.SG.y * b, V.SG.z * c];
  // Bézier quadrática (cauda): distância do ponto (z, y) à curva e o t do ponto mais perto
  V.bez = (P0, P1, P2, z, y) => {
    let best = 1e9, bt = 0;
    for (let k = 0; k <= 60; k++) {
      const t = k / 60, a = (1 - t) * (1 - t), b = 2 * (1 - t) * t, c = t * t;
      const d = Math.hypot(z - (a * P0[0] + b * P1[0] + c * P2[0]), y - (a * P0[1] + b * P1[1] + c * P2[1]));
      if (d < best) { best = d; bt = t; }
    }
    return [best, bt];
  };
  // A GOLA da ficha desenhada NO MUNDO, como se vê de frente: uma função só para as peças que ela atravessa (frente do
  // pescoço, alto e frente do peito) — crítico 03/12, 3ª passada: quebrada em 3 peças lia prateleira. ±7,5 em cima,
  // 5 penas de 3 tx com a ponta para baixo (ponta = a coluna do meio desce 1 px), em V: a do meio até y 27, acima do
  // medalhão; nas divisas, 1 tx de sombra no fundo de cada pena. (x, y) no mundo → [rampa, tom] | null
  // FILEIRAS DE PENAS com a ponta para baixo, desenhadas no mundo (gola, nuca): cada fileira = [centros das penas,
  // y da ponta de cada uma]; a coluna do meio de cada pena desce até a ponta, as outras param 1 px acima (o pixel de
  // baixo delas é a sombra do fundo entre 2 penas). Centros em x inteiro: numa face de grade inteira a ponta tem 2 px,
  // numa de grade em meio u tem 1 px — sempre simétrico. As fileiras de cima cobrem as de baixo. → null abaixo da
  // fileira mais baixa, senão {fila, meio, fundo (o pixel de baixo, fora do meio)}
  V.fileiras = (x, y, FILAS) => {
    for (let r = FILAS.length - 1; r >= 0; r--) {
      const [cs, ps] = FILAS[r];
      let k = 0;
      for (let i = 1; i < cs.length; i++) {
        const di = Math.abs(x - cs[i]), dk = Math.abs(x - cs[k]);
        if (di < dk - 1e-6 || (Math.abs(di - dk) < 1e-6 && Math.abs(cs[i]) < Math.abs(cs[k]))) k = i;   // empate: a de dentro (simétrico)
      }
      if (Math.abs(x - cs[k]) > 1.75) continue;
      const meio = Math.abs(x - cs[k]) < 0.6, f0 = ps[k] + (meio ? 0 : 1);
      if (y < f0) continue;
      // fundo: o pixel de baixo fora do meio (o vão entre 2 penas); beira: o pixel de baixo de toda a pena (nas
      // fileiras que cobrem outra, a beira inteira escura faz a linha de escamas contínua — só o vão lia pontilhado)
      return { fila: r, meio, fundo: !meio && y < f0 + 1, beira: y < f0 + 1 };
    }
    return null;
  };
  // a GOLA: 2 fileiras — a de baixo com 5 penas em V (a do meio até y 27, acima do medalhão), a de cima desencontrada
  // meia pena. ±8 (a gola ocupa a frente do peito de quina a quina)
  const GOLA = [
    [[-6.5, -3.5, 0, 3.5, 6.5], [29, 28, 27, 28, 29]],
    [[-8, -5, -2, 2, 5, 8], [33, 33, 32, 32, 33, 33]],
  ];
  // MATÉRIA (pintura.md §5, rodada do tronco): tom contínuo v → tom inteiro, com a passagem entre 2 tons feita de
  // TRAÇOS no sentido do material (pano: verticais, de 1–3 px; pena: idem, caindo) e não de pontos soltos. (a, b) são
  // as coordenadas do pixel na face (a = a coluna, b = a altura, em u); comp = comprimento do traço. Abaixo de 25 % e
  // acima de 75 % da passagem, tom cheio: o traço só aparece na faixa de passagem (nada de chuvisco na face inteira)
  const hs = (i, j) => { const q = Math.sin(i * 12.9898 + j * 78.233) * 43758.5453; return q - Math.floor(q); };
  V.mat = (r, v, a, b, comp = 3) => {
    const t = Math.floor(v), f = v - t;
    if (f < 0.25) return [r, t];
    if (f > 0.75) return [r, t + 1];
    const col = Math.floor(a), lin = Math.floor((b + 7 * hs(col, 3.1)) / comp);
    return [r, hs(col, lin) < (f - 0.25) / 0.5 ? t + 1 : t];
  };
  V.gola = (x, y) => {
    if (Math.abs(x) > 8) return null;
    const p = V.fileiras(x, y, GOLA);
    if (!p) return null;
    // V escuro entre as pontas, 2 tons abaixo da pena: o pixel de baixo fora do meio (e, na fileira de cima, a beira
    // inteira, a linha que separa as 2 fileiras). A pena num tom só: a coluna do meio 1 tom mais clara que as dos lados
    // corria de cima a baixo em cada pena — listras claras de 1 px que liam BARBA (crítico 03/12, 5ª passada). Só a
    // ponta (a coluna do meio abaixo das outras) 1 tom mais escura
    if (p.fila ? p.beira : p.fundo) return ["vlavanda", 3];
    if (!p.fila && p.meio && p.beira) return ["vlavanda", 2];
    return ["vlavanda", 1];
  };
  // A JUBA (rodada n1, 04/12: o plano reto de 19 u virou um leque de penas, parte_cabeca). Cada plano é uma fileira de
  // penas de 3 tx com a ponta para BAIXO: cada coluna para `passo[q]` linhas antes do fim (a ponta
  // em V ou inclinada para trás); `encurta` sobe a pena inteira (o zigue-zague da ficha); `corte` esvazia o alto. A raiz (2 linhas, na sombra da fileira de cima ou da
  // aba) 1 tom abaixo, o meio 1 acima, a última linha de cada coluna no fundo (o V escuro entre as pontas). O plano tem
  // 1 face só (a do Blockbench vale pelos 2 lados). Tons inteiros da rampa da cauda (nenhuma cor nova): 2 a folha clara, 3 a massa, 4 o fundo
  // n6 (crítico: de costas nenhuma folha se lia; a lança clara emendada na do pescoço lia COLUNA): a receita da gola da
  // frente — miolo num tom só, beira de 1 tx clara do lado de FORA de cada folha (a do meio, a lança, é a única clara
  // inteira), ponta em V de 3 tx (o pixel de baixo fora do meio no fundo escuro, a ponta do meio 1 tom abaixo) e, com
  // `per` 4, 1 tx de VÃO entre as folhas: escuro só nas 3 linhas de cima das pontas (mais alto leria persiana), vazio
  // abaixo delas; acima, a sombra entre 2 folhas (1 tom abaixo)
  // rodada do 8 (crítico q4: de costas os planos dos lados, 3 penas de 3 tx vistas de lado, liam CABELO ESCORRIDO): 1
  // folha só por plano, toda a largura, a ponta em V no meio embaixo; corpo no vcauda 2, beira de cima 1, a beira de
  // fora 1 tx no 3 (o contorno)
  V.folhaLado = (f, u, v, L, penas, passo, corte, per) => {
    const w = penas.length * per, c = Math.abs(u + 0.5 - w / 2), meia = v < L - 5 ? w / 2 : w / 2 - (v - (L - 6)) * (w / 2) / 5;
    if (v < corte || c > meia) return null;
    // n9 (crítico n9g: com o corpo no tom da lança as cabeças das folhas debaixo da aba viravam uma FAIXA clara de lado
    // a lado, e com a lança descendo um "T", gravata): corpo no 2, só a nervura de 1 tx no meio no 1, contorno de fora
    // no 3, sem linha clara em cima — a lança do meio é a ÚNICA folha clara inteira
    if (c > meia - 1) return ["vcauda", 3];
    if (c < 0.5) return ["vcauda", 1];
    return ["vcauda", 2];
  };
  // rodada do 8, e4 (crítico e3: de costas o meio da nuca lia CARINHA — os 2 vãos escuros soltos debaixo da aba eram
  // olhos, o fundo escuro do pescoço o nariz): no plano de cima o vão é uma linha escura contínua da raiz à ponta, cada
  // folha do lado com a nervura de 1 tx 1 tom acima, a lança do meio inteira 1 tom acima dos lados
  V.folhaCima = (f, u, v, L, penas, passo, corte, per) => {
    const k = Math.floor(u / per), q = u - k * per, n = penas.length;
    const fimDe = (kk, qq) => L - 1 - penas[kk][0] - passo[qq];
    // e4b (zoom da nuca: os 2 tx ESCUROS nas quinas da ponta da lança eram os olhos da carinha e o tx da ponta o
    // nariz): a ponta em V é RECORTADA (a linha do fim fica vazia), só o tx do meio 1 tom abaixo; o vão acaba onde
    // acaba a folha mais curta
    if (q === 3) return k + 1 < n && v < Math.min(fimDe(k, 2), fimDe(k + 1, 0)) ? ["vcauda", 4] : null;
    const pena = penas[k];
    if (!pena) return null;
    const t = pena[1], fim = fimDe(k, q);
    if (v >= fim) return null;
    if (q === 1 && v === fim - 1) return ["vcauda", Math.min(4, t + 1)];
    if (q === 1 && t >= 2) return ["vcauda", t - 1];                 // a nervura
    return ["vcauda", t];
  };
  // t9 (crítico t5/v8, nuca 7,5: "as pétalas de 3 tx leem riscos"; a ficha COSTAS tem pétalas LARGAS): pétala de `per`
  // tx (5–6) em ponta de V (as beiras 2 linhas mais curtas), a linha do fim 1 tom abaixo (o V escuro entre as pétalas),
  // a beira de FORA (lado: −1 = coluna 0, +1 = a última; espelha com esp) com 1 tx claro em vlavanda 3 (#a47c9a, a beira
  // #a3889d da ficha) e a de dentro 1 tom abaixo; a pétala sem lado (a lança do meio) com a nervura 1 tom acima
  V.petala = (f, u, v, L, penas, passo, corte, per, esp) => {
    const k = Math.floor(u / per), q = u - k * per, pena = penas[k];
    if (!pena || v < corte) return null;
    const [enc, tom, lado] = pena, c = (per - 1) / 2, d = Math.abs(q - c);
    const fim = L - 1 - enc - Math.round(d * 2 / c);
    if (v > fim) return null;
    // t10b (crítico t10: o vroxo 4 da raiz à ponta fez 2 manchas pretas debaixo da aba e riscos nas cunhas): volta à w4
    // — beira de fora clara (vlavanda 3), a de dentro e a linha do fim 1 tom abaixo, a lança com a nervura 1 tom acima
    const claro = lado === undefined ? -1 : (lado < 0) !== !!esp ? 0 : per - 1;
    if (q === claro) return ["vlavanda", 3];
    if (v === fim || (claro >= 0 && q === per - 1 - claro)) return ["vcauda", Math.min(4, tom + 1)];
    if (claro < 0 && q === c && tom >= 2) return ["vcauda", tom - 1];
    return ["vcauda", tom];
  };
  // t10b (crítico t10, ficha COSTAS medida na coluna do meio: debaixo da aba, a y 32,5 u, pétala clara ~2,4 u (luz
  // 100–116) / vão escuro ~2 u (luz 20–40) / pétala…; os corpos claros EM CIMA, contínuos debaixo da aba, e os vãos
  // escuros SOBEM das pontas): o plano de cima em 5 pétalas de 3 tx (centros x −6, −3, 0, 3, 6). penas[k] = [fim, tom]:
  // a linha da ponta e o tom do corpo. Nas de lado o vão escuro (vroxo 4) abre na emenda do lado de DENTRO 1 linha antes
  // da ponta (1 tx) e na ponta ocupa os 2 lados (2 tx, só onde há vizinha); a ponta 1 tx no meio, 1 tom abaixo; a beira
  // de FORA clara (vlavanda 3, a #a3889d da ficha) só no alto, até 2 linhas antes da ponta
  V.petalaCima = (f, u, v, L, penas, passo, corte, per) => {
    const n = penas.length, meio = (n - 1) / 2, k = Math.floor(u / per), q = u - k * per;
    if (!penas[k]) return null;
    const [fim, tom] = penas[k];
    if (v > fim) return null;
    // k2 (1ª tentativa, ponta da lança 2 linhas abaixo e vão em vroxo 4): os vãos ficavam ILHAS quase pretas sobre o
    // alto claro da cauda, 2 de cada lado da lança = 2 pares de OLHOS. Agora as 5 do mesmo comprimento; a linha da
    // ponta quase toda no escuro (vão de 2 tx entre pontas de 1 tx) — uma SERRA escura contínua, não manchas soltas —
    // em vroxo 3 (mais suave); a do meio com a nervura clara no lugar da beira
    const fora = k === meio ? -1 : k < meio ? 0 : per - 1, dentro = fora < 0 ? -1 : per - 1 - fora;
    // s2 (crítico s1, maquete H): a coluna do meio nas 2 últimas linhas no claro (vlavanda 3) — 5 pontas claras sobre a
    // sela escura da cauda; com a ponta no tom do corpo, a da p2 e a da p4 (atrás do alto da F1) sumiam
    if (q === 1 && v >= fim - 1) return ["vlavanda", 3];
    if (v === fim) {
      const viz = q === 0 ? k - 1 : k + 1;
      return viz >= 0 && viz < n ? ["vroxo", 3] : null;
    }
    if (v === fim - 1 && q === dentro) return ["vroxo", 3];
    if (v <= fim - 2 && (q === fora || (fora < 0 && q === 1))) return ["vlavanda", 3];
    return ["vcauda", tom];
  };
  V.jubaPena = (f, u, v, L, penas, passo, corte, per) => {
    const k = Math.floor(u / per), q = u - k * per, n = penas.length;
    if (v < corte) return null;
    const fimDe = (kk, qq) => L - 1 - penas[kk][0] - passo[qq];
    if (q === 3) {
      if (k + 1 >= n) return null;
      const fimV = Math.min(fimDe(k, 2), fimDe(k + 1, 0));
      if (v > fimV) return null;
      if (v >= fimV - 2) return ["vcauda", 4];
      return ["vcauda", Math.min(4, Math.max(penas[k][1], penas[k + 1][1]) + 1)];
    }
    const pena = penas[k];
    if (!pena) return null;
    const t = pena[1], fim = fimDe(k, q);
    if (v > fim) return null;
    if (v === fim) return q === 1 ? ["vcauda", Math.min(4, t + 1)] : ["vcauda", 4];
    if (v === corte) return ["vcauda", Math.min(4, t + 1)];
    const fora = 2 * k < n - 1 ? 0 : 2 * k > n - 1 ? 2 : -1;
    if (q === fora) return ["vcauda", Math.max(0, t - 1)];
    return ["vcauda", t];
  };
  // a face de trás do pescoço (x −5…5, y 27…36): o miolo da juba entre as penas da cauda — 2 folhas de 3 tx com a beira
  // clara de fora e o fundo escuro no meio (n6: a lança pintada aqui emendava na de cima e lia coluna). Linha 0 = y 35
  // e4 (crítico e3: a coluna escura do meio com as 2 manchas claras ao lado lia CARINHA): 2 folhas de 5 tx
  // DESENCONTRADAS das de cima (a ponta da lança cai na emenda do meio, como telha), nervura de 1 tx 1 tom acima, beira
  // 1 tom abaixo, ponta em V e o fundo escuro só abaixo das pontas
  // e4b: as 2 folhas desencontradas faziam a emenda escura do meio (o queixo) e as nervuras claras (as bochechas).
  // Agora 1 pena LARGA no meio (4 tx, x −2…2) debaixo da lança, 1 tom ABAIXO dela (a lança clara por cima da pena
  // escura: 2 camadas, não coluna), o vão escuro contínuo dos 2 lados e a ponta em V; as dos lados quase só atrás da cauda
  // n9 (crítico n9e: o "4444" era a massa escura do capuz): as 3 lanças da cabeça descendo — a do meio 4 tx no 2 com a
  // nervura de 2 tx no 1 (no 1 inteira emendava na lança de cima e lia COLUNA, como na n6: assim fica a 2ª camada; a
  // grade inteira do pescoço não centra 3 tx; o plano de cima cobre a emenda), as dos lados 2 tx no 2, vãos de 1 tx
  // contínuos; as dos lados acabam em ponta inclinada (a beira de fora 1 linha antes), a do meio em V recortado de 2 tx,
  // e o fundo escuro só abaixo das pontas — nenhum tx escuro solto, nada em par na altura dos olhos. n9h (crítico: as
  // lanças dos lados no 2, com a luz de cima, faziam 2 retalhos claros em par encostados na lança — os "ombros" de um T):
  // as 2 colunas inteiras no 3 (com a de dentro no 2 o retalho ficava: a luz de cima clareia o alto da face), vão no 4
  const NUCA = [
    "3342112433",
    "3342112433",
    "3342112433",
    "3342112433",
    "3342112433",
    "4342112434",
    "4444224444",
    "4444444444",
    "4444444444",
  ];
  V.nucaCostas = (x, y) => {
    const ch = (NUCA[Math.floor(36 - y)] || "")[Math.floor(x + 5)];
    return ["vcauda", ch ? +ch : 4];
  };
  return "tinta ok";
};
