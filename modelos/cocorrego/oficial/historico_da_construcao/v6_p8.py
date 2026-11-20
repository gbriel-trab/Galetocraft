import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_estampas.js', [
('''  const ONDA = [
    "..www...",
    ".wwwww..",
    "wwnnwwww",
    "wwnwwwww",
  ];''', '''  // v19: onda GRANDE (8 × 5): crista branca com o caracol marinho 3 × 3 em gancho
  const ONDA = [
    "...www..",
    ".wwwwww.",
    "wwnnnwww",
    "wwnwnwww",
    "wwwwnwww",
  ];'''),
('''  const TOMOE = [".aaa.", "anwwa", "awnwa", "awwna", ".aaa."];''',
 '''  // v19: disco marinho com o "S" branco da onda (centro branco: não lê olho)
  const TOMOE = [".nnn.", "nwwnn", "nnwnn", "nnwwn", ".nnn."];'''),
('''    return ch === "w" ? tom("azulclaro", 2) : ch === "a" ? tom("azul", 1) : tom("marinho", 2);   // vírgulas azul-claras (brancas liam "olho")''',
 '''    return ch === "w" ? tom("branco", 1) : tom("marinho", 2);'''),
('''  const corda = (u, v, h) => {
    const k = (((u + v) % 3) + 3) % 3;
    if (k === 0) return tom("ouroc", 3);
    if (v === 0) return tom("ouroc", 0);
    if (v === h - 1) return tom("ouroc", 2);
    return tom("ouroc", 1);
  };''', '''  // v19: corda gorda de 5 px, torção em faixas diagonais de 2 px (clara / sombra)
  const corda = (u, v, h) => {
    const k = (((u + v) % 4) + 4) % 4;
    let t = k < 2 ? 1 : 3;
    if (v === 0) t -= 1;
    if (v === h - 1) t += 1;
    return tom("ouroc", Math.min(4, t));
  };'''),
])

troca('parte_tronco.js', [
# barra: a onda grande ocupa 5 linhas + 2 marinho
('''    if (jb >= 5) return tom("marinho", jb === 6 ? 3 : 2);
    const ch = jb >= 1 ? E.onda(u + 2, jb - 1) : null;
    if (ch) return ch === "w" ? tom("branco", jb >= 4 ? 2 : 1) : tom("marinho", 2);''',
 '''    if (jb >= 5) return tom("marinho", jb === 6 ? 3 : 2);
    const ch = jb >= 0 ? E.onda(u + 2, jb) : null;
    if (ch) return ch === "w" ? tom("branco", jb >= 3 ? 2 : 1) : tom("marinho", 2);'''),
# barriga/peito: camada de 1 px na frente, entre a faixa e os ombros (de lado deixa de ser parede reta)
('''  const ombros = (f, i, j, w, h) => {''',
 '''  const barriga = (f, i, j, w, h) => {
    if (f === "north") return frenteAlta(xw(f, i, w, -13), 37 - j - 0.5, i, j);
    if (f === "up") return tom("laranja", 1);
    if (f === "down") return tom("laranja", 4);
    return tom("laranja", 2);
  };
  const ombros = (f, i, j, w, h) => {'''),
('''  C("corpo", [-12, 37, -9], [24, 3, 18], ombros, { nome: "ombros" });''',
 '''  C("corpo", [-12, 37, -9], [24, 3, 18], ombros, { nome: "ombros" });
  C("corpo", [-13, 26, -12], [26, 11, 1], barriga, { nome: "barriga" });'''),
# faixa gorda, 1 px saliente em toda a volta
('''  C("corpo", [-14.5, 22, -12.5], [29, 4, 24], faixa, { nome: "faixa" });''',
 '''  C("corpo", [-16, 21, -13], [32, 5, 26], faixa, { nome: "faixa" });'''),
# rolo da gola: mais alto e mais fundo (a cabeça afunda nele)
('''  C("corpo", [-12, 39, -8], [24, 4, 17], gola, { nome: "gola" });''',
 '''  C("corpo", [-12, 38, -9], [24, 5, 19], gola, { nome: "gola" });'''),
('''    const z = s < 0 ? -12.4 : -12;''', '''    const z = s < 0 ? -13.4 : -13;'''),
# capuz: placa deitada nas costas (a caixa lia "mochila"), com a ponta recortada
('''  C("corpo", [-14, 33, 9], [28, 7, 6], capuz, { nome: "capuz" });
  C("corpo", [-12, 40, 9], [24, 3, 4], capuz, { nome: "capuz_rolo" });''',
 '''  G("capuz", "corpo", [0, 42, 10], [12, 0, 0]);                  // pendurado no rolo da gola, abre 12° embaixo
  C("capuz", [-12, 33, 10], [24, 9, 3], capuz, { nome: "capuz" });'''),
('''  C("corpo", [-7, 28, 15], [14, 5, 0], ponta, { nome: "capuz_ponta", rot: [-24, 0, 0], pivo: [0, 33, 15] });''',
 '''  C("capuz", [-7, 28, 13], [14, 5, 0], ponta, { nome: "capuz_ponta" });'''),
# nó, laços e borlas acompanham a faixa nova (frente em z −13)
('''  C("corpo", [-2, 22, -15], [4, 4, 3], no, { nome: "faixa_no" });''',
 '''  C("corpo", [-2, 21.5, -16], [4, 4, 3], no, { nome: "faixa_no" });'''),
('''    G(`laco_${l}`, "corpo", [2 * s, 24.5, -13.5], [0, 0, -22 * s]);
    C(`laco_${l}`, [X(s, 2, 7)[0], 23, -14], [5, 4, 1], laco, { nome: `faixa_laco_${l}` });''',
 '''    G(`laco_${l}`, "corpo", [2 * s, 24, -14.5], [0, 0, -22 * s]);
    C(`laco_${l}`, [X(s, 2, 7)[0], 22.5, -15], [5, 4, 1], laco, { nome: `faixa_laco_${l}` });'''),
('''    G(`borla_${l}`, "corpo", [x0 + 1.5, 22, -13.5], [3, 0, -7 * s]);
    C(`borla_${l}`, [x0, 14, -14.5], [3, 8, 2], borla, { nome: `borla_${l}` });''',
 '''    G(`borla_${l}`, "corpo", [x0 + 1.5, 21.5, -14.5], [3, 0, -7 * s]);
    C(`borla_${l}`, [x0, 13.5, -15.5], [3, 8, 2], borla, { nome: `borla_${l}` });'''),
])

