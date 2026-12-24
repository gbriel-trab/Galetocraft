"""As barracas dos ofícios: cinco de frente por quatro de fundo, em pé no chão do largo. Servem para qualquer estilo.

A frente é o norte. O balcão (galetocraft:banca) fica no meio, em z = 1, e quem vende fica atrás dele, em (2, 0, 2). O estilo diz a
armação e a cobertura; aqui está o que cada ofício põe à mostra. Nada que valha muito: é tudo bloco comum que alguém pode levar.
"""
from .kit import *
from .pecas import Peca

VENDEDOR = (2, 0, 2)
# o que fica nos lugares da barraca: c1 e c3 são os balcões dos lados, t1 e t3 o que vai em cima deles, f0..f4 a fileira do fundo
# (em pé, de baixo para cima), l e r o que fica encostado do lado de fora
MERCADORIAS = {
    "bodega": dict(c1="barrel[facing=up]", c3="barrel[facing=north]", t1="potted_fern", t3="candle[candles=3,lit=false]", f1=("barrel[facing=north]", "spruce_shelf[facing=north]"),
                   f2=("composter[level=7]",), f3=("barrel[facing=up]", "barrel[facing=north]"), l="decorated_pot", r="barrel[facing=up]"),
    "quitutes": dict(c1="spruce_slab[type=top]", c3="spruce_slab[type=top]", t1="cake", t3="cake[bites=2]", f1=("smoker[facing=north,lit=true]",), f2=("barrel[facing=up]", "potted_dandelion"),
                     f3=("water_cauldron[level=3]",), l="pumpkin", r="melon"),
    "racao": dict(c1="hay_block[axis=x]", c3="composter[level=8]", t1="", t3="", f1=("hay_block[axis=z]", "hay_block[axis=x]"), f2=("barrel[facing=up]",), f3=("hay_block[axis=x]", "hay_block[axis=z]"),
                  l="composter[level=5]", r="hay_block[axis=y]"),
    "ferraria": dict(c1="smithing_table", c3="damaged_anvil[facing=east]", t1="", t3="", f1=("blast_furnace[facing=north,lit=true]", "iron_bars"), f2=("water_cauldron[level=3]",),
                     f3=("grindstone[face=floor,facing=north]",), l="cobblestone", r="barrel[facing=up]"),
    "raizes": dict(c1="moss_block", c3="moss_block", t1="potted_azalea_bush", t3="potted_flowering_azalea_bush", f1=("barrel[facing=up]", "potted_fern"), f2=("water_cauldron[level=2]",),
                   f3=("barrel[facing=up]", "potted_lily_of_the_valley"), l="azalea", r="flowering_azalea", pendura=("hanging_roots", "hanging_roots")),
    "armarinho": dict(c1="light_blue_wool", c3="yellow_wool", t1="white_carpet", t3="pink_carpet", f1=("red_wool", "white_wool"), f2=("loom[facing=north]",), f3=("lime_wool", "orange_wool"),
                      l="magenta_wool", r="cyan_wool"),
    "olaria": dict(c1="terracotta", c3="terracotta", t1="flower_pot", t3="decorated_pot", f1=("decorated_pot", ""), f2=("brown_glazed_terracotta", "flower_pot"), f3=("orange_terracotta", "decorated_pot"),
                   l="decorated_pot", r="mud_bricks"),
    "barbearia": dict(c1="smooth_quartz_slab[type=top]", c3="smooth_quartz_slab[type=top]", t1="potted_blue_orchid", t3="candle[candles=2,lit=false]", f1=("smooth_quartz", "light_gray_stained_glass_pane"),
                      f2=("barrel[facing=up]",), f3=("smooth_quartz", "light_gray_stained_glass_pane"), l="mangrove_stairs[facing=west]", r="mangrove_stairs[facing=east]", poste=("red_wool", "white_wool", "blue_wool")),
    "cordel": dict(c1="bookshelf", c3="bookshelf", t1="", t3="potted_red_tulip", f1=("bookshelf", "bookshelf"), f2=("lectern[facing=north]",), f3=("bookshelf", "bookshelf"),
                   l="note_block", r="barrel[facing=up]", pendura=("birch_hanging_sign[rotation=8]", "cherry_hanging_sign[rotation=8]")),
    "garimpo": dict(c1="stonecutter[facing=north]", c3="smooth_stone", t1="", t3="amethyst_cluster[facing=up]", f1=("raw_copper_block", "calcite"), f2=("gravel",), f3=("amethyst_block", "small_amethyst_bud[facing=up]"),
                    l="raw_copper_block", r="water_cauldron[level=1]"),
    "botequim": dict(c1="spruce_planks", c3="spruce_planks", t1="candle[candles=4,lit=true]", t3="potted_poppy", f1=("barrel[facing=north]", "barrel[facing=north]"), f2=("smoker[facing=north,lit=true]",),
                     f3=("barrel[facing=north]", "barrel[facing=north]"), l="spruce_stairs[facing=west]", r="spruce_stairs[facing=east]"),
}
OFICIOS = tuple(MERCADORIAS)


