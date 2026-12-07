# espinhoco v20 — estado (ler só isto para continuar num chat novo)

- Molde: cocorvolt (scripts reescritos sobre a base do Morcegalo v20). Altura: 1,25 bloco (tabela 1,25); 26,6 u medidos
  pela régua, 1,33 texel por pixel do jogo. Raridade: comum (250 chamadas).
- Ficha: C:/Users/rafae/Desktop/GALETOCRAFT/modelos/referencias/011_espinhoco_ficha_galetario.png (recortes em galeto.json)
- Etapa: 6 (mostrar ao dono). Rodada atual e9 (idle) e e9b (briga). Regra do dono 06/12: só mostrar com nota ≥ 7. GIF: revisao/animacoes_espinhoco.gif.
- Crítico e5: 4/10 (rosto de perfil). Crítico e7: 5/10 (leque rabo de peru, rosto óculos, folha da testa aba de
  boné, coxa lisa): os 4 itens aplicados em e8, os tons em e9. Crítico e9: em andamento. Recortes em revisao/critico/.

## Feito
- 51 peças (25 sólidos, 26 planos); partes: tinta, corpo, cabeca, espinhos, asas, pernas (sem cauda: o leque é a cauda).
- Corpo em 4 blocos com UMA rampa pela altura no mundo e brilho na fileira de cima de cada bloco (sem sulco).
- Cabeça 6×5×5:
  - olho 2×2 com o V em cima; de lado também 2×2, com a pupila na frente;
  - bico, barbela em 2 lóbulos, bochechas que não cobrem o olho;
  - crista de 4 folhas 5×8 viradas para o lado.
- Leque: 15 plumas 7×13 em meia-lua colada na nuca (V.orienta), a face para quem as vê; o do alto a 62°. Asa = folha 7×13 por lado.
- Creme = pêssego da ficha (#fad0a1).
- Animações: idle (leque arrepia), walk, briga (agachado, leque à frente, investida), dor. CHECAR: tudo ok.
- Régua e9: 15 PASSA · 0 ATENÇÃO · 0 REPROVA (tons por face 4,4: rampa pelo raio no topo e no fundo dos blocos).

## Próximo passo
- Com nota ≥ 7: GIF novo e mostrar ao dono e9_prancha, e9b_prancha, GIF e a escala (Temp/estudo14/escala_espinhoco_e9.png).
- Com o "aprovado": oficializar e integrar (integrar_galeto.py espinhoco --blocos 1.25 ...). Commit só com pedido.

## e11 (06/12) — PARADO: orçamento passou, nota presa em 6
- Críticos: e9 6 → e10 6 → e11 6. Salvos em salvos/e9 e salvos/e10. Régua e11: 15 PASSA.
- Pendentes da e11: crista com as folhas de lado a 45° (meio-termo frente/perfil) e nervura só até a metade; plumas de
  quina no perfil com Y ±35° alternado; ROSTO CREME do olho para baixo (marrom só na testa e nuca); asa Z +15° para
  fora; barbela arredondada na pintura com a fenda nos lados.

## e12–e17 (06/12) — PARADO na e16 (7,5), nota mínima agora 8
- Críticos: e12 6 → e13 6,5 → e14 7 → e15 7,5 → e16 7,5 → e17 7. Scripts da e16 de volta em blockbench/ (e17 em salvos/e17).
- O crítico oscilou na crista: na e16 condenou a folha tombada 38° ("brócolis"); na e17 pediu −30° para a frente.
- Pendentes da e17: olho 2×2 (pálpebra marrom em cima, âmbar fora e preto dentro embaixo), plumas do alto a 2 u,
  asas-folha 1,6× (ombro ao joelho), coroa de folhas como aba sobre o olho (decisão do dono, por causa da oscilação).

## APROVADO (dono 06/12: "Os outros 2 estão aprovados e já pode fazer o commit")
- e16 oficial em modelos/espinhoco/oficial; no mod (1,25 bloco, forest e dark_forest, comum); commit e8ac8c0, sem push.
  Não conferido no jogo. Parte travada: só mexer com pedido do dono.
