# Estudo 5 — Por que só a Esporocó "lê" como criatura no jogo

**22/11/2026.** O dono, vendo os três aprovados dentro do Minecraft: *"só a Esporocó eu daria nota 10 até agora, de
resto está completamente estranho"*. Os galetos são a vitrine do jogo.

**Consequência direta:** o Cocórrego v25 **deixa de ser a régua**. A régua passa a ser a **Esporocó v12** mais os
limites medidos abaixo. As regras de forma do `PADRAO_COCORREGO_V25.md` que contrariam este estudo (silhueta em
degraus de caixas, "corpulento", 21% de planos, rosto em cubo largo) não valem mais.

Prancha: [`prancha_lado_a_lado.png`](prancha_lado_a_lado.png) — nossos 3 ao lado de Blaziken, Quaquaval,
Sirfetch'd, Decidueye e Delibird, todos na mesma altura; linhas: frente, 3/4 e **de longe** (como no jogo a ~12
blocos). Números em `../dados_estudo5/`. Scripts: `../scripts/medir_leitura.py` (geometria e cor, com a checagem)
e `../scripts/prancha_leitura.py`.

---

## 1. O que a imagem mostra (antes dos números)

| | Esporocó (10) | Cocórrego | Pirococó |
|---|---|---|---|
| de longe se lê | uma **ave** de cabelo vermelho | um **caixote laranja** com uma cabeça-cubo azul | uma **coluna** vermelho-roxa |
| corpo | ave por baixo, folhas por cima | o quimono **substitui** o corpo | asas viram **duas portas** do ombro ao chão |
| pernas | finas, compridas, à mostra | botas largas, curtas | curtas e escuras, somem |
| cabeça | pequena, rosto no meio do cabelo | cubo de 20 u, largo como o peito: **mascote** | 5 coisas em cima (crista, aro, chifres, juba, placa) |
| pose | assimétrica (flor de um lado, mecha do outro) | estátua espelhada | estátua espelhada |
| borda | recortada (cartas de cabelo e folha) | lisa (caixas) | lisa (caixas) |
| cor | 3 zonas: vermelho em cima, creme no meio, verde embaixo | laranja e azul **gritando** em áreas enormes | 6 cores salpicadas por toda parte |

O Cobblemon faz o que a Esporocó faz: **o corpo de ave está sempre lá** (pescoço, peito, cintura, perna, pé) e a
roupa/armadura/manto é pintada ou presa **sobre** esse corpo. Quaquaval é um dançarino de roupa e continua sendo
um pato esguio; Decidueye tem manto e capuz e continua sendo uma coruja; Sirfetch'd tem armadura e lança e continua
sendo um pato redondo.

## 2. Os números

Medido em 3 nossos + 8 bípedes do Cobblemon (`dados_estudo5/leitura.json`).

| medida | Esporocó | Cocórrego | Pirococó | Cobblemon (faixa) | o que significa |
|---|---|---|---|---|---|
| planos (% dos cubos) | **49** | 21 | 25 | 43–83 (Infernape 35) | cartas recortadas = borda orgânica |
| recorte da silhueta | **7,5** | 5,7 | 5,9 | 8,3–11,3 | borda viva × caixa lisa |
| largura no terço de baixo ÷ maior largura | **0,62** | 0,76 | 0,98 | ~0,3–0,7 | base estreita, pé à mostra |
| onde começa o tronco (÷ altura) | **0,21** | 0,14 | 0,12 | 0,15–0,38 (lutadores 0,33–0,38) | perna de ave à mostra |
| largura do crânio ÷ altura | **0,21** | 0,31 | 0,20 | 0,06–0,21 adultos; 0,30 só nos redondos | 0,30 = proporção de filhote/mascote |
| simetria da silhueta de frente | **0,70** (render idle) | 1,00 | 0,95 | 0,41–0,97 | 0,97+ = estátua |
| saturação média | **0,51** | 0,74 | 0,57 | 0,26–0,61 | 0,74 = plástico de brinquedo |
| pixels muito saturados | 38% | **66%** | 37% | 0–56% | |

