# Grande balanceamento dos golpes (29/11/2026)

> **Histórico.** Em 22/12/2026 todos os golpes foram revistos de novo. Os valores em vigor estão no [COMBATE.md](COMBATE.md). Só as contas da XP do Bando e dos compadres, no fim deste arquivo, estão em vigor.

Pedido do dono: rever todos os golpes para o meta do jogo, com total liberdade. Golpes repetidos ganham outra função; mecânicas sem nenhum golpe (Mira, Guarda, Choque, golpe em sequência, prioridade...) passam a ter golpes. Os golpes de assinatura mudam pouco e mantêm a ideia original.

**Como ler:** poder / fôlego · estado. A coluna "Antes" é o banco vigente e a coluna "Depois" é o jogo. A regra completa de cada golpe aparece na descrição dele no jogo.

**De onde vem:** `ferramentas/balanceamento.py`, aplicado por cima do banco pelos exportadores. O banco não foi alterado. Este arquivo é gerado por `ferramentas/relatorio_balanceamento.py`.

**Mantidos como estavam:** Concentração, Crina Poderosa, Garra Afiada, Penas de Brasa, Esporos Venenosos, Julgamento dos Céus, Revide das Marés.

## Neutro e sem elemento

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Eco do Cocoricó | Pirococó (Mestre), Esporocó (Mestre) | 40 / 0 | 40 / 0 | Cocoricó que anima a torcida: +15 na sua Torcida ao acertar. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Bicada de Chamada | Cocórion (Mestre) | 40 / 0 | 35 / 0 | Bicada rápida: age antes do adversário. Não gasta fôlego. | era uma bicada simples igual à Garra Afiada; ganhou prioridade |
| Choque de Ombros | Cocórak nv 29 | 70 / 25 | 60 / 25 | Tranco rápido: age antes do adversário, mesmo sendo mais lento. | o bônus só valia ao entrar por troca; o Cocórak, lento, ganha um golpe para finalizar |
| Patada Rasteira | Cocórion (Mestre) | 50 / 25 | 55 / 25 | Rasteira: −20% de Agilidade do adversário por 2 ações. | a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Quebra-Postura | Cocórak (Mestre), Cocórion (Mestre) | 75 / 30 | 70 / 30 | Desmonta a postura: os golpes do adversário causam 20% menos dano nas 2 próximas ações dele. | −15% de Ataque Físico rendia ~−8% de dano |
| Giro de Esporas | Cocórak (Mestre), Cocórion (Mestre) | 85 / 35 | 45 / 35 | Gira acertando 2 vezes e varre as armadilhas do seu lado do campo. | −10% de Defesa por 1 ação; vira o giro que limpa o campo |
| Grito Harmônico | Pirococó nv 44 | 90 / 40 | 85 / 40 | Grito que levanta a torcida: +20 na sua Torcida ao acertar. | redutor de 8–12% repetido; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Impacto de Peito | Cocórak nv 44 | 100 / 45 | 95 / 45 | Investida de peito aberto: depois do golpe, o próximo golpe recebido causa 25% menos dano. | era só dano; ganhou um escudo para diferenciar da Investida de Terreiro |
| Investida de Terreiro | Cocórak nv 47 | 115 / 55 | 130 / 55 | Investida com tudo: muito forte, mas o usuário perde 25% do dano que causar. | dano puro abaixo da curva; ganhou poder com recuo |
| Terreiro Purificado | Cocórrego (Mestre), Esporocó (Mestre) | — / 45 | — / 25 | Limpa o terreiro: remove as armadilhas do seu lado, o clima e o santuário. Se tirou algo, recupera 15 de fôlego. | só limpava armadilhas (o indomado nunca arma); agora também desfaz clima e santuário |
| Pouso Estratégico | Pirococó (Mestre), Cocórrego (Mestre), Esporocó (Mestre), Cocórak (Mestre) | — / 30 | — / 30 | Pose de vitória: +30 na sua Torcida e cura 10% do Vigor. | era a 7ª proteção de −20%; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Guarda do Tatu | Pirococó (Mestre), Cocórrego (Mestre), Esporocó (Mestre), Cocórak (Mestre), Cocórion (Mestre) | — / 40 | — / 30 | Age antes do adversário: o próximo golpe recebido causa 50% menos dano e 30% volta para o atacante. | não tinha descrição; vira a defesa rápida (age primeiro) |
| Passo Firme | Cocórion (Mestre) | — / 35 | — / 30 | Sacode o corpo: remove todos os redutores do usuário e ganha +20% de Agilidade por 2 ações. | +15% de Agilidade repetido; agora limpa redutores |
| Cuidado de Plumagem | Pirococó (Mestre), Cocórrego (Mestre), Esporocó (Mestre) | — / 40 | — / 35 | Cuida do bando: tira o estado negativo de todos os aliados e cura 10% do Vigor de cada um. | 3ª cura de ~18%; agora cura os estados do bando todo |
| Elo Regenerativo | Pirococó (Mestre), Cocórrego (Mestre), Esporocó (Mestre), Cocórak (Mestre), Cocórion (Mestre) | — / 45 | — / 35 | Elo de cura: recupera 8% do Vigor no fim de cada rodada, por 5 rodadas. | cura de 25% repetida; agora cura aos poucos |
| Instinto de Briga | Cocórak (Mestre) | — / 50 | — / 40 | Instinto de briga: +25% de dano por 3 ações e +20 na sua Torcida. | o banco não tinha descrição vigente; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Pólen Revigorante | Esporocó nv 37 | — / 45 | — / 45 | Pólen que revigora o bando: cura 30% do Vigor da Esporocó e 15% de cada aliado da reserva. | assinatura: cura de 25% virou cura do bando |
| Jardim da Discórdia | Esporocó nv 50 | — / 80 · Envenenamento 30% | — / 65 · Envenenamento 30% | Espalha um jardim tóxico: 30% de chance de Envenenar o alvo e reduz os ataques dele em 20% por 3 ações (acumula até 3 vezes). Também invoca o Santuário das Raízes por 4 rodadas. | custo: 80 nas tabelas, 65 na regra de invocação |

## Fogo

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Faísca de Terreiro | Pirococó nv 5 | 40 / 0 | 40 / 0 · Chamusca 10% | Faísca básica, sem gastar fôlego: 10% de chance de Chamusca (25% no Ensolarado). | básico repetido (9 básicos davam +10 de poder com condição) |
| Sopro de Cinzas | Pirococó nv 13 | 65 / 30 · Chamusca 15% | 60 / 25 | Cinzas nos olhos: na próxima ação, a mira do adversário erra mais (−25% de precisão). | 3º golpe de fogo ~70 com chance de Chamusca |
| Cocócombustão | Pirococó nv 17 | 70 / 30 · Chamusca 20% | 70 / 30 · Chamusca 30% | Rajada mágica de fogo: 30% de chance de Chamusca. | assinatura: vira o golpe de Chamusca do Pirococó |
| Espora Incandescente | Pirococó (Mestre), Cocórak (Mestre), Cocórion (Mestre) | 65 / 30 · Chamusca 15% | 70 / 30 · Chamusca 25% | Esporada em brasa: 25% de chance de Chamusca. | números na curva |
| Dentada de Carvão | Pirococó (Mestre) | 65 / 35 · Chamusca 20% | 75 / 35 | Mordida que segura: o adversário não pode trocar por 2 ações. | igual à Espora Incandescente |
| Clarão de Pólen | Pirococó (Mestre) | 70 / 35 | 65 / 35 | Clarão: age antes do adversário. | 3º fogo ~70 com Chamusca |
| Galope de Carvão | Cocórak (Mestre) | 85 / 35 | 80 / 35 | Galope desesperado: até +60% de dano com o Vigor baixo. | dependia de armadilha (rara); combina com a Fúria do Deserto, que gasta Vigor |
| Rosácea de Fagulhas | Pirococó nv 21 | 85 / 40 | 50 / 40 | Roda de fagulhas: acerta 2 vezes. | o texto do banco falava de um atributo que não entra no dano; vira golpe duplo |
| Manto de Cinza Viva | Pirococó (Mestre) | 55 / 40 | 75 / 40 | Ataca e se cobre de cinza viva: o próximo golpe recebido causa 35% menos dano (vale mesmo se errar). | mesma ideia, mais poder |
| Arrasto Magmático | Pirococó (Mestre) | 90 / 45 | 90 / 45 | Arrasta pelo magma: +35% de dano contra quem está com Chamusca. | bônus maior |
| Coração de Fornalha | Pirococó nv 41 | 110 / 55 | 95 / 50 | Queima mais quanto mais ferido: até +60% de dano com o Vigor baixo. | o bônus (+10% DfM com pouco fôlego) quase nunca valia; combina com a Chama Reencarnada |
| Floração da Fornalha | Pirococó (Mestre) | 90 / 50 | 100 / 50 | Fogo que floresce no veneno: +30% de dano contra adversário Envenenado. | +12% não se notava |
| Garra Vulcânica | Cocórak (Mestre) | 95 / 50 · Chamusca 20% | 95 / 50 · Chamusca 15% | Garra que racha a armadura: −25% de Defesa Física do adversário por 2 ações; 15% de Chamusca. | 3º golpe que desfazia bônus de defesa |
| Tormenta do Anel Rubro | Pirococó (Mestre) | 95 / 55 | 85 / 55 | Anel de fogo no céu: também invoca o Ensolarado por 4 rodadas (vale mesmo se errar). | fogo médio com Chamusca repetido |
| Quebra-Forja | Cocórak (Mestre) | 115 / 65 | 110 / 60 | Martelada que quebra defesas: antes do dano, desfaz os bônus de defesa e as proteções do adversário. | ignorar 30% dos bônus quase nunca mudava nada |
| Estouro de Magma | Pirococó nv 47 | 130 / 75 · Chamusca 20% | 135 / 75 · Chamusca 30% | Erupção: no Ensolarado, 30% de Chamusca; sem sol, tira 15 de fôlego do adversário. | mesma ideia, números maiores |
| Ave Fênix | Pirococó nv 50 | 180 / 100 | 180 / 90 | O Pirococó se lança como uma fênix de fogo. Depois de renascer pela Chama Reencarnada, poder 240. | assinatura mais fraca das três; agora conversa com a passiva |
| Chamado do Meio-Dia | Pirococó nv 9 | — / 30 | — / 20 | Invoca o Ensolarado por 5 rodadas: Fogo +25%, Água −25%. | clima custava 30 e durava o mesmo que o integrado; o banco manda 20 para invocar |
| Cinza nos Olhos | Pirococó (Mestre) | — / 65 | — / 30 | Cinza nos olhos: −25% de precisão do adversário por 2 ações, e a torcida dele esfria (−25). | redutor de AtM com sol obrigatório; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Retorno de Cinzas | Pirococó nv 25 | — / 35 | — / 35 | Brasa no corpo: o próximo golpe físico recebido causa 30% menos dano e deixa o atacante com Chamusca. | proteção de −20% repetida; agora queima quem encosta |
| Cinzas da Discórdia | Pirococó (Mestre) | — / 35 | — / 35 | Cobre o adversário de cinzas: Chamusca garantida (se ele não tiver outro estado). | redutor de 12% repetido; vira o golpe de estado garantido do Fogo |
| Reacender | Pirococó nv 33 | — / 40 | — / 40 | Reacende a chama: cura 35% do Vigor (50% no Ensolarado) e tira a Chamusca do usuário. | 18% não pagava a ação |
| Coração de Duas Chamas | Pirococó (Mestre) | — / 85 | — / 45 | Duas chamas: +50% de dano nas 2 próximas ações; cada golpe com dano custa 8% do Vigor. | +28% por 1 ação custando 85 e exigindo sol |
| Manto da Fornalha | Pirococó (Mestre) | — / 75 | — / 45 | Exige Ensolarado: −30% de dano recebido por 4 ações e imunidade à Chamusca. | +30% de Defesa por 2 ações custando 75 |
| Armadura de Brasa | Pirococó (Mestre) | — / 65 | — / 60 | Armadura de brasa: +50% de Defesa Física e Mágica até sair de campo. | já era forte; só o custo baixou |

