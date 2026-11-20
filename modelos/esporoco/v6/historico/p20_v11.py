"""Esporocó v11 — 4ª nota do revisor (v10: reconhecimento 8, sensualidade 7,5, encaixe 8; "faltam acabamentos, não
estrutura"). Os 3 acabamentos pedidos:
- PLUMA: 2 trechos (base 9 × 8 a 35° e ponta 7 × 7 girando mais 40° pela quina de fora: a borda de fora fica
  contínua e a ponta cai em gancho na altura da ficha), contornos em degraus longos, e 1 plano cruzado no eixo da
  base (em 3/4 deixa de ler folha de papel); a chama do meio baixa para 7 px e inclina 25° para a pluma — uma massa
  com 2 pontas;
- OLHAR: os olhos descem 1 linha e aparece 1 linha de testa creme; a pálpebra malva acompanha o cílio em toda a
  largura do olho; 1 px de cílio a mais para fora, por cima da crina, no olho visível;
- PEITO em V: 7 × 4 × 3 em cima e 5 × 3 × 2 embaixo, tufo de 5; 2 "v" de pena limpos e afastados.
Também: espinhos maiores (pares de 8 × 3). O teste do cipó a 90° foi desfeito (o revisor aprovou os 45°: a flor
aparece de frente e em 3/4 e continua atrás dela na vista de lado)."""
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


# ---------------- CAUDA ----------------
troca('parte_cauda.js', [
('''  // v11: 90° para a direita dela (frente, costas e a arte grande da ficha mostram a flor ao LADO dela)
  G("cipo", "corpo", [0, 20, 5], [0, -90, 0]);''', '''  G("cipo", "corpo", [0, 20, 5], [0, -45, 0]);'''),
('''  const ESP_PAR = ["T....T", ".t..t."];''',
 '''  // v11: maiores (8 × 3; o cipó ocupa as colunas 3 e 4)
  const ESP_PAR = ["T......T", ".t....t.", "..t..t.."];'''),
('''  C("cipo1", [-3, 28, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_a" });''',
 '''  C("cipo1", [-4, 27, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_a" });'''),
('''  C("cipo2", [-3, 35, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_b" });''',
 '''  C("cipo2", [-4, 35, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_b" });'''),
('''  C("cipo3", [-3, 43, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_c" });''',
 '''  C("cipo3", [-4, 43, 5], [8, 3, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_c" });'''),
])

# ---------------- CABEÇA ----------------
troca('parte_cabeca.js', [
('''    "..........",
    "kkmm..mmkk",
    "WGkk..kkGW",
    "..PW..WP..",
    ".rr....rr.",
    "..........",
    "..........",
    "...dddd...",''',
 '''    "..........",
    "mm......mm",
    "kkmm..mmkk",
    "WGkk..kkGW",
    "..PW..WP..",
    ".rr....rr.",
    "..........",
    "...dddd...",'''),
('''    if (j === 1 && k <= 1) return tom("pretoc", 4);
    if (j === 0 && k === 2) return tom("pretoc", 4);
    if (j === 2 && k === 0) return tom("alvo", 0);
    if (j === 2 && k === 1) return tom("iris", 3);''',
 '''    if (j === 2 && k <= 1) return tom("pretoc", 4);
    if (j === 1 && k === 2) return tom("pretoc", 4);
    if (j === 1 && k <= 1) return tom("malva", 1);                   // a pálpebra também dobra a quina
    if (j === 3 && k === 0) return tom("alvo", 0);
    if (j === 3 && k === 1) return tom("iris", 3);'''),
('''  G("palpebras", "cabeca", [0, 33, -7]);
  C("palpebras", [-5, 32, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 32, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_e" });''',
 '''  G("palpebras", "cabeca", [0, 32, -7]);
  C("palpebras", [-5, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_e" });'''),
])

