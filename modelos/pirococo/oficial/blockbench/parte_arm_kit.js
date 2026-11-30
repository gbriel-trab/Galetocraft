// Pirococó #001 v91 — KIT DA ARMADURA (27/11). Cada peça da armadura é feita SOZINHA, no seu script e no seu osso, como
// uma parte do corpo (pedido do dono); a montagem só encaixa as peças no tronco no fim (window.ARM_PAI = "peito").
// Estudo (estudos/cobblemon/estudo_13_armadura): no Cobblemon a armadura é feita de CHAPAS FINAS (1 u, Samurott,
// Armarouge, Ceruledge) ou planos, giradas para abraçar o corpo (Corviknight: 2 lajes ±45° no peito; Armarouge: quadrado
// a 45° = peitoral em V; quadril: planos ±20–25°) e a peça é LIDA PELO CONTORNO; o desenho (prata, roxo, ouro) é pintura.
// O erro da v80: caixas retas sem contorno (as folhas da gola liam cinto de munição, a ombreira lia pedestal cinza).
// CHAPA RECORTADA: uma caixa fina cujas faces só pintam onde o ponto do mundo cai DENTRO do contorno da ficha medido
// (o resto fica transparente) — o contorno sai igual à ficha de qualquer inclinação, sem peça a mais.
window.PARTE_arm_kit = () => {
  const K = window.K;
  // ponto dentro do polígono
  K.dentro = (u, v, pts) => {
    let k = false;
    for (let a = 0, b = pts.length - 1; a < pts.length; b = a++) {
      const [xa, ya] = pts[a], [xb, yb] = pts[b];
      if ((ya > v) !== (yb > v) && u < (xb - xa) * (v - ya) / (yb - ya) + xa) k = !k;
    }
    return k;
  };
  // distância até a beira (testa os vizinhos a r u nas 4 direções e nas diagonais): 0 = dentro longe da beira
  K.beira = (u, v, pts, r = 0.8) => {
    const dirs = [[1, 0], [-1, 0], [0, 1], [0, -1]];
    const fora = dirs.filter(([a, b]) => !K.dentro(u + a * r, v + b * r, pts)).map(([a, b]) => [a, b]);
    return fora;   // lista das direções em que a beira está perto
  };
  // chapa recortada: forma(X, Y, Z, f) → [rampa, tom] ou null (transparente); coordenadas do MUNDO na pose parada.
  // Pintor próprio (o K.proj, quando o desenho devolve vazio, cai na amostra da ficha fora do mapa): calcula o ponto do
  // mundo de cada texel como o K.proj e pinta só o que a forma devolve.
  K.chapa = (osso, nome, de, tam, forma, opts = {}) => {
    // (r11, dono 28/11 "muita informação"): as faces de ESPESSURA de uma chapa fina ficam na beira da caixa e mostram só a
    // coluna do desenho que encosta nela — viravam FIAPOS soltos no ar (cabelo, crista, pontas da asa). Chapa fina (1,5 u
    // ou menos) agora é PLANO como no Cobblemon: só as 2 faces largas; opts.borda = true mantém a espessura (armadura,
    // unha: metal e garra precisam de corpo)
    const { borda, ...resto } = opts;
    const mn = Math.min(...tam), eixo = mn <= 1.5 ? tam.indexOf(mn) : -1;
    const largas = [["east", "west"], ["up", "down"], ["north", "south"]][eixo] || null;
    const p = (f, i, j, w, h) => {
      const c = p.cubo; if (!c) return null;
      if (largas && !borda && !largas.includes(f)) return null;
      let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2;
      if (f === "north") { x = de[0] + i + 0.5; z = de[2]; }
      else if (f === "south") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + tam[2]; }
      else if (f === "east") { x = de[0]; z = de[2] + (w - 1 - i) + 0.5; }
      else if (f === "west") { x = de[0] + tam[0]; z = de[2] + i + 0.5; }
      else if (f === "up") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + j + 0.5; y = de[1] + tam[1]; }   // (x espelhado: lição pintura-espelho-face-up)
      else { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + (h - 1 - j) + 0.5; y = de[1]; }
      const P = new THREE.Vector3(-x, y, z).sub(new THREE.Vector3(c.origin[0], c.origin[1], c.origin[2])).applyMatrix4(c.mesh.matrixWorld);
      const r = forma(-P.x, P.y, P.z, f, x, y, z);   // (+ as coordenadas LOCAIS da caixa, antes do giro)
      return r ? PC.tom(r[0], r[1]) : null;
    };
    p.__chapa = true;
    const c = PC.C(osso, de, tam, p, { nome, ...resto }); p.cubo = c; return c;
  };
  // DESENHO EM PIXEL (mapa de caracteres): linhas[r] = string, coluna c → caractere; COR = { ch: [rampa, tom] }
  K.px = (linhas, COR, r, c) => { const l = linhas[r]; const ch = l && l[c]; return ch && COR[ch] ? COR[ch] : null; };
  // LÂMINA SÓLIDA ORIENTADA (v120, crítico a5: "peça que se vê de todo ângulo = lâmina diagonal ou sólido; ache o giro,
  // não chute"): uma caixa L × W × D que vai da RAIZ B à PONTA T (coordenadas do arquivo) com a face larga da frente
  // (north) virada para a direção n (também do arquivo; é projetada ⟂ ao eixo). O giro sai da base ortonormal (sem busca):
  // eixo x local = B→T, z local = −n, y = z × x; Euler ZYX do Blockbench convertido para a convenção do arquivo.
  // desenho(t, v, f) → [rampa, tom] ou null: t = 0 na raiz → 1 na ponta; v ∈ [−0,5; 0,5] através da largura, com v > 0 na
  // beira que tem o MAIOR ref(ponto do mundo) (ex.: ref = Y → v > 0 é a beira de cima; ref = −|X| → a beira de dentro).
  K.lamina = (osso, nome, B, T, n, W, D, desenho, ref) => {
    const w = (p) => new THREE.Vector3(-p[0], p[1], p[2]);
    const Bw = w(B), Tw = w(T), ex = Tw.clone().sub(Bw); const L = Math.round(ex.length() * 2) / 2; ex.normalize();
    const nw = w(n).normalize(); const nn = nw.clone().sub(ex.clone().multiplyScalar(nw.dot(ex))).normalize();
    const ez = nn.clone().negate(), ey = ez.clone().cross(ex).normalize();
    const e = new THREE.Euler().setFromRotationMatrix(new THREE.Matrix4().makeBasis(ex, ey, ez), "ZYX");
    const g = (r) => r * 180 / Math.PI;
    const de = [B[0] - L, B[1] - W / 2, B[2] - D / 2], tam = [L, W, D];
    const p = (f, i, j, wf, hf) => {
      const c = p.cubo; if (!c) return null;
      let x = de[0] + L / 2, y = de[1] + W - j - 0.5, z = de[2] + D / 2;
      if (f === "north") { x = de[0] + i + 0.5; z = de[2]; }
      else if (f === "south") { x = de[0] + (wf - 1 - i) + 0.5; z = de[2] + D; }
      else if (f === "east") { x = de[0]; z = de[2] + (wf - 1 - i) + 0.5; }
      else if (f === "west") { x = de[0] + L; z = de[2] + i + 0.5; }
      else if (f === "up") { x = de[0] + (wf - 1 - i) + 0.5; z = de[2] + j + 0.5; y = de[1] + W; }
      else { x = de[0] + (wf - 1 - i) + 0.5; z = de[2] + (hf - 1 - j) + 0.5; y = de[1]; }
      if (p.sg === undefined) {
        const o = new THREE.Vector3(c.origin[0], c.origin[1], c.origin[2]);
        const mw = (lx, ly) => new THREE.Vector3(-lx, ly, de[2] + D / 2).sub(o).applyMatrix4(c.mesh.matrixWorld);
        const a = mw(de[0] + L / 2, de[1] + W), b = mw(de[0] + L / 2, de[1]);
        const rf = ref || ((q) => q.y);
        p.sg = rf(new THREE.Vector3(-a.x, a.y, a.z)) >= rf(new THREE.Vector3(-b.x, b.y, b.z)) ? 1 : -1;
      }
      const t = Math.max(0, Math.min(1, (de[0] + L - x) / L)), v = ((y - de[1]) / W - 0.5) * p.sg, wz = (z - de[2]) / D - 0.5;
      const r = desenho(t, v, f, wz);
      return r ? PC.tom(r[0], r[1]) : null;
    };
    const c = PC.C(osso, de, tam, p, { nome, rot: [-g(e.x), -g(e.y), g(e.z)], pivo: B });
    p.cubo = c; return c;
  };
  // osso raiz de uma peça: sozinha (raiz) ou encaixada (window.ARM_PAI)
  K.ossoArm = (nome, pivo) => PC.G(nome, window.ARM_PAI || null, pivo);
  return 0;
};
"ok";
