B = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v10/blockbench/'


def ed(n, rep):
    p = B + n
    s = open(p, encoding='utf8').read()
    for a, b in rep:
        assert s.count(a) == 1, (n, a[:80], s.count(a))
        s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


ed('parte_cabeca.js', [
    # ---------- calota roxa de novo (a ficha manda: o alto do elmo é a cúpula roxa, a prata é só o aro) ----------
    ('''  // r19b (revisor: "a calota roxa ainda sobressai como um tampo"): prata dos lados, roxo só na faixa do meio (a
  // continuação da placa em losango por cima da cabeça)
  const calota = (f, i, j, w, h) => {
    const meio = Math.abs(i + 0.5 - w / 2) < 1.6;
    if (f === "up") return meio ? tom("roxo", 1) : tom("prata", 1);
    if (f === "down") return tom("prata", 3);
    if (f === "north" || f === "south") return meio ? tom("roxo", f === "north" ? 1 : 2) : tom("prata", j === 0 ? 0 : 2);
    return tom("prata", j === 0 ? 1 : 2);
  };''',
     '''  // r20 (ficha de lado e 3/4: o ALTO do elmo é a cúpula ROXA, a prata é só o aro embaixo; a r19b com prata dos lados
  // deixou o topo cinza): calota 7 × 2 × 7 toda roxa, luz no meio do topo e as colunas de fora 1 tom abaixo (redonda)
  const calota = (f, i, j, w, h) => {
    if (f === "up") return tom("roxo", (i === 0 || i === w - 1) ? 2 : (Math.abs(i + 0.5 - w / 2) < 1 && j < h - 2) ? 0 : 1);
    if (f === "down") return tom("prata", 3);
    if (f === "north") return tom("roxo", j === 0 ? 1 : 2);
    if (f === "south") return tom("roxo", j === 0 ? 2 : 3);
    return tom("roxo", j === 0 ? 1 : 2);
  };'''),
    ('''  C("aro", [-2.5, 42, -4.5], [5, 2, 7], calota, { nome: "calota" });''',
     '''  C("aro", [-3.5, 42, -4.5], [7, 2, 7], calota, { nome: "calota" });'''),
    # ---------- placa em losango NA FRENTE do aro (de frente ela é a gema roxa do meio do elmo, como na ficha) ----------
    ('''  G("placa", "cabeca", [0, 38.8, -6.4], [-32, 0, 0]);
  C("placa", [-2.5, 39.8, -7.4], [5, 5, 2], placa, { nome: "placa", rot: [0, 0, 45], pivo: [0, 42.3, -6.4] });''',
     '''  // r20: deitada só 12° (com 32° a metade de cima sumia dentro do aro e de frente sobrava um "V" pequeno entre os
  // olhos); quadrado 4 × 4 (losango de 5,7, ~metade da largura do elmo, como a gema da ficha), da ponta entre os olhos
  // até o alto da calota, de onde sai a crista
  G("placa", "cabeca", [0, 38.8, -6.4], [-12, 0, 0]);
  C("placa", [-2, 39.63, -7.4], [4, 4, 2], placa, { nome: "placa", rot: [0, 0, 45], pivo: [0, 41.63, -6.4] });'''),
    # ---------- chifres: crescente também DE LADO (base deita para trás, ponta volta para a frente e para dentro) ----------
    ('''    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-15, 0, 22 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    C(`chifre_${l}`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta`, rot: [0, 0, -58 * s], pivo: [6 * s, 43, -1.5] });''',
     '''    // r20 (ficha de lado: o chifre sai de trás do olho, DEITA PARA TRÁS e a ponta curva para cima e para a frente;
    // a r19b de lado era uma vara reta): base deitada 28° para trás e abrindo 20°; a ponta num osso filho, voltando
    // 30° para a frente e 58° para dentro — crescente de frente E de lado
    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-28, 0, 20 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 43, -1.5], [30, 0, -58 * s]);
    C(`chifre_${l}_p`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });'''),
    # ---------- crista de perfil: 3 chamas varrendo para trás, sem pixel solto; espelhada certo nos 2 lados ----------
    ('''  const CRISTA_P = [
    "......a...",
    "...a..aa..",
    "...aa.aab.",
    "a..abaabb.",
    "aa.abbabb.",
    ".abbbbbbb.",
    "..bbbbbbbb",
    "...cbbbbcc",
  ];
  C("crista", [0, 44, -4.5], [0, 8, 10], desenho(CRISTA_P, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_perfil" });''',
     '''  // r20 (ficha de lado: as chamas DEITAM PARA TRÁS; a r19b eram espetos em pé com pixels soltos e, sem espelhar, de
  // um lado elas varriam para a frente): coluna 0 = FRENTE nos 2 lados (col() da lib), 2 línguas largas + 1 curta
  const CRISTA_P = [
    "......ab..",
    ".....abb..",
    "....abb..a",
    "...abbb.ab",
    "..abbb.abb",
    "..abb.abbc",
    ".abbbabbc.",
    ".bbbbbbcc.",
  ];
  const cristaP = desenho(CRISTA_P, "verm", { a: 0, b: 1, c: 2 });
  C("crista", [0, 44, -4.5], [0, 8, 10], (f, i, j, w) => cristaP.get(col(f, i, w), j), { nome: "crista_perfil" });'''),
    # ---------- juba de costas: SINO com as 2 pontas de fora virando para cima (ficha de costas e de frente) ----------
    ('''  const costas = (() => {
    const W = 18, H = 10, d = new PC.Des(W, H), put = (i, j, t) => d.set(i, j, tom("ameixa", t));''',
     '''  // r20 (ficha de costas: estreita sob o elmo, abre até ~2× a cabeça com as pontas de fora VIRANDO PARA CIMA e
  // fecha em 3 pontas sobre a faixa; a r19b era um retângulo): 22 × 11, 5 mechas em leque a partir de um ponto acima
  // da nuca, linha 1 tom abaixo entre elas, luz na borda de dentro de cada mecha em cima
  const costas = (() => {
    const W = 22, H = 11, cx = 11, y0 = -4, d = new PC.Des(W, H), put = (i, j, t) => d.set(i, j, tom("ameixa", t));
    const HW = [6, 6.5, 7, 7.5, 8.5, 9.5, 10, 9.5, 9, 8, 7], BORDAS = [-27, -9, 9, 27];
    const ang = (i, j) => Math.atan2(i + 0.5 - cx, j + 0.5 - y0) * 180 / Math.PI;
    const mech = (i, j) => BORDAS.filter(e => ang(i, j) > e).length;
    const MEIO = [-36, -18, 0, 18, 36];
    for (let j = 0; j < H; j++) {
      for (let i = 0; i < W; i++) {
        const dx = i + 0.5 - cx;
        if (Math.abs(dx) > HW[j]) continue;
        const k = mech(i, j), kl = mech(i - 1, j), kr = mech(i + 1, j);
        const linha = (kl !== k && dx > 0) || (kr !== k && dx < 0);
        if (j >= H - 2 && Math.abs(ang(i, j) - MEIO[k]) > (j === H - 2 ? 7 : 3)) continue;   // pontas
        if (j === H - 3 && linha) continue;
        const luz = j >= 1 && j <= 5 && ((dx < 0 && kr !== k) || (dx > 0 && kl !== k) || (k === 2 && Math.abs(dx) < 1));
        put(i, j, j === 0 ? 2 : linha ? 2 : j >= H - 3 ? 2 : luz ? 0 : Math.abs(dx) > HW[j] - 1 ? 2 : 1);
      }
    }
    for (const [i, j, t] of [[0, 3, 0], [0, 4, 1], [1, 4, 1], [1, 5, 1]]) { put(i, j, t); put(W - 1 - i, j, t); }
    return d.pintor();
  })();
  const costasR19b = (() => {
    const W = 18, H = 10, d = new PC.Des(W, H), put = (i, j, t) => d.set(i, j, tom("ameixa", t));'''),
    ('''  C("juba", [-9, 30.5, 6.05], [18, 10, 0], costas, { nome: "juba_costas", rot: [0, 180, 0], pivo: [0, 35.5, 6.05] });''',
     '''  C("juba", [-11, 30, 6.05], [22, 11, 0], costas, { nome: "juba_costas", rot: [0, 180, 0], pivo: [0, 35.5, 6.05] });'''),
    # ---------- juba de perfil: mechas CAINDO PARA TRÁS com as pontas para trás (ficha de lado) ----------
    ('''  const PERFIL = [
    "..cbbbb",
    ".cbaabb",
    "acbabbb",
    "bbabcbb",
    ".bbcbab",
    "..cbabb",
    "..cbabc",
    ".cbabc.",
    "cbbcc..",
    ".cc....",
  ];
  C("juba", [0, 30.5, 2.5], [0, 10, 7], desenho(PERFIL, "ameixa", AM).pintor(), { nome: "juba_perfil" });''',
     '''  // r20 (ficha de lado: a juba escorre PARA TRÁS da cabeça, quase 1 cabeça de comprimento, a mecha de cima com a
  // ponta virando para cima; a r19b não passava da nuca e, sem espelhar, de um lado ficava ao contrário): 12 × 11,
  // coluna 0 = FRENTE nos 2 lados; as colunas 0–3 ficam dentro da nuca
  const PERFIL = [
    "bbbbbbbaa...",
    "bbbbbabbbaa.",
    "bbbbbbabbbbc",
    "bbbbbbbcbbc.",
    "bbbbbbbbcbbb",
    "bbbbbbbbbcbc",
    "bbbbbbbcbbcc",
    "bbbbbbbbcbc.",
    "bbbbbbbbbc..",
    "bbbbbbbcc...",
    "bbbbbcc.....",
  ];
  const perfil = desenho(PERFIL, "ameixa", AM);
  C("juba", [0, 30.5, 2.5], [0, 11, 12], (f, i, j, w) => perfil.get(col(f, i, w), j), { nome: "juba_perfil" });'''),
])
print("ok")
