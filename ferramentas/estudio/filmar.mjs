/* Filma os clipes dos galetos sem abrir o jogo (usa o estudio.js num navegador sem tela).
 *
 *   node filmar.mjs folha  saida.png  especie clipe [quadros] [vista]        -> uma tira de quadros do clipe
 *   node filmar.mjs folhas saida.png  clipe esp1,esp2,... [quadros] [vista]  -> uma tira por espécie, empilhadas
 *   node filmar.mjs retrato pasta/    esp1,esp2,...                          -> uma folha por espécie com todos os clipes dela
 *   node filmar.mjs filme  saida.mp4  roteiro.json                           -> filme (ver "roteiro" embaixo)
 *
 * Opções (depois dos nomes, na forma chave=valor): vista=lado|frente|34|tras, tam=260, de=0, ate=1 (s), pasta=... (clipes de
 * outra pasta), rastro=osso1,osso2 (desenha o caminho da ponta), andar=1 (o chão corre na velocidade do galeto).
 * sobre=idle mostra um clipe somado por cima desse laço (cantar, olhar, bocejar...).
 * roteiro: {"larg":640,"alt":480,"fps":60,"colunas":2,"voltas":1,"cenas":[{"especie":"cocorak","clipe":"walk","pasta":null,"titulo":"antes",...}]} */
import http from 'node:http'; import fs from 'node:fs'; import path from 'node:path'; import { spawn } from 'node:child_process'; import { fileURLToPath } from 'node:url'; import { createRequire } from 'node:module';
const { chromium } = createRequire('/opt/node22/lib/node_modules/')('playwright');
const AQUI = path.dirname(fileURLToPath(import.meta.url)), RAIZ = process.env.GALETO_RAIZ || path.resolve(AQUI, '../..');
const RES = path.join(RAIZ, 'galetocraft/src/main/resources/assets/galetocraft');
const tipos = { '.js': 'text/javascript', '.html': 'text/html', '.json': 'application/json', '.png': 'image/png' };
const srv = http.createServer((q, r) => {
  let u = decodeURIComponent(q.url.split('?')[0]); let f = u.startsWith('/abs/') ? u.slice(4) : u.startsWith('/dados/') ? path.join(RES, '../../galetocraft_dados', u.slice(7)) : u.startsWith('/res/') ? path.join(RES, u.slice(5)) : path.join(AQUI, u);
  if (u === '/') { r.setHeader('content-type', 'text/html'); r.end('<!doctype html><meta charset=utf-8><body style="margin:0"><script src="/estudio.js"></script><script src="/cenas.js"></script>'); return; }
  fs.readFile(f, (e, d) => { if (e) { r.statusCode = 404; r.end(); } else { r.setHeader('content-type', tipos[path.extname(f)] || 'application/octet-stream'); r.end(d); } });
}).listen(0);
await new Promise(ok => srv.once('listening', ok));
const args = process.argv.slice(2), opc = {}, nomes = []; for (const a of args) { const m = /^(\w+)=(.*)$/.exec(a); if (m) opc[m[1]] = m[2]; else nomes.push(a); }
const nav = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const pag = await nav.newPage(); pag.on('console', m => { if (m.type() === 'error' && !/404/.test(m.text())) console.error(m.text()); }); pag.on('pageerror', e => console.error(e));
await pag.goto(`http://127.0.0.1:${srv.address().port}/`);
const salvar = (arq, dado) => fs.writeFileSync(arq, Buffer.from(dado.split(',')[1], 'base64'));
try {
  const [modo, saida, ...r] = nomes;
  if (modo === 'folha') salvar(saida, await pag.evaluate(o => Cenas.folha(o), { cenas: [{ especie: r[0], clipe: r[1], pasta: opc.pasta }], quadros: +(r[2] || 8), vista: r[3] || opc.vista || 'lado', ...opc }));
  else if (modo === 'folhas') salvar(saida, await pag.evaluate(o => Cenas.folha(o), { cenas: r[1].split(',').map(e => ({ especie: e, clipe: r[0], pasta: opc.pasta, sobre: opc.sobre })), quadros: +(r[2] || 8), vista: r[3] || opc.vista || 'lado', ...opc }));
  else if (modo === 'retrato') for (const e of r[0].split(',')) salvar(path.join(saida, e + '.png'), await pag.evaluate(o => Cenas.retrato(o), { especie: e, ...opc }));
  else if (modo === 'antesdepois') salvar(saida, await pag.evaluate(o => Cenas.folha(o), { cenas: r[1].split(',').flatMap(e => [{ especie: e, clipe: r[0], pasta: opc.antes, nota: 'antes' }, { especie: e, clipe: r[0], pasta: opc.pasta, nota: 'depois' }]), quadros: +(r[2] || 8), vista: r[3] || opc.vista || 'lado', ...opc }));
  else if (modo === 'filme') {
    const rot = { ...JSON.parse(fs.readFileSync(r[0], 'utf8')), ...opc }; const info = await pag.evaluate(o => Cenas.preparar(o), rot);
    const ff = spawn('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(info.fps), '-c:v', 'mjpeg', '-i', '-', '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '20', '-movflags', '+faststart', saida], { stdio: ['pipe', 'inherit', 'inherit'] });
    for (let i = 0; i < info.quadros; i++) { const d = await pag.evaluate(k => Cenas.quadro(k), i); if (!ff.stdin.write(Buffer.from(d.split(',')[1], 'base64'))) await new Promise(ok => ff.stdin.once('drain', ok)); }
    ff.stdin.end(); await new Promise(ok => ff.on('close', ok));
  } else throw new Error('modo? folha, folhas, antesdepois, filme');
} finally { await nav.close(); srv.close(); }
