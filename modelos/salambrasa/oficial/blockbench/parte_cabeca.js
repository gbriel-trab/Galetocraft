// Salambrasa #012 v20 — CABEÇA de galo: 1 caixa 6 × 5 × 6 (y 14–19) vinho; olhos amarelos BRAVOS (sobrancelha escura
// em V descendo para o bico, a pupila embaixo-dentro, dobra a quina); BICO amarelo grande em gancho (2 peças, a maxila
// abre no grito); BARBELA vermelha em 2 lóbulos; CRISTA carmim em VÍRGULA (capuz rente + lâmina de perfil pintada).
// Ficha: cabeça ±3; olhos y 15–17 nas quinas; bico ±1, y 14,5–16,5, 2 u à frente; barbela ±2 em y 10,5–13,5; crista
// mais alta que a cabeça (de y 19 a ~24,5), ±1 de frente.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "pescoco", [0, 14, -6.5], R(35, 0, 0));      // e8: nivela a cabeça (o pescoço inclinou 25°)
  G("maxila", "cabeca", [0, 13.5, -10]);
  G("barbela", "cabeca", [0, 12.5, -10.5]);
  G("crista", "cabeca", [0, 19, -6]);
  G("palpebra_d", "cabeca", [-2, 17, -10]);
  G("palpebra_e", "cabeca", [2, 17, -10]);

  // ROSTO (frente, x −3…3, y 19 → 14): M vinho, K sobrancelha, Y amarelo, y amarelo na sombra, P pupila
  const ROSTO = V.mapa([
    "MMMMMM",   // e14 (crítico e13: sobrancelha e pupila em cantos opostos liam cruz): o escuro JUNTO na coluna de
    "YKMMKY",   // dentro (sobrancelha vinho-escura em cima, pupila embaixo), o amarelo na de fora; vinho entre os olhos
    "YPMMPY",
    "MMMMMM",
    "MMMMMM",
  ], -3, 19);
  // e4→e5 (crítico: de frente o olho lia neutro): a sobrancelha cobre o olho por cima e desce para o meio (V).
  // e7→e8 (crítico: olho + bico + olho na mesma fileira liam viseira; o olho ocupava 33 % da cabeça, na ficha 19 %): o
  // texel de dentro em cima vira sobrancelha (o V chega à pupila), ficam 2 amarelos + a pupila; o bico desceu 1 u
  const COR = { K: ["smarrom", 4, "liso"], Y: ["solho", 0.8, "liso"], y: ["solho", 1, "liso"], P: ["solho", 4, "liso"] };
  const vinho = (a, y, base) => ["smarrom", Math.max(0, Math.min(4, base + (19 - y) * 0.2 + V.traco(a + 4, 19 - y) * 0.6)), "liso"];
  // LADO (k = z + 10, da frente para trás): o olho dobra a quina com a sobrancelha descendo para o bico
  const LADO = V.mapa([
    "MMMMMM",
    "KMMMMM",   // e12 (crítico e11: os 2 olhos se juntavam numa viseira no 3/4): 1 texel amarelo na quina
    "YMMMMM",
    "MMMMMM",
    "MMMMMM",
  ], -10, 19);
  C("cabeca", [-3, 14, -10], [6, 5, 6], (f, x, y, z) => {
    if (f === "north") { const c = ROSTO(x, y) || "M"; return c === "M" ? vinho(x, y, 1 + Math.abs(x) * 0.15) : COR[c]; }
    if (f === "east" || f === "west") { const c = LADO(z, y) || "M"; return c === "M" ? vinho(z, y, 1.2 + (z + 10) * 0.2) : COR[c]; }
    if (f === "up") return ["smarrom", V.mix(0.6 + (z + 10) * 0.2, x * 2, z * 2), "liso"];
    if (f === "down") return z < -8 ? ["sverm", 3.4, "liso"] : ["smarrom", 2.8, "liso"];
    return vinho(x, y, 2);
  }, { nome: "cabeca" });
  for (const [s, l] of [[-1, "d"], [1, "e"]])
    C(`palpebra_${l}`, [s < 0 ? -2.9 : 0.9, 15, -9.9], [2, 2, 2], () => ["smarrom", 1.4, "liso"], { nome: `palpebra_${l}`, inflate: 0.05 });

  // BICO em gancho (ficha: amarelo, grande, a ponta para baixo). e4→e5 (crítico: o 2 × 2 × 2 lia dado): 2 × 2 × 3 girado
  // 30° com a ponta para baixo; o alto claro e a fileira de baixo da frente escura (o gancho) + maxila (abre no grito)
  C("cabeca", [-1, 13.5, -13], [2, 2, 3], (f, x, y, z) => {
    // e9→e10 (crítico: lia cubo de queijo): topo #ffd04a, a frente e o fundo #c98a1a, linha de boca escura no lado
    if (f === "up") return ["sbico", 1, "liso"];
    if (f === "down" || f === "north") return ["sbico", 2.4, "liso"];
    if (f === "south") return ["sbico", 3, "liso"];
    return ["sbico", y < 14.5 ? (z > -12 ? 4 : 3) : 1.6, "liso"];
  }, { nome: "bico", rot: R(-15, 0, 0), pivo: [0, 15.5, -10] });   // e11 (crítico e10): gancho de 15°
  C("maxila", [-1, 12.5, -11], [2, 1, 1], (f) => (f === "up" ? ["sverm", 3.4, "liso"] : ["sbico", f === "down" ? 3 : f === "north" ? 2 : 2.4, "liso"]), { nome: "maxila" });

  // BARBELA: 2 lóbulos 2 × 3 × 2 embaixo do bico; a fenda do meio e o fundo escuros
  for (const s of [-1, 1])
    // e4→e5 (crítico: os 2 lóbulos colados liam 1 bloco): 1 u de vão no meio (x ±0,5), a fenda do pescoço escura atrás,
    // o texel de baixo de fora de cada lóbulo 1 tom mais escuro (arredonda) e a face de dentro escura
    C("barbela", [s < 0 ? -2.5 : 0.5, 9.5, -11], [2, 3, 2], (f, x, y) => {
      const fora = Math.abs(x) > 1.5, j = Math.floor(12.5 - y);
      if (f === "up") return ["sbarb", 1.4, "liso"];
      if (f === "down") return ["sbarb", 3.4, "liso"];
      if (f === "north" || f === "south") return ["sbarb", (fora ? 0.6 : 1.6) + j * 0.5 + (fora && j === 2 ? 1 : 0) + (f === "south" ? 1 : 0), "liso"];
      const dentro = (f === "east") === (s > 0);
      return ["sbarb", (dentro ? 2.6 : 1.4) + j * 0.5, "liso"];
    }, { nome: `barbela_${s < 0 ? "d" : "e"}` });

  // CRISTA: e4→e5 (crítico: as 3 caixas liam chaminé de tijolo cor de ferrugem; lição crista-integrada-a-cabeca: capuz
  // rente + lâmina larga de perfil): CAPUZ 3 × 2 × 6 rente na cabeça + 1 LÂMINA em plano de perfil 10 × 6 pintada com a
  // vírgula da ficha (a haste sobe de trás, o alto avança e a ponta cai em gancho na frente, o vão embaixo), girada 20°
  // para a esquerda do bicho (de frente o gancho abre para um lado, como na ficha). Carmim da barbela (sbarb), luz em cima
  // e5→e6 (prancha e5: a vírgula de 2 px de traço lia arame / ponto de interrogação; na ficha a crista é uma MASSA gorda
  // com a vírgula só no alto, e é vírgula também de frente): 2 lâminas cruzadas na base, a de perfil (o gancho cai na
  // frente) e a de frente (o gancho cai para a esquerda do bicho), traço de 3–5 px, sobre um capuz rente de 1 u
  // e7→e8 (crítico: de frente galho de 2 px, de perfil escada em Z de 10 u, mais longa que a cabeça): LÂMINA GORDA cheia,
  // sem entalhe nem listra: de perfil 8 de comprido (z −10…−2), base de 4 na metade de trás da cabeça, corpo de 4 → 3
  // subindo, curva para a frente nas 2 fileiras de cima e gancho de 2 descendo sobre a testa; de frente haste de 3 no
  // centro, curva para a direita de quem olha e gancho de 2
  // e9→e10 (crítico: os 2 sólidos empilhados liam torre/caixote; a identidade da cabeça vai em PLANO): capuz rente
  // 3 × 2 × 4 + lâmina de perfil 9 × 7 (o gancho de 3 cai sobre a testa) + lâmina de frente 8 × 7 (raiz de 3 que sobe
  // e enrola para a direita de quem olha); contorno de 1 texel no tom 4, luz em cima
  // e10 (prancha: com o miolo vazado as lâminas liam aro de arame): vírgula CHEIA, só o entalhe embaixo do gancho
  const PERFIL = [
    "..XXXXX..",
    ".XXXXXXX.",
    "XXXXXXXXX",
    "XXXXXXXXX",
    "XX..XXXX.",
    "....XXXX.",
    "....XXXXX",
  ];
  const FRENTE = [   // e13 (crítico e12: de frente lia totem): vírgula fina, base de 3, gancho para o lado
    ".XXX.",
    "XX.XX",
    "X..XX",
    "...XX",
    "..XXX",
    "..XX.",
    ".XXX.",
  ];
  const tom = (y) => Math.max(0.6, Math.min(3, 0.8 + (25.5 - y) * 0.35));
  const lamina = (M, a0) => {
    const m = V.mapa(M, a0, 26), dentro = (a, y) => m(a, y) === "X";
    return (a, y) => {
      if (!dentro(a, y)) return null;
      const beira = !dentro(a + 1, y) || !dentro(a - 1, y) || !dentro(a, y + 1) || !dentro(a, y - 1);
      return ["sbarb", beira ? Math.max(3, tom(y) + 1.2) : tom(y), "liso"];
    };
  };
  const lp = lamina(PERFIL, -10.5), lf = lamina(FRENTE, -2.5);
  C("crista", [0, 19, -10.5], [0, 7, 9], (f, x, y, z) => lp(z, y), { nome: "crista_perfil" });
  C("crista", [-2.5, 19, -6], [5, 7, 0], (f, x, y) => lf(x, y), { nome: "crista_frente" });
  C("crista", [-1.5, 19, -7.5], [3, 2, 4], (f, x, y, z) => {
    if (f === "up") return ["sbarb", 1 + V.traco(z * 2, x * 2) * 0.5, "liso"];
    if (f === "down") return ["sbarb", 3.4, "liso"];
    return ["sbarb", f === "south" ? 3 : 2.2, "liso"];
  }, { nome: "crista_capuz" });
  return "cabeca ok";
};
