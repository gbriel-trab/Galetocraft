"""Os maias do Yucatán, hoje: casa oval de vara e barro com telhado alto de palma, estrada branca, muro de pedra solta e o poço de água azul no meio do mato.

É gente de agora, que fala maia, cria abelha sem ferrão e borda flor na barra do vestido. Ficam de fora pirâmide, escadaria de templo, máscara, pedra do sol,
caveira, cocar e tudo o que é dos astecas. O arco vem do de Labná, sem o rosto que há no de lá. A pesquisa e os endereços estão na documentação do povo.
"""
from ..kit import *
from ..moveis_da_casa import comer, comer_no_chao, mobiliar
from ..partes import canal, casco, jarros
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas
from .praia import coqueiro
from .samoa import anel, cacaueiro, de_fora, dois_lados, oval

C = CHAO


class Palma(Telha):
    """A palma em fiadas: cinza-dourada, com uma folha mais nova aqui e outra ali."""

    def _f(self, x, y, z):
        k = acaso(x, y, z, self.semente)
        return ("mud_brick" if k < .8 else "jungle") if (y + (k < .1)) % 2 else ("oak" if k > .38 else "mud_brick")


PALMA, CUME = Palma("mud_brick*3|oak*2|jungle", 6), Telha("mud_brick")
CAL = mistura("calcite*7|smooth_quartz*4")
BRANCA = mistura("calcite*4|smooth_sandstone|diorite", 3)                       # a estrada branca, de calcário batido
SECA = mistura("cobblestone_wall*3|diorite_wall*2|mossy_cobblestone_wall*2", 7)  # o muro de pedra solta
PEDRA = mistura("cobblestone*3|mossy_cobblestone*2|diorite*2")
VARA, TORA, ESTEIO = "jungle_fence", "jungle_log", "stripped_jungle_log"


def _vara(x, y, z):
    """Vara e barro: um esteio de três em três passos, e barro alisado à mão entre eles."""
    return ESTEIO + "[axis=y]" if (x * 2 + z) % 3 == 0 else "mud_bricks" if acaso(x, y, z, 3) < .12 else "packed_mud"


# ------------------------------------------------------------------ a casa
def palmar(p, chao, raio, y, alto, folga=.55):
    """O telhado de palma: sobe reto e íngreme, para a chuva escorrer. y: a altura da beira. Devolve {(x, z): a primeira altura livre em cima}."""
    campo = {q: max(.5, round(2 * alto * max(0, 1 - d / (raio + folga))) / 2) for q, d in chao.items()}
    casco(p, campo, y, PALMA)
    return {q: y + math.ceil(h) for q, h in campo.items()}


def cumeeira(p, topo, pontos):
    for x, z in pontos:
        p.por(x, topo[x, z], z, CUME.laje("bottom"))


def na(p, c, cx, cz, meia, raio, alto, gente=1, porta_=0, quem="costura", camas=1, cal=True, eixo="x", y=C + 1, tras=True, frente=True, mobilia=True, semente=0):
    """A casa maia (na): um cômodo só de pontas redondas, sem janela, com uma porta na frente e outra atrás, na mesma linha, para o vento passar.

    raio: o da beira do telhado; a parede fica um passo para dentro. Devolve (os lugares de dentro, {(x, z): altura livre em cima do telhado}).
    """
    beira, chao = oval(cx, cz, meia, raio, eixo), oval(cx, cz, meia, raio - 1, eixo)
    roda = anel(chao)
    dentro = {q for q in chao if q not in roda}
    for x, z in chao:
        p.encher((x, 0, z), (x, C, z), E.base if (x, z) in roda else E.piso)
    for x, z in dentro:
        p.encher((x, y, z), (x, y + 2 + alto, z), "air")
    topo = palmar(p, beira, raio, y + 3, alto)
    cumeeira(p, topo, [(cx + i, cz) if eixo == "x" else (cx, cz + i) for i in range(-meia, meia + 1)])
    for x, z in roda:
        p.por(x, y, z, PEDRA).encher((x, y + 1, z), (x, y + 2, z), CAL if cal else _vara).por(x, y + 3, z, "stripped_jungle_wood")
    n = raio - 1 + (meia if eixo == "z" else 0)
    portas = []
    for lado, d in (("north", -1),) * frente + (("south", 1),) * tras:
        z = cz + d * n
        for k in (-1, 1):
            p.encher((cx + k, y, z), (cx + k, y + 1, z), c.faixa)
        p.encher((cx - 1, y + 2, z), (cx + 1, y + 2, z), ESTEIO + "[axis=x]")
        porta(p, cx, y, z, lado, c.porta)
        portas.append((cx, z - d))
        if d < 0:
            capacho(p, cx, y, z - 1, "north", gente, porta_)
        else:
            p.por(cx, C, z + 1, BRANCA).marcar("porta", cx, y, z + 1, "south")
    # a viga com a luz, e o que se mora
    if eixo == "x":
        larg = max(abs(x - cx) for x, z in dentro if z == cz)
        viga(p, E, cx - larg, cx + larg, y + 3, cz, cx - meia, cx + meia) if meia else viga(p, E, cx - larg, cx + larg, y + 3, cz, cx)
    else:
        larg = max(abs(x - cx) for x, z in dentro if z == cz)
        for z in {cz - meia, cz + meia}:
            viga(p, E, cx - larg, cx + larg, y + 3, z, cx)
    if mobilia:
        mobiliar(p, E, c, dentro, y, portas, camas, quem, comer, semente=semente)
    return dentro, topo


def rancho(p, x0, z0, x1, z1, y, eixo="x", piso=True, meio=(), aba=1):
    """O rancho: só esteio e telhado de duas águas. O vão (com a beira) tem de ser ímpar de um lado ao outro. meio: os x (ou z) das vigas com luz."""
    if piso:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                p.por(x, C, z, BRANCA if x in (x0, x1) or z in (z0, z1) else E.piso)
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + 2, z), ESTEIO + "[axis=y]")
    if eixo == "x":
        for z in (z0, z1):
            p.encher((x0, y + 3, z), (x1, y + 3, z), ESTEIO + "[axis=x]")
    else:
        for x in (x0, x1):
            p.encher((x, y + 3, z0), (x, y + 3, z1), ESTEIO + "[axis=z]")
    vao = (z1 - z0 if eixo == "x" else x1 - x0) + 2 * aba
    assert vao % 2 == 0, "o vão não tem meio para a cumeeira"
    n = vao // 2
    t = Telhado(E, PALMA, CUME)
    topo = t.duas_aguas(x0 - 1, x1 + 1, z0 - aba, z1 + aba, y + 3, ("bt" * n)[-n:], ("bt" * n)[-n:], eixo) if eixo == "x" else t.duas_aguas(x0 - aba, x1 + aba, z0 - 1, z1 + 1, y + 3, ("bt" * n)[-n:], ("bt" * n)[-n:], eixo)
    t.por(p, [])
    m = ((z0 + z1) if eixo == "x" else (x0 + x1)) // 2
    if meio:
        a, b = ((x0, y + 3, m), (x1, y + 3, m)) if eixo == "x" else ((m, y + 3, z0), (m, y + 3, z1))
        p.encher(a, b, ESTEIO + "[axis=%s]" % eixo)
        for k in meio:
            luz(p, k, y + 3, m) if eixo == "x" else luz(p, m, y + 3, k)
    return topo + 1


# ------------------------------------------------------------------ o quintal
def albarrada(p, pontos, y=C + 1, s=1):
    """O muro de pedra solta, sem massa: é o que divide tudo no Yucatán, e a trepadeira logo toma conta."""
    for x, z in pontos:
        p.por(x, y - 1, z, PEDRA).por(x, y, z, SECA)
        if acaso(x, 5, z, s) < .16:
            p.por(x, y + 1, z, "moss_carpet")


