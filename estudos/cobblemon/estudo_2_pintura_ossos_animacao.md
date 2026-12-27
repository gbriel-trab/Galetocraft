# Estudo 2: pintura, ossos, animação e passagem do 2D para o 3D no Cobblemon

**Pedido do dono (21/11/2026):** um estudo detalhado do modelo Cobblemon com foco em quatro frentes: a pintura, a
estrutura dos ossos, as animações e como um desenho 2D vira um modelo 3D.

**Base:** baixei de novo os arquivos do repositório público em 21/11/2026 e medi tudo por script:

| o que | quantidade |
|---|---|
| modelos `.geo.json` | 1.170 |
| animações em `.animation.json` | 1.010 arquivos, com cerca de 7.000 animações dos tipos estudados |
| texturas casadas com o modelo | 1.165 |
| artes 2D oficiais comparadas com o modelo | 12 espécies, 10 delas aves ou criaturas de fogo |

O primeiro estudo (`estudo_estilo_cobblemon.md`) já cobre escala, número de peças, planos e o rosto. Este aqui não
repete isso: **mede o que lá ficou só descrito.**

**Lado a lado com os nossos:** cada número do Cobblemon vem acompanhado do mesmo número medido nos três galetos
aprovados (Cocórrego v25, Esporocó v12 e Pirococó r22), para mostrar onde estamos iguais e onde estamos diferentes.

**Arquivos:**

- **Scripts:** `scripts/medir_pintura.py`, `scripts/medir_ossos_anim.py` e `scripts/medir_2d_3d.py`.
- **Números brutos:** `dados_estudo2/`.
- **Imagens:** `imagens/texturas_faces_close.png`. A prancha arte 2D × modelo (`arte2d_vs_modelo.png`) tem arte oficial
  da Nintendo/Game Freak e por isso NÃO vai para o repositório (que é público): fica só na máquina do dono, em
  `_rascunho_claude/estudo2/`, e o `scripts/medir_2d_3d.py` a gera de novo.

**Licença:** os modelos do Cobblemon têm licença CC não comercial e a arte oficial é da Nintendo/Game Freak. As duas
servem **só como referência de técnica**: nenhuma geometria, textura ou arte deles entra no Galetocraft.

---

## 0. Resumo: as 5 descobertas que mais importam

1. **A pintura deles é granulada; a nossa é chapada.** Este é o maior contraste do estudo.

   | medida | Cobblemon | nossos aprovados |
   |---|---|---|
   | cores numa face de ~70 px | 4 | 2 |
   | pixels de "grão" dentro da face | ~5% | 0% |
   | passo de luz entre tons vizinhos | metade do nosso | o dobro do deles |

   Eles fazem degradês curtos de manchas de pixel. Nós fazemos campos lisos com formas nítidas, um visual mais
   "vetorial". Veja a seção 1.5 e `imagens/texturas_faces_close.png`.

2. **A luz pintada deles é fraca, porque o motor do Minecraft já sombreia.** Eles clareiam o topo e a frente só
   5–7% e escurecem a base e as costas uns 6%. Nós escurecemos a base 26–39%, o que dobra a sombra que o jogo já
   aplica.

3. **O esqueleto separa "o que respira" de "o que pisa".**
   - **Pernas:** em 96% dos modelos são filhas do `body`, e não do tronco. Assim o tronco balança e as pernas
     continuam no chão.
   - **Cabeça:** gira num pivô no pé da nuca.
   - **Cadeias:** cristas, caudas e penas têm 2–4 elos, cada um com o pivô na base.

4. **A animação parada é quase toda fórmula (seno), em laço de 4 s, com cadeias defasadas.**
   - **Tempos:** a respiração repete a cada 2 s; a cauda e o pescoço, a cada 4 s.
   - **Atraso:** cada elo de uma cadeia vem uns **30°** atrás do anterior.
   - **Andar:** o ciclo é de 1 s e a perna gira ±18°. A perna também **sobe e avança** (posição), não só gira.

5. **Do 2D para o 3D, eles mudam cinco coisas.**
   - **Contorno:** tiram o contorno preto da arte.
   - **Luz:** tiram os brilhos pintados na arte.
   - **Cor:** voltam à cor local, um pouco **mais escura (−6% de luz)** e **mais saturada (+7%)** que a arte.
   - **Pose:** trocam a pose de ação por uma pose neutra.
   - **Formas:** o que é redondo vira caixa quase cúbica. O que é fino ou recortado (asas, cristas, penas, caudas)
     vira plano: 70–90% dessas peças são planos.

---

## 1. Pintura

### 1.1 Luz pintada por face (UV de caixa, cubos sólidos de pelo menos 2 px de lado)

Para cada cubo, medi o brilho médio de cada face e dividi pela média das 6 faces do mesmo cubo. Assim sai quanto a
pintura clareia ou escurece cada lado, além do sombreamento do motor.

