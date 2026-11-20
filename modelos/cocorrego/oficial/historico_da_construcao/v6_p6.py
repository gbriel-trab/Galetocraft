p = 'parte_tronco.js'
s = open(p, encoding='utf8').read()
a = s[s.index("  const ponta = (f, i, j, w, h) => {"):s.index("  const faixa = (f, i, j, w, h) => {")]
b = '''  // ponta do capuz: plano recortado em V (os cantos escuros numa caixa liam 2 "olhos" nas costas)
  const PONTA = ["dnnnnnnnnnnnnd", ".dnnnnnnnnnnd.", "...dnnnnnnd...", ".....dnnd.....", "......dd......"];
  const ponta = (f, i, j) => { const ch = PONTA[j] && PONTA[j][i]; return (!ch || ch === ".") ? null : tom("marinho", ch === "d" ? 4 : 2); };
'''
s = s.replace(a, b)
a = '''  C("corpo", [-7, 29, 10], [14, 4, 4], ponta, { nome: "capuz_ponta" });'''
b = '''  C("corpo", [-7, 28, 15], [14, 5, 0], ponta, { nome: "capuz_ponta", rot: [-24, 0, 0], pivo: [0, 33, 15] });'''
assert a in s
s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)
print('ok')
