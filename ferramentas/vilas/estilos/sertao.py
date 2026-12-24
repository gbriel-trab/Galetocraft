"""Sertão das platibandas: fachada alta de uma cor só, com o alto recortado em desenho branco (degraus, leque, losango, onda), que esconde a telha.

Dos lados e atrás a casa é de adobe. A sombra vem do alpendre dos fundos e do juazeiro; no quintal, cisterna branca, palma e mandacaru.
"""
from ..kit import *
from ..pecas import OPOSTO, Peca
from ..tracado import RUA, placa, plantar

CAL = Telha("smooth_quartz")                                                     # o branco dos contornos
PEDRA = mistura("cut_sandstone*3|smooth_sandstone*3|sandstone*2")
CALCADA = mistura("smooth_sandstone*4|cut_sandstone")
VARA = mistura("spruce_fence*4|oak_fence*3|jungle_fence*2")
DEGRAU = "smooth_sandstone_stairs[facing=south]"
FUNDO = "smooth_sandstone_stairs[facing=north]"


def adobe(x, y, z):
    """Tijolo de barro com restos de reboco, em manchas."""
    m = math.sin(x * .9 + z * .7 + y * .35) + math.sin(y * 1.3 - z * .5 + x * .2) + acaso(x, y, z, 3)
    return "packed_mud" if m > .75 else "mud_bricks"


# ------------------------------------------------------------------ as plantas do lugar
def juazeiro(p, x, y, z, alto=4, semente=1, raio=3.2):
    """A sombra do sertão: tronco cinzento e curto, copa redonda, larga e baixa, verde o ano inteiro."""
    folha_ = mistura("azalea_leaves[persistent=true]*7|birch_leaves[persistent=true]*2|spruce_leaves[persistent=true]*2", semente)
    p.encher((x, y, z), (x, y + alto, z), "acacia_log[axis=y]")
    for i, (a, b) in enumerate(PASSO.values()):                                 # os galhos, que abrem cedo
        if acaso(x + a, y, z + b, semente) < .8:
            p.por(x + a, y + alto - 1 - i % 2, z + b, "acacia_log[axis=%s]" % ("x" if a else "z"))
    copa = {}
    for a in range(-int(raio + 1), int(raio + 2)):
        for b in range(-int(raio + 1), int(raio + 2)):
            d = math.hypot(a, b) / raio
            beira = acaso(x + a, 1, z + b, semente)
            if d <= 1 and (d < .8 or beira < .75):
                topo = round(2.6 * math.sqrt(1 - d * d * .9))
                for h in range(-1 if .45 < d < .97 and beira < .45 else 0, topo + 1):
                    copa[x + a, y + alto + h, z + b] = True
    for q in copa:
        if p.dentro(*q) and not p.na_roda(q[0], q[2]) and p.ver(*q) is None:
            p.por(*q, folha_)


def umbuzeiro(p, x, y, z, semente=1):
    """Pé de umbu: baixo, de galho torto, copa que quase encosta no chão e fruta amarela caída em volta."""
    p.encher((x, y, z), (x, y + 2, z), "stripped_spruce_wood[axis=y]").por(x + 1, y + 2, z, "stripped_spruce_wood[axis=x]").por(x - 1, y + 1, z, "stripped_spruce_wood[axis=x]")
    bola(p, x, y + 4, z, 3.1, 1.7, 2.7, mistura("azalea_leaves[persistent=true]*9|birch_leaves[persistent=true]*4", semente), semente, .3)
    for i, (a, b) in enumerate(((1, 1), (-2, 0), (0, 2), (2, -1), (-1, -2))):
        if p.dentro(x + a, y, z + b) and p.ver(x + a, y, z + b) is None and p.ver(x + a, y - 1, z + b) is None:
            p.por(x + a, y, z + b, "sea_pickle[pickles=%d,waterlogged=false]" % (1 + i % 2))


def primavera(p, x0, x1, z0, z1, y, semente=2):
    """A primavera que derrama do muro: folha verde e flor cor-de-rosa por cima do portão, com pontas penduradas na frente."""
    flor = mistura("cherry_leaves[persistent=true]*3|flowering_azalea_leaves[persistent=true]*4|azalea_leaves[persistent=true]*2", semente)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, y, z) is None:
                p.por(x, y, z, flor)
            elif p.ver(x, y + 1, z) is None:
                p.por(x, y + 1, z, flor)
            if acaso(x, y, z, semente) < .45 and p.ver(x, y + 1, z) is None:
                p.por(x, y + 1, z, flor)
        if acaso(x, y, z0, semente + 1) < .8 and p.ver(x, y - 1, z0) is None:
            p.por(x, y - 1, z0, flor)


def mandacaru(p, x, y, z, alto=7, lados=("east", "west"), semente=0):
    """Cacto de candeeiro. Os braços saem cada um de uma altura e viram para cima, com flor na ponta: nunca dois na mesma altura."""
    verde = "moss_block"
    p.encher((x, y, z), (x, y + alto - 1, z), verde).por(x, y + alto, z, "cactus_flower")
    for i, lado in enumerate(lados):
        dx, dz = PASSO[lado]
        sai = y + (1, 3, 2, 4)[i % 4] + (alto > 7)
        ate = min(sai + 3 + (i + semente) % 2, y + alto - 2 + (i + semente) % 3)
        p.por(x + dx, sai, z + dz, verde).encher((x + 2 * dx, sai, z + 2 * dz), (x + 2 * dx, ate, z + 2 * dz), verde).por(x + 2 * dx, ate + 1, z + 2 * dz, "cactus_flower")


def palma(p, x, y, z, alto=1, flor=True):
    """Um pé de palma na areia. Cacto não aceita vizinho encostado: deixe um bloco livre em volta."""
    p.por(x, y - 1, z, "sand").encher((x, y, z), (x, y + alto - 1, z), "cactus")
    if flor:
        p.por(x, y + alto, z, "cactus_flower")


def fico(p, x, y, z, alto=3, raio=1, camadas=2):
    """O fico da calçada: tronco caiado até a altura do joelho e copa podada em cubo, como se faz na frente das casas."""
    p.por(x, y, z, "smooth_quartz").encher((x, y + 1, z), (x, y + alto, z), "acacia_log[axis=y]")
    for h in range(camadas):
        for a, b in ((a, b) for a in range(-raio, raio + 1) for b in range(-raio, raio + 1)):
            if p.dentro(x + a, y + alto + h, z + b) and p.ver(x + a, y + alto + h, z + b) is None:
                p.por(x + a, y + alto + h, z + b, "azalea_leaves[persistent=true]")


# ------------------------------------------------------------------ coisas de quintal
def cisterna(p, x, y, z, raio=2.3, alto=2):
    """A cisterna branca que guarda a chuva do telhado: um tambor caiado com tampa baixa e uma portinhola."""
    for a, b in disco(raio):
        beira = (a, b) in aro(raio)
        p.encher((x + a, y, z + b), (x + a, y + alto - 1, z + b), "smooth_quartz").por(x + a, y + alto, z + b, CAL.laje("bottom") if beira else CAL.cheio())
        if not beira:
            p.por(x + a, y + alto + 1, z + b, CAL.laje("bottom"))
    p.por(x, y + alto + 1, z, "smooth_quartz").por(x, y + alto + 2, z, "acacia_trapdoor[facing=north,half=bottom,open=false]")


def pote(p, x, y, z, pe=True):
    """Pote de barro no pé dele."""
    if pe:
        p.por(x, y, z, "mud_brick_wall")
    p.por(x, y + pe, z, "decorated_pot")


