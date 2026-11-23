# Estudo 8 — A pintura do Cobblemon pixel a pixel (22/11/2026)

**Pedido do dono:** "um estudo completo sobre os menores detalhes de pintura do cobblemon, estude tudo, a forma como
eles aplicam as diferenciações das cores dos pixels para dar aspecto mais bonito visualmente, como eles aplicam isso
e adaptam do 2d ao 3d".

**Continuação do Estudo 2** (§1 e §4 de `../estudo_2_pintura_ossos_animacao.md`). O Estudo 2 já mediu:
- a luz pintada por face;
- o passo entre tons (≈ 5,5 % de luz, cerca de 14/255);
- o giro de matiz (≈ 4° por passo);
- o grão (≈ 5 %);
- a ausência de contorno.

Aqui desço ao **pixel**:
- quantos tons cada cor usa;
- se a pintura pula degrau;
- o formato e a direção das manchas;
- o pontilhado;
- **onde** cada tom cai na face;
- a fronteira entre duas cores.

Depois comparo cada material da arte 2D oficial com a rampa da textura.

**Amostra:**
- 138 modelos do Cobblemon 1.6.1 (as 26 aves do Estudo 7, os iniciais e 120 sorteados), com 2.146 faces sólidas de
  6×6 px ou mais;
- a arte 2D oficial de 18 espécies, com 36 materiais casados;
- nossos aprovados para comparar: Cocórrego, Esporocó, Cocórak, Pirococó e Cocórion v30.

**Arquivos:**

| tipo | onde |
|---|---|
| faces ampliadas do Cobblemon | `prancha_faces_cobblemon_1.png` e `prancha_faces_cobblemon_2.png`: pixels \| mapa de tons \| pixels isolados |
| as nossas, do mesmo jeito | `prancha_faces_nossos.png` |
| olhos | `prancha_olhos.png` |
| demonstração | `prancha_receita.png`: Charizard \| Cocórion como está \| as mesmas faces pela receita |
| paletas arte × textura | `_rascunho_claude/estudo8/paletas_arte_x_textura.png`, fora do repositório (cores tiradas da arte oficial) |
| scripts | `../scripts/medir_pintura_fina.py`, `medir_posicao_tom.py`, `medir_2d_3d_cor.py`, `prancha_pintura.py`, `prancha_receita_pintura.py` |
| números | `../dados_estudo8/` |

Tudo serve como referência de técnica: nada do Cobblemon entra no Galetocraft.

---

## 1. Quantos tons por cor, e em que passo

| medida (mediana) | Cobblemon | nossos aprovados | Cocórion v30 |
|---|---|---|---|
| cores numa face | **4** | 2–3 | 2 |
| tons de cada material (que cobre ≥ 6 % da face) | **4** (3–5) | 2 | **1** |
| vizinhos de cor igual | 61 % | 83–88 % | 96 % |
| vizinhos que mudam 1 tom / 2 tons / 3+ | **91 % / 5 % / 3 %** | 74–96 % / 4–25 % / 0–2 % | 100 % / 0 / 0 |

**Leitura:**
- **Os 4 tons.** Cada material tem 4 tons próximos, um degrau de ~5 % de luz cada (Estudo 2).
- **A pintura quase nunca pula degrau.** Do mais claro ao mais escuro, ela passa por todos os tons.
- **É isso que deixa o volume "macio".** Os nossos têm 1–2 tons e degraus maiores, e por isso leem "chapado" ou
  "em faixas".

## 2. Onde cai cada tom numa face

Mapa de tons das pranchas: 0 é o tom mais claro do material e 1 o mais escuro. Tom médio por faixa:

| faixa | Cobblemon | nossos |
|---|---|---|
| altura, do topo à base (5 faixas) | **0,42 · 0,49 · 0,56 · 0,64 · 0,71** | 0,44 · 0,44 · 0,45 · 0,48 · **0,63** |
| do meio para a beira da face (5 faixas) | 0,54 · 0,53 · 0,54 · 0,54 · 0,56 | 0,45 · 0,48 · 0,45 · 0,46 · 0,48 |
| quina · beira · miolo | 0,57 · 0,55 · 0,53 | 0,59 · 0,52 · 0,44 |
| **face de lado: terço da frente × terço de trás** | **a frente é ~0,26 mais clara** | nenhuma diferença |
| face de frente ou de costas: esquerda × direita | igual (simétrica) | igual |

**Leitura:**
1. **Degradê vertical em degraus iguais por toda a altura da face**, do topo claro à base escura. Os nossos são
   chapados e escurecem só na última faixa, uma "barra escura embaixo".
2. **Nas faces de lado a luz vem da frente.** O terço da frente fica 1 tom mais claro que o de trás: a luz é
   diagonal, de cima e da frente. Ver o lado do Charizard na `prancha_receita.png`.
3. **Não existe "travesseiro".** O tom claro não fica no centro da face e as beiras quase não escurecem. Só as
   quinas ficam um pouco mais escuras.
4. **As faces de frente e de costas são simétricas.** É a frente do bicho: a luz é igual dos dois lados.

## 3. A textura dentro da face: manchas, traços e pontilhado

Manchas são grupos de pixels vizinhos da mesma cor:

| medida | Cobblemon |
|---|---|
| mancha de 1 px (isolada) · 2 · 3 · 4 · 5–8 · 9+ px | **46 %** · 13 % · 9 % · 6 % · 11 % · 14 % |
| manchas compridas (3+ px): **horizontais × verticais** | **2 : 1** |
| xadrez (bloco 2×2 em ABAB) | **3 %** dos blocos (p90 8 %), em 72 % das faces |

