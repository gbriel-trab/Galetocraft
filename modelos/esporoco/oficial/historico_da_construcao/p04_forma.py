"""Esporocó v4 — depois de ver a v3:
- topete: pétalas com PONTA (2 px) e vãos fundos entre elas (a v3 lia "chapéu de três bolas" de frente e "chapéu
  bicorne" de lado); o leque passa para a FRENTE do miolo (o miolo tapava o desenho);
- cortinas da crina mais para trás: de lado o rosto creme tem 6 px antes da crina (na ficha o rosto é grande);
- juba das costas caindo 8° para trás, com mechas em S e uma faixa de brilho (a v3 lia "geladeira listrada");
- cauda: mais 1 plano de perfil com uma pena-folha (de lado as 3 penas ficavam de fio)."""
import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')
for f in os.listdir('.'):
    if f.startswith('parte_') and f.endswith('.js'):
        shutil.copy(f, f[:-3] + '_v3.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


def bloco(p, ini, fim, novo):
    s = open(p, encoding='utf8').read()
    i0 = s.index(ini); i1 = s.index(fim, i0)
    open(p, 'w', encoding='utf8').write(s[:i0] + novo + s[i1:])


bloco('parte_crina.js', '  const PERFIL = [', '  // leque de frente 24 × 13', '''  const PERFIL = [
    "..........bb..........",
    ".........cbb..........",
    ".........bbbb....bb...",
    "........cbbbb...cbb...",
    ".......cbbbbbb..bbb...",
    "......cbbbbbbb.dbbbb..",
    ".....cbbbbbbbbbdbbbb.b",
    "....cbbbbbbbbbdbbbbdbb",
    "...cbbbbbbbbbbdbbbbdbb",
    "..bbbbbbbbbbbbbbbbbbb.",
    ".cbbbdbbbbbbbbbbbbbb..",
    "cbbbd.dddddddddddd....",
    "bbbd..................",
    ".bb...................",
  ];
  confere(PERFIL, 22, "PERFIL");
''')
bloco('parte_crina.js', '  const LEQUE = [', '  // ---------- mechas dos ombros', '''  const LEQUE = [
    ".............bb.........",
    "............cbb.........",
    "...........cbbb.........",
    "....bbb....cbbbb....b...",
    "..cbbbbb..cbbbbb...bb...",
    ".cbbbbbbb.cbbbbbb.cbb...",
    "cbbbbbbbbdbbbbbbbdbbbb..",
    "bbb.bbbbbdbbbbbbbdbbbbb.",
    "bb..bbbbbbdbbbbbdbbbbbb.",
    "b....bbbbbdbbbbbdbbbbb..",
    "......bbbbbbbbbbbbbbb...",
    ".......bbbbbbbbbbbbb....",
    "........dddddddddddd....",
  ];
  confere(LEQUE, 24, "LEQUE");

''')
troca('parte_crina.js', [
# massas: de costas, 3 mechas em S (a separação anda 1 px no meio da altura) e 1 faixa de brilho
('''    const per = f === "south" ? 6 : 4;                                // de costas: mechas largas de 6 px
    const k = (((i + fase) % per) + per) % per;
    if (k === per - 1 && j > 0) return T(Math.min(4, Math.round(v) + 1));
    if (f === "south" && k === 0 && j > 0) return T(Math.max(0, Math.round(v) - 1));   // filete de luz de cada mecha
    return T(Math.round(v));                                           // faixas LISAS (sem pontilhado)''',
 '''    if (f === "south") {
      // de costas: mechas largas em S (a separação anda 1 px a cada 3 linhas) e 1 faixa de brilho no alto da peça
      const u = i + (Math.floor(j / 3) % 2);
      const k = (((u + fase) % 5) + 5) % 5;
      if (k === 4) return T(Math.min(4, Math.round(v) + 1));
      if (j === 1 && k !== 3) return T(Math.max(0, Math.round(v) - 1));
      return T(Math.round(v));
    }
    const k = (((i + fase) % 4) + 4) % 4;
    if (k === 3 && j > 0) return T(Math.min(4, Math.round(v) + 1));
    return T(Math.round(v));                                           // faixas LISAS (sem pontilhado)'''),
('''    C("crina", [X(s, 5, 8)[0], 24, -3], [3, 10, 5], massa(34, 2), { nome: `crina_lado_${l}` });''',
 '''    C("crina", [X(s, 5, 8)[0], 24, -1], [3, 10, 3], massa(34, 2), { nome: `crina_lado_${l}` });   // v4: mais atrás'''),
('''  C("topete", [-13, 34, -1], [24, 13, 0], mapa(LEQUE), { nome: "topete_leque", rot: [-12, 0, 0], pivo: [0, 36, -1] });''',
 '''  // v4: o leque fica NA FRENTE do miolo (o miolo tapava o meio do desenho)
  C("topete", [-13, 34, -5.6], [24, 13, 0], mapa(LEQUE), { nome: "topete_leque", rot: [-10, 0, 0], pivo: [0, 36, -5.6] });'''),
('''  G("juba", "corpo", [0, 25, 4]);
  C("juba", [-8, 18, 3], [16, 8, 4], massa(26, 3), { nome: "juba_meio" });
  C("juba", [-5, 13, 5], [10, 6, 3], massa(19, 1), { nome: "juba_baixo" });
  C("juba", [-5, 8, 8], [10, 5, 0], mapa(PONTA), { nome: "juba_ponta" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 4, 8)[0], 13, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });''',
 '''  // v4: a juba cai 8° para trás (deita sobre as costas em vez de descer a prumo)
  G("juba", "corpo", [0, 26, 4], [8, 0, 0]);
  C("juba", [-8, 17, 3], [16, 9, 4], massa(26, 3), { nome: "juba_meio" });
  C("juba", [-5, 12, 5], [10, 6, 3], massa(18, 1), { nome: "juba_baixo" });
  C("juba", [-5, 7, 8], [10, 5, 0], mapa(PONTA), { nome: "juba_ponta" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C("juba", [X(s, 5, 9)[0], 12, 7], [4, 5, 0], canto(s), { nome: `juba_canto_${l}` });'''),
])

troca('parte_cabeca.js', [
('''    if (k >= 5) return tom("crina", 3);                              // debaixo da cortina da crina''',
 '''    if (k >= 6) return tom("crina", 3);                              // debaixo da cortina da crina'''),
('''    return tom("cre", k >= 4 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo''',
 '''    return tom("cre", k >= 5 ? 2 : j >= 7 ? 2 : 1);                  // sombra junto da crina e no queixo'''),
])

troca('parte_cauda.js', [
('''  const pena = (f, i, j, w, h) => {''',
 '''  // v4: pena-folha de PERFIL (6 × 15, coluna 0 = frente): de lado as 3 penas de trás ficavam de fio
  const PENA_L = [
    "ss....", "sss...", "bsss..", "bssss.", "bssssb", "bssssb", ".bsssb", ".bsssb", ".bsssb", "..bssb", "..bssb", "...bsb",
    "...bsb", "....bb", "....b.",
  ];
  const penaL = (f, i, j, w, h) => {
    const ch = PENA_L[j] && PENA_L[j][col(f, i, w)];
    if (!ch || ch === ".") return null;
    return tom("salvia", ch === "b" ? 3 : j < 3 ? 3 : 2);
  };
  const pena = (f, i, j, w, h) => {'''),
('''  C("cauda", [-3.5, 0, 7], [7, 15, 0], pena, { nome: "cauda_pena_m" });''',
 '''  C("cauda", [-3.5, 0, 7], [7, 15, 0], pena, { nome: "cauda_pena_m" });
  C("cauda", [0, 0, 4], [0, 15, 6], penaL, { nome: "cauda_pena_perfil" });'''),
])
print('ok')
