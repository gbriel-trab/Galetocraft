"""Esporocó v2 — depois de ver a v1: franja centrada, olho mais alto (3 linhas), barbela em 2 gotas separadas,
creme mais claro, leque da cauda deitado 42° com 2 penas largas e 2 marcas de olho."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''    "bbbbbd.bd..dbb",
    "bbbbd..d....bb",
    "bbbd........db",
    "bbd..........d",''',
 '''    "bbbbd.bb...dbb",
    "bbbd..d.....db",
    "bbd..........d",
    "bd............",'''),
])

troca('parte_cabeca.js', [
('''  const ROSTO = [
    "..........",
    "..........",
    "k........k",
    "kkkk..kkkk",
    "WGPW..WPGW",
    ".dd....dd.",
    "..........",
    "..........",
    ".dddddddd.",
  ];''',
 '''  // v2: olho de 3 linhas (a barra preta reta da v1 lia "óculos escuros"): cílio no canto de fora, pálpebra, e a
  // íris verde 2 × 2 (clara do lado de fora, escura do lado do bico) com o branco no canto de fora
  const ROSTO = [
    "..........",
    "k........k",
    "kkkk..kkkk",
    "WGPk..kPGW",
    ".GP....PG.",
    ".dd....dd.",
    "..........",
    "..........",
    ".dddddddd.",
  ];'''),
('''  const olho = ch => ch === "k" ? tom("pretoc", 4) : ch === "W" ? tom("cre", 0) : ch === "G" ? tom("iris", 1) : ch === "P" ? tom("iris", 4) : null;''',
 '''  const olho = ch => ch === "k" ? tom("pretoc", 4) : ch === "W" ? tom("cre", 0) : ch === "G" ? tom("iris", 1) : ch === "P" ? tom("iris", 3) : null;'''),
('''      return sv("cre", 0.8 + 0.9 * (j + 0.5) / h, i, j);
    }''',
 '''      return sv("cre", 1.0 + 0.7 * (j + 0.5) / h, i, j);
    }'''),
('''    if (j === 3 && k <= 1) return tom("pretoc", 4);
    if (j === 2 && k === 2) return tom("pretoc", 4);
    if (j === 4 && k === 0) return tom("cre", 0);
    return sv("cre", 1.1 + 0.9 * (j + 0.5) / h + (k >= 4 ? 0.8 : 0), i, j);    // sombra junto da crina''',
 '''    if (j === 2 && k === 0) return tom("pretoc", 4);
    if (j === 1 && k === 1) return tom("pretoc", 4);
    if (j === 3 && k === 0) return tom("cre", 0);
    return sv("cre", 1.2 + 0.7 * (j + 0.5) / h + (k >= 4 ? 0.8 : 0), i, j);    // sombra junto da crina'''),
('''  C("barbela", [-1, 25.5, -8], [1, 3, 1], gota(-1), { nome: "barbela_d" });
  C("barbela", [0, 25.5, -8], [1, 3, 1], gota(1), { nome: "barbela_e" });''',
 '''  // v2: 2 gotas separadas por 1 px e abertas em V invertido (juntas liam "língua")
  C("barbela", [-1.5, 25.5, -8], [1, 3, 1], gota(-1), { nome: "barbela_d", rot: [0, 0, 8], pivo: [-1, 28.5, -7.5] });
  C("barbela", [0.5, 25.5, -8], [1, 3, 1], gota(1), { nome: "barbela_e", rot: [0, 0, -8], pivo: [1, 28.5, -7.5] });'''),
])

troca('parte_tronco.js', [
('''      return sv("cre", 0.9 + 1.1 * (j + 0.5) / h, i, j);
    }
    return sv("cre", 1.6 + 1.0 * (j + 0.5) / h, i, j);''',
 '''      return sv("cre", 0.7 + 0.8 * (j + 0.5) / h, i, j);
    }
    return sv("cre", 1.3 + 0.8 * (j + 0.5) / h, i, j);'''),
('''    return tom("cre", ch === "d" ? 3 : j === 0 ? 2 : 1);''',
 '''    return tom("cre", ch === "d" ? 2 : 1);'''),
('''    if (f === "north") return sv("cre", 1.9 - 0.6 * (j + 0.5) / h, i, j);      // sombra do queixo em cima''',
 '''    if (f === "north") return sv("cre", 1.7 - 0.6 * (j + 0.5) / h, i, j);      // sombra do queixo em cima'''),
])

troca('parte_cauda.js', [
('''    if (f === "south") {
      const o = E.olho(i - 2, j - 2) || E.olho(i - 9, j - 2);
      if (o) return o;
      if (i % 4 === 0 && j > 0) return tom("salvia", 3);              // 4 penas largas
      return sv("salvia", 1.4 + 1.2 * (j + 0.5) / h, i, j);
    }''',
 '''    if (f === "south") {
      const o = E.olho(i - 1, j - 3) || E.olho(i - 8, j - 3);
      if (o) return o;
      if (i === 6) return tom("salvia", 3);                           // 2 penas largas de 7 px, cada uma com o seu olho
      if (i === 7) return tom("salvia", 1);
      return sv("salvia", 1.6 + 1.0 * (j + 0.5) / h, i, j);
    }'''),
('''  const lequePontas = (f, i, j, w, h) => {
    const a = E.folha(i, j, 4, 4);
    return a ? tom("salvia", a === 1 ? 3 : 2) : null;
  };''',
 '''  const PONTA7 = ["sssssss", ".sssss.", "..sss..", "...s..."];
  const lequePontas = (f, i, j, w, h) => {
    const ch = PONTA7[j] && PONTA7[j][i % 7];
    return (!ch || ch === ".") ? null : tom("salvia", (j === 3 || PONTA7[j + 1][i % 7] === ".") ? 3 : 2);
  };'''),
('''  G("cauda", "corpo", [0, 14, 4], [32, 0, 0]);
  C("cauda", [-8, 3, 4], [16, 11, 4], leque, { nome: "cauda_leque" });
  C("cauda", [-8, -1, 8], [16, 4, 0], lequePontas, { nome: "cauda_pontas" });''',
 '''  // v2: deitado 42° (na ficha as penas claras continuam a diagonal das asas e chegam a z +16, y 4)
  G("cauda", "corpo", [0, 15, 5], [42, 0, 0]);
  C("cauda", [-7, 2, 5], [14, 13, 3], leque, { nome: "cauda_leque" });
  C("cauda", [-7, -2, 8], [14, 4, 0], lequePontas, { nome: "cauda_pontas" });'''),
])
print('ok')
