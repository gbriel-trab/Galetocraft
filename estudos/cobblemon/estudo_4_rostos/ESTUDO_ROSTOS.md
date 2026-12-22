# Estudo 4 — rostos (21/11/2026)

Pedido do dono: "você vai fazer um estudo completo e perfeccionista sobre os rostos na modelagem que estamos
fazendo, tirando o Cocórrego e Esporocó todos ficaram uma merda completa".

## Material

- 17 cabeças renderizadas no Blockbench com a MESMA câmera (`render_rostos.js`): frente, 3/4 e perfil, em `closes/`.
  - nossas: **Cocórrego ✔** e **Esporocó ✔** (aprovados), Pirococó r22 ✘, Cocórak v7 ✘, Cocórion antigo ✘;
  - Cobblemon: Blaziken, Combusken, Braviary, Decidueye, Talonflame, Empoleon, Emboar, Tyranitar, Snorlax,
    Incineroar, Sirfetch'd, Farfetch'd.
- `prancha_rostos_mesma_unidade.png`: todos com 22 unidades de largura (compara a construção).
- `prancha_rostos_tamanho_do_jogo.png`: só a frente, multiplicada pela escala do jogo (o que o jogador vê).

## 1. Números

Contraste dentro do rosto (recorte central do close de frente):

| Modelo | escuro (L < 25 %) | muito claro (L > 80 %) | leitura |
|---|---|---|---|
| Cocórrego ✔ | 24 % | 1 % | cabeça azul, sobrancelha vermelha com linha preta, olho branco |
| Esporocó ✔ | 30 % | 4 % | rosto creme dentro do cabelo vermelho, cílio preto, olho branco + verde |
| Decidueye | 42 % | 0 % | capuz escuro com a máscara laranja em volta do olho |
| Empoleon | 27 % | 0 % | rosto azul-marinho, olho pequeno, coroa dourada |
| Incineroar | 26 % | 0 % | máscara preta com olho amarelo |
| Sirfetch'd | 19 % | 8 % | cabeça branca com faixa preta em V sobre o olho, bico amarelo |
| Talonflame | 16 % | 0 % | faixa preta atravessando o olho na cabeça vermelha |
| Pirococó ✘ | 23 % | 7 % | escuro há, mas espalhado em capacete, chifres, aro, sobrancelha: o rosto some |
| **Cocórak v7 ✘** | **10 %** | **19 %** | areia, creme, branco e amarelo: claro sobre claro, sem âncora |
| Cocórion ✘ | 7 % | 12 % | branco sobre branco |

Tamanho do rosto no jogo (frente da cabeça × escala): Cocórrego 12 × 9 px · Cocórak v7 12 × 9 · Esporocó 6 × 5 ·
Sirfetch'd 6 × 5 · Talonflame 6 × 5 · Combusken 5 × 5. **Tamanho não foi o problema do Cocórak**; contraste e desenho
foram.

## 2. O que os rostos que funcionam têm em comum

1. **MÁSCARA: os olhos ficam dentro de UMA forma escura (ou de cor forte) que junta sobrancelha, pálpebra e marca.**
   De longe, olhos + sobrancelha leem como um desenho só: a faixa preta do Talonflame, o V preto do Sirfetch'd e do
   Emboar, a máscara do Incineroar, o capuz do Decidueye, o V vermelho do Blaziken, a barra vermelha com linha preta
   do Cocórrego, o cílio preto pesado da Esporocó.
