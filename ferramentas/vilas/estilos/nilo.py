"""O Nilo antigo: a vila de quem trabalhava, há uns 3.300 anos. Casas de barro caiadas, de terraço, com toldo listrado, horta regada e silos.

Ficam de fora a pirâmide, a tumba, o faraó, o templo, os deuses e qualquer hieróglifo: aqui mora padeira, tecelã, oleiro e barqueira.
A pesquisa e os endereços dela estão na documentação do povo.
"""
from ..formas import coluna, cupula, parede_redonda, portico, terraco
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..partes import canal, jarros, picota, sombra, subida, tear_no_chao, tijolos_no_sol, vara_deitada
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada, tanque
from .. import barracas

C = CHAO
CAL, BARRO, ESTEIRA = "calcite", mistura("packed_mud*4|mud_bricks"), "bamboo_mosaic"
PE = mistura("mud_bricks*3|packed_mud")
LODO = "moss_block"                                                             # a terra preta e molhada onde tudo nasce
LISTRA = dict(light_blue="warped", red="mangrove", yellow="bamboo", green="waxed_oxidized_cut_copper")


# ------------------------------------------------------------------ partes
def friso(cor, k=0):
    """A barra pintada debaixo do terraço: um quadrinho de cor, um de cal."""
    return lambda x, y, z: cor if (x + z + k) % 2 else CAL


def caixa(p, c, x0, z0, x1, z1, y=C + 1, alto=4, pano=CAL, pe=True, barra=True):
    """Um cômodo de barro: pé sem cal, parede e, no alto, a barra pintada. Por dentro fica ar."""
    alicerce(p, E, x0, z0, x1, z1, y - 1)
    p.encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), E.piso).encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), pano)
    if pe:
        p.paredes((x0, y, z0), (x1, y, z1), PE)
    if barra:
        p.paredes((x0, y + alto - 1, z0), (x1, y + alto - 1, z1), friso(c.faixa, x0 + z0 + 1))


def teto(p, x0, z0, x1, z1, y, vaos=(), pano=CAL):
    """O terraço: piso de barro, mureta com capa e um bico em cada quina."""
    terraco(p, E, x0, z0, x1, z1, y, "packed_mud", pano, "mud_brick", vaos)
    for x in (x0, x1):
        for z in (z0, z1):
            p.por(x, y + 2, z, pano).por(x, y + 3, z, "mud_brick_slab[type=bottom]")
    p.limpar((x0, y + 1, z0), (x1, y + 4, z1))


def pega_vento(p, x, y, z, n=2):
    """O telhadinho inclinado que pega a brisa do norte e a manda para dentro de casa."""
    for i in range(n):
        for d in (-1, 0, 1):
            h = n - 1 - i
            if h:
                p.encher((x + d, y, z + i), (x + d, y + h - 1, z + i), CAL)
            p.por(x + d, y + h, z + i, "mud_brick_stairs[facing=north]")
    p.encher((x, y, z), (x, y + n - 2, z), "acacia_trapdoor[facing=south,open=true]")


def entrada(p, c, x, z, lado="north", y=C + 1, gente=1, porta_=0):
    """A porta com o batente pintado e a verga de madeira."""
    a, b = PASSO[horario(lado)]
    for k in (-1, 1):
        p.encher((x + a * k, y, z + b * k), (x + a * k, y + 1, z + b * k), c.faixa)
    p.encher((x - a, y + 2, z - b), (x + a, y + 2, z + b), "stripped_jungle_log[axis=%s]" % ("x" if a else "z"))
    porta(p, x, y, z, lado, c.porta)
    d = PASSO[lado]
    capacho(p, x + d[0], y, z + d[1], lado, gente, porta_)


def grade(p, x, y, z, lado, larg=1):
    """Janela alta e pequena, de ripas em pé: entra luz, não entra sol."""
    a, b = PASSO[horario(lado)]
    for i in range(larg):
        p.por(x + abs(a) * i, y, z + abs(b) * i, "acacia_fence")


def vao(p, x, z, y=C + 1):
    p.encher((x, y, z), (x, y + 1, z), "air")


def claraboia(p, *onde, y=C + 5):
    """Furo de luz no teto, com uma grade em que se pisa: sala de janela pequena não pode ser escura."""
    for x, z in onde:
        p.por(x, y, z, "acacia_trapdoor[facing=north,half=top,open=false]")


def ovo(p, c, cx, cz, r, alto, banda=2, jeito="alta", y=C + 1, piso=None):
    """Silo em forma de ovo: pé de barro, casca de cal, a barra pintada e a tampinha. Devolve (lugares de dentro, altura livre em cima)."""
    dentro = parede_redonda(p, E, cx, cz, r, y, alto, "smooth_quartz", {0: PE, banda: c.faixa}, piso=piso)
    return dentro, cupula(p, cx, cz, y + alto, r, Telha("smooth_quartz"), jeito, "mud_brick_slab[type=bottom]")


def tamareira(p, x, y, z, alto=8, s=0):
    """Pé de tâmara: tronco riscado, folhas que caem em volta e os cachos de fruta embaixo delas."""
    p.encher((x, y, z), (x, y + alto - 1, z), "jungle_log[axis=y]")
    t, copa = y + alto, "jungle_leaves[persistent=true]"
    ramos = [(0, 0, 0), (0, 1, 0)] + [(dx * n, h, dz * n) for dx, dz in PASSO.values() for n, h in ((1, 0), (1, 1), (2, 1), (3, 0), (4, -1))]
    ramos += [(dx * n, h, dz * n) for dx in (-1, 1) for dz in (-1, 1) for n, h in ((1, 1), (2, 0), (3, -1))]
    ramos += [(dx * a, h, dz * b) for dx in (-1, 1) for dz in (-1, 1) for a, b, h in ((1, 2, 0), (2, 1, 0))]
    for dx, h, dz in ramos:
        if p.dentro(x + dx, t + h, z + dz) and p.ver(x + dx, t + h, z + dz) is None and not p.na_roda(x + dx, z + dz):
            p.por(x + dx, t + h, z + dz, copa)
    for lado, (dx, dz) in PASSO.items():
        if acaso(x + dx, y, z + dz, s) < .8 and p.dentro(x + dx, t - 1, z + dz) and p.ver(x + dx, t - 1, z + dz) is None:
            p.por(x + dx, t - 1, z + dz, "cocoa[age=2,facing=%s]" % OPOSTO[lado])


def figueira(p, x, y, z, s=5):
    """A figueira de copa larga e redonda, plantada onde se quer sombra."""
    p.encher((x, y, z), (x, y + 2, z), "stripped_oak_wood")
    for dx, dz in ((1, 0), (-1, 0)):
        p.por(x + dx, y + 2, z + dz, "oak_wood[axis=x]")
    bola(p, x, y + 4, z, 3, 1.9, 3, "oak_leaves[persistent=true]", s, .2), bola(p, x + 1, y + 5, z, 1.8, 1.2, 1.8, "mangrove_leaves[persistent=true]", s + 1, .3)


def papiro(p, x, y, z, s=0):
    """Touceira de papiro em pé dentro de um jarro grande, na entrada."""
    p.por(x, y - 1, z, LODO).por(x, y, z, "bamboo[age=1,leaves=none,stage=1]")


