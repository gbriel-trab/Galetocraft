// Castorocó #017 v2 — CAUDA EM PÁ (detalhe da ficha): pá oval marrom 11 × 12 em pé atrás do corpo, a face para trás
// (de costas é o oval inteiro; no 3/4 da ficha ela aparece de quina, como aqui), inclinada 15° para trás, com o
// quadriculado em losango escuro e a beira escura. Oval = 3 caixas de 2 u de espessura em cruz (11 × 5, 9 × 8, 5 × 12;
// inflate 0,025/0,05 para as faces não piscarem) + o cabo que sai do uropígio.
window.PARTE_cauda = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  G("cauda", "corpo", [0, 3, 6]);
  C("cauda", [-2, 2, 5], [4, 3, 4], (f, x, y) => L("ccauda", f === "up" ? 1.8 : 2.6 + (y < 3 ? 0.4 : 0)), { nome: "cauda_cabo" });
  const dentro = (x, y) => (Math.abs(x) < 5.5 && y > 4.5 && y < 9.5) || (Math.abs(x) < 4.5 && y > 3.5 && y < 11.5) || (Math.abs(x) < 2.5 && y > 0.5 && y < 12.5);
  // e9 (crítico 2: "waffle em xadrez" e "tábua de perfil"): pá LISA #a4683a com luz #be8250 em cima à esquerda e
  // beira #6e4428; de costas nervura central #7a4e2e com 3 pares de chevrons; na frente losangos de linha de 1 px a
  // cada 3 px; inclinada 35° para trás (sai 6–7 u atrás do corpo de perfil)
  const pa = (f, x, y) => {
    if (f !== "north" && f !== "south") return L("ccauda", f === "up" ? 2.4 : 3.6);
    if (!dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1)) return L("ccauda", 4);
    if (f === "south") {
      if (Math.abs(x) < 0.5 && y > 1) return L("ccauda", 3);
      for (let k = 0; k < 3; k++) if (Math.abs(y - (3.5 + k * 3 + Math.abs(x) * 0.6)) < 0.5 && Math.abs(x) < 4.5) return L("ccauda", 3);
      return L("ccauda", 2 + (x < -1 && y > 7 ? -0.7 : 0) + (y < 3.5 ? 0.4 : 0));
    }
    const a = Math.round(x + y), b = Math.round(x - y), linha = ((a % 3) + 3) % 3 === 0 || ((b % 3) + 3) % 3 === 0;
    return L("ccauda", linha ? 3 : 2);
  };
  const o = { rot: R(35, 0, 0), pivo: [0, 0.5, 9] };
  C("cauda", [-5.5, 4.5, 8], [11, 5, 2], pa, { nome: "cauda_pa_a", ...o });
  C("cauda", [-4.5, 3.5, 8], [9, 8, 2], pa, { nome: "cauda_pa_b", inflate: 0.025, ...o });
  C("cauda", [-2.5, 0.5, 8], [5, 12, 2], pa, { nome: "cauda_pa_c", inflate: 0.05, ...o });
  return "cauda ok";
};
