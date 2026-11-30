// Pirococó #001 v120 — ARMADURA, peça 3: PLACA DE COSTAS E MEDALHÕES (29/11, refeita pela receita do crítico a5).
// Ficha de costas: meia-cúpula ROXA num ARO de prata em crescente — a beira de baixo é CURVA (U), de (0; 36) subindo a
// (±7; 41); 3 MEDALHÕES de ouro (disco com brilho no alto + ESPINHO cônico para baixo) em x −4,5, 0, +4,5, y 37,5–40,5;
// deles pendem os cordões da cauda (parte 6). O alto da placa fica debaixo do cabelo (a nuca da versão 4, travada).
// CRÍTICO a5: a placa de beira reta lia CINTO/cartucheira; o disco 3 × 3 "aAa/ABA/aAa" + haste de 1 px lia CRUCIFIXO, e as
// chapas finas do disco viravam fio dourado de perfil e piscavam (face coplanar com a placa). → beira de baixo em U com
// o aro de prata de 1–1,5 u acompanhando a curva; cada medalhão = 2 SÓLIDOS: disco 3 × 3 × 1,5 metido 0,5 u na placa
// (nenhuma face coplanar), luz em DIAGONAL (claro em cima à esquerda de quem olha de costas, escuro embaixo à direita),
// + espinho = losango de 2 × 2 × 1 girado 45° (metade de cima atrás do disco), em facetas.
window.PARTE_arm_costas = () => {
  const { G, C, tom } = PC, K = window.K;
  // (CRÍTICO a7: o cabelo da versão 4 cobria a cúpula — sobrava ~1 u de roxo — e não havia as pontas do crescente) → o
  // fundo da placa 1 u mais baixo e as PONTAS do aro de prata subindo até (±9,5; 40,6), ao lado do bloco do cabelo
  // (crítico a9: as pontas de ~1 u da chapa viravam FIO branco e cubinhos ao lado do cabelo → fora; a ponta do crescente de
  // costas é a aba da ombreira)
  // (crítico a11: as pontinhas de |x| 6–7,8 acima de y 39,5 ainda subiam ao lado do cabelo = garfinho; o texto dizia que
  // tinham saído e a foto desmentiu) → o polígono fecha ABAIXO do cabelo nas pontas
  const ARCO = [[0, 34.3], [3.5, 34.8], [5.8, 36.2], [7.8, 38.2], [7.4, 39.5], [5.6, 39.5], [5.6, 41.8], [3.6, 42.4], [1.4, 42.8], [0, 42.8]];
  const ROXO = [[0, 35.6], [3.3, 36.1], [5.0, 37.2], [6.2, 38.6], [5.0, 39.2], [4.6, 41.4], [3.0, 41.9], [1.2, 42.2], [0, 42.2]];
  const arco = (X, Y, Z, f) => {
    const ax = Math.abs(X);
    if (!K.dentro(ax, Y, ARCO)) return null;
    if (f !== "south" && f !== "north") return ["pprata", 1.6];
    if (K.dentro(ax, Y, ROXO)) return ["plilas", X > 0 ? 1 : 1.8];      // a metade esquerda do bicho mais clara
    return ["pprata", Y < 39.5 ? 0.2 : 1];                                  // aro: claro na curva de baixo
  };
  K.ossoArm("arm_costas", [0, 35, 5.6]);
  G("arco", "arm_costas", [0, 35, 5.6], [window.COSTAS_DEITA ?? 8, 0, 0]);
  K.chapa("arco", "costas_arco", [-8, 34, 5.6], [16, 9, 1], arco, { borda: true });
  // MEDALHÕES: disco (sólido, metido 0,5 u na placa) + espinho em losango
  // (crítico v120full: a luz em diagonal listrada lia PINHA/espiga) → disco liso: cantos escuros (lê redondo), 1 px de
  // brilho no alto do meio; espinho liso com o bico (a ponta de baixo) 1 tom mais escuro
  // (crítico t8: cantos escuros + braço claro a 3 px = CRUZ, e o losango da largura do disco embaixo = CÁLICE; quem faz a
  // leitura na ficha é a PRESA clara apontando para baixo) → disco 3 × 3 todo em ouro 1,2 com 1 px de brilho no canto de
  // cima; no lugar do losango, uma PRESA 1,6 × 3,5 × 1,2 sem giro, topo 1 u dentro do disco, descendo até a conta dupla,
  // ouro claro 0,2 (na glowmask: nome cauda_*) com o px de baixo em 1,4
  // (crítico t9: disco ocre sem brilho + presa manteiga = TECLA; tons quebrados arredondavam) → o MESMO ouro da gota:
  // disco 1 com o px de cima 0; presa 1 com a fileira de baixo 3
  const disco = (f, i, j, w, h) => {
    if (f === "down") return tom("pouro", 3);
    if (f === "south" && j === 0 && i === Math.floor(w / 2)) return tom("pouro", 0);
    return tom("pouro", f === "south" || f === "up" ? 1 : 2);
  };
  const presa = (f, i, j, w, h) => {
    if (f === "up") return tom("pouro", 1);
    if (f === "down") return tom("pouro", 3);
    return tom("pouro", j === h - 1 ? 3 : (f === "south" ? 1 : 2));
  };
  const MX = window.CAUDA_X ?? 5.5;   // (t11: os cordões em ±5,5 pelo mapa de costas da ficha; medalhões junto)
  for (const [cx, n] of [[-MX, "d"], [0, "m"], [MX, "e"]]) {
    C("arco", [cx - 1.5, 36.6, 6.1], [3, 3, 1], disco, { nome: `costas_disco_${n}` });   // (crítico a7: 1 u mais baixo, 1 de fundo)
    C("arco", [cx - 0.8, 34.1, 6.2], [1.6, 3.5, 1.2], presa, { nome: `cauda_presa_${n}` });
  }
  return Cube.all.length;
};
"ok";