2. **BRANCO ENCOSTADO NO ESCURO.** Todo rosto que "estala" tem um quase-branco tocando a máscara: o branco do olho
   (Cocórrego, Esporocó, Talonflame, Emboar) ou a cabeça clara em volta da faixa escura (Sirfetch'd). É o par de
   maior contraste do modelo, e ele fica no rosto.
3. **MOLDURA: a área do rosto contrasta com o que está em volta.** Rosto creme no cabelo vermelho (Esporocó), rosto
   creme no corpo verde (Snorlax), faixa branca no marrom (Farfetch'd), cabeça azul sobre a gola marinho (Cocórrego).
   Sem moldura, o rosto é só "a frente de uma caixa".
4. **O olho é pequeno; a expressão vem da forma da máscara.** Olho de 2–3 px; o V da sobrancelha/faixa descendo para o
   bico faz o "bravo". A pupila fica no MEIO do olho ou para fora — nunca colada no bico (vesgo).
5. **Bico = um bloco de cor saturada, colado na máscara, no centro.** 1/4 a 1/3 da largura do rosto, linha da boca
   escura, gancho visto de lado. Barbela em lóbulos dos lados ou gota, nunca bloco central (lê "língua").
6. **Poucos elementos no rosto: máscara, olhos, bico, (barbela).** O Pirococó tem aro, calota, placa, chifres,
   sobrancelha de prata, faixa preta, bico, barbela: o rosto se perde ("samurai"). O Combusken e o Snorlax provam que
   o mínimo, bem contrastado, basta.
7. **De perfil o olho aparece** (Esporocó dobra o cílio na quina; Blaziken põe a placa do rosto em diagonal).

## 3. Por que cada um nosso falhou

| Modelo | Falha |
|---|---|
| Cocórak v5 | pupila no lado do bico (vesgo); barbela em bloco central ("língua"); cabeça pequena afundada sem pescoço |
| Cocórak v7 | sem máscara: sobrancelha branca e olho âmbar sobre areia clara; sem moldura (cabeça areia na juba areia); a marca vinho da ficha, que É a máscara dele, ficou como risquinho do lado |
| Pirococó r22 | excesso de peças em volta do rosto; o escuro está no capacete, não junto do olho |
| Cocórion | branco sobre branco, sem área escura |

## 4. A RECEITA (checklist antes de mostrar qualquer rosto)

- [ ] **Máscara**: desenhar UMA forma escura (preto ou o tom 4 da cor de marca) que liga sobrancelha + pálpebra +
      canto do olho, em V descendo para o bico. Medir: 15–30 % de pixels escuros no recorte do rosto.
- [ ] **Branco**: um quase-branco encostado na máscara (branco do olho ou brilho/sobrancelha clara).
- [ ] **Moldura**: o rosto em cor diferente do que o rodeia (juba, capuz, cabelo, gola) — 1 tom de diferença não basta.
- [ ] **Olho**: 2–3 px, pupila no meio/fora, pálpebra cobrindo o canto de dentro.
- [ ] **Bico**: bloco saturado, 1/4–1/3 da largura do rosto, colado na máscara; gancho de perfil.
- [ ] **Barbela**: lóbulos/gotas, nunca bloco central sob bico pequeno.
- [ ] **Poucos elementos**: nada de capacete/peças extras encostadas no rosto.
- [ ] **De longe**: render no tamanho do jogo (esta prancha) — tem de ler olhos + V.
- [ ] **De perfil**: o olho aparece na quina.
- [ ] As 5 causas da "cara de bobão" da régua (§3) conferidas.

## 5. Aplicação no Cocórak (pela ficha)

A ficha já traz a máscara: **a marca tribal vinho atravessando o olho**, com a **sobrancelha branca** em cima e o
olho âmbar. Então:
- faixa vinho escura (tom 3–4) em V, de um lado ao outro do rosto, passando pelos dois olhos e subindo para a testa
  (a seta da testa da ficha), com o olho âmbar + brilho quase-branco dentro dela;
- sobrancelha branca em ressalto ENCOSTADA na borda de cima da faixa (branco no escuro = o par de contraste);
- rosto (bochechas e queixo) creme claro, moldurado por penas da juba em ocre mais escuro;
- bico amarelo saturado no vértice do V, barbela vermelha em 2 lóbulos;
- crista vermelha em cima (já está).
