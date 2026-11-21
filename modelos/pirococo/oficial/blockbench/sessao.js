// Ajudantes da sessão do Blockbench (molde do Cocórrego v25, adaptado para o Pirococó #001 v10 em 2026-11-20). Vivem só na memória do Blockbench: depois de reabrir o programa,
// criar um projeto e carregar este arquivo com
//   const ler = n => new Promise(res => Blockbench.read([BASE + n], {readtype: 'text', errorbox: false}, f => res(f[0].content)));
//   (0, eval)(await ler('sessao.js'));
// Fluxo por rodada: create_project → RECARREGAR([...partes]) → generate_texture_template → MOSTRAR() ou EXPORTAR()
// → renders → project_file save. Modelo unido: ['tronco','cabeca','crista','asas','costas','pernas'], textura 128×128.
window.PC_ID = 'pirococo';
// OFICIAL (r22, aprovada em 20/11): os scripts e os 4 arquivos do modelo moram em modelos/pirococo/oficial
window.PC_BASE = 'C:\\Users\\rafae\\Desktop\\GALETOCRAFT\\modelos\\pirococo\\oficial\\blockbench\\';
window.PC_SAIDA = 'C:\\Users\\rafae\\Desktop\\GALETOCRAFT\\modelos\\pirococo\\oficial\\';
window.LER = (caminho) => new Promise(res => Blockbench.read([caminho], { readtype: 'text', errorbox: false }, f => res(f[0].content)));

// apaga tudo do projeto aberto e reconstrói as partes pedidas a partir dos scripts
window.RECARREGAR = async (partes) => {
  [...Cube.all].forEach(c => c.remove());
  [...Group.all].forEach(g => { try { g.remove(false); } catch (e) {} });
  [...Texture.all].forEach(t => t.remove(true));
  (0, eval)(await LER(PC_BASE + 'lib.js'));
  Project.box_uv = false;
  for (const p of partes) { (0, eval)(await LER(PC_BASE + 'parte_' + p + '.js')); window['PARTE_' + p](); }
  // r53 (forma final mais alta, opção C do dono): as pernas já saem PERNA_DP mais longas (parte_pernas.js);
  // aqui o corpo inteiro sobe PERNA_DP e o pescoço cresce PESCOCO_DN (a cabeça sobe junto)
  // v6: os scripts estão em coordenadas do mundo (sem SUBIR_CORPO)
  // Cocórrego (forma alta): cabeça e mangas sobem TRONCO_DT junto com o topo do quimono
  const dt = 0;   // v6: coordenadas do mundo
  if (dt) {
    const sobe = (g, dy) => { g.origin[1] += dy; g.children.forEach(ch => { if (ch instanceof Group) sobe(ch, dy); else { ch.from[1] += dy; ch.to[1] += dy; ch.origin[1] += dy; } }); };
    for (const n of ['cabeca', 'manga_d', 'manga_e']) { const g = Group.all.find(x => x.name === n); if (g) sobe(g, dt); }
  }
  Canvas.updateAll();
  return Cube.all.length;
};
window.SUBIR_CORPO = (dp, dn) => {
  const sobe = (g, dy) => { g.origin[1] += dy; g.children.forEach(ch => { if (ch instanceof Group) sobe(ch, dy); else { ch.from[1] += dy; ch.to[1] += dy; ch.origin[1] += dy; } }); };
  const corpo = Group.all.find(g => g.name === 'corpo'); if (corpo && dp) sobe(corpo, dp);
  const pc = Cube.all.find(c => c.name === 'pescoco'), cab = Group.all.find(g => g.name === 'cabeca');
  if (dn && pc && cab) { pc.to[1] += dn; sobe(cab, dn); }
  let mx = -1e9; Cube.all.forEach(c => mx = Math.max(mx, c.to[1])); return mx;
};

// pinta a textura (depois do generate_texture_template) e tira a seleção
window.MOSTRAR = () => {
  PC.pintar();
  try { Outliner.selected.slice().forEach(e => e.unselect()); updateSelection(); } catch (e) {}
  Canvas.updateAll();
  return PC.ultimo;
};