## Água

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Gota Disparada | Cocórrego nv 5, Esporocó (Mestre) | 40 / 0 | 35 / 0 | Gota rápida: age antes do adversário. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição) |
| Orvalho Cortante | Cocórrego (Mestre), Esporocó (Mestre) | 60 / 20 | 70 / 20 | Corte de orvalho barato; na Chuva, devolve 10 de fôlego. | golpe barato rendia menos que os médios |
| Cauda de Ressaca | Cocórrego nv 13 | 60 / 25 | 60 / 25 | Rabada pesada que usa a Defesa Física no lugar do Ataque; −15% de Agilidade do adversário por 2 ações. | o Cocórrego (Ataque 45) não tinha golpe barato que machucasse |
| Pinçada da Ressaca | Cocórrego (Mestre) | 70 / 30 | 70 / 30 | Pinça e enfraquece: o próximo golpe do adversário causa 30% menos dano. | 30% de chance de −10% não se notava |
| Pancada de Maré | Cocórrego nv 21 | 80 / 35 | 80 / 35 | Pancada de corpo: usa a Defesa Física no lugar do Ataque. | bônus só ao entrar por troca; Ataque 45 do Cocórrego; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Coluna de Espuma | Cocórrego nv 29 | 80 / 40 · Afogamento 15% | 55 / 35 · Afogamento 50% | Coluna de espuma que afoga: 50% de chance de Afogamento. | golpe mágico do Cocórrego (Ataque Mágico 45): vale pelo estado |
| Estalo das Brânquias | Cocórrego (Mestre) | 75 / 35 | 80 / 35 | Estalo d'água: poder 110 se o usuário recuperou Vigor desde a última ação. | mesma ideia, mais clara |
| Açoite de Corredeira | Cocórrego nv 41 | 95 / 50 · Afogamento 15% | 75 / 45 | Correnteza que cansa: o adversário perde 20 de fôlego (35 se estiver Afogado). | dano com Ataque 45 não serve; vale pelo fôlego |
| Punho da Fortaleza | Cocórrego nv 50 | 90 / 50 | 110 / 50 | Golpe físico de Água que usa a Defesa Física do Cocórrego no lugar do Ataque Físico. | assinatura: continua o golpe mais forte do tanque |
| Vórtice Azul | Cocórrego (Mestre) | 100 / 50 | 100 / 50 | Redemoinho que prende: o adversário não pode trocar por 3 ações. | 4 golpes de água ~90/50 quase iguais |
| Dilúvio Branquial | Cocórrego (Mestre) | 85 / 50 | 90 / 50 | Dilúvio: na Chuva, acerta 2 vezes (o 2º com metade do poder). | não tinha efeito; agora conversa com a Chuva |
| Espiral de Monção | Cocórrego (Mestre) | 95 / 50 | 90 / 50 · Afogamento 30% | Espiral de monção: 30% de chance de Afogamento (40% na Ventania). | chance maior |
| Quebra-Cais | Cocórrego nv 47 | 120 / 55 | 100 / 55 | Golpe de corpo (usa a Defesa Física): poder 130 contra adversário com mais fôlego que o usuário. | usava o Ataque Físico 45 do Cocórrego |
| Prisão Abissal | Cocórrego nv 37 | 65 / 75 · Afogamento 70% | 65 / 60 · Afogamento 70% | Golpe mágico de Água. 70% de chance de causar Afogamento. Também invoca Chuva por 4 rodadas (golpes de Água +25%, de Fogo −25%). | custo: 75 nas tabelas, 50 na regra de invocação; ficou 60 |
| Tsunami de Bolhas | Cocórrego (Mestre) | 130 / 70 | 135 / 70 | Onda gigante de bolhas: poder 155 na Chuva. | números na curva |
| Canto das Nuvens | Cocórrego (Mestre), Esporocó (Mestre) | — / 30 | — / 20 | Invoca a Chuva por 5 rodadas: Água +25%, Fogo −25%. | clima: custo 20 do banco |
| Névoa Protetora | Cocórrego nv 9, Esporocó (Mestre) | — / 30 | — / 25 | Névoa densa: o próximo golpe mágico recebido causa 50% menos dano. | −25% não pagava a ação |
| Redoma de Orvalho | Cocórrego (Mestre) | — / 35 | — / 30 | Redoma de orvalho: o usuário fica imune a estados negativos por 4 ações. | repetia a Névoa Protetora |
| Lama de Passagem | Cocórrego (Mestre) | — / 50 | — / 35 | Lamaçal: o adversário não pode trocar e perde 30% de Agilidade por 3 ações. | o banco não tinha descrição vigente (golpe sem efeito) |
| Maré de Retirada | Cocórrego (Mestre) | — / 40 | — / 35 | Troca por um aliado da reserva, que entra curando 25% do Vigor. | 8% de cura não se notava |
| Neblina de Contrafoco | Cocórrego (Mestre) | — / 65 | — / 35 | Neblina: a mira do adversário erra mais (−30% de precisão) por 3 ações. | o banco não tinha descrição vigente (golpe sem efeito) |
| Banho Reparador | Cocórrego nv 25, Esporocó (Mestre) | — / 40 | — / 40 | Banho que cura 40% do Vigor do aliado mais ferido (até na reserva). | 20% não pagava a ação |
| Véu de Maré | Cocórrego nv 44, Esporocó (Mestre) | — / 45 | — / 40 | Véu d'água: −35% de dano mágico recebido até sair de campo. | +20% de DfM por 2 ações |
| Maré Entorpecente | Cocórrego (Mestre) | — / 65 | — / 40 | Maré que entorpece: Afogamento garantido (se o adversário não tiver outro estado). | o banco não tinha descrição vigente (golpe sem efeito) |
| Coroa de Aguaceiro | Cocórrego (Mestre) | — / 90 | — / 60 | Coroa de aguaceiro: invoca a Chuva por 5 rodadas e cura 10% do Vigor do usuário em cada rodada de chuva. | o banco não tinha descrição vigente (golpe sem efeito) |

## Planta

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Semente Atirada | Esporocó nv 5 | 40 / 0 | 40 / 0 | Semente que suga: recupera 50% do dano causado. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição) |
| Chicotada de Talos | Esporocó (Mestre) | 40 / 0 | 40 / 0 | Chicote rápido: não pode ser esquivado. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Perfume Ácido | Esporocó nv 13 | 60 / 25 · Envenenamento 20% | 55 / 25 · Envenenamento 30% | Perfume tóxico barato: 30% de chance de Envenenamento. | chance maior |
| Espinho Venenoso | Esporocó (Mestre) | 20 / 40 · Envenenamento 80% | 20 / 25 · Envenenamento 85% | Espinho envenenado: 85% de chance de Envenenamento. | custava o mesmo que os Esporos Venenosos e fazia menos |
| Pólen de Cinzas | Esporocó (Mestre) | 60 / 30 | 60 / 30 · Chamusca 30% | Pólen em brasa: 30% de chance de Chamusca. | era igual ao Perfume Ácido; vira o Planta que chamusca |
| Sussurro do Assoalho | Esporocó (Mestre) | 65 / 35 | 60 / 35 · Envenenamento 30% | Sussurro tóxico: se o adversário já estiver Envenenado, o veneno avança 2 estágios; senão, 30% de Envenenamento. | o Selo da Cabana não existe no jogo; vira o golpe que acelera o veneno |
| Néctar Corrosivo | Esporocó nv 25 | 80 / 40 | 80 / 40 | Néctar que corrói: depois do dano, desfaz todos os bônus do adversário. | −12% de DfM repetido |
| Espiral de Clorofila | Esporocó nv 41 | 100 / 45 | 100 / 45 | Poder 125 se o usuário curou um aliado da reserva na última ação; no Santuário das Raízes, devolve 10 de fôlego. | mesma ideia, números maiores |
| Rajada de Espinhos | Esporocó (Mestre) | 95 / 45 | 50 / 45 | Rajada de espinhos: acerta 2 vezes. | golpe físico para a Esporocó (Ataque Físico 25): vira mágico duplo |
| Arrebento de Raiz-Pedra | Esporocó (Mestre) | 95 / 50 | 95 / 50 | Raiz que arrebenta: poder 125 contra adversário com Agilidade reduzida. | golpe físico para a Esporocó: vira mágico |
| Chuva de Folhas-Lança | Esporocó nv 47 | 125 / 75 · Envenenamento 15% | 135 / 75 · Envenenamento 20% | Chuva de folhas afiadas: 20% de chance de Envenenamento. | números na curva |
| Hino das Raízes | Esporocó nv 21 | — / 35 | — / 20 | Invoca o Santuário das Raízes por 5 rodadas: Planta +15% e galeto de Planta cura 4% por rodada. | santuário: custo 20 do banco |
| Casca Compartilhada | Esporocó nv 9 | — / 30 | — / 30 | Casca grossa: −30% de dano recebido (físico e mágico) por 3 ações. | proteção de um golpe só, repetida |
| Pólen Desarmônico | Esporocó (Mestre) | — / 45 | — / 35 | Pólen que desafina: −30% de Defesa Mágica do adversário por 3 ações. | −18% de DfM por 2 ações; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Resina nas Articulações | Esporocó (Mestre) | — / 45 | — / 35 | Resina grudenta: −35% de Agilidade do adversário por 3 ações. | 4º redutor de Ataque Físico |
| Armadilha de Cipós | Esporocó (Mestre) | — / 45 | — / 35 | Cipós no chão: quem entrar no lado do adversário perde 30% de Agilidade por 3 ações. | pega também quem entra depois de nocaute |
| Círculo de Rebentos | Esporocó (Mestre) | — / 40 | — / 35 | Planta brotos no seu lado: os 2 próximos aliados que entrarem em campo curam 20% do Vigor. | 5ª armadilha de Agilidade/ataque |
| Armadilha de Pólen | Esporocó nv 29 | — / 45 | — / 40 | Armadilha tóxica: quem entrar no lado do adversário fica Envenenado. | armadilha de −12% repetida |
| Fotossíntese de Poleiro | Esporocó nv 33 | — / 45 | — / 40 | Fotossíntese: cura 35% do Vigor (50% no Ensolarado ou no Santuário das Raízes). | 20% não pagava a ação |
| Pétalas de Conquista | Esporocó (Mestre) | — / 70 | — / 40 | Exige Santuário das Raízes: +40% de dano por 3 ações. | +22% de AtM por 2 ações custando 70 |
| Raízes na Espora | Esporocó (Mestre) | — / 55 | — / 40 | Raízes sugadoras: o adversário perde 8% do Vigor por rodada e o usuário recupera o mesmo, por 4 rodadas. | −22% de Agilidade com santuário obrigatório |
| Seiva de Ferro | Esporocó nv 44 | — / 60 | — / 50 | Seiva endurecida: +30% de Defesa Física e Mágica e imunidade a redutores até sair de campo. | +18% por 2 ações |

