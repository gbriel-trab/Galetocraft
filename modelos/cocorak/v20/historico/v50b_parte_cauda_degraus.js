// Cocórak — CAUDA (parte 5/6). v50 — dono: "só melhore a cauda dele e o modelo estará aprovado: deixe algo mais
// natural e harmônico com o resto do corpo, a cauda é a arma principal dele então tem que ser comprida e forte".
//
// Estudo da ficha (perfil, costas, rinha e o detalhe "CAUDA"): uma PLUMA grossa e cheia, quase da largura do corpo,
// que nasce baixa nas costas, sobe para trás e cuja ponta curva PARA A FRENTE na altura da crista; de costas, um OVO
// grande com faixas roxas largas que dão a volta; na rinha, comprida para trás. A v49 era 3 caixas + um disco de planos.
// 1ª tentativa da v50 (historico/v50a): corrente de elos GIRADOS — forma certa, mas as quinas das dobras destoavam do
// corpo. Agora a pluma é feita como o CORPO (caixas retas em degrau + chanfro): harmonia com o resto.
//
// 5 fileiras em degrau (perfil z, y; largura w em x) formando um ovo inclinado para trás com o topo dobrando para a
// frente; cada fileira num osso (balanço em onda no idle). Chanfro: 2ª caixa 4 u mais estreita e 3 u mais comprida.
window.PARTE_cauda = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  //  osso      pivô (y, z)   caixa: y0 y1   z0 z1   w
  const F = [
    ["cauda", [22, 12], 13, 28, 10, 37, 22],    // raiz (sai das costas baixas)
    ["cauda2", [30, 20], 25, 45, 13, 48, 26],   // o mais grosso e o que mais vai para trás
    ["cauda3", [44, 22], 41, 56, 15, 46, 24],
    ["cauda4", [53, 22], 52, 61, 15, 40, 18],
    ["cauda5", [60, 20], 58.5, 65, 11, 32, 12], // topo dobrando para a frente
  ];
  // 3 faixas roxas largas (y do mundo no meio da cauda) que dão a volta; nos lados descem em curva para a frente e
  // terminam num gancho (detalhe "CAUDA")
  const FAIXAS = [21, 36.5, 51.5], ESP = 2.3;
  const faixa = (f, y, z, x) => {
    for (const yb of FAIXAS) {
      if (f === "east" || f === "west") {
        const yc = yb + 2.2 * Math.sin(Math.PI * Math.min(1, Math.max(0, (z - 14) / 34)));   // arco ao longo da cauda
        if (Math.abs(y - yc) < ESP && z > 17) return Math.abs(y - yc) > ESP - 0.8 ? 3 : 2;
        const r = Math.hypot(z - 19.5, y - (yb + 3.2));                                      // gancho na ponta da frente
        if (r > 1.3 && r < 3.1 && (z < 19.5 || y > yb + 3.2)) return r > 2.4 ? 3 : 2;
      } else if (f === "south" || f === "north") {
        const yc = yb + 1.6 * Math.cos(Math.PI * x / 26);                                    // de costas: faixa em arco
        if (Math.abs(y - yc) < ESP) return Math.abs(y - yc) > ESP - 0.8 ? 3 : 2;
      }
    }
    return 0;
  };
  const pinta = (de, tam) => (f, i, j, w, h) => {
    let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2;
    if (f === "north" || f === "south") x = de[0] + (f === "north" ? i : w - 1 - i) + 0.5;
    if (f === "east" || f === "west") z = de[2] + (f === "east" ? w - 1 - i : i) + 0.5;
    if (f === "up" || f === "down") { x = de[0] + (w - 1 - i) + 0.5; z = de[2] + j + 0.5; y = f === "up" ? de[1] + tam[1] : de[1]; }
    const t = faixa(f, y, z, x); if (t) return tom("kroxo", t);
    // degradê: raiz dourado fundo → topo claro; luz fraca por face (estudo 2)
    let v = 2.3 - 1.4 * Math.min(1, Math.max(0, (y - 13) / 52));
    if (f === "up") v -= 0.8; else if (f === "down") v += 0.8; else if (f === "south") v += 0.4; else if (f === "north") v += 0.2;
    return PC.sv("kouro", v, i, j);
  };
  let pai = "corpo";
  for (const [osso, [py, pz], y0, y1, z0, z1, w] of F) {
    G(osso, pai, [0, py, pz]); pai = osso;
    const de = [-w / 2, y0, z0], tam = [w, y1 - y0, z1 - z0];
    C(osso, de, tam, pinta(de, tam), { nome: `${osso}_massa` });
    if (w > 14) {                                   // chanfro: mais estreita, um pouco mais baixa, mais comprida
      const db = [-(w - 4) / 2, y0 + 0.5, z0 - 1.5], tb = [w - 4, y1 - y0 - 1, z1 - z0 + 3];
      C(osso, db, tb, pinta(db, tb), { nome: `${osso}_chanfro` });
    }
  }
  // penas na borda de FORA (planos em x = 0: de lado leem pena, de frente/costas ficam de quina)
  const dente = (u, P, A) => { const p = ((u / P) % 1 + 1) % 1; return A * (1 - Math.abs(2 * p - 1)); };
  C("cauda2", [0, 26, 49.5], [0, 18, 4.5], (f, i, j, w, h) => {      // trás do meio: pontas para trás
    const zz = (w - 1 - i) + 0.5, y = 26 + h - j - 0.5;
    if (zz > 0.6 + dente(y, 5, 3.8)) return null;
    return tom("kouro", zz > 2 ? 1 : 2);
  }, { nome: "cauda_franja_tras" });
  C("cauda3", [0, 56, 18], [0, 4.5, 27], (f, i, j, w, h) => {        // topo do alto: pontas para cima
    const zz = 18 + (w - 1 - i) + 0.5, e = h - j - 0.5;
    if (e > 0.6 + dente(zz, 5, 3.8)) return null;
    return tom("kouro", e > 2 ? 0 : 1);
  }, { nome: "cauda_franja_topo" });
  C("cauda5", [0, 60, 3], [0, 7, 9], (f, i, j, w, h) => {             // ponta: pena dobrando para a frente
    const zz = (w - 1 - i) + 0.5, meia = 3.4 * Math.pow(Math.min(1, zz / 9), 0.7);
    if (Math.abs(j + 0.5 - h / 2 + 0.8) > meia) return null;
    return tom("kouro", zz < 4 ? 0 : 1);
  }, { nome: "cauda_ponta_pena" });
  return Cube.all.length;
};
"ok";
