# A RÉGUA — método do Cocórrego v25

**Aprovado pelo dono em 2026-11-20**, depois de ver o modelo dentro do Minecraft:

> "Está completamente aprovado, meus parabéns claude!!! Guarde tudo que você usou para produzir essa obra prima,
> esse design ficou 10/10 e conseguiu deixar o Pirococó no chinelo de tão bom que ficou, fidelidade visual,
> proporção, tamanho, fidelidade ao modelo cobblemon ficou tudo perfeito uma verdadeira adaptação a esse
> modelo!!! A partir de agora a régua será essa"

Todo galeto novo ou refeito é medido contra o Cocórrego v25 nos 4 pontos que o dono citou:
**fidelidade visual à ficha, proporção, tamanho no jogo e fidelidade ao modelo Cobblemon.**

O modelo de referência e tudo o que foi usado estão em `modelos/cocorrego/oficial/` (ver o `LEIA-ME.md` de lá).

**Segunda aprovada por esta régua: Esporocó (v11 aprovada e v12 oficializada em 20/11/2026)**, em `modelos/esporoco/oficial/`. Ela é o exemplo
de ave ESBELTA, com crina de planos e com atitude no rosto e na pose. O que ela acrescentou está no §9.

> **★ Desde 20/11/2026 o trabalho segue o MODO ECONÔMICO (§10), pedido do dono.** A régua de qualidade não muda;
> muda o caminho: esboço aprovado pelo dono, revisor só 2 vezes, imagens pequenas, teto de 5 rodadas. Onde o §10 e
> os §§2, 6 e 8 discordarem, vale o §10.

| Item | Cocórrego v25 (a régua) | Pirococó r57 (padrão anterior) |
|---|---|---|
| Altura do modelo | 64 unidades | 57,5 unidades |
| Tamanho no jogo | 2,75 blocos | 2 blocos |
| Densidade (pixel de textura por pixel do Minecraft) | **1,45** | 1,76 |
| Cubos | **64**, 12 deles planos | 155, 30 deles planos |
| Ossos | 27 | — |
| Cores | **36** (8 rampas de 5 tons) | 59 |
| Textura | 256×256, 1 pixel por unidade | 128×128 |
| Granulado | **nenhum** | meio tom em tudo |

## 0. O que continua do padrão r57 e o que este substitui

**Continua valendo** ([PADRAO_PIROCOCO_R57.md](PADRAO_PIROCOCO_R57.md)):
- construir dentro do Blockbench escondido, pelo MCP, com um script por parte;
- uma parte de cada vez, conferida em close, e só depois unir;
- revisor por notas a cada rodada, com a TABELA mostrada ao dono;
- lado a lado com o Cobblemon e teste no jogo (só com autorização);
- parte aprovada fica travada.

**Este padrão substitui:**
- **Escala.** Não é mais "a mesma densidade do Pirococó". A altura em unidades sai da conta do §1.
- **Quantidade de peças.** A meta é a casa dos 60–90 cubos, não 150.
- **Textura.** Sem granulado. Volume por faixas de tom, pontilhado só na transição (§4).
- **Meta de nota.** "≥ 9 do revisor antes de mostrar" acabou. O revisor deu 8,5 e 8 para o modelo que o dono deu
  10/10, e tinha dado 9 para o que o dono achou "horrível". Nota serve para achar defeito (§6).

---

## 1. Passo zero: a escala, antes de qualquer peça

Foi o erro de base das versões reprovadas (v3–v17): 95 unidades para 2,75 blocos. Com resolução demais, cada
feição vira um risco, as caixas ficam enormes e vazias e a textura vira "papel de parede". Nenhum remendo de
pintura consertou isso em 15 rodadas.

**A conta:**

```
altura em unidades = blocos no jogo × 16 × densidade
```

| Tipo de corpo | Densidade | Exemplos medidos |
|---|---|---|
| Gordo, de roupa, corpulento | 1,0 a 1,5 | Hariyama 0,77 · Emboar 0,87 · Snorlax 1,00 · Empoleon 1,25 · **Cocórrego 1,45** |
| Ave fina, cheia de peças | até 1,76 | Pirococó 1,76 |
| Acima de 1,8 | **proibido** | Cocórrego v17 tinha 2,16 |

