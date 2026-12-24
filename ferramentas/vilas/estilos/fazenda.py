"""Fazendas do cerrado: parede caiada com faixa de cor, varanda larga de ladrilho, telha de barro, ipê e curral.

O que todo estilo oferece ao traçado está no fim do arquivo: CASAS, GRANDES, MARCO, TERREIRO, VERDES, BENZEDEIRA e PRACINHA.
"""
from ..kit import *
from ..pecas import Peca

PEDRA = mistura("cobblestone*2|stone_bricks|andesite")


_CINZA, _BRANCO, _PRETO = mistura("polished_andesite*6|stone_bricks*2|andesite"), "smooth_quartz", mistura("polished_blackstone*4|polished_blackstone_bricks")


def _calcamento(x, z, d):
    """Praça da cidade: pedra cinza e, em volta da roda, uma faixa de calçada branca com ondas pretas."""
    if not 9.7 < d < 15.4:
        return _CINZA(x, 0, z)
    onda = 1.25 * math.sin(math.atan2(z, x) * 10)
    return _PRETO(x, 0, z) if abs(d - 11.3 - onda) < .72 or abs(d - 13.8 - onda) < .72 else _BRANCO

E = Estilo(
    id="fazenda",
    cores=[Cor("light_blue_concrete", "spruce_door", "spruce_trapdoor", ("potted_poppy", "potted_dandelion", "potted_red_tulip"), "light_blue"),
           Cor("cyan_concrete", "warped_door", "warped_trapdoor", ("potted_dandelion", "potted_oxeye_daisy", "potted_orange_tulip"), "cyan"),
           Cor("yellow_terracotta", "mangrove_door", "mangrove_trapdoor", ("potted_allium", "potted_pink_tulip", "potted_oxeye_daisy"), "yellow"),
           Cor("red_terracotta", "dark_oak_door", "dark_oak_trapdoor", ("potted_oxeye_daisy", "potted_cornflower", "potted_red_tulip"), "red")],
    parede="smooth_quartz",
    telha=Telha("brick*4|granite*3|polished_granite"),
    cumeeira=Telha("brick*2|granite"),
    madeira="spruce", esteio="stripped_spruce_log",
    base=mistura("cobblestone*4|andesite*2|mossy_cobblestone"),
    piso=mistura("oak_planks"),
    ladrilho=lambda x, y, z: "red_terracotta" if (x + z) % 2 else "polished_granite",
    rua=mistura("dirt_path"),
    pedra=PEDRA,
    roda=mistura("packed_mud"), risco=mistura("mud_bricks"),
    aro=mistura("stone_bricks*3|andesite|mossy_stone_bricks"),
    praca=_calcamento,
    jardim="poppy*2|dandelion|oxeye_daisy|azure_bluet|allium|wildflowers*2|short_grass*2",
    arbusto="azalea|flowering_azalea*2",
    arvore=lambda p, x, y, z, s: ipe(p, x, y, z, 5, "dark_oak_log", semente=s, raio=3.1),
    sombra=lambda p, x, y, z, s: fruteira(p, x, y, z, 4, raio=2.9, semente=s),
    alta=lambda p, x, y, z, s: palmeira(p, x, y, z, 8 + s % 2),
)
DEGRAU = "polished_granite_stairs[facing=south]"
FUNDO = "cobblestone_stairs[facing=north]"                                       # degrau da porta de trás


def caminho(p, x, z0, z1, y=CHAO):
    p.encher((x, y, z0), (x, y, z1), PEDRA)


def varanda(p, e, x0, x1, z0, z1, F, postes, vaos=(), alto=2, lados=(), luzes=()):
    """Piso de ladrilho, postes na beira da frente, viga em cima e guarda-corpo. vaos: os x sem guarda-corpo; luzes: os x com lampião na viga."""
    alicerce(p, e, x0, z0, x1, z1)
    p.encher((x0, F, z0), (x1, F, z1), e.ladrilho)
    for x in range(x0, x1 + 1):
        if x in postes:
            p.encher((x, F + 1, z0), (x, F + alto, z0), e.esteio)
        elif x not in vaos:
            p.por(x, F + 1, z0, e.cerca)
        p.por(x, F + alto + 1, z0, e.esteio + "[axis=x]")
    for x in luzes:
        p.por(x, F + alto, z0, e.luz + "[hanging=true]")
    for x in lados:
        for z in range(z0 + 1, z1 + 1):
            p.por(x, F + 1, z, e.cerca)


def cozinha(p, x, y, z, lado="north", passo=1):
    """Fogão, barril e bancada em fila; a chaminé fica por conta da casa."""
    p.por(x, y, z, "smoker[facing=%s,lit=true]" % lado).por(x - passo, y, z, "barrel[facing=up]")


def jantar(p, e, x, y, z, flor):
    mesa(p, e, x, y, z, flor)
    assento(p, x - 1, y, z, "east", e.madeira)
    assento(p, x + 1, y, z, "west", e.madeira)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_da_varanda(c):
    """Onze de frente, varanda de ponta a ponta, horta e varal no quintal."""
    e, C = E, CHAO
    p = Peca(13, 16, 20)
    F = C + 1                                                                   # piso da casa, um degrau acima da rua
    alicerce(p, e, 1, 7, 11, 13)
    varanda(p, e, 1, 11, 4, 6, F, (1, 4, 8, 11), (5, 6, 7), lados=(1, 11), luzes=(3, 9))
    p.encher((1, F, 7), (11, F, 13), e.base).encher((2, F, 8), (10, F, 12), e.piso)
    p.encher((5, F, 3), (7, F, 3), DEGRAU)
    paredes(p, e, c, 1, 7, 11, 13, F + 1, 4)
    t = Telhado(e)
    topo = t.duas_aguas(0, 12, 3, 14, F + 3, "tbtbtee", "eeee")
    t.por(p, [(x, z) for x in (1, 11) for z in range(7, 14)] + [(x, 7) for x in range(1, 12)])
    t.oitao(p, (1, 11), range(7, 14), F + 5)
    porta(p, 6, F + 1, 7, "north", c.porta)
    capacho(p, 6, F + 1, 6, gente=2)
    janela(p, e, c, 3, F + 2, 7, "north", alt=2)
    janela(p, e, c, 9, F + 2, 7, "north", alt=2, k=1)
    janela(p, e, c, 1, F + 2, 10, "west", alt=2)
    janela(p, e, c, 11, F + 2, 10, "east", alt=2, k=1)
    porta(p, 4, F + 1, 13, "south", c.porta)
    p.por(4, F, 14, FUNDO)
    janela(p, e, c, 8, F + 2, 13, "south", alt=2, k=2)
    chamine(p, e, 10, 12, F + 1, topo)
    banco(p, 10, F + 1, 5, "north", e.madeira)
    banco(p, 2, F + 1, 5, "north", e.madeira)
    # frente
    mureta(p, e, 0, 12, 0, (6,))
    caminho(p, 6, 0, 2)
    canteiro(p, 1, 1, 5, 2, C + 1, e.jardim, 1)
    canteiro(p, 7, 1, 11, 2, C + 1, e.jardim, 2)
    for x in (2, 3, 9, 10):
        canteiro(p, x, 3, x, 3, C + 1, e.arbusto, x, 1)
    # quintal
    fundos(p, e, 0, 12, 1, 19)
    roca(p, 6, 16, 11, 18, C, ("carrots[age=7]", "beetroots[age=3]", "potatoes[age=7]", None, "wheat[age=7]", "wheat[age=6]"), agua=9)
    varal(p, e, 1, C + 1, 17, 5, ("white", c.pano, "white"))
    p.por(1, C + 1, 14, "barrel[facing=up]").por(2, C + 1, 14, "composter[level=5]")
    lenha(p, 6, 14, 8, 14, C + 1)
    # dentro
    cama(p, 3, F + 1, 11, "south", c.pano)
    bau(p, 2, F + 1, 12, "north")
    jantar(p, e, 6, F + 1, 10, "potted_poppy")
    cozinha(p, 9, F + 1, 12)
    p.por(10, F + 1, 11, "crafting_table")
    p.por(2, F + 1, 8, "bookshelf").por(2, F + 2, 8, "potted_fern")
    p.por(7, F + 1, 12, e.madeira + "_slab[type=top]").por(7, F + 2, 12, "potted_red_tulip").por(6, F + 1, 12, "decorated_pot")
    prateleira(p, e, 6, F + 3, 12, "north", "bread", "bowl", "honey_bottle")
    prateleira(p, e, 5, F + 3, 12, "north", "flower_pot", "beetroot_soup", "apple")
    pano_de_parede(p, 3, F + 3, 12, "north", c.pano)
    tapete(p, 4, 9, 8, 11, F + 1, c.pano, "white")
    viga(p, e, 2, 10, F + 4, 10, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 3, C + 1, 15).marcar("porta", 4, F + 1, 14, "south")
    return p.fechar()


