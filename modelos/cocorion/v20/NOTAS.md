# Cocórion #005 — v20 (ficha `modelos/referencias/005_cocorion_ficha_galetario_v2.png`, 22/11)

Pedido do dono: "Faça o cocorion seguindo tudo que aprendeu com todos os estudos e [...] a modelagem base", com a
descrição visual detalhada por partes. Feito pelo `PADRAO_GALETO.md` (skill modelar-galo), molde do Cocórak oficial.
Do zero (nenhum modelo antigo do Cocórion usado como base). NÃO abrir o Minecraft até segunda ordem (dono, 22/11).

## Etapa 0–1 — leitura da ficha e escala
- Identidade (legível pequeno): penacho branco varrido para trás · gola branca angular sobre ombros verdes · par de
  penas-lâmina separado dos dedos em cada punho. Depois: faixa vermelha com 2 pontas, cauda em leque verde, V vermelho
  e cicatrizes, símbolo branco no ombro, coxas brancas, canelas amarelas finas, garras dos pés escuras.
- Proporção (vista de frente, fração da altura): pés+canelas 0–0,27 · coxas 0,27–0,43 · faixa 0,43–0,49 · tronco até
  0,72 · cabeça 0,72–0,82 · penacho até 1,0. Crânio 0,17 da altura. Cintura 0,19; gola ~0,46.
- Escala: 2,4 blocos (dimensoes.py) → 48 u (densidade 1,25), escala de desenho 0,8 (quando for para o mod).
- Paleta pela receita do Estudo 2 (lib.js, prefixo "c"): branco #f6e8f2 → sombra lilás #b79cc4, verde #2e7339,
  vermelho #db211f, dourado #f5b93a, garras #30253b, unhas marfim rosado, lâminas marfim #f1e2c4, olho verde.

## Etapa 2 — esboço (cores lisas), partes em `blockbench/parte_*.js`
corpo (peito afinando → abdômen → faixa + nó + 2 pontas) · cabeca (crânio 8 × 7 × 8, bico + gancho, bochechas,
penacho: base + 3 planos de lado + coroa de frente + 2 laterais) · gola (pescoço, base, 2 lapelas até o queixo,
volume branco + aba sobre cada ombro, pontas da nuca, 2 V nas costas) · bracos (ombro verde com símbolo, tufo branco,
antebraço em 2, mão com 3 dedos + polegar e unha pintada, 2 penas-lâmina em crescente no plano da frente) · pernas
(coxa em coxinha + franjas, canela 2 × 2, pé, 3 dedos + garra escura, dedo de trás) · cauda (base + 5 penas em leque).
Geometria aberta (braços em T); idle baixa os braços e dá a assimetria (cabeça virada 9°, peso na perna direita).
Ajustes antes de mostrar (conferência ficha × esboço na mesma vista): penacho sumia de frente → coroa de frente;
gola pequena → lapelas até o queixo + volume sobre o ombro; cintura reta → peito afinando; lâminas finas e retas →
crescentes largos desde a raiz; braços/mãos finos → mais cheios; cauda pequena → leque maior; branco cinza → tom 0.
Medição (Estudo 5): 95 peças (43% planos); só "simetria 0,94" fora (geometria aberta simétrica por regra).
Prancha: `revisao/prancha_esboco.png`.

### Revisor (1ª de 2) no esboço: geral 6,0
cabeça/rosto 6 · penacho 5 · gola 6 · tronco/faixa 7 · braços/mãos 5 · penas-lâmina 6 · pernas/pés 7 · cauda 7 ·
proporção 6. Aplicado antes de mostrar: penacho varrido para TRÁS (coroa −38°, mechas de lado 4 u mais longas para
trás, pontas abaixo do topo — ficha de perfil); penas-lâmina +3 u. Recusado pela medida da ficha: "pernas mais longas"
(a perna já está em 0,44 da altura, igual à ficha); "lâminas com 2 u de espessura de perfil" (na ficha de perfil elas
quase não aparecem). Para depois do "segue": mãos ~1,5×, V da gola mais baixo no peito, testa inclinada (cabeça menos
cubo) e bico curvo; pintura (cicatrizes, símbolo, dobras da faixa).

## Esboço APROVADO pelo dono (22/11): "Pode seguir está completamente perfeito"
A FORMA fica travada como está (as sugestões de forma do revisor — mãos maiores, V da gola, testa inclinada — não
entram). Próximo: pintura (Estudo 2) e animações (briga, dor). Esboço guardado em `historico/`.

## v21–v22 — pintura e animação (forma travada)
Pintura (Estudo 2, `K.LIMPO`, sem contorno automático): peitoral branco → lilás com cicatrizes finas em 2 X
assimétricos (vermelho claro); faixa com dobras diagonais e pontas de beira ondulada; abdômen com pontas claras;
gola com a beira de baixo de cada camada em lilás (os 2 V das costas se separam); bico em 2 tons (linha da boca só
nas laterais); coxas branco → lilás pelo mundo; canelas, pés e dedos em escamas douradas; garras escuras com reflexo
roxo; braços verdes em degradê (ombro claro com o símbolo branco); penas-lâmina com recortes angulares na beira verde.
Rosto (v22, revisor): V vermelho contínuo (diagonais de 1 px até a raiz do bico); cicatriz fina na bochecha e na
lateral esquerda da testa (com traço cruzado).
Animações: idle (assimétrico), walk, BRIGA = pose "Em Rinha" (cintura baixa, pés afastados, braço esquerdo estendido
com o cotovelo um pouco dobrado, o outro recuado baixo, cabeça virada; as lâminas do braço estendido num osso próprio
`laminas_e` giram 115° e fazem o arco ABAIXO do punho, no sentido oposto aos dedos), dor. Pés no chão nas 4 (−0,3 a 0).
Revisor (2ª e última): 6,6 (esboço 6,0): penas-lâmina 7,5, gola 7, faixa 7,5, pernas 7,5, penacho 6,5, rosto 5,5 →
aplicados V contínuo, X do peito leve, penacho mais claro, cotovelo da briga. Recusado: "um traço diagonal único no
rosto no lugar do V" (a ficha tem o V largo E as cicatrizes finas).
95 peças, 27 ossos, textura 128 × 128. `cocorion_v22.bbmodel`, prancha `revisao/prancha_v22.png`.
Não testado no jogo (dono: não abrir o Minecraft até segunda ordem).
Ajuste final da briga: as lâminas do braço estendido giram 38° (não 115°): na ficha "Em Rinha" o arco fica abaixo
dos dedos com a PONTA PARA A FRENTE (o rastro verde do golpe está na ponta). Candidata v22 mostrada ao dono.

