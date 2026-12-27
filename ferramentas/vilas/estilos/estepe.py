"""A estepe, da Mongólia: gers de feltro branco amarrados com corda, porta e barra pintadas, carroças, feno contra o vento e céu grande.

Nenhuma árvore. Quem puxa a carroça e monta o ger são os galetos. Ficam de fora o que é de religião e o que é só de cinema: xamã, faixa
azul, monte de pedra com fitas, estandarte, nó sem fim. A pesquisa e os endereços dela estão na documentação do povo.
"""
from ..formas import cone, escadaria, parede_redonda, porta_na_roda
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada, tanque
from .. import barracas

FELTRO = mistura("mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]*3|calcite")
CORDA, TABUA = "brown_terracotta", mistura("spruce_planks")
BATIDO = mistura("dirt_path*3|coarse_dirt")
FENO = lambda x, y, z: "hay_block[axis=%s]" % "xyz"[int(acaso(x, y, z, 5) * 2.4)]
LAJE = dict(orange="acacia", blue="warped", green="waxed_oxidized_cut_copper", red="mangrove")   # a madeira que imita o pano de cada cor


# ------------------------------------------------------------------ o ger
def barra(p, cx, cz, y, r, familia):
    """Pinta a beira do feltro: a primeira volta de um cone de raio r que começa em y."""
    for x, z in disco(r + .9) - disco(r - .1):
        b = p.ver(cx + x, y, cz + z)
        if b and b[0].endswith("_slab"):
            p.por(cx + x, y, cz + z, ("minecraft:%s_slab" % familia, b[1]))


def ger(p, c, cx, cz, r, lado="north", y=CHAO + 1, alto=3, jeito="baixo", base=True, fogao=True, luzes=True):
    """Um ger inteiro, com o fogão no meio e o cano dele saindo pela coroa. y: a altura dos pés. Devolve (lugares de dentro, x e z do capacho)."""
    e, n = E, int(r)
    dentro = parede_redonda(p, e, cx, cz, r, y, alto, None, {1: CORDA, -1: c.faixa} if alto > 3 else {-1: c.faixa}, base, TABUA)
    if not base:
        for x, z in disco(r):
            p.por(cx + x, y - 1, cz + z, TABUA)
    d = PASSO[lado]
    for k in (-1, 1):                                                           # o batente pintado
        p.encher((cx + d[0] * n + d[1] * k, y, cz + d[1] * n + d[0] * k), (cx + d[0] * n + d[1] * k, y + 1, cz + d[1] * n + d[0] * k), c.faixa)
    fora = porta_na_roda(p, cx, cz, r, y, lado, c.porta)
    boca = 1.5 if r > 4 else 1
    topo = cone(p, e, cx, cz, y + alto, r, jeito, ponta=boca)
    if alto > 3:
        barra(p, cx, cz, y + alto, r, LAJE[c.pano])
    for x, z in disco(boca):                                                    # a coroa: a grade de madeira por onde entra a luz
        p.por(cx + x, topo - 1, cz + z, "acacia_trapdoor[half=top,open=false,facing=north]")
    if fogao:
        p.por(cx, y, cz, "smoker[facing=%s,lit=true]" % lado)
        chamine(p, e, cx, cz, y + 1, topo, "polished_deepslate_wall")
    if luzes and r > 4:
        longe = 2 if r < 6 else 3
        for k in (-longe, longe):                                               # os dois esteios pintados, com a luz no alto
            q = cx + d[1] * k, cz + d[0] * k
            p.encher((q[0], y, q[1]), (q[0], y + alto - 1, q[1]), "orange_terracotta")
            luz(p, q[0], y + alto, q[1])
        dentro = dentro - {(cx + d[1] * k, cz + d[0] * k) for k in (-longe, longe)}
    elif luzes:
        for k in (-1, 1):
            luz(p, cx + d[1] * k, y + alto, cz + d[0] * k)
    return dentro - ({(cx, cz)} if fogao else set()), fora


def tapete(p, lugares, cx, y, cz, cor, r):
    """O chão forrado em volta do fogão, onde não há móvel."""
    for x, z in lugares:
        if math.hypot(x - cx, z - cz) < r and (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
            p.por(x, y, z, "%s_carpet" % ("white" if (x + z) % 2 else cor))


def carrocinha(p, x, y, z, giro=0, carga="hay_block[axis=x]", carga2="barrel[facing=up]"):
    """Carroça de viagem: três de comprido, duas rodas e os varais no chão, esperando o galeto. (x, z) é o meio da caixa."""
    v = p.em(x, y, z, giro)
    v.encher((-1, 0, 0), (1, 0, 0), "dark_oak_slab[type=top]").por(-1, 1, 0, carga).por(0, 1, 0, carga2).por(1, 1, 0, "spruce_trapdoor[facing=east,open=true]")
    for d, lado in ((-1, "north"), (1, "south")):
        v.por(0, 0, d, "dark_oak_trapdoor[facing=%s,open=true]" % lado)
    v.por(2, 0, 0, "spruce_fence").por(3, 0, 0, "spruce_fence")


def guarda_sol(p, x, y, z, raio, alto, semente):
    """Sombra de feltro, na falta de árvore: um poste e um pano largo de beira pintada, às vezes redondo, às vezes quadrado."""
    p.encher((x, y, z), (x, y + alto - 1, z), "stripped_spruce_log")
    n, cor = int(raio), tuple(LAJE.values())[int(acaso(x, 0, z, semente + 3) * 4)]
    if semente % 3:
        pano, meio = disco(raio), disco(raio - 1)
    else:
        pano, meio = ({(a, b) for a in range(-k, k + 1) for b in range(-k, k + 1)} for k in (n, n - 1))
    for dx, dz in pano:
        if p.dentro(x + dx, y + alto, z + dz):
            p.por(x + dx, y + alto, z + dz, "smooth_quartz_slab[type=top]" if (dx, dz) in meio else cor + "_slab[type=bottom]")
    for dx, dz in disco(raio - 2):
        p.por(x + dx, y + alto + 1, z + dz, "pale_oak_slab[type=bottom]")
    p.por(x, y + alto + 1, z, "stripped_spruce_log").por(x, y + alto + 2, z, cor + "_slab[type=bottom]")


def meda(p, x, y, z, s=0):
    """Meda de feno: o capim seco do inverno, empilhado em volta de uma estaca."""
    for h, r in enumerate((1.5, 1.5, 1, 0)):
        for dx, dz in disco(r):
            if p.dentro(x + dx, y + h, z + dz):
                p.por(x + dx, y + h, z + dz, FENO)
    p.por(x, y + 4, z, "spruce_fence")


def em_volta(p, semente, cheio=.4, plantas="", y=CHAO + 1):
    """O capim e a flor da estepe onde o lote não pôs nada. Perto da rua só nasce planta baixa, para a casa aparecer."""
    larg, _, fundo = p.tam
    alta = ("tall_grass", "large_fern")
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, semente) < cheio:
                b = sortear(plantas or E.jardim, acaso(x, y, z, semente + 40))
                b = "short_grass" if b in alta and (z < 5 or p.ver(x, y + 1, z) is not None) else b
                canteiro(p, x, z, x, z, y, b, semente, 1.1)


def parado(p, e, x, y, z):
    """No largo do pouso descansa uma carroça de viagem, com a carga amarrada."""
    carrocinha(p, x, y, z)


def galo(p, x, y, z):
    """O galo do telhado, em cima de um bloco inteiro."""
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


