// Cocórak — ASAS (parte 4/6). v47: refeitas pelo estudo da ficha DE FRENTE (dono: "ainda é possível melhorar muito
// essas asas, veja o modelo original de frente e estude ele a fundo").
//
// O que a ficha de frente mostra: a asa NÃO é uma placa colada no lado. É uma MASSA grossa de penas que envolve a
// lateral do corpo redondo e faz o contorno de fora (como um parêntese "( )"): começa no ombro, sob a gola creme,
// desce até a altura da coxa, ocupa ~1/4 da largura de cada lado, com penas verticais, 1 marca roxa curva perto do
// ombro e pontas de pena caindo embaixo. De frente: o meio dourado com o redemoinho grande + as 2 asas nas laterais.
// (Até a v46 a asa era uma placa de 5 de grossura, vista DE QUINA de frente — lia "tira" e o corpo lia bloco maciço.)
//
// Regra do Estudo 6: geometria ABERTA (asa em T) e o idle fecha (z ∓88°). Coordenadas da asa aberta:
// d = distância ao ombro (|x| − ax; fechada vira ALTURA: d 0 = y 38), y = grossura (fechada vira x: y−ay = −4 → x 13,
// +6 → x 23), z = fundo (frente −z).
//   ▸ topo  d 0–5   grossura 8 (x 14–22)  z −16 → 4
//   ▸ meio  d 5–13  grossura 10 (x 13–23) z −19,6 → 6   (a frente meio u à frente da barriga: sem plano coincidente)
//   ▸ baixo d 13–17 grossura 8 (x 14–22)  z −18 → 4     (termina em y 21, acima da coxa)
//   ▸ 2 franjas em plano (frente e fora) com pontas de 4 u caindo sobre a coxa.
window.PARTE_asas = () => {
  const { G, C, tom, X } = PC, K = window.K;
  G("cocorak", null, [0, 0, 0]);
  G("corpo", "cocorak", K.PIV.corpo);
  const [ax, ay, az] = K.PIV.asa;
  // traço por pontos com raio variável (a, b, r) → dentro?
  const traco = (P) => (a, b) => {
    for (let k = 0; k + 1 < P.length; k++) {
      const [pa, pb, pr] = P[k], [qa, qb, qr] = P[k + 1], da = qa - pa, db = qb - pb;
      const t = Math.max(0, Math.min(1, ((a - pa) * da + (b - pb) * db) / (da * da + db * db)));
      if (Math.hypot(a - pa - t * da, b - pb - t * db) <= pr + t * (qr - pr)) return true;
    }
    return false;
  };
  // FACE DA FRENTE (d, t: t = 0 na beira de FORA → 10 na de dentro): marca roxa curva perto do ombro, como na ficha
  // de frente — sai de fora-alto, desce para dentro e termina em gancho
  // v48: na escala da asa grande (d 0–31, t 0–13)
  const MARCA_F = [[3, 1.5, 1.3], [6, 3, 1.8], [9.5, 5, 2.0], [13, 7, 1.9], [15.5, 8.2, 1.5], [17, 6.8, 1.2], [16.3, 5.2, 0.9]];
  const roxoF = K.marca(traco(MARCA_F));
  // FACE DE FORA (d, z): o redemoinho grande da asa (gancho no alto perto do ombro-frente, traço descendo para trás)
  const SW = [[24, 6, 1.4], [21, 3, 2.0], [18, 0, 2.5], [15, -3, 2.8], [12, -6, 2.8]];   // v48: escala da asa grande
  for (let k = 0; k <= 9; k++) { const a = (-30 - k * 30) * Math.PI / 180, r = 5.5 - k * 0.38; SW.push([8.5 + r * Math.cos(a), -10 - r * Math.sin(a), 2.7 - k * 0.14]); }
  const roxoL = K.marca(traco(SW));
  const luz = (d) => 0.8 + Math.max(0, Math.min(31, d)) / 31 * 1.4;   // claro no ombro → mais escuro embaixo (estudo 2: ~10 %)
  for (const [s, l] of [[-1, "d"], [1, "e"]]) {
    const osso = `asa_${l}`;
    G(osso, "corpo", [s * ax, ay, az]);
    const massa = (de, tam) => (f, i, j, w, h) => {
      if (f === "north") {                           // FRENTE (fechada): i = comprimento, j = grossura (0 = fora)
        const d = Math.abs(de[0] + i + 0.5) - ax, t = j + (ay + 8 - (de[1] + tam[1]));
        const r = roxoF(d, t); if (r) return r;
        const pena = (Math.floor(t + 1) % 3 === 0 && d > 2) ? 0.7 : 0;   // penas verticais, só 1 tom (sem contorno)
        return PC.sv("kouro", luz(d) - 0.8 + pena + (t < 1.5 ? 0.6 : 0), i, j);
      }
      if (f === "up") {                              // FORA (fechada): i = comprimento (espelhado), j = fundo
        const d = Math.abs(de[0] + (w - 1 - i) + 0.5) - ax, z = de[2] + j + 0.5;
        const r = roxoL(d, z); if (r) return r;
        const pena = (Math.floor(z + 40) % 4 === 0 && d > 3) ? 0.7 : 0;
        return PC.sv("kouro", luz(d) - 0.2 + pena, i, j);
      }
      if (f === "south") return PC.sv("kouro", luz(Math.abs(de[0] + (w - 1 - i) + 0.5) - ax) + 0.8, i, j);
      if (f === "down") return tom("kouro", 3);
      return tom("kouro", 2);
    };
    const M = (nome, d0, d1, y0, y1, z0, z1) => {
      const de = [X(s, ax + d0, ax + d1)[0], ay + y0, z0], tam = [d1 - d0, y1 - y0, z1 - z0];
      C(osso, de, tam, massa(de, tam), { nome: `asa_${l}_${nome}` });
    };
    // v48 — dono: "as asas começam no topo dos ombros e descem até o final das coxas [...] essas asas minúsculas
    // ridículas". Asa GRANDE, do topo do ombro (y 43) ao fim da coxa (y 12), em crescente (estreita no ombro, larga no
    // meio), cobrindo a lateral do corpo inteira, da frente da barriga até as costas:
    M("topo", 0, 6, -2, 5, -15, 5);          // y 43–37, x 15–22
    M("alto", 6, 14, -4, 7, -19, 8);         // y 37–29, x 13–24
    M("meio", 14, 24, -5, 8, -20.6, 10);     // y 29–19, x 12–25 (frente meio u à frente da barriga caída, z −20)
    M("baixo", 24, 31, -4, 7, -18, 8);       // y 19–12, x 13–24 (cobre o lado de fora da coxa, como na ficha)
    // franjas: pontas em V de 4 u caindo da beira de baixo (raiz 1 tom mais escura, ponta clara; sem contorno)
    const ponta = (n, largura, comp) => (u, d) => {
      const p = ((u / (largura / n)) % 1 + 1) % 1, dente = 1 - Math.abs(2 * p - 1);
      return d < 0.6 + comp * dente;
    };
    const pf = ponta(4, 11, 4);
    const frente = [X(s, ax + 30, ax + 35)[0], ay - 4, -18.1];
    C(osso, frente, [5, 11, 0], (f, i, j, w, h) => {
      const d = Math.abs(frente[0] + i + 0.5) - ax - 30;
      if (!pf(j, d)) return null;
      return tom("kouro", d > 2.5 ? 1 : d > 1 ? 2 : 3);
    }, { nome: `asa_${l}_franja_frente` });
    const pfo = ponta(6, 26, 4);
    const fora = [X(s, ax + 30, ax + 35)[0], ay + 7.1, -18];
    C(osso, fora, [5, 0, 26], (f, i, j, w, h) => {
      const d = Math.abs(fora[0] + (w - 1 - i) + 0.5) - ax - 30;
      if (!pfo(j, d)) return null;
      return tom("kouro", d > 2.5 ? 1 : d > 1 ? 2 : 3);
    }, { nome: `asa_${l}_franja_fora` });
  }
  return Cube.all.length;
};
"ok";
