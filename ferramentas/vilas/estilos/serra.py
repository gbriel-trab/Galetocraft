"""Serra do casario: casa branca de pé de pedra, cada porta e cada janela de uma cor, telhado comprido de ponta virada, sacada de ferro e
lampião na parede.

O chão sobe e desce, e isso é a graça dela: escadinha, muro de arrimo com musgo, rua de pedra redonda com uma faixa lisa no meio, água de
bica, samambaia e ipê.
"""
from ..kit import *
from ..pecas import OPOSTO, Peca
from ..tracado import RUA, fim_de_rua, placa, plantar

REDONDA = mistura("cobblestone*6|mossy_cobblestone*2|andesite*2|stone*2")         # a pedra da rua, o pé de moleque
MURO = mistura("cobblestone*5|mossy_cobblestone*3|stone*2|andesite")              # pé de casa e arrimo
LISA = mistura("stone_bricks*4|polished_andesite*2|andesite")                     # calçada e faixa do meio da rua
SABAO = "tuff_bricks"                                                             # a pedra-sabão dos cantos e das molduras
FOLHAGEM = "fern*5|short_grass*2|pink_petals*2|azure_bluet|lily_of_the_valley"
IPE = "cherry_leaves[persistent=true]"


# ------------------------------------------------------------------ as plantas do lugar
def _livre(p, x, y, z):
    return p.dentro(x, y, z) and not p.na_roda(x, z) and p.ver(x, y, z) is None


def _vazio(p, x, y, z):
    return (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air"


def nuvem(p, cx, cy, cz, r, alto, folha, semente, falha=.3):
    """Um tufo de copa achatado, de barriga reta."""
    for x in range(int(cx - r - 1), int(cx + r + 2)):
        for z in range(int(cz - r - 1), int(cz + r + 2)):
            for h in range(alto + 1):
                d = math.hypot(x - cx, z - cz) / (r * (1 - .55 * (h / (alto + .5)) ** 1.6))
                if d <= 1 and (d < .7 or acaso(x, cy + h, z, semente) > falha) and _livre(p, x, cy + h, z):
                    p.por(x, cy + h, z, folha)


def ipe_da_serra(p, x, y, z, semente=1, alto=5, raio=2.9, barba=.16, petalas=True):
    """Ipê-rosa de beira de barranco: tronco torto, a copa em nuvens de alturas diferentes, barba-de-velho pendurada e o chão coberto de flor."""
    s = semente % 4
    dx, dz = tuple(PASSO.values())[s]
    meio = y + alto // 2
    p.encher((x, y, z), (x, meio, z), "cherry_wood[axis=y]")
    if _livre(p, x + dx, meio, z + dz):                                           # o joelho do tronco
        p.por(x + dx, meio, z + dz, "cherry_wood[axis=y]")
    for h in range(meio, y + alto + 1):
        if _livre(p, x + dx, h, z + dz) or h == meio:
            p.por(x + dx, h, z + dz, "cherry_wood[axis=y]")
    galhos = [(-dx * 2 + dz, meio + 1, -dz * 2 + dx, raio * .66), (dz * 2 - dx, meio + 2, -dx * 2 - dz, raio * .7)]
    for a, h, b, _ in galhos:
        for t in (.5, 1):
            q = x + round(a * t), h, z + round(b * t)
            if _livre(p, *q):
                p.por(*q, "cherry_wood[axis=y]")
    nuvem(p, x + dx, y + alto, z + dz, raio, 2, IPE, semente)
    for a, h, b, r in galhos:
        nuvem(p, x + a, h + 1, z + b, r, 1, IPE, semente + 1)
    n = int(raio + 3)
    for a in range(-n, n + 1):
        for b in range(-n, n + 1):
            q = x + a, z + b
            folhas = [h for h in range(y + 2, y + alto + 2) if (p.ver(q[0], h, q[1]) or ("",))[0] == "minecraft:cherry_leaves"] if p.dentro(q[0], y, q[1]) else ()
            if folhas and acaso(q[0], 1, q[1], semente + 3) < barba and _livre(p, q[0], folhas[0] - 1, q[1]):
                fundo = folhas[0] - 2 if folhas[0] - 2 > y + 1 and acaso(q[0], 2, q[1], semente) < .5 and _livre(p, q[0], folhas[0] - 2, q[1]) else folhas[0] - 1
                for h in range(fundo, folhas[0]):
                    p.por(q[0], h, q[1], "pale_hanging_moss[tip=%s]" % str(h == fundo).lower())
            k = acaso(q[0], 0, q[1], semente + 9)
            if petalas and math.hypot(a, b) <= raio + 1 and k < .5 and _livre(p, q[0], y, q[1]) and p.gramado(q[0], y - 1, q[1]) and (y <= CHAO + 1 or p.ver(q[0], y - 1, q[1])):
                p.por(q[0], y, q[1], "pink_petals[facing=%s,flower_amount=%d]" % (GIRO[int(k * 97) % 4], 1 + int(k * 61) % 4))


def jabuticabeira(p, x, y, z, semente=1, raio=2.5):
    """Jabuticabeira: a fruta nasce grudada no tronco, de alto a baixo (menos na altura do peito de quem senta no banco dela)."""
    def cabe(*q):
        return _livre(p, *q) and not (p.ver(q[0], q[1] - 1, q[2]) or ("",))[0].endswith("_stairs")

    lados = list(PASSO.values())
    (a, b), (c, d) = lados[semente % 4], lados[(semente + 1) % 4]
    tronco = [q for q in [(x, y + k, z) for k in range(4)] + [(x + a, y + 3, z + b), (x + c, y + 3, z + d), (x + c, y + 4, z + d)] if cabe(*q)]
    for q in tronco:
        p.por(*q, "stripped_jungle_log[axis=y]")
    bola(p, x, y + 4.2, z, raio, raio * .78, raio, "azalea_leaves[persistent=true]", semente, .25)
    for k in range(3):                                                           # em cada altura, só em duas faces opostas: duas frutas lado a lado parecem dois olhos
        for lado, (dx, dz) in PASSO.items():
            q = x + dx, y + k, z + dz
            if (x, y + k, z) in tronco and (dx != 0) == (k % 2 == 1) and cabe(*q):
                p.por(*q, sortear("polished_blackstone_button*3|crimson_button", acaso(*q, semente)) + "[face=wall,facing=%s]" % lado)


# ------------------------------------------------------------------ o telhado de canal
class Canal(Telhado):
    """Telha de canal: as fileiras descem da cumeeira ao beiral, uma clara e uma escura, o espigão é de outra cor e as pontas do beiral viram para cima."""
    FILEIRAS = "brick*7|granite", "mangrove*3|brick*2|granite"
    ESPIGAO = "granite*3|polished_granite"

    def __init__(self, e, telha=None, cumeeira=None):
        super().__init__(e, telha, cumeeira)
        self.quinas, self.pontas = set(), set()

    def quatro_aguas(self, x0, x1, z0, z1, y, perfil):
        for i in range(len(perfil)):
            if x0 + i <= x1 - i and z0 + i <= z1 - i:
                self.quinas |= {(a, b) for a in (x0 + i, x1 - i) for b in (z0 + i, z1 - i)}
        self.pontas |= {(a, b, y) for a in (x0, x1) for b in (z0, z1)}
        return super().quatro_aguas(x0, x1, z0, z1, y, perfil)

    def duas_aguas(self, x0, x1, z0, z1, y, frente, fundo, eixo="x"):
        topo = super().duas_aguas(x0, x1, z0, z1, y, frente, fundo, eixo)
        self.pontas |= {(a, b, self.c[a, b][1]) for a in (x0, x1) for b in (z0, z1) if self.c[a, b][2] == "b"}
        return topo

    def _nome(self, x, y, z, lado):
        k = acaso(x, y, z, 7)
        if lado is None or (x, z) in self.quinas:
            return sortear(self.ESPIGAO, k)
        return sortear(self.FILEIRAS[(x if lado in ("south", "north") else z) % 2], k)

    def por(self, p, cheias=()):
        cheias = set(cheias)
        for (x, z), (_, y, tipo, lado) in self.c.items():
            n = self._nome(x, y, z, lado)
            cheio = n + "_planks" if n in MADEIRAS else CHEIO.get(n, n)
            if tipo == "c":
                p.por(x, y, z, cheio).por(x, y + 1, z, n + "_slab[type=bottom]")
            elif tipo in "eE":
                if tipo == "E":
                    p.por(x, y, z, cheio)
                p.por(x, y + (tipo == "E"), z, "%s_stairs[facing=%s]" % (n, lado))
            else:
                alto = tipo == "t" or (x, z, y) in self.pontas
                p.por(x, y, z, "%s_slab[type=%s]" % (n, "double" if tipo == "t" and (x, z) in cheias else "top" if alto else "bottom"))
        return self


def anel(x0, x1, z0, z1):
    """Os lugares em cima das quatro paredes: ali a telha fecha a fresta."""
    return {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if x in (x0, x1) or z in (z0, z1)}


def cachorros(p, x0, x1, z0, z1, y, lados=GIRO, madeira="dark_oak"):
    """As pontas dos caibros aparecendo embaixo do beiral, uma sim, uma não. As paredes vão de (x0, z0) a (x1, z1); y é a última fileira delas."""
    for lado in lados:
        dx, dz = PASSO[lado]
        for i in range(0, (x1 - x0 if dz else z1 - z0) + 1, 2):
            x, z = (x0 + i, (z0 if dz < 0 else z1) + dz) if dz else ((x0 if dx < 0 else x1) + dx, z0 + i)
            if _vazio(p, x, y, z):
                p.por(x, y, z, "%s_stairs[facing=%s,half=top]" % (madeira, OPOSTO[lado]))


# ------------------------------------------------------------------ partes das casas
def cunhais(p, x0, x1, z0, z1, y0, y1, bloco=SABAO):
    """Os quatro cantos de pedra, com uma pedra lavrada na ponta."""
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y0, z), (x, y1, z), bloco).por(x, y1, z, "chiseled_tuff_bricks")


def tintas(c):
    """As quatro cores da serra, a da casa primeiro: cada porta e cada janela usa uma."""
    i = E.cores.index(c)
    return [E.cores[(i + k) % len(E.cores)] for k in range(len(E.cores))]


def vao(p, c, x, y, z, lado, larg=1, alt=2, vaso=True, folhas=True, k=0):
    """Janela com a verga da cor dela."""
    janela(p, E, c, x, y, z, lado, larg, alt, vaso, folhas, k)
    ex, ez = (1, 0) if PASSO[lado][1] else (0, 1)
    for i in range(larg):
        p.por(x + ex * i, y + alt, z + ez * i, c.faixa)


def entrada(p, c, x, y, z, lado="north", alto=1, mao="left"):
    """Porta no meio de uma moldura larga da cor dela, com um vidro por cima. alto: quantos blocos a moldura passa da porta."""
    ex, ez = (1, 0) if PASSO[lado][1] else (0, 1)
    for i in (-1, 1):
        p.encher((x + i * ex, y, z + i * ez), (x + i * ex, y + 1 + alto, z + i * ez), c.faixa)
    porta(p, x, y, z, lado, c.porta, mao)
    p.encher((x, y + 2, z), (x, y + 1 + alto, z), c.faixa)
    if alto > 1:
        p.por(x, y + 2, z, E.vidro)


def sacada(p, c, x, y, z, lado="north", larg=1):
    """Porta que dá para uma sacadinha de ferro. (x, z) é a porta (a de menor x ou z, se forem duas); y, onde se pisa."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i in range(larg):
        a, b = x + ex * i, z + ez * i
        porta(p, a, y, b, lado, c.porta, "left" if i == 0 else "right")
        p.por(a, y + 2, b, E.vidro).por(a, y + 3, b, c.faixa)
    for i in range(-1, larg + 1):
        a, b = x + ex * i + dx, z + ez * i + dz
        p.por(a, y - 1, b, "dark_oak_stairs[facing=%s,half=top]" % OPOSTO[lado] if i in (-1, larg) else "dark_oak_slab[type=top]").por(a, y, b, "iron_bars")


def lampiao_de_parede(p, x, y, z, lado="north"):
    """Braço de ferro na parede com o lampião pendurado. (x, z) é a parede e y a altura da luz."""
    dx, dz = PASSO[lado]
    p.por(x + dx, y + 1, z + dz, "iron_bars").por(x + dx, y, z + dz, E.luz + "[hanging=true]")


def fogao_a_lenha(p, x, y, z, lado="north", passo=1):
    """Fogão caiado: a boca acesa no meio, a chapa em cima e a panela do lado. (x, z) é a boca; passo diz para que lado ele cresce."""
    ex, ez = (1, 0) if PASSO[lado][1] else (0, 1)
    p.por(x, y, z, "smoker[facing=%s,lit=true]" % lado).por(x, y + 1, z, "heavy_weighted_pressure_plate")
    p.por(x + ex * passo, y, z + ez * passo, "white_concrete").por(x + ex * passo, y + 1, z + ez * passo, "decorated_pot")


def filtro(p, x, y, z):
    """O filtro de barro: a água fresca da casa."""
    p.por(x, y, z, "terracotta").por(x, y + 1, z, "decorated_pot")


def bica(p, x, y, z, lado):
    """Bica de quintal: a torneira na pedra, o tacho cheio embaixo e samambaia dos lados. (x, z) é o tacho; a parede de pedra fica atrás dele."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i, h in ((-1, 0), (0, 1), (1, 0)):
        p.encher((x - dx + ex * i, y, z - dz + ez * i), (x - dx + ex * i, y + h, z - dz + ez * i), MURO)
    p.por(x - dx, y + 2, z - dz, "cobblestone_slab[type=bottom]")
    for i, planta in ((-1, "potted_fern"), (1, "moss_carpet")):
        p.por(x - dx + ex * i, y + 1, z - dz + ez * i, planta)
    p.por(x, y, z, "water_cauldron[level=3]").por(x, y + 1, z, "tripwire_hook[facing=%s]" % lado)


