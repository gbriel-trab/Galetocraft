// Salambrasa #012 v20 — CAUDA FLEXÍVEL em S: 3 ossos em corrente (a raiz sai do quadril para trás subindo, o meio sobe
// em pé, a ponta enrola para a frente por cima e cai) e a CHAMA da ponta em 2 planos cruzados (ficha 34: a cauda termina
// numa chama laranja-amarela). O giro de repouso fica em cada peça; os ossos ficam retos, com o pivô na junta, para a
// animação ondular a corrente.
// Ficha (perfil): grossa na raiz (~4 u) e afinando (~2 u na curva); sobe atrás do quadril até ~y 17 e enrola para a
// frente; vinho em cima, vermelho por baixo (a barriga continua), 1 mancha acesa na raiz.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  // e4→e5 (crítico: a cauda subia direto do quadril e lia poste/guarda-chuva; a ficha de perfil corre RENTE para trás e
  // abre um C alto, e no 3/4 sobe em S acima da cabeça e termina numa CHAMA que vira para a frente por cima das costas):
  // raiz 5 × 4 × 8 descendo 10° para trás (até z ~14), coluna 4 × 14 × 4 em pé com o topo 7,5° para trás (até y ~17),
  // ponta 3 × 3 × 6 voltando para a frente em gancho e a chama em 1 plano de perfil (a cruz de 2 planos lia cata-vento)
  G("cauda_raiz", "corpo", [0, 5.5, 6.5]);
  G("cauda_meio", "cauda_raiz", [0, 3.5, 15]);
  G("cauda_ponta", "cauda_meio", [0, 16, 16.1]);

  // pintor: vinho dos lados, a FAIXA vermelha por fora da curva (o dorso continua) e a barriga por dentro
  const seg = (fora, dentro, mancha) => (f, x, y, z) => {
    if (mancha) { const m = mancha(f, y, z); if (m) return m; }
    if (f === dentro) return ["sverm", 1.4 + Math.abs(x) * 0.25];
    if (f === fora) return ["sverm", 1.6 + Math.abs(x) * 0.4 + V.traco(x * 2, y + z) * 0.5];
    if (f === "east" || f === "west") return ["smarrom", 0.8 + V.traco(z * 2, y) * 0.5];
    return ["smarrom", 1.8];
  };
  // e8→e9 (crítico: a janela 5 × 3 da raiz sai): 1 lente no lado da raiz e 1 em pé no lado da curva
  const manchaRaiz = (f, y, z) => (f === "east" || f === "west") ? V.lente([[8, 5.5, 0]], z, y) : null;
  const manchaCurva = (f, y, z) => (f === "east" || f === "west") ? V.lente([[4, 16, 0]], y, z) : null;
  C("cauda_raiz", [-2.5, 2.5, 6.5], [5, 4, 8], seg("up", "down", manchaRaiz), { nome: "cauda_raiz", rot: R(10, 0, 0), pivo: [0, 4.5, 6.5] });
  // e5→e6 (prancha e5: a coluna reta 4 × 14 × 4 lia cano de periscópio; a ficha 3/4 é um S): a coluna em 2, a de baixo
  // 4 × 8 × 4 abrindo 20° para trás e a de cima 3 × 9 × 3 voltando 5° para a frente (afina e curva; e7: 1 u mais
  // funda na de baixo, a junta abria um degrau na briga)
  // e7→e8 (crítico: de perfil o laço era um L alto, "cano"; na ficha é um C de ~10 × 13 u): a curva abre 35° para trás,
  // a coluna nasce no topo dela (y 8,8, z 18,7) e volta 20° para a frente, a ponta cai 30° em gancho
  C("cauda_meio", [-2, 2, 13], [4, 8, 4], seg("south", "north", manchaCurva), { nome: "cauda_curva", rot: R(35, 0, 0), pivo: [0, 3.5, 15] });
  C("cauda_meio", [-1.5, 7.5, 17.2], [3, 9, 3], seg("south", "north"), { nome: "cauda_massa", rot: R(-20, 0, 0), pivo: [0, 8.8, 18.7] });
  // a ponta: a face da frente já laranja (a chama nasce dela)
  const ponta = seg("up", "down");
  C("cauda_ponta", [-1.5, 14.5, 10.6], [3, 3, 6], (f, x, y, z) => (f === "north" ? ["schama", 3, "liso"] : ponta(f, x, y, z)),
    { nome: "cauda_ponta", rot: R(-30, 0, 0), pivo: [0, 16, 16.1] });

  // CHAMA: 1 plano de perfil 7 × 8 (z 7,5–14,5, y 13–21). e8→e9 (crítico: as línguas saíam na horizontal, pincel de
  // varetas): 2 línguas de 4 → 2 que se tocam e SOBEM da ponta (a da frente mais alta), como no 3/4 da ficha; a base
  // vermelha na ponta da cauda, o amarelo em cima
  const CHAMA = [
    "XX.....",
    "XXX..XX",
    ".XXX.XX",
    ".XXXXXX",
    "..XXXXX",
    "..XXXX.",
    "...XXX.",
    "...XX..",
  ];
  const chama = V.mapa(CHAMA, 7.5, 21);
  C("cauda_ponta", [0, 13, 7.5], [0, 8, 7], (f, x, y, z) => {
    if (chama(z, y) !== "X") return null;
    const vale = chama(z + 1, y) === "." || chama(z - 1, y) === "." ? 0.6 : 0;
    return ["schama", Math.max(1, Math.min(4, Math.round(4 - (y - 13) * 0.45 + vale))), "liso"];
  }, { nome: "cauda_chama" });
  return "cauda ok";
};
