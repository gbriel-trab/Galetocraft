# Ficha do Alvorante (#027)

> **Ficha aprovada pelo dono em 27/12/2026. Ainda não está no jogo:** entra quando o dono mandar implementar. O que não aparece aqui (raridade, elementos, peso, alas, onde vive, trabalho) continua como hoje.

**O que o dono pediu:** o primeiro atacante híbrido do jogo, que ataca tanto físico quanto mágico, com uma passiva impactante. Poderoso, para ser muito escolhido.

## Quem ele é

O Galo do Eclipse: esgrimista nobre, com armadura no peito e uma pena que vira espada. Encantado, Ar e Escuridão, 9,0 kg, Galiformes e Arcanos.

## Atributos no nível 50

| Atributo | Hoje no jogo | Novo |
|---|---|---|
| Vigor | 85 | 78 |
| Ataque Físico | 115 | 124 |
| Ataque Mágico | 115 | 118 |
| Defesa Física | 70 | 64 |
| Defesa Mágica | 75 | 71 |
| Agilidade | 90 | 95 |
| **Soma** | **550** | **550** |

## Passiva

**Eclipse Total.** Ataque físico que acerta acende o Sol. Ataque mágico que acerta chama a Lua. Com os dois no céu vem o Eclipse Total: o próximo ataque causa +100% de dano e ninguém esquiva. Se derrubar o adversário, o Eclipse continua e o próximo ataque vem dobrado também. Senão, o céu limpa e começa de novo.

## Jeito de brigar quando é indomado

**Dança do Eclipse.** Alterna físico e mágico. Quando o céu escurece, solta o golpe mais forte. Derrube antes, ou troque por quem aguenta magia.

## Golpes só dele

| Nível | Golpe | Elemento | Tipo | Poder | Fôlego | O que faz |
|---|---|---|---|---|---|---|
| 17 | Estocada da Alvorada | Ar | físico | 80 | 40 | Se o Sol não está no céu, age primeiro. |
| 37 | Sol Parado | Ar | suporte | – | 40 | Age primeiro. O próximo golpe recebido causa 50% menos dano, e o Eclipse vale por 2 ataques. |
| 50 | Noite ao Meio-Dia | Escuridão | mágico | 130 | 80 | No Eclipse Total, atravessa proteções, escudos e bônus de defesa. |

## Golpes por nível

| Nível | Golpe | Mudou? |
|---|---|---|
| 1 | Garra Afiada |  |
| 1 | Concentração |  |
| 5 | Asa Riscante |  |
| 9 | Sopro Circular |  |
| 13 | Assobio dos Quatro Ventos |  |
| 17 | ★ Estocada da Alvorada |  |
| 21 | Assobio Rasante |  |
| 25 | Corrente de Evasão |  |
| 29 | Pluma de Corte |  |
| 33 | Espinho de Pressão |  |
| 37 | ★ Sol Parado |  |
| 41 | Rasgo de Altitude |  |
| 44 | Vulto na Janela | entrou no lugar de Caçada Cortavento |
| 47 | Aurora do Zênite |  |
| 50 | ★ Noite ao Meio-Dia |  |

**Com os Mestres (20):** Chamado do Meio-Dia, Bicada Turbilhão, Queda do Falcão, Cone de Vácuo, Túnel de Retorno, Redemoinho de Penas, Choque de Ombros, Grito Harmônico, Passo de Vendaval, Tempestade Interior, Dança do Zênite, Rugido de Sufoco, Ruído de Barragem, Vácuo de Eco, Rasante Ressonante, Bote no Breu, Luz Apagada, Ruído Branco, Vela Soprada, Troco no Escuro.

A Caçada Cortavento sai de vez: junto com o Eclipse, daria o triplo do dano. O Vulto na Janela sai dos Mestres porque agora vem por nível.

## Para a hora de implementar

- Nenhum número desta ficha foi testado em luta: medir com `ferramentas/simular_rinha.sh` (1 contra 1 e 3 contra 3) e levar ao dono o que sair da faixa. O primeiro número a olhar é o +100% que continua depois de derrubar.
- Dos Mestres, o Rasante Ressonante e a Tempestade Interior também dão +50% no próximo ataque: medir junto com o Eclipse.
- A passiva Alvorada e Eclipse sai do jogo, e os três golpes só dele mudam de regra.
