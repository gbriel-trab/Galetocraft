import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ---------- CRISTA: perfil SÓLIDO (4 mechas em triângulo, sem pixel solto nem vão de 1 px) ----------
s = open('parte_crista.js', encoding='utf8').read()
i0 = s.index("  // perfil: c = coluna (0 = testa"); i1 = s.index("  const FRENTE = [")
s = s[:i0] + '''  // v20 (revisão: o recorte em diagonais com vãos de 1 px virava "ruído em xadrez"): perfil SÓLIDO, 20 × 12.
  // 4 mechas em triângulo (frente inclinada, costas a prumo: barbatana varrida para trás), a mais alta na frente
  // e as outras descendo até passar da nuca. coluna 0 = testa, linha 0 = topo.
  const LADO = [
    ".........c..........",
    "........cb...c......",
    ".......bbb..cb......",
    "......bbbb.bbb...c..",
    ".....bbbbbbbbb..cb..",
    "....bbbbbbbbbb.bbb..",
    "...bbbbbbbbbbbbbbb.c",
    "..bbbbbbbbbbbbbbbbbb",
    ".bbbbbbbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbbbb.",
    "bbbbbbbbbbbbbbbbbb..",
    "ddddddddddddddddd...",
  ];
  LADO.forEach((l, k) => { if (l.length !== 20) throw new Error("LADO linha " + k + " " + l.length); });
  const lado = (f, i, j, w, h) => {
    const c = Math.floor((1 - frente(f, i, w)) * w), ch = LADO[j] && LADO[j][c];
    if (!ch || ch === ".") return null;
    return ch === "c" ? T(1) : ch === "d" ? tom("marinho", 2) : T(2);
  };
''' + s[i1:]
i0 = s.index("  const FRENTE = ["); i1 = s.index("  const frenteP =")
s = s[:i0] + '''  // leque da frente 16 × 11: folha do meio 4 de largura, 2 folhas inclinadas para fora e 2 pontas pequenas
  const FRENTE = [
    ".......cc.......",
    "......cbbc......",
    "......bbbb......",
    "...c..bbbb..c...",
    "..cb..bbbb..bc..",
    "..bbb.bbbb.bbb..",
    "c..bbbbbbbbbb..c",
    "bc.bbbbbbbbbb.cb",
    "bbbbbbbbbbbbbbbb",
    "bbbbbbbddbbbbbbb",
    ".dbbbbddddbbbbd.",
  ];
  FRENTE.forEach((l, k) => { if (l.length !== 16) throw new Error("FRENTE linha " + k + " " + l.length); });
''' + s[i1:]
open('parte_crista.js', 'w', encoding='utf8').write(s)
troca('parte_crista.js', [
('''  C("crista", [-3, 52, -10], [6, 5, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 52, -10] });''',
 '''  C("crista", [-2, 52, -10], [4, 4, 13], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 52, -10] });   // v20: some atrás da folha do meio'''),
('''    C(`crista_lado_${l}`, [3 * s, 49, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });''',
 '''    C(`crista_lado_${l}`, [3 * s, 50, -10], [0, 12, 20], lado, { nome: `crista_lado_${l}` });'''),
('''  C("crista", [-8, 51.5, -6.5], [16, 12, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -6.5] });''',
 '''  C("crista", [-8, 51.5, -6.5], [16, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 52, -6.5] });'''),
])

# ---------- MÃOS: saem de dentro da boca da manga; em cima lisas, embaixo as penas; borda em V ----------
troca('parte_mangas.js', [
('''  // penas de 4 px: 1 de separação azul e 3 de azul médio
  const corP = (ch, j) => ch === "d" ? tom("azul", 2) : tom("azulclaro", j === 0 ? 3 : 2);
  const mao = (f, i, j, w, h) => {
    if (f === "up") return tom("azulclaro", 4);
    if (f === "down") return tom("azul", 2);
    return corP(i % 4 === 0 ? "d" : "l", j);
  };
  // pontas: cada pena desce 4 px e afina até a ponta (linha 0 = em cima)
  const PONTA = ["dlll", ".dld", "..l.", "..d."];
  const pontas = (f, i, j, w, h) => {
    const ch = PONTA[j] && PONTA[j][i % 4];
    return (!ch || ch === ".") ? null : corP(ch, 1);
  };''', '''  // v20 (revisão: "grade de riscas"): a mão sai de DENTRO da boca (1 px menor de cada lado), lisa em azul médio
  // nas 2 linhas de cima; só embaixo aparecem as 3 penas de 3 px com 1 px de separação, e a borda em V
  const mao = (f, i, j, w, h) => {
    if (f === "up") return tom("azulclaro", 4);
    if (f === "down") return tom("azul", 2);
    if (j < 2) return tom("azulclaro", 3);
    if (i % 4 === 0) return tom("azul", 2);
    return tom("azulclaro", 2);
  };
  // pontas em V de 2 px por pena (linha 0 = em cima)
  const pontas = (f, i, j, w, h) => {
    const k = i % 4;
    if (k === 0) return null;
    if (j === 0) return tom("azulclaro", 2);
    return k === 2 ? tom("azul", 2) : null;
  };'''),
('''    G(mo, m, [11 * s, 18, 0], [0, 0, 15 * s]);                   // a mão desfaz metade do giro (pende quase a prumo)
    C(mo, [X(s, 7, 15)[0], 13, -6], [8, 6, 12], mao, { nome: mo });
    C(mo, [X(s, 7, 15)[0], 9, 0], [8, 4, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [11 * s, 9, -6], [0, 4, 12], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    G(mo, m, [9.5 * s, 18, 0]);                                  // a mão segue o braço (sai reta de dentro da boca)
    C(mo, [X(s, 3, 16)[0], 11, -6.5], [13, 7, 13], mao, { nome: mo });
    C(mo, [X(s, 3, 16)[0], 9, 0], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [9.5 * s, 9, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });'''),
])

# ---------- CABEÇA: bochecha no mesmo tom do rosto (não é placa clara); ponta do bico 1 px mais longa ----------
troca('parte_cabeca.js', [
('''    if (f === "up") return tom("azulclaro", 1);
    if (f === "down") return tom("azulclaro", 4);
    if (f === "east" || f === "west") {
      const k = Math.floor((1 - frente(f, i, w)) * w);             // 0 = frente
      const m = MARCA[j - 1] && MARCA[j - 1][k - 2];
      if (m === "#") return tom("azulclaro", 0);
      return L(1.8 + j * 0.2, i, j);
    }
    return L(1.5 + j * 0.2, i, j);''',
 '''    // v20: mesmo degradê do crânio (a bochecha começa na linha 6 da cabeça): não vira placa clara de lado
    if (f === "up") return tom("azulclaro", 2);
    if (f === "down") return tom("azulclaro", 4);
    if (f === "east" || f === "west") {
      const k = Math.floor((1 - frente(f, i, w)) * w);             // 0 = frente
      const m = MARCA[j - 1] && MARCA[j - 1][k - 2];
      if (m === "#") return tom("azulclaro", 0);
      return L(1.6 + (j + 6) * 0.12, i, j);
    }
    return L(1.5 + (j + 6) * 0.12, i, j);'''),
('''  C("bico", [-1, 45.5, -16.5], [2, 2, 3], bico(true), { nome: "bico_ponta", rot: [22, 0, 0], pivo: [0, 47.5, -13.5] });''',
 '''  C("bico", [-1, 45.5, -17.5], [2, 2, 4], bico(true), { nome: "bico_ponta", rot: [22, 0, 0], pivo: [0, 47.5, -13.5] });'''),
])
print('ok')
