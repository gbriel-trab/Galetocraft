"""O Vietnã: da rua amarela de casas-loja às casas de folha do delta, com o arroz em degraus e a roda de bambu no meio.

As casas são de quatro lugares do mesmo país: a casa-tubo do porto antigo, a casa de três vãos do norte, a de estacas dos Tày e a de folha do sul.
Ficam de fora altar, pagode, estátua, dragão de palácio, farda e briga de galo de verdade. Nada daqui é da Tailândia, das Filipinas nem da China.
A pesquisa e os endereços estão na documentação do povo.
"""
from ..kit import *
from ..formas import arco
from ..moveis_da_casa import comer, comer_no_chao, mobiliar
from ..partes import bambuzal_de, canal, cobrir, jarros, subida
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas
from .praia import coqueiro
from .praia import rede as rede_de_dormir
from .rio import agua, bananeira, canoa, margem, vitoria

C = CHAO
AMARELO = "yellow_terracotta"
TELHA = Telha("mud_brick*5|brick*3|mossy_cobblestone", 3)                          # a telha velha, com musgo
CAPA = Telha("mud_brick*3|mossy_cobblestone", 9)                                   # a que cobre a empena e o muro
CAL = Telha("smooth_sandstone")                                                    # a cumeeira caiada
FOLHA = Telha("mud_brick*4|spruce*3|jungle", 5)                                    # a folha de palmeira
ESCURA = "dark_oak"                                                                # a madeira das casas de rua
COLUNA = "dark_oak_log"
BAMBU, BAMBU_SECO = "bamboo_block", "stripped_bamboo_block"
TIJOLO = mistura("mud_bricks*4|packed_mud*2|bricks", 4)
TIJOLO_VELHO = mistura("bricks*5|mud_bricks*3|mossy_cobblestone", 6)
SEDA = ("ochre_froglight", "pearlescent_froglight", "verdant_froglight", "shroomlight")


# ------------------------------------------------------------------ a telha, a empena e a lanterna
def empena(p, t, x, z0, z1, parede):
    """A parede do lado passa um palmo da telha e leva a capa dela: é o que segura o fogo do vizinho e o que se vê da rua."""
    for z in range(z0, z1 + 1):
        _, h, tipo, lado = t.c[x, z]
        p.por(x, h, z, parede)
        if tipo == "b":
            p.por(x, h + 1, z, CAPA.laje("bottom"))
        elif tipo == "e":
            p.por(x, h + 1, z, CAPA.escada(lado))
        else:
            p.por(x, h + 1, z, CAPA.cheio())
        if tipo == "c":
            p.por(x, h + 2, z, CAL.laje("bottom"))


def telhado_da_rua(p, x0, z0, x1, z1, y, parede, jeito="bt", empenas=(True, True)):
    """A telha velha entre duas empenas, com a cumeeira caiada de pontas viradas para cima. Devolve (a altura da cumeeira, o telhado)."""
    n = z1 - z0 + 2
    assert n % 2 == 0, "o vão não tem meio para a cumeeira"
    perfil = (jeito * 20)[:n // 2]
    t = Telhado(E)
    topo = t.duas_aguas(x0, x1, z0 - 1, z1 + 1, y, perfil, perfil)
    t.oitao(p, (x0, x1), range(z0, z1 + 1), y, parede)
    t.por(p, [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if x in (x0, x1) or z in (z0, z1)])
    for x, tem in zip((x0, x1), empenas):
        if tem:
            empena(p, t, x, z0 - 1, z1 + 1, parede)
    m = z0 - 1 + n // 2
    for x, lado in ((x0 + 1, "west"), (x1 - 1, "east")):                        # a ponta que vira
        p.por(x, topo, m, "smooth_sandstone_stairs[facing=%s]" % lado)
    return topo, t


def pontas(p, x0, x1, z0, z1, y):
    """As quatro quinas viradas para cima de um telhado de quatro águas."""
    for x, lado in ((x0, "west"), (x1, "east")):
        for z in (z0, z1):
            p.por(x, y, z, "smooth_sandstone_stairs[facing=%s]" % lado)


def lanterna(p, x, y, z, k=0, fio=0):
    """Uma lanterna de seda. fio: quantos blocos de corrente a seguram."""
    p.por(x, y, z, SEDA[k % 4])
    for h in range(fio):
        p.por(x, y + 1 + h, z, "iron_chain[axis=y]")


def fileira(p, y, z, *xs, k=0):
    """Lanternas de seda em fila debaixo de uma viga, cada uma de uma cor."""
    for i, x in enumerate(xs):
        lanterna(p, x, y, z, k + i)


def veneziana(p, c, x, y, z, lado, larg=1, alto=2, folhas=True):
    """Janela comprida de duas folhas de madeira, abertas para o lado. (x, y, z) é a ponta de menor x e z."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i in range(larg):
        p.encher((x + ex * i, y, z + ez * i), (x + ex * i, y + alto - 1, z + ez * i), E.vidro)
    for i in (-1, larg) if folhas else ():
        for j in range(alto):
            p.por(x + ex * i + dx, y + j, z + ez * i + dz, folha(c.folha, lado))


def buganvilia(p, *lugares, s=1):
    """A flor de papel que cai do muro e da varanda. lugares: (x, y, z) onde ela pode ficar."""
    for x, y, z in lugares:
        if p.dentro(x, y, z) and p.ver(x, y, z) is None and not p.na_roda(x, z) and acaso(x, y, z, s) < .9:
            p.por(x, y, z, sortear("flowering_azalea_leaves[persistent=true]*4|azalea_leaves[persistent=true]", acaso(x, y, z, s + 1)))


# ------------------------------------------------------------------ plantas
def _verde(p, x, y, z, bloco):
    if p.dentro(x, y, z) and not p.na_roda(x, z) and p.ver(x, y, z) is None:
        p.por(x, y, z, bloco)


def areca(p, x, y, z, alto=6, s=1):
    """A palmeira de areca: um tronco fino e direito e um penacho em cima. Vai sempre na frente da casa."""
    p.encher((x, y, z), (x, y + alto - 1, z), "pale_oak_fence").por(x, y + alto, z, BAMBU + "[axis=y]")
    _verde(p, x, y + alto + 1, z, "jungle_leaves[persistent=true]")
    for i, (a, b) in enumerate(PASSO.values()):
        for n, h in ((1, 1), (2, 1), (2, 0)) if (i + s) % 2 else ((1, 1), (1, 0), (2, 0)):
            _verde(p, x + a * n, y + alto + h, z + b * n, "jungle_leaves[persistent=true]")


def flamboaia(p, x, y, z, s=1, alto=4):
    """O flamboaiã das férias: copa de guarda-sol, verde por baixo e vermelha por cima."""
    p.encher((x, y, z), (x, y + alto, z), "jungle_wood[axis=y]")
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if acaso(x + a, 1, z + b, s) < .6:
            _verde(p, x + a, y + alto - 1, z + b, "jungle_wood[axis=%s]" % ("x" if a else "z"))
    for h, r, flor in ((alto, 3.2, .12), (alto + 1, 2.8, .62), (alto + 2, 1.5, .8)):
        for a, b in disco(r):
            if math.hypot(a, b) < r - .8 or acaso(x + a, h, z + b, s) < .7:
                _verde(p, x + a, y + h, z + b, "nether_wart_block" if acaso(x + a, h, z + b, s + 5) < flor else "mangrove_leaves[persistent=true]")


def figueira(p, x, y, z, s=1, alto=5):
    """A figueira da entrada da aldeia: tronco de raízes, copa larga e os fios que descem dela até o chão."""
    p.encher((x, y, z), (x, y + alto, z), "jungle_wood[axis=y]")
    for i, (a, b) in enumerate(PASSO.values()):
        if (i + s) % 4 != 3:
            _verde(p, x + a, y, z + b, "mangrove_roots")
    fios = []
    for h, r in ((alto - 1, 2.6), (alto, 3.6), (alto + 1, 3), (alto + 2, 1.8)):
        for a, b in disco(r):
            if math.hypot(a, b) < r - .9 or acaso(x + a, h, z + b, s) < .72:
                _verde(p, x + a, y + h, z + b, "mangrove_leaves[persistent=true]")
                if h == alto - 1 and math.hypot(a, b) > 1.2 and acaso(x + a, 9, z + b, s) < .45:
                    fios.append((x + a, z + b))
    for a, b in fios:
        if (p.ver(a, y + alto - 1, b) or ("",))[0].endswith("mangrove_leaves"):
            _verde(p, a, y + alto - 2, b, "mangrove_propagule[hanging=true,age=4]")


def mata(p, s, cheio=.42, y=C + 1):
    """O que nasce sozinho no fundo do lote e no pé do muro."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is not None or p.ver(x, y - 1, z) is not None:
                continue
            na_beira = x in (0, larg - 1) or z == fundo - 1
            if acaso(x, y, z, s) < (cheio if na_beira else cheio * .5):
                p.por(x, y - 1, z, "grass_block").por(x, y, z, sortear("fern*5|short_grass*4|pink_tulip*2|azalea|big_dripleaf[facing=north]|orange_tulip|allium", acaso(x, y, z, s + 1)))


def calcar(p, x0, z0, x1, z1, bloco=None, s=3):
    """Chão de tijolo gasto, com a beira comida pela grama."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, C, z) is None and (x0 < x < x1 or z0 < z < z1 or x1 - x0 < 2 or acaso(x, 0, z, s) < .85):
                p.por(x, C, z, bloco or TIJOLO)


# ------------------------------------------------------------------ o que é do trabalho
def palha_no_mastro(p, x, y, z, alto=4):
    """A palha do arroz empilhada em volta de um mastro, para o ano todo."""
    for h in range(alto):
        for a, b in disco(1.5) if h < alto - 1 else [(0, 0), *PASSO.values()]:
            if p.dentro(x + a, y + h, z + b):
                p.por(x + a, y + h, z + b, "hay_block[axis=y]")
    for a, b in PASSO.values():
        if p.dentro(x + a, y + alto, z + b):
            p.por(x + a, y + alto, z + b, "bamboo_slab[type=bottom]")
    p.por(x, y + alto, z, "hay_block[axis=y]").encher((x, y + alto + 1, z), (x, y + alto + 2, z), "bamboo_fence")


def arroz_no_sol(p, x0, z0, x1, z1, y=C + 1, s=1):
    """O arroz colhido seca no pátio, espalhado com o pé."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, y, z) is None and acaso(x, 5, z, s) < .88:
                p.por(x, y, z, "yellow_carpet")


def barco_de_cesto(p, cx, y, cz, virado=False):
    """O barco redondo do pescador: um cesto de bambu do tamanho de uma mesa, calafetado de piche. (cx, cz): o canto de menor x e z do miolo de 2 por 2."""
    for a in range(-1, 3):
        for b in range(-1, 3):
            quina, fora = a in (-1, 2) and b in (-1, 2), a in (-1, 2) or b in (-1, 2)
            x, z = cx + a, cz + b
            if quina:                                                           # na quina a tábua dobra
                p.por(x, y, z, "dark_oak_stairs[facing=%s,half=%s,shape=outer_%s]" % ("south" if b == -1 else "north", "bottom" if virado else "top", "left" if (a == -1) == (b == -1) else "right"))
            elif fora:
                lado = "west" if a == -1 else "east" if a == 2 else "north" if b == -1 else "south"
                p.por(x, y, z, "dark_oak_stairs[facing=%s,half=%s]" % (OPOSTO[lado], "bottom" if virado else "top"))
            else:
                p.por(x, y, z, "stripped_dark_oak_wood" if virado else "spruce_slab[type=bottom]")


def barco_no_largo(p, e, x, y, z):
    """No largo do sítio, o barco de cesto do lado do remo e da rede, esperando a maré."""
    barco_de_cesto(p, x - 1, y, z - 1)              # um passo para lá do banco: quem senta tem onde pôr os pés
    p.por(x - 1, y + 1, z, "bamboo_slab[type=bottom]")
    p.encher((x + 2, y, z), (x + 2, y + 1, z), "bamboo_fence").encher((x + 4, y, z), (x + 4, y + 1, z), "bamboo_fence")
    p.encher((x + 2, y + 2, z), (x + 4, y + 2, z), "bamboo_slab[type=bottom]").por(x + 3, y + 1, z, "cobweb")
    p.por(x + 3, y, z, "barrel[facing=up]").por(x + 4, y, z - 1, "composter[level=4]")
    servico(p, "pesca", x + 3, y, z)


# ------------------------------------------------------------------ a rua, o largo, a feira e a entrada
def rua_das_lanternas(p, e, comprido, oeste, leste, semente, calcada):
    """A rua de tijolo gasto. Na cidade e na vila as lanternas de seda atravessam de um lado ao outro, bem no alto."""
    for z in range(comprido):
        for x in range(1, 8):
            if 2 <= x <= 6 and (calcada or 3 <= x <= 5 or acaso(x, 0, z, semente) < .75):
                p.por(x, 0, z, TIJOLO)
            elif calcada and x in (1, 7):
                p.por(x, 0, z, "smooth_sandstone")
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        for z in range(max(0, meio - 8), min(comprido, meio + 9)) if tem else range(1, comprido - 1):
            if tem:                                                             # passagem até o lote
                p.por(x, 0, z, TIJOLO).por(dentro, 0, z, TIJOLO)
            elif z % 7 != 3 and acaso(x, 1, z, semente + 2) < .5:
                p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
    a, b = 1 if oeste else 0, 7 if leste else 8
    for i, z in enumerate(range(4, comprido - 1, 10)):
        for x in (a, b):
            p.por(x, 0, z, TIJOLO).por(x, 1, z, e.pe).encher((x, 2, z), (x, 7, z), "bamboo_fence")
        for x in range(a + 1, b):
            p.por(x, 7, z, "iron_chain[axis=x]")
        for j, x in enumerate((2, 4, 6)):
            lanterna(p, x, 6, z, i + j + semente)


def _arrozal_do_alto(x, z, d):
    """O largo da cidade: o morro de arroz visto de cima, cada degrau de um verde até o dourado, com o barranco de barro entre um e outro."""
    if not 9.8 < d < 21 or abs(z) > 17:
        return TIJOLO(x, 0, z)

    def morro(x, z):
        return 2.1 * math.sin(x * .19 + 1.3) + 1.7 * math.sin(z * .24 - .6) + 1.2 * math.sin((x + z) * .15 + 2) + .055 * x
    n = math.floor(morro(x, z) * 1.15)
    if any(math.floor(morro(x + a, z + b) * 1.15) < n for a, b in PASSO.values()):
        return "smooth_sandstone"
    return ("green_terracotta", "lime_terracotta", "lime_terracotta", "yellow_terracotta", "packed_mud")[n % 5]


PANO = dict(bodega=("light_blue", "white"), quitutes=("red", "yellow"), racao=("lime", "white"), ferraria=("brown", "yellow"), raizes=("green", "white"), armarinho=("magenta", "white"), olaria=("blue", "white"),
            barbearia=("pink", "white"), cordel=("orange", "white"), garimpo=("cyan", "white"), botequim=("brown", "white"))
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", c3="melon", t1="=melon_slice,glow_berries,melon_slice", t3="", f1=("barrel[facing=north]", "=string,lead,string"), f2=("barrel[facing=up]",), f3=("pumpkin", "=candle,,candle"), l="composter[level=5]", r="bamboo_block[axis=x]"),
    quitutes=dict(c1="bamboo_slab[type=top]", c3="bamboo_slab[type=top]", t1="=cookie,cookie,cookie", t3="=bowl,galetocraft:pho,bowl", f1=("smoker[facing=north,lit=true]",), f2=("barrel[facing=up]", "potted_fern"), f3=("water_cauldron[level=3]",), l="barrel[facing=up]", r="barrel[facing=up]"),
    racao=dict(c1="hay_block[axis=x]", c3="composter[level=8]", t1="", t3="", f1=("hay_block[axis=z]", "=wheat,wheat_seeds,wheat"), f2=("barrel[facing=up]",), f3=("hay_block[axis=x]", "potted_fern"), l="composter[level=6]", r="hay_block[axis=y]"),
    ferraria=dict(c1="fletching_table", c3="stripped_bamboo_block[axis=x]", t1="", t3="=bamboo,bundle,bamboo", f1=("bamboo_block[axis=x]", "=fishing_rod,,shears"), f2=("crafting_table",), f3=("bamboo_mosaic", "=bundle,bowl,bundle"), l="stripped_bamboo_block[axis=y]", r="bamboo_block[axis=y]"),
    raizes=dict(c1="moss_block", c3="moss_block", t1="potted_azalea_bush", t3="potted_allium", f1=("barrel[facing=north]", "=honey_bottle,glass_bottle,honey_bottle"), f2=("water_cauldron[level=3]",), f3=("barrel[facing=north]", "potted_fern"), l="flowering_azalea", r="big_dripleaf[facing=north]"),
    armarinho=dict(c1="magenta_wool", c3="yellow_wool", t1="pink_carpet", t3="orange_carpet", f1=("light_blue_wool", "red_wool"), f2=("loom[facing=north]",), f3=("lime_wool", "white_wool"), l="bamboo_mosaic", r="bamboo_mosaic"),
    olaria=dict(c1="smooth_sandstone", c3="smooth_sandstone", t1="flower_pot", t3="decorated_pot", f1=("decorated_pot", ""), f2=("blue_glazed_terracotta", "flower_pot"), f3=("terracotta", "decorated_pot"), l="decorated_pot", r="decorated_pot"),
    barbearia=dict(c1="bamboo_slab[type=top]", c3="bamboo_slab[type=top]", poste=(), t1="potted_pink_tulip", t3="=shears,,pink_petals", f1=("bamboo_planks", "light_gray_stained_glass_pane"), f2=("water_cauldron[level=3]",), f3=("bamboo_planks", "potted_flowering_azalea_bush"), l="bamboo_mosaic", r="bamboo_mosaic"),
    cordel=dict(c1="bookshelf", c3="bookshelf", t1="=paper,painting,paper", t3="potted_red_tulip", f1=("bookshelf", "=painting,,painting"), f2=("lectern[facing=north]",), f3=("bookshelf", "=ink_sac,paper,orange_dye"), l="barrel[facing=up]", r="barrel[facing=up]"),
    garimpo=dict(c1="smooth_sandstone", c3="stonecutter[facing=north]", t1="=nautilus_shell,prismarine_crystals,", t3="", f1=("barrel[facing=up]", "=glow_ink_sac,,prismarine_shard"), f2=("sand",), f3=("barrel[facing=up]", "=nautilus_shell,,prismarine_crystals"), l="barrel[facing=up]", r="barrel[facing=up]"),
    botequim=dict(c1="dark_oak_planks", c3="dark_oak_planks", t1="=cocoa_beans,bowl,cocoa_beans", t3="potted_fern", f1=("barrel[facing=north]", "=cocoa_beans,milk_bucket,cocoa_beans"), f2=("smoker[facing=north,lit=true]",), f3=("barrel[facing=north]", "=bowl,bowl,bowl"), l="dark_oak_stairs[facing=south]", r="dark_oak_stairs[facing=south]"))   # os banquinhos da calçada