def tenda(e, oficio):
    """A banca do Nilo: quatro colunas finas de madeira pintada e uma esteira por cima, com a franja na cor do ofício."""
    p, cor = Peca(5, 5, 4), FEIRA[oficio]
    barracas.mercadoria(p, e, oficio)
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 1, z), "stripped_mangrove_log[axis=y]" if z == 0 else e.cerca).por(x, 2, z, "smooth_sandstone" if z == 0 else e.cerca)
    for x in range(5):
        p.por(x, 3, 0, "%s_slab[type=bottom]" % (cor if x % 2 == 0 else "smooth_quartz"))
        for z in (1, 2, 3):
            p.por(x, 3, z, "bamboo_mosaic_slab[type=top]")
    p.encher((0, 4, 3), (4, 4, 3), cor + "_slab[type=bottom]").por(2, 2, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


FEIRA = dict(bodega="warped", quitutes="bamboo", racao="acacia", ferraria="dark_oak", raizes="waxed_oxidized_cut_copper", armarinho="warped", olaria="mangrove", barbearia="cherry", cordel="mangrove",
    garimpo="waxed_oxidized_cut_copper", botequim="acacia")
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", c3="composter[level=7]", t1="=cod,bowl,salmon", t3="", f1=("barrel[facing=north]", "=dried_kelp,cod,dried_kelp"), f2=("barrel[facing=up]",), f3=("decorated_pot",), l="decorated_pot"),
    quitutes=dict(c1="smooth_sandstone_slab[type=top]", c3="smooth_sandstone_slab[type=top]", t1="=galetocraft:bolo_de_junca,bread,galetocraft:bolo_de_junca", t3="potted_dandelion",
        f1=("smoker[facing=north,lit=true]", "=bread,,bread"), l="decorated_pot", r="hay_block[axis=x]"),
    ferraria=dict(c1="crafting_table", c3="fletching_table", f1=("acacia_door[facing=south,half=lower,hinge=left,open=false]", "acacia_door[facing=south,half=upper,hinge=left,open=false]"), f2=("smithing_table",),
        f3=("stripped_jungle_log[axis=x]", "stripped_acacia_log[axis=x]"), l="stripped_jungle_log[axis=z]", r="barrel[facing=up]"),
    raizes=dict(t1="potted_blue_orchid", t3="potted_cornflower", f1=("barrel[facing=up]", "=honey_bottle,glass_bottle,honey_bottle"), f3=("barrel[facing=up]", "potted_poppy"), l="decorated_pot", r="fern", pendura=()),
    armarinho=dict(c1="white_wool", c3="white_wool", t1="white_carpet", t3="light_blue_carpet", f1=("white_wool", "white_wool"), f3=("white_wool", "yellow_wool"), l="white_wool", r="bamboo_mosaic"),
    olaria=dict(f2=("packed_mud", "decorated_pot"), f3=("terracotta", "decorated_pot"), r="packed_mud"),
    barbearia=dict(c1="smooth_sandstone_slab[type=top]", c3="smooth_sandstone_slab[type=top]", poste=(), f1=("smooth_quartz", "=black_wool,brown_wool,black_wool"), f3=("smooth_quartz", "=brown_wool,black_wool,brown_wool"),
        l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"),
    cordel=dict(c1="smooth_sandstone", c3="smooth_sandstone", t1="=paper,feather,paper", t3="candle[candles=2,lit=false]", f1=("bookshelf", "=paper,paper,paper"), l="decorated_pot", pendura=()),
    garimpo=dict(c3="smooth_sandstone", t3="light_blue_candle[candles=3,lit=false]", f1=("light_blue_glazed_terracotta", "=light_blue_dye,yellow_dye,red_dye"), f3=("yellow_glazed_terracotta", "potted_blue_orchid"), l="light_blue_terracotta",
        r="decorated_pot"),
    botequim=dict(c1="smooth_sandstone", c3="smooth_sandstone", t1="=bowl,bowl,bowl", t3="potted_cornflower", f1=("decorated_pot",), f3=("decorated_pot",), l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"))


_LISA = mistura("smooth_sandstone*4|sandstone|cut_sandstone")


def _lotus(x, z, d):
    """Praça da cidade: a flor da água aberta em volta da roda, dezesseis pétalas de pedra pintada."""
    if not 9.8 < d < 15.4:
        return _LISA(x, 0, z)
    volta = math.atan2(z, x) / (2 * math.pi) * 16
    meio, s = abs(volta - round(volta)), (d - 9.8) / 5.4                        # 0 perto da roda, 1 na ponta
    larg = .47 * (1 - s ** 2.2)
    if meio < larg * .55:
        return "waxed_oxidized_cut_copper"
    if meio < larg + .02:
        return "white_terracotta"
    return "red_terracotta" if d < 11.4 else _LISA(x, 0, z)


def nilometro(p, e, x, y, z):
    """A fonte da cidade: o tanque com a coluna riscada em que se lê a altura do rio, entre folhas de lótus."""
    tanque(p, x, y, z, "smooth_sandstone")
    p.encher((x, y, z), (x, y + 4, z), "smooth_sandstone")
    for h in range(5):                                                          # os riscos da medida
        p.por(x, y + h, z, "light_blue_concrete" if h % 2 == 0 else "smooth_quartz")
    p.por(x, y + 5, z, "cut_sandstone").por(x, y + 6, z, "chiseled_sandstone")
    galo(p, x, y + 7, z)
    for dx, dz in ((2, 1), (-2, 0), (-1, 2), (1, -2), (0, 1)):
        p.por(x + dx, y + 1, z + dz, "lily_pad")
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        p.por(x + dx * 3, y, z + dz * 3, "smooth_sandstone").por(x + dx * 3, y + 1, z + dz * 3, "potted_blue_orchid")


def galo(p, x, y, z):
    """O galo do telhado, em cima de um bloco inteiro."""
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


def treno(p, e, x, y, z):
    """No largo do sítio descansa o trenó de puxar carga na areia, com os jarros amarrados."""
    p.encher((x - 1, y, z - 1), (x + 2, y, z - 1), "jungle_slab[type=bottom]").encher((x - 1, y, z + 1), (x + 2, y, z + 1), "jungle_slab[type=bottom]").encher((x - 1, y, z), (x + 2, y, z), "jungle_planks")
    p.por(x + 3, y, z - 1, "jungle_stairs[facing=west]").por(x + 3, y, z + 1, "jungle_stairs[facing=west]").por(x - 1, y + 1, z, "decorated_pot").por(x, y + 1, z, "barrel[facing=up]").por(x + 1, y + 1, z, "decorated_pot")


def porteira(e, calcada=False):
    """Dois pilares de barro caiado, a trave com a esteira enrolada e, de cada lado, um silo pequeno e uma fila de tamareiras."""
    T, c = 7, e.cores[0]
    p = chao_da_entrada(e, calcada)
    for x in (4, 12):
        p.encher((x, 0, T), (x, C, T + 1), e.base).encher((x, C + 1, T), (x, C + 1, T + 1), PE).encher((x, C + 2, T), (x, C + 4, T + 1), CAL).encher((x, C + 5, T), (x, C + 5, T + 1), c.faixa)
        p.encher((x, C + 6, T), (x, C + 6, T + 1), "mud_brick_slab[type=bottom]")
    p.encher((3, C + 6, T), (13, C + 6, T), "stripped_jungle_log[axis=x]").encher((5, C + 7, T), (11, C + 7, T), "bamboo_block[axis=x]")
    for x in (3, 13):
        p.por(x, C + 7, T, "mud_brick_slab[type=bottom]")
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T, e.luz + "[hanging=true]")
    for x0, d in ((2, -1), (14, 1)):                                            # o muro desce para os lados
        for i, h in enumerate((3, 2)):
            x = x0 + d * i - (d if i else 0) + (d if i else 0)
            p.encher((x, 0, T), (x, C, T), e.base).encher((x, C + 1, T), (x, C + h, T), CAL).por(x, C + 1, T, PE).por(x, C + h + 1, T, "mud_brick_slab[type=bottom]")
    for x in (2, 14):
        ovo(p, e.cores[1 if x == 2 else 2], x, 11, 1.5, 2, 1)
    for x in (2, 14):
        tamareira(p, x, C + 1, 3, 7 + x % 3, x)
    jarros(p, C + 1, (4, 5), (12, 5), (5, 10))
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    secos(p, 16, .3)
    return saida_da_entrada(p, e)


def secos(p, s, cheio=.35, y=C + 1):
    """O capim seco da beira do deserto onde o lote não pôs nada."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "sand").por(x, y, z, sortear("short_dry_grass*6|tall_dry_grass*2|dead_bush", acaso(x, y, z, s + 9)))


def horta(p, x0, z0, x1, z1, fileiras, y=C, agua=None):
    """Um quadrado de horta: terra molhada com a beirinha de barro que segura a água."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                p.por(x, y, z, "packed_mud")
    roca(p, x0 + 1, z0 + 1, x1 - 1, z1 - 1, y, fileiras, agua)


E = Estilo(
    id="nilo",
    cores=[Cor("light_blue_concrete", "acacia_door", "acacia_trapdoor", ("potted_blue_orchid", "potted_cornflower", "potted_poppy"), "light_blue"),
           Cor("red_terracotta", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_cornflower", "potted_blue_orchid"), "red"),
           Cor("yellow_terracotta", "jungle_door", "jungle_trapdoor", ("potted_dandelion", "potted_cornflower", "potted_poppy"), "yellow"),
           Cor("waxed_oxidized_cut_copper", "acacia_door", "acacia_trapdoor", ("potted_fern", "potted_blue_orchid", "potted_cornflower"), "green")],
    parede=CAL,
    telha=Telha("mud_brick"), cumeeira=Telha("mud_brick"),
    madeira="jungle", esteio="stripped_jungle_log",
    base=mistura("cut_sandstone*2|sandstone*2|mud_bricks"),
    piso=mistura("packed_mud*4|mud_bricks"),
    ladrilho="smooth_sandstone",
    muro=CAL, capa="mud_brick", vidro="acacia_fence", movel="acacia",
    rua=mistura("packed_mud*4|smooth_sandstone|coarse_dirt"),
    pedra=mistura("smooth_sandstone*4|cut_sandstone*2|sandstone"),
    roda=mistura("packed_mud*5|coarse_dirt"), risco="smooth_sandstone", aro=mistura("cut_sandstone*3|smooth_sandstone"),
    praca=_lotus,
    chao="sand", terra="sandstone", canteiro=LODO,
    jardim="cornflower*3|poppy*3|blue_orchid*2|short_grass*3|fern*2",
    arbusto="fern*2|bush",
    moita="bush*2|fern",
    mato="short_dry_grass*6|tall_dry_grass*2|dead_bush",
    beira="short_grass*4|fern*3|cornflower*2|poppy*2|bush",
    mureta="smooth_sandstone*3|cut_sandstone|mud_bricks",
    sebe="oak_leaves[persistent=true]*3|jungle_leaves[persistent=true]*2",
    pe="mud_brick_wall", guia="smooth_sandstone*3|cut_sandstone",
    degrau="sandstone_stairs", degrau_da_cidade="smooth_sandstone_stairs", aterro="sandstone", arrimo="cut_sandstone", ponte="jungle_planks", estaca="jungle_log",
    tambem_rua=("minecraft:waxed_oxidized_cut_copper",),
    arvore=lambda p, x, y, z, s: tamareira(p, x, y, z, 7 + s % 3, s),
    sombra=lambda p, x, y, z, s: figueira(p, x, y, z, s),
    alta=lambda p, x, y, z, s: tamareira(p, x, y, z, 8 + s % 3, s),
    parado=treno, porteira=porteira, fonte=nilometro, barraca=tenda, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_de_artesao(c):
    """Estreita e comprida, como na rua dos artesãos: oficina na frente, sala com coluna, quarto e, no fundo, a cozinha sem teto."""
    p, y = Peca(13, 15, 21), C + 1
    caixa(p, c, 1, 2, 9, 15)
    teto(p, 1, 2, 9, 15, y + 4, [(8, 15)])
    entrada(p, c, 5, 2, gente=2)
    grade(p, 3, y + 2, 2, "north"), grade(p, 7, y + 2, 2, "north"), grade(p, 9, y + 2, 4, "east"), grade(p, 9, y + 2, 9, "east"), grade(p, 9, y + 2, 13, "east"), grade(p, 1, y + 2, 9, "west")
    for z, x in ((6, 3), (11, 7)):                                              # as paredes de dentro, com o vão desencontrado
        p.encher((2, y, z), (8, y + 3, z), CAL).encher((2, y, z), (8, y, z), PE)
        vao(p, x, z)
    coluna(p, 5, y, 9, 4, "stripped_mangrove_log[axis=y]", "smooth_sandstone", c.faixa)
    porta(p, 2, y, 15, "south", c.porta), porta_de_tras(p, 2, y, 16)
    # oficina, sala e quarto
    k = E.cores.index(c)
    mesas = (("crafting_table", "fletching_table"), ("stonecutter[facing=north]", "flower_pot"), ("loom[facing=north]", "white_wool"), ("smithing_table", "barrel[facing=up]"))[k]
    p.por(7, y, 5, mesas[0]).por(8, y, 5, mesas[1] if mesas[1] != "flower_pot" else "decorated_pot").por(8, y, 4, "barrel[facing=up]").por(8, y + 1, 4, c.flores[0]).por(2, y, 3, "decorated_pot").por(2, y, 5, "barrel[facing=up]")
    prateleira(p, E, 6, y + 2, 5, "north", "stick", "bowl", "stick"), luz(p, 5, y + 4, 4)
    mobiliar(p, E, c, (2, 7, 8, 10), y, [(3, 7), (7, 10)], 0, "leitura", comer_no_chao), luz(p, 4, y + 4, 9)
    cama(p, 5, y, 13, "south", "white"), cama(p, 7, y, 13, "south", c.pano), bau(p, 6, y, 14, "north"), p.por(8, y, 14, "barrel[facing=up]").por(8, y + 1, 14, c.flores[1]).por(8, y, 12, "decorated_pot"), luz(p, 5, y + 4, 13)
    claraboia(p, (7, 4), (7, 9), (3, 13))
    # cozinha a céu aberto, com a escada do terraço encostada na parede
    for x, z in [(1, k) for k in range(16, 21)] + [(9, k) for k in range(16, 21)] + [(k, 20) for k in range(2, 9)]:
        p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + 1, z), CAL).por(x, y, z, PE).por(x, y + 2, z, "mud_brick_slab[type=bottom]")
    p.encher((3, C, 16), (8, C, 19), "packed_mud").encher((2, C, 17), (2, C, 19), "packed_mud")
    subida(p, 4, y, 16, "east", 5, "mud_brick", BARRO)
    forno(p, 7, y, 18, "west")
    p.por(2, y, 19, "water_cauldron[level=3]").por(3, y, 19, "barrel[facing=up]").por(4, y, 19, "decorated_pot")
    # o terraço, onde se dorme no calor
    sombra(p, 2, 3, 8, 7, y + 5, LISTRA[c.pano], vara="jungle_fence")
    p.por(3, y + 5, 5, "white_carpet").por(3, y + 5, 6, "white_carpet").por(5, y + 5, 5, "yellow_carpet").por(5, y + 5, 6, "yellow_carpet").por(8, y + 5, 11, "decorated_pot").por(2, y + 5, 11, "barrel[facing=up]")
    pega_vento(p, 4, y + 5, 12)
    # a frente e o lado
    p.encher((1, C, 0), (9, C, 1), E.rua)
    banco(p, 2, y, 1, "north", "mud_brick"), banco(p, 3, y, 1, "north", "mud_brick"), jarros(p, y, (8, 1), (9, 1))
    tamareira(p, 11, y, 5, 8, 2)
    varal(p, E, 11, y, 10, 6, ("white", "white", c.pano, "white"), "z")
    p.por(11, y, 18, "barrel[facing=up]").por(12, y, 18, "barrel[facing=up]").por(12, y + 1, 18, "barrel[facing=up]")
    lampiao(p, E, 11, y, 1)
    secos(p, 3)
    p.marcar("ponto", 5, y, 0).marcar("quintal", 4, y, 18)
    return p.fechar()


def casa_da_tecela(c):
    """Dois cômodos largos na frente e, atrás, o pátio do linho: o tear deitado, o varal branco e o canteiro de flor azul de onde sai o fio."""
    p, y = Peca(13, 14, 17), C + 1
    caixa(p, c, 0, 2, 12, 8)
    teto(p, 0, 2, 12, 8, y + 4, [(11, 8)])
    entrada(p, c, 6, 2, gente=2)
    grade(p, 2, y + 2, 2, "north", 2), grade(p, 9, y + 2, 2, "north", 2), grade(p, 0, y + 2, 5, "west"), grade(p, 12, y + 2, 5, "east")
    p.encher((8, y, 3), (8, y + 3, 7), CAL).encher((8, y, 3), (8, y, 7), PE)
    vao(p, 8, 4)
    porta(p, 2, y, 8, "south", c.porta)
    mobiliar(p, E, c, (1, 3, 7, 7), y, [(6, 3), (2, 7), (7, 4)], 0, "costura", comer_no_chao)
    cama(p, 9, y, 6, "south", "white"), cama(p, 11, y, 6, "south", c.pano), bau(p, 10, y, 7, "north"), p.por(11, y, 3, "loom[facing=west]").por(11, y, 4, "white_wool").por(11, y + 1, 4, "white_carpet")
    luz(p, 4, y + 4, 5), luz(p, 10, y + 4, 5), claraboia(p, (6, 6), (10, 4))
    # o pátio
    for x, z in [(0, k) for k in range(9, 17)] + [(12, k) for k in range(9, 17)] + [(k, 16) for k in range(1, 12)]:
        p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + 1, z), CAL).por(x, y, z, PE).por(x, y + 2, z, "mud_brick_slab[type=bottom]")
    p.encher((1, C, 9), (11, C, 15), "packed_mud"), porta_de_tras(p, 2, y, 9)
    subida(p, 7, y, 9, "east", 5, "mud_brick", BARRO)
    tear_no_chao(p, 4, y, 11, 5, 3, "white", c.pano)
    varal(p, E, 1, y, 10, 5, ("white", "white", "white"), "z")
    for x in range(8, 12):                                                      # o linho em flor
        for z in (13, 14):
            p.por(x, C, z, LODO).por(x, y, z, "cornflower" if (x + z) % 3 else "short_grass")
    p.por(8, y, 15, "water_cauldron[level=3]").por(9, y, 15, "water_cauldron[level=2]").por(10, y, 15, "white_wool").por(11, y, 15, "white_wool").por(11, y + 1, 15, "white_wool")
    p.por(10, y, 11, "barrel[facing=up]").por(11, y, 11, "decorated_pot")
    # o terraço
    sombra(p, 1, 3, 6, 7, y + 5, LISTRA[c.pano], vara="jungle_fence")
    comer_no_chao(p, E, 3, y + 5, 5, "potted_cornflower", (c.pano, "white"))
    jarros(p, y + 5, (10, 3), (11, 3))
    pega_vento(p, 9, y + 5, 5)
    p.encher((2, C, 0), (10, C, 1), E.rua)
    banco(p, 9, y, 1, "north", "mud_brick"), banco(p, 10, y, 1, "north", "mud_brick"), p.por(3, y, 1, "decorated_pot")
    papiro(p, 1, y, 1), lampiao(p, E, 11, y, 0)
    secos(p, 4)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 3, y, 14)
    return p.fechar()


