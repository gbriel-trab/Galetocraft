"""Os Kassena, na savana entre Burkina Faso e Gana, hoje: casa de barro que os homens levantam e as mulheres pintam, em mutirão.

Três jeitos de casa: em oito (dois redondos colados, a dos avós), reta e de terraço (a do casal) e redonda de chapéu de palha (a de quem mora só).
Os desenhos são só geometria e cuia, feitos aqui (ferramentas/gerar_barro.py): não copiam a parede de ninguém. Ficam de fora a corte de Tiébélé e
o que nela é sagrado, flecha, estrela, lua, cobra, crocodilo e tartaruga. A pesquisa e os endereços estão na documentação do povo.
"""
from ..formas import cone, parede_redonda, porta_na_roda, terraco
from ..kit import *
from ..moveis_da_casa import comer_no_chao, mobiliar
from ..partes import bolhas, jarros, subida
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas

C = CHAO
BARRO, PAU, FORQUILHA, CAPA = "packed_mud", "stripped_spruce_log", "spruce_fence", "mud_brick_slab[type=bottom]"
PALHA = Telha("oak*3|bamboo_mosaic")


# ------------------------------------------------------------------ a pintura
def pinta(desenho):
    return "galetocraft:barro_pintado[desenho=%s]" % desenho


def _grande(cor, bico=False):
    """Um triângulo de quatro blocos de largura e dois de altura, em duas fileiras; de bico, aponta para baixo."""
    beira, cheia = ["branco", cor + "_%s_d", cor + "_%s_e", "branco"], [cor + "_%s_d", cor, cor, cor + "_%s_e"]
    ao = "cima" if bico else "baixo"
    fila = lambda l: tuple(t % ao if "%" in t else t for t in l)
    return (fila(beira), fila(cheia)) if bico else (fila(cheia), fila(beira))


def _losango(cor):
    """Um losango de dois por dois."""
    return (cor + "_cima_d", cor + "_cima_e"), (cor + "_baixo_d", cor + "_baixo_e")


# de baixo para cima, o que cada cor de casa leva: na parede reta (triângulo e losango grandes) e na parede redonda (um desenho por bloco)
RETA = ((("vermelho",), *_grande("preto"), ("raios",)),
        (("riscos",), *_losango("vermelho"), ("dentes",)),
        (("preto",), *_grande("vermelho", True), ("cuias",)),
        (("vermelho",), *_losango("preto"), ("asa",)))
REDONDA = ((("vermelho",), ("preto_ponta",), ("losangos",), ("riscos",)),
           (("riscos",), ("rede",), ("vermelho_ponta",), ("dentes",)),
           (("preto",), ("cuias",), ("raios",), ("vermelho",)),
           (("vermelho",), ("asa",), ("xadrez",), ("losangos",)))


def pintar(p, pontos, y, fileiras, k=0):
    """Pinta o que ali for barro liso, uma fileira de desenhos por altura. pontos: os (x, z) da esquerda para a direita de quem olha de fora."""
    for h, fila in enumerate(fileiras):
        for i, (x, z) in enumerate(pontos):
            if fila and (p.ver(x, y + h, z) or ("",))[0] == "minecraft:" + BARRO:
                p.por(x, y + h, z, pinta(fila[(i + k) % len(fila)]))
    return p


def face(x0, z0, x1, z1, lado):
    """Os lugares de uma parede reta, da esquerda para a direita de quem a olha de fora."""
    return dict(north=[(x, z0) for x in range(x1, x0 - 1, -1)], south=[(x, z1) for x in range(x0, x1 + 1)], west=[(x0, z) for z in range(z0, z1 + 1)], east=[(x1, z) for z in range(z1, z0 - 1, -1)])[lado]


def volta(lugares, cx, cz):
    """Os mesmos lugares, em roda."""
    return sorted(lugares, key=lambda q: -math.atan2(q[1] - cz, q[0] - cx))


def fachada(p, c, x0, x1, z, xporta, y=C + 1):
    """A frente de uma casa reta: o batente vermelho e, de cada lado da porta, triângulos ou losangos inteiros."""
    k = E.cores.index(c)
    for x in (xporta - 1, xporta + 1):
        p.encher((x, y, z), (x, y + 1, z), pinta("vermelho" if k != 3 else "preto"))
    p.encher((xporta - 1, y + 2, z), (xporta + 1, y + 2, z), PAU + "[axis=x]")
    pintar(p, [(x, z) for x in range(x1, xporta + 1, -1)], y, RETA[k]), pintar(p, [(x, z) for x in range(xporta - 2, x0 - 1, -1)], y, RETA[k])
    pintar(p, [(x, z) for x in (xporta + 1, xporta, xporta - 1)], y + 3, RETA[k][3:])


# ------------------------------------------------------------------ partes
def caixa(p, x0, z0, x1, z1, y=C + 1, alto=4):
    """Um cômodo reto de barro, com o pé de pedra. Por dentro fica ar."""
    alicerce(p, E, x0, z0, x1, z1, y - 1)
    p.encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), E.piso).encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air").paredes((x0, y, z0), (x1, y + alto - 1, z1), BARRO)


def teto(p, x0, z0, x1, z1, y, vaos=()):
    """O terraço onde se seca o milhete e se dorme no calor."""
    terraco(p, E, x0, z0, x1, z1, y, BARRO, BARRO, "mud_brick", vaos)
    p.limpar((x0, y + 1, z0), (x1, y + 4, z1))


def entrada(p, c, x, z, lado="north", y=C + 1, gente=1, porta_=0):
    porta(p, x, y, z, lado, c.porta)
    d = PASSO[lado]
    capacho(p, x + d[0], y, z + d[1], lado, gente, porta_)


def fresta(p, x, y, z):
    """Janela kassena: uma fresta baixa e larga, que deixa entrar a luz e segura o calor lá fora."""
    p.por(x, y, z, CAPA)


def furo(p, *onde, y=C + 5):
    """O furo do teto, por onde desce a luz e sobe a fumaça. Na chuva, tampa-se com um pote."""
    for x, z in onde:
        p.por(x, y, z, "acacia_trapdoor[facing=north,half=top,open=false]")


def vao(p, x, z, y=C + 1):
    p.encher((x, y, z), (x, y + 1, z), "air")


def escada_de_mao(p, x, z, lado, y=C + 1, alto=5):
    """Encostada numa parede: lado é para onde ela olha."""
    for h in range(y, y + alto):
        p.por(x, h, z, "ladder[facing=%s]" % lado)


def palha(p, cx, cz, y, r, aba=1):
    """O chapéu de palha amarrado na ponta. Devolve a altura livre em cima dela."""
    alto = cone(p, E, cx, cz, y, r, "medio", PALHA, aba)
    p.por(cx, alto - 1, cz, "air").por(cx, alto - 2, cz, PALHA.laje("bottom"))
    return alto - 1


def celeiro(p, c, cx, cz, r=1.5, alto=3, y=C + 1, k=None, chapeu_=True):
    """O celeiro da família: um pote de barro do tamanho de um quarto, em cima de pedras (o rato não sobe) e de chapéu de palha.

    A boca fica no alto, virada para o norte. k: a pintura dele. Devolve a altura livre em cima da ponta.
    """
    k = E.cores.index(c) if k is None else k
    beira = aro(r)
    for x, z in beira:
        p.por(cx + x, C, cz + z, E.piso)
        if (abs(x) == abs(z) or 0 in (x, z)) if r > 2 else abs(x) == abs(z):
            p.por(cx + x, y, cz + z, "granite" if x == 0 and z < 0 else "granite_wall")
    dentro = disco(r) - beira
    for x, z in dentro:
        p.por(cx + x, C, cz + z, E.piso).por(cx + x, y, cz + z, "granite" if r < 2 else "air")
    for x, z in disco(r):
        p.por(cx + x, y + 1, cz + z, BARRO)
    for h in range(2, alto + 1):
        for x, z in disco(r):
            p.por(cx + x, y + h, cz + z, BARRO if (x, z) in beira else "hay_block[axis=y]")
    pintar(p, volta([(cx + x, cz + z) for x, z in beira], cx, cz), y + 1, (REDONDA[k] * 2)[:alto], 0)
    n = int(r)
    p.por(cx, y + alto, cz - n - 1, "acacia_trapdoor[facing=north,half=bottom,open=true]").por(cx, y + alto, cz - n, "hay_block[axis=z]")
    if chapeu_:
        return palha(p, cx, cz, y + alto + 1, r)
    return y + alto + 1


