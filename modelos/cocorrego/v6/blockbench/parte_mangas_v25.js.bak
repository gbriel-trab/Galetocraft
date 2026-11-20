// Cocórrego #002 v6 — MANGAS (v19): saco LARGO de quimono. O braço abre 30° com o pivô DENTRO do ombro (a tampa de
// cima some no corpo e a face de fora da manga vira a descida do ombro). Manga 13 × 12 × 14 e a BOCA 15 × 7 × 16
// (1 px maior de cada lado) com UMA onda grande por gomo (crista branca 8 × 5 com o caracol marinho) e o punho
// marinho de 2 px. MÃO de asa: massa 8 × 6 × 12 com 2 penas largas de frente e 3 de lado (3 px de azul médio e
// 1 px de separação, sem listras) e as pontas recortadas em 2 planos cruzados.
window.PARTE_mangas = () => {
  const { G, C, X, tom, sv, frente } = PC;
  const E = window.EST;
  const dentroDe = (lado, f) => (lado === "d" && f === "west") || (lado === "e" && f === "east");
  const manga = lado => (f, i, j, w, h) => {
    if (f === "up") return sv("laranja", 0.8, i, j);
    if (f === "down") return tom("laranja", 4);
    if (dentroDe(lado, f)) return tom("laranja", 3);
    const v = 1.2 + 1.0 * (j + 0.5) / h;                           // termina em tom 2 liso (sem pontilhado junto da boca)
    // v25: 2 dobras curtas por face, em diagonal do ombro para a boca, só 1 tom abaixo do laranja do lugar
    if ((j >= 2 && j <= 5 && i === Math.floor(w * 0.3 + j * 0.4)) || (j >= 6 && j <= 9 && i === Math.floor(w * 0.62 + j * 0.25)))
      return tom("laranja", Math.min(4, PC.dth(v, i, j) + 1));
    return sv("laranja", v, i, j);
  };
  const boca = lado => (f, i, j, w, h) => {
    if (f === "up") return tom("laranja", 2);
    if (f === "down") {                                          // boca da manga: aro marinho e o fundo escuro
      const aro = i === 0 || i === w - 1 || j === 0 || j === h - 1;
      return tom("marinho", aro ? 2 : 4);
    }
    if (j >= h - 2) return tom("marinho", j === h - 1 ? 3 : 1);  // punho
    const ch = E.onda(i, j, i < 8);                                // 2 arcos por face, gancho só no primeiro
    if (ch) return ch === "w" ? tom("branco", (dentroDe(lado, f) || j >= 3) ? 2 : 1) : tom("marinho", 2);
    return tom("laranja", dentroDe(lado, f) ? 3 : 2);              // laranja LISO junto da espuma (pontilhado lia "respingo")
  };
  // v23 (revisão: de lado era "painel claro pendurado", de frente "serrilha"): 2 penas GRANDES de 5 px por face
  // (separação de 1 px azul), base em azul médio, 2 px de sombra de contato onde a mão entra na manga, claro só
  // na nervura; as pontas recortam a silhueta em V de 3 px (5 → 3 → 1).
  const mao = (f, i, j, w, h) => {
    if (f === "up" || f === "down") return tom("azulclaro", 4);
    if (j < 3) return tom("azulclaro", 4);                         // 1 linha dentro da boca + 2 de sombra de contato
    return tom(i % 6 === 0 ? "azul" : "azulclaro", i % 6 === 0 ? 2 : 3);   // v24: pena LISA (a nervura clara virava listra)
  };
  // pontas em V (5 → 3 → 1): miolo claro e contorno azul nas bordas, como o contorno escuro das penas da ficha
  const pontas = (f, i, j, w, h) => {
    const k = i % 6;
    if (k === 0) return null;
    const c = Math.abs(k - 3);
    if (c > 2 - j) return null;
    return c === 2 - j ? tom("azul", 2) : tom("azulclaro", 2);
  };
  G("cocorrego", null, [0, 0, 0]);
  G("corpo", "cocorrego", [0, 10, 0]);
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const m = `manga_${l}`, mo = `mao_${l}`;
    G(m, "corpo", [9 * s, 38, 0], [0, 0, -30 * s]);              // −·s leva a boca para FORA
    C(m, [X(s, 3, 16)[0], 24, -7], [13, 12, 14], manga(l), { nome: m });
    C(m, [X(s, 2, 17)[0], 17, -8], [15, 7, 16], boca(l), { nome: `${m}_boca` });
    G(mo, m, [9.5 * s, 18, 0]);                                  // a mão segue o braço (sai reta de dentro da boca)
    // sem a face de baixo: com o braço aberto ela aparecia de lado como um painel escuro atrás das pontas em V
    C(mo, [X(s, 3, 16)[0], 12, -6.5], [13, 6, 13], mao, { nome: mo }).faces.down.texture = null;
    C(mo, [X(s, 3, 16)[0], 9, -6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_frente` });
    C(mo, [X(s, 3, 16)[0], 9, 6.5], [13, 3, 0], pontas, { nome: `${mo}_pontas_tras` });
    C(mo, [16 * s, 9, -6.5], [0, 3, 13], pontas, { nome: `${mo}_pontas_lado` });
  }
  return Cube.all.length;
};
"ok";