**Como fazer:**
1. Ler o tamanho da espécie em `ferramentas/dimensoes.py` (ou pedir ao dono).
2. Escolher 3 modelos do Cobblemon de corpo parecido e medir com
   `estudos/cobblemon/scripts/medir_comparaveis.py`. Os modelos saem do Cobblemon instalado
   (`.minecraft/versions/Cobblemon Official Modpack [Fabric] .../mods/Cobblemon-fabric-1.6.1+1.21.1.jar`) e ficam
   em `Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos/`.
3. Fixar a altura em unidades e escrever no topo do `parte_tronco.js`.
4. Na PRIMEIRA rodada, montar a prancha "tamanho no jogo" (`prancha_escala_no_jogo.py`): o galeto ao lado dos 3
   do Cobblemon e do Cocórrego, cada um no tamanho que tem no jogo. Se o pixel do galeto parecer mais miúdo que o
   dos vizinhos, a escala está errada: voltar ao item 3 antes de detalhar qualquer coisa.
5. No mod, a escala do desenho é `pixels no jogo / unidades do modelo` (Cocórrego: 44/64), em
   `GaletocraftClient.java`.

---

## 2. Ferramentas e pasta de trabalho

Pasta da espécie: `modelos/<id>/v6/` (copiar `lib.js`, `sessao.js` e `animacoes.py` de
`modelos/cocorrego/oficial/blockbench/` e ajustar `PC_ID`, `PC_BASE` e `PC_SAIDA` no `sessao.js`).

```
v6/blockbench/   lib.js  sessao.js  animacoes.py  parte_estampas.js  parte_<parte>.js ...
v6/saida/        <id>.geo.json  <id>.png  <id>_glowmask.png  <id>.animation.json
v6/revisao/      NOTAS.md  vNN_x_ficha.png  vNN_escala_no_jogo.png  closes
v6/<id>_vNN.bbmodel
```

**`lib.js`** (`window.PC`):
- `G(nome, pai, pivô, rot)` cria um osso; `C(osso, de, tamanho, pintor, {nome, rot, pivo})` cria um cubo ou plano.
- Coordenadas do arquivo Bedrock, **no mundo** (sem "subir o corpo" depois): x negativo = lado `_d`, frente = −z.
- `X(s, a, b)` devolve origem e largura de |x| = a…b no lado s (−1 = d, +1 = e).
- `tom(rampa, i)`: tom i (0 claro … 4 escuro) de uma rampa de 5 tons.
- `sv(rampa, valor, i, j)`: tom com valor fracionário, pontilhando só na transição (§4).
- `frente(face, i, w)`: 1 na borda da frente … 0 na de trás, nas faces laterais (coluna a partir da frente: `Math.floor((1 - frente(f, i, w)) * w)`).
- Cada cubo guarda o seu **pintor** `(face, i, j, w, h) → cor | null`. `null` fica transparente (é assim que se
  recorta um plano). Face com `texture = null` não é pintada.

**`sessao.js`**: `RECARREGAR(partes)`, `EXPORTAR()`, `MEDIR_TUDO()`, `PERFIL()`, `BAIXO()`, `CRUZAM()`.

**Cada parte** é um arquivo `parte_<nome>.js` que define `window.PARTE_<nome>`. As estampas (mapas de caracteres
usados por várias partes) ficam em `parte_estampas.js`, carregado primeiro.

### Rodada padrão

1. `create_project` (`format: "bedrock"`, textura 256×256).
2. `eval_code`: carregar o `sessao.js`, `RECARREGAR(PARTES)`, `Project.geometry_name = '<id>'`.
3. `generate_texture_template` (`pixel_density: 16`, `padding: false`, `power_of_two: true`).
4. `eval_code`: `await EXPORTAR()` (pinta e grava textura e glowmask) e `MEDIR_TUDO()` (pés no chão nas animações).
5. Renders (câmeras abaixo), prancha, revisor.
6. `project_file save` do `.bbmodel` da rodada. Antes de mexer num script, guardar `parte_x_vNN.js.bak`.
7. Para exportar o geo: **apagar o `.geo.json` antigo** e então `project_file export bedrock_geo`.

