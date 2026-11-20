import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_cabeca.js', [
# OLHOS v22: 1 px afastados do bico; cunha de olho bravo 3 × 3 que encosta na sobrancelha (sem vão):
#   de fora para dentro, de cima para baixo:  W k .  /  W P k  /  W W W
('''    "..................",
    "..................",
    "....Wkk....kkW....",
    "....WPW....WPW....",
    "....ddd....ddd....",''',
 '''    "..................",
    "...Wk........kW...",
    "...WPk......kPW...",
    "...WWW......WWW...",
    "...ddd......ddd...",'''),
# faixa de guerra de lado PINTADA (as penas vermelhas em plano liam "armação de óculos"): vermelho sobre preto,
# em diagonal da quina da frente até a crista
('''    if (j <= 1 && k >= 2) return sv("azul", 2, i, j);              // alto da cabeça desce 2 px de lado''',
 '''    if (k <= 5) {                                                  // v22: continuação da sobrancelha, pintada
      const lp = 2 - Math.floor(k / 2);
      if (j === lp) return tom("pretoc", 3);
      if (j < lp) return tom("verm", 1);
    }
    if (j <= 1 && k >= 2) return sv("azul", 2, i, j);              // alto da cabeça desce 2 px de lado'''),
# degrau da bochecha: face de cima escura (a luz de cima fazia dele um "painel" claro)
('''    // v20: mesmo degradê do crânio (a bochecha começa na linha 6 da cabeça): não vira placa clara de lado
    if (f === "up") return tom("azulclaro", 2);''',
 '''    // v20: mesmo degradê do crânio (a bochecha começa na linha 6 da cabeça): não vira placa clara de lado
    if (f === "up") return tom("azulclaro", 4);                   // v22: escura (a luz de cima clareava a borda)'''),
# sobrancelha: 3 px (2 vermelho + 1 preto), mais baixa e a 25°: a borda de baixo do preto É a pálpebra
('''    if (f === "north" || f === "south") return j === 0 ? tom("verm", 1) : tom("pretoc", 3);''',
 '''    if (f === "north" || f === "south") return j === h - 1 ? tom("pretoc", 3) : tom("verm", j === 0 ? 0 : 1);'''),
('''    C("cabeca", [X(s, 1, 9)[0], 47.7, -11.8], [8, 2, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -30 * s], pivo: [1 * s, 48.7, -11.3] });
    C("cabeca", [9.3 * s, 50.5, -10.5], [0, 3, 9], penaVerm, { nome: `sobrancelha_${l}_pena`, rot: [22, 0, 0], pivo: [9.3 * s, 52, -10.5] });''',
 '''    C("cabeca", [X(s, 1, 9)[0], 47, -11.8], [8, 3, 1], sobr(s), { nome: `sobrancelha_${l}`, rot: [0, 0, -25 * s], pivo: [1 * s, 48.5, -11.3] });'''),
# barbela 3 × 5 por lóbulo e a barba preta COLADA neles, no mesmo plano da frente (solta lia "boquinha aberta")
('''    C("barbela", [s < 0 ? -3 : 0, 41, -14], [3, 4, 3], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -3 * s], pivo: [1.5 * s, 45, -12.5] });''',
 '''    C("barbela", [s < 0 ? -3 : 0, 40, -14], [3, 5, 3], lobulo(s), { nome: `barbela_${l}`, rot: [0, 0, -3 * s], pivo: [1.5 * s, 45, -12.5] });'''),
('''  C("barbela", [-2, 38, -12], [4, 3, 0], barba, { nome: "barbela_barba" });''',
 '''  C("barbela", [-2, 37, -14], [4, 3, 0], barba, { nome: "barbela_barba" });'''),
])

troca('parte_mangas.js', [
('''  const pontas = (f, i, j, w, h) => {
    const k = i % 4;
    if (k === 0) return null;
    if (j === 0) return tom("azulclaro", 2);
    if (j === 1) return k === 2 ? tom("azulclaro", 2) : tom("azul", 2);
    return k === 2 ? tom("azul", 2) : null;
  };''',
 '''  // v22: V limpo de 2 px por pena, sem pixel solto; só a linha das pontas 1 tom mais clara
  const pontas = (f, i, j, w, h) => {
    const k = i % 4;
    if (k === 0) return null;
    if (j === 0) return tom("azulclaro", 1);
    return k === 2 ? tom("azulclaro", 1) : null;
  };'''),
('''    C(mo, [X(s, 3, 16)[0], 10, -6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 10, 6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 10, -6.5], [0, 3, 13], pontas, { nome: `${mo}_pontas_lado` });''',
 '''    C(mo, [X(s, 3, 16)[0], 11, -6.5], [13, 2, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 11, 6.5], [13, 2, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 11, -6.5], [0, 2, 13], pontas, { nome: `${mo}_pontas_lado` });'''),
])
print('ok')
