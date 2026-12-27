"""Samoa, hoje: casas sem parede em cima de pedra preta, em volta de um gramado, entre o mar e o coqueiral.

A casa é um telhado de folha em cúpula, em cima de postes amarrados com corda de coco, sem um prego. De dia fica tudo aberto; quem quer sombra ou sono
desce as esteiras. Ficam de fora tatuagem, estátua, máscara, tocha de bar, a cerimônia da kava, a casa de deus e tudo o que é de outras ilhas (Havaí,
Aotearoa, Rapa Nui). A pesquisa e os endereços estão na documentação do povo.
"""
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..partes import canal, casco
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas
from .praia import coqueiro

C = CHAO


class Folha(Telha):
    """A palha de cana em fiadas: cada camada é de um tom, com uma falha aqui e outra ali."""

    def _f(self, x, y, z):
        k = acaso(x, y, z, self.semente)
        return ("mud_brick" if k < .82 else "oak") if (y + (k < .1)) % 2 else ("spruce" if k > .34 else "mud_brick")


PALHA = Folha("mud_brick*2|spruce*2|oak", 5)
POSTE, CORDA, TORA = "stripped_jungle_log", "stripped_mangrove_log", "jungle_log"
ESTEIRA = "bamboo_mosaic"
CORAL = mistura("smooth_sandstone*6|sandstone*2|cut_sandstone", 2)
# a pedra da plataforma de cada casa e o degrau que combina com ela
PEDRA = (mistura("cobbled_deepslate*4|smooth_basalt*3|mossy_cobblestone"), mistura("mossy_cobblestone*4|cobblestone*2|cobbled_deepslate"),
         mistura("smooth_sandstone*4|cut_sandstone*2|sandstone"), mistura("tuff*4|cobblestone*2|mossy_cobblestone"))
DEGRAU = ("cobbled_deepslate", "mossy_cobblestone", "smooth_sandstone", "tuff")
PRETA = {"cobbled_deepslate", "smooth_basalt", "mossy_cobblestone", "cobblestone", "smooth_sandstone", "cut_sandstone", "sandstone", "tuff"}


# ------------------------------------------------------------------ a casa sem parede
def oval(cx, cz, meia, raio, eixo="z", reta=False):
    """{(x, z): distância até a linha do meio} de um chão de pontas redondas. meia: metade da parte reta; reta: a ponta da frente é cortada."""
    f = {}
    for x in range(int(cx - raio - meia) - 1, int(cx + raio + meia) + 2):
        for z in range(int(cz - raio - meia) - 1, int(cz + raio + meia) + 2):
            u, v = (z - cz, x - cx) if eixo == "z" else (x - cx, z - cz)
            if reta and u < -meia:
                continue
            d = math.hypot(max(abs(u) - meia, 0), v)
            if d <= raio + .35:
                f[x, z] = d
    return f


def anel(lugares):
    """A beira: quem tem vizinho do lado de fora."""
    return [q for q in lugares if any((q[0] + a, q[1] + b) not in lugares for a, b in PASSO.values())]


def dois_lados(lugares, cx, cz):
    """A beira em duas filas, da frente para trás: a do oeste e a do leste. O meio da frente e o de trás ficam de fora."""
    return [sorted((q for q in lugares if (q[0] - cx) * s > 0), key=lambda q: math.atan2((q[0] - cx) * s, cz - q[1])) for s in (-1, 1)]


def de_fora(q, lugares):
    """Para que lado fica a rua, visto da beira."""
    return next(l for l in ("west", "east", "north", "south") if (q[0] + PASSO[l][0], q[1] + PASSO[l][1]) not in lugares)


def colmo(p, chao, raio, y, alto, telha=PALHA):
    """O telhado de folha: uma cúpula, comprida se o chão é comprido. y: a altura da beira. Devolve {(x, z): a primeira altura livre em cima}."""
    campo = {q: max(.5, round(2 * alto * max(0, 1 - (d / (raio + .36)) ** 2.2) ** .8) / 2) for q, d in chao.items()}
    casco(p, campo, y, telha)
    return {q: y + math.ceil(h) for q, h in campo.items()}


def cumeeira(p, topo, pontos):
    """A trança de folha que fecha a cumeeira."""
    for x, z in pontos:
        p.por(x, topo[x, z], z, "spruce_slab[type=bottom]")


def persiana(p, x, y, z, lado):
    """A esteira meio erguida no vão. lado: para onde fica a rua. (A tampa de bambu do jogo tem um furo em forma de cruz; a de bétula é lisa.)"""
    p.por(x, y, z, "birch_trapdoor[facing=%s,half=top,open=true]" % OPOSTO[lado])


def degraus(p, x0, x1, z, y, k):
    """Um degrau de pedra na frente da plataforma."""
    for x in range(x0, x1 + 1):
        p.encher((x, 0, z), (x, C, z), PEDRA[k]).encher((x, C + 1, z), (x, y - 1, z), PEDRA[k]).por(x, y, z, DEGRAU[k] + "_stairs[facing=south]")


def fale(p, c, cx, cz, meia, raio, alto, quarto=None, portas=(), y=C + 2, n=3, vao=1, reta=False, baixa=.25, s=0, eixo="z"):
    """Uma casa de Samoa: a plataforma de pedra, os postes finos com a amarra vermelha, o telhado em cúpula e, do quarto para trás, as esteiras descidas.

    quarto: a linha (z) da esteira que separa a sala do quarto, ou None; portas: ((x, quantos moram), …) nessa linha (None no lugar de quantos: casa solta).
    y: a altura dos pés; vao: quantos passos de cada lado do meio ficam sem poste na frente; baixa: quantas esteiras da sala descem até o meio.
    Devolve (os lugares da sala, os do quarto, {(x, z): altura livre em cima do telhado}).
    """
    k = E.cores.index(c)
    chao, dentro = oval(cx, cz, meia, raio, eixo, reta), oval(cx, cz, meia, raio - 1, eixo, reta)
    roda = anel(dentro)
    for x, z in chao:
        p.encher((x, 0, z), (x, y - 1, z), PEDRA[k])
    for x, z in dentro:
        p.encher((x, y, z), (x, y + n + alto - 1, z), "air")
    miolo = [q for q in dentro if q not in roda]
    for x, z in miolo:
        p.por(x, y - 1, z, E.piso)
    topo = colmo(p, chao, raio, y + n, alto)
    for x, z in roda:
        p.por(x, y + n, z, "stripped_jungle_wood")
    fecha = lambda z: quarto is not None and z >= quarto
    # na sala o poste é fino e deixa ver tudo; no quarto ele fecha o canto da esteira
    poste = lambda x, z: p.encher((x, y, z), (x, y + n - 2, z), POSTE + "[axis=y]" if fecha(z) else "jungle_fence").por(x, y + n - 1, z, CORDA + "[axis=y]" if fecha(z) else "mangrove_fence")
    for fila in dois_lados(roda, cx, cz):
        for i, q in enumerate(fila):
            x, z = q
            if i >= vao and (i - vao) % 2 == 0:
                poste(x, z)
            elif fecha(z):
                p.encher((x, y, z), (x, y + n - 1, z), ESTEIRA)
            elif i >= vao:
                lado = de_fora(q, dentro)
                persiana(p, x, y + n - 1, z, lado)
                if acaso(x, y, z, s) < baixa:
                    persiana(p, x, y + n - 2, z, lado)
    tras = max(z for x, z in roda if x == cx)
    if eixo == "z":
        poste(cx, tras) if not fecha(tras) else p.encher((cx, y, tras), (cx, y + n - 1, tras), ESTEIRA)
    if quarto is None:
        return miolo, [], topo
    for x in sorted({x for x, z in miolo if z == quarto}):
        p.encher((x, y, quarto), (x, y + n - 1, quarto), ESTEIRA).por(x, y + n, quarto, POSTE + "[axis=x]")
    for i, (x, gente) in enumerate(portas):
        porta(p, x, y, quarto, "north", c.porta)
        if gente is not None:
            capacho(p, x, y, quarto - 1, "north", gente, i)
    return [q for q in miolo if q[1] < quarto], [q for q in miolo if q[1] > quarto], topo


