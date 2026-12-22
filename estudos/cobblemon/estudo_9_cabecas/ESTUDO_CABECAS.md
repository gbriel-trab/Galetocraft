# Estudo 9 — Cabeças, olhos e bicos do Cobblemon (23/11/2026)

**Pedido do dono:**
- "um estudo sobre as cabeças dentro do cobblemon, como são feitas todas, formatos, quantidade de blocos, olhos muito
  bonitos, toda a forma de adaptação das cabeças do modelo 2d ao 3d, como eles conseguem deixar o design tão bonito
  dentro do jogo";
- "os bicos, a adaptação do 2d ao 3d, formatos utilizados e tudo relacionado a eles".

**Amostra:**
- 715 modelos do Cobblemon 1.6.1 com osso de cabeça, entre eles **63 aves** (47 com o bico em peça própria);
- a arte 2D oficial de 14 espécies;
- as nossas cinco cabeças: Cocórion v32, Cocórrego, Esporocó, Cocórak e Pirococó.

A medida é da geometria em repouso. "Massa" são os cubos sólidos da cabeça que não são olho, pálpebra, boca, bico,
orelha ou topete/crista.

O Estudo 4 (`../estudo_4_rostos/`) já tem o **porquê** de um rosto ler bem: máscara escura, branco encostado,
moldura, olho pequeno e bico saturado. Este estudo mede **como** a cabeça é construída.

**Arquivos:**

| tipo | onde |
|---|---|
| pranchas (só o osso da cabeça, pose do idle) | `prancha_cabecas_aves.png` (20 aves), `prancha_cabecas_outros.png`, `prancha_cabecas_nossos.png`, `prancha_olhos.png`, `prancha_bicos.png` |
| arte 2D × cabeça | `_rascunho_claude/estudo9/arte_x_cabeca.png`, fora do repositório |
| scripts | `../scripts/medir_cabecas.py`, `resumo_cabecas.py`, `prancha_cabecas.py` |
| números | `../dados_estudo9/` |

---

## 1. A CABEÇA

| medida (mediana; p25–p75) | todos (715) | aves (63) | nossos |
|---|---|---|---|
| **altura da cabeça ÷ altura do bicho** | **0,30** (0,22–0,43) | **0,25** (0,20–0,33) | Cocórion **0,13** · Cocórak 0,18 · Cocórrego 0,22 · Pirococó 0,27 · Esporocó 0,28 |
| largura ÷ altura da cabeça | 1,07 | 1,00 | — |
| fundo ÷ largura | 1,00 | **1,14** (a cabeça de ave é mais funda, puxando para o bico) | — |
| tamanho da massa (u) | 9 × 8 × 10 | 7 × 7 × 8 | Cocórion 9,5 × 7 × 8 |
| **cubos da massa** | **3** (1 cubo: 21 %) | **2** (1 cubo: **48 %**, 2 cubos: 27 %) | 2–10 |
| massa com cubo girado · com `inflate` | 22 % · 60 % | 16 % · 52 % | — |
| peças na cabeça inteira (olhos, pálpebras, boca, topete…) | 27, das quais 12 planos | 28, das quais 10 planos | 17–26 |

**Como a cabeça é feita** (ver `prancha_cabecas_aves.png`):
1. **Uma caixa quase cúbica**, raramente mais que 2–3 cubos. A metade das aves usa **um cubo só** de massa.
   - O "redondo" da arte não vira geometria. Vem de três coisas:
     - a pintura (degradê e máscara, Estudo 8);
     - o topete e as penas que quebram a silhueta (Estudo 7);
     - o `inflate` leve (60 %), que só desencontra faces e não arredonda.
2. **Cabeça grande para o corpo:** 25–30 % da altura.
   - Os nossos rostos aprovados pelo rosto ficam nessa faixa: **Esporocó 0,28** e **Cocórrego 0,22**.
   - O Cocórion tem 0,13, porque a ficha pede cabeça pequena e a crista faz o volume.
3. **De ave, a caixa é mais funda que larga** (1,14) e vai afinando para o bico.
   - O **topete** (65 % das aves) é leque de planos (Estudo 7).
