// Taturico #007 v20 — TRONCO: a CARAPAÇA (forma dominante) em blocos que sobem e afinam (Snorlax, estilo §13b), o
// CAPUZ (a placa da frente, que cobre a nuca e faz a moldura do rosto) e a barriga de penas marrons por baixo.
// ESCALA (lei 1): 1,2 bloco × 16 × 1,25 = 24 u do chão ao alto da crista. Medidas da ficha (px/u 8,7):
//   frente: meia largura 5,1 (y 19) · 7,4 (y 17) · 8,8 (y 14,4) · 9,7 (y 12) · 10 (y 9,6); o casco desce a y ~6 nos lados;
//   perfil: o casco vai de z −8 (capuz, y 18) a z +12 (costas); a cabeça sai 3 u à frente do capuz; topo do domo y ~22.
// z negativo = frente; x positivo = lado esquerdo do bicho.
window.PARTE_corpo = function () {
  const { G } = PC, { C, R } = V;
  G("carangoco", null, [0, 0, 0]);
  G("corpo", "carangoco", [0, 8, 0]);
  // m3 (dono 05/12: "ainda dá para aprimorar todos, principalmente o carangoco"; perfil m2: a cabeça ficava enterrada no
  // capuz-caixa, o olho sumia, e o casco lia caixote listrado): 5 degraus que fecham em largura E em comprimento como o
  // oval da ficha (grade do PERFIL em u: costas z 12,5 em y 10, 9,5 em y 16, 7 em y 18, 3 em y 20; frente do alto
  // z −6,5 em y 18, −1 em y 20; FRENTE: meia largura 10 / 8,8 (y 14,4) / 7,4 (y 17) / 5,1 (y 19)). Sem caixa de capuz:
  // o degrau 3 avança até z −9 e cobre a nuca (o capuz), e a cabeça sai 7 u à frente do casco. A beira do capuz, as
  // faixas e a luz são pintadas (V.casco); zf = a frente do degrau, onde a beira do capuz passa de perfil
  const casco = (degrau, zf) => (f, x, y, z) => V.casco(x, y, z, f, degrau, zf);
  // m5 (dono 05/12: "O carangoco ainda não está legal, pode melhorar bastante"): os 5 andares finos até um pináculo
  // liam PAGODE. m6 (crítico m5, 5/10: "baú listrado", ombros quadrados; a elipse da ficha passa por ±9 em y 15, ±6,5
  // em y 18, ±3 em y 20): base ±10 (y 5–15) + miolo ±5 (y 15–18, z −10…9: o capuz da nuca) + 2 ENCOSTAS 6 × 3 × 19
  // giradas ±35° em z (a face de cima vai de (±10, 15) a (±5, 18,4); a quina de baixo fica dentro da base) + cume ±4
  // (y 18–20). Encosta girada: o pintor recebe o x, y de antes do giro; gz devolve o do mundo (luz e faixas contínuas)
  // m7 (dono 05/12: "Ele tá parecendo uma caixa"; as encostas da m6 liam telhado e a base de paredes retas, baú): a
  // ESFERA DE VOXEL do Cobblemon — 3 caixas EM CRUZ no mesmo centro (uma larga, uma comprida, uma alta) + o topo: o
  // contorno fica oitavado de frente, de lado e de cima (ovo), sem parede reta de 10 u nem telhado. Medidas da ficha
  // (frente: ±10 em y 9,6, ±8,8 em y 14,4, ±7,4 em y 17, ±5,1 em y 19; perfil: costas z 11 em y 10, 7,5 em y 18;
  // capuz z −9 em y 15–18; fundo y ~4). Faces na mesma posição piscam: a comprida ±7 (dentro da alta, ±7,5) e a larga
  // até z 7,5 (dentro da alta, z 8)
  // m8 (prancha m7: de perfil "pão comprido" — topo chato de z −9 a 8 com a quina da frente em esquadro —, de costas
  // pagode): a caixa alta fazia de miolo E de alta. Cobblemon (medido: Voltorb = 1 cubo 10³, Wooloo 13³, Torkoal 16 ×
  // 13 × 16 + aba 18 × 2 × 18) arredonda com POUCAS caixas e degraus pequenos; aqui a esfera de voxel completa: MIOLO +
  // 1 caixa por eixo (larga em x, comprida em z) + o CAPUZ, que é a caixa alta avançada até z −9 por cima da nuca (ficha
  // PERFIL: a placa da frente cobre o alto de trás da cabeça; o olho fica à mostra) + o cume. Degraus de 1,5–2,5 u.
  // Contorno (ficha → modelo): frente ±10 (y 9,6) → ±10,5 · ±8,8 (y 14,4) → ±9 · ±7,4 (y 17) → ±6,5 · ±5,1 (y 19) →
  // ±4,5; costas z 11 (y 10) → 11 · z 7,5 (y 18) → 7; capuz z −9 (y 15–18) → −9 (y 15–19). Sem faces coincidentes.
  // m8b (prancha m8: a beira laranja em pé na quina do miolo e da comprida fazia ripas de caixote em 3/4): beira só
  // no capuz (a aba); o resto da placa da frente é a faixa 1, que desce de trás do olho à perna (ficha PERFIL)
  // m9 (dono 05/12: "Faz o corpo dele em uma caixa apenas sem o aspecto de uma por cima da outra, como o gengar foi
  // adaptado"): Gengar do Cobblemon (medido) = o tronco é UM cubo 21 × 25 × 20; os espinhos são planos, olho e boca
  // pintados/placas na frente, o redondo vem da pintura. Aqui o casco é UMA caixa 21 × 17 × 18 (±10,5, y 4–21,
  // z −7…11): a cabeça sai 6 u à frente dela; capuz, faixas, arcos de costas e a luz de bola são pintura (V.casco).
  // A barriga em caixa saiu (ficaria escondida); a franja de penas marrons pende da beira da frente, entre as pernas.
  // m9b (prancha m9: caixa alta e curta, "cubo"; ficha PERFIL medida: o casco é 1,2–1,4 × mais comprido que alto e a
  // cabeça sai ~5 u dele, 7,5 com o bico): 21 × 16 × 20 (±10,5, y 5–21, z −8…12). As quinas de cada face são
  // pintadas escuras (V.casco: fora do oval da face): a bola fica desenhada dentro da caixa
  // m10: a caixa encurta 1 u atrás (19 de comprido; ficha PERFIL: costas em z ~10–11), sem tijolo comprido
  // m11 (dono 05/12: "No modelo do torkoal ficaria muito bom"; Torkoal do Cobblemon, medido: caixa 16 × 13 × 16 + ABA
  // 18 × 2 × 18 no meio da altura, 1 u para fora em volta; a pintura divide a caixa — casco em cima, corpo embaixo — e
  // a aba é a borda do casco): a caixa continua UMA (19 × 17 × 18: ±9,5, y 4–21, z −7,5…10,5), casco ferrugem de y 9
  // para cima, penas marrons da barriga embaixo (y 4–7); a aba 21 × 2 × 20 (y 7–9) é a beira do casco (ficha: o casco
  // desce a y ~6–7 nos lados e a cauda sai de baixo dele nas costas)
  C("corpo", [-9.5, 4, -7.5], [19, 17, 18], casco(true, -7.5), { nome: "casco" });
  C("corpo", [-10.5, 7, -8.5], [21, 2, 20], (f, x, y, z) => V.aba(x, y, z, f), { nome: "casco_aba" });
  C("corpo", [-6, 3, -7.6], [12, 2, 0], (f, x, y) => {
    const k = Math.floor(x + 6) % 3, j = Math.floor(5 - y);
    if (j === 0) return ["tmarrom", 2.4];
    return k === 2 ? null : ["tmarrom", k === 1 ? 2 : 3];
  }, { nome: "barriga_franja" });
  return "corpo ok";
};
