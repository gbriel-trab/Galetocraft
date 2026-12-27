"""O Japão antigo, no jeito de um bairro de ofícios e roça de uns 250 anos atrás: madeira escura, reboco branco, telha cinza e pano índigo.

Ficam de fora o portal e a corda dos santuários, o templo, o castelo, o samurai e a gueixa: aqui mora tintureira, livreiro, bombeiro e
cozinheira de macarrão. A pesquisa e os endereços dela estão na documentação do povo.
"""
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..partes import bambuzal_de, cobrir, cortina, enxaimel, subida
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada, tanque
from .. import barracas

C = CHAO
CAL, TATAME, TERRA = "calcite", "bamboo_mosaic", mistura("packed_mud*5|coarse_dirt")
ESTEIO, TABUA, RIPA = "stripped_dark_oak_log", "spruce_planks", "waxed_exposed_copper_bars"      # a grade fina de madeira das lojas
PAPEL = "white_stained_glass_pane"
TELHA, PALHA = Telha("deepslate_tile*5|deepslate_brick"), Telha("spruce*4|mud_brick*3")
MUSGO = "moss_block"


# ------------------------------------------------------------------ partes
def porta_de_casa(p, c, x, z, lado="north", y=C + 1, gente=1, porta_=0, pano=True):
    """A porta, o pano curto pendurado em cima dela e o capacho."""
    porta(p, x, y, z, lado, c.porta)
    a, b = PASSO[horario(lado)]
    p.encher((x - a, y + 2, z - b), (x + a, y + 2, z + b), "%s[axis=%s]" % (ESTEIO, "x" if a else "z"))
    d = PASSO[lado]
    capacho(p, x + d[0], y, z + d[1], lado, gente, porta_)
    if pano:
        cortina(p, x, x, y + 2, z + d[1], lado, c.pano, "white", ("circle", "curly_border"))


def porta_de_tras(p, x, y, z, lado="south"):
    p.por(x, y - 1, z, E.pedra).marcar("porta", x, y, z, lado)


def papel(p, x, y, z, larg=2, alto=2, eixo="x"):
    """Janela de papel branco, que de noite deixa a luz passar."""
    p.encher((x, y, z), (x + (larg - 1 if eixo == "x" else 0), y + alto - 1, z + (larg - 1 if eixo == "z" else 0)), PAPEL)


def beiral(p, x0, x1, z0, z1, y, lado="south", telha=None):
    """O telhadinho entre um andar e o outro. lado: para onde ele sobe, até encostar na parede."""
    t, n = Telhado(E, telha), (z1 - z0 if lado in ("south", "north") else x1 - x0) + 1
    t.agua(range(x0, x1 + 1), range(z0, z1 + 1), y, ("bt" * n)[:n], lado)
    t.por(p)
    return t


def cerejeira(p, x, y, z, s=0, alto=4):
    """A cerejeira velha: tronco torto que se abre em galhos compridos, a copa larga feito nuvem e as pétalas no chão."""
    t, copa = "cherry_log", "cherry_leaves[persistent=true]"
    k = 1 if acaso(x, 1, z, s) < .5 else -1
    p.encher((x, y, z), (x, y + alto - 1, z), t + "[axis=y]")
    galhos = [(k, alto - 2, 0), (2 * k, alto - 1, 0), (-k, alto - 1, 0), (-2 * k, alto, 0), (0, alto - 1, k), (0, alto, 2 * k), (0, alto - 1, -k)]
    for dx, h, dz in galhos:
        if p.dentro(x + dx, y + h, z + dz) and not p.na_roda(x + dx, z + dz):
            p.por(x + dx, y + h, z + dz, "cherry_wood[axis=%s]" % ("x" if dx else "z"))      # galho tem casca até na ponta
    for dx, h, dz, r in ((0, alto + .9, 0, 3.1), (2 * k, alto + .4, 0, 2.1), (-2 * k, alto + 1.1, k, 2.2), (0, alto + .8, 2 * k, 2)):
        bola(p, x + dx, y + h, z + dz, r, 1.35, r, copa, s, .3)
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            a = acaso(x + dx, 0, z + dz, s + 9)
            if dx * dx + dz * dz <= 17 and a < .5 and p.dentro(x + dx, y, z + dz) and p.ver(x + dx, y, z + dz) is None and p.gramado(x + dx, y - 1, z + dz):
                p.por(x + dx, y, z + dz, "pink_petals[facing=%s,flower_amount=%d]" % (GIRO[int(a * 97) % 4], 1 + int(a * 61) % 4))


def pinheiro(p, x, y, z, s=0, alto=5):
    """O pinheiro de jardim, podado em nuvens: tronco que serpenteia e um prato de folhas em cada galho."""
    k = 1 if acaso(x, 2, z, s) < .5 else -1
    t, copa = "spruce_log", "spruce_leaves[persistent=true]"
    p.encher((x, y, z), (x, y + 1, z), t + "[axis=y]").por(x + k, y + 1, z, "spruce_wood[axis=x]").encher((x + k, y + 2, z), (x + k, y + 3, z), "spruce_wood[axis=y]").por(x, y + 3, z, "spruce_wood[axis=x]")
    p.encher((x, y + 4, z), (x, y + alto - 1, z), t + "[axis=y]")
    for dx, h, dz, r in ((-k, 2, 0, 1.5), (2 * k, 3, 0, 1.6), (0, alto, 0, 1.9), (0, alto + 1, 0, .9)):
        for a, b in disco(r):
            q = x + dx + a, y + h, z + dz + b
            if p.dentro(*q) and p.ver(*q) is None and not p.na_roda(q[0], q[2]):
                p.por(*q, copa)


def lanterna_de_papel(p, e, x, y, z, eixo="x"):
    """O lampião da praça: poste quadrado, a caixa de papel acesa e um telhadinho."""
    p.por(x, y, z, "polished_andesite").encher((x, y + 1, z), (x, y + 2, z), "dark_oak_fence").por(x, y + 3, z, "ochre_froglight[axis=y]").por(x, y + 4, z, "deepslate_tile_slab[type=bottom]")
    for lado in GIRO:
        d = PASSO[lado]
        p.por(x + d[0], y + 3, z + d[1], "dark_oak_trapdoor[facing=%s,open=true,half=bottom]" % lado)


def yatai(e, oficio):
    """A barraca de rua: quatro paus, telhadinho de duas águas e o pano curto na frente, na cor do ofício."""
    p, (cor, desenho) = Peca(5, 6, 4), FEIRA[oficio]
    barracas.mercadoria(p, e, oficio)
    for x in (0, 4):
        for z in (1, 3):
            p.encher((x, 0, z), (x, 2, z), "dark_oak_fence")
    for z in (1, 3):
        p.encher((0, 3, z), (4, 3, z), ESTEIO + "[axis=x]")
    cortina(p, 0, 4, 3, 0, "north", cor, "white", desenho)
    for x in range(5):
        p.por(x, 4, 0, TELHA.laje("bottom")).por(x, 4, 1, TELHA.laje("top")).por(x, 4, 2, TELHA.cheio()).por(x, 4, 3, TELHA.laje("top")).por(x, 5, 2, TELHA.laje("bottom"))
    p.por(0, 2, 2, e.luz + "[hanging=true]").por(0, 3, 2, "dark_oak_planks").por(4, 3, 2, "dark_oak_planks")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


