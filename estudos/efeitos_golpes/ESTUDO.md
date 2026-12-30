# Como se faz o efeito de um golpe

Estudo de efeitos do Galetocraft, de 30/12/2026, junto com a 0.18.0.

Pedido do dono: "os golpes estão com bons efeitos, mas eu quero o EXCELENTE [...] aproveite das animações dos galetos também [...] isso se inclui as passivas dos galetos também, gere efeitos maravilhosos".

Aqui estão o que separava o bom do excelente (olhando os 321 golpes um a um, em cinco momentos cada), as regras que passaram a valer, o que foi feito e como conferir o próximo que entrar.

**Limite da pesquisa:** a rede desta sessão não abre a maioria dos sites. As fontes do fim foram lidas pelos resumos e trechos que a busca mostra, não pela página inteira.

## Em uma frase

Um golpe convence quando **alguma coisa muda no mundo por causa dele**: a força se junta no galeto, sai da parte do corpo que bateu, atravessa, estoura cedo, mexe no chão e na luz, e vai embora deixando os dois à vista.

## 1. O que separava o bom do excelente

| O que se via na 0.17.0 | Por quê |
|---|---|
| A onda era uma tábua, a coluna era um poste | cada efeito era uma forma dura que só crescia e encolhia |
| Cubinhos de tamanhos misturados | a mesma peça era esticada para caber num galeto pequeno e num enorme |
| O fogo não iluminava nada | o efeito brilhava, mas o chão, o ar e o corpo do galeto não mudavam |
| Nascia no meio do corpo | as animações novas mexem bico, asa, pé e cauda, e o efeito não sabia onde eles estavam |
| O chão nem sentia | pisão de um galeto enorme e bicada de um pequeno deixavam a mesma grama lisa |
| "Ficou mais forte" escondia o galeto | as setas formavam uma parede em volta dele |
| O vento sumia no céu | quase todos os tons eram brancos |
| A passiva era uma plaquinha | o escrito dizia que agiu, mas no terreiro não acontecia nada |

## 2. As regras

### Ler antes de brilhar
1. **Uma forma manda.** Todo golpe tem uma forma grande que se entende em um olhar, e o resto é miúdo em volta dela.
2. **Três tempos.** Junta pouco, estoura cedo (o pico vem no primeiro quarto), some depressa. O que fica muito tempo no ar vira sujeira.
3. **O efeito sai da frente.** Escudo, chama e aura se fecham grandes e logo descem para os pés. O rosto do galeto deve ficar à vista: o que passa na frente dele é ralo ou dura pouco. E nada tapa a tela: uma peça nunca passa de uma parte da visão de quem olha, mesmo quando a câmera da Rinha chega perto.
4. **Força igual à força.** Golpe fraco faz pouco, golpe forte faz muito. O tamanho sai do poder do golpe e do corpo de quem usa.

### Matéria
5. **Cubinho de um tamanho só**, entre 1/16 e 1/10 de bloco. O efeito grande tem mais cubinhos, não cubinhos maiores.
6. **Desfaz, não encolhe.** O fogo vira fuligem, a água pinga, a pedra se quebra em blocos, o gelo racha. Cada elemento acaba do jeito dele.
7. **Branco só no miolo.** O resto usa a cor do elemento, do claro ao escuro. É o contraste, e não o branco, que faz parecer luz.

### O corpo e o mundo
8. **Nasce de quem bateu.** Bicada sai do bico, asada da asa, pisão do pé, e o rastro segue o osso quadro a quadro.
9. **O corpo participa.** Quem prepara vai ficando aceso na cor do golpe e apaga quando solta. Quem leva clareia por um instante.
10. **O chão responde.** Os blocos de verdade pulam em onda, saltam cacos da textura do próprio chão e fica uma marca que some aos poucos.
11. **A luz obedece à hora.** De dia quase não se vê; à noite e na caverna ela manda. Terra e folha não brilham.
12. **Palco é para poucos.** Só nos golpes grandes o mundo em volta escurece, por trás dos dois, e volta devagar.

### Passivas
13. **O que vale está à vista.** Enquanto a passiva conta alguma coisa, a conta aparece em volta do galeto: três luzes são três luzes.
14. **Agiu, estourou.** Na hora em que a passiva muda a luta, ela tem um efeito que é só daquele galeto.

