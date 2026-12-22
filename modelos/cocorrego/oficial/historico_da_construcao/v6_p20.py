p = 'lib.js'
s = open(p, encoding='utf8').read()
a = '''          if (unica.has(c.uuid) && unica.get(c.uuid) !== f) continue;'''
b = '''          if (unica.has(c.uuid) && unica.get(c.uuid) !== f) continue;
          if (fc.texture === null) continue;                       // face removida de um cubo (ex.: fundo da mão): não pinta'''
assert a in s
open(p, 'w', encoding='utf8').write(s.replace(a, b))
print('ok')
