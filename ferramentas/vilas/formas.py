"""As formas que servem a muitos povos: parede em roda, cúpula, cone, terraço, arco, pórtico, escadaria e pátio.

Cada uma pede os blocos dela, ou usa os do estilo. A folha com todas: python3 ferramentas/ver_vila.py formas <saida.png>.
Raio de quem é redondo: 2.5 dá cinco blocos de lado a lado, 3.5 dá sete, 4.5 dá nove, 5.5 dá onze.
"""
from .kit import *
from .pecas import Peca


# ------------------------------------------------------------------ redondos
def parede_redonda(p, e, cx, cz, r, y, alto, bloco=None, faixas=None, base=True, piso=None):
    """Parede em roda com ar por dentro. faixas: {altura contada do pé dela: bloco} (a barra pintada, a corda do meio; -1 é a do alto).

    base: alicerce e piso embaixo dela (o piso fica em y - 1). Devolve os lugares (x, z) de dentro.
    """
    volta, faixas = aro(r), {k % alto: v for k, v in (faixas or {}).items()}
    dentro = disco(r) - volta
    if base:
        for x, z in disco(r):
            p.encher((cx + x, 0, cz + z), (cx + x, y - 1, cz + z), e.base)
        for x, z in dentro:
            p.por(cx + x, y - 1, cz + z, piso or e.piso)
    for h in range(alto):
        for x, z in dentro:
            p.por(cx + x, y + h, cz + z, "air")
        for x, z in volta:
            p.por(cx + x, y + h, cz + z, faixas.get(h, bloco or e.parede))
    return {(cx + x, cz + z) for x, z in dentro}


def porta_na_roda(p, cx, cz, r, y, lado, bloco, mao="left"):
    """A porta de uma parede em roda. Devolve (x, z) do capacho, um passo para fora dela."""
    dx, dz = PASSO[lado]
    n = int(r)
    porta(p, cx + dx * n, y, cz + dz * n, lado, bloco, mao)
    return cx + dx * (n + 1), cz + dz * (n + 1)


SOBE = dict(raso="bbtt", baixo="bt", medio="e", alto="E")


def cone(p, e, cx, cz, y, r, jeito="baixo", telha=None, aba=1.0, ponta=0):
    """Telhado em cone para uma parede em roda de raio r. y: a altura da beira dele; aba: o quanto passa da parede.

    jeito: raso (sobe um bloco a cada quatro), baixo (a cada dois), medio (a cada um) ou alto (dois a cada um). Pode ser uma receita, do
    beiral para dentro ("bttee": letras de chapeu(), em kit.py); a última letra se repete até o meio. ponta: raio de um buraco no meio (a
    saída da fumaça), que fica por conta de quem chama. Devolve a altura do primeiro bloco livre em cima do meio.
    """
    receita = SOBE.get(jeito, jeito)
    aneis, raio, i = [], r + aba - .1, 0
    while raio > max(.6, ponta):
        letra = receita[i % len(receita)] if jeito in SOBE else receita[min(i, len(receita) - 1)]
        aneis.append((raio, "b" if not i and letra in "eE" and jeito in SOBE else letra))
        raio, i = raio - 1, i + 1
    t, topo = chapeu(p, e, cx, cz, y, aneis, telha)
    if ponta:
        for x, z in disco(ponta):
            for h in range(y, topo + 2):
                p.por(cx + x, h, cz + z, "air")
    elif aneis[-1][1] in "bt":                                                   # telhado baixo acaba baixo
        p.por(cx, topo, cz, t.telha.laje("bottom" if aneis[-1][1] == "t" else "double")).por(cx, topo + 1, cz, "air")
        return topo + 1
    return topo + (0 if ponta else 2)