## Terra

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Chute de Cascalho | Cocórak nv 5 | 40 / 0 | 40 / 0 | Chute que joga cascalho: −15% de Agilidade do adversário por 1 ação. Não gasta fôlego. | dependia de peso (não existe na Rinha); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Lascas de Quartzo | Cocórak (Mestre) | 65 / 25 | 35 / 25 | Lascas de quartzo: acerta 2 vezes. | golpe mágico para o Cocórak (Ataque Mágico 25): vira físico duplo |
| Marreta de Barro | Cocórrego (Mestre), Cocórak nv 13 | 65 / 30 | 70 / 30 | Marreta que atola: −25% de Agilidade do adversário por 2 ações. | mesma ideia, mais forte: o Cocórak lento passa a agir antes |
| Pedrada de Seiva | Cocórak (Mestre) | 70 / 30 | 70 / 30 · Tontura 30% | Pedrada na cabeça: 30% de chance de Tontura. | redutor de Agilidade repetia a Marreta de Barro |
| Cabeçada de Basalto | Cocórak nv 21 | 85 / 35 | 85 / 35 | Cabeçada com a torcida: +30% de dano se a sua Torcida estiver em 50 ou mais. | dependia de bônus de defesa do alvo (raro); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Impacto Blindado | Cocórak (Mestre) | 70 / 35 | 85 / 35 | Golpe físico de Terra que usa 80% da Defesa Física no lugar do Ataque Físico. | poder abaixo da curva |
| Prisão das Areias | Cocórak nv 37 | 75 / 45 | 80 / 40 | Golpe físico de Terra que prende o alvo nas areias: ele não pode trocar por vontade própria nas 2 próximas ações. Contra alvo preso, o Sepultamento do Deserto fica mais forte. | assinatura: mais barata para abrir o Sepultamento |
| Costura Tectônica | Cocórak (Mestre) | 85 / 40 | 70 / 40 | Revide de pedra: poder 105 se o usuário levou um golpe desde a última ação. | a Marca de Sutura não existe no jogo; vira o golpe de revide |
| Pisão Sísmico | Cocórak nv 33 | 100 / 50 · Tontura 15% | 95 / 50 · Tontura 25% | Tremor no chão: 25% de chance de Tontura. | a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Cerco das Pinças | Cocórak (Mestre) | — / 55 | 40 / 50 | Pinçadas em sequência: até 5 acertos (100%, 70%, 50%, 30%, 15% de chance); para na primeira falha. | não tinha poder no banco; o golpe em sequência agora existe |
| Punho das Dunas | Cocórak nv 17 | 110 / 60 · Tontura 20% | 110 / 55 · Tontura 30% | Golpe físico de Terra: 30% de chance de Tontura. | assinatura: o golpe de Tontura do Cocórak |
| Lança de Obsidiana | Cocórak nv 41 | 120 / 55 | 115 / 55 | Lança perfurante: atravessa as proteções e ignora metade dos bônus de defesa do adversário. | ignorar 20% dos bônus quase nunca mudava nada; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Tempestade Cristalina | Cocórak (Mestre) | 115 / 55 | 90 / 55 | Chuva de cristais: também invoca a Tempestade de Areia por 4 rodadas (vale mesmo se errar). | golpe mágico para o Cocórak: vale pela tempestade |
| Sepultamento do Deserto | Cocórak nv 50 | 200 / 100 | 180 / 90 | Golpe físico de Terra, o mais forte do Cocórak: poder 220 contra alvo preso pela Prisão das Areias. Também invoca Tempestade de Areia por 4 rodadas (golpes de Terra +25%, de Ar −25%). | custo: 100 nas tabelas, 80 na regra de invocação; ficou 90. Com a Fúria do Deserto (+30%) o poder 200 derrubava de um golpe só |
| Tambor da Areia | Cocórak nv 9 | — / 30 | — / 20 | Invoca a Tempestade de Areia por 5 rodadas: Terra +25%, Ar −25%; galetos de Terra com +10% de Defesa Física. | clima: custo 20 do banco |
| Muralha Escavada | Cocórrego nv 33, Cocórak nv 25 | — / 35 | — / 30 | Muralha: o próximo golpe físico recebido causa 50% menos dano (65% na Tempestade de Areia). | −30% não pagava a ação |
| Pedra de Revezamento | Cocórrego (Mestre), Cocórak (Mestre) | — / 35 | — / 35 | Troca por um aliado da reserva e passa para ele os bônus do usuário. | 3ª troca com bônus pequeno; vira o revezamento de bônus |
| Areia nos Encaixes | Cocórak (Mestre) | — / 55 | — / 35 | Areia nas juntas: −25% de Agilidade e −20% de Defesa Física do adversário por 3 ações (−35% e −30% na Tempestade de Areia). | −22% por 1 ação com tempestade obrigatória |
| Quebra-Ímpeto | Cocórak (Mestre) | — / 70 | — / 35 | Quebra o ímpeto: o adversário perde 35 de fôlego (50 se estiver com estado negativo). | 5º redutor de Ataque Físico |
| Couraça de Lodo | Cocórak (Mestre) | — / 35 | — / 35 | Couraça de lodo: +40% de Defesa Física e +20% de Defesa Mágica por 4 ações. | números baixos |
| Couraça do Subsolo | Cocórrego (Mestre) | — / 45 | — / 40 | Couraça do subsolo: +40% de Defesa Física até sair de campo (e mais força nos golpes que usam a Defesa). | +22% por 2 ações; agora monta o Cocórrego |
| Fúria da Bigorna | Cocórak (Mestre) | — / 65 | — / 40 | Carrega a bigorna: o próximo golpe físico causa +70% de dano; até lá, −20% nas Defesas. | +35% de Ataque ≈ +15% de dano |
| Ninho de Pedregulhos | Cocórak (Mestre) | — / 45 | — / 40 | Pedregulhos no lado do adversário: quem entrar perde 12% do Vigor. | pega também quem entra depois de nocaute |
| Pátio Sem Saída | Cocórak (Mestre) | — / 50 | — / 40 | Cerca o adversário: ele não pode trocar por 3 rodadas. | custo e duração |
| Fissura Absoluta | Cocórak (Mestre) | — / 70 | — / 45 | Exige adversário com estado negativo: −35% de Defesa Física e Mágica dele por 2 ações. | 4º redutor de 25%; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Trono de Cascalho | Cocórak (Mestre) | — / 70 | — / 45 | Exige Tempestade de Areia: +30% de dano e +30% de Defesa Física e Mágica por 3 ações. | números baixos |

## Ar

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Sopro Circular | Pirococó (Mestre) | 40 / 0 | 40 / 0 | Projétil de vento básico: poder 55 na Ventania. Não gasta fôlego. | mantido (o básico do clima) |
| Asa Riscante | Cocórion nv 5 | 40 / 0 | 20 / 0 | Duas asadas rápidas: acerta sempre 2 vezes. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição) |
| Assobio Rasante | Pirococó nv 29 | 65 / 25 | 70 / 25 | Assobio que atrapalha: o adversário perde 10 de fôlego. | redutor de 8% repetido |
| Pluma de Corte | Cocórion nv 13 | 60 / 25 | 65 / 25 | Corte certeiro: não pode ser esquivado. | redutor de 10% por 1 ação; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Rasante Ressonante | Cocórion (Mestre) | 60 / 30 | 60 / 30 | O som marca o alvo: o próximo golpe do usuário causa +30% de dano. | a marca de alvo vira bônus no próximo golpe |
| Corte de Corrente | Cocórion (Mestre) | 65 / 30 | 75 / 30 | Corte de vento: poder 95 na Ventania. | golpe mágico para o Cocórion (Ataque Mágico 30): vira físico |
| Espinho de Pressão | Pirococó (Mestre) | 85 / 35 | 75 / 35 | Pressão no fôlego: poder 105 se o adversário tiver menos fôlego que o usuário. | dependia de ter esquivado no turno anterior; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Bicada Turbilhão | Cocórion nv 21 | 80 / 35 | 80 / 35 | Bicada em turbilhão que empolga: +15 na sua Torcida ao acertar. | dependia do adversário ter usado suporte (o indomado quase nunca usa); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida |
| Colapso Sonoro | Cocórion (Mestre) | 85 / 45 · Tontura 20% | 65 / 35 · Tontura 40% | Estrondo: 40% de chance de Tontura. | golpe mágico para o Cocórion: vale pelo estado |
| Lâminas de Vento | Cocórion nv 17 | 85 / 50 | 80 / 45 | Golpe físico de Ar com 50% de chance própria de acertar duas vezes, além da chance normal pela Agilidade. | assinatura abaixo da curva |
| Rasgo de Altitude | Cocórion nv 33 | 100 / 50 · Tontura 15% | 100 / 50 | Ataca do alto e sobe de novo: +25 de esquiva até a próxima ação. | 2º golpe de Tontura do kit |
| Dança dos Vendavais | Cocórion nv 37 | 120 / 70 | 110 / 60 | Dança de ataque: depois do golpe, +25% de Agilidade e +15% de dano por 2 ações. | assinatura sem efeito nenhum |
| Queda do Falcão | Cocórion nv 44 | 125 / 70 | 120 / 65 | Mergulho de caça: poder 160 contra adversário com menos da metade do Vigor. | mesma condição do Julgamento dos Céus; vira o golpe de finalizar |
| Assobio dos Quatro Ventos | Pirococó (Mestre), Cocórion nv 9 | — / 30 | — / 20 | Invoca a Ventania por 5 rodadas: Ar +25%, Planta −25%; galetos de Ar com +10% de Defesa Mágica. | clima: custo 20 do banco |
| Corrente de Evasão | Cocórion nv 25 | — / 35 | — / 30 | +20 de esquiva por 2 ações; ao se esquivar, recupera 15 de fôlego. | +8 de esquiva quase não se notava |
| Túnel de Retorno | Cocórion (Mestre) | — / 35 | — / 30 | Age antes do adversário: troca por um aliado da reserva, que entra com +25% de Agilidade por 2 ações. | troca lenta e com bônus pequeno |
| Ruído Branco | Cocórion (Mestre) | — / 40 | — / 30 | Chiado: o próximo ataque do adversário causa 50% menos dano. | −15% não pagava a ação |
| Passo de Vendaval | Cocórion nv 41 | — / 45 | — / 35 | +40% de Agilidade até sair de campo. | +22% por 2 ações |
| Rugido de Sufoco | Cocórion (Mestre) | — / 65 | — / 35 | Rugido que intimida: os golpes do adversário causam 30% menos dano por 3 ações. | só funcionava se o alvo tivesse usado golpe físico |
| Tempestade Interior | Pirococó (Mestre) | — / 70 | — / 40 | Exige Ventania: +30% de dano e +30% de Agilidade por 3 ações. | números baixos |
| Redemoinho de Penas | Cocórion (Mestre) | — / 45 | — / 40 | Redemoinho no lado do adversário: quem entrar perde 30 de fôlego. | armadilha de −12% repetida |
| Ruído de Barragem | Cocórion (Mestre) | — / 45 | — / 40 | Barulho ensurdecedor: 70% de chance de Tontura. | redutor de 18% repetido |
| Caçada Cortavento | Cocórion nv 47 | — / 60 | — / 45 | Postura de caça: +40% de dano e +20% de Agilidade por 3 ações. | +18% de Ataque por 2 ações |
| Dança do Zênite | Cocórion (Mestre) | — / 75 | — / 45 | Exige Ventania: +40% de Agilidade, +20 de esquiva e +20% de dano por 3 ações. | números baixos |

## Elétrico

| Golpe | Quem aprende | Antes | Depois | O que faz agora | Por quê |
|---|---|---|---|---|---|
| Arco de Faísca | Pirococó (Mestre) | 40 / 0 | 40 / 0 · Choque 10% | Faísca básica: 10% de chance de Choque. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição); nenhum golpe aplicava Choque |
| Bicada Elétrica | Cocórion (Mestre) | 40 / 0 | 40 / 0 · Choque 10% | Bicada elétrica básica: 10% de chance de Choque. Não gasta fôlego. | básico repetido (9 básicos davam +10 de poder com condição) |
| Pulso Condutor | Pirococó (Mestre) | 65 / 30 · Tontura 15% | 70 / 30 · Choque 25% | Pulso elétrico: 25% de chance de Choque. | Elétrico dava Tontura; agora dá Choque |
| Espora de Cobre | Cocórion nv 29 | 65 / 30 · Tontura 15% | 70 / 30 · Choque 25% | Espora de cobre: 25% de chance de Choque. | Elétrico dava Tontura; agora dá Choque |
| Investida do Dínamo | Cocórion (Mestre) | 85 / 35 | 85 / 35 | Investida que gera energia: o usuário recupera 15 de fôlego ao acertar. | dependia do alvo estar sem fôlego |
| Cascata de Centelhas | Cocórion (Mestre) | 100 / 50 | 95 / 50 · Choque 30% | Cascata elétrica: 30% de chance de Choque. | redutor de Defesa repetido |
| Martelo do Trovão | Cocórion (Mestre) | 125 / 70 | 125 / 70 · Choque 20% | Martelo do trovão: 20% de chance de Choque. | dano puro sem nada |
| Foco Centelhante | Pirococó (Mestre) | — / 45 | — / 35 | Carrega energia: o próximo golpe mágico causa +60% de dano. | +25% de AtM ≈ +12% de dano |

<!-- xp-do-bando: gerado por ferramentas/conta_xp.py -->
## XP do Bando (31/12/2026)

Conta do cartão 15, *De grão em grão* (`estudos/feedback_jogadores/ESTUDO.md`): quantas vitórias e capturas leva cada nível, antes e depois. Esta seção está em vigor e é gerada por `ferramentas/conta_xp.py --gravar`; os números que se podem mudar estão em `galetocraft_dados/xp_bando.json`.

