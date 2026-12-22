// Pirococó v120 — an9: a ASA ABERTA da briga pintada pela PROJEÇÃO do quadro EM RINHA da ficha (a ficha manda).
// O plano do leque (osso leque_e, escala 0 fora da briga) cobre a asa inteira do ombro à ponta. Cada texel da face de
// DENTRO (a que olha para a frente na briga) vai ao mundo na pose da briga, à tela da câmera d34 (o ângulo do quadro EM
// RINHA: bico para a direita) e daí ao quadro da ficha alinhado pela crista, pelo chão e pelo pescoço; dentro do
// contorno da asa erguida (polígono medido na ficha) a cor é quantizada nas rampas do modelo (vermelho pasa/pvinho e o
// ouro pcoberta); o fogo da ficha (na frente das primárias) vira vermelho de pena. A face de FORA leva o mesmo recorte em
// vermelho (a ficha de costas não tem ouro). Rodar DEPOIS do PINTAR_V80, com a animação da briga carregada.
window.LEQUE_FICHA_CFG = {
  ficha: 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/referencias/001_pirococo_ficha_galetario_v3.png',
  ofs: [560, 500],                                   // canto do recorte EM RINHA na ficha (o polígono é do recorte)
  poli: [[262, 135], [290, 118], [320, 103], [345, 92], [370, 86], [400, 72], [430, 62], [470, 58], [520, 62], [560, 70],
    [600, 82], [615, 95], [600, 106], [560, 118], [545, 135], [525, 150], [510, 175], [505, 210], [512, 245], [475, 232],
    [458, 275], [442, 312], [422, 292], [402, 330], [378, 342], [352, 322], [332, 348], [302, 382], [284, 335], [268, 300],
    [255, 250], [255, 180]],
  ref: { topo: 25, chao: 425, pescoco: 220, olho: [209, 87] },   // no recorte: ponta da crista, chão (garras), x do pescoço e o OLHO
  // an12 (crítico an11: a crista do modelo é bem mais alta que a da ficha — do elmo à ponta 0,12 H contra 0,07 H — e o
  // alinhamento pela crista erguia a asa inteira 0,11 H acima da cara) → alinha pelo OLHO (o do lado da câmera, pintado
  // na linha y 50 da cabeça) e pelo CHÃO; o olho da ficha medido no recorte (revisao/an2/olho_ficha.png)
  alinha: 'olho', olhoModelo: [2.0, 50.5, -5.7],
  fogoX: 420,                                         // à direita disto o laranja/amarelo é FOGO, não coberta
  // an10 (crítico an9: encher o fogo de vermelho deixava a ponta CORTADA reta, "espanador cortado com tesoura") → as 4
  // primárias de cima continuam ATÉ A PONTA da ficha, desenhadas como lâminas no recorte: [raiz x, y, ponta x, y,
  // meia-largura na raiz em px do recorte, tom]; a de cima vai a (631, 106), as outras recuam ~40 px e descem ~40 px
  // an11 (crítico an10): à direita disto só fica opaco o que está DENTRO de uma lâmina (o V vazio sai pela geometria, não
  // pela cor do fogo — as brasas viravam furos e fiapos); a garra vai ao pulso DA FICHA (o alto da mão dourada)
  // an13 (crítico an12: vão de fundo entre o flanco e a asa de 0,55 a 0,35 H) → a beira de dentro entra 10–40 px no corpo,
  // pintada de vinho (fica atrás do corpo no d34 e fecha o vão)
  raiz: [[262, 135], [255, 180], [255, 250], [268, 300], [284, 335], [302, 382], [262, 382], [240, 300], [236, 250], [240, 180], [250, 140]],
  soLaminaX: 520, garraFicha: [355, 120],   // an12 (crítico an11): o CENTRO da mão dourada, não o alto das unhas
  // (an11: em (335, 95) a garra ficava a 0,15 H do bico no d34; a ficha mede 0,26 H — a mão dourada vai até ~380)
  laminas: [[470, 80, 631, 106, 11, 1], [455, 110, 591, 146, 12, 2], [440, 140, 551, 186, 12, 1], [430, 175, 511, 226, 12, 2]],
  // an12: a câmera da projeção = a câmera ABERTA das medidas e do crítico (com a do GIF, mais perto, a perspectiva da
  // asa a 60 u do corpo deslocava a beira de cima na foto de medida); mais longe = mais perto do desenho chapado da ficha
  // an13 (crítico an12: a câmera aberta olha 13° de CIMA e a ficha é desenhada quase no nível do olho — a sombra do EM
  // RINHA mede 550 × 23 px, ~3° — então a ponta da asa, longe no fundo, subia na tela e ficava BAIXA no mundo: no 3/4 do
  // lado da asa ela caía até os pés) → a mesma direção e distância, só mais baixa: ~3,4°
  cam: { pos: [150, 47, -140], alvo: [-15, 34, 4], fov: 44, W: 500, H: 500 },
  anim: 'animation.pirococo.briga', t: 0,
  // an12 (crítico an11: as 4 primárias de cima terminavam ROMBUDAS e a beira toda tinha dentes de 1 px = 'luva rasgada')
  // → além de fu 470 as lâminas são DESENHADAS no espaço do texel (pixel a pixel): 6 → 4 de largura até 8 texels da
  // ponta, aí 4 4 3 3 2 2 1 1, a ponta clara num texel só, 1 px vinho embaixo, um arco leve (as de baixo caem) sem
  // tirar a ponta do lugar da ficha; antes, a BEIRA é limpa (texel com ≤ 2 vizinhos opacos sai, vazio com ≥ 6 enche)
  pontaX: 470, pontaW0: 6, pontaArco: [0.3, 0.8, 1.2, 1.0],
};
window.LEQUE_FICHA_PINTAR = async function (cfg) {
  cfg = Object.assign({}, window.LEQUE_FICHA_CFG, cfg || {});
  // ficha
  const img = new Image(); img.src = 'file:///' + cfg.ficha; await img.decode();
  const fc = document.createElement('canvas'); fc.width = img.width; fc.height = img.height; const fx = fc.getContext('2d'); fx.drawImage(img, 0, 0);
  const FD = fx.getImageData(0, 0, img.width, img.height).data;
  const naLamina = (x, y) => {   // [k, tom, beira] da lâmina mais de cima que contém o ponto
    for (let k = 0; k < cfg.laminas.length; k++) {
      const [rx, ry, px, py, hw0, tt] = cfg.laminas[k], dx = px - rx, dy = py - ry, L = Math.hypot(dx, dy);
      const t = ((x - rx) * dx + (y - ry) * dy) / (L * L), d = Math.abs(((x - rx) * dy - (y - ry) * dx) / L);
      if (t < 0 || t > 1) continue;
      const hw = hw0 * (t < 0.6 ? 1 : 1 - (t - 0.6) / 0.4 * 0.92);   // afina nos 40 % da ponta até ~1 px
      if (d <= hw) return [k, tt, d > hw - 1.6, t > 0.85];
    }
    return null;
  };
  const dentroP = (P, x, y) => { let c = false; for (let i = 0, j = P.length - 1; i < P.length; j = i++) { const [xi, yi] = P[i], [xj, yj] = P[j]; if (((yi > y) !== (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi) + xi)) c = !c; } return c; };
  const dentroPoli = (x, y) => { let c = false; const P = cfg.poli; for (let i = 0, j = P.length - 1; i < P.length; j = i++) { const [xi, yi] = P[i], [xj, yj] = P[j]; if (((yi > y) !== (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi) + xi)) c = !c; } return c; };
  // pose da briga e câmera
  Modes.options.animate.select();
  const an = Animation.all.find(a => a.name === cfg.anim); an.select(); Timeline.setTime(cfg.t); Animator.preview(); scene.updateMatrixWorld(true);
  const cam = new THREE.PerspectiveCamera(cfg.cam.fov, cfg.cam.W / cfg.cam.H, 1, 3000); cam.position.set(...cfg.cam.pos); cam.lookAt(new THREE.Vector3(...cfg.cam.alvo)); cam.updateMatrixWorld(true); cam.updateProjectionMatrix();
  const tela = (v) => { const p = v.clone().project(cam); return [(p.x + 1) / 2 * cfg.cam.W, (1 - p.y) / 2 * cfg.cam.H]; };
  // alinhamento: crista (ponto mais alto da cabeça), chão (y 0) e pescoço
  const crista = Group.all.find(g => g.name === 'crista').mesh; const bx = new THREE.Box3(); Cube.all.filter(c => /^(crista|cabelo|chifre|elmo)/.test(c.name)).forEach(c => bx.expandByObject(c.mesh));
  const pesc = new THREE.Vector3(); Group.all.find(g => g.name === 'pescoco').mesh.getWorldPosition(pesc);
  let k, paraFicha;
  if (cfg.alinha === 'olho') {
    const cab = Group.all.find(g => g.name === 'cabeca'); cab.mesh.updateMatrixWorld(true);
    const olho = new THREE.Vector3(...cfg.olhoModelo).sub(new THREE.Vector3(...cab.origin)).applyMatrix4(cab.mesh.matrixWorld);
    const sOlho = tela(olho), sChao = tela(new THREE.Vector3(olho.x, 0, olho.z));
    k = (cfg.ref.chao - cfg.ref.olho[1]) / (sChao[1] - sOlho[1]);
    paraFicha = (s) => [cfg.ref.olho[0] + (s[0] - sOlho[0]) * k, cfg.ref.olho[1] + (s[1] - sOlho[1]) * k];
    window.LEQUE_OLHO_MUNDO = olho.toArray();
  } else {
    const sTopo = tela(new THREE.Vector3(pesc.x, bx.max.y, pesc.z)), sChao = tela(new THREE.Vector3(pesc.x, 0, pesc.z)), sPesc = tela(pesc);
    k = (cfg.ref.chao - cfg.ref.topo) / (sChao[1] - sTopo[1]);
    paraFicha = (s) => [cfg.ref.pescoco + (s[0] - sPesc[0]) * k, cfg.ref.chao + (s[1] - sChao[1]) * k];
  }
  // paleta
  const R = PC.RAMPA, pal = [];
  for (const nome of ['pasa', 'pvinho', 'pcoberta']) R[nome].forEach((c, t) => pal.push({ nome, t, c }));
  const perto = (rgb, so) => { let m = 1e9, b = null; for (const p of pal) { if (so && !so.includes(p.nome)) continue; const d = (p.c[0] - rgb[0]) ** 2 * 0.3 + (p.c[1] - rgb[1]) ** 2 * 0.59 + (p.c[2] - rgb[2]) ** 2 * 0.11; if (d < m) { m = d; b = p; } } return b; };
  const amostra = (u, v) => { let r = 0, g = 0, b = 0, n = 0; for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) { const X = Math.round(u + dx * 1.5) + cfg.ofs[0], Y = Math.round(v + dy * 1.5) + cfg.ofs[1]; if (X < 0 || Y < 0 || X >= img.width || Y >= img.height) continue; const q = (Y * img.width + X) * 4; r += FD[q]; g += FD[q + 1]; b += FD[q + 2]; n++; } return n ? [r / n, g / n, b / n] : null; };
  // textura do plano
  const cubo = Cube.all.find(c => c.name === 'leque_e_penas'); const tex = Texture.all[0], ctx = tex.canvas.getContext('2d');
  const g = cubo.mesh.geometry, pos = g.attributes.position, uva = g.attributes.uv, nor = g.attributes.normal;
  const cantos = (lado) => { const vs = []; for (let i = 0; i < pos.count; i++) { const ny = nor.getY(i); if ((lado === 'down' && ny < -0.5) || (lado === 'up' && ny > 0.5)) vs.push({ w: new THREE.Vector3().fromBufferAttribute(pos, i).applyMatrix4(cubo.mesh.matrixWorld), u: uva.getX(i) * tex.width, v: (1 - uva.getY(i)) * tex.height }); } return vs; };
  const FUV = {};
  const pintaFace = (lado, desenho) => {   // desenho(rgb, fu, fv, lâmina)
    const vs = cantos(lado); const fcU = cubo.faces[lado].uv; const x0 = Math.min(fcU[0], fcU[2]), y0 = Math.min(fcU[1], fcU[3]), x1 = Math.max(fcU[0], fcU[2]), y1 = Math.max(fcU[1], fcU[3]);
    // bilinear: os 4 cantos (u, v) → mundo
    const u0 = Math.min(...vs.map(v => v.u)), u1 = Math.max(...vs.map(v => v.u)), v0 = Math.min(...vs.map(v => v.v)), v1 = Math.max(...vs.map(v => v.v));
    const canto = (uu, vv) => vs.find(v => Math.abs(v.u - uu) < 0.01 && Math.abs(v.v - vv) < 0.01).w;
    const A = canto(u0, v0), B = canto(u1, v0), Cc = canto(u0, v1), Dd = canto(u1, v1);
    const out = ctx.getImageData(x0, y0, x1 - x0, y1 - y0); let n = 0; const fuv = new Array((x1 - x0) * (y1 - y0)); FUV[lado] = { x0, y0, w: x1 - x0, h: y1 - y0, fuv };
    for (let py = y0; py < y1; py++) for (let px = x0; px < x1; px++) {
      const s = (px + 0.5 - u0) / (u1 - u0), t = (py + 0.5 - v0) / (v1 - v0);
      const w = A.clone().multiplyScalar((1 - s) * (1 - t)).add(B.clone().multiplyScalar(s * (1 - t))).add(Cc.clone().multiplyScalar((1 - s) * t)).add(Dd.clone().multiplyScalar(s * t));
      const [fu, fv] = paraFicha(tela(w)); const q = ((py - y0) * (x1 - x0) + (px - x0)) * 4; fuv[(py - y0) * (x1 - x0) + (px - x0)] = [fu, fv, w];
      let cor = null;
      const lam = naLamina(fu, fv);
      if ((dentroPoli(fu, fv) && fu <= cfg.soLaminaX) || lam) { const rgb = amostra(fu, fv); if (rgb) cor = desenho(rgb, fu, fv, lam); }
      if (!cor && cfg.raiz && dentroP(cfg.raiz, fu, fv)) cor = R.pvinho[1];
      if (cor) { out.data[q] = cor[0]; out.data[q + 1] = cor[1]; out.data[q + 2] = cor[2]; out.data[q + 3] = 255; n++; } else out.data[q + 3] = 0;
    }
    ctx.putImageData(out, x0, y0); return n;
  };
  const ehFogo = (rgb, fu) => fu > cfg.fogoX && rgb[0] > 200 && rgb[1] > 90 && rgb[2] < 170;
  const ehOuro = (rgb) => { const [r, gg, b] = rgb, mx = Math.max(r, gg, b), mn = Math.min(r, gg, b); const h = mx === mn ? 0 : (mx === r ? ((gg - b) / (mx - mn)) * 60 : mx === gg ? (2 + (b - r) / (mx - mn)) * 60 : (4 + (r - gg) / (mx - mn)) * 60); return h > 22 && h < 55 && mx > 150 && (mx - mn) / mx > 0.35; };
  // an10 (crítico an9): sem o rosa chiclete (pasa 0); o vermelho sai 1 degrau mais claro (a foto dava V 37–47 contra 60
  // na ficha); o ouro só nos 3 tons de cima (o 3º sai G 146 — o limiar da glowmask agora deixa passar)
  const VERM = ['pasa1', 'pasa2', 'pasa3', 'pvinho0', 'pvinho1', 'pvinho2'], SOBE = { pasa3: 'pasa2', pasa2: 'pasa1', pvinho2: 'pvinho1', pvinho1: 'pvinho0' };
  const corDe = (k) => { const m = k.match(/^([a-z]+)(\d)$/); return R[m[1]][+m[2]]; };
  const vermelho = (rgb) => { let m = 1e9, b = null; for (const k of VERM) { const c = corDe(k); const d = (c[0] - rgb[0]) ** 2 * 0.3 + (c[1] - rgb[1]) ** 2 * 0.59 + (c[2] - rgb[2]) ** 2 * 0.11; if (d < m) { m = d; b = k; } } return corDe(SOBE[b] || b); };
  const ouro = (rgb) => { let m = 1e9, b = null; for (let t = 0; t < 3; t++) { const c = R.pcoberta[t]; const d = (c[0] - rgb[0]) ** 2 * 0.3 + (c[1] - rgb[1]) ** 2 * 0.59 + (c[2] - rgb[2]) ** 2 * 0.11; if (d < m) { m = d; b = c; } } return b; };
  const lamCor = (lam, fora) => lam[2] ? R.pvinho[1] : R.pasa[Math.max(1, lam[1] - (lam[3] ? 1 : 0))];   // 1 px vinho entre as lâminas, a ponta 1 tom mais clara
  const nDentro = pintaFace('down', (rgb, fu, fv, lam) => {
    const fogo = ehFogo(rgb, fu), branco = rgb[0] > 230 && rgb[1] > 225 && rgb[2] > 225;
    if (lam && (fogo || branco || !dentroPoli(fu, fv) || fu > cfg.fogoX)) return lamCor(lam);
    if (fogo || branco) return null;                                   // o fogo fora das lâminas vira o V vazio entre as pontas
    if (ehOuro(rgb)) return ouro(rgb);
    return vermelho(rgb);
  });
  // face de FORA (crítico an9: só vermelho em 3 manchas = lona/asa de morcego) → as MESMAS cunhas de pena da face de dentro,
  // só nas rampas vermelhas (a ficha de costas: carmim com separação vinho); o ouro de dentro vira o vermelho do lugar
  const nFora = pintaFace('up', (rgb, fu, fv, lam) => {
    const fogo = ehFogo(rgb, fu), branco = rgb[0] > 230 && rgb[1] > 225 && rgb[2] > 225;
    if (lam && (fogo || branco || !dentroPoli(fu, fv) || fu > cfg.fogoX)) return lamCor(lam);
    if (fogo || branco) return null;
    if (ehOuro(rgb)) return R.pasa[(Math.round(fu / 6) % 2) ? 2 : 3];  // as cobertas viram cunhas vermelhas alternadas
    return vermelho(rgb);
  });
  tex.updateChangesAfterEdit && tex.updateChangesAfterEdit();
  // LIMPEZA (a linha de contorno da ficha virava PONTILHADO): cada texel vira a cor mais comum entre os 3 × 3 vizinhos
  // pintados (2 passadas); o recorte (alfa) não muda
  const moda = (lado) => {
    const fcU = cubo.faces[lado].uv; const x0 = Math.min(fcU[0], fcU[2]), y0 = Math.min(fcU[1], fcU[3]), w = Math.abs(fcU[2] - fcU[0]), h = Math.abs(fcU[3] - fcU[1]);
    for (let pass = 0; pass < (cfg.passadas ?? 2); pass++) {
      const src = ctx.getImageData(x0, y0, w, h), dst = ctx.createImageData(w, h); dst.data.set(src.data);
      for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
        const q = (y * w + x) * 4; if (!src.data[q + 3]) continue;
        const cont = {}; let best = null, bn = 0;
        for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) { const X = x + dx, Y = y + dy; if (X < 0 || Y < 0 || X >= w || Y >= h) continue; const r = (Y * w + X) * 4; if (!src.data[r + 3]) continue; const key = src.data[r] + ',' + src.data[r + 1] + ',' + src.data[r + 2]; cont[key] = (cont[key] || 0) + 1; if (cont[key] > bn) { bn = cont[key]; best = key; } }
        if (best && bn >= 4) { const [r, gg, b] = best.split(',').map(Number); dst.data[q] = r; dst.data[q + 1] = gg; dst.data[q + 2] = b; }
      }
      ctx.putImageData(dst, x0, y0);
    }
  };
  moda('down'); moda('up');
  // an11 (crítico an10: 121 px de FURO e fiapos soltos onde as brasas do fogo cortavam a asa) → limpa o ALFA: vazio cercado
  // de pena com ≤ 12 texels vira pena (a cor mais comum em volta); ilha opaca solta com ≤ 12 texels sai
  const limpaAlfa = (lado) => {
    const fcU = cubo.faces[lado].uv; const x0 = Math.min(fcU[0], fcU[2]), y0 = Math.min(fcU[1], fcU[3]), w = Math.abs(fcU[2] - fcU[0]), h = Math.abs(fcU[3] - fcU[1]);
    const D = ctx.getImageData(x0, y0, w, h), A = (x, y) => D.data[(y * w + x) * 4 + 3] > 0;
    const visto = new Uint8Array(w * h); let tapados = 0, tirados = 0;
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
      if (visto[y * w + x]) continue;
      const op = A(x, y), comp = [], fila = [[x, y]]; visto[y * w + x] = 1; let borda = false;
      while (fila.length) { const [cx, cy] = fila.pop(); comp.push([cx, cy]); if (cx === 0 || cy === 0 || cx === w - 1 || cy === h - 1) borda = true;
        for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) { const X = cx + dx, Y = cy + dy; if (X < 0 || Y < 0 || X >= w || Y >= h || visto[Y * w + X] || A(X, Y) !== op) continue; visto[Y * w + X] = 1; fila.push([X, Y]); } }
      if (comp.length > 12) continue;
      if (!op && !borda) {               // furo: vira pena
        const cont = {}; for (const [cx, cy] of comp) for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1], [1, 1], [-1, -1], [1, -1], [-1, 1]]) { const X = cx + dx, Y = cy + dy; if (X < 0 || Y < 0 || X >= w || Y >= h || !A(X, Y)) continue; const q = (Y * w + X) * 4, k = D.data[q] + ',' + D.data[q + 1] + ',' + D.data[q + 2]; cont[k] = (cont[k] || 0) + 1; }
        const k = Object.entries(cont).sort((a, b) => b[1] - a[1])[0]; if (!k) continue; const [r, gg, b] = k[0].split(',').map(Number);
        for (const [cx, cy] of comp) { const q = (cy * w + cx) * 4; D.data[q] = r; D.data[q + 1] = gg; D.data[q + 2] = b; D.data[q + 3] = 255; } tapados += comp.length;
      } else if (op) { for (const [cx, cy] of comp) D.data[(cy * w + cx) * 4 + 3] = 0; tirados += comp.length; }   // fiapo: sai
    }
    ctx.putImageData(D, x0, y0); return [tapados, tirados];
  };
  const limpo = { dentro: limpaAlfa('down'), fora: limpaAlfa('up') };
  window.LEQUE_FUV = FUV;
  // an12: BEIRA — 2 passadas: texel opaco com ≤ 2 vizinhos opacos (dos 8) sai; vazio com ≥ 6 vira a cor mais comum em volta
  const beira = (lado) => {
    const fcU = cubo.faces[lado].uv; const x0 = Math.min(fcU[0], fcU[2]), y0 = Math.min(fcU[1], fcU[3]), w = Math.abs(fcU[2] - fcU[0]), h = Math.abs(fcU[3] - fcU[1]);
    let tirados = 0, postos = 0;
    for (let pass = 0; pass < 2; pass++) {
      const D = ctx.getImageData(x0, y0, w, h), S = new Uint8ClampedArray(D.data);
      const op = (x, y) => x >= 0 && y >= 0 && x < w && y < h && S[(y * w + x) * 4 + 3] > 0;
      for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
        let n = 0; const cont = {};
        for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) { if (!dx && !dy) continue; if (!op(x + dx, y + dy)) continue; n++; const r = ((y + dy) * w + x + dx) * 4, k = S[r] + ',' + S[r + 1] + ',' + S[r + 2]; cont[k] = (cont[k] || 0) + 1; }
        const q = (y * w + x) * 4;
        if (S[q + 3] && n <= 2) { D.data[q + 3] = 0; tirados++; }
        else if (!S[q + 3] && n >= 6) { const k = Object.entries(cont).sort((a, b) => b[1] - a[1])[0][0].split(',').map(Number); D.data[q] = k[0]; D.data[q + 1] = k[1]; D.data[q + 2] = k[2]; D.data[q + 3] = 255; postos++; }
      }
      ctx.putImageData(D, x0, y0);
    }
    return [tirados, postos];
  };
  limpo.beira = { dentro: beira('down'), fora: beira('up') };
  // an12: PONTAS das primárias desenhadas no espaço do texel (o mapa texel → ficha é o FUV de cada face)
  const pontas = (lado) => {
    const F = FUV[lado]; const { x0, y0, w, h, fuv } = F; const D = ctx.getImageData(x0, y0, w, h);
    const perto = (U, V) => { let m = 1e9, b = null; for (let i = 0; i < fuv.length; i++) { const f = fuv[i]; if (!f) continue; const d = (f[0] - U) ** 2 + (f[1] - V) ** 2; if (d < m) { m = d; b = [i % w + 0.5, Math.floor(i / w) + 0.5]; } } return b; };
    const [r4x, r4y, p4x, p4y, h4] = cfg.laminas[cfg.laminas.length - 1];
    const beiraBaixo = (fu) => r4y + (fu - r4x) * (p4y - r4y) / (p4x - r4x) + h4;
    let limpos = 0;
    for (let i = 0; i < fuv.length; i++) { const f = fuv[i]; if (f && f[0] > cfg.pontaX && f[1] < beiraBaixo(f[0]) && D.data[i * 4 + 3]) { D.data[i * 4 + 3] = 0; limpos++; } }
    const pinta = (x, y, c) => { const q = (y * w + x) * 4; D.data[q] = c[0]; D.data[q + 1] = c[1]; D.data[q + 2] = c[2]; D.data[q + 3] = 255; };
    const LARG = [1, 1, 2, 2, 3, 3, 4, 4];   // da ponta para trás
    const ord = cfg.laminas.map((l, k) => [l, k]).reverse();   // de baixo para cima: a de cima cobre a de baixo
    let n = 0; const info = [];
    for (const [[rx, ry, px, py, hw0, tt], k] of ord) {
      const t0 = Math.max(0, (cfg.pontaX - rx) / (px - rx)), Sf = [rx + t0 * (px - rx), ry + t0 * (py - ry)];
      const S = perto(...Sf), T = perto(px, py), B = perto(Sf[0], Sf[1] + 12);
      const d = [T[0] - S[0], T[1] - S[1]], L = Math.hypot(d[0], d[1]); d[0] /= L; d[1] /= L;
      let nn = [-d[1], d[0]]; if ((B[0] - S[0]) * nn[0] + (B[1] - S[1]) * nn[1] < 0) nn = [-nn[0], -nn[1]];   // nn aponta para a lâmina de baixo
      const W0 = cfg.pontaW0, arco = cfg.pontaArco[k] || 0; info.push([k, S.map(v => +v.toFixed(1)), T.map(v => +v.toFixed(1)), +L.toFixed(1)]);
      for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
        const v = [x + 0.5 - S[0], y + 0.5 - S[1]], a = v[0] * d[0] + v[1] * d[1]; if (a < -0.5 || a > L + 0.5) continue;
        const pp = Math.max(0, Math.min(1, a / L)), centro = -arco * 4 * pp * (1 - pp);   // arqueia para CIMA no meio: a ponta cai
        const q = v[0] * nn[0] + v[1] * nn[1] - centro, resto = L - a;
        const wd = resto < 8 ? LARG[Math.max(0, Math.floor(resto))] : W0 + (4 - W0) * Math.min(1, a / Math.max(1, L - 8));
        if (q < -wd / 2 || q >= wd / 2) continue;
        let cor = R.pasa[tt];
        if (resto < 1) cor = R.pasa[1];                                   // a ponta clara num texel só
        else if (wd >= 3 && q >= wd / 2 - 1) cor = R.pvinho[1];           // 1 px vinho embaixo (separa da de baixo)
        pinta(x, y, cor); n++;
      }
    }
    ctx.putImageData(D, x0, y0); return { limpos, n, info };
  };
  limpo.pontas = { dentro: pontas('down'), fora: pontas('up') };
  tex.updateChangesAfterEdit && tex.updateChangesAfterEdit(); tex.updateMaterial && tex.updateMaterial(); Canvas.updateAllFaces && Canvas.updateAllFaces();
  // GARRA (crítico an10: no pulso do MODELO ela ficava a 0,05 H do bico; na ficha a 0,26 H) → o texel opaco da face de dentro
  // cujo (fu, fv) fica mais perto do pulso DA FICHA (o alto da mão dourada, recorte ≈ cfg.garraFicha)
  window.LEQUE_TOPO_PULSO = (() => {
    const F = FUV.down, D = ctx.getImageData(F.x0, F.y0, F.w, F.h); let melhor = null, dm = 1e9;
    for (let i = 0; i < F.fuv.length; i++) { if (!D.data[i * 4 + 3] || !F.fuv[i]) continue; const [fu, fv, w] = F.fuv[i]; const d = Math.hypot(fu - cfg.garraFicha[0], fv - cfg.garraFicha[1]); if (d < dm) { dm = d; melhor = w; } }
    window.LEQUE_GARRA_DIST = dm;
    return melhor && melhor.toArray();
  })();
  Blockbench.writeFile(PC_SAIDA + PC_ID + '.png', { content: tex.canvas.toDataURL('image/png'), savetype: 'image' });
  return { nDentro, nFora, limpo, garraDist: +window.LEQUE_GARRA_DIST.toFixed(1), k: +k.toFixed(2) };
};
"leque_ficha ok";
