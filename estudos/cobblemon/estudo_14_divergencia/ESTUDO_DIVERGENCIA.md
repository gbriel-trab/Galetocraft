# Estudo 14 — Por que os nossos galetos destoam do Cobblemon, e por que traços da ficha se perdem

03/12/2026. Pedido do dono: estudar o que estamos errando nos designs prontos, achar a causa da "divergência geral que
temos visivelmente", desmontar e remontar os personagens se preciso, e ver como o Cobblemon adapta tão bem o 2D.

## 1. O que foi feito

- Os 5 oficiais (Cocórak v80, Cocórion v80, Pirococó v120, Cocórrego v25, Esporocó v12) e **24 modelos do Cobblemon
  1.6.1** (16 aves e 8 bípedes) foram medidos com o MESMO código e desenhados com o MESMO renderizador
  (`ferramentas/render_geo.py`), na pose do `idle`.
- Cada modelo foi **desmontado** em cabeça, tronco, asa/braço, perna e cauda, e cada parte foi posta ao lado da mesma
  parte de um Cobblemon parecido, **na escala do jogo** (o mesmo número de pixels de tela por pixel do Minecraft).
- A ficha de cada galeto foi posta ao lado do modelo nas 4 vistas e auditada traço por traço.
- A arte oficial do Braviary foi posta ao lado do modelo do Cobblemon para ver, traço por traço, o que eles fizeram.

Scripts: `estudos/cobblemon/scripts/estudo14/`. Números: `dados/`. Fichas × modelos: `fidelidade/`. As pranchas com
modelos do Cobblemon ficam só na máquina (licença não comercial); os scripts refazem todas.

## 2. Resposta curta

A divergência tem **7 causas medidas**. As três primeiras respondem pela maior parte do que se vê.

| # | causa | Cobblemon (24 modelos) | nossos | quem mais sofre |
|---|---|---|---|---|
| 1 | **pixel do modelo menor que o pixel do jogo** | 1,21 texel por pixel do jogo (0,62–**1,67**) | Cocórion **2,08**, Pirococó **2,00** | Cocórion, Pirococó |
| 2 | **pixel esticado e tamanho quebrado** | 0 % das peças (tamanho sempre inteiro, UV em caixa, ajuste fino só na posição) | Pirococó 83 %, Cocórion 58 %, Cocórak 41 % das peças com pixel esticado (até 1,67×) | os 3 do método v80 |
| 3 | **pintura em zonas chapadas com degrau duro** | 45 % dos pixels vizinhos mudam de cor, em passos suaves (16 de luz); 8 % da área em face chapada | 11–19 % mudam, em passos duros (23–42 de luz); 15–68 % da área chapada | todos; Cocórak é o mais próximo |
| 4 | **massa feita de muitas caixas** | tronco = 4 caixas (1–9); 12 de 23 cabeças têm 1 caixa de massa, com a identidade em planos | tronco 7–35 caixas; cabeça com até 7 caixas de massa e poucos planos | Pirococó, Cocórion, Cocórak |
| 5 | **silhueta em caixa/degrau, não em plano** | 52 % das peças são planos; asa e cauda de ave são SÓ planos | Pirococó 0 %, Cocórak 20 %, Cocórrego 21 %, Cocórion 27 % | Pirococó, Cocórak |
| 6 | **corpo reto, sem postura** | 97 % das peças inclinadas na pose; ângulos em passos de 2,5° | 60–80 % | Cocórion, Cocórrego |
| 7 | **paleta larga demais** | 23 cores de uso real | Pirococó 62, Cocórak e Cocórion 40 | Pirococó |

A fidelidade à ficha (seção 9) falha pelo mesmo motivo de fundo: **os traços estão lá, mas pequenos demais, em forma
de caixa, ou em pintura chapada** — e a conferência perguntava "o traço existe?" em vez de "o traço tem o tamanho e a
forma da ficha e lê no tamanho do jogo?".

Há também uma causa de **processo** (seção 10): quase todas estas regras já estavam escritas num estudo ou numa skill
antiga, e foram contrariadas pela skill mais nova. Era a confusão que o dono suspeitava.

## 3. Causa 1 — O pixel do modelo é menor que o pixel do jogo

Texel por pixel do jogo = unidades do modelo ÷ (blocos no jogo × 16). No Cobblemon é `1 / baseScale`.

