# Ficha do Vésperon (#041)

> **Ficha em andamento com o dono desde 30/12/2026.**
>
> **O dono já decidiu:** o nome, o modelo, a raridade Mítico, os elementos Escuridão e Gelo, a ideia dele, os atributos (seção 2), a passiva (seção 3) e os três golpes só dele (seção 5).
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

## 6. Golpes comuns, por nível

| Nível | Hoje | O seu |
|---|---|---|
| 1 | Garra Afiada e Concentração | |
| 5 | Carta na Manga | |
| 9 | Ruído Branco | |
| 13 | Bote no Breu | |
| 21 | Rasante Ressonante | |
| 25 | Espelho de Gelo | |
| 29 | Luz Apagada | |
| 33 | Passo Firme | |
| 41 | Espora de Granizo | |
| 44 | Fumaça e Espelhos | |
| 47 | Investida de Terreiro | |

**Com os Mestres (16), hoje:** Sopro Polar, Avalanche, Estalactite, Inverno nos Ossos, Primeira Neve, Cai a Noite, Vela Soprada, Vulto na Janela, Troco no Escuro, Truque Trocado, Guarda do Tatu, Quebra-Postura, Choque de Ombros, Cocoricó Desafiador, Instinto de Briga, Silêncio do Selo.

**Com os Mestres, a sua:**

**Bote no Breu** também tem animação própria nele. A lista de todos os golpes para escolher está no [COMBATE.md](COMBATE.md).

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
