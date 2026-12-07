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
  G("cauda", "corpo", [0, 2.5, 6]);
  const dentro = (x, y) => (Math.abs(x) < 5.5 && y > 6.5 && y < 12.5) || (Math.abs(x) < 4.5 && y > 3.5 && y < 13.5) || (Math.abs(x) < 2.5 && y > 1.5 && y < 14.5);
  const beira = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  let zz = 0, zmax = 0;
  const z0 = () => zz > zmax - 1;
  const pa = (f, x, y, z) => { zz = z;
    // e22b (de costas os topos claros das 3 caixas liam degraus de tábua): topos, fundos e lados no tom do CONTORNO —
    // a pá lê 1 oval claro com a beira escura grossa (a ficha)
    if (f === "up" || f === "down") return L("ccauda", 3.6);
    // e18 (crítico 5: de perfil 2 u de pá = tábua/vareta): os LADOS com quadriculado caramelo #c08450 e 1 px #8a4630
    // na beira de trás
    if (f === "east" || f === "west") return L("ccauda", z0(f, x, y) ? 4 : (Math.floor(y) + Math.floor(zz)) % 2 ? 2.8 : 3.4);
    if (f === "north") return L("ccauda", beira(x, y) ? 2.6 : 2);   // por baixo: liso (sem contorno duro)
    if (beira(x, y)) return L("ccauda", 4);
    if (f === "south") {
      const ax = Math.abs(x);
      if (ax < 0.5 && y > 2.5 && y < 13.5) return L("ccauda", 3);   // nervura
      for (const y0 of [5.5, 9]) if (ax > 0.5 && ax < 4.5 && Math.abs(y - (y0 + ax * 0.75)) < 0.5) return L("ccauda", 3);
      return L("ccauda", x < -1.5 && y > 9.5 ? 0.4 : 1);   // e17c: base #c08450 (o render escurece a pá tombada a ×0,65: com #b07444 de costas ficava mais escura que o corpo; a ficha é mais CLARA)
    }
    return L("ccauda", 2);
  };
  // e19 (crítico 6: tábua erguida que some no 3/4): tombada 55° no osso do corpo (o corpo inclina −10°: 45° no mundo),
  // raiz em (y 2,5, z 6) no mundo; a ponta larga ~9 u atrás, em y ≈ 12
  const o = { rot: R(45, 0, 0), pivo: [0, 2.5, 6] };
  // e18 (crítico 5): a pá em LENTE — a caixa do meio 9 × 10 × 4 (z 6,5..10,5), as outras 11 × 6 × 3 e 5 × 13 × 3
  // (z 7..10): de perfil passa de vareta de 1,4 px a rabo de castor de 2,7 px
  const caixa = (de, tam, nome, extra) => { const zm = de[2] + tam[2];
    C("cauda", de, tam, (f, x, y, z) => { zmax = zm; return pa(f, x, y, z); }, { nome, ...extra, ...o }); };
  // e20: de perfil em LENTE (grossa no meio, fina nas pontas); e22 (de costas os degraus das 3 caixas liam escada/caixote):
  // as 3 caixas com a face de CIMA (sul) no mesmo plano z 9 — de costas e de cima a pá é 1 oval liso; a lente fica
  // embaixo, virada para o corpo
  caixa([-5.5, 7.5, 5], [11, 6, 4], "cauda_pa_a", {});
  caixa([-4.5, 4.5, 6], [9, 10, 3], "cauda_pa_b", { inflate: 0.025 });
  caixa([-2.5, 2.5, 7], [5, 13, 2], "cauda_pa_c", { inflate: 0.05 });
  return "cauda ok";
};
