# Pirococó #001 — v10 (do zero, 20/11/2026)

Pedido do dono (voltando a esta conversa depois de os outros chats não se adaptarem): "Quero uma modelagem nova ao
Pirococó, monte do zero do jeito que sabe fazer perfeitamente e inclua dentro do que procuramos".

Ficha: `modelos/referencias/001_pirococo_ficha_galetario_v3.png` (a mesma que a v8/v9 usaram). Régua do Cocórrego v25
no MODO ECONÔMICO (§10): esboço → "segue" do dono → pintura → candidata. Biblioteca e sessão copiadas da Esporocó v12
(`lib.js` com as rampas novas, `sessao.js` apontando para `v10/`).

## Estudo curto (antes da primeira peça)

- **Escala:** 48,5 unidades = 2 blocos (`dimensoes.py`) → densidade 1,52 (Decidueye 1,54 com 48,5 u para 1,97 bloco).
  Um pouco abaixo da v8/v9 (53–54 u, 1,66–1,69): menos resolução = peças maiores e mais simples.
- **Razões da ficha (frente, altura 48 com a crista):** crista 48 · topo do elmo 44 · queixo 33,6 · ombreiras 28,7–33,2
  (±10,5) · ponta do V da gola 25 · garras da asa 21–25,5 · asas mais largas em 19 (±11,5) · ponta do creme 14 ·
  tufos 5–9 · pés 0–2 (pernas em ±2,9). De lado a cauda desce reta a ~52° para trás.
- **Paleta (quadrados da ficha, medidos):** creme #fde3be, ouro #fdb23e, vermelho #c12631, vinho #912d37,
  ameixa #522040, roxo #834bae, prata #cdcbde, cobre #dd834c; pernas #462023 e olho #f9bf51 medidos no desenho.
- **O que a v8/v9 errou (reprovada como "samurai genérico"):** cabeça cúbica num elmo-caixa sem pescoço, ombreiras
  largas e retas, manto em trapézio, mãos em cubo, pé em tábua, crista em palitos, gotas em caixas, ~92–97 cubos.
- **Orçamento:** tronco 10 · cabeça+crista+juba 18 · asas 8 · pernas 16 · cauda 9 = 62 cubos (14 planos), 24 ossos.

## Rodada 1 — ESBOÇO (e1 → e3), cores lisas

- e1: primeira montagem. De frente as asas (4 de largura) liam "mangas soltas"; gola de prata lia "suspensório";
  juba de perfil listrada; cauda longe demais para trás; crista em bloco; ombreiras em placa reta; tufos como caixas.
- e2: asas GROSSAS (6, |x| 4,5–11) envolvendo o lado do corpo; asas a prumo (abertas 4° iam a ±12,8 embaixo =
  manto em trapézio); PENAS = 1 caixa 6 × 17 × 12 com as faces recortadas em penas de 3 px (a caixa + 2 planos de
  pontas lia "laje" com o fundo reto); costas também numa caixa recortada; gola em 2 barras de 3 (roxo + aro de
  prata); rosto com bico e barbela mais altos; elmo 8 de largura; crista 7 de largura (com 9 lia "coroa"); tufos com
  2 penas abrindo e o V no meio; dedos 2 × 1 × 5 abertos 35°; cordões da cauda em ±5 com o miolo da gota menor (lia
  "cruz").
- e3: os CHIFRES nascem da guarda de ouro da bochecha e sobem em crescente abraçando a cabeça (plantados em cima do
  elmo liam "kabuto" de samurai); ombreira 5 × 3 × 7 caída 38°.

Números da e3: 48,5 u, 62 cubos (14 planos), 24 ossos, pés no chão (0,00), largura máxima ±11 (ficha ±11,5).
Pranchas: `e3_x_ficha.png`, `e3_escala_no_jogo.png`. Projeto: `../pirococo_e3.bbmodel`.

### Revisor nº 1 (sonnet, só forma) sobre a e3
Reconhecimento / Cobblemon: Cabeça 5/5 · Crista+chifres 5/4 · Juba 4/5 · Tronco+armadura 4/5 · Asas+garras 4/4 ·
Pernas+pés 4/4 · Cauda 5/5 · Conjunto 4,5/4,5. "Não lê mais como samurai, mas ainda lê pouco como galo": o manto de
frente é retangular; só o bico e a cauda dizem "ave".
- Aplicado na e4 (aproxima da ficha): chifres com a base 2 × 6 × 2 (com 1 de largura liam "palitos"); crista com a
  massa baixa 2 × 2 × 5 (as 3 chamas é que desenham); ponta do bico 2 × 2 × 2 (ficha: bico curto e curvo); garra da
  asa = mão 2 × 2 × 2 + plano 3 × 4 À FRENTE com os dedos de ouro e 2 unhas em gancho (a mão sozinha lia "punho").