def galinheiro(p, cx, cz, y=C + 1, k=0):
    """O galinheiro de cone, menor que gente: uma portinha embaixo e a ponta fechada com uma pedra."""
    for x, z in disco(1.5):
        p.por(cx + x, C, cz + z, E.piso).por(cx + x, y, cz + z, BARRO)
        if (x, z) != (0, 0) and 0 in (x, z):
            p.por(cx + x, y + 1, cz + z, "mud_brick_stairs[facing=%s]" % {(0, -1): "south", (0, 1): "north", (1, 0): "west", (-1, 0): "east"}[x, z])
        elif x and z:
            p.por(cx + x, y + 1, cz + z, CAPA)
    pintar(p, volta([(cx + x, cz + z) for x, z in aro(1.5)], cx, cz), y, (("dentes", "asa", "pegadas", "cuias")[k % 4:][:1],))
    p.por(cx, y + 1, cz, BARRO).por(cx, y + 2, cz, CAPA).por(cx, y, cz, "hay_block[axis=y]").por(cx, y, cz - 1, "acacia_trapdoor[facing=north,half=bottom,open=true]")


def pedra_de_moer(p, x, z, n, eixo="x", y=C + 1):
    """O balcão de barro com as pedras de moer em fila: cada mulher da casa tem a sua."""
    for i in range(n):
        a, b = (x + i, z) if eixo == "x" else (x, z + i)
        p.por(a, y, b, BARRO).por(a, y + 1, b, ("stone", "polished_blackstone")[i % 2] + "_pressure_plate")


def fogo_de_chao(p, x, z, y=C + 1):
    """Três pedras e a panela: a cozinha do quintal."""
    p.por(x, y, z, "campfire[lit=true,signal_fire=false]").por(x + 1, y, z, "granite_slab[type=bottom]").por(x - 1, y, z, "granite_slab[type=bottom]").por(x, y, z + 1, "granite_slab[type=bottom]")


def esteira(p, x0, z0, x1, z1, y, grao="yellow*3|orange"):
    """Uma esteira no chão com o grão espalhado para secar."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
                p.por(x, y, z, ("brown" if x in (x0, x1) or z in (z0, z1) else sortear(grao, acaso(x, y, z, 5))) + "_carpet")


def cabacas(p, y, *onde):
    """Cabaças secando no chão."""
    for i, (x, z) in enumerate(onde):
        p.por(x, y, z, ("pumpkin", "melon")[i % 2] if i % 3 else "pumpkin")


def muro(p, pontos, y=C + 1, alto=2, desenho=None):
    """O muro que abraça a casa da família: barro com capa, e o desenho de um bloco no alto dele. pontos: da esquerda para a direita, de fora."""
    for i, (x, z) in enumerate(pontos):
        p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + alto - 1, z), BARRO).por(x, y + alto, z, CAPA)
    if desenho:
        pintar(p, pontos, y, desenho)


def coluna_pintada(p, x, z, alto, k=0, y=C + 1):
    """Um pilar redondo, em cruz de cinco blocos, com as barras pintadas em volta."""
    lugares = [(x, z)] + [(x + a, z + b) for a, b in PASSO.values()]
    for a, b in lugares:
        p.encher((a, 0, b), (a, C, b), E.base).encher((a, y, b), (a, y + alto - 1, b), BARRO)
    pintar(p, lugares[1:], y, (REDONDA[k] * 3)[:alto])


# ------------------------------------------------------------------ as árvores da savana
def _folha(p, x, y, z, folha):
    if p.dentro(x, y, z) and p.ver(x, y, z) is None and not p.na_roda(x, z):
        p.por(x, y, z, folha)


def _pau(p, x, y, z, bloco):
    if p.dentro(x, y, z) and (p.ver(x, y, z) is None or p.ver(x, y, z)[0].endswith("_leaves")) and not p.na_roda(x, z):
        p.por(x, y, z, bloco)


def copa_chata(p, x, y, z, r, s, folha="acacia_leaves[persistent=true]"):
    """A copa da savana: um prato de folhas, com outro menor em cima."""
    for a, b in disco(r):
        if math.hypot(a, b) < r - 1 or acaso(x + a, y, z + b, s) > .28:
            _folha(p, x + a, y, z + b, folha)
    for a, b in disco(max(1, r - 1.4)):
        if math.hypot(a, b) < r - 2.2 or acaso(x + a, y + 1, z + b, s) > .3:
            _folha(p, x + a, y + 1, z + b, folha)


def acacia(p, x, y, z, s=0, alto=4):
    """A acácia: o tronco sobe torto para um lado e abre um prato largo de folhas; do outro lado, um galho com um prato menor, mais baixo."""
    lado = GIRO[s % 4]
    (dx, dz), eixo = PASSO[lado], "acacia_log[axis=%s]" % ("x" if PASSO[lado][0] else "z")
    p.encher((x, y, z), (x, y + alto - 2, z), "acacia_log[axis=y]")
    h = y + alto - 1
    _pau(p, x, h, z, "acacia_wood"), _pau(p, x + dx, h, z + dz, "acacia_wood"), _pau(p, x + dx, h + 1, z + dz, "acacia_log[axis=y]"), _pau(p, x + dx, h + 2, z + dz, "acacia_wood")
    copa_chata(p, x + dx, h + 2, z + dz, 3.4 if alto > 4 else 2.9, s)
    if s % 3:
        _pau(p, x - dx, h, z - dz, eixo), _pau(p, x - 2 * dx, h, z - 2 * dz, "acacia_wood")
        copa_chata(p, x - 2 * dx, h + 1, z - 2 * dz, 1.6, s + 1)


def karite(p, x, y, z, s=0, alto=4):
    """O karité, a árvore da manteiga: casca grossa e escura e copa redonda e fechada."""
    p.encher((x, y, z), (x, y + alto - 1, z), "dark_oak_wood")
    for (dx, dz), h in zip(PASSO.values(), (0, 1, 0, 1)):
        if acaso(x + dx, y, z + dz, s) < .6:
            _pau(p, x + dx, y + alto - 1 + h, z + dz, "dark_oak_wood")
    for a in range(-3, 4):
        for b in range(-3, 4):
            for h in range(-1, 4):
                d = (a / 2.9) ** 2 + (b / 2.9) ** 2 + ((h - 1) / 2.2) ** 2
                if d < .7 or d < 1.05 and acaso(x + a, y + h, z + b, s) > .4:
                    _folha(p, x + a, y + alto + h, z + b, "oak_leaves[persistent=true]" if acaso(x + a, h, z + b, s + 3) < .8 else "mangrove_leaves[persistent=true]")


def baoba(p, x, y, z, s=0, alto=7):
    """O baobá: tronco gordo como uma casa, galhos curtos no alto e um tufo de folha na ponta de cada um."""
    for h in range(-1, alto + 1):
        for a, b in disco(1.5 if h < alto - 1 else 1):
            if h >= alto - 3 and abs(a) == abs(b) == 1 and acaso(x + a, h, z + b, s) < .5:
                continue
            p.por(x + a, y + h, z + b, "acacia_wood" if h >= 0 else "rooted_dirt")
    for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2)):                              # as raízes
        if acaso(x + a, y, z + b, s) < .6:
            _pau(p, x + a, y, z + b, "acacia_wood")
    for i, (dx, dz) in enumerate(((1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1))):
        n = 2 + (i + s) % 2
        for j in range(1, n + 1):
            _pau(p, x + dx * (j if dx and dz else j + 1), y + alto - 1 + j // 2 + (i % 2), z + dz * (j if dx and dz else j + 1), "acacia_wood")
        a, b, h = x + dx * (n if dx and dz else n + 1), z + dz * (n if dx and dz else n + 1), y + alto + n // 2 + i % 2
        for e, f in disco(1.5):
            if (e, f) == (0, 0) or acaso(a + e, h, b + f, s + i) < .7:
                _folha(p, a + e, h, b + f, "acacia_leaves[persistent=true]")
        _folha(p, a, h + 1, b, "acacia_leaves[persistent=true]")


def secos(p, s, cheio=.4, y=C + 1):
    """O capim da savana onde o lote não pôs nada."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "coarse_dirt" if acaso(x, 0, z, s) < .2 else "grass_block").por(x, y, z, sortear("short_dry_grass*5|tall_dry_grass*4|short_grass*4|bush", acaso(x, y, z, s + 9)))


