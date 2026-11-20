"""Esporocó v7 — pedido do dono em 20/11: "quero passe um ar de sensualidade nela como na foto de referência".
O que carrega esse ar na ficha e como entra no modelo:
- OLHAR semicerrado: pálpebra aparente (1 linha de creme mais escuro), linha de cílios grossa de 4 px puxada para
  fora e para cima por cima da crina, e o olho como uma fenda de 1 px (branco, íris verde, pupila, branco); um
  ponto de rubor na maçã do rosto. Olhos 4 px de largura, logo ACIMA do bico (antes ficavam na altura dele);
- MECHA sobre o olho direito dela: a franja desce em diagonal e esconde a metade de fora desse olho;
- crina LONGA: as mechas que emolduram o rosto continuam por cima dos ombros (a esquerda dela mais comprida);
- POSTURA: peito 1 px mais à frente (na ficha de lado o peito é o ponto mais avançado do corpo);
- pálpebras que fecham (2 planos guardados dentro da cabeça; a animação traz para a frente para piscar devagar)."""
import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')
for f in os.listdir('.'):
    if f.startswith('parte_') and f.endswith('.js'):
        shutil.copy(f, f[:-3] + '_v6.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


def bloco(p, ini, fim, novo):
    s = open(p, encoding='utf8').read()
    i0 = s.index(ini); i1 = s.index(fim, i0)
    open(p, 'w', encoding='utf8').write(s[:i0] + novo + s[i1:])


troca('lib.js', [
('''    alvo: ["#ffffff", "#f4f1ea", "#dcd6cc", "#b9b0a6", "#8f867e"],       // branco do olho (puro: tem de saltar do creme)
''',
 '''    alvo: ["#ffffff", "#f4f1ea", "#dcd6cc", "#b9b0a6", "#8f867e"],       // branco do olho (puro: tem de saltar do creme)
    corado: ["#fbdccb", "#f6c2ad", "#eaa690", "#cc8473", "#a5665a"],     // rubor da maçã do rosto e sombra da pálpebra
'''),
])

# ---------------- CABEÇA ----------------
bloco('parte_cabeca.js', '  // v2: olho de 3 linhas', '  const cranio = ', '''  // v7 (pedido do dono: "ar de sensualidade"): OLHAR SEMICERRADO. e = pálpebra aparente, k = linha de cílios,
  // o olho é uma fenda de 1 px (W branco, G íris clara, P pupila), r = rubor. Fica 1 linha acima do bico.
  const ROSTO = [
    "..........",
    "eeee..eeee",
    "kkkk..kkkk",
    "WGPW..WPGW",
    ".r......r.",
    "..........",
    "..........",
    "..........",
    "...dddd...",
  ];
  ROSTO.forEach((l, k) => { if (l.length !== 10) throw new Error("ROSTO linha " + k + " " + l.length); });
  const olho = ch => ch === "k" ? tom("pretoc", 4) : ch === "W" ? tom("alvo", 0) : ch === "G" ? tom("iris", 1) : ch === "P" ? tom("iris", 3)
    : ch === "e" ? tom("corado", 1) : ch === "r" ? tom("corado", 1) : null;
''')
troca('parte_cabeca.js', [
('''    if (j === 2 && (k === 1 || k === 2)) return tom("pretoc", 4);    // de lado: só o delineado e o cílio subindo
    if (j === 1 && k === 3) return tom("pretoc", 4);
    if (j === 3 && k === 1) return tom("alvo", 0);
    if (j === 3 && k === 2) return tom("iris", 1);''',
 '''    if (j === 2 && k <= 1) return tom("pretoc", 4);                  // de lado: a linha de cílios dobra a quina…
    if (j === 1 && k === 2) return tom("pretoc", 4);                 // …e sobe (o cílio puxado)
    if (j === 0 && k === 3) return tom("pretoc", 4);
    if (j === 1 && k <= 1) return tom("corado", 1);                  // pálpebra
    if (j === 3 && k === 0) return tom("alvo", 0);'''),
('''  G("bico", "cabeca", [0, 30, -7]);''',
 '''  // pálpebras: 2 planos 4 × 1 na altura do olho, guardados 0,4 px DENTRO da cabeça; a animação traz para a
  // frente (z −0,6) para ela piscar devagar. No repouso não aparecem.
  const palpebra = (f, i, j, w, h) => tom("corado", 1);
  G("palpebras", "cabeca", [0, 31.5, -7]);
  C("palpebras", [-5, 31, -6.6], [4, 1, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 31, -6.6], [4, 1, 0], palpebra, { nome: "palpebra_e" });
  G("bico", "cabeca", [0, 30, -7]);'''),
])

# ---------------- CRINA ----------------
bloco('parte_crina.js', '  const FRANJA = [', '  // ---------- topete ----------', '''  // v7: a MECHA cai em diagonal sobre o olho direito dela (esconde a metade de fora) e desce pela maçã do rosto;
  // do lado esquerdo o cílio puxado (k) passa por cima da crina, como na ficha. c = brilho da mecha
  const FRANJA = [
    "bbbbbbbbbbbbbb",
    "bbcbbbbbbbbbbb",
    "bbcbbd......bk",
    "bbcbd.......kb",
    "bbcd........db",
    "bbcd........db",
    "bbbd........db",
    "bbbd........db",
    "bbbbd......dbb",
    "bbbbbd....dbbb",
  ];
  confere(FRANJA, 14, "FRANJA");
  const franja = (f, i, j, w, h) => {
    const ch = FRANJA[j] && FRANJA[j][i];
    if (!ch || ch === ".") return null;
    return ch === "k" ? tom("pretoc", 4) : cor(ch);
  };
  // mechas que continuam as da moldura do rosto por cima dos ombros (3 de largura): a ponta vira para FORA
  const PONTA_LONGA = ["bbb", "cbb", ".bb", "..d"];
  const PONTA_CURTA = ["bbb", ".bb", "..d"];
  const pontaMecha = (M, s) => (f, i, j, w, h) => {
    const c = s > 0 ? i : w - 1 - i;
    const ch = M[j] && M[j][c];
    return (!ch || ch === ".") ? null : cor(ch);
  };
  const mechaOmbro = (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(4);
    if (f === "north") return i === 0 ? T(1) : i === w - 1 ? T(3) : T(2);     // brilho de um lado, sombra do outro
    return T(3);
  };

''')
troca('parte_crina.js', [
('''  C("crina", [-7, 26, -7.3], [14, 10, 0], mapa(FRANJA), { nome: "crina_franja" });''',
 '''  C("crina", [-7, 26, -7.3], [14, 10, 0], franja, { nome: "crina_franja" });'''),
('''  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 6, 10)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });''',
 '''  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 6, 10)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });
  // v7: crina LONGA caindo por cima dos ombros, na frente das asas (deitada 12° como elas)
  G("mecha_e", "corpo", [5.5, 26, -8.5], [12, 0, 0]);
  C("mecha_e", [4, 17, -9], [3, 9, 1], mechaOmbro, { nome: "mecha_e" });
  C("mecha_e", [4, 13, -8.5], [3, 4, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e_ponta" });
  G("mecha_d", "corpo", [-5.5, 26, -8.5], [12, 0, 0]);
  C("mecha_d", [-7, 21, -9], [3, 5, 1], mechaOmbro, { nome: "mecha_d" });
  C("mecha_d", [-7, 18, -8.5], [3, 3, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d_ponta" });'''),
])

# ---------------- TRONCO ----------------
troca('parte_tronco.js', [
('''  C("corpo", [-4, 16, -9], [8, 7, 2], peito, { nome: "peito" });
  C("corpo", [-5, 12, -9.2], [10, 5, 0], tufo, { nome: "peito_tufos" });''',
 '''  // v7: peito 1 px mais à frente (na ficha de lado é o ponto mais avançado do corpo: postura de peito aberto)
  C("corpo", [-4, 16, -10], [8, 7, 3], peito, { nome: "peito" });
  C("corpo", [-5, 12, -10.2], [10, 5, 0], tufo, { nome: "peito_tufos" });'''),
])
print('ok')