- NÃO aplicado (contradiz a ficha medida ou os gostos do dono): abrir as asas 8–10° (vai a ±12,8 = manto em
  trapézio; a ficha desce quase reta em ±11,5); peito de 14 de largura (na ficha o creme tem ±4 no alto e o resto
  fica sob as asas); pernas com joelho dobrado (na ficha as canelas descem retas sob as asas); bico 3 × 2 × 3 (maior,
  o contrário do que ele mesmo apontou); 3 camadas de penas em cubos (vai na pintura).
- Fica para a pintura: penas e camadas das asas, olho amarelo grande, gotas com contorno e chama, garra de ouro só
  na ponta dos dedos (de frente o pé lia "tábua dourada"), mechas da juba.

e4: 62 cubos (14 planos), 24 ossos, pés no chão. Prancha `e4_x_ficha.png`; projeto `../pirococo_e4.bbmodel`.
**Parado aqui, esperando o "segue" do dono (modo econômico).**

## Rodadas 2 a 4 — pintura (dono: "Segue", 20/11)

- r2: pintura de todas as partes; `animacoes.py` (idle 4 s e walk 1 s, só `math.*`: crista tremulando, olhar por cima
  do ombro, penas das asas e cordões da cauda com atraso; pé plantado com a raiz descendo 0,66); lib ganhou
  `tPena`/`penaLonga`/`coberta` (penas pela altura do mundo) e a rampa `chama`; EXPORTAR monta o glowmask pelos
  texels da rampa `chama` (só o miolo das gotas brilha).
- r3: gotas de costas liam MARRONS (a face pintada do plano estava virada para dentro) → plano de costas da cauda e
  da juba girados 180°; juba em 2 tons lisos (com veio claro em toda mecha lia "macarrão"); creme do peito liso (o
  pontilhado lia "chuvisco").
- r4: cobertura da asa lisa com UMA fileira de pontas redondas na borda de baixo (as escamas em grade liam
  "tijolo"); peito sem as marquinhas em "v" (liam manchas soltas); chama da gota grande em forma de gota (lia
  "xadrez").

Candidata c1: 62 cubos (14 planos), 24 ossos, 41 cores, textura 128 × 128 (43 % usada), brilho 72 texels; pés no
chão: idle 0,00, walk −0,13. Arquivos: `../pirococo_c1.bbmodel`, `../saida/` (geo, png, glowmask, animation).
Pranchas: `c1_x_ficha.png`, `c1_closes.png`, `c1_escala_no_jogo.png`.

### Revisor nº 2 (sonnet) sobre a c1 — reconhecimento / Cobblemon (e3 entre parênteses)
Cabeça 6/6 (5/5) · Crista+chifres 6/5 (5/4) · Juba 4,5/5 (4/5) · Tronco+armadura 5/5,5 (4/5) · Asas+garras 5,5/5 (4/4) ·
Pernas+pés 4,5/4,5 (4/4) · Cauda 6/5,5 (5/5) · Conjunto 5,5/5,5 (4,5/4,5). "Samurai: bem menos"; lê como ave pelo bico,
crista e cauda; o manto reto ainda pesa. Pediu NÃO mexer: escala, 62 cubos, asas a prumo, penas compridas, cauda
reta, paleta, V roxo, pintura das penas.
- Aplicado na c2: crista em chamas vivas (tons 2→0; com o tom 3 na raiz liam "pontos escuros"); sobrancelhas 0,5
  mais altas (o olho amarelo aparece).
- Não aplicado (teto de 5 rodadas; fica para o dono decidir): elmo 1 px mais estreito de cada lado (a ficha tem o elmo
  mais largo que o rosto), gotas maiores (exige plano mais largo e elas se encostam de costas), pé de dedos 1 × 1 × 4
  (já são 3 dedos separados de 2 × 1 × 5), abdome claro mais largo.

Candidata c2: 62 cubos, 41 cores, brilho 72 texels, pés no chão (idle 0,00, walk −0,13). `../pirococo_c2.bbmodel`,
`../saida/`. Pranchas `c2_x_ficha.png`, `c2_closes.png` (e `c1_escala_no_jogo.png`, a escala não mudou).
**Nada no mod ainda; o jogo não foi aberto.**

## Rodadas 6 e 7 — aprimoramento (dono, 20/11: "Ainda não, continue aprimorando por favor")

