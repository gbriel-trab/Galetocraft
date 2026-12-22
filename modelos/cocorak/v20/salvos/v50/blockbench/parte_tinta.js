// Cocórak #004 v20 (ficha nova, 22/11) — TINTA do esboço (cores lisas por material, modo econômico) e os PIVÔS
// compartilhados por todas as partes. Carregar antes das partes: RECARREGAR(['tinta', ...]).
// Altura 64 u = 3,5 blocos (densidade 1,14, faixa dos corpulentos do Cobblemon). Frente = −z; x negativo = lado
// direito ("_d"), na convenção Bedrock de PC.C/PC.G.
window.PARTE_tinta = () => {
  const { tom } = PC;
  const q = v => Math.max(0, Math.min(4, Math.round(v)));
  const K = window.K = {};
  // pivôs (juntas)
  K.PIV = {
    corpo: [0, 14, 0], pescoco: [0, 37, -6], cabeca: [0, 43, -11], crista: [0, 55, -11],
    asa: [17, 43, -1],   /* v48 — dono: a asa começa no TOPO do ombro (era y 38) */   // v21: pivô NA lateral do corpo (antes x 19 por fora: a asa ficava solta) cauda: [0, 20, 13], cauda2: [0, 30, 22], cauda3: [0, 45, 27],
    coxa: [14, 16, 0],   /* v33: coxa grande e à mostra */ canela: [12, 8, 0], pe: [12, 3, -1],
  };
  // volume liso: cima 1 tom mais claro, baixo 1 mais escuro, costas 1 mais escuras; última linha das laterais escurece
  K.liso = (r, base = 2) => (f, i, j, w, h) => {
    if (f === "up") return tom(r, q(base - 1));
    if (f === "down") return tom(r, q(base + 1));
    if (j >= h - 1 && h > 3) return tom(r, q(base + 1));
    return tom(r, q(base + (f === "south" ? 1 : 0)));
  };
  // desenho por linhas de caracteres em qualquer face (cada char → [rampa, tom]); "." = transparente
  K.mapa = (linhas, cores, fundo) => (f, i, j, w, h) => {
    const L = linhas[Math.floor(j * linhas.length / h)] || "";
    const ch = L[Math.floor(i * L.length / w)];
    if (ch && cores[ch]) return tom(...cores[ch]);
    return fundo ? fundo(f, i, j, w, h) : null;
  };
  // pena em plano (Des.lingua): raiz 1 tom mais escura, ponta clara
  K.pena = (rampa, w, h, base = 1, perfil = "folha") => {
    const d = new PC.Des(w, h);
    d.lingua([w / 2, 0.3], [w / 2, h - 0.4], w * 0.98, { rampa, tons: [q(base + 1), q(base), q(base - 1), q(base - 1)], sombra: 1, perfil, cobre: 0.38 });
    return d.pintor();
  };
  // franja de pontas em V na beira de baixo de um plano (penas que caem): n pontas
  K.franja = (rampa, w, h, base = 1, n = 3) => (f, i, j) => {
    const L = w / n, k = (i + 0.5) % L, meio = Math.abs(k - L / 2) / (L / 2);   // 0 no bico da ponta, 1 na divisa
    const ponta = Math.floor((i + 0.5) / L), alt = [0.5, 1, 0.75][ponta % 3];   // v39 — revisor: dentes irregulares (2, 4, 3)
    const fundoPonta = Math.round((h - 1) * alt) - Math.floor(meio * Math.min((h - 1) * alt, L * 0.9));
    if (j > fundoPonta) return null;
    return tom(rampa, q(base));   // v45 — estudo 2 §1.3: sem contorno escuro automático na beira do recorte
  };
  // ---------------- PINTURA (fase 2, depois do "segue" do esboço, 22/11) ----------------
  // PENAS: fileiras de mechas pontudas (ponta para baixo), desencontradas a cada fileira; a ponta da mecha de cima
  // pega luz, logo embaixo dela 1 linha de sombra; VOLUME pelo y do MUNDO (o.y0..o.y1: claro em cima, escuro embaixo,
  // contínuo entre caixas empilhadas), frente um pouco mais clara, lados +0,3, costas +0,6, base +1,4; pontilhado só
  // na passagem entre tons (PC.sv, estudo 2). o.extra(f, x, y, z) → cor ou null (marcas roxas por cima).
  const H = (a, b) => { const x = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453; return x - Math.floor(x); };
  K.penas = (rampa, de, tam, o = {}) => {
    const y0 = o.y0 ?? de[1], y1 = o.y1 ?? (de[1] + tam[1]), base = o.base ?? 1.6, amp = o.amp ?? 1.3;
    const P = o.passo ?? 8, LW = o.largura ?? 8;
    return (f, i, j, w, h) => {
      // posição no mundo do texel (antes dos giros): x/z ao longo da face, y da linha
      let x = de[0] + tam[0] / 2, y = de[1] + tam[1] - j - 0.5, z = de[2] + tam[2] / 2, u = i;
      if (f === "north" || f === "south") x = de[0] + i + 0.5;
      if (f === "east" || f === "west") { z = de[2] + (f === "east" ? w - 1 - i : i) + 0.5; u = Math.round(z * 1) + 50; }
      if (f === "up" || f === "down") { x = de[0] + i + 0.5; z = de[2] + j + 0.5; y = f === "up" ? de[1] + tam[1] : de[1]; }
      if (o.extra) { const c = o.extra(f, x, y, z, i, j, w, h); if (c) return c; }
      // v45 — estudo 2 §1.1/§1.6 (luz pintada FRACA, o motor faz o resto): topo +1 tom, frente +1, lados 0,
      // costas −1, base −1 (nunca mais escura: o motor já escurece a base); degradê vertical de ~1,6 tom (≈10 %)
      if (f === "up") return PC.sv(rampa, base - 1, i, j);
      if (f === "down") return tom(rampa, q(base + 1));
      let v = base - 0.8 + 1.6 * Math.min(1, Math.max(0, (y1 - y) / (y1 - y0)));
      v += f === "south" ? 1 : (f === "east" || f === "west") ? 0 : -1;
      // v46 — dono (de frente lia BLOCO): a frente pintada REDONDA — mais clara no meio, 1 tom mais escura nas pontas
      if (f === "north" && o.redondo) v += 1.1 * Math.min(1, Math.pow(Math.abs(x) / o.redondo, 2));
      return K.mecha(rampa, v, (o.topo ?? y1) - y, u, i, j, P, LW);
    };
  };
  // uma mecha: d = distância ao longo da pena (0 = raiz em cima), u = posição de lado; fileiras desencontradas.
  // 1ª pintura (22/11) lia CORTIÇA: o pontilhado caía no corpo todo e as mechas de 5 u viravam ruído. Agora o tom-base
  // é o degradê vertical com pontilhado SÓ na passagem (dth), e a ponta/sombra são ±1 tom INTEIRO, sem pontilhado.
  // v44 — dono: "pintura limpa, como o Tyranitar"; as fileiras de mechas (ponta clara + sombra) em todo o corpo eram
  // ruído no jogo. K.LIMPO = só o tom-base do volume (degradê suave, pontilhado só na passagem).
  K.LIMPO = true;
  K.SEM_CONTORNO = true;   // v45
  K.mecha = (rampa, v, d, u, i, j, P = 7, LW = 7) => {
    const t0 = PC.dth(v, i, j, 1);
    if (K.LIMPO) return tom(rampa, q(t0));
    const k = Math.floor(d / P), t = d - k * P;
    const L = LW + (H(k, 3) > 0.5 ? 1 : 0), c = (((u + k * 3 + Math.floor(H(k, 7) * L)) % L) + L) % L;
    const ponta = Math.max(0, 2.6 * (1 - Math.abs(c + 0.5 - L / 2) / (L / 2)));     // quanto a ponta de cima desce
    if (k > 0 && t < ponta) return tom(rampa, q(t0 - 1));                            // ponta da mecha de cima: luz
    if (k > 0 && t < ponta + 1) return tom(rampa, q(t0 + 1));                        // sombra embaixo da ponta
    return tom(rampa, q(t0));
  };
  // ESCAMAS das pernas: anéis de 2 linhas (claro · escuro) com a frente mais clara e os lados mais escuros
  K.escamas = (rampa, de, tam, o = {}) => (f, i, j, w, h) => {
    if (f === "up") return tom(rampa, 1);
    if (f === "down") return tom(rampa, 3);
    const y = de[1] + tam[1] - j - 0.5, anel = Math.floor(y / 2) % 2;
    let v = (o.base ?? 2) + (anel ? 0.9 : -0.3) + (f === "north" ? -0.3 : f === "south" ? 0.5 : 0.2);   // v25: anéis com mais contraste (revisor: canela lê de longe)
    if (Math.floor(y) % 2 === 0 && anel) v += 0.4;                                     // costura entre anéis
    if (o.aneis && f !== "up" && f !== "down" && Math.floor(y) % o.aneis === 0) return tom(rampa, 4);   // v27: anel escuro de 1 px (canela)
    return PC.sv(rampa, v, i, j, 9);
  };
  // v35: contorno de 1 px em volta de um pintor recortado (pena em plano): texel cheio com vizinho vazio → tom da borda
  K.contorno = (pintor, rampa, t) => (f, i, j, w, h) => {
    const c = pintor(f, i, j, w, h); if (!c) return c;
    if (K.SEM_CONTORNO) return c;   // v45 — estudo 2 §1.3: o Cobblemon não contorna os planos (a borda é a cor da pena)
    const vazio = (a, b) => a < 0 || b < 0 || a >= w || b >= h || !pintor(f, a, b, w, h);
    return vazio(i - 1, j) || vazio(i + 1, j) || vazio(i, j + 1) ? tom(rampa, t) : c;
  };
  // borda dura de uma marca: dentro(x, y) → o texel na borda (vizinho de fora) fica 1 tom mais escuro
  K.marca = (dentro, rampa = "kroxo") => (x, y) => {
    if (!dentro(x, y)) return null;
    const borda = !dentro(x + 1, y) || !dentro(x - 1, y) || !dentro(x, y + 1) || !dentro(x, y - 1);
    return tom(rampa, borda ? 3 : 2);   // v45: borda do roxo só 1 passo (o passo novo é pequeno)
  };
  return 0;
};
"ok";