def caminho(p, x0, z0, x1, z1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.por(x, C, z, BRANCA)


def horta_no_alto(p, x0, x1, y, z, s=0):
    """A horta de pé alto (ka'anche'): um cocho de madeira cheio de terra em cima de estacas, onde a galetada não alcança."""
    for x in range(x0, x1 + 1):
        p.por(x, y, z, VARA if x in (x0, x1) else "air").por(x, y + 1, z, "rooted_dirt").por(x, y + 2, z, sortear("fern*2|short_grass|allium|poppy|orange_tulip|oxeye_daisy", acaso(x, 0, z, s)))
        for d, lado in ((-1, "north"), (1, "south")):
            if p.dentro(x, y + 1, z + d) and p.ver(x, y + 1, z + d) is None:
                p.por(x, y + 1, z + d, "jungle_trapdoor[facing=%s,half=bottom,open=true]" % lado)


def fogo_de_tres_pedras(p, x, y, z, panela=True):
    """O fogo de cozinhar: três pedras, a brasa no meio e a chapa de fazer tortilha."""
    p.por(x, y - 1, z, "cobblestone").por(x, y, z, "campfire[lit=true,signal_fire=false,facing=north]")
    p.por(x - 1, y, z, "cobblestone").por(x + 1, y, z, "mossy_cobblestone").por(x, y, z + 1, "cobblestone")
    if panela:
        p.por(x, y + 1, z, "cauldron")


def palmeira_de_telhado(p, x, y, z, s=1):
    """A palma huano, a de cobrir casa: tronco fino e uma roda de leques."""
    alto = 4 + s % 2
    p.encher((x, y, z), (x, y + alto, z), "jungle_wood[axis=y]")
    t = y + alto
    for a, b in disco(2.3):
        d = math.hypot(a, b)
        h = 1 if d < .5 else 0 if d < 1.6 else -1
        if d < .5 or (abs(a) == abs(b) or not a or not b) or acaso(x + a, 1, z + b, s) < .35:
            if p.dentro(x + a, t + h, z + b) and p.ver(x + a, t + h, z + b) is None:
                p.por(x + a, t + h, z + b, "jungle_leaves[persistent=true]")


def ramon(p, x, y, z, s=0, alto=4):
    """O ramón, a árvore grande do quintal: copa larga e fechada, e muita sombra."""
    p.encher((x, y, z), (x, y + alto, z), TORA + "[axis=y]")
    bola(p, x, y + alto + 1, z, 3.2, 1.9, 3.2, "jungle_leaves[persistent=true]", s, .22)
    bola(p, x, y + alto + 3, z, 2, 1.2, 2, "azalea_leaves[persistent=true]", s + 1, .25)


def flamboiã(p, x, y, z, s=0, alto=3):
    """A árvore de flor da rua: baixa, aberta, com cacho vermelho por cima."""
    p.encher((x, y, z), (x, y + alto, z), "stripped_oak_wood")
    for a, b in disco(2.6):
        for h in (0, 1, 2):
            d = math.hypot(a, b)
            if d <= (2.6, 2.3, 1.3)[h] and not (h == 0 and d < 1.2) and acaso(x + a, h, z + b, s) < .88 and p.dentro(x + a, y + alto + h, z + b) and p.ver(x + a, y + alto + h, z + b) is None:
                p.por(x + a, y + alto + h, z + b, "red_wool" if h and acaso(x + a, h + 5, z + b, s) < .2 else "orange_wool" if h and acaso(x + a, h + 9, z + b, s) < .1 else "flowering_azalea_leaves[persistent=true]" if h == 2 and d > 1.8 else "jungle_leaves[persistent=true]")


def mato(p, s, cheio=.5, y=C + 1):
    """O que nasce sozinho no quintal: mais na beira do lote e no pé do muro."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is not None or p.ver(x, y - 1, z) is not None:
                continue
            na_beira = x in (0, larg - 1) or z == fundo - 1
            if acaso(x, y, z, s) < (cheio * 1.4 if na_beira else cheio * .5):
                p.por(x, y - 1, z, "grass_block").por(x, y, z, sortear("fern*5|short_grass*4|orange_tulip*2|red_tulip|azalea|wildflowers[flower_amount=2]*2", acaso(x, y, z, s + 1)))


FLOR = (("red_terracotta", "yellow_terracotta"), ("pink_terracotta", "red_terracotta"), ("blue_terracotta", "yellow_terracotta"), ("magenta_terracotta", "orange_terracotta"))


def _bordado(x, z, d):
    """O largo da cidade: a barra de um vestido bordado, com uma flor diferente em cada ponto da roda e a rama verde ligando uma na outra."""
    if not 10.6 < d < 19.4:
        return BRANCA(x, 0, z)
    for i in range(16):
        a = (i + .5) / 16 * 2 * math.pi
        dx, dz = x - round(15 * math.cos(a)), z - round(15 * math.sin(a))
        if max(abs(dx), abs(dz)) <= 1:
            return FLOR[i % 4][1 if not dx and not dz else 0]
        if i % 2 and (dx, dz) in ((2, 2), (-2, -2)) or not i % 2 and (dx, dz) in ((2, -2), (-2, 2)):
            return "lime_terracotta"
    onda = 15 + 2.4 * math.sin(8 * math.atan2(z, x))
    return "green_terracotta" if abs(d - onda) < .55 else BRANCA(x, 0, z)


# ------------------------------------------------------------------ a rua, a feira e a entrada
def estrada_branca(p, e, comprido, oeste, leste, semente, calcada):
    """A estrada branca (sacbé): calcário batido, que de noite dá para ver só com a lua, e o muro de pedra solta dos dois lados."""
    for z in range(comprido):
        for x in range(1, 8):
            if 2 <= x <= 6 and (calcada or 3 <= x <= 5 or acaso(x, 0, z, semente) < .7):
                p.por(x, 0, z, BRANCA)
            elif calcada and x in (1, 7):
                p.por(x, 0, z, "mossy_cobblestone")
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        for z in range(max(0, meio - 8), min(comprido, meio + 9)) if tem else range(1, comprido - 1):
            if tem:                                                             # passagem até o lote
                p.por(x, 0, z, BRANCA).por(dentro, 0, z, BRANCA)
            elif z % 11 not in (4, 5):                                          # o muro tem falhas: por ali a galetada passa
                p.por(x, 0, z, PEDRA).por(x, 1, z, SECA)
                if acaso(x, 5, z, semente) < .14:
                    p.por(x, 2, z, "moss_carpet")
            else:
                p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
        for z in range(3 + (3 if x else 0), comprido, 9):
            onde = dentro if tem else x
            p.por(onde, 0, z, PEDRA).por(onde, 1, z, e.pe).encher((onde, 2, z), (onde, 3, z), e.cerca).por(onde, 4, z, e.luz)


PANO = dict(bodega=("light_blue", "white"), quitutes=("yellow", "white"), racao=("lime", "white"), ferraria=("gray", "white"), raizes=("green", "white"), armarinho=("pink", "white"), olaria=("orange", "white"),
            barbearia=("magenta", "white"), cordel=("blue", "white"), garimpo=("cyan", "white"), botequim=("brown", "white"))
MERCADORIAS = dict(
    bodega=dict(c1="jungle_slab[type=top]", c3="barrel[facing=north]", t1="=string,lead,string", t3="", f1=("barrel[facing=north]", "=string,leather_helmet,string"), f2=("barrel[facing=up]",), f3=("barrel[facing=up]", "barrel[facing=north]"), l="barrel[facing=up]", r="hay_block[axis=x]"),
    quitutes=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=pumpkin_seeds,bowl,pumpkin_seeds", t3="potted_orange_tulip", f1=("smoker[facing=north,lit=true]", "=bread,,bread"), f2=("barrel[facing=up]", "potted_fern"), f3=("water_cauldron[level=3]",), l="pumpkin", r="barrel[facing=up]"),
    racao=dict(l="pumpkin", f2=("barrel[facing=up]", "potted_fern"), r="hay_block[axis=x]"),
    raizes=dict(t1="potted_fern", t3="potted_orange_tulip", f1=("barrel[facing=up]", "=honey_bottle,honeycomb,honey_bottle"), f3=("barrel[facing=up]", "potted_flowering_azalea_bush"), l="stripped_jungle_log[axis=z]", r="flowering_azalea"),
    armarinho=dict(c1="white_wool", c3="white_wool", t1="pink_carpet", t3="red_carpet", f1=("white_wool", "pink_wool"), f3=("white_wool", "light_blue_wool"), l="white_wool", r="yellow_wool"),
    olaria=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=flower_pot,bowl,flower_pot", f1=("terracotta", "decorated_pot"), f2=("orange_terracotta", "flower_pot"), f3=("terracotta", "decorated_pot"), l="decorated_pot", r="terracotta"),
    barbearia=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", poste=(), t1="potted_red_tulip", t3="=pink_petals,shears,poppy", f1=("jungle_planks", "potted_pink_tulip"), f2=("water_cauldron[level=3]",), f3=("jungle_planks", "potted_orange_tulip"), l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"),
    cordel=dict(c1="jungle_slab[type=top]", c3="jungle_slab[type=top]", t1="=clock,paper,feather", t3="=paper,map,paper", f1=("bookshelf", "=spyglass,,map"), f2=("lectern[facing=north]",), f3=("bookshelf", "candle[candles=2,lit=false]"), l="note_block", r="barrel[facing=up]", pendura=()),
    garimpo=dict(c1="calcite", c3="smooth_sandstone", t3="=quartz,amethyst_shard,", f1=("calcite", "=quartz,iron_pickaxe,quartz"), f2=("smooth_sandstone",), f3=("diorite", "calcite"), l="calcite", r="cobblestone"),
    botequim=dict(c1="jungle_planks", c3="jungle_planks", t1="=cocoa_beans,bowl,cocoa_beans", t3="potted_fern", f1=("barrel[facing=north]", "=cocoa_beans,,cocoa_beans"), f2=("smoker[facing=north,lit=true]",), f3=("barrel[facing=north]", "barrel[facing=north]"), l="jungle_stairs[facing=south]", r="jungle_stairs[facing=south]"))


def banca_de_palma(e, oficio):
    """A banca da feira: quatro varas, um telhadinho de palma e, na frente, o pano branco com a barra colorida."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    a, b = PANO[oficio]
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), VARA)
        for z in (1, 2):
            p.por(x, 3, z, PALMA.escada("east" if x == 0 else "west"))
        p.por(x, 3, 0, PALMA.escada("south")).por(x, 3, 3, PALMA.escada("north"))
    for x in (1, 2, 3):
        p.por(x, 3, 0, (a if x == 2 else b) + "_wool").por(x, 3, 3, PALMA.escada("north"))
        p.por(x, 4, 1, PALMA.escada("south")).por(x, 4, 2, PALMA.cheio() if x == 2 else PALMA.escada("north"))
        p.por(x, 4, 0, "%s_carpet" % (b if x == 2 else a))
    p.por(2, 3, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


def lampiao_de_palma(p, e, x, y, z, eixo="x"):
    """O lampião da praça: um poste caiado com chapéu de palma e uma lanterna de cada lado."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, "calcite").por(x, y + 1, z, "red_terracotta").encher((x, y + 2, z), (x, y + 3, z), "calcite")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, y + 4, z + b, PALMA.cheio() if not a and not b else PALMA.laje("bottom"))
    p.por(x, y + 5, z, CUME.laje("bottom"))
    for d in (-1, 1):
        p.por(x + d * dx, y + 3, z + d * dz, "jungle_slab[type=top]").por(x + d * dx, y + 2, z + d * dz, e.luz + "[hanging=true]")


def poco_natural(p, e, x, y, z):
    """O poço natural do largo: a laje de calcário afundou e a água de baixo apareceu. A vila só arrumou as pedras em volta."""
    roda = aro(3.4)
    for a, b in disco(3.4):
        p.por(x + a, y - 1, z + b, "calcite")
        p.por(x + a, y, z + b, PEDRA if (a, b) in roda else "water")
    for a, b in roda:
        k = acaso(a, 1, b, 3)
        if k < .62:
            p.por(x + a, y + 1, z + b, sortear("mossy_cobblestone_slab[type=bottom]*3|cobblestone_slab[type=bottom]*2|moss_carpet*2|potted_fern|potted_orange_tulip", acaso(a, 2, b, 3)))
    p.por(x, y, z - 3, "mossy_cobblestone_stairs[facing=south]").por(x, y + 1, z - 3, "air")
    p.por(x - 1, y + 1, z + 1, "lily_pad").por(x + 1, y + 1, z - 1, "lily_pad").por(x - 2, y + 1, z, "lily_pad")
    p.por(x + 1, y, z + 1, "calcite").por(x + 1, y + 1, z + 1, "potted_flowering_azalea_bush")


def carrinho_de_abobora(p, e, x, y, z):
    """No largo do sítio, o triciclo de carga carregado de abóbora: é o que mais passa numa rua do Yucatán."""
    z -= 1
    p.encher((x - 1, y, z), (x + 1, y, z), "jungle_slab[type=top]").encher((x - 1, y, z + 1), (x + 1, y, z + 1), "jungle_slab[type=top]")
    for a, b, q in ((-1, 0, "pumpkin"), (0, 0, "melon"), (1, 1, "pumpkin"), (-1, 1, "hay_block[axis=x]"), (0, 1, "pumpkin")):
        p.por(x + a, y + 1, z + b, q)
    p.por(x + 1, y + 1, z, "white_carpet")
    for b, lado in ((-1, "north"), (2, "south")):
        for a in (-1, 1):
            p.por(x + a, y, z + b, "dark_oak_trapdoor[facing=%s,half=bottom,open=true]" % lado)
    p.por(x + 2, y, z, "jungle_stairs[facing=west]").por(x + 3, y, z, VARA).por(x + 2, y, z + 1, "barrel[facing=up]")


def porteira(e, calcada=False):
    """A entrada: o muro de pedra solta dos dois lados e, no meio, um telhado de palma em cima de quatro pilares caiados, com a faixa vermelha."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for x0 in (3, 11):
        for x in (x0, x0 + 2):
            for z in (T - 1, T + 1):
                p.encher((x, 0, z), (x, C, z), e.base)
        p.encher((x0, 0, T - 1), (x0 + 2, C, T + 1), e.base)
        p.encher((x0, C + 1, T - 1), (x0 + 2, C + 1, T + 1), PEDRA).encher((x0, C + 2, T - 1), (x0 + 2, C + 5, T + 1), CAL)
        p.encher((x0, C + 5, T - 1), (x0 + 2, C + 5, T + 1), "red_terracotta")
        p.encher((x0 + 1, C + 2, T - 1), (x0 + 1, C + 3, T - 1), "air").por(x0 + 1, C + 2, T - 1, "potted_red_tulip")     # o nicho com o vaso
    for z in (T - 1, T + 1):
        p.encher((2, C + 6, z), (14, C + 6, z), ESTEIO + "[axis=x]")
    chao = oval(8, T, 5, 3, "x")
    topo = palmar(p, chao, 3, C + 7, 5)
    cumeeira(p, topo, [(x, T) for x in range(3, 14)])
    for x in range(6, 11):
        p.por(x, C + 6, T, ESTEIO + "[axis=x]") if x != 8 else None
    p.encher((5, C + 6, T), (11, C + 6, T), ESTEIO + "[axis=x]")
    placa(p, 8, C + 5, T - 1, "north")
    for x in (6, 10):
        p.por(x, C + 5, T, e.luz + "[hanging=true]")
    albarrada(p, [(x, T) for x in (0, 1, 2, 14, 15, 16)] + [(1, z) for z in (8, 9, 10)] + [(15, z) for z in (4, 5, 6)], s=2)
    palmeira_de_telhado(p, 3, C + 1, 3, 1), flamboiã(p, 13, C + 1, 11, 4)
    banco(p, 4, C + 1, 5, "north", "jungle"), banco(p, 12, C + 1, 5, "north", "jungle")
    jarros(p, C + 1, (4, 9), (13, 5), (12, 9)), lampiao(p, e, 5, C + 1, 1), lampiao(p, e, 11, C + 1, 13)
    mato(p, 16, .5)
    return saida_da_entrada(p, e)


E = Estilo(
    id="maia",
    cores=[Cor("lime_terracotta", "jungle_door", "jungle_trapdoor", ("potted_red_tulip", "potted_fern", "potted_orange_tulip"), "white"),
           Cor("yellow_terracotta", "jungle_door", "jungle_trapdoor", ("potted_orange_tulip", "potted_dandelion", "potted_fern"), "yellow"),
           Cor("light_blue_terracotta", "acacia_door", "acacia_trapdoor", ("potted_allium", "potted_red_tulip", "potted_flowering_azalea_bush"), "cyan"),
           Cor("red_terracotta", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_orange_tulip", "potted_fern"), "red")],
    parede=CAL,
    telha=PALMA, cumeeira=CUME,
    madeira="jungle", esteio=ESTEIO,
    base=PEDRA,
    piso=mistura("smooth_sandstone*4|calcite"),
    ladrilho=BRANCA,
    muro="mossy_cobblestone", capa="cobblestone", vidro="glass_pane", movel="jungle",
    rua=mistura("calcite*4|smooth_sandstone|coarse_dirt", 4), leito=estrada_branca,
    pedra=BRANCA,
    roda=mistura("packed_mud*6|coarse_dirt"), risco="calcite", aro=mistura("mossy_cobblestone*3|cobblestone*2"),
    praca=_bordado,
    jardim="orange_tulip*3|red_tulip*2|fern*3|short_grass*3|wildflowers[flower_amount=3]*2",
    arbusto="azalea*2|flowering_azalea*2|bush",
    moita="flowering_azalea|azalea*2",
    mato="short_grass*5|fern*4|orange_tulip|red_tulip|wildflowers[flower_amount=2]",
    beira="fern*4|short_grass*3|orange_tulip*3|red_tulip*2|flowering_azalea|azalea",
    mureta="cobblestone*3|mossy_cobblestone*3|diorite",
    sebe="jungle_leaves[persistent=true]*4|flowering_azalea_leaves[persistent=true]*2",
    pe="mossy_cobblestone_wall", guia="mossy_cobblestone*3|cobblestone*2",
    degrau="smooth_sandstone_stairs", degrau_da_cidade="smooth_sandstone_stairs", arrimo="mossy_cobblestone", ponte="jungle_planks", estaca=ESTEIO,
    tambem_rua=tuple("minecraft:%s_terracotta" % n for n in ("red", "pink", "blue", "magenta", "yellow", "orange", "green", "lime")) + ("minecraft:calcite", "minecraft:diorite"),
    arvore=lambda p, x, y, z, s: flamboiã(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: ramon(p, x, y, z, s),
    alta=lambda p, x, y, z, s: coqueiro(p, x, y, z, 8 + s % 2, s),
    parado=carrinho_de_abobora, porteira=porteira, fonte=poco_natural, poste=lampiao_de_palma, barraca=banca_de_palma, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_e_cozinha(c):
    """Duas casas ovais, uma atrás da outra: na da frente se dorme e se recebe; na de trás mora o fogo, para a fumaça não entrar no quarto."""
    p, y, k = Peca(13, 18, 20), C + 1, E.cores.index(c)
    na(p, c, 6, 5, 2, 4, 6, 2, 0, ("costura", "madeira", "musica", "ervas")[k], 2, semente=k)
    # a cozinha
    dentro, topo = na(p, c, 4, 15, 1, 3, 5, cal=False, frente=False, tras=False, mobilia=False)
    p.encher((4, y, 13), (4, y + 1, 13), "air").por(4, C, 13, BRANCA)
    p.por(3, y, 16, "smoker[facing=north,lit=true]").por(4, y, 16, "crafting_table").por(5, y, 16, "barrel[facing=up]").por(5, y + 1, 16, c.flores[0]).por(2, y, 15, "barrel[facing=east]").por(6, y, 15, "water_cauldron[level=3]")
    prateleira(p, E, 4, y + 1, 16, "north", "bowl", "bread", "bowl")
    # o quintal: o caminho, o poço, a horta no alto e a rama no muro
    caminho(p, 5, 0, 7, 0), caminho(p, 5, 10, 6, 11), caminho(p, 4, 12, 5, 12)
    poco(p, E, 10, y, 13), horta_no_alto(p, 9, 11, y, 17, k)
    albarrada(p, [(x, 19) for x in range(0, 13)] + [(12, z) for z in range(11, 19)] + [(0, 19), (0, 11), (0, 12)], s=k)
    palmeira_de_telhado(p, 1, y, 1, k) if k % 2 else p.por(1, y, 1, c.flores[1])
    banco(p, 3, y, 0, "north", "jungle"), lampiao(p, E, 10, y, 0), p.por(9, y, 11, "hay_block[axis=x]")
    mato(p, 3)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 8, y, 12).marcar("quintal", 6, y, 11)
    return p.fechar()


def casa_da_bordadeira(c):
    """A casa de quem borda: atrás, no rancho, o tear preso no esteio e o vestido branco esperando a última flor da barra."""
    p, y, k = Peca(13, 18, 17), C + 1, E.cores.index(c)
    na(p, c, 6, 5, 2, 4, 6, 2, 0, "costura", 2, cal=k % 2 == 0, semente=k + 2)
    caminho(p, 5, 0, 7, 0), p.por(6, C, 10, BRANCA)
    rancho(p, 2, 11, 10, 15, y, meio=(4, 8))
    # o tear de cintura: a trama sai do esteio, alta, e desce até o colo de quem tece
    p.por(3, y, 14, VARA).por(3, y + 1, 14, ESTEIO + "[axis=z]").por(4, y, 14, "white_wool").por(5, y, 14, "white_carpet").por(6, y, 14, c.pano + "_carpet" if k else "pink_carpet")
    assento(p, 7, y, 14, "west", "jungle")
    p.por(9, y, 14, "loom[facing=north]").por(9, y, 12, "white_wool").por(9, y + 1, 12, "pink_carpet").por(3, y, 12, "barrel[facing=up]").por(3, y + 1, 12, c.flores[0]).por(8, y, 14, "red_wool").por(8, y + 1, 14, "light_blue_carpet")
    varal(p, E, 4, y, 16, 5, ("white", "pink", "white"), "x")
    flamboiã(p, 1, y, 1, k) if k % 2 else p.por(1, y, 1, c.flores[1])
    banco(p, 9, y, 0, "north", "jungle"), lampiao(p, E, 3, y, 0)
    albarrada(p, [(0, z) for z in range(9, 17)] + [(12, z) for z in range(9, 17)], s=k + 3)
    mato(p, 5)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 6, y, 12).marcar("quintal", 5, y, 11)
    return p.fechar()


def colmeias(p, x0, y, z, andares=3, n=4):
    """As colmeias de tronco oco, deitadas em pilha: cada uma tem um furo no meio, que uma abelha só guarda. Aqui nenhuma tem ferrão."""
    for h in range(andares):
        for i in range(n - h):
            x = x0 + i + h // 2
            p.encher((x, y + h, z), (x, y + h, z + 1), ("jungle_log" if (i + h) % 2 else ESTEIO) + "[axis=z]")
            p.por(x, y + h, z - 1, "birch_button[face=wall,facing=north]")


def casa_do_abelheiro(c):
    """A casa do abelheiro: no quintal, debaixo do rancho, a pilha de troncos ocos onde mora a abelha sem ferrão. É só ouvir para saber se está tudo bem."""
    p, y, k = Peca(13, 18, 18), C + 1, E.cores.index(c)
    na(p, c, 6, 5, 2, 4, 6, 3, 0, "ervas", 3, cal=k % 2 == 1, semente=k + 4)
    caminho(p, 5, 0, 7, 0), caminho(p, 6, 10, 6, 11)
    rancho(p, 2, 12, 10, 16, y, meio=(3, 9))
    colmeias(p, 3, y, 15), colmeias(p, 7, y, 15, 2, 3)
    p.por(3, y, 13, "barrel[facing=up]").por(3, y + 1, 13, c.flores[0]).por(9, y, 13, "crafting_table")
    canteiro(p, 1, 10, 4, 11, y, "orange_tulip*2|allium*2|poppy|oxeye_daisy", k, .8), canteiro(p, 8, 10, 11, 11, y, "red_tulip*2|allium|oxeye_daisy*2", k + 1, .8)
    palmeira_de_telhado(p, 11, y, 1, k), banco(p, 3, y, 0, "north", "jungle"), lampiao(p, E, 9, y, 0)
    albarrada(p, [(x, 17) for x in range(0, 13)] + [(0, z) for z in range(12, 17)] + [(12, z) for z in range(12, 17)], s=k + 5)
    mato(p, 7)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 6, y, 13).marcar("quintal", 7, y, 10)
    return p.fechar()


def sala(p, c, x0, z0, x1, z1, y, alto=4):
    """Um cômodo de pedra caiada, de teto reto, com a faixa pintada em cima e embaixo."""
    p.encher((x0, 0, z0), (x1, C - 1, z1), E.base).encher((x0, C, z0), (x1, C, z1), PEDRA).encher((x0 + 1, C, z0 + 1), (x1 - 1, C, z1 - 1), E.piso)
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air").paredes((x0, y, z0), (x1, y + alto - 1, z1), CAL)
    p.paredes((x0, y, z0), (x1, y, z1), c.faixa)
    p.encher((x0, y + alto, z0), (x1, y + alto, z1), "calcite").paredes((x0, y + alto, z0), (x1, y + alto, z1), "smooth_sandstone")
    p.paredes((x0, y + alto + 1, z0), (x1, y + alto + 1, z1), CAL)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                p.por(x, y + alto + 2, z, "smooth_sandstone_slab[type=bottom]") if (x + z) % 3 else p.por(x, y + alto + 2, z, "calcite")


def casa_de_pedra(c):
    """A casa de pedra caiada da cidade: a sala na frente, o pátio com o pé de cacau no meio e, no fundo, os quartos. O banco comprido é de quem tem história."""
    p, y, k = Peca(17, 13, 20), C + 1, E.cores.index(c)
    sala(p, c, 1, 2, 15, 7, y), sala(p, c, 1, 14, 15, 19, y)
    faixa = c.faixa
    # o pátio, com o muro dos lados e a galeria de esteios
    for x in range(1, 16):
        for z in range(8, 14):
            p.por(x, C, z, BRANCA if x in (1, 15) or abs(x - 8) < 2 or z in (8, 13) else E.piso)
    for x in (1, 15):
        p.encher((x, 0, 8), (x, C, 13), E.base).encher((x, y, 8), (x, y + 1, 13), CAL).encher((x, y + 2, 8), (x, y + 2, 13), "smooth_sandstone_slab[type=bottom]")
    for k_, (z, lado) in enumerate(((7, "south"), (14, "north"))):
        for x in range(2, 15):
            p.por(x, y + 3, z + (1 if k_ == 0 else -1), PALMA.escada("north" if k_ == 0 else "south"))
        for x in (2, 6, 10, 14):
            p.encher((x, y, z + (1 if k_ == 0 else -1)), (x, y + 2, z + (1 if k_ == 0 else -1)), VARA)
    # as portas: a da rua, a do pátio e a dos quartos, na mesma linha
    for z, lado in ((2, "north"), (7, "south"), (14, "north")):
        for d in (-1, 1):
            p.encher((8 + d, y, z), (8 + d, y + 1, z), faixa)
        p.encher((7, y + 2, z), (9, y + 2, z), faixa)
        porta(p, 8, y, z, lado, c.porta)
    capacho(p, 8, y, 1, "north", 4)
    p.marcar("porta", 8, y, 8, "south")
    for x in (4, 12):                                                           # as janelas altas da frente
        p.encher((x, y + 1, 2), (x, y + 2, 2), "glass_pane"), p.por(x, y + 2, 14, "glass_pane")
        p.encher((x - 1, y + 1, 2), (x - 1, y + 2, 2), faixa), p.encher((x + 1, y + 1, 2), (x + 1, y + 2, 2), faixa)
    for x, z in ((1, 4), (15, 4), (1, 17), (15, 17), (5, 19), (11, 19)):
        p.por(x, y + 2, z, "glass_pane"), p.por(x, y + 1, z, faixa)
    mobiliar(p, E, c, (2, 3, 14, 6), y, [(8, 3), (8, 6)], 0, ("leitura", "costura", "musica", "leitura")[k], comer, semente=k)
    mobiliar(p, E, c, (2, 15, 14, 18), y, [(8, 15)], 4, "madeira", None, semente=k + 7)
    for x in (4, 12):
        luz(p, x, y + 4, 5), luz(p, x, y + 4, 17)
    # o pátio: o cacau, o tanque de lavar, o banco
    p.por(4, C, 11, "dirt"), cacaueiro(p, 4, y, 11, k, 3), p.por(12, y, 11, "water_cauldron[level=3]").por(13, y, 11, "decorated_pot").por(13, y, 10, c.flores[0])
    banco(p, 5, y, 13, "north", "jungle"), banco(p, 11, y, 9, "south", "jungle"), p.por(11, y, 13, "barrel[facing=up]").por(11, y + 1, 13, c.flores[1])
    # a calçada, com o banco comprido
    caminho(p, 1, 0, 15, 1)
    for x in (3, 4, 5, 11, 12, 13):
        banco(p, x, y, 1, "north", "smooth_sandstone")
    lampiao(p, E, 1, y, 0), lampiao(p, E, 15, y, 0)
    mato(p, 9)
    p.marcar("ponto", 8, y, 0).marcar("ponto", 8, y, 10).marcar("ponto", 10, y, 12)
    return p.fechar()


# ------------------------------------------------------------------ as casas grandes
def quintal_da_familia(c):
    """Um quintal, duas casas: a dos avós e a da filha que casou. No meio passa o caminho e, no fundo, o fogo é um só."""
    p, y, k = Peca(19, 17, 17), C + 1, E.cores.index(c)
    outra = E.cores[(k + 1) % 4]
    na(p, c, 4, 6, 1, 4, 6, 2, 0, "costura", 2, eixo="z", semente=k), na(p, outra, 14, 6, 1, 4, 6, 2, 1, "madeira", 2, cal=False, eixo="z", semente=k + 3)
    caminho(p, 3, 0, 5, 0), caminho(p, 13, 0, 15, 0), caminho(p, 8, 0, 10, 11), caminho(p, 5, 12, 8, 12), caminho(p, 10, 12, 13, 12)
    rancho(p, 6, 12, 12, 14, y, meio=(7, 11))
    fogo_de_tres_pedras(p, 9, y, 13)
    mesa(p, E, 11, y, 14, "candle[candles=2,lit=false]"), assento(p, 10, y, 14, "east", "jungle"), p.por(7, y, 14, "barrel[facing=up]").por(7, y + 1, 14, c.flores[0]).por(12, y, 13, "crafting_table").por(6, y, 13, "water_cauldron[level=3]")
    horta_no_alto(p, 1, 3, y, 14, k), varal(p, E, 14, y, 14, 4, ("white", outra.pano, "white"), "x"), p.por(1, y, 12, "composter[level=5]").por(17, y, 12, "hay_block[axis=x]").por(16, y, 12, "pumpkin")
    ramon(p, 9, y, 5, k, 6), banco(p, 8, y, 5, "west", "jungle"), banco(p, 10, y, 5, "east", "jungle"), banco(p, 9, y, 4, "north", "jungle"), p.por(9, C, 5, "dirt")
    lampiao(p, E, 7, y, 0), lampiao(p, E, 11, y, 0)
    albarrada(p, [(x, 16) for x in range(0, 19) if not 7 < x < 11] + [(0, z) for z in range(11, 16)] + [(18, z) for z in range(11, 16)], s=k + 7)
    mato(p, 11)
    p.marcar("ponto", 9, y, 1).marcar("ponto", 9, y, 9).marcar("ponto", 9, y, 11).marcar("quintal", 6, y, 11).marcar("quintal", 12, y, 11)
    return p.fechar()


def paiol_de_milho(c):
    """O paiol: o milho dorme de palha e tudo em cima de estacas, com parede de vara para o vento passar. Embaixo dorme a conversa de quem debulha."""
    p, y, k = Peca(17, 18, 18), C + 1, E.cores.index(c)
    na(p, c, 4, 14, 1, 3, 5, 1, 0, "pao", 1, tras=False, semente=k)
    # o paiol
    for x in (7, 11, 15):
        for z in (3, 8):
            p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + 2, z), ESTEIO + "[axis=y]")
    for x in range(6, 17):
        for z in range(2, 10):
            p.por(x, C, z, BRANCA if x in (6, 16) or z in (2, 9) else "packed_mud")
            if 7 <= x <= 15 and 3 <= z <= 8:
                p.por(x, y + 3, z, "jungle_planks")
                na_beira = x in (7, 15) or z in (3, 8)
                p.encher((x, y + 4, z), (x, y + 5, z), (ESTEIO + "[axis=y]" if x in (7, 11, 15) and z in (3, 8) else VARA) if na_beira else "hay_block[axis=y]" if x > 9 else "air")
                p.por(x, y + 6, z, "stripped_jungle_wood" if na_beira else "hay_block[axis=x]" if x > 11 else "air")
    chao = {(x, z): max(abs(x - 11) - 4, abs(z - 5.5), 0) for x in range(6, 17) for z in range(2, 10)}
    campo = {q: max(.5, round(2 * 6 * (1 - d / 4.05)) / 2) for q, d in ((q, max(max(abs(q[0] - 11) - 1.5, 0), abs(q[1] - 5.5))) for q in chao)}
    casco(p, campo, y + 7, PALMA)
    p.por(8, y + 5, 3, "air").por(8, y + 4, 3, "air")
    for h in range(4):                                                          # a escada de mão até a portinha
        p.por(8, y + h, 2, "ladder[facing=north]") if h > 2 else None
    p.encher((8, y, 3), (8, y + 3, 3), ESTEIO + "[axis=y]")
    for h in range(4):
        p.por(8, y + h, 2, "ladder[facing=north]")
    luz(p, 11, y + 3, 5), luz(p, 13, y + 3, 6)
    # debaixo do paiol: a debulha
    banco(p, 10, y, 7, "north", "jungle"), banco(p, 12, y, 7, "north", "jungle"), p.por(11, y, 6, "composter[level=8]").por(14, y, 7, "hay_block[axis=x]").por(14, y + 1, 7, "hay_block[axis=z]").por(13, y, 4, "barrel[facing=up]").por(13, y + 1, 4, c.flores[0])
    # o milho secando na esteira, e a abóbora
    for x in range(9, 14):
        for z in range(12, 16):
            p.por(x, C, z, "packed_mud").por(x, y, z, "yellow_carpet" if (x * 2 + z) % 5 else "orange_carpet")
    for x, z, q in ((15, 12, "pumpkin"), (15, 14, "pumpkin"), (15, 13, "melon"), (8, 16, "hay_block[axis=y]"), (15, 16, "hay_block[axis=x]")):
        p.por(x, y, z, q)
    caminho(p, 3, 0, 5, 9), caminho(p, 6, 0, 8, 1)
    flamboiã(p, 2, y, 4, k), banco(p, 2, y, 3, "north", "jungle"), lampiao(p, E, 1, y, 1), lampiao(p, E, 15, y, 0)
    albarrada(p, [(x, 17) for x in range(8, 17)] + [(16, z) for z in range(11, 17)], s=k + 9)
    mato(p, 13)
    p.marcar("ponto", 4, y, 1).marcar("ponto", 9, y, 5).marcar("ponto", 10, y, 11)
    return p.fechar()