**Na checagem automática, a Esporocó passa em todas; cada Cobblemon falha em no máximo 1–3 (sempre explicável:
Delibird e Sirfetch'd são redondos de propósito); o Cocórrego falha em 8 e o Pirococó em 5.** Nenhuma regra
sozinha decide, o que separa é a soma.

## 3. A régua nova — 8 regras de leitura

Valem para todo galeto novo e para qualquer refação. Rodar `medir_leitura.py` no esboço e na candidata:
**no máximo 1 fora da faixa, e só com motivo escrito**.

1. **Corpo de ave primeiro, roupa depois.** Montar o esqueleto de ave (cabeça, pescoço/gola, peito, cintura,
   coxa, canela, pé) e só então vestir. Roupa, armadura e manto são pintura + poucas peças presas ao corpo; nunca
   uma caixa que engole o corpo.
2. **Perna à mostra.** O tronco começa a ≥ 0,20 da altura; canela fina (2–3 px) e pé com dedos. Bota larga e curta
   mata a ave.
3. **Base estreita.** No terço de baixo, a largura ≤ 0,65 da maior largura. Nada de saia, manto ou asa descendo em
   bloco até o chão dos dois lados.
4. **Crânio de adulto.** Largura do crânio ≤ 0,23 da altura. Cabeça larga como o peito vira mascote.
   No máximo **2 elementos** em cima da cabeça (ex.: cabelo + crista); o resto vira pintura.
5. **Borda recortada.** ≥ 40% dos cubos são planos (cabelo, franja de pena, folhas, borda de manga, ponta de
   cauda), com recorte em pixel. Recorte ≥ 7.
6. **Nada de estátua.** Simetria ≤ 0,9: um lado diferente do outro no design (mecha, acessório, flor, arma) ou na
   pose idle (peso numa perna, cabeça levemente virada, um braço mais alto).
7. **Cor de pena.** Saturação média ≤ 0,62; saturação forte só em acentos pequenos (crista, olho, joia).
8. **Cor em zonas.** 2–3 cores grandes em faixas (cima / meio / baixo, como a Esporocó: vermelho / creme /
   verde), um centro claro (peito/pescoço) que guia o olho ao rosto, e 1 cor de acento. Nada de 6 cores
   salpicadas.

**Primeiro uso (Cocórak v17, 22/11):** a regra 6 (simetria) é fraca para design simétrico. Blaziken (0,97) e
Decidueye (0,93) passam no olho, e girar a cabeça ou pôr um braço em guarda quase não muda a silhueta de frente.
Nesses casos, a assimetria fica para a animação idle. A conferência que mais ajudou foi a de baixo, a do contorno.

E três conferências obrigatórias antes de mostrar ao dono:
- **Contorno contra a ficha:** largura ÷ altura de frente em 12 faixas, ficha × modelo (render de frente com
  `scripts/prancha_leitura.py`; em cada faixa, a largura da silhueta ÷ a altura total; o script do Cocórak que fazia
  isso foi apagado com o 3D dele em 22/11). Ela mostrou que a v16 d do Cocórak era larga em cima e estreita
  embaixo, o contrário da ficha, e que a v17 alargou o meio. O olho não tinha visto nenhum dos dois.
- **Teste de longe:** a linha de baixo da prancha (40 px de altura). Tem de se ler "ave" em 1 segundo.
- **Lado a lado:** sempre ao lado da Esporocó e de 2 bípedes do Cobblemon parecidos com o design, na mesma altura.

## 4. Diagnóstico de cada um

**Cocórrego (8 fora).** O problema não é detalhe, é a construção: cabeça-cubo de 20 u sobre um quimono-caixote,
sem pescoço, sem cintura e sem perna; laranja e azul saturados em áreas enormes. Refazer: ave de peito largo com
pescoço e gola, quimono **pintado** no tronco + mangas largas em planos, faixa dourada fina, saia curta acima do
joelho, canela à mostra, crânio ~13 u, laranja dessaturado para ~0,6.

**Pirococó (5 fora).** Excesso de coisa na cabeça e asas-porta até o chão. Refazer: tirar 3 dos 5 elementos da
cabeça (fica crista + cabelo; aro e chifres viram pintura ou somem), asas presas ao braço e terminando na altura
do quadril com ponta recortada, cauda de chamas atrás (não do lado), pernas mais compridas e claras, cores em 3
zonas (vermelho / creme / roxo-acento).

**Esporocó.** Fica como está (`modelos/esporoco/oficial/`, apagado em 25/12, com os modelos antigos). É o molde.

## 5. Por que errei antes

Medi fidelidade à ficha, escala e número de cubos, mas **não medi se o modelo lê como ave**. A ficha 2D tem
roupa e pose de ação que, copiadas em caixas, escondem o animal. O revisor dava nota à fidelidade de cada parte, e
um modelo pode ter cada parte fiel e o conjunto estranho. Daqui em diante a checagem de leitura vem **antes** da
fidelidade.
