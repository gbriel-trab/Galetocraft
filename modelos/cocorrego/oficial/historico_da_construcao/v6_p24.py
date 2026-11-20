import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


# ---------- ESTAMPAS: onda com a espuma CONTORNADA (arcos limpos) e símbolo do peito em vírgula cheia ----------
troca('parte_estampas.js', [
('''  // v24: arco centrado sobre o caracol e o gancho sem os pixels de canto (quadrado lia "grega")
  const ONDA = [
    "..wwww..",
    ".wwwwww.",
    "wwwnwwww",
    "wwnwnwww",
    "wwwwnwww",
  ];
  const onda = (u, v) => {
    if (v < 0 || v >= ONDA.length) return null;
    const ch = ONDA[v][((u % 8) + 8) % 8];
    return ch === "." ? null : ch;
  };''',
 '''  // v25 (revisão no jogo: lia "respingo"): espuma em ARCOS limpos de 3 px com 1 px de contorno marinho por cima
  // (o = contorno), gancho inteiro 3 × 3; ONDA_LISA é o mesmo arco sem o gancho (1 gancho só por face nas mangas)
  const ONDA = [
    "..oooo..",
    ".owwwwo.",
    "ownnnwwo",
    "wwnwnwww",
    "wwwwnwww",
  ];
  const ONDA_LISA = ["..oooo..", ".owwwwo.", "owwwwwwo", "wwwwwwww", "wwwwwwww"];
  const onda = (u, v, gancho = true) => {
    if (v < 0 || v >= ONDA.length) return null;
    const ch = (gancho ? ONDA : ONDA_LISA)[v][((u % 8) + 8) % 8];
    return ch === "." ? null : ch;
  };'''),
('''  // v24: disco 6 × 6 de cantos cortados: aro azul, espiral branca e miolo marinho
  const TOMOE = [".aaaa.", "awwwwa", "awnnwa", "awnwwa", "awnnna", ".aaaa."];''',
 '''  // v25: disco azul SÓLIDO com uma vírgula branca cheia (o caracol já aparece nas mangas, na barra, nas costas e na
  // bochecha; o símbolo precisa ser diferente deles)
  const TOMOE = [".bbbb.", "bwwbbb", "bwwwbb", "bbbwwb", "bbbbwb", ".bbbb."];'''),
('''    return ch === "w" ? tom("branco", 1) : ch === "a" ? tom("azul", 2) : tom("marinho", 2);''',
 '''    return ch === "w" ? tom("branco", 1) : tom("azul", 2);'''),
])

# ---------- MANGAS: laranja liso junto da espuma; 2 arcos por face e o gancho só no primeiro ----------
troca('parte_mangas.js', [
('''    const ch = E.onda(i + (f === "north" || f === "south" ? 4 : 0), j);
    if (ch) return ch === "w" ? tom("branco", (dentroDe(lado, f) || j >= 3) ? 2 : 1) : tom("marinho", 2);
    return sv("laranja", dentroDe(lado, f) ? 3 : 2.4, i, j);''',
 '''    const ch = E.onda(i, j, i < 8);                                // 2 arcos por face, gancho só no primeiro
    if (ch) return ch === "w" ? tom("branco", (dentroDe(lado, f) || j >= 3) ? 2 : 1) : tom("marinho", 2);
    return tom("laranja", dentroDe(lado, f) ? 3 : 2);              // laranja LISO junto da espuma (pontilhado lia "respingo")'''),
('''    return sv("laranja", 1.2 + 1.3 * (j + 0.5) / h, i, j);''',
 '''    return sv("laranja", 1.2 + 1.0 * (j + 0.5) / h, i, j);         // termina em tom 2 liso (sem pontilhado junto da boca)'''),
])

# ---------- TRONCO: capuz (faixa + triângulo liso com borda clara e sombra no painel), barra, laranja mais liso ----------
troca('parte_tronco.js', [
('''  const LAR = (y, i, j, d = 0) => sv("laranja", 2 + lz(y) + d, i, j);''',
 '''  const LAR = (y, i, j, d = 0) => sv("laranja", 2 + lz(y) * 0.6 + d, i, j);   // v25: degradê mais curto (liso na saia)'''),
('''  const costas = (x, y, i, j) => {''',
 '''  const costas = (x, y, i, j) => {
    const yb = 38 - (13 - Math.abs(x)) / 1.625;                    // borda de baixo do capuz (triângulo)
    if (Math.abs(x) < 13 && y < yb - 0.3 && y > yb - 1.8 && y > 26) return tom("marinho", 4);   // sombra do capuz no painel'''),
('''    const hw = w / 2 - j * 1.3, m = Math.abs(i + 0.5 - w / 2);    // meia largura em cada linha: 13 → 1,3
    if (m > hw) return null;
    if (m > hw - 1.3 || j === h - 1) return tom("marinho", 3);     // contorno do pano
    return sv("marinho", 0.9 + 0.9 * (j + 0.5) / h, i, j);''',
 '''    const passo = w / 2 / h, hw = w / 2 - j * passo, m = Math.abs(i + 0.5 - w / 2);   // meia largura: 13 → 1,6
    if (m > hw) return null;
    if (m > hw - passo || j === h - 1) return tom("marinho", 0);   // borda de baixo clara (sem linha riscada por dentro)
    return tom("marinho", 1);'''),
('''  C("capuz", [-13, 37, 10], [26, 5, 3], capuz, { nome: "capuz" });
  C("capuz", [-13, 27, 13], [26, 10, 0], ponta, { nome: "capuz_ponta" });''',
 '''  C("capuz", [-13, 38, 10], [26, 4, 3], capuz, { nome: "capuz" });
  C("capuz", [-13, 30, 13], [26, 8, 0], ponta, { nome: "capuz_ponta" });   // a ponta para 4 px acima da corda'''),
('''    const ch = jb >= 0 ? E.onda(u + 2, jb) : null;
    if (ch) return ch === "w" ? tom("branco", jb >= 3 ? 2 : 1) : tom("marinho", 2);''',
 '''    const ch = jb >= 0 ? E.onda(u + 2, jb, Math.floor((u + 2) / 8) % 2 === 0) : null;   // gancho em arcos alternados
    if (ch) return ch === "w" ? tom("branco", jb >= 3 ? 2 : 1) : tom("marinho", 2);
    if (jb >= 0) return tom("laranja", 2);                          // laranja LISO junto da espuma'''),
('''    if (f === "up") return (i < 2 || i >= w - 2 || j < 2 || j >= h - 2) ? tom("marinho", 1) : tom("marinho", 3);''',
 '''    if (f === "up") return (i < 2 || i >= w - 2 || j < 2 || j >= h - 2) ? tom("marinho", 0) : tom("marinho", 1);   // v25: no jogo ficava quase preta'''),
])
print('ok')
