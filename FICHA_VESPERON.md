# Ficha do Vésperon (#041)

> **Ficha em andamento com o dono desde 30/12/2026.**
>
> **O dono já decidiu:** o nome, o modelo, a raridade Mítico, os elementos Escuridão e Gelo, a ideia dele, os atributos (seção 2), a passiva (seção 3) e os 30 golpes (seções 5 e 6).
>
> **O resto é provisório:** são os valores que estão no jogo na versão 0.19.0 só para dar para usar o galeto. As animações já estão prontas. Nada do que foi decidido depois da 0.19.0 entrou no jogo ainda.

**A ideia em uma frase:** uma máquina de dano bruto, que bate muito forte e fica ainda mais forte com pouca vida.

**Esta ficha é do dono do jogo.** Troque só o que quiser na coluna "O seu"; o que ficar em branco continua como está. Dá para editar aqui no GitHub (abrir o arquivo, tocar no lápis, salvar) ou copiar, mudar e mandar no chat.

Quem põe a ficha no jogo usa `ferramentas/revisao_combate.py` e `ferramentas/revisao_golpes.py`.

## 1. Quem ele é

| Campo | Hoje | O seu |
|---|---|---|
| Raridade | Mítico, que no jogo se chama Encantado (decidido pelo dono) | |
| Elementos | Escuridão e Gelo (decidido pelo dono) | |
| Peso | 38 kg | |
| Ala da Galeria | Couraçados | |

**Para saber:** na roda de elementos de hoje, Escuridão e Gelo se cobrem. O que é forte contra um é fraco contra o outro, e no fim **ele não tem nenhuma fraqueza e nenhuma resistência**. Se quiser que ele tenha um ponto fraco, a passiva é um bom lugar para isso.

## 2. Atributos no nível 50

> **Fechados pelo dono em 30/12/2026.** No jogo ainda estão os provisórios.

| Atributo | Vésperon | Provisório (no jogo) | Cocórak |
|---|---|---|---|
| Vigor | **130** | 110 | 140 |
| Ataque Físico | **160** | 130 | 180 |
| Ataque Mágico | **25** | 60 | 25 |
| Defesa Física | **95** | 95 | 80 |
| Defesa Mágica | **80** | 80 | 70 |
| Agilidade | **60** | 75 | 55 |
| **Soma** | **550** | 550 | 550 |

O Cocórak é mais forte desde o começo; o Vésperon, quando está ferido. Ele é lento de propósito: apanha primeiro, a asa acorda, e ele responde na mesma rodada.

## 3. Passiva

> **Fechada pelo dono em 30/12/2026.** No jogo ainda aparece "Passiva a escolher".

**Asa Caída.** Acima da metade do Vigor, a asa só arrasta, e ele luta apenas com a espada. Abaixo da metade, a escuridão toma a asa: todo ataque físico que acerta ganha um segundo golpe dela, com metade do dano. Uma vez por Rinha, se um golpe fosse derrubá-lo com a asa ainda dormindo, ele crava a espada no chão, fica de joelhos com 1 de Vigor, e a asa acorda. Com a asa acordada, nenhuma cura funciona nele.

- A asa bate uma vez por ataque, mesmo quando a espada acerta duas vezes.
- Se o adversário se esquiva da espada, a asa também não acerta.
- A asa só volta a dormir se ele sair de campo. Se ele voltar abaixo da metade do Vigor, ela acorda de novo.
- **Como vencer:** tirar um pouco mais da metade do Vigor e terminar logo depois, porque com a asa acordada ele não fica de joelhos; usar golpe que acerta mais de uma vez (o primeiro o deixa de joelhos, o segundo o derruba); ou se proteger no ataque seguinte dele.

O efeito que já existe no corpo dele (sombras em volta e espinhos de gelo) e a animação da queda (crava a espada e aguenta de joelhos) combinam com ela.

## 4. Jeito de brigar quando é indomado

- **Hoje:** Duelista: primeiro uiva e chama a noite, depois vem com o golpe mais forte. Bata nele enquanto uiva.
- **O seu:**

## 5. Golpes só dele

> **Fechados pelo dono em 30/12/2026.** Os nomes e as animações já existem no jogo. O efeito do Uivo da Véspera e o das Três Quedas são novos e ainda não entraram.

| Nível | Golpe | Elemento | Tipo | Poder | Fôlego | O que faz |
|---|---|---|---|---|---|---|
| 17 | Estocada do Inverno | Gelo | físico | 80 | 40 | O adversário perde 25% de Agilidade por 2 rodadas. |
| 37 | Uivo da Véspera | Escuridão | suporte | – | 40 | Acorda a asa na hora, mesmo sem estar ferido. Invoca o Santuário das Sombras por 5 rodadas. |
| 50 | Três Quedas | Escuridão | físico | 130 | 80 | Acerta 3 vezes, cada queda mais forte: 20, 40 e 70 de poder. |

- **Estocada do Inverno:** resolve o maior problema dele, que é ser lento.
- **Uivo da Véspera:** ele acorda a asa cedo e paga por isso. Gasta a vez, não fica mais de joelhos e nenhuma cura funciona nele.
- **Três Quedas:** a proteção do adversário vale para o golpe inteiro, e não só para a primeira queda. A asa bate uma vez, com metade do dano das três somadas.

Régua do jogo: porcentagens só 5, 10, 25, 50 ou 100; poder e fôlego de 10 em 10. Um golpe sem efeito tem poder = fôlego + 50; com efeito, um pouco menos.

