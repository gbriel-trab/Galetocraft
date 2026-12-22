// Esporocó #003 v6 — estampas compartilhadas (carregar antes das outras partes).
// Escala: 46 u de altura para 1,75 bloco (1,64 px de textura por pixel do Minecraft, a faixa do Decidueye, da
// Lilligant e da Tsareena). Poucas estampas, GRANDES, de borda dura:
//   - BOTÃO de flor creme das asas fechadas (gota com a ponta para cima e o risco escuro embaixo);
//   - marca de OLHO das penas claras (amêndoa creme, halo verde, pupila em fenda);
//   - borda de FOLHAS (pontas em V) das asas e da cauda.
window.PARTE_estampas = () => {
  const { tom } = PC;
  const BOTAO = [".c.", "ccc", "ccc", "csc", ".c."];
  const botao = (u, v) => {
    const ch = BOTAO[v] && BOTAO[v][u];
    if (!ch || ch === ".") return null;
    return tom("cre", ch === "s" ? 3 : (v === 0 || u === 0) ? 0 : 1);   // luz em cima e à esquerda
  };
  // 5 × 7: h = halo verde-médio, c = creme, e = pupila verde-escura
  const OLHO = ["..h..", ".hch.", "hcech", "hcech", "hcech", ".hch.", "..h.."];
  const olho = (u, v) => {
    const ch = OLHO[v] && OLHO[v][u];
    if (!ch || ch === ".") return null;
    return ch === "h" ? tom("vmed", 3) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);
  };
  // pontas de folha em V com período p: devolve a profundidade (0 = fora) do pixel (u, v) numa franja de altura h
  // cada folha: larga em cima, 1 px na ponta; entre duas folhas sobra um vão de 1 px que cresce para baixo
  const folha = (u, v, p, h) => {
    const k = ((u % p) + p) % p, meio = (p - 1) / 2;
    const meia = (p / 2) * (1 - v / h);                      // meia largura da folha nesta linha
    const d = Math.abs(k - meio);
    if (d > meia) return 0;
    return d > meia - 1 ? 1 : 2;                             // 1 = borda (contorno), 2 = miolo
  };
  window.EST = { botao, olho, folha };
  return Cube.all.length;
};
"ok";
