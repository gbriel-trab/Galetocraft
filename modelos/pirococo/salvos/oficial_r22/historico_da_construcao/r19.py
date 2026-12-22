B = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v10/blockbench/'


def ed(n, rep):
    p = B + n
    s = open(p, encoding='utf8').read()
    for a, b in rep:
        assert s.count(a) == 1, (n, a[:80], s.count(a))
        s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ============================ CABEÇA: elmo, chifres, crista, cabelo ============================
ed('parte_cabeca.js', [
    # aro de prata: brilho em cima, sombra embaixo, em todos os lados (faixa de metal)
    ('''    if (f === "south") return tom("prata", j === 0 ? 1 : 2);
    if (f === "north") return tom("prata", j === 0 ? 0 : 1);
    return tom("prata", j === 0 ? 0 : 2);                                // lados: brilho em cima''',
     '''    if (f === "south") return tom("prata", j === 0 ? 1 : 3);
    if (f === "north") return tom("prata", j === 0 ? 0 : 2);            // r19: brilho em cima, sombra embaixo (metal)
    return tom("prata", j === 0 ? 0 : 2);                                // lados: brilho em cima'''),
    # chifre: crescente sombreado (borda de fora clara, de dentro laranja)
    ('''    if (base && f === "north" && j >= h - 2) return tom("ouro", 2);       // a guarda da bochecha 1 tom abaixo
    if (f === "north") return tom("ouro", 1);''',
     '''    if (base && f === "north" && j >= h - 2) return tom("ouro", 2);       // a guarda da bochecha 1 tom abaixo
    if (f === "north" || f === "south") {                                  // r19: foice sombreada — fora clara, dentro laranja
      const u = (f === "north") === (s < 0) ? i : w - 1 - i;            // 0 = borda de fora
      return u === 0 ? tom("ouro", 0) : u === w - 1 ? tom("cobre", 2) : tom("ouro", f === "north" ? 1 : 2);
    }'''),
    ('''    if (f === "south") return tom("ouro", 3);
    return tom("ouro", foraF ? 2 : 3);
  };''',
     '''    return tom("ouro", foraF ? 1 : 3);
  };'''),
    # elmo: calota mais estreita (fica atrás da placa de frente; com 8 lia "chapéu")
    ('  C("aro", [-4, 42, -4.5], [8, 2, 7], calota, { nome: "calota" });',
     '  // r19 (revisor: a calota de 8 lia "chapéu chato"): 5 de largura, escondida atrás da placa de frente; de lado e de\n'
     '  // trás ela é o alto roxo da cabeça\n'
     '  C("aro", [-2.5, 42, -4.5], [5, 2, 7], calota, { nome: "calota" });'),
    # chifres em foice: base 3 de largura, ponta 2 voltando mais
    ('''    G(`chifre_${l}`, "cabeca", [5.5 * s, 37, -1.5], [-15, 0, 24 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 6.5)[0], 37, -2.5], [2, 7, 2], chifre(s, true), { nome: `chifre_${l}` });
    C(`chifre_${l}`, [X(s, 4.5, 6.5)[0], 44, -2.5], [2, 4, 2], chifre(s, false), { nome: `chifre_${l}_ponta`, rot: [0, 0, -52 * s], pivo: [5.5 * s, 44, -1.5] });''',
     '''    // r19 (revisor: "dois segmentos retos, leem orelhas de gato"): FOICE — base grossa 3 × 6 × 2 abrindo 22°, ponta
    // 2 × 5 × 2 voltando 58° para dentro, pintada com a borda de fora clara e a de dentro laranja (a curva vem da luz)
    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-15, 0, 22 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    C(`chifre_${l}`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta`, rot: [0, 0, -58 * s], pivo: [6 * s, 43, -1.5] });'''),
    # crista: massa clara, perfil e frente redesenhados (chamas cheias, sem pixel escuro)
    ('  C("crista", [-1, 44, -3], [2, 2, 5], (f) => tom("verm", f === "up" ? 1 : f === "down" ? 3 : 2), { nome: "crista_massa" });',
     '  C("crista", [-1, 44, -3], [2, 2, 5], (f) => tom("verm", f === "up" ? 0 : 1), { nome: "crista_massa" });'),
])

p = B + 'parte_cabeca.js'
s = open(p, encoding='utf8').read()
i = s.index('  C("crista", [0, 44, -4.5], [0, 7, 10], des(10, 7, [')
j = s.index('  // JUBA (r12, desenhada à mão)')
s = s[:i] + '''  // r19 (revisor: "pontos soltos escuros, sem massa"): CRISTA desenhada à mão, 3 chamas CHEIAS em vermelho vivo, sem
  // nenhum pixel escuro; de frente a do meio sobe e as de lado curvam para fora; de perfil as 3 varrem para trás
  const CRISTA_P = [
    "......a...",
    "...a..aa..",
    "...aa.aab.",
    "a..abaabb.",
    "aa.abbabb.",
    ".abbbbbbb.",
    "..bbbbbbbb",
    "...cbbbbcc",
  ];
  C("crista", [0, 44, -4.5], [0, 8, 10], desenho(CRISTA_P, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_perfil" });
  const CRISTA = [
    "....a....",
    "...ab....",
    "a..abb..a",
    "ab.abb.ba",
    "ab.bbb.ba",
    ".bbbbbbb.",
    "..bbcbb..",
    "...ccc...",
  ];
  C("crista", [-4.5, 44, -1], [9, 8, 0], desenho(CRISTA, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });

''' + s[j:]

