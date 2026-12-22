// Cocórion #005 v80 (do zero pelo método do Cocórak v80, skill galeto-perfeito) — ajudantes da sessão do Blockbench que só existiam na memória do
// programa. Carregar DEPOIS do sessao.js (que define LER, RECARREGAR e MOSTRAR); este arquivo aponta PC_BASE e PC_SAIDA
// para a pasta oficial. Reconstrução completa:
//   (0, eval)(await LER('<esta pasta>/sessao.js')); (0, eval)(await LER('<esta pasta>/sessao_v80.js'));
//   create_project (bedrock) → await RECARREGAR(['tinta','corpo','juba','cabeca','asas','pernas','cauda'])
//   → generate_texture_template (pixel_density 16) → await PINTAR_V80()
// A pintura é feita NA POSE PARADA (idle t = 0): por isso o PINTAR_V80 carrega a animação antes de pintar.
window.PC_ID = 'cocorion';
window.PC_BASE = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorion/v80/blockbench/';
window.PC_SAIDA = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorion/v80/saida/';

window.PINTAR_V80 = async function () {
  (0, eval)(await LER(PC_BASE + 'mapas_ficha.js'));
  [...Animation.all].forEach(function (a) { a.remove(false); });
  const txt = await LER(PC_SAIDA + PC_ID + '.animation.json');
  Animator.loadFile({ path: PC_SAIDA + PC_ID + '.animation.json', content: txt });
  POSE(0); scene.updateMatrixWorld(true);
  const n = PC.pintar();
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