### Câmeras (ortográficas, resolução 512; alvo na altura do meio do corpo)

| Vista | position | target |
|---|---|---|
| Frente | [0, 28, −44] | [0, 28, 0] |
| Lado | [−44, 24, −4] | [0, 24, −4] |
| Costas | [0, 28, 89] | [0, 28, 0] |
| Corpo 3/4 de frente | [−62, 58, −56] | [0, 28, 0] |
| Corpo 3/4 de costas | [50, 58, 66] | [0, 28, 0] |
| Rosto de frente | [0, 47, −40] | [0, 47, 0] |
| Rosto de lado | [−40, 47, −4] | [0, 47, −4] |
| Rosto 3/4 | [−30, 58, −28] | [0, 47, 0] |
| Crista 3/4 | [−34, 66, −34] | [0, 50, 0] |
| Manga 3/4 | [−60, 30, −40] | [−20, 24, 0] |
| Manga de frente | [−20, 26, −50] | [−20, 26, 0] |
| Crista de frente | [0, 50, −50] | [0, 50, 0] |
| Pés | [−20, 24, −38] | [0, 9, 0] |

No `capture_screenshot`, o zoom ortográfico depende da DISTÂNCIA da câmera, não do parâmetro `zoom`. Para a
prancha de escala, renderizar com o dobro da distância e ampliar ×2.

### Armadilhas técnicas (todas aconteceram)

- **Sinais de rotação nesta lib:**
  - rx positivo leva o topo para a frente e a base para trás; uma peça que aponta para a frente DESCE e uma que
    aponta para trás SOBE;
  - rz = −θ·s leva a ponta de baixo de uma peça pendurada para FORA; +θ·s leva para dentro;
  - uma barra horizontal com o pivô na ponta de dentro sobe para fora com rz = −θ·s.
- **Faces no mesmo plano piscam no jogo.** Deslocar meio pixel (a gola 25×5×20 em [−12,5 …] sobre os ombros
  24×3×18) e conferir faces coplanares antes de exportar.
- O geo sai com o identificador `geometry.<nome do projeto>`: definir `Project.geometry_name` antes.
- Exportar por cima de um geo existente JUNTA as duas geometrias no arquivo: apagar antes.
- `Blockbench.writeFile` falha se a pasta não existe: criar a pasta antes.
- `eval_code` não pode usar `require()`. Ler arquivo com `Blockbench.read`.
- Fechar o Blockbench no fim: `Get-Process Blockbench | Stop-Process` (a janela não tem ação de fechar pelo MCP).

---

## 3. Forma: poucas peças grandes, cada uma mudando a silhueta

### Ordem de construção

1. **Tronco** em cores chapadas, até a silhueta de frente e de lado bater com a ficha.
2. **Cabeça e rosto** (a parte que o dono julga primeiro).
3. **Crista.**
4. **Braços** (mangas ou asas) e mãos.
5. **Pernas e pés.**
6. **Cauda**, quando houver.
7. Só então a pintura fina, as estampas e a animação.

### Orçamento do Cocórrego (64 cubos)

| Parte | Cubos | Do que é feita |
|---|---|---|
| Tronco | 15 | saia, torso, ombros, barriga, faixa, gola, 2 lapelas, capuz (rolo + plano), nó, 2 laços, 2 borlas |
| Cabeça | 11 | crânio, topo, 2 bochechas, 2 sobrancelhas, bico (base + gancho), 2 lóbulos da barbela, barba (plano) |
| Crista | 6 | 2 massas + 4 planos |
| Mangas e mãos | 12 | por lado: manga, boca, mão e 3 planos de pontas |
| Pernas e pés | 20 | por lado: calça, barra, pé, 3 dedos, 3 garras, dedo de trás |

### Silhueta em degraus (o que tirou a cara de "caixote")

O corpo NÃO é uma caixa: são caixas largas empilhadas, cada uma com uma largura diferente, formando a silhueta
da ficha. No Cocórrego (larguras em unidades, de cima para baixo):