def cupula(p, cx, cz, y, r, telha, jeito="meia", ponta=None):
    """Cúpula oca em cima de uma parede em roda de raio r. jeito: baixa, meia ou alta. telha: Telha com escada e laje. Devolve a altura livre em cima dela."""
    alto, cheio, beira, casca = r * dict(baixa=.62, meia=1, alta=1.4)[jeito], telha.cheio(), aro(r), disco(r)

    def topo(x, z):                                                              # a beira inteira acaba na mesma altura
        return 0 if (x, z) not in casca else round(2 * alto * math.sqrt(1 - ((r - .2 if (x, z) in beira else math.hypot(x, z)) / (r + .35)) ** 2)) / 2

    for x, z in casca:
        h, fora = topo(x, z), min(topo(x + a, z + b) for a, b in PASSO.values())
        lado, n = ("north" if z > 0 else "south") if abs(z) >= abs(x) else ("west" if x > 0 else "east"), int(h)
        if n:
            p.encher((cx + x, y + max(0, min(int(fora) - 1, n - 1)), cz + z), (cx + x, y + n - 1, cz + z), cheio)
        if h > n:
            p.por(cx + x, y + n, cz + z, telha.escada(lado) if h - fora > 1 else telha.laje("bottom"))
        elif h - fora >= 1 and n:
            p.por(cx + x, y + n - 1, cz + z, telha.escada(lado))
    n = math.ceil(topo(0, 0))
    if ponta:
        p.por(cx, y + n, cz, ponta)
    return y + n + bool(ponta)


# ------------------------------------------------------------------ arcos e colunas (para a parede que corre em z, desenhe num p.em(x, 0, 0, 1): ali o x é o z daqui)
def _vao(larg, alto, jeito):
    """Quanto o vão de um arco sobe em cada coluna, em blocos."""
    r, vao = larg / 2, []
    for i in range(larg):
        d = abs(i - (larg - 1) / 2)
        vao.append(alto - int(max(0, d - .5) + .001) if jeito == "degrau" else alto - 1.25 * d ** 1.25 / r ** .25 if jeito == "ogiva" else alto - r + math.sqrt(max(0, r * r - d * d)))
    return vao


def arco(p, x0, x1, y, z, alto, bloco, escada=None, jeito="redondo", fundo=1):
    """Abre um arco numa parede que corre em x: o vão vai de x0 a x1 e, no meio, tem alto blocos a partir de y. O que sobra em cima vira bloco.

    jeito: redondo, ogiva (com ponta) ou degrau (pedra que avança fiada por fiada). escada: a família dos cantos curvos ("smooth_sandstone");
    sem ela, os cantos ficam quadrados. fundo: a grossura da parede.
    """
    larg = x1 - x0 + 1
    for i, h in enumerate(_vao(larg, alto, jeito)):
        meio = i - (larg - 1) / 2
        for j in range(alto):
            falta = h - j                                                        # quanto deste bloco é vão
            if falta >= (.8 if escada else .5):
                b = "air"
            elif falta >= .2 and escada:
                b = "%s_slab[type=top]" % escada if abs(meio) < .4 else "%s_stairs[facing=%s,half=top]" % (escada, "west" if meio < 0 else "east")
            else:
                b = bloco
            for k in range(fundo):
                p.por(x0 + i, y + j, z + k, b)
    return p


def coluna(p, x, y, z, alto, fuste, base=None, capitel=None, escada=None, lados=("east", "west")):
    """Um fuste com pé e cabeça. escada: a família das mãos-francesas que abrem no alto, para os lados ditos."""
    p.encher((x, y, z), (x, y + alto - 1, z), fuste)
    if base:
        p.por(x, y, z, base)
    if capitel:
        p.por(x, y + alto - 1, z, capitel)
    for l in lados if escada else ():
        p.por(x + PASSO[l][0], y + alto - 1, z + PASSO[l][1], "%s_stairs[facing=%s,half=top]" % (escada, OPOSTO[l]))