# ---------------- TRONCO ----------------
bloco('parte_tronco.js', '  // peito: cunha creme LISA', '  const pescoco = ', '''  // peito em V (v11): 2 caixas (7 × 4 × 3 em cima, 5 × 3 × 2 embaixo) no creme do rosto; 2 "v" de pena limpos de
  // 3 px, afastados 3 px na vertical e 2 px na horizontal (1 em cada caixa); só a última linha 1 tom abaixo
  const V = (i, j, i0) => (j === 0 && (i === i0 || i === i0 + 2)) || (j === 1 && i === i0 + 1);
  const peitoAlto = (f, i, j, w, h) => {
    if (f === "up") return tom("cre", 1);
    if (f === "down") return tom("cre", 3);
    if (f === "north") return V(i, j - 1, 1) ? tom("cre", 2) : tom("cre", 1);
    return tom("cre", 2);
  };
  const peitoBaixo = (f, i, j, w, h) => {
    if (f === "up") return tom("cre", 2);
    if (f === "down") return tom("cre", 3);
    if (f === "north") return (V(i, j, 2) || j === h - 1) ? tom("cre", 2) : tom("cre", 1);
    return tom("cre", 2);
  };
  // 5 × 4: o tufo em V (linha 0 colada na base do peito)
  const TUFO = ["ccccc", ".ccc.", ".ccc.", "..d.."];
  const tufo = (f, i, j) => {
    const ch = TUFO[j] && TUFO[j][i];
    if (!ch || ch === ".") return null;
    return tom("cre", ch === "d" ? 2 : 1);
  };
''')
troca('parte_tronco.js', [
('''  C("corpo", [-3.5, 15, -9], [7, 7, 3], peito, { nome: "peito", rot: [12, 0, 0], pivo: [0, 22, -7.5] });
  C("corpo", [-3.5, 11.5, -7.6], [7, 4, 0], tufo, { nome: "peito_tufo" });''',
 '''  C("corpo", [-3.5, 18, -9], [7, 4, 3], peitoAlto, { nome: "peito", rot: [12, 0, 0], pivo: [0, 22, -7.5] });
  C("corpo", [-2.5, 15, -8.5], [5, 3, 2], peitoBaixo, { nome: "peito_baixo", rot: [12, 0, 0], pivo: [0, 22, -7.5] });
  C("corpo", [-2.5, 11.5, -7.2], [5, 4, 0], tufo, { nome: "peito_tufo" });'''),
])

