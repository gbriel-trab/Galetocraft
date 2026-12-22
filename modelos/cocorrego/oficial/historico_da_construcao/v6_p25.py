def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)

troca('parte_mangas.js', [
('''    if ((j >= 2 && j <= 6 && i === Math.floor(w * 0.3 + j * 0.4)) || (j >= 6 && j <= 10 && i === Math.floor(w * 0.62 + j * 0.25)))
      return tom("laranja", 3);                                    // v25: dobras do tecido
    return sv("laranja", 1.2 + 1.0 * (j + 0.5) / h, i, j);         // termina em tom 2 liso (sem pontilhado junto da boca)''',
 '''    const v = 1.2 + 1.0 * (j + 0.5) / h;                           // termina em tom 2 liso (sem pontilhado junto da boca)
    // v25: 2 dobras curtas por face, em diagonal do ombro para a boca, só 1 tom abaixo do laranja do lugar
    if ((j >= 2 && j <= 5 && i === Math.floor(w * 0.3 + j * 0.4)) || (j >= 6 && j <= 9 && i === Math.floor(w * 0.62 + j * 0.25)))
      return tom("laranja", Math.min(4, PC.dth(v, i, j) + 1));
    return sv("laranja", v, i, j);'''),
])
troca('parte_tronco.js', [
('''      if (y > 17 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // v25: prega do tecido''',
 '''      if (y > 17 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // v25: prega do tecido (1 tom abaixo)'''),
])
print('ok')