**Subir de nível ficou 3 vezes mais fácil (31/12/2026, 0.21.0, pedido do dono: "o xp está muito difícil de ganhar").** Toda vitória, captura e cartela paga 3 vezes o que pagava. A curva dos níveis é a mesma, e nenhum galeto que já existe muda de nível. Captura repetida passou de 25% para 50%, e trabalhar também ensina: cada serviço, na base ou ao lado da pessoa, vale 1% da vitória contra um Caipira do nível dele. Cem blocos, uma vitória.

**Pagar melhor no mato (24/12/2026, resposta do dono).** A vitória vale pelo nível do seu galeto, e não mais pelo de quem ele venceu: contra alguém do mesmo nível nada mudou; contra alguém bem mais fraco ela paga a metade disso, em vez de quase nada. Um nível 100 que vence um Caipira do 50 ganha 2.286 de XP. E um trio paga os três: cada galeto que o Mestre, o galista ou o espantalho traz conta como uma vitória, como a Têmpera já contava. A conta: `(25 + 15 × o maior dos dois níveis) × raridade × ajuste × 3`, com o ajuste de 0,5 (17 níveis ou mais abaixo) a 1,5 (17 ou mais acima).

| Quem | Antes | Agora |
|---|---|---|
| Entrou em campo e venceu | 100% da vitória | 100% |
| Ficou de fora, no Bando | nada | 50% (o jogador pode desligar) |
| Captura de espécie nova no Galetário | nada | 100% de uma vitória contra aquele galeto |
| Captura de espécie repetida | nada | 50% de uma conta menor, que só olha o nível dele |
| Um serviço, na base ou ao lado da pessoa | nada | 1% da vitória contra um Caipira do nível dele |

Na captura vale a mesma divisão: quem lutou leva o valor cheio e o resto do Bando 50% dele. Fora da Rinha, o primeiro do Bando conta como quem lutou. O recém-capturado e quem está na Caixa não ganham. O amigo na arquibancada leva 50% da vitória, até o que ganharia vencendo um Caipira do nível do mais forte dele.

A captura repetida não usa a conta da vitória porque não custa luta nenhuma: com ela, passar a Pena em galeto fraco seria o melhor treino do jogo.

**Como ler:** vitórias ou capturas contra um Caipira do nível em que ele nasce (até 5 acima ou abaixo do mais forte do Bando, sem passar do 44), na média e vencendo todas. Raçudo vale 1,25 vez, Campeão 1,9, Encantado 2,3 e Lenda 2,8. Captura de espécie nova conta como uma vitória. **Antes** do cartão 15, quem assiste nunca subia, e captura não dava XP a ninguém.

| Do nível | XP que falta | Vitórias de quem luta | Vitórias de quem assiste | Capturas repetidas, quem lutou | Capturas repetidas, quem assistiu |
|---|--:|--:|--:|--:|--:|
| 5 ao 10 | 1.315 | 3 | 6 | 7 | 13 |
| 10 ao 15 | 3.165 | 5 | 10 | 11 | 21 |
| 15 ao 20 | 5.765 | 7 | 13 | 14 | 28 |
| 20 ao 25 | 9.115 | 9 | 17 | 17 | 34 |
| 25 ao 30 | 13.215 | 10 | 20 | 21 | 41 |
| 30 ao 35 | 18.065 | 12 | 23 | 24 | 48 |
| 35 ao 40 | 23.665 | 14 | 27 | 28 | 55 |
| 40 ao 45 | 30.015 | 16 | 32 | 34 | 67 |
| 45 ao 50 | 37.115 | 20 | 39 | 43 | 85 |
| 50 ao 60 | 98.530 | 69 | 138 | 208 | 416 |
| 60 ao 70 | 135.930 | 92 | 183 | 516 | 1.033 |
| 70 ao 80 | 179.330 | 105 | 210 | 788 | 1.577 |
| 80 ao 90 | 228.730 | 118 | 236 | 1.005 | 2.012 |
| 90 ao 100 | 284.130 | 132 | 263 | 1.248 | 2.499 |
| 5 ao 50 | 141.435 | 92 | 183 | 194 | 387 |
| 5 ao 100 | 1.068.085 | 606 | 1.211 | 3.954 | 7.920 |

**O Bando andando junto.** Todos começam no nível 5 e o mesmo galeto luta sempre:

| Quem luta chega ao nível | Vitórias | Quem só assistiu, antes | Quem só assistiu, agora |
|---|--:|--:|--:|
| 10 | 3 | 5 | 8 |
| 20 | 15 | 5 | 16 |
| 30 | 33 | 5 | 23 |
| 40 | 57 | 5 | 31 |
| 50 | 92 | 5 | 39 |
| 75 | 303 | 5 | 59 |
| 100 | 606 | 5 | 78 |

### O mato acompanha o Bando até o 50

Desde 02/01/2027 o nível do mato fica em volta do mais forte do Bando, como no Cobblemon (`estudos/niveis_do_mato/ESTUDO.md`), dentro da faixa de cada raridade: Caipira do 1 ao 44, Raçudo do 8 ao 47, Campeão do 16 ao 49 e Encantado do 24 ao 50. Passando disso, o Bando só encontra gente mais fraca, e a vitória contra ela ainda vale pelo menos a metade da de um igual. As contas daqui são contra Caipiras, um de cada vez. Quem vence um bando de três leva as três vitórias.

A cartela paga a cada um do Bando a vitória contra um Caipira do nível do mais forte. A segunda coluna supõe uma cartela a cada 3 lutas. No ensaio com o motor, quem mira nas metas fecha uma a cada 2; quem repete sempre o melhor golpe, sem olhar para ela, quase nunca fecha. As outras colunas, e as tabelas de cima, não contam a cartela.

| Do nível | No mato, vencendo quem vier | No mato, vencendo quem vier, com a cartela | Contra alguém sempre do seu nível |
|---|--:|--:|--:|
| 5 ao 10 | 3 | 3 | 4 |
| 10 ao 20 | 12 | 9 | 13 |
| 20 ao 30 | 18 | 14 | 19 |
| 30 ao 40 | 25 | 19 | 26 |
| 40 ao 50 | 36 | 26 | 33 |
| 50 ao 60 | 69 | 44 | 39 |
| 60 ao 70 | 92 | 55 | 46 |
| 70 ao 80 | 105 | 63 | 53 |
| 80 ao 90 | 118 | 71 | 59 |
| 90 ao 100 | 132 | 79 | 66 |
| 5 ao 50 | 92 | 70 | 93 |
| 50 ao 100 | 514 | 311 | 262 |

A última coluna conta galetos vencidos, e é a dos adversários que acompanham o jogador: o Mestre (no nível do mais forte do Bando) e a cadeira de macarrão (uma vez por noite, cada Mestre) trazem três por Rinha; o espantalho de um amigo, o trio dele, uma vez por dia; o galista, dois, na média dos três que lutam. Do 5 ao 50 são 31 Rinhas contra trios, e do 50 ao 100, 88. A exceção do mato é a Lenda, sempre no 50: vencê-la vale 6.510 de XP para quem está no 50, contra 2.325 de um Caipira do 50.

### Por que esses valores

- **Quem luta leva a vitória inteira.** O 100% não mudou; o que mudou é que ninguém do Bando fica parado.
- **Somando o Bando inteiro, cada vitória rende no máximo 3 vezes o que rendia,** e só quando um galeto luta sozinho. Com três em campo, 1,3 vez.
- **Trocar para dar XP já existia e continua melhor.** Um galeto do nível 5 no Bando de um nível 50 chega ao 30 em 21 vitórias entrando em campo uma vez por Rinha (como antes) e em 42 só assistindo.
- **Captura não soma, troca.** O capturado sai do mundo e o vencido corre para o mato: cada indomado rende uma vitória ou uma captura, nunca as duas. Do 5 ao 50 só capturando repetidos seriam 194 capturas, contra 92 vitórias.
- **Espécie nova acaba.** As 52 espécies juntas valem umas 84 vitórias contra Caipira, 91% do caminho do 5 ao 50, uma vez só por jogador.
- **Fora da Rinha não há bônus de azarão.** A conta usa o nível mais alto do Bando, e não o do primeiro: sem isso, um galeto fraco na frente levaria 1,5 vez a XP por uma captura sem luta nenhuma.
- **Quem não paga continua não pagando:** Rinha de nível fixo e desafio sem XP não dão nada a ninguém, nem a quem assiste.
<!-- fim: xp-do-bando -->

## Compadres de espiga (23/12/2026)

Conta do cartão 12: um galeto aprende um golpe de outro do Bando, até de um elemento que a espécie dele nunca teria. Esta seção está em vigor. Os dois números do limite estão em `galetocraft_dados/lacos.json` (`compadres_poder_ate` e `compadres_folego_ate`). Para refazer: `NIVEL=50 CLASSE=0 ferramentas/simular_rinha.sh compadres 24` (CLASSE=0 é o limite escolhido, 1 vai até poder 90 e 2 não tem limite).

**Regra que ficou:** só golpe simples passa de compadre a compadre. Ataque com poder até **60** e apoio que custa até **35 Fôl**. Sem lista de exceções. Continuam fora a assinatura da espécie, o que veio de outro compadre e o que o aluno já sabe.

**Como foi medido:** cada espécie luta contra as outras com o motor do jogo, primeiro só com o que aprende sozinha, depois com o melhor golpe de Mestre dela e depois com o melhor golpe que um compadre poderia ensinar. O número é a % de vitórias; a sobra do sorteio fica em 1 ou 2 pontos. Níveis 12 e 50.

| Galeto | Sem nada (12) | Melhor de Mestre (12) | Compadre sem limite (12) | **Compadre com limite (12)** | Sem nada (50) | Melhor de Mestre (50) | Compadre sem limite (50) | **Compadre com limite (50)** |
|---|--:|--:|--:|--:|--:|--:|--:|--:|
| Pirococó | 86 | 98 | 98 | **96** | 80 | 86 | 92 | **90** |
| Cocórrego | 64 | 78 | 95 | **92** | 76 | 81 | 83 | **82** |
| Esporocó | 74 | 86 | 96 | **90** | 51 | 63 | 73 | **67** |
| Cocórak | 62 | 88 | 89 | **85** | 76 | 79 | 82 | **80** |
| Cocórion | 86 | 95 | 97 | **95** | 75 | 82 | 89 | **83** |
| Cocórvolt | 68 | 89 | 91 | **88** | 68 | 74 | 75 | **72** |
| Taturico | 36 | 59 | 72 | **72** | 42 | 43 | 55 | **49** |
| Axococó | 54 | 72 | 76 | **75** | 48 | 48 | 58 | **58** |
| Vagaló | 28 | 49 | 67 | **60** | 30 | 31 | 51 | **44** |
| Morcegalo | 46 | 68 | 80 | **80** | 47 | 56 | 65 | **60** |
| Espinhocó | 49 | 73 | 84 | **77** | 41 | 52 | 52 | **50** |
| Salambrasa | 62 | 79 | 84 | **76** | 45 | 49 | 51 | **50** |
| Quartzaló | 49 | 73 | 74 | **70** | 52 | 58 | 58 | **58** |
| Carangocó | 39 | 60 | 65 | **62** | 46 | 49 | 56 | **55** |
| Faíscocó | 45 | 70 | 78 | **75** | 40 | 50 | 52 | **48** |
| Libelocó | 31 | 54 | 62 | **62** | 37 | 43 | 49 | **48** |
| Castorocó | 44 | 64 | 76 | **75** | 43 | 47 | 55 | **55** |
| Mariposocó | 53 | 74 | 81 | **81** | 43 | 43 | 49 | **48** |
| Renacocó | 93 | 97 | 100 | **99** | 78 | 78 | 83 | **80** |
| Frankocó | 84 | 96 | 97 | **96** | 74 | 78 | 85 | **79** |
| Cabacocó | 76 | 85 | 89 | **84** | 66 | 70 | 74 | **70** |
| Sirenocó | 78 | 86 | 93 | **89** | 75 | 75 | 80 | **79** |
| Quetzalcocó | 97 | 100 | 99 | **99** | 85 | 91 | 93 | **91** |
| Wukocó | 88 | 98 | 97 | **95** | 83 | 84 | 83 | **83** |

