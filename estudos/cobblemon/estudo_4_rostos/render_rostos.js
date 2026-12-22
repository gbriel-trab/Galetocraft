// Estudo 4 (rostos): abre cada modelo no Blockbench, acha a cabeça, grava closes de frente e 3/4 no MESMO tamanho
// (meia-largura S unidades do modelo) e devolve as medidas da cabeça. Uso (eval_code):
//   (0, eval)(await LER(caminho deste arquivo)); return await RENDER_ROSTOS(LISTA, PASTA);
window.RENDER_ROSTOS = async (lista, pasta, S = 11) => {
  const ler = p => new Promise(res => Blockbench.read([p], { readtype: 'text', errorbox: false }, f => res(f[0])));
  const espera = ms => new Promise(r => setTimeout(r, ms));
  const W = 384, out = [];
  const foto = (alvo, dir, nome) => {
    const r = new THREE.WebGLRenderer({ antialias: false, alpha: true, preserveDrawingBuffer: true });
    r.setSize(W, W); r.setClearColor(0xeeeeee, 1);
    const cam = new THREE.OrthographicCamera(-S, S, S, -S, 0.1, 800);
    cam.position.set(alvo.x + dir[0] * 120, alvo.y + dir[1] * 120, alvo.z + dir[2] * 120); cam.lookAt(alvo);
    const esc = [];
    scene.traverse(o => { if (o.isGridHelper || o.isLine || (o.name && /grid|ground|helper|axes|outline/i.test(o.name))) { if (o.visible) { o.visible = false; esc.push(o); } } });
    r.render(scene, cam);
    Blockbench.writeFile(pasta + nome, { content: r.domElement.toDataURL('image/png'), savetype: 'image' });
    esc.forEach(o => o.visible = true); r.dispose();
  };
  for (const m of lista) {
    try {
      const f = await ler(m.arquivo);
      loadModelFile(f);
      await espera(900);
      if (m.textura && !Texture.all.length) { new Texture().fromPath(m.textura).add(false); await espera(500); }
      Canvas.updateAll(); await espera(200);
      const cab = Group.all.find(g => m.osso.test(g.name));
      const caixa = new THREE.Box3();
      const cubos = [];
      (cab ? cab.children : []).forEach(function anda(ch) {
        if (ch instanceof Group) ch.children.forEach(anda);
        else if (ch instanceof Cube) cubos.push(ch);
      });
      if (m.soCranio) { const c = cubos.find(c => m.soCranio.test(c.name)) || cubos[0]; cubos.length = 0; if (c) cubos.push(c); }
      cubos.filter(c => c.size().every(v => v > 0)).forEach(c => { c.mesh.updateMatrixWorld(true); caixa.union(new THREE.Box3().setFromObject(c.mesh)); });
      const alvo = caixa.isEmpty() ? new THREE.Vector3(0, 40, 0) : caixa.getCenter(new THREE.Vector3());
      const tam = caixa.isEmpty() ? null : caixa.getSize(new THREE.Vector3());
      let ymax = -1e9, ymin = 1e9; Cube.all.forEach(c => { c.mesh.updateMatrixWorld(true); const b = new THREE.Box3().setFromObject(c.mesh); ymax = Math.max(ymax, b.max.y); ymin = Math.min(ymin, b.min.y); });
      foto(alvo, [0, 0.12, -1], m.nome + '_frente.png');
      foto(alvo, [-0.62, 0.3, -0.72], m.nome + '_34.png');
      foto(alvo, [-1, 0.05, -0.02], m.nome + '_lado.png');
      out.push({ nome: m.nome, cubos: Cube.all.length, cabeca: tam ? [tam.x, tam.y, tam.z].map(v => +v.toFixed(1)) : null, altura: +(ymax - ymin).toFixed(1), cubosCabeca: cubos.length });
      Project.saved = true; await Project.close(true); await espera(300);
    } catch (e) { out.push({ nome: m.nome, erro: String(e) }); try { Project.saved = true; await Project.close(true); } catch (e2) {} }
  }
  return out;
};
"ok";
