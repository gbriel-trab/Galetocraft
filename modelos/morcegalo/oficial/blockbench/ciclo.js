// CICLO — uma rodada inteira do Blockbench numa chamada só do eval_code (05/12/2026). O dono pediu para acelerar e
// gastar menos: "fazer 1 galo por semana vai ser impossível de manter". No Cocórvolt cada tentativa custava 5 a 10
// chamadas (RECARREGAR, generate_texture_template, PINTAR, FOTOS, prancha, régua…), e cada chamada relia ~250 mil
// tokens de conversa. Aqui a tentativa é 1 chamada; a prancha e a régua saem de 1 comando (rodada.py).
//
// Carregar DEPOIS de sessao.js e sessao_v80.js do galeto:
//   (0, eval)(await LER('C:/Users/rafae/Desktop/GALETOCRAFT/.claude/skills/galeto-3d/scripts/ciclo.js'))
// Uso:
//   await CICLO({ partes: ['tinta','corpo','cabeca'], fotos: 'r3' })      // reconstrói, template, pinta, 5 fotos
//   await CICLO({ partes: [...], pintar: false, fotos: 'e1' })            // esboço em cores lisas
//   await CICLO({ anim: true, checar: true })                              // só recarrega as animações e confere
// Devolve um objeto curto (números), nunca imagem: quem olha a imagem é o rodada.py, numa prancha só.

// O mesmo template do generate_texture_template do MCP (densidade 16, UV rearrumado, potência de 2).
window.TEMPLATE = async function (dens) {
  dens = dens || 16;
  unselectAllElements();
  Project.elements.forEach(el => el.markAsSelected && el.markAsSelected());
  updateSelection();
  const tex = await new Promise((res, rej) => {
    const t = setTimeout(() => rej(new Error('template passou de 30 s')), 30000);
    TextureGenerator.addBitmap({
      name: PC_ID, folder: 'block', type: 'template', resolution: String(dens), rearrange_uv: true,
      power: true, padding: false, particle: 'auto', compress: false, double_use: false, combine_polys: false,
      max_edge_angle: 36, max_island_angle: 45,
    }, x => { clearTimeout(t); res(x); });
  });
  // o callback vem antes de o desenho assentar: espera o tamanho ficar parado por 4 leituras seguidas
  for (let k = 0, ant = -1, igual = 0; k < 60 && igual < 4; k++) {
    await new Promise(r => setTimeout(r, 100));
    const n = (tex.width || 0) * (tex.height || 0);
    igual = n && n === ant && (!tex.img || tex.img.complete) ? igual + 1 : 0;
    ant = n;
  }
  unselectAllElements(); updateSelection();
  Canvas.updateAllUVs(); Canvas.updateAllFaces();
  return tex.width + 'x' + tex.height;
};

// 5 fotos com a câmera calculada pela caixa do modelo (serve para qualquer altura, sem afinar câmera por galeto):
// frente, perfil, costas, 3/4 e o "jogo" (pequeno, de cima, no verde do jogo). Grava em revisao/<pre>_<vista>.png.
window.FOTOS_AUTO = async function (pre, anim, t) {
  anim = anim || ('animation.' + PC_ID + '.idle');
  const a = Animation.all.find(x => x.name === anim);
  if (a) { Modes.options.animate.select(); a.select(); Timeline.setTime(t || 0); Animator.preview(); }
  scene.updateMatrixWorld(true);
  const b = new THREE.Box3();
  Cube.all.forEach(c => { if (c.visibility && c.mesh) { c.mesh.updateMatrixWorld(true); const x = new THREE.Box3().setFromObject(c.mesh); if (isFinite(x.min.y) && x.max.y - x.min.y > 0.01) b.union(x); } });
  const h = b.max.y - b.min.y, cx = (b.min.x + b.max.x) / 2, cz = (b.min.z + b.max.z) / 2, cy = b.min.y + h * 0.5;
  const d = h * 2.45, alvo = [cx, cy, cz];
  const vistas = [
    ['frente', [cx, cy + h * 0.12, cz - d]], ['perfil', [cx - d, cy + h * 0.05, cz]], ['costas', [cx, cy + h * 0.2, cz + d]],
    ['34', [cx - d * 0.72, cy + h * 0.45, cz - d * 0.72]],
  ];
  for (const [v, pos] of vistas) await FOTO_ANIM(pre + '_' + v, anim, t || 0, pos, alvo, 34, null, 520, 520);
  await FOTO_ANIM(pre + '_jogo', anim, t || 0, [cx - d * 1.1, cy + h * 1.3, cz - d * 1.25], alvo, 30, '#8db36a', 300, 300);
  return { fotos: 5, altura_u: +h.toFixed(1) };
};

window.CICLO = async function (o) {
  o = o || {};
  const t0 = performance.now(), r = {};
  if (o.partes) r.cubos = await RECARREGAR(o.partes);
  if (o.partes || o.template) r.textura = await TEMPLATE(o.dens || 16);
  if (o.pintar !== false && window.PINTAR_V80) { const p = await PINTAR_V80(); r.pintados = p.n; if (p.brilho) r.brilho = p.brilho; }
  if (o.anim) r.anims = await ANIM_CARREGAR(o.anim === true ? PC_SAIDA + PC_ID + '.animation.json' : o.anim);
  if (o.checar && window.CHECAR) {
    const c = CHECAR();
    r.checar = Object.entries(c).map(([k, v]) => k.split('.').pop() + ': ' + (v.cruza === 'nada' ? 'ok' : v.cruza.slice(0, 90))).join(' · ');
  }
  if (o.fotos) Object.assign(r, await FOTOS_AUTO(o.fotos, o.fotoAnim, o.fotoT));
  r.s = +((performance.now() - t0) / 1000).toFixed(1);
  return r;
};
"ciclo ok";
