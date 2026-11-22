# Cocórak #004 — v20 (ficha nova, 22/11/2026)

Ficha: `modelos/referencias/004_cocorak_ficha_galetario_v2.png` (galo colossal REDONDO, asas fechadas, cauda listrada
de roxo, máscara roxa, peitilho creme, coxas felpudas). Recortes das vistas em `referencia/`.

Pedido do dono: "Tente novamente com tudo que aprendeu em todos os estudos [...] haja como um designer sênior
especialista em modelagem cobblemon". Regras aplicadas:
- **tudo no Blockbench** (construção, pintura, idle, vistas, comparação com a ficha via `compare_reference`, medidas);
- **partes separadas**: um script e um projeto por parte (`partes/*.bbmodel`), pivô na junta, unidas só no fim;
- **geometria aberta**: asas em T no arquivo, o `idle` fecha (88°);
- escala: 3,5 blocos, altura 64 u (densidade 1,14; crista até ~70);
- paleta amostrada nas 8 bolinhas da ficha (rampas `k*` no `lib.js`);
- rosto pela receita (máscara roxa + creme + moldura; pupila do lado de fora; sobrancelha baixa por dentro; barbela
  em 2 lóbulos dos lados);
- Estudo 5: 49 % de planos; comparação de silhueta contra a ficha.

Montagem (Blockbench, `blockbench/`): `sessao.js` → `RECARREGAR(['tinta','corpo','cabeca','gola','asas','cauda',
'pernas','nomes'])` → template 16 → `MOSTRAR()` → idle (asas ∓88° em z + respiração 2 s + cabeça/crista/cauda com
atraso de 30° por elo). 86 cubos, 42 planos. `cocorak_v20_esboco.bbmodel`.

Comparação com a ficha (`compare_reference`, idle, tolerância 8): **frente IoU 0,76**, **perfil IoU 0,73**.
Caminho: 0,67 → 0,75 → 0,72 → 0,74 → 0,76 (frente); 0,70 → 0,64 → 0,70 → 0,73 (perfil). O que mudou em cada passo:
asas grossas e rentes ao peito (liam tábua), ovo largo EMBAIXO (barriga de y 14–28), coxas mais finas, pés abertos,
cauda do tamanho do corpo dobrando por cima das costas, lóbulos da crista mais baixos (subiam a 73).
Desvios que ficam: crista ~20 % estreita de frente, coxas +18 %, pés −30 % (as garras da ficha são grandes).

Capturas (todas do Blockbench) em `revisao/v20_*.png`. **Esboço aguardando o "segue" do dono** (pintura depois).

## v20 i — cabeça maior (22/11)

Dono: "a cabeça dele me parece pequena e dá pra enxergar ela muito bem" (lida como: pequena e escondida na gola).
Ficha: o rosto tem ~16 × 13. Só a parte da cabeça (e o anel da gola) mudou:
- crânio 13 × 11 × 12 → **16 × 13 × 14**, 2 u mais alto (y 42–55) e 2 u mais à frente; olho 3 × 2 → 4 × 2; bico 5 × 4 × 6;
  barbela 3 × 5; pescoço acompanha;
- anel de cima da gola abre 72° na frente (rosto e bochechas à mostra), menor (rx 9,5, penas de 8);
- crista: os 2 lóbulos laterais CRUZAVAM o centro (giro com o sinal trocado, já desde a v20 h); agora abrem para fora a
  12° e ficam mais baixos, e a massa do meio é a mais alta (como na ficha). Topo em ~66.
Comparação (Blockbench, idle): frente IoU 0,75; perfil 0,73. Capturas `revisao/v20i_*.png`. Aguardando o dono.

## Pintura (22/11) — dono: "Está boa prossiga para a pintura"

Pincéis novos em `parte_tinta.js`: `K.penas` (fileiras de mechas pontudas desencontradas, volume pelo y do mundo:
claro em cima, escuro embaixo, costas mais escuras, base +1,4), `K.mecha`, `K.escamas` (anéis nas pernas), `K.marca`
(marca roxa com borda dura). Aplicados por parte: corpo (redemoinho roxo com borda), peitilho (mechas creme com divisa),
asas (fileiras ao longo do comprimento, redemoinho), cauda (faixas diagonais com borda), coxas, pernas, garras
(ponta clara), rosto (máscara roxa 16 × 13 com borda escura, olho 4 × 2 com a pupila de fora, crista com volume).
1ª passada lia CORTIÇA (pontilhado no corpo todo, mechas de 5 u): tom-base com pontilhado só na passagem e ponta/sombra
±1 tom inteiro, mechas de 7 u. 27 cores (Cobblemon: mediana 24). Exportado pelo Blockbench em `saida/`
(geo, animação, png); `cocorak_v20_pintado.bbmodel`. Capturas `revisao/v20p_*.png`. Não está no mod.

## v21 — revisor + críticas do dono (22/11)