def casa_do_jardim(c):
    """A casa de quem tem água na porta: tanque de lótus, canteiros em quadrados, parreira até a varanda e a picota que rega tudo."""
    p, y = Peca(15, 15, 20), C + 1
    caixa(p, c, 0, 12, 14, 19)
    teto(p, 0, 9, 14, 19, y + 4, [(12, 19)])
    # a varanda de colunas pintadas
    alicerce(p, E, 0, 9, 14, 11), p.encher((0, C, 9), (14, C, 11), "smooth_sandstone")
    p.encher((1, y, 10), (13, y + 3, 11), "air")
    portico(p, 0, 14, y, 9, 3, "stripped_mangrove_log[axis=y]", friso(c.faixa), "smooth_sandstone", c.faixa, cada=4)
    for x in (0, 14):
        p.encher((x, y, 10), (x, y + 3, 11), CAL).encher((x, y, 10), (x, y, 11), PE).por(x, y + 3, 10, c.faixa)
    entrada(p, c, 7, 12, gente=2)
    grade(p, 3, y + 2, 12, "north", 2), grade(p, 10, y + 2, 12, "north", 2), grade(p, 0, y + 2, 15, "west"), grade(p, 14, y + 2, 15, "east")
    p.encher((5, y, 13), (5, y + 3, 18), CAL).encher((5, y, 13), (5, y, 18), PE)
    vao(p, 5, 14)
    mobiliar(p, E, c, (6, 13, 13, 18), y, [(7, 13), (6, 14), (12, 18)], 0, "leitura", comer_no_chao)
    cama(p, 1, y, 17, "south", "white"), cama(p, 3, y, 17, "south", c.pano), bau(p, 2, y, 18, "north"), p.por(4, y, 18, "barrel[facing=up]").por(4, y + 1, 18, c.flores[0]).por(1, y, 13, "decorated_pot").por(2, y, 13, "loom[facing=south]")
    luz(p, 3, y + 4, 15), luz(p, 9, y + 4, 15), claraboia(p, (3, 17), (8, 17), (11, 14))
    banco(p, 2, y, 11, "north", E.madeira), banco(p, 3, y, 11, "north", E.madeira), jarros(p, y, (12, 11), (13, 11))
    # o tanque e os canteiros
    p.encher((6, C, 0), (8, C, 8), E.pedra)
    for x in range(9, 15):
        for z in range(1, 8):
            beira = x in (9, 14) or z in (1, 7)
            p.por(x, C, z, "smooth_sandstone" if beira else "water").por(x, C - 1, z, "smooth_sandstone")
            if not beira and acaso(x, 0, z, 8) < .32:
                p.por(x, y, z, "lily_pad")
    for x, z in ((9, 1), (14, 1), (9, 7), (14, 7)):
        p.por(x, y, z, "potted_blue_orchid")
    horta(p, 0, 1, 5, 4, ("carrots[age=7]", None, "wheat[age=6]", "beetroots[age=3]"), agua=2)
    for x in range(0, 6):
        for z in (6, 7):
            p.por(x, C, z, LODO)
            if (x, z) != (2, 6):
                p.por(x, y, z, sortear("cornflower*2|poppy*2|fern", acaso(x, 0, z, 6)))
    figueira(p, 2, y, 6, 4)
    # a parreira em cima do caminho
    for z in (2, 5, 8):
        for x in (6, 8):
            p.encher((x, y, z), (x, y + 2, z), "jungle_fence")
    for z in range(2, 9):
        for x in (6, 7, 8):
            p.por(x, y + 3, z, "azalea_leaves[persistent=true]" if acaso(x, 3, z, 5) < .7 else "jungle_slab[type=bottom]")
    # o terraço
    sombra(p, 1, 10, 6, 14, y + 5, LISTRA[c.pano], vara="jungle_fence")
    comer_no_chao(p, E, 3, y + 5, 12, "potted_blue_orchid", (c.pano, "white"))
    pega_vento(p, 10, y + 5, 12, 3)
    jarros(p, y + 5, (13, 18), (1, 18))
    subida_de_fora(p, 12, 19)
    secos(p, 5)
    p.marcar("ponto", 7, y, 0).marcar("ponto", 7, y, 10)
    return p.fechar()


