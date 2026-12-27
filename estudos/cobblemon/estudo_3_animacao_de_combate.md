# Estudo 3: animação de combate no Cobblemon

**Pedido do dono (21/11/2026):** "um estudo detalhado sobre as animações dentro do jogo, principalmente de combate,
faça um estudo dentro do cobblemon extremamente detalhado".

## Base

Baixei de novo do repositório público, em 21/11/2026, e medi por script.

| fonte | o que tem |
|---|---|
| `data/cobblemon/action_effects/` | **157 linhas do tempo**: 139 de golpes, mais dano, status, ativações, subir e baixar atributo |
| código Kotlin do mod | os quadros das linhas do tempo, as instruções de batalha (golpe, dano, desmaio), as curvas de mistura e o estado de pose |
| animações (`.animation.json`) | as de batalha: `physical` 121, `special` 110, `status` 111, `recoil` 216, `faint` 232, `cry` 810, `battle_cry` 123, `battle_idle` 453 |
| posers | 759, com as poses de batalha, as curvas e os quirks |

**Arquivos:**
- **Script:** `scripts/medir_combate.py`, que usa as funções de `scripts/molang_amostra.py`.
- **Números:** `dados_estudo3/combate.json`.
- **Quadros do Blaziken em batalha:** ficam fora do repositório, porque ele é público e a licença dos modelos é não comercial. Estão só na máquina do dono, em `_rascunho_claude/estudo3/blaziken_batalha.png`.

**Convenção de sinais:** na posição de animação do arquivo Bedrock, z **negativo** = para a FRENTE. Foi conferido na
pálpebra da Esporocó e no salto do Blaziken.

---

## 0. Resumo: o que faz o combate do Cobblemon "ter peso"

1. **Cada golpe é uma linha do tempo, e não uma animação.**
   - Um arquivo por golpe encadeia animação, partícula de quem ataca, som, pausa, partícula e som no alvo, liberação
     da barra de vida e pausa final.
   - A animação do corpo é só UM item dessa lista.
2. **O impacto é sincronizado com o pico do golpe.**
   - O golpe físico tem 3 s, e o pico do corpo cai a 40% (≈ 1,2 s).
   - A linha do tempo põe a partícula de quem ataca em 1,2–1,25 s, e o impacto no alvo em 1,5 s na mediana.
   - **A barra de vida só desce quando a linha do tempo "solta"**, em 1,9 s na mediana. A vida cai no impacto, não
     quando o jogador clica.
3. **Três atos em todo golpe:**
   - **preparação:** agacha e recua, de 0 a 35%;
   - **ação:** bote ou salto, de 35 a 42%;
   - **recuperação:** de 50 a 90%.
   - Depois do impacto ainda há **~1,8 s de pausa** antes do próximo golpe, para o jogador "ler" o que aconteceu.
4. **Quem apanha sempre reage.**
   - Todo dano que não derruba toca `recoil` no alvo: 1,25 s, tranco para trás no 1º décimo de segundo e volta
     até 40% do tempo, com pálpebra de dor em 77%.
5. **O desmaio é um ato separado.**
   - `faint` dura 3 s, cai e **não volta** (curva `one`); depois de 3 s o modelo encolhe até sumir.
   - O servidor espera 2,5 s antes de anunciar o desmaio. **A vida só vai a zero na tela depois da animação**, para
     não "estragar a surpresa".
6. **A animação de golpe se mistura com a parada.**
   - A curva `symmetrical_wide` entra suave em 20% do tempo, fica cheia no meio e sai suave nos últimos 20%.
   - A parada some na mesma proporção. Não há "pulo" de pose.
   - Em alguns modelos, o "olhar para o alvo" continua durante o golpe.
7. **Uma animação serve para muitos golpes**, por uma cadeia de reserva:
   - `[nome do golpe] → [forma: spray, beam, punch, bite, tackle] → [tipo: fire, grass] → [categoria: physical,
     special, status]`.
   - Toca a primeira que o modelo tiver. Com 3 animações (`physical`, `special` e `status`), qualquer criatura
     luta qualquer golpe.
