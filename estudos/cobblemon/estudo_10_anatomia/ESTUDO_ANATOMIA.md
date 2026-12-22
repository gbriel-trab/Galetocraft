# Estudo 10 — Anatomia parte por parte e revisão de todos os estudos do Cobblemon (23/11/2026)

**Pedido do dono:** "Junte todas as informações de todos os estudos feitos sobre a modelagem do cobblemon, pegue tudo
neles e revise detalhadamente, enquanto olhe todos os dados relacionados a design 3d e adaptação do 2d em 3d
possíveis dentro dessa modelagem, formas geométricas como eles aplicam pra deixar uma adaptação fiel ao 2d [...].
Faça um estudo sobre cada parte do corpo e como elas foram adaptadas bem, estude cabeça, pescoço, peitoral, barriga,
pernas, pés, coxas, asas, braços, ombros e etc ..."

**O que este estudo faz:**

1. **Revisa os 9 estudos anteriores** (§1): o que cada um ensinou, o que continua valendo, o que foi corrigido e as
   contradições entre eles, agora resolvidas com dados novos.
2. **Mede cada parte do corpo** em todos os bípedes do Cobblemon (§2 a §13): cabeça, pescoço, peitoral, barriga,
   ombro, braço, mão, asa, quadril e coxa, canela, pé e dedos, cauda.
3. **Cataloga as formas geométricas** e onde cada uma é usada (§14).
4. **Junta a passagem do 2D para o 3D parte por parte** (§15).
5. **Fecha uma régua por parte**, em unidades para um galeto de 48 u (§16), e compara com os nossos (§17).

**Amostra (medida por script, um modelo por vez):**

| grupo | modelos | exemplos |
|---|---|---|
| todos com osso de tronco | 655 de 715 espécies do Cobblemon 1.6.1 | — |
| bípedes de pé (2 pernas, tronco acima do chão) | **287** | — |
| bípedes **adultos** (última evolução ou sem evolução) | **165** | Blaziken, Machamp, Lucario, Tyranitar… |
| bípedes com braço | 232 | — |
| **aves** (lista por número da Pokédex) | **57** | — |
| aves **adultas** | **30** | Pidgeot, Braviary, Talonflame, Staraptor, Corviknight, Moltres… |
| aves **filhotes** (1º estágio) | 17 | Torchic, Pidgey, Starly, Rowlet, Quaxly… |
| **aves com braço** | **10** | Blaziken, Combusken, Decidueye, Quaquaval, Empoleon, Delibird, Archeops… |
| nossos aprovados | 5 | Cocórrego v25, Esporocó v12, Pirococó r22, Cocórak v50, Cocórion v42 |

Os galetos são **aves adultas de pé**, com asa ou com braço. As linhas que mais importam nas tabelas são por isso
**aves adultas** e **aves com braço**; os bípedes adultos entram como referência geral.

**Medidas:** em **fração da altura do bicho no jogo** (H = altura do 1º quadro do `ground_idle`), salvo quando a
linha diz outra coisa. "Mediana (p25–p75)": metade dos modelos fica entre p25 e p75.

**Arquivos:**

| tipo | onde |
|---|---|
| este estudo | `estudo_10_anatomia/ESTUDO_ANATOMIA.md` |
| molde de proporção (as medianas montadas em caixas) | `estudo_10_anatomia/prancha_molde.png` |
| pranchas de cada parte isolada, 16 espécies do Cobblemon | `prancha_pescoco.png`, `prancha_tronco.png`, `prancha_braco.png`, `prancha_asa.png`, `prancha_pernas.png`, `prancha_pes.png`, `prancha_cauda.png` |
| as mesmas pranchas dos nossos 5 aprovados | `nossos_pescoco.png`, `nossos_tronco.png`, `nossos_braco.png`, `nossos_asa.png`, `nossos_pernas.png`, `nossos_pes.png`, `nossos_cauda.png` |
| números | `../dados_estudo10/` (`anatomia_cobblemon.json`, `anatomia_nossos.json`, `resumo.txt`, `resumo.json`) |
| scripts | `../scripts/medir_anatomia.py`, `resumo_anatomia.py`, `prancha_anatomia.py`, `prancha_molde.py` |

**Licença:** os modelos do Cobblemon (CC não comercial) e a arte oficial (Nintendo/Game Freak) servem só como
referência de técnica. Nenhuma geometria, textura ou arte deles entra no Galetocraft. As pranchas deste estudo só têm
renders dos modelos; nenhuma arte oficial foi baixada de novo (a comparação com o 2D usa as pranchas locais dos
Estudos 2, 7 e 9, que ficam fora do repositório).

---

## 0. Resumo: as 12 descobertas que mais importam

1. **Adulto e filhote são dois moldes diferentes.** Cabeça de ave adulta = **0,20** da altura (largura 0,18); de
   filhote = **0,46** (largura 0,39). Isso resolve a contradição entre o Estudo 1 (cabeça 0,15–0,24) e o Estudo 9
   (0,25–0,30): o 9 misturou filhotes. **Galeto adulto: cabeça 0,18–0,25.**
2. **O tronco é uma coluna de 2 caixas** (mediana em todos os grupos). A largura quase não muda de baixo para cima
   (0,29 → 0,28 nos bípedes adultos). O "funil" do corpo vem da **perna e do pescoço**, não do tronco.
3. **Tronco de ave é FUNDO:** fundo ÷ largura = **1,43** nas aves adultas (bípedes em geral 0,95). A ave é uma caixa
   deitada, comprida para trás, levemente inclinada (peito alto, cauda baixa).
4. **A barriga é sempre pintura, nunca peça.** Nenhum grupo tem cubo de barriga na mediana; 80 % têm uma mancha clara
   na frente do tronco, que ocupa **toda a largura** e 60–86 % da altura, com borda em degraus. A frente fica só 9–12 %
   mais clara que o lado.
5. **O pescoço quase não aparece.** Ave adulta: 0,00 de pescoço à mostra; ave com braço: 0,05. Quando existe, é **1
   caixa** com largura de **0,7–0,83 da cabeça** (não um palito). A divisa cabeça/pescoço/peito é pintada.
6. **O ombro é a quina do tronco.** O braço nasce a **0,86–0,87 da altura do tronco**, a **0,83–0,86 da meia largura**
   (por dentro da beira) e no **meio do fundo**. Entra 1–2,5 u no tronco. Ombreira em peça: quase nunca.
7. **Braço = 3 segmentos de comprimento igual** (0,20 + 0,20 da altura, mão 0,14). Nas aves com braço o antebraço é
   **mais grosso** que o braço (punho de penas) e leva **5–6 planos** de franja.
8. **Asa fechada é plano, não bloco.** Ave adulta: **0 sólidos e 3 planos** na mediana. Nasce no terço da frente do
   tronco, a 0,75 da altura dele, vai para trás e para baixo, passa das costas 0,15 da altura e acaba a 0,12 do chão.
9. **A coxa de ave fica DENTRO do corpo** (0 % para fora da largura do tronco) e entra nele 0,12 da altura; o que se vê
   é a "calça" pintada e a canela. Lutadores (Blaziken, Machamp) põem 15–20 % da coxa para fora.
10. **Canela de ave adulta é fina: 0,05 da altura** (2–3 u num bicho de 48 u), com **0,71 da grossura da coxa**.
11. **Pé de ave é chato e comprido:** 0,27 de comprimento com os dedos, **0,04 de altura** (1–2 u), 3 dedos abertos
    só **±14°** + dedo de trás; garra = último pixel escuro ou plano.
12. **Cauda de ave = leque de 3 planos** (0 sólidos), 0,41 da altura, quase na horizontal (−1°), nascendo a 0,27 da
    altura do tronco.

E duas coisas que o estudo mostra sobre os nossos (§17): **troncos com 3–12 caixas** (o Cobblemon usa 2) e **dedos
abertos 28–42°** (o Cobblemon, 14°). As duas são diferenças de construção, não de pintura.

---

## 1. Revisão dos 9 estudos anteriores

### 1.1 O que cada estudo ensinou e se continua valendo