def portico(p, x0, x1, y, z, alto, fuste, trave, base=None, capitel=None, escada=None, cada=3):
    """Fila de colunas de ponta a ponta com a trave em cima (em y + alto). cada: de quantos em quantos blocos vem uma. Devolve os x delas."""
    n = max(1, round((x1 - x0) / cada))
    onde = sorted({round(x0 + (x1 - x0) * i / n) for i in range(n + 1)})
    p.encher((x0, y + alto, z), (x1, y + alto, z), trave)
    for x in onde:
        coluna(p, x, y, z, alto, fuste, base, capitel, escada, [l for l, d in (("west", -1), ("east", 1)) if x0 <= x + d <= x1 and x + d not in onde])
    return onde


# ------------------------------------------------------------------ escadas, terraço e pátio
def escadaria(p, x, y, z, lado, larg, n, degrau, corpo, guarda=None):
    """n degraus que sobem para o lado dito, cheios por baixo. (x, y, z) é o meio do primeiro. guarda: bloco das beiradas, um acima do degrau."""
    v = p.em(x, y, z, (GIRO.index(lado) + 2) % 4)
    a, b = -((larg - 1) // 2), larg // 2
    for i in range(n):
        for k in range(a, b + 1):
            v.por(k, i, i, degrau + "_stairs[facing=south]" if isinstance(degrau, str) else degrau.escada("south"))
            if i:
                v.encher((k, 0, i), (k, i - 1, i), corpo)
        for k in (a - 1, b + 1) if guarda else ():
            v.encher((k, 0, i), (k, i, i), corpo).por(k, i + 1, i, guarda)
    return p


def terraco(p, e, x0, z0, x1, z1, y, piso=None, mureta=None, capa=None, vaos=()):
    """Telhado em que se anda: o piso em y e, na beira, uma mureta de um bloco (capa: a laje em cima dela). vaos: os (x, z) por onde a escada chega."""
    p.encher((x0, y, z0), (x1, y, z1), piso or e.piso)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x in (x0, x1) or z in (z0, z1)) and (x, z) not in vaos:
                p.por(x, y + 1, z, mureta or e.parede)
                if capa:
                    p.por(x, y + 2, z, capa + "_slab[type=bottom]")
    return p


def patio(p, e, x0, z0, x1, z1, y, alto=3, galeria=2, poste=None, trave=None, piso=None, telha=None, cada=3, chao=None):
    """Pátio de dentro de casa, aberto para o céu, com uma galeria coberta em volta. (x0..z1) é o vão inteiro, de parede a parede; y, o primeiro ar.

    Devolve o miolo descoberto (x0, z0, x1, z1). O que fica no meio (poço, árvore, canteiro) é de quem chama.
    """
    p.encher((x0, y, z0), (x1, y + alto + 3, z1), "air").encher((x0, y - 1, z0), (x1, y - 1, z1), piso or e.ladrilho)
    a, b, c, d = x0 + galeria, z0 + galeria, x1 - galeria, z1 - galeria
    p.encher((a, y - 1, b), (c, y - 1, d), chao or e.pedra)
    poste, trave = poste or e.esteio, trave or e.esteio + "[axis=x]"
    for z in (b - 1, d + 1):
        portico(p, a - 1, c + 1, y, z, alto, poste, trave, cada=cada)
    for x in (a - 1, c + 1):
        portico(p.em(x, 0, 0, 1), b - 1, d + 1, y, 0, alto, poste, trave, cada=cada)
    t, perfil = Telhado(e, telha), ("bt" * galeria)[:galeria]                    # cai para o meio, onde a chuva cai também
    for i, letra in enumerate(perfil):
        h = y + alto + 1 + sum(t.SOBE[q] for q in perfil[:i])
        for x in range(a - 1 - i, c + 2 + i):
            for z in range(b - 1 - i, d + 2 + i):
                if x in (a - 1 - i, c + 1 + i) or z in (b - 1 - i, d + 1 + i):
                    t._quer(x, z, h, letra, "north" if z == b - 1 - i else "south" if z == d + 1 + i else "west" if x == a - 1 - i else "east")
    t.por(p)
    return a, b, c, d


