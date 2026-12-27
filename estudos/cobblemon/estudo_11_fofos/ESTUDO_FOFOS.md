# Estudo 11 — Como o Cobblemon faz criaturas REDONDAS e FOFAS (23/11/2026)

**Por quê:** as 5 tentativas do Cocórak (v5 → v60) leram como caixa: larga, achatada, em fatias ou com pilares. O dono
pediu o Cocórak do zero (`modelos/cocorak/PLANO_DO_ZERO.md`, apagado em 25/12, com os modelos antigos). Antes de modelar de novo, o estudo responde a uma
pergunta: como o Cobblemon deixa uma criatura redonda e fofa usando cubos?

**Amostra:** 14 modelos do Cobblemon 1.6.1, todos redondos, fofos ou de juba:

- Wooloo, Dubwool, Mareep, Piloswine;
- Snorlax, Ursaluna, Delibird, Pignite;
- Toucannon, Rufflet, Braviary, Squawkabilly;
- Rillaboom, Bewear.

**Pranchas:** `prancha_fofos_0.png` e `prancha_fofos_1.png`, com frente, lado, 3/4 e 3/4 sem os planos.

## ⚠ CORREÇÃO (23/11, apontada pelo dono)

A conclusão "o corpo redondo é UMA caixa" estava ERRADA, e eu a tirei de uma leitura ruim das imagens. Os números deste
mesmo estudo já mostravam 2 caixas no tronco do Snorlax.

**O Snorlax medido caixa por caixa:**

| peça | tamanho | posição |
|---|---|---|
| barriga | 38 × 26 × 28 | y 5–31, frente em z −14 |
| peito (`belly2`) | 32 × 9 × 24 | y 29–38, 3 u mais estreito de cada lado, frente 2 u PARA TRÁS (z −12) |
| pescoço | 12 × 5 × 10 | escondido |
| cabeça | 21 × 15 × 16 | y 38–53, frente em z −8: 4 u ATRÁS do peito (a cabeça "levemente para trás") |
| braço | 15 × 12 × 14 + 7 × 10 × 12 | no alto do peito, para fora |
| perna | 13 × 9 × 16 + 11 × 4 × 12 | — |
| pé | 15 × 5 × 18 | dedos 3 × 3 × 3 |

**A regra certa:** o corpo redondo é feito de poucos blocos que SOBEM E AFINAM, cada um agindo separado:

- o de cima é mais estreito e recua 2 u na frente;
- a cabeça recua mais um pouco.

Os degraus pequenos e a pintura juntos dão a ilusão de bola. Não é um bloco só e não é uma escada de fatias. O resto do
estudo (pintura do disco, franja de contorno, membros curtos) continua valendo.

## O que se vê (texto original, com o item 1 corrigido acima)

1. **O corpo redondo é UMA caixa, às vezes duas.**
   - O Snorlax tem uma caixa de 26 × 28 × 38. O Wooloo, de 6 × 6 × 6. O Bewear, de 15 × 16 × 19.
   - Nenhum deles arredonda com degraus ou fatias.
   - **O "redondo" está na PINTURA.** A barriga do Snorlax é um disco creme pintado na frente da caixa, com a beira em
     degraus de pixel e o fundo verde mais escuro nas quinas. De frente, lê bola.
2. **O fofo também é pintura.** O Wooloo e o Mareep são caixas lisas com textura de lã: tons próximos e manchas. A
   silhueta é reta, e os planos dão **0 %** da silhueta.
3. **Fofo de contorno (juba, pelo espetado) = franja de planos na beira.**
   - A juba do Ursaluna é um anel de espetos em plano em volta da cabeça. É exatamente a juba da ficha do Cocórak.
   - O musgo do Rillaboom e a barba do Delibird são planos pendurados.
   - Os planos dão 9–27 % da silhueta e quebram a aresta da caixa.
4. **Membros curtos e simples:**
   - o braço do Snorlax é uma caixa curta no alto do ombro;
   - pés largos e baixos, com dedos 1×1 pintados;
   - nenhum "pilar" descendo do ombro até o chão.
5. **Cabeça:** uma caixa encostada no topo, com 1 degrau, nunca afundada.

## O que isso muda no Cocórak

- **Corpo:** 1–2 caixas GRANDES, e o ovo da ficha **pintado** na frente e nos lados, como o disco do Snorlax:
  - campo dourado claro no meio;
  - beira em degraus;
  - quinas 1–2 tons mais escuras.
  Nada de 3 caixas em degrau.
- **Fofo:** franja de penas em plano só na silhueta:
  - beira de baixo do corpo;
  - flancos;
  - juba em anel de espetos, como o Ursaluna.
- **Asa:** caixa curta no ombro com franja, ou pintura no flanco. Nunca uma laje do ombro ao quadril.
- **Teste primeiro só o corpo:** "caixa + ovo pintado" × "caixa + ovo pintado + franja espetada", lado a lado, para o
  dono escolher.
