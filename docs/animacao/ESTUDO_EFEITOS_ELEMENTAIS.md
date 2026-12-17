# Estudo: como o Cobblemon faz os efeitos elementais (e como o Galetocraft vai fazer)

Continuação do [estudo de animação](ESTUDO_ANIMACAO_COBBLEMON.md). Aqui o assunto é o que aparece **em volta** da
criatura: o fogo que sai do bico, o raio, a água, o gelo, o impacto no alvo, a chama que fica acesa na cauda, o
queimado e o envenenado.

Feito lendo o código do Cobblemon (motor de partículas, roteiros dos golpes, pontos de ancoragem) e **medindo os
1.113 arquivos de partícula e os 138 roteiros de golpe** que vêm com ele. Os números saíram de scripts que leem os
arquivos. Nada foi copiado: o código do Cobblemon é MPL-2.0, mas as texturas e os arquivos de efeito são arte deles
(e o tema é propriedade da Nintendo). Copiamos **as técnicas**; a arte do Galetocraft é nossa.

---

## 1. As quatro camadas

| Camada | O que é | Onde fica no Cobblemon |
|---|---|---|
| **Roteiro do golpe** | sequência no tempo: anima o atacante → solta partícula na boca → toca som → espera a viagem → impacto no alvo → o alvo reage | `data/cobblemon/action_effects/moves/<golpe>.json` (138) |
| **Partícula** | o efeito em si: um emissor que solta dezenas ou centenas de "cartões" texturizados com cor, movimento e vida | `assets/cobblemon/bedrock/particles/**/*.particle.json` (1.113), formato **Snowstorm** do Bedrock |
| **Efeito de ambiente** | fumaça, chama, bolhas presas ao corpo enquanto a criatura vive | chaves `particle_effects` **dentro do `.animation.json`** da espécie |
| **Estado** | queimado, paralisado, envenenado, dormindo, confuso, apaixonado | `action_effects/statuses/*.json` + `particles/generic/ailments` |

As partículas são escritas no editor **Snowstorm** (snowstorm.app, de graça, roda no navegador, com prévia ao vivo),
o mesmo formato do Minecraft Bedrock. O Cobblemon tem um motor próprio em Kotlin que lê esse formato no Java Edition.

---

## 2. O roteiro do golpe

Um golpe é uma lista de passos executados em ordem; cada passo só começa quando o anterior termina.
O *Ember* (brasa), inteiro:

```
add_holds    "effects"                       ← segura a batalha até o efeito acabar
animation    ["ember","fire","spray","special"], delay 1,25 s
entity_particles  ember_actor   no ponto "special" (boca), mirando o ponto "target" do alvo
entity_molang     som move.ember.actor
pause        0,5 s                           ← tempo de viagem da brasa
entity_particles  ember_target  no alvo  (só se o golpe acertou)
entity_molang     som move.ember.target      (só se acertou)
remove_holds "effects"
pause        1,8 s                           ← deixa o efeito terminar antes do próximo turno
```

Detalhes que fazem diferença:

- **Lista de animações com reserva**: `["ember","fire","spray","special"]` toca a **primeira que a espécie tiver**.
  Uma espécie pode ter uma animação só do Ember; se não tiver, usa a genérica de fogo, depois a de "borrifar" e, por
  último, o `special` que toda espécie tem. As mais pedidas nos 138 roteiros: `special` (63), `physical` (41),
  `status` (32), `recoil` (23), `spray` (17), `bite`/`fang`/`blunt` (9), `punch` (8), `powder`/`grass`/`fire` (7).
- **O efeito sai no meio da animação**: o `delay` depois de mandar animar é o momento em que o golpe "solta".
  Mediana medida: **1,20 s** (de 0,01 a 1,35). A primeira pausa (a viagem até o alvo) tem mediana **0,50 s**.
