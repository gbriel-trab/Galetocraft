"""Os troféus dos Donos do Pedaço: o bicho em que cada um se inspira, e um sétimo desenho para quem vence os seis."""
import math

from gerar_estandarte import Carimbo


def folha(x, y, graus, longe, largo, n=16):
    """O contorno de uma folha (asa, brânquia, espinho) que sai deste ponto; 0 = para cima, no sentido do relógio."""
    a = math.radians(graus)
    dx, dy = math.sin(a), -math.cos(a)
    um, outro = [], []
    for k in range(n + 1):
        t = k / n
        w = largo * math.sin(math.pi * min(1, .06 + t * .94)) ** .75
        px, py = x + dx * longe * t, y + dy * longe * t
        um.append((px - dy * w, py + dx * w))
        outro.append((px + dy * w, py - dx * w))
    return um + outro[::-1]


def vagalo():
    """O vaga-lume de asas abertas, com a lanterna acesa."""
    c = Carimbo()
    for s in (-1, 1):
        c.forma(folha(16, 12.6, s * 62, 15.4, 4.4))                              # as asas
        c.risco([(16 + s * 3, 11.4), (16 + s * 11.6, 6.6)], .9, 0)
        c.risco([(16 + s * 1.2, 4.6), (16 + s * 4, 1.2)], 1.1)                   # as antenas
        for graus in (118, 150):                                                 # a luz
            a = math.radians(graus)
            c.risco([(16 + s * 9 * math.sin(a), 20.4 - 9 * math.cos(a)), (16 + s * 12.4 * math.sin(a), 20.4 - 12.4 * math.cos(a))], 1.5)
    c.bola(16, 18, 6.2, 11, 0)
    c.bola(16, 6.6, 3.4, 3)
    c.forma([(11.4, 11), (13.4, 9.6), (18.6, 9.6), (20.6, 11), (20.8, 16.4), (11.2, 16.4)])
    c.risco([(16, 10), (16, 16)], .9, 0)
    c.bola(16, 21.2, 5.2, 6.2)
    c.risco([(10, 17.2), (22, 17.2)], 1, 0)
    c.risco([(10.6, 20.8), (21.4, 20.8)], .9, 0)
    c.risco([(11.4, 24.2), (20.6, 24.2)], .9, 0)
    return c


def espinhoco():
    """O ouriço de lado: espinhos em leque, focinho e patinhas."""
    c = Carimbo()
    for k in range(11):                                                          # os espinhos
        graus = -104 + k * 15.4
        c.forma(folha(14.6, 21, graus, 15.6 if k % 2 else 13.6, 2.1))
    c.bola(14.6, 20.6, 10.2, 8.6)
    for k in range(4):                                                           # as fileiras de espinho, em cortes
        a = math.radians(-78 + k * 36)
        c.risco([(14.6 + 5 * math.sin(a), 20.6 - 4.6 * math.cos(a)), (14.6 + 8 * math.sin(a), 20.6 - 7.2 * math.cos(a))], 1, 0)
    c.forma([(17.4, 14.6), (25, 17.4), (31, 23.4), (30.4, 25.6), (22, 27.6), (15, 27)], 0)
    c.forma([(18.6, 16.2), (24.6, 18.4), (30.2, 23.6), (29.4, 25), (22, 26.6), (16, 26)])  # a cara
    c.bola(30, 24, 1.3)
    c.ponto(23, 20, 2, 2)
    for x in (9, 14.4, 21):
        c.risco([(x, 26), (x - .4, 29.6)], 2.2)
    return c


def taturico():
    """O tatu de lado: o casco em cintas, a cabeça comprida e a cauda."""
    c = Carimbo()
    c.risco([(5, 23.6), (2.4, 25.6), (1, 28.6)], 1.9)                            # a cauda
    casco = [(14 + 11 * math.cos(math.radians(g)), 24.4 - 14.6 * math.sin(math.radians(g))) for g in range(0, 181, 6)]
    c.forma(casco + [(3, 25.6), (25, 25.6)])
    for x in (7.6, 11, 14.4, 17.8, 21):                                          # as cintas, curvas como o casco
        alto = 24.4 - 14.6 * math.sqrt(max(0, 1 - ((x - 14) / 11) ** 2))
        c.risco([(x + .5, alto + 1.6), (x + (x - 14) * .12, (alto + 25) / 2), (x + (x - 14) * .16, 24.6)], .95, 0)
    c.forma([(23, 14.4), (32, 20), (32, 26.6), (22, 27.6)], 0)
    c.forma(folha(24, 17.6, 14, 6.4, 1.7))                                       # a orelha
    c.forma([(23.4, 17.4), (27.6, 17.6), (31.6, 23.4), (31, 25.2), (24.4, 24.8)])  # a cabeça
    c.ponto(27, 20, 1, 2)
    for x in (7, 12, 19, 23.4):                                                  # as patas, de garra
        c.forma([(x - 1.6, 24.6), (x + 1.8, 24.6), (x + 2.8, 29.4), (x - 1.4, 29.4)])
    return c