def subida_de_fora(p, x, z, y=C + 1):
    """Um alçapão com escada de mão: sobe da sala para o terraço por um furo no canto."""
    for h in range(y, y + 5):
        p.por(x, h, z - 1, "ladder[facing=north]")
    p.por(x, y + 5, z - 1, "air")


def sobrado_de_terraco(c):
    """Dois andares com loja embaixo: a banca de jarros aberta para a rua, a família em cima e o toldo listrado no alto de tudo."""
    p, y = Peca(13, 20, 18), C + 1
    Y = y + 5                                                                   # os pés do andar de cima
    caixa(p, c, 1, 3, 11, 13, alto=4, pano=BARRO, pe=False)
    p.encher((1, y + 4, 3), (11, y + 4, 13), "jungle_planks").paredes((1, y + 4, 3), (11, y + 4, 13), "stripped_jungle_log[axis=x]")
    for z in range(4, 13):
        for x in (1, 11):
            p.por(x, y + 4, z, "stripped_jungle_log[axis=z]")
    p.paredes((1, Y, 3), (11, Y + 3, 13), CAL).encher((2, Y, 4), (10, Y + 3, 12), "air").paredes((1, Y + 3, 3), (11, Y + 3, 13), friso(c.faixa))
    teto(p, 1, 3, 11, 13, Y + 4)
    # a loja: vão largo, balcão de pedra e jarros
    p.encher((2, y, 3), (6, y + 2, 3), "air").encher((2, y + 3, 3), (6, y + 3, 3), "stripped_jungle_log[axis=x]")
    for x in (2, 3, 5, 6):
        p.por(x, y, 3, "smooth_sandstone_slab[type=top]")
    p.por(2, y + 1, 3, "flower_pot").por(6, y + 1, 3, "potted_poppy")
    p.encher((7, y, 4), (7, y + 3, 9), BARRO)
    vao(p, 7, 8)
    entrada(p, c, 9, 3, gente=2)
    jarros(p, y, (2, 6), (2, 7), (2, 8)), p.por(3, y, 9, "barrel[facing=up]").por(2, y, 9, "barrel[facing=north]").por(2, y + 1, 9, "barrel[facing=north]").por(5, y, 9, "stonecutter[facing=north]").por(6, y, 6, "terracotta").por(6, y + 1, 6, "flower_pot")
    prateleira(p, E, 6, y + 2, 7, "west", "flower_pot", "bowl", "flower_pot"), luz(p, 4, y + 4, 6), luz(p, 9, y + 4, 7), luz(p, 5, y + 4, 11)
    # a cozinha atrás e a escada
    p.encher((2, y, 10), (6, y + 3, 10), BARRO)
    subida(p, 10, y, 11, "north", 5, "jungle")
    p.por(2, y, 12, "smoker[facing=east,lit=true]").por(3, y, 12, "barrel[facing=up]").por(3, y + 1, 12, c.flores[1]).por(4, y, 12, "water_cauldron[level=3]").por(2, y, 11, "decorated_pot").por(5, y, 12, "crafting_table")
    porta(p, 7, y, 13, "south", c.porta), porta_de_tras(p, 7, y, 14)
    # em cima
    for x in (3, 8):
        grade(p, x, Y + 1, 3, "north", 2)
    grade(p, 1, Y + 1, 6, "west"), grade(p, 1, Y + 1, 10, "west"), grade(p, 11, Y + 1, 5, "east"), grade(p, 4, Y + 1, 13, "south", 2)
    mobiliar(p, E, c, {(a, b) for a in range(2, 11) for b in range(4, 13) if not (a >= 9 and b >= 6 or a <= 3 and b >= 11)}, Y, [(9, 5)], 2, "costura", comer_no_chao)
    p.encher((9, Y, 8), (9, Y, 11), "jungle_fence").por(9, Y, 12, "jungle_fence")
    luz(p, 4, Y + 4, 6), luz(p, 5, Y + 4, 11), claraboia(p, (8, 9), (8, 11), y=Y + 4)
    pano_de_parede(p, 8, y + 2, 5, "east", c.pano, desenhos=("curly_border", "triangles_bottom")), banco(p, 8, y, 6, "east", E.madeira), p.por(10, y, 5, "decorated_pot").por(10, y, 4, "barrel[facing=up]").por(10, y + 1, 4, c.flores[2])
    for h in range(Y, Y + 5):                                                   # e do quarto se sobe ao terraço
        p.por(2, h, 12, "ladder[facing=east]")
    p.por(2, Y + 5, 12, "air").por(1, Y + 5, 12, CAL)
    # o terraço
    sombra(p, 2, 4, 10, 8, Y + 5, LISTRA[c.pano], vara="jungle_fence", alto=3, postes=((2, 4), (6, 4), (10, 4), (2, 8), (6, 8), (10, 8)))
    comer_no_chao(p, E, 5, Y + 5, 6, "potted_dandelion", (c.pano, "white"))
    jarros(p, Y + 5, (10, 12), (9, 12), (10, 11)), pega_vento(p, 6, Y + 5, 11)
    # a rua e o fundo
    p.encher((1, C, 0), (11, C, 2), E.rua)
    sombra(p, 1, 1, 7, 2, y, LISTRA[c.pano], vara="jungle_fence", alto=3, postes=((1, 1), (7, 1)))
    jarros(p, y, (11, 2), (12, 4)), p.por(12, y, 5, "barrel[facing=up]")
    tamareira(p, 2, y, 16, 7, 1), varal(p, E, 5, y, 16, 6, ("white", c.pano, "white", "white"))
    p.por(12, y, 9, "packed_mud").por(12, y, 10, "packed_mud").por(12, y + 1, 10, "packed_mud"), servico(p, "mina", 12, y, 9)
    lampiao(p, E, 12, y, 1)
    secos(p, 6)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 4, y, 2).marcar("quintal", 8, y, 15)
    return p.fechar()