| face | Cobblemon (p25 / mediana / p75) | Cocórrego | Esporocó | Pirococó |
|---|---|---|---|---|
| topo | 1,00 / **1,06** / 1,11 | 1,23 | 1,12 | 1,18 |
| frente (norte) | 1,02 / **1,07** / 1,13 | 1,04 | 1,14 | 1,06 |
| lados | 0,96 / **1,00** / 1,04 | 1,04 | 1,03 | 0,99 |
| costas | 0,88 / **0,94** / 0,99 | 1,04 | 0,97 | 0,88 |
| baixo | 0,88 / **0,94** / 0,99 | **0,61** | **0,71** | **0,74** |

**Leitura:**

- O motor do Minecraft já desenha o topo a 100%, a frente e as costas a 80%, os lados a 60% e a base a 50%.
- Por isso o Cobblemon só "empurra" a luz de leve: **frente e topo um pouco mais claros, costas e base um pouco mais
  escuras**.
- A frente mais clara também é o peito e a barriga, que costumam ser de cor clara.
- **A nossa base escura demais soma com a sombra do motor.** A barriga e a parte de baixo das penas ficam quase pretas
  quando vistas de baixo, ou na Rinha com a câmera baixa.
- **Faixa total de valor** (do 5% mais escuro ao 5% mais claro): Cobblemon 148/255; nossos 169–200. Os nossos têm mais
  contraste.

### 1.2 Degradê vertical dentro das faces laterais

| medida | Cobblemon | nossos |
|---|---|---|
| terço de cima ÷ terço de baixo (faces com pelo menos 4 px de altura) | 1,105, ou seja, 10% mais claro em cima | 1,16 / 1,00 / 1,00 |
| faces com o topo mais claro | 66% | Cocórrego 60%, Esporocó 25%, Pirococó 37% |

**Leitura:** a luz "desce" pela face em 2 ou 3 faixas de manchas, nunca num degradê liso. É a "oclusão pintada" do
primeiro estudo, agora medida.

### 1.3 Contorno: não existe

| medida | Cobblemon | nossos |
|---|---|---|
| borda de 1 px da face ÷ miolo | **0,99** (só 21% das faces têm a borda mais escura) | 1,00 (sem contorno) |
| borda do recorte nos planos (pixel opaco vizinho de transparente) ÷ miolo | **0,98** (só 35% escurecem) | **0,89 / 0,85 / 0,79** (60–83% escurecem) |

**Leitura:** nos planos recortados (penas, cristas, chamas), **nós desenhamos contorno escuro na borda e eles quase
não desenham.** Eles separam a pena do fundo pela cor da própria pena, e a borda escura aparece só quando faz parte
do desenho, como na ponta preta de uma pena.

### 1.4 Rampas de cor (pares de pixels vizinhos do mesmo material)

Medi 753 mil pares de pixels vizinhos de tons diferentes do mesmo material (matiz a menos de 35° e luz diferente).

| medida | Cobblemon | Cocórrego | Esporocó | Pirococó |
|---|---|---|---|---|
| passo de luz entre tons vizinhos (HLS) | **0,055** (p25 0,047; p75 0,073), cerca de 14/255 | 0,106 | 0,114 | 0,086 |
| giro de matiz por passo | **4°** | 2,9° | 5,3° | 4,4° |
| a sombra gira para o azul | **85%** | 84% | 87% | 77% |
| passo sem giro de matiz | 30% | 51% | 24% | 37% |
| sombra mais saturada | só 25% (na mediana, a sombra é um pouco *menos* saturada: −0,045) | ≈ 0 | ≈ 0 | ≈ 0 |

**Para onde a sombra gira, por família de cor:**

| cor clara | a sombra vai para | giro |
|---|---|---|
| amarelo e laranja | vermelho | −3,8° |
| verde | ciano | +4,4° |
| ciano | azul | +4,2° |
| vermelho e magenta | roxo | −2,6° a −3,9° |
| azul puro (240–270°) | quase não gira | — |

**Leitura:**

- O nosso **giro de matiz já está certo.**
- **O passo é o dobro do deles.** O Cobblemon usa tons bem próximos, 4–5 por material, com degraus pequenos.
  - Com o passo pequeno, o volume aparece "macio" mesmo em pixel.
  - Com o nosso passo grande, o volume aparece "recortado em bandas".
- **Quantos tons por família de cor** (só os que cobrem pelo menos 0,5% da textura): **3** na mediana, com p75 5 e
  p90 8.

### 1.5 Dentro de uma face grande: cores e grão

Medi as faces sólidas de pelo menos 6×6 px.

