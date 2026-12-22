"""Esporocó v8b — juba de costas: a faixa de brilho no alto de CADA peça e as mechas desalinhadas marcavam os
degraus ("torre de caixas"). Agora as mechas seguem o x do MUNDO (continuam de uma peça para a outra, em S) e o
brilho é um só, na altura da nuca."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''  const massa = (y1, fase = 0) => (f, i, j, w, h) => {
    const y = y1 - j - 0.5;''',
 '''  const massa = (y1, fase = 0, x0 = null) => (f, i, j, w, h) => {
    const y = y1 - j - 0.5;'''),
('''      const u = i + (Math.floor(j / 3) % 2);
      const k = (((u + fase) % 5) + 5) % 5;
      if (k === 4) return T(Math.min(4, Math.round(v) + 1));
      if (j === 1 && k !== 3) return T(Math.max(0, Math.round(v) - 1));
      return T(Math.round(v));''',
 '''      // v8b: mechas pelo x do MUNDO (continuam entre as peças), em S: a separação anda 1 px a cada 4 px de altura
      const xm = (x0 === null ? i : x0 + w - 1 - i) + 40 + (Math.floor(y / 4) % 2);
      const k = xm % 5;
      if (k === 4) return T(Math.min(4, Math.round(v) + 1));
      if (y > 30 && y < 32 && k !== 3) return T(Math.max(0, Math.round(v) - 1));   // um brilho só, na nuca
      if (k === 0 && y < 30) return T(Math.max(0, Math.round(v) - 1) === Math.round(v) ? Math.round(v) : Math.round(v));
      return T(Math.round(v));'''),
('''  C("crina", [-7, 25, 1], [14, 9, 4], massa(34, 1), { nome: "crina_nuca" });''',
 '''  C("crina", [-7, 25, 1], [14, 9, 4], massa(34, 1, -7), { nome: "crina_nuca" });'''),
('''  C("juba", [-9, 18, 3], [18, 8, 4], massa(26, 3), { nome: "juba_meio" });
  C("juba", [-6, 13, 5], [12, 6, 3], massa(19, 1), { nome: "juba_baixo" });''',
 '''  C("juba", [-9, 18, 3], [18, 8, 4], massa(26, 3, -9), { nome: "juba_meio" });
  C("juba", [-6, 13, 5], [12, 6, 3], massa(19, 1, -6), { nome: "juba_baixo" });'''),
])
print('ok')