def piano(p, x, y, z, lado):
    """Piano de parede, de duas casas: o corpo escuro, as teclas brancas na prateleira da frente e o banquinho. (x, z) é o corpo, de menor x ou z."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i in (0, 1):
        a, b = x + ex * i, z + ez * i
        p.encher((a, y, b), (a, y + 1, b), "dark_oak_planks").por(a, y + 2, b, "dark_oak_slab[type=bottom]" if i else "candle[candles=3,lit=true]")
        p.por(a + dx, y, b + dz, "dark_oak_stairs[facing=%s,half=top]" % OPOSTO[lado]).por(a + dx, y + 1, b + dz, "white_carpet")
    p.por(x + dx * 2, y, z + dz * 2, "dark_oak_slab[type=bottom]")


def comer(p, x, y, z, flor):
    mesa(p, E, x, y, z, flor)
    assento(p, x - 1, y, z, "east", E.madeira)
    assento(p, x + 1, y, z, "west", E.madeira)


# ------------------------------------------------------------------ o terreno
def murada(p, pontos, y, semente=1, quinas=()):
    """O muro de pedra que segura a terra: desce até o fundo da peça e, em cima, leva uma mureta com musgo, samambaia e vaso. É ele que aparece para
    quem olha de baixo. y: a altura da mureta."""
    for i, (x, z) in enumerate(pontos):
        p.encher((x, 0, z), (x, y - 1, z), MURO)
        k = acaso(x, y, z, semente)
        if (x, z) in quinas or i % 5 == 0:
            p.por(x, y, z, MURO).por(x, y + 1, z, "potted_fern" if k < .3 else "moss_carpet" if k < .6 else "cobblestone_slab[type=bottom]")
        else:
            p.por(x, y, z, "mossy_cobblestone_wall" if k < .4 else "cobblestone_wall")


def arrimo(p, x0, x1, z0, z1, semente=1, y=CHAO + 1):
    """A murada dos dois lados e do fundo de um quintal."""
    beira = [(x0, z) for z in range(z0, z1)] + [(x, z1) for x in range(x0, x1 + 1)] + [(x1, z) for z in range(z1 - 1, z0 - 1, -1)]
    murada(p, beira, y, semente, ((x0, z0), (x1, z0), (x0, z1), (x1, z1)))


def primavera(p, pontos, y0, y1, semente=1, cheio=.7):
    """Trepadeira florida encostada na parede branca. pontos: os lugares (x, z) do lado de fora; ela rareia para cima."""
    for x, z in pontos:
        for y in range(y0, y1 + 1):
            k = acaso(x, y, z, semente)
            if k < cheio * (1.25 - .6 * (y - y0) / max(1, y1 - y0)) and _vazio(p, x, y, z):
                p.por(x, y, z, "flowering_azalea_leaves[persistent=true]" if k < cheio * .8 else "azalea_leaves[persistent=true]")


def samambaias(p, x0, z0, x1, z1, y, semente=1, cheio=.75):
    canteiro(p, x0, z0, x1, z1, y, FOLHAGEM, semente, cheio)


E = Estilo(
    id="serra",
    cores=[Cor("blue_concrete", "warped_door", "warped_trapdoor", ("potted_red_tulip", "potted_oxeye_daisy", "potted_poppy"), "blue"),
           Cor("red_concrete", "mangrove_door", "mangrove_trapdoor", ("potted_white_tulip", "potted_azure_bluet", "potted_pink_tulip"), "red"),
           Cor("dark_prismarine", "waxed_oxidized_copper_door", "waxed_oxidized_copper_trapdoor", ("potted_orange_tulip", "potted_pink_tulip", "potted_dandelion"), "green"),
           Cor("yellow_terracotta", "birch_door", "birch_trapdoor", ("potted_red_tulip", "potted_allium", "potted_cornflower"), "yellow")],
    parede="white_concrete",
    telha=Telha("brick*5|mangrove*2|granite"),
    cumeeira=Telha("granite*3|polished_granite"),
    madeira="dark_oak", esteio="stripped_dark_oak_log",
    base=MURO,
    piso=mistura("spruce_planks*4|dark_oak_planks"),
    ladrilho=mistura("tuff_bricks*3|polished_tuff|stone_bricks"),
    capa="tuff_brick",
    rua=REDONDA, pedra=LISA,
    roda=mistura("packed_mud"), risco=mistura("tuff_bricks"),
    aro=mistura("stone_bricks*3|tuff_bricks*2|mossy_stone_bricks"),
    terra=MURO,
    jardim=FOLHAGEM + "|pink_tulip|cornflower",
    arbusto="azalea|flowering_azalea|large_fern",
    moita="flowering_azalea|azalea|large_fern",
    mato="fern*5|short_grass*4|large_fern*2|pink_petals*2",
    beira="fern*5|short_grass*3|pink_petals*3|azalea|lily_of_the_valley",
    mureta="cobblestone*3|mossy_cobblestone*2|stone_bricks",
    sebe="azalea_leaves[persistent=true]*9|flowering_azalea_leaves[persistent=true]*8",
    pe="stone_brick_wall", guia="tuff_brick*3|stone_brick*3|mossy_stone_brick*2",
    degrau="cobblestone_stairs", degrau_da_cidade="stone_brick_stairs", aterro="cobblestone", arrimo="mossy_cobblestone", estaca="stripped_dark_oak_log",
    abre=("sitio",),
    arvore=lambda p, x, y, z, s: ipe_da_serra(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: jabuticabeira(p, x, y, z, s),
    alta=lambda p, x, y, z, s: ipe_da_serra(p, x, y, z, s, 6),
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_do_arco(c):
    """Sobradinho estreito com um arco de pedra embaixo: da rua se vê, do outro lado dele, o pátio com o ipê."""
    e, C = E, CHAO
    p = Peca(13, 24, 20)
    F, S = C + 1, C + 6
    a, b, d, g = tintas(c)
    alicerce(p, e, 1, 3, 11, 9), alicerce(p, e, 5, 10, 11, 13)
    p.encher((4, F, 3), (11, F, 9), e.base).encher((5, F, 10), (11, F, 13), e.base).encher((5, F, 4), (10, F, 8), e.piso).encher((6, F, 9), (10, F, 12), e.piso)
    # embaixo: a sala de um lado e, do outro, a passagem
    p.paredes((4, F + 1, 3), (11, S, 9), e.parede).encher((5, F + 1, 4), (10, S - 1, 8), "air")
    p.encher((1, F, 3), (1, F, 9), e.base).encher((1, F + 1, 3), (1, S, 9), e.parede)
    p.encher((2, C, 3), (3, C, 9), REDONDA).encher((2, C + 1, 3), (3, S - 1, 9), "air")
    p.encher((1, S, 3), (11, S, 9), e.parede).encher((2, S, 4), (10, S, 8), e.piso)
    p.paredes((1, S + 1, 3), (11, S + 4, 9), e.parede).encher((2, S + 1, 4), (10, S + 4, 8), "air")
    cunhais(p, 1, 11, 3, 9, C + 1, S + 4)
    for z in (3, 9):
        p.encher((4, C + 1, z), (4, S - 1, z), SABAO).encher((2, S, z), (3, S, z), "chiseled_tuff_bricks")
        p.por(2, S - 1, z, "tuff_brick_stairs[facing=west,half=top]").por(3, S - 1, z, "tuff_brick_stairs[facing=east,half=top]")
    p.por(3, S - 1, 6, e.luz + "[hanging=true]")
    # a cozinha baixa, nos fundos
    p.encher((6, F + 1, 10), (10, F + 3, 12), "air")
    for x in (5, 11):
        p.encher((x, F + 1, 10), (x, F + 2, 13), e.parede)
    p.encher((5, F + 1, 13), (11, F + 2, 13), e.parede).encher((8, F + 1, 9), (9, F + 3, 9), "air")
    k = Canal(e)
    k.agua(range(4, 13), range(10, 15), F + 3, "btbtb", "north")
    k.por(p, {(x, 13) for x in range(5, 12)} | {(x, z) for x in (5, 11) for z in range(10, 14)})
    k.oitao(p, (5, 11), range(10, 13), F + 3)
    chamine(p, e, 10, 12, F + 1, F + 6, "tuff_bricks")
    t = Canal(e)
    t.quatro_aguas(0, 12, 2, 10, S + 5, "btee")
    t.por(p, anel(1, 11, 3, 9))
    cachorros(p, 1, 11, 3, 9, S + 4)
    # a frente: porta e janela embaixo, janela, janela e sacada em cima, cada uma de uma cor
    p.encher((0, C, 0), (12, C, 2), e.pedra)
    p.encher((8, F, 2), (10, F, 2), SABAO).encher((8, F, 1), (10, F, 1), "tuff_brick_stairs[facing=south]")
    entrada(p, a, 9, F + 1, 3)
    capacho(p, 9, F + 1, 2, gente=2)
    p.por(10, F + 1, 2, a.flores[0]).por(8, F + 1, 2, "potted_fern")
    vao(p, b, 6, F + 2, 3, "north", folhas=False)
    vao(p, d, 3, S + 2, 3, "north")
    vao(p, g, 6, S + 2, 3, "north", folhas=False, k=1)
    sacada(p, b, 9, S + 1, 3)
    lampiao_de_parede(p, 4, F + 3, 3)
    # lados e fundo
    vao(p, g, 11, F + 2, 6, "east"), vao(p, d, 11, S + 2, 6, "east", k=1), vao(p, b, 1, S + 2, 6, "west", k=2)
    p.encher((1, C + 2, 6), (1, C + 3, 6), "iron_bars")
    vao(p, g, 3, S + 2, 9, "south"), vao(p, a, 8, S + 2, 9, "south", k=2)
    porta(p, 5, F + 1, 11, "west", a.porta)
    p.por(4, F, 11, "cobblestone_stairs[facing=east]")
    janela(p, e, b, 8, F + 2, 13, "south", folhas=False, vaso=False)
    # o pátio
    p.encher((1, C, 10), (4, C, 14), REDONDA)
    for x in (0, 12):
        p.encher((x, C, 3), (x, C, 9), "moss_block")
    primavera(p, [(0, z) for z in range(3, 6)], C + 1, C + 6, 3)
    samambaias(p, 0, 3, 0, 9, C + 1, 3, .8), samambaias(p, 12, 3, 12, 9, C + 1, 4, .8)
    arrimo(p, 0, 12, 10, 19, 5)
    ipe_da_serra(p, 3, C + 1, 16, 2, 5, 2.6)
    banco(p, 1, C + 1, 11, "east", e.madeira), banco(p, 1, C + 1, 12, "east", e.madeira)
    p.encher((7, C, 15), (10, C + 1, 18), MURO)                                  # a horta, num canteiro alto de pedra
    roca(p, 8, 16, 9, 17, C + 1, ("beetroots[age=3]", "carrots[age=7]"))
    p.por(10, C + 2, 15, "potted_azalea_bush").por(7, C + 2, 18, "potted_fern")
    # dentro
    for i in range(5):
        if i:
            p.encher((5, F + 1, 4 + i), (5, F + i, 4 + i), e.madeira + "_planks")
        p.por(5, F + 1 + i, 4 + i, e.madeira + "_stairs[facing=south]")
    p.encher((5, S, 5), (5, S, 7), "air")
    for x in (4, 6):
        p.encher((x, S + 1, 5), (x, S + 1, 7), e.cerca)
    comer(p, 8, F + 1, 6, a.flores[0])
    filtro(p, 10, F + 1, 4)
    tapete(p, 7, 5, 9, 7, F + 1, a.pano, "white")
    fogao_a_lenha(p, 10, F + 1, 11, "west", -1)
    p.por(6, F + 1, 12, "water_cauldron[level=3]").por(7, F + 1, 12, "crafting_table")
    prateleira(p, e, 8, F + 3, 4, "south", "bread", "bowl", "honey_bottle")
    pano_de_parede(p, 6, F + 3, 8, "north", b.pano)
    luz(p, 8, S, 6)
    cama(p, 2, S + 1, 7, "south", a.pano), cama(p, 3, S + 1, 7, "south", "white")
    bau(p, 2, S + 1, 4, "south")
    p.por(4, S + 1, 4, "bookshelf").por(4, S + 2, 4, "potted_fern")
    tapete(p, 7, 5, 10, 7, S + 1, a.pano, "white")
    p.por(10, S + 1, 8, "loom[facing=north]").por(7, S + 1, 8, "bookshelf").por(7, S + 2, 8, "candle[candles=3,lit=true]")
    pano_de_parede(p, 9, S + 3, 8, "north", a.pano)
    viga(p, e, 2, 10, S + 4, 6, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("ponto", 3, C + 1, 12).marcar("quintal", 5, C + 1, 15).marcar("porta", 4, F + 1, 11, "west")
    return p.fechar()


def sobrado(c):
    """A sede: sala embaixo, quartos em cima, sacada de ferro de fora a fora com uma porta de cada cor e, no alto do telhado, a camarinha, um quartinho só de janelas."""
    e, C = E, CHAO
    p = Peca(17, 28, 21)
    F, S, T = C + 1, C + 6, C + 11                                              # os dois pisos e a beira do telhado
    cores = tintas(c)
    alicerce(p, e, 1, 4, 15, 12), alicerce(p, e, 9, 13, 15, 16)
    p.encher((1, F, 4), (15, F, 12), e.base).encher((2, F, 5), (14, F, 11), e.piso).encher((9, F, 13), (15, F, 16), e.base).encher((10, F, 13), (14, F, 15), e.piso)
    p.paredes((1, F + 1, 4), (15, T, 12), e.parede).encher((2, F + 1, 5), (14, S - 1, 11), "air")
    p.encher((2, S, 5), (14, S, 11), e.piso).encher((2, S + 1, 5), (14, S + 4, 11), "air").encher((2, T, 5), (14, T, 11), e.piso)
    cunhais(p, 1, 15, 4, 12, F, S + 4)
    p.encher((1, C, 4), (15, C, 4), e.base)
    # telhado comprido: na frente ele cobre a sacada
    t = Canal(e)
    t.quatro_aguas(0, 16, 2, 13, T, "btbtee")
    t.por(p, anel(1, 15, 3, 12))
    t.oitao(p, range(1, 16), (4, 12), T)
    cachorros(p, 1, 15, 4, 12, S + 4)
    # a camarinha
    M = T + 1
    p.encher((6, M, 5), (10, M, 9), e.piso).paredes((6, M, 5), (10, M + 4, 9), e.parede).encher((7, M + 1, 6), (9, M + 5, 8), "air")
    for x in (6, 10):
        for z in (5, 9):
            p.encher((x, M, z), (x, M + 4, z), SABAO)
    for i, (x, z, lado) in enumerate(((8, 5, "north"), (10, 7, "east"), (8, 9, "south"), (6, 7, "west"))):
        k = cores[i]
        dx, dz = PASSO[lado]
        for j in (-1, 1):
            p.encher((x + (j if dz else 0), M + 2, z + (j if dx else 0)), (x + (j if dz else 0), M + 3, z + (j if dx else 0)), k.faixa)
        p.encher((x, M + 2, z), (x, M + 3, z), e.vidro)
        p.por(x + dx, M + 2, z + dz, k.flores[0]) if dz < 0 else None
    q = Canal(e)
    q.quatro_aguas(5, 11, 4, 10, M + 5, "bteb")
    q.pontas.clear()
    q.por(p, anel(6, 10, 5, 9))
    cachorros(p, 6, 10, 5, 9, M + 4)
    # a sacada corrida, em cima de mãos-francesas
    for x in (2, 5, 8, 11, 14):
        p.por(x, S - 1, 3, "dark_oak_stairs[facing=south,half=top]")
    p.encher((2, S, 2), (14, S, 3), "dark_oak_slab[type=top]").encher((2, S + 1, 2), (14, S + 1, 2), "iron_bars").por(2, S + 1, 3, "iron_bars").por(14, S + 1, 3, "iron_bars")
    for i, x in enumerate((2, 5, 8, 11, 14)):
        p.por(x, S + 2, 2, cores[i % 4].flores[i % 3])
    # quatro vãos embaixo e quatro em cima, um de cada cor
    for i, x in enumerate((12, 9, 6, 3)):
        k, j = cores[i], cores[(i + 2) % 4]
        for d, mao in ((0, "right"), (1, "left")):                               # a porta da sacada
            porta(p, x + d, S + 1, 4, "north", k.porta, mao)
            p.por(x + d, S + 3, 4, e.vidro).por(x + d, S + 4, 4, k.faixa)
        if x == 9:                                                              # a porta da rua, com a moldura de pedra
            p.encher((8, F + 1, 4), (11, F + 4, 4), SABAO).por(9, F + 4, 4, "chiseled_tuff_bricks").por(10, F + 4, 4, "chiseled_tuff_bricks")
            for d, mao in ((0, "right"), (1, "left")):
                porta(p, x + d, F + 1, 4, "north", c.porta, mao)
                p.por(x + d, F + 3, 4, e.vidro)
        else:
            p.encher((x, F + 1, 4), (x + 1, F + 4, 4), j.faixa).encher((x, F + 2, 4), (x + 1, F + 3, 4), e.vidro)
            for d in (0, 1):
                p.por(x + d, F + 1, 3, folha(j.folha, "north", False, "top")).por(x + d, F + 2, 3, j.flores[(i + d) % 3])
    p.encher((0, C, 0), (16, C, 3), e.pedra).encher((8, F, 3), (11, F, 3), SABAO).encher((8, F, 2), (11, F, 2), "tuff_brick_stairs[facing=south]")
    capacho(p, 9, F + 1, 3, gente=2)
    for x in (5, 8, 11):
        lampiao_de_parede(p, x, F + 3, 4)
    # lados e fundo
    for x, lado in ((1, "west"), (15, "east")):
        for i, z in enumerate((6, 10)):
            vao(p, cores[(i + 1) % 4], x, F + 2, z, lado, k=z)
            vao(p, cores[(i + 3) % 4], x, S + 2, z, lado, k=z + 1)
    for i, x in enumerate((3, 7, 11)):
        vao(p, cores[i], x, S + 2, 12, "south", k=x)
    vao(p, cores[2], 6, F + 2, 12, "south", k=1)
    # a cozinha
    p.encher((10, F + 1, 13), (14, F + 3, 15), "air")
    for x in (9, 15):
        p.encher((x, F + 1, 13), (x, F + 2, 16), e.parede)
    p.encher((9, F + 1, 16), (15, F + 2, 16), e.parede).encher((11, F + 1, 12), (12, F + 3, 12), "air").encher((11, F, 12), (12, F, 12), e.piso)
    a = Canal(e)
    a.agua(range(8, 17), range(13, 18), F + 3, "btbtb", "north")
    a.por(p, {(x, 16) for x in range(9, 16)} | {(x, z) for x in (9, 15) for z in range(13, 17)})
    a.oitao(p, (9, 15), range(13, 16), F + 3)
    chamine(p, e, 14, 15, F + 1, F + 7, "tuff_bricks")
    porta(p, 9, F + 1, 14, "west", cores[3].porta)
    p.por(8, F, 14, "cobblestone_stairs[facing=east]")
    janela(p, e, cores[1], 11, F + 2, 16, "south", larg=2, alt=1, folhas=False, k=1)
    # quintal: a jabuticabeira, a bica e a horta
    for x in (0, 16):
        p.encher((x, C, 4), (x, C, 12), "moss_block")
    primavera(p, [(16, z) for z in (4, 5)] + [(0, z) for z in (11, 12)], C + 1, C + 7, 5)
    samambaias(p, 0, 4, 0, 12, C + 1, 6, .8), samambaias(p, 16, 4, 16, 12, C + 1, 7, .8)
    arrimo(p, 0, 16, 13, 20, 8)
    p.encher((6, C, 13), (7, C, 19), REDONDA).encher((3, C, 13), (5, C, 13), REDONDA)
    jabuticabeira(p, 3, C + 1, 16, 1)
    bica(p, 6, C + 1, 19, "north")
    p.encher((9, C + 1, 18), (15, C + 1, 19), MURO)
    roca(p, 10, 18, 14, 19, C + 1, ("carrots[age=7]", "beetroots[age=3]", "potatoes[age=7]"))
    p.por(9, C + 2, 18, "potted_fern").por(15, C + 2, 19, "potted_azalea_bush")
    banco(p, 4, C + 1, 13, "south", e.madeira), banco(p, 3, C + 1, 13, "south", e.madeira)
    # embaixo: a sala, com a escada de lado no fundo e a estante debaixo dela
    for i in range(5):
        x = 9 - i
        if i:
            p.encher((x, F + 1, 11), (x, F + i, 11), "bookshelf" if i < 4 else e.madeira + "_planks")
        p.por(x, F + 1 + i, 11, e.madeira + "_stairs[facing=west]")
    p.encher((6, S, 11), (8, S, 11), "air")
    tapete(p, 3, 6, 7, 9, F + 1, c.pano, "white")
    for z in (7, 8):                                                             # sofá e mesinha
        assento(p, 2, F + 1, z, "east", e.madeira)
    mesa(p, e, 5, F + 1, 7, c.flores[1])
    pano_de_parede(p, 2, F + 3, 8, "east", c.pano), pano_de_parede(p, 14, F + 3, 8, "west", "white", cores[1].pano)
    # o piano da sala
    piano(p, 3, F + 1, 11, "north")
    comer(p, 13, F + 1, 8, c.flores[0])
    p.por(14, F + 1, 11, "barrel[facing=up]").por(14, F + 2, 11, "potted_fern")
    prateleira(p, e, 13, F + 3, 11, "north", "bread", "bowl", "honey_bottle")
    filtro(p, 14, F + 1, 5)
    luz(p, 5, S, 7), luz(p, 12, S, 8)
    # a cozinha
    fogao_a_lenha(p, 14, F + 1, 14, "west", -1)
    p.por(10, F + 1, 15, "crafting_table").por(11, F + 1, 15, "water_cauldron[level=3]").por(13, F + 1, 15, "barrel[facing=up]")
    # em cima: dois quartos e a subida da camarinha
    p.encher((8, S + 1, 5), (8, S + 4, 8), e.parede)
    for x in (6, 7, 8):
        p.por(x, S + 1, 10, e.cerca)
    p.por(9, S + 1, 10, e.cerca).por(9, S + 1, 11, e.cerca)
    cama(p, 13, S + 1, 8, "south", c.pano), cama(p, 12, S + 1, 8, "south", c.pano)
    cama(p, 3, S + 1, 7, "south", cores[1].pano), cama(p, 5, S + 1, 7, "south", cores[3].pano)
    bau(p, 14, S + 1, 11, "north")
    p.por(4, S + 1, 8, "bookshelf").por(4, S + 2, 8, "potted_fern").por(14, S + 1, 9, "bookshelf").por(14, S + 2, 9, "candle[candles=2,lit=true]")
    p.por(11, S + 1, 9, "loom[facing=west]")
    tapete(p, 10, 5, 13, 7, S + 1, c.pano, "white"), tapete(p, 3, 5, 6, 6, S + 1, cores[1].pano, "white")
    luz(p, 5, T, 7), luz(p, 12, T, 7)
    for y in range(S + 1, M + 1):
        p.por(9, y, 8, "ladder[facing=east]")
    p.por(7, M + 1, 8, "bookshelf").por(7, M + 2, 8, "potted_fern").por(7, M + 1, 6, "lectern[facing=east]").por(9, M + 1, 6, e.madeira + "_stairs[facing=north]")
    viga(p, e, 7, 9, M + 4, 7, 8)
    p.marcar("ponto", 3, C + 1, 1).marcar("ponto", 6, C + 1, 15).marcar("quintal", 5, C + 1, 18).marcar("porta", 8, F + 1, 14, "west")
    return p.fechar()


def forno_de_panela(p, x, y, z):
    """Forno de oleiro, de tijolo, com a boca acesa e fumaça. (x, z) é o meio de um 3 por 3; a boca olha para o norte."""
    p.encher((x - 1, y, z - 1), (x + 1, y + 1, z + 1), "bricks").por(x, y, z - 1, "blast_furnace[facing=north,lit=true]").por(x, y + 1, z - 1, "brick_stairs[facing=south,half=top]")
    for lado, (dx, dz) in PASSO.items():
        p.por(x + dx, y + 2, z + dz, "brick_stairs[facing=%s]" % OPOSTO[lado])
    for a in (-1, 1):
        for b in (-1, 1):
            p.por(x + a, y + 1, z + b, "granite_slab[type=bottom]")
    chamine(p, E, x, z, y + 2, y + 3, "bricks")


def casa_do_oleiro(c):
    """Casa de pé alto, em degrau: a escada de pedra sobe rente à parede até a porta, o telhado desce em dois tempos e, pela grade do porão, se
    veem as panelas de barro enfileiradas."""
    e, C = E, CHAO
    p = Peca(13, 20, 20)
    P = C + 3                                                                   # o piso do lado alto
    a, b, d, g = tintas(c)
    alicerce(p, e, 5, 4, 11, 12), alicerce(p, e, 1, 5, 4, 11), alicerce(p, e, 2, 2, 8, 3)
    # o lado alto, em cima do porão
    p.encher((5, C + 1, 4), (11, P, 12), e.base).encher((6, C, 5), (10, C, 11), e.ladrilho).encher((6, C + 1, 5), (10, C + 2, 11), "air").encher((6, P, 5), (10, P, 11), e.piso)
    p.paredes((5, P + 1, 4), (11, P + 4, 12), e.parede).encher((6, P + 1, 5), (10, P + 6, 11), "air")
    cunhais(p, 5, 11, 4, 12, C + 1, P + 4)
    # o lado baixo: a cozinha
    p.encher((1, C + 1, 5), (4, C + 1, 11), e.base).encher((2, C + 1, 6), (4, C + 1, 10), e.piso)
    p.encher((1, C + 2, 5), (4, C + 4, 11), e.parede).encher((2, C + 2, 6), (4, C + 6, 10), "air")
    for z in (5, 11):
        p.encher((1, C + 1, z), (1, C + 4, z), SABAO)
    k = Canal(e)
    k.agua(range(0, 5), range(4, 13), C + 5, "btbtb", "east")
    k.oitao(p, range(2, 5), (5, 11), C + 5)
    k.por(p, {(1, z) for z in range(5, 12)} | {(x, z) for x in range(1, 5) for z in (5, 11)})
    t = Canal(e)
    t.duas_aguas(4, 12, 3, 13, P + 5, "btbte", "btbte")
    t.oitao(p, (5, 11), range(4, 13), P + 5)
    t.por(p, anel(5, 11, 4, 12))
    cachorros(p, 5, 11, 4, 12, P + 4, ("north", "south"))
    p.por(11, P + 6, 8, e.vidro).por(11, P + 7, 8, d.faixa).por(5, P + 6, 8, e.vidro).por(5, P + 7, 8, g.faixa)
    # a frente: calçada, escada, patamar e a bica embaixo dele
    p.encher((0, C, 0), (12, C, 2), e.pedra).encher((0, C, 3), (12, C, 4), "moss_block")
    for i, (x, vaso) in enumerate(((2, "potted_fern"), (3, a.flores[1]), (4, b.flores[0]))):
        p.encher((x, C + 1, 3), (x, C + 1 + i, 3), MURO).por(x, C + 1 + i, 3, "stone_brick_stairs[facing=east]")
        p.encher((x, C + 1, 2), (x, C + 1 + i, 2), e.parede).por(x, C + 1, 2, MURO).por(x, C + 1 + i, 2, SABAO).por(x, C + 2 + i, 2, vaso)
    p.encher((5, C + 1, 2), (8, P, 3), MURO).encher((5, C + 2, 2), (8, C + 2, 2), e.parede).encher((5, P, 3), (7, P, 3), LISA).encher((5, P, 2), (8, P, 2), SABAO)
    for x in (5, 6, 7):
        p.por(x, P + 1, 2, "iron_bars")
    p.encher((8, C + 2, 2), (8, C + 3, 2), e.parede).encher((8, P + 1, 2), (8, P + 1, 3), SABAO).por(8, P + 2, 2, e.luz).por(8, P + 2, 3, g.flores[2])
    p.encher((6, C + 1, 2), (6, C + 2, 2), "air").por(6, C + 1, 2, "water_cauldron[level=3]").por(6, C + 2, 2, "tripwire_hook[facing=north]")
    p.por(6, P, 2, "chiseled_tuff_bricks").por(5, C + 1, 1, "potted_fern")
    p.encher((7, P + 1, 4), (7, P + 4, 4), SABAO).por(6, P + 4, 4, "chiseled_tuff_bricks").por(6, P + 3, 4, e.vidro)
    porta(p, 6, P + 1, 4, "north", a.porta)
    capacho(p, 6, P + 1, 3, gente=2)
    lampiao_de_parede(p, 5, P + 3, 4)
    # a janela em cima da grade do porão
    for x in (9, 10):
        p.encher((x, P + 1, 4), (x, P + 4, 4), b.faixa).encher((x, P + 2, 4), (x, P + 3, 4), e.vidro).encher((x, C + 1, 4), (x, C + 2, 4), "iron_bars")
        p.por(x, P + 1, 3, folha(b.folha, "north", False, "top")).por(x, P + 2, 3, b.flores[x % 3])
        p.por(x, C, 3, "moss_block").por(x, C + 1, 3, "pink_petals[facing=%s,flower_amount=4]" % GIRO[x % 4])
    p.por(11, C + 1, 3, "fern")
    vao(p, g, 3, C + 4, 5, "north", alt=1)
    samambaias(p, 1, 4, 4, 4, C + 1, 4, .9)
    # lados e fundo
    vao(p, d, 11, P + 2, 6, "east"), vao(p, a, 11, P + 2, 10, "east", k=1), vao(p, g, 8, P + 2, 12, "south", k=2)
    vao(p, b, 1, C + 3, 7, "west", alt=1, k=1)
    p.encher((11, C + 2, 8), (11, C + 2, 8), "iron_bars")
    chamine(p, e, 1, 9, C + 1, C + 7, "tuff_bricks")
    porta(p, 3, C + 2, 11, "south", d.porta)
    p.por(3, C + 1, 12, "cobblestone_stairs[facing=north]")
    # o quintal: o forno das panelas e a horta em degraus
    for x in (0, 12):
        p.encher((x, C, 5), (x, C, 12), "moss_block")
    samambaias(p, 0, 5, 0, 12, C + 1, 6, .8), samambaias(p, 12, 5, 12, 12, C + 1, 7, .8)
    primavera(p, [(12, z) for z in (11, 12)], C + 1, C + 6, 5)
    arrimo(p, 0, 12, 13, 19, 9)
    p.encher((1, C, 13), (11, C, 14), REDONDA).encher((7, C, 15), (11, C, 18), REDONDA)
    forno_de_panela(p, 9, C + 1, 17)
    for i, z in enumerate((15, 17)):
        p.encher((1, C + 1, z), (6, C + 1 + i, 18), MURO)
        roca(p, 1, z + 1, 5, z + 1, C + 1 + i, ("carrots[age=7]", "wheat[age=7]") if i else ("beetroots[age=3]", "potatoes[age=7]"))
        p.por(6, C + 2 + i, z, "potted_fern" if i else "moss_carpet").por(1, C + 2 + i, z, d.flores[i])
        for x in (2, 3, 4, 5):
            if acaso(x, i, z, 3) < .7:
                flor = sortear("moss_carpet*2|pink_petals[facing=north,flower_amount=3]", acaso(x, i, z, 5))
                p.por(x, C + 2 + i, z, flor)
                if flor[0] == "p":                                               # a flor pega no musgo do muro
                    p.por(x, C + 1 + i, z, "moss_block")
    p.encher((1, C + 1, 19), (6, C + 2, 19), MURO)
    for x, n in ((11, 13), (11, 14), (10, 14)):
        p.por(x, C + 1, n, "decorated_pot[facing=north]")
    # dentro: a cozinha baixa, a descida para o porão e a subida para a sala
    fogao_a_lenha(p, 2, C + 2, 9, "east", 1)
    p.por(4, C + 1, 6, "air").por(4, C, 6, e.ladrilho).por(3, C + 1, 6, e.madeira + "_stairs[facing=west]").encher((5, C + 1, 6), (5, C + 2, 6), "air")
    p.por(4, C + 2, 8, e.madeira + "_stairs[facing=east]").por(5, P, 8, e.madeira + "_stairs[facing=east]").encher((5, P + 1, 8), (5, P + 3, 8), "air")
    p.por(4, C + 2, 10, "crafting_table").por(2, C + 2, 6, "barrel[facing=up]").por(2, C + 3, 6, "potted_fern")
    # o porão das panelas
    for x in (9, 10):
        p.por(x, C + 1, 6, "decorated_pot[facing=north]").por(x, C + 1, 7, "dark_oak_slab[type=top]").por(x, C + 2, 7, "decorated_pot[facing=north]")
    for z in range(8, 12):
        p.por(10, C + 1, z, "dark_oak_slab[type=top]").por(10, C + 2, z, "decorated_pot[facing=west]" if z % 2 else "flower_pot")
    p.por(7, C + 1, 9, "dark_oak_fence").por(7, C + 2, 9, "stone_pressure_plate").por(7, C + 1, 10, "dark_oak_slab[type=bottom]")
    p.encher((6, C + 1, 11), (7, C + 1, 11), "clay").por(6, C + 2, 11, "clay").por(8, C + 1, 11, "terracotta")
    luz(p, 9, P, 5), luz(p, 7, P, 8)
    # a sala com a cama
    cama(p, 9, P + 1, 10, "south", a.pano), cama(p, 10, P + 1, 10, "south", a.pano)
    comer(p, 9, P + 1, 7, a.flores[0])
    tapete(p, 7, 6, 9, 8, P + 1, a.pano, "white")
    bau(p, 6, P + 1, 11, "north"), filtro(p, 10, P + 1, 5)
    p.por(7, P + 1, 11, "bookshelf").por(7, P + 2, 11, "candle[candles=3,lit=true]")
    prateleira(p, e, 6, P + 3, 10, "east", "brick", "flower_pot", "clay_ball"), prateleira(p, e, 6, P + 3, 6, "east", "decorated_pot", "flower_pot", "decorated_pot")
    viga(p, e, 6, 10, P + 5, 6, 8), viga(p, e, 6, 10, P + 5, 10, 8)
    p.marcar("ponto", 10, C + 1, 1).marcar("ponto", 9, C + 1, 14).marcar("quintal", 5, C + 1, 14).marcar("porta", 3, C + 2, 12, "south")
    return p.fechar()


def casa_da_tecela(c):
    """Sobradinho com um balcão fechado de treliça em cima da porta. Do lado, as tinas de tinta e, debaixo de um puxado alto, os panos de cor
    secando ao vento."""
    e, C = E, CHAO
    p = Peca(13, 24, 17)
    F, S = C + 1, C + 6
    a, b, d, g = tintas(c)
    alicerce(p, e, 4, 3, 11, 9)
    p.encher((4, F, 3), (11, F, 9), e.base).encher((5, F, 4), (10, F, 8), e.piso)
    p.paredes((4, F + 1, 3), (11, S + 4, 9), e.parede).encher((5, F + 1, 4), (10, S + 4, 8), "air").encher((5, S, 4), (10, S, 8), e.piso)
    cunhais(p, 4, 11, 3, 9, C + 1, S + 4)
    t = Canal(e)
    t.duas_aguas(3, 12, 2, 10, S + 5, "btee", "btee")
    t.oitao(p, (4, 11), range(3, 10), S + 5)
    t.por(p, anel(4, 11, 3, 9))
    cachorros(p, 4, 11, 3, 9, S + 4, ("north", "south"))
    for x, k in ((4, a), (11, b)):
        p.por(x, S + 6, 6, e.vidro).por(x, S + 7, 6, k.faixa)
    # a frente: a porta, a vitrine do tear e o balcão de treliça
    p.encher((0, C, 0), (12, C, 2), e.pedra).encher((8, F, 2), (10, F, 2), SABAO).encher((8, F, 1), (10, F, 1), "tuff_brick_stairs[facing=south]")
    entrada(p, a, 9, F + 1, 3)
    capacho(p, 9, F + 1, 2)
    p.por(8, F + 1, 2, a.flores[1]).por(10, F + 1, 2, "potted_fern")
    vao(p, d, 6, F + 2, 3, "north")
    lampiao_de_parede(p, 11, F + 3, 3)
    p.encher((7, S, 2), (10, S, 2), "dark_oak_slab[type=top]").encher((6, S + 3, 2), (11, S + 3, 2), "brick_slab[type=bottom]").encher((7, S + 3, 2), (10, S + 3, 2), "mangrove_slab[type=bottom]")
    for x in (7, 10):
        p.encher((x, S + 1, 2), (x, S + 2, 2), b.faixa).por(x, S - 1, 2, "dark_oak_stairs[facing=south,half=top]")
    p.encher((8, S + 1, 3), (9, S + 2, 3), "air").encher((8, S, 3), (9, S, 3), e.piso).encher((8, S + 1, 2), (9, S + 2, 2), folha(b.folha, "south"))
    vao(p, g, 5, S + 2, 3, "north", folhas=False)
    # lados e fundo
    vao(p, d, 11, S + 2, 6, "east", k=1), vao(p, g, 11, F + 2, 8, "east", k=2), vao(p, b, 4, S + 3, 6, "west", alt=1, vaso=False)
    vao(p, a, 9, S + 2, 9, "south"), vao(p, b, 6, S + 2, 9, "south", k=1)
    porta(p, 4, F + 1, 6, "west", d.porta)
    p.por(3, F, 6, "cobblestone_stairs[facing=east]")
    # do lado, as tinas de tinta e o puxado dos panos
    arrimo(p, 0, 12, 3, 16, 11)
    p.encher((12, 0, 3), (12, C - 1, 9), MURO).encher((12, C, 3), (12, C, 9), "moss_block").encher((12, C + 1, 3), (12, C + 2, 9), "air")
    samambaias(p, 12, 3, 12, 9, C + 1, 7, .8)
    borda = mistura("stone_bricks*3|tuff_bricks*2|mossy_stone_bricks")
    p.encher((1, C, 3), (3, C, 11), REDONDA).encher((0, C + 1, 3), (2, C + 1, 10), borda).encher((0, C + 2, 3), (0, C + 2, 10), "air")
    for z, k in ((4, a), (6, b), (8, g)):
        p.encher((1, C + 1, z), (1, C + 1, z), k.pano + "_concrete")
    k = Canal(e)
    k.agua(range(0, 4), range(2, 12), C + 8, "btbt", "east")
    k.por(p)
    for z in (3, 7, 10):
        p.encher((0, C + 2, z), (0, C + 6, z), "dark_oak_fence").por(0, C + 7, z, "dark_oak_planks")
        p.encher((0, C + 7, z), (3, C + 7, z), "dark_oak_fence")
    for z, cores in ((4, (a, b, d, g)), (8, (d, g, a, b))):
        for x, q in enumerate(cores):
            p.por(x, C + 7, z, q.pano + "_wall_banner[facing=south]", dict(id="minecraft:banner"))
    p.por(2, C + 2, 7, "potted_fern").por(1, C + 2, 10, "flower_pot").por(2, C + 2, 3, "decorated_pot[facing=north]")
    # atrás, o jardim de onde sai a tinta: uma fileira de cada cor
    p.encher((1, C, 11), (11, C, 11), REDONDA).encher((6, C, 12), (6, C, 15), REDONDA)
    for z, flor in ((13, "cornflower"), (14, "poppy"), (15, "rose_bush")):
        canteiro(p, 1, z, 5, z, C + 1, flor, 3, .9)
    for z, flor in ((13, "dandelion"), (14, "allium"), (15, "sunflower")):
        canteiro(p, 7, z, 11, z, C + 1, flor, 4, .9)
    banco(p, 9, C + 1, 10, "south", e.madeira), banco(p, 8, C + 1, 10, "south", e.madeira)
    primavera(p, [(x, 10) for x in (4, 5, 6, 7)], C + 1, C + 7, 8, .8)
    # embaixo: os teares, o fogão e, debaixo da escada, os rolos de pano
    rolos = [q.pano + "_wool" for q in (a, b, d, g)] + ["white_wool"]
    for i in range(5):
        x = 10 - i
        for h in range(i):
            p.por(x, F + 1 + h, 8, rolos[(i + h * 2) % 5])
        p.por(x, F + 1 + i, 8, e.madeira + "_stairs[facing=west]")
    p.encher((7, S, 8), (9, S, 8), "air").encher((7, S + 1, 7), (9, S + 1, 7), e.cerca).por(10, S + 1, 7, e.cerca).por(10, S + 1, 8, e.cerca)
    fogao_a_lenha(p, 10, F + 1, 4, "west", 1)
    chamine(p, e, 11, 5, C + 1, C + 14, "tuff_bricks")
    p.por(5, F + 1, 4, "loom[facing=east]").por(5, F + 1, 5, "loom[facing=east]").por(5, F + 1, 8, "barrel[facing=up]").por(5, F + 2, 8, "potted_fern")
    tapete(p, 6, 4, 8, 7, F + 1, a.pano, "white")
    mesa(p, e, 7, F + 1, 6, a.flores[0])
    assento(p, 8, F + 1, 6, "west", e.madeira)
    prateleira(p, e, 5, F + 3, 7, "east", a.pano + "_dye", "string", b.pano + "_dye")
    # em cima: a cama e o cantinho da treliça
    cama(p, 9, S + 1, 5, "east", a.pano), cama(p, 9, S + 1, 6, "east", d.pano)
    bau(p, 5, S + 1, 4, "east")
    p.por(5, S + 1, 5, "loom[facing=east]").por(10, S + 1, 4, "bookshelf").por(10, S + 2, 4, "candle[candles=3,lit=true]")
    p.por(8, S + 1, 3, b.pano + "_carpet").por(9, S + 1, 3, b.pano + "_carpet")
    tapete(p, 6, 4, 8, 6, S + 1, g.pano, "white")
    pano_de_parede(p, 5, S + 4, 7, "east", b.pano)
    luz(p, 7, S, 6)
    viga(p, e, 5, 10, S + 5, 5, 7)
    p.marcar("ponto", 5, C + 1, 1).marcar("ponto", 3, C + 1, 9).marcar("quintal", 6, C + 1, 13).marcar("porta", 3, F + 1, 6, "west")
    return p.fechar()


# ------------------------------------------------------------------ as casas grandes
def cavalete(p, x, y, z, manta, eixo="z"):
    """Cavalete de arreio: dois pés, a tora deitada e a manta da sela em cima. Ocupa duas casas no eixo dito."""
    ex, ez = PASSO["south" if eixo == "z" else "east"]
    for i in (0, 1):
        a, b = x + ex * i, z + ez * i
        p.por(a, y, b, "dark_oak_fence").por(a, y + 1, b, "stripped_dark_oak_log[axis=%s]" % eixo).por(a, y + 2, b, (manta if i else "brown") + "_carpet")


def casa_dos_tropeiros(c):
    """Pouso de tropeiro: embaixo, em arcos de pedra, a forja acesa e a cocheira com os arreios; em cima, o quarto de quem chegou de viagem; atrás, as
    pedras do garimpo e o caldeirão da comida."""
    e, C = E, CHAO
    p = Peca(17, 26, 18)
    S = C + 6                                                                   # o piso do quarto
    a, b, d, g = tintas(c)
    alicerce(p, e, 1, 2, 15, 10)
    p.encher((2, C, 2), (14, C, 9), LISA).encher((6, C, 3), (9, C, 9), mistura("packed_mud*3|coarse_dirt*2|gravel"))
    # as paredes de baixo, com a barra de pedra
    p.encher((15, C + 1, 3), (15, S, 10), e.parede).encher((1, C + 1, 3), (1, S, 10), e.parede).encher((1, C + 1, 10), (15, S, 10), e.parede)
    p.encher((1, C + 1, 2), (5, S, 2), e.parede).encher((5, C + 1, 3), (5, S, 9), e.parede)
    for y in (C + 1, C + 2):
        p.encher((15, y, 3), (15, y, 10), MURO).encher((1, y, 2), (1, y, 10), MURO).encher((1, y, 10), (15, y, 10), MURO)
    p.encher((1, C + 1, 2), (5, C + 1, 2), MURO)
    # os dois arcos da frente e o portão do fundo
    for x0 in (6, 11):
        p.por(x0, S - 1, 2, "tuff_brick_stairs[facing=west,half=top]").por(x0 + 3, S - 1, 2, "tuff_brick_stairs[facing=east,half=top]")
        p.encher((x0 + 1, S - 1, 2), (x0 + 2, S - 1, 2), "tuff_brick_slab[type=top]")
    p.encher((7, C + 1, 10), (8, C + 3, 10), "air")
    for x in (5, 10):
        p.encher((x, C + 1, 2), (x, S - 1, 2), SABAO)
    p.encher((1, S, 2), (15, S, 2), SABAO)
    for x in (7, 12):
        p.encher((x, S, 2), (x + 1, S, 2), "chiseled_tuff_bricks")
    p.encher((10, C + 1, 6), (10, S - 1, 6), e.esteio)
    # em cima
    p.encher((2, S, 3), (14, S, 9), e.piso).paredes((1, S + 1, 2), (15, S + 4, 10), e.parede).encher((2, S + 1, 3), (14, S + 4, 9), "air")
    cunhais(p, 1, 15, 2, 10, C + 1, S + 4)
    t = Canal(e)
    t.quatro_aguas(0, 16, 1, 11, S + 5, "btbte")
    t.por(p, anel(1, 15, 2, 10))
    cachorros(p, 1, 15, 2, 10, S + 4)
    sacada(p, b, 7, S + 1, 2, "north", 2)
    vao(p, d, 12, S + 2, 2, "north", larg=2), vao(p, g, 3, S + 2, 2, "north", k=1)
    entrada(p, a, 3, C + 1, 2, alto=2)
    capacho(p, 3, C + 1, 1, gente=2)
    p.encher((0, C, 0), (16, C, 1), e.pedra)
    p.por(4, C + 1, 1, a.flores[2]).por(1, C + 1, 1, "potted_fern")
    for x in (5, 10, 15):
        lampiao_de_parede(p, x, C + 4, 2)
    # a chaminé da forja, por fora
    p.encher((16, 0, 6), (16, C + 5, 8), MURO).encher((16, C + 6, 6), (16, C + 6, 8), "cobblestone_stairs[facing=west]").encher((15, C + 1, 6), (15, S + 7, 8), MURO)
    p.por(15, S + 8, 6, "cobblestone_stairs[facing=south]").por(15, S + 8, 8, "cobblestone_stairs[facing=north]")
    chamine(p, e, 15, 7, S + 8, S + 9, "cobblestone")
    # a forja, de boca para a rua: a mesa de tijolo, a brasa e a coifa
    p.encher((12, C + 1, 6), (14, C + 1, 8), "bricks").por(13, C + 1, 6, "blast_furnace[facing=north,lit=true]").encher((12, C + 2, 8), (14, S - 1, 8), "bricks")
    p.encher((12, C + 4, 7), (14, S - 1, 7), "bricks").encher((12, C + 4, 6), (14, C + 4, 6), "brick_stairs[facing=south,half=top]")
    p.encher((12, S - 1, 6), (14, S - 1, 6), "brick_stairs[facing=south]")
    for x in (12, 13, 14):
        p.por(x, C + 2, 7, "campfire[lit=true,signal_fire=false,facing=north]")
    p.por(12, C + 2, 6, "heavy_weighted_pressure_plate").por(14, C + 2, 6, "decorated_pot[facing=north]")
    p.por(11, C + 1, 5, "chipped_anvil[facing=east]").por(14, C + 1, 3, "water_cauldron[level=3]").por(14, C + 1, 4, "smithing_table")
    p.por(11, C + 1, 9, "barrel[facing=up]").por(11, C + 2, 9, "potted_fern").por(11, C + 1, 8, "grindstone[face=floor,facing=east]")
    prateleira(p, e, 14, C + 4, 4, "west", "shears", "bucket", "flint_and_steel")
    # a cocheira: baias, feno, cocho e os arreios
    for x in (6, 9):
        p.por(x, C + 1, 9, "hay_block[axis=y]")
    p.por(6, C + 2, 9, "hay_block[axis=x]").por(6, C + 1, 8, "hay_block[axis=z]").por(9, C + 1, 8, "water_cauldron[level=3]")
    cavalete(p, 6, C + 1, 4, a.pano), cavalete(p, 9, C + 1, 4, b.pano)
    for z, coisas in ((5, ("saddle", "lead", "leather")), (7, ("lead", None, "saddle"))):
        prateleira(p, e, 6, C + 4, z, "east", *coisas)
    for x, z in ((8, 6), (12, 4)):
        p.por(x, S - 1, z, e.luz + "[hanging=true]")
    # lados e fundo
    vao(p, d, 1, C + 3, 7, "west"), vao(p, a, 1, S + 2, 6, "west", larg=2, k=1), vao(p, b, 15, S + 2, 4, "east", k=2)
    vao(p, g, 12, S + 2, 10, "south", k=1), vao(p, a, 7, S + 2, 10, "south", larg=2), vao(p, d, 3, S + 2, 10, "south", k=2), vao(p, b, 3, C + 3, 10, "south")
    for x in (0, 16):
        p.encher((x, C, 2), (x, C, 10), "moss_block")
    p.encher((16, C, 6), (16, C, 8), MURO)
    primavera(p, [(0, z) for z in (2, 3, 4)], C + 1, C + 7, 6)
    samambaias(p, 0, 2, 0, 10, C + 1, 3, .8), samambaias(p, 16, 2, 16, 10, C + 1, 4, .8)
    # atrás: o telheiro com o caldeirão na trempe, as pedras do garimpo e a bica
    arrimo(p, 0, 16, 11, 17, 13)
    p.encher((1, C, 11), (15, C, 13), REDONDA).encher((7, C, 14), (8, C, 16), REDONDA)
    k = Canal(e)
    k.agua(range(10, 17), range(11, 15), C + 4, "btbt", "north")
    k.por(p)
    for x in (10, 15):
        p.encher((x, C + 1, 14), (x, C + 3, 14), e.cerca)
    p.por(12, C + 1, 12, "campfire[lit=true,signal_fire=false,facing=north]").por(12, C + 2, 12, "cauldron").por(12, C + 3, 12, "iron_chain[axis=y]").por(12, C + 4, 12, "dark_oak_planks")
    for x, lado in ((10, "east"), (14, "west")):
        banco(p, x, C + 1, 12, lado, e.madeira)
    bica(p, 2, C + 1, 16, "north")
    for x, z, h, pedra in ((4, 15, 2, "cobbled_deepslate"), (5, 15, 1, "tuff"), (4, 16, 1, "andesite"), (5, 16, 2, "granite"), (6, 16, 1, "calcite")):
        p.encher((x, C + 1, z), (x, C + h, z), pedra).por(x, C + h + 1, z, "stone_slab[type=bottom]" if pedra == "calcite" else pedra + "_slab[type=bottom]")
    p.por(3, C + 1, 14, "barrel[facing=up]").por(3, C + 2, 14, "stone_pressure_plate")
    ipe_da_serra(p, 12, C + 1, 16, 1, 5, 2.4, petalas=False)
    # a escada e o depósito
    for i in range(6):
        if i:
            p.encher((2, C + 1, 3 + i), (2, C + i, 3 + i), e.madeira + "_planks")
        p.por(2, C + 1 + i, 3 + i, e.madeira + "_stairs[facing=south]")
    p.encher((2, S, 5), (2, S, 7), "air").encher((3, S + 1, 5), (3, S + 1, 7), e.cerca).por(2, S + 1, 4, e.cerca).por(3, S + 1, 4, e.cerca)
    p.por(4, C + 1, 9, "barrel[facing=up]").por(4, C + 2, 9, "barrel[facing=north]").por(3, C + 1, 9, "barrel[facing=up]")
    filtro(p, 4, C + 1, 7)
    luz(p, 3, S, 4)
    # o quarto: uma cama de cada cor, os baús de viagem e a mesa do mapa
    for i, x in enumerate((13, 10, 8, 5)):
        cama(p, x, S + 1, 8, "south", (a, b, d, g)[i].pano)
        p.por(x - 1, S + 1, 9, "barrel[facing=up]" if i % 2 else "bookshelf").por(x - 1, S + 2, 9, "candle[candles=2,lit=true]" if i % 2 else "potted_fern")
    tapete(p, 5, 4, 11, 6, S + 1, a.pano, "white")
    mesa(p, e, 9, S + 1, 5, "candle[candles=3,lit=true]"), mesa(p, e, 8, S + 1, 5, c.flores[0])
    for x, lado in ((7, "east"), (10, "west")):
        assento(p, x, S + 1, 5, lado, e.madeira)
    bau(p, 14, S + 1, 9, "west"), cavalete(p, 13, S + 1, 4, g.pano)
    prateleira(p, e, 11, S + 3, 3, "south", "compass", "map", "lead")
    luz(p, 12, S + 5, 6), luz(p, 5, S + 5, 6)
    p.marcar("ponto", 8, C + 1, 4).marcar("ponto", 12, C + 1, 3).marcar("ponto", 6, C + 1, 12).marcar("quintal", 8, C + 1, 13)
    return p.fechar()


def sobradinhos(c):
    """Três sobradinhos de parede e meia que descem a ladeira em degrau, cada um de uma cor. Na frente, uma escadaria sobe de porta em porta, com um
    chafariz embutido no muro."""
    e, C = E, CHAO
    p = Peca(19, 28, 17)
    cores = tintas(c)
    casas = ((0, 1, 6, C), (1, 6, 12, C + 2), (2, 12, 17, C + 4))               # (qual, parede da direita, parede da esquerda, piso)
    p.encher((0, C, 0), (18, C, 3), e.pedra).encher((0, 0, 0), (18, C - 1, 3), MURO)
    # a escadaria: dois degraus entre um patamar e outro
    for x in range(5, 18):
        alto = {5: 0, 6: 1, 11: 2, 12: 3}.get(x, 2 if x < 11 else 4)            # o que fica cheio embaixo do pé
        p.encher((x, C, 1), (x, C + alto, 3), MURO)
        if x in (5, 6, 11, 12):
            p.encher((x, C + alto + 1, 2), (x, C + alto + 1, 3), "stone_brick_stairs[facing=east]")
            p.por(x, C + alto + 1, 1, SABAO).por(x, C + alto + 2, 1, ("potted_fern", cores[0].flores[0], "potted_azalea_bush", cores[2].flores[1])[(5, 6, 11, 12).index(x)])
        else:
            p.encher((x, C + alto, 2), (x, C + alto, 3), LISA).por(x, C + alto, 1, SABAO).por(x, C + alto + 1, 1, "iron_bars")
    p.encher((17, C + 5, 1), (17, C + 5, 3), "iron_bars").por(17, C + 5, 1, SABAO).por(17, C + 6, 1, e.luz)
    # o chafariz no muro
    p.encher((14, C + 1, 1), (16, C + 3, 2), "air").encher((14, C + 1, 1), (16, C + 1, 1), SABAO).encher((14, C + 1, 2), (16, C + 1, 2), "water")
    p.encher((13, C + 1, 1), (13, C + 3, 1), SABAO).encher((17, C + 1, 1), (17, C + 3, 1), SABAO)
    p.por(14, C + 3, 1, "tuff_brick_stairs[facing=west,half=top]").por(16, C + 3, 1, "tuff_brick_stairs[facing=east,half=top]").por(15, C + 4, 1, "chiseled_tuff_bricks")
    p.por(15, C + 3, 2, e.luz + "[hanging=true]").por(14, C + 2, 2, "tripwire_hook[facing=north]").por(16, C + 2, 2, "tripwire_hook[facing=north]")
    for i, xa, xb, F in casas:
        k, S, xm = cores[i], F + 5, (xa + xb) // 2
        T = S + 5
        alicerce(p, e, xa, 4, xb, 11, F)
        p.encher((xa + 1, F, 5), (xb - 1, F, 10), e.piso)
        p.paredes((xa, F + 1, 4), (xb, T - 1, 11), e.parede).encher((xa + 1, F + 1, 5), (xb - 1, T - 1, 10), "air").encher((xa + 1, S, 5), (xb - 1, S, 10), e.piso)
        p.encher((xa, F + 1, 4), (xb, F + 1, 4), k.faixa).encher((xa, F + 1, 11), (xb, F + 1, 11), k.faixa)
        for x in (xa, xb):
            for z in (4, 11):
                p.encher((x, C + 1, z), (x, T - 1, z), SABAO)
        t = Canal(e)
        t.duas_aguas(xa - 1, xb + (i == 2) - (i < 2), 3, 12, T, "btee", "btbte")
        t.pontas = {q for q in t.pontas if q[0] == xa - 1 or i == 2}
        t.oitao(p, (xa, xb) if i == 2 else (xa,), range(4, 12), T)
        t.por(p, {(x, z) for x in range(xa, xb + (i == 2)) for z in (4, 11)} | {(x, z) for x in ((xa, xb) if i == 2 else (xa,)) for z in range(4, 12)})
        cachorros(p, xa + 1, xb - 1, 4, 11, T - 1, ("north", "south"))
        # a porta da rua, a dos fundos e as janelas, todas da cor da casa
        xp = xa + (3 if i == 0 else 2)
        entrada(p, k, xp, F + 1, 4)
        capacho(p, xp, F + 1, 3, gente=1, porta=i)
        vao(p, k, {0: 2, 1: 10, 2: 16}[i], F + 2, 4, "north", folhas=False, k=i)
        if i == 1:
            sacada(p, k, 9, S + 1, 4)
            vao(p, k, 7, S + 2, 4, "north", folhas=False), vao(p, k, 11, S + 2, 4, "north", folhas=False, k=1)
        else:
            vao(p, k, xa + 2, S + 2, 4, "north", larg=2, k=i)
        vao(p, k, xm, S + 2, 11, "south", k=i)
        porta(p, xm, F + 1, 11, "south", k.porta)
        p.por(xm, F + 3, 11, k.faixa)
        lampiao_de_parede(p, xb, F + 3, 4)
        # dentro: a escada encostada na parede, com o vão aproveitado, o fogão e o quarto
        se = {0: 2, 1: 11, 2: 16}[i]                                            # a coluna da escada
        m = 1 if se < xm else -1                                                # para dentro da sala
        for h in range(5):
            z = 10 - h
            for q in range(h):
                p.por(se, F + 1 + q, z, ("bookshelf", "barrel[facing=up]", e.madeira + "_planks")[i] if q < h - 1 or i == 0 else e.madeira + "_planks")
            p.por(se, F + 1 + h, z, e.madeira + "_stairs[facing=north]")
        p.encher((se, S, 7), (se, S, 9), "air").encher((se + m, S + 1, 7), (se + m, S + 1, 9), e.cerca).por(se, S + 1, 10, e.cerca).por(se + m, S + 1, 10, e.cerca)
        fogo = xb - 1 if i == 0 else xa + 1
        fogao_a_lenha(p, fogo, F + 1, 9, "west" if i == 0 else "east", -1)
        chamine(p, e, fogo, 11, F + 1, T + 3, "tuff_bricks")
        p.por(fogo, F + 1, 10, "crafting_table").por(fogo, F + 2, 10, "potted_fern")
        prateleira(p, e, fogo, F + 3, 6, "west" if i == 0 else "east", *(("book", "bread", "writable_book"), ("music_disc_chirp", None, "music_disc_mellohi"), ("fern", "flower_pot", "azalea"))[i])
        tapete(p, xm - 1, 6, xm + 1, 8, F + 1, k.pano, "white")
        mesa(p, e, xm, F + 1, 7, k.flores[1])
        assento(p, xm, F + 1, 8, "north", e.madeira), assento(p, xm, F + 1, 6, "south", e.madeira)
        luz(p, xm, S, 7)
        pe = xb - 2 if i == 0 else xa + 2
        cama(p, pe, S + 1, 9 if i == 1 else 8, "west" if i else "east", k.pano)
        p.por(xb - 1 if i == 0 else xa + 1, S + 1, 6, "bookshelf").por(xb - 1 if i == 0 else xa + 1, S + 2, 6, "candle[candles=2,lit=true]")
        luz(p, xm, T, 7), viga(p, e, xa + 1, xb - 1, T, 7, xm)
    # uma graça de cada um: a estante debaixo da escada, a vitrola e as plantas
    p.por(10, C + 3, 5, "jukebox").por(7, C + 3, 5, "note_block")
    for x, z in ((13, 5), (13, 6), (15, 5)):
        p.por(x, C + 5, z, ("potted_fern", "potted_azalea_bush", "potted_flowering_azalea_bush")[(x + z) % 3])
    # as janelas dos lados
    vao(p, cores[0], 1, C + 7, 6, "west", k=1), vao(p, cores[0], 1, C + 7, 9, "west", k=2), vao(p, cores[0], 1, C + 2, 8, "west")
    vao(p, cores[2], 17, C + 11, 6, "east", k=1), vao(p, cores[2], 17, C + 11, 9, "east", k=2), vao(p, cores[2], 17, C + 6, 8, "east")
    for x in (0, 18):
        p.encher((x, 0, 4), (x, C - 1, 11), MURO).encher((x, C, 4), (x, C, 11), "moss_block")
        samambaias(p, x, 4, x, 11, C + 1, x + 3, .8)
    primavera(p, [(18, z) for z in (4, 5, 6)], C + 1, C + 6, 4)
    # os quintais, também em degrau: o varal, a horta e o ipê lá no alto
    for i, xa, xb, F in casas:
        p.encher((xa, 0, 12), (xb, F - 1, 16), MURO).encher((xa + 1, F, 12), (xb - 1, F, 15), "grass_block" if i else REDONDA)
    murada(p, [(x, 16) for x in range(0, 6)] + [(0, z) for z in range(12, 16)], C + 1, 3, ((0, 16),))
    murada(p, [(6, z) for z in range(12, 17)] + [(x, 16) for x in range(7, 12)], C + 3, 4, ((6, 16),))
    murada(p, [(12, z) for z in range(12, 17)] + [(x, 16) for x in range(13, 19)] + [(18, z) for z in range(12, 16)], C + 5, 6, ((12, 16), (18, 16)))
    p.encher((17, C + 4, 12), (17, C + 4, 15), "grass_block")
    varal(p, e, 1, C + 1, 14, 5, (cores[1].pano, "white", cores[3].pano))
    p.por(5, C + 1, 15, "water_cauldron[level=3]")
    p.encher((9, C + 2, 12), (9, C + 2, 13), REDONDA)
    roca(p, 7, 14, 11, 15, C + 2, ("carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"))
    ipe_da_serra(p, 15, C + 5, 14, 3, 4, 2.3)
    p.marcar("ponto", 3, C + 1, 1).marcar("ponto", 9, C + 3, 3).marcar("ponto", 15, C + 5, 3)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a torre do sino
def mostrador(p, cx, cy, z, lado):
    """O relógio: aro de pedra que salta da parede, vidro branco com a luz acesa atrás e ponteiros finos de ferro, marcando três horas."""
    dz = PASSO[lado][1]
    for a in range(-3, 4):
        for b in range(-3, 4):
            r = math.hypot(a, b)
            if r <= 2.6:
                p.por(cx + a, cy + b, z, "white_stained_glass").por(cx + a, cy + b, z - dz, "ochre_froglight[axis=y]")
            elif r <= 3.45:
                p.por(cx + a, cy + b, z + dz, "chiseled_tuff_bricks" if not a * b else "polished_tuff")
    for b in (0, 1, 2):
        p.por(cx, cy + b, z + dz, "iron_chain[axis=y]")
    p.por(cx + dz, cy, z + dz, "iron_chain[axis=x]")
    for a, b in ((-dz * 2, 0), (0, -2), (dz * 2, 0)):
        p.por(cx + a, cy + b, z + dz, "polished_blackstone_button[face=wall,facing=%s]" % lado)


def sino_grande(p, x, y, z):
    """Campânula de cobre de três por três, com o sino de verdade fazendo de badalo. (x, y, z) é o topo dela."""
    p.por(x, y, z, "waxed_copper_block")
    for lado, (dx, dz) in PASSO.items():
        p.por(x + dx, y, z + dz, "waxed_cut_copper_stairs[facing=%s]" % OPOSTO[lado])
        p.por(x + dx, y - 1, z + dz, "waxed_cut_copper_stairs[facing=%s,half=top]" % OPOSTO[lado])
    for a in (-1, 1):
        for b in (-1, 1):
            p.por(x + a, y - 1, z + b, "waxed_cut_copper_slab[type=top]")
    p.por(x, y - 1, z, "bell[attachment=ceiling,facing=north]").marcar("sino", x, y - 1, z)


def torre(c):
    """O marco da serra: a torre do relógio, branca de canto de pedra. Embaixo ela é um arco por onde se passa; uma escada de pedra sobe por fora até a
    varanda, o relógio fica aceso de noite e, lá no alto, o sino toca debaixo de um telhado de ponta com um galo que gira. Do lado mora o relojoeiro."""
    e, C = E, CHAO
    p = Peca(21, 42, 19)
    a, b, d, g = tintas(c)
    G, K, T, R = C + 7, C + 17, C + 21, C + 28                                  # varanda, meio do relógio, piso do sino e beiral
    p.encher((0, C, 0), (20, C, 3), e.pedra)
    # o pé: um arco que atravessa a torre
    alicerce(p, e, 6, 4, 14, 12)
    p.encher((7, C, 4), (13, C, 12), LISA).encher((6, C + 1, 4), (14, G - 2, 12), e.parede).encher((6, C + 1, 4), (14, C + 1, 12), MURO)
    for x in (6, 14):
        for z in (4, 12):
            p.encher((x, C + 1, z), (x, G - 2, z), SABAO)
    p.encher((6, G - 1, 4), (14, G - 1, 12), SABAO).encher((8, C + 1, 4), (12, C + 4, 12), "air").encher((9, C + 5, 4), (11, C + 5, 12), "air")
    for z in range(4, 13):
        for x, dentro, lado in ((8, 9, "west"), (12, 11, "east")):
            p.por(x, C + 4, z, "tuff_brick_stairs[facing=%s,half=top]" % lado).por(dentro, C + 5, z, "tuff_brick_stairs[facing=%s,half=top]" % lado)
    for z in (4, 12):
        p.por(10, G - 1, z, "chiseled_tuff_bricks").por(8, C + 5, z, "polished_tuff").por(12, C + 5, z, "polished_tuff")
        for x in (7, 13):
            p.encher((x, C + 1, z), (x, C + 3, z), "polished_tuff")
    p.por(10, C + 5, 8, e.luz + "[hanging=true]")
    lampiao_de_parede(p, 7, C + 3, 4), lampiao_de_parede(p, 13, C + 3, 4)
    # a varanda em volta
    p.encher((6, G, 4), (14, G, 12), LISA)
    for x in range(5, 16):
        for z in range(3, 14):
            if x in (5, 15) or z in (3, 13):
                canto = x in (5, 15) and z in (3, 13)
                p.por(x, G, z, "tuff_brick_stairs[facing=%s,half=top]" % ("south" if z == 3 else "north" if z == 13 else "east" if x == 5 else "west"))
                p.por(x, G + 1, z, SABAO if canto else "iron_bars")
                if canto:
                    p.por(x, G + 2, z, e.luz)
    for i, (x, z) in enumerate(((7, 3), (13, 3), (15, 6), (15, 10), (7, 13), (13, 13))):
        p.por(x, G + 2, z, (a, b, d, g)[i % 4].flores[i % 3])
    # o corpo
    p.paredes((7, G + 1, 5), (13, T, 11), e.parede).encher((8, G + 1, 6), (12, T - 1, 10), "air").encher((8, T, 6), (12, T, 10), e.piso)
    for x in (7, 13):
        for z in (5, 11):
            p.encher((x, G + 1, z), (x, R - 1, z), SABAO)
    p.paredes((7, C + 13, 5), (13, C + 13, 11), SABAO).encher((8, C + 13, 6), (12, C + 13, 10), e.piso)
    entrada(p, a, 10, G + 1, 5)
    vao(p, b, 7, G + 3, 8, "west"), vao(p, d, 13, G + 3, 8, "east"), vao(p, g, 10, G + 3, 11, "south")
    mostrador(p, 10, K, 5, "north"), mostrador(p, 10, K, 11, "south")
    vao(p, g, 7, K, 8, "west", k=1), vao(p, a, 13, K, 8, "east", k=1)
    # o sino, num andar aberto dos quatro lados
    for x in range(6, 15):
        for z in range(4, 13):
            if x in (6, 14) or z in (4, 12):
                p.por(x, T, z, "tuff_brick_slab[type=top]")
    p.paredes((7, T, 5), (13, T, 11), SABAO).paredes((7, R - 1, 5), (13, R - 1, 11), SABAO)
    p.encher((8, T + 1, 5), (12, R - 2, 11), "air").encher((7, T + 1, 6), (13, R - 2, 10), "air").encher((8, R - 1, 6), (12, R - 1, 10), "dark_oak_planks")
    for lado, (dx, dz) in PASSO.items():
        ex, ez = (1, 0) if dz else (0, 1)
        for i in range(-2, 3):
            p.por(10 + 3 * dx + ex * i, T + 1, 8 + 3 * dz + ez * i, "iron_bars")
        for i in (-2, 2):
            p.por(10 + 3 * dx + ex * i, R - 2, 8 + 3 * dz + ez * i, "tuff_brick_stairs[facing=%s,half=top]" % (("east" if i > 0 else "west") if dz else ("south" if i > 0 else "north")))
        p.por(10 + 3 * dx, R - 1, 8 + 3 * dz, "chiseled_tuff_bricks")
    p.por(10, R - 2, 8, "iron_chain[axis=y]")
    sino_grande(p, 10, R - 3, 8)
    for x in (8, 12):
        for z in (6, 10):
            luz(p, x, R - 1, z)
    t = Canal(e)
    topo = t.quatro_aguas(6, 14, 4, 12, R, "beEE")
    t.pontas.clear()
    t.por(p, anel(7, 13, 5, 11))
    cachorros(p, 7, 13, 5, 11, R - 1)
    p.por(10, topo, 8, SABAO).por(10, topo + 1, 8, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado"))
    p.por(10, topo + 2, 8, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")
    # a escada de pedra, por fora, com a bica debaixo do patamar
    alicerce(p, e, 3, 4, 5, 13)
    for i in range(7):
        z = 12 - i
        p.encher((3, C + 1, z), (5, C + i, z), MURO) if i else None
        p.encher((4, C + 1 + i, z), (5, C + 1 + i, z), "stone_brick_stairs[facing=north]").por(3, C + 1 + i, z, SABAO)
        p.por(3, C + 2 + i, z, ("potted_fern", a.flores[0], "moss_carpet", d.flores[1], "potted_azalea_bush", g.flores[2], "moss_carpet")[i])
    p.encher((3, C + 1, 4), (5, G - 1, 5), e.parede).encher((3, C + 1, 4), (5, C + 1, 5), MURO).encher((3, G - 1, 4), (5, G - 1, 5), SABAO).encher((3, G, 4), (5, G, 5), LISA)
    p.encher((3, C + 1, 4), (3, G - 1, 4), SABAO).encher((3, G + 1, 4), (3, G + 1, 5), "iron_bars").encher((3, G + 1, 4), (5, G + 1, 4), "iron_bars").por(3, G + 1, 4, SABAO).por(3, G + 2, 4, e.luz)
    p.encher((5, G + 1, 5), (5, G + 1, 6), "air").por(5, G, 3, "tuff_brick_stairs[facing=south,half=top]").por(5, G + 1, 3, SABAO)
    p.encher((4, C + 1, 4), (4, C + 2, 4), "air").por(4, C + 1, 4, "water_cauldron[level=3]").por(4, C + 2, 4, "tripwire_hook[facing=north]").por(4, C + 3, 4, "chiseled_tuff_bricks")
    # do outro lado, a casinha do relojoeiro
    alicerce(p, e, 15, 5, 19, 11)
    p.encher((15, C, 5), (19, C, 11), e.base).encher((15, C, 6), (18, C, 10), e.piso)
    p.encher((15, C + 1, 5), (19, C + 5, 11), e.parede).encher((15, C + 1, 6), (18, C + 5, 10), "air").encher((15, C + 4, 5), (19, C + 6, 11), "air").encher((15, C + 1, 5), (15, C + 1, 5), e.parede)
    for z in (5, 11):
        p.encher((19, C + 1, z), (19, C + 3, z), SABAO)
        for x, h in ((15, 5), (16, 5), (17, 4), (18, 4)):
            p.encher((x, C + 1, z), (x, C + h, z), e.parede)
    k = Canal(e)
    k.agua(range(15, 21), range(4, 13), C + 4, "btbtbt", "west")
    k.por(p, {(19, z) for z in range(5, 12)} | {(x, z) for x in range(15, 20) for z in (5, 11)})
    porta(p, 16, C + 1, 5, "north", b.porta)
    p.encher((15, C + 1, 5), (15, C + 3, 5), b.faixa).encher((17, C + 1, 5), (17, C + 3, 5), b.faixa).por(16, C + 3, 5, b.faixa)
    vao(p, d, 18, C + 2, 5, "north", alt=1, folhas=False), vao(p, g, 19, C + 2, 8, "east", alt=1)
    chamine(p, e, 18, 11, C + 1, C + 7, "tuff_bricks")
    p.por(17, C + 1, 4, a.flores[1])
    cama(p, 17, C + 1, 9, "east", b.pano)
    fogao_a_lenha(p, 17, C + 1, 10, "north", -1)
    p.por(18, C + 1, 10, "bookshelf").por(18, C + 2, 10, "potted_fern").por(18, C + 1, 7, "barrel[facing=up]")
    tapete(p, 15, 7, 16, 8, C + 1, b.pano, "white")
    luz(p, 15, C + 6, 8)
    # por dentro: a oficina, a máquina do relógio e a subida para o sino
    for y in range(G + 1, T + 1):
        p.por(8, y, 7, "ladder[facing=east]")
    p.por(12, G + 1, 10, "smithing_table").por(11, G + 1, 10, "barrel[facing=up]").por(11, G + 2, 10, "candle[candles=3,lit=true]")
    p.por(12, G + 1, 9, "chest[facing=west]", dict(id="minecraft:chest", LootTable="galetocraft:chests/vila/casa"))
    prateleira(p, e, 11, G + 3, 6, "south", "clock", "spyglass", "clock"), prateleira(p, e, 9, G + 3, 10, "north", "clock", None, "compass")
    tapete(p, 9, 7, 11, 9, G + 1, a.pano, "white")
    luz(p, 10, C + 13, 8)
    for z in (7, 9):
        p.por(10, K, z, "iron_chain[axis=z]")
    p.por(10, K, 8, "waxed_cut_copper").por(9, K, 8, "waxed_cut_copper_slab[type=top]").por(11, K, 8, "waxed_cut_copper_slab[type=top]")
    p.encher((10, K - 2, 8), (10, K - 1, 8), "iron_chain[axis=y]").por(10, K - 3, 8, "waxed_chiseled_copper")
    # em volta: o jardim com o ipê, o relógio de sol e a murada
    arrimo(p, 0, 20, 4, 18, 17)
    p.encher((4, C, 13), (12, C, 14), REDONDA).encher((9, C, 15), (12, C, 17), REDONDA)
    for x in (4, 5):
        p.por(x, C, 13, LISA)
    ipe_da_serra(p, 16, C + 1, 15, 2, 6, 2.9)
    for x in (10, 11):
        banco(p, x, C + 1, 17, "north", e.madeira)
    for a_ in (-1, 0, 1):
        for b_ in (-1, 0, 1):
            p.por(5 + a_, C + 1, 16 + b_, "polished_tuff_slab[type=bottom]" if a_ or b_ else "polished_tuff")
    p.por(5, C + 2, 16, "iron_bars")
    samambaias(p, 1, 4, 2, 17, C + 1, 5, .75), samambaias(p, 13, 12, 19, 17, C + 1, 6, .4), samambaias(p, 15, 4, 19, 4, C + 1, 7, .8), samambaias(p, 3, 14, 8, 17, C + 1, 8, .4)
    for x in (1, 19):
        lampiao(p, e, x, C + 1, 2)
    ladrilho(p, 10, C, 1, 1)
    p.marcar("ponto", 10, C + 1, 8).marcar("ponto", 7, C + 1, 14)
    return p.fechar()


# ------------------------------------------------------------------ o terreiro: o casario dos galetos
def casario_dos_galetos(c):
    """O terreiro da serra é uma ladeirinha com três casinhas coladas, cada uma de uma cor e um degrau acima da outra, como as da gente: dentro delas tem
    ninho e luz. O poleiro fica no largo da frente, com a bica, o milho e o ipê."""
    e, C = E, CHAO
    p = Peca(15, 17, 15)
    a, b, d, g = tintas(c)
    alicerce(p, e, 1, 8, 13, 12)
    for i, k in enumerate((b, d, g)):                                            # da direita para a esquerda, subindo
        x0, x1, F = 1 + 4 * i, 5 + 4 * i, C + i
        m = x0 + 2
        # o pedaço de ladeira na frente da porta
        p.encher((x0, C, 6), (x1, F, 7), MURO).encher((x0, F, 6), (x1, F, 7), REDONDA)
        if i:
            p.encher((x0, F, 6), (x0, F, 7), "stone_brick_stairs[facing=east]").por(x1, F + 1, 6, "cobblestone_wall")
        p.encher((x0, C, 8), (x1, F, 12), MURO).encher((x0 + 1, F, 9), (x1 - 1, F, 11), e.piso)
        p.paredes((x0, F + 1, 8), (x1, F + 3, 12), e.parede).encher((x0 + 1, F + 1, 9), (x1 - 1, F + 5, 11), "air")
        p.encher((x0 + 1, F + 1, 8), (x1 - 1, F + 1, 8), k.faixa)
        for x in (x0, x1):
            for z in (8, 12):
                p.encher((x, C + 1, z), (x, F + 3, z), SABAO)
        # a porta deles: um vão com a verga da cor e as folhas abertas
        p.encher((m, F + 1, 8), (m, F + 2, 8), "air").por(m, F + 3, 8, k.faixa)
        for x in (m - 1, m + 1):
            p.encher((x, F + 1, 7), (x, F + 2, 7), folha(k.folha, "north", True, "bottom"))
        vao(p, k, m, F + 2, 12, "south", alt=1, folhas=False, k=i)
        p.encher((x0 + 1, F + 1, 11), (x1 - 1, F + 1, 11), "hay_block[axis=x]").encher((m, F + 1, 10), (m, F + 1, 11), "moss_carpet")
        luz(p, m, F + 4, 10)
        t = Canal(e)
        t.duas_aguas(x0 - 1, x1 + (i == 2) - (i < 2), 7, 13, F + 4, "bte", "bte")
        t.pontas.clear()
        t.oitao(p, (x0, x1) if i == 2 else (x0,), range(8, 13), F + 4)
        t.por(p, {(x, z) for x in range(x0, x1 + (i == 2)) for z in (8, 12)} | {(x, z) for x in ((x0, x1) if i == 2 else (x0,)) for z in range(8, 13)})
    # o largo da frente
    murada(p, [(x, z) for x in range(15) for z in range(15) if (x in (0, 14) or z in (0, 14)) and not (z == 0 and 6 <= x <= 8)], C + 1, 3, [(0, 0), (14, 0), (0, 14), (14, 14)])
    for x in (6, 8):
        p.por(x, C + 1, 0, SABAO).por(x, C + 2, 0, e.luz)
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    for x in range(1, 14):
        for z in range(1, 6):
            if abs(x - 7) <= 1 or z in (4, 5) and x < 12 and (x - 6) ** 2 + (z - 4) ** 2 * 5 < 30:
                p.por(x, C, z, REDONDA)
    poleiro(p, e, 7, C + 1, 4, "north", 2)
    p.por(12, C + 1, 5, "water_cauldron[level=3]").por(12, C + 2, 5, "tripwire_hook[facing=north]").por(13, C + 1, 5, "mossy_cobblestone").por(13, C + 2, 5, "potted_fern")
    p.por(11, C + 1, 5, "large_fern[half=lower]").por(11, C + 2, 5, "large_fern[half=upper]")
    p.por(2, C + 1, 3, "composter[level=7]").por(1, C + 1, 3, "hay_block[axis=x]").por(1, C + 2, 3, "potted_dandelion").por(1, C + 1, 4, "hay_block[axis=z]")
    banco(p, 10, C + 1, 2, "south", e.madeira), banco(p, 11, C + 1, 2, "south", e.madeira)
    ipe_da_serra(p, 3, C + 1, 13, 3, 6, 2.6)
    samambaias(p, 9, 5, 10, 5, C + 1, 4, .9), samambaias(p, 1, 13, 13, 13, C + 1, 5, .7)
    canteiro(p, 9, 1, 13, 1, C + 1, FOLHAGEM + "|pink_tulip*2", 6, .9), canteiro(p, 1, 1, 5, 1, C + 1, FOLHAGEM + "|white_tulip*2", 7, .9)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 4, C + 1, 4)
    return p.fechar()


# ------------------------------------------------------------------ a pedra do morro
def matacoes(*pedras):
    """Altura (contada do chão) de um monte de pedras roliças; cada uma é (x, z, raio em x, raio em z, altura)."""
    def altura(x, z):
        return max((h * max(0, 1 - abs((x - cx) / rx) ** 3 - abs((z - cz) / rz) ** 3) ** .5 for cx, cz, rx, rz, h in pedras), default=0)
    return altura


def pedra_bruta(p, x, y, z, semente, limo=0):
    """Um pedaço de pedra do morro, cinza em manchas grandes. Não mexe no que já está posto. limo: até que altura ela é musgosa."""
    if p.dentro(x, y, z) and p.ver(x, y, z) is None:
        k = acaso((x + y) // 3, (y + z) // 2, (z - x) // 3, semente) * .8 + acaso(x, y, z, semente) * .2
        p.por(x, y, z, "mossy_cobblestone" if y <= limo and k > .6 else "stone" if k < .46 else "andesite" if k < .7 else "tuff")


def limo(p, x, y, z, semente, musgo=.55):
    """O alto de uma pedra: musgo onde a água demora e samambaia nas frestas."""
    pedra = ["minecraft:" + n for n in ("stone", "andesite", "tuff", "cobblestone")]
    if acaso(x // 2, 6, z // 2, semente) * .7 + acaso(x, 6, z, semente) * .3 < musgo and (p.ver(x, y, z) or ("",))[0] in pedra:
        p.por(x, y, z, "moss_block")
        k = acaso(x, 7, z, semente)
        if p.dentro(x, y + 1, z) and p.ver(x, y + 1, z) is None and k < .6:
            p.por(x, y + 1, z, "fern" if k < .3 else "short_grass" if k < .4 else "azalea" if k < .46 else "moss_carpet")


def rocha(p, altura, x0, z0, x1, z1, y, semente=1, musgo=.55):
    """Um monte de pedras que nasce do chão. altura(x, z): ver matacoes; y: a primeira camada acima do chão."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            h = round(altura(x, z) + acaso(x, 5, z, semente) * .7 - .35)
            if h > 0:
                for yy in range(y + h):
                    pedra_bruta(p, x, yy, z, semente, y + 1)
                limo(p, x, y + h - 1, z, semente, musgo)


