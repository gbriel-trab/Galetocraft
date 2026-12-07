# vagalo v20 — estado (ler só isto para continuar num chat novo)

- Molde: cocorvolt (só lib, sessão e CICLO; todas as partes reescritas). Altura: 1 bloco; 22,5 u até a crista, 23,9 u
  com as antenas (1,49 texel por pixel do jogo; teto 1,5). Raridade: comum.
- Ficha: modelos/referencias/009_vagalo_ficha_galetario.png (nova, enviada pelo dono em 05/12/2026).
- Pedido do dono (05/12): "Preciso desses 3 no modelo cobblemon (...) no padrão novo" — Taturico, Axococó, Vagaló.
- Etapa: 6 (mostrar ao dono). Chamadas até aqui: ~185 de 250.

## Partes (blockbench/) — c3
- tinta: rampas passo ~14 (c1: crista #ff9a7a/#f37155/#e05a48, bico #ffe866/#ffd23a/#f5b324/#e0901c, creme claro,
  membrana #f6e3b4 com nervura #d9a441 e contorno #c9953c, olho branco #f4f1ea e íris #8a4a1e); PC.LUZ = vluz + vponta
  (abdômen e pontas das antenas brilham); élitro de lado: beira de 1 px #7d8a5a, realce #74bdb4 de 2 px num arco que
  atravessa os 2 blocos, 5 tons; V.traco = traços verticais de 2 px (creme e verde-azulado da cabeça).
- corpo: tronco 9 × 7 × 9, peito creme em V, gola em plano (Y 25°, Z 15°: deita sobre a casca), franja em plano (Y 30°).
- elitros: osso X 10° (a traseira cobre o alto do abdômen), Z 8° para fora; base 6 × 4 × 12, alto 5 × 2 × 8; saia em
  plano 3 × 6 aberta 15°.
- abdomen: 1 caixa 7 × 4 × 7, gomos pintados (divisa oliva nos lados e atrás).
- cabeca: 6 × 6 × 6 (y 11,5–17,5), rosto todo creme; olho 2 × 2 (fora branco, dentro preto/castanho) dobrando a
  quina; sobrancelha 1 linha em V; bico 2 × 2 × 2 + maxila 2 × 1 × 1; barbela; crista SEM raiz: plano de frente 6 × 5
  encostado na testa + plano de perfil 7 × 5, 3 lóbulos cada (até y 22,5); antenas = 1 plano 5 × 6 por lado (Y 30°),
  haste de 1 px saindo por fora da crista e ponta 2 × 2 amarelo-pálida; juba atrás + 2 de lado (Y 30°).
- asas: 2 lâminas por lado em T, ponta oval em alfa, 3 nervuras oblíquas; no parado guardadas (escala 0).
- pernas: coxa + franja 4 × 2 (canela 2,5 u à vista), canela, pé = massa 5 × 1 × 4 com 3 dedos pintados + dedo de trás.
- 40 peças (21 sólidos, 15 planos + 4 das asas); textura 64 × 64.
- Sessão: create_project bedrock → SESSAO('vagalo') →
  CICLO({partes:['tinta','corpo','elitros','abdomen','cabeca','asas','pernas'], anim:true, checar:true, fotos:'cN'}).

## Crítico (1 passada, 05/12) e correção
- Veredito: REPROVADO, 5/10 (crista "tijolo cor de telha", olho escuro "de olheira", bico barra mostarda, casca
- Volta c1–c3 com os 6 itens dele + 2 achados meus na prancha c1 (antena com a ponta flutuando: a haste subia atrás da

## Régua (c3)
- 12 PASSA · 3 ATENÇÃO · 0 REPROVA. ATENÇÃO: 7 sólidos no tronco (casca dura da ficha; o crítico aceitou); tons por

## Animações (ferramentas/animacoes.py → saida/vagalo.animation.json e _pose_aprovada)
- idle 4 s, walk 1 s, briga 2 s (voo inclinado 25°, élitros abertos, asas 30° para trás batendo), dor 1,25 s.
  CHECAR: tudo ok. GIF: revisao/animacoes_vagalo.gif. Sem golpe próprio (comum).

## Melhoria (dono 05/12: "estão bons mas dá para melhorar") — m1, m2
- m1 (meu olho): crista em pétalas; antenas com a haste por fora; costas dos élitros em 2 ovais.
- Crítico novo (1 passada para os 3): REPROVADO 5/10 (olho "óculos escuros", antenas "poste", crista "coroa", creme
- Régua m2: 12 PASSA · 3 ATENÇÃO (1,61 texel/px: as antenas da ficha passam de 24 u, a massa vai a 22,5 — o crítico

## Dono: "O vagaló é um mob voador" (05/12) — m3, m4
- Idle e walk VOANDO: corpo 5 u acima do chão, inclinado −15°, asas abertas batendo (1440°/ciclo), élitros abertos,
  pernas penduradas; walk = voo para a frente. GIF com chão e sombra (animar_geo --chao 11) prova o vão.
- O MOD NÃO TEM MOB VOADOR: o voo é só animação; ao integrar, o mod precisa de movimento de voo (fica para a integração).
- m3: abdômen em 2 caixas em cruz (redondo pendurado); asa com nervuras e beira clara; crista do meio com borda escura;
  vermelho e âmbar mais vivos. Crítico novo (1 passada, m3): REPROVADO 5,5/10. m4 com os itens dele.
- Régua m4: 12 PASSA · 3 ATENÇÃO · 0 REPROVA (prancha de escala: blocos 1,2 para descontar o vão). Prancha
  revisao/m4_prancha.png; GIF revisao/animacoes_vagalo.gif. 43 peças.

## APROVADO (dono 05/12: "Os outros 2 estão aprovados e já pode fazer o commit")
- Oficial em modelos/vagalo/oficial/ (LEIA-ME, .bbmodel, saida, scripts, vistas); no mod (integrar_galeto.py);
  commit e5e959f. Não conferido no jogo (Minecraft fechado). Parte travada: só mexer com pedido do dono.
