# Esporocó #003 — versão OFICIAL (v12)

**Oficializada pelo dono em 20/11/2026:** "Agora ficou perfeito oficialize".

Como chegou aqui, no mesmo dia:
1. A v11 foi aprovada depois do teste dentro do Minecraft e de ver o modelo de todos os lados: "Está aprovada, mais
   um trabalho maravilhoso da sua parte".
2. O dono pediu um último ajuste: "tire essa parte vermelha, está parecendo uma barba e ela não tem". A franja deixou
   de descer pelos lados do rosto e de fechar no queixo; ficou só a linha do cabelo na testa. Só mudou a pintura
   (24 pixels); a geometria é a da v11 (`pranchas/v12_sem_barba.png`).
3. Ele viu a v12 e oficializou.

Os arquivos desta pasta e do mod são os da v12. As pranchas `v11_*` mostram a v11, que só difere na franja.

É a segunda espécie feita pela régua do Cocórrego v25 (`.claude/skills/modelar-galo/PADRAO_COCORREGO_V25.md`).
Esta pasta guarda tudo o que foi usado para chegar nela. **Não mudar forma nem pintura sem pedido do dono.**

Pedidos do dono que ela atende:
- "Deixe fiel ao design com uma adaptação digna ao modelo cobblemon": a ficha Galetário
  (`ficha_003_esporoco_galetario.png`), inspirada na Hera Venenosa.
- "quero passe um ar de sensualidade nela como na foto de referência também passa" (pedido durante a construção).

## Números

| Item | Valor |
|---|---|
| Altura do modelo | 46 unidades |
| Tamanho no jogo | 1,75 bloco (escala do desenho 28/46 em `GaletocraftClient.java`) |
| Densidade | 1,64 pixel de textura por pixel do Minecraft (Lilligant e Tsareena 1,67; Decidueye 1,54) |
| Cubos | 88, dos quais 43 planos recortados |
| Ossos | 44 |
| Textura | 128×128, 1 pixel por unidade, 39 cores, sem granulado |
| Brilho | só os estames e os esporos da flor |
| Animações | `animation.esporoco.idle` (4 s) e `animation.esporoco.walk` (1 s) |

## O que faz ela ser a Esporocó (não perder)

- **A linha em S:** pescoço creme à mostra, peito para a frente, pernas longas e juntas, cabeça pequena dentro da
  crina. A sensualidade vem da linha do corpo e da inclinação do olho, não de olho grande.
- **O olhar:** fenda oblíqua sob um cílio pesado em degrau, pálpebra malva, íris verde e um ponto de rubor; a mecha
  cobre o canto de fora do olho direito dela.
- **A crina:** uma grande pluma assimétrica em onda (2 segmentos e um plano cruzado), cortinas abrindo sobre os
  ombros, juba descendo pelas costas, cabelo em 2 tons lisos com 1 px escuro entre as mechas.
- **As asas:** estreitas, abertas 13° e deitadas 20°, verde-escuras com botões creme e folhas recortadas embaixo;
  a face de dentro é sálvia com a marca de olho.
- **A cauda:** leque de 3 penas sálvia com marca de olho e o cipó espinhoso em arco de 4 trechos, virado 45° para a
  direita dela, com a flor em sino pendurada ao lado (aparece de frente, de lado e de costas).
- **A animação:** contraposto, olhar lento por cima do ombro, piscada lenta e o quadril marcando o passo.

## O que tem aqui

| Arquivo ou pasta | O que é |
|---|---|
| `esporoco.bbmodel` | Projeto do Blockbench da v12 (a v11 aprovada sem a "barba"), com textura e animações (piscada já corrigida). Igual a `../v6/esporoco_v12.bbmodel`. |
| `esporoco.geo.json`, `esporoco.png`, `esporoco_glowmask.png`, `esporoco.animation.json` | Os 4 arquivos do modelo, idênticos aos que estão no mod (`galetocraft/src/main/resources/assets/galetocraft/`). |
| `blockbench/` | Os scripts que geram o modelo inteiro: `lib.js`, `sessao.js`, `parte_estampas.js`, `parte_tronco.js`, `parte_cabeca.js`, `parte_crina.js`, `parte_asas.js`, `parte_pernas.js`, `parte_cauda.js` e `animacoes.py`. |
| `ficha_003_esporoco_galetario.png` | A ficha do dono, que foi a referência. |
| `PADRAO_COCORREGO_V25.md` | Cópia da régua, já com o §9 (o que a Esporocó acrescentou). O original fica em `.claude/skills/modelar-galo/`. |
| `NOTAS_DAS_RODADAS.md` | Rodada por rodada, da v1 à v11: o que mudou, as notas do revisor e o teste no jogo. |
| `pranchas/` | A v11 contra a ficha, o rosto, todas as vistas (retas, 3/4 e de cima), a pose parada, o tamanho ao lado do Cobblemon, as fotos de dentro do Minecraft e a evolução v7 → v10 contra a ficha. |
| `ferramentas/` | `medir_comparaveis_esporoco.py` e `comparaveis.txt` (medidas de Decidueye, Lilligant e Tsareena), `prancha_x_ficha.py`, `prancha_escala.py` e `prancha_closes.py`. |
| `historico_da_construcao/` | Os scripts de cada passo, na ordem (`p00_setup.py` … `p20_v11.py`). |

## Como gerar o modelo de novo

A pasta de trabalho é `modelos/esporoco/v6/` (os scripts de lá são iguais aos daqui, e o `sessao.js` aponta para lá).
No Blockbench, pelo MCP, sempre com a janela escondida:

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
4. `eval_code`: `return await EXPORTAR();` grava a textura e o glowmask em `v6/saida/`.
5. Apagar o `v6/saida/esporoco.geo.json` antigo e só então `project_file` com `action: "export"`,
   `format: "bedrock_geo"`.
6. Animações: `python -X utf8 animacoes.py` (grava `v6/saida/esporoco.animation.json`).

## No mod

- `ModEntidades.ESPOROCO`: espécie genérica (`GaloEntity`), caixa 0,93 × 1,75.
- `GaletocraftClient.java`: escala do desenho 28/46 e folga de 1,0 (a flor pende a quase 1 bloco do centro).
- Teste no jogo, só com autorização do dono:
  `$env:GALETO_GALERIA='esporoco,cocorrego'; .\gradlew.bat runClientGameTest`
- Lição do teste: no Molang do GeckoLib, `&&` e `? :` não funcionaram (a pálpebra ficou sempre fechada); a piscada
  usa só `math.clamp` e `math.abs`.

**Ainda provisório** (não fez parte da aprovação do visual): vida 36, velocidade 0,26 e dano 4.
