// Cocórvolt #006 v20 — PESCOÇO, GOLA e CABEÇA (rosto frontal, olhos azuis brilhando debaixo da aba).
// Cabeça: 1 caixa de massa 9 × 9 × 11 (o último 1 u é a nuca escura, rente ao pescoço). Perfil da ficha: o bico fica ~2,5 u atrás da frente do medalhão (z −9) —
// crítico 03/12: a cabeça estava 2 u recuada demais (DZ = −2 leva cabeça, chapéu e talismãs para a frente).
window.PARTE_cabeca = function () {
  const { G } = PC, { C, face } = V;
  const DZ = -2;
  G("pescoco", "peito", [0, 30, 1]);
  G("cabeca", "pescoco", [0, 35, 5 + DZ]);
  // a maxila abre pela dobra de trás (rente à cara, na altura da boca); as barbelas penduram da base do bico
  G("maxila", "cabeca", [0, 38, DZ]);
  G("barbela", "cabeca", [0, 37, -2 + DZ]);
  // pálpebras (partes.md §2): 1 caixa por olho, ESCONDIDA 0,05 u dentro da quina da cabeça; a piscada e a pálpebra
  // brava da rinha a trazem 0,1 para fora (cobre o olho de frente e de lado)
  G("palpebra_e", "cabeca", [3, 42, DZ]);
  G("palpebra_d", "cabeca", [-3, 42, DZ]);

  // A GOLA da frente é PINTADA (partes.md §5, 2ª opção): 5 pontas lavanda dentro do V do manto (parte_corpo). O plano
  // inclinado da v1 lia um fio de perfil e uma "gravata" de frente.
  // pescoço LAVANDA (a gola da ficha, #b0a0c0), da garganta (z −3, 1 u à frente da cara) à nuca (z 9: a nuca da ficha
  // passa um pouco atrás da cabeça e esconde a raiz do plano da nuca). De lado: lavanda na frente, roxo atrás.
  // 10 × 9 × 12 a partir de y 27 (crítico 03/12, 4ª passada: com 6 de altura em y 30 abria um vão branco em cunha de
  // perfil entre o alto do peito girado — y 30,7 na frente, 27,4 atrás — e a cabeça)
  // (o alto fica no roxo escuro: na sombra da aba, o lavanda claro de cima contornava a caixa com um fio claro no 3/4 de
  // costas e no perfil — crítico 03/12, 5ª passada; as costas, atrás do plano da juba, no fundo dela)
  C("pescoco", [-5, 27, -3], [10, 9, 12], (f, x, y, z) => {
    if (f === "south") return V.nucaCostas(x, y);
    if (f === "up") return ["vroxo", 3];
    // q4 (crítico q3: sob a barbela sobrava 1 tx de garganta no tom da cara): a fileira y 31–32 no claro da gola, com 2
    // pontas subindo ao lado da barbela (|x| 3–4,5 até y 33) — o colar de penas claras da ficha FRENTE
    if (f === "north" && (y < 32 || (Math.abs(x) > 3 && Math.abs(x) < 4.5 && y < 33))) return ["vlavanda", 0];
    if (f === "north") return V.gola(x, y) || ["vlavanda", 1];      // a gola é um desenho só (parte_tinta)
    if ((f === "east" || f === "west") && z > 4) return ["vroxo", 2];
    return face("vlavanda", 2)(f);
  }, { nome: "pescoco_massa" });
  // gola dos lados: tufo lavanda com a ponta para BAIXO, raiz na quina da frente do pescoço (|x| 5, z −2,5) e 60° para
  // trás: de perfil cobre a frente do pescoço de y 29 a 37, caindo sobre o peito (crítico 03/12, 4ª passada: a 25° ficava
  // de quina e de perfil a gola eram 2 fios). y 29–37, 1 pena de 3 tx (colunas 1–3, a ponta na do meio até y 29) e por
  // cima a fileira de cima desencontrada
  // A face de TRÁS dos planos de pena do pescoço e da cara (gola, bochecha) — a que se vê de costas, dos lados do pescoço —
  // vai no roxo da juba (rampa da cauda, 0,8 abaixo): na ficha COSTAS, ali aparecem as pontas roxas da juba; em lavanda
  // liam 2 orelhas claras debaixo da aba
  const costas = (f, r) => (r && f === "south" && r[0] !== "vcauda" ? ["vcauda", Math.min(3.9, r[1] + 0.8)] : r);
  for (const s of [1, -1]) {
    const de = s > 0 ? [5, 29, -2.5] : [-9, 29, -2.5];
    C("pescoco", de, [4, 8, 0], (f, x, y) => costas(f, (() => {
      const i = Math.floor(Math.abs(x) - 5), fundo = i === 2 ? 29 : 30;
      if (y > 37 - i * 0.8) return null;                                // estreita em cima, junto da bochecha
      if (i > 0 && y < fundo) return null;
      if ((i === 1 || i === 3) && y < 31) return ["vlavanda", 3];       // o fundo entre as penas
      if (i === 3 && y >= 33 && y < 34) return ["vlavanda", 2.6];       // beira da fileira de cima
      return ["vlavanda", i === 2 || y > 33 ? 1.2 : 1.8];
    })()), { nome: s > 0 ? "gola_e" : "gola_d", rot: V.R(0, -s * 60, 0), pivo: [s * 5, 32, -2.5] });
  }
  // JUBA (rodada n1, 04/12 — o dono: "De costas ainda tem que melhorar, principalmente em relação as penas da nuca, que
  // estão como um plano reto e não parece parte dele"). Era 1 plano de 19 u a prumo atrás da cabeça e do pescoço: de
  // costas uma placa, de perfil um fio. Na ficha a juba são penas pontudas que NASCEM em volta da nuca, debaixo da aba,
  // e abrem para fora e para baixo (COSTAS: |x| 5 em y 36 → |x| 9,5 em y 28; PERFIL: as pontas saem atrás da cabeça até
  // z ~12,5 em y 34). Agora é um leque de penas em 2 fileiras, cada plano com a raiz encostada na cabeça ou no pescoço e a
  // ponta para fora (como os painéis do chapéu): a de cima no osso da cabeça (folhas claras, por cima), a de baixo no do
  // pescoço (a massa escura, por baixo e mais aberta). A cauda sobe colada às costas (frente dela, medida no parado:
  // z 9,0 em y 29, 10,7 em y 32, 13,5 em y 34): o plano de trás de baixo para em y 32 e o miolo abaixo dele (y 28–32,
  // entre as penas da cauda) é a face de trás do pescoço, pintada com as pontas da mesma juba (V.nucaCostas)
  // Medidas: a aba passa por baixo em y 46 (z 9) a 40 (z 15) — sobra lugar debaixo dela; a cauda, no parado, chega a
  // z 9,0 em y 29, 10,7 em y 32 e 13,5 em y 34, entre |x| 1 e ~5 (os 2 pares de planos). Por isso a fileira de baixo
  // abre para os LADOS (fora da cauda); atrás da cabeça, acima da cauda, a de cima.
  // P = raiz (o pivô), phi = para onde a pena olha (0 = para trás), T = quanto a ponta abre para fora.
  // penas: [encurta, tom] de trás para a frente; passo: o quanto cada coluna da pena (de trás para a frente) para antes
  // (a ponta em V, ou inclinada para trás); corte(u): linhas vazias no alto da coluna u (contada de trás)
  const JUBA = (osso, nome, P, phi, penas, L, T, passo, corte, per = 3, pintor = V.jubaPena) => {
    const larg = penas.length * per - (per === 4 ? 1 : 0), x0 = P[0] - larg / 2;   // per 4: 1 tx de vão entre as folhas
    const pn = phi < 0 ? penas.slice().reverse() : penas, ps = phi < 0 ? passo.slice().reverse() : passo;
    C(osso, [x0, P[1] - L, P[2]], [larg, L, 0], (f, x, y) => {
      const u = Math.floor(x - x0);
      return pintor(f, u, Math.floor(P[1] - y), L, pn, ps, corte ? corte(phi < 0 ? larg - 1 - u : u) : 0, per, phi < 0);
    }, { nome, rot: V.R(-T, phi, 0), pivo: P });
  };
  // FILEIRA DE CIMA (osso da cabeça; y do script = mundo + 1). Atrás: as 3 folhas da ficha COSTAS com 1 tx de vão entre
  // elas (a do meio, a lança, a única clara e 2 linhas mais comprida), da raiz em y 42,5 (debaixo da aba) às pontas em y 34, z 12,2 (0,7 acima
  // da cauda). Dos lados: a cunha escura da ficha PERFIL, com a frente enfiada no lado da cabeça e a ponta de trás
  // abrindo para fora (phi 115: vista de cima, as 2 cunhas fazem um V atrás da nuca; de costas a ponta sai ~2 u da linha
  // do pescoço — crítico n5), de z 4,4 a 12,6 — o alto de trás
  // cortado em rampa (a aba), as pontas inclinadas para trás, a pena da frente curta (não desce sobre a bochecha)
  // t9 (crítico t5/v8: as folhas de 3 tx liam RISCOS; a ficha COSTAS tem pétalas largas em 2 fileiras): as 3 penas de
  // cada plano viram PÉTALAS de 5 tx (V.petala) — em cima 3 (x −7,5…7,5; a aba ainda passa 1,2 u acima da quina, medido
  // por raio: y 44 em x 7,5), a lança do meio no claro e a mais comprida; dos lados 2; no pescoço 1 de 6 tx
  JUBA("cabeca", "juba_cima", [0, 43.5, 9.1], 0, [[9, 2], [9, 2], [9, 2], [9, 2], [9, 2]], 10, 20, [0, 0, 0], null, 3, V.petalaCima);   // t10b: 5 pétalas de 3 tx (V.petalaCima). Linha v no parado, medida por raio de costas: v5 y 38 (a 1ª abaixo da aba), v7 36, v8 35, v9 34,2 (já atrás do alto da cauda em |x| 3), v11 31,8 — as 5 com a ponta na v9 (a lança até a v11 ficava atrás do alto da cauda: não aparecia)   // e4: vão contínuo (V.folhaCima); rodada do 9 (crítico e4): as 3 folhas no tom claro, separadas só pelo vão escuro; n9g (crítico): com as 3 no claro as cabeças faziam uma faixa debaixo da aba (um T com a lança) — os lados no 2 com a nervura no 1, só a lança clara inteira
  for (const s of [1, -1]) JUBA("cabeca", s > 0 ? "juba_lado_e" : "juba_lado_d", [s * 5.2, 41.5, 8.5], s * 115,
    [[1, 2, -1], [3, 3, -1]], 8, 12, [0, 1, 2], (ub) => Math.max(0, 3 - ub), 5, V.petala);   // a de trás 1 linha mais curta: na briga a
  // cabeça desce e a ponta dela tocava a pena de cima da cauda, que abre para o lado (x 8,4, y 30,4)
  // FILEIRA DE BAIXO (osso do pescoço): nas quinas de trás do pescoço, as penas que descem abrindo até o ombro (|x| 8,6
  // em y 29,7; a asa para em y 27). Atrás não há plano (n3: a faixa de pontas atravessava como uma barra): o miolo é a
  // face de trás do pescoço, pintada (V.nucaCostas), entre as penas da cauda. Na briga o pescoço vai à frente e a pena
  // de cima da cauda abre para o lado: passava pelas pontas de trás em y 28–29, z 5 — as 2 penas param em y ~31
  for (const s of [1, -1]) JUBA("pescoco", s > 0 ? "juba_e" : "juba_d", [s * 4.79, 36, 5.14], s * 70,
    [[2, 2, -1]], 7, 25, [1, 0, 1], null, 6, V.petala);
  // t10, DESCARTADO (lei 10): 1 "gola de trás" por lado (raiz na quina de trás do pescoço, aberta 30° até |x| 9,3,
  // alto em rampa debaixo da aba). De costas virava 2 tiras escuras ao lado da nuca (antolhos), no jogo não aparecia;
  // a 45° tapava metade dos talismãs. A nuca de costas fica só com a pintura (pétalas de V.petala até a ponta).

  // cabeça. Cor da ficha: testa e meio da cara cinza-roxo médio (#62587b–#6d5972 → vroxo 0–1), bochecha e garganta
  // malva (#a3889d–#b299a9), escuro só na sombra da aba e no V do olho.
  // OLHO 3 × 2 tx na frente, indo até a quina (|x| 2–4), e 2 × 2 no lado, rente à quina: em cima [V escuro, branco,
  // azul], embaixo [branco, branco, azul] — o canto de dentro cortado é a cara brava. Brilha (glowmask pela rampa vluz).
  // (11 de fundo, até z 9, rente às costas do pescoço: ver a juba acima)
  C("cabeca", [-4.5, 35, DZ], [9, 9, 11], (f, x, y, z) => {
    if (f === "north") {
      const ax = Math.abs(x);
      // o branco segue contínuo pela quina para o lado. Em cima [V escuro, branco, branco], embaixo [branco, branco,
      // azul]: o azul no canto de FORA de baixo emenda no azul do lado e o branco desce para o bico — a fenda brava da
      // ficha (crítico 03/12, 3ª passada: com o azul no canto de dentro lia pupila olhando o bico, vesgo)
      if (y > 40 && y < 42 && ax > 1.5) {
        // (d5, 04/12: a ficha mede o miolo do olho CIANO-CLARO (#c8f5fe, #a7dcfc) num halo azul (#5e87dc), branco puro só
        // 2–6 % — com o olho todo branco, de longe lia "olho branco" e não "olho azul brilhando", traço nº 2 da ficha):
        // o miolo no vluz 1, o branco quente só no tx do meio de baixo, o azul no canto de fora
        // r-olho (crítico o8, dono "a maior nota possível"): o olho ELÉTRICO da ficha é branco-quente no meio com halo azul
        // forte — com o miolo vluz 1/2 lia azul-céu pálido. 4 dos 6 tx brancos, o canto de fora de baixo e 1 tx de halo
        // embaixo no azul saturado da borda do chapéu (vluz 3; o azul-céu vluz 2 fica só nas faíscas). Mesmo tamanho
        if (y > 41) return ax < 2.5 ? ["vroxo", 4] : ["vluz", 0];
        return ["vluz", ax > 3.5 ? 3 : 0];
      }
      // o halo, 1 tx debaixo das 2 colunas de DENTRO (e2, crítico e1: da largura toda lia barra reta; assim o azul segue
      // a inclinação do branco)
      if (y > 39 && y < 40 && ax > 1.5 && ax < 3.5) return ["vluz", 3];
      // testa (ficha FRENTE; crítico, r9): o MIOLO de 3 tx no cinza-roxo da folha nº 34 (#62587b–#6d5972), descendo em
      // ponta até o bico; escuro só na sobrancelha (o V em cima de cada olho) e na fileira da sombra da aba (com a faixa
      // escura de lado a lado lia viseira)
      if (y > 42) return ax < 1.5 ? ["vroxo", y > 43 ? 1 : 0] : ["vroxo", 4];
      // bochecha e garganta malva logo abaixo do olho (com a linha y 39–40 roxa, lia olheira: na ficha o escuro fica
      // EM CIMA do olho)
      if (y < 40) return ["vmalva", y < 37 ? 2.4 : 1.6];
      return ["vroxo", y > 41 && ax < 0.5 ? 0 : 1];                 // a ponta do miolo, entre os olhos (atrás do bico)
    }
    if (f === "east" || f === "west") {
      const zf = z - DZ;                                            // 0 na quina da frente
      // e2 (crítico e1: de perfil, 1 ponto branco com 3 linhas azuis em coluna embaixo lia LÁGRIMA): 2 linhas só — em cima
      // o branco na quina e o azul atrás dele (o brilho vai para trás, para as faíscas), embaixo só a quina azul
      if (y > 41 && y < 42 && zf < 2) return ["vluz", zf < 1 ? 0 : 3];
      if (y > 40 && y < 41 && zf < 1) return ["vluz", 3];
      if (y > 42 && zf < 3) return ["vroxo", 4];                    // sobrancelha
      // ficha PERFIL: o lado da cara é MALVA CLARO da bochecha até a altura do olho, atrás dele (u 9–14); a sombra da
      // aba (y > 42) e a nuca (atrás de zf 7) no roxo. Com o lado roxo, de perfil a cara lia um buraco escuro
      if (y < 42 && zf < 7) return ["vmalva", zf > 5 || y < 37 ? 2.2 : 1.4];
      return ["vroxo", y > 42 ? 3 : 2];
    }
    if (f === "down") return ["vmalva", 3];
    // costas atrás do plano da juba; o alto, na sombra da aba, escuro (sem fio claro em volta da caixa)
    // n9 (crítico n9e: de costas a face de trás escura, junto com a do pescoço, lia CAPUZ; na ficha COSTAS é um leque de
    // lanças claras caindo da aba): as 3 lanças do plano de cima continuam aqui, nas mesmas colunas (vãos em |x| 1,5–2,5):
    // a do meio 3 tx no 1 com a nervura de 1 tx no 0, as dos lados 2 tx no 2, e os 2 vãos de 1 tx escuros (3: com o 4
    // encostado no 1 o salto de luz passava do alvo da régua, 22,7) de cima a baixo
    if (f === "south") return ["vcauda", [2, 2, 3, 1, 0, 1, 3, 2, 2][Math.min(8, Math.max(0, Math.floor(x + 4.5)))]];
    if (f === "up") return ["vroxo", 3];
    return face("vroxo", 2)(f);
  }, { nome: "cabeca_massa" });
  // BICO com GANCHO (ficha: de frente um triângulo com a ponta para baixo; de perfil a crista curva e a ponta cai em
  // gancho). Receita do Cocórion oficial (partes.md §3): a base 3 × 3 × 2 presa na cara (y 38–41) e o gancho 2 × 3 × 3
  // GIRADO 27,5° no topo da base, a ponta caindo na frente da maxila: o cúlmen desce curvo e a ponta (y ~37, z ~−4,3)
  // volta para baixo e para trás — como a ficha PERFIL (ponta em u 17,3 = z −4,8, y 37,3). De frente afina de 3 para 2
  // até y 37 (ficha y 36,5–40). Com o gancho em pé na frente da base (2 × 3 × 1) o 3/4 lia "pilha de caixas". De lado, o
  // amarelo-ALARANJADO (vlado): o amarelo de matiz 46° vezes a luz do lado lia OLIVA (crítico 03/12, 4ª e 5ª passadas).
  // Antes: 1 caixa 3 × 3 × 4 = "bico de dado" (crítico, 6ª e 7ª passadas)
  C("cabeca", [-1.5, 38, -2 + DZ], [3, 3, 2], (f, x, y, z) => {
    if (f === "east" || f === "west") return ["vlado", y < 39 ? 3 : y < 40 ? 1.6 : 1];   // rodada do 8: 1 tx escuro embaixo (a linha da boca)
    if (f === "up") return ["vouro", 0];
    if (f === "down") return ["vouro", 3];
    return ["vouro", y > 40 ? 0.6 : 1.4];                            // a frente da base (acima do gancho)
  }, { nome: "bico" });
  // (crítico, r9: com 2 u de largura, de frente lia "tampa de caneta"; agora 3 × 3 × 3 e o TRIÂNGULO da ficha FRENTE
  // pintado na frente: em cima ouro, no meio [sombra, ouro, sombra], embaixo [laranja-escuro, ouro, laranja-escuro]. O
  // lado no ouro de lado (vlado 1; o 2–3 saía marrom na foto), só o último tx da ponta no laranja-escuro)
  // rodada do 8, e4 (crítico e3: de perfil a ponta SUBIA para a frente — o giro de +27,5° em volta do alto de TRÁS
  // erguia a quina da frente; na ficha PERFIL o bico cai em gancho sobre a barbela): a ponta 2 × 3 × 2 NA FRENTE da
  // base (z −6…−4), pivô no alto da frente da base, girada 30° com a frente DESCENDO. De perfil: o cúlmen desce do alto
  // da base para a frente e a ponta volta para baixo e para trás (y 37,4, abaixo da linha de baixo da base)
  C("cabeca", [-1, 38, -4 + DZ], [2, 3, 2], (f, x, y, z) => {
    if (f === "east" || f === "west") return y < 39 && z < -5 + DZ ? ["vlado", 3] : ["vlado", 1];   // só o tx de baixo da ponta escuro
    if (f === "down") return ["vlado", 3];
    if (f === "up") return ["vouro", 0.3];                          // o cúlmen, claro
    return y > 39 ? ["vouro", 1] : ["vlado", 3];                     // de frente: a fileira de baixo escura, a ponta do triângulo
  }, { nome: "bico_gancho", rot: V.R(-30, 0, 0), pivo: [0, 41, -2 + DZ] });
  // maxila: 2 × 1 × 1 debaixo da base, ATRÁS da ponta do gancho (e4: com 2 de fundo a ponta caída a atravessava; abre
  // pela dobra de trás)
  C("maxila", [-1, 37, -1 + DZ], [2, 1, 1], (f) => (f === "east" || f === "west" ? ["vlado", 3] : ["vouro", f === "up" ? 2 : 3]),
    { nome: "maxila_bico" });
  // BARBELAS em GOTA (partes.md §3): 2 lóbulos debaixo da BASE do bico, cada um com 2 blocos — o de cima estreito
  // (2 × 2 × 2, encostado no meio) e o de baixo cheio (3 × 3 × 3); os 2 lóbulos se tocam no meio e se abrem embaixo,
  // como a ficha FRENTE (x ±3,3, y 32,5–37). Brilho no alto do meio, quinas de baixo escuras, a beira de dentro 1 tom
  // abaixo (separa os 2). Antes: 2 blocos 3 × 4 × 3 com vão = "laço" (crítico, 6ª e 7ª passadas)
  for (const s of [1, -1]) {
    const nm = s > 0 ? "barbela_e" : "barbela_d";
    C("barbela", [s > 0 ? 0 : -2, 36, -2.5 + DZ], [2, 1, 2], (f, x, y) => {
      const dentro = Math.abs(x) < 1;
      if (f === "down") return ["vverm", 3];
      if (f === "north") return ["vverm", dentro ? 2 : 1.4];         // (crítico, r10: no vverm 3 as 2 colunas de dentro faziam um quadrado escuro sob o bico, "boca aberta")
      return ["vverm", 2];
    }, { nome: nm + "_cima" });
    // o de baixo 0,5 u mais à frente que o de cima (a gota estufa para a frente embaixo, como a ficha PERFIL) e atrás
    // da ponta do bico; a raiz entra 1 u na garganta (o pescoço lavanda vai até z −3)
    // RODADA DO 9 (auditoria: de frente lia CAIXA vermelha com FENDA — "boca": a coluna de dentro escura de cima a
    // baixo era a fenda e o brilho na quina de cima de FORA fazia o ombro quadrado; na ficha FRENTE são 2 GOTAS):
    // pintura de gota — brilho no alto do MEIO, os 2 ombros de cima 1 tom abaixo (a curva), a coluna de dentro clara
    // onde os 2 lóbulos se tocam e escura só embaixo (o V entre os 2 fundos redondos), as 2 quinas de baixo escuras.
    // Testadas 3 peças por lóbulo (2 / 3 / 2 rente ao lado de fora): de frente lia ARCO (Π)
    C("barbela", [s > 0 ? 0.1 : -3.1, 33, -3 + DZ], [3, 3, 3], (f, x, y) => {
      const c = Math.floor(Math.abs(x) - 0.1), r = Math.floor(35.99 - y); // c 0 = dentro … 2 = fora; r 0 = em cima
      if (f === "down") return ["vverm", 3.6];
      if (f === "up") return ["vverm", 2];
      if (f === "north") return ["vverm", [[2, 0, 2], [1, 1, 2], [3, 2, 3]][r][c]];
      return ["vverm", [1.6, 2.4, 3.4][r]];
    }, { nome: nm });
  }
  // PÁLPEBRAS: 3 × 2 × 3 cada (tamanho INTEIRO; o recuo vai na posição — crítico, r9: 2,95 × 2 × 1,9 reprovava a
  // régua), no roxo da sobrancelha com a beira de baixo escura (o cílio). Escondidas 0,05 u dentro da quina (x 1,45 a
  // 4,45, y 40–42, z −1,5 a 1,5 desde a o7: a 0,05 u a orto de frente as mostrava na frente da cara, olho FECHADO);
  // a piscada as traz 0,55 u para a frente e para fora e cobre os 3 tx da frente e os 2
  // do lado
  for (const s of [1, -1]) {
    // (crítico, r10: a pálpebra escura debaixo da sobrancelha escura lia TARJA; licoes.md, Pirococó v120) na COR DA
    // CARA (vroxo 0), com 1 tx de sobrancelha em cima
    C(s > 0 ? "palpebra_e" : "palpebra_d", [s > 0 ? 1.45 : -4.45, 40, 0.5 + DZ], [3, 2, 3], (f, x, y) =>
      ["vroxo", y < 41 ? 0 : 4], { nome: s > 0 ? "palpebra_e" : "palpebra_d" });
  }
  // FAÍSCAS (traço B 9: ficha FRENTE e quadro CHAPÉU, riscos azuis saindo do canto de fora do olho para os lados e
  // para cima, até a aba; no PERFIL correm para trás). 1 plano por lado, a raiz no canto de fora de cima do olho
  // (|x| 4,5, y 41, z 0), virado 45° para fora e para trás: de frente vai até |x| ~9,5 e de lado até z ~5. Zigue-zague
  // de 1 tx subindo em 2 degraus (o risco claro sobre o escuro da aba, como a borda azul de 1 tx), na glowmask (vluz)
  // (crítico, r9: 1 tx = 0,75 px do jogo, abaixo do mínimo de 2 tx; escada regular de 45°; a ponta encostava na borda
  // azul da aba e lia "aba pingando") → 10 × 4, traço de 2 tx (em cima o azul quase branco, embaixo o azul), 2 lances
  // quase deitados com 1 dente, 1 u mais baixo (y 39–43): a ponta acaba abaixo da borda
  // r11 (crítico, r10: o 1º lance deitado na altura do olho, encostado no olho e no mesmo branco dele, mais o lado do
  // olho emendando na raiz, liam ARMAÇÃO DE ÓCULOS com o brinco pendurado; de perfil, "olho comprido"): branco só no
  // olho; a faísca no vluz 2 em cima e no vluz 3 embaixo; a raiz 1 tx ACIMA do olho (y 42) e 1 tx de cara ATRÁS do
  // lado do olho (z 1: o olho do lado vai até z 0); nenhum lance na altura do olho; sobe para a aba; a ponta a mais de
  // 2 u do cordão do talismã. 3 desenhos no tamanho de jogo (revisao/f11a_, f11b_, f11c_): a diagonal de 5 fileiras e o
  // zigue-zague de 4, a 45° e a 60°, subiam até a borda azul da aba (de frente, alça do chapéu); fica o Z de 3
  // fileiras (y 42–45) num plano a 55° para trás: de frente é um raio curto saindo do canto de cima do olho, abaixo da
  // aba; de perfil corre para trás, como a ficha
  // (crítico, r11: de perfil e no 3/4 do jogo a ponta de cima encostava na borda azul da aba: 1 tx a menos no lance de
  // cima)
  // rodada do 8 (crítico q4: subiam quase em pé e liam ANTENAS): escada de 3 degraus, 2–3 tx para fora e 1 para cima no
  // plano (a 50°, de frente ~34°; a 45° com 3 por degrau lia HASTE DE ÓCULOS rente à aba)
  const FAI = window.FAI_T || [
    ".....##",
    "...##..",
    "###....",
  ];
  const FH = FAI.length, FW = FAI[0].length, FY = 42, FZ = DZ + 3, FANG = window.FANG_T || 50;
  for (const s of [1, -1]) {
    C("cabeca", [s > 0 ? 4.5 : -4.5 - FW, FY, FZ], [FW, FH, 0], (f, x, y) => {
      const i = Math.floor(Math.abs(x) - 4.5), j = Math.floor(FY + FH - y);
      const ch = (FAI[j] || "")[i] || ".";
      if (ch !== "#") return null;
      return ["vluz", j === 0 || FAI[j - 1][i] !== "#" ? 2 : 3];
    }, { nome: s > 0 ? "faisca_e" : "faisca_d", rot: V.R(0, -s * FANG, 0), pivo: [s * 4.5, 41, FZ] });
  }
  // bochechas (a cara FOFA da ficha): penas malva ABAIXO do olho (y 32–39), a raiz na quina da cara (z −1), 42,5° para
  // trás, as pontas para BAIXO; estreitas em cima e largas embaixo. 6 × 7 com 2 penas de 3 tx (crítico 03/12, 3ª passada:
  // pontas de 1 tx sumiam e de perfil liam fita): A a de dentro, B a de fora (mais escura, separa as 2). Coluna 0 = a
  // raiz (dentro da cabeça)
  const BOCH = [
    "AA....",
    "AAA...",
    "AAAA..",
    "AAAAB.",
    "AAABBB",
    "AAABBB",
    ".A..B.",
  ];
  for (const s of [1, -1]) {
    const de = s > 0 ? [4, 32, -1] : [-10, 32, -1];
    C("cabeca", de, [6, 7, 0], (f, x, y) => costas(f, (() => {
      const i = Math.floor(Math.abs(x) - 4), j = Math.floor(39 - y);
      const ch = j >= 0 && j < 7 && i >= 0 && i < 6 ? BOCH[j][i] : ".";
      if (ch === ".") return null;
      // ficha FRENTE: a cara malva clara no meio e as penas ESPETADAS escuras nos lados (traço A 10). A pena de fora
      // (B) no roxo da cabeça, a de dentro (A) no malva mais escuro que a cara: de frente a cara clareia para o meio
      // (com as 2 em malva claro os planos liam costeletas claras soltas)
      // (crítico, r9: a pena de fora toda roxa fez uma mancha escura no meio da bochecha de perfil — lia furo ou 2º
      // olho; a ficha PERFIL tem a bochecha clara) → a pena de fora no malva médio (#6d5972), o roxo só na beira de
      // fora e na ponta (1 tx). (r10: a beira de fora no tom 2 ainda fazia de perfil um traço escuro no meio da
      // bochecha — o plano a 42,5° põe a beira de fora no meio da cara; só a ponta 1 tom abaixo)
      if (ch === "B") return ["vroxo", j >= 6 ? 1 : 0];
      return ["vmalva", j >= 5 ? 3 : 2.2];
    })()), { nome: s > 0 ? "bochecha_e" : "bochecha_d", rot: V.R(0, -s * 42.5, 0), pivo: [s * 4.5, 35.5, -1] });
  }
  V.DESCER("cabeca", V.DESCE_CABECA);                                    // rodada h (parte_tinta)
  return "cabeca ok";
};