| medida | Cobblemon (31 mil faces) | Cocórrego | Esporocó | Pirococó |
|---|---|---|---|---|
| área mediana da face | 72 px | 155 px | 78 px | 70 px |
| **cores diferentes na face** | **4** (p25 3, p75 5) | 2 | 2 | 2 |
| **grão** (pixel do miolo sem nenhum vizinho da mesma cor) | **4,8%** (p75 9,5%) | 0% | 0% | 0% |
| pixels isolados na textura inteira | 11,7% | 1,6% | 3,1% | 5,2% |

**O que se vê** (imagem `imagens/texturas_faces_close.png`, com a tira completa do cubo em close):

- **Torchic:** laranja em 4 tons, manchas de 2–4 px e o tom mais escuro descendo pelas laterais.
- **Braviary:** vermelho e azul-ardósia com "musgo" de pixels. A **fronteira entre os dois materiais é serrilhada,
  em forma de pena**, e não uma linha reta.
- **Talonflame:** cinza com manchas laranja desenhadas como pequenas penas. É um padrão, não ruído.
- **Blaziken:** a passagem do vermelho para o amarelo é feita em **chamas serrilhadas** de pixel.
- **Cocórrego v25:** campos lisos, divisões retas e formas gráficas (laço, faixa). É bonito e limpo, mas é outro
  estilo: mais "emblema", menos "material".

**Como é o grão deles:**

- não é ruído aleatório;
- são **pares e trincas de pixels de um tom vizinho**, agrupados onde a luz muda (perto das bordas, nas dobras, no
  pé das penas);
- deixam o miolo de áreas grandes quase liso.

### 1.6 Receita de pintura (tirada das medições)

1. **Base:** a cor local da ficha, levemente escurecida e saturada se a ficha vier "iluminada" (veja a seção 4.1).
2. **Rampa de 4–5 tons por material:**
   - passo de luz de 5–7% (cerca de 12–18/255);
   - giro de 3–5° por passo: a sombra vai para o vermelho ou o azul, e a luz para o amarelo;
   - saturação quase constante.
3. **Luz pintada fraca:**
   - topo +6%, frente +7%, costas −6%, base −6%;
   - nas laterais, uma faixa mais clara em cima (+10%);
   - **não escurecer a base mais que isso**, porque o motor já faz o resto.
4. **Grão:**
   - em cada face grande, 3–5 cores, com cerca de 5% dos pixels em pares ou trincas de tom vizinho;
   - colocar o grão onde a luz muda, não espalhado por igual.
5. **Fronteira entre materiais com forma:** serrilhada como pena ou chama, nunca uma linha reta de régua (exceto
   em peças que são mesmo retas, como faixas e placas).
6. **Planos recortados sem contorno escuro automático:**
   - a borda tem o tom da própria pena;
   - o tom mais escuro vai só onde a ficha mostra (ponta, raque da pena).

> **Atenção:** os nossos aprovados seguem um estilo mais gráfico, que o dono aprovou com 10/10. Esta receita **não
> é ordem para repintar os aprovados** (parte aprovada fica travada). É o que separa a nossa pintura da do
> Cobblemon. Para testar, o caminho é uma prancha A/B no próximo galeto: a mesma face chapada e granulada, lado a
> lado, para o dono escolher.

---

## 2. Ossos (estrutura do esqueleto)

### 2.1 Números gerais (1.170 modelos)

| medida | p10 | mediana | p90 |
|---|---|---|---|
| ossos | 29 | 63 | 109 |
| profundidade máxima da árvore | 6 | 9 | 14 |
| ossos **sem cubo** (só controle e agrupamento) | — | **34%** | 50% |
| ossos girados em repouso | — | 20% | 42% |

- **Osso raiz:** tem o nome da espécie em **99,7%** dos modelos.
- **Partes presentes:**

  | parte | modelos que têm |
  |---|---|
  | tronco | 100% |
  | olho | 99,8% |
  | boca ou maxila | 85% |
  | **pálpebra** | **80%** |
  | `head` | 80% |
  | perna | 71% |
  | cauda | 63% |
  | asa | 61% |
  | braço | 59% |
  | pé ou dedo | 55% |
  | crista ou pena | 52% |
  | **pescoço** | **42%** |

### 2.2 Regras de hierarquia (medidas)

| regra | número | por quê |
|---|---|---|
| **Pernas filhas do `body`, não do tronco** | 996 de 1.034 (96%) | o tronco respira e balança sem arrastar as pernas; os pés ficam plantados |
| **Pivô da cabeça no pé da nuca** | a 17% da altura da cabeça e a 63% da profundidade, para trás | a cabeça gira como sobre o pescoço, sem "girar pelo nariz" |
| **Pivô da perna no quadril** | a 89% da altura da perna | a perna balança da coxa |
| **Pivô da asa no ombro** | na ponta de dentro (0,0) | a asa abre a partir do corpo |
| **Cadeias com pivô na base de cada elo** | cauda: 2 elos (151), 3 (139), 4 (92), 1 (121), 5 ou mais (cerca de 150) | o atraso de fase gera a onda (seção 3.4) |