Dono: "estou vendo muitos blocos empilhados, asas sem ligação ao corpo e pintura confusa principalmente no rosto e a
cauda está sem forma"; pediu o revisor. Revisor (sonnet, régua dura) na v20 pintada: rosto 4 · crista 5 · corpo 3 ·
gola/peitilho 4 · asas 3 · cauda 4 · pernas 5 · pintura 4 · **geral 4**; concordou com as 4 críticas.
Medido no Blockbench: vão de 3–8 u entre o ombro (corpo ±16, gola ±11) e a asa (x 19); degraus de 5 e 3 u no corpo
e de até 8 u na cauda.
Sugestões testadas contra a ficha antes de aplicar (régua "a ficha manda"): a sobrancelha creme EXISTE na ficha
("OLHAR"), não removida — virou pintura; coxas NÃO engrossadas (a medida diz +18 % largas).
Aplicado, parte por parte (`historico/v20p_*` guarda a versão anterior):
- corpo: OVO = núcleo 36 × 26 × 30 + abaulamentos de 1 degrau nas faces (lados 40, frente/trás 36, tampa, fundo),
  todos na mesma altura — sem pilha;
- asas: pivô NA lateral (x 18), cobertura 5 + bojo 2, redemoinho maior;
- cauda: corrente de 3 elos girados (−15°, −5°, +35°): sobe e dobra para a frente; 1 faixa roxa por elo (ficam curvas);
- rosto: máscara roxa contornando o olho por fora e descendo pela bochecha, sobrancelha creme PINTADA (sai o cubo
  cinza), pupila em fenda vertical; crista: massa do meio maior e inclinada para trás;
- peito: juba em 5 mechas creme pontudas (no lugar do painel liso); pernas: canela 9, pé 12, garras 3.
Comparação: frente IoU 0,75 → **0,78**; perfil 0,73 → 0,71. `cocorak_v21.bbmodel`, capturas `revisao/v21_*.png`.

## v22 — as 6 sugestões do revisor (22/11)

Revisor na v21: geral 4 → 5,5 (rosto 6, corpo 5, cauda 5, asas 4). Dono: "Siga as sugestões dele". Aplicado, parte por
parte (`historico/v21_*` guarda a anterior):
1. corpo arredondado em degraus de 2 u (núcleo 32 × 28 × 28 + barriga 40 embaixo + flanco 36 + frente/trás 36 → 32 +
   tampa e fundo);
2. cauda: base 18 → meio 22 → alto 14 → ponta 6 + lâmina em foice (plano), franja 4 u. O 24 → 18 → 10 do revisor virou
   PIRÂMIDE de costas (o zigurate já reprovado); a ficha de costas é um OVAL listrado, mais largo no meio;
3. asas: rêmiges de 10 com pontas em V de 4 u; redemoinho com traço de 2 px;
4. crista em 3 lâminas inclinadas para trás (−20°, −35°, −50°);
5. redemoinho do peito engrossado (dilatação de 1 px);
6. juba: 6 mechas creme claras de 5 u + 2 tufos nas bochechas.
Comparação: frente 0,78; perfil 0,71. `cocorak_v22.bbmodel`, capturas `revisao/v22_*.png`.

## v23 — 5 sugestões da 3ª revisão (22/11)

Revisor na v22: geral 6 (rosto 6, crista 5,5, corpo 5,5, gola 5,5, asas 4,5, cauda 5, pernas 5, pintura 5,5); aprovou
a cauda em oval de costas. Dono: "Siga com ele, está indo perfeitamente bem". Aplicado (`historico/v22_*`):
1. cauda: elos sobrepostos 4 u, degradê único da cauda inteira (y 15–66), meio com 26 de fundo, franja de 5 u;
2. corpo: barriga caída para a frente embaixo (26 × 14 × 6, 2 u além do peito; a 1ª tentativa, baixa e funda, lia
   "gaveta") e costas recuadas 4 u no alto (rampa para a cauda);
3. asas em gota: cobertura plena até 13 + ponta estreita de 5; 3 penas longas na borda de trás abertas em leque;
4. crista: 3 lâminas em leque de frente (±8°) + 2 pontas vermelhas escuras para os lados;
5. luz: amplitude do corpo 1,5 → 2,4 tons, topo da asa mais claro.
Comparação: frente 0,77; perfil 0,71. `cocorak_v23.bbmodel`, capturas `revisao/v23_*.png`.

## v24 — cauda e crista (4ª revisão, 22/11)

Revisor na v23: geral 6,3 (rosto 6, crista 5,5, corpo 6, gola 5,5, asas 5, cauda 5,5, pernas 5, pintura 6); "ainda
não" para o teste no jogo: antes, a cauda (maior e curvando sobre as costas) e a crista. Aplicado:
- cauda: último elo dobrando +55° (era +35°) e 22 de fundo — a curva cheia sobre as costas; franja 5 u. A sugestão de
  SUBIR o topo para y ≈ 70 foi testada e desfeita: de frente a cauda aparecia por cima da cabeça (a ficha de frente não
  mostra) e as duas comparações caíram (frente 0,77 → 0,74; perfil 0,71 → 0,67);
- crista: lâminas +3 u para cima e 6 de fundo (mais longas para trás), pontas laterais maiores e mais abertas (±45°);
- coxas 2 u mais estreitas (revisor e medida concordam).
Comparação: frente 0,77; perfil 0,70. `cocorak_v24.bbmodel`, capturas `revisao/v24_*.png`.

## Teste no jogo da v24 (22/11, pedido do dono: "Abra o jogo, depois siga com o revisor")

