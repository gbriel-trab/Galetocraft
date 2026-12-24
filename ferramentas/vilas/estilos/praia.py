"""Praia dos pescadores: casa listrada de branco e cor, varanda de palha, rede de dormir, jangada na areia, coqueiro e farol.

As ruas são passarelas de tábua: na areia ficam no chão, e na água viram trapiche.
"""
from ..kit import *
from ..pecas import Peca
from ..tracado import RUA, placa, plantar

BRANCO = "smooth_quartz"
PALHA = Telha("bamboo*3|birch*2|bamboo_mosaic*2")
TABUA = mistura("spruce_planks*3|oak_planks*2")
TRONCO = "stripped_jungle_log"                                                   # esteio de barraca de palha
REDE = "waxed_oxidized_copper_bars"                                              # rede de pesca secando
COVO = "waxed_oxidized_copper_grate"                                             # gaiola de pegar siri


# ------------------------------------------------------------------ as plantas do lugar
def _leque():
    """As folhas do coqueiro, contadas do alto do tronco."""
    folhas = [(0, 0, 0), (0, 1, 0)]
    for i, (a, b) in enumerate(PASSO.values()):
        folhas += [(a, 0, b), (2 * a, 0, 2 * b), (3 * a, -1, 3 * b), (3 * a, -2, 3 * b) if i % 2 else (4 * a, -2, 4 * b)]
    for a in (-1, 1):
        for b in (-1, 1):
            folhas += [(a, 0, b), (2 * a, -1, 2 * b)] + [(3 * a, -2, 2 * b)] * (a == b)
    return folhas