def banca_do_mercado(e, oficio):
    """A banca do mercado: a coberta de esteira arqueada dos barcos do delta em cima de quatro varas de bambu, com uma lanterna de seda em cada ponta da frente."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    a, b = PANO[oficio]
    k = list(PANO).index(oficio)
    for x, lado in ((0, "east"), (4, "west")):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), "bamboo_fence")
        lanterna(p, x, 3, 0, k + (x > 0))
        for z in (1, 2, 3):
            p.por(x, 3, z, "bamboo_mosaic_stairs[facing=%s]" % lado)
    for z in range(4):
        for x in (1, 2, 3):
            p.por(x, 4, z, "%s_slab[type=bottom]" % ("bamboo_mosaic" if x == 2 or z % 2 else "bamboo"))
    for x in (1, 2, 3):
        p.por(x, 3, 0, (a if x != 2 else b) + "_wool")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


def lampiao_de_seda(p, e, x, y, z, eixo="x"):
    """O lampião da praça: uma vara de bambu com um chapéu cônico em cima e uma lanterna de seda de cada lado."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, e.pe).encher((x, y + 1, z), (x, y + 3, z), "bamboo_fence").por(x, y + 4, z, BAMBU + "[axis=y]")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            if a or b:
                p.por(x + a, y + 5, z + b, "bamboo_mosaic_slab[type=bottom]")
    p.por(x, y + 5, z, "bamboo_mosaic").por(x, y + 6, z, "bamboo_mosaic_slab[type=bottom]")
    for i, d in enumerate((-1, 1)):
        p.por(x + d * dx, y + 4, z + d * dz, "bamboo_slab[type=top]")
        lanterna(p, x + d * dx, y + 3, z + d * dz, abs(x + z) + i)


def pedra_na_bacia(p, e, x, y, z):
    """A paisagem em miniatura: morros de pedra saindo da água numa bacia, com moitinha no lugar de árvore. Quem olha de perto viaja."""
    roda = aro(3.4)
    for a, b in disco(3.4):
        p.por(x + a, y - 1, z + b, "stone_bricks").por(x + a, y, z + b, "smooth_sandstone" if (a, b) in roda else "water")
    morros = {(0, 0): 4, (1, 0): 3, (0, 1): 2, (-1, 0): 2, (1, 1): 2, (0, -1): 1, (-2, 1): 1, (1, -1): 1, (2, 0): 1}
    for (a, b), alto in morros.items():
        for h in range(alto):
            p.por(x + a, y + h, z + b, sortear("stone*3|andesite*2|mossy_cobblestone*2|tuff", acaso(a, h, b, 3)))
    p.por(x, y + 4, z, "pointed_dripstone[thickness=tip,vertical_direction=up]").por(x + 1, y + 3, z, "moss_carpet").por(x - 1, y + 1, z, "moss_block").por(x - 1, y + 2, z, "azalea").por(x, y + 2, z + 1, "moss_carpet")
    p.por(x + 1, y + 2, z + 1, "pointed_dripstone[thickness=tip,vertical_direction=up]").por(x, y + 1, z - 1, "moss_carpet").por(x - 2, y, z + 1, "moss_block").por(x - 2, y + 1, z + 1, "flowering_azalea").por(x + 2, y + 1, z, "moss_carpet").por(x + 1, y + 1, z - 1, "moss_carpet")
    p.por(x - 1, y + 1, z - 1, "lily_pad").por(x - 1, y + 1, z + 2, "lily_pad")


