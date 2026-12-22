# morcegalo v20 — estado (ler só isto para continuar num chat novo)

- Molde: cocorvolt. Altura: 1,25 bloco (tabela: 1,20); 29,0 u medidos pela régua, 1,45 texel por pixel do jogo.
  Raridade: comum, com orçamento de ÉPICO (400 chamadas, 2 críticos) por pedido do dono ("quero perfeição
  principalmente no morcegalo, ele é um comum que será uma das caras do jogo").
- Ficha: C:/Users/rafae/Desktop/GALETOCRAFT/modelos/referencias/010_morcegalo_ficha_galetario.png
- Etapa: 6 (mostrar ao dono). Rodada final c6 (idle) e c2b (briga). GIF: revisao/animacoes_morcegalo.gif.
- Os 2 críticos foram usados: o 1º deu 5,5 (e11), o 2º deu 4 (c2, teto da crista com 1 ponta; sem o teto, 6).
  O 2º mandou corrigir 5 itens e mostrar sem 3ª passada. Os 5 estão aplicados em c3–c6.

## Feito
- 59 peças; capa (asa fechada) + asa de morcego aberta em 3 ossos (lei 5); orelhas em concha com verso; gravata e
  barba sólidas; gola; crista em trevo; cauda de 3 penas; pernas com 4 dedos.
- Animações: idle, walk, briga (pairando, asas batendo, grito do sonar), dor. CHECAR: tudo ok.
- Régua c6: 14 PASSA · 1 ATENÇÃO · 0 REPROVA.
  - ATENÇÃO "tons de luz por face": a régua só mede as faces sólidas de 6 px ou mais. Aqui são só as do tronco
    escondido sob a capa; o resto é plano ou peça pequena.

## Rodadas
- e1–e11: orelhas, capa em 3 blocos, olho do Cocórvolt, gravata, crista, 1,25 bloco.
- c1–c2 (crítico 1): rosto sem "óculos", capa sem caixa, barba em V, orelha 7×9, asa aberta maior, cauda, dedos.
- c3 (crítico 2):
  - rosto: olho de perfil com a pupila na frente, testa mais clara para o V preto aparecer, bico amarelo, maxila recuada;
  - barba (4×5×2) e gravata (5×3×1) sólidas;
  - gola girada 7,5° (nada além de |x| 3,3);
  - crista sólida de 1 u com 3 lóbulos e frente "X.X" (trevo).
- c4–c6 (orelha): a folha girada passava da altura (31,8 u, 1,59) e lia losango. Medida de novo na ficha, a orelha é
  um triângulo com a ponta no alto e para fora. Agora é concha 8×9 desenhada de frente, girada 15° para trás e 25°
  para fora, sem Z. A ponta fica 3,3 u acima da crista: o crítico pediu 4, a ficha tem 3,2, e a altura não deixa mais.

## Próximo passo
- Mostrar ao dono: c6_prancha, GIF e a escala (no Temp). Depois, com o "aprovado", oficializar e integrar
  (integrar_galeto.py morcegalo --blocos 1.2 ...). O commit só com pedido.

## c8 (06/12, regra do dono: só mostrar com nota ≥ 7)
- Críticos: c6 5,5 · c7 5,5 (óculos em T, gravata H, cauda tábua, orelha de perfil espinho). Itens aplicados na c8
  (salvo da c7 em salvos/c7): bico creme da ficha (mbico #fff3e0…#a06c3e, gancho em tom 3); sobrancelha em peça 2×1×1
  girada 25° sobre cada olho (+2 peças, traço A), testa TTTTTT em mroxo 1,5; gravata borboleta cheia vermelha com nó e
  aperto em tom 4, 1 u mais alta (y 14–17); orelha de perfil 6×9; cauda em foice com as penas a −10/20/50°.
- 64 peças, 29,0 u, 1,45 texel. Régua 14 PASSA · 1 ATENÇÃO (tons por face, motivo técnico acima).

## c9 (06/12) — PARADO: o crítico oscila
- Críticos: c7 5,5 → c8 6 → c9 5,5. A c9 caiu porque o V pintado (KTTTTK/YKDDKY) virou faixa preta de "óculos" e a
  crista de 5 ficou "chapéu". Salvos em salvos/c7 e salvos/c8 (a c8 é a de nota 6).
- Pendentes da c9: rosto "KTTTTK"/"TKTTKT"/"YYTTYY"/"YKTTKY" com olho 2×2 amarelo; crista de frente 3×4 em ±1,5;
  barba afinando 4-4-3-2-1 serrilhada; gravata 5×2 recuada; orelhas sem xadrez (3 faixas rosa, beira roxa contínua).

## c10–c15 (06/12) — PARADO em 7 (nota mínima agora 8)
- Pedido do dono aplicado: 2 barbelas embaixo do bico + gravata borboleta PEQUENA no peito.
- Críticos: c11 6,5 → c12 7 → c13 7 → c14 7 → c15 7. c14 = pernas aparecem (capa 2 u mais alta), crista 3 lobos.
- Oscilação na gravata: c14 pediu 7×3, c15 pediu 5×3 de volta ("7 brigam com o PEQUENA"). O crítico lê o vermelho
  das barbelas como o laço da ficha (na ficha o vermelho embaixo do bico É o laço) → 2 laços. Decisão do dono.
- Pendentes c15: gravata 5×3 colada nas barbelas, barba em V pintada (6→4→2) até y 10, ponta do bico só 1 px,
  crista com o pé estreito.
## c16–c17 (06/12) — "Não está nada legal, melhore muito ele"
- c16 (crítico 6,5): orelha em concha larga 8×10, roxo 1 tom mais claro, rosto novo. Pediu: peito sem "2 gravatas +
  avental", capa sem caixa de frente, crista sem cruz "+", +1 tom no tronco.
- c17: V só na barba, barbelas = 1 gota 2 u, gravata 5×3, crista em leque, capa girada 35° + ombro novo. Régua 14
  PASSA, 1 ATENÇÃO (tons por face). Crítico c17 em andamento.
- c17 crítico 6 (peito = avental, 1 barbela). c18 (salvos/c17 = antes): barba em V de massa 6→4→2, 2 barbelas,
  gravata LL.LL/LLKLL, olho 2×2, crista 3 lóbulos. Crítico c18 = 6,5. PARADO: c11–c18 entre 6 e 7, o crítico
  oscila (gravata 5×2 ↔ 5×3, barba avança ↔ recua). Mostrado ao dono para decidir o rumo.
- c19 (dono: "Só arrume o olho dele de lado"): LADO = DKKMM / YYMMM / YPMMM (a quina continua o olho da frente, sobrancelha por cima, pupila no meio). Resto = c18.
- c20 (dono: "Pq tem duas pupilas?"): no 3/4 a pupila do lado somava à da frente. LADO = DKKMM / YYMMM / YyMMM: pupila só na frente, fundo do olho em amarelo de sombra.