def pilao(p, x, y, z):
    """Pilão com a mão dentro."""
    p.por(x, y, z, "composter").por(x, y + 1, z, "acacia_fence")


def chita(p, x, y, z, lado, fundo="red", *desenhos):
    """Pano de chita: flor grande em fundo vivo. O bloco fica em y e o pano desce até o meio de y - 1."""
    desenhos = desenhos or (("flower", "yellow"), ("curly_border", "white"))
    p.por(x, y, z, "%s_wall_banner[facing=%s]" % (fundo, lado), dict(id="minecraft:banner", patterns=[dict(pattern="minecraft:" + d, color=c) for d, c in desenhos]))


CHITAS = (("red", ("flower", "yellow"), ("curly_border", "white")), ("yellow", ("flower", "red"), ("curly_border", "red")), ("light_blue", ("flower", "white"), ("curly_border", "blue")),
          ("pink", ("flower", "white"), ("curly_border", "magenta")), ("orange", ("flower", "light_blue"), ("curly_border", "green")), ("white", ("flower", "blue"), ("curly_border", "light_blue")),
          ("green", ("flower", "pink"), ("curly_border", "yellow")))


def varal_de_chita(p, x, y, z, comprido, k=0, eixo="x"):
    """Panos de chita secando num fio entre duas forquilhas."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    lado = "north" if eixo == "x" else "west"
    d = PASSO[lado]
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        if i in (0, comprido - 1):
            p.encher((a, y, b), (a, y + 1, b), "acacia_fence")
        p.por(a, y + 2, b, "acacia_fence")
        if 0 < i < comprido - 1:
            chita(p, a + d[0], y + 2, b + d[1], lado, *CHITAS[(k + i) % len(CHITAS)])


def latada(p, x0, z0, x1, z1, y, postes=None):
    """A latada: forquilhas fincadas no chão e galho seco por cima. É a sombra de quem não tem árvore. y: o primeiro ar acima do chão."""
    for x, z in postes or ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        p.encher((x, y, z), (x, y + 2, z), "acacia_fence")
    p.encher((x0, y + 3, z0), (x1, y + 3, z1), mistura("mangrove_roots*3|pale_oak_leaves[persistent=true]", 5))


TOLDO = {"yellow_concrete": "warped", "light_blue_concrete": "bamboo", "stripped_cherry_wood": "mangrove", "lime_concrete": "mangrove", "smooth_quartz": "warped"}


def toldo(p, x0, x1, y, z, listras, lado="north"):
    """Toldo listrado de duas lajes: a de dentro mais alta, a de fora mais baixa. z: a mais perto da parede."""
    d = PASSO[lado]
    for x in range(x0, x1 + 1):
        cor = listras[(x - x0) % len(listras)]
        p.por(x, y, z, cor + "_slab[type=top]").por(x, y, z + d[1], cor + "_slab[type=bottom]")


def vara(p, pontos, y=CHAO + 1, semente=1):
    """Cerca de vara: paus de alturas diferentes, fincados um do lado do outro."""
    for x, z in pontos:
        p.por(x, y, z, VARA)
        if acaso(x, y, z, semente) < .55:
            p.por(x, y + 1, z, VARA)


def quintal(p, x0, x1, z0, z1, y=CHAO + 1, semente=1):
    """A cerca de vara dos lados e do fundo."""
    vara(p, [(x, z) for z in range(z0, z1) for x in (x0, x1)] + [(x, z1) for x in range(x0, x1 + 1)], y, semente)


# ------------------------------------------------------------------ a platibanda
# Vista da rua, de cima para baixo: # branco inteiro; _ e ^ meio bloco, embaixo e em cima; / \ 7 F bloco sem um canto (o de cima à
# esquerda, o de cima à direita, o de baixo à esquerda, o de baixo à direita); : a cor da casa, um passo para dentro; . nada.
# (v: a folha verde do algodão.)
# Quase todas estão pela metade, da ponta até a coluna do meio: o outro lado é o espelho. Só a voluta é torta de propósito.
_RECORTES = {
    7: dict(degraus="..## ..#: ###: #:#: #:#:", losango="..._ ../# _/F: #:/# #:7#", onda=".._# ./F: /F:_ #:/# #/##", cobogo="..._ ._/# _/#: ##:# #:#:"),
    9: dict(leque="...__ ./#7# /#::# #7\\:# #:7\\# #::7#",
            degraus="...## ...#: .###: .#::: ##:## #::#: #:##:",
            losango="...._ .../# ../F: __#:: #:7\\: #::7# #:::^",
            onda="...._ .._/# ./F:: _F::: #:_/# #/###",
            voluta="...._##_. .../F::7\\ ../F::#:# _/F:::7#F #:_#_:__#"),
    11: dict(leque="...._# .._#:# ./#::# /:7\\:# #::7\\# ##::7#",
             degraus="....## ....#: ..###: ..#::: ###:## #:::#: #:#:#:",
             losango="....._ ..../# .../F: ___#:: #::7\\: #:::7# #:#::^",
             onda="...._# .../F: _#\\F:: F:7::_ #:::/# #::/##",
             voluta="....._##_.. ..../F::7\\. .../F::#::# ../F:::7##F _/F::::::__ #:_#_:_#_:#"),
    17: dict(leque=".......__ ...../### ..../F::# .../F\\::# ../F:7\\:# #_#::::7# #:#::/### #:#::####",
             degraus="......### ......#:: ...####:# ...#::::# ####:#### #::::#:## #:####:## #:#:##:##",
             onda=".......__ ....../F: ...../F:: /#\\_/F::: F:7#F::_# #::::_/## ##_:/####"),
    "algodao": dict(algodao="......___ ..../#### .../F:::: ../F::_## ..#:/#7## _.#:##:## #_#:##:7# #:#:7#\\:# #:#::7vvv #:#::::vv"),
}


def _aberto(desenho):
    """O desenho em linhas inteiras: a metade ganha o espelho dela."""
    larg = {4: 7, 5: 9, 6: 11, 9: 17}
    linhas = desenho.split()
    if len(set(map(len, linhas))) == 1 and len(linhas[0]) in larg and not (len(linhas[0]) == 9 and "_##_" in linhas[0]):
        return [l + l[-2::-1].translate(str.maketrans("/\\7F", "\\/F7")) for l in linhas]
    return linhas


RECORTES = {larg: {k: _aberto(d) for k, d in v.items()} for larg, v in _RECORTES.items()}


def cal(c):
    """O contorno: branco, menos na casa branca."""
    return Telha("warped") if c.faixa == "smooth_quartz" else CAL


def platibanda(p, c, x0, y, z, desenho):
    """O alto da fachada. (x0, y, z): o canto de baixo, de menor x; o branco fica em z e a cor atrás dele."""
    f, larg, alto = cal(c), len(desenho[0]), len(desenho)
    forma = {"#": f.cheio(), "_": f.laje("bottom"), "^": f.laje("top"), "/": f.escada("west"), "\\": f.escada("east"), "7": f.escada("west", "top"), "F": f.escada("east", "top"), "v": "moss_block"}
    for j, linha in enumerate(desenho):
        assert len(linha) == larg, "linha torta no desenho: " + linha
        for i, q in enumerate(linha):
            if q == ".":
                continue
            x, h = x0 + larg - 1 - i, y + alto - 1 - j                          # quem olha da rua tem o leste à esquerda
            if q not in "/\\_" or j and desenho[j - 1][i] != ".":               # onde o canto que falta é céu, atrás também é
                p.por(x, h, z + 1, c.faixa)
            if q in forma:
                p.por(x, h, z, forma[q])


def fachada(p, c, x0, x1, z, y, alto, desenho):
    """A frente da casa: parede de dois blocos, pilastra branca nas pontas, cornija e a platibanda. Devolve a altura em que ela começa."""
    f = cal(c)
    p.encher((x0, y, z), (x1, y + alto, z + 1), c.faixa).encher((x0, y, z), (x1, y, z), "cut_sandstone")
    for x in (x0, x1):
        p.encher((x, y + 1, z), (x, y + alto, z), f.cheio())
    p.encher((x0, y + alto, z), (x1, y + alto, z), f.cheio()).encher((x0, y + alto, z - 1), (x1, y + alto, z - 1), f.escada("south", "top"))
    platibanda(p, c, x0, y + alto + 1, z, desenho)
    return y + alto + 1


def gigantes(p, xs, z, y, desenho, x0):
    """Os pés de tijolo que escoram a platibanda por trás. y: a primeira linha dela; z: logo atrás da parede."""
    for x in xs:
        i = x0 + len(desenho[0]) - 1 - x
        alto = sum(linha[i] != "." for linha in desenho) - 2
        p.encher((x, y - 1, z), (x, y + alto - 2, z), "bricks").por(x, y + alto - 1, z, "brick_stairs[facing=north]")


def porta_da_rua(p, e, c, x, y, z, **capa):
    """Porta no fundo da parede grossa, com moldura branca, bandeira de vidro e pingadeira. O capacho fica no vão."""
    f = cal(c)
    p.encher((x - 1, y, z), (x + 1, y + 3, z), f.cheio()).encher((x, y, z), (x, y + 2, z), "air")
    p.encher((x - 1, y + 3, z - 1), (x + 1, y + 3, z - 1), f.laje("bottom"))
    porta(p, x, y, z + 1, "north", c.porta)
    p.por(x, y + 2, z + 1, e.vidro)
    if capa:
        capacho(p, x, y, z, **capa)


def janela_da_rua(p, e, c, x, y, z, larg=1, folhas=True, vaso=True, k=0):
    """Janela no fundo da parede, com peitoril e pingadeira brancos, folhas de madeira pintada e um vaso no vão. (x, y): o vidro de baixo, de menor x."""
    f = cal(c)
    for i in range(larg):
        p.encher((x + i, y, z), (x + i, y + 1, z), "air").encher((x + i, y, z + 1), (x + i, y + 1, z + 1), e.vidro)
        if vaso:
            p.por(x + i, y, z, c.flores[(k + i) % len(c.flores)])
    p.encher((x - 1, y - 1, z - 1), (x + larg, y - 1, z - 1), f.laje("top")).encher((x - 1, y + 2, z - 1), (x + larg, y + 2, z - 1), f.laje("bottom"))
    for a in (x - 1, x + larg) if folhas else ():
        p.por(a, y, z - 1, folha(c.folha, "north")).por(a, y + 1, z - 1, folha(c.folha, "north"))


E = Estilo(
    id="sertao",
    cores=[Cor("yellow_concrete", "warped_door", "warped_trapdoor", ("potted_cactus", "potted_red_tulip", "potted_cactus"), "yellow"),
           Cor("light_blue_concrete", "acacia_door", "acacia_trapdoor", ("potted_cactus", "potted_orange_tulip", "potted_dead_bush"), "light_blue"),
           Cor("stripped_cherry_wood", "warped_door", "warped_trapdoor", ("potted_white_tulip", "potted_cactus", "potted_allium"), "pink"),
           Cor("lime_concrete", "mangrove_door", "mangrove_trapdoor", ("potted_poppy", "potted_cactus", "potted_dandelion"), "lime"),
           Cor("smooth_quartz", "warped_door", "warped_trapdoor", ("potted_blue_orchid", "potted_cactus", "potted_cornflower"), "cyan")],
    parede=adobe,
    telha=Telha("brick*4|mud_brick*2|granite*3"),
    cumeeira=Telha("brick*2|mud_brick"),
    madeira="acacia", esteio="acacia_log",
    base=PEDRA,
    piso=mistura("terracotta*5|brown_terracotta"),
    ladrilho=CALCADA,
    capa="mud_brick", movel="acacia",
    chao="coarse_dirt", terra="dirt",
)


def empena(p, t, xs, zs, y, pano=adobe):
    """As paredes do lado, de y até a telha."""
    for x in xs:
        for z in zs:
            for h in range(y, t.altura(x, z) + 1):
                p.por(x, h, z, pano)


def calcada_alta(p, x0, x1, z0, z1, degraus, y=CHAO + 1):
    """A calçada alta da frente, com os degraus de onde se sobe. degraus: pares (de, até)."""
    p.encher((x0, y, z0), (x1, y, z1), CALCADA)
    for a, b in degraus:
        p.encher((a, y, z0 - 1), (b, y, z0 - 1), DEGRAU)


def recorte(c, larg, k):
    """O desenho da platibanda desta casa: cada planta começa num ponto da lista, e cada cor anda um."""
    d = list(RECORTES[larg].values())
    return d[(k + E.cores.index(c)) % len(d)]


def corpo(p, c, x0, x1, z, z1, alto, desenho, frente, fundo, faces=None, piso=None):
    """A casa sem móveis: pedra embaixo, sala vazia, paredes de adobe e as duas águas baixas que a platibanda esconde.

    x0 a x1: as paredes de fora; z: a fachada (dois blocos de grossura); z1: a parede de trás. faces: até onde vai a fachada, quando ela é mais larga.
    """
    e, F = E, CHAO + 1
    p.encher((x0, 0, z), (x1, F, z1), e.base).encher((x0 + 1, F, z + 2), (x1 - 1, F, z1 - 1), piso or e.piso)
    p.encher((x0 + 1, F + 1, z + 2), (x1 - 1, F + alto, z1 - 1), "air")
    t = Telhado(e)
    t.duas_aguas(x0 - 1, x1 + 1, z + 2, z + 2 + len(frente) + len(fundo), F + alto, frente, fundo)
    lados = [(x, h) for x in (x0, x1) for h in range(z + 2, z1 + 1)] + [(x, z1) for x in range(x0 + 1, x1)]
    for x, h in lados:
        empena(p, t, (x,), (h,), F + 1)
    t.por(p, lados)
    a, b = faces or (x0, x1)
    p.encher((a, 0, z), (b, F, z + 1), e.base)
    topo = fachada(p, c, a, b, z, F + 1, alto, desenho)
    gigantes(p, [a + (b - a) * k // 4 for k in (1, 2, 3)], z + 2, topo, desenho, a)
    return t


def alpendre(p, x0, x1, z0, z1, xs, F=CHAO + 1):
    """O alpendre de trás: chão de pedra, postes e a viga em que a telha descansa. O telhado já foi posto com a casa."""
    p.encher((x0, 0, z0), (x1, F, z1), E.base).encher((x0, F, z0), (x1, F, z1), E.ladrilho)
    for x in xs:
        p.encher((x, F + 1, z1), (x, F + 2, z1), E.esteio + "[axis=y]")
    p.encher((x0 - 1, F + 3, z1), (x1 + 1, F + 3, z1), E.esteio + "[axis=x]")


def ladrilhado(p, x0, z0, x1, z1, y, cor="white"):
    """Ladrilho hidráulico: o desenho fecha de dois em dois blocos."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.por(x, y, z, "%s_glazed_terracotta[facing=%s]" % (cor, ("north", "east", "west", "south")[(x - x0) % 2 + 2 * ((z - z0) % 2)]))


