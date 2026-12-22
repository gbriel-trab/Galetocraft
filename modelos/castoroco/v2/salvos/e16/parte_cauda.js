// Castorocó #017 v2 — CAUDA EM PÁ (quadro de detalhe da ficha). e10 (crítico 3: de perfil "remo/pá de forno num
// cabo, solta do chão"; de costas "cesto/waffle" escuro; na ficha ela é MAIS CLARA que o corpo e encosta no chão) →
// sem cabo: a pá nasce direto no pé das costas da bola (y 1,5, z 6,5), estreita na raiz e larga em cima (folha), e
// sobe para trás 32,5° (a ficha de perfil: o eixo da pá sai de (z 7, y 2) a (z 12,5, y 12,5), ~28°; de costas ela
// fica de pé, 11 × 10). Oval = 3 caixas de 2 u em cruz (11 × 5, 9 × 8, 5 × 12). Pintura clara: base #b47a48, luz em
// cima, nervura e 3 pares de veios em V de 1 px (como a ficha de costas), beira de 1 px escura; por baixo losangos.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 1.5, 6.5]);
  const dentro = (x, y) => (Math.abs(x) < 5.5 && y > 6.5 && y < 11.5) || (Math.abs(x) < 4.5 && y > 4.5 && y < 12.5) || (Math.abs(x) < 2.5 && y > 1.5 && y < 13.5);
  const beira = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  const pa = (f, x, y) => {
    if (f !== "north" && f !== "south") return L("ccauda", f === "up" ? 1.4 : f === "down" ? 3 : 1.8);
    // e12 (e11 de costas ainda lia waffle: 3 V + nervura + beira em 11 px é só risco): base clara, nervura e 2 pares
    // de veios em V de 1 px, beira 1 tom acima da linha
    if (beira(x, y)) return L("ccauda", 2.6);
    if (f === "south") {
      if (Math.abs(x) < 0.5 && y > 3.5 && y < 12.5) return L("ccauda", 1.8);   // nervura
      for (let k = 0; k < 2; k++) if (Math.abs(y - (5.5 + k * 3.6 + Math.abs(x) * 0.7)) < 0.5 && Math.abs(x) < 4 && Math.abs(x) > 0.5) return L("ccauda", 1.8);
      return L("ccauda", 0.7 + (y > 9 ? -0.4 : 0) + (x < -2 && y > 7 ? -0.3 : 0) + (y < 4.5 ? 0.6 : 0));
    }
    const a = Math.round(x + y), b = Math.round(x - y), linha = ((a % 3) + 3) % 3 === 0 || ((b % 3) + 3) % 3 === 0;
    return L("ccauda", linha ? 2 : 1.2 + (y > 8 ? -0.4 : 0));
  };
  const o = { rot: R(32.5, 0, 0), pivo: [0, 1.5, 6.5] };
  C("cauda", [-5.5, 6.5, 6.5], [11, 5, 2], pa, { nome: "cauda_pa_a", ...o });
  C("cauda", [-4.5, 4.5, 6.5], [9, 8, 2], pa, { nome: "cauda_pa_b", inflate: 0.025, ...o });
  C("cauda", [-2.5, 1.5, 6.5], [5, 12, 2], pa, { nome: "cauda_pa_c", inflate: 0.05, ...o });
  return "cauda ok";
};