def porteira(e, calcada=False):
    """O portão da aldeia: tijolo velho, um arco por onde passa a carroça de arroz e um telhadinho em cima do outro, com bambu dos dois lados."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for x0, x1 in ((3, 5), (11, 13)):
        p.encher((x0, 0, T - 1), (x1, C, T + 1), E.base).encher((x0, C + 1, T - 1), (x1, C + 7, T + 1), TIJOLO_VELHO)
    p.encher((6, C + 1, T - 1), (10, C + 7, T + 1), TIJOLO_VELHO)
    arco(p, 6, 10, C + 1, T - 1, 5, TIJOLO_VELHO, "mud_brick", "redondo", 3)
    # as colunas caiadas de amarelo e a faixa de cima
    for z in (T - 1, T + 1):
        for x in (4, 12):
            p.encher((x, C + 2, z), (x, C + 6, z), AMARELO)
        p.encher((3, C + 7, z), (13, C + 7, z), "smooth_sandstone")
    placa(p, 8, C + 7, T - 2, "north")                                          # do lado de fora, debaixo do beiral: dentro do arco os degraus tapam o nome
    p.encher((7, C + 6, T), (9, C + 6, T), COLUNA + "[axis=x]")
    # o primeiro telhado, a casinha de cima e o segundo
    t = Telhado(E)
    alto = t.quatro_aguas(2, 14, T - 2, T + 2, C + 8, "bt")
    t.por(p), pontas(p, 2, 14, T - 2, T + 2, C + 9)
    p.encher((6, alto, T - 1), (10, alto + 1, T + 1), AMARELO)
    for x in (7, 9):
        for z in (T - 1, T + 1):
            p.por(x, alto + 1, z, E.vidro)
    t = Telhado(E)
    cume = t.quatro_aguas(5, 11, T - 2, T + 2, alto + 2, "bt")
    t.por(p), pontas(p, 5, 11, T - 2, T + 2, alto + 3)
    p.por(7, cume, T, "smooth_sandstone_stairs[facing=west]").por(9, cume, T, "smooth_sandstone_stairs[facing=east]")
    for x in (5, 11):                                                           # duas lanternas na frente
        lanterna(p, x, C + 6, T - 2, x)
        p.por(x, C + 7, T - 2, COLUNA + "[axis=z]")
    # o muro baixo e o bambu
    for x in (0, 1, 2, 14, 15, 16):
        p.encher((x, 0, T), (x, C, T), E.base).por(x, C + 1, T, TIJOLO_VELHO).por(x, C + 2, T, CAPA.laje("bottom"))
    bambuzal_de(p, [(0, 9), (1, 9), (1, 10), (0, 11), (2, 9), (15, 9), (16, 9), (15, 10), (16, 11), (14, 9), (0, 5), (1, 4), (16, 5), (15, 4)], 5, 7, 13)
    figueira(p, 2, C + 1, 2, 3, 4), banco(p, 4, C + 1, 3, "east", ESCURA), banco(p, 4, C + 1, 4, "east", ESCURA)
    areca(p, 13, C + 1, 2, 6, 1), areca(p, 13, C + 1, 12, 7, 2)
    lampiao(p, e, 5, C + 1, 1), lampiao(p, e, 11, C + 1, 12), jarros(p, C + 1, (12, 4), (4, 10))
    mata(p, 16, .6)
    return saida_da_entrada(p, e)


E = Estilo(
    id="vietna",
    cores=[Cor("mud_bricks", "dark_oak_door", "warped_trapdoor", ("potted_orange_tulip", "potted_fern", "potted_dandelion"), "yellow"),
           Cor("bricks", "mangrove_door", "dark_oak_trapdoor", ("potted_red_tulip", "potted_pink_tulip", "potted_fern"), "red"),
           Cor("warped_planks", "warped_door", "spruce_trapdoor", ("potted_allium", "potted_pink_tulip", "potted_blue_orchid"), "light_blue"),
           Cor("bamboo_planks", "jungle_door", "warped_trapdoor", ("potted_fern", "potted_flowering_azalea_bush", "potted_orange_tulip"), "lime")],
    parede=AMARELO,
    telha=TELHA, cumeeira=CAL,
    madeira=ESCURA, esteio=COLUNA,
    base=mistura("stone_bricks*4|mossy_stone_bricks*2|cobblestone"),
    piso=mistura("spruce_planks"),
    ladrilho=mistura("mud_bricks"),
    muro="mud_bricks", capa="mud_brick", vidro="glass_pane",
    rua=TIJOLO, leito=rua_das_lanternas, alto_da_rua=8,
    pedra=TIJOLO,
    roda=mistura("packed_mud*6|coarse_dirt"), risco="smooth_sandstone", aro=mistura("mud_bricks*5|bricks*2"),
    praca=_arrozal_do_alto,
    jardim="pink_tulip*3|orange_tulip*2|dandelion*2|fern*3|short_grass*3|allium",
    arbusto="flowering_azalea*3|azalea*2|big_dripleaf[facing=north]",
    moita="flowering_azalea*2|azalea",
    mato="short_grass*5|fern*4|pink_tulip|orange_tulip|allium",
    beira="flowering_azalea*3|azalea*2|fern*4|pink_tulip*3|orange_tulip*2|short_grass*3|big_dripleaf[facing=north]",
    mureta="mud_bricks*4|bricks*2|mossy_cobblestone",
    sebe="flowering_azalea_leaves[persistent=true]*5|azalea_leaves[persistent=true]*4",
    pe="mud_brick_wall", guia="mud_brick*5|brick*2",
    degrau="mud_brick_stairs", degrau_da_cidade="mud_brick_stairs", arrimo="mud_bricks", ponte="spruce_planks", estaca="stripped_spruce_log",
    tambem_rua=("minecraft:bricks",),
    arvore=lambda p, x, y, z, s: flamboaia(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: figueira(p, x, y, z, s),
    alta=lambda p, x, y, z, s: areca(p, x, y, z, 6 + s % 3, s),
    parado=barco_no_largo, porteira=porteira, fonte=pedra_na_bacia, poste=lampiao_de_seda, barraca=banca_do_mercado, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas
def casa_tubo(c):
    """A casa-tubo do porto antigo: estreita na rua e comprida para dentro. Na frente a loja, em cima a família, no meio um pátio de sol e chuva e, no fundo, a cozinha."""
    p, y, k = Peca(13, 18, 21), C + 1, E.cores.index(c)
    Y = y + 5
    alicerce(p, E, 2, 3, 10, 20)
    p.encher((3, C, 4), (9, C, 10), E.piso).encher((2, C, 12), (10, C, 15), TIJOLO).encher((3, C, 17), (9, C, 19), E.ladrilho)
    # a loja: porta no meio e, dos lados, o balcão que se abre para a rua
    paredes(p, E, c, 2, 3, 10, 11, y, 4)
    p.encher((2, y + 3, 3), (10, y + 3, 3), COLUNA + "[axis=x]")
    for x in (2, 5, 7, 10):
        p.encher((x, y, 3), (x, y + 3, 3), COLUNA + "[axis=y]")
    for x0 in (3, 8):
        p.encher((x0, y, 3), (x0 + 1, y, 3), "dark_oak_planks").encher((x0, y + 1, 3), (x0 + 1, y + 2, 3), "air")
        p.por(x0, y + 1, 3, "dark_oak_trapdoor[facing=south,half=bottom,open=false]").por(x0 + 1, y + 1, 3, "dark_oak_trapdoor[facing=south,half=bottom,open=false]")
    porta(p, 6, y, 3, "north", c.porta), p.por(6, y + 2, 3, "dark_oak_planks")
    capacho(p, 6, y, 2, "north", 3)
    # dentro da loja
    obra = (("loom[facing=north]", "yellow_wool", "white_wool"), ("lectern[facing=north]", "bookshelf", "bookshelf"), ("crafting_table", "decorated_pot", "decorated_pot"), ("note_block", "bamboo_mosaic", "barrel[facing=up]"))[k]
    p.por(3, y, 5, obra[1]).por(3, y, 6, obra[2]).por(3, y + 1, 6, c.flores[0]).por(3, y, 8, obra[0]), prateleira(p, E, 3, y + 2, 5, "east", *(("string", "shears", "string"), ("book", "ink_sac", "book"), ("bowl", "flower_pot", "bowl"), ("bamboo", "string", "bamboo"))[k])
    mobiliar(p, E, c, (3, 9, 7, 10), y, [(6, 10)], 0, "leitura", None, prateleiras=1)
    subida(p, 9, y, 5, "south", 5, "dark_oak", "dark_oak_planks")
    viga(p, E, 3, 8, y + 3, 6, 5), viga(p, E, 3, 8, y + 3, 9, 5)
    porta(p, 6, y, 11, "south", c.porta), p.por(6, C, 12, TIJOLO).marcar("porta", 6, y, 12, "south")
    veneziana(p, c, 3, y + 1, 11, "south", 1, 2, False)
    # o andar de cima e a varanda
    p.encher((2, y + 4, 3), (10, y + 4, 11), "dark_oak_planks").encher((9, y + 4, 6), (9, y + 4, 10), "air")
    p.paredes((2, Y, 3), (10, Y + 2, 11), AMARELO).encher((3, Y, 4), (9, Y + 2, 10), "air")
    for x in (2, 10):
        p.encher((x, y, 1), (x, y + 3, 1), COLUNA + "[axis=y]")
        p.encher((x, y + 4, 1), (x, y + 4, 2), COLUNA + "[axis=z]").por(x, Y, 1, "dark_oak_fence").por(x, Y, 2, "dark_oak_fence")
    p.encher((3, y + 4, 1), (9, y + 4, 2), "dark_oak_slab[type=top]").encher((3, Y, 1), (9, Y, 1), "dark_oak_fence")
    veneziana(p, c, 3, Y, 3, "north", 1, 2), veneziana(p, c, 9, Y, 3, "north", 1, 2, False), veneziana(p, c, 5, Y, 3, "north", 3, 2)
    p.por(8, Y, 2, folha(c.folha, "north")).por(8, Y + 1, 2, folha(c.folha, "north"))
    veneziana(p, c, 5, Y, 11, "south", 2, 2)
    p.encher((8, Y, 6), (8, Y, 9), "dark_oak_fence").por(9, Y, 5, "dark_oak_fence").por(8, Y, 5, "dark_oak_fence")
    mobiliar(p, E, c, {(a, b) for a in range(3, 8) for b in range(4, 11)} | {(8, 10), (9, 10), (8, 4), (9, 4)}, Y, [(9, 10), (8, 10)], 3, ("costura", "leitura", "madeira", "musica")[k], None)
    viga(p, E, 3, 9, Y + 3, 7, 5)
    telhado_da_rua(p, 2, 3, 10, 11, Y + 3, AMARELO)
    fileira(p, y + 3, 1, 4, 6, 8, k=k)
    buganvilia(p, *[(x, Y + h, z) for x, h, z in ((1, 0, 1), (1, 1, 1), (1, -1, 1), (1, 0, 2), (1, 1, 2), (1, 2, 2), (1, -1, 2), (1, -2, 1), (2, 1, 1), (1, 1, 3), (1, 2, 3), (3, 1, 1), (1, 0, 3))], s=k)
    # o pátio: o jarro da chuva, a pedra em miniatura e o céu
    for x in (2, 10):
        for z in range(12, 16):
            p.encher((x, y, z), (x, y + 3, z), AMARELO).por(x, y + 4, z, CAPA.laje("bottom"))
    p.por(3, y, 12, "decorated_pot").por(3, y, 13, "water_cauldron[level=3]").por(9, y, 14, "moss_block").por(9, y + 1, 14, "azalea").por(9, y, 13, "stone_brick_slab[type=bottom]").por(9, y, 12, c.flores[1]), banco(p, 3, y, 14, "east", ESCURA)
    # a cozinha, de telhado que cai para o pátio
    p.paredes((2, y, 16), (10, y + 3, 20), AMARELO).encher((3, y, 17), (9, y + 5, 19), "air")
    p.encher((5, y, 16), (7, y + 2, 16), "air").encher((5, y + 3, 16), (7, y + 3, 16), COLUNA + "[axis=x]")
    for x in (4, 8):
        p.encher((x, y, 16), (x, y + 3, 16), COLUNA + "[axis=y]")
    t = Telhado(E)
    t.agua(range(2, 11), range(15, 21), y + 4, "btbtbt", "south")
    t.oitao(p, (2, 10), range(16, 21), y + 4, AMARELO), t.oitao(p, range(3, 10), (20,), y + 4, AMARELO)
    t.por(p, [(x, z) for x in range(2, 11) for z in range(16, 21) if x in (2, 10) or z == 20])
    for x in (2, 10):
        empena(p, t, x, 15, 20, AMARELO)
    for x in range(3, 10):
        p.por(x, y + 7, 20, CAPA.laje("bottom"))
    mobiliar(p, E, c, (3, 17, 9, 19), y, [(5, 17), (6, 17), (7, 17)], 0, "pao", comer_no_chao, prateleiras=2, tapete_=False)
    viga(p, E, 3, 9, y + 4, 18, 6)
    # a rua
    calcar(p, 1, 0, 11, 2)
    banco(p, 4, y, 2, "north", ESCURA), banco(p, 8, y, 2, "north", ESCURA), p.por(1, y, 0, "decorated_pot").por(11, y, 2, c.flores[1])
    areca(p, 12, y, 1, 9, k), bananeira(p, 12, y, 18, 4, k) if k % 2 else areca(p, 0, y, 13, 8, k + 1)
    mata(p, 3)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 9, y, 1).marcar("quintal", 5, y, 14)
    return p.fechar()


def casa_de_tres_vaos(c):
    """A casa de três vãos do norte: baixa e comprida, telhado grande, colunas escuras e o vão do meio para receber. Areca na frente, bananeira atrás e o arroz secando no pátio."""
    p, k = Peca(15, 15, 17), E.cores.index(c)
    y = C + 2
    alicerce(p, E, 1, 6, 13, 14, C + 1)
    p.encher((2, C + 1, 9), (12, C + 1, 13), E.piso).encher((1, C + 1, 6), (13, C + 1, 7), E.ladrilho)
    # as paredes: tijolo dos lados e atrás, madeira na frente
    p.encher((2, y, 9), (12, y + 5, 13), "air").paredes((1, y, 8), (13, y + 2, 14), AMARELO).paredes((1, y, 8), (13, y, 14), c.faixa)
    p.encher((1, y, 6), (1, y + 2, 7), TIJOLO_VELHO).encher((13, y, 6), (13, y + 2, 7), TIJOLO_VELHO)
    p.encher((2, y, 8), (12, y + 2, 8), "dark_oak_planks").encher((1, y + 2, 8), (13, y + 2, 8), COLUNA + "[axis=x]")
    for x in (1, 4, 10, 13):
        p.encher((x, y, 6), (x, y + 2, 6), COLUNA + "[axis=y]").encher((x, y, 8), (x, y + 2, 8), COLUNA + "[axis=y]")
    p.encher((1, y + 3, 6), (13, y + 3, 6), COLUNA + "[axis=x]")
    # a frente do vão do meio: porta e folhas de treliça
    for x in (5, 6, 8, 9):
        p.por(x, y + 1, 8, "dark_oak_fence")
    porta(p, 7, y, 8, "north", c.porta), capacho(p, 7, y, 7, "north", 4)
    for x in (2, 11):
        janela(p, E, c, x, y + 1, 8, "north", 2, 1, False, False)
    for x, lado in ((1, "west"), (13, "east")):
        p.por(x, y + 1, 11, E.vidro)
    # dentro
    mobiliar(p, E, c, (2, 9, 12, 13), y, [(7, 9)], 4, ("costura", "madeira", "leitura", "pao")[k], comer_no_chao, prateleiras=2)
    viga(p, E, 2, 12, y + 3, 11, 4, 10)
    porta(p, 7, y, 14, "south", c.porta)
    p.encher((6, 0, 15), (8, C, 15), E.base).por(7, C + 1, 15, "mud_brick_stairs[facing=north]").marcar("porta", 7, C + 1, 15, "south")
    # o telhado grande
    t = Telhado(E)
    topo = t.duas_aguas(0, 14, 5, 15, y + 3, "bteee", "bteee")
    t.oitao(p, (1, 13), range(6, 15), y + 3, TIJOLO_VELHO)
    t.por(p, [(x, z) for x in range(1, 14) for z in (6, 14)] + [(x, z) for x in (1, 13) for z in range(6, 15)])
    for x, lado in ((0, "west"), (14, "east")):
        p.por(x, topo, 10, "smooth_sandstone_stairs[facing=%s]" % lado)
    # o degrau de fora a fora e o pátio
    p.encher((4, 0, 5), (10, C, 5), E.base), [p.por(x, C + 1, 5, "mud_brick_stairs[facing=south]") for x in range(4, 11)]
    y = C + 1
    calcar(p, 3, 0, 11, 4), calcar(p, 0, 3, 2, 4)
    arroz_no_sol(p, 8, 2, 10, 3, y, k), p.por(11, y, 1, "composter[level=6]")
    areca(p, 2, y, 1, 7, k), areca(p, 12, y, 0, 8, k + 1)
    p.por(0, y, 6, "decorated_pot").por(0, y, 5, "water_cauldron[level=3]").por(0, y, 4, "water_cauldron[level=3]")
    palha_no_mastro(p, 13, y, 3, 3)
    banco(p, 4, y, 1, "north", ESCURA), banco(p, 5, y, 1, "north", ESCURA), p.por(3, y, 4, c.flores[0]), lampiao(p, E, 9, y, 0)
    bananeira(p, 2, y, 16, 4, k), bananeira(p, 12, y, 16, 3, k + 1), p.por(4, y, 16, "decorated_pot").por(10, y, 16, "barrel[facing=up]"), lenha(p, 5, 16, 6, 16, y, 1, "jungle_log", "x")
    mata(p, 5)
    p.marcar("ponto", 6, y, 1).marcar("ponto", 6, y, 3).marcar("ponto", 5, C + 2, 7).marcar("quintal", 9, y, 15)
    return p.fechar()


def casa_de_estacas(c):
    """A casa dos Tày, no pé da serra: assoalho alto em cima de esteios, telhado de folha de quatro águas, varanda e, embaixo, o tear, a lenha e os galetos."""
    p, k = Peca(13, 18, 17), E.cores.index(c)
    F, y = C + 3, C + 4
    p.encher((1, F, 5), (11, F, 14), "bamboo_planks")
    for x in (1, 4, 8, 11):
        for z in (5, 7, 11, 14):
            p.encher((x, 0, z), (x, C, z), E.base).por(x, C + 1, z, "cobblestone").encher((x, C + 2, z), (x, F, z), "stripped_dark_oak_log[axis=y]")
    for x in range(1, 12):
        for z in range(5, 15):
            if p.ver(x, C, z) is None:
                p.por(x, C, z, "packed_mud")
    # as paredes de bambu trançado entre esteios
    p.encher((2, y, 8), (10, y + 3, 13), "air").paredes((1, y, 7), (11, y + 2, 14), "bamboo_mosaic").paredes((1, y, 7), (11, y, 14), c.faixa)
    for x in (1, 4, 8, 11):
        for z in (7, 14):
            p.encher((x, y, z), (x, y + 2, z), "stripped_dark_oak_log[axis=y]")
    for x in (1, 11):
        p.encher((x, y, 11), (x, y + 2, 11), "stripped_dark_oak_log[axis=y]")
    for z in (7, 14):
        p.encher((1, y + 3, z), (11, y + 3, z), "stripped_dark_oak_log[axis=x]")
    for x in (1, 11):
        p.encher((x, y + 3, 8), (x, y + 3, 13), "stripped_dark_oak_log[axis=z]")
    porta(p, 6, y, 7, "north", c.porta), capacho(p, 6, y, 6, "north", 3)
    veneziana(p, c, 2, y + 1, 7, "north", 1, 1), veneziana(p, c, 10, y + 1, 7, "north", 1, 1)
    for x, lado in ((1, "west"), (11, "east")):
        veneziana(p, c, x, y + 1, 9, lado, 1, 1), veneziana(p, c, x, y + 1, 12, lado, 1, 1)
    veneziana(p, c, 6, y + 1, 14, "south", 1, 1)
    # a varanda e a escada
    for x in range(1, 12):
        if x not in (5, 6, 7):
            p.por(x, y, 5, "dark_oak_fence")
    for x in (1, 4, 8, 11):
        p.encher((x, y, 5), (x, y + 2, 5), "dark_oak_fence").por(x, y + 3, 5, "stripped_dark_oak_log[axis=x]")
    p.encher((1, y + 3, 5), (11, y + 3, 5), "stripped_dark_oak_log[axis=x]").por(1, y, 6, "dark_oak_fence").por(11, y, 6, "dark_oak_fence")
    for i in range(3):
        p.encher((5, C + 1 + i, 2 + i), (7, C + 1 + i, 2 + i), "dark_oak_stairs[facing=south]")
        if i:
            p.encher((5, C + i, 2 + i), (7, C + i, 2 + i), "dark_oak_stairs[facing=north,half=top]")
    lanterna(p, 3, y + 2, 5, k), lanterna(p, 9, y + 2, 5, k + 1)
    banco(p, 10, y, 6, "north", ESCURA), p.por(2, y, 6, c.flores[0])
    # dentro
    mobiliar(p, E, c, (2, 8, 10, 13), y, [(6, 8)], 3, ("costura", "madeira", "musica", "ervas")[k], comer_no_chao, prateleiras=2)
    viga(p, E, 2, 10, y + 3, 10, 4, 8)
    # o telhado de folha, com a boca de fumaça nas duas pontas
    t = Telhado(E, FOLHA, Telha("spruce"))
    topo = t.quatro_aguas(0, 12, 4, 15, y + 4, "beee")
    t.por(p)
    # embaixo do assoalho
    y = C + 1
    p.por(2, y, 9, "loom[facing=north]").por(2, y, 10, c.pano + "_wool").por(3, y, 13, "barrel[facing=up]").por(2, y, 13, "barrel[facing=up]").por(2, y + 1, 13, c.flores[1]), lenha(p, 9, 13, 10, 13, y, 2, "jungle_log", "x")
    p.por(10, y, 9, "crafting_table").por(10, y, 12, "jungle_log[axis=z]").por(6, y, 13, "hay_block[axis=x]"), banco(p, 5, y, 11, "north", ESCURA)
    servico(p, "lenha", 9, y, 13), servico(p, "obra", 10, y, 9)
    luz(p, 6, F - 1, 10), p.por(6, F, 10, "dark_oak_planks")
    # o quintal: a bica de bambu que traz a água do morro
    calcar(p, 5, 0, 7, 1), p.encher((12, y, 6), (12, y + 1, 6), "bamboo_fence").encher((12, y, 10), (12, y + 2, 10), "bamboo_fence")
    p.encher((12, y + 2, 5), (12, y + 2, 8), BAMBU_SECO + "[axis=z]").encher((12, y + 3, 9), (12, y + 3, 12), BAMBU_SECO + "[axis=z]").por(12, y, 4, "water_cauldron[level=3]").por(12, y, 3, "decorated_pot")
    bananeira(p, 1, y, 2, 3, k), bambuzal_de(p, [(0, 16), (1, 16), (2, 16), (11, 16), (12, 16)], k + 1, 8, 13), lampiao(p, E, 9, y, 1), p.por(3, y, 1, "composter[level=5]")
    mata(p, 7)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 4, C + 4, 6).marcar("ponto", 6, y, 9)
    return p.fechar()


def sampana(p, x, y, z, comprido=4, eixo="z", coberta=(1,), madeira="spruce"):
    """A sampana: fina, de pontas erguidas, com uma coberta de esteira arqueada. (x, z) é a proa. coberta: os passos em que ela fica."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    lados = (("north", 0, -1), ("south", 0, 1)) if eixo == "x" else (("west", -1, 0), ("east", 1, 0))
    n, frente, tras = comprido - 1, *(("east", "west") if eixo == "x" else ("south", "north"))
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        if i in (0, n):
            p.por(a, y, b, "%s_stairs[facing=%s,half=top]" % (madeira, frente if i == 0 else tras)).por(a, y + 1, b, "%s_slab[type=bottom]" % madeira)
            continue
        p.por(a, y, b, "%s_slab[type=bottom]" % madeira)
        for lado, u, v in lados:
            p.por(a + u, y, b + v, "%s_trapdoor[facing=%s,half=bottom,open=true]" % (madeira, lado))
        if i in coberta:
            p.por(a, y + 1, b, "bamboo_mosaic_slab[type=top]")