Scripts da c2 guardados em `../bak/c2/`. Sem revisor (modo econômico: só esboço e candidata).
- r6: chifres em crescente de verdade (base abre 24°, ponta volta 52°; a 14°/40° liam "tiras retas"); CÚPULA do elmo
  6 × 1 × 6 (1 degrau, a calota chata lia "boné"); mechas da juba 7 × 9 giradas só 22° e 1 tom mais claras (de frente
  emolduram o rosto até os ombros; a 35° e escuras sumiam); unhas da garra da asa = 2 ganchos escuros longos 4 × 5
  saindo da mão (com dedos de ouro no plano lia "bloco de ouro"); GARRAS dos pés em peça de ouro 1 × 1 × 2 na ponta de
  cada dedo (dedo 2 × 1 × 4) e 1 × 1 × 1 atrás (pintadas liam "garras minúsculas"); gotas da cauda 3 × 4 → 5 × 6 →
  7 × 8 com o plano de 7 (na ficha elas crescem até a ponta); asa girada 12° no eixo vertical (abraça o corpo).
- r7: ombreira 6 × 3 × 8 caída 35° cobrindo o alto da asa (como na ficha); topo da asa pintado como penas vistas de
  cima, sem a linha clara de quina (liso e claro lia "tampa de caixa" em 3/4).

c7: 71 cubos, 24 ossos, 41 cores, brilho 72 texels, pés no chão (idle 0,00, walk −0,13), largura ±11,8 em y 18
(ficha ±11,7). `../pirococo_c7.bbmodel`, `../saida/`. Pranchas `c7_x_ficha.png`, `c7_closes.png`.

## Rodadas 8 e 9 — aprimoramento (dono, 20/11: "Continue aprimorando")

Scripts da c7 guardados em `../bak/c7/`.
- r8: gola em V com barras de 4 (aro de prata + 3 de roxo; na ficha é uma placa larga); pena cobre por dentro da asa
  desde a altura da garra (`cobre: 2`); vermelho das asas mais vivo (`tPena` 0,7 → 2,5; era 1,1 → 3,0 e lia
  "barrento"); crista em chamas lisas (sem borda escura nem veio: liam "pontos soltos"); perfil da crista 10 × 7 com 3
  plumas separadas varrendo para trás (largas e juntas liam "bloco"; finas e curtas, "coroa de espinhos").
- r9: o ELMO (com a cúpula e a crista) virou um osso inclinado 8° com o pivô na borda da frente: alto atrás e descendo
  em viseira para a frente, como no perfil da ficha (reto, de lado lia "boné"); olho de lado com 3 colunas, pupila na
  frente e cílio escuro por cima.

c9: 71 cubos, 25 ossos, 42 cores, brilho 72 texels; altura 50,9 (a crista subiu com a inclinação do elmo; no mod a
escala vira 32/50,9 para continuar com 2 blocos); pés no chão. `../pirococo_c9.bbmodel`, `../saida/`. Pranchas
`c9_x_ficha.png`, `c9_closes.png`.

## Rodada 10 — ombreira por cima da asa (dono, 20/11: "A ombreira na armadura está estranha, na imagem oficial ela fica acima das asas")

Scripts da c9 em `../bak/c9/`. A ombreira de 6 × 3 × 8 caída 35° afundava dentro da asa, e o canto vermelho do alto
da asa aparecia por cima dela. Agora: concha 7 × 3 × 10 (|x| 4,5–11,5, de frente a trás) caída só 18°, POR CIMA do
ombro, cobrindo o alto da asa inteiro (medido: 0 de 140 pontos do topo da asa ficam acima da ombreira); de frente e
de trás o roxo aparece por dentro do aro de prata, como na ficha. As mechas da juba subiram 2,5 e encurtaram 1 linha
para as pontas caírem sobre a ombreira, sem atravessá-la.
c10: 71 cubos, 42 cores, pés no chão. `../pirococo_c10.bbmodel`, `../saida/`. Pranchas `c10_x_ficha.png`,
`c10_ombreiras.png`.

## Rodadas 11 e 12 — cabeça e juba (dono, 20/11: "Faça uma melhora visual nele na cabeça, vem sendo o que me incomoda mais, o cabelo atrás também")

Scripts da c10 em `../bak/c10/`. Estudo lado a lado (ficha × modelo, cabeça de frente, lado, costas): rosto em
"coluna creme comprida", elmo de "boné", chifres em lâmina fina, crista estreita e a juba de costas um "bloco escuro
com pontinhos".
- r11: crânio 6 × 4 × 7 (y 36–40) + GARGANTA 4 × 3 × 5 embaixo (o rosto afunila como o da ficha); elmo com a viseira
  em V (o roxo desce 8 → 4 → 2 dentro da prata e continua na testa); ponta do chifre com 2 de largura; crista de frente
  desenhada à mão 9 × 7 (a chama do meio alta e as de lado curvando para fora, largura do elmo); juba desenhada pixel
  a pixel (mapas de caracteres, sem a "lingua"), perfil 7 × 10 (com 9 de fundo lia "leque" em 3/4).
- r12: juba de costas em SINO (meia-largura 5 em cima → 9 embaixo, 6 mechas em leque com a risca no meio, sombra
  embaixo, pontas de 1 px e as de fora virando para cima); nuca 8 × 9 × 6; mechas de lado 6 × 9 DESCENDO até a
  ombreira (abrindo na altura da bochecha liam "orelhas de espeto").