| Peça | de | tamanho |
|---|---|---|
| ombros | [−12, 37, −9] | 24 × 3 × 18 |
| torso | [−13, 23, −11] | 26 × 15 × 21 |
| faixa (a parte mais larga) | [−16, 21, −13] | 32 × 5 × 26 |
| saia | [−15, 9, −12] | 30 × 14 × 24 |

- Uma peça que "veste" outra (faixa, gola, barra) é 1 a 3 unidades mais larga que a de baixo, nunca do mesmo
  tamanho.
- Relevo de roupa em peça fina: as lapelas são caixas 5 × 16 × 1 giradas 32,7° que se cruzam sobre o peito.
- Pano caído (capuz): um rolo grosso em cima (26 × 4 × 3) e UM plano recortado por baixo (26 × 8), num osso só,
  inclinado 8°.

### Rosto (aprovado na v22 e travado)

Feições GRANDES e em relevo, proporcionais à cabeça. Na cabeça de 18 de largura:

| Feição | Peça | Regra |
|---|---|---|
| Sobrancelhas | 2 barras 8 × 3 × 1, giradas 25°, fechando em V sobre o bico | cobrem quase a largura toda do rosto; ENCOSTAM no olho |
| Bico | base 4 × 3 × 4 + gancho 2 × 4 × 2 girado 14° | cerca de 1/4 da largura da cabeça, em gancho |
| Barbela | 2 lóbulos 3 × 5 × 3, com a barba em plano colada embaixo | em volume, nunca em V fino |
| Bochechas | 2 placas 1 × 9 × 10 nas laterais | dão o degrau do rosto |
| Olhos | pintados, 3 × 3, em cunha | a pálpebra preta desce para o BICO (cobre o lado de dentro), a íris vermelho-escura fica no meio e o branco abre do lado de fora e embaixo |

A **"cara de bobão"** da v20 tinha 5 causas, todas a evitar:
1. sombra do olho no canto de fora e pupila colada no bico (olhar caído e vesgo);
2. sobrancelha flutuando acima do olho;
3. bico pequeno com barbela em V (lia "língua de fora");
4. barba solta abaixo do bico (lia "boquinha aberta");
5. espirais na frente das bochechas (liam "tonto"). As espirais ficam nas LATERAIS.

Conferir sempre o rosto em 3 closes (frente, lado, 3/4) ao lado do recorte da ficha antes de mostrar.

### Crista: massa + planos cruzados

Nem palitos, nem dezenas de raios:
- 2 caixas de massa (4 × 3 × 13 girada 16° e uma base 10 × 2 × 9), que dão corpo visto de cima e de frente;
- 1 plano de perfil no centro (20 × 12) com o desenho CHEIO das mechas (4 mechas triangulares num mapa só);
- 2 planos de fora, quase paralelos (12° de giro), escondidos atrás do leque;
- 1 leque de frente (16 × 10, inclinado 14°) com 3 folhas separadas por linhas escuras.

### Braços e mãos

- Osso do braço com o pivô DENTRO do ombro ([9s, 38, 0]) e 30° de abertura. Com o pivô fora, o braço descola.
- Manga em 2 caixas: a manga (13 × 12 × 14) e a boca mais larga (15 × 7 × 16).
- Mão: UMA caixa (13 × 6 × 13) sem a face de baixo, mais 3 planos de 13 × 3 com as pontas em V (frente, trás e
  fora). De longe lê "leque de penas"; não fazer um dedo por caixa.

### Pernas e pés

- Curtas e grossas sob a roupa: calça 8 × 6 × 8 com barra 9 × 2 × 9.
- Pé 10 × 5 × 9, 3 dedos 3 × 3 × 6 abertos a ±28°, garras 2 × 2 × 2 e um dedo de trás.
- Os pés seguram o corpo: de frente, os dois pés juntos ocupam mais da metade da largura da saia.

---

## 4. Textura: volume por faixa, estampa com borda dura

### Paleta

- Uma rampa de 5 tons por material, medida na ficha (k-means por parte). O Cocórrego usa 8: laranja, marinho,
  azul, azul-claro, branco, ouro, preto e vermelho. Total: 36 cores.
