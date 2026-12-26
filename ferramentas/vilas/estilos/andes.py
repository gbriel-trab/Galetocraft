"""Os Andes: os quéchuas da serra de Cusco, hoje. Pedra encaixada embaixo, adobe em cima, palha de ichu bem íngreme e a ponte de capim trançado.

A casa é cor de terra; quem brilha é o pano. O batente é em trapézio, largo no pé e estreito no alto, como se faz ali desde antes dos espanhóis.
Ficam de fora rei, ouro, relógio de sol, oferenda, touro de telhado e bandeira. A pesquisa e os endereços estão na documentação do povo.
"""
from ..formas import cone, parede_redonda
from ..kit import *
from ..moveis_da_casa import comer, comer_no_chao, mobiliar
from ..partes import canal, cobrir, jarros, subida
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas

C = CHAO
PEDRA = mistura("cobblestone*4|andesite*3|stone_bricks*2|stone")
ADOBE = mistura("packed_mud*5|mud_bricks*2")
TALHADA, PAU, LAJE = "polished_andesite", "stripped_spruce_log", "andesite_slab[type=bottom]"
ICHU = Telha("oak*9|mud_brick")
CORDA = "bamboo_mosaic"


# ------------------------------------------------------------------ o pano
MANTAS = (("red", (("small_stripes", "orange"), ("stripe_middle", "black"), ("rhombus", "yellow"), ("triangles_top", "magenta"), ("triangles_bottom", "magenta"))),
          ("magenta", (("small_stripes", "red"), ("stripe_middle", "white"), ("rhombus", "green"), ("stripe_top", "orange"), ("stripe_bottom", "orange"))),
          ("orange", (("small_stripes", "yellow"), ("stripe_middle", "red"), ("rhombus", "white"), ("triangles_top", "black"), ("triangles_bottom", "black"))),
          ("cyan", (("small_stripes", "light_blue"), ("stripe_middle", "black"), ("rhombus", "orange"), ("stripe_top", "red"), ("stripe_bottom", "red"))))


def manta(p, x, y, z, lado="north", k=0):
    """O manto tecido, pendurado para arejar: listras e, no meio, a faixa de losango. O bloco fica em y e o pano desce até o meio de y - 1."""
    cor, camadas = MANTAS[k % 4]
    p.por(x, y, z, "%s_wall_banner[facing=%s]" % (cor, lado), dict(id="minecraft:banner", patterns=[dict(pattern="minecraft:" + d, color=l) for d, l in camadas]))


# ------------------------------------------------------------------ partes
def ao_longo(lado):
    """O passo de quem anda encostado na parede que olha para o lado dito."""
    return abs(PASSO[lado][1]), abs(PASSO[lado][0])


def trapezio(p, x, y, z, lado="north", alto=2):
    """O batente de pedra talhada: largo no pé e estreito no alto."""
    a, b = ao_longo(lado)
    for i in range(alto + 1):
        n = 2 if i == 0 else 1
        for k in range(-n, n + 1):
            if k or i == alto:
                p.por(x + a * k, y + i, z + b * k, TALHADA)


def entrada(p, c, x, z, lado="north", y=C + 1, gente=1, porta_=0):
    """Porta com o batente em trapézio e a soleira de pedra."""
    trapezio(p, x, y, z, lado), porta(p, x, y, z, lado, c.porta)
    d = PASSO[lado]
    p.por(x + d[0], y - 1, z + d[1], TALHADA), capacho(p, x + d[0], y, z + d[1], lado, gente, porta_)


def janelinha(p, c, x, y, z, lado, k=None, flor=False):
    """Janela pequena de peitoril de pedra. k: o manto que toma sol pendurado nela."""
    a, b = ao_longo(lado)
    d = PASSO[lado]
    p.por(x, y, z, E.vidro).por(x, y + 1, z, TALHADA)
    for i in (-1, 0, 1):
        p.por(x + a * i, y - 1, z + b * i, TALHADA)
    if k is not None:
        manta(p, x + d[0], y - 1, z + d[1], lado, k)
    elif flor:
        p.por(x + d[0], y - 1, z + d[1], folha(c.folha, lado, False, "top")).por(x + d[0], y, z + d[1], c.flores[0])
    for i in (-1, 1) if k is None else ():
        p.por(x + a * i + d[0], y, z + b * i + d[1], folha(c.folha, lado))


def caixa(p, x0, z0, x1, z1, y=C + 1, alto=4, pedra=1, chao=True):
    """Um cômodo: pedra encaixada nas fiadas de baixo, adobe dali para cima e as quinas de pedra talhada. Por dentro fica ar."""
    if chao:
        alicerce(p, E, x0, z0, x1, z1, y - 1)
        p.encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), E.piso)
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air").paredes((x0, y, z0), (x1, y + alto - 1, z1), ADOBE)
    if pedra:
        p.paredes((x0, y, z0), (x1, y + pedra - 1, z1), PEDRA)
    for x in (x0, x1):
        for z in (z0, z1):
            for h in range(alto):
                p.por(x, y + h, z, TALHADA if h % 2 else "stone_bricks")


def palha(p, x0, z0, x1, z1, y, eixo="x", jeito="eE"):
    """O telhado de ichu em cima das paredes: íngreme, para a neve escorregar. y: o primeiro ar em cima delas. Devolve a altura da cumeeira.

    Na empena ficam os pinos de pedra em que se amarra a palha.
    """
    topo, t = cobrir(p, E, x0, z0, x1, z1, y - 1, jeito, eixo, 1, ICHU, ICHU, ADOBE)
    meio = (z0 + z1) // 2 if eixo == "x" else (x0 + x1) // 2
    for lado in ("west", "east") if eixo == "x" else ("north", "south"):
        x, z = dict(west=(x0 - 1, meio), east=(x1 + 1, meio), north=(meio, z0 - 1), south=(meio, z1 + 1))[lado]
        a, b = ao_longo(lado)
        for k in (-1, 1):
            if p.dentro(x + a * k, y + 1, z + b * k) and p.ver(x + a * k, y + 1, z + b * k) is None:
                p.por(x + a * k, y + 1, z + b * k, "stone_button[face=wall,facing=%s]" % lado)
    return topo


def andene(p, x0, z0, x1, z1, y, plantas, agua=None, beira=None):
    """Um terraço: o muro de pedra segura a terra, e a roça fica em cima dele. y: a altura do chão da roça; agua: o x da canaleta."""
    p.encher((x0, C, z0), (x1, y, z1), beira or PEDRA)
    roca(p, x0 + 1, z0 + 1, x1 - 1, z1 - 1, y, plantas, agua)
    if agua is not None:
        p.encher((agua, y - 1, z0 + 1), (agua, y - 1, z1 - 1), "stone")


def qollqa(p, c, cx, cz, y=C + 1, r=2.5, alto=4, boca="north", k=0):
    """O celeiro redondo: pedra no pé, com o buraco por onde entra o vento frio, adobe em cima e chapéu de palha. Devolve a altura livre em cima dele."""
    dentro = parede_redonda(p, E, cx, cz, r, y, alto, ADOBE, piso=TALHADA)
    beira = aro(r)
    for a, b in beira:
        p.por(cx + a, y, cz + b, PEDRA)
        if r > 2:
            p.por(cx + a, y + 1, cz + b, PEDRA)
    n, d = int(r), PASSO[boca]
    for x, z in dentro:
        p.por(x, y, z, "composter[level=8]" if (x + z) % 2 else "barrel[facing=up]")
    for lado in GIRO:                                                           # a entrada de ar
        if lado != boca:
            p.por(cx + PASSO[lado][0] * n, y, cz + PASSO[lado][1] * n, "stone_brick_stairs[facing=%s,half=top]" % OPOSTO[lado])
    x, z = cx + d[0] * n, cz + d[1] * n                                         # a boca, por onde se põe e se tira a batata
    p.por(x, y + alto - 2, z, "air").por(x, y + alto - 1, z, TALHADA)
    p.por(x + d[0], y + alto - 2, z + d[1], folha(c.folha, boca, True, "bottom"))
    if alto > 3:
        p.por(x, y + alto - 3, z, TALHADA)
    livre = cone(p, E, cx, cz, y + alto, r, "medio", ICHU)
    p.por(cx, livre - 1, cz, "air").por(cx, livre - 2, cz, ICHU.laje("bottom"))
    return livre - 1