def casa_do_ipe(c):
    """Em L: um quarto puxado para a rua, a varanda no canto e um ipê-rosa no jardim."""
    e, C = E, CHAO
    p = Peca(17, 17, 21)
    F = C + 1
    alicerce(p, e, 1, 4, 7, 16)
    alicerce(p, e, 7, 10, 15, 16)
    varanda(p, e, 8, 15, 7, 9, F, (8, 11, 15), (9, 10), lados=(15,), luzes=(13,))
    p.encher((1, F, 4), (7, F, 16), e.base).encher((7, F, 10), (15, F, 16), e.base)
    p.encher((2, F, 5), (6, F, 15), e.piso).encher((2, F, 11), (14, F, 15), e.piso)
    p.encher((9, F, 6), (10, F, 6), DEGRAU)
    paredes(p, e, c, 1, 10, 15, 16, F + 1, 4)
    paredes(p, e, c, 1, 4, 7, 10, F + 1, 4)
    p.encher((3, F + 1, 10), (5, F + 3, 10), "air")
    t = Telhado(e)
    topo = t.duas_aguas(0, 16, 9, 17, F + 4, "eeee", "eeee")
    t.duas_aguas(0, 8, 3, 13, F + 4, "eeee", "eeee", eixo="z")
    t.agua(range(8, 17), range(6, 10), F + 3, "tbtb", "south")
    t.por(p, [(15, z) for z in range(10, 17)])
    t.oitao(p, (15,), range(10, 17), F + 5)
    t.oitao(p, range(1, 8), (4,), F + 5)
    t.oitao(p, (1,), range(10, 17), F + 5)
    # frente do quarto
    janela(p, e, c, 3, F + 2, 4, "north", larg=3, alt=2)
    p.por(4, F + 6, 4, "iron_bars")
    janela(p, e, c, 1, F + 2, 7, "west", alt=2, k=1)
    janela(p, e, c, 1, F + 2, 13, "west", alt=2, k=2)
    porta(p, 10, F + 1, 10, "north", c.porta)
    capacho(p, 10, F + 1, 9, gente=2)
    janela(p, e, c, 13, F + 2, 10, "north", alt=2)
    janela(p, e, c, 15, F + 2, 13, "east", alt=2)
    porta(p, 11, F + 1, 16, "south", c.porta)
    p.por(11, F, 17, FUNDO)
    janela(p, e, c, 6, F + 2, 16, "south", alt=2)
    chamine(p, e, 14, 15, F + 1, topo)
    banco(p, 13, F + 1, 8, "north", e.madeira)
    banco(p, 14, F + 1, 8, "north", e.madeira)
    # jardim
    mureta(p, e, 0, 16, 0, (9,))
    caminho(p, 9, 0, 5)
    caminho(p, 10, 5, 5)
    e.arvore(p, 13, C + 1, 3, 11)
    canteiro(p, 1, 1, 8, 3, C + 1, e.jardim, 4, .6)
    canteiro(p, 11, 5, 15, 6, C + 1, e.arbusto, 5, .8)
    # quintal
    fundos(p, e, 0, 16, 1, 20)
    forno(p, 3, C + 1, 18, "east")
    roca(p, 7, 18, 9, 19, C, ("pumpkin_stem[age=7]", "carrots[age=7]", "beetroots[age=3]"))
    fruteira(p, 14, C + 1, 18, 3, raio=2.2)
    p.por(12, C + 1, 19, "barrel[facing=up]")
    # dentro
    cama(p, 3, F + 1, 6, "north", c.pano)
    cama(p, 5, F + 1, 6, "north", "white")
    p.por(4, F + 1, 5, e.madeira + "_slab[type=top]").por(4, F + 2, 5, "potted_blue_orchid")
    bau(p, 2, F + 1, 8, "east")
    p.encher((3, F + 1, 8), (5, F + 1, 9), c.pano + "_carpet")
    jantar(p, e, 5, F + 1, 13, "potted_allium")
    cozinha(p, 13, F + 1, 15)
    p.por(14, F + 1, 14, "crafting_table").por(14, F + 1, 13, "water_cauldron[level=3]")
    p.por(2, F + 1, 15, "bookshelf").por(3, F + 1, 15, "bookshelf").por(2, F + 2, 15, "potted_fern")
    # quem mora aqui costura: tear, lã e pano bordado
    p.por(8, F + 1, 15, "loom[facing=north]").por(9, F + 1, 15, c.pano + "_wool").por(9, F + 2, 15, "white_carpet").por(7, F + 1, 15, "barrel[facing=up]").por(7, F + 2, 15, "potted_pink_tulip")
    pano_de_parede(p, 8, F + 3, 15, "north", c.pano)
    pano_de_parede(p, 9, F + 3, 15, "north", "white", c.pano, ("rhombus", "border"))
    prateleira(p, e, 12, F + 3, 15, "north", "bread", "bowl", "pumpkin_pie")
    prateleira(p, e, 13, F + 3, 15, "north", "honey_bottle", "apple", "bowl")
    prateleira(p, e, 6, F + 3, 7, "west", "book", "flower_pot", "book")
    tapete(p, 3, 12, 7, 14, F + 1, c.pano, "white")
    p.encher((8, F + 4, 11), (8, F + 4, 15), e.esteio + "[axis=z]")
    luz(p, 8, F + 4, 13)
    viga(p, e, 2, 6, F + 4, 7, 4)
    p.marcar("ponto", 9, C + 1, 2).marcar("quintal", 12, C + 1, 18).marcar("porta", 11, F + 1, 17, "south")
    return p.fechar()


def cimalha(p, x0, x1, z0, z1, y, bloco="smooth_quartz"):
    """Friso claro embaixo do beiral, em volta da casa inteira."""
    for x in range(x0, x1 + 1):
        p.por(x, y, z0, bloco + "_stairs[facing=south,half=top]").por(x, y, z1, bloco + "_stairs[facing=north,half=top]")
    for z in range(z0 + 1, z1):
        p.por(x0, y, z, bloco + "_stairs[facing=east,half=top]").por(x1, y, z, bloco + "_stairs[facing=west,half=top]")