Exportado do Blockbench para o mod (geo, animação idle + walk, textura, glowmask vazia). `ModEntidades.COCORAK`
registrado para o teste (1,65 × 3,5 blocos, atributos provisórios) e escala de desenho 56/64 em `GaletocraftClient`.
`GALETO_GALERIA=cocorak ./gradlew runClientGameTest`: prints em `revisao/no_jogo/` (dia, noite, todos).
- Lê ave grande de frente; idle fecha as asas certo; escala 3,5 blocos ao lado do Pirococó.
- O teste mostrou 2 coisas fora do modelo:
  1. a tela "Escolha seu primeiro galeto" abre ao entrar e cobria os prints → a galeria fecha a tela antes de cada print
     e tira um print dela (`tela_inicial`);
  2. NAS TELAS o Cocórak aparecia de asas ABERTAS (em T): o galeto das telas não vive no mundo, o `tickCount` dele não
     anda e o GeckoLib 5 tira o tempo da animação do `ageInTicks` (= tickCount) — a animação nunca saía do início.
     Corrigido em `TelaBase.andarRelogio()`: o galeto da tela anda com o relógio do mundo (vale para todas as espécies).
- Correção conferida no 2º print (`tela_inicial`): o Cocórak aparece de asas fechadas na escolha do primeiro galeto.
- O Cocórak registrado também entra como opção em "Escolha seu primeiro galeto" (fica só enquanto durar o teste).

## v25 — 5ª revisão, com os prints do jogo (22/11)

Revisor na v24 vista NO JOGO: geral 6,2 (rosto 6, crista 5,5, corpo 6, gola 5,5, asas 4,5, cauda 5, pernas 5,
pintura 6). Lê ave e lê grande, não lê colosso; no jogo as asas da cor do corpo viram "ombro", a cauda lê pilha de
tijolos com faixas retas, a crista some de longe e as pernas quase não aparecem. As 4 sugestões conferidas com a ficha
(perfil: redemoinhos curvos na cauda; costas: faixas em arco; frente: canela ~7 u à mostra; crista escura na raiz) e
aplicadas, só pintura e 1 ajuste de franja (nenhuma peça nova):
1. asas: degradê pelo mundo do ombro à ponta (contínuo nas 3 caixas), topo 1 tom mais claro que o corpo, beira de trás
   e de baixo +1 tom, 1 px de sombra (tom 4) na fileira que encosta no flanco;
2. cauda: mechas longas 12 × 5; de lado, redemoinho tribal em gancho (traço 2–4 u, borda dura) no lugar da faixa
   reta; de trás/da frente, faixa em arco (sobe 1,5 no meio);
3. pernas: franja da coxa sobe 2 (y 10–14): canela à mostra 5,5 → 7,5 u (ficha ~7); anéis das escamas mais fortes;
4. crista: lâminas do vermelho escuro (raiz) ao vivo (ponta) + 1 px claro em cima; lóbulos com a mesma rampa.
Comparação: frente 0,767 → 0,782; perfil 0,698 (igual). `cocorak_v25.bbmodel`, capturas `revisao/v25_*.png`,
partes atualizadas em `partes/` (asas, cauda, pernas, cabeca). 5ª rodada = teto do modo econômico: para no dono.

## v26 — asas (6ª revisão; dono: "foco maior nas asas, por minha conta", 22/11)

Revisor na v25: geral 6,4 (asas 4,5 → 5, cauda 5,3, pernas 5,3, pintura 6,3; o resto igual). Confirmou o diagnóstico:
de lado a asa era um RETÂNGULO 27 × 20 colado no flanco e de frente duas tábuas; na ficha (perfil e 3/4) a asa
fechada é uma GOTA, larga no ombro, afinando para trás/baixo, em 3 camadas de penas, com o redemoinho em diagonal.
Aplicado (`parte_asas.js` reescrita; histórico em `historico/v25_parte_asas.js`):
- núcleo em gota de lado, em 3 trechos ao longo do comprimento com a beira de trás reta e a da frente recuando:
  cobertura 9 × 3,5 × 22 (z −14) ▸ meio 5 × 3,5 × 18 (z −10) ▸ ponta 4 × 3,5 × 13 (z −5) + bojo 12 × 1,5 × 16;
  grossura de frente 7 → 5 e pivô x 18 → 17;
- 3 camadas de penas em plano por cima (coberteiras pontas de 3, secundárias de 4, rêmiges de 5 saindo 5 u abaixo do
  núcleo), cada uma 3–5 u mais para baixo e para trás; contorno com 1 px escuro, sombra de 1 px sob a beira da camada
  de cima, pontas claras; 3 penas longas em leque ±8° (as rêmiges maiores);
- redemoinho em DIAGONAL contínuo pelas camadas: gancho de ~7 × 7 no alto perto do ombro-frente, traço afinando
  (3 → 1 px) até a ponta atrás;
- idle/walk: fecha a 84°/82° (era 88°/86°: a base abre ~2 u, como os tufos da ficha de frente) e varre a asa 12° para
  trás (giro em y antes do fechamento: a ponta termina atrás da vertical do ombro).
ACHADO: a lib espelha o x (x do script = −x do Blockbench) e na face de cima o u cresce com o x do Blockbench; o
texel i de uma face up/down fica em x = de + (w − 1 − i). Até a v25 o degradê e o redemoinho da asa estavam espelhados
em cada caixa (o redemoinho "picava" entre peças). Vale para qualquer pintura pelo mundo em faces up/down/south.
Não aplicado (foco nas asas): crista +2 u e franja da cauda +2 u (a v24 já mostrou que 6 u espetava acima da crista).
Comparação: frente 0,786; perfil 0,698 (a asa fica dentro do contorno de lado). `cocorak_v26.bbmodel`, capturas
`revisao/v26_*.png`, `partes/asas.bbmodel` atualizada.

