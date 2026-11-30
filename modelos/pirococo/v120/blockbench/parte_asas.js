// Pirococó #001 v120 — PARTE 4: ASAS-CAPA (29/11), a partir da asa da v110 (elos sólidos em corrente — a receita que
// funcionou depois das rêmiges em varetas lerem PAUS/BARRACA), adaptada à ficha galetário v3.
// Ficha v3 (revisao/grade_{frente,perfil,costas}_asa.png): capa de penas CARMIM (cobertas claras em cima, rêmiges
// rosa-vinho embaixo, riscos vinho longos); de frente |x| 5 → 13,5 (y 36) → 15,5 (y 24), pontas até y 5; penas LARANJA
// junto do corpo (|x| 6–9, y 12–24); de perfil cobre o lado do corpo de z −5,5 a +11,5 (y 34 → 14); de costas capa
// vermelha com pontas em V; GARRA DOURADA na frente do peito (|x| 2,5–6, y 29–33) com 2 unhas cinza em gancho.
// Construção (molde v110): asa EM T, pose pelo idle (saida/pirococo.animation.json); 3 elos sólidos girados pela BEIRA
// DA FRENTE com torção de 40°; 3 PONTAS de pena num plano rente à face de fora, em 3 ossos (balançam com atraso).
// CRÍTICO w3 (4/10; versão em ../salvo_2911_asas_w3.js): "3 tábuas empilhadas com uma PÁ no fim", garra = PLUGUE,
// metade da ficha de perfil e de costas, laranja marrom, vermelho tijolo manchado →
// 1. forma: sem a varrida da pose (y ∓14° → ∓4°), beira da frente em z −6 (ZF), elos sem degrau (ombro até |x| ~14 sob
//    a ombreira, meio e baixo até ~15);
// 2. pontas: 3 pontas de base 4,7 u (uma por osso), pontas em y ~11 (frente/dentro), 8 e 5 (trás/fora), vale em y ~14;
//    plano 0,1 u fora da face, com luz; 1 px claro na beira de fora e vinho no vale;
// 3. garra: ouro 3 × 3,5 com o topo em rampa, 2 unhas de 1,6 u (a grande de 3,5 em gancho para dentro, a pequena de 2)
//    em cinza da ficha com 1 px claro na crista, saindo da beira vermelha; laranja vivo (plaranja) em |x| 6–9 de y 12 a
//    24; vermelho na rampa carmim (pasa), cobertas claras acima de y 30, penas largas com riscos vinho até as pontas.
window.PARTE_asas = () => {
  const { G, C, tom } = PC, K = window.K;
  const hx = h => [1, 3, 5].map(k => parseInt(h.slice(k, k + 2), 16));
  Object.assign(PC.RAMPA, {
    pasa: ["#f2687e", "#dc3a54", "#bc2a44", "#962038", "#6e162a"].map(hx),        // carmim da ficha (#a8283f na foto)
    plaranja: ["#ffc24a", "#f8a032", "#f08230", "#d9682e", "#b04e24"].map(hx),    // penas laranja (#d96a30 → #f0a030)
    punha: ["#c8b8c2", "#a89aa2", "#6a5a62", "#4a3a42", "#2c2028"].map(hx),       // unhas cinza da ficha
    pfogo: ["#ff9a3a", "#ff7a14", "#f26a12", "#c8560c", "#9a400a"].map(hx),       // (w16) laranja de FOGO das penas de dentro (ficha #e57712; o plaranja × 0,8 saía OCRE #b97725)
  });
  Object.assign(K.QUENTE, { pasa: ["pasa", -1, 0.3], plaranja: ["plaranja", -1, 0.4] });
  const A = window.ASA || {};
  // (crítico w10: VÃO entre a asa e o peito em y 30–37 — medido no MUNDO, a beira de dentro ficava em |x| 5,24–5,5 e o
  // peito em 5; o u0 do elo não mexe nisso, ele corre ao longo da asa) → X0 5,2: a beira de dentro em |x| 4,45 (0,55
  // dentro do peito); a parte de baixo abre pelo antebraço (±11° no idle, w14: beira de baixo em |x| 16,5 de frente)
  const X0 = A.x0 ?? 5.2, YB = A.yb ?? 38.5, ZF = A.zf ?? -6;
  // (w15, crítico: de frente a asa era um TRAPÉZIO abrindo para baixo = capa armada; a ficha tem um "C" que FECHA embaixo:
  // |x| 15–15,5 em y 26–28, 14,5 em y 14–20, 12,5–13 em y 8–10) → pose ombro 85° (5° para fora) e antebraço 10° para
  // DENTRO, torção 28 (a corda mais virada para fora dá a largura de cima sem afastar a beira de dentro do corpo):
  // medido y 26 15,2 · y 20 14,7 · y 10 13,1 · y 6 12,7; beira de dentro em |x| 4,9–5,5 de y 20 a 30
  const TORCE = A.torce ?? 28;
  // (w14, plano do modelo completo: de perfil a asa era uma LAJE larga, corda 15/17/18 contra 10/14/15 medida na ficha)
  // (w14b: medido no MUNDO contra o mapa da ficha de perfil, altura por altura — y 30 z −4→10, y 25 −6→10, y 20 −5→11,
  // y 15 2→12, y 10 8→11, ponta de trás em (z 12; y 3): com varrida 6° e corda 12/16 o elo cai na faixa)
  const F1 = A.f1 ?? 12, F2 = A.f2 ?? 16, F3 = A.f3 ?? 15;
  // COORDENADAS DA ASA: o ponto do mundo volta para o sistema da PRÓPRIA peça (inversa da matriz na pose) → u = ao longo
  // da asa a partir da raiz (desce), v = ao longo da corda a partir da beira da frente, e = espessura. O desenho das penas
  // fica preso na asa (antes era Y/Z do mundo: com a varrida e a torção as faixas cruzavam as penas na diagonal)
  const local = (nome, X, Y, Z) => {
    const c = Cube.all.find(q => q.name === nome); if (!c || !c.mesh) return null;
    c.mesh.updateMatrixWorld(true);
    const M = new THREE.Matrix4().copy(c.mesh.matrixWorld).invert();
    const p = new THREE.Vector3(-X, Y, Z).applyMatrix4(M).add(new THREE.Vector3(c.origin[0], c.origin[1], c.origin[2]));
    return [-p.x, p.y, p.z];
  };
  // PENAS (w14, crítico: "2 fileiras de cobertas com V escuro, rêmiges de 4–5 px alternando o tom, face de fora 1 tom
  // mais clara"; w4: riscos a cada 4,2 u liam FRANJA → sem risco, só o tom muda)
  // - cobertas: 2 fileiras desencontradas (largura 7, alturas 8 e 7), corpo claro e o V escuro da ponta embaixo; abaixo
  //   do V, a pena de baixo na sombra da de cima;
  // - rêmiges: faixas de 5 u na corda (as mesmas das 3 pontas) alternando claro / médio.
  const UC = A.uc ?? 15;
  const penaUV = (u, v) => {
    if (u < UC) {
      const row = u < 8 ? 0 : 1, H = row ? UC - 8 : 8, r = Math.floor(u - (row ? 8 : 0));
      const cc = Math.floor((((v + (row ? 3.5 : 0)) % 7) + 7) % 7), d = Math.abs(cc - 3);
      const rb = H - 1 - Math.round(d * 0.67);
      if (r === rb) return 2.4;
      if (r > rb) return 1.4;
      return 0.2;
    }
    return Math.floor(v / 5) % 2 ? 1.2 : 0.5;
  };
  K.ASA_PENAS = penaUV;
  // FAIXA LARANJA-BRONZE da ficha (penas de baixo junto do corpo, de y 30 a 12): na face de ESPESSURA da frente (north
  // local — a beira de dentro, que se vê de frente), em PONTAS de 6 u (4 linhas cheias, depois só a coluna do meio
  // descendo = o V da ponta de cada pena)
  // PLUMA LARANJA pintada (crítico w18, medida na grade da frente da ficha: topo em y ~24 com 0,5 u, 2–2,2 u de y 19 a 15,
  // ponta em y 12–13, descendo de |x| ~5 para ~8; cor #d07020–#e08030, H 25–29°) → na face de ESPESSURA da frente (north
  // local) do elo do meio e da pena 2, pelo y do MUNDO: y 24 → 1 px, 23–20 → 1–2 px, 19–15 → 2 px, 14–13 → 1 px de ponta;
  // corpo #e08030, 1 px de luz #f0a038 do lado de fora da faixa, ponta #c07020; e = espessura a partir da face de DENTRO
  // (glowmask só nestes px: regra por nome + cor, sessao_v80)
  // (crítico w19: em 2 peças a faixa saía em ESCADA, com salto de 2 u em y 19, fundo reto em y 14 e sumindo no 3/4; a
  // ficha tem UMA lança contínua do pé do V creme até a bota, cuja beira de dentro anda para fora em y 18 e em y 14, e o
  // vinho do quadril só vai até |x| ~5 — de 5 a 7,5–8,5 a ficha é LARANJA) → a lança é desenhada pelo |x| e pelo y do
  // MUNDO e pintada na face da FRENTE (north) de quem estiver ali: elo do meio (y 21–23), frente do QUADRIL (y 15–20) e
  // pena 2 (y 12–17). Colunas de 1 u (px), por linha y: [coluna de dentro, largura]. Dentro #c85c10, fora #e87818, luz
  // #f89830 na coluna de fora só em y 15–17, ponta #e87818. Nunca nas faces de lado (o perfil fica sem laranja)
  Object.assign(PC.RAMPA, { planca: ["#f89830", "#e87818", "#c85c10", "#a04a0c", "#7a380a"].map(hx) });
  // (crítico w20: o trecho pintado na PENA 2 (girada, 3 u atrás da frente do quadril, face de espessura) se soltava no 3/4
  // como 2ª listra + respingo, e texels girados picavam a beira; a divisão dentro/fora de 2 tons lia 2 PALITOS — "pena
  // estreita = cor cheia") → a lança numa superfície só: elo do meio (y 21–23, |x| < 7) + FRENTE do quadril (y 15–20,
  // cabe no ±7); 9 u em vez de 12 (inteira lê lança; 12 em 2 pedaços lia remendo). Cor cheia por ALTURA como a ficha:
  // y 23–21 #c85c10, y 20–18 #e87818, y 17–15 #f89830 (a ponta incluída)
  const LANCA = A.lanca ?? { 23: [5, 1], 22: [5, 2], 21: [5, 2], 20: [5, 2], 19: [5, 2], 18: [5, 2], 17: [5, 2], 16: [5, 2], 15: [6, 1] };
  K.PLUMA_XY = (X, Y) => {
    const yr = Math.floor(Y), L = LANCA[yr]; if (!L) return null;
    const c = Math.floor(Math.abs(X)) - L[0]; if (c < 0 || c >= L[1]) return null;
    return ["planca", yr >= 21 ? 2 : yr >= 18 ? 1 : 0, true];
  };
  const faixa = (Y, e, X) => K.PLUMA_XY(X, Y);


  const pintaElo = (nome) => (vista, X, Y, Z, f) => {
    const L = local(nome, X, Y, Z); if (!L) return undefined;
    const u = Math.abs(L[0]) - X0, v = L[2] - ZF, e = L[1] - (YB - 0.5);
    // (crítico w16: a faixa de 2 tons na face da frente lia TAMPA; o laranja agora é a pena 1 comprida, no corpo) → vermelho
    // (w21: medido por raio, em y 19–20 a face da frente do elo do meio fica NA FRENTE do quadril em |x| 5–7 → o elo pinta
    // desde y 19, a beira de baixo dele; sem isso a lança abria um buraco de 2 linhas)
    if (f === "north") return (nome.includes("_meio") && Y >= 19 && Math.abs(X) < 7 ? faixa(Y, e, X) : null) || ["pasa", 1];
    if (f === "up") return ["pasa", penaUV(u, v)];              // face de FORA (a mais clara)
    if (f === "down") return ["pasa", penaUV(u, v) + 1];        // face de dentro
    return ["pasa", penaUV(u, v) + 0.8];                        // costas e pontas da caixa
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    const bx = (u0, u1) => (s > 0 ? [X0 + u0, X0 + u1] : [-(X0 + u1), -(X0 + u0)]);
    const elo = (osso, nome, u0, u1, esp, fundo) => {
      const [x0, x1] = bx(u0, u1);
      return K.CP(osso, [x0, YB - 0.5, ZF], [x1 - x0, esp, fundo], { pinta: pintaElo(nome), volume: "auto", ovoEsc: 1.4, k1: 0.45, semTracos: true },
        { nome, rot: [TORCE, 0, 0], pivo: [s * (X0 + u0), YB, ZF] });
    };
    G(`asa_${l}`, "peito", [s * X0, YB, ZF]);
    // an11 (crítico an10: na briga a peça do ombro aparecia como TRIÂNGULO ROSA debaixo da ombreira) → a peça vai para um
    // osso filho próprio, no mesmo pivô e sem giro (o parado não muda); na briga só ela volta para baixo da ombreira
    G(`asa_${l}_ombro_b`, `asa_${l}`, [s * X0, YB, ZF]);
    elo(`asa_${l}_ombro_b`, `asa_${l}_ombro`, A.u0 ?? -1, 10.5, A.e1 ?? 2.6, F1);
    G(`antebraco_${l}`, `asa_${l}`, [s * (X0 + 10), YB, ZF]);
    // an12 (crítico an11: na briga a placa do antebraço aparecia na raiz da asa aberta como TÁBUA clara de bordas retas,
    // no perfil e nas costas 3/4) → osso filho próprio, mesmo pivô e sem giro (o parado não muda); só a briga recolhe
    G(`asa_${l}_meio_b`, `antebraco_${l}`, [s * (X0 + 10), YB, ZF]);
    elo(`asa_${l}_meio_b`, `asa_${l}_meio`, 9.5, 19.5, 2.8, F2);
    const semBaixo = A.semBaixo ?? true;   // (w14b: o elo de baixo tirava a diagonal da ficha — a beira de baixo sai das pontas)
    if (!semBaixo) elo(`antebraco_${l}`, `asa_${l}_baixo`, 19, 24.5, 2.6, F3);
    const UR = semBaixo ? 19.5 : 24.5;   // fim do último elo: as pontas saem daqui
    // PONTAS (w6 planos = FIOS; w7 triângulos finos = fios; w8 recorte convexo = FRANJA; w9–w13 pixel a pixel em 2 px na
    // ponta = dentes retos para baixo) → w14, crítico: 3 SÓLIDOS 5 × 2,4 (uma rêmige cada, nas faixas da corda), metidos
    // 2,5 u no elo de baixo e GIRADOS ~35° no plano da asa (sinal medido no mundo: −s·35 leva a ponta para TRÁS): a pena corre para trás e a QUINA de baixo vira a ponta (sem
    // recorte, beira reta); a de trás é a mais comprida (6 / 8 / 11 u para fora do elo). O osso de cada ponta leva a
    // torção da asa (Rx) e a abertura (Rz); o giro no plano fica no cubo (Ry) — ordem Rz·Rx·Ry
    // (w14b: com a varrida 18° + giro 35° as pontas ficavam quase DEITADAS para trás e a beira de baixo SUBIA para trás —
    // a ficha de perfil tem a beira de baixo em DIAGONAL descendo da frente (z −2; y 17) até a ponta de trás (z 12; y 3))
    // → varrida 6° (pose), giro 14°, sem o elo de baixo, pontas crescendo da frente para trás (w14b: 2,5 / 10 / 17 u)
    // (crítico w14b: a barra 5 × 17 de fim reto lia PÁ/remo de perfil e BOTA/"L" no 3/4 — "essa pá no final da ponta das
    // asas está feia", dono, Cocórak) → cada pena termina num LOSANGO 3,5 × 2,2 × 3,5 girado +45° no mesmo plano, com o
    // centro na ponta da barra (metade de cima dentro dela; 2,2 de espessura = 0,1 u para dentro de cada face larga, nada
    // coplanar); a pena 1 é só o losango, na quina de baixo-frente do elo do meio; barras 7,5 e 14,5 u para fora do elo.
    // As pontas caem na diagonal da ficha: (z ~−1; y ~16), (z ~5; y ~10), (z ~11; y ~4)
    // (crítico w15: as barras de 5 u de largura constante + losango de 90° liam TÁBUA/régua com ponta de lápis, "fraque de
    // 2 abas" no jogo; a ficha tem penas que AFINAM ao longo do comprimento — Estudo 12 §5.6: o triângulo vira DEGRAUS de
    // caixa) → pena = barra 5 + barra 3 centrada (metida 0,5, 0,1 u mais fina de cada lado) + losango 2,5 (mais fino
    // ainda), com a ponta no MESMO lugar medido; a pena 1 é um losango LARANJA ao lado do joelho (a ponta laranja da ficha
    // em |x| 5–7, y 12–16, que fecha o vão coxa-asa por onde aparecia o ouro da cauda)
    const GIRO = A.giro ?? 14;
    const gr = GIRO * Math.PI / 180;
    const PENAS = A.penas ?? [
      // (crítico w16: o losango 3,5 laranja da pena 1 lia DADO/JOELHEIRA, com o lado marrom #9a4a0c) → a pena 1 virou a
      // PLUMA laranja comprida do corpo (abaixo, osso do corpo), na frente da cauda no vão coxa–asa
      null,
      { a: 5, l1: 4, l2: 4.7, bico: 2.5 },
      // (crítico w16: de 3/4 de costas a pena 3 aparecia de QUINA (2,2) = VARA/bengala ao lado do pé) → torção própria em
      // volta do próprio eixo (Rx antes do giro no plano: rot [tw, −s·giro, 0]), a face larga vira para trás-fora
      { a: 10, l1: 9, l2: 6.7, bico: 2.5, tw: A.tw3 ?? 28 },
    ];
    PENAS.forEach((P, k) => {
      if (!P) return;
      const { a, l1, l2, bico } = P, tw = s * (P.tw ?? 0);
      const nome = `pena_${l}_${k + 1}`;
      // (w14b: abrindo para FORA (−8) a pena de trás, comprida, virava VARA espetada de costas em |x| 17–21; as costas da
      // ficha têm as pontas da capa VOLTANDO para dentro, |x| 12–14 em y 4–6) → +6, para dentro
      G(nome, `antebraco_${l}`, [s * (X0 + UR), YB, ZF], [TORCE, 0, s * (P.abre ?? A.abre ?? 6)]);
      const tomP = k % 2 ? 1 : 0;
      const pv = [s * (X0 + UR), YB + 0.8, ZF + a + 2.5];
      const barra = (u0, u1, larg, esp, nomeC) => {
        const [x0, x1] = bx(u0, u1);
        const pinta = (vista, X, Y, Z, f) => {
          const L = local(nomeC, X, Y, Z); if (!L) return undefined;
          if (f === "up") return ["pasa", tomP];
          if (f === "down") return ["pasa", tomP + 1];
          return ["pasa", tomP + 1];
        };
        K.CP(nome, [x0, YB + 0.8 - esp / 2, ZF + a + 2.5 - larg / 2], [x1 - x0, esp, larg], { pinta, volume: "auto", ovoEsc: 1.4, k1: 0.45, semTracos: true },
          { nome: nomeC, rot: [tw, -s * GIRO, 0], pivo: pv });
      };
      if (l1 > 0) barra(UR - 2.5, UR + l1, 5, 2.4, `${nome}_ponta`);
      if (l2 > 0) barra(UR + l1 - 0.5, UR + l1 - 0.5 + l2, 3, 2.2, `${nome}_meio`);
      // LOSANGO da ponta: centro no fim da última barra (ou descido ao longo da pena, na pena 1); −s·giro leva a ponta para +z
      const fimU = l2 > 0 ? l1 - 0.5 + l2 : l1 > 0 ? l1 : (P.desce ?? 0);
      const c = [pv[0] + s * fimU * Math.cos(gr), pv[1], pv[2] + fimU * Math.sin(gr)];
      const pb = `${nome}_bico`, eb = l2 > 0 ? 2.0 : 2.2;
      const pintaB = P.laranja
        ? (vista, X, Y, Z, f) => ["pfogo", f === "down" ? 2 : f === "up" || f === "north" ? 1 : 2, true]
        : (vista, X, Y, Z, f) => ["pasa", tomP + (f === "up" ? 1 : 2)];
      K.CP(nome, [c[0] - bico / 2, YB + 0.8 - eb / 2, c[2] - bico / 2], [bico, eb, bico], { pinta: pintaB, volume: "auto", ovoEsc: 1.4, k1: 0.45, semTracos: true },
        { nome: pb, rot: [tw, -s * (GIRO + 45), 0], pivo: c });
    });
  }
  // PLUMA LARANJA da beira de dentro (ficha: UMA pena dourado-laranja comprida do quadril até abaixo do joelho, ponta para
  // baixo, #f8b040 com sombra #d07828; crítico w16: o losango 3,5 da pena 1 lia DADO/joelheira e o vão coxa–asa mostrava o
  // ouro e o roxo da cauda de frente) → no osso do CORPO (coordenadas do mundo na pose): barra 3 × 9 × 2 de y 21,5 a
  // 12,5 em |x| 5,2–8,2, z 1–3 (atrás da canela, z ≤ 0,4; na frente dos cordões, z ≥ 5), com a face larga para a frente,
  // e um losango 2,5 (girado 45° na frente) na ponta. Cores da ficha: frente e cima #f8b040, a parte de baixo #f0a038,
  // 1 px #d07828 na beira de dentro; o LADO no tom de luz (o motor escurece o lado: lado mais claro que a frente)
  Object.assign(PC.RAMPA, { ppluma: ["#ffc860", "#f8b040", "#f0a038", "#d07828", "#a85a1c"].map(hx) });
  // (crítico w17: em z 1–3 a pluma ficava ATRÁS da pena 2 e da canela: de frente só 1–1,4 u de cunha MOSTARDA, fora da
  // glowmask) → na FRENTE da pena 2 (z −2,6..−0,6), |x| 6–9,5 (a canela vai até 5,9), barra 3,5, ponta 8° para FORA como a
  // ficha, y 13–23; na glowmask (sessao_v80, regra pena_*_1_). Visto de frente por raio (VISTO_FRENTE): y 13 3,25 u ·
  // y 15/17 3,5 · y 19 2,0 · y 21 1,0 (acima de y 19 o elo do meio da asa fica na frente). Colisão 0
  const PL = A.pluma ?? { x0: 6.0, x1: 9.5, y0: 13, y1: 23, z0: -2.6, z1: -0.6, bico: 2.5, rz: -8 };
  // (crítico w18: em peça, a pluma de perfil virava PALITO amarelo de 2 × 10 u na frente da coxa e de frente LÂMINA de 3,5 u;
  // na ficha de perfil ela NÃO existe — a capa cobre; "detalhe é pintura, não peça") → as 4 peças saíram (A.plumaPeca
  // liga de novo, só para consulta); a pluma é PINTURA na beira da frente do elo do meio e da pena 2 (penaFaixa, acima)
  for (const s of (A.plumaPeca ? [-1, 1] : [])) {
    const l = s < 0 ? "d" : "e";
    const plumaP = (f, i, j, w, h) => {
      if (f === "east" || f === "west") return tom("ppluma", 0);
      if (f === "up") return tom("ppluma", 1);
      if (f === "down" || f === "south") return tom("ppluma", 2);
      const dentro = s > 0 ? i === 0 : i === w - 1;
      if (dentro) return tom("ppluma", 3);
      return tom("ppluma", j >= Math.round(h * 2 / 3) ? 2 : 1);
    };
    const bicoP = (f, i, j, w, h) => tom("ppluma", f === "east" || f === "west" ? 0 : f === "north" || f === "up" ? 1 : 2);
    G(`pluma_${l}`, "corpo", [s * (PL.x0 + PL.x1) / 2, PL.y1, (PL.z0 + PL.z1) / 2], [0, 0, s * (PL.rz ?? 0)]);
    const xa = s > 0 ? PL.x0 : -PL.x1;
    C(`pluma_${l}`, [xa, PL.y0, PL.z0], [PL.x1 - PL.x0, PL.y1 - PL.y0, PL.z1 - PL.z0], plumaP, { nome: `pena_${l}_1_barra` });
    const cx = s * (PL.x0 + PL.x1) / 2, b = PL.bico, eb = PL.z1 - PL.z0 - 0.2;
    C(`pluma_${l}`, [cx - b / 2, PL.y0 - b / 2, PL.z0 + 0.1], [b, b, eb], bicoP,
      { nome: `pena_${l}_1_bico`, rot: [0, 0, 45], pivo: [cx, PL.y0, (PL.z0 + PL.z1) / 2] });
  }
  // GARRA DOURADA da asa (crítico w8: o cubo 3 × 3,5 lia DADO/botão e as 2 unhas retas embaixo PREGADOR/bigode; na
  // ficha é um DEDO comprido inclinado com nós e a unha grande sai do TOPO e curva para a frente e para baixo em foice)
  // → DEDO 2 × 5 × 2,5 inclinado ~20° (topo para dentro), raiz metida na beira da asa, 2 nós pintados e topo claro;
  // unha grande em 2 segmentos do topo-frente (raiz para a frente, ponta 50° para baixo e 20° para dentro); unha pequena
  // do nó do meio, para baixo e para dentro
  const rotDe = (d) => { const n = Math.hypot(...d), [dx, dy, dz] = d.map(v => v / n);
    return [-Math.asin(dz) * 180 / Math.PI, 0, Math.atan2(dx, dy) * 180 / Math.PI]; };
  const fim = (bb, d, L) => { const n = Math.hypot(...d); return bb.map((v, q) => v + d[q] / n * L); };
  const SEGc = (osso, base, dir, L, w, d, nome, pint) => C(osso, [base[0] - w / 2, base[1], base[2] - d / 2], [w, L, d], pint, { nome, rot: rotDe(dir), pivo: base });
  const dedo = (f, i, j, w, h) => {
    if (f === "up") return tom("pouro", 0.2);
    if (f === "down") return tom("pouro", 2.2);
    if (j === Math.round(h / 3) || j === Math.round(2 * h / 3)) return tom("pouro", 2);   // nós
    return tom("pouro", f === "north" ? 0.2 : 0.4);   // (crítico w12: o dedo lia CARAMELO — mais claro)
  };
  // (w11: faces claras liam CUBOS; w12: a linha clara de 1 px numa face de 1–2 texels virou FAIXA atravessada = pilha)
  // → degradê ao LONGO do comprimento (j = 0 na ponta da peça): raiz tom 1 em cima/fora e 2 nos lados; ponta 2 → 3,4
  const unhaRaiz = (f, i, j, w, h) => tom("punha", f === "up" || f === "north" ? 1 : 2);
  const unhaTom = (t) => (f, i, j, w, h) => tom("punha", t);   // (crítico w13: tampa clara na raiz lia CABEÇA DE PREGO → tom só)
  const unhaPonta = (f, i, j, w, h) => tom("punha", f === "up" ? 3.4 : f === "down" ? 2 : 2 + 1.4 * (1 - j / Math.max(1, h - 1)));
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`mao_${l}`, "peito", [s * 5.5, 28.5, -7.5]);
    // (w9: as unhas na frente do dedo o TAPAVAM de frente — 2 blocos cinza grandes; o ouro sumia) → dedo mais largo
    // (2,6) e as unhas saindo do TOPO pelo lado de DENTRO, a grande curvando para dentro e para baixo ao lado do dedo, a
    // pequena do nó do meio, por dentro: de frente o ouro aparece inteiro por fora e a foice escura por dentro
    const b0 = [s * 5.8, 28.2, -7.4], d0 = [-s * 0.36, 1, -0.28];
    SEGc(`mao_${l}`, b0, d0, 5, 2.6, 2.6, `mao_${l}`, dedo);
    const topo = fim(b0, d0, 4.4), meio = fim(b0, d0, 2.4);
    // (crítico w10: as unhas de seção constante desciam paralelas ao dedo = 3 BARRAS / dedos de luva no 3/4) → FOICE: a
    // raiz 2 × 2 sai do topo para dentro e para a frente quase na horizontal, a ponta 1,5 × 1,5 × 3 vira para baixo e para
    // trás, de volta ao peito; a pequena sai do nó do meio para a frente e para baixo a 45°; brilho só na curva de fora
    // (crítico w12: unhas de 1,5 × 2–3 liam PILHAS/dado — a garra lê pelo COMPRIMENTO, como a do Cocórion aprovado 2,6:1)
    // → raiz 1,8 × 2 SOBE do topo pelo lado de dentro (o arco por cima do nó); ponta 1,4 × 4,5 cai no plano da frente até
    // y ≤ 27; a pequena 1,4 × 3 sai do nó de baixo, 1 u atrás, para a frente e para baixo
    if ((window.GARRA || "B") === "A") {   // DONO (29/11): "Prefiro a B" — a foice em 3 elos é o padrão
      // OPÇÃO A (w13 com a raiz toda escura): unha reta — lê garra simples, não foice
      const u0 = [topo[0] - s * 0.4, topo[1] - 0.4, topo[2] - 0.6], du0 = [-s * 0.5, 0.6, -0.6];
      SEGc(`mao_${l}`, u0, du0, 2, 1.8, 1.8, `garra_${l}_1`, unhaTom(2));
      SEGc(`mao_${l}`, fim(u0, du0, 1.7), [-s * 0.25, -1, 0.1], 4.5, 1.4, 1.4, `garra_${l}_1b`, unhaPonta);
      const baixo = fim(b0, d0, 1.4);
      SEGc(`mao_${l}`, [baixo[0] - s * 0.6, baixo[1], baixo[2] - 0.4], [-s * 0.2, -0.7, -0.7], 3, 1.4, 1.4, `garra_${l}_2`, unhaPonta);
    } else {
      // OPÇÃO B: FOICE em 3 elos sólidos como o chifre (2 → 1,7 → 1,5, cada um ~50° do anterior): sobe para dentro, passa por
      // cima do nó e a ponta volta para baixo e para o dedo; escura, mais escura na ponta; a pequena em 2 elos curvando de volta
      let p = [topo[0] - s * 0.4, topo[1] - 0.6, topo[2] - 0.7];
      const ELOS = [[[-s * 0.4, 0.8, -0.45], 1.9, 2, 2], [[-s * 0.75, -0.15, -0.65], 1.9, 1.7, 2.6], [[s * 0.2, -1, -0.15], 2.4, 1.5, 3.2]];
      ELOS.forEach(([d, L, w, t], q) => { SEGc(`mao_${l}`, p, d, L, w, w, `garra_${l}_${q === 0 ? "1" : q === 1 ? "1b" : "1c"}`, unhaTom(t)); p = fim(p, d, L - 0.35); });
      const baixo = fim(b0, d0, 1.6);
      let q2 = [baixo[0] - s * 0.6, baixo[1], baixo[2] - 0.5];
      const d1 = [-s * 0.5, -0.35, -0.8];
      SEGc(`mao_${l}`, q2, d1, 1.7, 1.6, 1.6, `garra_${l}_2`, unhaTom(2.4));
      SEGc(`mao_${l}`, fim(q2, d1, 1.4), [s * 0.1, -1, 0.15], 1.8, 1.5, 1.5, `garra_${l}_2b`, unhaTom(3.2));
    }
  }

  // LEQUE DA ASA ABERTA (briga, an6 — crítico an5, "opção C"; o mesmo recurso do leque do Cocórak aprovado, osso
  // asa_X_ponta com escala 0 fora da briga). A asa-capa aprovada é placa + 2 pontas: aberta, lia "braço segurando pano";
  // a ficha EM RINHA tem penas compridas ALÉM da garra e o DOURADO debaixo do braço. → 1 PLANO no osso "leque_e" (pulso
  // da asa esquerda), no plano da placa, 0,1 u fora da face de DENTRO do elo do meio; escala 0 no idle, walk e dor (o
  // modelo parado fica idêntico ao aprovado). Desenho nas coordenadas do próprio plano: a = além do pulso (−10 = cotovelo),
  // b = do bordo do braço para a beira de trás
  if (window.LEQUE_BRIGA ?? true) {
    // an8 (crítico an7: a beira de cima ficava RETA na altura do ombro = bandeira; o forro dourado era um QUADRADO de
    // papelão; as secundárias 2 riscas em pé = cortina) → na briga o ombro sobe (posição) e o antebraço fica 45° acima da
    // horizontal: o ARCO vem do desenho — primárias saindo do pulso a 12° / 35° / 60° da linha do braço (no mundo ~+33°,
    // +10°, −15°, a de cima clara e as de baixo para o vinho), 4 secundárias em leque saindo do forro do antebraço a 100° …
    // 135° (no mundo −55° … −90°, junto do corpo); cada pena afina até 1 px nos últimos 4 u com V vazio entre as pontas;
    // uma massa até 60 % (sem dedos)
    // an9 (crítico an8: o leque solto do corpo lia ESPANADOR num cabo, metade do tamanho da ficha) → a asa aberta INTEIRA
    // vira este plano, do ombro à ponta, desenhado pela PROJEÇÃO do quadro EM RINHA da ficha no ângulo dela (d34) —
    // leque_ficha.js; o plano cobre a = −35…60 e b = −25…45 (acima do bordo também); o desenho abaixo fica de reserva
    const A0 = window.LEQUE_A0 ?? 35, AL = window.LEQUE_AL ?? 75, BN = window.LEQUE_BN ?? 25, BW = window.LEQUE_BW ?? 45, UR = (A.semBaixo ?? true) ? 19.5 : 24.5;
    G("leque_e", "antebraco_e", [X0 + UR, YB, ZF], [TORCE, 0, 0]);
    Object.assign(PC.RAMPA, { pcoberta: ["#ffc23a", "#f9ac22", "#ea9214", "#c8700e", "#9c520a"].map(hx) });   // ouro mais saturado (a foto dava S 63 = papelão)
    // [a0, b0, ângulo, comprimento, rampa, tom]
    const PENAS = [[0, 2, 12, 40, "pasa", 0], [0, 6, 35, 33, "pasa", 1], [0, 10, 60, 26, "pasa", 2],
      [-2, 10, 100, 19, "pasa", 3], [-5.5, 10, 112, 18, "pvinho", 1], [-9, 10, 124, 17, "pasa", 3], [-12, 10, 135, 15, "pvinho", 1]];
    const meia = (t, L) => t > L - 1.33 ? 0.5 : t > L - 2.66 ? 1.5 : t > L - 4 ? 2.5 : t < 0.6 * L ? 3.5 - (t / (0.6 * L)) * 0.5 : 3;
    const pena = (a, b) => {
      for (let k = 0; k < PENAS.length; k++) {
        const [a0, b0, ang, L, rp, tt] = PENAS[k], r = ang * Math.PI / 180;
        const t = (a - a0) * Math.cos(r) + (b - b0) * Math.sin(r), d = -(a - a0) * Math.sin(r) + (b - b0) * Math.cos(r);
        if (t < -1 || t > L) continue;
        let hw = meia(Math.max(0, t), L);
        const ult = k === 2 || k === PENAS.length - 1;
        if (t < 0.6 * L && !ult) hw += 2.4 * (t / (0.6 * L)) + 0.6;   // enche o vão até a próxima (uma massa)
        if (Math.abs(d) <= hw) return [rp, (d > hw - 1 && !ult) ? tt + 1.5 : tt];
      }
      return null;
    };
    // FORRO DOURADO (crítico an7): faixa do cotovelo até 10 u além do pulso, funda 12 u no cotovelo afinando para 6 na
    // ponta, a beira em DENTES 4 × 7 de ponta fina (1 px), 1 px escuro só de um lado; os dentes de fora TOMBAM ~35° para as
    // primárias; nenhum trecho reto na divisa
    const coberta = (a, b) => {
      if (a < -10 || a > 10) return null;
      const D = 12 - (a + 10) * 0.3;                         // fundura da faixa (até a ponta dos dentes)
      if (b < D - 7) return ["pcoberta", 0];                 // a faixa cheia acima dos dentes
      const tomba = a > 0 ? Math.tan(35 * Math.PI / 180) * (b - (D - 7)) : 0;   // os de fora tombam para as primárias
      const q = a - tomba + 10, k = Math.floor(q / 4), p = q - k * 4;           // posição dentro do dente (0..4)
      const fundo = (b - (D - 7)) / 7;                       // 0 na raiz do dente, 1 na ponta
      const meio = 2 * (1 - fundo);                          // meia-largura que afina até a ponta
      if (b > D || Math.abs(p - 2) > meio) return null;
      return ["pcoberta", p - 2 > meio - 1 ? 3 : (k % 2 ? 1 : 0)];
    };
    const desenho = (a, b, ouro) => {
      const cb = coberta(a, b); if (cb) return ouro ? cb : ["pasa", 2];
      const pn = pena(a, b); if (pn) return pn;
      if (a < 0 && a > -12 && b < 10) return ["pasa", 2];   // forro vermelho ao longo do antebraço
      return null;
    };
    // an7: PLACA de 0,1 u (crítico an6: no plano o GeckoLib mostra a MESMA textura atrás e o dourado aparecia de costas —
    // a ficha tem o lado de fora vermelho) → face de baixo (a de dentro, que vai para a frente) com o desenho e o ouro, face
    // de cima no mesmo recorte só em vermelho; as beiras transparentes. Medido no T: na face de cima i = 0 na ponta de fora
    // e j = 0 no bordo do braço; na de baixo o j corre ao contrário (LEQUE_MAPA)
    const MAPA = window.LEQUE_MAPA || { up: (i, j, w, h) => [AL - 0.5 - i, j + 0.5 - BN], down: (i, j, w, h) => [AL - 0.5 - i, h - j - 0.5 - BN] };
    const pinta = window.LEQUE_PINTA || ((f, i, j, w, h) => {
      if (f !== "up" && f !== "down") return null;
      const [a, b] = MAPA[f](i, j, w, h);
      const r = desenho(a, b, f === "down");
      return r ? tom(r[0], r[1]) : null;
    });
    C("leque_e", [X0 + UR - A0, YB - 0.7, ZF - BN], [A0 + AL, 0.1, BN + BW], (f, i, j, w, h) => pinta(f, i, j, w, h), { nome: "leque_e_penas" });
  }
  return Cube.all.length;
};
"ok";