c12: 72 cubos, 25 ossos, 42 cores, brilho 72 texels, pés no chão. `../pirococo_c12.bbmodel`, `../saida/`. Pranchas
`c12_cabeca.png` (ficha × modelo, 4 vistas da cabeça) e `c12_x_ficha.png`.

## Rodada 13 — capacete (dono, 20/11: "melhore o capacete, perceba ele bem na imagem oficial, olhe ele em detalhes")

Scripts da c12 em `../bak/c12/`. Estudo do capacete na arte grande e nas 3 vistas: não é um chapéu, são 3 peças —
placa roxa em losango na testa (ponta de baixo entre os olhos, ponta de cima deitada sobre o alto da cabeça, de onde
sai a crista), aro de prata em volta da cabeça na altura da sobrancelha (de frente é a sobrancelha brava em V, de
costas um anel liso) e as peças de ouro dos lados (guarda da bochecha subindo em crescente até o chifre, com forro de
prata por dentro). A caixa roxa 8 × 3 × 8 com cúpula lia "boné".
- Agora: ARO de prata 8 × 2 × 9 (sobe 6° para trás) com a CALOTA roxa 6 × 2 × 6 por cima; PLACA em losango = quadrado
  5 × 5 × 2 girado 45°, num osso que deita 32° para trás a partir da ponta de baixo (roxo liso com 1 ponto de brilho:
  em 2 tons, girado, virava degrau serrilhado; 4 × 4 ficava pequena); chifre com forro de prata na face de dentro da
  base e a guarda da bochecha 1 tom abaixo; a crista sai da calota, logo atrás da ponta de cima da placa.

c13: 73 cubos, 26 ossos, 42 cores, altura 51,1 (escala no mod 32/51,1), pés no chão. `../pirococo_c13.bbmodel`,
`../saida/`. Pranchas `c13_capacete.png` (ficha × modelo, 4 vistas da cabeça) e `c13_x_ficha.png`.

## Rodadas 14 e 15 — rosto (dono, 20/11: "Ele tá parecendo um frango estranho com esse rosto, o resto já está aprovado só isso isso que me incomoda")

**Tudo menos o rosto está APROVADO pelo dono** (corpo, asas, ombreira, capacete, crista, juba, pernas, cauda):
scripts guardados em `../bak/c13_APROVADO_menos_rosto/`. Só o rosto (crânio, garganta, bochechas, olhos, bico,
barbela) mudou daqui em diante.
- Diagnóstico ("frango"): rosto CHATO com o olho na quina encostado no ouro da guarda e o delineado escondido atrás do
  aro (olho = pontinho vazio), bico em toquinho 2 × 2 e barbela em bloco 2 × 4 × 2 na frente (lia "galinha").
- r14 (tentativas, descartadas): rosto de 7 com olho de 3 colunas e delineado em 2 linhas → "máscara/óculos"; ponta
  do bico escura de frente sobre a barbela → "boca aberta"; olho só amarelo na quina → "máscara amarela" e bico fino de
  lado → "palito".
- r15 (CUNHA, como o rosto aprovado do Pirococó antigo, r14 de 19/11): crânio 7 × 4 × 7 creme por trás + 2 BOCHECHAS
  1 × 3 × 4 saindo da base do bico (x ±1,5, z −7,5) e abrindo 40° para trás, com o OLHO BRAVO pintado nelas
  (["ckky", "cypy", "ccoc"]: pálpebra preta descendo para o bico, pupila no meio, amarelo abrindo para fora — receita
  do Cocórrego): aparece de frente e de lado como um olho só. Bico C (o que o dono escolheu em 19/11): base 3 × 3 × 3
  + ponta 2 × 2 × 3 girada 30°, de frente todo ouro, escuro só por baixo e nos lados da ponta. Barbela 2 × 3 × 1
  pendurada sob a base do bico. Garganta 4 × 3 × 7 indo até a frente da cunha (sem degrau sob o rosto).

c15: 75 cubos, 26 ossos, 42 cores, pés no chão. `../pirococo_c15.bbmodel`, `../saida/`. Pranchas `c15_rosto.png`
(ficha | antes c13 | agora, de frente, lado e 3/4) e `c15_x_ficha.png`.

## Rodada 16 — 3 opções de rosto (dono, 20/11, sobre a cunha c15: "Não consigo entender o que são os olhos; boca nada, tudo mesma cor, tá muito pequena e estranha")

