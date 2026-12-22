import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')
for f in ('parte_cabeca', 'parte_mangas', 'parte_crista', 'parte_tronco', 'parte_pernas', 'parte_estampas'):
    shutil.copy(f + '.js', f + '_v20.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_cabeca.js', [
# OLHOS (dono: "cara de bobão"): a sombra preta estava no canto de FORA e a pupila colada no bico = olhar caído e
# vesgo. Olho bravo: pálpebra preta descendo para o bico (cobre a metade de dentro), pupila no MEIO olhando para a
# frente, branco aberto do lado de fora; olhos mais juntos (encostados no bico) e 1 px mais altos, sob a sobrancelha.
('''    "...kk........kk...",
    "...kWP......PWk...",
    "....WW......WW....",
    "..................",
    "..................",
    "......llllll......",''',
 '''    "....Wkk....kkW....",
    "....WPW....WPW....",
    "....ddd....ddd....",
    "..................",
    "..................",
    "......llllll......",'''),
('''      // v20: a espiral também de FRENTE, na bochecha de fora, abaixo do olho (na ficha de frente ela aparece dos 2 lados)
      const mi = i <= 4 ? i : (i >= w - 5 ? w - 1 - i : -1);
      if (mi >= 0 && j >= 7 && j <= 11 && MARCA[j - 7][mi] === "#") return tom("azulclaro", 0);
      const ch = ROSTO[j][i];''',
 '''      // v21: sem a espiral de frente (2 caracóis nas bochechas liam "tonto"); ela fica só de lado, na bochecha
      const ch = ROSTO[j][i];'''),
('''      if (ch === "W") return tom("branco", j === 6 ? 1 : 0);''',
 '''      if (ch === "W") return tom("branco", j === 5 ? 1 : 0);'''),
# BICO de ave de rapina: base mais funda e a ponta em GANCHO para baixo, por cima da barbela
('''  const bico = ponta => (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", ponta ? 0 : 1);
    if (f === "down") return tom("ouroc", 4);
    if (j === h - 1) return tom("ouroc", 3);                       // linha da boca
    return tom("ouroc", ponta ? 1 : 2);
  };''',
 '''  const bico = ponta => (f, i, j, w, h) => {
    if (f === "up") return tom("ouroc", ponta ? 0 : 1);
    if (f === "down") return tom("ouroc", 4);
    if (ponta) return tom("ouroc", j === h - 1 ? 4 : j === 0 ? 1 : 2);   // gancho: escurece até a ponta
    if (j === h - 1) return tom("ouroc", 3);                       // linha da boca
    return tom("ouroc", j === 0 ? 1 : 2);
  };'''),
# SOBRANCELHAS: fecham em V logo acima do bico (pontas de dentro a 2 px uma da outra), mais íngremes e 1 px mais longas
('''    C("cabeca", [X(s, 2.5, 9.5)[0], 48, -11.8], [7, 2, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -27 * s], pivo: [2.5 * s, 49, -11.3] });''',
 '''    C("cabeca", [X(s, 1, 9)[0], 47.7, -11.8], [8, 2, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -30 * s], pivo: [1 * s, 48.7, -11.3] });'''),
('''  C("bico", [-2, 45, -14], [4, 3, 3], bico(false), { nome: "bico" });
  C("bico", [-1, 45.5, -17.5], [2, 2, 4], bico(true), { nome: "bico_ponta", rot: [22, 0, 0], pivo: [0, 47.5, -13.5] });''',
 '''  C("bico", [-2, 45, -15], [4, 3, 4], bico(false), { nome: "bico" });
  C("bico", [-1, 43, -16.5], [2, 4, 2], bico(true), { nome: "bico_ponta", rot: [14, 0, 0], pivo: [0, 47, -15.5] });'''),
# BARBELA: lóbulos quase fechados (abertos em V liam "língua") e 1 px mais curtos, atrás do gancho do bico
('''    C("barbela", [s < 0 ? -3 : 0, 40, -14], [3, 5, 3], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -8 * s], pivo: [1.5 * s, 45, -12.5] });''',
 '''    C("barbela", [s < 0 ? -3 : 0, 41, -14], [3, 4, 3], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -3 * s], pivo: [1.5 * s, 45, -12.5] });'''),
('''  C("barbela", [-2, 37, -12], [4, 3, 0], barba, { nome: "barbela_barba" });''',
 '''  C("barbela", [-2, 38, -12], [4, 3, 0], barba, { nome: "barbela_barba" });'''),
])
print('ok')
