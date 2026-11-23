# Cocórak #004 — OFICIAL (v80), aprovado pelo dono em 23/11

"Está completamente perfeito, aprovado e pode fazer o commit. Esse é o melhor modelo que temos no jogo até agora."

Feito do zero no estilo Cobblemon, depois de o dono pedir para refazer o v50: "nenhuma versão chegou perto de me
agradar". O v50 está guardado em `modelos/cocorak/v20/salvos/oficial_v50/`.

## Arquivos

- `cocorak_oficial_v80.bbmodel` — projeto do Blockbench (modelo, textura 256 × 256, animações).
- `saida/` — o que está no mod: `cocorak.geo.json`, `cocorak.animation.json`, `cocorak.png` e `cocorak_glowmask.png`
  (vazio: o Cocórak não tem partes que brilham).
- `blockbench/` — os scripts que geram exatamente esta versão. O passo a passo está no começo de `sessao_v80.js`.
  - `sessao.js` + `sessao_v80.js`: ajudantes da sessão.
  - `lib.js`: construção e pintura.
  - `parte_tinta.js`: pintura por projeção da ficha, volume em ovo e penas pintadas.
  - `mapas_ficha.js`: a ficha reduzida a 1 px/u, gerada por `modelos/cocorak/v80/ferramentas/mapas_ficha.py`.
  - `parte_*.js`: uma parte por arquivo — corpo, juba, cabeça, asas, pernas e cauda.
- `vistas/` — no jogo:
  - `jogo_dia.png`: lado, frente e outro lado;
  - `jogo_noite.png`;
  - `jogo_cabeca.png`;
  - `ficha_x_jogo_frente.png`;
  - `volume_pintado_no_jogo.png`;
  - `briga_asas_abertas.png`.
- Ficha: `modelos/referencias/004_cocorak_ficha_galetario_v2.png`.
- Trabalho e pranchas de cada rodada em `modelos/cocorak/v80/`. Versões guardadas no caminho:
  `v80/salvo_2311_nota7/` e `v80/salvo_2311_nota8/`.

## Resumo

- **Tamanho:** 71 peças. No jogo fica com cerca de 3,7 blocos (escala de desenho 56/64 no `GaletocraftClient`).
- **Animações:**
  - `idle` (4 s) e `walk` (1 s);
  - `briga` (2 s, laço na Rinha): asas abertas, leque de primárias e bico gritando;
  - `dor` (1,25 s): o servidor dispara quando ele apanha.
- **Corpo:** pilha de blocos que afinam para cima, como o Snorlax — base, barriga em seção de cruz, bojo, peito, gola e
  cabeça.
- **Pintura:** a ficha projetada em coordenadas do mundo, atravessando os blocos sem emenda, mais o volume de um ovo
  iluminado de cima e da frente. As divisórias entre blocos ficam sutis.
- **Cabeça:** compacta, em 3 degraus.
  - Sobrancelha brava em peça.
  - Marca roxa descendo pela bochecha.
  - Bico em gancho.
  - Barbela em 2 gotas.
  - Penas da bochecha presas na cabeça, penteadas para trás.
- **Juba e nuca:** a juba é creme; a nuca é uma capa de penas em 2 degraus.
- **Asas:** finas e coladas no corpo, estreitas no ombro e cheias embaixo, com penas grandes na beira de fora. Abertas
  (na briga) mostram o leque de primárias, que fica recolhido quando estão fechadas.
- **Cauda:** pluma de blocos e planos recortados pela ficha. Sai do traseiro, ligada por um bloco que continua a
  sombra do corpo.
- **Pés:** levemente virados para fora.

Parte aprovada fica travada: não mexer sem pedido do dono.