FEIRA = dict(bodega=("brown", ("stripe_center",)), quitutes=("blue", ("stripe_bottom", "curly_border")), racao=("yellow", ("small_stripes",)), ferraria=("black", ("triangles_bottom",)), raizes=("green", ("circle",)),
    armarinho=("blue", ("small_stripes",)), olaria=("orange", ("half_horizontal_bottom",)), barbearia=("light_blue", ("diagonal_left",)), cordel=("purple", ("stripe_middle",)), garimpo=("cyan", ("rhombus",)),
    botequim=("red", ("stripe_top", "curly_border")))
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", c3="composter[level=6]", t1="=potato,potato,potato", t3="", f1=("barrel[facing=north]", "=string,torch,string"), f2=("barrel[facing=up]",), f3=("barrel[facing=north]", "potted_fern")),
    quitutes=dict(c1="spruce_planks", c3="spruce_planks", t1="=bowl,galetocraft:soba,bowl", t3="", f1=("smoker[facing=north,lit=true]", "=bowl,bowl,bowl"), f3=("water_cauldron[level=3]",), l="barrel[facing=up]", r="spruce_stairs[facing=south]"),
    ferraria=dict(f1=("smithing_table", "=iron_hoe,shears,iron_hoe"), f2=("barrel[facing=up]",), f3=("anvil[facing=north]",), l="stripped_spruce_log[axis=z]", r="barrel[facing=up]"),
    raizes=dict(t1="potted_azalea_bush", t3="potted_fern", f1=("barrel[facing=north]", "=glow_berries,brown_mushroom,glow_berries"), f3=("barrel[facing=north]", "potted_bamboo"), l="azalea", r="fern", pendura=()),
    armarinho=dict(c1="blue_wool", c3="white_wool", t1="white_carpet", t3="blue_carpet", f1=("blue_wool", "light_blue_wool"), f3=("cyan_wool", "white_wool"), l="blue_wool", r="barrel[facing=up]"),
    olaria=dict(c1="spruce_planks", c3="spruce_planks", t1="=bowl,flower_pot,bowl", t3="flower_pot", f1=("decorated_pot",), f3=("decorated_pot",), l="decorated_pot", r="terracotta"),
    barbearia=dict(c1="spruce_slab[type=top]", c3="spruce_slab[type=top]", poste=(), f1=("spruce_planks", "=shears,,shears"), f3=("water_cauldron[level=3]",), l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"),
    cordel=dict(c1="chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=true,slot_4_occupied=true]", c3="spruce_planks", t1="=book,paper,book", t3="=paper,book,paper", f1=("bookshelf", "=book,book,book"), f3=("bookshelf", "=paper,book,paper"),
        l="barrel[facing=up]", r="bookshelf", pendura=()),
    garimpo=dict(c3="spruce_planks", t3="amethyst_cluster[facing=up]", f1=("spruce_planks", "=amethyst_shard,quartz,amethyst_shard"), f3=("barrel[facing=north]", "potted_blue_orchid"), l="barrel[facing=up]", r="decorated_pot"),
    botequim=dict(c1="spruce_planks", c3="spruce_planks", t1="=bowl,bowl,bowl", t3="potted_pink_tulip", f1=("smoker[facing=north,lit=false]", "flower_pot"), f3=("barrel[facing=north]", "=bowl,bowl,bowl"), l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"))


_LAJE = mistura("polished_andesite*4|andesite*2|stone")


def _cerejeira_no_chao(x, z, d):
    """Praça da cidade: a flor de cerejeira aberta em volta da roda, cinco pétalas com o dentinho na ponta."""
    if not 9.8 < d < 17:
        return _LAJE(x, 0, z)
    volta = (math.atan2(x, -z) / (2 * math.pi)) * 5
    m = abs(volta - round(volta))                                               # 0 no meio da pétala, 0,5 entre duas
    ponta = 16.6 - 13 * max(0, m - .12) ** 1.35 * 2.6 - (1.5 if m < .045 else 0)
    if m > .44 or d > ponta:
        return _LAJE(x, 0, z)
    if d > ponta - 1.15 or m > .375:
        return "white_terracotta"
    return "pink_terracotta" if d < 12 and m < .1 else "stripped_cherry_wood"


def fonte_do_bambu(p, e, x, y, z):
    """A água da cidade: um tanque de pedra redondo, a calha de bambu que pinga nele e um galo de cauda comprida em cima da rocha."""
    tanque(p, x, y, z, "andesite")
    p.encher((x, y, z), (x, y + 1, z), "andesite").por(x, y + 2, z, "polished_andesite")
    galo(p, x, y + 3, z)
    p.encher((x + 2, y + 1, z + 2), (x + 2, y + 2, z + 2), "bamboo_fence").por(x + 1, y + 2, z + 2, "bamboo_block[axis=x]").por(x + 2, y + 2, z + 2, "bamboo_block[axis=x]")
    for dx, dz in ((-2, 1), (1, -2), (-1, -1)):
        p.por(x + dx, y + 1, z + dz, "lily_pad")
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        p.por(x + dx * 3, y, z + dz * 3, MUSGO).por(x + dx * 3, y + 1, z + dz * 3, "fern" if dx == dz else "azalea")


def galo(p, x, y, z, apoio="cheio"):
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=%s]" % apoio, dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=%s]" % apoio)


def carrinho(p, e, x, y, z):
    """No largo do sítio descansa o carrinho de duas rodas altas, com os fardos de arroz."""
    p.encher((x - 1, y + 1, z), (x + 2, y + 1, z), "spruce_slab[type=bottom]").por(x + 3, y + 1, z, "spruce_fence")
    for dz in (-1, 1):
        p.por(x, y, z + dz, "dark_oak_trapdoor[facing=%s,open=true,half=bottom]" % ("north" if dz < 0 else "south")).por(x + 1, y, z + dz, "dark_oak_trapdoor[facing=%s,open=true,half=bottom]" % ("north" if dz < 0 else "south"))
    p.encher((x, y, z), (x + 1, y, z), "spruce_planks").por(x - 1, y, z, "spruce_fence").encher((x - 1, y + 2, z), (x + 1, y + 2, z), "hay_block[axis=x]").por(x, y + 3, z, "hay_block[axis=x]")


def porteira(e, calcada=False):
    """O portão do bairro: dois esteios grossos, telhadinho, folhas abertas e a casinha de quem toma conta dele de noite."""
    T, c = 7, e.cores[0]
    p = chao_da_entrada(e, calcada)
    alicerce(p, e, 1, T, 15, T + 1, C)
    for x in (4, 12):
        p.encher((x, C + 1, T), (x, C + 5, T), "dark_oak_log[axis=y]").por(x, C + 1, T + 1, "dark_oak_log[axis=y]").encher((x, C + 2, T + 1), (x, C + 4, T + 1), "dark_oak_fence")
    p.encher((3, C + 5, T), (13, C + 5, T), "dark_oak_log[axis=x]")
    t = Telhado(e, TELHA)
    t.duas_aguas(2, 14, T - 2, T + 2, C + 6, "bt", "bt")
    t.por(p, [(x, T) for x in range(2, 15)])
    p.encher((3, C + 6, T), (13, C + 6, T), "dark_oak_planks")
    placa(p, 8, C + 5, T - 1, "north")
    for x in (6, 10):
        p.por(x, C + 4, T, e.luz + "[hanging=true]")
    for x, lado in ((5, "west"), (11, "east")):                                 # as folhas do portão, abertas para dentro
        p.encher((x, C + 1, T + 1), (x, C + 3, T + 2), "spruce_trapdoor[facing=%s,open=true,half=bottom]" % OPOSTO[lado])
    for x0, x1 in ((1, 3), (13, 15)):                                           # o muro branco de capa de telha
        p.encher((x0, C + 1, T), (x1, C + 1, T), TABUA).encher((x0, C + 2, T), (x1, C + 2, T), CAL).encher((x0, C + 3, T), (x1, C + 3, T), "deepslate_tile_slab[type=bottom]")
    cerejeira(p, 2, C + 1, 2, 3), pinheiro(p, 14, C + 1, 3, 4)
    p.por(13, C + 1, 10, "barrel[facing=up]").por(14, C + 1, 10, "barrel[facing=up]").por(14, C + 2, 10, "barrel[facing=up]"), banco(p, 3, C + 1, 10, "east", "spruce")
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    return saida_da_entrada(p, e)