# cabelo: nuca lisa (2 tons, 1 linha entre mechas largas), 5 de fundo; costas em sino com 4 mechas largas
a = '''  const nuca = (f, i, j, w, h) => {
    if (f === "up") return tom("ameixa", 1);
    if (f === "down") return tom("ameixa", 3);
    if (f === "south") return tom("ameixa", 2);
    if (j === 0) return tom("ameixa", 2);                                // sombra do elmo
    return tom("ameixa", i % 3 === 2 ? 2 : (j < 3 && i % 3 === 0) ? 0 : 1);
  };'''
b = '''  // r19 (revisor: "parede de listras verticais, caixa atrás da cabeça"): LISO em 2 tons, mechas largas de 4 com 1 linha
  // entre elas e o brilho só nas 3 linhas de cima
  const nuca = (f, i, j, w, h) => {
    if (f === "up") return tom("ameixa", 1);
    if (f === "down") return tom("ameixa", 3);
    if (j === 0) return tom("ameixa", 2);                                // sombra do elmo
    if (i % 4 === 3 && j > 1) return tom("ameixa", 2);
    return tom("ameixa", (j < 4 && i % 4 === 0) ? 0 : j >= h - 2 ? 2 : 1);
  };'''
assert s.count(a) == 1
s = s.replace(a, b)
rep = [
    ('  C("juba", [-6, 31, 1], [12, 10, 6], nuca, { nome: "juba_nuca" });   // r17: 12 × 10 × 6 (1 de cada lado da cabeça de 10)',
     '  C("juba", [-6, 31, 1], [12, 10, 5], nuca, { nome: "juba_nuca" });   // r19: 5 de fundo (com 6 lia "caixa atrás da cabeça")'),
    ('    C("juba", [X(s, 5, 11)[0], 31, 0.5], [6, 9, 0], p, { nome: `juba_mecha_${l}`, rot: [0, -20 * s, 0], pivo: [5 * s, 36, 0.5] });',
     '    // r19: a mecha abre 10° para fora embaixo (na ficha a juba cai pelos lados e abre nos ombros)\n'
     '    C("juba", [X(s, 5, 11)[0], 31, 0.5], [6, 9, 0], p, { nome: `juba_mecha_${l}`, rot: [0, -20 * s, -10 * s], pivo: [5 * s, 40, 0.5] });'),
    ('    const kDe = (i, hw) => Math.max(0, Math.min(5, Math.floor(((i + 0.5 - 9) / hw + 1) / 2 * 6)));',
     '    // r19: 4 mechas LARGAS (eram 6 finas, liam "listras"), linha entre elas 1 tom só abaixo\n'
     '    const kDe = (i, hw) => Math.max(0, Math.min(3, Math.floor(((i + 0.5 - 9) / hw + 1) / 2 * 4)));'),
    ('        const centro = Math.abs(((i + 0.5 - 9) / hw + 1) / 2 * 6 - (k + 0.5)) < 0.35;',
     '        const centro = Math.abs(((i + 0.5 - 9) / hw + 1) / 2 * 4 - (k + 0.5)) < 0.45;'),
    ('        put(i, j, j === 0 ? 2 : linha ? 3 : j >= 7 ? 2 : (borda && j < 6) ? 0 : 1);',
     '        put(i, j, j === 0 ? 2 : linha ? 2 : j >= 8 ? 2 : (borda && j < 5) ? 0 : 1);'),
    ('  C("juba", [-9, 30.5, 7.05], [18, 10, 0], costas, { nome: "juba_costas", rot: [0, 180, 0], pivo: [0, 35.5, 7.05] });',
     '  C("juba", [-9, 30.5, 6.05], [18, 10, 0], costas, { nome: "juba_costas", rot: [0, 180, 0], pivo: [0, 35.5, 6.05] });'),
]
for a, b in rep:
    assert s.count(a) == 1, a[:80]
    s = s.replace(a, b)
open(p, 'w', encoding='utf8').write(s)

