// Cocórrego #002 (molde do Pirococó r57) — biblioteca de construção e pintura que roda DENTRO do Blockbench (eval_code).
// Coordenadas escritas na convenção do arquivo Bedrock (x negativo = lado direito "_d" da criatura, +rx joga a
// parte de baixo para trás); C()/G() convertem para o espaço do Blockbench (x invertido, rx e ry com sinal trocado).
// Cada cubo guarda o seu "pintor" (face, i, j, w, h) -> [r,g,b] | null; PC.pintar() pinta a textura do template.
window.PC = (() => {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R0 = {
    // COCÓRAK #004 v45 — RECEITA DO ESTUDO 2 (pintura do Cobblemon): base = cor da ficha 6 % mais escura e 7 % mais
    // saturada, passo de luz 5,8 %, giro de matiz 4° por passo (luz → amarelo, sombra → vermelho/roxo). Antes (v20–v44): rampas de 5 tons com o tom 2 = a cor AMOSTRADA na paleta da ficha
    // (estudo 2: passo de luz ~6 %, luz puxa para o amarelo, sombra para o vermelho/roxo). Prefixo "k" para não
    // colidir com as rampas antigas do mesmo nome mais abaixo (em objeto JS a última chave vence).
    // COCÓRION #005 v80 (27/11): rampas medidas na ficha 005_cocorion_ficha_galetario_v2 (k-means por material),
    // base ~6 % mais escura e ~7 % mais saturada; sombra do branco puxa para o lilás da ficha (#b397b5), nunca cinza
    // PIROCOCÓ #001 v120 (28/11 noite, DO ZERO pela ficha galetário v3 "O galo-fênix"): rampas p* medidas na ficha pela v80–v91
    // PIROCOCÓ #001 v80 (27/11, do zero pelo método do Cocórak v80): rampas pela paleta da ficha
    // 001_pirococo_ficha_galetario_v3 (quadrados medidos), base 6 % mais escura e 7 % mais saturada, a luz girando 4° por
    // passo para o amarelo e a sombra para o vermelho/roxo (Estudo 2)
    // v90 (27/11): o creme #ffe9c0 saía bege-cinza na frente (o motor multiplica a frente por 0,8: 204,186,154) → creme
    // mais saturado, como o kcreme aprovado do Cocórak (#fce3b2), puxado para o pêssego da ficha (#fde5c2)
    pcreme: ["#fff2d8", "#fee2b8", "#f8cf9a", "#ebb47c", "#d6965f"],      // peito e rosto; sombra quente, nunca cinza
    pouro: ["#ffcf55", "#fdb23e", "#f59526", "#e57712", "#c95c08"],       // chifres, gotas da cauda, garras, bico (ficha #fdb23e) (r12: mais laranja — na luz da frente o amarelo virava MOSTARDA e casava com o olho)
    pverm: ["#df4339", "#d62324", "#bb1f2a", "#9e1a2c", "#80152b"],       // asas (ficha #c22631)
    // v90 (27/11): o corpo por baixo das asas na ficha é AMEIXA escuro (barriga #3c1728, coxa #602136–#74263a, asa por
    // dentro #86253e–#a02845); a rampa antiga (#a42e30) era vermelho-tijolo e lia outra cor
    pvinho: ["#a8324c", "#8a2a44", "#6c2239", "#521a2e", "#381222"],      // corpo, coxas e asa por dentro (ficha, medido 27/11)
    proxo: ["#7c2d55", "#65254a", "#4f1c3d", "#35132b", "#1c0a18"],       // cabelo (ficha #522040)
    // cabelo (27/11): a "proxo" com o volume e o lado escurecido pelo motor lia quase PRETO; a ficha tem o cabelo ameixa
    // com luz magenta (#8a3672) e sombra #3a1630 → rampa mais clara e mais magenta
    pcabelo: ["#a8457f", "#8a3670", "#6e2a5c", "#531f48", "#3a1532"],
    plilas: ["#a766c1", "#9350b9", "#7d43a7", "#65398e", "#4f2f76"],      // armadura roxa e contas (ficha #844bae)
    // v90: a prata #d1cde1 × 0,8 do motor lia CINZA de chumbo; a ficha é prata lilás clara (#dcd6ef, sombra #a9a3cf)
    pprata: ["#f0ecfa", "#dcd6ef", "#c3bde0", "#a9a3cf", "#8f89bb"],      // elmo e bordas da armadura
    pbronze: ["#e5a96a", "#e19050", "#dc7436", "#cd5823", "#af411e"],     // penas laranja de baixo da asa (ficha #da804a)
    pmarrom: ["#835440", "#6e4336", "#5a342c", "#432420", "#2c1615"],     // canelas e pés
    pescuro: ["#52303b", "#3f252f", "#2c1a22", "#160d12", "#0e0709"],     // unhas, pupila, contorno do olho
    polho: ["#fff02a", "#fedb24", "#fdc506", "#e09e01", "#bd7a01"],       // olho amarelo (r12: mais puro, separado do ouro)
    pcrista: ["#ec6556", "#e9403a", "#e61f26", "#cc1629", "#ad132d"],     // crista e barbela
    // PIROCOCÓ #001 v110 (28/11, ficha nova 001_pirococo_ficha_v4_mago "mago da chama tríplice"): rampas medidas na ficha
    // (peito #cf2e38 / #e72d31, asa #792a57, ombreira #ac85d5, pernas #e08c1c, bico #f8b230, rosto #fdd8b3, chama
    // #f68324 → #fcd741); base ~6 % mais escura e ~7 % mais saturada, sombra puxando para o vinho/roxo
    fverm: ["#ff6a42", "#ff4040", "#d42c32", "#a0202c", "#6c1626"],      // corpo, pescoço, coxas, cabeça, raiz das chamas
    froxo: ["#a2427a", "#843166", "#682552", "#4d1b40", "#33122d"],      // asas (ameixa)
    flilas: ["#ede0f6", "#cdb0ea", "#ab8bd6", "#8a68b8", "#644a8e"],     // ombreiras (lilás metálico)
    fouro: ["#ffd24a", "#fbae2c", "#e3881c", "#b45f14", "#7a3e0c"],      // pernas, mãos, garras das mãos
    fbico: ["#ffd060", "#ffb83a", "#f09a20", "#c87010", "#8c4a08"],      // (crítico r2: H37 da ficha #f8b038; o tom 0 antigo H48 lia mostarda)
    fbicoOld: ["#ffd848", "#ffb424", "#f39414", "#c96a0e", "#8c4608"],      // bico, gema (28/11 reestudo: amarelo-limão de lado lia OLIVA; a ficha é dourado-laranja #f8b137)
    fcreme: ["#ffe6c6", "#ffd8b0", "#f0b88c", "#d89c70", "#b07850"],   // (crítico r6: a ponta "tom 0" não aparecia — 3º tom claro de verdade)     // rosto (28/11 noite, crítico: o creme lia cáqui → pêssego da ficha #fddbbc, sombra alaranjada)
    fmasc: ["#7a2038", "#5e1a30", "#4a1428", "#36101e", "#220a14"],      // máscara bordô do olho (ficha: sobrancelha + pálpebra + faixa)
    fcarm: ["#f87080", "#e8404f", "#d82a3c", "#a81c30", "#5a1020"],      // barbelas carmim (ficha #df2e42)
    fameixa: ["#c0648f", "#a04a78", "#843c64", "#683050", "#4a2238"],    // faixa roxa da cara (crítico r2: ficha #553549, ameixa, não preto)
    fchama: ["#fff04a", "#ffd338", "#ff9a24", "#f86a24", "#e04a22"],     // ponta das chamas: 0 = amarelo da ponta → 4 = laranja-vermelho
    fescuro: ["#6e4a62", "#4c2a44", "#371a32", "#250f22", "#170914"],    // garras dos pés, pupila, máscara do olho
    folho: ["#fff04a", "#ffd61a", "#f6b412", "#d48a0a", "#9c5c06"],      // olho amarelo
    cbranco: ["#fdf6fa", "#f2e5ef", "#ddcbdc", "#bfa6c0", "#9a7f9e"],     // penas brancas (ficha #f4e4f0 / sombra #b397b5)
    cverde: ["#5e9a5c", "#3c7d42", "#2c6a35", "#1d5227", "#123a1c"],      // braços, ombros, laterais, penas de trás (ficha #317139 / #1d4f26)
    camarelo: ["#ffd84e", "#fcc21c", "#f2a905", "#cc8104", "#9e5d06"],    // pernas e bico (ficha #fab703 / #c67b02)
    cverm: ["#ff5a4c", "#ef2f2a", "#cf1f1e", "#a01617", "#6c1013"],       // faixa e cicatrizes (ficha #f92f2c / #8f1211)
    ccreme: ["#fffaea", "#f8ecd2", "#ead6b4", "#cdb08e", "#a88a6e"],      // penas-lâmina e garras das mãos (ficha #f9efdb)
    cescuro: ["#6a5a6c", "#4d4250", "#383040", "#25202b", "#16121a"],     // garras dos pés, pupila, contorno do olho
    colho: ["#9be86a", "#5fcb3c", "#3db12c", "#2a8420", "#1a5a16"],       // olho verde (ficha #3db12c)
    // cicatriz da treliça do peito: o traço fino vermelho da ficha, visto a 1 px/u, pesa como um vermelho-rosado
    ccicatriz: ["#ffb4ac", "#f88a84", "#e8625e", "#c04440", "#8e2e2c"],
    kcreme: ["#fff3d6", "#fce3b2", "#f3cf91", "#e2b574", "#c99556"],      // v80: creme QUENTE (ficha #fae0b1); sombra alaranjada, nunca cinza (Estudo 12)
    kouro: ["#f5d98b", "#f6c96c", "#f8b54d", "#e99a3d", "#d88031"],       // corpo, asas, cauda: claro → ocre (ficha #f6c16f / #eda347 / #c67831)
    kverm: ["#c93626", "#b5221d", "#9f161a", "#7c1b25", "#5c1d28"],       // crista e barbela (ficha #b42126)
    kmarrom: ["#a85e3d", "#974a31", "#843727", "#652f28", "#492826"],     // pernas (ficha #964635)
    kamarelo: ["#efd042", "#f1be22", "#eca50a", "#c28116", "#9c641e"],    // bico, olho, garras (ficha #fdb619)
    kroxo: ["#643378", "#502766", "#3c1d53", "#291a38", "#191421"],       // marcas tribais e máscara (ficha #4d2a66)
    kescuro: ["#4a3048", "#3a2438", "#2a1a2a", "#1e121e", "#140c14"],     // pupila e contorno do olho

    // COCÓRREGO: rampas de 5 tons montadas sobre a PALETA OFICIAL da ficha (quadrados medidos): marinho #192a50,
    // azul #1e52b1, azul claro #82b3ea, branco #f1eeec, ouro #fdae17, laranja #f9621d — o tom 2 é o da ficha; a
    // luz anda para o amarelo/claro e a sombra para o vermelho/roxo (mudança de matiz).
    laranja: ["#ffa04a", "#ff7c2c", "#f9621d", "#d24711", "#9c300d"],
    marinho: ["#3d5590", "#2a3f6e", "#192a50", "#111d3b", "#0b1328"],
    azul: ["#5288e2", "#356ccd", "#1e52b1", "#173f8c", "#102c66"],
    azulclaro: ["#d2e6fb", "#aacdf4", "#82b3ea", "#6194d4", "#4772b2"],
    branco: ["#fbf9f6", "#f1eeec", "#d8dbe6", "#b1b9cc", "#8892aa"],
    ouroc: ["#ffe27c", "#ffc63c", "#fdae17", "#d98611", "#a6600c"],
    pretoc: ["#55556a", "#3a3a4c", "#272734", "#191923", "#0f0f16"],
    // (rampas do Pirococó mantidas: os pintores prontos da lib usam "prata"/"ouro"/"verm")
    verm: ["#f24a3a", "#de2026", "#b5131f", "#870b1c", "#5c0718"],
    chama: ["#f6553f", "#e42a2a", "#bd1622", "#8f0d1f", "#63081a"],
    creme: ["#fff0d2", "#ffdfb4", "#f4c597", "#d9a07a", "#b2785e"],
    roxo: ["#cf7fd4", "#b254b8", "#93399b", "#6c2674", "#481749"],
    // r50 (veredito Cobblemon): prata FOSCA — o topo #ffffff era o ponto mais claro do modelo e puxava o olho mais
    // que o rosto; rampa 1 passo mais fechada, o tom 2 continua na prata medida da ficha (#D6C4D5)
    prata: ["#ece5ee", "#ddd0de", "#cdbccf", "#a991aa", "#7d6680"],
    ouro: ["#ffe66b", "#ffc93a", "#f5a51c", "#cf760e", "#9c4c0a"],
    rubi: ["#f08af0", "#e440ea", "#dc26e4", "#8a069e", "#5a0478"],      // gema da testa: cristal violeta-magenta da ficha
    violeta: ["#f08af0", "#e440ea", "#dc26e4", "#8a069e", "#5a0478"],   // gema do peito e losangos da cauda (mesmo cristal)
    peito: ["#fff2dc", "#fee2bf", "#e6b991", "#c9966e", "#a8765a"],     // creme do peito (pêssego da ficha, medido)
    cauda: ["#ffd84a", "#ffc21e", "#f08a12", "#d9640c", "#a8440a"],     // ouro da cauda (ficha: R≈250, B≤45)
    // faces de baixo da cauda: âmbar (o amarelo claro, escurecido pela luz, virava OLIVA; a sombra do ouro na ficha
    // é laranja, #E69412)
    ambar: ["#ffb62c", "#ffa01a", "#ee7f10", "#cf5c0a", "#9c3f08"],
    olho: ["#fffaf0", "#ff4f3a", "#c0182a", "#3a0a1c", "#1c0410"],
  };
  const RAMPA = {};
  for (const k in R0) RAMPA[k] = R0[k].map(hex);
  const tom = (r, i) => RAMPA[r][Math.max(0, Math.min(4, Math.round(i)))];
  let SEM = 0;
  function hsh(...a) {
    let v = (2166136261 ^ Math.imul(SEM, 16777619)) >>> 0;
    for (const x of a) v = Math.imul((v ^ (x | 0)) >>> 0, 16777619) >>> 0;
    return v % 100;
  }
  function mosq(t, f, i, j, p = 10) {
    const k = hsh(7, f.charCodeAt(0), i >> 1, (j + ((i >> 1) % 2)) >> 1);
    if (k < p / 2) return t + 1;
    if (k >= 100 - p / 2) return t - 1;
    return t;
  }
  const frente = (f, i, w) => f === "east" ? (i + 0.5) / w : f === "west" ? 1 - (i + 0.5) / w : 0.5;
  const deTras = (f, i, w) => f === "east" ? i : w - 1 - i;

  // ---------------- desenho 2D: formas recortadas (chamas, penas, garras) ----------------
  class Des {
    constructor(w, h) { this.w = w; this.h = h; this.px = new Map(); }
    set(i, j, c) { this.px.set(i + "," + j, c); }
    get(i, j) { return this.px.get(i + "," + j) || null; }
    lingua(raiz, ponta, larg, o = {}) {
      const rampa = o.rampa || "verm", tons = o.tons || [3, 2, 1, 0], perfil = o.perfil || "ponta";
      const sombra = o.sombra ?? 1, filete = o.filete, cobre = o.cobre ?? 0.42, brilho = o.brilho;
      const [x0, y0] = raiz, [x1, y1] = ponta;
      const ctrl = o.ctrl || [(x0 + x1) / 2, (y0 + y1) / 2];
      const N = 48, pts = [];
      for (let k = 0; k <= N; k++) {
        const t = k / N;
        pts.push([(1 - t) ** 2 * x0 + 2 * (1 - t) * t * ctrl[0] + t * t * x1,
                  (1 - t) ** 2 * y0 + 2 * (1 - t) * t * ctrl[1] + t * t * y1, t]);
      }
      const meia = t => {
        if (perfil === "ponta") return larg / 2 * (1 - t) ** 0.8;
        if (perfil === "chama") return larg / 2 * (t < 0.25 ? Math.min(1, 0.55 + t * 1.8) : ((1 - t) / 0.75) ** 0.85);
        if (perfil === "folha") return larg / 2 * Math.max(0, Math.sin(Math.PI * (0.12 + 0.88 * t))) ** 0.8;
        return larg / 2;
      };
      const esq = [], dir = [], tang = [];
      for (let k = 0; k <= N; k++) {
        const a = pts[Math.max(0, k - 1)], b = pts[Math.min(N, k + 1)];
        let tx = b[0] - a[0], ty = b[1] - a[1];
        const n = Math.hypot(tx, ty) || 1; tx /= n; ty /= n;
        tang.push([tx, ty]);
        const m = meia(pts[k][2]);
        esq.push([pts[k][0] - ty * m, pts[k][1] + tx * m]);
        dir.push([pts[k][0] + ty * m, pts[k][1] - tx * m]);
      }
      const SS = 6, cv = document.createElement("canvas");
      cv.width = this.w * SS; cv.height = this.h * SS;
      const cx = cv.getContext("2d");
      cx.fillStyle = "#fff"; cx.beginPath();
      [...esq, ...dir.reverse()].forEach(([x, y], q) => q ? cx.lineTo(x * SS, y * SS) : cx.moveTo(x * SS, y * SS));
      cx.closePath(); cx.fill();
      const im = cx.getImageData(0, 0, cv.width, cv.height).data;
      for (let j = 0; j < this.h; j++) for (let i = 0; i < this.w; i++) {
        let s = 0;
        for (let b = 0; b < SS; b++) for (let a = 0; a < SS; a++) s += im[((j * SS + b) * cv.width + i * SS + a) * 4 + 3];
        if (s / (255 * SS * SS) < cobre) continue;
        const px = i + 0.5, py = j + 0.5;
        let kb = 0, db = 1e9;
        for (let k = 0; k <= N; k++) { const d = (pts[k][0] - px) ** 2 + (pts[k][1] - py) ** 2; if (d < db) { db = d; kb = k; } }
        const [x, y, t] = pts[kb], [tx, ty] = tang[kb];
        const lado = tx * (py - y) - ty * (px - x), dist = Math.sqrt(db);
        let tt = tons[Math.min(tons.length - 1, Math.floor(t * tons.length))];
        const borda = dist > Math.max(0.45, 0.42 * meia(t));
        let cor = null;
        if (borda && lado * sombra > 0) tt += (o.borda ?? 1);
        else if (borda && filete && lado * sombra < 0) cor = tom(filete, t < 0.5 ? 1 : 0);
        else if (brilho && dist < 0.55 && t > 0.2 && t < 0.9) tt -= 1;
        this.set(i, j, cor || tom(rampa, tt));
      }
      return this;
    }
    gema(cx, cy, rx, ry) {
      for (let j = 0; j < this.h; j++) for (let i = 0; i < this.w; i++) {
        const dx = (i + 0.5 - cx) / rx, dy = (j + 0.5 - cy) / ry;
        if (Math.abs(dx) + Math.abs(dy) <= 1.02) {
          let t;
          if (Math.abs(dx) + Math.abs(dy) > 0.72) t = dx + dy > 0 ? 3 : 1;
          else t = (dx < 0.05 && dy < 0.05) ? 0 : 2;
          this.set(i, j, tom("rubi", t));
        }
      }
      return this;
    }
    mapa(linhas, cores) {        // linhas de caracteres; cores: {char: [rampa, tom]}
      linhas.forEach((l, j) => [...l].forEach((ch, i) => { if (cores[ch]) this.set(i, j, tom(...cores[ch])); }));
      return this;
    }
    pintor() { return (f, i, j) => this.get(i, j); }
  }

  // ---------------- construção (convenção Bedrock -> espaço Blockbench) ----------------
  const pintores = new Map(), unica = new Map();
  const achar = n => Group.all.find(g => g.name === n);
  function G(nome, pai, pivo, rot) {
    let g = achar(nome);
    if (g) return g;
    g = new Group({ name: nome, origin: [-pivo[0], pivo[1], pivo[2]],
                    rotation: rot ? [-rot[0], -rot[1], rot[2]] : [0, 0, 0] });
    g.addTo(pai ? achar(pai) : undefined).init();
    return g;
  }
  function C(grupo, de, tam, pintor, o = {}) {
    const g = typeof grupo === "string" ? achar(grupo) : grupo;
    const [x, y, z] = de, [w, h, d] = tam;
    const piv = o.pivo || (o.rot ? [x + w / 2, y + h / 2, z + d / 2] : [-g.origin[0], g.origin[1], g.origin[2]]);
    const c = new Cube({
      name: o.nome || "c", box_uv: false, from: [-(x + w), y, z], to: [-x, y + h, z + d],
      inflate: o.inflate || 0, origin: [-piv[0], piv[1], piv[2]],
      rotation: o.rot ? [-o.rot[0], -o.rot[1], o.rot[2]] : [0, 0, 0],
    });
    if (w === 0 || h === 0 || d === 0) {           // plano: só a face larga (o GeckoLib desenha os dois lados)
      const larga = d === 0 ? "north" : w === 0 ? "east" : "up";
      for (const f in c.faces) if (f !== larga) c.faces[f].texture = null;
      unica.set(c.uuid, larga);
    }
    c.addTo(g).init();
    pintores.set(c.uuid, pintor);
    return c;
  }
  const X = (s, a, b) => [s > 0 ? a : -b, b - a];   // origem e largura de |x| = a até b no lado s

  // ---------------- pintura ----------------
  // r50 (veredito Cobblemon): as aves do Cobblemon têm variação de pixel no corpo inteiro; aqui as bordas e faixas
  // lisas liam "plástico". GRANULADO: depois do pintor, cada texel de uma face grande (≥ 12 texels) de um cubo
  // maciço do corpo vai, com probabilidade p, para o MEIO TOM entre o seu tom e o vizinho (mais claro ou mais escuro).
  // Meio tom (e não tom inteiro, que em 19/11 virou "mancha quadrada") e pixel solto (não bloco 2×2).
  // Fora: cabeça e crista (rosto aprovado; crista em 2 tons lisos), cauda (aprovada), planos recortados, gemas e olho.
  // Cocórrego: granulado em todas as massas grandes (quimono, mangas, gola, calça, cabeça, patas); fora só os
  // detalhes do rosto (olho, bico, barbela, sobrancelha) e os planos recortados
  const GRAO = { p: 18, rampas: ["laranja", "marinho", "azul", "azulclaro", "branco", "ouroc", "verm"], min: 12,
                 fora: /^(olho|bico|barbela|sobrancelha)/ };
  const MEIO = {}, INV = new Map();
  for (const r of GRAO.rampas) {
    MEIO[r] = [];
    for (let k = 0; k < 4; k++) MEIO[r].push(RAMPA[r][k].map((v, c) => Math.round((v + RAMPA[r][k + 1][c]) / 2)));
    RAMPA[r].forEach((cor, k) => { const key = cor.join(","); if (!INV.has(key)) INV.set(key, [r, k]); });
  }
  // r51 (revisor): granulado também na crista (12 %, só cubos maciços: as placas de chama ficam lisas) e mais forte
  // (25 %) nas penas e na capa, as maiores áreas; o resto do corpo fica em 18 %. Devolve a probabilidade (0 = sem).
  const noGrao = c => {
    return 0;   // v6 (estudo 19/11): sem granulado aleatório (lia "lixa")
    if (c.size().some(v => v === 0)) return 0;
    const nomes = [];
    for (let g = c.parent; g && g !== "root" && g.name; g = g.parent) nomes.push(g.name);
    if (GRAO.fora.test(c.name) || nomes.some(n => GRAO.fora.test(n))) return 0;
    if (nomes.includes("crista")) return 12;
    if (/^(manga|quimono|capuz|saia|barra)/.test(c.name)) return 14;   // v17: granulado mais leve (22 % lia "sujo")          // as maiores faces do quimono
    return GRAO.p;
  };
  function grao(cor, idx, f, i, j, p = GRAO.p) {
    const e = INV.get(cor.join(",")); if (!e) return cor;
    const [r, k] = e;
    let v = 2166136261 >>> 0;
    for (const x of [idx, f.charCodeAt(0), f.charCodeAt(1), i, j, 31]) v = Math.imul((v ^ x) >>> 0, 16777619) >>> 0;
    const s = v % 100;
    if (s < p / 2 && k > 0) return MEIO[r][k - 1];                  // meio tom mais claro
    if (s >= 100 - p / 2 && k < 4) return MEIO[r][k];               // meio tom mais escuro
    return cor;
  }
  const NF = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
  function pintar(tex) {
    tex = tex || Texture.all[0];
    const W = tex.width, H = tex.height;
    tex.edit(canvas => {
      const ctx = canvas.getContext("2d");
      const id = ctx.getImageData(0, 0, W, H), dt = id.data;
      let n = 0;
      Cube.all.forEach((c, idx) => {
        const p = pintores.get(c.uuid);
        if (!p) return;
        SEM = idx * 7 + 3;
        const comGrao = noGrao(c);
        // 23/11 (dono: "divisórias entre blocos muito evidentes"): o motor clareia o topo (1,0 contra 0,8 da frente), e
        // cada degrau virava faixa clara. A face que olha para CIMA na pose sai PC.TOPO_F mais escura, mesmo matiz
        // (os tons mais escuros da rampa puxam para o laranja e viravam faixa laranja)
        const m3 = c.mesh ? new THREE.Matrix3().setFromMatrix4(c.mesh.matrixWorld) : null;
        for (const f in c.faces) {
          let fator = 1;
          if (PC.TOPO_F && m3) {
            const nv = new THREE.Vector3(...NF[f]).applyMatrix3(m3).normalize();
            if (nv.y > 0.7) fator = PC.TOPO_F;
            // faces que olham para a frente em peças que ficam ATRÁS do corpo (cauda): o motor as ilumina mais (0,8 contra
            // 0,6 do lado) e liam tira clara entre a asa e o leque — escurecem no mesmo matiz (c.fatorFrente)
            else if (nv.z < -0.7 && c.fatorFrente) fator = c.fatorFrente;
          }
          const fc = c.faces[f];
          if (unica.has(c.uuid) && unica.get(c.uuid) !== f) continue;
          if (fc.texture === null) continue;                       // face removida de um cubo (ex.: fundo da mão): não pinta
          const [u1, v1, u2, v2] = fc.uv;
          const fw = Math.round(Math.abs(u2 - u1)), fh = Math.round(Math.abs(v2 - v1));
          if (!fw || !fh) continue;
          const su = Math.sign(u2 - u1) || 1, sv = Math.sign(v2 - v1) || 1;
          for (let i = 0; i < fw; i++) for (let j = 0; j < fh; j++) {
            let cor = p(f, i, j, fw, fh);
            if (cor && comGrao && fw * fh >= GRAO.min) cor = grao(cor, idx, f, i, j, comGrao);
            if (cor && fator !== 1) cor = cor.map(v => Math.round(v * fator));
            const px = Math.floor(Math.min(u1, u2) + (su > 0 ? i : fw - 1 - i));
            const py = Math.floor(Math.min(v1, v2) + (sv > 0 ? j : fh - 1 - j));
            if (px < 0 || py < 0 || px >= W || py >= H) continue;
            const q = (py * W + px) * 4;
            if (cor) { dt[q] = cor[0]; dt[q + 1] = cor[1]; dt[q + 2] = cor[2]; dt[q + 3] = 255; n++; }
            else dt[q + 3] = 0;
          }
        }
      });
      ctx.putImageData(id, 0, 0);
      PC.ultimo = n;
    }, { no_undo: true });
    Canvas.updateAll();
    return PC.ultimo;
  }

  // ---------------- v6: sombreamento por volume ----------------
  // dth: tom contínuo v -> tom inteiro; perto do meio entre dois tons, pontilha (pixel sim, pixel não, por hash):
  // faixas largas de tom com transição pontilhada, como nas texturas do Cobblemon (nada de granulado solto)
  // v18d: pontilhado só na faixa de transição entre dois tons (35–65 %), sorteado por um ruído branco de boa
  // qualidade (seno): manchas orgânicas como nas texturas do Cobblemon. O hash antigo desenhava "labirintos" e a
  // matriz de Bayer virava xadrez.
  const ruido = (i, j, k) => { const x = Math.sin(i * 12.9898 + j * 78.233 + k * 37.719) * 43758.5453; return x - Math.floor(x); };
  const dth = (v, i, j, k = 0) => {
    const f = v - Math.floor(v), t = Math.floor(v);
    if (f >= 0.65) return t + 1;
    if (f <= 0.35) return t;
    return ruido(i, j, k + SEM) < (f - 0.35) / 0.3 ? t + 1 : t;
  };
  const sv = (r, v, i, j, k = 0) => tom(r, dth(v, i, j, k));
  // volume: face de cima 1 tom mais clara, de baixo 1 mais escura; nas laterais o tom desce de (base − amp) em cima
  // para (base + amp) embaixo. Com o.y0/o.y1/o.topo (y do mundo) o degradê é contínuo entre peças empilhadas.
  const volume = (r, base = 2, amp = 0.9, o = {}) => (f, i, j, w, h) => {
    if (f === "up") return sv(r, base - 1 + (o.cimaEsc || 0), i, j);
    if (f === "down") return tom(r, base + 1.6);
    let u = (j + 0.5) / h;
    if (o.topo !== undefined) u = (o.y1 - (o.topo - j - 0.5)) / (o.y1 - o.y0);
    let v = base - amp + 2 * amp * u;
    if (f === "south") v += (o.tras ?? 0.4);
    return sv(r, v, i, j);
  };

  // ---------------- pintores ----------------
  const faces = (mapa, outro) => (f, i, j, w, h) => { const p = mapa[f] ?? outro; return typeof p === "function" ? p(f, i, j, w, h) : p; };
  const liso = (r, t) => () => tom(r, t);
  const vol = (r, base = 2, p = 10) => (f, i, j, w, h) => {
    let t = base;
    if (f === "up") t = base - 1; else if (f === "down") t = base + 1;
    else if (j === 0 && h > 2) t = base - 1; else if (j === h - 1 && h > 3) t = base + 1;
    return tom(r, mosq(t, f, i, j, p));
  };
  const prata = (f, i, j, w, h) => {
    if (f === "up") return tom("prata", 1);
    if (f === "down") return tom("prata", 3);
    if (j === 0) return tom("prata", 0);
    if (j === h - 1 && h > 2) return tom("prata", 3);
    if ((i + j) % 6 === 0 && h > 2) return tom("prata", 0);
    return tom("prata", j < h / 2 ? 1 : 2);
  };
  const ouro = (f, i, j, w, h) => {
    if (f === "up") return tom("ouro", 0);
    if (f === "down") return tom("ouro", 3);
    if (j === 0) return tom("ouro", 1);
    return tom("ouro", (j < h - 1 || h < 3) ? 2 : 3);
  };
  const LARGS = [4, 3, 4, 5, 3, 4, 4, 3, 5, 4];
  function coluna(ii, desl = 0) {
    let x = ii + desl, k = 0;
    for (;;) { const L = LARGS[k % LARGS.length]; if (x < L) return [k, x, L]; x -= L; k++; }
  }
  const penasLongas = (rampa, grandes, o = {}) => (f, i, j, w, h) => {
    const base = o.base ?? 2;
    if (!grandes.includes(f)) {
      if (f === "up") return tom(o.topo || rampa, base - 1);
      if (f === "down") return tom(rampa, base + 1);
      return tom(rampa, mosq(base + (j % 4 === 3 ? 1 : 0), f, i, j));
    }
    const ii = (f === "east" || f === "west") ? deTras(f, i, w) : (f === "south" ? i : w - 1 - i);
    const [k, c, L] = coluna(ii, o.desl || 0);
    const fim = h - 1 - (k * 2) % 3;
    let r = rampa;
    if (o.topo && j < 3 + (k % 2) * 2) r = o.topo;
    let t;
    if (c === 0) {
      t = base - 1;
      if (o.filete && k % 2 === 0 && r === rampa && j > 0 && j < fim - 1) return tom(o.filete, j < h * 0.6 ? 1 : 2);
    } else if (c === L - 1) t = base + 1; else t = base;
    const meio = Math.abs(c - (L - 1) / 2);
    if (j > fim - meio) t = (j - (fim - meio) < 1.5) ? base + 1 : base;
    return tom(r, mosq(t, f, i, j, 8));
  };
  function franja(w, h, rampa, o = {}) {
    const d = new Des(w, h), comp = o.comp || [1.0, 0.72, 0.86], incl = o.incl ?? -0.8;
    let x = -(o.desl || 0), k = 0;
    while (x < w + 1) {
      const L = LARGS[k % LARGS.length], cx = x + L / 2, Lh = h * comp[k % comp.length];
      d.lingua([cx, -1], [cx + incl, Lh - 0.2], L + (o.extra ?? 0.6),
               { rampa, tons: o.tons || [2, 2, 1, 0], filete: k % 2 === 0 ? o.filete : null, brilho: true });
      x += L; k++;
    }
    return d;
  }

  return { RAMPA, tom, mosq, hsh, frente, deTras, Des, G, C, X, pintar, pintores, faces, liso, vol, prata, ouro, dth, sv, volume,
           penasLongas, franja, coluna, LARGS, achar };
})();
"ok";