| modelo | altura (u) | blocos no jogo | texel por pixel do jogo |
|---|---|---|---|
| Staraptor | 31 | 1,97 | 1,00 |
| Blaziken | 45 | 2,84 | 1,00 |
| Braviary | 43 | 2,15 | 1,25 |
| Lucario | 47 | 1,91 | 1,54 |
| Quaquaval, Cinderace, Torchic (o teto) | 68 · 61 · 26 | 2,53 · 2,27 · 0,99 | **1,67** |
| **Cocórak** | 69 | 3,75 | 1,14 |
| **Cocórrego** | 65 | 2,77 | 1,45 |
| **Esporocó** | 46 | 1,75 | 1,64 |
| **Pirococó** | 64 | 1,99 | **2,00** |
| **Cocórion** | 65 | 1,96 | **2,08** |

- Mediana do Cobblemon: 1,21 (aves: 1,11). Os bípedes mais detalhados (Lucario, Infernape, Decidueye) usam 1,54; o
  máximo medido é 1,67.
- Cocórion e Pirococó estão **25 % acima do teto** e ~70 % acima da mediana. Na prancha de escala do jogo eles parecem
  "de outro jogo, em resolução maior": o grão do pixel é a metade do grão do Staraptor ao lado.
- Consequência direta: um traço de 1 texel (grega do braço, cicatriz, pupila, dente de serrilha) tem **meio pixel do
  jogo**. Some ou vira ruído.
- A cabeça do Cocórion (com o penacho) tem ~10 pixels do jogo de largura. Uma ave simples do Cobblemon resolve uma
  cabeça desse tamanho com 1 cubo de ~7 texels e o rosto pintado (Combusken); nós usamos 22 peças e 21 texels de
  largura.
- A regra já existia (régua do Cocórrego, 20/11: "acima de 1,8 é proibido"; o Cocórrego v17 foi reprovado com 2,16).
  O método v80 modelou em ~66 u e só depois o tamanho no jogo foi fixado em 2 blocos.

**Regra:** a altura no jogo se decide ANTES de modelar, e dela sai a altura em unidades. Alvo 1,25; até 1,5 para
galeto muito detalhado; **nunca acima de 1,67**. Galeto de 2 blocos = 40 a 48 u (máximo 53).

## 4. Causa 2 — Pixel esticado e tamanho quebrado

| medida | Cobblemon | Cocórak | Cocórion | Pirococó | Cocórrego | Esporocó |
|---|---|---|---|---|---|---|
| peças com tamanho quebrado (5,5 · 3,5 · 2,8…) | **0 %** | 41 % | 58 % | 84 % | 0 % | 0 % |
| peças com pixel esticado | **0 %** | 41 % | 58 % | 83 % | 0 % | 0 % |
| pior esticamento | 1,00 | 1,33× | 1,67× | 1,40× | 1,00 | 1,00 |
| peças com `inflate` | 33 % (5–64 %) | 0 | 0 | 0 | 0 | 0 |
| UV em caixa (Box UV) | 100 % | 0 | 0 | 0 | 0 | 0 |
| sólidos com menos de 1 u | 0 | 0 | 3 | 2 | 0 | 0 |
| ângulos em passo de 2,5° | 95 % | 58 % | 46 % | 13 % | 17 % | 55 % |

- No Cobblemon **todo tamanho é inteiro**. O ajuste fino é de **posição** (que pode ser quebrada) e de giro; o
  tamanho não quebra.
- O `inflate` deles é minúsculo: mediana **0,01**, 91 % até 0,05, máximo 0,3 (772 peças medidas). Serve para uma
  camada não piscar sobre a outra (olho, pálpebra, placa, peça encostada), não para mudar o tamanho de uma massa.
- Nos 3 modelos do método v80, uma face de 5,5 u recebe 5 ou 6 pixels: o pixel dali fica mais largo ou mais estreito
  que o do vizinho. É o "mixel", o erro nº 1 do estilo Minecraft. É uma parte grande do "tem algo estranho que não sei
  dizer".
- O Cocórrego e a Esporocó não têm o problema (0 %). São os dois feitos pela régua do Cocórrego (o Cocórrego levou
  10/10 do dono no jogo).
- A receita antiga (`partes.md`) mandava tamanhos quebrados: bochecha ±9,5, bico 3,5³, sobrancelha 6,5 × 1,5 × 1,7,
  asa 5,5 de espessura.

**Regra:** tamanho inteiro em toda peça; ajuste fino na posição; `inflate` só de 0,01 a 0,05, para camada não piscar;
nada abaixo de 1 u; giro em passo de 2,5°.

## 5. Causa 3 — A pintura