def matacao(p, cx, cy, cz, rx, ry, rz, y0, semente=1, musgo=.6):
    """Uma pedra só, enorme e redonda, pousada em cima do que houver em y0."""
    for x in range(int(cx - rx - 1), int(cx + rx + 2)):
        for z in range(int(cz - rz - 1), int(cz + rz + 2)):
            alto = None
            for y in range(y0, int(cy + ry + 2)):
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2 <= 1 + acaso(x, y, z, semente) * .16 - .08 and p.dentro(x, y, z):
                    pedra_bruta(p, x, y, z, semente)
                    alto = y
            if alto is not None:
                limo(p, x, alto, z, semente, musgo)


def taioba(p, x, y, z, alto=1, lado="north"):
    """Folhona de beira d'água."""
    for h in range(alto):
        p.por(x, y + h, z, "big_dripleaf_stem[facing=%s]" % lado)
    p.por(x, y + alto, z, "big_dripleaf[facing=%s,tilt=none]" % lado)


def jardim_da_bica(c):
    """O jardim da bica: a água sai de uma calha de pedra no meio dos matacões, cai num poço raso e segue num corguinho entre samambaia e taioba. Do lado
    do poço, o monjolo, que soca o milho sozinho."""
    e, C = E, CHAO
    p = Peca(15, 19, 15)
    poco = {(x, z) for x in range(4, 11) for z in range(5, 10) if ((x - 7) / 2.8) ** 2 + ((z - 7.3) / 2.3) ** 2 <= 1}
    corgo = {(4, 6), (3, 6), (3, 5), (2, 5), (2, 4), (1, 4), (1, 3)}
    for x in range(1, 14):
        for z in range(1, 14):
            p.por(x, C, z, "moss_block" if acaso(x // 2, 0, z // 2, 41) < .5 else "grass_block")
    for x, z in poco | corgo:
        p.por(x, C - 1, z, "stone").por(x, C, z, "water").por(x, C + 1, z, "air")
    # a calha e a queda
    p.por(7, C + 4, 11, "stone").por(7, C + 3, 10, "chiseled_tuff_bricks").por(7, C + 4, 10, "water").por(7, C + 4, 9, "water[level=1]")
    p.encher((7, C + 1, 9), (7, C + 3, 9), "water[level=8]")
    for x in (6, 8):
        p.por(x, C + 4, 10, SABAO).por(x, C + 3, 10, SABAO).por(x, C + 5, 10, "tuff_brick_slab[type=bottom]")
    p.por(7, C + 5, 10, "tuff_brick_slab[type=bottom]")
    rocha(p, matacoes((4.6, 12, 3.6, 2.9, 7), (10.2, 12.4, 3.6, 2.6, 5), (7.5, 12.6, 2.4, 2.4, 6), (1.6, 12.6, 1.8, 1.8, 3)), 1, 9, 13, 13, C + 1, 42)
    # o caminho de pedra e a pontinha
    for x, z in ((7, 0), (7, 1), (7, 2), (7, 3), (6, 3), (8, 3), (5, 3), (4, 3), (3, 3), (9, 3), (10, 3), (10, 4), (11, 4), (11, 5), (4, 4), (4, 5)):
        p.por(x, C, z, REDONDA if (x, z) != (7, 0) else LISA).por(x, C + 1, z, "air")
    for x, z in ((3, 5), (3, 6)):                                                # duas lajes por cima do corguinho, para chegar no banco
        p.por(x, C, z, "stone_brick_slab[type=top,waterlogged=true]")
    murada(p, [(x, z) for x in range(15) for z in range(15) if (x in (0, 14) or z in (0, 14)) and (x, z) != (7, 0)], C + 1, 5, [(0, 0), (14, 0), (0, 14), (14, 14), (6, 0), (8, 0)])
    # o monjolo: a colher enche, a viga vira e o pilão desce
    for z in (7, 9):
        p.encher((11, C + 1, z), (11, C + 3, z), "dark_oak_fence")
    p.encher((10, C + 3, 8), (13, C + 3, 8), "stripped_spruce_log[axis=x]").por(9, C + 3, 8, "spruce_stairs[facing=east]")
    p.por(13, C + 2, 8, "spruce_fence").por(13, C + 1, 8, "composter[level=7]").por(12, C + 1, 9, "barrel[facing=up]").por(12, C + 2, 9, "potted_fern").por(13, C + 1, 10, "hay_block[axis=x]")
    # um ipê em cima da pedra, e a beira do poço
    ipe_da_serra(p, 11, C + 3, 12, 1, 5, 2.6)
    for x, z, h in ((3, 8, 1), (10, 5, 0), (12, 6, 1)):
        taioba(p, x, C + 1, z, h, "north")
    for x, z in ((4, 9), (10, 6), (6, 4), (1, 6)):
        p.por(x, C + 1, z, "mossy_cobblestone_slab[type=bottom]")
    p.por(6, C + 1, 6, "lily_pad").por(8, C + 1, 7, "lily_pad").por(5, C + 1, 8, "lily_pad")
    banco(p, 12, C + 1, 3, "south", e.madeira), banco(p, 13, C + 1, 3, "south", e.madeira), banco(p, 2, C + 1, 8, "north", e.madeira)
    lampiao(p, e, 2, C + 1, 1), lampiao(p, e, 13, C + 1, 5)
    for x, z in ((8, 9), (6, 9), (9, 4)):                                        # luz rente à água, cada uma na sua pedra: de noite a queda brilha
        p.por(x, C, z, "mossy_cobblestone").por(x, C + 1, z, e.luz)
    samambaias(p, 1, 1, 13, 9, C + 1, 43, .55)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 11, C + 1, 4)
    return p.fechar()


def pe_de_cafe(p, x, y, z, semente=1):
    """Um pé de café: moita escura com a fruta vermelha grudada."""
    p.por(x, y, z, "azalea_leaves[persistent=true]")
    for lado, (dx, dz) in PASSO.items():
        if acaso(x + dx, y, z + dz, semente) < .5 and p.dentro(x + dx, y, z + dz) and p.ver(x + dx, y, z + dz) is None:
            p.por(x + dx, y, z + dz, "mangrove_button[face=wall,facing=%s]" % lado)


def cafezal(c):
    """O cafezal em curva de nível: três degraus de pedra que abraçam o morro, com os pés de café em fila, e lá em cima um banco para ver a vila. Embaixo,
    o terreiro de tijolo onde o café seca, riscado de rodo."""
    e, C = E, CHAO
    p = Peca(15, 17, 15)
    a, b, d, g = tintas(c)

    def degrau(x, z):
        r = math.hypot((x - 7) * .92, z - 15.5)
        return 3 if r < 4.4 else 2 if r < 7 else 1 if r < 9.6 else 0
    for x in range(1, 14):
        for z in range(1, 14):
            k = degrau(x, z)
            beira = k and min(degrau(x + i, z + j) for i, j in PASSO.values()) < k
            p.encher((x, C, z), (x, C + k, z), MURO)
            if not k:
                continue
            if x == 7:
                p.por(x, C + k, z, "stone_brick_stairs[facing=south]" if beira else REDONDA).por(x, C + k + 1, z, "air")
            elif not beira:
                p.por(x, C + k, z, "podzol" if acaso(x, 1, z, 51) < .4 else "coarse_dirt")
            else:
                p.por(x, C + k, z, "mossy_cobblestone" if acaso(x, 2, z, 51) < .4 else "cobblestone")
    # a tulha lá do alto, com um alpendre e o banco de olhar a vila
    A = C + 3
    p.encher((4, A, 11), (10, A, 13), LISA).encher((4, A + 1, 11), (10, A + 7, 13), "air")
    p.encher((4, A + 1, 12), (10, A + 3, 13), e.parede).encher((4, A + 1, 12), (10, A + 1, 13), b.faixa).encher((5, A + 1, 12), (9, A + 1, 12), b.faixa)
    for x in (4, 10):
        p.encher((x, A + 1, 13), (x, A + 3, 13), SABAO).encher((x, A + 1, 11), (x, A + 3, 11), e.esteio + "[axis=y]")
    entrada(p, g, 7, A + 1, 12)
    vao(p, d, 7, A + 2, 13, "south", alt=1)
    p.por(7, A + 1, 13, "barrel[facing=north]")
    t = Canal(e)
    t.duas_aguas(3, 11, 10, 14, A + 4, "be", "be")
    t.pontas.clear()
    t.oitao(p, (4, 10), range(11, 14), A + 4), t.oitao(p, range(5, 10), (12,), A + 4)
    t.por(p, {(x, z) for x in range(4, 11) for z in (11, 13)} | {(x, z) for x in (4, 10) for z in range(11, 14)})
    p.por(7, A + 3, 11, e.luz + "[hanging=true]")
    banco(p, 5, A + 1, 11, "north", e.madeira), banco(p, 9, A + 1, 11, "north", e.madeira)
    ipe_da_serra(p, 12, C + 2, 9, 2, 5, 2.4)
    # as fileiras de café
    for x in range(1, 14):
        for z in range(1, 14):
            k = degrau(x, z)
            if k and x != 7 and (p.ver(x, C + k, z) or ("",))[0] in ("minecraft:podzol", "minecraft:coarse_dirt") and p.ver(x, C + k + 1, z) is None:
                if acaso(x, 3, z, 53) < .86:
                    pe_de_cafe(p, x, C + k + 1, z, 52)
                else:
                    p.por(x, C + k + 1, z, "composter[level=7]" if acaso(x, 4, z, 53) < .5 else "fern")
    # o terreiro de secar, riscado de rodo
    for x in range(1, 14):
        for z in range(1, 6):
            if not degrau(x, z) and x != 7:
                p.por(x, C, z, "bricks")
                if x in (3, 5, 9, 11) and 1 < z < 5:
                    p.por(x, C + 1, z, "red_carpet" if x == 11 else "brown_carpet")
    p.por(13, C + 1, 1, "composter[level=7]").por(12, C + 1, 1, "barrel[facing=up]").por(12, C + 2, 1, "red_carpet").por(1, C + 1, 1, "hay_block[axis=x]").por(2, C + 1, 1, "composter[level=7]")
    murada(p, [(x, z) for x in range(15) for z in range(15) if (x in (0, 14) or z in (0, 14)) and (x, z) != (7, 0)], C + 1, 6, [(0, 0), (14, 0), (0, 14), (14, 14)])
    for x in (6, 8):
        p.por(x, C + 1, 0, SABAO).por(x, C + 2, 0, e.luz)
    p.por(7, C, 0, LISA)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, A + 1, 11)
    return p.fechar()


