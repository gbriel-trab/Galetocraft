"""O fiorde: um porto de trabalho do norte da Europa, nos séculos 9 e 10. Gente que planta, tece, pesca, troca e faz barco.

A tábua fica em pé, o telhado é de capim ou de tabuinha íngreme, e quem dá cor é a madeira entalhada da porta e da empena.
Ficam de fora chifre, elmo, escudo, dragão, runa, martelo e tudo o que era de deus. A pesquisa e os endereços estão na documentação do povo.
"""
from ..kit import *
from ..moveis_da_casa import comer, mobiliar
from ..partes import canal, casco, jarros
from ..pecas import Peca
from ..tracado import chao_da_entrada, placa, saida_da_entrada
from .. import barracas

C = CHAO
TABUINHA = Telha("spruce*5|dark_oak*3")
TORRAO = mistura("grass_block*4|moss_block*2")
MATO_DO_TETO = "short_grass*7|fern*3|azure_bluet*2|dandelion|oxeye_daisy|allium"
ESCURO, PAU = "dark_oak_log", "stripped_spruce_log"
# a madeira pintada de cada casa: a família das tábuas e o esteio entalhado
TINTA = ("mangrove", "bamboo", "warped", "waxed_weathered_cut_copper")
ENTALHE = ("stripped_mangrove_log[axis=y]", "stripped_bamboo_block[axis=y]", "stripped_warped_stem[axis=y]", "waxed_weathered_cut_copper")


def aduela(x, y, z):
    """A parede de tábua em pé: cada coluna é uma tábua inteira, do chão ao telhado."""
    return sortear("stripped_spruce_log*6|spruce_log*2|stripped_dark_oak_log*3", acaso(x + z, 0, 0, 3)) + "[axis=y]"


def ao_longo(lado):
    """O passo de quem anda encostado na parede que olha para o lado dito."""
    return abs(PASSO[lado][1]), abs(PASSO[lado][0])


# ------------------------------------------------------------------ partes
def caixa(p, x0, z0, x1, z1, y=C + 1, alto=3, chao=True):
    """Um cômodo de tábua em pé, com o esteio escuro nas quinas e a soleira de pedra. Por dentro fica ar."""
    if chao:
        alicerce(p, E, x0, z0, x1, z1, y - 1)
        p.encher((x0 + 1, y - 1, z0 + 1), (x1 - 1, y - 1, z1 - 1), E.piso)
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air").paredes((x0, y, z0), (x1, y + alto - 1, z1), aduela)
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + alto - 1, z), ESCURO + "[axis=y]")


def portal(p, c, x, z, lado="north", y=C + 1, gente=1, porta_=0):
    """A porta no batente entalhado e pintado, com a verga curva. gente: quantos moram (None: casa solta, sem capacho)."""
    k = E.cores.index(c)
    a, b = ao_longo(lado)
    t, d = Telha(TINTA[k]), PASSO[lado]
    for i in (-1, 1):
        p.encher((x + a * i, y, z + b * i), (x + a * i, y + 1, z + b * i), ENTALHE[k])
        p.por(x + a * i, y + 2, z + b * i, t.escada(("east" if i < 0 else "west") if a else ("south" if i < 0 else "north"))(x, y, z))
    p.por(x, y + 2, z, t.cheio()), porta(p, x, y, z, lado, c.porta)
    p.por(x + d[0], y - 1, z + d[1], "cobblestone")
    if gente is not None:
        capacho(p, x + d[0], y, z + d[1], lado, gente, porta_)


def fresta(p, c, x, y, z, lado, flor=False):
    """A janela pequena da casa de tábua: um vidro só, uma folha de cada lado e, às vezes, um vaso."""
    a, b = ao_longo(lado)
    d = PASSO[lado]
    p.por(x, y, z, E.vidro)
    for i in (-1, 1):
        p.por(x + a * i + d[0], y, z + b * i + d[1], folha(c.folha, lado))
    if flor:
        p.por(x + d[0], y - 1, z + d[1], folha(c.folha, lado, False, "top")).por(x + d[0], y, z + d[1], c.flores[0])


def plantado(p, x, y, z, s=1, cheio=.55):
    """O que nasce em cima do torrão."""
    if p.dentro(x, y, z) and p.ver(x, y, z) is None and str(p.ver(x, y - 1, z)).endswith(("grass_block", "moss_block")) and acaso(x, y, z, s) < cheio:
        p.por(x, y, z, sortear(MATO_DO_TETO, acaso(x, y, z, s + 5)))


def torrao(p, x0, z0, x1, z1, y, k=0, eixo="x", aba=1, s=1, parede=aduela):
    """O telhado de capim em cima das paredes: forro de tábua, a terra com as plantas e, na empena, a tábua pintada. y: o primeiro ar em cima delas.

    Na beira de baixo, uma tora segura a terra. Devolve a altura livre em cima da cumeeira.
    """
    v = p if eixo == "x" else p.em(0, 0, 0, 3, True)                            # espelhado e girado, (a, h, b) vira (b, h, a)
    a0, a1, b0, b1 = (x0, x1, z0, z1) if eixo == "x" else (z0, z1, x0, x1)
    assert (b1 - b0) % 2 == 0, "o vão não tem meio para a cumeeira"
    n, tinta = (b1 - b0) // 2 + 1, Telha(TINTA[k])
    for a in range(a0 - aba, a1 + aba + 1):
        fora = a < a0 or a > a1
        for i in range(n + 1):
            for b, sobe, desce in ((b0 - 1 + i, "south", "north"), (b1 + 1 - i, "north", "south")):
                h = y - 1 + i
                if i == n:
                    v.por(a, h, b, tinta.cheio() if fora else TORRAO).por(a, h - 1, b, tinta.cheio() if fora else PAU + "[axis=x]")
                elif fora:
                    v.por(a, h, b, tinta.escada(sobe))
                    if i:
                        v.por(a, h - 1, b, tinta.escada(desce, "top"))
                elif i == 0:
                    v.por(a, h, b, PAU + "[axis=x]")
                else:
                    v.por(a, h, b, TORRAO)
                    if a in (a0, a1):
                        for hh in range(y, h):
                            v.por(a, hh, b, parede)
                    elif i > 1:
                        v.por(a, h - 1, b, "spruce_stairs[facing=%s,half=top]" % desce)
            if a in (a0, a1) and i == n:
                for hh in range(y, y - 1 + n):
                    v.por(a, hh, b0 - 1 + n, parede)
    topo = y + n
    for a in range(a0, a1 + 1):
        for i in range(1, 2 * n):
            h = y - 1 + min(i, 2 * n - i)
            plantado(v, a, h + 1, b0 - 1 + i, s)
    for a in (a0 - aba, a1 + aba):
        v.por(a, topo, b0 - 1 + n, tinta.laje("bottom"))
    return topo


def tabuado(p, x0, z0, x1, z1, y, k=0, eixo="z", jeito="eE", abas=(1, 1)):
    """O telhado íngreme de tabuinha, com a tábua pintada na empena. y: o primeiro ar em cima das paredes; abas: o quanto passa de cada empena.

    Devolve a altura livre em cima da cumeeira.
    """
    (ax, bx), (az, bz) = (abas, (1, 1)) if eixo == "x" else ((1, 1), abas)
    X0, X1, Z0, Z1 = x0 - ax, x1 + bx, z0 - az, z1 + bz
    n = (Z1 - Z0 if eixo == "x" else X1 - X0) // 2
    perfil = (jeito * 20)[:n]
    t = Telhado(E, TABUINHA, Telha("dark_oak"))
    topo = t.duas_aguas(X0, X1, Z0, Z1, y - 1, perfil, perfil, eixo)
    xs, zs = ((x0, x1), range(z0, z1 + 1)) if eixo == "x" else (range(x0, x1 + 1), (z0, z1))
    t.oitao(p, xs, zs, y - 1, aduela)
    t.por(p, [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if x in (x0, x1) or z in (z0, z1)])
    fora = [(x, z) for x, z in t.c if ((x < x0 or x > x1) if eixo == "x" else (z < z0 or z > z1))]
    t.beirada(p, fora, Telha(TINTA[k]))
    return topo + 1


def ponta(p, x, y, z, lado, k=0):
    """A ponta enrolada na cumeeira, como a proa de um barco pequeno. lado: para onde ela olha."""
    t = Telha(TINTA[k])
    p.por(x, y, z, t.cheio()).por(x, y + 1, z, t.escada(OPOSTO[lado]))
    return y + 2


def fumaca(p, x, y, z):
    """A saída da fumaça na cumeeira: a brasa fica escondida entre quatro tábuas."""
    return chamine(p, E, x, z, y - 1, y - 1, "spruce_planks", "spruce_trapdoor")


def fogo_comprido(p, x, z0, z1, y):
    """O fogo do meio da casa, comprido, com a beira de pedra."""
    for z in range(z0, z1 + 1):
        p.por(x, y - 1, z, "cobblestone").por(x, y, z, "campfire[lit=%s,signal_fire=false,facing=north]" % str(z in (z0, z1) or (z - z0) % 2 == 0).lower())


def rede_no_pau(p, x, y, z, comprido, eixo="x"):
    """A rede de pesca secando esticada entre dois paus."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        if i in (0, comprido - 1):
            p.encher((a, y, b), (a, y + 2, b), "spruce_fence")
        else:
            p.encher((a, y + 1, b), (a, y + 2, b), "jungle_trapdoor[facing=%s,open=true,half=bottom]" % ("north" if dx else "west"))


def seca_peixe(p, x, y, z, comprido, eixo="x"):
    """O varal do bacalhau: uma tora em cima de dois paus e os peixes pendurados nela, secando no vento frio."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        p.por(a, y + 2, b, PAU + "[axis=%s]" % eixo)
        if i in (0, comprido - 1):
            p.encher((a, y, b), (a, y + 1, b), "spruce_fence")
        else:
            p.por(a, y + 1, b, "pale_hanging_moss[tip=true]")


def pedras(p, x, y, z, s=0, r=1):
    """Pedra grande de campo, com musgo do lado da sombra."""
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            if math.hypot(a, b) < r + .4 and p.dentro(x + a, y, z + b):
                p.por(x + a, y, z + b, sortear("stone*3|andesite*2|mossy_cobblestone*2|cobblestone", acaso(x + a, y, z + b, s)))
    p.por(x, y + 1, z, sortear("andesite_slab[type=bottom]|mossy_cobblestone_slab[type=bottom]|stone_slab[type=bottom]", acaso(x, 0, z, s)))