- Na sombra o matiz anda para o vermelho/roxo; na luz, para o amarelo/creme.

### Volume

- `sv(rampa, valor, i, j)`: o valor do tom segue a ALTURA NO MUNDO (claro no ombro, escuro na barra), contínuo de
  uma peça para a outra, sem reiniciar em cada caixa.
- No Cocórrego: `valor = 2 + lz(y) × 0,6`, com `lz` indo de −0,9 no ombro a +0,9 na barra. Degradê curto: a maior
  parte de cada face fica LISA.
- **Pontilhado só na faixa de transição** entre dois tons (fração entre 0,35 e 0,65), com ruído branco por seno:
  ```js
  const ruido = (i, j, k) => { const x = Math.sin(i * 12.9898 + j * 78.233 + k * 37.719) * 43758.5453; return x - Math.floor(x); };
  const dth = (v, i, j, k = 0) => { const f = v - Math.floor(v), t = Math.floor(v);
    if (f >= 0.65) return t + 1; if (f <= 0.35) return t;
    return ruido(i, j, k + SEM) < (f - 0.35) / 0.3 ? t + 1 : t; };
  ```
  Pontilhado por hash desenhou "labirintos" e Bayer desenhou xadrez; o ruído por seno não desenha nada.
- **Sem granulado aleatório** (`noGrao` devolve 0). No Cocórrego ele lia "lixa".
- Faces de cima 1 tom mais claras, faces de baixo no tom mais escuro. O jogo já escurece as laterais.
- Sombra de contato pintada onde uma peça cobre outra (1 linha escura sob o capuz, o tom de sombra debaixo da
  lapela, o laranja meio tom mais escuro logo acima da faixa).

### Estampas

- Mapas de caracteres em `parte_estampas.js`, com **borda dura e contorno de 1 pixel**. Exemplo, a onda da barra
  (`o` = contorno marinho, `w` = espuma, `n` = miolo):
  ```
  ..oooo..
  .owwwwo.
  ownnnwwo
  wwnwnwww
  wwwwnwww
  ```
- **Nunca pontilhar junto de uma estampa:** o laranja ao lado da espuma é liso. Pontilhado ali leu "respingo".
- **Não repetir o mesmo motivo em todo lugar.** O caracol aparece na onda; o símbolo do peito é outra forma (disco
  azul com vírgula branca), a nuvem das costas é outra, a espiral da bochecha é outra.
- Estampa grande e poucas: 1 símbolo de cada lado do peito (6 × 6), 1 nuvem nas costas (22 × 10), 1 faixa de onda.
- Diagonais com 2 pixels de espessura (a corda da faixa). Linha de 1 pixel em diagonal vira pontos soltos.
- Dobra de tecido: 2 traços curtos por face, só 1 tom abaixo do lugar.

---

## 5. Animação

- `animacoes.py` gera `idle` (4 s) e `walk` (1 s) com expressões `math.sin(query.anim_time × f + fase) × amplitude`.
  Nomes: `animation.<id>.idle` e `animation.<id>.walk`.
- Valores são DELTAS sobre o repouso.
- Ação secundária com atraso de fase: crista, barbela, borlas, capuz e mãos seguem o corpo um pouco depois.
- Caminhada pesada para corpo gordo: perna ±18° com o pé girando o contrário (fica plantado), corpo balançando
  2,5° de lado e descendo 0,4 no apoio.
- `MEDIR_TUDO()` tem de dar o ponto mais baixo entre −0,5 e +0,5 em todas as animações.
- **Molang só com `math.*`** (achado no teste da Esporocó, 20/11/2026): a piscada escrita com `&&` e `? :`
  (`(t > 3.45 && t < 3.75) ? -0.6 : 0`) funcionava no Blockbench, mas no jogo (GeckoLib) deixou a pálpebra SEMPRE
  fechada. Para um "liga e desliga" no tempo, usar
  `math.clamp((meia − math.abs(query.anim_time − meio)) × 100, 0, 1) × valor`. O Blockbench não acusa esse erro:
  só o teste no jogo mostra.

