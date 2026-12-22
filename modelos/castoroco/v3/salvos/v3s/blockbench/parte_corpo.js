// Castorocó #017 v2 — CORPO. e10 (críticos 1–3 deram 4: "caixote em degraus", "faixa + gravata + fralda") → refeito
// como as aves REDONDAS do Cobblemon (estudo de 07/12 no render: Spheal = 1 caixa 14³, Natu 8 × 7 × 8, Jigglypuff 1
// caixa, Rowlet 13 × 11 × 12 + cintura): a BOLA é 1 CAIXA 16 × 15 × 13 (y 2–17, |x| 8, z −6,5..6,5). A redondeza vem
// da pintura (escurece para as beiradas) e das peças que quebram a silhueta (folhas, asas, bigode, cauda); a cabeça
// afunda 2 u na bola (nada de prateleira de ombro: as folhas cobrem a quina).
// Pintura pela ficha de frente: babador marrom-escuro em V (5 pontas, a do meio em y 7,5), barriga creme em 2 lóbulos
// (|x| ≤ 6, y 2,5–10,2) sem costura, lados marrons, laranja da asa em |x| > 6,5; de lado a barriga dobra a quina;
// de costas a capa escura em V com pontas até y ~12.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  PC.DY = 0; PC.OFF = {};
  G("castoroco", null, [0, 0, 0]);
  G("corpo", "castoroco", [0, 6, 0]);
  const cl = t => Math.max(0, Math.min(4, t));
  const M = t => ["cmarrom", cl(t)], E = t => ["cescuro", cl(t)], K = t => ["ccreme", cl(t)];
  const Ol = t => ["claranja", cl(t), "liso"];
  const fr = v => v - Math.floor(v);
  // borda de baixo do babador: V (sobe 1,05 por u) com dentes de serra a cada 2,4 u (a ponta de cada dente para baixo)
  // v3d (crítico 14: creme 0,37 × 0,20 contra 0,56 × 0,33 da ficha): ponta do V em y ≈ 11
  const fundoBab = x => { const a = Math.abs(x); return 10.5 + a * 0.9 + fr((a + 0.6) / 2.4) * 1.5; };
  // v3r (crítico 15: o peito marrom com pontas serrilhadas sobre a barriga, traço da ficha, tinha sumido): a beira de cima
  // da barriga desce em 4 PONTAS marrons de 2 px (|x| 1–2 e 4–5), 1 px nas colunas vizinhas
  const pontaPeito = x => { const c = Math.floor(Math.abs(x)); return c === 1 || c === 4 ? 2 : c <= 5 ? 1 : 0; };
  const topoBar = x => 12.5 - pontaPeito(x);
  const creme = (x, y) => {
    const a = Math.abs(x);
    // v3h (dono 07/12 "Tá meio bizarro, ele é para ser fofo"): barriga em OVO (a ficha), não avental retangular
    const q = 1 - ((y - 7.5) / 5.5) ** 2;
    if (y < 2 || q <= 0 || a > 7.5 * Math.sqrt(q)) return false;
    return y < topoBar(x);
  };
  const bab = (x, y) => !creme(x, y) && y >= fundoBab(x) && Math.abs(x) < 6.6 - Math.max(0, 15 - y) * 0.12;
  // e29 (crítico 12 = 4,0: "caixote/poltrona, largo em cima e reto embaixo; a ficha é BOLA"; e "o peito #5a2a1e chapado
  // sai quase preto — na ficha o peito é o MESMO marrom do corpo, o V e a capa são só CONTORNO"): a bola em 3 caixas —
  // PÉ 16 × 3 × 13 (y 2–5), BARRIGA 22 × 9 × 16 (y 5–14), OMBRO 18 × 4 × 13 (y 14–18); de frente, ficha × modelo:
  // y 6 = 23 · y 8 = 25 · y 10–12 = 26 (com a asa colada em |x| 11–13) · y 14 = 23,7 · y 18 = 20. O babador e a capa:
  // contorno serrilhado de 1 px #5a2a1e (5 pontas na frente, 3 atrás) sobre o mesmo marrom
  const capaB = (a) => Math.min(11.5 + 0.917 * a, 13.5 + 1.2 * Math.abs(a - 4));   // beira de baixo da capa (a ≤ 6)
  // v3c (de frente o laranja da asa só aparecia na beira: lia caixa marrom): a asa dobrada cobre |x| > 6 de y 5 a 15,
  // em 3 camadas de penas com a beira de baixo em serra (ponta a cada 2 u), a de cima mais alta perto do meio
  const laranja = (x, y) => { const a = Math.abs(x); return y > 6 && y < 15.5 - Math.max(0, 11 - a) * 0.8 && a > 9 - fr(y / 2) * 0.6; };   // v3h: bola larga, laranja em |x| > 9
  const mancha = (u, v) => [0, 1, -1][((Math.floor((u + 20) / 2) * 2 + Math.floor((v + 20) / 2)) % 3 + 3) % 3];   // v3r: manchas 2 × 2 (o pontilhado de 1 px dava 18,6 % de pixel isolado)
  const corpo = (u, v) => M(1.4 + mancha(u, v) * 0.6);   // v3f: 3 tons (régua: face chapada = ≤ 2 cores)
  const frente = (x, y) => {
    const a = Math.abs(x), fb = fundoBab(x);
    if (creme(x, y)) return K(Math.round(0.4 + a * 0.12 + Math.max(0, 5 - y) * 0.3) + (mancha(x, y) > 0 ? 1 : 0));   // v3r: penugem em manchas 2 × 2
    const tb = topoBar(x);
    if (a < 7 && y >= tb && y < tb + 1 && creme(x, tb - 0.5)) return M(3);   // v3r: a beira das pontas do peito, 1 tom mais escura
    if (laranja(x, y)) return Ol(1 + Math.max(0, 7 - y) * 0.2 + (a > 9 ? 0.4 : 0));
    return M(corpo(x, y)[1] + Math.max(0, a - 6) * 0.15 + (y > 17 ? 0.4 : 0));   // v3h: a bola escurece para as beiradas
  };
  const costas = (x, y) => {
    const a = Math.abs(x);
    if (a <= 6 && y >= capaB(a) && y < capaB(a) + 1) return M(4);         // contorno da capa em V
    return corpo(x, y);
  };
  // lado: a barriga creme dobra a quina da frente embaixo, o resto marrom 0,5 tom mais claro (luz 0,6 do motor)
  const lado = (y, z, zf) => {
    return M(0.9 + mancha(z, y) * 0.6 + Math.max(0, 6 - y) * 0.3 + Math.max(0, z - 6) * 0.2);
  };
  const mk = (zf) => (f, x, y, z) => {
    if (f === "north") return frente(x, y);
    if (f === "south") return costas(x, y);
    if (f === "east" || f === "west") return lado(y, z, zf);
    if (f === "up") return corpo(x, z);
    return M(2.6 + mancha(x, z) * 0.6);
  };
  // v3h (dono: "ele é para ser fofo"): BOLA de 4 caixas que alargam até o meio e afinam em cima, como a ficha medida
  // a 32 u (de frente 16 em y 4,6 · 23 em y 7,4 · 28 em y 10–13 com a asa · 23 em y 16 · 21 em y 18)
  // v3l (dono 07/12: "parece muita coisa empilhada e atrapalha a visualização dos detalhes"): UMA massa — caixa
  // 22 × 14 × 15 (y 5–19, frente z −5,5 alinhada com o rosto, a cabeça assenta sem prateleira) + base 16 × 2 × 12;
  // a redondeza fica na pintura (escurece para as beiradas), como as bolas do Cobblemon (Spheal, Jigglypuff)
  // v3p (dono 07/12: "Garante um 8 para ele, tente deixar igual a imagem original"; perfil da ficha medido a 1 u:
  // a frente da bola fica 3 u À FRENTE do rosto — y 6 −6,9 · y 8 −8,3 · y 10–13 ≈ −9 — e as costas arredondam em cima,
  // y 15 +8 · y 17 +6,9 · y 18 +5,7; a caixa única de frente reta em −5,5 lia CAIXOTE de perfil e no 3/4): a massa
  // continua uma só de frente, mas a barriga estufa 3 u para a frente (16 × 9 × 3) e o alto recua atrás e dos lados
  // (20 × 3 × 13): a cabeça fica recuada sobre a bola, como a ficha
  C("corpo", [-8, 3, -4], [16, 2, 12], mk(-4), { nome: "tronco_pe" });
  C("corpo", [-11, 5, -5.5], [22, 11, 15], mk(-5.5), { nome: "tronco" });   // v3d (crítico 14): frente recuada 2 u, abre a garganta para a barbela   // v3b: y 14–19 (y 20 tampava o queixo)
  C("corpo", [-10, 16, -5.5], [20, 3, 13], mk(-5.5), { nome: "tronco_alto" });
  C("corpo", [-8, 6, -8.5], [16, 9, 3], mk(-8.5), { nome: "barriga" });
  return "corpo ok";
};