def porta_de_tras(p, x, y, z):
    p.por(x, y - 1, z, "smooth_sandstone").marcar("porta", x, y, z, "south")


# ------------------------------------------------------------------ só na cidade
def celeiro_da_conta(c):
    """O celeiro da cidade: quatro silos em volta do pátio, o grão no chão para medir e, na sombra, a mesa de quem conta."""
    p, y = Peca(17, 16, 18), C + 1
    for x in range(17):
        for z in range(2, 18):
            p.encher((x, 0, z), (x, C - 1, z), E.base).por(x, C, z, "packed_mud" if acaso(x, 0, z, 4) < .8 else "smooth_sandstone")
            if x in (0, 16) or z in (2, 17):
                p.encher((x, y, z), (x, y + 2, z), CAL).por(x, y, z, PE).por(x, y + 3, z, "mud_brick_slab[type=bottom]")
    for x in (0, 6, 10, 16):
        p.encher((x, y, 2), (x, y + 3, 2), CAL).por(x, y, 2, PE).por(x, y + 3, 2, c.faixa).por(x, y + 4, 2, "mud_brick_slab[type=bottom]")
    p.encher((7, y, 2), (9, y + 3, 2), "air").encher((6, y + 4, 2), (10, y + 4, 2), "stripped_jungle_log[axis=x]")
    for x, z, r, h in ((3, 14, 2.5, 7), (8, 14, 2.5, 8), (13, 14, 2.5, 7), (13, 8, 2.5, 7)):
        ovo(p, c, x, z, r, h - 3, 2)
        a, b = (x, z - 3) if z == 14 else (x - 3, z)
        lado = "north" if z == 14 else "west"
        d = PASSO[OPOSTO[lado]]
        p.por(a + d[0], y, b + d[1], "barrel[facing=%s]" % lado).por(a + d[0], y + 1, b + d[1], "%s[facing=%s,half=top,open=true]" % (c.folha, lado))
    # a sombra e a mesa da conta
    for x in range(1, 6):
        for z in range(4, 10):
            p.por(x, y + 3, z, "bamboo_mosaic_slab[type=top]")
    for z in (4, 9):
        coluna(p, 5, y, z, 3, "stripped_mangrove_log[axis=y]", "smooth_sandstone", c.faixa)
    p.encher((2, y, 6), (2, y, 7), "smooth_sandstone_slab[type=top]").por(2, y + 1, 6, "candle[candles=2,lit=false]").por(1, y, 5, "bookshelf").por(1, y, 8, "bookshelf").por(1, y + 1, 8, "potted_fern").por(4, y, 9, "barrel[facing=up]")
    prateleira(p, E, 1, y + 1, 6, "east", "paper", "feather", "paper"), assento(p, 3, y, 6, "west", E.madeira)
    p.por(3, y + 2, 7, E.luz + "[hanging=true]")
    # os montes de grão e as medidas
    for x, z, h in ((8, 8, 2), (7, 8, 1), (8, 9, 1), (9, 8, 1), (8, 7, 1), (9, 9, 1)):
        p.encher((x, y, z), (x, y + h - 1, z), "hay_block[axis=y]")
    p.por(7, y, 10, "composter[level=8]").por(9, y, 10, "composter[level=6]").por(10, y, 5, "barrel[facing=up]").por(11, y, 5, "barrel[facing=up]").por(11, y + 1, 5, "barrel[facing=up]")
    for x, lado in ((1, "south"), (15, "south")):
        p.por(x, y, 3, "decorated_pot")
    cama(p, 2, y, 11, "west", "white"), p.por(3, y, 11, "decorated_pot")        # quem toma conta dorme ali mesmo
    for x in range(1, 5):
        p.por(x, y + 3, 11, "bamboo_mosaic_slab[type=top]").por(x, y + 3, 10, "bamboo_mosaic_slab[type=top]")
    p.encher((7, C, 0), (9, C, 1), E.pedra)
    ladrilho(p, 8, C, 4, 2)
    lampiao(p, E, 5, y, 0), lampiao(p, E, 11, y, 0), jarros(p, y, (2, 0), (14, 0)), papiro(p, 0, y, 0), papiro(p, 16, y, 0)
    p.marcar("ponto", 8, y, 1).marcar("ponto", 8, y, 6).marcar("ponto", 11, y, 11).marcar("banco", 3, y, 6, "west")
    return p.fechar()


