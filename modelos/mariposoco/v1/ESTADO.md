# mariposoco v1 — estado (ler só isto para continuar num chat novo)

- DO ZERO (07/12). Molde de ferramenta: cocorvolt (partes apagadas e escritas do zero).
- Altura 38 u até a ponta das antenas = 1,6 bloco (densidade 1,48; PROVISÓRIO: sem entrada em dimensoes.py — avisar
  o dono no fim). Raridade: raro. Fogo + Planta: miolo do ocelo na glowmask (vluz).
- Ficha: modelos/referencias/018_mariposoco_ficha_galetario.png · recortes em galeto.json · grade 6,8 px/u. Dono
  07/12: "Faça com calma, sem pressa" (nota mínima 8).

## Partes (blockbench/parte_*.js)
- tinta, corpo (tronco ameixa + juba creme), cabeca (máscara, olho 2 × 1, bico, barbela, crista), antenas (plumas
  a 45°), asas (FECHADA = capa: lado em amêndoa rolado 30° com ocelo, sino de costas 35°, penas laranja; ABERTA =
  EM RINHA: asa 22 × 19 + leque de 4 penas), pernas (osso "cauda" vazio: a ficha não tem cauda).

## Rodadas
- e1–e9 esboço → crítico 1 (e9) = 5 ("ovelha de babador com saia; de lado pinha"). e10–e11: tronco pintado pela
  ficha projetada, capa em gota com ocelo, juba caixa + escudo + rufos. e12 (medida em ORTOGRÁFICA): cabeça 3,5 u para
  a frente, barbela 5 × 4 na garganta, máscara em 2 lóbulos, crista de 3 línguas + núcleo, capa da nuca a 52,5°.
- Crítico 2 (e12) = 5 — "de 3/4 e no jogo cubo de creme em cima de poncho roxo, saia de palha, coroa de palitos"
  (recortes c2_*). Itens: (1) debrum de 5 px em escamas; (2) penas em línguas de 4–5 u; (3) juba 13 × 7 × 5 com mechas
  + capa da nuca 7,5 por lado, V até y 21,5, até z ≤ 5; (4) barbela 5 × 4 × 2 em coração; (5) crista com contorno só
  de fora/em cima, línguas 10° para trás, perfil em rampa clara.
- e13 (salvos/e13; antes salvos/e13pre): os 5 itens. Debrum = pintura V.debrum5 (faixa de 5 px, escamas de 5 ou 4 com
  ponta redonda e contorno creme escuro; vão laranja nas caixas, vazio na gota) na frente/costas do tronco (y 8–13),
  na frente/costas da caixa da asa e na gota (5 px acima da beira de baixo + 3 px pela beira de trás até y 16,5);
  raiz laranja em y 7–8. Penas: pintor chama() — línguas de 5 u, ponta de 1 px, contorno #d0621a, folha 2 × 4 numa
  sim outra não; frente 2 (|x| 4–14, z −6,8, até y 3 e 1,5), lado 3 em z −1..14 (pontas y 5 · 3 · 1,5, SEM o
  rolamento de 10°, que de frente virava fios), costas 2 (z 9,8); as 3 escondem o alto atrás do debrum. Barbela,
  crista e juba como pedidos (mechas = faixas em diagonal no lado). Desvios, com motivo: (a) capa da nuca a 55° e não
  45° — a 45° acabava em z 5 atrás do tronco e de costas lia ALMOFADA pousada na MESA; a 55° (z 6,6 em y 22, ponta em
  y 21,3, z 7,7) cai por cima do degrau novo; (b) degrau de ombro 14 × 2 × 13 (y 20–22, z −7..6, peça nova de
  silhueta): ombros ameixa ±9 em y 20 → ±7 em y 22 como na ficha; (c) alto da faixa reto (a onda de 1 px lia ameias).
  Régua e13: 16 PASSA · 0 ATENÇÃO · 0 REPROVA, 46 peças, 39,2 u, 1,65 bl. Prova de dobra: e13_dobra (aberto →
  parado → rinha). Escala: Temp/estudo14/escala_mariposoco_e13.png. Minha leitura: de costas ainda topo reto com a
  juba em cima (melhor que a mesa); de perfil a capa da nuca e o escudo continuam linhas finas (plano de quina).

## APROVADO pelo dono (07/12): "Os outros dois estão aprovados" — OFICIAL
- A e13 (sem nota do crítico; último 5) virou modelos/mariposoco/oficial. Animações idle/walk/briga/dor em
  ferramentas/animacoes.py (CHECAR ok, pés no chão no walk). No mod (integrar_galeto, compilado): raro, 1,65 bl
  (PROVISÓRIO), old_growth_birch_forest + cherry_grove, imune a fogo, ovo ameixa/laranja. SEM commit, jogo NÃO aberto.