**Leitura:**
- **As áreas grandes são lisas.** As manchas de 9+ px são os campos de cada tom.
- **A passagem de um tom para o outro é desencontrada.**
  - Ela vem em pixels soltos e em **traços horizontais de 2–3 px**, como pinceladas.
  - Nunca é uma linha reta de régua.
  - Isso aparece nos mapas de tons como "1 0 1 1 0 0 1".
- **O xadrez existe, mas pouco.** Fica só na transição, nunca como padrão de área.
- **Os pixels isolados ficam onde a luz muda e nas quinas.** Não ficam espalhados pela face (ver os quadrados
  vermelhos nas pranchas).

## 4. Fronteira entre duas cores, brilho, contorno e olhos

- **Fronteira entre materiais:**
  - **o trecho reto mediano é 1 px**: a divisa é serrilhada a cada pixel (como pena, chama ou pelo);
  - a beira da cor **não escurece** (diferença de luz −0,003);
  - nos nossos, o trecho reto é 1–2,5 px.
- **Contorno:** não existe.
  - A arte 2D tem **5,8 %** dos pixels em traço preto; a textura, nenhum.
  - Uma cor se separa da outra pelo **valor** e pelo **serrilhado**.
- **Brilho pontual:** na maioria das faces, nenhum pixel fica 2+ tons acima do tom comum. O brilho vem do degradê,
  não de pontos brancos.
- **Olhos** (`prancha_olhos.png`):
  - são peças à parte (olho, pupila, pálpebra), de 2–3 px de largura;
  - têm 3–4 cores: branco, íris e pupila escura;
  - a íris tem 2 tons de cima para baixo;
  - a pupila é uma coluna de 1 px.

## 5. Da arte 2D para os tons da textura

São 18 espécies e 36 materiais casados entre a arte e a textura. Ver as paletas lado a lado na prancha local.

| medida (mediana, do tom mais claro para o mais escuro de cada material) | arte 2D | textura |
|---|---|---|
| faixa de luz | 0,31 | **0,23**: a rampa é mais curta, porque o motor do jogo faz o resto |
| giro de matiz | −3° | **−12°**: a sombra gira de verdade (~4° por passo) |
| saturação | **−0,16**: a sombra da arte é acinzentada | **−0,03**: a sombra da textura **mantém a cor** |
| cor-base (textura − arte) | — | **9 % mais escura e 9 % mais saturada** |
| brilho quase branco | raro (≈ 4 %) | raro (≈ 5 %) |
| contorno preto | 5,8 % dos pixels | 0 |

**O que eles fazem com a arte:**
1. Pegam a **cor-base** de cada material (o meio-tom, não o brilho) e a deixam um pouco mais escura e mais saturada.
2. **Constroem uma rampa nova de 4 tons** a partir dela, girando o matiz:
   - amarelo vai para o vermelho;
   - verde vai para o ciano;
   - branco vai para o lilás/azul.
3. **Não copiam a sombra da arte.** A sombra 2D é cinza e dura (cel shading). A da textura é colorida e em degraus.
4. **Não copiam o lugar da sombra da arte.** A luz é sempre a mesma em todo bicho: de cima e da frente
   (seção 2), porque no jogo ele gira e é visto de todos os lados.
5. **Copiam os desenhos de cor:** manchas, listras, máscaras e marcas. Eles viram campos de cor com fronteira
   serrilhada, sem traço.

## 6. A receita, pixel a pixel, para os galetos (proposta)

1. **Rampa:**
   - **4 tons por material** (3–5), com passo de ~5 % de luz;
   - giro de 3–5° por passo (amarelo → vermelho, verde → ciano, branco → lilás);
   - **saturação constante** (sombra colorida, nunca cinza).
2. **Cada face:** **degradê vertical em degraus iguais por toda a altura**, do topo claro à base escura. Nada de face
   chapada com uma barra escura embaixo.
3. **Faces de lado:** também da frente clara para trás escura, cerca de 1 tom. Faces de frente e de costas
   simétricas.
4. **Transições:**
   - passar por todos os tons (sem pular);
   - desencontradas, com **traços horizontais de 2–3 px** e pixels soltos;
   - xadrez só na passagem, pouco (~3 %).
5. **Textura viva:** ~40 % dos vizinhos com tons diferentes; campos grandes lisos e o "movimento" só nas passagens.
6. **Divisa entre cores:**
   - **serrilhada a cada pixel**;
   - sem contorno, sem escurecer a beira;
   - em forma de pena ou chama quando a ficha pede (Estudo 2 §1.5).
7. **Da ficha 2D:**
   - cor-base ~9 % mais escura e ~9 % mais saturada que o meio-tom da ficha;
   - descartar o contorno, os brilhos e a sombra desenhada;
   - manter os desenhos de cor (marcas, faixas, máscara).
8. **Olhos:** 3–4 cores (branco, íris em 2 tons, pupila de 1 px), em peça à parte quando couber.

**A demonstração** está na `prancha_receita.png`.
- São as mesmas duas faces do peito do Cocórion, com os mesmos materiais. Só a pintura muda.
- O branco ganha degraus do topo para baixo, em lilás, desencontrados.
- O verde do lado ganha a frente clara e o fundo escuro.
- **Não apliquei no modelo.** O caminho é um A/B no Cocórion B (com as penas novas): mesma geometria, pintura
  atual × pintura pela receita.

> Os aprovados (Cocórrego 10/10, Esporocó, Cocórak, Pirococó) seguem o estilo gráfico que o dono aprovou e ficam
> travados. A receita vale para o que estiver em produção, depois do A/B.
