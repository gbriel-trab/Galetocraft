"""A Vila do Amanhã: um lugar daqui a uns cem anos, com gente do mundo todo, energia limpa e planta em cima de tudo.

É inventada, mas quase tudo dela já existe: casa de terra impressa em camadas, prédio com árvore na varanda, horta debaixo de painel de sol,
bonde em trilho de grama, oficina em que vizinho conserta coisa. Não é nenhum país. Sem ruína, sem letreiro na chuva, sem vigilância e sem
arma; e sempre com remendo, sopa e gente velha. Folha de cura no lugar de cruz.

Nenhuma porta tem degrau: cadeira de rodas entra em toda casa.
"""
from .. import barracas
from ..formas import *
from ..kit import *
from ..moveis_da_casa import *
from ..partes import *
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada, tanque

C = CHAO
CAL, COBRE, VERDE = "smooth_quartz", "waxed_cut_copper", "waxed_oxidized_cut_copper"
FOLHAS = "azalea_leaves[persistent=true]*5|flowering_azalea_leaves[persistent=true]*3"
MOSAICO, ESTEIO = "bamboo_mosaic", "stripped_pale_oak_log"
VIDRO, GRADE = "glass", "waxed_copper_bars"


class Impressa(Telha):
    """Terra impressa: sai do bico da máquina em camadas, uma de cada cor."""

    def __init__(self):
        super().__init__("mud_brick")

    def _f(self, x, y, z):
        return ("mud_brick", "granite")[y % 2]


CUPULA = Impressa()


def ANEL(x, y, z):
    return ("packed_mud", "mud_bricks")[y % 2]


# ------------------------------------------------------------------ partes
def entrada(p, c, x, z, gente=1, porta_=0, y=C + 1):
    """A porta com a moldura na cor da casa, rente ao chão."""
    p.encher((x - 1, y, z), (x + 1, y + 2, z), c.faixa), porta(p, x, y, z, "north", c.porta)
    p.encher((x - 1, y - 1, z - 1), (x + 1, y - 1, z - 1), E.pedra), capacho(p, x, y, z - 1, "north", gente, porta_)


def vidraca(p, x, y, z, larg=1, alto=2, eixo="x", cor=None):
    """Vidro inteiro, de canto a canto; cor: a tira de baixo."""
    a, b = (x, y, z), (x + (larg - 1) * (eixo == "x"), y + alto - 1, z + (larg - 1) * (eixo == "z"))
    p.encher(a, b, VIDRO)
    if cor:
        p.encher((a[0], y - 1, a[2]), (b[0], y - 1, b[2]), cor)


def copa(p, cx, cy, cz, rx, ry, rz, folhas, s, falha=.3):
    """Folhas de várias cores numa copa só; não entra na roda da praça."""
    for x in range(int(cx - rx - 1), int(cx + rx + 2)):
        for h in range(int(cy - ry - 1), int(cy + ry + 2)):
            for z in range(int(cz - rz - 1), int(cz + rz + 2)):
                d = ((x - cx) / rx) ** 2 + ((h - cy) / ry) ** 2 + ((z - cz) / rz) ** 2
                if d <= 1 and (d < .6 or acaso(x, h, z, s) > falha) and p.dentro(x, h, z) and p.ver(x, h, z) is None and not p.na_roda(x, z):
                    p.por(x, h, z, sortear(folhas, acaso(x, h, z, s + 3)))


def florida(p, x, y, z, s=0, alto=3, r=2.4):
    """A azaleia grande: cresce em varanda, em vaso e em cima de telhado."""
    p.encher((x, y, z), (x, y + alto - 1, z), "stripped_birch_wood"), copa(p, x, y + alto + .3, z, r, r * .75, r, FOLHAS, s)


def sombreira(p, x, y, z, s=0):
    """Copa larga e rasa, para banco e roda de conversa."""
    p.encher((x, y, z), (x, y + 4, z), "stripped_birch_wood")
    for dx, dz in PASSO.values():
        p.por(x + dx, y + 4, z + dz, "stripped_birch_wood")
    copa(p, x, y + 5.4, z, 3.6, 1.5, 3.6, "oak_leaves[persistent=true]*4|azalea_leaves[persistent=true]*3|flowering_azalea_leaves[persistent=true]", s, .25)


def flor_de_sol(p, x, y, z, s=0, alto=5):
    """A árvore de sol pequena, de beira de rua: haste de cobre e uma roda de painéis no alto."""
    p.por(x, y - 1, z, E.pedra), p.por(x, y, z, COBRE).encher((x, y + 1, z), (x, y + alto - 1, z), GRADE)
    for dx, dz in disco(1.5):
        p.por(x + dx, y + alto, z + dz, VERDE + "_slab[type=top]" if dx or dz else COBRE)
    painel(p, y + alto + 1, *((x + dx, z + dz) for dx, dz in disco(1.5)))


def girassol(p, x, y, z):
    p.por(x, y - 1, z, "grass_block").por(x, y, z, "sunflower[half=lower]").por(x, y + 1, z, "sunflower[half=upper]")


def jardinar(p, s, cheio=.42, y=C + 1):
    """Capim, flor do campo e um girassol ou outro no que sobrou do lote."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "grass_block").por(x, y, z, sortear("short_grass*7|wildflowers[flower_amount=4]*4|torchflower|oxeye_daisy*2|cornflower|fern", acaso(x, y, z, s + 9)))


def galo(p, x, y, z, apoio="cheio"):
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=%s]" % apoio, dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=%s]" % apoio)


def mesa_de_conserto(p, x, y, z):
    """O robozinho aberto em cima da bancada, com a tampa do lado."""
    p.encher((x, y, z), (x + 2, y, z), "smooth_quartz_slab[type=top]").por(x, y + 1, z, "waxed_copper_grate").por(x + 1, y + 1, z, "observer[facing=north]").por(x + 2, y + 1, z, COBRE + "_slab[type=bottom]")


# ------------------------------------------------------------------ a feira
def casulo(e, oficio):
    """A banca do amanhã: uma asa só, que sobe para trás, com a cor do ofício nas pontas e o painel que carrega a lâmpada dela."""
    p, cor = Peca(5, 5, 4), FEIRA[oficio]
    barracas.mercadoria(p, e, oficio)
    for x in (0, 4):
        p.encher((x, 0, 0), (x, 2, 0), e.cerca).encher((x, 0, 3), (x, 3, 3), e.cerca)
        p.por(x, 3, 0, cor + "_slab[type=bottom]").por(x, 3, 1, cor + "_slab[type=top]").por(x, 4, 2, cor + "_slab[type=bottom]").por(x, 4, 3, cor + "_slab[type=top]")
    for x in (1, 2, 3):
        p.por(x, 3, 0, CAL + "_slab[type=bottom]" if x != 2 else cor + "_slab[type=bottom]").por(x, 3, 1, CAL + "_slab[type=top]").por(x, 4, 2, CAL + "_slab[type=bottom]").por(x, 4, 3, "daylight_detector[inverted=true]")
    p.por(2, 3, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio), barracas.balcao(p, oficio)
    return p.fechar()


FEIRA = dict(bodega="bamboo", quitutes="acacia", racao=VERDE, ferraria=COBRE, raizes="warped", armarinho="cherry", olaria="mud_brick", barbearia="cherry", cordel="mangrove", garimpo="prismarine", botequim="mangrove")
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", c3="composter[level=7]", t1="=potato,carrot,potato", t3="", f1=("barrel[facing=north]", "=apple,honey_bottle,apple"), f3=("barrel[facing=north]", "potted_cornflower"), l="barrel[facing=up]"),
    quitutes=dict(c1=CAL, c3=CAL, t1="=galetocraft:sorvete_de_nevoa,glass_bottle,galetocraft:sorvete_de_nevoa", t3="=bread,apple,bread", f1=("smoker[facing=north,lit=true]", "=bowl,bowl,bowl"), f3=("water_cauldron[level=3]",), l="pumpkin", r="melon"),
    racao=dict(l="composter[level=5]", r="hay_block[axis=y]"),
    ferraria=dict(c1="smithing_table", c3="crafting_table", f1=("waxed_copper_grate", "=copper_nugget,shears,copper_nugget"), f2=("water_cauldron[level=3]",), f3=("waxed_copper_block", "observer[facing=north]"), l="waxed_cut_copper", r="barrel[facing=up]"),
    raizes=dict(pendura=("hanging_roots", "hanging_roots"), f3=("barrel[facing=up]", "potted_torchflower")),
    armarinho=dict(c1="cyan_wool", c3="pink_wool", t1="white_carpet", t3="yellow_carpet", f1=("orange_wool", "yellow_wool"), f3=("pink_wool", "cyan_wool"), l="yellow_wool", r="orange_wool"),
    olaria=dict(c1="packed_mud", c3="mud_bricks", f1=("mud_bricks", "decorated_pot"), f3=("packed_mud", "decorated_pot"), r="packed_mud"),
    barbearia=dict(poste=(), f1=(CAL, "=black_wool,pink_wool,cyan_wool"), f3=(CAL, "=yellow_wool,brown_wool,orange_wool"), l="cherry_stairs[facing=south]", r="cherry_stairs[facing=south]"),
    cordel=dict(t1="=wheat_seeds,book,beetroot_seeds", t3="potted_torchflower", f3=("bookshelf", "=pumpkin_seeds,melon_seeds,torchflower_seeds"), l="barrel[facing=up]", pendura=()),
    garimpo=dict(c3=CAL, f1=("waxed_copper_block", "=amethyst_shard,copper_nugget,amethyst_shard"), l="calcite"),
    botequim=dict(c1=CAL, c3=CAL, t1="=bowl,bowl,bowl", t3="potted_oxeye_daisy", f1=("smoker[facing=north,lit=false]", "flower_pot"), f3=("water_cauldron[level=3]",), l="bamboo_stairs[facing=south]", r="bamboo_stairs[facing=south]"))


# ------------------------------------------------------------------ rua, praça e entrada
_CALCADA = mistura("calcite*4|polished_diorite*2|smooth_sandstone")


def _cata_vento(x, z, d):
    """Praça da cidade: um cata-vento de nove pás que giram em volta da roda, de cobre novo e de cobre velho."""
    if not 9.8 < d < 17:
        return _CALCADA(x, 0, z)
    volta = (math.atan2(z, x) / (2 * math.pi) + (d - 9.8) * .021) * 9 % 1       # quanto mais longe, mais a pá vira
    larg = .5 * (1 - ((d - 9.8) / 7.2) ** 1.6)
    if volta < larg:
        return COBRE if volta < larg * .5 else VERDE
    return "yellow_terracotta" if volta < larg + .1 else _CALCADA(x, 0, z)


def coluna_de_agua(p, e, x, y, z):
    """A fonte da cidade: a água do lago sobe limpa por dentro de um tubo de vidro, e as plantas em volta fazem a limpeza."""
    tanque(p, x, y, z, CAL)
    p.por(x, y - 1, z, "sea_lantern").encher((x, y, z), (x, y + 4, z), "water")
    for h in range(5):
        for dx, dz in PASSO.values():
            p.por(x + dx, y + h, z + dz, "light_blue_stained_glass" if h % 2 else VIDRO)
    for dx, dz in disco(1.5):
        p.por(x + dx, y + 5, z + dz, COBRE if not (dx or dz) else COBRE + "_slab[type=bottom]")
    galo(p, x, y + 6, z)
    for dx, dz in ((2, 1), (-2, -1), (-1, 2), (1, -2)):
        p.por(x + dx, y + 1, z + dz, "lily_pad")
    for dx, dz in ((3, 1), (-3, -1), (-1, 3)):
        p.por(x + dx, y - 1, z + dz, "grass_block").por(x + dx, y, z + dz, "grass_block").por(x + dx, y + 1, z + dz, "torchflower" if dz == 1 else "blue_orchid")


def arco_de_luz(p, e, x, y, z, eixo="x"):
    """O poste da praça: haste de cobre, dois braços curvos e o painel que guarda o dia para acender de noite."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, COBRE).encher((x, y + 1, z), (x, y + 3, z), GRADE).por(x, y + 4, z, COBRE)
    for d in (-1, 1):
        p.por(x + d * dx, y + 4, z + d * dz, COBRE + "_slab[type=bottom]").por(x + d * dx, y + 3, z + d * dz, e.luz + "[hanging=true]")
    painel(p, y + 5, (x, z))


