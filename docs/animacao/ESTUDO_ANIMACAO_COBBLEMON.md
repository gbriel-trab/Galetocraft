# Estudo: como o Cobblemon anima (e como o Galetocraft faz igual)

Este estudo foi feito lendo o código-fonte do Cobblemon (gitlab.com/cable-mc/cobblemon) e **medindo as 1.010
animações reais** que vêm com ele (todas as espécies), além do código do GeckoLib 5.4.5, que é o que roda as
animações no nosso mod. Os números aqui não são "de cabeça": saíram de um leitor de Molang/keyframes
(`ferramentas/animacao/bedrock.py`) que amostra cada animação quadro a quadro.

A divisão de trabalho daqui para a frente: **o GPT Astra faz os modelos 3D** seguindo o
[contrato de rig](CONTRATO_RIG.md), e **as animações são geradas e afinadas** com a ferramenta de
`ferramentas/animacao/`, no padrão descrito aqui.

Os efeitos elementais (fogo, raio, água, impactos, estados) estão no
[estudo de efeitos](ESTUDO_EFEITOS_ELEMENTAIS.md).

---

## 1. A arquitetura do Cobblemon

O Cobblemon usa o formato de animação do Bedrock (o mesmo `.animation.json` do Blockbench e do GeckoLib), mas quem
decide **qual** animação toca é um arquivo à parte, o *poser* (`bedrock/pokemon/posers/<espécie>.json`).

### 1.1 Poses

O poser lista **poses**. Cada pose é um "estado de corpo" com:

| Campo | O que faz |
|---|---|
| `poseTypes` | quando vale: `STAND`, `WALK`, `SLEEP`, `HOVER`, `FLY`, `FLOAT`, `SWIM`, `SHOULDER_LEFT/RIGHT`, `PORTRAIT`, `PROFILE` |
| `isBattle` | `true` só em batalha, `false` só fora, ausente = os dois |
| `condition` | Molang extra, ex.: `q.is_sprinting` (correr é uma pose WALK com condição) |
| `animations` | lista de laços tocando **juntos**: `q.bedrock('torchic','ground_idle')`, `q.look('head')`, `q.pitch_tilt('body')`… |
| `quirks` | manias que tocam de vez em quando: `q.bedrock_quirk('torchic','blink')` (padrão: a cada 8 a 30 s) |
| `transformedParts` | liga/desliga ossos: o Talonflame troca `wing_closed` por `wing_open` quando voa |
| `transformTicks` | tempo de mistura ao entrar na pose (padrão 10 ticks = 0,5 s) |

A pose do momento é escolhida pelo estado da criatura (andando? voando? dormindo? em batalha?). Ao trocar de pose,
o Cobblemon mistura as duas por uma curva senoidal (PoseTransitionAnimation), nunca corta seco.

### 1.2 Animações "primárias": golpes, grito, dano

Por cima da pose tocam as **primárias**, declaradas no topo do poser:

```
"cry":      q.bedrock_stateful('torchic', 'cry')
"physical": q.bedrock_primary('torchic', 'physical', q.curve('symmetrical_wide'))
"special":  q.bedrock_primary('torchic', 'special',  q.curve('symmetrical_wide'))
"status":   q.bedrock_primary('torchic', 'status',   q.curve('symmetrical_wide'))
"recoil":   q.bedrock_stateful('torchic', 'recoil')
```

A primária não substitui a pose: ela **mistura** com uma *curva de intensidade*. Com `symmetrical_wide`, nos
primeiros 20% da animação a intensidade sobe por uma senoide de 0 a 1, fica em 1, e nos últimos 20% desce de novo.
Pose × (1 − intensidade) + golpe × intensidade. Por isso o golpe nunca "pula": entra e sai macio, e o corpo continua
respirando por baixo.

**No Galetocraft** isso vira o controlador **aditivo** `acao` (seção 7): o golpe é escrito como *diferença* em
relação à pose e somado a ela; como toda ação começa e termina em zero, a entrada e a saída ficam macias do mesmo jeito.

### 1.3 Olhar

