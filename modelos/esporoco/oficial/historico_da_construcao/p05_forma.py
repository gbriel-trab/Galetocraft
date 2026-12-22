"""Esporocó v5 — depois da 1ª prancha lado a lado com a ficha (v4_x_ficha.png):
- asas em DEGRAUS (parte_asas.js reescrito à parte): a v4 era um caixote reto, a ficha é um "A";
- rosto: a ficha tem o rosto PEQUENO em forma de coração dentro da crina. A franja passa a cobrir 1 coluna de cada
  lado e fecha o queixo em bico (rosto visível: 8 px em cima, 4 px embaixo); olhos 1 px para dentro;
- cortina da crina em z −2…2; juba das costas mais larga no meio (18) e 12 embaixo;
- cauda: pena de perfil maior, com 2 lâminas abrindo;
- flor maior (sino 8 × 5 × 8, boca 10 × 2 × 10): na ficha ela tem o tamanho da cabeça."""
import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')
for f in os.listdir('.'):
    if f.startswith('parte_') and f.endswith('.js') and f != 'parte_asas.js':
        shutil.copy(f, f[:-3] + '_v4.js.bak')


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
bloco('parte_crina.js', '  const FRANJA = [', '  // ---------- topete ----------', '''  const FRANJA = [
    "bbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbb",
    "bbbbd.bb...dbb",
    "bbbd..d....dbb",
    "bbd........dbb",
    "bbd........dbb",
    "bbd........dbb",
    "bbd........dbb",
    "bbbd......dbbb",
    "bbbbd....dbbbb",
  ];
  confere(FRANJA, 14, "FRANJA");

''')
bloco('parte_crina.js', '  const PONTA = [', '  const CANTO = [', '''  const PONTA = [
    "bbbbbbbbbbbb",
    ".bbbbbbbbbb.",
    ".bbdbbbbbb..",
    "..b..bbbb...",
    "......bd....",
  ];
  confere(PONTA, 12, "PONTA");
''')
troca('parte_crina.js', [
('''    C("crina", [X(s, 5, 8)[0], 24, -1], [3, 10, 3], massa(34, 2), { nome: `crina_lado_${l}` });   // v4: mais atrás''',
 '''    C("crina", [X(s, 5, 8)[0], 24, -2], [3, 10, 4], massa(34, 2), { nome: `crina_lado_${l}` });'''),
('''  C("crina", [-7, 30, -7.3], [14, 6, 0], mapa(FRANJA), { nome: "crina_franja" });''',
 '''  // v5: a franja desce pelos 2 lados do rosto e fecha o queixo em bico (rosto de coração, 8 px de largura)
  C("crina", [-7, 26, -7.3], [14, 10, 0], mapa(FRANJA), { nome: "crina_franja" });'''),
('''  C("juba", [-8, 17, 3], [16, 9, 4], massa(26, 3), { nome: "juba_meio" });
  C("juba", [-5, 12, 5], [10, 6, 3], massa(18, 1), { nome: "juba_baixo" });
  C("juba", [-5, 7, 8], [10, 5, 0], mapa(PONTA), { nome: "juba_ponta" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 5, 9)[0], 12, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });''',
 '''  C("juba", [-9, 18, 3], [18, 8, 4], massa(26, 3), { nome: "juba_meio" });
  C("juba", [-6, 13, 5], [12, 6, 3], massa(19, 1), { nome: "juba_baixo" });
  C("juba", [-6, 8, 8], [12, 5, 0], mapa(PONTA), { nome: "juba_ponta" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 6, 10)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });'''),
])

# ---------------- CABEÇA ----------------
troca('parte_cabeca.js', [
('''    "..........",
    "k........k",
    "Wkkk..kkkW",
    "WGP....PGW",
    ".GP....PG.",
    "..........",''',
 '''    "..........",
    ".k......k.",
    ".Wkk..kkW.",
    ".WGP..PGW.",
    "..GP..PG..",
    "..........",'''),
('''    if (k >= 6) return tom("crina", 3);                              // debaixo da cortina da crina''',
 '''    if (k >= 5) return tom("crina", 3);                              // debaixo da cortina da crina'''),
('''    if (j === 1 && k === 0) return tom("pretoc", 4);                 // o delineado dobra a quina e sobe
    if (j === 0 && k === 1) return tom("pretoc", 4);
    if ((j === 2 || j === 3) && k === 0) return tom("cre", 0);
    return tom("cre", k >= 5 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo''',
 '''    if (j === 2 && (k === 1 || k === 2)) return tom("pretoc", 4);    // de lado: só o delineado e o cílio subindo
    if (j === 1 && k === 3) return tom("pretoc", 4);
    if (j === 3 && k === 1) return tom("cre", 0);
    if (j === 3 && k === 2) return tom("iris", 1);
    return tom("cre", k >= 4 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo'''),
])

# ---------------- CAUDA ----------------
bloco('parte_cauda.js', '  const PENA_L = [', '  const penaL = ', '''  const PENA_L = [
    "sss.......", "ssss......", "bssss.....", "bsssss....", "bssssss...", "bssbssss..", "bssbsssss.", "bssb.bssss",
    ".bsb..bsss", ".bsb...bss", ".bsb....bs", "..bb.....b", "..b.......",
  ];
''')
troca('parte_cauda.js', [
('''  C("cauda", [0, 0, 4], [0, 15, 6], penaL, { nome: "cauda_pena_perfil" });''',
 '''  C("cauda", [0, 2, 4], [0, 13, 10], penaL, { nome: "cauda_pena_perfil" });'''),
('''    const m = Math.abs(i + 0.5 - w / 2);                              // 0,5 no meio … 2,5 na quina
    const borda = 1 + (m < 1 ? 2 : m < 2 ? 1 : 0);                     // o bico escuro desce mais no meio da face''',
 '''    const m = Math.abs(i + 0.5 - w / 2);                              // 0,5 no meio … 3,5 na quina
    const borda = 1 + (m < 1 ? 2 : m < 3 ? 1 : 0);                     // o bico escuro desce mais no meio da face'''),
('''      return aro === 0 ? tom("vinho", 1) : aro === 1 ? tom("rosa", 3) : tom("vinho", 4);''',
 '''      return aro === 0 ? tom("vinho", 1) : aro === 1 ? tom("rosa", 2) : aro === 2 ? tom("rosa", 3) : tom("vinho", 4);'''),
('''  C("flor", [-3, 32, 4], [6, 5, 6], sino, { nome: "flor_sino" });
  C("flor", [-4, 30, 3], [8, 2, 8], boca, { nome: "flor_boca" });''',
 '''  C("flor", [-4, 32, 3], [8, 5, 8], sino, { nome: "flor_sino" });
  C("flor", [-5, 30, 2], [10, 2, 10], boca, { nome: "flor_boca" });'''),
])
print('ok')
