# Cocórrego: por que o modelo está ruim (estudo de 19/11/2026)

O dono, depois da v17: "não estou vendo progresso algum nele, continua horrível [...] não vejo nada muito
aproveitável nesse modelo". Este estudo mede o Cocórrego v17 contra o Pirococó r57 (aprovado) e contra modelos do
Cobblemon de corpo gordo, de roupa ou de ave grande, tirados do Cobblemon 1.6.1 instalado no PC (só para medir).

Prancha: `estudo_escala_no_jogo.png` (todos no tamanho que têm dentro do jogo).

## 1. Os números

| Modelo | Altura no jogo | Altura do modelo | Pixel de textura por pixel do Minecraft | Cubos (planos) | Maior face | Cores |
|---|---|---|---|---|---|---|
| **Cocórrego v17** | 2,75 blocos | **95 u** | **2,16** | 92 (18) | **36×38 = 1.368 px** | 56 |
| Pirococó r57 | 2,04 | 57,5 u | 1,76 | 155 (30) | 16×9 = 144 px | 59 |
| Empoleon | 2,60 | 52 u | 1,25 | 106 (54) | 21×16 = 336 px | 29 |
| Snorlax | 3,62 | 58 u | 1,00 | 63 (35) | 38×28 = 1.064 px | 35 |
| Emboar | 3,04 | 42 u | 0,87 | 106 (74) | 22×17 = 374 px | 35 |
| Hariyama | 2,44 | 30 u | 0,77 | 50 (23) | 23×15 = 345 px | 25 |
| Incineroar | 2,67 | 50 u | 1,18 | 172 (75) | 15×10 = 150 px | 39 |
| Machamp | 2,46 | 33 u | 0,83 | 83 (3) | 10×8 = 80 px | 46 |

## 2. As causas, da mais grave para a menos grave

### Causa 1 — A resolução está errada (o erro de base)

O Cocórrego tem 95 unidades de altura para ficar com 2,75 blocos no jogo. Os bichos corpulentos do Cobblemon com
esse mesmo tamanho no jogo têm de **30 a 58 unidades**. O nosso tem de 2 a 3 vezes mais pixels em cada direção, ou
seja, de 3 a 8 vezes mais pixels na mesma área.

Como isso aconteceu: as medidas começaram em 72 unidades ("mesma densidade do Pirococó", 1,76, que já é o teto do
Cobblemon e serve para uma ave fina e cheia de peças). Depois a forma alta (opção B) e a crista levaram o modelo a
95 unidades sem aumentar o tamanho no jogo.

O que isso causa:
- **Tudo o que foi pintado fica miúdo.** Sobrancelha de 1 px, olho 3×3 numa cabeça de 23, lapela de 6 num peito de
  36, corda de 3 px: de longe vira risco e ponto. No Cobblemon, cada pixel é um pedaço visível do bicho.
- **As caixas ficam enormes e vazias.** O peito tem 1.368 pixels numa face só. Para não ficar liso eu enchi de
  granulado e de estampas pequenas repetidas, e isso lê "caixa com papel de parede".
- **Não combina com os outros no jogo.** Ao lado do Pirococó e de qualquer Pokémon, o pixel do Cocórrego é o menor.

### Causa 2 — A forma é uma pilha de caixas retas, não a silhueta da ficha

Na ficha ele é uma **pera**: cabeça redonda afundada numa gola gorda, ombros caindo, mangas em sino, barriga larga,
patas grandes. No modelo: cabeça em cubo de tampo reto, ombros retos, tronco de paredes verticais ("geladeira"),
patas chatas de 4 px sob um corpo de 60.

Como o Cobblemon resolve corpo gordo com caixas:
- **Degraus:** 2 ou 3 caixas de larguras diferentes (Empoleon: tronco estreito em cima e largo embaixo).
- **Forma pintada:** a barriga do Snorlax é um oval pintado numa caixa só.
- **Pano em planos inclinados:** a saia do Hariyama são placas finas abertas para fora.