## Ciclo até nota 8 (dono, 22/11: "continue seguindo com o revisor [...] prossiga até a nota 8 em tudo")

Regra de cada rodada: revisor → cada sugestão testada contra a ficha e pela comparação (frente/perfil não podem cair)
→ export → print no jogo → imagem para o dono.

### v27 (revisor na v26: geral 6,6; asas 5 → 6, pintura 6,6; o resto igual)
Aplicado:
- crista em foice: lâminas 13/17/14 a −32/−50/−66° (varrem sobre a nuca), cada uma base 5 (60%) + ponta 3 × 4;
- corpo: chanfro de baixo no perfil (frente/trás do corpo sobem 2: o perfil estava 28% largo demais em y 8–16);
- pés 12 → 14 de largura, garras 3,5 × 3, 3 anéis escuros de 1 px na canela.
Testado e desfeito: cauda mais funda (meio 30, alto 26 e centros +3/+5 para trás). O alto SUBIU com o giro de 55° (franja
a y 76, acima da crista: de frente a cauda por cima da cabeça, frente 0,786 → 0,732); só o meio deixava o perfil
comprido demais (proporção 1,09 × 1,00; perfil 0,698 → 0,681).
Recusado pela ficha: subir o corpo mais 2 (canela já 7,5 u; ficha ~7), dedos "±25°" (já são ±42°), estreitar os ombros
(de frente quem faz o contorno ali é a asa; a faixa já bate com a ficha).
Comparação: frente 0,786 → 0,793; perfil 0,698 → 0,710.

### v28 (revisor na v27: geral 6,8; crista 6, corpo 6,2, pernas 5,8; o resto igual)
Aplicado:
- rosto pela ficha de FRENTE e 3/4: cabeça inteira CREME (topo e lados; o dourado é do corpo) e a faixa roxa em cunha
  DESCENDO do canto de fora do olho pela bochecha para trás. O revisor pediu um "V subindo para a testa": a ficha não
  mostra — a faixa desce (recusado nesse ponto);
- corpo: barriga arredonda embaixo (lados y 12 → 15): de frente a faixa de baixo foi de +10% para +6%;
- juba: mechas vizinhas alternam 1 tom (contraste);
- cauda: a franja de trás do elo do meio abaula até 9 u no meio da altura (arco convexo da ficha de perfil).
Testado e desfeito: cortar 4 u do canto de trás da base da cauda (perfil 0,710 → 0,703).
Não feito: foice do topo para a frente (o vão entre crista e cauda já é pequeno: lâmina de trás em z 8, foice em z 6).
Comparação: frente 0,793; perfil 0,710 → 0,715.

### v29 (revisor na v28: geral 6,9; rosto 6,5, corpo 6,4, gola 5,7, cauda 5,5; concordou com o "V" que desce)
Aplicado:
- rosto: MANCHA roxa larga logo abaixo do olho (1 px de creme entre os dois), ligada à faixa que desce (recorte
  "OLHAR"); pena creme em ponta (plano 3 × 7) sobre cada sobrancelha, para trás;
- crista: lóbulos laterais abrem 12° → 30° (de frente a crista abre para os lados);
- juba: mechas +2 (12/15/17);
- cauda: a ponta do topo dobra +20° para a frente; dentes da franja alternam 3 e 5 u.
Testado e desfeito: abaular a franja do elo de cima (topo a y 73; crista 68); tufos creme sobre os ombros (de frente
saíam como duas MÃOS brancas; faixa dos ombros +18%; frente 0,793 → 0,780).
Comparação: frente 0,794; perfil 0,722.

### v30 (revisor na v29: geral 7,0; rosto 7, crista 6,2, gola 6, cauda 5,7, pintura 6,9; concordou com os 2 desfeitos)
Aplicado:
- cauda: a franja de trás da BASE também abaula (3 u; o vazio embaixo no perfil); traços roxos +1 u de grossura;
- crista: lâmina da frente 3 u para a frente (sobre a testa), a de trás 14 → 12;
- asas: rêmiges 3 u mais para trás (z até 14); pontas das camadas em CREME claro; camadas separadas por 0,6 tom.
Testado e desfeito: canela 8° para fora (pernas arqueadas, pés além da largura da ficha; frente 0,794 → 0,787).
Comparação: frente 0,794; perfil 0,720 (0,722 na v29: oscilação; as faixas ficaram iguais ou melhores).

### v31 (revisor na v30: geral 7,1; asas 6,3, crista 6,3, cauda 5,8, pintura 7; avisou do PLATÔ de silhueta: daqui
para a frente o ganho é pintura e luz)
Aplicado (só pintura + 1 chanfro):
- cauda: borda CLARA de 3 px no arco de fora de cada elo (lados) e 2 px de sombra para dentro (detalhe "CAUDA");
- crista: 1 px vermelho escuro nas beiras de cada lâmina (lâminas distintas);
- canela: linha escura a cada 2 px (placas); garras mais claras, ponta dourada viva;
- marcas roxas (peito, asas, cauda): contorno 1 tom mais escuro;
- corpo: as quinas de trás do núcleo recuam 3 (z 13 → 10; o meio das costas segue no corpo_frente).
Comparação: frente 0,794; perfil 0,721.