def chuno(p, x0, z0, x1, z1, y):
    """Batata secando no gelo da noite: a esteira no chão e as bolinhas em cima."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
                p.por(x, y, z, "brown_carpet" if (x + z) % 2 else "white_carpet")


def tear(p, x, y, z, lado="west", k=0):
    """O tear de cintura: uma ponta amarrada no poste, a outra em quem tece. (x, z) é onde a tecelã senta; o pano corre para o lado dito."""
    a, b = PASSO[lado]
    cor = MANTAS[k % 4][0]
    banco(p, x, y, z, lado, "spruce")
    p.por(x + a, y, z + b, cor + "_carpet").por(x + 2 * a, y, z + 2 * b, ("orange", "red", "magenta", "white")[k % 4] + "_carpet")
    p.encher((x + 3 * a, y, z + 3 * b), (x + 3 * a, y + 1, z + 3 * b), E.cerca)


def forno_de_torrao(p, x, y, z, lado="north"):
    """A huatia: torrão empilhado em cima da brasa, com a batata assando dentro. É a boca de um forno pequeno."""
    d = PASSO[lado]
    p.por(x, y, z, "smoker[facing=%s,lit=true]" % lado)
    a, b = ao_longo(lado)
    for k in (-1, 1):
        p.por(x + a * k, y, z + b * k, "coarse_dirt")
    p.por(x - d[0], y, z - d[1], "coarse_dirt").por(x, y + 1, z, "mud_brick_slab[type=bottom]")


def muro(p, pontos, y=C + 1, alto=2):
    """Muro de pedra seca com capa."""
    for x, z in pontos:
        p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + alto - 1, z), PEDRA).por(x, y + alto, z, LAJE)


def escadinha(p, x, y, z, lado, n=1, larg=1):
    """Degraus de pedra entre um terraço e outro."""
    dx, dz = PASSO[lado]
    for i in range(n):
        for k in range(larg):
            a, b = x + dx * i + abs(dz) * k, z + dz * i + abs(dx) * k
            p.encher((a, C, b), (a, y + i - 1, b), PEDRA).por(a, y + i, b, "cobblestone_stairs[facing=%s]" % lado).encher((a, y + i + 1, b), (a, y + i + 3, b), "air")


# ------------------------------------------------------------------ as plantas da serra
def _folha(p, x, y, z, folha_):
    if p.dentro(x, y, z) and p.ver(x, y, z) is None and not p.na_roda(x, z):
        p.por(x, y, z, folha_)


def _pau(p, x, y, z, bloco):
    if p.dentro(x, y, z) and (p.ver(x, y, z) is None or p.ver(x, y, z)[0].endswith("_leaves")) and not p.na_roda(x, z):
        p.por(x, y, z, bloco)


def _tufo(p, x, y, z, r, s, folhas="oak_leaves[persistent=true]*3|azalea_leaves[persistent=true]"):
    for a in range(-int(r + 1), int(r + 2)):
        for b in range(-int(r + 1), int(r + 2)):
            for h in (0, 1):
                if math.hypot(a, b) <= r - h * .9 and (math.hypot(a, b) < r - 1 or acaso(x + a, y + h, z + b, s) > .3):
                    _folha(p, x + a, y + h, z + b, sortear(folhas, acaso(x + a, y + h, z + b, s + 5)))


def quenua(p, x, y, z, s=0, alto=4):
    """A queñua, a árvore que mais sobe a montanha: tronco vermelho e torcido, casca de papel e tufos pequenos."""
    lado = GIRO[s % 4]
    (dx, dz), (ex, ez) = PASSO[lado], PASSO[GIRO[(s + 1) % 4]]
    p.encher((x, y, z), (x, y + 1, z), "mangrove_wood")
    a, b = x + dx, z + dz
    _pau(p, x, y + 2, z, "mangrove_wood"), _pau(p, a, y + 2, b, "mangrove_wood"), _pau(p, a, y + 3, b, "mangrove_wood")
    for h in range(4, alto):
        _pau(p, a, y + h, b, "mangrove_wood")
    _tufo(p, a, y + alto, b, 2.1, s)
    _pau(p, x - dx, y + 3, z - dz, "mangrove_wood"), _pau(p, x + ex, y + 3, z + ez, "mangrove_wood")
    _tufo(p, x - 2 * dx, y + 3, z - 2 * dz, 1.5, s + 1), _tufo(p, x + 2 * ex, y + 4, z + 2 * ez, 1.5, s + 2)


def molle(p, x, y, z, s=0, alto=4):
    """O molle: copa larga de folha fina, que pende em franja até quase a cabeça de quem descansa embaixo."""
    p.encher((x, y, z), (x, y + alto, z), "oak_wood")
    for i, (dx, dz) in enumerate(PASSO.values()):
        if acaso(x, i, z, s) < .7:
            _pau(p, x + dx, y + alto - (i % 2), z + dz, "oak_wood")
    folha_ = lambda a, h, b: "mangrove_leaves[persistent=true]" if acaso(a, h, b, s + 3) < .55 else "oak_leaves[persistent=true]"
    for a in range(-3, 4):
        for b in range(-3, 4):
            r = math.hypot(a, b)
            for h in range(0, 3):
                if (r / 3.3) ** 2 + (h / 2.6) ** 2 < 1 and (r < 2.3 or acaso(x + a, h, z + b, s) > .22):
                    _folha(p, x + a, y + alto + h, z + b, folha_(x + a, h, z + b))
            if 2.2 < r < 3.4 and acaso(x + a, 9, z + b, s) < .5:
                _folha(p, x + a, y + alto - 1, z + b, "mangrove_leaves[persistent=true]")
                if alto > 4 and acaso(x + a, 8, z + b, s) < .4:
                    _folha(p, x + a, y + alto - 2, z + b, "mangrove_leaves[persistent=true]")


def aliso(p, x, y, z, s=0, alto=7):
    """O aliso: alto, fino, de casca clara e copa comprida."""
    p.encher((x, y, z), (x, y + alto - 1, z), "birch_log[axis=y]")
    for h in range(-alto + 3, 3):
        r = 1.9 if -alto + 4 < h < 0 else 1.2
        for a, b in disco(r):
            if math.hypot(a, b) < r - .8 or acaso(x + a, h, z + b, s) > .32:
                _folha(p, x + a, y + alto + h, z + b, "oak_leaves[persistent=true]")
    _folha(p, x, y + alto + 3, z, "oak_leaves[persistent=true]")


def cantuta(p, x, z, y=C + 1, chao="grass_block"):
    """A cantuta: o arbusto de flor vermelha comprida que enfeita todo quintal."""
    p.por(x, y - 1, z, chao).por(x, y, z, "rose_bush[half=lower]").por(x, y + 1, z, "rose_bush[half=upper]")


def capim(p, s, cheio=.4, y=C + 1):
    """O ichu, o capim amarelo da serra, onde o lote não pôs nada."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "coarse_dirt" if acaso(x, 0, z, s) < .16 else "grass_block").por(x, y, z, sortear("short_dry_grass*5|tall_dry_grass*4|short_grass*4|allium|red_tulip", acaso(x, y, z, s + 9)))


