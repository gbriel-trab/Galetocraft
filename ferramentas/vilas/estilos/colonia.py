"""Colônia das araucárias: madeira à mostra na parede, telhado bem em pé com renda branca na beira, pinheiro, parreira e moinho de vento.

As ruas são de terra e cascalho entre muros baixos de pedra e canteiros azuis. Onde neva, a vila varre a rua (Varrida, no jogo).
"""
from ..kit import *
from ..pecas import OPOSTO, Peca
from ..tracado import RUA, placa, plantar

TELHAS = Telha("dark_oak*6|spruce")
CLARA = Telha("pale_oak")                                                        # a tábua branca que contorna o telhado
MADEIRO = "stripped_dark_oak_log"                                                # a madeira à mostra na parede
PEDRA = mistura("cobblestone*4|andesite*2|stone_bricks|mossy_cobblestone")
DEGRAU = "cobblestone_stairs[facing=south]"
FUNDO = "cobblestone_stairs[facing=north]"
AZUL = "cornflower*5|allium*4|blue_orchid*3"                                     # as hortênsias


# ------------------------------------------------------------------ as plantas do lugar
def araucaria(p, x, y, z, alto=8, semente=1, voltas=((-2, 4, 3.4, 0, 1.2), (0, 4, 2.9, .5, 1.2)), grosso=False):
    """Pinheiro-do-paraná: tronco reto e pelado e, só lá no alto, os galhos abertos como um candelabro, cada um com o seu tufo na ponta.

    voltas: de baixo para cima, (altura contada do topo do tronco, quantos galhos, comprimento, giro, tamanho do tufo).
    """
    folha, t = "spruce_leaves[persistent=true]", y + alto
    livre = lambda a, h, b: p.dentro(a, h, b) and not p.na_roda(a, b) and p.ver(a, h, b) is None

    def tufo(a, h, b, largo):
        for f, r in ((0, largo + .3), (1, largo - .2)):
            for i, j in disco(r):
                if livre(a + i, h + f, b + j):
                    p.por(a + i, h + f, b + j, folha)
    for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)) if grosso else ((0, 0),):
        p.encher((x + a, y, z + b), (x + a, t - (a or b) % 2, z + b), "spruce_log[axis=y]")
    pontas = []
    for sobe, n, longe, giro, largo in voltas:
        for g in range(n):
            a = (g + giro) * math.tau / n + (semente % 2) * math.tau / n / 2 * (n != 4)
            sx, sz = math.sin(a), -math.cos(a)
            for k in range(1, int(longe * 2)):
                d = k / 2
                q = round(x + sx * d), t + sobe + round(1.6 * (d / longe) ** 2), round(z + sz * d)
                if livre(*q):
                    p.por(*q, "spruce_wood[axis=%s]" % ("x" if abs(sx) > abs(sz) else "z"))
            pontas.append((round(x + sx * longe), t + sobe + 2, round(z + sz * longe), largo))
    for q in pontas:
        tufo(*q)
    tufo(x, t + 1, z, 1.2 + grosso)


def platano(p, x, y, z, semente=1, raio=2.8):
    """Árvore de sombra de copa clara, a que faz túnel nas estradas da serra."""
    fruteira(p, x, y, z, 4, "oak_log", "birch_leaves[persistent=true]", raio, semente)


def hortensia(p, x0, z0, x1, z1, y, semente=1, cheio=.85):
    canteiro(p, x0, z0, x1, z1, y, AZUL + "|lilac|short_grass", semente, cheio)


def parreira(p, x0, z0, x1, z1, y, semente=1, cachos=.4):
    """A latada: varas ao comprido com a folhagem entre elas e os cachos de uva pendurados. y é a altura das varas."""
    for x in range(x0, x1 + 1):
        vara = (x - x0) % 2 == 1
        for z in range(z0, z1 + 1):
            if vara:
                p.por(x, y, z, "stripped_spruce_log[axis=z]")
                k = acaso(x, y, z, semente)
                if k < cachos and p.ver(x, y - 1, z) is None:
                    p.por(x, y - 1, z, ("amethyst_cluster", "large_amethyst_bud", "medium_amethyst_bud")[int(k / cachos * 3)] + "[facing=down]")
            elif acaso(x, y, z, semente + 1) < .8:
                p.por(x, y, z, "oak_leaves[persistent=true]" if acaso(x, y, z, semente + 2) < .7 else "azalea_leaves[persistent=true]")
            if acaso(x, y + 1, z, semente + 3) < .3 and p.ver(x, y + 1, z) is None:
                p.por(x, y + 1, z, "oak_leaves[persistent=true]")


# ------------------------------------------------------------------ partes das casas
def travessa(p, x0, z0, x1, z1, y, bloco=MADEIRO):
    """Uma volta de madeira deitada em cima da parede."""
    p.encher((x0, y, z0), (x1, y, z0), bloco + "[axis=x]").encher((x0, y, z1), (x1, y, z1), bloco + "[axis=x]")
    p.encher((x0, y, z0 + 1), (x0, y, z1 - 1), bloco + "[axis=z]").encher((x1, y, z0 + 1), (x1, y, z1 - 1), bloco + "[axis=z]")


def enxaimel(p, c, x0, z0, x1, z1, y, alto, xs=(), zs=(), meio=()):
    """Quatro paredes de madeira à mostra: esteio nos cantos e em cada x e z ditos, travessa em cima, e a cor da casa entre eles. Por dentro fica ar."""
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), c.faixa)
    for h in (*meio, alto):
        travessa(p, x0, z0, x1, z1, y + h)
    for x in (x0, *xs, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + alto - 1, z), MADEIRO + "[axis=y]")
    for z in zs:
        for x in (x0, x1):
            p.encher((x, y, z), (x, y + alto - 1, z), MADEIRO + "[axis=y]")


def empena(p, t, xs, z, y, pano, postes=(), travessas=()):
    """O triângulo embaixo do telhado, com a mesma madeira à mostra."""
    for x in xs:
        for h in range(y, t.altura(x, z) + 1):
            p.por(x, h, z, MADEIRO + "[axis=x]" if h in travessas else MADEIRO + "[axis=y]" if x in postes else pano)


def empena_z(p, t, x, zs, y, pano, postes=()):
    """O mesmo, numa parede de lado."""
    for z in zs:
        for h in range(y, t.altura(x, z) + 1):
            p.por(x, h, z, MADEIRO + "[axis=y]" if z in postes else pano)


def renda(p, t, lugares, lado):
    """O lambrequim: tábua branca recortada, pendurada na beira do telhado. lado: para onde ela olha."""
    for x, z in lugares:
        y = t.altura(x, z)
        if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
            p.por(x, y, z, "pale_oak_trapdoor[facing=%s,open=true,half=top]" % OPOSTO[lado])


def ripado(p, x0, x1, z, y, lado="north", so=None):
    """A mesma renda, reta, embaixo da viga de uma varanda."""
    for x in range(x0, x1 + 1):
        if so is None or x in so:
            p.por(x, y, z, "pale_oak_trapdoor[facing=%s,open=true,half=top]" % OPOSTO[lado])


def tabuado(p, cor, x0, z0, x1, z1, y, alto):
    """Paredes de tábua pintada com os cantos brancos."""
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), cor)
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + alto - 1, z), "stripped_pale_oak_log[axis=y]")


def frente(p, e, x0, x1, z, portoes):
    """Cerquinha branca com dois moirões de pedra no portão."""
    for x in range(x0, x1 + 1):
        if x in portoes:
            continue
        if any(x + d in portoes for d in (-1, 1)) or x in (x0, x1):
            p.por(x, CHAO + 1, z, "cobblestone").por(x, CHAO + 2, z, "cobblestone_slab[type=bottom]" if x in (x0, x1) else e.luz)
        else:
            p.por(x, CHAO + 1, z, "pale_oak_fence")


def comer(p, e, x, y, z, flor):
    mesa(p, e, x, y, z, flor)
    assento(p, x - 1, y, z, "east", e.madeira)
    assento(p, x + 1, y, z, "west", e.madeira)


def fogao(p, x, y, z, lado="north", passo=1):
    """Fogão a lenha com a chapa, a lenha do lado e a chaleira."""
    p.por(x, y, z, "smoker[facing=%s,lit=true]" % lado).por(x - passo, y, z, "blast_furnace[facing=%s,lit=false]" % lado)


def pipas(p, x, y, z, *pilhas, lado="north", passo=(1, 0)):
    """Barris deitados, um em cima do outro."""
    for i, n in enumerate(pilhas):
        for h in range(n):
            p.por(x + passo[0] * i, y + h, z + passo[1] * i, "barrel[facing=%s]" % lado)


