// Taturico #007 v20 — TRONCO: a CARAPAÇA (forma dominante) em blocos que sobem e afinam (Snorlax, estilo §13b), o
// CAPUZ (a placa da frente, que cobre a nuca e faz a moldura do rosto) e a barriga de penas marrons por baixo.
// ESCALA (lei 1): 1,2 bloco × 16 × 1,25 = 24 u do chão ao alto da crista. Medidas da ficha (px/u 8,7):
//   frente: meia largura 5,1 (y 19) · 7,4 (y 17) · 8,8 (y 14,4) · 9,7 (y 12) · 10 (y 9,6); o casco desce a y ~6 nos lados;
//   perfil: o casco vai de z −8 (capuz, y 18) a z +12 (costas); a cabeça sai 3 u à frente do capuz; topo do domo y ~22.
// z negativo = frente; x positivo = lado esquerdo do bicho.
window.PARTE_corpo = function () {
  const { G } = PC, { C } = V;
  G("taturico", null, [0, 0, 0]);
  G("corpo", "taturico", [0, 8, 0]);
  // m3 (dono 05/12: "ainda dá para aprimorar todos, principalmente o taturico"; perfil m2: a cabeça ficava enterrada no
  // capuz-caixa, o olho sumia, e o casco lia caixote listrado): 5 degraus que fecham em largura E em comprimento como o
  // oval da ficha (grade do PERFIL em u: costas z 12,5 em y 10, 9,5 em y 16, 7 em y 18, 3 em y 20; frente do alto
  // z −6,5 em y 18, −1 em y 20; FRENTE: meia largura 10 / 8,8 (y 14,4) / 7,4 (y 17) / 5,1 (y 19)). Sem caixa de capuz:
  // o degrau 3 avança até z −9 e cobre a nuca (o capuz), e a cabeça sai 7 u à frente do casco. A beira do capuz, as
  // faixas e a luz são pintadas (V.casco); zf = a frente do degrau, onde a beira do capuz passa de perfil
  const casco = (degrau, zf) => (f, x, y, z) => V.casco(x, y, z, f, degrau, zf);
  // m4 (crítico: "baú", a parede de trás desce reta): a base 1 u mais curta atrás; os cantos de baixo pintados
  C("corpo", [-10, 6, -6], [20, 7, 17], casco(true, -6), { nome: "casco_base" });       // y 6–13, z −6…11
  // m3b (3/4: as beiras dos degraus 1 e 2 em z diferentes liam moldura em degrau, "casinha"): o 2 começa em z −6
  // como o 1, a beira atrás do olho fica uma faixa só de y 6 a 16 e só o capuz (degrau 3) avança sobre a nuca
  C("corpo", [-9, 13, -6], [18, 3, 16], casco(true, -6), { nome: "casco_meio" });       // y 13–16, z −6…10
  C("corpo", [-7.5, 16, -9], [15, 2, 17], casco(true, -9), { nome: "casco_alto" });     // y 16–18, z −9…8 (o capuz)
  C("corpo", [-6, 18, -5], [12, 2, 10], casco(true, null), { nome: "casco_topo" });     // y 18–20, z −5…5
  C("corpo", [-3.5, 20, -1.5], [7, 1, 4], casco(false, null), { nome: "casco_cume" });  // y 20–21, z −1,5…2,5
  // barriga (y 4–7): penas marrons escuras debaixo do casco, entre as pernas (ficha FRENTE e PERFIL); o alto entra no casco
  C("corpo", [-7, 4, -5], [14, 3, 15], (f, x, y, z) => {
    if (f === "up") return ["tmarrom", 3];
    // franja de penas: a fileira de baixo em pontas de 2 tx (1 tom mais clara na ponta)
    if (y < 5 && Math.floor((f === "north" || f === "south" ? x : z) + 20) % 3 === 0) return ["tmarrom", 3, "liso"];
    return ["tmarrom", f === "down" ? 3.2 : 2.4];
  }, { nome: "barriga" });
  // e4: a franja de penas marrons da barriga, de frente entre as pernas (ficha FRENTE): plano serrilhado em z −5,1
  C("corpo", [-6, 3, -5.1], [12, 2, 0], (f, x, y) => {
    const k = Math.floor(x + 6) % 3, j = Math.floor(5 - y);
    if (j === 0) return ["tmarrom", 2.4];
    return k === 2 ? null : ["tmarrom", k === 1 ? 2 : 3];   // e6: 2 linhas (com 3 a beira lia dentes)
  }, { nome: "barriga_franja" });
  return "corpo ok";
};
