// Vagaló #009 v20 — ASAS MEMBRANOSAS (lei 5: modeladas ABERTAS, em T, como a ficha EM RINHA): 2 lâminas por lado,
// âmbar translúcidas com nervuras, saindo de baixo dos élitros (ombro |x| 3, y 10). No parado o idle as dobra para trás,
// debaixo dos élitros (a ponta aparece atrás, como no detalhe ÉLITROS da ficha).
// Ficha EM RINHA: lâmina da frente ~13 × 4,5 u, a de trás ~11 × 4; ponta arredondada; beira âmbar mais escura.
window.PARTE_asas = function () {
  const { G } = PC, { C } = V;
  // c1 (crítico: "tábua de ripas", retângulo de listras paralelas): ponta OVAL em alfa (largura 2 → 3 → 4 … 4 → 3 → 2),
  // a beira da frente reta é a nervura (#d9a441), 3 nervuras OBLÍQUAS saindo dela para trás e para fora, o contorno
  // de trás #c9953c, a membrana creme-âmbar mais escura na raiz. u: distância do ombro; v: da beira da frente
  const lamina = (z0, comp) => (f, x, y, z) => {
    const u = Math.floor(Math.abs(x) - 3), v = Math.floor(z - z0);
    if (u < 0 || u >= comp) return null;
    const W = u === 0 || u === comp - 1 ? 2 : u === 1 || u === comp - 2 ? 3 : 4;
    if (v < 0 || v >= W) return null;
    // m3 (o Vagaló agora voa e as asas ficam abertas no parado; a prancha lia "esteira de palha": contorno escuro e 3
    // nervuras em grade): membrana clara (tons 0–1, a raiz 1 tom abaixo), só a beira da frente é nervura escura; 2
    // nervuras oblíquas no tom 2 e a beira de trás no tom 2 (a asa de inseto lê fina e clara)
    // m3b (crítico: o bege riscado lia papelão): âmbar; a beira da frente e as 2 nervuras escuras (tom 3,4)
    if (v === 0) return ["vasa", 3.4, "liso"];
    if (v === W - 1 || u === comp - 1) return ["vasa", 2.4, "liso"];
    for (const k of [1, 2]) if (u === Math.round(comp * k / 3) - 1 + v) return ["vasa", 3.4, "liso"];
    return ["vasa", u < 2 ? 1.8 : u < 5 ? 1.2 : 0.6, "liso"];
  };
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`asa_${l}`, "corpo", [s * 3, 10, 0]);
    C(`asa_${l}`, [s < 0 ? -16 : 3, 10, -1], [13, 0, 4], lamina(-1, 13), { nome: `asa_${l}_frente` });
    C(`asa_${l}`, [s < 0 ? -14 : 3, 9.5, 2.5], [11, 0, 4], lamina(2.5, 11), { nome: `asa_${l}_tras` });
  }
  return "asas ok";
};
