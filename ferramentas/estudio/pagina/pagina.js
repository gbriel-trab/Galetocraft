/* A página do estudo: o palco com os 40 galetos, as comparações de antes e agora e as grades de poses.
 * Uma tela 3D só, escondida, desenha todos os quadros que estão à vista. Dados: montar.py. Desenho: estudio.js. */
{
const $ = i => document.getElementById(i), E = window.Estudio, RAD = Math.PI / 180;
const CLIPES = {
  Golpes: { golpe_bico: 'Bicada', golpe_espora: 'Esporada', golpe_asa: 'Asada', golpe_garra: 'Patada', golpe_corpo: 'Investida', golpe_cauda: 'Rabada', golpe_pisao: 'Pisão', golpe_marreta: 'Pancada de cima', golpe_estocada: 'Estocada', golpe_giro: 'Pião', golpe_queda: 'Queda do falcão', golpe_pinca: 'Pinça', golpe_sopro: 'Sopro', golpe_arremesso: 'Arremesso', golpe_rajada: 'Rajada', golpe_raio: 'Descarga', golpe_invoca: 'Chamado', golpe_chao: 'Do chão', golpe_voz: 'Grito', apoio_guarda: 'Guarda', apoio_forca: 'Força', apoio_cura: 'Cura', apoio_canto: 'Canto', apoio_praga: 'Provocação', apoio_danca: 'Dança', apoio_foco: 'Foco' },
  Passo: { walk: 'Andar', trote: 'Trotar', corrida: 'Correr', virar: 'Virar no lugar', esvoacar: 'Bater asas' },
  Rinha: { briga: 'Em guarda', esquiva: 'Esquiva', dor: 'Apanhar', dor_forte: 'Apanhar em cheio', vitoria: 'Vitória', desmaio: 'Desmaio', levantar: 'Levantar', apresentacao: 'Apresentação' },
  Vida: { mania: 'A mania dele', idle: 'Parado', exibir: 'Se exibir', cantar: 'Cantar', olhar: 'Olhar em volta', ciscar: 'Ciscar', sacudir: 'Sacudir as penas', dormir: 'Dormir', dancar: 'Dançar' },
  Trabalho: { trabalho_obra: 'Construir', trabalho_mina: 'Minerar', trabalho_plantio: 'Plantar', trabalho_rega: 'Regar', trabalho_fogo: 'Acender o fogo' }
};
const NOME = Object.assign({}, ...Object.values(CLIPES)), SOMADO = new Set(['cantar', 'olhar']), CALMO = new Set(['mania', 'exibir', 'cantar', 'olhar', 'ciscar', 'sacudir', 'levantar', ...Object.keys(CLIPES.Trabalho)]);
/* gesto, quem mostra, o que se vê, instante da foto (s), giro da foto */
const GESTOS = [
  ['golpe_bico', 'morcegalo', 'o corpo vira uma linha e crava'], ['golpe_espora', 'esporacus', 'a voadora do galo'], ['golpe_asa', 'alvorante', 'descarrega do pé até a ponta das penas'], ['golpe_garra', 'ventisco', 'a garra corta de baixo para cima'],
  ['golpe_corpo', 'salambrasa', 'vira projétil e é jogado para trás'], ['golpe_cauda', 'alectarion', 'a cauda chega como chicote'], ['golpe_pisao', 'dunico', 'cai com o peso inteiro'], ['golpe_marreta', 'cocorak', 'ergue as asas e desaba'],
  ['golpe_estocada', 'garnaparte', 'um passo enorme com a asa em espada'], ['golpe_giro', 'espinhoco', 'duas voltas no ar'], ['golpe_queda', 'cocorion', 'para no céu e despenca'], ['golpe_pinca', 'carangoco', 'abre ao máximo e fecha com estalo'],
  ['golpe_sopro', 'cinerim', 'enche o papo e despeja'], ['golpe_arremesso', 'libeloco', 'gira o quadril e solta'], ['golpe_rajada', 'quetzalcoco', 'três batidas de asa'], ['golpe_raio', 'cocorvolt', 'treme com a força e abre o peito'],
  ['golpe_invoca', 'cisnevao', 'puxa o céu para baixo'], ['golpe_chao', 'quartzalo', 'empurra a força por baixo da terra'], ['golpe_voz', 'corvino', 'o canto virado arma'], ['apoio_guarda', 'cabacoco', 'as asas viram escudo'],
  ['apoio_forca', 'faiscoco', 'encolhe tremendo e estoura'], ['apoio_cura', 'renacoco', 'embala de olhos fechados'], ['apoio_canto', 'sirenoco', 'três notas, a última para o céu'], ['apoio_praga', 'karakanto', 'um bote que não acerta ninguém'],
  ['apoio_danca', 'vagalo', 'uma volta na ponta do pé'], ['apoio_foco', 'alectarion', 'recolhe um pé, como garça']];
const BARRAS = [['Gestos de golpe em cada galeto', 2, 16, '', 'de 13 a 21'], ['Movimentos no jogo', 1514, 2249, '', ''], ['Tamanho da passada andando', 21, 28, '%', 'da altura do galeto'], ['Tamanho da passada correndo', 25, 45, '%', 'da altura do galeto'], ['Quanto ele arma antes do golpe de corpo', 6, 11, '%', 'da altura do galeto'], ['Quanto ele avança até bater', 14, 27, '%', 'da altura do galeto']];
const FILMES = [['luta', 'Uma Rinha de verdade, do primeiro golpe à queda'], ['passeio', 'Andar, virar, correr, descer o degrau'], ['bola', 'O Taturico corre virando bola']];
const FONTES = [['Os 12 princípios da animação nos jogos', 'https://www.gamedeveloper.com/production/the-12-principles-of-animation-in-video-games'], ['Antecipação', 'https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-2-anticipation'], ['Acompanhamento e atraso', 'https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-5-follow-through-overlap'], ['Anatomia de um ataque em Dark Souls 3', 'https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3'], ['Sakurai e a parada da batida', 'https://sourcegaming.info/2015/11/11/thoughts-on-hitstop-sakurais-famitsu-column-vol-490-1/'], ['Oito técnicas de parada', 'https://www.gonintendo.com/contents/13581-sakurai-s-latest-game-dev-video-features-8-hit-stop-techniques'], ['Passagem macia em Gears of War', 'https://gdcvault.com/play/1025165/Inertialization-High-Performance-Animation-Transitions'], ['Molas, por t3ssel8r', 'https://www.patreon.com/posts/procedural-video-82487305'], ['A cabeça da codorna andando', 'https://pmc.ncbi.nlm.nih.gov/articles/PMC3987125/'], ['Cabeça e passo das aves', 'https://www.ncbi.nlm.nih.gov/pmc/articles/PMC12162510/'], ['O pescoço das aves', 'https://pmc.ncbi.nlm.nih.gov/articles/PMC7617636'], ['As criaturas voxel de Fugl', 'https://www.gamedeveloper.com/art/art-design-deep-dive-the-gorgeous-voxel-creatures-of-i-fugl-i-'], ['Fresh Animations', 'https://modrinth.com/resourcepack/fresh-animations']];
/* céu, horizonte e chão de cada elemento */
const COR = { Fogo: ['#f7b765', '#ffe6b8', '#e2a45f'], 'Água': ['#79c4dc', '#d9f2f3', '#d9c58e'], Planta: ['#a9d38a', '#edf6cf', '#9cc46a'], Terra: ['#d9a86c', '#f6e2c0', '#c99a62'], Ar: ['#9fd6d8', '#eef8f0', '#b7d9b0'], 'Elétrico': ['#f2c23c', '#fff1bd', '#d8b257'], Gelo: ['#4d8fb8', '#a9d6e6', '#7fb4cd'], 'Escuridão': ['#9a7cc4', '#e4d3f0', '#a58bbd'] };
const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16) / 255), mix = (a, b, k) => a + (b - a) * k, suave = x => { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); };

