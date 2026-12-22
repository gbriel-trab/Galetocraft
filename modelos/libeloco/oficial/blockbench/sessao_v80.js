// Cocórion #005 OFICIAL v80 (aprovado em 27/11; do zero pelo método do Cocórak v80, skill galeto-perfeito) — ajudantes da sessão do Blockbench que só existiam na memória do
// programa. Carregar DEPOIS do sessao.js (que define LER, RECARREGAR e MOSTRAR); este arquivo aponta PC_BASE e PC_SAIDA
// para a pasta oficial. Reconstrução completa:
//   var t = await LER('<esta pasta>/sessao.js'); (0, eval)(t); t = await LER('<esta pasta>/sessao_v80.js'); (0, eval)(t);
//   (no eval_code do MCP o await DENTRO dos parênteses de outra chamada dá "missing ) after argument list")
//   create_project (bedrock) → await RECARREGAR(['tinta','corpo','cabeca','gola','bracos','cauda','pernas','plumagem'])
//   → generate_texture_template (pixel_density 16) → await PINTAR_V80()
// A pintura é feita NA POSE PARADA (idle t = 0): por isso o PINTAR_V80 carrega a animação antes de pintar.
window.PC_ID = 'libeloco';
window.PC_BASE = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/libeloco/oficial/blockbench/';
window.PC_SAIDA = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/libeloco/oficial/saida/';

window.PINTAR_V80 = async function () {
  (0, eval)(await LER(PC_BASE + 'mapas_ficha.js'));
  [...Animation.all].forEach(function (a) { a.remove(false); });
  // a pintura é projetada na pose parada APROVADA (arquivo só da pose, animacao.md §1): as ondas das animações não
  // trocam pixel nenhum
  const txt = await LER(PC_SAIDA + PC_ID + '_pose_aprovada.animation.json');
  Animator.loadFile({ path: PC_SAIDA + PC_ID + '_pose_aprovada.animation.json', content: txt });
  POSE(0); scene.updateMatrixWorld(true);
  const n = PC.pintar();
  const tex = Texture.all[0];
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.png', { content: tex.canvas.toDataURL('image/png'), savetype: 'image' });
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.geo.json', { content: Codecs.bedrock.compile(), savetype: 'text' });
  const brilho = window.BRILHO ? BRILHO() : 0;
  return { n: n, cubos: Cube.all.length, W: tex.width, mapa: !!window.MAPA, brilho: brilho };
};

// pose parada (idle) e pose de briga (asas abertas, leque de primárias aberto) num instante t
window.POSE = function (t) { const a = Animation.all.find(function (x) { return /idle/.test(x.name); }); a.select(); Timeline.setTime(t || 0); Animator.preview(); return a.name; };
window.POSE_BRIGA = (t) => { const a = Animation.all.find(x => /briga/.test(x.name)); a.select(); Timeline.setTime(t || 0); Animator.preview(); scene.updateMatrixWorld(true); return a.name; };

// mostrar só as peças cujo nome casa com a expressão (conferir uma parte sozinha)
window.SO = function (re) { Cube.all.forEach(function (c) { c.visibility = re.test(c.name); }); Canvas.updateAll(); return Cube.all.filter(function (c) { return c.visibility; }).length; };
window.SO2 = function (re) { SO(re); POSE(0); return Cube.all.filter(function (c) { return c.visibility; }).length; };
"ok";

