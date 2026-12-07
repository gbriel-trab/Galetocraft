# Crítico — 5ª passada do esboço (03/12)

VEREDITO: REPROVADO — não mostre ao dono

PRIMEIRA IMPRESSÃO (como o dono diria): "De frente e de perfil agora é o Cocórvolt: chapéu, capa fechada, manto com o V dourado e a cauda em cúpula com os raios. Mas no 3/4, que é a arte grande, a cauda some atrás da capa; de costas ele tem uma carinha na nuca; e na rinha a cauda afunda no chão."

O QUE O DONO VAI APONTAR PRIMEIRO:
1. A CAUDA FORA DO PERFIL.
   - No 3/4 parado (e6_34, e6_jogo_d) sobram só pontas escuras além da asa. Dos raios aparecem 560 px amarelos, contra ~2 400 de UM raio no perfil (e6_la_arte34). Na arte grande ela é um leque do tamanho da asa, com 2 ⚡.
   - Na rinha ela fica debaixo da asa erguida com ~1 ⚡ (e6_la_rinha_cauda) e desce 7,1 u ABAIXO DO CHÃO (medido nos texels opacos na pose briga: plano do meio y −7,09, leque_d y −7,06; e6_rinha_p mostra as pontas abaixo dos pés).
   - De costas, na rinha, a massa da cauda fura o sino como um cubo escuro (e6_rinha_costas).
2. A NUCA DE COSTAS LÊ UMA CARINHA (e6_la_nuca).
   - Na textura são 2 pares de traços escuros 2×1 sobre uma faixa lisa #946c98, com uma lingueta clara embaixo: lê 2 olhos e uma boca de língua de fora.
   - Acima disso, a caixa escura da cabeça e a caixa do pescoço com moldura leem "chaminé de caixas" debaixo do chapéu.
   - Do lado direito, entre a bochecha, o talismã e o alto da asa, ficam 1 450 px de fundo (e6_vao_costas). Ali aparecem também uma lasca de marinho e 1 px de ouro.
