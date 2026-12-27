"""A mobília das casas, pelos materiais do estilo: dormir, cozinhar, comer, trabalhar e guardar.

Cada móvel é desenhado de costas para a parede, olhando para o norte, a partir do canto de menor x; quem usa o encosta com
{@code encostado(p, x, y, z, lado)}. Ou deixa tudo por conta de {@code mobiliar}, que arruma um cômodo inteiro, quadrado ou redondo, sem
tapar porta nem janela e sem deixar canto preso.
"""
from .kit import *
from .pecas import cubo


def encostado(p, x, y, z, lado):
    """Um pincel para um móvel que olha para o lado dito, com a parede atrás. Ele cresce para a esquerda de quem o olha."""
    return p.em(x, y, z, GIRO.index(lado))


# ------------------------------------------------------------------ comer
def comer(p, e, x, y, z, flor):
    """A mesa com uma cadeira de cada lado."""
    mesa(p, e, x, y, z, flor)
    assento(p, x - 1, y, z, "east", e.madeira)
    assento(p, x + 1, y, z, "west", e.madeira)


def comer_no_chao(p, e, x, y, z, flor, almofadas=("orange", "red")):
    """A mesa com almofadas em volta, para quem come sentado no chão."""
    mesa(p, e, x, y, z, flor)
    for i, (dx, dz) in enumerate(PASSO.values()):
        if (p.ver(x + dx, y, z + dz) or ("minecraft:air",))[0] == "minecraft:air":
            p.por(x + dx, y, z + dz, almofadas[i % len(almofadas)] + "_carpet")


# ------------------------------------------------------------------ os móveis de parede: (largura, alto?, desenho). Alto não entra embaixo de janela
def _cama(v, e, c, k):
    cama(v, 0, 0, 0, "east", c.pano if k % 2 == 0 else "white")


def _bau(v, e, c, k):
    bau(v, 0, 0, 0, "north")


def _criado(v, e, c, k):
    v.por(0, 0, 0, (e.movel or e.madeira) + "_slab[type=top]").por(0, 1, 0, c.flores[k % len(c.flores)])


def _um(*pilha):
    """Um móvel de um bloco de largura, de baixo para cima."""
    def f(v, e, c, k):
        for h, b in enumerate(pilha):
            v.por(0, h, 0, b.replace("PANO", c.pano).replace("MOVEL", e.movel or e.madeira).replace("FLOR", c.flores[k % len(c.flores)]))
    return f


_TAMPO = "MOVEL_slab[type=top]"
DORMIR = [(2, False, _cama), (1, False, _bau), (1, False, _criado)]
COZINHAR = [(1, True, _um("smoker[facing=north,lit=true]")), (1, False, _um("barrel[facing=up]", "FLOR")), (1, False, _um("water_cauldron[level=3]"))]
GUARDAR = [(1, True, _um("barrel[facing=north]", "barrel[facing=north]")), (1, False, _um("decorated_pot")), (1, True, _um("bookshelf", "potted_fern"))]
TRABALHAR = dict(
    costura=[(1, False, _um("loom[facing=north]")), (1, False, _um("PANO_wool", "white_carpet"))],
    leitura=[(1, False, _um("lectern[facing=north]")), (1, True, _um("bookshelf", "bookshelf"))],
    madeira=[(1, False, _um("crafting_table")), (1, False, _um("fletching_table"))],
    barro=[(1, False, _um("stonecutter[facing=north]")), (1, False, _um("terracotta", "flower_pot"))],
    ferro=[(1, False, _um("smithing_table")), (1, False, _um("grindstone[face=floor,facing=north]"))],
    ervas=[(1, False, _um(_TAMPO, "potted_azalea_bush")), (1, False, _um(_TAMPO, "potted_lily_of_the_valley"))],
    musica=[(1, False, _um("note_block")), (1, False, _um("jukebox"))],
    pao=[(1, False, _um(_TAMPO, "cake")), (1, False, _um("barrel[facing=up]", "potted_dandelion"))])
# o que se vê nas prateleiras de cima de cada canto
NA_PAREDE = dict(cozinha=(("bread", "bowl", "honey_bottle"), ("apple", "flower_pot", "bowl")), guarda=(("book", "clock", "book"), ("flower_pot", "book", "candle")),
                 costura=(("string", "white_wool", "shears"),), leitura=(("book", "paper", "book"),), madeira=(("stick", "bowl", "stick"),), barro=(("flower_pot", "bowl", "flower_pot"),),
                 ferro=(("iron_nugget", "flint", "iron_nugget"),), ervas=(("fern", "glass_bottle", "allium"),), musica=(("paper", "book", "paper"),), pao=(("bread", "cookie", "bread"),))


def _parede(p, x, y, z):
    b = p.ver(x, y, z)
    return b is not None and cubo(b[0])