---

## 6. Ciclo de qualidade

(No modo econômico, §10, as pranchas completas, o revisor e a tabela de notas para o dono ficam só no ESBOÇO e na
CANDIDATA final. Nas rodadas do meio, só closes pequenos do que mudou.)

1. **Pranchas** (no esboço e na candidata), em `v6/revisao/`:
   - `vNN_x_ficha.png`: ficha | versão anterior | versão nova, em frente, lado, costas e 3/4;
   - `vNN_escala_no_jogo.png`: o galeto ao lado do Cocórrego, do Pirococó e de 3 do Cobblemon, no tamanho do jogo;
   - closes do que mudou (`prancha_detalhes.py`).
2. **Revisor** (subagente, continuado com SendMessage para lembrar das rodadas anteriores), sempre com a régua dura:
   > "Isto ficaria no mesmo jogo que o Empoleon, o Snorlax e o Cocórrego sem destoar, e um jogador reconheceria a
   > ficha? Seja rigoroso e não infle: uma nota 9 significa o nível do modelo aprovado."

   Pedir: (a) tabela de notas por parte, com reconhecimento da ficha e encaixe no Cobblemon, e o maior defeito de
   cada parte em uma frase; (b) os defeitos que mais pesam, em ordem, com a correção em blocos e pixels **na
   escala atual, sem aumentar a resolução**; (c) o que NÃO mexer.
3. **Mostrar ao dono** a tabela de notas com a evolução e as pranchas (SendUserFile). Manter `NOTAS.md` em dia.
4. **Nota não é aprovação nem progresso.** O revisor compara detalhe com detalhe; o dono olha o conjunto.
5. **Se o dono reprovar 2 vezes seguidas, parar de remendar.** Medir contra os modelos prontos, escrever o estudo
   do porquê e questionar a base (escala, silhueta, tamanho das feições). Foi isso que destravou o Cocórrego: o
   estudo está em `modelos/cocorrego/oficial/ESTUDO_POR_QUE_ESTAVA_RUIM.md`.
6. **Parte aprovada fica travada**: guardar `parte_x_APROVADA_vNN.js.bak` e não aceitar sugestão do revisor nela.
7. **No jogo**, só com autorização do dono naquele momento:
   `$env:GALETO_GALERIA='<id>,cocorrego'; .\gradlew.bat runClientGameTest`. Conferir recortes, faces piscando,
   tamanho ao lado do Cocórrego, dia e noite. As fotos saem em `galetocraft/build/run/clientGameTest/screenshots/`.
8. **Depois da aprovação**: desfazer qualquer rascunho que o dono não viu, reconstruir e conferir que textura e
   geo são idênticos aos aprovados, e só então guardar em `modelos/<id>/oficial/`.

---

## 7. NÃO FAZER (cada item foi uma reprovação)

- Modelar com mais de 1,8 pixel de textura por pixel do Minecraft.
- Corpo em uma caixa só, ou em caixas da mesma largura.
- Feição pequena pintada onde a ficha tem uma feição grande: sobrancelha, bico e barbela são peças.
- Crista em palitos ou em muitos raios finos.
- Uma caixa por dedo ou por pena da mão.
- Granulado aleatório, pontilhado em área lisa ou junto de estampa, contorno escuro em cada face.
- O mesmo motivo repetido em todas as partes.
- Tratar nota do revisor subindo como progresso.
- Remendar pintura quando o dono diz que "não vê progresso".
- Mexer numa parte aprovada para resolver outra.
- Aplicar sugestões do revisor depois que o dono aprovou.
- Abrir o Minecraft sem autorização; commit ou push sem pedido.
- (Esporocó) Ave esbelta com cabeça grande, sem pescoço e de pernas curtas: lê "gnominha de capuz e capa".
- (Esporocó) Cabelo ou topete em caixas giradas com listras ("ripas") ou em corrente de caixas; pétala de 5 px com
  5 tons lado a lado ("raios listrados"); cortina de cabelo de 1 px de frente ("barbante").
