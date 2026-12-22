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
// e25 (crítico 9 = 5,0, "tábua de passar nas costas"; conferido na grade da ficha de perfil: a pá nasce BAIXA no
// traseiro e a ponta longe fica MAIS ALTA, oval a ~45°; de costas 0,5 da largura e 0,6 da altura do corpo; e24
// pendurada = erro meu): a pá SOBE 45° do traseiro, raiz y 1,5 z 6,5 (1 u dentro da bola), 13 u até a ponta
// (y ≈ 10,7, z ≈ 15,7). 3 caixas em cruz 5 × 13, 9 × 10, 11 × 6 (a larga a ~62 % do comprimento: oval largo em cima,
// ponta embaixo) com a grossura em LENTE (2 · 3 · 4: a mais curta é a mais grossa) — de perfil lê oval e não a barra
// 13 × 4 do "taco" (crítico 8); o Bibarel do Cobblemon usa plano 13 × 19, mas a ficha mostra o oval também de perfil.
// Face de trás (olha para trás e para baixo: o motor a escurece) em rampa mais clara, espinha de peixe da ficha de
// costas; face de cima (olha para cima e para a frente) com o mesmo desenho; lados #b87a42 + luz #cc9058 + 1 px #4a2a16.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 1.5, 6.5], R(45, 0, 0));
  // e25c (as 3 caixas largas em degrau liam CESTO/gaveta de costas): a FACE da pá é 1 PLANO oval recortado 11 × 13 (o
  // Bibarel do Cobblemon faz a pá em plano), com a ponta de baixo na raiz e o alto largo e redondo; por trás dele um
  // MIOLO de 3 caixas estreitas em lente (3 × 13 × 2, 5 × 10 × 3, 7 × 6 × 4) que de perfil dá o fuso com as escamas.
  // No osso (antes do giro) a pá sobe em +y de 1,5 (raiz) a 14,5 (ponta); a face de trás é +z.
  const MEIA = [1, 2, 3, 3, 4, 4, 5, 5, 5, 5, 5, 4, 3];   // meia largura (em colunas a partir do meio) por fileira, raiz → ponta
  const dentro = (x, y) => { const j = Math.floor(y - 1.5), m = MEIA[j]; return m !== undefined && Math.abs(x) <= m + 0.01; };   // x = centro do pixel (−5..5)
  const borda = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  const espinha = (rp, x, y, base) => {
    if (!dentro(x, y)) return null;
    const ax = Math.abs(x), tr = V.traco(Math.floor(x + 6), Math.floor(y));
    if (borda(x, y)) return L(rp, 3);
    if (ax < 0.5 && y > 3 && y < 13.5) return L(rp, 2.6);
    const v = y - 5 - ax * 0.9, n = Math.floor(v / 3.5), w = v - n * 3.5;
    if (n >= 0 && n <= 1 && ax > 0.5 && ax < 4.5 && w < 1) return L(rp, 2);
    return L(rp, base + (y > 10 ? -0.4 : y < 5 ? 0.5 : 0) + tr * 0.4);
  };
  C("cauda", [-5.5, 1.5, 8.55], [11, 13, 0], (f, x, y) => espinha("ccaudaB", x, y, f === "south" ? 1 : 0.6), { nome: "cauda_pa" });
  // miolo: lados com a trama de escamas em losango (a ficha de perfil), 1 px escuro na beira de trás
  const miolo = (zs, zn) => (f, x, y, z) => {
    if (f === "south" || f === "north") return L("ccaudaB", f === "north" ? 1 : 2);
    if (f === "up" || f === "down") return L("ccaudaB", 3);
    if (z > zs - 1) return L("ccaudaB", 3);
    const a = Math.floor(z + y), b = Math.floor(z - y + 40);
    if (a % 3 === 0 || b % 3 === 0) return L("ccaudaB", 2);
    return L("ccaudaB", 1 + (z < zn + 1 ? -0.6 : 0));
  };
  C("cauda", [-1.5, 1.5, 5.5], [3, 13, 2], miolo(7.5, 5.5), { nome: "cauda_miolo_c" });
  C("cauda", [-2.5, 3.5, 5], [5, 10, 3], miolo(8, 5), { nome: "cauda_miolo_b", inflate: 0.025 });
  C("cauda", [-3.5, 6.5, 4.5], [7, 6, 4], miolo(8.5, 4.5), { nome: "cauda_miolo_a", inflate: 0.05 });
  return "cauda ok";
};