4. **Quase tudo do rosto é peça à parte, presa ao osso da cabeça:**
   - olho em 98 % (cerca de 6 peças);
   - pálpebras em 82 % (aves 94 %);
   - boca ou mandíbula em 85 % (aves 97 %);
   - sobrancelha em peça em só 13 % (o Sirfetch'd tem a régua preta).

## 2. OS OLHOS

| medida (mediana) | todos | aves |
|---|---|---|
| olho em peça própria | 98 % | 97 % |
| virado para | frente 49 % · **lado 43 %** · cima 8 % | **lado 56 %** · frente 33 % |
| tamanhos mais comuns (larg × alt × fundo) | **2×2×0, 2×3×0, 2×2×1, 2×3×1**, 1×2×2, 3×3×0 | 1×2×1, 2×1×2, 2×3×3, 1×3×2 |
| **altura do olho ÷ altura da cabeça** | **0,29** (0,19–0,40) | 0,36 |
| largura do olho ÷ largura da cabeça (olho de frente) | 0,23 | 0,26 |
| altura do centro do olho na cabeça | **0,50 (meio)** (0,42–0,60) | 0,50 |
| distância entre os olhos ÷ largura da cabeça | **0,63** (0,50–0,80) | 0,68 |
| quanto o olho salta da face | **0 (rente)** | 0 |
| pixels da face do olho | **2×2**, 2×3, 3×2, 3×3 | 2×2, 2×3 |
| cores no olho | **3** (2–4) | 2–3 |
| branco no olho | 27 % (mediana) | 50 % |

**Como o olho é feito** (ver `prancha_olhos.png`):
1. **Peça pequena e rente.** O olho é um cubo ou plano de **2×2 a 2×3 pixels**, rente à face (salta 0). Fica no
   **meio da altura** da cabeça, com os dois olhos a ~2/3 da largura um do outro. Nas aves, quase sempre **de lado**.
2. **Pupila escura de 1 coluna.** Embaixo da pupila vem **1 pixel de cor refletida** (azul ou roxo): Torchic,
   Blaziken, Combusken. Às vezes há 1 pixel de branco no alto (o "brilho" do Torchic). Só ~4 % dos olhos têm esse
   brilho isolado: o branco do olho, quando existe, é a **esclera ao lado da pupila**, não um reflexo.
3. **3 cores no máximo:** escuro, reflexo e branco (ou íris). Nada de anel, cílio ou contorno.
4. **A expressão está nas PÁLPEBRAS, não no olho.** As pálpebras são peças da **cor da pele/pena** que cobrem o olho,
   uma por expressão. A animação liga uma ou outra.

   | pálpebra | modelos que têm |
   |---|---|
   | piscar (`eyelid`) | quase todos |
   | feliz (`happy`) | 388 |
   | susto (`recoil`) | 258 |
   | dor (`hurt`) | 156 |
   | triste (`sad`) | 116 |
   | bravo (`angry`) | 112 |
   | entediado (`unamused`) | 88 |

   - Mediana: 2 por modelo; 4 nas aves.
   - O "olhar" muda sem mexer no olho: a pálpebra corta a parte de cima ou de baixo, em ângulo.
5. **A máscara faz o resto:** a faixa preta do Talonflame, o V vermelho do Blaziken, a máscara do Rufflet e do
   Braviary, as sobrancelhas pretas do Sirfetch'd. São **pintura grande e chapada** em volta do olho pequeno (Estudo 4).

## 3. OS BICOS (aves com bico em peça: 47)

| medida (mediana; p25–p75) | Cobblemon | Cocórion v32 | Cocórak | Cocórrego | Esporocó |
|---|---|---|---|---|---|
| peças | **2** (2–4,5) | 2 | 2 | 2 | 2 |
| cubos | 1 (38 %), 2 (28 %), 3 (17 %) | 2 | — | — | — |
| **mandíbula de baixo à parte** | **98 %** | não | sim | sim | sim |
| cubo girado (gancho ou ângulo) | 34 % | sim | sim | sim | sim |
| tem plano (lâmina, ponta) | 55 % | não | — | — | — |
| **comprimento ÷ fundo da cabeça** | **0,39** (0,27–0,60) | 0,38 | 0,15 | 0,32 | 0,21 |
| **largura ÷ largura da cabeça** | **0,43** (0,38–0,56) | 0,32 | 0,31 | 0,20 | 0,12 |
| altura ÷ altura da cabeça | 0,42 (0,30–0,57) | 0,60 | 0,43 | 0,36 | 0,25 |
| **centro do bico na altura da cabeça** | **0,34 (terço de baixo)** | 0,27 | 0,33 | 0,45 | 0,49 |
| largura na base → na ponta | **3 u → 2 u** | 3 → 2 | — | — | — |
| cores no bico | 5–6 | — | — | — | — |

**Luz pintada no bico** (luz da face ÷ média do bico):

| cima | frente | lados | trás | **baixo** |
|---|---|---|---|---|
| 1,12 | 1,09 | 1,04 | 1,04 | **0,70** |

**Como o bico é feito** (ver `prancha_bicos.png`):
1. **Duas peças:**
   - o **bico de cima**, um cubo ou cubo + ponta girada para baixo;
   - a **mandíbula de baixo**, uma peça fina, quase sempre num **osso próprio** para abrir no grito e no golpe.
2. **Largo e baixo.** Ocupa **~0,43 da largura** e ~0,4 da altura da cabeça e fica no **terço de baixo** do rosto.
   Sai **~0,4 do fundo da cabeça** para a frente. Afina de **3 u na base para 2 u na ponta**.
3. **Gancho** (34 %): o último cubo girado para baixo (Braviary, Rufflet, Blaziken). Bico reto de pato ou galinha
   (Farfetch'd, Pidgeot, Torchic) não tem.
4. **Pintura:**
   - cima e frente claros;
   - **embaixo 30 % mais escuro**: a sombra da boca e o motor já escurecem a face de baixo;
   - **a linha mais escura da face de lado fica na última fileira**, a "linha da boca";
   - 5–6 tons da cor do bico, a mesma rampa do Estudo 8.
5. **Cor saturada e diferente de tudo no rosto:** amarelo, laranja ou preto. O bico é o centro do desenho do rosto
   (Estudo 4).

## 4. Da arte 2D para a cabeça 3D

Ver `_rascunho_claude/estudo9/arte_x_cabeca.png`, com a arte | cabeça de frente | 3/4.

| na arte 2D | na cabeça 3D |
|---|---|
| cabeça redonda e macia | caixa de 1–3 cubos quase cúbica (de ave, mais funda), cabeça de 25–30 % da altura |
| olhos grandes, com íris, reflexos e cílios | olho de 2×2 a 2×3 px, rente, 3 cores; a expressão passa para pálpebras em peça |
| máscara, marca e sobrancelha desenhadas | pintura chapada e grande em volta do olho (máscara), com divisa serrilhada (Estudo 8) |
| topete e penas da cabeça | leque ou corrente de planos estreitos (Estudo 7) |
| bico curvo e afinado | 2 cubos que afinam (3 → 2 u) + mandíbula em osso próprio + gancho girado quando a arte tem |
| contorno, brilho e sombra desenhados | some tudo: a luz vem do motor e da rampa pintada |
| **proporção do rosto** | mantida "de leitura": o olho fica no meio da altura, o bico no terço de baixo e a máscara liga os dois |

Exemplos do que acontece com as aves da amostra:

| espécie | o que vira na cabeça 3D |
|---|---|
| Torchic | olhão vira 2×2 preto + reflexo |
| Farfetch'd e Sirfetch'd | o V das sobrancelhas vira uma régua preta (peça ou pintura) |
| Talonflame | a faixa preta vira pintura atravessando o olho |
| Braviary | a juba vira leque de planos e a máscara vira pintura vermelha e azul |

## 5. Regras para as cabeças e bicos dos galetos (proposta)

**Cabeça:**
1. **Tamanho:** 22–30 % da altura do galeto. Abaixo de 0,2 o rosto some no jogo, a menos que a crista "carregue" a
   cabeça, como no Cocórion, que a ficha pediu assim.
2. **Massa:** 1–2 cubos, quase cúbicos, mais fundos que largos (×1,1), e nada de "arredondar" com cubos.

**Olho:**
3. Peça de **2×2 ou 2×3 px**, rente, no **meio da altura**, olhos a ~2/3 da largura um do outro. De lado, para
   bico de ave.
4. Pintura: **pupila escura + 1 px de reflexo** (azul, roxo ou da cor da íris) **+ branco ao lado**. No máximo 3 cores.
5. **Pálpebras em peça da cor da pena** (piscar + bravo + feliz + dor), em vez de pintar a expressão no olho.
6. A **máscara** (faixa, V, sobrancelha) é pintura grande que liga os olhos ao bico.

**Bico:**
7. **2 peças:** o de cima afinando (3 → 2 u) + a **mandíbula em osso próprio** (para o grito e o golpe da Rinha).
8. **~0,43 da largura** da cabeça, **no terço de baixo**, saindo **~0,4 do fundo** da cabeça. Gancho girado só se a
   ficha tiver.
9. Pintura: cima e frente claros, **embaixo ~30 % mais escuro**, **linha da boca escura na última fileira do lado**,
   5–6 tons, cor saturada que não existe em outro lugar do rosto.

**Barbela** (só nossa): lóbulos dos lados do bico, nunca bloco central (Estudo 4).

> Os aprovados ficam travados. Isto vale para os próximos galetos e para o que estiver em produção, de preferência
> com A/B.