// ---------------------------------------------------------------- os clipes encolhidos (montar.py)
const sen = u => 1 - Math.cos(u * Math.PI / 2), pot = n => u => u ** n, sai = f => u => 1 - f(1 - u), dois = f => u => u < .5 ? f(u * 2) / 2 : 1 - f((1 - u) * 2) / 2;
const CURVA = [u => u, sen, sai(sen), dois(sen), ...[2, 3, 4].flatMap(n => [pot(n), sai(pot(n)), dois(pot(n))])];
const abre = (v, k) => { let a = 0; return Float32Array.from(v, x => (a += x) / k); };
class Leve {
  constructor(d, ossos) {
    this.duracao = d.d || 1; this.laco = d.l === 1;
    this.o = Object.entries(d.o).map(([i, c]) => [ossos[i], ...['r', 'p', 's'].map((q, k) => c[q] && { t: abre(c[q][0], 1000), v: [1, 2, 3].map(e => abre(c[q][e], [10, 100, 1000][k])), c: c[q][4] })]);
  }
  static canal(c, t, vazio) {
    if (!c) return [vazio, vazio, vazio]; const T = c.t, n = T.length - 1, V = c.v;
    if (!n || t <= T[0]) return V.map(v => v[0]); if (t >= T[n]) return V.map(v => v[n]);
    let a = 0, b = n; while (b - a > 1) { const m = (a + b) >> 1; if (T[m] <= t) a = m; else b = m; }
    let f = (t - T[a]) / (T[b] - T[a] || 1); if (c.c) f = CURVA[c.c[b]](f); return V.map(v => v[a] + (v[b] - v[a]) * f);
  }
  em(t) {
    if (this.laco) t = ((t % this.duracao) + this.duracao) % this.duracao; const P = {};
    for (const [n, r, p, s] of this.o) { const a = Leve.canal(r, t, 0), b = Leve.canal(p, t, 0); P[n] = { r: [-a[0], -a[1], a[2]], p: [-b[0], b[1], b[2]], s: Leve.canal(s, t, 1) }; }
    return P;
  }
}
const ZERO = { r: [0, 0, 0], p: [0, 0, 0], s: [1, 1, 1] };
function misturar(A, B, k) { if (k >= 1) return B; const R = {}; for (const n of new Set([...Object.keys(A), ...Object.keys(B)])) { const a = A[n] || ZERO, b = B[n] || ZERO; R[n] = { r: a.r.map((v, i) => mix(v, b.r[i], k)), p: a.p.map((v, i) => mix(v, b.p[i], k)), s: a.s.map((v, i) => mix(v, b.s[i], k)) }; } return R; }