- **Condições**: cada passo pode valer só para o atacante (`q.entity.is_user`), só se acertou
  (`q.missed(...) == false`) ou só se feriu (`q.hurt(...)`). O lança-chamas só faz o **estouro** e a animação de
  **recoil** no alvo se ele foi ferido.
- **Camadas de um golpe** (o padrão que se repete em quase todos):
  `_actor` (na boca) → `_actorX` extras (faíscas, anel de disparo) → `_target` (chegando ao alvo) →
  `_targetburst` (estouro quando fere) → `_targetlinger` (o que fica: brasas, fumaça, gelo).
- **Golpe sem efeito próprio** (`generic_move`): anima `q.move.name` ou a categoria (`physical`/`special`), espera
  1,2 s, toca o som `impact.<tipo>` e solta a partícula **`impact_<tipo>`** no alvo + um clarão genérico (`hit`).
  Ou seja: **todo golpe tem pelo menos o impacto do seu elemento** (seção 6).

Passos existentes (contagem nos 138): `pause` 405, `entity_particles` 392, `animation` 164, `entity_molang` 147
(sons e partículas por expressão), `add/remove_holds` 275, `sequence` 29, `entity_sound` 17; e ainda `parallel`,
`move_to_target` (vai até o alvo antes do golpe físico), `save_position`/`return_to_position`, `fork`, `run`.

---

## 3. Pontos de ancoragem (locators)

Partícula sempre sai de um **ponto nomeado do modelo**, que acompanha a animação (a boca que se mexe leva o fogo
junto). Pontos medidos nos modelos de aves do Cobblemon (Pidgey, Pidgeot, Talonflame):

| Ponto | Onde | Para quê |
|---|---|---|
| `special` (= `mouth`) | dentro do bico, na dobra | de onde sai sopro, raio, canto |
| `physical` | bico, asa ou pé (o que bate) | onde nasce o golpe físico |
| `target` | à frente do peito, meia altura | **onde o inimigo mira** (o impacto chega aqui) |
| `middle` | centro do corpo | estados (queimado, veneno) |
| `top` | topo da cabeça | sono (zzz), confusão |
| `head`, `face`, `beak`, `jaw1/2`, `eye1/2` | cabeça | detalhes |
| `wing1/2` | ponta de cada asa | vento, penas |
| `tail`, `tail_tip` | base e ponta da cauda | rastro, chama da cauda |
| `foot_primary/secondary` | sola dos pés | poeira, pegada, chute |
| `root` | chão, centro | ondas de choque, marcas no chão |

Se o modelo não tem `target`, `middle` ou `top`, o Cobblemon **calcula pela caixa de colisão** (`target` a meia
altura e 0,6 × largura à frente; `middle` no centro; `top` no alto). Usos medidos: `target` 217, `special` 72,
`root` 55, `middle` 38, `top` 11.

O efeito também **cresce com a criatura**: 584 dos 1.113 efeitos usam `"scaling": "entity"` e muitos multiplicam
tamanhos e quantidades por `v.entity_height`, `v.entity_radius` ou `v.entity_size`.

---

## 4. O formato da partícula (Snowstorm)

Um arquivo descreve **um emissor**. O emissor solta partículas; cada partícula é um quadrado texturizado (*billboard*)
com cor, tamanho e movimento próprios durante a vida.