3. O ROSTO DE PERTO.
   - Bico de dado, oliva de lado (#957611), igual à 4ª passada.
   - Barbelas de laço.
   - NOVO: a gola da frente em listras verticais de 1 px lê BARBA. Com as bochechas em degrau ao lado, fica "velho de barba e suíças" (e6_la_rosto). Na 4ª passada eu aceitei essa gola: não vi.

PORTÕES DO ESTILO: rodei a régua de novo e deu o mesmo resultado.
- escala 1,34 · tamanho quebrado 0 % · pixel esticado 0 % · planos 34 % · tronco 5 sólidos.
- cabeça: 9 caixas de massa e 10 % de planos (os 8 painéis de 1 u do chapéu).
- pintura, só informativa no esboço: vizinhos 10,4 % · salto 28,1 · tons por face 2,5 · chapada 60 % · cores 39.
- → 8 PASSA · 3 ATENÇÃO · 0 REPROVA. As 3 ATENÇÕES têm o motivo escrito em traducao.md ("Régua do esboço"). Aceito.
- 58 peças (38 sólidos, 20 planos): +2 planos de ombro, que eu pedi e justifiquei.

ROSTO (close nos 3 ângulos): olhos 2 · pupilas 0 (a ficha não tem) · bico 1 · barbelas 2. Contei no 3/4: um olho por lado, sem duplicar na quina.
- Expressão: fenda brava debaixo do V escuro. OK.
- Reconhece? De frente, de perfil e no 3/4, sim.
- O que lê errado:
  - bico de dado, com o lado oliva (#957611 = #f8c41c × 0,6);
  - barbelas lado a lado, 3 × 4 cada, com a base escura: laço ou gravata borboleta;
  - gola listrada: barba;
  - lado da cabeça escuro com a placa do talismã por cima (lista b).

MODELO ABERTO:
- Asa aberta: tem as massas da ficha, e as primárias agora são escalonadas (FEITO). Ainda lê errado em 3 lugares:
  - as rêmiges pendem a prumo, iguais, em PENTE ou franja; na ficha EM RINHA elas varrem em diagonal para a ponta;
  - na rinha a ponta da asa esticada cai ~70° e vira um painel de tiras paralelas: "pá na ponta" (e6_la_asa_estendida);
  - a asa erguida, de perfil, é um plano de quina que passa 4–5 u acima da ponta do chapéu e lê ANTENA; no 3/4 a dobra entre ombro e meio lê papelão dobrado, com as pontas viradas PARA FORA (na ficha elas curvam para a cabeça) (e6_la_asa_erguida).
- Dobra para o parado: sim, pelos 2 conjuntos, com a decisão escrita.
- Abre para a rinha sem peça nova: sim. Mas a cauda atravessa o chão e a massa atravessa o sino (itens 1c e 1d).
- Faces escondidas pintadas: sim.

ANTES × DEPOIS DA PRÓXIMA RODADA DA 4ª PASSADA:
1. CAUDA → METADE.
   - a) Mapa do perfil: FEITO.
     - Medi a cauda contra a ficha de perfil e ela bate: topo y 35,5 (ficha 34,2), fundo até z 27,5 (ficha 27,1), ponta de baixo y 4,4 (ficha 3,6), frente encostada atrás da nuca (z 9,8–10,7; ficha 9,3–12,4).
     - Lê cúpula de foices.
     - Restam 2 dentes de 1 px na beira de trás (linhas 13 e 24 do mapa).
     - As 3 pontas de baixo penduram em paralelo e leem dedos.
   - b) Raios: METADE.
     - Têm o tamanho da ficha (11 × 5), mas o desenho escolhido (N1) é de traços HORIZONTAIS com um degrau vertical. Lê "Z de escada" ou zigue-zague. A ficha tem 2 cunhas DIAGONAIS que afinam nas pontas, e o vosso próprio N4 ("Z deitado") e o N6 do teste_raio2 leem mais ⚡ no tamanho de jogo.
     - Eu pedi z 18–28; ficaram em z 13–22, e por isso somem atrás da asa no 3/4: pela geometria, a câmera a 45° só vê a cauda além da beira da asa onde x + z > ~18.
   - c) Briga: METADE.
     - ~1 ⚡ à vista, contra a meta de 2.
     - A cauda desce 7,1 u abaixo do chão.
     - A massa e o sino se cruzam em 13 pontos, e isso aparece de costas.
     - Os 2 "leques" têm 28 texels opacos de 242 cada (uma linha de 1 px e um toco 3×3). Abertos, são FIOS pendurados entre as pernas (e6_textura_sino_leque).
   - d) Sino: FEITO. Pétalas em camadas, encostado na faixa, e de costas lê o sino da ficha. A pétala do meio (lente de 6 px, como eu pedi, mas alta) lê coluna ou zíper: a minha meta não deu a altura (ver abaixo).
   - e) Pontas fora do sino de costas: FEITO. NOVO: de perfil a beira do sino, vista de quina, é um fio vertical claro de y 3 a 23 entre a asa e a cauda, com 2 fiapos abaixo da massa, nos 2 perfis (e6_fio_sino_perfil).
2. OMBRO E PESCOÇO → FEITO.
   - Pescoço 10 × 9 × 12: 0 px de fundo entre o peito e a cabeça nos 2 perfis (contei por preenchimento: só restam os brancos dos olhos).
   - Ombro a prumo, no tom 0: fecha o V e somem as 2 lajes. Aceito o desvio, com as medidas de luz e os testes o_ang/o_t0.
   - Gola a 60°: de perfil cobre a frente do pescoço.
   - Cava: a minha meta "B ≤ 40" foi cumprida e mesmo assim a cor lê oliva (#957611). O erro foi da meta, não da execução: quem faz o oliva é o matiz H 46° escurecido a 0,6.
   - Resta: o topo do ombro é uma prateleira reta em y 31, com quina viva atrás (rodada da asa).
3. COSTAS DO PESCOÇO → METADE.
   - b) FEITO: plano até y 25,9, faixa com 3 u à mostra, sem marinho embaixo.
   - a) NÃO FEITO: não há folhas. A textura do pescoço de trás e do plano da nuca é uma faixa lisa com traços 2×1 (o V de 1 linha); lê carinha.
   - O meu pedido de "costas da cabeça lisas" foi ERRO MEU. Na ficha de costas a juba começa logo abaixo da aba e cobre a cabeça (e6_ficha_costas_zoom); a caixa escura lisa lê caixa.
