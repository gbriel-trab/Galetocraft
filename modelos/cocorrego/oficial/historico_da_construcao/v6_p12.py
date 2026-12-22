p = 'parte_cabeca.js'
s = open(p, encoding='utf8').read()
a = '''    if (f === "north") {
      const ch = ROSTO[j][i];'''
b = '''    if (f === "north") {
      // v20: a espiral também de FRENTE, na bochecha de fora, abaixo do olho (na ficha de frente ela aparece dos 2 lados)
      const mi = i <= 4 ? i : (i >= w - 5 ? w - 1 - i : -1);
      if (mi >= 0 && j >= 7 && j <= 11 && MARCA[j - 7][mi] === "#") return tom("azulclaro", 0);
      const ch = ROSTO[j][i];'''
assert a in s
open(p, 'w', encoding='utf8').write(s.replace(a, b))
print('ok')
