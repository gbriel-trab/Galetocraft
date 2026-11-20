import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')
for f in ('parte_mangas', 'parte_crista', 'parte_tronco', 'parte_estampas'):
    shutil.copy(f + '.js', f + '_v23.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ---------- CRISTA: de frente, 3 FOLHAS de verdade num leque só; os planos de fora voltam a ficar baixos ----------
s = open('parte_crista.js', encoding='utf8').read()
i0 = s.index("  // v23: leque da frente 12 × 8"); i1 = s.index("  const frenteP =")
s = s[:i0] + '''  // v24 (revisão: "espinhos dos lados de uma torre"): leque da frente 16 × 10 com 3 FOLHAS — a do meio com 6 de
  // largura e topo arredondado (2, 4, 6), as de lado com 4, inclinadas para fora; m = 1 px marinho entre as folhas
  const FRENTE = [
    ".......cc.......",
    "......cbbc......",
    ".....cbbbbc.....",
    ".....bbbbbb.....",
    ".cc..bbbbbb..cc.",
    "cbbc.bbbbbb.cbbc",
    "bbbbmbbbbbbmbbbb",
    "bbbbmbbbbbbmbbbb",
    ".bbbbmbbbbmbbbb.",
    "..dddddddddddd..",
  ];
  FRENTE.forEach((l, k) => { if (l.length !== 16) throw new Error("FRENTE linha " + k + " " + l.length); });
''' + s[i1:]
open('parte_crista.js', 'w', encoding='utf8').write(s)
troca('parte_crista.js', [
('''  const frenteP = (f, i, j) => { const ch = FRENTE[j] && FRENTE[j][i]; return (!ch || ch === ".") ? null : cor(ch); };''',
 '''  const frenteP = (f, i, j) => {
    const ch = FRENTE[j] && FRENTE[j][i];
    if (!ch || ch === ".") return null;
    return ch === "m" ? tom("marinho", 2) : ch === "c" ? T(1) : cor(ch);
  };'''),
('''    G(`crista_lado_${l}`, "crista", [3 * s, 52, -10], [0, 25 * s, 0]);''',
 '''    G(`crista_lado_${l}`, "crista", [3 * s, 52, -10], [0, 12 * s, 0]);   // v24: quase paralelos de novo, escondidos atrás do leque'''),
('''  C("crista", [-6, 51.5, -7.5], [12, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });''',
 '''  C("crista", [-8, 51.5, -7.5], [16, 10, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });'''),
])

# ---------- MÃOS: pena lisa (sem nervura), degradê vertical, contorno azul nas pontas ----------
troca('parte_mangas.js', [
('''    if (j < 3) return tom("azulclaro", 4);                         // 1 linha dentro da boca + 2 de sombra de contato
    const k = i % 6;
    if (k === 0) return tom("azul", 2);
    return tom("azulclaro", k === 3 ? 2 : 3);
  };
  const pontas = (f, i, j, w, h) => {
    const k = i % 6;
    if (k === 0) return null;
    const c = Math.abs(k - 3);
    if (c > 2 - j) return null;
    return tom("azulclaro", c === 0 ? 2 : 3);
  };''',
 '''    if (j < 3) return tom("azulclaro", 4);                         // 1 linha dentro da boca + 2 de sombra de contato
    return tom(i % 6 === 0 ? "azul" : "azulclaro", i % 6 === 0 ? 2 : 3);   // v24: pena LISA (a nervura clara virava listra)
  };
  // pontas em V (5 → 3 → 1): miolo claro e contorno azul nas bordas, como o contorno escuro das penas da ficha
  const pontas = (f, i, j, w, h) => {
    const k = i % 6;
    if (k === 0) return null;
    const c = Math.abs(k - 3);
    if (c > 2 - j) return null;
    return c === 2 - j ? tom("azul", 2) : tom("azulclaro", 2);
  };'''),
])

# ---------- ESTAMPAS: símbolo em espiral 6 × 6 (o "S" lia a letra Z) e onda de caracol redondo ----------
troca('parte_estampas.js', [
('''  const ONDA = [
    "...www..",
    ".wwwwww.",
    "wwnnnwww",
    "wwnwnwww",
    "wwwwnwww",
  ];''',
 '''  // v24: arco centrado sobre o caracol e o gancho sem os pixels de canto (quadrado lia "grega")
  const ONDA = [
    "..wwww..",
    ".wwwwww.",
    "wwwnwwww",
    "wwnwnwww",
    "wwwwnwww",
  ];'''),
('''  const TOMOE = [".nnn.", "nwwnn", "nnwnn", "nnwwn", ".nnn."];''',
 '''  // v24: disco 6 × 6 de cantos cortados: aro azul, espiral branca e miolo marinho
  const TOMOE = [".aaaa.", "awwwwa", "awnnwa", "awnwwa", "awnnna", ".aaaa."];'''),
('''    return ch === "w" ? tom("branco", 1) : tom("marinho", 2);''',
 '''    return ch === "w" ? tom("branco", 1) : ch === "a" ? tom("azul", 2) : tom("marinho", 2);'''),
])
troca('parte_tronco.js', [
('''    for (const cx of [-9.5, 9.5]) {                                // tomoe 5 × 5 de cada lado
      const t = E.tomoe(Math.floor(x - cx + 2.5), Math.floor(36 - y));
      if (y < 36 && y > 31 && t) return t;
    }''',
 '''    const ax = Math.abs(x);
    if (ax > 6 && ax < 12 && y > 27 && y < 33) {                   // símbolo 6 × 6 de cada lado, fora da lapela
      const t = E.tomoe(Math.floor(ax - 6), Math.floor(33 - y));
      if (t) return t;
    }'''),
# rolo da gola: borda de fora clara e miolo em sombra (lia "bandeja de topo chato")
('''  const gola = (f, i, j, w, h) => {
    if (f === "up") return sv("marinho", 1.2, i, j);''',
 '''  const gola = (f, i, j, w, h) => {
    if (f === "up") return (i < 2 || i >= w - 2 || j < 2 || j >= h - 2) ? tom("marinho", 1) : tom("marinho", 3);'''),
])
print('ok')
