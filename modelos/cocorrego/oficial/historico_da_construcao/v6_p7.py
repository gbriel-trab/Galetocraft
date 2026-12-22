import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


s = open('parte_crista.js', encoding='utf8').read()
i0 = s.index("  const LADO = ["); i1 = s.index("  const cor = ch =>")
s = s[:i0] + '''  // v18e: juba MAIOR (na ficha ela tem ~metade da altura da cabeça e passa bem da nuca): perfil 20 × 12
  const LADO = [
    "........c...........",
    ".......cb....c......",
    "......cbb...cb......",
    ".....cbbb..cbb...c..",
    "....cbbbb.cbbb..cb..",
    "...cbbbbbbbbbb.cbb.c",
    "..cbbbbbbbbbbbbbbbcb",
    ".cbbbbbbbbbbbbbbbbb.",
    "cbbbbbbbbbbbbbbbbb..",
    "bbbbbdbbbbbdbbbbb...",
    "bbbddbbbbddbbbb.....",
    "ddddddddddddd.......",
  ];
  LADO.forEach((l, k) => { if (l.length !== 20) throw new Error("LADO linha " + k + " " + l.length); });
''' + s[i1:]
i0 = s.index("  const FRENTE = ["); i1 = s.index("  const frenteP =")
s = s[:i0] + '''  const FRENTE = [
    ".......cc.......",
    "......cbbc......",
    "......bbbb......",
    "..c...bbbb...c..",
    ".cbc..bbbb..cbc.",
    ".bbbc.bbbb.cbbb.",
    "cbbbb.bbbb.bbbbc",
    "bbbbbcbbbbcbbbbb",
    "bbbbbbbbbbbbbbbb",
    "bbbbbbbddbbbbbbb",
    "bdbbbbbddbbbbbdb",
    ".ddbbbddddbbbdd.",
  ];
  FRENTE.forEach((l, k) => { if (l.length !== 16) throw new Error("FRENTE linha " + k + " " + l.length); });
''' + s[i1:]
open('parte_crista.js', 'w', encoding='utf8').write(s)
troca('parte_crista.js', [
('''  C("crista", [-3, 53, -9], [6, 4, 11], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 53, -9] });''',
 '''  C("crista", [-3, 53, -9], [6, 5, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 53, -9] });'''),
('''  C("crista", [0, 53, -9], [0, 10, 16], lado, { nome: "crista_lado_m" });''',
 '''  C("crista", [0, 53, -9], [0, 12, 20], lado, { nome: "crista_lado_m" });'''),
('''    C(`crista_lado_${l}`, [3 * s, 50, -9], [0, 10, 16], lado, { nome: `crista_lado_${l}` });''',
 '''    C(`crista_lado_${l}`, [3 * s, 50, -9], [0, 12, 20], lado, { nome: `crista_lado_${l}` });'''),
('''  C("crista", [-7, 52.5, -5.5], [14, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 53, -5.5] });''',
 '''  C("crista", [-8, 52.5, -5.5], [16, 12, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 53, -5.5] });'''),
])
# capuz em 2 degraus (o bloco único lia "mochila" de lado): rolo de cima menor
troca('parte_tronco.js', [
('''  C("corpo", [-14, 33, 9], [28, 9, 6], capuz, { nome: "capuz" });''',
 '''  C("corpo", [-14, 33, 9], [28, 7, 6], capuz, { nome: "capuz" });
  C("corpo", [-12, 40, 9], [24, 3, 4], capuz, { nome: "capuz_rolo" });'''),
])
print('ok')
