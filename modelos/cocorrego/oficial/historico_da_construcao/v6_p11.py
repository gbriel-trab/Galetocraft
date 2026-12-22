def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)

troca('parte_crista.js', [
('''    C(`crista_lado_${l}`, [3 * s, 50, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });''',
 '''    C(`crista_lado_${l}`, [3 * s, 47, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });   // v20: 5 px mais baixos (de frente somem atrás das folhas)'''),
])
troca('parte_mangas.js', [
('''    if (f === "up") return tom("azulclaro", 4);
    if (f === "down") return tom("azul", 2);
    if (j < 2) return tom("azulclaro", 3);
    if (i % 4 === 0) return tom("azul", 2);
    return tom("azulclaro", 2);''',
 '''    if (f === "up") return tom("azulclaro", 4);
    if (f === "down") return tom("azulclaro", 3);
    if (j < 3) return tom("azulclaro", 3);                         // 1 linha dentro da boca + 2 lisas à mostra
    if (i % 4 === 0) return tom("azul", 2);
    return tom("azulclaro", 2);'''),
('''    C(mo, [X(s, 3, 16)[0], 11, -6.5], [13, 7, 13], mao, { nome: mo });
    C(mo, [X(s, 3, 16)[0], 9, 0], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [9.5 * s, 9, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    C(mo, [X(s, 3, 16)[0], 13, -6.5], [13, 5, 13], mao, { nome: mo });
    C(mo, [X(s, 3, 16)[0], 11, 0], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [9.5 * s, 11, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });'''),
])
print('ok')
