// Pirococó #001 v10 (molde do Cocórrego v25 e da Esporocó v12) — biblioteca de construção e pintura que roda DENTRO do Blockbench (eval_code).
// Coordenadas escritas na convenção do arquivo Bedrock (x negativo = lado direito "_d" da criatura, +rx joga a
// parte de baixo para trás); C()/G() convertem para o espaço do Blockbench (x invertido, rx e ry com sinal trocado).
// Cada cubo guarda o seu "pintor" (face, i, j, w, h) -> [r,g,b] | null; PC.pintar() pinta a textura do template.
window.PC = (() => {
  const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const R0 = {
    // PIROCOCÓ #001 (v10, 20/11/2026) — rampas de 5 tons sobre os quadrados da paleta da ficha Galetário v3
    // (medidos): creme #fde3be, ouro #fdb23e, vermelho #c12631, vinho #912d37, ameixa #522040, roxo #834bae,
    // prata #cdcbde, cobre #dd834c; medidos no desenho: pernas #462023, olho #f9bf51. A luz anda para o
    // amarelo/creme e a sombra para o vinho/roxo.
    cre: ["#fff8ea", "#fde3be", "#f2caa0", "#d9a885", "#b5836a"],      // rosto, pescoço, peito (tom 1 = ficha)
    ouro: ["#ffe68c", "#ffcd60", "#fdb23e", "#e08c28", "#b2641c"],     // chifres, bico, garras, gotas da cauda
    verm: ["#ec5050", "#d73a40", "#c12631", "#9c1f31", "#701729"],     // asas, crista, barbela, tufos
    vinho: ["#b8454f", "#a43841", "#912d37", "#72222e", "#521824"],    // penas de baixo, sombra das asas
    ameixa: ["#87406d", "#6d2f58", "#522040", "#3d1731", "#281021"],   // juba, ventre, coxas
    roxo: ["#b98ae0", "#a06cc9", "#834bae", "#663890", "#4b276c"],     // elmo, gola, ombreiras, contas
    prata: ["#f5f4fa", "#e3e2ee", "#cdcbde", "#a8a5c1", "#7f7b9d"],    // aros da armadura
    cobre: ["#f7b07a", "#eb9862", "#dd834c", "#ba6436", "#8c4626"],    // penas de dentro, miolo das gotas
    marrom: ["#7a3e3a", "#5e2c2e", "#462023", "#33171b", "#221013"],   // canelas e pés
    olho: ["#fff6d8", "#f9bf51", "#d98a24", "#392822", "#1c1210"],     // 1 = íris amarela, 3 = pupila
    rubi: ["#f08af0", "#e440ea", "#dc26e4", "#8a069e", "#5a0478"],     // (usado pelo pintor de gema da lib)
    chama: ["#fff3b0", "#ffd25a", "#ff9a2e", "#f0542a", "#c42a1e"],
    alvo: ["#ffffff", "#f4f1ea", "#dcd6cc", "#b9b0a6", "#8f867e"],     // branco do olho (r16): tem de saltar do creme
    iris: ["#fff6b8", "#ffe14d", "#f2a41e", "#b8650f", "#1c1210"],     // olho (r17): amarelo-limão vivo, diferente do ouro do bico    // miolo das gotas da cauda: o ÚNICO brilho (glowmask)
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
  const GRAO = { p: 18, rampas: ["verm"], min: 12,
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
        for (const f in c.faces) {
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

  // ---------------- Pirococó v10: penas ----------------
  // tom da pena pela ALTURA DO MUNDO (contínuo entre peças): vermelho claro no ombro → carmim nas pontas
  // r8: faixa 0,7 → 2,5 (era 1,1 → 3,0: o conjunto lia "vermelho barrento" perto do carmim vivo da ficha)
  const tPena = (y, yA = 29, yB = 4) => 0.7 + Math.max(0, Math.min(1, (yA - y) / (yA - yB))) * 1.8;
  // pena longa de 3 colunas numa face recortada: borda iluminada (c 0), miolo, sombra entre penas (c 2) e ponta clara
  // de 1 px. u = coluna na face, comp = comprimento de cada pena (em linhas), y = altura do mundo da linha.
  // Devolve null fora da pena (transparente). o.cobre: a última pena da lista é a pena cobre de dentro (a partir da
  // linha o.cobre).
  function penaLonga(u, comp, i, j, y, o = {}) {
    const k = Math.floor(u / 3), c = u - 3 * k, L = comp[Math.min(k, comp.length - 1)];
    if (j >= L || (j === L - 1 && c !== 1)) return null;
    let r = "verm", t = tPena(y, o.yA, o.yB) + (o.esc || 0);
    if (o.cobre !== undefined && k === comp.length - 1 && j >= o.cobre) { r = "cobre"; t = 1 + (j - o.cobre) / Math.max(1, L - o.cobre) * 1.6; }
    if (j === L - 1) t -= 0.9;                                        // ponta clara
    else if (c === 2 && j > 2 && j < L - 2) t += 1;                    // sombra entre as penas
    else if (c === 0 && j > 1) t -= 0.5;                              // borda iluminada
    return sv(r, t, i, j, k);
  }
  // penas de cobertura (r4): face LISA (luz na linha de cima) e UMA fileira de pontas redondas de 3 px na borda de
  // baixo, caindo sobre as penas longas (como o ombro da Esporocó). As escamas em grade (r2/r3) liam "tijolo".
  // o.h = altura da faixa de cobertura (em linhas), o.desl = desencontro das pontas
  function coberta(u, j, y, o = {}) {
    const H = o.h || 9, t = Math.round(tPena(y, o.yA, o.yB) + (o.esc || 0));
    if (j < H - 2) return tom("verm", t);
    const c = (((u + (o.desl || 0)) % 3) + 3) % 3, q = j - (H - 2);
    const escuro = q === 0 ? c === 2 : c !== 1;
    return tom("verm", escuro ? t + 1 : t);
  }

  return { RAMPA, tom, mosq, tPena, penaLonga, coberta, hsh, frente, deTras, Des, G, C, X, pintar, pintores, faces, liso, vol, prata, ouro, dth, sv, volume,
           penasLongas, franja, coluna, LARGS, achar };
})();
"ok";
