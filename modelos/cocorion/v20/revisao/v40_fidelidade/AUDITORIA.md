# 2ª auditoria de fidelidade e v40 (23/11)

Pedido do dono: "Mais uma". O revisor (`revisor-galeto`, REVISOR.md §10) auditou a v39 contra a ficha.

**Placar da v39:** 5 de 11 traços A (era 4) e 6 de 8 traços B. Ficaram FIÉIS o V vermelho na cara e o bico; o
braço ficou SIMPLIFICADO CERTO.

## Conferido por mim

| ponto da auditoria | situação |
|---|---|
| "Cabeça alta" | procede. Medido: o ponto mais alto é a pluma da juba (56,8). A diferença vinha do **pescoço à mostra**: gola em y 35, queixo em ~39,5. Na ficha o colarinho alto cobre o pescoço. |
| Gola baixa | procede (faixa 4: 0,18 contra 0,44). |
| Capa das costas em V | procede. Na ficha é um triângulo branco cheio. |
| Lâminas | procede: largas e longas embaixo (faixas 10 e 12: 0,70 e 0,81 contra 0,50 e 0,56). |
| Cauda | procede: ainda caída de perfil. |
| Saia | procede: 2 pontas, contra 4–5 na ficha. |
| Pé | procede: pequeno de perfil. |
| Branco do peito "pequeno, alargar para ~11 px" | **descartado.** Na ficha ampliada a faixa branca tem ~0,4 da largura do torso, que é o que a v39 tem. |
| "Costas iguais à frente no JSON" | não é erro: renders sem perspectiva dão a silhueta de trás espelhada da frente. |

## O que a v40 fez

Arquivo `parte_v40.js`, que roda depois de `v39`. São 129 peças.

- **Plumas da juba:** o 2º elo ficou mais curto (5,5 → 3,5 e 4,5 → 3).
- **Gola alta:** as 4 pontas dos ombros subiram 2,8 u e abriram mais para cima (20° e 12°), até o queixo. As lapelas
  subiram junto.
- **Capa das costas:** 1 triângulo branco cheio de ombro a ombro (16 × 11), com borda serrilhada. Saem as 3 penas em
  V (−2 peças).
- **Lâminas:** mais curtas (17, 14 e 10,5) e menos abertas no idle (±45° → ±32°).
- **Cauda:** queda de 46/40/50 → 34/28/38°, e a foice do meio de 35 → 22°.
- **Saia:** as penas de dentro da frente das coxas ficaram verdes; agora são 4 pontas verdes sob a faixa.
- **Pés:** os dedos da frente passaram de 5,6 para 7 u (a garra continua no último ~30 %).

## Medidas

Erro médio da largura nas 12 faixas, ficha × modelo:

| vista | v38b | v39 | v40 |
|---|---|---|---|
| frente | 0,159 | 0,125 | **0,088** |
| perfil | 0,147 | 0,158 | 0,154 |

As 8 regras de leitura seguem com 1 fora (simetria 0,92).

## O que ainda falta, sobretudo o perfil

- **Peito:** na ficha é estufado (faixas 6–7: 0,19/0,24 contra 0,42/0,50). Exige mexer no cubo do tronco.
- **Perna:** na ficha é dobrada (digitígrada), e o pé é grande. De perfil, as faixas 11–12 dão 0,19/0,25 contra
  0,42/0,51.
- **Fita vermelha:** na ficha é longa e cai em diagonal da faixa.
- **Coxas:** na ficha são fofas, com franja.

Pranchas:
- `proporcao_ficha_x_v40.png`;
- `prancha_ab_v40.png` (ficha | v38b | v39 | v40);
- `de_longe_v37_v40.png`.

Projeto: `cocorion_v40_fidelidade2.bbmodel`. A `saida/` está com a v40; a animação da v39 está em
`historico/cocorion_v39.animation.json`. A v37 segue oficial no mod. Não foi testada no Minecraft.