def musgar(p, s, cheio=.3, y=C + 1):
    """Samambaia, capim e tufos de musgo no que sobrou do lote."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "grass_block" if acaso(x, 2, z, s) < .7 else MUSGO).por(x, y, z, sortear("short_grass*5|fern*3|azalea|bush", acaso(x, y, z, s + 9)))


E = Estilo(
    id="edo",
    cores=[Cor("spruce_planks", "dark_oak_door", "dark_oak_trapdoor", ("potted_azalea_bush", "potted_pink_tulip", "potted_fern"), "blue"),
           Cor("brown_terracotta", "spruce_door", "spruce_trapdoor", ("potted_bamboo", "potted_allium", "potted_fern"), "brown"),
           Cor("cyan_terracotta", "dark_oak_door", "dark_oak_trapdoor", ("potted_white_tulip", "potted_azalea_bush", "potted_bamboo"), "cyan"),
           Cor("red_nether_bricks", "spruce_door", "spruce_trapdoor", ("potted_red_tulip", "potted_fern", "potted_azalea_bush"), "red")],
    parede=CAL, telha=TELHA, cumeeira=Telha("deepslate_brick"),
    madeira="dark_oak", esteio=ESTEIO,
    base=mistura("cobblestone*3|andesite*2"), piso=TATAME, ladrilho="spruce_planks",
    muro=CAL, capa="deepslate_tile", vidro=PAPEL, movel="spruce", mesa="spruce_slab[type=top]",
    rua=mistura("packed_mud*4|coarse_dirt*2|andesite"), pedra=mistura("polished_andesite*3|andesite*2"),
    roda=mistura("packed_mud*6|coarse_dirt"), risco="polished_andesite", aro=mistura("polished_andesite*3|andesite"),
    praca=_cerejeira_no_chao,
    jardim="pink_tulip*2|white_tulip*2|allium|short_grass*3|fern*3",
    arbusto="azalea*2|flowering_azalea*2|fern",
    moita="azalea*2|fern", mato="short_grass*6|fern*3|bush", beira="azalea*3|flowering_azalea*2|pink_tulip*3|white_tulip*2|fern*3|short_grass*5",
    mureta="andesite*3|cobblestone*2|mossy_cobblestone", sebe="azalea_leaves[persistent=true]*4|flowering_azalea_leaves[persistent=true]*2|cherry_leaves[persistent=true]",
    pe="andesite_wall", guia="polished_andesite*3|andesite",
    degrau="cobblestone_stairs", degrau_da_cidade="polished_andesite_stairs", ponte="dark_oak_planks", estaca="dark_oak_log",
    tambem_rua=("minecraft:stripped_cherry_wood", "minecraft:pink_terracotta", "minecraft:white_terracotta"),
    arvore=lambda p, x, y, z, s: cerejeira(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: cerejeira(p, x, y, z, s, 4 + s % 2),
    alta=lambda p, x, y, z, s: pinheiro(p, x, y, z, s, 6),
    parado=carrinho, porteira=porteira, fonte=fonte_do_bambu, poste=lanterna_de_papel, barraca=yatai, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_loja(c):
    """A casa-loja da rua: treliça e pano na frente, um corredor de terra de ponta a ponta, jardinzinho no meio e o depósito branco no fundo."""
    p, y = Peca(13, 18, 21), C + 1
    Y = y + 5
    alicerce(p, E, 1, 2, 11, 12)
    enxaimel(p, E, 1, 2, 11, 12, y, 4, CAL, ESTEIO, (1, c.faixa), 5)
    p.encher((2, C, 3), (7, C, 11), TATAME).encher((8, C, 3), (10, C, 11), TERRA)
    # a frente: a grade fina, o vão da loja e a porta do corredor
    p.encher((2, y, 2), (3, y + 2, 2), RIPA).encher((4, y, 2), (5, y + 2, 2), "air").por(4, y, 2, "spruce_slab[type=bottom]").por(5, y, 2, "spruce_slab[type=bottom]")
    p.encher((7, y, 2), (8, y + 2, 2), RIPA)
    cortina(p, 4, 5, y + 3, 1, "north", c.pano)
    porta_de_casa(p, c, 9, 2, gente=2)
    beiral(p, 0, 12, 0, 1, y + 4)
    # dentro: a loja, a sala de trás e a escada no corredor
    p.encher((8, y, 3), (8, y + 3, 7), CAL).encher((8, y, 5), (8, y + 1, 5), "air")
    p.encher((2, y, 7), (8, y + 3, 7), CAL).encher((4, y, 7), (5, y + 1, 7), "air").encher((8, y, 8), (8, y + 3, 11), CAL).encher((8, y, 9), (8, y + 1, 9), "air")
    k = E.cores.index(c)
    p.encher((2, y, 6), (3, y, 6), ("blue_wool", "decorated_pot", "bookshelf", "barrel[facing=north]")[k]).por(2, y + 1, 6, ("white_wool", "flower_pot", "bookshelf", "barrel[facing=north]")[k])
    p.por(6, y, 3, "barrel[facing=up]").por(7, y, 3, "barrel[facing=up]").por(7, y + 1, 3, c.flores[0]).por(7, y, 6, "crafting_table"), prateleira(p, E, 7, y + 2, 5, "west", *(("string", "shears", "string"), ("bowl", "flower_pot", "bowl"), ("book", "paper", "book"), ("paper", "bowl", "paper"))[k])
    mobiliar(p, E, c, (2, 8, 7, 11), y, [(4, 8), (5, 8), (7, 9)], 0, "leitura", comer_no_chao)
    subida(p, 10, y, 5, "south", 5, "spruce", TABUA)
    p.por(10, y, 11, "smoker[facing=north,lit=true]").por(10, y, 3, "water_cauldron[level=3]").por(10, y, 4, "barrel[facing=up]")
    viga(p, E, 2, 7, y + 3, 5, 4), viga(p, E, 2, 7, y + 3, 9, 4), luz(p, 9, y + 3, 6)
    papel(p, 1, y + 1, 4, 2, 2, "z"), papel(p, 1, y + 1, 9, 2, 2, "z"), papel(p, 11, y + 1, 4, 2, 2, "z")
    porta(p, 9, y, 12, "south", c.porta), porta_de_tras(p, 9, y, 13)
    # o andar de cima, baixo, de janela gradeada
    p.encher((1, y + 4, 2), (11, y + 4, 12), TABUA).encher((10, y + 4, 6), (10, y + 4, 10), "air")
    enxaimel(p, E, 1, 2, 11, 12, Y, 3, CAL, ESTEIO, None, 5)
    p.encher((3, Y, 2), (4, Y + 1, 2), RIPA).encher((7, Y, 2), (8, Y + 1, 2), RIPA), papel(p, 3, Y, 12, 2), papel(p, 8, Y, 12, 2), papel(p, 1, Y, 9, 2, 2, "z"), papel(p, 11, Y, 4, 2, 2, "z")
    cobrir(p, E, 1, 2, 11, 12, Y + 3)
    p.encher((9, Y, 6), (9, Y, 9), "dark_oak_fence").por(10, Y, 5, "dark_oak_fence").por(9, Y, 5, "dark_oak_fence")
    mobiliar(p, E, c, {(a, b) for a in range(2, 11) for b in range(3, 12) if not (a >= 9 and b <= 10)} | {(10, 11)}, Y, [(10, 11), (9, 11)], 2, "costura", None)
    tapete(p, 3, 5, 7, 8, Y, c.pano, "white"), luz(p, 5, Y + 3, 7), p.encher((2, Y + 3, 7), (4, Y + 3, 7), ESTEIO + "[axis=x]").encher((6, Y + 3, 7), (10, Y + 3, 7), ESTEIO + "[axis=x]")
    # o jardinzinho: musgo, bacia de pedra e pedras de passo
    p.encher((1, C, 13), (11, C, 14), MUSGO).encher((9, C, 13), (9, C, 14), E.pedra).por(7, C, 14, E.pedra).por(8, C, 14, E.pedra)
    p.por(3, y, 13, "water_cauldron[level=3]").por(2, y, 13, "fern").por(4, y, 14, "azalea").por(11, y, 13, "fern").por(2, y, 14, "moss_carpet").por(5, y, 13, "andesite_slab[type=bottom]")
    # o depósito de pé preto
    alicerce(p, E, 3, 15, 11, 19), p.encher((4, C, 16), (10, C, 18), "spruce_planks")
    p.encher((4, y, 16), (10, y + 3, 18), "air").paredes((3, y, 15), (11, y + 3, 19), CAL).paredes((3, y, 15), (11, y + 1, 19), "deepslate_tiles")
    porta(p, 7, y, 15, "north", c.porta), folha_dupla(p, 7, y + 3, 19, "south")
    p.encher((6, y + 2, 15), (8, y + 2, 15), ESTEIO + "[axis=x]")
    cobrir(p, E, 3, 15, 11, 19, y + 4)
    p.por(4, y, 18, "barrel[facing=north]").por(4, y + 1, 18, "barrel[facing=north]").por(5, y, 18, "barrel[facing=north]").por(9, y, 18, "hay_block[axis=x]").por(10, y, 18, "hay_block[axis=x]").por(10, y + 1, 18, "hay_block[axis=x]").por(4, y, 16, "decorated_pot").por(10, y, 16, "decorated_pot")
    bau(p, 7, y, 18, "north"), luz(p, 7, y + 4, 17)
    # a rua
    p.encher((1, C, 0), (11, C, 1), E.rua), banco(p, 2, y, 1, "north", "spruce"), banco(p, 3, y, 1, "north", "spruce"), p.por(11, y, 1, "barrel[facing=up]").por(11, y + 1, 1, c.flores[1])
    bambuzal_de(p, [(1, 17), (1, 18), (0, 17), (1, 20)], 2)
    lampiao(p, E, 0, y, 0), musgar(p, 3, .6)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 8, y, 14)
    return p.fechar()


def folha_dupla(p, x, y, z, lado):
    """A janelinha grossa do depósito, de duas folhas."""
    p.por(x, y, z, PAPEL)
    a, b = PASSO[horario(lado)]
    d = PASSO[lado]
    for k in (-1, 1):
        q = x + a * k + d[0], y, z + b * k + d[1]
        if p.dentro(*q):
            p.por(*q, folha("dark_oak_trapdoor", lado))


def casa_de_roca(c):
    """A casa da roça: palha grossa de quatro águas, varanda em volta, metade do chão de terra batida e o tacho pendurado em cima do fogo."""
    p, y = Peca(15, 15, 19), C + 1
    alicerce(p, E, 1, 5, 13, 15)
    p.encher((1, C, 5), (13, C, 15), "spruce_planks")
    enxaimel(p, E, 2, 6, 12, 14, y, 3, CAL, ESTEIO, (1, c.faixa), 5, trave=False)
    p.encher((3, C, 7), (6, C, 13), TERRA).encher((7, C, 7), (11, C, 13), TATAME)
    t = Telhado(E, PALHA, PALHA)
    topo = t.quatro_aguas(0, 14, 4, 16, y + 2, "bteeee")
    t.por(p, [(x, z) for x in range(2, 13) for z in range(6, 15) if x in (2, 12) or z in (6, 14)])
    p.encher((6, topo + 1, 10), (8, topo + 1, 10), "dark_oak_slab[type=bottom]")
    for x, z in ((1, 5), (5, 5), (9, 5), (13, 5), (1, 15), (13, 15), (13, 10), (1, 10)):
        p.encher((x, y, z), (x, y + 2, z), "stripped_spruce_log[axis=y]")
    porta_de_casa(p, c, 4, 6, gente=2, pano=False)
    papel(p, 7, y, 6, 2), papel(p, 10, y, 6, 2), papel(p, 12, y, 8, 2, eixo="z"), papel(p, 12, y, 11, 2, eixo="z"), papel(p, 8, y + 1, 14, 2, 1), papel(p, 2, y + 1, 8, 1, 1)
    # o fogo do meio, com o tacho na corrente
    p.por(7, C, 10, "campfire[lit=true,signal_fire=false]").por(7, y, 10, "cauldron").encher((7, y + 1, 10), (7, y + 4, 10), "iron_chain[axis=y]")
    p.encher((5, y + 5, 10), (9, y + 5, 10), ESTEIO + "[axis=x]"), luz(p, 5, y + 5, 10), luz(p, 9, y + 5, 10)
    for x, z in ((6, 9), (8, 9), (8, 11), (6, 11)):
        p.por(x, y, z, c.pano + "_carpet")
    p.por(3, y, 13, "smoker[facing=north,lit=true]").por(4, y, 13, "water_cauldron[level=3]").por(3, y, 12, "barrel[facing=up]").por(3, y, 7, "barrel[facing=up]").por(3, y + 1, 7, c.flores[0]).por(3, y, 8, "composter[level=4]").por(6, y, 13, "hay_block[axis=x]").por(5, y, 13, "crafting_table")
    cama(p, 9, y, 12, "south", c.pano), cama(p, 11, y, 12, "south", "white"), bau(p, 10, y, 13, "north"), p.por(8, y, 13, "bookshelf").por(8, y + 1, 13, "potted_bamboo").por(11, y, 7, "loom[facing=south]")
    # a varanda, com o caqui secando, e a horta
    banco(p, 9, y, 5, "north", "spruce") if p.ver(9, y, 5) is None else None
    for x in (7, 8, 10, 11):
        banco(p, x, y, 5, "north", "spruce")
    p.por(2, y, 5, "barrel[facing=up]").por(3, y, 5, "decorated_pot") if p.ver(3, y, 5) is None else None
    p.encher((3, C, 0), (5, C, 4), E.pedra)
    roca(p, 8, 0, 13, 3, C, ("wheat[age=6]", "carrots[age=7]", None, "wheat[age=7]", "beetroots[age=3]", "potatoes[age=7]"), agua=10)
    p.por(10, C, 0, "water").encher((10, C - 1, 0), (10, C - 1, 3), E.base)
    for z in (0, 3):
        p.por(10, C, z, E.pedra) if z == 0 else None
    pinheiro(p, 1, y, 2, 5), lenha(p, 3, 17, 6, 17, y, 2, "spruce_log"), p.por(8, y, 17, "barrel[facing=up]").por(9, y, 17, "barrel[facing=up]"), varal(p, E, 10, y, 17, 4, ("white", c.pano, "white"))
    lampiao(p, E, 6, y, 1), musgar(p, 4)
    p.marcar("ponto", 4, y, 0).marcar("ponto", 6, y, 4).marcar("quintal", 7, y, 18)
    return p.fechar()


def casa_de_telhado_alto(c):
    """A casa da serra: telhado de palha em pé, feito mãos juntas, que escorre a neve; no sótão de dois andares se cria o bicho-da-seda."""
    p, y = Peca(13, 21, 18), C + 1
    alicerce(p, E, 1, 3, 11, 15)
    enxaimel(p, E, 1, 3, 11, 15, y, 3, CAL, ESTEIO, (1, c.faixa), 5)
    p.encher((2, C, 4), (10, C, 14), TATAME).encher((2, C, 4), (10, C, 6), TERRA)
    topo, t = cobrir(p, E, 1, 3, 11, 15, y + 2, "E", "z", telha=PALHA, cume=PALHA, oitao=TABUA)
    # os dois sótãos
    A, B = y + 4, y + 8
    dentro = lambda h: [x for x in range(2, 11) if t.c[x, 9][1] > h]
    for h in (A - 1, B - 1):
        xs = dentro(h)
        p.encher((xs[0], h, 4), (xs[-1], h, 14), TABUA)
    for z in (3, 15):                                                           # a empena, com uma janela por andar
        for h, larg in ((A, 3), (B, 1)):                                        # atrás, a do andar de baixo é menor: a escada de mão pede parede
            p.encher((6 - larg // 2, h, z), (6 + larg // 2 - (z == 15 and h == A), h + 1, z), PAPEL)
        for h in (A - 1, B - 1):
            xs = dentro(h)
            p.encher((xs[0], h, z), (xs[-1], h, z), ESTEIO + "[axis=x]")
        p.por(6, B + 3, z, ESTEIO + "[axis=y]")
    porta_de_casa(p, c, 6, 3, gente=2)
    papel(p, 3, y, 3, 2), papel(p, 8, y, 3, 2), papel(p, 1, y, 9, 2, eixo="z"), papel(p, 11, y, 9, 2, eixo="z")
    # o térreo: fogo no meio, sala e quarto
    p.por(5, C, 9, "campfire[lit=true,signal_fire=false]").por(5, y, 9, "cauldron").por(5, y + 1, 9, "iron_chain[axis=y]").por(5, y + 2, 9, "iron_chain[axis=y]")
    for x, z in ((4, 8), (6, 8), (4, 10), (6, 10)):
        p.por(x, y, z, c.pano + "_carpet")
    p.por(2, y, 4, "barrel[facing=up]").por(2, y + 1, 4, c.flores[0]).por(2, y, 5, "water_cauldron[level=3]").por(3, y, 4, "smoker[facing=south,lit=true]").por(10, y, 4, "crafting_table").por(10, y, 5, "barrel[facing=up]").por(9, y, 4, "decorated_pot")
    cama(p, 2, y, 13, "south", c.pano), cama(p, 4, y, 13, "south", "white"), bau(p, 3, y, 14, "north"), p.por(5, y, 14, "bookshelf").por(6, y, 14, "barrel[facing=up]").por(6, y + 1, 14, c.flores[1])
    subida(p, 9, y, 8, "south", 4, "spruce", TABUA)
    luz(p, 4, A - 1, 6), luz(p, 8, A - 1, 6), luz(p, 4, A - 1, 12)
    # a criação da seda: as bandejas, a folha de amora e o fio
    p.encher((9, A, 8), (9, A, 8), "air").encher((8, A, 8), (8, A, 11), "dark_oak_fence").por(9, A, 7, "dark_oak_fence").por(8, A, 7, "dark_oak_fence")
    for z in (5, 8, 11):
        p.por(3, A, z, "spruce_slab[type=top]").por(3, A + 1, z, "white_carpet").por(4, A, z, "spruce_slab[type=top]").por(4, A + 1, z, "white_carpet" if z != 8 else "moss_carpet")
    p.por(4, A, 13, "white_wool").por(5, A, 14, "loom[facing=north]").por(4, A, 14, "white_wool").por(8, A, 14, "composter[level=5]").por(8, A, 5, "azalea_leaves[persistent=true]").por(3, A, 13, "barrel[facing=up]")
    p.encher((7, A, 14), (7, B - 1, 14), "ladder[facing=north]").por(6, B, 4, "white_wool").por(5, B, 6, "white_carpet").por(7, B, 6, "white_carpet").por(5, B, 9, "white_carpet").por(7, B, 9, "white_carpet").por(7, B, 12, "barrel[facing=up]")
    luz(p, 6, B - 1, 9)
    # a frente e o fundo
    p.encher((5, C, 0), (7, C, 2), E.pedra), banco(p, 2, y, 2, "north", "spruce"), banco(p, 3, y, 2, "north", "spruce"), p.por(10, y, 2, "barrel[facing=up]").por(10, y + 1, 2, c.flores[2])
    lenha(p, 2, 17, 5, 17, y, 2, "spruce_log"), p.por(8, y, 17, "hay_block[axis=x]").por(9, y, 17, "hay_block[axis=x]")
    lampiao(p, E, 0, y, 0), musgar(p, 5)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 7, y, 17)
    return p.fechar()


def deposito_com_quarto(c):
    """O depósito branco de pé preto e parede grossa: louça e livro embaixo, a salvo do fogo, e o quarto em cima."""
    p, y = Peca(13, 17, 16), C + 1
    Y = y + 4
    alicerce(p, E, 2, 4, 10, 12), p.encher((3, C, 5), (9, C, 11), "spruce_planks")
    p.encher((3, y, 5), (9, y + 6, 11), "air").paredes((2, y, 4), (10, y + 6, 12), CAL)
    for x in range(2, 11):                                                      # o pé de ladrilho preto com a junta branca em xadrez
        for z in range(4, 13):
            if x in (2, 10) or z in (4, 12):
                for h in range(3):
                    p.por(x, y + h, z, CAL if (x + z + h) % 4 == 0 or h == 2 and (x + z) % 2 else "deepslate_tiles")
    p.encher((3, Y - 1, 5), (9, Y - 1, 11), TABUA)
    cobrir(p, E, 2, 4, 10, 12, y + 7)
    for x in (4, 8):
        folha_dupla(p, x, Y + 1, 4, "north"), folha_dupla(p, x, Y + 1, 12, "south")
    folha_dupla(p, 2, y + 2, 7, "west"), folha_dupla(p, 10, y + 2, 10, "east")
    porta_de_casa(p, c, 6, 4, gente=1)
    # o alpendre da frente
    beiral(p, 1, 11, 1, 3, y + 3)
    for x in (1, 11):
        p.encher((x, y, 1), (x, y + 2, 1), "dark_oak_fence")
    p.encher((1, C, 1), (11, C, 3), E.pedra)
    banco(p, 2, y, 3, "north", "spruce"), banco(p, 3, y, 3, "north", "spruce"), p.por(9, y, 3, "barrel[facing=up]").por(10, y, 3, "barrel[facing=up]").por(10, y + 1, 3, c.flores[0])
    # embaixo e em cima
    subida(p, 9, y, 6, "south", 4, "spruce", TABUA)
    for x in (3, 4, 5):
        p.por(x, y, 11, "bookshelf").por(x, y + 1, 11, ("bookshelf", "decorated_pot", "bookshelf")[x - 3])
    p.por(3, y, 9, "decorated_pot").por(3, y, 8, "barrel[facing=east]").por(3, y + 1, 8, "barrel[facing=east]").por(3, y, 7, "barrel[facing=east]").por(3, y, 5, "smoker[facing=east,lit=true]").por(4, y, 5, "water_cauldron[level=3]"), bau(p, 6, y, 11, "north")
    comer_no_chao(p, E, 6, y, 8, c.flores[1], (c.pano, "white")), luz(p, 5, Y - 1, 7), luz(p, 5, Y - 1, 10)
    p.encher((8, Y, 6), (8, Y, 9), "dark_oak_fence").por(9, Y, 5, "dark_oak_fence").por(8, Y, 5, "dark_oak_fence")
    p.encher((3, Y - 1, 5), (7, Y - 1, 9), TATAME), luz(p, 5, Y - 1, 7), cama(p, 3, Y, 10, "south", c.pano), cama(p, 5, Y, 10, "south", "white"), p.por(4, Y, 11, "barrel[facing=up]").por(4, Y + 1, 11, c.flores[2]).por(7, Y, 11, "loom[facing=north]").por(3, Y, 5, "bookshelf").por(4, Y, 5, "lectern[facing=south]").por(9, Y, 11, "white_wool")
    p.encher((3, Y + 3, 8), (9, Y + 3, 8), ESTEIO + "[axis=x]"), luz(p, 6, Y + 3, 8)
    # em volta
    p.encher((5, C, 0), (7, C, 0), E.pedra)
    pinheiro(p, 1, y, 14, 3), bambuzal_de(p, [(12, 8), (12, 9), (12, 11), (12, 6)], 5), varal(p, E, 4, y, 14, 6, ("white", c.pano, "white", c.pano))
    lampiao(p, E, 0, y, 0), musgar(p, 6)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 7, y, 15)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def fila_de_casinhas(c):
    """Três casinhas de parede e meia num beco: um poço para todas, bancos em volta dele e a conversa que não acaba."""
    p, y, volta = Peca(19, 13, 17), C + 1, E.cores.index(c)
    for i, x0 in enumerate((0, 6, 12)):
        k, x1, m = E.cores[(volta + i) % 4], x0 + 6, x0 + 3
        alicerce(p, E, x0, 8, x1, 14)
        enxaimel(p, E, x0, 8, x1, 14, y, 4, CAL, ESTEIO, (1, k.faixa), 6)
        p.encher((x0 + 1, C, 9), (x1 - 1, C, 13), TATAME).encher((x0 + 1, C, 9), (x1 - 1, C, 9), TERRA)
        porta_de_casa(p, k, m, 8, gente=1 + (i == 1), porta_=i)
        p.encher((x0 + 1, y, 8), (x0 + 1, y + 2, 8), RIPA).encher((x0 + 5, y, 8), (x0 + 5, y + 2, 8), RIPA)
        papel(p, m - 1 if i != 1 else m + 1, y + 1, 14, 2 if i != 1 else 1, 1)
        if i == 1:
            porta(p, m, y, 14, "south", k.porta), porta_de_tras(p, m, y, 15)
        mobiliar(p, E, k, (x0 + 1, 9, x1 - 1, 13), y, [(m, 9)] + [(m, 13)] * (i == 1), 1 + (i == 1), ("costura", "leitura", "madeira")[i], comer_no_chao, prateleiras=2, semente=i)
        luz(p, m, y + 4, 11), p.encher((x0 + 1, y + 4, 11), (m - 1, y + 4, 11), ESTEIO + "[axis=x]").encher((m + 1, y + 4, 11), (x1 - 1, y + 4, 11), ESTEIO + "[axis=x]")
    cobrir(p, E, 0, 8, 18, 14, y + 4, aba=0)
    beiral(p, 0, 18, 6, 7, y + 3)
    # o beco e o poço
    for x in range(19):
        for z in range(7):
            p.por(x, C, z, E.rua if z > 3 or 7 <= x <= 11 else "grass_block" if acaso(x, 0, z, 3) < .5 else E.rua)
    p.encher((0, C, 7), (18, C, 7), E.pedra)
    poco(p, E, 9, y, 3)
    for x, z, lado in ((6, 2, "east"), (6, 3, "east"), (12, 3, "west"), (12, 4, "west")):
        banco(p, x, y, z, lado, "spruce")
    p.por(7, y, 5, "water_cauldron[level=3]").por(1, y, 1, "barrel[facing=up]").por(2, y, 1, "barrel[facing=up]").por(1, y + 1, 1, "barrel[facing=up]").por(17, y, 7, "barrel[facing=up]").por(17, y + 1, 7, c.flores[0]).por(5, y, 7, "decorated_pot")
    varal(p, E, 13, y, 1, 5, ("white", c.pano, "white")), cerejeira(p, 3, y, 3, 6, 4)
    lampiao(p, E, 0, y, 5), lampiao(p, E, 18, y, 5)
    p.por(8, y, 16, "barrel[facing=up]").por(10, y, 16, "decorated_pot"), musgar(p, 8, .5)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 4, y, 6).marcar("quintal", 9, y, 15).marcar("ponto", 14, y, 5)
    return p.fechar()


def estalagem(c):
    """A pousada de quem chega cansado: chá embaixo, nos bancos de pano vermelho, quartos em cima e uma varanda inteira para olhar a rua."""
    p, y = Peca(17, 19, 18), C + 1
    Y = y + 5
    alicerce(p, E, 1, 3, 15, 15)
    enxaimel(p, E, 1, 5, 15, 15, y, 4, CAL, ESTEIO, (1, c.faixa), 7)
    p.encher((2, C, 6), (14, C, 14), TATAME).encher((2, C, 6), (14, C, 7), TERRA).encher((1, C, 3), (15, C, 4), "spruce_planks")
    # a casa de chá, aberta para a rua
    p.encher((2, y, 5), (7, y + 2, 5), "air"), cortina(p, 2, 7, y + 3, 4, "north", c.pano, "white", ("stripe_bottom", "circle"))
    porta_de_casa(p, c, 11, 5, gente=2)
    p.encher((9, y, 5), (9, y + 2, 5), RIPA).encher((13, y, 5), (14, y + 2, 5), RIPA)
    p.encher((8, y, 6), (8, y + 3, 14), CAL).encher((8, y, 10), (8, y + 1, 10), "air").encher((8, y, 6), (8, y + 1, 7), "air")
    for x, z in ((3, 8), (6, 8), (3, 11), (6, 11)):
        p.por(x, y, z, E.mesa).por(x, y + 1, z, "flower_pot" if (x + z) % 2 else "potted_pink_tulip")
        for d in (-1, 1):
            p.por(x + d, y, z, "red_carpet")
    p.encher((2, y, 14), (2, y, 14), "smoker[facing=north,lit=true]").por(3, y, 14, "barrel[facing=up]").por(3, y + 1, 14, "flower_pot").por(4, y, 14, "water_cauldron[level=3]").por(5, y, 14, "barrel[facing=north]").por(5, y + 1, 14, "barrel[facing=north]")
    papel(p, 1, y + 1, 8, 2, 2, "z"), papel(p, 1, y + 1, 11, 2, 2, "z"), papel(p, 15, y + 1, 6, 2, 2, "z"), papel(p, 10, y + 1, 15, 2, 2)
    prateleira(p, E, 7, y + 2, 12, "west", "bowl", "flower_pot", "bowl"), viga(p, E, 2, 7, y + 3, 8, 3, 6), viga(p, E, 2, 7, y + 3, 12, 4)
    # a sala de quem cuida e a escada
    subida(p, 14, y, 8, "south", 5, "spruce", TABUA)
    mobiliar(p, E, c, (9, 8, 12, 14), y, [(9, 10), (11, 8)], 1, "leitura", None), viga(p, E, 9, 14, y + 3, 9, 11)
    # os quartos, a varanda e o telhado
    p.encher((1, y + 4, 3), (15, y + 4, 15), TABUA).encher((14, y + 4, 9), (14, y + 4, 13), "air")
    enxaimel(p, E, 1, 5, 15, 15, Y, 3, CAL, ESTEIO, None, 7)
    for x in range(1, 16):
        p.por(x, Y, 3, "dark_oak_fence")
    for x in (1, 5, 11, 15):
        p.encher((x, y, 3), (x, y + 3, 3), ESTEIO + "[axis=y]").encher((x, Y, 3), (x, Y + 2, 3), ESTEIO + "[axis=y]")
    p.encher((2, Y, 4), (14, Y + 2, 4), "air")
    for x in (1, 15):
        p.por(x, Y, 4, "dark_oak_fence")
    porta(p, 8, Y, 5, "north", c.porta), papel(p, 3, Y, 5, 3), papel(p, 11, Y, 5, 3), papel(p, 4, Y + 1, 15, 2, 1), papel(p, 10, Y + 1, 15, 2, 1), papel(p, 1, Y, 8, 2, 2, "z"), papel(p, 15, Y, 7, 2, 2, "z"), papel(p, 15, Y, 12, 2, 2, "z")
    p.encher((6, Y, 9), (6, Y + 2, 14), CAL).encher((6, Y, 11), (6, Y + 1, 11), "air")
    for x, z, k in ((2, 13, 0), (4, 13, 1), (8, 13, 2), (10, 13, 3)):
        cama(p, x, Y, z, "south", (c.pano, "white", "white", c.pano)[k])
    p.por(3, Y, 14, "barrel[facing=up]").por(3, Y + 1, 14, c.flores[0]).por(9, Y, 14, "barrel[facing=up]").por(9, Y + 1, 14, c.flores[1]).por(12, Y, 14, "bookshelf").por(12, Y + 1, 14, "potted_bamboo").por(2, Y, 6, "decorated_pot").por(2, Y, 9, "lectern[facing=south]").por(14, Y, 6, "barrel[facing=up]")
    p.encher((13, Y, 9), (13, Y, 12), "dark_oak_fence").por(13, Y, 8, "dark_oak_fence").por(14, Y, 8, "dark_oak_fence")
    comer_no_chao(p, E, 10, Y, 8, c.flores[2], (c.pano, "red")), tapete(p, 3, 10, 4, 11, Y, c.pano, "white")
    for x in (4, 10):
        luz(p, x, Y + 3, 10)
    p.encher((2, Y + 3, 10), (3, Y + 3, 10), ESTEIO + "[axis=x]").encher((5, Y + 3, 10), (9, Y + 3, 10), ESTEIO + "[axis=x]").encher((11, Y + 3, 10), (14, Y + 3, 10), ESTEIO + "[axis=x]")
    cobrir(p, E, 1, 3, 15, 15, Y + 3)
    # a rua: bancos de pano vermelho e a lanterna da casa
    p.encher((1, C, 0), (15, C, 2), E.pedra)
    for x in (2, 3, 6, 7):
        banco(p, x, y, 2, "north", "spruce")
    for x in (2, 6, 10, 14):
        p.por(x, y + 3, 3, E.luz + "[hanging=true]") if p.ver(x, y + 3, 3) in (None, ("minecraft:air", {})) else None
    p.por(9, y, 3, "barrel[facing=up]").por(9, y + 1, 3, c.flores[0]).por(13, y, 3, "barrel[facing=up]").por(14, y, 3, "barrel[facing=up]").por(13, y + 1, 3, "barrel[facing=up]")

    lampiao(p, E, 0, y, 0), lampiao(p, E, 16, y, 0), bambuzal_de(p, [(0, 12), (0, 13), (0, 15), (16, 14), (16, 15), (16, 11)], 7)
    varal(p, E, 4, y, 17, 6, ("white", "white", c.pano, "white")), musgar(p, 9, .5)
    p.marcar("ponto", 8, y, 0).marcar("ponto", 5, y, 1).marcar("ponto", 11, y, 1)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a torre de vigia de incêndio
def torre_de_vigia(c):
    """A torre dos bombeiros: quatro pernas que se fecham para o alto, a escada, o sino e o telhadinho; embaixo, os barris d'água e o galpão."""
    p, y = Peca(21, 28, 19), C + 1
    X, Z = 8, 9
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 10) / 10, (z - 9) / 9.4) < 1.02:
                p.por(x, C, z, E.rua if acaso(x, 0, z, 4) < .85 else E.pedra)
    p.encher((7, C, 0), (9, C, 5), E.pedra)
    perna = "stripped_spruce_log[axis=%s]"
    alicerce(p, E, X - 4, Z - 4, X - 4, Z - 4), alicerce(p, E, X + 4, Z - 4, X + 4, Z - 4), alicerce(p, E, X - 4, Z + 4, X - 4, Z + 4), alicerce(p, E, X + 4, Z + 4, X + 4, Z + 4)
    for r, de, ate in ((4, 0, 4), (3, 5, 9), (2, 10, 14)):
        for a in (-r, r):
            for b in (-r, r):
                p.encher((X + a, y + de, Z + b), (X + a, y + ate, Z + b), perna % "y")
                p.por(X + a, y + de, Z + b, "dark_oak_log[axis=y]")
        for h in {ate}:                                                         # a cinta que amarra as quatro pernas
            for k in (-r, r):
                p.encher((X - r + 1, y + h, Z + k), (X + r - 1, y + h, Z + k), ESTEIO + "[axis=x]").encher((X + k, y + h, Z - r + 1), (X + k, y + h, Z + r - 1), ESTEIO + "[axis=z]")
        for i in range(1, 2 * r):                                               # e a escora de través, uma para cada lado
            h = y + de + round(1 + (ate - de - 2) * i / (2 * r))
            for k, s in ((-r, 1), (r, -1)):
                if r != 4 or k != -r:
                    p.por(X + (i - r) * s, h, Z + k, "dark_oak_fence")
                p.por(X + k, h, Z + (i - r) * s, "dark_oak_fence")
    # o mastro do meio, com a escada de mão até o tablado
    p.encher((X, 0, Z), (X, C, Z), E.base).encher((X, y, Z), (X, y + 14, Z), "spruce_log[axis=y]").encher((X, y, Z - 1), (X, y + 15, Z - 1), "ladder[facing=north]")
    T = y + 15                                                                  # o piso do tablado
    for x in range(X - 3, X + 4):
        for z in range(Z - 3, Z + 4):
            if (x, z) != (X, Z - 1):
                p.por(x, T, z, TABUA)
            if abs(x - X) == 3 or abs(z - Z) == 3:
                p.por(x, T + 1, z, "dark_oak_fence")
    for a in (-2, 2):
        for b in (-2, 2):
            p.encher((X + a, T + 1, Z + b), (X + a, T + 3, Z + b), perna % "y")
    t = Telhado(E, TELHA)
    t.duas_aguas(X - 3, X + 3, Z - 3, Z + 3, T + 4, "btb", "btb"), t.oitao(p, (X - 2, X + 2), range(Z - 2, Z + 3), T + 4, TABUA), t.por(p)
    p.encher((X - 2, T + 4, Z), (X + 2, T + 4, Z), ESTEIO + "[axis=x]").por(X + 1, T + 3, Z, "bell[attachment=ceiling,facing=north]").por(X - 1, T + 3, Z, E.luz + "[hanging=true]")
    p.por(X + 2, T + 1, Z + 1, "barrel[facing=up]")
    galo(p, X, T + 6, Z, "baixo")
    # o galpão dos bombeiros: aberto na frente, com a pilha de barris, as escadas e os baldes
    alicerce(p, E, 14, 8, 19, 14), p.encher((15, C, 9), (18, C, 13), TERRA)
    enxaimel(p, E, 14, 8, 19, 14, y, 3, CAL, ESTEIO, (1, c.faixa), 5), p.encher((15, y, 8), (18, y + 1, 8), "air")
    cobrir(p, E, 14, 8, 19, 14, y + 3)
    for x in (15, 16, 17, 18):
        p.por(x, y, 13, "barrel[facing=up]")
    p.por(16, y + 1, 13, "barrel[facing=up]").por(17, y + 1, 13, "barrel[facing=up]").por(15, y, 11, "water_cauldron[level=3]").por(15, y, 10, "water_cauldron[level=3]").por(18, y, 11, "smithing_table").por(18, y, 10, "bookshelf")
    luz(p, 16, y + 3, 11), p.por(17, y + 3, 11, ESTEIO + "[axis=x]").por(15, y + 3, 11, ESTEIO + "[axis=x]").por(18, y + 3, 11, ESTEIO + "[axis=x]")
    for h in range(4):                                                          # a escada comprida, encostada do lado de fora
        p.por(13, y + h, 11, "ladder[facing=west]") if h < 3 else None
    for x, z, h in ((14, 4, 3), (15, 4, 2), (16, 4, 1), (14, 3, 1), (15, 3, 1)):   # a pirâmide de barris d'água da rua
        p.encher((x, y, z), (x, y + h - 1, z), "barrel[facing=up]")
    for x, z in ((1, 6), (2, 13)):
        cerejeira(p, x + 1, y, z, x + 4) if x == 2 else pinheiro(p, x + 1, y, z, 5)
    banco(p, 5, y, 3, "north", "spruce"), banco(p, 6, y, 3, "north", "spruce"), banco(p, 11, y, 3, "north", "spruce")
    ladrilho(p, 8, C, 2), lampiao(p, E, 6, y, 1), lampiao(p, E, 12, y, 6), musgar(p, 10)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 11, y, 6).marcar("ponto", 16, y, 7).marcar("ponto", 6, y, 7)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_do_laguinho(c):
    """O terreiro dos galetos: o poleiro debaixo da palha, o laguinho com pedras de passo e a cerejeira que faz sombra em tudo."""
    p, y = Peca(15, 14, 15), C + 1
    for x in range(15):
        for z in range(15):
            if math.hypot(x - 7, z - 5) < 5.4:
                p.por(x, C, z, E.roda if math.hypot(x - 7, z - 5) < 4.4 else E.aro)
    # a coberta de palha com o poleiro
    for x in (1, 7):
        for z in (9, 13):
            p.encher((x, y, z), (x, y + 2, z), "stripped_spruce_log[axis=y]")
    p.encher((2, C, 10), (6, C, 12), TERRA)
    t = Telhado(E, PALHA, PALHA)
    t.quatro_aguas(0, 8, 8, 14, y + 3, "bee"), t.por(p)
    poleiro(p, E, 4, y, 11, "north", 2)
    p.por(2, y, 12, "hay_block[axis=x]").por(6, y, 12, "hay_block[axis=z]").por(2, y, 10, "composter[level=5]").por(6, y, 10, "barrel[facing=up]").por(4, y + 3, 11, E.luz + "[hanging=true]")
    # o laguinho
    for x in range(9, 15):
        for z in range(8, 14):
            d = math.hypot((x - 11.2) / 2.5, (z - 10.8) / 2.5)
            if d < 1:
                p.por(x, C, z, "water").por(x, C - 1, z, "andesite")
            elif d < 1.5:
                p.por(x, C, z, sortear("andesite*2|mossy_cobblestone|polished_andesite", acaso(x, 0, z, 3)))
    p.por(11, C, 11, "polished_andesite").por(12, C, 10, "polished_andesite"), p.por(10, y, 12, "lily_pad").por(13, y, 11, "lily_pad")
    for x, z, planta in ((9, 13, "fern"), (14, 8, "azalea"), (13, 13, "bush")):
        p.por(x, C, z, MUSGO).por(x, y, z, planta)
    cerejeira(p, 12, y, 4, 7, 4)
    banco(p, 2, y, 4, "east", "spruce"), banco(p, 2, y, 5, "east", "spruce"), p.por(2, y, 6, "barrel[facing=up]").por(2, y + 1, 6, c.flores[0])
    p.encher((6, C, 0), (8, C, 1), E.rua), lampiao(p, E, 4, y, 1), bambuzal_de(p, [(0, 1), (1, 1), (0, 2), (0, 3)], 4)
    musgar(p, 11), ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 6, y, 7)
    return p.fechar()