def carrinho_de_sol(p, e, x, y, z):
    """No largo do sítio para o carrinho de sol: leva muda, terra e sacola, e anda sozinho atrás de quem o chama."""
    p.encher((x - 1, y, z), (x + 2, y, z), COBRE)
    for dx in (-1, 2):
        for dz in (-1, 1):
            p.por(x + dx, y, z + dz, "waxed_oxidized_copper_trapdoor[facing=%s,open=true,half=bottom]" % ("north" if dz < 0 else "south"))
    p.por(x - 1, y + 1, z, "barrel[facing=up]").por(x, y + 1, z, "composter[level=8]").por(x + 1, y + 1, z, "moss_block").por(x + 1, y + 2, z, "flowering_azalea").por(x + 2, y + 1, z, "observer[facing=east]")
    p.encher((x - 1, y + 2, z), (x - 1, y + 2, z), GRADE).por(x - 1, y + 3, z, VERDE + "_slab[type=top]"), painel(p, y + 4, (x - 1, z))


def porteira(e, calcada=False):
    """Um anel de cobre coberto de flor, por onde a rua inteira passa, e uma fila de árvores de sol."""
    T = 7
    p = chao_da_entrada(e, calcada, 20)
    for x in range(1, 16):
        for h in range(C + 1, C + 13):
            d = math.hypot(x - 8, h - (C + 5))
            if abs(d - 5.4) < .72:
                p.por(x, h, T, COBRE), p.por(x, h, T + 1, VERDE)
            elif 6.1 <= d < 7.4 and h > C + 2 and acaso(x, h, 0, 5) < .78 - .06 * abs(x - 4):
                p.por(x, h, T, sortear(FOLHAS, acaso(x, h, 1, 5)))
    for x in (3, 4, 12, 13):
        p.encher((x, 0, T), (x, C, T + 1), e.base)
    p.encher((5, C + 9, T), (11, C + 9, T), COBRE)
    placa(p, 8, C + 8, T, "north")
    for x in (5, 11):
        p.por(x, C + 8, T, e.luz + "[hanging=true]")
    flor_de_sol(p, 2, C + 1, 3, 0, 5), flor_de_sol(p, 14, C + 1, 3, 1, 6), florida(p, 2, C + 1, 12, 4), florida(p, 14, C + 1, 11, 6)
    banco(p, 4, C + 1, 11, "east", "bamboo"), banco(p, 4, C + 1, 12, "east", "bamboo")
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 13)
    jardinar(p, 16, .35)
    return saida_da_entrada(p, e)