// ---------------------------------------------------------------- os galetos, buscados quando aparecem
const imagem = u => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = u; });
const pedidos = new Map(), json = u => fetch(u).then(r => { if (!r.ok) throw new Error(u); return r.json(); });
let LISTA = [], POR = {};
function pega(id) {
  if (!pedidos.has(id)) pedidos.set(id, Promise.all([json(`galetos/${id}.json`), imagem(`galetos/${id}.png`), POR[id].brilho ? imagem(`galetos/${id}_glowmask.png`) : null]).then(([d, img, luz]) => {
    const modelo = new E.Modelo(d.geo), ossos = d.geo['minecraft:geometry'][0].bones.map(b => b.name), clipes = {}; for (const n in d.clipes) clipes[n] = new Leve(d.clipes[n], ossos);
    const g = { id, modelo, clipes, img, luz, ossos, era: null, velhos: null }; g.caixa = caixa(g); return g;
  }).catch(e => { pedidos.delete(id); throw e; }));
  return pedidos.get(id);
}
function pegaAntes(g) { return g.pede || (g.pede = json(`antes/${g.id}.json`).then(d => { g.velhos = {}; for (const n in d.clipes) g.velhos[n] = new Leve(d.clipes[n], g.ossos); g.era = d.era; return g; })); }
function caixa(g) {                                                          // o corpo parado, sem os efeitos
  const m = g.modelo, M = m.matrizes(g.clipes.idle.em(0)), lo = [1e9, 0, 1e9], hi = [-1e9, 0, -1e9];
  for (let i = 0; i < m.nVert; i++) { const o = m.vertices[i * 9 + 8] % 256; if (/efeito|magia|particula|nuvem|onda|brilho|rastro|estilhaco|raio|aura|selo|corvo|cisne|gota|po_/.test(m.ossos[o].nome)) continue; const p = E.mPonto(M[o], [m.vertices[i * 9], m.vertices[i * 9 + 1], m.vertices[i * 9 + 2]]); for (let k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], p[k]); hi[k] = Math.max(hi[k], p[k]); } }
  return { alt: hi[1], larg: Math.max(hi[0] - lo[0], hi[2] - lo[2]), z: (lo[2] + hi[2]) / 2 };
}
/** A velocidade do chão que não deixa o pé patinar neste clipe, em pontos do modelo por segundo. */
function chaoDe(g, c, nome) {
  if (!/^(walk|trote|corrida)$/.test(nome)) return 0; c.chao ??= {}; if (g.id in c.chao) return c.chao[g.id];
  const v = POR[g.id].anda, i = nome === 'walk' ? 0 : nome === 'trote' ? 1 : 2; let r;
  if (i && v[0] && v[i] && c === g.clipes[nome]) r = chaoDe(g, g.clipes.walk, 'walk') * v[i] / v[0];
  else {
    const N = 64, pes = ['pe_d', 'pe_e'].map(n => g.modelo.indice[n]).filter(x => x !== undefined), L = []; let baixo = 1e9;
    for (let k = 0; k < N; k++) { const M = g.modelo.matrizes(c.em(k / N * c.duracao)); for (const p of pes) { const q = E.mPonto(M[p], g.modelo.ossos[p].pivo); L.push([p, q[1], q[2]]); baixo = Math.min(baixo, q[1]); } }
    const n = pes.length, W = []; for (let k = 0; k + n < L.length; k++) if (L[k][1] < baixo + .4 && L[k + n][1] < baixo + .4) W.push((L[k + n][2] - L[k][2]) * N / c.duracao);
    W.sort((a, b) => a - b); r = Math.max(0, W[W.length >> 1] || 0); if (r < g.caixa.alt * .1) r = g.caixa.alt * [.7, 1.6, 3][i];
  }
  return c.chao[g.id] = r;
}
/** A pose de um clipe no instante t do ciclo: depois do gesto ele volta para o que faria no jogo (em guarda, ou parado). */
function pose(g, nome, t, antes) {
  if (nome === 'mania') return antes ? g.velhos.idle.em(t) : g.clipes.idle.em(POR[g.id].manha[0] * g.clipes.idle.duracao - .35 + t);
  const C = antes ? g.velhos : g.clipes, base = CALMO.has(nome) ? 'idle' : 'briga', n = antes ? g.era[nome] : nome, c = C[n], b = C[base] || C.idle;
  if (!c) return b.em(t); if (c.laco) return c.em(t);
  if (SOMADO.has(nome)) { const B = b.em(t); if (t >= c.duracao) return B; const X = c.em(t), R = { ...B }; for (const o in X) { const i = g.modelo.indice[o], rep = g.modelo.ossos[i].rot, a = B[o] || ZERO; R[o] = { r: a.r.map((v, k) => v + X[o].r[k] - rep[k]), p: a.p.map((v, k) => v + X[o].p[k]), s: a.s.map((v, k) => v * X[o].s[k]) }; } return R; }
  if (nome === 'desmaio' || t < c.duracao) return c.em(Math.min(t, c.duracao));
  return misturar(c.em(c.duracao), b.em(t - c.duracao), suave((t - c.duracao) / .25));
}
/** Quanto o corpo sobe neste clipe (pulo, voo), para a câmera abrir. */
function subida(g, nome) { g.sobe ??= {}; if (nome in g.sobe) return g.sobe[nome]; const k = g.modelo.indice.corpo ?? g.modelo.indice.cabeca ?? 0, p = g.modelo.ossos[k].pivo, y = (n, t) => E.mPonto(g.modelo.matrizes(pose(g, n, t))[k], p)[1], d = ciclo(g, nome), y0 = y('idle', 0); let m = 0; for (let i = 0; i <= 24; i++) m = Math.max(m, y(nome, i / 24 * d) - y0); return g.sobe[nome] = m > g.caixa.alt * .12 ? m : 0; }
function ciclo(g, nome, comAntes) { if (nome === 'mania') return POR[g.id].manha[1] + .6; const c = g.clipes[nome], v = comAntes && g.velhos && g.velhos[g.era[nome]]; if (c.laco) return Math.max(c.duracao * Math.max(1, Math.round(3 / c.duracao)), 2.4); return Math.max(c.duracao, v && !v.laco ? v.duracao : 0) + (nome === 'desmaio' ? 1.2 : .8); }