def casa_do_delta(c):
    """A casa do delta: parede e telhado de folha, rede na varanda, a sampana amarrada na porta e uma ponte de tábua por cima do canal. Quem vive ali diz que a rua é a água."""
    p, k = Peca(13, 15, 17), E.cores.index(c)
    # o canal na frente, com a ponte no meio e a sampana de um lado
    lago = {(x, z) for x in range(1, 12) for z in range(2, 6)} - {(1, 2), (11, 5), (11, 2), (1, 5)}
    agua(p, lago)
    for z in range(1, 7):
        p.encher((5, C, z), (7, C, z), "spruce_planks")
    for z in (2, 5):
        for x in (4, 8):
            p.por(x, C, z, "stripped_spruce_log[axis=y]").por(x, C + 1, z, "bamboo_fence")
    margem(p, lago - {(x, z) for x in (4, 5, 6, 7, 8) for z in range(2, 6)}, k + 2, .7)
    p.encher((5, C, 0), (7, C, 0), TIJOLO)
    sampana(p, 10, C + 1, 2, 4, "z", (1, 2))
    for x, z, lado in ((2, 3, "north"), (3, 5, "east"), (1, 4, "west")):
        vitoria(p, x, z, lado)
    servico(p, "pesca", 3, C, 3), servico(p, "pesca", 4, C, 3)
    # a casa, um passo acima do chão
    y = C + 2
    p.encher((2, 0, 7), (10, C, 13), E.base).encher((2, C + 1, 7), (10, C + 1, 13), "spruce_planks").encher((3, C + 1, 9), (9, C + 1, 12), "bamboo_planks")
    p.encher((3, y, 9), (9, y + 3, 12), "air").paredes((2, y, 8), (10, y + 2, 13), "bamboo_planks").paredes((2, y, 8), (10, y, 13), "bamboo_mosaic")
    for x in (2, 6, 10):
        p.encher((x, y, 13), (x, y + 2, 13), BAMBU + "[axis=y]")
    for x in (2, 5, 7, 10):
        p.encher((x, y, 8), (x, y + 2, 8), BAMBU + "[axis=y]")
    p.encher((2, y + 3, 8), (10, y + 3, 8), BAMBU + "[axis=x]").por(6, y + 2, 8, BAMBU + "[axis=x]")
    porta(p, 6, y, 8, "north", c.porta), capacho(p, 6, y, 7, "north", 2)
    janela(p, E, c, 3, y + 1, 8, "north", 2, 1, False, False), janela(p, E, c, 8, y + 1, 8, "north", 2, 1, False, False)
    for x, lado in ((2, "west"), (10, "east")):
        veneziana(p, c, x, y + 1, 11, lado, 1, 1)
    mobiliar(p, E, c, (3, 9, 9, 12), y, [(6, 9)], 2, ("costura", "ervas", "madeira", "musica")[k], comer_no_chao, prateleiras=1)
    viga(p, E, 3, 9, y + 3, 11, 6)
    # o telhado de folha, que desce até a varanda, e a rede
    t = Telhado(E, FOLHA, Telha("spruce"))
    t.duas_aguas(1, 11, 6, 14, y + 3, "beee", "beee")
    t.oitao(p, (2, 10), range(8, 14), y + 3, "bamboo_mosaic")
    t.por(p, [(x, z) for x in (2, 10) for z in range(8, 14)] + [(x, z) for x in range(3, 10) for z in (8, 13)])
    for x in (2, 7, 10):
        p.encher((x, y, 7), (x, y + 2, 7), "bamboo_fence")
    p.encher((2, y + 3, 7), (10, y + 3, 7), BAMBU_SECO + "[axis=x]")
    rede_de_dormir(p, 7, 10, y, 7, ("cherry", "mangrove", "warped", "bamboo")[k]), p.por(3, y, 7, c.flores[0]), lanterna(p, 4, y + 2, 7, k)
    p.por(5, C + 1, 6, "spruce_stairs[facing=south]").por(6, C + 1, 6, "spruce_stairs[facing=south]").por(7, C + 1, 6, "spruce_stairs[facing=south]").encher((8, C + 1, 6), (9, C + 1, 6), "spruce_planks")   # o passo por onde se chega à rede
    # atrás: coqueiro, bananeira, jarro e o peixe secando
    y = C + 1
    coqueiro(p, 1, y, 15, 9, k), bananeira(p, 11, y, 15, 4, k), jarros(p, y, (4, 14), (5, 14))
    lampiao(p, E, 3, y, 0), p.por(9, y, 0, "barrel[facing=up]").por(9, y + 1, 0, c.flores[1]).por(1, y, 9, "composter[level=5]").por(11, y, 8, "barrel[facing=up]")
    mata(p, 9, .55)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 6, y, 3).marcar("ponto", 4, C + 2, 7)
    return p.fechar()