| estudo | data | tema | o que ensinou (essência) | situação depois do Estudo 10 |
|---|---|---|---|---|
| 1 | 18/11 | estilo semi-voxel | 1 px = 1 u; cubos inteiros; ~57 peças; planos para tudo que é fino (45 % dos cubos); rotação rara (11 %); rosto = caixa + olhos em peça; cabeça pequena no adulto | **vale**, com 2 ajustes: o tronco é 2 caixas (não 1) e a cabeça é 2–3 cubos de massa |
| 2 | 21/11 | pintura, ossos, animação, 2D→3D | luz pintada fraca (topo +6 %, base −6 %); passo de tom ~5,5 %; giro de matiz 4°; pernas filhas do `body` (96 %); pivô da cabeça na nuca; laço de 4 s com respiração de 2 s; atraso de 30° por elo; o redondo vira caixa quase cúbica | **vale**; corrigido aqui: "fundo ≈ largura" vale para bípedes, **não para aves** (1,43) |
| 3 | 21/11 | animação de combate | linha do tempo dos golpes, impacto sincronizado com a vida | vale (não é de forma) |
| 3T | 21/11 | corpo do Tyranitar | funil coxas 41 > peito 25 > pescoço 15 > cabeça; coxas para fora do tronco; pescoço em 2 caixas; pose vem da animação | **vale para colossos**; o Estudo 10 mostra que no bípede comum o tronco é coluna e o funil é menor |
| 4 | 21/11 | rostos | máscara escura + branco encostado + moldura; olho 2–3 px; bico saturado 1/4–1/3 do rosto; barbela em lóbulos | **vale** |
| 5 | 22/11 | leitura como ave | 8 regras (corpo de ave primeiro, perna à mostra, base estreita, crânio de adulto ≤ 0,23, borda recortada, nada de estátua, cor de pena, cor em zonas) | **vale**; "tronco começa ≥ 0,20": ave com braço 0,24, ave com asa 0,18 (p25 0,15) — a regra serve para galeto com braço; com asa, 0,15–0,20 |
| 6 | 22/11 | partes separadas e modelo aberto | braços em T na geometria (85°), pose pelo idle (30°); cada parte num osso com pivô na junta; coxa é peça própria | **vale e foi confirmado em 232 bípedes** (83° → 33°) |
| 7 | 22/11 | penas | pena que faz silhueta = plano estreito (2 u); pena de dentro = pintura; leque de 3 a ~55°; corrente de 2–4 elos | **vale**; confirmado: asa fechada 0 sólidos e 3 planos, cauda 3 planos |
| 8 | 22/11 | pintura pixel a pixel | 4 tons por material; degradê em degraus por toda a face; lado com a frente clara; divisa serrilhada; sombra colorida | **vale** (é proposta para A/B, ver 1.2) |
| 9 | 23/11 | cabeças, olhos e bicos | cabeça em 1–3 cubos, mais funda que larga; olho 2×2–2×3 rente; pálpebras em peça; bico em 2 peças, 0,43 da largura, terço de baixo | **vale**, com 1 correção: "cabeça 0,25–0,30 da altura" mistura filhotes — **adulto = 0,18–0,25** |

### 1.2 Contradições entre os estudos, e como ficam

| assunto | o que um disse | o que o outro disse | como fica (com o dado novo) |
|---|---|---|---|
| tamanho da cabeça | Est. 1: ave adulta 0,15–0,24 | Est. 9: 0,30 (todos), 0,25 (aves) | o 9 misturou estágios. **Adulto 0,20 (0,16–0,27); filhote 0,46.** Galeto = adulto |
| largura do crânio | Est. 5: ≤ 0,23 da altura | Est. 9: largura ≈ altura da cabeça (1,0) | os dois batem para adulto: largura **0,18** (aves adultas) |
| tronco | Est. 1: "uma caixa" | Est. 6: 3 caixas (2–4) | **2 caixas** (2–3) em 165 adultos; 1 caixa só em 12 % dos adultos (20 % das aves adultas, 41 % dos filhotes) |
| fundo do tronco | Est. 2: fundo ≈ largura (0,82–1,11) | — | bípedes 0,95; **aves adultas 1,43** |
| grão na pintura | Est. 2 e 8: o Cobblemon tem ~5 % de grão nas passagens | PADRÃO (v1, Cocórak v45): "zero granulado, zonas lisas" | o PADRÃO é a decisão do dono e vale; o grão do Est. 8 só entra se ganhar o A/B. O Est. 8 já diz que o grão fica **só nas passagens**, não na área |
| largura da pena | Est. 7: planos estreitos, 2 u, uma pena por plano | PADRÃO: "penas largas, máx. 2 blocos, sem vão" | o PADRÃO veio de reprovação real (Pirococó, Cocórak) e vale para penas de massa; o Est. 7 vale para pena que sai do contorno (crista, cauda, ponta de asa). Não é o mesmo tipo de pena |
| início do tronco | Est. 5: ≥ 0,20 da altura | Est. 10: ave com asa 0,18 | com braço ≥ 0,20 (mediana 0,24); com asa 0,15–0,20 |
| colosso | Est. 3T: pernas > peito (funil) | Est. 10: tronco coluna, coxa 0,42 do tronco | o funil é do **colosso** (Tyranitar, Emboar): coxa 50 % para fora. Galeto comum não precisa |
| fase das cadeias | Est. 2 (1ª versão) leu a fase dos nossos ao contrário | correção no próprio Est. 2 §3.6 | aplicado nos aprovados em 21/11 (atraso de 30°, ponta atrasada) |

### 1.3 O que nenhum estudo tinha medido (e este mede)

O pescoço como parte própria; a barriga (forma e tamanho da mancha); o ombro (onde o braço nasce e quanto entra);
o comprimento e a grossura de cada segmento do braço e da perna; o encaixe da coxa no tronco; o pé (altura,
comprimento, dedos, abertura, dedo de trás); a asa fechada (onde nasce, até onde vai, de que é feita); a cauda (elos,
planos, ângulo); e tudo isso separado por **estágio** (adulto × filhote).

---

## 2. O molde de proporção

![molde](prancha_molde.png)

`prancha_molde.png` monta em caixas as medianas dos adultos, num bicho de 48 u (3 blocos). Não é um modelo para
copiar: é a **régua visual** das proporções. As medianas vêm de espécies diferentes; a perna foi encaixada mantendo as
razões entre coxa, canela e pé.

**A) Ave adulta com asa:** cabeça pequena sobre um tronco fundo; pescoço quase escondido; asa colada no lado,
descendo para trás; coxa dentro do corpo; canela fina; pé chato e comprido; cauda em leque.

**B) Ave adulta com braço:** tronco mais estreito e mais alto do chão (0,24); pescoço curto à mostra; braços saindo da
quina de cima do tronco, abertos 41° no idle; coxa com um pouco para fora; pé mais curto.

---

## 3. CABEÇA (encaixe; a construção do rosto está no Estudo 9)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Cocórrego · Esporocó · Pirococó · Cocórak · Cocórion) |
|---|---|---|---|---|---|
| altura ÷ altura do bicho | 0,23 (0,17–0,30) | **0,20** (0,16–0,27) | 0,46 | **0,20** (0,18–0,24) | 0,22 · 0,17 · 0,37 · 0,18 · 0,12 |
| largura ÷ altura do bicho | 0,24 | **0,18** (0,14–0,28) | 0,39 | 0,20 | 0,31 · 0,22 · 0,19 · 0,23 · 0,14 |
| fundo ÷ altura do bicho | 0,29 | 0,25 | 0,57 | 0,22 | — |
| largura da cabeça ÷ largura do tronco | 0,78 | **0,70** | 1,00 | 0,76 | 0,62 · 1,00 · 0,45 · 0,40 · 0,64 |
| cubos sólidos de massa | 3 | **2** | 2 | 2 | 6 · 1 · 9 · 1 · 3 |
| quanto a cabeça afunda no pescoço/tronco (÷ altura da cabeça) | 0,01 | 0,10 | 0 | 0 | — |
| a frente da cabeça passa do peito (÷ altura) | 0,09 | 0,09 | 0,18 | **0,01** | — |
| centro da cabeça à frente do centro do tronco (÷ fundo do tronco) | 0,31 | 0,30 | 0,35 | 0,10 | 0,09 · 0,08 · 0,23 · 0,29 · 0,20 |
| pivô da cabeça: altura (0 = base) · fundo (0 = frente) | 0,13 · 0,62 | **0,35 · 0,57** | 0,08 · 0,61 | 0,12 · 0,56 | — |
| inclinação no idle (para baixo) | 5° | 2,5° | 2,5° | 2° | — |