4. TINTA → METADE.
   - a) Bico: a foto mostra #957611 (4ª passada #977a2e): ainda oliva.
   - b) Ápice: FEITO. O X e os furos sumiram e a ponta lê dourada.
   - c) Dedos: FEITO. Não são mais bota preta. Agora a garra lê sola (rodada da perna).
   - d) Anéis da canela: NÃO EXISTEM. A canela é #f0b030 chapado nas 4 faces (li a textura pixel a pixel), e a folha diz "anéis de 1 tx a cada 3".
   - e) Talismã: o A/B foi feito e escolheu-se o B. Mas a cunha de baixo do ⚡ é uma linha de 1 px com um ponto solto, e de costas lê "?" (e6_la_talisma).
5. PRIMÁRIAS → FEITO (18/16/14/12/10, bico 5 → 3 → 1). A "pá" que sobra é da pose (item 4 abaixo).

PARTE POR PARTE × FICHA:
| parte | a ficha tem | o modelo lê | pior ângulo | nota | correção concreta |
|---|---|---|---|---|---|
| leitura geral de longe | galo escuro de chapéu, capa em sino, leque de cauda com ⚡ | galo de chapéu com capa e poncho; no 3/4 sem cauda | 3/4 jogo | 6 | item 1a/1b |
| rosto | fenda brava, gancho, gotas, lado malva | olho certo; bico de dado oliva; barbelas de laço; gola de barba | close frente/perfil | 5 | 3a, 3c agora; o resto na rodada do rosto |
| cabeça e chapéu | cone 15°, raio, ponta de ouro; juba cobrindo a cabeça de costas | chapéu certo, ápice limpo; de costas, caixa escura | costas | 6 | 2a, 2b |
| pescoço e gola | gola em pontas na frente e de perfil, juba de folhas atrás | perfil fechado (bom); frente em barba; nuca em carinha; vão branco | costas | 4 | itens 2 e 3c |
| tronco e barriga | manto, V dourado, tabardo, faixa grossa | frente boa; faixa de costas certa; cava oliva de lado | perfil | 6 | 3a |
| asas | capa em sino; aberta em leque de lâminas | fechada contínua (bom); aberta em pente; na rinha "pá" e "antena" | rinha perfil | 5 | item 4 |
| coxas, canelas e pés | canela laranja com escamas, garras curvas | canela lisa, lado mostarda, garra lê sola | frente | 5 | 3b; garra na rodada da perna |
| cauda | cúpula de 5 foices, 2 ⚡ diagonais, leque no 3/4 e na rinha | perfil certo; ⚡ em degrau; some no 3/4; afunda no chão na rinha; leques de fio | 3/4, rinha | 4 | item 1 |
| costas | juba de folhas de ±9 u, faixa, sino | faixa e sino bons; carinha na nuca; vão no ombro | costas | 4 | item 2 |
| acessórios | talismã ⚡ com margem, medalhão | medalhão bom; talismã "?" de costas | costas | 4 | 3d |
| pintura | — | esboço, sem nota (abaixo) | — | — | itens 3 |
| animação | — | só poses; a cauda atravessa o chão na briga | rinha | — | 1c |
| encaixe no Cobblemon | — | pixel certo; destoa no rosto de dados e no 3/4 sem cauda | prancha | 6 | itens 1 e 3 |

TRAÇOS DA FICHA: A, 9 de 20 fiéis (eram 7) · B, 9 de 14 (eram 6).
- A FIEL ou SIMPLIFICADO CERTO: 1 cone, 2 topo, 3 raio do chapéu, 8 olho, 16 manto, 18 faixa (agora com 3 u de costas), 20 tabardo, 21 saia, 22 asa fechada (perfil contínuo).
- A DEFORMADO:
  - 10 cabeça: lado escuro; de costas é caixa.
  - 11 bico: dado oliva.
  - 12 barbelas: laço.
  - 14 gola: barba de frente; de perfil, OK.
  - 17 debrum: a cava oliva.
  - 23 asa aberta: pente, pá, antena.
  - 25 cauda: some no 3/4 e afunda no chão.
  - 26 raios: degrau horizontal e não visíveis no 3/4.
  - 27 canela: sem escamas, lado mostarda.
  - 29 pé: garra-sola.
  - 34 cara: perfil escuro.