def telha_de_vidro(p, t, *lugares):
    """A telha de vidro, que põe um quadrado de sol no meio da sala."""
    for x, z in lugares:
        p.por(x, t.c[x, z][1], z, "glass")


def rede(p, x, y, z, comprido, pano, poste=True):
    """Rede armada entre dois postes, funda no meio. (x, y, z): o poste de menor x; y: o primeiro ar acima do chão."""
    for a in (x, x + comprido - 1) if poste else ():
        p.encher((a, y, z), (a, y + 1, z), "acacia_fence")
    for i in range(1, comprido - 1):
        p.por(x + i, y, z, "%s_slab[type=%s]" % (pano, "top" if i in (1, comprido - 2) else "bottom"))


# ------------------------------------------------------------------ casas (13 a 17 de frente, até 21 de fundo)
def casa_da_rendeira(c):
    """Porta e janela numa fachada de onze. A renda é feita na claridade da janela, e as cadeiras já estão na calçada."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(13, 21, 21)
    t = corpo(p, c, 1, 11, 4, 12, 6, recorte(c, 11, 0), "bt", "btbtbtb")
    alpendre(p, 1, 11, 13, 14, (1, 6, 11))
    calcada_alta(p, 1, 11, 1, 3, [(3, 5)])
    porta_da_rua(p, e, c, 4, F + 1, 4, gente=2)
    janela_da_rua(p, e, c, 8, F + 2, 4)
    # calçada: fico podado, cadeiras de prosa e um pote
    fico(p, 10, F + 1, 1, 3)
    banco(p, 7, F + 1, 3, "north", "acacia"), banco(p, 9, F + 1, 3, "north", "acacia")
    pote(p, 1, F + 1, 3, False)
    # fundos
    porta(p, 4, F + 1, 12, "south", c.porta)
    p.encher((3, F, 15), (5, F, 15), FUNDO)
    janela(p, e, c, 8, F + 2, 12, "south")
    for x, lado in ((1, "west"), (11, "east")):
        janela(p, e, c, x, F + 2, 9, lado, k=x)
    pote(p, 10, F + 1, 13), pilao(p, 7, F + 1, 13)
    cisterna(p, 3, C + 1, 18)
    p.encher((3, F + 3, 15), (3, F + 3, 16), "stripped_bamboo_block[axis=z]")                                     # a bica do telhado para a cisterna
    juazeiro(p, 9, C + 1, 18, 4, 3)
    quintal(p, 0, 12, 6, 20)
    # dentro: a almofada de renda na janela, a cozinha de um lado e as camas do outro
    telha_de_vidro(p, t, (6, 10))
    viga(p, e, 2, 10, F + 4, 8, 4, 8)
    ladrilhado(p, 5, 7, 8, 10, F, "white" if c.faixa != "smooth_quartz" else "light_blue")
    assento(p, 8, F + 1, 7, "north", "acacia"), mesa(p, e, 8, F + 1, 6, "white_carpet")
    p.por(10, F + 1, 6, "loom[facing=west]")
    chita(p, 10, F + 3, 7, "west", "white", ("flower", "light_blue"), ("curly_border", "light_blue"))
    cama(p, 9, F + 1, 10, "south", c.pano), cama(p, 10, F + 1, 10, "south", c.pano)
    bau(p, 6, F + 1, 11, "north"), prateleira(p, e, 6, F + 3, 11, "north", "white_wool", "string", "shears")
    p.por(2, F + 1, 9, "smoker[facing=east]").por(2, F + 1, 10, "barrel[facing=up]").por(2, F + 1, 11, "water_cauldron[level=3]").por(2, F + 1, 8, "decorated_pot")
    prateleira(p, e, 2, F + 3, 10, "east", "bowl", "bread", "honey_bottle")
    chamine(p, e, 1, 9, F + 5, F + 8, "smooth_quartz", "spruce_trapdoor")
    p.marcar("porta", 4, F + 1, 13, "south").marcar("quintal", 6, C + 1, 17).marcar("ponto", 7, F + 1, 2)
    return p.fechar()


def casarao(c):
    """A sede: cinco portas em fila numa fachada de dezessete, calçada alta, e duas redes armadas no alpendre dos fundos."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(17, 25, 21)
    f = cal(c)
    t = corpo(p, c, 1, 15, 4, 13, 7, recorte(c, 17, 0), "btb", "btbtbtb", faces=(0, 16))
    alpendre(p, 1, 15, 14, 15, (1, 6, 10, 15))
    calcada_alta(p, 0, 16, 1, 3, [(6, 10)])
    # as cinco portas dividem as molduras: branco, porta, branco, porta
    p.encher((3, F + 1, 4), (13, F + 4, 4), f.cheio()).encher((3, F + 4, 3), (13, F + 4, 3), f.laje("bottom"))
    for x in range(4, 13, 2):
        p.encher((x, F + 1, 4), (x, F + 3, 4), "air")
        porta(p, x, F + 1, 5, "north", c.porta, "left" if x <= 8 else "right")
        p.por(x, F + 3, 5, e.vidro).por(x, F + 6, 4, f.cheio())
    capacho(p, 8, F + 1, 4, gente=2)
    for x in (1, 15):
        fico(p, x, F + 1, 1, 3), banco(p, x, F + 1, 3, "north", "acacia")
    for x in (3, 13):
        p.por(x, F + 3, 3, e.luz + "[hanging=true]")
    # fundos: as redes, um pote de água fresca e o mandacaru no meio das pedras
    porta(p, 8, F + 1, 13, "south", c.porta)
    p.encher((7, F, 16), (9, F, 16), FUNDO)
    rede(p, 1, F + 1, 15, 6, "cherry", False), rede(p, 10, F + 1, 15, 6, "bamboo", False)
    janela(p, e, c, 4, F + 2, 13, "south"), janela(p, e, c, 12, F + 2, 13, "south", k=1)
    for x, lado in ((1, "west"), (15, "east")):
        janela(p, e, c, x, F + 2, 9, lado, k=x)
    pote(p, 6, F + 1, 14), pote(p, 10, F + 1, 14)
    mandacaru(p, 3, C + 1, 18, 8, ("east", "west"))
    for x, z, b in ((2, 19, "smooth_sandstone"), (4, 19, "sandstone_slab"), (1, 18, "sandstone_slab"), (5, 17, "sea_pickle[pickles=4,waterlogged=false]"), (2, 17, "sea_pickle[pickles=3,waterlogged=false]"), (6, 19, "tall_dry_grass"), (7, 19, "short_dry_grass")):
        p.por(x, C + 1, z, b)
    varal_de_chita(p, 10, C + 1, 19, 6, 2)
    quintal(p, 0, 16, 6, 20)
    # dentro: a sala da prosa, com a mesa comprida, a radiola e o piso de ladrilho
    telha_de_vidro(p, t, (4, 10), (12, 10))
    viga(p, e, 2, 14, F + 5, 9, 4, 8, 12)
    ladrilhado(p, 5, 7, 12, 10, F, "yellow" if c.faixa != "yellow_concrete" else "light_blue")
    p.encher((10, F + 1, 8), (12, F + 1, 8), e.mesa).por(11, F + 2, 8, "cake").por(10, F + 2, 8, "potted_cactus").por(12, F + 2, 8, "candle[candles=3,lit=true]")
    for x in (10, 11, 12):
        assento(p, x, F + 1, 9, "north", "acacia"), assento(p, x, F + 1, 7, "south", "acacia")
    p.por(2, F + 1, 8, "jukebox")
    assento(p, 2, F + 1, 7, "east", "acacia"), assento(p, 2, F + 1, 9, "east", "acacia"), chita(p, 2, F + 3, 7, "east", *CHITAS[(E.cores.index(c) + 1) % 7]), chita(p, 14, F + 3, 7, "west", *CHITAS[(E.cores.index(c) + 3) % 7])
    cama(p, 13, F + 1, 11, "south", c.pano), cama(p, 14, F + 1, 11, "south", c.pano), p.por(12, F + 1, 12, "barrel[facing=up]").por(12, F + 2, 12, "candle[candles=2,lit=true]")
    p.por(2, F + 1, 11, "smoker[facing=east]").por(2, F + 1, 12, "decorated_pot").por(3, F + 1, 12, "water_cauldron[level=3]").por(2, F + 1, 10, "barrel[facing=up]")
    bau(p, 10, F + 1, 12, "north"), prateleira(p, e, 10, F + 3, 12, "north", "clock", "book", "honey_bottle"), prateleira(p, e, 6, F + 3, 12, "north", "bowl", "bread", "sweet_berries")
    chamine(p, e, 1, 11, F + 5, F + 8, "smooth_quartz", "spruce_trapdoor")
    p.marcar("porta", 8, F + 1, 14, "south").marcar("quintal", 8, C + 1, 18).marcar("ponto", 5, F + 1, 2)
    return p.fechar()