- (Esporocó) 2 marcas simétricas no peito ("carinha"), marcas empilhadas ("xadrez"), tufinhos 2×2 nas bordas do
  peito ("mãozinhas").
- (Esporocó) Molang com `&&` ou `? :`: funciona no Blockbench e quebra no jogo (§5).
- (Esporocó v12) Cabelo descendo pela quina do rosto até o queixo, numa fêmea: lê "barba". A franja fica só na
  linha da testa; o que emoldura o rosto são as cortinas dos lados da cabeça.

---

## 8. Começar o próximo galeto

Seguir o passo a passo do §10 (modo econômico). Antes dele:

1. Ler este arquivo e o `LEIA-ME.md` das oficiais (`modelos/cocorrego/oficial/`, `modelos/esporoco/oficial/`). O
   estudo e as notas das rodadas de lá só se surgir uma dúvida que eles respondam.
2. Abrir a ficha da espécie e listar, por parte, o que identifica a criatura.
3. Fazer a conta da escala (§1). Usar os comparáveis do Cobblemon já medidos (`comparaveis.txt` nas pastas
   oficiais) e só medir um novo se nenhum servir.
4. Escrever o orçamento de cubos por parte (alvo 60–90 no total).
5. Copiar `lib.js`, `sessao.js` e `animacoes.py` (e as partes parecidas) da oficial mais próxima para
   `modelos/<id>/v6/blockbench/`; medir as rampas na ficha e trocar em `lib.js`.
6. Construir na ordem do §3, uma parte por vez.
7. Mostrar ao dono com a tabela de notas. Quem aprova é ele.
8. Espécie esbelta, com cabelo, cipó ou atitude marcada: ler também o §9 e `modelos/esporoco/oficial/`
   (a `lib.js` de lá tem as rampas; `parte_crina.js` e `parte_cauda.js` têm o `mapa()` de planos recortados com
   contorno, espelhamento e checagem de largura).

---

## 9. O que a Esporocó acrescentou (v11 aprovada e v12 oficializada em 20/11/2026)

Números: 46 unidades para 1,75 bloco (densidade 1,64, entre Decidueye 1,54 e Lilligant/Tsareena 1,67), 88 cubos
(43 planos), 44 ossos, 39 cores, textura 128×128, brilho só no núcleo da flor. Foram 11 rodadas; o revisor terminou
em 8,5 de reconhecimento, 8 de "ar" pedido pelo dono e 8 de encaixe no Cobblemon.

- **Ave esbelta:** os comparáveis são Decidueye, Lilligant e Tsareena (não Blaziken). Densidade até ~1,7 é aceitável
  quando o corpo é fino; acima de 1,8 continua proibido.
- **Atitude (o "ar de sensualidade" que o dono pediu) vem da LINHA, não de olho grande:**
  - corpo em S: pescoço à mostra, peito para a frente, pernas longas e juntas, cabeça pequena dentro do cabelo;
  - olho em fenda OBLÍQUA sob um cílio pesado em degrau, pálpebra colorida (malva), íris de 1 px e 1 linha de testa;
  - uma mecha cobrindo o canto de um olho e o cabelo assimétrico.
- **Cabelo e pétalas em planos:**
  - massa em caixa (calota, nuca, juba) + planos recortados para pontas, mechas e franja;
  - plano com contorno escuro de 1 px e degraus longos; plano grande ganha um plano cruzado para não sumir de quina;
  - 2 tons lisos por mecha, 1 px escuro entre mechas, veio claro só em 2–3 peças de destaque.
- **Apêndice fino que balança** (cipó, rabo de chicote): corrente curta de 3–4 ossos, 1 caixa de 2×2 por osso, com
  os espinhos em planos. Isso NÃO é a "curva de gomos" proibida no §3, porque a peça é fina como na ficha e precisa
  dos ossos para a animação. Objeto pendurado na ponta (flor) desfaz a soma das rotações para pender a prumo.
- **Visibilidade:** o detalhe-assinatura tem de aparecer de frente, de lado e de costas. O cipó virado 45° para um
  lado resolveu (a 90° a flor sumia de lado).
