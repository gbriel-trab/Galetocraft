# Cocórvolt #006 — OFICIAL (v20), aprovado pelo dono em 05/12/2026

"Aprovado"

Feito do zero pela skill `galeto-3d`, a pedido do dono: um galeto novo para medir o entendimento e a adaptação, sem
refazer nem melhorar o antigo. A versão antiga continua em `modelos/cocorvolt/` (raiz e `revisao/`) e no histórico do
git. O trabalho de cada rodada, com as provas do crítico, está em `modelos/cocorvolt/v20/` (`revisao/`).

## Arquivos

- `cocorvolt_oficial_v20.bbmodel`: o projeto do Blockbench, com o modelo, a textura de 256 × 256 e as 6 animações.
- `saida/`: os arquivos que estão no mod.
  - `cocorvolt.geo.json`
  - `cocorvolt.animation.json`
  - `cocorvolt.png`
  - `cocorvolt_glowmask.png`: 1603 texels que brilham no escuro (294 do galeto e o resto do raio do golpe), gerados
    por `BRILHO()`.
  - `cocorvolt_pose_aprovada.animation.json`: só a pose. É nela que a pintura é projetada.
- `blockbench/`: os scripts que geram exatamente esta versão.
  - O passo a passo está no começo de `sessao_v80.js`: `sessao.js`, depois `sessao_v80.js`, depois
    `RECARREGAR(['tinta','corpo','cabeca','chapeu','asas','cauda','pernas','golpe'])`, depois
    `generate_texture_template` com densidade 16, depois `PINTAR_V80()`.
  - Há um `parte_*.js` por parte.
- `ferramentas/`
  - `anim_esboco.py`: as poses aprovadas (parado e em rinha) e a pose da pintura.
  - `animacoes.py`: as 6 animações do jogo. Rode `python -I -X utf8 animacoes.py`; a saída vai para `saida/`.
- `traducao.md`: a folha de tradução, com cada traço da ficha, a decisão tomada e cada rodada.
- `vistas/`
  - a prancha dos ombros e da cauda, ficha × antes × agora;
  - o GIF das 4 animações e o GIF do golpe (`ataque_cocorvolt.gif`);
  - as fotos "do jogo" tiradas no Blockbench. Ainda não foi testado no Minecraft.
- Ficha: `modelos/referencias/006_cocorvolt_ficha_galetario.png`.

## Resumo

- **Tamanho:** 52,9 u até o alto do chapéu, desenhado para 2,6 blocos (densidade 1,25: 1 bloco = 20 u). No jogo, a
  escala de desenho é 16/20, ou 41,6 px / 52 u. Na briga, a primária mais alta da asa erguida chega a y ~54.
- **Peças:** 99 cubos no galeto, 41 sólidos e 58 planos, mais os 6 planos do raio do golpe (105 no arquivo). São 32
  ossos no galeto e 35 cores; o raio usa só a rampa vluz, que já existia.
- **Régua** (`medir_estilo.py --blocos 2,6`): 15 PASSA, 1 ATENÇÃO (o tronco, com o motivo na folha), 0 REPROVA. O
  salto de luz é 21,7.
- **Crítico:** PODE MOSTRAR, geral 8 (régua nova: o 10 é o próprio Cobblemon).
  - manto e asas abertas: 8,5;
  - rosto, ombros, talismãs, nuca e pernas, cauda, pintura e encaixe: 8;
  - asa fechada de perfil: 7,5. É uma tira de ~6 u contra a folha de ~13 u da ficha; o contorno dela ficou travado
    pelo dono.