**Como é construída:**
- **Uma caixa quase cúbica** (1–3 cubos de massa), de ave um pouco mais funda que larga. O redondo da arte não vira
  geometria (Estudos 2 e 9).
- **A cabeça adulta é 0,70–0,78 da largura do tronco.** Mais larga que o tronco só em filhote (1,00) e em "mascote".
- **Fica à frente do tronco:** o centro da cabeça está 0,3 do fundo do tronco à frente do centro dele (ave de asa) —
  a cabeça "olha para a frente" por cima do peito. A ave com braço é mais a prumo (0,10).
- **Encaixe:** a base da cabeça encosta no topo do tronco/pescoço (folga 0) e afunda até 0,10 da própria altura. Não
  há vão.
- **Pivô:** no pé da nuca nos bípedes (0,13 da altura, 0,62 para trás). Na ave adulta o pivô sobe para **0,35 da
  altura** da cabeça: o pescoço entra no meio de trás da cabeça, não embaixo dela (ver Pidgeot, Talonflame e Braviary
  na `prancha_pescoco.png`).

**2D → 3D:** cabeça redonda → caixa; olhos grandes → 2×2 rente com pálpebras em peça; contorno, brilho e sombra
somem; a máscara vira pintura grande (Estudos 4 e 9). **O tamanho é reduzido no adulto** (0,20): a arte desenha a
cabeça maior, o modelo a mantém pequena e deixa a crista/topete dar o volume.

**Regra (galeto adulto):** altura 0,18–0,25 da altura total; largura 0,70–0,80 da do tronco; 1–2 cubos de massa;
centro à frente do tronco; pivô na nuca (ave de pé: a 1/3 da altura da cabeça, 0,6 para trás).

---

## 4. PESCOÇO

![pescoço](prancha_pescoco.png)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos |
|---|---|---|---|---|---|
| tem cubo de pescoço | 62 % | **73 %** | 47 % | 70 % | Cocórak e Cocórion sim; os outros 3 não |
| cubos sólidos | 1 | **1** (1–2) | 0 | 1 | Cocórak 2 · Cocórion 4 |
| **parte à mostra** (entre o tronco e a cabeça ÷ altura) | 0,03 | **0,00** (0,00–0,05) | 0,03 | **0,05** | Cocórak 0,03 · Cocórion 0,10 |
| largura ÷ largura da cabeça | 0,73 | **0,83** (0,76–1,00) | 0,58 | 0,70 | Cocórak 1,37 · Cocórion 1,31 |
| largura ÷ largura do tronco | 0,52 | 0,59 | 0,69 | 0,55 | 0,55 · 0,83 |
| altura ÷ altura do bicho (a caixa inteira, à mostra ou não) | 0,16 | 0,24 | 0,19 | 0,13 | 0,15 · 0,15 |
| onde nasce no tronco (÷ altura do tronco) | 0,98 (topo) | **0,76** (na frente de cima) | 0,95 | 0,99 | 0,89 · 1,00 |
| inclinação no idle (para a frente) | 4° | 4° | 5° | 2° | 0° |
| planos de gola presos no pescoço | **0** | **0** | 0 | 0 | Cocórak 16 · Cocórion 20 |

**Como é construído (prancha):**
- **É um encaixe, não uma haste.** Na ave adulta a caixa do pescoço tem **0,83 da largura da cabeça** e fica quase
  toda escondida: metade dentro do tronco, metade dentro da cabeça. Pidgeot, Talonflame e Braviary: cabeça, pescoço e
  peito formam uma coluna contínua, inclinada para a frente.
- **Nasce na frente de cima do tronco** (0,76 da altura dele), não no topo do meio: o pescoço sai do "peito" da caixa
  funda.
- **A divisa é pintada.** O que separa cabeça, pescoço e peito é a cor (o colar vermelho do Braviary, o capuz do
  Decidueye, o babador do Talonflame), com a fronteira serrilhada.
- **Pescoço longo só quando a arte é longa:** Quaquaval (corrente em S), Braviary (2 caixas). Mesmo então, com
  largura de ~0,5–1,0 da cabeça.
- **Colosso (Tyranitar, Emboar, Delibird):** pescoço em degraus de caixas cada vez menores ("zigurate"), cada degrau
  1–2 u menor por lado.
- **Nenhum plano de gola** no pescoço do Cobblemon. A gola de pena (Blaziken, Combusken) fica **no tronco**, na beira
  de cima, em franja de planos com dentes (Estudo 7).

**2D → 3D:** a curva do pescoço da arte vira **um bloco largo e curto** ou some; a separação de cor da arte (colar,
babador) vira pintura na caixa. A arte nunca vira um "palito" de pescoço.

**Regra:** 0–1 caixa de 0,7–0,85 da largura da cabeça, à mostra no máximo 0,05 da altura (1–3 u em 48 u), nascendo
na frente de cima do tronco, inclinada 3–5° no idle. A gola de pena do galo (nossa identidade) pode existir, mas fica
presa ao tronco/pescoço como franja curta, nunca escondendo o encaixe.

---

## 5. PEITORAL E TRONCO

![tronco](prancha_tronco.png)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Crg · Esp · Pir · Crk · Crn) |
|---|---|---|---|---|---|
| **cubos sólidos** | **2** (2–3) | **2** (2–3) | 2 (1–2) | 2,5 | **9 · 5 · 12 · 8 · 3** |
| altura ÷ altura do bicho | 0,41 | 0,42 | 0,36 | 0,36 | 0,53 · 0,42 · 0,53 · 0,39 · 0,26 |
| largura ÷ altura do bicho | 0,31 | 0,30 | 0,37 | 0,26 | 0,50 · 0,22 · 0,43 · 0,56 · 0,22 |
| **fundo ÷ largura** | 0,95 | **1,43** (0,99–1,74) | 1,38 | 0,91 | 0,91 · 1,40 · 0,59 · 0,93 · 0,80 |
| começa a (÷ altura, no jogo) | 0,19 | 0,18 | 0,15 | **0,24** | 0,14 · 0,21 · 0,12 · 0,17 · 0,36 |
| termina a | 0,64 | 0,63 | 0,56 | 0,61 | 0,67 · 0,64 · 0,65 · 0,56 · 0,62 |
| largura na faixa de baixo → de cima (4 faixas) | 0,29 → 0,28 | 0,30 → 0,29 | 0,37 → 0,37 | 0,26 → 0,21 | — |
| recuo da frente por faixa | 0 em todas | 0 | 0 | 0 | 0,04–0,06 na faixa de baixo |
| cubos girados · planos no tronco | 0 · 0 | 0 · 0 | 0 · 0 | 0,5 · 1,5 | 2–8 girados |
| inclinação no idle (+ = para a frente) | 1° | −3° (p25 −27°) | −5° | 0° | 0° |

**Forma das 2 caixas** (a de cima × a de baixo, só nos que têm 2+):

| grupo | "V" (peito mais largo em cima) | "pera" (base mais larga) | "coluna" (iguais) |
|---|---|---|---|
| aves com asa | **27 de 35** (largura de cima = 1,17 × a de baixo) | 4 | 4 |
| bípedes com braço | 34 de 198 | **129** (a caixa de cima é um "ombro"/gola menor) | 35 |
| aves com braço | 1 | 6 | 1 |

**Como é construído (prancha):**
- **Duas caixas, frentes alinhadas.** O recuo da frente é 0 em todas as faixas: o peito e a barriga ficam no mesmo
  plano; o volume do peito vem da caixa de cima ser **mais larga e mais funda**, não de "estufar" para a frente.