def sobrado(c):
    """Dois andares e telhado de quatro águas, com alpendre na frente e a cozinha baixa atrás."""
    e, C = E, CHAO
    p = Peca(13, 22, 20)
    F, S = C + 1, C + 6                                                         # os dois pisos
    alicerce(p, e, 1, 5, 11, 12)
    p.encher((1, F, 5), (11, F, 12), e.base).encher((2, F, 6), (10, F, 11), e.piso)
    paredes(p, e, c, 1, 5, 11, 12, F + 1, 4)
    p.encher((1, S, 5), (11, S, 12), e.piso).paredes((1, S, 5), (11, S, 12), c.faixa)
    paredes(p, e, c, 1, 5, 11, 12, S + 1, 4, faixa=0)
    for x in (1, 11):
        for z in (5, 12):
            p.encher((x, F + 1, z), (x, S + 4, z), c.faixa)
    cimalha(p, 0, 12, 4, 13, S + 4)
    t = Telhado(e)
    t.quatro_aguas(0, 12, 4, 13, S + 5, "tbtee")
    t.por(p, [(x, z) for x in range(1, 12) for z in range(5, 13)])
    # alpendre: telhadinho até a parede, postes e dois bancos
    varanda(p, e, 2, 10, 3, 4, F, (2, 5, 7, 10), (6,), luzes=(3, 9))
    a = Telhado(e)
    a.agua(range(1, 12), range(2, 5), F + 3, "tbt", "south")
    a.por(p)
    p.por(6, F, 2, DEGRAU)
    porta(p, 6, F + 1, 5, "north", c.porta)
    capacho(p, 6, F + 1, 4, gente=2)
    banco(p, 3, F + 1, 4, "north", e.madeira)
    banco(p, 9, F + 1, 4, "north", e.madeira)
    # cozinha dos fundos
    alicerce(p, e, 1, 13, 7, 15)
    p.encher((1, F, 13), (7, F, 15), e.base).encher((2, F, 13), (6, F, 14), e.piso)
    p.encher((2, F + 1, 13), (6, F + 3, 14), "air")
    for z in (13, 14, 15):
        for x in range(1, 8):
            if x in (1, 7) or z == 15:
                p.encher((x, F + 2, z), (x, F + 3, z), e.parede).por(x, F + 1, z, c.faixa)
    k = Telhado(e)
    k.agua(range(0, 9), range(13, 17), F + 3, "btbt", "north")
    k.por(p, [(x, z) for x in (1, 7) for z in (13, 14, 15)] + [(x, 15) for x in range(1, 8)])
    k.oitao(p, (1, 7), (13, 14), F + 4)
    p.encher((3, F + 1, 12), (4, F + 3, 12), "air").encher((3, F, 12), (4, F, 12), e.piso)
    chamine(p, e, 2, 14, F + 1, F + 6)
    porta(p, 7, F + 1, 14, "east", c.porta)
    p.por(8, F, 14, "cobblestone_stairs[facing=west]")
    janela(p, e, c, 5, F + 2, 15, "south", larg=1, alt=1, folhas=False)
    # janelas
    for x in (3, 9):
        janela(p, e, c, x, F + 2, 5, "north", alt=2, vaso=False)
    for x in (3, 6, 9):
        janela(p, e, c, x, S + 2, 5, "north", alt=2, k=x + 1)
        janela(p, e, c, x, S + 2, 12, "south", alt=2, k=x)
    for z in (7, 10):
        for x, lado in ((1, "west"), (11, "east")):
            janela(p, e, c, x, S + 2, z, lado, alt=2, k=z)
            janela(p, e, c, x, F + 2, z, lado, alt=2, k=z + 1)
    # escada de dentro
    for i in range(5):
        p.por(10, F + 1 + i, 6 + i, e.madeira + "_stairs[facing=south]")
        if i:
            p.encher((10, F + 1, 6 + i), (10, F + i, 6 + i), e.madeira + "_planks")
    p.encher((10, S, 6), (10, S, 9), "air")
    p.encher((9, S + 1, 6), (9, S + 1, 9), e.cerca)
    # frente e fundos
    mureta(p, e, 0, 12, 0, (6,))
    caminho(p, 6, 0, 1)
    canteiro(p, 1, 1, 5, 1, C + 1, "rose_bush*2|peony|allium|poppy|short_grass", 3, .9)
    canteiro(p, 7, 1, 11, 1, C + 1, "lilac|rose_bush*2|oxeye_daisy|poppy|short_grass", 8, .9)
    canteiro(p, 1, 2, 5, 2, C + 1, e.arbusto, 2, .8)
    canteiro(p, 7, 2, 11, 2, C + 1, e.arbusto, 4, .8)
    fundos(p, e, 0, 12, 1, 19)
    varal(p, e, 1, C + 1, 18, 6, (c.pano, "white", "white", c.pano))
    p.por(9, C + 1, 13, "barrel[facing=up]").por(10, C + 1, 13, "water_cauldron[level=3]")
    roca(p, 8, 16, 11, 18, C, ("beetroots[age=3]", "carrots[age=7]", None, "potatoes[age=7]"), agua=10)
    # dentro
    jantar(p, e, 6, F + 1, 8, "potted_red_tulip")
    tapete(p, 4, 7, 8, 9, F + 1, c.pano, "white")
    p.por(2, F + 1, 6, "bookshelf").por(2, F + 2, 6, "bookshelf").por(2, F + 1, 8, "crafting_table")
    for x in (6, 7, 8):
        assento(p, x, F + 1, 11, "north", e.madeira)                            # o sofá embaixo do pano bordado
    p.por(9, F + 1, 11, "barrel[facing=up]").por(9, F + 2, 11, "potted_fern")
    pano_de_parede(p, 6, F + 3, 11, "north", c.pano)
    pano_de_parede(p, 8, F + 3, 11, "north", c.pano)
    prateleira(p, e, 7, F + 3, 11, "north", "book", "clock", "book")
    prateleira(p, e, 9, F + 3, 9, "west", "flower_pot", "book", "spyglass")
    prateleira(p, e, 2, F + 2, 13, "east", "bread", "bowl", "honey_bottle")
    p.por(3, F + 1, 14, "smoker[facing=north,lit=true]").por(4, F + 1, 14, "barrel[facing=up]").por(5, F + 1, 14, "water_cauldron[level=3]")
    cama(p, 3, S + 1, 10, "south", c.pano)
    cama(p, 7, S + 1, 10, "south", "white")
    bau(p, 5, S + 1, 11, "north")
    tapete(p, 3, 7, 7, 9, S + 1, c.pano, "white")
    p.por(2, S + 1, 6, "bookshelf").por(2, S + 2, 6, "potted_fern")
    pano_de_parede(p, 5, S + 3, 11, "north", c.pano, desenhos=("rhombus", "border"))
    prateleira(p, e, 7, S + 3, 11, "north", "book", "flower_pot", "book")
    luz(p, 6, S, 8)                                                             # no teto de baixo; em cima o tapete a cobre
    viga(p, e, 2, 10, S + 4, 8, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 10, C + 1, 15).marcar("porta", 8, F + 1, 14, "east")
    return p.fechar()