### 2.3 Esqueleto real de uma ave bípede (Combusken, 60 ossos, simplificado)

```
combusken                    raiz, pivô (0,0,0), sem cubo
└ body                       sem cubo: tudo que balança junto
  ├ waist ─ torso            cintura e peito (respiram)
  │   ├ arm ─ forearm ─ claws          braço em 3 elos; garras são planos
  │   ├ head (pivô na nuca)
  │   │   ├ jaw                        maxila: abre no grito
  │   │   ├ feathers (grupo vazio)
  │   │   │   └ comb_middle1 ─ comb_middle2, comb_left1 ─ 2, comb_right1 ─ 2   cristas: cadeias de 2 planos
  │   │   └ eye_left/right ─ eyelid    olho + pálpebra (piscar)
  │   ├ fluff (grupo)  10 planos de penugem girados ±5–40°
  │   └ tail1 ─ tail2
  └ leg_right ─ leg_right_mid ─ foot ─ toe1..3 + toe_back ─ toenail (plano)
```

### 2.4 Os ossos de controle (o "truque" profissional)

O Talonflame tem 141 ossos, e boa parte é só controle:

- **`head ▸ head_ai ▸ head_angle`:** três níveis para a mesma cabeça.
  - `head` recebe a animação;
  - `head_ai` recebe o "olhar para o jogador" (`q.look('head')`);
  - `head_angle` guarda o ângulo de repouso.
  - Assim as três coisas somam sem brigar.
- **`wings ▸ wings_open | wings_closed`:** dois conjuntos de asa, um aberto e um fechado. A pose mostra um e esconde
  o outro. **Não se anima a asa abrindo:** troca-se a geometria.
- **`face ▸ eyes ▸ eye ▸ pupil / eye_emote`, `eyelid`, `eyebrow`, `mouth ▸ beak / jaw`:** o rosto inteiro é uma árvore
  própria. Cada expressão é uma peça trocada (primeiro estudo, seção 4).
- **`locator_*`:** pontos vazios para efeitos e itens. Exemplos: `locator_mouth` (partícula do golpe),
  `locator_eye_*`, `locator_seat_1` (montaria), `locator_item_hat`, `locator_wing_*`.

### 2.5 Nossos aprovados

| | ossos | cubos | pescoço | pálpebra | maxila | cadeias | ossos de controle |
|---|---|---|---|---|---|---|---|
| Cocórrego v25 | 27 | 64 | não | não | não | não (crista com 1 elo) | não |
| Esporocó v12 | 44 | 88 | não | sim (`palpebras`) | não | `cipo1 ▸ 2 ▸ 3`, `juba ▸ juba2` | `cipo` |
| Pirococó r22 | 29 | 77 | não | não | não | `aro ▸ crista ▸ chamas`, `asa ▸ penas` (as 3 caudas são irmãs, sem elos) | `aro` |

**O que já está certo:**

- as pernas são filhas da raiz, irmãs do `corpo`, pelo mesmo motivo que no Cobblemon;
- o pivô da cabeça fica na base;
- os dedos saem do pé girados ±28–30°.

**O que falta para animar no padrão deles:**

1. **`pescoco`** entre o corpo e a cabeça, para a cabeça "bicar" e esticar no grito e no ataque.
2. **`palpebra_d` e `palpebra_e`** (e, se houver expressões, `palpebra_brava`), para o piscar.
3. **`maxila`** (a metade de baixo do bico), para o grito (`cry`) e o golpe.
4. **Cristas, barbelas e caudas em 2–3 elos**, com o pivô na base de cada elo, para a onda.
5. **Ossos de controle vazios:**
   - `cabeca_olhar` entre `cabeca` e o rosto, para o Java girar a cabeça na direção do alvo sem brigar com a
     animação;
   - `asas_abertas` e `asas_fechadas`, nos galetos que voam.
6. **`ponto_bico`, `ponto_peito` e `ponto_topo`** (ossos vazios), onde nascem as partículas dos golpes na Rinha.

---

## 3. Animações

### 3.1 Que tipo de canal cada animação usa

| animação | fórmula (Molang) | valor fixo | quadros-chave | ossos animados (mediana) |
|---|---|---|---|---|
| `ground_idle` (parado) | 13.411 | 12.953 | 187 | 20 |
| `battle_idle` (parado na briga) | 10.002 | 6.221 | 510 | 27 |
| `ground_walk` (andar) | 11.500 | 4.455 | 5.443 | 24 |
| `sleep` (dormir) | 6.975 | 12.287 | 222 | 24 |
| `cry` (grito) | 32 | 75 | 6.462 | 4 |
| `physical` / `special` (golpes) | ~10 | ~460 | ~4.500 | 30 |
| `recoil` (tomou golpe) | 0 | 165 | 3.692 | 13 |
| `faint` (desmaio) | 61 | 1.102 | 6.850 | 24 |
| `blink` (piscar) | 0 | 46 | 3.036 | **2** |

