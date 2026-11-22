# Estudo 6 — Partes separadas e modelo aberto (22/11/2026)

**Pedido do dono:** "volta a estudar a modelagem cobblemon, não se esqueça nunca mais de fazer os galetos em blocos
separados, cabeça, tronco, asas / braços, pernas, coxa em alguns modelos. Você tinha essa regra e só decidiu começar a
ignorar, outra coisa fazer o modelo aberto com os braços abertos".

**O erro que motivou o estudo:** nas v17–v19 do Cocórak eu fiz três coisas erradas:
- montei tronco, braços e pernas num script só;
- modelei os braços **já na pose final**, pendurados e dobrados na geometria;
- corrigi o modelo inteiro de uma vez.

As três quebram regras que já existiam (19/11: "faça todas as partes do corpo separadamente e só no final [...]
unifique elas, e no modelo com braços abertos").

Prancha: [`prancha_partes_e_pose.png`](prancha_partes_e_pose.png). Ela mostra Blaziken, Machamp, Infernape,
Quaquaval e Emboar em três colunas: a geometria como é modelada, as partes afastadas e a pose do jogo. Números em
`../dados_estudo6/partes.json`. Scripts: `../scripts/medir_partes.py` e `../scripts/prancha_partes.py` (44 modelos
do Acervo).

---

## 1. O Cobblemon modela ABERTO e posa pela animação

Ângulo do braço, do ombro até a ponta da mão, visto de frente. 0° é pendurado e 90° é na horizontal (em T).

| | geometria (o arquivo) | no jogo (1º quadro do idle) |
|---|---|---|
| mediana de 15 bípedes com braço | **85°** (74–94°) | **30°** (14–74°) |
| Blaziken | 84° | 16° |
| Machamp | 83° | 23° |
| Infernape | 87° | 19° |
| Quaquaval | 88° | 21° |
| Emboar | 86° | 33° |

Em todos os bípedes os braços estão **em T na geometria**. Quem baixa, dobra e cruza os braços é a animação `idle`.
As aves fazem o mesmo com as asas: abertas no arquivo (Talonflame 83°, Staraptor 85°) e fechadas no idle (5°). As
pernas ficam retas na geometria.

**Por quê:**
- cada parte fica inteira à mostra para modelar, pintar e corrigir, sem uma parte esconder a outra;
- os pivôs ficam limpos, na junta, e a animação gira cada parte sem atravessar o corpo;
- a mesma geometria serve para idle, andar, golpe, dor e desmaio.

## 2. O corpo é feito de PARTES SEPARADAS

Cada parte é um bloco próprio, num **osso próprio com o pivô na junta**. Na prancha, com as partes afastadas, dá
para ver: nada é fundido.

| parte | presença (15 bípedes) | caixas (mediana) | caixa principal (largura × altura × fundo ÷ altura total) |
|---|---|---|---|
| cabeça | 15/15 | 6 (crânio + rosto + detalhes) | 0,22 × 0,17 × 0,20 |
| pescoço | 10/15 | 1–2 | — |
| tronco | 15/15 | **3** (2–4 caixas empilhadas) | 0,31 × 0,23 × 0,26 |
| braço | 13/15 | 1 | comprimento 0,17, grossura 0,06–0,09 |
| antebraço | 13/15 | 1 | comprimento 0,15, grossura 0,07–0,11 |
| mão | 12/15 | 4 (palma + dedos) | 0,08 × 0,07 × 0,09 |
| **coxa** | **15/15** | 1 | 0,13 × 0,17 × 0,13 |
| canela | 10/15 | 1 | 0,09 × 0,15 × 0,11 |
| pé | 13/15 | 2 | 0,13 × 0,05 × 0,15 |

A hierarquia é sempre a mesma:

```
raiz ▸ corpo ▸ tronco ▸ (pescoço) ▸ cabeça ▸ rosto
               │        └ braço_d ▸ antebraço_d ▸ mão_d ▸ dedos     (e _e)
               └ cauda ▸ cauda2 ▸ …
     ▸ coxa_d ▸ canela_d ▸ pé_d ▸ dedos                             (e _e)
```

**A coxa é sempre uma peça.** Em quem tem perna grossa (Emboar, Machamp, Tyranitar), ela é um bloco separado do
tronco, encostado nele, e nunca uma "saia" do corpo. O braço também nunca é fundido no ombro do tronco: ele nasce
num pivô no ombro e sai do tronco como peça própria.

## 3. A regra para os galetos (obrigatória)

1. **Partes separadas, cada uma no seu osso:** cabeça · (pescoço) · tronco · asa ou braço (braço ▸ antebraço ▸ mão)
   · coxa (quando a espécie tem coxa marcada) · canela · pé · cauda. O pivô vai na junta.
2. **Uma parte por projeto do Blockbench.** Cada uma é estudada contra a ficha em close, aprovada, e só no fim tudo é
   unido num projeto com uma textura só. Correção sempre NA PARTE, nunca no modelo inteiro.
3. **Modelo aberto:**
   - braços ou asas abertos na horizontal na geometria (~85°);
   - pernas retas e cabeça reta;
   - a postura da ficha (braços em guarda, asas fechadas, cabeça virada) vai para a animação `idle`;
   - nunca posar braço, antebraço ou mão na geometria.
4. **Proporções de partida** pela tabela do §2, ajustadas pela ficha da espécie, que manda. Altura pela escala do
   Cobblemon.
5. **Antes de mostrar:** prancha com a geometria aberta, as partes afastadas e a pose do idle (como a deste estudo),
   ao lado da ficha. Depois, as checagens do Estudo 5 (leitura como ave e contorno em 12 faixas).
6. **TUDO no Blockbench** (dono, 22/11: "faça literalmente tudo no blockbench, TUDO"):
   - modelar, pintar e animar;
   - as vistas para o dono, pelas câmeras do Blockbench;
   - o lado a lado com a ficha, como imagem de referência na cena;
   - as medidas, por código rodando nele;
   - a exportação para o mod.

   Os scripts Python deste estudo servem só para medir os arquivos do Cobblemon, não para fazer galetos.

## 4. Como isso teria evitado os erros do Cocórak

- **Braço "toco" e braço que batia na coxa (v16–v18):** com o braço aberto em T, braço, antebraço e mão seriam
  medidos contra a ficha um por um. A dobra iria para o idle, sem cruzar nada.
- **Coxa que virava "saia" (v18):** a coxa seria uma peça própria, estudada sozinha contra a ficha.
- **Juba e ombro em blocos estranhos (v16 d):** a gola seria uma parte própria, aprovada antes de unir.
