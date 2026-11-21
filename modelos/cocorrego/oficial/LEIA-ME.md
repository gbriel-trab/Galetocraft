# Cocórrego #002 — versão OFICIAL (v25)

**Aprovada pelo dono em 20/11/2026**, depois de ver o modelo dentro do Minecraft:

> "Está completamente aprovado, meus parabéns claude!!! Guarde tudo que você usou para produzir essa obra prima,
> esse design ficou 10/10 e conseguiu deixar o Pirococó no chinelo de tão bom que ficou, fidelidade visual,
> proporção, tamanho, fidelidade ao modelo cobblemon ficou tudo perfeito uma verdadeira adaptação a esse
> modelo!!! A partir de agora a régua será essa"

Esta pasta guarda tudo o que foi usado para chegar nela. **Não mudar forma nem pintura sem pedido do dono.**
O método virou o padrão de todos os galetos: `.claude/skills/modelar-galo/PADRAO_COCORREGO_V25.md`.

## Números

| Item | Valor |
|---|---|
| Altura do modelo | 64 unidades |
| Tamanho no jogo | 2,75 blocos (escala do desenho 44/64 em `GaletocraftClient.java`) |
| Densidade | 1,45 pixel de textura por pixel do Minecraft |
| Cubos | 64, dos quais 12 planos recortados |
| Ossos | 27 |
| Textura | 256×256, 1 pixel por unidade, 36 cores (8 rampas de 5 tons) |
| Brilho | nenhum (glowmask vazio) |
| Animações | `animation.cocorrego.idle` (4 s) e `animation.cocorrego.walk` (1 s) |

## O que tem aqui

| Arquivo ou pasta | O que é |
|---|---|
| `cocorrego.bbmodel` | Projeto do Blockbench da v25 (igual a `../v6/cocorrego_v25.bbmodel`). |
| `cocorrego.geo.json`, `cocorrego.png`, `cocorrego_glowmask.png`, `cocorrego.animation.json` | Os 4 arquivos do modelo, idênticos aos que estão no mod (`galetocraft/src/main/resources/assets/galetocraft/`). |
| `blockbench/` | Os scripts que geram o modelo inteiro: `lib.js`, `sessao.js`, `parte_estampas.js`, `parte_tronco.js`, `parte_cabeca.js`, `parte_crista.js`, `parte_mangas.js`, `parte_pernas.js` e `animacoes.py`. |
| `ficha_002_cocorrego_galetario.png` | A ficha do dono, que foi a referência. |
| `PADRAO_COCORREGO_V25.md` | Cópia do padrão novo (a régua). O original fica em `.claude/skills/modelar-galo/`, pasta que o git ignora; esta cópia é a que entra no repositório. Ao mudar um, copiar para o outro. |
| `ESTUDO_POR_QUE_ESTAVA_RUIM.md` | O estudo de 19/11 que achou o erro de base (a escala) e definiu a reconstrução. |
| `NOTAS_DAS_RODADAS.md` | Rodada por rodada, da v18 à v25: o que mudou, as notas do revisor e as falas do dono. |
| `pranchas/` | Comparações com a ficha, tamanho no jogo ao lado do Cobblemon e do Pirococó, closes do rosto e dos detalhes, e as fotos de dentro do Minecraft. |
| `ferramentas/` | `medir_comparaveis.py` (mede modelos do Cobblemon), `prancha_escala_no_jogo.py` e `prancha_detalhes.py`. |
| `historico_da_construcao/` | Os scripts de cada passo, na ordem em que foram aplicados (`v6_setup.py`, `v6_p1.py` … `v6_p25.py`), mais os que montaram o estudo e as pranchas. O `v6_p26_DESCARTADO_rascunho_v26.py` é o rascunho que NÃO entrou. |

## Como gerar o modelo de novo

A pasta de trabalho é `modelos/cocorrego/v6/` (os scripts de lá são iguais aos daqui, e o `sessao.js` aponta para lá).
No Blockbench, pelo MCP, sempre com a janela escondida:

1. `create_project` com `format: "bedrock"`, textura 256×256.
2. `eval_code`:
   ```js
   const BASE = 'C:\\Users\\rafae\\Desktop\\GALETOCRAFT\\modelos\\cocorrego\\v6\\blockbench\\';
   const ler = n => new Promise(res => Blockbench.read([BASE + n], {readtype: 'text', errorbox: false}, f => res(f[0].content)));
   const txt = await ler('sessao.js'); (0, eval)(txt);
   window.PARTES = ['estampas', 'tronco', 'cabeca', 'crista', 'mangas', 'pernas'];
   const n = await RECARREGAR(PARTES); Project.geometry_name = 'cocorrego'; return n;   // 64
   ```
3. `generate_texture_template` com `name: "cocorrego"`, `pixel_density: 16`, `padding: false`, `power_of_two: true`.
4. `eval_code`: `return await EXPORTAR();` grava a textura e o glowmask em `v6/saida/`.
5. Apagar o `v6/saida/cocorrego.geo.json` antigo e só então `project_file` com `action: "export"`,
   `format: "bedrock_geo"`. Sem apagar, a exportação junta a geometria nova com a velha no mesmo arquivo.
6. Animações: `python -X utf8 animacoes.py` (grava `v6/saida/cocorrego.animation.json`).

Conferência feita em 20/11, depois da aprovação: a reconstrução deu textura e geo idênticos aos desta pasta.

## No mod

- `ModEntidades.COCORREGO`: espécie genérica (`GaloEntity`), caixa 1,2 × 2,75.
- `GaletocraftClient.java`: escala do desenho 44/64 e folga de 0,9 (mangas abertas).
- Ovo gerador e nomes: `ferramentas/registrar_especies.py` (espécie nova entra sempre no FIM da lista).
- Teste no jogo, só com autorização do dono:
  `$env:GALETO_GALERIA='cocorrego,pirococo'; .\gradlew.bat runClientGameTest`

**Ainda provisório** (não fez parte da aprovação do visual): vida 52, velocidade 0,22, dano 7, a caixa de colisão
e a linha do Cocórrego em `ferramentas/dimensoes.py`.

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