def siapo(p, x0, z0, x1, z1, y, s=0):
    """O pano de casca no chão: a beira escura e, no meio, losangos de creme e de barro."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (p.ver(x, y, z) or ("minecraft:air",))[0] != "minecraft:air":
                continue
            beira = x in (x0, x1) or z in (z0, z1)
            p.por(x, y, z, "brown_carpet" if beira else "white_carpet" if (x + z + s) % 2 else "black_carpet" if (x - z + s) % 4 == 0 else "brown_carpet")


def tambor(p, x, y, z, eixo="x"):
    """O pātē: um tronco cavado com uma fenda. Chama para comer, para jogar e para ouvir a novidade."""
    p.por(x, y, z, TORA + "[axis=%s]" % eixo)


# ------------------------------------------------------------------ plantas
def _folha(p, x, y, z, bloco):
    if p.dentro(x, y, z) and not p.na_roda(x, z) and p.ver(x, y, z) is None:
        p.por(x, y, z, bloco)


def fruta_pao(p, x, y, z, s=1, alto=5):
    """A árvore de fruta-pão: tronco direito e copa larga, de folha grande. É a sombra do quintal."""
    p.encher((x, y, z), (x, y + alto, z), TORA + "[axis=y]")
    for h, r in ((alto - 2, 2.2), (alto - 1, 3.2), (alto, 3), (alto + 1, 2.2), (alto + 2, 1.1)):
        for a, b in disco(r):
            if math.hypot(a, b) < r - .9 or acaso(x + a, h, z + b, s) < .74:
                _folha(p, x + a, y + h, z + b, "jungle_leaves[persistent=true]")


def pua(p, x, y, z, s=1, alto=3):
    """A pua, de galho grosso e flor cheirosa: quem passa leva uma atrás da orelha."""
    p.encher((x, y, z), (x, y + alto - 1, z), "acacia_wood[axis=y]")
    lado = -1 if acaso(x, y, z, s) < .5 else 1
    for d in (-1, 1):
        if p.dentro(x + d, 0, z):
            p.por(x + d, y + alto, z, "acacia_wood[axis=y]")
    for h, r in ((alto, 1.5), (alto + 1, 2.3), (alto + 2, 1.5)):
        for a, b in disco(r):
            if acaso(x + a, h, z + b, s + 3) < .84:
                _folha(p, x + a + (lado if h > alto + 1 else 0), y + h, z + b, sortear("flowering_azalea_leaves[persistent=true]*3|azalea_leaves[persistent=true]*2", acaso(x + a, h, z + b, s)))


def cacaueiro(p, x, y, z, s=1, alto=3):
    """O cacaueiro do koko, com os frutos colados no tronco."""
    p.encher((x, y, z), (x, y + alto, z), TORA + "[axis=y]")
    for i, (lado, (a, b)) in enumerate(PASSO.items()):
        if p.dentro(x + a, y, z + b) and p.ver(x + a, y + 1 + i % 2, z + b) is None:
            p.por(x + a, y + 1 + i % 2, z + b, "cocoa[age=%d,facing=%s]" % (2 if (i + s) % 3 else 1, OPOSTO[lado]))
    for h, r in ((alto, 1.6), (alto + 1, 1.5), (alto + 2, .5)):
        for a, b in disco(r):
            if acaso(x + a, h, z + b, s) < .86:
                _folha(p, x + a, y + h, z + b, "jungle_leaves[persistent=true]")


def taro(p, x, y, z, s=0, alto=.4):
    """Um pé de taro: a folha é do tamanho de um guarda-chuva."""
    olha = ("north", "east", "south", "west")[int(acaso(x, 0, z, s) * 4)]
    if (p.ver(x, y - 1, z) or ("",))[0].endswith(("sand", "sandstone")):            # na areia ele não pega
        p.por(x, y - 1, z, "mud")
    if acaso(x, 1, z, s) < alto:
        p.por(x, y, z, "big_dripleaf_stem[facing=%s]" % olha)
        y += 1
    p.por(x, y, z, "big_dripleaf[facing=%s]" % olha)


def mata(p, s, cheio=.3, y=C + 1):
    """O gramado bem aparado: o capim fica na beira do lote e, no pé da plataforma, a teuila, de flor vermelha."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is not None or p.ver(x, y - 1, z) is not None:
                continue
            na_beira = x in (0, larg - 1) or z == fundo - 1
            na_casa = any((p.ver(x + a, y, z + b) or ("",))[0].split(":")[-1] in PRETA for a, b in PASSO.values() if p.dentro(x + a, y, z + b))
            if acaso(x, y, z, s) < (.62 if na_casa else cheio if na_beira else cheio * .35):
                p.por(x, y - 1, z, "grass_block").por(x, y, z, sortear("red_tulip*6|orange_tulip*2|fern*3|flowering_azalea" if na_casa else "fern*4|short_grass*4|red_tulip*2|orange_tulip*2|flowering_azalea|wildflowers[flower_amount=3]*2", acaso(x, y, z, s + 1)))


def pedras(p, x, y, z, s=0):
    """Duas ou três pedras pretas de vulcão."""
    for i, (a, b) in enumerate(((0, 0), (1, 0), (0, 1))):
        if i < 2 + s % 2 and p.dentro(x + a, y, z + b) and p.ver(x + a, y, z + b) is None:
            p.por(x + a, y, z + b, sortear("smooth_basalt*2|cobbled_deepslate_slab[type=bottom]|mossy_cobblestone_slab[type=bottom]", acaso(x + a, y, z + b, s)))


def trilha(p, x0, z0, x1, z1, s=3):
    """O caminho de areia de coral, com a beira comida pela grama."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, C, z) is None and (x0 < x < x1 or z0 < z < z1 or x1 - x0 < 2 or acaso(x, 0, z, s) < .8):
                p.por(x, C, z, CORAL)


# ------------------------------------------------------------------ o que é do mar
def paopao(p, x, y, z, comprido=7, balancim=3, cor="jungle"):
    """A canoa de um tronco só, com o balancim de um lado. Corre em x e (x, z) é a popa. balancim: a quantos passos do casco ele fica (negativo = para o norte)."""
    n, s = comprido - 1, 1 if balancim > 0 else -1
    for i in range(1, n):
        p.por(x + i, y, z, "%s_slab[type=bottom]" % cor)
        for d, lado in ((-1, "north"), (1, "south")):
            p.por(x + i, y, z + d, "%s_trapdoor[facing=%s,half=bottom,open=true]" % (cor, lado))
    p.por(x, y, z, cor + "_stairs[facing=east,half=top]").por(x + n, y, z, cor + "_stairs[facing=west,half=top]")
    p.por(x, y + 1, z, cor + "_slab[type=bottom]").por(x + n, y + 1, z, cor + "_slab[type=bottom]")
    p.encher((x + 1, y, z + balancim), (x + n - 2, y, z + balancim), POSTE + "[axis=x]")
    for i in (2, n - 3):
        for d in range(abs(balancim) + 1):
            p.por(x + i, y + 1, z + s * d, "bamboo_slab[type=bottom]")


def canoa_no_gramado(p, e, x, y, z):
    """No largo do sítio, a canoa da família em cima da grama, com o balancim para o lado, esperando a maré."""
    paopao(p, x - 3, y, z, balancim=-2)
    for i in (0, 2):
        servico(p, "obra", x + i, y, z - 1)


def seca_peixe(p, x, y, z, comprido, eixo="x"):
    """Peixe pendurado para secar, longe da mão das crianças."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        p.por(a, y + 2, b, POSTE + "[axis=%s]" % eixo)
        if i in (0, comprido - 1):
            p.encher((a, y, b), (a, y + 1, b), "jungle_fence")
        else:
            p.por(a, y + 1, b, "pale_hanging_moss[tip=true]")


def umu(p, x, y, z):
    """O forno: pedra de vulcão em brasa em cima do chão, a comida embrulhada e uma coberta de folha grande. (x, z) é o meio."""
    for a, b in disco(1.5):
        p.por(x + a, y - 1, z + b, sortear("smooth_basalt*2|cobbled_deepslate", acaso(x + a, 0, z + b, 3)))
    p.por(x, y, z, "campfire[lit=true,signal_fire=false,facing=north]")
    for a, b in PASSO.values():
        p.por(x + a, y, z + b, "smooth_basalt" if a else "cobbled_deepslate_slab[type=bottom]")
    for a, b in ((-1, -1), (1, 1)):
        p.por(x + a, y, z + b, "moss_carpet")


# ------------------------------------------------------------------ a rua, o largo, a feira e a entrada
def rua_de_coral(p, e, comprido, oeste, leste, semente, calcada):
    """A rua de areia de coral, com pedra preta dos dois lados na cidade; na vila a grama entra por ela."""
    for z in range(comprido):
        for x in range(1, 8):
            if 2 <= x <= 6 and (calcada or 3 <= x <= 5 or acaso(x, 0, z, semente) < .72):
                p.por(x, 0, z, CORAL)
            elif calcada and x in (1, 7):
                p.por(x, 0, z, PEDRA[0])
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        for z in range(max(0, meio - 8), min(comprido, meio + 9)) if tem else range(1, comprido - 1):
            if tem:                                                             # passagem até o lote
                p.por(x, 0, z, CORAL).por(dentro, 0, z, CORAL)
            elif z % 7 != 3 and acaso(x, 1, z, semente + 2) < .5:
                p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
        for z in range(3 + (3 if x else 0), comprido, 9):
            onde = dentro if tem else x
            p.por(onde, 1, z, e.pe).encher((onde, 2, z), (onde, 3, z), e.cerca).por(onde, 4, z, e.luz)


