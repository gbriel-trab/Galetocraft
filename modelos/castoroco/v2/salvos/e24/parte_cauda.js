// Castorocó #017 v2 — CAUDA EM PÁ (quadro de detalhe da ficha). e10 (crítico 3: de perfil "remo/pá de forno num
// cabo, solta do chão"; de costas "cesto/waffle" escuro; na ficha ela é MAIS CLARA que o corpo e encosta no chão) →
// sem cabo: a pá nasce direto no pé das costas da bola (y 1,5, z 6,5), estreita na raiz e larga em cima (folha), e
// sobe para trás 32,5° (a ficha de perfil: o eixo da pá sai de (z 7, y 2) a (z 12,5, y 12,5), ~28°; de costas ela
// fica de pé, 11 × 10). Oval = 3 caixas de 2 u em cruz (11 × 5, 9 × 8, 5 × 12). Pintura clara: base #b47a48, luz em
// cima, nervura e 3 pares de veios em V de 1 px (como a ficha de costas), beira de 1 px escura; por baixo losangos.
// e17 (crítico 4: de costas "cesto escuro" — quadriculado e base escura; a ficha é caramelo #a06838 liso com nervura
// e veios, contorno só na beira; o oval é LARGO EM CIMA e tem PONTA EMBAIXO) → 3 caixas: 11 × 6 (y 6,5–12,5),
// 9 × 10 (y 3,5–13,5), 5 × 13 (y 1,5–14,5: a ponta de baixo e a tampa redonda de cima); de costas: base #a06838 em
// ≥ 60 %, nervura + 2 pares de veios em V #7a4a2a, contorno #803828 só na beira; lados #a06838, topo #b87848;
// sem losangos por baixo.
// e24 (crítico 8: "taco subindo a 45°", de costas "gaveta com zíper"; a ficha de PERFIL: a pá sai do pé das costas e
// DESCE para trás até o chão; de COSTAS: oval da metade do corpo ao chão): a pá PENDURADA no pé das costas (raiz
// y 14, z 7,5) e tombada 35° para trás — de costas mostra a face a 82 % (14 u de altura), de perfil uma faixa que desce
// até o chão. 3 caixas em cruz com a face de TRÁS num plano só (z 11,5) e a grossura invertida (a quilha comprida 5 × 17
// é a mais grossa, 4 u; 9 × 13 com 3; 11 × 8 com 2): de perfil é uma faixa de 4 u igual, sem taco. Face de trás:
// espinha de peixe (nervura #7a4a26 no eixo + 3 pares a 45° subindo para fora) sobre #b87a42, luz #cc9058, contorno
// #4a2a16 com anel de meio-tom (salto de luz).
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 14, 7.5]);
  // no osso, antes do giro: a pá pendura de y 14 para baixo (y −3), centro em y 5,5
  const dentro = (x, y) => (Math.abs(x) < 2.5 && y > -3 && y < 14) || (Math.abs(x) < 4.5 && y > -1 && y < 12) || (Math.abs(x) < 5.5 && y > 1.5 && y < 9.5);
  const borda = (x, y, d) => !dentro(x + d, y) || !dentro(x - d, y) || !dentro(x, y + d) || !dentro(x, y - d);
  const pa = (f, x, y, z) => {
    const ax = Math.abs(x), tr = V.traco(Math.floor(x + 6), Math.floor(y + 4));
    if (f === "south") {   // a face de trás (olha para trás e para cima)
      if (borda(x, y, 1)) return L("ccaudaT", 4);
      if (borda(x, y, 2)) return L("ccaudaT", 2.6);
      if (ax < 0.5 && y > -1.5 && y < 12.5) return L("ccaudaT", 3);              // nervura no eixo
      const v = y - ax, n = Math.floor((v + 1) / 3.5), w = v + 1 - n * 3.5;     // 3 pares a 45° subindo para fora
      if (n >= 0 && n <= 2 && ax > 0.5 && ax < 4.5 && w < 1) return L("ccaudaT", 3);
      if (n >= 0 && n <= 2 && ax > 0.5 && ax < 4.5 && w < 2) return L("ccaudaT", 2);
      return L("ccaudaT", (y > 6 ? 0 : 1) + tr * 0.6);                            // luz em cima (perto do corpo)
    }
    if (f === "north") return L("ccaudaT", borda(x, y, 1) ? 3 : 2 - tr * 0.5);   // virada para o chão
    if (f === "up" || f === "down") return L("ccaudaT", 2);
    // lado (o que se vê de perfil): caramelo claro com a beira de trás 1 tom abaixo (escuro lia tábua)
    return L("ccaudaT", z > 11 ? 2.2 : 0.6 + tr * 0.6 + (y < 2 ? 0.6 : 0));
  };
  const o = { rot: R(-35, 0, 0), pivo: [0, 14, 7.5] };
  C("cauda", [-2.5, -3, 7.5], [5, 17, 4], pa, { nome: "cauda_pa_c", ...o });
  C("cauda", [-4.5, -1, 8.5], [9, 13, 3], pa, { nome: "cauda_pa_b", inflate: 0.025, ...o });
  C("cauda", [-5.5, 1.5, 9.5], [11, 8, 2], pa, { nome: "cauda_pa_a", inflate: 0.05, ...o });
  return "cauda ok";
};