// ---------------------------------------------------------------- a tela 3D escondida
let palco = null; const tela = document.createElement('canvas'); tela.width = tela.height = 16;
const ligar = () => { try { palco = new E.Palco(tela, {}); } catch (e) { palco = null; } geracao++; }; let geracao = 0;
tela.addEventListener('webglcontextlost', e => { e.preventDefault(); palco = null; }); tela.addEventListener('webglcontextrestored', ligar);
function ator(g) { if (g.ger !== geracao) { g.ator = palco.ator(g.modelo, g.img, g.luz); g.ger = geracao; } return g.ator; }
function pintar(g, P, ret, o) {
  const c = COR[POR[g.id].el] || COR.Terra, asp = ret[2] / ret[3], x = g.caixa, alt = Math.max(x.alt * 1.42, x.larg * 1.2 / asp, x.larg * 1.05, x.alt * 1.2 + (o.alto || 0) * 1.1) / (o.zoom || 1); palco.ceu = rgb(c[0]); palco.fundo = rgb(c[1]); palco.chao = rgb(c[2]);
  palco.camera = { giro: o.giro, sobe: o.sobe, fov: 24, dist: alt / 2 / Math.tan(12 * RAD), alvo: [0, x.alt * (o.alvo || .54) + (o.alto || 0) * .42, x.z * .5] };
  palco.comecar(o.anda || 0, false, ret); const M = g.modelo.matrizes(P); palco.desenhar(ator(g), M); return M;
}
/** Desenha as vistas lado a lado e passa para a tela da página. */
function quadro(cv, vistas) {
  if (!palco) return; const r = cv.getBoundingClientRect(), k = Math.min(2, devicePixelRatio || 1), W = Math.round(r.width * k), H = Math.round(r.height * k); if (!W || !H) return;
  if (cv.width !== W || cv.height !== H) { cv.width = W; cv.height = H; } if (tela.width < W || tela.height < H) { tela.width = Math.max(tela.width, W); tela.height = Math.max(tela.height, H); }
  const n = vistas.length, L = Math.floor(W / n), f = n > 1 ? Math.round(2 * k) : 0; vistas.forEach((v, i) => v([i * L + (i ? f : 0), 0, L - (n > 1 ? f : 0), H]));
  const x = cv.getContext('2d'); x.fillStyle = '#20110a'; x.fillRect(0, 0, W, H); x.drawImage(tela, 0, tela.height - H, W, H, 0, 0, W, H); for (let i = 1; i < n; i++) x.fillRect(i * L - 1, 0, f + 2, H);
}

