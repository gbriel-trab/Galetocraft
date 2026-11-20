import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v6/blockbench')
for f in ('parte_mangas', 'parte_tronco', 'parte_estampas'):
    shutil.copy(f + '.js', f + '_v25.js.bak')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_estampas.js', [
('''  const TOMOE = [".bbbb.", "bwwbbb", "bwwwbb", "bbbwwb", "bbbbwb", ".bbbb."];''',
 '''  // v26: disco 5 × 5 (o 6 × 6 lia "botão azul com um risco"): cabeça 2 × 2 e cauda fina
  const TOMOE = [".bbb.", "bwwbb", "bwwwb", "bbbwb", ".bbb."];'''),
])

troca('parte_tronco.js', [
# laranja em faixas LISAS (o pontilhado entre os tons lia "arranhões" no jogo)
('''  const LAR = (y, i, j, d = 0) => sv("laranja", 2 + lz(y) * 0.6 + d, i, j);   // v25: degradê mais curto (liso na saia)''',
 '''  // v26: laranja em faixas LISAS, sem pontilhado (no jogo os pixels soltos liam "arranhões"): claro só no ombro
  const LAR = (y, i, j, d = 0) => tom("laranja", Math.round(2 + lz(y) * 0.6 + d));
  // capuz em ESCUDO: largura do pano em cada linha, de cima para baixo (largo nas 3 primeiras, fecha rápido)
  const CAPUZ_L = [28, 28, 28, 26, 24, 20, 16, 10, 6, 2];'''),
('''    const yb = 38 - (13 - Math.abs(x)) / 1.625;                    // borda de baixo do capuz (triângulo)
    if (Math.abs(x) < 13 && y < yb - 0.3 && y > yb - 1.8 && y > 26) return tom("marinho", 4);   // sombra do capuz no painel''',
 '''    let fim = -1;                                                  // última linha do capuz que cobre esta coluna
    for (let r = 0; r < CAPUZ_L.length; r++) if (Math.abs(x) < CAPUZ_L[r] / 2) fim = r;
    const yb = 38 - (fim + 1);                                     // borda de baixo do capuz nesta coluna
    if (fim >= 0 && y < yb && y > yb - 2 && y > 26) return tom("marinho", 4);   // 2 px de sombra do capuz no painel'''),
('''    const ax = Math.abs(x);
    if (ax > 6 && ax < 12 && y > 27 && y < 33) {                   // símbolo 6 × 6 de cada lado, fora da lapela
      const t = E.tomoe(Math.floor(ax - 6), Math.floor(33 - y));
      if (t) return t;
    }''',
 '''    const ax = Math.abs(x);
    if (ax > 7 && ax < 12 && y > 28 && y < 33) {                   // símbolo 5 × 5 de cada lado, fora da lapela
      const t = E.tomoe(Math.floor(ax - 7), Math.floor(33 - y));
      if (t) return t;
    }'''),
('''    const passo = w / 2 / h, hw = w / 2 - j * passo, m = Math.abs(i + 0.5 - w / 2);   // meia largura: 13 → 1,6
    if (m > hw) return null;
    if (m > hw - passo || j === h - 1) return tom("marinho", 0);   // borda de baixo clara (sem linha riscada por dentro)
    return tom("marinho", 1);''',
 '''    // v26: escudo liso, SEM borda clara (era o traço fino que desenhava a "aba de envelope")
    return Math.abs(i + 0.5 - w / 2) < CAPUZ_L[j] / 2 ? tom("marinho", 1) : null;'''),
('''  C("capuz", [-13, 38, 10], [26, 4, 3], capuz, { nome: "capuz" });
  C("capuz", [-13, 30, 13], [26, 8, 0], ponta, { nome: "capuz_ponta" });   // a ponta para 4 px acima da corda''',
 '''  // v26: 1 px mais largo que o painel de cada lado (cobre os ombros, como na ficha)
  C("capuz", [-14, 38, 10], [28, 4, 3], capuz, { nome: "capuz" });
  C("capuz", [-14, 28, 13], [28, 10, 0], ponta, { nome: "capuz_ponta" });   // a ponta para 2 px acima da corda'''),
# rolo da gola mais claro dos lados (no jogo lia um bloco quase preto atrás da cabeça)
('''    return sv("marinho", 1.4 + 1.2 * (j + 0.5) / h, i, j);
  };
  const lapela''',
 '''    return sv("marinho", 0.8 + 1.0 * (j + 0.5) / h, i, j);         // v26: mais claro
  };
  const lapela'''),
# pregas da saia mais longas (da corda até a onda)
('''      if (y > 17 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // v25: prega do tecido (1 tom abaixo)''',
 '''      if (y > 16 && y < 21 && Math.floor(ax) === 8) return tom("laranja", 3);   // prega do tecido, da corda até a onda'''),
])

troca('parte_mangas.js', [
('''    const v = 1.2 + 1.0 * (j + 0.5) / h;                           // termina em tom 2 liso (sem pontilhado junto da boca)
    // v25: 2 dobras curtas por face, em diagonal do ombro para a boca, só 1 tom abaixo do laranja do lugar
    if ((j >= 2 && j <= 5 && i === Math.floor(w * 0.3 + j * 0.4)) || (j >= 6 && j <= 9 && i === Math.floor(w * 0.62 + j * 0.25)))
      return tom("laranja", Math.min(4, PC.dth(v, i, j) + 1));
    return sv("laranja", v, i, j);''',
 '''    // v26: laranja em 2 faixas lisas (claro no ombro) e UMA dobra longa por face, em diagonal do ombro até 2 px
    // acima da espuma: 1 px escuro com 1 px claro ao lado (par claro/escuro lê relevo; traço curto lia "arranhão")
    const base = (j + 0.5) / h < 0.3 ? 1 : 2;
    const fx = Math.floor(w * 0.4 + j * 0.3);
    if (j >= 2 && j <= 9) {
      if (i === fx) return tom("laranja", base + 1);
      if (i === fx + 1) return tom("laranja", Math.max(0, base - 1));
    }
    return tom("laranja", base);'''),
])
print('ok')
