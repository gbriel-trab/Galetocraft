"""Esporocó v3 — depois de ver a v2 de costas, em 3/4 e o close do rosto:
- topete: pétalas GORDAS (sem pontas de 1 px), sem os 2 planos de lado (viravam espinhos), miolo maior;
- sem as mechas chapadas nos ombros; juba do meio 16 de largura, pintada em 3 mechas largas;
- olho com delineado puxado (cílio 1 px acima do canto de fora), sem o canto preto do lado do bico;
- barbela mais baixa (no pescoço), as 2 gotas encostadas em cima;
- rosto em creme liso (o pontilhado manchava);
- leque da cauda em 3 penas-folha recortadas (a placa lia "tábua");
- cipó virado 40° para a direita dela (de costas a flor aparece fora do corpo, como na ficha)."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


def bloco(p, ini, fim, novo):
    s = open(p, encoding='utf8').read()
    i0 = s.index(ini); i1 = s.index(fim, i0)
    open(p, 'w', encoding='utf8').write(s[:i0] + novo + s[i1:])


# ---------------- CRINA ----------------
bloco('parte_crina.js', '  const PERFIL = [', '  // leque de frente 24 × 13', '''  const PERFIL = [
    "...........bb.........",
    "..........cbbb........",
    ".........cbbbbb.......",
    "........cbbbbbb...bb..",
    ".......cbbbbbbbb.cbb..",
    "......cbbbbbbbbbdbbbb.",
    ".....cbbbbbbbbbbdbbbbb",
    "....cbbbbbbbbbbdbbbbbb",
    "...bbbbbbbbbbbbdbbbbbb",
    "..bbbbbbbbbbbbbbbbbbb.",
    ".cbbbdbbbbbbbbbbbbbb..",
    "cbbbd.dddddddddddd....",
    "bbbd..................",
    ".bb...................",
  ];
  confere(PERFIL, 22, "PERFIL");
''')
bloco('parte_crina.js', '  const LEQUE = [', '  // ---------- mechas dos ombros', '''  const LEQUE = [
    "............bb..........",
    "...........cbbb.........",
    "...........cbbb.........",
    "....bb....cbbbbb........",
    "...cbbb...cbbbbb....bb..",
    "..cbbbbb.dbbbbbbb..cbbb.",
    ".cbbbbbbbdbbbbbbbdbbbbb.",
    "cbbbbbbbbdbbbbbbbdbbbbbb",
    "bbbbbbbbbbdbbbbbdbbbbbbb",
    ".bbbbbbbbbdbbbbbdbbbbbb.",
    "..bbbbbbbbbbbbbbbbbbbb..",
    "...bbbbbbbbbbbbbbbbbb...",
    "....dddddddddddddddd....",
  ];
  confere(LEQUE, 24, "LEQUE");

''')
troca('parte_crina.js', [
# massas: mechas largas nas costas (risco escuro + filete claro ao lado), faixas lisas
('''    const v = tomY(y) + (f === "south" ? 0.3 : 0);
    if ((i + fase) % 4 === 3 && j > 0) return T(Math.min(4, Math.round(v) + 1));
    return sv("crina", v, i, j);''',
 '''    const v = tomY(y) + (f === "south" ? 0.3 : 0);
    const per = f === "south" ? 6 : 4;                                // de costas: mechas largas de 6 px
    const k = (((i + fase) % per) + per) % per;
    if (k === per - 1 && j > 0) return T(Math.min(4, Math.round(v) + 1));
    if (f === "south" && k === 0 && j > 0) return T(Math.max(0, Math.round(v) - 1));   // filete de luz de cada mecha
    return T(Math.round(v));                                           // faixas LISAS (sem pontilhado)'''),
('''    if (f === "up") return ((i + fase) % 4 === 3) ? T(2) : T(1);''',
 '''    if (f === "up") return ((i + fase) % 4 === 3) ? T(3) : T(2);'''),
('''  C("topete", [-3, 37, -5], [6, 3, 9], massa(40, 0), { nome: "topete_massa", rot: [12, 0, 0], pivo: [0, 37, -5] });
  C("topete", [0, 33, -12], [0, 14, 22], mapa(PERFIL, true), { nome: "topete_perfil" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`topete_lado_${l}`, "topete", [3 * s, 37, -6], [0, 14 * s, 0]);
    C(`topete_lado_${l}`, [3 * s, 31, -8], [0, 13, 20], mapa(LADO2, true), { nome: `topete_lado_${l}` });
  }''',
 '''  // v3: miolo maior (8 × 5 × 9) e SEM os 2 planos de lado (em 3/4 viravam um monte de espinhos)
  C("topete", [-4, 36, -5], [8, 5, 9], massa(41, 0), { nome: "topete_massa", rot: [12, 0, 0], pivo: [0, 37, -5] });
  C("topete", [0, 33, -12], [0, 14, 22], mapa(PERFIL, true), { nome: "topete_perfil" });'''),
('''  C("juba", [-9, 18, 3], [18, 8, 4], massa(26, 3), { nome: "juba_meio" });''',
 '''  C("juba", [-8, 18, 3], [16, 8, 4], massa(26, 3), { nome: "juba_meio" });'''),
('''    C("juba", [X(s, 5, 9)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });
  // mechas que abrem sobre os ombros, na frente das asas: a esquerda dela (+x) é a comprida
  C("juba", [X(-1, 7, 12)[0], 21, 0.9], [5, 5, 0], mecha(MECHA_CURTA, -1), { nome: "juba_mecha_d" });
  C("juba", [X(1, 7, 12)[0], 18, 0.9], [5, 8, 0], mecha(MECHA_LONGA, 1), { nome: "juba_mecha_e" });''',
 '''    C("juba", [X(s, 4, 8)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });'''),
])

# ---------------- CABEÇA ----------------
troca('parte_cabeca.js', [
('''    "..........",
    "k........k",
    "kkkk..kkkk",
    "WGPk..kPGW",
    ".GP....PG.",
    ".dd....dd.",''',
 '''    "..........",
    "k........k",
    "Wkkk..kkkW",
    "WGP....PGW",
    ".GP....PG.",
    "..........",'''),
('''      if (ch === "d") return tom("cre", 2);
      return sv("cre", 1.0 + 0.7 * (j + 0.5) / h, i, j);''',
 '''      if (ch === "d") return tom("cre", 2);
      return tom("cre", 1);                                          // v3: creme LISO (o pontilhado manchava o rosto)'''),
('''    if (j === 2 && k === 0) return tom("pretoc", 4);
    if (j === 1 && k === 1) return tom("pretoc", 4);
    if (j === 3 && k === 0) return tom("cre", 0);
    return sv("cre", 1.2 + 0.7 * (j + 0.5) / h + (k >= 4 ? 0.8 : 0), i, j);    // sombra junto da crina''',
 '''    if (j === 1 && k === 0) return tom("pretoc", 4);                 // o delineado dobra a quina e sobe
    if (j === 0 && k === 1) return tom("pretoc", 4);
    if ((j === 2 || j === 3) && k === 0) return tom("cre", 0);
    return tom("cre", k >= 4 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo'''),
('''  C("barbela", [-1.5, 25.5, -8], [1, 3, 1], gota(-1), { nome: "barbela_d", rot: [0, 0, 8], pivo: [-1, 28.5, -7.5] });
  C("barbela", [0.5, 25.5, -8], [1, 3, 1], gota(1), { nome: "barbela_e", rot: [0, 0, -8], pivo: [1, 28.5, -7.5] });''',
 '''  // v3: no pescoço, 1 px abaixo do bico (em 3/4 as gotas ao lado do bico liam "presas"); encostadas em cima
  C("barbela", [-1, 24.5, -7.6], [1, 3, 1], gota(-1), { nome: "barbela_d", rot: [0, 0, 6], pivo: [0, 27.5, -7] });
  C("barbela", [0, 24.5, -7.6], [1, 3, 1], gota(1), { nome: "barbela_e", rot: [0, 0, -6], pivo: [0, 27.5, -7] });'''),
('''  G("barbela", "cabeca", [0, 29, -7.5]);''', '''  G("barbela", "cabeca", [0, 27.5, -7]);'''),
])

# ---------------- CAUDA ----------------
bloco('parte_cauda.js', '  // ---------- leque ----------', '  // ---------- cipó ----------', '''  // ---------- leque: 3 penas-folha recortadas (7 × 15), cada uma com a marca de olho ----------
  // s = sálvia, b = borda (contorno), h = halo, c = creme, e = pupila
  const PENA = [
    "..bsb..",
    ".bsssb.",
    ".bsssb.",
    "bsssssb",
    "bsshssb",
    "bshchsb",
    "bhcechb",
    "bhcechb",
    "bhcechb",
    "bshchsb",
    "bsshssb",
    ".bsssb.",
    ".bsssb.",
    "..bsb..",
    "...b...",
  ];
  const pena = (f, i, j, w, h) => {
    const ch = PENA[j] && PENA[j][i];
    if (!ch || ch === ".") return null;
    if (ch === "s") return tom("salvia", j < 3 ? 3 : 2);              // raiz na sombra das asas
    if (ch === "b") return tom("salvia", 3);
    return ch === "h" ? tom("vmed", 2) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);
  };

''')
troca('parte_cauda.js', [
('''  // v2: deitado 42° (na ficha as penas claras continuam a diagonal das asas e chegam a z +16, y 4)
  G("cauda", "corpo", [0, 15, 5], [42, 0, 0]);
  C("cauda", [-7, 2, 5], [14, 13, 3], leque, { nome: "cauda_leque" });
  C("cauda", [-7, -2, 8], [14, 4, 0], lequePontas, { nome: "cauda_pontas" });''',
 '''  // v3: 3 penas-folha em planos, deitadas 42° para trás (na ficha as penas claras continuam a diagonal das asas e
  // chegam a z +16, y 4); as de fora abrem em leque (giro e inclinação) e ficam 1 px à frente da do meio
  G("cauda", "corpo", [0, 15, 5], [42, 0, 0]);
  C("cauda", [-3.5, 0, 7], [7, 15, 0], pena, { nome: "cauda_pena_m" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`cauda_${l}`, "cauda", [2 * s, 15, 6], [0, 24 * s, -16 * s]);
    C(`cauda_${l}`, [5 * s - 3.5, 1, 6], [7, 15, 0], pena, { nome: `cauda_pena_${l}` });
  }'''),
('''  G("cipo", "corpo", [0, 17, 7], [0, -20, 0]);''', '''  G("cipo", "corpo", [0, 17, 7], [0, -40, 0]);'''),
])
print('ok')
