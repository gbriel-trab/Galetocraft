# axococo v20 — estado (ler só isto para continuar num chat novo)

- Molde: cocorvolt (lib, sessão, CICLO, asas reescritas). Altura: ~1,27 bloco = 25,4 u com a crista (densidade 1,25;
  era 1,15 = 23 u: o penacho subiu para y 25 porque de perfil lia "tenda pequena"). Raridade: comum.
- Ficha: modelos/referencias/008_axococo_ficha_galetario.png (nova, enviada pelo dono em 05/12/2026).
- Pedido do dono (05/12): "Preciso desses 3 no modelo cobblemon (...) no padrão novo" — Taturico, Axococó, Vagaló.
- Etapa: 6 (mostrar ao dono). Chamadas até aqui: ~225 de 250.

## Partes (blockbench/)
- tinta: rampas passo 14 (e3: lavanda, rosa e coral mais saturados; azul da cauda mais vivo).
- corpo: 2 blocos (13 × 7 × 11, 11 × 2 × 9), barriga creme em oval pintada.
- cabeca: caixa 10 × 8 × 9, rosto creme do olho para baixo, olhos 2 × 3 de frente (brilho, pupila, íris azul), cílio,
  bochecha; bico + maxila; barbela 2 lóbulos; crista: plano de perfil 14 × 8, plano de frente em chama 8 × 6, 2 pétalas
  de lado, raiz 4 × 1 × 6; faixa em S nas costas; brânquias 3 planos por lado (haste coral, frondes rosa).
- asas: 3 planos por asa, modeladas ABERTAS em T; no parado deitam no flanco (R(0, ±62,5, ±10): a face pintada é a
  norte, então o giro tem de virá-la para FORA — com o sinal trocado a asa sumia de lado).
- cauda: raiz 3 × 5 × 5 + 1 plano 15 × 16 com a onda desenhada por ângulo (osso cauda_ponta, pivô (0, 7, 7)).
- pernas: coxa 3³, canela 2 × 3 × 2, pé 3 × 1 × 3 + 3 dedos.
- 41 peças; textura 64 × 64.
- Sessão: create_project bedrock → SESSAO('axococo') → CICLO({partes:['tinta','corpo','cabeca','asas','cauda','pernas'], fotos:'eN'}).

## Crítico (1 passada, 05/12) e correção
- Veredito: REPROVADO, 5/10 (perfil sem olho; cauda oca = "alça de caneca"; penacho "espanador" e brânquias menores
- Rodada c1–c2 com os 6 itens: olho dobrando a quina (2 col. na frente + 2 no lado, azul dominante, 0,375 da cabeça);

## Régua (c2)
- 15 PASSA · 0 ATENÇÃO · 0 REPROVA. Altura 27 u com o penacho (1,15 bloco no jogo).

## Animações (ferramentas/animacoes.py → saida/axococo.animation.json)
- idle 4 s, walk 1 s, briga 2 s (de costas na água, patas pedalando, asas batendo), dor 1,25 s. CHECAR: tudo ok.
- Pálpebra: caixa 2 × 3 × 3 escondida na quina; a piscada a leva 0,15 para fora e 0,2 para a frente.
- GIF: revisao/animacoes_axococo.gif. Sem golpe próprio (comum).

## Melhoria (dono 05/12: "estão bons mas dá para melhorar") — m1, m2
- m1 (meu olho): olho azul 2×3; brânquias em samambaia; rosa mais saturado.
- Crítico novo (1 passada para os 3): REPROVADO 5/10 (brânquias "pompom" com metade do tamanho da ficha, penacho
- Régua m2: 15 PASSA · 0 ATENÇÃO · 0 REPROVA. Prancha revisao/m2_prancha.png; GIF revisao/animacoes_axococo.gif. 41 (…)

## Dono: "aprimorar todos" (05/12) — m3, m4
- m3: penacho de cachos → PÉTALAS curvas (V.petalas, Bézier, meia-largura mínima 1,2; prototipadas em Python).
- Crítico novo (1 passada para os 3, m3): REPROVADO 5,5/10 (olho "de peixe" sem branco, faixa creme na testa, frente do
  penacho rala, vinco no perfil, brânquias recuadas e escuras). m4: olho 3 × 3 com branco em cima e dentro, pupila na
  quina (lê de perfil), pálpebra 3 × 3 × 3; testa lavanda; frente 10 × 10 em chama cheia; perfil sem vinco, 12,5° (a
  ponta sobe) e 1 tom mais claro (de lado a luz é menor); brânquias coral 0–1, recuo 22,5° (o crítico pediu 10°: com 15°
  de perfil viravam risca vermelha). Sem nova passada.
- Régua m4: 14 PASSA · 1 ATENÇÃO (1,61 texel/px: o penacho subiu a 29,6 u) · 0 REPROVA. Prancha revisao/m4_prancha.png;
  GIF revisao/animacoes_axococo.gif (m4). 41 peças.

## APROVADO (dono 05/12: "Os outros 2 estão aprovados e já pode fazer o commit")
- Oficial em modelos/axococo/oficial/ (LEIA-ME, .bbmodel, saida, scripts, vistas); no mod (integrar_galeto.py);
  commit e5e959f. Não conferido no jogo (Minecraft fechado). Parte travada: só mexer com pedido do dono.