| Parte | Componentes | Uso nos 1.113 |
|---|---|---|
| Quanto solta | `emitter_rate_instant` (rajada: N de uma vez) / `emitter_rate_steady` (fluxo: N por segundo) | 608 / 505 |
| Por quanto tempo | `emitter_lifetime_once` (uma vez) / `_looping` (laço) / `_expression` | 924 / 173 / 16 |
| De onde | `emitter_shape_point` / `_sphere` / `_disc` / `_box` | 605 / 417 / 70 / 21 |
| Vida da partícula | `particle_lifetime_expression` | 1.113 |
| Lançamento | `particle_initial_speed`, `particle_initial_spin` | 1.040 / 379 |
| Movimento | `particle_motion_dynamic` (aceleração + arrasto) / `_parametric` (posição por fórmula) | 1.027 / 65 |
| Aparência | `particle_appearance_billboard` (tamanho, orientação, **flipbook**) | 1.113 |
| Cor | `particle_appearance_tinting` (cor fixa ou **gradiente pela idade**) | 624 |
| Luz | `particle_appearance_lighting` (recebe a luz do lugar; sem ele, brilha sozinho) | 201 |
| Colisão | `particle_motion_collision` (bate no chão, quica, some ao tocar) | 235 |
| Encadeamento | `events` + `emitter_lifetime_events` / `particle_lifetime_events` (um efeito dispara outro) | 244 arquivos |
| Curvas | `curves` (uma variável que muda pela idade, ex.: tamanho) | 455 arquivos |

- **Material**: `alpha` (recorte, 750), `blend` (translúcido, 356), `add` (aditivo, só 7). O Cobblemon quase não
  usa brilho aditivo: o "brilho" vem da cor clara e de não receber sombra.
- **Orientação** (`facing_camera_mode`): `rotate_xyz` (sempre de frente para a câmera, 997), `emitter_transform_xy/xz/yz`
  (deitado no plano do emissor: anéis, ondas no chão, 66), `lookat_direction` (alinhado com a direção do movimento:
  raios e rastros, 33), `rotate_y` (de pé, gira só no eixo vertical: raio caindo do céu, 10).
- **Variáveis** que o motor entrega: `v.particle_age`, `v.particle_lifetime`, `v.particle_random_1..4`,
  `v.emitter_age`, `v.emitter_lifetime`, `v.emitter_random_1..4`, as do tamanho da criatura e, para mirar,
  **`v.target_deltax/y/z` e `v.target_distance`** (do ponto de saída até o ponto do alvo, já no espaço do emissor:
  o −Z do efeito aponta para a frente da criatura).

---

## 5. Técnicas (o que dá a cara "Cobblemon" aos efeitos)

1. **Textura branca + gradiente de cor.** A mesma textura de fogo branca (`cloudyfire_white`, 52 dos 83 emissores de
   fogo) vira três elementos só trocando o gradiente pela idade:
   - fogo: `FFFFFF → FFE872 → FFCC00 → FF9400 → FF4700 → 531C0E` (nasce branco-quente, esfria até a fumaça marrom);
   - dragão (*Dragon Breath*): `FFE6A1 → FF3B8F → A300FF → 3E00C7`;
   - fogo-fátuo (*Will-O-Wisp*): `FFFFFF → C1DAFF → 708FFF → 5466FF → 3B4FFF`.

   **A identidade do elemento está no gradiente**, não na textura. Quase todo gradiente começa em branco (o "calor"
   do nascimento) e termina escuro e transparente.
2. **Camadas**: boca + projétil + alvo + estouro + resto (seção 2). Um golpe médio tem 5 a 10 emissores.
3. **Sub-emissores por evento**: o emissor principal dispara outros. O lança-chamas no alvo solta uma **brasa** de
   cada labareda aos 30% da vida dela (`particle_lifetime_events`). O Ember dispara `fire` e `sparks` aos 0,05 s.
4. **Raio esticado**: um único cartão `lookat_direction` com largura = `v.target_distance` e um flipbook animado do
   raio. É assim o *Thunderbolt* (raio de 11 quadros a 30 qps) e o *Ice Beam*.
5. **Piloto invisível**: um emissor sem imagem (`invisible`, tamanho 0,0001) que se move e vai soltando os outros
   pelo caminho (*Ice Beam*, os guias do *Rock Slide*, que fazem as pedras caírem uma a uma).
6. **Plano do emissor**: anéis que se abrem de frente (`emitter_transform_xy`: pulso do *Hydro Pump*, ondas
   psíquicas) e **marcas no chão** (`emitter_transform_xz`: queimado do *Thunder*, tremor do *Bulldoze*).