def casa_do_forno(c):
    """Estreita, de empena para a rua, com um puxado de lado para o forno de barro e a lenha."""
    e, C = E, CHAO
    p = Peca(13, 16, 17)
    F = C + 1
    alicerce(p, e, 1, 5, 7, 13)
    p.encher((1, F, 5), (7, F, 13), e.base).encher((2, F, 6), (6, F, 12), e.piso)
    paredes(p, e, c, 1, 5, 7, 13, F + 1, 4)
    varanda(p, e, 2, 6, 3, 4, F, (2, 6), (3, 4, 5))
    p.encher((3, F, 2), (5, F, 2), DEGRAU)
    t = Telhado(e)
    topo = t.duas_aguas(0, 8, 4, 14, F + 4, "eeee", "eeee", eixo="z")
    t.agua(range(9, 13), range(6, 13), F + 2, "btbt", "west")
    t.agua(range(1, 8), range(2, 5), F + 4, "btb", "south")
    t.por(p, [(x, z) for x in (1, 7) for z in range(5, 14)])
    t.oitao(p, range(1, 8), (5, 13), F + 5)
    # puxado do forno
    p.encher((8, C, 6), (12, C, 13), PEDRA)
    for z in (6, 9, 12):
        p.encher((12, C + 1, z), (12, C + 2, z), e.esteio)
    forno(p, 10, C + 1, 8, "north")
    lenha(p, 11, 11, 11, 12, C + 1, eixo="x")
    p.por(8, C + 1, 12, "barrel[facing=up]").por(8, C + 1, 11, "barrel[facing=up]").por(8, C + 2, 11, "potted_fern").por(9, C + 1, 12, "crafting_table")
    # portas e janelas
    porta(p, 4, F + 1, 5, "north", c.porta)
    capacho(p, 4, F + 1, 4, gente=1)
    p.por(4, F + 6, 5, "iron_bars")
    banco(p, 6, F + 1, 4, "north", e.madeira)
    p.por(2, F + 1, 4, "barrel[facing=up]").por(2, F + 2, 4, e.luz)
    janela(p, e, c, 1, F + 2, 8, "west", alt=2)
    janela(p, e, c, 1, F + 2, 11, "west", alt=2, k=1)
    janela(p, e, c, 4, F + 2, 13, "south", larg=1, alt=2)
    porta(p, 7, F + 1, 10, "east", c.porta)
    p.por(8, F, 10, "cobblestone_stairs[facing=west]")
    chamine(p, e, 6, 12, F + 1, topo)
    # terreno
    mureta(p, e, 0, 12, 0, (4,))
    caminho(p, 4, 0, 1)
    canteiro(p, 1, 1, 3, 2, C + 1, e.jardim, 6)
    canteiro(p, 6, 1, 11, 4, C + 1, e.jardim, 7, .5)
    fundos(p, e, 0, 12, 1, 16)
    ipe(p, 9, C + 1, 3, 4, "dark_oak_log", semente=21, raio=2.4)
    roca(p, 2, 14, 7, 15, C, ("carrots[age=7]", None, "beetroots[age=3]"), agua=5)
    # dentro
    cama(p, 3, F + 1, 11, "south", c.pano)
    bau(p, 2, F + 1, 12, "north")
    jantar(p, e, 3, F + 1, 8, "potted_dandelion")
    p.por(5, F + 1, 12, "smoker[facing=north,lit=true]").por(6, F + 1, 6, "bookshelf").por(6, F + 2, 6, "potted_poppy")
    # quem mora aqui faz pão: o bolo do dia e as prateleiras cheias
    p.por(6, F + 1, 7, "barrel[facing=up]").por(6, F + 1, 8, "barrel[facing=up]").por(6, F + 2, 8, "cake").por(2, F + 1, 6, "decorated_pot")
    prateleira(p, e, 6, F + 3, 7, "west", "bread", "honey_bottle", "bread")
    prateleira(p, e, 6, F + 3, 8, "west", "pumpkin_pie", "cookie", "pumpkin_pie")
    pano_de_parede(p, 2, F + 3, 6, "south", c.pano)
    tapete(p, 2, 7, 4, 9, F + 1, c.pano, "white")
    viga(p, e, 2, 6, F + 4, 9, 4)
    p.marcar("ponto", 4, C + 1, 1).marcar("quintal", 9, C + 1, 11).marcar("porta", 8, F + 1, 10, "east")
    return p.fechar()


def casa_da_benzedeira(c):
    """Casinha de duas águas cercada de ervas; ela atende na varanda."""
    e, C = E, CHAO
    p = Peca(13, 14, 16)
    F = C + 1
    ervas = "fern*3|allium*2|azure_bluet|lily_of_the_valley|cornflower"
    alicerce(p, e, 2, 6, 10, 11)
    varanda(p, e, 2, 10, 3, 5, F, (2, 10), (5, 6, 7, 8, 9), lados=(2, 10), luzes=(3, 9))
    p.encher((2, F, 6), (10, F, 11), e.base).encher((3, F, 7), (9, F, 10), e.piso)
    paredes(p, e, c, 2, 6, 10, 11, F + 1, 4)
    t = Telhado(e)
    topo = t.duas_aguas(1, 11, 2, 12, F + 3, "tbtbte", "teee")
    t.por(p, [(x, z) for x in (2, 10) for z in range(6, 12)] + [(x, 6) for x in range(2, 11)])
    t.oitao(p, (2, 10), range(6, 12), F + 5)
    p.encher((5, F, 2), (9, F, 2), DEGRAU)
    porta(p, 8, F + 1, 6, "north", c.porta)
    capacho(p, 8, F + 1, 5, gente=0)                                            # quem mora aqui é ela, e a banca já a chama
    janela(p, e, c, 4, F + 2, 6, "north", alt=2)
    janela(p, e, c, 2, F + 2, 8, "west", alt=2)
    janela(p, e, c, 10, F + 2, 8, "east", alt=2, k=1)
    chamine(p, e, 9, 10, F + 1, topo)
    banca(p, "benzedeira", 5, F + 1, 4)
    # jardim de ervas
    mureta(p, e, 0, 12, 0, (7,))
    caminho(p, 7, 0, 1)
    canteiro(p, 1, 1, 6, 2, C + 1, ervas, 21, .85)
    canteiro(p, 8, 1, 11, 2, C + 1, ervas, 22, .85)
    for z in range(3, 12):
        for x in (1, 11):
            if acaso(x, 0, z, 5) < .7:
                p.por(x, C + 1, z, "fern" if z % 3 else "allium")
    fundos(p, e, 0, 12, 1, 15)
    canteiro(p, 1, 13, 11, 14, C + 1, "fern*2|allium|azalea|flowering_azalea|lily_of_the_valley", 23, .6)
    cama(p, 4, F + 1, 9, "south", "white")
    bau(p, 3, F + 1, 10, "north")
    cozinha(p, 8, F + 1, 10)
    p.por(3, F + 1, 7, "bookshelf").por(3, F + 2, 7, "potted_fern")
    mesa(p, e, 6, F + 1, 8, "potted_lily_of_the_valley")
    # as ervas secam penduradas na viga
    viga(p, e, 3, 9, F + 4, 8, 6)
    for x in (4, 5, 8):
        p.por(x, F + 3, 8, "hanging_roots")
    prateleira(p, e, 6, F + 3, 10, "north", "allium", "honey_bottle", "fern")
    prateleira(p, e, 7, F + 3, 10, "north", "glass_bottle", "lily_of_the_valley", "bowl")
    pano_de_parede(p, 6, F + 3, 7, "south", "white", "green")
    tapete(p, 5, 7, 7, 9, F + 1, "green", "white")
    p.marcar("ponto", 7, C + 1, 1)
    return p.fechar()


# ------------------------------------------------------------------ o marco: paiol com roda d'água
def roda(p, x, y, z, madeira="oak"):
    """Roda d'água de nove blocos, de frente para a rua: aro redondo em z e z + 1, raios e o eixo que entra na casa de trás."""
    aro = {(0, 4): "#", (1, 4): "#", (2, 4): "e", (2, 3): "#", (3, 3): "#", (3, 2): "#", (4, 2): "d", (4, 1): "#", (4, 0): "#"}
    tabua = mistura("%s_planks*3|stripped_%s_log[axis=z]" % (madeira, madeira))
    for (dx, dy), t in aro.items():
        for sx in (1, -1):
            for sy in (1, -1):
                for i in (0, 1):
                    q = (x + sx * dx, y + sy * dy, z + i)
                    if t == "#":
                        p.por(*q, tabua)
                    else:
                        p.por(*q, "%s_stairs[facing=%s,half=%s]" % (madeira, "west" if sx > 0 else "east", "bottom" if sy > 0 else "top"))
    escuro = "stripped_dark_oak_log"
    for d in (1, 2, 3):
        p.por(x + d, y, z, escuro + "[axis=x]").por(x - d, y, z, escuro + "[axis=x]").por(x, y + d, z, escuro + "[axis=y]").por(x, y - d, z, escuro + "[axis=y]")
    for sx in (1, -1):
        for sy in (1, -1):
            p.por(x + sx, y + sy, z, "dark_oak_fence").por(x + 2 * sx, y + 2 * sy, z, "dark_oak_fence")
    p.encher((x, y, z - 1), (x, y, z + 3), "dark_oak_log[axis=z]")