| medida (por face, pesada pela área) | Cobblemon mediana (faixa) | Cocórak | Cocórion | Pirococó | Cocórrego | Esporocó |
|---|---|---|---|---|---|---|
| vizinhos que mudam de cor | **45 %** (22–65) | 16 | 19 | 15 | 11 | 14 |
| tamanho do salto de luz quando muda (0–255) | **16** (8–23) | 42 | 40 | 23 | 32 | 31 |
| comprimento da tira de mesma cor (px) | **2,3** (1,5–5,5) | 7,1 | 4,6 | 5,6 | 13,2 | 5,8 |
| cores por face | **5,1** (3,4–6,3) | 4,6 | 2,9 | 2,7 | 2,6 | 2,4 |
| níveis de luz por face | **4,7** (3,4–6,3) | 4,5 | 2,9 | 2,7 | 2,6 | 2,4 |
| área em face chapada (≤ 2 cores) | **8 %** (0–18) | 15 | 46 | 52 | 61 | 68 |
| pixels soltos (diferentes dos 4 vizinhos) | **8 %** (0,5–18) | 1,5 | 2,3 | 1,2 | 1,2 | 1,8 |
| borda da face − miolo (luz) | −2 (borda um pouco mais escura) | +2 | 0 | +2 | −7 | −5 |
| cores de uso real (> 0,2 % da textura) | **23** (15–50) | 40 | 40 | 62 | 30 | 31 |
| tamanho da textura | 64×64 a 256×256 (128×64 o mais comum) | 256² | 128² | 256² | 256² | 128² |

O que os números dizem:

- No Cobblemon **quase todo pixel tem um vizinho de outro tom**, mas o tom vizinho é sempre **o tom ao lado na rampa**
  (salto de 16). O olho vê uma superfície macia, com matéria, sem ver ruído.
- Nos nossos, a face é uma zona lisa de 5 a 13 pixels e depois um **degrau duro** (salto de 30 a 42). O olho vê
  "recorte de papel" ou "vetor": é o aspecto "liso demais, sem cara de Minecraft".
- O Cocórak é o mais próximo do Cobblemon em cores e níveis por face (4,6 e 4,5) e em área chapada (15 %). É o modelo
  de que o dono mais gosta. Não é coincidência.

**E o "granulado" que o dono reprovou?** Não é a mesma coisa:

| | granulado reprovado (o do Cocórrego v15–v17: "lia lixa") | pintura do Cobblemon |
|---|---|---|
| onde | ruído aleatório por cima de tudo | manchas e traços postos à mão, seguindo a forma |
| contraste | tons distantes (salto alto) | só o tom vizinho da rampa (salto ~16) |
| escala | o Cocórrego tinha então 2,2 a 2,7 texel por pixel do jogo: o grão era menor que o pixel do jogo | 1,0 a 1,25: o grão É o pixel do jogo |
| resultado | "lixa", "chuvisco" | superfície macia |

O que foi proibido com razão foi o **ruído**. A solução adotada (zona lisa + degrau limpo) tirou o ruído e tirou
junto a matéria. O Cobblemon tem matéria sem ruído.

**Regra:** cada face com 4 a 6 tons da MESMA rampa; passagem entre tons em manchas e traços de 1–3 px, sempre para o
tom vizinho; nenhuma zona lisa maior que ~4 px num sentido em face grande; nenhum salto de 2 tons entre vizinhos
dentro do mesmo material; paleta total de 20 a 30 cores. Marca e estampa continuam com borda firme (serrilhada).
Como isto muda uma decisão antiga do dono ("zonas lisas"), a primeira aplicação é um **teste A/B numa parte só**,
mostrado a ele, antes de espalhar.

## 6. Causa 4 — Partes feitas de muitas caixas pequenas (o desmonte)

Peças por parte (sólidos + planos) e quanto do volume da parte está no maior sólido:

| parte | Cocórak | Cocórion | Pirococó | Cocórrego | Esporocó | Braviary | Blaziken | Talonflame | Combusken | Staraptor |
|---|---|---|---|---|---|---|---|---|---|---|
| **cabeça**: sólidos + planos | 14 + 4 | 13 + 9 | **30 + 0** | 12 + 7 | 12 + 14 | 28 + 48 | 9 + 10 | 11 + 2 | 9 + 6 | 12 + 4 |
| cabeça: maior sólido | 46 % | 32 % | 22 % | **79 %** | 40 % | 40 % | 21 %* | **82 %** | **90 %** | **62 %** |
| **tronco**: sólidos + planos | 10 + 1 | **23 + 8** | **35 + 0** | 14 + 1 | 7 + 3 | **4 + 0** | 5 + 8 | **3 + 0** | **1 + 6** | **4 + 0** |
| **asa/braço** | 2 + 3 | 9 + 4 | 8 + 0 | 3 + 3 | 2 + 4 | 14 + 16 | 10 + 6 | **0 + 3** | 2 + 7 | **0 + 3** |
| **perna** | 11 + 0 | 13 + 2 | **22 + 0** | 10 + 0 | 7 + 0 | 10 + 8 | 2 + 8 | 7 + 4 | 7 + 4 | 8 + 4 |
| **cauda** | 5 + 3 | 3 + 2 | **27 + 0** | — | 8 + 18 | 1 + 5 | 3 + 0 | **0 + 4** | 2 + 0 | **0 + 5** |