E = Estilo(
    id="amanha",
    cores=[Cor(COBRE, "waxed_copper_door", "waxed_copper_trapdoor", ("potted_torchflower", "potted_cornflower", "potted_fern"), "orange"),
           Cor("yellow_terracotta", "bamboo_door", "bamboo_trapdoor", ("potted_oxeye_daisy", "potted_torchflower", "potted_flowering_azalea_bush"), "yellow"),
           Cor(VERDE, "waxed_oxidized_copper_door", "waxed_oxidized_copper_trapdoor", ("potted_cornflower", "potted_fern", "potted_torchflower"), "cyan"),
           Cor("pink_terracotta", "cherry_door", "cherry_trapdoor", ("potted_flowering_azalea_bush", "potted_oxeye_daisy", "potted_cornflower"), "pink")],
    parede=CAL, telha=Telha(COBRE), cumeeira=Telha(VERDE),
    madeira="pale_oak", esteio=ESTEIO,
    base=mistura("mud_bricks*3|packed_mud"), piso=MOSAICO, ladrilho=CAL,
    muro=CAL, capa=COBRE, vidro=VIDRO, luz="waxed_copper_lantern", movel="bamboo", mesa="bamboo_slab[type=top]",
    rua=mistura("smooth_sandstone*4|calcite*2|birch_planks"), pedra=_CALCADA,
    roda=mistura("packed_mud*6|mud_bricks"), risco=COBRE, aro=VERDE,
    praca=_cata_vento,
    jardim="torchflower*2|cornflower*2|wildflowers[flower_amount=4]*3|oxeye_daisy|short_grass*3",
    arbusto="flowering_azalea*2|azalea",
    moita="flowering_azalea*2|azalea", mato="short_grass*6|wildflowers[flower_amount=3]*4|fern", beira="wildflowers[flower_amount=4]*5|flowering_azalea*2|torchflower*2|cornflower*2|oxeye_daisy*2|short_grass*5",
    mureta="smooth_quartz*4|waxed_cut_copper", sebe=FOLHAS,
    pe="waxed_cut_copper", guia="smooth_quartz",
    degrau="smooth_sandstone_stairs", degrau_da_cidade="polished_diorite_stairs", aterro="packed_mud", arrimo="mud_bricks", ponte="bamboo_planks", estaca="stripped_pale_oak_log",
    tambem_rua=("minecraft:calcite", "minecraft:birch_planks", "minecraft:waxed_cut_copper", "minecraft:waxed_oxidized_cut_copper", "minecraft:yellow_terracotta"),
    arvore=lambda p, x, y, z, s: florida(p, x, y, z, s, 3 + s % 2, 2.7),
    sombra=lambda p, x, y, z, s: sombreira(p, x, y, z, s),
    alta=lambda p, x, y, z, s: flor_de_sol(p, x, y, z, s, 5 + s % 2),
    parado=carrinho_de_sol, porteira=porteira, fonte=coluna_de_agua, poste=arco_de_luz, barraca=casulo, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_impressa(c):
    """Duas bolhas de terra coladas, impressas em camadas: a sala debaixo da claraboia e o quarto na menor, com o cata-vento em cima."""
    p, y = Peca(13, 17, 15), C + 1
    p.encher((4, C, 0), (5, C, 4), E.pedra)
    rodas = [(5, 9, 4.5), (9, 5, 3.5)]
    dentro = bolhas(p, E, rodas, y, 4, ANEL, {-1: c.faixa})
    casco(p, abaulado(rodas), y + 4, lambda x, z: VIDRO if math.hypot(x - 5, z - 9) < 1.6 else CUPULA)
    entrada(p, c, 5, 5, gente=2)
    vidraca(p, 1, y + 1, 8, 3, 2, "z"), vidraca(p, 4, y + 1, 13, 3), vidraca(p, 8, y + 1, 2, 3), vidraca(p, 12, y + 1, 4, 3, 2, "z")
    for x, z in ((2, 12), (8, 12), (11, 7), (11, 3)):
        luz(p, x, y + 2, z)
    quarto = {(x, z) for x, z in dentro if math.hypot(x - 9, z - 5) < 2.9}
    passa = {(x, z) for x, z in quarto if math.hypot(x - 5, z - 9) < 3.7}
    mobiliar(p, E, c, dentro - quarto, y, [(5, 6), *sorted(passa)], 0, ("barro", "costura", "leitura", "madeira")[E.cores.index(c)], comer)
    mobiliar(p, E, c, quarto - passa, y, [min(quarto - passa, key=lambda q: math.hypot(q[0] - 7, q[1] - 7))], 2, "leitura", None, prateleiras=1, semente=3)
    p.por(9, y + 8, 5, COBRE), helice(p, 9, y + 9, 5, 3)
    # o quintal: a horta, a água da chuva e o banco
    roca(p, 10, 10, 12, 13, C, ("carrots[age=7]", None, "beetroots[age=3]"), agua=11)
    p.por(10, y, 9, "water_cauldron[level=3]"), p.por(10, y, 14, "composter[level=6]"), banco(p, 2, y, 4, "north", "bamboo"), banco(p, 1, y, 4, "north", "bamboo")
    for x, z in ((0, 1), (1, 1), (0, 3)):
        girassol(p, x, y, z)
    lampiao(p, E, 3, y, 1), jardinar(p, 3)
    p.marcar("ponto", 5, y, 1).marcar("ponto", 8, y, 14)
    return p.fechar()


ABOBADA = (7, 7, 6.5, 6, 5, 3)


def abobada(p, x0, x1, z0, z1, y, cada=4, nervura=None):
    """Meio cano de vidro com nervuras de cobre: (x0, x1) de lado a lado, onze blocos. As duas pontas também são de vidro."""
    X = (x0 + x1) // 2
    alto = {(x, z): ABOBADA[abs(x - X)] for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)}
    casco(p, alto, y, lambda x, z: (nervura or Telha(VERDE)) if (z - z0) % cada == 0 else VIDRO)
    for z in (z0, z1):
        for x in range(x0 + 1, x1):
            p.encher((x, y, z), (x, y + int(alto[x, z]) - 2, z), VIDRO)
    return alto


def pendurar(p, coisa, y, *onde):
    """Planta que desce do teto: acha a nervura em cima e pendura nela."""
    for x, z, n in onde:
        h = y
        while p.ver(x, h, z) is None or p.ver(x, h, z)[0].endswith("air"):
            h += 1
        for i in range(n):
            p.por(x, h - 1 - i, z, coisa if i == n - 1 else coisa.replace("cave_vines[age=25,", "cave_vines_plant["))


def estufa_de_morar(c):
    """A abóbada de vidro em que se mora: canteiro dos dois lados, a cozinha no meio da horta e, no fundo, a cama olhando as estrelas."""
    p, y = Peca(13, 14, 18), C + 1
    alicerce(p, E, 1, 3, 11, 15), p.encher((1, C, 3), (11, C, 15), MOSAICO), p.encher((5, C, 0), (7, C, 2), E.pedra)
    p.encher((2, y, 4), (10, y + 6, 14), "air")
    abobada(p, 1, 11, 3, 15, y)
    for x in (1, 11):
        p.encher((x, y, 3), (x, y, 15), CAL)
    p.encher((1, y, 3), (11, y, 3), c.faixa), p.encher((1, y, 15), (11, y, 15), c.faixa)
    entrada(p, c, 6, 3, gente=2)
    # a horta da frente: um canal em cada canteiro
    roca(p, 2, 4, 4, 7, C, ("carrots[age=7]", None, "beetroots[age=3]"), agua=3), roca(p, 8, 4, 10, 7, C, ("wheat[age=7]", None, "potatoes[age=7]"), agua=9)
    p.encher((2, C, 8), (4, C, 8), CAL).encher((8, C, 8), (10, C, 8), CAL)
    # a cozinha, a mesa comprida e o canto de dormir
    p.por(2, y, 9, "smoker[facing=east,lit=true]").por(2, y, 10, "water_cauldron[level=3]").por(2, y, 11, "barrel[facing=up]").por(2, y + 1, 11, c.flores[0]).por(2, y, 12, "crafting_table").por(4, y, 10, "bamboo_slab[type=top]").por(4, y, 11, "bamboo_slab[type=top]").por(4, y + 1, 11, c.flores[1])
    p.encher((9, y, 9), (9, y, 10), "bamboo_slab[type=top]").por(9, y + 1, 9, "candle[candles=2,lit=false]"), assento(p, 8, y, 9, "east", "bamboo"), assento(p, 8, y, 10, "east", "bamboo"), assento(p, 10, y, 9, "west", "bamboo"), assento(p, 10, y, 10, "west", "bamboo")
    cama(p, 9, y, 13, "south", c.pano), cama(p, 7, y, 13, "south", "white"), bau(p, 8, y, 14, "north"), p.por(10, y, 14, "bookshelf").por(10, y + 1, 14, c.flores[2]).por(10, y, 12, "bookshelf").por(3, y, 14, "barrel[facing=up]").por(2, y, 14, "decorated_pot").por(2, y, 13, "loom[facing=east]")
    for z in (7, 11):
        luz(p, 4, y + 5, z), luz(p, 8, y + 5, z)
    pendurar(p, "cave_vines[age=25,berries=true]", y + 3, (3, 7, 1), (9, 7, 2), (3, 11, 2), (9, 11, 1))
    # os painéis no fundo do lote e a água da chuva
    for x in (2, 6, 10):
        p.por(x, y, 17, E.cerca)
    for x in range(1, 12):
        p.por(x, y + 1, 17, VERDE + "_slab[type=top]")
    painel(p, y + 2, *((x, 17) for x in range(1, 12))), servico(p, "energia", 2, y, 17)
    p.por(12, y, 12, "water_cauldron[level=3]").por(12, y, 11, "barrel[facing=up]").por(0, y, 6, "composter[level=6]")
    florida(p, 2, y, 1, 3, 3, 1.9), banco(p, 9, y, 2, "north", "bamboo"), banco(p, 10, y, 2, "north", "bamboo")
    lampiao(p, E, 11, y, 0), jardinar(p, 4)
    p.marcar("ponto", 6, y, 1).marcar("ponto", 9, y, 1)
    return p.fechar()


def andar(p, c, x0, z0, x1, z1, y, piso=MOSAICO):
    """Um andar de vidro: pilares brancos de quatro em quatro, a tira de cor embaixo e a laje em cima (em y + 3)."""
    p.encher((x0, y, z0), (x1, y + 2, z1), "air").encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), piso)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                k = (z - z0) if x in (x0, x1) else (x - x0)
                pilar = x in (x0, x1) and z in (z0, z1) or k % 4 == 0
                p.encher((x, y, z), (x, y + 2, z), CAL if pilar else VIDRO)
                if not pilar:
                    p.por(x, y, z, c.faixa)
    p.encher((x0, y + 3, z0), (x1, y + 3, z1), CAL)


