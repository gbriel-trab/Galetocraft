"""Esporocó v6 — 1º passe de pintura, depois da prancha de tamanho no jogo (v5):
- asas (parte_asas.js reescrito à parte): camada de baixo em verde-oliva, penas-folha com separação e filete;
- olho: branco puro e 1 px de sombra embaixo (o branco sumia no creme);
- botão de flor mais claro; borda das penas da cauda em verde-médio (contorno que se lê)."""
import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')
for f in os.listdir('.'):
    if f.startswith('parte_') and f.endswith('.js') and f != 'parte_asas.js':
        shutil.copy(f, f[:-3] + '_v5.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('lib.js', [
('''    iris: ["#c8e070", "#9cc840", "#74a530", "#4b7a26", "#2c4d1c"],       // olho verde
''',
 '''    iris: ["#c8e070", "#9cc840", "#74a530", "#4b7a26", "#2c4d1c"],       // olho verde
    alvo: ["#ffffff", "#f4f1ea", "#dcd6cc", "#b9b0a6", "#8f867e"],       // branco do olho (puro: tem de saltar do creme)
'''),
])
troca('parte_cabeca.js', [
('''    "..........",
    ".k......k.",
    ".Wkk..kkW.",
    ".WGP..PGW.",
    "..GP..PG..",
    "..........",''',
 '''    "..........",
    ".k......k.",
    ".Wkk..kkW.",
    ".WGP..PGW.",
    "..GP..PG..",
    "..dd..dd..",'''),
('''ch === "W" ? tom("cre", 0) : ch === "G"''', '''ch === "W" ? tom("alvo", 0) : ch === "G"'''),
('''    if (j === 3 && k === 1) return tom("cre", 0);''', '''    if (j === 3 && k === 1) return tom("alvo", 0);'''),
])
troca('parte_estampas.js', [
('''    return tom("cre", ch === "s" ? 3 : (v === 0 || u === 0) ? 0 : 1);''',
 '''    return tom("cre", ch === "s" ? 3 : (v === 0 || u === 0) ? 0 : 1);   // luz em cima e à esquerda'''),
])
troca('parte_cauda.js', [
('''    if (ch === "b") return tom("salvia", 3);
    return ch === "h" ? tom("vmed", 2) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);''',
 '''    if (ch === "b") return tom("vmed", 2);                             // contorno da folha
    return ch === "h" ? tom("vmed", 2) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);'''),
('''    return tom("salvia", ch === "b" ? 3 : j < 3 ? 3 : 2);''',
 '''    return ch === "b" ? tom("vmed", 2) : tom("salvia", j < 3 ? 3 : 2);'''),
])
print('ok')
