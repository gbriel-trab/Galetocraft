// Cocórak v80 — ASAS (23/11, refeitas). Dono: "está difícil de ver elas de frente; na imagem original elas fazem um
// formato de C, vêm um pouco da parte da frente do ombro descendo em C pelo torso". Depois: "ainda parece uma extensão
// do tronco dele, pode fazer ela começar mais alto e terminar mais baixo".
// Medido na ficha (grade em unidades, as 4 vistas — revisao/asas_analise.png):
// - FRENTE: crescente "(" colado no corpo — beira de dentro |x| 14 → 17 → 15, beira de fora 20 → 27 → 20; até 10 u para
//   fora da barriga (±17): é por isso que se vê de frente.
// - PERFIL: folha grande no lado do corpo; a beira da frente é um C e as pontas varrem para trás e para baixo.
// - COSTAS: o mesmo crescente; 3/4 da arte: abraça a barriga redonda, pontas para baixo e para trás.
// Construção (Estudo 12b: massa fofa = corrente de caixas que gira): 3 elos por asa, cada um no seu osso, em T na
// geometria; o idle fecha a corrente em C — o ombro em pé e fino colado no corpo, o meio abre 4° para fora (a barriga
// da asa, até ±26) e a ponta volta 25° para dentro, junto da coxa, varrendo 22° para trás.
// Para não ler "extensão do tronco" (Snorlax: os MEMBROS fazem a silhueta): a asa passa do tronco em cima e embaixo —
// nasce em y 41 (junto da juba, acima do peito) e as primárias descem até y ~8 (abaixo da barriga, y 13) —, tem beira
// escura onde encosta no corpo e na beira da frente (separa da barriga sem contorno preto) e as pontas das penas são
// creme claro como na ficha. Pintura = ficha projetada.
window.PARTE_asas = () => {
  const { G, C, tom } = PC, K = window.K;
  // [osso, comprimento (vira altura), espessura (vira largura para fora), z0, fundo, sobreposição na junta]
  // o ombro nasce na FRENTE do ombro (z −10, junto da juba); o meio recua para −6 e a ponta para −2 e varre para trás
  // bate de frente com a ficha (23/11): o ombro estava largo e quadrado (±25 já em y 42, "ombreira"); na ficha a asa é
  // ESTREITA no ombro (±20), alarga até ±27 no meio e volta — o ombro agora é fino (6) e desce 20° para fora
  // 2º bate de frente: inclinado 20° para fora o ombro abria um VÃO contra o corpo (de frente lia braço dobrado de
  // "fortão"); agora o ombro fica em pé e fino (5,5, colado no corpo), e o meio sobe 4 u por trás dele (sobreposição)
  // e abre a barriga da asa até ±26 — o degrau em y ~38 é o mesmo alargamento rápido que a ficha tem debaixo da juba
  // dono (23/11): "as asas estão flutuando um pouco; deixe levemente à frente do peitoral; estão muito largas" — a face
  // de dentro ficava AO LADO do peito (|x| 15,5 contra ±15) e a frente 3–7 u atrás dele. Agora a asa nasce DENTRO do
  // corpo (|x| 13, encaixada no peito), a frente vem 1 u à frente do peitoral (ombro z −14, meio −13,5: cobre a quina
  // do peito, como na ficha de frente) e a barriga da asa vai só até ±22 (era ±26)
  // (antes: a ponta voltava para dentro em |x| 9–15 e atravessava a perna; foi para trás da coxa, z 5–19)
  // dono (23/11): "na imagem 2d a asa é mais GROSSA EMBAIXO e afina em cima junto aos ombros, já na 3d é o contrário".
  // Medido: o ombro tinha 21 de fundo e o meio 30 (topo largo) e a ponta só 14, voltando para dentro (fundo fino). Na
  // ficha a asa é uma GOTA pendurada: estreita no ombro (debaixo da juba) e cheia embaixo, onde estão as primárias.
  // Agora cresce de cima para baixo nas duas vistas: espessura 5 → 8 → 9,5 (de frente) e fundo 12 → 26 → 28 (de
  // perfil). O meio abre 18° para fora e a ponta fica quase em pé POR FORA da coxa (face de dentro em |x| ~17,
  // encostada nela): a parte mais cheia da asa embaixo, sem atravessar a perna. O ombro segue na frente do ombro (z −14).
  // dono (23/11): "ficou parecendo BRAÇOS, asas têm que ser mais finas". Espessura de 5–9,5 para fora + corrente dobrada
  // (cotovelo) = braço. Agora a asa é FINA e DEITADA no lado do corpo (Cobblemon: asa dobrada = caixa fina rente ao
  // corpo): 2,5 → 3,5 → 4,5 para fora (cresce para baixo), os 3 elos em pé, cada um com a face de dentro rente à
  // superfície do corpo naquela altura (dy: o peito é ±15, a barriga e a coxa ±17). A gota fica de PERFIL: fundo
  // 12 → 24 → 24 (estreita no ombro, cheia embaixo).
  // [osso, comprimento, espessura, z0, fundo, sobreposição, dy (desvio para fora da face de dentro)]
  // (dono: "sim, faça isso" — a barriga da asa (meio) 1,5 u mais larga, 3,5 → 5, para ter presença de frente)
  // dono (23/11): "essa PÁ no final da ponta das asas está feia, e pode engrossar elas bem levemente". O elo de baixo
  // era um bloco retangular de 24 de fundo saindo embaixo (lia pá). Agora: ombro 3 e meio 5,5 de espessura (mais
  // grossos de leve), o meio desce até y 18, e a ponta da asa são as PRIMÁRIAS — um leque de 5 penas compridas e
  // pontudas que varrem para baixo e para trás (ficha de perfil), em plano no osso da ponta (balança no idle); o idle abre
  // o leque 10° para fora atrás (rx 10): de quina sumia de frente; com 15° lia vassoura.
  // asas ABERTAS (dono, 23/11: "me mostre com as asas abertas como no Cobblemon" → "faça"): o desvio dy do meio (+2, para
  // encostar no corpo fechada) virava um degrau de 2 u com a asa aberta. Agora os elos são alinhados na peça (dy 0) e a
  // asa encosta no corpo pela POSE (idle/walk: o meio abre 10° para fora); aberta (briga) é uma asa contínua.
  const SEG = [["", 9, 3, -14, 19, 0, 0], ["meio", 14, 5.5, -12, 24, 3, 0]];   // ombro até z 5 (era −2): de perfil o dente atrás do ombro caiu de 14 para 7
  const Y = 41, X0 = 14.5, ZP = 0;   // ombro (pivô) rente ao peito (±15)
  // beira da asa (na coordenada da face, geometria em T: espessura em y, de dentro para fora): face de dentro (contra o
  // corpo) em sombra; de frente e de costas a linha de dentro 1,5 tom mais escura
  const borda = (f, i, j, w, h) => {
    if (f === "down") return 1.5;
    if ((f === "north" || f === "south") && j === h - 1) return 1.5;
    return 0;
  };
  // pontas das penas da beira de trás (Estudo 7/12b: plano só no contorno): dente de serra; raiz dourada, ponta creme
  const serra = (u, alt, P, H) => { const k = (((u - 0.3) % P) + P) % P / P; return alt <= H * Math.pow(k, 0.8) + 0.3; };
  const cor = (alt, H) => alt > H - 1.5 ? tom("kcreme", 1) : alt > H - 3 ? tom("kouro", 1) : tom("kouro", 2);
  // primárias: [centro em z na raiz, comprimento]
  // (1ª versão: raiz em z −6..24, atrás do meio (−12..12), e penas finas com vão = leque descolado e ancinho) — agora a
  // raiz cobre o fundo do meio, as penas são largas e se sobrepõem na raiz, separando só nas pontas; a do meio é a maior
  const PRIM = [[-9, 10], [-4.5, 12.5], [0, 14], [4.5, 13.5], [9, 11]], ZP0 = -12, ZPD = 32, DESCE = 14, CORRE = 0.5, LARG = 3.2;
  // primárias: [centro em z na raiz, comprimento]; cada pena afina até a ponta e corre 0,75 para trás a cada 1 que desce
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    let x = X0, pai = "corpo", dyM = 0, TM = 0;
    for (const [nome, L, T, z0, D, sob, dy] of SEG) {
      const osso = nome ? `asa_${l}_${nome}` : `asa_${l}`;
      G(osso, pai, [s * x, Y, ZP]);
      const x0 = x - sob, comp = L + sob, ax = s > 0 ? x0 : -(x0 + comp);
      // penas em camadas pintadas (K.penasTom): cobertas 8 × 10, só a linha de sombra em V debaixo de cada ponta
      K.CP(osso, [ax, Y + dy, z0], [comp, T, D], { borda, tom: K.penasTom({ y0: 42, fl: 10, fw: 8 }), volume: K.OVO_CORPO }, { nome: osso });
      // PLUMAGEM DA BEIRA DE FORA (dono, 23/11: "faça a plumagem, bem feita"): na ficha de frente a beira de fora da asa
      // termina em pontas de pena apontando para baixo. Plano RENTE à face da frente do elo do meio (nunca no meio da
      // espessura: lá ele aparecia de quina, de perfil, como risco claro), passando 3 u da face de fora; dente de serra
      // que sobe para o fim do elo e cai seco; raiz dourada, ponta creme, no volume do corpo
      if (nome === "meio") {
        const pfora = K.proj({ so: ["kouro", "kcreme"], rampa: "kouro", base: 1.5, volume: K.OVO_CORPO });
        const deP = [ax, Y + dy + T - 0.5, z0 - 0.05], tamP = [comp, 5, 0];
        const cp = C(osso, deP, tamP, (f, i, j, w, h) => {
          const u = s > 0 ? i + 0.5 : w - i - 0.5, alt = h - j - 0.5;
          // poucas penas grandes (ficha: ~4 por lado): passo 6,5, 4,3 de altura (passo 4,6 lia franja desgrenhada)
          if (u < 2 || !serra(u - 2, alt, 6.5, 4.3)) return null;
          return alt > 3.2 ? tom("kouro", 0) : pfora(f, i, j, w, h);   // ponta no dourado mais claro (creme lia fio claro de quina, de perfil)
        }, { nome: `${osso}_penas_fora` });
        pfora.cubo = cp; pfora.de = deP; pfora.tam = tamP;
      }
      // beira de TRÁS (lê de perfil e no 3/4): plano deitado no T (em pé na pose, paralelo ao lado do corpo), no meio
      // da espessura, 4 u atrás da face de trás
      C(osso, [ax, Y + dy + T / 2, z0 + D - 0.5], [comp, 0, 4.5], (f, i, j, w, h) => {
        const u = s > 0 ? i + 0.5 : w - i - 0.5, alt = j + 0.5;
        return serra(u + alt * 0.5, alt, 4, 4) ? cor(alt, 4) : null;
      }, { nome: `${osso}_tras` });
      x += L; pai = osso; dyM = dy; TM = T;
    }
    // PRIMÁRIAS (leque no osso da ponta, na ponta do meio). Fechada a asa, o leque fica RECOLHIDO (escala 0 no idle e no
    // walk — o dono mandou tirar as "penas sobrando embaixo"); na briga a asa abre e o leque se espalha na ponta, como as
    // primárias das aves do Cobblemon: envergadura ~1,6 × a largura do corpo. Plano deitado no T, no meio da espessura do
    // meio, 1,5 u por dentro dele e 14 além; 5 penas largas que afinam e correm 0,5 para trás a cada 1 que avançam
    const osso = `asa_${l}_ponta`;
    G(osso, pai, [s * x, Y, ZP]);
    // dono: "as plumas estão flutuando" — o leque ficava no MEIO da espessura do meio (5,5): visto de cima, de lado ou
    // por baixo era uma folha solta, 2,75 u abaixo da face da asa, e na briga ainda batia defasado e descia mais que a asa.
    // Agora o leque fica RENTE à face de cima da asa aberta (a face de fora quando fechada), com a raiz 4 u para dentro
    // do meio, e não bate sozinho: segue a asa (a face de cima da asa continua no leque sem degrau)
    C(osso, [s > 0 ? x - 4 : -(x + DESCE), Y + dyM + TM - 0.05, ZP0], [DESCE + 4, 0, ZPD], (f, i, j, w, h) => {
      // (dono: "inverta o leque literalmente, a parte reta nas asas e a parte afiada para fora": na face de cima deste
      // plano o i corre ao contrário do x da peça — a raiz reta saía na PONTA e as pontas afiadas encostavam na asa, por
      // isso o leque parecia solto. Agora a raiz reta fica presa na asa e as pontas apontam para fora)
      const desce = (s > 0 ? w - i - 0.5 : i + 0.5) - 4, z = ZP0 + j + 0.5;
      if (desce < 0.6) return z <= 12 ? tom("kouro", 2) : null;      // raiz presa no fim do meio (fundo do meio: z −12..12)
      for (const [zc, Lk] of PRIM) {
        if (desce > Lk) continue;
        const c = zc + CORRE * desce, hw = LARG * Math.pow(Math.max(0, 1 - desce / Lk), 0.6);
        if (Math.abs(z - c) > hw) continue;
        if (desce > Lk - 2.5) return tom("kcreme", 1);                          // ponta clara
        return tom("kouro", z < c ? 1 : 2);                                     // metade da frente pega luz
      }
      return null;
    }, { nome: `${osso}_primarias` });
  }
  return Cube.all.length;
};
"ok";
