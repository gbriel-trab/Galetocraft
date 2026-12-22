p = 'lib.js'
s = open(p, encoding='utf8').read()
a = s[s.index("  // v18c: pontilhado ORDENADO"):s.index("  const sv = (r, v, i, j, k = 0)")]
b = '''  // v18d: pontilhado só na faixa de transição entre dois tons (35–65 %), sorteado por um ruído branco de boa
  // qualidade (seno): manchas orgânicas como nas texturas do Cobblemon. O hash antigo desenhava "labirintos" e a
  // matriz de Bayer virava xadrez.
  const ruido = (i, j, k) => { const x = Math.sin(i * 12.9898 + j * 78.233 + k * 37.719) * 43758.5453; return x - Math.floor(x); };
  const dth = (v, i, j, k = 0) => {
    const f = v - Math.floor(v), t = Math.floor(v);
    if (f >= 0.65) return t + 1;
    if (f <= 0.35) return t;
    return ruido(i, j, k + SEM) < (f - 0.35) / 0.3 ? t + 1 : t;
  };
'''
s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)
print('ok')