8. **A pose de batalha é outra parada.**
   - `battle_idle` tem mais ossos (27 contra 20) e mais amplitude, com ciclo de 2 s.
   - A troca entre as poses leva **10 ticks** (0,5 s; em 100 posers, 5 ticks).
   - O piscar continua (414 posers têm `blink` na pose de batalha).

---

## 1. Como um turno é animado (o fluxo do código)

`battles/interpreter/instructions/MoveInstruction.kt` e `DamageInstruction.kt`:

```
o jogador escolhe ─► Showdown calcula o turno inteiro (quem erra, quem desmaia, quanto de dano)
                    │
MoveInstruction ────┤ 1. espera o golpe ANTERIOR terminar (future.isDone)
                    │ 2. mensagem "X usou Y em Z" no chat
                    │ 3. sabe de antemão: errou? desmaiou? acertou? quantos golpes? (q.missed, q.target_fainted…)
                    │ 4. roda a linha do tempo do golpe; ela começa com add_holds ["effects"]
                    │ 5. a batalha PARA enquanto "effects" estiver segurado
DamageInstruction ──┤ 6. quando a linha do tempo faz remove_holds: barra de vida desce + "recoil" no alvo
                    │ 7. espera o resto da linha do tempo (a pausa final, ~1,8 s)
FaintInstruction ───┘ 8. se desmaiou: animação "faint", 2,5 s, e só então vida = 0 e a mensagem
```

**O que isso ensina:**

- **O resultado é calculado antes e encenado depois.** Como o servidor já sabe se o golpe errou ou derrubou, a
  linha do tempo pode trocar o final: `q.missed(...) == false` decide se a partícula e o `recoil` aparecem no alvo.
- **A barra de vida obedece à encenação.** O efeito "segura" a batalha, e a interface só atualiza quando ele
  "solta".
- **Cada golpe espera o anterior.** Nunca há dois golpes encavalados.

---

## 2. A linha do tempo de um golpe (139 golpes medidos)

**Quadros usados:**

| quadro | quantas vezes | o que faz |
|---|---|---|
| `pause` | 425 | espera (s) |
| `entity_particles` | 417 | partícula num **locator** do modelo (`target`, `special`, `root`, `middle`, `top`, `hand_primary`, `mouth`…) |
| `animation` | 166 | toca a 1ª animação da lista que o modelo tiver; `delay` segura a linha do tempo |
| `add_holds` / `remove_holds` | 155 / 156 | segura e solta a batalha (barra de vida) |
| `entity_molang` / `molang` | 147 / 52 | som (`q.sound`), animação extra (`q.play_animation`), condições |
| `sequence` | 29 | grupo de quadros em ordem |
| `entity_sound` | 17 | som direto |
| `move_to_target` / `return_to_position` | 1 / 1 | **andar até o alvo e voltar** (só no "oldscratch": quase ninguém usa) |

**Tempos** (segundos desde o início do golpe):

| momento | p10 | mediana | p90 |
|---|---|---|---|
| a animação do corpo começa | 0 | **0** | 0 |
| impacto no alvo (1ª partícula, som ou `recoil` no alvo) | 1,05 | **1,49** | 2,14 |
| a barra de vida desce (`remove_holds`) | 1,20 | **1,93** | 3,10 |
| pausa depois de soltar | — | **1,80** | 1,91 |
| total do golpe | 2,87 | **3,59** | 4,85 |

**Impactos:** 123 de 139 golpes têm 1 só impacto, e o `recoil` do alvo vem da instrução de dano. 16 golpes chamam
`recoil` na própria linha do tempo, 4 deles com vários impactos (ex.: Close Combat, 3 trancos em 1,6 / 2,4 / 3,1 s).

### Exemplos (tempos em segundos)