### Causa 3 — O rosto não tem hierarquia

Na ficha o rosto se lê de longe por 4 formas grandes: as sobrancelhas grossas em V (preto e vermelho, do bico até a
crista), o bico grande, a barbela vermelha grande e as bochechas redondas. O olho é pequeno, escondido embaixo da
sobrancelha.

No modelo essas formas ocupam uma fração do rosto: bico de 6 numa cabeça de 23 (26%, e pouco saliente), barbela em
placa chata, sobrancelha em linha fina. Sobra azul liso. No Pirococó o bico tem metade da largura da cabeça.

### Causa 4 — A crista são palitos

Na ficha a crista é uma **massa**: uma juba de penas azul-escuras, com cerca de 1/3 da altura da cabeça, que nasce
na testa, varre para trás e desce até o capuz, com o contorno em pontas.

No modelo são 5 hastes separadas. O Cobblemon faz esse tipo de peça com uma massa sólida e o contorno **recortado em
planos** (Emboar: 74 planos de 106 cubos; Braviary: 52 planos só na crista). O Cocórrego tem só 18 planos em 92
cubos (20%, contra 45% na mediana do Cobblemon).

### Causa 5 — A textura não dá volume

Olhando as texturas do Snorlax, do Emboar e do Empoleon:
- Cada face é sombreada como **volume**: clara em cima e no meio, escurecendo para baixo e para as bordas, em
  manchas largas com pontilhado suave entre os tons.
- Os desenhos são **poucos e grandes**: o arabesco do Emboar atravessa o peito inteiro.
- Paleta de 25 a 35 cores.

No Cocórrego:
- As faces são chapadas num tom só, com granulado aleatório por cima ("lixa") e uma linha clara no topo.
- As estampas (onda, tomoe, corda) são carimbos pequenos repetidos.
- 56 cores.

### Causa 6 — O processo me enganou

- Remendei a mesma base da v3 até a v17 sem questionar as decisões de base (escala e construção).
- Confiei nas notas do revisor, que subiram de 8 para 9 enquanto o dono não via melhora. O revisor comparava com a
  ficha detalhe por detalhe, e não com o nível dos modelos prontos.
- Li "poucos blocos" como "caixas gigantes". O Cobblemon usa poucos blocos **numa resolução baixa**; aí cada bloco é
  uma peça legível.

## 3. O que muda na reconstrução (v18, do zero)

1. **Escala:** cerca de 60 unidades de altura para 2,75 blocos (1,36 pixel por pixel do Minecraft, entre o Empoleon
   e o Pirococó). Textura 128×128. Cabeça com ~16 de largura, tronco ~24, mangas até ±24.
   - Consequência: no jogo o pixel do Cocórrego fica um pouco maior que o do Pirococó, como acontece no Cobblemon
     entre um bicho corpulento e uma ave fina.
2. **Silhueta primeiro, em degraus:** ombro estreito → barriga → barra larga; cabeça afundada 2–3 px na gola; mangas
   em trapézio; patas grossas.
3. **Rosto com as 4 formas grandes:** bico 4×3×4 saliente, barbela em peça 3D, sobrancelha grossa em V, bochechas.
   Olho 2×2.
4. **Crista em massa:** caixas sólidas mais planos recortados em pontas, cruzados, para ler de frente e de lado.
5. **Textura por volume:** sombreamento de cima para baixo com pontilhado entre tons vizinhos, sem granulado
   aleatório; estampas grandes e poucas (uma onda por manga, um tomoe de cada lado, uma nuvem nas costas); paleta
   de até ~36 cores.
6. **Régua de julgamento:** a prancha na escala do jogo, ao lado do Empoleon, do Snorlax, do Emboar e do Pirococó. O
   revisor compara com esses modelos, não só com a ficha. Quem aprova é o dono.
