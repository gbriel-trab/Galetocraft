"""Esporocó v9b — acertos depois da 1ª montagem da v9:
- pétalas do topete: 5 px com 5 tons lado a lado liam "raios listrados" e deixavam vãos entre elas. Ficam MAIS LARGAS
  (7, 7 e 6) e simples: vermelho liso com contorno escuro e 1 nervura clara;
- cortinas: a caixa de 1 px de frente lia "barbante". Cada cortina ganha 2 PAINÉIS recortados em mecha (4 × 15 na
  frente e 4 × 13 atrás) no lugar das 2 pontinhas;
- os tufos 2 × 2 nas bordas do peito liam "mãozinhas": saem; o tufo de baixo ganha 2 pontas curtas nas bordas."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''  const PONTA_CORTINA = ["lbd", "lbd", ".lb", "..d"];               // coluna 0 = junto do pescoço; a ponta vira para fora''',
 '''  // painel de mecha da cortina (coluna 0 = junto do pescoço): alarga, varre para fora e termina em ponta
  const PAINEL_F = ["bb..", "bbd.", "bbd.", "bcbd", "bcbd", "bcbd", "bcbd", "bcbd", ".bcd", ".bcd", ".bcd", ".bbd", "..bd", "..bd", "...d"];
  const PAINEL_T = ["bb..", "bbd.", "bcbd", "bcbd", "bcbd", "bcbd", ".bcd", ".bcd", ".bcd", ".bbd", "..bd", "..bd", "...d"];'''),
('''  const CHAMA = ["....l", "...lb", "..lbd", "..lbd", ".lcbd", ".lcbd", "lbcbd", "lbcbd", "lbcbd", "lbcbd"];
  // GRANDE pétala em folha (5 × 10, linha 0 = ponta): 3 px na raiz, 5 no meio, ponta de 1 px em gancho
  const FOLHA_G = ["b....", "lb...", "lbb..", "lbcb.", "lbcbd", "lbcbd", "lbcbd", ".bcbd", ".lcb.", ".lcb."];
  // pétala menor em folha (5 × 7), a ponta para o outro lado
  const FOLHA_P = ["....b", "...bd", ".lcbd", "lbcbd", "lbcbd", ".lcb.", ".lcb."];
  [[CHAMA, "CHAMA"], [FOLHA_G, "FOLHA_G"], [FOLHA_P, "FOLHA_P"]].forEach(([M, n]) => confere(M, 5, n));''',
 '''  // v9b: 7 de largura, vermelho liso com contorno escuro (d) e 1 nervura clara (c)
  const CHAMA = [".....dd", "....dbd", "...dbbd", "...dbbd", "..dbcbd", "..dbcbd", ".dbbcbd", "dbbbcbd", "dbbbcbd", "dbbbcbd"];
  // GRANDE pétala em folha (7 × 11, linha 0 = ponta): 4 px na raiz, 7 no meio, ponta em gancho
  const FOLHA_G = ["dd.....", "dbd....", "dbbd...", "dbbbd..", "dbbcbd.", "dbbcbbd", "dbbcbbd", "dbbcbbd", ".dbcbbd", ".dbcbd.", "..dcbd."];
  // pétala menor em folha (6 × 8), a ponta para o outro lado
  const FOLHA_P = ["....dd", "...dbd", "..dbbd", ".dbcbd", "dbbcbd", "dbbcbd", ".dbcbd", ".dbcd."];
  confere(CHAMA, 7, "CHAMA"); confere(FOLHA_G, 7, "FOLHA_G"); confere(FOLHA_P, 6, "FOLHA_P");'''),
('''    C(c, [X(s, 5, 8)[0], 20, -2.4], [3, 4, 0], mapa(PONTA_CORTINA, false, s < 0), { nome: `crina_lado_${l}_ponta_f` });
    C(c, [X(s, 5, 8)[0], 22, 0.4], [3, 4, 0], mapa(PONTA_CORTINA, false, s < 0), { nome: `crina_lado_${l}_ponta_t` });''',
 '''    C(c, [X(s, 5, 9)[0], 20, -2.6], [4, 15, 0], mapa(PAINEL_F, false, s < 0), { nome: `crina_lado_${l}_painel_f` });
    C(c, [X(s, 5, 9)[0], 22, 0.6], [4, 13, 0], mapa(PAINEL_T, false, s < 0), { nome: `crina_lado_${l}_painel_t` });'''),
('''  C("topete_m", [-2.5, 36, -3], [5, 10, 0], mapa(CHAMA), { nome: "topete_petala_meio" });''',
 '''  C("topete_m", [-3.5, 36, -3], [7, 10, 0], mapa(CHAMA), { nome: "topete_petala_meio" });'''),
('''  C("topete2", [-4.5, 37, -5], [5, 10, 0], mapa(FOLHA_G), { nome: "topete_petala_grande" });''',
 '''  C("topete2", [-5.5, 36, -5], [7, 11, 0], mapa(FOLHA_G), { nome: "topete_petala_grande" });'''),
('''  C("topete_e", [-0.5, 37, -2], [5, 7, 0], mapa(FOLHA_P), { nome: "topete_petala_esq" });''',
 '''  C("topete_e", [-1, 36, -2], [6, 8, 0], mapa(FOLHA_P), { nome: "topete_petala_esq" });'''),
])

troca('parte_tronco.js', [
('''  const TUFO = ["cccccc", ".cccc.", "..cc..", "..d..."];''',
 '''  // v9b: 7 × 4 — o V do meio e 1 ponta curta em cada borda
  const TUFO = ["ccccccc", "c.ccc.c", "..ccc..", "...d..."];'''),
('''  C("corpo", [-3, 11.5, -7.6], [6, 4, 0], tufo, { nome: "peito_tufo" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("corpo", [s > 0 ? 3.5 : -5.5, 17, -8.3], [2, 2, 0], tufoLado(s), { nome: `peito_tufo_${l}` });''',
 '''  C("corpo", [-3.5, 11.5, -7.6], [7, 4, 0], tufo, { nome: "peito_tufo" });'''),
('''  // 6 × 4: UM tufo em V (linha 0 colada na base do peito)
''', ''),
])
print('ok')
