// Cocórak v70 — PERNAS. Ficha: canelas marrons GROSSAS e escamosas (anéis), a "calça" de penas douradas por cima
// (a franja do corpo), pés largos com 3 dedos para a frente + dedo de trás e GARRAS amarelo-alaranjadas grandes e
// curvas. Coxa dentro do corpo; pés largos e baixos (Estudo 11); dedos a ±18°.
window.PARTE_pernas = () => {
  const { G, C, tom } = PC, K = window.K;
  const PE_FORA = window.PE_FORA ?? 12;
  // garra: amarela em cima, laranja embaixo e na ponta (curva pintada), raiz 1 tom mais escura
  const garra = (f, i, j, w, h) => {
    if (f === "up") return tom("kamarelo", 0);
    if (f === "down") return tom("kamarelo", 3);
    if (f === "north") return tom("kamarelo", 2);
    return tom("kamarelo", j >= h - 1 ? 2.6 : 1);
  };
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const cx = 12 * s;   // ficha de frente: pernas afastadas (centros em ±12,6)
    G(`coxa_${l}`, "cocorak", [cx, 16, 0]);
    C(`coxa_${l}`, [cx - 5, 9, -6], [10, 8, 12], K.penas("kouro", [cx - 5, 9, -6], [10, 8, 12], { y0: 8, y1: 38, base: 2.2, amp: 0.8 }), { nome: `coxa_${l}` });
    G(`canela_${l}`, `coxa_${l}`, [cx, 10, 0]);
    const dk = [cx - 3.5, 2, -3.5], tk = [7, 9, 7];   // canela grossa da ficha (7)
    C(`canela_${l}`, dk, tk, K.escamas("kmarrom", dk, tk, { base: 1.0 }), { nome: `canela_${l}` });
    // dono (23/11): "deixe os pés dele bem levemente virados para fora como na imagem 2d" (ficha de frente: os dedos do
    // meio apontam ~12° para fora): o osso do pé gira 12° em y no repouso (a caminhada soma o balanço em x por cima)
    G(`pe_${l}`, `canela_${l}`, [cx, 2, 0], [0, -PE_FORA * s, 0]);   // sinal medido: −s abre para fora
    // v80 (dono: "ainda estão estranhos os pés"): pé de ave do Cobblemon (Braviary, Combusken) — tornozelo pequeno +
    // 3 dedos SEPARADOS em leque (±26°, com vão entre eles) feitos de 2 elos: o dedo escamoso e a GARRA, que dobra
    // 15° para o chão; dedo de trás curto. Antes os dedos grossos encostados liam "sandália" / "prancha".
    const dp = [cx - 3.5, 0, -4], tp = [7, 4, 6];   // tornozelo: os dedos saem do alto dele e descem até o chão
    C(`pe_${l}`, dp, tp, K.escamas("kmarrom", dp, tp, { base: 1.0 }), { nome: `pe_${l}` });
    C(`pe_${l}`, [cx - 1, 0, 2], [2, 2, 3], K.escamas("kmarrom", [cx - 1, 0, 2], [2, 2, 3], { base: 1.0 }), { nome: `dedo_${l}_tras` });
    C(`pe_${l}`, [cx - 0.75, 0, 5], [1.5, 1.5, 2], garra, { nome: `dedo_${l}_tras_garra` });
    // garra: amarela, mais escura na ponta e embaixo; a ponta afina (1 px) e desce (gancho)
    const garraPonta = (f, i, j, w, h) => {
      const fz = f === "east" ? i : f === "west" ? w - 1 - i : (f === "up" || f === "down") ? h - 1 - j : -1;   // 0 = ponta
      if ((f === "east" || f === "west") && j === 0 && fz === 0) return null;
      if ((f === "up" || f === "down") && fz === 0 && (i === 0 || i === w - 1)) return null;
      if (f === "north") return tom("kamarelo", 3);
      return tom("kamarelo", fz === 0 ? 3 : f === "up" ? 0 : f === "down" ? 3 : 1.5);
    };
    // dedo ARQUEADO (ficha de perfil: o dedo sai alto do tornozelo e desce até a garra tocar o chão): inclina 15° para
    // baixo e abre em leque ±30°; a garra continua a linha do dedo e a ponta encosta no chão
    [-30, 0, 30].forEach((yaw, k) => {
      const d = `dedo_${l}_${k}`;
      G(d, `pe_${l}`, [cx, 3, -3.5], [15, yaw * s, 0]);
      // ficha: dedo GROSSO e comprido (3 × 3 × 6), garra grande (2,5 × 2,5 × 4)
      C(d, [cx - 1.5, 1.5, -9.5], [3, 3, 6], K.escamas("kmarrom", [cx - 1.5, 1.5, -9.5], [3, 3, 6], { base: 1.0 }), { nome: d });
      G(`${d}_g`, d, [cx, 3, -9.5]);
      C(`${d}_g`, [cx - 1.25, 2.75, -13.5], [2.5, 2, 4], garraPonta, { nome: `${d}_garra` });
    });
  }
  return Cube.all.length;
};
"ok";
