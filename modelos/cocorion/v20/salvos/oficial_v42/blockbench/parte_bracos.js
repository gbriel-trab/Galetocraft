// Cocórion #005 — BRAÇOS (parte 4/6). v30 — volta ao esboço: 8 peças por braço (a v29 tinha 14). Ficha + quadros
// "Garras" e "Penas-lâmina": ombro VERDE com o símbolo branco em espiral, tufo branco, antebraço verde, mão de palma
// larga com 3 dedos de unha marfim curva, 2 PENAS-LÂMINA marfim de borda verde saindo do punho (num plano só).
// Geometria aberta (braço em T ao longo de x; o idle baixa o braço). Ossos: braco ▸ antebraco ▸ mao ▸ laminas.
window.PARTE_bracos = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorion", null, [0, 0, 0]);
  G("corpo", "cocorion", K.PIV.corpo);
  const [bx, by, bz] = K.PIV.braco, ex = K.PIV.antebraco[0], wx = K.PIV.mao[0];
  const SIMB = ["#####", "#...#", "#.#.#", "#.#..", "#.###", "....."];
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`braco_${l}`, "corpo", [s * bx, by, bz]);
    const ombro = (f, i, j, w, h) => {
      if (f === "up") {
        const r = Math.floor(j * 6 / h), c = Math.floor((s > 0 ? i : w - 1 - i) * 5 / w);
        if (SIMB[r] && SIMB[r][c] === "#") return tom("cbranco", 1);
      }
      if (K.RECEITA) return K.receita("rverde", { base: 0.4, amp: 1.8 })(f, i, j, w, h);
      return tom("cverde", f === "up" ? 0 : f === "down" ? 3 : f === "south" ? 2 : 1);
    };
    C(`braco_${l}`, [X(s, 6.2, 11.4)[0], 30.2, -3], [5.2, 5.6, 6], ombro, { nome: `braco_${l}_ombro` });
    C(`braco_${l}`, [X(s, 11.4, 14.2)[0], 30.6, -2.6], [2.8, 4.8, 5.2], K.liso("cbranco", 0), { nome: `braco_${l}_tufo` });
    G(`antebraco_${l}`, `braco_${l}`, [s * ex, by, bz]);
    C(`antebraco_${l}`, [X(s, 14, 21)[0], 30.9, -2.3], [7, 4.2, 4.6], K.liso("cverde", 1.5), { nome: `antebraco_${l}` });
    G(`mao_${l}`, `antebraco_${l}`, [s * wx, by, bz]);
    C(`mao_${l}`, [X(s, 21, 24.4)[0], 30.8, -2.6], [3.4, 4.4, 5.2], K.liso("cverde", 1), { nome: `mao_${l}_palma` });
    // 3 dedos: verde com o último 1,6 u de unha marfim rosado
    const dedo = (de, comp) => (f, i, j, w, h) => {
      let x;
      if (f === "north") x = de[0] + i + 0.5; else if (f === "south" || f === "up" || f === "down") x = de[0] + (w - 1 - i) + 0.5;
      else x = f === "east" ? de[0] : de[0] + comp;
      const u = s > 0 ? x - de[0] : de[0] + comp - x;
      if (u > comp - 1.6) return tom("cunha", f === "up" ? 0 : 1);
      return K.RECEITA ? K.receita("rverde", { base: 0.8, amp: 1.4 })(f, i, j, w, h) : tom("cverde", f === "up" ? 1 : 2);
    };
    [[-1.7, 0], [0, 0.4], [1.7, 0]].forEach(([dz, dx], k) => {
      const de = [X(s, 24.4, 28.6 + dx)[0], 31.6, dz - 0.8];
      C(`mao_${l}`, de, [4.2 + dx, 1.6, 1.6], dedo(de, 4.2 + dx), { nome: `mao_${l}_dedo_${k}` });
    });
    // PENAS-LÂMINA: as 2 num plano só (crescentes que saem do punho e curvam para fora, afinando até a ponta)
    const lamina = (de, comp, fora, larg, y0) => (x, y) => {
      const t = (Math.abs(x) - (wx - 1)) / comp, v = y - y0;
      if (t < 0 || t > 1) return null;
      const vc = fora * Math.pow(t, 1.6), meia = larg / 2 * (t < 0.25 ? 0.5 + 2 * t : Math.pow((1 - t) / 0.75, 0.85));
      const d = v - vc;
      if (Math.abs(d) > meia) return null;
      if (window.COCORION_V38 === true) {   // v38 (revisão, Estudo 7 "faixas ao longo da pena" + verde da ficha #224c29):
        if (d > meia - 0.9) return tom("cverde", 3);                       // beira verde escura (era o tom 1)
        if (d > meia - 1.8 && t < 0.6) return tom("cverde", 1);            // 2ª faixa verde, só da raiz até o meio
        if (d < 0.9 - meia) return tom("clam", 3);                         // beira de baixo 2 tons mais escura
      } else if (d > meia - 0.9) return tom("cverde", 1);
      return tom("clam", Math.abs(d) < meia * 0.35 ? 2 : 1);
    };
    const L1 = lamina(null, 22.5, 12.5, 7.5, by - 0.5), L2 = lamina(null, 18.5, 8, 6, by + 0.5);
    G(`laminas_${l}`, `mao_${l}`, [s * (wx - 1), by, bz]);
    const de = [X(s, wx - 1, wx + 22)[0], by - 4.5, -0.1];
    C(`laminas_${l}`, de, [23, 20, 0], (f, i, j, w, h) => {
      const x = de[0] + i + 0.5, y = de[1] + h - j - 0.5;
      return L1(x, y) || L2(x, y);
    }, { nome: `laminas_${l}_plano` });
  }
  return Cube.all.length;
};
"ok";