7. **Física com intenção**: arrasto alto (`linear_drag_coefficient` 5) faz o impacto **estourar e parar** em
   0,2–0,5 s; gravidade forte com quique para o que é pesado (pedra −30, aço −30, estilhaço de gelo −8, faíscas com
   restituição 0,4); aceleração para cima para o que é quente ou gasoso (fogo +2 a +4, fantasma +6, fumaça +0,7).
8. **Pixel art com flipbook**: texturas minúsculas (impactos são **8×8 px, 7 quadros**, `stretch_to_lifetime`: o
   flipbook dura a vida da partícula). Giro inicial em **múltiplos de 90°** (`math.round(r*3)*90`) para o pixel não
   entortar; giro livre (0–360°) só nos impactos.
9. **Encolher em vez de sumir**: uma curva `v.fun` fica em 1 até ~60% da vida e cai a zero; o tamanho é multiplicado
   por ela. Junto com o gradiente que escurece, a partícula "se apaga" de um jeito natural.
10. **Luz**: o que emite luz (fogo, elétrico, psíquico) brilha sozinho; o que é matéria (água 17/32, veneno 33/35,
    pedra 8/9, terra 13/19, planta 27/65) recebe a luz do lugar e escurece à noite.
11. **Aleatoriedade em tudo**: tamanho, vida, velocidade e direção sempre com `particle_random`. Nada nasce igual.
12. **Escala pela criatura**: quantidade e tamanho multiplicados pelo tamanho do bicho.

---

## 6. Catálogo por elemento (golpes com efeito próprio, medidos)

"Vida" = mediana da vida das partículas. "Sobe/cai" = sinal da gravidade dos emissores.

| Elemento | Golpes / emissores | Vida | Paleta (gradientes mais usados) | Assinatura |
|---|---|---|---|---|
| **Fogo** | 13 / 83 | 0,62 s | `FFFFFF FFE872 FFCC00 FF9400 FF4700 531C0E` | labaredas de textura branca tingida que sobem; brasas (`ember`) que nascem das chamas; fumaça escura no fim; colisão com o chão (37); 75 alpha / 8 blend |
| **Água** | 7 / 32 | 0,53 s | `FFFFFF 0098FF 61B4FF 00BFFF 85FFE3` | respingos e bolhas que **caem**, anéis que se abrem, jato com centenas por segundo (*Hydro Pump* 360/s no estouro); translúcida (blend) e iluminada pelo lugar |
| **Elétrico** | 6 / 42 | 0,50 s | `FFFFFF FFF5AE FFE845 FFBB00`; nuvem `262027→0C0A0E` | raio esticado até o alvo, faíscas (estrela de 4 pontas) que caem e **quicam**, anéis, nuvem negra no *Thunder*; tudo muito rápido |
| **Gelo** | 11 / 52 | **1,00 s** | `FFFFFF B4F2FF 75FFD6 64C0FF 316BFF` | brilhos ciano lentos que **sobem** devagar (vapor frio), estilhaços que caem, cristais que crescem no alvo; vida longa |
| **Planta** | 13 / 65 | 0,85 s | `FFFFFF 72FFA0 80FFA2 E1FF80 00CB2C` | folhas que voam alinhadas à direção (`lookat_direction`) e giram, pó, brilhos; recebe luz do lugar |
| **Veneno** | 8 / 35 | **1,30 s** | `E079FF C26EFF 623082 330462 2A0057`; lodo `6C2C6A→2F0C56` | **o mais lento**: lodo que cai pesado (−4 a −7), bolhas que sobem, fumaça roxa; escuro e iluminado pelo lugar |
| **Psíquico** | 8 / 42 | 0,95 s | `AE00FF FF51CD FF87E9 FF6DD0 9600FF` | **anéis no plano do emissor** e espirais, ondas que pulsam; quase tudo translúcido |
| **Fantasma** | 4 / 21 | 0,56 s | núcleo `000000`, brilho `3D1662 DECDFF`, anel `7119FF→2900C4` | bola de **núcleo preto** com chamas roxas que sobem; carga que converge, anel no disparo, mancha preta no impacto |
| **Dragão** | 4 / 30 | 0,64 s | `FFE6A1 FF3B8F A300FF 3E00C7` | fogo com gradiente violeta; meteoros; anéis |
| **Fada** | 3 / 12 | 0,60 s | `FFDEEE FFBADC FF78B7 FFF09D` | fumaça rosa, estrelas e pontinhos dourados, corações |
| **Sombrio** | 5 / 18 | 0,46 s | `3A0051 9230A8 2A1E11 FFF1D3` | rajadas curtíssimas: mordida (cartão em forma de mandíbula), arranhão, faíscas escuras |
| **Lutador** | 3 / 18 | **0,40 s** | `FFFFFF FFF390 FFC58D FF7A00` | linhas de velocidade, punho, clarão laranja; o mais rápido |
| **Pedra** | 2 / 9 | 0,48 s | poeira `FFF5EC→72655B` | pedras caindo do alto (gravidade −30) que se quebram em lascas que quicam; poeira |
| **Terra** | 5 / 19 | 0,70 s | `EED18F FFE9C3 632514 341C09` | **onda no chão** (`emitter_transform_xz`), torrões que caem, lama |
| **Voador** | 2 / 10 | 0,60 s | `FFFFFF D1F5FF 8BD0FF AFD0EF` | redemoinho de vento claro, detritos leves que sobem |
| **Aço** | 1 / 2 | 0,41 s | `C8D3DD 989FA8 6A7684` | punho metálico + faíscas cinzentas que caem |
| **Inseto** | 5 / 21 | 0,70 s | `FF4733 FFA951 8C907E` | enxame (insetos voando e no chão), pó |
| **Normal** | 26 / 100 | 0,60 s | branco, `FFF087`, `74BDFF` | estrelas de impacto, linhas de investida, escudos e grades (*Protect*) |

