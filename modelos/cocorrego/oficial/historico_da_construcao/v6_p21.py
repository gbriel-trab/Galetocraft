p = 'parte_crista.js'
s = open(p, encoding='utf8').read()
pares = [
('''  const FRENTE = [
    ".....cc.....",
    ".....bb.....",
    "....bbbb....",
    ".c..bbbb..c.",
    "cbb.bbbb.bbc",
    "bbbbbbbbbbbb",
    "bbbbbbddbbbb",
    ".dbbbddddbd.",
  ];''',
 '''  const FRENTE = [
    ".....cc.....",
    ".....bb.....",
    "....bbbb....",
    "....bbbb....",
    "....bbbb....",
    "....bbbb....",
    ".c..bbbb..c.",
    "cbb.bbbb.bbc",
    "bbbbbbbbbbbb",
    "bbbbbbddbbbb",
    ".dbbbddddbd.",
  ];'''),
('''    C(`crista_lado_${l}`, [3 * s, 50, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });''',
 '''    C(`crista_lado_${l}`, [3 * s, 47, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });   // 5 px abaixo do meio: de frente a folha do meio é a mais alta'''),
('''  C("crista", [-6, 51.5, -7.5], [12, 8, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });''',
 '''  C("crista", [-6, 51.5, -7.5], [12, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });'''),
]
for a, b in pares:
    assert a in s, a[:60]
    s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)
print('ok')