# ------------------------------------------------------------------ a folha de prova
def amostras():
    """{nome: peça}: cada forma sozinha, para olhar antes de usar."""
    from .estilos.fazenda import E as e
    C, r = CHAO + 1, {}

    def nova(nome, larg, alt, fundo):
        r[nome] = p = Peca(larg, alt, fundo)
        return p

    areia, neve, barro = Telha("smooth_sandstone"), Telha("smooth_quartz*2|pale_oak"), Telha("mud_brick*3|brick")
    for raio, jeito in ((2.5, "medio"), (3.5, "raso"), (4.5, "baixo"), (5.5, "alto")):
        p = nova("cone %s, raio %s" % (jeito, raio), 15, 24, 15)
        parede_redonda(p, e, 7, 7, raio, C, 4, "white_terracotta", {0: "brown_terracotta", -1: "orange_terracotta"})
        porta_na_roda(p, 7, 7, raio, C, "north", "spruce_door")
        cone(p, e, 7, 7, C + 4, raio, jeito, {"alto": Telha("spruce*3|dark_oak"), "medio": Telha("bamboo_mosaic")}.get(jeito, neve))
    for raio, jeito in ((3.5, "baixa"), (4.5, "meia"), (4.5, "alta")):
        p = nova("cúpula %s, raio %s" % (jeito, raio), 13, 20, 13)
        parede_redonda(p, e, 6, 6, raio, C, 4, "smooth_sandstone", {-1: "cut_sandstone"})
        cupula(p, 6, 6, C + 4, raio, barro if jeito == "alta" else areia, jeito, "smooth_sandstone_slab")
    p = nova("arcos: redondo, em ogiva e em degrau", 27, 10, 5)
    p.encher((0, C, 2), (26, C + 5, 3), "sandstone")
    for x0, x1, alto, jeito in ((1, 3, 3, "redondo"), (5, 9, 5, "redondo"), (11, 13, 4, "ogiva"), (15, 19, 5, "ogiva"), (21, 25, 5, "degrau")):
        arco(p, x0, x1, C, 2, alto, "sandstone", None if jeito == "degrau" else "smooth_sandstone", jeito, fundo=2)
    p = nova("pórtico e escadaria", 17, 14, 12)
    p.encher((1, C, 5), (15, C + 2, 11), "smooth_sandstone")
    escadaria(p, 8, C, 2, "south", 7, 3, "smooth_sandstone", "sandstone", "smooth_sandstone")
    portico(p, 1, 15, C + 3, 6, 4, "quartz_pillar[axis=y]", "smooth_quartz", "chiseled_quartz_block", "chiseled_quartz_block", "smooth_quartz", 4)
    p = nova("terraço com mureta e escada", 13, 12, 13)
    p.encher((3, C, 3), (11, C + 3, 11), "air").paredes((3, C, 3), (11, C + 3, 11), "white_terracotta")
    terraco(p, e, 3, 3, 11, 11, C + 4, "mud_bricks", "white_terracotta", "mud_brick", [(3, 9)])
    escadaria(p, 2, C, 5, "south", 1, 4, "mud_brick", "mud_bricks")
    p.encher((2, C, 9), (2, C + 4, 9), "mud_bricks")
    p = nova("pátio com galeria", 21, 14, 21)
    p.encher((0, 0, 0), (20, C - 1, 20), "sandstone").encher((0, C, 0), (20, C + 5, 20), "white_terracotta")
    a, b, c, d = patio(p, e, 3, 3, 17, 17, C, 3, 2, "stripped_spruce_log", telha=Telha("brick"), piso="terracotta", chao="smooth_sandstone")
    arco(p, 9, 11, C, 0, 4, "white_terracotta", "smooth_quartz", fundo=3)
    poco(p, e, 10, C, 10)
    return {k: v.fechar() for k, v in r.items()}