def caixa_dagua(p, e, x, y, z, alto):
    """Caixa d'água de tábua em cima de quatro pernas de tora, com telhadinho pontudo. (x, z) é o meio; a água fica em y + alto."""
    perna, tabua = "stripped_dark_oak_log", mistura("spruce_planks*3|stripped_spruce_log[axis=y]")
    for dx in (-1, 1):
        for dz in (-1, 1):
            p.por(x + dx, y - 1, z + dz, e.base).encher((x + dx, y, z + dz), (x + dx, y + alto - 2, z + dz), perna)
    for h in range(2, alto - 2, 3):
        for d in (-1, 1):
            p.por(x, y + h, z + d, "spruce_fence").por(x + d, y + h, z, "spruce_fence")
    p.encher((x - 1, y + alto - 1, z - 1), (x + 1, y + alto - 1, z + 1), "stripped_dark_oak_wood")
    p.paredes((x - 1, y + alto, z - 1), (x + 1, y + alto + 1, z + 1), tabua).por(x, y + alto, z, "water").por(x, y + alto + 1, z, "air")
    t = Telhado(e)
    t.quatro_aguas(x - 2, x + 2, z - 2, z + 2, y + alto + 2, "te")
    t.por(p)


def paiol(c):
    """O marco da fazenda: paiol alto de tábua vermelha, roda d'água de frente para a praça, lanternim e um galo de ferro na ponta."""
    e, C = E, CHAO
    p = Peca(21, 24, 19)
    F = C
    # ---- paiol
    alicerce(p, e, 9, 3, 19, 13, C - 1)
    p.encher((9, C, 3), (19, C, 13), PEDRA)
    tabua, claro = "mangrove_planks", "smooth_quartz"
    esteio = "stripped_dark_oak_log"
    p.encher((10, F + 1, 4), (18, F + 9, 12), "air")
    p.paredes((9, F + 1, 3), (19, F + 5, 13), tabua)
    p.paredes((9, F + 1, 3), (19, F + 1, 13), e.base)
    for x in (9, 19):
        for z in (3, 6, 10, 13):
            p.encher((x, F + 1, z), (x, F + 5, z), esteio)
        p.por(x, F + 3, 8, e.vidro).por(x, F + 4, 8, e.vidro)
    t = Telhado(e)
    topo = t.duas_aguas(8, 20, 2, 14, F + 5, "eeeeee", "eeeeee", eixo="z")
    t.por(p)
    t.oitao(p, range(9, 20), (3, 13), F + 6, tabua)
    for z in (3, 13):
        p.encher((10, F + 6, z), (18, F + 6, z), esteio + "[axis=x]")
    # portão grande de moldura clara, aberto para a rua
    p.encher((13, F + 1, 3), (15, F + 3, 3), "air")
    p.encher((12, F + 1, 3), (12, F + 4, 3), claro).encher((16, F + 1, 3), (16, F + 4, 3), claro).encher((13, F + 4, 3), (15, F + 4, 3), claro)
    for y in range(F + 1, F + 4):
        for x in (10, 11, 17, 18):
            p.por(x, y, 2, "dark_oak_trapdoor[facing=north,open=true]")
    # boca do sótão com a talha de içar fardo
    p.encher((13, F + 8, 3), (15, F + 9, 3), claro).por(14, F + 8, 3, "hay_block[axis=z]").por(14, F + 9, 3, "air")
    p.por(14, F + 10, 2, esteio + "[axis=z]").por(14, F + 9, 2, "iron_chain[axis=y]").por(14, F + 8, 2, "hay_block[axis=x]")
    # lanternim e o galo
    y = topo
    for x in (13, 14, 15):
        for z in (7, 8, 9):
            p.por(x, y - 1, z, tabua).por(x, y, z, tabua)
            p.por(x, y + 1, z, claro if x != 14 and z != 8 else "dark_oak_fence")
    p.por(14, y + 1, 8, e.luz)
    lt = Telhado(e)
    lt.quatro_aguas(12, 16, 6, 10, y + 2, "ee")
    lt.por(p)
    p.por(14, y + 5, 8, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=baixo]", dict(id="galetocraft:galo_do_telhado"))
    p.por(14, y + 6, 8, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=baixo]")
    # dentro: fardos, sacas e a escada do sótão
    for x, z, h in ((10, 12, 3), (11, 12, 3), (12, 12, 2), (10, 11, 2), (11, 11, 1), (17, 12, 2), (18, 12, 3), (18, 11, 2), (18, 10, 1)):
        p.encher((x, F + 1, z), (x, F + h, z), "hay_block[axis=%s]" % ("x" if (x + z) % 2 else "z"))
    for x, z in ((10, 4), (10, 5), (11, 4), (18, 4), (18, 5)):
        p.por(x, F + 1, z, "barrel[facing=up]")
    p.por(10, F + 2, 4, "barrel[facing=up]").por(18, F + 2, 4, "composter[level=7]")
    p.encher((10, F + 6, 9), (18, F + 6, 12), "spruce_planks").encher((11, F + 7, 9), (17, F + 7, 9), "spruce_fence")
    p.encher((14, F + 1, 12), (14, F + 7, 12), "ladder[facing=north]")
    p.encher((11, F + 7, 11), (12, F + 7, 12), "hay_block[axis=x]").por(17, F + 7, 12, "hay_block[axis=z]")
    p.encher((10, F + 5, 7), (18, F + 5, 7), esteio + "[axis=x]")
    luz(p, 12, F + 5, 7)
    luz(p, 16, F + 5, 7)
    # ---- casa da roda
    alicerce(p, e, 1, 7, 8, 12, C)
    p.encher((2, C + 1, 8), (8, C + 5, 11), "air")
    p.paredes((1, C + 1, 7), (8, C + 4, 12), e.parede).paredes((1, C + 1, 7), (8, C + 1, 12), c.faixa)
    p.encher((2, C, 8), (8, C, 11), "spruce_planks")
    h = Telhado(e)
    h.duas_aguas(0, 8, 6, 14, C + 4, "eeee", "eeee")
    h.por(p)
    h.oitao(p, (1,), range(7, 13), C + 5)
    janela(p, e, c, 1, C + 2, 9, "west", larg=2, alt=1)
    porta(p, 4, C + 1, 12, "south", c.porta)
    p.por(4, C + 1, 10, "polished_andesite_slab[type=top]").por(4, C + 2, 10, "grindstone[face=floor,facing=north]")
    p.por(2, C + 1, 11, "barrel[facing=up]").por(2, C + 1, 10, "barrel[facing=up]").por(2, C + 2, 11, "barrel[facing=north]")
    viga(p, e, 2, 8, C + 5, 10, 6)
    # ---- roda, poço da roda e a bica, que vem da caixa d'água por cima do telhado e cai na frente da roda
    canal = mistura("stone_bricks*2|cobblestone*2|mossy_cobblestone")
    p.encher((0, C - 2, 1), (8, C, 6), canal).encher((1, C - 1, 2), (7, C, 5), "water")
    p.encher((0, C + 1, 1), (8, C + 1, 1), "stone_brick_slab[type=bottom]").encher((0, C + 1, 2), (0, C + 1, 6), "stone_brick_slab[type=bottom]")
    p.por(1, C + 1, 2, "lily_pad").por(3, C + 1, 3, "lily_pad")
    roda(p, 4, C + 4, 4)
    B = C + 10
    caixa_dagua(p, e, 7, C + 1, 16, B - C - 1)
    for z in range(4, 15):
        p.por(7, B - 1, z, "spruce_slab[type=top]").por(7, B, z, "water")
        p.por(6, B, z, "spruce_trapdoor[facing=west,open=true]").por(8, B, z, "spruce_trapdoor[facing=east,open=true]")
    p.por(7, B, 15, "water")
    p.por(7, B, 3, "water[level=1]").encher((7, C + 1, 3), (7, B - 1, 3), "water[level=8]")
    for z in (8, 13):
        p.por(6, B - 1, z, "spruce_slab[type=top]").por(8, B - 1, z, "spruce_slab[type=top]")
    # terreno
    canteiro(p, 1, 14, 4, 18, C + 1, "short_grass*3|dandelion|poppy", 5, .5)
    canteiro(p, 10, 15, 20, 18, C + 1, "short_grass*3|dandelion|poppy", 6, .4)
    p.por(18, C + 1, 1, "hay_block[axis=x]").por(19, C + 1, 1, "hay_block[axis=z]").por(18, C + 2, 1, "hay_block[axis=z]")
    p.por(10, C + 1, 1, "barrel[facing=up]")
    caminho(p, 13, 0, 2), caminho(p, 14, 0, 2), caminho(p, 15, 0, 2)
    ladrilho(p, 14, C, 2)
    p.marcar("ponto", 14, C + 1, 1).marcar("ponto", 14, C + 1, 7)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, portão no norte)