FOLHA, PEGADA = ("..#..", ".#.#.", "#...#", "#..#.", ".##.."), ("#.#.#", "#.#.#", ".###.", "..#..", "..#..")


def _largo(x, z, d):
    """O largo da cidade: um pano de casca do tamanho da praça, com a folha enrolada e a pegada de galeto, um quadro de cada."""
    if not 9.8 < d < 20 or abs(z) > 17:
        return CORAL(x, 0, z)
    a, b = (x + 3) % 7, (z + 3) % 7
    if a == 6 or b == 6:
        return "smooth_basalt"
    i, j = (x + 3) // 7, (z + 3) // 7
    if a > 4 or b > 4:
        return CORAL(x, 0, z)
    m = (PEGADA if (i + j) % 2 else FOLHA)[b if j % 2 else 4 - b][a]
    return "packed_mud" if m == "#" else CORAL(x, 0, z)


PANO = dict(bodega=("light_blue", "white"), quitutes=("red", "yellow"), racao=("lime", "white"), ferraria=("brown", "white"), raizes=("green", "white"), armarinho=("orange", "white"), olaria=("brown", "yellow"),
            barbearia=("pink", "white"), cordel=("blue", "white"), garimpo=("cyan", "white"), botequim=("brown", "red"))
MERCADORIAS = dict(
    bodega=dict(c1="jungle_slab[type=top]", c3="barrel[facing=north]", t1="=cod,tropical_fish,cod", t3="", f1=("barrel[facing=north]", "=string,fishing_rod,string"), f2=("barrel[facing=up]",), f3=("barrel[facing=up]", "barrel[facing=north]"), l="barrel[facing=up]", r="water_cauldron[level=3]"),
    quitutes=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=cod,galetocraft:peixe_na_folha,cod", t3="=baked_potato,bowl,baked_potato", f1=("smoker[facing=north,lit=true]",), f2=("barrel[facing=up]", "potted_fern"), f3=("water_cauldron[level=3]",), l="melon", r="barrel[facing=up]"),
    racao=dict(l="composter[level=6]", f2=("barrel[facing=up]", "potted_fern"), r="big_dripleaf[facing=north]"),
    ferraria=dict(c1="smithing_table", c3="stripped_jungle_log[axis=x]", f1=("stripped_jungle_log[axis=x]", "=jungle_boat,,iron_axe"), f2=("water_cauldron[level=3]",), f3=("jungle_log[axis=y]", "=string,lead,string"), l="stripped_jungle_log[axis=z]", r="barrel[facing=up]"),
    raizes=dict(t1="potted_fern", t3="potted_flowering_azalea_bush", f1=("barrel[facing=up]", "=honey_bottle,honey_bottle,honey_bottle"), f3=("barrel[facing=up]", "potted_blue_orchid"), l="flowering_azalea", r="big_dripleaf[facing=north]"),
    armarinho=dict(c1="brown_wool", c3="white_wool", t1="red_carpet", t3="light_blue_carpet", f1=("yellow_wool", "red_wool"), f3=("white_wool", "brown_wool"), l="bamboo_mosaic", r="bamboo_mosaic"),
    olaria=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=bowl,bowl,bowl", t3="=bowl,stick,bowl", f1=("jungle_log[axis=x]", "stripped_jungle_log[axis=x]"), f2=("crafting_table",), f3=("stripped_jungle_log[axis=x]", "=bowl,,bowl"), l="jungle_log[axis=x]", r="barrel[facing=up]"),
    barbearia=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", poste=(), t1="potted_red_tulip", t3="=pink_petals,shears,poppy", f1=("jungle_planks", "potted_flowering_azalea_bush"), f2=("water_cauldron[level=3]",), f3=("jungle_planks", "potted_orange_tulip"), l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"),
    cordel=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=nautilus_shell,compass,", t3="=paper,map,paper", f1=("bookshelf", "=spyglass,,map"), f2=("lectern[facing=north]",), f3=("bookshelf", "candle[candles=2,lit=false]"), l="note_block", r="barrel[facing=up]", pendura=()),
    garimpo=dict(c1="sand", c3="smooth_sandstone", t1="tube_coral_fan[waterlogged=false]", t3="=nautilus_shell,prismarine_crystals,", f1=("barrel[facing=up]", "=glow_ink_sac,,prismarine_crystals"), f2=("sand",), f3=("barrel[facing=up]", "sea_pickle[pickles=2,waterlogged=false]"), l="barrel[facing=up]", r="water_cauldron[level=1]"),
    botequim=dict(c1="jungle_planks", c3="jungle_planks", t1="=bowl,cocoa_beans,bowl", t3="potted_fern", f1=("barrel[facing=north]", "=cocoa_beans,,cocoa_beans"), f2=("smoker[facing=north,lit=true]",), f3=("barrel[facing=north]", "barrel[facing=north]"), l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"))


def banca_de_folha(e, oficio):
    """A banca da estrada: um telhadinho de folha e, na beira, a canga que serve de sombra e de placa."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    a, b = PANO[oficio]
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.cerca)
        for z in (0, 1, 2, 3):
            p.por(x, 3, z, PALHA.escada("south" if z == 0 else "north" if z == 3 else "east" if x == 0 else "west"))
    for x in (1, 2, 3):
        p.por(x, 3, 0, (a if x == 2 else b) + "_wool").por(x, 3, 3, PALHA.escada("north"))
        p.por(x, 4, 1, PALHA.escada("south")).por(x, 4, 2, PALHA.cheio() if x == 2 else PALHA.escada("north"))
    p.por(1, 4, 0, "%s_carpet" % b).por(3, 4, 0, "%s_carpet" % b).por(2, 4, 0, "%s_carpet" % a)
    p.por(2, 3, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


def lampiao_de_folha(p, e, x, y, z, eixo="x"):
    """O lampião da praça: uma casinha de folha num poste, com uma lanterna de cada lado."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, e.pe).encher((x, y + 1, z), (x, y + 2, z), e.cerca).por(x, y + 3, z, CORDA + "[axis=y]")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, y + 4, z + b, PALHA.cheio() if not a and not b else PALHA.laje("bottom"))
    p.por(x, y + 5, z, PALHA.laje("bottom"))
    for d in (-1, 1):
        p.por(x + d * dx, y + 3, z + d * dz, "jungle_slab[type=top]").por(x + d * dx, y + 2, z + d * dz, e.luz + "[hanging=true]")


def piscina(p, e, x, y, z):
    """A piscina da nascente: a água doce brota junto do mar, e a vila fez um muro baixo de pedra em volta. Quem cuida dela é o comitê das mulheres."""
    roda = aro(3.4)
    for a, b in disco(3.4):
        p.por(x + a, y - 1, z + b, "smooth_sandstone")
        p.por(x + a, y, z + b, PEDRA[0] if (a, b) in roda else "water")
    for a, b in roda:
        if acaso(a, 1, b, 3) < .5:
            p.por(x + a, y + 1, z + b, sortear("cobbled_deepslate_slab[type=bottom]*3|moss_carpet*2|potted_fern|potted_red_tulip", acaso(a, 2, b, 3)))
    p.por(x, y, z - 3, "cobbled_deepslate_stairs[facing=south]").por(x, y + 1, z - 3, "air")
    p.por(x - 1, y + 1, z + 1, "lily_pad").por(x + 1, y + 1, z - 1, "lily_pad")
    p.por(x, y, z + 1, "smooth_basalt").por(x, y + 1, z + 1, "mossy_cobblestone_slab[type=bottom]").por(x + 1, y, z + 1, "smooth_basalt").por(x + 1, y + 1, z + 1, "potted_flowering_azalea_bush")


def porteira(e, calcada=False):
    """A entrada: uma casinha sem parede em cima da rua, onde se descansa antes de chegar, o nome pendurado na viga e coqueiro dos dois lados."""
    T = 7
    p = chao_da_entrada(e, calcada)
    chao = oval(8, T, 3, 3, "x")
    topo = colmo(p, chao, 3, C + 6, 4)
    cumeeira(p, topo, [(x, T) for x in range(5, 12)])
    p.encher((3, C + 6, T), (13, C + 6, T), POSTE + "[axis=x]")
    for d, x in ((-1, 4), (1, 12)):
        for z in (T - 1, T + 1):
            p.encher((x, 0, z), (x, C, z), E.base).encher((x, C + 1, z), (x, C + 4, z), POSTE + "[axis=y]").por(x, C + 5, z, CORDA + "[axis=y]").por(x, C + 6, z, "stripped_jungle_wood")
        p.encher((x, 0, T), (x, C, T), E.base).encher((x + d, 0, T), (x + d, C, T), E.base)
        banco(p, x, C + 1, T, "east" if d < 0 else "west", "jungle")                 # quem chega senta e olha a rua
        for i in (2, 3, 4) if d < 0 else (2, 3, 4):
            if 0 <= x + d * i <= 16:
                p.encher((x + d * i, 0, T), (x + d * i, C, T), E.base).por(x + d * i, C + 1, T, PEDRA[0]).por(x + d * i, C + 2, T, "moss_carpet" if i % 2 else "cobbled_deepslate_slab[type=bottom]")
        p.por(x - 2 * d, C + 5, T + 1, "air")
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T, e.luz + "[hanging=true]")
    coqueiro(p, 2, C + 1, 3, 8, 1), coqueiro(p, 14, C + 1, 11, 9, 2), pua(p, 14, C + 1, 3, 3), fruta_pao(p, 2, C + 1, 12, 2, 4)
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    pedras(p, 4, C + 1, 10, 1), pedras(p, 12, C + 1, 4, 2)
    mata(p, 16, .6)
    return saida_da_entrada(p, e)