def coqueiro(p, x, y, z, alto=8, semente=1, tomba=None):
    """Coqueiro de tronco torto, com cocos verdes embaixo do leque.

    tomba: para onde o tronco se inclina; sem isso, para onde o leque cabe inteiro na peça e não entra na roda da praça.
    """
    def falta(lado):
        dx, dz = PASSO.get(lado, (0, 0))
        fora = [(x + 2 * dx + a, z + 2 * dz + b) for a, _, b in _leque()]
        return sum(50 if p.na_roda(*q) else not p.dentro(q[0], y, q[1]) for q in fora) + (lado is None) * 2 + acaso(x, y, z, semente + len(lado or ""))
    if not tomba:
        tomba = min((*PASSO, None), key=falta)
    dx, dz = PASSO.get(tomba, (0, 0))
    for h in range(alto):
        if h in (max(3, alto // 2), alto - 1) and tomba:
            p.por(x, y + h, z, "jungle_log[axis=y]")
            x, z = x + dx, z + dz
        p.por(x, y + h, z, "jungle_log[axis=y]")
    t = y + alto
    for a, h, b in _leque():
        if p.dentro(x + a, t + h, z + b) and not p.na_roda(x + a, z + b) and p.ver(x + a, t + h, z + b) is None:
            p.por(x + a, t + h, z + b, "jungle_leaves[persistent=true]")
    for i, (lado, (a, b)) in enumerate(PASSO.items()):
        if p.dentro(x + a, t - 1, z + b) and p.ver(x + a, t - 1, z + b) is None and i != semente % 4:
            p.por(x + a, t - 1, z + b, "cocoa[age=%d,facing=%s]" % (1 + (i + semente) % 2, OPOSTO[lado]))


def amendoeira(p, x, y, z, alto=5, semente=1, copa="oak_leaves[persistent=true]"):
    """Amendoeira-da-praia, o chapéu-de-sol: andares chatos de folha, um em cima do outro."""
    p.encher((x, y, z), (x, y + alto, z), "spruce_log[axis=y]")
    for dx, dz in PASSO.values():
        p.por(x + dx, y + alto - 2, z + dz, "spruce_log[axis=%s]" % ("x" if dx else "z"))
    for h, raio in ((alto - 2, 3.5), (alto - 1, 3), (alto, 2.4), (alto + 1, 1.5)):
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                d = math.hypot(dx, dz)
                if d <= raio and (d < raio - 1 or acaso(x + dx, h, z + dz, semente) < .72) and p.dentro(x + dx, y + h, z + dz) and not p.na_roda(x + dx, z + dz) and p.ver(x + dx, y + h, z + dz) is None:
                    if h != alto - 2 or d > 1.6:
                        p.por(x + dx, y + h, z + dz, copa)


# ------------------------------------------------------------------ coisas de pescador
def jangada(p, e, x, y, z, giro=0, cor="light_blue"):
    """Jangada puxada para a areia, com a vela aberta. Ocupa cinco por três: um bloco para trás do mastro e três para a frente."""
    v = p.em(x, y, z, giro)
    v.encher((-1, 0, 0), (3, 0, 0), "stripped_birch_log[axis=x]")
    for d in (-1, 1):
        v.encher((-1, 0, d), (3, 0, d), "birch_slab[type=bottom]")
    v.encher((0, 1, 0), (0, 6, 0), "birch_fence")
    for i, (a, b) in enumerate(((2, 5), (2, 4), (2, 3))):
        for h in range(a, b + 1):
            v.por(1 + i, h, 0, (cor if h == 3 else "white") + "_wool")
    v.por(3, 1, 0, "barrel[facing=up]")


def canoa_virada(p, x, y, z, giro=0, madeira="warped", quilha="pale_oak"):
    """Canoa de borco, secando na areia. Cinco por três; (x, z) é o meio."""
    v = p.em(x, y, z, giro)
    for d in (-1, 0, 1):
        v.por(d, 0, -1, madeira + "_stairs[facing=south]").por(d, 0, 1, madeira + "_stairs[facing=north]")
        v.por(d, 0, 0, madeira + "_planks").por(d, 1, 0, quilha + "_slab[type=bottom]")
    v.por(-2, 0, 0, madeira + "_stairs[facing=east]").por(2, 0, 0, madeira + "_stairs[facing=west]")


def casco(p, x0, x1, z, y, madeira, quilha="pale_oak"):
    """Um barco grande virado, que serve de telhado: cinco de largura no meio e afinado nas duas pontas. y: a altura da borda."""
    for x in range(x0, x1 + 1):
        ponta = min(x - x0, x1 - x)
        if ponta == 0:
            p.por(x, y, z, "%s_stairs[facing=%s]" % (madeira, "east" if x == x0 else "west"))
            continue
        n = 1 if ponta == 1 else 2
        for i in range(n):
            p.por(x, y + i, z - n + i, madeira + "_stairs[facing=south]").por(x, y + i, z + n - i, madeira + "_stairs[facing=north]")
        p.por(x, y + n - 1, z, madeira + "_planks").por(x, y + n, z, quilha + "_slab[type=bottom]")


def canoa(p, x, y, z, comprido=7, madeira="warped", friso="pale_oak"):
    """Canoa de pé, com a proa para o norte. Três de largura; (x, z) é a proa."""
    n = comprido - 1
    for i in range(1, n):
        p.por(x - 1, y, z + i, madeira + "_stairs[facing=east,half=top]").por(x + 1, y, z + i, madeira + "_stairs[facing=west,half=top]").por(x, y, z + i, friso + "_slab[type=bottom]")
    p.por(x, y, z, madeira + "_stairs[facing=south,half=top]").por(x, y, z + n, madeira + "_stairs[facing=north,half=top]")
    p.por(x, y + 1, z, madeira + "_slab[type=bottom]").por(x, y + 1, z + n, madeira + "_slab[type=bottom]")
    for i in (n // 2,):
        p.por(x, y, z + i, friso + "_planks")


def rede_de_pesca(p, x, y, z, larg, alto=2, eixo="x"):
    """Rede esticada entre dois paus para secar e remendar."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    for i in range(larg):
        a, b = x + dx * i, z + dz * i
        if i in (0, larg - 1):
            p.encher((a, y, b), (a, y + alto, b), "stripped_spruce_log")
        else:
            p.encher((a, y + 1, b), (a, y + alto - 1, b), REDE).por(a, y + alto, b, "spruce_slab[type=bottom]")


def varal_de_peixe(p, e, x, y, z, larg, lado="north"):
    """Tábua alta com peixe secando dos dois lados."""
    for i in range(larg):
        if i in (0, larg - 1):
            p.encher((x + i, y, z), (x + i, y + 2, z), "stripped_spruce_log")
        else:
            prateleira(p, e, x + i, y + 1, z, lado, *(("cod", "cod", "salmon"), ("salmon", "tropical_fish", "cod"))[i % 2])
            p.por(x + i, y + 2, z, PALHA.laje("bottom"))


def rede(p, x0, x1, y, z, cor):
    """Rede de dormir entre dois esteios que já estão lá. Quem mora ali senta nela."""
    meio = (x0 + x1) // 2
    for x in range(x0 + 1, x1):
        p.por(x, y, z, "%s_slab[type=%s]" % (cor, "bottom" if x == meio else "top"))
    p.marcar("banco", meio, y, z, "north")


def guarda_sol(p, x, y, z, alto=3):
    """Guarda-sol de palha."""
    p.encher((x, y, z), (x, y + alto - 1, z), "jungle_fence")
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            p.por(x + dx, y + alto, z + dz, PALHA.laje("bottom" if dx or dz else "double"))
    p.por(x, y + alto + 1, z, PALHA.laje("bottom"))


def covos(p, x, y, z, *pilhas):
    """Gaiolas de pegar siri empilhadas; cada número é a altura de uma pilha."""
    for i, n in enumerate(pilhas):
        if n:
            p.encher((x + i, y, z), (x + i, y + n - 1, z), COVO)


_PRETO = mistura("polished_blackstone*4|polished_blackstone_bricks")


def _calcadao(x, z, d):
    """Praça da cidade: o calçadão, de ondas brancas e pretas de ponta a ponta."""
    return _PRETO(x, 0, z) if (z + 1.7 * math.sin(x * math.pi / 5.5)) % 6 < 3 else BRANCO


E = Estilo(
    id="praia",
    cores=[Cor("light_blue_concrete", "bamboo_door", "pale_oak_trapdoor", ("potted_red_tulip", "potted_dandelion", "potted_poppy"), "light_blue"),
           Cor("yellow_concrete", "warped_door", "warped_trapdoor", ("potted_cornflower", "potted_oxeye_daisy", "potted_blue_orchid"), "yellow"),
           Cor("pink_concrete", "cherry_door", "cherry_trapdoor", ("potted_dandelion", "potted_allium", "potted_oxeye_daisy"), "pink"),
           Cor("stripped_warped_stem", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_orange_tulip", "potted_dandelion"), "cyan")],
    parede=BRANCO,
    telha=Telha("acacia*4|smooth_red_sandstone*2"),
    cumeeira=Telha("acacia"),
    madeira="pale_oak", esteio="stripped_pale_oak_log",
    base=mistura("sandstone*3|cut_sandstone|smooth_sandstone"),
    piso=mistura("birch_planks*3|oak_planks"),
    ladrilho=lambda x, y, z: "spruce_planks" if z % 2 else "oak_planks",
    capa="birch", luz="lantern", movel="oak",
    rua=TABUA,
    pedra=mistura("smooth_sandstone*4|cut_sandstone*2|sandstone"),
    roda=mistura("smooth_sandstone"), risco=mistura("birch_planks"),
    aro=mistura("spruce_planks*2|oak_planks"),
    praca=_calcadao,
    chao="sand", terra="sandstone",
    jardim="pink_petals*4|short_grass*3|fern|azure_bluet|allium",
    arbusto="azalea|flowering_azalea*2",
    mato="short_dry_grass*6|tall_dry_grass*2|dead_bush",
    beira="short_grass*4|pink_petals*3|azalea",
    pe="stripped_spruce_log", guia="birch",
    arvore=lambda p, x, y, z, s: coqueiro(p, x, y, z, 8, s),
    sombra=lambda p, x, y, z, s: amendoeira(p, x, y, z, 5, s),
    alta=lambda p, x, y, z, s: coqueiro(p, x, y, z, 8 + s % 2, s),
)
DEGRAU = "birch_stairs[facing=south]"
FUNDO = "birch_stairs[facing=north]"                                             # degrau da porta de trás


# ------------------------------------------------------------------ partes das casas
def listras(p, c, x0, z0, x1, z1, y, alto):
    """As quatro paredes em listras de cima a baixo, uma da cor da casa e uma branca; por dentro fica ar. Na fachada, a do meio é da cor."""
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                quina = x in (x0, x1) and z in (z0, z1)
                k = x - mx if z in (z0, z1) else z - mz
                p.encher((x, y, z), (x, y + alto - 1, z), BRANCO if quina or k % 2 else c.faixa)


def empena(p, c, t, xs, z, y):
    """O triângulo da frente ou do fundo, nas mesmas listras."""
    m = (xs[0] + xs[-1]) // 2
    for x in xs:
        for yy in range(y, t.altura(x, z) + 1):
            p.por(x, yy, z, BRANCO if (x - m) % 2 or x in (xs[0], xs[-1]) else c.faixa)


def passeio(p, x, z0, z1, larg=1, y=CHAO):
    p.encher((x, y, z0), (x + larg - 1, y, z1), TABUA)


def alpendre(p, e, x0, x1, z0, z1, F, postes, vaos=(), luzes=(), alto=2, poste=TRONCO):
    """Piso de tábua, esteios e viga na beira da frente. vaos: os x sem guarda-corpo (a rede também tapa o vão)."""
    alicerce(p, e, x0, z0, x1, z1)
    p.encher((x0, F, z0), (x1, F, z1), e.ladrilho)
    for x in range(x0, x1 + 1):
        if x in postes:
            p.encher((x, F + 1, z0), (x, F + alto, z0), poste + "[axis=y]")
        elif x not in vaos:
            p.por(x, F + 1, z0, e.cerca)
        p.por(x, F + alto + 1, z0, poste + "[axis=x]")
    for x in luzes:
        p.por(x, F + alto, z0, e.luz + "[hanging=true]")


def almoco(p, e, x, y, z, flor):
    mesa(p, e, x, y, z, flor)
    assento(p, x - 1, y, z, "east", e.madeira)
    assento(p, x + 1, y, z, "west", e.madeira)


def tecido(c):
    """A madeira que mais lembra a cor da casa: serve de rede e de canoa."""
    return {"light_blue": "warped", "yellow": "bamboo", "pink": "cherry", "cyan": "mangrove"}[c.pano]


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_da_rede(c):
    """Onze de frente, telhado de quatro águas e varanda de palha, com a rede armada de um lado."""
    e, C = E, CHAO
    p = Peca(13, 18, 19)
    F = C + 1
    alicerce(p, e, 1, 6, 11, 13)
    alpendre(p, e, 1, 11, 3, 5, F, (1, 5, 7, 11), (2, 3, 4, 6), luzes=(6,), alto=3)
    p.encher((1, F, 6), (11, F, 13), e.base).encher((2, F, 7), (10, F, 12), e.piso)
    listras(p, c, 1, 6, 11, 13, F + 1, 5)
    t = Telhado(e)
    topo = t.quatro_aguas(0, 12, 5, 14, F + 5, "teeee")
    t.por(p)
    s = Telhado(e, PALHA, PALHA)
    s.agua(range(0, 13), range(2, 5), F + 4, "tbt", "south")
    s.por(p)
    rede(p, 1, 5, F + 1, 3, tecido(c))
    p.por(6, F, 2, DEGRAU)
    porta(p, 6, F + 1, 6, "north", c.porta)
    capacho(p, 6, F + 1, 5, gente=2)
    janela(p, e, c, 3, F + 2, 6, "north", alt=2)
    janela(p, e, c, 9, F + 2, 6, "north", alt=2, k=1)
    janela(p, e, c, 1, F + 2, 9, "west", larg=2, alt=1)
    janela(p, e, c, 11, F + 2, 9, "east", larg=2, alt=1, k=1)
    porta(p, 4, F + 1, 13, "south", c.porta)
    p.por(4, F, 14, FUNDO)
    janela(p, e, c, 8, F + 2, 13, "south", alt=2, k=2)
    chamine(p, e, 10, 12, F + 1, F + 8, corpo=BRANCO, boca="spruce_trapdoor")
    banco(p, 9, F + 1, 5, "north", e.madeira)
    banco(p, 10, F + 1, 5, "north", e.madeira)
    p.por(2, F + 1, 5, "barrel[facing=up]").por(2, F + 2, 5, "potted_fern")
    # frente
    mureta(p, e, 0, 12, 0, (6,))
    passeio(p, 6, 0, 1)
    canteiro(p, 1, 1, 4, 2, C + 1, "short_grass*2|pink_petals*4|fern", 1, .9)
    canteiro(p, 8, 1, 11, 2, C + 1, "short_grass*2|pink_petals*4|allium", 2, .9)
    # quintal
    fundos(p, e, 0, 12, 1, 18)
    coqueiro(p, 10, C + 1, 16, 8, 2, "west")
    rede_de_pesca(p, 1, C + 1, 17, 6, 3)
    covos(p, 7, C + 1, 17, 1, 2)
    p.por(1, C + 1, 14, "water_cauldron[level=3]").por(2, C + 1, 14, "barrel[facing=up]")
    # dentro
    cama(p, 3, F + 1, 11, "south", c.pano)
    bau(p, 2, F + 1, 12, "north")
    almoco(p, e, 6, F + 1, 9, "potted_red_tulip")
    p.por(9, F + 1, 12, "smoker[facing=north,lit=true]").por(8, F + 1, 12, "barrel[facing=up]").por(10, F + 1, 11, "crafting_table").por(10, F + 1, 10, "water_cauldron[level=3]")
    p.por(2, F + 1, 7, "bookshelf").por(2, F + 2, 7, "potted_fern").por(6, F + 1, 12, "decorated_pot")
    prateleira(p, e, 6, F + 3, 12, "north", "cod", "bowl", "honey_bottle")
    prateleira(p, e, 10, F + 3, 8, "west", "nautilus_shell", "spyglass", "nautilus_shell")
    pano_de_parede(p, 3, F + 3, 12, "north", c.pano)
    tapete(p, 4, 8, 8, 10, F + 1, c.pano, "white")
    viga(p, e, 2, 10, F + 5, 9, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 3, C + 1, 15).marcar("porta", 4, F + 1, 14, "south")
    return p.fechar()


def casa_do_defumador(c):
    """Estreita, de empena alta para a rua, com o puxado de palha onde o peixe seca e defuma."""
    e, C = E, CHAO
    p = Peca(13, 17, 17)
    F = C + 1
    alicerce(p, e, 1, 4, 7, 13)
    p.encher((1, F, 4), (7, F, 13), e.base).encher((2, F, 5), (6, F, 12), e.piso)
    listras(p, c, 1, 4, 7, 13, F + 1, 4)
    p.encher((3, F, 3), (5, F, 3), DEGRAU)
    t = Telhado(e)
    topo = t.duas_aguas(0, 8, 3, 14, F + 4, "eeee", "eeee", eixo="z")
    t.por(p)
    empena(p, c, t, range(1, 8), 4, F + 5)
    empena(p, c, t, range(1, 8), 13, F + 5)
    # janelinha redonda da empena e a tábua clara na beira do telhado
    p.por(4, F + 6, 4, e.vidro)
    # puxado: palha, fogo baixo e peixe
    s = Telhado(e, PALHA, PALHA)
    s.agua(range(9, 13), range(5, 14), C + 4, "btbt", "west")
    s.por(p)
    p.encher((8, C, 5), (12, C, 13), TABUA)
    for z in (5, 9, 13):
        p.encher((12, C + 1, z), (12, C + 3, z), TRONCO)
    p.por(9, C + 1, 12, "smoker[facing=north,lit=true]").por(10, C + 1, 12, "smoker[facing=north,lit=true]").por(8, C + 1, 12, "barrel[facing=up]").por(11, C + 1, 12, "barrel[facing=up]")
    for x, k in ((9, ("cod", "salmon", "cod")), (10, ("salmon", "cod", "salmon")), (11, ("cod", "tropical_fish", "cod"))):
        p.por(x, C + 1, 13, "spruce_planks").por(x, C + 2, 13, "spruce_planks")
        prateleira(p, e, x, C + 2, 12, "north", *k)
    p.por(8, C + 1, 6, "barrel[facing=up]").por(8, C + 2, 6, "candle[candles=2,lit=false]").por(8, C + 1, 7, "white_concrete").por(8, C + 2, 7, "white_carpet")
    covos(p, 11, C + 1, 5, 1)
    # portas e janelas
    porta(p, 4, F + 1, 4, "north", c.porta)
    capacho(p, 4, F, 2, gente=1)
    for x in (2, 6):
        p.por(x, F + 2, 4, e.vidro).por(x, F + 3, 4, e.vidro)
    janela(p, e, c, 1, F + 2, 7, "west", alt=2)
    janela(p, e, c, 1, F + 2, 10, "west", alt=2, k=1)
    janela(p, e, c, 4, F + 2, 13, "south", alt=2)
    porta(p, 7, F + 1, 9, "east", c.porta)
    p.por(8, F, 9, "birch_stairs[facing=west]")
    # terreno
    mureta(p, e, 0, 12, 0, (4,))
    passeio(p, 4, 0, 2)
    canteiro(p, 1, 1, 3, 2, C + 1, "short_grass*2|pink_petals*4|fern", 6, .9)
    canteiro(p, 5, 1, 7, 2, C + 1, "short_grass*2|pink_petals*4|allium", 7, .9)
    fundos(p, e, 0, 12, 1, 16)
    canoa_virada(p, 10, C + 1, 2, 0, tecido(c))
    rede_de_pesca(p, 2, C + 1, 15, 6, 2)
    # dentro
    cama(p, 3, F + 1, 11, "south", c.pano)
    bau(p, 2, F + 1, 12, "north")
    almoco(p, e, 4, F + 1, 7, "potted_dandelion")
    p.por(5, F + 1, 12, "smoker[facing=north,lit=true]").por(6, F + 1, 12, "barrel[facing=up]").por(6, F + 1, 11, "crafting_table")
    p.por(6, F + 1, 5, "bookshelf").por(6, F + 2, 5, "potted_cornflower")
    prateleira(p, e, 6, F + 3, 7, "west", "cod", "bread", "salmon")
    prateleira(p, e, 5, F + 3, 12, "north", "bowl", "honey_bottle", "cod")
    pano_de_parede(p, 2, F + 3, 12, "north", c.pano)
    tapete(p, 3, 9, 5, 10, F + 1, c.pano, "white")
    viga(p, e, 2, 6, F + 4, 8, 4)
    p.marcar("ponto", 4, C + 1, 1).marcar("quintal", 10, C + 1, 10).marcar("porta", 8, F + 1, 9, "east")
    return p.fechar()


def casa_do_jangadeiro(c):
    """A maior: empena listrada de um lado e, do outro, o rancho de palha com a canoa guardada."""
    e, C = E, CHAO
    p = Peca(17, 17, 20)
    F = C + 1
    alicerce(p, e, 1, 5, 9, 14)
    alpendre(p, e, 1, 9, 3, 4, F, (1, 3, 7, 9), (4, 5, 6), luzes=(4, 6))
    p.encher((1, F, 5), (9, F, 14), e.base).encher((2, F, 6), (8, F, 13), e.piso)
    listras(p, c, 1, 5, 9, 14, F + 1, 4)
    t = Telhado(e)
    topo = t.duas_aguas(0, 10, 4, 15, F + 4, "eeeee", "eeeee", eixo="z")
    t.por(p)
    empena(p, c, t, range(1, 10), 5, F + 5)
    empena(p, c, t, range(1, 10), 14, F + 5)
    s = Telhado(e, PALHA, PALHA)
    s.agua(range(0, 11), range(2, 5), F + 3, "tbt", "south")
    s.por(p)
    p.encher((4, F, 2), (6, F, 2), DEGRAU)
    for x in (4, 6):
        p.por(x, F + 6, 5, e.vidro)
    porta(p, 5, F + 1, 5, "north", c.porta)
    capacho(p, 5, F + 1, 4, gente=2)
    for x in (3, 7):
        janela(p, e, c, x, F + 2, 5, "north", alt=2, vaso=False, folhas=False)  # o vaso taparia o caminho até o banco
    for z in (7, 11):
        janela(p, e, c, 1, F + 2, z, "west", alt=2, k=z)
    janela(p, e, c, 7, F + 2, 14, "south", alt=2, k=2)
    porta(p, 3, F + 1, 14, "south", c.porta)
    p.por(3, F, 15, FUNDO)
    porta(p, 9, F + 1, 10, "east", c.porta)
    p.por(10, F, 10, "birch_stairs[facing=west]")
    banco(p, 2, F + 1, 4, "north", e.madeira)
    banco(p, 8, F + 1, 4, "north", e.madeira)
    # rancho da canoa
    r = Telhado(e, PALHA, PALHA)
    r.duas_aguas(10, 16, 4, 16, C + 4, "btb", "btb", eixo="z")
    esteios = [(x, z) for x in (11, 15) for z in (5, 10, 15)]
    r.por(p, esteios)
    p.encher((11, C, 4), (15, C, 15), TABUA)
    for x, z in esteios:
        p.encher((x, C + 1, z), (x, C + 3, z), TRONCO)
    for z in (5, 15):
        p.encher((12, C + 4, z), (14, C + 4, z), TRONCO + "[axis=x]")
    for z in (6, 9, 12):
        p.encher((12, C, z), (14, C, z), "stripped_oak_log[axis=x]")
    canoa(p, 13, C + 1, 6, 8, tecido(c))
    p.encher((12, C + 1, 15), (14, C + 2, 15), REDE)
    p.por(13, C + 3, 10, e.luz + "[hanging=true]").por(13, C + 4, 10, TRONCO + "[axis=x]")
    p.por(15, C + 1, 7, "barrel[facing=up]").por(15, C + 1, 8, "barrel[facing=west]").por(15, C + 2, 7, COVO).por(15, C + 1, 12, COVO).por(15, C + 1, 13, COVO).por(15, C + 2, 13, COVO)
    # terreno
    mureta(p, e, 0, 10, 0, (5,))
    passeio(p, 5, 0, 1)
    p.encher((12, C, 0), (14, C, 3), "sand")
    canteiro(p, 1, 1, 3, 2, C + 1, "short_grass*2|pink_petals*4|fern", 4, .9)
    canteiro(p, 7, 1, 9, 2, C + 1, "short_grass*2|pink_petals*4|allium", 5, .9)
    p.por(16, C + 1, 0, e.parede).por(16, C + 2, 0, e.capa + "_slab[type=bottom]")
    fundos(p, e, 0, 16, 1, 19)
    coqueiro(p, 13, C + 1, 17, 8, 3, "west")
    varal_de_peixe(p, e, 4, C + 1, 18, 6, "north")
    p.por(1, C + 1, 16, "barrel[facing=up]").por(1, C + 1, 17, "water_cauldron[level=3]")
    # dentro
    cama(p, 3, F + 1, 12, "south", c.pano)
    cama(p, 5, F + 1, 12, "south", "white")
    bau(p, 4, F + 1, 13, "north")
    almoco(p, e, 5, F + 1, 8, "potted_orange_tulip")
    p.por(8, F + 1, 13, "smoker[facing=west,lit=true]").por(8, F + 1, 12, "barrel[facing=up]").por(8, F + 1, 6, "crafting_table").por(8, F + 1, 7, "water_cauldron[level=3]")
    p.por(2, F + 1, 6, "bookshelf").por(2, F + 2, 6, "potted_fern").por(2, F + 1, 9, "loom[facing=east]").por(2, F + 1, 10, "white_wool")
    prateleira(p, e, 8, F + 3, 12, "west", "cod", "bowl", "salmon")
    prateleira(p, e, 8, F + 3, 8, "west", "nautilus_shell", "spyglass", "nautilus_shell")
    pano_de_parede(p, 5, F + 3, 13, "north", c.pano)
    tapete(p, 3, 7, 7, 10, F + 1, c.pano, "white")
    viga(p, e, 2, 8, F + 5, 9, 5)
    p.marcar("ponto", 5, C + 1, 1).marcar("ponto", 13, C + 1, 2).marcar("quintal", 6, C + 1, 16).marcar("porta", 3, F + 1, 15, "south")
    return p.fechar()


def sobrado_do_mirante(c):
    """Dois andares: em cima um quarto recuado e o terraço de onde se vê o mar, com guarda-sol de palha."""
    e, C = E, CHAO
    p = Peca(13, 21, 19)
    F, S = C + 1, C + 6
    alicerce(p, e, 1, 4, 11, 13)
    p.encher((1, F, 4), (11, F, 13), e.base).encher((2, F, 5), (10, F, 12), e.piso)
    listras(p, c, 1, 4, 11, 13, F + 1, 4)
    p.encher((1, S, 4), (11, S, 13), e.piso).paredes((1, S, 4), (11, S, 13), "birch_planks")
    listras(p, c, 1, 8, 11, 13, S + 1, 4)
    t = Telhado(e)
    t.quatro_aguas(0, 12, 7, 14, S + 4, "teee")
    t.por(p)
    # terraço
    for x in range(1, 12):
        p.por(x, S + 1, 4, e.cerca)
    for z in range(5, 8):
        p.por(1, S + 1, z, e.cerca).por(11, S + 1, z, e.cerca)
    for x in (1, 11):
        p.por(x, S + 1, 4, e.parede).por(x, S + 2, 4, "potted_fern")
    guarda_sol(p, 3, S + 1, 5, 2)
    assento(p, 2, S + 1, 6, "north", e.madeira), assento(p, 4, S + 1, 6, "north", e.madeira)
    p.por(9, S + 1, 6, "barrel[facing=up]").por(9, S + 2, 6, "potted_dandelion").por(8, S + 1, 6, e.madeira + "_stairs[facing=west]")
    # portas e janelas
    p.encher((5, F, 3), (7, F, 3), DEGRAU)
    porta(p, 6, F + 1, 4, "north", c.porta)
    capacho(p, 6, F, 2, gente=2)
    porta(p, 6, S + 1, 8, "north", c.porta)
    for x in (3, 9):
        janela(p, e, c, x, F + 2, 4, "north", alt=2, k=x)
        janela(p, e, c, x, S + 2, 8, "north", alt=2, k=x + 1)
        janela(p, e, c, x, S + 2, 13, "south", alt=2, k=x)
    for z in (6, 10):
        janela(p, e, c, 1, F + 2, z, "west", alt=2, k=z)
        janela(p, e, c, 11, F + 2, z, "east", alt=2, k=z + 1)
    janela(p, e, c, 1, S + 2, 10, "west", larg=2, alt=1)
    janela(p, e, c, 11, S + 2, 10, "east", larg=2, alt=1)
    porta(p, 9, F + 1, 13, "south", c.porta)
    p.por(9, F, 14, FUNDO)
    # escada de dentro
    for i in range(5):
        p.por(3 + i, F + 1 + i, 12, e.madeira + "_stairs[facing=east]")
        if i:
            p.encher((3 + i, F + 1, 12), (3 + i, F + i, 12), e.madeira + "_planks")
    p.encher((3, S, 12), (6, S, 12), "air").encher((3, S + 1, 11), (6, S + 1, 11), e.cerca)
    # frente e fundos
    mureta(p, e, 0, 12, 0, (6,))
    passeio(p, 6, 0, 2)
    canteiro(p, 1, 1, 5, 2, C + 1, "short_grass*2|pink_petals*4|fern|azalea", 3, .9)
    canteiro(p, 7, 1, 11, 2, C + 1, "short_grass*2|pink_petals*4|flowering_azalea|allium", 8, .9)
    fundos(p, e, 0, 12, 1, 18)
    varal(p, e, 1, C + 1, 17, 6, (c.pano, "white", "white", c.pano))
    coqueiro(p, 10, C + 1, 16, 9, 4, "west")
    p.por(1, C + 1, 14, "barrel[facing=up]").por(2, C + 1, 14, "water_cauldron[level=3]")
    # dentro
    almoco(p, e, 5, F + 1, 8, "potted_poppy")
    tapete(p, 3, 7, 7, 9, F + 1, c.pano, "white")
    for x in (2, 3):
        assento(p, x, F + 1, 5, "south", e.madeira)
    p.por(10, F + 1, 12, "smoker[facing=north,lit=true]").por(10, F + 1, 11, "barrel[facing=up]").por(10, F + 1, 9, "crafting_table").por(10, F + 1, 8, "water_cauldron[level=3]").por(10, F + 1, 5, "bookshelf").por(10, F + 2, 5, "potted_fern")
    prateleira(p, e, 10, F + 3, 9, "west", "cod", "bowl", "salmon")
    prateleira(p, e, 2, F + 3, 8, "east", "nautilus_shell", "clock", "nautilus_shell")
    pano_de_parede(p, 8, F + 3, 5, "south", c.pano)
    cama(p, 9, S + 1, 11, "south", c.pano)
    bau(p, 10, S + 1, 12, "north")
    p.por(8, S + 1, 12, "bookshelf").por(8, S + 2, 12, "potted_fern")
    tapete(p, 7, 9, 9, 10, S + 1, "white", "white")
    prateleira(p, e, 10, S + 3, 9, "west", "book", "spyglass", "book")
    pano_de_parede(p, 5, S + 3, 12, "north", c.pano)
    luz(p, 6, S, 9)
    viga(p, e, 2, 10, S + 4, 10, 6)
    p.marcar("ponto", 6, C + 1, 1).marcar("quintal", 6, C + 1, 16).marcar("porta", 9, F + 1, 14, "south")
    return p.fechar()


def casa_da_benzedeira(c):
    """Cabana baixa toda de palha, com ervas e conchas penduradas; ela atende na varanda."""
    e, C = E, CHAO
    p = Peca(13, 14, 16)
    F = C + 1
    ervas = "fern*3|allium*2|azure_bluet|lily_of_the_valley|cornflower"
    alicerce(p, e, 2, 6, 10, 11)
    alpendre(p, e, 2, 10, 3, 5, F, (2, 10), (3, 4, 5, 6, 7, 8, 9), luzes=(3, 9))
    p.encher((2, F, 6), (10, F, 11), e.base).encher((3, F, 7), (9, F, 10), e.piso)
    listras(p, c, 2, 6, 10, 11, F + 1, 4)
    t = Telhado(e, PALHA, PALHA)
    topo = t.quatro_aguas(1, 11, 2, 12, F + 3, "tbteee")
    t.por(p, [(x, z) for x in range(2, 11) for z in range(6, 12)])
    p.encher((5, F, 2), (9, F, 2), DEGRAU)
    porta(p, 8, F + 1, 6, "north", c.porta)
    capacho(p, 8, F + 1, 5, gente=0)                                            # quem mora aqui é ela, e a banca já a chama
    janela(p, e, c, 4, F + 2, 6, "north", alt=2)
    janela(p, e, c, 2, F + 2, 8, "west", alt=2)
    janela(p, e, c, 10, F + 2, 8, "east", alt=2, k=1)
    banca(p, "benzedeira", 5, F + 1, 4)
    for x in (2, 10):
        p.por(x, F + 1, 4, "barrel[facing=up]").por(x, F + 2, 4, "potted_fern")
    # jardim de ervas
    mureta(p, e, 0, 12, 0, (7,))
    passeio(p, 7, 0, 1)
    canteiro(p, 1, 1, 6, 2, C + 1, ervas, 21, .9)
    canteiro(p, 8, 1, 11, 2, C + 1, ervas, 22, .9)
    canteiro(p, 1, 3, 1, 11, C + 1, ervas, 23, .9)
    canteiro(p, 11, 3, 11, 11, C + 1, ervas, 24, .9)
    fundos(p, e, 0, 12, 1, 15)
    canteiro(p, 1, 13, 11, 14, C + 1, "fern*2|allium|azalea|flowering_azalea|lily_of_the_valley", 25, .8)
    # dentro
    cama(p, 4, F + 1, 9, "south", "white")
    bau(p, 3, F + 1, 10, "north")
    p.por(8, F + 1, 10, "smoker[facing=north,lit=true]").por(7, F + 1, 10, "barrel[facing=up]").por(9, F + 1, 10, "water_cauldron[level=2]")
    p.por(3, F + 1, 7, "bookshelf").por(3, F + 2, 7, "potted_fern")
    mesa(p, e, 6, F + 1, 8, "potted_lily_of_the_valley")
    viga(p, e, 4, 8, F + 4, 8, 6)
    for x in (4, 5, 8):
        p.por(x, F + 3, 8, "hanging_roots")
    prateleira(p, e, 6, F + 3, 10, "north", "allium", "nautilus_shell", "fern")
    prateleira(p, e, 7, F + 3, 10, "north", "glass_bottle", "lily_of_the_valley", "bowl")
    pano_de_parede(p, 6, F + 3, 7, "south", "white", "light_blue")
    tapete(p, 5, 7, 7, 9, F + 1, "light_blue", "white")
    p.marcar("ponto", 7, C + 1, 1)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o farol
def _roda(r):
    """As casas de um círculo de raio r em volta de (0, 0)."""
    n = int(r + 1)
    return {(x, z) for x in range(-n, n + 1) for z in range(-n, n + 1) if math.hypot(x, z) <= r}


def _casca(r):
    """Só a beira do círculo."""
    d = _roda(r)
    return {(x, z) for x, z in d if any((x + a, z + b) not in d for a, b in PASSO.values())}


def farol(c):
    """O marco da praia: farol listrado de vermelho e branco, com escada por dentro até a varanda da luz, e a casa do faroleiro."""
    e, C = E, CHAO
    p = Peca(21, 41, 19)
    cx, cz = 13, 11
    pedra = mistura("andesite*3|cobblestone*3|stone*2|mossy_cobblestone*2")
    # ---- pedras do costão em volta da torre
    for x in range(21):
        for z in range(6, 19):
            d = math.hypot(x - cx, z - cz)
            if 3 < d < 7.2 and not (x <= 9 and z < 14) and not (abs(x - cx) <= 1 and z < cz):
                h = int((7.2 - d) * .38 + acaso(x, 0, z, 31) * 1.7)
                if h:
                    p.encher((x, C, z), (x, C + h, z), pedra)
                    if acaso(x, 1, z, 32) < .3:
                        p.por(x, C + h + 1, z, "andesite_slab[type=bottom]")
    # ---- torre
    for x, z in _roda(3.6):
        p.encher((cx + x, 0, cz + z), (cx + x, C + 1, cz + z), pedra)
    G = C + 27                                                                  # o piso da varanda da luz
    for y in range(C + 2, G):
        r = 3.3 if y < C + 11 else 2.6
        cor = "red_concrete" if (y - C - 2) // 4 % 2 == 0 else "white_concrete"
        for x, z in _roda(r):
            p.por(cx + x, y, cz + z, "air")
        for x, z in _casca(r):
            p.por(cx + x, y, cz + z, cor)
        if y == C + 11:                                                         # o degrau onde a torre afina
            for x, z in _casca(3.3) - _casca(2.6):
                p.por(cx + x, y, cz + z, "smooth_quartz_slab[type=bottom]")
    F = C + 1
    for x, z in _roda(2.4):
        p.por(cx + x, F, cz + z, e.piso)
    # escada de mão encostada na parede do fundo, com um patamar no meio
    for x, z in _roda(1.9):
        p.por(cx + x, C + 14, cz + z, "spruce_planks")
    fundo = {y: 2 if y < C + 11 else 1 for y in range(F + 1, G + 1)}
    for y, d in fundo.items():
        if y < C + 11:
            p.por(cx, y, cz + 2, "ladder[facing=north]")
        else:
            p.por(cx, y, cz + 1, "ladder[facing=north]")
            if p.ver(cx, y, cz + 2) is None or p.ver(cx, y, cz + 2)[0] == "minecraft:air":
                p.por(cx, y, cz + 2, "white_concrete")
    p.encher((cx - 1, C + 10, cz + 1), (cx + 1, C + 10, cz + 2), "spruce_planks").por(cx, C + 10, cz + 2, "ladder[facing=north]")
    for y, lado in ((C + 6, "west"), (C + 13, "north"), (C + 17, "east"), (C + 21, "north")):
        a, b = PASSO[lado]
        n = 3 if y < C + 11 else 2
        p.encher((cx + a * n, y, cz + b * n), (cx + a * n, y + 1, cz + b * n), e.vidro)
    for y in (C + 9, C + 18):
        luz(p, cx - 1, y, cz - (2 if y < C + 11 else 1))
    # ---- varanda, luz e cúpula
    for x, z in _casca(3.3):
        lado = ("south" if z < 0 else "north") if abs(z) >= abs(x) else ("east" if x < 0 else "west")
        p.por(cx + x, G - 1, cz + z, "smooth_quartz_stairs[facing=%s,half=top]" % lado)
    for x, z in _roda(4.3):
        p.por(cx + x, G, cz + z, "smooth_quartz")
    for x, z in _casca(4.3):
        p.por(cx + x, G + 1, cz + z, e.cerca)
    p.por(cx, G, cz + 1, "ladder[facing=north]").por(cx, G + 1, cz + 1, "spruce_trapdoor[facing=south,half=bottom,open=true]")
    for x in (-2, 2):
        for z in (-2, 2):
            p.encher((cx + x, G + 1, cz + z), (cx + x, G + 4, cz + z), "red_concrete")
    for d in (-1, 0, 1):
        for h in (1, 2, 3, 4):
            b = "red_concrete" if h == 4 else "glass"
            p.por(cx + d, G + h, cz - 2, b).por(cx - 2, G + h, cz + d, b).por(cx + 2, G + h, cz + d, b).por(cx + d, G + h, cz + 2, b)
    p.encher((cx - 1, G + 1, cz - 2), (cx - 1, G + 2, cz - 2), "air")          # a passagem para a varanda
    for x, y, z in ((0, 2, 0), (0, 3, 0), (-1, 3, 0), (1, 3, 0), (0, 3, -1)):
        luz(p, cx + x, G + y, cz + z)
    p.por(cx, G + 1, cz, "iron_block")
    t = Telhado(e, Telha("mangrove"), Telha("mangrove"))
    t.quatro_aguas(cx - 3, cx + 3, cz - 3, cz + 3, G + 5, "bee")
    t.por(p)
    p.encher((cx - 1, G + 5, cz - 1), (cx + 1, G + 5, cz + 1), "mangrove_planks")
    topo = max(y for (x, y, z), (n, _, _) in p.b.items() if x == cx and z == cz and n != "minecraft:air")
    p.por(cx, topo + 1, cz, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=baixo]", dict(id="galetocraft:galo_do_telhado"))
    p.por(cx, topo + 2, cz, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=baixo]")
    # ---- porta da torre, para a rua
    porta(p, cx, F + 1, cz - 3, "north", "pale_oak_door")
    for x in (-1, 1):
        p.encher((cx + x, F + 1, cz - 3), (cx + x, F + 2, cz - 3), "white_concrete")
    p.encher((cx - 1, F, cz - 4), (cx + 1, F, cz - 4), "stone_brick_stairs[facing=south]")
    p.por(cx - 1, F + 1, cz + 1, "barrel[facing=up]").por(cx - 1, F + 2, cz + 1, e.luz).por(cx + 1, F + 1, cz + 1, "bookshelf")
    # ---- casa do faroleiro
    alicerce(p, e, 1, 7, 8, 13)
    H = C + 1
    p.encher((1, H, 7), (8, H, 13), e.base).encher((2, H, 8), (7, H, 12), e.piso)
    listras(p, Cor("red_concrete", "pale_oak_door", "pale_oak_trapdoor", ("potted_poppy", "potted_dandelion", "potted_red_tulip"), "red"), 1, 7, 8, 13, H + 1, 4)
    k = Telhado(e)
    k.duas_aguas(0, 9, 6, 14, H + 4, "eeee", "eeee")
    k.por(p)
    for x in (1, 8):
        for z in range(7, 14):
            for y in range(H + 5, k.altura(x, z) + 1):
                p.por(x, y, z, BRANCO)
    v = Cor("red_concrete", "pale_oak_door", "pale_oak_trapdoor", ("potted_poppy", "potted_dandelion", "potted_red_tulip"), "red")
    porta(p, 5, H + 1, 7, "north", "pale_oak_door")
    p.encher((4, H, 6), (6, H, 6), DEGRAU)
    janela(p, e, v, 3, H + 2, 7, "north", alt=2, folhas=False)
    janela(p, e, v, 1, H + 2, 10, "west", alt=2)
    janela(p, e, v, 4, H + 2, 13, "south", alt=2, k=1)
    cama(p, 3, H + 1, 11, "south", "red")
    bau(p, 2, H + 1, 12, "north")
    almoco(p, e, 5, H + 1, 9, "potted_red_tulip")
    p.por(7, H + 1, 12, "smoker[facing=north,lit=true]").por(6, H + 1, 12, "barrel[facing=up]").por(7, H + 1, 8, "bookshelf").por(7, H + 2, 8, "potted_fern").por(7, H + 1, 11, "cartography_table")
    prateleira(p, e, 6, H + 3, 12, "north", "spyglass", "cod", "bowl")
    viga(p, e, 2, 7, H + 5, 10, 5)
    # ---- poça de maré com corais e luzinhas
    poca = {(x, z) for x in range(15, 20) for z in range(1, 6) if math.hypot(x - 17, z - 3) < 2.6}
    for x, z in poca:
        p.por(x, C - 1, z, "sand").por(x, C, z, "water[level=0]")
    for x, z, b in ((16, 2, "tube_coral_fan[waterlogged=true]"), (18, 3, "fire_coral[waterlogged=true]"), (17, 4, "brain_coral[waterlogged=true]"), (16, 4, "horn_coral_fan[waterlogged=true]"),
                    (17, 2, "sea_pickle[pickles=3,waterlogged=true]"), (18, 4, "bubble_coral[waterlogged=true]"), (17, 3, "sea_pickle[pickles=2,waterlogged=true]")):
        p.por(x, C, z, b)
    for x in range(14, 21):
        for z in range(0, 7):
            if (x, z) not in poca and any((x + a, z + b) in poca for a, b in PASSO.values()):
                p.por(x, C, z, pedra)
                if acaso(x, 3, z, 33) < .45:
                    p.por(x, C + 1, z, "andesite_slab[type=bottom]")
    # ---- jangada, coqueiro e o caminho
    jangada(p, e, 3, C + 1, 3, 0, "red")
    coqueiro(p, 2, C + 1, 16, 9, 2, "east")
    passeio(p, 10, 0, 4, 1)
    p.encher((10, C, 4), (13, C, 6), TABUA)
    lampiao(p, e, 8, C + 1, 5)
    ladrilho(p, 10, C, 1)
    p.marcar("ponto", 10, C + 1, 3).marcar("ponto", 12, C + 1, 5)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, portão no norte)
def terreiro_dos_galetos(c):
    """Cercado na areia com um barco virado que serve de casinha para os galetos da terra."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14), (6, 0), (8, 0)):
        p.por(x, C + 1, z, e.parede).por(x, C + 2, z, e.capa + "_slab[type=bottom]")
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    passeio(p, 7, 0, 6)
    # o barco virado, em cima de esteios
    alicerce(p, e, 6, 8, 12, 12)
    p.encher((6, C + 1, 8), (12, C + 1, 12), "oak_planks").encher((7, C + 1, 7), (11, C + 1, 7), "birch_stairs[facing=south]")
    for x in (6, 12):
        for z in (8, 12):
            p.encher((x, C + 2, z), (x, C + 4, z), TRONCO)
        p.encher((x, C + 5, 8), (x, C + 5, 12), TRONCO + "[axis=z]").encher((x, C + 2, 9), (x, C + 2, 11), e.cerca)
    p.encher((7, C + 2, 12), (11, C + 3, 12), "oak_planks")
    p.encher((7, C + 5, 8), (11, C + 5, 8), TRONCO + "[axis=x]").encher((7, C + 5, 12), (11, C + 5, 12), TRONCO + "[axis=x]")
    casco(p, 4, 14, 10, C + 6, "warped")
    poleiro(p, e, 9, C + 2, 11, "north", 2)
    p.por(11, C + 2, 11, "hay_block[axis=x]").por(7, C + 2, 11, "hay_block[axis=z]")
    # cocho, feno, covos e sombra
    p.encher((2, C + 1, 12), (3, C + 1, 12), "water_cauldron[level=3]")
    p.por(1, C + 1, 8, "hay_block[axis=x]").por(1, C + 1, 9, "hay_block[axis=x]").por(1, C + 2, 8, "hay_block[axis=z]")
    covos(p, 11, C + 1, 2, 2, 1)
    coqueiro(p, 4, C + 1, 4, 8, 3, "west")
    banco(p, 4, C + 1, 6, "south", e.madeira)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 5, C + 1, 9)
    return p.fechar()


def coqueiral(c):
    """Coqueiros com uma rede armada entre dois, mesa de tábua e guarda-sol."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    for x, z, h, s, lado in ((2, 3, 8, 1, "east"), (12, 3, 9, 2, "west"), (2, 12, 9, 3, "north"), (12, 12, 8, 4, "north")):
        coqueiro(p, x, C + 1, z, h, s, lado)
    for x in (5, 9):
        p.encher((x, C + 1, 11), (x, C + 3, 11), TRONCO)
        p.por(x, C + 4, 11, PALHA.laje("bottom"))
    rede(p, 5, 9, C + 1, 11, "warped")
    passeio(p, 7, 0, 5)
    p.encher((5, C, 5), (9, C, 8), TABUA)
    guarda_sol(p, 7, C + 1, 7, 3)
    for x in (6, 8):
        p.por(x, C + 1, 7, "birch_slab[type=top]")
    p.por(6, C + 2, 7, "potted_blue_orchid")
    for x in (6, 8):
        banco(p, x, C + 1, 6, "south", e.madeira)
        banco(p, x, C + 1, 8, "north", e.madeira)
    p.por(11, C + 1, 8, "barrel[facing=up]").por(12, C + 1, 8, "barrel[facing=up]").por(12, C + 1, 7, "composter[level=6]")
    canteiro(p, 1, 1, 5, 2, C + 1, "short_grass*3|pink_petals*4|fern", 11, .8)
    canteiro(p, 9, 1, 13, 2, C + 1, "short_grass*3|pink_petals*4|azure_bluet", 12, .8)
    for x in range(1, 14):
        for z in range(3, 14):
            if p.ver(x, C + 1, z) is None and p.ver(x, C, z) is None and acaso(x, 0, z, 13) < .16:
                p.por(x, C, z, "sand").por(x, C + 1, z, "short_dry_grass" if acaso(x, 1, z, 13) < .7 else "tall_dry_grass")
    lampiao(p, e, 5, C + 1, 3)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3)
    return p.fechar()


def salina(c):
    """Tanques rasos de fundo branco, montes de sal e o cata-vento que puxa a água do mar."""
    e, C = E, CHAO
    p = Peca(15, 14, 15)
    cercado(p, e, 0, 0, 14, 14, C + 1, [(7, 0, "north")])
    p.encher((1, C, 1), (13, C, 13), "smooth_sandstone")
    passeio(p, 7, 0, 13)
    sal = mistura("calcite*3|white_concrete*2|smooth_quartz")
    for x0 in (2, 9):
        for i, z0 in enumerate((3, 7)):
            p.encher((x0, C - 1, z0), (x0 + 3, C - 1, z0 + 2), sal).encher((x0, C, z0), (x0 + 3, C, z0 + 2), "water[level=0]")
    # montes de sal, do lado dos tanques de trás
    for x, z, n in ((3, 12, 2), (11, 12, 2)):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                p.por(x + dx, C + 1, z + dz, sal if not (dx and dz) else "smooth_quartz_slab[type=bottom]")
        p.por(x, C + 2, z, sal).por(x, C + 3, z, "smooth_quartz_slab[type=bottom]")
        for a, b in PASSO.values():
            p.por(x + a, C + 2, z + b, "smooth_quartz_slab[type=bottom]")
    # cata-vento
    X, Z, H = 7, 12, C + 8
    for x in (-1, 1):
        p.encher((X + x, C + 1, Z), (X + x, C + 3, Z), "stripped_spruce_log")
    p.encher((X - 1, C + 4, Z), (X + 1, C + 4, Z), "stripped_spruce_log[axis=x]").encher((X, C + 5, Z), (X, H, Z), "stripped_spruce_log")
    p.por(X, H, Z - 1, "stripped_spruce_log[axis=z]")
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        p.por(X + a, H + b, Z - 1, "pale_oak_trapdoor[facing=north,open=true]").por(X + 2 * a, H + 2 * b, Z - 1, "mangrove_trapdoor[facing=north,open=true]")
    for a in (-1, 1):
        for b in (-1, 1):
            p.por(X + a, H + b, Z - 1, "pale_oak_trapdoor[facing=north,open=true]")
    p.por(X, H, Z + 1, "red_wool")
    # carrinho e sacas
    p.por(9, C + 1, 1, "composter[level=8]").por(10, C + 1, 1, "barrel[facing=up]").por(11, C + 1, 1, "barrel[facing=up]").por(10, C + 2, 1, "white_carpet")
    lampiao(p, e, 5, C + 1, 1)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 4).marcar("ponto", 7, C + 1, 9)
    return p.fechar()


# ------------------------------------------------------------------ construções da cidade
ESCAMA = Telha("dark_prismarine")                                                # o telhado verde-azulado do mercado


def _torrinha(p, x, z, y0, y1, cor):
    """Torre de canto do mercado, três por três, com o telhadinho pontudo. (x, z) é o meio."""
    p.encher((x - 1, y0, z - 1), (x + 1, y1, z + 1), BRANCO)
    for a, b in PASSO.values():
        p.encher((x + a, y0, z + b), (x + a, y1 - 1, z + b), cor)
        p.encher((x + a, y1 - 3, z + b), (x + a, y1 - 2, z + b), "glass")
    luz(p, x, y1 - 2, z)
    t = Telhado(E, ESCAMA, ESCAMA)
    t.quatro_aguas(x - 2, x + 2, z - 2, z + 2, y1 + 1, "be")
    t.por(p)
    for a, b in PASSO.values():
        p.por(x + a, y1 + 2, z + b, "dark_prismarine_stairs[facing=%s]" % OPOSTO[next(k for k, v in PASSO.items() if v == (a, b))])
    p.encher((x, y1 + 2, z), (x, y1 + 3, z), "dark_prismarine").por(x, y1 + 4, z, "prismarine_wall").por(x, y1 + 5, z, "lightning_rod[facing=up]")


def mercado_do_peixe(c):
    """O mercado: arcos brancos, duas torrinhas, toldo listrado e um salão alto com luz entrando por cima. Quem cuida dele mora nos fundos."""
    e, C = E, CHAO
    p = Peca(17, 24, 18)
    F = C + 1
    alicerce(p, e, 1, 2, 15, 14)
    p.encher((0, C, 0), (16, C, 1), TABUA)
    p.encher((1, F, 2), (15, F, 14), e.base).encher((2, F, 3), (14, F, 9), lambda x, y, z: "prismarine_bricks" if (x + z) % 2 else BRANCO).encher((4, F, 2), (12, F, 2), BRANCO).encher((2, F, 11), (14, F, 13), e.piso)
    p.encher((4, F, 1), (12, F, 1), "smooth_quartz_stairs[facing=south]")
    listras(p, c, 1, 2, 15, 14, F + 1, 5)
    p.encher((2, F + 1, 10), (14, F + 5, 10), BRANCO).encher((2, F + 5, 11), (14, F + 5, 13), "birch_planks")
    # a frente aberta em três arcos
    p.encher((4, F + 1, 2), (12, F + 5, 2), "air")
    for x in (6, 10):
        p.encher((x, F + 1, 2), (x, F + 4, 2), BRANCO).por(x, F + 1, 2, c.faixa)
    p.encher((4, F + 5, 2), (12, F + 5, 2), BRANCO)
    for a, b in ((4, 5), (7, 9), (11, 12)):
        p.por(a, F + 4, 2, "smooth_quartz_stairs[facing=west,half=top]").por(b, F + 4, 2, "smooth_quartz_stairs[facing=east,half=top]")
    # a nave do meio sobe mais que os lados e tem vidro nas duas beiras; na rua, a empena listrada com o janelão de meia-lua
    lados = Telhado(e, ESCAMA, ESCAMA)
    lados.agua(range(0, 4), range(1, 16), F + 5, "tbtb", "east")
    lados.agua(range(13, 17), range(1, 16), F + 5, "tbtb", "west")
    lados.por(p, [(x, z) for x in (*range(1, 4), *range(13, 16)) for z in range(2, 15)])
    for x in (1, 15):
        for z in (2, 14):
            p.por(x, F + 6, z, "dark_prismarine_slab[type=bottom]")
    nave = Telhado(e, ESCAMA, ESCAMA)
    k = nave.duas_aguas(3, 13, 1, 15, F + 9, "eeeee", "eeeee", eixo="z")
    nave.por(p)
    for x in (4, 12):
        p.encher((x, F + 6, 2), (x, F + 9, 14), BRANCO)
        for z in range(5, 14):
            if (z - 5) % 3 != 2:
                p.por(x, F + 8, z, "glass")
    for z in (2, 14):
        p.por(3, F + 6, z, BRANCO).por(13, F + 6, z, BRANCO)
        p.encher((4, F + 6, z), (12, F + 9, z), BRANCO)
        for x in range(5, 12):
            p.encher((x, F + 6, z), (x, F + 9, z), BRANCO if (x - 8) % 2 else c.faixa)
        empena(p, c, nave, range(4, 13), z, F + 10)
    for y, meia in ((F + 8, 2), (F + 9, 2), (F + 10, 1)):
        p.encher((8 - meia, y, 2), (8 + meia, y, 2), "glass").encher((8 - meia, y, 14), (8 + meia, y, 14), "glass")
    p.encher((5, F + 7, 1), (11, F + 7, 1), "smooth_quartz_slab[type=top]")      # o peitoril do janelão
    p.por(8, k + 1, 1, "prismarine_wall").por(8, k + 2, 1, "lightning_rod[facing=up]").por(8, k + 1, 15, "prismarine_wall")
    for x in (2, 14):
        _torrinha(p, x, 3, F + 1, F + 10, c.faixa)
    # toldo listrado entre as torres
    for x in range(4, 13):
        f = Telha(BRANCO if x % 2 else tecido(c))
        p.por(x, F + 4, 1, f.laje("top")).por(x, F + 4, 0, f.laje("bottom"))
    # dentro: dois balcões de gelo, o tanque e as gaiolas
    peixes = (("cod", "cod", "salmon"), ("salmon", "salmon", "cod"), ("tropical_fish", "cod", "pufferfish"), ("cod", "salmon", "tropical_fish"))
    for i, z in enumerate((5, 6, 7, 8)):
        for x, lado in ((5, "east"), (11, "west")):
            p.por(x, F + 1, z, "packed_ice" if i % 2 else BRANCO)
            prateleira(p, e, x, F + 2, z, lado, *peixes[(i + x) % 4])
    p.encher((2, F + 1, 6), (2, F + 2, 8), "water[level=0]").encher((3, F + 1, 6), (3, F + 2, 8), "glass")
    for z in (5, 9):
        p.encher((2, F + 1, z), (2, F + 3, z), BRANCO).encher((3, F + 1, z), (3, F + 3, z), BRANCO)
    p.encher((2, F + 3, 6), (3, F + 3, 8), "birch_slab[type=bottom]").por(2, F + 1, 6, "brain_coral[waterlogged=true]").por(2, F + 1, 7, "sea_pickle[pickles=4,waterlogged=true]").por(2, F + 1, 8, "tube_coral_fan[waterlogged=true]")
    covos(p, 13, F + 1, 9, 2, 3)
    p.por(14, F + 1, 8, "barrel[facing=up]").por(14, F + 1, 7, "barrel[facing=up]").por(14, F + 2, 8, "barrel[facing=west]").por(14, F + 1, 6, "white_concrete").por(14, F + 2, 6, "white_carpet")
    for z in (6, 9):
        viga(p, e, 4, 12, F + 6, z, 5, 11)
    # a casa de quem cuida
    porta(p, 8, F + 1, 10, "north", c.porta)
    capacho(p, 8, F + 1, 9, gente=2)
    pano_de_parede(p, 6, F + 4, 9, "north", c.pano), pano_de_parede(p, 10, F + 4, 9, "north", c.pano)
    cama(p, 3, F + 1, 12, "south", c.pano)
    cama(p, 5, F + 1, 12, "south", "white")
    bau(p, 4, F + 1, 13, "north")
    almoco(p, e, 11, F + 1, 11, "potted_dandelion")
    p.por(14, F + 1, 13, "smoker[facing=north,lit=true]").por(13, F + 1, 13, "barrel[facing=up]").por(12, F + 1, 13, "water_cauldron[level=3]").por(2, F + 1, 11, "bookshelf").por(2, F + 2, 11, "potted_fern").por(14, F + 1, 11, "crafting_table")
    prateleira(p, e, 13, F + 3, 13, "north", "cod", "bowl", "honey_bottle")
    luz(p, 4, F + 5, 12), luz(p, 11, F + 5, 12)
    for x in (4, 12):
        janela(p, e, c, x, F + 2, 14, "south", alt=2, k=x)
    janela(p, e, c, 1, F + 2, 12, "west", alt=2)
    janela(p, e, c, 15, F + 2, 12, "east", alt=2, k=1)
    janela(p, e, c, 15, F + 3, 6, "east", larg=2, alt=1, k=2)
    porta(p, 8, F + 1, 14, "south", c.porta)
    p.por(8, F, 15, FUNDO)
    # fora
    for x in (0, 16):
        p.por(x, C + 1, 0, "flowering_azalea")
    p.por(1, C + 1, 1, "barrel[facing=up]").por(2, C + 1, 1, COVO).por(2, C + 2, 1, COVO).por(14, C + 1, 1, "barrel[facing=up]").por(15, C + 1, 1, "barrel[facing=up]").por(15, C + 2, 1, "potted_fern")
    fundos(p, e, 0, 16, 15, 17)
    varal_de_peixe(p, e, 1, C + 1, 16, 5, "north")
    p.por(13, C + 1, 16, "water_cauldron[level=3]").por(14, C + 1, 16, "barrel[facing=up]").por(15, C + 1, 16, "barrel[facing=up]").por(15, C + 2, 16, "barrel[facing=up]")
    p.marcar("ponto", 8, C + 1, 0).marcar("ponto", 8, F + 1, 4).marcar("porta", 8, F + 1, 15, "south")
    return p.fechar()


def casinhas_listradas(c):
    """Três casinhas coladas, de empena para a rua, cada uma de uma cor; a do meio tem quarto em cima e uma sacada."""
    e, C = E, CHAO
    p = Peca(19, 20, 17)
    F = C + 1
    S = F + 5
    voltas = E.cores.index(c)
    cores = [E.cores[(voltas + i) % len(E.cores)] for i in range(3)]
    alicerce(p, e, 0, 2, 18, 10)
    p.encher((0, C, 0), (18, C, 1), TABUA)
    p.encher((0, F, 2), (18, F, 10), e.base)
    for i, alto in ((0, 4), (2, 4), (1, 9)):
        x0, k = 6 * i, cores[i]
        listras(p, k, x0, 2, x0 + 6, 10, F + 1, alto)
        p.encher((x0 + 1, F, 3), (x0 + 5, F, 9), e.piso)
        t = Telhado(e)
        t.duas_aguas(x0, x0 + 6, 1, 11, F + alto + 1, "eee", "eee", eixo="z")
        if i != 1:                                                              # a água do lado da casa do meio encosta na parede dela
            t.c = {q: v for q, v in t.c.items() if not 6 <= q[0] <= 12}
        t.por(p)
        for z in (2, 10):
            empena(p, k, t, [x for x in range(x0, x0 + 7) if (x, z) in t.c], z, F + alto + 1)
    k1 = cores[1]
    p.encher((7, S, 3), (11, S, 9), e.piso)
    for i, k in enumerate(cores):
        x0 = 6 * i
        d, j = (x0 + 2, x0 + 4) if i != 1 else (x0 + 4, x0 + 2)
        porta(p, d, F + 1, 2, "north", k.porta)
        p.por(d, F, 1, DEGRAU)
        janela(p, e, k, j, F + 2, 2, "north", alt=2, k=i)
        capacho(p, d, C + 1, 0, gente=1, porta=i)
        porta(p, x0 + 3, F + 1, 10, "south", k.porta)
        p.por(x0 + 3, F, 11, FUNDO)
        cama(p, x0 + 2, F + 1, 8, "south", k.pano)
        bau(p, x0 + 1, F + 1, 9, "north") if i == 0 else p.por(x0 + 1, F + 1, 9, "barrel[facing=up]")
        p.por(x0 + 5, F + 1, 9, "smoker[facing=north,lit=true]").por(x0 + 5, F + 1, 8, "crafting_table")
        almoco(p, e, x0 + 4, F + 1, 5, k.flores[0])
        tapete(p, x0 + 2, 4, x0 + 5, 6, F + 1, k.pano, "white")
        prateleira(p, e, x0 + 1, F + 3, 6, "east", *(("cod", "bowl", "honey_bottle"), ("nautilus_shell", "spyglass", "nautilus_shell"), ("salmon", "bread", "bowl"))[i])
        pano_de_parede(p, x0 + 5, F + 3, 7, "west", k.pano)
        if i == 1:
            luz(p, x0 + 3, S, 6)
        else:
            viga(p, e, x0 + 1, x0 + 5, F + 5, 6, x0 + 3)
            p.por(x0 + 3, F + 6, 2, e.vidro)                                    # a janelinha da empena
            p.por(x0 + 3, F + 4, 1, e.luz + "[hanging=true]").por(x0 + 3, F + 5, 1, e.madeira + "_slab[type=bottom]")
    # o quarto de cima e a sacada
    porta(p, 9, S + 1, 2, "north", k1.porta)
    p.encher((7, S, 1), (11, S, 1), e.madeira + "_slab[type=top]").encher((7, S + 1, 1), (11, S + 1, 1), e.cerca)
    for x in (7, 11):
        p.por(x, S + 2, 2, e.vidro).por(x, S + 3, 2, e.vidro)
    p.por(7, S + 2, 1, "potted_fern").por(11, S + 2, 1, k1.flores[1])
    p.por(9, S + 4, 1, e.luz + "[hanging=true]").por(9, S + 5, 1, e.madeira + "_slab[type=bottom]").por(9, S + 5, 2, e.vidro)
    janela(p, e, k1, 9, S + 2, 10, "south", alt=2, k=2)
    viga(p, e, 7, 11, S + 5, 6, 9)
    p.encher((7, F + 1, 3), (7, S, 3), "ladder[facing=south]").por(7, F + 1, 2, k1.faixa if (7 - 9) % 2 == 0 else BRANCO)
    p.encher((7, S + 1, 8), (7, S + 1, 9), "bookshelf").por(7, S + 2, 8, "potted_fern")
    cama(p, 11, S + 1, 8, "south", k1.pano)
    bau(p, 9, S + 1, 9, "north")
    tapete(p, 8, 5, 10, 7, S + 1, k1.pano, "white")
    # frente e quintais
    for x in (0, 6, 12, 18):
        p.por(x, C + 1, 1, "flowering_azalea" if x % 12 else "azalea")
    fundos(p, e, 0, 18, 11, 16)
    p.encher((6, C + 1, 12), (6, C + 1, 15), e.cerca).encher((12, C + 1, 12), (12, C + 1, 15), e.cerca)
    varal(p, e, 1, C + 1, 15, 5, (cores[0].pano, "white", cores[0].pano))
    canoa_virada(p, 9, C + 1, 14, 0, tecido(k1))
    coqueiro(p, 15, C + 1, 14, 7, 4, "west")
    p.marcar("ponto", 9, C + 1, 0).marcar("ponto", 3, C + 1, 0).marcar("ponto", 15, C + 1, 0)
    return p.fechar()


def pracinha(c):
    """Pracinha de calçadão com um quiosque redondo de palha, coqueiros e guarda-sóis."""
    e, C = E, CHAO
    p = Peca(17, 17, 17)
    for x in range(17):
        for z in range(17):
            q = math.hypot(x - 8, z - 8)
            if 7 <= x <= 9 and z < 5 or q < 7.3:
                p.por(x, C, z, _calcadao(x - 8, z - 8, q))
    piso, beira = _roda(3.6), _casca(3.6)
    for x, z in piso:
        p.encher((8 + x, 0, 8 + z), (8 + x, C + 1, 8 + z), e.base).por(8 + x, C + 1, 8 + z, e.ladrilho)
    for x, z in beira:
        p.por(8 + x, C + 2, 8 + z, e.cerca).por(8 + x, C + 5, 8 + z, TRONCO + "[axis=%s]" % ("x" if abs(z) >= abs(x) else "z"))
        if {abs(x), abs(z)} == {1, 3}:
            p.encher((8 + x, C + 2, 8 + z), (8 + x, C + 4, 8 + z), "jungle_fence")
    p.por(8, C + 2, 5, "air").por(8, C + 1, 4, DEGRAU)
    t, y = Telhado(e, PALHA, PALHA), C + 5
    aneis = ((5.2, "b"), (4.3, "t"), (3.2, "e"), (2.3, "e"), (1.2, "e"))
    for i, (r, tipo) in enumerate(aneis):
        dentro = _roda(aneis[i + 1][0]) if i + 1 < len(aneis) else {(0, 0)}
        for x, z in _roda(r) - dentro:
            lado = ("north" if z > 0 else "south") if abs(z) >= abs(x) else ("west" if x > 0 else "east")
            t._quer(8 + x, 8 + z, y, tipo, lado)
            if i > 1:
                p.por(8 + x, y - 1, 8 + z, PALHA.cheio())                       # sem isto dá para ver o céu entre um anel e outro
        y += tipo in "te"
    t.por(p)
    p.por(8, y - 1, 8, PALHA.cheio()).por(8, y, 8, PALHA.cheio()).por(8, y + 1, 8, PALHA.laje("bottom"))
    p.por(8, C + 5, 8, TRONCO).por(8, C + 4, 8, e.luz + "[hanging=true]")
    for x in (7, 9):
        assento(p, x, C + 2, 10, "north", e.madeira)
    mesa(p, e, 8, C + 2, 10, "potted_blue_orchid")
    # bancos, guarda-sóis, coqueiros e lampiões
    for z in (6, 7, 9, 10):
        banco(p, 0, C + 1, z, "east", e.madeira)
        banco(p, 16, C + 1, z, "west", e.madeira)
    for x in (3, 13):
        guarda_sol(p, x, C + 1, 14, 3)
        assento(p, x - 1, C + 1, 14, "north", e.madeira), assento(p, x + 1, C + 1, 14, "north", e.madeira)
    for x, s in ((2, 1), (14, 2)):
        canteiro(p, x - 2 + (x < 8), 1, x + 1, 3, C + 1, e.jardim, x, .8)
        coqueiro(p, x, C + 1, 2, 8 + s % 2, s, "south")
    canoa_virada(p, 8, C + 1, 15, 0, "warped")
    for x, z in ((5, 0), (11, 0), (0, 12), (16, 12)):
        lampiao(p, e, x, C + 1, z)
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 1).marcar("ponto", 3, C + 1, 8).marcar("ponto", 13, C + 1, 8)
    return p.fechar()


# ------------------------------------------------------------------ a rua e a entrada
def _onda(x, z):
    """O calçadão ao comprido da rua da cidade: a onda se repete a cada sete blocos, e os trechos têm 21."""
    return _PRETO(x, 0, z) if (x + 1.6 * math.sin(z * math.tau / 7)) % 5 < 2.5 else BRANCO


def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A passarela: tábua de fora a fora, corrimão onde não há lote. Tudo o que tem em cima fica na tábua: na água ela vira trapiche."""
    meio = comprido // 2
    for z in range(comprido):
        for x in range(2, 7):
            p.por(x, 0, z, _onda(x, z) if calcada and 2 < x < 6 else TABUA)
    for x, fora, tem in ((2, (1, 0), oeste), (6, (7, 8), leste)):
        if tem:
            for z in range(max(0, meio - 8), min(comprido, meio + 9)):
                for f in fora:
                    p.por(f, 0, z, TABUA)
        borda = (fora[0] if tem else x)
        for z in range(1, comprido - 1):
            k = (z + (4 if x == 6 else 0)) % 8
            if tem and not meio - 8 <= z <= meio + 8:
                continue
            if k == 2:                                                          # poste com lampião
                p.por(borda, 1, z, e.pe).encher((borda, 2, z), (borda, 3, z), e.cerca).por(borda, 4, z, e.luz)
            elif not tem and k in (1, 3, 4):
                p.por(borda, 1, z, e.cerca)
            elif not tem and k == 6 and acaso(x, 1, z, semente) < .7:
                p.por(borda, 1, z, ("barrel[facing=up]", COVO, "potted_fern", "hay_block[axis=x]")[int(acaso(x, 2, z, semente) * 4)])


def porteira(e, calcada=False):
    """A entrada: dois mastros listrados com chapéu de palha, a placa com o nome, rede de pesca de um lado e do outro e a canoa na areia."""
    C, T = CHAO, 7                                                              # T: a linha da entrada
    p = Peca(17, 16, 15)
    for z in range(15):
        for x in range(6, 11):
            p.por(x, C, z, _onda(x - 4, z) if calcada and 6 < x < 10 else TABUA)
    alicerce(p, e, 1, T, 15, T + 1, C - 1)
    for x in (4, 11):
        p.encher((x, C, T), (x + 1, C, T + 1), e.base)
        for h in range(1, 9):
            p.encher((x, C + h, T), (x + 1, C + h, T + 1), "light_blue_concrete" if h % 2 else "white_concrete")
        for a in range(x - 1, x + 3):
            for b in range(T - 1, T + 3):
                fora = a in (x - 1, x + 2) or b in (T - 1, T + 2)
                p.por(a, C + 9, b, PALHA.laje("bottom") if fora else PALHA.cheio())
        p.encher((x, C + 10, T), (x + 1, C + 10, T + 1), PALHA.laje("bottom"))
        for dz, lado in ((-1, "north"), (2, "south")):
            p.por(x + (x > 8), C + 4, T + dz, "wall_torch[facing=%s]" % lado)
    p.encher((1, C + 6, T), (3, C + 6, T), TRONCO + "[axis=x]").encher((6, C + 6, T), (10, C + 6, T), TRONCO + "[axis=x]").encher((13, C + 6, T), (15, C + 6, T), TRONCO + "[axis=x]")
    p.encher((6, C + 6, T + 1), (10, C + 6, T + 1), TRONCO + "[axis=x]")
    for x in range(6, 11):
        p.por(x, C + 7, T, PALHA.laje("bottom")).por(x, C + 7, T + 1, PALHA.laje("bottom"))
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T + 1, e.luz + "[hanging=true]")
    # as redes, penduradas entre os mastros e dois esteios
    for x in (1, 15):
        p.encher((x, C + 1, T), (x, C + 6, T), TRONCO).por(x, C + 7, T, PALHA.laje("bottom"))
    for a, b in ((2, 3), (13, 14)):
        p.encher((a, C + 3, T), (b, C + 5, T), REDE).encher((a, C + 1, T), (b, C + 1, T), e.cerca)
    for i, x in enumerate((3, 13)):
        for j, z in enumerate((3, 12)):
            e.alta(p, x, C + 1, z, i + 2 * j)
    canoa(p, 2, C + 1, 9, 6, "warped") if not calcada else canoa_virada(p, 3, C + 1, 10, 90, "cherry")
    covos(p, 13, C + 1, 9, 1, 2)
    p.por(12, C + 1, 9, "barrel[facing=up]")
    for x0, x1 in ((3, 5), (11, 13)):
        plantar(p, e, x0, 1, x1, 2, C + 1, "short_grass*4|pink_petals*3|azalea", x0, .7)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


# ------------------------------------------------------------------ o que o traçado usa
E.leito, E.porteira = leito, porteira
E.parado = lambda p, e, x, y, z: jangada(p, e, x, y, z, 0, "yellow")

BIOMAS = ("minecraft:beach", "minecraft:stony_shore", "minecraft:snowy_beach")
CASAS = dict(rede=casa_da_rede, jangadeiro=casa_do_jangadeiro, mirante=sobrado_do_mirante, defumador=casa_do_defumador)
GRANDES = dict(mercado=mercado_do_peixe, listradas=casinhas_listradas)
MARCO = farol
TERREIRO = terreiro_dos_galetos
VERDES = dict(coqueiral=coqueiral, salina=salina)
BENZEDEIRA = casa_da_benzedeira
PRACINHA = pracinha
