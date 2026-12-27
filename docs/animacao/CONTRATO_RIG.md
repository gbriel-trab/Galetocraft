# Contrato de rig — modelos 3D do Galetocraft

**Para quem faz os modelos (GPT Astra).** Este documento diz como entregar cada criatura para que ela possa ser
animada no padrão do Cobblemon (andar com o pé plano no chão, piscar, abrir o bico, bater as asas em segmentos,
golpes com antecipação e follow-through). As animações são geradas por cima do modelo a partir dos **nomes e pivôs
dos ossos**; se o rig seguir o contrato, a criatura ganha o conjunto inteiro de animações sem retrabalho.

Exemplo completo e funcionando: `ferramentas/animacao/manequim/manequim.geo.json` (galo de blocos com todos os ossos
deste contrato). Na dúvida, copie a hierarquia dele.

Por que cada regra existe: ver o [estudo de animação](ESTUDO_ANIMACAO_COBBLEMON.md).

---

## 1. O que entregar

Para cada espécie, com o mesmo `<id>` (minúsculas, sem acento, `_` no lugar de espaço — ex.: `galo_de_fogo`):

| Arquivo | Onde vai no mod |
|---|---|
| `<id>.geo.json` — geometria Bedrock, `format_version` **1.12.0**, um único `minecraft:geometry` com `identifier` = `geometry.<id>` | `galetocraft/src/main/resources/assets/galetocraft/geckolib/models/entity/` |
| `<id>.png` — textura, potência de 2 (ex.: 64×64, 128×128) | `.../assets/galetocraft/textures/entity/` |
| `<id>_glowmask.png` — opcional, só o que brilha no escuro (mesmo tamanho da textura, resto transparente) | `.../assets/galetocraft/textures/entity/` |
| `<id>.bbmodel` — o projeto do Blockbench, para ajustes futuros | `modelos/<id>/` |
| **ficha da espécie** (seção 9) | junto, em texto |

Não entregue animações: elas são feitas aqui. Um modelo com animações embutidas é aceito, mas elas serão substituídas.

---

## 2. Escala, orientação e chão

- **16 unidades = 1 bloco.** Um galo comum tem por volta de 24–40 un de altura; um colosso pode passar de 64.
- A criatura **olha para −Z** (no Blockbench, de frente para a aba "Front").
- O **chão é y = 0**: a sola dos pés encosta exatamente em y = 0 na pose de repouso.
- Centralizada em x = 0 e z ≈ 0 (o centro do corpo sobre a origem).
- **Lados**: no arquivo `.geo.json`, **x > 0 é o lado ESQUERDO da criatura** (o lado direito da tela quando ela olha
  para você). No Blockbench o mesmo lado aparece em X negativo. Sufixos: `_e` = esquerda da criatura, `_d` = direita.
  O detector também confere o lado pela posição, mas o nome tem de bater.

---

## 3. A pose de repouso

A pose em que o modelo é entregue é a pose **neutra**, de onde toda animação parte:

- de pé, simétrica, olhando para a frente, peso nas duas pernas;
- **asas fechadas** junto ao corpo;
- **bico fechado**, **olhos abertos**;
- cauda e penas na posição natural de descanso.

**Rotação de repouso zero nos ossos que animam.** Se uma peça precisa nascer inclinada (uma pena caída, a crista
deitada, a cauda arqueada), incline **o cubo** (rotação do cubo), não o osso. Motivo: o GeckoLib 5.4.5 calcula mal as
animações aditivas (golpes e gritos) em osso com rotação de repouso. O gerador compensa, mas o resultado só é exato
com rotação zero. Ossos que não animam (detalhes, `_lod`, `_brilho`) podem ter rotação à vontade.

---

## 4. Hierarquia obrigatória (bípede — galos e aves)