// meia-largura (|x| máximo) dos cubos filtrados, por faixa de 3 de altura
window.PERFIL = (filtro) => {
  const out = {};
  for (const c of Cube.all) {
    if (filtro && !filtro(c)) continue;
    c.mesh.updateMatrixWorld(true);
    const g = c.mesh.geometry; g.computeBoundingBox(); const b = g.boundingBox;
    for (let a = 0; a <= 10; a++) for (let d = 0; d <= 6; d++) for (let e = 0; e <= 1; e++) {
      const p = new THREE.Vector3(e ? b.max.x : b.min.x, b.min.y + (b.max.y - b.min.y) * a / 10, b.min.z + (b.max.z - b.min.z) * d / 6);
      p.applyMatrix4(c.mesh.matrixWorld); const k = Math.round(p.y / 3) * 3; out[k] = Math.max(out[k] || 0, Math.abs(p.x));
    }
  }
  return Object.keys(out).map(Number).sort((a, b) => b - a).map(k => 'y' + k + ':±' + out[k].toFixed(1)).join(' ');
};

// ponto mais baixo do modelo na pose atual
window.BAIXO = () => {
  let lo = 1e9, quem = '';
  for (const c of Cube.all) { c.mesh.updateMatrixWorld(true); const b = new THREE.Box3().setFromObject(c.mesh); if (b.min.y < lo) { lo = b.min.y; quem = c.name; } }
  return lo.toFixed(2) + ' ' + quem;
};

// interseção (OBB por amostragem) entre os cubos A e B escolhidos por expressão regular, na pose atual
window.DENTRO = (B, p) => {
  const g = B.mesh.geometry; g.computeBoundingBox(); const b = g.boundingBox;
  const q = p.clone().applyMatrix4(new THREE.Matrix4().copy(B.mesh.matrixWorld).invert());
  return q.x > b.min.x + 0.05 && q.x < b.max.x - 0.05 && q.y > b.min.y + 0.05 && q.y < b.max.y - 0.05 && q.z > b.min.z + 0.05 && q.z < b.max.z - 0.05;
};
window.CRUZAM = (reA, reB) => {
  const A = Cube.all.filter(c => reA.test(c.name)), Bs = Cube.all.filter(c => reB.test(c.name) && c.size().every(v => v > 0));
  Cube.all.forEach(c => c.mesh.updateMatrixWorld(true));
  const res = {};
  for (const a of A) {
    const g = a.mesh.geometry; g.computeBoundingBox(); const b = g.boundingBox;
    for (let i = 0; i <= 4; i++) for (let j = 0; j <= 4; j++) for (let k = 0; k <= 12; k++) {
      const p = new THREE.Vector3(b.min.x + (b.max.x - b.min.x) * i / 4, b.min.y + (b.max.y - b.min.y) * j / 4, b.min.z + (b.max.z - b.min.z) * k / 12).applyMatrix4(a.mesh.matrixWorld);
      for (const B of Bs) if (B !== a && DENTRO(B, p)) { const key = a.name + ' x ' + B.name; res[key] = (res[key] || 0) + 1; }
    }
  }
  return Object.keys(res).length ? Object.entries(res).map(([k, v]) => k + ':' + v).join('; ') : 'nenhuma';
};
// cauda contra asas/capa/crista/ombreira/gola
window.CRUZA = () => CRUZAM(/^(perna_|dedo_|cauda_)/, /^(asa_|costas|ventre)/);   // Pirococó: pernas e cauda contra asas, costas e ventre

