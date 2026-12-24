"""Sertão das platibandas: fachada alta de uma cor só, com o alto recortado em desenho branco (degraus, leque, losango, onda), que esconde a telha.

Dos lados e atrás a casa é de adobe. A sombra vem do alpendre dos fundos e do juazeiro; no quintal, cisterna branca, palma e mandacaru.
"""
from ..kit import *
from ..pecas import OPOSTO, Peca
from ..tracado import RUA, banco_da_arvore, placa, plantar

CAL = Telha("smooth_quartz")                                                     # o branco dos contornos
PEDRA = mistura("cut_sandstone*3|smooth_sandstone*3|sandstone*2")
CALCADA = mistura("smooth_sandstone*4|cut_sandstone")
VARA = mistura("spruce_fence*4|oak_fence*3|jungle_fence*2")
DEGRAU = "smooth_sandstone_stairs[facing=south]"
FUNDO = "smooth_sandstone_stairs[facing=north]"

# as roscas vermelhas são macambira e as azuladas, agave: as duas aguentam a seca
FLORES = "crimson_roots*3|warped_roots*3|cactus_flower*3|orange_tulip*2|torchflower*2|red_tulip|tall_dry_grass|short_dry_grass*2"
ROCHA = mistura("granite*5|dripstone_block*2|packed_mud*2")


def adobe(x, y, z):
    """Tijolo de barro com restos de reboco, em manchas."""
    m = math.sin(x * .9 + z * .7 + y * .35) + math.sin(y * 1.3 - z * .5 + x * .2) + acaso(x, y, z, 3)
    return "packed_mud" if m > .75 else "mud_bricks"


# ------------------------------------------------------------------ as plantas do lugar
def juazeiro(p, x, y, z, alto=4, semente=1, raio=3.2):
    """A sombra do sertão: tronco cinzento e curto, copa redonda, larga e baixa, verde o ano inteiro."""
    folha_ = mistura("azalea_leaves[persistent=true]*7|birch_leaves[persistent=true]*2|spruce_leaves[persistent=true]*2", semente)
    p.encher((x, y, z), (x, y + alto, z), "acacia_log[axis=y]")
    for a, b in PASSO.values():                                                 # os galhos abrem cedo, cada um na sua altura
        if acaso(x + a, y, z + b, semente) < .8:
            p.por(x + a, y + alto - (1 if a + b > 0 else 2), z + b, "acacia_wood[axis=%s]" % ("x" if a else "z"))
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
    """Pé de umbu: tronco curto, copa larga e baixa como um guarda-sol, que quase esconde quem senta embaixo, e fruta amarela caída em volta."""
    p.encher((x, y, z), (x, y + 4, z), "spruce_log[axis=y]")
    folha_ = mistura("azalea_leaves[persistent=true]*9|birch_leaves[persistent=true]*4", semente)
    bola(p, x, y + 4.4, z, 3.5, 1.7, 3.2, folha_, semente, .25)
    for i, (a, b) in enumerate(((1, 1), (-2, 0), (0, 2), (2, -1), (-1, -2))):
        if p.dentro(x + a, y, z + b) and p.ver(x + a, y, z + b) is None and p.ver(x + a, y - 1, z + b) is None:
            p.por(x + a, y, z + b, "sea_pickle[pickles=%d,waterlogged=false]" % (1 + i % 2))


def cajueiro(p, x, y, z, semente=1):
    """Cajueiro: dois troncos deitados, cada um para um lado, copa larga e o caju maduro pendurado, que de noite parece luz acesa."""
    pau = "acacia_wood[axis=y]"
    for a, h, b in ((0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 2, 0), (2, 2, 0), (2, 3, 0), (-1, 1, 0), (-2, 1, 0), (-2, 2, 0), (-3, 2, 1), (-3, 3, 1), (0, 2, 1), (0, 3, 1), (0, 3, 2)):
        p.por(x + a, y + h, z + b, pau)
    galhos = [(3, 0), (-1, 1), (2, 1), (0, -2), (-2, -1), (1, 3)]
    for a, b in galhos:                                                         # galhos finos, de onde o fruto pende
        if p.dentro(x + a, y, z + b):
            p.por(x + a, y + 3, z + b, pau).por(x + a, y + 2, z + b, "cave_vines[age=25,berries=true]")
    folha_ = mistura("azalea_leaves[persistent=true]*9|birch_leaves[persistent=true]*3", semente)
    bola(p, x, y + 4, z, 4, 1.6, 3.4, folha_, semente, .2)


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


