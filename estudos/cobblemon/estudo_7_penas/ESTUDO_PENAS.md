# Estudo 7 — Como o Cobblemon faz as PENAS (22/11/2026)

**Pedido do dono:** "Faça um estudo completo de como as penas são feitas no cobblemon, cada mínimo detalhe delas e
compare com a arte conceitual do mesmo Pokémon em 2d, faça isso para aprender como e onde aplicar as penas no nosso
design geral."

**Amostra:** 26 modelos de ave ou criatura de pena do Cobblemon 1.6.1:
- passarinhos: Pidgey, Pidgeotto, Pidgeot, Farfetch'd, Sirfetch'd, Rufflet, Braviary, Staraptor, Unfezant, Honchkrow,
  Corviknight;
- linha do Torchic: Torchic, Combusken, Blaziken;
- linha do Fletchinder e da Rowlet: Fletchinder, Talonflame, Rowlet, Dartrix, Decidueye;
- outros: Hawlucha, Quaquaval, Altaria;
- lendários: Articuno, Zapdos, Moltres, Ho-Oh.

Foram 1.329 planos de pena medidos um a um. A arte 2D oficial foi comparada em 10 deles.

As mesmas medidas rodaram nos nossos aprovados:
- Cocórrego, Esporocó, Pirococó e Cocórak;
- Cocórion v30, como comparação.

**Arquivos:**

| tipo | onde |
|---|---|
| pranchas | `prancha_construcao.png` (modelo inteiro, sem os planos e de lado, em 16 espécies) |
| | `prancha_texturas_penas.png` (cada plano de pena recortado da textura e ampliado) |
| | `prancha_onde_aplicar.png` (as regras aplicadas na anatomia de um galeto) |
| prancha com a arte 2D oficial | `_rascunho_claude/estudo7/prancha_arte2d_vs_modelo.png`, fora do repositório (que é público; a arte é da Nintendo/Game Freak) |
| scripts | `../scripts/medir_penas.py`, `../scripts/medir_penas_extra.py`, `../scripts/prancha_penas.py` |
| números | `../dados_estudo7/` |
| assets do Cobblemon | tirados do jar `Cobblemon-fabric-1.6.1+1.21.1.jar` (licença CC não comercial: só referência de técnica, nada entra no Galetocraft) |

---

## 1. A regra-mãe: pena que FAZ SILHUETA vira plano; pena que fica DENTRO vira pintura

Ninguém no Cobblemon modela as penas do corpo. O corpo é sempre cubo, e as penas dele são só pintura: zonas de cor,
grão leve e a divisa entre zonas em dentes de 1 px.

Viram geometria apenas as penas que **saem do contorno**: topete, crista, cauda, ponta da asa, tufo do punho, franja
do peito e da coxa.

**Quanto da silhueta vem dos planos.** Medi a silhueta inteira menos a silhueta sem os planos, na vista 3/4:

| grupo | parte da silhueta que vem dos planos |
|---|---|
| mediana das 26 espécies | **20 %** (10–90 %: 8–49 %) |
| bípedes de pena (Blaziken, Combusken, Torchic) | 5–15 % |
| lendários de asa aberta (Zapdos, Ho-Oh) | 48–50 % |
| Decidueye | 59 % |

Sem os planos, quase todos continuam reconhecíveis, porque a massa vem dos cubos. As exceções são as asas abertas, que
são feitas **inteiras** de planos: o Decidueye vira uma barra sem eles.

## 2. Construção: planos ESTREITOS, um por pena, em LEQUE ou em CORRENTE

**Tamanho do plano de pena, por região.** Mediana em unidades e em fração da altura do bicho:

| região | nº de planos | comprimento | largura | largura / altura |
|---|---|---|---|---|
| crista / topete | 170 | 6 u (2–10) | **2 u** | 0,07 |
| gola / peito (franja) | 195 | 4 u (3–11) | **2 u** | 0,06 |
| asa | 499 | 8 u (3–22) | 4 u | 0,13 |
| cauda | 186 | 11 u (5–25) | 5 u | 0,11 |
| braço (tufo / franja) | 22 | 5,5 u | 2 u | 0,03 |

**Um plano é uma pena.** Na crista e na cauda, a beira da ponta tem 1 ponta só (mediana): cada plano é uma pena. Na
asa e na franja do peito, um plano é **uma fileira** de penas, com as pontas recortadas na beira.

**Leque:** vários planos irmãos saindo do mesmo osso pai, girados. Há 115 leques, com mediana de **3 planos**:

| região | abertura mediana do leque |
|---|---|
| crista | 55° |
| cauda | 49° (o Pidgeot faz ±6,5° e ±20,5°) |
| gola / peito | 67° |
| braço | 100° |