def _toalha(x, z, d):
    """Praça da cidade: pedra e, em volta da roda, a toalha xadrez do café colonial."""
    if 9.7 < d < 10.6 or 14.6 <= d < 15.5:
        return "stone_bricks"
    if 9.7 < d < 14.6:
        return ("smooth_quartz", "cherry_planks", "red_terracotta")[x // 2 % 2 + z // 2 % 2]
    return PEDRA(x, 0, z)


E = Estilo(
    id="colonia",
    cores=[Cor("calcite", "mangrove_door", "mangrove_trapdoor", ("potted_red_tulip", "potted_poppy", "potted_red_tulip"), "red"),
           Cor("bricks", "pale_oak_door", "pale_oak_trapdoor", ("potted_white_tulip", "potted_poppy", "potted_oxeye_daisy"), "white"),
           Cor("smooth_sandstone", "warped_door", "warped_trapdoor", ("potted_red_tulip", "potted_pink_tulip", "potted_poppy"), "cyan"),
           Cor("light_blue_terracotta", "birch_door", "birch_trapdoor", ("potted_pink_tulip", "potted_allium", "potted_white_tulip"), "yellow")],
    parede="calcite",
    telha=TELHAS,
    cumeeira=Telha("spruce"),
    madeira="spruce", esteio="stripped_spruce_log",
    base=mistura("cobblestone*4|andesite*2|mossy_cobblestone"),
    piso=mistura("spruce_planks*3|oak_planks"),
    ladrilho=mistura("stone_bricks*3|andesite|cobblestone"),
    capa="cobblestone", movel="spruce",
    rua=mistura("dirt_path*8|gravel*2|coarse_dirt"),
    pedra=PEDRA,
    roda=mistura("packed_mud"), risco=mistura("red_terracotta"),
    aro=mistura("stone_bricks*3|cobblestone|mossy_stone_bricks"),
    praca=_toalha,
    jardim=AZUL + "|white_tulip*2|lilac*2|short_grass*2",
    arbusto="azalea|large_fern",
    moita="lilac|azalea|large_fern",
    mato="short_grass*4|fern*5|large_fern*2",
    beira=AZUL + "|lilac*2|fern*3|short_grass*2",
    sebe="spruce_leaves[persistent=true]*9|azalea_leaves[persistent=true]*5",
    pe="cobblestone_wall", guia="cobblestone*5|mossy_cobblestone*2|stone_brick",
    arvore=lambda p, x, y, z, s: araucaria(p, x, y, z, 7, s),
    sombra=lambda p, x, y, z, s: platano(p, x, y, z, s),
    alta=lambda p, x, y, z, s: araucaria(p, x, y, z, 9 + s % 2, s),
)


def pintura(c):
    """A tábua pintada que combina com a cor da casa."""
    return {"red": "mangrove_planks", "white": "pale_oak_planks", "cyan": "warped_planks", "yellow": "bamboo_planks"}[c.pano]


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_de_enxaimel(c):
    """Dois andares de madeira à mostra, o de cima avançado sobre a porta, empena alta para a rua e flor em toda janela."""
    e, C = E, CHAO
    p = Peca(13, 23, 19)
    F, S = C + 1, C + 5
    alicerce(p, e, 2, 4, 10, 13)
    p.encher((2, F, 5), (10, F, 13), e.base).encher((3, F, 6), (9, F, 12), e.piso).encher((2, F, 4), (10, F, 4), e.ladrilho)
    enxaimel(p, c, 2, 5, 10, 13, F + 1, 3, (6,), (9,))
    p.encher((2, S, 4), (10, S, 13), e.piso)
    travessa(p, 2, 4, 10, 13, S)
    enxaimel(p, c, 2, 4, 10, 13, S + 1, 3, (5, 7), (7, 10))
    for x in (2, 10):
        p.encher((x, F + 1, 4), (x, F + 3, 4), e.esteio + "[axis=y]")
    t = Telhado(e)
    t.duas_aguas(1, 11, 3, 14, S + 3, "EeEeE", "EeEeE", eixo="z")
    t.por(p)
    for z in (4, 13):
        empena(p, t, range(2, 11), z, S + 5, c.faixa, (4, 8), (S + 8,))
    beira = [(x, z) for x in range(1, 12) for z in (3, 14)]
    t.beirada(p, beira, CLARA)
    renda(p, t, [(x, 3) for x in range(1, 12)], "north"), renda(p, t, [(x, 14) for x in range(1, 12)], "south")
    # frente
    porta(p, 4, F + 1, 5, "north", c.porta)
    capacho(p, 4, F + 1, 4, gente=2)
    p.encher((3, F, 3), (5, F, 3), DEGRAU)
    janela(p, e, c, 7, F + 2, 5, "north", larg=3, alt=2, folhas=False)
    janela(p, e, c, 3, S + 2, 4, "north", larg=2, alt=2, folhas=False)
    janela(p, e, c, 8, S + 2, 4, "north", larg=2, alt=2, folhas=False, k=1)
    janela(p, e, c, 6, S + 6, 4, "north", alt=2, k=2)
    # lados e fundo
    for x, lado in ((2, "west"), (10, "east")):
        janela(p, e, c, x, F + 2, 7, lado, alt=2, k=x)
        janela(p, e, c, x, S + 2, 8, lado, larg=2, alt=2, folhas=False, k=x)
    janela(p, e, c, 4, S + 2, 13, "south", alt=2), janela(p, e, c, 8, S + 2, 13, "south", alt=2, k=1)
    janela(p, e, c, 6, S + 6, 13, "south", alt=2, k=2)
    porta(p, 5, F + 1, 13, "south", c.porta)
    p.por(5, F, 14, FUNDO)
    chamine(p, e, 9, 11, F + 1, S + 9, mistura("stone_bricks*3|cobblestone"))
    # terreno
    frente(p, e, 0, 12, 0, (4,))
    p.encher((4, C, 0), (4, C, 2), e.pedra)
    hortensia(p, 1, 1, 2, 3, C + 1, 1), hortensia(p, 6, 1, 11, 2, C + 1, 2)
    canteiro(p, 6, 3, 11, 3, C + 1, "azalea|fern", 3, .8)
    fundos(p, e, 0, 12, 1, 18)
    lenha(p, 7, 14, 10, 14, C + 1, 2, "spruce_log", "z")
    roca(p, 1, 16, 5, 17, C, ("beetroots[age=3]", "carrots[age=7]", None, "potatoes[age=7]"), agua=3)
    araucaria(p, 9, C + 1, 16, 9, 3)
    p.por(11, C + 1, 14, "barrel[facing=up]").por(1, C + 1, 14, "composter[level=5]")
    # dentro, embaixo
    comer(p, e, 7, F + 1, 8, "potted_red_tulip")
    fogao(p, 9, F + 1, 12), p.por(9, F + 1, 10, "crafting_table").por(7, F + 1, 12, "water_cauldron[level=3]")
    for i in range(4):
        if i:
            p.encher((3, F + 1, 7 + i), (3, F + i, 7 + i), e.madeira + "_planks")
        p.por(3, F + 1 + i, 7 + i, e.madeira + "_stairs[facing=south]")
    p.encher((3, S, 7), (3, S, 9), "air").encher((4, S + 1, 7), (4, S + 1, 9), e.cerca)
    p.por(9, F + 1, 6, "bookshelf").por(9, F + 2, 6, "potted_fern")
    prateleira(p, e, 8, F + 3, 12, "north", "bread", "honey_bottle", "bowl")
    prateleira(p, e, 9, F + 3, 9, "west", "bowl", "apple", "pumpkin_pie")
    tapete(p, 6, 7, 8, 9, F + 1, c.pano, "white" if c.pano != "white" else "red")
    luz(p, 6, S, 9)
    # em cima
    cama(p, 6, S + 1, 11, "south", c.pano), cama(p, 8, S + 1, 11, "south", "white")
    bau(p, 7, S + 1, 12, "north")
    p.por(9, S + 1, 5, "bookshelf").por(9, S + 2, 5, "potted_fern").por(3, S + 1, 5, "bookshelf").por(3, S + 1, 12, "decorated_pot")
    pano_de_parede(p, 7, S + 3, 12, "north", c.pano)
    tapete(p, 5, 7, 8, 9, S + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 3, 9, S + 4, 8, 6)
    p.marcar("ponto", 4, C + 1, 1).marcar("quintal", 6, C + 1, 15).marcar("porta", 5, F + 1, 14, "south")
    return p.fechar()


def casa_da_cantina(c):
    """A maior: porão de pedra com as pipas de vinho, a casa de tábua pintada em cima, varanda de fora a fora e, do lado, a mesa embaixo da parreira."""
    e, C = E, CHAO
    p = Peca(17, 24, 20)
    F, cor = C + 4, pintura(c)
    pedra = mistura("cobblestone*3|andesite*2|stone_bricks*2|mossy_cobblestone")
    alicerce(p, e, 1, 6, 11, 14)
    # o porão
    p.encher((1, C, 6), (11, C, 14), e.ladrilho).encher((2, C + 1, 7), (10, C + 3, 13), "air").paredes((1, C + 1, 6), (11, C + 3, 14), pedra)
    p.encher((1, F, 4), (11, F, 14), e.piso)
    travessa(p, 1, 6, 11, 14, F, "stripped_spruce_log")
    tabuado(p, cor, 1, 6, 11, 14, F + 1, 4)
    travessa(p, 1, 6, 11, 14, F + 5, "stripped_pale_oak_log")
    t = Telhado(e)
    t.duas_aguas(0, 12, 5, 15, F + 4, "EeEeE", "EeEeE")
    a = Telhado(e)
    a.agua(range(0, 13), range(3, 5), F + 4, "bt", "south")
    a.por(p), t.por(p)
    for x in (1, 11):
        empena_z(p, t, x, range(6, 15), F + 6, cor)
        for h in (F + 7, F + 8):
            p.por(x, h, 10, e.vidro)
    t.beirada(p, [(x, z) for x in (0, 12) for z in range(5, 16)], CLARA), a.beirada(p, [(x, 3) for x in range(0, 13)] + [(x, 4) for x in (0, 12)], CLARA)
    renda(p, t, [(0, z) for z in range(5, 16)], "west"), renda(p, t, [(12, z) for z in range(5, 16)], "east")
    # a mansarda: uma janelinha com telhado próprio no meio da água da frente
    m = Telhado(e)
    m.duas_aguas(4, 8, 5, 9, F + 7, "Ee", "Ee", eixo="z")
    m.c = {q: v for q, v in m.c.items() if v[1] > t.c[q][1] - 1}
    m.por(p)
    for x in (5, 6, 7):
        p.encher((x, F + 6, 6), (x, m.altura(x, 6), 6), cor)
    janela(p, e, c, 6, F + 8, 6, "north", folhas=False, k=1)
    m.beirada(p, [(x, 5) for x in range(4, 9)], CLARA)
    # a varanda, com a escada de pedra do lado
    for x in (1, 6, 11):
        p.encher((x, C + 1, 4), (x, F - 1, 4), pedra)
    for x in (1, 4, 8, 11):
        p.encher((x, F + 1, 4), (x, F + 3, 4), "pale_oak_fence")
    p.encher((1, F, 4), (11, F, 4), "stripped_spruce_log[axis=x]")
    ripado(p, 1, 11, 3, F + 3)
    for x in range(1, 12):
        if x != 2:
            p.por(x, F + 1, 4, "pale_oak_fence")
    for z in (4, 5):
        p.por(1, F + 1, z, "pale_oak_fence").por(11, F + 1, z, "pale_oak_fence")
    for i in range(4):
        x = 6 - i
        p.encher((x, C, 2), (x, C + i, 3), pedra).por(x, C + 1 + i, 3, "cobblestone_stairs[facing=west]")
        p.encher((x, C + 1, 2), (x, C + 1 + i, 2), pedra).por(x, C + 2 + i, 2, "cobblestone_wall")
    p.encher((1, C, 2), (2, F, 3), pedra).encher((1, F + 1, 2), (2, F + 1, 2), "cobblestone_wall").por(1, F + 1, 3, "cobblestone_wall").por(2, F, 3, e.ladrilho)
    porta(p, 6, F + 1, 6, "north", c.porta)
    capacho(p, 6, F + 1, 5, gente=2)
    for x in (3, 8):
        janela(p, e, c, x, F + 2, 6, "north", larg=2, alt=2, vaso=False, folhas=False)
    for i, x in enumerate((5, 7, 10)):                                          # os vasos ficam no parapeito: a varanda é estreita, e é por ela que se chega à porta
        p.por(x, F + 2, 4, c.flores[i % len(c.flores)])
    for x, lado in ((1, "west"), (11, "east")):
        janela(p, e, c, x, F + 2, 9, lado, larg=2, alt=2, folhas=False, k=x)
        p.por(x, C + 2, 8, "iron_bars").por(x, C + 2, 12, "iron_bars")
    for x in (3, 8):
        janela(p, e, c, x, F + 2, 14, "south", alt=2, k=x)
    p.por(3, F + 3, 4, e.luz + "[hanging=true]").por(9, F + 3, 4, e.luz + "[hanging=true]")
    banco(p, 10, F + 1, 5, "north", e.madeira)
    # a porta do porão, embaixo da varanda, e o que há lá dentro
    p.por(8, C + 1, 6, "spruce_door[facing=south,half=lower,hinge=left]").por(8, C + 2, 6, "spruce_door[facing=south,half=upper,hinge=left]")
    p.por(9, C + 1, 6, "spruce_door[facing=south,half=lower,hinge=right]").por(9, C + 2, 6, "spruce_door[facing=south,half=upper,hinge=right]")
    pipas(p, 10, C + 1, 5, 2), p.por(7, C + 1, 5, "barrel[facing=up]").por(7, C + 2, 5, c.flores[0]).por(7, C + 3, 5, e.luz + "[hanging=true]")
    pipas(p, 2, C + 1, 13, 2, 2, 1, 2, 2), pipas(p, 2, C + 1, 8, 2, 2, 2, lado="east", passo=(0, 1)), pipas(p, 10, C + 1, 9, 2, 1, 2, lado="west", passo=(0, 1))
    mesa(p, e, 6, C + 1, 10, "candle[candles=3,lit=true]"), assento(p, 5, C + 1, 10, "east", e.madeira), assento(p, 7, C + 1, 10, "west", e.madeira)
    p.por(4, C + 2, 13, "candle[candles=2,lit=true]").por(9, C + 1, 13, "decorated_pot").por(8, C + 1, 13, "honeycomb_block").por(8, C + 2, 13, "honeycomb_block")
    luz(p, 6, F, 10)
    # a parreira
    for z in (4, 9, 14):
        for x in (12, 16):
            p.encher((x, C + 1, z), (x, C + 3, z), "spruce_log[axis=y]")
        p.encher((12, C + 4, z), (16, C + 4, z), "spruce_log[axis=x]")
    parreira(p, 12, 3, 16, 15, C + 5, 5, .45)
    for z in (4, 9, 14):
        for x in (13, 15):
            p.por(x, C + 4, z, "spruce_log[axis=x]")
    p.encher((13, C, 1), (15, C, 15), e.pedra)
    for z in (6, 7, 11, 12):
        mesa(p, e, 14, C + 1, z), banco(p, 13, C + 1, z, "east", e.madeira), banco(p, 15, C + 1, z, "west", e.madeira)
    p.por(14, C + 2, 6, "decorated_pot").por(14, C + 2, 7, "cake").por(14, C + 2, 11, "potted_red_tulip").por(14, C + 2, 12, "candle[candles=3,lit=true]")
    # terreno
    frente(p, e, 0, 16, 0, (8, 14))
    p.encher((8, C, 0), (8, C, 5), e.pedra).encher((6, C, 1), (15, C, 1), e.pedra).encher((6, C, 2), (7, C, 5), e.pedra).encher((9, C, 2), (9, C, 5), e.pedra)
    hortensia(p, 1, 1, 4, 1, C + 1, 4), hortensia(p, 10, 2, 11, 4, C + 1, 6)
    fundos(p, e, 0, 16, 1, 19)
    pipas(p, 2, C + 1, 15, 1, 2, lado="south"), lenha(p, 5, 15, 9, 15, C + 1, 2, "spruce_log", "z")
    p.por(11, C + 1, 16, "water_cauldron[level=3]").por(4, C + 1, 15, "composter[level=6]")
    roca(p, 2, 17, 8, 18, C, ("beetroots[age=3]", "wheat[age=7]", None, "carrots[age=7]", "potatoes[age=7]", "wheat[age=6]"), agua=4)
    platano(p, 13, C + 1, 17, 6, 2.3)
    # dentro
    cama(p, 3, F + 1, 12, "south", c.pano), cama(p, 5, F + 1, 12, "south", "white")
    bau(p, 4, F + 1, 13, "north")
    comer(p, e, 5, F + 1, 9, "potted_white_tulip")
    fogao(p, 10, F + 1, 13), p.por(10, F + 1, 11, "crafting_table").por(7, F + 1, 13, "water_cauldron[level=3]")
    chamine(p, e, 8, 13, F + 1, F + 11, mistura("stone_bricks*3|cobblestone"))
    p.por(2, F + 1, 7, "bookshelf").por(2, F + 2, 7, "potted_fern").por(10, F + 1, 7, "decorated_pot")
    prateleira(p, e, 9, F + 3, 13, "north", "bread", "honey_bottle", "pumpkin_pie"), prateleira(p, e, 10, F + 3, 12, "west", "apple", "bowl", "bread")
    pano_de_parede(p, 4, F + 3, 13, "north", c.pano)
    tapete(p, 4, 8, 7, 10, F + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 10, F + 5, 10, 6)
    p.marcar("ponto", 8, C + 1, 1).marcar("ponto", 14, C + 1, 9).marcar("ponto", 9, C + 1, 5)
    return p.fechar()


def casa_do_lambrequim(c):
    """Baixa, de tábua pintada, com renda branca em toda beirada e o alpendre de telhadinho próprio no meio da frente."""
    e, C = E, CHAO
    p = Peca(13, 19, 18)
    F, cor = C + 1, pintura(c)
    alicerce(p, e, 1, 6, 11, 12), alicerce(p, e, 4, 3, 8, 5)
    p.encher((1, F, 6), (11, F, 12), e.base).encher((2, F, 7), (10, F, 11), e.piso).encher((4, F, 3), (8, F, 5), e.piso)
    tabuado(p, cor, 1, 6, 11, 12, F + 1, 3)
    travessa(p, 1, 6, 11, 12, F + 4, "stripped_pale_oak_log")
    t = Telhado(e)
    topo = t.duas_aguas(0, 12, 5, 13, F + 3, "EeEe", "EeEe")
    t.duas_aguas(3, 9, 2, 9, F + 3, "EeE", "EeE", eixo="z")
    t.por(p)
    for x in (1, 11):
        empena_z(p, t, x, range(6, 13), F + 5, cor)
        p.por(x, F + 6, 9, e.vidro)
    empena(p, t, range(3, 10), 6, F + 5, cor)
    t.beirada(p, [(x, z) for x in (0, 12) for z in range(5, 14)] + [(x, 2) for x in range(3, 10)], CLARA)
    renda(p, t, [(0, z) for z in range(5, 14)], "west"), renda(p, t, [(12, z) for z in range(5, 14)], "east"), renda(p, t, [(x, 2) for x in (3, 4, 5, 7, 8, 9)], "north")
    ripado(p, 1, 11, 5, F + 2, so=(1, 2, 10, 11)), ripado(p, 1, 11, 13, F + 2, "south")
    # o alpendre
    for x in (4, 8):
        p.encher((x, F + 1, 3), (x, F + 3, 3), "stripped_pale_oak_log[axis=y]").por(x, F + 1, 4, "pale_oak_fence").por(x, F + 1, 5, "pale_oak_fence")
    p.encher((4, F + 4, 3), (8, F + 4, 3), "stripped_pale_oak_log[axis=x]")
    empena(p, t, range(4, 9), 3, F + 5, cor), p.por(6, F + 6, 3, e.vidro)
    p.por(6, F + 3, 4, e.luz + "[hanging=true]").encher((5, F + 4, 4), (7, F + 4, 5), "spruce_planks")
    p.encher((5, F, 2), (7, F, 2), DEGRAU)
    porta(p, 6, F + 1, 6, "north", c.porta)
    capacho(p, 6, F + 1, 5, gente=2)
    banco(p, 5, F + 1, 5, "north", e.madeira), banco(p, 7, F + 1, 5, "north", e.madeira)
    for x in (2, 9):
        janela(p, e, c, x, F + 2, 6, "north", larg=2, alt=2, folhas=False, k=x)
    for x, lado in ((1, "west"), (11, "east")):
        janela(p, e, c, x, F + 2, 9, lado, alt=2, k=x)
    janela(p, e, c, 8, F + 2, 12, "south", alt=2, k=2)
    porta(p, 4, F + 1, 12, "south", c.porta)
    p.por(4, F, 13, FUNDO)
    chamine(p, e, 10, 11, F + 1, topo, "bricks")
    # frente
    frente(p, e, 0, 12, 0, (6,))
    p.encher((6, C, 0), (6, C, 1), e.pedra)
    hortensia(p, 1, 1, 4, 2, C + 1, 7), hortensia(p, 8, 1, 11, 2, C + 1, 8)
    hortensia(p, 1, 3, 2, 4, C + 1, 9), hortensia(p, 10, 3, 11, 4, C + 1, 10)
    # quintal: a araucária, a mesa do pinhão e a lenha
    fundos(p, e, 0, 12, 1, 17)
    araucaria(p, 9, C + 1, 15, 10, 4)
    lenha(p, 6, 13, 9, 13, C + 1, 1, "spruce_log", "z")
    p.por(2, C + 1, 15, "campfire[lit=true,signal_fire=false,facing=north]")
    banco(p, 4, C + 1, 15, "west", e.madeira), banco(p, 2, C + 1, 16, "north", e.madeira)
    p.por(1, C + 1, 14, "barrel[facing=up]").por(11, C + 1, 13, "composter[level=7]")
    # dentro
    cama(p, 3, F + 1, 10, "south", c.pano), cama(p, 6, F + 1, 10, "south", "white")
    bau(p, 2, F + 1, 11, "north")
    comer(p, e, 7, F + 1, 8, "potted_allium")
    fogao(p, 9, F + 1, 11), p.por(10, F + 1, 9, "crafting_table")
    p.por(2, F + 1, 7, "bookshelf").por(2, F + 2, 7, "potted_fern").por(2, F + 1, 9, "loom[facing=east]")
    prateleira(p, e, 8, F + 3, 11, "north", "bread", "bowl", "honey_bottle"), prateleira(p, e, 10, F + 3, 8, "west", "bowl", "book", "apple")
    pano_de_parede(p, 6, F + 3, 11, "north", c.pano), pano_de_parede(p, 3, F + 3, 11, "north", "white", c.pano if c.pano != "white" else "red", ("rhombus", "border"))
    tapete(p, 5, 7, 9, 9, F + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 10, F + 4, 9, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 5, C + 1, 15).marcar("porta", 4, F + 1, 13, "south")
    return p.fechar()


def chale(c):
    """Chalé que é todo telhado: as duas águas descem até o chão. Em cima, o quarto com a sacada; embaixo, a sala do fogão."""
    e, C = E, CHAO
    p = Peca(13, 20, 17)
    L = C + 4                                                                   # o chão do quarto
    alicerce(p, e, 1, 3, 11, 13)
    p.encher((2, C, 5), (10, C, 12), e.piso).encher((2, C, 3), (10, C, 3), e.ladrilho)
    t = Telhado(e)
    topo = t.duas_aguas(1, 11, 3, 13, C + 1, "EEEEE", "EEEEE", eixo="z")
    t.por(p)
    p.limpar((2, C + 1, 5), (10, C + 11, 11))
    for z in (4, 12):
        empena(p, t, range(2, 11), z, C + 1, c.faixa, (3, 9, 5, 7) if z == 4 else (4, 8), (L,))
        p.encher((3, L, z), (9, L, z), MADEIRO + "[axis=x]")
    for x in range(3, 10):
        for z in range(5, 12):
            if L <= t.altura(x, z):
                p.por(x, L, z, e.piso)
    beira = [(x, z) for x in range(1, 12) for z in (3, 13)]
    t.beirada(p, beira, CLARA)
    renda(p, t, [(x, 3) for x in range(3, 10)], "north"), renda(p, t, [(x, 13) for x in range(2, 11)], "south")
    # frente: porta, duas janelas e a sacada em cima
    porta(p, 6, C + 1, 4, "north", c.porta)
    capacho(p, 6, C + 1, 3, gente=1)
    for x in (4, 8):
        p.encher((x, C + 1, 4), (x, C + 1, 4), c.faixa).encher((x, C + 2, 4), (x, C + 3, 4), e.vidro)
        p.por(x, C + 1, 3, folha(c.folha, "north", False, "top")).por(x, C + 2, 3, c.flores[x % 3])
    p.encher((4, L, 3), (8, L, 3), e.esteio + "[axis=x]").encher((4, L + 1, 3), (8, L + 1, 3), "pale_oak_fence")
    porta(p, 6, L + 1, 4, "north", c.porta)
    p.encher((5, L + 1, 4), (5, L + 3, 4), e.vidro).encher((7, L + 1, 4), (7, L + 3, 4), e.vidro).por(6, L + 3, 4, e.vidro).por(6, L + 4, 4, MADEIRO + "[axis=x]")
    p.por(6, L + 5, 4, c.faixa)
    p.por(5, L - 1, 3, e.luz + "[hanging=true]").por(7, L - 1, 3, e.luz + "[hanging=true]")
    # fundo
    porta(p, 6, C + 1, 12, "south", c.porta)
    janela(p, e, c, 6, L + 2, 12, "south", alt=2, k=2)
    chamine(p, e, 8, 11, C + 1, topo, mistura("stone_bricks*3|cobblestone"))
    # terreno
    frente(p, e, 0, 12, 0, (6,))
    p.encher((6, C, 0), (6, C, 2), e.pedra).encher((6, C, 13), (6, C, 14), e.pedra)
    hortensia(p, 1, 1, 4, 2, C + 1, 11), hortensia(p, 8, 1, 11, 2, C + 1, 12)
    fundos(p, e, 0, 12, 1, 16)
    lenha(p, 1, 14, 3, 14, C + 1, 2, "spruce_log", "z")
    p.por(9, C + 1, 15, "campfire[lit=true,signal_fire=false,facing=north]").por(5, C + 1, 15, "decorated_pot")
    banco(p, 8, C + 1, 15, "east", e.madeira), banco(p, 10, C + 1, 15, "west", e.madeira)
    # dentro
    comer(p, e, 4, C + 1, 7, "potted_red_tulip")
    fogao(p, 9, C + 1, 11), p.por(9, C + 1, 9, "crafting_table").por(9, C + 1, 6, "bookshelf").por(9, C + 2, 6, "potted_fern").por(9, C + 1, 5, "bookshelf")
    bau(p, 3, C + 1, 11, "north")
    for x in (2, 10):
        for z in (6, 8, 10):
            p.por(x, C + 1, z, "barrel[facing=up]" if z != 8 else "decorated_pot")
    prateleira(p, e, 9, C + 3, 11, "north", "bread", "bowl", "honey_bottle")
    tapete(p, 3, 6, 6, 8, C + 1, c.pano, "white" if c.pano != "white" else "red")
    luz(p, 6, L, 8)
    p.encher((4, C + 1, 11), (4, L, 11), "ladder[facing=north]").por(4, L + 1, 11, "air")
    cama(p, 7, L + 1, 9, "south", c.pano)
    p.por(5, L + 1, 5, "potted_fern").por(7, L + 1, 5, "decorated_pot")
    tapete(p, 5, 6, 7, 8, L + 1, c.pano, "white" if c.pano != "white" else "red")
    p.encher((6, topo - 3, 8), (6, topo - 3, 8), e.esteio + "[axis=z]")
    luz(p, 6, topo - 2, 8)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 6, C + 1, 15).marcar("porta", 6, C + 1, 13, "south")
    return p.fechar()


