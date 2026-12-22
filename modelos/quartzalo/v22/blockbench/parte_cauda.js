// Quartzaló #013 v22 (rodada b) — CAUDA refeita do zero: 5 FOICES largas de galo, cada uma uma corrente de planos
// retos (borda geométrica limpa; o arco pintado da a5 dava serrilhado de 1 px e lia palha). 3 creme e 2 ferrugem; o
// creme no tom 1–2 (no tom 0 o lado escurecido pelo motor ×0,6 lia cinza). Cada foice no seu osso.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  G("cauda", "corpo", [0, 16, 6]);
  const rad = Math.PI / 180;
  // b2: cada foice é uma CORRENTE de 3–4 planos retos (sobe, faz o arco, cai), longa como na ficha; leque fechado
  // (giro Y pequeno) para de costas não ler peru. [x, giro Y, [[ângulo acima da horizontal, comp.]...], rampa, largura]
  // c (crítico b3: "leque de peru"): foices FINAS de 2 u afinando para 1 na ponta, com vão entre elas; a de cima sobe
  // até a nuca (y ≈ 28,5) e cai até y ≈ 9 em z ≈ +21; creme claro × ferrugem forte alternando
  const FOICES = [
    [0, 0, [[75, 10], [35, 5], [-20, 5], [-60, 7], [-85, 12]], "mcre2", 4],
    [1, 18, [[60, 8], [20, 5], [-30, 5], [-70, 10]], "mfer2", 3], [-1, -18, [[60, 8], [20, 5], [-30, 5], [-70, 10]], "mfer2", 3],
    [2, 26, [[40, 7], [0, 5], [-45, 5], [-75, 8]], "mcre2", 3], [-2, -26, [[40, 7], [0, 5], [-45, 5], [-75, 8]], "mcre2", 3],
  ];
  FOICES.forEach(([x, ry, segs, cor, w], n) => {
    const o = `cauda_${n}`;
    G(o, "cauda", [x, 16, 6], R(0, ry, 0));
    const cl = cor === "mcre2" ? 0.4 : 1;   // c3: creme no tom claro (o lado escurece ×0,6)
    let y0 = 16, z0 = 6, tot = 0;
    const N = segs.reduce((a, [, L]) => a + L, 0);
    segs.forEach(([ang, L], m) => {
      const ult = m === segs.length - 1, Lc = L + (m ? 1 : 0), zs = z0 - (m ? 1 : 0), t0 = tot, yb = y0;
      C(o, [x, yb - w / 2, zs], [0, w, Lc], (f, xx, y, z) => {
        const k = Math.floor(z - zs), j = Math.floor(yb + w / 2 - y), resta = Lc - k;
        if (m === 0 && k < 2) return ["mroxo", 2, "liso"];   // a raiz sai das costas
        if (ult && resta <= 5 && j < w - Math.max(1, Math.ceil((w * resta) / 6))) return null;   // a ponta afina até 1 u
        if (j === 0) return [cor, cl - 0.6, "liso"];
        return [cor, cl + (j === w - 1 ? 0.8 : 0) + ((t0 + k) / N) * 0.8, "liso"];
      }, { nome: `${o}_${m}`, rot: R(-ang, 0, 0), pivo: [x, yb, zs + (m ? 1 : 0)] });
      y0 += L * Math.sin(ang * rad); z0 += L * Math.cos(ang * rad); tot += L;
    });
  });
  return "cauda ok";
};
