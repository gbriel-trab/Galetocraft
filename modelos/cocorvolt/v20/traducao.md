# Cocórvolt #006 v20 — folha de tradução

Ficha: `modelos/referencias/006_cocorvolt_ficha_galetario.png` (enviada pelo dono em 03/12/2026, "O Senhor da
Tempestade", Elétrico). Modelo novo, do zero; nada da versão antiga em `modelos/cocorvolt/` é usado.

## Escala (portão 1)

- Altura no jogo: **2,6 blocos**, do chão à ponta do chapéu (`ferramentas/dimensoes.py`, tabela do dono de 11/11;
  hitbox antiga 1,41 × 2,6). A ficha nova não traz "Altura aprox.".
- Densidade 1,25 → **H = 52 u** (1 pixel do jogo = 1,25 texel). Mínimo de traço: 3 texels (2 px do jogo); olho e
  risco de alto contraste: 2 texels.
- Grade: frente 4,98 px/u, perfil 5,06 px/u (`grade_ficha.py`, `--alt 52`). Medidas abaixo em u; z negativo = frente,
  z = 0 no meio do tronco; x positivo = lado esquerdo do bicho.

## Inventário e tradução

Peso: A = identidade · B = marca repetida nas vistas · C = detalhe fino. "tx" = texels; "px" = pixels do jogo.

| # | região | traço (vistas) | peso | conta | tamanho na ficha | vira | no modelo |
|---|---|---|---|---|---|---|---|
| 1 | chapéu | cone de palha (todas) | A | 1 | Ø 32 u (0,62 H), altura 11 u (0,21 H), inclinado 14–15° para trás (perfil: aba de y 39 atrás a y 46 na frente), sobre a cabeça | 8 painéis de 1 u inclinados 55° da vertical (octógono), recortados em triângulo; base em y 43,5 (2 u acima da 1ª versão: de perfil a aba cobria o olho); osso a 17,5° com a cabeça a −2,5° no idle | Ø 31–33,6 u; aba medida no mundo: frente y 46,3, trás 38,6; ponta em y 55,7 |
| 2 | chapéu | topo roxo-marrom (todas) | A | 1 | metade de cima da geratriz | pintura | 10 tx da geratriz de 19 |
| 3 | chapéu | raio amarelo em zigue-zague no topo (todas, quadro CHAPÉU) | A | 2–3 zigues por vista (~6 na volta) | faixa ~2–3 u | pintura PIXEL A PIXEL pela posição em volta do cone: 6 zigues, faixa de 3 tx, pontas agudas e degraus de 1 px por coluna, contínua nas emendas | 3 tx · 2,2 px |
| 4 | chapéu | palha creme com tiras radiais (todas) | B | — | metade de baixo | pintura: SÓ tiras radiais retas de 1 px convergindo para o ápice (a 1ª versão tinha degrau de tom que lia L e Γ) | — |
| 5 | chapéu | borda azul brilhando sob a aba (frente, perfil, arte) | B | 1 | linha fina, só na metade da FRENTE da aba | face de baixo dos painéis da frente (k 7, 0, 1 e a metade da frente de 2 e 6) + glowmask; atrás a beira é escura | 1 tx de alto contraste (ATENÇÃO: abaixo de 2 tx; a borda mora na espessura do painel — engrossar o painel é a rodada do chapéu) |
| 6 | chapéu | lado de baixo da aba escuro (roxo-marrom na arte grande) | B | 1 | — | face de dentro dos painéis: roxo-marrom (rampa `vaba`) com as mesmas tiras radiais da palha (o preto chapado lia buraco) | — |
| 7 | chapéu | talismãs dourados com raio escuro, pendurados da aba dos lados (frente, costas, arte, quadro TALISMÃS) | B | 2 | placa 2,5 × 5,5 u (1 : 2,2), x ±12, 2 u abaixo da aba; cordão com conta; o ⚡ no MEIO da placa, com a borda amarela à volta | placa 5 × 9 × 1 virada 30° para fora (de perfil mostra a face, não uma vareta) + cordão 1 × 3 × 1; osso próprio; o ⚡ da ficha pixel a pixel com 1 tx de MARGEM dourada em volta: cunha em cima à direita (1 → 3 px), volta para a direita na dobra, cauda fina até embaixo à esquerda. Escolhido no A/B do tamanho de jogo (`revisao/t_A_*`, `t_B_*`) contra 4 × 8 em Z sem margem; antes: o degrau "####" lia Z ou cruz, o de 3 px "S", o de 4 × 8 encostado nas 2 beiras, cruz. Na rodada e7 a cunha de baixo ganhou 2 px na raiz (miolo 3 × 7: `..X / .XX / XX. / XXX / .XX / .X. / X..`): com 1 px e um ponto solto lia "?" de costas (crítico, 5ª passada); de costas é o mesmo raio, não espelhado. 5 tx de largura (2× a ficha): um ⚡ com margem pede 5 | raio 1–3 tx · **rodada do rosto (r9):** os 2 talismãs 2 u para TRÁS (o grupo em z CZ + 2): de perfil a placa ficava na frente do olho e do lado da cara; na ficha PERFIL o olho e a bochecha estão livres |
| 8 | rosto | olhos azul-brancos brilhando, bravos (canto de dentro desce para o bico) (frente, perfil, arte) | A | 1 por lado | 2,5 × 1,5 u, y 40,5–42, x ±1…±3,5 | pintura: 3 × 2 tx na FRENTE até a quina (em cima [V escuro, branco, branco], embaixo [branco, branco, azul]: o azul no canto de FORA de baixo emenda no azul do lado e o branco desce para o bico — com o azul no canto de dentro lia pupila olhando o bico, vesgo) e 2 × 2 no LADO: o branco segue contínuo pela quina; glowmask; pálpebra brava em peça (rodada do rosto) | 3 × 2 tx; visível nos 2 perfis |
| 9 | rosto | faíscas azuis saindo dos olhos para os lados (frente, arte, quadro CHAPÉU) | B | 1 por lado | do canto de fora do olho até \|x\| ~9,5 e até a aba (y 40–44); no PERFIL correm para trás | **rodada do rosto (r9):** 1 plano 9 × 4 por lado, a raiz no canto de fora de cima do olho (\|x\| 4,5, y 41, z 0), virado 45° para fora e para trás (de frente até \|x\| ~10,9; de lado até z ~6,4): zigue-zague de 1 tx subindo 2 degraus (`##.## / .## ` embaixo, `####` e `##` em cima), no azul vluz 3 (a ponta no 2), na glowmask. Azul e não branco: no branco emendava no olho num serrote branco; com a raiz azul-clara, na piscada o lado do olho parecia aberto. 1 tx: é o risco claro sobre o escuro da aba, como a borda azul do chapéu · **r10 (crítico):** o desenho do crítico, 10 × 4 por lado (`......#### / .....###.. / #######... / #####.....`), traço de 2 tx (beira de cima vluz 1, quase branca; embaixo vluz 3), 1 u mais baixo (y 39–43) — o branco encostado no olho lia serra branca · **r11 (crítico, r10: olho + faísca liam ÓCULOS com o brinco pendurado; de perfil "olho comprido"):** branco só no olho; a faísca no vluz 2 em cima e vluz 3 embaixo, um Z de 6 × 3 (`...### / ..##.. / ###...`, y 42–45: 1 tx ACIMA do olho), num plano a 55° para trás com a raiz 1 tx de cara ATRÁS do lado do olho (z 1); nenhum lance na altura do olho; a ponta a ~4 u do cordão. Escolhido entre 3 no tamanho de jogo (`revisao/f11a_`, `f11b_`, `f11c_`): as de 4–5 fileiras subiam até a borda azul da aba (alça do chapéu) · **r12 (crítico, r11: a ponta de cima ainda encostava na aba):** a fileira de cima perdeu 1 tx de fora (`...##.`) | 2 tx de traço, 10 × 4 |
| 10 | cabeça | cabeça roxo-escura com penas espetadas nos lados, debaixo da aba (todas) | A | — | ~9 × 9,5 × 9,5 u; com as penas da bochecha ±6,5 abaixo do olho | 1 caixa 9 × 9 × 11 (z −2 a 9: o último 1 u é a nuca escura, rente às costas do pescoço — com a cabeça até z 8, de perfil abria uma fresta de fundo de 1,1–1,5 u entre a cabeça e a juba, 264/369 px nos 2 perfis) + 2 planos de bochecha malva 6 × 7 (y 32–39, raiz na quina da cara em z −1, 42,5° para trás, estreitos em cima e largos embaixo): 2 penas de 3 tx com a ponta para baixo, a de dentro clara e a de fora mais escura, separando as 2 (pontas de 1 tx sumiam e de perfil liam fita); a face de TRÁS dos planos (a que se vê de costas) no roxo da juba — em lavanda liam 2 orelhas claras debaixo da aba; as costas da cabeça cobertas pela JUBA (nº 15); cor no nº 34 | pontas 3 tx |
| 11 | rosto | bico amarelo curto com gancho (todas) | A | 1 | 3 u largo, 3,5 alto, sai ~3–3,5 u; de frente triângulo com a ponta para baixo (y 36,5–40); de perfil a crista curva e a ponta cai (u 17,3 = z −4,8, y 37,3) | **rodada do rosto (r9), receita do Cocórion oficial:** base 3 × 3 × 2 presa na cara (y 38–41, z −4 a −2) + GANCHO 2 × 3 × 3 girado 27,5° no topo da base (pivô y 41, z −3), a ponta caindo até y ~37 em z ~−4,3, na frente da maxila; maxila 2 × 1 × 2 (y 37–38) no osso `maxila`, dobra de trás em y 38. Topo claro, o gancho escurece para a ponta (nunca preto: lê boca), lados no laranja vlado. Antes: 1 caixa 3 × 3 × 4 = "bico de dado"; o gancho em pé 2 × 3 × 1 na frente da base lia pilha de caixas no 3/4 · **r10 (crítico):** gancho 3 × 3 × 3 girado 27,5° (o de 2 de largura lia tampa de caneta de frente); de frente um triângulo pintado — em cima ouro, no meio vouro 3 / ouro / vouro 3, embaixo vlado 3 / ouro / vlado 3; lado no vlado 1, só o tx da ponta no vlado 3 · **r11 (crítico: [escuro, ouro, escuro] em 2 fileiras lia T/pino):** a fileira do meio toda em ouro; só a de baixo [vlado 3, ouro, vlado 3] | 3 × 3 + 2 × 3 |
| 12 | rosto | barbelas vermelhas grandes, 2 lóbulos (todas) | A | 2 | cada 3,3 × 4,5 u, debaixo da base do bico (y 32,5–37), os 2 se tocam no meio; de perfil estufam para a frente embaixo | **rodada do rosto (r9):** 2 GOTAS de 2 blocos cada (receita partes.md §3): em cima 2 × 2 × 2 (y 35–37, encostado no meio), embaixo 3 × 3 × 3 (y 32–35), 0,5 u mais à frente (estufa como a ficha PERFIL), os 2 lóbulos se tocando; brilho no alto do meio, beira de dentro 1 tom abaixo, quinas de baixo escuras, face de baixo escura; osso `barbela`. Antes: 2 blocos 3 × 4 × 3 com 1 u de vão = "laço" · **r10 (crítico):** a coluna de dentro dos blocos de cima no vverm 3 (separa os 2 lóbulos); nos 3 × 3 o escuro só nas 2 quinas de baixo, o meio de baixo no vverm 2 e o brilho (vverm 0) na quina de cima de fora · **r11 (crítico: as 2 colunas de dentro no vverm 3 faziam um quadrado escuro sob o bico, "boca aberta"):** colunas de dentro dos blocos de cima no vverm 2; o vinco escuro (vverm 3) só onde os 2 blocos de baixo se encontram | — |
| 12b | rosto | pálpebras (para piscar e para a cara brava da rinha; partes.md §2) | — | 2 | — | **r10 (crítico: 2,95 × 2 × 1,9 quebrava a régua, tamanho quebrado e pixel esticado):** 1 caixa 3 × 2 × 3 inteira por olho (`palpebra_e/d`, osso próprio), escondida dentro da cabeça pela POSIÇÃO (x 1,45–4,45, y 40–42, z 0,05 + DZ); na piscada a animação a traz 0,1 u para fora e para a frente e ela cobre o olho de frente e de lado (`revisao/r10s_pisca_f`, `_34`, `_pe`); roxo da sobrancelha com a beira de baixo escura. Régua r10: 0 % de tamanho quebrado e de pixel esticado · **r11 (crítico: pálpebra escura debaixo da sobrancelha escura lia TARJA):** na cor da cara (vroxo 0) com 1 tx de sobrancelha (vroxo 4) em cima; na piscada anda 0,1 u para FORA (pelo sinal do x do cubo: a lib espelha o x, o `palpebra_e` fica em x negativo) e 0,1 u para a frente — cobre a frente e o lado do olho (`revisao/r11s_pisca_*`) | — |
| 13 | cabeça | crista | — | 0 | escondida pelo chapéu | não existe | — |
| 14 | pescoço | gola de penas lavanda pontudas, do rosto ao peito em V, sobre os ombros e as costas (todas) | A | ~5 pontas na frente | ±7,5 u, de y 39 a 26,5 | pescoço LAVANDA (#b0a0c0; z −3 a 9, roxo atrás); a frente é UM desenho só (`V.gola`, parte_tinta) pintado na frente do pescoço, na frente e em cima do peito: 2 fileiras desencontradas de pontas de 3 tx — embaixo 5 (pontas y 27–29, a do meio a mais baixa), em cima 6 (pontas y 31–32) — com o fundo escuro entre as pontas; 2 planos de pontas dos lados (y 29–37, 1 pena de 3 tx e a fileira de cima desencontrada), raiz na quina da frente do pescoço (|x| 5, z −2,5) e 60° para trás: DE PERFIL a gola lavanda cobre a frente do pescoço de y 30 a 37, caindo sobre o peito (a 25° ficava de quina e de perfil eram 2 fios); a face de trás no roxo da juba. Pescoço 10 × 9 × 12 a partir de y 27 (de y 30 abria um vão branco de perfil entre o peito girado e a cabeça) | pontas 3 tx de base |
| 15 | nuca | JUBA de folhas pontudas logo abaixo da aba, cobrindo as costas da cabeça e do pescoço, as pontas descendo sobre as costas do manto (costas, perfil) | B | massa escura + 3 folhas claras na frente (a do meio a mais longa) | ~18 u de largura (encosta nos talismãs); pontas em y 26–27, V escuro entre elas; fundo #31253a, folhas ~(72, 56, 75) na massa e ~(100, 78, 105) as claras | UM desenho só (`V.juba`, mapa 19 × 15, x ±9,5, y 26–41, parte_tinta) em 2 planos a prumo atrás da cabeça e do pescoço: `nuca` (y 26–36, z 9,2, no osso do pescoço) e `nuca_alta` (y 35–41, z 9,1, no osso da cabeça, sobrepondo 1 u atrás do de baixo: emendados topo com topo abriam um fio de fundo de 2 px na emenda); a faixa de cima só massa escura, nenhuma folha; na frente 3 folhas claras em lente (a do meio uma LANÇA 5 → 3 → 1 px com a ponta em y 27 — descendo 1 px até y 26 pingava um fiapo), separadas por V escuro; beira de cima e da esquerda 1 tom mais clara (a luz). Escolhido no tamanho de jogo (`scratchpad/juba_j14`) contra 9 desenhos (J5–J13: barras, morcego, abóbora, máscara); o crítico pediu 2 fileiras de folhas — as de 2 fileiras (J8, J11) liam escama ou máscara, por isso ficou a J14. Largura inteira até |x| 9,5: com os 2 cantos de cima vazios (para fugir do braço), de costas abriam 2 buracos de fundo de 667–777 px entre a juba, o talismã e o ombro. Antes: nuca de 12 × 10 com 2 pares de traços 2 × 1 lia CARINHA e as costas da cabeça lisas liam caixa (crítico, 5ª passada) | folhas ≥ 3 tx · **rodada da gola (g1), substitui o desenho acima:** as 3 folhas de cabeça redonda liam GOTAS numa LAJE (crítico, 6ª passada). Agora a receita da gola da frente: pontas de 3 tx com a ponta para BAIXO em 3 fileiras desencontradas — A (5, debaixo da aba, no tom da massa, as 2 de FORA descendo 2 u a mais em ponta para o ombro), B (4, mais claras, pontas em y 30–31) e C, a LANÇA do meio até y 27 —, a PIRÂMIDE da ficha COSTAS com a beira de baixo em zigue-zague sobre o dorso; o pixel que aparece entre 2 folhas de cima é o fundo escuro (claro, lia listra = barba); beira de baixo de cada folha 1 tom abaixo, a de cima 1 acima. Escolhida entre 4 no tamanho de jogo (scratchpad r9/juba_var). Buracos de fundo de costas 0 (com as pontas de fora curtas, 413 px entre a juba, o talismã e a asa); rinha 3/4 de costas 88 px em 2 frestas (antes 0) · **TRAVADA NA k3 (04/12, crítico k3, nuca 7,5):** conflito escrito entre a decisão do dono (a cauda aparece de costas) e a ficha COSTAS (desenhada sem a cauda). Na ficha PERFIL o alto da cauda fica em 34,2–34,6 u, de 3,5 a 12 u atrás do pescoço; em 3D, com essa cauda, a nuca visível de costas vai de 38,7 (a aba) a 34,5 u — no modelo, de 38 a 34,2 u (5 linhas). As 5 folhas grandes da ficha COSTAS não cabem nessa faixa: ficam 5 pétalas de 3 tx com a fileira de pontas em serra escura. Pintura testada 4 vezes (t10, k2, k3 + 3 maquetes do crítico) e geometria 2 vezes (gola de trás a 45° e 30°); baixar a aba ou a cauda afasta da ficha. Não reabrir sem pedido do dono |
| 16 | tronco | manto azul-marinho sem manga (todas) | A | 1 | ombros ±8 em y 30–31; fundo 12,7 u (peito estufado) | 2 caixas (peito 16 × 8 × 13, cintura 16 × 12 × 12) | — · **rodada do tronco (t1), matéria:** `V.mat` (parte_tinta) — passagem entre 2 tons em TRAÇOS verticais de pano de até 3 px, só na faixa de passagem (25–75 %); o peito pega luz em cima e 1 px claro por fora do V, escurece para a faixa e para a quina; a cintura escurece para baixo |
| 17 | tronco | debrum dourado: gola em V até a faixa e cava dos ombros (frente, perfil, arte) | A | 1 | faixa ~1,5 u | pintura. V: 2 tx, de (±7, y 30) ao medalhão (±3, y 26,5), nascendo DEBAIXO da gola (acima dela lia "chifres" de ouro), marinho dentro e fora. CAVA: 2 tx de ouro vivo na frente da raiz da asa fechada (lado do peito, z −5 a −3, y > 24), passando por cima do ombro (face de cima) — de perfil fica à mostra na frente da asa, como a ficha (a laje ocre de 6 × 3,5 lia ombreira) | 2 tx |
| 18 | tronco | faixa de corda marrom de 3 voltas (todas); DE COSTAS: 3 u de faixa à mostra, a juba acima e, abaixo, a raiz da cauda entre as 2 metades do leque (o sino saiu em 04/12) | A | 1 | y 22,5–25,5 | 1 caixa 16 × 3 × 15 (z −7,5 a 7,5, inflate 0,05) rente ao tronco com as voltas pintadas: atrás vai até 7,5 porque as costas do peito girado inclinam para trás (z 6,2 → 7,0) e com 6,5 tapavam o alto dela (de costas só 1,3 u à mostra); dos lados, do z −3 para trás, passa debaixo da asa e é pintada como a dobra da asa (nº 42) — com 17 × 15 passava por cima da asa como uma tábua; as costas do peito acima dela em roxo-escuro (ficha #31253a; o marinho deixava o V da juba solto) | 3 tx · **rodada do tronco (t1):** CORDA torcida — fios em diagonal de passo 4 (escuro, médio, claro, claro) deslocados 1 px por volta, a volta de baixo 1 tom abaixo (1 px escuro a cada 3 lia xadrez) |
| 19 | tronco | medalhão: anel dourado + disco marrom-escuro + raio amarelo (frente, perfil, arte) | B | 1 | Ø 4 u | 1 peça 6 × 6 × 1 pixel a pixel (M3, escolhido entre 4 desenhos no tamanho de jogo), raio amarelo (tom claro, brilha) · **régua final (m1):** o miolo do disco passou do marrom-escuro da rampa da corda para o `vmarrom` 2 (#7a4a34): a ficha mede o miolo (112, 67, 52); o escuro de antes lia furo preto e dava o maior salto de luz da frente | raio 1–2 tx claro sobre escuro |
| 20 | tronco | tabardo azul-ardósia com borda dourada e raio amarelo, ponta em V (frente, perfil, arte) | A | 1 | 5 u de largura com a borda (medida de novo pelo crítico; a 1ª leitura, 7 → 9, contava o manto), da faixa (y 22) à ponta (y 7,5) | 1 plano 6 × 16 no osso `tabardo` (|x| 3: +20 % sobre a ficha para caber a cunha do raio; com 9 u o manto sumia), ponta em V; borda dourada de 1 tx; o raio da ficha pixel a pixel: cunha de 3 tx em cima, degrau, cauda fina em ponta; no amarelo do medalhão (`vraio` 1, #fcc242 desde a rc2: o âmbar da ficha, matiz 41°; era #ffe03c, limão): os 3 raios do bicho num amarelo só | raio 1–3 tx |
| 21 | tronco | saia de penas roxas com pontas e debrum dourado na abertura (frente, costas, arte) | A | ~6 pontas | até y 8–10 | a caixa da cintura + 4 planos de pontas (o de trás saiu: a massa da cauda cobre); o roxo só dentro da abertura do manto (nº 35) | — · **rodada do tronco (t1):** o miolo de cada pena mais claro, a beira junto do entalhe mais escura, a raiz no tom do manto (pintura.md §8), em traços de 2 px |
| 22 | asa | asa FECHADA lavanda pendurada do ombro ao joelho, abrindo em sino (frente ±16,3, perfil ~13 u) | A | 2 | do ombro (y 31) a y 8; até x ±16,3 | conjunto `asa_fechada_*`: 2 planos em sino de 24 u (y 7–31): o da FRENTE nasce rente ao lado do tronco (\|x\| 8,1, z −3) virado 62,5° — de perfil ficam 4 u de manto e a cava à mostra na frente da asa —, o de TRÁS nasce atrás do peito (\|x\| 6,5, z 9) virado 52,5° — de costas a beira de dentro fica em \|x\| 6,5; os dois se encontram na beira de fora (±16,5, z 1,3); onde o sino estreita, o vão entre eles é a dobra pintada (nº 42) (com as raízes nas quinas do corpo lia "caixa com poncho"); pontas de 3,5 tx em serra; meia largura de frente medida na ficha: 9,2 (y 31) · 9,5 (30) · 11,4 (26) · 13,3 (24) · 14,7 (22) · 16,3 (16–18) · 15 (14–7). OMBRO: 1 plano por lado 12 × 9 (z −3 a 9, y 22–31) rente ao lado do peito (\|x\| 8,15), a prumo — de perfil fecha o V entre os 2 planos do sino, onde apareciam o lado e o alto do peito (lajes cinza e azul); no tom mais claro da lavanda (de lado a luz é ~0,6 e os planos do sino pegam ~0,73: no tom 1 saía cinza; aberto 10–35° ficava mais escuro e lia triângulos — `revisao/o_ang*`, `o_t0*`, `o_t10*`), com as 2 fileiras de pontas · **rodada da asa (a1–a4, 04/12):** a cor saiu do lavanda azulado (#c0afd0, matiz 271°) para o ROSADO medido na ficha (asa fechada #b699ad e #b996ac, 2ª fileira #a38699, peito #b08ea6: matiz ~320°) — a rampa `vlavanda` inteira girada para 315° (asa, gola e peito são o mesmo material na ficha); a pintura das 3 fileiras (nº 36); 1 saliência por fileira na beira de fora; embaixo as pontas lavanda (y 9) e, na metade de dentro, as rêmiges roxas pontudas até y 7 (antes retângulos: pingos); o alto do plano de trás desce 3 u para as costas (ombro sem prateleira) | 24 × 11 u; perfil 13 u |
| 23 | asa | asa ABERTA (EM RINHA): coberteiras lavanda em cima, primárias lavanda longas na ponta, rêmiges roxas embaixo | A | 2 | ~42 u do ombro à ponta (medida do crítico na ficha EM RINHA; a 1ª leitura, 46, contava o arco) | conjunto `asa_aberta_*` em 3 ossos (ombro → meio → ponta), 5 planos por lado; as 5 primárias ESCALONADAS como na ficha EM RINHA — a de fora (beira de ataque) 18 u, 2 u mais curta a cada pena para dentro (16, 14, 12, 10) — com ponta em bico em degraus 5 → 3 → 1 px (com 18/18/16,5/14,5/12,5 e ponta em rampa liam 5 faixas iguais) · **rodada da asa (a3–a4):** as rêmiges eram um pente a prumo no vroxo (quase preto); agora um LEQUE que irradia de um centro acima do ombro (\|x\| 2, y 40): a prumo perto do corpo (−72°), para fora e para baixo no punho (−38°), penas de ~7° (3–4 u) com a ponta em V, no malva da ficha (vlavanda 4, a ponta no vroxo 1,2, divisa vroxo 2,4). Asa esticada: a mão não sobe mais (ASA_E ponta +25° → −10°) e as primárias ficam num leque de 20° (+6° a −14°), a de fora a mais longa; asa erguida: o leque de 32° girado 20° para a cabeça (testados −20/0/+20, `revisao/pdA_*`, `pdB_*`): as primárias em pé, inclinadas para o chapéu, sem cruzar a aba. Curvar a ponta inteira sobre o chapéu foi descartado na rodada e7 (atravessa a aba). **a8 (crítico a4: na erguida as 5 primárias paralelas a prumo liam MÃO ESPALMADA):** leque RADIAL, raízes juntas no punho (y 18–24), eixos abertos 45° (+44° a −1°), a mais longa por fora (18), a de dentro 13; testados 3 giros (`revisao/a5a_`, `a6_`, `a7_`), escolhido o leque em pé. O bico roxo de 1 tx lia pontinhos soltos e saiu. O braço das 2 asas abertas ganhou coberteiras miúdas em V de 3 tx na face de cima e na da frente (lia tábua lisa) | 40,5 u do ombro (96 %) |
| 24 | asa | penas roxas aparecendo por baixo da asa fechada | B | — | ponta de baixo | pintura roxa só na metade de DENTRO da beira de baixo dos planos em sino; as pontas de fora seguem lavanda até y 8 | 5 tx de altura |
| 25 | cauda | foices roxo-escuras arqueando do traseiro e caindo quase até o chão, com SELA vazia entre as costas e a cauda (perfil, arte grande, EM RINHA; a vista de COSTAS da ficha tira a cauda só para mostrar as costas — o dono, 04/12) | A | 5 | nascem abaixo de y 24, pico 6–8 u atrás da raiz, beira de cima ≤ y 35, a de baixo até y 3–4; na arte 3/4 e no EM RINHA a cauda abre num LEQUE grande ao lado do corpo, com os raios à vista | o PERFIL é um MAPA pixel a pixel tirado da ficha PERFIL (1 plano 22 × 37 no meio, z 8–30): 5 foices largas em cúpula, cada uma com a ponta em degraus (4 → 3 → 2 px) CAINDO; entre as empilhadas, 1 px escuro dentro da forma e 1 px claro em cima da de baixo — vão só entre as pontas penduradas (com largura em fórmula davam contorno serrilhado, ganchos de 1 px e "espinhos"); rampa própria `vcauda` (calibrada pela luz do lado, ~0,6: tons 2, 1 e 4 dão o corpo #463448, a beira clara e o contorno da ficha); raiz numa caixa 6 × 8 × 5 escondida (uropígio, no osso do CORPO: na briga a cauda gira e a massa ia junto, furando o sino); a frente da F2 e da F3 desce 1 u (z 10 → 9) de y 21 a 27 — de perfil ficava uma fresta de fundo de 1 u entre a beira de trás da asa fechada e a cauda (320 px nos 2 perfis; na ficha PERFIL a asa encosta na cauda). Os 2 LEQUES de antes saíram (28 texels opacos cada: na briga uma linha de 1 px, fio pendurado). Na briga o plano inteiro vira −80° para o lado da asa erguida (de frente para a câmera da ficha EM RINHA, a cauda aberta embaixo com os 2 ⚡), baixa só 15° no próprio plano e sobe 1,6 u: com 40° e 5 u para baixo descia 7,1 u abaixo do chão (crítico, 5ª passada); a −70° a asa erguida tapava 1/3 dos raios. Texel mais baixo em y 0,6; nenhuma foice em z < 10 acima de y 24 (a sela). **Rodada c1 (04/12), pedido do dono** ("Ele de costas está estranho, na imagem oficial mostra as costas dele completamente lisa sem a cauda, não leve isso em consideração dentro do modelo assim, é para mostrar ele de costas sem a cauda, mas ela faz parte do design dele"): o plano único do meio (de costas, de quina, sumia) virou um LEQUE de 4 planos (partes.md §9), com o mesmo mapa do perfil repartido — as foices de CIMA (F1, F2 com o raio 1) num par aberto ±15° (raiz |x| 1, 23 u), as de BAIXO (F3 com o raio 2, F4, F5) num par aberto ±32° (raiz |x| 2, 26 u); cada plano tem o comprimento do mapa ÷ cos(abertura), arredondado, e cada coluna lê o mapa em z = 8 + d·cos, então de lado cai em cima do perfil medido. Testados ±12/±25 (de costas os planos de quina liam listras) e ±15/±32 (escolhido). De costas a ponta de trás das foices de baixo chega a |x| 15,8. Isso decide também o CONFLITO 1 (cauda no 3/4 parado): pela arte grande, a cauda abre e aparece atrás da capa com os raios. A raiz (uropígio, 6 × 8 × 5) agora à mostra de costas entre as 2 metades: penas curtas em 2 fileiras desencontradas (lisa, lia túnel). Na briga a cauda gira −95° (a −80° um plano de baixo ficava de quina no 3/4 de costas e pendurava fios até o chão) · **r11 (crítico, c3: as pontas de baixo dos planos de ±32° viravam FIOS pendurados até o chão de costas):** F3, F4 e F5 terminam no tornozelo (y 8, 6 e 7), com 3 px de largura, curvando para TRÁS; de costas as pontas leem penas em diagonal. Testada abertura de 24° para o par de baixo (no 3/4 de costas o plano de perto fica quase de quina a 32°): a diferença foi pequena e a cauda some mais de costas e no 3/4 de frente — ficou 32° · **r12 (crítico, r11: no 3/4 de costas o plano de baixo de perto ainda lia lâmina fina):** o par de baixo TOMBA 30° para fora, no próprio comprimento (giro em z, pivô na raiz, y 22), cada plano no seu osso (`leque_<nome>_<lado>`: o osso dá a abertura em y; com os 2 giros no mesmo cubo o z era aplicado por último, em volta do eixo do mundo, e a ponta de trás subia ~3,5 u). Testados 17,5° e 30° (`revisao/r12c_*`, `ct30_*`): com 30° o 3/4 de costas mostra a face com os raios inteiros, e de costas o leque abre como saia de penas; de lado quase não muda (`revisao/r12f_*`) | corpo ≥ 5 tx · **TRAVADA NA k5 (04/12, crítico k5, cauda 7,5: perfil 8, 3/4 de costas 7,5):** de quina, o gancho do perfil É a ponta que pende no 3/4 de costas (a mesma coluna de texels). k3: 3 ganchos de 3 linhas, F3/F4 acabando em y 856/820 da foto de 900; k4 (toco, base 6 px em y 11): beira reta com degraus no perfil (o BLOCO), descartada; k5: ganchos de 2 linhas, y 844/808, no jogo 2 px mais curta. Ganha o perfil (vista da ficha; o 3/4 de costas não tem vista). Tombo do par de baixo já testado (30°, 12,5°, 0°: de frente abria 2 abas roxas até \|x\| ~20). Não reabrir sem pedido do dono |
| 26 | cauda | raios amarelos nas foices (perfil, quadro CAUDA ENERGIZADA) | A | 2 | ~10 × 4,2 u cada (medida do crítico) | pintura no mapa da cauda (rc1): o ⚡ da ficha PERFIL tirado na grade do modelo (4,84 px/u), K15 de 11 × 5 tx: traço longo até a ponta de trás, dente para cima, degrau, traço da frente descendo até a ponta; corpo e dentes com 2 px, só as pontas com 1. O de baixo é IGUAL ao de cima, dente para cima, como na ficha (rc2; espelhado lia pistola). Raio 1 na F2 (linhas 9–13, col. 6–16), raio 2 na F3 (linhas 17–21, col. 7–17), vraio 1 na glowmask. Antes: H2+ de 10 × 6 (bolota de costas) e o K3 do crítico (1 px, lia fio) | 11 × 5 tx cada (2 px no corpo) |
| 27 | perna | canela amarelo-alaranjada com escamas (todas) | A | 2 | 3 u de grossura, visível de y 9 a 2 | 1 caixa 3 × 8 × 3 + anéis de escama de 1 tx a cada 3 (y 3, 6, 9) no tom VIZINHO, em tons inteiros (o PC.tom arredonda: os 1,5 e 2,3 de antes viravam o mesmo 2 e a canela saía chapada); no amarelo-ALARANJADO da ficha (rampa `vlado`, matiz 38°: o ouro, de lado, lia mostarda #8d671c) · **rodada das pernas (p1–p2, 04/12):** 4 × 8 × 4 (a ficha FRENTE mede ~3,9 u; com 3 a perna lia palito); na frente os anéis em ARCO (sobem 1 tx a cada 2 para os lados) e as 2 quinas de lado 1 tom abaixo | anel 1 tx |
| 28 | perna | coxa | — | 2 | escondida na saia | 1 caixa roxa dentro da saia (só para a dobra da briga) | — |
| 29 | pé | 3 dedos + dedo de trás, garras marrom-escuras curvas (todas) | A | 4 por pé | pé de ~13 u do dedo de trás à ponta; abertura grande | pé chato 2 u + 3 dedos de 2 u (vãos entre as pontas) + dedo de trás; dedos AMARELOS, a garra marrom-escura só no último 1 u, por baixo e, na face da ponta, só na linha de baixo — a garra curvando para baixo (com 2 u de ponta escura os dedos liam pretos no jogo; com a face da ponta inteira escura, de frente os pés liam 2 blocos pretos); nas faces de LADO o amarelo-alaranjado da canela (`vlado`: o ouro na luz de lado saía mostarda, #906a1d) · **rodada das pernas (p1–p2):** a ficha abre o pé ~11 u de garra a garra, com garras GRANDES marrons curvando para o chão. Massa 4 × 2 × 4, dedo do meio 2 × 2 × 6, o de fora 2 × 2 × 6 aberto 55°, o de dentro 2 × 2 × 5 aberto 30° (de frente o pé vai de \|x\| ~2,5 a ~12, o vão da ficha entre os pés), o de trás 2 × 2 × 3. A garra: os 2 u da ponta na rampa nova `vgarra` (marrom da ficha: mediana (92, 63, 55)), o alto claro, a face da ponta com a linha de baixo escura. O vescuro de antes lia preto · **p3 (pedido do crítico, nota 6,5):** de frente as garras liam "tamanco" (bloco marrom reto). Agora a garra é um GANCHO pintado: o alto claro (`vgarra` 1,2 no dedo do meio), o lado marrom só em cima (y ≥ 1) e escuro no último 1 u, a face da ponta clara em cima e escura na linha de baixo — a ponta curva para o chão sem peça nova. O pé abre ~8,5 u de garra a garra contra ~11 na ficha: aceito, abrir mais fazia os pés se cruzarem na briga | garra 1 u |
| 30 | pose | parado: peito estufado, cabeça à frente (o bico ~2,5 u atrás da frente do medalhão), chapéu 15° para trás e rolado no máximo 2,5° para o lado direito (o olho visível de perfil manda) | — | — | — | `idle` sem giro no peito; cabeça −2,5°; chapéu rolado 2,5° | — |
| 31 | pose | EM RINHA: agachado, pernas abertas e dobradas, uma asa erguida, a outra esticada, cauda erguida | — | — | — | `briga` (prova de dobra, `ferramentas/anim_esboco.py`): corpo 8° para a frente, cabeça 8° de volta; asa DIREITA erguida — o braço quase em pé (77,5°, aberto 12,5° para fora) e varrido 35° para trás, o meio a 75° por cima do ombro, a ponta 80° e girada 30° no próprio eixo (~120 poses medidas, `revisao/t_*`): as rêmiges apontam para FORA e para cima, como a ficha, e deixam a cauda à vista (com o braço a 45° elas caíam sobre a cauda: 969 px dos raios); em pé a 90° o braço passava pela juba (varrido ≥ 35°) ou pela bochecha (≤ 40°), medido com os texels opacos dos planos; alto da asa y 48,9, abaixo do ápice (50,6). FALTA (rodada da asa): a ficha EM RINHA põe a asa erguida ~4 u ACIMA do ápice, curvando para o chapéu; aqui ela não curva e lê "braço com a mão espalmada" (crítico, 6ª passada, que retirou a meta "nada acima do ápice"). Asa ESQUERDA esticada: a "pá caída" saiu, mas a ponta NÃO segue a linha da asa — a mão sobe ~32° e as primárias caem ~40° (medida do crítico na foto): rodada da asa. Talismã direito a 0° (pende na frente do braço; a −10° as cobertas ainda passavam por ele), o esquerdo jogado para trás (−55°: pendendo para a frente fechava com a cabeça e a asa um buraco de fundo de 1 522 px). Cauda: nº 25. Pés no chão (y 0,03). Sem nada atravessando: só as raízes de propósito (asa × peito na junta, saia × coxa) | — |
| 32 | efeito | arco elétrico entre as pontas das asas (EM RINHA) | C | — | — | fora do modelo; partícula no jogo, se o dono quiser | — |
| 32b | asa | ponta das primárias azulada pela luz do raio (EM RINHA) | C | — | reflexo do arco | fora do esboço: é luz do efeito, não cor da pena (nas vistas paradas a ponta é lavanda); volta à mesa na rodada da asa, se o arco virar partícula | — |
| 33 | ? | na arte grande, atrás do ombro esquerdo: uma pena curva com um 3º talismã pendurado | C | 1 | só nessa imagem | lido como a ponta de uma foice da cauda vista por trás; o 3º talismã não aparece em nenhuma vista → fora (perguntar ao dono se for de propósito) | — |
| 34 | rosto | massa de cor da cara: testa e meio cinza-roxo médio (#62587b–#6d5972), bochecha e garganta malva (#a3889d–#b299a9) (frente, arte) | A | 1 | malva de y 39 para baixo; DE PERFIL o lado da cabeça é malva claro (ficha PERFIL) | pintura (rampa vmalva nova); escuro só na sombra da aba e no V do olho; rodada do rosto (r9): o LADO da cabeça em malva claro (1,4) da bochecha até a altura do olho, atrás dele (até 7 u da quina; os 2 u de trás e o que fica abaixo de y 37 no 2,2), a sombra da aba e a nuca no roxo — com o lado roxo, de perfil a cara lia buraco escuro; a TESTA (y 42–44) deixou de ser uma faixa preta de lado a lado (lia viseira): sobrancelha escura em cima de cada olho e a pena da testa em V mais clara no meio | — |
| 35 | tronco | manto marinho continua abaixo da faixa, dos lados do tabardo, abrindo em V invertido com debrum fino (frente, arte) | B | 1 | debrum de |x| 4,5 (y 21) a 7,5 (y 12) | pintura da cintura: debrum dourado de 2 tx em 3 degraus, roxo só dentro da abertura | 2 tx · **rodada do tronco (t1):** dentro da abertura, as penas roxas com 2 px de sombra debaixo da beira do manto; o debrum clareia em cima |
| 36 | asa | asa fechada em 3 fileiras de penas com 3–4 pontas cada (frente, perfil) | B | 3 fileiras | — | esboço: 2 linhas de sombra em V pintadas; rodada da asa: 1 plano por fileira, 0,5–1 u para fora · **rodada da asa (a2):** `V.penaAsa` (parte_tinta), usada pelos 2 planos do sino, pelo ombro e pelo lado do tronco: 3 fileiras de penas largas (5–5,5 tx, 2–3 por fileira) com a ponta em V (y 23, 15,5 e 9), 1 tx de sombra debaixo da ponta de cima, divisa e beira clara de contraste baixo; o plano da frente com as penas abrindo para fora embaixo, o de trás descendo para trás (a diagonal do PERFIL). Penas de 3 tx (a1) liam franja de listras | — |
| 37 | cauda | ~~de costas, a massa da cauda em SINO de 5 pétalas (costas)~~ | — | — | — | **SAIU (04/12, pedido do dono)**: a vista de COSTAS da ficha tira a cauda só para mostrar as costas; o sino (1 plano 20 × 16 rente atrás da faixa) copiava dela o que a cauda tapa e escondia a cauda. De costas agora aparece o leque (nº 25) | — |
| 38 | chapéu | ponta DOURADA no ápice (frente, perfil, costas: #f6c769, o ouro da palha da aba) | B | 1 | ~2–3 u de cima | as 2 linhas de cima dos painéis em ouro + TAMPA dourada 3 × 1 × 3 fechando a ponta: juntas formam um bico dourado (só a tampa lia tijolo solto); painéis cortados a 17 u da geratriz (a 17,5 as pontas saíam pelos lados da tampa e liam um X; amassados no ápice, deixavam 2 furos que liam olhinhos) | — |
| 39 | nuca | nuca roxa em V cobrindo o manto entre as asas, acima da faixa (costas) | B | 1 | — | a juba (nº 15) desce até y 26; abaixo dela, até a faixa, as costas do peito em roxo-escuro (#31253a da ficha, nº 18) | — |
| 40 | chapéu | filete dourado entre o topo escuro e a palha (frente, CHAPÉU) | C | 1 | fino | FEITO (acessórios): a 7ª linha do painel (j = 6) em ouro 1,6, entre o topo escuro e a palha; 1 tx, risco claro sobre escuro | — |
| 41 | chapéu | contas do cordão do talismã (frente, quadro TALISMÃS) | C | 2–3 por cordão | — | FEITO (acessórios): o cordão em ouro com 1 conta clara (tom 3,4 contra 0,8) a cada volta de 1 u, de frente e de lado; o alto e o baixo do cordão lisos | — |
| 42 | asa | de perfil, a asa fechada é UMA capa lavanda contínua do ombro às pontas (perfil) | B | 1 | — | o vão entre os 2 planos do sino (lado do tronco do z −3 para trás: cintura, peito até y 25 e faixa) pintado como a DOBRA da própria asa: lavanda um tom abaixo dos planos, as mesmas 2 fileiras de pontas (y 16 e 22,5) e as rêmiges roxas embaixo (y < 12). Com roxo chapado e a faixa marrom à mostra no vão, a asa ficava cortada em duas e o alto lia uma laje cinza solta. Acima de y 25, o ombro da asa lavanda com a sua fileira | — |
| 43 | manto | lados do manto, de frente: por fora do debrum (abaixo da faixa) e do V (no peito, |x| 6,5–8), o ROXO-ESCURO até a asa (#3c2d4a; #2d2435 no peito); entre o tabardo e o debrum, o MARINHO (#454a80) | B | 2 faixas | ~2,5 u | FEITO (mt1): cintura dentro do debrum vmarinho, por fora vroxo 2,8–3,1; peito |x| ≥ 6,5 vroxo 2,8+, |x| 5,5–6,5 marinho 1 tom abaixo (o degrau). Antes estava trocado (roxo dentro, marinho fora) e o manto lia retângulo azul chapado até a asa | — |

**As 3 coisas que fazem reconhecer de longe:** o chapéu cônico com o anel de raio; os olhos azuis brilhando debaixo
da aba; a cauda de foices roxas com raios (e as asas lavanda em sino).

**Forma dominante pintada:** o V dourado do manto, que desce dos ombros até o medalhão e continua pelas bordas do
tabardo — atravessa peito, faixa e tabardo como uma pintura só.

**Paleta (8 quadrados da ficha):** creme #f8e0c0 · lavanda #b0a0c0 · roxo #504058 · marinho #505080 · marrom #805040 ·
vermelho #c83028 · ouro #f8c048 · azul #7898c8.

## Plano de movimento

| parte | ossos e pivô | `idle` | `walk` | `briga` | `dor` |
|---|---|---|---|---|---|
| cabeça | `cabeca` no pé da nuca | respira ±2°, olha de lado | balança com o passo | abaixa e olha por baixo da aba | joga para trás |
| chapéu | `chapeu` no centro da aba | rolado 5° (pose), balança com atraso | balança | firme | escorrega para trás |
| talismãs | `talisma_e/d` no cordão | balançam com atraso | balançam | balançam forte | balançam |
| bico | `maxila` | fecha | — | abre em estalo | abre |
| barbelas | `barbela` debaixo do bico | balançam | balançam | balançam | balançam |
| asa | `asa_aberta_*`: ombro → meio → ponta · `asa_fechada_*`: ombro | fechada (aberta em escala 0) | fechada, balança | ABERTA (fechada em escala 0): uma erguida, a outra esticada | meio aberta |
| cauda | `cauda` na raiz (a massa fica no corpo); os 4 planos do leque no osso | balanço lento | balança | vira −95° para o lado da asa erguida, mostrando os ⚡ | cai |
| tabardo | `tabardo` na faixa | quase parado | balança com o passo | balança | — |
| pernas | `coxa → canela → pe`, na raiz | retas | passo | agachado, abertas | dobram |

**Por que dois conjuntos de asa** (`partes.md` §7.0, regra 4): a asa fechada da ficha é uma capa em sino, larga de
frente E de perfil, que cai do ombro ao joelho com as pontas para baixo; a asa aberta é uma asa de voo de ~46 u com as
penas apontando para fora. Dobrar a aberta deixa as penas no plano da frente (dentro do corpo) ou de quina — a capa não
sai da dobra. Os dois conjuntos são feitos e aprovados juntos, como no Braviary, Pidgeot, Decidueye e Corviknight.

## Régua do esboço (portão 3) — as ATENÇÕES e o porquê

`medir_estilo.py --blocos 2,6 --esboco` (03/12, 6ª versão do esboço, `revisao/regua_esboco6.txt`): 8 PASSA ·
3 ATENÇÃO · 0 REPROVA; 57 peças (38 sólidos, 19 planos), 71 cubos no Blockbench (saíram os 2 leques da cauda, entrou o
2º plano da juba); altura 55,7 u (1,34 texel por pixel do jogo: a aba subiu 2 u para o olho aparecer de perfil;
dentro de 1,5).

- **planos ÷ peças 33 % (≥ 35 %)** e **planos ÷ peças da cabeça 14 %**: a régua conta os 8 painéis do chapéu (1 u de
  grossura, recortados em triângulo) e a tampa dourada como sólidos da cabeça. São placas de encosta, como as do chapéu
  do Shiinotic; contados como planos, o galeto inteiro fica em 47 % e a cabeça em 52 %. Painel de 0 u não serve: a face
  de baixo (1 tx) é a borda azul que brilha (traço nº 5).
- **caixas de massa na cabeça 9 (1 a 3)**: a mesma conta — a caixa de massa (9 × 9 × 11) + os painéis e a tampa do
  chapéu. A cabeça de verdade é 1 caixa, com bico, maxila e barbelas.

## Conferência medida do esboço (rodada e7)

- **Nada atravessando** nas 3 poses (idle, briga, aberto): sólidos × sólidos (`CRUZAM`) e os texels opacos dos planos
  dentro dos sólidos (`OPACO`, passo 0,5) — só as raízes de propósito (tabardo × faixa, gola × peito, bochecha ×
  cabeça/pescoço, penas da asa × o próprio braço, contorno da cauda × massa, asa × peito na junta, saia × coxa na
  briga). No passo 0,25 sobram 2 raspões abaixo de 0,1 u, invisíveis: contorno da cauda × pescoço 0,08 u (idle) e
  bochecha direita × braço da asa 0,06 u (briga).
- **Chão:** pés em y 0,03; cauda na briga em y 0,6.
- **Raios da cauda à vista (rodada e8, desenho H2):** 1 909 px amarelos no 3/4 parado (meta ≥ 1 800), 2 428 na rinha 3/4
  (os 2 ⚡), 6 109 no perfil (os 2 inteiros). Só a pintura da cauda mudou na e8: a geometria, os cruzamentos e o chão são
  os da e7; de costas na rinha e no 3/4 de costas da rinha, 0 px de fundo.
- **Buracos de fundo (branco fechado ≥ 20 px):** costas 0; perfil só o olho e um fio de 62 px (2 px de largura) entre a
  asa e a cauda; rinha só os olhos e 154 px junto do talismã esquerdo; rinha de frente 373 px entre a perna e o pé
  (a perna dobrada da ficha também abre esse vão).

## Régua final (portão 4) — as ATENÇÕES e o porquê

`medir_estilo.py --blocos 2,6` no modelo inteiro (04/12, `revisao/regua_m3.txt`): **11 PASSA · 5 ATENÇÃO · 0 REPROVA**;
66 peças (43 sólidos, 23 planos), 80 cubos no Blockbench.

**A matéria (Etapa 10).** Antes dela, 4 portões de pintura reprovavam (faces chapadas, poucos tons, salto alto): as
rampas eram pintadas em tom inteiro, e o PC.tom arredondava os tons quebrados. Agora `V.materia` (em `parte_tinta.js`)
faz, só nas rampas de pano e pena (`V.MATERIA`) e só nas faces de bloco:
- um degradê de trás para a frente nas faces com 6 tx ou mais de altura (até 1,6 tom; a rampa amarela `vlado` fica sem
  ele: o tom mais claro dela entrava como cor nova e estourava o teto de 50 cores);
- o tom quebrado vira pontilhado em traços de 3 px (o vizinho de cima ou de baixo), nunca ruído solto;
- a cabeça (rosto, olho, bico, barbelas, pálpebras) só leva matéria nas faces escondidas debaixo do chapéu e da juba, e
  os talismãs nenhuma;
- os planos (penas, cauda, juba) ficam sem ela: com o pontilhado as 3 fileiras de penas da asa fechada se apagavam
  (comparado na foto, m2 × m3), e a régua só mede faces sólidas.

As ATENÇÕES que ficam:
- **caixas de massa na cabeça 9** e **planos ÷ peças da cabeça 18 %**: a mesma conta do esboço (acima): os 8 painéis do
  chapéu e a tampa contam como sólidos da cabeça. A cabeça de verdade é 1 caixa.
- **vizinhos que mudam de cor 28,6 % (≥ 30 %, mín. 22 %)**: o manto marinho, o tabardo e o peito lavanda são panos lisos
  na ficha; mais troca de cor ali vira ruído. Está acima do mínimo.
- **salto de luz quando muda 23,0 (≤ 22, teto 23)**: o maior salto é o da frente do peito (o debrum dourado sobre o
  manto marinho, a forma dominante da ficha) e o rosto (olho branco sobre a máscara escura). São os contrastes da ficha;
  baixar o ouro ou o marinho apagava o V dourado.
- **crítico m3 (PODE MOSTRAR, 7/10), 2 retoques sem cor nova:** o plano do ombro da asa caía no tom 0 do rosado
  (#e2cbdc, saturação 10 %) e de perfil lia placa cinza: agora `penaAsa(…, +0,2)`, como o lado do peito. As garras de
  lado: o marrom médio (`vgarra` 1) nos 2 tx de cima e o escuro (`vgarra` 3) só no tx da ponta embaixo — o gancho.
- **juba (m5):** as colunas B de 1 px da fileira A liam "persiana" (riscos escuros verticais): a fileira A virou
  faixa inteira debaixo da aba e as 5 folhas (3, 5, 3, 5, 3 tx) se separam só embaixo, em V (régua igual, regua_m5).
- **cores de uso real 49 (≤ 35, teto 50)**: 14 materiais da ficha (palha, topo do chapéu, ouro, raio, azul do brilho,
  lavanda, malva, roxo, marinho, ardósia, marrom, vermelho, amarelo da canela, garra) em 3–5 tons cada. Nenhuma cor nova
  entra daqui em diante.

## Rodada de detalhes (04/12, depois do "Continue fazendo e seguindo, tem detalhes a melhorar ainda")

O dono não aprovou ainda: pediu para continuar achando detalhes. Auditoria minha, ficha × modelo na mesma câmera
(sobreposição na grade z/y e x/y), nesta ordem:

- **cauda (d1–d4)**, nº 25–26: de perfil era um bolo de foices sem desenho e, de frente, o par de baixo tombado 30° para
  fora abria 2 abas roxas até |x| ~20 (testados 30°, 12,5° e 0°). Agora: MAPA novo de 22 × 37 tx (3 crescentes claros
  com a ponta saltando, faixas de sombra entre eles, 2 foices escuras embaixo e os 2 raios repostos no zigue-zague da
  ficha); pintura por crescente (beira de cima clara, de baixo escura); o leque sem tombo. Sem vãos brancos.
- **olho (d5)**, nº 8: o miolo branco lia olho "de vidro"; a ficha é azul brilhando. Agora o miolo é ciano (`vluz` 1–2)
  com a borda `vluz` 2–3, sem cor nova.
- **asa fechada (w1–w7)**, nº 22, 36, 42: de perfil a asa era uma LAJE lavanda de z −3 a 9, do ombro (y 31) ao joelho
  — escondia o manto, a faixa e a cava. Na ficha PERFIL (medida na grade) a asa desce INCLINADA para trás debaixo de
  um ARCO de ouro (a beira da manga), com o manto e a faixa à mostra na frente. Feito:
  - o osso `asa_fechada_*` tomba 15° com a ponta para trás em volta do ombro (pivô y 27, z 3,75);
  - o plano principal abre a 50° para fora e para trás (de frente cobre a LARG medida; de perfil e no 3/4 mostra a
    face larga, como a arte principal); o de trás vira a beira grossa (|x| 11,5 → 16,5, a 72,5°); a 1ª fileira de
    penas ganhou plano próprio 0,6 u por fora (coberteiras em camada, lei 4) — no lugar do plano do ombro, que saiu;
  - o alto dos planos segue `V.ARCO_CAVA` e `parte_corpo` pinta a cava de ouro em arco por cima (2 tx, `vlado` 1), o
    manto marinho na frente da asa e a faixa até a beira dela; a tira de ouro do alto do ombro saiu (ficava solta);
  - de frente o ombro desce em diagonal (y ~27 em |x| 8); as rêmiges roxas de baixo com pontas de 6 tx (com 4 liam fios);
  - tentativas descartadas: w2 (planos a 82,5° e 57,5°) e w3/w4 (62,5° e 65°) — de lado e no 3/4 a asa ficava uma tira
    listrada, os planos de quina para a câmera.
- **chapéu (h1)**, nº 1: a encosta da ficha é de ~30° (FRENTE: 9 u de subida em 16 de raio) e o cone tinha 35° (13 u
  acima do meio da aba; o galeto com 55,7 u para o alvo de 52). Painéis a 60° da vertical, cortados a 16 u da geratriz;
  a tampa dourada desce junto. As linhas de pintura (palha, filete, raio, ponta) não mudaram.
- **cabeça (h2)**, nº 8, 11: de perfil o olho (40,5), o bico (37–39,6) e a aba da frente (46) ficavam ~1,5 u acima da
  ficha (39 · 36–38,9 · 44,5). A cabeça com o chapéu desce 1 u (`V.DESCE_CABECA`, aplicado depois de montar: a pintura
  usa as coordenadas do script e não muda). Altura final **52,9 u** (alvo 52, 1,27 texel por pixel do jogo).
- **ficou como está:** a corda da faixa em 3 voltas (em 3 tx não cabem 3 voltas legíveis: fica a torção em diagonal); a
  cara ainda um pouco comprida de frente (barbela, bico e olho empilhados; na ficha FRENTE o olho fica na altura do
  bico) — mexer nisso é refazer o rosto aprovado pelo crítico, e de perfil já bate.

- **crítico h2: PODE MOSTRAR, 7/10** (rosto 7, chapéu 7, cauda 7, asa fechada 6,5): de perto no 3/4 a asa a 50° lia
  "pano pregueado" — a divisa escura e o brilho de 1 tx corriam a fileira inteira em cada pena. Conserto (h3, pintura,
  sem cor nova): a divisa só no terço de baixo de cada fileira (separa as pontas), 1 cálamo claro de 2 tx por pena perto
  da ponta, o alto de cada fileira 1 tom mais claro (camadas); as rêmiges roxas descem até y 4 (passam do joelho, como
  a arte 3/4). A cara comprida de frente fica (crítico: no jogo lê a ficha; se o dono apontar, barbela e bico 1 u mais
  altos).

Régua depois da rodada (`revisao/regua_h3.txt`): **11 PASSA · 5 ATENÇÃO · 0 REPROVA**, 66 peças (23 planos, 35 %),
salto de luz 22,4 (era 23,0), cores de uso 50 (no teto: nenhuma cor nova).

## Rodada da nuca (04/12, "...as penas da nuca, que estão como um plano reto e não parece parte dele")

| traço | antes | agora (n5) | por quê |
|---|---|---|---|
| juba de costas (A) | 2 planos a prumo de 19 u (`nuca`, `nuca_alta`), mapa JUBA chapado | `juba_cima`: 3 folhas com 1 tx de vão (a lança do meio a única clara, 2 linhas mais comprida), raiz debaixo da aba (y 42,5), ponta tombada 20° para trás, até y 34 | a ficha COSTAS é o desenho das penas vistas de costas, não uma placa; a pena nasce da nuca e cai |
| cunha escura atrás da cabeça (B, ficha PERFIL) | não existia (de perfil o plano era um fio) | `juba_lado_e/d`: 3 penas rentes ao lado da cabeça, de z 4 a 13, a frente enfiada na cabeça e a ponta de trás abrindo para fora (phi 115°), pontas inclinadas para trás, alto cortado sob a aba | a ficha PERFIL mostra as pontas saindo atrás da cabeça até z ~12,5 em y 34 |
| juba descendo ao ombro (B) | o mesmo plano, até \|x\| 9,5 | `juba_e/d`: 2 penas nas quinas de trás do pescoço, abrindo 25° até \|x\| 8,6 em y ~31 | os talismãs ocupam \|x\| ≥ 9,5 até y 29,5 |
| miolo da juba abaixo de y 34 | o plano | pintado na face de trás do pescoço (2 folhas com fundo escuro no meio, `V.nucaCostas`) | a cauda sobe colada às costas (z 9,0 em y 29; 10,7 em y 32; 13,5 em y 34, entre \|x\| 1 e 5): de costas ela cobre o miolo; nenhum plano cabe ali sem cruzar |

Conferência: cruzamento texel opaco por texel opaco (juba × cauda, asas, gola, talismãs, chapéu, cabeça, peito) em 8
instantes do `idle` e 8 da `briga`: nenhum. Na briga o pescoço vai à frente e a pena de cima da cauda abre para o lado:
as 2 penas de baixo pararam em y ~31. Um plano tem 1 face no Blockbench (`north`): a pintura vale pelos 2 lados.
Tentativas descartadas: n1 (a pintura caía na face que não existe: tudo escuro), n2–n3 (faixa curta de pontas atrás do
pescoço atravessava como barra; penas de 3 tx sem degradê liam placa).

Crítico: n5 REPROVADO 5/10 (de costas a lança clara de cima emendada na do pescoço lia COLUNA, nenhuma folha se lia).
n6, só pintura e 1 giro: a lança do pescoço saiu (2 folhas com fundo escuro no meio); receita da gola em todas as
folhas (miolo num tom, beira clara de fora, ponta em V, 1 tx de vão entre as 3 folhas de cima); cunhas a 115°, saindo
~2 u da linha do pescoço de costas. **PODE MOSTRAR, nuca 6/10.** Pendente dito pelo crítico: no tamanho do jogo, de
costas, a juba ainda lê mais "capuz escuro com dobras" que folhas pontudas (beira e ponta de 1 tx = 0,75 px). A n7
(folha pelo preenchimento, tons alternados) quase não mudou no jogo e foi descartada; se o dono pedir, o próximo passo
é folha maior (4–5 tx) com vão de 2 tx.

Régua (`revisao/regua_n6.txt`): **11 PASSA · 5 ATENÇÃO · 0 REPROVA**, 69 peças (26 planos, 38 %), cores de uso 50.

Depois da prancha (dono: "Continue melhorando sem me perguntar toda hora"), 2 tentativas descartadas:
- **n8:** as folhas de cima em 3 planos de 5 tx em leque (centro 0°, lados ±30°). Não atravessa nada no idle nem na briga, mas no tamanho do jogo ficou igual à n6 e somava 2 peças (lei 10).
- **n9:** as folhas 1 tom mais claras (a do meio no vcauda 0, como a folha clara da ficha). O efeito foi pequeno e o vcauda 0 passou de 0,2 % de uso: deu 51 cores, acima do teto.
O limite é a cauda: de costas ela cobre o pescoço abaixo de y 37 (o dono exige a cauda de costas). Na ficha COSTAS, sem cauda, a juba desce até a faixa; aqui sobram ~5 u entre a aba e a cauda. A nuca fica na n6.

## Auditoria

(preenchida por parte: FIEL · SIMPLIFICADO CERTO · DEFORMADO · ERRADO · PERDIDO)

## Rodada q (04/12, depois do "Continue melhorando sem me perguntar toda hora")

O crítico escolheu as 3 melhorias de maior efeito no tamanho do jogo (q0).

| traço | o que lia errado | mudança |
|---|---|---|
| 12 barbelas | desceram junto com a cabeça na rodada h: 31–36 contra 32,5–37 na ficha; sobrava uma faixa de garganta lisa até a gola (cara comprida) | lóbulo de baixo 1 u acima (y 32–35); o de cima 2 × 1 × 2 (y 35–36, encostado na maxila, que não deixa subir mais); fileira de cima da gola 1 tx acima (pontas em 32–33), encostada no fundo da barbela |
| 22 asa fechada | beira em serra de 1,5 tx por fileira, com os degraus de 1 tx e os meios-tons arredondados por dentro: lia POMPOM | beira na largura da ficha, sem saliência; nos 4 u de baixo das fileiras 1 e 2 recua até 3 tx (a ponta em V da pena de fora); 1 tx de sombra na fileira de baixo; pena em tom inteiro, alto 1 tom mais claro, divisa só na metade de baixo, sem cálamo |
| 29 garras | o cubo marrom de 2 × 2 × 2 na ponta de cada dedo lia TAMANCO | o dedo amarelo até a ponta; a garra é a fileira de baixo escura (o último pixel, com a ponta no chão, partes.md §8); de lado, o tx da ponta claro em cima; no dedo do meio, 1 tx a mais embaixo |

Conferência: CHECAR nada atravessa (idle, briga, aberto). Régua (`revisao/regua_q3.txt`): 0 REPROVA, 49 cores, 69 peças.
Antes e depois em `revisao/prancha_q3.png`.

Crítico na q3: **PODE MOSTRAR, nota 7** (rosto 7, asa fechada 6,5, garras 6,5). Os 3 ajustes que ele pediu entraram na q4:
- **gola:** sob a barbela ainda havia 1 tx de garganta no tom da cara (as pontas em 32–33 ficavam atrás dos lóbulos). A fileira y 31–32 da frente do pescoço foi para o claro da gola, com 2 pontas subindo ao lado da barbela até y 33.
- **asa:** as pontas da q3 saíam na horizontal. Agora, nos 3 u de baixo das fileiras 0 e 1, a beira avança 1 tx por fileira (degraus de 1 × 1) e a ponta desce para fora. A beira reta fica 1,5 tx dentro da largura da ficha e a ponta 1,5 tx fora dela; os planos cresceram, frente 11 → 13 e trás 6 → 8. A sombra de 3 tx fica sob a ponta.
- **garras:** a face da ponta ficou com a unha de 2 tons (vgarra 1 em cima, 3 embaixo). O tx a mais do dedo do meio saiu: lia salto.

CHECAR e cruzamento texel a texel da asa fechada: nada. Régua (`revisao/regua_q4.txt`): **12 PASSA · 4 ATENÇÃO · 0 REPROVA**, cores 50. Prancha: `revisao/prancha_q4.png`.

## Rodada do 8 (04/12, dono: "Tente conseguir um 8 acho que é possível")

Lista do crítico na q4: geral 7; rosto 7, asa fechada 6,5, nuca 6, chapéu 7,5, manto 7,5, asas abertas 7, cauda 7, pernas 7.
- **Dono, durante a rodada: "Não gostei piorou a asa"** (sobre a q4). A asa fechada VOLTOU à q0: beira com a saliência de 1,5 tx, fileiras com cálamo, planos 11/6, conferida por diferença de imagem. Fica TRAVADA. As lâminas da e1/e2 (leque de 4 a partir do ombro) nem foram mostradas e saíram junto. A mudança de pintura da q1 também valia para a asa aberta (V.penaAsa) e voltou.
- **Bico:** a ponta tem 2 u de largura (afina de 3 para 2), a fileira de baixo da frente no vlado 3 (o gancho), 1 tx escuro embaixo dos lados da base (a linha da boca).
- **Faíscas:** escada de 3 degraus num plano a 50° (`.....##` / `...##..` / `###....`), ~34° de frente; antes subiam quase em pé ("antenas"). A 45° com 3 tx por degrau, rente à aba, lia haste de óculos.
- **Nuca:** a folha de cima ficou como estava. Testei 3 folhas inteiras com ponta em y 37,8–38,7 (receita do crítico), mas de costas a aba desce a 38,6 e a cauda sobe a 36,5: viraram uma faixa escura chapada. Os planos dos lados (`juba_lado`) viraram 1 folha só cada (`V.folhaLado`); antes eram 3 penas de 3 tx que de costas liam fios.
- **Medalhão:** não mexi. Os cantos ficam fora da faixa, e o marrom ali lia faixa vazando.

Crítico na e3: **REPROVADO, geral 6**. O rosto ficou em 5: de perfil a ponta do bico SUBIA. O giro antigo, feito em volta da quina de cima de trás, erguia a quina da frente. A nuca ficou em 6,5: o meio lia carinha.

### e4
- **Bico:** a ponta tem 2 × 3 × 2 e fica NA FRENTE da base (z −6…−4). O pivô é a quina de cima da frente da base, e o giro é de 30° com a frente descendo (`V.R(-30, 0, 0)`; `V.R(30)` girou para o lado errado e a ponta ficou solta no ar). De perfil, o cúlmen desce para a frente e a ponta volta para baixo até y ~36,4, abaixo da base e sobre a barbela. A maxila virou 2 × 1 × 1, atrás da ponta.
- **Nuca, a carinha:** o zoom de 900 px mostrou 3 causas.
  1. Os 2 tx escuros nas quinas da ponta da lança eram os olhos.
  2. O tx da ponta era o nariz.
  3. Na janela entre as 2 metades da cauda (x −3…3), o fundo do pescoço tinha uma coluna escura no meio e 2 manchas claras: o queixo e as bochechas.

  Mudanças:
  - `V.folhaCima`: a ponta em V é recortada (vazia), com só o tx do meio 1 tom abaixo. O vão é escuro e contínuo até onde acaba a folha mais curta. As folhas dos lados têm nervura de 1 tx.
  - `NUCA`: 1 pena larga de 4 tx debaixo da lança, 1 tom abaixo dela, com vão escuro dos 2 lados e ponta em V.
  - Descartada: 2 folhas desencontradas com nervura clara. A emenda virou queixo e as nervuras viraram bochechas.
- **Medalhão:** as quinas passaram para o ouro escuro da borda (vouro 2).

CHECAR: nada cruza. Régua (`revisao/regua_e4.txt`): **12 PASSA · 4 ATENÇÃO · 0 REPROVA**, 50 cores.

### Rodada do 9 (04/12) — o dono: "Vamos continuar, vamos atrás de um 9"
Crítico: e4 8 → n9d 8 → n9e 8,5 → n9g 8,5 → n9h 8,5 → **n9i 9** (todas as partes 8,5; asa fechada travada pelo dono).

**Chapéu**
- Proporção pela ficha COSTAS: palha j 0–3, palha escura j 4, topo escuro j 5–14, ponta dourada.
- Painéis sem matéria; palha em 2 tons com tiras radiais.
- Raio: um ANEL contínuo em dente de serra periódico. Cada dente vale 2 painéis: sobe 4 tx em 3/4 do dente e cai 4 tx em diagonal íngreme no último 1/4. São 4 dentes na volta e 2 por vista.
- Antes, com 1 dente por painel e a subida igual à altura da faixa, os painéis só se tocavam num canto e o raio virava cacos.

**Asa aberta**
- Rêmiges no roxo (vcauda), com 12° por pena.
- Primárias em lâminas de 3 tx com ponta de 2 px.
- Leque da asa esticada abriu de 20° para 32°: lia ancinho.
- Asa erguida da briga em C: meio 75 → 60 e mão −80 → −135. O sentido foi medido no mundo: o negativo leva a ponta para a cabeça.
- A primária longa acaba em x 11,5, y 54, 6 u acima do ápice; CHECAR não acusa cruzamento.

**Nuca**
- Plano de cima [[2,2],[0,1],[2,2]]: só a lança é clara inteira. As 3 no claro faziam uma faixa e um "T".
- juba_lado: corpo 2, nervura 1, contorno 3.
- Face de trás da cabeça: colunas [2,2,3,1,0,1,3,2,2].
- Pescoço (NUCA): 3342112433, com as pontas em V.
- Os retalhos claros do "T" eram a coluna de dentro das lanças do pescoço. Para achar a peça: esconder uma por vez e comparar os pixels.

**Garras, medalhão, barbela, cauda, pés**
- Garras: plano 3 × 2 por dedo, "LL." / ".D.", nada acima do dedo. O gancho 4 × 3 lia cabide.
- Medalhão: disco com ⚡ em degrau (oodYoo / odYYdo / oYYddo / ooYdoo). A barra em pé lia olho de gato.
- Barbela: gota no lobo de baixo.
- Cauda: pontas a 2 px, com vãos.
- Briga: pés no chão (desce 3,4).

**Régua n9i:** 12 PASSA · 4 ATENÇÃO (caixas na cabeça, planos da cabeça, vizinhos, cores) · 0 REPROVA, 47 cores.

**Resta, fora do 9:**
- bico de frente em coluna de 2 tx;
- garra do dedo do meio pinga ~1 px vista de quina;
- 1 tx escuro no alto da lança da nuca.

## Rodada da régua nova (04/12: "o 10 é o próprio Cobblemon")

O dono: "Não considere mais o cocorak um 10, agora a régua é o próprio cobblemon como 10". Depois: "Então vamos
prosseguir assim". O crítico passou a dar nota pela distância até o Cobblemon: Blaziken, Decidueye e Staraptor ao lado, no
mesmo pixel. A n9i, que tinha 9 na régua antiga, valeu **7,5** nesta.

| rodada | o quê | por quê (crítico) | medida |
|---|---|---|---|
| c1 | paleta: 13 fusões de tons quase iguais (10 pares a menos de 15 RGB, mais roxo 0 / malva 4 → cauda 2) | 47 cores de uso real contra a mediana de 23 do Cobblemon; 22 tons só de roxo e malva | 47 → 35 cores |
| c1 | grão `V.grao`: ~20 % dos pixels 1 tom acima ou abaixo, manchas de 1–2 px, fora dos tons 0 e 4; só no marinho do manto, no roxo das coxas e no ouro das canelas | vizinhos mudando 29 % contra 45 % no Cobblemon; o Blaziken tem grão no corpo todo | vizinhos 29 → 33,7 % |
| c1 | canela: anéis só na frente; lados e costas lisos com grão | lia "meia listrada" | — |
| c2 | coberteiras da asa aberta: 2 fileiras de penas de 4 tx, desencontradas, ponta em V de 2 tx, divisa de 1 tx, beira de baixo em degraus | os riscos de 1 px liam fibra ao lado das penas em faixa do Staraptor | asas abertas 7 → 7,5 |
| c3 | chapéu de volta ao vinho (#553646, #442836); a corda perde os 2 extremos para seguir em 35 | a fusão no roxo esfriou a copa: lia "chapéu roxo", fundida com nuca e cauda | copa R > B de novo |
| c3 | primárias: lâminas de 4 tx sobrepostas, afinando só nos últimos 4 tx | o vão de 1 px a todo o comprimento lia PENTE | asas abertas 7,5 → 8 |
| c4 | face de cima do braço da asa aberta: 2 fileiras de coberteiras | de 3/4 de costas era uma faixa lisa, "tábua" | — |

A asa fechada não mudou (está travada, conferida pixel a pixel). Ficaram de fora 2 apostas: a barbela em 2 cubos (as
caixas da cabeça iriam de 9 para 7; a barbela é traço A) e os talismãs menores.

## Rodada t (04/12: "Então faça o necessário para a nota subir")

O crítico deixou o rosto em 7,5 por 2 ATENÇÃO da régua: 9 caixas de massa na cabeça e 23 % de planos na cabeça. Medi o
que eram as 9 caixas: a cabeça (9 × 9 × 11) e os **8 painéis de 1 u do chapéu** (13 × 18 × 1 = 234 u³, mais de 1/4
da cabeça). A barbela (27 u³ por lobo) nunca entrou na conta: passar a barbela para 2 cubos não mudaria nada, e ela
fica como está (traço A).

| rodada | o quê | por quê | medida |
|---|---|---|---|
| t1 | cada painel do chapéu vira 2 planos: a face de fora (palha, escuro, raio) e a de dentro (sombra da aba), esta girada 180° no próprio eixo (`V.R(−60, −45k + 180)`) para a face olhar para baixo e pegar sombra no jogo | o Cobblemon faz aba de chapéu em planos (Shiinotic: 8 planos em volta da copa); o GeckoLib desenha os 2 lados de um plano com a luz da face pintada, e o olho do jogador fica abaixo da aba | caixas na cabeça 9 → 1; planos da cabeça 23 → 61 % |
| t2 | plano de dentro a 0,25 u (não 1 u) | a 1 u o vão lia aba dupla | — |
| t3 | beira em 2 linhas: azul na metade da frente, escura atrás | a encosta de 30° mostra de frente metade da altura: 2 tx = a espessura de 1 u que a borda tinha | — |
| t4 | o plano de dentro começa na 3ª linha | começando na beira, de frente lia 2 listras com costura escura; agora a beira é só a face de fora, vista dos 2 lados | borda azul inteira, fina como na ficha FRENTE |
| t5 | talismãs: raio no castanho da corda (vmarrom 2, #7a4a34) em vez do vescuro 1; placa 5 × 9 → 5 × 8 (raio em 6 linhas) | na ficha (quadro TALISMÃS) o raio é castanho (108, 70, 64), não quase preto; o crítico: "2× a ficha e o elemento de maior contraste do quadro" | 0 cor nova; mais estreita que 5 o raio toca as 2 beiras e lê cruz |

**Régua t5:** 16 PASSA · 0 ATENÇÃO · 0 REPROVA, 35 cores. 97 cubos (+8 planos da aba de dentro, que não mudam a
silhueta: são a outra face da mesma aba).

## Rodada u: a ASA (04/12, dono: "Precisamos de upgrade principalmente na asa dele")

O pedido destrava a asa fechada (estava travada na q0 desde "Não gostei piorou a asa"). O que a q4 fez e o dono não
quis: a asa mais fina e espetada. Aqui o tamanho só aumenta e as pontas descem, não abrem.

| rodada | o quê | por quê (medido) |
|---|---|---|
| u1–u2 | pintura da asa fechada (`V.penaAsa`): penas-lâmina em 2 tons (luz em 3 de 5 tx, sombra em 2), a ponta em V 1 tom abaixo, 1 tx serrilhado de sombra sob as pontas da fileira de cima; 2 fileiras (coberteiras curtas y 22–30 e lâminas longas de 14–16 tx) no lugar de 3 | cada pena tinha 5 tons em manchas e a face do plano só tem 11 × 26 tx: lia PENUGEM (de frente pompom cinza, de 3/4 placa borrada, no jogo mancha). A ficha tem penas-lâmina grandes e lisas, 1 lado claro e 1 de sombra |
| u3 | as lâminas descem até y 6 do plano (pontas 6–10; ~7–11 no mundo), em toda a largura | meia largura de frente, ortogonal, só a asa: a ficha é um SINO (y 26,5: 10,6 · 21: 14,9 · 16: 16,4 · 10,6: 15,1 · 7,9: 14,7); a asa era uma BOLA — embaixo de y ~12 só ficavam as rêmiges roxas no terço de dentro. Agora: 11,9 · 15,2 · 16,2 · 16,1 · 15,6 |
| u4 | a dobra (o lado do tronco entre os planos, `parte_corpo`): 1 tom inteiro abaixo, sem matéria (3º item "liso") | com 0,4 de tom a matéria virava traços soltos: de costas e no 3/4 de costas a asa lia penugem malhada |

Contorno da q0 mantido (LARG e ângulos iguais). Nenhuma peça e nenhuma cor nova. **Régua u4:** 16 PASSA · 0 ATENÇÃO ·
0 REPROVA, 35 cores.

## Rodada t6–t7 e v (04/12: os itens 0, A e B do crítico na u4)

| rodada | o quê | por quê (medido) |
|---|---|---|
| t6 | talismã de volta à c4 (5 × 9, miolo `..X/.XX/XX./XXX/.XX/.X./X..`), o ⚡ em `vmarrom 3` (#62382a) | 5 × 8 lia "folha"; A/B de 3 cores a 360 px: #7a4a34 fraco, vescuro 1 frio; a ficha é (108, 70, 64) |
| t6 | aba: palha até a beira no plano de FORA; o azul (frente) / escuro (atrás) nas linhas 0–1 do plano de DENTRO | de costas e no 3/4 de costas lia moldura escura e azul em cima da palha; a ficha COSTAS tem palha até a beira |
| t7 | plano de dentro a 0,4 u (era 0,25) e 0,6 u além da emenda (era 0,85 → 0,3) | por raio no Blockbench: num cone convexo a aba que passa da emenda fica POR CIMA do vizinho; a de dentro aparece por cima dele quando 0,37 × (quanto passou) > a distância entre os planos (a escada de texels a faz passar até 1,2 u). Com 0,3 sobravam frestas por baixo (pontinhos dourados de frente); com 0,6 e 0,25 viravam lascas escuras nas emendas. A/B de 4 pares: 0,4 / 0,6 é o único sem os dois; o custo é um contorno fino na beira vista de cima (a espessura da aba) |
| v | asa fechada em **3 andares** (`V.FILAS_ASA`): coberteiras com ponta em y 22, médias em 14 (meia pena desencontrada), longas em 6; penas de 6 tx com V de 5 linhas; 2 tons por lâmina | contagem da ficha (traço B nº 36). A/B (revisao/v2A–C, v3D–G): 5 tx com V de 3 linhas lia escama; 6 tx com V de 5 são as folhas compridas da ficha 3/4 |
| v | sombra sob as pontas de cada andar: 2 tx, `vlavanda 4` e `3` | o `vroxo 1` pedido fazia uma corrente de chevrons escuros (camuflagem) no jogo; o tom + 2 da u4 sumia de lado |
| v | a quina de cima da frente do plano em arco (3 → 2 → 1 tx) | no 3/4 o alto lia borda reta de tábua |
| v | asa esticada (só a `e`): primárias de +10…−22° para −7…−37° no plano, a cada 7,5° (no mundo, na briga, −5…−35°), ponta em gancho (os últimos 4 tx descem 1 tx a cada 2); rêmiges com o centro do leque em (\|x\| 9, y 41,6), era (2, 40), em 2 tons | medido no mundo na pose da briga: o vão entre primárias (+12…−21°) e rêmiges (−27…−62°) era só de 6°; o RASTELO vinha das primárias quase horizontais e do centro longe, que deixava as rêmiges paralelas. Agora as rêmiges abrem de −40° no punho a −80° junto ao corpo e emendam com as primárias. A asa erguida (`d`) não mudou |

Nenhuma peça e nenhuma cor nova. **Régua v5:** 16 PASSA · 0 ATENÇÃO · 0 REPROVA, 35 cores.

## Rodada t8 (crítico na v5 → v8)

| traço | antes (v5) | agora (v8) | medida |
|---|---|---|---|
| beira azul de frente (A) | azul só por baixo da aba: 106/81 px azuis no jogo/jogo_d | face de FORA do painel da frente (k 0) em `vluz 3` nas linhas 0–2, dentro da emenda | jogo 253, jogo_d 260 (c4 258/225); costas 0, 34costas 109 (= aba por baixo da v5, 107), jogo_costas 3 px soltos na silhueta |
| por que só o k 0 | — | A/B de 7 variantes: os painéis 1 e 7 são planos e ficam de raspão à vista do 3/4 de costas (normal·câmera +7,5 no 34costas, +13 no jogo_costas) | qualquer azul neles: 34costas 311–940 px, jogo_costas 21–91 |
| fim do V da asa fechada | última linha de 1 tx | o V começa na 2ª linha (`y ≥ yb + 1`, em `V.penaAsa` e no corte da 1ª fileira) | — |
| fio escuro de quina no perfil | rêmige roxa do plano de TRÁS (72,5°, de quina para a câmera) | plano de trás sem rêmige (só as penas lavanda) | A/B: cortar 1,5 col. deixava o fio; de costas as pontas roxas seguem (verso do plano da frente) |

## Rodada t9 (para o 9: cauda e nuca, itens 4 e 5 da t5) → w4

| traço | antes (v8) | agora (w4) |
|---|---|---|
| cauda, topo (A) | beira de trás quase a prumo (z 26 em y 29, z 22 em y 32) | CÚPULA: z 23 em y 29, z 18 em y 32 (5 e 10 u à frente do máximo z 28); a F1 arqueia até y 33 (z 12–17) e cai em gancho 3 → 2 px em z 23–24, com 1 px de vão até a F2 |
| cauda, divisa F2/F3 | reta, subindo para a frente | em ARCO: y 19 atrás → y 21 no meio (z 13–18) → y 20 na frente |
| cauda, pontas de baixo | 5–6 dentes | 3 pontas (F3, F4, F5) 4 → 3 → 2 px, quase a prumo (puxadas 2 col. para trás liam fio no perfil) |
| cauda, comprimento | z máx. 28 | mantido (o item d é opcional: os raios no 3/4 ficam iguais, 10 713 px amarelos) |
| nuca (B) | folhas de 3 tx (em cima 3 com vão, dos lados 3, no pescoço 2) | PÉTALAS (`V.petala`): em cima 3 de 5 tx (x −7,5…7,5; a lança do meio no claro, a mais comprida, ponta 5 → 3 → 1), dos lados 2 de 5, no pescoço 1 de 6; ponta em V com a linha do fim 1 tom abaixo; beira de fora 1 tx em vlavanda 3 (#a47c9a), a de dentro 1 tom abaixo. A aba passa 1,2 u acima da quina de cima (raio: y 44 em x 7,5) |

## Rodada t10 (crítico na w4: itens 1, 2 e 3) → t10

| traço | antes (w4) | agora (t10) |
|---|---|---|
| nuca, pintura (B) | pétala com beira só de um lado, fim 1 tom abaixo | beira até a PONTA (`V.petala`): o lado de fora da pétala no claro (vlavanda 1), o de dentro e a ponta em vroxo 4 (#2a1a36, já na paleta; vescuro 2–4 somariam cores). Faixa de luz da nuca de costas p5–p95: 49 → 76 (alvo 100; ficha 27–149) |
| nuca, gola de trás (item 2) | — | TESTADA E DESCARTADA: 1 plano por lado na quina de trás do pescoço. A 45° ia até \|x\| 12 e tapava metade dos talismãs; a 30° (até \|x\| 9,3, alto em rampa debaixo da aba) virava 2 tiras escuras ao lado da nuca, como antolhos, e no tamanho do jogo não aparecia. Volta a 97 cubos |
| cauda, par de baixo (item 3) | ±32° | MANTIDO em ±32°, medido: a 40° a normal·câmera do 3/4 de costas cai de 0,22 para 0,09 (mais de quina, a lâmina piora); a 20° os raios do 3/4 de frente caem de 2 794 para 1 685 px. A lâmina no 3/4 de costas é o preço do leque e fica |
| aba × nuca | — | a aba cobre a nuca acima de y 38,6 de costas: só as 4–5 linhas de baixo das pétalas aparecem; mais nuca só baixando a aba (o chapéu está em 8) |

### t10 → k3 (crítico na t10: REPROVADO 8,5 — 2 manchas pretas na nuca, esporão na cauda)

| traço | t10 | k3 |
|---|---|---|
| nuca, plano de cima | 3 pétalas de 5 tx, beira de dentro em vroxo 4 da raiz à ponta (2 manchas pretas debaixo da aba) | 5 pétalas de 3 tx (`V.petalaCima`, centros x −6…6). Linhas no parado, medidas por raio de costas: v5 = y 38 (a 1ª abaixo da aba), v8 = 35, v9 = 34,2 (já atrás do alto da cauda em \|x\| 3). Beira de fora clara (vlavanda 3) nas v5–v7; vão de 1 tx na emenda de dentro na v8; na v9 pontas de 1 tx (vcauda 3) com vão de 2 tx em vroxo 3 — a fileira de baixo vira uma serra escura contínua |
| nuca, tentativa k2 (descartada) | — | vãos em vroxo 4 e a lança até y 31: os vãos ficavam ilhas quase pretas sobre o alto claro da cauda, 2 de cada lado da lança = 2 PARES DE OLHOS; a lança abaixo de y 34 fica atrás da cauda e não aparecia |
| nuca, cunhas dos lados e pescoço | beira de dentro em vroxo 4 | voltam à w4 (beira de dentro 1 tom abaixo, beira de fora vlavanda 3) |
| cauda, pontas de baixo | 3 px andando 1 col. para trás por linha (esporão de perfil, fio no 3/4 de costas) | F3, F4 e F5 em gancho curto para BAIXO: 5 px na base (y 10), 4, 3 na ponta (y 8), 1–3 px de vão |
| faixa de luz da nuca (p5–p95) | 24–100 | 33–100 (67). O p95 não passa de 100: a beira clara é menos de 5 % do recorte |

### k3 → k5 (crítico na k3: PODE MOSTRAR 8,5; próxima rodada só a cauda no 3/4 de costas)

| traço | k3 | agora (k5) |
|---|---|---|
| cauda, pontas de baixo | F3, F4 e F5: 5 → 4 → 3 px, de y 10 a y 8 | F3 e F4: 5 px em y 10 e 3 px em y 9 (1 linha a menos); a F5 segue até y 8. Pelo raio, as 2 tiras do 3/4 de costas são as pontas da F3 e da F4 do plano de baixo de quina (a da F5 some na lâmina) |
| tentativa k4 (descartada) | — | o que o crítico pediu (F3 e F4 em toco: base de 6 px em y 11 e ponta de 3 px em y 10): no 3/4 de costas as tiras viram tocos, mas de perfil os ganchos viram degraus de 1 linha e a beira de baixo fica reta — volta o BLOCO do t9. A k5 fica no meio |
| raios no 3/4 de frente | 10 713 px | 10 713 px (sem mudança) |

## Rodada s1 (04/12, dono: "Prossiga quero um 9") — reabre as trocas da nuca e da cauda

O "quero um 9" é a decisão do dono que o crítico pediu (k5: "quem decide essas trocas é o olho do dono"): as 2 partes travadas reabrem.

| traço | k5 | s1 |
|---|---|---|
| cauda, par de baixo (nº 25) | aberto ±32°, sem tombo: no 3/4 de costas, de quina, LÂMINA com a ponta pendurada ao lado da perna | aberto ±26° e TOMBADO 24° para fora (pivô y 22): o 3/4 de costas vê a FACE (raio e ganchos). A/B (abertura/tombo · amarelo no 3/4 de frente, k5 = 10 713): 24/22 · 10 395; 32/18 · 11 050; 30/24 · 11 108; **26/24 · 10 700**. As 3 primeiras: de costas, no jogo, a pena ficava mais estreita (32/18, 30/24) ou o raio da frente caía (24/22). De frente nada passa das asas (r12, 32/30, abria abas até \|x\| ~20). Perfil com os 3 ganchos |
| nuca, fundo das pontas (nº 15) | o alto da F1 junto do pescoço no claro (vcauda 1–2): as pontas das pétalas sumiam nele | o alto da F1 com y ≥ 31 e z < 17 na SOMBRA (vcauda 4). De costas, as pontas das 5 pétalas e a lança pintada no pescoço caem sobre escuro, como as folhas claras sobre o pescoço escuro da ficha COSTAS. De perfil, a frente do alto da cauda escurece atrás da juba (a SELA da ficha) |
| nuca, ponta da pétala | vcauda 3 | no tom do corpo (vcauda 2), clara sobre a sombra |

### s1 → s2 (crítico na s1: REPROVADO 8,5 — saia aberta com o manto azul de costas; 2 pontas da nuca sumidas)

| traço | s1 | s2 |
|---|---|---|
| cauda, par de baixo | 26/24: de costas, pontas 26 px além das asas a y 740 | 24/22 (a sB): 13 px; amarelo no 3/4 de frente 10 395 |
| cintura, face de trás | manto azul: de costas, 2 triângulos azuis entre os pares da cauda (3 944 px no recorte (300,560)–(600,760)) | PENAS roxo-escuras (fileiras de penas de 3 px, corpo vcauda 3, quinas vcauda 4, ponta para baixo vcauda 2): 0 px de azul; os lados ficam no manto |
| nuca, pontas | ponta no tom do corpo: a da p2 e a da p4 sumiam atrás do alto escuro da F1 | coluna do meio das 2 últimas linhas em vlavanda 3: 5 pontas claras sobre a sela |

**Veredito da s2 (crítico):** PODE MOSTRAR, **9/10** (régua nova: 10 = Cobblemon). Notas: rosto 8, chapéu 8, talismãs 7
(troca t5/t6), manto 8, asa fechada 8,5, asas abertas 8,5, cauda 8, nuca 8, pernas 8. Nº 15 e nº 25 saem do "TRAVADA":
SIMPLIFICADO CERTO de costas e no 3/4; a cauda fica FIEL de perfil. Do 9 ao 10 (não abrir sem o dono): o olho é uma fenda clara, falta o brilho
elétrico; os talismãs estão 2× a ficha; a pintura da asa e do manto tem mais ruído que a do Blaziken.

## Rodada o (dono, 04/12, depois da s2 com 9: "Tem muito a melhorar principalmente nos ombros")

Medido na grade (FRENTE: chão 413, 4,76 px/u; PERFIL: chão 414, 4,84 px/u; a faixa da ficha cai em 20–24,6 u e a do
modelo em 22–25, então a grade bate).

| traço | ficha | s2 | o3 |
|---|---|---|---|
| meia largura do ombro (frente) [ob1: o alto do manto medido de novo, ver "Rodada ob1"] | 9,35 em 31,3 · 10 em 30 · 10,4 em 28,8 · 10,8 em 27,5 | 8 de 27 a 31 (a quina do peito) | 9,5 de 28,8 a 30,8 (ombros do manto), asa por fora abaixo |
| alto da asa (frente) | lavanda de 28,8 para baixo, cúpula escura de 30 a 31,7 (cor 81–103, 65–84, 93–118) | 27 (a asa começava na faixa: "pompons" dos lados) | 28,8, logo debaixo do ombro |
| arco de ouro da cava (perfil) | z −2,1 / 27,5 → ápice z 1,6 / ouro 28,1–29,3 → z 6,4 / 25,3 | ápice 27 em z 1 (27 − 0,083·(z − 1)²) | 28,1 − 0,155·(z − 1,3)² (beira de baixo do ouro) |

- **OMBROS**: sólido novo de 19 × 2 × 9 no osso do peito (y 28,8–30,8, z −4,9 a 4,1, sem giro). De frente, a cúpula
  marinho-escura de |x| 8 a 9,5, com a quina de fora 1 tom abaixo. No lado, marinho por cima, a cava de ouro e a dobra da
  asa por baixo. Em cima, marinho escuro com a beira de fora 1 tom abaixo, e a gola só junto do pescoço.
  - Testes descartados:
    - o1 (20 × 3, y 27,8–30,8): de frente lia prateleira azul. A cúpula da ficha tem 1,7 u de escuro.
    - o2: a gola em toda a frente do alto e o marinho claro liam tábua clara no jogo.
  - Fica 1 ATENÇÃO na régua: o tronco tem 7 sólidos (teto 9). O motivo é a ficha FRENTE: ombros de 19–20 u sobre um
    peito de 16 u, e o pedido do dono.
- **Asa fechada**:
  - perto da raiz (|x| < 9,8) o alto sobe até o fundo do ombro, escondido nele, para não abrir fresta;
  - a "quina em arco" de dentro saiu, porque o alto de dentro agora fica no ombro;
  - o resto da asa continua igual (contorno da q0, 3 andares).

### o3 reprovada pelo crítico (7) e o que entrou no lugar (o6)

- O crítico reprovou a o3:
  - a laje de topo chato com quina reta lia "ombreira, caixa" (a mesma lição do Pirococó v110);
  - de perfil, a raiz da asa subia e cobria a frente do arco de ouro.
- O crítico também refez a nota da s2: 7, e não 9, porque não tinha medido o ombro.
- **OMBROS (o6)**: a laje saiu e entraram 2 blocos de 8 × 3 × 9, um por lado, no osso do peito.
  - Cada bloco gira 15° com o lado de fora para baixo, com pivô em (±2,75, 32,25, 0). É a cúpula que desce do pescoço.
  - De frente, o bloco é marinho com a gola só em |x| < 6,5 e 1 tom abaixo na beira de fora.
  - No lado de fora fica a cava de ouro sobre o arco da ficha, com vcauda 4 por baixo (o alto da raiz da asa).
  - Atrás o bloco é roxo, como nas costas da ficha.
- **Asa fechada**: o alto da asa agora é o arco − 0,5, sem subir na raiz, então de perfil o ouro fica todo à vista.
- **Medida por raio, de frente, sem os talismãs** (meia largura em u):

  | y | ficha | o5 (8 de largura, pivô 3 / 32,1) | o6 (pivô 2,75 / 32,25) |
  |---|---|---|---|
  | 30,5 | 9,9 | 8,95 | 9,25 |
  | 30 | 10,1 | 10,7 | 10,4 |
  | 29,5 | 10,3 | 10,55 | 10,25 |
  | 28,8 | 10,5 | 10,35 | 10,1 |
  | 28 | 10,5 | 10,15 | 9,85 |
  | 27,5 | 10,9 | 11,15 (asa) | 11,15 (asa) |

  - Na o6, os três pontos que o crítico pediu (30, 28,8 e 27,5) ficam a até 0,4 da ficha.
  - Fica uma sobra que um bloco girado não tira: a parede de fora do bloco recua para dentro embaixo (−0,27 u por u),
    e a ficha alarga para baixo (+0,33 u por u).
  - Testes descartados:
    - o4 (7 de largura): entalhe de 9,1 em y 28, contra 10,6 na ficha;
    - o5 (pivô 3): 10,7 em y 30, a quina passava 0,6 para fora.
- **Régua o6**: 15 PASSA, 1 ATENÇÃO. O tronco tem 8 sólidos (teto 9): os 2 ombros são o pedido do dono, e a cúpula
  da ficha FRENTE pede um bloco por lado.

### o7 (crítico o6, REPROVADO 7: pintura do ombro e da gola; 0 peça, 0 cor nova)

- a) **Fenda debaixo da barbela**: a face de DENTRO dos blocos do ombro (antes `vroxo 3`) agora é a gola lavanda
  (`V.gola(xw, max(yw, 30,6))`, ou `vlavanda 1`).
- b–c) **Em cima**: marinho todo. A gola saiu da face de cima (era a mancha rosa) e o roxo de trás também (era o risco
  escuro no pixel do jogo). O roxo ficou só na face de trás.
- d) **Cava**: no bloco, o ouro é um arco em DEGRAUS de 1 linha. Em cada coluna vai na linha mais perto do meio da cava
  (arco + 0,55; a ficha tem 1,2 u de ouro).
  - De perfil: 2 tx na frente, 3 no ápice, 1 atrás, e a perna de trás desce na face do lado do peito (só de z 3,6 para trás).
  - Debaixo do ouro, o manto marinho. O vcauda 4 fica só em 1 tx encostado no alto da asa (arco − 0,5).
  - O ouro de 1–2 linhas, com o buraco escuro dentro, lia alça "∩".
- e) **Costas dos blocos**: penas, com 1 linha clara (vcauda 2) em cima, o meio em vcauda 3 e as pontas (vcauda 3 e 4,
  de 3 em 3 tx) embaixo.
- f) **Pálpebras** recuadas para z −1,5 (0,5 u dentro da cara). A 0,05 u, a orto de frente as mostrava na frente do
  olho, que lia fechado.
- **Régua o7**: 15 PASSA, 1 ATENÇÃO (o tronco com 8 sólidos, como na o6), salto 21,2, 35 cores.

### o8 (crítico o7, REPROVADO 7,5 só pela cava: 1 tx lia xadrez, menos de 2 px do jogo)

- **Cava** na face de fora dos blocos do ombro: mapa de pixels, 2 tx contínuos, cada degrau ligado pela linha do meio.
  Colunas de z −4,9 (0) a 4,1 (8); linhas de baixo (0) para cima (2).

  ```
  linha 2:  . . . . . G G G .
  linha 1:  . . G G G G G G G
  linha 0:  . . G G G . . . G
  ```

  - Confere com a ficha PERFIL: 27,5–28,7 em z −2,1; ápice 28,1–29,3 em z 1,6; 27,6–28,8 em z 3,6.
  - A coluna 8 emenda na perna de trás da face do peito.
- **Régua o8**: 15 PASSA, 1 ATENÇÃO (o tronco com 8 sólidos), 35 cores.

## Rodada e1: o olho elétrico (crítico o8: PODE MOSTRAR 7,5; prancha_o8 enviada; próximo item: o olho)

- **Frente (3 × 2)**: em cima, [V escuro, branco, branco]; embaixo, [branco, branco, azul vluz 3]. São 4 dos 6 tx brancos.
- **Halo**: 1 tx de vluz 3 (o azul saturado da borda do chapéu) na linha y 39–40 debaixo do olho (|x| 1,5–4,5).
  Do lado, o branco dobra a quina na linha de cima, e o resto do olho do lado e a linha de baixo da frente do lado são vluz 3.
- O azul-céu (vluz 2) ficou só nas faíscas.
- O tamanho do olho não mudou (o dono: "olho gigante").
- A lição d5 (o miolo ciano lia "olho azul") fica respeitada pelo halo saturado em volta: de longe, o branco com o
  anel azul lê "olho brilhando", como a ficha.
- **e2** (crítico e1, REPROVADO 7,5: de perfil, 1 ponto branco com 3 linhas azuis em coluna embaixo lia LÁGRIMA):
  - frente: o halo fica só debaixo das 2 colunas de dentro (|x| 1,5–3,5), e o azul segue a inclinação do branco;
  - lado: em cima, o branco na quina e o azul atrás; embaixo, só a quina azul;
  - de perfil ficam 2 linhas, a amêndoa deitada com o brilho para trás.


## Rodada mt1: os lados do manto (traço nº 43; crítico e2: PODE MOSTRAR, prancha_e2_olho enviada)

- **Cintura, de frente**: entre o tabardo e o debrum é marinho (com 0,3 de sombra junto do debrum); por fora do debrum
  é roxo-escuro (vroxo 2,8, e 3,1 a mais de 2 u do debrum).
  - A ficha FRENTE, medida, tem marinho #454a80 dentro e roxo #3c2d4a fora.
  - No modelo estava o contrário.
- **Peito, de frente**: |x| ≥ 6,5 é vroxo 2,8 (mais escuro para baixo). Em |x| 5,5–6,5 o marinho fica 1 tom abaixo, que é
  o degrau entre os dois.
- **Régua mt1**: 15 PASSA, 1 ATENÇÃO, salto 20,9 (antes 21,2), 35 cores.

## Rodada as (a asa fechada, só pintura; crítico mt1: PODE MOSTRAR, prancha_mt1_manto enviada)

- **Fileiras em degrau de 1 tom**: as coberteiras no tom 0, as médias no 1 e as longas no 2 (`V.FILAS_ASA`). Cada
  lâmina tem 4 tx de luz e 2 de sombra (tom + 1).
- **Divisória de 1 tx**: debaixo das pontas da fileira de cima, 2 tons abaixo do corpo da fileira de baixo.
  - Antes eram 2 linhas, lavanda 4 e 3: o tom 4 encostava no 0 e soltava manchas pelo plano a 50°.
  - A/B: com só 1 tom abaixo (as1_), as fileiras sumiam e a asa lia lisa. Com 2 tons (as1b_ / as2_), cada ponta em V
    vira um contorno fino, como as lâminas da ficha 3/4.
- Forma, largura e contorno da q0 iguais (o dono: "piorou a asa", quando ela afinou).
- **Régua as2**: salto 20,7. A régua só mede os sólidos; os planos da asa não entram na conta, então o "≤ 18" não depende
  da asa: são o manto e os marcos de ouro. 15 PASSA, 1 ATENÇÃO, 35 cores.

## Rodada as3: 3 lâminas na fileira de baixo (só pintura; crítico as2: PODE MOSTRAR, 7,5)

- **O contorno da fileira de baixo, medido pixel a pixel** (plano da frente, 10 tx embaixo): as 3 pontas que ele já
  tem são (sl 5, y 4), (7, 7) e (9, 10), subindo em degrau para fora.
  - Os "dentes finos" da franja vinham de duas coisas: a quina em degraus da beira de fora e as pontas do plano de trás
    espiando no 3/4.
- **3 lâminas diagonais, como na arte 3/4**: abrem para fora descendo, inclinação 0,3 tx por linha, 2,9 tx de largura.
  Cada uma acaba numa das 3 pontas.
  - A divisória escura (lavanda 4, 1 tx) fica na beira de dentro e desce das pontas em V da fileira do meio.
  - O fundo da lâmina sobe para dentro 1 linha por coluna.
  - Abaixo dele, entre as pontas e na cunha rente à perna, fica a rêmige roxa atrás.
  - Contorno igual, texel por texel.
- **A/B** (`revisao/as3_ab_variantes`):
  - com beira clara de 1 tx em cada lâmina, eram 3 listras de 1 tx por lâmina (zebra);
  - com a divisória a 1 tom do corpo, a lâmina sumia;
  - **ficou** a divisória de 1 tx, o corpo liso e as lâminas alternando o tom (2, 1, 2), com a clara só na ponta.
- **Régua as3**: igual à as2 (15 PASSA, 1 ATENÇÃO, 35 cores).
- **Crítico as3**: PODE MOSTRAR, geral 8 e asa 7,5 (o perfil). `prancha_as3_asa.png` foi enviada.

## Rodada as4: o fio do plano de trás no perfil (só pintura)

- Com cores de depuração por coluna (`revisao/critico/as4_dbg_colunas`), o plano de trás (a 72,5°) aparece de perfil
  como 6 fios, um por coluna:
  - as 2 de fora (sl 4–6) são as mais compridas e faziam os dentes de baixo;
  - as de dentro (sl 0–3) faziam a linha clara de cima.
  - A faixa clara dentada logo atrás é a beira de fora do plano da frente, não o fio.
- **As 2 colunas de fora em roxo-escuro (vroxo 3)**:
  - de perfil, a ponta comprida some contra a cauda;
  - de frente, vira a beira escura de fora da asa.
- **O plano de trás inteiro 1 tom abaixo**:
  - as colunas de dentro são a asa vista de costas, então não podem ir para o roxo;
  - A/B: com 2 tons, as costas ficavam embarradas;
  - com 1 tom, o fio escurece e as costas continuam lavanda.
- **Régua as4**: 15 PASSA, 1 ATENÇÃO, 35 cores.
- **Crítico as4**: PODE MOSTRAR, geral 8, asa 7,5 no perfil.
  - Por pintura não sobe mais: de perfil a asa é uma tira de cerca de 6 u, e a ficha PERFIL mostra uma folha de cerca de
    13 u (traço nº 22).
  - Isso é geometria e toca o contorno travado ("piorou a asa"); só com pedido do dono.

## Rodada rf1: os 3 refinamentos de cor e forma (crítico as4)

- **Ombro (om1)**: de |x| 6,5 para fora, a frente do ombro é roxa (vroxo 1,0), como a cúpula da ficha FRENTE (92,75,109);
  renderiza (78,56,86), e antes era marinho (53,55,99).
  - A/B: o alto do ombro em roxo virava uma mancha acinzentada no 3/4, então o alto fica marinho.
- **ϟ do talismã (tl1)**: o alto com 2 px encostado na beira de dentro, a diagonal mais longa até a ponta fina e o dente
  do meio encostando só nessa beira.
  - O de antes lia "S" no 3/4.
  - Placa, cor e tamanho iguais.
- **Manto de fora (mn1)**: vroxo 2,8 → 1,8 no peito e na cintura; renderiza (58,42,66), e a ficha tem (67,54,68).
- **Régua rf1**: 15 PASSA, 1 ATENÇÃO, salto 20,9, 35 cores.

## Rodada rc1: os raios da cauda (crítico rf1)

- **O problema**: de costas os planos da cauda (±15° e ±24°) encolhem o desenho a 0,3–0,45 na largura; o H2+ de 10 × 6,
  gordo e curto, virava bolota no 3/4 de costas e de costas.
- **O desenho**: o ⚡ da ficha PERFIL rasterizado na grade do modelo dá o K3 do crítico (traço de 1 px). Ele lia o raio,
  mas fino como fio e abaixo do mínimo de 2 px. O K15 (11 × 5) é o mesmo caminho com o corpo e os 2 dentes em 2 px.
  - Testados no tamanho do modelo: H2+, K3, K4, K5, K6, K11, K12, K15 (scratchpad `cauda_raios2.py`, `rv_cmp*`).
  - K4 lia "Z de escada"; K11 e K12 liam lagarta; K15 mantém o zigue-zague encolhido.
- **Resultado** (com o de baixo ainda espelhado, corrigido na rc2): de perfil os 2 raios lêem ⚡ deitado dos 2 lados; no 3/4 de costas o de cima lê zigue-zague e o de
  baixo ϟ; de costas os 4 lêem raio em diagonal.
- **Régua rc1**: 15 PASSA, 1 ATENÇÃO (tronco, já justificado), salto 20,9, 35 cores. Peças iguais às da rf1 (o geo tem 99
  cubos, 41 sólidos e 58 com uma medida 0; a régua conta 85).

## Rodada rc2: o raio de baixo, a cor do raio e o brilho (crítico rc1)

- **Raio de baixo**: igual ao de cima (K15, dente para cima), na F3, linhas 17–21 e col. 7–17.
  - Na ficha PERFIL e no quadro, os 2 são o mesmo raio. Espelhado na altura, lia pistola.
  - Uma linha acima do K3: nas linhas 18–22 a ponta da frente caía na foice escura F5.
- **Cor**: `vraio` 1 #ffe03c (limão, matiz 50°) → #fcc242, o âmbar da ficha (matiz 41°).
  - Vale para os 3 raios: cauda, medalhão e tabardo.
  - Fica a 18 do `vouro` 1, então o ouro não brilha.
  - Cores: 35.
- **Glowmask**: o EXPORTAR do sessao.js regravava a glowmask pelos grupos "_brilho" (o Cocórvolt não tem nenhum) e ela
  saía vazia. Agora o BRILHO roda depois do EXPORTAR (`sessao_v80.js`): 294 texels (olho, borda da aba, raios).
- **Régua rc2**: 15 PASSA, 1 ATENÇÃO (tronco), salto 20,9, 35 cores.

## Rodada ob1 (rc3): a queda do ombro (crítico rc1)

- **O problema**: de frente, o alto do ombro era reto e terminava numa quina quadrada em (10,73; 30), um caixote. É a
  queixa do dono ("principalmente nos ombros").
- **Medido na ficha FRENTE** (o alto do manto, classificando os pixels):
  - y 34 em |x| 6,5; 32 em 8; 31,5 em 9; 30 em 10; 29 em 10,5, com a asa por baixo.
  - Cai ~47° do pescoço à asa.
  - A gola lavanda vai até |x| ~5,25; dali para fora é o capuz roxo.
  - O bloco de 15° saía do pescoço em 32,25 e ficava 2 u abaixo da ficha em |x| 6,5–8.
- **Agora**: os MESMOS 2 blocos (um por lado, nenhuma peça nova), 8 × 3 × 9, girados 47,5° em volta da quina de cima de
  dentro (|x| 6, y 34,3).
  - O alto passa a 0,5 u da ficha de |x| 6 a 10,5, e a ponta de fora (11,4; 28,4) encosta na asa.
  - De frente, |x| < 5,5 é a gola e o resto é o capuz roxo (vroxo 1,0).
  - Em cima, o marinho continua: na arte 3/4 e na PERFIL, o manto sobre o ombro é índigo.
  - A/B: o ob1A, com 7 de comprimento, deixava uma fresta branca entre a ponta e a asa; o ob1B ficou.
- **Régua rc3**: 15 PASSA, 1 ATENÇÃO (tronco, 8 sólidos, já justificado), salto 20,9, 35 cores. Glowmask: 294 texels.
  - Nada se cruza no idle, na briga nem no aberto.

## Rodada ob2 (rc5): o ombro em camadas, sem vão (crítico rc3)

O crítico rc3 deu geral 6 por teto: no 3/4, no perfil e na rinha a face de cima, inclinada a 47,5°, lia OMBREIRA
marinho, e havia um vão preto no canto de dentro. Os mesmos 2 blocos, nenhuma peça nova:

- **Geometria**: 9 de comprimento, 1 u a mais para DENTRO. Pivô (5,3; 34,5), e a ponta 0,5 mais baixa, em (11,4; 27,9).
  O alto fica a ≤ 1 u da ficha FRENTE.
- **Face de cima, em y do mundo**: as camadas da ficha PERFIL e da arte 3/4.
  - Acima de 31,2: a gola lavanda (vlavanda 1, a beira 2), com tufos de 2 tx 1,4 u mais baixos a cada 4 colunas.
  - De 31,2 a 29,6: o manto na sombra (marinho 2,5 / 3,0).
  - Embaixo: a cava de ouro (vouro 1).
  - Nessa face a lib dá o x espelhado (memória pintura-espelho-face-up), e as faixas saíam invertidas, com o ouro no
    pescoço. Agora ela usa x = 2·de + w − x.
- **O vão preto**: achado com um raio da câmera do 3/4. Girada, a face de BAIXO do ombro de lá vira para dentro e
  aparece sobre o pescoço; no roxo 3, na sombra, lia buraco. Agora é a gola 1 tom abaixo (vlavanda 2). Os pixels
  quase pretos no canto caíram de ~550 para 0 nos 2 lados.
- **Régua rc5**: 15 PASSA, 1 ATENÇÃO (tronco), salto 21,7, 35 cores. Glowmask: 294 texels.
  - Nada se cruza nas 3 animações.
  - Prancha de escala nova (ao lado do Blaziken e do Decidueye): `scratchpad/cv/escala_rc5_10.png`.

## Rodada rc6: a cava de perfil numa faixa só (crítico rc5)

- **O problema**: de perfil, a cava (nº 17) saía em 2 listras. Por cima, o ouro da face de cima, (211,169,64). Por baixo,
  o ouro da PONTA do ombro: girada 47,5°, essa face olha para fora e para baixo e o ouro saía ocre, (127,86,15). Entre as
  duas ficava uma linha quase preta.
- **Agora**: a ponta (3 × 9) é o manto na sombra (vmarinho 3), sem ouro. O mapa de pixels da o8, feito para a face de
  fora quando ela era de pé, saiu (está em scratchpad/rc2_bak). A cava fica só na faixa de vouro 1 da face de cima.
- **A/B do arco** (opcional do crítico): as 2 colunas da frente e as 2 de trás 1 linha abaixo liam escadinha. Ficou a reta.
- **Régua rc6**: 15 PASSA, 1 ATENÇÃO (tronco), salto 21,7, 35 cores. Glowmask: 294 texels. Nada se cruza.