def plantio(p, x0, z0, x1, z1, plantas=FLORES, semente=1, cheio=.6, y=CHAO + 1):
    """Planta só onde o chão ainda está nu: caminho, água e pedra ficam como estão."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None:
                plantar(p, E, x, z, x, z, y, plantas, semente, cheio)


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


def latada(p, x0, z0, x1, z1, y, postes=None, luz=None):
    """A latada: forquilhas fincadas no chão e galho seco por cima. É a sombra de quem não tem árvore. y: o primeiro ar acima do chão. luz: (x, z)."""
    for x, z in postes or ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        p.encher((x, y, z), (x, y + 2, z), "acacia_fence")
    p.encher((x0, y + 3, z0), (x1, y + 3, z1), mistura("mangrove_roots*3|pale_oak_leaves[persistent=true]", 5))
    if luz:                                                                     # pendurado no galho grosso: na folha o lampião cai
        p.por(luz[0], y + 3, luz[1], "mangrove_roots").por(luz[0], y + 2, luz[1], E.luz + "[hanging=true]")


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


def cerca_de_vara(p, x0, z0, x1, z1, portoes=(), y=CHAO + 1, semente=1):
    """Vara fincada em volta. portoes: os x da frente por onde se entra."""
    vara(p, [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if (x in (x0, x1) or z in (z0, z1)) and (x not in portoes or z != z0)], y, semente)


def rocha(p, x, y, z, rx, rz, alto, semente=1):
    """Um matacão redondo, de meio em meio bloco. y: a primeira camada acima do chão."""
    for a in range(-int(rx + 1), int(rx + 2)):
        for b in range(-int(rz + 1), int(rz + 2)):
            d = math.hypot(a / rx, b / rz)
            if d > 1 or not p.dentro(x + a, y, z + b):
                continue
            h = alto * math.sqrt(1 - d * d * .92) + acaso(x + a, y, z + b, semente) * .4 - .2
            n = int(h + .34)
            for k in range(n):
                p.por(x + a, y + k, z + b, ROCHA)
            if h - n > .1 and n:
                p.por(x + a, y + n, z + b, "granite_slab[type=bottom]")


def matacao(p, x, y, z, rx, ry, rz, semente=1):
    """Uma pedra redonda inteira, com a barriga para baixo. y: a altura do meio."""
    for a in range(int(x - rx), int(x + rx) + 2):
        for h in range(int(y - ry), int(y + ry) + 2):
            for b in range(int(z - rz), int(z + rz) + 2):
                if ((a - x) / rx) ** 2 + ((h - y) / ry) ** 2 + ((b - z) / rz) ** 2 < 1 + acaso(a, h, b, semente) * .12 and p.dentro(a, h, b):
                    p.por(a, h, b, ROCHA)


# ------------------------------------------------------------------ a platibanda
# Vista da rua, de cima para baixo: # branco inteiro; _ e ^ meio bloco, embaixo e em cima; / \ 7 F bloco sem um canto (o de cima à
# esquerda, o de cima à direita, o de baixo à esquerda, o de baixo à direita); : a cor da casa, um passo para dentro; . nada.
# (v: a folha verde do algodão.)
# Quase todas estão pela metade, da ponta até a coluna do meio: o outro lado é o espelho. Só a voluta é torta de propósito.
_RECORTES = {
    7: dict(degraus="..## ..#: ###: #:#: #:#:", losango="..._ ../# _/F: #:/# #:7#", onda=".._# ./F: /F:_ #:/# #:##", cobogo="..._ ._/# _/#: ##:# #:#:"),
    9: dict(leque="...__ ./#7# /#::# #7\\:# #:7\\# #::7#",
            degraus="...## ...#: .###: .#::: ##:## #::#: #:##:",
            losango="...._ .../# ../F: __#:: #:7\\: #::7# #:::^",
            onda="...._ .._/# ./F:: _F::: #:_/# #:###",
            voluta="...._##_. .../F::7\\ ../F::#:# _/F:::7#F #:_#_:__#"),
    11: dict(leque="...._# .._#:# ./#::# /:7\\:# #::7\\# ##::7#",
             degraus="....## ....#: ..###: ..#::: ###:## #:::#: #:#:#:",
             losango="....._ ..../# .../F: ___#:: #::7\\: #:::7# #:#::^",
             onda="...._# .../F: _#\\F:: F:7::_ #:::/# #::/##",
             voluta="....._##_.. ..../F::7\\. .../F::#::# ../F:::7##F _/F::::::__ #:_#_:_#_:#"),
    17: dict(leque=".......__ ...../### ..../F::# .../F\\::# ../F:7\\:# #_#::::7# #:#::/### #:#::####",
             degraus="......### ......#:: ...####:# ...#::::# ####:#### #::::#:## #:####:## #:#:##:##",
             onda=".......__ ....../F: ...../F:: /#\\_/F::: F:7#F::_# #::::_/## ##_:/####"),
    "nicho": dict(nicho="....## ..##:: ###:::"),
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


def platibanda(p, c, x0, y, z, desenho, contorno=None, ribalta=False):
    """O alto da fachada. (x0, y, z): o canto de baixo, de menor x; o branco fica em z e a cor atrás dele.

    ribalta: de noite, duas luzes embutidas na cornija acendem o recorte de baixo para cima; da rua não se vê a lâmpada.
    """
    f, larg, alto = contorno or cal(c), len(desenho[0]), len(desenho)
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
    if ribalta:
        vao = [i for i, q in enumerate(desenho[-1]) if q == ":"]
        livre = lambda i: next((h for h, linha in enumerate(reversed(desenho)) if linha[i] != ":"), alto)
        um = min((i for i in vao if i <= larg // 2), key=lambda i: (-livre(i), abs(i - larg / 4)))
        for i in {um, min(vao, key=lambda i: abs(i - (larg - 1 - um)))}:
            luz(p, x0 + larg - 1 - i, y - 1, z)


def fachada(p, c, x0, x1, z, y, alto, desenho, contorno=None):
    """A frente da casa: parede de dois blocos, pilastra branca nas pontas, cornija e a platibanda. Devolve a altura em que ela começa."""
    f = contorno or cal(c)
    p.encher((x0, y, z), (x1, y + alto, z + 1), c.faixa).encher((x0, y, z), (x1, y, z), "cut_sandstone")
    for x in (x0, x1):
        p.encher((x, y + 1, z), (x, y + alto, z), f.cheio())
    p.encher((x0, y + alto, z), (x1, y + alto, z), f.cheio()).encher((x0, y + alto, z - 1), (x1, y + alto, z - 1), f.escada("south", "top"))
    platibanda(p, c, x0, y + alto + 1, z, desenho, contorno, True)
    return y + alto + 1


def gigantes(p, xs, z, y, desenho, x0):
    """Os pés de tijolo que escoram a platibanda por trás. y: a primeira linha dela; z: logo atrás da parede."""
    for x in xs:
        i = x0 + len(desenho[0]) - 1 - x
        alto = sum(linha[i] != "." for linha in desenho) - 2
        p.encher((x, y - 1, z), (x, y + alto - 2, z), "bricks").por(x, y + alto - 1, z, "brick_stairs[facing=north]")


def onda(p, c, x0, z0, x1, z1, y=CHAO + 1):
    """Mureta de jardim da cor da casa, com capa branca e um pilarzinho a cada quatro blocos. Vai reta de um ponto ao outro."""
    f, em_x = cal(c), z0 == z1
    for i in range(max(x1 - x0, z1 - z0) + 1):
        x, z = (x0 + i, z0) if em_x else (x0, z0 + i)
        p.por(x, y - 1, z, PEDRA).por(x, y, z, c.faixa).por(x, y + 1, z, f.laje("bottom"))


def porta_da_rua(p, e, c, x, y, z, luzes=(1,), **capa):
    """Porta no fundo da parede grossa, com moldura branca, bandeira de vidro e lampião na pingadeira. O capacho fica no vão."""
    f = cal(c)
    p.encher((x - 1, y, z), (x + 1, y + 3, z), f.cheio()).encher((x, y, z), (x, y + 2, z), "air")
    p.encher((x - 1, y + 3, z - 1), (x + 1, y + 3, z - 1), f.laje("bottom"))
    porta(p, x, y, z + 1, "north", c.porta)
    p.por(x, y + 2, z + 1, e.vidro)
    for d in luzes:
        p.por(x + d, y + 2, z - 1, e.luz + "[hanging=true]")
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


# ------------------------------------------------------------------ o estilo
def _sol(x, z, d):
    """O calçamento da praça da cidade: um sol de barro que sai da roda e abre em raios, compridos e curtos, pela pedra clara."""
    g = math.degrees(math.atan2(z, x)) % 360
    k, meio = round(g / 15) % 24, 15 * round(g / 15)
    comprido = 12 if k % 2 == 0 else 7
    larg = math.radians(abs(g - meio)) * d                                       # a distância até o meio do raio
    if d < 10.6 + comprido and larg < 2.1 * (1 - (d - 10.6) / comprido):
        return "terracotta" if k % 2 == 0 else "orange_terracotta"
    return CALCADA(x + 99, 0, z + 99)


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
    madeira="acacia", esteio="stripped_acacia_log",
    base=PEDRA,
    piso=mistura("terracotta*5|brown_terracotta"),
    ladrilho=CALCADA,
    capa="mud_brick", movel="acacia",
    rua=mistura("packed_mud*11|rooted_dirt"),
    pedra=CALCADA,
    roda=mistura("packed_mud"), risco=mistura("smooth_sandstone"), aro=mistura("cut_sandstone"),
    praca=_sol,
    chao=DO_LUGAR, terra="packed_mud", canteiro="rooted_dirt",
    jardim=FLORES,
    arbusto="azalea|flowering_azalea*2",
    moita="flowering_azalea*2|azalea|cactus_flower",
    mato="short_dry_grass*6|tall_dry_grass*3|dead_bush",
    beira="short_dry_grass*4|tall_dry_grass*2|crimson_roots*2|warped_roots*2|cactus_flower*2|torchflower",
    mureta="smooth_sandstone*3|cut_sandstone",
    sebe="flowering_azalea_leaves[persistent=true]*8|azalea_leaves[persistent=true]*7|cherry_leaves[persistent=true]*5",
    pe="cut_sandstone", guia="smooth_sandstone*3|cut_sandstone",
    degrau="sandstone_stairs", degrau_da_cidade="smooth_sandstone_stairs", aterro="packed_mud", arrimo="cut_sandstone", ponte="acacia_planks", estaca="acacia_log",
    arvore=lambda p, x, y, z, s: juazeiro(p, x, y, z, 4, s),
    sombra=lambda p, x, y, z, s: umbuzeiro(p, x, y, z, s),
    alta=lambda p, x, y, z, s: mandacaru(p, x, y, z, 7 + s % 2, ("east", "west"), s),
)


def empena(p, t, xs, zs, y, pano=adobe):
    """As paredes do lado, de y até a telha."""
    for x in xs:
        for z in zs:
            for h in range(y, t.altura(x, z) + 1):
                p.por(x, h, z, pano)


def caiada(c=None):
    """A parede que só se vê da sala e da sombra do alpendre: cal, com um barrado da cor da casa. Na casa branca o barrado é azul."""
    barrado = "smooth_quartz" if c is None else "light_blue_concrete" if c.faixa == "smooth_quartz" else c.faixa
    return lambda x, y, z: barrado if y == CHAO + 2 else "smooth_quartz"


def calcada_alta(p, x0, x1, z0, z1, degraus, y=CHAO + 1):
    """A calçada alta da frente, com os degraus de onde se sobe. degraus: pares (de, até)."""
    p.encher((x0, y, z0), (x1, y, z1), CALCADA)
    for a, b in degraus:
        p.encher((a, y, z0 - 1), (b, y, z0 - 1), DEGRAU)


def recorte(c, larg, k):
    """O desenho da platibanda desta casa: cada planta começa num ponto da lista, e cada cor anda um."""
    d = list(RECORTES[larg].values())
    return d[(k + E.cores.index(c)) % len(d)]


def corpo(p, c, x0, x1, z, z1, alto, desenho, frente, fundo, faces=None, piso=None, contorno=None, atras=None):
    """A casa sem móveis: pedra embaixo, sala vazia, paredes de adobe e as duas águas baixas que a platibanda esconde.

    x0 a x1: as paredes de fora; z: a fachada (dois blocos de grossura); z1: a parede de trás. faces: até onde vai a fachada, quando ela é mais larga.
    atras: do que é a parede de trás; sem dizer, ela é caiada.
    """
    e, F = E, CHAO + 1
    p.encher((x0, 0, z), (x1, F, z1), e.base).encher((x0 + 1, F, z + 2), (x1 - 1, F, z1 - 1), piso or e.piso)
    p.encher((x0 + 1, F + 1, z + 2), (x1 - 1, F + alto, z1 - 1), "air")
    t = Telhado(e)
    t.duas_aguas(x0 - 1, x1 + 1, z + 2, z + 2 + len(frente) + len(fundo), F + alto, frente, fundo)
    lados, fundos = [(x, h) for x in (x0, x1) for h in range(z + 2, z1 + 1)], [(x, z1) for x in range(x0 + 1, x1)]
    for x, h in lados:
        empena(p, t, (x,), (h,), F + 1)
    empena(p, t, range(x0 + 1, x1), (z1,), F + 1, atras or caiada(c))
    t.por(p, lados + fundos)
    a, b = faces or (x0, x1)
    p.encher((a, 0, z), (b, F, z + 1), e.base)
    topo = fachada(p, c, a, b, z, F + 1, alto, desenho, contorno)
    gigantes(p, [a + (b - a) * k // 4 for k in (1, 2, 3)], z + 2, topo, desenho, a)
    return t


def alpendre(p, c, t, x0, x1, z0, z1, xs, luzes, F=CHAO + 1):
    """O alpendre de trás: chão de pedra, colunas caiadas e a viga em que a telha descansa, com lampião pendurado. O telhado já foi posto com a casa."""
    viga = t.c[xs[1], z1][1] - 1
    p.encher((x0, 0, z0), (x1, F, z1), E.base).encher((x0, F, z0), (x1, F, z1), E.ladrilho)
    for x in xs:
        p.encher((x, F + 1, z1), (x, viga - 1, z1), caiada(c))
    p.encher((x0 - 1, viga, z1), (x1 + 1, viga, z1), E.esteio + "[axis=x]")
    for x in luzes:
        p.por(x, viga - 1, z1, E.luz + "[hanging=true]")


def ladrilhado(p, x0, z0, x1, z1, y, cor="white"):
    """Ladrilho hidráulico: o desenho fecha de dois em dois blocos."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.por(x, y, z, "%s_glazed_terracotta[facing=%s]" % (cor, ("north", "east", "west", "south")[(x - x0) % 2 + 2 * ((z - z0) % 2)]))