# ------------------------------------------------------------------ o marco
def caracol(p, x0, z0, y, sobe, espelho=False):
    """Escada em caracol num poço de 5 por 5: um degrau por passo e um patamar em cada canto. Devolve os lugares que têm de ficar abertos no piso de cima."""
    roda = [(x, 0) for x in range(4)] + [(4, z) for z in range(4)] + [(x, 4) for x in range(4, 0, -1)] + [(0, z) for z in range(4, 0, -1)]
    olha = ["east"] * 4 + ["south"] * 4 + ["west"] * 4 + ["north"] * 4
    h, abertos = 0, set()
    for (a, b), lado in zip(roda, olha):
        if h == sobe:
            break
        x, z = x0 + (4 - a if espelho else a), z0 + b
        if espelho and lado in ("east", "west"):
            lado = OPOSTO[lado]
        if a in (0, 4) and b in (0, 4):                                         # o patamar tem a altura do degrau de antes
            if h:
                p.por(x, y + h - 1, z, "smooth_sandstone")
        else:
            p.por(x, y + h, z, "smooth_sandstone_stairs[facing=%s]" % lado)
            if h:
                p.por(x, y + h - 1, z, "smooth_sandstone_slab[type=top]")
            h += 1
        if h >= sobe - 3:
            abertos.add((x, z))
    return abertos