**O que passaria do limite.** O teto usado foi o galeto mais forte que já existe hoje: Quetzalcocó com golpe de Mestre, 91% no nível 50.

- **Sem limite nenhum, dois passam:** Quetzalcocó (93%, com Fenda da Garganta, Terra 90) e Pirococó (92%, com Redemoinho Exaustivo, apoio de Água). Cocórion chega perto (89%, com Ombro de Cascalho, Terra 80).
- **Limitar só em poder 90 não resolve:** os melhores golpes emprestados têm poder 70 e 80, e os mesmos dois continuam passando.
- **Com poder até 60 e apoio até 35 Fôl, ninguém passa:** Quetzalcocó empata com o que já fazia com um Mestre (91%) e Pirococó fica em 90%.

**O que sobra de ganho, e por que fica assim**

- **Quem mais ganha é quem mais perdia.** No nível 50, Vagaló vai de 30% a 44%, Esporocó de 51% a 67% e Morcegalo de 47% a 60%. A distância entre o melhor e o pior galeto diminui.
- **No nível 12 todo golpe a mais pesa muito,** porque o galeto ainda sabe poucos: um golpe de Mestre já dá de 8 a 27 pontos a quase todos. O de compadre dá de 8 a 14 pontos a mais que o de Mestre a Cocórrego, Taturico, Vagaló, Morcegalo, Castorocó e Libelocó, e um pouco menos a Cocórak, Salambrasa e Quartzaló.
- **Fica de olho em Cinzas da Discórdia** (apoio de Fogo, 30 Fôl, Chamusca garantida): é o melhor empréstimo de mais da metade das espécies no nível 12. Isso é força do próprio golpe, que os Mestres já ensinam; se incomodar, o conserto é nele, e não uma exceção aqui.

<!-- captura: gerado por ferramentas/conta_captura.py -->
## Captura com a Pena (24/12/2026)

Pedido do dono: penas "mais bonitas visualmente e equilibradas na gameplay". Esta seção está em vigor e é gerada por `ferramentas/conta_captura.py --gravar`; os números que se podem mudar estão em `galetocraft_dados/penas.json`. A soma aparece só aqui: no jogo não há porcentagem na mira.

**O que mudou.** Antes a Pena podia ser usada no mesmo galeto quantas vezes o jogador quisesse, sem espera: todo mundo vinha, era só continuar clicando. Agora são 3 tentativas em cada galeto. Cada uma vale alguma coisa, o erro ajuda a próxima, e quem errou as 3 ainda tem a Rinha.

| A soma, de 10 em 10 | Quanto |
|---|--:|
| Base, com a Pena no nível 1 | Caipira 50, Raçudo 40, Campeão 20, Encantado 10 |
| Cada nível da Pena acima do 1 (sobe a cada 5 espécies diferentes capturadas) | +10 |
| Cada vez que o mesmo galeto já escapou de você hoje | +10 |
| Pena especial na hora certa (a de Primeira: +50) | +30 |
| Na Rinha, com o Vigor dele na metade ou menos | +20 |
| Na Rinha, com o Vigor dele num quarto ou menos (vale só o maior) | +40 |
| Na Rinha, com qualquer estado ruim nele | +10 |
| Última Pena: ele perdeu a Rinha e está tonto | +40 |
| A cada 10 níveis inteiros que ele tem acima do mais forte do seu Bando | −20 |

A soma nunca passa de 90. Com menos de 10, a Pena nem tenta, avisa e não gasta tentativa. Captura certa, sem soma: rival de crista baixa, estreia do inicial, Lenda vencida e Pena Mestra (menos em Lenda).

**O que isso dá,** contra um galeto que não é mais forte que o Bando e sem pena especial:

| Galeto | Pena | Uma Pena | As três no mato | Três na Rinha, com o Vigor num quarto | Cismou, venceu a Rinha e usou a última Pena |
|---|--:|--:|--:|--:|--:|
| Caipira | 1 | 50% | 94% | 99% | 99% |
| Caipira | 3 | 70% | 99% | 99% | 99% |
| Caipira | 5 | 90% | 99% | 99% | 99% |
| Raçudo | 1 | 40% | 88% | 99% | 99% |
| Raçudo | 3 | 60% | 98% | 99% | 99% |
| Raçudo | 5 | 80% | 99% | 99% | 99% |
| Campeão | 1 | 20% | 66% | 98% | 97% |
| Campeão | 3 | 40% | 88% | 99% | 99% |
| Campeão | 5 | 60% | 98% | 99% | 99% |
| Encantado | 1 | 10% | 50% | 94% | 90% |
| Encantado | 3 | 30% | 79% | 99% | 98% |
| Encantado | 5 | 50% | 94% | 99% | 99% |

**Como ler:** a coluna das três no mato já conta que cada erro ajuda a tentativa seguinte. Com uma Pena especial na hora certa, um Encantado e a Pena no nível 1 passam de 10% para 40% na primeira tentativa.

### De quantas em quantas horas vem a Lenda

O Quetzalcocó aparece com 2% de chance por minuto enquanto troveja, para quem está em selva ou montanha e já tem galetos dos seis elementos. Contado com o relógio do clima do Minecraft: troveja 1,4% do tempo, são 1,6 temporais a cada 10 horas de jogo, de 5 minutos em média, e ele vem em 1 de cada 10. O dono pediu, em 25/12, "uma aparição extremamente rara", sem limite de quantas vezes no mesmo mundo.

| Chance por minuto de temporal | Metade das vezes, em até | Média | 9 em cada 10 vezes, em até |
|---|--:|--:|--:|
| 10% (até a 0.4.0) | 11 h | 15 h | 35 h |
| 5% | 19 h | 27 h | 59 h |
| **2% (como ficou)** | **42 h** | **61 h** | **142 h** |
| 1% | 83 h | 121 h | 281 h |

São horas de jogo no lugar certo: quem corre para a montanha quando o tempo fecha gasta menos, e quem está longe perde aquele temporal. O número está em `habitats.json`, em `chance_por_minuto`.
<!-- fim: captura -->

## As cinco fichas do dono (28/12/2026)

Vitórias em %, antes → depois, com o kit automático e quem luta escolhendo sempre o golpe de maior efeito na hora. No 1 contra 1, cada espécie enfrenta todas as outras (30 lutas por par). No 3 contra 3, ela leva dois galetos sorteados contra três sorteados (250 lutas; a média das espécies é 73 no nível 12, 65 no 25 e 70 no 50). A margem é de uns 3 pontos.

| Galeto | 1 contra 1, nível 50 | 3 contra 3, nível 12 | nível 25 | nível 50 |
|---|---|---|---|---|
| Wukocó (Lenda) | 84 → **91** | 88 → 97 | 84 → 92 | 87 → 93 |
| Karakanto | 61 → **52** | 75 → 75 | 68 → 68 | 72 → 68 |
| Alvorante | 74 → **67** | 82 → 79 | 77 → 72 | 80 → 74 |
| Cisnevão | 51 → **56** | 74 → 84 | 57 → 68 | 67 → 72 |
| Corvéu | 47 → **75** | 80 → 76 | 67 → 75 | 67 → 79 |
| Quetzalcocó, para comparar | 87 → 84 | 94 → 90 | 88 → 85 | 90 → 85 |

- **Wukocó** passou o Quetzalcocó e é o galeto mais forte do jogo.
- **Corvéu** é o Encantado mais forte no 1 contra 1, empatado com o Pirococó (75%), e um dos três melhores no 3 contra 3.
- **Alvorante** tinha caído para 61% (73, 67 e 69 no 3 contra 3), e o dono pediu o ajuste no mesmo dia: agora ele entra em campo com a Lua no céu e recupera 40 de fôlego quando o Eclipse chega. A tabela já mostra o depois. Quem alterna físico e mágico, em vez de só bater com o mais forte, vence **75%** no 1 contra 1 do nível 50, no nível dos Encantados mais fortes.
- **Wukocó e Corvéu** ficaram como estão nas fichas: o primeiro é Lenda e mais difícil de vencer, e o segundo ainda vai ser jogado por gente antes de qualquer mudança.
- **Karakanto** também caiu no 1 contra 1. Suporte de controle aparece pouco num ensaio que só ataca.
- **O resto do elenco** quase não mudou: a escada continua na mesma dificuldade (degrau 15, no nível 12: 56% antes e depois, com 3.000 lutas).

**A luta das duas Lendas** (nível 80, 200 lutas; bando de três escolhido a dedo, sem comida e com comida):

| Nível do bando | Quetzalcocó | Wukocó |
|---|---|---|
| 60 | 15% e 27% | 8% e 15% |
| 70 | 35% e 51% | 20% e 33% |
| 80 | 56% e 69% | 35% e 45% |
| 90 | 72% e 87% | 43% e 55% |
| 100 | 81% e 90% | 54% e 64% |

Refaz com `ferramentas/simular_rinha.sh especies 30` e `ferramentas/simular_rinha.sh chefes 200 lenda rei`.

## Sobrevivência: quanto rende o mundo (28/12/2026)

Medido no Minecraft, em mundos novos, com as provas Sobrevivencia e SobrevivenciaMundo.

| O quê | Quanto |
|---|---|
| Ninhos cheios numa área de 161 × 161 blocos | superfície em terra firme 4 a 5; cavernas 3 a 16; mar 0; Nether 6; Fim 4 |
| Visitas em 6 minutos, parado | caverna 6 (4 bravas); Nether 14 (11 bravas); Fim 9 (todas bravas) |
| Bravo no nível 10, sem armadura | tira 1 coração e meio por bicada e desiste em 5 golpes de espada de ferro |
| Capim que dá espiga | 5 em 100 |

- **Itens do Minecraft sem caminho nenhum** (o mod tira os bichos, e com eles o que eles davam): eram 68, contando receitas, baús e o balaio; ficaram menos de 40. O que sobrou é carne de outros bichos, ovos coloridos, cabeças, estampas e discos.
- **O raro não depende só de sorte:** o Galetário diz quem deixa o quê, e a chance dobra num bravo.
- **O calmo não vira caça.** Quem quer carne vence uma Rinha ou enfrenta um bravo.

## Reprodução: quanto o Sangue sobe (28/12/2026)

Simulação (1.500 vezes) de quem captura dez no mato, cruza os dois melhores, choca três ovos por geração e escolhe sempre o melhor atributo em "Puxou a quem?". O Sangue vai de 6 a 240, somando os seis atributos; no mato a média é 123. A conta não olha se é macho ou fêmea, então na prática é um pouco mais lento.

| Gerações | Soma do Sangue |
|---|---|
| começo (o melhor dos dez do mato) | 167 |
| 1 | 179 |
| 5 | 198 |
| 10 | 208 |
| 15 | 213 |

- **Por que um garantido só e 50 em 100 nos outros:** quem cria sobe sempre, mas o galeto perfeito não sai em uma tarde. O treino e o nível continuam pesando mais.
- **Nível 1 e 5 milhos:** o filhote não é atalho para lutar hoje. É projeto para depois.
- **O golpe ensinado divide a vaga com o de compadre.** Ninguém entra na Rinha com dois golpes de fora.
- **Lenda não faz ninho.** Continua sendo a que se acha uma vez.

### Com o piso e a anilha da 0.9.0 (28/12/2026)

O piso faz a linhagem longa render: o melhor da oitava geração passa de 200 para 230 de Sangue (de 240), na conta de `estudos/reproducao/simula_ninho.py`. Antes de ligar, medimos quanto isso pesa na Rinha com o motor de verdade (`ferramentas/simular_rinha.sh sangue 4`, nível 50, perto de 3.800 lutas em cada número das cinco primeiras colunas). Vitórias em 100:

| Soma do Sangue | contra a mesma espécie, do mato | contra todas, do mato | da mesma espécie com +5 níveis | com +10 | com +15 | contra o elemento que a vence |
|---|---|---|---|---|---|---|
| sorteada, como no mato | 52 | 51 | 30 | 16 | 8 | 23 |
| 167 (o melhor de dez do mato) | 64 | 54 | 41 | 22 | 11 | 28 |
| 200 (8ª geração sem piso) | 75 | 56 | 52 | 31 | 15 | 30 |
| **230 (8ª geração com piso)** | **83** | **58** | **62** | **39** | **22** | **32** |
| 240 (perfeito) | 86 | 59 | 65 | 42 | 25 | 32 |