# ------------------------------------------------------------------ construções grandes
def cordao(p, x0, x1, y, z, k=0, passo=2, vara=BAMBU_SECO):
    """Uma vara de bambu com lanternas de alturas diferentes penduradas."""
    for x in range(x0, x1 + 1):
        p.por(x, y, z, vara + "[axis=x]")
    for i, x in enumerate(range(x0 + 1, x1, passo)):
        fio = (0, 1, 2, 1)[(i + k) % 4]
        lanterna(p, x, y - 1 - fio, z, i + k, fio)


def casa_das_lanternas(c):
    """A casa onde se fazem as lanternas de seda: bambu rachado, seda esticada e um pátio inteiro de cores para ver se o ponto ficou bom."""
    p, y, k = Peca(17, 20, 18), C + 1, E.cores.index(c)
    Y = y + 5
    alicerce(p, E, 1, 3, 15, 16)
    p.encher((2, C, 4), (14, C, 9), E.piso).encher((2, C, 11), (14, C, 15), TIJOLO)
    # a frente: três vãos largos, de coluna a coluna
    paredes(p, E, c, 1, 3, 15, 10, y, 4)
    p.encher((1, y + 3, 3), (15, y + 3, 3), COLUNA + "[axis=x]")
    for x in (1, 5, 11, 15):
        p.encher((x, y, 3), (x, y + 3, 3), COLUNA + "[axis=y]")
    p.encher((6, y, 3), (10, y + 2, 3), "dark_oak_planks").por(6, y + 1, 3, E.vidro).por(10, y + 1, 3, E.vidro)
    porta(p, 8, y, 3, "north", c.porta), capacho(p, 8, y, 2, "north", 3)
    for x0 in (2, 12):
        p.encher((x0, y, 3), (x0 + 2, y, 3), "dark_oak_planks").encher((x0, y + 1, 3), (x0 + 2, y + 2, 3), E.vidro)
    # a escada, encostada na parede do fundo
    subida(p, 10, y, 9, "west", 5, "dark_oak", "dark_oak_planks")
    # a oficina: o bambu, a seda e as armações
    p.encher((2, y, 9), (2, y + 1, 9), BAMBU + "[axis=y]").encher((3, y, 9), (3, y + 1, 9), BAMBU_SECO + "[axis=y]").por(2, y, 5, "loom[facing=north]").por(2, y, 7, "fletching_table")
    p.por(4, y, 9, "red_wool").por(4, y + 1, 9, "yellow_wool").por(14, y, 9, "lime_wool").por(14, y + 1, 9, "magenta_wool").por(14, y, 8, "light_blue_wool").por(14, y + 1, 8, "orange_wool")
    p.por(4, y, 6, "crafting_table"), assento(p, 5, y, 6, "west", ESCURA), p.por(12, y, 6, "barrel[facing=up]").por(12, y + 1, 6, "bamboo_fence"), assento(p, 11, y, 6, "east", ESCURA), p.por(14, y, 5, "barrel[facing=up]").por(14, y + 1, 5, c.flores[0])
    prateleira(p, E, 2, y + 2, 6, "east", "string", "shears", "string"), prateleira(p, E, 14, y + 2, 6, "west", "bamboo", "string", "bamboo")
    viga(p, E, 2, 14, y + 3, 6, 5, 11)
    porta(p, 12, y, 10, "south", c.porta), p.marcar("porta", 12, y, 11, "south")
    veneziana(p, c, 3, y + 1, 10, "south", 2, 2, False), veneziana(p, c, 7, y + 1, 10, "south", 2, 2, False)
    # o andar de cima e a varanda corrida
    for x in range(1, 16):
        for z in range(3, 11):
            if not (z == 9 and 6 <= x <= 9):
                p.por(x, y + 4, z, "dark_oak_planks")
    p.paredes((1, Y, 3), (15, Y + 2, 10), AMARELO).encher((2, Y, 4), (14, Y + 2, 9), "air")
    for x in (1, 5, 11, 15):
        p.encher((x, y, 1), (x, y + 3, 1), COLUNA + "[axis=y]").encher((x, y + 4, 1), (x, y + 4, 2), COLUNA + "[axis=z]")
    for x in range(1, 16):
        for z in (1, 2):
            if p.ver(x, y + 4, z) is None:
                p.por(x, y + 4, z, "dark_oak_slab[type=top]")
        p.por(x, Y, 1, "dark_oak_fence")
    p.por(1, Y, 2, "dark_oak_fence").por(15, Y, 2, "dark_oak_fence")
    for x in (3, 7, 12):
        veneziana(p, c, x, Y, 3, "north", 2, 2), veneziana(p, c, x, Y, 10, "south", 2, 2)
    for x, lado in ((1, "west"), (15, "east")):
        veneziana(p, c, x, Y, 6, lado, 1, 2)
    p.encher((6, Y, 8), (9, Y, 8), "dark_oak_fence").por(10, Y, 9, "dark_oak_fence").por(10, Y, 8, "dark_oak_fence")
    mobiliar(p, E, c, {(a, b) for a in range(2, 15) for b in range(4, 10)} - {(a, 9) for a in range(6, 11)} - {(a, 8) for a in range(6, 11)}, Y, [(5, 9)], 3, "pao", comer_no_chao, prateleiras=2)
    viga(p, E, 2, 14, Y + 3, 6, 4, 12)
    telhado_da_rua(p, 1, 2, 15, 10, Y + 3, AMARELO)
    p.encher((2, Y + 3, 3), (14, Y + 3, 3), COLUNA + "[axis=x]")
    fileira(p, y + 3, 1, 3, 7, 9, 13, k=k)
    # o pátio da prova: varas de fora a fora e uma cor em cada altura
    for x in (1, 15):
        for z in range(11, 17):
            p.encher((x, y, z), (x, y + 2, z), AMARELO).por(x, y, z, c.faixa).por(x, y + 3, z, CAPA.laje("bottom"))
    for x in range(2, 15):
        p.encher((x, y, 16), (x, y + 2, 16), AMARELO).por(x, y, 16, c.faixa).por(x, y + 3, 16, CAPA.laje("bottom"))
    for z in (12, 14):
        for x in (2, 14):
            p.encher((x, y, z), (x, y + 4, z), "bamboo_fence")
        cordao(p, 2, 14, y + 5, z, k + z, 2)
    p.por(3, y, 15, "barrel[facing=up]").por(4, y, 15, "loom[facing=north]").por(5, y, 15, "white_wool").por(10, y, 15, "water_cauldron[level=3]").por(11, y, 15, "water_cauldron[level=3]").por(13, y, 15, "decorated_pot").por(3, y + 1, 15, c.flores[1])
    banco(p, 7, y, 15, "north", ESCURA), banco(p, 8, y, 15, "north", ESCURA)
    # a rua
    calcar(p, 0, 0, 16, 2)
    banco(p, 3, y, 2, "north", ESCURA), banco(p, 13, y, 2, "north", ESCURA), p.por(6, y, 2, c.flores[1]).por(10, y, 2, c.flores[2]).por(0, y, 1, "decorated_pot")
    areca(p, 16, y, 0, 9, k)
    buganvilia(p, *[(x, Y + h, z) for x, h, z in ((0, 0, 1), (0, 1, 1), (0, -1, 1), (0, 0, 2), (0, 1, 2), (0, 1, 3), (0, -2, 1), (1, 1, 1), (2, 1, 1), (0, -1, 2), (0, 2, 3))], s=k + 3)
    mata(p, 13)
    p.marcar("ponto", 8, y, 0).marcar("quintal", 9, y, 13).marcar("ponto", 6, y, 1)
    return p.fechar()