def muro(p, pontos, y=C + 1, alto=1):
    """O muro baixo de pedra solta com torrão em cima."""
    for x, z in pontos:
        p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + alto - 1, z), sortear("mossy_cobblestone*2|cobblestone*3|andesite", acaso(x, 0, z, 8)))
        p.por(x, y + alto, z, "moss_carpet" if acaso(x, 1, z, 8) < .8 else "cobblestone_slab[type=bottom]")


def feno_na_cerca(p, x, y, z, comprido, eixo="x"):
    """O feno pendurado na cerca para secar, que é como se guarda capim onde chove quase todo dia."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        if i % 4 == 0:
            p.encher((a, y, b), (a, y + 2, b), "spruce_fence")
        else:
            p.por(a, y, b, "spruce_fence").por(a, y + 1, b, "hay_block[axis=%s]" % ("z" if dx else "x")).por(a, y + 2, b, "hay_block[axis=%s]" % eixo if i % 4 == 2 else "spruce_fence")


# ------------------------------------------------------------------ barcos
def barco(p, xc, cz, y, comp, meia, fundo=3, sobe=3.4, corte=None, tinta="mangrove"):
    """Um barco de tábua sobreposta, de proa e popa altas. O comprido corre em x, e y é a altura da quilha.

    meia: a meia largura; corte: do meio (0) para a ponta de maior x (1), onde as tábuas acabam e só há costela. Embaixo o casco já levou alcatrão;
    em cima a madeira é nova e a última fiada é pintada. Devolve {x: altura da borda}.
    """
    n, borda = comp // 2, {}
    for i in range(-n, n + 1):
        t = abs(i) / n
        quilha, cima = round(sobe * .75 * t ** 4), round(fundo + sobe * t ** 2.6)
        larg = meia * max(0, 1 - t ** 2.7) ** .7
        borda[xc + i] = y + cima
        feito = 99 if corte is None or i < corte * n else cima - (i - corte * n) * 1.1 - .6
        costela, antes = (i + n) % 2 == 0, -1
        cor = lambda h: tinta if h == cima else "dark_oak" if h - quilha < 2 else "spruce"
        for h in range(quilha, cima + 1):
            r = round(larg * (.36 + .64 * ((h - quilha) / max(1, cima - quilha)) ** .62)) if larg > .5 else 0
            for b in range(0 if h == quilha else min(antes + 1, r), r + 1):
                for m in (-1, 1) if b else (1,):
                    q = (xc + i, y + h, cz + m * b)
                    if h <= feito or h == quilha and not b:
                        p.por(*q, Telha(cor(h)).cheio()(*q))
                    elif b == r and costela:
                        p.por(*q, PAU + "[axis=y]")
                    elif b == r and h == cima:                                  # a ripa que dá a linha da borda
                        p.por(*q, "spruce_slab[type=bottom]")
            if r > antes >= 0 and h <= feito:                                   # a barriga de cada fiada, vista de baixo
                for m in (-1, 1):
                    q = (xc + i, y + h - 1, cz + m * (antes + 1))
                    if p.ver(*q) is None:
                        p.por(*q, "%s_stairs[facing=%s,half=top]" % (cor(h - 1), "north" if m > 0 else "south"))
            antes = max(antes, r)
    return borda


def caracol(p, x, y, z, d, tinta="mangrove"):
    """A roda de proa: sobe da quilha, abre para fora e se enrola num caracol. (x, y) é onde o casco acaba; d: 1 abre para o leste, -1 para o oeste."""
    fora, dentro = ("east", "west") if d > 0 else ("west", "east")
    esc = lambda lado, half="bottom": "dark_oak_stairs[facing=%s,half=%s]" % (lado, half)
    q = lambda a, h, bloco: p.por(x + d * a, y + h, z, bloco)
    q(1, 0, esc(dentro, "top")), q(0, 1, esc(fora)), p.encher((x + d, y + 1, z), (x + d, y + 5, z), "stripped_dark_oak_log[axis=y]")
    q(1, 6, esc(dentro)), q(0, 6, "dark_oak_planks"), q(0, 7, esc(dentro)), q(-1, 7, "dark_oak_planks"), q(-2, 7, "dark_oak_planks"), q(-3, 7, esc(fora))
    q(-3, 6, "dark_oak_planks"), q(-3, 5, "dark_oak_planks"), q(-3, 4, esc(fora, "top")), q(-2, 4, "dark_oak_planks"), q(-1, 4, esc(dentro, "top")), q(-1, 5, Telha(tinta).cheio()(0, 0, 0))


# ------------------------------------------------------------------ as árvores
def _folha(p, x, y, z, folha_):
    if p.dentro(x, y, z) and p.ver(x, y, z) is None and not p.na_roda(x, z):
        p.por(x, y, z, folha_)


def abeto(p, x, y, z, s=0, alto=9):
    """O abeto: um cone de saias, cada uma mais curta que a de baixo."""
    p.encher((x, y, z), (x, y + alto - 2, z), "spruce_log[axis=y]")
    for h in range(2, alto + 1):
        r = (.5, 1, 1, 1.5, 1, 2.1, 1.5, 2.3, 1.5, 2.9, 2.3)[min(alto - h, 10)]
        for a, b in disco(r):
            if math.hypot(a, b) < 1.2 or acaso(x + a, h, z + b, s) > .16:
                _folha(p, x + a, y + h, z + b, "spruce_leaves[persistent=true]")
    _folha(p, x, y + alto + 1, z, "spruce_leaves[persistent=true]")


def betula(p, x, y, z, s=0, alto=6):
    """Duas bétulas que nasceram do mesmo pé, de copa leve."""
    d = PASSO[GIRO[s % 4]]
    p.encher((x, y, z), (x, y + alto - 1, z), "birch_log[axis=y]")
    if p.dentro(x + d[0], y, z + d[1]) and p.ver(x + d[0], y, z + d[1]) is None and not p.na_roda(x + d[0], z + d[1]):
        p.encher((x + d[0], y, z + d[1]), (x + d[0], y + alto - 3, z + d[1]), "birch_log[axis=y]")
    for cx, cy, cz, r in ((x, y + alto, z, 2.1), (x + d[0] * 1.6, y + alto - 2, z + d[1] * 1.6, 1.8), (x - d[1], y + alto + 1.6, z + d[0], 1.3)):
        for a in range(-3, 4):
            for h in range(-2, 3):
                for b in range(-3, 4):
                    q = (round(cx) + a, round(cy) + h, round(cz) + b)
                    if math.dist(q, (cx, cy, cz)) <= r and acaso(*q, s) > .24:
                        _folha(p, *q, "birch_leaves[persistent=true]")


def tilia(p, x, y, z, s=0, alto=4):
    """A árvore velha do largo: copa redonda e larga, que faz sombra para a vila inteira."""
    p.encher((x, y, z), (x, y + alto, z), "oak_wood")
    for i, (dx, dz) in enumerate(PASSO.values()):
        if acaso(x, i, z, s) < .75 and p.dentro(x + dx, y + alto, z + dz) and not p.na_roda(x + dx, z + dz):
            p.por(x + dx, y + alto - i % 2, z + dz, "oak_wood")
    for a in range(-4, 5):
        for b in range(-4, 5):
            for h in range(-1, 4):
                d = (math.hypot(a, b) / 3.7) ** 2 + ((h - .6) / 2.7) ** 2
                if d < 1 and (h >= 0 or math.hypot(a, b) > 1.6) and (d < .6 or acaso(x + a, h, z + b, s) > .28):
                    _folha(p, x + a, y + alto + h, z + b, "oak_leaves[persistent=true]" if acaso(x + a, h, z + b, s + 4) < .82 else "azalea_leaves[persistent=true]")


def sorveira(p, x, y, z, s=0, alto=4):
    """A sorveira: pequena, de galhos abertos, carregada de frutinhas."""
    p.encher((x, y, z), (x, y + alto - 1, z), "spruce_log[axis=y]")
    for a in range(-3, 4):
        for b in range(-3, 4):
            for h in range(-1, 3):
                d = (math.hypot(a, b) / 2.5) ** 2 + ((h - .3) / 2) ** 2
                if d < 1 and acaso(x + a, h, z + b, s) > .22:
                    _folha(p, x + a, y + alto + h, z + b, "flowering_azalea_leaves[persistent=true]" if acaso(x + a, h, z + b, s + 4) < .3 else "azalea_leaves[persistent=true]")


def mata(p, s, cheio=.45, y=C + 1):
    """O capim, a samambaia e a urze onde o lote não pôs nada."""
    larg, _, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            if p.ver(x, y, z) is None and p.ver(x, y - 1, z) is None and acaso(x, y, z, s) < cheio:
                p.por(x, y - 1, z, "coarse_dirt" if acaso(x, 0, z, s) < .1 else "grass_block").por(x, y, z, sortear("short_grass*7|fern*4|allium*2|azure_bluet*2|cornflower", acaso(x, y, z, s + 9)))


def tabua_do_chao(x, y, z):
    """A passarela: tábuas atravessadas, de cinco ou seis passos cada uma, porque aqui o chão vira lama."""
    pedaco = (x + int(acaso(0, 0, z, 4) * 6)) // 6
    return sortear("spruce_planks*6|dark_oak_planks*2|stripped_spruce_log[axis=x]*3", acaso(pedaco, 0, z, 7))


def lama(x, y, z):
    """O chão batido entre as tábuas, com manchas de cascalho onde a água para."""
    if acaso((x + z) // 3, 0, (z - x) // 3, 11) < .27:
        return "gravel" if acaso(x, 0, z, 12) < .85 else "coarse_dirt"
    return sortear("packed_mud*8|coarse_dirt*2|dirt_path", acaso(x, 0, z, 13))


def passarela(p, e, comprido, oeste, leste, semente, calcada):
    """A rua de tábua, uma fileira atravessada depois da outra: de ponta a ponta na cidade, só no meio da lama na vila."""
    for z in range(comprido):
        tabua = sortear("spruce_planks*6|dark_oak_planks*2|stripped_spruce_log[axis=x]*3", acaso(0, 0, z, semente + 7))
        for x in range(2, 7):
            if calcada or 3 <= x <= 5:
                p.por(x, 0, z, tabua)
            elif acaso(x, 0, z, semente) > .25:
                p.por(x, 0, z, lama(x, 0, z))
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        for z in range(max(0, meio - 8), min(comprido, meio + 9)) if tem else range(1, comprido - 1):
            if tem:                                                             # passagem até o lote
                p.por(x, 0, z, tabua_do_chao(z, 0, x // 8)).por(dentro, 0, z, tabua_do_chao(z, 0, x // 8 + 2))
            elif z % 7 != 3 and acaso(x, 1, z, semente + 2) < .5:
                p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
        for z in range(3 + (3 if x else 0), comprido, 9):
            onde = dentro if tem else x
            p.por(onde, 1, z, e.pe).encher((onde, 2, z), (onde, 3, z), e.cerca).por(onde, 4, z, e.luz)


def estrado(p, x0, z0, x1, z1, s=4, cheio=.94):
    """Um pedaço de passarela no quintal, com uma ou outra tábua faltando na beira."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, C, z) is None and p.ver(x, C + 1, z) is None and (x0 < x < x1 and z0 < z < z1 or acaso(x, 0, z, s) < cheio - .2):
                p.por(x, C, z, tabua_do_chao)