\* No Blaziken os maiores sólidos da cabeça são as duas lajes da cabeleira.

O que o desmonte mostra:

- **Cabeça.** Nas aves de cabeça simples o Cobblemon usa UM cubo de 6 a 7 u (Talonflame 7×6×7, Combusken e Staraptor
  7×7×7) com o rosto inteiro PINTADO nele: máscara, olho de 1–3 px, base do bico. Em volta, só o que sai da silhueta:
  bico (2 peças), crista em planos. Medido nas 23 cabeças da amostra inteira:

  | cabeça | Cobblemon (23) | Cocórak | Cocórion | Pirococó | Cocórrego | Esporocó |
  |---|---|---|---|---|---|---|
  | caixas de massa (sólidos com ≥ 25 % do volume do maior) | **1** (p75 4; máx. 8) | 2 | 4 | **7** | 1 | 3 |
  | planos na cabeça | 16 (2–48) | 4 | 9 | **0** | 7 | 14 |
  | planos ÷ peças da cabeça | 53 % (15–83) | 22 % | 41 % | **0 %** | 37 % | 54 % |
  | sólidos na cabeça | 12 (4–39) | 14 | 13 | 30 | 12 | 12 |

  13 das 23 cabeças têm uma caixa de massa só. Cabeças com cabeleira, chifre ou focinho (Blaziken 7, Tyranitar 8,
  Delphox, Cinderace e Quaquaval 5) têm mais. **O número de sólidos da cabeça não nos separa do Cobblemon; o que separa
  é onde vai a identidade: lá em planos, aqui em caixas.** O caso grave é o Pirococó (7 caixas de massa, nenhum
  plano). A cabeça do Cocórrego (1 caixa de massa com o rosto pintado) é igual às deles, e é a que o dono mais elogiou.
- **Tronco do Cobblemon = 4 caixas** (mediana; 1 a 9 em 23 dos 24, um com 16), inclinadas pelo osso. O nosso tem 7
  (Esporocó), 10 (Cocórak: pilha + cruz + bojo), 14 (Cocórrego, com o quimono), 23 (Cocórion) e 35 (Pirococó, com
  armadura e garras presas). No 3/4 a pilha lê "encaroçado"; a pintura não consegue correr contínua.
- **Asa e cauda de ave = só planos** (Talonflame e Staraptor: 0 sólidos). A asa do Cocórak é uma laje de 17 × 5,5 × 24;
  a do Pirococó são 8 sólidos.
- **Perna = 1 cubo de coxa + 1 tira + pé chato**, com franja e dedos em plano. A canela do Pirococó tem 11 peças.
- O **número total** de peças não é o problema (Cobblemon 48–246, mediana 87; nossos 66–152). O problema é ONDE elas
  estão: no Cobblemon metade são planos de contorno; nas nossas, são caixas de massa.

**Regra:** massa = o menor número de caixas inteiras (cabeça com 1 caixa de massa e o rosto pintado nela, até 3 se a
ficha tiver cabeleira, elmo ou chifre grosso; tronco 2–3, colosso até 6; coxa 1; canela 1); o que sobra do orçamento
vai para planos de silhueta e para a pintura.

## 7. Causas 5 e 6 — Silhueta em planos e postura

| medida | Cobblemon aves (mediana) | Cocórak | Cocórion | Pirococó | Cocórrego | Esporocó |
|---|---|---|---|---|---|---|
| planos ÷ peças | 52 % | 20 % | 27 % | **0 %** | 21 % | 49 % |
| silhueta de perfil que vem de planos | 36 % | 39 % | 57 % | 0 % | 16 % | 40 % |
| caixa da silhueta preenchida (perfil) | 0,41 | **0,75** | 0,59 | 0,39 | **0,73** | 0,63 |
| sólidos com 1 u de espessura | 55 % | 5 % | 4 % | 4 % | 19 % | 36 % |
| peças inclinadas na pose | 81–97 % | 71 % | 60 % | 80 % | 61 % | 91 % |

- No Cobblemon, **cada ponta que a arte mostra no contorno é um plano** (ou uma lâmina de 1 u): topete, crista,
  primárias da asa, cauda, franja do punho. O corpo por baixo é simples.
- Os nossos enchem a caixa da silhueta (Cocórak 0,75, Cocórrego 0,73 de perfil, contra 0,41): massa compacta, pouca
  ponta. O Cocórrego pode (é um galo de quimono); o Cocórak perde os tufos pontudos da ficha.
