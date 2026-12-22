import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_tronco.js', [
# saia + barra numa caixa só (sem o degrau de 1 px, que deixava uma linha laranja nas costas)
('''  const saia = (f, i, j, w, h) => {
    const y = 23 - j - 0.5;
    if (f === "up") return tom("laranja", 2);
    if (f === "down") return tom("marinho", 4);
    if (f === "south") return costas(xw(f, i, w, -14), y, i, j);
    if (f === "north") {
      const x = xw(f, i, w, -14);
      if (Math.abs(x) < 1) return tom("marinho", 2);                // debrum da frente do quimono
      return LAR(y, i, j, j === 0 ? 0.8 : 0);                       // sombra sob a faixa
    }
    return lado(f, i, j, w, y);
  };
  // barra 7 px: 1 linha laranja, a onda de 4 px e 2 linhas marinho
  const barra = (f, i, j, w, h) => {
    const y = 16 - j - 0.5;
    if (f === "up") return tom("laranja", 3);
    if (f === "down") return tom("marinho", 4);
    if (f === "south") return costas(xw(f, i, w, -15), y, i, j);
    let u = i;
    if (f === "north") {
      const x = xw(f, i, w, -15), ax = Math.abs(x), ow = abertura(y);
      if (ax < ow) return tom("marinho", 3);                        // hakama aparecendo na abertura
      if (ax < ow + 1) return tom("marinho", 1);                    // debrum
      u = Math.floor(ax);                                           // espelhado: as ondas viram para o meio
    } else if (frente(f, i, w) < 0.28) return MAR(y, i, j);
    if (j >= h - 2) return tom("marinho", j === h - 1 ? 3 : 2);
    const ch = E.onda(u + 2, j - 1);
    if (ch) return ch === "w" ? tom("branco", j >= 4 ? 2 : 1) : tom("marinho", 2);
    return LAR(y, i, j);
  };''', '''  // saia + barra numa caixa só (30 × 14 × 24): em cima laranja com o debrum no meio; nos 7 px de baixo a barra
  // (1 linha laranja, a onda de 4 px e 2 linhas marinho) e a abertura da frente mostrando o hakama
  const saia = (f, i, j, w, h) => {
    const y = 23 - j - 0.5, jb = j - 7;                           // jb = linha dentro da barra (0..6)
    if (f === "up") return tom("laranja", 2);
    if (f === "down") return tom("marinho", 4);
    if (f === "south") return costas(xw(f, i, w, -15), y, i, j);
    let u = i;
    if (f === "north") {
      const x = xw(f, i, w, -15), ax = Math.abs(x), ow = y > 16 ? 1 : abertura(y);
      if (ax < ow) return tom("marinho", y > 16 ? 2 : 3);          // debrum em cima, hakama na abertura embaixo
      if (y <= 16 && ax < ow + 1) return tom("marinho", 1);
      u = Math.floor(ax);                                           // espelhado: as ondas viram para o meio
    } else if (frente(f, i, w) < 0.28) return MAR(y, i, j);
    if (jb >= 5) return tom("marinho", jb === 6 ? 3 : 2);
    const ch = jb >= 1 ? E.onda(u + 2, jb - 1) : null;
    if (ch) return ch === "w" ? tom("branco", jb >= 4 ? 2 : 1) : tom("marinho", 2);
    return LAR(y, i, j, j === 0 ? 0.8 : 0);                         // sombra sob a faixa
  };'''),
('''  C("corpo", [-15, 9, -12], [30, 7, 24], barra, { nome: "barra" });
  C("corpo", [-14, 16, -11], [28, 7, 22], saia, { nome: "saia" });''',
 '''  C("corpo", [-15, 9, -12], [30, 14, 24], saia, { nome: "saia" });'''),
# gola mais larga (aparece dos lados das bochechas) e lapelas mais grossas
('''  C("corpo", [-10, 39, -8], [20, 4, 17], gola, { nome: "gola" });''',
 '''  C("corpo", [-12, 39, -8], [24, 4, 17], gola, { nome: "gola" });'''),
('''    C("corpo", [8 * s - 2, 23.5, z], [4, 16, 1], lapela(s), { nome: `gola_lapela_${l}`, rot: [0, 0, 32.7 * s], pivo: [8 * s, 39, z + 0.5] });''',
 '''    C("corpo", [8 * s - 2.5, 23.5, z], [5, 16, 1], lapela(s), { nome: `gola_lapela_${l}`, rot: [0, 0, 32.7 * s], pivo: [8 * s, 39, z + 0.5] });'''),
('''    if (d <= 2.2) return tom("marinho", 2);                        // debaixo da lapela 3D''',
 '''    if (d <= 2.6) return tom("marinho", 2);                        // debaixo da lapela 3D'''),
('''    if (y > 27 && Math.abs(x) < xL(y, 1) - 2) {                    // V do peito: penugem azul-clara''',
 '''    if (y > 27 && Math.abs(x) < xL(y, 1) - 2.5) {                  // V do peito: penugem azul-clara'''),
# capuz da largura dos ombros (na ficha ele cobre as costas de manga a manga)
('''  C("corpo", [-12, 33, 9], [24, 9, 6], capuz, { nome: "capuz" });
  C("corpo", [-6, 29, 10], [12, 4, 4], ponta, { nome: "capuz_ponta" });''',
 '''  C("corpo", [-14, 33, 9], [28, 9, 6], capuz, { nome: "capuz" });
  C("corpo", [-7, 29, 10], [14, 4, 4], ponta, { nome: "capuz_ponta" });'''),
])
s = open('sessao.js', encoding='utf8').read()
a = "/^(torso|saia|barra|faixa|perna_|pe_)/"
assert a in s
open('sessao.js', 'w', encoding='utf8').write(s.replace(a, "/^(saia|faixa|perna_|pe_)/"))
print('ok')