**Leitura:**

- **As animações de laço são procedurais.** Seno e cosseno sobre um valor fixo de pose: o valor fixo põe o osso na
  pose e o seno faz o vaivém.
- **As animações de evento são feitas à mão** em quadros-chave: grito, golpe, dor, desmaio e piscar.

### 3.2 Duração

| animação | mais comum | outros |
|---|---|---|
| `ground_idle` | **4 s** (859 de 962) | 2 s, 8 s |
| `battle_idle` | **4 s** (346) | 2 s (51) |
| `ground_walk` | 4 s (254), **1 s** (102), 2 s (82), 1,33 s (50) | — |
| `sleep` | **4 s** | 8 s |
| `blink` | **0,167 s** (853 de 927) | 0,21 s |
| `cry` | **1,5 s** | 1,0–2,5 s |
| `recoil` | **1,5 s** | 1,0 s |
| `physical` / `special` | **3 s** | — |
| `faint` | **3 s** | — |

### 3.3 Período (o tempo de um vaivém) por parte do corpo

| parte | parado | parado na briga | andar |
|---|---|---|---|
| tronco (respiração) | **2 s** | 2 s (p25 1,34) | **1 s** |
| cabeça | **2 s** | 2 s (p25 1,0) | 1 s |
| pescoço | **4 s** | 2 s | 1 s |
| perna | 2 s | 2 s | **1 s** |
| cauda | **4 s** | 2 s | 1,25 s |
| crista e penas | 2 s (p25 1,34) | 2 s | **0,67 s** |
| asa (fechada) | 2 s | 2 s | 1 s |

**Leitura:**

- **Dentro do laço de 4 s, o tronco respira duas vezes e a cauda balança uma.** Os dois ritmos sobrepostos tiram a
  cara de "metrônomo".
- Na briga tudo acelera: 1,3–2 s.
- No andar, as penas e a crista balançam **mais rápido que o passo**: 1,5× ou 2×.

### 3.4 Atraso de fase nas cadeias

Medi o atraso entre um elo e o seguinte (`tail` → `tail2`, `comb1` → `comb2`...) nas animações de parado e de andar.

| cadeia | atraso por elo (mediana) | p25 – p75 |
|---|---|---|
| cauda (2.573 pares) | **31°** | 19° – 60° |
| crista e penas (958) | **30°** | 19° – 60° |
| asa (415) | 30° | 15° – 60° |
| braço (1.205) | 30° | 0° – 60° |
| pescoço (336) | 30° | −30° – 48° |

**Regra:** cada elo repete o movimento do anterior **30° de fase depois**, cerca de 1/12 do ciclo. Na fórmula, a
partir do 2º elo: `math.sin(q.anim_time*90*k - 30*n)`. A ponta da cauda "chega atrasada", e isso dá a impressão de
peso e de pena solta.

### 3.5 Amplitude (meia amplitude, mediana; rotação em graus, posição em unidades)

| parte | parado | parado na briga | andar | grito | dormir |
|---|---|---|---|---|---|
| tronco, rotação x / y / z | 1 / 1 / 1 | 1 / 2 / 2 | 2 / **5** / 3 | 3,7 / 0,8 / 1,3 | 1 / 1 / 0,9 |
| tronco, sobe e desce (pos.y) | **0,2** | 0,2 | **0,4** | 0,25 | 0,1 |
| tronco, vaivém (pos.x / pos.z) | 0,27 / 0,15 | **0,5** / 0,2 | 0,5 / 0,5 | — / 0,3 | 0,2 / 0,14 |
| cabeça x / y / z | 2 / 1,5 / 1,5 | 2 / 2 / 2 | 2 / **5** / 2 | **7,5** / 2,6 / 2,4 | 1,5 / 1 / 1 |
| pescoço x | 2 | 2 | 2 | 5 | 1 |
| maxila ou bico x | 3 | 4 | 3 | **18** | 3 |
| perna x | 2 | 3 | **18** (p25 10, p75 26) | 9 | 1,5 |
| perna, sobe (pos.y) e avança (pos.z) | 0,1 / 0,1 | 0,16 / 0,1 | **0,5 / 1,0** | 0,45 / 0,2 | 0,1 / 0,1 |
| pé x | 2 | 2,6 | **15** | 10 | 2 |
| asa x / y / z | 1 / 6 / 3 | 2 / 6 / 5 | 2 / 7,5 / 5 | 6,5 / 5 / 7,4 | 1 / 5 / 2 |
| cauda x / y / z | 3 / **5** / 4 | 3,6 / 7 / 3,5 | 5 / **8** / 5 | 7 / 3,4 / 2 | 2 / 2 / 3 |
| crista e penas x / y / z | 3 / 3 / 3 | 4 / 4 / 4 | 4 / 4 / 3,5 | **8** / 4 / 5 | 3 / 2 / 2 |
| braço x / y / z | 2 / 2,5 / 2,5 | 3 / 4 / 4 | 7 / **10** / 5 | 6 / 9,5 / 7,5 | 1,6 / 1,5 / 2 |