def terreno(p, x0, z0, x1, z1, s=4, cheio=.93):
    """O chão batido e varrido de quintal, com a beira gasta."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, C, z) is None and (x0 < x < x1 and z0 < z < z1 or acaso(x, 0, z, s) < cheio - .35) and acaso(x, 1, z, s) < cheio:
                p.por(x, C, z, E.rua)


def galo(p, x, y, z):
    """O galo do telhado, em cima de um bloco inteiro."""
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


# ------------------------------------------------------------------ o largo, a feira e a entrada
BALCAO = dict(bodega="dentes", quitutes="cuias", racao="pegadas", ferraria="riscos", raizes="rede", armarinho="xadrez", olaria="losangos", barbearia="raios", cordel="asa", garimpo="preto_ponta", botequim="vermelho_ponta")
MERCADORIAS = dict(
    bodega=dict(t1="hay_block[axis=x]", t3="", f1=("barrel[facing=up]", "=bamboo,bowl,bamboo"), f2=("composter[level=8]",), f3=("composter[level=4]",), l="bamboo_mosaic", r="barrel[facing=up]"),
    quitutes=dict(t1="=galetocraft:to_com_quiabo,bread,galetocraft:to_com_quiabo", t3="flower_pot", f1=("smoker[facing=north,lit=true]", "=bowl,,bowl"), f2=("barrel[facing=up]",), l="pumpkin", r="decorated_pot"),
    racao=dict(t3="", l="composter[level=5]", r="hay_block[axis=y]"),
    ferraria=dict(c1="crafting_table", c3="fletching_table", f1=("acacia_door[facing=south,half=lower,hinge=left,open=false]", "acacia_door[facing=south,half=upper,hinge=left,open=false]"), f2=("smithing_table",),
        f3=("stripped_acacia_log[axis=x]", "stripped_acacia_log[axis=x]"), l="acacia_log[axis=z]", r="barrel[facing=up]"),
    raizes=dict(t1="potted_acacia_sapling", t3="potted_dead_bush", f1=("barrel[facing=up]", "=honey_bottle,bowl,honey_bottle"), f3=("barrel[facing=up]", "potted_acacia_sapling"), l="decorated_pot", r="bush", pendura=()),
    armarinho=dict(t1="white_carpet", t3="blue_carpet", f1=("blue_wool", "white_wool"), f3=("white_wool", "blue_wool"), l="white_wool", r="black_wool"),
    olaria=dict(t1="flower_pot", t3="decorated_pot", f1=("decorated_pot", ""), f2=("terracotta", "flower_pot"), f3=("packed_mud", "decorated_pot"), l="decorated_pot", r="packed_mud"),
    barbearia=dict(t1="potted_dead_bush", t3="candle[candles=2,lit=false]", poste=(), f1=("packed_mud", "=black_wool,brown_wool,black_wool"), f3=("packed_mud", "=brown_wool,black_wool,brown_wool"),
        l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"),
    cordel=dict(t1="=bamboo,stick,bamboo", t3="candle[candles=3,lit=false]", f1=("note_block", "=paper,bamboo,paper"), f3=("note_block", "decorated_pot"), l="note_block", pendura=()),
    garimpo=dict(t1="flower_pot", t3="", f1=("terracotta", "=red_dye,white_dye,black_dye"), f2=("red_terracotta",), f3=("white_terracotta", "=white_dye,red_dye,black_dye"), l="black_terracotta", r="water_cauldron[level=2]"),
    botequim=dict(t1="=bowl,bowl,bowl", t3="potted_dead_bush", f1=("decorated_pot",), f3=("water_cauldron[level=3]",), l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"))


def palhoca(e, oficio):
    """A banca kassena: quatro forquilhas de acácia, chapéu de palha e o balcão de barro com o desenho do ofício."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    for x in (1, 3):
        p.por(x, 0, 1, pinta(BALCAO[oficio])) if oficio != "ferraria" else None
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), FORQUILHA)
    for x in range(5):
        for z in range(4):
            fora = x in (0, 4) or z in (0, 3)
            p.por(x, 3, z, PALHA.laje("bottom" if fora else "top"))
            if not fora and x == 2 or z in (1, 2) and 0 < x < 4:
                p.por(x, 4, z, PALHA.laje("bottom"))
    p.por(2, 2, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


_TERRA = mistura("packed_mud*4|mud_bricks|coarse_dirt")


def _pintura(x, z, d):
    """O largo da cidade: a mesma pintura da parede, no chão. Vinte dentes pretos em volta da roda, entre dois aros vermelhos."""
    if not 9.8 < d < 15.6:
        return _TERRA(x, 0, z)
    if d < 10.8 or d > 14.7:
        return "red_terracotta"
    aqui = math.atan2(z, x) / (2 * math.pi) * 20 % 1
    return "black_terracotta" if abs(aqui - .5) * 2 < 1.05 - (d - 10.8) / 3.9 else "white_terracotta"


def poco_pintado(p, e, x, y, z):
    """A fonte da cidade: o poço de borda pintada, com um chapéu de palha para a água ficar fresca."""
    beira = aro(2.5)
    for a, b in disco(2.5):
        p.por(x + a, y - 1, z + b, BARRO).por(x + a, y, z + b, BARRO if (a, b) in beira else "water")
    pintar(p, volta([(x + a, z + b) for a, b in beira], x, z), y, (("losangos",),))
    for a, b in ((-2, -1), (2, -1), (-2, 1), (2, 1)):
        p.encher((x + a, y + 1, z + b), (x + a, y + 3, z + b), FORQUILHA)
    alto = palha(p, x, z, y + 4, 2.5)
    p.encher((x, y + 2, z), (x, y + 4, z), "iron_chain[axis=y]").por(x, y + 1, z, "decorated_pot")
    p.por(x, alto - 1, z, BARRO), galo(p, x, alto, z)
    for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)):
        p.por(x + a, y, z + b, "decorated_pot")


def pilao(p, e, x, y, z):
    """No largo do sítio descansa o pilão: o tronco cavado, os feixes de milhete e as cabaças secando."""
    p.por(x, y, z, "composter[level=5]").por(x + 2, y, z, "composter[level=7]").encher((x, y + 1, z), (x, y + 2, z), "bamboo_fence").encher((x + 2, y + 1, z), (x + 2, y + 2, z), "bamboo_fence")
    p.por(x - 1, y, z - 1, "hay_block[axis=x]").por(x - 1, y, z + 1, "hay_block[axis=z]").por(x - 1, y + 1, z - 1, "hay_block[axis=x]").por(x + 1, y, z + 1, "pumpkin").por(x + 3, y, z + 1, "decorated_pot").por(x + 3, y, z - 1, "pumpkin")


