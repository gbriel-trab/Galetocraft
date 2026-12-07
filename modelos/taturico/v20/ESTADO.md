# taturico v20 — estado (ler só isto para continuar num chat novo)

- Molde: cocorvolt (só lib, sessão e CICLO; todas as partes reescritas). Altura: 1,2 bloco = 24 u (densidade 1,25). Raridade: comum.
- Ficha: modelos/referencias/007_taturico_ficha_galetario.png (nova, enviada pelo dono em 05/12/2026).
- Pedido do dono (05/12): "Preciso desses 3 no modelo cobblemon (...) no padrão novo" — Taturico, Axococó, Vagaló.
- Etapa: 6 (mostrar ao dono). Chamadas até aqui: ~215 de 250.

## Partes (blockbench/)
- tinta: rampas passo 14; o casco é pintado num DOMO LISO (elipsoide centro (0,8,3), raios 10,5×14×10,5) projetado nos
  blocos: luz pela normal do domo (quinas ~2 tons), 2 faixas em anéis de eixo inclinado 37° (90°/117°: ouro claro,
  ouro, ouro escuro, sombra), arco ∩ nas faces de trás, 4 arranhões, grão só claro (22 %).
- corpo: casco base 20×8×18, meio 18×5×14, topo 14×3×9 (o alto a ~60 % do comprimento), capuz 12×5×6 com a beira de
  ouro em arco inscrito; barriga + franja.
- cabeca: cabeça 8³ (olho na quina, pupila nas 2 faces, sobrancelha em V, bege em volta), bico com gancho pintado,
  barbela 2 lóbulos 2×3×1 com vão escuro, crista raiz + plano de 4 lóbulos + 2 de lado, papo 9 de largura com 5 pontas
  + plano do V, pálpebras (y 12).
- cauda: 3 elos 6×7×6 → 4×6×4 → 2×5×2 saindo de baixo da face de trás, 25°/15°/−10°, 1 anel de ouro por elo.
- pernas: coxa + 2 franjas, canela, pé com 3 dedos + trás, 4 garras em plano.
- 48 peças (31 sólidos, 17 planos); textura 128×128.
- Sessão: create_project bedrock → SESSAO('taturico') (LER com tempo-limite: um arquivo que falta NÃO trava mais o
  Blockbench) → CICLO({partes:['tinta','corpo','cabeca','cauda','pernas'], fotos:'cN'}) → rodada.py.
  NUNCA passar 'asas' (não existe no Taturico: o LER antigo travava o Blockbench para sempre).