- **O piso pode ficar:** contra todas as espécies, ele muda 2 lutas em 100. O que decide continua sendo a espécie, os golpes e o elemento.
- **Dez níveis a mais vencem o melhor Sangue** (39 em 100), e o elemento certo também (32 em 100). Criar é vantagem, não atalho.
- **Na luta entre dois iguais, o Sangue pesa** (83 em 100). É o prêmio de oito gerações, e só aparece aí.

## O Alectarion (28/12/2026, versão 0.10.0)

Ficha do dono, sem mudar número nenhum. Kit automático, e quem luta escolhe sempre o golpe de maior efeito na hora. No 1 contra 1 ele enfrenta as outras 31 espécies (30 lutas por par). No 3 contra 3 leva dois sorteados contra três sorteados (400 lutas por espécie; sorteio novo, então os números não se comparam com os da tabela de cima).

| Galeto | 1 contra 1, nível 50 | 3 contra 3, nível 12 | nível 25 | nível 50 |
|---|---|---|---|---|
| **Alectarion** | **70** (9º de 32) | 71 (5º) | 69 (6º) | 66 (10º) |
| Corvéu, para comparar | 76 | 68 | 72 | 74 |
| Cisnevão, para comparar | 54 | 71 | 63 | 62 |
| Média das 32 espécies | 50 | 59 | 59 | 61 |

- **Fica no meio dos mais fortes**, abaixo das duas Lendas, do Corvéu, do Sirenocó e do Pirococó. Não pede ajuste.
- **É o que mais demora a cair:** 4,2 rodadas por luta, a maior marca do elenco. É a Adaptação fazendo o papel dela.
- **Tem quem o vença sempre:** no ensaio ele perdeu todas as 30 lutas para o Cocórrego, para o Cocórion e para o Sirenocó. A coroa só ajuda da segunda pancada em diante.
- O ensaio só ataca, então o **Véu de Penas** aparece pouco. Na mão de quem joga ele pode render mais que isso.

## O Quetzalcocó sem o Nexo (28/12/2026, versão 0.10.1)

O Nexo era o terceiro elemento dele e cortava pela metade o Fogo e o Gelo. Sem ele, os dois passam a tirar 4×. A passiva ganhou o vento que desvia: na Ventania, golpe super eficaz causa 50% menos dano nele.

| | Com o Nexo | Sem o Nexo, passiva antiga | **Sem o Nexo, passiva nova** |
|---|---|---|---|
| 1 contra 1, nível 50 | 84% | 68% | **80%** |
| Lenda (80) contra um bando escolhido de nível 60 | 18% | 66% | **17%** |
| nível 70 | 35% | 79% | **38%** |
| nível 80 | 54% | 84% | **53%** |
| nível 90 | 68% | 89% | **66%** |
| nível 100 | 81% | 93% | **77%** |

As linhas da Lenda são as vitórias do jogador, sem comida, em 200 lutas; diferenças de 3 ou 4 pontos são sorte do ensaio.

- **O elenco quase não mudou.** Ele continua em segundo no 1 contra 1, atrás do Wukocó (91%).
- **Quem o vence sempre no ensaio:** Faíscocó, Renacocó e Cisnevão. São os golpes de Fogo e de Gelo.
- **Trocar o clima vale mais do que antes:** além de tirar o bônus dos golpes dele, dobra o que Fogo, Gelo e Ar causam.

## As primeiras formas (28/12/2026, versões 0.11.0 e 0.12.0)

Ficha provisória: 60% dos atributos da adulta e os golpes dela, menos os três que são só da adulta. No 1 contra 1, nível 30, contra as outras 39 espécies (30 lutas por par, `-Dformas=todas -- especies 30`):

| Primeira forma | Vence | A adulta dela |
|---|---|---|
| Ventisco | 43% | Cocórion, 73% |
| Marulino | 35% | Cocórrego, 77% |
| Corvino | 33% | Corvéu, 79% |
| Trovim | 32% | Cocórvolt, 61% |
| Cisneve | 29% | Cisnevão, 60% |
| Dunico | 26% | Cocórak, 68% |
| Cinerim | 23% | Pirococó, 79% |
| Oleana | 22% | Esporocó, 51% |

- **Servem para começar, não para ficar:** todas ficam bem abaixo da adulta delas no mesmo nível. O Ventisco é o que mais vence, por ser o mais rápido.
- **As tabelas de cima continuam só com as 32 adultas.** O simulador deixa as primeiras formas de fora, a não ser que se peça: elas subiriam a média de todo mundo.

## Os 30 itens de combate (31/12/2026, versão 0.22.0)