E = Estilo(
    id="samoa",
    cores=[Cor("red_terracotta", "bamboo_door", "birch_trapdoor", ("potted_red_tulip", "potted_fern", "potted_flowering_azalea_bush"), "red"),
           Cor("lime_terracotta", "jungle_door", "birch_trapdoor", ("potted_orange_tulip", "potted_blue_orchid", "potted_fern"), "lime"),
           Cor("light_blue_terracotta", "bamboo_door", "birch_trapdoor", ("potted_flowering_azalea_bush", "potted_red_tulip", "potted_allium"), "light_blue"),
           Cor("orange_terracotta", "jungle_door", "birch_trapdoor", ("potted_fern", "potted_dandelion", "potted_red_tulip"), "orange")],
    parede=ESTEIRA,
    telha=PALHA, cumeeira=Telha("spruce"),
    madeira="jungle", esteio=POSTE,
    base=PEDRA[0],
    piso=mistura("bamboo_mosaic*6|bamboo_planks"),
    ladrilho=CORAL,
    muro="cobbled_deepslate", capa="mud_brick", vidro="glass_pane", movel="jungle",
    rua=mistura("smooth_sandstone*6|sandstone*2|sand*2", 4), leito=rua_de_coral,
    pedra=CORAL,
    roda=mistura("packed_mud*6|coarse_dirt"), risco="smooth_sandstone", aro=PEDRA[0],
    praca=_largo,
    jardim="red_tulip*3|orange_tulip*2|fern*3|short_grass*3|wildflowers[flower_amount=3]*2",
    arbusto="flowering_azalea*3|azalea|big_dripleaf[facing=north]*2",
    moita="flowering_azalea*2|big_dripleaf[facing=north]",
    mato="short_grass*5|fern*4|red_tulip|orange_tulip|wildflowers[flower_amount=2]",
    beira="flowering_azalea*2|big_dripleaf[facing=north]*2|fern*4|red_tulip*3|orange_tulip*2|short_grass*3",
    mureta="cobbled_deepslate*3|smooth_basalt*2|mossy_cobblestone",
    sebe="flowering_azalea_leaves[persistent=true]*3|jungle_leaves[persistent=true]*4",
    pe="cobbled_deepslate_wall", guia="cobbled_deepslate*3|mossy_cobblestone*2",
    degrau="smooth_sandstone_stairs", degrau_da_cidade="cobbled_deepslate_stairs", arrimo="cobbled_deepslate", ponte="jungle_planks", estaca=POSTE,
    tambem_rua=("minecraft:cobbled_deepslate", "minecraft:smooth_basalt", "minecraft:bamboo_mosaic", "minecraft:bamboo_planks"),
    arvore=lambda p, x, y, z, s: pua(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: fruta_pao(p, x, y, z, s),
    alta=lambda p, x, y, z, s: coqueiro(p, x, y, z, 8 + s % 2, s),
    parado=canoa_no_gramado, porteira=porteira, fonte=piscina, poste=lampiao_de_folha, barraca=banca_de_folha, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas
def fale_redondo(c):
    """A casa redonda: dá para ver tudo dentro, e quem passa na rua já entra na conversa. Atrás, as esteiras descidas são o quarto."""
    p, y, k = Peca(13, 19, 17), C + 2, E.cores.index(c)
    sala, dorme, topo = fale(p, c, 6, 9, 1, 5, 6, quarto=10, portas=((6, 2),), s=1)
    cumeeira(p, topo, [(6, z) for z in range(7, 12)])
    degraus(p, 5, 7, 2, C + 1, k), trilha(p, 5, 0, 7, 1)
    viga(p, E, 3, 9, y + 3, 7, 6)
    mobiliar(p, E, c, set(dorme), y, [(6, 11)], 2, ("costura", "madeira", "musica", "ervas")[k], None, prateleiras=1)
    viga(p, E, 3, 9, y + 3, 12, 6)
    siapo(p, 4, 5, 8, 7, y, k), tambor(p, 3, y, 7, "z"), p.por(9, y, 7, "barrel[facing=up]").por(9, y + 1, 7, c.flores[0]).por(9, y, 8, c.pano + "_carpet").por(3, y, 8, c.pano + "_carpet")
    # o quintal
    coqueiro(p, 1, C + 1, 15, 12, k), pedras(p, 11, C + 1, 3, k), taro(p, 0, C + 1, 6, k), taro(p, 0, C + 1, 8, k + 1), taro(p, 12, C + 1, 7, k + 2)
    varal(p, E, 8, C + 1, 16, 4, (c.pano, "white"), "x")
    banco(p, 2, C + 1, 1, "north", "jungle"), lampiao(p, E, 10, C + 1, 1), p.por(1, C + 1, 1, c.flores[1])
    mata(p, 3)
    p.marcar("ponto", 6, C + 1, 1).marcar("ponto", 4, y, 6).marcar("quintal", 6, C + 1, 16)
    return p.fechar()


def casa_comprida(c):
    """A casa comprida: o telhado parece uma canoa virada. A frente recebe a visita; no fundo, com a esteira descida, dorme a família."""
    p, y, k = Peca(13, 20, 21), C + 2, E.cores.index(c)
    sala, dorme, topo = fale(p, c, 6, 11, 3, 5, 6, quarto=13, portas=((6, 4),), s=2, baixa=.35)
    cumeeira(p, topo, [(6, z) for z in range(7, 16)])
    degraus(p, 5, 7, 2, C + 1, k), trilha(p, 5, 0, 7, 1)
    for z in (7, 10, 15):
        viga(p, E, 3, 9, y + 3, z, 6)
    mobiliar(p, E, c, set(dorme), y, [(6, 14)], 4, ("madeira", "costura", "ervas", "pao")[k], None, prateleiras=1)
    # a sala: o pano de casca no meio, a bandeja, o tambor e as almofadas de quem ouve história
    siapo(p, 4, 6, 8, 10, y, k)
    tambor(p, 3, y, 8, "z"), p.por(3, y, 10, "barrel[facing=up]").por(3, y + 1, 10, c.flores[0]).por(9, y, 10, "loom[facing=west]")
    comer_no_chao(p, E, 9, y, 8, "candle[candles=2,lit=false]", (c.pano, "white"))
    for x, z in ((3, 7), (9, 7), (3, 11), (9, 11)):
        p.por(x, y, z, c.pano + "_carpet")
    # o quintal
    coqueiro(p, 11, C + 1, 20, 13, k), pedras(p, 1, C + 1, 3, k), taro(p, 0, C + 1, 9, k), taro(p, 12, C + 1, 7, k + 1), taro(p, 12, C + 1, 9, k), taro(p, 0, C + 1, 14, 2)
    varal(p, E, 2, C + 1, 20, 5, (c.pano, "white", c.pano), "x")
    banco(p, 3, C + 1, 1, "north", "jungle"), banco(p, 9, C + 1, 1, "north", "jungle"), lampiao(p, E, 2, C + 1, 1), lampiao(p, E, 10, C + 1, 1)
    mata(p, 5)
    p.marcar("ponto", 6, C + 1, 1).marcar("ponto", 4, y, 7).marcar("ponto", 8, y, 7).marcar("quintal", 7, C + 1, 20)
    return p.fechar()


def telhadinho(p, x0, z0, x1, z1, y, eixo="x"):
    """O telhado de duas águas da cozinha, com a beira passando um passo. y: o primeiro ar em cima dos postes. Devolve a altura livre em cima da cumeeira."""
    vao = (z1 - z0 if eixo == "x" else x1 - x0) + 2
    assert vao % 2 == 0, "o vão não tem meio para a cumeeira"
    n = vao // 2
    t = Telhado(E, PALHA, Telha("spruce"))
    topo = t.duas_aguas(x0 - 1, x1 + 1, z0 - 1, z1 + 1, y - 1, ("bt" * n)[-n:], ("bt" * n)[-n:], eixo)
    t.por(p, [])
    return topo + 1


def casa_do_umu(c):
    """Duas casinhas: a de dormir, de esteira descida, e a de cozinhar, só telhado, com o forno de pedra quente em cima do chão. No domingo, a fumaça acorda a rua."""
    p, k = Peca(15, 15, 17), E.cores.index(c)
    casinha(p, c, 4, 6, 3, 0, k, "costura")
    trilha(p, 3, 0, 5, 0), trilha(p, 6, 0, 8, 9), p.encher((6, C, 1), (6, C, 2), CORAL)
    # a casa de cozinhar
    y = C + 1
    for x in range(7, 14):
        for z in range(9, 16):
            p.por(x, C, z, PEDRA[k] if x in (7, 13) or z in (9, 15) else "packed_mud")
    for x in (7, 13):
        for z in (9, 12, 15):
            p.encher((x, y, z), (x, y + 1, z), "jungle_fence").por(x, y + 2, z, "mangrove_fence")
    for z in (9, 15):
        p.encher((7, y + 3, z), (13, y + 3, z), POSTE + "[axis=x]")
    telhadinho(p, 7, 9, 13, 15, y + 4)
    p.encher((8, y + 3, 12), (12, y + 3, 12), POSTE + "[axis=x]"), luz(p, 8, y + 3, 12), luz(p, 12, y + 3, 12)
    umu(p, 10, y, 12)
    mesa(p, E, 12, y, 14, "candle[candles=2,lit=false]")
    p.por(11, y, 14, "barrel[facing=up]").por(11, y + 1, 14, c.flores[0]).por(8, y, 14, "water_cauldron[level=3]").por(9, y, 14, "crafting_table").por(8, y, 10, "jungle_log[axis=z]").por(12, y, 10, "barrel[facing=up]")
    banco(p, 9, y, 10, "south", "jungle"), banco(p, 11, y, 10, "south", "jungle")
    # o quintal: taro, lenha e a árvore de fruta-pão
    fruta_pao(p, 12, y, 3, k, 5), banco(p, 11, y, 2, "north", "jungle"), banco(p, 13, y, 2, "north", "jungle")
    for x, z in ((1, 12), (3, 12), (5, 12), (1, 14), (3, 14), (5, 14)):
        p.por(x, C, z, "mud").por(x + 1, C, z, "mud"), taro(p, x, y, z, k)
    lenha(p, 1, 16, 5, 16, y, 1, "jungle_log", "x"), lampiao(p, E, 9, y, 1)
    mata(p, 7)
    p.marcar("ponto", 9, y, 3).marcar("ponto", 10, y, 8).marcar("ponto", 10, y, 14).marcar("quintal", 6, y, 15)
    return p.fechar()


def galpao_da_canoa(c):
    """A casa da canoa: comprida, de frente aberta para a rua, com o casco novo no meio. Quem faz canoa dorme atrás dela, para ouvir se a maré subir."""
    p, y, k = Peca(13, 20, 21), C + 1, E.cores.index(c)
    sala, dorme, topo = fale(p, c, 6, 11, 4, 5, 6, quarto=14, portas=((8, 3),), y=y, reta=True, vao=4, s=4, baixa=.15)
    cumeeira(p, topo, [(6, z) for z in range(7, 16)])
    for x in (2, 10):                                                           # a boca do galpão
        p.encher((x, y, 7), (x, y + 1, 7), POSTE + "[axis=y]").por(x, y + 2, 7, CORDA + "[axis=y]")   # a boca pede poste grosso
    for x in range(3, 10):
        p.por(x, y + 3, 7, "air")
    for z in (9, 12):
        viga(p, E, 3, 9, y + 3, z, 6)
    viga(p, E, 3, 9, y + 3, 17, 6)
    mobiliar(p, E, c, set(dorme), y, [(8, 15)], 3, "madeira", None, prateleiras=1)
    # o casco em cima dos rolos, com a proa para a rua
    for z in (4, 8, 12):
        p.encher((3, y, z), (5, y, z), TORA + "[axis=x]")
    for z in range(3, 13):
        meio = 3 < z < 12
        p.por(4, y + 1, z, "jungle_slab[type=bottom]" if meio else "jungle_stairs[facing=%s,half=top]" % ("south" if z == 3 else "north"))
        if meio:
            p.por(3, y + 1, z, "jungle_trapdoor[facing=west,half=bottom,open=true]").por(5, y + 1, z, "jungle_trapdoor[facing=east,half=bottom,open=true]")
        elif z == 3 or z == 12:
            p.por(4, y + 2, z, "stripped_mangrove_log[axis=z]" if z == 3 else "jungle_slab[type=bottom]")
    servico(p, "obra", 3, y, 8), servico(p, "obra", 3, y, 4), servico(p, "obra", 5, y, 12)
    # o balancim, a enxó e a corda de coco
    p.encher((9, y, 9), (9, y, 11), POSTE + "[axis=z]").por(9, y, 13, "crafting_table").por(9, y + 1, 13, "candle[candles=2,lit=false]")
    p.por(3, y, 13, "barrel[facing=up]").por(4, y, 13, "barrel[facing=up]").por(3, y + 1, 13, c.flores[0])
    # a frente, de areia, e os lados
    for x in range(1, 12):
        for z in range(0, 7):
            if p.ver(x, C, z) is None and (x - 6) ** 2 / 34 + (z - 3) ** 2 / 14 < 1.05:
                p.por(x, C, z, CORAL if acaso(x, 0, z, 6) < .85 else "sand")
    seca_peixe(p, 0, y, 9, 5, "z"), servico(p, "pesca", 0, y + 1, 10), servico(p, "pesca", 0, y + 1, 11)
    coqueiro(p, 11, y, 4, 13, k), taro(p, 12, y, 10, k), taro(p, 12, y, 12, k + 1), pedras(p, 1, y, 1, k), p.por(1, y, 4, "barrel[facing=up]"), lampiao(p, E, 9, y, 1)
    banco(p, 1, y, 6, "north", "jungle"), lenha(p, 0, 16, 0, 19, y, 1, "jungle_log", "z")
    mata(p, 9)
    p.marcar("ponto", 7, y, 1).marcar("ponto", 7, y, 5).marcar("ponto", 7, y, 11).marcar("quintal", 8, y, 20)
    return p.fechar()


# ------------------------------------------------------------------ as grandes
def fale_tele(c):
    """A casa grande da vila, redonda, de telhado mais alto que os coqueiros novos. Aqui se resolve tudo: a festa, a briga e quem fica com o último peixe."""
    p, y, k = Peca(17, 22, 18), C + 3, E.cores.index(c)
    sala, dorme, topo = fale(p, c, 8, 10, 0, 7, 9, quarto=13, portas=((5, 2), (11, 2)), y=y, vao=2, s=6, baixa=.2)
    cumeeira(p, topo, [(x, 10) for x in range(6, 11)])
    for z, h in ((2, C + 2), (1, C + 1)):                                       # dois degraus, da largura da frente
        degraus(p, 6, 10, z, h, k)
    p.encher((6, C + 1, 3), (10, C + 1, 3), PEDRA[k]), trilha(p, 6, 0, 10, 0)
    # os três postes do meio, onde a casa começa a ser feita, e as travessas amarradas
    for x in (6, 10):
        p.encher((x, y, 9), (x, y + 8, 9), POSTE + "[axis=y]").por(x, y + 2, 9, CORDA + "[axis=y]").por(x, y + 5, 9, CORDA + "[axis=y]")
    for h in (3, 6):
        p.encher((3 if h == 3 else 5, y + h, 9), (13 if h == 3 else 11, y + h, 9), POSTE + "[axis=x]")
    for x in (4, 8, 12):
        luz(p, x, y + 3, 9)
    viga(p, E, 4, 12, y + 3, 15, 6, 10)
    mobiliar(p, E, c, set(dorme), y, [(5, 14), (11, 14)], 4, "costura", None, prateleiras=1)
    # a roda da conversa: cada um encostado no seu poste, o pano de casca no meio e o tambor que chama
    siapo(p, 7, 7, 9, 11, y, k)
    for x, z in ((4, 7), (12, 7), (3, 9), (13, 9), (4, 11), (12, 11)):
        p.por(x, y, z, (c.pano if (x + z) % 4 == 3 else "white") + "_carpet")
    tambor(p, 5, y, 6, "z"), p.por(11, y, 6, "barrel[facing=up]").por(11, y + 1, 6, c.flores[0]).por(3, y, 11, "barrel[facing=up]").por(13, y, 11, "barrel[facing=up]").por(13, y + 1, 11, c.flores[1])
    # por fora
    for x in (3, 13):
        banco(p, x, C + 1, 1, "north", "jungle")
    lampiao(p, E, 1, C + 1, 2), lampiao(p, E, 15, C + 1, 2), taro(p, 0, C + 1, 5, k), taro(p, 16, C + 1, 6, k + 1), pedras(p, 0, C + 1, 15, k), pedras(p, 15, C + 1, 16, k + 1)
    mata(p, 11)
    p.marcar("ponto", 8, C + 1, 0).marcar("ponto", 5, y, 8).marcar("ponto", 11, y, 8).marcar("ponto", 8, y, 6)
    return p.fechar()


def casinha(p, c, cx, cz, gente, porta_, k, quem, y=C + 2):
    """Uma casa pequena de dormir, redonda, com a esteira descida em volta."""
    chao, dentro = oval(cx, cz, 0, 4), oval(cx, cz, 0, 3)
    roda = anel(dentro)
    for x, z in chao:
        p.encher((x, 0, z), (x, y - 1, z), PEDRA[k])
    for x, z in dentro:
        p.encher((x, y, z), (x, y + 7, z), "air").por(x, y - 1, z, E.piso)
    topo = colmo(p, chao, 4, y + 3, 5)
    cumeeira(p, topo, [(cx, z) for z in range(cz - 1, cz + 2)])
    for x, z in roda:
        p.por(x, y + 3, z, "stripped_jungle_wood").encher((x, y, z), (x, y + 2, z), ESTEIRA)
    for fila in dois_lados(roda, cx, cz):
        for i, (x, z) in enumerate(fila):
            if i % 2 == 0:
                p.encher((x, y, z), (x, y + 1, z), POSTE + "[axis=y]").por(x, y + 2, z, CORDA + "[axis=y]")
    porta(p, cx, y, cz - 3, "north", c.porta)
    if gente is not None:
        capacho(p, cx, y, cz - 4, "north", gente, porta_)
    for x, lado in ((cx - 3, "west"), (cx + 3, "east")):                        # uma esteira de cada lado fica erguida
        persiana(p, x, y + 1, cz, lado)
    mobiliar(p, E, c, {q for q in dentro if q not in roda}, y, [(cx, cz - 2)], 2, quem, None, prateleiras=1)
    viga(p, E, cx - 2, cx + 2, y + 3, cz, cx)
    degraus(p, cx - 1, cx + 1, cz - 5, C + 1, k)
    return topo


def cozinha(p, x0, z0, x1, z1, k, y=C + 1):
    """A casa de cozinhar: quatro postes, telhado e fumaça."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.por(x, C, z, PEDRA[k] if x in (x0, x1) or z in (z0, z1) else "packed_mud")
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + 1, z), "jungle_fence").por(x, y + 2, z, "mangrove_fence")
    for z in (z0, z1):
        p.encher((x0, y + 3, z), (x1, y + 3, z), POSTE + "[axis=x]")
    telhadinho(p, x0, z0, x1, z1, y + 4)
    m = (z0 + z1) // 2
    p.encher((x0, y + 3, m), (x1, y + 3, m), POSTE + "[axis=x]"), luz(p, x0 + 1, y + 3, m), luz(p, x1 - 1, y + 3, m)


def patio_da_familia(c):
    """O pátio de uma família só: duas casas de dormir na frente e, no fundo, a cozinha de todos. Irmão mora do lado de irmão, e ninguém come sozinho."""
    p, y, k = Peca(19, 15, 17), C + 1, E.cores.index(c)
    outra = E.cores[(k + 1) % 4]
    casinha(p, c, 4, 6, 2, 0, k, "costura"), casinha(p, outra, 14, 6, 2, 1, k, "madeira")
    trilha(p, 3, 0, 5, 0), trilha(p, 13, 0, 15, 0), trilha(p, 8, 0, 10, 10), trilha(p, 6, 0, 7, 1), trilha(p, 11, 0, 12, 1)
    cozinha(p, 6, 11, 13, 15, k)
    umu(p, 9, y, 13)
    mesa(p, E, 12, y, 14, "candle[candles=2,lit=false]"), p.por(11, y, 14, "barrel[facing=up]").por(7, y, 14, "water_cauldron[level=3]").por(12, y, 12, "jungle_log[axis=x]")
    # taro de um lado, varal do outro
    for x, z in ((1, 13), (3, 13), (1, 15), (3, 15)):
        p.encher((x, C, z), (x + 1, C, z), "mud"), taro(p, x, y, z, k)
    varal(p, E, 14, y, 16, 5, (c.pano, outra.pano, "white"), "x"), p.por(16, y, 13, "composter[level=5]").por(17, y, 13, "barrel[facing=up]").por(17, y + 1, 13, c.flores[0])
    banco(p, 7, y, 9, "east", "jungle"), banco(p, 11, y, 9, "west", "jungle"), lampiao(p, E, 11, y, 2), lampiao(p, E, 7, y, 2), pua(p, 9, y, 6, k, 4)
    mata(p, 13)
    p.marcar("ponto", 9, y, 2).marcar("ponto", 9, y, 9).marcar("ponto", 11, y, 11).marcar("quintal", 5, y, 14).marcar("quintal", 14, y, 14)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a canoa dupla
def casco_da_alia(p, x0, x1, z, y, k):
    """Um casco comprido e fino, de tábua amarrada, com as duas pontas afinando para cima. Três de largura. Devolve a altura da borda."""
    for x in range(x0, x1 + 1):
        q = min(x - x0, x1 - x)
        dentro = "east" if x - x0 < x1 - x else "west"
        if q < 3:                                                               # a proa, de um bloco de largura
            de, ate = ((3, 4), (2, 3), (1, 2))[q]
            p.encher((x, y + de, z), (x, y + ate, z), "dark_oak_planks").por(x, y + de, z, "dark_oak_stairs[facing=%s,half=top]" % dentro)
            p.por(x, y + ate + 1, z, "mangrove_slab[type=bottom]" if q else "mangrove_stairs[facing=%s]" % dentro)
            continue
        p.por(x, y, z, "dark_oak_planks")
        for m, lado in ((-1, "south"), (1, "north")):
            p.por(x, y, z + m, "dark_oak_stairs[facing=%s,half=top]" % lado).por(x, y + 1, z + m, "dark_oak_planks").por(x, y + 2, z + m, "jungle_planks")
            p.por(x, y + 3, z + m, "mangrove_slab[type=bottom]")
        p.por(x, y + 2, z, "jungle_slab[type=bottom]" if q > 3 else "jungle_planks")
    return y + 3


def vela_de_esteira(p, xa, ya, z, ponta, retranca, c, cava=2.6):
    """A vela em bico: duas varas nascem juntas na proa, uma sobe e a outra vai para trás, e a beira solta é cavada. É esteira de pandano, costurada em tiras."""
    (xb, yb), (xc, yc) = ponta, retranca
    vara = lambda y: xa + (y - ya) * (xb - xa) / (yb - ya)
    baixo = lambda x: ya + (x - xa) * (yc - ya) / (xc - xa)

    def solta(y):                                                               # até onde vai o pano nesta altura
        v = (y - yc) / (yb - yc)
        return xc + v * (xb - xc) - cava * math.sin(math.pi * v)
    pano = {(x, y) for y in range(ya, yb + 1) for x in range(round(vara(y)), xc + 1) if y >= round(baixo(x)) and (y <= yc or x <= round(solta(y)))}
    varas = {(round(vara(y)), y) for y in range(ya, yb + 1)} | {(x, round(baixo(x))) for x in range(xa, xc + 1)}
    for x, y in pano:
        if (x, y) in varas:
            p.por(x, y, z, "stripped_mangrove_wood")
            continue
        beira = any((x + a, y + b) not in pano for a, b in ((1, 0), (0, 1)))
        miolo = all((x + a, y + b) in pano and (x + a, y + b) not in varas for a in (-1, 0, 1) for b in (-1, 0, 1))
        p.por(x, y, z - miolo, c.pano + "_wool" if beira else "bamboo_planks" if int(x - vara(y)) % 4 == 3 else ESTEIRA)     # o meio estufa com o vento
    return p


def alia(c):
    """A canoa dupla em tamanho de verdade, em cima de rolos de coqueiro: dois cascos de tábua amarrada, o convés, a casinha e uma vela só, enorme, de esteira.

    Nela a galinha, o taro e a fruta-pão atravessaram o mar. A casinha é da navegadora, que sabe o nome de cada estrela.
    """
    p, y, k = Peca(21, 29, 19), C + 1, E.cores.index(c)
    # a areia e a beira da lagoa, atrás
    agua = {(x, z) for x in range(1, 20) for z in range(14, 18) if (x - 3) ** 2 / 60 + (z - 18.8) ** 2 / 14 < 1}
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 10) / 10.8, (z - 9) / 9.9) < 1 and (x, z) not in agua:
                p.por(x, C, z, sortear("sand*7|smooth_sandstone*2|sandstone", acaso(x // 2, 0, z // 2, 3)))
    canal(p, agua, C, "sand")
    for x in (3, 7, 11, 15):                                                    # os rolos
        p.encher((x, y, 4), (x, y, 12), TORA + "[axis=z]")
    borda = casco_da_alia(p, 1, 19, 5, y + 1, k)
    casco_da_alia(p, 1, 19, 11, y + 1, k)
    # as travessas e o convés
    for x in (5, 9, 13, 16):
        p.encher((x, borda, 4), (x, borda, 12), POSTE + "[axis=z]")
    for x in range(4, 18):
        for z in range(4, 13):
            if p.ver(x, borda + 1, z) is None:
                p.por(x, borda + 1, z, "bamboo_planks" if z % 3 else "jungle_planks")
    d = borda + 2                                                               # os pés de quem está no convés
    for x in (5, 9, 13, 16):
        for z in (4, 12):
            p.por(x, borda + 1, z, CORDA + "[axis=z]")
    # a casinha da navegadora
    p.encher((12, d, 9), (16, d + 1, 12), ESTEIRA).encher((13, d, 10), (15, d + 1, 11), "air")
    p.por(14, d, 9, "air").por(14, d + 1, 9, "air")
    for x, z in ((12, 9), (16, 9), (12, 12), (16, 12)):
        p.encher((x, d, z), (x, d + 1, z), POSTE + "[axis=y]")
    p.encher((14, d + 2, 9), (14, d + 2, 9), POSTE + "[axis=x]")
    for x in range(11, 18):
        for z, h, b in ((8, 2, PALHA.escada("south")), (9, 3, PALHA.escada("south")), (10, 3, PALHA.cheio()), (11, 3, PALHA.cheio()), (12, 3, PALHA.escada("north")), (13, 2, PALHA.escada("north"))):
            p.por(x, d + h, z, b)
        for z in (9, 12):
            p.por(x, d + 2, z, POSTE + "[axis=x]") if x in range(12, 17) else None
        p.por(x, d + 4, 10, PALHA.laje("bottom")).por(x, d + 4, 11, PALHA.laje("bottom"))
    p.encher((13, d + 2, 10), (15, d + 2, 11), "air"), luz(p, 14, d + 3, 10)
    p.por(13, d, 11, c.pano + "_bed[facing=east,part=foot]").por(14, d, 11, c.pano + "_bed[facing=east,part=head]").por(15, d, 11, "barrel[facing=up]").por(15, d + 1, 11, "candle[candles=2,lit=false]")
    # o mastro, a vara, a retranca e a vela
    p.encher((8, borda + 1, 8), (8, C + 19, 8), POSTE + "[axis=y]").por(8, C + 20, 8, CORDA + "[axis=y]")
    vela_de_esteira(p, 3, d + 1, 7, (9, C + 25), (18, d + 9), c)
    p.encher((3, borda + 1, 7), (3, d, 7), POSTE + "[axis=y]")
    # a carga da viagem: taro, coco, água e o cesto da galinha
    p.por(5, d, 10, "composter[level=6]").por(5, d, 11, "barrel[facing=up]").por(6, d, 11, "barrel[facing=up]").por(5, d + 1, 11, "potted_fern").por(10, d, 11, "hay_block[axis=x]").por(10, d, 5, "barrel[facing=up]").por(15, d, 5, "barrel[facing=up]").por(15, d + 1, 5, c.flores[0])
    # quem trabalha: a tábua, a enxó, a corda de coco e a escada de bordo
    lenha(p, 1, 2, 4, 2, y, 1, "jungle_log", "x"), p.encher((15, y, 2), (18, y, 2), "jungle_planks").encher((16, y + 1, 2), (18, y + 1, 2), "jungle_slab[type=bottom]")
    p.por(6, y, 2, "crafting_table").por(13, y, 2, "barrel[facing=up]").por(13, y + 1, 2, "candle[candles=2,lit=false]").por(19, y, 3, "stripped_mangrove_log[axis=x]")
    for x in (4, 8, 12, 16):
        servico(p, "obra", x, y + 1, 4)
    for x, z in ((3, 15), (4, 15), (5, 16)):
        servico(p, "pesca", x, C, z) if (x, z) in agua else None
    banco(p, 7, y, 1, "south", "jungle"), banco(p, 8, y, 1, "south", "jungle"), banco(p, 12, y, 1, "south", "jungle")
    ladrilho(p, 10, C, 2, 2)
    lampiao(p, E, 5, y, 0), lampiao(p, E, 14, y, 0), pedras(p, 18, y, 15, 2), pedras(p, 1, y, 13, 3), taro(p, 20, y, 12, 1), taro(p, 19, y, 16, 2)
    mata(p, 9)
    p.marcar("ponto", 10, y, 1).marcar("ponto", 9, y, 3).marcar("ponto", 14, y, 3)
    return p.fechar()


# ------------------------------------------------------------------ terreiro, verdes, cura e pracinha
def terreiro_dos_coqueiros(c):
    """O terreiro: a roda de areia, tronco de coqueiro em volta para sentar e a casinha do poleiro, igual às casas de gente, só que menor."""
    p, y, k = Peca(15, 15, 15), C + 1, E.cores.index(c)
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 6)
            if d < 4.4 or abs(x - 7) <= 1 and z < 6:
                p.por(x, C, z, E.roda if d < 3.6 else E.aro if d < 4.4 else CORAL)
    for x, z, eixo in ((2, 4, "z"), (2, 5, "z"), (2, 7, "z"), (12, 4, "z"), (12, 5, "z"), (12, 7, "z")):   # os troncos de sentar
        banco(p, x, y, z, "east" if x < 7 else "west", "jungle")
    for x, z in ((2, 6), (12, 6), (2, 3), (12, 3)):
        p.por(x, y, z, TORA + "[axis=z]")
    # a casa do poleiro
    chao, dentro = oval(7, 12, 1, 2, "x"), oval(7, 12, 1, 1, "x")
    for x, z in chao:
        p.encher((x, 0, z), (x, C, z), PEDRA[k])
    topo = colmo(p, chao, 2, y + 3, 3)
    cumeeira(p, topo, [(6, 12), (7, 12), (8, 12)])
    for x, z in ((5, 11), (9, 11), (5, 13), (9, 13)):
        p.encher((x, y, z), (x, y + 1, z), "jungle_fence").por(x, y + 2, z, "mangrove_fence")
    for x in (6, 7, 8):
        p.encher((x, y, 13), (x, y + 2, 13), ESTEIRA)
    poleiro(p, E, 7, y, 12, "north", 2)
    # comida, água e sombra
    p.por(3, y, 11, "composter[level=6]").por(3, y, 12, "barrel[facing=up]").por(11, y, 11, "water_cauldron[level=3]").por(11, y, 12, "hay_block[axis=x]").por(3, y + 1, 12, c.flores[0])
    coqueiro(p, 1, y, 13, 9, k), pua(p, 13, y, 13, k), taro(p, 13, y, 1, k), taro(p, 1, y, 1, k + 1), pedras(p, 1, y, 9, k), pedras(p, 12, y, 9, k + 1)
    lampiao(p, E, 4, y, 1), lampiao(p, E, 10, y, 1)
    mata(p, 11)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 5)
    return p.fechar()


def taro_alagado(c):
    """O taro de folha larga, com o pé na água que corre de um canteiro para o outro. Caiu a chuva, a folha vira guarda-chuva."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(1, 14):
        for z in range(3, 14):
            canteiro_, vala = z % 3 != 2, x in (1, 13)
            p.por(x, C, z, "mud" if canteiro_ and not vala else "smooth_sandstone" if vala else "mud")
    valas = {(x, z) for z in (5, 8, 11) for x in range(2, 13) if x != 7}
    canal(p, valas, C, "mud")
    for z in (3, 4, 6, 7, 9, 10, 12, 13):
        for x in range(2, 13):
            if x != 7 and acaso(x, 0, z, 5) < .74:
                taro(p, x, y, z, 3, .45)
    for z in range(0, 14):                                                      # o caminho do meio
        p.por(7, C, z, CORAL)
    p.encher((6, C, 0), (8, C, 2), CORAL)
    for z in (5, 8, 11):
        servico(p, "pesca", 6, C, z)
    # quem planta descansa aqui
    banco(p, 3, y, 1, "north", "jungle"), banco(p, 4, y, 1, "north", "jungle"), p.por(2, y, 1, "composter[level=6]").por(5, y, 1, "barrel[facing=up]").por(5, y + 1, 1, c.flores[0])
    pua(p, 12, y, 1, 2), lampiao(p, E, 10, y, 1), pedras(p, 0, y, 9, 1), pedras(p, 14, y, 5, 2)
    p.por(14, y, 2, "barrel[facing=up]")
    mata(p, 17)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 8, y, 2).marcar("ponto", 7, y, 6).marcar("ponto", 7, y, 13)
    return p.fechar()


def quintal_do_koko(c):
    """Fruta-pão, cacau e coco no mesmo quintal. O cacau seca no estrado: torrado e pilado, vira o koko do café da manhã."""
    p, y = Peca(15, 15, 15), C + 1
    trilha(p, 6, 0, 8, 14), trilha(p, 2, 7, 12, 8)
    fruta_pao(p, 3, y, 11, 1, 6), coqueiro(p, 12, y, 12, 10, 2)
    for i, (x, z) in enumerate(((3, 4), (11, 3), (13, 10), (1, 9))):              # longe de z = 5 e 6: é onde a peça da cidade se reparte
        cacaueiro(p, x, y, z, i, 3)
    # o estrado de secar
    for x in (9, 10, 11):
        for z in (9, 10):
            p.por(x, y, z, "jungle_slab[type=top]").por(x, y + 1, z, "brown_carpet")
    p.por(9, y, 11, "composter[level=7]").por(5, y, 4, "barrel[facing=up]").por(5, y + 1, 4, c.flores[0]).por(5, y, 13, "barrel[facing=up]")
    banco(p, 5, y, 9, "east", "jungle"), banco(p, 5, y, 10, "east", "jungle"), banco(p, 9, y, 5, "west", "jungle")
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 13), pedras(p, 13, y, 1, 1), pedras(p, 1, y, 13, 2)
    mata(p, 19, .4)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 6, y, 7).marcar("ponto", 8, y, 12)
    return p.fechar()