// ---------------------------------------------------------------- um tocador: o palco e as comparações usam o mesmo
const quieto = matchMedia('(prefers-reduced-motion:reduce)').matches;
class Tocador {
  constructor(cv, o) { Object.assign(this, { cv, g: null, nome: 'idle', t: 0, vel: 1, para: quieto, ve: false, antes: false, giro: 32, sobe: 9, ultima: null, desde: 9, muda: true, anda: [0, 0] }, o); vigia.observe(cv); TODOS.push(this); this.arrastar(); }
  arrastar() {
    let p = null; const cv = this.cv;
    cv.addEventListener('pointerdown', e => { p = [e.clientX, e.clientY]; cv.setPointerCapture(e.pointerId); }); const solta = () => { p = null; }; cv.addEventListener('pointerup', solta); cv.addEventListener('pointercancel', solta);
    cv.addEventListener('pointermove', e => { if (!p) return; this.gira((p[0] - e.clientX) * .6, e.pointerType === 'mouse' ? (e.clientY - p[1]) * .3 : 0); p = [e.clientX, e.clientY]; });
    cv.addEventListener('keydown', e => { const d = { ArrowLeft: [12, 0], ArrowRight: [-12, 0], ArrowUp: [0, 6], ArrowDown: [0, -6] }[e.key]; if (d) { e.preventDefault(); this.gira(...d); } });
  }
  gira(x, y) { this.giro += x; this.sobe = Math.max(-4, Math.min(60, this.sobe + y)); this.muda = true; if (this.aoGirar) this.aoGirar(); }
  toca(g, nome) { if (this.g === g && this.P) { this.ultima = this.P; this.desde = 0; } else this.ultima = null; this.g = g; this.nome = nome; this.t = 0; this.muda = true; }
  passo(dt) {
    if (!this.g || !palco) return; const g = this.g, d = this.para ? 0 : dt * this.vel, comp = this.antes && g.velhos, fim = ciclo(g, this.nome, comp); this.fim = fim;
    if (d || this.muda) {
      this.t += d; this.desde += d; if (this.t >= fim) { if (this.aoFim && this.aoFim()) return; this.t %= fim; if (!(g.clipes[this.nome] || {}).laco) { this.ultima = this.P; this.desde = 0; } }
      const sobe = subida(g, this.nome); this.alto = this.alto === undefined || !d ? sobe : this.alto + (sobe - this.alto) * Math.min(1, dt * 6);
      const vista = (antes, i) => ret => {
        let P = pose(g, this.nome, this.t, antes); if (!antes) { if (this.ultima && this.desde < .22) P = misturar(this.ultima, P, suave(this.desde / .22)); this.P = P; }
        const c = antes ? g.velhos[g.era[this.nome]] : g.clipes[this.nome], v = c && this.nome !== 'mania' ? chaoDe(g, c, antes ? g.era[this.nome] : this.nome) : 0; this.anda[i] = (this.anda[i] + v * d) % 32;
        const M = pintar(g, P, ret, { giro: this.giro, sobe: this.sobe, zoom: this.zoom, anda: this.anda[i], alvo: this.alvo, alto: this.alto }); if (this.raiox) raioX(this, g, c, v, M);
      };
      quadro(this.cv, comp ? [vista(true, 0), vista(false, 1)] : [vista(false, 1)]); this.muda = false; if (this.aoPassar) this.aoPassar();
    }
  }
}
/** O caminho da cabeça, do pé e da ponta do rabo num andar inteiro, com o chão parado. */
function raioX(o, g, c, v) {
  const m = g.modelo, ponta = n => { const i = m.indice[n]; if (i === undefined) return null; const p = m.ossos[i].pivo; let q = p, L = -1; for (let k = 0; k < m.nVert; k++) if (m.vertices[k * 9 + 8] % 256 === i) { const u = [m.vertices[k * 9], m.vertices[k * 9 + 1], m.vertices[k * 9 + 2]], d = Math.hypot(u[0] - p[0], u[1] - p[1], u[2] - p[2]); if (d > L) { L = d; q = u; } } return [i, q]; };
  o.pontas ??= [['cabeca', [.85, .15, .1, 1], true], ['pe_d', [.1, .35, .85, 1], true], [Object.keys(m.indice).filter(n => /^cauda/.test(n)).sort((a, b) => fundo(m, b) - fundo(m, a))[0], [.1, .6, .2, 1], false]].map(([n, cor, piv]) => { const p = ponta(n); return p && [p[0], piv ? m.ossos[p[0]].pivo : p[1], cor]; }).filter(Boolean);
  const N = 72, volta = 1.6 * c.duracao; for (const [i, p, cor] of o.pontas) { const L = []; for (let k = 0; k <= N; k++) { const t = o.t - volta * (1 - k / N), M = m.matrizes(c.em(t)), q = E.mPonto(M[i], p); q[2] += v * (o.t - t); L.push(q); } for (const y of [-.12, 0, .12]) palco.linha(L.map(q => [q[0], q[1] + y, q[2]]), cor, !y); }
}
const fundo = (m, n) => { let i = m.indice[n], k = 0; while (i >= 0) { i = m.ossos[i].pai; k++; } return k; };
const TODOS = [], vigia = new IntersectionObserver(L => { for (const e of L) { const o = TODOS.find(x => x.cv === e.target); if (!o) continue; o.ve = e.isIntersecting; if (o.ve) { o.muda = true; if (o.chega) { o.chega(); o.chega = null; } } } }, { rootMargin: '120px' });
let relogio = 0; function roda(a) { const dt = Math.min(.05, (a - relogio) / 1000 || 0); relogio = a; if (palco) for (const o of TODOS) if (o.ve) o.passo(dt); requestAnimationFrame(roda); }
new ResizeObserver(() => { for (const o of TODOS) o.muda = true; }).observe(document.documentElement);

