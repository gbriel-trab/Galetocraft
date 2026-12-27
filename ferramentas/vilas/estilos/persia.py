"""A Pérsia da beira do deserto: a cidade de barro que guarda a água embaixo da terra e pega o vento lá no alto. Casa de pátio com tanque e romã, a
aldeia vermelha onde o telhado de um é o quintal do outro, a casa da chuva do norte e a tenda preta de quem anda com o rebanho.

Ficam de fora minarete, cúpula de mesquita, letra árabe, lua crescente, punhal, lâmpada mágica e tapete voador: aqui mora tecelã, cavador de canal,
padeira e plantador de açafrão. A pesquisa e os endereços dela estão na documentação do povo.
"""
from ..formas import arco, coluna, cupula, escadaria, parede_redonda, portico, terraco
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..partes import canal, cobrir, jarros, sombra, subida, tear_no_chao
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada, tanque
from .. import barracas

C = CHAO
_PALHA = "brown_mushroom_block[down=false,east=false,north=false,south=false,up=false,west=false]"
KAH = mistura(_PALHA + "*15|packed_mud")                                       # o barro com palha picada, da cor do trigo
PE = mistura("mud_bricks*4|packed_mud")
RUBRO = mistura("terracotta*5|orange_terracotta*2|packed_mud")                  # o barro vermelho da serra
TIJOLO = mistura("mud_bricks*5|smooth_sandstone")
CUPULA = Telha("mud_brick")
AZUL, ESCURO, CLARO = "waxed_oxidized_cut_copper", "blue_terracotta", "smooth_sandstone"
VITRAL = ("red", "blue", "yellow", "lime", "orange", "light_blue")
MADEIRA = "stripped_spruce_log"


# ------------------------------------------------------------------ partes
def friso(cor, k=0):
    """A fiada de azulejo no alto da parede: um de cor, um de barro."""
    return lambda x, y, z: cor if (x + z + k) % 2 else CLARO


def cela(p, c, x0, z0, x1, z1, y=C + 1, alto=4, pano=KAH, barra=None, piso=None):
    """Um cômodo de barro com palha, com o pé de tijolo cru. Por dentro fica ar."""
    alicerce(p, E, x0, z0, x1, z1, y - 1)
    p.encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), piso or E.piso).encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), pano).paredes((x0, y, z0), (x1, y, z1), PE)
    if barra:
        p.paredes((x0, y + alto - 1, z0), (x1, y + alto - 1, z1), friso(barra, x0 + z0))


def laje(p, x0, z0, x1, z1, y, vaos=(), pano=KAH):
    """O terraço de barro alisado, com a mureta em volta."""
    terraco(p, E, x0, z0, x1, z1, y, KAH if pano is KAH else "packed_mud", pano, "mud_brick", vaos)
    p.limpar((x0, y + 1, z0), (x1, y + 4, z1))


def vao(p, x, z, y=C + 1, alto=2):
    p.encher((x, y, z), (x, y + alto - 1, z), "air")


def orsi(p, x0, x1, y, z, alto, jeito="ogiva", k=0):
    """A janela de vidrinhos de cor, com o arco em ponta: de manhã ela pinta o tapete."""
    antes = {(x, h) for x in range(x0, x1 + 1) for h in range(alto)}
    arco(p, x0, x1, y, z, alto, KAH, "mud_brick", jeito)
    for x, h in antes:
        if (p.ver(x, y + h, z) or ("minecraft:air",))[0] == "minecraft:air":
            p.por(x, y + h, z, VITRAL[(x - x0 + 2 * h + k) % len(VITRAL)] + "_stained_glass_pane")


def fresta(p, x, y, z, lado, larg=1):
    """Janelinha alta de treliça de madeira."""
    a, b = PASSO[horario(lado)]
    for i in range(larg):
        p.por(x + abs(a) * i, y, z + abs(b) * i, "spruce_trapdoor[facing=%s,half=bottom,open=true]" % lado)


def domo(p, cx, cz, y, r=2.5, jeito="baixa", furo=True):
    """A cúpula baixa do teto, com o furo de luz no meio, tampado de vidro."""
    topo = cupula(p, cx, cz, y, r, CUPULA, jeito)
    if furo:
        p.por(cx, topo - 1, cz, "light_blue_stained_glass")
    return topo


