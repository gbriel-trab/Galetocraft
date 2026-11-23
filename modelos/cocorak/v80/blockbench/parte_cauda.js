// Cocórak v80 — CAUDA (23/11). Mapas da ficha: de perfil, pluma de z ≈ 20 (frente) a 48 (trás), de y ≈ 15 a 63, o alto
// curvando para a frente; de costas, a largura do corpo (±15) no meio e afinando para cima (±6 em y 50).
// Estudo 12b: corrente que afina e gira (base → meio, o mais largo → alto) + contorno de perfil em plano recortado
// pela própria ficha (só aparece onde passa das caixas). Pintura = ficha projetada (as faixas roxas atravessam as caixas).
window.PARTE_cauda = () => {
  const { G } = PC, K = window.K;
  // (23/11, "subir a nota") de costas o verso do leque era parede dourada lisa: penas em camadas (as mesmas da asa)
  // SÓ nas faces viradas para trás — o perfil e a frente da cauda (aprovados) não mudam
  const PENAS_COSTAS = K.penasTom({ y0: 66, fl: 10, fw: 8, soCostas: true });
  G("cauda", "corpo", [0, 22, 16]);
  // (23/11, teste no jogo) o bloco de base "cauda1" (girado −25°) escapava pela lateral do leque visto de trás — no jogo
  // lia um "palito" claro espetado; de perfil ele já ficava todo coberto, e a ligação nova (cauda_base) faz o papel
  // dele. Saiu.
  G("cauda2", "cauda", [0, 30, 28]);
  K.CP("cauda2", [-14, 28, 21], [28, 16, 24], { cima: "perfil", frente: "perfil", so: ["kouro", "kroxo", "kcreme"], tom: PENAS_COSTAS, volume: K.OVO_CAUDA }, { nome: "cauda2", rot: [-10, 0, 0], pivo: [0, 36, 33] });
  K.CP("cauda2", [-10, 28.5, 18], [20, 15, 30], { cima: "perfil", frente: "perfil", so: ["kouro", "kroxo", "kcreme"], tom: PENAS_COSTAS, volume: K.OVO_CAUDA }, { nome: "cauda2_cruz", rot: [-10, 0, 0], pivo: [0, 36, 33] });   // seção em cruz
  K.CP("cauda2", [-9, 44, 24], [18, 12, 18], { cima: "perfil", frente: "perfil", so: ["kouro", "kroxo", "kcreme"], tom: PENAS_COSTAS, volume: K.OVO_CAUDA }, { nome: "cauda3", rot: [10, 0, 0], pivo: [0, 50, 33] });
  // ponta do gancho (ficha de perfil: y 55–63, curvando para a frente): volume, para o contorno não ficar papelão no 3/4
  K.CP("cauda2", [-5, 54, 27], [10, 5, 12], { cima: "perfil", frente: "perfil", so: ["kouro", "kroxo", "kcreme"], tom: PENAS_COSTAS, volume: K.OVO_CAUDA }, { nome: "cauda4", rot: [24, 0, 0], pivo: [0, 56, 32] });
  // contorno de perfil: plano no meio (x 0) com a silhueta e as faixas da ficha; transparente fora da ficha e na
  // frente da cauda (z < 18, onde fica o corpo)
  const plano = K.proj({ vista: "perfil", transparente: true, so: ["kouro", "kroxo", "kcreme"], semLuz: true });
  const desenha = (f, i, j, w, h) => (16 + (w - 1 - i) + 0.5 < 18 ? null : plano(f, i, j, w, h));
  const c = PC.C("cauda", [0, 14, 16], [0, 52, 36], desenha, { nome: "cauda_contorno" });
  plano.cubo = c; plano.de = [0, 14, 16]; plano.tam = [0, 52, 36];
  // 2 camadas de contorno a mais (x ±6, abrindo 8° para trás, como o leque do Braviary): de 3/4 a beira da pluma vira
  // penas em camadas em vez da quina reta das caixas. Só até y 54 (o gancho fica com o plano do meio).
  for (const s of [-1, 1]) {
    const pl = K.proj({ vista: "perfil", transparente: true, so: ["kouro", "kroxo", "kcreme"], semLuz: true });
    const de = [s * 6, 14, 16], tam = [0, 40, 34];
    const ds = (f, i, j, w, h) => (de[2] + (w - 1 - i) + 0.5 < 19 ? null : pl(f, i, j, w, h));
    const cs = PC.C("cauda", de, tam, ds, { nome: `cauda_contorno_${s > 0 ? "e" : "d"}`, rot: [0, 8 * s, 0], pivo: [s * 6, 30, 18] });
    pl.cubo = cs; pl.de = de; pl.tam = tam;
  }
  // UROPÍGIO (dono, 23/11: "conecte a cauda ao corpo de forma natural e bonita"): de perfil havia um VÃO de 3–8 u entre
  // as costas (z 13–15) e a frente do leque (z 18–24), de y 28 a 58 — a cauda parecia encostada atrás. Na ficha as costas
  // seguem sem quebra para a base da pluma. Bloco no osso da base (balança com a cauda), metido 5 u dentro das costas e
  // 4 u dentro do leque, com o alto subindo para trás (a curva da sela entre a nuca e a pluma).
  // dono: "a cauda tem que sair mais de baixo, tá saindo das costas dele" — o alto da ligação subia até y 43 logo atrás
  // da nuca; na ficha de perfil a pluma só encosta no corpo abaixo de y ~36 (acima disso é a sela, vazia). A ligação
  // desceu 6 u: sai do traseiro (alto em y 34 na costa do corpo, z 13) e sobe até y ~37,5 dentro do leque.
  // (teste no jogo, 23/11) com ±11 a quina de baixo da ligação passava da silhueta do corpo e aparecia, de trás e de
  // lado, como uma laje espetada; só a parte de cima deixava um vão de perfil entre as costas e o pé da cauda (y 18–30).
  // Fica a altura toda, mas ±7: por dentro do corpo e das coxas, só preenche o vão
  // volume do CORPO (é o traseiro, não a pluma): com o ovo da cauda o pé dela ficava claro com o fundo escuro e lia
  // caixa entre as pernas, de costas
  K.CP("cauda", [-7, 16, 8], [14, 19, 18], { cima: "perfil", frente: "perfil", so: ["kouro", "kroxo", "kcreme"], tom: PENAS_COSTAS, volume: K.OVO_CORPO },
    { nome: "cauda_base", rot: [22, 0, 0], pivo: [0, 25, 17] });
  // divisórias sutis (23/11): as faces da frente dos blocos da cauda (atrás do corpo) escurecem no mesmo matiz
  Cube.all.filter(c => /^cauda\d|^cauda2_cruz/.test(c.name)).forEach(c => { c.fatorFrente = 0.8; });
  return Cube.all.length;
};
"ok";
