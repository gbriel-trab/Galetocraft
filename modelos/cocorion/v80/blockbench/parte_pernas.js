// Cocórion #005 v80 — PERNAS E PÉS (27/11, método do Cocórak v80 / skill galeto-perfeito). Geometria RETA (a perna
// desce na vertical); a abertura da ficha (pés mais abertos que o quadril) e o pé virado para fora vêm do idle.
// Medido na grade da ficha (altura 60):
// - COXA: pompom branco de penas (|x| 1,5–8,5, y 16,5–24; de perfil z −3,5 a 6), a beira de baixo em pontas — é a
//   metade de baixo da "saia" (o quadril do tronco para em y 21);
// - CANELA amarela fina (2,5 u) do calcanhar (y 16,5) ao pé (y 4), inclinada para fora (pé em |x| ~7);
// - PÉ: 3 dedos para a frente (pontas em z −9 de perfil) e 1 para trás, separados e arqueados, GARRAS escuras grandes
//   tocando o chão (lição do Cocórak: pé de ave do Cobblemon, nunca prancha).
window.PARTE_pernas = () => {
  const { G, C, tom } = PC, K = window.K;
  const BR = 0.6;
  // coxa: branco com o volume do CORPO (é a saia); a beira de baixo em pontas de pena (lilás entre as pontas)
  const coxaPinta = (vista, X, Y, Z, f) => {
    if (f === "down") return ["cbranco", BR + 1.4];
    if (Y < 17.5) {
      const a = f === "east" || f === "west" ? Z + 20 : Math.abs(X) + 0.5;
      const u = ((a % 2.5) + 2.5) % 2.5;
      if (u < 1) return ["cbranco", BR + 1.4];
    }
    return ["cbranco", BR];
  };
  // (pintura estudada, 27/11: degradê PRÓPRIO da coxa, do alto claro à beira de penas, leve — com o do tronco inteiro lia calção cinza)
  const coxa = { volume: { ...K.OVO_CORPO, gy: [24, 15, 0.6] }, pinta: coxaPinta };
  const amarelo = (b) => (f, i, j, w, h) => tom("camarelo", f === "up" ? b - 1 : f === "down" ? b + 1.5 : f === "south" ? b + 1 : f === "north" ? b : b + 0.5);
  const garra = (f, i, j, w, h) => tom("cescuro", f === "up" ? 1 : j >= h - 1 ? 3 : 2);
  // PINTURA NO ESTILO ESTUDADO (27/11): canela, junta, pé e dedos com o VOLUME da própria peça na pose (ovo automático),
  // degradê e passagem em traços — antes 1 amarelo chapado por face
  const amV = (base) => ({ volume: "auto", ovoEsc: 1.6, gy: [17, 0, 1], localPinta: () => ["camarelo", base] });
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", X = (a, b) => (s > 0 ? [a, b - a] : [-b, b - a]);
    // (animações, 27/11: a coxa pendia do "corpo" — o balanço e a inclinação do tronco levavam os pés junto e tiravam
    // do chão; agora pende da raiz, e o quadril gira por cima dela com o pivô em y 24, quase no alto da coxa)
    G(`coxa_${l}`, "cocorion", [s * 5, 22, 0.5]);
    // COXA: pompom (bloco + cruz arredondando as quinas)
    { const [x0, w] = X(1.5, 8.5); K.CP(`coxa_${l}`, [x0, 16.5, -3.5], [w, 7, 8], coxa, { nome: `coxa_${l}` }); }
    { const [x0, w] = X(2.5, 7.5); K.CP(`coxa_${l}`, [x0, 16, -4.5], [w, 7.5, 10], coxa, { nome: `coxa_cruz_${l}` }); }
    // CANELA: do calcanhar (y 17, dentro da coxa) ao tornozelo (y 3,5)
    G(`canela_${l}`, `coxa_${l}`, [s * 5, 17, 0.5]);
    { const [x0, w] = X(3.75, 6.25); K.CP(`canela_${l}`, [x0, 3.5, -0.75], [w, 14, 2.5], amV(1), { nome: `canela_${l}` }); }
    // (detalhes, 27/11: a canela saía da coxa como um PALITO reto) → a ficha tem a junta grossa logo abaixo das penas
    // da coxa (o "joelho" de trás da ave): bloco 4 × 3 × 4 em y 13,5–16,5, metade escondido na coxa
    { const [x0, w] = X(3, 7); K.CP(`canela_${l}`, [x0, 13.5, -1.5], [w, 3, 4], amV(1), { nome: `junta_${l}` }); }
    // PÉ: base + 3 dedos para a frente abertos em leque + 1 para trás; garras escuras na ponta, curvadas para o chão
    G(`pe_${l}`, `canela_${l}`, [s * 5, 3.5, 0.5]);
    { const [x0, w] = X(3.5, 6.5); K.CP(`pe_${l}`, [x0, 1.2, -1.5], [w, 2.8, 3.5], amV(1), { nome: `pe_${l}` }); }
    // (detalhes, 27/11: dedos de 1,2 u liam PALITOS e as garras, cubos escuros girados para CIMA (o giro do PC é o
    // contrário do Blockbench em x), liam TAMPINHAS pretas) → dedos 1,6 × 1,8 como a ficha (dedo grosso, quase a canela);
    // garra comprida e baixa que desce para o CHÃO na frente do dedo, com a face de cima mais clara (o brilho roxo da
    // ficha) e a ponta mais escura
    const garraPe = (f, i, j, w, h) => f === "up" ? tom("cescuro", 0.6) : f === "down" ? tom("cescuro", 4)
      : tom("cescuro", f === "north" ? 3 : 2);
    [[-22, 0], [0, 1], [22, 2]].forEach(([ang, n]) => {
      const nome = `dedo_${l}_${n + 1}`, px = s * 5;
      G(nome, `pe_${l}`, [px, 1.4, -1], [0, ang, 0]);   // o leque dos dedos abre no osso do dedo
      // (conferência: com a garra nova o pé ficava 0,2 acima do chão no idle → dedo e garra 0,2 mais baixos)
      K.CP(nome, [px - 0.8, 0.2, -6.2], [1.6, 1.8, 5.4], amV(0.8), { nome });
      C(nome, [px - 0.6, 0.5, -8.6], [1.2, 1.4, 2.6], garraPe, { nome: `unha_${l}_${n + 1}`, rot: [K.GARRA_PE ?? 18, 0, 0], pivo: [px, 1.2, -6.2] });
    });
    G(`dedo_${l}_tras`, `pe_${l}`, [s * 5, 1.4, 1.5]);
    K.CP(`dedo_${l}_tras`, [s * 5 - 0.8, 0.4, 1.5], [1.6, 1.4, 3], amV(1), { nome: `dedo_${l}_tras` });
    C(`dedo_${l}_tras`, [s * 5 - 0.6, 0.4, 4.2], [1.2, 1.2, 1.8], garraPe, { nome: `unha_${l}_tras`, rot: [-(K.GARRA_PE ?? 18), 0, 0], pivo: [s * 5, 1.0, 4.3] });
  }
  return Cube.all.length;
};
"ok";
