// Cocórak v20 — CAUDA (parte 5/6). Ficha: penacho ENORME que nasce baixo nas costas, sobe até a altura da crista e
// dobra para a frente no alto; dourado com 3 faixas roxas (de trás, o "ovo listrado" da vista de costas é a cauda).
// Corrente de 3 ossos (cauda ▸ cauda2 ▸ cauda3), pivô na base de cada elo, para o balanço do idle:
//   base 16 × 16 × 14 (y 15–31) ▸ meio 20 × 22 × 20 (y 26–48, o bojo) ▸ alto 16 × 12 × 18 (y 46–58) + ponta 12 × 6 × 12
//   (y 56–62) dobrando para a frente. As pontas das penas entram na pintura (esboço: só as massas e as faixas).
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  // faixas roxas em y do mundo (antes dos giros) — 3 faixas de 4 u, como na ficha
  const FAIXAS = [[24, 28], [38, 42], [52, 56]];
  // v21 — revisor (cauda 4/10) e dono ("a cauda está sem forma"): as 4 caixas retas liam BOLO/torre. Agora uma
  // CORRENTE de 3 elos girados (como os ossos de cauda do Cobblemon): a base inclina para trás, o meio sobe e o alto
  // DOBRA PARA A FRENTE — o leque em foice da ficha de perfil. Cada elo tem 1 faixa roxa na altura do meio dele
  // (y local): com os giros, as faixas ficam curvas.
  const FX = { cauda_base: [27, 30.5], cauda_meio: [42, 46], cauda_alto: [57, 60] };
  // v23 — revisor: "cortes visíveis entre os elos": um degradê só para a cauda inteira (y 15–66) e as mesmas penas
  // v25 — revisor (cauda 5 no jogo: "pilha de tijolos com faixas retas"): (1) mechas LONGAS e estreitas (12 × 5, as
  // penas do penacho) em vez das fileiras de 7; (2) de LADO, no lugar da faixa reta, o REDEMOINHO tribal da ficha de
  // perfil: um traço grosso (3–4 u) que sobe de trás para a frente e enrola em gancho no alto do elo (traço por
  // pontos, raio variável, borda dura); (3) de trás/da frente, a faixa vira ARCO (sobe 1,5 no meio, 4 u no meio e 3
  // nas pontas), como as faixas curvas da ficha de costas.
  // v30 — revisor: faixas da cauda grossas (4–5 px): raio +0,5 em todo o traço
  // v37 — revisor: sem o arco do leque a cauda perdeu o roxo; as faixas dos elos viram LARGAS (5–6 px; raio +0,8)
  // v41 — revisor: os anéis perderam peso; traço ~6 px (raio +0,9), miolo 1 px
  const TRACO = {   // [z, y, raio] em coordenadas do elo antes dos giros (z: frente → trás)
    cauda_base: [[12, 23, 3.2], [16, 25.5, 3.9], [20, 25.8, 4.1], [24, 28, 3.9], [25.5, 31, 3.4]],
    cauda_meio: [[10.0, 37, 3.2], [16.0, 39.5, 3.9], [22.0, 41, 4.2], [27.0, 43, 4.2], [29.0, 46, 4.1], [28.0, 49.2, 3.9], [24.5, 50.6, 3.7], [21.3, 48.8, 3.6], [22.6, 46.2, 3.4]],
    cauda_alto: [[9.0, 54, 3.1], [15.0, 56, 3.7], [21.0, 57.5, 4.0], [24.4, 60, 3.8], [22.6, 62.3, 3.6], [19.6, 61.2, 3.4], [20.4, 59, 3.2]],
  };
  // v40 — revisor (detalhe "CAUDA"): o roxo lia MANCHA maciça; a ficha tem traço com MIOLO claro. O traço vira anel:
  // roxo entre 1 u do eixo e a borda, miolo dourado claro de ~2 px no eixo (onde o traço tem ≥ 2,2 de raio), contorno escuro
  const mede = (P, z, y) => {
    let dentro = false, miolo = false;
    for (let k = 0; k + 1 < P.length; k++) {
      const [az, ay, ar] = P[k], [bz, by, br] = P[k + 1], dz = bz - az, dy = by - ay;
      const t = Math.max(0, Math.min(1, ((z - az) * dz + (y - ay) * dy) / (dz * dz + dy * dy)));
      const d = Math.hypot(z - az - t * dz, y - ay - t * dy), r = ar + t * (br - ar);
      if (d <= r) { dentro = true; if (d < 0.55 && r >= 2.2) miolo = true; }
    }
    return { dentro, miolo };
  };
  const noTraco = (P) => (z, y) => { const m = mede(P, z, y); return m.dentro && !m.miolo; };
  const MIOLO = {}; for (const n in TRACO) MIOLO[n] = (z, y) => mede(TRACO[n], z, y).miolo;
  const LADO = {}; for (const n in TRACO) LADO[n] = K.marca(noTraco(TRACO[n]));
  const arco = (nome) => (x, y) => {
    const [a, b] = FX[nome], m = Math.min(1, Math.abs(x) / 10), yc = (a + b) / 2 + 1.5 * (1 - m * m), meia = 2 - 0.5 * m;
    return y >= yc - meia && y < yc + meia;
  };
  const ATRAS = {}; for (const n in FX) ATRAS[n] = K.marca(arco(n));
  const massa = (nome, de, tam, base = 2) => K.penas("kouro", de, tam, { y0: 15, y1: 68, topo: 68, base: 1.7, amp: 1.6, passo: 12, largura: 5,
    extra: (f, x, y, z) => {
      if (f === "up" && (nome === "cauda_alto" || nome === "cauda_ponta")) return tom("kouro", 1);   // v39 — revisor: a tampa de cima lia quadrado achatado; clara como a beira do leque
      if (f === "up" || f === "down") return null;
      if (f === "east" || f === "west") {
        if (MIOLO[nome] && MIOLO[nome](z, y)) return tom("kouro", 1);
        const r = LADO[nome] ? LADO[nome](z, y) : null; if (r) return r;
        // v31 — revisor (detalhe "CAUDA" da ficha): borda CLARA de 3 px no arco de fora (trás e topo de cada elo) e
        // 2 px de sombra logo para dentro: lê penas do leque em camadas
        // v38 — revisor ("quinas dos elos como tijolos por trás do leque"): a borda clara da v31 EMOLDURAVA cada caixa;
        // tirada dos elos (a beira clara fica só no leque)
        // v32 — revisor + detalhe "CAUDA": riscas finas das penas saindo da base (z 8, y 14) e abrindo em leque
        // v35 — revisor: as riscas finas (v32) liam "hieróglifo" no jogo; a ficha tem POUCAS faixas largas — tiradas
        return null;
      }
      return ATRAS[nome] ? ATRAS[nome](x, y) : null;
    } });
  const M = (osso, nome, de, tam, base) => C(osso, de, tam, massa(nome, de, tam, base), { nome });
  G("cauda", "corpo", [0, 22, 14], [-15, 0, 0]);   // v21 b: −30° deixava a cauda baixa (topo 59; ficha 64)
  M("cauda", "cauda_base", [-9, 20, 10], [18, 16, 16], 2);   // v28: cortar 4 u atrás (revisor) baixou o perfil 0,710 → 0,703 — desfeito   // v22: 24 → 18 → 10 (revisor) lia PIRÂMIDE de costas; a ficha de costas é um OVAL: 18 → 22 → 14 → 6
  G("cauda2", "cauda", [0, 36, 18], [-5, 0, 0]);
  M("cauda2", "cauda_meio", [-11, 32, 7], [22, 22, 26], 2);   // v27: 30 de fundo (revisor) deixava o perfil comprido demais (proporção 1,09 × ficha 1,00; perfil 0,698 → 0,681) — desfeito   // v23: sobrepõe 4 u na base; 26 de fundo. v24: subir +4 (revisor) fazia a cauda aparecer POR CIMA da cabeça de frente — a ficha de frente não mostra; mantida a altura
  G("cauda3", "cauda2", [0, 54, 19], [55, 0, 0]);   // v24 — revisor: o leque sobe acima da cabeça e DOBRA sobre as costas (+55°)
  M("cauda3", "cauda_alto", [-7, 50, 6], [14, 14, 22], 1.6);   // v27: empurrar 5 u para trás SUBIA o elo (giro de 55°): a franja ia a y 76, acima da crista, e de frente a cauda aparecia por cima da cabeça (frente 0,786 → 0,732) — desfeito   // v24: 22 de fundo (a curva cheia), mesma altura
  C("cauda3", [-4, 63, 7], [8, 4, 13], massa("cauda_ponta", [-4, 63, 7], [8, 4, 13], 1.4), { nome: "cauda_ponta", rot: [20, 0, 0], pivo: [0, 63, 13] });   // v29 — revisor: a ponta do topo vira para a cabeça (+20° no script = dobra para a frente, como o +55° do elo) sem subir
  // franja de penas de LADO (plano x = 0) em cada bloco: o contorno do penacho em pontas, 3 u além da caixa atrás e
  // em cima (de trás e de frente fica de quina: não aparece)
  // v28 — revisor (cauda 5,3: "tira reta; a ficha é um leque OVAL que abaula atrás no meio"): a franja de trás do
  // elo do meio sai até 5 + 4 u no meio da altura (seno), como o arco convexo da ficha de perfil; em cima/embaixo fica 5
  const franja = (de, tam, bojo = 0) => (f, i, j, w, h) => {
    const z = de[2] + (w - 1 - i) + 0.5, y = de[1] + h - j - 0.5;     // z de trás, y do mundo
    const dz = z - (de[2] + tam[2]), dy = y - (de[1] + tam[1]);       // >0 = além da caixa (atrás / em cima)
    const fora = Math.max(dz, dy);
    if (fora <= 0) return tom("kouro", 2);
    const u = dz > dy ? y : z, dente = Math.abs(((u % 5) + 5) % 5 - 2.5) / 2.5;   // 0 no bico da pena
    const curto = Math.floor(u / 5) % 2 ? 0.6 : 1;                                // v29: dentes alternam 3 e 5 u
    const lim = dz > dy && bojo ? 5 + bojo * Math.sin(Math.PI * Math.min(1, Math.max(0, (y - de[1]) / tam[1]))) : 5;
    if (fora > lim * curto * (1 - dente)) return null;   // v24: 6 u espetava acima da crista; 5 u
    return tom("kouro", dente < 0.4 ? 1 : 3);
  };
  // v44 — dono ("muitos elementos"): as franjas das caixas e a foice saem; o LEQUE já faz a borda de penas
  if (false) for (const [osso, de, tam, bojo] of [["cauda", [0, 20, 10], [0, 16, 16], 3], ["cauda2", [0, 32, 7], [0, 22, 26], 4], ["cauda3", [0, 50, 6], [0, 14, 22], 0]]   /* v29: abaular o alto (revisor) levava a franja a y 73 (crista 68) — desfeito */)
    C(osso, [0, de[1], de[2]], [0, tam[1] + 5, tam[2] + 5 + bojo], franja(de, tam, bojo), { nome: `${osso}_franja` });
  // v22: PONTA EM FOICE (plano de lado no alto do último elo): lâmina curva e afiada subindo e virando para a frente
  const foice = new PC.Des(14, 12);
  foice.lingua([11, 11.5], [1, 0.6], 6, { rampa: "kouro", tons: [3, 2, 1, 1], sombra: 1, perfil: "ponta", ctrl: [10, 3] });
  // v44: sem a foice (o leque cobre)
  // v33 — LEQUE (dono liberou geometria nova; revisor: "só uma peça de leque resolve"). A ficha de perfil é um leque
  // OVAL e cheio, com o topo na altura da crista e o arco de trás redondo; as caixas da corrente deixam o topo e o
  // arco de fora em quina. O leque é feito de 3 PLANOS DE LADO (x −4,5 / 0 / 4,5): de frente e de costas ficam de
  // quina (não aparecem por cima da cabeça, o problema das caixas) e no perfil/3/4 enchem o oval. Oval no mundo:
  // centro z 30, y 44, semi-eixos 22 × 25 (z 8–52: não passa do comprimento atual; topo cortado em y 69), dentes de
  // 4/2,4 u alternados na beira, a base de trás sobe (onde sobrava vermelho no perfil). Osso próprio "leque" com o
  // mesmo balanço do osso "cauda".
  G("leque", "corpo", [0, 22, 14]);
  // v34: a FOLHA (base estreita, topo afilado para a frente — revisor) tirava largura do alto do perfil (a ficha tem o
  // alto da cauda LARGO): perfil 0,729 → 0,726 — volta a oval da v33 (versão folha em historico/v34_parte_cauda_folha.js)
  const EL = { zc: 29, yc: 43, az: 20, ay: 23 };   // v33 c: topo em y 66 (abaixo da crista 67,7): com o balanço do idle o leque aparecia de frente como fatia acima da cabeça   // v33 b: 22 → 20 (proporção do perfil 1,07 × ficha 1,00)
  const medeLeque = (z, y, esc) => {
    const dz = (z - EL.zc) / (EL.az * esc), dy = (y - EL.yc) / (EL.ay * esc);
    const rho = Math.hypot(dz, dy), th = Math.atan2(dy, dz) * 180 / Math.PI;
    const k = (th + 360) / 10, p = k - Math.floor(k), dente = Math.abs(p - 0.5) * 2;
    const fundo = (Math.floor(k) % 2 ? 2.4 : 4) / (EL.az * esc);
    return { rho, th, lim: 1 - fundo * dente };
  };
  const noLeque = (z, y, esc) => {
    if (y > 66 || y < 18 + 0.35 * Math.max(0, z - 10)) return false;
    const m = medeLeque(z, y, esc); return m.rho < m.lim;
  };
  const roxoLeque = K.marca((z, y) => { const m = medeLeque(z, y, 1); return m.rho > 0.62 && m.rho < 0.75 && m.th > -25 && m.th < 100; });
  const pintaLeque = (de, esc) => (f, i, j, w, h) => {
    const z = de[2] + (w - 1 - i) + 0.5, y = de[1] + h - j - 0.5;
    if (!noLeque(z, y, esc)) return null;
    const m = medeLeque(z, y, esc), e = (m.lim - m.rho) * EL.az * esc;      // ~distância à beira (u)
    // v36 — revisor: o arco roxo do leque aparecia em PEDAÇOS curtos em volta das caixas ("hieróglifo"); ficam só os 3
    // redemoinhos longos dos elos. Sombra de contato de 2 u onde o leque encontra o dorso (beira de baixo, recortada)
    if (y < 20 + 0.35 * Math.max(0, z - 10)) return tom("kouro", 4);
    if (e < 2.5) return tom("kouro", 1);                                     // beira clara das penas
    if (e < 3.5) return tom("kouro", 3);
    const rr = Math.hypot(z - 10, y - 20), tb = Math.atan2(y - 20, z - 10) * 180 / Math.PI, kk = tb / 8;
    // v35: sem riscas no leque (só a beira clara e o arco roxo)
    const v = 0.9 + 1.6 * Math.min(1, Math.max(0, (68 - y) / 53)) + (esc < 1 ? 0.4 : 0);
    return K.mecha("kouro", v, rr, tb * 0.6, i, j, 12, 5);
  };
  for (const [x, esc, n] of [[0, 1, "meio"], [-4.5, 0.93, "d"], [4.5, 0.93, "e"]])
    C("leque", [x, 17, 6], [0, 53, 48], pintaLeque([x, 17, 6], esc), { nome: `leque_${n}` });
  return Cube.all.length;
};
"ok";