`q.look('head')` gira a cabeça para onde a criatura olha (padrões: até 70° para baixo, 45° para cima, 45° para os
lados). Muitos modelos separam `head_ai` (o osso que o olhar gira) de `head_angle` (filho, onde ficam os
keyframes), para o olhar não brigar com a animação. **No Galetocraft** o olhar é somado depois das animações, no
renderer, e dividido entre pescoço (35%) e cabeça (65%), o que dá o mesmo efeito sem precisar do osso extra.

### 1.4 O que o Cobblemon quase nunca usa

Existem animações procedurais em código (BipedWalk, QuadrupedWalk, WingFlapIdle), mas as espécies novas usam
quase só **animações de arquivo**. O padrão de qualidade está nos `.animation.json`, e é isso que copiamos.

---

## 2. O conjunto de animações (medido nas 1.010)

| Animação | Quantas espécies têm | Duração típica (mediana) | Como é feita |
|---|---:|---:|---|
| `ground_idle` | 962 | 4 s | Molang (651 de 962): senoides |
| `blink` | 927 | 0,1667 s | keyframes de posição da pálpebra |
| `cry` | 843 | 1,5 s | keyframes catmullrom |
| `ground_walk` | 618 | 1,5 s | Molang (607 de 618) + keyframes nas pernas |
| `sleep` | 572 | 4 s | Molang lento |
| `battle_idle` | 454 | 3 s | Molang |
| `ground_run` | 237 | 0,75 s | Molang rápido |
| `recoil` (dano) | 236 | 1,25 s | keyframes: tranco seco + volta |
| `faint` (desmaio) | 232 | 3 s | keyframes, termina parado |
| `physical` / `special` / `status` | 121 / 111 / 112 | 3 s | keyframes catmullrom |
| `air_idle` / `air_fly` | 125 / 116 | 2 s | Molang + keyframes nas asas |
| `water_idle` / `water_swim` | — | 4 s | Molang |
| manias (`idle_quirk`, `look_quirk`) | — | 3,6–4 s | keyframes |
| expressões (`happy`, `sad`, `angry`, `hurt`) | — | — | ossos de expressão escondidos |

Duas famílias, duas técnicas: **laços** (idle, andar, correr, dormir, voar) são feitos com **ondas Molang**;
**ações** (grito, golpes, dano, desmaio) são feitas com **keyframes catmullrom**.

---

## 3. Técnica dos laços: ondas Molang

Quase todo laço do Cobblemon é uma soma de senoides:

```
"rotation": ["-7.5+math.sin(q.anim_time*90-30)*2", 0, 0]
              base   onda   velocidade  fase  amplitude
```

- `math.sin` do Molang usa **graus**. `q.anim_time*90` dá uma volta (360°) a cada **4 s**; `*180` a cada 2 s; `*360`
  a cada 1 s. Para o laço fechar sem emenda, a duração da animação tem de ser múltipla do período de todas as ondas
  (`animation_length` = mínimo múltiplo comum).
- **Fase em cascata**: as partes seguem umas às outras. No Blaziken parado: corpo `sin(90t−30)`, peito
  `sin(90t−60)`, e a cauda em três segmentos com fases −30, −60, −90 (cada segmento atrasa 30°). É isso que dá a
  sensação de peso e de "chicote" (sobreposição de ação / follow-through) sem um keyframe sequer.
- **Respiração**: corpo desce e sobe 0,2–0,4 px, peito gira ±2°, cabeça compensa (gira ao contrário) para o olhar
  ficar parado no ar.
- **Molang dentro de keyframe**: um keyframe pode ter expressão. O grito do Torchic segura o bico aberto com vibrato:
  `"70+math.sin(q.anim_time*90*20)*5"` (bico a 70°, tremendo ±5° a 5 Hz).

Exemplos medidos:

