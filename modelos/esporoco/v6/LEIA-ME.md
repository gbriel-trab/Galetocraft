# Esporocó #003 — pasta de trabalho (v6)

Feita pela régua do Cocórrego v25 (`.claude/skills/modelar-galo/PADRAO_COCORREGO_V25.md`), a partir da ficha
Galetário `modelos/referencias/003_esporoco_ficha_galetario.png`.

**Estado: a v12 é a OFICIAL (20/11/2026, "Agora ficou perfeito oficialize"); a v11 tinha sido aprovada antes** ("Está aprovada, mais um trabalho maravilhoso da sua
parte"), depois do teste no jogo. Está no mod, e tudo o que foi usado está guardado em `../oficial/` (comece pelo
`LEIA-ME.md` de lá). Não mudar forma nem pintura sem pedido do dono.

**v12 (20/11/2026, pedido do dono):** a franja sem as faixas dos lados do rosto, que pareciam barba. É a versão que
está no mod e em `../oficial/` (`esporoco_v12.bbmodel`; o script aprovado da v11 ficou em
`blockbench/parte_crina_v11_APROVADA.js.bak`).

Pedido do dono durante a construção (20/11/2026): "quero passe um ar de sensualidade nela como na foto de
referência também passa".

## Números da v11

| Item | Valor |
|---|---|
| Altura do modelo | 46 unidades |
| Tamanho no jogo | 1,75 bloco (tabela do dono em `ferramentas/dimensoes.py`); escala do desenho 28/46 |
| Densidade | 1,64 pixel de textura por pixel do Minecraft (Lilligant e Tsareena 1,67; Decidueye 1,54) |
| Cubos | 88, dos quais 43 planos recortados |
| Ossos | 44 |
| Textura | 128×128, 1 pixel por unidade, 39 cores, sem granulado |
| Brilho | só os estames e os esporos da flor |
| Animações | `animation.esporoco.idle` (4 s) e `animation.esporoco.walk` (1 s) |

## O que tem aqui

| Arquivo ou pasta | O que é |
|---|---|
| `esporoco_v11.bbmodel` | Projeto do Blockbench da candidata (as versões v1–v10 são as rodadas anteriores). |
| `saida/` | Os 4 arquivos prontos para o mod: `esporoco.geo.json`, `esporoco.png`, `esporoco_glowmask.png`, `esporoco.animation.json`. |
| `blockbench/` | Os scripts que geram o modelo: `lib.js`, `sessao.js`, `parte_estampas.js`, `parte_tronco.js`, `parte_cabeca.js`, `parte_crina.js`, `parte_asas.js`, `parte_pernas.js`, `parte_cauda.js` e `animacoes.py`. As subpastas `vN_final/` guardam os scripts de cada rodada. |
| `revisao/` | `NOTAS.md` (todas as rodadas, com as notas do revisor) e as pranchas: `vN_x_ficha.png`, `vN_rosto.png`, `vN_escala_no_jogo.png`, `vN_pose_idle.png`. |
| `estudo/` | Recortes da ficha, medição dos comparáveis do Cobblemon e os scripts que montam as pranchas. |
| `historico/` | O passo a passo de cada rodada, na ordem (`p00_setup.py` … `p20_v11.py`). |

## Como gerar o modelo de novo

No Blockbench, pelo MCP, com a janela escondida:

1. `create_project` com `format: "bedrock"`, textura 128×128.
2. `eval_code`:
   ```js
   const BASE = 'C:\\Users\\rafae\\Desktop\\GALETOCRAFT\\modelos\\esporoco\\v6\\blockbench\\';
   const ler = n => new Promise(res => Blockbench.read([BASE + n], {readtype: 'text', errorbox: false}, f => res(f[0].content)));
   const txt = await ler('sessao.js'); (0, eval)(txt);
   window.PARTES = ['estampas', 'tronco', 'cabeca', 'crina', 'asas', 'pernas', 'cauda'];
   const n = await RECARREGAR(PARTES); Project.geometry_name = 'esporoco'; return n;   // 88
   ```
3. `generate_texture_template` com `name: "esporoco"`, `pixel_density: 16`, `padding: false`, `power_of_two: true`.
4. `eval_code`: `return await EXPORTAR();` grava a textura e o glowmask em `saida/`.
5. Apagar o `saida/esporoco.geo.json` antigo e só então `project_file` com `action: "export"`, `format: "bedrock_geo"`.
6. Animações: `python -X utf8 blockbench/animacoes.py`.

Para ver uma pose da animação: entrar no modo de animação antes (`Modes.options.animate.select()`), escolher a
animação, `Timeline.setTime(t)` e `Animator.preview()`. `Canvas.updateAll()` desfaz a pose.

## Como está no mod (feito em 20/11/2026 para o teste)

1. Copiar os 4 arquivos de `saida/` para `galetocraft/src/main/resources/assets/galetocraft/`
   (`geckolib/models/entity/`, `geckolib/animations/entity/`, `textures/entity/`).
2. Em `GaletocraftClient.java`: `case "esporoco" -> 28f / 46f` na escala e uma folga de ~1,0 (a flor fica a quase
   1 bloco do centro).
3. Teste no jogo, só com autorização do dono:
   `$env:GALETO_GALERIA='esporoco,cocorrego'; .\gradlew.bat runClientGameTest`