def casa_da_doceira(c):
    """Fachada de nove e, do lado, o portão coberto de primavera que leva ao tacho, ao forno de barro e ao pé de umbu."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(13, 21, 21)
    f = cal(c)
    t = corpo(p, c, 3, 11, 4, 11, 6, recorte(c, 9, 2), "bt", "btbtbtb")
    alpendre(p, 3, 11, 12, 13, (3, 7, 11))
    calcada_alta(p, 0, 11, 1, 3, [(4, 6)])
    porta_da_rua(p, e, c, 5, F + 1, 4, gente=2)
    janela_da_rua(p, e, c, 8, F + 2, 4, 2, k=1)
    # o portão do lado: muro da cor da casa com capa branca, e a primavera por cima
    p.encher((0, 0, 4), (2, F, 14), e.base).encher((0, F, 5), (2, F, 14), CALCADA).encher((0, F + 1, 4), (2, F + 3, 4), c.faixa).encher((0, F + 4, 4), (2, F + 4, 4), f.laje("bottom"))
    p.encher((1, F + 1, 4), (1, F + 2, 4), "air").por(1, F + 3, 4, f.cheio()).por(1, F + 1, 4, "acacia_fence_gate[facing=north,open=true]")
    for z in (6, 10):
        p.encher((0, F + 1, z), (0, F + 3, z), "acacia_fence")
    primavera(p, 0, 2, 3, 10, F + 4)
    p.por(1, F, 15, FUNDO)
    pote(p, 11, F + 1, 3, False), pote(p, 0, F + 1, 8, False), p.por(0, F + 1, 12, "flower_pot")
    banco(p, 9, F + 1, 2, "north", "acacia"), banco(p, 2, F + 1, 3, "north", "acacia")
    # fundos: o tacho no fogo debaixo do alpendre, o forno e a lenha no quintal
    porta(p, 5, F + 1, 11, "south", c.porta)
    p.encher((4, F, 14), (6, F, 14), FUNDO)
    janela(p, e, c, 8, F + 2, 11, "south", k=2), janela(p, e, c, 11, F + 2, 8, "east", k=1)
    p.por(9, F + 1, 13, "campfire[lit=true,signal_fire=false]").por(9, F + 2, 13, "cauldron").por(10, F + 1, 12, "barrel[facing=up]").por(10, F + 2, 12, "honey_block")
    forno(p, 10, C + 1, 18, "west")
    lenha(p, 11, 15, 12, 15, C + 1, 2, "acacia_log", "z")
    umbuzeiro(p, 3, C + 1, 18, 4)
    pilao(p, 7, C + 1, 19)
    quintal(p, 0, 12, 14, 20)
    # dentro: a mesa dos doces e a estante dos potes
    telha_de_vidro(p, t, (7, 9))
    viga(p, e, 4, 10, F + 4, 8, 5, 9)
    ladrilhado(p, 5, 7, 8, 8, F, "orange")
    p.encher((7, F + 1, 7), (8, F + 1, 7), e.mesa).por(7, F + 2, 7, "cake").por(8, F + 2, 7, "honey_block")
    assento(p, 7, F + 1, 8, "north", "acacia"), assento(p, 8, F + 1, 8, "north", "acacia")
    for z, coisas in ((7, ("honey_bottle", "sugar", "honey_bottle")), (9, ("sweet_berries", "pumpkin_pie", "cookie"))):
        prateleira(p, e, 4, F + 3, z, "east", *coisas)
    p.por(4, F + 1, 7, "decorated_pot").por(4, F + 1, 8, "smoker[facing=east]").por(4, F + 1, 9, "barrel[facing=up]").por(4, F + 1, 10, "water_cauldron[level=3]")
    cama(p, 9, F + 1, 9, "south", c.pano), cama(p, 10, F + 1, 9, "south", c.pano), bau(p, 7, F + 1, 10, "north"), prateleira(p, e, 7, F + 3, 10, "north", "book", "apple", "paper")
    chita(p, 10, F + 3, 7, "west", *CHITAS[(E.cores.index(c) + 2) % 7])
    chamine(p, e, 3, 8, F + 5, F + 8, "smooth_quartz", "spruce_trapdoor")
    p.marcar("porta", 5, F + 1, 12, "south").marcar("quintal", 6, C + 1, 17).marcar("ponto", 7, F + 1, 2)
    return p.fechar()


def casa_do_rabequeiro(c):
    """Casa rasa de porta no meio e toldo listrado de fora a fora. Quem mora aqui faz rabeca, e a palma cresce em fileira no quintal."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(13, 20, 17)
    t = corpo(p, c, 1, 11, 3, 10, 5, recorte(c, 11, 3), "bt", "btbtb")
    calcada_alta(p, 1, 11, 1, 2, [(5, 7)])
    porta_da_rua(p, e, c, 6, F + 1, 3, gente=2)
    janela_da_rua(p, e, c, 3, F + 2, 3), janela_da_rua(p, e, c, 9, F + 2, 3, k=1)
    toldo(p, 1, 11, F + 5, 2, (TOLDO[c.faixa], "smooth_quartz"))
    banco(p, 2, F + 1, 2, "north", "acacia"), banco(p, 4, F + 1, 2, "north", "acacia"), pote(p, 11, F + 1, 2, False), pote(p, 1, F + 1, 2, False)
    p.por(10, F + 1, 2, "note_block").por(8, F + 1, 2, "acacia_stairs[facing=south]")
    # fundos: a latada, com a banca de trabalho na sombra, e a palma
    porta(p, 6, F + 1, 10, "south", c.porta)
    p.encher((5, F, 11), (7, F, 11), FUNDO)
    janela(p, e, c, 3, F + 2, 10, "south", k=2), janela(p, e, c, 9, F + 2, 10, "south", k=1)
    latada(p, 1, 12, 4, 13, C + 1, ((1, 13), (4, 13)))
    p.por(2, C + 1, 11, "crafting_table").por(3, C + 1, 11, "stripped_acacia_log[axis=x]").por(1, C + 1, 11, "barrel[facing=up]").por(3, C + 2, 11, "acacia_trapdoor[facing=north,half=bottom,open=false]")
    for x in range(1, 12, 2):
        palma(p, x, C + 1, 15, 1 + (x % 4 == 3), x % 4 == 1)
    mandacaru(p, 10, C + 1, 13, 7, ("west",))
    quintal(p, 0, 12, 5, 16)
    # dentro
    telha_de_vidro(p, t, (4, 8))
    viga(p, e, 2, 10, F + 4, 7, 4, 8)
    ladrilhado(p, 5, 5, 8, 8, F, "light_gray")
    p.por(2, F + 1, 5, "crafting_table").por(3, F + 1, 5, "note_block").por(2, F + 1, 6, "stripped_acacia_log[axis=y]").por(2, F + 1, 7, "note_block").por(2, F + 2, 7, "potted_cactus")
    assento(p, 3, F + 1, 6, "north", "acacia"), prateleira(p, e, 2, F + 3, 6, "east", "string", "stick", "shears")
    p.por(2, F + 1, 9, "smoker[facing=north]").por(3, F + 1, 9, "barrel[facing=up]").por(4, F + 1, 9, "water_cauldron[level=3]"), prateleira(p, e, 4, F + 3, 9, "north", "bread", "bowl", "apple")
    cama(p, 9, F + 1, 8, "south", c.pano), cama(p, 10, F + 1, 8, "south", c.pano), bau(p, 8, F + 1, 9, "north"), prateleira(p, e, 8, F + 3, 9, "north", "book", "feather", "paper")
    mesa(p, e, 9, F + 1, 5, "candle[candles=3,lit=true]"), assento(p, 10, F + 1, 5, "west", "acacia"), assento(p, 8, F + 1, 5, "east", "acacia"), chita(p, 10, F + 3, 6, "west", *CHITAS[(E.cores.index(c) + 5) % 7])
    chamine(p, e, 2, 10, F + 4, F + 7, "smooth_quartz", "spruce_trapdoor")
    p.marcar("porta", 6, F + 1, 11, "south").marcar("quintal", 7, C + 1, 13).marcar("ponto", 6, F + 1, 2)
    return p.fechar()