def piquenique(c):
    """O piquenique das cerejeiras: as esteiras no chão, a caixa de comida aberta e pétala caindo em cima de todo mundo."""
    p, y = Peca(15, 14, 15), C + 1
    p.encher((6, C, 0), (8, C, 5), E.rua)
    for i, (x, z) in enumerate(((3, 4), (12, 5), (3, 12), (11, 12))):
        cerejeira(p, x, y, z, i + 2, 4 + i % 2)
    for x0, z0, cor in ((5, 7, "red"), (9, 8, "blue"), (6, 11, "white")):
        for x in range(x0, x0 + 3):
            for z in range(z0, z0 + 2):
                p.por(x, C, z, TATAME).por(x, y, z, cor + "_carpet")
        p.por(x0 + 1, y, z0, "spruce_slab[type=bottom]")
    p.por(6, y + 1, 7, "air").por(4, y, 8, "barrel[facing=up]").por(8, y, 10, "decorated_pot")
    for x, lado in ((4, "east"), (10, "west")):
        banco(p, x, y, 2, lado, "spruce"), banco(p, x, y, 3, lado, "spruce")
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 6), musgar(p, 12, .35), ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 8, y, 7)
    return p.fechar()


def bambuzal(c):
    """O bambuzal com a trilha de pedra que faz uma curva até o banco do fundo; o vento passa e tudo range."""
    p, y = Peca(15, 16, 15), C + 1
    trilha = {(x, z) for z in range(15) for x in range(15) if abs(x - (7 + 2.6 * math.sin(z / 14 * math.pi * 1.6))) < 1.3 and z < 13}
    for x, z in trilha:
        p.por(x, C, z, E.pedra if acaso(x, 0, z, 3) < .7 else MUSGO)
    for x in range(3, 8):
        for z in range(11, 14):
            trilha.add((x, z)), p.por(x, C, z, E.pedra)
    livre = {(x + a, z + b) for x, z in trilha for a in (-1, 0, 1) for b in (-1, 0, 1)}
    banco(p, 4, y, 14, "north", "spruce"), banco(p, 5, y, 14, "north", "spruce"), p.por(3, y, 14, "andesite_wall").por(3, y + 1, 14, E.luz)
    lugares = [(x, z) for x in range(15) for z in range(1, 15) if (x, z) not in livre and acaso(x, 0, z, 8) < .46 and p.ver(x, y, z) is None]
    for x, z in lugares:
        p.por(x, C, z, MUSGO if acaso(x, 3, z, 4) < .4 else "grass_block")
    bambuzal_de(p, lugares, 6, 6, 11)
    p.por(9, y, 5, "andesite").por(3, y, 9, "mossy_cobblestone") if p.ver(3, y, 9) is None else None
    lampiao(p, E, 5, y, 0), musgar(p, 13, .4), ladrilho(p, 7, C, 1)
    p.marcar("ponto", 9, y, 4).marcar("ponto", 5, y, 12)
    return p.fechar()


