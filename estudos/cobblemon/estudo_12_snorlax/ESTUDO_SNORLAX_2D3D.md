# Estudo 12 — Snorlax: como a arte 2D virou o modelo 3D do Cobblemon (23/11/2026)

Pedido do dono, antes de refazer o Cocórak: pôr o Snorlax ao lado da arte 2D de referência e entender como ela foi
adaptada. Nota do dono para o Snorlax: **10/10** no conjunto (adaptação 2D→3D, criatividade com blocos, cores bonitas).

Material:
- arte oficial (PokeAPI `official-artwork/143.png`);
- modelo do Cobblemon 1.6.1 (`snorlax.geo.json`, `snorlax.png` 256 × 128, `ground_idle`);
- renders no `ferramentas/render_geo.py` (frente vista de cima como a arte, 3/4, perfil, costas e de cima), parte por
  parte (cabeça, barriga + peito, braço, perna e pé) e a sobreposição das silhuetas.

As pranchas com a arte oficial ficaram fora do repositório (direito autoral), como no Estudo 7. Os scripts estão em
`scratchpad/crk/snorlax_*.py` e podem ser refeitos com os mesmos caminhos do Estudo 7.

## 1. O que a arte tem

- **Pose:** sentado, pés para a frente mostrando a sola.
- **Corpo:** uma pera; a barriga creme enorme é a forma dominante.
- **Cabeça:** menor que o corpo, com orelhas triangulares nos cantos de cima. A "máscara" creme do rosto tem uma ponta em
  V descendo da testa.
- **Rosto:** olhos fechados (2 riscos curvos) e boca com 2 caninos.
- **Braços:** grandes, abertos para os lados e para baixo, com 3 garras brancas.
- **Pés:** sola creme com almofada marrom e 3 garras.
- **Cores:** 2 dominantes, azul-petróleo e creme. Contorno preto.

## 2. O que o modelo fez, parte por parte

| parte | arte | modelo | como |
|---|---|---|---|
| pose | sentado | **em pé** (andar no jogo) | a leitura (pera, barriga, braços abertos) fica; a pose muda |
| barriga | oval creme gigante | barriga 38 × 26 × 28 + peito 32 × 9 × 24 por cima (3 u mais estreito de cada lado, frente 2 u para trás) | o oval é **UMA pintura só** que atravessa as 2 caixas; a beira da caixa de baixo (o degrau) é pintada como **linha de brilho** quase branca: o degrau vira o brilho de uma barriga redonda |
| cabeça | redonda, menor que o corpo | caixa 21 × 15 × 16, frente 4 u atrás do peito, centrada sobre o corpo | a máscara creme é **desenhada pixel a pixel** só na face da frente, com a ponta em V da testa copiada da arte; os lados e a nuca são lisos, na cor do corpo |
| olhos e boca | riscos curvos e 2 caninos | olho = barra de 5 × 1; boca = barra de 9 × 1 com 2 caninos de 2 px (planos rentes à face, trocados por expressão) | o mínimo que ainda lê a expressão |
| orelhas | triângulos | 2 caixas em degrau (7 × 4 × 7 + 4 × 2 × 5), giradas 24° para fora | triângulo vira pirâmide de 2 degraus, não plano |
| braços | largos, abertos, 3 garras | 2 caixas grossas (15 × 12 × 14 + 7 × 10 × 12) giradas ~40° para fora e para baixo no idle; 3 garras em plano de 3 × 2 | o braço inclinado QUEBRA a caixa do corpo na silhueta de frente e preenche a largura da arte |
| pernas e pés | sola com almofada | perna 13 × 9 × 16 bem escura (na sombra), pé 15 × 5 × 18 cor de sola, 3 dedos em cubo 3 × 3 × 3 | a almofada marrom fica na face de baixo do pé (aparece deitado) |

## 3. Proporções (arte × modelo)

- largura ÷ altura do conjunto: arte 1,25; modelo ~1,17 (com os braços);
- cabeça com orelhas ÷ altura: arte 0,44–0,46; modelo ~0,47;
- barriga do modelo = 0,66 da altura de largura e 0,45 de altura;
- sobreposição das silhuetas: **o modelo NÃO enche a silhueta da arte**. As caixas são o miolo, mais estreito que a
  barriga redonda no ponto mais largo. Quem leva a largura são os braços inclinados, e a cabeça fica no mesmo lugar.