2ª reprovação seguida do rosto → parar de remendar (régua §6.5) e mostrar opções de ESTRUTURA lado a lado com a ficha
(skill §7.6). Scripts da c15 em `../bak/c15/`.
- Estudo: o rosto aprovado do Pirococó antigo (v5 r44) lia porque o olho tinha BRANCO + pupila preta + cor e o bico
  contrastava; a c15 era creme + olho amarelo + bico e chifres de ouro (tudo da mesma cor), sem branco no olho, sem
  linha da boca e com o rosto de 3 linhas de altura.
- Comum às 3 (parte_cabeca.js, `window.ROSTO_VAR`): olho = pálpebra preta sobre o meio e o lado do bico, pupila de 1 px
  no meio, BRANCO por fora (rampa nova `alvo` na lib), íris amarela; bico LARANJA (ouro em cima, cobre no meio) com a
  LINHA DA BOCA escura e o gancho de ponta escura; barbela em GOTA 3 × 5 (2 planos cruzados; a caixa lia "língua" e a
  gota 3 × 4 lia "cruz").
- A = rosto cheio de frente, da largura do capacete (crânio 8 × 4 × 7 + queixo 6 × 3 × 6); B = cunha maior
  (bochechas 1 × 4 × 5 abrindo 30°, o olho nelas — o único que mostra o olho de lado); C = rosto alto (8 × 6), olho
  3 × 3 e o bico mais embaixo.
Prancha `r16_opcoes_rosto.png` (ficha × A × B × C, de frente, 3/4 e lado). Esperando a escolha do dono.

## Rodada 17 — cabeça nas proporções do Cobblemon (dono, 20/11, depois de recusar as 3 opções: "Nenhum desses [...] capriche analise bem, veja a modelagem cobblemon, compare com eles e monte um resultado perfeito")

3ª reprovação do rosto → estudo de verdade. `../estudo/cabecas_cobblemon.py` renderiza só a cabeça de cada modelo
(frente, 3/4, lado) no tamanho do JOGO e mede. Scripts das 3 opções em `../bak/r16_opcoes/`.
- **Achado:** no Cobblemon a cabeça é UMA caixa grande e o rosto ocupa a frente inteira dela, com 5 a 7 pixels do
  Minecraft de altura (Talonflame 4,8 · Combusken 5,6 · Decidueye 7,2; o Cocórrego aprovado tem 9). O rosto do
  Pirococó tinha 8 × 4 unidades = 5 × 2,5 px: metade do menor. Não cabia olho + bico. Além disso: o olho deles fica
  dentro de uma faixa de cor forte (máscara), o bico é um bloco de cor diferente do rosto, e não há caixinha pequena
  embaixo de uma pilha de peças.
- **Feito:** crânio 10 × 7 × 9 (era 8 × 4 × 7) + queixo 6 × 2 × 7 → rosto 6,3 × 4,4 px do Minecraft. Capacete com o
  mesmo desenho aprovado, acompanhando o tamanho: aro 11 × 2 × 10, calota 8 × 2 × 7, placa em losango 5 × 5, chifres
  2 × 7 × 2 + 2 × 4 × 2. SOBRANCELHAS de prata 4 × 2 × 1 em V (como as do Cocórrego), com a faixa preta da pálpebra
  embaixo. OLHO 3 × 2 na QUINA (como Talonflame e Esporocó: 3 colunas de frente + 1 de lado): amarelo-limão (rampa
  nova `iris`) | pupila | amarelo, cantos âmbar. A ponta de prata da viseira desce pintada até o bico. BICO C
  3 × 3 × 3 + 2 × 2 × 3 a 30°, laranja (≠ do amarelo do olho), com a linha da boca e a ponta escuras. Barbela em gota.
  Juba acompanhando: nuca 12 × 10 × 6, mechas em |x| 5–11, costas em z 7.
- Tentativas na rodada: bico com o topo na linha de baixo do olho → olho + bico + olho emendavam numa faixa amarela
  (resolvido com a coluna creme entre eles e as cores diferentes).

c17: 74 cubos, 26 ossos, 42 cores, altura 52,1 (escala no mod 32/52,1), pés no chão (0,00 e −0,13).
`../pirococo_c17.bbmodel`, `../saida/`. Pranchas: `c17_estudo_cobblemon.png`, `c17_rosto.png`, `c17_x_ficha.png`.

## Rodada 18 — olho restaurado e TRAVADO (dono, 20/11, mandando a 1ª imagem da r17: "Esse olho estava perfeito, tirou ele")

Na r17b/r17c eu tinha levado o olho para a quina do rosto, trocado o amarelo (rampa `iris`), pintado a ponta de prata
da viseira até o bico e escurecido o topo do bico. O dono aprovou o olho da 1ª montagem da r17 e mandou voltar.
Restaurado o rosto EXATAMENTE como na imagem dele (conferido: 0 pixels de diferença no render de frente):
`ROSTO_F` linhas dos olhos "kypyccypyk" / "CoyoccoyoC" na rampa `olho`, `ROSTO_L` "kkcGGcc.." / "kccGGcc.." /
"cccGGcC..", meio do rosto creme, topo do bico em ouro 1. Scripts da c17 em `../bak/c17/`.
**OLHO APROVADO: não mexer.** Cópia travada dos scripts em `../bak/c18_OLHO_APROVADO/`.