def casinha_de_palha(p, cx, cz, y, porta_):
    """A casinha de cima do arco: sete por sete sem os cantos, a faixa vermelha no pé e o telhado de palma em ponta. porta_: para que lado se entra."""
    chao = {(cx + a, cz + b): .6 * max(abs(a), abs(b)) + .4 * math.hypot(a, b) for a in range(-3, 4) for b in range(-3, 4) if abs(a) + abs(b) < 6}
    for x, z in anel(chao):
        p.por(x, y, z, "red_terracotta").encher((x, y + 1, z), (x, y + 2, z), CAL)
    d = PASSO[porta_]
    x, z = cx + 3 * d[0], cz + 3 * d[1]
    p.encher((x, y, z), (x, y + 1, z), "air").por(x, y + 2, z, ESTEIO + "[axis=%s]" % ("z" if d[0] else "x"))
    for a, b in PASSO.values():
        if (a, b) != d:
            p.por(cx + 3 * a, y + 1, cz + 3 * b, "glass_pane")
    topo = palmar(p, chao, 3, y + 3, 6)
    p.por(cx, topo[cx, cz], cz, CUME.laje("bottom"))
    viga(p, E, cx - 2, cx + 2, y + 3, cz, cx)


def arco_das_duas_casas(c):
    """O arco: passa-se por baixo dele para entrar no pátio e, em cima, uma de cada lado, há duas casinhas de palha iguais às da rua. De noite acendem as duas."""
    p, y = Peca(19, 30, 19), C + 1
    Z0, Z1, H, faixa = 5, 11, 11, "red_terracotta"                              # a grossura do arco e quanto ele sobe até o terraço
    p.encher((0, 0, Z0), (18, C, Z1), E.base).encher((0, y, Z0), (18, y + H - 1, Z1), CAL)
    for h, bloco in ((0, PEDRA), (5, "smooth_sandstone"), (H - 2, faixa), (H - 1, "smooth_sandstone")):      # as molduras: no pé, no meio e no alto
        p.paredes((0, y + h, Z0), (18, y + h, Z1), bloco)
    for x in range(19):                                                         # a treliça de pedra da faixa de cima, dos dois lados
        for h in (6, 7, 8):
            for z in (Z0, Z1):
                p.por(x, y + h, z, "yellow_terracotta" if (x + h) % 4 == 0 or (x - h) % 4 == 0 else "calcite")
    for z in range(Z0, Z1 + 1):
        for h in (6, 7, 8):
            for x in (0, 18):
                p.por(x, y + h, z, "yellow_terracotta" if (z + h) % 4 == 0 or (z - h) % 4 == 0 else "calcite")
    # as duas salas de dentro, cada uma com a escada em caracol, e o piso do terraço
    abertos = set()
    for x0 in (1, 13):
        p.encher((x0, y, Z0 + 1), (x0 + 4, y + H - 2, Z1 - 1), "air").encher((x0, C, Z0 + 1), (x0 + 4, C, Z1 - 1), E.piso)
        p.encher((x0, y + H - 1, Z0 + 1), (x0 + 4, y + H - 1, Z1 - 1), "smooth_sandstone")
        abertos |= caracol(p, x0, Z0 + 1, y, H, x0 > 9)
        m = x0 + 2
        p.encher((m - 1, y, Z1), (m + 1, y + 2, Z1), faixa).encher((m, y, Z1), (m, y + 1, Z1), "air")
        p.encher((m, y + 1, Z0), (m, y + 2, Z0), "glass_pane").por(m, y + 7, Z0, "glass_pane").por(m, y + 7, Z1, "glass_pane")
        p.por(m, y, Z0 + 3, "decorated_pot").por(m, y + H - 2, Z0 + 3, E.luz + "[hanging=true]")
    # a passagem: sobe reta e fecha em degraus
    for h in range(9):
        r = 2 if h < 6 else 8 - h
        p.encher((9 - r, y + h, Z0), (9 + r, y + h, Z1), "air")
    for z in (Z0, Z1):
        for x in (6, 12):                                                       # a quina pintada
            p.encher((x, y + 1, z), (x, y + 4, z), faixa)
    p.por(9, y + 8, Z0 + 3, E.luz + "[hanging=true]")
    # em cima: o terraço no meio e uma casinha de cada lado
    Y = y + H
    p.abrir((0, Y, Z0), (18, Y + 9, Z1))
    for x in range(7, 12):
        for z in (Z0, Z1):
            p.por(x, Y, z, CAL if x % 2 else "sandstone_wall").por(x, Y + 1, z, "smooth_sandstone_slab[type=bottom]" if x % 2 else "air")
    casinha_de_palha(p, 3, 8, Y, "east"), casinha_de_palha(p, 15, 8, Y, "west")
    for x, z in abertos:
        p.por(x, Y - 1, z, "air") if (p.ver(x, Y - 1, z) or ("",))[0] == "minecraft:smooth_sandstone" else None
    p.por(9, Y, 7, "potted_red_tulip").por(9, Y, 9, "potted_orange_tulip")
    # a estrada branca passa por baixo; atrás fica o pátio, com a árvore e os bancos
    p.encher((7, C, 0), (11, C, 18), BRANCA).encher((2, C, 12), (16, C, 13), BRANCA)
    for x in (3, 15):
        ramon(p, x, y, 16, x, 4)
        for a, b, lado in ((-1, 0, "west"), (1, 0, "east"), (0, -1, "north")):
            banco(p, x + a, y, 16 + b, lado, "jungle")
    albarrada(p, [(x, 18) for x in range(0, 19) if not 7 <= x <= 11] + [(0, z) for z in range(13, 18)] + [(18, z) for z in range(13, 18)], s=4)
    flamboiã(p, 2, y, 2, 1), flamboiã(p, 16, y, 2, 2), banco(p, 4, y, 1, "north", "jungle"), banco(p, 14, y, 1, "north", "jungle"), jarros(p, y, (6, 4), (12, 4), (6, 12), (12, 12))
    lampiao(p, E, 6, y, 1), lampiao(p, E, 12, y, 1), lampiao(p, E, 6, y, 17), lampiao(p, E, 12, y, 17)
    ladrilho(p, 9, C, 1, 3)
    mato(p, 15)
    p.marcar("ponto", 9, y, 3).marcar("ponto", 9, y, 8).marcar("ponto", 9, y, 14)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_do_ramon(c):
    """O terreiro da vila: a roda de barro batido debaixo do ramón, que dá sombra para a gente e folha para a galetada."""
    p, y, k = Peca(15, 15, 15), C + 1, E.cores.index(c)
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 5)
            if d < 4.4 or abs(x - 7) <= 1 and z < 5:
                p.por(x, C, z, E.roda if d < 3.6 else E.aro if d < 4.4 else BRANCA)
    ramon(p, 3, y, 11, k, 5)
    # o poleiro, debaixo do ranchinho
    for x in range(6, 13):
        for z in (11, 12, 13):
            p.por(x, C, z, E.piso)
    rancho(p, 7, 11, 11, 13, y, piso=False)
    p.encher((8, y, 13), (10, y + 2, 13), _vara)
    poleiro(p, E, 9, y, 12, "north", 2)
    p.por(12, y, 11, "composter[level=6]").por(13, y, 11, "barrel[facing=up]").por(13, y + 1, 11, c.flores[0]).por(12, y, 9, "water_cauldron[level=3]").por(13, y, 9, "hay_block[axis=x]")
    for x, z, lado in ((2, 4, "east"), (2, 6, "east"), (12, 3, "west"), (12, 5, "west"), (3, 10, "north"), (4, 11, "east")):
        banco(p, x, y, z, lado, "jungle")
    albarrada(p, [(x, 14) for x in range(0, 15)] + [(0, z) for z in range(8, 14)] + [(14, z) for z in range(8, 14)], s=k + 2)
    palmeira_de_telhado(p, 13, y, 1, k), p.por(1, y, 1, c.flores[1]), lampiao(p, E, 4, y, 0), lampiao(p, E, 10, y, 0)
    mato(p, 21)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 5)
    return p.fechar()