- B FIEL ou SIMPLIFICADO CERTO: 4 palha, 5 borda azul, 6 aba por baixo, 19 medalhão, 24 roxo sob a asa, 35 manto abaixo da faixa, 37 sino, 38 ápice, 42 dobra.
- B DEFORMADO: 7 talismã ("?"), 15 juba (carinha), 36 fileiras (tracejado), 39 nuca em V (12 u contra ~18).
- B PERDIDO: 9 faíscas (rodada do rosto).
- Folha × textura (texto que a imagem desmente):
  - nº 27, "anéis de escama… no tom vizinho": não há anel nenhum.
  - nº 15, "3 folhas em lente de 4 tx… atrás 5": não há lente; só traços 2×1.
  - nº 25, "1 LEQUE por lado com a metade de baixo da F3": 28 texels, uma linha de 1 px.
  - nº 11 e 17, "bico/cava no tom claro": na foto, #957611.
  - nº 25, a briga: a folha não diz que a cauda desce 7,1 u abaixo do chão.
- Acrescentar na folha:
  - nº 15/39: "de costas a juba começa logo abaixo da aba, cobre a cabeça e tem ~18 u de largura (86 px a 4,8 px/u na ficha COSTAS), folhas mais claras que o dorso";
  - nº 26: "2 cunhas DIAGONAIS, ~30°";
  - C novo: "EM RINHA: a ponta da primária de fora da asa esticada fica azul-elétrica (#4f75ce), onde nasce o arco" — vai com o nº 32 (glowmask na briga, se o dono quiser o arco).

PINTURA (visual do jogo): é esboço e não tem nota. Leem errado:
- bico, maxila e cava de lado #957611 (oliva);
- canela de lado #8d671c (mostarda) e chapada nas 4 faces;
- gola da frente em listras de 1 px (barba);
- nuca em traços 2×1 (olhos e boca);
- topo da caixa da cabeça e do pescoço claro (um fio claro contorna a caixa no 3/4 de costas e no perfil);
- talismã "?".

PEÇAS: total 58 (38 sólidos, 20 planos); por parte, dentro do orçamento (partes.md §0).
- Peças sem efeito: os 2 leques da cauda (28 texels cada). No parado ficam colados no plano do meio; na briga são fio. Ou viram foice de verdade, ou saem.

AO LADO DO COBBLEMON (escala_cocorvolt_v5):
- O pixel não destoa (1,34 contra Decidueye 1,54 e Blaziken 1,00).
- Destoa no rosto: bico e barbelas em dado, e agora a gola em barba.
- Destoa no 3/4: a silhueta vira "sino com chapéu" sem a cauda. O Decidueye e o Blaziken leem a mesma silhueta de identidade de qualquer ângulo.

COBRANÇA (regras esquecidas):
- Traço de identidade menor que na ficha (critico.md §3; fidelidade.md §6, "fiéis e um pouco exageradas"). A cauda é uma das 3 coisas de reconhecer, e a arte grande (3/4) é a vista em que ela mais aparece. Eu pedi os raios em z 18–28 na 4ª passada; vieram em 13–22.
- Atravessar (critico.md §3; animacao.md, pés no chão): cauda a −7,1 u na briga e massa × sino. O CRUZA mediu peça contra peça, mas não contra o CHÃO. Os pés da briga também descem 0,8 u (pe dedo y −0,83).
- Plano de quina vira fio (critico.md §3; licoes.md, Reestudo 28/11): leques de 1 px, beira do sino de perfil, asa erguida de perfil.
- "Ponto colorido isolado perto do olho lê segundo olho" (licoes.md, Pirococó r12). Aqui são 2 pares de traços escuros na nuca, que leem rosto. O dono já disse: "ele tem 2 PARES DE OLHOS e você está dando nota 7".
- "Inventar barba que a ficha não tem" (critico.md §3, fidelidade.md §7). O dono: "barba e ela não tem".
- "Lado no tom ~1,2 da rampa (H 36–38): o amarelo vira oliva com a luz 0,6" e "bico laranja saturado (S ≥ 80)" (licoes.md, v120 r4 e "Rodadas com o crítico"). Pela 3ª passada seguida.
- Texto × imagem (licoes.md, 28/11: "só escrever o que foi CONFERIDO na foto"): anéis, lentes, leque, bico. O dono: "não quero ter que sempre ficar falando para notar pequenos detalhes".
- "De costas também é vista da ficha" (licoes.md, Reestudo 28/11): a juba de costas.
- "Essa pá no final da ponta das asas está feia" (licoes.md, Asas): a ponta da asa esticada na rinha.