def varanda(p, x0, z0, x1, z1, y, dentro, s):
    """O terraço que sobra em volta de um andar menor: terra e flor, com a grade na beira. dentro: a caixa do andar de cima."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if dentro[0] <= x <= dentro[2] and dentro[1] <= z <= dentro[3]:
                continue
            p.por(x, y - 1, z, sortear("moss_block*2|grass_block*3", acaso(x, 0, z, s)))
            if x in (x0, x1) or z in (z0, z1):
                p.por(x, y - 1, z, CAL).por(x, y, z, GRADE)
            elif acaso(x, 1, z, s) < .5:
                p.por(x, y, z, sortear("short_grass*3|fern*2|wildflowers[flower_amount=4]*3|cornflower|flowering_azalea", acaso(x, 2, z, s)))


def sobrado_bosque(c):
    """O prédio-bosque: três andares desencontrados, uma árvore em cada varanda e, embaixo, a lavanderia que a rua inteira divide."""
    p, y = Peca(13, 24, 17), C + 1
    A, B, T = y + 4, y + 8, y + 12
    terreo, meio, alto = (1, 3, 11, 14), (1, 5, 9, 14), (3, 7, 11, 14)
    alicerce(p, E, *terreo), p.encher((5, C, 0), (7, C, 2), E.pedra)
    andar(p, c, *terreo, y, "polished_diorite"), andar(p, c, *meio, A), andar(p, c, *alto, B)
    varanda(p, *terreo, A, meio, 3), varanda(p, *meio, B, alto, 5)
    for z in (7, 14):                                                           # os pilares do andar que avança
        p.encher((11, A, z), (11, A + 2, z), CAL)
    entrada(p, c, 6, 3, gente=2), porta(p, 6, A, 5, "north", c.porta), porta(p, 7, B, 7, "north", c.porta)
    p.por(6, A, 4, "air").por(7, B, 6, "air")
    # o térreo: lavanderia de um lado, bicicletário e bancada do outro
    for z in (5, 6, 7):
        p.por(2, y, z, "water_cauldron[level=3]")
    p.por(2, y, 8, "white_wool").por(2, y + 1, 8, "cyan_wool").por(2, y, 9, "barrel[facing=up]"), varal(p, E, 4, y, 9, 4, ("white", c.pano, "white"))
    p.por(10, y, 5, "crafting_table").por(10, y, 6, "smithing_table").por(10, y, 7, "barrel[facing=up]").por(10, y + 1, 7, c.flores[0]).por(10, y, 10, "bookshelf").por(10, y, 11, "bookshelf").por(10, y + 1, 11, c.flores[1]).por(10, y, 12, "composter[level=5]")
    subida(p, 3, y, 13, "east", 4, "bamboo"), subida(p, 4, A, 11, "east", 4, "bamboo")
    # a sala e os quartos
    p.encher((3, A, 12), (6, A, 12), E.cerca)
    mobiliar(p, E, c, {(x, z) for x in range(2, 9) for z in range(6, 14)} - {(x, z) for x in range(2, 9) for z in (11, 12, 13)}, A, [(6, 6), (8, 10)], 0, "leitura", comer)
    p.encher((4, B, 10), (7, B, 10), E.cerca).encher((4, B, 12), (7, B, 12), E.cerca)
    mobiliar(p, E, c, {(x, z) for x in range(4, 11) for z in range(8, 14)} - {(x, z) for x in range(4, 8) for z in (10, 11, 12)}, B, [(8, 11), (7, 8), (10, 12)], 2, "costura", None, prateleiras=1)
    p.encher((10, B, 13), (10, B + 2, 13), "ladder[facing=west]").por(10, B + 3, 13, "waxed_copper_trapdoor[facing=west,half=top,open=false]")
    for x, z, h in ((4, 8, 3), (8, 8, 3), (4, 8, 7), (7, 8, 7), (5, 9, 11), (9, 9, 11)):
        luz(p, x, y + h, z)
    # o telhado: horta, painel, cata-vento e o galo
    for x in range(3, 12):
        for z in range(7, 15):
            if (x, z) != (10, 13) and x in (3, 11) or z in (7, 14):
                p.por(x, T, z, GRADE)
            elif z <= 9 and (x, z) not in ((5, 9), (9, 9)):
                p.por(x, T - 1, z, "grass_block").por(x, T, z, sortear("short_grass*2|wildflowers[flower_amount=4]*3|cornflower|torchflower", acaso(x, 5, z, 2)))
    painel(p, T, *((x, 12) for x in (4, 5, 6))), painel(p, T, *((x, 13) for x in (4, 5, 6)))
    p.por(8, T, 12, COBRE), helice(p, 8, T + 1, 12, 3), p.por(8, T + 4, 12, COBRE), galo(p, 8, T + 5, 12)
    florida(p, 3, A, 4, 3, 3, 2.2), florida(p, 9, A, 4, 8, 2, 1.8), florida(p, 10, A, 10, 6, 2, 1.7), florida(p, 2, B, 6, 7, 3, 2.1), florida(p, 9, T, 8, 5, 3, 2.1)
    # a rua e o fundo
    banco(p, 2, y, 2, "north", "bamboo"), banco(p, 3, y, 2, "north", "bamboo"), p.por(10, y, 2, "barrel[facing=up]").por(10, y + 1, 2, c.flores[2])
    p.por(12, y, 6, "water_cauldron[level=3]").por(12, y, 7, "composter[level=6]").por(12, y, 10, "barrel[facing=up]"), lampiao(p, E, 9, y, 0)
    jardinar(p, 6)
    p.marcar("ponto", 6, y, 1).marcar("quintal", 6, y, 16)
    return p.fechar()


def oficina_de_conserto(c):
    """A oficina em que se leva coisa quebrada e se volta com ela inteira: teto em serra de vidro e painel, bancada, robô no conserto e café na porta."""
    p, y = Peca(17, 17, 19), C + 1
    Y = y + 4
    alicerce(p, E, 1, 3, 15, 17), p.encher((2, C, 4), (14, C, 16), "polished_diorite")
    for h in range(4):
        p.paredes((1, y + h, 3), (15, y + h, 17), ANEL if h < 2 else CAL)
    p.encher((2, y, 4), (14, Y + 2, 16), "air")
    t = Telhado(E, Telha(COBRE))
    for zt in (3, 8, 13):                                                       # cada dente: vidro em pé na frente, painel no lombo
        t.agua(range(1, 16), range(zt, zt + 5), Y, "btbtb", "north")
        p.encher((2, Y, zt), (14, Y + 1, zt), VIDRO), p.encher((1, Y - 1, zt), (15, Y - 1, zt), CAL) if zt > 3 else None
        for x in (1, 15):
            p.encher((x, Y, zt), (x, Y + 1, zt), CAL).encher((x, Y, zt + 1), (x, Y, zt + 2), CAL)
        for x in (5, 8, 11):
            p.encher((x, Y, zt), (x, Y + 1, zt), CAL)
    t.por(p)
    for zt in (3, 8, 13):
        painel(p, Y + 1, *((x, zt + 3) for x in range(2, 15))), painel(p, Y + 2, *((x, zt + 1) for x in range(2, 15) if x != 8))
    # a frente: o vão largo, a porta e a mesa do lado de fora
    p.encher((3, y, 3), (9, y + 2, 3), "air").encher((2, y + 3, 3), (10, y + 3, 3), c.faixa).encher((2, y, 3), (2, y + 2, 3), c.faixa).encher((10, y, 3), (10, y + 2, 3), c.faixa)
    entrada(p, c, 13, 3, gente=2)
    p.encher((2, C, 0), (14, C, 2), E.pedra)
    p.por(5, y, 1, "bamboo_slab[type=top]").por(5, y + 1, 1, "potted_torchflower"), banco(p, 4, y, 1, "east", "bamboo"), banco(p, 6, y, 1, "west", "bamboo")
    # a bancada do meio, o canto do fogo e as peças
    mesa_de_conserto(p, 5, y, 9), p.por(9, y, 9, "waxed_copper_block").por(9, y + 1, 9, "observer[facing=north]").por(9, y, 10, "barrel[facing=up]")
    for z, b in ((5, "smithing_table"), (6, "crafting_table"), (7, "stonecutter[facing=east]"), (9, "blast_furnace[facing=east,lit=true]"), (10, "water_cauldron[level=3]"), (11, "barrel[facing=up]")):
        p.por(2, y, z, b)
    p.por(2, y + 1, 11, c.flores[0]), prateleira(p, E, 2, y + 2, 6, "east", "shears", "copper_nugget", "stick"), prateleira(p, E, 2, y + 2, 5, "east", "copper_nugget", "string", "copper_nugget")
    for z in (6, 7, 9, 10):
        p.por(14, y, z, "barrel[facing=west]").por(14, y + 1, z, "bookshelf" if z % 3 == 0 else "barrel[facing=west]")
    prateleira(p, E, 14, y + 2, 8, "west", "clock", "stick", "copper_nugget"), p.por(14, y, 8, "loom[facing=west]")
    # a casa de quem conserta, nos fundos
    p.encher((2, y, 12), (14, y + 3, 12), CAL).encher((8, y, 12), (8, y + 2, 12), "air").encher((2, y, 12), (7, y, 12), c.faixa).encher((9, y, 12), (14, y, 12), c.faixa).encher((2, C, 13), (14, C, 16), MOSAICO)
    mobiliar(p, E, c, (2, 13, 14, 16), y, [(8, 13)], 2, "leitura", comer)
    for x in (4, 12):
        vidraca(p, x - 1, y + 1, 17, 3)
    for x, z in ((4, 8), (8, 8), (12, 8), (4, 13), (12, 13)):
        luz(p, x, Y - 1, z)
    p.por(8, Y + 2, 3, COBRE), helice(p, 8, Y + 3, 3, 3, raio=1), p.por(8, Y + 6, 3, COBRE), galo(p, 8, Y + 7, 3)
    lampiao(p, E, 0, y, 1), lampiao(p, E, 16, y, 1), florida(p, 16, y, 14, 3, 3, 1.9)
    p.por(0, y, 8, "waxed_copper_block").por(0, y, 9, "barrel[facing=up]").por(0, y, 11, "composter[level=4]"), jardinar(p, 7)
    p.marcar("ponto", 8, y, 1).marcar("ponto", 7, y, 7)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def estacao_do_bonde(c):
    """A estação: o bonde de sol parado no trilho de grama, a cobertura em onda e a casinha de quem cuida da linha."""
    p, y = Peca(17, 15, 18), C + 1
    # a linha
    for x in range(17):
        for z in range(11, 15):
            p.encher((x, 0, z), (x, C - 1, z), E.base).por(x, C, z, "grass_block")
        for z in (12, 13):
            p.por(x, y, z, "rail[shape=east_west]")
    # a plataforma, com a rampa
    p.encher((0, 0, 7), (16, C, 10), E.base).encher((0, y, 7), (16, y, 9), CAL).encher((0, y, 10), (16, y, 10), "yellow_terracotta")
    p.encher((8, C, 0), (16, C, 6), E.pedra).encher((8, y, 6), (16, y, 6), CAL + "_slab[type=bottom]")
    # o bonde: onze de comprido, de bico redondo
    p.encher((3, y, 11), (13, y, 14), COBRE)
    for x in range(3, 14):
        for z in range(11, 15):
            na_ponta, no_lado = x in (3, 13), z in (11, 14)
            p.por(x, y + 1, z, c.faixa if na_ponta or no_lado else "air").por(x, y + 2, z, VIDRO if na_ponta or no_lado else "air")
            p.por(x, y + 3, z, CAL + "_slab[type=top]" if not (na_ponta and no_lado) else "air")
    for x in (3, 13):
        for z in (11, 14):
            p.por(x, y, z, COBRE + "_stairs[facing=%s,half=top]" % ("east" if x == 3 else "west")).por(x, y + 1, z, "air").por(x, y + 2, z, "air")
        p.por(x, y + 1, 12, CAL).por(x, y + 1, 13, CAL)
    for x in (6, 10):
        p.encher((x, y + 1, 11), (x, y + 2, 11), "air")
    for x in (4, 5, 7, 8, 9, 11, 12):
        assento(p, x, y + 1, 13, "north", "bamboo")
    painel(p, y + 4, *((x, z) for x in range(4, 13) for z in (12, 13)))
    # a cobertura: duas árvores de cobre seguram a onda
    for x in range(17):
        h = y + 6 + round(2 * 1.2 * math.sin((x - 1) / 16 * 2 * math.pi)) / 2
        for z in range(7, 13):
            inteiro = int(h)
            p.por(x, inteiro, z, VIDRO if x % 4 == 2 and h == inteiro else CAL + "_slab[type=%s]" % ("top" if h > inteiro else "bottom"))
    for x in (4, 12):
        topo = max(h for h in range(y + 3, y + 9) if p.ver(x, h, 8) is not None)
        p.encher((x, y + 1, 8), (x, topo - 1, 8), COBRE)
        for l, (a, b) in PASSO.items():
            p.por(x + a, topo - 1, 8 + b, "%s_stairs[facing=%s,half=top]" % (COBRE, OPOSTO[l]))
        luz(p, x, y + 3, 8)
    for x in (1, 2, 7, 8, 9, 14, 15):
        banco(p, x, y + 1, 7, "south", "bamboo")
    p.por(16, y + 1, 7, "barrel[facing=up]").por(16, y + 2, 7, "potted_torchflower").por(0, y + 1, 7, "barrel[facing=up]").por(0, y + 1, 8, "barrel[facing=up]").por(0, y + 2, 7, "barrel[facing=up]")
    # a casinha, de telhado plantado
    alicerce(p, E, 1, 1, 7, 6), p.encher((2, C, 2), (6, C, 5), MOSAICO)
    p.paredes((1, y, 1), (7, y + 3, 6), CAL).encher((2, y, 2), (6, y + 3, 5), "air").paredes((1, y + 3, 1), (7, y + 3, 6), c.faixa)
    entrada(p, c, 4, 1, gente=2), vidraca(p, 1, y + 1, 3, 2, 2, "z"), vidraca(p, 3, y + 2, 6, 3, 1)
    mobiliar(p, E, c, (2, 2, 6, 5), y, [(4, 2)], 2, "leitura", None, prateleiras=1), luz(p, 2, y + 3, 1), luz(p, 6, y + 3, 1)
    teto_verde(p, 1, 1, 7, 6, y + 4, 4), florida(p, 5, y + 5, 3, 5, 2, 1.8)
    # o fim da linha é jardim
    p.encher((0, C, 15), (16, C, 15), CAL)
    for x in range(17):
        p.por(x, C, 16, "grass_block").por(x, y, 16, sortear("flowering_azalea*2|azalea|wildflowers[flower_amount=4]*2|torchflower", acaso(x, 0, 16, 3)))
    lampiao(p, E, 9, y, 1), lampiao(p, E, 16, y, 1), florida(p, 14, y, 3, 5, 3, 2.3)
    ladrilho(p, 10, C, 2, 2), jardinar(p, 8)
    p.marcar("ponto", 11, y, 2).marcar("ponto", 6, y + 1, 9).marcar("ponto", 11, y + 1, 9)
    return p.fechar()


MORRO = (1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 9)


def casas_no_morro(c):
    """Três casas debaixo do mesmo telhado de grama, que começa no chão e sobe feito morro: quem quer vista vai andando até lá em cima."""
    p, y, volta = Peca(19, 19, 17), C + 1, E.cores.index(c)
    F, N = 3, 13                                                                # a frente e o fundo
    for x, h in enumerate(MORRO):
        for z in range(F, N + 1):
            p.encher((x, 0, z), (x, C, z), E.base)
            if x < 4:
                p.encher((x, y, z), (x, y + h - 1, z), "dirt")
            na_beira = z in (F, N)
            p.por(x, y + h - 1, z, COBRE if na_beira and x > 3 else "grass_block")
            if na_beira and x > 3:
                p.encher((x, y, z), (x, y + h - 2, z), CAL)
    for i, (a, b) in enumerate(((4, 9), (9, 14), (14, 18))):
        k, m = E.cores[(volta + i) % 4], (7, 11, 16)[i]
        for x in (a, b):
            for z in range(F + 1, N):
                p.encher((x, y, z), (x, y + MORRO[x] - 2, z), CAL)
        for x in range(a + 1, b):
            for z in range(F + 1, N):
                p.por(x, C, z, MOSAICO).encher((x, y, z), (x, y + MORRO[x] - 2, z), "air") if MORRO[x] > 1 else None
        entrada(p, k, m, F, gente=1 + (i > 0), porta_=i)
        p.encher((a + 1, y, 8), (b - 1, y + MORRO[a + 1] - 2, 8), CAL)           # a parede do quarto
        for x in range(a + 2, b):
            p.encher((x, y, 8), (x, y + MORRO[x] - 2, 8), CAL)
        p.encher((m, y, 8), (m, y + 1, 8), "air")
        mobiliar(p, E, k, (a + 1, F + 1, b - 1, 7), y, [(m, F + 1), (m, 7)], 0, ("barro", "leitura", "costura")[i], None if i != 1 else comer, prateleiras=1, semente=i)
        mobiliar(p, E, k, (a + 1, 9, b - 1, N - 1), y, [(m, 9)], 1 + (i > 0), "pao", None, prateleiras=1, semente=i + 3)
        for z in (5, 11):
            luz(p, a, y + min(MORRO[a] - 2, 3), z) if i else luz(p, b, y + 2, z)
    vidraca(p, 12, y + 1, N, 2), vidraca(p, 7, y + 1, N, 1), vidraca(p, 15, y + 1, N, 2), vidraca(p, 15, y + 4, F, 3, 3), vidraca(p, 11, y + 4, F, 3, 1), vidraca(p, 18, y + 1, 5, 2, 2, "z"), vidraca(p, 18, y + 4, 5, 6, 3, "z")
    for x, z in ((7, 6), (7, 11), (12, 6), (12, 11), (16, 6), (16, 11)):          # as claraboias, rentes à grama
        p.por(x, y + MORRO[x] - 1, z, VIDRO)
    # em cima do morro: capim, flor, árvore e o banco da vista
    for x, h in enumerate(MORRO):
        for z in range(F, N + 1):
            t = y + h
            if z in (F, N) and x > 5 or x == 18:
                p.por(x, t, z, sortear(FOLHAS, acaso(x, 3, z, 4)))
            elif p.ver(x, t - 1, z)[0].endswith("grass_block") and z != 9 and acaso(x, 1, z, 6) < .42:
                p.por(x, t, z, sortear("short_grass*5|wildflowers[flower_amount=4]*4|oxeye_daisy|cornflower|torchflower", acaso(x, 2, z, 6)))
    florida(p, 15, y + 8, 5, 3, 3, 2.2) if p.ver(15, y + 7, 5)[0].endswith("grass_block") else None
    banco(p, 17, y + 9, 8, "west", "bamboo"), banco(p, 17, y + 9, 10, "west", "bamboo"), p.por(17, y + 9, 9, "air")
    # a rua e os fundos
    p.encher((4, C, 0), (18, C, 2), E.rua)
    for x in (9, 13, 14):
        banco(p, x, y, 1, "north", "bamboo") if x != 13 else p.por(x, y, 1, "barrel[facing=up]")
    p.por(18, y, 2, "barrel[facing=up]").por(18, y + 1, 2, "potted_torchflower"), varal(p, E, 5, y, 15, 5, ("white", "yellow", "cyan", "pink")), p.por(13, y, 15, "water_cauldron[level=3]").por(14, y, 15, "composter[level=6]").por(12, y, 15, "barrel[facing=up]")
    lampiao(p, E, 4, y, 0), lampiao(p, E, 18, y, 0), jardinar(p, 9)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 14, y, 0).marcar("ponto", 16, y + 9, 9)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a árvore de sol
def arvore_de_sol(c):
    """A árvore de sol: tronco oco de cobre com escada por dentro, varanda no meio e uma copa de painéis aberta feito flor, que brilha de verde à noite."""
    p, y = Peca(21, 29, 19), C + 1
    X, Z, D = 10, 9, y + 10
    for x in range(21):
        for z in range(19):
            d = math.hypot(x - X, z - Z)
            if d < 3.4 or 5.4 < d < 7.2:
                p.por(x, C, z, E.pedra)
            elif d < 5.5:
                p.por(x, C, z, "grass_block").por(x, y, z, sortear("wildflowers[flower_amount=4]*5|torchflower*2|cornflower*2|short_grass*3|flowering_azalea", acaso(x, 0, z, 2)))
    p.encher((9, C, 0), (11, C, 8), E.pedra), p.encher((9, y, 0), (11, y, 6), "air")
    # o tronco, com a porta e a escada de mão
    for dx, dz in disco(1.5):
        if dx or dz:
            p.encher((X + dx, 0, Z + dz), (X + dx, y + 15, Z + dz), COBRE)
        else:
            p.encher((X, 0, Z), (X, C, Z), E.base).encher((X, y, Z), (X, D, Z), "ladder[facing=north]").encher((X, D + 1, Z), (X, D + 2, Z), "air").encher((X, D + 3, Z), (X, y + 15, Z), COBRE)
    p.encher((X, y, Z - 1), (X, y + 1, Z - 1), "air").encher((X, D + 1, Z - 1), (X, D + 2, Z - 1), "air")
    # a varanda do meio
    for dx, dz in disco(4.5) - disco(1.5):
        p.por(X + dx, D, Z + dz, COBRE if (dx, dz) in aro(4.5) else "bamboo_planks")
        if (dx, dz) in aro(4.5):
            p.por(X + dx, D + 1, Z + dz, GRADE)
    p.por(X + 3, D + 1, Z + 1, "bamboo_stairs[facing=east]").por(X + 3, D + 1, Z, "bamboo_stairs[facing=east]").por(X - 3, D + 1, Z + 1, "composter[level=8]").por(X - 3, D + 2, Z + 1, "potted_torchflower")
    for dx, dz in ((3, 0), (-3, 0), (0, 3), (2, -2), (-2, -2)):
        p.por(X + dx, D - 1, Z + dz, E.luz + "[hanging=true]")
    # as doze nervuras, que se abrem no alto
    raio = lambda t: 1.6 + 7.3 * t ** 1.6                                        # t: de 0, em cima da varanda, a 1, na ponta
    altura = lambda d: y + 13 + 7 * min(1, max(0, (d - 1.6) / 7.3)) ** .625
    for dx, dz in sorted(disco(9.2) - disco(2.9)):                               # a copa: pétalas de painel, uma sim e uma não
        d, k = math.hypot(dx, dz), (math.atan2(dz, dx) / (2 * math.pi) * 12) % 12
        h = int(altura(d))
        meio = abs(k % 2 - 1)                                                    # 0 no meio da pétala, 1 no vão
        if d > 5.6 and meio < .62:
            p.por(X + dx, h, Z + dz, VERDE + "_slab[type=top]")
            if d > 6.6:
                painel(p, h + 1, (X + dx, Z + dz))
        elif d > 8.3:
            p.por(X + dx, h, Z + dz, VERDE + "_slab[type=top]")
    for k in range(12):
        a = k * math.pi / 6
        for i in range(73):
            t = i / 72
            q = (X + round(raio(t) * math.cos(a)), int(y + 13 + 7 * t), Z + round(raio(t) * math.sin(a)))
            if p.dentro(*q) and (p.ver(*q) is None or p.ver(*q)[0].endswith("slab")):
                p.por(*q, COBRE if k % 2 else VERDE)
        q = (X + round(8 * math.cos(a)), int(altura(8)) - 1, Z + round(8 * math.sin(a)))
        if p.ver(*q) is None:
            p.por(*q, "verdant_froglight")
    # folha que sobe pelo tronco
    for h in range(y, y + 15):
        for dx, dz in disco(2.3) - disco(1.5):
            if acaso(dx, h, dz, 8) < .34 - .012 * (h - y) and p.ver(X + dx, h, Z + dz) is None and not (dz < 0 and abs(dx) < 2 and h < y + 4):
                p.por(X + dx, h, Z + dz, sortear(FOLHAS, acaso(dx, h, dz, 9)))
    p.encher((X, y + 16, Z), (X, y + 20, Z), COBRE), galo(p, X, y + 21, Z)
    # em volta: o lago, os bancos e as mudas
    for x in range(1, 5):
        for z in range(12, 17):
            d = math.hypot(x - 2.5, z - 14)
            if d < 1.9:
                p.por(x, C, z, "water").por(x, C - 1, z, "mud")
            elif d < 2.8:
                p.por(x, C, z, CAL)
    p.por(2, y, 15, "lily_pad"), banco(p, 6, y, 2, "east", "bamboo"), banco(p, 6, y, 3, "east", "bamboo"), banco(p, 14, y, 2, "west", "bamboo"), banco(p, 14, y, 3, "west", "bamboo")
    p.por(17, y, 14, "composter[level=8]").por(18, y, 14, "barrel[facing=up]").por(17, y, 15, "moss_block").por(17, y + 1, 15, "azalea").por(18, y, 15, "moss_block").por(18, y + 1, 15, "flowering_azalea"), servico(p, "energia", 10, y, 10)
    girassol(p, 3, y, 3), girassol(p, 17, y, 4), girassol(p, 4, y, 4), girassol(p, 16, y, 3)
    ladrilho(p, 10, C, 2), lampiao(p, E, 8, y, 0), lampiao(p, E, 12, y, 0), jardinar(p, 10)
    p.marcar("ponto", 10, y, 4).marcar("ponto", 16, y, 8).marcar("ponto", 4, y, 8)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_da_cupula(c):
    """O terreiro dos galetos: uma cúpula só de nervura, com planta subindo por trás e o alto aberto para o canto da manhã."""
    p, y = Peca(15, 14, 15), C + 1
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if d < 5.4:
                p.por(x, C, z, E.roda if d < 4.4 else E.aro)
    forma = abaulado([(7, 8, 6.4)])
    for a in range(8):                                                          # oito nervuras que se fecham para o alto e um anel aberto
        ang, antes = (a + .5) * math.pi / 4, None
        for k in range(6):
            r = 6.4 * math.sqrt(1 - (k / 6.8) ** 2)
            q = 7 + round(r * math.cos(ang)), 8 + round(r * math.sin(ang))
            for x, z in {q, antes or q} if k > 3 else {q}:
                p.por(x, y + k, z, COBRE)
            antes = q
    for dx, dz in aro(4.3):
        p.por(7 + dx, y + 5, 8 + dz, VERDE)
    for (x, z), h in forma.items():                                             # a trepadeira toma a metade de trás
        d = math.hypot(x - 7, z - 8)
        if z > 9 and d > 4.6 and h < 5:
            for k in range(int(min(forma.get((x + a, z + b), 0) for a, b in PASSO.values())), int(h) + 1):
                if p.ver(x, y + k, z) is None and acaso(x, k, z, 5) < .62 and p.dentro(x, y + k, z):
                    p.por(x, y + k, z, sortear(FOLHAS, acaso(x, k, z, 6)))
    poleiro(p, E, 7, y, 11, "north", 2)
    p.por(5, y, 12, "hay_block[axis=x]").por(9, y, 12, "hay_block[axis=z]").por(4, y, 11, "barrel[facing=up]").por(10, y, 11, "water_cauldron[level=3]").por(3, y, 10, "composter[level=6]").por(11, y, 10, "composter[level=8]")
    banco(p, 2, y, 6, "east", "bamboo"), banco(p, 2, y, 7, "east", "bamboo"), banco(p, 12, y, 6, "west", "bamboo"), banco(p, 12, y, 7, "west", "bamboo")
    p.encher((6, C, 0), (8, C, 1), E.rua), lampiao(p, E, 4, y, 1), lampiao(p, E, 10, y, 1), jardinar(p, 11)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 9, y, 7)
    return p.fechar()


def horta_de_painel(c):
    """A horta debaixo dos painéis: a sombra que passa guarda a água da terra, e a mesma roça dá comida e luz."""
    p, y = Peca(15, 10, 15), C + 1
    p.encher((6, C, 0), (8, C, 14), E.rua)
    canteiros = (("carrots[age=7]", "wheat[age=7]"), ("potatoes[age=7]", "beetroots[age=3]"), ("wheat[age=6]", "carrots[age=7]"))
    for k, z0 in enumerate((3, 7, 11)):
        for x0, x1, lado in ((1, 5, 0), (9, 13, 1)):
            planta = canteiros[k][lado]
            for z in (z0, z0 + 1):
                for x in range(x0, x1 + 1):
                    agua = x == (x0 + x1) // 2 and z == z0
                    p.por(x, C, z, "water" if agua else "farmland[moisture=7]")
                    p.por(x, C - 1, z, "dirt")
                    if not agua:
                        p.por(x, y, z, planta)
            for x in (x0, x1):                                                  # a mesa de painéis, inclinada para o sol
                p.encher((x, y, z0 + 2), (x, y + 2, z0 + 2), E.cerca)
            for x in range(x0, x1 + 1):
                p.por(x, y + 3, z0 + 2, VERDE + "_slab[type=bottom]").por(x, y + 2, z0 + 1, VERDE + "_slab[type=top]").por(x, y + 2, z0, VERDE + "_slab[type=bottom]")
            painel(p, y + 3, *((x, z0 + 1) for x in range(x0, x1 + 1)))
    p.por(5, y, 1, "barrel[facing=up]").por(4, y, 1, "composter[level=6]").por(9, y, 1, "water_cauldron[level=3]"), banco(p, 11, y, 1, "north", "bamboo"), banco(p, 12, y, 1, "north", "bamboo"), p.por(3, y, 1, "composter[level=8]")
    for x in (0, 14):
        girassol(p, x, y, 1), girassol(p, x, y, 6), girassol(p, x, y, 10)
    lampiao(p, E, 5, y, 6), lampiao(p, E, 9, y, 10), jardinar(p, 12), ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 5).marcar("ponto", 7, y, 13)
    return p.fechar()


def praca_de_brincar(c):
    """A pracinha das crianças: escorregador de casulo, balanço, rampa de rodinha e caixa de areia, com sombra para quem espera."""
    p, y = Peca(15, 14, 15), C + 1
    p.encher((6, C, 0), (8, C, 3), E.rua)
    for x in range(15):                                                         # o piso macio, em manchas de cor
        for z in range(3, 14):
            for cx, cz, r, cor in ((4, 9, 3.6, "yellow_terracotta"), (11, 10, 3.2, "pink_terracotta"), (10, 5, 3.4, "calcite")):
                if math.hypot(x - cx, z - cz) < r:
                    p.por(x, C, z, cor)
    # o escorregador
    for x, z in ((3, 10), (5, 10), (3, 12), (5, 12)):
        p.encher((x, y, z), (x, y + 2, z), COBRE).encher((x, y + 4, z), (x, y + 5, z), GRADE)
    p.encher((3, y + 3, 10), (5, y + 3, 12), COBRE)
    casco(p, abaulado([(4, 11, 1.6)]), y + 6, Telha(VERDE))
    p.encher((4, y, 12), (4, y + 2, 12), COBRE).encher((4, y, 13), (4, y + 3, 13), "ladder[facing=south]")
    for i in range(3):                                                          # desce para o norte
        p.por(4, y + 3 - i, 9 - i, CAL + "_slab[type=bottom]").por(4, y + 2 - i, 9 - i, CAL + "_slab[type=top]")
    p.por(4, y, 6, CAL + "_slab[type=bottom]")
    # os balanços
    for x in (9, 13):
        p.encher((x, y, 11), (x, y + 3, 11), ESTEIO + "[axis=y]")
    p.encher((9, y + 4, 11), (13, y + 4, 11), ESTEIO + "[axis=x]")
    for x in (10, 12):
        p.encher((x, y + 1, 11), (x, y + 3, 11), "iron_chain[axis=y]").por(x, y, 11, "bamboo_slab[type=top]")
    # a rampa de rodinha e a caixa de areia
    for x in range(9, 13):
        p.por(x, y, 3, CAL + "_stairs[facing=north]").por(x, y, 7, CAL + "_stairs[facing=south]").por(x, y, 2, CAL).por(x, y, 8, CAL)
    for x in range(0, 4):
        for z in range(3, 7):
            p.por(x, C, z, "sand") if 0 < x < 3 and 3 < z < 6 else p.por(x, C, z, CAL)
    p.por(1, y, 5, "sandstone_wall").por(2, y, 4, "flower_pot")
    florida(p, 13, y, 13, 4, 3, 2.2), florida(p, 1, y, 13, 6, 3, 2.1)
    banco(p, 5, y, 1, "east", "bamboo"), banco(p, 5, y, 2, "east", "bamboo"), banco(p, 7, y, 13, "north", "bamboo"), banco(p, 8, y, 13, "north", "bamboo")
    lampiao(p, E, 9, y, 0), lampiao(p, E, 6, y, 13), jardinar(p, 13), ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 5).marcar("ponto", 8, y, 9)
    return p.fechar()


FOLHA_DE_CURA = ("...#+", ".##++", "###+.", "##++.", "#....")


def casa_do_cuidado(c):
    """A clínica-jardim: uma roda branca com uma árvore no meio, teto de vidro e, na fachada, a folha verde de quem cuida."""
    p, y = Peca(13, 15, 16), C + 1
    dentro = bolhas(p, E, [(6, 10, 5.5)], y, 4, CAL, {0: c.faixa, -1: c.faixa})
    casco(p, abaulado([(6, 10, 5.5)], "baixa"), y + 4, lambda x, z: VIDRO if math.hypot(x - 6, z - 10) < 3.4 else Telha(CAL))
    p.encher((0, 0, 1), (12, C - 1, 4), E.base).encher((0, C, 1), (12, C, 4), "polished_diorite")
    entrada(p, c, 6, 5, gente=0), p.encher((5, C, 0), (7, C, 0), E.pedra)
    vidraca(p, 1, y + 1, 9, 3, 2, "z"), vidraca(p, 11, y + 1, 9, 3, 2, "z"), vidraca(p, 5, y + 1, 15, 3)
    # o toldo da frente, com a folha em pé em cima dele
    for x in (0, 12):
        p.encher((x, y, 1), (x, y + 2, 1), ESTEIO + "[axis=y]")
    for x in range(13):
        for z in range(1, 5):
            if p.ver(x, y + 3, z) is None:
                p.por(x, y + 3, z, CAL + "_slab[type=top]" if z > 1 else c.faixa)
    for i, linha in enumerate(FOLHA_DE_CURA):
        for k, b in enumerate(linha):
            if b != ".":
                p.por(8 - k, y + 8 - i, 2, "lime_concrete" if b == "#" else "green_concrete")
    for x in (1, 2, 3, 9, 10, 11):
        p.por(x, y + 4, 2, sortear(FOLHAS, acaso(x, 0, 2, 3)))
    banca(p, "benzedeira", 3, y, 2)
    p.por(2, y, 2, CAL + "_slab[type=top]").por(2, y + 1, 2, "potted_flowering_azalea_bush").por(4, y, 2, CAL + "_slab[type=top]").por(4, y + 1, 2, "potted_fern").por(1, y, 4, "barrel[facing=up]").por(1, y + 1, 4, "potted_azalea_bush")
    banco(p, 9, y, 4, "north", "bamboo"), banco(p, 10, y, 4, "north", "bamboo"), p.por(11, y, 4, "flowering_azalea").por(11, C, 4, "moss_block")
    # dentro: a árvore no meio, os leitos de descanso e a prateleira de chá
    for dx, dz in disco(1.5):
        p.por(6 + dx, C, 10 + dz, "grass_block").por(6 + dx, y, 10 + dz, sortear("fern*2|short_grass|lily_of_the_valley|flowering_azalea", acaso(dx, 0, dz, 4)))
    florida(p, 6, y, 10, 5, 3, 1.9)
    cama(p, 2, y, 11, "south", "white"), cama(p, 10, y, 11, "south", c.pano)
    p.por(3, y, 7, "brewing_stand").por(9, y, 7, "water_cauldron[level=3]").por(2, y, 8, "barrel[facing=up]").por(2, y + 1, 8, "potted_fern").por(10, y, 8, "bookshelf").por(10, y + 1, 8, c.flores[0]).por(4, y, 14, "barrel[facing=up]").por(8, y, 14, "barrel[facing=up]").por(8, y + 1, 14, c.flores[1])
    for x, z in ((2, 6), (10, 6), (2, 14), (10, 14)):
        if (x, z) not in dentro and p.ver(x, y + 2, z) is not None:
            luz(p, x, y + 2, z)
    lampiao(p, E, 12, y, 0) if p.ver(12, y, 0) is None else None
    jardinar(p, 14)
    p.marcar("ponto", 7, y, 1)
    return p.fechar()


def impressora_de_casa(c):
    """A pracinha da obra: a máquina de três pernas põe a casa em pé, camada por camada, e a rua senta para ver."""
    p, y = Peca(17, 17, 17), C + 1
    X, Z = 8, 9
    for x in range(17):
        for z in range(17):
            if math.hypot(x - X, z - Z) < 7.6 and acaso(x, 0, z, 5) < .94:
                p.por(x, C, z, E.rua)
    bolhas(p, E, [(X, Z, 4.5)], y, 3, ANEL)
    p.encher((X, y, Z - 4), (X, y + 2, Z - 4), "air")
    for dx, dz in aro(4.5):                                                     # a camada de cima ainda está pela metade
        volta = math.degrees(math.atan2(dz, dx)) % 360
        if 300 <= volta or volta < 130:
            p.por(X + dx, y + 3, Z + dz, ANEL)
        elif volta < 160:
            p.por(X + dx, y + 3, Z + dz, "mud_brick_slab[type=bottom]")
        if (dx + 2 * dz) % 3 == 0 and (dx, dz) != (0, -4):
            servico(p, "obra", X + dx, y, Z + dz)
    H = y + 10
    for x, z in ((8, 16), (1, 5), (15, 5)):                                     # as três pernas
        p.encher((x, 0, z), (x, C, z), E.base).por(x, y, z, COBRE).encher((x, y + 1, z), (x, H - 1, z), "waxed_copper_grate").por(x, H, z, COBRE)
        n = max(abs(x - X), abs(z - Z))
        for i in range(1, n):
            p.por(round(x + (X - x) * i / n), H, round(z + (Z - z) * i / n), COBRE + "_slab[type=bottom]")
    p.por(X, H, Z, "waxed_copper_block")
    bx, bz = X + round(4.4 * math.cos(math.radians(150))), Z + round(4.4 * math.sin(math.radians(150)))
    for i in range(1, 5):                                                       # o braço vai até o ponto em que ela está imprimindo
        p.por(round(X + (bx - X) * i / 4), H - 1, round(Z + (bz - Z) * i / 4), VERDE)
    p.por(X, H - 1, Z, VERDE).encher((bx, y + 5, bz), (bx, H - 2, bz), GRADE).por(bx, y + 4, bz, "end_rod[facing=down]")
    # o barro que ela come, a bancada e a água
    p.encher((13, y, 12), (14, y, 14), "packed_mud").encher((13, y + 1, 13), (14, y + 1, 14), "packed_mud").por(12, y, 14, "water_cauldron[level=3]").por(12, y, 15, "barrel[facing=up]").por(14, y, 10, "crafting_table").por(14, y, 9, "stonecutter[facing=west]")
    servico(p, "mina", 13, y, 12), p.por(X + 1, y, Z + 1, "barrel[facing=up]").por(X - 2, y, Z + 1, "scaffolding[distance=0,bottom=false]").por(X - 2, y + 1, Z + 1, "scaffolding[distance=0,bottom=false]")
    for x, lado in ((4, "south"), (5, "south"), (11, "south"), (12, "south")):
        banco(p, x, y, 1, lado, "bamboo")
    banco(p, 0, y, 9, "east", "bamboo"), banco(p, 0, y, 10, "east", "bamboo"), banco(p, 16, y, 8, "west", "bamboo"), banco(p, 16, y, 7, "west", "bamboo")
    florida(p, 2, y, 14, 4, 3, 2.1), flor_de_sol(p, 14, y, 2, 0, 4)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.rua), jardinar(p, 15), ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 4, y, 3).marcar("ponto", 12, y, 3)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def cupulinha(c):
    """A casa mais simples de imprimir: uma cúpula só, claraboia no alto e uma volta de prateleira por dentro."""
    p, y = Peca(9, 13, 10), C + 1
    dentro = bolhas(p, E, [(4, 5, 4.5)], y, 2, ANEL)
    casco(p, abaulado([(4, 5, 4.5)]), y + 2, lambda x, z: VIDRO if math.hypot(x - 4, z - 5) < 1.2 else CUPULA)
    p.encher((3, y, 1), (5, y + 2, 1), c.faixa), porta(p, 4, y, 1, "north", c.porta)
    vidraca(p, 0, y + 1, 4, 3, 1, "z"), vidraca(p, 8, y + 1, 4, 3, 1, "z")
    p.por(2, y, 8, "barrel[facing=up]").por(2, y + 1, 8, c.flores[0]).por(6, y, 8, "bookshelf").por(6, y + 1, 8, "waxed_copper_lantern").por(1, y, 7, "crafting_table").por(7, y, 3, "smoker[facing=west,lit=false]").por(1, y, 3, "decorated_pot"), cama(p, 4, y, 7, "south", c.pano)
    p.por(4, y, 4, c.pano + "_carpet").por(4, y, 5, c.pano + "_carpet").por(3, y, 5, "white_carpet").por(5, y, 5, "white_carpet")
    return p


def cata_vento(c):
    """O cata-vento da base: três pás brancas no alto de uma torre de cobre que sai do teto de uma oficininha redonda, com painel em volta."""
    p, y = Peca(9, 21, 8), C + 1
    X, Z = 4, 4
    bolhas(p, E, [(X, Z, 3.5)], y, 3, ANEL, {-1: c.faixa})
    p.encher((X - 1, y, 1), (X + 1, y + 2, 1), c.faixa), porta(p, X, y, 1, "north", c.porta)
    vidraca(p, X - 3, y + 1, Z - 1, 3, 1, "z"), vidraca(p, X + 3, y + 1, Z - 1, 3, 1, "z")
    for x, z in disco(3.5):
        p.por(X + x, y + 3, Z + z, COBRE if (x, z) in aro(3.5) else "bamboo_planks")
        if (x, z) in aro(3.5):
            p.por(X + x, y + 4, Z + z, GRADE)
    p.encher((X, y, Z), (X, y + 12, Z), COBRE), painel(p, y + 4, (X - 1, Z + 1), (X, Z + 1), (X + 1, Z + 1), (X - 1, Z), (X + 1, Z))
    p.por(X, y + 12, Z + 1, CAL).por(X, y + 12, Z - 1, "waxed_copper_block")     # a cabeça, com o miolo das pás na frente
    p.encher((X, y + 13, Z - 1), (X, y + 15, Z - 1), CAL).por(X, y + 16, Z - 1, CAL + "_slab[type=bottom]")
    for d in (-1, 1):
        p.por(X + d, y + 11, Z - 1, CAL).por(X + 2 * d, y + 11, Z - 1, CAL + "_slab[type=bottom]").por(X + 2 * d, y + 10, Z - 1, CAL + "_slab[type=top]").por(X + 3 * d, y + 10, Z - 1, CAL).por(X + 4 * d, y + 9, Z - 1, CAL + "_slab[type=top]")
    p.por(X - 2, y, Z + 1, "barrel[facing=up]").por(X - 2, y + 1, Z + 1, c.flores[0]).por(X, y, Z + 2, "crafting_table").por(X + 2, y, Z + 1, "stonecutter[facing=west]").por(X + 2, y, Z, "waxed_copper_lantern").por(X - 1, y, Z + 2, "bookshelf").por(X - 1, y + 1, Z + 2, "potted_fern")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:mushroom_fields", "minecraft:plains", "minecraft:sunflower_plains")
CASAS = dict(casa_impressa=casa_impressa, estufa_de_morar=estufa_de_morar, sobrado_bosque=sobrado_bosque, oficina_de_conserto=oficina_de_conserto)
GRANDES = dict(estacao_do_bonde=estacao_do_bonde, casas_no_morro=casas_no_morro)
MARCO = arvore_de_sol
TERREIRO = terreiro_da_cupula
VERDES = dict(horta_de_painel=horta_de_painel, praca_de_brincar=praca_de_brincar)
BENZEDEIRA = casa_do_cuidado
PRACINHA = impressora_de_casa
PLANTAS = dict(cupulinha=cupulinha, cata_vento=cata_vento)