// pinta, recarrega as animações de saida/pirococo.animation.json e grava textura + glowmask em saida/
window.EXPORTAR = async () => {
  const n = PC.pintar();
  [...Animation.all].forEach(a => a.remove(false));
  const txt = await LER(PC_SAIDA + PC_ID + '.animation.json');
  Animator.loadFile({ path: PC_SAIDA + PC_ID + '.animation.json', content: txt });
  try { Outliner.selected.slice().forEach(e => e.unselect()); Group.all.forEach(g => g.selected && g.unselect()); updateSelection(); } catch (e) {}
  const tex = Texture.all[0], W = tex.width, H = tex.height;
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.png', { content: tex.canvas.toDataURL('image/png'), savetype: 'image' });
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const ctx = cv.getContext('2d'); let g = 0;
  // Pirococó v10: brilha só o texel pintado com a rampa "chama" (miolo das gotas da cauda), em qualquer peça
  const chamas = new Set(PC.RAMPA.chama.map(c => c.join(',')));
  const src = tex.canvas.getContext('2d').getImageData(0, 0, W, H), out = ctx.createImageData(W, H);
  for (let q = 0; q < src.data.length; q += 4) {
    if (!src.data[q + 3] || !chamas.has(src.data[q] + ',' + src.data[q + 1] + ',' + src.data[q + 2])) continue;
    for (let k = 0; k < 4; k++) out.data[q + k] = src.data[q + k]; g++;
  }
  ctx.putImageData(out, 0, 0);
  Cube.all.forEach(c => {
    const p = c.parent; if (!p || !p.name.endsWith('_brilho')) return;
    for (const f in c.faces) {
      const fc = c.faces[f]; if (fc.texture === null) continue;
      const [u1, v1, u2, v2] = fc.uv; const x = Math.min(u1, u2), y = Math.min(v1, v2), w = Math.abs(u2 - u1), h = Math.abs(v2 - v1);
      if (w && h) { ctx.drawImage(tex.canvas, x, y, w, h, x, y, w, h); g++; }
    }
  });
  Blockbench.writeFile(PC_SAIDA + PC_ID + '_glowmask.png', { content: cv.toDataURL('image/png'), savetype: 'image' });
  const d = tex.canvas.getContext('2d').getImageData(0, 0, W, H).data; const cores = new Set(); let usados = 0;
  for (let q = 0; q < d.length; q += 4) if (d[q + 3]) { cores.add(d[q] + ',' + d[q + 1] + ',' + d[q + 2]); usados++; }
  return { n, g, W, H, cores: cores.size, cubos: Cube.all.length, ossos: Group.all.length, textura: (usados / (W * H) * 100).toFixed(0) + '%', anims: Animation.all.length };
};

// ponto mais baixo e cruzamentos da cauda ao longo de uma animação
window.MEDIR_ANIM = (nome, tempos) => {
  const anim = Animation.all.find(a => a.name === nome); anim.select();
  let lo = 1e9, quem = '', t0 = 0; const cruz = new Set();
  for (const t of tempos) {
    Timeline.setTime(t); Animator.preview();
    for (const c of Cube.all) { c.mesh.updateMatrixWorld(true); const b = new THREE.Box3().setFromObject(c.mesh); if (b.min.y < lo) { lo = b.min.y; quem = c.name; t0 = t; } }
    const x = CRUZA(); if (x !== 'nenhuma') x.split('; ').forEach(s => cruz.add(s.replace(/:\d+$/, '')));
  }
  Timeline.setTime(0); Animator.preview();
  return `${nome}: mais baixo ${lo.toFixed(2)} (${quem}, t=${t0}); cauda cruza: ${[...cruz].join(', ') || 'nada'}`;
};
window.MEDIR_TUDO = () => {
  const tw = []; for (let t = 0; t < 2; t += 0.125) tw.push(t);
  const ti = []; for (let t = 0; t < 4; t += 0.5) ti.push(t);
  return Animation.all.map(a => MEDIR_ANIM(a.name, /walk/.test(a.name) ? tw : ti)).join('\n');
};

// fecha todas as abas sem salvar
window.FECHAR_ABAS = async () => { let n = 0; for (const p of [...ModelProject.all]) { try { p.saved = true; await p.close(true); n++; } catch (e) {} } return n; };
"sessao ok";
