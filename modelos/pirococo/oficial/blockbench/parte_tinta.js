// Cocórak #004 v20 (ficha nova, 22/11) — TINTA do esboço (cores lisas por material, modo econômico) e os PIVÔS
// compartilhados por todas as partes. Carregar antes das partes: RECARREGAR(['tinta', ...]).
// Altura 64 u = 3,5 blocos (densidade 1,14, faixa dos corpulentos do Cobblemon). Frente = −z; x negativo = lado
// direito ("_d"), na convenção Bedrock de PC.C/PC.G.
window.PARTE_tinta = () => {
  const { tom } = PC;
  const q = v => Math.max(0, Math.min(4, Math.round(v)));
  const K = window.K = {};
  // pivôs (juntas)
  K.PIV = {
    corpo: [0, 14, 0], pescoco: [0, 37, -6], cabeca: [0, 43, -11], crista: [0, 55, -11],
    asa: [17, 43, -1],   /* v48 — dono: a asa começa no TOPO do ombro (era y 38) */   // v21: pivô NA lateral do corpo (antes x 19 por fora: a asa ficava solta) cauda: [0, 20, 13], cauda2: [0, 30, 22], cauda3: [0, 45, 27],
    coxa: [14, 16, 0],   /* v33: coxa grande e à mostra */ canela: [12, 8, 0], pe: [12, 3, -1],
  };
  // volume liso: cima 1 tom mais claro, baixo 1 mais escuro, costas 1 mais escuras; última linha das laterais escurece
  K.liso = (r, base = 2) => (f, i, j, w, h) => {
    if (f === "up") return tom(r, q(base - 1));
    if (f === "down") return tom(r, q(base + 1));
    if (j >= h - 1 && h > 3) return tom(r, q(base + 1));
    return tom(r, q(base + (f === "south" ? 1 : 0)));
  };
  // desenho por linhas de caracteres em qualquer face (cada char → [rampa, tom]); "." = transparente
  K.mapa = (linhas, cores, fundo) => (f, i, j, w, h) => {
    const L = linhas[Math.floor(j * linhas.length / h)] || "";
    const ch = L[Math.floor(i * L.length / w)];
    if (ch && cores[ch]) return tom(...cores[ch]);
    return fundo ? fundo(f, i, j, w, h) : null;
  };
  // pena em plano (Des.lingua): raiz 1 tom mais escura, ponta clara
  K.pena = (rampa, w, h, base = 1, perfil = "folha") => {
    const d = new PC.Des(w, h);
    d.lingua([w / 2, 0.3], [w / 2, h - 0.4], w * 0.98, { rampa, tons: [q(base + 1), q(base), q(base - 1), q(base - 1)], sombra: 1, perfil, cobre: 0.38 });
    return d.pintor();
  };
  // franja de pontas em V na beira de baixo de um plano (penas que caem): n pontas
  K.franja = (rampa, w, h, base = 1, n = 3) => (f, i, j) => {
    const L = w / n, k = (i + 0.5) % L, meio = Math.abs(k - L / 2) / (L / 2);   // 0 no bico da ponta, 1 na divisa
    const ponta = Math.floor((i + 0.5) / L), alt = [0.5, 1, 0.75][ponta % 3];   // v39 — revisor: dentes irregulares (2, 4, 3)
    const fundoPonta = Math.round((h - 1) * alt) - Math.floor(meio * Math.min((h - 1) * alt, L * 0.9));
    if (j > fundoPonta) return null;
    return tom(rampa, q(base));   // v45 — estudo 2 §1.3: sem contorno escuro automático na beira do recorte
  };
  // ---------------- PINTURA (fase 2, depois do "segue" do esboço, 22/11) ----------------
  // PENAS: fileiras de mechas pontudas (ponta para baixo), desencontradas a cada fileira; a ponta da mecha de cima
  // pega luz, logo embaixo dela 1 linha de sombra; VOLUME pelo y do MUNDO (o.y0..o.y1: claro em cima, escuro embaixo,
  // contínuo entre caixas empilhadas), frente um pouco mais clara, lados +0,3, costas +0,6, base +1,4; pontilhado só
  // na passagem entre tons (PC.sv, estudo 2). o.extra(f, x, y, z) → cor ou null (marcas roxas por cima).
  const H = (a, b) => { const x = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453; return x - Math.floor(x); };
  K.penas = (rampa, de, tam, o = {}) => {
    const y0 = o.y0 ?? de[1], y1 = o.y1 ?? (de[1] + tam[1]), base = o.base ?? 1.6, amp = o.amp ?? 1.3;
    const P = o.passo ?? 8, LW = o.largura ?? 8;
    return (f, i, j, w, h) => {
      // posição no mundo do texel (antes dos giros): x/z ao longo da face, y da linha
      let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2, u = i;
      if (f === "north" || f === "south") x = de[0] + i + 0.5;
      if (f === "east" || f === "west") { z = de[2] + (f === "east" ? w - 1 - i : i) + 0.5; u = Math.round(z * 1) + 50; }
      if (f === "up" || f === "down") { x = de[0] + i + 0.5; z = de[2] + j + 0.5; y = f === "up" ? de[1] + tam[1] : de[1]; }
      if (o.extra) { const c = o.extra(f, x, y, z, i, j, w, h); if (c) return c; }
      // v45 — estudo 2 §1.1/§1.6 (luz pintada FRACA, o motor faz o resto): topo +1 tom, frente +1, lados 0,
      // costas −1, base −1 (nunca mais escura: o motor já escurece a base); degradê vertical de ~1,6 tom (≈10 %)
      if (f === "up") return PC.sv(rampa, base - 1, i, j);
      if (f === "down") return tom(rampa, q(base + 1));
      let v = base - 0.8 + 1.6 * Math.min(1, Math.max(0, (y1 - y) / (y1 - y0)));
      v += f === "south" ? 1 : (f === "east" || f === "west") ? 0 : -1;
      // v46 — dono (de frente lia BLOCO): a frente pintada REDONDA — mais clara no meio, 1 tom mais escura nas pontas
      if (f === "north" && o.redondo) v += 1.1 * Math.min(1, Math.pow(Math.abs(x) / o.redondo, 2));
      return K.mecha(rampa, v, (o.topo ?? y1) - y, u, i, j, P, LW);
    };
  };
  // uma mecha: d = distância ao longo da pena (0 = raiz em cima), u = posição de lado; fileiras desencontradas.
  // 1ª pintura (22/11) lia CORTIÇA: o pontilhado caía no corpo todo e as mechas de 5 u viravam ruído. Agora o tom-base
  // é o degradê vertical com pontilhado SÓ na passagem (dth), e a ponta/sombra são ±1 tom INTEIRO, sem pontilhado.
  // v44 — dono: "pintura limpa, como o Tyranitar"; as fileiras de mechas (ponta clara + sombra) em todo o corpo eram
  // ruído no jogo. K.LIMPO = só o tom-base do volume (degradê suave, pontilhado só na passagem).
  K.LIMPO = true;
  K.SEM_CONTORNO = true;   // v45
  K.mecha = (rampa, v, d, u, i, j, P = 7, LW = 7) => {
    const t0 = PC.dth(v, i, j, 1);
    if (K.LIMPO) return tom(rampa, q(t0));
    const k = Math.floor(d / P), t = d - k * P;
    const L = LW + (H(k, 3) > 0.5 ? 1 : 0), c = (((u + k * 3 + Math.floor(H(k, 7) * L)) % L) + L) % L;
    const ponta = Math.max(0, 2.6 * (1 - Math.abs(c + 0.5 - L / 2) / (L / 2)));     // quanto a ponta de cima desce
    if (k > 0 && t < ponta) return tom(rampa, q(t0 - 1));                            // ponta da mecha de cima: luz
    if (k > 0 && t < ponta + 1) return tom(rampa, q(t0 + 1));                        // sombra embaixo da ponta
    return tom(rampa, q(t0));
  };
  // ESCAMAS das pernas: anéis de 2 linhas (claro · escuro) com a frente mais clara e os lados mais escuros
  K.escamas = (rampa, de, tam, o = {}) => (f, i, j, w, h) => {
    if (f === "up") return tom(rampa, 1);
    if (f === "down") return tom(rampa, 3);
    const y = de[1] + tam[1] - j - 0.5, anel = Math.floor(y / 2) % 2;
    let v = (o.base ?? 2) + (anel ? 0.9 : -0.3) + (f === "north" ? -0.3 : f === "south" ? 0.5 : 0.2);   // v25: anéis com mais contraste (revisor: canela lê de longe)
    if (Math.floor(y) % 2 === 0 && anel) v += 0.4;                                     // costura entre anéis
    if (o.aneis && f !== "up" && f !== "down" && Math.floor(y) % o.aneis === 0) return tom(rampa, 4);   // v27: anel escuro de 1 px (canela)
    return PC.sv(rampa, v, i, j, 9);
  };
  // v35: contorno de 1 px em volta de um pintor recortado (pena em plano): texel cheio com vizinho vazio → tom da borda
  K.contorno = (pintor, rampa, t) => (f, i, j, w, h) => {
    const c = pintor(f, i, j, w, h); if (!c) return c;
    if (K.SEM_CONTORNO) return c;   // v45 — estudo 2 §1.3: o Cobblemon não contorna os planos (a borda é a cor da pena)
    const vazio = (a, b) => a < 0 || b < 0 || a >= w || b >= h || !pintor(f, a, b, w, h);
    return vazio(i - 1, j) || vazio(i + 1, j) || vazio(i, j + 1) ? tom(rampa, t) : c;
  };
  // borda dura de uma marca: dentro(x, y) → o texel na borda (vizinho de fora) fica 1 tom mais escuro
  K.marca = (dentro, rampa = "kroxo") => (x, y) => {
    if (!dentro(x, y)) return null;
    const borda = !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
    return tom(rampa, borda ? 2 : 1);   // revisor (23/11): roxo da ficha #4d2a66 = kroxo 1   // v45: borda do roxo só 1 passo (o passo novo é pequeno)
  };
  // PLUMAGEM (23/11, dono: "coloque a plumagem nele, principalmente na região superior"). Estudo 7: pena que faz
  // silhueta = plano, pintura cheia, sem contorno, volume em faixas ao longo da pena. K.babado desenha N penas pontudas
  // num plano: penas = [[centro de lado, meia-largura, comprimento], ...] em unidades do plano; "lado" = índice i,
  // "ao longo" = índice j (0 na raiz). Penas vizinhas alternam meio tom (lê uma por uma), raiz 1 tom na sombra da
  // camada de cima, ponta 1 tom mais clara, beira entre penas meio tom mais escura.
  K.babado = (rampa, penas, o = {}) => (f, i, j, w, h) => {
    const x = i + 0.5, d = j + 0.5; let melhor = -1, bd = 1e9;
    penas.forEach(([cx, hw, len], k) => {
      if (d > len) return;
      const fino = hw * (o.fino ?? 1.8), lim = d > len - fino ? hw * (len - d) / fino : hw, dx = Math.abs(x - cx);
      if (dx <= lim + 0.05 && dx < bd) { bd = dx; melhor = k; }
    });
    if (melhor < 0) return null;
    const [, hw, len] = penas[melhor], base = (o.base ?? 1) + (melhor % 2 ? 0.45 : 0);
    if (d < 1 && o.raiz !== false) return tom(rampa, q(base + 0.9));
    if (d > len - 2) return tom(rampa, q(base - 0.8));
    if (o.beira !== false && bd > hw - 0.9) return tom(rampa, q(base + 0.6));
    return tom(rampa, q(base));
  };
  // troca de eixos para planos deitados/de perfil: lado = j, ao longo = i (ou w − 1 − i)
  K.eixoJ = (pintor, inverte) => (f, i, j, w, h) => pintor(f, j, inverte ? w - 1 - i : i, h, w);
  // v80 — PINTURA POR PROJEÇÃO DA FICHA (23/11). Cada texel vira um ponto do mundo NA POSE ATUAL (idle t = 0, pela
  // matrixWorld do Blockbench); a face olha para a frente → mapa da frente; para trás → costas; para o lado, cima ou
  // baixo → perfil. O mapa (mapas_ficha.js) é a ficha reduzida a 1 px por unidade, nos tons das rampas. Assim o desenho
  // atravessa os blocos sem emenda (Estudo 12: a forma dominante é UMA pintura) e cada vista bate com a ficha.
  const CHP = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJ";
  K.amostra = (vista, u, y) => {
    const m = window.MAPA && window.MAPA[vista]; if (!m) return null;
    const lin = m.ytop - Math.floor(y), r = m.cel[lin], i = Math.floor(u) - m.u0;
    if (!r || i < 0 || i >= r.length || r[i] === ".") return null;
    const pal = window.MAPA.paleta, ent = pal[CHP.indexOf(r[i])];
    if (!ent) return null;   // (v120: caractere do mapa fora da paleta — a asa amostrava a ficha nessa área e quebrava)
    // (23/11) BEIRA DAS MARCAS ROXAS LIMPA: a ficha reduzida a 1 px/u deixava pontinhos roxos soltos e furinhos na beira
    // (serrilhado irregular). Só para o roxo: pontinho solto (≤ 1 vizinho roxo) vira a cor mais comum em volta; furinho
    // cercado (≥ 7 vizinhos roxos) vira roxo. Traço fino (2 vizinhos) fica (Estudo 8: marca de borda dura e limpa)
    let nr = 0; const outras = {};
    for (let dl = -1; dl <= 1; dl++) for (let di = -1; di <= 1; di++) {
      if (!dl && !di) continue;
      const rr = m.cel[lin + dl], ch = rr && rr[i + di];
      if (!ch || ch === ".") continue;
      const e = pal[CHP.indexOf(ch)];
      if (!e) continue;
      if (e[0] === K.MARCA) nr++; else outras[ch] = (outras[ch] || 0) + 1;
    }
    if (ent[0] === K.MARCA && nr <= 1) {   // (≤ 2 apagava traços finos de 1 px — o "2" da barriga perdeu um pedaço)
      const ch = Object.keys(outras).sort((a, b) => outras[b] - outras[a])[0];
      if (ch) return pal[CHP.indexOf(ch)];
    }
    if (ent[0] !== K.MARCA && nr >= 7) return [K.MARCA, 2];
    return ent;
  };
  const LUZ = { up: -0.5, down: 1, north: 0, south: 0.4, east: 0.2, west: 0.2 };   // (antigo, por face local)
  // CONFIGURAÇÃO DE COR DO GALETO (generalizado do Cocórak no Cocórion, 27/11): o que antes estava escrito para o
  // dourado/creme/roxo do Cocórak agora vem daqui
  K.MARCA = "fescuro";                                  // a marca de identidade (limpeza de pontinhos e furinhos na beira)
  K.MARCA_CIMA = null;                                // a marca some das faces de cima? (Cocórak: ["kouro", 1])
  K.DOIS_TONS = ["fverm", "froxo"];                // reduzidos a 2 tons de base (a sombra vem do volume)
  K.TRES_TONS = true;                                 // (28/11 reestudo) vermelho e roxo da ficha em 3 tons: luz, base, sombra
  K.MEIO_VOLUME = ["fescuro", "fbico", "folho", "fchama", "fcreme"];   // levam metade do volume (marcas e detalhes legíveis)
  K.FUNDO = "fverm";                                // cor de fundo padrão quando a ficha não serve
  K.TROCA = {};                                       // cor da ficha → cor da peça (Cocórak: marrom/amarelo do corpo → dourado)
  // cor nas faces de LADO (o motor as escurece a 0,6): [rampa alvo, tom relativo, mistura] — o branco puxa para o tom
  // de cima (lilás claro, nunca cinza), o verde fica mais vivo
  K.QUENTE = { fverm: ["fverm", -1, 0.3], fouro: ["fouro", -1, 0.4], fbico: ["fbico", -1, 0.4], flilas: ["flilas", -1, 0.3], fchama: ["fchama", -1, 0.45], fcreme: ["fcreme", -1, 0.35], folho: ["folho", -1, 0.4] };   // (28/11 reestudo: amarelo/creme de lado liam OLIVA/CINZA)   // (27/11: amarelo das pernas de lado lia barrento)
  K.TOPO = 0;          // (tons a mais no topo: virava faixa laranja; o topo agora escurece no PC.pintar, mesmo matiz)
  PC.TOPO_F = 0.84;    // face de cima na pose: × 0,84 (o motor clareia o topo 1,0 contra 0,8 da frente)
  // PASSAGEM EM TRAÇOS (Estudo 8 §3 e §6.4, Cocórion 27/11 "faça a pintura no estilo que estudamos"): entre dois tons a
  // textura do Cobblemon não é linha de régua nem pontilhado — são TRAÇOS HORIZONTAIS de 2–3 px e pixels soltos, só na
  // faixa de passagem (35–65 % entre os tons); os campos ficam lisos. (O pontilhado por pixel do Cocórak virou granulado.)
  K.TRACOS = K.TRACOS ?? true;
  const hT = (a, b, c) => { const x = Math.sin(a * 12.9898 + b * 78.233 + c * 37.719) * 43758.5453; return x - Math.floor(x); };
  const qT = (v, i, j, f) => {
    if (!K.TRACOS) return q(v);
    const t = Math.floor(v), fr = v - t;
    if (fr <= 0.35) return q(t);
    if (fr >= 0.65) return q(t + 1);
    const L = 2 + ((j * 5 + 1) % 2), seg = Math.floor((i + (j * 7) % L) / L);   // traço de 2 ou 3 px, desencontrado por linha
    return q(hT(seg, j, f.charCodeAt(0)) < (fr - 0.35) / 0.3 ? t + 1 : t);
  };
  K.qT = qT;
  K.proj = (o = {}) => {
    const p = (f, i, j, w, h) => {
      const c = p.cubo, de = p.de, tam = p.tam; if (!c) return null;
      let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2, n = [0, 0, 0];
      if (f === "north") { x = de[0] + i + 0.5; z = de[2]; n = [0, 0, -1]; }
      else if (f === "south") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + tam[2]; n = [0, 0, 1]; }
      else if (f === "east") { x = de[0]; z = de[2] + (w - 1 - i) + 0.5; n = [-1, 0, 0]; }
      else if (f === "west") { x = de[0] + tam[0]; z = de[2] + i + 0.5; n = [1, 0, 0]; }
      // (28/11 reestudo: a correção do v91 nunca tinha vindo para cá — a lib espelha o x nas faces de cima e de baixo; com
      // de + i a asa em T saía pintada de cabeça para baixo e as pontas de pena caíam longe da capa)
      else if (f === "up") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + j + 0.5; y = de[1] + tam[1]; n = [0, 1, 0]; }
      else { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + (h - 1 - j) + 0.5; y = de[1]; n = [0, -1, 0]; }
      const P = new THREE.Vector3(-x, y, z).sub(new THREE.Vector3(c.origin[0], c.origin[1], c.origin[2])).applyMatrix4(c.mesh.matrixWorld);
      const N = new THREE.Vector3(-n[0], n[1], n[2]).applyMatrix3(new THREE.Matrix3().setFromMatrix4(c.mesh.matrixWorld)).normalize();
      const X = -P.x, Y = P.y, Z = P.z, ax = Math.abs(N.x), ay = Math.abs(N.y), az = Math.abs(N.z);
      // face de cima ou de baixo: não existe vista de cima na ficha → mapa da frente na beira (o.cima troca por parte)
      // o.frente: a vista que pinta as faces viradas para a frente (a cauda fica escondida na frente da ficha → perfil)
      let vista = o.vista || (ay > ax && ay > az ? (o.cima || "frente") : az >= ax ? (N.z < 0 ? (o.frente || "frente") : "costas") : "perfil");
      // DIVISÓRIAS SUTIS (dono, 23/11: "as divisórias entre blocos estão muito evidentes de todos os ângulos", como no
      // Braviary/Snorlax/Ursaluna): a face de cima/baixo de um degrau continua a cor da face VERTICAL mais próxima do
      // mesmo bloco (frente, lado ou costas, 0,5 abaixo da beira) — antes copiava a faixa da frente da ficha esticada
      // para trás e virava listra clara em cada degrau
      let Ya = Y;
      if (!o.vista && !o.cima && ay > ax && ay > az) {
        if (!p.bb) {
          const g = c.mesh.geometry; g.computeBoundingBox(); const b = g.boundingBox; const bb = { x0: 1e9, x1: -1e9, z0: 1e9, z1: -1e9 };
          for (const a of [b.min.x, b.max.x]) for (const e of [b.min.y, b.max.y]) for (const d of [b.min.z, b.max.z]) {
            const v = new THREE.Vector3(a, e, d).applyMatrix4(c.mesh.matrixWorld);
            bb.x0 = Math.min(bb.x0, -v.x); bb.x1 = Math.max(bb.x1, -v.x); bb.z0 = Math.min(bb.z0, v.z); bb.z1 = Math.max(bb.z1, v.z);
          }
          p.bb = bb;
        }
        const dF = Z - p.bb.z0, dB = p.bb.z1 - Z, dS = Math.min(X - p.bb.x0, p.bb.x1 - X);
        vista = dS < dF && dS < dB ? "perfil" : dF <= dB ? (o.frente || "frente") : "costas";
        Ya = Y - 0.5 * Math.sign(N.y);
      }
      // o.desloca: a peça está noutro lugar que na ficha (ex.: a crista anda com a cabeça) → amostra no lugar da ficha
      // (cabeça, 23/11) o.desloca pode ser por vista ({ frente: [...], perfil: [...] }); o.espelho amostra só um lado da
      // ficha (u = c − |x|: rosto simétrico); o.pinta(vista, X, Y, Z, f) desenha à mão em coordenadas do MUNDO (olho,
      // sobrancelha, marca) e atravessa os blocos sem emenda — devolve [rampa, tom] (com luz), [rampa, tom, true] (fixo)
      // ou undefined (cai na ficha)
      const dsl = (o.desloca && !Array.isArray(o.desloca) ? o.desloca[vista] : o.desloca) || [0, 0, 0];
      const sombra = o.semLuz ? 0 : (N.y > 0.7 ? K.TOPO : N.y < -0.7 ? 1 : N.z > 0.7 ? 0.6 : 0);
      // creme nas faces de LADO: o motor as escurece (0,6) e o creme virava bege-cinza; Estudo 12: a sombra do creme é
      // alaranjada, nunca cinza → no lado, 35 % puxado para o dourado do mesmo tom (mais quente, mesma luz)
      const lado = ax > ay && ax > az;
      const quente = (r, tt) => {
        const c1 = tom(r, tt);
        if (!lado || o.semLuz) return c1;
        // dourado de lado lia BARRENTO (o motor escurece a 0,6): 40 % puxado para o tom de cima, mais claro e limpo
        const qq = K.QUENTE[r]; if (!qq) return c1;
        const c2 = tom(qq[0], tt + qq[1]); return c1.map((v, k) => Math.round(v * (1 - qq[2]) + c2[k] * qq[2]));
      };
      // VOLUME PINTADO (23/11, "melhorar o máximo"; Snorlax/Estudo 12 princípio 4): a peça é pintada como se fosse um OVO
      // (o.volume = { c: centro, r: raios }) iluminado de cima e da frente — cada texel pega a normal do ovo no ponto
      // (não a da face), então a luz corre contínua pelos blocos empilhados: o meio da frente e o alto claros, os lados
      // meio tom, as costas e a barriga de baixo mais escuras. Substitui a sombra por face e o degradê de baixo.
      let vo = null;
      // o.volume "auto" (braços, pernas): o ovo da PRÓPRIA peça na pose (centro e meio-tamanho da caixa no mundo × o.ovoEsc)
      if (o.volume === "auto" && !p.ovo) {
        const g = c.mesh.geometry; g.computeBoundingBox(); const b = g.boundingBox, mn = [1e9, 1e9, 1e9], mx = [-1e9, -1e9, -1e9];
        for (const a of [b.min.x, b.max.x]) for (const e of [b.min.y, b.max.y]) for (const d of [b.min.z, b.max.z]) {
          const v = new THREE.Vector3(a, e, d).applyMatrix4(c.mesh.matrixWorld), w3 = [-v.x, v.y, v.z];
          for (let k = 0; k < 3; k++) { mn[k] = Math.min(mn[k], w3[k]); mx[k] = Math.max(mx[k], w3[k]); }
        }
        const es = o.ovoEsc || 1.5;
        p.ovo = { c: mn.map((a, k) => (a + mx[k]) / 2), r: mn.map((a, k) => Math.max(1, (mx[k] - a) / 2 * es)), k0: o.k0 ?? 0.45, k1: o.k1 ?? 1.0 };
      }
      if (o.volume && !o.semLuz) {
        const E = o.volume === "auto" ? p.ovo : o.volume, dx = (X - E.c[0]) / E.r[0], dy = (Y - E.c[1]) / E.r[1], dz = (Z - E.c[2]) / E.r[2];
        const len = Math.hypot(dx, dy, dz) || 1;
        const lam = (dy / len) * K.LUZ_OVO[1] + (dz / len) * K.LUZ_OVO[2] + (dx / len) * K.LUZ_OVO[0];
        vo = (E.k0 ?? 0.35) - (E.k1 ?? 1.0) * lam;
        // DEGRADÊ VERTICAL EM DEGRAUS (Estudo 8 §2 e §6.2): do alto claro à base escura por TODA a altura da massa, contínuo
        // pelos blocos empilhados (gy = [y do alto, y da base, tons a somar embaixo]); o ovo sozinho deixava a frente chapada
        const gy = E.gy || o.gy;
        if (gy && K.DEGRADE !== false) vo += Math.max(0, Math.min(1, (gy[0] - Y) / (gy[0] - gy[1]))) * gy[2];
      }
      if (o.localPinta) {   // desenho na coordenada da face (emblema, nós dos dedos) que também segue o volume
        const r = o.localPinta(f, i, j, w, h);
        if (r) return quente(r[0], qT(r[1] + (r[2] ? 0 : (vo ?? sombra) * (vo !== null && K.MEIO_VOLUME.includes(r[0]) ? 0.5 : 1)), i, j, f));
      }
      if (o.pinta) {
        const r = o.pinta(vista, X, Y, Z, f);
        // o desenho à mão (olho, sobrancelha, marca) também segue o volume, mas o escuro e o roxo só pela metade
        if (r) return quente(r[0], (r[2] || K.MEIO_VOLUME.includes(r[0]) ? q : (v) => qT(v, i, j, f))(r[1] + (r[2] ? 0 : (vo ?? sombra) * (vo !== null && K.MEIO_VOLUME.includes(r[0]) ? 0.5 : 1))));
      }
      if (o.local) { const r = o.local(f, i, j, w, h, X, Y, Z); if (r) return r; }   // pintura na coordenada da face
      const uX = o.espelho !== undefined ? o.espelho - Math.abs(X) : X;
      let t = K.amostra(vista, vista === "perfil" ? Z + dsl[2] : uX + dsl[0], Ya + dsl[1]);
      // volume (23/11, divisórias sutis): SEM moldura por bloco (antes: quina 1 tom mais escura + linha de cima clara em
      // cada face = cada caixa contornada, a divisória aparecia de todo ângulo). A sombra é UMA regra para o corpo todo,
      // pela direção da face no mundo (sombra, acima): cima 1 tom mais escura (o motor já clareia o topo: assim o
      // degrau some), baixo 1, costas meio. Nos planos de contorno nada (semLuz).
      let vol = vo ?? sombra;
      if (o.borda) vol += o.borda(f, i, j, w, h) || 0;   // ajuste na coordenada da face (ex.: beira da asa contra o corpo)
      if (o.luzExtra && o.luzExtra[f]) vol += o.luzExtra[f];
      // limpeza (comparado ao Snorlax o v80 estava "manchado"): dourado e creme com 3 tons só (0/1 → 1, 2/3 → 2, 4 → 3);
      // faces de cima e de baixo sem marca roxa (a ficha não tem vista de cima: marca no topo era ruído no 3/4)
      // dourado e creme em 2 tons de base (0/1 → 1, 2–4 → 2): a sombra vem do VOLUME (quina, baixo), não de mancha
      // copiada da luz da ficha (lia sujeira); embaixo do corpo (y < 18) +0,6 tom, como a sombra do Snorlax
      // a sombra laranja-escura da ficha cai no marrom das pernas ou no amarelo do bico ao reduzir as cores: no corpo, na
      // asa, na juba e na cauda isso é dourado (o marrom lia como mancha de sujeira)
      if (t && K.TROCA[t[0]] && !(o.so && o.so.includes(t[0]))) t = K.TROCA[t[0]](t);   // cor da ficha que não pertence à peça
      // sombra de baixo (Snorlax): antes +0,6 de uma vez abaixo de y 18 = faixa dura na barriga e na asa (lia divisória);
      // agora sobe aos poucos de y 20 a y 12, com pontilhado só na passagem
      const baixo = o.semLuz || vo !== null ? 0 : Math.max(0, Math.min(1, (20 - Y) / 8));
      if (t && K.DOIS_TONS.includes(t[0])) t = [t[0], (K.TRES_TONS ? (t[1] <= 0 ? 0.4 : t[1] <= 1 ? 1 : t[1] <= 2 ? 2 : 2.8) : (t[1] <= 1 ? 1 : 2)) + baixo];   // (28/11 reestudo: 2 tons apagavam as penas e o brilho da ficha → K.TRES_TONS)
      if (t && t[0] === K.MARCA && ay > ax && ay > az && K.MARCA_CIMA) t = K.MARCA_CIMA;
      if (t && o.tom) t = o.tom(t, X, Y, Z, N) || t;   // ajuste por parte (ex.: divisas das penas da asa)   // pela direção da face NA POSE (a asa em T chama a face de fora de "up")
      if (t && (!o.so || o.so.includes(t[0]))) {
        const vt = vo !== null && K.MEIO_VOLUME.includes(t[0]) ? vol * 0.5 : vol;   // a marca roxa escurece pela metade (fica legível)
        // (o pontilhado na passagem virava granulado no peito inteiro: degraus limpos, a divisa sai em escada de pixel)
        return quente(t[0], baixo > 0 ? PC.dth(t[1] + vt, i, j, 3) : qT(t[1] + vt, i, j, f));
      }
      if (o.transparente) return null;
      // cor de fundo (a ficha ali não tem a cor da peça: ex. a crista vermelha atrás da cabeça na vista de costas) —
      // também recebe o ajuste da peça (penas), senão a face fica lisa
      let tf = [o.rampa || K.FUNDO, o.base ?? 1.5];
      if (o.tom) tf = o.tom(tf, X, Y, Z, N) || tf;
      return quente(tf[0], q(tf[1] + vol));
    };
    return p;
  };
  // luz do volume pintado: de cima e da frente, simétrica (x 0)
  K.LUZ_OVO = (() => { const v = [0, 0.75, -0.66], l = Math.hypot(...v); return v.map(a => a / l); })();
  // os ovos do Cocórak (coordenadas do mundo, pose parada): o TRONCO inteiro (barriga, peito, gola, nuca e as asas
  // fechadas, que ficam na superfície dele) e a CAUDA (a pluma)
  K.OVO_CORPO = { c: [0, 28, -1], r: [21, 22, 19] };
  K.OVO_CAUDA = { c: [0, 40, 32], r: [15, 26, 18] };
  K.OVO_CABECA = { c: [0, 49, -4], r: [11, 8, 10] };   // rosto, bochecha e topo
  // PENAS EM CAMADAS (23/11, Estudo 7/8: no corpo a pena é PINTURA): fileiras desencontradas de penas cuja ponta é um V
  // para baixo; logo abaixo da ponta de cada pena, a de baixo fica 1 tom mais escura (sombra curta) e a ponta da pena,
  // no meio, meio tom mais clara. Coordenadas do MUNDO (atravessa os blocos): a = ao longo da superfície (z no lado,
  // |x| na frente/costas), b = distância para baixo a partir de o.y0. Linhas corridas a cada 4 u liam TÁBUA; aqui só
  // há o V curto da ponta. O roxo da ficha passa por cima. Uso: K.CP(..., { tom: K.penasTom({ y0, fl, fw }) }).
  K.penasTom = (o) => (t, X, Y, Z, N) => {
    if (t[0] === K.MARCA) return t;
    const ax = Math.abs(N.x), ay = Math.abs(N.y), az = Math.abs(N.z);
    if (ay > ax && ay > az) return t;
    if (o.soCostas && !(N.z > 0.5)) return t;   // só nas faces viradas para trás (ex.: o verso do leque da cauda)
    const a = (ax > az ? Z : Math.abs(X)) + (o.da || 0), b = o.y0 - Y;
    if (b < 0.5) return t;
    const fl = o.fl || 6, fw = o.fw || 5, rb = Math.floor(b / fl);
    for (const r of [rb, rb - 1]) {
      if (r < 0) continue;
      const u = (((a + r * fw * 0.5) % fw) + fw) % fw, m = Math.abs(2 * u / fw - 1);   // m: 0 no meio da pena, 1 na beira
      const d = b - (r * fl + fl * (0.5 + 0.5 * (1 - m)));                             // d: abaixo da ponta da pena (V)
      if (d >= 0 && d < 1.1) return [t[0], t[1] + 1];
      if (o.brilho && r === rb && d >= -1 && d < 0 && m < 0.45) return [t[0], Math.max(0, t[1] - 1)];   // (pontinhos claros liam granulado: só com o.brilho)
    }
    return t;
  };
  // cubo pintado por projeção
  K.CP = (osso, de, tam, o = {}, opts = {}) => { const p = K.proj(o); const c = PC.C(osso, de, tam, p, opts); p.cubo = c; p.de = de; p.tam = tam; return c; };
  return 0;
};
"ok";