- **Ave de asa = peito em V:** caixa de baixo (barriga) e caixa de cima (peito) 17 % mais larga, um pouco à frente
  (Braviary, Corviknight, Pidgeot). O Corviknight faz o peito em V com caixas giradas 45°.
- **Bípede com braço = andares:** a caixa de cima é menor (Delibird, Empoleon, Emboar, Lucario): cria o degrau dos
  ombros e prepara o pescoço.
- **Lutador = V invertido:** peito largo sobre cintura fina (Machamp, Blaziken).
- **Ave é funda.** Pidgeot 1,78, Talonflame 1,77, Staraptor 1,82: o tronco é uma caixa deitada; a pose inclina essa
  caixa (Talonflame −45°, Braviary −30°) e o peito "sobe".
- **Sem planos no tronco** na mediana: franja de peito só quando a arte tem (Torchic, Combusken, Blaziken, Tyranitar).

**2D → 3D:** o peito arredondado e "estufado" da arte vira **a caixa de cima maior**, com a mancha clara pintada; a
silhueta curva some em degraus de 1–2 u. O ovo do corpo da arte vira **coluna de 2 caixas**, não um empilhado de
fatias.

**Regra:** 2 caixas (3 no máximo, com motivo); frentes alinhadas; ave de asa com a de cima ~15 % mais larga e funda
1,3–1,5 × a largura; galeto com braço com fundo ≈ largura; largura 0,26–0,31 da altura; do chão a 0,18–0,24; topo a
~0,62. Curva = degrau de 1–2 u entre as 2 caixas, nunca fatias.

---

## 6. BARRIGA

| medida (maior caixa do tronco, face da frente × face do lado) | bípedes adultos | aves adultas | aves com braço | nossos (Crg · Esp · Pir · Crk · Crn) |
|---|---|---|---|---|
| tem mancha clara na frente | **80 %** | 79 % | 100 % | todos |
| área da mancha ÷ face da frente | 0,38 | 0,23 | 0,39 | 0,59 · 0,60 · 0,64 · 0,09 · 0,59 |
| largura da mancha ÷ largura da face | **1,00** | 1,00 | 1,00 | 1,00 · 0,60 · 0,80 · 0,56 · 0,83 |
| altura da mancha ÷ altura da face | 0,86 | 0,63 | 0,64 | 0,79 · 1,00 · 1,00 · 0,36 · 1,00 |
| começa no topo da face? | sim (0,00) | sim (0,00; p75 0,28) | sim | — |
| largura por terço (cima · meio · baixo) | 1,00 · 1,00 · 0,78 | 0,91 · 0,73 · 0,30 | 0,91 · 1,00 · 0,00 | — |
| borda: fração das linhas com degrau | 0,36 | 0,33 | 0,50 | 0,20 · 0,00 · 0,20 · 0,57 · 0,33 |
| **luz da frente ÷ luz do lado** | **1,12** | **1,09** | 1,11 | **1,12 · 1,90 · 3,75 · 0,87 · 1,90** |
| cubo próprio de barriga | 0 % na mediana | 0 % | 0 % | 0 |

**Como é feita:**
- **Pintura, nunca peça.** A barriga é uma **mancha clara pintada na face da frente do tronco**.
- **Forma de escudo ou babador:** ocupa a largura toda em cima e afina para baixo. Nas aves adultas afina muito
  (0,91 → 0,73 → 0,30): é o "peito claro" que desce em ponta (Pidgeot, Braviary). Nas aves com braço vai até 2/3 da
  altura e para (0,64): o "colete" do Blaziken, o babador do Quaquaval.
- **Borda em degraus de 1 px** em 1/3 a 1/2 das linhas: a fronteira serrilhada do Estudo 8, aqui medida na barriga.
- **Contraste baixo:** a face da frente fica só **9–12 % mais clara** que a do lado. O motor ainda soma o dele
  (frente 0,8 × lado 0,6 = +33 %). Os nossos têm a frente **1,9 a 3,75 ×** mais clara que o lado (Esporocó, Pirococó,
  Cocórion): no jogo o creme do peito "acende" e o lado afunda.

**2D → 3D:** a barriga clara da arte vira **campo de cor na frente**, a borda da arte vira **degrau de pixel**, e a
sombra da arte (que desenha a barriga redonda) some: quem faz o volume é o degradê vertical em degraus (Estudo 8).

**Regra:** mancha clara pintada, largura total em cima, afinando para baixo (escudo) ou parando a 2/3 (colete); borda
serrilhada; a face da frente no máximo ~15–20 % mais clara que o lado em média (o branco puro fica pequeno, no
meio); nenhuma caixa de barriga.

---

## 7. OMBROS

| medida | bípedes adultos | aves adultas (com braço) | aves com braço | nossos: Cocórion · Cocórrego |
|---|---|---|---|---|
| ombro na largura (pivô do braço ÷ meia largura do tronco; 1 = na beira) | **0,86** (0,77–1,00) | 0,89 | 0,83 | 1,17 · 0,56 |
| ombro na altura (÷ altura do tronco; 1 = topo) | **0,87** (0,76–0,94) | 0,86 | 0,86 | 0,93 · 0,85 |
| ombro no fundo (0 = frente) | **0,50** | 0,48 | 0,50 | 0,57 · 0,55 |
| quanto o 1º segmento entra no tronco | 1 u (0,20 da largura dele) | 2,5 u (0,33) | 1,25 u (0,29) | 0 · 11 u (0,52) |
| ombreira em peça | quase nunca | não | não | não |

**Como é feito (prancha do braço, coluna "geometria"):**
- **O ombro é a quina de cima do tronco.** O pivô do braço fica um pouco **por dentro** da beira (0,83–0,86), perto do
  topo (0,86) e **no meio do fundo**. O braço sai da quina, encostado no topo do tronco.
- **O braço entra no tronco 1–2,5 u.** Assim, quando o idle baixa o braço, não abre vão no ombro.
- **Sem ombreira.** O "ombro largo" (Machamp, Emboar) é a caixa de cima do tronco mais larga, ou o 1º segmento do
  braço mais grosso; não uma peça a mais.
- **Os nossos:** o Cocórion põe o pivô **fora** do tronco (1,17) e o braço não entra nele (a gola cobre a junta);
  o Cocórrego põe o braço muito para dentro (0,56, a manga larga do quimono).

**2D → 3D:** o ombro arredondado da arte não vira peça: vira **a quina do tronco** e a junta fica escondida pela
entrada do braço.

**Regra:** pivô do braço a 0,83–0,9 da meia largura, 0,85–0,9 da altura do tronco, no meio do fundo; o 1º segmento
entra 1–2 u no tronco; nada de ombreira em peça (o "ombro" é a caixa de cima do tronco).

---

## 8. BRAÇOS, ANTEBRAÇOS, MÃOS E DEDOS

![braço](prancha_braco.png)

| medida (÷ altura do bicho) | bípedes adultos | aves com braço | nossos: Cocórion · Cocórrego |
|---|---|---|---|
| segmentos com cubo | 3 | 3 | 3 · 2 |
| **braço**: comprimento · grossura · fina | 0,20 · 0,12 · 0,09 | 0,20 · 0,12 · **0,07** | 0,15 · 0,11 · 0,10 · 0,30 · 0,25 · 0,23 |
| **antebraço**: comprimento · grossura · fina | 0,20 · 0,13 · 0,09 | **0,22 · 0,15** · 0,08 | 0,13 · 0,09 · 0,08 · — |
| **mão**: comprimento · grossura | 0,14 · 0,14 | — (sem mão em peça na mediana) | 0,16 · 0,11 · 0,29 · 0,29 |
| braço inteiro (do ombro à ponta) | 0,42 | 0,44 | 0,41 · 0,43 |
| dedos (raízes) | 1 (0–3) | 0 (0–2,5) | 0 · 0 |
| cubos sólidos · planos no braço inteiro | 5 · 2 | 4 · **5,5** | 7 · 4 · 3 · 3 |
| abertura na geometria (90° = em T) | **83°** | **86,5°** | 86° · **45°** |
| abertura no idle | **33°** | **41°** | 16° · 43° |
| ponta do braço no idle (÷ altura, do chão) | 0,27 | 0,30 | 0,26 · 0,28 |

