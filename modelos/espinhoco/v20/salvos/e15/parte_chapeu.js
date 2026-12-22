// Cocórvolt #006 v20 — CHAPÉU cônico de palha (traço A nº 1) e os 2 TALISMÃS.
// Como o Shiinotic do Cobblemon faz a encosta do chapéu (planos inclinados à volta), aqui o cone é um octógono de 8
// painéis de 1 u, cada um inclinado 60° da vertical (encosta de 30°, rodada h; era 55°) e recortado em triângulo. A face de fora leva a
// palha, o topo escuro, o raio e a ponta de palha; a de dentro é a sombra marrom; a beira de baixo (1 tx) é a borda
// azul que brilha, só na metade da frente da aba (como a ficha). Ø 31 u (entre faces) a 33,6 u (entre quinas).
window.PARTE_chapeu = function () {
  const { G } = PC, { C } = V;
  // base (crítico 03/12, 2ª passada: +2 u — de perfil a aba cobria o olho), centro em z (a cabeça veio 2 u para a
  // frente), apótema, geratriz, meia largura
  // RODADA h (04/12, auditoria depois do "Continue fazendo"): a encosta da ficha é de ~30° (FRENTE: a aba em |x| 16 em
  // y 40 e a ponta em y 49 — 9 u de subida; PERFIL: ~9,5 u do meio da aba à ponta). Com os painéis a 55° (encosta de
  // 35°) o cone subia 13 u acima do meio da aba e o galeto ficava com 55,7 u (alvo 52): agora 60° (encosta de 30°),
  // ápice a 17,9 u da base na geratriz, painéis cortados a 16
  const B = 43.5, CZ = 3.5, A = 15.5, ANG = 60, L = A / Math.sin(ANG * Math.PI / 180), MEIA = 6.5, CORTE = 16;
  // perfil da ficha: a aba sobe na frente (y 46) e desce atrás (y 39) = 15° para trás. O chapéu fica com 17,5° e a
  // cabeça olha 2,5° para baixo no idle: 15° na foto (medido no mundo)
  G("chapeu", "cabeca", [0, B, CZ], V.R(17.5, 0, 0));
  const W10 = 2 * MEIA * (1 - 10 / L);                           // largura do painel na altura do raio (s 10)
  for (let k = 0; k < 8; k++) {
    const phi = k * Math.PI / 4, P = [Math.sin(phi) * A, B, CZ - Math.cos(phi) * A];
    const de = [P[0] - MEIA, B, P[2]];
    // metade da frente da aba (borda azul): painéis 7, 0, 1 inteiros e a metade da frente dos painéis 6 e 2
    const azul = (t) => k === 7 || k === 0 || k === 1 || (k === 2 && t < 0) || (k === 6 && t > 0);
    // RODADA t (04/12, dono: "faça o necessário para a nota subir"): os 8 painéis de 1 u eram 8 "caixas de massa" na
    // cabeça (13 × 18 × 1 = 234 u³, mais de 1/4 da cabeça: a régua contava 9 contra 1–8 no Cobblemon, e era isso que
    // segurava o rosto em 7,5 — a barbela nem entrava na conta). O Cobblemon faz a aba de chapéu em PLANOS (Shiinotic:
    // 8 planos em volta da copa). Aqui cada painel virou 2 planos na mesma geometria da placa: a face de FORA (palha,
    // escuro, raio) e a de DENTRO (a sombra da aba), 0,4 u abaixo (a 1 u o vão entre as 2 lia aba dupla, t1; 0,25 na t2–t6). O GeckoLib desenha os 2 lados de um plano com a luz da
    // face pintada: a de dentro é o mesmo plano girado 180° em volta do próprio eixo (V.R(−60, −45k + 180)), para a
    // face olhar para baixo e pegar a sombra no jogo (o olho do jogador fica abaixo da aba). A borda azul, que era a
    // espessura de 1 u, passa para a última linha das 2 faces (de frente e de baixo continua a beira que brilha).
    const borda = (t) => (azul(t) ? ["vluz", 3] : ["vescuro", 1]);
    C("chapeu", de, [13, Math.ceil(L), 0], (f, x, y) => {
      const t = Math.round(x - P[0]), j = Math.floor(y - B), s = y - B, fr = 1 - s / L;   // t: coluna inteira (0 no meio)
      // a beira do recorte passa 0,5 u por baixo do vizinho (sem fresta preta na emenda); a ponta dos painéis sai (no
      // ápice os 8 se amassavam e deixavam 2 furos que liam olhinhos — crítico 03/12, 3ª passada): a tampa fecha
      // (cortados a 17: a 17,5 as pontas saíam pelos lados da tampa e liam um X em cima — crítico 03/12, 4ª passada)
      if (Math.abs(x - P[0]) > MEIA * fr + 0.85 || s > CORTE) return null;
      // a beira: a palha vai até a ponta (ficha COSTAS); o azul fica POR BAIXO, nas 2 primeiras linhas do plano de dentro
      // (crítico t5: com o azul e o contorno escuro na face de fora, de costas lia moldura escura e "placa azul" em cima
      // da palha)
      // t8 (crítico na v5): com o azul só por baixo, de frente no jogo a beira tinha 40 % dos pixels azuis da c4 (1 px no
      // meio e 2 placas nas quinas). A face de fora volta ao azul SÓ no painel da frente (k 0), linhas 0–2, dentro da
      // emenda. Medido (A/B de 7 variantes): os painéis 1 e 7 são planos e ficam de raspão À VISTA do 3/4 de costas
      // (normal·câmera +7,5 no 34costas, +13 no jogo_costas): qualquer azul neles aparece de costas (34costas 311–940 px,
      // a ficha COSTAS tem 0). Só o k 0 com 3 linhas: jogo 267 e jogo_d 277 px azuis (c4: 258/225), costas 0. É o
      // brilho dos olhos, mais forte no meio, como a ficha FRENTE (o azul mais vivo fica sob os olhos).
      if (k === 0 && j <= 2 && Math.abs(x - P[0]) <= MEIA * fr) return ["vluz", 3];
      if (j < 1) return ["vpalha", 3];
      // ponta DOURADA no ápice (ficha FRENTE, PERFIL e COSTAS: #f6c769, o ouro da palha da aba): as 2 linhas de cima,
      // com a tampa formam um bico dourado (só a tampa lia um tijolo solto em cima do cone escuro)
      if (j >= 15) return ["vouro", j >= 16 ? 0.6 : 1.2];
      // topo escuro de j 6 a 15 com o RAIO: 6 zigues na volta (2–3 por vista, como a ficha), faixa de 3 tx, pontas
      // agudas e degraus regulares de 1 px por coluna — pixel a pixel pela posição em volta do cone (contínuo nas emendas)
      // filete dourado entre o topo escuro e a palha (ficha FRENTE e quadro CHAPÉU; rodada dos acessórios, 04/12)
      // RODADA DO 9 (04/12, auditoria minha ficha × modelo): medido na ficha COSTAS (coluna do meio, do ápice à beira):
      // ponta 3 %, escuro 23 %, RAIO 33 %, escuro 8 %, palha 28 % — o escuro com o raio toma ~72 % da encosta. Aqui a
      // palha tinha 9 de 19 tx (47 %: de cima, que é onde a área está, lia chapéu de palha claro com coroa escura) e o
      // raio era uma renda de 6 zigues de 3 tx (de cima lia coroa/renda). Agora palha j 0–3, filete j 4, escuro j 5–14
      // crítico (h9b): o zigue-zague de 4 dentes quebrava em manchas no 3/4 ("pele de onça") e de costas lia coroa; na
      // ficha é UMA faixa contínua e grossa. Raio em DENTE DE SERRA com o MESMO desenho nos 8 painéis: em cada um a
      // faixa sobe em diagonal 4 tx na largura que o painel tem naquela linha e cai a prumo na emenda (o degrau do ⚡);
      // com painéis iguais ela fecha sozinha. 4 tx: 3 no ouro 1 e o de baixo no ouro escuro. O filete dourado (j 4)
      // virou o tom escuro da palha: só o raio é dourado na ficha (com ele eram 2 aros)
      const a = fr > 0.02 ? (x - P[0]) / fr : 0, ak = Math.round(a / 3.25) * 3.25;
      const tira = Math.abs(ak) < MEIA && t === Math.round(ak * fr);   // a tira radial (convergindo para o ápice)
      if (j === 4) return ["vpalha", 3];
      // n9 (minha auditoria do 3/4 e das costas): com a subida de 4 = a altura da faixa, cada painel só tocava o vizinho
      // num canto e a faixa virava cacos ("lascas" de cima e de costas). Agora o dente vale 2 painéis e é PERIÓDICO (a
      // faixa sai e chega na emenda na mesma altura): sobe 4 tx devagar em 3/4 do dente e cai 4 tx em diagonal ÍNGREME
      // no último 1/4, dentro do painel (o degrau do ⚡ fica à vista, não escondido sob o vizinho) — 4 dentes na volta,
      // 2 por vista, como a ficha; a queda (≈1,2 tx por coluna) com a faixa de 4 nunca descola
      if (j >= 5) {
        const u = Math.min(0.999, Math.max(0, (x - P[0]) / (2 * MEIA * fr) + 0.5)), p = ((k + u) % 2) / 2;
        const b = Math.round(p < 0.75 ? 6 + 4 * p / 0.75 : 6 + 4 * (1 - p) / 0.25);
        if (j >= b && j <= b + 3) return ["vouro", j === b ? 3 : 1];
        return ["vchapeu", tira ? 3 : 2];
      }
      // palha: SÓ tiras radiais retas (1 px por linha, convergindo para o ápice), sem degrau de tom na altura
      if (j < 1) return ["vpalha", 3];
      return ["vpalha", tira ? 3 : 1];                                // 2 tons, sem a matéria (lia tábuas de 3–4 tons)
    // painel da frente (k 0) inclinado com o topo para dentro (+z); os outros, o mesmo painel virado em volta (ry = −φ)
    }, { nome: "chapeu_" + k, rot: V.R(ANG, -k * 45, 0), pivo: P, semMateria: true });
    C("chapeu", [P[0] - MEIA, B, P[2] - 0.4], [13, Math.ceil(L), 0], (f, x0, y) => {
      const x = 2 * P[0] - x0;                                       // o giro de 180° espelha a coluna
      const t = Math.round(x - P[0]), j = Math.floor(y - B), s = y - B, fr = 1 - s / L;
      // t7 (medido por raio): num cone convexo a aba que passa da emenda fica POR CIMA do vizinho (cada face é plano de
      // apoio), e a de dentro passa por cima dele quando 0,37 × (quanto passou) > a distância entre os 2 planos. A escada de
      // texels faz a de dentro passar até 1,2 u: com 0,25 u de distância ela aparecia como lasca escura nas emendas; a
      // 0,3 u da emenda ela não fechava a escada e de baixo, pela fresta, apareciam pontinhos dourados do raio (de frente).
      // A/B de 4 pares (0,1–0,4 × 0,3–0,6): 0,4 u e 0,6 u = sem pontinhos de baixo, menos lascas em cima e a beira azul de
      // frente mais cheia; o custo é um contorno fino escuro na beira vista de cima (a espessura da aba)
      if (Math.abs(x - P[0]) > MEIA * fr + 0.6 || s > CORTE - 1) return null;
      if (j <= 1) return borda(t);                                   // a beira azul (frente) / escura (atrás), por baixo
      // por dentro (a aba vista de baixo): o roxo-marrom da arte grande com as tiras da palha, não preto chapado
      const a = fr > 0.02 ? (x - P[0]) / fr : 0, ak = Math.round(a / 3.25) * 3.25;
      return ["vaba", Math.abs(ak) < MEIA && t === Math.round(ak * fr) ? 2.4 : j < 2 ? 1 : 1.6];
    }, { nome: "chapeu_" + k + "_baixo", rot: V.R(-ANG, -k * 45 + 180, 0), pivo: P, semMateria: true });
  }
  // a ponta dourada do ápice: tampa 3 × 1 × 3 que fecha a ponta dos 8 painéis (cortados a 17 u da geratriz: a face de
  // fora termina em y B + 9,75, raio 1,57; de dentro, 1,0 — a tampa de meia largura 1,5 cobre o furo)
  C("chapeu", [-1.5, B + CORTE * Math.cos(ANG * Math.PI / 180) - 0.25, CZ - 1.5], [3, 1, 3], (f) => ["vouro", f === "up" ? 0.6 : 1.4], { nome: "chapeu_ponta" });
  // talismãs: cordão dourado + placa amarela virada 30° para fora (de perfil mostra a face, não uma vareta), com o ⚡
  // escuro pixel a pixel. Crítico 03/12: na 3ª passada o degrau "####" atravessava a placa (Z ou cruz); na 4ª, o de
  // 4 × 8 encostava nas 2 beiras e lia cruz. A/B no tamanho de jogo (revisao/t_A_*, t_B_*): A 4 × 8 em Z sem linha de
  // beira a beira; B 5 × 9 com 1 tx de MARGEM dourada em volta — escolhido: é a placa da ficha (o raio no meio, a borda
  // amarela à volta) e lê ϟ de frente e no jogo. O ⚡: cunha em cima à direita (1 → 3 px), volta para a direita na
  // dobra, cauda fina até embaixo à esquerda. 5 tx de largura: a ficha tem 2,5 u, mas um ⚡ com margem pede 5.
  // Crítico 03/12, 5ª passada: a cunha de baixo de 1 px com um ponto solto lia "?" de costas — agora 2 px na raiz
  // (miolo 3 × 7: ..X / .XX / XX. / XXX / .XX / .X. / X..)
  // RODADA t (04/12): o raio do ⚡ é CASTANHO na ficha (quadro TALISMÃS, 108, 70, 64), não quase preto. A t5 baixou a
  // placa para 5 × 8 e o raio em 6 linhas perdeu o degrau do ϟ (crítico: "lê folha"); voltou o desenho da c4. A cor do
  // raio saiu de um A/B no tamanho de jogo (V.TALISMA_COR)
  // tl1 (crítico as4: no 3/4 a placa a 30° comprimia o raio e ele lia "S"): o alto com 2 px encostado na beira de dentro,
  // a diagonal mais longa até a ponta fina embaixo e o dente do meio encostando só na mesma beira (encostar nas 2 lia
  // cruz, c4). A/B (om1A_ × tl1P1_ × tl1P2_, de frente, 3/4 e jogo): este (P2) lê ϟ; o de antes e o P1 liam "S"/"5"
  const PL = [
    "ooooo",
    "...##",
    "..##.",
    ".##..",
    ".####",
    "..##.",
    "..#..",
    ".#...",
    ".....",
  ];
  // 2 u para TRÁS da cabeça (crítico 03/12, 6ª passada): de perfil a placa ficava na frente do olho e do lado da cara
  // (na ficha PERFIL o olho e a bochecha estão livres; o cordão desce atrás do olho)
  const TZ = CZ + 2;
  const PW = PL[0].length, PH = PL.length;
  for (const s of [1, -1]) {
    const nome = s > 0 ? "talisma_e" : "talisma_d", cx = s * 12;
    G(nome, "chapeu", [cx, B, TZ]);
    // cordão com 2 CONTAS (ficha, quadro TALISMÃS): conta clara, elo escuro, conta clara (rodada dos acessórios, 04/12)
    C(nome, [cx - 0.5, B - 3, TZ - 0.5], [1, 3, 1], (f, x, y) => (f === "up" || f === "down" ? ["vouro", 2]
      : ["vouro", Math.floor(y - (B - 3)) === 1 ? 3.4 : 0.8]), { nome: nome + "_cordao" });
    const m = V.mapa(PL, cx - PW / 2, B - 3);
    C(nome, [cx - PW / 2, B - 3 - PH, TZ - 0.5], [PW, PH, 1], (f, x, y) => {
      // ouro VIVO (ficha #f7c033): o tom saturado na face; o claro nas beiras de lado, que a luz do jogo escurece mais
      // (o tom claro e pálido de antes saía cáqui, "papelão")
      if (f !== "north" && f !== "south") return ["vouro", 0];
      const ch = m(f === "south" ? 2 * cx - x : x, y);              // de costas, o mesmo raio (não espelhado)
      return ch === "#" ? (window.TALISMA_COR || V.TALISMA_COR) : ch === "o" ? ["vouro", 2] : ["vouro", 1];
    }, { nome: nome + "_placa", rot: V.R(0, -s * 30, 0), pivo: [cx, B - 7, TZ] });
  }
  V.DESCER("chapeu", V.DESCE_CABECA);                                    // junto com a cabeça (rodada h, parte_tinta)
  return "chapeu ok";
};
