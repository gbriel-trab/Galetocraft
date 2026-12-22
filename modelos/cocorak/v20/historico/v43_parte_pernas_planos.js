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
    // v33 — dono liberou geometria; ficha de frente: COXAS GRANDES e felpudas à mostra embaixo da barriga (o colosso
    // "senta" nelas, como o Tyranitar) — 14 × 10 × 18 (y 10–20; o corpo agora termina em y 15: ~5 u de coxa + a franja)
    const dc = [X(s, 7, 21)[0], 10, -12], tc = [14, 10, 22];   // v33 b: 22 de fundo (o perfil embaixo ficava 31% estreito)
    C(`coxa_${l}`, dc, tc, K.penas("kouro", dc, tc, { y0: 6, y1: 40, base: 1.3, amp: 2.0, passo: 5, largura: 6 })   /* v34: o dourado do corpo (era mais escura) */, { nome: `coxa_${l}` });
    // franja de pontas embaixo da coxa (frente, trás, fora e dentro): penas felpudas caindo sobre a canela
    C(`coxa_${l}`, [X(s, 6.5, 21.5)[0], 8.5, -12.1], [15, 4, 0], K.franja("kcreme", 15, 4, 2, 4)   /* v37: franja creme clara contra a canela escura */, { nome: `coxa_${l}_franja_f` });
    C(`coxa_${l}`, [X(s, 6.5, 21.5)[0], 8.5, 10.1], [15, 4, 0], K.franja("kcreme", 15, 4, 2, 4), { nome: `coxa_${l}_franja_t` });
    C(`coxa_${l}`, [21.1 * s, 10.5, -12], [0, 2, 22], K.franja("kouro", 22, 2, 1, 5)   /* v34 — revisor: franja de fora 4 → 2 (quadril largo de frente) */, { nome: `coxa_${l}_franja_l` });
    C(`coxa_${l}`, [6.9 * s, 8.5, -12], [0, 4, 22], K.franja("kouro", 22, 4, 3, 5), { nome: `coxa_${l}_franja_i` });
    G(`canela_${l}`, `coxa_${l}`, [cx, 11, 0]);   // v30: canela 8° para fora (revisor) arqueava as pernas e os pés passavam da largura da ficha (frente 0,794 → 0,787) — desfeito
    C(`canela_${l}`, [cx - 4.5, 2.5, -4.5], [9, 10, 9], K.escamas("kmarrom", [cx - 4.5, 2.5, -4.5], [9, 10, 9], { aneis: 2, base: 2.6 })   /* v37: canela mais escura */, { nome: `canela_${l}` });   // v27: 3 anéis escuros de 1 px
    G(`pe_${l}`, `canela_${l}`, [cx, K.PIV.pe[1], cz]);
    C(`pe_${l}`, [cx - 7, 0, -7], [14, 2.5, 10], K.escamas("kmarrom", [cx - 7, 0, -7], [14, 2.5, 10]), { nome: `pe_${l}` });   // v27 — revisor: no jogo o pé era uma mancha pequena; 12 → 14
    [-42, 0, 42].forEach((yaw, k) => {   // dedos em leque (os pés da ficha abrem)
      const d = `dedo_${l}_${k}`;
      G(d, `pe_${l}`, [cx, 1, -6], [0, yaw * s, 0]);
      // v43 (teste do dono: enxugar como o Cobblemon) — dedo + garra num PLANO só (o Tyranitar faz os dedos em planos):
      // 12 u de comprimento (z −18 → −6), dedo marrom em placas, garra amarela afilando para a ponta embaixo
      const dp = [cx, 0, -18];
      C(d, dp, [0, 3, 12], (f, i, j, w, h) => {
        const z = dp[2] + (w - 1 - i) + 0.5, y = h - j - 0.5;
        if (z >= -13) {
          if (y > 2.2) return null;
          return tom("kmarrom", y > 1.6 ? 1 : (Math.floor(z) % 2 ? 2 : 3));
        }
        const topo = 0.6 + 2.2 * (z + 18) / 5;
        if (y > topo) return null;
        if (z > -15.5) return tom("kmarrom", 2);
        return y < 0.6 ? tom("kamarelo", 3) : tom("kamarelo", z < -17 ? 0 : 1);
      }, { nome: d });
    });
    C(`pe_${l}`, [cx, 0, 2], [0, 2, 4], (f, i, j, w, h) => { const z = 2 + (w - 1 - i) + 0.5, y = h - j - 0.5; if (y > 2 - (z - 2) * 0.35) return null; return z > 4.5 ? tom("kamarelo", 1) : tom("kmarrom", 2); }, { nome: `dedo_${l}_tras` });   // v43: dedo de trás em plano
  }
  return Cube.all.length;
};
"ok";