- O Pirococó v120 não tem nenhum plano: penas, juba e cauda são caixas. É por isso que a juba lê "aba" e as asas
  leem "laje com franja".
- Postura: no Cobblemon quase nada fica alinhado à grade na pose parada. O tronco inclina, o pescoço compensa, as
  pernas abrem. Os nossos ficam de pé, retos, com as caixas alinhadas.

## 8. O que NÃO é causa (medido e igual)

- Número de peças, sobreposição de volumes (1,15–1,58 contra 1,13–1,55) e emendas por área.
- Saturação e claridade médias da textura (variam tanto lá quanto cá).
- Quantidade de peças giradas uma a uma (13 % lá; 11–41 % cá — a do Pirococó é alta, mas o problema dele é outro).

Ou seja: "tem bloco demais" e "tem cor demais" não explicam a diferença. Explicam: o tamanho do pixel, o pixel
esticado, a pintura, e o lugar onde os blocos são gastos.

## 9. Fidelidade ao 2D

### 9.1 Como o Cobblemon adapta (Braviary: arte oficial × modelo)

| na arte | no modelo |
|---|---|
| topete de ~8 plumas brancas pontudas | cabeça = 1 cubo creme com as camadas pintadas + **um plano por pluma**, espetados em leque (48 planos na cabeça) |
| máscara vermelha em V na testa e triângulo azul sobre o bico | pintados no cubo, na mesma posição, com 2–4 px cada |
| bico amarelo em gancho | 2 peças |
| corpo azul-marinho | **4 caixas** limpas, inclinadas |
| asa vermelha com primárias separadas | 16 planos + 14 peças finas em leque: cada primária é uma tira, a beira fica serrilhada |
| cauda vermelha com faixa amarela e ponta azul | leque de planos com as **três cores na mesma ordem** |
| pés amarelos, garras escuras, "calça" de pena | 1 cubo + dedos + franja em plano |

As regras que saem daí (e do Estudo 12, Snorlax, e das medidas de 2D → 3D dos Estudos 2, 7, 8 e 9):

1. **A proporção da arte é medida e mantida** (cabeça ÷ altura, largura por faixa, comprimento de asa e cauda).
2. **O corpo é simples; a energia vai para a identidade.** 2 a 4 caixas no corpo, e dezenas de planos onde a arte tem
   pontas.
3. **Conta-se cada ponta do contorno** e põe-se um plano por ponta (ou um por fileira quando são muitas).
4. **Cada cor fica no mesmo lugar e na mesma ordem.**
5. **Traço pequeno é AUMENTADO até ter 2 pixels do jogo, ou é cortado.** Nunca fica com 1 pixel. Traço de identidade
   fica igual ou maior que na arte, nunca menor.
6. **O rosto é pintado num cubo só**, com alto contraste local (escuro encostado no claro).
7. **A curva vira inclinação de osso** (poucas caixas giradas em passo de 2,5°), não escada de caixinhas.

### 9.2 Auditoria dos 5 oficiais (ficha × modelo, 4 vistas)

Estados: FIEL · SIMPLIFICADO CERTO (o Cobblemon faria igual) · DEFORMADO (existe, mas tamanho/forma/cor divergem) ·
ERRADO (lê outra coisa) · PERDIDO. Pranchas em `fidelidade/`.