def bolo(p, x, y, z, tampo="bamboo_mosaic_slab"):
    """Bolo numa mesa de tampo cheio: no andaime, que é a mesa das vilas, ele não para em pé."""
    p.por(x, y, z, tampo + "[type=top]").por(x, y + 1, z, "cake")


def telha_de_vidro(p, t, *lugares):
    """A telha de vidro, que põe um quadrado de sol no meio da sala. Fica rente ao telhado: na fiada de cima, que tem o bloco inteiro."""
    for x, z in lugares:
        z = next(h for h in (z, z + 1, z - 1) if t.c[x, h][2] == "t")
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
    alpendre(p, c, t, 1, 11, 13, 14, (1, 6, 11), (9,))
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
    alpendre(p, c, t, 1, 15, 14, 15, (1, 6, 10, 15), (8,))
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
    p.encher((10, F + 1, 8), (12, F + 1, 8), e.mesa), bolo(p, 11, F + 1, 8)
    p.por(10, F + 2, 8, "potted_cactus").por(12, F + 2, 8, "candle[candles=3,lit=true]")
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
    alpendre(p, c, t, 3, 11, 12, 13, (3, 7, 11), ())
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
    bolo(p, 7, F + 1, 7, "smooth_quartz_slab"), bolo(p, 8, F + 1, 7, "smooth_quartz_slab"), p.por(8, F + 2, 7, "cake[bites=3]")      # um inteiro e um já cortado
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
    porta_da_rua(p, e, c, 6, F + 1, 3, (-1, 1), gente=2)
    janela_da_rua(p, e, c, 3, F + 2, 3), janela_da_rua(p, e, c, 9, F + 2, 3, k=1)
    toldo(p, 1, 11, F + 5, 2, (TOLDO[c.faixa], "smooth_quartz"))
    banco(p, 2, F + 1, 2, "north", "acacia"), banco(p, 4, F + 1, 2, "north", "acacia"), pote(p, 11, F + 1, 2, False), pote(p, 1, F + 1, 2, False)
    p.por(10, F + 1, 2, "note_block").por(8, F + 1, 2, "acacia_stairs[facing=south]")
    # fundos: a latada, com a banca de trabalho na sombra, e a palma
    porta(p, 6, F + 1, 10, "south", c.porta)
    p.encher((5, F, 11), (7, F, 11), FUNDO)
    janela(p, e, c, 3, F + 2, 10, "south", k=2), janela(p, e, c, 9, F + 2, 10, "south", k=1)
    latada(p, 1, 12, 5, 13, C + 1, ((1, 13), (5, 13)), (3, 12))
    p.por(2, C + 1, 11, "crafting_table").por(3, C + 1, 11, "stripped_acacia_log[axis=x]").por(1, C + 1, 11, "barrel[facing=up]").por(3, C + 2, 11, "acacia_trapdoor[facing=north,half=bottom,open=false]")
    for x, alto, flor in ((2, 1, True), (4, 2, True), (6, 1, False), (8, 1, True)):        # a de x = 8 é baixa: por cima dela passa o braço do mandacaru
        palma(p, x, C + 1, 14, alto, flor)
    for x, b in ((1, "tall_dry_grass"), (3, "short_dry_grass"), (6, "cactus_flower"), (8, "short_dry_grass"), (10, "tall_dry_grass")):
        p.por(x, C + 1, 15, b)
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
    p.marcar("porta", 6, F + 1, 11, "south").marcar("quintal", 7, C + 1, 12).marcar("ponto", 6, F + 1, 2)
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
    t = corpo(p, c, 1, 15, 4, 13, 8, RECORTES["algodao"]["algodao"], "btb", "btbtbtb", faces=(0, 16), piso=mistura("packed_mud*4|brown_terracotta"), atras=adobe)
    alpendre(p, c, t, 1, 15, 14, 15, (1, 6, 10, 15), (3, 8, 13))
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
    lados = [(x, z) for x in (0, 6, 12, 18) for z in range(6, 12)]
    for x, z in lados:
        empena(p, t, (x,), (z,), F + 1, adobe if x in (0, 18) else caiada())
    for i, cor in enumerate(cores):
        empena(p, t, range(6 * i + 1, 6 * i + 6), (11,), F + 1, caiada(cor))
    t.por(p, [q for q in lados if q[0] in (0, 18)] + [(x, 11) for x in range(1, 18)])
    p.encher((0, 0, 12), (18, F, 12), e.base).encher((0, F, 12), (18, F, 12), e.ladrilho).encher((0, F + 4, 12), (18, F + 4, 12), e.esteio + "[axis=x]")
    for x, cor in zip((0, 6, 12, 18), (cores[0], cores[0], cores[1], cores[2])):
        p.encher((x, F + 1, 12), (x, F + 3, 12), caiada(cor))
    for x in (3, 9, 15):
        p.por(x, F + 3, 12, e.luz + "[hanging=true]")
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
        p.encher((x + 1, F + 4, 3), (x + 5, F + 4, 3), f.laje("bottom")).por(a + (a - b) // 2, F + 3, 3, e.luz + "[hanging=true]")
        porta(p, a, F + 1, 11, "south", cor.porta), janela(p, e, cor, b, F + 2, 11, "south", k=i)
        p.encher((a - 1, F, 13), (a + 1, F, 13), FUNDO)
        # dentro
        cama(p, b, F + 1, 9, "south", cor.pano), bau(p, b + (1 if i != 1 else -1), F + 1, 10, "north")
        ladrilhado(p, x + 2, 7, x + 3, 8, F, ("white", "orange", "light_blue")[i])
        mesa(p, e, b, F + 1, 6, ("potted_cactus", None, "candle[candles=3,lit=true]")[i])
        if i == 1:
            bolo(p, b, F + 1, 6)
        canto = x + 5 if i != 1 else x + 1
        p.por(canto, F + 1, 7, "smoker[facing=%s]" % ("west" if i != 1 else "east")).por(canto, F + 1, 8, "barrel[facing=up]").por(canto, F + 1, 6, "decorated_pot")
        prateleira(p, e, canto, F + 3, 8, "west" if i != 1 else "east", *(("bread", "bowl", "apple"), ("honey_bottle", "cookie", "sugar"), ("book", "string", "feather"))[i])
        viga(p, e, x + 1, x + 5, F + 4, 8, x + 3)
        p.marcar("porta", a, F + 1, 12, "south")
    for x in (6, 12):
        fico(p, x, F + 1, 1, 3)
    banco(p, 0, F + 1, 3, "north", "acacia"), banco(p, 18, F + 1, 3, "north", "acacia")
    # quintal: uma fileira de palma, a cisterna de todos e o varal
    palma(p, 2, C + 1, 15, 2), palma(p, 4, C + 1, 15, 3), p.por(5, C + 1, 14, "cactus_flower").por(1, C + 1, 14, "tall_dry_grass").por(3, C + 1, 15, "short_dry_grass").por(1, C + 1, 15, "cactus_flower")
    cisterna(p, 9, C + 1, 15, 1.6)
    varal_de_chita(p, 13, C + 1, 15, 5, k)
    vara(p, [(x, z) for x in (0, 6, 12, 18) for z in range(13, 16)] + [(x, 16) for x in range(19) if x not in (2, 4)])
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


# ------------------------------------------------------------------ o terreiro, os verdes, a benzedeira e a pracinha
def terreiro_dos_galetos(c):
    """A casa dos galetos tem cara de galo: dois olhos redondos, o bico em cima da entrada e a crista no lugar da platibanda."""
    e, C = E, CHAO
    p = Peca(15, 18, 15)
    f = cal(c)
    cerca_de_vara(p, 0, 0, 14, 14, (6, 7, 8))
    for x in (6, 8):
        p.encher((x, C + 1, 0), (x, C + 2, 0), f.cheio()).por(x, C + 3, 0, e.luz)
    p.por(7, C + 1, 0, e.portao + "[facing=north,open=true]")
    p.encher((6, C, 1), (8, C, 7), CALCADA)
    # a casa: meia-água de adobe atrás da cara
    p.encher((2, 0, 8), (12, C, 13), e.base).encher((3, C, 10), (11, C, 12), mistura("packed_mud*3|mud_bricks|brown_terracotta"))
    p.encher((3, C + 1, 10), (11, C + 5, 12), "air")
    t = Telhado(e)
    t.agua(range(1, 14), range(10, 15), C + 4, "btbtb", "north")
    for x in (2, 12):
        empena(p, t, (x,), range(10, 14), C + 1)
        p.encher((x, C + 3, 11), (x, C + 3, 12), "acacia_fence")
    empena(p, t, range(3, 12), (13,), C + 1)
    p.encher((6, C + 3, 13), (8, C + 3, 13), "acacia_fence")
    t.por(p, [(x, z) for x in range(2, 13) for z in range(10, 14) if x in (2, 12) or z == 13])
    # a cara: cantos comidos em cima, olho branco com sobrancelha, bico em dois blocos e barbela dos lados da entrada
    p.encher((2, C + 1, 8), (12, C + 8, 9), c.faixa).encher((2, C + 1, 8), (12, C + 1, 8), "cut_sandstone")
    for x, lado in ((2, "east"), (12, "west")):
        p.encher((x, C + 1, 8), (x, C + 7, 8), f.cheio()).por(x, C + 8, 8, f.escada(lado)).por(x, C + 8, 9, f.escada(lado))
    for x in (4, 10):
        for a, b in disco(1.5):
            p.por(x + a, C + 6 + b, 8, "white_concrete")
        p.por(x, C + 6, 8, "black_concrete").encher((x - 1, C + 8, 7), (x + 1, C + 8, 7), "red_nether_brick_slab[type=bottom]")
        ponta = 2 if x == 4 else 12
        p.por(ponta, C + 8, 7, "red_nether_brick_slab[type=bottom]").por(ponta, C + 7, 7, e.luz + "[hanging=true]")
    p.encher((6, C + 1, 8), (8, C + 3, 9), "air")
    p.encher((6, C + 5, 7), (8, C + 5, 7), "orange_concrete").por(7, C + 5, 6, "orange_concrete").por(7, C + 4, 7, "orange_concrete").por(7, C + 6, 7, "cut_copper_stairs[facing=south]")
    p.por(7, C + 3, 7, e.luz + "[hanging=true]")                                # ele segura o lampião no bico
    for x in (6, 8):
        p.encher((x, C + 3, 7), (x, C + 4, 7), "red_concrete")
    for a, h in enumerate((5, 4, 1, 4, 3)):                                     # a crista, de três gomos
        for x in {7 - a, 7 + a}:
            p.encher((x, C + 9, 8), (x, C + 8 + h, 8), "red_concrete").por(x, C + 9, 9, "red_concrete")
    # dentro: ninhos na parede do fundo e um poleiro de frente para a entrada
    poleiro(p, e, 7, C + 1, 11, "north", 1)
    for x in (3, 4, 10, 11):
        p.por(x, C + 1, 12, "barrel[facing=north]").por(x, C + 2, 12, "hay_block[axis=x]" if x % 2 else "composter[level=6]")
    p.por(3, C + 1, 10, "hay_block[axis=y]").por(3, C + 2, 10, e.luz).por(11, C + 1, 10, "hay_block[axis=y]").por(11, C + 2, 10, e.luz)
    # o quintal deles: a latada com o poleiro de dia, água fresca e milho; do outro lado, mandacaru e palma
    latada(p, 10, 2, 13, 6, C + 1)
    poleiro(p, e, 12, C + 1, 4, "west", 1)
    p.por(12, C + 1, 6, "hay_block[axis=x]").por(11, C + 1, 6, "water_cauldron[level=3]").por(13, C + 1, 3, "hay_block[axis=y]").por(12, C + 1, 2, "decorated_pot").por(11, C + 1, 2, "composter[level=7]")
    mandacaru(p, 3, C + 1, 4, 4, ("south",), 1)
    palma(p, 2, C + 1, 2, 2), palma(p, 2, C + 1, 6), palma(p, 4, C + 1, 2)
    for x, z, b in ((2, 4, "smooth_sandstone_slab"), (4, 4, "smooth_sandstone"), (5, 7, "short_dry_grass"), (2, 1, "tall_dry_grass"), (1, 4, "short_dry_grass"), (9, 7, "decorated_pot"), (1, 13, "tall_dry_grass"), (13, 12, "short_dry_grass"), (13, 8, "tall_dry_grass")):
        p.por(x, C + 1, z, b)
    ladrilho(p, 7, C, 2)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 7, C + 1, 6)
    return p.fechar()


