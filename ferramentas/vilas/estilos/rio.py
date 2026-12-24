"""Beira-rio: casa de tábua pintada em cima de estacas, telhado felpudo de palha, rua de toras na lama, igarapé, canoa e porto.

As ruas são estivas: toras deitadas na lama, uma ao lado da outra. Na água elas viram trapiche.
"""
from ..kit import *
from ..pecas import Peca
from ..tracado import RUA, placa, plantar

PALHA = Telha("oak*4|mud_brick*2|jungle*2|spruce")
TABUA = mistura("jungle_planks*3|spruce_planks*2|oak_planks")
LAMA = mistura("mud*3|packed_mud*2|muddy_mangrove_roots")
ESTACA = "mangrove_log"
CLARA = "stripped_pale_oak_log"                                                  # os cantos e as molduras das casas
DEGRAU = "jungle_stairs[facing=south]"
FUNDO = "jungle_stairs[facing=north]"


# ------------------------------------------------------------------ as plantas do lugar
def acai(p, x, y, z, alto=8, semente=1):
    """Touceira de açaí: duas ou três palmeiras finas que saem do mesmo pé, cada uma para um lado."""
    lados = sorted(((0, 0), (1, 1), (-1, 1), (1, -1), (-1, -1)), key=lambda d: (d != (0, 0), acaso(x + d[0], y, z + d[1], semente)))
    for i, (a, b) in enumerate(lados[:2 + semente % 2]):
        q, h = (x + a, z + b), alto - 2 * i
        if not p.dentro(q[0], y, q[1]) or p.na_roda(*q) or p.ver(q[0], y, q[1]) is not None and i:
            continue
        p.encher((q[0], y, q[1]), (q[0], y + h - 1, q[1]), "mangrove_fence")
        t = y + h
        folhas = [(0, 0, 0), (0, 1, 0)] + [(c * n, 1 - n, d * n) for c, d in PASSO.values() for n in (1, 2)]
        for dx, dy, dz in folhas:
            r = q[0] + dx, t + dy, q[1] + dz
            if p.dentro(*r) and p.ver(*r) is None and not p.na_roda(r[0], r[2]):
                p.por(*r, "jungle_leaves[persistent=true]")


def ingazeiro(p, x, y, z, alto=5, semente=1, raio=3.6):
    """Ingazeiro: copa larga e chata, com as favas verdes penduradas por baixo."""
    p.encher((x, y, z), (x, y + alto, z), "jungle_log[axis=y]")
    for i, (dx, dz) in enumerate(PASSO.values()):
        if p.dentro(x + dx, y, z + dz):
            p.por(x + dx, y + alto + i % 2, z + dz, "jungle_log[axis=%s]" % ("x" if dx else "z"))
    folha = "mangrove_leaves[persistent=true]"
    livre = lambda a, h, b: p.dentro(a, h, b) and not p.na_roda(a, b) and p.ver(a, h, b) is None
    for h, r in ((alto - 1, raio - .5), (alto, raio), (alto + 1, raio * .8), (alto + 2, raio * .45)):
        n = int(r + 1)
        for dx in range(-n, n + 1):
            for dz in range(-n, n + 1):
                d = math.hypot(dx, dz)
                if d <= r and (d < r - 1 or acaso(x + dx, h, z + dz, semente) < .7) and (h != alto - 1 or d > 1.5) and livre(x + dx, y + h, z + dz):
                    p.por(x + dx, y + h, z + dz, folha)
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            q = x + dx, y + alto - 2, z + dz
            if acaso(*q, semente + 3) < .16 and livre(*q) and (p.ver(q[0], q[1] + 1, q[2]) or ("",))[0] == "minecraft:mangrove_leaves":
                p.por(*q, "mangrove_propagule[hanging=true,age=4,stage=0,waterlogged=false]")


def bananeira(p, x, y, z, alto=3, semente=1):
    """Bananeira: tronco mole e folhas compridas que caem para os quatro lados."""
    p.encher((x, y, z), (x, y + alto - 1, z), "bamboo_fence")
    p.por(x, y + alto, z, "oak_leaves[persistent=true]")
    for i, (a, b) in enumerate(PASSO.values()):
        for n, h in ((1, 0), (2, 0), (2, -1)) if (i + semente) % 2 else ((1, 1), (2, 1), (2, 0)):
            q = x + a * n, y + alto + h, z + b * n
            if p.dentro(*q) and p.ver(*q) is None and not p.na_roda(q[0], q[2]):
                p.por(*q, "oak_leaves[persistent=true]")


def agua(p, lugares, fundo="mud", sobe=0):
    """Um lago raso: um bloco de água no lugar do chão, com o fundo de lama."""
    for x, z in lugares:
        p.por(x, CHAO - 1 + sobe, z, fundo).por(x, CHAO + sobe, z, "water[level=0]")


def margem(p, lugares, semente=1, cheio=.5):
    """A beira do lago: lama, samambaia e folhas largas."""
    molhado = set(lugares)
    for x, z in sorted({(x + a, z + b) for x, z in molhado for a, b in PASSO.values()} - molhado):
        if not p.dentro(x, 0, z) or p.ver(x, CHAO, z) is not None:
            continue
        p.por(x, CHAO, z, "mud" if acaso(x, 0, z, semente) < .6 else "moss_block")
        if p.ver(x, CHAO + 1, z) is None and acaso(x, 1, z, semente) < cheio:
            p.por(x, CHAO + 1, z, ("fern", "big_dripleaf[facing=%s]" % GIRO[int(acaso(x, 2, z, semente) * 97) % 4], "blue_orchid", "short_grass", "moss_carpet")[int(acaso(x, 3, z, semente) * 5)])


def vitoria(p, x, z, lado="north"):
    """Vitória-régia: a folha grande, rente à água."""
    p.por(x, CHAO, z, "big_dripleaf[facing=%s,waterlogged=true]" % lado)


# ------------------------------------------------------------------ coisas de quem vive na água
def canoa(p, x, y, z, giro=0, comprido=7, madeira="warped", friso="pale_oak"):
    """Canoa. Três de largura; (x, z) é a proa, que com giro 0 aponta para o norte."""
    v, n = p.em(x, y, z, giro), comprido - 1
    for i in range(1, n):
        v.por(-1, 0, i, madeira + "_stairs[facing=east,half=top]").por(1, 0, i, madeira + "_stairs[facing=west,half=top]").por(0, 0, i, friso + "_slab[type=bottom]")
    v.por(0, 0, 0, madeira + "_stairs[facing=south,half=top]").por(0, 0, n, madeira + "_stairs[facing=north,half=top]")
    v.por(0, 1, 0, madeira + "_slab[type=bottom]").por(0, 1, n, madeira + "_slab[type=bottom]").por(0, 0, n // 2, friso + "_planks")


def rede(p, x0, x1, y, z, cor, senta=True):
    """Rede de dormir entre dois esteios que já estão lá."""
    meio = (x0 + x1) // 2
    for x in range(x0 + 1, x1):
        p.por(x, y, z, "%s_slab[type=%s]" % (cor, "bottom" if x == meio else "top"))
    if senta:
        p.marcar("banco", meio, y, z, "north")


def tecido(c):
    """A cor da rede e da canoa: nunca a mesma da parede."""
    return {"yellow": "bamboo", "cyan": "warped", "red": "mangrove", "white": "cherry"}[c.pano]


def cestos(p, x, y, z, *pilhas):
    """Cestos de açaí empilhados; cada número é a altura de uma pilha."""
    for i, n in enumerate(pilhas):
        for h in range(n):
            p.por(x + i, y + h, z, "composter[level=%d]" % (7 if h == n - 1 else 0))


# ------------------------------------------------------------------ partes das casas
def estacas(p, e, x0, z0, x1, z1, F, xs, zs):
    """O assoalho em cima das estacas. Embaixo fica vazio: lama, canoa e o que mais couber."""
    p.encher((x0, F, z0), (x1, F, z1), e.ladrilho)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, CHAO, z) is None:
                p.por(x, CHAO, z, LAMA)
    for x in xs:
        for z in zs:
            p.encher((x, CHAO - 1, z), (x, F - 1, z), ESTACA + "[axis=y]")


def escadinha(p, x0, x1, z, F, corrimao=()):
    """Escada de tábua, da terra ao assoalho: um degrau por bloco, subindo para o sul. corrimao: os x das duas beiras."""
    for i in range(F - CHAO):
        p.encher((x0, CHAO + 1 + i, z + i), (x1, CHAO + 1 + i, z + i), DEGRAU)
        for x in corrimao:
            p.por(x, CHAO + 1 + i, z + i, ESTACA + "[axis=y]" if i == F - CHAO - 1 else "jungle_fence").por(x, CHAO + 2 + i, z + i, "jungle_fence")
            p.encher((x, CHAO + 1, z + i), (x, CHAO + 1 + i, z + i), "jungle_fence")


def tabuado(p, c, x0, z0, x1, z1, y, alto):
    """As quatro paredes de tábua pintada, com os cantos e a faixa de cima claros; por dentro fica ar."""
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), c.faixa)
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + alto - 1, z), CLARA + "[axis=y]")


def empena(p, c, t, xs, zs, y):
    """O triângulo de tábua até embaixo da palha."""
    for x in xs:
        for z in zs:
            for yy in range(y, t.altura(x, z) + 1):
                p.por(x, yy, z, c.faixa)


def varandado(p, e, c, x0, x1, z0, z1, F, postes, vaos=(), luzes=(), alto=3, lados=()):
    """Esteio nas pontas, colunas finas claras no meio, viga e guarda-corpo da cor da casa. vaos: os x sem guarda-corpo."""
    for x in range(x0, x1 + 1):
        if x in postes:
            p.encher((x, F + 1, z0), (x, F + alto, z0), e.esteio + "[axis=y]" if x in (x0, x1) else "pale_oak_fence")
        elif x not in vaos:
            p.por(x, F + 1, z0, grade(c))
        p.por(x, F + alto + 1, z0, e.esteio + "[axis=x]")
    for x in luzes:
        p.por(x, F + alto, z0, e.luz + "[hanging=true]")
    for x in lados:
        for z in range(z0 + 1, z1 + 1):
            p.por(x, F + 1, z, grade(c))


def grade(c):
    """A cerquinha da varanda, pintada da cor da casa."""
    return c.faixa.replace("_planks", "_fence")


def franja(p, t, fora=()):
    """A palha que sobra na beira do telhado. fora: os lugares onde ela atrapalharia quem passa."""
    for (x, z), (_, y, tipo, _) in t.c.items():
        if tipo in "be" and any((x + a, z + b) not in t.c for a, b in PASSO.values()) and (x, z) not in fora and p.ver(x, y - 1, z) is None and acaso(x, y, z, 91) < .8:
            p.por(x, y - 1, z, "hanging_roots")