### v32 (revisor na v31: geral 7,2; crista 6,6, corpo 6,5, cauda 6, pernas 6, pintura 7,2)
Só pintura:
- cauda: riscas finas das penas saindo da base e abrindo em leque (detalhe "CAUDA");
- rosto: tufos creme claros com contorno na bochecha, atrás da faixa roxa ("OLHAR");
- peito: 2 px de sombra logo abaixo da ponta de cada mecha da juba;
- asas: traço do redemoinho com 3 px.
Recusado pela ficha: "arcos em U" (escamas) no corpo — a ficha desenha o corpo em MECHAS pontudas, não em escamas.
Silhueta igual (frente 0,794; perfil 0,721).
PLATÔ (revisor, franco): só com pintura, cauda/corpo/pernas/asas param em ~7 (geral realista 7,3–7,5). Para 8 em tudo
seria preciso liberar GEOMETRIA: uma peça de leque redondo na cauda (dentro de y ≤ 68 e sem alongar o perfil) e a
coxa visível (a coxa do colosso da ficha fica escondida sob o corpo). Decisão levada ao dono.

### v33 — GEOMETRIA LIBERADA pelo dono ("Sim, mas salve esse modelo acima"; v32 guardada em `salvos/v32/`)
- COXAS grandes e à mostra (ficha de frente: o colosso senta nas coxas, como o Tyranitar): coxa 14 × 10 × 22
  (x 7–21, y 10–20) com franja felpuda de 4 u na frente, atrás, fora e dentro; pivô x 14. O corpo termina mais alto
  (núcleo y 9 → 15, frente 13 → 16, barriga 12 → 15; fundo da barriga entre as coxas y 12–15).
- LEQUE da cauda: 3 planos de lado (x −4,5 / 0 / 4,5) num osso próprio "leque" (mesmo balanço do osso "cauda"): oval
  z 9–49 × y 20–66 (centro z 29, y 43), dentes de 4/2,4 u alternados, beira clara, riscas em leque, 1 arco roxo no
  alto de trás. De frente/costas ficam de quina. Topo em y 66: com 69 o balanço do idle mostrava uma fatia acima da
  cabeça (frente 0,789); semi-eixo de trás 22 → 20 (o perfil ficava comprido, proporção 1,07).
Comparação: frente 0,794 → 0,795; perfil 0,721 → 0,729 (melhor passo: 0,740 com o leque até y 69, mas aparecia de frente).

### v34 (revisor na v33: geral 7,4; cauda 6 → 7, pernas 6,8, corpo 6,8, gola 6,5, rosto 7,3, asas 6,5, pintura 7,4)
Aplicado:
- coxa: franja de fora 4 → 2 u (quadril largo de frente), pintura no dourado do corpo, franjas de frente/trás mais claras;
- peito recua 2 (barriga caída z −21 → −19; vermelho no peito do perfil);
- nuca: a gola vai 3 u mais para trás e até y 46 (azul entre a cabeça e a cauda no perfil).
Testado e desfeito: crista mais longa (frente 16, meio 20): modelo mais alto, frente 0,795 → 0,782 e perfil caiu;
leque em FOLHA (base estreita, topo afilado para a frente): o alto do perfil perdeu largura (a ficha tem o alto da
cauda largo), perfil 0,729 → 0,726 — volta a oval (folha guardada em historico/v34_parte_cauda_folha.js).
Comparação: frente 0,796; perfil 0,734.

### v35 (revisor na v34: geral 7,4; corpo 7, pernas 7, gola 6,3 — "nuca cinza" —, pintura 7,2)
Só pintura (e 1 conserto):
- cauda: sem as riscas finas (liam "hieróglifo"; a ficha tem POUCAS faixas largas);
- nuca: creme quente em cima → dourado embaixo, 1 px de sombra na junção com a cabeça (lia placa cinza fria);
- redemoinho do peito INTEIRO entre a juba (y 28) e o fim da barriga (y 15): 22 × 13 (as coxas cortavam);
- juba: contorno de 1 px em cada mecha (`K.contorno`);
- CONSERTO: a barriga caída tinha a frente em z −19, o MESMO plano do peito (piscava no jogo) → z −20.
Comparação: frente 0,796; perfil 0,736.

### v36 (revisor na v35: geral 7,5; rosto 7,4, gola 6,8, pintura 7,3)
- cauda: tirado o arco roxo do leque (aparecia em PEDAÇOS curtos em volta das caixas); ficam os 3 redemoinhos longos dos
  elos; sombra de contato de 2 u onde o leque encontra o dorso;
- crista: lâmina do MEIO mais larga (5 → 7; ficha de frente), sem subir;
- redemoinho do peito inteiro e à mostra, mais largo (24 × 13). Testado o 20 × 16 com o alto por baixo da juba
  (revisor): a juba escondia o gancho e lia pedaço — desfeito.
Contagem (pergunta do dono): 123 peças = 57 blocos + 66 planos (corpo 8+0, gola 2+30, cabeça 6+6, crista 9+3,
asas 8+12, cauda 4+7, pernas 20+8).
Comparação: frente 0,796; perfil 0,736.

### v37 (revisor na v36: geral 7,4 — caiu: sem o arco roxo, o leque ficou "dourado liso", sem a identidade da ficha)
O revisor pediu 3 faixas roxas NO LEQUE a ≥ 4 px dos dentes; essa faixa do leque fica atrás das caixas da cauda (era por
isso que o arco aparecia em pedaços). Solução: o roxo da cauda fica nos 3 redemoinhos dos ELOS, agora LARGOS (5–6 px,
raio +0,8); a beira do leque fica dourada, como na ficha.
- peito: redemoinho 20 × 15 (y 29–14), traço ~4 px;
- asas: redemoinho com traço de 4 px e gancho ~9 px;
- pernas: franja de frente/trás da coxa em creme claro; canela mais escura.
Silhueta igual (frente 0,796; perfil 0,736).