### Para todo mundo jogar
15. **Nada pisca.** Clarão pequeno, que acende e apaga devagar, e tremor curto.
16. **Sempre há o jeito leve.** Quem tem computador fraco vê o mesmo golpe com menos cubinhos; o jogo troca sozinho se engasgar.

## 3. O que foi feito

| Parte | Como ficou | Onde |
|---|---|---|
| **Filmes de cubinhos** | 96 efeitos desenhados quadro a quadro por conta: a bolha de fogo que esfria, a onda que quebra, o espigão que racha, o cipó que cresce. | `ferramentas/efeitos_filmes.py` |
| **Pontas do corpo** | Bico, peito, cabeça, pés, asas, cauda e arma são achados no galeto animado, em cada quadro. | `client/golpe/Pontas`, `Rastro` |
| **Corpo aceso** | A força se junta em quem prepara e o golpe risca o ar com a cor dela. | `client/golpe/Corpo` |
| **Chão vivo** | Blocos que pulam, cacos do próprio chão, onda baixa e onze marcas diferentes. | `client/golpe/Chao` |
| **Luz** | Halo em degraus e clarão no chão, conforme o escuro do lugar. | `client/golpe/Luz` |
| **Palco** | Escurece o mundo atrás da luta nos golpes grandes. | `client/golpe/Palco` |
| **Receitas** | Os 321 golpes foram revistos; os fracos de tela ganharam corpo e os que tapavam foram aliviados. | `ferramentas/efeitos_golpes.py` |
| **Passivas à vista** | O servidor conta o que vale e o jogo desenha em volta do galeto. | `rinha/Auras`, `client/golpe/Permanentes` |
| **Passivas que agem** | Um estouro próprio para cada uma das 32 espécies adultas. | sinais `passiva_<espécie>` |

As primeiras formas têm a passiva "Ainda pequeno" e não têm estouro, de propósito.

## 4. Como fazer o próximo

1. Uma linha em `ferramentas/efeitos_golpes.py`: `ID | paleta miúdo | gesto; gesto; gesto`. O primeiro gesto junta, o segundo bate, o resto sobra. Três a seis gestos bastam.
2. `python3 efeitos_golpes.py` grava. Se mudar um filme, `python3 efeitos_filmes.py --grava`.
3. Ver sem abrir o jogo: `python3 efeitos_filmes.py folha.png fogo_batida:fogo`.
4. Ver no jogo: cena `Golpes`, com `GALETO_GOLPES=<id>` e `GALETO_POR_FOTO=1`.
5. `EfeitosTest` e `AurasTest` cobram uma receita para cada golpe e um desenho para cada passiva.

## 5. Fontes

- Riot Games, *VFX Style Guide* de League of Legends: https://nexus.leagueoflegends.com/wp-content/uploads/2017/10/VFX_Styleguide_final_public_hidpjqwx7lqyx0pjj3ss.pdf
- *Clarity in League*: https://www.leagueoflegends.com/en-us/news/dev/clarity-in-league/
- VFX Apprentice, dez dicas de efeitos: https://www.vfxapprentice.com/blog/10-league-of-legends-vfx-design-tips
- VFX Apprentice, cinco princípios: https://www.vfxapprentice.com/blog/five-artistic-principles-gaming-vfx
- 80 Level, forma, cor e movimento: https://80.lv/articles/vfx-staples-shape-color-and-motion/
- Game Design Skills, como fazer efeitos: https://gamedesignskills.com/game-art/make-vfx/
- Game Developer, os doze princípios em jogos: https://www.gamedeveloper.com/production/the-12-principles-of-animation-in-video-games
- Game Developer, efeitos como ferramenta de jogo: https://gamedeveloper.com/design/vfx-as-game-design-tools-the-ludology-of-vfx-in-god-of-war-ragnarok-and-halo-infinite
- Mighty Bear Games, efeito e usabilidade: https://medium.com/mighty-bear-games/how-ux-design-can-help-with-vfx-a0925f80e0f0
- Epic Fight, rastros presos ao osso e chão que quebra: https://epicfight-docs.readthedocs.io/Guides/page4 e https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful
- Explosões de cubinhos à venda na Fab, só para olhar a ordem das cores: https://www.fab.com/listings/5e4e97f7-82a1-41ac-904a-4f10553c8629 e https://www.fab.com/listings/25ce3aa1-46e1-466f-bbfe-fd81c193ce94

Nenhum código nem arte dessas fontes foi copiado: tudo aqui é gerado pelas contas em `ferramentas/`.