**Como é feito:**
- **3 segmentos de mesmo comprimento** (braço ≈ antebraço ≈ 0,20 da altura), mão de 0,14. O braço inteiro tem ~0,42
  da altura e, baixado no idle, **a ponta fica a 0,27–0,30 do chão**: a mão cai na altura da coxa, ao lado dela.
- **Em T na geometria** (83–87°) e baixado pelo idle (33–41°). Confirmado em 232 bípedes (Estudo 6 tinha 15).
- **Ave com braço:** braço fino (0,07) e **antebraço mais grosso (0,15)**: o punho/antebraço leva as penas — franja de
  5–6 planos (Combusken, Quaquaval, Hawlucha) ou a chama do Blaziken. Mão em peça é rara: a "mão" é a ponta do
  antebraço + garras em plano (Combusken: 3 garras planas).
- **Mão do bípede comum** é um bloco do tamanho da grossura do antebraço (0,14 × 0,14): mão "de desenho", grande.
  Dedos poucos (0–3), quase sempre 1×1 ou planos; o polegar é o mais comum.
- **Cubos inteiros e retos:** 0 cubos girados no braço (mediana). A dobra do cotovelo é do osso, não do cubo.

**2D → 3D:** o braço fino e comprido da arte vira **3 tiras de 2–4 u**; o tufo de penas do punho vira **leque de
planos no antebraço**; as garras viram **planos** ou o último pixel escuro; a pose da arte (braço erguido, punho
fechado) vai para a animação — a geometria fica em T.

**Regra:** braço, antebraço e mão em ossos próprios, em T (~85°); comprimentos 0,20 · 0,20–0,22 · 0,14; grossura
0,07–0,12 (ave: braço fino, antebraço grosso com franja de penas); ponta a ~0,28 do chão no idle; garras em plano.

---

## 9. ASAS

![asa](prancha_asa.png)

| medida | aves adultas | aves filhotes | bípedes c/ asa (inclui dragões) | nossos: Esporocó · Pirococó · Cocórak |
|---|---|---|---|---|
| cubos sólidos · planos (asa fechada, um lado) | **0 · 3** (0–2 · 1–4) | 0 · 2 | 0 · 3 | 2 · 4 · 3 · 1 · 4 · 5 |
| só planos (sem nenhum sólido) | 62 % | 60 % | 66 % | não · não · não |
| quando sólida: espessura (÷ altura) | 0,06 (≈ 2–3 u em 48 u) | 0,09 | 0,06 | 0,11 · 0,12 · 0,10 |
| segmentos | 3 | 3 | 2,5 | 2 · 2 · 1 |
| comprimento (do pivô à ponta ÷ altura) | **0,59** (0,46–0,81) | 0,52 | 0,53 | 0,50 · 0,51 · 0,55 |
| onde nasce: altura do tronco · fundo (0 = frente) · largura (1 = beira) | **0,75 · 0,34 · 1,00** | 0,71 · 0,27 · 1,00 | 0,81 · 0,45 · 1,00 | 0,67 · 0,57 · 1,00 · 0,85 · 0,47 · 0,58 · 1,11 · 0,51 · 0,85 |
| ponta mais baixa no idle (÷ altura, do chão) | **0,12** | 0,10 | 0,15 | 0,04 · 0,06 · 0,11 |
| passa das costas no idle | **0,15** | 0,02 | 0,15 | 0,19 · 0,10 · 0,06 |
| abertura na geometria · no idle | 76° · **18,5°** | 85° · 5° | 82° · 41° | geometria **24° · 7°** · 101°; idle 21° · 7° · 13° |
| asa aberta e fechada em conjuntos separados | 38–44 % | — | — | não |

**Como é feita (prancha):**
- **A asa fechada é uma "capa" de planos colada no lado.** Ave adulta: 0 sólidos e 3 planos. Quando é sólida, é uma
  **laje de 2–3 u** (Braviary, Pidgeot), nunca um bloco.
- **Nasce no terço da frente do tronco**, a 3/4 da altura dele, na beira — ou seja, no "ombro" da ave. Vai **para trás
  e para baixo**, passa das costas 0,15 da altura e termina a **0,12 do chão** (perto do tornozelo), sem tocar o chão.
- **De frente, a asa emoldura a barriga:** a cor da asa (marrom do Pidgeot, vermelho do Braviary) fica dos lados do
  peito claro. É a "moldura" do Estudo 4 aplicada ao corpo.
- **Ponta em degraus:** a beira de baixo e de trás é recortada em pixel, pena a pena (Decidueye: franja; Braviary:
  degraus de 2 px; Talonflame: rêmiges pretas em plano).
- **Em T na geometria (76–85°), fechada no idle (5–18°).** 38–44 % das aves têm a asa aberta como **outro conjunto
  de geometria** (`wings_open`/`wings_closed`): a fechada é desenhada fechada, a aberta só aparece no voo.
- **Asa-braço (Sirfetch'd, Decidueye, Empoleon):** quando a asa faz papel de braço, vira braço (3 segmentos) com a
  "mão" de penas em planos; nadadeira (Empoleon) é uma laje fina.

**2D → 3D:** a asa dobrada da arte, cheia de penas sobrepostas, vira **3 planos (ou 1 laje) com as penas pintadas em
listras e a ponta recortada**; a asa aberta da arte vai para o conjunto de voo ou para o golpe. As penas internas não
viram geometria (Estudo 7).

**Regra (galeto de asa):** asa fechada = laje de 2–3 u ou 2–4 planos, colada no lado; nasce a ~0,75 da altura do
tronco, no terço da frente; comprimento ~0,6 da altura; ponta a ~0,12 do chão e 0,10–0,15 atrás das costas; em T na
geometria, fechada no idle; cor diferente da barriga, emoldurando-a. (O Cocórak v50 — asa grande "do topo do ombro ao
fim da coxa" — está dentro destes números: nasce no ombro, termina a 0,11 do chão.)

---

## 10. QUADRIL E COXAS

![pernas](prancha_pernas.png)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Crg · Esp · Pir · Crk · Crn) |
|---|---|---|---|---|---|
| cubos sólidos na coxa | 1 | 1 | 1 | 1 | 2 · 2 · 3 · 1 · 2 |
| altura · largura · fundo (÷ altura) | 0,19 · 0,12 · 0,17 | **0,18 · 0,09 · 0,12** | 0,10 · 0,07 · 0,08 | 0,19 · 0,11 · 0,12 | (larg) 0,14 · 0,09 · 0,10 · 0,24 · 0,14 |
| largura da coxa ÷ largura do tronco | 0,42 | **0,32** | 0,20 | 0,41 | 0,28 · 0,40 · 0,22 · 0,42 · 0,63 |
| **parte da coxa fora da largura do tronco** | 0,19 (0–0,50) | **0,00** (0–0,17) | 0 | 0,15 | 0 · 0 · 0 · 0,15 · 0,29 |
| quanto a coxa sobe dentro do tronco (÷ altura) | 0,11 | 0,12 | 0,06 | 0,08 | 0,03 · 0,02 · 0,14 · 0,11 · 0,02 |
| quadril na largura (÷ meia largura do tronco) | 0,71 | **0,56** | 0,50 | 0,67 | 0,44 · 0,50 · 0,27 · 0,70 · 0,75 |
| quadril na altura do tronco (0 = base) | 0,14 | 0,14 | 0,10 | 0,07 | — |
| quadril no fundo (0 = frente) | 0,50 | **0,56** | 0,53 | 0,53 | — |
| vão entre as pernas (÷ altura) | 0,08 | 0,05 | 0,06 | 0,05 | 0,06 · 0,02 · 0,03 · 0,16 · 0,02 |
| perna filha do tronco (e não do `body`) | 0 % | 0 % | 0 % | 0 % | 0 % |

**Como é feita (prancha):**
- **Ave: a coxa é escondida.** Fica **dentro** da largura do tronco (0 % para fora), sobe 0,12 da altura para dentro
  dele, e o que se vê é a **"calça" pintada** no pé do tronco e na coxa (Talonflame cinza, Braviary azul, Pidgeot
  creme). O quadril fica um pouco para trás do meio (0,56) — o peso da ave cai atrás do peito.
- **Lutador (Blaziken, Machamp, Combusken): a coxa aparece** e sai 15–60 % para fora do tronco (Combusken 0,58: a
  "calça" de penas laranja é a coxa larga). Mesmo assim é **1 cubo** por coxa.
- **Colosso (Tyranitar, Emboar):** coxa grande, metade fora do tronco (o "funil" do Estudo 3T).
- **Sempre 1 cubo, reto, filho do `body`.** Pivô no quadril, perto da base do tronco (0,07–0,14).

**2D → 3D:** a coxa emplumada da arte ("calça") vira **uma caixa reta escondida no corpo + pintura** na ave, ou **uma
caixa à mostra** no lutador. A curva da coxa ("coxinha") não vira cubos empilhados: é 1 caixa, com no máximo 1 plano de
franja na beira de baixo (Estudo 7).

**Regra:** 1 cubo por coxa; ave de asa: dentro da largura do tronco, entrando ~0,12 da altura nele, quadril a ~0,55
da meia largura e um pouco atrás do meio; galeto lutador/com braço: até ~0,2 para fora; colosso (Cocórak): até 0,5.

---

## 11. CANELAS (tarso)

| medida (÷ altura do bicho) | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Cocórak · Cocórion) |
|---|---|---|---|---|---|
| comprimento | 0,20 | **0,13** (0,09–0,23) | 0,12 | 0,18 | 0,15 · 0,22 |
| grossura (maior · menor) | 0,15 · 0,10 | **0,09 · 0,05** | 0,10 · 0,06 | 0,11 · 0,08 | 0,16 · 0,14 · 0,05 · 0,05 |
| grossura da canela ÷ da coxa | 0,95 | **0,71** | 1,31 | 0,93 | 0,48 · 0,32 |
| inclinação no idle (+ = pé para a frente) | 0° | 2,5° (filhotes 9°) | 9° | 0° | 0° · 18° |
| inclinação da coxa no idle | 0° | −0,5° (p25 −7°) | −4° | 0° | 0° · −12° |
| altura da perna à mostra (do chão ao tronco) | 0,19 | 0,18 | 0,15 | 0,24 | 0,17 · 0,36 |