def _mercadoria(p, oficio, fundo=3):
    m = MERCADORIAS[oficio]
    for x, k in ((1, "c1"), (3, "c3")):
        p.por(x, 0, 1, m[k])
        if m["t" + k[1]]:
            p.por(x, 1, 1, m["t" + k[1]])
    for x, k in ((1, "f1"), (2, "f2"), (3, "f3")):
        for h, b in enumerate(m[k]):
            if b:
                p.por(x, h, fundo, b)
    p.por(0, 0, 2, m["l"]).por(4, 0, 2, m["r"])


def _balcao(p, oficio):
    banca(p, oficio, 2, 0, 1)
    p.por(*VENDEDOR, "air").por(2, 1, 2, "air").por(2, 1, 1, "air")


def toldo(e, oficio, cor, claro="smooth_quartz"):
    """Barraca de pano listrado, que cai para a frente. cor: a família da lista escura (mangrove, warped, bamboo...)."""
    p = Peca(5, 5, 4)
    m = MERCADORIAS[oficio]
    _mercadoria(p, oficio)
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.cerca)
    if "poste" in m:
        for h, b in enumerate(m["poste"]):
            p.por(0, h, 0, b)
    for x in range(5):
        f = Telha(cor if x % 2 == 0 else claro)
        p.por(x, 2, 0, f.laje("top")) if False else None
        p.por(x, 3, 0, f.laje("bottom")).por(x, 3, 1, f.laje("top")).por(x, 4, 2, f.laje("bottom")).por(x, 4, 3, f.laje("bottom"))
    p.por(0, 3, 3, e.cerca).por(4, 3, 3, e.cerca).por(0, 3, 2, e.cerca).por(4, 3, 2, e.cerca)
    for x in (1, 2, 3):
        p.por(x, 3, 3, e.cerca)
    for x, b in zip((1, 3), m.get("pendura", ())):
        p.por(x, 2, 0 if "sign" in b else 1, b)
    p.por(2, 3, 2, e.luz + "[hanging=true]")
    _balcao(p, oficio)
    return p


def quiosque(e, oficio, faixa, telha=None):
    """Quiosque de alvenaria: mureta caiada com faixa de cor, esteios de tora e telhadinho de quatro águas."""
    p = Peca(5, 6, 4)
    m = MERCADORIAS[oficio]
    _mercadoria(p, oficio)
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.esteio)
    if "poste" in m:
        for h, b in enumerate(m["poste"]):
            p.por(0, h, 0, b)
    for x, b in zip((1, 3), m.get("pendura", ())):
        p.por(x, 2, 0 if "sign" in b else 1, b)
    t = Telhado(e, telha)
    t.duas_aguas(0, 4, 0, 3, 3, "bt"[0:1] + "", "bt") if False else None
    for x in range(5):
        for z, y, tipo in ((0, 3, "bottom"), (3, 3, "bottom")):
            p.por(x, y, z, (telha or e.telha).laje(tipo))
        p.por(x, 3, 1, (telha or e.telha).escada("south")).por(x, 3, 2, (telha or e.telha).escada("north"))
        p.por(x, 4, 1, e.cumeeira.laje("bottom")).por(x, 4, 2, e.cumeeira.laje("bottom"))
    p.por(2, 2, 2, e.luz + "[hanging=true]")
    _balcao(p, oficio)
    return p