def porteira(e, calcada=False):
    """Duas torres redondas de feltro, uma de cada lado da rua, e a trave com o nome entre elas. Dentro delas descansa quem chegou de longe."""
    C, T, c = CHAO, 7, e.cores[0]
    p = chao_da_entrada(e, calcada)
    for cx, porta_, d in ((3, "east", 1), (13, "west", -1)):
        parede_redonda(p, e, cx, T, 2.5, C + 1, 6, None, {2: CORDA, -1: c.faixa})
        p.encher((cx + 2 * d, C + 1, T), (cx + 2 * d, C + 2, T), "air").por(cx + 2 * d, C + 3, T, c.faixa)
        cone(p, e, cx, T, C + 7, 2.5, "medio")
        barra(p, cx, T, C + 7, 2.5, LAJE[c.pano])
        for z, lado in ((T - 3, "north"), (T + 3, "south")):
            pano_de_parede(p, cx, C + 5, z, lado, c.pano, desenhos=("curly_border", "rhombus"))
        p.por(cx - d, C + 1, T - 1, "barrel[facing=up]").por(cx - d, C + 2, T - 1, e.luz)
    p.por(2, C + 1, T, "spruce_stairs[facing=west]").por(2, C + 1, T + 1, "barrel[facing=up]").por(14, C + 1, T, FENO).por(14, C + 1, T + 1, "water_cauldron[level=3]")
    p.encher((6, C + 6, T), (10, C + 6, T + 1), "stripped_spruce_log[axis=x]").encher((7, C + 7, T), (9, C + 7, T + 1), LAJE[c.pano] + "_slab[type=bottom]")
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T + 1, e.luz + "[hanging=true]")
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    carrocinha(p, 2, C + 1, 12, 0), meda(p, 14, C + 1, 2), p.por(13, C + 1, 12, FENO).por(14, C + 1, 12, FENO).por(14, C + 2, 12, FENO)
    em_volta(p, 16, .35)
    return saida_da_entrada(p, e)


def arvore_de_prata(p, e, x, y, z):
    """A fonte da cidade: uma árvore clara de quatro bicas, como a de prata que dava leite no pátio da antiga capital, contada por quem a viu."""
    tanque(p, x, y, z, "polished_diorite")
    p.encher((x, y, z), (x, y + 5, z), "quartz_pillar[axis=y]")
    bola(p, x, y + 5, z, 3.2, 1.9, 3.2, "pale_oak_leaves[persistent=true]", 9, .12)
    for lado, (dx, dz) in PASSO.items():
        p.por(x + dx, y, z + dz, "quartz_stairs[facing=%s,waterlogged=true]" % OPOSTO[lado]).por(x + dx, y + 3, z + dz, "quartz_pillar[axis=%s]" % ("x" if dx else "z"))
        p.por(x + 2 * dx, y + 3, z + 2 * dz, "quartz_stairs[facing=%s,half=top]" % OPOSTO[lado]).encher((x + 2 * dx, y + 1, z + 2 * dz), (x + 2 * dx, y + 2, z + 2 * dz), "light_blue_stained_glass_pane")
        p.por(x + dx + dz, y + 3, z + dz - dx, e.luz + "[hanging=true]").por(x + dx + dz, y + 4, z + dz - dx, "pale_oak_wood")   # folha não segura lampião: ali passa um galho
    p.por(x, y + 6, z, "quartz_pillar[axis=y]").por(x, y + 7, z, "chiseled_quartz_block")
    galo(p, x, y + 8, z)


FEIRA = dict(bodega="mangrove", quitutes="acacia", racao="bamboo", ferraria="dark_oak", raizes="waxed_oxidized_cut_copper", armarinho="warped", olaria="mud_brick", barbearia="cherry", cordel="crimson",
    garimpo="waxed_cut_copper", botequim="mangrove")


