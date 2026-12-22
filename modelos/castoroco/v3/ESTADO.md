# castoroco v3 — estado (ler só isto para continuar num chat novo)

- 07/12: o dono reprovou a v2 (e29): "O castoroco não parece um galo em nada"; depois "Prossiga e melhore".
- v3 = ferramenta da v2; CABEÇA do zero pela ficha amostrada a 1 u. Altura 32 u = 1,30 bloco (texel 1,54).
- Raridade: comum. Ficha: modelos/referencias/017_castoroco_ficha_galetario.png. Partes:
  ['tinta','corpo','cabeca','asas','ombros','cauda','pernas']. Tradução: traducao.md.

## Pedidos do dono e rodadas
- v3a–v3g: cabeça de galo (crista, bico, dentões, barbela, bigode, olho 2 × 1). Crítico 14 (v3c) = 5,0.
- "Tá meio bizarro, ele é para ser fofo" → v3h–v3k: bola, barriga em ovo, crista lisa de 3 lóbulos.
- "Ainda está muito difícil de entender, parece muita coisa empilhada e atrapalha a visualização dos detalhes" →
  v3l–v3m: SIMPLIFICADO 43 → 28 peças (corpo em 1 caixa com a redondeza pintada, asa colada sem giro, bigode em
  1 almofada, 1 folha por lado, cauda = pá + espinha, pé = palma + dedo + membrana).
- "Melhore os olhos principalmente, os dentes e o bico" → v3n–v3o (ficha medida a 1 u, revisao/v3o_rosto.png):
  olho NA FRENTE (rosto frontal), 2 × 2 em |x| 2–4, y 23,5–25,5: 3 px brancos + pupila no canto de dentro embaixo,
  sobrancelha #46261e por cima descendo para o bico (o olho do lado saiu); bico 5 × 2 × 4 + topo 3 × 1 × 3 com
  narinas (trapézio de frente); 2 dentões 2 × 2 com fresta escura (5 × 2 × 1, frente 0,5 u atrás da ponta);
  base da crista subiu para y 26,5. Régua v3o: 11 PASSA · 5 ATENÇÃO · 0 REPROVA, 28 peças. De perfil não há olho.

- "Garante um 8 para ele, tente deixar igual a imagem original, ele tem muito potencial pro 3d" → v3p–v3q (perfil
  da ficha medido a 1 u, scratchpad perfil_linhas.py): barriga 16 × 9 × 3 estufando 3 u à frente do rosto (a ficha:
  frente da bola em z −8,5..−9) e alto 20 × 3 × 13 recuado (costas +8 → +5,7 em cima); cabeça = ROSTO 8 × 8 × 2 +
  crânio 10 × 8 × 8, o olho DOBRA A QUINA do rosto (frente |x| 2–4 + lado z −5,5..−4,5, UMA pupila na coluna da quina);
  bigode 6 × 4 × 8 no LADO da cara (|x| 2,5–8,5, y 19,5–23,5, z −6..2) rolado 10° subindo para fora (a ficha ~12°);
  crista de lóbulos redondos (meio mais alto, vincos); base da crista 9 de largura; folha pequena de volta (para trás);
  pá com miolo 5 × 15 × 4 (de perfil pá grossa, não risco). 33 peças. Régua v3q: 10 PASSA · 6 ATENÇÃO · 0 REPROVA
  (ATENÇÃO: texel 1,54; planos ÷ peças 27 %; 2 caixas na cabeça; planos da cabeça; asa ÷ idle; cores).
- Travado pelo dono: nada empilhado (cada detalhe UMA peça ou pintura); fofo; olho pequeno (máx. 2 × 2 por face).

- Crítico 15 (v3q) = 5,5: 5 itens aplicados na v3r–v3s: bigode 1 u mais baixo (o olho de perfil aparece), olho do lado
  2 × 2 (pupila só na coluna da quina), crista base 6, frente 7 × 5 (2/3/2), perfil sólido 4 lóbulos (5/7/6/4); barbela
  2 × 2 × 2 atrás dos dentes (de frente some); folhas ovais lisas 8 × 5 e 6 × 3 com 1 nervura (deitadas a 45° sumiam →
  15°); asa em 3 fileiras que descem para trás (retas liam tijolo); 4 pontas do peito sobre a barriga; manchas 2 × 2
  (pixel isolado 18,6 → 4,2 %); jogo 1,34 bloco (texel 1,49). Régua v3s: 12 PASSA · 4 ATENÇÃO · 0 REPROVA.

- Crítico 16 (v3s) = 5,5: 2ª passada sem subir → PARADO e mostrado ao dono (salvos/v3s). Os críticos 15 e 16 se
  contradizem: crista (15: "encolher para 6 de largura"; 16: "crescer para 10 × 8"; a ficha medida: 9 × 5) e pupila
  (15: na quina; 16: dentro, perto do bico). Itens do 16 se o dono pedir mais: crista maior pela ficha (9 × 5 de frente,
  perfil 12 × 8 acima do crânio, lado 2 tons mais claro); sobrancelha em diagonal descendo; bigode rolado ~16° com
  ponta em tufos (plano de contorno); folhas rentes ao ombro; asa com laranja de frente e pontas em plano embaixo.