// ---- Cocórion v80 (27/11): FOTO e CONFERÊNCIA na pose ----
// O capture_screenshot do MCP volta ao modo de edição (sem animação): com braço em T a foto saía em T. FOTO renderiza
// só o modelo (Project.model_3d) numa câmera própria, na pose do idle t = 0, e grava em revisao/<nome>.png.
// Câmeras em coordenadas do Blockbench (as da tabela padrão da skill).
window.FOTO_ANIM = async function (nome, anim, t, pos, alvo, fov, fundo, W, H) {
  W = W || 700; H = H || 700;
  Modes.options.animate.select();
  var a = Animation.all.find(function (x) { return x.name === anim; }); a.select(); Timeline.setTime(t); Animator.preview(); scene.updateMatrixWorld(true);
  var cam = new THREE.PerspectiveCamera(fov || 36, W / H, 1, 3000);
  cam.position.set(pos[0], pos[1], pos[2]); cam.lookAt(new THREE.Vector3(alvo[0], alvo[1], alvo[2]));
  var rr = Preview.selected.renderer; var oldSize = new THREE.Vector2(); rr.getSize(oldSize);
  var oldClear = rr.getClearColor(new THREE.Color()).getHex(), oldAlpha = rr.getClearAlpha();
  var cena = new THREE.Scene(); cena.background = new THREE.Color(fundo || '#ffffff');
  var m = Project.model_3d, pai = m.parent; cena.add(m);
  rr.setSize(W, H); rr.setClearColor(new THREE.Color(fundo || '#ffffff'), 1); rr.render(cena, cam);
  var url = rr.domElement.toDataURL('image/png');
  pai.add(m); rr.setClearColor(oldClear, oldAlpha); rr.setSize(oldSize.x, oldSize.y);
  var arq = PC_BASE.replace('blockbench/', 'revisao/') + nome + '.png';
  Blockbench.writeFile(arq, { content: url, savetype: 'image' });
  return arq;
};
window.FOTO = async function (nome, pos, alvo, fov, fundo, W, H) { return FOTO_ANIM(nome, 'animation.' + PC_ID + '.idle', 0, pos, alvo, fov, fundo, W || 900, H || 900); };
window.FOTOS = async function (pre) {
  var out = [];
  out.push(await FOTO(pre + '_frente', [0, 38, -120], [0, 30, 0], 34));
  out.push(await FOTO(pre + '_perfil', [-120, 32, 4], [0, 30, 4], 36));
  out.push(await FOTO(pre + '_costas', [0, 45, 130], [0, 32, 4], 36));
  out.push(await FOTO(pre + '_34', [-90, 55, -75], [0, 30, 4], 36));
  out.push(await FOTO(pre + '_34costas', [90, 60, 90], [0, 34, 4], 34));
  out.push(await FOTO(pre + '_jogo', [-130, 95, -150], [0, 30, 4], 30, '#8fb46a', 360, 360));
  return out;
};
// CHECAR: em cada animação (25 instantes) o ponto mais baixo das pernas, o apoio (pé mais baixo por instante) e o que
// atravessa: braço × corpo/coxa/gola/cauda/cabeça, ombreira × peito de pombo/gola, perna direita × esquerda
window.CHECAR = function () {
  var BRACO = /^(braco_|tufo_|antebraco|mao_|garra_|lamina_)/, CORPO = /^(corpo_|coxa_d$|coxa_e$|coxa_cruz|gola_|capa_|cauda_raiz|cauda_massa|cauda_ponta|pescoco|garganta|cabeca_)/;
  var OMB = /^ombreira/, FORA = /^(corpo_bojo|gola_|capa_|cabeca_|pescoco|garganta)/;
  var PERNA = /^(coxa_|canela_|pe_|dedo_|unha_)/, PD = /^(canela_d|pe_d|dedo_d|unha_d)/, PE = /^(canela_e|pe_e|dedo_e|unha_e)/;
  var res = {};
  Animation.all.forEach(function (a) {
    a.select(); var L = a.length || 1; var lo = 1e9, quem = '', cruz = new Set(), apoio = [];
    for (var k = 0; k <= 24; k++) {
      var t = L * k / 24; Timeline.setTime(t); Animator.preview(); scene.updateMatrixWorld(true);
      var mins = { d: 1e9, e: 1e9 };
      Cube.all.forEach(function (c) { if (!PERNA.test(c.name)) return; c.mesh.updateMatrixWorld(true); var b = new THREE.Box3().setFromObject(c.mesh); if (b.min.y < lo) { lo = b.min.y; quem = c.name + '@' + t.toFixed(2); } if (PD.test(c.name)) mins.d = Math.min(mins.d, b.min.y); if (PE.test(c.name)) mins.e = Math.min(mins.e, b.min.y); });
      apoio.push(Math.min(mins.d, mins.e).toFixed(1));
      [CRUZAM(BRACO, CORPO), CRUZAM(OMB, FORA), CRUZAM(PD, PE)].forEach(function (x) { if (x !== 'nenhuma') x.split('; ').forEach(function (s) { cruz.add(s.replace(/:\d+$/, '') + '@' + t.toFixed(2)); }); });
    }
    res[a.name] = { pe_min: lo.toFixed(2) + ' ' + quem, apoio: apoio.join(' '), cruza: [...cruz].slice(0, 10).join(' | ') || 'nada' };
  });
  Timeline.setTime(0); return res;
};
"sessao_v80 ok";