# ------------------------------------------------------------------ o largo, a feira e a entrada
PANO = dict(bodega=("white", "blue"), quitutes=("yellow", "red"), racao=("green", "white"), ferraria=("black", "red"), raizes=("lime", "white"), armarinho=("red", "white"), olaria=("orange", "white"),
            barbearia=("light_blue", "white"), cordel=("blue", "yellow"), garimpo=("cyan", "yellow"), botequim=("brown", "yellow"))
MERCADORIAS = dict(
    bodega=dict(t1="=lead,string,lead", t3="", f1=("barrel[facing=north]", "=oak_boat,,bucket"), f2=("spruce_log[axis=x]",), f3=("barrel[facing=up]", "barrel[facing=north]"), l="stripped_spruce_log[axis=y]", r="barrel[facing=up]"),
    quitutes=dict(t1="=cod,galetocraft:arenque_defumado,cod", t3="=bread,bowl,bread", f1=("smoker[facing=north,lit=true]",), f2=("barrel[facing=up]", "potted_allium"), f3=("water_cauldron[level=3]",), l="barrel[facing=up]", r="hay_block[axis=y]"),
    racao=dict(l="composter[level=6]"),
    ferraria=dict(l="cobblestone", r="barrel[facing=up]"),
    raizes=dict(t1="potted_fern", t3="potted_allium", f1=("beehive[facing=north,honey_level=5]", "potted_cornflower"), f3=("barrel[facing=up]", "=honeycomb,,honeycomb"), l="azalea", r="barrel[facing=up]"),
    armarinho=dict(c1="red_wool", c3="white_wool", t1="yellow_carpet", t3="blue_carpet", f1=("blue_wool", "yellow_wool"), f3=("green_wool", "red_wool"), l="white_wool", r="light_gray_wool"),
    barbearia=dict(c1="spruce_slab[type=top]", c3="spruce_slab[type=top]", poste=(), t1="=bone,stick,bone", t3="candle[candles=2,lit=false]", f1=("spruce_planks", "=shears,,shears"), f3=("water_cauldron[level=3]",), l="spruce_stairs[facing=south]", r="spruce_stairs[facing=south]"),
    cordel=dict(c1="note_block", c3="note_block", t1="=bamboo,,bamboo", t3="candle[candles=3,lit=false]", f1=("spruce_planks", "=stick,flint,stick"), f2=("barrel[facing=up]",), f3=("spruce_planks", "=paper,,paper"), l="note_block", pendura=()),
    garimpo=dict(t1="=yellow_dye,light_blue_dye,red_dye", t3="small_amethyst_bud[facing=up]", f1=("blast_furnace[facing=north,lit=true]", "light_blue_stained_glass_pane"), f2=("barrel[facing=up]",), f3=("yellow_stained_glass", "red_stained_glass_pane"), l="sand", r="water_cauldron[level=1]"),
    botequim=dict(t1="=bowl,bowl,bowl", t3="potted_azure_bluet", f1=("barrel[facing=north]", "=bowl,honey_bottle,bowl"), f3=("barrel[facing=north]", "barrel[facing=north]")))


def tenda_de_feira(e, oficio):
    """A tenda de quem chega de barco: o pano listrado esticado e, nas duas empenas, a tábua pintada."""
    p = Peca(5, 5, 4)
    barracas.mercadoria(p, e, oficio)
    a, b = PANO[oficio]
    tinta = Telha(dict(red="mangrove", yellow="bamboo", blue="warped", light_blue="warped", cyan="warped", green="waxed_weathered_cut_copper", lime="waxed_weathered_cut_copper").get(a, "mangrove"))
    for x in (0, 4):
        for z in (0, 3):
            p.encher((x, 0, z), (x, 2, z), e.cerca)
        p.por(x, 3, 0, tinta.escada("south")).por(x, 4, 1, tinta.escada("south")).por(x, 4, 2, tinta.escada("north")).por(x, 3, 3, tinta.escada("north"))
        p.por(x, 3, 1, tinta.escada("north", "top")).por(x, 3, 2, tinta.escada("south", "top"))
    for x in (1, 2, 3):
        cor = (a if x == 2 else b) + "_wool"
        p.por(x, 3, 0, cor).por(x, 4, 1, cor).por(x, 4, 2, cor).por(x, 3, 3, cor)
    p.por(2, 3, 2, e.luz + "[hanging=true]")
    barracas.enfeite(p, e, oficio)
    barracas.balcao(p, oficio)
    return p.fechar()


def _largo(x, z, d):
    """O largo da cidade: tábua e, em volta da roda, duas fitas entalhadas que se trançam."""
    if not 9.8 < d < 15.7:
        return tabua_do_chao(x, 0, z)
    a = math.atan2(z, x) * 8
    um, dois = abs(d - 12.75 - 1.5 * math.sin(a)) < .74, abs(d - 12.75 + 1.5 * math.sin(a)) < .74
    if um and (not dois or math.cos(a) > 0):
        return "mangrove_planks"
    return "bamboo_planks" if dois else "stripped_dark_oak_log[axis=%s]" % ("x" if abs(z) > abs(x) else "z") if d < 10.7 or d > 14.8 else "dark_oak_planks"


def proa(p, x, y, z, d, alto=8, bloco="dark_oak", tora="stripped_dark_oak_log[axis=y]"):
    """Um poste de ponta enrolada, como a roda de proa de um barco: abre para fora e se enrola de volta. d: o lado de fora (1 ou -1) em x."""
    fora, dentro = ("east", "west") if d > 0 else ("west", "east")
    esc = lambda lado, half="bottom": "%s_stairs[facing=%s,half=%s]" % (bloco, lado, half)
    m = alto - 5
    p.encher((x, y, z), (x, y + m - 1, z), tora)
    p.por(x + d, y + m - 1, z, esc(dentro, "top")).encher((x + d, y + m, z), (x + d, y + m + 2, z), tora).por(x, y + m, z, esc(fora))
    p.por(x, y + m + 2, z, esc(fora, "top")).por(x + d, y + m + 3, z, esc(dentro)).por(x, y + m + 3, z, bloco + "_planks")
    p.por(x, y + m + 4, z, bloco + "_slab[type=bottom]").por(x - d, y + m + 3, z, bloco + "_planks").por(x - d, y + m + 4, z, bloco + "_slab[type=bottom]")
    p.por(x - 2 * d, y + m + 3, z, esc(fora)).por(x - 2 * d, y + m + 2, z, bloco + "_slab[type=top]")
    return y + m + 4