def morcegalo():
    """O morcego de asas abertas, com a borda em gomos e a crista."""
    c = Carimbo()
    for s in (-1, 1):
        def p(x, y):
            return 16 + s * x, y
        c.forma([p(0, 12), p(4.6, 13), p(9, 6.6), p(15.6, 10.4), p(15.6, 24.6), p(9.6, 26), p(3, 25), p(0, 22)])
        for x, y, r in ((13.4, 25.6, 3.3), (7.6, 26.4, 3.7)):                    # os gomos da borda
            c.bola(*p(x, y), r, r * 1.3, 0)
        for x, y in ((10.4, 21), (4.6, 21)):                                     # os dedos
            c.risco([p(9, 9.4), p(x, y)], .9, 0)
    c.forma([(12.4, 10.6), (19.6, 10.6), (20.6, 27), (11.4, 27)], 0)
    c.bola(16, 18.8, 3.4, 6.4)                                                   # o corpo
    for s in (-1, 1):
        c.forma([(16 + s * 1, 8), (16 + s * 4.8, 1.8), (16 + s * 5, 10)])         # as orelhas
        c.risco([(16 + s * 1.4, 24.4), (16 + s * 1.6, 27.4)], 1.2)
    c.bola(16, 9.8, 4.7, 4)
    c.bola(16, 5.6, 1.7, 2.2)                                                    # a crista
    c.ponto(13, 9, 2, 2)
    c.ponto(17, 9, 2, 2)
    c.forma([(14.8, 12), (17.2, 12), (16, 14)], 0)
    return c


def salambrasa():
    """A salamandra vista de cima: as quatro patas abertas, as manchas nas costas e a cauda em curva."""
    c = Carimbo()
    for s in (-1, 1):
        for y, joelho, pe in ((11.4, (6.6, 13), (9.8, 8.6)), (19.4, (6.6, 18.4), (9.6, 23.4))):  # as patas
            c.risco([(16, y), (16 + s * joelho[0], joelho[1]), (16 + s * pe[0], pe[1])], 2.1)
            alto = -1 if pe[1] < y else 1
            for g in (-2.2, 0, 2.2):
                c.risco([(16 + s * pe[0], pe[1]), (16 + s * (pe[0] + g), pe[1] + alto * (3 - abs(g) * .3))], 1)
    for k in range(41):                                                          # o corpo e a cauda
        t = k / 40
        x = 16 + (0 if t < .55 else 3.4 * math.sin((t - .55) / .45 * math.pi * 1.35))
        c.bola(x, 6 + 24.4 * t, 3.1 if t < .55 else 3.1 * (1 - (t - .55) / .45) ** .85 + .6)
    c.bola(16, 5.4, 4.6, 4.6)                                                    # a cabeça
    c.ponto(13, 4, 1, 2)
    c.ponto(18, 4, 1, 2)
    for y in (11, 14.6, 18.2):                                                   # as manchas
        c.bola(16, y, 1.3, cor=0)
    return c


def axococo():
    """O axolote de frente: três brânquias de cada lado e o sorriso."""
    c = Carimbo()
    for s in (-1, 1):
        for graus, longe, x, y in ((38, 11.4, 6, 12), (72, 12, 8, 15.4), (106, 10.6, 8, 19)):
            c.forma(folha(16 + s * x, y, s * graus, longe, 2.3))
            a = math.radians(graus)
            for t in (.42, .66):                                                 # as franjas
                px, py = 16 + s * (x + math.sin(a) * longe * t), y - math.cos(a) * longe * t
                c.risco([(px - s * math.cos(a) * 2.6, py - math.sin(a) * 2.6), (px, py)], .8, 0)
    c.bola(16, 18.4, 12, 9.6, 0)
    c.bola(16, 18.4, 10.8, 8.4)
    c.ponto(9, 16, 2, 3)
    c.ponto(21, 16, 2, 3)
    c.risco([(10.4, 21.4), (13, 23.2), (16, 23.8), (19, 23.2), (21.6, 21.4)], 1.1, 0)
    c.ponto(14, 20, 1, 1)
    c.ponto(17, 20, 1, 1)
    return c


def donos():
    """O pedaço todo de uma pessoa só: a bandeira com a crista em cima do morro, e seis pedras embaixo."""
    c = Carimbo()
    c.bola(16, 34, 17.6, 14.6)                                                   # o morro
    c.ponto(0, 31, 32, 1, 0)
    for k in range(6):                                                           # as seis pedras
        c.bola(4.6 + k * 4.56, 27.8 - (1.1 if k in (1, 4) else 1.7 if k in (2, 3) else 0), 1.3, cor=0)
    c.risco([(8.4, 2), (8.4, 24)], 1.9)                                          # o mastro
    c.forma([(9.4, 2.6), (15, 1.8), (21, 3.6), (29.4, 2.2), (26.6, 8.6), (29.4, 15), (21, 16.4), (15, 14.6), (9.4, 15.4)])
    c.risco([(10.2, 2), (10.2, 16)], .9, 0)
    for x, y, r in ((15.2, 7.4, 1.5), (18.4, 5.8, 1.9), (21.6, 7.4, 1.5)):       # a crista
        c.bola(x, y, r, cor=0)
    c.forma([(13.8, 7.8), (23, 7.8), (22, 12.2), (14.8, 12.2)], 0)
    return c


TROFEUS = {"dono_vagalo": vagalo, "dono_espinhoco": espinhoco, "dono_taturico": taturico, "dono_morcegalo": morcegalo, "dono_salambrasa": salambrasa,
           "dono_axococo": axococo, "donos": donos}