troca('parte_pernas.js', [
('''    const cx = 6.5 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "cocorrego", [cx, 10, 0]);
    C(pn, [cx - 4, 4, -4], [8, 7, 8], calca, { nome: `${pn}_calca` });
    C(pn, [cx - 4.5, 3.5, -4.5], [9, 2, 9], cuff, { nome: `${pn}_tornozeleira` });
    G(p, pn, [cx, 4, 0]);
    C(p, [cx - 4, 0, -5], [8, 4, 8], pe, { nome: p });
    [-30 * s, 0, 30 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 1.5, -4], [0, yaw, 0]);
      C(d, [cx - 1.5, 0, -9], [3, 3, 5], dedo, { nome: d });
      C(d, [cx - 0.5, 0, -11], [1, 2, 2], garra, { nome: d + "_garra" });
    });
    C(p, [cx - 1.5, 0, 3], [3, 2, 3], dedo, { nome: p + "_dedo_tras" });''',
 '''    // v19: pata ROBUSTA (a de 8 × 4 sumia sob o corpo): base 10 × 5 × 9 e dedos 3 × 3 × 6 abertos ±28°
    const cx = 7 * s, pn = `perna_${l}`, p = `pe_${l}`;
    G(pn, "cocorrego", [cx, 10, 0]);
    C(pn, [cx - 4, 5, -4], [8, 6, 8], calca, { nome: `${pn}_calca` });
    C(pn, [cx - 4.5, 4.5, -4.5], [9, 2, 9], cuff, { nome: `${pn}_tornozeleira` });
    G(p, pn, [cx, 5, 0]);
    C(p, [cx - 5, 0, -5], [10, 5, 9], pe, { nome: p });
    [-28 * s, 0, 28 * s].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, p, [cx, 1.5, -4], [0, yaw, 0]);
      C(d, [cx - 1.5, 0, -10], [3, 3, 6], dedo, { nome: d });
      C(d, [cx - 0.5, 0, -12], [1, 2, 2], garra, { nome: d + "_garra" });
    });
    C(p, [cx - 1.5, 0, 4], [3, 2, 3], dedo, { nome: p + "_dedo_tras" });'''),
])
print('ok')