### Impacto genérico por elemento (`impact_<tipo>`, o que todo golpe tem)

Todos: **rajada única** num ponto, giro aleatório 0–360°, flipbook **8×8 px de 7 quadros**, arrasto 5 (estoura e para).
O que muda de um para outro é o desenho, a cor e a física:

| Tipo | Quantas | Velocidade | Vida | Gravidade | Tamanho | Desenho do flipbook |
|---|---:|---|---|---|---|---|
| normal | 10 | 10–15 | 0,2–0,5 | — | 0,2 | estrela branca que explode |
| fogo | 10 | 10–15 | 0,2–0,5 | — | 0,3 | labareda que se enrola e vira brasas |
| água | 10 | 10–15 | 0,2–0,5 | — | 0,3 | gota que vira anel e se divide |
| elétrico | 10 | 10–15 | 0,2–0,5 | — | 0,3 | zigue-zague amarelo; cor `FFFFFF→FF9400` |
| planta | 10 | 10–15 | 0,2–0,5 | — | 0,3 | folha verde que se abre |
| gelo | 10 | 10–15 | 0,5–0,9 | cai 3 | 0,2 | floco de neve; `AEFFF4→branco` |
| lutador | 12 | 10–15 | 0,2–0,5 | — | 0,2 | cruz de impacto vermelha |
| veneno | 10 | 10–13 | 0,2–0,5 | **sobe 3** | 0,4 | bolhas roxas que viram fumaça |
| terra | 10 | 10–15 | 0,2–0,5 | — | 0,4 | torrões marrons |
| voador | 10 | 10–15 | 0,7–0,9 | cai 3 | 0,3 | arco de vento/pena |
| psíquico | 10 | 15 | 0,7–0,9 | — (arrasto 7) | 0,3 | anéis concêntricos rosa; `AF5AFF→branco→E100FF` |
| inseto | **20** | 20–25 | 0,7–0,9 | aleatória | 0,15 | estrelinha verde-limão, voo errático |
| pedra | 10 | 8–12 | 0,5–0,7 | **cai 30**, quica | 0,3 | pedra que rola; lançada para cima |
| fantasma | 10 | 10–15 | 0,7–0,9 | **sobe 6** | 0,3 | bola roxa; `branco→3D1662` |
| dragão | 15 | 10–15 | 0,2–0,5 | — | 0,3 | crescente magenta |
| sombrio | 12 | 10–15 | 0,2–0,5 | — | 0,4 | fumaça escura |
| aço | 12 | 8–12 | 0,5–0,7 | **cai 30**, quica | 0,3 | lasca metálica (tinta cinza 0,61) |
| fada | 15 | 10–15 | 0,3–0,6 | cai 3 | 0,2 | brilho de 4 pontas; gradiente rosa |