def tenda_de_feira(e, oficio):
    """A banca da estepe: um pano branco de cumeeira em quatro varas, com a beira na cor do ofício."""
    p, cor = Peca(5, 5, 4), FEIRA[oficio]
    barracas.mercadoria(p, e, oficio)
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.cerca)
    for x in range(5):
        pano = cor if x in (0, 4) else "smooth_quartz"
        p.por(x, 3, 0, cor + "_slab[type=bottom]").por(x, 3, 3, cor + "_slab[type=bottom]").por(x, 3, 1, pano + "_stairs[facing=south]").por(x, 3, 2, pano + "_stairs[facing=north]")
        p.por(x, 4, 1, pano + "_slab[type=bottom]").por(x, 4, 2, pano + "_slab[type=bottom]")
    p.por(2, 2, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


LEITE = "powder_snow_cauldron[level=3]"                                          # o caldeirão cheio de branco
MERCADORIAS = dict(
    bodega=dict(c1="barrel[facing=up]", t1="smooth_quartz_slab[type=bottom]", c3="spruce_slab[type=top]", t3="=honey_bottle,bowl,honey_bottle", f1=("barrel[facing=north]", "=milk_bucket,bowl,milk_bucket"), f2=(LEITE,),
        f3=("barrel[facing=up]", "birch_slab[type=bottom]"), l=LEITE, r="barrel[facing=up]"),
    quitutes=dict(t1="=galetocraft:buuz,galetocraft:buuz,galetocraft:buuz", t3="=bowl,galetocraft:buuz,bowl", f1=("smoker[facing=north,lit=true]", "=galetocraft:buuz,,galetocraft:buuz"),
        f2=("barrel[facing=up]", "potted_oxeye_daisy"), l="decorated_pot", r="barrel[facing=up]"),
    ferraria=dict(c1="crafting_table", f1=("acacia_door[facing=south,half=lower,hinge=left,open=false]", "acacia_door[facing=south,half=upper,hinge=left,open=false]"), f2=("smithing_table",),
        f3=("grindstone[face=floor,facing=north]",), l="stripped_spruce_log[axis=z]", r="barrel[facing=up]"),
    raizes=dict(t1="potted_oxeye_daisy", t3="potted_cornflower", f3=("barrel[facing=up]", "potted_allium"), l="composter[level=6]", r="moss_block"),
    armarinho=dict(c1="white_wool", c3="orange_wool", t1="light_blue_carpet", t3="white_carpet", f1=("white_wool", "red_wool"), f3=("white_wool", "light_blue_wool"), l="white_wool", r="brown_wool"),
    barbearia=dict(poste=(), t1="potted_cornflower", l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"),
    cordel=dict(c1="note_block", c3="jukebox", f1=("note_block", "=book,paper,book"), f3=("bookshelf", "potted_poppy"), pendura=()),
    botequim=dict(t1="=bowl,bowl,bowl", t3="potted_oxeye_daisy", f1=("barrel[facing=north]", "=bowl,,bowl"), f3=(LEITE,)))


_LISA, _BARRO, _LARANJA = mistura("packed_mud*4|coarse_dirt"), mistura("dirt_path*4|coarse_dirt|packed_mud"), "orange_terracotta"


def _martelo(x, z, d):
    """Praça da cidade: terra batida e, em volta da roda, a grega que se borda na beira do feltro."""
    if not 10 < d < 15.2:
        return _BARRO(x, 0, z)
    volta = math.atan2(z, x) / (2 * math.pi) * 24
    meio, alto = abs(volta - round(volta)), round(volta) % 2
    if abs(d - (13.9 if alto else 11.3)) < .62 or 11.3 <= d <= 13.9 and meio > .5 - 1.1 / d:
        return _LARANJA
    return "white_terracotta"


E = Estilo(
    id="estepe",
    cores=[Cor("orange_terracotta", "acacia_door", "acacia_trapdoor", ("potted_oxeye_daisy", "potted_cornflower", "potted_dandelion"), "orange"),
           Cor("blue_concrete", "warped_door", "warped_trapdoor", ("potted_cornflower", "potted_oxeye_daisy", "potted_allium"), "blue"),
           Cor("green_concrete", "spruce_door", "spruce_trapdoor", ("potted_dandelion", "potted_oxeye_daisy", "potted_fern"), "green"),
           Cor("red_terracotta", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_cornflower", "potted_oxeye_daisy"), "red")],
    parede=FELTRO,
    telha=Telha("pale_oak*4|smooth_quartz*2"),
    cumeeira=Telha("pale_oak"),
    madeira="spruce", esteio="stripped_spruce_log",
    base=mistura("andesite*3|cobblestone*2|tuff"),
    piso=TABUA,
    ladrilho=TABUA,
    muro="calcite", capa="pale_oak",
    rua=mistura("dirt_path*3|coarse_dirt|grass_block"),
    pedra=BATIDO,
    roda=mistura("packed_mud*4|coarse_dirt"), risco=mistura("orange_terracotta*2|packed_mud"),
    aro=mistura("andesite*3|cobblestone|tuff"),
    praca=_martelo,
    jardim="short_grass*4|tall_grass|cornflower*2|oxeye_daisy*2|wildflowers*2|dandelion",
    arbusto="bush*2|fern",
    arvore=lambda p, x, y, z, s: guarda_sol(p, x, y, z, 3.5, 4, s),
    sombra=lambda p, x, y, z, s: guarda_sol(p, x, y, z, 2.5, 3, s),
    alta=meda,
    moita="bush*2|cornflower",
    mato="short_grass*8|cornflower|oxeye_daisy",
    beira="short_grass*8|cornflower*2|oxeye_daisy*2|dandelion|bush",
    mureta="cobblestone*3|andesite*3|stone_bricks",
    sebe="hay_block[axis=x]*2|hay_block[axis=z]",
    pe="andesite_wall",
    guia="andesite*3|cobblestone",
    parado=parado, porteira=porteira, fonte=arvore_de_prata, barraca=tenda_de_feira,
    mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def _fundo_do_ger(p, c, cx, y, cz):
    """O lugar de honra: os baús pintados encostados no fundo, a mesa baixa e as almofadas."""
    bau(p, cx, y, cz + 4, "north")
    p.por(cx - 1, y, cz + 4, "barrel[facing=north]").por(cx + 1, y, cz + 4, "barrel[facing=north]").por(cx - 1, y + 1, cz + 4, c.flores[0]).por(cx + 1, y + 1, cz + 4, c.flores[1])
    pano_de_parede(p, cx, y + 2, cz + 4, "north", c.pano, desenhos=("curly_border", "rhombus"))
    comer_no_chao(p, E, cx, y, cz + 2, "cake", (c.pano, "brown"))


def ger_da_familia(c):
    """O ger de todo dia: uma família, o fogão no meio, as camas dos lados e a carroça descansando atrás."""
    e, C = E, CHAO
    p = Peca(13, 14, 17)
    y, cx, cz = C + 1, 6, 7
    dentro, fora = ger(p, c, cx, cz, 5.5)
    capacho(p, fora[0], y, fora[1], gente=2)
    p.por(6, C, 0, BATIDO).por(6, C, 1, BATIDO).por(5, C, 0, BATIDO)
    # dentro
    _fundo_do_ger(p, c, cx, y, cz)
    cama(p, cx - 4, y, cz, "south", c.pano), cama(p, cx + 4, y, cz, "south", "white")
    p.por(cx - 3, y, cz - 3, "loom[facing=south]").por(cx - 4, y, cz - 2, "note_block").por(cx + 3, y, cz - 3, "water_cauldron[level=3]").por(cx + 4, y, cz - 2, "barrel[facing=up]").por(cx + 4, y + 1, cz - 2, c.flores[2])
    p.por(cx - 3, y, cz + 3, "decorated_pot").por(cx + 3, y, cz + 3, "crafting_table")
    tapete(p, [q for q in dentro if q[1] > cz - 2], cx, y, cz, c.pano, 3.3)
    # fora
    lenha(p, 0, 0, 2, 0, y, 2, "spruce_log")
    p.por(11, y, 1, "barrel[facing=up]").por(12, y, 1, "barrel[facing=up]").por(12, y + 1, 1, "barrel[facing=up]")
    cercado(p, e, 0, 13, 6, 16, y, [(6, 14, "east")])
    p.por(1, y, 15, FENO).por(2, y, 15, FENO).por(1, y + 1, 15, FENO).por(3, y, 15, "water_cauldron[level=3]")
    carrocinha(p, 10, y, 15, 2)
    em_volta(p, 3, .45)
    p.marcar("ponto", 5, y, 0)
    return p.fechar()


def ger_duplo(c):
    """Dois gers ligados por um corredor de feltro: na frente a cozinha, com o queijo secando ao sol; atrás, o quarto."""
    e, C = E, CHAO
    p = Peca(17, 14, 20)
    y = C + 1
    quarto, _ = ger(p, c, 5, 13, 4.5)
    cozinha, fora = ger(p, c, 12, 5, 3.5)
    # o corredor, que sai do fundo da cozinha e vira para o quarto
    for x0, z0, x1, z1 in ((11, 8, 13, 14), (9, 12, 13, 14)):
        p.encher((x0, 0, z0), (x1, C - 1, z1), e.base)
    for x, z in [(12, k) for k in range(8, 14)] + [(k, 13) for k in range(9, 13)]:
        p.por(x, C, z, TABUA).encher((x, y, z), (x, y + 1, z), "air")
    feito = {(12, k) for k in range(8, 14)} | {(k, 13) for k in range(9, 13)}
    for x, z in feito:
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                q = x + a, z + b
                if q not in feito and math.hypot(q[0] - 5, q[1] - 13) > 4.6 and math.hypot(q[0] - 12, q[1] - 5) > 3.6:
                    p.por(q[0], C, q[1], e.base).encher((q[0], y, q[1]), (q[0], y + 1, q[1]), FELTRO)
                if math.hypot(q[0] - 5, q[1] - 13) > 5.5 and math.hypot(q[0] - 12, q[1] - 5) > 4.5:
                    p.por(q[0], y + 2, q[1], "pale_oak_slab[type=bottom]" if q not in feito else "smooth_quartz_slab[type=top]")
    p.por(12, y + 2, 9, "pale_oak_slab[type=bottom]")
    capacho(p, fora[0], y, fora[1], gente=2)
    p.encher((12, C, 0), (12, C, 1), BATIDO).encher((3, C, 0), (4, C, 7), BATIDO)
    # a cozinha e o quarto
    p.por(10, y, 6, "barrel[facing=up]").por(10, y + 1, 6, c.flores[0]).por(14, y, 5, "water_cauldron[level=3]").por(14, y, 4, "crafting_table").por(11, y, 7, "composter[level=3]").por(13, y, 7, "barrel[facing=up]").por(13, y + 1, 7, c.flores[1])
    cama(p, 2, y, 13, "south", c.pano), cama(p, 3, y, 15, "south", "white")
    bau(p, 5, y, 16, "north")
    p.por(4, y, 16, "barrel[facing=north]").por(6, y, 16, "loom[facing=north]").por(4, y + 1, 16, c.flores[2]).por(8, y, 15, "decorated_pot").por(2, y, 11, "note_block").por(7, y, 16, "barrel[facing=up]")
    comer_no_chao(p, e, 5, y, 10, c.flores[0], (c.pano, "brown"))
    pano_de_parede(p, 5, y + 2, 16, "north", c.pano, desenhos=("curly_border", "rhombus"))
    tapete(p, quarto, 5, y, 13, c.pano, 2.9), tapete(p, cozinha, 12, y, 5, c.pano, 1.9)
    # o queijo no sol, num tabuleiro de ripas
    for x in (2, 6):
        for z in (3, 5):
            p.por(x, y, z, "spruce_fence")
    p.encher((2, y + 1, 3), (6, y + 1, 5), "spruce_slab[type=bottom]")
    for x in range(2, 7):
        for z in range(3, 6):
            if acaso(x, 0, z, 9) < .75:
                p.por(x, y + 1, z, "smooth_quartz_slab[type=bottom]" if (x + z) % 2 else "birch_slab[type=bottom]")
    banco(p, 8, y, 6, "west", e.madeira)
    lenha(p, 14, 10, 15, 10, y, 2, "spruce_log"), lenha(p, 14, 12, 16, 12, y, 1, "spruce_log")
    p.por(1, y, 19, "barrel[facing=up]").por(2, y, 19, "barrel[facing=up]").por(1, y + 1, 19, "barrel[facing=up]")
    lampiao(p, e, 9, y, 1)
    carrocinha(p, 13, y, 17, 0)
    em_volta(p, 4, .4)
    p.marcar("ponto", 12, y, 0).marcar("ponto", 3, y, 2)
    return p.fechar()


def casa_de_inverno(c):
    """A casa baixa do acampamento de inverno: tora, capim em cima do telhado, curral de pedra contra o vento e uma horta."""
    e, C = E, CHAO
    p = Peca(13, 14, 19)
    F = C + 1
    toras = lambda x, yy, z: "stripped_spruce_log[axis=%s]" % ("x" if z in (4, 11) else "z")
    alicerce(p, e, 1, 4, 11, 11)
    p.encher((1, F, 4), (11, F, 11), e.base).encher((2, F, 5), (10, F, 10), TABUA)
    p.encher((2, F + 1, 5), (10, F + 3, 10), "air").paredes((1, F + 1, 4), (11, F + 3, 11), toras)
    for x in (1, 11):
        for z in (4, 11):
            p.encher((x, F + 1, z), (x, F + 3, z), "spruce_log")
    p.paredes((1, F + 3, 4), (11, F + 3, 11), c.faixa)
    for x in range(13):                                                         # telhado de terra: um degrau de capim a cada dois passos, com forro de tábua
        p.por(x, F + 3, 2, "spruce_slab[type=top]").por(x, F + 4, 3, "spruce_slab[type=bottom]").por(x, F + 4, 12, "spruce_slab[type=bottom]")
        for z in range(4, 12):
            h = F + 4 + (min(z - 4, 11 - z) + 1) // 2
            if x in (0, 12):
                p.por(x, h, z, "stripped_spruce_log[axis=z]")
                continue
            p.por(x, h, z, "grass_block")
            for yy in range(F + 4, h):
                p.por(x, yy, z, "stripped_spruce_log[axis=z]" if x in (1, 11) else "spruce_slab[type=top]" if yy == h - 1 else "air")
            if acaso(x, 0, z, 31) < .5:
                p.por(x, h + 1, z, sortear("short_grass*5|oxeye_daisy|cornflower|dandelion", acaso(x, 1, z, 31)))
    porta(p, 6, F + 1, 4, "north", c.porta)
    capacho(p, 6, F + 1, 3, gente=2)
    p.encher((4, F, 3), (8, F, 3), TABUA).encher((4, 0, 3), (8, C, 3), e.base).encher((5, F, 2), (7, F, 2), "cobblestone_stairs[facing=south]").encher((6, C, 0), (6, C, 1), BATIDO)
    janela(p, e, c, 3, F + 2, 4, "north")
    janela(p, e, c, 9, F + 2, 4, "north", k=1)
    janela(p, e, c, 11, F + 2, 8, "east", k=2)
    porta(p, 4, F + 1, 11, "south", c.porta)
    p.por(4, F, 12, "cobblestone_stairs[facing=north]")
    chamine(p, e, 9, 10, F + 1, F + 7, "cobblestone")
    # dentro
    mobiliar(p, e, c, (2, 5, 10, 10), F + 1, [(6, 5), (4, 10)], 2, "madeira")
    viga(p, e, 2, 10, F + 4, 7, 6), viga(p, e, 2, 10, F + 4, 8)
    # curral de pedra e horta
    muro = mistura("cobblestone_wall*3|andesite_wall|mossy_cobblestone_wall")
    for x in range(6, 13):
        for z in range(13, 19):
            if (x in (6, 12) or z in (13, 18)) and (x, z) != (6, 15):
                p.por(x, C + 1, z, muro)
    p.por(11, C + 1, 17, FENO).por(10, C + 1, 17, FENO).por(11, C + 2, 17, FENO).por(11, C + 1, 16, FENO).por(8, C + 1, 17, "water_cauldron[level=3]")
    roca(p, 0, 15, 4, 17, C, ("carrots[age=7]", "potatoes[age=7]", None, "beetroots[age=3]", "carrots[age=5]"), agua=2)
    cantaria(p, 2, C + 1, 13, "stone_bricks", "cobblestone", 2)
    lenha(p, 0, 5, 0, 8, C + 1, 2, "spruce_log", "z")
    banco(p, 10, C + 1, 3, "north", e.madeira)
    em_volta(p, 5, .4)
    p.marcar("ponto", 6, C + 1, 0).marcar("quintal", 4, C + 1, 14).marcar("porta", 4, F + 1, 12, "south")
    return p.fechar()


def toldo_de_pano(p, x0, z0, x1, z1, y, cor, postes, poste="spruce_fence", chao=CHAO):
    """Tenda de pano branco sem parede, com a barra pintada: a cumeeira corre em x e os postes ficam na beira."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            d = min(z - z0, z1 - z)
            p.por(x, y + d // 2, z, "%s_slab[type=%s]" % (LAJE[cor] if x in (x0, x1) or not d else "smooth_quartz", "top" if d % 2 else "bottom"))
    for x in postes:
        for z in (z0, z1):
            p.encher((x, chao + 1, z), (x, y - 1, z), poste)


def roda_de_carroca(p, x, y, z, grande=True):
    """Uma roda em pé, no plano de x, de cinco blocos ou de três: aro escuro, raios e o cubo no meio."""
    p.por(x, y, z, "stripped_spruce_log[axis=z]")
    if grande:
        beira = aro(2.5)
        for dx, dy in disco(2.5) - {(0, 0)}:
            p.por(x + dx, y + dy, z, "stripped_dark_oak_wood" if (dx, dy) in beira else "oak_trapdoor[facing=north,open=true]")
        return
    for d in (-1, 1):
        p.por(x + d, y, z, "stripped_dark_oak_wood").por(x, y + d, z, "stripped_dark_oak_wood")
        for h, half in ((1, "bottom"), (-1, "top")):                            # o canto cortado arredonda a roda
            p.por(x + d, y + h, z, "dark_oak_stairs[facing=%s,half=%s]" % ("east" if d < 0 else "west", half))


def rolo_de_feltro(p, x, y, z0, z1, eixo="z"):
    """O feltro enrolado no pau de rolar, de três blocos de grossura. (x, y) é o meio dele."""
    p.encher((x, y, z0 - 1), (x, y, z1 + 1), "stripped_spruce_log[axis=%s]" % eixo)
    for dx, dy in disco(1.5):
        if dx or dy:
            for z in range(z0, z1 + 1):
                p.por(x + dx, y + dy, z, "white_wool" if dx and dy else "mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]")


def tenda_de_oficio(c):
    """Quem tem ofício trabalha na sombra: um toldo branco de barra pintada, as ferramentas à mão e o ger pequeno atrás."""
    e, C, k = E, CHAO, E.cores.index(c)
    p = Peca(13, 14, 18)
    y = C + 1
    dentro, fora = ger(p, c, 6, 13, 3.5)
    toldo_de_pano(p, 1, 1, 11, 7, C + 4, c.pano, (1, 6, 11))
    p.limpar((6, y, 1), (6, y + 1, 1))
    for x in range(1, 12):
        for z in range(1, 9):
            p.por(x, C, z, BATIDO)
    p.por(6, C, 0, BATIDO).por(6, y + 2, 1, "spruce_fence")
    capacho(p, fora[0], y, fora[1], gente=2)
    # o trabalho do dia, um para cada cor
    p.encher((2, y, 4), (4, y, 4), "spruce_slab[type=top]")
    if k == 0:                                                                  # marceneiro: a porta pintada e a grade da parede do ger
        p.por(2, y + 1, 4, "acacia_trapdoor[half=bottom,open=false,facing=north]").por(3, y + 1, 4, "flower_pot").por(4, y, 5, "crafting_table").por(2, y, 6, "fletching_table")
        for x in (8, 9, 10):
            p.por(x, y, 5, "spruce_fence").por(x, y + 1, 5, "acacia_trapdoor[facing=north,open=true]")
        p.por(10, y, 3, "stripped_acacia_log[axis=x]").por(9, y, 3, "stripped_acacia_log[axis=x]")
    elif k == 1:                                                                # feltreira
        p.por(2, y + 1, 4, "white_carpet").por(4, y + 1, 4, "light_blue_carpet").por(2, y, 6, "loom[facing=north]").por(3, y, 6, "loom[facing=north]")
        p.por(9, y, 5, "white_wool").por(10, y, 5, "blue_wool").por(10, y + 1, 5, "white_wool").por(10, y, 4, "light_blue_wool").por(9, y, 3, "water_cauldron[level=3]")
    elif k == 2:                                                                # ervas da estepe, secando na sombra
        p.por(2, y + 1, 4, "potted_fern").por(4, y + 1, 4, "potted_oxeye_daisy").por(2, y, 6, "barrel[facing=up]").por(3, y, 6, "composter[level=6]").por(2, y + 1, 6, "potted_allium")
        p.por(9, y, 5, "moss_block").por(10, y, 5, "moss_block").por(9, y + 1, 5, "fern").por(10, y + 1, 5, "cornflower").por(10, y, 3, "water_cauldron[level=2]")
    else:                                                                       # ferreiro: aros de roda e panelas
        p.por(2, y, 6, "blast_furnace[facing=north,lit=true]").por(3, y, 6, "smithing_table").por(4, y + 1, 4, "flower_pot").por(9, y, 5, "grindstone[face=floor,facing=north]").por(10, y, 5, "water_cauldron[level=3]")
        p.por(10, y, 3, "barrel[facing=up]").por(9, y, 3, "stonecutter[facing=north]")
    banco(p, 8, y, 7, "north", e.madeira)
    p.por(3, C + 4, 4, "air").por(3, C + 4, 4, e.luz + "[hanging=true]").por(9, C + 4, 4, e.luz + "[hanging=true]")
    # dentro e em volta
    cama(p, 4, y, 13, "south", c.pano), cama(p, 8, y, 13, "south", "white")
    bau(p, 6, y, 15, "north")
    p.por(5, y, 15, c.flores[0]).por(7, y, 15, "barrel[facing=up]").por(5, y, 11, "barrel[facing=up]").por(5, y + 1, 11, c.flores[1])
    lenha(p, 0, 11, 0, 14, y, 2, "spruce_log", "z")
    p.por(12, y, 11, "barrel[facing=up]").por(12, y, 12, "barrel[facing=up]").por(12, y + 1, 12, "barrel[facing=up]").por(11, y, 17, "decorated_pot").por(1, y, 17, "water_cauldron[level=3]")
    lampiao(p, e, 0, y, 0)
    em_volta(p, 6, .4)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 6, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def ger_da_musica(c):
    """O ger mais largo da cidade, onde se canta comprido e se toca rabeca: fogo no meio, almofadas em volta e um tablado no fundo."""
    e, C = E, CHAO
    p = Peca(17, 18, 18)
    y, cx, cz = C + 1, 8, 9
    dentro, fora = ger(p, c, cx, cz, 7.5, alto=4)
    capacho(p, fora[0], y, fora[1], gente=2)
    p.encher((7, C, 0), (9, C, 1), BATIDO).por(8, y, 1, "galetocraft:capacho[facing=north]", dict(gente=2, porta=0))
    # o tablado, com quem toca
    for x, z in dentro:
        if z >= cz + 4:
            p.por(x, y, z, "spruce_slab[type=bottom]")
    p.por(8, y, 14, "jukebox").por(6, y, 14, "note_block").por(10, y, 14, "note_block").por(5, y, 14, "bookshelf").por(5, y + 1, 14, c.flores[0]).por(11, y, 14, "bookshelf").por(11, y + 1, 14, c.flores[1])
    for x, cor in ((6, "white"), (8, c.pano), (10, "white")):
        pano_de_parede(p, x, y + 3, 15, "north", cor, "white" if cor != "white" else c.pano, ("curly_border", "rhombus"))
    # a roda de almofadas em volta do fogo
    for x, z in dentro:
        d = math.hypot(x - cx, z - cz)
        if z < cz + 4 and d < 4.7:
            p.por(x, y, z, "%s_carpet" % (c.pano if d > 3.7 else "white" if d > 2.6 else "brown"))
    for x, z, lado in ((4, 8, "east"), (4, 10, "east"), (12, 8, "west"), (12, 10, "west"), (6, 12, "north"), (10, 12, "north")):
        assento(p, x, y, z, lado, e.madeira)
    # chá na entrada, cama de quem cuida da casa
    p.por(3, y, 6, "barrel[facing=up]").por(3, y + 1, 6, c.flores[2]).por(4, y, 5, "water_cauldron[level=3]").por(5, y, 4, "crafting_table")
    cama(p, 13, y, 7, "north", c.pano)
    bau(p, 12, y, 5, "south")
    p.por(11, y, 4, "barrel[facing=south]").por(2, y, 9, "decorated_pot").por(14, y, 9, "decorated_pot").por(2, y, 10, "bookshelf").por(14, y, 10, "bookshelf")
    # fora
    for x, z in ((1, 2), (15, 2)):
        lampiao(p, e, x, y, z)
    p.por(0, y, 16, FENO).por(1, y, 17, FENO).por(0, y, 17, FENO).por(0, y + 1, 17, FENO).por(16, y, 17, "barrel[facing=up]").por(15, y, 17, "barrel[facing=up]").por(16, y + 1, 17, "barrel[facing=up]").por(16, y, 16, "water_cauldron[level=3]")
    em_volta(p, 7, .5)
    p.marcar("ponto", 8, y, 0).marcar("ponto", 13, y, 1)
    return p.fechar()


def patio_do_feltro(c):
    """O pátio das feltreiras: a lã batida vira um tapete, o rolo passa por cima e quem o puxa é um galeto. Dois gers dormem no fundo."""
    e, C = E, CHAO
    p = Peca(19, 14, 17)
    y, volta = C + 1, E.cores.index(c)
    for x in range(19):
        for z in range(8):
            p.por(x, C, z, BATIDO)
    for i, cx in enumerate((4, 14)):
        k = E.cores[(volta + i) % 4]
        dentro, fora = ger(p, k, cx, 12, 3.5)
        capacho(p, fora[0], y, fora[1], gente=1 + i, porta=i)
        cama(p, cx - 2, y, 12, "south", k.pano)
        if i:
            cama(p, cx + 2, y, 12, "south", "white")
        else:
            p.por(cx + 2, y, 12, "loom[facing=west]").por(cx + 2, y, 13, k.pano + "_wool")
        bau(p, cx, y, 14, "north")
        p.por(cx - 1, y, 14, "barrel[facing=up]").por(cx - 1, y + 1, 14, k.flores[0]).por(cx + 1, y, 10, "crafting_table")
        tapete(p, dentro, cx, y, 12, k.pano, 2.9)
    # o tapete no chão, meio enrolado
    for z, linha in enumerate(("ccccccccc", "cwwwcwwwc", "cwccwccwc", "cwwwcwwwc", "ccccccccc")):
        for x, q in enumerate(linha):
            p.por(3 + x, y, 2 + z, "%s_carpet" % (c.pano if q == "c" else "white"))
    rolo_de_feltro(p, 13, y + 1, 2, 6)
    for z in (1, 7):
        p.encher((14, y, z), (16, y, z), "spruce_fence")
    p.encher((16, y, 2), (16, y, 6), "spruce_fence").por(16, y, 4, "air").por(17, y, 2, FENO).por(17, y, 6, "water_cauldron[level=3]")
    # lã em pilhas e as tinas de tingir
    p.por(0, y, 2, "white_wool").por(0, y, 3, "white_wool").por(0, y + 1, 2, "white_wool").por(0, y, 4, c.pano + "_wool").por(0, y, 6, "water_cauldron[level=3]").por(0, y, 7, "water_cauldron[level=2]")
    p.por(9, y, 9, "barrel[facing=up]").por(9, y, 10, "barrel[facing=up]").por(9, y + 1, 10, "barrel[facing=up]").por(9, y, 12, "loom[facing=north]")
    varal(p, e, 7, y, 1, 5, ("white", c.pano, "white"))
    lampiao(p, e, 1, y, 0), lampiao(p, e, 17, y, 0)
    banco(p, 2, y, 7, "north", e.madeira), banco(p, 9, y, 8, "north", e.madeira)
    em_volta(p, 8, .4)
    p.marcar("ponto", 9, y, 7).marcar("ponto", 4, y, 7).marcar("ponto", 12, y, 7)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o ger gigante na carroça
def ger_na_carroca(c):
    """Uma casa inteira que viaja: o estrado sobre seis rodas, o ger da vila em cima e, na frente, os varais à espera de doze galetos."""
    e, C = E, CHAO
    p = Peca(21, 28, 19)
    P, y, cx, cz = C + 4, C + 5, 12, 11                                         # o estrado e a altura dos pés em cima dele
    escuro, tabua = "dark_oak_planks", mistura("spruce_planks*3|stripped_spruce_wood")
    # estrado: vigas embaixo, tábua em cima
    p.encher((4, P, 6), (20, P, 16), tabua).encher((10, P, 5), (14, P, 5), tabua)
    for x in range(4, 21):
        for z in (6, 16):
            p.por(x, P, z, "stripped_dark_oak_log[axis=x]")
    for x in (6, 12, 18):
        p.encher((x, C + 3, 5), (x, C + 3, 17), "stripped_dark_oak_log[axis=z]")
    for z in (8, 14):
        for x in range(4, 21):
            if x not in (6, 12, 18):
                p.por(x, C + 3, z, "dark_oak_slab[type=top]")
    for x in (6, 12, 18):
        for z in (5, 17):
            if (x, z) != (12, 5):
                roda_de_carroca(p, x, C + 3, z)
    p.por(12, C + 3, 5, "air")
    # escada larga da frente, com corrimão
    escadaria(p, 12, C + 1, 1, "south", 3, 4, "spruce", "spruce_planks", "spruce_fence")
    # varais e a canga, no chão do lado da frente da carroça
    for z in (8, 14):
        for x, h in ((3, 3), (2, 2)):
            p.por(x, C + h, z, "spruce_stairs[facing=east]").por(x, C + h - 1, z, "spruce_stairs[facing=west,half=top]")
        p.por(1, C + 1, z, "stripped_spruce_log[axis=x]")
    p.encher((0, C + 1, 7), (0, C + 1, 15), "stripped_dark_oak_log[axis=z]")
    for z in (9, 11, 13):
        p.por(0, C + 2, z, "spruce_fence")
    for x, z in ((1, 10), (2, 11), (1, 12)):
        p.por(x, C + 1, z, FENO if x == 1 else "water_cauldron[level=3]")
    # o ger
    dentro, _ = ger(p, c, cx, cz, 5.5, y=y, alto=4, jeito="bttete", base=False)
    for a, b in ((-4, -4), (4, -4), (-4, 4), (4, 4)):                           # as cordas que prendem o feltro no estrado
        p.por(cx + a, y, cz + b, "spruce_fence")
    # atrás do ger, o mastro que se vê de longe, com o galo na ponta e os panos nas cores da casa
    M = 19
    p.encher((M, y, cz), (M, y + 8, cz), "stripped_spruce_log[axis=y]").encher((M, y + 9, cz), (M, y + 13, cz), "spruce_fence").por(M, y + 14, cz, "stripped_spruce_log[axis=y]")
    galo(p, M, y + 15, cz)
    for lado, (dx, dz) in PASSO.items():
        pano_de_parede(p, M + dx, y + 8, cz + dz, lado, c.pano if dz else "white", desenhos=("curly_border", "rhombus"))
    # dentro: a sala de quem chega
    _fundo_do_ger(p, c, cx, y, cz)
    p.limpar((cx, y, cz + 4), (cx, y, cz + 4)).por(cx, y, cz + 4, "lectern[facing=north]")
    for x, z, lado in ((cx - 4, cz - 1, "east"), (cx - 4, cz + 1, "east"), (cx + 4, cz - 1, "west"), (cx + 4, cz + 1, "west")):
        assento(p, x, y, z, lado, e.madeira)
    p.por(cx - 4, y, cz, "cartography_table").por(cx + 4, y, cz, "bookshelf").por(cx + 4, y + 1, cz, c.flores[0])
    tapete(p, dentro, cx, y, cz, c.pano, 3.3)
    # a carga embaixo do estrado
    for x, z, b in ((8, 8, "barrel[facing=up]"), (9, 8, "barrel[facing=up]"), (8, 9, "barrel[facing=north]"), (15, 13, FENO), (16, 13, FENO), (15, 14, FENO), (9, 14, "decorated_pot")):
        p.por(x, C + 1, z, b)
    p.por(8, C + 2, 8, "barrel[facing=up]").por(15, C + 2, 13, FENO)
    for x in (9, 15):
        p.por(x, C + 3, 6, "lantern[hanging=true]")
    # terreiro em volta
    p.encher((10, C, 0), (14, C, 4), BATIDO)
    for x in range(21):
        for z in range(19):
            if p.ver(x, C, z) is None and acaso(x, 0, z, 8) < .35 and 4 < z < 18:
                p.por(x, C, z, BATIDO)
    ladrilho(p, 7, C, 2)
    em_volta(p, 9, .4)
    lampiao(p, e, 9, C + 1, 1), lampiao(p, e, 15, C + 1, 1)
    p.marcar("ponto", 7, C + 1, 1).marcar("ponto", 11, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_dos_galetos(c):
    """O canto dos galetos da terra: um redondo de chão batido, feno em meia-lua contra o vento e o poleiro na sombra do feltro."""
    e, C = E, CHAO
    p = Peca(15, 13, 15)
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if d < 6.4:
                p.por(x, C, z, e.roda if d < 4.6 or acaso(x, 0, z, 3) < .6 else "coarse_dirt")
            if 6.2 <= d < 7.2:
                if z > 8 or x < 3 and z > 4:
                    p.por(x, C + 1, z, FENO)
                    if z > 10 and acaso(x, 1, z, 4) < .8:
                        p.por(x, C + 2, z, FENO)
                elif abs(x - 7) > 1:
                    p.por(x, C + 1, z, e.cerca)
    p.encher((7, C, 0), (7, C, 1), BATIDO)
    # a sombra: quatro postes e um chapéu de feltro em cima do poleiro
    for x in (8, 12):
        for z in (7, 11):
            p.encher((x, C + 1, z), (x, C + 3, z), e.cerca)
    cone(p, e, 10, 9, C + 4, 2.5, "baixo", aba=.6)
    poleiro(p, e, 10, C + 1, 10, "north", 2)
    p.por(11, C + 1, 10, FENO).por(9, C + 1, 10, FENO)
    p.encher((3, C + 1, 10), (5, C + 1, 10), "water_cauldron[level=3]")
    p.por(4, C + 1, 5, "barrel[facing=up]").por(3, C + 1, 6, "composter[level=5]")
    banco(p, 4, C + 1, 7, "east", e.madeira)
    lampiao(p, e, 10, C + 1, 3)
    em_volta(p, 11, .4)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 4).marcar("ponto", 6, C + 1, 8)
    return p.fechar()


def campo_de_flor(c):
    """Um pedaço da estepe em flor, com o caminho torto de quem veio colher e uma sombra de feltro com bancos."""
    e, C = E, CHAO
    p = Peca(15, 12, 15)
    trilha = lambda z: 7 + round(2.2 * math.sin(z / 14 * math.pi * 1.5))
    for z in range(15):
        for x in (trilha(z), trilha(z) + 1):
            p.por(x, C, z, BATIDO)
    guarda_sol(p, 4, C + 1, 9, 2.5, 3, 1)
    for x, z, lado in ((3, 9, "west"), (5, 9, "east"), (4, 8, "north"), (4, 10, "south")):
        banco(p, x, C + 1, z, lado, e.madeira)
    manchas = (("cornflower", 2.5, 3, 3.2), ("oxeye_daisy", 11.5, 3, 3), ("dandelion", 12, 9, 3), ("allium", 10.5, 13, 2.6), ("poppy", 3, 13.5, 2.6))
    for x in range(15):
        for z in range(15):
            flor, d = min(((f, math.hypot(x - a, z - b) / r) for f, a, b, r in manchas), key=lambda t: t[1])
            q = acaso(x, 0, z, 12)
            if p.ver(x, C + 1, z) is None and p.ver(x, C, z) is None and q < (.85 if d < 1 else .45):
                p.por(x, C, z, "grass_block").por(x, C + 1, z, flor if d < 1 else "short_grass")
    p.por(1, C + 1, 7, "barrel[facing=up]").por(1, C + 2, 7, "potted_cornflower").por(13, C + 1, 6, "composter[level=6]")
    lampiao(p, e, 10, C + 1, 6)
    ladrilho(p, trilha(1), C, 1)
    p.marcar("ponto", trilha(4), C + 1, 4).marcar("ponto", trilha(11), C + 1, 11)
    return p.fechar()


def campo_de_jogos(c):
    """Onde a criançada brinca: a roda de força de um lado e, do outro, a pista de pular vara, com a largada pintada."""
    e, C = E, CHAO
    p = Peca(15, 12, 15)
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 4.5, z - 8)
            if d < 4.2:
                p.por(x, C, z, "calcite" if d > 3.4 else e.roda)
    for z in range(1, 15):                                                      # a pista
        for x in (10, 11, 12):
            p.por(x, C, z, ("white_concrete" if (x + z) % 2 else "black_concrete") if z in (2, 13) else BATIDO)
    for z in (5, 8, 11):
        p.por(9, C + 1, z, "spruce_fence").por(13, C + 1, z, "spruce_fence")
        for x in (10, 11, 12):
            p.por(x, C + 1, z, "spruce_trapdoor[facing=north,half=bottom,open=false]")
    for x in (9, 13):                                                           # o arco da largada, com bandeirolas
        p.encher((x, C + 1, 2), (x, C + 4, 2), "spruce_fence")
    p.encher((9, C + 5, 2), (13, C + 5, 2), "spruce_slab[type=bottom]")
    for i, x in enumerate((10, 11, 12)):
        p.por(x, C + 4, 2, "spruce_fence").por(x, C + 4, 1, "%s_wall_banner[facing=north]" % ("white" if i % 2 else c.pano))
    for x, z in ((1, 13), (2, 14), (3, 14), (4, 14), (5, 14)):
        p.por(x, C + 1, z, FENO)
    for x, lado in ((3, "south"), (5, "south"), (6, "south")):
        banco(p, x, C + 1, 3, lado, e.madeira)
    p.por(7, C + 1, 13, "barrel[facing=up]").por(0, C + 1, 4, "water_cauldron[level=3]").por(8, C + 1, 14, "target")
    p.encher((4, C, 0), (4, C, 2), BATIDO)
    lampiao(p, e, 8, C + 1, 3)
    em_volta(p, 13, .35)
    ladrilho(p, 4, C, 1)
    p.marcar("ponto", 4, C + 1, 6).marcar("ponto", 6, C + 1, 9)
    return p.fechar()


def cura_do_leite_quente(c):
    """O ger de quem cura com leite quente, erva e conversa. Ela atende na sombra do toldo da porta."""
    e, C = E, CHAO
    p = Peca(13, 14, 16)
    y = C + 1
    dentro, fora = ger(p, c, 6, 9, 4.5)
    toldo_de_pano(p, 1, 0, 11, 3, C + 4, c.pano, (1, 11))
    p.encher((2, C, 0), (10, C, 4), TABUA)
    capacho(p, fora[0], y, fora[1], gente=0)                                    # quem mora aqui é ela, e a banca já a chama
    banca(p, "benzedeira", 3, y, 2)
    p.por(2, y, 2, "spruce_slab[type=top]").por(2, y + 1, 2, "potted_oxeye_daisy").por(4, y, 2, "spruce_slab[type=top]").por(4, y + 1, 2, "potted_fern")
    banco(p, 9, y, 2, "north", e.madeira), banco(p, 10, y, 2, "north", e.madeira)
    p.por(6, C + 3, 2, e.luz + "[hanging=true]")
    # dentro: cama, baú, as ervas e o caldeirão de leite
    cama(p, 3, y, 9, "south", "white")
    bau(p, 6, y, 12, "north")
    p.por(5, y, 12, "barrel[facing=north]").por(5, y + 1, 12, "potted_allium").por(7, y, 12, "bookshelf").por(7, y + 1, 12, "potted_fern").por(9, y, 9, "water_cauldron[level=3]").por(9, y, 8, "barrel[facing=up]").por(9, y + 1, 8, "potted_oxeye_daisy")
    p.por(9, y, 10, "crafting_table").por(4, y, 11, "decorated_pot").por(8, y, 11, "decorated_pot").por(3, y, 7, "bookshelf")
    pano_de_parede(p, 6, y + 2, 12, "north", "white", c.pano, ("curly_border", "flower"))
    em_volta(p, 14, .6, "fern*3|allium*2|azure_bluet|oxeye_daisy*2|cornflower|short_grass*2")
    lenha(p, 11, 15, 12, 15, y, 1, "spruce_log")
    p.por(0, y, 0, "barrel[facing=up]").por(12, y, 0, "decorated_pot")
    p.marcar("ponto", 6, y, 1)
    return p.fechar()


def ger_subindo(c):
    """A pracinha do mutirão: um ger novo, metade ainda na grade de madeira, metade já coberta de feltro, e lugar para sentar e dar palpite."""
    e, C = E, CHAO
    p = Peca(17, 16, 17)
    y, cx, cz, r = C + 1, 8, 9, 5.5
    pronto = Peca(17, 16, 17)
    ger(pronto, c, cx, cz, r, fogao=False, luzes=False)
    pronto.fechar()
    for (x, yy, z), v in pronto.b.items():                                      # do lado do sul, o feltro; do lado do norte, só os paus
        d, raio = math.atan2(z - cz, x - cx) / math.pi * 4, math.hypot(x - cx, z - cz)
        costela = abs(d - round(d)) * raio < .5 or raio < 1.8
        if z > cz + (1 if yy < y + 3 else 0) or yy <= C or v[0].endswith("_door") or yy >= y + 3 and costela and v[0] != "minecraft:air":
            p.b[x, yy, z] = v if z > cz or yy <= C or not v[0].endswith(("_slab", "_planks", "quartz")) else (v[0].replace("pale_oak", "spruce").replace("smooth_quartz", "spruce_planks" if v[0].endswith("quartz") else "spruce").replace("spruce_planks_slab", "spruce_slab"), *v[1:])
    for x, z in aro(r):
        if z <= 1 and (abs(x) > 1 or z > 0):
            p.encher((cx + x, y, cz + z), (cx + x, y + 1, cz + z), "spruce_fence").por(cx + x, y + 2, cz + z, c.faixa)
            servico(p, "obra", cx + x, y, cz + z)
    # o que falta montar: rolo de feltro, varas e o andaime
    p.encher((cx - 5, y, 2), (cx - 5, y + 1, 2), "scaffolding[distance=0,bottom=false]").encher((13, y, 3), (15, y, 3), "stripped_spruce_log[axis=x]").encher((13, y, 2), (14, y, 2), "stripped_spruce_log[axis=x]").por(14, y + 1, 3, "stripped_spruce_log[axis=x]")
    p.por(1, y, 3, "white_wool").por(1, y, 4, "white_wool").por(1, y + 1, 4, "white_wool").por(2, y, 13, "crafting_table")
    for x, z, lado in ((0, 8, "east"), (0, 9, "east"), (0, 10, "east"), (16, 8, "west"), (16, 9, "west"), (16, 10, "west"), (6, 16, "north"), (8, 16, "north"), (10, 16, "north")):
        banco(p, x, y, z, lado, e.madeira)
    for x, z in ((1, 1), (15, 1), (1, 15), (15, 15)):
        lampiao(p, e, x, y, z)
    p.encher((7, C, 0), (9, C, 3), BATIDO)
    em_volta(p, 15, .4)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 2).marcar("ponto", 6, y, 9).marcar("ponto", 10, y, 10)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def ger_pequeno(c):
    """O ger que se levanta numa manhã: fogão no meio, cama de um lado, mesa do outro."""
    e, y = E, CHAO + 1
    p = Peca(9, 13, 9)
    ger(p, c, 4, 4, 3.5, luzes=False)
    cama(p, 2, y, 4, "south", c.pano)
    p.por(6, y, 4, "crafting_table").por(6, y, 5, "barrel[facing=up]").por(4, y, 6, "decorated_pot").por(3, y, 6, c.pano + "_carpet").por(5, y, 6, "white_carpet").por(4, y, 3, "white_carpet")
    for dx, dz in PASSO.values():                                               # a grade da coroa desce, para o lampião ter onde se pendurar
        p.por(4 + dx, y + 4, 4 + dz, "acacia_trapdoor[half=bottom,open=false,facing=north]")
    p.por(5, y + 3, 4, "lantern[hanging=true]")
    return p


def carroca_de_viagem(c):
    """Uma casinha de quatro rodas: estrado, teto de feltro em arco, cama de viagem e a carga atrás."""
    p = Peca(11, 12, 7)
    y, P = CHAO + 1, CHAO + 3                                                   # o chão e o estrado
    p.encher((3, P, 1), (9, P, 5), "spruce_planks").encher((3, P, 1), (9, P, 1), "stripped_dark_oak_log[axis=x]").encher((3, P, 5), (9, P, 5), "stripped_dark_oak_log[axis=x]")
    for x in (4, 8):
        p.encher((x, y + 1, 1), (x, y + 1, 5), "stripped_spruce_log[axis=z]")
        for z in (0, 6):
            roda_de_carroca(p, x, y + 1, z, False)
    for z in (2, 4):
        p.por(2, P, z, "spruce_stairs[facing=east]").por(1, P - 1, z, "spruce_stairs[facing=east]").por(0, P - 2, z, "spruce_slab[type=bottom]")
    for x in range(4, 10):                                                      # o teto em arco
        fim = x in (4, 9)
        for z, h, b in ((1, 1, FELTRO), (1, 2, FELTRO), (5, 1, FELTRO), (5, 2, FELTRO)):
            p.por(x, P + h, z, c.faixa if fim or h == 1 else b)
        p.por(x, P + 3, 1, "pale_oak_stairs[facing=south]").por(x, P + 3, 5, "pale_oak_stairs[facing=north]").encher((x, P + 4, 2), (x, P + 4, 4), "%s_slab[type=bottom]" % (LAJE[c.pano] if fim else "pale_oak"))
    p.encher((9, P + 1, 2), (9, P + 3, 4), FELTRO).por(9, P + 2, 3, "spruce_trapdoor[facing=east,open=true]")
    cama(p, 6, P + 1, 4, "east", c.pano)
    p.por(8, P + 1, 2, "barrel[facing=up]").por(8, P + 2, 2, c.flores[0]).por(5, P + 1, 2, "white_carpet").por(6, P + 1, 2, c.pano + "_carpet").por(7, P + 1, 2, "white_carpet").por(6, P + 3, 3, "lantern[hanging=true]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:plains", "minecraft:meadow", "minecraft:snowy_plains", "minecraft:windswept_gravelly_hills")
CASAS = dict(ger_da_familia=ger_da_familia, ger_duplo=ger_duplo, casa_de_inverno=casa_de_inverno, tenda_de_oficio=tenda_de_oficio)
GRANDES = dict(ger_da_musica=ger_da_musica, patio_do_feltro=patio_do_feltro)
MARCO = ger_na_carroca
TERREIRO = terreiro_dos_galetos
VERDES = dict(flor=campo_de_flor, jogos=campo_de_jogos)
BENZEDEIRA = cura_do_leite_quente
PRACINHA = ger_subindo
PLANTAS = dict(ger=ger_pequeno, carroca=carroca_de_viagem)
