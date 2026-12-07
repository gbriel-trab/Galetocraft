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
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  // e23 (crítico 7: a cauda pequena e escura, 0,20 da altura contra 0,42 da ficha): 3 caixas 11 × 8 × 4, 9 × 13 × 3 e
  // 5 × 17 × 2 com a raiz em y 1,5, larga em cima e em ponta embaixo; pivô na beira de trás de baixo (não afunda no chão)
  G("cauda", "corpo", [0, 1.5, 9]);
  const dentro = (x, y) => (Math.abs(x) < 5.5 && y > 8.5 && y < 16.5) || (Math.abs(x) < 4.5 && y > 3.5 && y < 16.5) || (Math.abs(x) < 2.5 && y > 1.5 && y < 18.5);
  const beira = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  let zz = 0, zmax = 0;
  const z0 = () => zz > zmax - 1;
  const pa = (f, x, y, z) => { zz = z;
    // e22b (de costas os topos claros das 3 caixas liam degraus de tábua): topos, fundos e lados no tom do CONTORNO —
    // a pá lê 1 oval claro com a beira escura grossa (a ficha)
    // e23 (crítico 7: quadriculado do lado = "tapete de vime"; topo escuro = "tábua escura"): caramelo liso com 1 px
    // de contorno #7a4a2a; a face de cima com 3 riscos diagonais #9a6238 a cada 3 px
    if (f === "up" || f === "down") return L("ccaudaT", 2);
    // e23c (régua: salto de luz 24 > 23 — #7a4a2a ao lado de #e0a46a): contorno #9a6238
    if (f === "east" || f === "west") return L("ccaudaT", z0(f, x, y) || y > 18 || y < 2 ? 3 : 1.4 + (Math.floor(y) % 4 === 0 ? 0.6 : 0));
    // e23c (régua: salto de luz 65 na pá — só 2 cores, #e0a46a ↔ #9a6238): anel de 1 px no tom do meio antes do
    // contorno, riscos com 1 px de meio-tom e a base com traço de matéria em 2 tons vizinhos
    const perto = (x, y) => !dentro(x + 2, y) || !dentro(x - 2, y) || !dentro(x, y + 2) || !dentro(x, y - 2);
    const tr = V.traco(Math.floor(x + 6), Math.floor(y));
    if (f === "north") return L("ccaudaT", beira(x, y) ? 3 : 2 - tr);   // por baixo
    if (beira(x, y)) return L("ccaudaT", 3);
    if (f === "south") {
      if (perto(x, y)) return L("ccaudaT", 2);
      // e23b: SÓ 3 riscos (riscos na face toda liam cesto de vime)
      const v = y + Math.abs(x) * 0.9, n = Math.floor(v / 3), w = v - n * 3;
      if (n >= 3 && n <= 5 && Math.abs(x) < 4 && y > 4) { if (w < 1) return L("ccaudaT", 3); if (w < 2) return L("ccaudaT", 2); }
      return L("ccaudaT", tr ? 0 : 1);
    }
    return L("ccaudaT", 2);
  };
  // e19 (crítico 6: tábua erguida que some no 3/4): tombada 55° no osso do corpo (o corpo inclina −10°: 45° no mundo),
  // raiz em (y 2,5, z 6) no mundo; a ponta larga ~9 u atrás, em y ≈ 12
  const o = { rot: R(45, 0, 0), pivo: [0, 1.5, 9] };
  // e18 (crítico 5): a pá em LENTE — a caixa do meio 9 × 10 × 4 (z 6,5..10,5), as outras 11 × 6 × 3 e 5 × 13 × 3
  // (z 7..10): de perfil passa de vareta de 1,4 px a rabo de castor de 2,7 px
  const caixa = (de, tam, nome, extra) => { const zm = de[2] + tam[2];
    C("cauda", de, tam, (f, x, y, z) => { zmax = zm; return pa(f, x, y, z); }, { nome, ...extra, ...o }); };
  // e20: de perfil em LENTE (grossa no meio, fina nas pontas); e22 (de costas os degraus das 3 caixas liam escada/caixote):
  // as 3 caixas com a face de CIMA (sul) no mesmo plano z 9 — de costas e de cima a pá é 1 oval liso; a lente fica
  // embaixo, virada para o corpo
  caixa([-5.5, 8.5, 5], [11, 8, 4], "cauda_pa_a", {});
  caixa([-4.5, 3.5, 6], [9, 13, 3], "cauda_pa_b", { inflate: 0.025 });
  caixa([-2.5, 1.5, 7], [5, 17, 2], "cauda_pa_c", { inflate: 0.05 });
  return "cauda ok";
};
