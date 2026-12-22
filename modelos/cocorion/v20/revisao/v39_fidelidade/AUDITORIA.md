# Auditoria de fidelidade à ficha e v39 (23/11)

Pedido do dono: "Continue com o revisor, veja como aproximar mais em questão de fidelidade a imagem original, vejo que
muitos traços do original acabaram se perdendo, quero que o revisor torne-se especialista nessa adaptação de uma
imagem 2d em um modelo cobblemon".

## O revisor virou especialista

O `REVISOR.md` ganhou o **§10: adaptação 2D → Cobblemon**.

- **O que ele junta:** como o Cobblemon traduz a arte, segundo os Estudos 2 §4, 7 §5, 8 §5 e 9 §4. Massas de cor,
  silhueta das peças de identidade e marcas ficam fiéis. Volume, penas internas e olhos são simplificados. Contorno,
  brilho, sombra e pose são descartados.
- **A auditoria traço a traço:**
  1. inventário da ficha com peso A/B/C;
  2. tradução de cada traço;
  3. estado no modelo: FIEL / SIMPLIFICADO CERTO / DEFORMADO / PERDIDO;
  4. proporções em 12 faixas;
  5. lista de recuperação;
  6. placar.
- **Ferramenta nova:** a prancha de proporção. Ficha e modelo ficam na mesma altura, em frente, perfil e costas,
  renderizados sem perspectiva, com a largura medida em cada faixa.

## O que a auditoria achou na v38b

Placar: **4 de 11 traços A** fiéis, **6 de 8 traços B**. Conferido por mim contra a ficha ampliada:

- **Tronco:** na ficha é verde, com o branco só numa faixa estreita no meio e a rede vermelha de cicatrizes. No
  modelo o branco cobria quase toda a frente (±4,6 de 12).
- **Gola:** na ficha é um colarinho branco alto, com pontas para os lados sobre os ombros e uma capa branca em V de
  ombro a ombro nas costas. No modelo as pontas estavam deitadas, e de frente sumiam (faixa 4: 0,18 contra 0,44).
- **Braços:** na ficha, dobrados com as garras na altura do quadril. No modelo estavam esticados junto do corpo.
- **Lâminas:** na ficha são 3 penas em foice que terminam no joelho. O modelo tinha 2, retas, até o chão (faixa 12:
  0,78 contra 0,56).
- **Saia:** na ficha há penas verdes pontudas debaixo da faixa vermelha. No modelo, nada.
- **Máscara:** na ficha é um V vermelho na cara, da testa ao bico. No modelo o vermelho só existia na coroa em peças,
  acima da cabeça.
- **Cicatriz do rosto:** sumiu na v37, coberta pelas penas da têmpora.
- **Cauda:** caía baixa demais.

**Descartados**, porque o revisor errou: a canela já é mais grossa que a da ficha, e a cauda já é um leque de 5.

## O que a v39 fez

Arquivo `parte_v39.js`, mais a pose do idle. São 131 peças (+2) e 49 ossos.

- **Tronco:** faixa branca de ~1/3 da largura, terminando em ponta, com rede vermelha de losangos (período 4 px).
  Flancos verdes. Só pintura.
- **Rosto:** V vermelho pintado na frente da cara, da testa até acima do bico. A coroa em peças continua. Cicatriz
  de 2 px na pena da têmpora, de um lado só.
- **Gola:**
  - as 4 pontas dos ombros viraram planos de frente, abrindo para os lados;
  - as lapelas ficaram curtas e abertas;
  - o V das costas foi alargado, com as laterais a ±56°, até os ombros.
- **Lâminas:** 3 penas em foice no mesmo plano (20, 16,5 e 12,5 u), terminando no joelho.
- **Saia verde:** 2 penas pontudas penduradas da faixa vermelha (+2 peças).
- **Cauda:** o leque sai mais alto, com a queda passando de 58/50/62° para 46/40/50°.
- **Auréola:** a pena do meio passou de 7,3 para 4,6.
- **Idle:** braços abertos ~30° do corpo, cotovelo dobrado 40°, mão girada 42° para baixo e osso das lâminas a ±45°.
  A pose do turnaround da ficha vem pela animação; a geometria segue aberta em T. Walk e briga não mudaram.

## Medidas

Erro médio da largura da silhueta nas 12 faixas, ficha × modelo (fração da altura):

| vista | v38b | v39 |
|---|---|---|
| frente | 0,159 | **0,125** |
| costas | 0,202 | **0,137** |
| perfil | 0,147 | 0,158 |

As 8 regras de leitura continuam com 1 fora (simetria 0,92).

## O que ainda falta (próxima rodada, se o dono quiser)

- **Cabeça e crista:** ocupam 0,38 da altura contra 0,31 na ficha. As 2 plumas da juba sobem; na ficha a crista é
  espetada e faz uma onda para o lado. Fica dentro da decisão "cabeça Braviary".
- **Gola:** na ficha o colarinho é alto e emoldura a cabeça; no modelo as pontas ficam só na altura do ombro.
- **Perfil:**
  - o peito da ficha é estufado;
  - a perna da ficha é dobrada (digitígrada);
  - o modelo segue fino e de pernas retas.
- **Costas:** a capa da ficha é um triângulo branco cheio; o modelo tem 3 penas em V.
- **Pés e coxas:** os pés da ficha são grandes e amarelos, com garra preta só na ponta; de frente o modelo mostra só
  a ponta escura. As coxas da ficha são brancas e fofas, mais largas.

Pranchas: `proporcao_ficha_x_v39.png`, `prancha_ab_v39.png` (ficha | v38b | v39) e `de_longe_v37_v39.png`. Projeto:
`cocorion_v39_fidelidade.bbmodel`. A `saida/` está com a v39 (e a animação idle nova; a da v38b está em
`historico/cocorion_v38b.animation.json`). A v37 segue oficial no mod. Não foi testada no Minecraft.