| Espécie / laço | O que acontece |
|---|---|
| Blaziken `ground_idle` (4 s) | corpo y `−2,25+sin(90t−30)·0,2`; peito x `−7,5+sin·2`; cauda em cadeia ±3,5° com fases −30/−60/−90 |
| Blaziken `ground_walk` (1 s) | pernas por keyframes catmullrom com posição (o pé sobe até 2 px e avança); "joelho" e pé rolam; corpo com onda de 1 volta por ciclo (balanço lateral ±10–15°) e 2 voltas (sobe-desce a cada passo); cabeça compensa |
| Blaziken `ground_run` (0,5 s) | corpo y `−7,5+cos(90·16t)·4` (baixo e quicando), tronco gira ±35°, cabeça −32,5° para a frente para compensar a inclinação |
| Pidgey `ground_walk` (0,75 s) | **cabeça de pombo/galo**: `head.rotation.x = −cos(t·90·16/3·2)·18` com posição z: a cabeça segura parada e lança para a frente a cada passo; dedos enrolam no balanço |
| Fletchling `ground_walk` (0,5 s) | **saltitar**: o corpo vai e volta (z ±2,5) e sobe 2 px: ave pequena não anda, pula |
| Talonflame `air_idle` (2 s) | 2 batidas por ciclo; corpo y `−cos(90·4t−20)·3`; tronco −42,5° (quase em pé); asa com keyframes de −63° a +60° e cada segmento atrasado |
| Talonflame `air_fly` (1 s) | corpo deitado 40°, pescoço −50, cabeça −32,5 (olhar para a frente), pernas recolhidas 47,5° |
| Talonflame `air_glide` (4 s) | asas abertas paradas, só uma onda pequena |
| Pidgeot `battle_idle` (4 s) | corpo virado −35° (de lado para o inimigo), respiração lenta e funda |

---

## 4. Técnica das ações: keyframes com intenção

As ações seguem os princípios clássicos de animação, todos visíveis nos arquivos:

1. **Antecipação**: antes de golpear, recua (o Torchic agacha antes do pulo).
2. **Golpe rápido**: 2–3 ticks (0,1–0,15 s) do recuo ao impacto.
3. **Sobra (overshoot)**: passa do ponto e volta.
4. **Volta amortecida**: catmullrom até o zero, com um ou dois rebotes pequenos.
5. **Squash & stretch**: o Torchic estica as pernas a 1,4× no pulo e o corpo achata (0,94) e estica (1,2) no status.
6. **Degraus** (`pre`/`post`): mudança instantânea num keyframe. O recoil do Torchic estala em 0,0417 s (1 tick)
   para tronco −12,4°, cabeça 20°, bico 62,5°, e só então volta suave.

Medidas de referência (Torchic): `physical` 3 s (pulo e chute, corpo sobe 24 px); `special` 3 s (estocada à frente
de 10 px, bico aberto a 62,5° segurando, tremor `sin(90·12t)·5`); `status` 3 s (gira 360° e achata/estica);
`cry` 1,5 s (bico a 45° e depois 70° com vibrato, a mandíbula também desliza 0,44 px); `recoil` 1,5 s (estalo + volta).
Bulbasaur `faint` 3 s: degraus nas pálpebras (fecha, abre, fecha de vez) e o corpo cai de lado.

### Piscar e expressões
O `blink` do Cobblemon dura **0,1667 s** e não gira nada: a pálpebra é um cubo escondido **0,09 px atrás** da
superfície do olho; o piscar o **move 0,1 px para a frente** (passa a ficar 0,01 na frente e cobre o olho) por
0,125 s e volta. O mesmo truque serve para expressões: `eyelid_happy`, `eyelid_hurt`, `eye_emote` ficam escondidos
e aparecem quando uma animação os empurra 0,1 px.

### Bico
A mandíbula (`jaw`) é um osso com o pivô **na dobra do bico**. Abrir = girar em X (40–90° no grito).
No Talonflame: `head > face > mouth > beak / jaw`.

---

## 5. Rig das aves do Cobblemon

Torchic (galinha bebê): `torchic (raiz) > body > torso > head > eyes > eye_left/right > eyelid_left/right`,
`jaw` no pivô do bico, crista em cadeia, penugem, pernas sob o corpo com `foot > toes`.

