# Estudo 3 — o corpo do Tyranitar no Cobblemon (21/11/2026)

Pedido do dono: "estude completamente a modelagem, corpo do tyranitar no cobblemon, só após isso você está liberado a
continuar com o modelo do cocorak". Contexto: ele disse antes que o corpo do Cocórak se parece com o do Tyranitar, e
reprovou a v5 ("obeso").

Fonte: o jar instalado (`Cobblemon-fabric-1.6.1+1.21.1.jar`), copiado para
`Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos/0248_tyranitar/` (geo, textura, animação).
Pranchas: `prancha_tyranitar.png` (pose do jogo, geometria em T, cabeça, peito) e `textura_tyranitar_x3.png`.

## 1. Escala: a mesma do Cocórak

| | Tyranitar | Cocórak v7 |
|---|---|---|
| Altura do modelo | 66,6 u | 62 u |
| baseScale / escala | 0,75 | 48/62 = 0,77 |
| Tamanho no jogo | 3,12 blocos | 3,0 blocos |
| Densidade | 1,33 | 1,29 |
| Cubos | 87 (38 sólidos + **49 planos**) | 87 (44 + 43) |
| Cores | 31 | 36 |

Ou seja: **não há desculpa de escala**. O Tyranitar prova que, nesta resolução, um colosso de 3 blocos lê bem.

## 2. O esqueleto e as massas

```
tyranitar ▸ body ▸ torso  ▸ chest ▸ chest2 ▸ neck ▸ neck2 ▸ head ▸ head_rotation ▸ crest / muzzle ▸ eyes / jaw
                   │        │      └ arms ▸ arm_* ▸ arm_*2 ▸ hand_* ▸ finger_* (planos)
                   │        └ chest_spike_* (planos)
                   └ tail ▸ tail2 ▸ tail3 ▸ tail4 ▸ tail5  (+ 4 planos de espinho)
               ▸ legs ▸ leg_* ▸ foot_* ▸ foot_*2 ▸ toes ▸ toe_* (planos)
```

| Parte | Caixas | Larg. × alt. × fundo | Fração da altura |
|---|---|---|---|
| Cabeça | 12 sólidos + 15 planos (focinho girado 45°, crista, olhos em planos) | ~11 × 8 | **0,13** |
| Pescoço | neck 15 × 10 × 16 + neck2 12 × 12 × 11 | 15 → 12 | 0,27 (de y 48 a 66) |
| Peito alto | 20 × 12 × 23 | 20 | 0,18 |
| Peito | 25 × 20 × 27 (+ 12 planos de espinho) | 25 (o mais largo do TRONCO) | 0,36 |
| Tronco (baixo) | 23 × 15 × 23 | 23 | 0,23 |
| Coxas | 12 × 16 × 15 + 11 × 6 × 14 + 8 × 4 × 10 por lado | **41 de largura no total** | 0,35 |
| Pés | 9 × 5 × 11 + 8 × 4 × 3, dedos em planos 0 × 3 × 5 | | |
| Braços | 10 × 9 × 9 → 8 × 7 × 8 → mão 5 × 5 × 6, dedos em planos | | |
| Cauda | 17 × 16 × 21 → 13 × 13 × 13 → 9 × 9 × 12 → 6 × 6 × 11 → 4 × 4 × 8 | 53 de comprimento | |

**Perfil de largura de frente (sem braços):** y 60: 12 · y 50: 15 · y 45: 20 · y 35: 25 · y 25: 25 · **y 20 → 0: 41**.

### O que faz o Tyranitar ler "colosso" e não "gordo"

1. **Funil para cima.** O corpo AFINA de baixo para cima: coxas 41 → peito 25 → peito alto 20 → pescoço 15 → 12 →
   cabeça pequena. A parte mais larga são as PERNAS, não a barriga.
2. **Coxas para fora do tronco.** Cada coxa (x 8,5 a 20,5) fica quase toda FORA do tronco (±11,5), afundando 3 u
   nele. O tronco de baixo some entre elas. Nada de "saia" no corpo: a base larga é das pernas.
3. **Pescoço de verdade.** 2 caixas (15 e 12) levam a cabeça alto; a cabeça (0,13 da altura) é pequena, mas fica em
   cima de uma coluna, não afundada.
