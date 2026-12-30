/* Tira as fotos das grades da página (retratos, 26 gestos e 40 manias), com a própria página, sem abrir o jogo.
 *   node fotos.mjs PASTA_MONTADA [so=gestos]   -> retratos.webp, gestos.webp e manias.webp dentro dela
 * O instante de cada foto é o quadro em que o corpo está mais longe do repouso; os dos golpes foram escolhidos a olho. */
import http from 'node:http'; import fs from 'node:fs'; import path from 'node:path'; import { createRequire } from 'node:module';
const { chromium } = createRequire('/opt/node22/lib/node_modules/')('playwright');
const pasta = process.argv[2], so = (process.argv[3] || '').replace('so=', ''), TIPO = { '.js': 'text/javascript', '.html': 'text/html', '.json': 'application/json', '.png': 'image/png' };
const srv = http.createServer((q, r) => { const u = q.url.split('?')[0]; if (u === '/fotos') { r.setHeader('content-type', 'text/html'); r.end(fs.readFileSync(path.join(pasta, 'index.html'), 'utf8').replace('<script src="estudio.js">', '<script>window.SO_FOTOS=1</script><script src="estudio.js">')); return; }
  fs.readFile(path.join(pasta, u), (e, d) => { if (e) { r.statusCode = 404; r.end(); } else { r.setHeader('content-type', TIPO[path.extname(u)] || 'application/octet-stream'); r.end(d); } }); }).listen(0);
await new Promise(ok => srv.once('listening', ok));
const nav = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }), pag = await nav.newPage(); pag.on('pageerror', e => console.error(e));
/* instante (s) e giro escolhidos a olho, quando o automático não mostra o melhor momento */
const GESTO = { golpe_corpo: [1.05, 66], golpe_espora: [1.18, 62], golpe_asa: [1.18, 38], golpe_garra: [1.12, 50], golpe_cauda: [1.15, 90], golpe_marreta: [1.1, 70], golpe_estocada: [1.12, 80], golpe_pinca: [.95, 25], golpe_sopro: [1.15, 70], golpe_arremesso: [1.1, 60], golpe_bico: [1.04, 50],
  golpe_queda: [1.13, 60], golpe_pisao: [1.13, 52], golpe_chao: [1.1, 55], golpe_raio: [1.15, 25], golpe_voz: [1.1, 62], golpe_giro: [.93, 38], golpe_invoca: [.86, 38], golpe_rajada: [.78, 30], apoio_guarda: [.85, 15], apoio_forca: [.82, 30], apoio_danca: [.42, 30], apoio_canto: [.98, 62], apoio_praga: [.98, 62], apoio_cura: [.48, 30], apoio_foco: [.8, 30] };
try {
  await pag.goto(`http://127.0.0.1:${srv.address().port}/fotos`, { waitUntil: 'domcontentloaded' }); await pag.evaluate(() => window.Pagina.pronta);
  for (const f of ['retratos', 'gestos', 'manias']) {
    if (so && so !== f) continue;
    const u = await pag.evaluate(async ([f, G]) => {
      const P = window.Pagina, tam = f === 'retratos' ? 152 : 320, L = f === 'gestos' ? P.GESTOS.map(([n, id]) => [id, n, ...(G[n] || [])]) : P.lista.map(x => [x.id, f === 'manias' ? 'mania' : 'idle']);
      const c = document.createElement('canvas'); c.width = tam * 8; c.height = tam * Math.ceil(L.length / 8); const x = c.getContext('2d'); x.fillStyle = '#e9c98d'; x.fillRect(0, 0, c.width, c.height);
      for (let i = 0; i < L.length; i++) {
        let [id, n, t, giro] = L[i]; const g = await P.pega(id), fim = n === 'mania' ? P.lista[i].manha[1] + .3 : 1;
        if (t === undefined && f !== 'retratos') { const b = P.pose(g, 'idle', 0, false); let m = -1; for (let s = .4; s <= fim; s += .05) { const p = P.pose(g, n, s, false); let v = 0; for (const o in p) if (!/^(efeito|po_|magia)/.test(o)) { const a = b[o] || { r: [0, 0, 0], p: [0, 0, 0] }; v += Math.hypot(...p[o].r.map((y, e) => y - a.r[e])) + 6 * Math.hypot(...p[o].p.map((y, e) => y - a.p[e])); } if (v > m) { m = v; t = s; } } }
        x.drawImage(await P.foto(id, n, t || 0, giro ?? (f === 'retratos' ? 24 : 38), tam, f === 'retratos' ? 1.25 : 1.02), i % 8 * tam, Math.floor(i / 8) * tam);
      }
      return c.toDataURL('image/webp', .86);
    }, [f, GESTO]);
    const b = Buffer.from(u.split(',')[1], 'base64'); fs.writeFileSync(path.join(pasta, f + '.webp'), b); console.log(f, Math.round(b.length / 1024) + ' KB');
  }
} finally { await nav.close(); srv.close(); }
