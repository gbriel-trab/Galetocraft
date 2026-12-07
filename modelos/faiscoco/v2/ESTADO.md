# faiscoco v2 — estado (ler só isto para continuar num chat novo)

- DO ZERO (07/12), depois do v1 cancelado ("caminho estranho": crista-boné, cauda comprida e horizontal).
- Molde de ferramenta: cocorvolt (partes apagadas e escritas do zero). Altura 36,6 u no idle, 1,55 bloco no jogo
  (texel 1,47; densidade 1,5 — galeto detalhado: capa, grega, lanterna). Raridade: raro.
- Ficha: modelos/referencias/015_faiscoco_ficha_galetario.png (recortes em galeto.json). Dono 07/12: "Faça com calma, sem pressa".

## Histórico curto
- e1–e27: críticos 1–9 entre 4,5 e 6 (a crista lia coroa/tiara/cocar/chapéu/turbante/fez/boné em toda estrutura:
  planos soltos, sólidos, cúpula + tulipa, cebola do Infernape, base 8 × 3 × 13 + massa). Recortes c6–c10.
- Crítico 10 (e27) = 4,0: "fez/coroa de 6 pontas; boné de lado; cabide atrás". Causa achada na e28: o desenho da
  frente era pintado 3 vezes (base z −10, massa z −9, leque z −4) e de frente a perspectiva desencontrava as cópias
  (6 pontas); a base larga de fundo chato era a aba. Capa/lanterna 7, tronco/pernas 7 (travados).
- e28–e29 (salvos/e28, e29): crista sem caixa (leque na testa + perfil em x 0), costeletas, rosto sem óculos, arco ∩
  da cauda. Crítico 11 (e28) = 5,0; e29 com os 5 itens dele (núcleo 5 × 6 × 6, perfil pela tabela do crítico).
- Crítico 12 (e29) = 5,5 (sobe de 5) — "coroa de frente, boné de perfil, cesta de costas; o arco da cauda é alça
  fina; bico toco" (recortes c12_cabeca, c12_costas_34, c12_mapas_crista = ficha AMOSTRADA a 1 u). Achado dele: a
  tabela de perfil do crítico 11 estava INVERTIDA em relação à ficha; os desenhos da crista nunca tinham sido
  amostrados. Manter: rosto, costeletas, ∩ da cauda. Estrutura que chega a 8: leque + perfil + 2 lâminas, sem sólido.
- e30 (salvos/e30; antes salvos/e30pre), os 5 itens, como pedidos: (1) perfil x 0 de (26; −12), 12 × 20, faixas e
  amarelo da ficha amostrada (língua de cima amarela, a de baixo grossa e baixa sobre a nuca); (2) leque 14 (x −7..+7)
  tombado 35°, mapa de 11 linhas em y do mundo (d = contorno #a01f28); (3) sem núcleo: 2 lâminas 5 × 12 em x ±1
  (y 27–32, z −5..+7) com guinada de 30° — ponta de trás medida em |x| 7, z 5,0; (4) arco: faixa 5 · 4 · 3 · 2,5 · 1,5
  u (|x| 0–2 → 10), topo 18 · 17,5 · 16,5 · 15 · 13, ponta em |x| 11; (5) bico 2 × 1 × 3 (z −13..−10), gancho em
  z −13, maxila 2 × 1 × 2. Régua e30: 13 PASSA · 3 ATENÇÃO (texel 1,56; asa ÷ idle — a ficha não tem asa aberta;
  tons por face 4,0 — planos da crista em 2–3 tons) · 0 REPROVA, 52 peças, 38,6 u. Escala: Temp/estudo14/
  escala_faiscoco_e30.png. Minha leitura: de frente lê chama (melhor); de perfil o leque a 35° aparece como risco
  diagonal sobre o perfil; de costas as 2 lâminas + o leque dão 5 pontas.

## APROVADO pelo dono (07/12): "Os outros dois estão aprovados" — OFICIAL
- A e30 (sem nota do crítico; último 5,5) virou modelos/faiscoco/oficial. Animações idle/walk/briga/dor em
  ferramentas/animacoes.py (CHECAR ok, pés no chão no walk). No mod (integrar_galeto, compilado): raro, 1,55 bl,
  windswept_savanna + savanna_plateau, imune a fogo, ovo vermelho/ouro. SEM commit, jogo NÃO aberto. Sem golpe.