**Como é feita:**
- **Tira fina e reta**, 1 cubo, de **2–3 u** num bicho de 48 u. É a parte mais fina do corpo, e é isso que faz a ave
  "ficar de pé em palitos" (Pidgeot, Talonflame, Corviknight).
- **Zigue-zague da perna de ave:** coxa um pouco para trás, canela um pouco para a frente (filhotes: −4° e +9°). Nos
  adultos o ângulo é pequeno; a leitura de "perna de ave" vem da canela fina, não de uma dobra forte.
- **Pintura:** anéis de escama em 1 px (Combusken), cor de pele/bico; nenhum plano.

**2D → 3D:** a perna escamosa e fina da arte vira **uma tira de 2–3 u com anéis pintados**; o joelho para trás da arte
vira só uma leve inclinação no idle.

**Regra:** 1 cubo de 2–3 u de grossura (0,05–0,08 da altura), comprimento 0,13–0,18, ~0,7 da grossura da coxa;
leve zigue-zague no idle (coxa −3 a −5°, canela +5 a +10°).

---

## 12. PÉS E DEDOS

![pés](prancha_pes.png)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Crg · Esp · Pir · Crk · Crn) |
|---|---|---|---|---|---|
| comprimento com os dedos (÷ altura) | 0,21 | **0,27** (0,21–0,31) | 0,33 | 0,23 | 0,29 · 0,20 · 0,22 · 0,33 · 0,21 |
| comprimento sem os dedos | 0,15 | **0,11** | 0,15 | 0,13 | 0,19 · 0,11 · 0,12 · 0,18 · 0,21 |
| largura | 0,12 | 0,12 | 0,17 | 0,13 | 0,15 · 0,13 · 0,15 · 0,26 · 0,16 |
| **altura** | 0,06 | **0,04** (≈ 2 u em 48 u) | 0,06 | 0,04 | 0,08 · 0,02 · 0,02 · 0,04 · 0,03 |
| cubos do pé (sem dedos) | 1 | 1 | 1 | 1 | 2 · 2 · 3 · 2 · 4 |
| dedos | 1 (0–2) | **3** (0–4) | 3 | 1 | 3 · 3 · 3 · 3 · 0 |
| **dedo de trás** | não | **sim** (≥ 50 %) | sim | não | não · não · não · não · não |
| dedos: sólidos · planos | 0 · 0 | **3,5 · 3,5** | 0 · 4 | 3 · 3 | 6 · 0 · 3 · 0 · 6 · 0 · 6 · 0 · 0 · 0 |
| **abertura dos dedos** (giro do dedo lateral) | 0° | **14°** (0–20°) | 0° | 0° | **28° · 30° · 35° · 42°** · — |
| pé virado para fora no idle | 12,5° | 0° | 9° | 17,5° | 0° (Cocórak 8°) |
| pé à frente do peito | 0,00 | **−0,06** (atrás do peito) | −0,06 | +0,03 | — |
| pé atrás do quadril (calcanhar/dedo de trás) | 0,07 | 0,11 | 0,15 | 0,07 | — |

**Como é feito (prancha, vista de cima e de lado):**
- **Ave: pé chato.** Altura de **1–2 u**. De lado é uma régua fina; de cima é um leque.
- **3 dedos para a frente + 1 para trás.** O do meio reto; os laterais abertos só **±14°** (até 20°). O de trás curto,
  reto. Cada dedo = **1×1 u** (às vezes 2 u de largura) de 3–6 u de comprimento, em 1–2 segmentos.
- **Garra:** um **plano** fino na ponta (Talonflame, Pidgeot: os traços finos nas pontas da prancha) ou o **último
  pixel escuro** pintado no dedo. Garras grandes (Braviary) = dedo de 3×3 com plano escuro dobrado.
- **Os pés ficam embaixo do corpo, atrás do peito** (−0,06): de frente, a barriga cobre o começo dos dedos.
- **Pé de pato (Sirfetch'd, Delibird, Farfetch'd):** 1 laje sem dedos, a membrana pintada.
- **Bípede comum (mamífero, lutador):** 1 caixa de pé, sem dedos em peça; virado 12–17° para fora no idle.

**2D → 3D:** os dedos finos com unhas da arte viram **tiras de 1×1 + plano/pixel escuro**; o leque de dedos vira
abertura de ~14°; o dedo de trás, quando a arte mostra, vira 1 tira curta. Nada de volume no pé.

**Regra:** pé de 2 u de altura, 0,25–0,30 de comprimento com os dedos; 3 dedos 1×1 (ou 1×2) com os laterais a
±12–18°, dedo de trás curto quando a ficha tiver; garra em plano ou pixel escuro; pés embaixo do corpo, atrás da
linha do peito.

---

## 13. CAUDA

![cauda](prancha_cauda.png)

| medida | bípedes adultos | aves adultas | aves filhotes | aves com braço | nossos (Esp · Pir · Crk · Crn) |
|---|---|---|---|---|---|
| elos (ossos em cadeia) | 3 | **2** (1–3) | 2 | 3,5 | 2 · 1 · 4 · 3 |
| sólidos · planos | 2 · 2 | **0 · 3** (0–1,5 · 1–5) | 0 · 2,5 | 2 · 3,5 | 0 · 3 · 1 · 2 · 16 · 6 · 1 · 6 |
| comprimento (÷ altura) | 0,51 | **0,41** (0,32–0,55) | 0,41 | 0,39 | 0,36 · 0,43 · 0,82 · 0,30 |
| elevação da ponta no idle (+ = para cima) | +6° | **−1°** (−16 a +20) | +29° | −11° | −41 · −66 · +41 · −47 |
| nasce a (÷ altura do tronco, 0 = base) | 0,18 | **0,27** | 0,48 | 0,26 | 0,21 · 0,72 · 0,43 · 0,07 |
| base ÷ largura do tronco | 0,50 | **0,73** | — | 0,61 | — |
| ponta ÷ base (afinamento) | 0,60 | 0,62 | — | 0,65 | — |