// ---------------------------------------------------------------- o palco grande
const eu = new Tocador($('tela'), { alvo: .46 }); let atual = 'wukoco', aba = 'Golpes', roteiro = !quieto, espera = 0;
const rotulo = (id, n) => POR[id].dele[n] || NOME[n] || n, liga = (b, v) => b.setAttribute('aria-pressed', v);
const temClipes = id => { const x = POR[id], r = {}; if (Object.keys(x.dele).length) r['Só dele'] = Object.keys(x.dele); for (const a in CLIPES) r[a] = Object.keys(CLIPES[a]).filter(n => n === 'mania' || x.clipes.includes(n)); return r; };
function desenhaClipes() {
  const T = temClipes(atual); if (!T[aba]) aba = 'Golpes'; $('abas').replaceChildren(...Object.keys(T).map(a => { const b = document.createElement('button'); b.type = 'button'; b.role = 'tab'; b.textContent = a; b.setAttribute('aria-selected', a === aba); b.onclick = () => { aba = a; desenhaClipes(); }; return b; }));
  $('clipes').replaceChildren(...T[aba].map(n => { const b = document.createElement('button'); b.type = 'button'; b.dataset.n = n; b.textContent = rotulo(atual, n); liga(b, n === eu.nome); b.onclick = () => { poeRoteiro(false); mostra(atual, n); }; return b; }));
}
const poeRoteiro = v => { roteiro = v; liga($('todos'), v); }, marca = () => { for (const b of $('clipes').children) liga(b, b.dataset.n === eu.nome); for (const b of $('galetos').children) liga(b, b.dataset.id === atual); };
async function mostra(id, n) {
  const troca = id !== atual || !eu.g, vez = ++espera; if (troca) { atual = id; $('nome').textContent = POR[id].nome; $('oque').textContent = 'Carregando…'; }
  try {
    const g = await pega(id); if (eu.antes) await pegaAntes(g); if (vez !== espera) return; if (n !== 'mania' && !g.clipes[n]) n = 'briga';
    if (troca) { const c = COR[POR[id].el] || COR.Terra; $('palco').style.background = c[1]; } eu.toca(g, n); if (troca || !Object.values(temClipes(id)).some(() => 0)) { const T = temClipes(id), a = Object.keys(T).find(x => T[x].includes(n)); if (troca || roteiro && a) aba = a || aba; desenhaClipes(); }
    $('nome').textContent = POR[id].nome; $('oque').textContent = n === 'mania' ? 'A mania: ' + POR[id].mania : rotulo(id, n) + (eu.antes && !g.era[n] ? ' (antes não existia)' : ''); marca();
  } catch (e) { if (vez === espera) $('oque').textContent = 'Não consegui carregar. Toque de novo.'; }
}
const ordem = id => { const T = temClipes(id); return ['briga', ...(T['Só dele'] || []), ...T.Golpes.slice(0, 5), 'walk', 'corrida', 'mania', ...T.Golpes.slice(5), 'esquiva', 'dor', 'dor_forte', 'vitoria', 'apresentacao', 'dancar', 'sacudir', 'ciscar', 'cantar', 'dormir']; };
eu.aoFim = () => { if (!roteiro) return false; const L = ordem(atual), i = L.indexOf(eu.nome); mostra(atual, L[(i + 1) % L.length]); return true; };
eu.aoGirar = () => { $('gira').hidden = true; }; let mexe = false; const regua = $('tempo');
eu.aoPassar = () => { if (!mexe) regua.value = Math.round(eu.t / eu.fim * 1000); };
regua.oninput = () => { mexe = true; poeRoteiro(false); eu.para = true; $('pausa').textContent = 'Tocar'; liga($('pausa'), true); eu.t = regua.value / 1000 * eu.fim * .999; eu.desde = 9; eu.muda = true; }; regua.onchange = () => { mexe = false; };
$('pausa').onclick = () => { eu.para = !eu.para; $('pausa').textContent = eu.para ? 'Tocar' : 'Pausar'; liga($('pausa'), eu.para); }; if (quieto) { $('pausa').textContent = 'Tocar'; liga($('pausa'), true); poeRoteiro(false); }
$('lenta').onclick = () => { eu.vel = eu.vel === 1 ? .25 : 1; liga($('lenta'), eu.vel !== 1); };
$('todos').onclick = () => { poeRoteiro(!roteiro); if (roteiro && eu.para) $('pausa').click(); };
$('antes').onclick = async () => { eu.antes = !eu.antes; liga($('antes'), eu.antes); $('etA').hidden = $('etB').hidden = !eu.antes; await mostra(atual, eu.nome); };
const noPalco = (id, n) => { poeRoteiro(false); if (eu.para && !quieto) $('pausa').click(); mostra(id, n); $('palco').scrollIntoView({ block: 'start' }); const b = [...$('galetos').children].find(x => x.dataset.id === id); if (b) $('galetos').scrollLeft = b.offsetLeft - $('galetos').clientWidth / 2 + 42; };