# ------------------------------------------------------------------ a benzedeira
def casa_da_lapa(c):
    """A casa da benzedeira fica embaixo de uma pedra só, enorme e torta, que é o telhado e a parede dos fundos dela. A chaminé fura a pedra, um ipê
    nasceu lá em cima e, no canto do alpendre, pinga água o ano inteiro num tacho."""
    e, C = E, CHAO
    p = Peca(13, 27, 16)
    a, b, d, g = tintas(c)
    F = C + 1
    ervas = "fern*3|lily_of_the_valley*2|allium*2|azure_bluet*2|oxeye_daisy|cornflower|short_grass"
    alicerce(p, e, 2, 3, 10, 12)
    p.encher((2, F, 5), (10, F, 12), MURO).encher((3, F, 6), (9, F, 11), e.piso).encher((2, F, 3), (10, F, 4), LISA)
    p.encher((3, F + 1, 6), (9, F + 3, 11), "air").paredes((2, F + 1, 5), (10, F + 3, 12), e.parede)
    p.encher((3, F + 1, 12), (9, F + 3, 12), LISA)
    for x in (2, 10):
        p.encher((x, F + 1, 5), (x, F + 3, 5), SABAO)
        p.encher((x, F + 1, 3), (x, F + 3, 3), "dark_oak_fence")
    p.encher((2, F + 4, 3), (10, F + 4, 3), "dark_oak_slab[type=bottom]")
    p.encher((3, F + 1, 3), (9, F + 3, 4), "air")
    entrada(p, a, 8, F + 1, 5)
    capacho(p, 8, F + 1, 4, gente=0)
    banca(p, "benzedeira", 4, F + 1, 3)
    vao(p, d, 4, F + 2, 5, "north", vaso=False, folhas=False, larg=2, alt=1)
    vao(p, b, 2, F + 2, 8, "west", alt=1), vao(p, g, 10, F + 2, 8, "east", alt=1)
    # as pedras: uma em pé nos fundos e a grande deitada por cima de tudo
    chamine(p, e, 9, 11, F + 1, F + 10, "bricks")
    ipe_da_serra(p, 3, F + 8, 9, 2, 5, 2.7)
    rocha(p, matacoes((3.5, 13.8, 4, 2.6, 8), (9.6, 14, 3.6, 2.4, 6)), 0, 12, 12, 15, C + 1, 61)
    matacao(p, 4.6, F + 6, 8.8, 5.6, 4.6, 6.6, F + 4, 62), matacao(p, 9, F + 5, 10, 4.2, 3.4, 5.4, F + 4, 63)
    # o alpendre: ervas secando na beirada da pedra, o tacho do pinga-pinga e os vasos
    for x in range(3, 10):
        if x != 8 and not _vazio(p, x, F + 4, 4):
            p.por(x, F + 3, 4, ("hanging_roots", "spore_blossom", "hanging_roots", "pale_hanging_moss[tip=true]")[x % 4])
    p.por(6, F + 1, 3, "potted_lily_of_the_valley").por(9, F + 1, 3, a.flores[0]).por(6, F + 1, 4, "barrel[facing=up]").por(6, F + 2, 4, "potted_fern")
    p.encher((7, F, 2), (9, F, 2), "stone_brick_stairs[facing=south]").encher((2, F, 2), (6, F, 2), MURO).por(10, F, 2, MURO)
    p.por(10, F + 1, 2, e.luz).por(6, F + 1, 2, e.luz)
    # a horta de remédio, na frente e dos lados
    p.encher((7, C, 0), (9, C, 1), REDONDA)
    murada(p, [(0, z) for z in range(1, 13)] + [(12, z) for z in range(1, 13)], C + 1, 7, [(0, 1), (12, 1), (0, 12), (12, 12)])
    for x in (1, 2, 3, 4, 5, 6, 10, 11):
        p.por(x, C + 1, 0, "mossy_cobblestone_wall" if x % 3 else "cobblestone_wall")
    p.por(0, C + 1, 0, SABAO).por(0, C + 2, 0, e.luz).por(12, C + 1, 0, SABAO).por(12, C + 2, 0, e.luz)
    canteiro(p, 1, 1, 6, 1, C + 1, ervas, 21, .95), canteiro(p, 10, 1, 11, 2, C + 1, ervas, 22, .95), canteiro(p, 1, 2, 1, 11, C + 1, ervas, 23, .85), canteiro(p, 11, 3, 11, 11, C + 1, ervas, 25, .85)
    for z in range(5, 9):                                                        # onde a pedra passa da parede, pinga
        if (p.ver(11, F + 4, z) or ("minecraft:air",))[0] in ("minecraft:stone", "minecraft:andesite", "minecraft:tuff"):
            p.por(11, F + 3, z, "pointed_dripstone[vertical_direction=down,thickness=tip]").por(11, C, z, "stone").por(11, C + 1, z, "water_cauldron[level=3]")
            break
    # dentro
    tapete(p, 4, 7, 7, 9, F + 1, "green", "white")
    cama(p, 4, F + 1, 10, "west", "white")
    bau(p, 5, F + 1, 11, "north"), p.por(3, F + 1, 11, "barrel[facing=up]").por(3, F + 2, 11, "candle[candles=3,lit=true]")
    fogao_a_lenha(p, 8, F + 1, 11, "north", -1)
    p.por(9, F + 1, 9, "barrel[facing=up]").por(9, F + 2, 9, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]").por(9, F + 1, 7, "composter[level=6]")
    p.por(3, F + 1, 6, "bookshelf").por(3, F + 2, 6, "potted_allium")
    mesa(p, e, 6, F + 1, 8, "potted_lily_of_the_valley"), assento(p, 5, F + 1, 8, "east", e.madeira), assento(p, 7, F + 1, 8, "west", e.madeira)
    prateleira(p, e, 6, F + 3, 11, "north", "allium", "honey_bottle", "fern"), prateleira(p, e, 5, F + 3, 11, "north", "glass_bottle", "lily_of_the_valley", "bowl")
    luz(p, 6, F + 4, 8)
    for x, z in ((4, 7), (5, 9), (8, 7), (8, 9)):
        p.por(x, F + 3, z, "hanging_roots")
    p.marcar("ponto", 8, C + 1, 0)
    return p.fechar()