def casa_do_oleo(c):
    """A casa do óleo de coco: o coco ralado cozinha devagar com flor de pua, e o cheiro chega antes da casa. Serve para o cabelo, a pele e o galeto resfriado."""
    p, y, k = Peca(13, 16, 16), C + 2, E.cores.index(c)
    sala, dorme, topo = fale(p, c, 6, 9, 0, 5, 6, quarto=10, portas=((7, 0),), s=8, vao=2)
    cumeeira(p, topo, [(6, z) for z in (8, 9, 10)])
    degraus(p, 5, 7, 3, C + 1, k), trilha(p, 5, 0, 7, 2)
    viga(p, E, 3, 9, y + 3, 8, 4, 8)
    mobiliar(p, E, c, set(dorme), y, [(7, 11)], 1, "ervas", None, prateleiras=1)
    # o balcão, com as garrafinhas e as folhas penduradas
    banca(p, "benzedeira", 5, y, 7)
    p.por(4, y, 7, "jungle_planks").por(4, y + 1, 7, "potted_flowering_azalea_bush")
    prateleira(p, E, 4, y + 1, 9, "north", "honey_bottle", "bowl", "honey_bottle"), p.encher((4, y, 10), (4, y + 1, 10), ESTEIRA)
    p.por(8, y, 9, c.pano + "_carpet").por(8, y, 7, c.pano + "_carpet").por(9, y, 8, "barrel[facing=up]").por(9, y + 1, 8, c.flores[0])
    # o tacho, a prensa e o coco
    y = C + 1
    p.por(11, y, 3, "campfire[lit=true,signal_fire=false,facing=north]").por(11, y + 1, 3, "cauldron").por(12, y, 3, "smooth_basalt").por(11, y, 4, "barrel[facing=up]").por(12, y, 5, "composter[level=5]")
    pua(p, 1, y, 3, k), coqueiro(p, 1, y, 14, 11, k), banco(p, 3, y, 1, "north", "jungle"), banco(p, 9, y, 1, "north", "jungle"), lampiao(p, E, 10, y, 1), taro(p, 12, y, 10, k), pedras(p, 11, y, 14, k)
    mata(p, 14)
    p.marcar("ponto", 6, y, 1).marcar("ponto", 7, C + 2, 6)
    return p.fechar()