def casa_estreita(p, k, x0, x1, z0, z1, y, andares, parede, i, gente, quem, s=0):
    """Uma casa-tubo de cidade: a porta e a vitrine embaixo, um cômodo por andar e a escada encostada no lado. Devolve a altura da cumeeira."""
    m, alto = (x0 + x1) // 2, 4
    alicerce(p, E, x0, z0, x1, z1), p.encher((x0 + 1, C, z0 + 1), (x1 - 1, C, z1 - 1), E.ladrilho)
    for n in range(andares):
        yy = y + alto * n
        p.encher((x0 + 1, yy, z0 + 1), (x1 - 1, yy + 2, z1 - 1), "air").paredes((x0, yy, z0), (x1, yy + 2, z1), parede)
        p.encher((x0, yy + 3, z0), (x1, yy + 3, z1), "dark_oak_planks").encher((x0, yy + 3, z0), (x1, yy + 3, z0), "smooth_sandstone")
        if not n:
            p.paredes((x0, yy, z0), (x1, yy, z1), k.faixa), porta(p, m, y, z0, "north", k.porta), capacho(p, m, y, z0 - 1, "north", gente, i)
            for x in (x0 + 1, x1 - 1):
                p.encher((x, y + 1, z0), (x, y + 2, z0), E.vidro)
        else:
            veneziana(p, k, m - 1, yy, z0, "north", 3, 2, n % 2 == 1 or andares < 3)
        veneziana(p, k, m, yy + (0 if n else 1), z1, "south", 1, 2, bool(n)) if n or i != 1 else (porta(p, m, y, z1, "south", k.porta), p.marcar("porta", m, y, z1 + 1, "south"))
    # as escadas, uma de cada lado
    for n in range(andares - 1):
        x = x1 - 1 if n % 2 == 0 else x0 + 1
        subida(p, x, y + alto * n, z0 + 2, "south", 4, "dark_oak", "dark_oak_planks")
        dentro = -1 if x == x1 - 1 else 1
        for z in range(z0 + 2, z0 + 5):
            p.por(x + dentro, y + alto * (n + 1), z, "dark_oak_fence")
        p.por(x, y + alto * (n + 1), z0 + 1, "potted_fern")
    for n in range(andares):
        yy, sobe, desce = y + alto * n, x1 - 1 if n % 2 == 0 else x0 + 1, x0 + 1 if n % 2 == 0 else x1 - 1
        cheio = {(sobe, z) for z in range(z0 + 1, z0 + 7)} if n < andares - 1 else set()
        if n:
            cheio |= {(desce, z) for z in range(z0 + 1, z0 + 6)}
        lugar = {(a, b) for a in range(x0 + 1, x1) for b in range(z0 + 1, z1)} - cheio
        entra = [(m, z0 + 1)] + ([(m, z1 - 1)] if i == 1 else []) if not n else [(desce, z0 + 6)]
        mobiliar(p, E, k, lugar, yy, entra, 0 if not n else (gente if andares == 2 else (1, gente - 1)[n - 1]), quem if not n else "pao" if n == 1 else "leitura", comer if n == 1 else None, tapete_=n > 0, prateleiras=1, semente=i + n)
        luz(p, m, yy + 3, z0 + 5)
    topo, _ = telhado_da_rua(p, x0, z0, x1, z1, y + alto * andares - 1, parede)
    return topo


def casas_coloridas(c):
    """Três casas-tubo de parede e meia, cada família com a sua cor. A do meio tem um andar a mais e a melhor vista das lanternas."""
    p, y, k = Peca(19, 23, 17), C + 1, E.cores.index(c)
    cores = [E.cores[(k + n) % 4] for n in range(3)]
    casa_estreita(p, cores[0], 0, 6, 4, 12, y, 2, "waxed_oxidized_copper", 0, 2, "costura")
    casa_estreita(p, cores[2], 12, 18, 4, 12, y, 2, "pink_terracotta", 2, 2, "madeira")
    casa_estreita(p, cores[1], 6, 12, 4, 12, y, 3, AMARELO, 1, 3, "leitura")
    # a varanda da casa do meio, os toldos das outras e as lanternas
    for yy in (y + 3, y + 7):
        for x in range(7, 12):
            p.por(x, yy, 3, "dark_oak_slab[type=top]").por(x, yy + 1, 3, "dark_oak_fence")
    for x0, cor in ((1, cores[0].pano), (13, cores[2].pano)):
        for x in range(x0, x0 + 5):
            p.por(x, y + 3, 3, "%s_wool" % (cor if x % 2 else "white"))
    fileira(p, y + 2, 3, 7, 11, k=k), fileira(p, y + 6, 3, 8, 10, k=k + 2)
    fileira(p, y + 2, 3, 1, 5, k=k + 1), fileira(p, y + 2, 3, 13, 17, k=k + 3)
    buganvilia(p, *[(x, y + h, 3) for x, h in ((12, 5), (12, 6), (12, 4), (12, 8), (12, 7), (13, 4), (12, 9), (11, 9), (6, 9), (6, 8))], s=k)
    # a calçada de comida: banquinhos baixos em volta do caldeirão
    calcar(p, 0, 0, 18, 3)
    p.por(4, y, 1, "barrel[facing=up]").por(4, y + 1, 1, "flower_pot"), banco(p, 3, y, 1, "east", "mangrove"), banco(p, 5, y, 1, "west", "warped"), p.por(1, y, 2, "smoker[facing=north,lit=true]").por(0, y, 2, "water_cauldron[level=3]")
    p.por(14, y, 1, "barrel[facing=up]").por(14, y + 1, 1, "flower_pot"), banco(p, 13, y, 1, "east", "warped"), banco(p, 15, y, 1, "west", "mangrove"), p.por(17, y, 2, "decorated_pot").por(18, y, 2, cores[2].flores[0])
    # o quintal de todos
    calcar(p, 0, 13, 18, 15)
    varal(p, E, 1, y, 14, 5, (c.pano, "white", c.pano)), p.por(7, y, 14, "decorated_pot").por(11, y, 14, "water_cauldron[level=3]"), banco(p, 13, y, 13, "south", ESCURA), banco(p, 14, y, 13, "south", ESCURA)
    bananeira(p, 17, y, 15, 5, k), areca(p, 0, y, 16, 10, k)
    mata(p, 15)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 6, y, 1).marcar("ponto", 11, y, 1).marcar("quintal", 9, y, 14).marcar("ponto", 16, y, 2)
    return p.fechar()


# ------------------------------------------------------------------ o marco
def vara_reta(p, cx, cy, z, angulo, r0, r1, bloco):
    """Uma vara do meio para a beira da roda, com um bloco em cada passo do eixo mais comprido."""
    a, b = math.cos(angulo), math.sin(angulo)
    n = max(abs(a), abs(b))
    for i in range(round(r0 * n), round(r1 * n) + 1):
        x, y = cx + round(a / n * i), cy + round(b / n * i)
        if p.ver(x, y, z) is None:
            p.por(x, y, z, bloco)


def roda_dagua(c):
    """A roda de bambu dos arrozais da serra: o córrego empurra as pás, os copos sobem cheios e viram lá em cima, na calha que leva a água até a roça. Ninguém precisa carregar balde."""
    p, y, k = Peca(21, 28, 19), C + 1, E.cores.index(c)
    cx, cy, r = 10, C + 9, 8.2
    # o córrego
    rio = {(x, z) for x in range(1, 20) for z in range(7, 12)} - {(1, 7), (2, 7), (1, 8), (19, 11), (18, 11), (19, 10), (19, 7), (1, 11)}
    canal(p, rio, C, mistura("mossy_cobblestone*3|stone*3|andesite*2|cobblestone", 5))
    for x, z in ((1, 7), (2, 7), (1, 8), (19, 11), (18, 11), (19, 10), (1, 11), (19, 7)):
        p.por(x, C, z, "mossy_cobblestone")
    for x, z in ((1, 7), (19, 11), (0, 9), (20, 9)):
        p.por(x, y, z, sortear("stone|andesite|mossy_cobblestone", acaso(x, 0, z, 2)))
    # os cavaletes e o eixo
    for z in (6, 12):
        for h in range(cy - C):
            d = round(4 * (1 - h / (cy - C)))
            for x in {cx - d, cx + d}:
                p.por(x, y + h, z, "stripped_spruce_log[axis=y]")
        p.encher((cx - 2, y + 4, z), (cx + 2, y + 4, z), "stripped_spruce_log[axis=x]").encher((cx - 4, 0, z), (cx - 4, C, z), "cobblestone").encher((cx + 4, 0, z), (cx + 4, C, z), "cobblestone")
    p.encher((cx, cy, 5), (cx, cy, 13), COLUNA + "[axis=z]")
    # os dois aros, os copos entre eles e as varas, que vão todas na mesma folha
    beira = sorted(aro(r), key=lambda q: math.atan2(q[1], q[0]))
    for z in (8, 10):
        for a, b in disco(1.6):
            p.por(cx + a, cy + b, z, "stripped_dark_oak_wood")
        for a, b in beira:
            p.por(cx + a, cy + b, z, BAMBU_SECO + "[axis=%s]" % ("y" if abs(a) > abs(b) else "x"))
        p.por(cx, cy, z, COLUNA + "[axis=z]")
    for n, (a, b) in enumerate(beira):
        if n % 3 == 0:
            p.por(cx + a, cy + b, 9, BAMBU + "[axis=z]")
        elif n % 3 == 1:
            p.por(cx + a, cy + b, 9, "bamboo_mosaic")
    for a, b in disco(1.6):
        p.por(cx + a, cy + b, 9, "stripped_dark_oak_wood")
    for n in range(10):
        vara_reta(p, cx, cy, 9, math.radians(18 + 36 * n), 2, r - .7, "bamboo_planks")
    # a calha que recebe a água lá em cima e desce em volta, de bica em bica, até o arroz
    caminho = [(x, 11, "x") for x in range(11, 18)] + [(18, z, "z") for z in range(11, 17)] + [(x, 17, "x") for x in range(18, 9, -1)]
    alto, lance = cy + 6, 4
    for n in range(0, len(caminho) - 1, lance):
        h = alto - 2 * (n // lance)
        for i in range(n, min(n + lance + 1, len(caminho))):
            x, z, eixo = caminho[i]
            p.por(x, h, z, BAMBU_SECO + "[axis=%s]" % eixo)
        x, z, _ = caminho[min(n + 2, len(caminho) - 1)]
        if p.ver(x, C, z) is None or p.ver(x, C, z)[0] != "minecraft:water":
            p.por(x, C, z, "cobblestone")
        for q in range(C + 1, h):
            if p.ver(x, q, z) is None:
                p.por(x, q, z, "bamboo_fence")
    # os degraus de arroz atrás da roda
    for n, (z0, z1) in enumerate(((13, 14), (15, 16), (17, 18))):
        for x in range(1, 10):
            for z in range(z0, z1 + 1):
                p.encher((x, C, z), (x, C + n, z), "dirt")
                if z == z0 or x in (1, 9) or z == 18:
                    p.por(x, C + n, z, "grass_block")
                    if acaso(x, n, z, 7) < .4:
                        p.por(x, C + n + 1, z, "short_grass")
                else:
                    p.por(x, C + n, z, "farmland[moisture=7]").por(x, C + n + 1, z, "wheat[age=%d]" % (3, 5, 7)[n])
    # a frente: bancos para ver a roda girar, o pilão e o cesto
    calcar(p, 5, 0, 15, 4)
    for x in (7, 8, 12, 13):
        banco(p, x, y, 2, "south", ESCURA)
    p.por(3, y, 3, "barrel[facing=up]").por(3, y + 1, 3, c.flores[0]).por(17, y, 3, "composter[level=6]").por(18, y, 3, "hay_block[axis=x]").por(4, y, 4, "decorated_pot"), lampiao(p, E, 5, y, 1), lampiao(p, E, 15, y, 1)
    for x, z in ((3, 7), (4, 7), (16, 7), (17, 7)):
        servico(p, "pesca", x, C, z)
    areca(p, 1, y, 2, 7, 1)
    areca(p, 19, y, 1, 8, 2), bambuzal_de(p, [(20, 13), (20, 14), (19, 14), (20, 16), (19, 18), (20, 18)], 4, 7, 12)
    ladrilho(p, 10, C, 1, 2)
    mata(p, 23, .5)
    p.marcar("ponto", 10, y, 0).marcar("ponto", 10, y, 3).marcar("ponto", 6, y, 3).marcar("ponto", 14, y, 3)
    return p.fechar()


# ------------------------------------------------------------------ terreiro, verdes, cura e pracinha
def terreiro_do_cesto(c):
    """O terreiro: um cesto emborcado do tamanho de uma casa, trançado em bambu, com o poleiro dentro. É o cesto em que toda casa de lá guarda a criação, só que ninguém fica preso: a porta não fecha."""
    p, y, k = Peca(15, 15, 15), C + 1, E.cores.index(c)
    cx, cz = 7, 9
    for x in range(15):
        for z in range(15):
            d, f = math.hypot(x - cx, z - cz), math.hypot(x - 7, z - 3)
            if d < 5.4:
                p.por(x, C, z, E.roda if d < 4.3 else E.aro)
            elif abs(x - 7) <= 1 and z < 6 or f < 3.4:
                p.por(x, C, z, TIJOLO)
    # o cesto: varas trançadas, um aro grosso no chão, outro no meio e a boca aberta em cima
    raios = (4.4, 4.4, 4.4, 4.1, 3.6, 2.8, 1.7)
    for h, r in enumerate(raios):
        prox = set(disco(raios[h + 1] - .6)) if h + 1 < len(raios) else set()
        for a, b in set(aro(r)) | {q for q in disco(r) if h > 2 and q not in prox and h + 1 < len(raios)}:
            p.por(cx + a, y + h, cz + b, BAMBU_SECO + "[axis=%s]" % ("z" if abs(a) > abs(b) else "x") if h in (0, 3) and (a, b) in aro(r) else "bamboo_mosaic" if h == 6 else "bamboo_fence")
    for h in range(3):                                                          # a porta, no lado da rua
        p.encher((cx - 1, y + h, cz - 5), (cx + 1, y + h, cz - 3), "air")
    for x in (cx - 2, cx + 2):
        p.encher((x, y, cz - 4), (x, y + 3, cz - 4), BAMBU + "[axis=y]")
    p.encher((cx - 2, y + 3, cz - 4), (cx + 2, y + 3, cz - 4), BAMBU + "[axis=x]")
    p.encher((cx, y + 6, cz - 1), (cx, y + 6, cz + 1), BAMBU_SECO + "[axis=z]"), lanterna(p, cx, y + 4, cz, k + 2, 1)
    p.encher((cx - 1, y + 7, cz), (cx + 1, y + 7, cz), "bamboo_slab[type=bottom]")
    poleiro(p, E, cx, y, cz + 2, "north", 2)
    # comida, água e quem espera a vez
    p.por(3, y, 3, "composter[level=6]").por(3, y, 4, "hay_block[axis=x]").por(11, y, 4, "water_cauldron[level=3]").por(11, y, 3, "barrel[facing=up]").por(11, y + 1, 3, c.flores[0])
    banco(p, 3, y, 2, "east", ESCURA), banco(p, 11, y, 2, "west", ESCURA), lampiao(p, E, 4, y, 0), lampiao(p, E, 10, y, 0)
    # três cestos pequenos, dos pintinhos
    for x, z in ((1, 6), (13, 7), (1, 8)):
        p.por(x, y, z, "bamboo_mosaic").por(x, y + 1, z, "bamboo_mosaic_slab[type=bottom]")
    bananeira(p, 1, y, 13, 4, k), areca(p, 13, y, 13, 8, k), bambuzal_de(p, [(0, 11), (14, 10), (14, 11), (0, 3), (14, 1)], k, 6, 10)
    mata(p, 11)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 6)
    return p.fechar()


