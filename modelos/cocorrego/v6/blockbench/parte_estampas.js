// Cocórrego #002 v6 — estampas compartilhadas (carregar antes das outras partes).
// Tudo desenhado para a escala nova (~61 u de altura): poucas estampas, GRANDES, 1 pixel = 1 pedaço visível.
window.PARTE_estampas = () => {
  const { tom } = PC;
  // onda da barra e das mangas: faixa branca de 4 px com o topo em gomos (período 8) e um caracol marinho por gomo
  // v19: onda GRANDE (8 × 5): crista branca com o caracol marinho 3 × 3 em gancho
  // v25 (revisão no jogo: lia "respingo"): espuma em ARCOS limpos de 3 px com 1 px de contorno marinho por cima
  // (o = contorno), gancho inteiro 3 × 3; ONDA_LISA é o mesmo arco sem o gancho (1 gancho só por face nas mangas)
  const ONDA = [
    "..oooo..",
    ".owwwwo.",
    "ownnnwwo",
    "wwnwnwww",
    "wwwwnwww",
  ];
  const ONDA_LISA = ["..oooo..", ".owwwwo.", "owwwwwwo", "wwwwwwww", "wwwwwwww"];
  const onda = (u, v, gancho = true) => {
    if (v < 0 || v >= ONDA.length) return null;
    const ch = (gancho ? ONDA : ONDA_LISA)[v][((u % 8) + 8) % 8];
    return ch === "." ? null : ch;
  };
  // tomoe do peito 5 × 5: aro azul, fundo marinho e as 2 vírgulas brancas
  // v19: disco marinho com o "S" branco da onda (centro branco: não lê olho)
  // v25: disco azul SÓLIDO com uma vírgula branca cheia (o caracol já aparece nas mangas, na barra, nas costas e na
  // bochecha; o símbolo precisa ser diferente deles)
  const TOMOE = [".bbbb.", "bwwbbb", "bwwwbb", "bbbwwb", "bbbbwb", ".bbbb."];
  const tomoe = (u, v) => {
    const ch = TOMOE[v] && TOMOE[v][u];
    if (!ch || ch === ".") return null;
    return ch === "w" ? tom("branco", 1) : tom("azul", 2);
  };
  // nuvem grande das costas, 22 × 10 (3 gomos com caracol)
  const NUVEM = [
    "........wwwwww........",
    "......wwwwwwwwww......",
    ".....wwwnnnnnwwww.....",
    ".....wwnwwwwwnwww.....",
    ".wwwwwwnwnnnwnwwwwww..",
    "wwwwwwwnwnwwwnwwwwwww.",
    "wnnnnwwwnnwwnwwwnnnnww",
    "wnwwwnwwwwwnwwwnwwwwnw",
    "wnwnnwwwwwwwwwwnwnnwnw",
    "wwnwwwwwwwwwwwwwnwwwww",
  ];
  NUVEM.forEach((l, k) => { if (l.length !== 22) throw new Error("NUVEM linha " + k + " tem " + l.length); });
  const nuvem = (u, v) => (NUVEM[v] && NUVEM[v][u] && NUVEM[v][u] !== ".") ? NUVEM[v][u] : null;
  // corda torcida de 4 px: fios em diagonal de 3 em 3, claro em cima e sombra embaixo
  // v19: corda gorda de 5 px, torção em faixas diagonais de 2 px (clara / sombra)
  const corda = (u, v, h) => {
    const k = (((u + v) % 4) + 4) % 4;
    let t = k < 2 ? 1 : 3;
    if (v === 0) t -= 1;
    if (v === h - 1) t += 1;
    return tom("ouroc", Math.min(4, t));
  };
  window.EST = { onda, tomoe, nuvem, corda };
  return Cube.all.length;
};
"ok";
