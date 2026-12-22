# Salambrasa #012 v20 — tradução (fidelidade §3)

Ficha: 9,9 px/u; tabela 1,10 bloco (altura), 1,00 (largura), 1,80 (comprimento). Modelo: 26,0 u, 1,1 bloco, 1,48 texel
por pixel do jogo. Quadrúpede: o 1º galeto sem molde de 4 patas.

| traço da ficha | peso | tradução | tamanho ficha → modelo |
|---|---|---|---|
| corpo de salamandra comprido e baixo, vinho, barriga vermelha | A | 2 blocos (peito 8×5×7, quadril 9×5×8), y 2–7,5; a barriga vermelha embaixo e nas 1,5 fileiras de baixo dos lados; o peito da frente vermelho | y 3–8,5, z −7…+6 → y 2–7,5, z −8…+7 |
| PELE INCANDESCENTE: manchas laranja acesas | A | manchas OVAIS 5 × 3 (miolo amarelo, borda laranja, glowmask): 2 no flanco, 3 no dorso, 1 na raiz da cauda; faixa vermelha no meio do dorso | — |
| pescoço que sobe da frente, a frente vermelha | A | 2 blocos (5×5×4 e 4×4×4), a frente vermelha até a barbela | y 7–15 |
| GOLA DE BRASA (chamas laranja dos 2 lados do pescoço) | A | 2 planos por lado: o de frente 8×7 com 3 línguas (para cima-fora, para fora, para baixo-fora) e o de lado 7×6 com 2 línguas para trás; 2 px de base, degradê limpo vermelho-laranja → amarelo, com brilho | ±6,5 em y 10–16 → ±8,5 em y 9–16 |
| CRISTA carmim em vírgula/gancho | A | capuz rente 3×1×6 + 2 lâminas cruzadas: a de perfil 10×6 (a ponta cai em gancho na frente) e a de frente 8×6 (o gancho cai para a esquerda do bicho), na cor da barbela | y 19–24,5 → y 19–26 |
| olho amarelo bravo | A | 2×2 nas quinas da frente (3 amarelos, a pupila embaixo-dentro), a sobrancelha escura por cima descendo em V para o meio; de lado 2×2 com a pupila na frente | — |
| bico amarelo grande em gancho | A | 2×2×3 girado 30° com a ponta para baixo, o alto claro e a fileira de baixo da frente escura + maxila 2×1×1 (abre no grito) | — |
| barbela vermelha em 2 lóbulos | A | 2 sólidos 2×3×2 com 1 u de vão no meio, a fenda escura, o texel de baixo de fora mais escuro | ±2,5 em y 10,5–13,5 |
| CAUDA FLEXÍVEL em S | A | 3 ossos em corrente: raiz 5×4×8 rente para trás (desce 10°), curva 4×8×4 abrindo 20° para trás, coluna 3×9×3 voltando 5°, ponta 3×3×5 em gancho para a frente; faixa vermelha por fora, barriga por dentro | corre até z ~19, sobe até y ~18 |
| chama na ponta da cauda (34) | B | 1 plano de perfil 7×7 com 2 línguas para a frente e para cima, por cima das costas | — |
| 4 patas de lagarto abertas, garras douradas | A | braço 4×3×3 na horizontal, antebraço 2×4×2 aberto 25° e em Z (frente 20° para a frente, trás 15° para trás), pé 7×1×4 vermelho virado 20° com 4 garras douradas + plano no chão em 4 pontas | pé até \|x\| ~11,7 |

Forma dominante pintada: o corpo vinho escuro × a barriga vermelha × as manchas e a gola acesas.

Movimento: idle (respira, cauda em onda, crista/barbela, pisca, chia); walk (trote em diagonal, corpo ondula, cauda
contrapeso); briga (pescoço esticado, cabeça erguida, bico aberto, cauda erguida com a chama tremendo, bote); dor.