Talonflame (ave de rapina): `body > torso > torso2 > neck > head > head_ai > head_angle > face > mouth > beak/jaw`,
olhos e pálpebras (+ `eyelid_happy`, `eyelid_hurt`, `eye_emote`), **duas asas por lado** — `wing_open_left` com 5
segmentos (`wing_open_left2…5`, cada um com penas) e `wing_closed_left` com 4 — trocadas pela pose, e
`legs > leg > leg2 > leg3 > foot > toes > claws`. *Locators* marcam boca, asas, pés e assento.

O que isso ensina, e virou o nosso [contrato](CONTRATO_RIG.md):
- tudo o que mexe é um osso próprio com o **pivô na junta**;
- olho, pálpebra e bico inferior são ossos separados;
- asa com segmentos (a ponta precisa atrasar);
- perna com coxa, "joelho" (tarso) e pé.

---

## 6. Sinais e lados (o que confunde todo mundo)

Convenção do **arquivo** (`.animation.json` e `.geo.json`), a mesma do Cobblemon e do Blockbench exportado:

| Eixo | + significa |
|---|---|
| rotação X | inclina para a **frente/baixo**: a cabeça acena; a perna leva o pé para **trás**; o bico inferior **abre** |
| rotação Y | gira para a **direita** do bicho |
| rotação Z | rola o topo para a **esquerda** do bicho: a asa esquerda desce, a direita sobe |
| posição X | **esquerda** do bicho |
| posição Y | cima |
| posição Z | **trás** (a frente é −Z) |

- No `.geo.json`, **x > 0 é o lado ESQUERDO** do bicho (o lado direito da tela quando ele olha para você).
- Movimento simétrico (as duas asas batendo juntas): X igual, **Y e Z com o sinal trocado** do outro lado.
- O Blockbench mostra o X do modelo invertido em relação ao arquivo; o lado esquerdo aparece em X negativo lá dentro.
- A ferramenta descobre o lado de cada osso pela **posição do pivô**, não pelo nome, então um modelo com sufixos
  trocados ainda anima certo; mas o contrato pede o sufixo certo (`_e` esquerda, `_d` direita).

---

## 7. Do Cobblemon para o GeckoLib 5.4.5 (o nosso mod)

O GeckoLib lê o mesmo `.animation.json`. O que muda é quem escolhe a animação: em vez do poser, o Java
(`GaloEntity`) com três **controladores**, aplicados em ordem:

| Controlador | Papel no Cobblemon | No Galetocraft |
|---|---|---|
| `movimento` | a pose | `ground_idle`, `ground_walk`, `ground_run`, `battle_idle` (com alvo) ou `sleep` (dormindo à noite); transição de 6 ticks |
| `piscar` | quirk `blink` | `blink` a cada 2–8 s, 1 em 6 é piscada dupla; não pisca dormindo nem desmaiado |
| `acao` (**aditivo**) | primárias e quirks | `cry`, `physical`, `special`, `status`, `recoil`, `faint` (segura o último quadro), manias |

Quando cada ação toca (servidor, sincronizado com quem vê):
- **acertou um golpe** → `physical` (a cada 4 golpes, `special`);
- **arrumou um alvo** → `status` (se exibe antes de partir);
- **som ambiente** → metade das vezes, o `cry` inteiro (só parado e sem alvo);
- **levou dano** → `recoil` (prioridade maior: corta golpe e canto, nunca o desmaio);
- **morreu** → `faint`; a morte dura 40 ticks em vez de 20 e o corpo não tomba de lado sozinho (a animação faz a queda);
- **parado à toa** → uma mania a cada 8–30 s (`quirk_ciscar`, `quirk_sacudir`, `quirk_olhar`), igual aos quirks.

### 7.1 Armadilhas do GeckoLib 5.4.5 (conferidas no código)

1. **Controlador comum sobrescreve tudo**: para cada osso que a animação toca, ele define os três canais (rotação,
   posição, escala); o canal que a animação não tem vira zero. Por isso as ações vão num controlador **aditivo**.