def banho_da_rua(c):
    """O banho público da rua: água quente, vapor saindo pela chaminé e a tina de ervas de quem cura cansaço."""
    p, y = Peca(13, 14, 16), C + 1
    alicerce(p, E, 1, 4, 11, 14)
    enxaimel(p, E, 1, 4, 11, 14, y, 4, CAL, ESTEIO, (1, c.faixa), 5)
    p.encher((2, C, 5), (10, C, 7), "spruce_planks").encher((2, C, 8), (10, C, 13), "polished_andesite")
    # a frente, com a banca de quem cura e dois panos: um para cada lado
    p.encher((1, C, 1), (11, C, 3), "spruce_planks"), porta_de_casa(p, c, 8, 4, gente=0, pano=False), cortina(p, 7, 9, y + 2, 3, "north", c.pano, "white", ("stripe_middle", "circle"))
    p.encher((2, y, 4), (5, y + 2, 4), RIPA)
    beiral(p, 0, 12, 1, 3, y + 3)
    for x in (1, 11):
        p.encher((x, y, 1), (x, y + 2, 1), ESTEIO + "[axis=y]")
    banca(p, "benzedeira", 3, y, 2)
    p.por(2, y, 2, "spruce_slab[type=top]").por(2, y + 1, 2, "potted_fern").por(4, y, 2, "spruce_slab[type=top]").por(4, y + 1, 2, "potted_azalea_bush")
    banco(p, 10, y, 3, "north", "spruce")
    # dentro: onde se deixa a roupa e, atrás do biombo, a tina grande
    for x in (2, 3, 4, 5):
        p.por(x, y, 5, "barrel[facing=south]")
    prateleira(p, E, 10, y + 2, 6, "west", "white_wool", "bowl", "white_wool"), p.por(10, y, 5, "decorated_pot").por(10, y, 6, "white_wool").por(2, y, 7, "bookshelf")
    p.encher((2, y, 8), (10, y + 2, 8), PAPEL).encher((7, y, 8), (8, y + 1, 8), "air").por(7, y + 2, 8, ESTEIO + "[axis=x]").por(8, y + 2, 8, ESTEIO + "[axis=x]")
    for x in range(2, 9):
        for z in range(11, 14):
            p.por(x, C, z, "water").por(x, C - 1, z, "polished_andesite")
    p.encher((2, y, 10), (6, y, 10), "spruce_slab[type=bottom]").por(9, y, 11, "water_cauldron[level=3]").por(10, y, 13, "water_cauldron[level=3]").por(10, y, 12, "barrel[facing=up]").por(10, y + 1, 12, "flower_pot").por(9, y, 13, "azalea_leaves[persistent=true]")
    p.encher((2, y + 1, 14), (10, y + 2, 14), "light_blue_terracotta").encher((5, y + 1, 14), (7, y + 1, 14), "white_terracotta").por(6, y + 2, 14, "white_terracotta")      # a onda e a espuma pintadas na parede do fundo
    luz(p, 4, y + 4, 9), luz(p, 8, y + 4, 9), p.encher((5, y + 4, 9), (7, y + 4, 9), ESTEIO + "[axis=x]").encher((2, y + 4, 9), (3, y + 4, 9), ESTEIO + "[axis=x]").encher((9, y + 4, 9), (10, y + 4, 9), ESTEIO + "[axis=x]")
    luz(p, 6, y + 4, 6), cobrir(p, E, 1, 4, 11, 14, y + 4)
    p.encher((1, y + 2, 10), (1, y + 2, 12), PAPEL).encher((11, y + 2, 8), (11, y + 2, 10), PAPEL).por(6, y + 3, 9, "lantern[hanging=true]")      # o vapor sai pelas janelas do alto, e a lanterna fica acesa de dia
    chamine(p, E, 11, 12, 0, y + 8, "bricks"), lenha(p, 12, 9, 12, 11, y, 2, "spruce_log", "z")
    p.encher((7, C, 0), (9, C, 0), E.pedra), lampiao(p, E, 12, y, 0), p.por(0, y, 2, "azalea")
    musgar(p, 14, .5)
    p.marcar("ponto", 6, y, 1)
    return p.fechar()