def jardim_de_cactos(c):
    """O jardim do lajedo: mandacaru velho no alto da pedra, um caminho que dá a volta nela e cacto em flor por toda parte."""
    e, C = E, CHAO
    p = Peca(15, 19, 15)
    cx, cz, f = 7, 7, cal(c)
    onda(p, c, 0, 0, 5, 0), onda(p, c, 9, 0, 14, 0), onda(p, c, 0, 0, 0, 14), onda(p, c, 14, 0, 14, 14), onda(p, c, 0, 14, 14, 14)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14), (0, 7), (14, 7), (5, 0), (9, 0)):
        p.encher((x, C + 1, z), (x, C + 2, z), f.cheio()).por(x, C + 3, z, e.luz if x in (5, 9) else "decorated_pot" if z != 7 else "potted_cactus")
    # o caminho em roda e a pedra
    for a, b in disco(5.4) - disco(3.6):
        p.por(cx + a, C, cz + b, CALCADA)
    p.encher((6, C, 0), (8, C, 2), CALCADA)
    rocha(p, 7, C, 7, 3.4, 3.2, 3.6, 2), rocha(p, 5, C, 8, 2.2, 2, 2.6, 5)
    p.encher((7, C, 7), (7, C + 3, 7), ROCHA)
    mandacaru(p, 7, C + 4, 7, 8, ("east", "west", "south"))
    for x, z in ((8, 5), (4, 6), (9, 8)):                                       # coroa-de-frade nas frestas da pedra
        h = max(h for h in range(C, C + 5) if p.ver(x, h, z) is not None)
        if not p.ver(x, h, z)[0].endswith("_slab"):
            p.por(x, h + 1, z, "cactus_flower")
    # a latada do fundo, para sentar olhando
    latada(p, 4, 12, 10, 13, C + 1)
    for x in (5, 6, 8, 9):
        banco(p, x, C + 1, 13, "north", "acacia")
    p.por(7, C + 1, 13, "decorated_pot").por(7, C + 3, 12, e.luz + "[hanging=true]")
    # as plantas dos cantos
    for x, z, alto in ((2, 2, 3), (3, 3, 1), (2, 4, 2), (12, 2, 2), (11, 3, 1), (12, 4, 4), (2, 10, 2), (2, 12, 4), (12, 11, 3)):
        palma(p, x, C + 1, z, alto)
    plantio(p, 1, 1, 13, 13, FLORES, 7, .75)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 2).marcar("ponto", 7, C + 1, 11)
    return p.fechar()


