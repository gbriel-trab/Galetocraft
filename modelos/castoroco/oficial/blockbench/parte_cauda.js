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
  const L = (r, t) => [r, Math.max(0, Math.min(4, Math.round(t))), "liso"];
  // e26 (crítico 10 = 5,0: de costas a pá ia só de y 1 a 6,5 e bege — "cestinho de vime"; de perfil "espiga" com a
  // trama cruzada nos lados; a ficha de costas, amostrada a 1 u: oval de y 1 a 13 com 11 de largura, #a66b39): plano oval
  // 11 × 15, raiz y 1 z 6,5, a 50° do chão (osso 40°), ponta em y ≈ 12,5, z ≈ 16 — de costas 11 × 11,5; miolo esticado
  // 3 × 15 × 2, 5 × 12 × 3, 7 × 7 × 4 com os lados LISOS (#b07444, 1 risca #8e5530 a cada 3 px, sem trama cruzada)
  // e27 (pá isolada de costas e de perfil: o miolo_a com inflate 0,05 encostava na face da pá em z 8,55 e cobria a
  // espinha (z-fighting); de costas, nível, a ponta ficava em y 11,2 e a ficha amostrada a 1 u vai a y 13, com a
  // maior largura em y 5,5–8,5 e a ponta de baixo no chão): osso 40° → 30° (pá a 60° do chão, a mesma inclinação do
  // eixo da pá na ficha de perfil, (z 7, y 2) → (z 12,5, y 12,5)), plano em z 8,7, tons inteiros (régua: 51 cores),
  // lados do miolo LISOS (as riscas a cada 3 px ainda liam espiga de perfil)
  // e28 (crítico 11: de perfil "tábua"; ficha: pá de 16 a 52,5° do chão): osso 37,5°, pá 16 de comprimento
  G("cauda", "corpo", [0, 1, 7.5], R(37.5, 0, 0));   // v3l: +1 u (o corpo vai a z 9,5)
  const MEIA = [1, 2, 3, 3, 4, 4, 5, 5, 5, 5, 5, 5, 4, 4, 3, 2];   // meia largura por fileira, raiz → ponta (16)
  const dentro = (x, y) => { const j = Math.floor(y - 1), m = MEIA[j]; return m !== undefined && Math.abs(x) <= m + 0.01; };
  const borda = (x, y) => !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
  const espinha = (x, y, lado) => {
    if (!dentro(x, y)) return null;
    const ax = Math.abs(x), tr = V.traco(Math.floor(x + 6), Math.floor(y));
    // e29 (crítico 12: o xadrez lia ESPIGA; o capuz escuro no alto, PINHA): face #ae723d, 1 nervura e 2 pares de veios
    // só 1 tom abaixo (#8e5a30), contorno #46261e só na fileira de fora
    if (borda(x, y)) return L("cpa", 4);
    if (ax < 0.5 && y > 3 && y < 16) return L("cpa", 3);
    const v = y - 6 - ax * 0.9, n = Math.floor(v / 4), w = v - n * 4;
    if (n >= 0 && n <= 1 && ax > 0.5 && ax < 4.5 && w < 1) return L("cpa", 3);
    return L("cpa", 2 + (y > 12 ? -0.5 : 0) + tr * 0.4);
  };
  C("cauda", [-5.5, 1, 9.7], [11, 16, 0], (f, x, y) => espinha(x, y, f === "south" ? 0 : 0.8), { nome: "cauda_pa" });
  // e28 (crítico 11): miolo 3 × 16 × 2, 5 × 13 × 3, 7 × 8 × 4; lados #7e4824 com borda #46261e
  const miolo = (y0, h, zs, zn) => (f, x, y, z) => {
    if (f === "south" || f === "north") return L("cpa", 2 + [0, -1, 1][((Math.floor(x + 20) * 2 + Math.floor(y)) % 3 + 3) % 3]);
    // o render escurece o lado a ×0,6 (amostrado na e28: #7e4824 saía #4c2b16, tora preta): textura #c88a50 / borda
    // #7a4a26 → no render ≈ #78532f / #492c17, o #7e4824 / #46261e pedidos
    // e29 (crítico 12): o alto e as pontas do miolo no tom da face (sem o capuz escuro); lados #e8a060 (no render ×0,6
    // saem no valor da face)
    if (f === "up" || f === "down") return L("cpa", 2);
    return L("cpa", 0);
  };
  // v3l: só a espinha (os 3 miolos em escada empilhavam); a pá é o plano
  // v3p (a espinha de 2 u lia RISCO/vareta de perfil; a ficha de perfil mostra a pá grossa): miolo 5 × 15 × 4 inteiro
  // atrás da pá (de costas fica escondido dentro do oval; de perfil é uma pá de 4 u, lados lisos com beira escura)
  C("cauda", [-2.5, 2, 5.6], [5, 15, 4], (f, x, y, z) => {
    const j = Math.floor(y - 2), k = Math.floor(z - 5.6);
    if (f === "east" || f === "west") return L("cpa", j === 0 || j === 14 || k === 0 || k === 3 ? 2 : 0);
    if (f === "north") return L("cpa", 2 + [0, -1, 1][((Math.floor(x + 20) * 2 + j) % 3 + 3) % 3]);
    return L("cpa", 2);
  }, { nome: "cauda_miolo_c" });
  return "cauda ok";
};
