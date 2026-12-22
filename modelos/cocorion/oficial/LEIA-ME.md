# Cocórion #005 — OFICIAL (v80), aprovado pelo dono em 27/11/2026

"Aprovado e faça o commit."

Feito do zero no estilo Cobblemon, pelo método do Cocórak v80 (skill `galeto-perfeito`), a pedido do dono: "Faça o
cocorion no modelo cobblemon. Quero um modelo novo feito do zero, faça de forma perfeita como foi cocorak!!". A v42
(oficial anterior) está guardada em `modelos/cocorion/v20/salvos/oficial_v42/`.

## Arquivos

- `cocorion_oficial_v80.bbmodel` — projeto do Blockbench (modelo, textura 128 × 128, 7 animações).
- `saida/` — o que está no mod: `cocorion.geo.json`, `cocorion.animation.json`, `cocorion.png` e
  `cocorion_glowmask.png` (vazio: nada brilha).
- `blockbench/` — os scripts que geram exatamente esta versão. O passo a passo está no começo de `sessao_v80.js`
  (RECARREGAR → generate_texture_template 16 → PINTAR_V80).
  - `parte_tinta.js`: volume em ovo (também automático por peça), degradê vertical, passagem em traços (Estudo 8).
  - `parte_*.js`: uma parte por arquivo — corpo, cabeça (rosto, bico, barbelas, crista), gola, braços (penas-lâmina,
    mãos, rastro do golpe), cauda, pernas e plumagem.
- `ferramentas/animacoes.py` — gera as animações (`python -I -X utf8 animacoes.py` → `saida/`).
- `vistas/` — no jogo: dia, noite, ao lado do Pirococó, o golpe em X; pranchas da pintura e das barbelas; GIFs do
  golpe, da corrida ninja e da investida (do Blockbench).
- Ficha: `modelos/referencias/005_cocorion_ficha_galetario_v2.png`. As barbelas não estão na ficha: o dono pediu
  ("foi erro meu não ter nela").
- Trabalho e pranchas de cada rodada em `modelos/cocorion/v80/` (`revisao/r1…r18`); versões com nota guardadas em
  `v80/salvo_2711_montado_nota65/` e `v80/salvo_2711_jogo_nota75/`.

## Resumo

- **Tamanho:** 115 peças. No jogo, no máximo 2 blocos de altura (pedido do dono): escala de desenho 32/66,5 no
  `GaletocraftClient` (66,5 u = ponto mais alto em todas as animações) e caixa 0,75 × 2,0 em `ModEntidades`.
- **Animações:**
  - `idle` (4 s): respira, passa o peso de um pé para o outro, olha em volta; o braço vivo (ombro, cotovelo e garras
    em corrente, um aperto de punho por ciclo) e as lâminas e barbelas com atraso;
  - `walk` (1 s): braço contra a perna, cotovelo dobrando, lâminas chicoteando;
  - `briga` (2 s, laço na Rinha): guarda baixa de espadachim;
  - `dor` (1,25 s): o servidor dispara quando ele apanha;
  - `ataque` (1,25 s): cruza os braços no alto com as lâminas em X e corta descruzando (0,55 s), com o rastro verde em
    X (osso `rastro`, escondido nas outras animações). O mod dispara no mundo ao atacar (`GaloEntity.golpear`,
    `ESPECIES_COM_ATAQUE`);
  - `corrida` (0,6 s): corrida ninja, tronco deitado à frente e os 2 braços esticados para trás. Toca quando ele corre
    atrás de um alvo (`ESPECIES_COM_CORRIDA`; pedido do dono em 27/11, depois da aprovação);
  - `ataque_investida` (1,7 s): a investida da Rinha — agacha, corre como ninja até o alvo, cruza as lâminas e corta em
    X em 1,0 s, a chegada ao alvo (tick 20 da investida; `Rinha.investir` → `GaloEntity.investirComGolpe`).
- **Corpo:** pilha que afina para cima (quadril, faixa, cintura, peito de pombo); painel branco com a treliça vermelha
  em V, colete verde, faixa vermelha com nó e pontas, franja verde em 3 pontas.
- **Cabeça:** fina embaixo e alargando para cima em escudo (bochecha ±3,5, rosto ±4,5, testa ±5,5); V vermelho bravo,
  olho verde, bico com gancho girado, barbelas em 2 gotas, crista de pontas e mecha solta, cicatrizes do lado esquerdo.
- **Gola:** alta em leque atrás do pescoço; de costas, uma flecha em V com o V de dentro pintado.
- **Braços:** ombreira com o emblema, tufo branco no cotovelo, mão em punho com garras de raiz rosada e 2 penas-lâmina
  desenhadas pixel a pixel (linha verde na beira de dentro).
- **Pernas:** coxas de penas com pontas, junta grossa na canela, dedos grossos e garras escuras descendo ao chão.
- **Cauda:** massa em oval com as penas em V e pontas embaixo, e as foices de perfil.
- **Pintura:** volume em ovo em todas as peças, degradê vertical em degraus e passagem de tom em traços (Estudo 8).

Parte aprovada fica travada: não mexer sem pedido do dono.
