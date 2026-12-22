// Pirococó #001 v110 (28/11, ficha nova; sessão herdada do Cocórion #005 OFICIAL v80) (aprovado em 27/11; do zero pelo método do Cocórak v80, skill galeto-perfeito) — ajudantes da sessão do Blockbench que só existiam na memória do
// programa. Carregar DEPOIS do sessao.js (que define LER, RECARREGAR e MOSTRAR); este arquivo aponta PC_BASE e PC_SAIDA
// para a pasta oficial. Reconstrução completa:
//   var t = await LER('<esta pasta>/sessao.js'); (0, eval)(t); t = await LER('<esta pasta>/sessao_v80.js'); (0, eval)(t);
//   (no eval_code do MCP o await DENTRO dos parênteses de outra chamada dá "missing ) after argument list")
//   create_project (bedrock) → await RECARREGAR(['tinta','corpo','cabeca','gola','bracos','cauda','pernas','plumagem'])
//   → generate_texture_template (pixel_density 16) → await PINTAR_V80()
// A pintura é feita NA POSE PARADA (idle t = 0): por isso o PINTAR_V80 carrega a animação antes de pintar.
window.PC_ID = 'pirococo';
window.PC_BASE = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v120/blockbench/';
window.PC_SAIDA = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v120/saida/';