def terreiro_dos_galetos(c):
    """Cercado com a casinha dos galetos da terra: poleiro, cocho, monte de feno e uma mangueira que dá sombra."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14), (6, 0), (8, 0)):
        p.por(x, C + 1, z, e.esteio).por(x, C + 2, z, e.capa + "_slab[type=bottom]")
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    for x in range(1, 14):
        for z in range(1, 14):
            a = acaso(x // 2, 0, z // 2, 3) * .6 + acaso(x, 0, z, 4) * .4
            if a < .5:
                p.por(x, C, z, "coarse_dirt" if a < .3 else "dirt_path")
    p.encher((7, C, 0), (7, C, 6), "dirt_path")
    # casinha aberta: dá para ver quem está no poleiro
    alicerce(p, e, 8, 8, 13, 12)
    p.encher((8, C + 1, 8), (13, C + 1, 12), "spruce_planks").encher((9, C + 1, 7), (12, C + 1, 7), "spruce_stairs[facing=south]")
    for x in (8, 13):
        for z in (8, 12):
            p.encher((x, C + 2, z), (x, C + 4, z), e.esteio)
        p.encher((x, C + 2, 9), (x, C + 2, 11), e.cerca).encher((x, C + 5, 8), (x, C + 5, 12), e.esteio + "[axis=z]")
    p.encher((9, C + 2, 12), (12, C + 3, 12), "spruce_planks").encher((9, C + 4, 12), (12, C + 4, 12), e.cerca)
    t = Telhado(e)
    t.duas_aguas(7, 14, 7, 13, C + 5, "btb", "btb")
    t.por(p)
    poleiro(p, e, 10, C + 2, 11, "north", 2)
    p.por(12, C + 2, 11, "hay_block[axis=x]").por(9, C + 2, 11, "hay_block[axis=z]")
    # cocho, feno e sombra
    p.encher((2, C + 1, 12), (4, C + 1, 12), "water_cauldron[level=3]")
    p.por(1, C + 1, 8, "hay_block[axis=x]").por(2, C + 1, 8, "hay_block[axis=z]").por(1, C + 1, 9, "hay_block[axis=x]").por(1, C + 2, 8, "hay_block[axis=z]")
    e.sombra(p, 4, C + 1, 4, 5)
    banco(p, 4, C + 1, 6, "south", e.madeira)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 6, C + 1, 9)
    return p.fechar()


def canavial(c):
    """Fileiras de cana com regos d'água, um espantalho de chapéu e o carro de boi carregado."""
    e, C = E, CHAO
    p = Peca(15, 12, 15)
    p.encher((1, C - 1, 1), (13, C - 1, 13), "dirt")
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    for x in range(1, 14):
        k = (x - 1) % 4 if x < 7 else (x - 8) % 4
        for z in range(3, 14):
            if x == 7:
                p.por(x, C, z, "dirt_path")
            elif z in (3, 13) or k == 3:
                p.por(x, C, z, "grass_block")
            elif k == 1:
                p.por(x, C, z, "water")
            else:
                p.por(x, C, z, "grass_block").encher((x, C + 1, z), (x, C + 2 + int(acaso(x, 0, z, 6) * 2.6), z), "sugar_cane")
    p.encher((1, C, 1), (13, C, 2), "dirt_path").por(7, C, 0, "dirt_path")
    # espantalho
    p.por(7, C + 1, 8, e.cerca).por(7, C + 2, 8, "hay_block[axis=y]").por(6, C + 2, 8, e.cerca).por(8, C + 2, 8, e.cerca).por(8, C + 3, 8, "air").por(7, C + 3, 8, "carved_pumpkin[facing=north]")
    # carro de boi parado, cheio de cana
    p.encher((10, C + 1, 1), (12, C + 1, 1), "spruce_slab[type=top]").encher((10, C + 2, 1), (11, C + 2, 1), "hay_block[axis=x]").por(9, C + 1, 1, e.cerca)
    for x in (10, 12):
        p.por(x, C + 1, 2, "dark_oak_trapdoor[facing=south,open=true]")
    p.por(2, C + 1, 1, "barrel[facing=up]").por(3, C + 1, 1, "barrel[facing=up]").por(2, C + 2, 1, "barrel[facing=up]")
    lampiao(p, e, 5, C + 1, 1)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 4).marcar("ponto", 7, C + 1, 6)
    return p.fechar()


