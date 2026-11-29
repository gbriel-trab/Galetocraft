# Estudo 13 — Elmo e armadura: como o Cobblemon faz e como adaptar a do Pirococó (27/11/2026)

Pedido do dono, depois de cancelar a cabeça do Pirococó v90: "faça um estudo apenas sobre o elmo e armadura dele, em cada
mínimo detalhe, e procure formas de adaptar bem eles sem ficar ridículo". Depois: "faça as peças da armadura
separadamente, como uma parte do corpo, e apenas encaixe ao conjunto no final".

Material: 14 modelos do Cobblemon 1.6.1 com elmo ou armadura (Armarouge, Ceruledge, Escavalier, Samurott e Samurott de
Hisui, Empoleon, Corviknight, Skarmory, Iron Leaves, Gallade, Kleavor, Braviary, Blaziken, Golurk), renderizados inteiros e
SÓ as peças de elmo/armadura (frente, lado, 3/4, costas, de cima), com a lista de cada cubo (tamanho, giro, plano,
inflate). Os assets têm licença CC não comercial: renders e scripts ficaram fora do repositório (scratchpad).

## 1. Como o Cobblemon constrói armadura

| técnica | onde | número |
|---|---|---|
| chapa FINA (1 u) para placa de armadura | Samurott (placas da perna 1 × 4 × 5), Armarouge (ombro 4 × 3 × 1 e 1 × 3 × 7) | inflate 0,01–0,04 para não piscar com o corpo |
| ombreira = casca oca de chapas/planos em volta do braço | Armarouge (5 planos 10 × 10 × 12), Ceruledge (cubo 4 × 4 × 4 + 2 planos a ±45°), Escavalier (3 × 10 × 9 + 2 × 5 × 11) | a peça fica OCA embaixo: o braço/asa ocupa o vão |
| peitoral em V = caixa girada 45° em y (quina para a frente) | Armarouge (4 × 5 × 4 a 45°), Empoleon (7 × 4 × 7 a 45°) | o V vem do giro, não da pintura |
| peitoral em telhado = 2 lajes giradas ±45° em z | Corviknight (17 × 3 × 23) | |
| saia/quadril em V = planos girados ±20–25° em y | Armarouge, Ceruledge | |
| elmo = 1 bloco da cabeça + 1–3 peças (aba, crista, pontas) | Samurott (frente 7 × 4 × 5 + traseira em 3 degraus), Escavalier (8 × 4 × 11 + 6 × 3 × 6 a 45°), Armarouge/Ceruledge (8 × 6 × 6 por cima da cabeça 7 × 8 × 8) | o elmo é MAIOR que a cabeça e encaixa por cima |
| chifre, crista, lâmina, ponta = PLANO recortado | Empoleon (coroa: planos 8 × 1 a ±45°), Iron Leaves (lâmina 24 × 3), Ceruledge (chamas) | contorno nítido; peça nunca fica fina por bloco |
| detalhe (moldura, gema, desenho) = PINTURA | todos | quase nenhum detalhe de armadura é bloco |

Regras que saem disso:
1. A peça de armadura é LIDA PELO CONTORNO (o V, o crescente, o arco). A forma vem do giro e do recorte; o desenho
   (prata, roxo, ouro) é pintura.
2. Placa é fina (1 u). Bloco grosso pintado de metal lê tijolo/caixa.
3. Ombreira fica APOIADA no braço/asa e é oca embaixo. Solta no ar, qualquer ombreira lê caixa.
4. O elmo do Cobblemon é um bloco por cima da cabeça, com poucas peças. Os detalhes do capacete (gema, viseira, moldura)
   são pintados nele.

## 2. A armadura do Pirococó na ficha (medida linha a linha)

`modelos/pirococo/v91/ferramentas/medir_armadura.py` classifica prata, roxo da armadura (azul > vermelho; o cabelo ameixa
é o contrário) e ouro a cada 0,5 u nas 3 vistas.

- **Gola (peitoral):** 2 FOLHAS de prata com uma AMÊNDOA roxa dentro. Nascem embaixo dos ombros (|x| 7,2, y 40,9), descem
  abraçando o peito, encontram-se no meio em y 36,2 e acabam em ponta em (0, 31,7). Cada folha tem ~3 u de largura e a
  amêndoa ~1,7. Entre as folhas, o decote creme; no encontro, uma lâmina pequena para cima. De perfil a frente fica em
  z −8,5 (y 33–36) e recua para z −5 em y 39,5: é o peito de pombo.
- **Ombreiras:** a mesma folha. Roxo em cima (|x| 6,5–10, y 42,3) e borda de prata em CRESCENTE até a ponta para fora e
  para trás (|x| 13,4, y 36,3 de frente; z 6, y 35,3 de perfil). É a tampa do ombro, apoiada na capa de asas.
- **Arco das costas:** meia-cúpula roxa com borda de prata (|x| ≤ 7, y 35,3–42,7); a metade esquerda do bicho mais clara;
  3 discos de ouro (x −4,3, 0, 4,3, raio 1,6) com espinho para baixo, de onde pendem os cordões da cauda.
- **Reduzida a 1 px/u** (`ferramentas/alvo_armadura.py`), a armadura da ficha vira uma mancha: a 1 px/u o desenho tem de
  ser PIXEL A PIXEL (como as lâminas do Cocórion), não o polígono medido aplicado direto.

## 3. A adaptação (v91, 12 peças: gola 4, ombreiras 4, costas 4)

| peça | construção | o que foi testado e descartado |
|---|---|---|
| gola | cada folha = 2 chapas de 1 u: a de baixo em pé (y ≤ 38,6) virada 18° para fora (as duas formam o V, como o Corviknight) e a de cima articulada na dobra, deitada 40° para trás até o ombro; desenho pixel a pixel (prata clara por dentro, 2 px de roxo, beira de fora escura, quilha e ponta de 2 px) | polígono medido direto (listras tortas, ponta-palito); quilha toda clara (lia gravata); v80: barras retas grossas (liam cinto de munição) |
| ombreira | tampa sólida 7 × 3 × 10 caída 16° para fora + degrau roxo por cima; o crescente de prata é PINTADO pixel a pixel nos lados (fino na frente de dentro, grosso para fora e para trás) | bloco alto + aba (tijolo); chapa de 1 u na diagonal (escadinha); planos dobrados (escada a 1 px/u, cerca solta); ponta em peça (alça de gaveta, garfinho) |
| arco das costas | 1 chapa recortada em meia-cúpula (deitada 8° para a frente) + 3 discos de 3 × 3 com os cantos escuros e o espinho de 1 px | disco de raio 1,6 e disco 4 × 4 com espinho de 2 px (os dois liam cruz, e encostados viravam faixa de ouro) |

Encaixe no tronco (o único ajuste nele): sem o bojo, porque o peito de pombo agora É a gola, e com o decote creme
pintado entre as folhas.

Limites e próximos passos:
- A ombreira só vai ser julgada com a asa de verdade por baixo. Na prancha a asa é um bloco liso provisório.
- O crescente da ombreira a 1 px/u é pintura numa face de 3 px de altura: a curva sai em degraus.
- O elmo (a mesma regra) fica para quando o dono pedir a cabeça de novo: bloco por cima da cabeça, gema e lâminas como no
  rosto r3/r4, chifres e crista em planos desenhados pixel a pixel.
