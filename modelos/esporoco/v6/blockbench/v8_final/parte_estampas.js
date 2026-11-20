// Esporocó #003 v6 — estampas compartilhadas (carregar antes das outras partes).
// Escala: 46 u de altura para 1,75 bloco (1,64 px de textura por pixel do Minecraft, a faixa do Decidueye, da
// Lilligant e da Tsareena). Poucas estampas, GRANDES, de borda dura:
//   - BOTÃO de flor creme das asas fechadas: amêndoa limpa 2 × 4 (larguras 1, 2, 2, 1), sem risco nem pontilhado;
//   - marca de OLHO das penas claras (amêndoa creme, halo verde, pupila em fenda).
window.PARTE_estampas = () => {
  const { tom } = PC;
  const BOTAO = ["c.", "cc", "cc", ".c"];
  const botao = (u, v) => {
    const ch = BOTAO[v] && BOTAO[v][u];
    if (!ch || ch === ".") return null;
    return tom("cre", v === 0 ? 0 : 1);                              // luz na ponta de cima
  };
  // 5 × 7: h = halo verde-médio, c = creme, e = pupila verde-escura
  const OLHO = ["..h..", ".hch.", "hcech", "hcech", "hcech", ".hch.", "..h.."];
  const olho = (u, v) => {
    const ch = OLHO[v] && OLHO[v][u];
    if (!ch || ch === ".") return null;
    return ch === "h" ? tom("vmed", 3) : ch === "c" ? tom("cre", 1) : tom("vesc", 3);
  };
  window.EST = { botao, olho };
  return Cube.all.length;
};
"ok";
