// Cocórak v70 — CABEÇA (rosto, olhos em CRUZ, bico, barbela, pálpebras) + CRISTA. Parte por parte, pela ficha:
// - rosto creme; olho ÂMBAR 3 × 3 com a pupila escura em CRUZ (quadro "OLHAR" da ficha), rente à face;
// - sobrancelha creme clara em ângulo BRAVO (ponta de dentro mais baixa), encostada no olho (branco no escuro);
// - máscara roxa: marca da testa por fora + faixa que desce do canto de fora do olho pela bochecha (moldura do rosto);
// - bico amarelo-alaranjado curvo (cima claro, ponta caída, linha da boca escura) + maxila em osso próprio;
// - barbela vermelha GRANDE em 2 lóbulos (nunca bloco central);
// - crista: 5 PENAS em plano (chama recortada), leque como na ficha; raiz escura → ponta clara.
// Cabeça 14 × 12 × 13 (y 41–53). As coordenadas abaixo são as do rosto aprovado (frente em z −16); no fim a cabeça
// inteira RECUA 8 u (frente em −8, 5 u atrás do peito, centrada sobre o corpo como a do Snorlax: correção do dono,
// 23/11). A barbela pendura da ponta do bico, na frente do colar da juba (z −13 → −11 depois do recuo).
window.PARTE_cabeca = () => {
  const { G, C, tom } = PC, K = window.K;
  G("cabeca", "pescoco", [0, 42, -7]);
  // v80 (dono): "ele não possui testa, acima dos olhos tem uma leve sobrancelha e já sobe para a crista" → a cabeça
  // perde os 2 u de cima (altura 10: o topo fica 1 u acima da sobrancelha) e fica mais curta de frente a trás (11)
  const de = [-8, 41, -16], tam = [16, 10, 11];
  const frente = (x, y) => {
    const ax = Math.abs(x), r = Math.floor(53 - y);          // r = linha a partir do topo (0..11)
    const c = Math.floor(ax);                                  // coluna a partir do meio (0..6)
    // olho 3 × 3 (colunas 2–4, linhas 5–7) com a pupila em cruz
    // OLHO PEQUENO E AFIADO (dono: "olhos pequenos e afiados mostrando imponência"): fenda âmbar de 2 linhas,
    // inclinada (desce para o lado do bico); pupila = risco vertical escuro com a cruz sugerida em laranja escuro;
    // pálpebra escura reta por cima, com a ponta de fora subindo (olhar bravo); sobrancelha creme clara acima.
    if (r === 6 && c >= 3 && c <= 5) return c === 4 ? ["kescuro", 4] : ["kamarelo", c === 5 ? 1 : 0];
    if (r === 7 && c >= 2 && c <= 4) return c === 4 ? ["kescuro", 4] : c === 3 ? ["kamarelo", 4] : ["kamarelo", 1];
    // pálpebra de cima em diagonal: canto de dentro baixo (linha 6), sobe até a ponta de fora (linha 3)
    if ((r === 6 && c === 2) || (r === 5 && c >= 3 && c <= 4) || (r === 4 && c === 5) || (r === 3 && c === 6)) return ["kescuro", 2];
    if (r === 5 && c === 5) return ["kamarelo", 1];                         // o âmbar sobe junto na ponta de fora
    // sobrancelha creme (tom 1: o tom 0 lia cinza) logo acima da pálpebra
    if ((r === 5 && c === 2) || (r === 4 && c >= 3 && c <= 4) || (r === 3 && c === 5)) return ["kcreme", 1];
    // máscara roxa em V: sai do canto de fora do olho e desce na diagonal para o bico (não "L" de lágrima)
    if ((r === 6 || r === 7) && c >= 6) return ["kroxo", 2];                // a máscara vai até a beira do rosto
    if (r === 4 && c >= 6) return ["kroxo", 2];
    if (r === 8 && c >= 5) return ["kroxo", 2];
    if (r === 9 && c >= 4 && c <= 5) return ["kroxo", 2];
    if (r === 10 && c >= 3 && c <= 4) return ["kroxo", 3];
    return null;
  };
  // perfil: a faixa roxa sai do canto do olho e corre para trás e para baixo (arte principal da ficha)
  const lado = (z, y) => {
    const t = z + 16;                                          // 0 = frente
    // OLHO DE LADO (perfil da ficha: o olho aparece de lado, logo atrás da quina da frente; antes o perfil não tinha olho)
    if (y >= 48 && y < 49 && t >= 0 && t < 3) return ["kcreme", 1];         // sobrancelha leve
    if (y >= 47 && y < 48 && t >= 0 && t < 4) return ["kescuro", 2];        // pálpebra brava por cima
    if (y >= 46 && y < 47 && t >= 0 && t < 3) return t === 1 ? ["kescuro", 4] : ["kamarelo", t === 0 ? 1 : 0];
    if (y >= 45 && y < 46 && t >= 0 && t < 3) return ["kamarelo", 1];
    // faixa roxa da máscara: sai de trás do olho e corre para trás e para baixo
    if (y >= 45 && y < 48 && t >= 3 && t < 6) return ["kroxo", 2];
    if (y >= 44 && y < 47 && t >= 6 && t < 9) return ["kroxo", 2];
    if (y >= 43 && y < 45 && t >= 9 && t < 11) return ["kroxo", 3];
    return null;
  };
  // rosto LISO (o pontilhado de transição sujava o creme): creme quente tom 2, topo 1, base 3, linha de cima 1 tom
  // mais clara (luz), costas 1 tom mais escuras
  C("cabeca", de, tam, (f, i, j, w, h) => {
    const x = de[0] + i + 0.5, y = de[1] + tam[1] - j - 0.5;
    const z = de[2] + (f === "east" ? w - 1 - i : i) + 0.5;
    const r = f === "north" ? frente(x, y) : (f === "east" || f === "west") ? lado(z, y) : null;
    if (r) return tom(...r);
    if (f === "up") return tom("kcreme", 1);
    if (f === "down") return tom("kcreme", 3);
    if (f === "south") return PC.sv("kouro", 1.2 + j * 0.1, i, j);   // nuca dourada (costas da ficha)
    return tom("kcreme", j === 0 ? 1 : 2);
  }, { nome: "cabeca" });
  // pálpebras (piscar): placas creme 3 × 3 escondidas 0,4 u atrás da face; o idle as traz 0,5 para a frente
  G("palpebras", "cabeca", [0, 47, -16]);
  for (const s of [-1, 1]) C("palpebras", [s > 0 ? 2 : -6, 45, -15.6], [4, 2, 1], (f, i, j) => tom("kcreme", j === 0 ? 0 : 1), { nome: `palpebra_${s > 0 ? "e" : "d"}` });
  // bico: base 4 × 3 × 4 + ponta caída 2 × 2 × 2 (gancho leve), maxila 3 × 1 × 3
  const bico = (f, i, j, w, h) => f === "up" ? tom("kamarelo", 0) : f === "down" ? tom("kamarelo", 3)
    : (f === "east" || f === "west") && j === h - 1 ? tom("kamarelo", 4) : tom("kamarelo", f === "north" ? 1 : 2);
  C("cabeca", [-2.5, 42, -20], [5, 3, 4], bico, { nome: "bico" });   // terço de baixo: não cobre os olhos
  C("cabeca", [-1, 41, -21], [2, 2, 2], (f, i, j, w, h) => tom("kamarelo", f === "up" ? 1 : j === h - 1 ? 3 : 2), { nome: "bico_ponta" });
  G("maxila", "cabeca", [0, 42, -16]);
  C("maxila", [-1.5, 41, -19], [3, 1, 2], (f) => tom("kamarelo", f === "up" ? 2 : 3), { nome: "maxila" });
  // barbela: 2 lóbulos grandes, arredondados pela pintura (borda de baixo mais escura, brilho em cima)
  const barb = (f, i, j, w, h) => f === "up" ? tom("kverm", 1) : f === "down" ? tom("kverm", 3)
    : tom("kverm", j === 0 ? 0.6 : j >= h - 1 ? 2.6 : 1.4);
  // v80 (dono: "a barbela está na ponta do bico causando estranheza, muito pequena"): 2 lóbulos GRANDES (3,5 × 4,8)
  // pendurados debaixo da BASE do bico (ficha de perfil: z −8 a −4 sob o bico), não na ponta
  C("cabeca", [-4, 38.2, -19], [3.5, 4.3, 4], barb, { nome: "barbela_d" });   // depois do recuo: y 41,2–45,5, livre sobre o peito (y 40)
  C("cabeca", [0.5, 38.2, -19], [3.5, 4.3, 4], barb, { nome: "barbela_e" });

  // CRISTA EM PENAS (dono: "prefiro a crista em penas do que em blocos"; Estudo 7: crista = leque de planos
  // recortados, 1 plano = 1 pena, sem contorno). 5 penas de chama em leque como na ficha: a do meio maior e jogada
  // para trás, 2 de cada lado abrindo. Cada pena = 2 planos cruzados (de frente e de perfil), para ler de todo lado.
  // Pintura: raiz vermelho escuro → ponta vermelho claro, recorte em pixel (Des.lingua, perfil "chama").
  G("crista", "cabeca", [0, 53, -9]);
  const chama = (w, h, base) => {
    const d = new PC.Des(w, h);
    d.lingua([w / 2, h - 0.2], [w / 2, 0.3], w * 0.98, { rampa: "kverm", tons: [base + 1.2, base + 0.6, base, base - 0.4].map(v => Math.max(0, Math.min(4, v))), perfil: "folha", cobre: 0.45, sombra: 1, borda: 0.5 });
    return d.pintor();
  };
  // [x da raiz, giro para o lado (z), inclinação para trás (x), altura, largura de frente, fundo de perfil, tom-base]
  // revisor (23/11): a crista inclinava para a FRENTE (rx + leva o topo para −z) e lia topete; a ficha varre para trás.
  // Planos de frente com rx negativo; planos de perfil sem rx, com a varrida PINTADA em curva.
  const chamaPerfil = (fd, h, base) => {
    const d = new PC.Des(fd, h);
    d.lingua([fd * 0.55, h - 0.2], [fd * 0.10, 0.3], fd * 0.80, { rampa: "kverm",
      tons: [base + 1.2, base + 0.6, base, base - 0.4].map(v => Math.max(0, Math.min(4, v))),
      perfil: "chama", ctrl: [fd * 0.50, h * 0.30], cobre: 0.45, sombra: 1, borda: 0.5 });
    return d.pintor();
  };
  const PENAS = [[0, 0, -35, 15, 9, 13, 0.2], [3, 27, -25, 13, 8, 11, 0.6], [-3, -27, -25, 13, 8, 11, 0.6]];   // 2ª receita do revisor
  // v80: as 3 penas são desenhadas pela ficha projetada (abaixo, depois do recuo)
  // RECUO: a cabeça inteira (com bico, barbela, pálpebras e crista) vai 8 u para trás
  // v80: a cabeça sobe 2 u (ficha: rosto em y ≈ 44–56) e recua 8 u
  const mover = (g, dy, dz) => { g.origin[1] += dy; g.origin[2] += dz; g.children.forEach(ch => { if (ch instanceof Group) mover(ch, dy, dz); else { ch.from[1] += dy; ch.to[1] += dy; ch.origin[1] += dy; ch.from[2] += dz; ch.to[2] += dz; ch.origin[2] += dz; } }); };
  mover(Group.all.find(g => g.name === "cabeca"), 3, 5);   // assenta na gola do tronco novo: y 44–54, frente em z −11
  // (v80: o capuz saiu; a gola da parte_juba sobe em volta do rosto)
  // CRISTA (v80, coordenadas finais): as 3 penas de chama da ficha em 2 planos cruzados, cada um recortado pela silhueta
  // da própria ficha (Estudo 7: crista = planos; Estudo 12: desenho copiado da arte). Ficha: de frente vai de x −15 a 13
  // (y 51–66); de perfil nasce no alto de trás da cabeça e varre para trás de z −13 a 16. Só o vermelho; o resto some.
  const cristaProj = (vista) => K.proj({ vista, so: ["kverm"], transparente: true, semLuz: true, desloca: [0, 0, 6] });
  const pf = cristaProj("frente"), pp = cristaProj("perfil");
  const cf = C("crista", [-16, 52, -5], [32, 16, 0], pf, { nome: "crista_frente" }); pf.cubo = cf; pf.de = [-16, 52, -5]; pf.tam = [32, 16, 0];
  const cp = C("crista", [0, 52, -19], [0, 16, 30], pp, { nome: "crista_perfil" }); pp.cubo = cp; pp.de = [0, 52, -19]; pp.tam = [0, 16, 30];
  return Cube.all.length;
};
"ok";