**Corrente:** planos em ossos encadeados, cada elo girando mais um pouco, o que dá a curva. Há 339 correntes, com
mediana de **2 elos** e até 4 nas plumas longas. Elas **afinam** para a ponta: a crista do Pidgeot tem 8 → 4 → 4 → 3 u
no meio e 2 → 2 → 1 nas laterais.

**Massa grossa** (cabeleira, juba) vira **cubo** e não plano:
- O Blaziken faz a cabeleira com 3 cubos que afinam (6×10×4 → 6×7×3 → 4×9×2). Nas pontas vão 2 planos de 2 u e atrás
  um plano grande (20 × 8).
- O Braviary faz a juba com **fileiras de tiras empilhadas** (10×3, 9×3, 7×3...), com dentes de 1 px na beira de cima.
  Sem elas, sobra um capacete de cubo, ou seja, a crista nunca fica "solta".

**Proporção planos × cubos:**

| | planos de pena (mediana) | cubos de volume (mediana) | planos por cubo |
|---|---|---|---|
| Cobblemon | 40 | 36 | **≈ 1** |
| nossos aprovados | 12 | 42 | **0,28** |

Além disso, os nossos planos são **2× mais largos**: na crista, 0,13 da altura contra 0,07. Pintamos várias penas
(`lingua`) num plano largo; o Cobblemon põe várias penas estreitas.

## 3. Pintura de um plano de pena (cada mínimo detalhe)

Ver `prancha_texturas_penas.png`.

- **Cheio, com recorte mínimo.**
  - Cobertura: 76 % na crista, 83 % na asa e 75 % na franja.
  - A forma da pena vem de tirar **1 ou 2 px**: os 2 cantos da ponta (ponta arredondada ou em flecha), ou px
    alternados ao longo de uma beira (os **dentes** da franja, como no Torchic, no Braviary e no Blaziken).
  - Nenhuma pena é desenhada com curva suave.
- **Sem contorno escuro.**
  - O contorno mede 2 % na crista, 9 % na gola, 11 % na asa e 20 % na cauda: a borda vem do recorte, não de traço.
  - Isso confirma o que fizemos na v45 do Cocórak (`K.SEM_CONTORNO`).
- **3 a 5 cores, de uma família só**, com **grão de xadrez** entre 2 tons vizinhos.
- **Quase nenhum degradê da raiz para a ponta.**
  - A diferença de luz entre o terço da raiz e o terço da ponta fica entre −0,04 e +0,02.
  - No lugar do degradê, o volume vem de **faixas de cor ao longo da pena**:
    - Pidgeot: amarelo no meio e vermelho na beira;
    - Braviary: base vermelha e pena branca;
    - Torchic: miolo laranja e beira amarela.
- **Asa = fileiras.** Um plano de 11×17 a 14×11 traz várias penas: listras verticais claras e escuras, as divisas mais
  escuras e as pontas recortadas embaixo (Decidueye, Staraptor, Pidgeot).
- **Crista longa = faixa lisa.** Os elos da corrente do Pidgeot são retângulos cheios, com a listra de cor e só a ponta
  do último elo recortada.

## 4. Movimento

No `ground_idle`, só **31 %** dos ossos de pena se mexem (mediana). Cada espécie tem uma pena que se mexe mais que as
outras; a mediana dessa maior amplitude é **6°**, enquanto o tronco balança 2°.

- **Plumas longas e caudas** balançam mais:

  | espécie | balanço |
  |---|---|
  | Pidgeot | 24° |
  | Farfetch'd | 20° |
  | Braviary e Rufflet | 16° |
  | Altaria (as "nuvens") | 80° |

- **Leques e franjas** ficam parados (são pose).
- **Nas correntes animadas**, a ponta vem atrasada (o mesmo atraso de fase do Estudo 2).
- **Lendários** (Moltres, Ho-Oh, Zapdos, Articuno) não mexem nada no arquivo de idle.

## 5. Arte 2D → modelo 3D, espécie por espécie

Ver `_rascunho_claude/estudo7/prancha_arte2d_vs_modelo.png`.