def pomar(c):
    """Umbu e caju na beira de um açude pequeno, com roupa quarando nas pedras e um balanço debaixo da copa."""
    e, C = E, CHAO
    p = Peca(15, 13, 15)
    cerca_de_vara(p, 0, 0, 14, 14, (6, 7, 8), semente=4)
    for x in (5, 9):
        p.encher((x, C + 1, 0), (x, C + 2, 0), "acacia_wood[axis=y]").por(x, C + 3, 0, e.luz)
    # o açude: raso, fechado de barro e pedra em toda a volta
    onde = lambda x, z: math.hypot((x - 10) / 1.15, z - 9.5) < 2.7 + .4 * math.sin(math.atan2(z - 9.5, x - 10) * 3 + 1)
    lago = {(x, z) for x in range(5, 14) for z in range(5, 14) if onde(x, z)}
    volta = {(x + a, z + b) for x, z in lago for a, b in PASSO.values()} - lago
    for x, z in lago:
        p.por(x, C - 1, z, "clay").por(x, C, z, "water[level=0]")
    for x, z in volta:
        p.por(x, C, z, mistura("packed_mud*4|granite*2|clay")(x, 0, z)).por(x, C - 1, z, "packed_mud")
    p.por(9, C, 10, "sea_pickle[pickles=3,waterlogged=true]").por(11, C, 8, "sea_pickle[pickles=4,waterlogged=true]").por(10, C + 1, 11, "lily_pad").por(12, C + 1, 10, "lily_pad").por(11, C + 1, 10, "lily_pad")
    for x, z in sorted(volta):                                                  # a taboa da beira
        if z > 10 and acaso(x, 1, z, 6) < .7 and p.ver(x, C + 1, z) is None:
            p.por(x, C, z, "mud").encher((x, C + 1, z), (x, C + 1 + int(acaso(x, 2, z, 6) * 3), z), "sugar_cane[age=0]")
    # as pedras onde a roupa quara
    rocha(p, 12, C + 1, 5, 1.9, 1.5, 1.7, 3), rocha(p, 9, C + 1, 5, 1.2, 1.1, 1.2, 4)
    for x, z, cor in ((12, 5, "red"), (11, 5, "yellow"), (12, 4, "light_blue"), (13, 5, "white"), (9, 5, "pink")):
        h = max(h for h in range(C, C + 6) if p.ver(x, h, z) is not None)
        p.por(x, h, z, "granite").por(x, h + 1, z, cor + "_carpet")
    p.por(10, C + 1, 6, "composter").por(10, C + 2, 6, "white_carpet")
    cajueiro(p, 4, C + 1, 5, 2)
    umbuzeiro(p, 3, C + 1, 12, 3)
    # o balanço
    p.por(1, C + 4, 7, "acacia_wood[axis=y]").encher((1, C + 2, 7), (1, C + 3, 7), "iron_chain[axis=y]").por(1, C + 1, 7, "acacia_slab[type=top]")
    # os caminhos de barro, o banco e a colheita
    p.encher((6, C, 0), (8, C, 4), mistura("packed_mud*5|smooth_sandstone*2"))
    for x, z in ((6, 5), (7, 5), (7, 6), (6, 6), (6, 7), (6, 8), (5, 8), (5, 9), (6, 9), (6, 10)):
        if p.ver(x, C, z) is None:
            p.por(x, C, z, "packed_mud")
    banco(p, 6, C + 1, 11, "east", "acacia"), banco(p, 6, C + 1, 12, "east", "acacia")
    p.por(5, C + 1, 3, "composter[level=8]").por(5, C + 2, 3, "sea_pickle[pickles=4,waterlogged=false]").por(4, C + 1, 3, "barrel[facing=up]")
    lampiao(p, e, 9, C + 1, 3), lampiao(p, e, 7, C + 1, 13)
    palma(p, 12, C + 1, 2, 2), palma(p, 2, C + 1, 2)
    for x in range(1, 14):
        for z in range(1, 14):
            if p.ver(x, C + 1, z) is None and p.ver(x, C, z) is None and acaso(x, 0, z, 41) < .3:
                p.por(x, C + 1, z, ("leaf_litter[facing=north,segment_amount=3]", "short_dry_grass", "leaf_litter[facing=east,segment_amount=2]", "tall_dry_grass", "crimson_roots")[int(acaso(x, 1, z, 41) * 5)])
                p.por(x, C, z, e.canteiro)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, C + 1, 3).marcar("ponto", 6, C + 1, 9)
    return p.fechar()


class Liso:
    """Contorno de concreto, que não tem laje nem degrau: esses ficam de quartzo branco."""

    def __init__(self, bloco):
        self.bloco = bloco

    def cheio(self):
        return self.bloco

    def escada(self, lado, half="bottom"):
        return CAL.escada(lado, half)

    def laje(self, tipo="bottom"):
        return CAL.laje(tipo)