## 4. Cor (k-médias, arte sem contorno × textura)

| | arte | modelo | mudança |
|---|---|---|---|
| corpo (meio-tom) | `#28667d` H196 S68 V49 | `#466b6c` H183 S35 V43 | mais verde, **metade da saturação**, um pouco mais escuro |
| corpo (sombra) | — | `#263b48` H203 S46 V28 · `#2d4e54` H189 | a sombra gira para o azul, a luz para o verde (giro de matiz) |
| creme (luz) | `#f0e4d8` H32 S10 V94 | `#f8e9cd` H39 S17 V97 | **mais quente e mais saturado** |
| creme (sombra) | `#c9bdb5` H25 S10 V79 | `#e0c0a3` H28 S27 V88 | sombra do creme alaranjada, não cinza |

- Contraste de valor maior que na arte: corpo V 28–43 × creme V 88–97.
- Pintura do corpo: **ruído manchado** de 3–4 tons em toda a face, mais escuro nas beiras, embaixo e atrás, mais claro
  na frente e em cima. É uma regra só, para o bicho inteiro.
- Pintura do creme: degradê radial (centro e alto claros, beira quente e mais escura) e beira em degrau de pixel contra
  o corpo. Sem contorno preto.

## 5. Os princípios (o que faz o 10/10)

1. **Uma forma dominante.** A barriga oval responde por quase metade da leitura. Ela é pintura, atravessa os blocos
   empilhados e nunca é peça colada por cima.
2. **Poucas cores, contraste forte.** 2 cores dominam, e o resto (garras, rosto) é minúsculo. As cores da arte são
   ajustadas: o corpo fica mais escuro e menos saturado, e a forma clara fica mais quente.
3. **Blocos são o miolo; os membros fazem a silhueta.** O corpo empilhado afina para cima, a cabeça fica recuada e os
   braços saem inclinados. Ninguém tenta encher o contorno redondo da arte com caixas.
4. **Degrau vira luz.** A beira de cada degrau recebe 1 linha clara, e a caixa passa a ler curva.
5. **Pintura só onde a arte tem desenho.** Máscara e barriga ficam na frente; lados e costas ficam lisos na cor do
   corpo, com ruído e sombra. Nada de marca espalhada.
6. **Detalhe mínimo, no tamanho certo.** Olho de 1 px de altura, caninos de 2 px, garras de 3 × 2. Os triângulos (orelhas)
   viram degraus de caixa.
7. **A pose serve o jogo.** Muda a pose da arte (sentado → em pé) e mantém a leitura.

## 6. O que isso diz sobre o Cocórak v70 (2/10 do dono)

| princípio | Snorlax | Cocórak v70 | o que fazer |
|---|---|---|---|
| forma dominante | 1 oval creme pintado | creme em 12 placas coladas; roxo espalhado em rabiscos finos | o V creme da juba como UMA pintura grande que atravessa peito e barriga (como o oval), com volume só onde a ficha tem relevo |
| cores | 2 dominantes, contraste forte | dourado encardido, creme acinzentado, roxo em 6 lugares | dourado mais quente e limpo, creme quente (sombra alaranjada), roxo só nas marcas grandes da ficha |
| silhueta | miolo + braços inclinados | corpo + asas verticais = caixote de 48 | asas como os braços do Snorlax: massa grossa, inclinada, quebrando a caixa |
| degrau | linha de brilho | degraus crus em toda parte (bolo de andares) | linha clara na beira de cada degrau; menos degraus |
| pintura | 1 regra para o corpo todo | 5 jeitos diferentes | 1 regra: ruído manchado no dourado, degradê no creme |
| detalhe | mínimo | bochechas de "protetor de ouvido", listras finas | detalhe pequeno e só onde a ficha tem |
| cauda | — | caixote listrado | a cauda é a 2ª forma grande da ficha: precisa ler pluma de todo ângulo |