### v38 (revisor na v37: geral 7,6 — a MELHOR até aqui; guardada em `salvos/v37/`. Corpo 7,2, asas 7, cauda 7,2,
pernas 7,3, pintura 7,5, rosto 7,4, gola 6,8, crista 6,8)
- cauda: tirada a borda clara de 3 px pintada em cada ELO (v31) — ela emoldurava as caixas ("tijolos atrás do leque");
  a beira clara fica só no leque;
- peito: sombra de 3 px sob as mechas da juba, mais escura embaixo;
- crista: lâminas da frente e de trás 5 → 6 de largura;
- rosto: topo da cabeça 1 tom mais claro que a juba; tufos da bochecha 2 px mais longos para a nuca.
Silhueta: frente 0,796; perfil 0,736.

### v39 (revisor na v38: geral 7,7 — superou a v37; crista 7, gola 7, rosto 7,5, cauda 7,3, corpo 7,3)
- flancos: "S" roxo de ~3 × 9 px na beira da FRENTE da asa fechada (de frente é o flanco que aparece; a ficha de frente
  tem marcas curvas nos dois flancos);
- asas: canto do ombro chanfrado 3 u (cobertura dividida em "ombro" 3 × 19 + resto 6 × 22; nada cresce);
- cauda: tampa de cima do elo do alto e da ponta clara como a beira do leque (lia quadrado);
- franjas (coxas) com dentes irregulares 2/4/3 px e 1 px de sombra na ponta; juba 11/14/19 (as do meio mais longas).
Comparação: frente 0,796; perfil 0,737. 125 peças.

### v40 (revisor na v39: geral 7,8 — a melhor; corpo 7,6, cauda 7,5, pernas 7,5, rosto 7,5, gola 7,2, asas 7,2, crista 7)
- cauda: os redemoinhos dos elos viram ANEL — roxo com contorno e MIOLO dourado claro de ~2 px no eixo (lia mancha);
- asas: o "S" do flanco só na face da frente da COBERTURA (d 3–9); passava por peças em profundidades diferentes e
  aparecia em pedaços no 3/4;
- rosto: 1 px de brilho no olho; bico em 2 tons com 1 px escuro na linha da boca;
- peito: sombra da juba em degradê de 3 tons.
Não feito: dobrar a ponta da crista 8° (precisaria de um osso por lâmina; a ponta é peça do mesmo giro).
Silhueta igual (frente 0,796; perfil 0,737).

### v41 (revisor na v40: 7,8 — empate com a v39: rosto 7,7, gola 7,4, asas 7,3 subiram; corpo 7,5 e cauda perderam peso)
- cauda: traço dos anéis ~6 px (raio +0,9) e miolo 1 px — a massa roxa da ficha volta, a espiral continua;
- flancos: o "S" volta à faixa da v39 (d 4–13) na cobertura E no meio (sem bojo/ombro, que davam os pedaços);
- crista: +6° para trás (−38/−56/−72), mesmos comprimentos e larguras;
- sombra entre as coxas no fundo da barriga.
Recusado pela ficha: dedos amarelos (a ficha tem dedos MARRONS; amarelas só as garras).
Comparação: frente 0,795; perfil 0,737.

### v42 (revisor na v41: geral 7,9 — a MELHOR, superou v39 e v40; guardada em `salvos/v41/`. Cauda 7,8, corpo 7,7,
rosto 7,7, pernas 7,6, gola 7,4, asas 7,3, crista 7,2, pintura 7,9)
- asas: borda de BAIXO da asa fechada (fim da ponta) em serra de 2/3 px com 2 px de sombra acima (lia painel reto);
- crista: luz por face (topo claro, frente média, lados escuros, base e beiras escuras);
- pés: a garra fica do tamanho (garra menor baixava as 2 comparações: frente 0,795 → 0,792, perfil 0,737 → 0,735,
  a ponta dá a largura do pé), mas a metade de trás é marrom como o dedo e só a ponta (~2,5 u) amarela;
- gola: penas dos anéis com tons alternados e contorno de 1 px.
Comparação: frente 0,795; perfil 0,737.

### RESULTADO — v42: PRIMEIRO 8 GERAL (22/11)
Revisor na v42: geral 8 (rosto 7,7, crista 7,5, corpo 7,7, gola 7,5, asas 7,5, cauda 7,8, pernas 7,8, pintura 8);
"superou a v41; o que sobra são ajustes de 0,2–0,3 por parte que já passam do ponto em que se vê no jogo; eu a
mostraria agora". Guardada em `salvos/v42/` (v32, v37 e v41 também guardadas). Caminho do ciclo:
v26 6,6 → v27 6,8 → v28 6,9 → v29 7,0 → v30 7,1 → v31 7,2 → [geometria liberada] v33 7,4 → v34 7,4 → v35 7,5 →
v36 7,4 → v37 7,6 → v38 7,7 → v39 7,8 → v40 7,8 → v41 7,9 → v42 8,0. Silhueta: frente 0,786 → 0,795; perfil 0,698 → 0,737.
Próximas sugestões dele (se o dono quiser 8 em cada parte): degradê único leque/elos; garra afilada; pontas de pena
na borda de baixo da cabeça; sombras de contato sob a asa e o peito.

