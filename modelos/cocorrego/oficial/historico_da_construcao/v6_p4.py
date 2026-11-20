import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('lib.js', [
('''  const dth = (v, i, j, k = 0) => {
    const f = v - Math.floor(v); let t = Math.floor(v);
    if (f > 0.64) t += 1; else if (f > 0.36 && hsh(i * 7 + 3, j * 13 + 5, k) < 50) t += 1;
    return t;
  };''', '''  // v18c: pontilhado ORDENADO (matriz de Bayer 4 × 4) só na faixa de transição entre dois tons: pontos esparsos →
  // xadrez → quase cheio, como o pontilhado de pixel art feito à mão (o sorteio por hash desenhava "labirintos")
  const BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]];
  const dth = (v, i, j, k = 0) => {
    const f = v - Math.floor(v); let t = Math.floor(v);
    if (f >= 0.7) return t + 1;
    if (f <= 0.3) return t;
    const g = (f - 0.3) / 0.4;                                   // 0..1 dentro da faixa de transição
    return (g * 16 > BAYER[((i % 4) + 4) % 4][((j % 4) + 4) % 4] + 0.5) ? t + 1 : t;
  };'''),
])
troca('parte_estampas.js', [
('''    return ch === "w" ? tom("azulclaro", 0) : ch === "a" ? tom("azul", 1) : tom("marinho", 2);   // vírgulas azul-pálidas (brancas liam "olho")''',
 '''    return ch === "w" ? tom("azulclaro", 2) : ch === "a" ? tom("azul", 1) : tom("marinho", 2);   // vírgulas azul-claras (brancas liam "olho")'''),
])
troca('parte_crista.js', [
('''  const massa = (f, i, j, w, h) => f === "up" ? T(1) : f === "down" ? T(4) : sv("azul", 1.6 + 1.4 * (j + 0.5) / h, i, j);''',
 '''  // massa: em cima as penas deitadas para trás (riscos escuros ao comprido, pontas claras no fim), lados em degradê
  const massa = (f, i, j, w, h) => {
    if (f === "up") return (i % 3 === 1) ? T(3) : T(j >= h - 2 ? 1 : 2);
    if (f === "down") return T(4);
    return sv("azul", 1.8 + 1.4 * (j + 0.5) / h, i, j);
  };'''),
])
print('ok')
