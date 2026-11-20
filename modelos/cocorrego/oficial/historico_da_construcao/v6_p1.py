import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crista.js', [
('''  const FRENTE = [
    "......cc......",
    ".....cbbc.....",
    "..c..bbbb..c..",
    ".cbc.bbbb.cbc.",
    ".bbb.bbbb.bbb.",
    "cbbbcbbbbcbbbc",
    "bbbbbbddbbbbbb",
    "bdbbbbddbbbbdb",
    ".ddbbddddbbdd.",
  ];''', '''  const FRENTE = [
    "......cc......",
    ".....cbbc.....",
    ".....bbbb.....",
    "..c..bbbb..c..",
    ".cbc.bbbb.cbc.",
    ".bbb.bbbb.bbb.",
    "cbbbcbbbbcbbbc",
    "bbbbbbbbbbbbbb",
    "bbbbbbddbbbbbb",
    "bdbbbbddbbbbdb",
    ".ddbbddddbbdd.",
  ];'''),
('''  C("crista", [-2, 53, -7], [4, 6, 5], massa, { nome: "crista_miolo", rot: [-18, 0, 0], pivo: [0, 53, -4.5] });''',
 '''  C("crista", [-2, 53, -6], [4, 4, 6], massa, { nome: "crista_miolo", rot: [-18, 0, 0], pivo: [0, 53, -3] });   // escondido atrás do leque'''),
('''    C(`crista_lado_${l}`, [3 * s, 50, -9], [0, 10, 16], lado, { nome: `crista_lado_${l}` });''',
 '''    C(`crista_lado_${l}`, [3 * s, 48, -9], [0, 10, 16], lado, { nome: `crista_lado_${l}` });   // 3 px mais baixos: de frente somem atrás do leque'''),
('''  C("crista", [-7, 51, -4.5], [14, 9, 0], frenteP, { nome: "crista_leque", rot: [-18, 0, 0], pivo: [0, 51, -4.5] });''',
 '''  C("crista", [-7, 50.5, -5.5], [14, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 51, -5.5] });'''),
])
troca('parte_cabeca.js', [
# espiral com menos contraste (lia "alvo")
('''      if (m && m !== ".") return m === "o" ? tom("azulclaro", 0) : tom("azul", 1);''',
 '''      if (m && m !== ".") return m === "o" ? tom("azulclaro", 0) : tom("azulclaro", 3);'''),
# barbela em 2 lóbulos abertos embaixo
('''  const barbela = (f, i, j, w, h) => {
    if (f === "up") return tom("verm", 0);
    if (f === "down") return tom("verm", 3);
    if (f === "north") {
      if (j === 0) return tom("verm", (i === 1 || i === 2) ? 2 : 0);
      if (i === 1 || i === 2) return tom("verm", j === h - 1 ? 3 : (i === 1 ? 2 : 1));   // vinco entre os 2 lóbulos
      return tom("verm", j === h - 1 ? 2 : 1);
    }
    return tom("verm", 2);
  };''', '''  // lóbulo: brilho no canto de cima de fora, sombra embaixo e do lado de dentro
  const lobulo = s => (f, i, j, w, h) => {
    if (f === "up") return tom("verm", 0);
    if (f === "down") return tom("verm", 4);
    if (f === "north") {
      const fora = s < 0 ? i === 0 : i === w - 1, dentro = s < 0 ? i === w - 1 : i === 0;
      if (j === h - 1) return tom("verm", dentro ? 3 : 2);
      if (dentro) return tom("verm", 2);
      return tom("verm", (fora && j < 2) ? 0 : 1);
    }
    return tom("verm", 2);
  };'''),
('''  C("barbela", [-2, 38, -12], [4, 5, 2], barbela, { nome: "barbela" });''',
 '''  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("barbela", [s < 0 ? -3 : 0, 38, -12], [3, 5, 2], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -8 * s], pivo: [1.5 * s, 43, -11] });'''),
])
print('ok')
