"""Esporocó v9a — minha leitura da prancha v8 × ficha, enquanto o revisor avalia a v8:
- de frente a ficha abre em "A" pelas FOLHAS (até ±12); na v8 o corpo ficou uma coluna reta de ±9,5. As folhas de
  fora de cada asa passam para um osso próprio aberto 12° (as placas continuam estreitas);
- de lado o topete era um bloco com uma ponta: o plano de perfil cresce para 20 × 11, com 3 pétalas varrendo para
  trás (a última passa da nuca)."""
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


troca('parte_asas.js', [
('''    C(a, [9 * s, 4, -7], [0, 6, 13], folhas(UNI_E, "vesc", true, l, 0, true), { nome: `${a}_folhas_fora` });''',
 '''    // v9a: as folhas de fora abrem 12° (de frente o corpo abre em "A" pelas folhas, como na ficha)
    G(`${a}_folhas`, a, [9 * s, 10, -1], [0, 0, -12 * s]);
    C(`${a}_folhas`, [9 * s, 4, -7], [0, 6, 13], folhas(UNI_E, "vesc", true, l, 0, true), { nome: `${a}_folhas_fora` });'''),
('''    C(a, [8 * s, 2, -6], [0, 8, 13], folhas(UNI_S, "vmed", true, l, 2, false), { nome: `${a}_claras_fora` });''',
 '''    C(`${a}_folhas`, [8 * s, 2, -6], [0, 8, 13], folhas(UNI_S, "vmed", true, l, 2, false), { nome: `${a}_claras_fora` });'''),
])
bloco('parte_crina.js', '  // perfil 16 × 11', '  // pétala: placa lisa', '''  // perfil 20 × 11 (coluna 0 = frente): a pétala alta do meio e 2 pétalas varrendo para trás (a última passa da nuca)
  const PERFIL = [
    "......bb............",
    ".....lbbb...........",
    ".....lbbb....bb.....",
    "....lbbbbb..lbbb....",
    "....lbbbbbd.lbbb..b.",
    "...lbbbbbbdlbbbb.lb.",
    "...lbbbbbbdbbbbbdbbb",
    "..lbbbbbbdbbbbbbdbbb",
    "..bbbbbbbbbbbbbdbbb.",
    ".bbbbbbbbbbbbbbbbb..",
    ".ddddddddddddddd....",
  ];
  confere(PERFIL, 20, "PERFIL");
''')
troca('parte_crina.js', [
('''  C("topete", [0, 35, -9], [0, 11, 16], mapa(PERFIL, true), { nome: "topete_perfil" });''',
 '''  C("topete", [0, 35, -9], [0, 11, 20], mapa(PERFIL, true), { nome: "topete_perfil" });'''),
])
print('ok')
