# v41 — o que faltava de fidelidade, sobretudo de perfil (23/11)

Pedido do dono: "Continue com tudo que falta". O arquivo `parte_v41.js` roda depois da `v40` e mexe também no idle.
São 129 peças e 49 ossos.

- **Peito estufado:** o peito avança 1,5 u e o peito de baixo 0,9 u; as lapelas vão junto (z −5,58).
- **Perna dobrada (digitígrada), no idle:**
  - a coxa vai +16° para a frente e a canela −30°;
  - o pé compensa, para ficar plano;
  - a raiz desce 0,75 u.

  Pés no chão em todo o laço (ponto mais baixo −0,01). Walk e briga não mudaram.
- **Pé maior:** os dedos da frente passaram de 5,6 × 1,5 para 7 × 2; o de trás, de 3 para 4.
- **Fita vermelha longa:** 2 fitas largas e limpas, com cauda de andorinha na ponta. Caem em diagonal do nó até o
  tornozelo, giradas 35°, então aparecem de frente e de perfil. Antes eram pixels quebrados.
- **Coxas fofas:** as penas brancas da beira da coxa (fora, frente de fora, trás) cresceram de 3,8 para 5,2 e ganharam
  dentes.

## Medidas

Erro médio da largura nas 12 faixas, ficha × modelo:

| vista | v38b | v39 | v40 | v41 |
|---|---|---|---|---|
| frente e costas | 0,159 | 0,125 | 0,088 | **0,080** |
| perfil | 0,147 | 0,158 | 0,154 | **0,147** |

As 8 regras de leitura deram **todas dentro** pela primeira vez: a fita e a pose tiraram a simetria de "estátua".

## O que ainda difere de perfil

A ficha tem mais volume de perfil:
- peito e braço, nas faixas 6–7: 0,22/0,24 contra 0,42/0,50;
- pés com garras e lâminas por trás, nas faixas 11–12: 0,21/0,26 contra 0,42/0,51.

Parte disso é a pose da ficha (braço e lâminas para trás). Parte é o tronco em caixa, que o Cobblemon também usa.

Pranchas:
- `proporcao_ficha_x_v41.png`;
- `prancha_evolucao_v41.png`;
- `de_longe_v37_v41.png`.

Projeto: `cocorion_v41_fidelidade3.bbmodel`. A animação da v40 está em `historico/cocorion_v40.animation.json`. Não
foi testada no Minecraft.
