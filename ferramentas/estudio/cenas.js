/* As cenas que o filmar.mjs pede: carrega o galeto, enquadra e desenha tiras e filmes. */
(function () {
'use strict';
const E = window.Estudio, VISTAS = { frente: [0, 6], lado: [90, 6], '34': [38, 14], tras: [180, 8], tras34: [215, 16], ladoe: [270, 6], '34e': [-38, 14] };
const gravado = {};
const imagem = u => new Promise(ok => { const i = new Image(); i.onload = () => ok(i); i.onerror = () => ok(null); i.src = u; });
const json = u => fetch(u).then(r => r.ok ? r.json() : null);
let palco, tela, anim;
async function dados(id, pasta) {
  const k = id + '|' + (pasta || ''); if (gravado[k]) return gravado[k];
  anim = anim || await json('/dados/animacoes.json');
  const base = pasta ? '/abs' + pasta : '/res/geckolib/animations/entity';
  const [geo, a, v, t, g] = await Promise.all([json(`/res/geckolib/models/entity/${id}.geo.json`), json(`${base}/${id}.animation.json`), json(`${base}/${id}_vida.animation.json`), imagem(`/res/textures/entity/${id}.png`), imagem(`/res/textures/entity/${id}_glowmask.png`)]);
  const modelo = new E.Modelo(geo), clipes = {}; if (a) E.lerClipes(a, clipes); if (v) E.lerClipes(v, clipes);
  return gravado[k] = { id, modelo, clipes, t, g };
}
function abrir(w, h) { if (!palco) { tela = document.createElement('canvas'); palco = new E.Palco(tela, { guardar: true }); } tela.width = w; tela.height = h; }
function caixa(m) {                                        // sem planos invisíveis nem efeitos: a caixa do corpo parado
  const M = m.matrizes({}); let lo = [1e9, 0, 1e9], hi = [-1e9, 0, -1e9];
  for (let i = 0; i < m.nVert; i++) { const o = m.vertices[i * 9 + 8] % 256; if (/efeito|magia|particula|nuvem|onda|brilho|rastro|estilhaco|raio|aura|selo|corvo|cisne|gota|po_/.test(m.ossos[o].nome)) continue; const p = E.mPonto(M[o], [m.vertices[i * 9], m.vertices[i * 9 + 1], m.vertices[i * 9 + 2]]); for (let k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], p[k]); hi[k] = Math.max(hi[k], p[k]); } }
  return { lo, hi };
}
function enquadrar(d, vista, zoom) {
  const c = caixa(d.modelo), v = VISTAS[vista] || VISTAS.lado, alt = c.hi[1] - Math.min(0, c.lo[1]), larg = Math.max(c.hi[0] - c.lo[0], c.hi[2] - c.lo[2]), tam = Math.max(alt, larg * .95) * 1.3 / (zoom || 1);
  palco.camera = { giro: v[0], sobe: v[1], fov: 24, dist: tam / 2 / Math.tan(12 * Math.PI / 180), alvo: [0, alt * .5, (c.lo[2] + c.hi[2]) / 2] };
}
/** O clipe somado traz o repouso do osso junto (o GeckoLib o tira): aqui ele também sai. */
function semRepouso(d, p) { const q = {}; for (const n in p) { const i = d.modelo.indice[n]; if (i === undefined) continue; const o = d.modelo.ossos[i].rot, x = p[n]; q[n] = { r: x.rot0 ? x.r : x.r.map((v, k) => v - o[k]), p: x.p, s: x.s }; } return q; }
function pose(d, cena, t) {
  const c = d.clipes[cena.clipe]; if (!c) return {};
  if (cena.sobre) { const b = d.clipes[cena.sobre]; return E.somar(b.em(t % b.duracao), semRepouso(d, c.em(t))); }      // clipe somado visto por cima de um laço
  let p = c.em(t); if (cena.soma) { const s = d.clipes[cena.soma]; if (s) p = E.somar(p, semRepouso(d, s.em(Math.max(0, t - (cena.somaEm || 0))))); } return p;
}
function ator(d) { return d.ator || (d.ator = palco.ator(d.modelo, d.t, d.g)); }
function pontaDe(m, nome) {                                // o vértice mais longe do pivô: a ponta da asa, do bico, do pé
  const i = m.indice[nome]; if (i === undefined) return null; const p = m.ossos[i].pivo; let mel = null, dm = -1;
  for (let k = 0; k < m.nVert; k++) if (m.vertices[k * 9 + 8] % 256 === i) { const q = [m.vertices[k * 9], m.vertices[k * 9 + 1], m.vertices[k * 9 + 2]], d = Math.hypot(q[0] - p[0], q[1] - p[1], q[2] - p[2]); if (d > dm) { dm = d; mel = q; } }
  return { i, p: mel || p };
}
function desenhar(d, cena, t, o) {
  const c = d.clipes[cena.clipe]; const v = o.andar && anim ? (cena.vel !== undefined ? +cena.vel : 0) : 0;
  palco.comecar(v * t); const M = d.modelo.matrizes(pose(d, cena, t)); palco.desenhar(ator(d), M);
  if (o.rastro) for (const [j, nome] of o.rastro.split(',').entries()) {
    const pt = pontaDe(d.modelo, nome); if (!pt || !c) continue; const L = []; const n = Math.round(c.duracao * 30);
    for (let k = 0; k <= n; k++) L.push(E.mPonto(d.modelo.matrizes(pose(d, cena, k / 30))[pt.i], pt.p));
    palco.linha(L, [[.85, .15, .1, 1], [.1, .35, .85, 1], [.1, .6, .2, 1], [.7, .2, .7, 1]][j % 4], true);
  }
}
const Cenas = window.Cenas = {
  async folha(o) {
    const n = o.quadros, T = +(o.tam || 240), cols = +(o.colunas || n), lin = Math.ceil(n / cols); const out = document.createElement('canvas'); out.width = T * cols; out.height = o.cenas.length * (T * lin + 18); const x = out.getContext('2d'); x.fillStyle = '#fff'; x.fillRect(0, 0, out.width, out.height); abrir(T, T);
    for (const [k, c] of o.cenas.entries()) {
      const d = await dados(c.especie, c.pasta), cl = d.clipes[c.clipe], y0 = k * (T * lin + 18); x.fillStyle = '#222'; x.font = '13px sans-serif'; x.fillText(`${c.especie} · ${c.clipe}${c.nota ? ' · ' + c.nota : ''}${cl ? ' · ' + cl.duracao + ' s' : ' · NÃO TEM'}`, 4, y0 + 13); if (!cl) continue;
      enquadrar(d, o.vista, +(o.zoom || 1)); const de = +(o.de || 0), ate = +(o.ate || cl.duracao);
      for (let i = 0; i < n; i++) { const t = de + (ate - de) * i / Math.max(1, cl.laco && !o.ate ? n : n - 1); desenhar(d, c, t, o); const px = (i % cols) * T, py = y0 + 18 + Math.floor(i / cols) * T; x.drawImage(tela, px, py); x.fillStyle = '#0008'; x.font = '11px sans-serif'; x.fillText(t.toFixed(2), px + 4, py + T - 5); }
    }
    return out.toDataURL('image/png');
  },
  /* Todos os clipes de um galeto numa folha só, com dois instantes de cada um: para revisar o bicho inteiro de uma olhada. */
  async retrato(o) {
    const T = +(o.tam || 128), d = await dados(o.especie, o.pasta), pares = +(o.pares || 7), nomes = Object.keys(d.clipes).filter(n => n !== 'piscar' && (!o.so || o.so.split(',').includes(n))), lin = Math.ceil(nomes.length / pares);
    const out = document.createElement('canvas'); out.width = T * 2 * pares; out.height = lin * (T + 14); const x = out.getContext('2d'); x.fillStyle = '#fff'; x.fillRect(0, 0, out.width, out.height); abrir(T, T);
    const quando = (n, c) => /^golpe_|^ataque_investida/.test(n) ? [.62, 1.12] : /^apoio_/.test(n) ? [.5, .86] : n === 'desmaio' ? [.5, 2] : n === 'levantar' ? [.9, 1.9] : n === 'dor' ? [.08, .42] : n === 'dor_forte' ? [.2, .5] : n === 'esquiva' ? [.22, .6] : /^trabalho_/.test(n) ? [.18, .36] : c.laco ? [c.duracao * .12, c.duracao * .62] : [c.duracao * .3, c.duracao * .56];
    nomes.forEach((n, k) => { const c = d.clipes[n], px = (k % pares) * T * 2, py = Math.floor(k / pares) * (T + 14); enquadrar(d, o.vista || '34', +(o.zoom || 1)); quando(n, c).forEach((t, i) => { desenhar(d, { especie: o.especie, clipe: n, pasta: o.pasta, sobre: /^(cantar|olhar|bocejar|nota|desafina|dor_somado|ataque_somado)$/.test(n) ? 'idle' : null }, Math.min(t, c.duracao), o); x.drawImage(tela, px + i * T, py + 14); }); x.fillStyle = '#222'; x.font = '11px sans-serif'; x.fillText(`${n} ${c.duracao}`, px + 3, py + 11); x.strokeStyle = '#0003'; x.strokeRect(px + .5, py + .5, T * 2, T + 14); });
    return out.toDataURL('image/png');
  },
  async preparar(r) {
    this.r = r; const cols = +(r.colunas || r.cenas.length), W = +(r.larg || 480), H = +(r.alt || 480), lin = Math.ceil(r.cenas.length / cols); this.d = []; this.cols = cols; this.W = W; this.H = H; abrir(W, H);
    let dur = 0; for (const c of r.cenas) { const d = await dados(c.especie, c.pasta); this.d.push(d); const cl = d.clipes[c.clipe]; dur = Math.max(dur, (cl ? cl.duracao : 0) * (c.voltas || r.voltas || 1) / (c.ritmo || r.ritmo || 1)); }
    this.out = document.createElement('canvas'); this.out.width = W * cols; this.out.height = H * lin; this.fps = +(r.fps || 60); return { fps: this.fps, quadros: Math.round((r.duracao || dur) * this.fps) };
  },
  quadro(i) {
    const r = this.r, x = this.out.getContext('2d'); r.cenas.forEach((c, k) => { const d = this.d[k]; enquadrar(d, c.vista || r.vista || '34', +(c.zoom || r.zoom || 1)); const cl = d.clipes[c.clipe]; let t = i / this.fps * (c.ritmo || r.ritmo || 1); if (cl && !cl.laco) t = t % (cl.duracao + (r.pausa || 0)); desenhar(d, c, t, r); const px = (k % this.cols) * this.W, py = Math.floor(k / this.cols) * this.H; x.drawImage(tela, px, py); if (c.titulo) { x.fillStyle = '#222'; x.font = 'bold 16px sans-serif'; x.fillText(c.titulo, px + 10, py + 22); } });
    return this.out.toDataURL('image/jpeg', .92);
  }
};
})();