def pomar(c):
    """Pés de fruta em volta de uma mesa de piquenique."""
    e, C = E, CHAO
    p = Peca(15, 13, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    for x, z, copa, s in ((3, 4, "flowering_azalea_leaves", 1), (11, 4, "oak_leaves", 2), (3, 11, "oak_leaves", 3), (11, 11, "flowering_azalea_leaves", 4)):
        fruteira(p, x, C + 1, z, 3 + s % 2, copa=copa + "[persistent=true]", raio=2.5, semente=s)
    p.encher((7, C, 0), (7, C, 6), "dirt_path").encher((5, C, 6), (9, C, 9), "dirt_path")
    p.encher((6, C + 1, 7), (8, C + 1, 7), e.madeira + "_slab[type=top]").por(7, C + 2, 7, "potted_dandelion")
    for x in (6, 7, 8):
        banco(p, x, C + 1, 6, "south", e.madeira)
        banco(p, x, C + 1, 8, "north", e.madeira)
    p.por(5, C + 1, 11, "barrel[facing=up]").por(9, C + 1, 11, "barrel[facing=up]").por(9, C + 1, 12, "composter[level=4]")
    canteiro(p, 1, 1, 6, 13, C + 1, e.jardim, 11, .28)
    canteiro(p, 8, 1, 13, 13, C + 1, e.jardim, 12, .28)
    lampiao(p, e, 5, C + 1, 2)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def casas_geminadas(c):
    """Três casas de parede-meia na beira da calçada, cada uma de uma cor; a do meio tem sobrado."""
    e, C = E, CHAO
    p = Peca(19, 18, 17)
    F = C + 1
    voltas = E.cores.index(c)
    cores = [E.cores[(voltas + i) % len(E.cores)] for i in range(3)]
    alicerce(p, e, 0, 2, 18, 10)
    p.encher((0, C, 0), (18, C, 1), mistura("polished_andesite*4|stone_bricks"))
    altos = (4, 8, 4)
    # as do lado primeiro, a do meio por cima
    t = Telhado(e)
    t.duas_aguas(0, 18, 1, 11, F + 4, "eeeee", "eeeee")
    t2 = Telhado(e)
    t2.duas_aguas(5, 13, 1, 11, F + 8, "tbtbt", "tbtbt")
    for i, k in enumerate(cores):
        x0 = 6 * i
        paredes(p, e, k, x0, 2, x0 + 6, 10, F + 1, altos[i])
        p.encher((x0 + 1, F, 3), (x0 + 5, F, 9), e.piso)
    p.paredes((0, F, 2), (18, F, 10), e.base)
    t.c = {q: v for q, v in t.c.items() if not 6 <= q[0] <= 12}
    t.por(p, [(x, z) for x in (0, 18) for z in range(2, 11)])
    t.oitao(p, (0, 18), range(2, 11), F + 5)
    t2.por(p, [(x, z) for x in range(6, 13) for z in range(2, 11)])
    p.encher((7, F + 5, 3), (11, F + 5, 9), e.piso).paredes((6, F + 5, 2), (12, F + 5, 10), cores[1].faixa)
    for x in (6, 12):
        t2.oitao(p, (x,), range(2, 11), F + 9)
        for z in (2, 10):
            p.encher((x, F + 1, z), (x, F + 8, z), cores[1].faixa)
    for z in (2, 10):
        p.encher((0, F + 1, z), (0, F + 4, z), cores[0].faixa).encher((18, F + 1, z), (18, F + 4, z), cores[2].faixa)
    for i, k in enumerate(cores):
        x0 = 6 * i
        d, j = (x0 + 2, x0 + 4) if i != 1 else (x0 + 4, x0 + 2)
        porta(p, d, F + 1, 2, "north", k.porta)
        p.por(d, F, 1, "stone_brick_stairs[facing=south]")
        janela(p, e, k, j, F + 2, 2, "north", alt=2, k=i)
        capacho(p, d, C + 1, 0, gente=1, porta=i)
        porta(p, x0 + 3, F + 1, 10, "south", k.porta)
        p.por(x0 + 3, F, 11, FUNDO)
        cama(p, x0 + 2, F + 1, 8, "south", k.pano)
        bau(p, x0 + 1, F + 1, 9, "north") if i == 0 else p.por(x0 + 1, F + 1, 9, "barrel[facing=up]")
        p.por(x0 + 5, F + 1, 9, "smoker[facing=north,lit=true]").por(x0 + 5, F + 1, 8, "crafting_table")
        jantar(p, e, x0 + 4, F + 1, 5, k.flores[0])
        tapete(p, x0 + 2, 4, x0 + 5, 6, F + 1, k.pano, "white")
        prateleira(p, e, x0 + 1, F + 3, 6, "east", *(("bread", "bowl", "honey_bottle"), ("book", "clock", "book"), ("flower_pot", "apple", "bowl"))[i])
        pano_de_parede(p, x0 + 5, F + 3, 7, "west", k.pano)
        if i == 1:
            luz(p, x0 + 3, F + 5, 6)
        else:
            viga(p, e, x0 + 1, x0 + 5, F + 4, 6, x0 + 3)
            p.por(x0 + 3, F + 3, 1, e.luz + "[hanging=true]")                   # embaixo do beiral, entre a porta e a janela
    for x, fora in ((8, 7), (10, 11)):
        janela(p, e, cores[1], x, F + 7, 2, "north", alt=2, k=x, folhas=False)
        p.encher((fora, F + 7, 1), (fora, F + 8, 1), folha(cores[1].folha, "north"))
        p.por(x, F + 7, 10, e.vidro)
    # o quarto de cima da casa do meio, com a escada de mão
    viga(p, e, 7, 11, F + 8, 6, 9)
    p.encher((7, F + 1, 3), (7, F + 5, 3), "ladder[facing=south]")
    p.encher((7, F + 6, 8), (7, F + 6, 9), "bookshelf")
    cama(p, 11, F + 6, 8, "south", cores[1].pano)
    bau(p, 9, F + 6, 9, "north")
    tapete(p, 8, 5, 10, 7, F + 6, cores[1].pano, "white")
    # vasos na calçada e quintais
    for x in (0, 6, 12, 18):
        p.por(x, C, 1, "rooted_dirt").por(x, C + 1, 1, "flowering_azalea" if x % 12 else "azalea")
    fundos(p, e, 0, 18, 11, 16)
    p.encher((6, C + 1, 12), (6, C + 1, 15), e.cerca).encher((12, C + 1, 12), (12, C + 1, 15), e.cerca)
    varal(p, e, 1, C + 1, 15, 5, (cores[0].pano, "white", cores[0].pano))
    roca(p, 7, 14, 11, 15, C, ("carrots[age=7]", None, "potatoes[age=7]", "beetroots[age=3]"), agua=8)
    fruteira(p, 15, C + 1, 14, 3, raio=2)
    p.marcar("ponto", 9, C + 1, 0).marcar("ponto", 3, C + 1, 0).marcar("ponto", 15, C + 1, 0)
    return p.fechar()


def armazem(c):
    """Armazém de secos e molhados: arcos na frente e sobrado em cima."""
    e, C = E, CHAO
    p = Peca(17, 22, 18)
    F, S = C + 1, C + 6
    alicerce(p, e, 1, 2, 15, 13)
    p.encher((1, F, 2), (15, F, 4), e.ladrilho).encher((1, F, 5), (15, F, 13), e.base).encher((2, F, 6), (14, F, 12), e.piso)
    p.encher((1, F, 1), (15, F, 1), DEGRAU)
    paredes(p, e, c, 1, 5, 15, 13, F + 1, 4)
    p.encher((1, S, 2), (15, S, 13), e.piso).paredes((1, S, 2), (15, S, 13), c.faixa)
    # arcos
    for x in (1, 5, 11, 15):
        p.encher((x, F + 1, 2), (x, F + 4, 2), e.parede).por(x, F + 1, 2, c.faixa)
    for x in range(2, 15):
        if x not in (5, 11):
            p.por(x, F + 4, 2, e.parede)
    for a, b in ((2, 4), (6, 10), (12, 14)):
        p.por(a, F + 3, 2, "smooth_quartz_stairs[facing=east,half=top]").por(b, F + 3, 2, "smooth_quartz_stairs[facing=west,half=top]")
    for x in (1, 15):
        p.encher((x, F + 4, 3), (x, F + 4, 4), e.parede)
    # andar de cima, da largura toda
    paredes(p, e, c, 1, 2, 15, 13, S + 1, 4, faixa=0)
    for x in (1, 15):
        for z in (2, 13):
            p.encher((x, S + 1, z), (x, S + 4, z), c.faixa)
    cimalha(p, 0, 16, 1, 14, S + 4)
    t = Telhado(e)
    t.quatro_aguas(0, 16, 1, 14, S + 5, "tbteee")
    t.por(p, [(x, z) for x in range(1, 16) for z in range(2, 14)])
    for x in (3, 6, 10, 13):
        janela(p, e, c, x, S + 2, 2, "north", alt=2, k=x)
        janela(p, e, c, x, S + 2, 13, "south", alt=2, k=x + 1)
    porta(p, 8, S + 1, 2, "north", c.porta)
    for z in (5, 10):
        for x, lado in ((1, "west"), (15, "east")):
            janela(p, e, c, x, S + 2, z, lado, alt=2, k=z)
            janela(p, e, c, x, F + 2, z + 1, lado, alt=2, k=z + 1)
    # sacada
    p.encher((6, S, 1), (10, S, 1), e.madeira + "_slab[type=top]").encher((6, S + 1, 1), (10, S + 1, 1), e.cerca)
    # loja: portas largas e prateleiras
    porta(p, 7, F + 1, 5, "north", c.porta, "right")
    porta(p, 9, F + 1, 5, "north", c.porta)
    capacho(p, 9, F + 1, 4, gente=2)
    janela(p, e, c, 3, F + 2, 5, "north", larg=2, alt=2)
    janela(p, e, c, 12, F + 2, 5, "north", larg=2, alt=2, k=1)
    for x in range(2, 15):
        if x not in (10, 11, 12):
            p.por(x, F + 1, 12, "barrel[facing=%s]" % ("up" if x % 2 else "north")).por(x, F + 3, 12, "bookshelf" if x % 3 else "barrel[facing=north]")
            prateleira(p, e, x, F + 2, 12, "north", *(("bread", "honey_bottle", "bowl"), ("candle", "glass_bottle", "flower_pot"), ("apple", "pumpkin_pie", "cookie"), ("book", "clock", "paper"))[x % 4])
    p.encher((6, F + 1, 9), (12, F + 1, 9), "spruce_slab[type=top]").por(7, F + 2, 9, "potted_red_tulip").por(11, F + 2, 9, "cake")
    p.por(2, F + 1, 7, "hay_block[axis=x]").por(2, F + 1, 8, "hay_block[axis=z]").por(2, F + 2, 7, "hay_block[axis=z]").por(14, F + 1, 7, "decorated_pot").por(14, F + 1, 8, "decorated_pot")
    luz(p, 5, S, 8)
    luz(p, 11, S, 8)
    for x in (3, 8, 13):
        p.por(x, F + 4, 3, e.luz + "[hanging=true]")                            # um lampião no fundo de cada arco
    for i in range(5):
        p.por(3 + i, F + 1 + i, 11, e.madeira + "_stairs[facing=east]")
        if i:
            p.encher((3 + i, F + 1, 11), (3 + i, F + i, 11), e.madeira + "_planks")
    p.encher((3, S, 11), (6, S, 11), "air").encher((3, S + 1, 10), (7, S + 1, 10), e.cerca)
    cama(p, 13, S + 1, 11, "south", c.pano)
    cama(p, 11, S + 1, 11, "south", "white")
    bau(p, 12, S + 1, 12, "north")
    jantar(p, e, 5, S + 1, 5, "potted_fern")
    tapete(p, 9, 5, 13, 9, S + 1, c.pano, "white")
    p.por(14, S + 1, 7, "jukebox").por(14, S + 1, 6, "bookshelf").por(14, S + 1, 8, "bookshelf").por(14, S + 2, 6, "potted_fern").por(14, S + 2, 8, "potted_red_tulip")
    for x in (10, 11, 12):
        assento(p, x, S + 1, 4, "south", e.madeira)
    prateleira(p, e, 14, S + 3, 7, "west", "book", "clock", "book")
    pano_de_parede(p, 8, S + 3, 12, "north", c.pano)
    pano_de_parede(p, 4, S + 3, 3, "south", c.pano, desenhos=("rhombus", "border"))
    viga(p, e, 2, 14, S + 4, 7, 5, 11)
    # calçada
    p.encher((0, C, 0), (16, C, 0), mistura("polished_andesite*4|stone_bricks"))
    p.por(0, C, 0, "rooted_dirt").por(0, C + 1, 0, "azalea").por(16, C, 0, "rooted_dirt").por(16, C + 1, 0, "flowering_azalea")
    p.por(3, F + 1, 3, "barrel[facing=up]").por(2, F + 1, 3, "barrel[facing=up]").por(2, F + 2, 3, "potted_oxeye_daisy").por(13, F + 1, 4, "hay_block[axis=x]").por(14, F + 1, 4, "barrel[facing=up]")
    porta(p, 11, F + 1, 13, "south", c.porta)
    p.por(11, F, 14, FUNDO)
    fundos(p, e, 0, 16, 14, 17)
    lenha(p, 2, 15, 5, 15, C + 1)
    p.por(14, C + 1, 15, "barrel[facing=up]").por(15, C + 1, 15, "barrel[facing=up]").por(15, C + 2, 15, "barrel[facing=up]")
    p.marcar("ponto", 8, C + 1, 0).marcar("ponto", 8, F + 1, 3)
    return p.fechar()


def _oitavado(r):
    """As casas de um oitavado de raio r em volta de (0, 0)."""
    return {(x, z) for x in range(-r, r + 1) for z in range(-r, r + 1) if abs(x) + abs(z) <= r + r // 2 + (r % 2 and r > 3)}


def pracinha(c):
    """Pracinha de bairro com um coreto de oito lados no meio, bancos e canteiros."""
    e, C = E, CHAO
    p = Peca(17, 16, 17)
    calcada = mistura("polished_andesite*4|stone_bricks|andesite")
    for x in range(17):
        for z in range(17):
            d = max(abs(x - 8), abs(z - 8))
            q = math.hypot(x - 8, z - 8)
            if x == 8 and z < 5 or 4.6 <= q < 6.6 or d == 8 and not (x in (0, 16) and z in (0, 16)):
                p.por(x, C, z, calcada)
    # coreto
    base = _oitavado(4)
    borda = {(x, z) for x, z in base if any((x + dx, z + dz) not in base for dx, dz in PASSO.values())}
    for x, z in base:
        p.encher((8 + x, 0, 8 + z), (8 + x, C + 1, 8 + z), e.base).por(8 + x, C + 1, 8 + z, e.ladrilho)
    for x, z in borda:
        p.por(8 + x, C + 2, 8 + z, e.cerca).por(8 + x, C + 5, 8 + z, "smooth_quartz")
        if abs(x) == 4 and abs(z) == 2 or abs(x) == 2 and abs(z) == 4:
            p.encher((8 + x, C + 2, 8 + z), (8 + x, C + 4, 8 + z), e.esteio)
    p.por(8, C + 2, 4, "air").por(8, C + 1, 3, DEGRAU)
    t = Telhado(e)
    y = C + 6
    for r, tipo in ((5, "b"), (4, "t"), (3, "e"), (2, "e"), (1, "e")):
        for x, z in _oitavado(r) - (_oitavado(r - 1) if r > 1 else set()):
            lado = ("north" if z > 0 else "south") if abs(z) >= abs(x) else ("west" if x > 0 else "east")
            canto = tipo == "e" and abs(x) and abs(z) and abs(x) + abs(z) >= r + r // 2
            t._quer(8 + x, 8 + z, y, "b" if canto else tipo, lado)
            if r < 4:
                p.por(8 + x, y - 1, 8 + z, e.telha.cheio())                     # sem isto dá para ver o céu entre um anel e outro
        y += tipo in "te"
    t.por(p)
    p.encher((6, C + 6, 6), (10, C + 6, 10), "smooth_quartz").por(8, y - 1, 8, e.telha.cheio()).por(8, y, 8, "lightning_rod[facing=up]")
    p.por(8, C + 5, 8, e.luz + "[hanging=true]")
    # bancos, canteiros e lampiões
    for z in (6, 7, 9, 10):
        banco(p, 1, C + 1, z, "east", e.madeira)
        banco(p, 15, C + 1, z, "west", e.madeira)
        banco(p, z, C + 1, 15, "north", e.madeira)
    for x, z in ((1, 3), (15, 3), (3, 15), (13, 15)):
        lampiao(p, e, x, C + 1, z)
    for x0, z0 in ((1, 1), (11, 1), (1, 11), (11, 11)):
        canteiro(p, x0, z0, x0 + 4, z0 + 4, C + 1, "rose_bush|peony|allium*2|poppy*2|oxeye_daisy*2|cornflower|short_grass*2", x0 + z0, .7)
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 1).marcar("ponto", 3, C + 1, 8).marcar("ponto", 13, C + 1, 8)
    return p.fechar()


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:plains", "minecraft:sunflower_plains", "minecraft:forest", "minecraft:flower_forest", "minecraft:birch_forest")
CASAS = dict(varanda=casa_da_varanda, ipe=casa_do_ipe, sobrado=sobrado, forno=casa_do_forno)
GRANDES = dict(armazem=armazem, geminadas=casas_geminadas)
MARCO = paiol
TERREIRO = terreiro_dos_galetos
VERDES = dict(pomar=pomar, canavial=canavial)
BENZEDEIRA = casa_da_benzedeira
PRACINHA = pracinha