c18: 74 cubos, 26 ossos, 42 cores, altura 52,1 (escala no mod 32/52,1), pés no chão (0,00 e −0,13).
`../pirococo_c18.bbmodel`, `../saida/`. Pranchas `c18_rosto.png`, `c18_x_ficha.png`.

## No mod (dono, 20/11: "Coloque no minecraft")

Os 4 arquivos de `../saida/` (c18) copiados para `galetocraft/src/main/resources/assets/galetocraft/` e
`PirococoRenderer.java` com ESCALA = 32/52,1 (folga 1,3 mantida). Os arquivos que estavam no mod (v8/B2 do outro
chat) e o renderer antigo estão em `../bak/mod_antes_c18/`. O código só usa `animation.pirococo.idle` e `.walk`
(existem); sem ossos `_brilho`, a camada de brilho usa o glowmask inteiro (só os texels da rampa `chama` são opacos).
Teste: `$env:GALETO_GALERIA='pirococo,cocorrego'; .\gradlew.bat runClientGameTest --offline`, autorizado pelo dono.
- Teste no jogo (20/11, 22:33, autorizado): BUILD SUCCESSFUL em 2 min 46 s, sem erro de modelo ou animação. 2 blocos de
  altura ao lado do Cocórrego; recortes das penas certos; à noite só as chamas das gotas brilham. Fotos em
  `no_jogo_c18/` e a prancha `c18_no_jogo.png`. Falta o veredito do dono.

## Rodada 19 / 19b — elmo, cabelo e armadura com o revisor (dono, 20/11: "da para caprichar mais em algumas parte, principalmente elmo e cabelo, a armadura no geral, use o revisor para te ajudar")

Rosto, olho, corpo, asas, pernas e cauda NÃO mexidos. Revisor (subagente mais barato) com a prancha
`c18_para_revisor.png` (ficha × modelo por parte); 2ª passada com `r19_para_revisor.png`.
- Elmo: aro de prata com brilho em cima e sombra embaixo; calota de 8 → 5 de largura (lia "chapéu chato"), na r19b
  com faixa roxa no meio e prata dos lados; chifres em FOICE (base 3 × 6 × 2 abrindo 22°, ponta 2 × 5 × 2 voltando
  58°), sombreados fora claro / dentro cobre, ponta afinando para 1 px nas 2 linhas de cima (r19b).
- Crista: desenhada à mão em 2 planos cruzados (10 × 8 de perfil, 9 × 8 de frente), 3 chamas cheias em vermelho vivo
  sobre uma massa 2 × 2 × 5 (antes eram pontos soltos escuros).
- Cabelo: nuca lisa em 2 tons com mechas largas de 4 e 1 linha escura entre elas (antes "parede de listras"), topo e
  cantos recortados; na r19b os 2 cantos de baixo atrás recortados (borda ondulada); mechas laterais e o sino de
  costas no mesmo desenho.
- Armadura: gola em V com barras de 5 e prata nas 2 bordas; ombreira com 2º degrau por cima (folha roxa 5 × 1 × 8
  com aro de prata, cantos recortados na r19b); faixa das costas em ARCO; cones em sino 3 × 3 × 3.
- Notas do revisor (c18 → r19): Elmo 6 → 6,5, Chifres 4 → 5, Crista 4 → 6, Cabelo 4,5 → 5, Gola 6,5 → 7,
  Ombreiras 6 → 6,5, Faixa + cones 5,5 → 6; nada piorou. Sugestões recusadas por contrariar a ficha: plano do
  cabelo com 22 de largura, ponta da ombreira para cima, cones mais juntos.

r19b: 76 cubos, 26 ossos, 40 cores, 128 × 128; altura 53,1 (a crista nova subiu 1 u: ao pôr no mod, ESCALA =
32/53,1); pés no chão (idle 0,00, walk −0,13). `../pirococo_r19b.bbmodel`, `../saida/` (o mod continua com a c18).
Prancha para o dono: `r19b_antes_agora.png` (ficha | c18 | r19b).

## Rodada 20 — elmo, chifres, crista e cabelo pela ficha (dono, 20/11: "Continuar ajustando")