### v43 ENXUTA — teste do dono ("faça um teste e salve essa versão"; a v42 segue guardada em `salvos/v42/`)
Pergunta do dono: "isso entra dentro da média do Cobblemon?" — 125 peças estava acima de 90% dos modelos deles
(mediana 57, p90 106; aves grandes/lendários 100–150; Tyranitar 87). Teste para chegar perto do Tyranitar:
- dedos + garras num PLANO só por dedo (como o Tyranitar): dedo marrom em placas, garra amarela afilando na ponta;
  dedo de trás em plano (pernas: 20 blocos → 6);
- anéis da gola com menos penas e mais largas (alta 12 × 7 → 10 × 9; baixa 16 × 10 → 10 × 14): 22 → 14 planos.
Resultado: 111 peças (45 blocos + 66 planos, 59% planos). Comparação: frente 0,795 → 0,790; perfil 0,737 → 0,733
(os dedos em plano dão menos largura ao pé e o do meio fica de quina de frente). Guardada em `salvos/v43_enxuta/`.

## NOVO CRITÉRIO (dono, 22/11): ADAPTAÇÃO LIMPA, NÃO CÓPIA
"Preferi a 42, mas ela não está limpa, tem muita coisa confundindo a atenção do jogador [...] quero uma adaptação
bonita, assim como é o caso do tyranitar [...] textura e pintura limpa, poucos planos [...] a silhueta não importa,
exclua ela [...] Foque em adaptar de uma forma harmônica e agradável visualmente ao jogador".
→ a comparação de silhueta (IoU) SAI como critério; vale harmonia e leitura no jogo.

### v44 LIMPA (da v42, com os pés da v42 — o dono preferiu a 42)
- pintura: `K.LIMPO` — sem as fileiras de mechas (ponta clara + sombra) em corpo, asas, cauda e coxas; zonas de cor com
  degradê suave, pontilhado só na passagem. Ficam as marcas de identidade: máscara roxa, redemoinho do peito, espirais
  da cauda e da asa, "S" dos flancos, crista;
- gola: anéis leves (14 penas largas) e juba em 4 mechas largas (eram 6);
- asas: sem a camada do meio e sem as 3 penas longas (2 camadas por asa);
- crista: lâminas inteiras (sem a ponta solta) e sem as 2 pontas laterais;
- cauda: sem as franjas das caixas e sem a foice (o leque faz a borda);
- coxas: franja só na frente e fora; cabeça sem as penas da sobrancelha (pintada).
Contagem: 125 → 92 peças (54 blocos + 38 planos) — Tyranitar 87. Guardada em `salvos/v44_limpa/`.

### v45 — PINTURA PELO ESTUDO 2 (dono: "aplique o estudo feito sobre a pintura do pixelmon nele")
Não existe estudo de pintura do Pixelmon; o estudo de pintura que temos é o Estudo 2 do COBBLEMON
(`estudos/cobblemon/estudo_2_pintura_ossos_animacao.md` §1 e §4.1) — foi o aplicado, sobre a v44 limpa:
- rampas novas (lib.js, prefixo k): base = cor da ficha 6 % mais escura e 7 % mais saturada (§4.1), passo de luz 5,8 %
  (era ~10 %), giro de matiz 4° por passo (luz → amarelo, sombra → vermelho/roxo), sombra um pouco menos saturada;
  amostra em `revisao/v45_rampas_antes_depois.png`;
- luz pintada FRACA (§1.1/§1.6): topo +1 tom, frente +1, lados 0, costas −1, base −1 (era +1,4–1,6: somava com a sombra
  do motor); degradê vertical de ~1,6 tom;
- sem contorno escuro automático nos planos (§1.3): juba e anéis da gola (`K.SEM_CONTORNO`), pontas das camadas da asa,
  franjas, beira do leque e beiras das lâminas da crista; o roxo das marcas com borda de só 1 passo;
- grão: fica o pontilhado só nas passagens de tom (o granulado aleatório lia "lixa" em 19/11).
Guardada em `salvos/v45_pintura/` (92 peças).

### v46 — a frente (dono: "de frente ele tá estranho, principalmente as asas ele de frente parece um bloco maciço")
Diagnóstico de frente: as asas fechadas ficavam DE QUINA (tiras finas coladas no corpo, não liam asa), a frente do
corpo era um painel chapado de uma cor, e as sombras sob a juba e entre as coxas liam barras laranja retas.
- asas: giro de 25° no eixo COMPRIDO da asa (rotação x no idle/walk: asa_d −25, asa_e +25; o x é aplicado antes do
  fechamento em z, então vira um giro em pé da asa fechada) — a beira da frente abre para fora e a face de fora (penas
  e redemoinho) aparece de frente e no 3/4. Sinal conferido na vista de cima (o +25/−25 virava a face para trás);
- corpo: a frente pintada REDONDA (`redondo: 18` no K.penas: +1,1 tom nas pontas, mais clara no meio);
- tiradas as sombras sob a juba e entre as coxas (barras laranja).
Guardada em `salvos/v46/`.