def campo_de_kilikiti(c):
    """O campo de kilikiti, o críquete de Samoa: joga a vila inteira, e o time que está de fora canta. A bola some no taro de vez em quando."""
    p, y = Peca(17, 13, 17), C + 1
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - 8, z - 8)
            if d < 7.6:
                p.por(x, C, z, "moss_block" if d < 6.6 and (x + z) % 4 < 2 else "grass_block")
            if 7 <= x <= 9 and 3 <= z <= 13:
                p.por(x, C, z, CORAL if x != 8 else ESTEIRA)
    for z, d in ((3, 1), (13, -1)):                                             # as varetas e o bastão
        for x in (7, 8, 9):
            p.por(x, y, z, "bamboo_fence")
        p.por(6, y, z + d, "stripped_jungle_log[axis=x]")
    # quem espera a vez, e o tambor da torcida
    for x, z, lado in ((1, 6, "east"), (1, 7, "east"), (1, 9, "east"), (15, 7, "west"), (15, 9, "west"), (15, 10, "west"), (6, 15, "north"), (10, 15, "north")):
        banco(p, x, y, z, lado, "jungle")
    tambor(p, 1, y, 8, "z"), p.por(15, y, 8, "barrel[facing=up]").por(15, y + 1, 8, c.flores[0]).por(1, y, 10, "water_cauldron[level=3]")
    fruta_pao(p, 2, y, 13, 2, 5), coqueiro(p, 14, y, 14, 9, 1), pua(p, 14, y, 3, 1)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    taro(p, 2, y, 3, 1), taro(p, 3, y, 2, 2), pedras(p, 1, y, 2, 1)
    p.encher((7, C, 0), (9, C, 1), CORAL)
    mata(p, 15, .25)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 6, y, 5).marcar("ponto", 10, y, 11).marcar("ponto", 8, y, 2)
    return p.fechar()


