// Quartzaló #013 v23 — CABEÇA, do zero pela ficha (PERFIL + CRISTA DE QUARTZO): cabeça pequena 5 × 5 × 5 em
// y 24,5–29,5, z −10..−5; testa e nuca ferrugem, bochecha e garganta creme; olho amarelo bravo de LADO (dobra 1 px
// na frente, pupila só no lado); bico amarelo curto com gancho; barbela vermelha na GARGANTA, sob a base do bico;
// mechas ferrugem varrendo para trás; CRISTA de 4 cristais branco-lilás em leque, saindo do alto de trás da cabeça
// e inclinados para trás.
window.PARTE_cabeca = function () {
  const { G } = PC, { C, R } = V;
  // d4: a cabeça inteira 1 u para trás e 1 para cima (fica em cima do peito, como na ficha)
  for (const n of ["cabeca", "maxila", "barbela", "crista", "palpebra_d", "palpebra_e", "orelha_d", "orelha_e"]) PC.OFF[n] = [0, 2.5, -1];   // e14: cabeça bem acima do peito (o S da ficha)   // d6: cabeça sobre z −8 (crítico d5)
  G("cabeca", "peito", [0, 24.5, -7]);
  G("maxila", "cabeca", [0, 25, -10.5]);
  G("barbela", "cabeca", [0, 24, -10.3]);
  G("crista", "cabeca", [0, 30.5, -7]);
  G("palpebra_d", "cabeca", [-2, 27, -10]);
  G("palpebra_e", "cabeca", [2, 27, -10]);

  const fer = (t) => ["mroxo", Math.max(0, Math.min(4, t)), "liso"];
  const cre = (t) => ["mlilas", Math.max(0, Math.min(4, t)), "liso"];
  const crm = (t) => ["mcreme", Math.max(0, Math.min(4, t)), "liso"];
  // d6 (crítico d5: "bico cubo na altura do olho, olho riscado, máscara creme sumiu, sem sobrancelha brava"):
  // FRENTE 5 × 5 (j = 29,5 − y antes do deslocamento): coroa ferrugem-escura, sobrancelhas nas quinas, máscara creme
  const ROSTO = ["DMMMMD", "MDMMDM", "YMDDMY", "MMMMMM", "MCCCCM"];   // e27: sobrancelha em V de frente (3 px por lado descendo para o centro)   // e26: cabeça 6 × 5 × 6 (−1 no topo)   // e21 (crítico e20: "boné"): cara ferrugem, sobrancelha em V dobrando para a frente, creme só na garganta   // e16 (dono: "não gosto de olhos gigantes cobrindo a cara toda"): de frente só a ponta de 1 px   // d10 (dono: "está sem olho"): o olho dobra a quina e aparece de frente, sobrancelha em V   // d8: cabeça 6 (Estudo 10: ave adulta ~0,2)
  // LADO 5 × 5 (k = z + 10, da frente para trás): olho 2 × 2 em k 2–3 (1 pupila, na frente-embaixo), SOBRANCELHA
  // em diagonal descendo para o bico, MÁSCARA creme do olho até a bochecha
  const LADO = ["MMMDDM", "DDDMMM", "PYMMMM", "MMMMMM", "CCMMMM"];   // e29: diagonal da nuca até o olho   // e27: sobrancelha em diagonal descendo da nuca até o canto do olho   // e21: lado ferrugem, creme só embaixo na frente (garganta)   // e20: pupila na frente (olha para a frente, bravo)   // e16: olho PEQUENO 2 × 1 (pupila atrás), sobrancelha escura por cima   // d10: olho 3 × 2 colado na quina, 1 pupila, sobrancelha escura por cima
  const COR = { D: ["mfer2", 4, "liso"],   // e28: sobrancelha bem escura (o V tem de aparecer de frente)   // e17: sobrancelha um degrau mais clara (salto de luz no rosto)
    _: 0, Y: ["molho", 1, "liso"], P: ["molho", 4, "liso"] };
  C("cabeca", [-3, 24.5, -10.5], [6, 5, 6], (f, x, y, z) => {
    const j = Math.min(4, Math.floor(29.5 - y));
    if (f === "north") {
      const ch = ROSTO[j][Math.floor(x + 3)];
      if (ch === "M") return fer(0.8 + Math.abs(x) * 0.3 + j * 0.2 + (Math.floor(x + j) % 2 ? 0.5 : 0));   // e17: degraus de ferrugem (salto de luz)
      if (ch === "C") return crm(0.4 + Math.abs(x) * 0.4 + (j - 3) * 0.3);
      return COR[ch];
    }
    if (f === "east" || f === "west") {
      const k = Math.floor(z + 10.5), ch = LADO[j][k];
      if (ch === "M") return fer(0.8 + k * 0.25 + j * 0.15 + (Math.floor(k + j) % 2 ? 0.5 : 0));
      if (ch === "C") return crm(0.6 + k * 0.45 + (j - 4) * 0.3);
      return COR[ch];
    }
    if (f === "up") return fer(1.2 + Math.abs(x) * 0.2 + (z + 10.5) * 0.1 + (Math.floor(x + z) % 2 ? 0.4 : 0));
    if (f === "down") return crm(1.2 + (z + 10.5) * 0.35 + Math.abs(x) * 0.15);   // e2: queixo creme inteiro
    return fer(1.4 + j * 0.25 + Math.abs(x) * 0.12 + (Math.floor(x + j) % 2 ? 0.4 : 0));
  }, { nome: "cabeca" });
  // pálpebras escondidas dentro da cabeça (na frente do olho elas davam a hachura por briga de faces)
  for (const s of [-1, 1])
    C(`palpebra_${s < 0 ? "d" : "e"}`, [s > 0 ? 1.9 : -2.9, 26.5, -8.5], [1, 2, 1], () => fer(1.6), { nome: `palpebra_${s < 0 ? "d" : "e"}` });

  // BICO abaixo do olho (y 25–27 antes do deslocamento = 26–28 no modelo): superior 2 × 2 × 3, GANCHO 2 × 1 × 1 caindo
  // na ponta, mandíbula 2 × 1 × 2 atrás do gancho
  // e6 (crítico e5: "bico cubo ocre sem gancho"): superior 2 × 2 × 3 ouro, GANCHO 2 × 2 × 1 caindo na ponta, à frente
  // da mandíbula 2 × 1 × 2 mais escura (de perfil a ponta curva para baixo)
  // e14 (crítico e13: "bloco de pato"): maxila 2 × 1 × 2 + GANCHO 2 × 1 × 1 caindo na ponta; mandíbula 2 × 1 × 1 recuada, escura
  C("cabeca", [-1, 26, -12.5], [2, 1, 2], (f, x, y, z) => ["mbico", f === "up" ? 0.6 : f === "down" ? 2.4 : 1 + (z < -11.5 ? 0.8 : 0), "liso"], { nome: "bico" });   // e34 (crítico e33: "tijolo"): bico de cima 2 × 1 × 2, ouro → ocre na ponta
  C("cabeca", [-0.5, 25, -12.5], [1, 1, 1], (f) => ["mbico", f === "up" ? 2 : f === "down" ? 4 : 3.2, "liso"], { nome: "bico_gancho" });   // e34: gancho escuro caindo 1 u na ponta
  C("maxila", [-0.5, 24.5, -11.5], [1, 1, 1], (f) => ["mbico", f === "down" ? 4 : 3.4, "liso"], { nome: "maxila" });   // e34: mandíbula recuada

  // BARBELA: 2 gotas 1 × 3 × 1 penduradas da garganta, sob a base do bico (frente 0,6 u à frente da cara, a ponta do
  // bico fica 1,4 u mais à frente): nunca na ponta do bico (lê língua)
  // e6 (crítico e5: "2 tiras leem palitos"): 1 GOTA 2 × 3 × 1 na garganta, 0,6 u à frente do rosto; vinco central
  // e17 (crítico e15: "3 × 3 tampa o rosto, lê gravata"): 2 GOTAS 1 × 2 × 1 atrás do bico, sob a mandíbula
  for (const bx of [-1.1, 0.1])
    C("barbela", [bx, 22.5, -11.3], [1, 2, 1], (f, x, y) => ["mverm", f === "up" ? 1 : f === "down" ? 3 : y < 24 ? 2 : 0.8, "liso"], { nome: bx < 0 ? "barbela_d" : "barbela_e" });

  // e26 (plano-alvo): CABELO como o Cobblemon faz em ave de briga: planos pontudos DEITADOS para trás, rentes ao crânio.
  // topo: plano em pé no meio (x 0), 4 × 9, do alto da testa passando 3,5 u da nuca, em 3 pontas
  const TOPO = [".....XX.X", "....XXXXX", "......XXX", ".......X."];   // e26: começa atrás do cristal do meio (cruzava o cristal)
  C("cabeca", [0, 27.5, -10], [0, 4, 9], (f, x, y, z) => {
    const k = Math.floor(z + 10), j = Math.floor(31.5 - y), L = TOPO[j];
    if (!L || L[k] !== "X") return null;
    return V.pl("mroxo", (!TOPO[j + 1] || TOPO[j + 1][k] !== "X") ? 2 : 0.6 + j * 0.3 + (k % 2) * 0.4, k, j);
  }, { nome: "cabelo_topo", rot: R(-7.5, 0, 0), pivo: [0, 29.5, -10] });
  // lados: plano 3 × 7 por lado, da têmpora para trás e para baixo (30°), abrindo 12,5°; de frente sai 1,5 u, abaixo do olho
  const LADOC = ["XXXXXX.", "XXXXXXX", ".XXX.XX"];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e";
    G(`orelha_${l}`, "cabeca", [s * 3.1, 27.5, -8]);
    C(`orelha_${l}`, [s * 3.1, 25, -8], [0, 3, 7], (f, x, y, z) => {
      const k = Math.floor(z + 8), j = Math.floor(28 - y), L = LADOC[j];
      if (!L || L[k] !== "X") return null;
      return V.pl("mroxo", (!LADOC[j + 1] || LADOC[j + 1][k] !== "X" || !L[k + 1] || L[k + 1] !== "X") ? 2 : 0.6 + (k % 2) * 0.4, k, j);
    }, { nome: `cabelo_lado_${l}`, rot: R(30, s * 12.5, 0), pivo: [s * 3.1, 27.5, -8] });
  }

  // CRISTA DE QUARTZO: 4 cristais 2 × h × 2 com a ponta cortada em bisel, em leque para os lados (giro Z) e
  // inclinados para trás (giro X), os do meio mais altos; frente branca, lados lilás (faceta)
  const CRIST = [[0, 5, 0, 20, -7], [-1.5, 4, 25, 30, -6.5], [1.5, 4, -25, 30, -6.5]];   // e26: 3 cristais (meio e lados), 1 u dentro do cabelo
  CRIST.forEach(([cx, h, rz, rx, z0], n) => {
    const x0 = cx - 1, y0 = 28.5;   // e26: 1 u dentro do cabelo
    C("crista", [x0, y0, z0], [2, h, 2], (f, x, y, z) => {
      const topo = y > y0 + h - 1, ponta = topo && z > z0 + 1;
      if (ponta && f !== "down") return null;
      if (topo && f === "north" && x >= cx) return null;   // e25: ponta em diagonal
      const sobe = (y0 + h - y) / h;
      if (f === "up") return ["mquartzo", 0, "liso"];   // e38: #F4ECF4 em cima, lilás descendo
      if (f !== "down" && f !== "south") return ["mquartzo", Math.min(4, 0.4 + (1 - sobe) * 0 + sobe * 2.6), "liso"];
      if (f === "down") return ["mquartzo", 3, "liso"];
      if (f === "north") return ["mquartzo", sobe * 0.3, "liso"];
      if (f === "south") return ["mquartzo", 1.6 + sobe, "liso"];
      return ["mquartzo", (z < z0 + 1 ? 0.6 : 1.4) + sobe * 0.3, "liso"];   // d6: lado #E8E0EE/#C8B8D8   // d4: lado claro (lia cinza)
    }, { nome: `cristal_${n}`, rot: R(rx, 0, rz), pivo: [cx, y0, z0 + 1] });
  });
  // e33 (crítico e32: "3 prismas rombudos, dedos de luva"): 2 LASCAS em plano 2 × 4 por fora, rz ±50, ponta em
  // diagonal recortada: 5 cristais pontudos em leque
  for (const s of [-1, 1])
    C("crista", [s * 2.5 - 1, 28.5, -6], [2, 4, 0], (f, x, y) => {
      const i = Math.floor(x - (s * 2.5 - 1)), j = Math.floor(32.5 - y);
      if (j === 0 && i === (s > 0 ? 0 : 1)) return null;
      return ["mquartzo", j === 0 ? 2 : j === 1 ? 0.6 + i * 0.4 : 0.2 + j * 0.3 + i * 0.4, "liso"];
    }, { nome: `lasca_${s < 0 ? "d" : "e"}`, rot: R(0, 0, -s * 50), pivo: [s * 2, 28.5, -6] });
  return "cabeca ok";
};
