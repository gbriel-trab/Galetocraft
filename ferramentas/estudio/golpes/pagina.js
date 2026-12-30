// A página dos golpes e das passivas. DADOS (dados.js) é montado por montar.py a partir dos dados do jogo.
const $ = id => document.getElementById(id), quieto = matchMedia('(prefers-reduced-motion: reduce)').matches;
const novo = (tag, texto, classe) => { const e = document.createElement(tag); if (texto) e.textContent = texto; if (classe) e.className = classe; return e; };
const liga = (b, sim) => b.setAttribute('aria-pressed', sim);
let atual = DADOS.galetos[0], passiva = false, lenta = false, parado = quieto;

function toca(v) { v.playbackRate = lenta ? .4 : .8; if (parado) v.pause(); else v.play().catch(() => 0); }
function mostra() {
	const v = $('filme'), que = passiva ? atual.passiva : atual.golpe;
	v.poster = `${que.filme}.webp`; v.src = `${que.filme}.mp4`; v.onloadeddata = () => toca(v);
	$('nome').textContent = atual.nome; $('golpe').textContent = que.nome; $('texto').textContent = que.texto;
	liga($('vGolpe'), !passiva); liga($('vPassiva'), passiva);
	for (const b of $('galetos').children) liga(b, b.dataset.id === atual.id);
}
$('galetos').append(...DADOS.galetos.map(g => {
	const b = novo('button'), c = novo('span', '', 'cara'); b.type = 'button'; b.dataset.id = g.id;
	c.style.backgroundPosition = `${g.lugar % 8 / 7 * 100}% ${Math.floor(g.lugar / 8) / 4 * 100}%`;
	b.append(c, novo('span', g.nome)); b.onclick = () => { atual = g; mostra(); }; return b;
}));
$('vGolpe').onclick = () => { passiva = false; mostra(); }; $('vPassiva').onclick = () => { passiva = true; mostra(); };
$('lenta').onclick = () => { lenta = !lenta; liga($('lenta'), lenta); toca($('filme')); };
$('pausa').onclick = () => { parado = !parado; liga($('pausa'), parado); $('pausa').textContent = parado ? 'Tocar' : 'Pausar'; toca($('filme')); };
if (parado) { liga($('pausa'), true); $('pausa').textContent = 'Tocar'; }

const par = $('par'); if (quieto) par.controls = true;
let aVista = false;
function compara(p) { par.poster = `${p.filme}.webp`; par.src = `${p.filme}.mp4`; for (const b of $('pares').children) liga(b, b.textContent === p.nome); if (aVista && !quieto) par.play().catch(() => 0); }
$('pares').append(...DADOS.pares.map(p => { const b = novo('button', p.nome); b.type = 'button'; b.onclick = () => compara(p); return b; }));
compara(DADOS.pares[0]);
new IntersectionObserver(([e]) => { aVista = e.isIntersecting; if (quieto) return; if (aVista) par.play().catch(() => 0); else par.pause(); }, { threshold: .3 }).observe(par);
new IntersectionObserver(([e]) => { if (!e.isIntersecting) $('filme').pause(); else if (!parado) $('filme').play().catch(() => 0); }, { threshold: .1 }).observe($('filme'));

$('estados').append(...DADOS.estados.map(e => { const li = novo('li'), i = novo('img'); i.src = e.foto; i.alt = `Taturico com ${e.nome}`; i.loading = 'lazy'; i.width = i.height = 420; li.append(i, novo('b', e.nome), novo('span', e.texto)); return li; }));
$('regras').append(...DADOS.regras.map(r => novo('li', r)));
$('fontes').append(...DADOS.fontes.map(([t, u]) => { const li = novo('li'), a = novo('a', t); a.href = u; li.append(a); return li; }));
mostra();