def casa_da_benzedeira(c):
    """Casinha baixa e caiada, de barrado colorido e vasos de flor no nicho do alto. Ela atende no arco do lado da porta, debaixo dos molhos de erva que secam."""
    e, C, F = E, CHAO, CHAO + 1
    p = Peca(13, 18, 16)
    b = Cor("smooth_quartz", "warped_door", "warped_trapdoor", ("potted_allium", "potted_blue_orchid", "potted_fern"), c.pano)
    ervas = "allium*3|lily_of_the_valley*3|cornflower*2|azure_bluet*2|blue_orchid|warped_roots*2|crimson_roots"
    t = corpo(p, b, 1, 11, 4, 11, 5, RECORTES["nicho"]["nicho"], "bt", "btbtb", contorno=Liso(c.faixa))
    p.encher((2, F + 1, 4), (10, F + 1, 4), c.faixa)
    for x, flor in ((4, "potted_red_tulip"), (6, "potted_flowering_azalea_bush"), (8, "potted_orange_tulip")):
        p.por(x, F + 7, 4, flor)
    calcada_alta(p, 1, 11, 2, 3, [(8, 10)])
    porta_da_rua(p, e, b, 9, F + 1, 4, gente=0)
    # o arco: a banca, os molhos pendurados na viga e as garrafas atrás
    p.encher((2, F + 1, 4), (6, F + 3, 5), "air").encher((3, F + 4, 4), (5, F + 4, 5), "air").encher((2, F, 4), (6, F, 7), CALCADA)
    for x, lado in ((2, "west"), (6, "east")):
        for z in (4, 5):
            p.por(x, F + 4, z, CAL.escada(lado, "top"))
    p.encher((2, F + 1, 8), (7, t.altura(4, 8), 8), "smooth_quartz")
    for z in (6, 7):
        p.encher((7, F + 1, z), (7, t.altura(7, z), z), "smooth_quartz")
    p.encher((2, F + 4, 6), (6, F + 4, 6), "stripped_acacia_log[axis=x]")
    for x, b_ in ((2, "hanging_roots"), (3, "spore_blossom"), (4, "hanging_roots"), (6, "hanging_roots")):
        p.por(x, F + 3, 6, b_)
    p.por(5, F + 3, 6, e.luz + "[hanging=true]")
    banca(p, "benzedeira", 4, F + 1, 5)
    p.por(3, F + 1, 5, "barrel[facing=up]").por(3, F + 2, 5, "potted_allium").por(2, F + 1, 5, "decorated_pot")
    prateleira(p, e, 3, F + 3, 7, "north", "glass_bottle", "honey_bottle", "glass_bottle"), prateleira(p, e, 5, F + 3, 7, "north", "allium", "fern", "lily_of_the_valley")
    p.por(2, F + 1, 7, "composter[level=6]").por(2, F + 2, 7, "potted_fern").por(5, F + 1, 7, "water_cauldron[level=3]")
    porta(p, 7, F + 1, 7, "west", b.porta)
    # a primavera que sobe pela ponta da parede e deita por cima do arco
    p.encher((1, F + 1, 3), (1, F + 3, 3), "acacia_fence")
    flor = mistura("cherry_leaves[persistent=true]*4|flowering_azalea_leaves[persistent=true]*4|azalea_leaves[persistent=true]*3", 8)
    for x, y in ((1, 3), (1, 4), (1, 5), (2, 4), (2, 5), (3, 5), (4, 5), (5, 5), (0, 4), (0, 5), (0, 3)):
        p.por(x, F + y, 3, flor)
    # na frente, ervas com pedra caiada na beira
    p.encher((8, C, 0), (10, C, 0), CALCADA)
    for x in range(0, 13, 2):
        if x not in (8, 10):
            p.por(x, C, 0, PEDRA).por(x, C + 1, 0, "smooth_quartz_slab[type=bottom]")
    plantio(p, 0, 0, 7, 1, ervas, 21, 1), plantio(p, 11, 0, 12, 1, ervas, 22, 1), plantio(p, 12, 2, 12, 10, ervas, 23, .8)
    # fundos: o canteiro suspenso em girau, a água e a palma
    porta(p, 9, F + 1, 11, "south", b.porta)
    p.encher((8, F, 12), (10, F, 12), FUNDO).por(9, F + 3, 13, e.luz + "[hanging=true]")
    janela(p, e, b, 4, F + 2, 11, "south"), janela(p, e, b, 11, F + 2, 8, "east", k=1)
    for x in range(1, 6):
        if x in (1, 5):
            p.por(x, C + 1, 14, "acacia_fence")
        p.por(x, C + 2, 14, "rooted_dirt").por(x, C + 2, 13, "acacia_trapdoor[facing=north,half=bottom,open=true]").por(x, C + 2, 15, "acacia_trapdoor[facing=south,half=bottom,open=true]")
        p.por(x, C + 3, 14, ("allium", "lily_of_the_valley", "torchflower", "azure_bluet", "fern")[x - 1])
    pote(p, 7, C + 1, 13), palma(p, 11, C + 1, 14, 2), p.por(12, C + 1, 12, "short_dry_grass").por(7, C + 1, 15, "tall_dry_grass")
    # dentro: a cama na volta do L, a mesa de ervas e o fogão
    cama(p, 3, F + 1, 10, "west", "white"), bau(p, 5, F + 1, 9, "south")
    p.por(2, F + 1, 9, "bookshelf").por(2, F + 2, 9, "potted_fern").por(6, F + 1, 9, "barrel[facing=up]").por(6, F + 2, 9, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]")
    p.por(10, F + 1, 10, "smoker[facing=west]").por(10, F + 1, 9, "barrel[facing=up]").por(10, F + 2, 9, "candle[candles=3,lit=true]")
    assento(p, 8, F + 1, 6, "north", "acacia"), mesa(p, e, 10, F + 1, 6, "potted_lily_of_the_valley")
    prateleira(p, e, 10, F + 3, 8, "west", "bowl", "honey_bottle", "bread")
    ladrilhado(p, 8, 7, 9, 10, F, "light_blue")
    viga(p, e, 2, 10, F + 4, 9, 4, 9)
    p.por(6, F + 3, 9, "hanging_roots").por(8, F + 3, 9, "hanging_roots")
    telha_de_vidro(p, t, (9, 8))
    chamine(p, e, 11, 10, F + 5, F + 8, "smooth_quartz", "spruce_trapdoor")
    p.marcar("ponto", 9, C + 1, 0)
    return p.fechar()


