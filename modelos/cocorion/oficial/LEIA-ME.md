# Cocórion #005 — OFICIAL (v42), aprovado pelo dono em 23/11

"Está bom aprovado, faça o commit".

A v42 é a v37 aprovada antes, mais 4 rodadas guiadas pelo **revisor especialista em adaptar a ficha 2D para o
Cobblemon** (`.claude/skills/modelar-galo/REVISOR.md` §10, auditoria traço a traço com prancha de proporção em 12
faixas):

| versão | o que mudou |
|---|---|
| v38/v38b | bico dourado, mais estreito, com gancho escuro; traço escuro do olho; juba serrilhada; lâminas com beira verde |
| v39 | tronco verde com faixa branca estreita e rede vermelha; V vermelho na cara; gola de frente; 3 lâminas em foice; saia verde; idle com braços dobrados |
| v40 | gola alta até o queixo; capa das costas em triângulo; lâminas até o joelho; cauda alta; 4 pontas na saia; dedos mais longos |
| v41 | peito estufado; perna dobrada (digitígrada) no idle; pé maior; fita vermelha longa; coxas fofas |
| v42 | rosto e crista: V vermelho rente à cara por cima do olho; crista larga e espetada; topete alto; mechas finas; cicatrizes |

**Erro médio da silhueta contra a ficha** (12 faixas):
- frente: 0,159 na v38b → 0,080 na v41/v42;
- perfil: 0,147.

As 8 regras de leitura do Estudo 5 dão todas dentro.

## O que tem aqui

| arquivo ou pasta | o que é |
|---|---|
| `cocorion_oficial_v42.bbmodel` | projeto do Blockbench: 132 peças, 49 ossos, textura 128 × 128 |
| `saida/` | o que está no mod: `cocorion.geo.json`, `cocorion.png`, `cocorion_glowmask.png`, `cocorion.animation.json` |
| `blockbench/` | os scripts que geram esta versão (o `sessao.js` aponta as pastas para `../v20/`) |
| `prints/` | pranchas da cabeça (ficha \| v41 \| v42), do olho corrigido, da proporção e da evolução v38b → v41 |
| `anterior_v37/` | a v37, aprovada antes; `anterior_v32/` guarda a v32 |
| ficha | `modelos/referencias/005_cocorion_ficha_galetario_v2.png` |
| histórico e auditorias | `modelos/cocorion/v20/NOTAS.md` e `modelos/cocorion/v20/revisao/` |

Para gerar a v42 com os scripts de `blockbench/`, rode no Blockbench:

```js
window.COCORION_RECEITA = true;
window.COCORION_PESCOCO_CURTO = true;
window.COCORION_GARGANTA = true;
window.COCORION_PENAS_CABECA = true;
window.COCORION_V38 = true;
RECARREGAR(['tinta','corpo','cabeca_d','gola_b','bracos','pernas','cauda_b','penas','v39','v40','v41','v42','nomes']);
// depois: template 16 → EXPORTAR()  (o EXPORTAR recarrega a animação de saida/cocorion.animation.json)
```

**Animação:**
- o idle é a pose do turnaround da ficha:
  - braços abertos ~30°, cotovelo dobrado 40°, mão a 42°;
  - osso das lâminas a ±32°;
  - perna dobrada: coxa +16°, canela −30°, pé compensando;
  - raiz −0,75;
- pés no chão em todo o laço;
- `palpebras` piscam no idle e na briga e fecham na dor; `mandibula` abre na dor;
- walk e briga são os da v37.

## No jogo

- **Registro:** `ModEntidades.COCORION` registrado em 23/11, depois do commit. A caixa de colisão é 0,9 × 2,4, e a
  vida, a velocidade e o dano (36 / 0,30 / 8) são provisórios.
- **Escala:** o desenho usa 38,4/53,5 (`GaletocraftClient`), então o modelo fica com 2,4 blocos de altura.
- **Habitat** (`galetocraft_dados/habitats.json`): colinas varridas pelo vento e picos de pedra, a céu aberto.
  Peso 1, chance 0,35, a qualquer hora, sem outro Cocórion a menos de 128 blocos.
- **Sem ícone do Galetário:** falta a arte do dono em `modelos/referencias_jogo/icones/cocorion.png`.
- **Não testado no Minecraft**, por ordem do dono de não abrir o jogo. Testado: o mod compila e os 12 testes de
  unidade passam.

**Parte aprovada fica travada:** não mexer sem pedido do dono.