2. **Bug do aditivo**: a rotação aditiva é calculada como `valor + atual − rotação_de_repouso_do_osso`. Em osso com
   rotação de repouso o golpe sai torto. O gerador compensa somando a rotação de repouso às chaves; e o contrato
   pede **repouso zero** nos ossos que animam.
3. **Animação disparada trava o controlador**: depois de um `triggerAnim`, o controlador só volta a consultar o
   handler se tiver `receiveTriggeredAnimations()`. O `piscar` precisa disso, senão pisca uma vez só.
4. **Olhar**: o `adjustModelBonesForRender` roda **depois** dos controladores; é lá que somamos o olhar.

### 7.2 Passo que não patina (medido no bytecode do Minecraft 1.21.11)

A velocidade real de um mob no chão **não** é proporcional ao atributo: `Mob.setSpeed(s)` também faz `zza = s`, e a
aceleração por tick é `s × zza × 0,98` com atrito 0,6 × 0,91. Resultado:

```
v (blocos/s) = 43,17 × s²        s = atributo MOVEMENT_SPEED × modificador do objetivo
passear (0,8): atributo 0,27 → 2,0 blocos/s        perseguir (1,2): → 4,5 blocos/s
```

O gerador escolhe a amplitude da perna e a duração do ciclo para que **2 passos = distância andada no ciclo** nessa
velocidade. No jogo, a `GaloEntity` lê a velocidade real (`walkAnimation.speed() × 5` blocos/s, que o jogo já
suaviza) e acelera ou desacelera a animação (0,5× a 1,8×). Pernas curtas abrem mais a passada (até 36°) antes de o
ciclo ficar frenético; aves pequenas e muito rápidas **saltitam** (como o Fletchling).

---

## 8. Receitas do galo (o arquétipo do Galetocraft)

O gerador (`ferramentas/animacao/galo.py`) monta as animações abaixo a partir do rig de cada modelo. Durações e
amplitudes escalam com o tamanho (altura do modelo), o peso e a energia de cada espécie.

| Animação | Receita |
|---|---|
| `ground_idle` (≈3,5–4,5 s) | respiração: corpo e pernas descem juntos (as pernas são raízes, não abre vão), peito estufa, pescoço e cabeça vivos com a cabeça compensando o corpo; asas, cauda e cadeias em onda lenta com fase em cascata |
| `ground_walk` | pé plano no chão durante o apoio (coxa em ritmo constante, tarso cede no contato, pé contra-gira); balanço: tarso dobra, dedos pendem, a perna passa do ponto e assenta. **Contato com o chão resolvido pela geometria**: em cada chave a altura da perna é calculada para o ponto mais baixo (dedo, calcanhar) ficar exatamente no chão. O corpo segue o quadril mais baixo; pescoço faz o **vai-e-vem do galo** (lança a cabeça, segura enquanto o corpo avança, prepara); cauda e penas atrasadas |
| `ground_run` | passada longa com fase aérea, corpo inclinado 16°, cabeça esticada à frente e estável, **asas meio abertas batendo** para equilibrar (marca do galo correndo) |
| `battle_idle` (≈2 s) | agachado, inclinado, asas meio abertas, respiração rápida, peso trocando de perna |
| `sleep` (≈5 s) | senta: o corpo desce até a barriga encostar no chão (calculado), pernas dobradas para trás presas no quadril, cabeça recolhida no peito, olhos fechados, respiração funda |
| `blink` (0,1667 s) | igual ao Cobblemon: pálpebra 0,1 px para fora por 0,125 s |
| `cry` (2 s) | o canto do galo: bate as asas duas vezes, estufa (escala 1,05), estica o pescoço para o alto, abre o bico e segura a nota com vibrato (`38+sin(t·1800)·5`), assenta |
| `physical` (1–1,1 s) | **bicada**: recua (antecipação) → lança corpo e pescoço em 2 ticks → estala o bico → sobra → volta. **Esporão** (galos de briga): agacha, salta, chuta com as duas patas, aterrissa amortecendo |
| `special` (1,8 s) | concentra (agacha, asas abrindo, crista arrepiada, tremor a 6 Hz) → solta (estocada do pescoço, bico escancarado, tranco para trás) → sustenta com vibrato → volta |
| `status` (1,6 s) | exibição: estufa, abre as asas bem largas e bate duas vezes, cabeça para trás, crista sacode |
| `recoil` (0,7 s) | tranco para trás em 1 tick (olhos fecham, bico abre), rebote, volta amortecida |
| `faint` (2 s) | cambaleia, fecha os olhos (com uma reaberta), desaba de lado (rotação e altura calculadas para encostar no chão), quica, fica; as pernas seguem o corpo presas no quadril |
| `quirk_ciscar` (2,4 s) | cisca duas vezes com um pé e dá duas bicadas no chão |
| `quirk_sacudir` (1,3 s) | estufa e chacoalha as penas a 4 Hz (corpo, pescoço, cabeça e cauda em fases diferentes) |
| `quirk_olhar` (3 s) | olha para um lado inclinando a cabeça (ave mira de lado), pisca ao virar, olha para o outro |
| `air_idle` / `air_fly` / `air_glide` | só para quem voa: batida forte (sobe devagar, desce forte; o corpo sobe na descida da asa), corpo em pé pairando ou deitado voando, pés pendurados ou recolhidos, segmentos da asa atrasados |

