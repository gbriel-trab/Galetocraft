// Faíscocó #015 v1 — CABEÇA, do zero pela ficha: cabeça 6 × 6 × 6 em y 21–27, z −12,5..−6,5; cara creme no meio,
// bochechas e nuca marrom-escuras, olho amarelo PEQUENO (2 × 1 no lado, 1 px de frente) com sobrancelha escura em V;
// bico amarelo curto com gancho; barbela vermelha na GARGANTA; CRISTA de chama vermelha com mecha amarela, alta e
// varrida para trás (3 planos de perfil + miolo sólido).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  G("cabeca", "peito", [0, 21, -8]);
  G("maxila", "cabeca", [0, 22.5, -12.5]);
  G("barbela", "cabeca", [0, 21, -11.5]);
  G("crista", "cabeca", [0, 27, -9]);
  G("palpebra_d", "cabeca", [-2.4, 24.5, -11]);
  G("palpebra_e", "cabeca", [2.4, 24.5, -11]);

  const crm = (t) => ["mcreme", Math.max(0, Math.min(4, t)), "liso"];
  const esc = (t) => ["mesc", Math.max(0, Math.min(4, t)), "liso"];
  const ver = (t) => ["mverm", Math.max(0, Math.min(4, t)), "liso"];
  // FRENTE 6 × 6 (j = 27 − y): base da crista vermelha, sobrancelhas em V, cara creme, bochechas escuras
  const ROSTO = ["RRRRRR", "kDCCDk", "YDCCDY", "kCCCCk", "kCCCCk", "kkCCkk"];   // e2: bochecha em tom médio (salto de luz)
  // LADO 6 × 6 (k = z + 12,5, da frente para trás): olho 2 × 1 (pupila na frente), sobrancelha em diagonal, bochecha
  const LADO = ["RRRRRR", "CDDDkK", "CPYCkK", "CCCkKK", "CCCkKK", "CCkKKK"];   // e2: cara creme até o meio, escuro só na nuca
  const COR = { D: ["mesc", 3.4, "liso"], Y: ["molho", 1, "liso"], P: ["molho", 4, "liso"], k: ["mcreme", 3.4, "liso"] };
  const pinta = (ch, a, j) => ch === "R" ? ver(1.4 + (a % 2) * 0.4) : ch === "C" ? crm(0.3 + j * 0.15 + (a % 2) * 0.3)
    : ch === "K" ? esc(1 + j * 0.15 + (Math.floor(a + j) % 2) * 0.4) : COR[ch];
  C("cabeca", [-3, 21, -12.5], [6, 6, 6], (f, x, y, z) => {
    const j = Math.min(5, Math.floor(27 - y));
    if (f === "north") { const i = Math.floor(x + 3); return pinta(ROSTO[j][i], i, j); }
    if (f === "east" || f === "west") { const k = Math.floor(z + 12.5); return pinta(LADO[j][k], k, j); }
    if (f === "up") return ver(0.6 + ((Math.floor(x + 3) + Math.floor(z + 12.5)) % 3) * 0.6);
    if (f === "down") return crm(1.2 + (z + 12.5) * 0.25 + (Math.floor(x + 3) % 2) * 0.6);
    return esc(0.8 + j * 0.2 + ((Math.floor(x + 3) + j) % 2) * 0.7);
  }, { nome: "cabeca" });
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 1.9 : -2.9, 24, -12], [1, 1, 2], () => esc(1.4), { nome: `palpebra_${s < 0 ? "d" : "e"}` });

  // BICO: superior 2 × 2 × 2 ouro (claro em cima, escuro embaixo), gancho 1 × 1 × 1 caindo na ponta, mandíbula recuada
  C("cabeca", [-1, 23, -14.5], [2, 2, 2], (f, x, y, z) => ["mbico", f === "up" ? 0.6 : f === "down" ? 2.8 : (y > 24 ? 1 : 1.8) + (z < -13.5 ? 0.6 : 0), "liso"], { nome: "bico" });
  C("cabeca", [-0.5, 22, -14.5], [1, 1, 1], (f) => ["mbico", f === "down" ? 4 : 3, "liso"], { nome: "bico_gancho" });
  C("maxila", [-1, 21.5, -13.5], [2, 1, 1], (f) => ["mbico", f === "down" ? 3.6 : 2.6, "liso"], { nome: "maxila" });
  // BARBELA na garganta, atrás da frente da cara
  C("barbela", [-1, 19, -12], [2, 2, 1], (f, x, y) => ver(y > 20 ? 1.2 : 2), { nome: "barbela" });

  // CRISTA de chama: perfil 16 × 10 (k = z + 12, j = 36 − y); X vermelho, Y mecha amarela, borda de cima mais clara
  const CHAMA = [
    "....XXXX........", "...XXYYXXX......", "..XXXYYYXXXX....", ".XXXXXYYYXXXXX..", "XXXXXXXYYYXXXXX.",
    "XXXXXXXXYYYYXXXX", ".XXXXXXXXXXYYYXX", "..XXXXXXXXXXX.XX", "...XXXXXXXXX....", "....XXXXXXX.....",
  ];
  const chama = (dj) => (f, x, y, z) => {
    const k = Math.floor(z + 12), j = Math.floor(36 - dj - y), L = CHAMA[j];
    if (!L || L[k] === "." || L[k] === undefined) return null;
    const topo = !CHAMA[j - 1] || CHAMA[j - 1][k] !== L[k];
    if (L[k] === "Y") return ["mouro", topo ? 0.4 : 1 + (k % 2) * 0.4, "liso"];
    return V.pl("mverm", (topo ? 0.6 : 1.2) + j * 0.12 + dj * 0.5, k, j);
  };
  C("crista", [0, 26, -12], [0, 10, 16], chama(0), { nome: "crista_meio" });
  for (const s of [-1, 1])
    C("crista", [s * 1.5, 25, -12], [0, 10, 16], chama(1), { nome: `crista_${s < 0 ? "d" : "e"}`, rot: R(0, 0, -s * 12.5), pivo: [s * 1.5, 27, -9] });
  // e2 (de frente a crista lia 3 riscos): CHAMA DE FRENTE em plano 10 × 9 atrás da testa, larga como na ficha
  const FRENTE = ["....X.X...", "...XX.XX..", "..XXXYXXX.", ".XXXYYYXXX", "XXXXYYYXXX", "XXXYYYYXXX", ".XXXYYXXX.", "..XXXXXX..", "...XXXX..."];
  C("crista", [-5, 27, -8.5], [10, 9, 0], (f, x, y) => {
    const i = Math.floor(x + 5), j = Math.floor(36 - y), L = FRENTE[j];
    if (!L || L[i] === "." || L[i] === undefined) return null;
    if (L[i] === "Y") return ["mouro", 0.8 + j * 0.1, "liso"];
    return V.pl("mverm", 1 + j * 0.1, i, j);
  }, { nome: "crista_frente" });
  // miolo sólido: de frente a crista tem corpo (vermelho, mecha amarela no meio)
  C("crista", [-2, 26.5, -11], [4, 3, 5], (f, x, y) => f === "north" && Math.abs(x) < 1 && y > 27.5 ? ["mouro", 1, "liso"] : ver(f === "up" ? 0.8 : 1.4 + (29.5 - y) * 0.2), { nome: "crista_miolo" });
  return "cabeca ok";
};