def arrozal_em_degraus(c):
    """O arroz em degraus, do verde ao dourado: cada um segura a água do de cima, e quem planta começa pelo alto."""
    p, y = Peca(15, 13, 15), C + 1

    def beira(x, n):                                                            # onde começa o degrau n, com a curva do morro
        return 2 if n == 0 else 2 + 4 * n + round(1.3 * math.sin(x * .5 + n * 1.7))

    def nivel(x, z):
        return sum(z >= beira(x, q) for q in (1, 2)) if 1 <= x <= 13 and 2 <= z <= 14 else -1
    for x in range(1, 14):
        for z in range(2, 15):
            n = nivel(x, z)
            p.encher((x, C, z), (x, C + n, z), "dirt")
            if x == 7:
                p.por(x, C + n, z, TIJOLO)
            elif x in (1, 13) or z == 14 or any(nivel(x + a, z + b) < n for a, b in PASSO.values()) or x in (6, 8):
                p.por(x, C + n, z, "grass_block")
                if x not in (6, 8) and acaso(x, 7, z, 3) < .35:
                    p.por(x, C + n + 1, z, sortear("short_grass*4|fern*2|dandelion", acaso(x, 8, z, 3)))
            elif (z - beira(x, n)) % 4 == 3 or x in (4, 11) and n == 1:
                p.por(x, C + n, z, "water")
            else:
                p.por(x, C + n, z, "farmland[moisture=7]").por(x, C + n + 1, z, "wheat[age=%d]" % (3, 5, 7)[n])
    for n in (1, 2):                                                            # a escada do meio
        p.por(7, C + n, beira(7, n), "mud_brick_stairs[facing=south]")
    p.encher((6, C, 0), (8, C, 1), TIJOLO).por(7, C + 2, 14, TIJOLO)
    # quem planta descansa na sombra
    banco(p, 3, y, 0, "south", ESCURA), banco(p, 4, y, 0, "south", ESCURA), p.por(2, y, 0, "composter[level=6]").por(10, y, 0, "barrel[facing=up]").por(10, y + 1, 0, c.flores[0]).por(11, y, 0, "hay_block[axis=x]"), lampiao(p, E, 5, y, 0)
    bananeira(p, 13, y, 0, 4, 1), p.por(12, y, 0, "decorated_pot"), areca(p, 0, y, 1, 7, 2), bambuzal_de(p, [(0, 13), (0, 14), (14, 13), (14, 12), (14, 14)], 3, 6, 10)
    mata(p, 17)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 7, y + 1, 8)
    return p.fechar()


def flor_de_lotus(p, x, z, y=C):
    """A folha larga e o botão cor-de-rosa que saem da lama e não se molham."""
    p.por(x, y - 1, z, "mud").por(x, y, z, "mud").por(x, y + 1, z, "pink_tulip")


def folha_de_lotus(p, x, z, lado="north", alto=1):
    p.por(x, C - 1, z, "mud").por(x, C, z, "big_dripleaf_stem[facing=%s,waterlogged=true]" % lado)
    for h in range(1, alto):
        p.por(x, C + h, z, "big_dripleaf_stem[facing=%s]" % lado)
    p.por(x, C + alto, z, "big_dripleaf[facing=%s]" % lado)


def lago_de_lotus(c):
    """O lago de lótus: folha do tamanho de um chapéu, botão cor-de-rosa, uma sampana e um trapiche com sombra. De manhã a flor abre; de tarde ela dorme."""
    p, y, k = Peca(15, 14, 15), C + 1, E.cores.index(c)
    lago = {(x, z) for x in range(1, 14) for z in range(3, 14) if ((x - 7) / 6.4) ** 2 + ((z - 8.4) / 5.5) ** 2 < 1}
    agua(p, lago)
    # o trapiche e o telhadinho na ponta
    for z in range(2, 9):
        for x in (6, 7, 8) if z < 7 else (5, 6, 7, 8, 9):
            p.por(x, C, z, "spruce_planks")
    p.encher((6, C, 0), (8, C, 1), TIJOLO)
    for x, z in ((5, 7), (9, 7), (5, 9), (9, 9)):
        p.encher((x, 0, z), (x, C, z), "stripped_spruce_log[axis=y]").encher((x, y, z), (x, y + 2, z), "bamboo_fence")
    for x in range(5, 10):
        p.por(x, C, 9, "spruce_planks") if x not in (5, 9) else None
    t = Telhado(E, FOLHA, Telha("spruce"))
    topo = t.quatro_aguas(4, 10, 6, 10, y + 3, "bte")
    t.por(p)
    p.encher((5, y + 3, 8), (9, y + 3, 8), BAMBU_SECO + "[axis=x]"), lanterna(p, 7, y + 2, 8, k + 1)
    banco(p, 6, y, 9, "north", ESCURA), banco(p, 8, y, 9, "north", ESCURA)
    # o lótus
    for x, z in sorted(lago):
        if p.ver(x, C, z)[0] != "minecraft:water" or p.ver(x, y, z) is not None:
            continue
        a, beirada = acaso(x, 1, z, 8), any(q not in lago for q in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)))
        if a < .3:
            folha_de_lotus(p, x, z, GIRO[int(acaso(x, 2, z, 8) * 4)], 1 + (acaso(x, 3, z, 8) < .3))
        elif a < .44:
            flor_de_lotus(p, x, z)
        elif a < .62 and not beirada:
            p.por(x, y, z, "lily_pad")
    # a beira e a frente
    margem(p, lago, 4, .7)
    banco(p, 3, y, 1, "north", ESCURA), banco(p, 11, y, 1, "north", ESCURA), lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 1), p.por(12, y, 1, "barrel[facing=up]").por(12, y + 1, 1, c.flores[1])
    areca(p, 1, y, 1, 7, 2)
    bambuzal_de(p, [(0, 13), (0, 14), (1, 14), (13, 14), (14, 13), (14, 14)], 5, 6, 11)
    for x, z in ((5, 6), (9, 6)):
        servico(p, "pesca", x, C, z)
    mata(p, 19)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 7, y, 7)
    return p.fechar()