def porteira(e, calcada=False):
    """Dois pilares redondos pintados, de chapéu de palha, a trave entre eles e o muro da vila descendo para os lados."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for x in (4, 12):
        coluna_pintada(p, x, T, 5, 0 if x == 4 else 3)
        palha(p, x, T, C + 6, 1.5)
    p.encher((6, C + 5, T), (10, C + 5, T), PAU + "[axis=x]").encher((6, C + 6, T), (10, C + 6, T), PALHA.laje("bottom"))
    placa(p, 8, C + 4, T, "north")
    for x in (6, 10):
        p.por(x, C + 4, T, e.luz + "[hanging=true]")
    for x0, d in ((2, -1), (14, 1)):
        muro(p, [(x0 + d * i, T) for i in range(3) if 0 <= x0 + d * i < 17][::-1 if d < 0 else 1], alto=2, desenho=(("vermelho",), ("dentes",)))
    galinheiro(p, 14, 11, k=2), acacia(p, 2, C + 1, 11, 1, 5), acacia(p, 14, C + 1, 3, 3, 5)
    jarros(p, C + 1, (3, 5), (13, 5)), cabacas(p, C + 1, (4, 10), (5, 11))
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    secos(p, 16)
    return saida_da_entrada(p, e)


E = Estilo(
    id="kassena",
    cores=[Cor("red_terracotta", "acacia_door", "acacia_trapdoor", ("potted_acacia_sapling", "potted_orange_tulip", "potted_dead_bush"), "white"),
           Cor("black_terracotta", "mangrove_door", "mangrove_trapdoor", ("potted_red_tulip", "potted_acacia_sapling", "potted_dandelion"), "blue"),
           Cor("white_terracotta", "acacia_door", "acacia_trapdoor", ("potted_orange_tulip", "potted_dead_bush", "potted_red_tulip"), "red"),
           Cor("brown_terracotta", "jungle_door", "jungle_trapdoor", ("potted_dandelion", "potted_acacia_sapling", "potted_orange_tulip"), "yellow")],
    parede=BARRO,
    telha=PALHA, cumeeira=PALHA,
    madeira="spruce", esteio=PAU,
    base=mistura("granite*2|packed_mud*2|mud_bricks"),
    piso=mistura("packed_mud*3|mud_bricks*2"),
    ladrilho=BARRO,
    muro=BARRO, capa="mud_brick", vidro="spruce_fence", movel="spruce",
    rua=mistura("packed_mud*3|coarse_dirt*2"),
    pedra=mistura("packed_mud*3|mud_bricks*2|granite"),
    roda=mistura("packed_mud*5|coarse_dirt"), risco="red_terracotta", aro="red_terracotta",
    praca=_pintura,
    terra="coarse_dirt",
    jardim="short_dry_grass*3|tall_dry_grass*2|short_grass*4|orange_tulip|dandelion*2",
    arbusto="bush*3|azalea",
    moita="bush*2|tall_dry_grass",
    mato="short_dry_grass*4|tall_dry_grass*4|short_grass*4|bush",
    beira="short_dry_grass*4|tall_dry_grass*3|short_grass*4|orange_tulip|dandelion|bush",
    mureta="granite*2|packed_mud*2|mud_bricks",
    sebe="acacia_leaves[persistent=true]*3|oak_leaves[persistent=true]",
    pe="granite_wall", guia="mud_brick*3|granite",
    degrau="mud_brick_stairs", degrau_da_cidade="mud_brick_stairs", aterro="coarse_dirt", arrimo="granite", ponte="acacia_planks", estaca="acacia_log",
    arvore=lambda p, x, y, z, s: acacia(p, x, y, z, s, 5),
    sombra=lambda p, x, y, z, s: karite(p, x, y, z, s),
    alta=lambda p, x, y, z, s: acacia(p, x, y, z, s, 6),
    parado=pilao, porteira=porteira, fonte=poco_pintado, barraca=palhoca, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_em_oito(c):
    """A casa dos avós, a mais antiga e a mais pintada: dois redondos colados. No da frente se conversa; no de trás se dorme e se mói o grão."""
    p, y, k = Peca(13, 13, 18), C + 1, E.cores.index(c)
    rodas = [(5, 6, 4.5), (5, 13, 3.5)]
    dentro = bolhas(p, E, rodas, y, 4, BARRO)
    tudo = {(cx + x, cz + z) for cx, cz, r in rodas for x, z in disco(r)}
    casca = tudo - dentro
    pintar(p, volta(casca, 5, 9), y, REDONDA[k])
    # o terraço, na mesma forma
    for x, z in tudo:
        p.por(x, y + 4, z, BARRO)
        if (x, z) in casca:
            p.por(x, y + 5, z, BARRO).por(x, y + 6, z, CAPA)
    entrada(p, c, 5, 2, gente=2)
    p.encher((4, y + 2, 2), (6, y + 2, 2), PAU + "[axis=x]")
    # por dentro: a meia parede que separa os dois redondos, com a passagem baixa
    for x in range(1, 10):
        if (x, 10) in dentro:
            p.encher((x, y, 10), (x, y + 3, 10), BARRO)
    vao(p, 4, 10)
    for x, z in ((1, 5), (9, 5)):
        fresta(p, x, y + 2, z)
    frente, fundo = {q for q in dentro if q[1] < 10}, {q for q in dentro if q[1] > 10}
    pedra_de_moer(p, 7, 12, 3, "z")
    mobiliar(p, E, c, frente, y, [(5, 3), (4, 9)], 0, "barro", comer_no_chao)
    mobiliar(p, E, c, fundo, y, [(4, 11)], 2, "ervas", None, prateleiras=1, tapete_=False)
    luz(p, 5, y + 4, 6), luz(p, 5, y + 4, 13), furo(p, (3, 5), (7, 7), (4, 12), (6, 14))
    # sobe-se por fora
    escada_de_mao(p, 1, 13, "west"), p.encher((2, y + 5, 13), (2, y + 6, 13), "air")
    esteira(p, 3, 5, 6, 7, y + 5), jarros(p, y + 5, (5, 15), (4, 15), (6, 15)), p.por(4, y + 5, 12, "hay_block[axis=x]").por(6, y + 5, 12, "hay_block[axis=z]").por(7, y + 5, 4, "decorated_pot")
    # o quintal do lado: celeiro, banco e potes
    terreno(p, 0, 0, 12, 17)
    celeiro(p, c, 10, 14, 1.5, 3)
    banco(p, 11, y, 4, "west", "mud_brick"), banco(p, 11, y, 5, "west", "mud_brick"), jarros(p, y, (11, 7), (11, 8), (12, 8)), cabacas(p, y, (1, 11), (0, 11), (0, 10))
    lampiao(p, E, 10, y, 1), p.por(1, C, 1, "coarse_dirt").por(1, y, 1, "bush")
    secos(p, 3)
    p.marcar("ponto", 5, y, 0).marcar("ponto", 9, y, 11)
    return p.fechar()


def casa_reta(c):
    """A casa do casal novo: um cômodo comprido de frente pintada, a escada de barro por fora e, no terraço, o milhete secando."""
    p, y = Peca(13, 13, 17), C + 1
    caixa(p, 1, 2, 11, 9)
    fachada(p, c, 1, 11, 2, 6)
    k = E.cores.index(c)
    pintar(p, face(1, 3, 1, 9, "west"), y, (RETA[k][0], (), (), RETA[k][3])), pintar(p, face(11, 3, 11, 9, "east"), y, (RETA[k][0], (), (), RETA[k][3]))
    pintar(p, face(1, 9, 11, 9, "south"), y, (RETA[k][0],))
    teto(p, 1, 2, 11, 9, y + 4, [(9, 9)])
    entrada(p, c, 6, 2, gente=2)
    fresta(p, 1, y + 2, 5), fresta(p, 11, y + 2, 5), fresta(p, 7, y + 2, 9)
    porta(p, 3, y, 9, "south", c.porta), porta_de_tras(p, 3, y, 10)
    p.encher((8, y, 3), (8, y + 3, 8), BARRO), vao(p, 8, 4)
    mobiliar(p, E, c, (2, 3, 7, 8), y, [(6, 3), (3, 8), (7, 4)], 0, "costura", comer_no_chao)
    cama(p, 9, y, 7, "south", c.pano), cama(p, 10, y, 7, "south", "white"), bau(p, 10, y, 3, "west"), p.por(10, y, 4, "barrel[facing=up]").por(10, y + 1, 4, c.flores[0])
    luz(p, 4, y + 4, 5), luz(p, 9, y + 4, 5), furo(p, (3, 7), (6, 5), (10, 5))
    # o quintal murado, com a cozinha de três pedras
    for q in (face(0, 10, 12, 16, "west"), face(0, 10, 12, 16, "south"), face(0, 10, 12, 16, "east")):
        muro(p, q, alto=1)
    p.encher((1, C, 10), (11, C, 15), BARRO)
    subida(p, 5, y, 10, "east", 5, "mud_brick", BARRO)
    fogo_de_chao(p, 9, 14), pedra_de_moer(p, 1, 13, 3, "z"), jarros(p, y, (11, 13), (11, 12)), p.por(11, y, 15, "water_cauldron[level=3]").por(6, y, 15, "barrel[facing=up]").por(5, y, 15, "decorated_pot")
    # o terraço
    esteira(p, 3, 4, 6, 6, y + 5), p.por(8, y + 5, 4, "hay_block[axis=x]").por(9, y + 5, 4, "hay_block[axis=x]").por(9, y + 5, 5, "hay_block[axis=z]").por(2, y + 5, 8, "decorated_pot").por(3, y + 5, 8, "decorated_pot")
    # a frente
    terreno(p, 0, 0, 12, 1)
    banco(p, 2, y, 1, "north", "mud_brick"), banco(p, 3, y, 1, "north", "mud_brick"), jarros(p, y, (10, 1))
    lampiao(p, E, 12, y, 1)
    secos(p, 4)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 3, y, 12)
    return p.fechar()


def casa_redonda(c):
    """A casa de quem mora só: um redondo pintado, chapéu de palha até quase o chão e a rede de conversa debaixo da acácia."""
    p, y, k = Peca(13, 16, 15), C + 1, E.cores.index(c)
    dentro = parede_redonda(p, E, 6, 7, 4.5, y, 4, BARRO)
    pintar(p, volta([(6 + x, 7 + z) for x, z in aro(4.5)], 6, 7), y, REDONDA[k])
    x, z = porta_na_roda(p, 6, 7, 4.5, y, "north", c.porta)
    capacho(p, x, y, z, "north", 1)
    for a, b in ((2, 6), (10, 6), (6, 11)):
        fresta(p, a, y + 2, b)
    palha(p, 6, 7, y + 4, 4.5)
    p.encher((3, y + 4, 7), (9, y + 4, 7), PAU + "[axis=x]")
    luz(p, 5, y + 4, 7), luz(p, 7, y + 4, 7)
    mobiliar(p, E, c, dentro, y, [(6, 4)], 1, ("musica", "madeira", "barro", "leitura")[k], comer_no_chao)
    terreno(p, 0, 0, 12, 14)
    banco(p, 10, y, 1, "north", "spruce"), banco(p, 11, y, 1, "north", "spruce"), jarros(p, y, (2, 2), (1, 3)), lenha(p, 0, 9, 0, 11, y, 2, "acacia_log", "z"), cabacas(p, y, (11, 12), (12, 11), (12, 12))
    pedra_de_moer(p, 4, 13, 3), lampiao(p, E, 3, y, 0)
    secos(p, 5)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 9, y, 13)
    return p.fechar()


def patio_de_familia(c):
    """A casa da família inteira: três casinhas, dois celeiros e o galinheiro em roda, abraçados por um muro pintado, com o karité no meio."""
    p, y, k = Peca(17, 14, 21), C + 1, E.cores.index(c)
    p.encher((1, C, 2), (15, C, 19), E.rua)
    for lado in ("west", "south", "east", "north"):
        muro(p, face(0, 1, 16, 20, lado), desenho=(("vermelho",),) + ((RETA[k][3],) if lado == "north" else ()))
    for x in (7, 8, 9):
        p.encher((x, y, 1), (x, y + 2, 1), "air").por(x, C, 1, BARRO)
    for x in (6, 10):
        p.encher((x, y, 1), (x, y + 2, 1), BARRO), pintar(p, [(x, 1)], y, (("preto",), ("losangos",), ("dentes",))), p.por(x, y + 3, 1, "decorated_pot")
    # a casa reta do casal, no fundo à esquerda de quem entra
    caixa(p, 9, 13, 15, 18, alto=3), teto(p, 9, 13, 15, 18, y + 3)
    for x in (11, 13):
        p.encher((x, y, 13), (x, y + 1, 13), pinta("vermelho"))
    pintar(p, face(9, 13, 15, 18, "north"), y, (("riscos",), ("vermelho_ponta",), ("dentes",))), pintar(p, face(9, 13, 15, 18, "west"), y, (("riscos",), ("losangos",), ("dentes",)))
    entrada(p, c, 12, 13, gente=1, porta_=0)
    mobiliar(p, E, c, (10, 14, 14, 17), y, [(12, 14)], 2, "costura", None, prateleiras=1)
    luz(p, 12, y + 3, 15), furo(p, (11, 15), (13, 16), y=y + 3)
    escada_de_mao(p, 8, 16, "west", alto=4), esteira(p, 10, 14, 12, 16, y + 4), p.por(14, y + 4, 17, "decorated_pot").por(13, y + 4, 17, "hay_block[axis=x]").por(9, y + 4, 16, "air").por(9, y + 5, 16, "air")
    # as duas redondas, de palha
    d = parede_redonda(p, E, 4, 15, 3.5, y, 3, BARRO)
    pintar(p, volta([(4 + a, 15 + b) for a, b in aro(3.5)], 4, 15), y, (REDONDA[k][0], REDONDA[k][1], REDONDA[k][3]))
    a, b = porta_na_roda(p, 4, 15, 3.5, y, "north", E.cores[(k + 1) % 4].porta)
    capacho(p, a, y, b, "north", 1, 1)
    palha(p, 4, 15, y + 3, 3.5), p.encher((2, y + 3, 15), (6, y + 3, 15), PAU + "[axis=x]"), luz(p, 4, y + 3, 15)
    mobiliar(p, E, E.cores[(k + 1) % 4], d, y, [(4, 13)], 1, "pao", None, prateleiras=1)
    # os celeiros, o galinheiro, a cozinha e a sombra
    celeiro(p, c, 3, 5, 1.5, 3, k=(k + 1) % 4), celeiro(p, c, 13, 5, 1.5, 3, k=(k + 2) % 4), galinheiro(p, 14, 10, k=k)
    karite(p, 8, y, 8, k)
    pedra_de_moer(p, 1, 9, 3, "z"), jarros(p, y, (1, 7), (15, 7), (15, 8)), cabacas(p, y, (1, 18), (1, 19)), p.por(8, y, 19, "water_cauldron[level=3]").por(7, y, 19, "barrel[facing=up]").por(1, y, 12, "hay_block[axis=z]")
    banco(p, 7, y, 8, "west", "spruce"), banco(p, 9, y, 8, "east", "spruce")
    lampiao(p, E, 5, y, 0), lampiao(p, E, 11, y, 0)
    p.marcar("ponto", 8, y, 0).marcar("quintal", 8, y, 5).marcar("quintal", 11, y, 10)
    return p.fechar()


def porta_de_tras(p, x, y, z):
    p.por(x, y - 1, z, BARRO).marcar("porta", x, y, z, "south")


# ------------------------------------------------------------------ só na cidade
def fila_de_celeiros(c):
    """Os celeiros da cidade, um ao lado do outro, cada um com a pintura de uma família, e o chão batido onde se bate o milhete."""
    p, y, k = Peca(17, 16, 18), C + 1, E.cores.index(c)
    p.encher((0, C, 2), (16, C, 17), E.rua)
    for i, (x, z, r, h) in enumerate(((3, 13, 2.5, 5), (13, 13, 2.5, 5), (8, 14, 2.5, 6), (2, 6, 1.5, 3), (14, 6, 1.5, 3))):
        celeiro(p, c, x, z, r, h, k=(k + i) % 4)
        if r > 2:
            escada_de_mao(p, x, z - 3, "north", alto=h)
    # bate-se o milhete no meio
    for a, b in disco(3.5):
        p.por(8 + a, C, 7 + b, E.aro if (a, b) in aro(3.5) else "mud_bricks" if acaso(a, 0, b, 3) < .3 else BARRO)
    for x, z, h in ((8, 7, 2), (7, 7, 1), (8, 8, 1), (9, 7, 1), (8, 6, 1)):
        p.encher((x, y, z), (x, y + h - 1, z), "hay_block[axis=y]")
    p.por(10, y, 5, "composter[level=6]").por(6, y, 9, "composter[level=8]").por(11, y, 9, "composter[level=3]"), cabacas(p, y, (5, 5), (12, 9), (4, 9)), jarros(p, y, (0, 9), (0, 10), (16, 9), (16, 10))
    p.por(5, y, 10, "barrel[facing=up]").por(11, y, 10, "barrel[facing=up]").por(11, y + 1, 10, "barrel[facing=up]")
    muro(p, face(0, 2, 16, 17, "west")[2:], alto=1), muro(p, face(0, 2, 16, 17, "south"), alto=1), muro(p, face(0, 2, 16, 17, "east")[:-2], alto=1)
    banco(p, 4, y, 3, "south", "spruce"), banco(p, 5, y, 3, "south", "spruce"), banco(p, 11, y, 3, "south", "spruce"), banco(p, 12, y, 3, "south", "spruce")
    ladrilho(p, 8, C, 3, 2)
    lampiao(p, E, 5, y, 1), lampiao(p, E, 11, y, 1)
    secos(p, 7)
    p.marcar("ponto", 8, y, 1).marcar("ponto", 8, y, 4).marcar("ponto", 5, y, 7)
    return p.fechar()


def casas_do_terraco(c):
    """Duas casas retas, uma mais alta que a outra, de terraços que se encontram: de tarde, a conversa da rua inteira é lá em cima."""
    p, y, k = Peca(19, 15, 17), C + 1, E.cores.index(c)
    outra = E.cores[(k + 1) % 4]
    caixa(p, 0, 2, 10, 11, alto=4), caixa(p, 10, 2, 18, 9, alto=5)
    for cor, x0, x1, xp in ((c, 0, 9, 5), (outra, 10, 18, 14)):
        fachada(p, cor, x0, x1, 2, xp)
    pintar(p, face(0, 3, 0, 11, "west"), y, (RETA[k][0], (), (), RETA[k][3])), pintar(p, face(18, 3, 18, 9, "east"), y, (RETA[(k + 1) % 4][0], (), (), (), ("xadrez",)))
    teto(p, 0, 2, 10, 11, y + 4, [(10, z) for z in range(3, 9)] + [(8, 11)]), teto(p, 10, 2, 18, 9, y + 5, [(10, 6)])
    p.por(10, y + 4, 2, BARRO), pintar(p, face(10, 2, 18, 9, "north"), y + 4, (("xadrez",),))
    p.por(9, y + 5, 6, "mud_brick_stairs[facing=east]")
    entrada(p, c, 5, 2, gente=2, porta_=0), entrada(p, outra, 14, 2, gente=2, porta_=1)
    # a casa da esquerda
    p.encher((1, y, 7), (9, y + 3, 7), BARRO), vao(p, 3, 7)
    fresta(p, 0, y + 2, 5), fresta(p, 0, y + 2, 9), fresta(p, 18, y + 2, 6)
    porta(p, 2, y, 11, "south", c.porta), porta_de_tras(p, 2, y, 12)
    mobiliar(p, E, c, (1, 3, 9, 6), y, [(5, 3), (3, 6)], 0, "barro", comer_no_chao)
    mobiliar(p, E, c, (1, 8, 9, 10), y, [(3, 8), (2, 10)], 2, "costura", None)
    luz(p, 5, y + 4, 5), luz(p, 5, y + 4, 9), furo(p, (3, 4), (7, 5), (4, 9), (8, 9))
    # a casa da direita
    porta(p, 12, y, 9, "south", outra.porta), porta_de_tras(p, 12, y, 10)
    mobiliar(p, E, outra, (11, 3, 17, 8), y, [(14, 3), (12, 8)], 1, "madeira", comer_no_chao)
    luz(p, 13, y + 5, 6), luz(p, 16, y + 5, 5), furo(p, (12, 4), (15, 7), y=y + 5)
    # atrás: a escada, a cozinha e o quintal
    subida(p, 4, y, 12, "east", 5, "mud_brick", BARRO)
    for lado in ("west", "south", "east"):
        muro(p, [q for q in face(0, 10, 18, 16, lado) if p.ver(q[0], y, q[1]) is None], alto=1)
    p.encher((1, C, 13), (17, C, 15), BARRO), p.encher((9, C, 12), (17, C, 12), BARRO).encher((11, C, 10), (17, C, 11), BARRO).encher((1, C, 12), (3, C, 12), BARRO)
    fogo_de_chao(p, 14, 14), pedra_de_moer(p, 6, 15, 4), jarros(p, y, (17, 10), (17, 11), (1, 15)), p.por(17, y, 15, "water_cauldron[level=3]").por(10, y, 15, "barrel[facing=up]")
    # o terraço
    esteira(p, 2, 4, 6, 6, y + 5), jarros(p, y + 5, (1, 10), (2, 10)), p.por(4, y + 5, 9, "hay_block[axis=x]").por(5, y + 5, 9, "hay_block[axis=x]").por(17, y + 6, 8, "decorated_pot").por(17, y + 6, 7, "decorated_pot")
    esteira(p, 13, 4, 15, 6, y + 6, "red*2|orange")
    # a frente
    terreno(p, 0, 0, 18, 1)
    banco(p, 2, y, 1, "north", "mud_brick"), banco(p, 3, y, 1, "north", "mud_brick"), banco(p, 16, y, 1, "north", "mud_brick"), jarros(p, y, (9, 1), (17, 1)), p.por(10, y, 1, "barrel[facing=up]")
    lampiao(p, E, 0, y, 0), lampiao(p, E, 18, y, 0)
    secos(p, 8)
    p.marcar("ponto", 9, y, 0).marcar("ponto", 4, y, 0).marcar("quintal", 12, y, 13)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o celeiro que está sendo pintado
def celeiro_pintado(c):
    """O maior celeiro da vila, que se vê de longe. Metade da pintura deste ano já está pronta; na outra ainda estão o risco, o andaime e os potes de tinta."""
    p, y = Peca(21, 29, 19), C + 1
    cx, cz, r, pe, alto = 10, 10, 5.5, 2, 12
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 10) / 10.4, (z - 9.5) / 9.8) < 1:
                p.por(x, C, z, E.rua)
    beira = aro(r)
    em_roda = volta([(cx + a, cz + b) for a, b in beira], cx, cz)
    # os pés de pedra e o estrado
    for a, b in disco(r):
        p.por(cx + a, C, cz + b, "granite" if (a, b) in beira else BARRO).encher((cx + a, y, cz + b), (cx + a, y + pe - 1, cz + b), "air")
        p.por(cx + a, y + pe, cz + b, PAU + "[axis=x]" if b % 2 == 0 else "spruce_planks")
    for i, (x, z) in enumerate(em_roda):
        if i % 4 in (0, 1):
            p.encher((x, y, z), (x, y + pe - 1, z), "granite")
    for a, b in ((-2, -2), (2, -2), (-2, 2), (2, 2), (0, 0)):
        p.encher((cx + a, y, cz + b), (cx + a, y + pe - 1, cz + b), "granite")
    # o corpo, com um pouco de barriga, e o grão lá dentro
    base = y + pe + 1
    for h in range(alto):
        for a, b in disco(r):
            p.por(cx + a, base + h, cz + b, BARRO if (a, b) in beira else "air" if h > 5 else "hay_block[axis=y]")
    BARRAS = [("vermelho",), ("dentes",), ("preto",), ("preto_ponta",), ("losangos",), ("riscos",), ("vermelho",), ("rede",), ("raios",), ("cuias",), ("preto",), ("vermelho_ponta",)]
    n = len(em_roda)
    norte = min(range(n), key=lambda i: (em_roda[i][1], abs(em_roda[i][0] - cx)))
    ordem = em_roda[norte:] + em_roda[:norte]                                    # do meio da frente para a direita de quem olha
    for h, fila in enumerate(BARRAS):
        for i, (x, z) in enumerate(ordem):
            volta_ = (i / n + .5) % 1                                            # 0,5 no meio da frente; de 0 a 0,5 é a metade da esquerda
            pronta = volta_ < .5 + .02 * (h % 3) + (.1 if h < 3 else 0)
            if pronta:
                pintar(p, [(x, z)], base + h, (fila,))
            elif h < 9 + (i % 3 == 0):
                pintar(p, [(x, z)], base + h, (("rascunho",) if h > 1 else ("vermelho",),))
    # a boca lá no alto, com a escada
    for h in range(y, base + 9):
        p.por(cx, h, cz - 6, "ladder[facing=north]")
    for h in (y, y + 1, y + 2):
        p.por(cx, h, cz - 5, BARRO)
    p.encher((cx, base + 9, cz - 5), (cx, base + 10, cz - 5), "air").por(cx, base + 8, cz - 4, "hay_block[axis=y]").encher((cx - 1, base + 6, cz - 4), (cx + 1, base + 8, cz - 3), "hay_block[axis=y]")
    for k in (-1, 1):
        p.encher((cx + k, base + 9, cz - 5), (cx + k, base + 10, cz - 5), pinta("vermelho"))
    p.encher((cx - 1, base + 11, cz - 5), (cx + 1, base + 11, cz - 5), PAU + "[axis=x]")
    # o chapéu de palha
    p.encher((cx - 5, base + alto, cz), (cx + 5, base + alto, cz), PAU + "[axis=x]")
    alto_ = palha(p, cx, cz, base + alto, r, 2)
    p.por(cx, alto_ - 1, cz, BARRO), galo(p, cx, alto_, cz)
    # o andaime da metade que falta: três tablados e a gente do mutirão
    for x, z in ((16, 7), (16, 10), (16, 13), (17, 7), (17, 10), (17, 13)):
        p.encher((x, y, z), (x, base + 9, z), "scaffolding[distance=0,bottom=false]")
    for h in (base + 1, base + 5, base + 9):
        for x in (16, 17):
            for z in range(7, 14):
                p.por(x, h, z, "spruce_slab[type=top]")
        p.por(17, h + 1, 8, "decorated_pot" if h != base + 5 else "red_terracotta").por(17, h + 1, 12, "flower_pot" if h == base + 1 else "decorated_pot")
    for q in ((15, 7), (15, 10), (14, 14), (15, 13)):
        for h in (y + pe + 3, base + 4):
            if p.ver(q[0], h, q[1]) is not None:
                servico(p, "obra", q[0], h, q[1])
    # o pé da obra: tinta, pincel e quem olha
    for x, z, cor in ((18, 4, "red_terracotta"), (19, 5, "white_terracotta"), (18, 5, "black_terracotta")):
        p.por(x, y, z, cor), servico(p, "obra", x, y, z)
    p.por(17, y, 3, "water_cauldron[level=3]").por(19, y, 7, "barrel[facing=up]"), jarros(p, y, (18, 3), (19, 4), (4, 4), (3, 5))
    banco(p, 5, y, 2, "south", "spruce"), banco(p, 6, y, 2, "south", "spruce"), banco(p, 14, y, 2, "south", "spruce")
    cabacas(p, y, (2, 7), (2, 12), (1, 11)), p.por(3, y, 14, "hay_block[axis=x]").por(4, y, 15, "hay_block[axis=z]").por(3, y + 1, 14, "hay_block[axis=z]")
    ladrilho(p, 10, C, 2)
    lampiao(p, E, 8, y, 1), lampiao(p, E, 13, y, 1)
    secos(p, 9)
    p.marcar("ponto", 10, y, 1).marcar("ponto", 7, y, 3).marcar("ponto", 13, y, 3)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_da_asa(c):
    """O terreiro dos galinheiros de cone. No muro do fundo, a asa pintada: quem a vê olha para o céu e cuida dos pintinhos."""
    p, y = Peca(15, 13, 15), C + 1
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if d < 7.4:
                p.por(x, C, z, E.roda if d < 5.6 else E.aro if d < 6.5 else E.rua)
    # o muro do fundo, em curva, com a asa grande
    fundo = [(x, z) for x, z in volta([(7 + a, 7 + b) for a, b in aro(6.5)], 7, 7) if z >= 10]
    muro(p, fundo, alto=4)
    pintar(p, fundo, y, (("vermelho",), ("asa",), ("asa",), ("riscos",)))
    for i, (x, z) in enumerate(((3, 9), (11, 9), (7, 11))):
        galinheiro(p, x, z, k=i)
    # a sombra de palha com o poleiro
    poleiro(p, E, 7, y, 5, "north", 2)
    for x in range(4, 11):
        for z in range(3, 8):
            fora = x in (4, 10) or z in (3, 7)
            p.por(x, y + 3, z, PALHA.laje("bottom" if fora else "top"))
            if 5 < x < 9 and 4 <= z <= 6:
                p.por(x, y + 4, z, PALHA.laje("bottom"))
    for x, z in ((4, 3), (10, 3), (4, 7), (10, 7)):
        p.encher((x, y, z), (x, y + 2, z), FORQUILHA)
    p.por(5, y, 7, "hay_block[axis=x]").por(9, y, 7, "hay_block[axis=z]"), cabacas(p, y, (2, 6), (1, 7)), p.por(12, y, 6, "composter[level=5]").por(13, y, 7, "water_cauldron[level=3]").por(12, y, 7, "barrel[facing=up]"), jarros(p, y, (2, 7))
    banco(p, 2, y, 3, "east", "spruce"), banco(p, 2, y, 4, "east", "spruce")
    lampiao(p, E, 4, y, 1), lampiao(p, E, 10, y, 1)
    secos(p, 11)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 9)
    return p.fechar()


def roca_de_milhete(c):
    """A roça de milhete, mais alta que gente, com cabaça no meio e o jirau de onde as crianças espantam os passarinhos."""
    p, y = Peca(15, 15, 15), C + 1
    for x in range(15):
        for z in range(15):
            p.por(x, C, z, "coarse_dirt" if acaso(x, 0, z, 6) < .4 else BARRO) if z > 1 or 5 < x < 9 else None
    for x0, x1, plantas in ((1, 5, ("wheat[age=7]", "wheat[age=7]", None)), (9, 13, ("wheat[age=7]", "wheat[age=6]", None))):
        roca(p, x0, 3, x1, 7, C, plantas)
    roca(p, 1, 10, 5, 13, C, ("pumpkin_stem[age=7]", None))
    for x, z in ((2, 11), (4, 13), (4, 10)):
        p.por(x, C, z, "coarse_dirt").por(x, y, z, "pumpkin")
    roca(p, 11, 10, 13, 13, C, ("carrots[age=7]", "potatoes[age=7]"))
    # o jirau, com o chapéu de palha
    for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        p.encher((8 + a, y, 12 + b), (8 + a, y + 5, 12 + b), FORQUILHA)
    p.encher((7, y + 2, 11), (9, y + 2, 13), "spruce_planks")
    for h in range(y, y + 3):
        p.por(8, h, 11, "spruce_planks").por(8, h, 10, "ladder[facing=north]")
    p.por(7, y + 3, 12, FORQUILHA).por(9, y + 3, 12, FORQUILHA).por(8, y + 3, 13, FORQUILHA)
    palha(p, 8, 12, y + 6, 1.5)
    # quem colhe
    p.por(6, y, 3, "hay_block[axis=x]").por(8, y, 7, "composter[level=4]"), jarros(p, y, (6, 13), (6, 12)), p.por(8, y, 3, "barrel[facing=up]")
    banco(p, 3, y, 1, "north", "spruce"), banco(p, 4, y, 1, "north", "spruce")
    acacia(p, 13, y, 1, 0, 4)
    lampiao(p, E, 9, y, 1)
    secos(p, 13)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 4).marcar("ponto", 7, y, 9)
    return p.fechar()


def pomar_de_karite(c):
    """O pomar das mulheres: karités espalhados, a noz secando na esteira e, no canto, um baobá que ninguém sabe quantos anos tem."""
    p, y = Peca(15, 17, 15), C + 1
    for i, (x, z) in enumerate(((3, 5), (3, 12), (11, 4))):
        karite(p, x, y, z, i, 4)
    baoba(p, 10, y, 11, 3)
    p.encher((6, C, 0), (8, C, 6), E.rua)
    for x, z in ((5, 8), (6, 8), (7, 8), (5, 9), (6, 9), (7, 9)):
        p.por(x, C, z, E.rua).por(x, y, z, "brown_carpet" if (x + z) % 2 else "orange_carpet")
    for x, z in ((7, 7), (6, 7)):
        p.por(x, C, z, E.rua)
    p.por(4, y, 9, "composter[level=6]").por(4, y, 8, "barrel[facing=up]"), jarros(p, y, (5, 10), (6, 10)), cabacas(p, y, (13, 7), (12, 7))
    p.por(1, y, 9, "beehive[facing=north,honey_level=3]")
    banco(p, 5, y, 3, "east", "spruce"), banco(p, 5, y, 4, "east", "spruce"), banco(p, 9, y, 7, "west", "spruce")
    lampiao(p, E, 9, y, 1), lampiao(p, E, 5, y, 1)
    secos(p, 12, .5)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 5).marcar("ponto", 8, y, 7)
    return p.fechar()


def casa_do_karite(c):
    """A casa de quem cura com manteiga de karité e folha de baobá: varanda de palha com a banca, o pilão e as folhas secando."""
    p, y, k = Peca(13, 14, 16), C + 1, E.cores.index(c)
    dentro = parede_redonda(p, E, 6, 10, 4.5, y, 4, BARRO)
    pintar(p, volta([(6 + a, 10 + b) for a, b in aro(4.5)], 6, 10), y, REDONDA[k])
    a, b = porta_na_roda(p, 6, 10, 4.5, y, "north", c.porta)
    capacho(p, a, y, b, "north", 0)
    for x, z in ((2, 9), (10, 9), (6, 14)):
        fresta(p, x, y + 2, z)
    palha(p, 6, 10, y + 4, 4.5)
    p.encher((3, y + 4, 10), (9, y + 4, 10), PAU + "[axis=x]"), luz(p, 5, y + 4, 10), luz(p, 7, y + 4, 10)
    mobiliar(p, E, c, dentro, y, [(6, 7)], 1, "ervas", comer_no_chao)
    # a varanda
    p.encher((1, C, 1), (11, C, 5), BARRO)
    for x in range(1, 12):
        for z in range(1, 5):
            fora = x in (1, 11) or z == 1
            p.por(x, y + 3, z, PALHA.laje("bottom" if fora else "top"))
    for x in (1, 11):
        for z in (1, 4):
            p.encher((x, y, z), (x, y + 2, z), FORQUILHA)
    banca(p, "benzedeira", 3, y, 3)
    p.por(2, y, 3, pinta("rede")).por(2, y + 1, 3, "potted_acacia_sapling").por(4, y, 3, pinta("rede")).por(4, y + 1, 3, "flower_pot")
    banco(p, 9, y, 4, "north", "spruce"), banco(p, 10, y, 4, "north", "spruce")
    for x in (5, 8):
        p.por(x, y + 2, 3, E.luz + "[hanging=true]")
    # o quintal: o pilão da noz, a manteiga e as folhas
    terreno(p, 0, 6, 12, 15)
    p.por(0, y, 8, "composter[level=6]").por(0, y, 9, "barrel[facing=up]"), jarros(p, y, (12, 7), (12, 8), (0, 10)), cabacas(p, y, (12, 13), (12, 14))
    for x, z in ((1, 14), (2, 15), (1, 15), (0, 14), (0, 13)):
        p.por(x, y, z, "green_carpet" if x else "brown_carpet")
    p.por(12, y, 11, "beehive[facing=east,honey_level=3]").por(6, C, 0, E.rua)
    lampiao(p, E, 12, y, 1)
    secos(p, 14)
    p.marcar("ponto", 6, y, 2)
    return p.fechar()


def mutirao_da_pintura(c):
    """A pracinha do mutirão: a parede nova no meio, uma metade pintada e a outra no risco, os potes de tinta, a pedra de polir e muito palpite."""
    p, y = Peca(17, 14, 17), C + 1
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 2 <= z <= 15 and acaso(x, 0, z, 5) < .92:
                p.por(x, C, z, E.rua)
    # a casa nova: a frente já tem dona e desenho; do lado, ainda está subindo
    alicerce(p, E, 4, 7, 12, 13), p.encher((5, C, 8), (11, C, 12), E.piso)
    altura = lambda x, z: 4 if z == 7 else max(1, 4 - (z - 7) // 2 + (x == 4))
    for x in range(4, 13):
        for z in range(7, 14):
            if x in (4, 12) or z in (7, 13):
                h = altura(x, z)
                p.encher((x, y, z), (x, y + h - 1, z), BARRO)
                if h < 4 and acaso(x, 0, z, 9) < .5:
                    p.por(x, y + h, z, CAPA)
                servico(p, "obra", x, y, z)
    vao(p, 8, 7), p.encher((7, y + 2, 7), (9, y + 2, 7), PAU + "[axis=x]")
    pintar(p, [(x, 7) for x in (12, 11, 10, 9)], y, (("rascunho",),) * 4)
    pintar(p, [(x, 7) for x in (12, 11, 10, 9, 8)], y, (("vermelho",),))
    pintar(p, [(x, 7) for x in (7, 6, 5, 4)], y, RETA[0]), pintar(p, [(8, 7)], y + 3, (("raios",),))
    for x, z in ((11, 6), (13, 9)):
        p.encher((x, y, z), (x, y + 1, z), "scaffolding[distance=0,bottom=false]")
    p.por(6, y, 11, "barrel[facing=up]").por(10, y, 10, "crafting_table").por(11, y, 12, "hay_block[axis=x]")
    # as tintas, moídas na pedra e misturadas na água
    for x, z, cor in ((14, 8, "red_terracotta"), (15, 8, "white_terracotta"), (15, 9, "black_terracotta")):
        p.por(x, y, z, cor), servico(p, "mina", x, y, z)
    p.por(14, y, 11, "water_cauldron[level=3]").por(15, y, 11, "flower_pot").por(15, y, 12, "decorated_pot").por(14, y, 12, "stonecutter[facing=west]")
    pedra_de_moer(p, 2, 9, 4, "z"), jarros(p, y, (1, 14), (2, 14), (1, 13))
    for x, lado in ((4, "south"), (5, "south"), (11, "south"), (12, "south")):
        banco(p, x, y, 2, lado, "spruce")
    banco(p, 1, y, 5, "east", "spruce"), banco(p, 1, y, 6, "east", "spruce"), banco(p, 15, y, 5, "west", "spruce"), banco(p, 15, y, 6, "west", "spruce")
    karite(p, 2, y, 3, 6), acacia(p, 14, y, 3, 2, 4)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 3), E.rua), cabacas(p, y, (8, 15), (9, 15), (10, 14))
    secos(p, 15)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 3).marcar("ponto", 6, y, 5).marcar("ponto", 10, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casinha_pintada(c):
    """A casinha redonda, pintada em volta: cama, mesa e um chapéu de palha que não deixa entrar nem sol nem chuva."""
    p, y, k = Peca(9, 13, 9), C + 1, E.cores.index(c)
    dentro = parede_redonda(p, E, 4, 4, 3.5, y, 3, BARRO)
    pintar(p, volta([(4 + a, 4 + b) for a, b in aro(3.5)], 4, 4), y, (REDONDA[k][0], REDONDA[k][1], REDONDA[k][3]))
    porta(p, 4, y, 1, "north", c.porta)
    for x, z in ((1, 4), (7, 4)):
        fresta(p, x, y + 1, z)
    palha(p, 4, 4, y + 3, 3.5)
    p.encher((2, y + 3, 4), (6, y + 3, 4), PAU + "[axis=x]")
    cama(p, 4, y, 5, "south", c.pano)
    p.por(2, y, 5, "barrel[facing=up]").por(2, y + 1, 5, c.flores[0]).por(6, y, 5, "crafting_table").por(6, y, 3, "decorated_pot").por(4, y, 3, c.pano + "_carpet").por(4, y, 4, "white_carpet").por(3, y + 2, 4, "lantern[hanging=true]")
    return p


def celeirinho(c):
    """O celeiro de família, em cima de pedras e com a boca no alto: guarda a colheita longe do chão molhado."""
    p, y, k = Peca(9, 16, 9), C + 1, E.cores.index(c)
    for a, b in disco(2.5):
        p.encher((4 + a, 0, 4 + b), (4 + a, C, 4 + b), E.base)
    celeiro(p, c, 4, 5, 2.5, 5)
    escada_de_mao(p, 4, 2, "north", alto=5)
    p.por(1, y, 1, "decorated_pot").por(7, y, 1, "barrel[facing=up]").por(7, y, 2, "composter[level=6]").por(1, y, 2, "pumpkin")
    for x, z in ((1, 1), (7, 1), (7, 2), (1, 2), (3, 1), (4, 1), (5, 1), (3, 2), (4, 2), (5, 2)):
        p.por(x, C, z, BARRO)
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:savanna", "minecraft:windswept_savanna")
CASAS = dict(casa_em_oito=casa_em_oito, casa_reta=casa_reta, casa_redonda=casa_redonda, patio_de_familia=patio_de_familia)
GRANDES = dict(fila_de_celeiros=fila_de_celeiros, casas_do_terraco=casas_do_terraco)
MARCO = celeiro_pintado
TERREIRO = terreiro_da_asa
VERDES = dict(roca_de_milhete=roca_de_milhete, pomar_de_karite=pomar_de_karite)
BENZEDEIRA = casa_do_karite
PRACINHA = mutirao_da_pintura
PLANTAS = dict(casinha_pintada=casinha_pintada, celeirinho=celeirinho)