def lampiao_de_proa(p, e, x, y, z, eixo="x"):
    """O lampião da praça: um poste, a trave e uma lanterna em cada ponta."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, e.pe).encher((x, y + 1, z), (x, y + 2, z), e.cerca).por(x, y + 3, z, "dark_oak_planks").por(x, y + 4, z, "mangrove_slab[type=bottom]")
    for d in (-1, 1):
        p.por(x + d * dx, y + 3, z + d * dz, "dark_oak_slab[type=top]").por(x + d * dx, y + 2, z + d * dz, e.luz + "[hanging=true]")


def nascente(p, e, x, y, z):
    """A nascente: a água sai do meio das pedras, corre por um tronco escavado e enche o cocho comprido."""
    for a, b in disco(3.4):
        p.por(x + a, y - 1, z + b, sortear("gravel*3|cobblestone*2|mossy_cobblestone|stone", acaso(a, 0, b, 5)))
    pedras(p, x, y, z + 2, 3, 1)
    p.encher((x - 1, y + 1, z + 2), (x + 1, y + 1, z + 2), mistura("stone*2|mossy_cobblestone*2|andesite", 4)).por(x, y + 2, z + 2, "mossy_cobblestone").por(x, y + 2, z + 1, "air")
    p.por(x, y + 1, z + 1, "stripped_oak_log[axis=z]").por(x, y + 2, z + 2, "moss_block").por(x + 1, y + 2, z + 2, "fern"), p.por(x + 1, y + 1, z + 2, "moss_block")
    p.por(x, y, z + 1, "light_blue_stained_glass_pane")
    for a in range(-2, 3):                                                      # o cocho
        p.por(x + a, y, z - 1, "stripped_oak_log[axis=x]").por(x + a, y, z + 1, "stripped_oak_log[axis=x]") if a else None
        p.por(x + a, y, z, "water" if abs(a) < 2 else "stripped_oak_log[axis=z]")
    p.por(x, y, z - 1, "stripped_oak_log[axis=x]").por(x, y, z + 1, "water").por(x, y + 1, z + 1, "light_blue_stained_glass_pane").por(x, y + 2, z + 1, "stripped_oak_log[axis=z]")
    for a, b in ((-3, 1), (3, 1), (-2, -2), (3, -1)):
        p.por(x + a, y, z + b, sortear("potted_allium|potted_cornflower|potted_oxeye_daisy", acaso(a, 0, b, 2)) if a > 0 else "barrel[facing=up]" if b > 0 else "potted_fern")


def barquinho(p, x, y, z, casco_="spruce", borda="dark_oak"):
    """Um barco de dois remos, de sete passos, em cima de dois cavaletes. (x, z) é o meio."""
    for a in (-1, 1):
        for b in (-1, 0, 1):
            p.por(x + a, y, z + b, PAU + "[axis=z]" if not b else "spruce_fence")
    y += 1
    for a in range(-2, 3):
        p.por(x + a, y, z, casco_ + "_planks")
        for b, lado in ((-1, "south"), (1, "north")):
            p.por(x + a, y, z + b, "%s_stairs[facing=%s,half=top]" % (casco_, lado)).por(x + a, y + 1, z + b, borda + "_slab[type=bottom]")
    for a in (-1, 1):                                                           # os bancos de quem rema
        p.por(x + a, y + 1, z, casco_ + "_slab[type=bottom]")
    for d, dentro in ((-1, "east"), (1, "west")):
        p.por(x + 3 * d, y, z, "%s_stairs[facing=%s,half=top]" % (borda, dentro)).por(x + 3 * d, y + 1, z, borda + "_planks").por(x + 3 * d, y + 2, z, "%s_stairs[facing=%s]" % (borda, OPOSTO[dentro]))
    return p


def barco_no_cavalete(p, e, x, y, z):
    """No largo do sítio, o barco de pesca da família, no seco, esperando a mão de alcatrão."""
    barquinho(p, x - 1, y, z)
    p.por(x + 3, y, z + 1, "barrel[facing=up]").por(x + 3, y, z - 1, "spruce_log[axis=y]")
    servico(p, "obra", x - 1, y + 1, z - 1), servico(p, "obra", x - 2, y + 1, z - 1)


def porteira(e, calcada=False):
    """A entrada: duas proas de ponta enrolada, a trave entalhada com o nome, o galo de vento e o muro baixo de torrão."""
    T = 7
    p = chao_da_entrada(e, calcada)
    for d, x in ((-1, 4), (1, 12)):
        for z in (T, T + 1):
            p.encher((x, 0, z), (x, C, z), E.base).encher((x + d, 0, z), (x + d, C, z), E.base)
        p.encher((x + d, C + 1, T + 1), (x + d, C + 2, T + 1), "mossy_cobblestone")
        proa(p, x, C + 1, T, d, 10)
        p.por(x, C + 1, T - 1, "cobblestone_stairs[facing=south]").por(x, C + 1, T + 1, "cobblestone_stairs[facing=north]").por(x + d, C + 1, T, "cobblestone")
        muro(p, [(8 + d * i, T) for i in (6, 7, 8)], alto=1)
        p.por(x - d, C + 5, T, e.luz + "[hanging=true]")
    p.encher((5, C + 6, T), (11, C + 6, T), PAU + "[axis=x]").por(4, C + 6, T, PAU + "[axis=x]").por(12, C + 6, T, PAU + "[axis=x]")
    for x in range(5, 12):
        p.por(x, C + 7, T, "mangrove_slab[type=bottom]" if x % 2 else "bamboo_slab[type=bottom]")
    placa(p, 8, C + 5, T, "north")
    p.por(8, C + 7, T, "mangrove_planks"), galo(p, 8, C + 8, T)
    abeto(p, 2, C + 1, 11, 1, 9), abeto(p, 14, C + 1, 11, 2, 10), betula(p, 14, C + 1, 3, 3, 6), sorveira(p, 2, C + 1, 3, 2)
    lampiao(p, e, 5, C + 1, 2), lampiao(p, e, 11, C + 1, 12)
    pedras(p, 4, C + 1, 12, 2, 1)
    mata(p, 16)
    return saida_da_entrada(p, e)


def galo(p, x, y, z):
    """O galo do telhado, em cima de um bloco inteiro."""
    p.por(x, y, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado")).por(x, y + 1, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


E = Estilo(
    id="fiorde",
    cores=[Cor("red_terracotta", "dark_oak_door", "mangrove_trapdoor", ("potted_allium", "potted_oxeye_daisy", "potted_fern"), "red"),
           Cor("yellow_terracotta", "spruce_door", "bamboo_trapdoor", ("potted_cornflower", "potted_allium", "potted_azure_bluet"), "yellow"),
           Cor("light_blue_terracotta", "dark_oak_door", "warped_trapdoor", ("potted_oxeye_daisy", "potted_fern", "potted_dandelion"), "blue"),
           Cor("green_terracotta", "spruce_door", "spruce_trapdoor", ("potted_dandelion", "potted_azure_bluet", "potted_allium"), "green")],
    parede=aduela,
    telha=TABUINHA, cumeeira=Telha("dark_oak"),
    madeira="spruce", esteio=PAU,
    base=mistura("cobblestone*3|mossy_cobblestone*2|stone"),
    piso=mistura("packed_mud*4|spruce_planks"),
    ladrilho=tabua_do_chao,
    muro="mossy_cobblestone", capa="dark_oak", vidro="glass_pane", movel="spruce",
    rua=lama, leito=passarela,
    pedra=tabua_do_chao,
    roda=mistura("packed_mud*5|coarse_dirt"), risco="stripped_dark_oak_log[axis=y]", aro=mistura("cobblestone*3|mossy_cobblestone|stone"),
    praca=_largo,
    jardim="azure_bluet*3|cornflower*2|allium*3|lily_of_the_valley|fern*3|short_grass*4",
    arbusto="azalea*2|flowering_azalea",
    moita="flowering_azalea|azalea",
    mato="short_grass*6|fern*4|allium*2|azure_bluet",
    beira="fern*5|short_grass*6|allium*3|azure_bluet*2|cornflower|azalea",
    mureta="cobblestone*3|mossy_cobblestone*2|stone",
    sebe="spruce_leaves[persistent=true]*3|azalea_leaves[persistent=true]*2",
    pe="mossy_cobblestone_wall", guia="mossy_cobblestone*2|cobblestone*3",
    degrau="cobblestone_stairs", degrau_da_cidade="spruce_stairs", arrimo="mossy_cobblestone", ponte="spruce_planks", estaca=PAU,
    tambem_rua=("minecraft:dark_oak_planks", "minecraft:stripped_spruce_log", "minecraft:stripped_dark_oak_log", "minecraft:mangrove_planks", "minecraft:bamboo_planks"),
    arvore=lambda p, x, y, z, s: betula(p, x, y, z, s),
    sombra=lambda p, x, y, z, s: tilia(p, x, y, z, s),
    alta=lambda p, x, y, z, s: abeto(p, x, y, z, s),
    parado=barco_no_cavalete, porteira=porteira, fonte=nascente, poste=lampiao_de_proa, barraca=tenda_de_feira, mercadorias=MERCADORIAS,
)


# ------------------------------------------------------------------ casas (11 a 15 de frente, até 21 de fundo)
def barco_virado(p, cx, z0, largs, y, k, frente=True, aba=1):
    """O telhado da casa comprida: tem o feitio de um barco de cabeça para baixo, mais largo e mais alto no meio.

    largs: a meia largura de cada passo, a partir de z0; y: a altura da beira, que quase toca o chão. As paredes vão por baixo dele, de y - 1 até a
    telha; na frente e no fundo a empena é de tábua em pé. Devolve {z: altura livre em cima da cumeeira}.
    """
    n, tinta, topo = len(largs), Telha(TINTA[k]), {}
    for z in range(z0 - aba, z0 + n + aba):
        i = min(max(z - z0, 0), n - 1)
        w, fora, empena = largs[i], not 0 <= z - z0 < n, z - z0 in (0, n - 1)
        t = tinta if fora else TABUINHA
        for d in range(1, w + 2):
            h = y + w + 1 - d
            for m, sobe, desce in ((-1, "east", "west"), (1, "west", "east")):
                x = cx + m * d
                p.por(x, h, z, t.escada(sobe))
                if d <= w - (not fora):
                    p.por(x, h - 1, z, (tinta if fora else Telha("spruce")).escada(desce, "top"))
                if fora:
                    continue
                if d == w or empena and d < w:
                    p.encher((x, y - 1, z), (x, h - 1, z), aduela)
                elif d < w:
                    p.encher((x, y - 1, z), (x, h - 2, z), "air")
        p.por(cx, y + w, z, t.cheio()).por(cx, y + w + 1, z, (tinta if fora else Telha("dark_oak")).laje("bottom"))
        if fora:
            p.por(cx, y + w - 1, z, tinta.cheio())
        elif empena:
            p.encher((cx, y - 1, z), (cx, y + w - 1, z), aduela)
        else:
            p.encher((cx, y - 1, z), (cx, y + w - 2, z), "air").por(cx, y + w - 1, z, PAU + "[axis=z]")
        topo[z] = y + w + 2
    return topo


def casa_comprida(c):
    """A casa comprida: um barco de cabeça para baixo, com o fogo de ponta a ponta no meio, banco e cama dos dois lados. Cabe a família, a visita e o inverno."""
    p, y, k = Peca(13, 16, 21), C + 1, E.cores.index(c)
    largs = (3, 3, 4, 4, 4, 5, 5, 5, 5, 5, 5, 5, 4, 4, 4, 3, 3)
    z0, z1 = 3, 19
    for i, w in enumerate(largs):
        p.encher((6 - w, 0, z0 + i), (6 + w, C, z0 + i), E.base).encher((7 - w, C, z0 + i), (5 + w, C, z0 + i), E.piso)
    topo = barco_virado(p, 6, z0, largs, y + 1, k)
    portal(p, c, 6, z0, gente=3)
    ponta(p, 6, topo[2] - 1, 2, "north", k), ponta(p, 6, topo[20] - 1, 20, "south", k)
    # os esteios de dentro, as travessas e a luz
    for z in (6, 10, 14):
        w = largs[z - z0]
        viga(p, E, 6 - w + 3, 6 + w - 3, y + 3, z, 6)
        for x in (6 - w + 2, 6 + w - 2):
            p.encher((x, y, z), (x, y + 2, z), PAU + "[axis=y]")
    fogo_comprido(p, 6, 8, 12, y)
    for z in (8, 9, 11, 12):                                                    # os bancos dos dois lados do fogo
        assento(p, 4, y, z, "east", "spruce"), assento(p, 8, y, z, "west", "spruce")
    dentro = {(x, z) for i, w in enumerate(largs) for z in (z0 + i,) for x in range(7 - w, 6 + w) if z0 < z < z1}
    mobiliar(p, E, c, dentro, y, [(6, 4), (6, 18)], 4, "costura", None, prateleiras=2)
    porta(p, 6, y, z1, "south", c.porta), p.por(6, y - 1, 20, "cobblestone").marcar("porta", 6, y, 20, "south")
    fumaca(p, 6, topo[10], 10)
    for x in (4, 8):                                                            # a claraboia da empena
        p.por(x, y + 1, z0, E.vidro), p.por(x, y + 1, z1, E.vidro)
    # por fora
    lenha(p, 0, 9, 0, 13, y, 1, "spruce_log", "z"), lenha(p, 12, 9, 12, 12, y, 1, "birch_log", "z")
    estrado(p, 3, 0, 9, 2)
    banco(p, 3, y, 1, "north", "spruce"), banco(p, 9, y, 1, "north", "spruce")
    p.por(1, y, 3, "barrel[facing=up]").por(11, y, 3, "barrel[facing=up]").por(1, y + 1, 3, c.flores[0])
    pedras(p, 1, y, 19, 4, 1), pedras(p, 11, y, 18, 6, 0)
    lampiao(p, E, 2, y, 0), lampiao(p, E, 10, y, 0)
    mata(p, 3)
    p.marcar("ponto", 6, y, 0).marcar("quintal", 8, y, 20)
    return p.fechar()


def oficina(p, c, x0, z0, quem, meia=4, y=C + 1, fundo=8, gente=2, porta_=0, vaos=("west", "east")):
    """A casa de cidade: alta, estreita, de empena para a rua, com o balcão na janela e o quarto atrás. meia: a meia largura; vaos: os lados com janela."""
    k, x1, z1, cx = E.cores.index(c), x0 + 2 * meia, z0 + fundo, x0 + meia
    v0, v1 = x1 - meia + 1, x1 - 1                                              # a janela do balcão
    caixa(p, x0, z0, x1, z1, y, 4)
    topo = tabuado(p, x0, z0, x1, z1, y + 4, k, "z", "eeE")
    ponta(p, cx, topo - 1, z0 - 1, "north", k)
    portal(p, c, x0 + 2, z0, gente=gente, porta_=porta_)
    # a janela que vira balcão: a folha de baixo desce, a de cima sobe
    p.encher((v0, y + 1, z0), (v1, y + 1, z0), "air").encher((v0, y + 2, z0), (v1, y + 2, z0), PAU + "[axis=x]")
    for x in range(v0, v1 + 1):
        p.por(x, y, z0 - 1, folha(c.folha, "north", False, "top")).por(x, y + 2, z0 - 1, folha(c.folha, "north", False, "top"))
    p.por(v0, y + 1, z0 - 1, c.flores[0]).por(v1, y + 1, z0 - 1, "candle[candles=3,lit=false]") if meia > 3 else None
    prateleira(p, E, v1 - (meia > 3), y + 1, z0, "north", *dict(costura=("white_wool", "string", "red_wool"), ferro=("shears", "iron_nugget", "shears"), madeira=("bowl", "stick", "bowl"), barro=("flower_pot", "bowl", "flower_pot"))[quem])
    if meia < 4:
        prateleira(p, E, v0, y + 1, z0, "north", *dict(costura=("yellow_wool", "string", "blue_wool"), ferro=("bucket", "iron_nugget", "lantern"), madeira=("oak_boat", "stick", "bowl"), barro=("bowl", "flower_pot", "bowl"))[quem])
    # a janela da empena e a faixa pintada debaixo dela
    p.encher((x0 + 1, y + 4, z0), (x1 - 1, y + 4, z0), Telha(TINTA[k]).cheio())
    fresta(p, c, cx, y + 6, z0, "north", True)
    for z in (z0 + 3, z1 - 2):
        for x, lado in ((x0, "west"), (x1, "east")):
            if lado in vaos:
                fresta(p, c, x, y + 1, z, lado)
    porta(p, cx, y, z1, "south", c.porta), p.por(cx, y - 1, z1 + 1, "cobblestone").marcar("porta", cx, y, z1 + 1, "south")
    mobiliar(p, E, c, (x0 + 1, z0 + 1, x1 - 1, z1 - 1), y, [(x0 + 2, z0 + 1), (cx, z1 - 1)], 2, quem, comer if meia > 3 else None, prateleiras=1)
    viga(p, E, x0 + 1, x1 - 1, y + 4, z0 + 3, cx), viga(p, E, x0 + 1, x1 - 1, y + 4, z1 - 2, cx - 1, cx + 1)
    return topo


def horta(p, x0, z0, x1, z1, plantas=("beetroots[age=3]", "carrots[age=7]", "beetroots[age=2]", "potatoes[age=6]")):
    """A hortinha do fundo do lote, com a cerca de vara."""
    roca(p, x0, z0, x1, z1, C, plantas)


def casa_oficina(c):
    """A casa de quem faz e vende: a janela vira balcão de frente para a passarela, e atrás ficam o quarto e a horta."""
    p, y, k = Peca(13, 19, 17), C + 1, E.cores.index(c)
    oficina(p, c, 2, 3, ("costura", "ferro", "madeira", "barro")[k])
    estrado(p, 0, 0, 12, 2, cheio=1.3)
    # o quintal: horta, água da chuva e o pano no varal
    estrado(p, 5, 12, 7, 16, cheio=1.2)
    horta(p, 1, 13, 4, 16), varal(p, E, 8, y, 15, 4, ("white", c.pano), "x")
    p.por(10, y, 12, "water_cauldron[level=3]").por(9, y, 12, "barrel[facing=up]").por(2, y, 12, "composter[level=6]")
    lenha(p, 0, 6, 0, 9, y, 2, "birch_log" if k % 2 else "spruce_log", "z"), p.por(12, y, 5, "barrel[facing=up]").por(12, y, 6, "barrel[facing=up]").por(12, y + 1, 5, c.flores[1]), pedras(p, 12, y, 9, k, 0)
    banco(p, 1, y, 2, "north", "spruce"), lampiao(p, E, 12, y, 1)
    mata(p, 4)
    p.marcar("ponto", 7, y, 1).marcar("quintal", 6, y, 14)
    return p.fechar()


def morro(x, z, cx, cz, rx, rz, alto, dentro=(), minimo=0, s=6):
    """A altura do morrinho de torrão em (x, z): redondo, de lado quase em pé, com um caroço aqui e ali."""
    d = (abs((x - cx) / rx) ** 2.7 + abs((z - cz) / rz) ** 2.7) ** (1 / 2.7)
    h = alto * max(0, 1 - d ** 2.3) ** .62 + (acaso(x // 2, 0, z // 2, s) - .5) * .8 if d < 1 else 0
    return max(round(h), minimo if (x, z) in dentro else 0)


def torrao_em_volta(p, alto, dentro, y, chao=True):
    """A casa enterrada: por fora pedra embaixo e torrão em cima, por dentro o forro de tábua. alto: {(x, z): altura}; dentro: o cômodo."""
    for (x, z), h in alto.items():
        if (x, z) in dentro:
            p.por(x, C, z, E.piso)
            p.encher((x, y, z), (x, y + h - 3, z), "air").por(x, y + h - 2, z, "spruce_planks").por(x, y + h - 1, z, TORRAO)
        elif h:
            fora = any(alto.get((x + a, z + b), 0) == 0 for a, b in PASSO.values())
            p.por(x, C, z, E.base if fora else "dirt")
            for i in range(h):
                p.por(x, y + i, z, TORRAO if i == h - 1 else E.base if i == 0 or fora and i < 2 else "rooted_dirt" if i % 2 else "packed_mud")
    for x, z in {(x + a, z + b) for x, z in dentro for a, b in PASSO.values()} - set(dentro):
        p.encher((x, y, z), (x, y + min(3, alto.get((x, z), 0) - 1) - 1, z), aduela)


def casa_de_turfa(c):
    """A casa de turfa: de longe é um morrinho com porta. A parede é de torrão, da grossura de um braço esticado, e o capim do teto encosta no chão."""
    p, y, k = Peca(13, 15, 16), C + 1, E.cores.index(c)
    dentro = {(x, z) for x in range(3, 10) for z in range(5, 12)}
    alto = {(x, z): morro(x, z, 6, 8.6, 6.9, 7, 7.4, dentro, 5) for x in range(13) for z in range(4, 16)}
    alto = {q: h for q, h in alto.items() if h}
    torrao_em_volta(p, alto, dentro, y)
    # a frente de madeira
    p.encher((2, C, 4), (10, C, 4), E.base).encher((2, y, 4), (10, y + 2, 4), aduela).encher((1, y + 3, 3), (11, y + 3, 3), PAU + "[axis=x]").encher((2, y + 3, 4), (10, y + 3, 4), TORRAO)
    for x in (2, 10):
        p.encher((x, y, 4), (x, y + 2, 4), ESCURO + "[axis=y]")
    portal(p, c, 6, 4, gente=2)
    # o alpendre da porta
    for x in (4, 8):
        p.encher((x, y, 2), (x, y + 2, 2), ENTALHE[k])
    p.encher((4, y + 3, 2), (8, y + 3, 2), PAU + "[axis=x]")
    t = Telhado(E, Telha(TINTA[k]), Telha(TINTA[k]))
    t.duas_aguas(3, 9, 1, 1, y + 3, "eee", "eee", "z"), t.por(p)
    t = Telhado(E, TABUINHA, Telha("dark_oak"))
    t.duas_aguas(3, 9, 2, 4, y + 3, "eee", "eee", "z"), t.oitao(p, range(4, 9), (2,), y + 4, aduela), t.por(p)
    p.por(6, y + 4, 2, E.vidro), ponta(p, 6, y + 6, 1, "north", k), p.por(6, y + 2, 2, E.luz + "[hanging=true]")
    fresta(p, c, 3, y + 1, 4, "north"), fresta(p, c, 9, y + 1, 4, "north")
    mobiliar(p, E, c, dentro, y, [(6, 5)], 2, ("costura", "madeira", "leitura", "musica")[k], comer)
    viga(p, E, 3, 9, y + 3, 7, 4, 8), luz(p, 6, y + 3, 10)
    fumaca(p, 6, y + alto[6, 8], 8)
    for (x, z), h in alto.items():
        plantado(p, x, y + h, z, 5, .6)
    # por fora
    estrado(p, 4, 0, 8, 3, cheio=1.1)
    banco(p, 2, y, 3, "north", "spruce"), banco(p, 10, y, 3, "north", "spruce")
    p.por(1, y, 3, "barrel[facing=up]").por(11, y, 3, "water_cauldron[level=3]"), pedras(p, 0, y, 3, 2, 0), lenha(p, 0, 2, 1, 2, y, 1, "birch_log", "x")
    lampiao(p, E, 2, y, 0), feno_na_cerca(p, 9, y, 1, 4)
    mata(p, 5)
    p.marcar("ponto", 6, y, 0).marcar("ponto", 3, y, 1)
    return p.fechar()


def despensa(p, c, cx, cz, y=C + 1, solta=False):
    """A despensa em cima de quatro pedras, para rato não subir: o andar de cima é mais largo que o de baixo, e o degrau fica solto da porta. Devolve a altura livre."""
    k = E.cores.index(c)
    for a in (-2, 2):
        for b in (-2, 2):
            p.encher((cx + a, 0, cz + b), (cx + a, C, cz + b), E.base).por(cx + a, y, cz + b, "cobblestone_wall").por(cx + a, y + 1, cz + b, ESCURO + "[axis=y]")
    p.encher((cx - 2, y + 1, cz - 2), (cx + 2, y + 1, cz + 2), PAU + "[axis=x]")
    caixa(p, cx - 2, cz - 2, cx + 2, cz + 2, y + 2, 2, False)
    p.por(cx - 1, y + 2, cz + 1, "barrel[facing=up]").por(cx + 1, y + 2, cz + 1, "hay_block[axis=y]").por(cx - 1, y + 2, cz, "barrel[facing=east]").por(cx + 1, y + 2, cz, "composter[level=8]")
    portao = Telha(TINTA[k])
    porta(p, cx, y + 2, cz - 2, "north", c.porta)
    for i in (-1, 1):
        p.encher((cx + i, y + 2, cz - 2), (cx + i, y + 3, cz - 2), ENTALHE[k])
    p.encher((cx - 1, y, cz - 3), (cx + 1, y, cz - 3), "spruce_slab[type=top]").encher((cx - 1, y, cz - 4), (cx + 1, y, cz - 4), "spruce_stairs[facing=south]")
    # o andar de cima
    p.encher((cx - 3, y + 4, cz - 3), (cx + 3, y + 4, cz + 3), "spruce_planks")
    for x in range(cx - 3, cx + 4):
        for z in (cz - 3, cz + 3):
            p.por(x, y + 4, z, PAU + "[axis=x]")
    for z in range(cz - 2, cz + 3):
        for x in (cx - 3, cx + 3):
            p.por(x, y + 4, z, PAU + "[axis=z]")
    caixa(p, cx - 3, cz - 3, cx + 3, cz + 3, y + 5, 2, False)
    p.encher((cx - 2, y + 5, cz + 2), (cx + 2, y + 5, cz + 2), "hay_block[axis=x]")
    p.por(cx, y + 5, cz - 3, portao.cheio()).por(cx, y + 6, cz - 3, folha(c.folha, "north", False, "top"))
    p.por(cx - 1, y + 6, cz - 3, ENTALHE[k]).por(cx + 1, y + 6, cz - 3, ENTALHE[k]).por(cx - 3, y + 6, cz, E.vidro).por(cx + 3, y + 6, cz, E.vidro)
    luz(p, cx, y + 4, cz) if not solta else p.por(cx, y + 3, cz, E.luz + "[hanging=true]")
    return torrao(p, cx - 3, cz - 3, cx + 3, cz + 3, y + 7, k, "z", s=9)


def casa_da_despensa(c):
    """A casinha de teto de capim e, atrás dela, a despensa em cima das pedras, mais alta que a casa: ali se guarda a farinha, o peixe seco e o enxoval."""
    p, y, k = Peca(15, 18, 19), C + 1, E.cores.index(c)
    caixa(p, 1, 3, 11, 9)
    topo = torrao(p, 1, 3, 11, 9, y + 3, k, "x", s=3)
    portal(p, c, 4, 3, gente=2)
    fresta(p, c, 8, y + 1, 3, "north", True), fresta(p, c, 1, y + 1, 6, "west"), fresta(p, c, 11, y + 1, 6, "east")
    porta(p, 6, y, 9, "south", c.porta), p.por(6, y - 1, 10, "cobblestone").marcar("porta", 6, y, 10, "south")
    mobiliar(p, E, c, (2, 4, 10, 8), y, [(4, 4), (6, 8)], 2, ("leitura", "costura", "barro", "madeira")[k], comer)
    viga(p, E, 2, 10, y + 3, 6, 4, 8)
    fumaca(p, 9, topo, 6)
    despensa(p, E.cores[(k + 1) % 4], 10, 14)
    # o quintal
    estrado(p, 5, 10, 8, 12), estrado(p, 1, 0, 11, 2, cheio=1.1)
    seca_peixe(p, 1, y, 13, 5), feno_na_cerca(p, 1, y, 17, 5)
    p.por(1, y, 10, "water_cauldron[level=3]").por(2, y, 10, "barrel[facing=up]"), lenha(p, 0, 5, 0, 8, y, 2, "spruce_log", "z")
    banco(p, 6, y, 2, "north", "spruce"), banco(p, 7, y, 2, "north", "spruce"), lampiao(p, E, 10, y, 1)
    betula(p, 13, y, 3, k, 6), pedras(p, 13, y, 7, 3, 1)
    mata(p, 6)
    p.marcar("ponto", 7, y, 0).marcar("quintal", 6, y, 12).marcar("quintal", 7, y, 15)
    return p.fechar()


# ------------------------------------------------------------------ só na cidade
def armazem_do_porto(c):
    """O galpão do barco: a proa espia pela empena aberta. Em volta, o que o mar traz e o que ele leva: rede, barril, fardo de lã e bacalhau no varal."""
    p, y, k = Peca(17, 20, 18), C + 1, E.cores.index(c)
    z0, n = 4, 13
    for z in range(z0, z0 + n):
        p.encher((2, 0, z), (14, C, z), E.base).encher((3, C, z), (13, C, z), tabua_do_chao)
    topo = barco_virado(p, 8, z0, (6,) * n, y + 2, k)
    p.encher((3, y, z0 + 1), (13, y, z0 + n - 2), "air")
    for x in (2, 14):                                                           # a parede baixa, de pedra solta
        p.encher((x, y, z0), (x, y + 1, z0 + n - 1), E.base)
    # a boca, em arco, e os esteios entalhados
    p.encher((4, y, z0), (12, y + 3, z0), "air").encher((5, y + 4, z0), (11, y + 4, z0), "air").encher((6, y + 5, z0), (10, y + 5, z0), "air")
    for x, lado in ((4, "west"), (12, "east")):
        p.encher((x, y, z0), (x, y + 3, z0), ENTALHE[k]).por(x + (1 if x < 8 else -1), y + 4, z0, Telha(TINTA[k]).escada(lado, "top")(x, y, z0))
    p.por(6, y + 5, z0, Telha(TINTA[k]).escada("west", "top")(0, 0, 0)).por(10, y + 5, z0, Telha(TINTA[k]).escada("east", "top")(0, 0, 0))
    ponta(p, 8, topo[z0 - 1] - 1, z0 - 1, "north", k)
    p.por(8, y + 5, z0, E.luz + "[hanging=true]")
    for z in (8, 13):
        viga(p, E, 4, 12, y + 4, z, 6, 10)
    # o barco, em cima das toras
    for z in (6, 9, 12):
        p.encher((6, y, z), (10, y, z), "spruce_log[axis=x]")
    barco(p.em(8, y + 1, 10, 1), 0, 0, 0, 11, 2, fundo=2, sobe=2, tinta=TINTA[k])
    # a carga: o que chegou de um lado, o que vai do outro
    for x, z, h, bloco in ((4, 6, 2, "white_wool"), (4, 7, 1, "light_gray_wool"), (4, 9, 1, "white_wool"), (4, 10, 2, "brown_wool"), (4, 11, 1, "white_wool"), (12, 6, 1, "barrel[facing=up]"), (12, 7, 2, "barrel[facing=west]"),
                           (12, 9, 2, "barrel[facing=up]"), (12, 10, 1, "barrel[facing=west]"), (12, 12, 1, "hay_block[axis=z]")):
        p.encher((x, y, z), (x, y + h - 1, z), bloco)
    # por fora, a rede e o varal do peixe
    rede_no_pau(p, 0, y, 5, 6, "z"), seca_peixe(p, 16, y, 5, 7, "z")
    servico(p, "pesca", 0, y + 1, 7), servico(p, "pesca", 0, y + 1, 8)
    estrado(p, 1, 0, 15, 3, cheio=1.2)
    p.por(2, y, 2, "barrel[facing=up]").por(1, y, 2, "barrel[facing=up]").por(1, y + 1, 2, "barrel[facing=north]").por(14, y, 2, "white_wool").por(15, y, 2, "light_gray_wool").por(15, y + 1, 2, "white_wool")
    banco(p, 4, y, 2, "north", "spruce"), banco(p, 12, y, 2, "north", "spruce"), lampiao(p, E, 0, y, 1), lampiao(p, E, 16, y, 1)
    ladrilho(p, 8, C, 2, 2)
    mata(p, 7)
    p.marcar("ponto", 8, y, 1).marcar("ponto", 6, y, 2).marcar("ponto", 10, y, 2)
    return p.fechar()


def casas_de_ripa(c):
    """Duas casas de cidade, parede com parede, cada uma de uma cor. No fundo, uma horta só para as duas."""
    p, y, k = Peca(19, 18, 17), C + 1, E.cores.index(c)
    outra = E.cores[(k + 2) % 4]
    oficina(p, c, 1, 3, "madeira", 3, gente=2, vaos=("west",)), oficina(p, outra, 11, 2, "costura", 3, gente=2, porta_=1, vaos=("east",))
    p.encher((9, C, 1), (9, C, 12), tabua_do_chao)
    estrado(p, 0, 0, 18, 2, cheio=1.3)
    # o fundo
    estrado(p, 3, 12, 15, 12, cheio=1.3), estrado(p, 9, 13, 9, 16, cheio=1.3)
    horta(p, 2, 14, 7, 15), horta(p, 11, 14, 13, 15, ("wheat[age=7]", "wheat[age=6]"))
    p.por(1, y, 13, "composter[level=5]").por(17, y, 12, "water_cauldron[level=3]").por(16, y, 13, "barrel[facing=up]")
    varal(p, E, 14, y, 15, 4, (c.pano, outra.pano), "x")
    banco(p, 0, y, 2, "north", "spruce"), lampiao(p, E, 9, y, 4)
    mata(p, 8)
    p.marcar("ponto", 6, y, 1).marcar("ponto", 15, y, 0).marcar("quintal", 9, y, 13).marcar("quintal", 5, y, 12)
    return p.fechar()


# ------------------------------------------------------------------ o marco: o barco em obra
def barco_em_obra(c):
    """O barco de carga na carreira: de um lado já é barco, do outro ainda é costela. Levantaram a vela só para ver se ficou boa.

    Cabem nele seis ou oito pessoas, sal, lã, trigo e galinha. É barco de quem vende: quem rema não leva escudo.
    """
    p, y, k = Peca(21, 29, 19), C + 1, E.cores.index(c)
    cz, xc, xm = 10, 10, 10
    # a beira d'água, atrás
    agua = {(x, z) for x in range(1, 20) for z in range(14, 18) if (x - 18) ** 2 / 40 + (z - 18.6) ** 2 / 14 < 1}
    for x in range(21):
        for z in range(19):
            if math.hypot((x - 10) / 10.8, (z - 9) / 9.8) < 1 and (x, z) not in agua:
                p.por(x, C, z, sortear("gravel*3|coarse_dirt*2|spruce_planks*2|packed_mud*2", acaso(x // 2, 0, z, 3)))
    canal(p, agua, C, "gravel")
    # a carreira de toras e o casco
    for x in (2, 5, 8, 11, 14, 17):
        p.encher((x, y, cz - 3), (x, y, cz + 3), "spruce_log[axis=z]")
    borda = barco(p, xc, cz, y + 1, 19, 3, fundo=4, sobe=4, corte=.2, tinta=TINTA[k])
    for d in (-1, 1):
        caracol(p, xc + 9 * d, borda[xc + 9 * d], cz, d, TINTA[k])
    for x in (4, 7, 10, 13):                                                    # as escoras
        for m in (-1, 1):
            p.encher((x, y, cz + 4 * m), (x, y + 2, cz + 4 * m), "spruce_fence")
    # o convés da parte pronta
    for x in range(3, 12):
        for z in range(cz - 2, cz + 3):
            if p.ver(x, y + 3, z) is None and p.ver(x, y + 3, z - 1) is not None or abs(z - cz) < 2 and p.ver(x, y + 3, z) is None:
                p.por(x, y + 3, z, "spruce_slab[type=top]")
    # o mastro, a verga e a vela
    alto = C + 23
    p.encher((xm, y + 2, cz), (xm, alto, cz), PAU + "[axis=y]")
    galo(p, xm, alto + 1, cz)
    p.encher((xm - 6, C + 21, cz - 1), (xm + 6, C + 21, cz - 1), "stripped_dark_oak_log[axis=x]")
    barriga = lambda d, v: round((2.1 * math.sin(math.pi * min(1, max(0, v) * 1.04)) ** .75) * (1 - (d / 6.4) ** 2) ** .5)
    for x in range(xm - 5, xm + 6):
        d = abs(x - xm)
        pano = "white_wool" if d in (1, 4) else c.pano + "_wool"
        for h in range(C + 10, C + 21):
            v = (C + 21 - h) / 11
            fora, antes = barriga(d, v), barriga(d, v - 1 / 11)
            p.por(x, h, cz - 1 - fora, pano)
            for i in range(min(fora, antes) + 1, max(fora, antes)):             # sem buraco onde o pano corre depressa
                p.por(x, h, cz - 1 - i, pano)
    # o andaime e o guindaste, do lado da costela
    for x in (15, 16, 17):
        p.encher((x, y, cz - 4), (x, y + 2, cz - 4), "scaffolding[distance=0,bottom=false]")
    p.encher((19, y, 4), (19, y + 9, 4), PAU + "[axis=y]").encher((14, y + 9, 4), (20, y + 9, 4), PAU + "[axis=x]").por(18, y + 8, 4, "spruce_stairs[facing=east,half=top]")
    p.encher((15, y + 6, 4), (15, y + 8, 4), "iron_chain[axis=y]").encher((14, y + 5, 4), (16, y + 5, 4), "dark_oak_log[axis=x]")
    p.por(20, y + 8, 4, "cobblestone").por(18, y, 4, "spruce_stairs[facing=east]").por(19, y, 5, "spruce_stairs[facing=north]")
    # a madeira, o alcatrão e as ferramentas
    lenha(p, 1, 2, 4, 3, y, 2, "dark_oak_log", "x"), p.encher((16, y, 1), (18, y, 1), "spruce_planks").encher((17, y + 1, 1), (18, y + 1, 1), "spruce_slab[type=bottom]")
    p.por(2, y, 5, "campfire[lit=true,signal_fire=false,facing=north]").por(2, y + 1, 5, "cauldron").por(1, y, 5, "barrel[facing=up]").por(1, y, 6, "barrel[facing=up]").por(1, y + 1, 5, "black_carpet")
    p.por(13, y, 3, "crafting_table").por(12, y, 3, "spruce_slab[type=top]").por(12, y + 1, 3, "candle[candles=2,lit=false]")
    for x in (3, 6, 9, 12, 15):
        servico(p, "obra", x, y, cz - 3) if p.ver(x, y, cz - 3) else None
    for x in (2, 5, 8, 11, 14):
        servico(p, "obra", x, y, cz - 3)
    for x, z in ((14, 15), (15, 15), (16, 14)):
        servico(p, "pesca", x, C, z) if (x, z) in agua else None
    # quem veio olhar
    banco(p, 6, y, 2, "south", "spruce"), banco(p, 7, y, 2, "south", "spruce"), banco(p, 14, y, 1, "south", "spruce")
    ladrilho(p, 10, C, 2)
    lampiao(p, E, 7, y, 0), lampiao(p, E, 13, y, 0)
    betula(p, 1, y, 16, 1, 7), pedras(p, 4, y, 17, 4, 1), pedras(p, 20, y, 13, 6, 0)
    mata(p, 9)
    p.marcar("ponto", 10, y, 1).marcar("ponto", 9, y, 4).marcar("ponto", 12, y, 5)
    return p.fechar()


# ------------------------------------------------------------------ terreiros sem casa (15 por 15, entrada no norte)
def terreiro_de_torrao(c):
    """O terreiro no meio de um barranco de torrão, onde se senta para ver a luta. O poleiro mora num abrigo de teto de capim, de costas para o vento do mar."""
    p, y, k = Peca(15, 13, 15), C + 1, E.cores.index(c)
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            frente = abs(x - 7) <= 2 and z < 7
            if d < 4.4 or frente:
                p.por(x, C, z, E.roda if d < 3.6 else E.aro if d < 4.4 else tabua_do_chao)
            elif d < 7.5 and z > 1:
                n = 2 if d >= 6.3 and acaso(x // 2, 1, z // 2, 5) < .8 else 1
                p.encher((x, 0, z), (x, C, z), E.base).encher((x, y, z), (x, y + n - 1, z), "packed_mud" if d >= 5.3 else E.base)
                if d < 5.6:                                                     # o degrau de sentar
                    p.por(x, y, z, "moss_block" if acaso(x, 2, z, 5) < .5 else "mossy_cobblestone")
                else:
                    p.por(x, y + n - 1, z, "grass_block"), plantado(p, x, y + n, z, 3, .6)
    # o abrigo do poleiro
    for x in (5, 9):
        for z in (8, 12):
            p.encher((x, C, z), (x, y + 2, z), ENTALHE[k] if z == 8 else PAU + "[axis=y]")
    p.encher((6, y, 12), (8, y + 2, 12), aduela).encher((6, C, 9), (8, C, 11), E.piso).encher((6, y, 9), (8, y + 2, 11), "air")
    p.encher((5, y + 2, 8), (9, y + 2, 8), PAU + "[axis=x]")
    torrao(p, 5, 8, 9, 12, y + 3, k, "z", s=4)
    poleiro(p, E, 7, y, 10, "north", 2)
    # comida, água e lenha para a noite
    p.por(4, y, 9, "barrel[facing=up]").por(4, y, 10, "composter[level=6]").por(10, y, 9, "water_cauldron[level=3]").por(10, y, 10, "hay_block[axis=z]")
    lampiao(p, E, 4, y, 1), lampiao(p, E, 10, y, 1), pedras(p, 1, y, 1, 7, 1), sorveira(p, 13, y, 1, 3, 3)
    mata(p, 11)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 2).marcar("ponto", 7, y, 5)
    return p.fechar()


def cevada_e_raizes(c):
    """A roça curta do verão que quase não anoitece: cevada de um lado, raiz do outro, e o feno pendurado na cerca, porque aqui chove quando quer."""
    p, y = Peca(15, 12, 15), C + 1
    for z in range(0, 13):
        for x in (6, 7, 8):
            p.por(x, C, z, tabua_do_chao)
    p.encher((1, C, 12), (13, C, 12), tabua_do_chao)
    roca(p, 1, 3, 5, 5, C, ("wheat[age=7]", "wheat[age=7]", "wheat[age=6]")), roca(p, 1, 8, 5, 10, C, ("wheat[age=5]", "wheat[age=7]", "wheat[age=4]"))
    roca(p, 9, 3, 13, 5, C, ("beetroots[age=3]", "carrots[age=6]", "beetroots[age=3]", "potatoes[age=6]")), roca(p, 9, 8, 13, 10, C, ("carrots[age=7]", "potatoes[age=7]", "carrots[age=5]"))
    # o muro de pedra solta, com torrão em cima, e os regos
    muro(p, [(x, 6) for x in (1, 2, 3, 4, 5, 9, 10, 11, 12, 13)]), muro(p, [(0, z) for z in range(3, 11)]), muro(p, [(14, z) for z in range(3, 11)])
    canal(p, [(x, 7) for x in range(1, 6)] + [(x, 7) for x in range(9, 14)], C, "cobblestone")
    # o feno na cerca comprida
    feno_na_cerca(p, 1, y, 13, 13)
    # o trenó de carregar feno, que anda até sem neve
    p.encher((2, y, 1), (5, y, 1), "spruce_slab[type=bottom]").encher((2, y + 1, 1), (4, y + 1, 1), "hay_block[axis=x]").por(5, y + 1, 1, "spruce_stairs[facing=west]").por(3, y + 2, 1, "hay_block[axis=x]")
    p.por(9, y, 1, "composter[level=8]").por(10, y, 1, "barrel[facing=up]").por(11, y, 1, "composter[level=4]").por(12, y, 1, "water_cauldron[level=3]")
    lampiao(p, E, 5, y, 2), lampiao(p, E, 9, y, 12), betula(p, 13, y, 1, 2, 6)
    mata(p, 13)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 7, y, 8).marcar("ponto", 4, y, 12)
    return p.fechar()


def cortico(p, x, y, z, lado="north"):
    """A colmeia de palha trançada, em cima de um toco."""
    p.por(x, y, z, "stripped_birch_log[axis=y]").por(x, y + 1, z, "bee_nest[facing=%s,honey_level=%d]" % (lado, 5 if (x + z) % 2 else 2)).por(x, y + 2, z, "bamboo_mosaic_slab[type=bottom]")


def jardim_das_abelhas(c):
    """O jardim da abelheira: a tília velha no meio, as colmeias de palha encostadas no muro e flor para todo lado. No fim do verão, o mel é da cor da flor."""
    p, y = Peca(15, 14, 15), C + 1
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if 2.7 < d < 4.4 or abs(x - 7) <= 1 and z < 4:
                p.por(x, C, z, tabua_do_chao if z < 4 and abs(x - 7) <= 1 else sortear("gravel*3|cobblestone|packed_mud*2", acaso(x, 0, z, 5)))
    for a, b in disco(2.3):                                                     # o canteiro redondo da tília
        p.por(7 + a, C, 7 + b, "grass_block")
    for lado in GIRO:
        d = PASSO[lado]
        for i in (-1, 0, 1):
            banco(p, 7 + d[0] * 2 + d[1] * i, y, 7 + d[1] * 2 + d[0] * i, lado, "spruce")
    tilia(p, 7, y, 7, 3, 5)
    # as colmeias, de costas para o muro
    muro(p, [(x, 13) for x in range(2, 13)], alto=2)
    for x in (3, 5, 7, 9, 11):
        cortico(p, x, y, 12)
    p.por(4, y, 12, c.flores[0]).por(8, y, 12, c.flores[1]).por(6, y, 12, "barrel[facing=up]").por(10, y, 12, "campfire[lit=false,signal_fire=false,facing=north]")
    # as flores, em manchas de uma cor só
    for cx, cz, r, flor in ((2, 3, 2.4, "allium"), (12, 4, 2.4, "cornflower*5|azure_bluet"), (1, 8, 2.2, "oxeye_daisy*4|dandelion"), (13, 9, 2.2, "allium*3|lily_of_the_valley"), (11, 1, 1.6, "oxeye_daisy")):
        for a, b in disco(r):
            x, z = cx + a, cz + b
            if p.dentro(x, C, z) and p.ver(x, C, z) is None and acaso(x, 0, z, 6) < .85:
                p.por(x, C, z, "grass_block").por(x, y, z, sortear(flor, acaso(x, 1, z, 6)))
    lampiao(p, E, 5, y, 1), lampiao(p, E, 9, y, 1), sorveira(p, 1, y, 13, 2, 4) if p.ver(1, y, 13) is None else None
    mata(p, 12)
    ladrilho(p, 7, C, 1)
    p.marcar("ponto", 7, y, 3).marcar("ponto", 4, y, 7).marcar("ponto", 10, y, 8)
    return p.fechar()


def casa_do_banho(c):
    """A casa do banho quente: as pedras esquentam no fogo, vão para a tina e a água solta fumaça. Quem conhece erva atende no alpendre."""
    p, y, k = Peca(13, 16, 16), C + 1, E.cores.index(c)
    caixa(p, 2, 6, 10, 12, alto=3)
    topo = torrao(p, 2, 3, 10, 12, y + 3, k, "z", s=7)
    for x in range(3, 10):                                                      # a parede de dentro do alpendre sobe até o telhado
        for h in range(y + 3, y + 7 - abs(x - 6)):
            p.por(x, h, 6, aduela)
    p.encher((1, C, 1), (11, C, 5), tabua_do_chao)
    for x in (2, 10):
        p.encher((x, y, 3), (x, y + 2, 3), ENTALHE[k])
    portal(p, c, 7, 6, gente=0)
    fresta(p, c, 2, y + 1, 9, "west"), fresta(p, c, 10, y + 1, 9, "east"), p.por(5, y + 1, 12, E.vidro)
    mobiliar(p, E, c, (3, 7, 9, 11), y, [(7, 7)], 1, "ervas", comer)
    viga(p, E, 3, 9, y + 3, 9, 4, 8)
    fumaca(p, 6, topo, 10)
    # a banca, no alpendre, com as ervas penduradas na viga
    banca(p, "benzedeira", 4, y, 4)
    p.por(3, y, 4, "spruce_planks").por(3, y + 1, 4, "potted_fern").por(5, y, 4, "spruce_planks").por(5, y + 1, 4, "potted_allium")
    p.encher((3, y + 3, 4), (9, y + 3, 4), PAU + "[axis=x]")
    for x in (3, 5, 8):
        p.por(x, y + 2, 4, "hanging_roots")
    banco(p, 9, y, 4, "north", "spruce"), banco(p, 8, y, 4, "north", "spruce")
    # atrás: a tina de tábua, o fogo das pedras e o ramo de bétula
    p.encher((1, C, 13), (11, C, 15), tabua_do_chao)
    for x in range(1, 5):
        for z in (13, 14, 15):
            p.por(x, y, z, "water" if x in (2, 3) and z == 14 else "stripped_spruce_log[axis=%s]" % ("x" if z != 14 else "z"))
    p.por(8, y, 14, "campfire[lit=true,signal_fire=false,facing=north]").por(9, y, 14, "cobblestone").por(8, y, 15, "cobblestone").por(9, y, 15, "mossy_cobblestone").por(9, y + 1, 15, "cobblestone_slab[type=bottom]")
    p.por(6, y, 15, "water_cauldron[level=3]").por(11, y, 13, "barrel[facing=up]").por(11, y, 14, "birch_leaves[persistent=true]")
    betula(p, 0, y, 2, 1, 6), lampiao(p, E, 12, y, 2), pedras(p, 12, y, 8, 3, 0), pedras(p, 0, y, 9, 5, 0)
    mata(p, 14)
    p.marcar("ponto", 6, y, 2)
    return p.fechar()


def tabuleiro_gigante(c):
    """A pracinha do tabuleiro: um jogo no chão, com peça do tamanho de criança. Parou no meio, e cada um que passa acha que sabe a próxima jogada."""
    p, y = Peca(17, 13, 17), C + 1
    for x in range(17):
        for z in range(17):
            if 1 <= x <= 15 and 1 <= z <= 15:
                casa = 3 <= x <= 13 and 3 <= z <= 13
                p.por(x, C, z, ("birch_planks" if (x + z) % 2 else "stripped_spruce_wood") if casa else "stripped_dark_oak_log[axis=%s]" % ("x" if z in (2, 14) and 2 <= x <= 14 else "z") if 2 <= x <= 14 and 2 <= z <= 14 else tabua_do_chao)
    for x, z in ((3, 3), (13, 3), (3, 13), (13, 13), (8, 8)):
        p.por(x, C, z, "mangrove_planks")
    for x, z in ((4, 5), (6, 4), (11, 4), (13, 6), (12, 9), (10, 12), (7, 13), (4, 11), (3, 8), (9, 6)):
        p.por(x, y, z, "polished_blackstone_wall")
    for x, z in ((7, 6), (10, 8), (6, 9), (8, 11), (11, 10)):
        p.por(x, y, z, "diorite_wall")
    p.por(8, y, 9, "polished_diorite").por(8, y + 1, 9, "diorite_wall")             # o rei
    # as peças que já saíram do jogo
    for x, z in ((1, 5), (1, 7)):
        p.por(x, y, z, "polished_blackstone_wall")
    p.por(15, y, 11, "diorite_wall")
    # quem joga e quem dá palpite
    for z in (6, 9, 10):
        banco(p, 15, y, z, "west", "spruce")
    for z in (9, 10):
        banco(p, 1, y, z, "east", "spruce")
    for x in (5, 6, 11):
        banco(p, x, y, 15, "north", "spruce")
    p.por(15, y, 7, "barrel[facing=up]").por(15, y + 1, 7, "candle[candles=2,lit=false]").por(7, y, 15, "barrel[facing=up]").por(7, y + 1, 15, c.flores[0]).por(1, y, 11, "barrel[facing=up]")
    betula(p, 1, y, 14, 1, 6), sorveira(p, 15, y, 14, 4, 4)
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16)):
        lampiao(p, E, x, y, z)
    p.encher((7, C, 0), (9, C, 1), tabua_do_chao)
    mata(p, 15)
    ladrilho(p, 8, C, 1)
    p.marcar("ponto", 8, y, 2).marcar("ponto", 2, y, 8).marcar("ponto", 9, y, 14)
    return p.fechar()


# ------------------------------------------------------------------ casas soltas, para a obra dos galetos
def casinha_de_turfa(c):
    """A casinha de turfa: um morro pequeno com porta, cama e fogão. De longe, só a fumaça entrega."""
    p, y, k = Peca(9, 12, 11), C + 1, E.cores.index(c)
    dentro = {(x, z) for x in range(2, 7) for z in range(4, 8)}
    alto = {(x, z): morro(x, z, 4, 5.8, 4.9, 5, 6.2, dentro, 5, 3) for x in range(9) for z in range(3, 11)}
    alto = {q: h for q, h in alto.items() if h}
    torrao_em_volta(p, alto, dentro, y)
    p.encher((1, C, 3), (7, C, 3), E.base).encher((1, y, 3), (7, y + 2, 3), aduela).encher((1, y + 3, 3), (7, y + 3, 3), TORRAO).encher((1, y + 3, 2), (7, y + 3, 2), PAU + "[axis=x]")
    for x in (1, 7):
        p.encher((x, y, 3), (x, y + 2, 3), ESCURO + "[axis=y]")
    portal(p, c, 4, 3, gente=None), fresta(p, c, 6, y + 1, 3, "north")
    cama(p, 2, y, 6, "south", c.pano)
    p.por(6, y, 7, "furnace[facing=west]").por(6, y, 6, "crafting_table").por(6, y, 4, "loom[facing=west]").por(3, y, 7, "barrel[facing=up]").por(3, y + 1, 7, c.flores[0]).por(4, y, 5, c.pano + "_carpet").por(4, y, 6, "white_carpet")
    p.por(4, y + alto[4, 6] - 3, 6, "lantern[hanging=true]")                          # pendurada no forro
    fumaca(p, 5, y + alto[5, 6], 6)
    for (x, z), h in alto.items():
        plantado(p, x, y + h, z, 5, .5)
    p.encher((3, C, 0), (5, C, 2), tabua_do_chao).por(2, y, 2, "barrel[facing=up]").por(6, y, 2, "potted_fern")
    return p


def despensa_alta(c):
    """A despensa em cima de quatro pedras: lá embaixo o rato olha, lá em cima a farinha descansa."""
    p, y = Peca(9, 16, 10), C + 1
    despensa(p, c, 4, 5, y, True)
    p.encher((3, C, 0), (5, C, 0), tabua_do_chao)
    p.por(0, y, 2, "barrel[facing=up]").por(8, y, 2, "composter[level=6]").por(8, y, 3, "hay_block[axis=z]")
    return p


# ------------------------------------------------------------------ o que o traçado usa
BIOMAS = ("minecraft:grove", "minecraft:taiga", "minecraft:old_growth_pine_taiga")
CASAS = dict(casa_comprida=casa_comprida, casa_oficina=casa_oficina, casa_de_turfa=casa_de_turfa, casa_da_despensa=casa_da_despensa)
GRANDES = dict(armazem_do_porto=armazem_do_porto, casas_de_ripa=casas_de_ripa)
MARCO = barco_em_obra
TERREIRO = terreiro_de_torrao
VERDES = dict(cevada_e_raizes=cevada_e_raizes, jardim_das_abelhas=jardim_das_abelhas)
BENZEDEIRA = casa_do_banho
PRACINHA = tabuleiro_gigante
PLANTAS = dict(casinha_de_turfa=casinha_de_turfa, despensa_alta=despensa_alta)