- **Animação com atitude:** contraposto na parada, olhar lento por cima do ombro
  (`math.pow(math.max(0, math.sin(t*90 - 100)), 2) * 16`), piscada lenta, quadril marcando o passo.
- **O teste no jogo achou o que o Blockbench não mostra:** a piscada com `&&`/`? :` deixava a pálpebra sempre
  fechada (§5). Testar sempre no jogo antes de chamar de pronto, com autorização do dono.

---

## 10. MODO ECONÔMICO (padrão desde 20/11/2026)

Pedido do dono, logo depois de aprovar a Esporocó: "Eu estou gostando muito dos resultado geral de todos, mas seria
possível de uma forma mais econômica?" e, sobre este plano, "Grava sim por favor".

**Por quê:** ele usa o plano Pro. A Esporocó levou 11 versões, com revisor e 8–10 imagens grandes em cada rodada,
numa conversa só que juntou duas espécies, e o limite de 5 horas chegou a 89%. Os gastos maiores foram:
(1) rodadas que só existiram porque a proporção estava errada desde o começo (v1–v7, a "gnominha"); (2) o revisor
em toda rodada, que relê todas as imagens; (3) pranchas completas a cada rodada; (4) a conversa longa.

**Meta:** uma espécie em até 5 rodadas, com metade do gasto ou menos, SEM baixar a régua de qualidade.

### Passo a passo

1. **Uma conversa nova por espécie.** Esta régua, as pastas oficiais e a memória guardam tudo; não arrastar a
   conversa da espécie anterior.
2. **Estudo curto antes da primeira peça** (sem imagens novas além dos recortes da ficha): escala (§1), razões da
   ficha (cabeça/altura, perna/altura, largura/altura), o que identifica a criatura, orçamento de cubos.
3. **Rodada 1 — ESBOÇO:** a forma inteira em cores lisas (1 tom por material), já com o tamanho das feições
   grandes. UMA prancha: ficha | esboço em frente, lado e 3/4, mais o tamanho no jogo ao lado do Cocórrego.
   - Revisor nº 1, só sobre proporção, silhueta e leitura de longe.
   - **Mostrar ao dono e esperar "segue" ou o que mudar.** É a ÚNICA parada antes do final; exceção combinada com
     ele à regra de entregar sem perguntar. Foi o que teria evitado as rodadas v1–v7 da Esporocó.
4. **Reaproveitar** das oficiais (Cocórrego, Esporocó) a `lib.js`, a `sessao.js`, a `animacoes.py` e as partes
   parecidas (pernas e pés, estampas, `mapa()` de planos), só adaptando medidas e cores.
5. **Rodadas 2 a 4 — pintura e detalhes, sem parar:**
   - conferir só com closes pequenos (512 px ou menos) da parte que mudou; nada de prancha completa;
   - scripts de correção pequenos; não reler arquivos grandes inteiros (procurar o trecho e ler só ele);
   - checagens por número (pés no chão, faces coplanares, contagem de cubos) em vez de imagem, quando der.
6. **Rodada final — CANDIDATA:** prancha completa uma vez (ficha × modelo, rosto, tamanho no jogo) e revisor nº 2,
   com a tabela de notas por parte. Mostrar ao dono a tabela (nº 1 → nº 2) e as pranchas.
7. **Revisor:** só essas 2 vezes, num subagente de modelo mais barato (`model: "sonnet"`), com a régua dura de
   sempre (§6). Nota continua não sendo aprovação.
8. **Teto de 5 rodadas.** Se na 5ª ainda houver defeito grande, parar e mostrar ao dono com a lista do que falta,
   em vez de continuar gastando.
9. **Teste no jogo uma vez**, no fim, com autorização do dono naquele momento.
10. **Depois da aprovação:** guardar em `modelos/<id>/oficial/` copiando a pasta de trabalho e as pranchas que já
    existem, sem renderizar tudo de novo.

### Imagens

- Renders a 512 px (o rosto pode ir a 640). Abrir de volta só o que for decidir alguma coisa.
- Pranchas para o dono com até ~1600 px de largura; mandar 1 ou 2 por marco, não todas.
- As vistas completas (retas, 3/4, de cima) só quando o dono pedir ou na candidata.