// ---------------------------------------------------------------- as grades de poses (folhas.webp, uma foto por quadradinho)
const recorte = (e, folha, i, colunas, linhas) => { e.style.backgroundImage = `url(${folha})`; e.style.backgroundSize = `${colunas * 100}% ${linhas * 100}%`; e.style.backgroundPosition = `${colunas > 1 ? i % colunas / (colunas - 1) * 100 : 0}% ${linhas > 1 ? Math.floor(i / colunas) / (linhas - 1) * 100 : 0}%`; };
const cartao = (folha, i, lin, titulo, texto, faz) => { const li = document.createElement('li'), b = document.createElement('button'), f = document.createElement('span'), t = document.createElement('b'), p = document.createElement('span'); b.type = 'button'; f.className = 'pose'; recorte(f, folha, i, 8, lin); t.textContent = titulo; p.textContent = texto; b.append(f, t, p); b.onclick = faz; li.append(b); return li; };
function montaPagina() {
  $('galetos').replaceChildren(...LISTA.map((x, i) => { const b = document.createElement('button'), c = document.createElement('span'), n = document.createElement('span'); b.type = 'button'; b.dataset.id = x.id; c.className = 'cara'; recorte(c, 'retratos.webp', i, 8, 5); n.textContent = x.nome; b.append(c, n); b.onclick = () => mostra(x.id, (eu.nome === 'mania' || x.clipes.includes(eu.nome)) && !x.dele[eu.nome] ? eu.nome : 'briga'); return b; }));
  $('gestos').replaceChildren(...GESTOS.map(([n, id, t], i) => cartao('gestos.webp', i, 4, NOME[n], t, () => noPalco(id, n)))); $('manias').replaceChildren(...LISTA.map((x, i) => cartao('manias.webp', i, 5, x.nome, x.mania, () => noPalco(x.id, 'mania'))));
  $('barras').replaceChildren(...BARRAS.map(([t, a, b, un, nota]) => { const d = document.createElement('div'), m = Math.max(a, b) * 1.28; d.innerHTML = `<strong></strong><span><i style="width:${a / m * 100}%"></i>${a.toLocaleString('pt-BR')}${un} <small>antes</small></span><span class="hoje"><i style="width:${b / m * 100}%"></i>${b.toLocaleString('pt-BR')}${un} <small>agora</small></span>`; d.firstChild.textContent = t + (nota ? ` (${nota})` : ''); return d; }));
  $('filmes').replaceChildren(...FILMES.map(([f, t]) => { const g = document.createElement('figure'), v = document.createElement('video'), c = document.createElement('figcaption'); Object.assign(v, { src: f + '.mp4', poster: f + '.webp', muted: true, loop: true, playsInline: true, controls: true, preload: 'none' }); c.textContent = t; g.append(v, c); if (!quieto) filme.observe(v); return g; }));
  $('fontes').replaceChildren(...FONTES.map(([t, u]) => { const li = document.createElement('li'), a = document.createElement('a'); a.href = u; a.textContent = t; li.append(a); return li; }));
}
const filme = new IntersectionObserver(L => { for (const e of L) if (e.isIntersecting) e.target.play().catch(() => 0); else e.target.pause(); }, { threshold: .4 });
for (const f of document.querySelectorAll('.par')) {
  const x = f.dataset, o = new Tocador(f.querySelector('canvas'), { giro: +x.giro, sobe: x.raiox ? 4 : 8, antes: !x.raiox, raiox: !!x.raiox }); o.chega = async () => { await window.Pagina.pronta; const g = await pega(x.id); if (o.antes) await pegaAntes(g); o.toca(g, x.clipe); if (quieto) o.t = ciclo(g, x.clipe) * .4; };
  const b = f.parentNode.querySelector('.devagar'); if (b) b.onclick = () => { o.vel = o.vel === 1 ? .25 : 1; liga(b, o.vel !== 1); };
}
// quem monta as fotos (fotos.mjs) usa a mesma conta da página
window.Pagina = { GESTOS, pega, pose, get lista() { return LISTA; }, async foto(id, n, t, giro, tam, zoom) { const g = await pega(id); if (tela.width !== tam || tela.height !== tam) { tela.width = tam; tela.height = tam; } pintar(g, pose(g, n, t, false), [0, 0, tam, tam], { giro, sobe: 8, zoom, alto: n === 'golpe_queda' ? 4 : 0 }); const c = document.createElement('canvas'); c.width = c.height = tam; c.getContext('2d').drawImage(tela, 0, 0); return c; } };
ligar(); if (!palco) $('oque').textContent = 'Este aparelho não mostra 3D no navegador. Os filmes estão mais abaixo.';
window.Pagina.pronta = json('galetos.json').then(L => { LISTA = L; POR = Object.fromEntries(L.map(x => [x.id, x])); montaPagina(); desenhaClipes(); if (palco && !window.SO_FOTOS) { mostra('wukoco', quieto ? 'bastao' : 'briga'); requestAnimationFrame(roda); for (const o of TODOS) if (o.ve && o.chega) { o.chega(); o.chega = null; } } }).catch(() => { $('oque').textContent = 'Não consegui carregar os galetos. Abra a página de novo.'; });
}
