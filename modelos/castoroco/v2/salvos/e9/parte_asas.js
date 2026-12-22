// Castorocó #017 v2 — ASAS, do zero pela ficha: a asa fechada é o LADO LARANJA do corpo (ficha de frente |x| 8,5–11,5,
// y 4–13; de perfil z −6,5..3,5), em camadas de penas com a ponta para baixo e para trás e a faixa marrom das
// coberteiras em cima. Caixa 3 × 8 × 10 (osso no ombro, pivô na junta) + plano das pontas de baixo. Na briga a asa
// abre como "mão" que empurra os troncos (EM RINHA).
window.PARTE_asas = function () {
  const { G } = PC, { C, R } = V;
  const L = (r, t) => [r, Math.max(0, Math.min(4, t)), "liso"];
  const serra = v => (((Math.floor(v) % 2) + 2) % 2);
  for (const s of [-1, 1]) {
    const l = s < 0 ? "d" : "e", fora = s > 0 ? "west" : "east";
    G(`asa_${l}`, "corpo", [s * 9, 11.5, -2]);
    // e5: asa = o lado do bloco do meio (|x| 7–11, y 4,5–11,5), o alto tombado 12° para dentro (o ombro desce em
    // curva); 2 fileiras de penas largas em camadas: cada fileira clareia em cima e escurece embaixo, as pontas
    // separadas a cada 3 px só na metade de baixo; coberteiras marrons em escamas no alto; pontas de baixo em plano
    // e6 (e5: faixas verticais = caixote de madeira): a frente da asa recolhe para dentro (abraça o corpo redondo);
    // de lado, 3 penas GRANDES em diagonal (descem para trás), cada uma clara em cima e na frente e escurecendo até a
    // beira de baixo/de trás, que é 1 linha escura; a frente da asa (bordo) é lisa, só a luz
    const rot = { rot: R(0, s * 10, s * 12), pivo: [s * 9, 11.5, -2] };
    // e8 (crítico 1: "tábua de ferrugem salpicada, franja escura pingando"): ≥ 70 % laranja #e6804a; marrom só nas
    // 2 fileiras de cima (beira serrilhada); 3 penas grandes em diagonal, cada uma com 1 px de luz #f49a5e na beira de
    // cima e 1 linha #b4522e na beira de baixo; sem salpico (o laranja saiu da matéria)
    const pena = (a, y, t0) => {
      // e9 (crítico 2: mosaico, #b4522e 21 %, marrom no meio): coberteiras #743628 em escamas só no alto (y > 10),
      // 3 penas de 3 px #e6804a com 1 px de luz #f49a5e em cima e a linha #b4522e (~11 %) só entre elas
      if (y > 10 + serra(a) * 0.5) return L("cmarrom", 3 + (serra(a / 2) ? 0.3 : 0));
      const u = a + 7 - (9.5 - y) * 0.9, w = ((u % 3.5) + 3.5) % 3.5;
      return L("claranja", w < 0.9 ? 0 : w > 3.1 ? 3 : t0 + (y < 6 ? 0.3 : 0));
    };
    C(`asa_${l}`, [s > 0 ? 7 : -11, 4.5, -7], [4, 7, 10], (f, x, y, z) => {
      if (f === "up") return L("cmarrom", 1 + (z > 0 ? 0.4 : 0));
      if (f === "down") return L("claranja", 3);
      if (f === fora) return pena(z, y, 1 + (z > 1 ? 0.3 : 0));
      if (f === "north") return y > 9.5 ? L("cmarrom", 1.2) : L("claranja", 0.8 + (9.5 - y) * 0.12 + (Math.abs(x) > 9.5 ? 0.5 : 0));
      if (f === "south") return pena(Math.abs(x), y, 1.4);
      return L("cmarrom", 2.6);
    }, { nome: `asa_${l}`, ...rot });
    const PO = ["OOOOOOOOOO", "OOOOOOOOOO", "OO.OOO.OOO", "O..OO..OO.", "...O...O.."];
    C(`asa_${l}`, [s * 9.5, 3, -7], [0, 5, 10], (f, x, y, z) => {   // e9: nenhuma pena abaixo de y 3 (as pontas faziam saia)
      const k = Math.floor(z + 7), j = Math.floor(8 - y), Ln = PO[j];
      if (!Ln || Ln[k] !== "O") return null;
      return L("claranja", 1 + j * 0.25 + (k % 3 === 2 ? 0.6 : 0));   // e8: pontas laranja (sem franja escura)
    }, { nome: `asa_${l}_pontas`, ...rot });
  }
  return "asas ok";
};