---

## 7. Estados

Disparados ao receber o estado e a cada vez que ele age, no ponto `middle`, com tamanho e quantidade pela criatura:

| Estado | Efeito |
|---|---|
| queimado | chamas pequenas na superfície (esfera do tamanho do corpo, 90/s × raio) + brasas que sobem (+6) |
| paralisado | faíscas na superfície (`paralysis_spark`, vida 0,47 s) + estalos curtos (0,15 s) |
| envenenado | bolhas roxas na superfície + respingos que caem forte (−28); o tóxico é mais saturado (`6E00AC A900FF`) |
| dormindo | "zzz" subindo devagar (1,6 por segundo, vida 2,25 s) + bolhas |
| confuso | passarinhos girando na cabeça |
| apaixonado | corações num disco em volta |

---

## 8. Efeitos de ambiente da espécie

Ficam dentro das animações da própria espécie, na chave padrão do Bedrock `particle_effects`:

```json
"animation.magcargo.ground_idle": { "particle_effects": { "0.0": { "effect": "magcargo_lava_bubble", "locator": "torso" } } }
```

- Num **laço** (idle, andar, dormir), o emissor fica vivo enquanto a pose durar: Gastly solta fumaça do corpo,
  Magcargo borbulha lava, Ho-Oh deixa rastro na cauda voando.
- Numa **ação**, sai no tempo marcado: o desmaio do Magnezone solta faíscas aos 0,5, 0,75 e 1,5 s e uma nuvem de
  queda aos 2,125 s, sincronizados com a animação.
- Chamas de cauda prontas em três tamanhos (`tailflame_small/medium/large`).

---

## 9. Como trazer para o Galetocraft

### 9.1 O que já existe (conferido no código do GeckoLib 5.4.5 e do Minecraft 1.21.11)

- O GeckoLib **lê `particle_effects`** dos `.animation.json` e chama um tratador
  (`AnimationController.setParticleKeyframeHandler`) com `efeito`, `locator` e `script` no quadro certo, no cliente.
  Ele mesmo não desenha nada: o tratador é nosso.
- O GeckoLib dá a **posição no mundo de qualquer osso** no momento do desenho
  (`RenderPassInfo.addBonePositionListener`). É assim que o efeito acompanha a boca.
- Ele **lê mas ignora** os *locators* do `.geo.json`. Por isso os nossos pontos de efeito serão **ossos vazios**
  (`ponto_boca`, `ponto_alvo`…), como o próprio Cobblemon faz por dentro (ele converte cada locator num osso vazio).
- No 1.21.11 a partícula é um `SingleQuadParticle` com uma `Layer` (translúcida ou não, atlas e *pipeline* de
  desenho). Dá para criar camadas próprias, inclusive aditiva (`BlendFunction.ADDITIVE` existe).
- O atlas de partículas junta sozinho todo `textures/particle/**` de todos os mods: basta pôr as texturas em
  `assets/galetocraft/textures/particle/`.

### 9.2 O plano