---

## 9. Ferramentas (`ferramentas/animacao/`)

| Arquivo | Para quê |
|---|---|
| `bedrock.py` | lê `.animation.json` (Molang, keyframes, `pre`/`post`, catmullrom) e `.geo.json`; amostra qualquer animação em qualquer instante |
| `estilo.py` | mini-linguagem para escrever animação: `onda()` (senoide Molang que fecha o laço), `chaves()` (keyframes catmullrom/degrau), `espelhar()` (lado direito) |
| `rig.py` | descobre o papel de cada osso do modelo (corpo, pescoço, cabeça, bico, pálpebras, asas e segmentos, cadeias, pernas, tarso, pé) e o lado pelo pivô |
| `galo.py` | o arquétipo: gera o conjunto inteiro da seção 8 para qualquer rig |
| `gerar.py` | gera o `.animation.json` de uma espécie (perfil em `PERFIS`; velocidade lida do registro Java) |
| `previa_anim.py` | desenha o modelo animado (folha de quadros ou GIF a 20 qps, de lado, de frente, 3/4, de cima), com a linha do chão para conferir pé afundando ou flutuando; `--base ground_idle` mostra uma ação aditiva por cima do laço, como no jogo |
| `manequim.py` | galo de blocos com o rig completo do contrato, para testar e de exemplo |

Fluxo para cada modelo novo do GPT Astra:

```
# 1. conferir o rig (o que o detector achou e o que falta)
python ferramentas/animacao/gerar.py <id> --rig
# 2. gerar as animações direto no mod
python ferramentas/animacao/gerar.py <id>
# 3. revisar: andar de lado, golpes por cima do idle, voo de frente
python ferramentas/animacao/previa_anim.py <id> ground_walk --vista lado --quadros 8 --folha walk.png
python ferramentas/animacao/previa_anim.py <id> physical --base ground_idle --vista lado --quadros 8 --folha fisico.png
python ferramentas/animacao/previa_anim.py <id> ground_run --vista 3-4 --gif corrida.gif
```

### Checklist de qualidade (antes de aprovar uma espécie)
- [ ] os pés não afundam nem flutuam no andar e no correr (linha do chão na prévia);
- [ ] não abre vão entre corpo e perna em nenhum quadro;
- [ ] a cabeça fica estável no andar (vai-e-vem do galo) e no correr;
- [ ] cauda, penas e pontas de asa chegam **depois** do corpo;
- [ ] todo golpe tem antecipação, impacto rápido e volta amortecida;
- [ ] piscar cobre o olho inteiro e não aparece no repouso;
- [ ] bico abre no canto, nos golpes e no dano;
- [ ] laços fecham sem emenda (primeiro e último quadro iguais);
- [ ] o tamanho do movimento combina com o peso da espécie (colosso lento e amplo, pequeno rápido e curto).
