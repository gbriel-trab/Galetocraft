// Cocórvolt #006 v20 — PERNAS e PÉS (coxa → canela → pé, pivô em cada junta; ossos filhos do corpo).
// Ficha: canela amarelo-alaranjada de ~3 u, visível de y 9 a 2, em |x| 4,5–7,5 (frente) e z −3…0 (perfil); a coxa fica
// escondida na saia (só existe para a dobra da briga). Pé grande: 3 dedos abertos para a frente + o de trás, garra
// marrom-escura curva no último pixel de cada dedo; do dedo de trás à ponta ~12 u.
window.PARTE_pernas = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [1, -1]) {
    const l = s > 0 ? "e" : "d", X = (v) => s * v, ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    G(`coxa_${l}`, "corpo", [X(5.5), 14, -1.5]);
    G(`canela_${l}`, `coxa_${l}`, [X(6), 9.5, -1.5]);
    G(`pe_${l}`, `canela_${l}`, [X(6), 2, -1.5]);
    C(`coxa_${l}`, [ladoX(3.5, 4), 9, -3.5], [4, 6, 4], (f) => V.face("vroxo", 2.6)(f), { nome: `coxa_${l}` });
    // canela com anéis de escama: 1 tx a cada 3, 1 tom abaixo. No amarelo-ALARANJADO da ficha (vlado, matiz 38°): o ouro
    // de lado lia mostarda (#8d671c). Tons inteiros: o PC.tom arredonda (crítico 03/12, 5ª passada).
    // Rodada das pernas (04/12): 4 × 8 × 4 (antes 3: a ficha FRENTE mede ~20 px da folha = 3,9 u, quase o vão entre as
    // pernas); na frente os anéis em ARCO (sobem 1 tx a cada 2 para os lados, as escamas da ficha), e 1 tx mais escuro
    // nas 2 quinas de lado da frente (volume)
    C(`canela_${l}`, [ladoX(4, 4), 2, -3.5], [4, 8, 4], (f, x, y) => {
      if (f === "up" || f === "down") return ["vlado", 2];
      if (f === "north") {
        const d = Math.abs(Math.abs(x) - 6);
        if (d > 1.5) return ["vlado", 2];
        return ["vlado", Math.floor(y - 0.5 * Math.floor(d)) % 3 === 0 ? 2 : 1];
      }
      // régua nova (crítico, 04/12: a perna lia "meia listrada"): os anéis de escama só na FRENTE, como na ficha; os
      // lados e as costas lisos no tom 1, com o grão (V.GRAO)
      return ["vlado", 1];
    }, { nome: `canela_${l}` });
    // pé (rodada das pernas, 04/12): a ficha FRENTE abre o pé em ~11 u de garra a garra e as garras são GRANDES (marrom,
    // ~2 u, curvando para o chão); antes 6 u de largura e 1 u de ponta quase preta. Massa 4 × 2 × 4; dedo do meio 2 × 2 × 6
    // reto; o de fora 2 × 2 × 6 aberto 55° e o de dentro 2 × 2 × 5 aberto 30° (de frente o pé vai de |x| ~2,5 a ~12, e
    // entre os pés fica o vão da ficha; com 40° de fora o pé lia estreito, revisao/p1_*); o de trás 2 × 2 × 3. A garra: os 2 u da ponta no
    // marrom da ficha (vgarra), o alto mais claro (brilho), a face da ponta com a linha de baixo escura (curva para o chão)
    const LADO = (f) => f === "east" || f === "west";
    const AMA = (f) => (LADO(f) ? ["vlado", 1] : ["vouro", f === "up" ? 1 : 2]);
    // Crítico p2: a garra em cubo marrom cheio de 2 × 2 × 2, ponta reta, lia TAMANCO; na ficha é um gancho que afina e cai.
    // Só pintura nos 2 u da ponta: de LADO o marrom em diagonal (em cima os 2 tx no brilho; embaixo só o tx da ponta, o
    // de trás amarelo); na face da PONTA, em cima o brilho, embaixo o escuro; em CIMA o tx da ponta marrom e o de trás no
    // brilho (o começo da unha) — só o dedo do meio, a garra maior, com os 2 u no marrom
    const garra = (zp, sinal, grande = false) => (f, x, y, z) => {
      if (f === "down") return ["vouro", 3];
      const d = sinal < 0 ? z - zp : zp - z;                      // distância da ponta: 0–1 o tx da ponta, 1–2 o de trás
      const pontaF = sinal < 0 ? f === "north" : f === "south";
      // q1 (crítico q0: o cubo marrom de 2 × 2 × 2 na ponta lia TAMANCO): o dedo amarelo até a ponta e a garra é o
      // último pixel escuro embaixo, com a ponta no chão (partes.md §8): de frente a fileira de baixo; de lado o tx da
      // ponta (claro em cima, escuro embaixo) e, no dedo do meio, a garra maior, 1 tx a mais embaixo
      if (f === "up") return AMA(f);
      if (pontaF) return ["vgarra", y < 1 ? 3 : 1];                    // q4 (crítico q3): a unha de 2 tons na ponta
      if (!LADO(f) || d >= 1) return AMA(f);                            // (o tx a mais do dedo do meio lia salto)
      if (y < 1) return ["vgarra", d < 1 ? 3 : 2];
      return d < 1 ? ["vgarra", 1] : AMA(f);
    };
    C(`pe_${l}`, [ladoX(4, 4), 0, -4], [4, 2, 4], AMA, { nome: `pe_${l}_massa` });
    C(`pe_${l}`, [ladoX(5, 2), 0, -10], [2, 2, 6], garra(-10, -1, true), { nome: `pe_${l}_dedo_meio` });
    C(`pe_${l}`, [ladoX(5, 2), 0, -10], [2, 2, 6], garra(-10, -1), { nome: `pe_${l}_dedo_fora`, rot: R(0, -s * 55, 0), pivo: [X(6), 1, -4] });
    C(`pe_${l}`, [ladoX(5, 2), 0, -9], [2, 2, 5], garra(-9, -1), { nome: `pe_${l}_dedo_dentro`, rot: R(0, s * 30, 0), pivo: [X(6), 1, -4] });
    // rodada do 9 (crítico: a unha de 2 tons lia "unha pintada curta"; na ficha as garras são GRANDES, curvas, escuras,
    // ~40 % do dedo, com a ponta no chão; partes.md §8 "garra em plano"): 1 plano a prumo no eixo de cada dedo da
    // frente, 4 (z) × 3 (y), 2 u à frente da ponta e 2 u por cima dela — um gancho de 2 tx que nasce em cima do dedo
    // (marrom claro) e cai para a frente até o chão (escuro). De frente o plano some de quina: lá fica a unha pintada
    // n9 (crítico n9d): o gancho de 4 × 3 nascia ACIMA do dedo e fazia arco ("gancho de cabide", "graveto"). Agora
    // 3 (z) × 2 (y), nada acima do topo do dedo (y 2): nasce na ponta, a fileira de cima sai 2 tx para a frente (marrom
    // claro) e a de baixo desce até o chão 1 tx atrás (escuro) — um 7, a unha caindo; a 3ª coluna fica dentro do dedo
    // (crítico n9e: o tx escuro da 3ª coluna pingava 1 px abaixo do dedo visto de quina — só a coluna do meio)
    const GARRA = ["LL.", ".D."];                                   // linha 0 = y 1–2, linha 1 = y 0–1; coluna 0 = a da frente
    const garraPlano = (zp) => (f, x, y, z) => {
      const ch = (GARRA[1 - Math.floor(y)] || "")[Math.floor(z - (zp - 2))];
      return ch === "L" ? ["vgarra", 1] : ch === "D" ? ["vgarra", 2] : null;
    };
    for (const [nm, zp, rot] of [["meio", -10, null], ["fora", -10, R(0, -s * 55, 0)], ["dentro", -9, R(0, s * 30, 0)]])
      C(`pe_${l}`, [X(6), 0, zp - 2], [0, 2, 3], garraPlano(zp), Object.assign({ nome: `pe_${l}_garra_${nm}` },
        rot ? { rot, pivo: [X(6), 1, -4] } : {}));
    C(`pe_${l}`, [ladoX(5, 2), 0, 0], [2, 2, 3], garra(3, 1), { nome: `pe_${l}_dedo_tras` });
  }
  return "pernas ok";
};
