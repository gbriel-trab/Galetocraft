import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_mangas.js', [
# pontas das penas mais longas e afiladas (liam "painéis" com um dentinho)
('''  // pontas: cada pena desce 3 px e fecha em ponta (linha 0 = em cima)
  const PONTA = ["dlll", ".dld", "..d."];''',
 '''  // pontas: cada pena desce 4 px e afina até a ponta (linha 0 = em cima)
  const PONTA = ["dlll", ".dld", "..l.", "..d."];'''),
('''    C(mo, [X(s, 7, 15)[0], 10, 0], [8, 3, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [11 * s, 10, -6], [0, 3, 12], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    C(mo, [X(s, 7, 15)[0], 9, 0], [8, 4, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [11 * s, 9, -6], [0, 4, 12], pontas, { nome: `${mo}_pontas_lado` });'''),
])
troca('parte_pernas.js', [
# garra preta de 2 px de largura (a de 1 px sumia; na ficha as garras são marcantes)
('''      C(d, [cx - 0.5, 0, -12], [1, 2, 2], garra, { nome: d + "_garra" });''',
 '''      C(d, [cx - 1, 0, -12], [2, 2, 2], garra, { nome: d + "_garra" });'''),
])
print('ok')
