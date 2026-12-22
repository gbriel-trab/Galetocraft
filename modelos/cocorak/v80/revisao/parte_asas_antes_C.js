// Cocórak v80 — ASAS (23/11). Contorno de frente da ficha (asa + corpo): |x| 18–20 no ombro (y 33–37), 24–24,6 no meio
// (y 20–30), 20–22 embaixo (y 14–20): uma bola, não um retângulo. A asa é UM osso com 3 blocos empilhados como o corpo
// (Estudo 12: degraus pequenos + pintura = redondo): ombro estreito, meio largo, baixo afinando, cada um também mais
// raso nas pontas de cima e de baixo. Pintura = ficha projetada. Em T na geometria (pivô no ombro |x| 14, y 37): no
// T o comprimento corre em x (vira altura) e a espessura em y acima do pivô (vira largura para fora); o idle fecha ±90°.
window.PARTE_asas = () => {
  const { G, C, tom } = PC, K = window.K;
  // [nome, início ao longo da asa, comprimento, espessura (largura de frente a partir de |x| 14), z0, fundo]
  const SEG = [["ombro", 0, 6, 6, -8, 20], ["", 6, 11, 10, -10, 24], ["baixo", 17, 6, 7, -8, 20]];
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    G(`asa_${l}`, "corpo", [s * 14, 37, 0]);
    for (const [nome, ini, L, T, z0, D] of SEG)
      K.CP(`asa_${l}`, [s > 0 ? 14 + ini : -(14 + ini + L), 37, z0], [L, T, D], {}, { nome: nome ? `asa_${l}_${nome}` : `asa_${l}` });
    // penas da beira de TRÁS (ficha: a asa termina atrás em pontas que varrem para trás e para baixo): plano no meio da
    // espessura, saindo 3–5 u da beira de trás; em T fica deitado em y 41,5
    C(`asa_${l}`, [s > 0 ? 14 : -37, 41.5, 12], [23, 0, 5], (f, i, j, w, h) => {
      const ii = s > 0 ? i : w - 1 - i, P = 4.6, k = (((ii + 0.5 - j * 0.6) % P) + P) % P, m = Math.abs(k - P / 2) / (P / 2);
      return j + 0.5 > 5 * (1 - m) + 0.3 ? null : tom("kouro", j >= 3 ? 1 : 2);   // 23/11: mesmos tons do corpo (o amarelo-claro lia linha)
    }, { nome: `asa_${l}_tras` });
    // pontas das penas embaixo (de lado varrem para trás)
    C(`asa_${l}`, [s > 0 ? 37 : -41, 40.5, -8], [4, 0, 20], (f, i, j, w, h) => {
      const ii = s > 0 ? i : w - 1 - i, P = 5, k = (((j + 0.5 - ii * 0.8) % P) + P) % P, m = Math.abs(k - P / 2) / (P / 2);
      return ii + 0.5 > 4 * (1 - m) ? null : tom("kouro", ii >= 2 ? 1 : 2);
    }, { nome: `asa_${l}_ponta` });
  }
  return Cube.all.length;
};
"ok";
