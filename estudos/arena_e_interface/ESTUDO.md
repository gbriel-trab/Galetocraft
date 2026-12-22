# Estudo: arena e interface de combate por turnos (07/12/2026)

Pedido do dono: deixar tudo mais original e bonito, estudando interfaces de jogos e o estilo de arena dos combates por turnos.

## O que funciona nos jogos de referência

| Jogo | O que funciona | O que pegar (sem copiar) |
|---|---|---|
| Pokémon | Cada criatura sobre um "palco" (base oval) e vida sempre à vista. Lê-se de longe. | Um chão próprio da luta, embaixo dos dois galetos. |
| Paper Mario (TTYD) | A luta é um espetáculo num palco, e a plateia reage aos lances. | A Torcida já existe: falta o palco e a arquibancada. |
| Persona 5 | Identidade forte em cada tela e carimbos grandes nos momentos fortes. | Carimbos de impacto com uma identidade nossa. |
| Octopath Traveler | Cenário de diorama, com luz quente e profundidade. | Lanternas e luz quente na arena. |
| Jogos de luta | Faixa "VS" com os dois lutadores antes de começar. | Apresentação curta na abertura da Rinha. |
| RPGs atuais | O número de dano sai de cima de quem apanhou. | Números no mundo, não no canto da tela. |
| Cobblemon | A luta acontece no mundo, sem tela preta. | Manter: a arena se monta onde a luta acontece. |

## Direção escolhida: "Terreiro em Festa"

O que torna o Galetocraft original é o terreiro brasileiro: rinha de quintal, festa junina e literatura de cordel. Nada disso existe nos jogos de referência.

- **Arena** (`rinha/ArenaTerreiro`): chão de terra batida em roda, cerca de madeira em meia-lua aberta para a câmera, dois mastros com lanterna, varal de bandeirinhas de festa junina e arquibancada de fardos de feno, onde a torcida de galinhas senta.
  - É montada com peças de exibição do Minecraft: nenhum bloco do mundo muda.
  - Some no fim da Rinha.
- **Carimbos de cordel:** "SUPER EFICAZ!", "NOCAUTE!", "EMBALO!", "ESQUIVOU!", "GOLPE DUPLO!" e "VITÓRIA!".
  - Cada um é um papel creme carimbado torto, com a palavra em tinta escura e a cor do momento deslocada por baixo, como a xilogravura em duas cores.
  - Entra grande, assenta e some em cerca de 1 segundo.
- **Faixa VS:** uma capa de cordel atravessa a tela.
  - Do lado escuro entra o seu galeto; do lado vermelho-crista, o adversário. Cada um aparece com retrato e nome.
  - "VS" em dourado com sombra vermelha.
- **Números de dano e de cura:** sobem de cima do galeto, no mundo.

## Regras mantidas

- **Paleta Terreiro:** madeira, creme, dourado, crista e rubi; nada de azul nem ciano. As bandeirinhas não usam azul.
- **Letras nítidas:** sempre em escala inteira.
- **Pouco texto:** os carimbos têm de 1 a 2 palavras.