def casa_da_benzedeira(c):
    """Casinha de pedra com musgo no telhado, no meio das ervas; ela atende embaixo do beiral, do lado da porta."""
    e, C = E, CHAO
    p = Peca(13, 18, 16)
    F = C + 1
    ervas = "allium*2|lily_of_the_valley*2|fern*2|cornflower|blue_orchid|azure_bluet"
    pedra = mistura("cobblestone*4|mossy_cobblestone*2|andesite*2|stone")
    alicerce(p, e, 2, 5, 10, 11), alicerce(p, e, 3, 3, 9, 4)
    p.encher((2, F, 5), (10, F, 11), e.base).encher((3, F, 6), (9, F, 10), e.piso).encher((3, F, 3), (9, F, 4), e.piso)
    p.encher((3, F + 1, 6), (9, F + 3, 10), "air").paredes((2, F + 1, 5), (10, F + 3, 11), pedra)
    travessa(p, 2, 5, 10, 11, F + 4)
    t = Telhado(e, Telha("spruce*4|dark_oak*3|mossy_cobblestone*2"))
    t.duas_aguas(1, 11, 4, 12, F + 3, "EeEe", "EeEe")
    a = Telhado(e, t.telha)
    a.agua(range(2, 11), range(2, 4), F + 3, "bt", "south")
    a.por(p), t.por(p)
    for x in (2, 10):
        empena_z(p, t, x, range(5, 12), F + 5, c.faixa, (8,)), p.por(x, F + 6, 8, e.vidro)
    t.beirada(p, [(x, z) for x in (1, 11) for z in range(4, 13)], CLARA)
    renda(p, t, [(1, z) for z in range(4, 13)], "west"), renda(p, t, [(11, z) for z in range(4, 13)], "east")
    for (x, z), (_, y, tipo, _) in t.c.items():                                 # tufos de musgo nas telhas que têm tampo liso
        if tipo == "c" and acaso(x, y, z, 5) < .4:
            p.por(x, y + 1, z, "moss_carpet")
    for x in (3, 9):
        p.encher((x, F + 1, 3), (x, F + 2, 3), "spruce_fence")
    p.encher((7, F, 2), (9, F, 2), DEGRAU).encher((3, F, 2), (6, F, 2), pedra)
    p.por(4, F + 1, 2, "potted_lily_of_the_valley").por(6, F + 1, 2, "potted_fern").por(3, F + 1, 2, "potted_allium")
    porta(p, 8, F + 1, 5, "north", c.porta)
    capacho(p, 8, F + 1, 4, gente=0)
    banca(p, "benzedeira", 5, F + 1, 3)
    janela(p, e, c, 5, F + 2, 5, "north", alt=2, folhas=False, vaso=False)
    janela(p, e, c, 2, F + 2, 8, "west", alt=2), janela(p, e, c, 10, F + 2, 8, "east", alt=2, k=1), janela(p, e, c, 5, F + 2, 11, "south", alt=2, k=2)
    p.por(6, F + 3, 4, "hanging_roots").por(4, F + 3, 4, "hanging_roots")
    chamine(p, e, 9, 10, F + 1, F + 9, pedra)
    # terreno: ervas por todo lado
    for x in range(1, 12):
        if x not in (7, 8, 9):
            p.por(x, C + 1, 0, pedra).por(x, C + 2, 0, "cobblestone_slab[type=bottom]" if x % 3 else "moss_carpet")
    p.por(0, C + 1, 0, pedra).por(12, C + 1, 0, pedra).por(0, C + 2, 0, e.luz).por(12, C + 2, 0, e.luz)
    p.encher((7, C, 0), (9, C, 1), e.pedra)
    canteiro(p, 1, 1, 6, 1, C + 1, ervas, 21, .95), canteiro(p, 10, 1, 11, 3, C + 1, ervas, 22, .95), canteiro(p, 1, 2, 1, 12, C + 1, ervas, 23, .85), canteiro(p, 2, 3, 2, 4, C + 1, ervas, 24, .9)
    canteiro(p, 11, 4, 11, 12, C + 1, ervas, 25, .85), canteiro(p, 1, 13, 7, 14, C + 1, ervas, 26, .85)
    fundos(p, e, 0, 12, 1, 15)
    p.por(9, C + 1, 13, "water_cauldron[level=3]").por(10, C + 1, 13, "barrel[facing=up]").por(10, C + 2, 13, "potted_azalea_bush").por(9, C + 1, 14, "composter[level=4]")
    # dentro
    cama(p, 4, F + 1, 9, "south", "white")
    bau(p, 3, F + 1, 10, "north")
    fogao(p, 8, F + 1, 10), p.por(9, F + 1, 9, "barrel[facing=up]").por(9, F + 2, 9, "candle[candles=3,lit=true]")
    p.por(9, F + 1, 8, "barrel[facing=up]").por(9, F + 2, 8, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]")
    p.por(3, F + 1, 6, "bookshelf").por(3, F + 2, 6, "potted_fern")
    mesa(p, e, 5, F + 1, 7, "potted_lily_of_the_valley")
    viga(p, e, 3, 9, F + 4, 8, 6)
    for x in (4, 5, 8):
        p.por(x, F + 3, 8, "hanging_roots")
    prateleira(p, e, 6, F + 3, 10, "north", "allium", "honey_bottle", "fern"), prateleira(p, e, 4, F + 3, 10, "north", "glass_bottle", "lily_of_the_valley", "bowl")
    tapete(p, 4, 7, 7, 9, F + 1, "cyan", "white")
    p.marcar("ponto", 8, C + 1, 0)
    return p.fechar()


