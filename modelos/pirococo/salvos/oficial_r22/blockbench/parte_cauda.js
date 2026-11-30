// Pirococó #001 v10 — CAUDA TRIPLA (esboço, 20/11/2026).
// Ficha: da faixa roxa das costas pendem 3 cones de ouro; de cada um desce um cordão de contas roxas com 3 GOTAS de
// ouro (miolo de chama vermelha), crescendo para a ponta. De costas os 3 cordões caem quase retos; de lado descem em
// RETA inclinada para trás (regra do dono desde 19/11: nada de arco que sai para trás; a r57 aprovada chegava
// quase aos pés).
// Cada cordão = cone 2 × 2 × 2 + 2 PLANOS cruzados com o desenho das contas e das gotas (o de costas e o de lado):
// gota é forma de 2D, e o plano cruzado faz ela aparecer de costas, de lado e em 3/4 sem caixas ("lanternas").
window.PARTE_cauda = () => {
  const { G, C, tom } = PC;
  const L = (r, t = 2) => (f) => tom(r, f === "up" ? t - 1 : f === "down" ? t + 1 : t);

  // desenho de um cordão (5 de largura; j = 0 em cima): contas roxas no fio (brilho e sombra alternados) e 3 gotas
  // de ouro, ponta em cima e fundo redondo, crescendo para a ponta (3 × 5, 5 × 6, 5 × 8). Cada gota tem contorno
  // cobre, luz no alto à esquerda e a CHAMA no miolo: vermelho-laranja por fora e o núcleo amarelo que brilha à noite
  // (rampa "chama" = o único brilho do modelo).
  // r6: gotas 3 × 4, 5 × 6 e 7 × 8 (o plano passou a 7 de largura): na ficha elas crescem bem até a ponta
  const GOTAS = [
    [".o.", "oho", "ofo", ".o."],
    ["..o..", ".oho.", "ohyyo", "oyryo", "orfro", ".ooo."],
    ["...o...", "..oho..", ".ohyyo.", "ohyyyyo", "oyyryyo", "oyrrryo", "oyrfryo", ".ooooo."],
  ];
  const COR = { o: ["cobre", 3], h: ["ouro", 0], y: ["ouro", 1], r: ["chama", 3], f: ["chama", 1] };
  const cordao = (comp, contas) => {
    const d = new PC.Des(7, comp);
    let j = 0;
    for (const g of GOTAS) {
      for (let k = 0; k < contas; k++) { d.set(3, j, tom("roxo", j % 2 ? 3 : 1)); j++; }
      const o = (7 - g[0].length) / 2;
      g.forEach((linha, jj) => [...linha].forEach((ch, ii) => { if (COR[ch]) d.set(o + ii, j + jj, tom(...COR[ch])); }));
      j += g.length;
    }
    return d.pintor();
  };
  // r19 (revisor: na ficha os cones são grandes e redondos): 3 × 3 × 3 em SINO — a linha de baixo só no meio (ponta),
  // brilho na quina de cima
  const cone = (f, i, j, w, h) => {
    if (f === "up") return tom("ouro", i === 1 && j === 1 ? 0 : 1);
    if (f === "down") return i === 1 && j === 1 ? tom("ouro", 3) : null;
    if (j === h - 1) return i === 1 ? tom("ouro", 3) : null;
    return tom("ouro", j === 0 ? (i === 0 ? 0 : 1) : 2);
  };

  G("pirococo", null, [0, 0, 0]);
  G("corpo", "pirococo", [0, 14, 0]);
  // [x da raiz, contas entre as gotas, giro para trás (rx), abertura (rz)]: o do meio é o mais longo (25 contra 22)
  // e os de lado ficam em ±5 (em ±3 e ±4 as gotas de 5 se encostavam de costas)
  [[-5, 1, 25, 2], [0, 2, 27, 0], [5, 1, 25, -2]].forEach(([x, contas, rx, rz], k) => {
    const comp = 18 + 3 * contas;
    const c = `cauda_${k}`;
    G(c, "corpo", [x, 26, 6], [rx, 0, rz]);
    C(c, [x - 1.5, 24.5, 4.5], [3, 3, 3], cone, { nome: `${c}_cone` });
    // o plano de costas gira 180°: a face pintada fica virada para trás (com ela para dentro as gotas liam marrons)
    C(c, [x - 3.5, 25 - comp, 6], [7, comp, 0], cordao(comp, contas), { nome: `${c}_costas`, rot: [0, 180, 0], pivo: [x, 25 - comp / 2, 6] });
    C(c, [x, 25 - comp, 2.5], [0, comp, 7], cordao(comp, contas), { nome: `${c}_lado` });
  });
  return Cube.all.length;
};
"ok";