## v23 — cicatrizes (dono: "continue aprimorando está ficando perfeito, melhore os detalhes das cicatrizes por agora")
Só pintura (forma travada). Conferido ficha × modelo de perto (frente, lado, 3/4) e de longe.
- Cor própria `ccic` (vermelho rosado, menos contraste que o V `cverm` 2): o risco de 1 px lê FINO ao lado do V forte.
- Peito: a v22 tinha pontos soltos; a 1ª tentativa da v23 (treliça de período 4) virou toalha xadrez (2 de cada 4 px
  vermelhos por linha). Em 1 px/unidade só cabe UM losango grande (riscos a 6 px) com os riscos passando dos
  vértices: X em cima, à direita da figura e embaixo; à esquerda só um prolongamento. De longe lê a treliça da ficha.
- Rosto: as cicatrizes foram para o lado DIREITO da figura (a ficha mostra esse lado em detalhe: arte principal e
  close de perfil com o bico para a direita). Testa (face east): X com o risco "\" de 4 px descendo para trás do
  olho. Bochecha: risco "\" de 2 px na frente, abaixo do canto de fora do olho. O lado esquerdo ficou limpo.
- Regra de pixel: riscos de 45° do mesmo desenho a menos de 3 px um do outro viram xadrez; cruzamento só em pixel
  inteiro (soma das constantes par), 1 tom mais escuro.
`cocorion_v23.bbmodel`, prancha `revisao/prancha_v23_cicatrizes.png`. Não testado no jogo.

## v24 — crista (dono: "arrume melhor a crista dele, está parecendo um cabelo a parte")
Diagnóstico ficha × modelo: na ficha a crista É a plumagem da cabeça (cobre o alto e a nuca, na largura da cabeça, e
varre para trás); a da v22/v23 era um MOICANO estreito pousado em cima (caixa 7 × 2 × 7 mais estreita que o crânio =
degrau de chapéu; planos finos em x ±1,8 de raiz fina = fios; plumas em placa de 28 u = rabo de cavalo cinza).
Tentativas desta rodada (o que NÃO serve, para não repetir):
- calota recuada 1,5 da testa → de frente faz ABA de chapéu; nuca em caixa girada → coque;
- só planos (leque + perfil + deitado) → de lado/costas cinza e desfiado (cabelo);
- miolo em caixa girada → de costas lia chaminé;
- 2 mechas de lado nascendo na linha da testa / leque com base cheia e mechas de fora deitadas → ABA;
- plumas em corrente de blocos finos → CANO; lâminas finas de perfil (2 de fundo) → GALHOS/dedos;
- lâminas empilhadas sem abertura de lado → de frente "chapéu de chef".
O que ficou (receita da crista aprovada do Cocórak + capuz):
- CAPUZ rente aos lados do crânio: `penacho_massa` (8 × 1,2 × 7,6 no alto) + `penacho_nuca` (8 × 7 × 2,6 atrás) +
  franja de pontas sobre o pescoço; mesma tinta branca do rosto (sem costura); a nuca de penas fica de costas.
- LEQUE da testa em chama (plano rente à testa, 14° para trás): 1 chama grande que curva para o lado esquerdo da
  figura + 1 mecha menor para o direito (sem base cheia).
- 3 LÂMINAS LARGAS NO PERFIL (4,6/4/3,4 de largura × 5/4,4/4 de fundo × 8/11/9), raiz 1 u dentro do capuz, giradas
  54°/72°/94° para trás e abertas de lado −9°/+12°/−14° (Cocórak: [8, 0, −8]); a alta e a baixa com ponta mais
  estreita que ENROLA para cima (+34°/+24°, osso próprio). Lado da lâmina branco, 1 px lilás na beira de trás.
- Plano do meio só para a mecha da testa (baixa) e 1 pluma de lado (direita da figura) saindo de trás.
- Animação: balanço atrasado nas pontas (idle, walk, briga). Pés e resto intactos.
99 peças, 32 ossos. `cocorion_v24.bbmodel`, prancha `revisao/prancha_v24_crista.png`. Não testado no jogo.
Em aberto: a pluma comprida de lado (ficha de frente) aparece pouco; pontas das lâminas são retas (penas largas).