CONFLITOS (estilo × ficha × decisão do dono):
1. Ombro a prumo contra a minha sugestão de ~10°: aceito o prumo. Foi medido e fecha o V.
2. Contagem de ⚡ (2 por vista na ficha) contra visibilidade no 3/4: resolver pela POSIÇÃO dos 2 raios (z 18–27) e pelos leques sem ⚡. Pôr ⚡ nos leques daria 3 no perfil.
3. Talismã: a ficha tem 2,5 u de largura e ele está em 5 tx (2×). O traço de 1 tx do ⚡ fica abaixo do mínimo de 2 tx para risco escuro sobre claro. Aceito 1 tx só se o desenho não ler "?" nos 2 lados.
4. Chapéu a 15° (ficha): mantido.

NOTA GERAL: 6/10 (era 5,5). Tetos aplicados:
- partes lendo outro objeto (nuca em carinha, leques de fio, talismã "?", gola de barba no close) → essas partes ≤ 4 e geral ≤ 6;
- cauda atravessando o chão → cauda ≤ 5 (e lê fio → 4);
- rosto 5 → geral ≤ 6;
- no tamanho de jogo, no 3/4, lê 6.

PRÓXIMA RODADA (nesta ordem; foto antes e depois na mesma câmera; CRUZA e CHÃO nas 3 poses; a rodada mantém ≤ 58 peças):
1. CAUDA (a parte sozinha, depois no conjunto).
   a. Raios.
      - Trocar o N1 pelo N4 ("Z deitado", 10 × 5) ou pelo N6 do vosso teste_raio2: 2 cunhas DIAGONAIS a ~30°, ≥ 3 px junto da dobra, afinando a 1 px nas pontas, 1 degrau só, nenhum traço horizontal com mais de 3 px. O 2º espelhado na altura.
      - Na metade de fora: z 18–27.
      - Meta: no 3/4 parado (câmera e6_34) ≥ 1 ⚡ inteiro, ≥ 1 800 px amarelos a 900² (hoje 560). No perfil, os 2 continuam inteiros.
   b. Leques.
      - Ou viram foice de verdade: ≥ 5 tx de corpo até 85 % do comprimento, ≥ 120 texels opacos, beira de fora pixel a pixel com 1 px escuro, SEM ⚡. Ficam abertos ±25° em Y já no parado (de costas fazem o V das penas da ficha; no 3/4 dão volume além da asa).
      - Ou saem (56 peças).
      - Meta: no 3/4 a cauda aparece ≥ 8 u além da beira da asa entre y 18 e 30. De frente nada passa da asa. De costas, nenhuma beira serrilhada.
   c. Chão na briga.
      - Baixar menos (40° → 15–20°) e/ou a posição y −5 → 0.
      - Meta: o texel opaco mais baixo da cauda ≥ y 0,5 em todos os instantes da briga (hoje −7,1). Pés no chão (hoje −0,83).
   d. Massa × sino na briga.
      - A massa no osso do corpo (ou escala 0 na briga, com a raiz conferida sem vão).
      - Meta: CRUZA 0, e nenhuma face da massa visível em e6_rinha_costas.
   e. Leque na rinha ao LADO do corpo, fora da asa erguida, como o EM RINHA.
      - Meta: na rinha 3/4, ≥ 2 ⚡ inteiros (≥ 2 800 px amarelos; hoje 1 544). Nada pendurado entre as pernas abaixo de y 3.
   f. Beira do sino de perfil.
      - Colunas |x| > 8 transparentes abaixo de y 12, ou o plano 1,5 u à frente para a asa tapar a beira.
      - Meta: 0 px do sino fora da cauda nos 2 perfis.
   - Se chegar como está, o dono vai dizer: "a cauda é o que mais aparece na imagem e aqui não aparece".
