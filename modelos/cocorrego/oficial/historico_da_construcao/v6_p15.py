p = 'parte_cabeca.js'
s = open(p, encoding='utf8').read()
pares = [
('''      if (ch === "W") return tom("branco", j === 5 ? 1 : 0);
      if (ch === "P") return tom("pretoc", 3);
      if (ch === "k") return tom("pretoc", 2);''',
 '''      // v21b: o olho tem de LER (lição do Pirococó r13: fenda escura não serve): branco no tom mais claro, íris
      // castanho-avermelhada (não preta, para não fundir com a pálpebra) e a pálpebra no preto da sobrancelha
      if (ch === "W") return tom("branco", 0);
      if (ch === "P") return tom("verm", 4);
      if (ch === "k") return tom("pretoc", 3);'''),
]
for a, b in pares:
    assert a in s, a[:60]
    s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)
print('ok')