## v25 — cabeça no estilo do Pirococó antigo (dono: "esse estilo de cabeça como o do Pirococó antigo combinaria bem
com o design do cocorion", 2 fotos do Pirococó r57 em `referencia/pirococo_antigo/`)
O r57 nunca foi commitado (o geo no git é de 18/11); estudado pelas fotos + PADRAO_PIROCOCO_R57 §crista ("nuca em
estrela: pétalas irradiando da base do crânio").
- NUCA EM ESTRELA: 10 pétalas grossas (2,2 de espessura, 4–5 de largura) num centro dentro do crânio perto da nuca
  ([0, 38, 1]), osso por pétala com giro de frente e varrida para trás: ±24° (varre 50°, dá o perfil da ficha), ±58°
  (34°), lado direito da figura −96° comprida 12 (a pluma de lado da ficha) / esquerdo 94° curta, ±132° largas
  (emolduram as bochechas), ±160° (juba até a gola). As 6 de cima/lado terminam em PLACA pontuda de frente.
  Pétala: borda e raiz lilás, ponta clara (Pirococó em branco).
- Ficaram da v24: capuz rente (alto + nuca) e o leque em chama na testa. Saíram: plano do meio, 3 lâminas, pluma de
  lado em plano e franja da nuca.
- Tentativa: varridas 58°/46° sumiam atrás da cabeça de frente → 50° só nas de cima, 34°–10° nas outras.
- Conferir branco sobre FUNDO DE CÉU (`scratchpad/ferr/fundo.py`): o render vem transparente e o chat mostra branco,
  o que esconde as pontas brancas.
- Animação: balanço atrasado na pluma comprida (estrela_d3); as entradas das lâminas da v24 saíram.
107 peças (acima do teto de 100 do padrão; o Pirococó r57 tinha 155), 37 ossos. `cocorion_v25.bbmodel`, prancha
`revisao/prancha_v25_cabeca_pirococo.png`. Não testado no jogo.

## v26 — rosto do Pirococó antigo + crista das penas do rosto
Dono: "Ficou ruim [a coroa da v25], no Pirococó estava me referindo ao ROSTO não a crista, a crista faça parecido com a
imagem oficial, algo junto das penas naturais já do rosto formando uma crista harmônica e natural".
ROSTO (padrão Pirococó r57 §cabeça + fotos `referencia/pirococo_antigo/rosto_zoom.png`):
- CUNHA: núcleo 7 × 6,5 × 7 (era caixa 8 × 7 × 8 de cara chata) + BOCHECHAS em placas abertas a ±32° (cara de rapina),
  cada uma com 1 ponta comprida para trás e 1 para baixo ("pontas sob as bochechas" da ficha).
- V vermelho da ficha virou a SOBRANCELHA EM RELEVO do Pirococó (lá a tiara): 2 barras 4,2 × 1 × 0,4 a ±38° que se
  encontram na raiz do bico; vermelho forte na raiz, mais claro na ponta. Com 0,8 de relevo lia chifre de lado.
- Olho do Pirococó: pupila só na linha de cima (no contorno preto grosso), íris verde embaixo, branco no canto de
  fora (na quina). "GP" na linha de baixo lia bloco preto.
- Bico em 2 blocos: base 3 × 2,4 × 2,6 + ponta 2 × 2 × 2,4 virada 30° para baixo.
- Cicatrizes: X da testa no lado direito da figura (acima do olho) + risco na bochecha direita (frente).
CRISTA (ficha: nasce das penas do rosto, curta e ereta na frente, longa para a nuca, varrida para trás):
- TÊMPORAS: penas de trás do olho que sobem e varrem para trás (a da direita da figura mais comprida = pluma de lado
  da ficha), ligando bochechas → crista.
- Tufo curto em pé na testa (caixa 4 × 3,5 × 2,6) com CHAMA de frente na ponta (curva para o lado esquerdo).
- Lâminas largas no perfil (receita do Cocórak) nascendo do alto da cabeça: meio 50°, alta 70° (ponta enrola +34°),
  baixa 96° (sobre a nuca, ponta +22°); abertas de lado −9°/+10°/−14°. Nuca do núcleo pintada de penas.
- Saiu da v25: coroa em estrela, capuz (massa + nuca) e leque. Animação: balanço atrasado nas pontas das plumas.
99 peças, 33 ossos. `cocorion_v26.bbmodel`, prancha `revisao/prancha_v26_rosto_crista.png`. Não testado no jogo.

## v27 — correção do rosto e da crista (cópia de trabalho `cocorion_v27_correcao.bbmodel`; a v26 ficou intacta)
Pedido do dono em 4 passos (olhos → V → cicatrizes; forma do rosto e bico; crista pela silhueta do Perfil; validar no
tamanho de jogo). "Print de quatro vistas" e prancha "Cocórion com cauda esmeralda curta" NÃO foram achados no
computador: usados a ficha (Perfil para a crista, quadro Cicatrizes ampliado) e renders do modelo v26 com câmeras
fixas (`revisao/v27/antes_*`), repetidas no depois.
1. OLHOS antes das marcas (etapa sem V em `revisao/v27/etapa1_olhos_3-4.png`): o branco no meio do rosto branco SUMIA;
   olho de rapina na QUINA: frente = íris verde + contorno preto descendo para o bico; lado = BRANCO entre a pálpebra
   preta grossa (em cima) e a lilás (embaixo). V vermelho PINTADO rente à testa (as barras em relevo da v26 saíram):
   pontas de 1 px, ramos de 2 px, vértice estreito tocando a raiz do bico (com 2 px nas 3 linhas lia faixa).
   Cicatrizes (lado direito da figura): X fino acima e atrás do olho + 2 riscos curtos na bochecha (atrás/abaixo).
2. ROSTO: núcleo 8 × 6,5 × 7 (laterais cheias na altura dos olhos); bochechas em placa de 2 camadas (lilás entre elas)
   com pontas curtas para trás; RECORTE: lapelas da gola baixadas de y 40 para 35,6 e pescoço lilás; bico em 3 blocos
   (base 4 de largura sob o V → meio 2,8 → ponta 1,8 virada 28° para baixo).
3. CRISTA: mechas em corrente de cuboides (osso por trecho), LARGAS NO PERFIL na raiz (fundo 4–5) e afinando:
   principal nasce na testa e sobe/curva (8°→34°→64°→84°); pluma longa de cima (26°→56°→82°, ponta volta a 50°) e de
   baixo (50°→80°, ponta 54°); nuca; laterais que abrem o contorno de frente (direita da figura mais longa, ponta
   enrolando). Raízes em ângulos próximos e sobrepostas (4°/40°/64° liam dedos). Face de baixo e raízes em lilás claro.
   Sem textura (modo sólido) o arco e as pontas separadas aparecem só pela geometria.
4. Validação: corpo, cauda curta verde, faixa e penas-lâmina intocados (só cabeça, lapelas e pescoço mudaram); peças
   da cabeça nos ossos existentes (cabeca, bico, penacho + filhos crista_*); cabeça girada ±40°: a gola não encobre o
   bico; no tamanho de jogo dá para ver o verde do olho, o V vermelho e o bico amarelo.
106 peças (acima do teto de 100), 44 ossos. Prancha `revisao/prancha_v27_correcao.png`. NÃO testado no Minecraft
(ordem do dono de não abrir o jogo).

## v28 — olhar mais afiado + revisor (cópia `cocorion_v28_olhar.bbmodel`; a v27 ficou intacta)
Pedido do dono: "Chame o revisor e aprimore o visual, deixe um olhar mais afiado nele". Revisor (sonnet) na v27: rosto
4, V + cicatrizes 5, bico 6, crista 6, tronco 7, gola 6, braços 7, pernas 6, cauda 5, reconhecimento 6, Cobblemon 5.
Defeito principal apontado: o vermelho encostado em cima do preto lia OLHO VERMELHO; pálpebra reta e simétrica lia
máscara; cicatrizes do lado = pontinhos. Recusado (a ficha/o dono mandam o contrário): engrossar canelas, trocar cauda.
- SOBRANCELHA/PÁLPEBRA em peça (receita do Pirococó antigo que o dono gostou): régua preta 0,5 de altura por lado, em 2
  trechos que DESCEM até a raiz do bico — lado (16°, salta 0,12) e frente (30°, curta, |x| 2,5–4, salta 0,25). A borda
  de baixo cobre o alto da íris (semicerrado). Tentativas: 0,7 × 0,5 saltada = bigode/óculos flutuando; pontas além do
  contorno = antena; frente até |x| 2,1 = as duas quase se tocavam sob o V (bigode).
- OLHO: íris verde na quina (frente col 0/7 + lado c0), branco atrás no lado (c1–c2), pálpebra preta pintada em cima
  sob a peça, lilás embaixo.
- V "de pincelada": "wRRwwRRw / KwRwwRwK / GKwRRwKG" (pontas de 2 px afinando, vértice de 2 px na raiz do bico; o
  chevron com a linha do meio de 4 px lia bloco; o de 1 px lia pontinhos).
- Cicatrizes (lado direito): X 4 × 3 rosa claro (ccic 1) atrás do olho; 1 risco "/" em degrau 2:1 na pena da bochecha
  (2 riscos + X viravam xadrez; pixels que encostam pelo lado leem traço).
2ª passada do revisor (v28 até aqui): rosto 4→5,5, Cobblemon 5→5,5, demais iguais. Ainda falhava DE FRENTE: preto
pintado em volta da íris + régua = anel ("óculos"); o V em 3 linhas de testa = XADREZ vermelho/branco ("pintura de
palhaço"); cicatrizes X 4 × 3 + risco = tabuleiro rosa. Ficha: rosto BRANCO com pouca cor. Correções finais:
- V vira 2 TRAÇOS vermelhos planos rentes à testa (0,05 à frente; menos pisca no jogo), 3 × 0,7, da raiz do bico
  (vértice) subindo a 46° para fora até o alto da testa, por dentro/acima das sobrancelhas. Testa sem pintura.
- Frente: tirado o preto pintado em volta da íris; íris 2 px por olho (cols 0–1 / 6–7) sob a sobrancelha.
- Cicatrizes no rosa mais claro (ccic 0): X 3 × 3 atrás do olho e risco 2:1 de 4 px na bochecha.
Não houve 3ª passada do revisor (modo econômico: 2 por espécie); as 3 correções dele foram aplicadas assim.
112 peças (+4 sobrancelhas, +2 traços do V; teto 100), 44 ossos. Prancha `revisao/prancha_v28_olhar.png`; renders em
`revisao/v28/`. NÃO testado no Minecraft (ordem do dono). Não está no mod; sem commit.

## v29 — pontos restantes do revisor (`cocorion_v29.bbmodel`; v28 intacta)
Dono: "Faça aprimoramentos pedidos pelo revisor e prossiga". Aplicado o que a ficha sustenta:
- Crista: mecha da testa nasce inclinada para trás (8° → 20°; arco final igual, 20/40/70/90°) — subia quase vertical.
- Bochechas: borda de baixo lilás (tom 3) e pontas contornadas (tom 2), separando a pena do rosto e da gola.
- Bico "sem raiz/bloco pousado": de frente, quinas de baixo da base 2 tons mais escuras (lê cunha para baixo) e linha
  de baixo mais escura; nos lados a linha da boca escura.
- Olho no lado: pálpebra de baixo em lilás escuro (cbranco 4) emoldurando o branco, que sumia no lado.
Recusado de novo (a ficha e o dono mandam o contrário): canelas grossas / tornozelo dobrado e cauda grande.
Já feitos na v28: V em traço contínuo, sobrancelhas separadas, íris 2 px, cicatrizes finas e claras.
112 peças, 44 ossos; validação sem achados novos (franjas das coxas soltas já vinham de antes). Prancha
`revisao/prancha_v29.png`, renders em `revisao/v29/`. NÃO testado no Minecraft; fora do mod; sem commit.

## v29 REPROVADA → v30 = volta ao esboço (`cocorion_v30.bbmodel`)
Dono sobre a v29: "não consigo sequer entender onde é afinal o olho dele aí, a pintura está péssima, esse modelo não
precisaria de metade dos blocos, tinha começado tão bem no esboço, se perdeu completamente nesse processo depois".
Causa: as rodadas só SOMARAM (crista em correntes de 4 trechos, sobrancelhas em 2 trechos, traços, franjas, cicatrizes
em pixel, padrão de pontas de pena pintado por todo o branco) — 95 → 112 peças; olho de 1–2 px perdido entre marcas.
v30, refeita sobre o esboço aprovado, 62 peças (−45 %), 29 ossos:
- CABEÇA (15): crânio 9 × 7 × 7,5 (1 a mais de largura que o esboço, para caber olho 3 | bico 3 | olho 3); OLHO =
  íris verde SÓLIDA 2 × 2 ao lado da raiz do bico (canto de baixo de dentro verde escuro), pálpebra de baixo lilás e
  SOBRANCELHA preta em peça inclinada 24° (alta por fora, descendo até o V) — receita dos aprovados (Cocórrego,
  Cocórak, Cocórion antigo); no lado o olho continua (pálpebra + verde). V = 2 traços planos rentes. Bico 2 peças.
  Bochechas 2 planos. Crista 8 cuboides (principal 2, pluma longa 3 varrendo para trás com ponta subindo, nuca 1,
  laterais 1+1). 1 cicatriz fina no lado direito.
  Tentativas que falharam nesta rodada: pálpebra de 3 px em linha + V pintado = ÓCULOS ESCUROS e branco do olho
  sumindo no rosto branco; amêndoa com pupila = XADREZ verde/preto.
- TRONCO (4): peito, peito de baixo (peitoral branco com 3 pontas sobre o verde, pintado), faixa (nó e dobra
  pintados), 1 plano com as 2 pontas da faixa. Cicatriz: 1 X fino rosa claro + 1 risco.
- GOLA (6): pescoço lilás, anel, 2 lapelas, 2 abas pontudas nos ombros, V das costas (1 camada).
- BRAÇOS (8 cada): ombro com símbolo, tufo, antebraço (1), palma, 3 dedos com unha pintada, 1 plano com as 2 lâminas.
- PERNAS (6 cada): coxa + joelho (coxinha, pontas lilás embaixo pintadas), canela, 3 dedos com garra pintada + 1 atrás
  (sem peça de pé nem de garra).
- CAUDA (4): base + 3 penas largas (curta, esmeralda).
- Pintura: zonas LISAS com degradê suave pelo y (branco → lilás embaixo; verde claro → escuro); nada de padrão de penas.
- Animação: ossos da crista renomeados (crista_m_1, crista_p1_0/1, crista_p2_0); dedos sem osso próprio.
Prancha `revisao/prancha_v30.png` (ficha | esboço | v30). NÃO testado no Minecraft; fora do mod; sem commit.

## Teste A/B das penas (Estudo 7) — `cocorion_v31_B_penas.bbmodel` (A = v30 intacta)
Pedido do dono: "Sim por favor faça o teste" (aplicar as regras de pena do Estudo 7 na crista, gola e cauda).
B usa scripts próprios (`parte_cabeca_b.js`, `parte_gola_b.js`, `parte_cauda_b.js`) e o pintor novo `K.penaEstreita`
(em `parte_tinta.js`: pena cheia, recorte de 1–2 px na ponta, faixas ao longo, raiz 1 tom mais escura, grão leve, sem
contorno). Carregar B: `RECARREGAR(['tinta','corpo','cabeca_b','gola_b','bracos','pernas','cauda_b','nomes'])`.
- CRISTA B (15): capuz rente (1 cubo) + leque de 3 penas na testa + 2 correntes de 3 elos (4→3→2 u, varrendo para trás
  com a ponta subindo; os elos do meio sem ponta recortada, senão liam pedaços soltos) + 1 lateral por lado rente
  (a 40°/48° lia vareta solta) + leque de 3 na nuca (de costas a crista lia caixa).
- GOLA B (13): pescoço e anel iguais; lapelas = 2 penas penduradas por lado; abas = 2 penas deitadas por lado; V das
  costas = 3 penas penduradas.
- CAUDA B (7): base + 4 penas estreitas em leque (±14°, ±28°) + a do meio em 2 elos (foice). Continua curta e verde.
Peças: A 62 (47 blocos + 15 planos) · B 78 (40 blocos + 38 planos). Prancha `revisao/prancha_ab_penas.png`, renders
em `revisao/ab_penas/`. A saída (`saida/`) ficou com a A. NÃO testado no Minecraft.
Leitura minha: crista e cauda B mais perto da ficha (tufos espetados de frente, plumas longas de perfil, penas
separadas na cauda); a gola B fica mais "pena" mas perde o V limpo das lapelas e das costas que a ficha tem.

## A/B da PINTURA (Estudo 8) — `cocorion_v32_B_receita.bbmodel` (B das penas + receita de pintura)
Pedido do dono: "Aplique por favor" (a receita de pintura do Estudo 8 no Cocórion B).
- Interruptor `window.COCORION_RECEITA = true` (padrão desligado: A e B continuam iguais). O pintor `K.receita` e as
  rampas novas de 5 tons (`rbranco`, `rverde`, `rverm`, `rdour`: passo ~5 % de luz, matiz girando 3–4° por passo,
  saturação constante) ficam em `parte_tinta.js`; `K.liso` vira receita quando o interruptor está ligado.
- Receita aplicada em todo VOLUME: tronco (degradê contínuo de y 23,5 a 34, divisa branco/verde serrilhada), faixa
  (rampa nova; dobras e nó mantidos; lado de trás 1 tom mais escuro), gola/pescoço, braços (ombro com o símbolo,
  tufo, antebraço, palma, dedos), coxas (degradê contínuo de 12,2 a 21,2 + pontas lilás embaixo), canelas e dedos
  (dourado), base da cauda, crânio (o branco do rosto pela receita, olho e pálpebra mantidos) e capuz da crista.
- Fora (ficam como estavam): planos de pena (pintor do Estudo 7), V, olhos, cicatrizes, bico, lâminas, unhas.
- Carregar: `window.COCORION_RECEITA = true; RECARREGAR(['tinta','corpo','cabeca_b','gola_b','bracos','pernas','cauda_b','nomes'])`.
Textura: 32 → 42 cores. Prancha `revisao/prancha_ab_pintura.png` (renders em `revisao/ab_pintura/`): de longe a
diferença é sutil; de perto (tronco, coxa, braço, lado da cabeça) aparece o volume em degraus e a frente clara.
A saída (`saida/`) voltou para a A. NÃO testado no Minecraft; fora do mod; sem commit.

## v33 — regras do Estudo 9 (cabeças, olhos e bicos) — `cocorion_v33_cabeca.bbmodel` (v32 oficial intacta)
Pedido do dono: "Aplique o estudo de cabeças e bicos feito agora no modelo do cocorion". Script novo
`parte_cabeca_c.js` (a v32 continua em `parte_cabeca_b.js`); o resto igual à v32 (penas do Estudo 7, receita do
Estudo 8). Carregar: `window.COCORION_RECEITA = true; RECARREGAR(['tinta','corpo','cabeca_c','gola_b','bracos','pernas','cauda_b','nomes'])`.
- CABEÇA: 1 caixa 10 × 8 × 10 (era 9 × 7 × 7,5): 0,17 da altura do corpo (era 0,15; Cobblemon 0,25–0,30 — a ficha
  pede cabeça pequena sob a crista); mais funda, puxando para o bico. Crista da v32 só reposicionada (+1 em y).
- OLHO EM PEÇA: placa 2 × 2 rente, no meio da altura (y 39–41), olhos a 0,63 da largura; íris verde, pupila escura em
  cima do lado de dentro, 1 px de reflexo claro embaixo. No LADO da cabeça o mesmo olho pintado dobrando a quina (de
  perfil o olho em peça de frente sumia). Sobrancelhas pretas e V vermelho mantidos.
- PÁLPEBRAS em peça (osso `palpebras`): placas brancas com cílio escuro 0,4 atrás da cara; a animação traz 0,6 à frente
  (piscada no idle aos 3,6 s, na briga aos 1,7 s; olhos fechados na dor) — mesmo truque do Cocórrego/Esporocó.
- BICO EM 2 PEÇAS: de cima 4 × 1,8 → ponta 2,5 em gancho leve (26°); MANDÍBULA em osso próprio (`mandibula`) que abre
  25° na dor e respira 0–8° na briga; no terço de baixo do rosto; rampa nova `rbico` (5 tons, sombra para o laranja),
  cima/frente claros, baixo escuro, linha da boca na última fileira do lado.
83 peças (era 78), 36 ossos. Animação em `saida/cocorion.animation.json` com `palpebras` e `mandibula` (cópia da
anterior em `historico/v32_cocorion.animation.json`). Prancha `revisao/prancha_ab_cabeca.png` (ficha | v32 | v33 |
piscada e bico abrindo). A `saida/` está com a v33; o mod e `modelos/cocorion/oficial/` continuam com a v32 aprovada.
NÃO testado no Minecraft.

## v33 reprovada ("Não ficou muito bom") → v34 ESTILO BRAVIARY + PESCOÇO — `cocorion_v34_braviary.bbmodel`
Pedido do dono: "use o estilo de cabeça do braviary nele, e adicione pescoço também". Script `parte_cabeca_d.js`
(v32 em `cabeca_b`, v33 em `cabeca_c`). Carregar: `window.COCORION_RECEITA = true;
RECARREGAR(['tinta','corpo','cabeca_d','gola_b','bracos','pernas','cauda_b','nomes'])`.
Construção copiada da cabeça do Braviary do Cobblemon (estudada osso a osso: cara 6×5×6 inclinada, bico em placa +
cunha girada + gancho, mandíbula própria, penas vermelhas em V subindo dos olhos, auréola de penas brancas — crista do
meio, laterais a ±55°, leques de 3 nas bochechas — e juba de 3 caixas em corrente para trás com franjas), nas cores da ficha:
- PESCOÇO: 2 caixas brancas (5,6 e 4,6 de largura) subindo da gola, a de cima inclinada 12° para a frente; a cabeça
  é filha do pescoço (endireitada −8°).
- CARA 7 × 6 × 7,5 com olhos 2×2 em peça (verde), sobrancelha preta curta, pálpebras de piscar, olho dobrando a quina.
- V VERMELHO em penas (2 elos por lado) da raiz do bico subindo para fora, passando da testa (coroa).
- AURÉOLA: pena do meio subindo da testa (2 elos, `crista_m_0/1`), laterais a ±55° (2 elos), leque de 3 penas em
  cada bochecha varrendo para trás.
- JUBA: 3 caixas (6,4 / 8,4 / 6,4 de largura) com listras de tufo pintadas, franjas com dentes nas beiras e de lado,
  terminando nas 2 plumas longas da ficha (`crista_p1_*`, `crista_p2_*`, ponta subindo). Curva final −56/−16/−8
  (−58/−24/−18 caía no fim; −48/−14/−4 ficava em pé demais).
- BICO grande em gancho: placa 3,6 × 1,3 × 2,9 + cunha de cima girada 20° + gancho 2 × 1,9 × 2,3 girado 34° +
  MANDÍBULA própria (abre na dor, respira na briga); rampa `rbico`.
94 peças, 49 ossos. Prancha `revisao/prancha_ab_braviary.png` (ficha + Braviary | v32 | v34 | piscada e bico).
A `saida/` está com a v34; o mod e `modelos/cocorion/oficial/` seguem com a v32 aprovada. NÃO testado no Minecraft.

## v35 — penas do Estudo 7 na v34 — `cocorion_v35_penas.bbmodel`
Pedido do dono: "com base no nosso estudo detalhado sobre as penas, coloque as penas no modelo atual". Parte nova
`parte_penas.js` (roda depois de cabeca_d, bracos e pernas; os ossos já existem). Carregar: `window.COCORION_RECEITA =
true; RECARREGAR(['tinta','corpo','cabeca_d','gola_b','bracos','pernas','cauda_b','penas','nomes'])`.
Crista, juba, gola e cauda já seguiam o estudo; entraram as penas que faltavam onde a pena FAZ SILHUETA (o corpo segue
só na pintura). Todas pelo pintor `K.penaEstreita` (cheia, ponta recortada, faixas ao longo, raiz escura, ponta lilás):
- PESCOÇO (gola do galo): leque de 3 penas penduradas atrás (±22°) e 1 de cada lado, do alto do pescoço (osso pescoco2).
- BRAÇOS: tufo de 2 penas saindo do alto do cotovelo (em leque, para fora com o braço baixado) e 1 no punho.
- COXAS: saia de 4 penas pontudas penduradas da beira de baixo do bojo (2 na frente, 1 de fora, 1 atrás).
113 peças (era 94: +19 planos), 49 ossos. Prancha `revisao/prancha_ab_penas2.png` (ficha | v34 | v35, com closes do
pescoço, cotovelo e coxa). A `saida/` está com a v35; o mod e `modelos/cocorion/oficial/` seguem com a v32 aprovada.
NÃO testado no Minecraft.

## v36 — pescoço mais curto + penas da garganta — `cocorion_v36_pescoco.bbmodel`
Pedido do dono: "diminua um pouco o pescoço, veja se ficaria bom adicione algumas penas no rosto e pescoço, analise
dentro de tudo estudado e dentro da adaptação do 2d ao 3d". Carregar: `window.COCORION_RECEITA = true;
window.COCORION_PESCOCO_CURTO = true; window.COCORION_GARGANTA = true;
RECARREGAR(['tinta','corpo','cabeca_d','gola_b','bracos','pernas','cauda_b','penas','nomes'])` (sem os 2 interruptores
novos sai a v35).
- PESCOÇO: o bloco de cima passou de 5 para 2,5 e a cabeça inteira desceu 2,5 (cubos e pivôs do osso `cabeca`),
  ficando ~5 acima da gola (era ~7,5). Na ficha de frente a cabeça fica perto da gola.
- Análise das PENAS NO ROSTO pelos estudos: o rosto de ave de juba no Cobblemon (Braviary, Rufflet) já tem o que a
  v34/35 tem: auréola (crista do meio, laterais ±55°), leques nas bochechas e a coroa em V; o Estudo 7 manda o rosto
  ser pintura + no máximo a franja de trás. Mais penas na cara poluiriam. O que a ficha mostra e o 3D NÃO tinha:
  penas brancas pontudas sob o bico descendo pela garganta (na frente o pescoço era um pilar liso).
- GARGANTA (2D→3D, 1 plano = 1 pena na silhueta): leque de 3 penas estreitas penduradas da base da cabeça, atrás da
  mandíbula, sobre a frente do pescoço (2,8 × 4,6 no meio; 2,4 × 3,8 dos lados a ±20°).
- Penas do pescoço (atrás e lados) encolhidas junto com o pescoço (lidas do cubo `pescoco_alto`).
116 peças, 49 ossos. Prancha `revisao/prancha_ab_pescoco.png` (ficha | v35 | v36 | rosto de perto). A `saida/` está
com a v36; o mod e `modelos/cocorion/oficial/` seguem com a v32 aprovada. NÃO testado no Minecraft.

## v37 — penas na base do pescoço, nas laterais da cabeça e na ligação da crista — `cocorion_v37_penas_cabeca.bbmodel`
Dono: "Eu digo na base do pescoço dele, e nas laterais da cabeça e a parte que liga a crista dele". Interruptor novo
`window.COCORION_PENAS_CABECA = true` (em `parte_penas.js`, junto com RECEITA, PESCOCO_CURTO e GARGANTA). Medidas lidas
dos cubos `cabeca` e `pescoco_base` (posição final). Pintor `K.penaEstreita` (cheia, ponta lilás, sem contorno).
- LATERAIS DA CABEÇA: 2 penas de lado em camadas por lado, atrás do olho (a de cima 2,4 × 6,2, a de baixo 2 × 5,2),
  varrendo para trás e abrindo 12–18°, até a base da juba (o lado da cabeça era uma face branca lisa).
- LIGAÇÃO DA CRISTA: leque de 3 penas (3 × 5,4 no meio, 2,6 × 4,8 dos lados) deitadas 62° para trás sobre o alto da
  cabeça, cobrindo a base da juba (a juba saía do crânio com um degrau à mostra).
- BASE DO PESCOÇO: colar de 6 penas (2 na frente, 2 atrás, 1 de cada lado) saindo logo acima da gola e abrindo 28°
  para fora sobre ela (o pescoço entrava na gola com uma beira reta).
129 peças, 49 ossos. Prancha `revisao/prancha_ab_penas_cabeca.png`. `saida/` com a v37; mod e oficial na v32.
NÃO testado no Minecraft.

## APROVADA — v37 é a oficial (23/11)
Dono: "Está ótimo aprovado". A v37 foi promovida para `modelos/cocorion/oficial/` (bbmodel, saida, scripts, prints;
a v32 foi para `oficial/anterior_v32/`) e copiada para os assets do mod (geo, png, glowmask, animação; md5 conferido).
129 peças (46 blocos + 83 planos), 49 ossos. `ModEntidades.COCORION` segue comentado; NÃO testado no Minecraft.

## Revisão completa da v37 com o revisor atualizado (23/11)
Revisor novo com a régua dos Estudos 1–9 (`.claude/skills/modelar-galo/REVISOR.md`). Relatório e conferência ponto a
ponto em `revisao/v37_revisor/REVISAO.md`. Dos 10 pontos: 3 descartados (2 errados — pés e garras já existem; 1 soma
peças), 6 para A/B (delineador, bico, V vermelho, juba, contraste das lâminas, cauda de perfil), 1 tarefa separada
(golpes/desmaio da Rinha). Nada aplicado; a v37 segue aprovada e travada.

## v38 — A/B da revisão completa (6 pontos válidos) — `cocorion_v38_revisao.bbmodel`
Dono: "Faça completo". Interruptor `window.COCORION_V38 = true` (com RECEITA, PESCOCO_CURTO, GARGANTA, PENAS_CABECA);
sem ele os scripts geram a v37 igual. 129 peças, 49 ossos (as mesmas contas da v37).
- DELINEADOR (Estudo 4): a beira de baixo da pena de cima da têmpora fica escura (cesc) da raiz até ~1/3 da ponta,
  2 px junto do olho e 1 px depois: o traço do olho segue para trás e sobe com a pena. Sem peça nova.
- BICO (Estudo 9 + cor da ficha #f3b40f): rampa rbico nova #fcd23c → #b26c14 (base #eaa60c, dourado); bico e cunha
  3,6 → 3 u (0,43 da cabeça), mandíbula 2,8 → 2,4; gancho igual.
- PENAS-LÂMINA (Estudo 7, verde da ficha #224c29): beira verde no tom 3, 2ª faixa verde só da raiz ao meio, beira de
  baixo creme tom 3.
- JUBA (Estudo 7/8, "tromba"): divisa das fileiras SERRILHADA (era anel reto) + 1 FILEIRA DE PONTAS em plano (x = 0,
  dentes de serrote 3 px com a ponta para o fim da juba) saindo das costas de juba e juba2, que é o lado de baixo do
  arco no perfil (+2 peças).
- V VERMELHO: a ponta deitada sobre a crista (−18° → −44°) e mais curta (4,3 → 3), para não ler "chifre".
- CAUDA: penas 1 tom mais claras; a do meio com o 2º elo 6 → 7,5 e curva 22° → 35°.
- Para compensar as 2 peças da juba, sai a 3ª pena de cada bochecha (a de baixo, coberta pelas penas da têmpora).
Pranchas em `revisao/ab_v38/` (corpo, cabeça, de longe). A v37 segue oficial no mod. NÃO testado no Minecraft.

## v38b — 2ª revisão (23/11) — `cocorion_v38b_revisao2.bbmodel`
Dono: "Faça mais uma revisão". Revisor (`revisor-galeto`): "a v38 é um pouco melhor que a v37"; rosto 5,5 → 6,
cabeça 6 → 6,3, reconhecimento 7 → 7,2. Dos 7 pontos novos, conferidos no modelo e na ficha: 2 errados (perna "fina" —
na ficha a canela tem ~0,02 da altura e no modelo 0,04; cauda "em massa" — já é leque de 5), 2 aplicados, 3 ficam
para o dono. Aplicado (ainda no interruptor COCORION_V38):
- gancho do bico: topo no tom 1 (era 0, lia "língua" de frente), frente 2 → 3, linha da boca no lado;
- delineador mais curto (raiz até a metade da pena) e só 1 px a mais junto do olho, terminando em ponta.
129 peças. Detalhes em `revisao/v38_revisor/REVISAO.md`. A v37 segue oficial no mod; NÃO testado no Minecraft.

## v39 — fidelidade à ficha (auditoria 2D → Cobblemon) — `cocorion_v39_fidelidade.bbmodel`
Dono: "muitos traços do original acabaram se perdendo, quero que o revisor torne-se especialista nessa adaptação".
REVISOR.md §10 + prancha de proporção (12 faixas, ortográfico). Placar da v38b: 4/11 traços A, 6/8 B. Recuperado em
`parte_v39.js` (sessão com 'v39' antes de 'nomes') + idle novo: tronco verde com faixa branca estreita e rede vermelha,
V vermelho pintado na cara, cicatriz de volta, gola com pontas de frente e V das costas largo, 3 lâminas em foice até o
joelho, saia verde (+2), cauda mais alta, auréola do meio mais curta; idle com braços abertos e cotovelo dobrado,
mãos para baixo, lâminas ±45°. 131 peças. Erro médio por faixa: frente 0,159 → 0,125, costas 0,202 → 0,137, perfil
0,147 → 0,158. Detalhes e o que falta em `revisao/v39_fidelidade/AUDITORIA.md`. NÃO testado no Minecraft.

## v40 — 2ª rodada de fidelidade — `cocorion_v40_fidelidade2.bbmodel`
Dono: "Mais uma". 2ª auditoria do revisor (v39: 5/11 A). A "cabeça alta" era o PESCOÇO À MOSTRA (gola y 35, queixo
~39,5): gola alta até o queixo, plumas mais curtas, capa das costas em 1 triângulo cheio (−2), lâminas mais curtas e
menos abertas (idle ±32°), cauda mais alta, 4 pontas verdes na saia, dedos 5,6 → 7. 129 peças. Erro médio por faixa:
frente 0,159 (v38b) → 0,125 (v39) → 0,088 (v40); perfil 0,154 (falta peito estufado, perna dobrada, pé grande).
Detalhes em `revisao/v40_fidelidade/AUDITORIA.md`. NÃO testado no Minecraft.

## v41 — o que faltava (perfil) — `cocorion_v41_fidelidade3.bbmodel`
Dono: "Continue com tudo que falta". Peito estufado (+1,5/+0,9), perna dobrada no idle (coxa +16°, canela −30°, pé
plano, raiz −0,75; pés no chão no laço), pé maior (dedos 7 × 2, trás 4), fita vermelha longa em 2 fitas limpas,
coxas fofas com dentes. 129 peças. Erro por faixa: frente 0,080 (v38b 0,159), perfil 0,147. As 8 regras de leitura
todas dentro pela 1ª vez. Detalhes em `revisao/v41_fidelidade/RODADA.md`. NÃO testado no Minecraft.

## v42 — rosto e crista — `cocorion_v42_rosto_crista.bbmodel`
Dono: "Aplique agora o revisor apenas no rosto e crista dele especificamente". Auditoria só da cabeça (v41: 1/5 A).
V vermelho rente à cara por cima do olho (saem as 4 peças que subiam como chifre), crista mais larga (juba2 10,
juba3 8) com 4 tufos a 50° e fileira de pontas no fim, topete da frente alto com a ponta para a frente, plumas finas e
longas descendo em onda, gancho do bico fino e escuro, X de cicatriz na testa e risco na bochecha. 132 peças; ossos e
animação iguais; medir_leitura todas dentro. Detalhes em `revisao/v42_cabeca/RODADA.md`. NÃO testado no Minecraft.

## APROVADA — v42 é a oficial (23/11)
Dono: "Está bom aprovado, faça o commit". Promovida para `modelos/cocorion/oficial/` (v37 em `oficial/anterior_v37/`) e
para os assets do mod (geo, png, glowmask, animação; md5 conferido). 132 peças, 49 ossos.