```
raiz                         pivô (0, 0, 0)
├── corpo                    pivô no QUADRIL (altura das juntas das pernas, no centro)
│   ├── pescoco              pivô na base do pescoço, onde ele sai do peito
│   │   └── cabeca           pivô na base do crânio (junta pescoço-cabeça)
│   │       ├── bico_sup     pivô na DOBRA do bico (canto da boca)
│   │       ├── bico_inf     mesmo pivô do bico_sup; só a metade de baixo do bico
│   │       ├── olho_e / olho_d
│   │       ├── palpebra_e / palpebra_d
│   │       ├── crista        pivô na base da crista
│   │       └── barbela       pivô onde a barbela pende
│   ├── asa_e                pivô no OMBRO
│   │   └── asa_e2           pivô no "cotovelo" (meio da asa)
│   │       └── asa_e3       pivô no "pulso" (as rêmiges da ponta)
│   ├── asa_d → asa_d2 → asa_d3   (espelho)
│   └── cauda                pivô na base da cauda (sobre o uropígio)
│       └── cauda_1 → cauda_2 → cauda_3 …   penas longas em cadeia, cada uma filha da anterior
├── perna_e                  pivô na junta do QUADRIL (filha da raiz, NÃO do corpo)
│   └── tarso_e              pivô no "joelho" (a junta que dobra para trás, logo acima da canela escamosa)
│       └── pe_e             pivô no tornozelo; os dedos/pata, com a SOLA PLANA em y = 0
└── perna_d → tarso_d → pe_d     (espelho)
```

Por que assim:

| Regra | Para quê |
|---|---|
| `corpo` com pivô no quadril | o corpo balança e inclina em volta das pernas, sem descolar delas |
| pernas filhas da `raiz`, não do `corpo` | o pé fica plantado enquanto o corpo sobe, desce e inclina (andar, respirar, agachar) |
| `pescoco` separado da `cabeca` | o vai-e-vem do galo: o pescoço lança e a cabeça fica nivelada; o olhar é dividido entre os dois |
| `bico_inf` separado, pivô na dobra | abrir o bico 30–60° no canto, nos golpes e no dano |
| `asa_*` em 3 segmentos | a ponta chega atrasada (follow-through) ao bater e ao abrir |
| `perna → tarso → pe` | o tarso dobra no balanço e o pé fica plano no chão no apoio |
| cadeias `cauda_1…n` encadeadas | ondulam como chicote, cada uma atrasada em relação à anterior |

---

## 5. Olhos e pálpebras (o piscar do Cobblemon)

O piscar **não gira nada**: a pálpebra fica escondida logo atrás do olho e, ao piscar, anda **0,1 un** para fora e
cobre o olho por 1/8 de segundo.

- `olho_e` / `olho_d`: o cubo do olho, filho da `cabeca`. Pode ser um plano fino (0,1 de espessura).
- `palpebra_e` / `palpebra_d`: um cubo do **tamanho do olho + 0,1 de margem** em volta, com a **cor da pele/penas ao
  redor do olho**, colocado com a face de fora **exatamente 0,09 un atrás** da face de fora do olho.
  Ao andar 0,1 un ela passa a ficar 0,01 na frente e cobre tudo.
- Olho **de lado** (galos, a maioria das aves): "para fora" é ±X. Olho **de frente** (corujas, criaturas de cara
  chata): "para fora" é −Z. O gerador descobre sozinho pela posição do olho em relação ao centro da cabeça.
- Pivô da pálpebra = pivô do olho; rotação zero.

Exemplo do manequim (olho esquerdo, olhando de lado, face de fora em x = 2,6):
`olho_e` cubo x 2,5→2,6 · `palpebra_e` cubo x 2,41→2,51 (face de fora em 2,51 = 2,6 − 0,09), um pouco maior em y e z.

Opcional, no mesmo esquema (escondidos 0,09 atrás e empurrados 0,1 por animações futuras): `palpebra_feliz_e`,
`palpebra_dor_e`, `olho_emocao` — expressões como no Cobblemon.

---

## 6. Variações aceitas

| Corpo | Ossos |
|---|---|
| quadrúpede | `perna_fe`, `perna_fd` (frente) e `perna_te`, `perna_td` (trás), filhas da `raiz`, pivô no ombro/quadril; `pe_`/`pata_` opcionais |
| sem pescoço visível | ainda assim crie `pescoco` (pode ser vazio, sem cubos) entre `corpo` e `cabeca` |
| bico que não abre (ou boca) | `bico_inf` é a mandíbula/boca de baixo; se não existir, a criatura grita de bico fechado |
| asa de inseto | `asa_inseto`, `asa_inseto_2` … (vibram rápido) |
| orelhas, talismãs, mantos | `orelha_e/d`, `talisma_e/d`, `manto_e/d` (balançam com atraso) |
| guelras, franjas em leque | `guelra_e_1`, `guelra_e_2` … |
| penas, cipós, correntes, rabos longos | qualquer cadeia `<nome>_1 → <nome>_2 → …`, cada uma **filha da anterior** (ex.: `pena_1`, `cipo_1`) |
| dedos que fecham | `dedos_e` / `dedos_d` filhos do `pe_` |
| peito separado | `peito` filho do `corpo` (estufa no canto) |

