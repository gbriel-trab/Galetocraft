// Cocórion #005 — v41: o que faltava de FIDELIDADE, sobretudo de PERFIL (dono, 23/11: "Continue com tudo que falta").
// Roda depois de 'v40' e antes de 'nomes'. A perna dobrada (digitígrada) vem da animação idle (coxa para a frente,
// canela para trás, pé plano, raiz descendo o que o pé subiu); aqui fica a geometria e a pintura:
//  - PEITO ESTUFADO (ficha de perfil): o peito avança 1,5 u e o peito de baixo 0,9 u; as lapelas vão junto para a frente (z −5,58);
//  - FITA VERMELHA LONGA: as 2 pontas da faixa viram 2 fitas limpas e largas (cauda de andorinha na ponta), caindo em
//    diagonal do nó quase até o tornozelo, giradas para aparecer de frente e de perfil (eram pixels quebrados);
//  - PÉ MAIOR: dedos da frente 1,5 → 2 de largura; o de trás 3 → 4 de comprimento;
//  - COXAS FOFAS: as penas brancas da beira da coxa (fora, frente de fora, trás) crescem 3,8 → 5,2 e ganham dentes.
window.PARTE_v41 = () => {
  const { C, tom } = PC, K = window.K;
  const acha = n => Cube.all.find(c => c.name === n);
  const upd = c => c.preview_controller.updateGeometry(c);
  // ---------- PEITO ESTUFADO ----------
  { const c = acha("peito"); if (c) { c.from[2] -= 1.5; upd(c); } }
  { const c = acha("peito_baixo"); if (c) { c.from[2] -= 0.9; upd(c); } }
  for (const l of ["d", "e"]) for (const k of [0, 1]) {
    const c = acha(`gola_lapela_${l}_${k}`); if (!c) continue;
    c.from[2] = c.to[2] = -5.58; c.origin[2] = -5.58; upd(c);
  }
  // ---------- FITA VERMELHA LONGA ----------
  { const c = acha("faixa_pontas"); if (c) { PC.pintores.delete(c.uuid); c.remove(); } }
  const fita = (f, i, j, w, h) => {
    const t = j / (h - 1);
    const dentro = (cx, hw, tmax) => {
      if (t > tmax) return null;
      const d = i + 0.5 - cx, rabo = t > tmax - 0.1 && Math.abs(d) < 0.6;      // cauda de andorinha na ponta
      if (Math.abs(d) > hw || rabo) return null;
      if ((j + Math.floor(i / 2)) % 6 === 0) return tom("rverm", 3);           // dobra
      return tom("rverm", Math.abs(d) > hw - 1 ? 2 : 1);
    };
    return dentro(2.2 + t * 2.2, 1.7 - t * 0.4, 1) || dentro(5.6 + t * 1.6, 1.5 - t * 0.4, 0.78);
  };
  C("corpo", [-12, 4.5, -2.5], [8, 17, 0], fita, { nome: "faixa_pontas", rot: [0, -35, 14], pivo: [-5, 21, -2.5] });
  // ---------- PÉ MAIOR ----------
  for (const l of ["d", "e"]) {
    for (const k of [0, 1, 2]) { const c = acha(`dedo_${l}_${k}`); if (c) { c.from[0] -= 0.25; c.to[0] += 0.25; upd(c); } }
    const t = acha(`dedo_${l}_tras`); if (t) { t.to[2] += 1; upd(t); }
  }
  // ---------- COXAS FOFAS ----------
  const fofa = K.penaEstreita("rbranco", 0, { eixo: "j", raiz: "ini", ponteira: 2, dentes: "ini" });
  for (const l of ["d", "e"]) for (const n of [`pena_coxa_${l}_frente_1`, `pena_coxa_${l}_fora`, `pena_coxa_${l}_tras`]) {
    const c = acha(n); if (!c) continue;
    c.from[1] -= 1.4; upd(c); PC.pintores.set(c.uuid, fofa);
  }
  return Cube.all.length;
};
"ok";