def tres_casas_de_artesao(c):
    """Três casas de parede e meia, uma de cada cor, como a rua inteira de uma vila de artesãos."""
    p, y, volta = Peca(19, 14, 17), C + 1, E.cores.index(c)
    for i, x0 in enumerate((0, 6, 12)):
        k, x1, fim = E.cores[(volta + i) % 4], x0 + 6, 13 + (i == 1)
        caixa(p, k, x0, 2, x1, fim, pano=CAL if i != 1 else BARRO)
        teto(p, x0, 2, x1, fim, y + 4, pano=CAL if i != 1 else BARRO)
        m = x0 + 3
        entrada(p, k, m, 2, gente=1 + (i == 1), porta_=i)
        grade(p, x0 + 1, y + 2, 2, "north"), grade(p, x0 + 5, y + 2, 2, "north")
        if i == 1:                                                              # a do meio tem porta para os quintais
            porta(p, m, y, fim, "south", k.porta), porta_de_tras(p, m, y, fim + 1)
        else:
            grade(p, m, y + 2, fim, "south")
        p.encher((x0 + 1, y, 7), (x1 - 1, y + 3, 7), CAL).encher((x0 + 1, y, 7), (x1 - 1, y, 7), PE)
        vao(p, x0 + 2, 7)
        mobiliar(p, E, k, (x0 + 1, 3, x1 - 1, 6), y, [(m, 3), (x0 + 2, 6)], 0, ("barro", "costura", "madeira")[i], None, prateleiras=1, semente=i)
        mobiliar(p, E, k, (x0 + 1, 8, x1 - 1, fim - 1), y, [(x0 + 2, 8)] + [(m, fim - 1)] * (i == 1), 1 + (i == 1), "pao", comer_no_chao, prateleiras=1, semente=i + 3)
        luz(p, m, y + 4, 4), luz(p, m, y + 4, 10), claraboia(p, (x0 + 4, 5), (x0 + 2, 10))
        if i == 1:
            pega_vento(p, m, y + 5, 9), jarros(p, y + 5, (x0 + 1, 3), (x0 + 1, 4))
        else:
            sombra(p, x0 + 1, 4, x1 - 1, 8, y + 5, LISTRA[k.pano], vara="jungle_fence")
            p.por(m, y + 5, 6, "white_carpet").por(m, y + 5, 7, "white_carpet").por(x0 + 1, y + 5, fim - 1, "decorated_pot")
        for h in range(y, y + 5):                                               # a escada de mão, no canto do fundo
            p.por(x1 - 1, h, fim - 1, "ladder[facing=north]") if h > y + 3 or (p.ver(x1 - 1, h, fim - 1) or ("minecraft:air",))[0] == "minecraft:air" else None
        p.por(x1 - 1, y + 5, fim - 1, "air")
    p.encher((0, C, 0), (18, C, 1), E.rua)
    for x in (1, 7, 13):
        banco(p, x, y, 1, "north", "mud_brick")
    jarros(p, y, (5, 1), (17, 1)), p.por(11, y, 1, "barrel[facing=up]")
    varal(p, E, 1, y, 15, 5, ("white", c.pano, "white")), varal(p, E, 12, y, 15, 6, ("white", "white", c.pano, "white"))
    p.por(8, y, 16, "decorated_pot").por(9, y, 16, "barrel[facing=up]").por(18, y, 15, "decorated_pot")
    lampiao(p, E, 0, y, 0), lampiao(p, E, 18, y, 0)
    secos(p, 8)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 3, y, 0).marcar("quintal", 7, y, 15)
    return p.fechar()


