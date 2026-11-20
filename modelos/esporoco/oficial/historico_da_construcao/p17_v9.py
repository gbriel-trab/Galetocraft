"""Esporocó v9 — 2ª nota do revisor (v8: reconhecimento 7, sensualidade 5,5, encaixe 7 — "o que segura a nota é a
rigidez: cabelo liso em tábuas, peito em tábua e olho aberto demais"). A crina foi reescrita à parte
(parte_crina.js: pétalas em chama e folha, cortinas abrindo com pontas, mecha do olho em S). Aqui:
- OLHO: fenda oblíqua de 1 px que sobe para fora (canto de dentro baixo, canto de fora alto) sob o cílio grosso em
  degrau, com a pálpebra malva por cima do canto de dentro; as pálpebras de piscar acompanham;
- PEITO cheio 7 × 7 × 3 com o alto 2 px à frente do pescoço e a base recuando até o ventre (era uma cunha
  pendurada: "avental"); 1 tufo 2 × 2 recortado em cada borda; pescoço a 18° com ~6 px à mostra;
- ASAS deitadas 20° (a diagonal de folha, de lado);
- CAUDA: as 2 penas de fora giram 58° e mostram a face (e a marca de olho) de lado; sai a pena de perfil fina;
- dedos 1 px mais para a frente (a face de cima do dedo do meio coincidia com a da almofada do pé)."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_cabeca.js', [
('''    "..........",
    "k........k",
    "kkkm..mkkk",
    "WGPW..WPGW",
    ".gg....gg.",
    ".rr....rr.",''',
 '''    "..........",
    "kkmm..mmkk",
    "WGkk..kkGW",
    "..PW..WP..",
    ".rr....rr.",
    "..........",'''),
('''//   - olho de GATA 4 × 4: o canto de fora 1 px acima (k), linha de cílios de 3 px com a sombra malva (m) do lado do
//     bico, íris verde 2 × 2 com a pupila em cima do lado do bico e a metade de baixo mais clara, branco dos 2 lados;''',
 '''//   - olho em FENDA OBLÍQUA (v9): o cílio preto em degrau (2 px altos do lado de fora, 2 px baixos do lado do
//     bico, com a pálpebra malva por cima), e a fenda de 1 px subindo para fora: branco e íris escura embaixo do
//     lado do bico, íris clara e branco em cima do lado de fora. É a inclinação que lê "já escolheu o alvo";'''),
('''    if (j === 2 && k === 0) return tom("pretoc", 4);                 // a linha de cílios dobra a quina…
    if (j === 1 && k === 1) return tom("pretoc", 4);                 // …e sobe (o "gatinho")
    if (j === 3 && k === 0) return tom("alvo", 0);''',
 '''    if (j === 1 && k === 0) return tom("pretoc", 4);                 // o cílio de fora dobra a quina…
    if (j === 0 && k === 1) return tom("pretoc", 4);                 // …e sobe (o "gatinho")
    if (j === 2 && k === 0) return tom("alvo", 0);'''),
('''  const palpebra = (f, i, j, w, h) => tom("corado", j === 0 ? 1 : 2);''',
 '''  // fechada: a pálpebra malva em cima e a linha de cílios embaixo
  const palpebra = (f, i, j, w, h) => j === 0 ? tom("malva", 0) : tom("pretoc", 4);'''),
('''  G("palpebras", "cabeca", [0, 32, -7]);
  C("palpebras", [-5, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 31, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_e" });''',
 '''  G("palpebras", "cabeca", [0, 33, -7]);
  C("palpebras", [-5, 32, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_d" });
  C("palpebras", [1, 32, -6.6], [4, 2, 0], palpebra, { nome: "palpebra_e" });'''),
])

troca('parte_tronco.js', [
('''    if (f === "north") {
      if (j === 0) return tom("cre", 0);
      return tom("cre", j >= h - 1 ? 2 : 1);
    }
    return tom("cre", 2);
  };''',
 '''    if (f === "north") {
      if (j <= 1) return tom("cre", 0);                                // o alto do peito pega a luz
      return tom("cre", j >= h - 1 ? 2 : 1);
    }
    return tom("cre", j <= 1 ? 1 : 2);
  };
  // tufo 2 × 2 de cada borda do peito: a ponta para fora e para baixo
  const tufoLado = s => (f, i, j) => ((s > 0 ? i : 1 - i) === 1 && j === 0) ? null : tom("cre", j === 1 ? 2 : 1);'''),
('''  C("corpo", [-3, 15, -8], [6, 8, 2], peito, { nome: "peito", rot: [18, 0, 0], pivo: [0, 15, -7] });
  C("corpo", [-3, 11, -8.2], [6, 4, 0], tufo, { nome: "peito_tufo" });
  // v8b: o pescoço nasce do alto do peito e sobe 30° para trás até a cabeça (a linha em S fica contínua)
  C("corpo", [-2, 21, -10], [4, 8, 4], pescoco, { nome: "pescoco", rot: [-30, 0, 0], pivo: [0, 21, -8] });''',
 '''  // v9: peito CHEIO 7 × 7 × 3 girando pelo ALTO: o alto fica 2 px à frente do pescoço e a base recua 1,5 px até o
  // ventre (a cunha da v8 ficava pendurada à frente, tão saliente embaixo quanto em cima: "avental")
  C("corpo", [-3.5, 15, -9], [7, 7, 3], peito, { nome: "peito", rot: [12, 0, 0], pivo: [0, 22, -7.5] });
  C("corpo", [-3, 11.5, -7.6], [6, 4, 0], tufo, { nome: "peito_tufo" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("corpo", [s > 0 ? 3.5 : -5.5, 17, -8.3], [2, 2, 0], tufoLado(s), { nome: `peito_tufo_${l}` });
  // o pescoço nasce atrás do alto do peito e sobe 18° para trás até a cabeça: ~6 px à mostra
  C("corpo", [-2, 22, -7], [4, 7, 4], pescoco, { nome: "pescoco", rot: [-18, 0, 0], pivo: [0, 22, -5] });'''),
])

troca('parte_asas.js', [
('''G(a, "corpo", [5 * s, 23, -1], [14, 0, -13 * s]);''', '''G(a, "corpo", [5 * s, 23, -1], [20, 0, -13 * s]);'''),
('''// O osso pende do ombro, abre 13° para fora e deita 14° para trás''', '''// O osso pende do ombro, abre 13° para fora e deita 20° para trás'''),
])

troca('parte_cauda.js', [
('''  C("cauda", [0, 1, 3], [0, 13, 10], penaL, { nome: "cauda_pena_perfil" });
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`cauda_${l}`, "cauda", [2 * s, 14, 5], [0, 30 * s, -20 * s]);
    C(`cauda_${l}`, [5 * s - 3.5, -1, 5], [7, 16, 0], pena, { nome: `cauda_pena_${l}` });
  }''',
 '''  // v9: as 2 penas de fora giram 58° como portas (a dobradiça é a borda de dentro): de lado mostram a FACE com a
  // marca de olho e continuam a diagonal da asa; a pena de perfil fina ("ramos") saiu
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`cauda_${l}`, "cauda", [2 * s, 14, 5.5], [0, 58 * s, -10 * s]);
    C(`cauda_${l}`, [s > 0 ? 2 : -9, -1, 5.5], [7, 16, 0], pena, { nome: `cauda_pena_${l}` });
  }'''),
])

troca('parte_pernas.js', [
('''      C(d, [cx - 0.5, 0, -5], [1, 1, 4], dedo, { nome: d });''',
 '''      C(d, [cx - 0.5, 0, -6], [1, 1, 4], dedo, { nome: d });          // começa na frente da almofada (sem faces no mesmo plano)'''),
])

troca('animacoes.py', [
('''        "mecha_olho": {"rotation": [0, 0, sin(90, 2.0, 60)]},
        "topete": {"rotation": [sin(90, 2.0, 110), 0, sin(90, 1.5, 150)]},
        "topete_m": {"rotation": [sin(90, 2.0, 150), 0, 0]},
        "topete_e": {"rotation": [0, 0, sin(90, 2.5, 170)]},
        "topete3": {"rotation": [0, 0, sin(90, 3.0, 190)]},''',
 '''        "mecha_olho": {"rotation": [0, 0, sin(90, 1.5, 60)]},
        "mecha_olho2": {"rotation": [0, 0, sin(90, 2.5, 110)]},
        "cortina_d": {"rotation": [0, 0, sin(90, 1.5, 80)]},
        "cortina_e": {"rotation": [0, 0, sin(90, -1.5, 100)]},
        "topete": {"rotation": [sin(90, 2.0, 110), 0, sin(90, 1.5, 150)]},
        "topete_m": {"rotation": [sin(90, 2.0, 150), 0, 0]},
        "topete2": {"rotation": [0, 0, sin(90, 2.5, 190)]},
        "topete_e": {"rotation": [0, 0, sin(90, 2.5, 170)]},'''),
('''        "mecha_d": {"rotation": [sin(90, 1.5, 180), 0, sin(90, 1.0, 150)]},
''', ''),
('''        "mecha_olho": {"rotation": [0, 0, sin(360, 3.0, 60)]},
        "topete": {"rotation": [sin(720, 3.0, 90), 0, 0]},
        "topete3": {"rotation": [0, 0, sin(360, 4.0, 150)]},''',
 '''        "mecha_olho": {"rotation": [0, 0, sin(360, 2.0, 60)]},
        "mecha_olho2": {"rotation": [0, 0, sin(360, 3.5, 110)]},
        "cortina_d": {"rotation": [0, 0, sin(360, 2.5, 80)]},
        "cortina_e": {"rotation": [0, 0, sin(360, 2.5, 100)]},
        "topete": {"rotation": [sin(720, 3.0, 90), 0, 0]},
        "topete2": {"rotation": [0, 0, sin(360, 4.0, 150)]},
        "topete_e": {"rotation": [0, 0, sin(360, 4.0, 170)]},'''),
('''        "mecha_d": {"rotation": [sin(720, 3.0, 170), 0, sin(360, -1.5, 80)]},
''', ''),
])
print('ok')
