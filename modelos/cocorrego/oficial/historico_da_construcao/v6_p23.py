import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')
for f in ('parte_mangas', 'parte_crista', 'parte_tronco', 'parte_estampas', 'parte_pernas'):
    shutil.copy(f + '.js', f + '_v24.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


s = open('parte_tronco.js', encoding='utf8').read()
i0 = s.index("  const capuz = (f, i, j, w, h) => {"); i1 = s.index("  const faixa = (f, i, j, w, h) => {")
s = s[:i0] + '''  // v25: CAPUZ das costas como na ficha — um TRIÂNGULO largo de ombro a ombro que termina em ponta no meio das
  // costas, mais claro que o painel de trás (antes: placa retangular do mesmo tom com um V riscado).
  // Em cima, o rolo (caixa 26 × 5 × 3); embaixo, o pano em plano recortado 26 × 10.
  const capuz = (f, i, j, w, h) => {
    if (f === "up") return tom("marinho", 0);
    if (f === "down") return tom("marinho", 3);
    if (f === "south") return tom("marinho", j === 0 ? 0 : 1);     // borda de cima clara (rolo)
    return tom("marinho", 1);
  };
  const ponta = (f, i, j, w, h) => {
    const hw = w / 2 - j * 1.3, m = Math.abs(i + 0.5 - w / 2);    // meia largura em cada linha: 13 → 1,3
    if (m > hw) return null;
    if (m > hw - 1.3 || j === h - 1) return tom("marinho", 3);     // contorno do pano
    return sv("marinho", 0.9 + 0.9 * (j + 0.5) / h, i, j);
  };
''' + s[i1:]
open('parte_tronco.js', 'w', encoding='utf8').write(s)
troca('parte_tronco.js', [
('''  C("capuz", [-12, 33, 10], [24, 9, 3], capuz, { nome: "capuz" });
  C("capuz", [-7, 28, 13], [14, 5, 0], ponta, { nome: "capuz_ponta" });''',
 '''  C("capuz", [-13, 37, 10], [26, 5, 3], capuz, { nome: "capuz" });
  C("capuz", [-13, 27, 13], [26, 10, 0], ponta, { nome: "capuz_ponta" });'''),
# saia: 2 pregas discretas na frente, logo abaixo da faixa
('''      u = Math.floor(ax);                                           // espelhado: as ondas viram para o meio''',
 '''      if (y > 17 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // v25: prega do tecido
      u = Math.floor(ax);                                           // espelhado: as ondas viram para o meio'''),
])

# mangas: 2 dobras curtas em diagonal nas faces de fora (a face lisa 14 × 12 ficava vazia)
troca('parte_mangas.js', [
('''    return sv("laranja", 1.2 + 1.3 * (j + 0.5) / h, i, j);''',
 '''    if ((j >= 2 && j <= 6 && i === Math.floor(w * 0.3 + j * 0.4)) || (j >= 6 && j <= 10 && i === Math.floor(w * 0.62 + j * 0.25)))
      return tom("laranja", 3);                                    // v25: dobras do tecido
    return sv("laranja", 1.2 + 1.3 * (j + 0.5) / h, i, j);'''),
])
print('ok')