### v47 — ASAS refeitas pelo estudo da ficha DE FRENTE (dono: "estude o modelo original de frente a fundo")
Estudo (`revisao/estudo_asa_ficha_frente.png`, a vista FRENTE da ficha em 3× + a arte grande): a asa não é placa
colada no lado — é uma MASSA grossa de penas que envolve a lateral do corpo redondo e faz o contorno de fora, como
"( )": do ombro (sob a gola creme) até a coxa, ~1/4 da largura de cada lado, penas verticais, 1 marca roxa curva perto
do ombro e pontas de pena caindo embaixo. De frente: barriga dourada com o redemoinho + 2 asas nas laterais.
Nova asa (geometria aberta, idle fecha a ∓88°, sem os giros de 25°/12° da v46):
- 3 trechos: topo d 0–5 (grossura 8), meio d 5–13 (10, frente em z −19,6, meio u à frente da barriga), baixo d 13–17
  (8; termina em y 21, acima da coxa). Fechada, ocupa x 13–23 de cada lado (cobre as quinas da frente do corpo);
- face da FRENTE pintada com penas verticais (só 1 tom, sem contorno) e a marca roxa curva (sai de fora-alto, desce
  para dentro, gancho); face de FORA com o redemoinho grande;
- 2 franjas em plano (frente e fora) com pontas de 4 u caindo sobre a coxa;
- tiradas as camadas de penas em plano e o "S" da beira (a face da frente agora é larga).
88 peças. Guardada em `salvos/v47/`.

### v48 — ASA GRANDE (dono: "as asas começam no topo dos ombros e descem até o final das coxas, todo o modelo está
bem adaptado menos essas asas minúsculas ridículas")
- pivô da asa no TOPO do ombro (y 38 → 43); asa em crescente de 4 trechos, do topo do ombro (y 43) ao fim da coxa
  (y 12): topo 7 × 20 (x 15–22), alto 11 × 27 (x 13–24), meio 13 × 30,6 (x 12–25, frente em z −20,6), baixo 11 × 26
  (x 13–24); cobre a lateral do corpo inteira, da frente da barriga até as costas, e o lado de fora da coxa (ficha);
- franjas com pontas de 4 u caindo até y ~8; marca roxa da frente e redemoinho de fora na escala nova.
90 peças. Guardada em `salvos/v48/`.

### v49 — ASA QUE LÊ ASA (dono: "deixe mais parecido com asas, está parecendo braços, mas melhorou demais"; e "não
quero ter que sempre ficar falando para notar pequenos detalhes" — memória `conferir-detalhes-sozinho`)
O que lia braço: listras verticais (manga), coluna reta caindo do ombro, ombro em degrau, sem as penas da ponta.
- pintura das faces de frente e de fora em FILEIRAS de penas pontudas (fileira de 6 u, penas de 5 u desencontradas,
  ponta em V 1 tom mais clara + 1 tom de sombra embaixo; tons inteiros, sem contorno) — no lugar das listras;
- ombro sem degrau (topo 9 de grossura, x 14–23);
- a parte de baixo puxa 2–3 u para TRÁS (a asa dobrada aponta para a cauda);
- 3 RÊMIGES (penas longas em plano, 12–14 u) saindo por baixo da asa atrás e apontando para a cauda (giro −35/−48/−62°:
  positivo ia para a FRENTE — medido; 0–24° desciam até a canela).
Conferência ficha × modelo (3/4 e frente): asa do topo do ombro à coxa ✓, camadas de penas ✓, marcas ✓, pontas para
trás ✓. 96 peças. Guardada em `salvos/v49/`.

### v50 — CAUDA (dono: "só melhore a cauda e o modelo estará aprovado: mais natural e harmônica com o corpo, a cauda é
a arma principal dele então tem que ser comprida e forte")
Estudo (`revisao/estudo_cauda_ficha.png`: perfil, costas, rinha, detalhe): PLUMA grossa e cheia (quase da largura do
corpo), nasce baixa nas costas, sobe para trás, a ponta curva para a FRENTE na altura da crista; de costas um ovo com
faixas largas que dão a volta; na rinha, comprida.
Tentativas: (a) 5 elos girados — forma certa, quinas nas dobras; (b) caixas retas em degrau — lia BAÚ de gavetas.
Final: corrente de 8 ELOS CURTOS numa curva suave (raiz z 10 → até z ~52 atrás → ponta z 28, y 63), seção em cruz
(chanfro), larguras alternadas (+0,8 nos pares: lados de elos vizinhos no mesmo plano apagavam a pintura e davam
listras de z-fighting), 4 ossos (cauda…cauda4) com balanço em onda (fase −35° por osso; amplitude 2 → 6,5°).
Pintura: degradê raiz dourado fundo → ponta clara; 3 FAIXAS roxas largas (5,6 u) definidas no mundo como cortes
transversais da curva (dão a volta e não somem atrás do elo vizinho), espaçadas ~17 u; franja de pontas de pena na
borda de fora; pena-ponta afinando para a frente. Sai o leque de planos e o osso "leque".
Chanfro dos elos 2 → 3,5 u (de trás em 3/4 os lados largos liam barril). Textura 512 × 512 (o geo diz 512; nada no
código fixa 256). 111 peças. Guardada em `salvos/v50/`.

## APROVADO — v50 (22/11): "Está aprovado"
Guardado em `modelos/cocorak/oficial/` (LEIA-ME, `cocorak_oficial_v50.bbmodel`, `saida/`, scripts das partes, prints).
`ModEntidades.COCORAK` deixa de ser só teste (comentário atualizado; atributos ainda provisórios). Nada commitado.