**O piscar:**

- dura 0,167 s;
- quase sempre **move a pálpebra** (1.693 canais) ou **recua o olho** (1.169) uns 0,1 u;
- escala é rara (51 casos).

### 3.6 Nossos aprovados

| medida | Cobblemon | Cocórrego | Esporocó | Pirococó |
|---|---|---|---|---|
| laço do parado | 4 s | 4 s | 4 s | 4 s |
| período da respiração | **2 s** | 4 s | 4 s | 4 s |
| tronco sobe (parado) | 0,2 | 0,25 | 0,2 | 0,25 |
| andar: ciclo | 1–2 s | 1 s | 1 s | 1 s |
| andar: perna x | 18° | 18° | 22° | 20° |
| andar: pé x | 15° | 18° | 22° | 20° |
| andar: perna sobe e avança | **0,5 / 1,0** | 0 | 0 | 0 |
| andar: tronco sobe | **0,4** | 0,2 | 0,15 + raiz 0,33 | 0,15 + raiz 0,33 |
| andar: tronco gira y | 5° | 0 | 3° | 3° |
| cadeias defasadas | sim (ponta 30° **depois**) | sim, mas com o sinal trocado (a ponta vinha **antes**) | idem | idem |
| piscar | quirk aleatório | não | dentro do parado | não |
| olhar para o jogador ou alvo | `q.look('head')` | não | não | não |
| parado na briga, golpe, dor, desmaio, grito | sim | **não** | **não** | **não** |

> **Correção (21/11, ao aplicar):** o script do estudo não reconheceu as cadeias dos nossos (`cauda_0/1/2` são
> irmãs, e os nomes não seguem `nome`, `nome2`). Lendo os arquivos, elas existiam, mas com `sin(t*f + fase)` e fase
> crescente na direção da ponta. Fase positiva **adianta** o movimento, então a ponta se mexia antes do corpo. No
> andar, a raiz da Esporocó e do Pirococó já descia 0,66 (o "sobe e desce" estava ali, não no `corpo`).
>
> **Aplicado nos três aprovados:** respiração em 2 s, atraso corrigido, pé que sobe e pé de apoio plantado pela
> conta exata. Ver `modelos/<id>/oficial/blockbench/animacoes.py` (v2).

**Leitura:**

- **O que já está no padrão:** as amplitudes do parado e o ângulo da perna.
- **O que falta:**
  - a **respiração em 2 s** dentro do laço de 4 s;
  - o **passo que levanta o pé** (posição, não só rotação);
  - o **tronco que sobe mais** ao andar;
  - as **cadeias com atraso**;
  - **as animações da Rinha.** Na Rinha os galetos hoje só ficam no `idle`.

### 3.7 Receita de animação para o Galetocraft (GeckoLib, mesmo formato Bedrock)

**`idle` (laço de 4 s)**

| osso | movimento |
|---|---|
| `corpo` | `rotation.x = sin(t*180)*1`; `position.y = sin(t*180-30)*0.2` (respira 2× por laço) |
| `cabeca` | `rotation.x = sin(t*180-60)*1.5`; `rotation.y = sin(t*90)*1.5` (vem atrás do corpo) |
| `crista1` / `crista2` | `rotation.z = sin(t*180-30*n)*3` |
| `cauda1` / `cauda2` / `cauda3` | `rotation.y = sin(t*90-30*n)*5` (uma vez por laço, em onda) |
| `asa_d` / `asa_e` | `rotation.z = ±sin(t*180-45)*2` |

**Piscar:** na última fatia do laço, de 3,83 a 4,0 s, a pálpebra avança 0,1 u. Melhor ainda: uma animação `blink`
de 0,167 s, disparada pelo Java a cada 3–6 s sorteados.

**`walk` (laço de 1 s)**

| osso | movimento |
|---|---|
| `perna_d` | `rotation.x = sin(t*360)*18`; `position.z = -sin(t*360)*1.0`; `position.y = max(0, cos(t*360))*0.5` |
| `perna_e` | o mesmo com +180° |
| `pe_*` | `rotation.x` oposto, ±15° |
| `corpo` | `position.y = abs(sin(t*360))*0.4` (sobe 2× por ciclo); `rotation.y = sin(t*360)*5`; `rotation.z = sin(t*360)*3` |
| `cabeca` | `rotation.y = -sin(t*360-30)*4`, mais o "bicar" `rotation.x = sin(t*720)*2` |
| cauda e crista | ±5–8°, período de 0,5–1 s, atraso de 30° por elo |