Revisor na r19b (`r19b_antes_agora.png`): Elmo 6, Chifres 5, Crista 5,5, Cabelo 5, Gola 7, Ombreiras 6,5, Faixa 6.
Conferido na ficha antes de aceitar cada ponto. Rosto, olho, corpo, asas, pernas, cauda e armadura sem mudança.
- Elmo: a r19b (prata dos lados da calota, sugestão do revisor) contrariava a ficha, onde o ALTO do elmo é a cúpula
  roxa. Calota 7 × 2 × 7 toda roxa; a placa em losango (agora 4 × 4 girado 45° = 5,7 de largura, deitada 12° em vez
  de 32°) fica NA FRENTE do aro: de frente é a gema roxa do meio do elmo, com a prata dos lados, como na ficha. Com
  32° a metade de cima dela sumia dentro do aro e sobrava um "V" pequeno entre os olhos.
- Chifres: base deitada 28° para trás e abrindo 20°; a ponta num osso filho (`chifre_<l>_p`) voltando 18° para a
  frente e 58° para dentro: crescente de frente E de lado (de lado a r19b era uma vara reta).
- Crista de perfil redesenhada (2 línguas largas + 1 curta deitando para trás). ACHADO: os planos de perfil pintados
  com `desenho().pintor()` saíam espelhados de um lado (a face east tem a frente em i = w − 1): agora o pintor usa
  `col(f, i, w)` (coluna 0 = frente nos 2 lados). Vale para todo plano de perfil desenhado à mão.
- Cabelo de costas: 22 × 11 em sino (meia-largura 6 → 10 → 7), 5 mechas em leque, as 2 pontas de fora virando para
  cima e 3 pontas embaixo. Cabelo de perfil: 12 × 11, 3 mechas largas escorrendo para trás (4 finas liam "dedos").
r20: 76 cubos, 28 ossos (2 novos: pontas dos chifres), 40 cores; pés no chão (0,00 e −0,13).
Prancha `r20_antes_agora.png` (ficha | r19b | r20).
- 2ª passada do revisor (r19b → r20): Elmo 6 → 7, Chifres 5 → 5,5, Crista 5,5 → 5,5, Cabelo 5 → 5,5,
  Faixa 6 → 6,5; nada piorou. Recusados por contrariar a ficha: juba de costas em 3 lóbulos separados (na ficha é uma
  massa só com as pontas virando), aro de prata descendo pelas têmporas (o aro já encosta na base dos chifres).
- r20b: juba de perfil em LEQUE (14 de altura: na nuca tem a altura dela, atrás a ponta de cima sobe e a de baixo
  desce; com 11 lia "bloco retangular"); chifres abrindo 27° (eram 20°, liam paralelos) e a ponta voltando 66°.
  Testada uma base de crista 3 × 3 × 6 contra os "pelinhos" de 3/4: virou caixa vermelha na frente das chamas, voltou
  a 2 × 2 × 5.
r20b: 76 cubos, 28 ossos, 40 cores, altura 53,1 (no mod: ESCALA 32/53,1), pés no chão (0,00 e −0,13).
`../pirococo_r20b.bbmodel`, `../saida/` (o mod continua com a c18), scripts em `../bak/r20/` (antes do r20b) e o
atual em `../blockbench/`. Pranchas `r20b_antes_agora.png` (ficha | r19b | r20b) e `r20b_corpo.png`.

## No mod: r20b (dono, 20/11: "Sim, testar no jogo")

Os 4 arquivos de `../saida/` (r20b) copiados para `galetocraft/src/main/resources/assets/galetocraft/` e
`PirococoRenderer.java` com ESCALA = 32/53,1. A c18 que estava no mod (e o renderer dela) ficou em
`../bak/mod_c18_antes_r20b/`. Teste no jogo (23:03, autorizado): BUILD SUCCESSFUL em 2 min 1 s, sem erro de modelo
ou animação (só os avisos de sempre: filtro anisotrópico e Realms). Fotos em `no_jogo_r20b/`, prancha
`r20b_no_jogo.png`. Visto de perto: a borda de prata da folha de cima da ombreira aparece como um fio branco
serrilhado (cantos recortados de 1 px); de longe não aparece. Falta o veredito do dono.

## Rodada 21 — armadura e mechas da frente (dono, 20/11, depois do teste no jogo da r20b: "Continue ajustando")

Modo econômico: só closes da parte mudada; prancha candidata e revisor 1 vez no fim.
- Ombreiras: a folha de cima (5 × 1 × 8) virou placa ROXA inteira (topo e lados roxos, sem aro próprio, só os 4
  cantos de 1 px recortados); a prata fica como a borda de 1 px da concha de baixo — prata por fora, lilás por
  dentro, como na ficha. No jogo a borda de prata da folha com os cantos recortados virava um fio branco serrilhado.
- Faixa das costas: arco 13 × 5 (era 11 × 4) em 2 degraus (3 px e 1 px), em z 4,5–6,5 (0,5 atrás das penas das
  costas, sem face coincidente) e na frente das pontas da juba — com a juba nova ela sumia.
- Mechas da frente (6 × 9): 1 mecha larga com a linha da de dentro e a ponta de fora solta subindo (as listras
  diagonais liam "espetos").