# ------------------------------------------------------------------ a pracinha
def flor_caida(p, cx, cz, raio, y, semente, cheio=.3, onde=lambda x, z: True):
    """A flor que o ipê soltou, no musgo que cresce nas frestas da pedra. y: a camada do chão."""
    for x in range(int(cx - raio), int(cx + raio) + 1):
        for z in range(int(cz - raio), int(cz + raio) + 1):
            if math.hypot(x - cx, z - cz) <= raio and acaso(x, 8, z, semente) < cheio and onde(x, z) and p.dentro(x, y, z) and not _vazio(p, x, y, z) and _vazio(p, x, y + 1, z):
                p.por(x, y, z, "moss_block").por(x, y + 1, z, "pink_petals[facing=%s,flower_amount=%d]" % (GIRO[int(acaso(x, 9, z, semente) * 4)], 2 + int(acaso(x, 9, z, semente + 1) * 3)))


def chafariz_de_parede(p, cx, z, y, cores):
    """O chafariz de cidade antiga: uma parede caiada com cantos e frontão de pedra, três nichos (cada um de uma cor) de onde a água cai, e o tanque
    comprido na frente. Ocupa cx - 5 a cx + 5; a parede fica em z e z + 1 e o tanque em z - 3 a z - 1. y: onde se pisa."""
    a, b = cx - 5, cx + 5
    p.encher((a, y - 1, z - 3), (b, y - 1, z + 1), LISA)
    p.encher((a, y, z), (b, y + 5, z + 1), "white_concrete").encher((a, y, z), (b, y, z + 1), SABAO)
    for x in (a, b):
        p.encher((x, y, z), (x, y + 5, z + 1), SABAO)
    for x, c in zip((cx - 3, cx, cx + 3), cores):
        p.encher((x, y + 1, z + 1), (x, y + 3, z + 1), c.faixa).por(x, y + 1, z, SABAO).por(x, y + 2, z, "water").por(x, y + 3, z, "air").por(x, y + 4, z, "chiseled_tuff_bricks")
        p.por(x, y + 2, z - 1, "water[level=1]").por(x, y + 1, z - 1, "water[level=8]")
    # o tanque
    p.encher((a, y, z - 3), (b, y, z - 1), "polished_tuff").encher((a + 1, y, z - 2), (b - 1, y, z - 1), "water")
    for x in (cx - 3, cx, cx + 3):
        p.por(x, y - 1, z - 2, "ochre_froglight[axis=y]")
    # a cimalha e o frontão, com as voltas de pedra
    for x in range(a - 1, b + 2):
        p.por(x, y + 6, z, "tuff_brick_slab[type=bottom]" if x in (a - 1, b + 1) else SABAO).por(x, y + 6, z + 1, "tuff_brick_slab[type=bottom]" if x in (a - 1, b + 1) else SABAO)
        if a <= x <= b:
            p.por(x, y + 6, z - 1, "tuff_brick_stairs[facing=south,half=top]")
    for zz in (z, z + 1):
        for h, meia in ((7, 3), (8, 2), (9, 1)):
            p.encher((cx - meia, y + h, zz), (cx + meia, y + h, zz), "white_concrete" if h < 9 else SABAO)
            p.por(cx - meia - (h == 7), y + h, zz, "tuff_brick_stairs[facing=east]").por(cx + meia + (h == 7), y + h, zz, "tuff_brick_stairs[facing=west]")
        p.por(cx - 3, y + 7, zz, SABAO).por(cx + 3, y + 7, zz, SABAO)
    p.por(cx, y + 8, z, "chiseled_tuff_bricks")
    for x in (a, b):
        p.por(x, y + 7, z, "tuff_brick_wall").por(x, y + 8, z, "potted_fern")