**Rinha (eventos disparados pelo Java com `triggerAnim`)**

| animação | duração | movimento |
|---|---|---|
| `briga` | laço de 2 s | igual ao `idle`, mas com amplitude 1,5–2× maior e corpo para frente (−5° em x) |
| `golpe_fisico` | 3 s | prepara (0–0,6 s), bote (0,6–0,9 s), volta |
| `golpe_especial` | 3 s | cabeça para trás e maxila aberta (18°), partícula no `ponto_bico` |
| `dor` | 1,5 s | tranco para trás e pálpebra de dor |
| `desmaio` | 3 s | tomba e não volta |
| `grito` | 1,5 s | maxila 18°, cabeça +7,5° em x, crista 8° |

---

## 4. Do 2D para o 3D

Comparei a arte oficial com o modelo de 12 espécies: Torchic, Combusken, Blaziken, Talonflame, Braviary, Hawlucha,
Rowlet, Decidueye, Farfetch'd, Pidgeot, Charizard e Pikachu. Imagem (só local, ver o topo): `arte2d_vs_modelo.png`, com a arte, o
modelo em 3/4 e de lado, e a paleta de 6 cores (arte à esquerda, textura à direita).

### 4.1 Cor: da arte "iluminada" para a cor local

Casei cada cor principal da arte com a cor mais próxima da textura (88 pares).

| medida | mediana | p25 – p75 |
|---|---|---|
| luz (textura − arte) | **−0,064** (cerca de −16/255) | −0,125 a +0,036 |
| saturação | **+0,072** | +0,01 a +0,14 |
| matiz | 4° | — |

**O que acontece:**

1. **A arte vem iluminada e a textura não.** Os brilhos quase brancos da arte (o reflexo na cabeça do Rowlet, o
   peito claro do Combusken) não passam para a textura. Viram a cor local daquele material, porque **quem ilumina
   no jogo é o motor**.
2. **O contorno preto some.** Ele ocupa 1,5–7% dos pixels da arte e cerca de 0,7% da textura. A separação vem do
   tom (seção 1.3).
3. **A cor fica um pouco mais escura e mais saturada** que a média da arte, para não "lavar" sob a luz do dia do
   Minecraft. O matiz é mantido.

**Aplicação:** o dono pinta as fichas em estilo 2D, com luz e brilho. Na hora de tirar a paleta da ficha:

- usar o **meio-tom** de cada material, não o brilho;
- deixar a base uns 6% mais escura e 7% mais saturada que a média vista na ficha;
- construir a rampa a partir daí (seção 1.6).

### 4.2 Pose: da pose de ação para a pose neutra

- **Asas:** em quase todas as artes a ave está em pose de ação, com asas abertas, braços erguidos ou bote. No
  modelo, a pose de repouso é **de pé e neutra, com as asas fechadas**.
- **Asa aberta:** é outro conjunto de geometria (`wings_open`), usado só no voo.
- **A pose de ação da arte vira animação** (golpe, grito), **não a pose do modelo.**

**Aplicação:** se a ficha mostra o galeto em ataque, modelar o repouso. O ataque da ficha vira o `golpe_fisico`.

### 4.3 Volume: o que era redondo vira caixa quase cúbica

**Profundidade ÷ largura da maior caixa:**

| peça | faixa | mediana |
|---|---|---|
| cabeça | 0,71 – 1,14 | ≈ 0,95 |
| tronco | 0,82 – 1,11 | ≈ 1,0 |

- A arte mostra a cabeça redonda do Torchic e o peito arredondado do Pidgeot. **O modelo não tenta arredondar.** Uma
  caixa de lados quase iguais lê como "redondo" quando a textura clareia o centro e escurece as bordas de cima para
  baixo (seções 1.1 e 1.2).
- **Profundidade inventada:** a arte de frente ou 3/4 não mostra a profundidade. O padrão é dar ao volume uma
  **profundidade quase igual à largura** e colocar cristas, caudas e penas para trás e para cima como planos.

### 4.4 O que vira plano e o que vira sólido (nas 12 espécies)

| categoria | planos | sólidos | % de planos |
|---|---|---|---|
| crista, pena, topete, chama | 185 | 26 | **88%** |
| asa | 190 | 58 | **77%** |
| cauda | 39 | 16 | **71%** |
| boca e bico | 35 | 27 | 56% |
| olho e pálpebra | 82 | 90 | 48% |
| braço, mão e garra | 48 | 52 | 48% |
| cabeça (placas do rosto) | 18 | 23 | 44% |
| perna e pé | 60 | 156 | 28% (só unhas e garras) |
| tronco | 2 | 36 | **5%** |