def pracinha(c):
    """A pracinha do relógio de sol: uma vela de alvenaria com o sol pintado e, no chão, as horas, cada pedra de uma cor. O ladrilho da entrada é o meio-dia."""
    e, C = E, CHAO
    p = Peca(17, 18, 17)
    f, cx, cz = CAL, 8, 9
    for a, b in disco(7.6):
        x, z, d = cx + a, cz + b, math.hypot(a, b)
        if p.dentro(x, C, z):
            p.por(x, C, z, "terracotta" if 5 < d < 6 else CALCADA)
    p.encher((7, C, 0), (9, C, 2), CALCADA)
    # a vela: um triângulo de pé, da cor da casa, contornado de branco e com o sol em relevo
    x0, x1 = 2, 13
    p.encher((x0 - 1, C + 1, cz), (x1 + 1, C + 1, cz + 1), "cut_sandstone")
    for x in range(x0, x1):
        h = C + x
        p.encher((x, C + 2, cz), (x, h, cz), c.faixa).por(x, max(h - 1, C + 2), cz, f.cheio()).por(x, h, cz, f.escada("east"))
    p.encher((x0 + 1, C + 2, cz), (x1, C + 2, cz), f.cheio()).encher((x1, C + 2, cz), (x1, C + 13, cz), f.cheio()).encher((x0 + 2, C + 2, cz + 1), (x1, C + 2, cz + 1), f.escada("north"))
    for a, b in disco(2.3):
        p.por(10 + a, C + 5 + b, cz, f.cheio() if (a, b) in aro(2.3) else "orange_concrete")
    p.por(10, C + 5, cz, "red_concrete")
    # as horas
    for k, (x, z) in enumerate(((1, 9), (2, 6), (4, 4), (6, 3), (10, 3), (12, 4), (14, 6), (15, 9))):
        p.por(x, C + 1, z, E.cores[k % 4].faixa).por(x, C + 2, z, "decorated_pot" if k % 2 else "potted_cactus")
        luz(p, x + (cx - x) // 4 if abs(x - cx) > 3 else x, C, z + 1, e.bulbo)
    # atrás, a sombra do juazeiro com o banco em roda
    banco_da_arvore(p, e, 8, C + 1, 14, 5, e.arvore)
    for x, lado in ((1, "east"), (15, "west")):
        banco(p, x, C + 1, 12, lado, "acacia"), banco(p, x, C + 1, 13, lado, "acacia")
        lampiao(p, e, x, C + 1, 15)
    fico(p, 2, C + 1, 2, 3), fico(p, 14, C + 1, 2, 3)
    lampiao(p, e, 5, C + 1, 0), lampiao(p, e, 11, C + 1, 0)
    plantio(p, 0, 0, 4, 3, FLORES, 31, .7), plantio(p, 12, 0, 16, 3, FLORES, 32, .7), plantio(p, 0, 15, 4, 16, FLORES, 33, .7), plantio(p, 12, 15, 16, 16, FLORES, 34, .7)
    ladrilho(p, 8, C, 2)
    p.marcar("ponto", 8, C + 1, 4).marcar("ponto", 3, C + 1, 11).marcar("ponto", 13, C + 1, 11)
    return p.fechar()


# ------------------------------------------------------------------ as ruas, a entrada e o que descansa no largo
def _calcada_da_cidade(x, z):
    """O piso das ruas da cidade: pedra clara com um ziguezague de barro no meio."""
    k = z % 8
    return "terracotta" if x - 4 == (k if k < 3 else 4 - k if k < 7 else -1) - 1 and k != 7 or k == 7 and x == 3 else CALCADA(x, 7, z)


def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A rua larga do sertão: terra batida entre dois meios-fios de pedra clara, com fico podado, pedra caiada e planta de seca nas beiras."""
    meio = comprido // 2
    for z in range(comprido):
        for x in range(2, 7):
            p.por(x, 0, z, _calcada_da_cidade(x, z) if calcada else e.rua(x, semente, z))
        for x, fora, tem in ((1, 0, oeste), (7, 8, leste)):
            passa = tem and meio - 8 <= z <= meio + 8
            # o lampião fica na divisa dos lotes, um de cada lado da rua, e nunca na frente de uma porta
            aceso = z == (3 if (x == 1) == (semente % 2 == 0) else comprido - 4) or not tem and z == meio
            k = (z + (6 if x == 7 else 0) + semente) % 13
            p.por(x, 0, z, CALCADA(x, 0, z))
            if passa:
                p.por(fora, 0, z, e.pedra)
            if aceso:
                p.por(x, 1, z, e.pe).encher((x, 2, z), (x, 3, z), e.cerca).por(x, 4, z, e.luz)
            if passa or not 0 < z < comprido - 1:
                continue
            if k == 3 and not aceso:                                              # o fico da rua é podado em coluna: na ladeira a copa larga se soltaria
                p.por(x, 1, z, "smooth_quartz").encher((x, 2, z), (x, 4, z), "azalea_leaves[persistent=true]")
            elif k in (6, 12) and not aceso:
                p.por(x, 1, z, "smooth_quartz_slab[type=bottom]")
            if acaso(fora, 1, z, semente + 2) < .72:
                p.por(fora, 0, z, e.canteiro)
                if p.ver(fora, 1, z) is None:
                    p.por(fora, 1, z, sortear(e.beira, acaso(fora, 2, z, semente)))


def porteira(e, calcada=False):
    """A entrada é uma platibanda sozinha no meio do caminho: dois pilares largos, o arco e, no alto, o leque de sol, igual dos dois lados."""
    C, T, c, f = CHAO, 7, e.cores[0], CAL
    p = Peca(17, 21, 15)
    for z in range(15):
        for x in range(5, 12):
            p.por(x, C, z, CALCADA(x, 0, z) if x in (5, 11) else _calcada_da_cidade(x - 4, z) if calcada else e.rua(x, 0, z))
    p.encher((2, 0, T - 1), (14, C, T + 1), PEDRA).encher((6, C, T - 1), (10, C, T + 1), CALCADA)
    # os pilares e a verga
    for x0 in (3, 11):
        p.encher((x0, C + 1, T - 1), (x0 + 2, C + 6, T + 1), c.faixa).encher((x0, C + 1, T - 1), (x0 + 2, C + 1, T + 1), "cut_sandstone")
        for z in (T - 1, T + 1):
            for x in (x0, x0 + 2):
                p.encher((x, C + 2, z), (x, C + 6, z), f.cheio())
            p.encher((x0 + 1, C + 2, z), (x0 + 1, C + 5, z), "air")
            p.por(x0 + 1, C + 2, z, "potted_cactus" if z < T else "potted_red_tulip")
    p.encher((6, C + 6, T - 1), (10, C + 6, T + 1), c.faixa)
    for z, d, lado in ((T - 1, -1, "south"), (T + 1, 1, "north")):
        p.encher((3, C + 6, z), (13, C + 6, z), f.cheio()).encher((3, C + 6, z + d), (13, C + 6, z + d), f.escada(lado, "top"))
        p.por(6, C + 5, z, f.escada("west", "top")).por(10, C + 5, z, f.escada("east", "top"))
    # a platibanda, com a mesma cara dos dois lados
    desenho = RECORTES[11]["leque"]
    platibanda(p, c, 3, C + 7, T - 1, desenho, f)
    for x in range(3, 14):
        for h in range(C + 7, C + 7 + len(desenho)):
            b = p.ver(x, h, T - 1)
            if b is not None:
                p.por(x, h, T + 1, b[:2])
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T, e.luz + "[hanging=true]")
    # as muretas para os lados, com pote na ponta
    onda(p, c, 0, T, 2, T), onda(p, c, 14, T, 16, T)
    for x in (0, 16):
        p.encher((x, C + 1, T), (x, C + 2, T), f.cheio()).por(x, C + 3, T, e.luz)
    e.alta(p, 2, C + 1, 11, 1), e.alta(p, 14, C + 1, 3, 1)
    for x, z, alto in ((3, 3, 2), (1, 4, 1), (1, 2, 3), (13, 11, 2), (15, 10, 1), (15, 12, 3)):
        palma(p, x, C + 1, z, alto)
    for x in (4, 12):
        p.por(x, C + 1, 1, "smooth_quartz_slab[type=bottom]").por(x, C + 1, 13, "smooth_quartz_slab[type=bottom]")
    for x0, z0, x1, z1 in ((0, 1, 4, 5), (12, 1, 16, 5), (0, 9, 4, 13), (12, 9, 16, 13)):
        plantio(p, x0, z0, x1, z1, FLORES, x0 + z0, .4)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


def tinturaria(p, e, x, y, z):
    """No largo do sítio, a chita que acabou de ser tingida seca no varal, com as tinas do lado."""
    varal_de_chita(p, x - 1, y, z, 5, 1)
    p.por(x - 1, y, z + 1, "water_cauldron[level=3]").por(x, y, z + 1, "composter[level=7]").por(x + 1, y, z + 1, "decorated_pot").por(x + 2, y, z + 1, "composter").por(x + 2, y + 1, z + 1, "yellow_carpet")


def fonte_do_mandacaru(p, e, x, y, z):
    """A fonte da cidade: um mandacaru de azulejo, em gomos, com flor na ponta de cada braço, no meio de uma bacia de água parada."""
    verde = lambda a, b, c: "prismarine_bricks" if (b - y) % 4 == 2 else "dark_prismarine"
    for a, b in disco(3.4):
        p.por(x + a, y - 1, z + b, PEDRA)
        p.por(x + a, y, z + b, ("yellow_concrete", "smooth_quartz")[(a + b) % 2] if (a, b) in aro(3.4) else "water[level=0]")
    for a, b in ((2, 1), (-2, -1), (1, -2), (-1, 2)):
        p.por(x + a, y, z + b, "sea_pickle[pickles=4,waterlogged=true]")
    p.encher((x, y, z), (x, y + 10, z), verde)
    for a, b in PASSO.values():                                                 # os gomos do tronco
        p.encher((x + a, y, z + b), (x + a, y + 9, z + b), verde).por(x + a, y + 10, z + b, "cactus_flower")
    for s, sai, ate in ((-1, 3, 7), (1, 5, 8)):
        p.por(x + 2 * s, y + sai, z, verde).encher((x + 3 * s, y + sai, z), (x + 3 * s, y + ate, z), verde).por(x + 3 * s, y + ate + 1, z, "cactus_flower")
    p.por(x, y + 11, z, "cactus_flower")


def poste(p, e, x, y, z, eixo="x"):
    """O lampião do largo é um mandacaru de ferro pintado: cada braço sobe a uma altura e acaba numa luz."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, e.pe).encher((x, y + 1, z), (x, y + 4, z), "warped_fence").por(x, y + 5, z, e.luz)
    for d, sai, ate in ((-1, 2, 2), (1, 3, 3)):
        p.encher((x + d * dx, y + sai, z + d * dz), (x + d * dx, y + ate, z + d * dz), "warped_fence").por(x + d * dx, y + ate + 1, z + d * dz, e.luz)


def _redondo(p, e, calcada, raio=5.4):
    """O largo em que a rua acaba: chão da rua no meio e pedra clara em volta."""
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - 8, z - 7)
            if d < raio + 1.2 or abs(x - 8) <= 3 and z > 7:
                miolo = d < raio or abs(x - 8) <= 2 and z > 7
                p.por(x, CHAO, z, (_calcada_da_cidade(x - 4, z) if calcada else e.rua(x, 0, z)) if miolo else CALCADA(x, 0, z))