| golpe | evento | quando (s) |
|---|---|---|
| **Ember** (especial, à distância) | animação `[ember, fire, spray, special]` | 0 |
| | brasa sai da boca (`special`) e som | 1,25 |
| | brasa acerta o alvo, som, barra desce | 1,75 |
| | fim | 3,55 |
| **Tackle** (físico de contato) | animação `[tackle, charge, blunt, physical]` | 0 |
| | faíscas no alvo, barra desce | 1,25 |
| | fim | 3,05 |
| **Flamethrower** (especial forte) | jato sai | 1,25 |
| | explosão no alvo e `recoil` | 1,5 |
| | 2ª explosão, som, barra desce | 2,15 |
| | fim | 4,05 |
| **Bulldoze** (tremor, Terra) | som | 0,2 |
| | rachadura no chão do alvo | 0,4 |
| | 2ª animação e som no alvo | 0,65 |
| | barra desce | 1,4 |
| | fim | 3,0 |
| **Golpe genérico** (sem arquivo próprio) | animação `[nome do golpe, categoria]` | 0 |
| | partícula `impact_<tipo>` no alvo | 1,2 |
| | barra desce | 1,3 |
| | fim | 3,3 |

---

## 3. A cadeia de reserva das animações

Tamanho da lista: 3 nomes (62 golpes), 2 nomes (36), 4 nomes (32), 1 nome (7). O último da lista é `special` (59),
`physical` (41), `status` (24) ou `cry` (8).

**Cadeias mais comuns:**

| cadeia | golpes |
|---|---|
| golpe → special | 15 |
| golpe → spray → special | 10 |
| golpe → status | 10 |
| golpe → bite → fang → physical | 8 |
| golpe → grass → special | 6 |
| golpe → punch → physical | 5 |
| golpe → electric → special | 4 |
| golpe → powder → status → cry | 4 |
| golpe → beam → special | 3 |
| golpe → fire → special | 3 |
| golpe → tackle → blunt → physical | 3 |

**Na prática:** quase todo modelo tem só `physical`, `special` e `status`. Os nomes do meio da cadeia (`punch`,
`bite`, `spray`, `beam`) são ganchos para modelos que queiram uma animação melhor para uma família de golpes.

---

## 4. As animações de batalha, medidas

**Como foi medido:**

- **"Corpo":** é o osso de tronco com mais deslocamento.
- **Pico:** é a fração do tempo em que o deslocamento é máximo.
- **Preparação:** existe quando, antes do pico, o corpo vai no sentido CONTRÁRIO (pelo menos 25% da amplitude).
- **Unidades:** as distâncias são em unidades do modelo (1/16 de bloco), antes da escala da espécie.

**Duração, ossos e movimento:**

| animação | duração | ossos | para a frente (z−) | para trás (z+) | sobe / desce |
|---|---|---|---|---|---|
| `physical` (golpe físico) | **3 s** | 30 | **10,9** (p90 29) | 2,4 (preparação) | +3,9 / −1,0 |
| `special` (golpe especial) | **3 s** | 30 | 1,0 (p90 8) | 2,0 | +1,9 / −0,7 |
| `status` (golpe de efeito) | **3 s** | 30 | ~0 | ~0 | **+2,7** / −0,9 |
| `recoil` (apanhou) | **1,25 s** | 14 | — | **0,8** (p90 4,7) | ~0 |
| `faint` (desmaio) | **3 s** | 24 | 1,2 | 2,7 | +2,0 / **−3,2** (p10 −13,5) |
| `cry` (grito) | **1,5 s** | 5 | — | — | +0,2 / −0,2 |
| `battle_cry` (grito ao entrar) | **3 s** | 26 | — | — | **+2,7** / −0,9 |
| `battle_idle` (parada de briga) | 4 s (ciclo de 2) | 27 | — | — | ±0,15 |

**Quando as coisas acontecem:**

| animação | pico (fração do tempo) | com preparação | volta ao repouso | giro do tronco (mediana / p90) |
|---|---|---|---|---|
| `physical` | **0,40** (0,31–0,46) | 31% (preparação em 0,28) | 0,73 | **41°** / 131° |
| `special` | 0,42 (0,33–0,51) | 23% (em 0,23) | 0,78 | 27° / 80° |
| `status` | 0,42 | 23% | 0,64 | 21° / 92° |
| `recoil` | **0,08** | 3% | **0,40** | 10° / 28° |
| `faint` | 0,57 | 19% | **não volta** | **42°** / 187° |
| `cry` | 0,23 | 28% | 0,63 | 7° / 20° |
| `battle_cry` | 0,42 | 26% | 0,65 | 19° / 85° |
| `battle_idle` | — | — | — | 2° / 10° |

**Partes que se mexem (fração das animações):**