- **Animações** (`ferramentas/animacoes.py`, sobre as poses aprovadas):
  - `idle` (4 s): respira, olha em volta, pisca 2 vezes, dá um estalo do bico; a asa fechada abre 3° e volta; a cauda
    e os talismãs balançam.
  - `walk` (1 s): passo de ave com gingado. A perna de apoio fica no chão, porque o corpo desce o que ela subiria.
  - `briga` (2 s, em laço na Rinha): a pose EM RINHA da ficha. A asa direita fica erguida por cima do chapéu e a
    esquerda esticada, as duas batendo em corrente. A cauda fica aberta em leque, de frente.
  - `dor` (1,25 s): toca por cima da briga. Tem um tranco para trás, os olhos fecham, o bico abre e os talismãs são
    jogados.
  - `ataque` (1,25 s) e `ataque_investida` (1,7 s, com 0,45 s de avanço antes), pedido do dono em 05/12: "Quero o
    efeito de eletricidade saindo do golpe dele". Na pose da briga, o galo encolhe e carrega (0,25 s); o raio da
    ficha acende em arco da asa erguida, por cima do chapéu, até a ponta da asa esticada, onde abre em pontas
    (0,30–0,62 s); depois a descarga sai da ponta da asa e desce no adversário à frente (0,55–0,85 s; o golpe cai em
    0,55 s no ataque e em 1,0 s na investida, os tempos do `GaloEntity`). Cada raio tem 2 desenhos que se alternam a
    cada 0,05 s (o raio vivo). Tudo no osso `golpe` (`parte_golpe.js`), com escala 0 nas outras animações.
  - **Testado no Minecraft em 05/12** (pedido do dono, teste da galeria com a espécie registrada só durante o
    teste; prints em `v20/revisao/jogo_golpe/`, GIF em `vistas/ataque_no_jogo.gif`). O jogo mostrou 2 defeitos,
    corrigidos:
    - o pisca-pisca com `sen` zerava bem no tique: quadro desenhado no começo do tique não mostrava raio. Agora é
      `cos` (no tique vale ±1);
    - no fim do golpe a asa fazia um V por cima do chapéu e o raio voltava apagado. A causa era o GeckoLib 5: com
      transição maior que 0, ele leva os ossos da ação de volta à pose de modelagem por cima do movimento. O
      controlador `acao` do `GaloEntity` passou a ter transição 0 (vale para todas as espécies). E a asa aberta
      escondida do parado já fica na pose da briga, então a troca parado ↔ briga só muda a escala.
  - `CHECAR()`: nada se cruza nas 6 animações (nem na dor sobre a briga), e os pés ficam no chão.
  - O golpe novo não mexeu no galeto: as 304 faces antigas saíram iguais pixel a pixel, e a geometria também.
    A textura só ganhou as faces do raio (a UV foi reorganizada).
- **Partes:**
  - chapéu de palha em cone (2 planos) com o raio em anel e a beira azul;
  - rosto com a máscara roxa, o olho elétrico branco com halo ciano, o bico de gancho e a barbela;
  - nuca em pétalas;
  - manto marinho com o debrum de ouro, o tabardo com o ⚡ e o medalhão;
  - ombros caindo do pescoço à asa, com a cava de ouro;
  - asa fechada em 3 andares e a asa aberta (só na briga);
  - talismãs ϟ pendurados na aba;
  - cauda em leque de 4 planos com os 2 raios âmbar iguais;
  - pernas de ouro com garras em plano.

## No jogo (commit de 05/12/2026)

O dono aprovou o golpe e pediu o commit ("Está aprovado, faça o commit"). Com ele, a espécie entrou no jogo:

1. `COCORVOLT` registrado em `ModEntidades`, com a caixa 1,41 × 2,6.
2. O golpe toca no mundo ao atacar e na investida da Rinha (`GaloEntity.ESPECIES_COM_ATAQUE`).
3. Em `GaletocraftClient`, a escala `41.6f / 52f` e a folga 1.4, porque a asa esticada e o raio vão a ~2 blocos do
   centro.
4. Habitat em `galetocraft_dados/habitats.json`: picos recortados (`jagged_peaks`), onde caem os raios, e o prado alto
   aos pés deles (`meadow`), a céu aberto, com a mesma raridade dos outros míticos.
5. No Minecraft só a galeria foi testada (de dia, o golpe e à noite). O surgimento natural e a Rinha ainda não foram
   vistos no jogo.

Parte aprovada fica travada: não mexer sem pedido do dono.
