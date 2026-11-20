import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ---------- CABEÇA: 14 de altura (a ficha tem a cabeça alta), feições 2 px acima, nuca clara com a raiz da crista ----------
troca('parte_cabeca.js', [
('''  const ROSTO = [
    "......BBBB......",
    ".......BB.......",
    "................",
    "..kk........kk..",
    "..kWP......PWk..",
    "...WW......WW...",
    "................",
    "................",
    ".....llllll.....",
    "....llllllll....",
    "...ldlllllldl...",
    "..lldlllllldll..",
  ];''', '''  const ROSTO = [
    "......BBBB......",
    ".......BB.......",
    "................",
    "................",
    "..kk........kk..",
    "..kWP......PWk..",
    "...WW......WW...",
    "................",
    "................",
    "................",
    ".....llllll.....",
    "....llllllll....",
    "...ldlllllldl...",
    "..lldlllllldll..",
  ];'''),
('''  const MARCA = [".ooo.", "ossso", "ososo", "ossoo", ".ooo."];       // espiral: disco pálido com o caracol azul''',
 '''  const MARCA = [".ooo.", "ossso", "ososo", "ossoo", ".ooo."];       // espiral: disco 1 tom mais claro com o caracol suave
  // nuca: raiz da crista (azul) em folha no meio, descendo em V; o resto azul-claro
  const NUCA = (i, j, w) => { const m = Math.abs(i + 0.5 - w / 2); return m < 4.5 - j * 0.6; };'''),
('''      if (ch === "W") return tom("branco", j === 5 ? 1 : 0);''', '''      if (ch === "W") return tom("branco", j === 6 ? 1 : 0);'''),
('''      if (ch === "l") return L(1 + (j - 8) * 0.25, i, j);''', '''      if (ch === "l") return L(1 + (j - 10) * 0.25, i, j);'''),
('''    if (f === "south") return sv("azul", 1.6 + j * 0.12, i, j);    // nuca azul-escura''',
 '''    if (f === "south") return NUCA(i, j, w) ? sv("azul", 1.8 + j * 0.15, i, j) : L(2 + j * 0.1, i, j);'''),
('''    if (k >= w - 3) return sv("azul", 1.8 + j * 0.1, i, j);        // 3 px de trás: nuca
    if (j <= 1 && k >= 2) return sv("azul", 2, i, j);              // alto da cabeça desce 2 px de lado''',
 '''    if (j <= 1 && k >= 2) return sv("azul", 2, i, j);              // alto da cabeça desce 2 px de lado'''),
('''    if (f === "up") return tom("azulclaro", 1);
    if (f === "down") return tom("azulclaro", 4);
    if (lado) {''', '''    if (f === "up") return tom("azulclaro", 2);
    if (f === "down") return tom("azulclaro", 4);
    if (lado) {'''),
('''      const m = MARCA[j] && MARCA[j][k - 1];
      if (m && m !== ".") return m === "o" ? tom("azulclaro", 0) : tom("azulclaro", 3);''',
 '''      const m = MARCA[j - 1] && MARCA[j - 1][k - 1];
      if (m && m !== ".") return m === "o" ? tom("azulclaro", 1) : tom("azulclaro", 3);'''),
('''  C("cabeca", [-8, 39, -10], [16, 12, 13], cranio, { nome: "cabeca" });
  C("cabeca", [-6, 51, -8], [12, 1, 10], topo, { nome: "cabeca_topo" });''',
 '''  C("cabeca", [-8, 39, -10], [16, 14, 13], cranio, { nome: "cabeca" });
  C("cabeca", [-6, 53, -8], [12, 1, 10], topo, { nome: "cabeca_topo" });'''),
('''    C("cabeca", [X(s, 8, 10)[0], 40, -9], [2, 6, 9], bochecha(s), { nome: `bochecha_${l}` });''',
 '''    C("cabeca", [X(s, 8, 10)[0], 40, -9], [2, 7, 9], bochecha(s), { nome: `bochecha_${l}` });'''),
('''    C("cabeca", [X(s, 2, 9)[0], 46.5, -10.8], [7, 2, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -27 * s], pivo: [2 * s, 47.5, -10.3] });
    C("cabeca", [8.3 * s, 48.5, -9.5], [0, 3, 9], penaVerm, { nome: `sobrancelha_${l}_pena`, rot: [22, 0, 0], pivo: [8.3 * s, 50, -9.5] });''',
 '''    C("cabeca", [X(s, 2, 9)[0], 48.5, -10.8], [7, 2, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -27 * s], pivo: [2 * s, 49.5, -10.3] });
    C("cabeca", [8.3 * s, 50.5, -9.5], [0, 3, 9], penaVerm, { nome: `sobrancelha_${l}_pena`, rot: [22, 0, 0], pivo: [8.3 * s, 52, -9.5] });'''),
('''  G("bico", "cabeca", [0, 45, -10]);
  C("bico", [-2, 43, -13], [4, 3, 3], bico(false), { nome: "bico" });
  C("bico", [-1, 43.5, -15.5], [2, 2, 3], bico(true), { nome: "bico_ponta", rot: [22, 0, 0], pivo: [0, 45.5, -12.5] });
  G("barbela", "cabeca", [0, 43, -11]);''',
 '''  G("bico", "cabeca", [0, 47, -10]);
  C("bico", [-2, 45, -13], [4, 3, 3], bico(false), { nome: "bico" });
  C("bico", [-1, 45.5, -15.5], [2, 2, 3], bico(true), { nome: "bico_ponta", rot: [22, 0, 0], pivo: [0, 47.5, -12.5] });
  G("barbela", "cabeca", [0, 45, -11]);'''),
('''    C("barbela", [s < 0 ? -3 : 0, 38, -12], [3, 5, 2], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -8 * s], pivo: [1.5 * s, 43, -11] });''',
 '''    C("barbela", [s < 0 ? -3 : 0, 40, -12], [3, 5, 2], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -8 * s], pivo: [1.5 * s, 45, -11] });'''),
('''  C("barbela", [-2, 35, -11], [4, 3, 0], barba, { nome: "barbela_barba" });''',
 '''  C("barbela", [-2, 37, -11.5], [4, 3, 0], barba, { nome: "barbela_barba" });'''),
])