| animação | partes |
|---|---|
| `physical` | tronco 100%, perna 70%, braço 66%, pálpebra 66%, cabeça 65%, olho 65%, boca 63%, cauda 50% |
| `special` | tronco 100%, **boca 77%**, perna 75%, pálpebra 71%, cabeça 68%, olho 65% |
| `recoil` | tronco 94%, **pálpebra 77%** (cara de dor), cabeça 65%, boca 51% |
| `cry` | **boca 66%**, cabeça 55%, tronco 48%, pescoço 29% |

**Interpolação:** as animações de batalha usam quadros-chave à mão (quase nunca fórmula), e **47–56% desses quadros são
`catmullrom`** (curva suave entre os quadros, não linear).

### O que se vê nos quadros do Blaziken

Imagem só na máquina do dono: `_rascunho_claude/estudo3/blaziken_batalha.png`.

- **`physical` (3 s):**

  | tempo | o que o Blaziken faz |
  |---|---|
  | 0,3 s | agacha fundo (preparação) |
  | 0,75–1,05 s | salta alto, girando |
  | 1,26 s | chuta para baixo, com as chamas das pernas (impacto) |
  | 1,5–1,95 s | aterrissa baixo e encolhido |
  | 2,7 s | volta a ficar de pé |

- **`special` (3 s):** torce o tronco e junta força até ~1,05 s, solta o fogo em 1,26 s com o corpo projetado, fica
  baixo até 1,95 s e volta.
- **`battle_cry` (3 s):** levanta o tronco, abre os braços e explode em chamas no chão em 1,26 s.
- **`recoil`:** mexe pouco e rápido (cabeça, pálpebra, tronco). No jogo ele soma por cima da `battle_idle`.

---

## 5. Mistura com a parada (curvas)

`client/render/models/blockbench/wavefunction/WaveFunction.kt` e `PosableModel.kt`:

```
intensidade da parada = 1 − curva(t / duração)
```

| curva | forma | quem usa |
|---|---|---|
| `symmetrical_wide` | entra em **seno** nos primeiros 20%, fica em 1 até 80% e sai em seno | `physical` 91, `status` 88, `special` 82 |
| `symmetrical` | entra **reta** nos primeiros 10%, fica em 1 até 90% e sai reta | `physical` 23, `special` 20, `status` 16 |
| `one` | 1 o tempo todo (a parada some de vez) | **`faint` 131** |
| (stateful) | toca por cima, sem apagar a parada | **`cry` 605, `recoil` 211** |

**Leitura:**

- **Golpes** apagam a parada com entrada e saída suaves.
- **Grito e tranco** somam por cima da parada (o corpo continua respirando).
- **Desmaio** apaga tudo.
- **Rótulo `look`:** em alguns modelos (Squirtle, Wartortle, Cufant, Copperajah) o golpe declara `'look'` como
  rótulo que continua, e a cabeça segue o alvo durante o golpe.

---

## 6. Poses de batalha e "vida" no meio da luta

- **`battle-standing`** em 353 posers (mais `battle-idle`, `battle-sleep`, `battle-flying` e `water-battle-standing`).
  Na batalha, a pose troca `ground_idle` por `battle_idle`.
- **Transição entre poses (`transformTicks`):** 10 ticks (163 posers, o padrão), 5 ticks (100), 2–3 ticks (39).
- **Quirks na batalha:** `blink` (414), `blink2` e `blink3`, mais quirks de boca, nadadeira e batalha. **O piscar
  nunca para.**
- **Grito:** em batalha, `cry` é trocado por `battle_cry` (148 posers). O grito ao entrar é a "apresentação" do
  lutador.
- **Desmaio por pose:** 7 posers têm `faint` próprio na pose de batalha.

---

## 7. Partículas: de onde saem

**Locais mais usados:**

| locator | usos | o que é |
|---|---|---|
| `target` | 257 | no alvo |
| `special` | 72 | ponto de onde sai o golpe especial, geralmente a boca |
| `root` | 70 | no chão, sob o lutador |
| `middle` | 43 | meio do corpo |
| `top` | 11 | acima da cabeça |
| `hand_primary` / `hand` | 10 / 5 | mão |
| `mouth` | 8 | boca |
| `special_attack` / `physical` | 7 / 5 | pontos próprios dos golpes |