2. JUBA DE COSTAS (cabeça de trás + pescoço de trás + plano da nuca; um desenho só no mundo).
   a. 2 fileiras de folhas:
      - em cima 5, as de fora saindo de baixo da aba;
      - embaixo 3, a do meio até y 26;
      - folha CLARA (o tom da juba da ficha) sobre o fundo escuro #31253a;
      - entre folhas, um V escuro que sobe 3–4 linhas em diagonal;
      - nenhum traço 2×1 isolado em par.
   b. Costas da cabeça com a fileira de cima: desfaço o meu "lisas".
   c. Plano da nuca de 12 → 16 u (±8), com as folhas de fora descendo por cima do ombro.
      - Meta: 0 px de fundo entre bochecha, talismã e asa (hoje 1 450). 0 px de marinho e de ouro à mostra de costas acima da faixa.
   d. Faces de cima da cabeça e do pescoço na sombra da aba: sem fio claro.
   - Frase do dono se não for feito: "por que ele tem uma cara nas costas?"
3. TINTA (só pintura).
   a. Bico, maxila e cava, faces de lado: matiz 36–38°, S ≥ 80 %, V 100 % (ex. #ffad1f).
      - Meta na foto: G/R ≤ 0,70 (hoje 0,79).
      - O lado da canela no mesmo matiz.
   b. Anéis da canela de verdade: 1 tx em y 3, 6 e 9, 1 tom abaixo.
      - Meta: visíveis em e6_pe.
   c. Gola da frente: pontas de 3 tx com ponta (3 → 1 px) e o V escuro 2 tons abaixo entre elas.
      - Meta: nenhuma coluna clara de 1 px com mais de 3 px de altura no close da frente.
   d. Talismã: cunha de baixo com 2 px na raiz. Ex., no miolo 3 × 7: `..X / .XX / XX. / XXX / .XX / .X. / X..`. Testar contra o atual no tamanho de jogo, de frente e de costas.
      - Meta: não lê "?" em nenhum dos lados.
4. POSE DAS ASAS NA BRIGA (só pose, sem peça).
   a. Asa esticada: a ponta segue a linha da asa, com as primárias em leque e só as pontas curvando.
      - Meta: na rinha de frente, a ponta da primária mais longa é o ponto mais afastado do corpo, na altura do pulso ou acima.
   b. Asa erguida: medir a linha de cima em 5 pontos contra a ficha (licoes.md, Pirococó an7).
      - Meta: de perfil, nada da asa acima da ponta do chapéu. No 3/4, as pontas viradas para a cabeça.

Com 1 a 3 feitos e conferidos nas fotos, sem leitura nova errada, o esboço vai ao dono; o 4 pode ir junto se sair só com a pose. O resto fica para as rodadas de parte.

O que fica para as rodadas de parte (lista b, com o que acrescento):
- rosto: gancho do bico; barbela em gota; lado da cabeça malva claro; talismã 2 u para trás; pálpebra brava; faíscas;
- asa: 3 fileiras; topo do ombro sem prateleira (canto de trás arredondado em 2 degraus); rêmiges da aberta em diagonal para a ponta (hoje pente);
- cauda: as 3 pontas de baixo curvando para a frente, com comprimentos diferentes (hoje dedos); pétala do meio do sino 3 → 8 → 3 e mais curta (hoje coluna);
- acessórios: contas e filete;
- perna: joelho; garra curva na ponta do dedo (hoje lê sola).

Recortes gravados em C:\Users\rafae\Desktop\GALETOCRAFT\modelos\cocorvolt\v20\revisao\critico\ :
e6_la_costas, e6_la_perfil, e6_la_arte34, e6_la_rinha, e6_la_raios, e6_la_nuca, e6_la_rosto, e6_la_talisma, e6_la_rinha_cauda, e6_la_asa_estendida, e6_la_asa_erguida, e6_la_34costas, e6_vao_costas, e6_buracos, e6_fio_sino_perfil, e6_textura_mapas, e6_textura_sino_leque, e6_ficha_costas_zoom, e6_ficha_perfil_zoom, e6_ficha_rinha_ponta, e6_cauda_antes_depois (.png)