**Como é feita (prancha, vista de cima):**
- **Ave: leque de 3–5 planos** saindo do terço de baixo das costas, quase na horizontal. De lado vira uma linha fina;
  de cima, um leque largo (base 0,73 da largura do tronco), cada pena com listras de cor (Braviary vermelho/amarelo/
  azul, Talonflame preto/amarelo) e a ponta recortada.
- **Bípede comum:** 2–5 caixas em corrente afinando (0,60), elevada uns 6°.
- **O leque é pose, a corrente é movimento:** o leque fica quase parado no idle; a corrente balança com atraso de 30°
  por elo (Estudo 2).

**2D → 3D:** as penas da cauda que a arte mostra separadas viram **o mesmo número de planos** (Estudo 7); a cauda
grossa vira corrente de caixas que afinam.

**Regra:** ave/galeto de cauda de pena = leque de 3–5 planos (ou elos de 2 para a curva da foice do galo), base ~0,7
da largura do tronco, nascendo a ~0,27 da altura do tronco; cauda massuda = 2–4 caixas afinando a ~0,6. (O Cocórak
v50 — pluma de 4 elos, 0,82 da altura, +41° — é uma escolha de design da ficha, aprovada, fora da faixa das aves.)

---

## 14. AS FORMAS GEOMÉTRICAS E ONDE CADA UMA ENTRA

| forma | como é | onde entra | números |
|---|---|---|---|
| **caixa quase cúbica** | 1 cubo, lados parecidos | cabeça, tronco de bípede, mão | cabeça: larg ≈ alt; tronco: fundo/larg 0,95 |
| **caixa deitada funda** | 1 cubo comprido para trás | tronco de ave | fundo/larg 1,43 |
| **pilha de 2 caixas** | 2 cubos de frente alinhada, a de cima maior (V) ou menor (ombros) | tronco | 2 cubos (2–3); degrau 1–2 u por lado |
| **zigurate** | 3+ caixas cada vez menores | pescoço/tronco de colosso (Tyranitar, Emboar, Delibird) | degrau 1–2 u |
| **tira** | cubo comprido e fino | braço, antebraço, canela, dedo | 2–6 u de grossura; dedo 1×1 |
| **laje** | cubo com um lado de 1–3 u | asa fechada sólida, nadadeira, pé de ave, pé de pato | asa 0,06 da altura; pé 0,04 |
| **plano recortado** | cubo de espessura 0, borda em pixel | asa fechada, cauda, crista, franja, garra, dedo de trás | asa 3; cauda 3; braço de ave 5,5 |
| **leque** | 3 planos irmãos girados | cauda, crista, topete, dedos | ±14–25° (dedos ±14°; cauda ±20–25°; crista ~55° total) |
| **corrente** | planos ou caixas em ossos encadeados, pivô na base | cauda longa, crista longa, pescoço em S | 2–4 elos; ponta atrasada 30° |
| **cubo girado 45°** | losango de frente | focinho (Tyranitar), peito em V (Corviknight), gancho de bico | raro: 0 no tronco e nas pernas (mediana) |
| **decalque com `inflate`** | placa de 0–1 u encostada, +0,01–0,04 | olho, pálpebra, placa do rosto | rosto (Estudos 1 e 9) |
| **pintura no lugar da forma** | sem geometria | barriga, divisa cabeça/pescoço, "calça" da coxa, escamas, penas do corpo | barriga em 80 %; coxa de ave 0 % para fora |

**Quanto cada parte gira e usa plano (mediana, aves adultas):**

| parte | sólidos | planos | cubos girados |
|---|---|---|---|
| cabeça (massa) | 2 | 1 | 0 |
| pescoço | 1 | 0 | 0 |
| tronco | 2 | 0 | 0 |
| braço (ave com braço) | 4 | 5,5 | 0 |
| asa | 0 | 3 | — |
| perna inteira (coxa + canela + pé + dedos) | 7 | 4 | 0 |
| cauda | 0 | 3 | — |
| **corpo sem rosto e sem crista** | **~16** | **~16** | **~0** |

**A lógica das formas:**
1. **Massa = poucas caixas retas** (cabeça, tronco, coxa: 1–2 cubos cada, sem giro).
2. **Membro = tiras** (2–3 segmentos; a dobra é do osso).
3. **Contorno = planos** (asa, cauda, crista, franja, garras).
4. **Detalhe = pintura** (barriga, calça, escamas, penas do corpo, divisas).
5. **Curva = degrau** (entre as 2 caixas do tronco, na ponta recortada), nunca cubos girando aos poucos.
6. **Giro só quando a peça é uma pena, uma garra ou um losango proposital.**

---

## 15. Do 2D para o 3D, parte por parte (síntese)

