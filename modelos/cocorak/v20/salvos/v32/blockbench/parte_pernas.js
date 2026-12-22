// Cocórak v20 — PERNAS (parte 6/6): COXA felpuda (peça própria, como em 15/15 bípedes do Cobblemon) ▸ canela marrom
// grossa ▸ pé com 3 dedos para a frente, garras amarelas e dedo de trás.
// Ficha de frente: coxas ~43 de largura no total (y 12–16), pernas à mostra ~7 u (y 3–10), pés abertos (~38).
// Coxa em y 11–21 com a franja até y 8: a canela aparece ~6 u; garras 2,5 × 2,5 × 4 (as da ficha são grandes).
// Ossos: cocorak ▸ coxa ▸ canela ▸ pe ▸ dedo (pivô na junta de cada um).
window.PARTE_pernas = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  // garra amarela: ponta (frente) clara, raiz 1 tom abaixo, de baixo escura
  // v31 — revisor: garras mais claras, ponta dourada viva
  const garra = (f, i, j, w, h) => f === "north" || f === "up" ? tom("kamarelo", 0) : f === "down" ? tom("kamarelo", 3) : tom("kamarelo", 1 + (j > h / 2 ? 1 : 0));
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const cx = 14.5 * s, cz = -1;   // v20 e: pernas mais abertas (pés da ficha ±22)
    G(`coxa_${l}`, "cocorak", [s * K.PIV.coxa[0], K.PIV.coxa[1], K.PIV.coxa[2]], [0, -8 * s, 0]);
    C(`coxa_${l}`, [X(s, 4, 13)[0], 11, -8], [9, 10, 17]   /* v24: 2 u mais estreita (silhueta +18%; revisor e medida) */, K.penas("kouro", [X(s, 4, 13)[0], 11, -8], [9, 10, 17], { base: 2, amp: 0.8, passo: 5, largura: 6 }), { nome: `coxa_${l}` });
    // franja de pontas embaixo da coxa (frente, trás e fora). v25 — revisor e ficha: a canela marrom aparece ~7 u sob a
    // coxa (y 3–10); com a franja até y 8 só 5,5 u apareciam e o corpo "sentava" no chão: a franja sobe 2 (y 10–14)
    C(`coxa_${l}`, [X(s, 3.5, 13.5)[0], 10, -8.1], [10, 4, 0], K.franja("kouro", 10, 4, 2, 3), { nome: `coxa_${l}_franja_f` });
    C(`coxa_${l}`, [X(s, 3.5, 13.5)[0], 10, 9.1], [10, 4, 0], K.franja("kouro", 10, 4, 2, 3), { nome: `coxa_${l}_franja_t` });
    C(`coxa_${l}`, [13.1 * s, 10, -8], [0, 4, 17], K.franja("kouro", 17, 4, 2, 4), { nome: `coxa_${l}_franja_l` });
    G(`canela_${l}`, `coxa_${l}`, [cx, 11, 0]);   // v30: canela 8° para fora (revisor) arqueava as pernas e os pés passavam da largura da ficha (frente 0,794 → 0,787) — desfeito
    C(`canela_${l}`, [cx - 4.5, 2.5, -4.5], [9, 10, 9], K.escamas("kmarrom", [cx - 4.5, 2.5, -4.5], [9, 10, 9], { aneis: 2 }), { nome: `canela_${l}` });   // v27: 3 anéis escuros de 1 px
    G(`pe_${l}`, `canela_${l}`, [cx, K.PIV.pe[1], cz]);
    C(`pe_${l}`, [cx - 7, 0, -7], [14, 2.5, 10], K.escamas("kmarrom", [cx - 7, 0, -7], [14, 2.5, 10]), { nome: `pe_${l}` });   // v27 — revisor: no jogo o pé era uma mancha pequena; 12 → 14
    [-42, 0, 42].forEach((yaw, k) => {   // dedos em leque (os pés da ficha abrem)
      const d = `dedo_${l}_${k}`;
      G(d, `pe_${l}`, [cx, 1, -6], [0, yaw * s, 0]);
      C(d, [cx - 1.5, 0, -13], [3, 2, 7], K.escamas("kmarrom", [cx - 1.5, 0, -13], [3, 2, 7]), { nome: d });
      C(d, [cx - 1.75, 0, -18], [3.5, 3, 5], garra, { nome: `${d}_garra` });   // v21: garras 3 (revisor); v27: 3,5 × 3 (ficha: garras grandes douradas)
    });
    C(`pe_${l}`, [cx - 1.25, 0, 2], [2.5, 2, 3], garra, { nome: `dedo_${l}_tras` });
  }
  return Cube.all.length;
};
"ok";