# ---------------- CRINA ----------------
troca('parte_crina.js', [
# franja: 1 px de cílio a mais por cima da crina, no olho visível (o esquerdo dela)
('''  const FRANJA = [
    "bbbbbddbbbbb",
    "b....dd....b",
    "b..........b",''',
 '''  const FRANJA = [
    "bbbbbddbbbbb",
    "b....dd....k",
    "b..........b",'''),
('''  C("crina", [-6, 28, -7.3], [12, 8, 0], mapa(FRANJA), { nome: "crina_franja" });''',
 '''  const franja = (f, i, j, w, h) => (FRANJA[j] && FRANJA[j][i] === "k") ? tom("pretoc", 4) : mapa(FRANJA)(f, i, j, w, h);
  C("crina", [-6, 28, -7.3], [12, 8, 0], franja, { nome: "crina_franja" });'''),
('''  const CHAMA = ["....dd.", "....dbd", "...dbbd", "...dbbd", "..dbbbd", "..dbbbd", ".dbbbbd", ".dbbbbd", "dbbbbbd", "dbbbbbd"];''',
 '''  // v11: 7 de altura (com 10 lia "espeto" ao lado da pluma)
  const CHAMA = ["....dd.", "...dbbd", "...dbbd", "..dbbbd", "..dbbbd", "dbbbbbd", "dbbbbbd"];'''),
('''  confere(CHAMA, 7, "CHAMA"); confere(PLUMA, 9, "PLUMA"); confere(FOLHA_P, 4, "FOLHA_P");''',
 '''  // v11: a pluma em 2 trechos. BASE 9 × 8 (linha 0 = alto): a borda de FORA (coluna 8) é reta; a raiz afina pela
  // borda de dentro em degraus de 3 linhas. PONTA 7 × 7: a borda de dentro (coluna 0) é reta e o fim cai em gancho.
  const PLUMA_BASE = [
    "dbbbcbbbd",
    "dbbbcbbbd",
    ".dbbcbbbd",
    ".dbbcbbbd",
    ".dbbcbbbd",
    "...dbbbbd",
    "...dbbbbd",
    "...dbbbbd",
  ];
  const PLUMA_PONTA = [
    "dd.....",
    "dbd....",
    "dbbdd..",
    "dbbbbd.",
    "dbbbbbd",
    "dbbbbbd",
    "dbbbbbd",
  ];
  // lâmina cruzada no eixo da base (5 × 8, coluna 0 = frente)
  const PLUMA_CRUZ = [".ddd.", "dbbbd", "dbbbd", "dbbbd", "dbbbd", ".dbd.", ".dbd.", ".dbd."];
  confere(CHAMA, 7, "CHAMA"); confere(PLUMA_BASE, 9, "PLUMA_BASE"); confere(PLUMA_PONTA, 7, "PLUMA_PONTA");
  confere(PLUMA_CRUZ, 5, "PLUMA_CRUZ"); confere(FOLHA_P, 4, "FOLHA_P");'''),
('''  G("topete_m", "topete", [0, 36, -3], [-8, 0, -10]);
  C("topete_m", [-3.5, 36, -3], [7, 10, 0], mapa(CHAMA), { nome: "topete_petala_meio" });
  // a GRANDE PLUMA: sobe 35° para a direita dela, na frente da chama; o gancho cai para o lado da mecha do olho
  G("topete2", "topete", [-1, 36, -6], [0, 0, -35]);
  C("topete2", [-5.5, 36, -6], [9, 13, 0], mapa(PLUMA), { nome: "topete_pluma" });''',
 '''  G("topete_m", "topete", [0, 36, -3], [-8, 0, -25]);
  C("topete_m", [-3.5, 36, -3], [7, 7, 0], mapa(CHAMA), { nome: "topete_petala_meio" });
  // a GRANDE PLUMA (v11, 2 trechos): a base sobe 35° para a direita dela; a ponta gira mais 40° pela quina de FORA
  // da base (a borda de fora fica contínua) e cai em gancho para o lado da mecha do olho
  G("topete2", "topete", [-1, 35, -6], [0, 0, -35]);
  C("topete2", [-5, 35, -6], [9, 8, 0], mapa(PLUMA_BASE), { nome: "topete_pluma" });
  C("topete2", [-0.5, 35, -8.5], [0, 8, 5], mapa(PLUMA_CRUZ, true), { nome: "topete_pluma_cruz" });
  G("topete3", "topete2", [4, 43, -6], [0, 0, -40]);
  C("topete3", [-3, 43, -6.1], [7, 7, 0], mapa(PLUMA_PONTA), { nome: "topete_pluma_ponta" });'''),
])
troca('animacoes.py', [
('''        "topete2": {"rotation": [0, 0, sin(90, 2.5, 190)]},
        "topete_e": {"rotation": [0, 0, sin(90, 2.5, 170)]},''',
 '''        "topete2": {"rotation": [0, 0, sin(90, 2.0, 190)]},
        "topete3": {"rotation": [0, 0, sin(90, 3.0, 230)]},
        "topete_e": {"rotation": [0, 0, sin(90, 2.5, 170)]},'''),
('''        "topete2": {"rotation": [0, 0, sin(360, 4.0, 150)]},
        "topete_e": {"rotation": [0, 0, sin(360, 4.0, 170)]},''',
 '''        "topete2": {"rotation": [0, 0, sin(360, 3.0, 150)]},
        "topete3": {"rotation": [0, 0, sin(360, 4.0, 200)]},
        "topete_e": {"rotation": [0, 0, sin(360, 4.0, 170)]},'''),
])
print('ok')