# ------------------------------------------------------------------ o marco: os silos e a picota
def silos_e_picota(c):
    """Três ovos de barro que se veem de longe e, do lado, a picota gigante que enche o canal da vila."""
    p, y = Peca(21, 28, 19), C + 1
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 9) / 10, (z - 10) / 9) < 1.02:
                p.por(x, C, z, "packed_mud" if acaso(x, 0, z, 4) < .75 else "smooth_sandstone")
    p.encher((8, C, 0), (11, C, 3), E.pedra)
    grande, _ = ovo(p, c, 6, 12, 4.5, 10, 6)
    ovo(p, c, 14, 14, 3.5, 7, 4), ovo(p, c, 3, 4, 2.5, 4, 2)
    # o silo grande tem porta: dentro, o grão até o teto e a escada de quem mede
    porta(p, 6, y, 8, "north", c.porta)
    for k in (-1, 1):
        p.encher((6 + k, y, 8), (6 + k, y + 1, 8), c.faixa)
    p.encher((5, y + 2, 8), (7, y + 2, 8), "stripped_jungle_log[axis=x]")
    for x, z in grande:
        if z >= 13:
            p.encher((x, y, z), (x, y + (z - 13), z), "hay_block[axis=y]")
    p.por(3, y, 12, "composter[level=8]").por(9, y, 12, "barrel[facing=up]").por(9, y + 1, 12, "potted_cornflower")
    p.encher((3, y + 6, 12), (9, y + 6, 12), "stripped_jungle_log[axis=x]"), luz(p, 6, y + 6, 12)
    # a escada de tábua que dá a volta no silo grande, até a boca lá em cima
    antes, feitos, h2 = None, set(), 1
    for passo in range(0, 1100):
        a = math.radians(-60 + passo * .5)
        q = round(6 + 5.4 * math.cos(a)), round(12 + 5.4 * math.sin(a))
        if q == antes or q in feitos:
            continue
        fila = [q] if antes is None or abs(q[0] - antes[0]) + abs(q[1] - antes[1]) == 1 else [(q[0], antes[1]) if math.hypot(q[0] - 6, antes[1] - 12) > math.hypot(antes[0] - 6, q[1] - 12) else (antes[0], q[1]), q]
        for x, z in fila:
            if (x, z) in feitos or not p.dentro(x, 0, z) or h2 > 20:
                continue
            p.por(x, y + (h2 - 1) // 2, z, "jungle_slab[type=%s]" % ("bottom" if h2 % 2 else "top"))
            if h2 % 6 == 3:                                                     # o pau que a segura, fincado no barro
                p.por(x, y + (h2 - 1) // 2 - 1, z, "stripped_jungle_log[axis=%s]" % ("x" if abs(x - 6) > abs(z - 12) else "z"))
            feitos.add((x, z))
            h2 += 1
        antes = q
    # o tanque, o canal e a picota
    for x in range(15, 21):
        for z in range(3, 9):
            beira = x in (15, 20) or z in (3, 8)
            p.por(x, C, z, "smooth_sandstone" if beira else "water").por(x, C - 1, z, "smooth_sandstone")
    canal(p, [(x, 1) for x in range(14, 20)] + [(17, 2), (17, 3)], C, "packed_mud")
    for x, z in ((16, 7), (19, 4)):
        p.por(x, y, z, "lily_pad")
    X, Z = 13, 6                                                                # o eixo, em dois pés de barro
    for k in (-1, 1):
        for h in range(8):
            p.por(X, y + h, Z + k, "packed_mud" if h else "mud_bricks")
        p.por(X, y + 2, Z + k, friso(c.faixa)).por(X, y + 8, Z + k, "mud_brick_slab[type=bottom]")
        p.por(X + 1, y, Z + k, "mud_brick_stairs[facing=west]").por(X - 1, y, Z + k, "mud_brick_stairs[facing=east]")
    p.por(X, y + 7, Z, "stripped_jungle_log[axis=z]")
    vara_deitada(p, X - 4, y + 4, Z, 12, "jungle", "east")
    for a in (0, 1):                                                            # o contrapeso, uma bola de barro
        for h in (2, 3):
            for k in (-1, 0, 1):
                p.por(X - 5 + a, y + h, Z + k, "packed_mud" if (a + h + k) % 2 else "mud_bricks")
    p.encher((X + 6, y + 1, Z), (X + 6, y + 13, Z), "iron_chain[axis=y]").por(X + 6, y + 1, Z, "decorated_pot")
    # quem trabalha ali
    p.por(10, y, 8, "hay_block[axis=x]").por(11, y, 9, "hay_block[axis=z]").por(10, y, 9, "hay_block[axis=x]").por(10, y + 1, 9, "hay_block[axis=x]")
    p.por(1, y, 8, "barrel[facing=up]").por(1, y, 9, "barrel[facing=up]").por(1, y + 1, 9, "barrel[facing=up]"), jarros(p, y, (7, 4), (12, 9), (18, 10))
    for x, z in ((19, 1), (15, 1)):
        p.por(x, C, z, "water")
    for x, z in ((14, 0), (16, 0), (18, 0), (20, 0), (20, 2), (15, 2), (13, 2)):
        p.por(x, C, z, LODO).por(x, y, z, sortear("fern*2|blue_orchid|cornflower", acaso(x, 0, z, 7)))
    tamareira(p, 18, y, 14, 9, 3)
    banco(p, 7, y, 5, "north", E.madeira), banco(p, 10, y, 5, "north", E.madeira)
    ladrilho(p, 9, C, 3)
    lampiao(p, E, 7, y, 1), lampiao(p, E, 12, y, 3)
    secos(p, 9)
    p.marcar("ponto", 9, y, 2).marcar("ponto", 11, y, 7).marcar("ponto", 6, y, 7)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_dos_galetos(c):
    """O terreiro da chocadeira: a casinha de barro em cúpula, com furinhos de luz, onde os ovos dormem no quente, e o poleiro na sombra."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 6)
            if d < 6.2:
                p.por(x, C, z, E.roda if d < 5 else E.aro)
    # a chocadeira
    parede_redonda(p, E, 11, 10, 3.5, y, 3, CAL, {0: PE, 2: friso(c.faixa)})
    cupula(p, 11, 10, y + 3, 3.5, Telha("mud_brick"), "meia", "waxed_copper_bulb[lit=true]")
    porta(p, 8, y, 10, "west", c.porta)
    p.por(7, C, 10, "smooth_sandstone")
    for x, z, lado in ((11, 7, "north"), (11, 13, "south"), (14, 10, "east")):
        p.por(x, y + 1, z, "waxed_copper_bulb[lit=true]")
    p.por(12, y, 9, "hay_block[axis=y]").por(12, y, 11, "hay_block[axis=y]").por(12, y, 10, "hay_block[axis=y]").por(10, y, 12, "campfire[lit=true,signal_fire=false]").por(10, y, 8, "decorated_pot")
    # a sombra de esteira com o poleiro
    for x in range(1, 7):
        for z in range(9, 14):
            p.por(x, y + 3, z, "bamboo_mosaic_slab[type=top]" if 1 < x < 6 and 9 < z < 13 else LISTRA[c.pano] + "_slab[type=top]" if (x + z) % 2 else "smooth_quartz_slab[type=top]")
    for x in (1, 6):
        for z in (9, 13):
            p.encher((x, y, z), (x, y + 2, z), "stripped_mangrove_log[axis=y]")
    poleiro(p, E, 4, y, 11, "north", 2)
    p.por(2, y, 12, "hay_block[axis=x]").por(5, y, 12, "hay_block[axis=z]").por(2, y, 10, "composter[level=5]")
    p.encher((1, y, 5), (1, y, 7), "water_cauldron[level=3]"), jarros(p, y, (1, 4)), p.por(13, y, 5, "barrel[facing=up]").por(13, y, 4, "hay_block[axis=x]")
    banco(p, 12, y, 3, "west", E.madeira), banco(p, 12, y, 2, "west", E.madeira)
    tamareira(p, 13, y, 1, 7, 5)
    p.encher((6, C, 0), (8, C, 1), E.rua), lampiao(p, E, 3, y, 1)
    secos(p, 11)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 6, y, 7)
    return p.fechar()


def palmeiral(c):
    """O palmeiral do canal: água corrente no meio, tamareiras dos dois lados, uma pontezinha e sombra para comer tâmara."""
    p, y = Peca(15, 15, 15), C + 1
    for x in range(15):
        for z in range(15):
            if 2 <= x <= 12 and 2 <= z:
                p.por(x, C, z, LODO)
    canteiro(p, 2, 2, 12, 14, y, "short_grass*5|fern*3|cornflower*2|poppy*2|blue_orchid", 4, .45, LODO)
    agua = [(x, z) for x in range(1, 14) for z in (8, 9)] + [(x, z) for x in (4, 10) for z in range(10, 14)]
    canal(p, agua, C)
    for x, z in agua + [(x, z) for x in range(6, 9) for z in range(14)]:
        p.por(x, y, z, "air")
    p.encher((6, C, 0), (8, C, 6), E.rua).encher((6, C, 11), (8, C, 13), E.rua)
    p.encher((6, C, 7), (8, C, 10), "jungle_planks").encher((6, C + 1, 7), (6, C + 1, 7), "jungle_fence").por(8, y, 7, "jungle_fence").por(6, y, 10, "jungle_fence").por(8, y, 10, "jungle_fence")
    for i, (x, z) in enumerate(((3, 4), (11, 4), (2, 12), (12, 12))):
        tamareira(p, x, y, z, 7 + i % 3, i)
    for x, z in ((1, 10), (13, 7), (5, 12), (11, 12), (3, 7), (9, 7)):
        if p.ver(x, y, z) is None:
            p.por(x, C, z, LODO).por(x, y, z, "sugar_cane").por(x, y + 1, z, "sugar_cane")
    for x, z in ((2, 8), (4, 9), (11, 8), (4, 12), (10, 12)):
        p.por(x, y, z, "lily_pad")
    for x, lado in ((5, "east"), (9, "west")):
        banco(p, x, y, 4, lado, E.madeira), banco(p, x, y, 3, lado, E.madeira)
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 12)
    secos(p, 12)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 5).marcar("ponto", 7, y, 12)
    return p.fechar()


def horta_em_quadrados(c):
    """A horta de todos: nove quadrados de terra preta com beirinha de barro, o canal entre eles e a picota enchendo tudo."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(15):
        for z in range(15):
            p.por(x, C, z, "packed_mud" if z > 1 or 5 < x < 9 else "sand")
    canal(p, [(5, z) for z in range(3, 14)] + [(10, z) for z in range(3, 14)] + [(x, 13) for x in range(5, 11)], C)
    plantas = (("wheat[age=7]",), ("carrots[age=7]", "beetroots[age=3]"), ("wheat[age=5]", "wheat[age=6]"), ("potatoes[age=7]", None), ("wheat[age=7]", "wheat[age=6]"), ("beetroots[age=3]", "carrots[age=5]"))
    for i, (x0, z0) in enumerate(((1, 4), (1, 9), (11, 4), (11, 9), (6, 4), (6, 8))):
        roca(p, x0, z0, x0 + (2 if x0 != 6 else 3), z0 + (3 if x0 != 6 else 1 if i == 5 else 2), C, plantas[i])
    picota(p, 8, y, 11, "east", 2, 3)
    p.por(1, y, 14, "barrel[facing=up]").por(2, y, 14, "barrel[facing=up]").por(1, y + 1, 14, "composter[level=5]").por(13, y, 14, "hay_block[axis=x]").por(12, y, 14, "hay_block[axis=x]").por(13, y + 1, 14, "hay_block[axis=z]")
    banco(p, 2, y, 2, "north", E.madeira), banco(p, 3, y, 2, "north", E.madeira), jarros(p, y, (12, 2), (13, 2))
    tamareira(p, 0, y, 0, 6, 2)
    lampiao(p, E, 10, y, 1)
    secos(p, 13)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 4, y, 8)
    return p.fechar()


def casa_das_ervas(c):
    """A casa de quem cura com mel, erva e óleo de flor: canteiro de remédio na porta e tudo pendurado para secar na sombra."""
    p, y = Peca(13, 14, 16), C + 1
    caixa(p, c, 1, 6, 11, 13)
    teto(p, 1, 6, 11, 13, y + 4)
    entrada(p, c, 6, 6, gente=0)
    grade(p, 3, y + 2, 6, "north"), grade(p, 9, y + 2, 6, "north"), grade(p, 1, y + 2, 10, "west"), grade(p, 11, y + 2, 10, "east")
    # a varanda de esteira, com a banca
    p.encher((1, C, 1), (11, C, 5), "smooth_sandstone")
    for x in range(1, 12):
        for z in range(2, 6):
            p.por(x, y + 3, z, "%s_slab[type=bottom]" % (LISTRA[c.pano] if z == 2 and x % 2 else "smooth_quartz" if z == 2 else "bamboo_mosaic"))
    for x in (1, 11):
        p.encher((x, y, 2), (x, y + 2, 2), "stripped_mangrove_log[axis=y]").por(x, y, 2, "smooth_sandstone")
    banca(p, "benzedeira", 3, y, 4)
    p.por(2, y, 4, "smooth_sandstone_slab[type=top]").por(2, y + 1, 4, "potted_blue_orchid").por(4, y, 4, "smooth_sandstone_slab[type=top]").por(4, y + 1, 4, "potted_fern")
    banco(p, 9, y, 5, "north", E.madeira), banco(p, 10, y, 5, "north", E.madeira)
    for x in (5, 8):
        p.por(x, y + 2, 3, E.luz + "[hanging=true]")
    # dentro
    mobiliar(p, E, c, (2, 7, 10, 12), y, [(6, 7)], 1, "ervas", comer_no_chao)
    luz(p, 4, y + 4, 9), luz(p, 8, y + 4, 9), claraboia(p, (6, 9), (3, 11), (9, 11))
    # o terraço das ervas secando e o canteiro
    for x in range(2, 11):
        for z in (8, 10, 12):
            if acaso(x, 0, z, 3) < .7:
                p.por(x, y + 5, z, sortear("moss_carpet*3|green_carpet|yellow_carpet", acaso(x, 1, z, 3)))
    for h in range(y, y + 5):
        p.por(10, h, 12, "ladder[facing=north]")
    p.por(10, y + 5, 12, "air")
    for x in range(0, 13):
        for z in (14, 15):
            p.por(x, C, z, LODO).por(x, y, z, sortear("fern*3|blue_orchid*2|cornflower|poppy|short_grass", acaso(x, 0, z, 14)))
    jarros(p, y, (0, 8), (0, 9), (12, 7)), p.por(12, y, 9, "beehive[facing=east,honey_level=5]").por(12, y, 10, "beehive[facing=east,honey_level=3]")
    p.por(6, C, 0, E.pedra), lampiao(p, E, 12, y, 1), papiro(p, 0, y, 1)
    secos(p, 14)
    p.marcar("ponto", 6, y, 3)
    return p.fechar()


def casa_subindo(c):
    """A pracinha do mutirão: a parede nova no meio, os tijolos crus secando em fileira, a cova do barro e bancos para quem dá palpite."""
    p, y = Peca(17, 14, 17), C + 1
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 2 <= z <= 15 and acaso(x, 0, z, 5) < .9:
                p.por(x, C, z, "packed_mud" if acaso(x, 2, z, 5) < .7 else "coarse_dirt")
    # a casa, com um canto pronto e o outro no segundo tijolo
    alicerce(p, E, 5, 7, 12, 13), p.encher((6, C, 8), (11, C, 12), E.piso)
    altura = lambda x, z: max(1, min(5, 5 - max(0, (x - 5) + (z - 7) - 5) // 2))
    for x in range(5, 13):
        for z in range(7, 14):
            if x in (5, 12) or z in (7, 13):
                h = altura(x, z)
                p.encher((x, y, z), (x, y + h - 1, z), BARRO).por(x, y, z, PE)
                if h >= 4:
                    p.por(x, y + 3, z, friso(c.faixa))
                if 1 < h < 5 and acaso(x, 0, z, 9) < .5:
                    p.por(x, y + h, z, "mud_brick_slab[type=bottom]")
                servico(p, "obra", x, y, z)
    p.encher((8, y, 7), (8, y + 1, 7), "air").por(8, y + 2, 7, "stripped_jungle_log[axis=x]").por(7, y + 2, 7, "stripped_jungle_log[axis=x]").por(9, y + 2, 7, "stripped_jungle_log[axis=x]")
    for x, z in ((11, 6), (13, 8)):
        p.encher((x, y, z), (x, y + 1, z), "scaffolding[distance=0,bottom=false]")
    p.por(7, y, 11, "barrel[facing=up]").por(10, y, 10, "crafting_table")
    tijolos_no_sol(p, 1, 9, 3, 15, y)
    for x, z in ((14, 11), (15, 11), (14, 12), (15, 12), (14, 13), (15, 13)):     # a cova onde se pisa o barro com palha
        p.por(x, C, z, "mud")
    p.por(14, y, 14, "hay_block[axis=x]").por(15, y, 14, "hay_block[axis=z]").por(15, y + 1, 14, "hay_block[axis=x]").por(15, y, 10, "water_cauldron[level=3]")
    p.encher((14, y, 9), (15, y, 9), "mud_bricks").por(14, y + 1, 9, "mud_bricks"), servico(p, "mina", 14, y, 9)
    for x, lado in ((4, "south"), (5, "south"), (11, "south"), (12, "south")):
        banco(p, x, y, 2, lado, E.madeira)
    banco(p, 1, y, 5, "east", E.madeira), banco(p, 1, y, 6, "east", E.madeira), banco(p, 15, y, 5, "west", E.madeira), banco(p, 15, y, 6, "west", E.madeira)
    figueira(p, 2, y, 3, 6), tamareira(p, 14, y, 3, 7, 4)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.rua)
    jarros(p, y, (6, 15), (7, 15)), p.por(10, y, 15, "barrel[facing=up]")
    secos(p, 15)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 5, y, 5).marcar("ponto", 9, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casa_de_barro(c):
    """A casa pequena do Nilo: um cômodo fresco, cama, mesa e o terraço de toldo listrado para ver o pôr do sol."""
    p, y = Peca(9, 13, 8), C + 1
    caixa(p, c, 1, 1, 7, 7)
    teto(p, 1, 1, 7, 7, y + 4)
    porta(p, 4, y, 1, "north", c.porta)
    for k in (3, 5):
        p.encher((k, y, 1), (k, y + 1, 1), c.faixa)
    p.encher((3, y + 2, 1), (5, y + 2, 1), "stripped_jungle_log[axis=x]")
    grade(p, 1, y + 2, 4, "west"), grade(p, 7, y + 2, 4, "east")
    cama(p, 2, y, 5, "south", c.pano)
    p.por(4, y, 6, "barrel[facing=up]").por(4, y + 1, 6, c.flores[0]).por(5, y, 6, "crafting_table").por(6, y, 3, "decorated_pot").por(3, y, 4, "white_carpet").por(4, y, 4, c.pano + "_carpet").por(5, y, 4, "white_carpet")
    p.por(4, y + 3, 4, "lantern[hanging=true]"), claraboia(p, (3, 5))
    for h in range(y, y + 5):
        p.por(6, h, 6, "ladder[facing=north]")
    p.por(6, y + 5, 6, "air")
    sombra(p, 2, 2, 6, 4, y + 5, LISTRA[c.pano], vara="jungle_fence")
    p.por(3, y + 5, 3, "white_carpet").por(2, y + 5, 6, "decorated_pot")
    return p


def silo_pequeno(c):
    """Um silo de barro com porta: guarda o grão da base inteira, e de longe já se sabe de quem é."""
    p, y = Peca(9, 16, 9), C + 1
    dentro, _ = ovo(p, c, 4, 4, 3.5, 5, 3, "meia")
    porta(p, 4, y, 1, "north", c.porta)
    p.encher((3, y + 2, 1), (5, y + 2, 1), "stripped_jungle_log[axis=x]")
    for x, z in dentro:
        if z >= 6:
            p.por(x, y, z, "hay_block[axis=y]")
    p.por(2, y, 4, "barrel[facing=east]").por(2, y + 1, 4, "barrel[facing=east]").por(6, y, 4, "barrel[facing=west]").por(6, y, 5, "composter[level=6]")
    p.encher((2, y + 4, 4), (6, y + 4, 4), "stripped_jungle_log[axis=x]").por(4, y + 3, 4, "lantern[hanging=true]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:desert",)
CASAS = dict(casa_de_artesao=casa_de_artesao, casa_da_tecela=casa_da_tecela, casa_do_jardim=casa_do_jardim, sobrado_de_terraco=sobrado_de_terraco)
GRANDES = dict(celeiro_da_conta=celeiro_da_conta, tres_casas_de_artesao=tres_casas_de_artesao)
MARCO = silos_e_picota
TERREIRO = terreiro_dos_galetos
VERDES = dict(palmeiral=palmeiral, horta_em_quadrados=horta_em_quadrados)
BENZEDEIRA = casa_das_ervas
PRACINHA = casa_subindo
PLANTAS = dict(casa_de_barro=casa_de_barro, silo_pequeno=silo_pequeno)
