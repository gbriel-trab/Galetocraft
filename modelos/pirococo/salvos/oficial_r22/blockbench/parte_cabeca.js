// Pirococó #001 v10 — CABEÇA, CRISTA e JUBA (esboço, 20/11/2026).
// Cabeça de AVE, não capacete: crânio creme 6 × 7 × 7 (mais fundo que largo), bico de rapina em 2 peças (a ponta
// girada para baixo, o "bico C" que o dono escolheu em 19/11), barbela vermelha em volume, sobrancelhas de prata
// em V fechando sobre o bico. O elmo é só uma calota (3 de altura) com o losango roxo descendo na testa; os chifres
// de ouro em crescente (2 peças) saem dos lados do elmo. Crista de chamas: massa + 2 planos cruzados. Juba ameixa:
// massa na nuca + 2 mechas de lado + 1 plano de costas + 1 de perfil (as pontas viram para fora, como na ficha).
// O que a v8/v9 (outro chat) errou e não repetir: crânio cúbico dentro de um elmo-caixa, sem pescoço = "samurai".
window.PARTE_cabeca = () => {
  const { G, C, X, tom, frente } = PC;
  const L = (r, t = 2) => (f) => tom(r, f === "up" ? t - 1 : f === "down" ? t + 1 : t);
  const col = (f, i, w) => Math.floor((1 - frente(f, i, w)) * w);     // 0 = coluna da frente, nas faces de lado
  const mapa = (linhas, cores) => (i, j) => { const ch = linhas[j] && linhas[j][i]; return ch && cores[ch] ? tom(...cores[ch]) : null; };
  const CORES = { c: ["cre", 1], C: ["cre", 2], y: ["olho", 1], p: ["olho", 3], k: ["olho", 4], o: ["olho", 2],
                  r: ["roxo", 2], g: ["ouro", 2], G: ["ouro", 1] };

  // CAPACETE (r13, lido em detalhe na ficha): não é um chapéu, são 3 peças —
  //   1. a PLACA ROXA em losango na testa (ponta de baixo entre os olhos, ponta de cima deitada sobre o alto da
  //      cabeça, de onde sai a crista): luz na faceta de cima, sombra embaixo, borda escura;
  //   2. o ARO DE PRATA em volta da cabeça na altura da sobrancelha (de frente vira a sobrancelha brava em V com as 2
  //      barras; de costas é o anel liso da ficha), com a calota roxa por cima, atrás da placa;
  //   3. as peças de OURO dos lados: guarda da bochecha subindo em crescente até o chifre, com FORRO DE PRATA por
  //      dentro na metade de baixo.
  // A caixa roxa 8 × 3 × 8 com cúpula (r6–r12) lia "boné".
  const aro = (f, i, j, w, h) => {
    if (f === "up") return tom("prata", 1);
    if (f === "down") return tom("prata", 3);
    if (f === "south") return tom("prata", j === 0 ? 1 : 3);
    if (f === "north") return tom("prata", j === 0 ? 0 : 2);            // r19: brilho em cima, sombra embaixo (metal)
    return tom("prata", j === 0 ? 0 : 2);                                // lados: brilho em cima
  };
  // r20 (ficha de lado e 3/4: o ALTO do elmo é a cúpula ROXA, a prata é só o aro embaixo; a r19b com prata dos lados
  // deixou o topo cinza): calota 7 × 2 × 7 toda roxa, luz no meio do topo e as colunas de fora 1 tom abaixo (redonda)
  const calota = (f, i, j, w, h) => {
    if (f === "up") return tom("roxo", (i === 0 || i === w - 1) ? 2 : (Math.abs(i + 0.5 - w / 2) < 1 && j < h - 2) ? 0 : 1);
    if (f === "down") return tom("prata", 3);
    if (f === "north") return tom("roxo", j === 0 ? 1 : 2);
    if (f === "south") return tom("roxo", j === 0 ? 2 : 3);
    return tom("roxo", j === 0 ? 1 : 2);
  };
  // losango: a face da frente (5 × 5, girada 45°) em roxo claro liso; as bordas (as faces de lado, de 2) ficam
  // escuras e dão o contorno
  const placa = (f, i, j, w, h) => {
    // roxo liso com 1 ponto de brilho num canto (o degradê em 2 tons, girado 45°, virava um degrau serrilhado)
    if (f === "north") return tom("roxo", i === 0 && j === 0 ? 0 : 1);
    if (f === "south") return tom("roxo", 3);
    return tom("roxo", 3);
  };
  const sobrancelha = (f) => f === "down" ? tom("olho", 4) : f === "north" ? tom("prata", 0) : tom("prata", f === "up" ? 1 : 2);
  // bico de ouro: luz em cima, a linha da boca (1 tom abaixo) na base das faces de lado; a ponta escurece
  // bico de RAPINA (r14): base 3 × 2 × 3 com a linha da boca embaixo dos lados; gancho 2 × 2 × 2 girado 40° com a
  // PONTA ESCURA (na ficha o gancho é cinza-escuro); o toquinho 2 × 2 de antes lia "bico de galinha"
  const bico = (f, i, j, w, h) => f === "up" ? tom("ouro", 1) : f === "down" ? tom("ouro", 4) : f === "north" ? tom("ouro", 2) : tom("ouro", j === h - 1 ? 4 : 2);
  // a ponta escura fica só embaixo e no fim dos lados (de frente, escura, ela lia "boca aberta")
  const bicoPonta = (f, i, j, w, h) => {
    if (f === "north") return tom("ouro", j === h - 1 ? 3 : 2);   // de frente, todo ouro (a linha escura sobre a barbela lia "boca")
    if (f === "up") return tom("ouro", 1);
    if (f === "down") return tom("marrom", 3);
    if (f === "east" || f === "west") return (PC.frente(f, i, w) > 0.5 && j === h - 1) ? tom("marrom", 1) : tom("ouro", j === h - 1 ? 3 : 2);
    return tom("ouro", 3);
  };
  const barbela = (f, i, j, w, h) => {
    if (f === "up") return tom("verm", 2);
    if (f === "down") return tom("verm", 4);
    if (f === "north") return j === 0 ? tom("verm", 3) : j === h - 1 ? tom("verm", 3) : tom("verm", i === 0 ? 1 : 2);
    return tom("verm", j === 0 ? 3 : 2);
  };
  // chifre de ouro: frente iluminada, lado de dentro na sombra, ponta clara
  const chifre = (s, base) => (f, i, j, w, h) => {
    // r19b (revisor): a ponta AFINA para 1 nas 2 linhas de cima (some a coluna de fora), com 1 pixel de luz
    if (!base) {
      const foraP = (s < 0 && f === "east") || (s > 0 && f === "west");
      if (f === "up") return (s < 0 ? i === 0 : i === w - 1) ? null : tom("ouro", 0);
      if (foraP && j < 2) return null;
      if ((f === "north" || f === "south") && j < 2) {
        const u = (f === "north") === (s < 0) ? i : w - 1 - i;            // 0 = borda de fora
        if (u === 0) return null;
        return tom("ouro", j === 0 ? 0 : 1);
      }
    }
    if (f === "up") return tom("ouro", 0);
    if (f === "down") return tom("ouro", 3);
    const foraF = (s < 0 && f === "east") || (s > 0 && f === "west");
    const dentroF = (s < 0 && f === "west") || (s > 0 && f === "east");
    if (base && dentroF) return tom("prata", j < 2 ? 1 : 2);              // r13: forro de prata por dentro (ficha)
    if (base && f === "north" && j >= h - 2) return tom("ouro", 2);       // a guarda da bochecha 1 tom abaixo
    if (f === "north" || f === "south") {                                  // r19: foice sombreada — fora clara, dentro laranja
      const u = (f === "north") === (s < 0) ? i : w - 1 - i;            // 0 = borda de fora
      return u === 0 ? tom("ouro", 0) : u === w - 1 ? tom("cobre", 2) : tom("ouro", f === "north" ? 1 : 2);
    }
    return tom("ouro", foraF ? 1 : 3);
  };
  // r22: KIT das opções de chifre e crista (window.KIT = { chifre, crista }). O DONO ESCOLHEU A OPÇÃO 3 · MISTO em
  // 20/11 ("Opção 3 (misto)"): chifre DESENHADO em 2 planos cruzados + crista em 3 CHAMAS MACIÇAS. É o padrão; os
  // outros ramos ficam só como registro (window.KIT = {} reconstrói a r21)
  const KIT = window.KIT || { chifre: "planos", crista: "blocos" };
  // chifre desenhado (opção "recorte"): máscaras da ficha; cada linha: borda de DENTRO laranja, de FORA clara
  const CHIFRE_F = [   // 7 × 11, coluna 0 = lado de DENTRO (junto da cabeça), linha 0 = ponta
    ".x.....",
    ".xx....",
    "..xx...",
    "...xx..",
    "...xxx.",
    "....xxx",
    "....xxx",
    "...xxxx",
    "..xxxx.",
    ".xxxx..",
    ".xxx...",
  ];
  const CHIFRE_L = [   // 8 × 11, coluna 0 = FRENTE
    "....x...",
    "....xx..",
    ".....xx.",
    ".....xx.",
    "......xx",
    "......xx",
    ".....xxx",
    "....xxx.",
    "...xxx..",
    "..xxx...",
    "..xx....",
  ];
  const tomMasc = (m, c, j) => {
    const lin = m[j]; if (!lin || lin[c] !== "x") return null;
    const a = lin.indexOf("x"), b = lin.lastIndexOf("x");
    return { a, b };
  };
  const chifreFrente = (s) => (f, i, j, w) => {
    const c = (f === "north") === (s < 0) ? w - 1 - i : i;              // 0 = dentro
    const t = tomMasc(CHIFRE_F, c, j); if (!t) return null;
    if (j < 2) return tom("ouro", 0);
    if (j === CHIFRE_F.length - 1) return tom("ouro", 2);
    return c === t.a ? tom("cobre", 2) : c === t.b ? tom("ouro", 0) : tom("ouro", 1);
  };
  const chifreLado = (f, i, j, w) => {
    const c = col(f, i, w);                                               // 0 = frente
    const t = tomMasc(CHIFRE_L, c, j); if (!t) return null;
    if (j < 2) return tom("ouro", 0);
    return c === t.a ? tom("ouro", 0) : c === t.b ? tom("cobre", 2) : tom("ouro", 1);
  };
  // chama em bloco (opção "blocos" da crista): 2 × h × 3, a ponta afina para trás (fica só a coluna de trás em
  // cima), ponta clara
  const chamaBloco = (f, i, j, w, h) => {
    const t = j <= 2 ? 0 : j >= h - 2 ? 2 : 1;
    if (f === "up") return null;
    if (f === "down") return tom("verm", 3);
    if (f === "east" || f === "west") {
      const c = col(f, i, w);                                             // 0 = frente
      if (j === 0 && c < w - 1) return null;
      if (j === 1 && c < w - 2) return null;
      return tom("verm", c === 0 ? t : Math.min(t + 1, 3));
    }
    if (f === "north") { if (j < 2) return null; if (j === 2 && i === 0) return null; return tom("verm", t); }
    if (j === 0 && i === 0) return null;                                   // costas: ponta de 1 px
    return tom("verm", Math.min(t + 1, 3));
  };
  // planos recortados (Des): chamas e mechas com a "lingua" da lib — 4 tons da raiz à ponta, borda escura de um lado
  // e veio claro no meio
  const des = (w, h, linguas, rampa, tons = [3, 2, 1, 1], o = { brilho: true }) => {
    const d = new PC.Des(w, h);
    for (const [raiz, ponta, larg, ctrl] of linguas) d.lingua(raiz, ponta, larg, { rampa, tons, ctrl, ...o });
    return d.pintor();
  };

  // mapas desenhados à mão (r11): cada caractere é um tom da rampa; "." fica transparente
  const desenho = (linhas, rampa, cores) => {
    const d = new PC.Des(linhas[0].length, linhas.length);
    linhas.forEach((l, j) => [...l].forEach((ch, i) => { if (cores[ch] !== undefined) d.set(i, j, tom(rampa, cores[ch])); }));
    return d;
  };
  const AM = { a: 0, b: 1, c: 2, d: 3 };
  // r19 (revisor: "parede de listras verticais, caixa atrás da cabeça"): LISO em 2 tons, mechas largas de 4 com 1 linha
  // entre elas e o brilho só nas 3 linhas de cima
  // (r19b: os cantos de cima recortados — a quina de 1 px some e o alto da juba fica redondo, sem cara de caixa)
  const nuca = (f, i, j, w, h) => {
    if (f === "up") return (i === 0 || i === w - 1) ? null : tom("ameixa", 1);
    if (f === "east" || f === "west") { if (j === 0) return null; if (j >= h - 3 && j < h - 1 && Math.floor((1 - frente(f, i, w)) * w) >= w - 2) return null; }
    else if (f !== "down" && j === 0 && (i === 0 || i === w - 1)) return null;
    // r19b (revisor: "bloco redondo e liso"): entalhe 2 × 2 nos cantos de baixo de trás, logo acima da última linha —
    // a última linha sai como PONTA para fora, a silhueta vira onda
    if (f === "south" && j >= h - 3 && j < h - 1 && (i < 2 || i >= w - 2)) return null;
    if (f === "down") return tom("ameixa", 3);
    if (j === 0) return tom("ameixa", 2);                                // sombra do elmo
    if (i % 4 === 3 && j > 1) return tom("ameixa", 2);
    return tom("ameixa", (j < 4 && i % 4 === 0) ? 0 : j >= h - 2 ? 2 : 1);
  };

  // ===================== CABEÇA r17 — nas proporções do COBBLEMON =====================
  // Dono, 20/11, depois de reprovar 3 opções de rosto: "capriche, analise bem, veja a modelagem cobblemon, compare
  // com eles e monte um resultado perfeito". Estudo em ../estudo/cabecas_cobblemon.py (cabeças do Blaziken,
  // Combusken, Decidueye, Braviary, Talonflame, Staraptor e Quaquaval no tamanho do jogo, ao lado das nossas):
  //   1. no Cobblemon a cabeça é UMA caixa grande e o rosto ocupa a frente inteira dela: 5 a 7 pixels do Minecraft de
  //      altura (Combusken 5,6 · Talonflame 4,8 · Decidueye 7,2; Cocórrego 9). O rosto reprovado tinha 8 × 4 unidades
  //      = 5 × 2,5 pixels: metade do menor deles. Não cabia olho + bico;
  //   2. o olho fica dentro de uma faixa de cor forte (máscara vermelha do Blaziken, preta do Talonflame): aqui, a
  //      faixa preta da pálpebra sob a sobrancelha de prata;
  //   3. o bico é um bloco simples de cor diferente do rosto, colado nos olhos;
  //   4. as peças do capacete encostam na caixa; nada de caixinha pequena embaixo de uma pilha de peças.
  // Então: crânio 10 × 7 × 9 (era 8 × 4 × 7) + queixo 6 × 2 × 7; rosto visível 10 × 7 unidades = 6,3 × 4,4 pixels do
  // Minecraft. O capacete aprovado (aro de prata, calota, placa em losango, chifres) é o mesmo desenho, só acompanha
  // o tamanho novo. Sobrancelhas de prata 4 × 2 × 1 em V, como as do Cocórrego (cobrem o canto de dentro do olho).
  // Olho 3 × 2: amarelo | pupila | amarelo, cantos âmbar embaixo, pálpebra preta em cima com o rabo para fora.
  const CF = { ...CORES, p: ["olho", 4], k: ["olho", 4], s: ["prata", 2] };
  const ROSTO_F = [
    "ssssssssss",
    "ssssssssss",
    "kkkkcckkkk",
    "kypyccypyk",
    "CoyoccoyoC",
    "CccccccccC",
    "CCccccccCC",
  ];
  // OLHO APROVADO PELO DONO em 20/11 ("Esse olho estava perfeito, tirou ele"): NÃO MEXER. De frente, por lado:
  // canto preto de fora | amarelo | pupila | amarelo (colado no bico), cantos âmbar embaixo, faixa preta da pálpebra
  // em cima, na rampa "olho". A r17b tinha levado o olho para a quina e trocado o amarelo: o dono mandou voltar.
  // de lado (9 × 7, coluna 0 = frente): o rabo preto do delineado, a guarda de ouro sob o chifre (com a ponta para a
  // frente na bochecha) e a nuca na cor da juba
  const ROSTO_L = [
    "sssssssss",
    "sssssssss",
    "kkcGGcc..",
    "kccGGcc..",
    "cccGGcC..",
    "ccGGGCC..",
    "CCCGgCC..",
  ];
  const cranio = (f, i, j, w, h) => {
    if (f === "north") return mapa(ROSTO_F, CF)(i, j) || tom("cre", 1);
    if (f === "east" || f === "west") return mapa(ROSTO_L, CF)(col(f, i, w), j) || tom("ameixa", 2);
    if (f === "south") return tom("ameixa", 2);
    if (f === "down") return tom("cre", 3);
    return tom("roxo", 2);
  };
  const queixo = (f, i, j, w, h) => f === "south" ? tom("ameixa", 2) : f === "down" ? tom("cre", 3) : f === "north" ? tom("cre", j === 0 ? 1 : 2) : tom("cre", 2);
  // bico laranja (bico C do dono: base 3 × 3 × 3 + ponta 2 × 2 × 3 girada 30°): ouro em cima, laranja dos lados e a
  // LINHA DA BOCA escura; a ponta do gancho escura
  const bicoL = (f, i, j, w, h) => {
    if (f === "up") return tom("ouro", 1);
    if (f === "down") return tom("cobre", 4);
    if (f === "south") return tom("cobre", 3);
    if (f === "north") return j === 0 ? tom("ouro", 2) : j === h - 1 ? tom("marrom", 2) : tom("cobre", 1);
    return j === 0 ? tom("ouro", 2) : j === h - 1 ? tom("marrom", 2) : tom("cobre", 2);
  };
  const ganchoL = (f, i, j, w, h) => {
    if (f === "up") return tom("ouro", 1);
    if (f === "down") return tom("marrom", 2);
    if (f === "north") return j === h - 1 ? tom("marrom", 2) : tom("cobre", 1);
    return (frente(f, i, w) > 0.6) ? tom("marrom", j === h - 1 ? 2 : 1) : tom(j === 0 ? "ouro" : "cobre", 2);
  };
  // barbela em GOTA 3 × 5: 2 planos cruzados (de frente e de lado), pendurada sob a base do bico
  const GOTA = [".r.", "rRr", "rRr", "rRr", ".s."];
  const gotaP = (f, i, j) => { const ch = GOTA[j][i]; return ch === "R" ? tom("verm", 1) : ch === "r" ? tom("verm", 2) : ch === "s" ? tom("verm", 3) : null; };

  G("pirococo", null, [0, 0, 0]);
  G("corpo", "pirococo", [0, 14, 0]);
  G("cabeca", "corpo", [0, 33, -2]);
  C("cabeca", [-5, 35, -5.5], [10, 7, 9], cranio, { nome: "cranio" });
  C("cabeca", [-3, 33, -5], [6, 2, 7], queixo, { nome: "queixo" });
  // capacete: aro de prata 11 × 2 × 10 em volta da cabeça (sobe 6° para trás) com a calota roxa 8 × 2 × 7 por cima
  G("aro", "cabeca", [0, 40, -6], [6, 0, 0]);
  C("aro", [-5.5, 40, -6], [11, 2, 10], aro, { nome: "aro" });
  // r19 (revisor: a calota de 8 lia "chapéu chato"): 5 de largura, escondida atrás da placa de frente; de lado e de
  // trás ela é o alto roxo da cabeça
  C("aro", [-3.5, 42, -4.5], [7, 2, 7], calota, { nome: "calota" });
  // placa roxa em LOSANGO (quadrado 5 × 5 × 2 girado 45°), deitada 32° para trás a partir da ponta de baixo, que fica
  // entre os olhos, logo acima do bico
  // r20: deitada só 12° (com 32° a metade de cima sumia dentro do aro e de frente sobrava um "V" pequeno entre os
  // olhos); quadrado 4 × 4 (losango de 5,7, ~metade da largura do elmo, como a gema da ficha), da ponta entre os olhos
  // até o alto da calota, de onde sai a crista
  G("placa", "cabeca", [0, 38.8, -6.4], [-12, 0, 0]);
  C("placa", [-2, 39.63, -7.4], [4, 4, 2], placa, { nome: "placa", rot: [0, 0, 45], pivo: [0, 41.63, -6.4] });
  // bico com o topo na altura do meio do olho, como na imagem aprovada pelo dono
  C("cabeca", [-1.5, 35, -8.5], [3, 3, 3], bicoL, { nome: "bico" });
  C("cabeca", [-1, 36, -11.5], [2, 2, 3], ganchoL, { nome: "bico_ponta", rot: [30, 0, 0], pivo: [0, 38, -8.5] });
  C("cabeca", [-1.5, 30, -7.5], [3, 5, 0], gotaP, { nome: "barbela" });
  C("cabeca", [0, 30, -9], [0, 5, 3], gotaP, { nome: "barbela_lado" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    // sobrancelha de prata 4 × 2 × 1 (como as do Cocórrego): a ponta de dentro desce para o bico e cobre o canto de
    // dentro do olho (V bravo); o lado de baixo dela é preto (a pálpebra)
    C("cabeca", [X(s, 0.5, 4.5)[0], 38.8, -6.5], [4, 2, 1], sobrancelha, { nome: `sobrancelha_${l}`, rot: [0, 0, -20 * s], pivo: [0.5 * s, 39.8, -6] });
    // chifre em crescente que nasce da guarda de ouro da bochecha e abraça a cabeça: base 2 × 7 × 2 abrindo 24°, ponta
    // 2 × 4 × 2 voltando 52°; os dois deitam 15° para trás
    // r19 (revisor: "dois segmentos retos, leem orelhas de gato"): FOICE — base grossa 3 × 6 × 2 abrindo 22°, ponta
    // 2 × 5 × 2 voltando 58° para dentro, pintada com a borda de fora clara e a de dentro laranja (a curva vem da luz)
    // r20 (ficha de lado: o chifre sai de trás do olho, DEITA PARA TRÁS e a ponta curva para cima e para a frente;
    // a r19b de lado era uma vara reta): base deitada 28° para trás e abrindo 27° (r20b: com 20° liam paralelos); a ponta num osso filho, voltando
    // 18° para a frente e 66° para dentro — crescente de frente E de lado
    if (KIT.chifre === "planos") {
      // r22 opção "recorte": o chifre DESENHADO como na ficha, em 2 planos cruzados — de frente a meia-lua que sai da
      // bochecha, abre para fora e volta a ponta para dentro; de lado sai de trás do olho, abre para trás e a ponta
      // volta para cima e para a frente. Borda de fora clara, de dentro laranja.
      G(`chifre_${l}`, "cabeca", [6 * s, 36, -1.5], [-8, 0, 0]);
      C(`chifre_${l}`, [X(s, 4, 11)[0], 36, -1.5], [7, 11, 0], chifreFrente(s), { nome: `chifre_${l}` });
      C(`chifre_${l}`, [6.5 * s, 36, -4.5], [0, 11, 8], chifreLado, { nome: `chifre_${l}_lado` });
    } else if (KIT.chifre === "blocos2") {
      // r22 opção "foice fina": os 2 blocos de 2 de largura (a base de 3 lia "coluna grossa"), base abrindo 32° e
      // deitando 25°, ponta de 6 voltando 80° para dentro e 24° para a frente, afinando para 1 px em cima
      G(`chifre_${l}`, "cabeca", [6 * s, 36, -1.5], [-25, 0, 32 * s]);
      C(`chifre_${l}`, [X(s, 5, 7)[0], 36, -2.5], [2, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
      G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 42, -1.5], [24, 0, -80 * s]);
      C(`chifre_${l}_p`, [X(s, 5, 7)[0], 42, -2.5], [2, 6, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });
    } else {
    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-28, 0, 27 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 43, -1.5], [18, 0, -66 * s]);
    C(`chifre_${l}_p`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });
    }
  }

  // CRISTA: massa baixa + plano de perfil (3 plumas varrendo para trás) + plano de frente desenhado à mão (r11: 9 de
  // largura como o elmo da ficha: a chama do meio alta e as 2 de lado curvando para fora)
  // a crista sai da calota, logo atrás da ponta de cima da placa
  G("crista", "aro", [0, 44, -1]);
  // (r20b: testada uma base 3 × 3 × 6 contra os "pelinhos" de 3/4 — virou uma caixa vermelha na frente das chamas;
  // voltou a 2 × 2 × 5)
  C("crista", [-1, 44, -3], [2, 2, 5], (f) => tom("verm", f === "up" ? 0 : 1), { nome: "crista_massa" });
  // r19 (revisor: "pontos soltos escuros, sem massa"): CRISTA desenhada à mão, 3 chamas CHEIAS em vermelho vivo, sem
  // nenhum pixel escuro; de frente a do meio sobe e as de lado curvam para fora; de perfil as 3 varrem para trás
  // r20 (ficha de lado: as chamas DEITAM PARA TRÁS; a r19b eram espetos em pé com pixels soltos e, sem espelhar, de
  // um lado elas varriam para a frente): coluna 0 = FRENTE nos 2 lados (col() da lib), 2 línguas largas + 1 curta
  const CRISTA_P = [
    "......ab..",
    ".....abb..",
    "....abb..a",
    "...abbb.ab",
    "..abbb.abb",
    "..abb.abbc",
    ".abbbabbc.",
    ".bbbbbbcc.",
  ];
  const cristaP = desenho(CRISTA_P, "verm", { a: 0, b: 1, c: 2 });
  // r22 opção "planos largos": os 2 planos cruzados com chamas mais LARGAS e 2 mais altas (10)
  const CRISTA_P2 = [
    ".......ab.",
    "......abb.",
    ".....abbb.",
    "....abbb.a",
    "...abbb.ab",
    "..abbb.abb",
    ".abbbbabbc",
    ".abbbbbbc.",
    ".bbbbbbcc.",
    "..bbbbcc..",
  ];
  const CRISTA2 = [
    "....a....",
    "...aab...",
    "a..abb..a",
    "aa.abbb.b",
    "ab.abbb.b",
    "abbabbbbb",
    ".abbbbbb.",
    ".bbbbbbb.",
    "..bbbbb..",
    "...ccc...",
  ];
  if (KIT.crista === "blocos") {
    // r22 opção "chamas em bloco": 3 chamas MACIÇAS deitando para trás (a do meio 2 × 8 × 3 a 35°, as de lado
    // 2 × 6 × 3 a 28° abrindo 24° para fora) — volume de todos os ângulos, sem plano
    G("chama_c", "crista", [0, 44, -1], [-35, 0, 0]);
    C("chama_c", [-1, 44, -2.5], [2, 8, 3], chamaBloco, { nome: "crista_chama_c" });
    for (const [s, l] of [[-1, "d"], [1, "e"]]) {
      G(`chama_${l}`, "crista", [1.5 * s, 44, -1], [-28, 0, 24 * s]);
      C(`chama_${l}`, [X(s, 0.5, 2.5)[0], 44, -2.5], [2, 6, 3], chamaBloco, { nome: `crista_chama_${l}` });
    }
  } else if (KIT.crista === "planos2") {
    const p2 = desenho(CRISTA_P2, "verm", { a: 0, b: 1, c: 2 });
    C("crista", [0, 44, -4.5], [0, 10, 10], (f, i, j, w) => p2.get(col(f, i, w), j), { nome: "crista_perfil" });
    C("crista", [-4.5, 44, -1], [9, 10, 0], desenho(CRISTA2, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });
  } else {
  C("crista", [0, 44, -4.5], [0, 8, 10], (f, i, j, w) => cristaP.get(col(f, i, w), j), { nome: "crista_perfil" });
  const CRISTA = [
    "....a....",
    "...ab....",
    "a..abb..a",
    "ab.abb.ba",
    "ab.bbb.ba",
    ".bbbbbbb.",
    "..bbcbb..",
    "...ccc...",
  ];
  C("crista", [-4.5, 44, -1], [9, 8, 0], desenho(CRISTA, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });
  }

  // JUBA (r12, desenhada à mão): massa na nuca 8 × 9 × 6 (1 a mais que o rosto de cada lado), mechas de lado DESCENDO
  // até os ombros com a ponta de fora virando para cima, costas em SINO (estreito embaixo do elmo e abrindo até os
  // ombros, mechas em leque com a risca no meio, as 2 de fora com a ponta virando para cima embaixo) e perfil caindo
  // para trás. r11: a nuca de 10 e as pontas abrindo no meio da altura liam "bloco com espetos".
  G("juba", "cabeca", [0, 36, 2]);
  C("juba", [-6, 31, 1], [12, 10, 5], nuca, { nome: "juba_nuca" });   // r19: 5 de fundo (com 6 lia "caixa atrás da cabeça")
  // de lado (6 × 9, u = 0 na borda de fora): a mecha de dentro desce reta; a de fora desce em diagonal e a ponta vira
  // para fora e para cima, já sobre a ombreira
  // r21 (ficha de frente: de cada lado do rosto a juba desce LARGA e a ponta de fora vira para cima no ombro; as
  // listras diagonais da r12 liam "espetos"): 1 mecha larga com a linha da mecha de dentro e a ponta de fora solta,
  // subindo
  const MECHA = [
    "....bb",
    "...abb",
    "..abbb",
    "..abbc",
    "a.abbc",
    "ab.bcb",
    "abbbcb",
    ".bbcbb",
    "..cb.c",
  ];
  const mecha = desenho(MECHA, "ameixa", AM);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const p = (f, i, j, w, h) => mecha.get(s < 0 ? i : w - 1 - i, j);
    // r19: a mecha abre 10° para fora embaixo (na ficha a juba cai pelos lados e abre nos ombros)
    C("juba", [X(s, 5, 11)[0], 31, 0.5], [6, 9, 0], p, { nome: `juba_mecha_${l}`, rot: [0, -20 * s, -10 * s], pivo: [5 * s, 40, 0.5] });
  }
  // costas 18 × 10 em SINO: a meia-largura cresce de 5 (em cima) a 9 (embaixo); 6 mechas em leque separadas por linhas
  // escuras (a do meio é a risca), borda clara logo depois de cada linha, sombra nas 3 linhas de baixo, pontas de 1 px
  // embaixo; as mechas de fora ganham a ponta virando para cima no canto de baixo
  // r20 (ficha de costas: estreita sob o elmo, abre até ~2× a cabeça com as pontas de fora VIRANDO PARA CIMA e
  // fecha em 3 pontas sobre a faixa; a r19b era um retângulo): 22 × 11, 5 mechas em leque a partir de um ponto acima
  // da nuca, linha 1 tom abaixo entre elas, luz na borda de dentro de cada mecha em cima
  const costas = (() => {
    const W = 22, H = 11, cx = 11, y0 = -4, d = new PC.Des(W, H), put = (i, j, t) => d.set(i, j, tom("ameixa", t));
    const HW = [6, 6.5, 7, 7.5, 8.5, 9.5, 10, 9.5, 9, 8, 7], BORDAS = [-27, -9, 9, 27];
    const ang = (i, j) => Math.atan2(i + 0.5 - cx, j + 0.5 - y0) * 180 / Math.PI;
    const mech = (i, j) => BORDAS.filter(e => ang(i, j) > e).length;
    const MEIO = [-36, -18, 0, 18, 36];
    for (let j = 0; j < H; j++) {
      for (let i = 0; i < W; i++) {
        const dx = i + 0.5 - cx;
        if (Math.abs(dx) > HW[j]) continue;
        const k = mech(i, j), kl = mech(i - 1, j), kr = mech(i + 1, j);
        const linha = (kl !== k && dx > 0) || (kr !== k && dx < 0);
        if (j >= H - 2 && Math.abs(ang(i, j) - MEIO[k]) > (j === H - 2 ? 7 : 3)) continue;   // pontas
        if (j === H - 3 && linha) continue;
        const luz = j >= 1 && j <= 5 && ((dx < 0 && kr !== k) || (dx > 0 && kl !== k) || (k === 2 && Math.abs(dx) < 1 && j <= 3));
        put(i, j, j === 0 ? 2 : linha ? 2 : j >= H - 3 ? 2 : luz ? 0 : Math.abs(dx) > HW[j] - 1 ? 2 : 1);
      }
    }
    for (const [i, j, t] of [[0, 3, 0], [0, 4, 1], [1, 4, 1], [1, 5, 1]]) { put(i, j, t); put(W - 1 - i, j, t); }
    return d.pintor();
  })();
  const costasR19b = (() => {
    const W = 18, H = 10, d = new PC.Des(W, H), put = (i, j, t) => d.set(i, j, tom("ameixa", t));
    // r19: 4 mechas LARGAS (eram 6 finas, liam "listras"), linha entre elas 1 tom só abaixo
    const kDe = (i, hw) => Math.max(0, Math.min(3, Math.floor(((i + 0.5 - 9) / hw + 1) / 2 * 4)));
    for (let j = 0; j < H; j++) {
      const hw = 6 + j * 0.34;
      const i0 = Math.ceil(9 - hw - 0.01), i1 = Math.floor(9 + hw + 0.01);
      for (let i = i0; i < i1; i++) {
        const k = kDe(i, hw), linha = i > i0 && k !== kDe(i - 1, hw);
        const borda = i === i0 || (i > i0 + 1 && kDe(i - 1, hw) !== kDe(i - 2, hw));
        const centro = Math.abs(((i + 0.5 - 9) / hw + 1) / 2 * 4 - (k + 0.5)) < 0.45;
        if (j === H - 1 && !centro) continue;                           // pontas de 1 px
        if (j === H - 2 && linha) continue;
        put(i, j, j === 0 ? 2 : linha ? 2 : j >= 8 ? 2 : (borda && j < 5) ? 0 : 1);
      }
    }
    for (const [i, j] of [[0, 5], [0, 6], [1, 7]]) { put(i, j, i === 0 && j === 5 ? 0 : 1); put(W - 1 - i, j, i === 0 && j === 5 ? 0 : 1); }
    return d.pintor();
  })();
  C("juba", [-11, 30, 6.05], [22, 11, 0], costas, { nome: "juba_costas", rot: [0, 180, 0], pivo: [0, 35.5, 6.05] });   // face pintada para trás
  // perfil 7 × 10 (coluna 6 = frente): a mecha de cima vai para trás e vira a ponta para cima; a de baixo desce
  // (com 9 de fundo, em 3/4 ela lia "leque" chato atrás da cabeça)
  // r20 (ficha de lado: a juba escorre PARA TRÁS da cabeça, quase 1 cabeça de comprimento, a mecha de cima com a
  // ponta virando para cima; a r19b não passava da nuca e, sem espelhar, de um lado ficava ao contrário): 12 × 11,
  // coluna 0 = FRENTE nos 2 lados; as colunas 0–3 ficam dentro da nuca; 3 mechas LARGAS (com 4 finas liam
  // "dedos"), a de cima com a ponta virando para cima, a de baixo caindo
  const PERFIL = [
    "..........ab",
    "......aaabb.",
    "bbbbbbbbbbc.",
    "bbbbbbbbcc..",
    "bbbbbbaaa...",
    "bbbbbbbbbaa.",
    "bbbbbbbbbbbc",
    "bbbbbbbbbcc.",
    "bbbbbbaab...",
    "bbbbbbbbbc..",
    "bbbbbbbbbbc.",
    "bbbbbbbbbbc.",
    ".....bbbbc..",
    ".......bc...",
  ];
  const perfil = desenho(PERFIL, "ameixa", AM);
  // r20b (revisor: "de lado virou bloco retangular"): 14 de altura em LEQUE — na nuca tem a altura dela, atrás a
  // ponta de cima sobe 1,5 e a de baixo desce 2 (como a juba da ficha, que abre para trás)
  C("juba", [0, 28.5, 2.5], [0, 14, 12], (f, i, j, w) => perfil.get(col(f, i, w), j), { nome: "juba_perfil" });
  return Cube.all.length;
};
"ok";