**Cocórion** (#005, ficha galetário v2)

| traço da ficha | estado | o que acontece |
|---|---|---|
| penacho branco em plumas longas e curvas, maior que a cabeça | DEFORMADO | planos finos e ralos; de frente vira um tufo pequeno; falta a massa |
| faixa vermelha atravessando o olho, cicatrizes, olho verde bravo | SIMPLIFICADO, no limite | marcas de 1–2 texels = 0,5–1 pixel do jogo |
| gola de penas brancas em pontas altas | DEFORMADO | 12 peças em degrau; lê placa |
| cicatriz em X no peito (riscos finos) | **ERRADO** | virou um quadriculado vermelho: lê estampa xadrez |
| braço verde com tufos brancos e tatuagem em grega | FIEL de perto | a grega tem 1 texel de traço: meio pixel do jogo |
| penas-lâmina creme com fio verde, 3 por braço | FIEL | planos; o melhor traço do modelo |
| faixa vermelha com pontas longas voando até o joelho | DEFORMADO | a faixa está; cada ponta é 1 peça curta |
| saiote e cauda verdes em foice | FIEL de perfil | — |
| "calça" de penas brancas em tufos | SIMPLIFICADO | blocos em degrau |
| pernas amarelas fortes, pés grandes | DEFORMADO | canela em vareta reta, pés pequenos |
| postura heroica (ombros largos, joelhos dobrados) | DEFORMADO | de pé, reto |
| branco vivo com sombra lilás | DEFORMADO | zonas cinza-lilás chapadas: o branco lê cinza |

**Pirococó** (#001, ficha galetário v3)

| traço da ficha | estado | o que acontece |
|---|---|---|
| elmo prata com placa roxa, chifres dourados e crista de 3 chamas | SIMPLIFICADO, amontoado | 30 peças numa cabeça de 12 pixels do jogo |
| juba roxa longa, em mechas pontudas, caindo nos ombros | **ERRADO** | caixas roxas apontando para os lados: lê aba de chapéu |
| ombreiras prata e roxo em camadas pontudas, gola em V | DEFORMADO | caixas cinza |
| asas-manto carmim com penas longas em camadas até o joelho | DEFORMADO | lajes com borda em degrau; penas viram zonas chapadas |
| garra dourada da asa no peito | FIEL | — |
| peito creme em V | SIMPLIFICADO | faixa estreita |
| cauda tripla: contas roxas + gotas douradas com miolo vermelho | SIMPLIFICADO CERTO na conta | 3 cordões e gotas certas; forma de lanterna em 27 caixas |
| pernas escuras com punho de pena carmim, garras douradas | FIEL | — |

**Cocórak** (#004, ficha galetário v2)

| traço da ficha | estado | o que acontece |
|---|---|---|
| corpo em ovo gigante coberto de tufos pontudos | DEFORMADO | de frente é um trapézio em degraus; quase sem pontas |
| juba e barba creme em tufos longos | SIMPLIFICADO | mancha creme pintada: lê babador |
| marcas roxas (espiral do peito, ganchos dos lados, da cauda e das costas) | FIEL | a espiral da frente é mais fina que a da ficha |
| crista vermelha em chamas | FIEL de perfil | de frente fica pequena |
| rosto (marca roxa, olho amarelo, bico, barbela dupla) | FIEL | — |
| cauda-leque enorme e felpuda, com pontas | SIMPLIFICADO | disco liso, sem as pontas de tufo |
| asas pequenas com pontas | DEFORMADO | laje no lado do corpo |
| pernas curtas e grossas, garras amarelas | FIEL | — |
| dourado vivo | DEFORMADO | lê ocre/pardo nas faces de lado |

**Cocórrego** (#002) — a melhor adaptação dos cinco. Crista, risco vermelho, espiral da bochecha, barbela e barbicha,
quimono, gola, corda com nó e borlas, mãos e pés: FIEL. Estampa de onda da barra e das mangas e o símbolo do peito:
SIMPLIFICADO (viraram uma faixa branca com caracol; na ficha são ondas grandes). Funciona porque: roupa é caixa,
1,45 texel por pixel, tamanhos inteiros e feições GRANDES (sobrancelha de 8 × 3, bico com 1/4 da cabeça).

**Esporocó** (#003) — crina, rosto, peito, asas com as manchas, cauda com os "olhos", flor no cipó e pernas: FIEL.
A crina é SIMPLIFICADA (blocos e tiras; faltam as mechas curvas). Pintura chapada (68 % da área).

### 9.3 Por que os traços se perdem (as 6 causas)

1. **Traço menor que 2 pixels do jogo.** Com 2 texels por pixel, quase todo detalhe fino cai aqui.
2. **Ponta de silhueta feita em caixa ou degrau**, e não em plano por ponta.
3. **Projeção literal da ficha** (`K.proj`): copia o desenho na escala de 1 px por unidade, mas não decide o que
   aumentar. O Cobblemon REDESENHA cada traço para a grade.
4. **Conferência por existência.** O inventário A/B/C marcava "está lá". Faltava medir o tamanho relativo (fração da
   altura na ficha × no modelo) e olhar no tamanho do jogo.
5. **Massas de identidade encolhidas** (penacho, juba, cauda, tufos): no Cobblemon elas ficam iguais ou maiores.
6. **Cor que muda de leitura**: branco e creme viram cinza, dourado vira ocre, porque a sombra é uma zona chapada de
   outro tom em vez de manchas do tom vizinho.

## 10. Por que isso aconteceu (o processo)

Quase tudo acima já tinha sido medido e escrito. As regras se perderam quando uma skill nova passou por cima das
antigas sem levá-las junto:

| regra que já existia | onde estava | o que o método v80 fez |
|---|---|---|
| densidade 1,0–1,5; acima de 1,8 proibido | régua do Cocórrego §1 (20/11) | modelou em 64–66 u e pôs no jogo com 2 blocos (2,0–2,08) |
| cubos de tamanho inteiro | Estudo 1, DNA nº 2 | receita com 3,5 · 5,5 · 6,5 × 1,5 × 1,7 |
| cabeça em 1–3 cubos; tronco em 2 caixas | Estudos 9 e 10 | cabeça em 3 degraus + peças; tronco em pilha, cruz e bojo |
| asa fechada = 0 sólidos + 3 planos | Estudo 10 | "caixa fina de 3 a 5,5 u" e depois "3 elos sólidos" |
| ≥ 40 % de planos | Estudo 5 | "plano de quina vira fio; crista e chifre em sólidos" |
| ~40 % dos vizinhos com tons diferentes | régua do revisor §6 | "zonas lisas, degraus limpos" |
| olho 2×2 em peça, pupila no meio | Estudo 9 | "olho que dobra a quina com uma pupila" |
| pé chato de 2 u, dedos a ±14° | Estudo 10 | tornozelo 7 × 4 × 6, dedos a ±30° |

Três skills (`galeto-perfeito`, `modelo-cobblemon`, `modelar-galo`) e dois revisores diziam coisas diferentes, e a
mais nova ganhava. Por isso elas foram juntadas numa só (`.claude/skills/galeto-3d/`), com cada contradição resolvida
por estes números.

## 11. Situação de cada oficial

Nenhum oficial foi mexido. O que cada um deve, para o dono decidir:

| galeto | deve | o que resolveria |
|---|---|---|
| **Cocórion** | densidade 2,08; 58 % de pixel esticado; cabeça em 22 peças; xadrez no lugar da cicatriz; penacho ralo; pernas em vareta; postura reta | refazer em 44–48 u (ou subir a altura no jogo), no método novo |
| **Pirococó** | densidade 2,00; 83 % de pixel esticado; 0 planos; juba em caixa; asas em laje; 62 cores | refazer em 44–48 u, com juba, penas e cauda em planos |
| **Cocórak** | 41 % de pixel esticado; tronco encaroçado no 3/4; asa em laje; poucos tufos; dourado virando ocre | manter a escala; passar os tamanhos para inteiro; trocar asa e tufos por planos; repintar |
| **Cocórrego** | pintura chapada (61 %); corpo reto | só pintura (sem mexer na forma) e postura no idle |
| **Esporocó** | pintura chapada (68 %); crina sem as mechas curvas | só pintura; planos curvos na crina |

Ordem sugerida: (1) teste A/B da pintura numa parte só, para o dono aprovar o padrão; (2) Cocórion do zero na escala
certa, como prova do método; (3) Pirococó; (4) acabamentos do Cocórak; (5) repintura do Cocórrego e da Esporocó.

## 12. A régua que fica (vai para a skill e para o crítico)

Medida por `.claude/skills/galeto-3d/scripts/medir_estilo.py`. **PASSA** = dentro do alvo. **ATENÇÃO** = fora do alvo,
mas dentro do que o Cobblemon faz (precisa de motivo). **REPROVA** = fora de tudo o que o Cobblemon faz.

| medida | passa | atenção até | Cobblemon: mediana (faixa) |
|---|---|---|---|
| texel por pixel do jogo | ≤ 1,5 | 1,67 | 1,21 (0,62–1,67) |
| peças com tamanho quebrado | 0 % | — | 0 % em todos |
| peças com pixel esticado | 0 % | — | 0 % em todos |
| sólidos com menos de 1 u | 0 | — | 0 em todos |
| `inflate` máximo | ≤ 0,05 | 0,3 | 0,04 (0,01–0,3) |
| planos ÷ peças (galeto de pena) | ≥ 35 % | 24 % | 52 % (24–83) |
| sólidos no tronco (com o que está preso nele) | ≤ 6 | 9 | 4 (1–9; um com 16) |
| caixas de massa na cabeça | 1 a 3 | só avisa | 1 (1–8) |
| planos ÷ peças da cabeça | ≥ 35 % | só avisa | 53 % (15–83) |
| ângulos em passo de 2,5° | ≥ 80 % | só avisa | 95 % (50–100) |
| asa/braço: aberta na geometria ÷ no `idle` (seção 14) | ≥ 1,1 | só avisa | 1,9 (1,0–6,3) |
| vizinhos que mudam de cor | ≥ 30 % | 22 % | 45 % (22–65) |
| salto de luz entre vizinhos | ≤ 22 | 23 | 16 (8–23) |
| tons de luz por face | ≥ 4 | 3,4 | 4,7 (3,4–6,3) |
| área em face chapada | ≤ 20 % | — | 8 % (0–18) |
| cores de uso real | ≤ 35 | 50 | 23 (15–50) |

**A régua foi conferida contra o próprio Cobblemon.** Rodada nos 24 modelos da amostra, ela dá 1 reprovação no
total (o Incineroar, com 16 sólidos no tronco) e de 0 a 5 avisos por modelo (o Snorlax, por exemplo, fica em ATENÇÃO
com 21,9 % de vizinhos mudando de cor: é o mínimo da amostra). Nos nossos: Esporocó 4 reprovações, Cocórrego 6,
Cocórak 6, Cocórion 9, Pirococó 11. O placar inteiro está em `dados/regua.json`;
`estudos/cobblemon/scripts/estudo14/validar_regua.py` refaz a conferência e tem de ser rodado de novo sempre que um
portão mudar.

A primeira versão desta régua tinha um portão "maior sólido da cabeça ≥ 50 % do volume", tirado das 5 aves do
desmonte. Conferido nos 24, ele reprovava 11 modelos do próprio Cobblemon (mediana 48 %). Foi trocado pelas duas
linhas de cabeça acima, que só avisam. "Pixels quase pretos" também saiu da régua: aves pretas (Staraptor, Talonflame)
têm 6 %.

## 13. Limites deste estudo

- As imagens vêm do nosso renderizador (luz do Minecraft por face), não de dentro do jogo. A escala e o grão do pixel
  não dependem disso; o brilho real e a glowmask sim.
- Arte oficial 2D só havia de 4 espécies na máquina (Braviary, Snorlax, Arcanine, Flareon). A tabela de adaptação usa
  o Braviary e os Estudos 2, 7, 8, 9 e 12. Para alargar a comparação 2D × 3D é preciso baixar mais artes, com
  autorização do dono.
- São 24 modelos do Cobblemon, escolhidos por serem aves e bípedes parecidos com galetos. As faixas são desse grupo.
- O desmonte por parte (seção 6) compara 5 aves; os números da régua (seção 12) usam os 24. Onde os dois
  discordavam (a cabeça), vale a amostra inteira.
- A regra de pintura nova contraria uma decisão antiga do dono. Ela está escrita como padrão do método, mas só se
  confirma com o olho dele num teste A/B.

## 14. Adendo — modelo aberto (pedido do dono, 03/12)

O dono, depois de ler o estudo: "seria de bom grado incluir o modelo já aberto durante a modelagem, principalmente os
braços/asas, facilitando a animação mais para frente e não acontecer o mesmo caso do Pirococó, que ficou ridículo
tendo que refazer a asa do zero aberta".

Medido com `estudos/cobblemon/scripts/estudo14/asas_abertas.py` (envergadura das asas ou dos braços ÷ largura do corpo
sem eles):

| | na geometria | no `idle` | como é feito |
|---|---|---|---|
| Staraptor, Talonflame, Swellow, Noctowl, Honchkrow, Unfezant | 3,5–7,4 × | 0,7–1,3 × | UMA asa de 6–12 planos, em 3–4 ossos, que dobra |
| Braviary, Pidgeot, Decidueye, Corviknight | aberta 3,2–5,2 × · fechada 0,7–0,9 × | — | DOIS conjuntos modelados juntos (`wing_open`, `wing_closed`), trocados pelo jogo (aberta em voar e planar) |
| Blaziken, Combusken | 2,6–3,2 × | 1,9–2,0 × | braço em T, abaixado no `idle` |
| **Cocórak** | 2,5 × | 1,3 × | asa-laje em T; leque de primárias mostrado só na briga (acrescentado quando a asa foi aberta) |
| **Cocórion** | 2,9 × | 1,9 × | braço em T |
| **Pirococó** | 4,8 × (nenhum plano) | 1,1 × | a capa FECHADA girada em T; a asa aberta da ficha foi refeita na animação, num plano escondido, só de um lado |
| **Cocórrego** | 1,8 × | 1,8 × | braços modelados já na pose |
| **Esporocó** | 0,9 × | 0,8 × | asas modeladas fechadas |

**Conclusão:** em todos os modelos do Cobblemon medidos, a asa aberta existe inteira desde a modelagem — numa asa só
que dobra, ou em dois conjuntos feitos juntos. Nos nossos, só o Cocórak e o Cocórion têm a parte aberta de verdade (e
no Cocórak o leque de primárias só entrou quando abrir a asa para a briga mostrou que ele faltava: o mesmo problema
do Pirococó, em tamanho menor). A
regra "geometria aberta" já existia, mas era cumprida girando a asa fechada: isso passa em qualquer medida de
envergadura (o Pirococó tem 4,8 ×) e não entrega a asa aberta. Por isso a régua só AVISA quando a geometria e o `idle`
têm a mesma envergadura; quem confere se a asa aberta é a da ficha é o crítico, com a foto do modelo aberto e a prova
de dobra (aberto → parado → "em rinha") desde o esboço.

Virou a lei 5 da skill `galeto-3d` e a seção 7.0 de `references/partes.md`.