| espécie | na arte 2D | virou no modelo |
|---|---|---|
| Pidgeot | 1 pluma longa amarela e vermelha | corrente de 4 planos horizontais (8→4→4→3) + 2 correntes laterais (2→2→1), em listras |
| | cauda de ~5 penas | leque de 4 planos (4 e 3 u × 15 u, ±6,5° e ±20,5°) + 1 curta |
| | asas abertas | no chão: 3 cubos + 1 plano na ponta |
| | penas do corpo | só pintura com grão |
| Farfetch'd | topete de 3 penas | leque de 3 planos |
| | asas | planos |
| | corpo | pintura |
| Torchic | topete de 3 penas | leque de 3 planos |
| | tufo pontudo do peito | anel de tiras 2–3 × 8 com dentes de 1 px |
| Combusken | crista de 3 pontas | leque de planos |
| | tufo do punho | 2–3 planos |
| | coxa | cubo pintado |
| Blaziken | cabeleira grossa | 3 cubos afinando + 2 planos de ponta + 1 plano atrás |
| | gola creme pontuda | planos 7×3 e 4×3 com dentes, em 2 fileiras a −20° |
| | chamas das pernas | ziguezague **pintado** no cubo + saia de planos no tornozelo |
| Braviary | juba branca espetada | 36 planos: fileiras empilhadas com dentes + penas pontudas 3×5 e 3×8 |
| | cauda listrada | planos com listras |
| Talonflame | crista preta para trás | 2 planos longos |
| | cauda | leque |
| | pontas das asas | planos pretos |
| | manchas do peito | pintura |
| Hawlucha | asas verdes | franja de planos pendurada nos braços |
| | peito branco | pintura |
| Rowlet | asinhas | leque de planos |
| | gravata | pintura |
| | corpo | um cubo |
| Decidueye | asas com padrão de folha | 96 planos (fileiras) |
| | capuz | cubo + franja |
| | corpo | pintura com grão |

O que se repete:

1. **Penas que a arte mostra separadas no contorno** (topete, cauda, ponta de asa) viram **o mesmo número** de planos:
   - topete de 3 → 3;
   - cauda de ~5 → 4–5.
2. **Penas que a arte mostra amontoadas** (asa dobrada, franja, chamas) viram **1 plano por fileira**, ou só pintura.
3. **O que a arte mostra grosso** vira cubo com plano na ponta (Blaziken).
4. **O traço preto da arte some**: a borda vem do recorte.

## 6. Onde e como aplicar nos galetos (proposta)

Ver `prancha_onde_aplicar.png`, montada sobre a nossa anatomia: bípede com braço, coxa de pena e canela à mostra.
Altura de referência: 48–60 u.

| nº | zona | como | medida para 48–60 u |
|---|---|---|---|
| 1 | crista / penacho | massa = cubo rente que afina; pontas = leque de 3 planos estreitos (~55°) ou corrente de 2–4 planos que afinam | plano de 3–4 u de largura, 7–9 u de comprimento |
| 2 | rosto / bochecha | pintura; no máximo 1 plano curto de franja para trás | — |
| 3 | gola (penas do pescoço do galo) | leques de 3 tiras estreitas abrindo ~65°, por cima do cubo, com dentes de 1 px | 3 u de largura × 5–6 u |
| 4 | peito / corpo | SÓ pintura: zonas lisas + grão leve, divisa em dentes de 1 px | — |
| 5 | braço / asa | franja de planos estreitos pendurada sob o antebraço ou 2–3 planos em leque no punho | 2–4 u de largura |
| 6 | coxa | cubo + 1 plano de franja na beira de baixo, ou ziguezague pintado | — |
| 7 | cauda (foice do galo) | leque de 3–5 planos, 1 por pena, ~50°; 2 elos por pena para a curva; a ponta balança atrasada (6–20°) | 5–6 u de largura, 12–15 u de comprimento |
| 8 | canela / pé | sem pena | — |

**Pintura de toda pena:**
- cheia;
- recorte de 1–2 px nos cantos (ponta) ou dentes alternados (franja);
- 3–5 tons da mesma cor, com grão de xadrez;
- sem contorno;
- volume por faixas de cor ao longo da pena (miolo e beira, ou base e ponta), não por degradê.

## 7. O que isso diz dos nossos modelos

**Galetos em geral.**
- Usamos poucos planos e largos, com várias penas pintadas em cada um. O Cobblemon usa mais planos e estreitos, com uma
  pena por plano.
- O ganho seria **leitura de pena**: pontas separadas no contorno, em vez de um recorte pintado.
- O custo é o número de peças. Na mediana do Cobblemon, os planos de pena são tantos quanto os cubos.
- **Para o dono decidir:** contar o orçamento separado, com cubos de volume (~35–40) e planos de pena à parte, ou manter
  um número total.

**Cocórion v30.**
- A crista tem 8 cuboides grossos.
- A receita do Cobblemon para uma arte de mechas soltas com pontas separadas:
  - cubo rente que afina na base (sem crista "pousada": o Braviary sem os planos ainda tem capacete);
  - correntes de planos estreitos nas plumas longas (Pidgeot);
  - leque na testa (Combusken).
- A gola e a cauda da v30 usam planos largos com várias pontas pintadas. A receita seria tiras de 2–3 u em leque de 3,
  e 3–5 penas na cauda.
- **Não apliquei nada.** Isto é aprendizado. Se o dono quiser, a forma certa de testar é uma prancha A/B na próxima
  rodada.