def comer(p, e, x, y, z, flor):
    mesa(p, e, x, y, z, flor)
    assento(p, x - 1, y, z, "east", e.madeira)
    assento(p, x + 1, y, z, "west", e.madeira)


def frente(p, e, x0, x1, z, portoes):
    """Cerca de varas com um esteio de tempos em tempos e um vaso em cima dos dois da entrada."""
    for x in range(x0, x1 + 1):
        if x in portoes:
            continue
        perto = any(x + d in portoes for d in (-1, 1))
        if perto or x in (x0, x1):
            p.encher((x, CHAO + 1, z), (x, CHAO + 1 + perto, z), ESTACA + "[axis=y]")
            if perto:
                p.por(x, CHAO + 3, z, "potted_fern")
        else:
            p.por(x, CHAO + 1, z, e.cerca)


def _prato(x, z, d):
    """Praça da cidade: assoalho de tábua comprida e, em volta da roda, um prato de barro com dentes vermelhos e brancos."""
    if 9.7 < d < 10.7 or 14.1 <= d < 15.1:
        return "brown_terracotta"
    if 9.7 < d < 14.1:
        u = math.atan2(z, x) * 20 / math.tau % 1
        return "red_terracotta" if 1 - abs(2 * u - 1) > (d - 10.7) / 3.4 else "white_terracotta"
    return assoalho(x, 0, z)