// ---- 27/11: recarregar SÓ as animações (testar variantes do gerador sem reconstruir) ----
window.LER = window.LER || ((c) => new Promise(res => Blockbench.read([c], { readtype: 'text', errorbox: false }, f => res(f[0].content))));
window.ANIM_CARREGAR = async function (arq) { [...Animation.all].forEach(a => a.remove(false)); var t = await window.LER(arq); Animator.loadFile({ path: arq, content: t }); return Animation.all.length; };
"ok";

// ---- Cocórvolt v20 (03/12, crítico): TODA FOTO COM O BRILHO DO JOGO ----
// O olho, a borda da aba e as faíscas são a rampa vluz e vão na <id>_glowmask.png (brilho próprio, sem sombra). As fotos
// do Blockbench não mostram a glowmask: o olho iluminado de lado saía azul-acinzentado. Mesmo método do FOTO_JOGO do
// Pirococó oficial: 2 passadas, a 2ª sem luz com a glowmask como textura (o resto preto opaco, a oclusão fica certa), e
// onde a 2ª não é preta entra a cor cheia.
window.BRILHO_CV = function () {
  const tex = Texture.all[0], W = tex.width, H = tex.height;
  const src = tex.canvas.getContext('2d').getImageData(0, 0, W, H);
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const ctx = cv.getContext('2d');
  const out = ctx.createImageData(W, H); let n = 0;
  const LUZ = (PC.LUZ || []).map(c => typeof c === 'string' ? [parseInt(c.slice(1, 3), 16), parseInt(c.slice(3, 5), 16), parseInt(c.slice(5, 7), 16)] : c);   // libeloco: as cores que brilham (PC.LUZ, definido no parte_tinta)   // + os 2 tons claros do raio
  for (let q = 0; q < src.data.length; q += 4) {
    if (!src.data[q + 3]) continue;
    const r = src.data[q], g = src.data[q + 1], b = src.data[q + 2];
    if (!LUZ.some(c => Math.abs(c[0] - r) + Math.abs(c[1] - g) + Math.abs(c[2] - b) < 8)) continue;
    out.data[q] = r; out.data[q + 1] = g; out.data[q + 2] = b; out.data[q + 3] = 255; n++;
  }
  ctx.putImageData(out, 0, 0); window.BRILHO_N = n; return cv;
};
window.BRILHO = function () {
  const cv = BRILHO_CV();
  Blockbench.writeFile(PC_SAIDA + PC_ID + '_glowmask.png', { content: cv.toDataURL('image/png'), savetype: 'image' });
  return BRILHO_N;
};
// FOTO_ANIM agora é a foto do jogo (FOTO, FOTOS e as pranchas passam todas por aqui); window.FOTO_NOITE escurece a 1ª
window.FOTO_ANIM = async function (nome, anim, t, pos, alvo, fov, fundo, W, H) {
  W = W || 700; H = H || 700;
  Modes.options.animate.select();
  const a = Animation.all.find(x => x.name === anim); a.select(); Timeline.setTime(t); Animator.preview(); scene.updateMatrixWorld(true);
  const cam = new THREE.PerspectiveCamera(fov || 36, W / H, 1, 3000);
  cam.position.set(pos[0], pos[1], pos[2]); cam.lookAt(new THREE.Vector3(alvo[0], alvo[1], alvo[2]));
  const rr = Preview.selected.renderer; const oldSize = new THREE.Vector2(); rr.getSize(oldSize);
  const oldClear = rr.getClearColor(new THREE.Color()).getHex(), oldAlpha = rr.getClearAlpha();
  const cena = new THREE.Scene(); cena.background = new THREE.Color(fundo || '#ffffff');
  const m = Project.model_3d, pai = m.parent; cena.add(m);
  rr.setSize(W, H); rr.setClearColor(new THREE.Color(fundo || '#ffffff'), 1);
  const ler = () => { const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const cx = cv.getContext('2d'); cx.drawImage(rr.domElement, 0, 0, W, H); return cx.getImageData(0, 0, W, H); };
  rr.render(cena, cam); const A = ler();
  const base = Texture.all[0].canvas, TW = base.width, TH = base.height;
  const sb = base.getContext('2d').getImageData(0, 0, TW, TH), gm = BRILHO_CV().getContext('2d').getImageData(0, 0, TW, TH);
  const cv2 = document.createElement('canvas'); cv2.width = TW; cv2.height = TH; const c2 = cv2.getContext('2d'); const o2 = c2.createImageData(TW, TH);
  for (let q = 0; q < sb.data.length; q += 4) {
    if (!sb.data[q + 3]) continue;
    if (gm.data[q + 3]) { o2.data[q] = gm.data[q]; o2.data[q + 1] = gm.data[q + 1]; o2.data[q + 2] = gm.data[q + 2]; }
    o2.data[q + 3] = 255;
  }
  c2.putImageData(o2, 0, 0);
  const gt = new THREE.CanvasTexture(cv2); gt.magFilter = THREE.NearestFilter; gt.minFilter = THREE.NearestFilter; gt.flipY = Texture.all[0].getMaterial().uniforms.map.value.flipY; gt.needsUpdate = true;
  const guard = [];
  rr.setClearColor(new THREE.Color('#000000'), 1); cena.background = new THREE.Color('#000000');
  Cube.all.forEach(c => { if (!c.mesh) return; const o = c.mesh.material; const nm = o.clone(); nm.uniforms.map.value = gt; nm.uniforms.SHADE.value = false;
    if (nm.uniforms.LIGHTCOLOR) nm.uniforms.LIGHTCOLOR.value = new THREE.Color(1, 1, 1); guard.push([c.mesh, o]); c.mesh.material = nm; });
  rr.render(cena, cam); const B = ler();
  guard.forEach(([me, o]) => { me.material = o; });
  pai.add(m); rr.setClearColor(oldClear, oldAlpha); rr.setSize(oldSize.x, oldSize.y);
  if (window.FOTO_NOITE) for (let q = 0; q < A.data.length; q += 4) for (let k = 0; k < 3; k++) A.data[q + k] = Math.round(A.data[q + k] * window.FOTO_NOITE);
  let n = 0;
  for (let q = 0; q < A.data.length; q += 4) {
    const r = B.data[q], g = B.data[q + 1], b = B.data[q + 2];
    if (r + g + b > 60) { A.data[q] = r; A.data[q + 1] = g; A.data[q + 2] = b; n++; }
  }
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; cv.getContext('2d').putImageData(A, 0, 0);
  const arq = PC_BASE.replace('blockbench/', 'revisao/') + nome + '.png';
  Blockbench.writeFile(arq, { content: cv.toDataURL('image/png'), savetype: 'image' });
  window.FOTO_BRILHO_N = n;
  return arq;
};
"foto do jogo ok";

// rc2 (crítico rc1): o EXPORTAR do sessao.js grava a glowmask pelos grupos "_brilho" (o Cocórvolt não tem nenhum) e
// apagava a do BRILHO: saía VAZIA (0 de 65 536 px). Agora o BRILHO roda por último, depois do EXPORTAR
if (!window.EXPORTAR_BASE) window.EXPORTAR_BASE = window.EXPORTAR;
window.EXPORTAR = async () => { const r = await EXPORTAR_BASE(); return { exportar: r, brilho: BRILHO() }; };