def milpa(c):
    """A milpa: milho, feijão e abóbora no mesmo chão. O milho segura o feijão, o feijão dá força à terra e a folha da abóbora guarda a água para os três."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(1, 14):
        for z in range(3, 14):
            if x == 7:
                p.por(x, C, z, "packed_mud")
                continue
            if z == 8:
                p.por(x, C, z, "water" if 1 < x < 13 else "packed_mud")
                continue
            k = acaso(x, 0, z, 6)
            if x % 3 == 0 and z % 3 == 1:                                       # a abóbora, solta entre os pés
                p.por(x, C, z, "rooted_dirt").por(x, y, z, "pumpkin" if k < .6 else "melon")
            else:
                p.por(x, C, z, "farmland[moisture=7]").por(x, y, z, "wheat[age=7]" if (x + z) % 3 else "potatoes[age=7]" if k < .6 else "carrots[age=7]")
    for x in range(2, 13):
        if x != 7:
            p.por(x, C - 1, 8, "mud")
    p.por(4, C, 8, "jungle_planks").por(10, C, 8, "jungle_planks")
    # quem cuida da roça guarda aqui a colheita
    p.encher((6, C, 0), (8, C, 2), BRANCA)
    p.por(2, y, 1, "barrel[facing=up]").por(2, y + 1, 1, c.flores[0]).por(3, y, 1, "composter[level=7]").por(12, y, 1, "hay_block[axis=x]").por(12, y + 1, 1, "hay_block[axis=z]").por(11, y, 1, "pumpkin")
    banco(p, 4, y, 1, "north", "jungle"), lampiao(p, E, 5, y, 0), lampiao(p, E, 9, y, 0)
    albarrada(p, [(0, z) for z in range(3, 15)] + [(14, z) for z in range(3, 15)] + [(x, 14) for x in range(1, 14) if x != 7], s=9)
    mato(p, 23)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 7, y, 7).marcar("ponto", 7, y, 13)
    return p.fechar()


def pomar_de_cacau(c):
    """O cacau cresce à sombra das árvores grandes. A fruta aberta seca na esteira e vai para a pedra de moer: daí sai o chocolate da vila."""
    p, y = Peca(15, 15, 15), C + 1
    caminho(p, 6, 0, 8, 13), caminho(p, 3, 7, 12, 8)
    ramon(p, 2, y, 12, 1, 6), ramon(p, 12, y, 3, 3, 6)
    for i, (x, z) in enumerate(((3, 3), (12, 12), (1, 9), (4, 13))):            # longe de z = 5 e 6: é onde a peça da cidade se reparte
        cacaueiro(p, x, y, z, i, 3)
    for x in (10, 11):                                                          # a esteira de secar
        for z in (9, 10):
            p.por(x, y, z, "jungle_slab[type=top]").por(x, y + 1, z, "brown_carpet")
    p.por(9, y, 11, "composter[level=7]").por(4, y, 6, "stonecutter[facing=south]").por(3, y, 6, "barrel[facing=up]").por(3, y + 1, 6, c.flores[0]).por(5, y, 12, "barrel[facing=up]")
    banco(p, 5, y, 9, "east", "jungle"), banco(p, 5, y, 10, "east", "jungle"), banco(p, 9, y, 4, "west", "jungle")
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 13)
    albarrada(p, [(x, 14) for x in range(0, 15)] + [(0, z) for z in (0, 1, 2, 3)] + [(14, z) for z in range(8, 14)], s=11)
    mato(p, 27)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 6, y, 7).marcar("ponto", 8, y, 12)
    return p.fechar()


def casa_das_ervas(c):
    """A casa das ervas: na frente, o rancho com as folhas penduradas de cabeça para baixo; atrás, a casa oval. O chá é escolhido pelo cheiro."""
    p, y, k = Peca(13, 17, 16), C + 1, E.cores.index(c)
    na(p, c, 6, 11, 1, 4, 6, 0, 0, "ervas", 1, tras=False, semente=k + 5)
    rancho(p, 2, 1, 10, 5, y, meio=(4, 8))
    banca(p, "benzedeira", 4, y, 3)
    p.por(3, y, 3, "jungle_slab[type=top]").por(3, y + 1, 3, "potted_flowering_azalea_bush").por(5, y, 3, "jungle_slab[type=top]").por(5, y + 1, 3, "potted_fern")
    for x, q in ((3, "hanging_roots"), (5, "hanging_roots"), (7, "hanging_roots"), (9, "hanging_roots")):
        p.por(x, y + 2, 3, q)
    p.por(9, y, 4, "barrel[facing=up]").por(9, y + 1, 4, c.flores[0]).por(10, y, 4, "water_cauldron[level=3]").por(9, y, 2, "decorated_pot")
    caminho(p, 5, 0, 7, 0), caminho(p, 6, 6, 6, 6)
    # os canteiros: cada folha para uma dor
    canteiro(p, 0, 7, 1, 12, y, "allium*2|oxeye_daisy*2|fern|azure_bluet", k, .85), canteiro(p, 11, 7, 12, 12, y, "orange_tulip*2|poppy|fern*2|lily_of_the_valley", k + 1, .85)
    horta_no_alto(p, 10, 12, y, 14, k), palmeira_de_telhado(p, 1, y, 14, k), lampiao(p, E, 11, y, 0), banco(p, 2, y, 0, "north", "jungle")
    mato(p, 29)
    p.marcar("ponto", 6, y, 1)
    return p.fechar()


def poco_azul(c):
    """O poço natural (cenote): o teto da gruta caiu há muito tempo, e a água de baixo ficou à vista, azul e fria. À tarde a vila inteira vem molhar o pé."""
    p, y = Peca(17, 14, 17), C + 1
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - 8, z - 9) + (acaso(x // 2, 0, z // 2, 5) - .5) * .9
            if d < 4.6:                                                         # a água, funda no meio
                fundo = 0 if d < 3 else 1
                p.por(x, 0, z, "calcite").encher((x, 1, z), (x, C, z), "water")
                if fundo:
                    p.por(x, 1, z, "calcite")
            elif d < 6.4:
                p.encher((x, 0, z), (x, C - 1, z), "calcite").por(x, C, z, sortear("calcite*3|mossy_cobblestone*3|moss_block*2|smooth_sandstone", acaso(x, 1, z, 6)))
                if acaso(x, 2, z, 6) < .2 and z > 5:
                    p.por(x, y, z, sortear("mossy_cobblestone_slab[type=bottom]*2|moss_carpet*3", acaso(x, 3, z, 6)))
            elif d < 7.6 and z > 4:
                p.por(x, C, z, BRANCA if acaso(x, 4, z, 6) < .5 else "moss_block")
    p.encher((7, C, 0), (9, C, 4), BRANCA)
    # a escadinha de pedra que entra na água
    for h, z in enumerate((5, 6)):
        for x in (7, 8, 9):
            p.encher((x, 0, z), (x, C - 1 - h, z), "calcite").por(x, C - h, z, "smooth_sandstone_stairs[facing=north%s]" % (",waterlogged=true" if h else ""))
    for x, z in ((6, 8), (10, 11), (9, 8), (5, 10), (8, 12)):
        p.por(x, y, z, "lily_pad") if (p.ver(x, C, z) or ("",))[0] == "minecraft:water" else None
    # a pedra de pular, a árvore de raiz comprida e os bancos
    ramon(p, 2, y, 13, 3, 5), flamboiã(p, 14, y, 4, 2), palmeira_de_telhado(p, 14, y, 14, 1), palmeira_de_telhado(p, 2, y, 3, 2)
    for x, z, lado in ((1, 7, "east"), (1, 9, "east"), (15, 8, "west"), (15, 10, "west"), (6, 16, "north"), (10, 16, "north")):
        banco(p, x, y, z, lado, "jungle")
    p.por(15, y, 9, "white_wool").por(15, y + 1, 9, "light_blue_carpet").por(1, y, 8, "barrel[facing=up]").por(1, y + 1, 8, c.flores[0])
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    mato(p, 31, .35)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 6, y, 3).marcar("ponto", 10, y, 3).marcar("ponto", 8, y, 2)
    return p.fechar()


# ------------------------------------------------------------------ as plantas da Prancheta: sem capacho, banca nem poleiro
def casinha_de_palma(c):
    """A casinha de palma: uma na de verdade, só que menor. Porta na frente, porta atrás, e o vento faz o resto."""
    p, y, k = Peca(9, 15, 9), C + 1, E.cores.index(c)
    beira, chao = oval(4, 4, 0, 4, "x"), oval(4, 4, 0, 3, "x")
    roda = anel(chao)
    for x, z in chao:
        p.encher((x, 0, z), (x, C, z), E.base if (x, z) in roda else E.piso)
        if (x, z) not in roda:
            p.encher((x, y, z), (x, y + 7, z), "air")
    topo = palmar(p, beira, 4, y + 3, 6)
    cumeeira(p, topo, [(3, 4), (4, 4), (5, 4)])
    for x, z in roda:
        p.por(x, y, z, PEDRA).encher((x, y + 1, z), (x, y + 2, z), CAL if k % 2 == 0 else _vara).por(x, y + 3, z, "stripped_jungle_wood")
    for z, lado in ((1, "north"), (7, "south")):
        for x in (3, 5):
            p.encher((x, y, z), (x, y + 1, z), c.faixa)
        p.encher((3, y + 2, z), (5, y + 2, z), ESTEIO + "[axis=x]"), porta(p, 4, y, z, lado, c.porta)
    p.encher((2, y + 3, 4), (6, y + 3, 4), ESTEIO + "[axis=x]").por(4, y + 2, 4, "lantern[hanging=true]")
    cama(p, 2, y, 4, "south", c.pano), p.por(6, y, 4, "chest[facing=west]").por(6, y, 5, "crafting_table").por(6, y, 3, "barrel[facing=up]").por(6, y + 1, 3, c.flores[0]).por(4, y, 4, c.pano + "_carpet")
    p.por(4, C, 0, BRANCA).por(4, C, 8, BRANCA)
    return p


def abrigo_das_abelhas(c):
    """O abrigo das abelhas: quatro esteios, um telhado de palma e os troncos ocos deitados em pilha. É a planta de quem quer mel sem levar ferroada."""
    p, y = Peca(9, 12, 7), C + 1
    for x in range(1, 8):
        for z in range(1, 6):
            p.por(x, C, z, BRANCA if x in (1, 7) or z in (1, 5) else "smooth_sandstone")
    rancho(p, 1, 1, 7, 5, y, piso=False)
    p.por(4, y + 3, 3, ESTEIO + "[axis=x]").encher((1, y + 3, 3), (7, y + 3, 3), ESTEIO + "[axis=x]").por(4, y + 2, 3, "lantern[hanging=true]")
    colmeias(p, 2, y, 4, 3, 4)
    p.por(6, y, 4, "barrel[facing=up]").por(6, y + 1, 4, c.flores[0]).por(2, y, 2, "crafting_table")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:sparse_jungle", "minecraft:jungle")
CASAS = dict(casa_e_cozinha=casa_e_cozinha, casa_da_bordadeira=casa_da_bordadeira, casa_do_abelheiro=casa_do_abelheiro, casa_de_pedra=casa_de_pedra)
GRANDES = dict(paiol_de_milho=paiol_de_milho, quintal_da_familia=quintal_da_familia)
MARCO = arco_das_duas_casas
TERREIRO = terreiro_do_ramon
VERDES = dict(milpa=milpa, pomar_de_cacau=pomar_de_cacau)
BENZEDEIRA = casa_das_ervas
PRACINHA = poco_azul
PLANTAS = dict(casinha_de_palma=casinha_de_palma, abrigo_das_abelhas=abrigo_das_abelhas)
