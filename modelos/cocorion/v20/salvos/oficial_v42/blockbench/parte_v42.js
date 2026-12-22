// Cocórion #005 — v42: ROSTO E CRISTA fiéis à ficha (auditoria só da cabeça, REVISOR.md §4/§5/§10; dono, 23/11:
// "Aplique agora o revisor apenas no rosto e crista dele especificamente"). Roda depois de 'v41' e antes de 'nomes'.
// Mantém os ossos da cabeça Braviary e a animação; muda forma, tamanho e pintura. Coordenadas: as da cabeça JÁ descida
// (cubo da cara y 39,5–45,5, frente z −5,5; olhos y 41,5–43,5; sobrancelha y 43,7–44,3).
//  - V VERMELHO rente à cara: 1 plano por lado do centro (acima do bico) subindo para fora por cima do olho, com a
//    sobrancelha preta na beira de baixo (ficha); saem as correntes que subiam acima da cabeça como chifres (−2);
//  - CRISTA mais larga (ficha de costas: ~1,5 × a cabeça): juba2 8,4 → 10, juba3 6,4 → 8 (+ franja e tufos juntos) e
//    1 fileira de pontas na ponta da juba (Braviary: hair_tuft_back) (+1);
//  - TOPETE da frente: a pena do meio da auréola fica alta (4,6 → 6,5) e com a ponta curvando para a frente; as laterais
//    crescem (4,3 → 5,5);
//  - MECHAS de trás: as 2 plumas ficam finas (2 u) e longas (7 + 5), a ponta descendo em onda (eram placas subindo);
//  - BICO com gancho: o gancho afina (2 → 1,4) e escurece, para ler ponta curva e não "bico de pato";
//  - CICATRIZES: X vermelho na testa (face de cima, de um lado só) e risco na bochecha (pena de baixo da têmpora).
window.PARTE_v42 = () => {
  const { C, tom } = PC, K = window.K;
  const acha = n => Cube.all.find(c => c.name === n);
  const osso = n => Group.all.find(g => g.name === n);
  const upd = c => c.preview_controller.updateGeometry(c);
  const tira = n => { const c = acha(n); if (c) { PC.pintores.delete(c.uuid); c.remove(); } };
  const embrulha = (n, f) => { const c = acha(n); if (!c) return; const velho = PC.pintores.get(c.uuid); PC.pintores.set(c.uuid, f(velho)); };
  // ---------- V VERMELHO rente à cara ----------
  for (const l of ["d", "e"]) { tira(`v_${l}`); tira(`v_${l}_ponta`); }
  const faixaV = (f, i, j, w, h) => {
    const fora = i >= w - 1 && j === 0;                                          // ponta de fora chanfrada
    if (fora) return null;
    return tom("rverm", j === 0 ? 1 : 2);
  };
  for (const s of [-1, 1]) {
    const x0 = s > 0 ? 0.3 : -4.1;
    // v42b (dono: "Tampou o olho dele agora"): o giro estava invertido (a ponta de fora descia e cruzava o olho); agora
    // sobe para fora, a faixa fica 0,3 mais alta e mais fina (1,3): o olho 2×2 fica inteiro embaixo da sobrancelha
    C("cabeca", [x0, 43.3, -5.62], [3.8, 1.3, 0], faixaV, { nome: `v_rosto_${s > 0 ? "e" : "d"}`, rot: [0, 0, -s * 26], pivo: [s * 0.3, 43.95, -5.62] });
  }
  // ---------- CRISTA mais larga ----------
  const alarga = (n, novo) => { const c = acha(n); if (!c) return; const m = (c.from[0] + c.to[0]) / 2; c.from[0] = m - novo / 2; c.to[0] = m + novo / 2; upd(c); };
  alarga("juba2", 10); alarga("juba2_franja", 10); alarga("juba3", 8);
  for (const [n, dx] of [["juba2_lado_d", 0.8], ["juba2_lado_e", -0.8]]) {   // tufos acompanham a beira (x do Blockbench)
    const c = acha(n); if (c) { c.from[0] += dx; c.to[0] += dx; c.origin[0] += dx; upd(c); }
  }
  { // fileira de pontas na ponta da juba (vista de costas: massa espetada, não 1 chifre). A juba3 aponta para trás,
    // então a fileira é um plano DEITADO no fim dela (de frente para quem olha de costas), pontas na beira de cima
    const j3 = acha("juba3"), y = j3.to[1] - 0.4, z0 = j3.from[2] - 1.4;
    C("juba3", [-4.2, y, z0], [8.4, 0, 4.6], (f, i, j, w, h) => {
      const p = i % 3;
      if ((j === 0 && p !== 1) || (j === 1 && p === 0)) return null;              // pontas de 3 px, a do meio mais longa
      return tom("rbranco", j <= 1 ? 1 : j === h - 1 ? 3 : 2);
    }, { nome: "juba3_pontas", rot: [0, 0, 0], pivo: [0, y, 0] });
  }
  // tufos de lado na juba e na juba3 (Braviary: hair_tuft_left/right em cada elo): o contorno de frente e de costas
  // fica espetado, não "caixa" (+4)
  const tufo = K.penaEstreita("rbranco", 0, { eixo: "j", raiz: "fim", dentes: "ini" });
  for (const s of [-1, 1]) {
    const l = s > 0 ? "e" : "d";
    C("juba", [s * 3.25, 45.5, -1], [0, 3.4, 3.6], tufo, { nome: `juba_lado_${l}`, rot: [6, 0, s * 50], pivo: [s * 3.25, 47, 0.8] });
    C("juba3", [s * 4.05, 55, -1], [0, 3.4, 3.4], tufo, { nome: `juba3_lado_${l}`, rot: [8, 0, s * 48], pivo: [s * 4.05, 56.5, 0.7] });
  }
  // ---------- TOPETE da frente ----------
  { const g = osso("crista_m_0"); if (g) g.rotation[0] = 8; }                     // script −8: quase em pé
  { const g = osso("crista_m_1"); if (g) g.rotation[0] = -18; }                   // script +18: ponta para a frente
  { const c = acha("crista_m_1"); if (c) { c.to[1] = c.from[1] + 6.5; upd(c); } }
  for (const l of ["d", "e"]) { const c = acha(`crista_lado_${l}2`); if (c) { c.to[1] = c.from[1] + 5.5; upd(c); } }
  // ---------- MECHAS de trás finas e longas ----------
  const afina = (n, larg, L) => { const c = acha(n); if (!c) return; const m = (c.from[2] + c.to[2]) / 2; c.from[2] = m - larg / 2; c.to[2] = m + larg / 2; c.to[1] = c.from[1] + L; upd(c); };
  afina("crista_p1_0", 2.2, 7); afina("crista_p1_1", 1.8, 5.3); afina("crista_p2_0", 2, 6); afina("crista_p2_1", 1.6, 4.8);
  { const g = osso("crista_p1_1"); if (g) g.rotation[0] = 10; }                   // ponta descendo (era −44, subindo)
  { const g = osso("crista_p2_1"); if (g) g.rotation[0] = 8; }
  // ---------- BICO: gancho fino e escuro ----------
  { const c = acha("bico_gancho"); if (c) { c.from[0] = -0.7; c.to[0] = 0.7; upd(c);
    PC.pintores.set(c.uuid, (f, i, j, w, h) => f === "up" ? tom("rbico", 2) : f === "down" ? tom("rbico", 4)
      : (f === "east" || f === "west") ? (j >= h - 1 ? tom("rbico", 4) : tom("rbico", 2.5 + j * 0.6)) : tom("rbico", 3 + j * 0.5)); } }
  // ---------- CICATRIZES ----------
  // X na testa: face de cima da cabeça, perto da frente, de um lado só (ficha: riscos finos cruzando)
  const XT = new Set(["4,0", "5,1", "6,2", "6,0", "4,2"]);
  embrulha("cabeca", velho => (f, i, j, w, h) => (f === "up" && XT.has(`${i},${j}`)) ? tom("ccic", 1) : velho(f, i, j, w, h));
  embrulha("pena_tempora_e_1", velho => (f, i, j, w, h) => ((i === w - 2 && j === 1) || (i === w - 3 && j === 0) || (i === w - 4 && j === 0)) ? tom("ccic", 1) : velho(f, i, j, w, h));
  return Cube.all.length;
};
"ok";