def pega_vento(p, cx, cz, y, alto, r=1, cor=AZUL, varas=True):
    """A torre de vento: pilares de barro em pé com frestas compridas entre eles, a fiada azul e as pontas das varas de obra saindo dos lados."""
    n = 2 * r + 1
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            beira = abs(a) == r or abs(b) == r
            quina = abs(a) == r and abs(b) == r
            for h in range(alto):
                fresta_ = beira and not quina and (a if abs(b) == r else b) % 2 == (r + 1) % 2 and 2 <= h < alto - 2
                p.por(cx + a, y + h, cz + b, "spruce_planks" if not beira else "spruce_fence" if fresta_ else friso(cor, a + b) if h == alto - 2 and beira else KAH)
            p.por(cx + a, y + alto, cz + b, "mud_brick_slab[type=bottom]" if beira else "mud_bricks")
    for h in ((alto // 2, alto - 3) if varas else ()):
        for a in ((-r, r)):
            for k, lado in ((-1, "north"), (1, "south")):
                p.por(cx + a, y + h, cz + k * (r + 1), MADEIRA + "[axis=z]" if r > 2 else "spruce_button[face=wall,facing=%s]" % lado)
    return y + alto + 1


def entrada(p, c, x, z, y=C + 1, gente=1, porta_=0, pano=KAH):
    """A porta de quem chega: fundo num nicho de arco em ponta, com o batente de azulejo e um banco de barro de cada lado."""
    for k in (-1, 1):
        p.encher((x + k, y, z), (x + k, y + 2, z), pano).por(x + k, y + 1, z, c.faixa)
    p.encher((x - 1, y + 2, z), (x + 1, y + 2, z), c.faixa)
    porta(p, x, y, z, "north", c.porta)
    capacho(p, x, y, z - 1, "north", gente, porta_)


def portal(p, c, x, z, y=C + 1, gente=1, porta_=0):
    """A entrada alta da casa grande: a moldura em arco que sobe acima do muro e, dos dois lados da porta, o banco de barro de quem espera."""
    for k in (-2, 2):
        p.encher((x + k, 0, z - 1), (x + k, C, z - 1), E.base).encher((x + k, y, z - 1), (x + k, y + 5, z - 1), KAH).por(x + k, y, z - 1, PE)
    p.encher((x - 2, y + 4, z), (x + 2, y + 6, z), KAH).encher((x - 1, y + 4, z - 1), (x + 1, y + 5, z - 1), KAH)
    p.por(x - 1, y + 4, z - 1, "mud_brick_stairs[facing=west,half=top]").por(x + 1, y + 4, z - 1, "mud_brick_stairs[facing=east,half=top]").por(x, y + 4, z - 1, "mud_brick_slab[type=top]")
    for k in range(-2, 3):
        p.por(x + k, y + 6, z - 1, friso(c.faixa, 1)(x + k, 0, x)).por(x + k, y + 7, z - 1, "mud_brick_slab[type=bottom]").por(x + k, y + 7, z, "mud_brick_slab[type=bottom]")
    for k in (-1, 1):
        p.encher((x + k, y, z), (x + k, y + 3, z), KAH).por(x + k, y + 1, z, c.faixa).por(x + k, y + 2, z, c.faixa)
        p.por(x + k, C, z - 1, CLARO)
    p.por(x, y + 2, z, c.faixa).por(x, y + 3, z, VITRAL[0] + "_stained_glass").por(x, C, z - 1, CLARO)
    porta(p, x, y, z, "north", c.porta)
    capacho(p, x, y, z - 1, "north", gente, porta_)
    banco(p, x - 1, y, z - 1, "north", "mud_brick"), banco(p, x + 1, y, z - 1, "north", "mud_brick")


def porta_de_tras(p, x, y, z):
    p.por(x, y - 1, z, CLARO).marcar("porta", x, y, z, "south")


def romazeira(p, x, y, z, s=0, alto=1):
    """Pé de romã: baixo, torto, de folha miúda, com as frutas vermelhas no meio. alto: quanto do tronco fica à vista (3 onde alguém senta embaixo)."""
    p.encher((x, y, z), (x, y + alto, z), "oak_log[axis=y]")
    y += alto - 1
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for h in range(4):
                if math.hypot(dx, dz, (h - 1.2) * 1.2) < 2.35 and (dx or dz or h > 0) and acaso(x + dx, h, z + dz, s) < .86 and p.dentro(x + dx, y + 1 + h, z + dz) and p.ver(x + dx, y + 1 + h, z + dz) is None:
                    k = acaso(x + dx, h, z + dz, s + 3)
                    p.por(x + dx, y + 1 + h, z + dz, "red_wool" if k < .13 and math.hypot(dx, dz) > 1.3 else "azalea_leaves[persistent=true]" if k < .7 else "oak_leaves[persistent=true]")


def cipreste(p, x, y, z, alto=9, s=0):
    """O cipreste: uma chama verde-escura em pé."""
    p.encher((x, y, z), (x, y + alto - 2, z), "spruce_log[axis=y]")
    for h in range(1, alto + 1):
        r = 1.45 if 2 <= h <= alto * .4 else 1.05 if h <= alto - 2 else 0
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if math.hypot(dx, dz) <= r and p.dentro(x + dx, y + h, z + dz) and p.ver(x + dx, y + h, z + dz) is None and (not (dx and dz) or acaso(x + dx, h, z + dz, s) < .4):
                    p.por(x + dx, y + h, z + dz, "spruce_leaves[persistent=true]")


def platano(p, x, y, z, s=0):
    """O plátano velho da praça: tronco claro e grosso, copa que dá sombra para a rua inteira."""
    p.encher((x, y, z), (x, y + 4, z), "stripped_oak_wood")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        p.por(x + dx, y + 4, z + dz, "oak_wood[axis=%s]" % ("x" if dx else "z"))
    bola(p, x, y + 6, z, 3.4, 2.2, 3.4, "oak_leaves[persistent=true]", s, .2), bola(p, x - 1, y + 8, z, 2, 1.4, 2, "birch_leaves[persistent=true]", s + 1, .3)


def secos(p, s, cheio=.35, y=C + 1):
    """O capim seco da beira do deserto onde o lote não pôs nada."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "sand").por(x, y, z, sortear("short_dry_grass*6|tall_dry_grass*2|dead_bush", acaso(x, y, z, s + 9)))


# --- o tapete de galinhas: losangos de lã vermelha e azul com galinhas miúdas em volta
_GALINHA = ("..XX.", "X.XXO", "XXXX.", ".XXX.", "..X..")


def tapete_no_chao(p, x0, z0, x1, z1, y, beira="red", meio="blue", ponto="orange"):
    """Tapete de tear: beira de uma cor, meio de outra e um losango no centro."""
    mx, mz = (x0 + x1) / 2, (z0 + z1) / 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
                d = abs(x - mx) + abs(z - mz)
                p.por(x, y, z, (beira if x in (x0, x1) or z in (z0, z1) else ponto if d < 1.6 else meio) + "_carpet")


def chao_de_tapete(x, z, d):
    """O largo da cidade: o tapete de galinhas das tecelãs, aberto no chão em volta da roda."""
    if not 9.8 < d < 20.4:
        return TIJOLO(x, 0, z)
    if d < 10.8 or d >= 19.4:
        return "red_terracotta" if (int(math.atan2(z, x) * 24 / math.pi + 99)) % 2 else "white_terracotta"
    if d < 11.6 or d >= 18.6:
        return "blue_terracotta"
    for i in range(10):                                                         # dez galinhas em roda, cada uma de uma cor
        a = (i + .5) / 10 * 2 * math.pi
        cx, cz = round(15.1 * math.cos(a)), round(15.1 * math.sin(a))
        dx, dz = x - cx + 2, z - cz + 2
        if 0 <= dx < 5 and 0 <= dz < 5:
            t = _GALINHA[dz][dx if cx > 0 else 4 - dx]
            if t != ".":
                return "yellow_terracotta" if t == "O" else ("white_terracotta", "yellow_terracotta", "terracotta")[i % 3] if t == "X" else None
    for i in range(10):                                                         # e um losango entre uma e outra
        a = i / 10 * 2 * math.pi
        k = abs(x - round(15.1 * math.cos(a))) + abs(z - round(15.1 * math.sin(a)))
        if k <= 2:
            return ("red_terracotta", "white_terracotta", "red_terracotta")[k]
    return "blue_terracotta" if (x * 3 + z * 5) % 7 else "light_blue_terracotta"


# ------------------------------------------------------------------ a rua, o largo, a feira e a entrada
def rua_dos_arcos(p, e, comprido, oeste, leste, semente, calcada):
    """O beco de barro da cidade velha: de tantos em tantos passos, um arco em ponta atravessa por cima e segura um muro no outro."""
    for z in range(comprido):
        for x in range(1, 8):
            if 2 <= x <= 6 and (calcada or 3 <= x <= 5 or acaso(x, 0, z, semente) < .75):
                p.por(x, 0, z, e.pedra(x, 0, z) if calcada else e.rua)
            elif calcada and x in (1, 7):
                p.por(x, 0, z, CLARO)
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        for z in range(max(0, meio - 8), min(comprido, meio + 9)) if tem else range(1, comprido - 1):
            if tem:                                                             # passagem até o lote
                p.por(x, 0, z, TIJOLO).por(dentro, 0, z, TIJOLO)
            elif z % 7 != 3 and acaso(x, 1, z, semente + 2) < .4:
                p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
    for i, z in enumerate(range(5, comprido - 1, 11)):
        for x in (1, 7):
            p.por(x, 0, z, PE).por(x, 1, z, PE).encher((x, 2, z), (x, 7, z), KAH)
        p.por(2, 6, z, "mud_brick_stairs[facing=west,half=top]").por(6, 6, z, "mud_brick_stairs[facing=east,half=top]")
        p.por(2, 7, z, KAH).por(6, 7, z, KAH).por(3, 7, z, "mud_brick_stairs[facing=west,half=top]").por(5, 7, z, "mud_brick_stairs[facing=east,half=top]").por(4, 7, z, "mud_brick_slab[type=top]")
        for x in range(1, 8):
            p.por(x, 8, z, "mud_brick_slab[type=bottom]")
        p.por(4, 6, z, e.luz + "[hanging=true]") if calcada or i % 2 == 0 else None


FEIRA = dict(bodega="warped", quitutes="bamboo", racao="acacia", ferraria="dark_oak", raizes="mangrove", armarinho="crimson", olaria="warped", barbearia="cherry", cordel="mangrove", garimpo="waxed_oxidized_cut_copper", botequim="acacia")
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", c3="melon", t1="=melon_slice,sweet_berries,melon_slice", t3="", f1=("barrel[facing=north]", "=string,lead,string"), f2=("barrel[facing=up]",), f3=("melon", "=candle,,candle"), l="melon", r="barrel[facing=up]"),
    quitutes=dict(c1="smooth_sandstone_slab[type=top]", c3="smooth_sandstone_slab[type=top]", t1="=galetocraft:sangak,bread,galetocraft:sangak", t3="potted_dandelion", f1=("smoker[facing=north,lit=true]", "=bread,,bread"), l="hay_block[axis=x]", r="barrel[facing=up]"),
    ferraria=dict(c1="waxed_cut_copper", c3="waxed_copper_block", t1="=copper_ingot,bowl,copper_ingot", t3="waxed_copper_lantern[hanging=false]", f1=("smithing_table", "=bowl,copper_ingot,bowl"), f2=("cauldron",), f3=("waxed_copper_block", "waxed_copper_lantern[hanging=false]"), l="waxed_copper_block", r="barrel[facing=up]"),
    raizes=dict(t1="potted_allium", t3="potted_red_tulip", f1=("barrel[facing=up]", "=glass_bottle,honey_bottle,glass_bottle"), f3=("barrel[facing=up]", "potted_pink_tulip"), l="decorated_pot", r="composter[level=6]", pendura=()),
    armarinho=dict(c1="red_wool", c3="blue_wool", t1="red_carpet", t3="blue_carpet", f1=("red_wool", "blue_wool"), f3=("orange_wool", "red_wool"), l="blue_wool", r="red_wool"),
    olaria=dict(c1="warped_planks", t1="light_blue_candle[candles=3,lit=false]", f1=("cyan_glazed_terracotta", "=flower_pot,bowl,flower_pot"), f2=("terracotta", "decorated_pot"), f3=("light_blue_glazed_terracotta", "decorated_pot"), l="decorated_pot", r="cyan_terracotta"),
    barbearia=dict(poste=(), f1=("smooth_sandstone", "=shears,,glass_bottle"), f3=("smooth_sandstone", "potted_pink_tulip"), l="spruce_stairs[facing=west]", r="spruce_stairs[facing=east]"),
    cordel=dict(t1="=paper,feather,paper", t3="candle[candles=2,lit=false]", f1=("bookshelf", "=book,paper,book"), f3=("bookshelf", "=paper,book,paper"), l="red_wool", pendura=()),
    garimpo=dict(c3="smooth_sandstone", t3="light_blue_candle[candles=2,lit=false]", f1=("cobblestone", "=bucket,lantern,bucket"), f2=("water_cauldron[level=3]",), f3=("cobblestone", "=bucket,,bucket"), l="barrel[facing=up]", r="cobblestone"),
    botequim=dict(c1="smooth_sandstone", c3="smooth_sandstone", t1="=bowl,sugar,bowl", t3="potted_red_tulip", f1=("waxed_copper_block", "flower_pot"), f3=("decorated_pot",), l="spruce_stairs[facing=west]", r="spruce_stairs[facing=east]"))


def banca_de_arco(e, oficio):
    """A banca da Pérsia: um nicho de tijolo com arco baixo, como os do bazar, e um pano listrado puxado para a rua."""
    p, cor = Peca(5, 5, 4), FEIRA[oficio]
    barracas.mercadoria(p, e, oficio)
    for x in (0, 4):
        p.encher((x, 0, 3), (x, 2, 3), "mud_bricks").encher((x, 0, 0), (x, 2, 0), "spruce_fence")
    for x in range(5):
        for z in range(3):
            p.por(x, 3, z, "%s_slab[type=%s]" % (cor if x % 2 == 0 else "smooth_sandstone", "bottom" if z == 0 else "top"))
        p.por(x, 3, 3, KAH)
    p.por(0, 4, 3, "mud_brick_slab[type=bottom]").por(4, 4, 3, "mud_brick_slab[type=bottom]").encher((1, 4, 3), (3, 4, 3), "mud_bricks").por(2, 2, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


def tapetes_na_pedra(p, e, x, y, z):
    """No largo do sítio, os tapetes lavados na fonte secando em cima das pedras."""
    p.encher((x - 1, y, z), (x + 1, y, z), "smooth_sandstone_stairs[facing=south]").encher((x - 1, y, z + 1), (x + 1, y, z + 1), CLARO)
    for d in (-1, 0, 1):
        p.por(x + d, y + 1, z + 1, ("red_carpet", "blue_carpet", "red_carpet")[d + 1]).por(x + d, y, z - 1, ("red_carpet", "orange_carpet", "red_carpet")[d + 1])
    p.por(x + 3, y, z, "red_wool").por(x + 3, y, z + 1, "blue_wool").por(x + 3, y + 1, z + 1, "orange_wool").por(x + 3, y, z - 1, "water_cauldron[level=3]")


def tanque_de_azulejo(p, e, x, y, z):
    """A fonte da cidade: um tanque baixo de oito lados, de azulejo azul, com um fio de água no meio e romãs boiando."""
    fora = {(a, b) for a in range(-4, 5) for b in range(-4, 5) if abs(a) + abs(b) <= 6 and max(abs(a), abs(b)) <= 4}
    dentro = {(a, b) for a, b in fora if all((a + i, b + j) in fora for i, j in PASSO.values())}
    for a, b in fora:
        p.por(x + a, y - 1, z + b, CLARO).por(x + a, y, z + b, "water" if (a, b) in dentro else AZUL if (a + b) % 2 else "light_blue_terracotta")
    p.por(x, y, z, CLARO).por(x, y + 1, z, "mud_brick_wall").por(x, y + 2, z, "cyan_glazed_terracotta").por(x, y + 3, z, "smooth_sandstone_slab[type=bottom]")
    for a, b in ((2, 1), (-1, 2), (-2, -1), (1, -2)):
        p.por(x + a, y + 1, z + b, "lily_pad")
    for a, b in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
        p.por(x + a, y + 1, z + b, "potted_red_tulip") if (a, b) in fora else p.por(x + a, y, z + b, "mud_bricks").por(x + a, y + 1, z + b, "potted_red_tulip")


def porteira(e, calcada=False):
    """A entrada da cidade de barro: um arco em ponta entre duas torres gordas de taipa, riscadas de losangos, e ciprestes dos dois lados."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for cx in (3, 13):                                                          # as torres, que afinam para cima
        for h in range(8):
            r = 2.5 if h < 4 else 2.24
            for x, z in disco(r):
                risco = (h + (x + z) % 4) % 4 == 0 and h > 0
                p.por(cx + x, C + 1 + h, T + z, PE if h == 0 else "mud_bricks" if risco else KAH)
        for x, z in disco(2.5):
            p.encher((cx + x, 0, T + z), (cx + x, C, T + z), e.base)
        for x, z in aro(2.24):
            p.por(cx + x, C + 9, T + z, AZUL if (x + z) % 2 else KAH).por(cx + x, C + 10, T + z, "mud_brick_slab[type=bottom]")
        for x, z in disco(2.24) - aro(2.24):
            p.por(cx + x, C + 9, T + z, "packed_mud")
    p.encher((5, C + 6, T), (11, C + 8, T), KAH).encher((5, C + 9, T), (11, C + 9, T), "mud_brick_slab[type=bottom]")
    for x in range(6, 11):
        p.por(x, C + 8, T, friso(AZUL)(x, 0, 0))
    p.por(6, C + 5, T, "mud_brick_stairs[facing=west,half=top]").por(10, C + 5, T, "mud_brick_stairs[facing=east,half=top]")
    p.por(7, C + 6, T, "mud_brick_stairs[facing=west,half=top]").por(9, C + 6, T, "mud_brick_stairs[facing=east,half=top]").por(8, C + 6, T, "air")
    placa(p, 8, C + 7, T - 1, "north")
    p.por(8, C + 6, T, e.luz + "[hanging=true]")
    for x in (1, 15):
        cipreste(p, x, C + 1, 3, 9 + x % 3, x), cipreste(p, x, C + 1, 12, 8 + x % 4, x + 1)
    for x, z in ((3, 3), (13, 3)):
        p.por(x, C + 1, z, "mud_bricks").por(x, C + 2, z, "potted_red_tulip")
    banco(p, 4, C + 1, 3, "north", "mud_brick"), banco(p, 12, C + 1, 3, "north", "mud_brick")
    jarros(p, C + 1, (4, 11), (12, 11), (4, 12)), lampiao(p, e, 5, C + 1, 1), lampiao(p, e, 11, C + 1, 13)
    secos(p, 16, .3)
    return saida_da_entrada(p, e)


E = Estilo(
    id="persia",
    cores=[Cor("cyan_glazed_terracotta", "warped_door", "warped_trapdoor", ("potted_red_tulip", "potted_fern", "potted_pink_tulip"), "cyan"),
           Cor("red_terracotta", "jungle_door", "jungle_trapdoor", ("potted_poppy", "potted_red_tulip", "potted_fern"), "red"),
           Cor("blue_glazed_terracotta", "dark_oak_door", "dark_oak_trapdoor", ("potted_cornflower", "potted_pink_tulip", "potted_red_tulip"), "blue"),
           Cor("orange_terracotta", "spruce_door", "spruce_trapdoor", ("potted_allium", "potted_dandelion", "potted_poppy"), "orange")],
    parede=KAH,
    telha=Telha("mud_brick"), cumeeira=Telha("mud_brick"),
    madeira="spruce", esteio=MADEIRA,
    base=mistura("mud_bricks*4|sandstone|packed_mud"),
    piso=mistura("mud_bricks*4|packed_mud"),
    ladrilho=TIJOLO,
    muro=_PALHA, capa="mud_brick", vidro="light_blue_stained_glass_pane", luz="waxed_copper_lantern",
    rua=mistura("packed_mud*4|smooth_sandstone|coarse_dirt"), leito=rua_dos_arcos, alto_da_rua=9,
    pedra=mistura("mud_bricks*4|packed_mud*2|smooth_sandstone"),
    roda=mistura("packed_mud*6|coarse_dirt"), risco=CLARO, aro=mistura("mud_bricks*5|smooth_sandstone"),
    praca=chao_de_tapete,
    chao=DO_LUGAR, terra="sandstone", canteiro="moss_block",
    jardim="red_tulip*3|poppy*2|pink_tulip*2|allium*2|short_grass*3|fern*2",
    arbusto="flowering_azalea*2|azalea|bush",
    moita="flowering_azalea*2|azalea",
    mato="short_dry_grass*6|tall_dry_grass*2|dead_bush",
    beira="short_grass*4|fern*3|red_tulip*2|allium|pink_tulip*2|bush",
    mureta="mud_bricks*3|smooth_sandstone",
    sebe="oak_leaves[persistent=true]*3|azalea_leaves[persistent=true]*2|flowering_azalea_leaves[persistent=true]",
    pe="mud_brick_wall", guia="mud_brick*4|smooth_sandstone",
    degrau="mud_brick_stairs", degrau_da_cidade="mud_brick_stairs", aterro="sandstone", arrimo="mud_bricks", ponte="spruce_planks", estaca="spruce_log",
    tambem_rua=("minecraft:red_terracotta", "minecraft:blue_terracotta", "minecraft:light_blue_terracotta", "minecraft:yellow_terracotta"),
    arvore=lambda p, x, y, z, s: romazeira(p, x, y, z, s, 3),
    sombra=lambda p, x, y, z, s: platano(p, x, y, z, s),
    alta=lambda p, x, y, z, s: cipreste(p, x, y, z, 8 + s % 4, s),
    parado=tapetes_na_pedra, porteira=porteira, fonte=tanque_de_azulejo, barraca=banca_de_arco, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_de_patio(c):
    """A casa que se esconde da rua: muro liso, uma porta só e, dentro, o pátio com tanque e romã. No fundo, a sala aberta em arco, debaixo da torre que pega o vento."""
    p, y, k = Peca(17, 20, 20), C + 1, E.cores.index(c)
    cela(p, c, 0, 2, 16, 19, barra=c.faixa)
    laje(p, 0, 2, 16, 19, y + 4)
    # o pátio: um degrau abaixo da casa, a céu aberto
    p.encher((5, C, 8), (11, y + 6, 13), "air").encher((5, C - 1, 8), (11, C - 1, 13), E.ladrilho)
    for x in range(4, 13):
        for z in (7, 14):
            p.encher((x, y, z), (x, y + 4, z), KAH).por(x, y + 5, z, friso(c.faixa)).por(x, y + 6, z, "mud_brick_slab[type=bottom]")
    for z in range(8, 14):
        for x in (4, 12):
            p.encher((x, y, z), (x, y + 4, z), KAH).por(x, y + 5, z, friso(c.faixa)).por(x, y + 6, z, "mud_brick_slab[type=bottom]")
    for x in range(7, 10):
        for z in (10, 11):
            p.por(x, C - 1, z, "water").por(x, C - 2, z, AZUL)
    for x in (6, 10):
        p.encher((x, C, 10), (x, C, 11), AZUL + "_slab[type=bottom]")
    p.por(7, C, 10, "lily_pad")
    for x in range(7, 10):                                                      # o degrau dos dois lados do pátio
        p.por(x, C, 8, "mud_brick_stairs[facing=north]").por(x, C, 13, "mud_brick_stairs[facing=south]")
    for x, z in ((5, 13), (11, 8)):
        p.por(x, C, z, "moss_block"), romazeira(p, x, y, z, x + k)
    p.por(5, C, 8, "decorated_pot").por(11, C, 13, "decorated_pot").por(5, C, 9, c.flores[0]).por(11, C, 12, c.flores[1])
    # os vãos para o pátio: a passagem da rua, a sala aberta no fundo e as janelas de cor dos lados
    arco(p, 7, 9, y, 7, 4, KAH, "mud_brick", "ogiva"), arco(p, 6, 10, y, 14, 5, KAH, "mud_brick", "ogiva")
    for x in (4, 12):
        orsi(p.em(x, 0, 0, 1), 9, 11, y + 1, 0, 3, k=x + k) if x == 4 else orsi(p.em(x, 0, 0, 1), 9, 11, y + 1, 0, 3, k=k)
    # as paredes de dentro: a entrada no meio, um quarto de cada lado, e a volta inteira por dentro da casa
    for x in (5, 11):
        p.encher((x, y, 3), (x, y + 3, 6), KAH).encher((x, y, 15), (x, y + 3, 18), KAH)
        vao(p, x, 5), vao(p, x, 16)
    for x in (1, 2, 3, 13, 14, 15):
        p.encher((x, y, 7), (x, y + 3, 7), KAH).encher((x, y, 14), (x, y + 3, 14), KAH)
    for x in (2, 14):
        vao(p, x, 7), vao(p, x, 14)
    portal(p, c, 8, 2, gente=3)
    fresta(p, 2, y + 2, 2, "north", 2), fresta(p, 13, y + 2, 2, "north", 2), fresta(p, 0, y + 2, 5, "west"), fresta(p, 16, y + 2, 5, "east"), fresta(p, 0, y + 2, 16, "west"), fresta(p, 16, y + 2, 16, "east"), fresta(p, 0, y + 2, 11, "west"), fresta(p, 16, y + 2, 11, "east")
    # a sala aberta: tapete, almofada, chá
    tapete_no_chao(p, 6, 15, 10, 18, y, "red", c.pano if c.pano != "red" else "blue")
    p.por(8, y, 17, "smooth_sandstone_slab[type=bottom]").por(6, y, 18, "red_wool").por(10, y, 18, "blue_wool")
    prateleira(p, E, 7, y + 2, 18, "north", "bowl", "flower_pot", "bowl"), prateleira(p, E, 9, y + 2, 18, "north", "book", "glass_bottle", "book")
    # os cômodos
    obra = ("costura", "barro", "leitura", "ervas")[k]
    mobiliar(p, E, c, (1, 3, 4, 6), y, [(4, 5), (2, 6)], 2, "leitura", None, semente=1)
    mobiliar(p, E, c, (12, 3, 15, 6), y, [(12, 5), (14, 6)], 1, obra, None, semente=2)
    mobiliar(p, E, c, (1, 8, 3, 13), y, [(2, 8), (2, 13)], 0, "pao", None, prateleiras=1, semente=3)
    mobiliar(p, E, c, (13, 8, 15, 13), y, [(14, 8), (14, 13)], 0, obra, comer_no_chao, prateleiras=1, semente=4)
    mobiliar(p, E, c, (1, 15, 4, 18), y, [(4, 16), (2, 15)], 1, "costura", None, semente=5)
    mobiliar(p, E, c, (12, 15, 15, 18), y, [(12, 16), (14, 15)], 1, "leitura", None, semente=6)
    for x, z in ((8, 4), (3, 4), (13, 4), (2, 10), (14, 10), (3, 17), (13, 17), (8, 16)):
        luz(p, x, y + 4, z)
    # em cima: as cúpulas baixas e a torre de vento
    for x, z in ((3, 5), (13, 5)):
        domo(p, x, z, y + 5, 2.5, "baixa", False)
    pega_vento(p, 8, 17, y + 5, 9, 1, c.faixa)
    p.encher((1, C, 0), (15, C, 1), E.rua)
    jarros(p, y, (2, 1), (14, 1), (3, 1))
    lampiao(p, E, 12, y, 0), lampiao(p, E, 4, y, 0)
    p.marcar("ponto", 8, y, 0)
    return p.fechar()


def casa_de_abyaneh(c):
    """Duas casas numa ladeira só, como na aldeia vermelha da serra: o telhado da de baixo é o quintal da de cima. Barro cor de ferrugem, treliça e balcão de madeira."""
    p, y, k = Peca(13, 19, 17), C + 1, E.cores.index(c)
    Y = y + 5                                                                   # os pés de quem mora em cima
    cela(p, c, 1, 3, 9, 9, pano=RUBRO), cela(p, c, 1, 9, 9, 15, pano=RUBRO)
    p.encher((1, y + 4, 3), (9, y + 4, 15), "packed_mud")
    for x in range(1, 10):                                                      # as pontas das vigas do forro
        p.por(x, y + 3, 3, MADEIRA + "[axis=z]" if x % 2 else RUBRO)
    # a casa de baixo
    entrada(p, c, 5, 3, gente=2, pano=RUBRO)
    trelica(p, 2, y + 1, 3, 2), trelica(p, 7, y + 1, 3, 2)
    vao(p, 5, 9), fresta(p, 1, y + 2, 6, "west"), fresta(p, 9, y + 2, 12, "east"), fresta(p, 1, y + 2, 12, "west")
    mobiliar(p, E, c, (2, 4, 8, 8), y, [(5, 4), (5, 8)], 2, "costura", comer_no_chao, semente=k)
    p.por(2, y, 10, "barrel[facing=east]").por(2, y + 1, 10, "barrel[facing=east]").por(2, y, 11, "barrel[facing=east]").por(8, y, 10, "hay_block[axis=x]").por(8, y, 11, "hay_block[axis=z]").por(8, y + 1, 10, "hay_block[axis=x]").por(8, y, 14, "decorated_pot").por(7, y, 14, "decorated_pot").por(2, y, 14, "composter[level=7]").por(3, y, 14, "barrel[facing=up]").por(3, y + 1, 14, c.flores[0])
    luz(p, 5, y + 4, 6), luz(p, 5, y + 4, 12)
    # a escada de fora, que é a rua da casa de cima
    p.encher((10, 0, 3), (11, C, 9), E.base)
    escadaria(p, 10, y, 4, "south", 2, 5, "mud_brick", RUBRO)
    p.encher((10, y, 9), (11, y + 4, 9), RUBRO).encher((10, y, 10), (11, y + 1, 10), RUBRO)
    for x in (10, 11):
        p.por(x, Y, 10, RUBRO).por(x, Y + 1, 10, "mud_brick_slab[type=bottom]").encher((x, y + 2, 10), (x, y + 4, 10), RUBRO)
    p.encher((10, 0, 10), (11, C, 10), E.base)
    p.abrir((10, y, 3), (11, Y + 3, 9)).abrir((2, Y, 4), (8, Y + 2, 9))       # o morro do lado não entra na escada nem no quintal
    # o quintal em cima do telhado
    for x in range(1, 10):
        p.por(x, Y, 3, RUBRO).por(x, Y + 1, 3, "mud_brick_slab[type=bottom]")
    for z in range(4, 9):
        p.por(1, Y, z, RUBRO).por(1, Y + 1, z, "mud_brick_slab[type=bottom]").por(9, Y, z, RUBRO).por(9, Y + 1, z, "mud_brick_slab[type=bottom]")
    # a casa de cima, com o balcão coberto virado para o quintal
    p.encher((2, Y, 11), (8, Y + 3, 14), "air").paredes((1, Y, 10), (9, Y + 3, 15), RUBRO).paredes((1, Y, 10), (9, Y, 15), PE)
    laje(p, 1, 10, 9, 15, Y + 4, pano=RUBRO)
    for x in (2, 5, 8):
        p.encher((x, Y, 8), (x, Y + 2, 8), "spruce_fence")
    p.encher((1, Y + 3, 8), (9, Y + 3, 8), MADEIRA + "[axis=x]").encher((1, Y + 3, 9), (9, Y + 3, 9), "spruce_slab[type=top]")
    porta(p, 5, Y, 10, "north", c.porta), capacho(p, 5, Y, 9, "north", 2, 1)
    for q in (4, 6):
        p.encher((q, Y, 10), (q, Y + 1, 10), c.faixa)
    p.encher((4, Y + 2, 10), (6, Y + 2, 10), MADEIRA + "[axis=x]")
    trelica(p, 2, Y + 1, 10, 1), trelica(p, 8, Y + 1, 10, 1)
    fresta(p, 1, Y + 2, 12, "west"), fresta(p, 9, Y + 2, 12, "east"), fresta(p, 4, Y + 2, 15, "south", 3)
    mobiliar(p, E, c, (2, 11, 8, 14), Y, [(5, 11)], 2, "pao", None, semente=k + 4)
    tapete_no_chao(p, 4, 12, 6, 13, Y, "red", c.pano if c.pano != "red" else "blue"), luz(p, 3, Y + 4, 12), luz(p, 7, Y + 4, 12)
    # no quintal: damasco secando, almofada e a roupa no fio
    for x, z in ((2, 4), (3, 4), (2, 5), (3, 5)):
        p.por(x, Y, z, "orange_carpet" if (x + z) % 2 else "yellow_carpet")
    p.por(8, Y, 4, "decorated_pot").por(8, Y, 5, "potted_red_tulip").por(6, Y, 5, "red_carpet").por(6, Y, 6, "red_carpet").por(5, Y, 5, "blue_carpet").por(5, Y, 6, "blue_carpet")
    p.por(3, Y + 5, 12, "orange_carpet").por(4, Y + 5, 12, "yellow_carpet").por(3, Y + 5, 13, "yellow_carpet").por(4, Y + 5, 13, "orange_carpet").por(7, Y + 5, 13, "decorated_pot")
    # o balcão de treliça para o lado de fora, no alto
    p.encher((0, Y, 12), (0, Y, 13), "spruce_slab[type=top]").encher((0, Y + 1, 12), (0, Y + 2, 13), "spruce_trapdoor[facing=west,half=bottom,open=true]").encher((0, Y + 3, 12), (0, Y + 3, 13), "spruce_slab[type=bottom]")
    p.encher((1, C, 0), (11, C, 2), E.rua)
    banco(p, 2, y, 2, "north", "mud_brick"), banco(p, 8, y, 2, "north", "mud_brick"), jarros(p, y, (9, 2), (1, 2))
    p.por(12, y, 12, "barrel[facing=up]").por(12, y, 13, "hay_block[axis=z]").por(12, y, 14, "hay_block[axis=x]").por(12, y + 1, 14, "hay_block[axis=z]")
    lampiao(p, E, 12, y, 1)
    secos(p, 4)
    p.marcar("ponto", 5, y, 0).marcar("ponto", 7, Y, 6)
    return p.fechar()


def trelica(p, x, y, z, larg=1, lado="north"):
    """Janela de treliça: ripas de madeira cruzadas, do chão da janela até a verga."""
    a, b = PASSO[horario(lado)]
    for i in range(larg):
        p.por(x + abs(a) * i, y, z + abs(b) * i, "spruce_trapdoor[facing=%s,half=bottom,open=true]" % lado).por(x + abs(a) * i, y + 1, z + abs(b) * i, "spruce_trapdoor[facing=%s,half=bottom,open=true]" % lado)


def casa_da_chuva(c):
    """A casa do norte, onde chove de verdade: chão alto em cima de toras, varanda em volta e um telhado enorme de palha de arroz."""
    p, y, k = Peca(15, 17, 17), C + 1, E.cores.index(c)
    Y = y + 1                                                                   # os pés em cima do assoalho
    for x in (2, 5, 9, 12):                                                     # as toras cruzadas que seguram o assoalho
        for z in (3, 7, 11, 14):
            p.encher((x, 0, z), (x, C, z), "cobblestone").por(x, y - 1, z, "cobblestone")
    p.encher((1, C, 2), (13, C, 15), "cobblestone").encher((1, y, 2), (13, y, 15), "spruce_planks")
    for x in range(1, 14, 2):
        p.por(x, y, 2, "spruce_log[axis=z]").por(x, y, 15, "spruce_log[axis=z]")
    # a sala e o quarto, de parede caiada e esteio à vista
    p.encher((4, Y, 6), (10, Y + 2, 13), "air").paredes((3, Y, 5), (11, Y + 2, 14), "calcite")
    for x in (3, 7, 11):
        for z in (5, 14):
            p.encher((x, Y, z), (x, Y + 2, z), MADEIRA + "[axis=y]")
    for x in (3, 11):
        p.encher((x, Y, 10), (x, Y + 2, 10), MADEIRA + "[axis=y]")
    p.encher((4, Y, 10), (10, Y + 2, 10), "calcite"), vao(p, 8, 10, Y)
    porta(p, 7, Y, 5, "north", c.porta), p.por(7, Y + 2, 5, MADEIRA + "[axis=x]"), capacho(p, 7, Y, 4, "north", 4)
    for x in (4, 5, 9, 10):
        p.por(x, Y, 5, c.faixa if x in (4, 10) else "calcite").por(x, Y + 1, 5, VITRAL[(x + k) % 6] + "_stained_glass_pane")
    for z in (7, 8, 12):
        p.por(3, Y + 1, z, "light_blue_stained_glass_pane").por(11, Y + 1, z, "light_blue_stained_glass_pane")
    p.por(5, Y + 1, 14, "light_blue_stained_glass_pane").por(9, Y + 1, 14, "light_blue_stained_glass_pane")
    mobiliar(p, E, c, (4, 6, 10, 9), Y, [(7, 6), (8, 9)], 0, "pao", comer_no_chao, semente=k), mobiliar(p, E, c, (4, 11, 10, 13), Y, [(8, 11)], 3, "leitura", None, semente=k + 2)
    # a varanda em volta, com o parapeito pintado
    for x in (1, 4, 10, 13):
        p.encher((x, Y, 2), (x, Y + 2, 2), MADEIRA + "[axis=y]")
    for z in (6, 10, 15):
        for x in (1, 13):
            p.encher((x, Y, z), (x, Y + 2, z), MADEIRA + "[axis=y]")
    trave = ("warped", "mangrove", "spruce", "acacia")[k]
    for x in list(range(2, 4)) + list(range(11, 13)):
        p.por(x, Y, 2, trave + "_fence")
    p.por(5, Y, 2, trave + "_fence").por(9, Y, 2, trave + "_fence")
    for z in range(3, 15):
        for x in (1, 13):
            if z not in (6, 10):
                p.por(x, Y, z, trave + "_fence")
    p.encher((2, Y + 3, 3), (12, Y + 3, 14), "spruce_planks").paredes((1, Y + 3, 2), (13, Y + 3, 15), MADEIRA + "[axis=x]")
    luz(p, 7, Y + 3, 8), luz(p, 7, Y + 3, 12), luz(p, 4, Y + 3, 3), luz(p, 10, Y + 3, 3)
    # o telhado de palha de arroz, alto e de quatro águas
    t = Telhado(E, ARROZ, Telha("spruce"))
    t.quatro_aguas(0, 14, 1, 16, Y + 3, "bteeeee"[:8]), t.por(p, [(x, z) for x in range(1, 14) for z in range(2, 16) if x in (1, 13) or z in (2, 15)])
    # os degraus e o arroz colhido
    for x in (6, 7, 8):
        p.por(x, C, 0, "cobblestone").por(x, y, 1, "spruce_stairs[facing=south]").por(x, C, 1, "cobblestone")
    banco(p, 2, Y, 4, "north", "spruce"), p.por(3, Y, 4, "barrel[facing=up]").por(3, Y + 1, 4, c.flores[0])
    p.por(11, Y, 4, "hay_block[axis=x]").por(12, Y, 4, "hay_block[axis=z]").por(12, Y + 1, 4, "hay_block[axis=x]").por(12, Y, 13, "composter[level=6]").por(2, Y, 13, "barrel[facing=up]")
    for x, z in ((0, 0), (1, 0), (3, 0), (12, 0), (14, 0), (0, 5), (14, 7), (0, 11), (14, 12)):
        p.por(x, C, z, "moss_block").por(x, y, z, sortear("fern*3|flowering_azalea*2|azalea|pink_tulip", acaso(x, 0, z, 7)))
    lampiao(p, E, 11, y, 0)
    secos(p, 5)
    p.marcar("ponto", 7, y, 0).marcar("ponto", 5, Y, 3)
    return p.fechar()


ARROZ = Telha("oak*4|spruce*2|birch", 11)
PRETO = Telha("deepslate_tile*5|polished_blackstone*2", 4)


def pano_preto(p, x0, x1, alturas, z0, y, mastros):
    """O teto da tenda, de pelo de cabra: uma tira de pano por z, na altura dada em meios blocos, e uma ponta em cada mastro."""
    for i, h in enumerate(alturas):
        for x in range(x0, x1 + 1):
            topo = h + (1 if (x, z0 + i) in mastros or any(abs(x - a) == 1 and z0 + i == b for a, b in mastros) else 0) - (1 if x in (x0, x1) else 0)
            p.por(x, y + (topo - 1) // 2, z0 + i, PRETO.laje("bottom" if topo % 2 else "top"))


def tenda_preta(c):
    """A tenda de quem anda com o rebanho: pano preto de pelo de cabra em cima de mastros, esteira de junco em volta e, por dentro, tapete, sacola e almofada de toda cor."""
    p, y, k = Peca(13, 11, 15), C + 1, E.cores.index(c)
    for x in range(1, 12):
        for z in range(3, 13):
            p.encher((x, 0, z), (x, C - 1, z), E.base).por(x, C, z, "packed_mud" if z < 5 else E.piso)
    p.encher((1, y, 3), (11, y + 6, 12), "air")
    mastros = {(3, 7), (6, 7), (9, 7)}
    pano_preto(p, 1, 11, (5, 6, 7, 8, 9, 8, 7, 7, 6, 6), 3, y, mastros)
    junco = lambda x, yy, z: "bamboo_planks" if (x + yy + z) % 3 else c.pano + "_wool"
    for x in range(1, 12):
        p.encher((x, y, 12), (x, y + 1, 12), junco)
    for z in range(4, 12):
        for x in (1, 11):
            p.encher((x, y, z), (x, y + (0 if z < 6 else 1), z), junco)
    for x in (1, 11):
        p.encher((x, y, 3), (x, y + 1, 3), "spruce_fence")
    p.encher((6, y, 3), (6, y + 1, 3), "air")
    for x in (4, 8):
        p.encher((x, y, 3), (x, y + 1, 3), "spruce_fence")
    # o biombo de esteira que separa o quarto
    p.encher((2, y, 8), (10, y + 2, 8), junco), porta(p, 6, y, 8, "north", c.porta), p.por(6, y + 2, 8, "bamboo_planks"), capacho(p, 6, y, 7, "north", 4)
    for x in (3, 9):
        p.encher((x, y, 7), (x, y + 3, 7), "spruce_fence")
    for x, z in mastros:
        p.por(x, y + 5, z, "spruce_fence").por(x, y + 4, z, "spruce_planks")
    # a sala: tapetes de fora a fora e o monte de sacolas
    p.por(2, y, 7, "red_wool").por(2, y, 6, "blue_wool").por(2, y + 1, 7, "orange_wool").por(10, y, 7, "blue_wool").por(10, y, 6, "red_wool").por(10, y + 1, 7, c.pano + "_wool")
    tapete_no_chao(p, 3, 5, 5, 6, y, "red", "blue", "orange"), tapete_no_chao(p, 7, 5, 9, 6, y, "blue", "red", "orange")
    # o quarto
    mobiliar(p, E, c, (2, 9, 10, 11), y, [(6, 9)], 3, "costura", None, prateleiras=0, semente=k)
    tapete_no_chao(p, 4, 9, 8, 10, y, "orange", "red", "blue")
    # na frente: o fogo do chá e as estacas
    p.por(3, C, 1, "cobblestone").por(3, y, 1, "campfire[lit=true,signal_fire=false]").por(4, y, 1, "cobblestone_slab[type=bottom]").por(2, y, 1, "cobblestone_slab[type=bottom]")
    for x, z in ((0, 3), (12, 3), (0, 12), (12, 12), (0, 7), (12, 7)):
        p.por(x, y, z, "spruce_fence").por(x, y + 1, z, PRETO.laje("bottom"))
    for x, z in ((3, 14), (6, 14), (9, 14)):
        p.por(x, y, z, "spruce_fence")
    p.por(10, y, 1, "barrel[facing=up]").por(11, y, 1, "hay_block[axis=x]").por(11, y, 2, "water_cauldron[level=3]").por(9, y, 1, "decorated_pot")
    p.por(10, y, 14, "hay_block[axis=z]").por(11, y, 14, "hay_block[axis=x]").por(1, y, 14, "barrel[facing=up]")
    lampiao(p, E, 12, y, 0)
    secos(p, 6, .4)
    p.marcar("ponto", 6, y, 1).marcar("ponto", 6, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ as casas grandes
def pousada_da_caravana(c):
    """A pousada de quem atravessa o deserto: muralha lisa, um portão só, e em volta do pátio os quartinhos em arco onde viajante e carga dormem de graça."""
    p, y = Peca(17, 15, 18), C + 1
    cela(p, c, 0, 2, 16, 17, alto=5, barra=c.faixa)
    laje(p, 0, 2, 16, 17, y + 5)
    # o pátio
    p.encher((5, y, 7), (11, y + 8, 13), "air").encher((5, C, 7), (11, C, 13), E.ladrilho)
    for x in range(4, 13):
        for z in range(6, 15):
            if x in (4, 12) or z in (6, 14):
                p.encher((x, y, z), (x, y + 5, z), KAH).por(x, y + 4, z, friso(c.faixa)).por(x, y + 6, z, "mud_brick_slab[type=bottom]")
    arco(p, 7, 9, y, 6, 4, KAH, "mud_brick", "ogiva"), arco(p, 6, 10, y, 14, 4, KAH, "mud_brick", "ogiva")
    for g, x in ((1, 4), (1, 12)):                                              # de cada lado, dois nichos em arco
        v = p.em(x, 0, 0, g)
        for a in ((7, 9), (11, 13)):
            for z in range(a[0], a[1] + 1):
                p.encher((x, y, z), (x, y + (2 if z == a[0] + 1 else 1), z), "air")
                if z != a[0] + 1:
                    p.por(x, y + 2, z, "mud_brick_stairs[facing=%s,half=top]" % ("north" if z == a[0] else "south"))
    for x0, x1 in ((1, 3), (13, 15)):
        p.encher((x0, y, 10), (x1, y + 4, 10), KAH).encher((x0, y, 6), (x1, y + 4, 6), KAH).encher((x0, y, 14), (x1, y + 4, 14), KAH)
    for x in (5, 11):                                                           # a entrada, com a cozinha de um lado e o depósito do outro
        p.encher((x, y, 3), (x, y + 4, 5), KAH).encher((x, y, 15), (x, y + 4, 16), KAH)
        vao(p, x, 4), vao(p, x, 15)
    portal(p, c, 8, 2, gente=4)
    for x, z, lado in ((0, 4, "west"), (16, 4, "east"), (0, 8, "west"), (16, 8, "east"), (0, 12, "west"), (16, 12, "east")):
        fresta(p, x, y + 3, z, lado)
    fresta(p, 7, y + 3, 17, "south", 3)
    mobiliar(p, E, c, (1, 3, 4, 5), y, [(4, 4)], 0, "pao", None, prateleiras=2, semente=1)
    for x, z in ((12, 5), (13, 5), (15, 5), (15, 3)):
        p.por(x, y, z, "barrel[facing=up]" if x != 13 else "hay_block[axis=x]")
    p.por(15, y + 1, 5, "barrel[facing=up]").por(13, y, 3, "decorated_pot").por(14, y, 5, "hay_block[axis=z]").por(14, y + 1, 5, "hay_block[axis=x]")
    for i, (x, z, lado) in enumerate(((1, 7, "east"), (1, 11, "east"), (15, 7, "west"), (15, 11, "west"))):       # os quartinhos
        cor = E.cores[i].pano
        cama(p, x + (1 if x == 1 else -1), y, z, "west" if x == 1 else "east", cor)
        p.por(x, y, z + 2, "barrel[facing=up]").por(x, y + 1, z + 2, E.cores[i].flores[0]).por(x + (1 if x == 1 else -1), y, z + 2, cor + "_carpet").por(x + (1 if x == 1 else -1), y, z + 1, cor + "_carpet")
        luz(p, x + (1 if x == 1 else -1), y + 5, z + 1)
    tapete_no_chao(p, 6, 15, 10, 16, y, "red", "blue"), p.por(6, y, 16, "red_wool").por(10, y, 16, "blue_wool").por(8, y, 16, "smooth_sandstone_slab[type=bottom]")
    mobiliar(p, E, c, (1, 15, 4, 16), y, [(4, 15)], 1, "leitura", None, prateleiras=1, semente=5), mobiliar(p, E, c, (12, 15, 15, 16), y, [(12, 15)], 1, "costura", None, prateleiras=1, semente=6)
    for x, z in ((8, 4), (3, 4), (13, 4), (8, 15), (3, 15), (13, 15)):
        luz(p, x, y + 5, z)
    # no meio do pátio, a cisterna de encher moringa, a carga e o palanque de carregar bicho
    p.por(8, y, 10, "water_cauldron[level=3]")
    for a, b in PASSO.values():
        p.por(8 + a, y, 10 + b, c.faixa)
    p.por(5, y, 10, "red_wool").por(11, y, 10, "blue_wool").por(5, y + 1, 10, "orange_carpet").por(11, y + 1, 10, "red_carpet")
    # as torres dos cantos, gordas embaixo
    for x in (0, 16):
        for z in (2, 17):
            p.encher((x, y, z), (x, y + 7, z), KAH).por(x, y, z, PE).por(x, y + 7, z, c.faixa).por(x, y + 8, z, "mud_brick_slab[type=bottom]")
            a = 1 if x == 0 else -1
            p.encher((x + a, y + 6, z), (x + a, y + 6, z), KAH).por(x + a, y + 7, z, "mud_brick_slab[type=bottom]")
    for x, z in ((3, 4), (13, 4)):
        domo(p, x, z, y + 6, 1.5, "meia", False)
    p.encher((0, C, 0), (16, C, 1), E.rua)
    banco(p, 4, y, 1, "north", "mud_brick"), banco(p, 12, y, 1, "north", "mud_brick"), jarros(p, y, (1, 1), (15, 1), (14, 1))
    p.por(2, y, 1, "hay_block[axis=x]"), lampiao(p, E, 5, y, 0), lampiao(p, E, 11, y, 0)
    p.marcar("ponto", 8, y, 0)
    return p.fechar()


def feira_coberta(c):
    """O corredor da feira: seis oficinas de arco, três de cada lado, e um teto de cúpulas com um furo no alto de cada uma, por onde o sol desce até o chão."""
    p, y, volta = Peca(19, 17, 17), C + 1, E.cores.index(c)
    cela(p, c, 1, 2, 17, 16, alto=6, piso=E.ladrilho)
    p.encher((1, y + 6, 2), (17, y + 6, 16), KAH)
    for x in (6, 12):
        p.encher((x, y, 3), (x, y + 5, 15), KAH)
    p.encher((2, y + 4, 3), (5, y + 5, 15), KAH).encher((13, y + 4, 3), (16, y + 5, 15), KAH)      # as oficinas são mais baixas
    for z in (7, 11):
        p.encher((2, y, z), (5, y + 3, z), KAH).encher((13, y, z), (16, y + 3, z), KAH)
        for x in (7, 11):                                                       # o arco que atravessa o corredor
            p.encher((x, y + 4, z), (x, y + 5, z), KAH).por(x, y + 3, z, "mud_brick_stairs[facing=%s,half=top]" % ("west" if x == 7 else "east"))
        for x, l in ((8, "west"), (10, "east")):
            p.por(x, y + 5, z, "mud_brick_stairs[facing=%s,half=top]" % l)
        p.por(9, y + 5, z, "mud_brick_slab[type=top]")
    obras = ("costura", "ervas", "barro", "ferro", "madeira", "leitura")
    for i, (x, z0) in enumerate(((6, 3), (12, 3), (6, 8), (12, 8), (6, 12), (12, 12))):
        k, m = E.cores[(i + volta) % 4], z0 + 1
        p.encher((x, y, m - 1), (x, y + 1, m + 1), "air").por(x, y + 2, m, "air")
        for d, l in ((-1, "north"), (1, "south")):
            p.por(x, y + 2, m + d, "mud_brick_stairs[facing=%s,half=top]" % l)
        for z in (m - 1, m, m + 1):
            p.por(x, y + 3, z, friso(k.faixa, m))
        x0, x1 = (2, 5) if x == 6 else (13, 16)
        porta_ = (5, m) if x == 6 else (13, m)
        fundo = 1 if x == 6 else 17
        fresta(p, fundo, y + 2, m, "west" if x == 6 else "east")
        mobiliar(p, E, k, (x0, z0, x1, z0 + (3 if z0 != 8 else 2)), y, [porta_, (porta_[0], m + 1), (porta_[0], m - 1)], 0, obras[i], None, prateleiras=2, semente=i)
        luz(p, 4 if x == 6 else 14, y + 4, m)
        p.por(7 if x == 6 else 11, y + 2, m - 2 if z0 != 3 else m + 2, "air")
    # o que cada um pendura na porta: tapete enrolado, tacho, açafrão
    for x, z, b in ((7, 6, "red_wool"), (11, 6, "decorated_pot"), (7, 10, "blue_wool"), (11, 10, "waxed_copper_block"), (7, 14, "orange_wool"), (11, 14, "bookshelf")):
        p.por(x, y, z, b)
        if b.endswith("wool"):
            p.por(x, y + 1, z, ("blue_wool", "red_wool", "red_wool")[(z - 6) // 4])
    tapete_no_chao(p, 8, 4, 10, 5, y, "red", "blue"), tapete_no_chao(p, 8, 12, 10, 13, y, "blue", "red")
    # as cúpulas do corredor, com o olho aberto para o céu
    for z in (5, 9, 13):
        for a, b in disco(1.5):
            p.por(9 + a, y + 6, z + b, "air")
        t = cupula(p, 9, z, y + 7, 2.5, CUPULA, "baixa")
        p.por(9, t - 1, z, "light_blue_stained_glass")
        for a, b in disco(1.5):
            for h in range(y + 7, t - 1):
                if (a, b) != (0, 0) and h == y + 7:
                    p.por(9 + a, h, z + b, "air") if (p.ver(9 + a, h + 1, z + b) or ("minecraft:air",))[0] != "minecraft:air" else None
        p.por(9, y + 7, z, "air")
    for x in (4, 14):
        for z in (4, 9, 13):
            domo(p, x, z, y + 7, 1.5, "meia", False)
    p.paredes((1, y + 6, 2), (17, y + 6, 16), friso(c.faixa))
    for x in range(1, 18):
        for z in range(2, 17):
            if x in (1, 17) or z in (2, 16):
                p.por(x, y + 7, z, "mud_brick_slab[type=bottom]")
    # o portão, um arco alto que passa do telhado
    for x in (5, 13):
        p.encher((x, 0, 1), (x, C, 1), E.base).encher((x, y, 1), (x, y + 8, 1), KAH).por(x, y, 1, PE)
    p.encher((6, y + 4, 1), (12, y + 8, 1), KAH).encher((5, y + 7, 2), (13, y + 8, 2), KAH)
    arco(p, 6, 12, y, 1, 7, KAH, "mud_brick", "ogiva"), arco(p, 7, 11, y, 2, 6, KAH, "mud_brick", "ogiva")
    for x in range(5, 14):
        p.por(x, y + 8, 1, friso(c.faixa, 1)(x, 0, 0)).por(x, y + 9, 1, "mud_brick_slab[type=bottom]").por(x, y + 9, 2, "mud_brick_slab[type=bottom]")
    p.por(9, y + 6, 1, E.luz + "[hanging=true]")
    p.por(8, y, 15, "decorated_pot").por(10, y, 15, "decorated_pot")
    ladrilho(p, 9, C, 3, 3)
    p.encher((6, C, 0), (12, C, 1), E.pedra)
    banco(p, 3, y, 1, "north", "mud_brick"), banco(p, 15, y, 1, "north", "mud_brick"), jarros(p, y, (2, 1), (16, 1))
    lampiao(p, E, 4, y, 0), lampiao(p, E, 14, y, 0)
    secos(p, 8)
    p.marcar("ponto", 9, y, 1).marcar("ponto", 9, y, 7).marcar("ponto", 9, y, 11)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a torre de vento
def oito(r, k):
    """Os lugares de uma roda de oito lados: r é a metade da largura, k o quanto sobra do lado antes do canto cortado."""
    return {(x, z) for x in range(-r, r + 1) for z in range(-r, r + 1) if abs(x) + abs(z) <= r + k}


def beira(lugares):
    return {q for q in lugares if any((q[0] + a, q[1] + b) not in lugares for a, b in PASSO.values())}


def torre_de_vento(c):
    """A torre que pega vento: oito lados de fresta de cima a baixo. O ar entra lá no alto, desce até o tanque e sai fresco nos quatro cantos do salão."""
    p, y, cx, cz = Peca(19, 40, 19), C + 1, 9, 10
    for x in range(19):
        for z in range(19):
            if math.hypot((x - 9) / 9.6, (z - 9.5) / 9.6) < 1.05:
                p.por(x, C, z, E.pedra)
    salao, miolo = oito(8, 3), oito(7, 3)
    for a, b in salao:
        p.encher((cx + a, 0, cz + b), (cx + a, C, cz + b), E.base)
    for a, b in miolo:
        p.por(cx + a, C, cz + b, CLARO if (a + b) % 2 else TIJOLO).encher((cx + a, y, cz + b), (cx + a, y + 5, cz + b), "air")
    for a, b in salao - miolo:
        p.encher((cx + a, y, cz + b), (cx + a, y + 5, cz + b), KAH).por(cx + a, y, cz + b, PE).por(cx + a, y + 5, cz + b, friso(AZUL))
    for a, b in salao:
        p.por(cx + a, y + 6, cz + b, KAH)
    for a, b in beira(salao):
        p.por(cx + a, y + 7, cz + b, "mud_brick_slab[type=bottom]")
    # a entrada em arco e as três janelas de vidrinho
    arco(p, cx - 2, cx + 2, y, cz - 8, 5, KAH, "mud_brick", "ogiva")
    for g in (1, 2, 3):
        v = p.em(cx, 0, cz, g)
        orsi(v, -2, 2, y + 1, -8, 4, k=g)
    # o tanque de oito lados, com a beira para sentar
    for a, b in oito(3, 1):
        fora = (a, b) in beira(oito(3, 1))
        p.por(cx + a, C, cz + b, AZUL if fora else "water").por(cx + a, C - 1, cz + b, CLARO)
    for a, b in ((1, 1), (-2, 0), (0, -2)):
        p.por(cx + a, y, cz + b, "lily_pad")
    # os oito pés que levam a torre até o chão
    for a, b in ((4, 2), (4, -2), (-4, 2), (-4, -2), (2, 4), (2, -4), (-2, 4), (-2, -4)):
        p.encher((cx + a, y, cz + b), (cx + a, y + 5, cz + b), MADEIRA + "[axis=y]").por(cx + a, y, cz + b, CLARO)
    # a torre: a casca, as frestas e, por dentro, as quatro chaminés de ar
    casca, topo = oito(4, 2), 28
    for a, b in casca - beira(casca):
        p.por(cx + a, y + 6, cz + b, "air")
    for h in range(topo):
        for a, b in casca:
            m, n = max(abs(a), abs(b)), min(abs(a), abs(b))
            if (a, b) in beira(casca):
                risca = (m == 4 and n == 1) or (m == n == 3)                    # duas frestas por face reta, uma por face de canto
                aberta = risca and 4 <= h < topo - 4 and (h - 4) % 9 != 8
                bloco = "air" if aberta else friso(AZUL, h) if h in (topo - 2, topo - 4) else c.faixa if h == topo - 3 else CLARO if h == 2 else KAH
            else:
                bloco = "spruce_planks" if (a == 0 or b == 0) and h >= 2 else "air"
            p.por(cx + a, y + 6 + h, cz + b, bloco)
    for a, b in casca:
        p.por(cx + a, y + 6 + topo, cz + b, "mud_brick_slab[type=bottom]" if (a, b) in beira(casca) else "mud_bricks")
    # as pontas das varas que seguram a torre por dentro
    for h in (13, 22):
        for g in range(4):
            v = p.em(cx, 0, cz, g)
            v.por(0, y + 5 + h, -5, MADEIRA + "[axis=z]").por(2, y + 5 + h, -5, MADEIRA + "[axis=z]").por(-2, y + 5 + h, -5, MADEIRA + "[axis=z]")
    # dentro: tapete, almofada, jarro suando de frio
    for x0, x1, z0, z1 in ((cx - 6, cx - 5, cz - 3, cz - 1), (cx + 5, cx + 6, cz - 3, cz - 1), (cx - 1, cx + 1, cz + 5, cz + 6)):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                p.por(x, y, z, ("red" if (x + z) % 2 else "blue") + "_carpet")
    p.por(cx - 6, y, cz + 2, "red_wool").por(cx - 6, y, cz + 3, "orange_wool").por(cx + 6, y, cz + 2, "blue_wool").por(cx + 6, y, cz + 3, "red_wool")
    jarros(p, y, (cx - 5, cz + 5), (cx + 5, cz + 5), (cx - 5, cz + 4), (cx + 5, cz - 5))
    for a, b in ((-6, -4), (6, -4), (-6, 4), (6, 4)):
        p.por(cx + a, y + 5, cz + b, E.luz + "[hanging=true]")
    # em volta: canteiro, cipreste e o banco de quem espera a tarde cair
    for x, z in ((1, 1), (17, 1), (1, 17), (17, 17)):
        p.por(x, C, z, "moss_block"), cipreste(p, x, y, z, 10 + x % 3, x + z)
    for x, z in ((3, 1), (15, 1), (4, 1), (14, 1)):
        p.por(x, C, z, "moss_block").por(x, y, z, sortear("red_tulip|pink_tulip|allium", acaso(x, 0, z, 7)))
    ladrilho(p, 9, C, 1, 3)
    banco(p, 5, y, 1, "north", "mud_brick"), banco(p, 13, y, 1, "north", "mud_brick")
    lampiao(p, E, 6, y, 0), lampiao(p, E, 12, y, 0)
    secos(p, 9)
    p.marcar("ponto", 9, y, 3).marcar("ponto", 5, y, 10).marcar("ponto", 13, y, 10)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def torre_dos_pombos(c):
    """A torre dos ninhos: redonda, toda furada por dentro. Aqui quem mora são os galetos, e o adubo deles engorda a roça de melão do lado."""
    p, y, cx, cz = Peca(15, 21, 15), C + 1, 9, 9
    for x in range(15):
        for z in range(15):
            if math.hypot(x - 7, z - 7) < 7.6:
                p.por(x, C, z, E.roda if math.hypot(x - 7, z - 7) < 6.4 else E.aro)
    parede_redonda(p, E, cx, cz, 4.5, y, 8, KAH, {0: PE, 5: "calcite", 6: c.faixa, -1: "mud_bricks"}, piso="packed_mud")
    porta(p, cx, y, cz - 4, "north", c.porta)
    p.encher((cx - 1, y + 2, cz - 4), (cx + 1, y + 2, cz - 4), MADEIRA + "[axis=x]")
    for a, b in aro(3.5):                                                       # os ninhos: a parede de dentro é um tabuleiro de furos
        for h in range(8):
            if (a, b) != (0, -3) and not (abs(a) <= 1 and b < 0 and h < 3):
                k = (round(math.atan2(b, a) * 10 / math.pi) + h) % 2
                p.por(cx + a, y + h, cz + b, "mud_bricks" if k or h == 0 or h == 7 else "hay_block[axis=y]" if acaso(a, h, b, 5) < .3 else "air")
    for a, b in ((-2, 1), (2, 1)):
        p.por(cx + a, y, cz + b, "composter[level=8]")
    p.por(cx, y, cz + 2, "hay_block[axis=x]").por(cx - 1, y, cz + 2, "hay_block[axis=x]")
    # o alto: o terraço, a torrinha do meio e os furos por onde se entra voando
    for a, b in disco(4.5):
        p.por(cx + a, y + 8, cz + b, "packed_mud" if (a, b) not in aro(4.5) else "mud_brick_slab[type=top]")
    for a, b in aro(4.5):
        p.por(cx + a, y + 9, cz + b, KAH if (a + b) % 2 else "mud_brick_slab[type=bottom]")
    parede_redonda(p, E, cx, cz, 2.5, y + 9, 4, KAH, {1: lambda x, yy, z: "air" if (x + z) % 2 else KAH(x, yy, z), 3: c.faixa}, base=False)
    for a, b in disco(1.5):
        p.por(cx + a, y + 8, cz + b, "packed_mud")
    cupula(p, cx, cz, y + 13, 2.5, CUPULA, "meia")
    luz(p, cx, y + 8, cz)
    # o poleiro na sombra do pano e a roça de melão
    sombra(p, 1, 4, 4, 7, y, FEIRA["raizes" if c.pano == "red" else "bodega"], "smooth_sandstone", "spruce_fence", 3)
    poleiro(p, E, 3, y, 5, "north", 2)
    p.por(2, y, 7, "hay_block[axis=x]").por(3, y, 7, "water_cauldron[level=3]")
    for x in range(1, 5):
        for z in range(10, 14):
            p.por(x, C, z, "farmland[moisture=7]" if x in (2, 4) else "water" if x == 3 and z != 10 else "dirt")
            if x in (2, 4):
                p.por(x, y, z, "melon_stem[age=7]" if z % 2 else "melon_stem[age=5]")
            elif x == 1 and z % 2:
                p.por(x, y, z, "melon")
    p.encher((6, C, 0), (8, C, 2), E.rua)
    banco(p, 12, y, 2, "west", "mud_brick"), banco(p, 12, y, 3, "west", "mud_brick"), jarros(p, y, (3, 2), (2, 2))
    lampiao(p, E, 5, y, 1), lampiao(p, E, 10, y, 1)
    secos(p, 11)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 10, y, 3)
    return p.fechar()


def jardim_de_roma(c):
    """O jardim de romã: um fio de água só, de ponta a ponta, muro baixo em volta e fruta vermelha caindo no caminho."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(15):
        for z in range(1, 15):
            if x in (0, 14) or z == 14 or (z == 1 and not 5 <= x <= 9):
                p.encher((x, 0, z), (x, C, z), E.base).por(x, y, z, KAH).por(x, y + 1, z, "mud_brick_slab[type=bottom]")
            else:
                p.por(x, C, z, TIJOLO if 5 <= x <= 9 else "moss_block")
    for x in (4, 10):                                                           # os dois pilares da entrada
        p.encher((x, y, 1), (x, y + 2, 1), KAH).por(x, y + 3, 1, c.faixa).por(x, y + 4, 1, "mud_brick_slab[type=bottom]")
    canal(p, [(7, z) for z in range(4, 11)], C, AZUL)
    for a, b in oito(2, 1):                                                     # o tanque do fim
        fora = (a, b) in beira(oito(2, 1))
        p.por(7 + a, C, 11 + b, AZUL if fora else "water").por(7 + a, C - 1, 11 + b, CLARO)
    p.por(7, C, 9, "water").por(7, y, 11, "lily_pad")
    for i, (x, z) in enumerate(((2, 4), (12, 4), (2, 8), (12, 8), (2, 12), (12, 12))):
        romazeira(p, x, y, z, i)
    canteiro(p, 1, 2, 4, 13, y, E.beira, 4, .5, "moss_block"), canteiro(p, 10, 2, 13, 13, y, E.beira, 5, .5, "moss_block")
    for x, lado in ((5, "east"), (9, "west")):
        banco(p, x, y, 6, lado, "mud_brick"), banco(p, x, y, 5, lado, "mud_brick")
    p.por(5, y, 13, "decorated_pot").por(9, y, 13, "decorated_pot"), p.por(9, y, 3, "barrel[facing=up]").por(9, y + 1, 3, "potted_red_tulip")
    lampiao(p, E, 5, y, 3), lampiao(p, E, 9, y, 9)
    p.encher((6, C, 0), (8, C, 1), E.rua), secos(p, 12)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 6, y, 4).marcar("ponto", 8, y, 8)
    return p.fechar()


def campo_de_acafrao(c):
    """O campo de açafrão, que se colhe antes do sol subir: fileiras de flor roxa, os cestos cheios e, na sombra, a mesa de tirar os três fiozinhos vermelhos."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(15):
        for z in range(15):
            p.por(x, C, z, "packed_mud" if 6 <= x <= 8 or z < 3 or z > 13 or x in (0, 14) or x % 2 == 0 else "coarse_dirt")
            if (z < 3 and not 6 <= x <= 8) and acaso(x, 0, z, 4) < .6:
                p.por(x, C, z, "sand")
    for x in (1, 3, 5, 9, 11, 13):
        for z in range(3, 14):
            if (x < 6 and z > 8):
                continue
            k = acaso(x, 0, z, 9)
            p.por(x, y, z, "allium" if k < .8 else "short_grass" if k < .92 else "air")
    # a sombra e a mesa
    for x in range(1, 6):
        for z in range(9, 14):
            p.por(x, C, z, TIJOLO)
    sombra(p, 1, 9, 5, 13, y, FEIRA["quitutes" if c.pano != "orange" else "raizes"], "smooth_sandstone", "spruce_fence", 3)
    p.encher((2, y, 11), (4, y, 11), "smooth_sandstone_slab[type=top]").por(2, y + 1, 11, "purple_carpet").por(3, y + 1, 11, "red_carpet").por(4, y + 1, 11, "purple_carpet")
    for x in (2, 3, 4):
        p.por(x, y, 13, ("barrel[facing=up]", "purple_wool", "barrel[facing=up]")[x - 2])
    p.por(2, y + 1, 13, "potted_allium")
    banco(p, 2, y, 10, "south", E.madeira), banco(p, 4, y, 10, "south", E.madeira)
    for x, z in ((7, 12), (9, 14), (12, 14)):
        p.por(x, y, z, "purple_wool") if x != 12 else p.por(x, y, z, "hay_block[axis=x]").por(13, y, z, "hay_block[axis=z]")
    # o canal que vem de longe e o poço de onde ele sai
    canal(p, [(10, z) for z in range(3, 14)], C)
    p.encher((9, C, 7), (11, C, 7), "spruce_planks").por(9, y, 7, "air").por(11, y, 7, "air")
    cipreste(p, 1, y, 1, 7, 2), cipreste(p, 13, y, 1, 8, 3)
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 1)
    jarros(p, y, (3, 1), (4, 1))
    secos(p, 13)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 7, y, 9)
    return p.fechar()


def casa_da_agua_de_rosas(c):
    """A casa de quem cura com cheiro: rosa fervendo no tacho de cobre, o cano que atravessa a água fria e, do outro lado, a garrafa pingando."""
    p, y = Peca(13, 14, 16), C + 1
    cela(p, c, 1, 6, 11, 13, barra=c.faixa), laje(p, 1, 6, 11, 13, y + 4)
    entrada(p, c, 6, 6, gente=0)
    trelica(p, 3, y + 1, 6, 1), trelica(p, 9, y + 1, 6, 1), fresta(p, 1, y + 2, 10, "west"), fresta(p, 11, y + 2, 10, "east")
    domo(p, 6, 10, y + 5, 2.5, "meia")
    # a varanda: a banca de um lado, o alambique do outro
    p.encher((1, C, 1), (11, C, 5), TIJOLO)
    for x in range(1, 12):
        for z in range(2, 6):
            p.por(x, y + 3, z, "%s_slab[type=%s]" % (FEIRA["raizes"] if x % 2 else "smooth_sandstone", "bottom" if z == 2 else "top"))
    for x in (1, 11):
        p.encher((x, y, 2), (x, y + 2, 2), MADEIRA + "[axis=y]").por(x, y, 2, "mud_bricks")
    banca(p, "benzedeira", 3, y, 4)
    p.por(2, y, 4, "smooth_sandstone_slab[type=top]").por(2, y + 1, 4, "potted_pink_tulip").por(4, y, 4, "smooth_sandstone_slab[type=top]").por(4, y + 1, 4, "potted_red_tulip")
    p.por(8, y, 5, "mud_bricks").por(8, y + 1, 5, "waxed_copper_block").por(8, y + 2, 5, "waxed_cut_copper_slab[type=bottom]").por(9, y + 1, 5, "waxed_copper_chain[axis=x]").por(9, y, 5, "water_cauldron[level=3]").por(10, y, 5, "decorated_pot")
    p.por(6, y + 2, 4, E.luz + "[hanging=true]")
    # dentro
    mobiliar(p, E, c, (2, 7, 10, 12), y, [(6, 7)], 1, "ervas", comer_no_chao)
    luz(p, 4, y + 4, 9), luz(p, 8, y + 4, 9)
    # em cima, as pétalas secando; atrás, a roseira
    for x in range(2, 11):
        for z in (7, 8, 12):
            if abs(x - 6) > 2 and acaso(x, 0, z, 3) < .8 or z == 12 and x % 3 == 0:
                p.por(x, y + 5, z, sortear("pink_carpet*3|red_carpet", acaso(x, 1, z, 3)))
    for x in range(1, 12):
        for z in (14, 15):
            p.por(x, C, z, "moss_block")
            if z == 14 and x % 2:
                p.por(x, y, z, "rose_bush[half=lower]").por(x, y + 1, z, "rose_bush[half=upper]")
            else:
                p.por(x, y, z, sortear("pink_tulip*2|red_tulip*2|poppy|fern", acaso(x, 0, z, 14)))
    for z in (8, 9, 10, 11):
        for x in (0, 12):
            p.por(x, C, z, "moss_block").por(x, y, z, "rose_bush[half=lower]").por(x, y + 1, z, "rose_bush[half=upper]") if z % 2 else p.por(x, C, z, "moss_block").por(x, y, z, "pink_tulip")
    p.por(6, C, 0, E.pedra), lampiao(p, E, 12, y, 1), jarros(p, y, (0, 2), (0, 3))
    secos(p, 14)
    p.marcar("ponto", 6, y, 3)
    return p.fechar()


def boca_do_canal(c):
    """A pracinha da água: o poço do canal que vem da serra por baixo da terra, o molinete de quem desce para limpar e a cisterna de cúpula, com a escada até a bica."""
    p, y = Peca(17, 15, 17), C + 1
    for x in range(17):
        for z in range(17):
            if math.hypot(x - 8, z - 8) < 8.4:
                p.por(x, C, z, "packed_mud" if acaso(x, 0, z, 5) < .75 else CLARO)
    # as bocas em fila, cada uma no meio da terra que saiu dela
    for i, (cx, cz) in enumerate(((3, 5), (3, 10), (4, 14))):
        for a, b in disco(2.24 if i < 2 else 1.5):
            if p.dentro(cx + a, 0, cz + b) and (a or b):
                d = math.hypot(a, b)
                p.por(cx + a, C, cz + b, "coarse_dirt")
                if d > 1.1 or i == 2:
                    p.por(cx + a, y, cz + b, sortear("sandstone_slab[type=bottom]|mud_brick_slab[type=bottom]", acaso(a, i, b, 2)) if d > 2 or i == 2 else "packed_mud")
        p.por(cx, 0, cz, "mud_bricks").por(cx, 1, cz, "water").por(cx, 2, cz, "air")
        for a, b in PASSO.values():
            p.encher((cx + a, 0, cz + b), (cx + a, C, cz + b), "mud_bricks")
        p.por(cx, C, cz, "spruce_trapdoor[facing=north,half=top,open=false]")
    # o molinete em cima da primeira
    for a in (-1, 1):
        p.encher((3 + a, y, 5), (3 + a, y + 2, 5), "spruce_fence")
    p.encher((2, y + 3, 5), (4, y + 3, 5), "stripped_oak_log[axis=x]").por(1, y + 3, 5, "spruce_trapdoor[facing=west,half=bottom,open=true]").por(5, y + 3, 5, "spruce_trapdoor[facing=east,half=bottom,open=true]")
    p.encher((3, y + 1, 5), (3, y + 2, 5), "iron_chain[axis=y]")
    # a cisterna: a cúpula, a escada que desce dois degraus e a bica de cobre
    X, Z = 11, 11
    parede_redonda(p, E, X, Z, 4.5, y, 2, KAH, {0: PE, 1: friso(c.faixa)}, piso=CLARO)
    cupula(p, X, Z, y + 2, 4.5, CUPULA, "meia")
    for a, b in disco(3.5):
        p.por(X + a, C, Z + b, "water").por(X + a, C - 1, Z + b, "water").por(X + a, C - 2, Z + b, CLARO)
    for a, b in aro(3.5):
        p.por(X + a, C, Z + b, CLARO)
    p.encher((X - 1, y, Z - 5), (X + 1, y + 3, Z - 4), KAH)                     # a frente alta, em arco
    p.encher((X - 2, 0, Z - 5), (X - 2, y + 3, Z - 5), KAH).encher((X + 2, 0, Z - 5), (X + 2, y + 3, Z - 5), KAH).encher((X - 2, y + 4, Z - 5), (X + 2, y + 4, Z - 5), friso(c.faixa)).encher((X - 2, y + 5, Z - 5), (X + 2, y + 5, Z - 5), "mud_brick_slab[type=bottom]")
    p.encher((X - 1, 0, Z - 5), (X + 1, C, Z - 5), E.base)
    arco(p, X - 1, X + 1, y, Z - 5, 3, KAH, "mud_brick", "ogiva"), p.encher((X, y, Z - 4), (X, y + 1, Z - 4), "air").por(X, C, Z - 4, CLARO)
    pega_vento(p, X + 3, Z + 4, y, 8, 1, c.faixa, varas=False)
    # a sombra do plátano, os bancos e as moringas enchendo
    romazeira(p, 14, y, 3, 6)
    p.por(14, C, 3, "moss_block")
    for x, lado in ((6, "south"), (7, "south"), (10, "south"), (11, "south")):
        banco(p, x, y, 2, lado, E.madeira)
    banco(p, 7, y, 15, "north", E.madeira), jarros(p, y, (9, 5), (13, 5), (8, 6), (6, 15))
    p.por(6, y, 6, "barrel[facing=up]").por(6, y, 5, "decorated_pot").por(1, y, 8, "barrel[facing=up]").por(2, y, 8, "hay_block[axis=x]")
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.rua), secos(p, 15)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 7, y, 7).marcar("ponto", 6, y, 10)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casinha_de_cupula(c):
    """A casa pequena da Pérsia: um cômodo só, parede grossa e, no lugar do telhado, uma cúpula com um olho de vidro."""
    p, y = Peca(9, 12, 9), C + 1
    alicerce(p, E, 1, 1, 7, 7), p.encher((2, C, 2), (6, C, 6), E.piso)
    p.encher((2, y, 2), (6, y + 3, 6), "air").paredes((1, y, 1), (7, y + 2, 7), "packed_mud").paredes((1, y, 1), (7, y, 7), "mud_bricks").paredes((1, y + 2, 1), (7, y + 2, 7), lambda x, yy, z: c.faixa if (x + z) % 2 else CLARO)
    p.encher((1, y + 3, 1), (7, y + 3, 7), "mud_bricks")
    for a, b in disco(2.5):
        p.por(4 + a, y + 3, 4 + b, "air")
    for a, b in aro(3.5):
        p.por(4 + a, y + 3, 4 + b, "mud_bricks")
    t = cupula(p, 4, 4, y + 4, 3.5, CUPULA, "baixa")
    p.por(4, t - 1, 4, "light_blue_stained_glass")
    porta(p, 4, y, 1, "north", c.porta), p.encher((3, y, 1), (3, y + 1, 1), c.faixa).encher((5, y, 1), (5, y + 1, 1), c.faixa)
    for x, l in ((1, "west"), (7, "east")):
        p.por(x, y + 1, 4, "light_blue_stained_glass_pane")
    cama(p, 2, y, 5, "south", c.pano)
    p.por(4, y, 6, "barrel[facing=up]").por(4, y + 1, 6, c.flores[0]).por(5, y, 6, "crafting_table").por(6, y, 6, "decorated_pot").por(6, y, 3, "barrel[facing=west]")
    for x in (3, 4, 5):
        p.por(x, y, 4, ("red" if x != 4 else "blue") + "_carpet").por(x, y, 3, ("red" if x != 4 else "orange") + "_carpet")
    p.por(2, y + 2, 2, "air")
    return p


def torrinha_de_ninhos(c):
    """A torre dos ninhos, em tamanho de quintal: guarda a ração embaixo e, em cima, tem furo para todo mundo entrar."""
    p, y = Peca(7, 16, 7), C + 1
    parede_redonda(p, E, 3, 3, 2.9, y, 7, "packed_mud", {0: "mud_bricks", 4: c.faixa, 5: lambda x, yy, z: "spruce_fence" if (x + z) % 2 else "packed_mud", -1: "mud_bricks"})
    cupula(p, 3, 3, y + 7, 2.9, CUPULA, "meia")
    m = min(z for x, z in {(3 + a, 3 + b) for a, b in aro(2.9)} if x == 3)
    porta(p, 3, y, m, "north", c.porta), p.por(3, y + 2, m, MADEIRA + "[axis=x]")
    p.por(2, y, 4, "hay_block[axis=x]").por(3, y, 4, "hay_block[axis=x]").por(4, y, 4, "composter[level=6]").por(2, y + 1, 4, "hay_block[axis=z]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:desert", "minecraft:badlands", "minecraft:eroded_badlands")
CASAS = dict(casa_de_patio=casa_de_patio, casa_de_abyaneh=casa_de_abyaneh, casa_da_chuva=casa_da_chuva, tenda_preta=tenda_preta)
GRANDES = dict(pousada_da_caravana=pousada_da_caravana, feira_coberta=feira_coberta)
MARCO = torre_de_vento
TERREIRO = torre_dos_pombos
VERDES = dict(jardim_de_roma=jardim_de_roma, campo_de_acafrao=campo_de_acafrao)
BENZEDEIRA = casa_da_agua_de_rosas
PRACINHA = boca_do_canal
PLANTAS = dict(casinha_de_cupula=casinha_de_cupula, torrinha_de_ninhos=torrinha_de_ninhos)
