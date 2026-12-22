def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)

troca('parte_mangas.js', [
('''  // pontas em V de 2 px por pena (linha 0 = em cima)
  const pontas = (f, i, j, w, h) => {
    const k = i % 4;
    if (k === 0) return null;
    if (j === 0) return tom("azulclaro", 2);
    return k === 2 ? tom("azul", 2) : null;
  };''',
 '''  // v21: pontas de pena de 3 px (cheia, afinando com a borda azul, ponta) nas faces da mão, não mais em cruz no meio
  const pontas = (f, i, j, w, h) => {
    const k = i % 4;
    if (k === 0) return null;
    if (j === 0) return tom("azulclaro", 2);
    if (j === 1) return k === 2 ? tom("azulclaro", 2) : tom("azul", 2);
    return k === 2 ? tom("azul", 2) : null;
  };'''),
('''    C(mo, [X(s, 3, 16)[0], 11, 0], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [9.5 * s, 11, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    C(mo, [X(s, 3, 16)[0], 10, -6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 10, 6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 10, -6.5], [0, 3, 13], pontas, { nome: `${mo}_pontas_lado` });'''),
])
print('ok')