## Crítico (1 passada, 05/12) e correção
- Veredito: REPROVADO, 3,5/10 (domo caixa/pagode, cauda sumida, cara vesga, crista "sangue seco", babador retângulo,
- Rodada de correção c1→c3 feita com os 6 itens dele (prancha revisao/c3_prancha.png). Sem segunda passada (orçamen (…)

## Régua (c3)
- 14 PASSA · 1 ATENÇÃO (planos da cabeça 31 %: a cabeça é 1 caixa + crista; a ficha não tem pena saindo da cabeça) (…)

## Animações (ferramentas/animacoes.py → saida/taturico.animation.json)
- idle 4 s, walk 1 s, briga 2 s (bola balançando, cabeça no capuz, pernas recolhidas), dor 1,25 s. CHECAR: tudo ok.
- GIF: revisao/animacoes_taturico.gif. Sem golpe próprio (comum).

## Melhoria (dono 05/12: "estão bons mas dá para melhorar") — m1, m2
- m1 (meu olho): domo em 4 degraus (meio 18×3×15, alto 14×3×11, cume 9×2×7); babador em V; cauda listrada em anéis (…)
- Crítico novo (1 passada para os 3): REPROVADO 5,5/10 (olho "coruja", beira em "elmo", faixas "telhado", babador
- Régua m2: 13 PASSA · 2 ATENÇÃO (planos 33 % e planos da cabeça: o tatu é casca dura e cabeça de 1 caixa) · 0 REPR (…)
- Prancha revisao/m2_prancha.png; GIF revisao/animacoes_taturico.gif. 48 peças.

## Dono: "aprimorar todos, principalmente o taturico" (05/12) — m3, m4
- m3 (meu olho, grade em u sobre o perfil da ficha): cabeça 2 u para fora (o olho aparece de perfil); faixas em
  diagonal pelos planos y + 0,75 z; beiradas dos degraus alinhadas; quinas de baixo arredondadas em marrom.
- Crítico novo (1 passada para os 3, m3): REPROVADO 5/10 (faixas "zebra", ouro demais, cauda solta atrás). m4: 2 faixas
  finas só nos lados; base 1 u mais curta atrás; cauda saindo do alto das costas (10°/−5°/−30°); topo do sombreado 3,4
  e o miolo do capuz pontilhado (com o teto 3 a régua deu "face chapada" 29 %). Sem nova passada (o crítico pediu mostrar).
- Régua m4: 13 PASSA · 2 ATENÇÃO (planos: casca dura e cabeça de 1 caixa) · 0 REPROVA. Prancha revisao/m4_prancha.png;
  GIF revisao/animacoes_taturico.gif (m4). 48 peças.

## Dono: "O taturico ainda não está legal, pode melhorar bastante" (05/12, noite) — m5, m6
- Axococó e Vagaló aprovados e commitados (e5e959f); o Taturico ficou. m4 salva em salvos/m4/.
- m5: casco em 4 massas (sem o pináculo), faixas como ARCOS (3 pontos da grade cada), luz de cima contínua, cauda em
  cone 8→2 saindo de baixo nas costas, crista de frente 9 × 7, babador de 6 u em V.
- Crítico novo (1 passada, m5): REPROVADO 5/10 ("baú listrado", crista "coroa", cauda "toco", ombros quadrados).
- m6 com os 5 itens dele: base + miolo + 2 ENCOSTAS giradas ±35° em z (pintor recebe o x, y de antes do giro: gz
  converte para o do mundo) + cume; laranja da ficha (248, 156, 64); 2 arcos ∩ de costas; beira do capuz por cima;
  cauda 4 u fora, 8×6×5 → 6×5×4 → 5×5×4 (+15°) → 3×3×3 (−35°), 3 anéis de 2 tx; gota da testa 2 × 6 × 2; crista de
  perfil em 4 lóbulos redondos, de frente 7 × 4; sobrancelha em V de 2 tx; bico em triângulo. A "dobra" medida pelo
  crítico na faixa 1 foi descartada (cruzaria a faixa 2). Sem nova passada (orçamento).
- Régua m6: 13 PASSA · 2 ATENÇÃO (planos: casca dura e cabeça de 1 caixa) · 0 REPROVA. 48 peças. Prancha
  revisao/m6_prancha.png; GIF revisao/animacoes_taturico.gif (m6). Chamadas: ~300 (pedido novo do dono).

## Dono: "Ele tá parecendo uma caixa" (05/12, sobre a m6) — m7, m8
- m7: 3 caixas em cruz + topo, com a alta servindo de miolo; de perfil virou "pão" (topo chato de z −9 a 8, quina em
  esquadro) e de costas virou pagode. Descartada (salvos/m7).
- Cobblemon medido: Voltorb = 1 cubo 10³, Wooloo 13³, Torkoal 16 × 13 × 16 + aba 18 × 2 × 18. Eles arredondam com
  poucas caixas, degraus pequenos e pintura.
- m8: esfera de voxel COMPLETA = miolo ±9 (y 5–16, z −7…9) + larga ±10,5 (y 7–14, z −5…7) + comprida ±7 (y 7–14,
  z −9…11) + CAPUZ ±6,5 (y 15–19, z −9…7: a caixa alta avançada por cima da nuca, o olho fica à mostra) + cume ±4,5
  (y 19–21, z −5…5). Degraus de 1,5–2,5 u, sem faces coincidentes, centro do domo pintado (0, 11, 1).
- m8b: a beira laranja só no capuz; no miolo e na comprida ela fazia ripas de caixote em 3/4.
- Régua m8: 13 PASSA · 2 ATENÇÃO (planos: casca dura e cabeça de 1 caixa) · 0 REPROVA. 48 peças. Prancha
  revisao/m8_prancha.png; comparação revisao/m6_m8_comparacao.png; GIF revisao/animacoes_taturico.gif (m8).
- Ainda falta: em 3/4 os degraus aparecem (a luz do Blockbench muda por face) e a cauda de costas lê totem. Sem nova
  passada do crítico (orçamento estourado: ~330 chamadas).

## Dono: "Faz o corpo dele em uma caixa apenas (...) como o gengar foi adaptado" (05/12) — m9
- Gengar do Cobblemon medido: tronco = 1 cubo 21 × 25 × 20; espinhos em planos; olho e boca na frente.
- m9: casco = UMA caixa 21 × 16 × 20 (±10,5, y 5–21, z −8…12), a cabeça sai 5 u (7,5 com o bico), como no perfil da
  ficha. A barriga em caixa saiu; a franja de penas pende da beira da frente (y 3–5).
- Pintura da caixa única: luz de bola (centro (0, 13, 2), raios 10,5 × 8 × 10) com cada face escurecendo para a borda
  (2 × (1 − cos)); a quina de cada face fora do oval no tom mais escuro (contorno da bola pintado); arco do capuz
  passando por cima da cabeça (oval até y 18,5); faixas e arcos ∩ de costas como antes.
- Cauda recuada 3 u (sai das costas) e curvada 12° + 30° (a ponta na altura do alto do casco).
- Régua m9: 14 PASSA · 1 ATENÇÃO (planos da cabeça de 1 caixa) · 0 REPROVA. 43 peças. Prancha revisao/m9_prancha.png;
  GIF revisao/animacoes_taturico.gif (m9). m8 salva em salvos/m8. Sem nova passada do crítico (orçamento).

## Dono: "Faz bem feito po, que isso ficou estranho" (05/12, sobre a m9) — m10
- Cobblemon renderizado ao lado (Gengar, Wooloo, Torkoal = 1 caixa cada): pintura LIMPA, cor chapada com grão,
  desenho simétrico e reto. A m9 tinha arcos diferentes em cada face, quinas borradas e tampa clara.
- m10: caixa 21 × 16 × 19 (z −8…11); as placas da ficha = 2 ANÉIS de tatu que dão a volta (lado → cima → lado; de lado
  inclinados 0,3 u/u, por cima retos; 2 px laranja + 1 px de sombra); luz só pela altura; 1 tom a menos a 1,5 u da
  quina; tampa no tom do alto dos lados; beira de baixo escura; capuz em arco por cima da cabeça; arcos ∩ de costas.
- Cauda 1 u mais para a frente (costas em z 11), curva 12° + 40°, ponta 2³ (de costas não passa do alto da caixa).
- DECISÕES DO DONO (travadas): o casco é UMA caixa, sem "uma por cima da outra" (como o Gengar do Cobblemon).
- Régua m10: 14 PASSA · 1 ATENÇÃO (planos da cabeça de 1 caixa) · 0 REPROVA. 43 peças. m9 salva em salvos/m9.

## Crítico novo na m10 (1 passada): REPROVADO 5/10
- Itens: faixas em arco medidas na ficha; crista de perfil perdida e olho borrado; pupila embaixo do branco; barbela
  larga; cauda pequena ("chaminé"); aba do Torkoal; tradução desatualizada.

## Dono: "No modelo do torkoal ficaria muito bom" (05/12) — m11
- Torkoal medido: caixa 16 × 13 × 16 + ABA 18 × 2 × 18 a ~46 % da altura; casco pintado em cima, corpo embaixo.
- m11: caixa 19 × 17 × 18 (±9,5, y 4–21, z −7,5…10,5), casco ferrugem de y 9 para cima e penas marrons embaixo; ABA
  21 × 2 × 20 (y 7–9) = beira do casco, ferrugem escura, sombra por baixo.
- Com os itens do crítico:
  - faixas = 3 linhas medidas por lado (capuz, A, B), em arco da frente-alto para trás-baixo; por cima A e B retas
    (z −6, −1);
  - arcos ∩ de costas a ≥ 2 u da cauda;
  - olho de frente com a pupila na linha do branco e a sobrancelha em V; de lado, pupila 2 × 2 na quina e sobrancelha
    diagonal;
  - barbela 1 peça 3 × 3 × 1;
  - crista de perfil em mapa 8 × 6 (z −14…−6, até y 22) com entalhe;
  - cauda em cone 8 → 6 → 4 → 2 (base com 4,5 u fora da parede, 10° + 10°, ponta −30°).
- Régua m11: 14 PASSA · 1 ATENÇÃO (planos da cabeça) · 0 REPROVA. 43 peças, 24 u. Prancha revisao/m11_prancha.png;
  GIF revisao/animacoes_taturico.gif (m11). Salvos: m8, m9, m10, m11 (antes dos itens do crítico).

## Dono: "Suba até um 8, claramente está melhor" (05/12) — m12
- Crítico na m11 (1 passada): PODE MOSTRAR 6,5/10; 7 itens para o 8. m12 aplicou todos:
  - casco: placas lisas (fim do "dither" que fazia listras de tigre); faixas medidas de novo na ficha PERFIL numa grade em
    u = 2 faixas em S bem espaçadas + pedaço curto da beira do capuz; em cima só a faixa 2 (z −3) e brilho 6 × 4;
  - crista de perfil 7 × 7 em leque de 3 lóbulos subindo para trás (até y 23); de frente lóbulos 2–3–2; gota vermelha
    dos 2 lados;
  - rosto: sobrancelha encostando no bico, marrom do lado 1 tom mais claro, bico com ponta e gancho escuros;
  - babador em V de 5 pontas no papo 9 × 6 × 4;
  - cauda em C: meio 20° para trás, alto 7 u voltando 10°, ponta −35° (y ~26);
  - dedo de trás 2 × 2 × 1; aba: miolo das faces de cima/baixo (escondido) em outra cor (régua: 25 % "chapada").
- Régua m12: 14 PASSA · 1 ATENÇÃO (planos da cabeça) · 0 REPROVA. Salvos: m11 (antes da m12).

## Crítico na m12 (1 passada): REPROVADO 7/10 → m13
- Itens: casco "madeira listrada" (faixa de 7 tx, placas com grão); crista na cor do casco; babador "dominó" no 3/4;
  bico "cubo de manteiga"; sobrancelha de lado reta (sono).
- m13: rampas novas tplaca (4 tons pela altura, degraus de 3 tx, divisa serrilhada em traços de 2 px, sem grão) e tfio
  (sombra 1 tx + laranja 2 tx medido na ficha 227,133,64 + brilho 1 tx); sem o pedaço do capuz na lateral; aba com a
  mesma matéria na face inteira (o miolo escondido em outra cor foi desfeito); crista 8 × 7 vermelho vivo (z −15…−7);
  babador de dentes que só descem; bico claro de lado com gancho 1 tx; maxila = risca da boca; sobrancelha de lado em
  2 degraus.
- Régua m13: 14 PASSA · 1 ATENÇÃO (planos da cabeça) · 0 REPROVA (salto 20, chapada 2 %, tons/face 6,2). Salvos: m12.

## Crítico na m13 (1 passada): REPROVADO 4/10 (teto: 2 pupilas no 3/4; 6,5 sem o teto) → m14
- m14: pupila SÓ na coluna da quina (de frente col 0/7, de lado k 0) = 1 pupila dobrando a quina; sobrancelha 3a2218
  sem grão, cara 965b3c; gota 2 × 4 × 2 de y 16 (não desce até o bico); casco rampa b05a3a…892c1f (6b2f1f só na aba);
  crista 4-5-4-6-7-7-5-5 (alto no meio, as de trás rentes à tampa); bico ffd060/f5b335/e07a14; anel da cauda_3 em
  y 21–23 (acima da caixa no 3/4); babador com entalhe de 1 tx e ponta no meio.
- Régua m14: 13 PASSA · 2 ATENÇÃO (planos da cabeça; salto de luz 22,7 ≤ teto 23, do fio laranja sobre a ferrugem)
  · 0 REPROVA. Salvos: m13.

## Crítico na m14 (1 passada): REPROVADO 7,0 (rosto 3/4 certo; peito creme perdido de lado; casco "tábua"; anéis em xadrez) → m15
- m15: papo de lado creme nas 3 colunas da frente (divisa serrilhada, base e6a972); faixa de lado = sombra 7a2a1c +
  2 laranja, brilho só nas 2 linhas de cima; anéis da cauda sem alternância (linha de cima ffc27a, de baixo fdae58,
  ferrugem 963b27 lisa, cauda sem grão); bico: de lado ffd060 em cima, f5b335 embaixo com gancho e07a14 na ponta; de
  frente a linha de baixo e07a14.
- Régua m15: 14 PASSA · 1 ATENÇÃO (planos da cabeça) · 0 REPROVA (salto 20,6, cores 35). Salvos: m14.

## Crítico na m15 (1 passada): PODE MOSTRAR 7,5 → m16 (os 3 itens dele para o 8, sem nova passada, como ele indicou)
- m16: faixas CONVEXAS (1: (−7,6; 18,5)→(0; 15,5)→(6,5; 8,8); 2: (−3; 21,5)→(5; 18,5)→(10,6; 11,2)), as 2 colunas de
  trás da lateral 1 tom abaixo; sobrancelha de frente em diagonal (col 0/7 → 1/6 → 2/5); barbela com vinco de 2 tx;
  crista de frente em 3 lóbulos (2-3-2-4-2-3-2), gota 1 u mais baixa; anéis da cauda com o claro só do lado da luz.
- Régua m16: 14 PASSA · 1 ATENÇÃO (planos da cabeça: cabeça de 1 caixa sob o capuz, como na ficha) · 0 REPROVA.
  Prancha revisao/m16_prancha.png; GIF revisao/animacoes_taturico.gif (m16). Salvos: m11–m15.

## APROVADO (dono 05/12: "Aprovado faça o commit")
- m16 oficial em modelos/taturico/oficial/ (LEIA-ME, .bbmodel, saida, scripts, vistas); no mod (integrar_galeto.py:
  1,2 bloco, badlands e savana, comum); commit e611112, sem push. Não conferido no jogo (Minecraft fechado).
  Parte travada: só mexer com pedido do dono.
