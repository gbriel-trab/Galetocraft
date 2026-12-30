# Menus curtos: mandar no galeto sem abrir nada

Estudo de menus do Galetocraft, de 30/12/2026, junto com a 0.19.0.

Pedido do dono: "menus simplificados e objetivos, sem muita enrolação, algo direto e bonito [...] trocar meu galeto selecionado na barra da esquerda sem precisar entrar no inventário [...] botões para clicar e saber exatamente o que você quer do galeto selecionado". E depois: "botão de clicar para voltar a página anterior é interessante também".

**Limite da pesquisa:** a rede desta sessão não abre a maioria dos sites. As fontes do fim foram lidas pelos resumos e trechos que a busca mostra, não pela página inteira.

## Em uma frase

O que se faz o tempo todo não abre tela; o que se faz às vezes abre **uma** tela, com desenho grande, nome curto e a saída sempre no mesmo canto.

## 1. Quanto custava cada coisa

| O que a pessoa quer | Na 0.18.0 | Na 0.19.0 |
|---|---|---|
| Trocar quem sai e luta | E, achar o time, botão direito nele, fechar | **uma tecla** (seta para cima ou para baixo), ou R e a roda do mouse |
| Dar uma comida | pegar o item na mão, clicar no ar, escolher o galeto | segurar R, **Dar item**, clicar no item |
| Mudar os golpes | G, clicar no galeto, achar a placa Golpes | segurar R, **Golpes** |
| Montar ou levar no braço | saber que é a tecla V | segurar R, **Montar** (a tecla continua, e está escrita no botão) |
| Saber se ele ganha do indomado da frente | lembrar a roda dos elementos | olhar a **setinha** ao lado de cada um na barra |
| Voltar uma página | Esc, ou um "Voltar" que cada tela punha num lugar | **a seta do canto de cima**, em toda tela |

## 2. O que os outros fazem

- **Cobblemon:** as setas ou R com a roda do mouse trocam o da vez; R num toque solta e guarda. É o costume de quem já joga esse tipo de mod, e o Galetocraft passou a usar o mesmo.
- **Pixelmon:** setas ou colchetes trocam; R solta.
- **Complementos de Cobblemon mais baixados:** quase todos existem para mostrar, na hora, fraqueza e resistência, e para deixar o time na tela. É sinal do que falta no jogo de origem.
- **Rodas de ação** (jogos de ação e a biblioteca da Steam): servem para o que se repete, cada coisa sempre no mesmo lugar, poucas fatias, e uma saída sem escolher nada.
- **Pokémon Sword e Shield:** o menu é elogiado por ser direto, com desenhos grandes e a ordem que a pessoa arruma.
- **Jogos para crianças:** um botão, uma coisa; cor e desenho antes do texto; mostrar fazendo, não explicando.

## 3. As regras

1. **O que se repete não abre tela.** Trocar de galeto é uma tecla.
2. **Oito lugares fixos.** Na roda, cada ação mora sempre no mesmo lado. A mão aprende o caminho e para de ler.
3. **Uma ação que não dá agora aparece apagada e diz por quê.** Ela não some, senão a pessoa procura.
4. **Desenho em cima, uma ou duas palavras embaixo.** A frase inteira só aparece com o mouse em cima.
5. **A tecla está escrita no botão.** Quem usa a roda aprende o atalho sem ler manual.
6. **Contra quem ele vai bem se vê, não se lê.** Os elementos aparecem em desenho, em "Bom contra" e "Cuidado com".
7. **Uma página só.** O Bando mostra os cinco, o escolhido, o que importa dele e os botões, sem outra tela no meio.
8. **Voltar mora no canto de cima, à esquerda, em toda tela**, e leva à página anterior. Na primeira página, ele fecha.
9. **Detalhe continua existindo, mais fundo.** Sangue, Têmpera e linhagem estão na Ficha.

## 4. Como conferir uma tela nova

1. Ela tem o botão `sair_da_pagina` no canto? A cena `Telas` confere em todas.
2. Dá para fazer a coisa principal dela em um clique?
3. Tapando o texto com a mão, ainda se entende o que cada botão faz?
4. A mesma ação tem o mesmo desenho e o mesmo nome em todas as telas? Tudo sai de `client/tela/Acoes`.

## Fontes

- Controles do Cobblemon: [Cobblemon Islands](https://cobblemonislands.com/guides/cobblemon-controls/), [Squirtle Squad](https://squirtlesquadmc.com/wiki/cobblemon-controls/), [Space-Node](https://space-node.net/blog/cobblemon-commands-controls-guide-2026), [Apex Cobblemon](https://wiki.apexcobblemon.com/info/getting-started), [Prima Games](https://primagames.com/tips/cobblemon-controls-guide-how-to-play-cobblemon), [Complex](https://www.mc-complex.com/forums/pixelmon/wiki-page/73/how-to-play-cobblemon-beginner-s-guide-and-tips-2026/)
- Teclas do Pixelmon: [wiki oficial](https://pixelmonmod.com/wiki/Hotkeys), [DefKey](https://defkey.com/pixelmon-mod-shortcuts)
- Complementos de tela: [Cobblemon UI Tweaks](https://www.curseforge.com/minecraft/mc-mods/cobblemon-ui-tweaks), [Battle Extras](https://www.curseforge.com/minecraft/mc-mods/cobblemon-battle-extras), [Cobble Party HUD](https://www.modpackindex.com/mod/214179/cobble-party-hud), [Pokeutilities](https://modrinth.com/mod/pokeutilities), [QoL Suite](https://modrinth.com/mod/cobblemon-qol-suite), [Chiselmon](https://modrinth.com/project/chiselmon), [Party Extras](https://www.curseforge.com/minecraft/mc-mods/cobblemon-party-extras), [Pixelmon Scouter](https://www.curseforge.com/minecraft/mc-mods/pixelmon-scouter)
- Rodas de ação: [Steamworks](https://partner.steamgames.com/doc/features/steam_controller/radial_menus), [300Mind](https://300mind.studio/blog/radial-menus-in-game-design/), [UX Collective](https://uxdesign.cc/the-power-of-the-radial-menu-a-love-letter-to-apex-legends-from-a-ux-designer-and-perpetual-noob-1bec9b05e805)
- Ensinar e simplificar: [Roblox Creator Hub](https://create.roblox.com/docs/production/game-design/onboarding-techniques), [menus de Sword e Shield](https://uxdesign.cc/the-best-ux-updates-in-pok%C3%A9mon-sword-shield-8736e9b0746d), [duas gerações de Pokémon](https://uxdesign.cc/how-design-affects-games-in-two-generations-of-pok%C3%A9mon-97cc5bed9a65), [crítica do Palworld 1.0](https://www.videogameschronicle.com/review/palworld-10-review/)