window.PINTAR_V80 = async function () {
  (0, eval)(await LER(PC_BASE + 'mapas_ficha.js'));
  [...Animation.all].forEach(function (a) { a.remove(false); });
  // (v120 animações, 29/11: a pintura é feita na POSE APROVADA, num arquivo só dela — o idle animado em t = 0 difere da
  // pose por 1e-5° e a pintura das penas cobertas, que cai exatamente na divisa dos texels, trocava pixels; depois de
  // pintar, as animações de verdade voltam para a prévia)
  const ARQ_POSE = window.POSE_PINTURA || (PC_SAIDA + PC_ID + '_pose_aprovada.animation.json');
  let txt = null; try { txt = await LER(ARQ_POSE); } catch (e) { txt = null; }
  const arqPose = txt ? ARQ_POSE : PC_SAIDA + PC_ID + '.animation.json';
  if (!txt) txt = await LER(arqPose);
  Animator.loadFile({ path: arqPose, content: txt });
  POSE(0); scene.updateMatrixWorld(true);
  const n = PC.pintar();
  if (arqPose !== PC_SAIDA + PC_ID + '.animation.json') {
    [...Animation.all].forEach(function (a) { a.remove(false); });
    const txt2 = await LER(PC_SAIDA + PC_ID + '.animation.json');
    Animator.loadFile({ path: PC_SAIDA + PC_ID + '.animation.json', content: txt2 });
    POSE(0); scene.updateMatrixWorld(true);
  }
  const tex = Texture.all[0];
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.png', { content: tex.canvas.toDataURL('image/png'), savetype: 'image' });
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.geo.json', { content: Codecs.bedrock.compile(), savetype: 'text' });
  return { n: n, cubos: Cube.all.length, W: tex.width, mapa: !!window.MAPA };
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

// ---- Pirococó v110 (28/11): MÁSCARA DE BRILHO das chamas, da gema e do OLHO ----
// O plano da foice e as pontas da crista são iluminados de lado: o amarelo na sombra lia OLIVA. O mod lê
// <id>_glowmask.png (brilho próprio, sem sombra): entram os pixels laranja/amarelos (G > 95, B < 110, R > 200) das peças de
// fogo (crista, plumas da cauda) e a gema do peito; (28/11 noite, crítico: o olho dourado saía mostarda/oliva com a luz
// do motor) e o dourado do OLHO (só na frente da cara, G > 160 — o vermelho claro da cara tem G ~106 e fica fora).
window.BRILHO_CV = function () {
  var tex = Texture.all[0], W = tex.width, H = tex.height;
  var src = tex.canvas.getContext('2d').getImageData(0, 0, W, H);
  var cv = document.createElement('canvas'); cv.width = W; cv.height = H; var ctx = cv.getContext('2d');
  var out = ctx.createImageData(W, H), n = 0;
  // v120 (28/11 noite): na cabeça nada brilha (o olho brilhar é pergunta ao dono); só as gotas da cauda, quando vierem
  // DONO (28/11): "prefiro a A com brilho" → o amarelo do olho (rosto, G > 180: polho de frente e polhoL de lado; o ouro
  // #ffa63a e o creme ficam fora) brilha; as gotas da cauda quando vierem
  var REGRAS = window.BRILHO_REGRAS || [[/^cauda_/, 40], [/^gota_/, 95], [/^(asa_[de]_meio|corpo_quadril)$/, 85], [/^rosto$/, 180], [/^leque_/, 140]];   // (an10, crítico an9: com 150 o tom de sombra do ouro (G 146) ficava fora = 2 materiais) (an9, crítico an8: o ouro do leque da briga fora da glowmask saía MOSTARDA #d3a130)   // (t12: G ≥ 40 nos bojos = o VERMELHO da chama acende junto (de lado saía #952925 marrom); a pluma laranja da asa na glowmask (saía mostarda #c0802d))   // (crítico t8: a espinha fora da glowmask saía OLIVA ao lado do bojo aceso = caixa clara num cabo escuro)   // (peito: com G > 95 o vermelho claro do V brilhava; só a gema)
  Cube.all.forEach(function (c) {
    var rg = REGRAS.find(function (r) { return r[0].test(c.name); }); if (!rg) return;
    for (var f in c.faces) {
      var fc = c.faces[f]; if (fc.texture === null || !fc.uv) continue;
      var x0 = Math.min(fc.uv[0], fc.uv[2]), y0 = Math.min(fc.uv[1], fc.uv[3]), x1 = Math.max(fc.uv[0], fc.uv[2]), y1 = Math.max(fc.uv[1], fc.uv[3]);
      for (var y = y0; y < y1; y++) for (var x = x0; x < x1; x++) {
        var q = (y * W + x) * 4, r = src.data[q], g = src.data[q + 1], b = src.data[q + 2], a = src.data[q + 3];
        if (!a || r < 200 || g < rg[1] || b > 110) continue;
        out.data[q] = r; out.data[q + 1] = g; out.data[q + 2] = b; out.data[q + 3] = 255; n++;
      }
    }
  });
  ctx.putImageData(out, 0, 0);
  window.BRILHO_N = n;
  return cv;
};
window.BRILHO = function () {
  var cv = BRILHO_CV();
  Blockbench.writeFile(PC_SAIDA + PC_ID + '_glowmask.png', { content: cv.toDataURL('image/png'), savetype: 'image' });
  return BRILHO_N;
};
"brilho ok";

// ---- Pirococó v110 (28/11 noite): FOTO COM O BRILHO DO JOGO ----
// As fotos do Blockbench NÃO mostram a glowmask: o fogo da crista e da cauda, iluminado de lado (0,6), saía MARROM/oliva
// e a revisão (e o dono) julgavam pela foto errada. FOTO_JOGO renderiza 2 vezes: a normal e uma SEM LUZ com a própria
// glowmask como textura (o que não brilha em preto, o transparente continua transparente — a oclusão fica certa); onde a
// 2ª passada não é preta entra a cor cheia, como o emissivo do jogo.
window.FOTO_JOGO = async function (nome, pos, alvo, fov, W, H) {
  W = W || 900; H = H || 900;
  Modes.options.animate.select();
  const a = Animation.all.find(x => x.name === 'animation.' + PC_ID + '.' + (window.FOTO_ANIM_NOME || 'idle')); a.select(); Timeline.setTime(window.FOTO_T || 0); Animator.preview(); scene.updateMatrixWorld(true);   // (window.FOTO_T / FOTO_ANIM_NOME: piscada, briga)
  const cam = new THREE.PerspectiveCamera(fov || 36, W / H, 1, 3000);
  cam.position.set(pos[0], pos[1], pos[2]); cam.lookAt(new THREE.Vector3(alvo[0], alvo[1], alvo[2]));
  const rr = Preview.selected.renderer; const oldSize = new THREE.Vector2(); rr.getSize(oldSize);
  const oldClear = rr.getClearColor(new THREE.Color()).getHex(), oldAlpha = rr.getClearAlpha();
  const cena = new THREE.Scene(); cena.background = new THREE.Color(window.FOTO_FUNDO || '#ffffff');   // (crítico c6: o tamanho de jogo vai em fundo de grama: window.FOTO_FUNDO)
  const m = Project.model_3d, pai = m.parent; cena.add(m);
  rr.setSize(W, H); rr.setClearColor(new THREE.Color('#ffffff'), 1);
  const ler = () => { const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const cx = cv.getContext('2d'); cx.drawImage(rr.domElement, 0, 0, W, H); return cx.getImageData(0, 0, W, H); };
  rr.render(cena, cam); const A = ler();
  // textura da 2ª passada: brilho onde a glowmask tem cor, preto opaco no resto, transparente onde a textura é transparente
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
  Cube.all.forEach(c => { if (!c.mesh) return; const o = c.mesh.material; const n = o.clone(); n.uniforms.map.value = gt; n.uniforms.SHADE.value = false;
    if (n.uniforms.LIGHTCOLOR) n.uniforms.LIGHTCOLOR.value = new THREE.Color(1, 1, 1); guard.push([c.mesh, o]); c.mesh.material = n; });
  rr.render(cena, cam); const B = ler();
  guard.forEach(([me, o]) => { me.material = o; });
  pai.add(m); rr.setClearColor(oldClear, oldAlpha); rr.setSize(oldSize.x, oldSize.y);
  let n = 0;
  // (v120: foto de NOITE para mostrar ao dono o olho com brilho próprio) → a passada normal escurece por FOTO_NOITE e o
  // brilho entra cheio por cima
  if (window.FOTO_NOITE) for (let q = 0; q < A.data.length; q += 4) for (let k = 0; k < 3; k++) A.data[q + k] = Math.round(A.data[q + k] * window.FOTO_NOITE);
  for (let q = 0; q < A.data.length; q += 4) {
    const r = B.data[q], g = B.data[q + 1], b = B.data[q + 2];
    if (r + g + b > 60 && !(r > 250 && g > 250 && b > 250)) { A.data[q] = r; A.data[q + 1] = g; A.data[q + 2] = b; n++; }
  }
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; cv.getContext('2d').putImageData(A, 0, 0);
  Blockbench.writeFile(PC_BASE.replace('blockbench/', 'revisao/') + nome + '.png', { content: cv.toDataURL('image/png'), savetype: 'image' });
  return n;
};
// close do rosto (cabeça v4: a cara está em y 44–52, z −8)
window.FOTO_ROSTO2 = async (pre) => {
  await FOTO_JOGO(pre + '_rf', [0, 50, -110], [0, 49, -4], 20, 600, 600);
  await FOTO_JOGO(pre + '_rp', [-110, 50, -2], [0, 49, -2], 20, 600, 600);
  await FOTO_JOGO(pre + '_r34', [-80, 56, -80], [0, 49, -2], 20, 600, 600); return 1; };
"foto jogo ok";