# ---------- CRISTA: massa em cunha + recortes, 2 px acima, sem a placa da nuca ----------
troca('parte_crista.js', [
('''  G("crista", "cabeca", [0, 51, -3]);
  C("crista", [-4, 52, -8], [8, 2, 9], massa, { nome: "crista_base" });
  C("crista", [-2, 53, -6], [4, 4, 6], massa, { nome: "crista_miolo", rot: [-18, 0, 0], pivo: [0, 53, -3] });   // escondido atrás do leque
  // planos de lado: o do meio mais alto; os de fora 1 px mais baixos e abrindo para trás
  C("crista", [0, 51, -9], [0, 10, 16], lado, { nome: "crista_lado_m" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`crista_lado_${l}`, "crista", [3 * s, 51, -9], [0, 12 * s, 0]);
    C(`crista_lado_${l}`, [3 * s, 48, -9], [0, 10, 16], lado, { nome: `crista_lado_${l}` });   // 3 px mais baixos: de frente somem atrás do leque
  }
  // plano de frente (leque), deitado para trás
  C("crista", [-7, 50.5, -5.5], [14, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 51, -5.5] });
  // nuca
  C("crista", [-4, 44, 3], [8, 8, 2], nuca, { nome: "crista_nuca" });''',
 '''  G("crista", "cabeca", [0, 53, -3]);
  // MASSA em cunha: baixa na testa e alta atrás (rx + sobe a ponta de trás); os planos são só a franja dela
  C("crista", [-3, 53, -9], [6, 4, 11], massa, { nome: "crista_massa", rot: [16, 0, 0], pivo: [0, 53, -9] });
  C("crista", [-5, 53, -7], [10, 2, 9], massa, { nome: "crista_base" });
  // planos de lado (perfil da juba): o do meio mais alto; os de fora 3 px mais baixos e abrindo para trás
  C("crista", [0, 53, -9], [0, 10, 16], lado, { nome: "crista_lado_m" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`crista_lado_${l}`, "crista", [3 * s, 53, -9], [0, 12 * s, 0]);
    C(`crista_lado_${l}`, [3 * s, 50, -9], [0, 10, 16], lado, { nome: `crista_lado_${l}` });
  }
  // plano de frente (leque), deitado para trás
  C("crista", [-7, 52.5, -5.5], [14, 11, 0], frenteP, { nome: "crista_leque", rot: [-14, 0, 0], pivo: [0, 53, -5.5] });'''),
])

# ---------- MANGAS: braço a 36° (a face de FORA vira a descida do ombro), boca perpendicular ao braço ----------
troca('parte_mangas.js', [
('''    G(m, "corpo", [11 * s, 40, 0], [0, 0, -18 * s]);             // −·s leva a boca para FORA
    C(m, [X(s, 10, 19)[0], 29, -7], [9, 11, 14], manga(l), { nome: m });
    C(m, [X(s, 9, 21)[0], 22, -8], [12, 7, 16], boca(l), { nome: `${m}_boca` });
    G(mo, m, [15 * s, 23, 0]);
    C(mo, [X(s, 11, 19)[0], 18, -6], [8, 5, 12], mao, { nome: mo });
    C(mo, [X(s, 11, 19)[0], 14, 0], [8, 4, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [15 * s, 14, -6], [0, 4, 12], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    // v18b: o braço abre 36° com o pivô DENTRO do ombro: a tampa de cima some no corpo e a face de fora da manga
    // vira a descida do ombro (na ficha o ombro cai da gola até a ponta da manga); a boca fica perpendicular ao
    // braço, com a ponta de fora mais alta. A mão desfaz 20° do giro (pende quase para baixo).
    G(m, "corpo", [9 * s, 38, 0], [0, 0, -36 * s]);              // −·s leva a boca para FORA
    C(m, [X(s, 5, 15)[0], 25, -7], [10, 11, 14], manga(l), { nome: m });
    C(m, [X(s, 4, 16)[0], 18, -8], [12, 7, 16], boca(l), { nome: `${m}_boca` });
    G(mo, m, [10 * s, 19, 0], [0, 0, 20 * s]);
    C(mo, [X(s, 6, 14)[0], 15, -6], [8, 5, 12], mao, { nome: mo });
    C(mo, [X(s, 6, 14)[0], 11, 0], [8, 4, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [10 * s, 11, -6], [0, 4, 12], pontas, { nome: `${mo}_pontas_lado` });'''),
])

# ---------- PATAS: garra de 1 px de largura (de frente o dedo amarelo aparece) ----------
troca('parte_pernas.js', [
('''      C(d, [cx - 1, 0, -11], [2, 2, 2], garra, { nome: d + "_garra" });''',
 '''      C(d, [cx - 0.5, 0, -11], [1, 2, 2], garra, { nome: d + "_garra" });'''),
])
print('ok')