def salao(c):
    """O salão de baile da colônia: empena enorme de madeira à mostra, porta larga sempre aberta, mesas compridas, pista xadrez e o palco da bandinha. Quem cuida dele mora no sótão."""
    e, C = E, CHAO
    p = Peca(17, 25, 18)
    L = C + 6                                                                   # o chão do sótão, só no fundo
    alicerce(p, e, 1, 3, 15, 15)
    pista = lambda x, y, z: "smooth_quartz" if (x // 2 + z // 2) % 2 else "red_terracotta"
    p.encher((1, C, 3), (15, C, 15), e.base).encher((2, C, 4), (14, C, 14), e.piso).encher((5, C, 5), (11, C, 10), pista)
    enxaimel(p, c, 1, 3, 15, 15, C + 1, 4, (4, 6, 10, 12), (6, 9, 12), (0,))
    t = Telhado(e)
    topo = t.duas_aguas(0, 16, 2, 16, C + 4, "EeEeEeEe", "EeEeEeEe", eixo="z")
    t.por(p)
    p.limpar((2, C + 5, 4), (14, topo - 1, 14))
    for z in (3, 15):
        empena(p, t, range(1, 16), z, C + 6, c.faixa, (4, 7, 9, 12), (C + 10, C + 14))
    beira = [(x, z) for x in range(0, 17) for z in (2, 16)]
    t.beirada(p, beira, CLARA)
    renda(p, t, [(x, 2) for x in range(0, 17)], "north"), renda(p, t, [(x, 16) for x in range(0, 17)], "south")
    # a frente: a porta larga com alpendre, janelas altas, a sacada e a janela redonda
    p.encher((8, C + 1, 3), (8, C + 2, 3), "air").encher((7, C + 3, 3), (9, C + 3, 3), e.vidro)
    for x, mao in ((7, "right"), (9, "left")):                                  # as duas folhas abertas: a pista se vê da rua
        for i, half in enumerate(("lower", "upper")):
            p.por(x, C + 1 + i, 3, "%s[facing=south,half=%s,hinge=%s,open=true]" % (c.porta, half, mao))
    janela(p, e, c, 2, C + 2, 3, "north", larg=2, alt=2, folhas=False, k=2)
    porta(p, 13, C + 1, 3, "north", c.porta)
    capacho(p, 13, C + 1, 2, gente=2)
    p.encher((14, C + 2, 3), (14, C + 3, 3), e.vidro).por(13, C + 3, 3, e.vidro)
    p.por(5, C + 2, 3, e.vidro).por(5, C + 3, 3, e.vidro).por(11, C + 2, 3, e.vidro).por(11, C + 3, 3, e.vidro)
    p.encher((5, C + 5, 2), (11, C + 5, 2), e.esteio + "[axis=x]").encher((5, C + 6, 2), (11, C + 6, 2), "pale_oak_fence")
    ripado(p, 5, 11, 2, C + 4)
    for x in (5, 11):
        p.encher((x, C + 1, 2), (x, C + 3, 2), "stripped_pale_oak_log[axis=y]").por(x, C + 4, 2, "stripped_pale_oak_log[axis=y]")
    porta(p, 8, C + 6, 3, "north", c.porta)
    for x in (5, 6, 10, 11):
        p.encher((x, C + 7, 3), (x, C + 8, 3), e.vidro)
    for x in (7, 9):                                                            # bandeirolas da cor de cada família
        p.por(x, C + 9, 2, "%s_wall_banner[facing=north]" % ("red" if x == 7 else "yellow"))
    for x, h in ((8, 12), (8, 13), (8, 11)):
        p.por(x, C + h, 3, e.vidro)
    # lados: janela alta entre os esteios
    for x, lado in ((1, "west"), (15, "east")):
        for z in (4, 7, 10, 13):
            janela(p, e, c, x, C + 2, z, lado, larg=2 if z != 13 else 1, alt=2, folhas=False, k=z)
    # o sótão do fundo, que cobre o palco; dá para vê-lo da pista
    for x in range(1, 16):
        for z in range(11, 15):
            if L - 1 <= t.altura(x, z):
                p.por(x, L - 1, z, e.piso)
    p.encher((2, L - 1, 11), (14, L - 1, 11), e.esteio + "[axis=x]").encher((3, L, 11), (13, L, 11), "pale_oak_fence")
    for x in (5, 11):
        p.encher((x, C + 1, 11), (x, L - 2, 11), "stripped_dark_oak_log[axis=y]")
    cama(p, 5, L, 13, "south", c.pano), cama(p, 7, L, 13, "south", "white")
    bau(p, 6, L, 14, "north")
    p.por(9, L, 14, "bookshelf").por(10, L, 14, "bookshelf").por(9, L + 1, 14, "potted_fern").por(12, L, 13, "decorated_pot")
    pano_de_parede(p, 6, L + 2, 14, "north", c.pano)
    p.encher((13, C + 1, 14), (13, L - 1, 14), "ladder[facing=north]").por(13, L, 14, "air").por(13, L, 13, "air")
    janela(p, e, c, 8, L + 1, 15, "south", alt=2, k=1)
    # o palco: tambor, sanfona (o bloco musical) e a vitrola
    p.encher((4, C + 1, 12), (12, C + 1, 14), "spruce_slab[type=bottom]")
    p.por(6, C + 1, 13, "jukebox").por(8, C + 1, 13, "note_block").por(10, C + 1, 13, "red_wool").por(10, C + 2, 13, "white_carpet").por(4, C + 1, 14, "spruce_planks").por(12, C + 1, 14, "spruce_planks")
    p.por(4, C + 2, 14, "potted_red_tulip").por(12, C + 2, 14, "potted_red_tulip")
    for x in (7, 9):
        p.por(x, L - 2, 12, e.luz + "[hanging=true]")
    # mesas compridas dos dois lados da pista
    for x, dentro, fora in ((3, "west", "east"), (13, "east", "west")):
        for z in (5, 6, 7, 8, 9):
            mesa(p, e, x, C + 1, z)
            assento(p, x + (1 if x == 3 else -1), C + 1, z, dentro, e.madeira)
            assento(p, x + (-1 if x == 3 else 1), C + 1, z, fora, e.madeira)
        p.por(x, C + 2, 5, "cake").por(x, C + 2, 7, "potted_poppy").por(x, C + 2, 8, "decorated_pot").por(x, C + 2, 9, "candle[candles=3,lit=true]")
    pipas(p, 2, C + 1, 13, 2, lado="north"), pipas(p, 2, C + 1, 14, 2, lado="north"), p.por(3, C + 1, 14, "barrel[facing=up]").por(14, C + 1, 11, "decorated_pot")
    # vigas de um lado ao outro, com lustres de roda
    for z in (6, 9):
        p.encher((1, C + 5, z), (15, C + 5, z), e.esteio + "[axis=x]")
        for x in (4, 8, 12):
            p.por(x, C + 4, z, e.luz + "[hanging=true]")
        luz(p, 6, C + 5, z), luz(p, 10, C + 5, z)
    # em volta
    p.encher((5, C, 0), (11, C, 2), e.pedra).encher((12, C, 1), (13, C, 2), e.pedra)
    lampiao(p, e, 4, C + 1, 0), lampiao(p, e, 12, C + 1, 0)
    for x0, x1 in ((0, 3), (14, 16)):
        hortensia(p, x0, 0, x1, 1, C + 1, x0 + 31)
    canteiro(p, 2, 17, 14, 17, C + 1, "fern*2|" + AZUL, 33, .8)
    pipas(p, 1, C + 1, 17, 2, lado="south"), lenha(p, 15, 17, 16, 17, C + 1, 2, "spruce_log", "z")
    p.marcar("ponto", 8, C + 1, 0).marcar("ponto", 7, C + 1, 7).marcar("ponto", 9, C + 1, 9)
    return p.fechar()


def casario(c):
    """Três sobrados colados, de empena alta para a rua, cada um de uma cor; o do meio passa dos vizinhos um andar inteiro."""
    e, C = E, CHAO
    p = Peca(19, 26, 17)
    volta = E.cores.index(c)
    cores = [E.cores[(volta + i) % len(E.cores)] for i in range(3)]
    p.encher((0, C, 0), (18, C, 1), e.pedra)
    alicerce(p, e, 0, 2, 18, 11)
    for i in (0, 2, 1):
        k, x0, andares = cores[i], 6 * i, 3 if i == 1 else 2
        x1, T = x0 + 6, C + 4 * andares
        p.encher((x0 + 1, C, 3), (x1 - 1, C, 10), e.piso)
        enxaimel(p, k, x0, 2, x1, 11, C + 1, 3, (x0 + 2, x0 + 4))
        for a in range(1, andares):                                             # cada andar avança um palmo sobre a calçada
            y = C + 4 * a
            p.encher((x0, y, 1), (x1, y, 11), e.piso)
            travessa(p, x0, 1, x1, 11, y)
            enxaimel(p, k, x0, 1, x1, 11, y + 1, 3, (x0 + 2, x0 + 4) if a % 2 else (x0 + 1, x0 + 5), (4, 8))
        t = Telhado(e)
        topo = t.duas_aguas(x0, x1, 0, 12, T + 1, "EeE", "EeE", eixo="z")
        if i != 1:                                                              # do lado do sobrado do meio, a parede dele já fecha
            t.c = {q: v for q, v in t.c.items() if q[0] != (6 if i == 0 else 12)}
        t.por(p)
        for z in (1, 11):
            empena(p, t, [x for x in range(x0, x1 + 1) if (x, z) in t.c], z, T + 1, k.faixa, (x0 + 2, x0 + 4), (T + 4,))
        t.beirada(p, [q for q in t.c if q[1] in (0, 12)], CLARA)
        for z, lado in ((0, "north"), (12, "south")):
            renda(p, t, [q for q in t.c if q[1] == z], lado)
        # portas e janelas
        porta(p, x0 + 3, C + 1, 2, "north", k.porta)
        capacho(p, x0 + 3, C + 1, 1, gente=1, porta=i)
        for x in (x0 + 1, x0 + 5):
            p.por(x, C + 2, 2, e.vidro).por(x, C + 3, 2, e.vidro)
        for a in range(1, andares):
            y = C + 4 * a
            if a % 2:
                for j, x in enumerate((x0 + 1, x0 + 3, x0 + 5)):
                    janela(p, e, k, x, y + 2, 1, "north", alt=2, folhas=False, k=i + j)
            else:
                janela(p, e, k, x0 + 2, y + 2, 1, "north", larg=3, alt=2, folhas=False, k=i)
            janela(p, e, k, x0 + 3, y + 2, 11, "south", alt=2, k=i + a)
        janela(p, e, k, x0 + 3, T + 2, 1, "north", alt=2, folhas=False, k=i + 1)
        janela(p, e, k, x0 + 3, C + 2, 11, "south", alt=2, folhas=False, vaso=False)
        chamine(p, e, x0 + (5 if i else 1), 9, C + 1, topo, "bricks" if i == 1 else mistura("stone_bricks*3|cobblestone"))
        # dentro: a cozinha embaixo, a escada de mão no canto e o quarto em cima
        s, b = (x0 + 5, x0 + 1) if i == 0 else (x0 + 1, x0 + 5)                 # o lado da escada e o da chaminé
        p.por(b, C + 1, 8, "smoker[facing=%s,lit=true]" % ("east" if b < s else "west")).por(b, C + 1, 7, "barrel[facing=up]").por(b, C + 2, 7, "candle[candles=2,lit=true]")
        mesa(p, e, x0 + 3, C + 1, 6, k.flores[0]), assento(p, x0 + 3, C + 1, 7, "north", e.madeira), assento(p, x0 + 3, C + 1, 5, "south", e.madeira)
        p.por(b, C + 1, 3, "bookshelf").por(b, C + 2, 3, "potted_fern").por(s, C + 1, 3, "decorated_pot").por(s, C + 1, 8, "crafting_table")
        tapete(p, x0 + 2, 5, x0 + 4, 7, C + 1, k.pano, "white" if k.pano != "white" else "red")
        p.encher((s, C + 1, 10), (s, T - 4, 10), "ladder[facing=north]")
        luz(p, x0 + 3, C + 4, 6)
        for a in range(1, andares):
            y = C + 4 * a
            p.por(s, y, 10, "ladder[facing=north]").por(s, y + 1, 10, "ladder[facing=north]" if a < andares - 1 else "air")
            cama(p, x0 + 3, y + 1, 8, "south", k.pano if a == 1 else "white")
            p.por(b, y + 1, 3, "bookshelf").por(b, y + 2, 3, "potted_fern").por(b, y + 1, 5, "decorated_pot" if a == 2 else "barrel[facing=up]")
            tapete(p, x0 + 2, 4, x0 + 4, 6, y + 1, k.pano, "white" if k.pano != "white" else "red")
            luz(p, x0 + 3, y + 4, 6)
            p.encher((x0 + 1, y + 4, 2), (x1 - 1, y + 4, 10), e.piso) if a == andares - 1 else None
            luz(p, x0 + 3, y + 4, 6)
        bau(p, x0 + 2, C + 5, 10, "north") if i == 0 else None
    # a calçada e os quintais
    for x in (6, 12):
        p.por(x, C + 1, 0, "barrel[facing=up]").por(x, C + 2, 0, "potted_red_tulip" if x == 6 else "potted_allium")
    for x in (0, 18):
        lampiao(p, e, x, C + 1, 0)
    fundos(p, e, 0, 18, 12, 16)
    for x in (6, 12):
        for z in range(12, 16):
            p.por(x, C + 1, z, e.cerca)
    roca(p, 1, 14, 4, 15, C, ("carrots[age=7]", "beetroots[age=3]", None, "potatoes[age=7]"), agua=3)
    lenha(p, 8, 12, 10, 12, C + 1, 2, "spruce_log", "z"), pipas(p, 13, C + 1, 12, 1, 2, lado="south")
    platano(p, 15, C + 1, 15, 3, 1.9), hortensia(p, 7, 14, 11, 15, C + 1, 41)
    p.marcar("ponto", 9, C + 1, 0).marcar("ponto", 3, C + 1, 0).marcar("ponto", 15, C + 1, 0)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o moinho de vento
def velas(p, x, y, z, longe=8.4):
    """As quatro pás, paradas em xis: a trave vermelha e, de um lado dela, a grade clara onde o pano se estica. (x, y) é o eixo."""
    for a in range(-8, 9):
        for b in range(-8, 9):
            for g in range(4):
                s, k = math.sin(math.tau * (g / 4 + .125)), math.cos(math.tau * (g / 4 + .125))
                u, v = a * k + b * s, b * k - a * s
                if 0 < u < longe and -.1 < v < .72:
                    p.por(x + a, y + b, z, "stripped_mangrove_wood[axis=y]")
                elif 2.6 < u < longe - .3 and .72 <= v < 2.9 and p.ver(x + a, y + b, z) is None:
                    p.por(x + a, y + b, z, "pale_oak_trapdoor[facing=south,open=true,half=top]")
    p.por(x, y, z, "dark_oak_planks").por(x, y, z - 1, "dark_oak_button[face=wall,facing=north]")


def moinho(c):
    """O marco da colônia: moinho de vento de pé de tijolo e corpo de tábua escura, com uma varanda branca em volta e quatro pás enormes. Ele mói a erva-mate, que seca no forno do lado."""
    e, C = E, CHAO
    p = Peca(21, 29, 19)
    cx, cz, G, H = 10, 10, C + 5, C + 14                                        # G: a varanda; H: o eixo das pás
    corpo = "dark_oak_planks"
    for x, z in disco(4.6):
        p.encher((cx + x, 0, cz + z), (cx + x, C, cz + z), e.base)
        fora = (x, z) in aro(4.6)
        for y in range(C + 1, G):
            p.por(cx + x, y, cz + z, "bricks" if fora else "air")
        p.por(cx + x, C, cz + z, e.ladrilho)
    for x, z in disco(6.5):
        p.por(cx + x, G, cz + z, "spruce_planks")
    for x, z in aro(6.5):
        p.por(cx + x, G + 1, cz + z, "pale_oak_fence")
        p.por(cx + x, G, cz + z, "pale_oak_planks")
    for a, b in ((5, 0), (-5, 0), (0, 5), (3, 4), (-3, 4), (4, -3), (-4, -3), (4, 3), (-4, 3), (3, -4), (-3, -4)):    # mãos-francesas
        lado = ("west" if a > 0 else "east") if abs(a) >= abs(b) else ("north" if b > 0 else "south")
        if p.ver(cx + a, G - 1, cz + b) is None:
            p.por(cx + a, G - 1, cz + b, "pale_oak_stairs[facing=%s,half=top]" % lado)
    for r, y0, y1 in ((3.7, G + 1, C + 10), (3.2, C + 11, C + 15)):
        casca = aro(r)
        for x, z in disco(r):
            for y in range(y0, y1 + 1):
                p.por(cx + x, y, cz + z, corpo if (x, z) in casca else "air")
    for x, z in disco(3.2):                                                     # o andar das engrenagens
        if p.ver(cx + x, C + 11, cz + z)[0] == "minecraft:air":
            p.por(cx + x, C + 11, cz + z, "spruce_planks")
    for x, z in aro(3.7) - disco(3.2):                                          # onde o corpo afina, um friso claro
        p.por(cx + x, C + 11, cz + z, "pale_oak_slab[type=bottom]")
    t, topo = chapeu(p, e, cx, cz, C + 16, ((4.4, "b"), (3.6, "t"), (2.9, "E"), (2, "E"), (1.1, "e")))
    for x, z in aro(4.4):
        if p.ver(cx + x, C + 15, cz + z) is None:
            p.por(cx + x, C + 15, cz + z, "pale_oak_trapdoor[facing=%s,open=true,half=top]" % (("west" if x > 0 else "east") if abs(x) >= abs(z) else ("north" if z > 0 else "south")))
    p.por(cx, topo + 1, cz, "dark_oak_planks").por(cx, topo + 2, cz, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado"))
    p.por(cx, topo + 3, cz, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")
    # o eixo e as pás
    p.encher((cx, H, 5), (cx, H, cz), "stripped_dark_oak_log[axis=z]")
    velas(p, cx, H, 5)
    p.encher((cx, C + 12, cz), (cx, H + 1, cz), "stripped_dark_oak_log[axis=y]")
    for a, b in PASSO.values():
        p.por(cx + a, H - 1, cz + b, "spruce_trapdoor[facing=north,open=false,half=top]")
    # portas e janelas
    porta(p, cx, C + 1, 6, "north", c.porta)
    p.encher((cx - 1, C + 3, 6), (cx + 1, C + 3, 6), "stone_bricks")
    porta(p, cx, G + 1, 7, "north", c.porta)
    for a, lado in ((-4, "west"), (4, "east")):
        p.por(cx + a, C + 2, cz, e.vidro).por(cx + a, C + 3, cz, e.vidro)
        x = cx + (a // 4) * 3
        janela(p, e, c, x, G + 2, cz, lado, alt=2, k=a)
        p.por(x, C + 13, cz, e.vidro)
    janela(p, e, c, cx, G + 2, cz + 3, "south", alt=2, k=2)
    # dentro: a mó, os sacos de erva e a escada de mão até lá em cima
    p.por(cx, C + 1, cz, "smooth_stone").por(cx, C + 2, cz, "smooth_stone_slab[type=bottom]").encher((cx, C + 3, cz), (cx, G - 1, cz), "stripped_dark_oak_log[axis=y]")
    for a, b in PASSO.values():
        p.por(cx + a, C + 1, cz + b, "stone_brick_stairs[facing=%s]" % {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[a, b])
    p.por(cx - 3, C + 1, cz + 1, "moss_block").por(cx - 3, C + 1, cz + 2, "moss_block").por(cx - 3, C + 2, cz + 2, "moss_block").por(cx - 2, C + 1, cz + 3, "barrel[facing=up]")
    p.por(cx + 3, C + 1, cz + 1, "composter[level=8]").por(cx + 3, C + 1, cz + 2, "barrel[facing=up]").por(cx + 3, C + 2, cz + 2, e.luz).por(cx + 2, C + 1, cz + 3, "barrel[facing=north]")
    p.encher((cx + 1, C + 1, cz + 3), (cx + 1, G, cz + 3), "ladder[facing=north]").encher((cx + 1, G + 1, cz + 2), (cx + 1, C + 11, cz + 2), "ladder[facing=north]")
    for y in range(G + 1, C + 11):                                              # a parede onde a escada se apoia
        p.por(cx + 1, y, cz + 3, corpo)
    p.por(cx - 2, G + 1, cz + 1, "crafting_table").por(cx - 2, G + 1, cz, "barrel[facing=up]").por(cx - 2, G + 2, cz, "potted_fern").por(cx + 2, G + 1, cz, "moss_block")
    p.por(cx + 2, C + 12, cz, e.luz).por(cx, G + 4, cz, "spruce_planks").por(cx, G + 3, cz, e.luz + "[hanging=true]")
    # o largo do moinho
    p.encher((9, C, 0), (11, C, 5), e.pedra)
    for x, z in ((7, 2), (13, 2)):
        lampiao(p, e, x, C + 1, z)
    for x, lado in ((8, "east"), (12, "west")):
        banco(p, x, C + 1, 3, lado, e.madeira), banco(p, x, C + 1, 4, lado, e.madeira)
    hortensia(p, 1, 0, 6, 1, C + 1, 51), hortensia(p, 14, 0, 19, 1, C + 1, 52)
    # o barbaquá: o forno redondo onde a erva seca, com o fogo do lado de fora
    bx, bz = 17, 15
    barro = mistura("cobblestone*3|mossy_cobblestone|andesite")
    for x, z in disco(2.4):
        p.por(bx + x, C, bz + z, barro)
        if (x, z) in aro(2.4):
            p.encher((bx + x, C + 1, bz + z), (bx + x, C + 2, bz + z), barro)
        else:
            p.por(bx + x, C + 1, bz + z, "moss_block").por(bx + x, C + 2, bz + z, "air")
    chapeu(p, e, bx, bz, C + 3, ((3.1, "b"), (2.4, "t"), (1.5, "e")), Telha("spruce*3|dark_oak"))
    p.por(bx - 2, C + 1, bz, "smoker[facing=west,lit=true]").por(bx - 3, C + 1, bz + 1, "barrel[facing=up]")
    lenha(p, 13, 17, 15, 17, C + 1, 2, "spruce_log", "z")
    # os pés de erva-mate, em fila
    for x in (1, 3, 5):
        for z in (12, 14, 16):
            p.por(x, C, z, "podzol").por(x, C + 1, z, "azalea_leaves[persistent=true]")
            if acaso(x, 0, z, 6) < .6:
                p.por(x, C + 2, z, "azalea_leaves[persistent=true]")
    p.por(2, C + 1, 17, "composter[level=6]").por(4, C + 1, 17, "barrel[facing=up]")
    araucaria(p, 19, C + 1, 9, 8, 2), araucaria(p, 1, C + 1, 9, 9, 5)
    for x in range(21):
        if p.ver(x, C + 1, 18) is None:
            p.por(x, C + 1, 18, e.cerca)
    ladrilho(p, 10, C, 1, 1)
    p.marcar("ponto", 10, C + 1, 4).marcar("ponto", 13, C + 1, 15).marcar("ponto", 6, C + 1, 15)
    return p.fechar()


# ------------------------------------------------------------------ o terreiro dos galetos, as áreas verdes e a pracinha
def terreiro_dos_galetos(c):
    """Um galinheiro de toras com o poleiro à vista, os ninhos em fila e a rampa, tudo embaixo de um telhadinho em pé como os das casas."""
    e, C = E, CHAO
    p = Peca(15, 16, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1)
    for x in (6, 8):
        p.por(x, C + 1, 0, "cobblestone").por(x, C + 2, 0, e.luz)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
        p.por(x, C + 1, z, "cobblestone").por(x, C + 2, z, "cobblestone_slab[type=bottom]")
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    p.encher((7, C, 0), (7, C, 6), e.rua)
    # a casa: três paredes de tora, a frente aberta
    p.encher((3, C, 7), (11, C, 12), mistura("coarse_dirt*3|podzol|packed_mud*2"))
    for h in range(1, 5):
        p.encher((3, C + h, 12), (11, C + h, 12), "spruce_log[axis=x]")
        for x in (3, 11):
            p.encher((x, C + h, 9), (x, C + h, 12), "spruce_log[axis=z]")
    for x in (3, 11):
        p.encher((x, C + 1, 8), (x, C + 4, 8), e.esteio + "[axis=y]").por(x, C + 1, 9, "spruce_log[axis=z]")
    p.encher((3, C + 5, 8), (11, C + 5, 8), e.esteio + "[axis=x]").encher((3, C + 5, 12), (11, C + 5, 12), e.esteio + "[axis=x]")
    t = Telhado(e)
    t.duas_aguas(2, 12, 7, 13, C + 4, "EeE", "EeE")
    t.por(p)
    for x in (3, 11):
        empena_z(p, t, x, range(8, 13), C + 5, c.faixa, (10,))
    t.beirada(p, [(x, z) for x in (2, 12) for z in range(7, 14)], CLARA)
    renda(p, t, [(2, z) for z in range(7, 14)], "west"), renda(p, t, [(12, z) for z in range(7, 14)], "east")
    ripado(p, 3, 11, 7, C + 3)
    poleiro(p, e, 7, C + 1, 10, "north", 2)
    for x in (4, 5, 9, 10):                                                     # os ninhos: caixotes com palha
        p.por(x, C + 1, 11, "barrel[facing=north]").por(x, C + 2, 11, "hay_block[axis=x]" if x % 2 else "composter[level=6]")
    p.por(4, C + 3, 11, "spruce_slab[type=bottom]").por(10, C + 3, 11, "spruce_slab[type=bottom]").por(4, C + 1, 10, "spruce_stairs[facing=south]").por(10, C + 1, 10, "spruce_stairs[facing=south]")
    p.por(7, C + 4, 9, e.luz + "[hanging=true]").por(7, C + 5, 9, e.esteio + "[axis=x]").por(6, C + 5, 9, e.esteio + "[axis=x]").por(8, C + 5, 9, e.esteio + "[axis=x]")
    # o quintal deles: água, milho, abóbora e uma araucária
    p.por(11, C + 1, 4, "water_cauldron[level=3]").por(12, C + 1, 4, "hay_block[axis=x]").por(12, C + 1, 5, "hay_block[axis=z]").por(12, C + 2, 5, "hay_block[axis=x]").por(11, C + 1, 5, "pumpkin")
    for x, z in ((2, 3), (4, 5)):                                               # duas moitas redondas onde eles se escondem
        p.por(x, C, z, "rooted_dirt").por(x, C + 1, z, "flowering_azalea" if x == 2 else "azalea")
    p.por(2, C + 1, 5, "sweet_berry_bush[age=1]").por(4, C + 1, 3, "large_fern[half=lower]").por(4, C + 2, 3, "large_fern[half=upper]")
    banco(p, 9, C + 1, 3, "south", e.madeira), banco(p, 10, C + 1, 3, "south", e.madeira)
    hortensia(p, 9, 1, 13, 2, C + 1, 61, .75), hortensia(p, 1, 1, 5, 1, C + 1, 62, .75)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, C + 1, 6)
    return p.fechar()


def _corredores():
    """As passagens do labirinto: quartos de um bloco nas casas ímpares de 1 a 13, abertos uns nos outros, e a sala do meio, que só tem porta nos fundos."""
    livre, sala = set(), {(x, z) for x in range(5, 10) for z in range(5, 10)}
    quartos = {(x, z) for x in range(1, 14, 2) for z in range(1, 14, 2)} - sala
    pilha, vistos = [(7, 1)], {(7, 1)}
    while pilha:
        x, z = pilha[-1]
        portas = [(x + 2 * a, z + 2 * b) for a, b in PASSO.values() if (x + 2 * a, z + 2 * b) in quartos - vistos]
        if not portas:
            pilha.pop()
            continue
        q = min(portas, key=lambda q: acaso(q[0], x + 20 * z, q[1], 19))
        livre |= {q, ((x + q[0]) // 2, (z + q[1]) // 2)}
        vistos.add(q), pilha.append(q)
    atalhos = {(2, 7), (12, 7), (7, 12)}                                        # três voltas a mais, para ninguém ter de refazer o caminho inteiro
    return livre | {(7, 0), (7, 1), (7, 10)} | sala | atalhos


def labirinto(c):
    """O labirinto verde: sebes de dois blocos, um caminho só até o meio e, lá, um galo podado na planta com bancos em volta."""
    e, C = E, CHAO
    p = Peca(15, 13, 15)
    livre = _corredores()
    sebe = "spruce_leaves[persistent=true]*7|azalea_leaves[persistent=true]*3"
    for x in range(15):
        for z in range(15):
            if (x, z) in livre:
                p.por(x, C, z, mistura("gravel*4|dirt_path*3|coarse_dirt", 3))
            else:
                p.por(x, C, z, e.canteiro)
                for h in (1, 2):
                    p.por(x, C + h, z, sortear(sebe, acaso(x, h, z, 12)))
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14), (6, 0), (8, 0), (4, 4), (10, 4), (4, 10), (10, 10)):    # bolas podadas nos cantos
        p.por(x, C + 3, z, "flowering_azalea_leaves[persistent=true]")
    for x, z in ((4, 0), (10, 0), (0, 7), (14, 7), (4, 14), (10, 14)):          # um esteio no meio da sebe segura cada lampião
        p.encher((x, C + 1, z), (x, C + 2, z), e.esteio + "[axis=y]").por(x, C + 3, z, e.luz)
    # o galo do meio, de perfil para quem entra
    verde, crista = "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"
    p.encher((6, C, 6), (8, C, 8), "stone_bricks").por(7, C + 1, 7, "mossy_cobblestone").por(8, C + 1, 7, "mossy_cobblestone").por(7, C + 2, 7, "spruce_fence").por(8, C + 2, 7, "spruce_fence")
    silhueta = ("......r.",                                                   # de cima para baixo; o bico aponta para o leste
                "t.....gb",
                "tt...gg.",
                "ttt.ggg.",
                ".tggggg.",
                "..gggg..",
                "...gg...")
    for h, linha in enumerate(reversed(silhueta)):
        for i, q in enumerate(linha):
            if q != ".":
                p.por(4 + i, C + 3 + h, 7, dict(g=verde, t=crista, r="red_wool", b="waxed_cut_copper_slab[type=top]")[q])
    for x, h in ((7, 4), (8, 4), (6, 5), (7, 5), (8, 5), (9, 5), (8, 6), (9, 6)):    # o peito e as asas, para ele não ser uma folha de papel
        for z in (6, 8):
            p.por(x, C + h, z, verde)
    for x, z, lado in ((6, 5, "south"), (8, 5, "south"), (5, 6, "east"), (9, 8, "west"), (5, 8, "east"), (9, 6, "west")):
        banco(p, x, C + 1, z, lado, e.madeira)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 9).marcar("ponto", 7, C + 1, 3 if (7, 3) in livre else 1)
    return p.fechar()


def parreiral(c):
    """Duas latadas de uva com um caminho no meio e, no fundo, a tina de pisar a uva e as pipas."""
    e, C = E, CHAO
    p = Peca(15, 13, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    p.encher((6, C, 0), (8, C, 10), e.pedra).encher((2, C, 11), (12, C, 13), e.pedra)
    for x0, x1 in ((1, 5), (9, 13)):
        for z in (2, 6, 10):
            for x in (x0, x1):
                p.por(x, C + 1, z, "cobblestone_wall").encher((x, C + 2, z), (x, C + 3, z), "spruce_fence")
        for z in (2, 6, 10):
            p.encher((x0, C + 4, z), (x1, C + 4, z), "spruce_log[axis=x]")
        parreira(p, x0, 1, x1, 10, C + 5, x0 + 3, .5)
        for x in range(x0, x1 + 1):
            for z in range(1, 11):
                if p.ver(x, C + 1, z) is None:
                    p.por(x, C, z, "podzol" if acaso(x, 0, z, 71) < .5 else "coarse_dirt" if acaso(x, 1, z, 71) < .5 else "grass_block")
                    if x == (x0 + x1) // 2:
                        p.por(x, C + 1, z, "azalea_leaves[persistent=true]" if z % 4 else "composter[level=7]")
    # a tina: aduelas de abeto em volta, uva amassada dentro
    for x in range(5, 10):
        for z in range(11, 14):
            beira = x in (5, 9) or z in (11, 13)
            p.por(x, C + 1, z, "stripped_spruce_log[axis=y]" if beira else "purple_terracotta")
            if beira and (x, z) != (7, 11):
                p.por(x, C + 2, z, "spruce_slab[type=bottom]")
    p.por(7, C + 1, 11, "spruce_stairs[facing=south]").por(7, C + 2, 12, "purple_carpet").por(6, C + 2, 12, "magenta_carpet").por(8, C + 2, 12, "purple_carpet")
    pipas(p, 2, C + 1, 13, 2, 1, 2), pipas(p, 10, C + 1, 13, 1, 2, 2), p.por(3, C + 2, 13, "candle[candles=3,lit=true]").por(10, C + 2, 13, "decorated_pot")
    p.por(12, C + 1, 12, "composter[level=8]").por(2, C + 1, 12, "composter[level=8]")
    lampiao(p, e, 4, C + 1, 12), lampiao(p, e, 10, C + 1, 11)
    for z in (4, 8):
        banco(p, 6, C + 1, z, "east", e.madeira)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, C + 1, 9)
    return p.fechar()


def pracinha(c):
    """A praça da araucária: a árvore mais velha da colônia, com a roda de chimarrão embaixo e o pinhão assando no fogo de chão."""
    e, C = E, CHAO
    p = Peca(17, 28, 17)
    cx, cz = 8, 9
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - cx, z - cz)
            if 7 <= x <= 9 and z < 4 or 5.6 < d < 7.6:
                p.por(x, C, z, PEDRA(x, 0, z))
            elif d <= 5.6:
                p.por(x, C, z, mistura("podzol*4|coarse_dirt*2|grass_block")(x, 0, z))
    araucaria(p, cx, C + 1, cz, 16, 2, ((-4, 6, 6.8, 0, 2), (-1, 6, 5.2, .5, 2), (1, 4, 2.8, .5, 1.2)), True)
    for a, b in PASSO.values():                                                 # as raízes
        if b != -1:
            p.por(cx + 2 * a, C + 1, cz + 2 * b, "spruce_wood[axis=y]")
    # a roda de chimarrão: fogo de chão com a chaleira e tocos em volta
    p.por(cx, C, 5, "coarse_dirt").por(cx, C + 1, 5, "campfire[lit=true,signal_fire=false,facing=north]")
    for x, z, lado in ((6, 4, "east"), (6, 5, "east"), (6, 6, "east"), (10, 4, "west"), (10, 5, "west"), (10, 6, "west")):
        banco(p, x, C + 1, z, lado, e.madeira)
    p.por(5, C + 1, 6, "barrel[facing=up]").por(5, C + 2, 6, "decorated_pot").por(11, C + 1, 6, "composter[level=8]")
    for x, z, lado in ((1, 8, "east"), (1, 9, "east"), (1, 10, "east"), (15, 8, "west"), (15, 9, "west"), (15, 10, "west"), (7, 16, "north"), (8, 16, "north"), (9, 16, "north")):
        banco(p, x, C + 1, z, lado, e.madeira)
    for x, z in ((6, 0), (10, 0), (0, 5), (16, 5), (0, 13), (16, 13)):
        lampiao(p, e, x, C + 1, z)
    for x0, z0, x1, z1 in ((0, 0, 4, 1), (12, 0, 16, 1), (0, 15, 3, 16), (13, 15, 16, 16)):
        hortensia(p, x0, z0, x1, z1, C + 1, x0 + z0 + 70)
    for x in range(17):                                                         # grimpa e samambaia embaixo da árvore
        for z in range(17):
            if 2 < math.hypot(x - cx, z - cz) < 5.4 and z > 6 and p.ver(x, C + 1, z) is None and acaso(x, 0, z, 73) < .4:
                p.por(x, C + 1, z, ("fern", "leaf_litter[facing=north,segment_amount=3]", "leaf_litter[facing=east,segment_amount=4]", "fern", "short_grass")[int(acaso(x, 1, z, 73) * 5)])
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 3).marcar("ponto", 2, C + 1, 7).marcar("ponto", 14, C + 1, 11)
    return p.fechar()


# ------------------------------------------------------------------ a rua e a entrada
def _passeio(x, z):
    """O calçamento da cidade: paralelepípedo, com a beira clara e, no meio, a mesma toalha xadrez da praça."""
    if x in (2, 6):
        return "stone_bricks"
    if x == 4:
        return ("smooth_quartz", "red_terracotta")[z // 2 % 2]
    return PEDRA(x, 0, z)


def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A estrada da colônia: terra e cascalho entre a taipa, o muro baixo de pedra solta, e uma fila de flor azul atrás dela."""
    meio = comprido // 2
    for z in range(comprido):
        for x in range(2, 7):
            if calcada:
                p.por(x, 0, z, _passeio(x, z))
            elif x not in (2, 6) or acaso(x, 0, z, semente) > .2:
                p.por(x, 0, z, e.rua(x, semente, z))
    for x, fora, tem in ((1, 0, oeste), (7, 8, leste)):
        for z in range(comprido):
            passa = tem and meio - 8 <= z <= meio + 8
            k = (z + (4 if x == 7 else 0)) % 9
            if passa:
                p.por(fora, 0, z, e.pedra)
                if acaso(x, 0, z, semente + 5) < .75:
                    p.por(x, 0, z, e.pedra)
            elif 0 < z < comprido - 1:
                if k == 4:
                    p.por(x, 0, z, "cobblestone").por(x, 1, z, e.pe).encher((x, 2, z), (x, 3, z), e.cerca).por(x, 4, z, e.luz)
                elif k in (2, 3, 5, 6, 7) and acaso(x, 1, z, semente) < .85:
                    p.por(x, 0, z, "cobblestone").por(x, 1, z, "mossy_cobblestone_wall" if acaso(x, 2, z, semente) < .3 else "cobblestone_wall")
                if acaso(fora, 1, z, semente + 2) < .8:
                    p.por(fora, 0, z, e.canteiro).por(fora, 1, z, sortear(AZUL + "|fern*2|short_grass", acaso(fora, 2, z, semente)))
            if passa and k == 4:
                p.por(x, 0, z, "cobblestone").por(x, 1, z, e.pe).encher((x, 2, z), (x, 3, z), e.cerca).por(x, 4, z, e.luz)


def torre(p, e, x, z, alto):
    """Torre da entrada: três por três, pé de pedra, madeira à mostra em cima e telhado de ponta. (x, z) é o meio."""
    C, c = CHAO, e.cores[0]
    p.encher((x - 1, 0, z - 1), (x + 1, C + 2, z + 1), e.base)
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            canto = a and b
            for h in range(3, alto + 1):
                p.por(x + a, C + h, z + b, MADEIRO + "[axis=y]" if canto else MADEIRO + "[axis=%s]" % ("x" if b else "z") if h in (3, alto) else c.faixa)
    for b, lado in ((-1, "north"), (1, "south")):
        p.por(x, C + 5, z + b, e.vidro).por(x, C + 6, z + b, e.vidro)
        p.por(x, C + 4, z + 2 * b, folha(c.folha, lado, False, "top")).por(x, C + 5, z + 2 * b, c.flores[0])
    t = Telhado(e)
    t.quatro_aguas(x - 2, x + 2, z - 2, z + 2, C + alto, "eE")
    for d in t.c:
        if d == (x, z):
            t.c[d] = (99, C + alto + 3, "c", None)
    t.por(p)
    p.encher((x - 1, C + alto + 1, z - 1), (x + 1, C + alto + 1, z + 1), t.telha.cheio()).por(x, C + alto + 4, z, "spruce_fence").por(x, C + alto + 5, z, "spruce_fence")
    for a in (-2, -1, 0, 1, 2):
        for b in (-2, 2):
            for i, j, lado in ((a, b, "north" if b < 0 else "south"), (b, a, "west" if b < 0 else "east")):
                if p.dentro(x + i, C + alto - 1, z + j) and p.ver(x + i, C + alto - 1, z + j) is None:
                    p.por(x + i, C + alto - 1, z + j, "pale_oak_trapdoor[facing=%s,open=true,half=top]" % OPOSTO[lado])


def porteira(e, calcada=False):
    """O pórtico: duas torres de madeira à mostra e, de uma à outra, uma passarela com telhado, flor na janela e a placa pendurada."""
    C, T = CHAO, 7
    p = Peca(17, 20, 15)
    for z in range(15):
        for x in range(6, 11):
            if calcada:
                p.por(x, C, z, _passeio(x - 4, z))
            elif x not in (6, 10) or acaso(x, 0, z, 4) > .2 and z > 1:
                p.por(x, C, z, e.rua(x, 0, z))
    c = e.cores[0]
    # a passarela
    p.encher((5, C + 6, T - 1), (11, C + 6, T + 1), "spruce_planks")
    for z in (T - 1, T + 1):
        p.encher((5, C + 6, z), (11, C + 6, z), MADEIRO + "[axis=x]").encher((5, C + 7, z), (11, C + 7, z), c.faixa).encher((5, C + 8, z), (11, C + 8, z), e.vidro)
        for x in (5, 7, 9, 11):
            p.encher((x, C + 7, z), (x, C + 8, z), MADEIRO + "[axis=y]")
    for x in (6, 8, 10):
        for z, lado in ((T - 2, "north"), (T + 2, "south")):
            p.por(x, C + 7, z, folha(c.folha, lado, False, "top")).por(x, C + 8, z, c.flores[x % 3])
    t = Telhado(e)
    t.duas_aguas(4, 12, T - 2, T + 2, C + 9, "eE", "eE")
    t.por(p)
    p.encher((5, C + 9, T), (11, C + 9, T), "spruce_planks").encher((5, C + 9, T - 1), (11, C + 9, T - 1), MADEIRO + "[axis=x]").encher((5, C + 9, T + 1), (11, C + 9, T + 1), MADEIRO + "[axis=x]")
    torre(p, e, 3, T, 9), torre(p, e, 13, T, 9)
    p.encher((8, C + 5, T), (8, C + 5, T), "air")
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T, e.luz + "[hanging=true]")
    for x in (3, 13):
        for z, lado in ((T - 2, "north"), (T + 2, "south")):
            p.por(x, C + 2, z, "wall_torch[facing=%s]" % lado)
    # a taipa para os lados, os pinheiros e as flores
    for x in (0, 16):
        p.por(x, C, T, e.base).por(x, C + 1, T, "cobblestone").por(x, C + 2, T, e.luz)
    p.por(1, C + 1, T, "cobblestone_wall").por(15, C + 1, T, "cobblestone_wall")
    for x in (2, 14):                                                           # um pinheirinho novo de cada lado, baixo, para não tapar o telhado
        for z in (2, 12):
            p.por(x, C, z, "podzol").por(x, C + 1, z, "spruce_log[axis=y]").por(x, C + 2, z, "spruce_log[axis=y]")
            for a, b in PASSO.values():
                p.por(x + a, C + 2, z + b, "spruce_leaves[persistent=true]")
            p.por(x, C + 3, z, "spruce_leaves[persistent=true]").por(x, C + 4, z, "spruce_leaves[persistent=true]")
    p.por(5, C + 1, T - 2, "barrel[facing=up]").por(5, C + 2, T - 2, "potted_red_tulip").por(11, C + 1, T - 2, "barrel[facing=up]").por(11, C + 2, T - 2, "potted_red_tulip")
    for x0, z0, x1, z1 in ((4, 1, 5, 4), (11, 1, 12, 4), (4, 10, 5, 13), (11, 10, 12, 13), (0, 4, 1, 5), (15, 4, 16, 5)):
        plantar(p, e, x0, z0, x1, z1, C + 1, AZUL + "|lilac|short_grass", x0 + z0, .8)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


def carroca(p, e, x, y, z):
    """A carroça da colônia, carregada de pipa e abóbora. (x, z) é o meio de uma caixa de três por três."""
    p.encher((x - 1, y, z), (x + 1, y, z), "spruce_slab[type=top]")
    p.por(x - 1, y + 1, z, "barrel[facing=north]").por(x, y + 1, z, "barrel[facing=north]").por(x + 1, y + 1, z, "pumpkin").por(x, y + 2, z, "barrel[facing=up]")
    for d, lado in ((-1, "north"), (1, "south")):
        p.por(x - 1, y, z + d, "dark_oak_trapdoor[facing=%s,open=true]" % lado).por(x + 1, y, z + d, "dark_oak_trapdoor[facing=%s,open=true]" % lado)
    p.por(x + 2, y, z, e.cerca).por(x + 3, y, z, e.cerca)


def cuia(p, e, x, y, z):
    """A cuia gigante da praça: barriga redonda, cintura fina, boca com aro claro, a erva verde em cima, a bomba e o vapor do chimarrão."""
    pe = mistura("cobblestone*3|andesite*2|mossy_cobblestone")
    for dx, dz in disco(3.4):
        d = math.hypot(dx, dz)
        p.por(x + dx, y - 1, z + dz, pe if d >= 2.4 or d < 1.5 else "grass_block")
        if d >= 2.4:
            p.por(x + dx, y, z + dz, "cobblestone_slab[type=bottom]" if (dx + dz) % 2 else "mossy_cobblestone_slab[type=bottom]")
        elif d >= 1.5:
            p.por(x + dx, y, z + dz, sortear(AZUL, acaso(x + dx, y, z + dz, 5)))
    casca = lambda a, b, c: "brown_terracotta" if acaso(a, b, c, 4) < .75 else "terracotta"
    for h, r in ((0, 1.2), (1, 1.5), (2, 2.3), (3, 2.3), (4, 1.5), (5, 2.3)):
        for dx, dz in disco(r):
            p.por(x + dx, y + h, z + dz, casca)
    for dx, dz in aro(2.3):                                                     # o aro da boca
        p.por(x + dx, y + 6, z + dz, "smooth_stone_slab[type=bottom]")
    for dx, dz in disco(1.5):
        p.por(x + dx, y + 5, z + dz, "moss_block").por(x + dx, y + 6, z + dz, "moss_carpet" if dx > 0 else "moss_block" if dx < 0 else "green_carpet")
    p.por(x + 1, y + 5, z, "campfire[lit=true,signal_fire=false,facing=north]").por(x + 1, y + 6, z, "air")
    p.por(x - 1, y + 6, z, "polished_andesite").por(x - 1, y + 7, z, "polished_andesite_stairs[facing=east]").por(x - 2, y + 7, z, "polished_andesite_slab[type=top]")
    p.por(x - 2, y + 8, z, "polished_andesite").por(x - 2, y + 9, z, "polished_andesite_stairs[facing=east]").por(x - 3, y + 9, z, "gold_block")


# ------------------------------------------------------------------ o que o traçado usa
E.leito, E.porteira, E.parado, E.fonte = leito, porteira, carroca, cuia

BIOMAS = ("minecraft:taiga", "minecraft:snowy_taiga", "minecraft:snowy_plains", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga")
CASAS = dict(enxaimel=casa_de_enxaimel, cantina=casa_da_cantina, lambrequim=casa_do_lambrequim, chale=chale)
GRANDES = dict(salao=salao, casario=casario)
MARCO = moinho
TERREIRO = terreiro_dos_galetos
VERDES = dict(labirinto=labirinto, parreiral=parreiral)
BENZEDEIRA = casa_da_benzedeira
PRACINHA = pracinha