def calcar(p, x0, z0, x1, z1, s=4, cheio=.94):
    """O chão de pedra de quintal, com a beira gasta."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, C, z) is None and (x0 < x < x1 and z0 < z < z1 or acaso(x, 0, z, s) < cheio - .3) and acaso(x, 1, z, s) < cheio:
                p.por(x, C, z, E.pedra)


def galo(p, x, y, z):
    """O galo do telhado, em cima de um bloco inteiro."""
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


def porta_de_tras(p, x, y, z, lado="south"):
    p.por(x, y - 1, z, TALHADA).marcar("porta", x, y, z, lado)


# ------------------------------------------------------------------ o largo, a feira e a entrada
PANO = dict(bodega=("brown", "orange", "yellow"), quitutes=("red", "yellow", "white"), racao=("green", "yellow", "red"), ferraria=("black", "red", "orange"), raizes=("lime", "magenta", "white"),
            armarinho=("magenta", "orange", "white"), olaria=("orange", "red", "black"), barbearia=("cyan", "white", "red"), cordel=("purple", "orange", "yellow"), garimpo=("light_gray", "red", "black"),
            botequim=("purple", "magenta", "white"))
MERCADORIAS = dict(
    bodega=dict(t1="hay_block[axis=x]", t3="", f1=("barrel[facing=up]", "=lead,string,lead"), f2=("composter[level=8]",), f3=("hay_block[axis=x]", "hay_block[axis=z]"), l="hay_block[axis=y]", r="barrel[facing=up]"),
    quitutes=dict(t1="=potato,galetocraft:batata_de_tres_cores,beetroot", t3="flower_pot", f1=("smoker[facing=north,lit=true]", "=bowl,,bowl"), f2=("barrel[facing=up]",), l="decorated_pot", r="barrel[facing=up]"),
    racao=dict(c1="composter[level=8]", c3="barrel[facing=up]", t1="", t3="=potato,carrot,beetroot", f1=("barrel[facing=north]", "barrel[facing=up]"), f3=("hay_block[axis=x]", "hay_block[axis=z]"), l="composter[level=6]", r="hay_block[axis=y]"),
    ferraria=dict(l="andesite", r="barrel[facing=up]"),
    raizes=dict(t1="potted_allium", t3="potted_fern", f1=("barrel[facing=up]", "=poppy,allium,fern"), f3=("barrel[facing=up]", "potted_red_tulip"), l="decorated_pot", r="flowering_azalea", pendura=()),
    armarinho=dict(t1="red_carpet", t3="orange_carpet", f1=("red_wool", "magenta_wool"), f3=("orange_wool", "cyan_wool"), l="magenta_wool", r="yellow_wool"),
    olaria=dict(t1="flower_pot", t3="decorated_pot", f1=("decorated_pot", ""), f2=("terracotta", "flower_pot"), f3=("orange_terracotta", "decorated_pot"), l="decorated_pot", r="mud_bricks"),
    barbearia=dict(t1="potted_red_tulip", t3="candle[candles=2,lit=false]", l="spruce_stairs[facing=west]", r="spruce_stairs[facing=east]"),
    cordel=dict(t1="=bamboo,stick,bamboo", t3="candle[candles=3,lit=false]", f1=("note_block", "=paper,bamboo,paper"), f3=("note_block", "decorated_pot"), l="note_block", pendura=()),
    garimpo=dict(t1="stone_button[face=floor]", f1=("andesite", "polished_andesite_slab[type=bottom]"), f2=("cobblestone",), f3=("stone_bricks", "small_amethyst_bud[facing=up]"), l="polished_andesite", r="andesite"),
    botequim=dict(t1="=bowl,bowl,bowl", t3="potted_allium", f1=("decorated_pot",), f3=("water_cauldron[level=3]",), l="spruce_stairs[facing=west]", r="spruce_stairs[facing=east]"))


def toldo_de_manta(e, oficio):
    """A banca da serra: quatro paus, um balcão de pedra e um manto listrado esticado por cima."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    if oficio not in ("ferraria", "racao"):
        for x in (1, 3):
            p.por(x, 0, 1, TALHADA)
    a, b, m = PANO[oficio]
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.cerca)
    for z in range(4):
        for x, y, cor in ((0, 3, a), (1, 4, b), (2, 4, m if z % 2 else a), (3, 4, b), (4, 3, a)):
            p.por(x, y, z, cor + "_wool")
    p.encher((1, 3, 0), (3, 3, 0), e.cerca).encher((1, 3, 3), (3, 3, 3), e.cerca).por(2, 3, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


_LAJES = mistura("cobblestone*3|andesite*3|stone_bricks*2|stone")


def _largo(x, z, d):
    """O largo da cidade: pedra encaixada e, em volta da roda, a faixa do manto em dois tons de pedra: losangos entre duas linhas."""
    if not 9.8 < d < 15.6:
        return _LAJES(x, 0, z)
    if d < 10.8 or d > 14.7:
        return "stone_bricks"
    aqui, alto = abs(math.atan2(z, x) / (2 * math.pi) * 16 % 1 - .5) * 2, abs(d - 12.75) / 1.95
    return "red_terracotta" if aqui + alto < .42 else "polished_andesite" if aqui + alto < 1 else "tuff_bricks"


def tres_bicas(p, e, x, y, z):
    """A fonte: o bloco de pedra lavrada com três bicas, que nunca parou de correr."""
    beira = aro(2.5)
    for a, b in disco(2.5):
        p.por(x + a, y - 1, z + b, TALHADA).por(x + a, y, z + b, "stone_bricks" if (a, b) in beira else "water")
    p.encher((x, y, z), (x, y + 2, z), TALHADA)
    for lado in ("north", "west", "east"):
        a, b = PASSO[lado]
        p.por(x + a, y + 2, z + b, "polished_andesite_stairs[facing=%s,half=top]" % OPOSTO[lado]).por(x + a, y + 1, z + b, "light_blue_stained_glass_pane")
    p.por(x, y + 3, z, "stone_bricks"), galo(p, x, y + 4, z)
    for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        p.por(x + a, y, z + b, "potted_red_tulip" if a == b else "potted_allium")


def rolo_da_ponte(p, e, x, y, z):
    """No largo do sítio descansa a corda grossa da ponte, enrolada, esperando o dia de atravessar o rio."""
    for a, b in ((-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0)):
        p.por(x + a, y, z + b, "hay_block[axis=%s]" % ("y" if a and b else "x" if b else "z")).por(x + a, y + 1, z + b, CORDA + "_slab[type=bottom]")
    p.por(x, y, z, PAU + "[axis=y]").por(x, y + 1, z, PAU + "[axis=y]")
    p.por(x + 3, y, z + 1, "hay_block[axis=x]").por(x + 3, y, z - 1, "barrel[facing=up]")


def porteira(e, calcada=False):
    """O portal em trapézio, de batente duplo, com um manto de cada lado e o muro de pedra seca descendo para os lados."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for d in (-1, 1):
        fora, meio, dentro = 8 + 5 * d, 8 + 4 * d, 8 + 3 * d
        for x in (fora, meio, dentro):
            p.encher((x, 0, T), (x, C, T + 1), E.base).encher((x, C + 1, T), (x, C + (4 if x == fora else 6), T + 1), TALHADA if x == dentro else PEDRA)
        p.por(fora, C + 5, T, "andesite_stairs[facing=%s]" % ("east" if d < 0 else "west")).por(fora, C + 5, T + 1, "andesite_stairs[facing=%s]" % ("east" if d < 0 else "west"))
        for z in (T, T + 1):                                                    # o vão estreita no alto
            p.por(8 + 2 * d, C + 5, z, "polished_andesite_stairs[facing=%s,half=top]" % ("west" if d < 0 else "east"))
        for h in (1, 2):                                                        # e o pé avança
            p.por(fora, C + h, T - 1, "andesite_stairs[facing=south]" if h == 1 else "air").por(meio, C + 1, T - 1, "andesite_stairs[facing=south]")
        manta(p, meio, C + 5, T - 1, "north", 0 if d < 0 else 2), manta(p, meio, C + 3, T - 1, "north", 1 if d < 0 else 3)
        muro(p, [(8 + d * i, T) for i in (6, 7, 8)], alto=2)
    p.encher((5, C + 6, T), (11, C + 6, T + 1), TALHADA).encher((4, C + 7, T), (12, C + 7, T + 1), "stone_brick_slab[type=bottom]")
    placa(p, 8, C + 5, T, "north")
    quenua(p, 2, C + 1, 11, 1), aliso(p, 14, C + 1, 3, 3)
    cantuta(p, 3, 4), cantuta(p, 13, 11), cantuta(p, 14, 12)
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    capim(p, 16)
    return saida_da_entrada(p, e)


E = Estilo(
    id="andes",
    cores=[Cor("red_terracotta", "spruce_door", "spruce_trapdoor", ("potted_red_tulip", "potted_allium", "potted_fern"), "red"),
           Cor("magenta_terracotta", "oak_door", "oak_trapdoor", ("potted_allium", "potted_red_tulip", "potted_oxeye_daisy"), "magenta"),
           Cor("orange_terracotta", "dark_oak_door", "dark_oak_trapdoor", ("potted_orange_tulip", "potted_fern", "potted_red_tulip"), "orange"),
           Cor("cyan_terracotta", "warped_door", "warped_trapdoor", ("potted_cornflower", "potted_red_tulip", "potted_allium"), "cyan")],
    parede=ADOBE,
    telha=ICHU, cumeeira=ICHU,
    madeira="spruce", esteio=PAU,
    base=mistura("cobblestone*3|andesite*2|stone"),
    piso=mistura("packed_mud*3|stone_bricks|andesite"),
    ladrilho=mistura("andesite*2|stone_bricks*2|cobblestone"),
    muro=PEDRA, capa="andesite", vidro="glass_pane", movel="spruce",
    rua=mistura("cobblestone*4|andesite*3|stone|mossy_cobblestone"),
    pedra=mistura("stone_bricks*3|andesite*3|cobblestone*3|mossy_stone_bricks"),
    roda=mistura("packed_mud*5|coarse_dirt"), risco="mud_bricks", aro="stone_bricks",
    praca=_largo,
    jardim="red_tulip*3|allium*3|tall_dry_grass*2|short_grass*4|orange_tulip",
    arbusto="azalea*2|flowering_azalea",
    moita="flowering_azalea|azalea",
    mato="short_dry_grass*4|tall_dry_grass*3|short_grass*5|allium|red_tulip",
    beira="tall_dry_grass*3|short_dry_grass*3|red_tulip*3|allium*3|short_grass*5|azalea",
    mureta="cobblestone*3|andesite*2|stone_bricks",
    sebe="azalea_leaves[persistent=true]*3|flowering_azalea_leaves[persistent=true]*2",
    pe="andesite_wall", guia="stone_brick*3|andesite*2",
    degrau="cobblestone_stairs", degrau_da_cidade="stone_brick_stairs", arrimo="cobblestone", ponte="spruce_planks", estaca=PAU,
    arvore=lambda p, x, y, z, s: quenua(p, x, y, z, s, 5),
    sombra=lambda p, x, y, z, s: molle(p, x, y, z, s),
    alta=lambda p, x, y, z, s: aliso(p, x, y, z, s),
    parado=rolo_da_ponte, porteira=porteira, fonte=tres_bicas, barraca=toldo_de_manta, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def patio_de_pedra(c):
    """A kancha: três casas de um cômodo e o muro entre elas fecham um pátio com um portal só. É assim que as famílias moram ali há seiscentos anos."""
    p, y, k = Peca(17, 14, 18), C + 1, E.cores.index(c)
    p.encher((1, C, 2), (15, C, 16), E.pedra)
    # o muro
    muro(p, [(1, z) for z in range(9, 17)] + [(15, z) for z in range(9, 17)] + [(x, 16) for x in (2, 14)], alto=3)
    muro(p, [(x, 2) for x in range(6, 11)], alto=4)
    # o portal: largo no pé, estreito no alto
    p.encher((7, y, 2), (9, y + 2, 2), "air").encher((7, C, 1), (9, C, 2), TALHADA)
    for x, lado in ((7, "west"), (9, "east")):
        p.por(x, y + 2, 2, "polished_andesite_stairs[facing=%s,half=top]" % lado)
    p.encher((6, y, 2), (6, y + 3, 2), TALHADA).encher((10, y, 2), (10, y + 3, 2), TALHADA).encher((7, y + 3, 2), (9, y + 3, 2), TALHADA)
    manta(p, 6, y + 2, 1, "north", k), manta(p, 10, y + 2, 1, "north", k + 1)
    # as duas casas da frente, de empena para a rua
    for x0, x1, porta_, lado, quem, n in ((1, 5, 5, "east", "costura", 0), (11, 15, 11, "west", "pao", 1)):
        cor = E.cores[(k + 2 * n) % 4]
        caixa(p, x0, 2, x1, 8, alto=4)
        palha(p, x0, 2, x1, 8, y + 4, "z")
        janelinha(p, cor, (x0 + x1) // 2, y + 2, 2, "north", flor=True)
        entrada(p, cor, porta_, 5, lado, porta_=n)
        mobiliar(p, E, cor, (x0 + 1, 3, x1 - 1, 7), y, [(porta_ + (-1 if n == 0 else 1), 5)], 1, quem, None, prateleiras=1)
        viga(p, E, x0 + 1, x1 - 1, y + 4, 5, (x0 + x1) // 2)
    # a do fundo, de frente para o portal
    caixa(p, 3, 12, 13, 16, alto=4)
    palha(p, 3, 12, 13, 16, y + 4)
    entrada(p, c, 8, 12, porta_=2)
    janelinha(p, c, 5, y + 2, 12, "north", k + 2), janelinha(p, c, 11, y + 2, 12, "north", k + 3)
    mobiliar(p, E, c, (4, 13, 12, 15), y, [(8, 13)], 2, "ervas", comer)
    viga(p, E, 4, 12, y + 4, 14, 6, 10)
    # o pátio
    quenua(p, 3, y, 10, k)
    p.por(13, y, 9, "stonecutter[facing=west]").por(14, y, 9, "polished_andesite_slab[type=bottom]"), forno_de_torrao(p, 13, y, 11, "west")
    jarros(p, y, (2, 11), (2, 12)), banco(p, 4, y, 9, "south", "spruce"), banco(p, 5, y, 9, "south", "spruce")
    cantuta(p, 0, 0), cantuta(p, 16, 0)
    lampiao(p, E, 5, y, 0), lampiao(p, E, 11, y, 0)
    capim(p, 3)
    p.marcar("ponto", 8, y, 0).marcar("quintal", 8, y, 8).marcar("quintal", 10, y, 10)
    return p.fechar()


def casa_de_dois_andares(c):
    """O depósito embaixo, de pedra; o quarto em cima, de adobe, com a escada por fora. Atrás, dois terraços de batata."""
    p, y, k = Peca(13, 19, 17), C + 1, E.cores.index(c)
    caixa(p, 3, 3, 11, 9, alto=7, pedra=4)
    p.encher((4, y + 3, 4), (10, y + 3, 8), "spruce_planks")
    palha(p, 3, 3, 11, 9, y + 7)
    # a frente
    entrada(p, c, 7, 3, porta_=0)
    for x in (4, 10):
        p.por(x, y + 1, 3, E.vidro)
    for x, j in ((5, k), (9, k + 1)):
        janelinha(p, c, x, y + 5, 3, "north", j)
    p.por(7, y + 5, 3, TALHADA)
    # a escada de fora
    subida(p, 2, y, 4, "south", 4, "cobblestone", PEDRA)
    p.encher((2, C, 8), (2, y + 3, 9), PEDRA)
    trapezio(p, 3, y + 4, 8, "west"), porta(p, 3, y + 4, 8, "west", c.porta)
    p.por(3, y + 5, 5, E.vidro).por(11, y + 5, 6, E.vidro).por(11, y + 1, 6, E.vidro).por(7, y + 5, 9, E.vidro).por(3, y + 1, 5, E.vidro)
    mobiliar(p, E, c, (4, 4, 10, 8), y, [(7, 4)], 0, "barro", comer), luz(p, 5, y + 3, 6), luz(p, 9, y + 3, 6)
    mobiliar(p, E, c, (4, 4, 10, 8), y + 4, [(4, 8)], 2, "costura", None)
    viga(p, E, 4, 10, y + 7, 6, 5, 9)
    # os terraços
    andene(p, 1, 12, 7, 16, C, ("potatoes[age=7]", "beetroots[age=3]", "potatoes[age=6]", "carrots[age=7]", "potatoes[age=7]"))
    andene(p, 8, 12, 12, 16, C + 1, ("wheat[age=7]", "wheat[age=6]"), agua=10)
    calcar(p, 0, 2, 12, 11)
    forno_de_torrao(p, 11, y, 11, "west"), jarros(p, y, (0, 9), (0, 10)), p.por(1, y, 9, "barrel[facing=up]"), lenha(p, 0, 5, 0, 7, y, 2, "spruce_log", "z")
    banco(p, 4, y, 10, "south", "spruce"), banco(p, 5, y, 10, "south", "spruce")
    cantuta(p, 1, 1), cantuta(p, 12, 1), lampiao(p, E, 4, y, 0)
    capim(p, 4)
    p.marcar("ponto", 7, y, 0).marcar("quintal", 8, y, 11)
    return p.fechar()


def casa_do_tear(c):
    """A casa de quem tece: no alpendre, o tear preso no poste; no quintal, o tacho de tinta e a lã secando no varal, de todas as cores."""
    p, y, k = Peca(13, 16, 16), C + 1, E.cores.index(c)
    caixa(p, 1, 5, 11, 11, alto=4)
    # o telhado desce mais na frente e cobre o alpendre
    t = Telhado(E, ICHU, ICHU)
    t.duas_aguas(0, 12, 2, 12, y + 3, "bteeEe", "eEeE")
    t.oitao(p, (1, 11), range(5, 12), y + 4, ADOBE), t.oitao(p, range(1, 12), (5,), y + 4, ADOBE)
    t.por(p, [(x, z) for x in range(1, 12) for z in (5, 11)])
    p.encher((1, C, 2), (11, C, 4), E.ladrilho)
    for x in (1, 4, 8, 11):
        p.por(x, y, 2, TALHADA).encher((x, y + 1, 2), (x, y + 2, 2), PAU + "[axis=y]")
    entrada(p, c, 6, 5, gente=2)
    janelinha(p, c, 3, y + 2, 5, "north", k), janelinha(p, c, 9, y + 2, 5, "north", k + 2)
    tear(p, 10, y, 3, "west", k)
    p.por(2, y, 3, MANTAS[k][0] + "_wool").por(2, y, 4, "orange_wool").por(2, y + 1, 4, "white_wool")
    for x, lado in ((1, "west"), (11, "east")):
        p.por(x, y + 2, 8, E.vidro)
    porta(p, 6, y, 11, "south", c.porta), porta_de_tras(p, 6, y, 12)
    mobiliar(p, E, c, (2, 6, 10, 10), y, [(6, 6), (6, 10)], 2, "costura", comer)
    viga(p, E, 2, 10, y + 5, 8, 4, 8)
    # o quintal: a lã
    calcar(p, 0, 12, 12, 15)
    varal(p, E, 1, y, 14, 5, ("red", "orange", "yellow")), varal(p, E, 7, y, 14, 5, ("magenta", "cyan", "lime"))
    p.por(11, y, 12, "water_cauldron[level=3]").por(10, y, 12, "water_cauldron[level=2]").por(1, y, 12, "white_wool").por(2, y, 12, "light_gray_wool"), jarros(p, y, (12, 13))
    calcar(p, 1, 0, 11, 1), cantuta(p, 0, 1), cantuta(p, 12, 1), lampiao(p, E, 4, y, 0)
    capim(p, 5)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 6, y, 3).marcar("quintal", 6, y, 13)
    return p.fechar()


def casa_dos_celeiros(c):
    """A casa na frente e, no terraço de trás, os dois celeiros redondos da família. A batata seca no gelo da noite, na esteira."""
    p, y, k = Peca(13, 16, 20), C + 1, E.cores.index(c)
    caixa(p, 1, 2, 11, 8, alto=4)
    palha(p, 1, 2, 11, 8, y + 4)
    entrada(p, c, 4, 2, gente=2)
    janelinha(p, c, 8, y + 2, 2, "north", k), p.por(1, y + 2, 5, E.vidro).por(11, y + 2, 5, E.vidro)
    porta(p, 6, y, 8, "south", c.porta), porta_de_tras(p, 6, y, 9)
    mobiliar(p, E, c, (2, 3, 10, 7), y, [(4, 3), (6, 7)], 2, ("madeira", "barro", "musica", "leitura")[k], comer)
    viga(p, E, 2, 10, y + 5, 5, 4, 8)
    # o terraço dos celeiros
    p.encher((0, C, 12), (12, C + 1, 19), PEDRA).encher((1, C + 1, 13), (11, C + 1, 18), E.pedra)
    escadinha(p, 5, y, 12, "south", 1, 3)
    qollqa(p, c, 3, 16, y + 1, 2.5, 4), qollqa(p, c, 9, 16, y + 1, 2.5, 4)
    chuno(p, 1, 12, 3, 13, y + 1), chuno(p, 9, 12, 11, 13, y + 1)
    # o quintal de baixo
    calcar(p, 0, 9, 12, 11)
    forno_de_torrao(p, 11, y, 10, "west"), jarros(p, y, (0, 10), (0, 11)), banco(p, 1, y, 9, "south", "spruce"), banco(p, 2, y, 9, "south", "spruce"), p.por(9, y, 9, "barrel[facing=up]")
    calcar(p, 1, 0, 11, 1), cantuta(p, 0, 1), cantuta(p, 12, 1), lampiao(p, E, 6, y, 0), banco(p, 10, y, 1, "north", "spruce"), banco(p, 11, y, 1, "north", "spruce")
    capim(p, 6)
    p.marcar("ponto", 6, y, 1).marcar("quintal", 6, y, 10).marcar("quintal", 6, y + 1, 14)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def qollqa_reta(p, c, x0, z0, x1, z1, y, alto=4, boca="north"):
    """O celeiro de quatro cantos, para o milho e a quinua: a boca fica no alto, com a porta de tábua aberta."""
    caixa(p, x0, z0, x1, z1, y, alto, pedra=2)
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y, z1 - 1), "hay_block[axis=y]")
    palha(p, x0, z0, x1, z1, y + alto, "z")
    cx, cz, d = (x0 + x1) // 2, (z0 + z1) // 2, PASSO[boca]
    x, z = cx + d[0] * (x1 - x0) // 2, cz + d[1] * (z1 - z0) // 2
    trapezio(p, x, y + 1, z, boca, 1), p.por(x, y + 1, z, "hay_block[axis=%s]" % ("z" if d[1] else "x")).por(x + d[0], y + 1, z + d[1], folha(c.folha, boca, True, "bottom"))
    p.por(x, y, z, "stone_brick_stairs[facing=%s,half=top]" % OPOSTO[boca])


def encosta_dos_celeiros(c):
    """Os celeiros da cidade, em dois degraus da encosta, onde o vento frio seca a colheita: os de milho embaixo, os redondos da batata em cima."""
    p, y, k = Peca(17, 18, 18), C + 1, E.cores.index(c)
    p.encher((0, C, 2), (16, C, 9), E.pedra)
    p.encher((0, C, 10), (16, C + 2, 17), PEDRA).encher((1, C + 2, 11), (15, C + 2, 16), E.pedra)
    for i, x in enumerate((1, 11)):
        qollqa_reta(p, E.cores[(k + i) % 4], x, 4, x + 4, 8, y)
    escadinha(p, 7, y, 9, "south", 2, 3)
    for i, x in enumerate((3, 8, 13)):
        qollqa(p, E.cores[(k + i + 1) % 4], x, 14, y + 2, 2.5, 4 + (x == 8))
    # o chão do meio, onde se escolhe a batata
    chuno(p, 6, 6, 7, 7, y), p.por(9, y, 7, "composter[level=8]").por(10, y, 7, "barrel[facing=up]").por(9, y, 6, "composter[level=5]"), jarros(p, y, (0, 9), (16, 9), (6, 3))
    p.por(0, y + 2, 11, "hay_block[axis=x]").por(16, y + 2, 11, "hay_block[axis=z]"), chuno(p, 5, 11, 6, 11, y + 2), chuno(p, 10, 11, 11, 11, y + 2)
    for x, z in ((0, 10), (4, 10), (12, 10), (16, 10)):                         # o capim nasce no muro do terraço
        p.por(x, y + 1, z, "coarse_dirt").por(x, y + 2, z, sortear("tall_dry_grass|short_dry_grass", acaso(x, 0, z, 3)))
    banco(p, 2, y, 2, "north", "spruce"), banco(p, 3, y, 2, "north", "spruce"), banco(p, 13, y, 2, "north", "spruce"), banco(p, 14, y, 2, "north", "spruce")
    ladrilho(p, 8, C, 3, 2)
    lampiao(p, E, 5, y, 1), lampiao(p, E, 11, y, 1), cantuta(p, 0, 1), cantuta(p, 16, 1)
    capim(p, 7)
    p.marcar("ponto", 8, y, 1).marcar("ponto", 8, y, 5).marcar("ponto", 8, y + 2, 11)
    return p.fechar()


def casas_da_canaleta(c):
    """Duas casas, e no meio delas a água do degelo, que corre numa canaleta de pedra há mais tempo do que alguém lembra."""
    p, y, k = Peca(19, 16, 17), C + 1, E.cores.index(c)
    outra = E.cores[(k + 1) % 4]
    calcar(p, 0, 1, 18, 16)
    # a água
    canal(p, [(9, z) for z in range(2, 16)], C, "stone_bricks")
    for z in (1, 16):
        p.por(9, C, z, TALHADA)
    for z in (4, 12):
        p.encher((8, C, z), (10, C, z), TALHADA)
    # a da esquerda, comprida, de frente para a rua
    caixa(p, 1, 3, 7, 11, alto=4), palha(p, 1, 3, 7, 11, y + 4, "z")
    entrada(p, c, 4, 3, gente=2, porta_=0), p.por(4, y + 4, 3, TALHADA)
    for z, lado, x, j in ((6, "west", 1, None), (9, "west", 1, None), (6, "east", 7, k)):
        janelinha(p, c, x, y + 2, z, lado, j)
    porta(p, 4, y, 11, "south", c.porta), porta_de_tras(p, 4, y, 12)
    mobiliar(p, E, c, (2, 4, 6, 10), y, [(4, 4), (4, 10)], 2, "costura", None)
    viga(p, E, 2, 6, y + 4, 7, 4), viga(p, E, 2, 6, y + 4, 9)
    # a da direita, mais alta, de dois cômodos
    caixa(p, 11, 3, 17, 9, alto=5), palha(p, 11, 3, 17, 9, y + 5, "z")
    entrada(p, outra, 14, 3, gente=2, porta_=1)
    janelinha(p, outra, 14, y + 5, 3, "north", k + 1), janelinha(p, outra, 11, y + 2, 6, "west", k + 2), p.por(17, y + 2, 6, E.vidro)
    porta(p, 14, y, 9, "south", outra.porta), porta_de_tras(p, 14, y, 10)
    mobiliar(p, E, outra, (12, 4, 16, 8), y, [(14, 4), (14, 8)], 2, "madeira", None)
    viga(p, E, 12, 16, y + 5, 6, 14)
    # atrás: o terraço, o forno, a roupa
    andene(p, 12, 12, 18, 16, C, ("potatoes[age=7]", "beetroots[age=3]", "potatoes[age=7]", "carrots[age=7]", "potatoes[age=6]"))
    forno_de_torrao(p, 2, y, 14, "north"), jarros(p, y, (0, 12), (0, 13)), varal(p, E, 4, y, 15, 4, ("red", "yellow"))
    p.por(11, y, 11, "barrel[facing=up]").por(17, y, 11, "composter[level=6]")
    # a frente
    for x in (2, 6, 12, 16):
        banco(p, x, y, 2, "north", "spruce")
    cantuta(p, 0, 1), cantuta(p, 18, 1)
    lampiao(p, E, 9, y, 0), lampiao(p, E, 0, y, 4) if p.ver(0, y, 4) is None else None
    capim(p, 8)
    p.marcar("ponto", 7, y, 1).marcar("ponto", 11, y, 1).marcar("quintal", 6, y, 13).marcar("quintal", 14, y, 11)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a ponte de corda
def torre(p, x0, alto, ponte, k):
    """A torre que segura a ponte: cinco por cinco, pedra até o tabuleiro e adobe dali para cima. Por dentro, a escada. ponte: 1 = sai para leste, -1 = para oeste."""
    y, z0 = C + 1, 7
    x1, z1, cx, cz = x0 + 4, z0 + 4, x0 + 2, z0 + 2
    caixa(p, x0, z0, x1, z1, alto=alto, pedra=10)
    p.paredes((x0, y + 9, z0), (x1, y + 9, z1), TALHADA).encher((x0 + 1, y + 9, z0 + 1), (x1 - 1, y + 9, z1 - 1), "spruce_planks")
    # o pé, que se abre
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if x0 <= x <= x1 and z0 <= z <= z1:
                continue
            canto = x in (x0 - 1, x1 + 1) and z in (z0 - 1, z1 + 1)
            lado = "south" if z < z0 else "north" if z > z1 else "east" if x < x0 else "west"
            p.encher((x, 0, z), (x, C, z), E.base).por(x, y, z, "cobblestone_slab[type=bottom]" if canto else "cobblestone_stairs[facing=%s]" % lado)
    # a entrada, de batente aberto, e a escada de mão
    trapezio(p, cx, y, z0), p.encher((cx, y, z0 - 1), (cx, y + 1, z0), "air").por(cx, C, z0 - 1, TALHADA).por(cx, C, z0, TALHADA)
    for h in range(y, y + 10):
        p.por(cx, h, z1 - 1, "ladder[facing=north]")
    # a saída para a ponte
    x, lado = (x1, "east") if ponte > 0 else (x0, "west")
    trapezio(p, x, y + 10, cz, lado), p.encher((x, y + 10, cz), (x, y + 11, cz), "air")
    for xx, zz in ((cx, z0), (cx, z1), (x0 if ponte > 0 else x1, cz)):
        p.por(xx, y + 11, zz, E.vidro).por(xx, y + 12, zz, TALHADA).por(xx, y + 10, zz, TALHADA)
    # os mantos compridos na frente
    for i in (-1, 0, 1):
        for h in (8, 6, 4):
            manta(p, cx + i, y + h, z0 - 1, "north", k + i)
    # o chapéu de palha
    t = Telhado(E, ICHU, ICHU)
    topo = t.quatro_aguas(x0 - 1, x1 + 1, z0 - 1, z1 + 1, y + alto - 1, "eEe")
    t.por(p)
    viga(p, E, x0 + 1, x1 - 1, y + alto - 1, cz, cx)
    return cx, topo, cz


def ponte_de_corda(c):
    """A ponte de capim trançado, que o povo dos dois lados do rio desmancha e faz de novo todo ano, em três dias, há mais de quinhentos anos.

    Sobe-se por dentro das torres e atravessa-se lá no alto: o tabuleiro cede no meio, como corda de verdade.
    """
    p, y = Peca(21, 29, 19), C + 1
    # o rio, que passa embaixo e some numa grota
    leito = {(x, z) for z in range(5, 17) for x in range(7, 14) if abs(x - 10 - round(math.sin(z * .8))) < 2}
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 10) / 10.6, (z - 9) / 9.9) < 1 and (x, z) not in leito:
                p.por(x, C, z, E.rua)
    canal(p, leito, C, "stone")
    # as torres
    a = torre(p, 1, 16, 1, 0)
    torre(p, 15, 14, -1, 2)
    p.por(a[0], a[1], a[2], TALHADA), galo(p, a[0], a[1] + 1, a[2])
    # o tabuleiro de corda, com a barriga no meio; h: de quantos meios blocos ele cede
    for x, h in zip(range(6, 15), (0, 1, 2, 3, 3, 3, 2, 1, 0)):
        yy = y + 9 - h // 2
        for z in (8, 9, 10):
            p.por(x, yy, z, "%s_slab[type=%s]" % (CORDA, "bottom" if h % 2 else "top"))
        for z in (7, 11):                                                       # o corrimão e os cordames
            p.encher((x, yy, z), (x, yy + 2 - h % 2, z), "bamboo_fence")
    # embaixo: a corda do ano que vem
    for x, z in ((16, 3), (4, 4)):
        for i, j in ((-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0)):
            p.por(x + i, y, z + j, "hay_block[axis=%s]" % ("y" if i and j else "x" if j else "z")).por(x + i, y + 1, z + j, CORDA + "_slab[type=bottom]"), servico(p, "obra", x + i, y, z + j)
        p.por(x, y, z, PAU + "[axis=y]").por(x, y + 1, z, PAU + "[axis=y]")
    p.por(19, y, 4, "hay_block[axis=x]").por(19, y, 5, "hay_block[axis=x]").por(19, y + 1, 4, "hay_block[axis=x]").por(1, y, 4, "hay_block[axis=z]").por(13, y, 3, "barrel[facing=up]")
    banco(p, 7, y, 2, "south", "spruce"), banco(p, 8, y, 2, "south", "spruce"), banco(p, 12, y, 2, "south", "spruce")
    for x, z in ((7, 14), (6, 16), (13, 13), (14, 15), (12, 17), (8, 17)):
        cantuta(p, x, z) if p.ver(x, y, z) is None and (x, z) not in leito else None
    ladrilho(p, 10, C, 2)
    lampiao(p, E, 7, y, 0), lampiao(p, E, 13, y, 0)
    capim(p, 9)
    p.marcar("ponto", 10, y, 1).marcar("ponto", 9, y, 3).marcar("ponto", 12, y, 3)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_dos_aneis(c):
    """O terreiro no fundo de três anéis de terraço, um mais alto que o outro: cada degrau tem um calor diferente e, por isso, uma planta diferente."""
    p, y = Peca(15, 13, 15), C + 1
    plantas = {1: ("potatoes[age=7]", "potatoes[age=6]", "beetroots[age=3]"), 2: ("wheat[age=7]", "carrots[age=7]", "wheat[age=6]")}
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if d > 7.6:
                continue
            frente = abs(x - 7) <= 2 and z < 7
            if d < 4.4 or frente:
                p.por(x, C, z, E.roda if d < 3.6 else E.aro if d < 4.4 else E.rua)
                continue
            n = 1 if d < 6.1 else 2
            muro_ = d < 5.1 or 6.1 <= d < 6.7 or abs(x - 7) == 3 and z < 7
            p.encher((x, C, z), (x, C + n, z), PEDRA)
            if not muro_:
                p.por(x, C + n, z, "farmland[moisture=7]").por(x, C + n + 1, z, plantas[n][int(acaso(x, 0, z, 8) * 3)])
    # o poleiro, debaixo da palha
    poleiro(p, E, 7, y, 9, "north", 2)
    for x, z in ((5, 8), (9, 8), (5, 10), (9, 10)):
        p.encher((x, C, z), (x, y + 2, z), PAU + "[axis=y]")
    t = Telhado(E, ICHU, ICHU)
    t.duas_aguas(4, 10, 7, 11, y + 3, "ee", "ee"), t.por(p)
    p.encher((5, y + 3, 9), (9, y + 3, 9), PAU + "[axis=x]")
    # comida, água e quem olha
    p.por(4, y, 6, "composter[level=6]").por(4, y, 7, "barrel[facing=up]").por(10, y, 6, "water_cauldron[level=3]").por(10, y, 7, "hay_block[axis=z]")
    banco(p, 5, y, 3, "east", "spruce"), banco(p, 9, y, 3, "west", "spruce")
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 1)
    capim(p, 11)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 6)
    return p.fechar()


def terracos_de_batata(c):
    """Três terraços de batata de todas as cores, com a canaleta descendo pelo meio. Dizem que nesta serra há mais batata diferente que dia no ano."""
    p, y = Peca(15, 14, 15), C + 1
    p.encher((0, C, 1), (14, C, 14), E.pedra)
    degraus = ((3, 5, 0), (7, 9, 1), (11, 13, 2))
    # cada batata dá flor de uma cor; as que já secaram a rama estão no ponto de colher
    CORES = (("allium", ("potatoes[age=7]", "beetroots[age=3]")), (("wheat[age=7]", "wheat[age=6]"), "azure_bluet*3|oxeye_daisy"), ("pink_tulip*3|allium", ("potatoes[age=7]", "carrots[age=7]")))
    for (z0, z1, n), (esq, dir_) in zip(degraus, CORES):
        if n:
            p.encher((0, C, z0 - 1), (14, C + n, 14), PEDRA)
        for x0, x1, plantas in ((2, 5, esq), (9, 12, dir_)):
            if isinstance(plantas, str):
                p.encher((x0, C + n, z0), (x1, C + n, z1), "grass_block"), p.encher((x0, C + n + 1, z0), (x1, C + n + 1, z1), mistura(plantas))
            else:
                roca(p, x0, z0, x1, z1, C + n, plantas)
        canal(p, [(7, z) for z in range(z0, z1 + 1)], C + n, "stone_bricks")
        p.encher((6, C + n, z0), (6, C + n, z1), E.pedra).encher((8, C + n, z0), (8, C + n, z1), E.pedra)
        if n:                                                                   # a bica entre um terraço e outro
            p.por(7, C + n, z0 - 1, TALHADA).por(7, C + n, z0 - 2, "light_blue_stained_glass_pane")
            for x in (1, 13):
                p.encher((x, C + n + 1, z0 - 1), (x, C + n + 3, z0 - 1), "air").por(x, C + n, z0 - 1, "cobblestone_stairs[facing=south]")
        for x in (0, 14):
            p.encher((x, C + n, z0), (x, C + n, z1), PEDRA)
        for x in (1, 13):
            p.encher((x, C + n, z0), (x, C + n, z1), E.pedra)
    p.por(6, C, 6, E.pedra)
    # quem planta
    p.por(4, y, 1, "composter[level=8]").por(5, y, 1, "barrel[facing=up]").por(10, y, 1, "composter[level=4]"), jarros(p, y, (11, 1))
    banco(p, 2, y, 1, "south", "spruce"), banco(p, 3, y, 1, "south", "spruce"), banco(p, 12, y, 1, "south", "spruce")
    lampiao(p, E, 0, y, 1), lampiao(p, E, 14, y, 1)
    quenua(p, 0, y + 2, 14, 1), quenua(p, 14, y + 2, 14, 2)
    capim(p, 13)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 6, y, 2).marcar("ponto", 8, y + 1, 8).marcar("ponto", 6, y + 2, 12)
    return p.fechar()


def jardim_de_cantuta(c):
    """O jardim da cantuta: os arbustos de flor vermelha, o molle de sombra e a fonte pequena, com o banco de pedra em volta."""
    p, y = Peca(15, 14, 15), C + 1
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if 2.4 < d < 4.2 or abs(x - 7) <= 1 and z < 5 or d < 7.2 and abs(z - 7) <= 0:
                p.por(x, C, z, E.pedra)
    for a, b in disco(1.5):
        p.por(7 + a, C, 7 + b, TALHADA).por(7 + a, y, 7 + b, "stone_bricks" if (a, b) in aro(1.5) else "water")
    p.encher((7, y, 7), (7, y + 1, 7), TALHADA).por(7, y + 2, 7, "stone_brick_slab[type=bottom]")
    for lado in ("north", "south", "east", "west"):
        d = PASSO[lado]
        p.por(7 + d[0], y + 1, 7 + d[1], "potted_red_tulip" if d[0] else "potted_allium")
    molle(p, 3, y, 11, 2), quenua(p, 11, y, 11, 1), aliso(p, 12, y, 3, 1)
    for x, z in ((2, 3), (3, 2), (4, 4), (2, 6), (12, 8), (13, 9), (11, 6), (6, 12), (7, 13), (8, 12), (4, 13)):
        cantuta(p, x, z)
    banco(p, 4, y, 6, "east", "spruce"), banco(p, 4, y, 8, "east", "spruce"), banco(p, 10, y, 6, "west", "spruce"), banco(p, 7, y, 10, "north", "spruce")
    p.por(1, y, 9, "beehive[facing=north,honey_level=3]")
    for x in range(1, 14):
        for z in range(1, 14):
            if p.ver(x, C, z) is None:
                canteiro(p, x, z, x, z, y, "red_tulip*3|allium*3|azure_bluet*2|orange_tulip|short_grass*5|tall_dry_grass*2", 9, .6)
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 1)
    capim(p, 12)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 10, y, 7)
    return p.fechar()


def casa_da_erveira(c):
    """A casa de quem conhece erva: muña para a barriga, camomila para dormir. Tudo secando de cabeça para baixo no alpendre."""
    p, y, k = Peca(13, 15, 16), C + 1, E.cores.index(c)
    caixa(p, 1, 6, 11, 12, alto=4)
    t = Telhado(E, ICHU, ICHU)
    t.duas_aguas(0, 12, 3, 13, y + 3, "bteeEe", "eEeE")
    t.oitao(p, (1, 11), range(6, 13), y + 4, ADOBE), t.oitao(p, range(1, 12), (6,), y + 4, ADOBE)
    t.por(p, [(x, z) for x in range(1, 12) for z in (6, 12)])
    p.encher((1, C, 1), (11, C, 5), E.ladrilho)
    for x in (1, 5, 11):
        p.por(x, y, 3, TALHADA).encher((x, y + 1, 3), (x, y + 2, 3), PAU + "[axis=y]")
    entrada(p, c, 7, 6, gente=0)
    janelinha(p, c, 10, y + 2, 6, "north"), p.por(1, y + 2, 9, E.vidro).por(11, y + 2, 9, E.vidro).por(4, y + 2, 12, E.vidro)
    mobiliar(p, E, c, (2, 7, 10, 11), y, [(7, 7)], 1, "ervas", comer)
    viga(p, E, 2, 10, y + 5, 9, 4, 8)
    # a banca, no alpendre
    banca(p, "benzedeira", 3, y, 4)
    p.por(2, y, 4, TALHADA).por(2, y + 1, 4, "potted_fern").por(4, y, 4, TALHADA).por(4, y + 1, 4, "potted_oxeye_daisy")
    for x, f in ((2, "hanging_roots"), (4, "hanging_roots"), (8, "hanging_roots"), (10, "hanging_roots")):
        p.por(x, y + 2, 4, f) if p.ver(x, y + 3, 4) else None
    banco(p, 9, y, 4, "north", "spruce"), banco(p, 10, y, 4, "north", "spruce")
    # as ervas, atrás e dos lados
    roca(p, 1, 14, 4, 14, C, ("potatoes[age=5]", "wheat[age=4]")), p.por(6, y, 14, "composter[level=6]").por(7, y, 14, "barrel[facing=up]"), jarros(p, y, (12, 8), (12, 9))
    for x, z, cor in ((0, 7, "green"), (0, 8, "lime"), (0, 9, "yellow"), (0, 10, "green")):
        p.por(x, y, z, cor + "_carpet")
    canteiro(p, 8, 14, 12, 15, y, "oxeye_daisy*4|azure_bluet*2|allium|fern*2", 7, .9)
    cantuta(p, 12, 2), p.por(7, C, 0, E.rua), lampiao(p, E, 0, y, 2), lampiao(p, E, 12, y, 4)
    capim(p, 14)
    p.marcar("ponto", 6, y, 2)
    return p.fechar()


def mutirao_da_corda(c):
    """A pracinha do mutirão: as cordas finas vêm de casa em casa, aqui viram corda grossa. Do lado, o batente novo da ponte sobe pedra por pedra."""
    p, y = Peca(17, 13, 17), C + 1
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 2 <= z <= 15 and acaso(x, 0, z, 5) < .92:
                p.por(x, C, z, E.pedra if z < 9 else E.rua)
    # a corda grossa, esticada de ponta a ponta entre dois mourões
    for x in range(3, 14):
        p.por(x, y, 6, "hay_block[axis=x]" if x % 3 else CORDA)
    for x in (2, 14):
        p.encher((x, C, 6), (x, y + 1, 6), PAU + "[axis=y]")
    for x in (4, 5, 6):
        servico(p, "obra", x, y, 6)
    # as finas, enroladas, e o capim que chegou
    for x, z in ((3, 4), (12, 4), (13, 4)):
        p.por(x, y, z, "hay_block[axis=y]").por(x, y + 1, z, CORDA + "_slab[type=bottom]")
    p.por(1, y, 8, "hay_block[axis=z]").por(1, y, 9, "hay_block[axis=z]").por(1, y + 1, 9, "hay_block[axis=x]").por(2, y, 9, "hay_block[axis=x]").por(2, y, 10, "water_cauldron[level=3]")
    # o batente novo
    altura = lambda x, z: 4 if z == 10 and x in (6, 10) else max(1, 4 - abs(x - 8) // 2 - (z - 10) // 2)
    for x in range(5, 12):
        for z in range(10, 14):
            borda = x in (5, 11) or z in (10, 13)
            if borda and not (z == 10 and 7 <= x <= 9):
                h = altura(x, z)
                p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + h - 1, z), PEDRA), servico(p, "obra", x, y, z)
    p.encher((6, y, 10), (6, y + 3, 10), TALHADA).encher((10, y, 10), (10, y + 3, 10), TALHADA).encher((6, C, 11), (10, C, 12), E.piso)
    p.por(7, y + 2, 10, "polished_andesite_stairs[facing=west,half=top]").por(9, y + 2, 10, "polished_andesite_stairs[facing=east,half=top]").encher((7, y + 3, 10), (9, y + 3, 10), TALHADA)
    p.encher((12, y, 11), (12, y + 1, 11), "scaffolding[distance=0,bottom=false]").encher((12, y, 12), (12, y + 1, 12), "scaffolding[distance=0,bottom=false]")
    cantaria(p, 14, y, 9, "stone_bricks", "andesite"), p.por(4, y, 12, "andesite").por(3, y, 12, "cobblestone").por(3, y, 13, "andesite").por(3, y + 1, 12, "stone")
    servico(p, "mina", 3, y, 12), servico(p, "mina", 3, y, 13)
    for x, lado in ((4, "south"), (5, "south"), (11, "south"), (10, "south")):
        banco(p, x, y, 2, lado, "spruce")
    banco(p, 15, y, 5, "west", "spruce"), banco(p, 1, y, 5, "east", "spruce")
    molle(p, 14, y, 14, 3), quenua(p, 2, y, 14, 2)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.pedra)
    capim(p, 15)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 4).marcar("ponto", 6, y, 8).marcar("ponto", 10, y, 8)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casinha_da_serra(c):
    """A casinha de pedra e adobe, de palha íngreme: cama, tear, fogão, e um manto na janela."""
    p, y, k = Peca(9, 14, 9), C + 1, E.cores.index(c)
    caixa(p, 1, 2, 7, 7, alto=3), palha(p, 1, 2, 7, 7, y + 3, "z", "eeE")
    trapezio(p, 4, y, 2), porta(p, 4, y, 2, "north", c.porta)
    for x, lado in ((1, "west"), (7, "east")):
        p.por(x, y + 1, 5, E.vidro)
    manta(p, 2, y + 2, 1, "north", k), manta(p, 6, y + 2, 1, "north", k + 1)
    cama(p, 3, y, 5, "south", c.pano)
    p.por(2, y, 6, "barrel[facing=up]").por(2, y + 1, 6, c.flores[0]).por(6, y, 6, "crafting_table").por(6, y, 5, "furnace[facing=west]").por(5, y, 6, "loom[facing=north]").por(4, y, 4, c.pano + "_carpet").por(4, y, 3, "white_carpet")
    p.encher((2, y + 3, 4), (6, y + 3, 4), PAU + "[axis=x]").por(4, y + 2, 4, "lantern[hanging=true]")
    p.encher((3, C, 0), (5, C, 1), E.pedra).por(1, y, 1, "potted_allium").por(7, y, 1, "potted_red_tulip")
    return p


def celeiro_de_pedra(c):
    """O celeiro redondo de pedra: o vento frio entra por baixo e a batata dura até a outra colheita."""
    p, y, k = Peca(9, 15, 9), C + 1, E.cores.index(c)
    for a, b in disco(2.5):
        p.encher((4 + a, 0, 5 + b), (4 + a, C, 5 + b), E.base)
    qollqa(p, c, 4, 5, y, 2.5, 4)
    p.encher((1, C, 1), (7, C, 2), E.pedra).encher((3, C, 0), (5, C, 0), E.pedra)
    p.por(1, y, 1, "barrel[facing=up]").por(7, y, 1, "composter[level=6]").por(7, y, 2, "decorated_pot").por(1, y, 2, "hay_block[axis=x]")
    for x in (0, 8):                                                            # o muro de pedra seca que segura o terreiro
        muro(p, [(x, z) for z in range(1, 6)], alto=1)
        p.por(x, y + 1, 1, E.luz + "[hanging=false]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:stony_peaks", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:meadow")
CASAS = dict(patio_de_pedra=patio_de_pedra, casa_de_dois_andares=casa_de_dois_andares, casa_do_tear=casa_do_tear, casa_dos_celeiros=casa_dos_celeiros)
GRANDES = dict(encosta_dos_celeiros=encosta_dos_celeiros, casas_da_canaleta=casas_da_canaleta)
MARCO = ponte_de_corda
TERREIRO = terreiro_dos_aneis
VERDES = dict(terracos_de_batata=terracos_de_batata, jardim_de_cantuta=jardim_de_cantuta)
BENZEDEIRA = casa_da_erveira
PRACINHA = mutirao_da_corda
PLANTAS = dict(casinha_da_serra=casinha_da_serra, celeiro_de_pedra=celeiro_de_pedra)