def pracinha_do_ipe(c):
    """A pracinha do chafariz: um ipê velho no meio, com banco de pedra em toda a volta, e no fundo a parede das três bicas."""
    e, C = E, CHAO
    p = Peca(17, 26, 17)
    a, b, d, g = tintas(c)
    for x in range(17):
        for z in range(17):
            r = math.hypot(x - 8, z - 7)
            p.por(x, C, z, LISA if 3.4 < r < 4.4 or 7 <= x <= 9 and z < 4 else REDONDA)
    chafariz_de_parede(p, 8, 14, C + 1, (a, g, b))
    volta = [(x, z) for x in (0, 16) for z in range(17)] + [(x, z) for x in range(1, 16) for z in (0, 16) if z == 0 and not 5 < x < 11 or z == 16 and not 3 <= x <= 13]
    murada(p, volta, C + 1, 8, [(0, 0), (16, 0), (0, 16), (16, 16), (5, 0), (11, 0)])
    primavera(p, [(x, 16) for x in range(3, 14)], C + 1, C + 7, 71, .85)
    # o ipê no canteiro redondo e os bancos em volta
    p.encher((6, C + 1, 5), (10, C + 1, 9), "air")
    for x in range(6, 11):
        for z in range(5, 10):
            if abs(x - 8) + abs(z - 7) <= 3 and max(abs(x - 8), abs(z - 7)) < 2:
                p.por(x, C, z, "grass_block").por(x, C + 1, z, "grass_block")
    ipe_da_serra(p, 8, C + 2, 7, 1, 8, 4.4, .2, False)
    for x, z in ((7, 7), (8, 6), (9, 8)):                                        # as raízes
        p.por(x, C + 2, z, "cherry_wood[axis=y]")
    flor_caida(p, 8, 7, 1.5, C + 1, 77, .75), flor_caida(p, 8, 7, 6, C, 77, .3, lambda x, z: z > 3 or not 6 < x < 10)
    for i in (-1, 0, 1):
        for x, z, lado in ((8 + i, 5, "north"), (8 + i, 9, "south"), (6, 7 + i, "west"), (10, 7 + i, "east")):
            banco(p, x, C + 1, z, lado, "stone_brick")
    for x in (6, 10):
        for z in (5, 9):
            p.por(x, C + 1, z, SABAO).por(x, C + 2, z, e.luz if (x + z) % 4 == 3 else "potted_fern")
    # as mesas de pedra, o canteiro dos lados e os lampiões
    for x, z in ((3, 4), (13, 4)):
        p.por(x, C + 1, z, "tuff_brick_wall").por(x, C + 2, z, "polished_tuff_slab[type=bottom]")
        assento(p, x - 1, C + 1, z, "east", "tuff_brick"), assento(p, x + 1, C + 1, z, "west", "tuff_brick")
    for x0, x1 in ((1, 1), (15, 15)):
        samambaias(p, x0, 1, x1, 15, C + 1, 72, .85)
    samambaias(p, 2, 1, 5, 1, C + 1, 73, .9), samambaias(p, 11, 1, 14, 1, C + 1, 74, .9), samambaias(p, 2, 14, 2, 15, C + 1, 75, .9), samambaias(p, 14, 14, 14, 15, C + 1, 76, .9)
    for x, z in ((2, 9), (14, 9), (6, 1), (10, 1)):
        lampiao(p, e, x, C + 1, z)
    lampiao_de_parede(p, 3, C + 4, 14), lampiao_de_parede(p, 13, C + 4, 14)
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 3).marcar("ponto", 8, C + 1, 10).marcar("ponto", 4, C + 1, 7).marcar("ponto", 12, C + 1, 7)
    return p.fechar()


