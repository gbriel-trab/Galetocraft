// Vagaló #009 v20 — ABDÔMEN LUMINOSO: o rabo de vaga-lume, em 2 segmentos que saem de baixo dos élitros, atrás
// (ficha PERFIL: z +4,2…+10,4, y 3–6,8, 2 gomos; COSTAS: ±3,4, y 2,2–6, 2 gomos lado a lado). Gomos pintados de luz
// (V.lobo) e PC.LUZ (glowmask): brilha no escuro.
window.PARTE_abdomen = function () {
  const { G } = PC, { C } = V;
  G("abdomen", "corpo", [0, 5, 4]);
  // e3: 1 bloco 7 × 4 × 7 com os gomos pintados (eram 2 blocos; o tronco ficaria com 10 sólidos)
  // m3 (o Vagaló voa e o abdômen fica pendurado à mostra: o bloco lia tijolo): 2 caixas em cruz, a larga e baixa
  // (7 × 3 × 7) e a estreita e alta (5 × 5 × 5), mesmo centro: de frente, de lado e de costas o contorno fica redondo
  // (octógono) e as divisas dos gomos se alinham
  for (const [de, tam, nome] of [[[-3.5, 3, 4], [7, 3, 7], "abdomen"], [[-2.5, 2, 5], [5, 5, 5], "abdomen_miolo"]])
    C("abdomen", de, tam, V.lobo(de, tam), { nome });
  return "abdomen ok";
};