**Como funciona:** cada modelo tem ossos vazios (`locator_*`) nesses pontos, e a linha do tempo diz "brasa da
`special` para o `target`". Assim a mesma linha do tempo serve para qualquer criatura, porque cada modelo diz onde
fica a sua boca.

---

## 8. A nossa Rinha hoje × o Cobblemon

Lido em `galetocraft/src/main/java/br/galetocraft/rinha/Rinha.java`.

| | Cobblemon | Rinha do Galetocraft hoje |
|---|---|---|
| ritmo | linha do tempo por golpe (~3,6 s), a batalha espera o efeito | passos fixos de **14 ticks (0,7 s)** por mensagem |
| ataque | animação de 3 s com preparação, bote, impacto e volta | a entidade inteira **desliza 0,9 bloco** e volta em 8 ticks (0,4 s), sem mexer os ossos |
| impacto | partícula e som no alvo, sincronizados com o pico | partículas do Minecraft (chama, faísca, nuvem) no passo da mensagem |
| quem apanha | `recoil` (tranco 0,8 u, pálpebra de dor) | o **piscar vermelho** de dano do Minecraft |
| barra de vida | desce no impacto (quando o efeito solta) | desce no passo da mensagem |
| desmaio | `faint` de 3 s, depois some; a vida vai a zero depois | nuvem de fumaça (`POOF`) |
| parada de briga | `battle_idle` (ciclo de 2 s, mais amplitude) | a mesma `idle` de passeio |
| grito ao entrar | `battle_cry` de 3 s | nenhum |
| reserva | `[golpe] → [forma] → [tipo] → [categoria]` | — |
| olhar | a cabeça segue o alvo | o Java vira o corpo inteiro para o adversário |

**O que já está bom:** a fila de passos com espera (`Passo` com `espera`) já é uma linha do tempo. Falta ela carregar
animação, impacto e barra de vida no momento certo.

---

## 9. Receita para o Galetocraft

### 9.1 Animações por galeto (no `.animation.json`, com GeckoLib)

| nome | duração | estrutura (fração do tempo) | partes |
|---|---|---|---|
| `animation.<id>.briga` | laço de 2 s | igual à `idle`, com amplitude 1,5–2× e corpo 5° para a frente | todas as do `idle` |
| `animation.<id>.golpe_fisico` | **3 s** | 0–0,3 prepara (recua 2 u, agacha); 0,3–0,4 bote (avança 10–15 u, tronco −30 a −40°); **impacto em 0,4 (1,2 s)**; 0,5–0,75 volta; 0,75–1 assenta | tronco, pernas, cabeça, pálpebra brava, bico aberto, cauda atrasada |
| `animation.<id>.golpe_especial` | **3 s** | 0–0,35 junta força (torce, sobe 2 u); **solta em 0,42 (1,25 s)** com o bico aberto 18°; volta até 0,78 | tronco, **bico**, cabeça, pálpebra; partícula no `ponto_bico` |
| `animation.<id>.golpe_status` | 3 s | sobe 2–3 u e abre o peito ou as asas no meio | tronco, asas, crista |
| `animation.<id>.dor` | **1,25 s** | tranco para trás 1 u e cabeça para trás 10° **em 0,1 s**, pálpebra de dor; volta até 0,5 s | tronco, cabeça, pálpebra |
| `animation.<id>.desmaio` | **3 s** | cambaleia e cai até 0,6 (desce 3–13 u, gira ~40°); **fica no chão** | tudo |
| `animation.<id>.grito` | 1,5 s | bico abre (maxila 18°) e cabeça +7,5° em 0,25; volta até 0,65 | maxila, cabeça, crista |
| `animation.<id>.entrada` | 3 s | grito de apresentação: sobe o peito, abre asas e crista, bate o pé | tudo |

**Regras para as animações:**

- **Quadros-chave à mão** com `catmullrom` (não fórmula) para os eventos. Fórmula só nos laços (`idle`, `briga`).
- **Pés no chão** em todas, com o mesmo `planta()` do andar. O desmaio é o único que deita o corpo.
- **Ossos necessários** (estudo 2, §2.5):
  - pescoço, maxila e pálpebras (incluindo a de dor ou a brava);
  - ossos vazios `ponto_bico`, `ponto_peito` e `ponto_chao`.