## 6. Golpes comuns

> **Fechados pelo dono em 30/12/2026.** ★ = só dele. Os 27 comuns já existem no jogo e nenhum é exclusivo de outro galeto. No jogo ainda está a lista provisória.

### Por nível (15)

| Nível | Golpe | Elemento | Tipo | Poder | Fôlego | O que faz |
|---|---|---|---|---|---|---|
| 1 | Garra Afiada | Neutro | físico | 50 | 0 | Golpe simples, sem efeito. Não gasta fôlego. |
| 1 | Concentração | – | suporte | – | 0 | Recupera 40 de fôlego. 50% de chance de tirar o estado negativo. |
| 5 | Carta na Manga | Escuridão | físico | 40 | 0 | +50% de dano se o último ataque do adversário não acertou o usuário. |
| 9 | Corte do Manto | Neutro | físico | 60 | 20 | O próximo golpe recebido causa 25% menos dano. |
| 13 | Bote no Breu | Escuridão | físico | 70 | 30 | +50% de dano em quem está com um estado negativo. |
| 17 | ★ Estocada do Inverno | Gelo | físico | 80 | 40 | (seção 5) |
| 21 | Ruído Branco | Escuridão | suporte | – | 30 | O próximo ataque do adversário causa 50% menos dano. |
| 25 | Choque de Ombros | Neutro | físico | 70 | 30 | +50% de dano na primeira ação depois de entrar em campo. |
| 29 | Espora de Granizo | Gelo | físico | 30 | 40 | Acerta 3 vezes. |
| 33 | Passo Firme | – | suporte | – | 30 | Tira todos os redutores do usuário e o solta, se estiver Preso. +25% de Agilidade por 3 rodadas. |
| 37 | ★ Uivo da Véspera | Escuridão | suporte | – | 40 | (seção 5) |
| 41 | Luz Apagada | Escuridão | físico | 80 | 50 | +50% de esquiva por 1 rodada. |
| 44 | Fumaça e Espelhos | Escuridão | suporte | – | 40 | Por 3 rodadas, os ataques do adversário têm 25% de chance de errar. |
| 47 | Investida de Terreiro | Neutro | físico | 120 | 50 | O usuário perde 25% do dano que causar. |
| 50 | ★ Três Quedas | Escuridão | físico | 130 | 80 | (seção 5) |

### Com os Mestres (15)

| Golpe | Elemento | Tipo | Poder | Fôlego | O que faz |
|---|---|---|---|---|---|
| Cai a Noite | Escuridão | suporte | – | 20 | Invoca o Santuário das Sombras por 5 rodadas. |
| Truque Trocado | Escuridão | suporte | – | 40 | Age primeiro. Troca por um aliado da reserva, que entra com uma ilusão. |
| Primeira Neve | Gelo | suporte | – | 20 | Invoca a Nevasca por 5 rodadas. |
| Espelho de Gelo | Gelo | suporte | – | 40 | No próximo golpe mágico recebido, 50% menos dano e metade do dano volta para quem bateu. |
| Inverno nos Ossos | Gelo | suporte | – | 50 | Congelamento garantido no adversário. |
| Bicada de Chamada | Neutro | físico | 40 | 0 | Age primeiro. |
| Quebra-Postura | Neutro | físico | 60 | 30 | Os 2 próximos golpes no adversário causam +25% de dano. |
| Giro de Esporas | Neutro | físico | 80 | 40 | Varre as armadilhas do seu lado. |
| Impacto de Peito | Neutro | físico | 110 | 40 | O próximo golpe recebido causa +25% de dano. |
| Troca Ensaiada | Neutro | suporte | – | 20 | Troca por um aliado da reserva. +25 na sua Torcida. |
| Dissipação Absoluta | Neutro | suporte | – | 30 | Só funciona se o adversário tiver um bônus. Rouba todos os bônus do adversário. |
| Silêncio do Selo | Neutro | suporte | – | 40 | O último golpe do adversário fica travado por 3 rodadas. |
| Terreiro Purificado | – | suporte | – | 20 | Limpa o terreiro: tira clima, santuário e as armadilhas do seu lado. Se tirou algo, recupera 20 de fôlego. |
| Cocoricó Desafiador | – | suporte | – | 30 | O adversário só pode atacar ou se concentrar por 3 rodadas. +25 na sua Torcida. |
| Guarda do Tatu | – | suporte | – | 30 | Age primeiro. No próximo golpe recebido, 50% menos dano e 25% do dano volta para quem bateu. |

- **Ficaram de fora de propósito:** Rasante Ressonante e Instinto de Briga (+50% de dano cada um; com a asa acordada, as Três Quedas passariam de 114 para 171), os ataques mágicos, os golpes de cura e os golpes de outros elementos.
- O **Bote no Breu** também tem animação própria nele.

## 7. Onde ele vive

| Campo | Hoje | O seu |
|---|---|---|
| Lugares | bosque nevado e taiga nevada | |
| Horário | noite | |
| Frase do Galetário | O Cavaleiro da Véspera: arrasta a espada pela neve dos pinheirais quando o Sol se põe, e a asa caída vai atrás. | |
| Trabalho na base | cavar 3 e lenha 2 | |
| Montaria | sim | |

## 8. Voz

- **Hoje:** usa os sons que já estão no jogo, num tom bem grave. Uma voz só dele fica para quando o dono quiser ouvir e escolher.
