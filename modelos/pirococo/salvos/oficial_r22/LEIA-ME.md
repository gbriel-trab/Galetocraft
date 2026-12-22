# Pirococó #001 — versão OFICIAL (r22)

**Aprovada pelo dono em 20/11/2026**, depois de ver o modelo dentro do Minecraft:

> "Está completamente aprovado, resultado ficou excelente! Qualquer outra versão do Pirococó pode ser excluída!"

Refeito do zero nesse mesmo dia pela ficha Galetário v3 (`ficha_001_pirococo_galetario_v3.png`), no padrão do
Cocórrego v25 (`PADRAO_COCORREGO_V25.md`). Todas as versões anteriores (r57, v4–v9, voxel, blockout, as rodadas da
v10) foram apagadas a pedido do dono. **Não mudar forma nem pintura sem pedido do dono.**

## Números

| Item | Valor |
|---|---|
| Altura do modelo | 52,2 unidades (até o topo da crista) |
| Tamanho no jogo | 2 blocos (escala do desenho 32/52,2 em `galetocraft/.../client/PirococoRenderer.java`) |
| Densidade | 1,63 pixel de textura por pixel do Minecraft |
| Cubos | 77, dos quais 18 planos recortados |
| Ossos | 29 |
| Textura | 128 × 128, 1 pixel por unidade, 41 cores (rampas de 5 tons em `blockbench/lib.js`) |
| Brilho | só o miolo das gotas da cauda (texels da rampa `chama`, no `pirococo_glowmask.png`) |
| Animações | `animation.pirococo.idle` (4 s) e `animation.pirococo.walk` (1 s); pés no chão (0,00 e −0,13) |

## O que o dono aprovou, parte por parte

- Corpo, asas em manto, pernas e cauda tripla (cordões de contas com gotas de fogo): aprovados na rodada c13.
- O OLHO (r17/c18): "Esse olho estava perfeito". Por lado: canto preto | amarelo | pupila | amarelo colado no bico,
  cantos âmbar embaixo, faixa preta da pálpebra em cima (`ROSTO_F`/`ROSTO_L` em `blockbench/parte_cabeca.js`).
- Elmo: cúpula roxa com a gema em losango NA FRENTE do aro de prata (r20).
- Juba: sino de costas com as pontas virando para cima e leque escorrendo para trás de lado (r20b); mechas largas
  dos lados do rosto (r21).
- Armadura: gola em V larga, ombreira com placa roxa e borda de prata POR CIMA da asa, arco das costas 13 × 5 (r21).
- Chifres e crista: a "opção 3 · misto" escolhida entre 3 (r22): chifre DESENHADO em 2 planos cruzados (meia-lua de
  frente, abrindo para trás de lado) + crista em 3 chamas maciças deitando para trás. Em `parte_cabeca.js` é o padrão
  do `KIT`; os outros ramos (`window.KIT = {}` reconstrói a r21) ficaram só como registro.

## O que tem aqui

| Arquivo ou pasta | O que é |
|---|---|
| `pirococo.bbmodel` | Projeto do Blockbench da r22. |
| `pirococo.geo.json`, `pirococo.png`, `pirococo_glowmask.png`, `pirococo.animation.json` | Os 4 arquivos do modelo, idênticos aos do mod (`galetocraft/src/main/resources/assets/galetocraft/`). |
| `blockbench/` | Os scripts que geram o modelo: `lib.js`, `sessao.js`, `parte_tronco.js`, `parte_cabeca.js`, `parte_asas.js`, `parte_pernas.js`, `parte_cauda.js` e `animacoes.py`. `sessao.js` já aponta para esta pasta. |
| `ficha_001_pirococo_galetario_v3.png` | A ficha do dono (o original fica em `modelos/referencias/`). |
| `PADRAO_COCORREGO_V25.md` | Cópia da régua (o original fica em `.claude/skills/modelar-galo/`). |
| `NOTAS_DAS_RODADAS.md` | Rodada por rodada, do esboço à r22: o que mudou, as notas do revisor e as falas do dono. |
| `pranchas/` | Antes × agora das rodadas finais (r19b, r20b, r21), as 3 opções de chifre e crista, o rosto aprovado, o estudo das cabeças do Cobblemon, as 4 vistas da r22 e as fotos de dentro do Minecraft (`no_jogo/`, `r22_no_jogo.png`). |
| `ferramentas/` | `cabecas_cobblemon.py` (cabeças do Cobblemon no tamanho do jogo), `prancha_x_ficha.py` e `prancha_escala.py`. |
| `historico_da_construcao/` | Os scripts de correção das rodadas finais (`r19.py`, `r20.py`, `r20_mapas.py`, `r22_opcoes.py`) e das pranchas (`r22_prancha.py`, `r22_jogo.py`). Eles editavam a antiga pasta de trabalho `v10/` (apagada); servem só de registro. |

## Como reconstruir

1. Blockbench (MCP): `create_project` bedrock 128 × 128, nome e identificador `pirococo`.
2. `eval_code`: ler `blockbench/sessao.js` com `Blockbench.read`, `(0, eval)(txt)`, depois
   `window.PARTES = ['tronco','cabeca','asas','pernas','cauda']; await RECARREGAR(PARTES); Project.geometry_name = 'pirococo'`.
3. `generate_texture_template` (pixel_density 16, padding false, power_of_two true).
4. `await EXPORTAR()` (pinta, carrega as animações e grava `pirococo.png` e o glowmask aqui) e `MEDIR_TUDO()`.
5. Antes de fotografar: `Modes.options.edit.select(); Canvas.updateAll()` (sai da pose de animação).
6. Apagar o `pirococo.geo.json` antigo e `project_file export bedrock_geo` para esta pasta (o export mescla com o
   arquivo existente).
7. Animações: `python -X utf8 blockbench/animacoes.py` grava `pirococo.animation.json` aqui.

## Animação v2 e pálpebras (21/11/2026)

Depois do estudo 2 do Cobblemon (`estudos/cobblemon/estudo_2_pintura_ossos_animacao.md`), pedido do dono:

- **Animação v2** (`blockbench/animacoes.py`): respira em 2 s dentro do laço de 4 s; as partes que pendem vêm
  DEPOIS do corpo (até 21/11 a fase estava com o sinal trocado e a ponta vinha antes); no andar o pé sobe enquanto a
  perna volta para a frente e o pé de apoio fica plantado pela conta exata (`planta()`).
- **Pálpebras:** osso `palpebras` (filho de `cabeca`) com 2 placas do tamanho do olho, 0,4 u atrás da cara. A
  piscada do `idle` (3,5–3,7 s) traz as placas 0,6 u para a frente. O olho aprovado e a cara não mudaram; as placas
  foram pintadas numa área livre da textura.
- **Atenção:** o `.bbmodel` e os scripts `parte_*.js` são de antes das pálpebras. Se o modelo for gerado de novo pelo
  Blockbench, rodar depois `python ferramentas/adicionar_palpebras.py <id> --salvar` (na raiz do projeto).