def cacimba(e, calcada=False):
    """A rua desce até a água: uma cacimba redonda em degraus, com a fila de potes esperando a vez e o juazeiro fazendo sombra."""
    C = CHAO
    p = Peca(17, 14, 17)
    _redondo(p, e, calcada)
    cx, cz = 8, 7
    for a, b in disco(4.6):
        x, z, d = cx + a, cz + b, math.hypot(a, b)
        lado = OPOSTO[para_dentro(a, b)]                                        # o lado alto do degrau fica para fora
        p.encher((x, 0, z), (x, C, z), PEDRA)
        if d > 3.6:
            p.por(x, C, z, "smooth_sandstone_stairs[facing=%s]" % lado)
        elif d > 2.4:
            p.por(x, C, z, "air").por(x, C - 1, z, "smooth_sandstone_stairs[facing=%s]" % lado)
        else:
            p.por(x, C, z, "air").por(x, C - 1, z, "air").por(x, C - 2, z, "water[level=0]" if d < 1.5 else CALCADA(x, 0, z)).por(x, 0, z, "clay")
    p.por(cx + 1, C - 2, cz, "sea_pickle[pickles=3,waterlogged=true]")
    # o girau do balde: duas forquilhas, a trave e o balde na corrente
    for x in (cx - 5, cx + 5):
        p.encher((x, C + 1, cz), (x, C + 3, cz), "acacia_log[axis=y]")
    p.encher((cx - 5, C + 4, cz), (cx + 5, C + 4, cz), "stripped_acacia_log[axis=x]").encher((cx, C + 1, cz), (cx, C + 3, cz), "iron_chain[axis=y]").por(cx, C, cz, "cauldron")
    p.por(cx - 3, C + 3, cz, e.luz + "[hanging=true]").por(cx + 3, C + 3, cz, e.luz + "[hanging=true]")
    # a fila de potes, do degrau até a rua
    for x, z in ((3, 9), (3, 10), (4, 11), (4, 12), (4, 13), (4, 15)):
        p.por(x, C + 1, z, "decorated_pot")
    p.por(4, C + 1, 14, "barrel[facing=up]").por(4, C + 2, 14, "decorated_pot")
    juazeiro(p, 13, C + 1, 13, 4, 9)
    banco(p, 12, C + 1, 11, "north", e.madeira), banco(p, 13, C + 1, 11, "north", e.madeira)
    mandacaru(p, 2, C + 1, 2, 7, ("south", "east"), 1), mandacaru(p, 14, C + 1, 1, 6, ("west",), 0)
    for x0, z0, x1, z1 in ((0, 0, 4, 4), (12, 0, 16, 4), (0, 12, 3, 16), (12, 14, 16, 16)):
        plantio(p, x0, z0, x1, z1, FLORES, x0 + z0 + 3, .5)
    p.marcar("ponto", 8, C + 1, 13).marcar("ponto", 8, C + 1, 1)
    ladrilho(p, 8, C, 14)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


def lajedo(e, calcada=False):
    """No fim da rua, o lajedo: sobe-se pela pedra até um banco, ao lado do matacão que o tempo equilibrou lá em cima."""
    C = CHAO
    p = Peca(17, 19, 17)
    _redondo(p, e, calcada)
    rocha(p, 8, C + 1, 5, 7.8, 5.4, 3.5, 3), rocha(p, 14, C + 1, 8, 2.4, 2.6, 2, 8)
    # o alto da pedra, plano, e os degraus cavados
    for x in range(6, 14):
        for z in range(2, 9):
            if math.hypot((x - 9.5) / 1.3, z - 5) < 3.2:
                p.encher((x, C + 1, z), (x, C + 3, z), ROCHA).encher((x, C + 4, z), (x, C + 6, z), "air")
    for i, z in enumerate((11, 10, 9)):
        for x in (8, 9, 10):
            p.encher((x, C + 1, z), (x, C + 1 + i, z), ROCHA).por(x, C + 1 + i, z, "granite_stairs[facing=north]").encher((x, C + 2 + i, z), (x, C + 6, z), "air")
    p.encher((8, C + 3, 8), (10, C + 3, 8), ROCHA).encher((8, C + 4, 8), (10, C + 6, 8), "air")
    # o matacão pousado na beira da laje, e um filho dele ao lado
    p.encher((3, C + 1, 3), (5, C + 3, 5), ROCHA)
    matacao(p, 3, C + 6, 4, 3.2, 2.5, 3.1, 6), matacao(p, 7, C + 4.4, 2, 1.5, 1.2, 1.4, 3)
    for x in (9, 10, 11):
        banco(p, x, C + 4, 4, "north", e.madeira)
    lampiao(p, e, 12, C + 4, 5), lampiao(p, e, 6, C + 1, 12)
    p.por(7, C + 4, 6, "cactus_flower").por(12, C + 4, 7, "decorated_pot")
    mandacaru(p, 14, C + 1, 13, 7, ("east", "north"), 1), palma(p, 2, C + 1, 12, 2), palma(p, 1, C + 1, 14, 1), palma(p, 4, C + 1, 14, 3)
    for x0, z0, x1, z1 in ((0, 10, 5, 16), (12, 11, 16, 16), (0, 0, 16, 1)):
        plantio(p, x0, z0, x1, z1, FLORES, x0 + z0 + 5, .4)
    p.marcar("ponto", 10, C + 4, 3).marcar("ponto", 8, C + 1, 13)
    ladrilho(p, 8, C, 14)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


# ------------------------------------------------------------------ o que o traçado usa
E.leito, E.porteira, E.parado, E.fonte, E.poco, E.mirante, E.poste = leito, porteira, tinturaria, fonte_do_mandacaru, cacimba, lajedo, poste
BIOMAS = ("minecraft:desert", "minecraft:savanna", "minecraft:savanna_plateau", "minecraft:badlands", "minecraft:wooded_badlands")
CASAS = dict(rendeira=casa_da_rendeira, casarao=casarao, doceira=casa_da_doceira, rabequeiro=casa_do_rabequeiro)
GRANDES = dict(armazem=armazem, geminadas=geminadas)
MARCO = caixa_dagua
TERREIRO = terreiro_dos_galetos
VERDES = dict(cactos=jardim_de_cactos, pomar=pomar)
BENZEDEIRA = casa_da_benzedeira
PRACINHA = pracinha
