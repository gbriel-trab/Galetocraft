"""Esporocó v8a — close do rosto v7 × ficha: a fenda com a barra preta reta lia "sonolenta / viseira". Na ficha o olho
é puxado (canto de fora mais alto) e o verde aparece bem.
- delineado em DEGRAU: 3 px na linha do olho e o canto de fora 1 px acima, continuando no cílio por cima da crina;
- o branco do canto de fora fica com 2 px de altura (olho amendoado, "gatinho");
- íris em 2 verdes claros (a pupila escura apagava o verde)."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_cabeca.js', [
('''    "..........",
    "eeee..eeee",
    "kkkk..kkkk",
    "WGPW..WPGW",
    ".r......r.",''',
 '''    "..........",
    "keee..eeek",
    "Wkkk..kkkW",
    "WGPW..WPGW",
    ".r......r.",'''),
('''ch === "P" ? tom("iris", 3)''', '''ch === "P" ? tom("iris", 2)'''),
('''    if (j === 2 && k <= 1) return tom("pretoc", 4);                  // de lado: a linha de cílios dobra a quina…
    if (j === 1 && k === 2) return tom("pretoc", 4);                 // …e sobe (o cílio puxado)
    if (j === 0 && k === 3) return tom("pretoc", 4);
    if (j === 1 && k <= 1) return tom("corado", 1);                  // pálpebra
    if (j === 3 && k === 0) return tom("alvo", 0);''',
 '''    if (j === 1 && k <= 1) return tom("pretoc", 4);                  // de lado: o delineado dobra a quina…
    if (j === 0 && k === 2) return tom("pretoc", 4);                 // …e sobe (o cílio puxado)
    if ((j === 2 || j === 3) && k === 0) return tom("alvo", 0);      // canto branco do olho'''),
])
troca('parte_crina.js', [
('''    "bbcbbbbbbbbbbb",
    "bbcbbd......bk",
    "bbcbd.......kb",''',
 '''    "bbcbbbbbbbbbkb",
    "bbcbbd......bb",
    "bbcbd.......db",'''),
])
print('ok')