**Regra:** **o volume do corpo, da cabeça e das pernas é sólido.** O que, na arte, é contorno recortado (pena,
crista, chama, ponta de cauda, garra) é **plano com recorte em pixel**.

### 4.5 O que fica fiel e o que é simplificado (visto nas pranchas)

**Fica fiel (é o que identifica):**

- as **massas de cor** grandes e a sua posição: a máscara do Talonflame, o peito branco do Braviary, a "calça" de
  chama do Blaziken;
- a **silhueta das peças de identidade**: o topete do Torchic, a crista de 3 pontas do Combusken, a cabeleira do
  Blaziken, a cauda do Talonflame.

**É simplificado:**

- as pequenas penas internas viram padrão de pintura;
- os dedos viram 3 caixas e unhas planas;
- os olhos viram 2×2 ou 2×1 px;
- as curvas do corpo viram caixa.

**É exagerado:**

- as peças de identidade ficam **grandes e salientes** em relação ao corpo, para ler de longe;
- a cabeça do filhote ocupa 0,30–0,40 da altura (primeiro estudo).

### 4.6 Passo a passo do 2D para o 3D (método tirado do Cobblemon)

1. **Ler a ficha em massas:** separar 4–6 massas de cor e 2–4 peças de identidade (topete, crista, cauda, asa).
2. **Pose neutra:** de pé, com as asas fechadas. A pose da ficha vai para a lista de animações.
3. **Volumes:**
   - cabeça e tronco em uma caixa cada, com profundidade ≈ largura;
   - pernas em 2–3 elos finos (1–3 px de espessura).
4. **Peças de identidade como planos recortados**, ligeiramente exageradas, em cadeias de 2–3 elos para animar.
5. **Paleta:** meio-tom de cada material, −6% de luz e +7% de saturação em relação à ficha; rampa de 4–5 tons
   (seção 1.6).
6. **Pintura:**
   - luz fraca (seção 1.1);
   - grão leve;
   - fronteiras em forma de pena ou chama;
   - sem contorno.
7. **Rosto:** caixa da cabeça, placa do rosto e olhos de 2×1 a 2×3 com `inflate` de 0,01–0,04, mais pálpebra e
   maxila.
8. **Esqueleto (seção 2.5):**
   - pescoço, pálpebras, maxila e cadeias;
   - pernas filhas da raiz;
   - pivôs na base de cada elo.
9. **Animação (seção 3.7):** `idle` com respiração em 2 s, `walk` com passo que levanta o pé, piscar, e as
   animações da Rinha.

---

## 5. O que aplicar no Galetocraft (por ordem de ganho e de custo)

| # | o que | ganho | custo | mexe em aprovado? |
|---|---|---|---|---|
| 1 | **Animação:** respiração em 2 s, passo que levanta o pé, cadeias com atraso de 30° | modelo "vivo", o ponto mais elogiado no Cobblemon | baixo: só o `.animation.json` | não mexe em geometria nem textura |
| 2 | **Animações da Rinha:** `briga`, `golpe_fisico`, `golpe_especial`, `dor`, `desmaio` e `piscar` (e o Java que dispara) | a Rinha deixa de ser "parada" | médio | precisa de pálpebra e maxila nos modelos (ossos novos, sem mudar o visual) |
| 3 | **Base menos escura** (0,94 em vez de 0,61–0,74) | barriga legível com a câmera baixa da Rinha | baixo | mexe na textura: só com pedido do dono |
| 4 | **Pintura com grão e passos menores** (seção 1.6) | aspecto "Minecraft" mais próximo do Cobblemon | médio | só nos próximos, com prancha A/B para o dono escolher |
| 5 | **Fichas: tirar a cor do meio-tom** (seção 4.1) | menos rodadas acertando a cor | zero | não |

---

## 6. Limites desta medição

- **Classificação por nome:** os ossos foram separados por nome em inglês ou português. Os nomes fora do padrão
  caíram em "outro" e ficaram fora das tabelas por categoria.
- **Fórmulas:** as fórmulas Molang foram avaliadas com `q.anim_time` e as demais consultas valendo 0. As fórmulas
  com `?:` ou variáveis ficaram de fora (são poucas).
- **Período:** o período é o pico da FFT do canal. Em canais com dois ritmos somados, vale o mais forte.
- **Pintura:** a luz pintada por face usa só cubos sólidos de pelo menos 2 px de lado, com as 6 faces opacas.
- **Paleta:** a comparação com a arte usa k-médias de 8 cores e casamento pelo mais próximo. Pares absurdos (o
  contorno escuro casando com um marrom) puxam os extremos, mas não a mediana.
- **Escopo do 2D → 3D:** 12 espécies servem para ver tendências, não para regra numérica dura.
