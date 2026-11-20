p = 'parte_cabeca.js'
s = open(p, encoding='utf8').read()
pares = [
('''      const m = MARCA[j - 1] && MARCA[j - 1][k - 2];
      if (m === "#") return tom("azulclaro", 0);
      return L(1.6 + (j + 6) * 0.12, i, j);
    }
    return L(1.5 + (j + 6) * 0.12, i, j);''',
 '''      const m = MARCA[j] && MARCA[j][k - 2];                       // v22: nas 5 linhas de cima (o rolo da gola cobria a de baixo)
      if (m === "#") return tom("azulclaro", 0);
      return L(1.6 + (j + 4) * 0.12, i, j);
    }
    return L(1.5 + (j + 4) * 0.12, i, j);'''),
('''    C("cabeca", [X(s, 9, 10)[0], 39, -10], [1, 7, 10], bochecha(s), { nome: `bochecha_${l}` });''',
 '''    C("cabeca", [X(s, 9, 10)[0], 39, -10], [1, 9, 10], bochecha(s), { nome: `bochecha_${l}` });   // v22: até a altura do olho'''),
]
for a, b in pares:
    assert a in s, a[:60]
    s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)
print('ok')