# ------------------------------------------------------------------ as plantas da Prancheta: sem capacho, banca nem poleiro
def fale_da_praia(c):
    """O fale da praia: chão de esteira, telhado de folha e o vento por dentro. Cabe a cama, a visita e o barulho do mar."""
    p, y, k = Peca(9, 14, 11), C + 2, E.cores.index(c)
    sala, _, topo = fale(p, c, 4, 6, 0, 4, 4, s=3, baixa=.3)
    cumeeira(p, topo, [(4, 5), (4, 6), (4, 7)])
    degraus(p, 3, 5, 1, C + 1, k), p.encher((3, C, 0), (5, C, 0), CORAL)
    cama(p, 3, y, 7, "south", c.pano), p.por(5, y, 8, "chest[facing=north]").por(6, y, 6, "crafting_table").por(2, y, 6, "barrel[facing=up]").por(2, y + 1, 6, c.flores[0]).por(4, y, 5, c.pano + "_carpet")
    p.encher((2, y + 3, 6), (6, y + 3, 6), POSTE + "[axis=x]").por(4, y + 2, 6, "lantern[hanging=true]")
    return p


def abrigo_da_canoa(c):
    """O abrigo da canoa: quatro postes, telhado e uma canoa de um tronco só esperando a maré."""
    p, y, k = Peca(9, 10, 13), C + 1, E.cores.index(c)
    for z in (2, 6, 10):
        for x in (1, 7):
            p.encher((x, 0, z), (x, C, z), PEDRA[k]).encher((x, y, z), (x, y + 1, z), "jungle_fence").por(x, y + 2, z, "mangrove_fence")
        p.encher((1, y + 3, z), (7, y + 3, z), POSTE + "[axis=x]")
    for x in range(1, 8):
        for z in range(1, 12):
            p.por(x, C, z, CORAL)
    telhadinho(p, 1, 2, 7, 10, y + 4, "z")
    for z in (4, 8):
        p.encher((3, y, z), (5, y, z), TORA + "[axis=x]")
    for z in range(3, 10):
        meio = 3 < z < 9
        p.por(4, y + 1, z, "jungle_slab[type=bottom]" if meio else "jungle_stairs[facing=%s,half=top]" % ("south" if z == 3 else "north"))
        if meio:
            p.por(3, y + 1, z, "jungle_trapdoor[facing=west,half=bottom,open=true]").por(5, y + 1, z, "jungle_trapdoor[facing=east,half=bottom,open=true]")
    p.por(6, y, 9, "barrel[facing=up]").por(2, y, 9, "crafting_table")
    for z in (6,):
        p.por(4, y + 2, z, "lantern[hanging=true]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:beach",)
CASAS = dict(fale_redondo=fale_redondo, casa_comprida=casa_comprida, casa_do_umu=casa_do_umu, galpao_da_canoa=galpao_da_canoa)
GRANDES = dict(fale_tele=fale_tele, patio_da_familia=patio_da_familia)
MARCO = alia
TERREIRO = terreiro_dos_coqueiros
VERDES = dict(taro_alagado=taro_alagado, quintal_do_koko=quintal_do_koko)
BENZEDEIRA = casa_do_oleo
PRACINHA = campo_de_kilikiti
PLANTAS = dict(fale_da_praia=fale_da_praia, abrigo_da_canoa=abrigo_da_canoa)