def mobiliar(p, e, c, dentro, y, portas, camas=1, quem="costura", come=comer, flor=None, tapete_=True, prateleiras=2, semente=0):
    """Arruma um cômodo. dentro: (x0, z0, x1, z1) ou os lugares (x, z) de uma casa redonda; y: a altura dos pés; portas: os (x, z) logo depois de cada porta.

    quem: o canto de trabalho de quem mora (TRABALHAR). O que já está no lugar fica, e o resto se ajeita em volta: camas longe da porta, a
    cozinha, o canto de trabalho, o que guarda coisa, e a mesa no meio. Devolve os lugares que sobraram livres.
    """
    if isinstance(dentro, tuple):
        dentro = {(x, z) for x in range(dentro[0], dentro[2] + 1) for z in range(dentro[1], dentro[3] + 1)}
    vago = lambda q: all((p.ver(q[0], y + h, q[1]) or ("minecraft:air",))[0].endswith(("air", "_carpet")) for h in (0, 1))
    livre = {q for q in dentro if vago(q)}
    guardado = {(x + a, z + b) for x, z in portas for a, b in ((0, 0), *PASSO.values())}   # quem entra não esbarra em nada

    def cercado(ocupa):
        """Com isto posto, todo lugar livre ainda se alcança da porta?"""
        resto = livre - ocupa
        visto, fila = {portas[0]}, [portas[0]]
        while fila:
            x, z = fila.pop()
            for a, b in PASSO.values():
                if (x + a, z + b) in resto and (x + a, z + b) not in visto:
                    visto.add((x + a, z + b)), fila.append((x + a, z + b))
        return visto != resto

    def lugares(larg, alto):
        """Onde um móvel destes cabe: (os blocos que toma, o lado para onde olha)."""
        for g, lado in enumerate(GIRO):
            (ax, az), (tx, tz) = PASSO[horario(lado)], PASSO[OPOSTO[lado]]
            for x, z in sorted(livre):
                toma = [(x + ax * i, z + az * i) for i in range(larg)]
                if all(q in livre and q not in guardado and (q[0] + tx, q[1] + tz) not in dentro and _parede(p, q[0] + tx, y, q[1] + tz) and (not alto or _parede(p, q[0] + tx, y + 1, q[1] + tz))
                       for q in toma) and all((q[0] - tx, q[1] - tz) in livre for q in toma[:1]) and not cercado(set(toma)):
                    yield toma, lado

    perto = lambda q, r: min((abs(q[0] - a) + abs(q[1] - b) for a, b in r), default=0)

    def por(movel, k, junto_de, canto=None):
        larg, alto, desenho = movel
        onde = min(lugares(larg, alto), default=None, key=lambda t: (perto(t[0][0], junto_de), acaso(t[0][0][0], k, t[0][0][1], semente)) if junto_de else (-perto(t[0][0], portas), acaso(t[0][0][0], k, t[0][0][1], semente)))
        if onde is None:
            return []
        toma, lado = onde
        v = encostado(p, toma[0][0], y, toma[0][1], lado)
        desenho(v, e, c, k + semente)
        livre.difference_update(toma)
        if canto and not alto and all(_parede(p, toma[0][0] + PASSO[OPOSTO[lado]][0], y + h, toma[0][1] + PASSO[OPOSTO[lado]][1]) for h in (2,)) and p.ver(toma[0][0], y + 2, toma[0][1]) in (None, ("minecraft:air", {}, None)):
            altas.append((v, canto, k))
        return toma

    altas = []
    if come:                                                                     # a mesa primeiro: é ela que manda no meio da sala
        mx, mz = sum(x for x, _ in dentro) / len(dentro), sum(z for _, z in dentro) / len(dentro)
        for x, z in sorted(livre, key=lambda q: (abs(q[0] - mx) + abs(q[1] - mz), q)):
            toma = {(x - 1, z), (x, z), (x + 1, z)}
            if toma <= livre - guardado and all((x + a, z + b) in livre for a in (-1, 0, 1) for b in (-1, 1)) and not cercado(toma):
                come(p, e, x, y, z, flor or c.flores[0])
                livre -= toma
                break
    quarto = []
    for i in range(camas):
        for j, m in enumerate(DORMIR if i == 0 else DORMIR[:1] + DORMIR[2:]):
            quarto += por(m, i + j, quarto, "guarda" if j == 1 else None)
    for canto, moveis in (("cozinha", COZINHAR), (quem, TRABALHAR[quem]), ("guarda", GUARDAR)):
        juntos = []
        for k, m in enumerate(moveis):
            juntos += por(m, k, juntos or [q for q in portas], canto)
    for v, canto, k in altas[:prateleiras]:
        prateleira(v, e, 0, 2, 0, "north", *NA_PAREDE[canto][k % len(NA_PAREDE[canto])])
    if tapete_:                                                                  # no miolo, longe das paredes
        miolo = {(x, z) for x, z in dentro if all((x + a, z + b) in dentro for a, b in PASSO.values())}
        for x, z in miolo & livre:
            if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
                p.por(x, y, z, (c.pano if any((x + a, z + b) not in miolo for a, b in PASSO.values()) else "white") + "_carpet")
    return livre
