# Cocórak #004 — plano do zero (23/11/2026)

**Pedido do dono:** "Eu quero do zero, nenhuma versão dele sequer chegou perto de me agradar até agora, mesmo a aprovada
eu só aprovei por que reconheci seu limite."

- **Referência única:** a ficha `modelos/referencias/004_cocorak_ficha_galetario_v2.png`.
- **Fora como base de forma:** nenhuma versão anterior (v5–v50 em `v20/`, v50 em `oficial/`, v60 em `v60/`).
- **A v50 fica no mod** até a nova ser aprovada.

## 1. Por que todas falharam (o que o dono disse)

| versão | o que ele disse | causa |
|---|---|---|
| v5 | "obeso retardado" | pupila colada no bico, barbela central, caixote parado |
| v15–v19 | "muitos blocos empilhados", "saia" | tronco em fatias, coxa como saia, braço posado |
| v42 | "muita coisa confundindo" | cópia de cada peça da ficha |
| v50 | aprovada "pelo limite"; depois "achatado" | ovo largo e baixo (0,56 × 0,39), cabeça afundada, perna escondida, cauda maior que o bicho |
| v60 | "que coisa tenebrosa" | montada pelas medianas do Cobblemon: 3 caixas retas + asas em laje + juba em placa + cauda em viga = caixote com pilares |

**O que se repete:** o corpo nunca leu como uma **bola de penas fofa e alta**, que é o que a ficha mostra. Saiu sempre
como caixa: larga, achatada, em fatias ou com pilares.

## 2. O que a ficha É (ler antes de modelar)

- **Corpo:** uma bola de penas dourada, alta, cheia e redonda. O contorno é todo **espetado de penas** (nunca uma
  aresta reta), com o peito estufado.
- **Juba:** creme, volumosa, espetada, abrindo nas bochechas e caindo em V no peito. É a maior massa clara.
- **Cabeça:** pequena, em cima, dentro da juba.
- **Crista:** grande, de 3 penas vermelhas em chama.
- **Rosto:** máscara roxa, olho âmbar bravo.
- **Asas:** fofas, coladas no corpo, com a mesma textura espetada e marcas roxas.
- **Pernas e cauda:** pernas grossas, escamosas, marrons, com garras amarelas grandes. A cauda é uma pluma enorme
  arredondada, com faixas roxas.

**O desafio é um só:** fazer **redondo e fofo** com cubos, sem virar caixa e sem virar escultura de caixinhas.

## 3. Como fazer diferente

### Antes de modelar: um estudo curto e focado

Pela regra "parar e estudar depois de 2 reprovações": como o Cobblemon faz criaturas REDONDAS e FOFAS.

- **Candidatos:** Wooloo, Dubwool, Altaria, Swablu, Snorlax, Pignite, Emboar, Delibird, Toucannon, Rowlet, Jigglypuff
  e os de pelagem.
- **Pergunta principal:** como o contorno vira "bola" e "penugem". Em especial:
  - degraus de chanfro;
  - planos de franja na silhueta;
  - pintura de volume.
- **Entrega:** 1 prancha + 1 página.
- **Ferramentas:** os estudos 1–10 já têm as ferramentas (`medir_anatomia.py`, `prancha_anatomia.py`).

### Depois, um esboço do zero

- Partir da ficha e do estudo acima.
- Testar primeiro **só o corpo**: 2–3 jeitos de fazer a bola fofa, lado a lado na mesma prancha, para o dono escolher
  o caminho **antes** de montar o resto.

### Regras do processo

- **Mostrar cedo e pequeno.** Nunca uma candidata inteira sem o dono ter escolhido o corpo.
- **Revisor só depois** da escolha do dono.
- Os números do Cobblemon só **conferem** proporção (cabeça ~0,20, perna à mostra, pés no chão). Não dão a forma.
- **Modo econômico:** uma conversa nova só para isto.

## 4. Ferramentas prontas

- Scripts de sessão do Blockbench: `v60/blockbench/sessao.js`, `lib.js`, `parte_tinta.js`. Os pintores (penas, escamas,
  pena em plano, franja, marca) servem; as partes não.
- Assets do Cobblemon: `estudos/cobblemon/scripts/extrair_cobblemon.py`, a partir do jar instalado.
- Skill: `modelo-cobblemon`. Conhecimento: `.claude/skills/modelo-cobblemon/CONHECIMENTO_COBBLEMON.md`.
