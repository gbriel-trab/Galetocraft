p = 'parte_mangas.js'
s = open(p, encoding='utf8').read()
a = '''    C(mo, [X(s, 3, 16)[0], 12, -6.5], [13, 6, 13], mao, { nome: mo });'''
b = '''    // sem a face de baixo: com o braço aberto ela aparecia de lado como um painel escuro atrás das pontas em V
    C(mo, [X(s, 3, 16)[0], 12, -6.5], [13, 6, 13], mao, { nome: mo }).faces.down.texture = null;'''
assert a in s
open(p, 'w', encoding='utf8').write(s.replace(a, b))
print('ok')