A tabela com quanto cada um pesa, nos níveis 12, 25 e 50, está no [COMBATE.md](COMBATE.md#comida-marmita-e-adereço). O que ficou decidido:

- **Os números são os que o dono aprovou na lista.** Antolhos (+50% de dano num golpe só), Bombinhas (25% do Vigor de quem derrubou) e Poncho (25% menos dano, sem suporte) passam do teto de 8 pontos de vitória que a casa usa para adereço. Ficaram assim de propósito e podem baixar numa linha de `itens.json`.
- **O Quebra-queixo não gasta a vez.** Gastando, quem usava perdia 7 pontos de vitória; sem gastar, fica perto de zero e vale contra quem depende de suporte.
- **De onde vêm:** os onze das vilas só saem na primeira vitória sobre o rival; os outros doze de carregar se repartem entre as três coroas dos chefões, sem repetir, e entre os baús do Minecraft, um por tipo. Ninguém os vende.

## A grande simulação: os 41 galetos, todos contra todos (01/01/2027, versão 0.23.0)

**Pedido do dono:** "Agora faça uma grande simulação de combate envolvendo todos os galetos [...] temos muitas redundâncias em passivas [...] comuns e raros não tem necessidade de cada um ter uma passiva exclusiva deles próprios, balanceie bem cada um dentro da proposta deles, é natural existirem diferenças de força e competitividade e também é natural a raridade superior se sobressair".

**Como foi medido.** O motor de verdade do jogo, sem abrir o Minecraft: `ferramentas/simular_rinha.sh torneio 24`, nos níveis 12, 25 e 50. Cada um dos 41 enfrenta os outros 40 em duelo (com e sem a passiva dele, e abrindo com cada golpe do kit), como galeto do mato (com o hábito dele) e em 3 contra 3 com parceiros sorteados. São cerca de 670 mil Rinhas antes e outras 670 mil depois. A **força** é a média das vitórias nesses três jeitos e nos três níveis; 50% é vencer metade.

| Raridade | Quantos | Antes: do mais fraco ao mais forte | média | Agora: do mais fraco ao mais forte | média |
|---|---|---|---|---|---|
| Caipiras | 12 | 28% a 40% | 33% | **31% a 35%** | **32%** |
| Raçudos | 11 | 31% a 45% | 38% | **35% a 46%** | **41%** |
| Campeões | 3 | 53% a 55% | 54% | **49% a 55%** | **52%** |
| Encantados | 13 | 52% a 71% | 61% | **54% a 67%** | **60%** |
| Lendas | 2 | 82% a 87% | 84% | **80% a 86%** | **83%** |

- **Antes as raridades se misturavam:** o Garnaparte, um Caipira, vencia mais que oito dos onze Raçudos, e havia Encantado abaixo de Campeão. **Agora cada raridade tem a faixa dela**, e as faixas vizinhas só se encostam. Dentro da faixa continua havendo mais fortes e mais fracos.
- **A soma dos atributos é igual para todos da mesma raridade** (370, 430, 505, 550 e 700), e a conta que gera os dados confere isso. O que muda é onde cada um gasta os pontos.

### O que estava repetido nas passivas

| Ideia | Quem tinha |
|---|---|
| "Mais dano em tal caso" | Quartzaló, Cocórvolt, Mariposocó, Vagaló, Faíscocó, Frankocó, Garnaparte, Esporacus, Morcegalo |
| "Recebe menos dano" | Cocórrego, Taturico, Castorocó |
| "Cresce a cada golpe" | Vagaló, Carangocó, Esporacus (e Wukocó e Kintsugema, que ficaram) |
| "Recupera Vigor" | Axococó, Esporocó, Renacocó, Cocórrego |
| "25% de chance de estado em quem bate" | Salambrasa (e Karakanto, que ficou) |
| "Junta tipos de golpe" | Sirenocó (e Alvorante, que ficou) |

Cinco delas ainda quase não mudavam a luta na simulação, e a do Cocórak **tirava** vitórias dele no nível 12: o Vigor que ela gastava pesava mais que o dano.

### O que ficou

- **Oito passivas divididas** entre os 22 Caipiras, Raçudos e primeiras formas: Casca Grossa, Espinhos, Sangue Quente, Pequeno Valente, Oportunista, Bicada Dupla, Cura Ligeira e Osso Duro. Uma frase curta cada uma; quem aprende uma vez reconhece em todos.
- **O Kintsugema é a exceção:** é Raçudo e ficou com as Emendas de Ouro, porque dois golpes só dele gastam as emendas.
- **De Campeão para cima, cada um tem a sua.** Oito foram refeitas para não repetir a de ninguém: Cocórrego, Esporocó, Cocórak, Cocórvolt, Renacocó, Frankocó, Cabacocó e Sirenocó. As outras ficaram como estavam, inclusive as das fichas do dono (Wukocó, Karakanto, Alvorante, Cisnevão, Corvéu e Alectarion).
- **O Vésperon luta sem passiva**, à espera da ficha do dono, e mesmo assim já fica entre os Encantados mais fortes: a passiva dele não precisa ser de dano.

### Atributos que mudaram

Na ordem: Ataque Físico / Mágico, Defesa Física / Mágica, Vigor, Agilidade.

| Galeto | Antes | Agora |
|---|---|---|
| Cocórvolt | 25 / 155 / 55 / 65 / 90 / 160 | 25 / 155 / 55 / 65 / 105 / 145 |
| Vagaló | 25 / 15 / 40 / 50 / 60 / 180 | 55 / 15 / 45 / 50 / 60 / 145 |
| Morcegalo | 50 / 40 / 45 / 90 / 80 / 65 | 65 / 35 / 45 / 85 / 75 / 65 |
| Espinhocó | 95 / 20 / 85 / 55 / 75 / 40 | 100 / 20 / 80 / 50 / 80 / 40 |
| Salambrasa | 90 / 25 / 80 / 50 / 95 / 30 | 100 / 15 / 75 / 50 / 95 / 35 |
| Quartzaló | 45 / 80 / 65 / 65 / 70 / 45 | 40 / 80 / 60 / 65 / 80 / 45 |
| Faíscocó | 60 / 95 / 50 / 55 / 70 / 100 | 30 / 115 / 55 / 60 / 75 / 95 |
| Libelocó | 40 / 74 / 48 / 70 / 60 / 62 | 35 / 84 / 50 / 70 / 66 / 65 |
| Castorocó | 70 / 39 / 90 / 58 / 90 / 27 | 78 / 35 / 86 / 56 / 90 / 25 |
| Mariposocó | 44 / 97 / 49 / 62 / 68 / 68 | 40 / 95 / 45 / 60 / 65 / 65 |
| Frankocó | 110 / 30 / 115 / 85 / 135 / 35 | 115 / 20 / 115 / 85 / 135 / 35 |
| Cabacocó | 25 / 130 / 75 / 115 / 110 / 45 | 25 / 130 / 75 / 115 / 110 / 50 |
| Karakanto | 88 / 62 / 112 / 72 / 95 / 76 | 98 / 42 / 112 / 72 / 105 / 76 |
| Kintsugema | 50 / 70 / 95 / 90 / 95 / 30 | 35 / 85 / 95 / 90 / 95 / 30 |
| Alectarion | 90 / 30 / 130 / 105 / 150 / 45 | 90 / 50 / 125 / 100 / 140 / 45 |
| Trovim | 20 / 120 / 45 / 50 / 70 / 125 | 20 / 120 / 45 / 50 / 80 / 115 |

Os outros ficaram iguais. O Trovim só acompanha o Cocórvolt: a primeira forma usa sempre as proporções da adulta.

### Galeto por galeto

Tudo em % de vitórias; a última coluna são os pontos que a passiva acrescenta no duelo.

| Galeto | Passiva | Duelo, níveis 12 / 25 / 50 | Ele no mato | 3 contra 3 | Força: antes → agora | Quanto a passiva vale |
|---|---|---|---|---|---|---|
| Libelocó | Bicada Dupla | 35 / 33 / 40 | 27 | 42 | 29 → **35** | +6 |
| Carangocó | Casca Grossa | 32 / 39 / 35 | 25 | 42 | 28 → **34** | +16 |
| Axococó | Cura Ligeira | 32 / 38 / 34 | 25 | 42 | 39 → **34** | +9 |
| Espinhocó | Espinhos | 34 / 30 / 30 | 24 | 40 | 35 → **32** | +9 |
| Garnaparte | Pequeno Valente | 23 / 44 / 25 | 26 | 39 | 40 → **32** | +6 |
| Castorocó | Osso Duro | 30 / 42 / 36 | 15 | 44 | 33 → **32** | +12 |
| Morcegalo | Oportunista | 27 / 40 / 35 | 20 | 41 | 37 → **32** | +4 |
| Taturico | Casca Grossa | 26 / 41 / 32 | 23 | 39 | 29 → **32** | +13 |
| Mariposocó | Oportunista | 38 / 22 / 30 | 24 | 39 | 35 → **31** | +4 |
| Salambrasa | Sangue Quente | 31 / 31 / 33 | 22 | 39 | 36 → **31** | +6 |
| Vagaló | Pequeno Valente | 17 / 39 / 37 | 20 | 42 | 31 → **31** | +7 |
| Quartzaló | Espinhos | 34 / 34 / 31 | 19 | 41 | 30 → **31** | +7 |
| Marulino | Cura Ligeira | 38 / 56 / 52 | 42 | 49 | 41 → **46** | +9 |
| Ventisco | Oportunista | 44 / 45 / 48 | 42 | 45 | 45 → **44** | +4 |
| Cisneve | Casca Grossa | 49 / 40 / 48 | 39 | 47 | 34 → **44** | +16 |
| Esporacus | Sangue Quente | 46 / 48 / 48 | 32 | 46 | 43 → **42** | +8 |
| Trovim | Bicada Dupla | 42 / 40 / 50 | 33 | 48 | 36 → **42** | +8 |
| Oleana | Cura Ligeira | 49 / 39 / 33 | 38 | 45 | 38 → **41** | +7 |
| Dunico | Sangue Quente | 45 / 37 / 46 | 34 | 43 | 37 → **40** | +10 |
| Cinerim | Osso Duro | 39 / 32 / 45 | 32 | 46 | 31 → **39** | +12 |
| Kintsugema | Emendas de Ouro | 43 / 49 / 39 | 27 | 45 | 39 → **39** | +11 |
| Corvino | Pequeno Valente | 31 / 43 / 43 | 27 | 43 | 36 → **37** | +8 |
| Faíscocó | Bicada Dupla | 39 / 38 / 28 | 28 | 42 | 36 → **35** | +4 |
| Cabacocó | Maldição do Lar Faminto | 73 / 56 / 45 | 53 | 55 | 55 → **55** | +3 |
| Karakanto | Laca Venenosa | 64 / 64 / 52 | 45 | 51 | 53 → **52** | +6 |
| Frankocó | Instinto de Reconstrução | 55 / 47 / 57 | 45 | 50 | 53 → **49** | +8 |
| Cocórion | Dançarino dos Ventos | 74 / 70 / 67 | 68 | 63 | 70 → **67** | +14 |
| Alectarion | Adaptação | 84 / 68 / 61 | 66 | 56 | 71 → **64** | +15 |
| Corvéu | Ilusão de Penas | 58 / 76 / 75 | 59 | 60 | 67 → **63** | +22 |
| Cocórrego | Maré de Refluxo | 59 / 72 / 72 | 60 | 60 | 59 → **63** | +10 |
| Renacocó | Três Chamas da Vida | 85 / 54 / 73 | 56 | 60 | 63 → **62** | +12 |
| Vésperon | Passiva a escolher | 65 / 76 / 76 | 52 | 60 | 66 → **61** | – |
| Sirenocó | Partitura das Marés | 65 / 62 / 68 | 60 | 59 | 60 → **61** | +0 |
| Cocórak | Fúria do Deserto | 65 / 59 / 73 | 56 | 54 | 52 → **59** | +10 |
| Cocórvolt | Senhor da Tempestade | 55 / 65 / 57 | 52 | 56 | 53 → **56** | +8 |
| Esporocó | Simbiose Venenosa | 56 / 56 / 51 | 61 | 52 | 55 → **56** | +4 |
| Alvorante | Eclipse Total | 57 / 55 / 62 | 55 | 54 | 59 → **56** | +10 |
| Pirococó | Chama Reencarnada | 68 / 48 / 73 | 45 | 57 | 58 → **55** | +20 |
| Cisnevão | Zero Absoluto | 71 / 52 / 53 | 48 | 55 | 57 → **54** | +13 |
| Wukocó | Bastão Indomável | 94 / 91 / 93 | 81 | 83 | 87 → **86** | +4 |
| Quetzalcocó | Soberania dos Ventos Eternos | 91 / 85 / 77 | 78 | 77 | 82 → **80** | +16 |

**Como ler com cuidado:** quem luta na simulação escolhe sempre o golpe de maior efeito na hora. Por isso a passiva da **Sirenocó** aparece valendo zero: o robô nunca fecha a melodia, que pede água, ar e suporte. Na mão de uma pessoa, e no mato, onde o hábito dela canta a melodia inteira, ela vale. O mesmo vale, em parte, para suporte de plano longo.

**Conferido também, antes e depois:** os treinos com os Mestres, a Noite dos sete, a Copa e o trio continuam na mesma dificuldade, dentro da margem do sorteio. A escada do galinheiro ficou uns 4 pontos mais fácil no começo e lá no alto, e quase igual no meio: no degrau 1 um time razoável vence 92 em 100 (eram 89), no degrau 15 vence 56 (eram 59) e no degrau 30 vence 33 (eram 28), com 3.000 lutas por degrau. Para o meio dela não afrouxar, os trios do degrau 14 ao 19 vêm com menos Caipiras, e os do 14 ao 16 jogam um pouco melhor. Os chefes (a Lenda, os Donos do Pedaço, os chefões) ficaram um pouco mais fáceis, uns 5 pontos de vitória em média, porque o bando de Caipiras e Raçudos de quem desafia ficou mais parelho.

## Os 51 galetos, todos contra todos (01/01/2027, versão 0.24.1)

Mesma conta da 0.23.0 (`ferramentas/simular_rinha.sh torneio 24`, níveis 12, 25 e 50), agora com os dez galetos novos e com o Vésperon equilibrado. **Força** é a média de duelo, mato e 3 contra 3 nos três níveis, em % de vitórias.

| Raridade | Quantos | Do mais fraco ao mais forte | Média | Na 0.23.0 |
|---|---|---|---|---|
| Caipiras | 15 | **27% a 37%** | **33%** | 31% a 35% |
| Raçudos | 15 | **33% a 49%** | **42%** | 35% a 46% |
| Campeões | 3 | **53% a 58%** | **56%** | 49% a 55% |
| Encantados | 13 | **51% a 66%** | **60%** | 54% a 67% |
| Lendas | 2 | **81% a 84%** | **83%** | 80% a 86% |

As faixas não contam Glacibala, Orcarrasco e Nidhárok: os números deles são provisórios, à espera das fichas do dono ([Glacibala](FICHA_GLACIBALA.md), [Orcarrasco](FICHA_ORCARRASCO.md) e [Nidhárok](FICHA_NIDHAROK.md)).

### Os dez novos

| Galeto | Raridade | Ataque Físico / Mágico, Defesa Física / Mágica, Vigor, Agilidade |
|---|---|---|
| Tartugalo | Caipira | 75 / 30 / 100 / 65 / 75 / 25 |
| Polvocó | Caipira | 25 / 85 / 45 / 60 / 70 / 85 |
| Baiacó | Caipira | 50 / 65 / 80 / 50 / 95 / 30 |
| Martélion | Raçudo | 110 / 25 / 75 / 50 / 85 / 85 |
| Morsgard | Raçudo | 75 / 65 / 85 / 70 / 100 / 35 |
| Medusíria | Raçudo | 60 / 80 / 50 / 85 / 80 / 75 |
| Abissolume | Raçudo | 120 / 15 / 65 / 65 / 90 / 75 |
| Glacibala (provisório) | Campeão | 60 / 95 / 100 / 85 / 135 / 30 |
| Orcarrasco (provisório) | Campeão | 135 / 25 / 85 / 70 / 115 / 75 |
| Nidhárok (provisório) | Lenda | 170 / 90 / 125 / 110 / 150 / 55 |

| Galeto | Passiva | Duelo, níveis 12 / 25 / 50 | Ele no mato | 3 contra 3 | Força | Quanto a passiva vale |
|---|---|---|---|---|---|---|
| Polvocó | Bicada Dupla | 42 / 36 / 34 | 33 | 42 | **37** | +6 |
| Baiacó | Espinhos | 39 / 30 / 44 | 33 | 40 | **37** | +13 |
| Tartugalo | Osso Duro | 34 / 53 / 32 | 17 | 45 | **34** | +16 |
| Morsgard | Osso Duro | 53 / 58 / 47 | 42 | 51 | **49** | +13 |
| Medusíria | Cura Ligeira | 52 / 51 / 54 | 40 | 50 | **47** | +5 |
| Martélion | Sangue Quente | 57 / 51 / 48 | 38 | 49 | **46** | +11 |
| Abissolume | Oportunista | 50 / 39 / 38 | 32 | 45 | **40** | +4 |
| Glacibala (provisório) | – | 64 / 61 / 66 | 49 | 56 | **56** | – |
| Orcarrasco (provisório) | – | 53 / 56 / 66 | 45 | 52 | **52** | – |
| Nidhárok (provisório) | – | 56 / 54 / 56 | 43 | 55 | **51** | – |

- **Os sete Caipiras e Raçudos** usam as passivas divididas (o Morsgard, Osso Duro; o Tartugalo também) e têm três golpes só deles, nos níveis 17, 37 e 50.
- **O Nidhárok luta sem passiva**, e por isso hoje vence como um Campeão: ela e a ficha são do dono. Ele leva o quádruplo de um golpe de Água, e 16 dos 51 são de Água.

### O Abissário (02/01/2027, versão 0.28.0, provisório)

Entrou com números provisórios, à espera da [ficha do dono](FICHA_ABISSARIO.md): 120 / 80 / 95 / 85 / 110 / 60 (soma 550, como os outros Encantados) e **sem passiva**. Sem ela, vence 40 de cada 100 duelos no nível 20 e 46 no nível 50. No nível 50, o Pirococó sem a passiva dele venceria 37, o Esporocó 51, o Vésperon 56 e o Cocórrego 69: o Abissário está no meio, falta só a passiva.

- **Escada do galinheiro:** como ele entra no sorteio dos Encantados, um trio de nível 20 no degrau 30 passou de 32 para 35 vitórias em 100. Sem ele no sorteio, continua em 32.
- **Golpes de Gelo com o Mestre Granizo:** eram 11 aprendizados, agora são 43. A escada não mudou nada com eles.

### O Vésperon, antes e depois

O dono pediu para equilibrar ele em 01/01/2027.

| | Duelo, níveis 12 / 25 / 50 | Só contra Encantados | Ele no mato | 3 contra 3 | Força | Quanto a asa vale |
|---|---|---|---|---|---|---|
| 0.24.0 | 94 / 90 / 78 | 92 / 84 / 62 | 72 | 70 | **76** | +7 |
| **Agora** | 76 / 75 / 70 | 60 / 56 / 51 | 60 | 60 | **65** | +12 |
| Os outros Encantados | 51 a 83 / 43 a 74 / 56 a 76 | – | 42 a 66 | 52 a 62 | 51 a 66 | – |

**Por que ele sobrava:** Gelo e Escuridão batem em dobro em seis dos oito elementos, ele não tem fraqueza nenhuma e, desde o nível 9, o Corte do Manto tirava 25% de todo golpe que ele levava. Ganhava a luta antes de precisar da asa.

**O que mudou** (a soma continua 550, e o Ataque Físico continua 160):

- Defesa Física de 95 para 80, Defesa Mágica de 80 para 70, Vigor de 130 para 120 e Agilidade de 60 para 50. O que saiu foi para o Ataque Mágico, de 25 para 70, que nenhum golpe dele usa.
- O Corte do Manto vem no nível 13, em vez do 9, e deixa o kit mais cedo. Trocaram de nível também o Ruído Branco (21 para 9), o Passo Firme (33 para 21) e o Bote no Breu (13 para 33).

**O que foi medido e não serviu:** só baixar o Ataque Físico (com 120, ele ainda vencia 91% no nível 12, porque as lutas já estavam decididas com folga) e fazer a asa repetir 25% em vez de 50% (91%, 88% e 72%, e a passiva dele virava enfeite).

### O Nidhárok do mato é um chefe

Ele só existe no Nether e luta sozinho contra o Bando, em três partes (ver [FICHA_NIDHAROK.md](FICHA_NIDHAROK.md)). De quanto em 100 Rinhas a pessoa vence, com o Bando no nível 80 e ele no 80:

| Lenda do mato | Bando comum | Os três certos para ela | Os três certos, com comida | Rodadas |
|---|---|---|---|---|
| Quetzalcocó | 4 | 53 | 62 | 12 |
| Wukocó | 14 | 38 | 49 | 14 |
| **Nidhárok** | 19 | 50 | 68 | 11 |

### Os outros 41

| Galeto | Passiva | Duelo, níveis 12 / 25 / 50 | Ele no mato | 3 contra 3 | Força | Quanto a passiva vale |
|---|---|---|---|---|---|---|
| Espinhocó | Espinhos | 39 / 39 / 38 | 30 | 42 | **37** | +9 |
| Axococó | Cura Ligeira | 34 / 42 / 40 | 27 | 43 | **36** | +9 |
| Libelocó | Bicada Dupla | 35 / 34 / 43 | 27 | 42 | **35** | +7 |
| Vagaló | Pequeno Valente | 22 / 43 / 38 | 24 | 45 | **34** | +8 |
| Castorocó | Osso Duro | 34 / 47 / 42 | 16 | 46 | **34** | +12 |
| Quartzaló | Espinhos | 38 / 38 / 35 | 23 | 42 | **34** | +7 |
| Mariposocó | Oportunista | 40 / 25 / 31 | 27 | 39 | **33** | +4 |
| Carangocó | Casca Grossa | 32 / 38 / 36 | 21 | 40 | **32** | +18 |
| Garnaparte | Pequeno Valente | 19 / 38 / 21 | 22 | 40 | **29** | +6 |
| Taturico | Casca Grossa | 22 / 35 / 28 | 19 | 38 | **28** | +12 |
| Morcegalo | Oportunista | 21 / 34 / 31 | 17 | 36 | **27** | +4 |
| Salambrasa | Sangue Quente | 25 / 26 / 27 | 18 | 36 | **27** | +5 |
| Marulino | Cura Ligeira | 42 / 59 / 57 | 46 | 50 | **49** | +10 |
| Trovim | Bicada Dupla | 47 / 46 / 54 | 39 | 50 | **46** | +8 |
| Cisneve | Casca Grossa | 51 / 42 / 50 | 41 | 47 | **45** | +15 |
| Oleana | Cura Ligeira | 52 / 45 / 39 | 43 | 48 | **45** | +6 |
| Ventisco | Oportunista | 42 / 44 / 52 | 40 | 48 | **44** | +4 |
| Esporacus | Sangue Quente | 47 / 49 / 49 | 34 | 49 | **44** | +8 |
| Kintsugema | Emendas de Ouro | 40 / 45 / 37 | 26 | 42 | **36** | +10 |
| Faíscocó | Bicada Dupla | 44 / 42 / 25 | 28 | 43 | **36** | +4 |
| Dunico | Sangue Quente | 38 / 31 / 41 | 29 | 40 | **35** | +10 |
| Cinerim | Osso Duro | 33 / 27 / 41 | 27 | 42 | **34** | +12 |
| Corvino | Pequeno Valente | 26 / 36 / 39 | 24 | 42 | **33** | +7 |
| Cabacocó | Maldição do Lar Faminto | 77 / 60 / 50 | 56 | 57 | **58** | +4 |
| Karakanto | Laca Venenosa | 69 / 69 / 57 | 48 | 54 | **56** | +6 |
| Frankocó | Instinto de Reconstrução | 60 / 50 / 58 | 49 | 54 | **53** | +8 |
| Cocórion | Dançarino dos Ventos | 74 / 68 / 67 | 66 | 62 | **66** | +14 |
| Cocórrego | Maré de Refluxo | 63 / 74 / 76 | 62 | 62 | **65** | +10 |
| Sirenocó | Partitura das Marés | 65 / 63 / 70 | 63 | 60 | **63** | +0 |
| Alectarion | Adaptação | 82 / 65 / 59 | 64 | 55 | **62** | +18 |
| Esporocó | Simbiose Venenosa | 58 / 62 / 56 | 66 | 56 | **60** | +4 |
| Cocórvolt | Senhor da Tempestade | 58 / 69 / 60 | 57 | 59 | **59** | +8 |
| Renacocó | Três Chamas da Vida | 83 / 53 / 69 | 51 | 58 | **59** | +15 |
| Corvéu | Ilusão de Penas | 55 / 69 / 70 | 55 | 57 | **59** | +24 |
| Cisnevão | Zero Absoluto | 73 / 55 / 56 | 52 | 58 | **57** | +13 |
| Cocórak | Fúria do Deserto | 60 / 57 / 70 | 53 | 52 | **56** | +12 |
| Alvorante | Eclipse Total | 51 / 53 / 58 | 50 | 52 | **52** | +11 |
| Pirococó | Chama Reencarnada | 63 / 43 / 70 | 42 | 53 | **51** | +22 |
| Wukocó | Bastão Indomável | 94 / 93 / 90 | 79 | 82 | **84** | +6 |
| Quetzalcocó | Soberania dos Ventos Eternos | 92 / 87 / 77 | 80 | 78 | **81** | +16 |

## O ritmo da base (01/01/2027, versão 0.25.0)

Tudo o que apressa o trabalho **soma**, e nada tira. O que cada um recebe aparece no jogo, na aba Base: é só apontar para o posto.

| De onde vem | Quanto | O que pede |
|---|---|---|
| Nível da base | até +20% | as metas de cada nível |
| Mimos | +5% cada, até +25% | feno, fogueira, água, caixa de música e alvo a até 12 blocos do poleiro |
| Comida no cocho | +25% | servir todo dia |
| Dínamo | +25% (+50% com uma turma forte) | posto a até 12 blocos |
| Em casa | +25% só para ele | um recanto da região dele, com uma estrela |
| Dom do recanto | +25% num trabalho (o Fim: +10% em todos) | o recanto com três estrelas |
| Compadre ao lado | +10% | dois compadres no mesmo trabalho |
| Alguém cuida | +10% | um morador com o talento Cuidado livre |

Os números estão em `galetocraft_dados/base.json`, em `pressa_em_cem` e `niveis`.

**Viagem:** até três galetos parados na Caixa, um dia fora, um punhado de blocos da região para cada um e a experiência de 50 serviços (em dobro, os dois, para quem é de lá). Um galeto que mora no poleiro rende mais que isso em um dia: a viagem é o uso de quem ficaria parado.

**Quem aparece:** cada bioma tem um Caipira dono. De cada quatro que chegam, três são dele e um está de passagem (da mesma região; da vizinha, com um quinto do peso). Raçudo e Campeão não perdem chance nenhuma para quem passa.

## O mato com perigo: turmas, Mestres, apoios e iniciais (02/01/2027, versão 0.28.0)

### Turmas do mato

Três galetos da pessoa contra a turma, com os níveis de verdade do mato. A meta era, no nível 30 contra três, 55% a 75% para quem ataca ao acaso e 75% a 90% para quem dá sempre o golpe mais forte. Ficou em **73% e 89%**. A tabela inteira está no [estudo](estudos/niveis_do_mato/ESTUDO.md).

### Mestres que pensam

Três contra três, com a pessoa dando sempre o golpe mais forte. O número é quantas vezes, em 100, ela vence.

| Plumas da pessoa | O Mestre faz a conta em | Nível 12 | Nível 25 | Nível 50 |
|---|---|--:|--:|--:|
| 0 a 2 | 0 de 100 | 77 | 65 | 61 |
| 3 a 5 | 15 de 100 | 72 | 62 | 60 |
| 6 ou mais | 30 de 100 | 71 | 59 | 58 |

Com 50 em 100, a vitória caía para 53 no nível 25: castigava quem está aprendendo. E pensar vale a pena: no nível 25, contra o Mestre mais esperto, quem faz a conta antes de escolher vence **77 em 100** (60 lutas).

### Golpes de apoio

Quanto vale abrir a luta com um apoio em vez de um ataque, em pontos de vitória (3 contra 3, média dos 118 apoios). Zero quer dizer "tanto faz", que é o ideal.

| Quem usa apoio, até agir de novo | Nível 25 | Nível 50 |
|---|--:|--:|
| não tinha proteção (até a 0.27.1) | −2,26 | −2,73 |
| recebe 25% menos dano | −1,00 | |
| **recebe metade do dano (0.28.0)** | **+0,20** | **−0,25** |

### Os oito iniciais

Duelo / mato / 3 contra 3, em % de vitórias contra os outros galetos do jogo.

| Galeto | Passiva | Nível 10 | Nível 18 |
|---|---|---|---|
| Oleana | Cura Ligeira | 55 / 48 / 48 | 44 / 37 / 47 |
| Cisneve | Casca Grossa | 53 / 42 / 46 | 47 / 36 / 50 |
| Trovim | Bicada Dupla | 46 / 36 / 45 | 41 / 35 / 47 |
| Cinerim | Casca Grossa | 41 / 39 / 46 | 33 / 29 / 39 |
| Dunico | Casca Grossa | 45 / 30 / 46 | 43 / 28 / 45 |
| Marulino | Cura Ligeira | 40 / 35 / 44 | 41 / 31 / 44 |
| Ventisco | Oportunista | 40 / 32 / 44 | 48 / 35 / 48 |
| Corvino | Pequeno Valente | 31 / 21 / 42 | 34 / 24 / 43 |

Na Força (duelo, mato e 3 contra 3 juntos, níveis 12, 25 e 50), a distância entre o melhor e o pior caiu de 16 para 13 pontos. **A meta era 8, e não foi atingida.** Só em 3 contra 3, ela é de 7 no nível 10 e de 11 no nível 18. **O Corvino segue o mais fraco**, e não é pela passiva: boa parte dos atributos dele está no Ataque Mágico, e quase todos os golpes dele são físicos. Os atributos das primeiras formas seguem a proporção da forma adulta, por decisão do dono de 29/12, e por isso não foram mexidos. Falta o dono dizer se abre uma exceção.

### As faixas, de novo

Mesma conta da 0.24.1, com todos os 51 (`ferramentas/simular_rinha.sh torneio 14`, níveis 12, 25 e 50). Como antes, sem os três que esperam ficha.

| Raridade | Quantos | Do mais fraco ao mais forte | Média | Na 0.24.1 |
|---|---|---|---|---|
| Caipiras | 15 | **26% a 39%** | **34%** | 27% a 37% |
| Raçudos | 15 | **36% a 50%** | **43%** | 33% a 49% |
| Campeões | 3 | **52% a 59%** | **55%** | 53% a 58% |
| Encantados | 13 | **52% a 66%** | **60%** | 51% a 66% |
| Lendas | 2 | **82% a 84%** | **83%** | 81% a 84% |

Quem mudou 3 pontos ou mais:

| Galeto | Passiva | Antes | Agora |
|---|---|--:|--:|
| Dunico | Casca Grossa | 35 | **41** |
| Garnaparte | Pequeno Valente | 29 | **34** |
| Corvino | Pequeno Valente | 33 | **38** |
| Cinerim | Casca Grossa | 34 | **37** |
| Axococó | Cura Ligeira | 36 | **39** |
| Vagaló | Pequeno Valente | 34 | **37** |
| Pirococó | Chama Reencarnada | 51 | **54** |
