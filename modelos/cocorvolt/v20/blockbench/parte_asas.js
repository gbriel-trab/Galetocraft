// Cocórvolt #006 v20 — ASAS: os DOIS conjuntos (lei 5; o porquê está em traducao.md, "Por que dois conjuntos de asa").
//
// ABERTA (asa_aberta_e/d → _meio → _ponta): a asa de verdade da ficha EM RINHA, aberta de frente para o adversário —
// as penas no plano da frente (xy), a beira de ataque em cima. 3 ossos com o pivô na junta: ombro (|x| 8,5), meio (20)
// e ponta (31). Forma de VELA, como na ficha: em cima a beira de ataque e 2 fileiras de coberteiras lavanda (a metade
// de cima da asa); embaixo as rêmiges roxas, mais compridas junto do corpo (y 9) e mais curtas no punho (y 14), cada
// pena com a ponta para fora; no punho, as 5 primárias lavanda largas (5 u) e longas, abertas em leque de +4° a −28°.
// Ponta a ~40 u do ombro (a ficha mede ~46: 6 × a largura do corpo).
// FECHADA (asa_fechada_e/d): a capa em sino da ficha parada. 2 planos recortados em sino que abrem embaixo: o da frente (cara para a frente e para fora: de frente lê 6–8 u de largura, como na ficha) e o
// de trás (cara para trás e para fora: de costas também lê lavanda). Embaixo, as pontas roxas das rêmiges.
// No idle a aberta fica em escala 0; na briga, a fechada.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v;
    const ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));     // de[0] de uma peça que vai de |x| = x0 a x0 + w

    // ---------- ABERTA ----------
    const o1 = `asa_aberta_${l}`, o2 = `${o1}_meio`, o3 = `${o1}_ponta`;
    G(o1, "peito", [X(8.5), 29, 1]);
    G(o2, o1, [X(20), 28.5, 1]);
    G(o3, o2, [X(31), 28, 1]);
    // [osso, |x| inicial, comprimento, y da beira de baixo no começo e no fim do osso]
    const seg = [[o1, 8.5, 12, 9, 11], [o2, 20, 11, 11, 14.5]];
    for (const [osso, x0, w, b0, b1] of seg) {
      const Y0 = 27;                                        // a beira de ataque vai de y 27 a 30
      // braço: a face de cima e a da frente liam TÁBUA lisa (crítico a4): coberteiras miúdas em V de 3 tx, a ponta para
      // fora, em 2 tons do rosado (1 tx escuro, 2 claros)
      C(osso, [ladoX(x0, w), Y0, -1], [w, 3, 4], (f, x, y, z) => {
        if (f !== "up" && f !== "north") return V.face("vlavanda", 1)(f);
        // régua nova (crítico c3: de 3/4 de costas na rinha a face de cima era uma faixa lavanda lisa, "tábua"): as 2
        // fileiras de coberteiras do plano da frente (_cobert), deitadas de frente (z −1) para trás (z 3) — penas de 4 tx
        // pelo |x|, a de trás desencontrada meia pena, a fileira da frente de 2 tx com a ponta em V de mais 1 tx para trás,
        // 1 tx de divisa 1 tom abaixo; tons inteiros (a matéria não mexe). Só 4 tx de fundo: sem a linha de sombra da
        // frente (as faixas ficariam de 1 tx)
        if (f === "up") {
          const ax = Math.abs(x) - 8.5;
          const pena = (off) => { const k = ((((ax + off) / 4) % 1) + 1) % 1; return { k, ponta: k >= 0.25 && k < 0.75 ? 1 : 0 }; };
          const p1 = pena(0), p2 = pena(2);
          if (z < 1 + p1.ponta) return ["vlavanda", p1.k < 0.25 ? 2 : 1];
          return ["vlavanda", p2.k < 0.25 ? 3 : 2];
        }
        const b = f === "up" ? Math.abs(z - 1) : Math.abs(y - 28.5), k = ((((Math.abs(x) - 0.8 * b) / 3) % 1) + 1) % 1;
        const d = f === "up" ? -0.4 : 0;
        return ["vlavanda", (k < 0.34 ? 1.8 : 0.6) + d];                     // 2 tons (3 tons de 1 px liam xadrez, crítico a8)
      }, { nome: `${osso}_braco` });
      // coberteiras (à frente das rêmiges): fileira miúda (y 23–28, tom 1) e a grande (até y ~18, tom 2), 3 penas por
      // osso, as pontas viradas para fora
      // régua nova (crítico, 04/12: as coberteiras em beira inclinada de 1 px liam riscos; o Staraptor tem penas largas
      // em FAIXAS): 2 fileiras de penas de 4 tx, a de baixo desencontrada meia pena (como a gola), a ponta em V de 2 tx
      // (as 2 colunas do meio 1 tx mais baixas); cada pena num tom só, com 1 tx de divisa 1 tom abaixo; debaixo da
      // fileira de cima, 1 tx de sombra. A beira de baixo sobe 1 tx a cada 8 u para o punho, em degraus (as rêmiges ficam
      // mais curtas no punho). O desenho é um só para os 2 ossos (pelo |x|): a pena atravessa a junta sem corte
      C(osso, [ladoX(x0, w), 17, 0.4], [w, 11, 0], (f, x, y) => {
        const ax = Math.abs(x) - 8.5;
        const pena = (off) => { const u = (ax + off) / 4, k = ((u % 1) + 1) % 1; return { k, ponta: k >= 0.25 && k < 0.75 ? 1 : 0 }; };
        const p1 = pena(0), p2 = pena(2);
        const fim1 = 24 - p1.ponta, fim2 = 18 + Math.floor(ax / 8) - p2.ponta;
        if (y >= fim1) return ["vlavanda", p1.k < 0.25 ? 2 : 1];
        if (y < fim2) return null;
        if (y >= fim1 - 1) return ["vlavanda", 3];                       // a sombra debaixo da fileira de cima
        return ["vlavanda", p2.k < 0.25 ? 3 : 2];
      }, { nome: `${osso}_cobert` });
      // rêmiges (rodada da asa, 04/12; crítico, lista b: o pente de penas a prumo, roxo-escuro, não é a ficha EM RINHA):
      // um LEQUE de penas que irradiam de um centro acima do ombro (|x| 2, y 40) — perto do corpo caem quase a prumo
      // (−72°), no punho apontam para fora e para baixo (−38°), como a asa esticada da ficha; o desenho é um só para os
      // 2 ossos (pelo |x|), então com o meio reto a pena atravessa a junta sem corte. Cada pena com ~7° (3–4 u), a ponta
      // em V na linha de baixo (y 8 no ombro → 14,5 no punho), 1 tx de divisa e 1 tx claro. Cor: malva da ficha (121, 97,
      // 114), o lavanda escuro — o vroxo chapado saía quase preto
      // RODADA v (crítico na u4: a asa esticada lia RASTELO — primárias paralelas e um bloco de rêmiges paralelas; na
      // ficha EM RINHA é um leque de foices). Medido no mundo, na pose da briga: o vão entre as primárias (+12° a −21°)
      // e as rêmiges (−27° no punho a −62° no corpo) era só de 6°; o que fazia o bloco era o CENTRO do leque, longe
      // (|x| 2, y 40): as penas saíam quase paralelas. Na asa ESTICADA (e) o centro vem para cima do ombro (|x| 9, y 41,6):
      // as rêmiges abrem de −40° no punho a −80° junto ao corpo (no mundo), 3–4 penas largas, emendando com as primárias.
      // A erguida (d) fica como estava (o C por cima do chapéu foi medido com estas penas)
      const CX = s > 0 ? 9 : 2, CY = s > 0 ? 41.6 : 40;
      C(osso, [ladoX(x0, w), 8, 0.5], [w, 14, 0], (f, x, y) => {
        const ax = Math.abs(x), th = Math.atan2(y - CY, ax - CX) * 180 / Math.PI, DT = 12;   // rodada do 9: 7° → 12° (na pose da rinha a 7° cada pena virava fio de 1–2 px)
        const q = (th + 180) / DT, k = Math.floor(q), u = q - k, tc = (k + 0.5) * DT - 180, rc = tc * Math.PI / 180;
        // ponta da pena: o raio do centro até a linha de baixo, na direção do meio da pena
        const m = 6.5 / 22.5, rp = (8 - CY + m * (CX - 8.5)) / (Math.sin(rc) - m * Math.cos(rc));
        const r = Math.hypot(ax - CX, y - CY);
        if (r > rp - 2.5 * Math.abs(u - 0.5) * 2) return null;
        const larg = r * DT * Math.PI / 180, e = u * larg;
        // RODADA DO 9 (crítico: as 2 asas abertas lavanda inteiras, com fios de 1 px, liam PENTE/VASSOURA; na ficha EM
        // RINHA as rêmiges são uma camada ROXO-ESCURA por baixo da lavanda): no roxo da cauda (vcauda), corpo 3, a beira
        // que pega luz 2, a divisa e a ponta 4 — a mesma lógica da asa fechada (lavanda em cima, roxo embaixo)
        // v4: com o leque aberto, a divisa escura + a beira clara de 1 tx em cada pena liam FIOS na diagonal. Como as
        // lâminas da asa fechada: 2 tons, o corpo e o lado de sombra (2 tx), a ponta no tom da sombra
        if (s > 0) return ["vcauda", e > larg - 2 || r > rp - 2.5 ? 4 : 3];
        if (e < 1) return ["vcauda", 4];
        if (e < 2) return ["vcauda", 2];
        return ["vcauda", r > rp - 2.5 ? 4 : 3];
      }, { nome: `${osso}_remiges` });
    }
    // primárias: 5 penas lavanda largas, a raiz no punho (|x| 29–31), abertas em leque; [y na raiz, ângulo, comprimento].
    // ESCALONADAS como a ficha EM RINHA: a de fora (a de cima, beira de ataque) a mais longa, 2 u mais curta a cada pena
    // para dentro; ponta em BICO em degraus de 5 → 3 → 1 px (crítico 03/12, 4ª passada: 18/18/16,5/14,5/12,5 com ponta
    // afinando em rampa liam 5 faixas iguais)
    // Asa ESTICADA (e): o leque fechado em 20° (crítico, lista b: primárias para fora, a de fora a mais longa), e a mão
    // sem subir (ASA_E na animação); asa ERGUIDA (d): o leque de 32° girado 20° para o lado da cabeça (crítico, lista b:
    // as penas da asa erguida apontam para cima e curvam para o chapéu). Testados −20°, 0 e +20° (revisao/pdA_*, pdB_*,
    // asa3_*): com +20° as primárias ficam em pé, inclinadas para o chapéu, sem cruzar a aba; com −20° abriam para longe
    // Crítico a4 (asa erguida): as 5 em barras paralelas, a prumo, sobre o braço deitado liam MÃO ESPALMADA (pente de
    // dedos; o dono já disse "parecendo braços"). Agora um leque RADIAL: as raízes juntas no punho (y 18–24), os eixos
    // abertos 45°, de +44° (a de dentro) a −1° (a de fora), a mais longa por fora (18) e a de dentro curta (13), a linha
    // das pontas num arco que desce para fora sem passar da aba. O plano da mão fica oblíquo à câmera da rinha: girar o
    // leque no plano muda pouco a direção vista; testados +0, +20 e +40 sobre −21…+24 (revisao/a5a_, a6_, a7_): com +20
    // o leque fica EM PÉ, as penas irradiando para cima (com +0 deitava para fora; com +40 abria para o lado)
    // n9 (minha auditoria da rinha): com as lâminas de 3 tx o leque de 20° da asa esticada lia ANCINHO (5 tiras
    // paralelas com vão igual); na ficha EM RINHA as penas da mão irradiam — abertas em 32° (+10 a −22), o vão abre
    // só para a ponta
    // RODADA v: a esticada (e) com o leque girado 17° para baixo e as 5 a cada 7,5° (de −7° a −37° no plano; no mundo,
    // na briga, −5° a −35°): o braço sobe 12° e a mão cai — a beira de cima ARQUEIA, e a de baixo emenda com as rêmiges
    // (−40°) sem vão. Cada primária vira GANCHO na ponta (a foice da ficha): os últimos 4 tx descem 1 tx a cada 2
    const PRIM = s > 0 ? [[28, -7, 18], [24.5, -14.5, 16], [21, -22, 14], [17.5, -29.5, 12], [14, -37, 10]]
      : [[24, 44, 13], [22.5, 32.75, 14.5], [21, 21.5, 16], [19.5, 10.25, 17], [18, -1, 18]];
    C(o3, [ladoX(29, 20), 5, 0.45], [20, 27, 0], (f, x, y) => {
      const ax = Math.abs(x) - 29;
      if (ax < 0) return null;
      for (let n = 0; n < PRIM.length; n++) {
        const [yr, g, Lk] = PRIM[n], r = g * Math.PI / 180;
        const ao = ax * Math.cos(r) + (y - yr) * Math.sin(r);
        const tr = -ax * Math.sin(r) + (y - yr) * Math.cos(r) + (s > 0 && ao > Lk - 4 ? Math.floor((ao - (Lk - 4)) / 2) + 1 : 0);   // através (+ o gancho)
        if (ao < 0 || ao > Lk) continue;
        // RODADA DO 9 (crítico: os fios viram LÂMINAS): 3 tx de largura, a ponta de 2 px (nada de 1 px), e com o leque
        // abrindo fica 1 tx de vão entre as pontas; as 2 de cima (a beira de ataque) lavanda, as de baixo no roxo da cauda
        // régua nova (crítico c2: as tiras de 3 tx com vão de 1 px a todo o comprimento liam PENTE ao lado das penas
        // largas do Staraptor): lâminas de 4 tx SOBREPOSTAS (a de cima por cima, a beira de baixo escura faz o degrau),
        // afinando só nos últimos 4 tx (4 → 3 → 2): o vão transparente aparece só nas pontas, com o leque abrindo
        const hw = ao > Lk - 2 ? 1 : ao > Lk - 4 ? 1.5 : 2;
        if (Math.abs(tr) > hw) continue;
        const lav = s > 0 ? n < 2 : n >= 3;
        if (tr < -hw + 1) return lav ? ["vlavanda", 2.8] : ["vcauda", 4];   // a beira de baixo escura separa as lâminas
        return lav ? ["vlavanda", n % 2 ? 1.8 : 1.2] : ["vcauda", n % 2 ? 3 : 2];
      }
      return null;
    }, { nome: `${o3}_primarias` });

    // ---------- FECHADA ----------
    const of = `asa_fechada_${l}`;
    // RODADA w (04/12, depois do "Continue fazendo"): de perfil a asa fechada era uma LAJE lavanda de z −3 a 9, do ombro
    // (y 31) ao joelho — cobria o lado inteiro, sem manto, sem cava, sem faixa. A ficha PERFIL (grade em z/y): debaixo
    // da CAVA de ouro (arco de z −0,5 / y 26,5 a z 6,5 / y 24) a asa desce INCLINADA para trás — beira da frente z 0 (y 24)
    // → 2,5 (y 14) → 5,5 (y 9), de trás 6,5 → 10,5, pontas em y 5–9 —, e na frente dela ficam à mostra o manto, a faixa
    // e a barra. Agora o sino é mais estreito de perfil (z −0,5 a 8; antes −3 a 9) e o OSSO tomba 15° com a ponta para trás
    // em volta do ombro (pivô y 27, z 3,75). A meia largura de frente continua a medida da ficha FRENTE (LARG, no y do
    // mundo: y_mundo ≈ 27 + (y − 27)·cos 15°). O plano do ombro saiu: o alto do lado agora é o manto com a cava (parte_corpo).
    // (histórico: crítico 03/12, 3ª passada "caixa com poncho"; 4ª, o V aberto no ombro — ali agora aparece o manto, que é
    // o que a ficha tem ali)
    const TILT = 15, PY = 27, PZ = 3.75, CT = Math.cos(TILT * Math.PI / 180);
    G(of, "peito", [X(8.5), PY, PZ], R(-TILT, 0, 0));
    const Y0 = 4, Y1 = 30;                                                   // 26 de altura (inteiro); as rêmiges roxas passam do joelho (crítico h2, como a arte 3/4)
    const LARG = [[7, 15], [14, 15], [16, 16.3], [18, 16.3], [22, 14.7], [24, 13.3], [26, 11.4], [30, 9.5], [31, 9.2]];
    const meiaLarg = (yl) => {
      const y = PY + (yl - PY) * CT;
      for (let k = 0; k + 1 < LARG.length; k++) {
        const [y0, w0] = LARG[k], [y1, w1] = LARG[k + 1];
        if (y <= y1) return w0 + (w1 - w0) * (Math.max(y, y0) - y0) / (y1 - y0);
      }
      return LARG[LARG.length - 1][1];
    };
    // 3 fileiras de penas (V.penaAsa); a beira de fora ganha 1 saliência por fileira; embaixo as pontas lavanda e, na
    // metade de dentro, as rêmiges roxas pontudas. lean: a pena do plano da frente abre para fora embaixo; a do de trás
    // desce para trás
    const T = [30, 22, 6];                                                  // o alargamento do sino (contorno da q0, travado); as fileiras estão em V.FILAS_ASA
    const sino = (sfn, x0, ang, lean, topo, soFila1, quina) => (f, x, y, z) => {
      const sl = sfn(z), base = (meiaLarg(y) - x0) / Math.sin(ang * Math.PI / 180) + 0.3;
      if (y > topo(sl)) return null;
      // v: a quina de cima da frente em arco (3 → 2 → 1 tx nas 3 linhas de cima): no 3/4 o alto lia borda reta de tábua
      if (quina && sl < 3 - Math.floor(topo(sl) - y)) return null;
      const r = y > T[1] ? 0 : 1, t = Math.min(1, Math.max(0, (T[r] - y) / (T[r] - T[r + 1])));
      if (sl > base + 1.5 * t - 0.3) return null;
      const a = sl - lean * (Y1 - y);
      if (soFila1) {                                                        // só a 1ª fileira, recortada nas pontas
        const [yb, w, vd, , off] = V.FILAS_ASA[0], u = (((a + off) / w) % 1 + 1) % 1;
        if (y < yb + 1 || y < yb + vd * Math.abs(u - 0.5) * 2) return null;   // t8: sem a linha de 1 tx na ponta
      }
      // as4: o plano de TRÁS 1 tom abaixo (de perfil as suas colunas de dentro ficam de quina e liam um fio claro atrás
      // da asa; de costas a asa continua lavanda, 1 tom mais funda — A/B as4d1_ × as4d2_: com 2 tons as costas embarravam)
      let cor = V.penaAsa(a, y, lean < 0 ? 1 : 0);
      if (!cor) {
        if (sl > base * 0.6) return null;
        // t8 (crítico na v5: "fio escuro de 1 px de quina no canto de baixo do perfil"): era a rêmige roxa do plano de TRÁS
        // (a 72,5°, de quina para a câmera de perfil). A/B: cortar só 1,5 col. ainda deixava o fio; sem rêmige no plano de
        // trás o perfil fica limpo e de costas as pontas roxas continuam (vêm do verso do plano da frente)
        if (lean < 0) return null;
        // rêmiges roxas: pontas de 6 tx (com 4 tx, de lado e de costas o plano a 50° as reduzia a fios de 1–2 px: "cabelo")
        const u = (((a + 3) / 6) % 1 + 1) % 1;
        if (y < Y0 + 3 * Math.abs(u - 0.5) * 2) return null;
        cor = ["vroxo", u * 6 < 1.5 ? 3 : 2];
      }
      // as3 (crítico as2: "pintar 3 lâminas em leque… a franja vira 3 pontas… é só cor, nenhum dente sai do contorno"):
      // no plano da FRENTE, debaixo da divisória da fileira do meio, a fileira de baixo vira 3 LÂMINAS diagonais como na
      // arte 3/4 (abrem para fora descendo, inclinação 0,3 tx por linha, 2,9 tx de largura). As pontas são as 3 pontas do
      // contorno travado: (sl 5, y 4), (7, 7) e (9, 10) (mapa medido em asa_mapa.py). Cada lâmina: a divisória escura na
      // beira de dentro (1 tx, a que desce da ponta em V da fileira do meio) e o corpo; o fundo da lâmina sobe para
      // dentro 1 linha por coluna. O que fica abaixo do fundo de cada lâmina, e a cunha de dentro
      // (rente à perna), é a rêmige roxa atrás — como a arte 3/4, onde o roxo escuro aparece entre as pontas e junto da perna
      // as4 (crítico as3: no perfil o plano de TRÁS, a 72,5°, fica de quina e as suas 6 colunas viram fios; as 2 de fora,
      // as mais compridas, faziam o fio lavanda claro com dentes atrás da asa). As colunas sl ≥ 4 em roxo-escuro das
      // rêmiges: de perfil o fio some contra a cauda; de frente vira a beira escura de fora da asa (a ficha tem o contorno
      // escuro das penas); de costas quase não muda. A/B: escurecer as 2 de dentro (sl < 2) não tirava o fio; as de dentro são a asa vista
      // de costas, então elas só descem 1 tom (acima)
      if (lean < 0 && sl >= 4) return ["vroxo", 3];
      if (lean > 0 && !soFila1) {
        const [yb2, w2, vd2, , off2] = V.FILAS_ASA[1], u2 = (((a + off2) / w2) % 1 + 1) % 1;
        if (y < yb2 + vd2 * Math.abs(u2 - 0.5) * 2 - 1) {
          const LB = 0.3, W = 2.9, B0 = 0.45, PONTA = [7.5, 4.5, 7.5, 10.5];
          const c = sl - LB * (14.5 - y), k = c < B0 ? 0 : Math.min(3, 1 + Math.floor((c - B0) / W));
          if (k === 0) return ["vroxo", 2];
          const o = B0 + k * W - c;
          if (y < PONTA[k] - 0.5 + Math.max(0, Math.floor(o))) return ["vroxo", o > 1 ? 2 : 3];
          // A/B (revisao/as3_ × as3B_ × as3C_ × as3D_): com beira clara de 1 tx em toda a lâmina (pedido literal) ficavam
          // 3 listras de 1 tx por lâmina (escura, corpo, clara) — zebra; com a divisória em tom + 1 a lâmina sumia. Ficou:
          // a divisória escura de 1 tx, o corpo liso e as lâminas ALTERNANDO o tom (2, 1, 2), a clara só nas 3 linhas da ponta
          // e na quina de fora (além da 3ª lâmina)
          if (o > W - 1) return ["vlavanda", 4];
          if (o < 0 || (o < 1 && y < PONTA[k] + 2.5)) return ["vlavanda", 1];
          return ["vlavanda", k === 2 ? 1 : 2];
        }
      }
      return cor;
    };
    // FRENTE (a asa): nasce rente ao lado do tronco (|x| 8,1) em z −0,5 e abre para FORA e para TRÁS a 50° — de frente
    // cobre a largura da ficha (LARG), de perfil é a face larga da asa (z −0,5 a 6,5, inclinada), no 3/4 fica de cara
    // para a câmera (a arte principal da ficha, em 3/4, mostra a asa larga cobrindo o lado). TRÁS: a beira grossa de
    // trás, de |x| 11,5 (z 8) até a beira de fora (±16,5, z ~6,5), a 72,5° — de costas e no 3/4 de costas é a asa vista
    // por trás (de |x| 8 a 11,5 aparece o verso do plano da frente). Tentativas: w2 (frente 82,5°, trás 57,5°) e w3/w4
    // (62,5° e 65°): de lado e no 3/4 os 2 planos ficavam de quina para a câmera e a asa lia uma tira listrada.
    // O alto acompanha o ARCO da cava (V.ARCO_CAVA, no mundo; parte_corpo pinta o ouro por cima)
    const XF = 8.1, ZF = -0.5, AF = 50, LF = 11, XT = 11.5, ZT = 8, AT = 72.5, LT = 6;
    const SN = Math.sin(TILT * Math.PI / 180), rad = Math.PI / 180;
    const topoArco = (zp) => PY + (V.ARCO_CAVA(zp) - 0.5 - PY - (zp - PZ) * SN) / CT;   // o4: 0,5 abaixo do ouro (crítico o3: de perfil a lavanda cobria a frente do arco)
    // o4: sem subir na raiz (o3 subia a asa para dentro da laje do ombro; de perfil cobria o arco de ouro): o alto é o arco
    const topoRaiz = (sl, zp) => topoArco(zp);
    C(of, [X(XF), Y0, ZF], [0, Y1 - Y0, LF], sino((z) => z - ZF, XF, AF, 0.2, (sl) => topoRaiz(sl, ZF + sl * Math.cos(AF * rad)), false, false), { nome: `${of}_frente`, rot: R(0, s * AF, 0), pivo: [X(XF), Y0, ZF] });
    C(of, [X(XT), Y0, ZT - LT], [0, Y1 - Y0, LT], sino((z) => ZT - z, XT, AT, -0.2, (sl) => topoArco(ZT - sl * Math.cos(AT * rad))), { nome: `${of}_tras`, rot: R(0, -s * AT, 0), pivo: [X(XT), Y0, ZT] });
    // COBERTEIRAS: a 1ª fileira (do arco até as pontas em y 23–26) num plano próprio, 0,6 u por fora do da asa — a arte
    // principal e a PERFIL da ficha mostram a asa em camadas (a fileira de cima por cima das penas longas, com a ponta
    // saltando); lei 4: um plano por fileira. As pontas ganham beira e sombra de verdade no jogo
    const XC = XF + 0.6 * Math.cos(AF * rad), ZC = ZF - 0.6 * Math.sin(AF * rad);
    C(of, [X(XC), 22, ZC], [0, Y1 - 22, LF], sino((z) => z - ZC, XC, AF, 0.2, (sl) => topoRaiz(sl, ZC + sl * Math.cos(AF * rad)), true, false), { nome: `${of}_cobertas`, rot: R(0, s * AF, 0), pivo: [X(XC), 22, ZC] });
  }
  return "asas ok";
};