1. **Motor de efeitos** (cliente, Java): lê `.particle.json` no formato do Snowstorm — o subconjunto da seção 4,
   que cobre praticamente tudo o que o Cobblemon usa — com um avaliador de Molang pequeno (as variáveis da seção 4).
   Materiais `alpha`, `blend` e `add`; orientações `rotate_xyz`, `lookat_direction`, `rotate_y` e plano do emissor;
   eventos e sub-emissores; colisão simples com o chão. Os efeitos são feitos e conferidos no **snowstorm.app**.
2. **Pontos de efeito no modelo**: ossos vazios `ponto_*` (ver [contrato de rig](CONTRATO_RIG.md), seção 7.1), com
   reserva calculada pela caixa de colisão, como no Cobblemon.
3. **Disparo pela própria animação**: o gerador põe `particle_effects` nos tempos certos das animações que já geramos,
   então o efeito sai **no quadro exato** sem pacote extra:

   | Animação gerada | Momentos | Efeito |
   |---|---|---|
   | `special` (1,8 s) | carrega 0–0,45 s · **solta 0,55 s** · sustenta até 1,25 s · fecha 1,42 s | carga em volta do corpo → disparo na boca mirando o alvo → fluxo → impacto no alvo |
   | `physical` bicada (1,0 s) | **contato 0,26 s** (bico estala 0,24–0,30) | impacto do elemento no ponto `ponto_bico` / no alvo |
   | `physical` esporão (1,1 s) | **contato 0,38 s** (pernas no ápice) | impacto nos pés / no alvo |
   | `cry` (2,0 s) | bico abre 0,58 s · nota até 1,35 s | onda de som / bafo do elemento na boca |
   | `status` (1,6 s) | batidas de asa 0,3 · 0,6 · 0,9 s | aura e anel do elemento a cada batida |
   | `recoil` (0,7 s) | tranco 0,05 s | impacto do elemento **de quem bateu** |
   | `faint` (2,0 s) | queda | poeira / fumaça do elemento ao tocar o chão |
   | laços (`ground_idle`, `ground_walk`…) | 0 s | ambiente da espécie: crista em chamas, faíscas nas penas, gotas |

4. **Alvo**: o servidor sincroniza o id do alvo atual da criatura; o cliente calcula `target_delta` até o ponto
   `target` do alvo (ou a frente da caixa dele).
5. **Elemento por espécie**: a ficha da espécie (contrato, seção 9) ganha o campo **elemento**; o gerador escolhe o
   conjunto de efeitos daquele elemento (catálogo da seção 6) e ajusta a escala pelo tamanho.
6. **Arte própria**: texturas brancas/cinza em pixel art (8×8 a 16×16 por quadro, flipbooks de 5 a 10 quadros), uma
   família por forma (labareda, gota, faísca, floco, folha, bolha, anel, estrela, lasca, fumaça), tingidas pelo
   gradiente do elemento — a técnica 1 da seção 5.
7. **Orçamento**: no máximo ~300 partículas vivas por golpe e efeitos de ambiente leves (≤ 30/s); de longe, os
   emissores de ambiente param, como os detalhes de LOD do modelo.

### 9.3 Checklist de qualidade de um efeito

- [ ] nasce no ponto certo e **acompanha** a boca/asa/pé durante a animação;
- [ ] sai no quadro exato do disparo ou do contato (nem antes, nem depois);
- [ ] tem as camadas: origem, trajeto, impacto e o que sobra;
- [ ] o gradiente começa claro e termina escuro e transparente; a partícula encolhe no fim;
- [ ] a física conta o material: pesado cai e quica, quente e gasoso sobe, impacto estoura e para;
- [ ] luz certa: o que emite brilha sozinho, o que é matéria recebe a luz do lugar;
- [ ] pixel art sem distorção (giro em múltiplos de 90° quando o desenho tem direção);
- [ ] escala com a criatura;
- [ ] dentro do orçamento de partículas;
- [ ] dá para reconhecer o elemento **só pela cor e pelo movimento**, sem olhar o desenho.
