// Morcegalo #010 v20 — ASAS: os DOIS conjuntos da lei 5 (a forma fechada não sai da dobra).
// - ASA FECHADA = a CAPA: cada metade 2 caixas (alto 5 × 7 × 8, baixo 4 × 4 × 6) que embrulham o tronco, com a BAINHA
//   de pontas em plano (frente, lado, trás). Entre as 2 metades, 1 u de vão: o vinco escuro do meio da ficha FRENTE.
//   O forro magenta aparece na beira da abertura e embaixo (ficha FRENTE/COSTAS: as listras rosa da metade de baixo).
// - ASA ABERTA = a asa de morcego da ficha EM RINHA e do detalhe MEMBRANA DA ASA: braço, antebraço e mão em 3 ossos;
//   membrana magenta em plano com os dedos roxos e a beira de trás recortada em arcos entre as pontas dos dedos.
//   No parado (idle) fica em escala 0; na briga é a capa que some.
// Ficha (9,93 px/u): capa ±5,5 em y 10–13, ombros ±3,8 em y 16, pontas da bainha até y 3 (perto do meio) e y 4,5–5,5
// (fora); de perfil z −5,2 … +2,5. EM RINHA: cada asa ~1,3 × a altura do corpo, 4 pontas na beira de trás.
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const roxo = (t) => ["mroxo", Math.max(0, Math.min(4, t))];      // e3: sólidos com matéria e grão
  const rosa = (t) => ["mrosa", Math.max(0, Math.min(4, t))];
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", ladoX = (x0, w) => (s > 0 ? x0 : -(x0 + w));
    // ---------------- CAPA (asa fechada) ----------------
    const of = `asa_fechada_${l}`;
    G(of, "peito", [s * 3, 16, -1]);
    // alto: i = |x| − 0,5 (0 na beira da abertura, 4 fora); o vinco escuro na beira, uma dobra (dedo da asa) descendo
    // em diagonal, a luz no alto de fora; de lado as 2 nervuras claras e as quinas escuras (arredondam)
    // e1→e2 (prancha e1: a capa lia casaco quadrado; a ficha é um ovo: ombro ±3,8 em y 16, ±5,5 em y 10–13): o OMBRO
    // em bloco próprio, mais estreito e mais raso, por cima do meio
    // c1 (crítico: "caixa de ombro quadrado": ombro 0,96 da largura máxima, a ficha 0,73): o ombro 1 u mais baixo e
    // girado 25° com a beira de fora para baixo (em y 15–16 fica em |x| ≤ 4,1)
    C(of, [ladoX(0.5, 3), 13, -4.5], [3, 2, 6], (f, x, y, z) => {
      const i = Math.floor(Math.abs(x) - 0.5), k = Math.floor(z + 4.5);
      if (f === "up") return roxo(0.8 + (i === 0 ? 1.6 : 0) + (i === 3 ? 0.6 : 0) + V.traco(i, k) * 0.6);
      if (f === "down") return roxo(3.6);
      if (f === "north" || f === "south") return i === 0 ? roxo(3.8) : roxo((f === "north" ? 1.2 : 1.8) + (15 - y) * 0.3 + (i === 3 ? 0.6 : 0) + V.traco(i, 15 - y) * 0.5);
      return roxo((k === 0 || k === 5 ? 2.4 : 1.2) + (15 - y) * 0.3 + V.traco(k, 15 - y) * 0.5);
    }, { nome: `capa_${l}_ombro`, rot: R(0, 0, -s * 35), pivo: [s * 0.5, 15, -1] });   // c17: ombro caído (ovo)
    C(of, [ladoX(2.5, 3), 9, -5.25], [3, 5, 8], (f, x, y, z) => {   // e8 (crítico e7: asa em cunha, 2–3 u na raiz)
      const i = Math.floor(Math.abs(x) - 0.5), r = Math.floor(14 - y);
      // e5→e6 (prancha e5: de frente e de costas a capa lia casaco liso; a ficha mostra as 2 asas dobradas): a FORMA
      // DOMINANTE pintada — o painel de fora claro (a asa pegando luz) separado do miolo escuro por um VINCO que desce em
      // diagonal de fora-alto para dentro-baixo e continua no bloco de baixo até as pontas; a beira da abertura escura;
      // as quinas de fora (alto e baixo) 1 tom abaixo (arredondam o ovo)
      const vinco = Math.round(3.2 - r * 0.5), quina = i === 4 && (r === 0 || r === 4) ? 0.9 : 0;
      if (f === "up") return roxo(0.8 + (i === 0 ? 1.6 : 0) + V.traco(i, Math.floor(z + 6)) * 0.6);
      if (f === "down") return roxo(4);
      // c1 (crítico: "faixas verticais de roxos quase iguais, lê cortina"; a forma dominante não aparecia no jogo): o
      // painel de fora em degradê DIAGONAL 1,2 → 2,4, o vinco de 1 px em 4, o miolo em 3,4
      if (f === "north" || f === "south") {
        const atras = f === "south" ? 0.4 : 0;
        if (i === 0) return roxo(3.8);
        if (i === vinco) return roxo(4);
        if (f === "north" && i > vinco && r === 3 + (i % 2) - 1) return ["mveio", 1.2, "liso"];   // Quartzaló: o veio dourado na frente
        return i > vinco ? roxo(0.8 + (r + (4 - i)) * 0.15 + atras + quina) : ["mgeodo", 1.4 + r * 0.2, "liso"];   // o miolo é o marrom-escuro da ficha
      }
      const k = Math.floor(z + 5.25);                    // de lado: k 0 (frente) … 7 (trás)
      if (k === 0 || k === 7) return roxo(2.8 + r * 0.15);
      // Quartzaló (ficha: ASA COM GEODO — mancha marrom-escura em losango deitado com o cristal branco no meio e o
      // VEIO dourado em raio cruzando): o losango em k 1–6 × r 1–3, o cristal 2 × 2, o veio de 1 px em zigue-zague
      const GEO = ["........", "....GGG.", "..GQQQG.", ".GGQQGY.", "YYGG...."];   // e8: geodo 4 × 3   // e5 (prancha e4: o losango largo com o cristal no meio lia OLHO na asa): lente estreita em diagonal
      const ch = GEO[r] && GEO[r][k];
      if (ch === "Q") return ["mquartzo", r === 2 ? 0.2 : 1.6, "liso"];
      if (ch === "Y") return ["mveio", 1, "liso"];
      if (ch === "G") return ["mgeodo", 1.5 + (r === 1 ? -0.8 : 0) + (k === 1 || k === 7 ? 1 : 0), "liso"];
      return roxo(1.1 + r * 0.2);
    }, { nome: `capa_${l}_meio`, rot: R(0, 0, -s * 15), pivo: [s * 0.5, 14, -1] });   // c16: o ovo afunila (a quina de baixo-fora entra)
    // baixo: afina (3 × 4 × 6); o forro magenta na beira da abertura (frente) e de fora atrás (ficha COSTAS); o vinco
    // continua até a ponta de dentro. e9→e10 (prancha e9: a capa lia casaco quadrado; a ficha é um OVO que afunila até
    // as pontas perto do meio): o bloco de baixo e a bainha giram juntos 7,5° para dentro em volta da quina de cima
    // c1 (crítico: a base em 0,84 da largura máxima, a ficha ~0,5): 15° para dentro em volta da quina de cima-dentro;
    // em y 4 a largura fica ~|x| 3 e as pontas da bainha da frente se fecham em V invertido no meio
    const giro = { rot: R(0, 0, -s * 12.5), pivo: [s * 3, 9, -1] };   // e8: a ponta desce reta   // c16: 15° → 25°, as pontas se fecham em V como na ficha
    C(of, [ladoX(2.6, 2), 2, -4], [2, 7, 6], (f, x, y, z) => {   // e8 (crítico e7): ponta fina de 2 u descendo abaixo da coxa   // c14 (crítico c13: sentado nos pés; a perna da ficha tem ~22 %): a capa acaba 2 u mais alto
      const i = Math.floor(Math.abs(x) - 1.6), r = Math.floor((9 - y) * 0.6), vinco = r < 2 ? 1 : 0;
      if (f === "up") return roxo(3);
      if (f === "down") return roxo(4);
      if (f === "north") {
        if (i === 0) return rosa(2.4 + r * 0.3);
        if (i === vinco) return roxo(4);
        return roxo(i > vinco ? 1.6 + r * 0.2 : 3.4);
      }
      if (f === "south") {
        if (i === 2 && r > 0) return rosa(2.4 + r * 0.3);
        if (i === 0) return roxo(3.6);
        return roxo(2 + r * 0.3 + (i === vinco ? 1.2 : 0));
      }
      const k = Math.floor(z + 4);
      if (k === 0 && r > 0) return rosa(2.4 + r * 0.25);
      return roxo(1.6 + r * 0.3 + (k === 5 ? 0.8 : 0) + (k === 3 ? 1 : 0));
    }, { nome: `capa_${l}_baixo`, ...giro });
    // bainha: pontas em plano (as mais compridas perto do meio, como a ficha FRENTE)
    const pontas = (L, i0, j0, borda, dentro) => (f, x, y, z) => {
      const i = Math.floor(i0(x, z)), j = Math.floor(j0(y));
      const ch = L[j] && L[j][i];
      if (!ch || ch === ".") return null;
      const fim = !(L[j + 1] && L[j + 1][i] === "X");
      if (f === dentro) return roxo(3.4);
      return fim ? V.pl("mrosa", borda + 0.4, x * 2 + z * 2, y) : V.pl("mroxo", 2.6 + j * 0.45, x * 2 + z * 2, y);
    };
    // e8: sem bainha (a ponta em cunha faz o fim da asa)
    // C(of, [ladoX(1.1, 3), 4.5, s > 0 ? -4.05 : -4.1], [3, 3, 0], pontas(["XXX", "XX.", "X.."], (x) => Math.abs(x) - 1.1, (y) => 7.5 - y, 2.6, "south"), { nome: `capa_${l}_bainha_frente`, ...giro });
    // e8: sem bainha (a ponta em cunha faz o fim da asa)
    // C(of, [s * 4.15, 5.5, -4], [0, 2, 6], pontas(["XXXXXX", "XX.X.X"], (x, z) => z + 4, (y) => 7.5 - y, 2.8, s > 0 ? "west" : "east"), { nome: `capa_${l}_bainha_lado`, ...giro });
    // e8: sem bainha (a ponta em cunha faz o fim da asa)
    // C(of, [ladoX(1.1, 3), 5.5, s > 0 ? 2.05 : 2.1], [3, 2, 0], pontas(["XXX", "X.X"], (x) => Math.abs(x) - 1.1, (y) => 7.5 - y, 3, "north"), { nome: `capa_${l}_bainha_tras`, ...giro });

    // ---------------- ASA ABERTA (morcego) ----------------
    const o1 = `asa_aberta_${l}`, o2 = `${o1}_meio`, o3 = `${o1}_ponta`;
    G(o1, "peito", [s * 3.5, 15.5, -0.5]);
    G(o2, o1, [s * 8.5, 15.5, -0.5]);
    G(o3, o2, [s * 16.5, 16, -0.5]);
    // ossos do braço e do antebraço: roxo, a face de cima clara
    const osso = (f) => roxo(f === "up" ? 1.2 : f === "down" ? 3.6 : 2.4);
    C(o1, [ladoX(3.5, 5), 15, -1], [5, 1, 1], osso, { nome: `${o1}_braco` });
    // c1 (crítico: a asa aberta media 0,81 da altura do corpo, a ficha EM RINHA 1,15–1,2; o polegar creme lia palito):
    // antebraço 8, mão 10 × 16 (ponta em |x| 26,5), sem polegar
    C(o2, [ladoX(8.5, 8), 15.5, -1], [8, 1, 1], osso, { nome: `${o2}_antebraco` });
    // membrana por mapa: A braço, M membrana (clareia perto do braço), F dedo; a beira de trás 1 tom abaixo
    const membrana = (L, x0, yTopo) => (f, x, y) => {
      const i = Math.floor(Math.abs(x) - x0), j = Math.floor(yTopo - y);
      const ch = L[j] && L[j][i];
      if (!ch || ch === ".") return null;
      if (ch === "A" || ch === "F") return V.pl("mroxo", 2.6, x * 2, y);
      const fim = !(L[j + 1] && L[j + 1][i] && L[j + 1][i] !== ".");
      return V.pl("mrosa", 0.7 + j * 0.3 + i * 0.1 + (fim ? 0.9 : 0), x * 2, y);
    };
    C(o1, [ladoX(3.5, 5), 8, -0.5], [5, 8, 0], membrana(["AAAAA", "MMMMM", "MMMMM", "MMMMM", "MMMMM", "MMMM.", "MMM..", "MM..."], 3.5, 16), { nome: `${o1}_membrana` });
    C(o2, [ladoX(8.5, 8), 7, -0.5], [8, 9, 0], membrana(["AAAAAAAA", "MMMMMMMF", "MMMMMMMF", "MMMMMMMF", "MMMMMMMF", "...MMMMF", "......MF", ".......F", ".......F"], 8.5, 16), { nome: `${o2}_membrana` });
    // mão: leque de dedos a partir do pulso (u 0, y 16): dedo 2 (a beira da frente) até (6,8; 18), dedo 3 até (6,8; 12),
    // dedo 4 até (4,5; 6,5), dedo 5 (a beira do antebraço) até (0,2; 6); entre 2 pontas a beira afunda em arco (1,6 u)
    const DEDOS = [[10, 19.5], [10, 11], [6.5, 4], [0.2, 4]].map(([u, y]) => ({ a: Math.atan2(y - 16, u), L: Math.hypot(u, y - 16) }));
    C(o3, [ladoX(16.5, 10), 4, -0.5], [10, 16, 0], (f, x, y) => {
      const u = Math.abs(x) - 16.5, v = y - 16, a = Math.atan2(v, u), r = Math.hypot(u, v);
      if (a > DEDOS[0].a + 0.12 || a < DEDOS[3].a - 0.1) return null;
      for (let k = 0; k < 4; k++) {
        const d = DEDOS[k];
        if (Math.abs(a - d.a) * Math.max(r, 1) < 0.62 && r <= d.L + 0.3) return V.pl("mroxo", k === 0 ? 2.2 : 2.7, x * 2, y);
      }
      for (let k = 0; k < 3; k++) {
        const A = DEDOS[k], B = DEDOS[k + 1];
        if (a <= A.a && a >= B.a) {
          const t = (A.a - a) / (A.a - B.a), lim = A.L + (B.L - A.L) * t - 1.6 * Math.sin(Math.PI * t);
          if (r > lim) return null;
          const fim = r > lim - 1;
          return V.pl("mrosa", 0.6 + (k + t) * 0.55 + r * 0.08 + (fim ? 0.9 : 0), x * 2, y);
        }
      }
      return null;
    }, { nome: `${o3}_membrana` });
  }
  return "asas ok";
};