4. **Cauda longa e grossa** (53 u, 17 de largura na base) como contrapeso: o perfil é um triângulo deitado.
5. **Planos quebram as quinas:** 49 dos 87 elementos são planos (espinhos do peito e das costas, crista, dedos). As
   caixas empilhadas APARECEM (o "bolo de andares" existe no Cobblemon), mas os planos e o funil tiram a cara de caixa.
6. **Pose (vem da animação, não da geometria).** A geometria é em T; a pose do jogo é a `ground_idle`:
   - tronco 15° para a frente e peito −15° (curva em S: barriga para a frente, peito a prumo);
   - pescoço +12,5° (cabeça à frente);
   - braços baixos e abertos (rz ±20°, rx 15°), antebraço e mão continuando a curva (±16° em y, ±10° em z);
   - pés virados 15° para fora; cauda −30° na raiz e subindo de novo nos elos (+5, +10, +10, +7,5).
7. **Rosto:** focinho em caixa girada 45° (de frente vira losango), olho = PLANO de 4 × 2 com a pupila em plano
   1 × 1 e a pálpebra em caixa 1 × 2 × 4 (osso `eyelid_*` para piscar), maxila em osso próprio (`jaw`). Ver o estudo de
   rostos.

## 3. Pintura

- **31 cores.** Rampa verde de 6 tons: L 41 → 45 → 52 → 58 → 64 → 71 % (passo ~6 %), saturação BAIXA (19–28 %), giro de
  matiz 107° → 92° (sombra azulada, luz amarelada).
- **Mosqueado leve em tudo:** manchas de 2–4 px de 2–3 tons vizinhos; 4,5 % de pixels isolados, salto médio entre
  vizinhos 6,9 (o nosso Cocórrego tem 10,8 e a Esporocó 15,9: os nossos são mais "gráficos").
- **Volume:** centro das faces mais claro, bordas e base mais escuras; faces de baixo lisas.
- **Marcas com borda DURA:** a placa azul da barriga (losango com faixas horizontais escuras e borda clara em cima de
  cada faixa), os triângulos pretos do peito e das coxas.
- **Planos (espinhos):** recortados em dente de serra, raiz escura e ponta clara, sem contorno.

## 4. Animações

| Animação | O que faz |
|---|---|
| `ground_idle` | é a POSE de repouso (valores fixos), não um laço de respiração |
| `blink` (0,17 s) | `eyelid_*` desce e volta |
| `mouth_open` (3,7 s) | tronco +35°, peito +10°, pescoço −12,5°, maxila 82,5°, cabeça −32,5°, cauda sobe |
| `cry` (1,2 s) | vazio (o movimento vem do código, `TyranitarModel`) |

O andar é feito no código do Cobblemon (classe `TyranitarModel`), não no arquivo de animação.

## 5. O que muda no Cocórak (a ficha continua mandando)

A ficha do Cocórak tem a mesma estrutura de colosso: base larga (a "saia" de penas é a COXA felpuda), corpo que afina
para cima, juba, cabeça pequena, cauda enorme. Tradução:

| Regra do Tyranitar | Cocórak (medidas da ficha) |
|---|---|
| Funil: pernas > peito > pescoço | coxas felpudas ±17 (34, a "saia" da ficha) > peito 26–27 > juba 22 > cabeça 16 |
| Coxas para fora do tronco, tronco de baixo some entre elas | barriga 22–24 entre as coxas; coxas 13–14 de largura cada, afundando 2–3 u |
| Pescoço levanta a cabeça | juba em 2 caixas que afinam (22 → 18) com a cabeça EM CIMA, não afundada |
| Peito a prumo, barriga à frente (curva em S) | tronco +8° e peito −8° na pose; nada de corpo inteiro inclinado |
| Braços baixos e abertos | braços saindo do ombro para fora e para baixo (rz ±20°), mãos ao lado das coxas |
| Pés virados para fora | pés ±12° em y |
| Planos quebram as quinas | tufos de pena (planos) nas quinas da juba, do peito e da coxa |
| Pintura mosqueada, saturação contida | penugem em manchas de 2–4 px, areia menos saturada nas sombras |