def armacao_subindo(c):
    """A pracinha da obra: a armação de madeira que se encaixa sem prego, metade do telhado no lugar e as tábuas empilhadas."""
    p, y = Peca(17, 15, 17), C + 1
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 2 <= z <= 15 and acaso(x, 0, z, 5) < .9:
                p.por(x, C, z, E.rua)
    alicerce(p, E, 4, 7, 12, 13), p.encher((5, C, 8), (11, C, 12), "spruce_planks")
    for x in (4, 8, 12):                                                        # os esteios, as travessas e as tesouras
        for z in (7, 10, 13):
            if (x, z) != (8, 10):
                p.encher((x, y, z), (x, y + 3, z), "spruce_log[axis=y]"), servico(p, "obra", x, y, z)
        p.encher((x, y + 4, 7), (x, y + 4, 13), "stripped_spruce_log[axis=z]")
    for z in (7, 13):
        p.encher((4, y + 4, z), (12, y + 4, z), "stripped_spruce_log[axis=x]")
    t = Telhado(E, TELHA)
    t.duas_aguas(3, 13, 6, 14, y + 5, "btbt", "btbt")
    t.c = {q: v for q, v in t.c.items() if q[0] <= 6}                           # só a primeira ponta já tem telha
    t.oitao(p, (4,), range(7, 14), y + 5, TABUA), t.por(p, [(x, z) for x in range(4, 7) for z in (7, 13)])
    for x in (8, 12):
        for i in range(4):
            for z in (6 + i, 14 - i):
                p.por(x, y + 5 + i // 2, z, "spruce_slab[type=%s]" % ("top" if i % 2 else "bottom"))
        p.por(x, y + 6, 10, "stripped_spruce_log[axis=x]")
    p.encher((7, y + 6, 10), (12, y + 6, 10), "stripped_spruce_log[axis=x]").encher((4, y, 8), (4, y + 1, 12), TABUA).encher((5, y, 13), (7, y + 1, 13), TABUA)
    for z in (8, 9, 11, 12):
        servico(p, "obra", 4, y, z)
    for x, z in ((13, 9), (10, 6)):
        p.encher((x, y, z), (x, y + 2, z), "scaffolding[distance=0,bottom=false]")
    # a madeira, a bancada e quem olha
    lenha(p, 1, 9, 2, 12, y, 2, "spruce_log", "z"), servico(p, "lenha", 2, y, 9), servico(p, "lenha", 2, y, 11)
    p.encher((14, y, 12), (15, y, 14), "spruce_slab[type=double]").encher((14, y + 1, 13), (15, y + 1, 14), "spruce_slab[type=bottom]").por(14, y, 9, "crafting_table").por(15, y, 9, "stonecutter[facing=west]").por(15, y, 10, "barrel[facing=up]")
    p.encher((7, y, 15), (9, y, 15), "deepslate_tile_slab[type=double]").encher((7, y + 1, 15), (8, y + 1, 15), "deepslate_tile_slab[type=bottom]")
    for x, lado in ((4, "south"), (5, "south"), (11, "south"), (12, "south")):
        banco(p, x, y, 2, lado, "spruce")
    banco(p, 1, y, 5, "east", "spruce"), banco(p, 1, y, 6, "east", "spruce"), banco(p, 15, y, 5, "west", "spruce"), banco(p, 15, y, 6, "west", "spruce")
    cerejeira(p, 2, y, 3, 6), pinheiro(p, 14, y, 3, 4)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.rua), musgar(p, 15), ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 5, y, 5).marcar("ponto", 9, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casa_de_cha(c):
    """A casinha de chá: um cômodo de esteira, o fogo com o tacho, a janela redonda e o telhado de palha."""
    p, y = Peca(9, 11, 9), C + 1
    alicerce(p, E, 1, 1, 7, 7), p.encher((2, C, 2), (6, C, 6), TATAME)
    enxaimel(p, E, 1, 1, 7, 7, y, 3, CAL, ESTEIO, (1, c.faixa), 6)
    porta(p, 3, y, 1, "north", c.porta), papel(p, 5, y, 1, 1, 2)
    p.por(7, y + 1, 4, PAPEL).por(1, y + 1, 4, PAPEL)
    t = Telhado(E, PALHA, PALHA)
    t.quatro_aguas(0, 8, 0, 8, y + 2, "beee"), t.por(p, [(x, z) for x in range(1, 8) for z in range(1, 8) if x in (1, 7) or z in (1, 7)])
    p.por(5, C, 4, "campfire[lit=true,signal_fire=false]").por(5, y, 4, "cauldron").encher((5, y + 1, 4), (5, y + 3, 4), "iron_chain[axis=y]")
    p.por(4, y, 3, c.pano + "_carpet").por(4, y, 5, c.pano + "_carpet").por(6, y, 6, "barrel[facing=up]").por(6, y + 1, 6, c.flores[0]).por(5, y, 6, "bookshelf").por(6, y, 2, "decorated_pot")
    cama(p, 2, y, 5, "south", c.pano)
    return p


def torrinha_do_sino(c):
    """A torre de vigia da base: quatro pernas, escada de mão, o sino e uma lanterna que se vê de longe."""
    p, y = Peca(7, 18, 7), C + 1
    for a in (1, 5):
        for b in (1, 5):
            p.encher((a, C, b), (a, C, b), E.base).encher((a, y, b), (a, y + 7, b), "spruce_log[axis=y]").encher((a, y + 9, b), (a, y + 10, b), "stripped_spruce_log[axis=y]")
    for h in (3, 7):
        p.encher((2, y + h, 1), (4, y + h, 1), ESTEIO + "[axis=x]").encher((2, y + h, 5), (4, y + h, 5), ESTEIO + "[axis=x]").encher((1, y + h, 2), (1, y + h, 4), ESTEIO + "[axis=z]").encher((5, y + h, 2), (5, y + h, 4), ESTEIO + "[axis=z]")
    p.encher((3, C, 4), (3, C, 4), E.base).encher((3, y, 4), (3, y + 7, 4), "spruce_log[axis=y]").encher((3, y, 3), (3, y + 8, 3), "ladder[facing=north]")
    for x in range(1, 6):
        for z in range(1, 6):
            if (x, z) != (3, 3):
                p.por(x, y + 8, z, TABUA)
            if (x in (1, 5) or z in (1, 5)) and not (x in (1, 5) and z in (1, 5)):
                p.por(x, y + 9, z, "dark_oak_fence")
    t = Telhado(E, TELHA)
    t.duas_aguas(0, 6, 0, 6, y + 11, "btb", "btb"), t.oitao(p, (1, 5), range(1, 6), y + 11, TABUA), t.por(p)
    p.encher((1, y + 11, 3), (5, y + 11, 3), ESTEIO + "[axis=x]").por(2, y + 10, 3, "bell[attachment=ceiling,facing=north]").por(4, y + 10, 3, "lantern[hanging=true]").por(4, y + 9, 4, "barrel[facing=up]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:cherry_grove", "minecraft:forest", "minecraft:flower_forest")
CASAS = dict(casa_loja=casa_loja, casa_de_roca=casa_de_roca, casa_de_telhado_alto=casa_de_telhado_alto, deposito_com_quarto=deposito_com_quarto)
GRANDES = dict(estalagem=estalagem, fila_de_casinhas=fila_de_casinhas)
MARCO = torre_de_vigia
TERREIRO = terreiro_do_laguinho
VERDES = dict(piquenique=piquenique, bambuzal=bambuzal)
BENZEDEIRA = banho_da_rua
PRACINHA = armacao_subindo
PLANTAS = dict(casa_de_cha=casa_de_cha, torrinha_do_sino=torrinha_do_sino)