def assoalho(x, y, z):
    """Tábuas de cinco blocos, desencontradas."""
    return ("jungle_planks", "spruce_planks", "jungle_planks", "oak_planks", "spruce_planks")[int(acaso(x, 0, (z + 3 * x) // 5, 5) * 5)]


E = Estilo(
    id="rio",
    cores=[Cor("warped_planks", "bamboo_door", "bamboo_trapdoor", ("potted_orange_tulip", "potted_dandelion", "potted_torchflower"), "yellow"),
           Cor("cherry_planks", "warped_door", "warped_trapdoor", ("potted_blue_orchid", "potted_allium", "potted_cornflower"), "cyan"),
           Cor("bamboo_planks", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_red_tulip", "potted_pink_tulip"), "red"),
           Cor("mangrove_planks", "pale_oak_door", "pale_oak_trapdoor", ("potted_oxeye_daisy", "potted_white_tulip", "potted_lily_of_the_valley"), "white")],
    parede="pale_oak_planks",
    telha=PALHA,
    cumeeira=Telha("spruce*3|mud_brick"),
    madeira="jungle", esteio="stripped_jungle_log",
    base=mistura("packed_mud*3|mud_bricks*2|muddy_mangrove_roots"),
    piso=mistura("jungle_planks*4|oak_planks"),
    ladrilho=assoalho,
    capa="mangrove", luz="waxed_copper_lantern", movel="oak",
    rua=TABUA,
    pedra=assoalho,
    roda=mistura("packed_mud"), risco=mistura("red_terracotta"),
    aro=mistura("stripped_jungle_log*3|stripped_mangrove_log"),
    praca=_prato,
    jardim="fern*4|blue_orchid*3|large_fern*2|torchflower|short_grass*2",
    arbusto="azalea|flowering_azalea",
    moita="flowering_azalea|azalea|large_fern",
    mato="short_grass*4|fern*5|large_fern*2",
    beira="fern*5|large_fern*2|short_grass*4|blue_orchid*2|azalea",
    mureta="mud_bricks*3|packed_mud*2",
    sebe="jungle_leaves[persistent=true]*9|azalea_leaves[persistent=true]*5|flowering_azalea_leaves[persistent=true]*3",
    pe=ESTACA, guia="mangrove*3|jungle*2",
    degrau="jungle_stairs", degrau_da_cidade="mud_brick_stairs", aterro="packed_mud", arrimo="mud_bricks", ponte="jungle_planks", estaca=ESTACA,
    arvore=lambda p, x, y, z, s: acai(p, x, y, z, 9, s),
    sombra=lambda p, x, y, z, s: ingazeiro(p, x, y, z, 5, s),
    alta=lambda p, x, y, z, s: acai(p, x, y, z, 9 + s % 2, s),
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_do_acai(c):
    """Onze de frente em cima das estacas, com varanda e rede; o açaí sai do quintal e a canoa dorme embaixo do assoalho."""
    e, C = E, CHAO
    p = Peca(13, 19, 19)
    F = C + 3
    # a água entra por trás e passa embaixo da casa
    lago = {(x, z) for x in range(2, 11) for z in range(9, 18) if abs(x - 6) + max(0, 11 - z) * 1.6 < 4.6 - (z > 16)}
    agua(p, lago)
    estacas(p, e, 1, 4, 11, 13, F, (1, 6, 11), (4, 7, 10, 13))
    p.encher((2, F, 8), (10, F, 12), e.piso)
    tabuado(p, c, 1, 7, 11, 13, F + 1, 4)
    varandado(p, e, c, 1, 11, 4, 6, F, (1, 4, 8, 11), (5, 6, 7, 2, 3), luzes=(6,), lados=(1, 11))
    escadinha(p, 5, 7, 1, F)
    t = Telhado(e)
    t.duas_aguas(0, 12, 3, 14, F + 4, "tbteee", "eeeee")
    t.por(p, [(x, z) for x in (1, 11) for z in range(7, 14)] + [(x, z) for x in range(1, 12) for z in (7, 13)])
    empena(p, c, t, (1, 11), range(7, 14), F + 5)
    franja(p, t, {(x, 3) for x in (4, 5, 6, 7, 8)})
    porta(p, 6, F + 1, 7, "north", c.porta)
    capacho(p, 6, F + 1, 6, gente=2)
    rede(p, 1, 4, F + 1, 4, tecido(c))
    janela(p, e, c, 3, F + 2, 7, "north", alt=2)
    janela(p, e, c, 9, F + 2, 7, "north", alt=2, vaso=False)                      # embaixo dela fica o banco
    for x, lado in ((1, "west"), (11, "east")):
        janela(p, e, c, x, F + 2, 10, lado, alt=2, k=x)
        p.por(x, F + 6, 9, e.vidro)
    janela(p, e, c, 4, F + 2, 13, "south", alt=2, k=2)
    # o jirau de trás, com a escadinha para a canoa
    p.encher((6, F, 14), (10, F, 15), e.ladrilho)
    for x in (6, 10):
        p.encher((x, C - 1, 15), (x, F - 1, 15), ESTACA)
    porta(p, 8, F + 1, 13, "south", c.porta)
    p.encher((6, F + 1, 15), (10, F + 1, 15), grade(c)).por(10, F + 1, 14, grade(c)).por(6, F + 1, 14, "barrel[facing=up]")
    cestos(p, 9, F + 1, 14, 1)
    banco(p, 9, F + 1, 6, "north", e.madeira)
    banco(p, 10, F + 1, 6, "north", e.madeira)
    p.por(2, F + 1, 6, "decorated_pot").por(4, F + 1, 6, "potted_fern")
    # embaixo do assoalho
    cestos(p, 9, C + 1, 5, 2, 1)
    p.por(2, C + 1, 6, "barrel[facing=up]").por(3, C + 1, 6, "barrel[facing=south]")
    canoa(p, 6, C + 1, 11, 0, 7, tecido(c))
    # terreno
    frente(p, e, 0, 12, 0, (5, 6, 7))
    p.encher((5, C, 0), (7, C, 0), TABUA)
    canteiro(p, 1, 1, 3, 3, C + 1, e.jardim, 1, .8)
    canteiro(p, 9, 1, 11, 3, C + 1, e.jardim, 2, .8)
    fundos(p, e, 0, 12, 1, 18)
    margem(p, lago, 3)
    acai(p, 11, C + 1, 16, 10, 2)
    acai(p, 1, C + 1, 16, 9, 3)
    for x, z in ((4, 16), (8, 15), (7, 17)):
        if (x, z) in lago:
            p.por(x, C + 1, z, "lily_pad")
    # dentro
    cama(p, 3, F + 1, 11, "south", c.pano)
    bau(p, 2, F + 1, 12, "north")
    comer(p, e, 5, F + 1, 9, "potted_orange_tulip")
    p.por(10, F + 1, 12, "smoker[facing=north,lit=true]").por(10, F + 1, 11, "crafting_table").por(10, F + 1, 9, "water_cauldron[level=3]").por(6, F + 1, 12, "decorated_pot")
    p.por(2, F + 1, 8, "bookshelf").por(2, F + 2, 8, "potted_fern")
    prateleira(p, e, 5, F + 3, 12, "north", "sweet_berries", "bowl", "cod")
    prateleira(p, e, 10, F + 3, 10, "west", "bowl", "sweet_berries", "bowl")
    pano_de_parede(p, 3, F + 3, 12, "north", c.pano)
    tapete(p, 4, 8, 8, 10, F + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 10, F + 5, 10, 6)
    p.marcar("ponto", 6, C + 1, 0).marcar("porta", 8, F + 1, 14, "south")
    return p.fechar()


def casa_do_canoeiro(c):
    """A maior: empena para a rua, varanda na frente e, do lado, o igarapé com a canoa debaixo de um rancho de palha."""
    e, C = E, CHAO
    p = Peca(17, 19, 20)
    F = C + 3
    lago = {(x, z) for x in range(11, 16) for z in range(2, 18)} | {(x, z) for x in range(4, 11) for z in range(15, 18)} | {(x, z) for x in (9, 10) for z in range(9, 15)}
    agua(p, lago)
    estacas(p, e, 1, 4, 9, 14, F, (1, 5, 9), (4, 7, 11, 14))
    p.encher((2, F, 7), (8, F, 13), e.piso)
    tabuado(p, c, 1, 6, 9, 14, F + 1, 4)
    varandado(p, e, c, 1, 9, 4, 5, F, (1, 3, 7, 9), (4, 5, 6), luzes=(4, 6), lados=(1, 9))
    escadinha(p, 4, 6, 1, F)
    t = Telhado(e)
    t.duas_aguas(0, 10, 5, 15, F + 4, "teeee", "teeee", eixo="z")
    a = Telhado(e)
    a.agua(range(0, 11), range(3, 5), F + 4, "bt", "south")
    a.por(p)
    t.por(p, [(x, z) for x in (1, 9) for z in range(6, 15)])
    empena(p, c, t, range(1, 10), (6, 14), F + 5)
    franja(p, a, {(x, 3) for x in range(3, 8)}), franja(p, t)
    p.encher((4, F + 6, 6), (6, F + 6, 6), e.vidro).por(5, F + 7, 6, e.vidro)
    porta(p, 5, F + 1, 6, "north", c.porta)
    capacho(p, 5, F + 1, 5, gente=2)
    for x in (3, 7):
        janela(p, e, c, x, F + 2, 6, "north", alt=2, vaso=False, folhas=False)
    for z in (8, 11):
        janela(p, e, c, 1, F + 2, z, "west", alt=2, k=z)
    janela(p, e, c, 9, F + 2, 9, "east", alt=2)
    janela(p, e, c, 7, F + 2, 14, "south", alt=2, k=2)
    porta(p, 3, F + 1, 14, "south", c.porta)
    p.encher((2, F, 15), (4, F, 15), e.ladrilho).encher((2, C + 3, 16), (4, C + 3, 16), "jungle_stairs[facing=north]")
    for i in (1, 2):
        p.encher((2, C + 3 - i, 16 + i), (4, C + 3 - i, 16 + i), "jungle_stairs[facing=north]")
    for x in (2, 4):
        p.encher((x, C + 1, 15), (x, F - 1, 15), ESTACA)
    banco(p, 2, F + 1, 5, "north", e.madeira)
    banco(p, 8, F + 1, 5, "north", e.madeira)
    # o rancho da canoa: palha em quatro estacas dentro d'água
    r = Telhado(e)
    r.duas_aguas(10, 16, 5, 16, C + 5, "bte", "bte", eixo="z")
    for x in (11, 15):
        for z in (6, 11, 15):
            p.encher((x, C - 1, z), (x, C + 4, z), ESTACA)
    r.por(p, [(x, z) for x in (11, 15) for z in (6, 11, 15)])
    franja(p, r, {(x, z) for x in (10,) for z in range(5, 17)})
    for z in (6, 15):
        p.encher((12, C + 5, z), (14, C + 5, z), ESTACA + "[axis=x]")
    p.encher((10, C, 1), (10, C, 14), TABUA).encher((7, C, 0), (9, C, 0), TABUA).encher((8, C, 1), (9, C, 1), TABUA)
    canoa(p, 13, C + 1, 7, 0, 8, tecido(c))
    p.por(13, C + 4, 11, e.luz + "[hanging=true]").por(13, C + 5, 11, ESTACA + "[axis=x]").encher((12, C + 5, 11), (14, C + 5, 11), ESTACA + "[axis=x]")
    vitoria(p, 12, 3), vitoria(p, 14, 4, "east"), vitoria(p, 13, 3, "south")
    p.por(15, C + 1, 2, "lily_pad").por(11, C + 1, 4, "lily_pad").por(14, C + 1, 17, "lily_pad").por(8, C + 1, 16, "lily_pad")
    # embaixo do assoalho: cestos, remos e a lenha
    cestos(p, 6, C + 1, 12, 1, 2)
    lenha(p, 3, 12, 4, 13, C + 1, tora="jungle_log")
    p.por(8, C + 1, 6, "barrel[facing=up]").por(8, C + 1, 7, "barrel[facing=west]").por(2, C + 1, 6, "barrel[facing=up]").por(2, C + 2, 6, "potted_fern")
    # terreno
    frente(p, e, 0, 16, 0, (4, 5, 6, 7, 8))
    p.encher((4, C, 0), (6, C, 0), TABUA)
    canteiro(p, 1, 1, 2, 3, C + 1, e.jardim, 1, .9), canteiro(p, 8, 2, 9, 3, C + 1, e.jardim, 2, .9)
    fundos(p, e, 0, 16, 1, 19)
    margem(p, lago, 5, .6)
    acai(p, 13, C + 1, 18, 10, 4), bananeira(p, 1, C + 1, 17, 3, 1)
    # dentro
    cama(p, 7, F + 1, 12, "south", c.pano)
    bau(p, 8, F + 1, 13, "north")
    comer(p, e, 4, F + 1, 9, "potted_blue_orchid")
    p.por(8, F + 1, 7, "smoker[facing=west,lit=true]").por(8, F + 1, 8, "barrel[facing=up]").por(2, F + 1, 7, "bookshelf").por(2, F + 2, 7, "potted_fern")
    p.por(5, F + 1, 13, "crafting_table").por(6, F + 1, 13, "decorated_pot")
    prateleira(p, e, 5, F + 3, 13, "north", "cod", "bowl", "fishing_rod")
    prateleira(p, e, 8, F + 3, 7, "west", "sweet_berries", "honey_bottle", "bowl")
    pano_de_parede(p, 7, F + 3, 13, "north", c.pano)
    tapete(p, 3, 8, 6, 10, F + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 8, F + 5, 10, 5)
    p.marcar("ponto", 5, C + 1, 0).marcar("ponto", 10, C + 1, 8).marcar("porta", 3, F + 1, 15, "south")
    return p.fechar()


def casa_do_estaleiro(c):
    """Dois andares em cima da oficina: embaixo, sem parede, uma canoa sendo feita; em cima, varanda em toda a frente."""
    e, C = E, CHAO
    p = Peca(13, 25, 19)
    F = C + 4
    S = F + 5
    estacas(p, e, 1, 5, 11, 13, F, (1, 11), (5, 9, 13))
    p.encher((1, C, 1), (11, C, 14), LAMA)
    p.encher((2, F, 8), (10, F, 12), e.piso)
    tabuado(p, c, 1, 7, 11, 13, F + 1, 4)
    p.encher((1, S, 5), (11, S, 13), e.piso)
    tabuado(p, c, 1, 7, 11, 13, S + 1, 4)
    varandado(p, e, c, 1, 11, 5, 6, F, (1, 4, 8, 11), (9, 10), alto=3, lados=(1, 11))
    varandado(p, e, c, 1, 11, 5, 6, S, (1, 4, 8, 11), (), luzes=(6,), alto=3, lados=(1, 11))
    # a escada sobe de lado, na frente da oficina
    for i in range(4):
        p.encher((6 + i, C + 1 + i, 3), (6 + i, C + 1 + i, 4), "jungle_stairs[facing=east]")
    p.encher((10, F, 3), (11, F, 4), e.ladrilho).encher((9, F, 5), (10, F, 5), e.ladrilho)
    p.encher((11, C, 3), (11, F - 1, 3), ESTACA)
    p.encher((10, F + 1, 3), (11, F + 1, 3), grade(c)).por(11, F + 1, 4, grade(c))
    p.por(11, F + 1, 5, e.esteio + "[axis=y]")
    t = Telhado(e)
    t.duas_aguas(0, 12, 4, 14, S + 4, "tbeee", "teeee")
    t.por(p, [(x, z) for x in (1, 11) for z in range(7, 14)])
    empena(p, c, t, (1, 11), range(7, 14), S + 5)
    franja(p, t)
    porta(p, 8, F + 1, 7, "north", c.porta)
    capacho(p, 8, F + 1, 6, gente=2)
    porta(p, 6, S + 1, 7, "north", c.porta)
    for x in (3, 5):
        janela(p, e, c, x, F + 2, 7, "north", alt=2, k=x, folhas=False)
    for x in (3, 9):
        janela(p, e, c, x, S + 2, 7, "north", alt=2, k=x)
    for y in (F, S):
        for x, lado in ((1, "west"), (11, "east")):
            janela(p, e, c, x, y + 2, 10, lado, alt=2, k=y + x)
        for x in (4, 8):
            janela(p, e, c, x, y + 2, 13, "south", alt=2, k=x)
    for x in (1, 11):
        p.por(x, S + 6, 9, e.vidro)
    rede(p, 1, 4, S + 1, 6, tecido(c), False)
    # escada de dentro
    p.encher((10, S, 8), (10, S, 11), "air").encher((9, S + 1, 8), (9, S + 1, 11), e.cerca)
    for i in range(5):
        if i:
            p.encher((10, F + 1, 8 + i), (10, F + i, 8 + i), e.madeira + "_planks")
        p.por(10, F + 1 + i, 8 + i, e.madeira + "_stairs[facing=south]")
    # a oficina: o casco no cavalete, tábua empilhada, serra
    for z in (8, 11):
        p.encher((4, C + 1, z), (6, C + 1, z), "stripped_spruce_log[axis=x]")
    canoa(p, 5, C + 2, 7, 0, 6, "oak", "birch")
    p.por(9, C + 1, 12, "stonecutter[facing=north]").por(10, C + 1, 12, "crafting_table").por(8, C + 1, 12, "barrel[facing=up]").por(8, C + 2, 12, e.luz)
    p.encher((9, C + 1, 7), (9, C + 1, 9), "stripped_oak_log[axis=z]").encher((10, C + 1, 7), (10, C + 1, 9), "stripped_oak_log[axis=z]").encher((10, C + 2, 7), (10, C + 2, 9), "oak_slab[type=bottom]")
    p.por(2, C + 1, 12, "barrel[facing=up]").por(2, C + 1, 11, "barrel[facing=east]").por(3, C + 1, 12, "oak_planks").por(3, C + 2, 12, "smithing_table")
    p.por(5, F - 1, 5, e.luz + "[hanging=true]").por(9, F - 1, 10, e.luz + "[hanging=true]")
    # terreno
    frente(p, e, 0, 12, 0, (5, 6))
    p.encher((5, C, 0), (6, C, 4), TABUA)
    canteiro(p, 1, 1, 4, 3, C + 1, e.jardim, 1, .8), canteiro(p, 8, 1, 11, 2, C + 1, e.jardim, 2, .8)
    fundos(p, e, 0, 12, 1, 18)
    ingazeiro(p, 9, C + 1, 16, 4, 6, 2.6), bananeira(p, 2, C + 1, 16, 3, 2)
    cestos(p, 5, C + 1, 16, 1, 2)
    # dentro, embaixo
    comer(p, e, 5, F + 1, 9, "potted_torchflower")
    p.por(2, F + 1, 12, "smoker[facing=north,lit=true]").por(3, F + 1, 12, "barrel[facing=up]").por(2, F + 1, 11, "crafting_table").por(5, F + 1, 12, "decorated_pot").por(2, F + 1, 8, "bookshelf").por(2, F + 2, 8, "potted_fern")
    prateleira(p, e, 6, F + 3, 12, "north", "bowl", "cod", "honey_bottle")
    tapete(p, 4, 8, 7, 10, F + 1, c.pano, "white" if c.pano != "white" else "red")
    luz(p, 6, S, 9)
    # em cima
    cama(p, 3, S + 1, 11, "south", c.pano)
    cama(p, 6, S + 1, 11, "south", "white")
    bau(p, 5, S + 1, 12, "north")
    p.por(2, S + 1, 12, "bookshelf").por(2, S + 2, 12, "potted_fern")
    pano_de_parede(p, 5, S + 3, 12, "north", c.pano)
    tapete(p, 3, 8, 7, 10, S + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 10, S + 5, 9, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("ponto", 7, C + 1, 9)
    return p.fechar()


def casa_da_farinha(c):
    """Estreita, de empena para a rua; do lado, o barracão onde a mandioca vira farinha num tacho de cobre."""
    e, C = E, CHAO
    p = Peca(13, 17, 17)
    F = C + 2
    estacas(p, e, 1, 3, 7, 12, F, (1, 4, 7), (3, 7, 12))
    p.encher((2, F, 6), (6, F, 11), e.piso)
    tabuado(p, c, 1, 5, 7, 12, F + 1, 4)
    varandado(p, e, c, 1, 7, 3, 4, F, (1, 7), (3, 4, 5), luzes=(4,), lados=(1, 7))
    escadinha(p, 3, 5, 1, F)
    t = Telhado(e)
    t.duas_aguas(0, 8, 2, 13, F + 4, "teee", "teee", eixo="z")
    t.por(p, [(x, z) for x in (1, 7) for z in range(3, 13)])
    empena(p, c, t, range(1, 8), (5, 12), F + 5)
    p.por(4, F + 6, 5, e.vidro)
    porta(p, 4, F + 1, 5, "north", c.porta)
    capacho(p, 4, F + 1, 4, gente=1)
    for x in (2, 6):
        p.por(x, F + 2, 5, e.vidro).por(x, F + 3, 5, e.vidro)
    janela(p, e, c, 1, F + 2, 8, "west", alt=2)
    janela(p, e, c, 4, F + 2, 12, "south", alt=2, k=1)
    # o barracão da farinha
    s = Telhado(e)
    s.agua(range(8, 13), range(4, 15), C + 4, "ebtbt", "west")
    for q in [q for q in s.c if q[0] == 8]:
        s.c[q] = (s.c[q][0], C + 6, "b", "west")
    s.por(p)
    p.encher((8, C, 4), (12, C, 14), mistura("packed_mud*3|coarse_dirt"))
    for z in (5, 9, 13):
        p.encher((12, C + 1, z), (12, C + 3, z), ESTACA)
    for x in range(9, 12):
        for z in range(8, 11):
            p.por(x, C + 1, z, "mud_bricks").por(x, C + 2, z, "waxed_cut_copper_slab[type=bottom]")
    p.por(10, C + 1, 8, "campfire[lit=true,signal_fire=false,facing=north]").por(10, C + 2, 9, "smooth_sandstone_slab[type=bottom]")
    p.por(9, C + 1, 13, "barrel[facing=up]").por(10, C + 1, 13, "composter[level=8]").por(11, C + 1, 13, "barrel[facing=up]").por(9, C + 2, 13, "white_carpet")
    p.encher((9, C + 2, 6), (9, C + 4, 6), "bamboo_fence").por(9, C + 1, 6, "water_cauldron[level=2]")  # o tipiti, que espreme a massa
    p.por(11, C + 1, 5, "decorated_pot").por(11, C + 1, 6, "barrel[facing=up]")
    franja(p, s, {(12, z) for z in range(5, 14)}), franja(p, t, {(x, z) for x, z in t.c if x == 8 or z == 2})
    # terreno
    frente(p, e, 0, 12, 0, (3, 4, 5, 6, 7, 8, 9))
    p.encher((3, C, 0), (9, C, 0), TABUA).encher((8, C, 1), (9, C, 3), TABUA)
    canteiro(p, 1, 1, 2, 2, C + 1, e.jardim, 1, .9), canteiro(p, 10, 1, 11, 3, C + 1, e.jardim, 2, .9)
    fundos(p, e, 0, 12, 1, 16)
    roca(p, 2, 14, 6, 15, C, ("potatoes[age=7]", "potatoes[age=6]", None, "potatoes[age=7]"), agua=4)
    bananeira(p, 10, C + 1, 15, 3, 3)
    # dentro
    cama(p, 3, F + 1, 10, "south", c.pano)
    bau(p, 2, F + 1, 11, "north")
    comer(p, e, 4, F + 1, 7, "potted_torchflower")
    p.por(6, F + 1, 11, "smoker[facing=north,lit=true]").por(5, F + 1, 11, "barrel[facing=up]").por(6, F + 1, 9, "crafting_table").por(6, F + 1, 6, "bookshelf").por(6, F + 2, 6, "potted_fern")
    prateleira(p, e, 6, F + 3, 9, "west", "bread", "bowl", "bread")
    prateleira(p, e, 5, F + 3, 11, "north", "bowl", "honey_bottle", "potato")
    pano_de_parede(p, 2, F + 3, 11, "north", c.pano)
    tapete(p, 3, 6, 5, 9, F + 1, c.pano, "white" if c.pano != "white" else "red")
    viga(p, e, 2, 6, F + 5, 8, 4)
    p.marcar("ponto", 4, C + 1, 0).marcar("quintal", 10, C + 1, 7)
    return p.fechar()


def casa_da_benzedeira(c):
    """Casinha de quatro águas no meio das ervas, com um lago de vitória-régia do lado; ela atende na varanda."""
    e, C = E, CHAO
    p = Peca(13, 16, 16)
    F = C + 2
    ervas = "fern*3|blue_orchid*2|allium|lily_of_the_valley|torchflower"
    estacas(p, e, 2, 3, 10, 11, F, (2, 6, 10), (3, 7, 11))
    p.encher((3, F, 7), (9, F, 10), e.piso)
    tabuado(p, c, 2, 6, 10, 11, F + 1, 4)
    varandado(p, e, c, 2, 10, 3, 5, F, (2, 10), (5, 6, 7, 8, 9, 3, 4), luzes=(3, 9), lados=(2, 10))
    escadinha(p, 5, 9, 1, F)
    t = Telhado(e)
    t.quatro_aguas(1, 11, 2, 12, F + 4, "teeee")
    t.por(p, [(x, z) for x in (2, 10) for z in range(3, 12)] + [(x, 11) for x in range(2, 11)])
    franja(p, t, {(x, 2) for x in range(1, 12)})
    porta(p, 8, F + 1, 6, "north", c.porta)
    capacho(p, 8, F + 1, 5, gente=0)
    janela(p, e, c, 4, F + 2, 6, "north", alt=2, folhas=False, vaso=False)
    janela(p, e, c, 2, F + 2, 8, "west", alt=2)
    janela(p, e, c, 10, F + 2, 8, "east", alt=2, k=1)
    janela(p, e, c, 6, F + 2, 11, "south", alt=2, k=2)
    banca(p, "benzedeira", 5, F + 1, 4)
    # terreno
    lago = {(x, z) for x in range(1, 12) for z in range(12, 15) if abs(x - 6) < 5 - (z == 14)}
    agua(p, lago)
    for x, z, lado in ((3, 13, "north"), (4, 13, "east"), (6, 12, "south"), (8, 13, "west"), (9, 13, "north"), (7, 14, "east")):
        vitoria(p, x, z, lado)
    p.por(5, C + 1, 14, "lily_pad").por(2, C + 1, 13, "lily_pad")
    margem(p, lago, 8, .7)
    frente(p, e, 0, 12, 0, (5, 6, 7, 8, 9))
    p.encher((5, C, 0), (9, C, 0), TABUA)
    canteiro(p, 1, 1, 4, 2, C + 1, ervas, 21, .9), canteiro(p, 10, 1, 11, 2, C + 1, ervas, 22, .9)
    for z in range(3, 12):
        for x in (1, 11):
            if acaso(x, 0, z, 5) < .75:
                p.por(x, C + 1, z, ("fern", "allium", "blue_orchid")[z % 3])
    fundos(p, e, 0, 12, 1, 15)
    # dentro
    cama(p, 4, F + 1, 9, "south", "white")
    bau(p, 3, F + 1, 10, "north")
    p.por(9, F + 1, 10, "smoker[facing=north,lit=true]").por(8, F + 1, 10, "barrel[facing=up]").por(9, F + 1, 9, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]")
    p.por(3, F + 1, 7, "bookshelf").por(3, F + 2, 7, "potted_fern")
    mesa(p, e, 6, F + 1, 8, "potted_lily_of_the_valley")
    viga(p, e, 3, 9, F + 5, 8, 6)
    for x in (4, 5, 8):
        p.por(x, F + 4, 8, "hanging_roots")
    prateleira(p, e, 7, F + 3, 10, "north", "allium", "honey_bottle", "fern")
    prateleira(p, e, 5, F + 3, 10, "north", "glass_bottle", "lily_of_the_valley", "bowl")
    tapete(p, 5, 7, 7, 9, F + 1, "cyan", "white")
    p.marcar("ponto", 7, C + 1, 0)
    return p.fechar()


def barracao(c):
    """O barracão da comunidade: um chapéu enorme de palha em doze esteios, com redes, mesa comprida e os tambores do carimbó. Quem cuida dele mora no fundo."""
    e, C = E, CHAO
    p = Peca(17, 22, 18)
    F, cx, cz = C + 1, 8, 9
    chao = disco(6.6)
    for x, z in chao:
        p.encher((cx + x, 0, cz + z), (cx + x, C, cz + z), e.base).por(cx + x, F, cz + z, e.ladrilho)
    t, topo = chapeu(p, e, cx, cz, C + 5, ((8.5, "b"), (7.7, "t"), (6.8, "e"), (5.9, "e"), (5, "e"), (4.1, "E"), (3.2, "E"), (2.3, "E"), (1.3, "E")))
    esteios = [(a * x, b * z) for x, z in ((6, 2), (4, 4), (2, 6)) for a in (-1, 1) for b in (-1, 1)]
    for x, z in esteios:
        p.encher((cx + x, F + 1, cz + z), (cx + x, t.altura(cx + x, cz + z), cz + z), e.esteio + "[axis=y]")
    beira = aro(6.6)
    for x, z in beira:
        if (x, z) not in esteios and z < 2 and not (abs(x) < 2 and z < 0):
            p.por(cx + x, F + 1, cz + z, grade(c))
    # o quarto do fundo: parede reta para o salão e curva para fora
    for x, z in chao:
        if z < 2 or (x, z) in esteios:
            continue
        parede = z == 2 or (x, z) in beira
        for y in range(F + 1, F + 5):
            if y <= t.altura(cx + x, cz + z):
                p.por(cx + x, y, cz + z, c.faixa if parede else "air")
        if z == 2 or not parede:
            p.por(cx + x, F + 5, cz + z, "jungle_slab[type=bottom]" if z == 2 else "jungle_planks") if F + 5 <= t.altura(cx + x, cz + z) else None
        if not parede:
            p.por(cx + x, F, cz + z, e.piso)
    p.encher((7, F, 2), (9, F, 2), DEGRAU).encher((7, C, 0), (9, C, 1), TABUA)
    porta(p, 8, F + 1, cz + 2, "north", c.porta)
    capacho(p, 8, F + 1, cz + 1, gente=2)
    janela(p, e, c, 8, F + 2, cz + 6, "south", alt=2, folhas=False)
    for x in (4, 12):
        p.por(x, F + 2, cz + 2, e.vidro).por(x, F + 3, cz + 2, e.vidro)
    cama(p, 5, F + 1, 12, "south", c.pano)
    cama(p, 7, F + 1, 12, "south", "white")
    bau(p, 6, F + 1, 13, "north")
    comer(p, e, 10, F + 1, 12, "potted_blue_orchid")
    p.por(9, F + 1, 14, "smoker[facing=north,lit=true]").por(7, F + 1, 14, "barrel[facing=up]").por(3, F + 1, 12, "bookshelf").por(3, F + 2, 12, "potted_fern")
    luz(p, 6, F + 5, 12), luz(p, 10, F + 5, 12)
    # o salão: lustre, mesa comprida, tambores e redes
    p.encher((cx, F + 6, cz), (cx, topo - 2, cz), "iron_chain[axis=y]").por(cx, F + 5, cz, "jungle_fence").por(cx, F + 4, cz, e.luz + "[hanging=true]")
    for a, b in PASSO.values():
        p.por(cx + a, F + 5, cz + b, "jungle_fence").por(cx + a, F + 4, cz + b, e.luz + "[hanging=true]")
    for z in (6, 7, 8):
        mesa(p, e, 11, F + 1, z)
        assento(p, 10, F + 1, z, "east", e.madeira)
        assento(p, 12, F + 1, z, "west", e.madeira)
    p.por(11, F + 2, 6, "cake").por(11, F + 2, 8, "potted_torchflower").por(11, F + 2, 7, "candle[candles=3,lit=true]")
    for z in (6, 8):                                                            # os curimbós: tambor de tronco, tocado montado em cima
        p.encher((4, F + 1, z), (5, F + 1, z), "stripped_jungle_log[axis=x]").por(3, F + 1, z, "white_wool")
    p.por(4, F + 1, 10, "jukebox").por(5, F + 1, 10, "note_block").por(3, F + 1, 9, "decorated_pot").por(12, F + 1, 10, "barrel[facing=up]").por(13, F + 1, 10, "barrel[facing=up]").por(12, F + 2, 10, "potted_fern")
    franja(p, t, {(x, z) for x, z in t.c if z < 4 and abs(x - 8) < 4})
    # em volta
    margem(p, set(), 1)
    for x0, z0, x1, z1 in ((0, 0, 4, 2), (12, 0, 16, 2)):
        canteiro(p, x0, z0, x1, z1, C + 1, e.jardim, x0, .8)
    canteiro(p, 0, 15, 3, 17, C + 1, e.jardim, 5, .7), canteiro(p, 13, 15, 16, 17, C + 1, e.jardim, 6, .7)
    p.marcar("ponto", 8, C + 1, 0).marcar("ponto", 8, F + 1, 6).marcar("ponto", 7, F + 1, 9)
    return p.fechar()


def palafitas_em_fila(c):
    """Três casinhas de cores diferentes, em pé dentro d'água, cada uma com a sua escada para a passarela; a do meio é mais alta."""
    e, C = E, CHAO
    p = Peca(19, 20, 17)
    volta = E.cores.index(c)
    cores = [E.cores[(volta + i) % len(E.cores)] for i in range(3)]
    lago = {(x, z) for x in range(1, 18) for z in range(2, 15)}
    agua(p, lago)
    p.encher((0, C, 0), (18, C, 1), e.pedra)
    for i in (0, 2, 1):
        k, x0, F = cores[i], 1 + 6 * i, C + (4 if i == 1 else 2)
        n = F - C
        estacas(p, e, x0, 2 + n, x0 + 4, 11, F, (x0, x0 + 4), (2 + n, 7, 11))
        p.encher((x0 + 1, F, 6 + n // 2), (x0 + 3, F, 10), e.piso)
        z0 = 4 + n                                                              # a parede da frente
        tabuado(p, k, x0, z0, x0 + 4, 12, F + 1, 4)
        p.encher((x0, F, 12), (x0 + 4, F, 12), e.piso)
        escadinha(p, x0 + 1, x0 + 3, 2, F)
        t = Telhado(e)
        t.duas_aguas(x0 - 1, x0 + 5, 1 + n, 13, F + 4, "tee", "tee", eixo="z")
        if i != 1:                                                              # a beira do lado da casa do meio passa por baixo da dela
            t.c = {q: v for q, v in t.c.items() if not 6 < q[0] < 12}
        t.por(p, [(x, z) for x in (x0, x0 + 4) for z in range(z0, 13)])
        empena(p, k, t, range(x0, x0 + 5), (z0, 12), F + 5)
        for x in (x0, x0 + 4):                                                  # a varandinha
            p.encher((x, F + 1, 2 + n), (x, F + 3, 2 + n), "pale_oak_fence")
            p.por(x, F + 1, 3 + n, grade(k))
        p.encher((x0, F + 4, 2 + n), (x0 + 4, F + 4, 2 + n), e.esteio + "[axis=x]").por(x0 + 2, F + 3, 2 + n, e.luz + "[hanging=true]")
        porta(p, x0 + 2, F + 1, z0, "north", k.porta)
        capacho(p, x0 + 2, F + 1, z0 - 1, gente=1, porta=i)
        for x in (x0 + 1, x0 + 3):
            p.por(x, F + 2, z0, e.vidro).por(x, F + 3, z0, e.vidro)
        p.por(x0 + 2, F + 6, z0, e.vidro)
        janela(p, e, k, x0 + 2, F + 2, 12, "south", alt=2, k=i)
        fora = (("west", x0),) if i == 0 else (("east", x0 + 4),) if i == 2 else (("west", x0), ("east", x0 + 4))
        for lado, x in fora:
            janela(p, e, k, x, F + 2, 9, lado, alt=2, k=i + 1, vaso=i != 1)
        cama(p, x0 + 1, F + 1, 10, "south", k.pano)
        p.por(x0 + 3, F + 1, 11, "smoker[facing=north,lit=true]").por(x0 + 3, F + 1, 10, "barrel[facing=up]").por(x0 + 3, F + 2, 10, k.flores[0])
        bau(p, x0 + 1, F + 1, 9, "east") if i == 0 else p.por(x0 + 1, F + 1, 9, "crafting_table")
        viga(p, e, x0 + 1, x0 + 3, F + 5, 9, x0 + 2)
    # atrás, a canoa, as vitórias-régias e a cerca
    canoa(p, 2, C + 1, 14, 3, 6, tecido(cores[0]))
    canoa(p, 11, C + 1, 14, 3, 6, tecido(cores[2]))
    for x, z, lado in ((1, 2, "north"), (17, 2, "east"), (6, 3, "south"), (12, 3, "west"), (6, 13, "north"), (12, 12, "east"), (1, 13, "south")):
        vitoria(p, x, z, lado)
    p.por(6, C + 1, 8, "lily_pad").por(12, C + 1, 6, "lily_pad").por(9, C + 1, 13, "lily_pad")
    for x in (0, 6, 12, 18):
        p.encher((x, C - 1, 1), (x, C + 1, 1), ESTACA)
        p.por(x, C + 2, 1, "potted_fern" if x in (0, 18) else e.luz)
    fundos(p, e, 0, 18, 2, 16)
    margem(p, lago, 9, .6)
    p.marcar("ponto", 9, C + 1, 0).marcar("ponto", 3, C + 1, 0).marcar("ponto", 15, C + 1, 0)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o porto
PINTURA = "smooth_quartz"                                                        # o branco do casco
MEIA = {14: 2, 15: 2, 16: 1, 17: 1, 18: 0}                                       # meia largura do casco na proa; no resto dele, 3


def roda_de_pas(p, x, y, z, meia):
    """A roda vermelha que empurra o barco: dois aros de cinco blocos com raios, e as pás entre eles. (x, y) é o eixo."""
    aro_ = [(a, b) for a in range(-2, 3) for b in range(-2, 3) if 2 <= math.hypot(a, b) < 2.5]
    molhado = lambda h: ",waterlogged=true" if h <= CHAO else ""
    p.encher((x, y, z - meia - 1), (x, y, z + meia + 1), "stripped_jungle_log[axis=z]")
    for k in (z - meia, z + meia):
        for a, b in aro_:
            p.por(x + a, y + b, k, "mangrove_planks")
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.por(x + a, y + b, k, "mangrove_fence")
    for a, b in aro_:
        for k in range(z - meia + 1, z + meia):
            if abs(a) == 2:
                p.por(x + a, y + b, k, "mangrove_slab[type=%s%s]" % ("bottom" if b >= 0 else "top", molhado(y + b)))
            else:
                p.por(x + a, y + b, k, "mangrove_trapdoor[facing=%s,open=true%s]" % ("east" if a >= 0 else "west", molhado(y + b)))


def vapor(p, c, z):
    """O barco: um vapor de roda, com a proa para x crescente e o meio do casco em z. Carga embaixo, redes em cima e a cabine no teto."""
    e, C = E, CHAO
    faixa, meio = c.faixa, c.faixa.replace("_planks", "")
    A, B, T = C + 2, C + 6, C + 10                                              # o chão do convés, o do andar de cima e o teto
    casco = [(x, z + d) for x in range(6, 19) for d in range(-MEIA.get(x, 3), MEIA.get(x, 3) + 1)]
    borda = [(x, k) for x, k in casco if any((x + a, k + b) not in casco for a, b in PASSO.values())]
    for x, k in casco:
        if x < 18:                                                              # a proa avança por cima da água
            p.por(x, C, k, "mangrove_planks").por(x, C + 1, k, PINTURA if (x, k) in borda else e.piso)
        p.por(x, A, k, faixa if (x, k) in borda else e.piso)
    p.por(18, A, z, "smooth_quartz_stairs[facing=west,half=top]").encher((18, A + 1, z), (18, A + 2, z), PINTURA).por(18, A + 3, z, faixa).por(18, A + 4, z, e.luz)
    for x, k in borda:                                                          # a borda sobe para a proa
        if x in (14, 16):
            p.encher((x, A, k), (x, A + (x == 16), k), PINTURA).por(x, A + 1 + (x == 16), k, meio + "_stairs[facing=east]")
        elif x in (15, 17):
            p.encher((x, A, k), (x, A + (x == 17), k), PINTURA).por(x, A + 1 + (x == 17), k, faixa)
    p.por(16, A + 1, z, "barrel[facing=up]").por(15, A + 1, z - 1, "composter[level=0]")
    # os dois andares: assoalho, colunas finas, guarda-corpo e beira pintada
    cima = [(x, z + d) for x in range(4, 14) for d in range(-3, 4)]
    beira = [(x, k) for x, k in cima if x in (4, 13) or abs(k - z) == 3]
    for x, k in cima:
        p.por(x, B, k, faixa if (x, k) in beira else e.piso)
    for x, k in beira:
        p.por(x, B + 1, k, grade(c))
    for k in (z - 3, z + 3):
        for x in range(6, 14):
            p.por(x, A + 1, k, grade(c))
        for x in (6, 9, 13):
            p.encher((x, A + 1, k), (x, B - 1, k), "pale_oak_fence")
        for x in (5, 9, 13):
            p.encher((x, B + 1, k), (x, T - 1, k), "pale_oak_fence")
    for d in (-2, -1, 1, 2):
        p.por(6, A + 1, z + d, grade(c))
    teto = {(x, z + d) for x in range(3, 16) for d in range(-4, 5) if abs(d) <= {3: 3, 4: 4, 14: 3, 15: 1}.get(x, 4)}
    for x, k in teto:
        fora = any((x + a, k + b) not in teto for a, b in PASSO.values())
        p.por(x, T, k, (meio if fora else PINTURA) + "_slab[type=bottom]")
    # a roda, com os dois braços que a prendem ao casco
    roda_de_pas(p, 3, C + 2, z, 2)
    for k in (z - 3, z + 3):
        p.encher((3, C + 2, k), (5, C + 2, k), CLARA + "[axis=x]")
    # a cabine de comando em cima do teto, com vidro em volta, a chaminé e o galo
    p.encher((9, T, z - 2), (12, T, z + 2), e.piso)
    p.paredes((9, T + 1, z - 2), (12, T + 1, z + 2), faixa).paredes((9, T + 2, z - 2), (12, T + 2, z + 2), e.vidro).encher((10, T + 1, z - 1), (11, T + 2, z + 1), "air")
    for x in (9, 12):
        for k in (z - 2, z + 2):
            p.encher((x, T + 1, k), (x, T + 2, k), CLARA + "[axis=y]")
    for x in range(8, 14):
        for d in range(-3, 4):
            if x not in (8, 13) or abs(d) != 3:
                p.por(x, T + 3, z + d, (PINTURA if 8 < x < 13 and abs(d) < 3 else meio) + "_slab[type=bottom]")
    porta(p, 9, T + 1, z - 1, "west", c.porta)
    p.por(11, T + 1, z, "lectern[facing=west]").por(11, T + 1, z + 1, "cartography_table")
    p.por(10, T + 3, z, PINTURA).por(10, T + 4, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado"))
    p.por(10, T + 5, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")
    p.por(6, T, z, "black_terracotta")
    chamine(p, e, 6, z, T + 1, T + 4, lambda x, y, k: "red_terracotta" if y == T + 3 else "black_terracotta")
    p.por(4, T, z + 2, PINTURA).por(4, T + 1, z + 2, "barrel[facing=up]")
    # dentro, em cima: redes da cor de cada casa da vila, amarradas de coluna em coluna
    cores = [tecido(k) for k in e.cores]
    for i, (x0, x1) in enumerate(((5, 9), (9, 13))):
        for j, k in enumerate((z - 3, z + 3)):
            rede(p, x0, x1, B + 1, k, cores[(1 + i + 2 * j) % 4], False)
    mesa(p, e, 11, B + 1, z - 1, "potted_blue_orchid")
    banco(p, 10, B + 1, z - 1, "east", e.madeira), banco(p, 12, B + 1, z - 1, "west", e.madeira)
    for x in (6, 11):
        p.por(x, T - 1, z, e.luz + "[hanging=true]").por(x, T, z, PINTURA if x == 11 else "black_terracotta")
    # a escada de um andar ao outro, e a de mão até o teto
    p.encher((9, B, z + 2), (11, B, z + 2), "air")
    for i in range(4):
        x = 11 - i
        p.encher((x, A + 1, z + 2), (x, A + 1 + i, z + 2), e.madeira + "_planks").por(x, A + 1 + i, z + 2, e.madeira + "_stairs[facing=west]")
    for x in (9, 10, 11, 12):
        p.por(x, B + 1, z + 1, e.cerca) if x != 11 else None
    p.encher((8, B + 1, z), (8, T - 1, z), CLARA + "[axis=y]").encher((7, B + 1, z), (7, T, z), "ladder[facing=west]").por(8, T, z, PINTURA)
    # embaixo: a caldeira, que gira a roda, e a carga
    p.encher((7, A + 1, z - 1), (7, A + 1, z + 1), "blast_furnace[facing=east,lit=true]").encher((7, A + 2, z - 1), (7, A + 2, z + 1), "waxed_copper_block").por(7, A + 3, z, "waxed_copper_block")
    cestos(p, 11, A + 1, z - 2, 2, 1), cestos(p, 13, A + 1, z - 1, 1)
    p.por(13, A + 1, z, "melon").por(13, A + 1, z + 1, "melon").por(13, A + 2, z, "melon").por(12, A + 1, z, "hay_block[axis=x]")
    for x in (9, 12):
        p.por(x, B - 1, z, e.luz + "[hanging=true]")
    return A, B


def torre_de_luz(p, e, x, z, alto=13):
    """A luz do porto: quatro pernas finas, um mastro com escada de mão e um chapéu de palha no alto. (x, z) é o meio de um três por três."""
    C, P = CHAO, CHAO + alto
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, C, z + b, LAMA)
            if a and b:
                p.encher((x + a, C + 1, z + b), (x + a, P + 3, z + b), "mangrove_fence").por(x + a, C + 1, z + b, ESTACA + "[axis=y]")
    for h in range(C + 5, P, 4):
        for d in (-1, 1):
            p.por(x, h, z + d, "mangrove_fence" if d > 0 else "air").por(x + d, h, z, "mangrove_fence")
    p.encher((x - 1, P, z - 1), (x + 1, P, z + 1), e.ladrilho).encher((x, C + 1, z), (x, P + 1, z), "stripped_jungle_log[axis=y]")
    p.encher((x, C + 1, z - 1), (x, P, z - 1), "ladder[facing=north]")
    for d in (-1, 1):
        p.por(x + d, P + 1, z, e.cerca)
    p.por(x, P + 1, z + 1, e.cerca)
    luz(p, x, P + 2, z), luz(p, x, P + 3, z)
    t = Telhado(e)
    t.quatro_aguas(x - 2, x + 2, z - 2, z + 2, P + 4, "te")
    t.por(p)
    p.encher((x - 1, P + 4, z - 1), (x + 1, P + 4, z + 1), PALHA.cheio())
    franja(p, t)


def porto(c):
    """O marco do rio: um vapor de roda encostado no trapiche, com redes no convés e carga de açaí e melancia, e a torre de luz atrás dele."""
    e, C = E, CHAO
    p = Peca(21, 23, 19)
    lago = {(x, z) for x in range(1, 20) for z in range(5, 18)} - {(1, 5), (19, 5), (1, 17), (2, 17), (1, 16)} - {(x, z) for x in (17, 18, 19) for z in (15, 16, 17)}
    for x, z in lago:
        p.por(x, C - 2, z, "mud").por(x, C - 1, z, "water[level=0]").por(x, C, z, "water[level=0]")
    # o trapiche: tábua comprida, estacas na beira d'água e lampiões
    p.encher((9, C, 0), (11, C, 2), TABUA).encher((2, C, 3), (18, C, 6), e.ladrilho)
    for x in (2, 6, 14, 18):
        p.encher((x, C - 2, 6), (x, C + 1, 6), ESTACA + "[axis=y]").por(x, C + 2, 6, e.luz if x in (6, 14) else "potted_fern")
    for x in (3, 4, 5, 15, 16, 17):
        p.por(x, C + 1, 6, e.cerca)
    A, B = vapor(p, c, 12)
    p.encher((9, C + 1, 7), (10, C + 1, 7), DEGRAU).encher((9, C + 1, 8), (10, C + 1, 8), e.piso).encher((9, C + 2, 8), (10, C + 2, 8), DEGRAU)   # a prancha até o convés
    p.encher((10, A + 1, 9), (10, A + 1, 9), "air")
    # o que vai embarcar
    cestos(p, 2, C + 1, 3, 2, 1, 2)
    p.por(5, C + 1, 3, "barrel[facing=up]").por(2, C + 1, 4, "barrel[facing=up]").por(2, C + 2, 4, "potted_fern").por(3, C + 1, 4, "melon")
    p.por(16, C + 1, 3, "hay_block[axis=x]").por(17, C + 1, 3, "barrel[facing=up]").por(18, C + 1, 3, "barrel[facing=up]").por(18, C + 1, 4, "melon").por(17, C + 2, 3, "potted_fern")
    for x in (7, 8, 12, 13):
        banco(p, x, C + 1, 3, "south", e.madeira)
    torre_de_luz(p, e, 18, 16)
    # beira d'água
    for x, z, lado in ((4, 7, "north"), (5, 8, "east"), (16, 7, "south"), (17, 8, "west"), (3, 16, "south"), (12, 17, "north"), (14, 16, "east"), (7, 17, "west")):
        vitoria(p, x, z, lado)
    for x, z in ((3, 7), (14, 7), (18, 9), (9, 17), (16, 15), (5, 17), (15, 17)):
        p.por(x, C + 1, z, "lily_pad")
    margem(p, lago, 4, .7)
    canteiro(p, 1, 0, 7, 2, C + 1, e.jardim, 1, .75), canteiro(p, 13, 0, 19, 2, C + 1, e.jardim, 2, .75)
    acai(p, 2, C + 1, 1, 9, 2), acai(p, 18, C + 1, 1, 9, 4), acai(p, 1, C + 1, 18, 10, 3)
    for x in range(21):
        if p.ver(x, C + 1, 18) is None:
            p.por(x, C + 1, 18, e.cerca)
    ladrilho(p, 10, C, 1, 1)
    p.marcar("ponto", 10, C + 1, 4).marcar("ponto", 6, C + 1, 5).marcar("ponto", 9, A + 1, 11).marcar("ponto", 9, B + 1, 11)
    return p.fechar()


# ------------------------------------------------------------------ o terreiro dos galetos, as áreas verdes e a pracinha
def terreiro_dos_galetos(c):
    """Um rancho redondo de palha com o poleiro no meio e, do lado, um laguinho para os galetos da água."""
    e, C = E, CHAO
    p = Peca(15, 15, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14), (6, 0), (8, 0)):
        p.encher((x, C + 1, z), (x, C + 2, z), ESTACA + "[axis=y]")
    p.por(6, C + 3, 0, "potted_fern").por(8, C + 3, 0, "potted_fern")
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    p.encher((7, C, 0), (7, C, 5), TABUA)
    cx, cz = 9, 9
    for x, z in disco(3.4):
        p.por(cx + x, C, cz + z, mistura("packed_mud*3|coarse_dirt*2|mud"))
    t, _ = chapeu(p, e, cx, cz, C + 4, ((4.6, "b"), (3.7, "t"), (2.8, "e"), (1.9, "e"), (1, "e")))
    for x in (-2, 2):
        for z in (-2, 2):
            p.encher((cx + x, C + 1, cz + z), (cx + x, t.altura(cx + x, cz + z), cz + z), e.esteio + "[axis=y]")
    for d in (-1, 0, 1):                                                        # meia parede de varas atrás e dos lados
        p.por(cx + d, C + 1, cz + 3, e.cerca).por(cx - 3, C + 1, cz + d, e.cerca) if d != -1 else p.por(cx + d, C + 1, cz + 3, e.cerca)
        p.por(cx + 3, C + 1, cz + d, e.cerca)
    poleiro(p, e, cx, C + 1, cz + 1, "north", 2)
    p.por(cx + 1, C + 1, cz + 2, "hay_block[axis=x]").por(cx - 1, C + 1, cz + 2, "hay_block[axis=z]").por(cx, C + 4, cz, e.luz + "[hanging=true]")
    for x in range(cx - 2, cx + 3):                                             # a vara que segura o lampião, por dentro da palha
        if p.ver(x, C + 5, cz) in (None, "air"):
            p.por(x, C + 5, cz, e.esteio + "[axis=x]")
    franja(p, t, {(x, z) for x, z in t.c if z < cz - 2 and abs(x - cx) < 4})
    lago = {(x, z) for x in range(1, 6) for z in range(7, 13) if math.hypot(x - 3, (z - 9.5) * .8) < 2.4}
    agua(p, lago)
    vitoria(p, 2, 9, "east"), vitoria(p, 3, 11, "north")
    p.por(4, C + 1, 9, "lily_pad")
    margem(p, lago, 12, .6)
    p.encher((12, C + 1, 3), (13, C + 1, 3), "water_cauldron[level=3]")
    cestos(p, 11, C + 1, 1, 1, 2)
    bananeira(p, 3, C + 1, 3, 4, 1), acai(p, 13, C + 1, 6, 8, 2)
    canteiro(p, 1, 1, 5, 2, C + 1, e.jardim, 31, .6), canteiro(p, 9, 1, 10, 2, C + 1, e.jardim, 32, .6)
    banco(p, 4, C + 1, 6, "south", e.madeira)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, C + 1, 6)
    return p.fechar()


def lago_das_vitorias(c):
    """Um lago redondo coberto de vitórias-régias, com um trapiche que vai até o banco do meio."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    lago = {(x + 7, z + 8) for x, z in disco(5.6)}
    for x, z in lago:
        p.por(x, C - 2, z, "mud").por(x, C - 1, z, "water[level=0]").por(x, C, z, "water[level=0]")
    p.encher((7, C, 0), (7, C, 5), TABUA)
    for x, z in disco(2.3):                                                     # a roda de tábua do meio
        p.por(7 + x, C, 8 + z, e.ladrilho)
    for x in (5, 9):
        for z in (6, 10):
            p.encher((x, C - 2, z), (x, C + 1, z), ESTACA + "[axis=y]").por(x, C + 2, z, e.luz if x != z - 1 else "potted_fern")
    for x in (6, 7, 8):
        banco(p, x, C + 1, 9, "north", e.madeira)
    # folhas largas de duas em duas, e uma flor em cima de cada par
    for i, (x, z, lado) in enumerate(((3, 6, "east"), (4, 6, "west"), (3, 9, "south"), (3, 10, "north"), (6, 12, "east"), (7, 12, "west"), (10, 11, "south"), (10, 12, "north"),
                                      (11, 7, "east"), (12, 7, "west"), (10, 4, "north"), (4, 12, "north"), (12, 9, "south"), (5, 4, "east"), (2, 8, "east"))):
        if (x, z) in lago:
            vitoria(p, x, z, lado)
    for x, z in ((4, 5), (4, 8), (5, 12), (8, 13), (11, 9), (11, 5), (9, 12), (2, 7), (12, 10)):
        if (x, z) in lago and p.ver(x, C + 1, z) is None:
            p.por(x, C + 1, z, "lily_pad")
    margem(p, lago, 14, .8)
    acai(p, 2, C + 1, 2, 9, 1), acai(p, 12, C + 1, 13, 9, 4), ingazeiro(p, 12, C + 1, 2, 5, 6, 2.6)
    canteiro(p, 1, 1, 5, 2, C + 1, e.jardim, 41, .7), canteiro(p, 9, 1, 13, 1, C + 1, e.jardim, 42, .7), canteiro(p, 1, 12, 2, 13, C + 1, e.jardim, 43, .7)
    lampiao(p, e, 5, C + 1, 1)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 7).marcar("ponto", 7, C + 1, 3)
    return p.fechar()


def bananal(c):
    """Bananeiras em volta de uma roça de mandioca, com o jirau das mudas e os cestos da colheita."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    p.encher((7, C, 0), (7, C, 9), TABUA).encher((3, C, 10), (11, C, 10), TABUA)
    for i, (x, z) in enumerate(((3, 3), (3, 7), (12, 3), (12, 7), (2, 12), (12, 12))):
        bananeira(p, x, C + 1, z, 3 + i % 3 // 2 + (i == 1), i)
    roca(p, 5, 3, 6, 8, C, ("potatoes[age=7]", "potatoes[age=5]")), roca(p, 8, 3, 9, 8, C, ("potatoes[age=6]", "potatoes[age=7]"))
    for x in (5, 9):
        p.por(x, C, 5, "water").tirar(x, C + 1, 5)
    # o jirau: mesa alta de varas, com mudas e ervas
    for x in (5, 9):
        for z in (12, 13):
            p.por(x, C + 1, z, "jungle_fence")
    for x in range(5, 10):
        for z in (12, 13):
            p.por(x, C + 2, z, "jungle_slab[type=bottom]")
            if p.ver(x, C + 1, z) is None:
                p.por(x, C + 1, z, "air")
    for x, z, b in ((5, 12, "potted_fern"), (6, 13, "potted_jungle_sapling"), (7, 12, "potted_blue_orchid"), (8, 13, "potted_mangrove_propagule"), (9, 12, "potted_torchflower")):
        p.por(x, C + 3, z, b)
    cestos(p, 4, C + 1, 11, 1), cestos(p, 10, C + 1, 11, 2, 1)
    p.por(3, C + 1, 13, "barrel[facing=up]").por(4, C + 1, 13, "composter[level=4]")
    acai(p, 10, C + 1, 1, 8, 1)
    for x in range(1, 14):
        for z in range(1, 14):
            if p.ver(x, C + 1, z) is None and p.ver(x, C, z) is None and acaso(x, 0, z, 51) < .4:
                p.por(x, C, z, "podzol" if acaso(x, 1, z, 51) < .5 else "coarse_dirt")
                if acaso(x, 2, z, 51) < .5:
                    p.por(x, C + 1, z, "fern" if acaso(x, 3, z, 51) < .6 else "short_grass")
    lampiao(p, e, 5, C + 1, 1)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, C + 1, 9)
    return p.fechar()


def samauma(p, e, x, y, z, copa=13):
    """A árvore mais alta da mata: tronco claro de três por três, raízes em parede para todo lado e uma copa larga lá em cima."""
    casca = mistura("mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]*5|stripped_pale_oak_wood*2", 61)
    p.encher((x - 1, y - 1, z - 1), (x + 1, y + copa + 2, z + 1), casca)
    for g in range(16):                                                         # as raízes; a do norte fica aberta, para quem chega
        a = g * math.tau / 16
        if g % 2 and g not in (1, 15) or g in (0, 4, 8, 12):
            sx, sz = math.sin(a), -math.cos(a)
            if g == 0:
                continue
            longe = 5.2 if g in (4, 8, 12) else 4.4
            for k in range(int(longe * 3) + 1):
                d = 1.2 + k / 3
                if d > longe:
                    break
                q = round(x + sx * d), round(z + sz * d)
                alto = int((longe - d) ** 1.35 * 1.25)
                for h in range(alto + 1):
                    if p.dentro(q[0], y + h, q[1]) and (p.ver(q[0], y + h, q[1]) is None):
                        p.por(q[0], y + h, q[1], casca)
    # galhos e copa
    topo = y + copa
    for g in range(8):
        a = g * math.tau / 8 + .2
        for k in range(2, 13):
            d = k / 2
            q = round(x + math.sin(a) * d), topo - 1 + int(d * .55) + g % 2, round(z + math.cos(a) * d)
            if p.dentro(*q):
                p.por(*q, casca)
        ponta = x + math.sin(a) * 5.6, topo + 3 + g % 2, z + math.cos(a) * 5.6
        bola(p, *ponta, 2.9, 1.9, 2.9, "jungle_leaves[persistent=true]", g, .3)
    bola(p, x, topo + 5, z, 5.6, 2.6, 5.6, lambda a, b, c: "jungle_leaves[persistent=true]" if acaso(a, b, c, 3) < .75 else "mangrove_leaves[persistent=true]", 5, .3)
    return topo


def pracinha(c):
    """A praça da samaúma: a árvore gigante no meio, com um mirante no alto do tronco e uma rede embaixo."""
    e, C = E, CHAO
    p = Peca(17, 28, 17)
    cx, cz = 8, 9
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - cx, z - cz)
            if 7 <= x <= 9 and z < 4 or 5.6 < d < 7.6:
                p.por(x, C, z, assoalho(x, 0, z))
            elif d <= 5.6:
                p.por(x, C, z, mistura("moss_block*3|podzol*2|rooted_dirt"))
    topo = samauma(p, e, cx, C + 1, cz)
    # o mirante: um tabuleiro em volta do tronco, com guarda-corpo e escada de mão pela frente
    M = C + 10
    for x, z in disco(3.5):
        if p.ver(cx + x, M, cz + z) is None:
            p.por(cx + x, M, cz + z, e.ladrilho)
    for x, z in aro(3.5):
        p.por(cx + x, M + 1, cz + z, e.cerca)
    for a, b in ((2, 0), (-2, 0), (0, 2)):
        p.por(cx + a, M - 1, cz + b, e.madeira + "_stairs[facing=%s,half=top]" % ("west" if a > 0 else "east" if a else "north"))
    p.encher((cx, C + 1, cz - 2), (cx, M, cz - 2), "ladder[facing=north]").por(cx, M + 1, cz - 2, "jungle_trapdoor[facing=south,half=bottom,open=true]")
    for x, z in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        p.por(cx + x, M + 1, cz + z, e.luz) if p.ver(cx + x, M + 1, cz + z) is None else None
    # bancos na roda, voltados para a árvore, e uma rede entre dois esteios de cada lado
    for x, z, lado in ((3, 3, "south"), (13, 3, "south"), (1, 8, "east"), (1, 9, "east"), (1, 10, "east"), (15, 8, "west"), (15, 9, "west"), (15, 10, "west"), (4, 15, "north"), (12, 15, "north")):
        banco(p, x, C + 1, z, lado, e.madeira)
    for x in (6, 10):
        p.encher((x, C + 1, 16), (x, C + 3, 16), e.esteio + "[axis=y]").por(x, C + 4, 16, PALHA.laje("bottom"))
    rede(p, 6, 10, C + 1, 16, tecido(c))
    for x, z in ((6, 0), (10, 0), (0, 5), (16, 5), (0, 13), (16, 13)):
        lampiao(p, e, x, C + 1, z)
    for x0, z0, x1, z1 in ((0, 0, 4, 1), (12, 0, 16, 1), (0, 15, 2, 16), (14, 15, 16, 16)):
        canteiro(p, x0, z0, x1, z1, C + 1, e.jardim, x0 + z0, .8)
    for x in range(17):                                                         # musgo e folha larga entre as raízes
        for z in range(17):
            if math.hypot(x - cx, z - cz) < 5.4 and p.ver(x, C + 1, z) is None and not (abs(x - cx) < 2 and z < cz) and acaso(x, 0, z, 71) < .4:
                p.por(x, C + 1, z, ("fern", "moss_carpet", "blue_orchid", "moss_carpet", "short_grass")[int(acaso(x, 1, z, 71) * 5)])
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 1).marcar("ponto", 2, C + 1, 7).marcar("ponto", 14, C + 1, 11)
    return p.fechar()


# ------------------------------------------------------------------ a rua e a entrada
_TORAS = "stripped_jungle_log*4|jungle_log*2|stripped_oak_log*2|stripped_mangrove_log|mangrove_log"


def _losango(x, z):
    """O passeio da cidade: tábua com a beira de barro e, a cada sete blocos, um losango branco e vermelho."""
    if x in (2, 6):
        return "brown_terracotta"
    d = abs(x - 4) + abs(z % 7 - 3)
    return "red_terracotta" if d == 0 else "white_terracotta" if d == 1 else assoalho(x, 0, z)


def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A estiva: toras deitadas de um lado ao outro, cada uma de um comprimento. Corrimão onde não há lote; na água ela vira trapiche."""
    meio = comprido // 2
    for z in range(comprido):
        tora = sortear(_TORAS, acaso(0, 0, z, semente)) + "[axis=x]"
        for x in range(2, 7):
            if calcada:
                p.por(x, 0, z, _losango(x, z))
            elif x not in (2, 6) or acaso(x, 0, z, semente + 1) < .7 or x == 2 and oeste or x == 6 and leste:
                p.por(x, 0, z, tora)
    for x, fora, tem in ((2, (1, 0), oeste), (6, (7, 8), leste)):
        if tem:
            for z in range(max(0, meio - 8), min(comprido, meio + 9)):
                for f in fora:
                    p.por(f, 0, z, assoalho)
        borda = fora[0]
        for z in range(1, comprido - 1):
            k = (z + (4 if x == 6 else 0)) % 8
            if tem and meio - 8 <= z <= meio + 8:
                continue
            if k == 2:
                p.por(borda, 0, z, TABUA).por(borda, 1, z, e.pe).encher((borda, 2, z), (borda, 3, z), e.cerca).por(borda, 4, z, e.luz)
            elif k in (1, 3):
                p.por(borda, 0, z, TABUA).por(borda, 1, z, e.cerca)
            elif k in (5, 6, 7) and acaso(x, 1, z, semente) < .6:
                p.por(borda, 0, z, e.canteiro).por(borda, 1, z, sortear(e.beira.replace("large_fern*2|", ""), acaso(x, 2, z, semente)))


def totem(p, x, z, alto):
    """Tora de dois por dois com faixas de barro pintado, um chapéu de palha e um vaso em cima."""
    C = CHAO
    faixas = {2: "white_terracotta", 3: "red_terracotta", 5: "brown_terracotta", 6: "white_terracotta"}
    p.encher((x, C, z), (x + 1, C, z + 1), E.base)
    for h in range(1, alto + 1):
        p.encher((x, C + h, z), (x + 1, C + h, z + 1), faixas.get(h, "stripped_jungle_log[axis=y]"))
    for a in range(x - 1, x + 3):
        for b in range(z - 1, z + 3):
            p.por(a, C + alto + 1, b, PALHA.laje("bottom") if a in (x - 1, x + 2) or b in (z - 1, z + 2) else PALHA.cheio())
    p.encher((x, C + alto + 2, z), (x + 1, C + alto + 2, z + 1), PALHA.laje("bottom"))


def porteira(e, calcada=False):
    """A entrada: dois totens de tora com faixas de barro e, atravessada em cima deles, uma canoa inteira, com a placa pendurada embaixo."""
    C, T = CHAO, 7
    p = Peca(17, 17, 15)
    for z in range(15):
        tora = sortear(_TORAS, acaso(0, 0, z, 81)) + "[axis=x]"
        for x in range(6, 11):
            p.por(x, C, z, _losango(x - 4, z) if calcada else tora)
    alicerce(p, e, 1, T, 15, T + 1, C - 1)
    totem(p, 3, T, 8), totem(p, 12, T, 8)
    p.encher((5, C + 6, T), (11, C + 6, T + 1), "stripped_jungle_log[axis=x]")
    canoa(p, 11, C + 7, T, 1, 7, "warped")
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T + 1, e.luz + "[hanging=true]")
    for x in (2, 14):
        for dz, lado in ((-1, "north"), (2, "south")):
            p.por(3 + (x > 8) * 9 + (x > 8), C + 4, T + dz, "wall_torch[facing=%s]" % lado)
    # varas para os dois lados, vasos de barro e folhas largas
    for x in (0, 1, 2, 14, 15, 16):
        p.por(x, C, T, e.base).por(x, C + 1, T, ESTACA + "[axis=y]" if x in (0, 16) else e.cerca)
    p.por(0, C + 2, T, "potted_fern").por(16, C + 2, T, "potted_fern")
    for x in (4, 12):
        p.por(x, C + 1, T - 2, "decorated_pot")
    for i, x in enumerate((3, 13)):
        for j, z in enumerate((3, 12)):
            e.alta(p, x, C + 1, z, i + 2 * j)
    if not calcada:
        canoa(p, 1, C + 1, 9, 0, 6, "mangrove")
    cestos(p, 13, C + 1, 9, 2, 1)
    for x0, z0, x1, z1 in ((3, 1, 5, 2), (11, 1, 13, 2), (3, 10, 5, 13), (11, 10, 13, 13)):
        plantar(p, e, x0, z0, x1, z1, C + 1, e.jardim, x0 + z0, .7)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


def canoa_no_cavalete(p, e, x, y, z):
    """Uma canoa sendo feita, em cima de dois cavaletes. (x, z) é o meio de uma caixa de cinco por três."""
    for a in (0, 2):
        for b in (-1, 0, 1):
            p.por(x + a, y, z + b, "stripped_jungle_log[axis=z]")
    canoa(p, x + 3, y + 1, z, 1, 5, "oak", "birch")
    p.por(x - 1, y, z + 1, "barrel[facing=up]").por(x + 1, y, z - 1, "air")


def igacaba(p, e, x, y, z):
    """O vaso grande de barro da praça, pintado de vermelho e branco, no meio de um tanque com vitórias-régias."""
    barro = mistura("mud_bricks*3|packed_mud")
    for dx, dz in disco(3.4):
        beira = math.hypot(dx, dz) >= 2.4
        p.por(x + dx, y - 1, z + dz, barro if beira else "mud").por(x + dx, y, z + dz, barro if beira else "water[level=0]")
    for dx, dz, lado in ((2, 1, "north"), (-2, 1, "east"), (1, -2, "south"), (-1, -2, "west"), (-1, 2, "north")):
        p.por(x + dx, y, z + dz, "big_dripleaf[facing=%s,waterlogged=true]" % lado)
    mais = ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))
    for h, larga, liso, canto in ((0, False, "brown_terracotta", None), (1, True, "white_terracotta", "red_terracotta"), (2, True, "red_terracotta", "white_terracotta"),
                                  (3, True, "white_terracotta", "red_terracotta"), (4, False, "brown_terracotta", None)):
        for dx, dz in mais:
            p.por(x + dx, y + h, z + dz, liso)
        if larga:
            for dx in (-1, 1):
                for dz in (-1, 1):
                    p.por(x + dx, y + h, z + dz, canto)
    for dx, dz in mais[1:]:                                                     # a boca do vaso, virada para fora
        lado = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[dx, dz]
        p.por(x + dx, y + 5, z + dz, "mud_brick_stairs[facing=%s,half=top]" % lado)
    p.por(x, y + 5, z, "rooted_dirt").por(x, y + 6, z, "flowering_azalea")


# ------------------------------------------------------------------ o que o traçado usa
E.leito, E.porteira, E.parado, E.fonte = leito, porteira, canoa_no_cavalete, igacaba

BIOMAS = ("minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle", "minecraft:swamp", "minecraft:mangrove_swamp")
CASAS = dict(acai=casa_do_acai, canoeiro=casa_do_canoeiro, estaleiro=casa_do_estaleiro, farinha=casa_da_farinha)
GRANDES = dict(barracao=barracao, palafitas=palafitas_em_fila)
MARCO = porto
TERREIRO = terreiro_dos_galetos
VERDES = dict(lago=lago_das_vitorias, bananal=bananal)
BENZEDEIRA = casa_da_benzedeira
PRACINHA = pracinha
