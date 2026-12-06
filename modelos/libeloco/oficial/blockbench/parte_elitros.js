// Libelocó #016 v20 — ASAS DA FRENTE (as 2 maiores; nos ossos élitro_* do molde, que já batem nas animações):
// lâmina horizontal 14 × 5 de membrana azul-água transparente com as nervuras, varrida 15° para a frente e erguida 20°.
window.PARTE_elitros = function () {
  const { G } = PC, { C, R } = V;
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`elitro_${l}`, "corpo", [s * 2.5, 17.5, -1.5], R(-40, s * 12.5, s * 10));   // e4 (crítico e3: de frente e de perfil a folha horizontal lia palito): a membrana vira 40° para a frente   // e3 (crítico e2): o par da frente sobe 10°
    C(`elitro_${l}`, [s < 0 ? -18.5 : 2.5, 17.5, -4.5], [16, 0, 7], V.membrana(s, 16, 7, 2.5, -4.5), { nome: `asa_frente_${l}` });
  }
  return "elitros ok";
};
