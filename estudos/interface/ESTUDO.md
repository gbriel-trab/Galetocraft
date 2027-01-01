# Estudo: telas bonitas e que servem

Feito para a 0.26.0. Continua o `estudos/menus_simples/ESTUDO.md` (0.19), que arrumou **o que** cada tela mostra. Este trata de **como** ela se
parece, se mexe e responde. Limite: das páginas citadas, li os resumos e trechos que a busca mostra, não as páginas inteiras.

## O que olhei

Todas as 111 situações de tela do jogo, em português, na janela menor (427 × 240 pontos). Nota do que havia:

| | O que estava bom | O que faltava |
|---|---|---|
| Madeira, pano e dourado | Uma cara só, do começo ao fim | Tudo no mesmo marrom liso: painel, botão e lista se confundiam |
| Galeto grande | Gira com o mouse, veste o item | Num papel ou pano vazio, igual para todos |
| Fundo | O mundo aparece atrás | O mundo nítido briga com a letra |
| Botões | Grandes, com nome | O principal igual ao "agora não"; nada se mexe ao tocar |
| Caminho | X e Voltar no mesmo canto, teclas, guia | A tela aparece e some de uma vez; não se sente se foi ou voltou |
| Caixa | Arrastar, buscar, filtrar, lembrar a caixa | Para conhecer alguém, abrir a ficha um por um |

## O que a pesquisa diz

- **O que importa fica à vista; o raro, dentro.** Todo botão responde com imagem e som na hora.
  [Unity](https://unity.com/blog/video-game-ui-ux-basics), [Toptal](https://www.toptal.com/designers/gui/game-ui)
- **Personalidade sem atrapalhar.** Quem fez os menus de Persona conta que eles dão muito trabalho porque precisam ser, antes, simples e legíveis,
  e que pensa numa opção para quem se incomoda com movimento.
  [Siliconera](https://www.siliconera.com/atlus-reveals-design-secrets-behind-persona-5s-distinctive-ui/),
  [PC Gamer](https://www.pcgamer.com/games/rpg/persona-series-director-says-atluss-flashy-menus-are-actually-really-annoying-to-design),
  [PC Gamer, acessibilidade](https://www.pcgamer.com/games/rpg/persona-and-metaphor-refantazios-ui-designer-is-open-to-accessibility-options-for-players-who-find-the-stylish-menus-overstimulating-that-is-something-we-understand-well-need-to-work-on-and-provide-in-the-future)
- **Movimento curto**: 100 a 200 ms no botão, 200 a 300 ms no painel, nunca mais de 500, e freando no fim.
  [NN/g](https://nngroup.com/articles/animation-duration), [web.dev](https://web.dev/articles/choosing-the-right-easing)
- **Ler sem esforço**: contraste de 4,5 para 1 na letra, e o lugar escolhido sempre bem marcado.
  [Xbox 102](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102),
  [Xbox 112](https://devdocs.xbox.com/gaming/accessibility/xbox-accessibility-guidelines/112)
- **Crianças**: alvo grande, desenho junto da palavra, resposta em tudo.
  [Google](https://developers.google.com/building-for-kids/designing-engaging-apps),
  [NN/g](https://www.nngroup.com/articles/children-ux-physical-development/)
- **O que os jogadores de Cobblemon mais instalam para as telas**: ver o resumo direto da caixa, um painel do lado ao passar o mouse, lembrar a
  última caixa e rolar para trocar.
  [UI Tweaks](https://www.curseforge.com/minecraft/mc-mods/cobblemon-ui-tweaks),
  [More PC Info](https://www.curseforge.com/minecraft/mc-mods/cobblemon-more-pc-info)

## As regras que saíram daqui

1. **O galeto nunca está no vazio.** Ele aparece no lugar de onde vem. São 15 paisagens, uma por região do Atlas, em três camadas que andam um
   pouco com o mouse, com a luz da hora do mundo e o que voa por lá. Olhar o galeto já ensina onde procurar.
2. **Quem conversa está onde a conversa acontece**: atrás de gente, a paisagem da região onde o jogador está.
3. **Um verde por tela.** O que a tela quer que se faça é verde; o que apaga ou desiste é vermelho; o resto é madeira. Cor nunca sozinha: a palavra
   diz o mesmo.
4. **Três alturas de madeira**: o painel (moldura e cantoneira de latão), o cartão (só a borda) e o nicho (fundo, onde mora uma coisa).
5. **Tudo responde.** O botão acende em 110 ms e afunda ao apertar; a barra enche em 260; a tela sobe 12 pontos em 200; a página seguinte vem da
   direita, e a anterior, da esquerda.
6. **O mundo descansa.** Atrás da tela ele fica macio e escuro nas beiras, e umas penas caem devagar.
7. **Quem não quer movimento desliga** em Ajustes > Ajuda > Movimento, e nada do que a tela diz se perde.
8. **A Rinha e o que se usa olhando o mundo** (roda, área, retrato) ficam no lugar, sem deslizar nem escurecer.

## A Caixa, tela a tela

É a tela onde mais se fica depois de umas horas de jogo, e a que os jogadores de Cobblemon mais mudam. O que entrou:

- **Painel do lado**, com a janela larga: passar o mouse já mostra quem é, de onde vem, com quem é bom e os golpes. Não é preciso abrir ficha por ficha.
- **Nome e paisagem em cada caixa.** A paisagem vem das regiões que a pessoa já pisou; as outras aparecem só em vulto. A caixa de cada um fica diferente
  da dos outros, e enfeitar vira mais um motivo para andar.
- **Arrumar**, por número, nível, elemento ou raridade. Mexe só na caixa aberta: quem arrumou as outras à mão não perde nada.

## O que só apareceu olhando as telas todas juntas

Com as 111 telas lado a lado, quatro destoavam, e foram refeitas: dividir a espiga tinha um vão no meio (agora são cartões grandes para escolher); a casa da
Prancheta ficava sobre um degradê liso (agora está na paisagem); o quadro dos postos era roxo (agora é nicho ou paisagem); e o retrato do Mestre Terreiro
tinha o Galetário inteiro amontoado, saindo da moldura (agora eles se revezam, quatro por vez, e esperam enquanto o mouse está em cima).

## Fora das telas

O time, o guia e os avisos eram retângulos lisos por cima do mundo. Agora são plaquinhas da mesma madeira, com filete e dois pregos de latão. O galeto
escolhido ganha a plaquinha dourada, além do tamanho: o destaque não depende só da cor.

## O que não mudou, de propósito

As teclas, os sons e a tela da Rinha, que o dono do jogo já escolheu. Nas outras telas, quase tudo ficou no lugar de antes.

## Onde está cada coisa

`ferramentas/gerar_pecas.py` (painel, cartão, botões, fita, capa e página do livro), `ferramentas/gerar_cenarios.py` (as paisagens), `Terreiro`
(as peças no jogo), `Cenario`, `Movimento`, `PainelDoGaleto`, `TelaCapa`, `AjudaNaTela` e `TelaBase`; no lado do servidor, `captura/Capas`.