def casa_das_ervas(c):
    """A casa das ervas: uma parede inteira de gavetinhas, cada uma com uma folha, uma raiz ou uma casca. Quem cura pega três, pesa na mão e já sabe."""
    p, y, k = Peca(13, 16, 16), C + 1, E.cores.index(c)
    alicerce(p, E, 1, 4, 11, 12)
    p.encher((2, C, 5), (10, C, 11), E.piso).encher((1, C, 1), (11, C, 3), TIJOLO)
    paredes(p, E, c, 1, 4, 11, 12, y, 4)
    p.encher((1, y + 3, 4), (11, y + 3, 4), COLUNA + "[axis=x]")
    for x in (1, 5, 11):
        p.encher((x, y, 4), (x, y + 3, 4), COLUNA + "[axis=y]")
    p.encher((2, y, 4), (4, y + 2, 4), "air")                                  # o balcão aberto para a rua, com a passagem de quem atende ao lado
    p.encher((6, y, 4), (10, y + 2, 4), "dark_oak_planks"), porta(p, 8, y, 4, "north", c.porta), capacho(p, 8, y, 3, "north", 0), p.por(6, y + 1, 4, E.vidro).por(10, y + 1, 4, E.vidro)
    banca(p, "benzedeira", 3, y, 4)
    p.por(4, y, 4, "dark_oak_planks").por(4, y + 1, 4, "potted_flowering_azalea_bush")
    # a parede de gavetas, o pilão, a balança e a cama de quem espera sarar
    for x in range(2, 8):
        for h in range(3):
            p.por(x, y + h, 11, "barrel[facing=north]" if (x + h) % 3 else "chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_3_occupied=true]")
    p.encher((6, y, 5), (6, y, 7), "dark_oak_planks").por(6, y + 1, 5, "brewing_stand").por(6, y + 1, 7, "potted_fern").por(2, y, 9, "water_cauldron[level=3]").por(2, y, 8, "decorated_pot").por(2, y, 6, "composter[level=5]")
    p.por(9, y, 11, "grindstone[face=floor,facing=north]"), cama(p, 10, y, 9, "south", c.pano), prateleira(p, E, 10, y + 2, 7, "west", "honey_bottle", "glass_bottle", "honey_bottle"), p.por(10, y, 6, "bookshelf").por(10, y + 1, 6, "potted_lily_of_the_valley")
    viga(p, E, 2, 10, y + 3, 8, 4, 8)
    for x, lado in ((1, "west"), (11, "east")):
        veneziana(p, c, x, y + 1, 7, lado, 1, 2)
    topo, _ = telhado_da_rua(p, 1, 4, 11, 12, y + 4, AMARELO)
    # a varanda, de telhado mais baixo
    for x in (1, 5, 11):
        p.encher((x, y, 2), (x, y + 2, 2), COLUNA + "[axis=y]")
    for x in range(1, 12):
        p.por(x, y + 3, 1, TELHA.laje("bottom")).por(x, y + 3, 2, TELHA.laje("top")).por(x, y + 3, 3, TELHA.cheio())
    fileira(p, y + 2, 2, 3, 8, k=k + 1)
    # o canteiro das ervas, atrás e do lado
    for x in range(1, 12):
        for z in (13, 14):
            p.por(x, C, z, "podzol" if (x + z) % 5 else "moss_block").por(x, y, z, sortear("fern*3|allium*2|lily_of_the_valley*2|azure_bluet*2|oxeye_daisy|dandelion", acaso(x, 0, z, 6)))
    p.por(12, y, 5, "decorated_pot").por(12, y, 6, "barrel[facing=up]").por(12, y + 1, 6, c.flores[0]).por(0, y, 6, "decorated_pot").por(0, y, 8, "composter[level=6]")
    p.encher((7, C, 0), (9, C, 0), TIJOLO), banco(p, 10, y, 3, "north", ESCURA), lampiao(p, E, 12, y, 0), areca(p, 0, y, 1, 8, k)
    mata(p, 14)
    p.marcar("ponto", 6, y, 1)
    return p.fechar()


def peixe_boneco(p, x, y, z, cor, lado="east"):
    """Um peixe de madeira laqueada, metade fora da água."""
    d = 1 if lado == "east" else -1
    p.por(x, y, z, "%s_terracotta" % cor).por(x + d, y, z, "%s_stairs[facing=%s]" % (dict(orange="red_sandstone", yellow="bamboo", red="mangrove")[cor], OPOSTO[lado])).por(x - d, y, z, "%s_slab[type=bottom]" % dict(orange="red_sandstone", yellow="bamboo", red="mangrove")[cor])


def teatro_na_agua(c):
    """O teatro de bonecos na água: o palco é um tanque, a cortina é de bambu e quem mexe os bonecos fica atrás dela, com água pela cintura."""
    p, y, k = Peca(17, 16, 17), C + 1, E.cores.index(c)
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 0 <= z <= 7 and (2 <= x <= 14 or acaso(x, 0, z, 3) < .6):
                p.por(x, C, z, TIJOLO)
    tanque = {(x, z) for x in range(2, 15) for z in range(8, 14)}
    canal(p, tanque, C, "smooth_sandstone")
    # o pavilhão em cima da água: colunas vermelhas, cortina de bambu e dois telhados
    for x in (4, 7, 9, 12):
        for z in (12, 15):
            p.encher((x, 0, z), (x, C, z), "cobblestone").encher((x, y, z), (x, y + 3, z), "stripped_mangrove_log[axis=y]")
    for z in (12, 15):
        p.encher((4, y + 3, z), (12, y + 3, z), "stripped_mangrove_log[axis=x]")
    for x in range(5, 12):
        if x not in (7, 9):
            p.por(x, y, 12, "bamboo_mosaic").por(x, y + 1, 12, "bamboo_mosaic").por(x, y + 2, 12, ("red" if x % 2 else "yellow") + "_wool")
    p.por(8, y + 2, 12, "red_wool")
    for x in range(4, 13):
        for z in (14, 15):
            p.por(x, C, z, "spruce_planks") if p.ver(x, C, z) is None or p.ver(x, C, z)[0] == "minecraft:smooth_sandstone" else None
    for x in range(5, 12):
        if x not in (7, 9):
            p.encher((x, y, 15), (x, y + 2, 15), AMARELO)
    p.encher((8, y, 15), (8, y + 1, 15), "air").por(8, y + 2, 15, AMARELO)
    t = Telhado(E)
    alto = t.quatro_aguas(2, 14, 11, 16, y + 4, "bt")
    t.por(p), pontas(p, 2, 14, 11, 16, y + 5)
    p.encher((6, alto, 13), (10, alto, 14), AMARELO).por(7, alto, 13, E.vidro).por(9, alto, 13, E.vidro)
    t = Telhado(E)
    t.quatro_aguas(5, 11, 12, 15, alto + 1, "bt")
    t.por(p), pontas(p, 5, 11, 12, 15, alto + 2)
    # os bonecos: dois peixes, um barquinho e a flor
    peixe_boneco(p, 5, y, 9, "orange", "east"), peixe_boneco(p, 11, y, 10, "red", "west")
    p.por(7, y, 10, "spruce_slab[type=bottom]").por(8, y, 10, "spruce_slab[type=bottom]").por(9, y, 10, "spruce_slab[type=bottom]").por(8, y + 1, 10, "bamboo_mosaic_slab[type=bottom]")
    for x, z in ((3, 8), (13, 8), (3, 11), (13, 11), (9, 8)):
        p.por(x, y, z, "lily_pad")
    # a plateia, os tambores e quem toca
    for z in (3, 5):
        for x in (4, 5, 6, 10, 11, 12):
            banco(p, x, y, z, "south", ESCURA)
    for x in (2, 14):
        p.por(x, y, 6, "mangrove_wood[axis=y]").por(x, y + 1, 6, "white_carpet").por(x, y, 5, "barrel[facing=up]").por(x, y + 1, 5, "white_carpet")
    servico(p, "pesca", 3, C, 9), servico(p, "pesca", 13, C, 9)
    # as lanternas por cima de quem assiste
    for z in (2, 6):
        for x in (1, 15):
            p.encher((x, y, z), (x, y + 4, z), "bamboo_fence")
        for x in range(1, 16):
            p.por(x, y + 5, z, "iron_chain[axis=x]") if 1 < x < 15 else p.por(x, y + 5, z, BAMBU + "[axis=y]")
        for i, x in enumerate((3, 6, 8, 10, 13)):
            lanterna(p, x, y + 4, z, i + z)
    bambuzal_de(p, [(0, 9), (0, 10), (0, 12), (16, 9), (16, 11), (16, 12), (1, 15), (0, 15), (15, 15), (16, 14)], 3, 6, 11)
    lampiao(p, E, 0, y, 0), lampiao(p, E, 16, y, 0), p.por(0, y, 4, "decorated_pot").por(16, y, 4, "decorated_pot")
    mata(p, 15, .5)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 4).marcar("ponto", 7, y, 7).marcar("ponto", 9, y, 2)
    return p.fechar()


# ------------------------------------------------------------------ plantas para a Prancheta
def casinha_de_folha(c):
    """A casinha de folha: parede de bambu, telhado que quase encosta no chão e uma varandinha para a rede."""
    p, y, k = Peca(9, 11, 9), C + 1, E.cores.index(c)
    p.encher((1, C, 2), (7, C, 7), "spruce_planks")
    p.encher((2, y, 4), (6, y + 2, 6), "air").paredes((1, y, 3), (7, y + 2, 7), "bamboo_planks").paredes((1, y, 3), (7, y, 7), c.faixa)
    for x in (1, 7):
        for z in (3, 7):
            p.encher((x, y, z), (x, y + 2, z), BAMBU + "[axis=y]")
    porta(p, 4, y, 3, "north", c.porta), janela(p, E, c, 2, y + 1, 3, "north", 1, 1, False, False), janela(p, E, c, 6, y + 1, 3, "north", 1, 1, False, False)
    for x, lado in ((1, "west"), (7, "east")):
        veneziana(p, c, x, y + 1, 5, lado, 1, 1)
    t = Telhado(E, FOLHA, Telha("spruce"))
    t.duas_aguas(0, 8, 1, 8, y + 2, "btee", "bte")
    t.oitao(p, (1, 7), range(3, 8), y + 3, "bamboo_mosaic")
    t.por(p, [(x, z) for x in (1, 7) for z in range(3, 8)] + [(x, z) for x in range(2, 7) for z in (3, 7)])
    for x in (1, 7):
        p.encher((x, y, 2), (x, y + 1, 2), "bamboo_fence")
    cama(p, 2, y, 5, "south", c.pano), p.por(6, y, 6, "chest[facing=north]").por(6, y, 4, "crafting_table").por(4, y, 6, "barrel[facing=up]").por(4, y + 1, 6, c.flores[0]).por(4, y, 4, c.pano + "_carpet")
    p.encher((2, y + 3, 5), (6, y + 3, 5), "stripped_spruce_log[axis=x]").por(4, y + 2, 5, "lantern[hanging=true]")
    return p


def pavilhao_das_lanternas(c):
    """O pavilhão: quatro colunas, telhado de pontas viradas e uma lanterna para cada lado. Bom para tomar café e ver a chuva."""
    p, y, k = Peca(9, 12, 9), C + 1, E.cores.index(c)
    p.encher((1, C, 1), (7, C, 7), "mud_bricks").encher((2, C, 2), (6, C, 6), "spruce_planks")
    for x in (1, 7):
        for z in (1, 7):
            p.encher((x, y, z), (x, y + 2, z), "stripped_mangrove_log[axis=y]")
        p.encher((x, y + 3, 1), (x, y + 3, 7), "stripped_mangrove_log[axis=z]")
    for z in (1, 7):
        p.encher((1, y + 3, z), (7, y + 3, z), "stripped_mangrove_log[axis=x]")
        for x in (2, 6):
            p.por(x, y, z, "dark_oak_fence")
    for x in (1, 7):
        for z in (2, 3, 5, 6):
            p.por(x, y, z, "dark_oak_fence")
    t = Telhado(E, TELHA, TELHA)
    topo = t.quatro_aguas(0, 8, 0, 8, y + 4, "bte")
    t.por(p), pontas(p, 0, 8, 0, 8, y + 5), p.por(4, topo + 1, 4, "smooth_sandstone_slab[type=bottom]")
    for x, z in ((3, 1), (5, 1), (3, 7), (5, 7)):
        p.por(x, y + 2, z, "lantern[hanging=true]")
    p.por(4, y, 4, "barrel[facing=up]").por(4, y + 1, 4, c.flores[0])
    for x, z, lado in ((3, 4, "east"), (5, 4, "west"), (4, 5, "north")):
        p.por(x, y, z, "dark_oak_stairs[facing=%s]" % OPOSTO[lado])
    return p


BIOMAS = ("minecraft:jungle", "minecraft:swamp", "minecraft:mangrove_swamp")
CASAS = dict(casa_tubo=casa_tubo, casa_de_tres_vaos=casa_de_tres_vaos, casa_de_estacas=casa_de_estacas, casa_do_delta=casa_do_delta)
GRANDES = dict(casa_das_lanternas=casa_das_lanternas, casas_coloridas=casas_coloridas)
MARCO = roda_dagua
TERREIRO = terreiro_do_cesto
VERDES = dict(arrozal_em_degraus=arrozal_em_degraus, lago_de_lotus=lago_de_lotus)
BENZEDEIRA = casa_das_ervas
PRACINHA = teatro_na_agua
PLANTAS = dict(casinha_de_folha=casinha_de_folha, pavilhao_das_lanternas=pavilhao_das_lanternas)
