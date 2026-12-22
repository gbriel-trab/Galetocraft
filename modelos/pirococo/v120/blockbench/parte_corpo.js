// Pirococó #001 v120 (corpo da parte 1, sobre a estrutura aceita do v110) — TRONCO (28/11, ficha nova 001_pirococo_ficha_v4_mago; método do Cocórak v80 / skill galeto-perfeito).
// Medido na grade da ficha (revisao/g_frente|g_perfil|g_costas.png, altura 64 até a ponta da crista):
// - de frente: corpo vermelho ESGUIO — peito ±5 (y 30–37), cintura ±4,5 (y 24–30), quadril ±5,5 (y 18–24, por trás das
//   coxas); GEMA dourada em losango no meio do peito (x 0, y 31–35, ±0,8); penas do peito em V;
// - de perfil: peito de pombo saltado (frente em z −9 em y 28–35), costas em z +3 (y 38) descendo até z +8 no traseiro
//   (y 22), de onde sai a cauda;
// - de costas: vermelho, com a linha escura das penas do pescoço descendo no meio.
// Construção (Snorlax/Cocórak): blocos que sobem e afinam + cruz em cada degrau (as quinas viram 2 degraus); o desenho
// (gema, penas em V) é pintura no mundo, atravessando os blocos.
window.PARTE_corpo = () => {
  const { G } = PC, K = window.K;
  K.OVO_CORPO = { c: [0, 29, 0], r: [8, 13, 10], gy: [40, 18, 0.8] };
  G("pirococo", null, [0, 0, 0]);
  G("corpo", "pirococo", [0, 22, 1]);
  G("peito", "corpo", [0, 30, 0]);

  // ---- DESENHO DO TRONCO no mundo (v120, ficha galetário v3) ----
  // Medido na grade (revisao/grade_frente_corpo.png, 21,4 px/u): o PEITO CREME é um LOSANGO entre as garras da asa —
  // ponta de cima em y 32,5 (logo abaixo da ponta do peitoral em V), mais largo ±3,2 em y 26,5 (com 2 pontas de pena de
  // cada lado em y 24–26), ponta de baixo em y 18, entre as coxas. Acima de y 33 é armadura (parte 3) e o pescoço creme
  // é da parte da cabeça. O resto do corpo é AMEIXA escuro (pvinho), que a capa de penas vermelhas cobre dos lados.
  const larg = (Y) => Y >= 26.5 ? 3.2 - (Y - 26.5) * 0.53 : 3.2 - (26.5 - Y) * 0.38;
  const desenho = (vista, X, Y, Z, f) => {
    const ax = Math.abs(X), yr = Math.floor(Y);
    // (w20: a lança laranja da ficha passa pela FRENTE do quadril em y 15–20, |x| 5–7; desenho em parte_asas, K.PLUMA_XY)
    if (f === "north" && window.K.PLUMA_XY) { const r = window.K.PLUMA_XY(X, Y); if (r) return r; }
    if (f === "north" || ((f === "east" || f === "west") && Z < -6.5)) {
      const w = larg(Y) - ((yr % 2) ? 0.5 : 0);          // beira em penas: linhas alternadas 0,5 mais estreitas
      if (Y > 18 && Y < 32.5 && ax < w) return ["pcreme", ax > w - 0.9 ? 1.6 : 1];
      // (parte 3: entre as folhas do peitoral, acima do encontro (y 36,2), a ficha é CREME — o peito com o decote —; o
      // ameixa ali + a quilha prata do meio liam GRAVATA) → V creme abrindo de ±1,2 em y 36,2 a ±2,8 em y 41
      if (f === "north" && Y > 35.8 && ax < 1.2 + (Y - 36.2) * 0.34) return ["pcreme", 1, true];   // (crítico a5: o MESMO creme da frente do pescoço, sem costura)
    }
    if (f === "south") return ["pasa", 2.2];   // (crítico w8/parte 6: o dorso entre os cordões da cauda é VINHO na ficha de costas, não ameixa)
    return ["pvinho", 1.4];
  };
  const tronco = { volume: K.OVO_CORPO, pinta: desenho, semTracos: true };

  // QUADRIL (y 18–24): por trás das coxas, vai até o traseiro (z +8), de onde sai a cauda
  // (crítico t7: de frente o G3 do cordão do meio aparecia no VÃO das coxas, que começava em y 17,9; a ficha tem o gancho
  // das coxas em y 14) → a caixa de baixo desce até y 14,5 (sem peça nova)
  // (w19: sem a pluma em peça, o raio de frente em |x| 6,1–6,7, y 15–19 ATRAVESSAVA o modelo (furo branco) e em y 25 batia
  // no ouro da cauda; no mapa da frente da ficha o vinho escuro vai até |x| ~6 em y 15–20) → quadril ±6,6 (barriga ±5,5)
  const QX = window.QUADRIL_X ?? 7.0;   // (6,6 ainda deixava 0,4 u de furo até a pena 2, que começa em |x| 7)
  K.CP("corpo", [-QX, 14.5, -4], [2 * QX, 9.5, 12], tronco, { nome: "corpo_quadril" });
  K.CP("corpo", [-4.5, 18, -5], [9, 6, 14], tronco, { nome: "corpo_quadril_cruz" });
  // BARRIGA / CINTURA (y 24–30)
  K.CP("corpo", [-5.5, 24, -6], [11, 6, 13], tronco, { nome: "corpo_barriga" });
  K.CP("corpo", [-4, 24, -7], [8, 6, 15], tronco, { nome: "corpo_barriga_cruz" });
  // PEITO (y 30–37) e o PEITO DE POMBO saltado (y 28–35, frente em z −9,5)
  K.CP("peito", [-5, 30, -7], [10, 7, 12], tronco, { nome: "corpo_peito" });
  const CZ = window.CRUZ_Z ?? -7.5;   // (variante B do peitoral, chapa colada: −6,8 — a −7,5 a cruz tapava a chapa)
  K.CP("peito", [-4, 30, CZ], [8, 7, 6 - CZ], tronco, { nome: "corpo_peito_cruz" });   // (parte 3: −7,5 — a folha grossa do peitoral (fundo 3) encosta nela, sem ar de perfil; crítico a7)
  // (v120 parte 3: o "peito de pombo" do v110 (z −9,5, y 28–35) escondia a ponta do peitoral em V — a ficha v3 não tem
  // bojo: a frente do peito é a própria armadura em z −8,6) → sem o bojo
  // ALTO DO PEITO (y 37–40): o último degrau, debaixo do pescoço e das ombreiras
  K.CP("peito", [-4, 37, -6], [8, 3, 9], tronco, { nome: "corpo_alto" });
  // (w16: escondida peça por peça em 5 ângulos a 300 px, corpo_alto_cruz não mudava NENHUM pixel — gola, cabelo e
  // ombreiras a cobrem; saiu para pagar as peças da pena em degraus)
  return Cube.all.length;
};
"ok";