# ------------------------------------------------------------------ prédios da cidade
def fardos(p, x, y, z, pilha, cor="white_wool"):
    """Fardos empilhados. pilha: quantos em cada coluna, a partir de x."""
    for i, n in enumerate(pilha):
        if n:
            p.encher((x + i, y, z), (x + i, y + n - 1, z), cor)


def armazem(c):
    """O armazém de algodão e couro: portão largo, guincho com um fardo pendurado e o algodão aberto no alto da fachada."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(17, 28, 18)
    f = cal(c)
    t = corpo(p, c, 1, 15, 4, 13, 8, RECORTES["algodao"]["algodao"], "btb", "btbtbtb", faces=(0, 16), piso=mistura("packed_mud*3|coarse_dirt"))
    alpendre(p, 1, 15, 14, 15, (1, 6, 10, 15))
    calcada_alta(p, 0, 16, 1, 3, [(5, 11)])
    # o portão: três de largura, com a porta de gente no meio
    p.encher((6, F + 1, 4), (10, F + 5, 4), f.cheio()).encher((7, F + 1, 4), (9, F + 4, 4), "air").encher((6, F + 5, 3), (10, F + 5, 3), f.laje("bottom"))
    p.por(7, F + 4, 4, f.escada("west", "top")).por(9, F + 4, 4, f.escada("east", "top"))
    p.encher((7, F + 1, 5), (9, F + 2, 5), "acacia_planks").encher((7, F + 3, 5), (9, F + 4, 5), e.vidro)
    for x in (7, 9):
        for y in (F + 1, F + 2):
            p.por(x, y, 4, folha(c.folha, "north"))
    porta(p, 8, F + 1, 5, "north", c.porta)
    capacho(p, 8, F + 1, 4, gente=2)
    # janela alta, com grade de ferro
    for x in (3, 12):
        p.encher((x, F + 4, 4), (x + 1, F + 5, 4), "iron_bars").encher((x, F + 4, 5), (x + 1, F + 5, 5), e.vidro)
        p.encher((x - 1, F + 3, 3), (x + 2, F + 3, 3), f.laje("top")).encher((x - 1, F + 6, 3), (x + 2, F + 6, 3), f.laje("bottom"))
        p.encher((x - 1, F + 4, 4), (x - 1, F + 5, 4), f.cheio()).encher((x + 2, F + 4, 4), (x + 2, F + 5, 4), f.cheio())
    # o guincho e a carga na calçada
    p.encher((8, F + 8, 2), (8, F + 8, 4), "stripped_acacia_log[axis=z]").por(8, F + 7, 2, "iron_chain[axis=y]").por(8, F + 6, 2, "white_wool")
    for x in (6, 10):
        p.por(x, F + 4, 3, e.luz + "[hanging=true]")
    fardos(p, 13, F + 1, 3, (1, 2, 2)), fardos(p, 14, F + 1, 2, (1, 1)), fardos(p, 1, F + 1, 3, (2, 1), "brown_wool"), p.por(1, F + 1, 2, "brown_wool").por(3, F + 1, 3, "barrel[facing=up]")
    banco(p, 4, F + 1, 3, "north", "acacia"), banco(p, 12, F + 1, 3, "north", "acacia")
    # fundos: couro estirado na vara e a palha
    porta(p, 8, F + 1, 13, "south", c.porta)
    p.encher((7, F, 16), (9, F, 16), FUNDO)
    for x, lado in ((1, "west"), (15, "east")):
        janela(p, e, c, x, F + 3, 8, lado, vaso=False), janela(p, e, c, x, F + 3, 11, lado, vaso=False)
    for x in (3, 12):
        p.encher((x, F + 1, 14), (x + 1, F + 1, 14), "brown_wool").por(x, F + 2, 14, "brown_carpet").por(x + 1, F + 2, 14, "orange_carpet")
    couros(p, 2, C + 1, 17, 5), couros(p, 10, C + 1, 17, 5)
    pote(p, 7, F + 1, 14), p.por(9, F + 1, 14, "hay_block[axis=y]")
    # dentro: fardo até o teto dos dois lados, a balança no meio e o canto de quem cuida
    telha_de_vidro(p, t, (5, 10), (11, 10))
    viga(p, e, 2, 14, F + 5, 9, 4, 8, 12)
    fardos(p, 11, F + 1, 12, (2, 3, 3, 4)), fardos(p, 12, F + 1, 11, (1, 2, 3)), fardos(p, 13, F + 1, 10, (1, 2)), fardos(p, 14, F + 1, 9, (1,))
    fardos(p, 13, F + 1, 7, (2, 3), "brown_wool"), fardos(p, 14, F + 1, 6, (2,), "brown_wool")
    p.por(12, F + 1, 7, "brown_wool").por(12, F + 2, 7, "brown_carpet")
    p.por(10, F + 1, 7, "barrel[facing=up]").por(10, F + 2, 7, "heavy_weighted_pressure_plate").por(10, F + 1, 8, "white_wool").por(10, F + 2, 8, "white_carpet")
    p.encher((4, F + 1, 7), (5, F + 1, 7), e.mesa).por(4, F + 2, 7, "candle[candles=3,lit=true]").por(5, F + 2, 7, "potted_cactus"), assento(p, 4, F + 1, 8, "north", "acacia"), assento(p, 5, F + 1, 8, "north", "acacia")
    p.por(6, F + 1, 7, "lectern[facing=south]")
    chita(p, 2, F + 3, 7, "east", "brown", ("bricks", "orange"), ("border", "black")), chita(p, 2, F + 3, 9, "east", "orange", ("gradient", "brown"), ("border", "brown"))
    cama(p, 2, F + 1, 11, "south", c.pano), cama(p, 3, F + 1, 11, "south", c.pano), bau(p, 5, F + 1, 12, "north"), prateleira(p, e, 5, F + 3, 12, "north", "leather", "string", "white_wool"), prateleira(p, e, 3, F + 3, 12, "north", "bread", "bowl", "apple")
    p.marcar("porta", 8, F + 1, 14, "south").marcar("quintal", 8, C + 1, 17).marcar("ponto", 6, F + 1, 2)
    return p.fechar()


def couros(p, x, y, z, comprido):
    """Couro estirado para secar numa trave, um claro e um escuro."""
    for i in (0, comprido - 1):
        p.encher((x + i, y, z), (x + i, y + 1, z), "acacia_fence")
    for i in range(comprido):
        p.por(x + i, y + 2, z, "acacia_fence")
        if 0 < i < comprido - 1:
            p.por(x + i, y + 2, z - 1, "%s_wall_banner[facing=north]" % ("brown", "orange", "brown")[i % 3])


def geminadas(c):
    """Três casinhas de parede e meia, cada uma de uma cor, de uma altura e com um recorte."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(19, 21, 17)
    k = E.cores.index(c)
    cores = [E.cores[(k + d) % 5] for d in (0, 2, 4)]
    p.encher((0, 0, 4), (18, F, 11), e.base).encher((1, F, 6), (17, F, 10), e.piso).encher((1, F + 1, 6), (17, F + 7, 10), "air")
    t = Telhado(e)
    t.duas_aguas(0, 18, 6, 13, F + 6, "bt", "btbtb")
    lados = [(x, z) for x in (0, 18) for z in range(6, 12)] + [(x, 11) for x in range(1, 18)]
    for x, z in lados + [(x, z) for x in (6, 12) for z in range(6, 11)]:
        empena(p, t, (x,), (z,), F + 1)
    t.por(p, lados)
    p.encher((0, 0, 12), (18, F, 12), e.base).encher((0, F, 12), (18, F, 12), e.ladrilho).encher((0, F + 3, 12), (18, F + 3, 12), e.esteio + "[axis=x]")
    for x in (0, 6, 12, 18):
        p.encher((x, F + 1, 12), (x, F + 2, 12), e.esteio + "[axis=y]")
    calcada_alta(p, 0, 18, 1, 3, [(1, 3), (9, 11), (13, 15)])
    for i, alto in ((0, 6), (2, 6), (1, 7)):
        x, cor = 6 * i, cores[i]
        d = list(RECORTES[7].values())[(k + i) % 4]
        topo = fachada(p, cor, x, x + 6, 4, F + 1, alto, d)
        gigantes(p, [x + 3], 6, topo, d, x)
    for i, cor in enumerate(cores):
        x, f = 6 * i, cal(cor)
        a, b = (x + 2, x + 4) if i != 1 else (x + 4, x + 2)                      # a porta e a janela; a do meio é o contrário das outras
        p.encher((a, F + 1, 4), (a, F + 3, 4), "air").por(a, F + 3, 5, e.vidro)
        porta(p, a, F + 1, 5, "north", cor.porta), capacho(p, a, F + 1, 4, gente=1, porta=i)
        janela_da_rua(p, e, cor, b, F + 2, 4, k=i)
        p.encher((x + 1, F + 4, 3), (x + 5, F + 4, 3), f.laje("bottom"))
        porta(p, a, F + 1, 11, "south", cor.porta), janela(p, e, cor, b, F + 2, 11, "south", k=i)
        p.encher((a - 1, F, 13), (a + 1, F, 13), FUNDO)
        # dentro
        cama(p, b, F + 1, 9, "south", cor.pano), bau(p, b + (1 if i != 1 else -1), F + 1, 10, "north")
        ladrilhado(p, x + 2, 7, x + 3, 8, F, ("white", "orange", "light_blue")[i])
        mesa(p, e, b, F + 1, 6, ("potted_cactus", "cake", "candle[candles=3,lit=true]")[i])
        canto = x + 5 if i != 1 else x + 1
        p.por(canto, F + 1, 7, "smoker[facing=%s]" % ("west" if i != 1 else "east")).por(canto, F + 1, 8, "barrel[facing=up]").por(canto, F + 1, 6, "decorated_pot")
        prateleira(p, e, canto, F + 3, 8, "west" if i != 1 else "east", *(("bread", "bowl", "apple"), ("honey_bottle", "cookie", "sugar"), ("book", "string", "feather"))[i])
        viga(p, e, x + 1, x + 5, F + 4, 8, x + 3)
        p.marcar("porta", a, F + 1, 12, "south")
    for x in (6, 12):
        fico(p, x, F + 1, 1, 3)
    banco(p, 0, F + 1, 3, "north", "acacia"), banco(p, 18, F + 1, 3, "north", "acacia")
    # quintal: uma fileira de palma, a cisterna de todos e o varal
    for z in (14, 16):
        for x in range(1, 6, 2):
            palma(p, x, C + 1, z, 1 + (x + z) % 4 // 3, x != 3)
    cisterna(p, 9, C + 1, 15, 1.6)
    varal_de_chita(p, 13, C + 1, 15, 5, k)
    vara(p, [(x, z) for x in (0, 6, 12, 18) for z in range(13, 16)] + [(x, 16) for x in range(19) if x not in (1, 3, 5)])
    p.marcar("quintal", 15, C + 1, 14).marcar("ponto", 9, F + 1, 2)
    return p.fechar()


# ------------------------------------------------------------------ o marco: a caixa-d'água do galo
# O galo pintado no tambor, visto de fora: . a cor da casa; B o corpo e S a asa; V crista e barbela; L bico e pé; A e E o rabo; P o olho.
GALO = """
..V.V......
..VVV...AA.
..BPB..AEEA
.LBBB.AEAA.
..VBBBAA...
...BBSBB...
...BBBB....
....L.L....""".split()
SOL = """
.L..L..L.
...LLL...
L.LLLLL.L
..LVVVL..
..LVVVL..
L.LLLLL.L
...LLL...
.L..L..L.""".split()
TINTA = {"B": "white_concrete", "S": "light_gray_concrete", "V": "red_concrete", "L": "orange_concrete", "A": "cyan_concrete", "E": "blue_concrete", "P": "black_concrete"}


def oitavado(r, corte):
    """Um quadrado de lado 2r + 1 sem os cantos. corte: quanto falta para o canto."""
    return {(a, b) for a in range(-r, r + 1) for b in range(-r, r + 1) if abs(a) + abs(b) <= 2 * r - corte}


def beira(lugares):
    return {(a, b) for a, b in lugares if any((a + i, b + j) not in lugares for i, j in PASSO.values())}


def para_dentro(a, b):
    """Para que lado sobe a telha de uma roda, em (a, b) contado do meio."""
    return ("north" if b > 0 else "south") if abs(b) >= abs(a) else ("west" if a > 0 else "east")


def caracol(p, x, y, z, degraus, bloco="acacia_slab"):
    """Escada em caracol de meio em meio bloco, em volta de um pau. y: a camada do primeiro degrau."""
    volta = ((0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1))
    for k in range(degraus):
        a, b = volta[k % 8]
        p.por(x + a, y + k // 2, z + b, "%s[type=%s]" % (bloco, "top" if k % 2 else "bottom"))


def caixa_dagua(c):
    """A caixa-d'água que se vê de longe: o galo pintado no tambor, o mirante debaixo dele e, no chão, o mercado em roda, na sombra da telha."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(21, 37, 19)
    f, cx, cz = cal(c), 10, 10
    pes = [(a * i, b * j) for a, b in ((5, 2), (2, 5)) for i in (1, -1) for j in (1, -1)]
    # o chão: pedra clara com um sol de barro
    for a, b in disco(8.4):
        d, g = math.hypot(a, b), math.degrees(math.atan2(b, a))
        p.encher((cx + a, 0, cz + b), (cx + a, F, cz + b), PEDRA).encher((cx + a, F + 1, cz + b), (cx + a, F + 3, cz + b), "air")
        p.por(cx + a, F, cz + b, "terracotta" if 1.5 < d < 4.6 and abs((g + 22.5) % 45 - 22.5) < 9 else CALCADA)
    p.encher((7, F, 2), (13, F, 2), DEGRAU).encher((8, C, 0), (12, C, 1), e.pedra)
    # a saia de telha, em roda, com oito esteios caiados
    t = Telhado(e)
    for a, b in disco(8.4) - disco(4.6):
        i = sum(math.hypot(a, b) <= r for r in (7.5, 6.5, 5.5))
        t._quer(cx + a, cz + b, F + 4 + i // 2, "bt"[i % 2], para_dentro(a, b))
    t.por(p)
    for a, b in ((7, 3), (3, 7)):
        for i, j in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            p.encher((cx + a * i, F + 1, cz + b * j), (cx + a * i, F + 3, cz + b * j), f.cheio()).por(cx + a * i, F + 1, cz + b * j, c.faixa)
    # os oito pés, o mirante e os arcos debaixo do tambor
    miolo = oitavado(5, 3)
    for a, b in miolo:
        na_beira, no_pe = (a, b) in beira(miolo), (a, b) in pes
        if max(abs(a), abs(b)) > 1:
            p.por(cx + a, F + 8, cz + b, f.cheio() if na_beira else "acacia_planks")
        p.por(cx + a, F + 13, cz + b, f.cheio())
        if no_pe:
            p.encher((cx + a, F + 1, cz + b), (cx + a, F + 12, cz + b), f.cheio()).por(cx + a, F + 1, cz + b, c.faixa).por(cx + a, F + 9, cz + b, c.faixa)
        elif na_beira:
            p.por(cx + a, F + 9, cz + b, "acacia_fence").por(cx + a, F + 12, cz + b, f.laje("top"))
    caracol(p, cx, F + 1, cz, 16)
    p.encher((cx, F + 1, cz), (cx, F + 12, cz), "stripped_acacia_log[axis=y]")
    # o tambor de oito lados: o galo de frente e de costas, o sol nos outros dois
    tambor = oitavado(6, 2)
    for a, b in tambor - miolo:
        p.por(cx + a, F + 13, cz + b, f.escada(para_dentro(a, b), "top"))
    for a, b in beira(tambor):
        p.encher((cx + a, F + 14, cz + b), (cx + a, F + 23, cz + b), f.cheio()).encher((cx + a, F + 15, cz + b), (cx + a, F + 22, cz + b), c.faixa)
    for j in range(8):
        for a in range(-5, 6):
            z = 6 if abs(a) < 5 else 5
            for x, z, q in ((cx + a, cz - z, GALO[j][5 - a]), (cx + a, cz + z, GALO[j][a + 5])):
                if q != ".":
                    p.por(x, F + 22 - j, z, TINTA[q])
        for b in range(-4, 5):
            for x in (cx - 6, cx + 6):
                if SOL[j][b + 4] != ".":
                    p.por(x, F + 22 - j, cz + b, TINTA[SOL[j][b + 4]])
    # a coroa em degraus, a telha e o galo de ferro
    for a, b in oitavado(7, 3) - tambor:
        p.por(cx + a, F + 23, cz + b, f.escada(para_dentro(a, b), "top"))
    for a, b in beira(tambor):
        n = min(abs(a), abs(b))
        h = (3, 3, 2, 2, 1, 1)[n]
        p.encher((cx + a, F + 24, cz + b), (cx + a, F + 23 + h, cz + b), f.cheio())
        if n == 0:
            p.por(cx + a, F + 24, cz + b, c.faixa)
        if n == 2:                                                              # a coroa acende de noite
            luz(p, cx + a, F + 24, cz + b)
    _, topo = chapeu(p, e, cx, cz, F + 24, ((5.4, "b"), (4.4, "t"), (3.4, "e"), (2.4, "e"), (1.5, "e")))
    p.por(cx, topo + 2, cz, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=baixo]", dict(id="galetocraft:galo_do_telhado"))
    p.por(cx, topo + 3, cz, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=baixo]")
    # o mirante: bancos virados para fora e lampião no teto
    for a, b, lado in ((0, -4, "north"), (0, 4, "south"), (4, 0, "east"), (-4, 0, "west")):
        p.por(cx + a, F + 9, cz + b, "acacia_stairs[facing=%s]" % OPOSTO[lado])
    for a, b in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
        p.por(cx + a, F + 12, cz + b, e.luz + "[hanging=true]")
    # a feira de baixo, um assunto em cada canto: fruta, louça, chita e rapadura
    for i, j, monte in ((1, -1, ("composter[level=8]", "melon", "composter[level=7]")), (-1, -1, ("decorated_pot", "barrel[facing=up]", "decorated_pot")),
                        (1, 1, ("red_wool", "yellow_wool", "light_blue_wool")), (-1, 1, ("hay_block[axis=y]", "barrel[facing=up]", "honeycomb_block"))):
        for (a, b), coisa in zip(((6, 4), (5, 5), (4, 6)), monte):
            p.por(cx + a * i, F + 1, cz + b * j, coisa)
        em_cima = {"melon": "pumpkin", "barrel[facing=up]": "flower_pot" if j < 0 else "honeycomb_block", "yellow_wool": "pink_wool"}[monte[1]]
        p.por(cx + 5 * i, F + 2, cz + 5 * j, em_cima)
        luz(p, cx + 4 * i, F + 5, cz + 4 * j)
    for k, (a, b, lado) in enumerate(((-3, -8, "north"), (3, -8, "north"), (8, 3, "east"), (-8, 3, "west"), (8, -3, "east"))):
        chita(p, cx + a, F + 3, cz + b, lado, *CHITAS[k])
    # a torneira, e a fila de potes guardando o lugar de cada um
    p.por(cx - 8, F + 1, cz - 3, "tripwire_hook[facing=west]").por(cx - 8, C + 1, cz - 3, "water_cauldron[level=3]")
    for z in (8, 9, 10, 12):
        p.por(1, C + 1, z, "decorated_pot")
    # em volta
    for x in (2, 18):
        fico(p, x, C + 1, 2, 3)
    lampiao(p, e, 6, C + 1, 1), lampiao(p, e, 14, C + 1, 1)
    banco(p, 4, C + 1, 1, "north", "acacia"), banco(p, 16, C + 1, 1, "north", "acacia")
    mandacaru(p, 19, C + 1, 16, 7, ("north",)), mandacaru(p, 2, C + 1, 17, 6, ("east",), 1)
    for x, z, b in ((18, 17, "smooth_sandstone"), (19, 18, "sandstone_slab"), (18, 18, "sea_pickle[pickles=4,waterlogged=false]"), (1, 15, "tall_dry_grass"), (3, 18, "smooth_sandstone_slab"), (20, 14, "short_dry_grass"), (0, 18, "sea_pickle[pickles=3,waterlogged=false]"), (20, 4, "tall_dry_grass"), (0, 4, "short_dry_grass")):
        p.por(x, C + 1, z, b)
    ladrilho(p, 10, C, 1, 1)
    p.marcar("ponto", 10, F + 1, 4).marcar("ponto", 16, F + 1, 10).marcar("ponto", 4, F + 1, 10).marcar("ponto", 10, F + 1, 16)
    return p.fechar()
