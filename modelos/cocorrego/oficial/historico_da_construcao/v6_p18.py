import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')
for f in ('parte_cabeca', 'parte_mangas', 'parte_crista'):
    shutil.copy(f + '.js', f + '_v22.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ---------- ROSTO: fecha a cunha do olho; a sobrancelha 1 px mais curta, com a ponta de fora pintada na quina ----------
troca('parte_cabeca.js', [
('''    ".......BBBB.......",
    "........BB........",
    "..................",
    "...Wk........kW...",
    "...WPk......kPW...",
    "...WWW......WWW...",''',
 '''    "RR.....BBBB.....RR",
    "RR......BB......RR",
    "kk..............kk",
    "...Wk........kW...",
    "...WPk......kPW...",
    "...WWd......dWW...",'''),
('''      if (ch === "B") return tom("azul", 2);''',
 '''      if (ch === "B") return tom("azul", 2);
      if (ch === "R") return tom("verm", 1);                       // ponta da faixa de guerra dobrando a quina'''),
('''    C("cabeca", [X(s, 1, 9)[0], 47, -11.8], [8, 3, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -25 * s], pivo: [1 * s, 48.5, -11.3] });''',
 '''    C("cabeca", [X(s, 1, 8)[0], 47, -11.8], [7, 3, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -25 * s], pivo: [1 * s, 48.5, -11.3] });   // v23: não passa da quina'''),
])

# ---------- MÃOS: 2 penas GRANDES (5 px) por face, base em azul médio com sombra de contato, pontas em V de 3 px ----------
s = open('parte_mangas.js', encoding='utf8').read()
i0 = s.index('  // v20 (revisão: "grade de riscas")'); i1 = s.index('  G("cocorrego", null, [0, 0, 0]);')
s = s[:i0] + '''  // v23 (revisão: de lado era "painel claro pendurado", de frente "serrilha"): 2 penas GRANDES de 5 px por face
  // (separação de 1 px azul), base em azul médio, 2 px de sombra de contato onde a mão entra na manga, claro só
  // na nervura; as pontas recortam a silhueta em V de 3 px (5 → 3 → 1).
  const mao = (f, i, j, w, h) => {
    if (f === "up" || f === "down") return tom("azulclaro", 4);
    if (j < 3) return tom("azulclaro", 4);                         // 1 linha dentro da boca + 2 de sombra de contato
    const k = i % 6;
    if (k === 0) return tom("azul", 2);
    return tom("azulclaro", k === 3 ? 2 : 3);
  };
  const pontas = (f, i, j, w, h) => {
    const k = i % 6;
    if (k === 0) return null;
    const c = Math.abs(k - 3);
    if (c > 2 - j) return null;
    return tom("azulclaro", c === 0 ? 2 : 3);
  };
''' + s[i1:]
open('parte_mangas.js', 'w', encoding='utf8').write(s)
troca('parte_mangas.js', [
('''    C(mo, [X(s, 3, 16)[0], 13, -6.5], [13, 5, 13], mao, { nome: mo });
    C(mo, [X(s, 3, 16)[0], 11, -6.5], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 11, 6.5], [13, 2, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 11, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    C(mo, [X(s, 3, 16)[0], 12, -6.5], [13, 6, 13], mao, { nome: mo });
    C(mo, [X(s, 3, 16)[0], 9, -6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 9, 6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 9, -6.5], [0, 3, 13], pontas, { nome: `${mo}_pontas_lado` });'''),
])

# ---------- CRISTA: os planos de fora abrem 25° (de frente mostram a face, não o fio); leque menor; massa baixa ----------
s = open('parte_crista.js', encoding='utf8').read()
i0 = s.index("  // leque da frente 16 × 11"); i1 = s.index("  const frenteP =")
s = s[:i0] + '''  // v23: leque da frente 12 × 8: 3 folhas largas (a do meio com base 4 e ponta 2; as de lado inclinadas para fora).
  // As mechas largas dos lados agora vêm dos planos de perfil de fora, abertos 25°.
  const FRENTE = [
    ".....cc.....",
    ".....bb.....",
    "....bbbb....",
    ".c..bbbb..c.",
    "cbb.bbbb.bbc",
    "bbbbbbbbbbbb",
    "bbbbbbddbbbb",
    ".dbbbddddbd.",
  ];
  FRENTE.forEach((l, k) => { if (l.length !== 12) throw new Error("FRENTE linha " + k + " " + l.length); });
''' + s[i1:]
open('parte_crista.js', 'w', encoding='utf8').write(s)
troca('parte_crista.js', [
('''  C("crista", [-2, 52, -10], [4, 4, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 52, -10] });   // v20: some atrás da folha do meio''',
 '''  C("crista", [-2, 52, -10], [4, 3, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 52, -10] });   // v23: 1 px mais baixa'''),
('''    G(`crista_lado_${l}`, "crista", [3 * s, 52, -10], [0, 12 * s, 0]);
    C(`crista_lado_${l}`, [3 * s, 47, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });   // v20: 5 px mais baixos (de frente somem atrás das folhas)''',
 '''    // v23 (revisão: de frente apareciam de fio, "fiapos de 1 px"): abrem 25° para trás e sobem de novo — de frente
    // mostram a FACE (mechas largas dos dois lados da folha do meio) e de lado continuam varrendo para trás
    G(`crista_lado_${l}`, "crista", [3 * s, 52, -10], [0, 25 * s, 0]);
    C(`crista_lado_${l}`, [3 * s, 50, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });'''),
('''  C("crista", [-8, 51.5, -6.5], [16, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -6.5] });''',
 '''  C("crista", [-6, 51.5, -7.5], [12, 8, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -7.5] });'''),
])
print('ok')