r21: 76 cubos, 28 ossos, 40 cores, altura 53,1, pés no chão (0,00 e −0,13). `../pirococo_r21.bbmodel`, `../saida/`
(o mod está com a r20b), scripts em `../bak/r21/`. Prancha `r21_antes_agora.png` (ficha | r20b | r21).
- Revisor na candidata (r20 → r21): Elmo 7, Chifres 5,5, Crista 5,5, Cabelo 5,5 → 6, Gola 7, Ombreiras 6,5 → 7
  (o fio branco sumiu), Faixa + cones 6,5 → 6 ("arco maior mais difuso com a juba; cones pequenos"). Mantido o arco
  novo: na ficha o arco aparece inteiro embaixo da juba, o que a r21 faz mais que a r20b. Restam, para o revisor:
  cones pequenos, chifres e crista ainda "retos" (curva de foice e leque para trás), cabelo sem ondas.
  Teto de 5 rodadas do modo econômico atingido neste pedido (r19, r19b, r20, r20b, r21): parado para o dono decidir.

## Rodada 22 — 3 opções de chifres e crista (dono, 20/11: "Faça", sobre mostrar opções lado a lado)

Em `parte_cabeca.js`, escolhidas por `window.KIT = { chifre, crista }` antes do `RECARREGAR` (sem KIT = r21 intacta):
- 1 · RECORTE `{ chifre: "planos", crista: "planos2" }`: chifre desenhado em 2 planos cruzados (frente 7 × 11 em
  meia-lua; lado 8 × 11 abrindo para trás com a ponta voltando), crista em planos com chamas mais largas e 10 de altura.
- 2 · BLOCOS `{ chifre: "blocos2", crista: "blocos" }`: chifre em 2 blocos de 2 (base abrindo 32°, ponta de 6 voltando
  80°), crista em 3 chamas maciças (2 × 8 × 3 a 35° e 2 × 6 × 3 a 28° abrindo 24°), ponta afinando para trás.
- 3 · MISTO `{ chifre: "planos", crista: "blocos" }`.
Leitura minha: de frente o chifre desenhado (1 e 3) é o mais perto da ficha; de lado e de 3/4 ele vira um fio de
ouro (plano sem espessura). A crista em blocos (2 e 3) tem volume de todo ângulo e de lado varre para trás como na
ficha, mas de frente fica mais baixa que a da ficha. Prancha `r22_opcoes_chifre_crista.png`. Esperando a escolha.
- ESCOLHA DO DONO (20/11): "Opção 3 (misto)". Fixada como padrão do KIT em `parte_cabeca.js` (chifre "planos" +
  crista "blocos"; `window.KIT = {}` reconstrói a r21). r22: 77 cubos, 29 ossos, 41 cores, altura 52,2 (a crista em
  blocos deitada ficou ~1 u mais baixa: ao pôr no mod, ESCALA = 32/52,2), pés no chão (0,00 e −0,13).
  `../pirococo_r22.bbmodel`, `../saida/`, scripts em `../bak/r22/`, vistas `r22_corpo.png`. O mod está com a r20b.

## No mod: r22 (dono, 20/11: "Sim, testar no jogo")

Os 4 arquivos de `../saida/` (r22) no mod e `PirococoRenderer.java` com ESCALA = 32/52,2. A r20b (e o renderer
dela) em `../bak/mod_r20b_antes_r22/`. Teste no jogo autorizado: BUILD SUCCESSFUL em 1 min 22 s, sem erro de modelo
ou animação. Fotos `no_jogo_r22/`, prancha `r22_no_jogo.png`. Visto no jogo: de frente os chifres são meias-luas
de ouro; de lado, de costas e de perto o plano de lado do chifre aparece como um fio fino (plano sem espessura);
a crista em blocos tem volume de todo ângulo. Falta o veredito do dono.

## APROVADA E OFICIAL (dono, 20/11/2026)

"Está completamente aprovado, resultado ficou excelente! Qualquer outra versão do Pirococó pode ser excluída!"
A r22 virou `modelos/pirococo/oficial/` (ver `LEIA-ME.md`). Mandados para a Lixeira do Windows: tudo o que havia em
`modelos/pirococo/` além desta pasta (a r57 e as pastas `anterior_*`, v4–v9 do outro chat, `v10/` com as rodadas
c1–r21 e os `bak/`, `revisao/`, `voxel/`, `blockout/`, `salvo_r46/`, `salvo_r49/`, `antigo/` e os .bbmodel soltos)
e os geradores antigos de `ferramentas/` (`pirococo.py` … `pirococo7.py`, `pirococo5_detalhado.py`,
`blockout_pirococo.py`, `exportar_geckolib.py`, `especies/pirococo.py`). As fichas de `modelos/referencias/` e as
fotos de `modelos/fotos_jogo/` ficaram. Nada commitado.