Nomes em inglês do Cobblemon (`body`, `neck`, `head`, `jaw`, `beak`, `tail`) também são reconhecidos, mas prefira
os do contrato. Os nomes das primeiras entregas (#001 a #006) também valem: `coxa_e/d` (= `perna_`),
`canela_e/d` (= `tarso_`), `maxila` ou `mandibula` (= `bico_inf`), `gola` (= `pescoco`) e um osso único
`palpebras` para os dois olhos (o piscar copia o jeito que o `idle` da entrega fecha os olhos). Entregas que já
trazem clipes próprios entram no jogo pelo `ferramentas/integrar_aprovados.py`, que copia os arquivos aprovados sem mudar
nada neles e escreve só os clipes que faltam em `<id>_vida.animation.json`.

---

## 7. Brilho e nível de detalhe

- **Brilho**: as peças que brilham no escuro (chamas, gemas, olhos de fogo) vão em ossos com nome terminado em
  **`_brilho`** (ex.: `chama_brilho`, filho da `crista`). A `_glowmask.png` só é desenhada nesses ossos; sem nenhum
  `_brilho`, o modelo inteiro é redesenhado com a máscara (mais caro).
- **LOD**: detalhes miúdos que viram 1–2 pixels de longe vão em ossos **`_lod1`** (somem a partir de 16 blocos),
  **`_lod2`** (32) e **`_lod3`** (48), filhos da peça em que estão presos (ex.: `penugem_lod2` filho de `corpo`).
  Nunca ponha em `_lod` uma peça que precisa animar sozinha.
- Ossos `_brilho` e `_lod` acompanham o pai e não recebem animação própria.

### 7.1 Pontos de efeito

Os efeitos elementais (fogo saindo do bico, raio, impacto, chama na crista) nascem em **pontos nomeados** que
acompanham a animação — ver o [estudo de efeitos](ESTUDO_EFEITOS_ELEMENTAIS.md). Cada ponto é um **osso vazio**
(sem cubos, rotação zero) com o **pivô exatamente no lugar**, filho da peça que o carrega:

| Osso | Filho de | Pivô em | Para quê |
|---|---|---|---|
| `ponto_boca` | `cabeca` | dentro do bico, na dobra (entre `bico_sup` e `bico_inf`) | sopro, raio, canto |
| `ponto_bico` | `bico_sup` | na ponta do bico | impacto da bicada |
| `ponto_alvo` | `corpo` | à frente do peito, a meia altura do corpo | onde o inimigo acerta |
| `ponto_centro` | `corpo` | no centro do corpo | queimado, veneno, aura |
| `ponto_topo` | `cabeca` | no alto da cabeça (acima da crista) | sono, confusão |
| `ponto_crista` | `crista` | no topo da crista | chama ou brilho da crista |
| `ponto_asa_e` / `ponto_asa_d` | `asa_e3` / `asa_d3` | na ponta da asa | vento, penas |
| `ponto_cauda` | último segmento da cauda | na ponta da cauda | rastro, chama da cauda |
| `ponto_pe_e` / `ponto_pe_d` | `pe_e` / `pe_d` | embaixo da sola, no centro | poeira, esporão, pegada |

Se faltar `ponto_alvo`, `ponto_centro` ou `ponto_topo`, o jogo calcula pela caixa de colisão; os outros não têm
reserva. Pontos extras para peças especiais (chifres, gemas, tochas) seguem o mesmo padrão: `ponto_<nome>`.

---

## 8. Regras de modelagem que afetam a animação

1. **Pivô na junta, sempre.** Um pivô no lugar errado faz a peça girar "solta" (a asa sai do ombro, o bico desliza).
2. **Juntas com sobra.** Onde dois ossos dobram (ombro, quadril, joelho, pescoço), deixe os cubos se sobrepondo um
   pouco ou ponha um cubo de "articulação": a animação dobra até ~60°, e sem sobra abre um buraco.
3. **Sola plana.** O cubo de baixo do `pe_` tem a face de baixo em y = 0 e é razoavelmente plano — o gerador mede o
   ponto mais baixo do pé para não afundar nem flutuar.
4. **Asa fechada cobrindo o corpo**, com os três segmentos alinhados de frente para trás (ombro → cotovelo → pulso).
5. **Cauda e penas**: a base (`cauda`) presa no corpo; cada segmento da cadeia com o pivô na ponta do anterior.
6. **Nada de cubo com rotação fora de múltiplos de 22,5° em eixos diferentes** sem necessidade: é permitido pelo
   formato, mas complica o espelho. Prefira modelar simétrico e espelhar.
7. **Nomes únicos**, minúsculas, sem acento, `_` como separador.
8. Ossos que só agrupam (sem cubos) são permitidos.
9. **Plano com espessura 0 precisa ter as duas faces.** O jogo desenha só a frente de cada face (`entityCutout` no
   `GaloRenderer`), então a de trás não briga mais pelo pixel com a da frente: os riscos piscando (o defeito do Cocórak)
   acabaram sem mexer nos modelos. Em troca, uma pena com um lado só some quando vista por trás: mantenha as duas faces
   no cubo, ou dê 0,1 de espessura ao plano.
10. **Rosto livre: nada a menos de 1 unidade dos olhos.** A vista de frente do Blockbench é reta, mas no jogo o
    jogador vê a criatura de baixo (um galo de 3,5 blocos fica bem acima dos olhos dele) e a cabeça gira no idle.
    Uma peça que passa rente ao rosto (gola, peitilho, penas do pescoço, máscara) acaba na frente dos olhos: no
    Cocórak, o peitilho subia até a altura dos olhos só 0,1-0,3 atrás do rosto e tapava metade deles. Na altura dos
    olhos, deixe pelo menos 1 unidade entre o rosto e qualquer peça que não seja da cabeça.

---

## 9. Ficha da espécie (mandar junto)

Algumas linhas que definem como a criatura se mexe:

```
id: galo_de_fogo
nome: Galo de Fogo
tamanho: ~2,4 blocos de altura
peso: médio          (leve e nervoso | médio | pesado | colossal)
temperamento: agitado (calmo | normal | agitado)
voa: sim             (sim = ganha air_idle / air_fly / air_glide)
golpe físico: esporão (bicada | esporão — galo de briga salta e chuta)
jeito de andar: passo (passo | saltitar — aves pequenas e rápidas)
penas/cadeias compridas: muito (pouco | normal | muito — quanto ondulam)
brilha: crista e cauda
elemento: fogo       (define o conjunto de efeitos: fogo, água, elétrico, gelo, planta, veneno, psíquico,
                      fantasma, dragão, fada, sombrio, lutador, pedra, terra, voador, aço, inseto, normal)
efeito de ambiente: crista em chamas o tempo todo; brasas caindo ao correr
observações: a crista é uma chama, tem de tremular mesmo parado
```

---

## 10. Checklist de entrega

- [ ] `.geo.json` formato 1.12.0, `identifier` = `geometry.<id>`, textura do mesmo `<id>`
- [ ] olha para −Z, pés em y = 0, 16 un = 1 bloco
- [ ] `raiz` → `corpo` (pivô no quadril) → `pescoco` → `cabeca`
- [ ] `bico_sup` e `bico_inf` separados, pivô na dobra
- [ ] `olho_e/d` + `palpebra_e/d` 0,09 atrás, cor da pele ao redor
- [ ] `asa_e/d` → `asa_e2/d2` → `asa_e3/d3`, fechadas, pivôs em ombro/cotovelo/pulso
- [ ] `perna_e/d` filhas da **raiz** → `tarso_e/d` → `pe_e/d` com sola plana em y = 0
- [ ] cauda e penas longas em cadeia (`cauda_1 → cauda_2 → …`)
- [ ] rotação de repouso **zero** nos ossos que animam (inclinação nos cubos)
- [ ] sufixos `_e` = esquerda da criatura = x > 0 no arquivo
- [ ] peças que brilham em `_brilho`; detalhes miúdos em `_lod1/2/3`
- [ ] nenhum plano com espessura 0 pintado dos dois lados (mínimo 0,1)
- [ ] na altura dos olhos, nenhuma peça de fora da cabeça a menos de 1 unidade do rosto
- [ ] pontos de efeito `ponto_*` (ossos vazios, pivô no lugar): no mínimo `ponto_boca`, `ponto_bico`, `ponto_alvo`, `ponto_pe_e/d`
- [ ] pose neutra: em pé, asas e bico fechados, olhos abertos
- [ ] ficha da espécie

Conferência automática, assim que o arquivo chega ao mod:

```
python ferramentas/animacao/gerar.py <id> --rig
```

lista o que o detector achou (papéis, pernas, tarsos, pés, asas e segmentos, pálpebras, bico, cadeias) e avisa o
que falta. Um osso que falta nunca quebra: só deixa a animação mais pobre (sem piscar, bico que não abre, asa sem
dobra, pé que não assenta).