Junta o que os Estudos 2, 7, 8 e 9 viram nas pranchas arte × modelo (Torchic, Combusken, Blaziken, Talonflame,
Braviary, Hawlucha, Rowlet, Decidueye, Pidgeot, Farfetch'd e outros) com as medidas deste estudo.

| parte | na arte 2D | no modelo 3D | o que fica fiel | o que é simplificado |
|---|---|---|---|---|
| cabeça | redonda, grande, olhos grandes com brilho | caixa de 1–2 cubos, 0,20 da altura no adulto, olho 2×2 | posição do olho (meio), máscara, bico no terço de baixo | volume redondo, tamanho do olho, contorno |
| crista/topete | penas separadas no contorno | leque/corrente de planos estreitos, mesmo nº de penas | silhueta e nº de pontas | penas internas |
| pescoço | curva visível ou nenhuma | 0–1 caixa larga (0,8 da cabeça), quase escondida | a cor do colar/babador | a curva |
| peitoral | estufado e redondo | caixa de cima maior (ave: 1,17 ×) e mais funda | a massa e a cor do peito | a curva (vira degrau) |
| barriga | campo claro com sombra redonda | mancha clara pintada, largura toda, afinando, borda serrilhada | forma e posição da mancha | a sombra (o motor e o degradê fazem) |
| ombro | arredondado | quina do tronco; o braço entra 1–2 u | posição | a forma redonda |
| braço | fino, em pose de ação | 3 tiras em T na geometria, pose pelo idle | comprimento e grossura relativa | dobra (animação) |
| antebraço/punho de ave | tufo de penas | antebraço mais grosso + leque de 5–6 planos | o tufo | cada pena |
| mão | dedos e garras | bloco do tamanho do antebraço, 0–3 dedos, garras em plano | nº de garras visíveis | falanges |
| asa fechada | muitas penas sobrepostas | 3 planos ou laje de 2–3 u colada no lado, ponta recortada | onde começa, onde acaba, cor | as penas (listras pintadas) |
| asa aberta | pose de ação | outro conjunto de geometria ou animação | — | — |
| coxa | "calça" de penas | ave: caixa escondida + pintura; lutador: caixa à mostra | a calça (cor e beira) | a curva |
| canela | fina, escamosa | tira de 2–3 u com anéis pintados | a finura | as escamas (1 px) |
| pé | 3 dedos + 1 atrás, unhas | almofada chata de 2 u + dedos 1×1 a ±14° + garra em plano/pixel | nº de dedos | volume, unhas |
| cauda | penas em leque | leque de 3–5 planos com listras | nº de penas e listras | a curva de cada pena |
| cor | iluminada, com contorno e brilho | meio-tom ~6–9 % mais escuro e mais saturado, rampa de 4 tons, sem contorno | matiz e desenho das marcas | luz, sombra e contorno da arte |
| pose | ação | neutra, de pé, membros em T na geometria | — | a pose vira animação |

**O princípio que atravessa todas as partes:** a arte é lida em **massas** (o que ocupa espaço) e **contornos** (o que
recorta a silhueta). Massa vira caixa reta; contorno vira plano recortado; tudo o mais vira pintura. A fidelidade é
medida em **posição, proporção, cor e número de pontas**, não em curva.

---

## 16. Régua por parte para os galetos (proposta; valores em u para 48 u de altura)

> Proposta para os próximos galetos e para o que estiver em produção. **Os aprovados ficam travados.** A ficha da
> espécie continua mandando: estes números são a faixa de partida e a conferência, não um molde a copiar.

| parte | galeto com ASA | galeto com BRAÇO | conferir |
|---|---|---|---|
| cabeça | 9–12 u de altura (0,18–0,25), largura 0,70–0,80 do tronco, 1–2 cubos | idem | `cabeca.alt`, `cabeca.larg_tronco` |
| pescoço | 0–1 caixa, 0,8 da largura da cabeça, à mostra ≤ 2 u, na frente de cima do tronco | 1 caixa, 0,7 da cabeça, à mostra 2–3 u | `pescoco.a_mostra` |
| tronco | 2 caixas, a de cima ~15 % mais larga; larg 13–15 u; fundo 1,3–1,5 × a largura; do chão a 8–10 u | 2 caixas; larg 12–14 u; fundo ≈ largura; do chão a 10–12 u | `tronco.n_solidos` ≤ 3 |
| barriga | pintura: escudo claro, largura toda em cima, afinando; frente ≤ ~1,2 × a luz do lado | pintura: colete até 2/3 | `barriga.luz_frente_lado` |
| ombro | — | pivô a 0,85 da meia largura, 0,86 da altura do tronco, meio do fundo; entra 1–2 u | `braco.ombro_*` |
| braço | — | 3 ossos em T; 10 + 10 u (antebraço mais grosso, com franja de 5–6 planos); garras em plano | `braco.abertura_r` ≈ 85° |
| asa | 3 planos ou laje de 2–3 u; nasce a 0,75 da altura do tronco no terço da frente; 28 u; ponta a ~6 u do chão; T na geometria | — | `asa.ponta_baixo_j`, `asa.abertura_r` |
| coxa | 1 cubo 4–5 × 9 × 6 u, dentro da largura do tronco, entrando ~6 u nele | 1 cubo 5 × 9 × 6 u, até 20 % para fora | `perna.coxa.fora_tronco` |
| canela | 1 cubo 2–3 u de grossura, 6–9 u | 3 u de grossura, 8–9 u | `perna.canela.fina` |
| pé | 2 u de altura, 13 u com os dedos; 3 dedos 1×1 a ±14°, dedo de trás | 2 u, 11 u; 3 dedos | `perna.pe.alt`, `perna.pe.abertura_dedos` |
| cauda | leque de 3–5 planos, ~20 u, nascendo a ~5 u da base do tronco | idem, ou corrente de 2–3 elos | `cauda.planos` |
| corpo (sem rosto/crista) | ~16 sólidos + ~16 planos | idem | contagem |

Para conferir: `python -I estudos/cobblemon/scripts/medir_anatomia.py <M> <T> <A> saida.json --nossos` mede o galeto
com os mesmos nomes de osso em português (`cabeca`, `pescoco`, `corpo`, `braco_d`, `antebraco_d`, `mao_d`, `asa_d`,
`coxa_d`, `canela_d`, `pe_d`, `dedo_d_*`, `cauda`).

---

## 17. Os nossos × Cobblemon, parte por parte (diagnóstico, sem mexer em nada)

Ver as pranchas `nossos_*.png` ao lado das do Cobblemon.

| parte | o que os nossos fazem | o Cobblemon (adulto) | leitura |
|---|---|---|---|
| tronco | **3–12 caixas** (Pirococó 12, Cocórrego 9, Cocórak 8, Esporocó 5, Cocórion 3) | 2 | o maior desvio de construção: o volume está em fatias, não em 2 massas. O Cocórion (3) é o mais perto |
| largura do tronco | Cocórrego 0,50 e Cocórak 0,56 da altura | 0,30 | Cocórak é colosso (de propósito, Estudo 3T); o Cocórrego é o "caixote" do Estudo 5 |
| barriga | frente 1,9–3,75 × mais clara que o lado (Esporocó, Cocórion, Pirococó) | 1,09–1,12 | o peito claro "acende" no jogo; o lado escuro do motor aumenta a diferença |
| pescoço | Cocórak e Cocórion: pescoço + 16–20 planos de gola | 1 caixa, 0 planos | a gola de pena é identidade do galo (escolha nossa, aprovada) |
| cabeça | Cocórion 0,12 (a ficha pede); Pirococó 0,37 (capacete) | 0,20 | os outros três estão na faixa |
| ombro | Cocórion: pivô fora do tronco, braço não entra nele | pivô por dentro, entra 1–2 u | a gola cobre a junta; num braço baixado sem gola, abriria vão |
| braço na geometria | Cocórrego 45° (manga posada) | 83–87° (T) | anterior à regra do modelo aberto (22/11) |
| asa na geometria | Esporocó 24°, Pirococó 7° (posadas) | 76–85° (T) | idem; o Cocórak (101°) já segue a regra |
| asa: forma | 2–4 sólidos + 1–5 planos | 0 sólidos + 3 planos | as nossas asas são mais "bloco" |
| coxa | 2–3 cubos por coxa (Cocórrego, Esporocó, Pirococó, Cocórion) | 1 | a coxa feita de fatias |
| canela | Cocórion 0,05 (igual à ave adulta); Cocórak 0,14 (colosso) | 0,05 | ok |
| pé | 2–4 cubos; dedos sólidos (6 por pé); **abertura 28–42°** | 1 cubo; dedos 1×1 ou planos; **±14°** | os dedos dos nossos abrem o dobro ou o triplo: de cima o pé lê "estrela" |
| dedo de trás | nenhum | ≥ 50 % das aves adultas | — |
| cauda | Esporocó, Pirococó, Cocórion caem 41–66°; Cocórak sobe 41° | −1° (quase horizontal) | caudas caídas leem "pendurado"; é design de cada ficha |
| ossos | 28–49 | 59 (aves adultas), 70 (aves com braço) | faltam ossos de controle, pálpebras e mandíbula em alguns (Estudo 2 §2.5) |

**O que isto quer dizer, sem mexer em aprovado:** os aprovados seguem um estilo mais gráfico e mais "montado" que o
Cobblemon, e o dono aprovou assim. Para os **próximos**, as três diferenças de construção que o estudo aponta como
maiores são: (1) **tronco em 2 caixas** em vez de fatias; (2) **pé chato de 2 u com dedos a ±14°** (e o dedo de trás
quando a ficha tiver); (3) **asa fechada em planos ou laje fina**, nascendo no terço da frente. Cada uma pode ser
testada num A/B no esboço do próximo galeto.

---

## 18. Limites desta medição

- **Partes por nome de osso.** Ossos fora do padrão (`leg`, `thigh`, `arm`, `wing`, `tail`, `neck`, `torso`/`chest`/
  `body`, e os nomes em português) ficaram de fora. 60 modelos sem osso de tronco reconhecível não entraram.
- **Medianas de espécies diferentes não fecham entre si**: o molde (§2) encaixa a perna à mão.
- **Pose do jogo = 1º quadro do `ground_idle`.** Espécies cuja pose vem do código (o Tyranitar anda pelo código) ficam
  na pose do arquivo.
- **Aves por lista da Pokédex** (57); "aves com braço" tem só 10 — serve para tendência, não para número duro.
- **Adulto = última evolução** (ou sem evolução), pelos dados de espécie do próprio Cobblemon.
- **A barriga** foi medida só na maior caixa do tronco (frente × lado), com limiar de cor fixo; marcas escuras na
  barriga (Emboar) não contam como "mancha clara".
- **O comprimento da asa** é do pivô até o ponto mais longe; em asas com planos girados ele inclui a ponta das penas.
- **2D → 3D:** nenhuma arte nova foi baixada; a síntese (§15) usa as pranchas locais dos Estudos 2, 7 e 9 e as medidas
  deles.