# ------------------------------------------------------------------ a rua e a entrada
def calcamento(x, z, semente, calcada):
    """O pé de moleque com a capistrana, a faixa de pedra lisa que corre no meio da rua: de um bloco na vila, de três na cidade."""
    return LISA(x, 0, z) if x == 4 or calcada and x in (3, 5) else REDONDA(x, semente, z)


def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A ladeira da serra: pedra redonda com a faixa lisa no meio, mureta com musgo e vaso, samambaia atrás dela e lampião em poste de ferro."""
    meio = comprido // 2
    for z in range(comprido):
        for x in range(2, 7):
            if calcada or x not in (2, 6) or acaso(x, 0, z, semente) > .15:
                p.por(x, 0, z, calcamento(x, z, semente, calcada))
    for x, fora, tem in ((1, 0, oeste), (7, 8, leste)):
        for z in range(comprido):
            passa = tem and meio - 8 <= z <= meio + 8
            k = (z + (4 if x == 7 else 0)) % 9
            if passa:
                p.por(fora, 0, z, LISA).por(x, 0, z, LISA)
            elif 0 < z < comprido - 1:
                q = acaso(x, 1, z, semente)
                if k in (0, 8):
                    p.por(x, 0, z, MURO).por(x, 1, z, MURO).por(x, 2, z, "potted_fern" if q < .4 else e.cores[int(q * 37) % 4].flores[int(q * 91) % 3] if q < .75 else "moss_carpet")
                elif k != 4 and q < .88:
                    p.por(x, 0, z, MURO).por(x, 1, z, "mossy_cobblestone_wall" if acaso(x, 2, z, semente) < .45 else "cobblestone_wall")
                if acaso(fora, 1, z, semente + 2) < .8:
                    p.por(fora, 0, z, e.canteiro)
                    f = sortear("fern*4|pink_petals*3|short_grass|azalea|lily_of_the_valley", acaso(fora, 2, z, semente))
                    p.por(fora, 1, z, f + "[facing=%s,flower_amount=3]" % GIRO[z % 4] if f == "pink_petals" else f)
            if k == 4 and 0 < z < comprido - 1:
                p.por(x, 0, z, MURO).por(x, 1, z, e.pe).encher((x, 2, z), (x, 3, z), "iron_bars").por(x, 4, z, e.luz)


def porteira(e, calcada=False):
    """A entrada é o aqueduto velho, que traz a água do morro para a vila: a estrada passa no arco do meio, com a placa pendurada, e de um lado a água cai do
    alto num tanque."""
    C, T, D = CHAO, 7, CHAO + 9
    p = Peca(17, 22, 15)
    for z in range(15):
        for x in range(6, 11):
            if calcada or x not in (6, 10) or acaso(x, 0, z, 4) > .2 and z > 1:
                p.por(x, C, z, calcamento(x - 4, z, 4, calcada))
    p.encher((0, 0, T - 1), (5, C, T + 1), MURO).encher((11, 0, T - 1), (16, C, T + 1), MURO)
    p.encher((0, C + 1, T - 1), (16, D, T + 1), e.parede).encher((0, C + 1, T - 1), (16, C + 2, T + 1), MURO)
    # os arcos: o grande, da estrada, e um menor de cada lado
    for x0, x1, topo in ((6, 10, C + 7), (1, 3, C + 6), (13, 15, C + 6)):
        p.encher((x0, C + 1, T - 1), (x1, topo - 1, T + 1), "air")
        if x1 - x0 > 2:
            p.encher((x0 + 1, topo, T - 1), (x1 - 1, topo, T + 1), "air")
        for z in range(T - 1, T + 2):
            for h in range(1 + (x1 - x0 > 2)):
                p.por(x0 + h, topo - 1 + h, z, "tuff_brick_stairs[facing=west,half=top]").por(x1 - h, topo - 1 + h, z, "tuff_brick_stairs[facing=east,half=top]")
        for z in (T - 1, T + 1):                                                 # as pedras da volta
            for h in range(2 + (x1 - x0 > 2)):
                for x in (x0 - 1 + h, x1 + 1 - h):
                    p.por(x, topo - 1 + h, z, SABAO)
            p.por(x0 - 1, topo - 2, z, "polished_tuff").por(x1 + 1, topo - 2, z, "polished_tuff").encher((x0 + 2, topo + 1, z), (x1 - 2, topo + 1, z), SABAO)
            p.por((x0 + x1) // 2, topo + (x1 - x0 > 2), z, "chiseled_tuff_bricks")
    # o rego, lá em cima, com mato nas beiras
    for x in range(17):
        for z, lado in ((T - 2, "south"), (T + 2, "north")):
            p.por(x, D, z, "tuff_brick_stairs[facing=%s,half=top]" % lado)
        p.por(x, D + 1, T, "water" if 0 < x < 16 else SABAO)
        for z in (T - 1, T + 1):
            k = acaso(x, 1, z, 91)
            p.por(x, D, z, SABAO).por(x, D + 1, z, "moss_block" if k < .3 else SABAO)
            if k < .55:
                p.por(x, D + 2, z, "fern" if k < .16 else "azalea" if k < .22 else "short_grass" if k < .3 else "moss_carpet")
    # a queda e o tanque
    p.por(2, D + 1, T - 1, "water[level=1]").por(2, D + 2, T - 1, "air").por(2, D, T - 2, "air").por(2, D + 1, T - 2, "water[level=2]").encher((2, C + 2, T - 2), (2, D, T - 2), "water[level=8]")
    p.encher((0, C, 2), (4, C, T - 2), LISA).encher((0, C + 1, 2), (4, C + 1, T - 2), "polished_tuff").encher((1, C + 1, 3), (3, C + 1, T - 2), "water")
    p.encher((1, C + 1, T - 1), (3, C + 1, T - 1), "polished_tuff").por(0, C + 2, 2, "potted_fern").por(4, C + 2, 2, e.luz)
    # a placa e a luz
    p.por(8, C + 6, T, "air")
    placa(p, 8, C + 6, T, "north")
    for x in (5, 11):
        lampiao_de_parede(p, x, C + 4, T - 1), lampiao_de_parede(p, x, C + 4, T + 1, "south")
    p.por(14, C + 5, T, e.luz + "[hanging=true]").por(2, C + 5, T, e.luz + "[hanging=true]")
    primavera(p, [(x, T - 2) for x in (12, 13, 15, 16)], C + 1, C + 6, 92, .75), primavera(p, [(x, T + 2) for x in range(0, 5)], C + 1, C + 6, 93, .75)
    # o barranco dos lados
    for x0, x1 in ((0, 4), (12, 16)):
        for x in range(x0, x1 + 1):
            for z in (0, 14):
                if x not in (4, 12):
                    p.por(x, C, z, MURO).por(x, C + 1, z, "mossy_cobblestone_wall" if acaso(x, 3, z, 94) < .5 else "cobblestone_wall")
    ipe_da_serra(p, 13, C + 1, 11, 3, 5, 2.7)
    jabuticabeira(p, 2, C + 1, 11, 2, 2.2)
    for x0, z0, x1, z1 in ((0, 1, 5, 1), (12, 1, 16, 4), (12, 9, 16, 13), (0, 9, 4, 13)):
        plantar(p, e, x0, z0, x1, z1, C + 1, FOLHAGEM, x0 + z0, .6)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


# ------------------------------------------------------------------ onde a rua da cidade acaba
def lavadouro(e, calcada=False):
    """Rua que acaba na bica das lavadeiras: um telhado comprido em cima do tanque, a água caindo da parede, as pedras de bater roupa e o varal cheio."""
    C = CHAO
    p = Peca(17, 17, 17)
    a, b, d, g = e.cores
    fim_de_rua(p, e, e.pedra if calcada else e.rua)
    p.encher((2, C, 0), (14, C, 8), LISA)
    p.encher((3, C + 1, 1), (13, C + 4, 2), e.parede).encher((3, C + 1, 1), (13, C + 1, 2), SABAO)
    for x, c in zip((5, 8, 11), (a, b, g)):
        p.encher((x - 1, C + 2, 2), (x + 1, C + 3, 2), c.faixa).por(x, C + 3, 2, "water").por(x, C + 3, 3, "water[level=1]").por(x, C + 2, 3, "water[level=8]")
    p.encher((3, C + 1, 3), (13, C + 1, 6), "polished_tuff").encher((4, C + 1, 3), (12, C + 1, 5), "water")
    for x in range(4, 13):                                                       # as pedras de bater roupa, inclinadas para a água
        if x % 3 != 2:
            p.por(x, C + 1, 6, "polished_tuff_stairs[facing=south]")
    p.por(5, C + 2, 6, "white_carpet").por(11, C + 2, 6, "light_blue_carpet").por(8, C + 2, 6, "yellow_carpet").por(3, C + 2, 5, "decorated_pot").por(13, C + 2, 5, "potted_fern")
    for x in (3, 13):
        for z in (1, 7):
            p.encher((x, C + 1, z), (x, C + 4, z), SABAO)
        p.encher((x, C + 4, 2), (x, C + 4, 6), e.esteio + "[axis=z]")
    p.encher((4, C + 4, 7), (12, C + 4, 7), e.esteio + "[axis=x]")
    t = Canal(e)
    t.duas_aguas(2, 14, 0, 8, C + 5, "btbt", "btbt")
    t.pontas.clear()
    t.oitao(p, (3, 13), range(1, 8), C + 5)
    t.por(p, {(x, z) for x in range(3, 14) for z in (1, 7)} | {(x, z) for x in (3, 13) for z in range(1, 8)})
    for x in (6, 10):
        p.por(x, C + 3, 7, e.luz + "[hanging=true]")
    primavera(p, [(x, 0) for x in range(3, 14)], C + 1, C + 4, 83, .8)
    # o largo: varal, cesto, banco e árvore
    varal(p, e, 2, C + 1, 10, 5, ("white", "blue", "white"), "z"), varal(p, e, 14, C + 1, 9, 5, ("red", "white", "yellow"), "z")
    p.por(4, C + 1, 9, "barrel[facing=up]").por(4, C + 2, 9, "white_carpet").por(12, C + 1, 9, "composter[level=0]").por(12, C + 2, 9, "light_blue_carpet")
    banco(p, 4, C + 1, 11, "east", e.madeira), banco(p, 12, C + 1, 11, "west", e.madeira)
    ipe_da_serra(p, 14, C + 1, 15, 3, 5, 2.6), jabuticabeira(p, 2, C + 1, 15, 1, 2.2)
    lampiao(p, e, 5, C + 1, 13), lampiao(p, e, 11, C + 1, 13)
    for i, (x0, z0, x1, z1) in enumerate(((0, 0, 1, 14), (15, 0, 16, 13), (3, 14, 5, 16), (11, 14, 12, 16))):
        plantar(p, e, x0, z0, x1, z1, C + 1, FOLHAGEM, 3 + i, .6 if i < 2 else .7)
    p.marcar("ponto", 7, C + 1, 8).marcar("ponto", 10, C + 1, 8).marcar("ponto", 8, C + 1, 10)
    ladrilho(p, 8, C, 12)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


def mirante(e, calcada=False):
    """Rua que acaba no mirante: um baluarte redondo de pedra com parapeito, uma luneta de cobre para olhar o vale e um ipê debruçado."""
    C, A = CHAO, CHAO + 3
    p = Peca(17, 21, 17)
    fim_de_rua(p, e, e.pedra if calcada else e.rua)
    chao, beira = disco(5.6), aro(5.6)
    for x, z in chao:
        p.encher((8 + x, 0, 6 + z), (8 + x, A - 1, 6 + z), MURO).por(8 + x, A, 6 + z, SABAO if 3.4 < math.hypot(x, z) < 4.4 else REDONDA)
    for x, z in beira:
        k = acaso(x, 1, z, 81)
        if not (abs(x) < 2 and z > 0):
            canto = (x + z) % 4 == 0
            p.por(8 + x, A, 6 + z, SABAO).por(8 + x, A + 1, 6 + z, SABAO)
            if canto:
                p.por(8 + x, A + 2, 6 + z, e.luz if k < .5 else "potted_fern" if k < .75 else e.cores[int(k * 40) % 4].flores[0])
    # a escada, em três degraus largos
    for i in range(3):
        p.encher((7, C + 1, 13 - i), (9, C + 1 + i, 13 - i), MURO).encher((7, C + 1 + i, 13 - i), (9, C + 1 + i, 13 - i), "stone_brick_stairs[facing=north]")
        p.encher((7, C + 2 + i, 13 - i), (9, C + 3 + i, 13 - i), "air")
        for x in (6, 10):
            p.encher((x, C + 1, 13 - i), (x, C + 1 + i, 13 - i), MURO).por(x, C + 2 + i, 13 - i, "potted_fern" if i == 0 else "cobblestone_wall")
    # a luneta, no pé de pedra: o canudo de cobre, a lente na ponta e a ocular
    p.por(8, A + 1, 2, "tuff_brick_wall").encher((8, A + 2, 1), (8, A + 2, 2), "waxed_cut_copper")
    p.por(8, A + 2, 0, "light_blue_stained_glass").por(8, A + 2, 3, "polished_blackstone_button[face=wall,facing=south]")
    for x, z, lado in ((4, 5, "east"), (4, 6, "east"), (12, 7, "west"), (12, 6, "west"), (6, 9, "north"), (10, 9, "north")):
        banco(p, x, A + 1, z, lado, e.madeira)
    for x, z in ((11, 3), (10, 3), (11, 4)):
        p.por(x, A, z, "grass_block")
    ipe_da_serra(p, 11, A + 1, 3, 1, 6, 3.1)
    # o pé do baluarte
    primavera(p, [(8 + x, 6 + z) for x, z in aro(6.5) if z > 1 and abs(x) > 3], C + 1, C + 3, 82, .6)
    jabuticabeira(p, 2, C + 1, 14, 2, 2.2)
    lampiao(p, e, 5, C + 1, 14), lampiao(p, e, 11, C + 1, 14)
    for i, (x0, z0, x1, z1) in enumerate(((0, 9, 4, 16), (12, 9, 16, 16), (0, 0, 3, 3), (13, 0, 16, 3))):
        plantar(p, e, x0, z0, x1, z1, C + 1, FOLHAGEM, 3 + i, .6 if i < 2 else .5)
    p.marcar("ponto", 8, A + 1, 6).marcar("ponto", 6, A + 1, 4).marcar("ponto", 8, C + 1, 14)
    ladrilho(p, 8, C, 15)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


# ------------------------------------------------------------------ o que descansa no largo e o que enfeita a cidade
def vagonete(p, e, x, y, z):
    """O vagonete do garimpo, parado no fim do trilho com a caçamba cheia de pedra. (x, z) é o meio dele; o trilho segue até x + 3."""
    p.encher((x - 1, y, z), (x + 1, y, z), "polished_blackstone")
    for d, lado in ((-1, "north"), (1, "south")):
        for a in (-1, 1):
            p.por(x + a, y, z + d, "grindstone[face=floor,facing=east]")
        for a in (-1, 0, 1):
            p.por(x + a, y + 1, z + d, "dark_oak_stairs[facing=%s,half=top]" % OPOSTO[lado])
    p.encher((x - 1, y + 1, z), (x + 1, y + 1, z), "dark_oak_planks")
    monte = ("andesite_slab", "calcite", "tuff_slab"), ("cobblestone_slab", "cobblestone", "andesite_slab"), ("tuff_slab", "andesite", "granite_slab")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, y + 2, z + b, monte[a + 1][b + 1] + ("[type=bottom]" if "slab" in monte[a + 1][b + 1] else ""))
    p.encher((x + 2, y - 1, z), (x + 3, y - 1, z), "gravel").encher((x + 2, y, z), (x + 3, y, z), "rail[shape=east_west]")


def bule(p, e, x, y, z):
    """O bule de café, gigante, de louça branca com a beira azul, servindo numa caneca: a água cai do bico na caneca, no meio de um tanque, e um vapor sobe
    da boca."""
    louca, azul = "smooth_quartz", "blue_concrete"
    bx, cx = x + 2, x - 3

    def volta(mx, r, h, half):
        """Uma volta de degraus de louça em cima (o ombro) ou embaixo (o pé) de um corpo redondo."""
        for lado, (dx, dz) in PASSO.items():
            for k in range(1 - r, r):
                p.por(mx + dx * r + dz * k, y + h, z + dz * r + dx * k, "smooth_quartz_stairs[facing=%s,half=%s]" % (OPOSTO[lado], half))

    for a in range(-5, 6):
        for b in range(-4, 5):
            r = (a / 4.9) ** 2 + (b / 3.4) ** 2
            if r <= 1:
                p.por(x + a, y - 1, z + b, "ochre_froglight[axis=y]" if r < .5 and (a + b) % 3 == 0 else LISA).por(x + a, y, z + b, "water" if r < .62 else "polished_tuff")
    # a barriga com a faixa, o ombro e o gargalo
    for h in range(8):
        for a, b in disco(2.3 if 0 < h < 4 else 1.5):
            p.por(bx + a, y + h, z + b, azul if h == 7 or h == 2 and max(abs(a), abs(b)) == 2 else louca)
    volta(bx, 2, 0, "top"), volta(bx, 2, 4, "bottom")
    p.por(bx, y + 7, z, "campfire[lit=true,signal_fire=false,facing=north]")
    # o bico, que sobe em degrau, e a asa
    p.por(bx - 3, y + 1, z, "smooth_quartz_stairs[facing=east,half=top]").encher((bx - 3, y + 2, z), (bx - 3, y + 4, z), louca)
    p.por(bx - 4, y + 3, z, "smooth_quartz_stairs[facing=east,half=top]").por(bx - 4, y + 4, z, louca)
    p.encher((bx - 4, y + 5, z - 1), (bx - 4, y + 5, z + 1), azul).por(bx - 3, y + 5, z, azul)
    p.por(bx - 4, y + 5, z, "water").por(cx, y + 5, z, "water[level=1]").encher((cx, y + 2, z), (cx, y + 4, z), "water[level=8]")
    for a, h in ((2, 6), (3, 6), (4, 5), (4, 4), (4, 3), (3, 2)):
        p.por(bx + a, y + h, z, azul)
    # a caneca, com a beira e a asa azuis
    volta(cx, 1, 0, "top")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            if a and b:
                p.por(cx + a, y, z + b, "smooth_quartz_stairs[facing=%s,half=top]" % ("south" if b < 0 else "north"))
            if a or b:
                p.por(cx + a, y + 1, z + b, louca).por(cx + a, y + 2, z + b, "blue_carpet")
    p.por(cx, y, z, louca).por(cx, y + 1, z, "water").por(cx, y + 1, z - 2, azul)


def praca(x, z, d):
    """O calçamento da cidade: pé de moleque e, em volta da roda, uma guirlanda de flor de ipê feita de pedra rosa."""
    if d < 11:
        return LISA(x, 0, z)
    for i in range(12):
        a = math.radians(30 * i + 15)
        fx, fz = x - round(14.4 * math.sin(a)), z - round(14.4 * math.cos(a))
        if fx == fz == 0:
            return "yellow_concrete"
        if max(abs(fx), abs(fz)) <= 2 and (abs(fx) + abs(fz) in (1, 3) or abs(fx) == abs(fz) == 1):
            return "pink_concrete"
    return SABAO if 13.8 < d < 15 else REDONDA(x, 0, z)


# ------------------------------------------------------------------ o que o traçado usa
E.praca, E.leito, E.porteira, E.parado, E.fonte, E.poco, E.mirante = praca, leito, porteira, vagonete, bule, lavadouro, mirante

BIOMAS = ("minecraft:meadow", "minecraft:cherry_grove", "minecraft:windswept_hills", "minecraft:windswept_forest")
CASAS = dict(arco=casa_do_arco, sobrado=sobrado, oleiro=casa_do_oleiro, tecela=casa_da_tecela)
GRANDES = dict(tropeiros=casa_dos_tropeiros, sobradinhos=sobradinhos)
MARCO = torre
TERREIRO = casario_dos_galetos
VERDES = dict(bica=jardim_da_bica, cafezal=cafezal)
BENZEDEIRA = casa_da_lapa
PRACINHA = pracinha_do_ipe