# ============================ TRONCO: gola, ombreiras, faixa ============================
ed('parte_tronco.js', [
    # gola: barra de 5 com aro de prata dos DOIS lados
    ('''      const u = s < 0 ? i : w - 1 - i;                                   // 0 = aro de prata
      if (u === 0) return tom("prata", j < 2 ? 0 : 1);
      if (j >= h - 2) return tom("roxo", 3);
      return tom("roxo", u === 1 ? 1 : 2);''',
     '''      const u = s < 0 ? i : w - 1 - i;                                   // 0 = aro de prata de fora
      if (u === 0) return tom("prata", j < 2 ? 0 : 1);
      if (u === w - 1) return tom("prata", 2);                           // r19: filete de prata também por dentro
      if (j >= h - 2) return tom("roxo", 3);
      return tom("roxo", u === 1 ? 1 : 2);'''),
    ('    C("corpo", [-2, 24, z], [4, 8, 2], barraGola(s), { nome: `gola_${l}`, rot: [0, 0, 37 * s], pivo: [0, 24, z + 1] });',
     '    // r19 (revisor: o V da ficha é largo e cobre quase o peito todo): barras de 5\n'
     '    C("corpo", [-2.5, 24, z], [5, 8, 2], barraGola(s), { nome: `gola_${l}`, rot: [0, 0, 37 * s], pivo: [0, 24, z + 1] });'),
    # ombreira: concha em 2 degraus (prata embaixo, placa roxa por cima)
    ('''    C("corpo", [X(s, 4.5, 11.5)[0], 30, -5.5], [7, 3, 10], ombreira(s), { nome: `ombreira_${l}`, rot: [0, 0, 18 * s], pivo: [4.5 * s, 33, -0.5] });''',
     '''    C("corpo", [X(s, 4.5, 11.5)[0], 30, -5.5], [7, 3, 10], ombreira(s), { nome: `ombreira_${l}`, rot: [0, 0, 18 * s], pivo: [4.5 * s, 33, -0.5] });
    // r19 (revisor: "caixa reta caída"): 2º degrau por cima — a folha roxa 5 × 1 × 8 com aro de prata — e a ombreira
    // vira CONCHA (1 degrau, régua §3)
    C("corpo", [X(s, 5, 10)[0], 33, -4.5], [5, 1, 8], ombreiraTopo, { nome: `ombreira_${l}_topo`, rot: [0, 0, 18 * s], pivo: [4.5 * s, 33, -0.5] });'''),
    ('''  // faixa das costas: roxa com aro de prata em cima (claro) e embaixo (escuro), filete roxo claro
  const faixa = (f, i, j, w, h) => {
    if (f === "up") return tom("prata", 1);
    if (f === "down") return tom("prata", 4);
    if (f !== "south" && f !== "north") return tom("prata", 2);
    return j === 0 ? tom("prata", 1) : j === h - 1 ? tom("prata", 3) : tom("roxo", j === 1 ? 1 : 2);
  };''',
     '''  const ombreiraTopo = (f, i, j, w, h) => {
    if (f === "up") return (i === 0 || i === w - 1 || j === 0 || j === h - 1) ? tom("prata", 0) : tom("roxo", i === 1 ? 0 : 1);
    if (f === "down") return tom("prata", 3);
    return tom("prata", 1);
  };
  // faixa das costas: roxa com aro de prata em cima (claro) e embaixo (escuro), filete roxo claro.
  // r19 (revisor: na ficha é um ARCO): os 2 cantos de cima recortados (o meio fica 1 mais alto que as pontas)
  const cantoFaixa = (i, j, w) => j === 0 && (i < 2 || i >= w - 2);
  const faixa = (f, i, j, w, h) => {
    if (f === "up") return (i < 2 || i >= w - 2) ? null : tom("prata", 0);
    if (f === "down") return tom("prata", 4);
    if (f !== "south" && f !== "north") return j === 0 ? null : tom("prata", 2);
    if (cantoFaixa(i, j, w)) return null;
    return j === 0 || (j === 1 && (i < 2 || i >= w - 2)) ? tom("prata", 0) : j === h - 1 ? tom("prata", 3) : tom("roxo", j <= 1 ? 1 : 2);
  };'''),
])

# ============================ CAUDA: cones maiores, em sino ============================
ed('parte_cauda.js', [
    ('  const cone = (f, i, j, w, h) => tom("ouro", f === "up" ? 0 : f === "down" ? 4 : j === h - 1 ? 3 : 1);',
     '  // r19 (revisor: na ficha os cones são grandes e redondos): 3 × 3 × 3 em SINO — a linha de baixo só no meio (ponta),\n'
     '  // brilho na quina de cima\n'
     '  const cone = (f, i, j, w, h) => {\n'
     '    if (f === "up") return tom("ouro", i === 1 && j === 1 ? 0 : 1);\n'
     '    if (f === "down") return i === 1 && j === 1 ? tom("ouro", 3) : null;\n'
     '    if (j === h - 1) return i === 1 ? tom("ouro", 3) : null;\n'
     '    return tom("ouro", j === 0 ? (i === 0 ? 0 : 1) : 2);\n'
     '  };'),
    ('    C(c, [x - 1, 25, 5], [2, 2, 2], cone, { nome: `${c}_cone` });',
     '    C(c, [x - 1.5, 24.5, 4.5], [3, 3, 3], cone, { nome: `${c}_cone` });'),
])
print('ok')