### 9.2 Linha do tempo por golpe (dados, um arquivo por golpe ou por família)

O formato vem do Cobblemon, mas no NOSSO vocabulário e lido pela `Rinha` (servidor):

```json
{ "linha": [
  {"anim": ["chama_de_crista", "fogo", "especial"]},
  {"espera": 1.25},
  {"particula": "chama", "de": "ponto_bico", "para": "alvo"}, {"som": "fogo"},
  {"espera": 0.4},
  {"particula": "explosao", "em": "alvo", "se": "acertou"}, {"dor": "alvo", "se": "acertou"},
  {"vida": true},
  {"espera": 1.6}
]}
```

- **`vida`:** é o "solta": só aí a tela recebe a barra nova e o número de dano.
- **`se: acertou`:** a Rinha já sabe o resultado antes de encenar.
- **Reserva:** a lista `anim` vai do golpe, à família, ao elemento e à categoria. Um galeto com só `golpe_fisico`,
  `golpe_especial` e `golpe_status` já luta qualquer golpe.
- **Golpe sem arquivo:** usa a linha genérica do Cobblemon. Animação da categoria; em 1,2 s, partícula do elemento
  no alvo; em 1,3 s, vida; em 3,3 s, fim.
- **Acelerar** (o clique que já existe): divide as esperas, mas nunca pula o "vida".

### 9.3 Como ligar no código (GeckoLib 5)

- **Controladores:**
  - um controlador `corpo` com `idle`, `walk` e `briga` (a briga quando o galeto estiver numa Rinha);
  - um controlador `acao` com animações disparáveis (`triggerableAnim`) para golpes, dor, desmaio, grito e entrada.
  - O servidor chama `triggerAnim("acao", "golpe_fisico")` no quadro `anim` da linha do tempo.
- **Transição:** `transitionLength` de 5–10 ticks no controlador `corpo`, o equivalente aos `transformTicks`.
- **A checar no jogo:** a mistura (o golpe apagando a parada) depende de como o GeckoLib junta dois controladores no
  mesmo osso. A curva suave do Cobblemon pode ser imitada com quadros de entrada e saída no próprio golpe.
- **Investida:** o deslize de 0,9 bloco da entidade pode continuar por baixo do `golpe_fisico` (o osso faz o bote
  curto e a entidade faz a distância), sincronizado com o impacto em 1,2 s em vez dos 0,4 s de hoje.
- **Olhar:** um osso `cabeca_olhar` girado pelo Java na direção do adversário, sem brigar com a animação (estudo 2,
  §2.4).

### 9.4 Ordem de implementação (do maior ganho ao menor custo)

1. **Ritmo:** a linha do tempo da Rinha passa a ter o impacto e a "vida" no momento certo (~1,2–1,5 s depois do
   anúncio), com pausa de ~1,8 s antes do próximo golpe. **Só Java, vale para todos os galetos.**
2. **`dor` e `briga`** nos 3 aprovados: animação curta e laço; o resto do combate já ganha vida.
3. **`golpe_fisico` e `golpe_especial`** nos 3 aprovados, com `ponto_bico` para as partículas.
4. **`desmaio`**, com a vida indo a zero depois da animação.
5. **`entrada` e `grito`**; linhas do tempo próprias para os golpes-assinatura de cada espécie.
6. Partículas próprias por elemento (Chamusca, Choque...) em vez das do Minecraft.

---

## 10. Limites desta medição

- **"Corpo":** é o osso de tronco que mais se desloca. Em criaturas sem esse nome (cobras, peixes) a medida cai em
  outro osso ou fica de fora.
- **Tempos da linha do tempo:** foram simulados somando pausas e `delay`. Andar até o alvo conta 1 s fixo (é usado
  em 1 golpe só).
- **Interpolação:** os quadros-chave foram interpolados em linha reta na amostragem. As curvas `catmullrom` do jogo são
  mais suaves, mas o pico e as fases ficam no mesmo lugar.
- **Mistura de dois controladores do GeckoLib:** não foi testada. Precisa de um teste no jogo antes de definir a
  receita final.
