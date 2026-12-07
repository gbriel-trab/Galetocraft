// Vagaló #009 v20 — ÉLITROS: a casca de besouro em 2 metades (forma dominante). Cada metade é um osso (pivô na quina
// de cima da frente, junto da divisa: na briga abrem para cima e para fora) com 2 blocos que sobem e afinam:
// base 6 × 5 × 13 (y 6–11, z −2…11) e topo 5 × 1 × 9 (y 11–12, z 0…9). A pintura do domo liso (parte_tinta.js) faz os 2
// blocos lerem uma casca redonda só, com o reflexo claro no alto de fora e a divisa escura no meio.
// Ficha: PERFIL de z −2,6 a +10,7, alto y 12 em z +3,5; COSTAS ±5,8, y 3,5–10,8 (embaixo aparece o abdômen de luz).
window.PARTE_elitros = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    // c1 (crítico: "caixote", "trapézio em degraus"): o osso desce atrás 10° (a traseira cobre o alto do abdômen) e
    // abre 8° para fora (o alto de cada metade desce para o lado: cúpula)
    G(`elitro_${l}`, "corpo", [s * 0.5, 11, -2], R(10, 0, -s * 8));
    // e2 (prancha e1: "caixa" de perfil, parede reta atrás): o alto (y 10–12) só de z −1 a +7, a base (y 6–10) até
    // z +10: o perfil sobe da frente, fica alto no meio e desce em degraus atrás (ficha PERFIL: alto em z +3,5)
    C(`elitro_${l}`, [s < 0 ? -6 : 0, 6, -2], [6, 4, 12], V.elitro(s), { nome: `elitro_${l}` });
    C(`elitro_${l}`, [s < 0 ? -5 : 0, 10, -1], [5, 2, 8], V.elitro(s), { nome: `elitro_${l}_topo` });
    // e3 (ficha COSTAS: a casca desce dos lados até y ~3,5 e emoldura o abdômen); c1 (régua: planos 23 %): a SAIA vira
    // plano 3 × 6 na beira de fora, aberta 15° (a ponta de baixo sai), com a beira de 1 px da asa dobrada
    C(`elitro_${l}`, [s * 6, 3, -1.5], [0, 3, 6], (f, x, y, z) => {
      if (y < 4) return ["vbeira", 1, "liso"];
      return ["vteal", V.mix(y < 5 ? 3.2 : 2.5, z * 2, y), "liso"];
    }, { nome: `elitro_${l}_saia`, rot: R(0, 0, s * 15), pivo: [s * 6, 6, 1.5] });
  }
  return "elitros ok";
};
