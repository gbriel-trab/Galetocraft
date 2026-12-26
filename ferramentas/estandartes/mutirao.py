"""Os troféus de quem ajuda uma vila: a roda de corda do Mutirão, com o bicho ou a coisa de cada teimoso dentro, e a rede do galo que não dormia."""
import math

from gerar_estandarte import Carimbo


def corda():
    """A roda de corda trançada; dentro dela cabe um desenho de raio 10,5 em volta de (16, 16)."""
    c = Carimbo()
    c.bola(16, 16, 15.6), c.bola(16, 16, 12.4, cor=0)
    for k in range(14):
        a = k * math.tau / 14
        c.risco([(16 + 12 * math.cos(a), 16 + 12 * math.sin(a)), (16 + 16 * math.cos(a + .2), 16 + 16 * math.sin(a + .2))], 1, 0)
    return c


def mariposoco():
    """A mariposa pousada, de asas abertas."""
    c = corda()
    for s in (-1, 1):
        c.forma([(16 + s, 11.6), (16 + s * 5.4, 7.4), (16 + s * 10, 9.4), (16 + s * 9.4, 15), (16 + s * 4.4, 17.2), (16 + s, 17)])
        c.forma([(16 + s, 17.6), (16 + s * 6.4, 17.6), (16 + s * 8, 21.4), (16 + s * 4.8, 25), (16 + s * 1.6, 21.6)])
        c.bola(16 + s * 6.2, 12, 1.5, cor=0)                                                 # o olho da asa
        c.risco([(16 + s * .8, 9), (16 + s * 2.6, 5.8)], 1)
    c.risco([(16, 9.6), (16, 22.4)], 2.4)
    c.risco([(14.4, 10), (14.4, 21)], .9, 0), c.risco([(17.8, 10), (17.8, 21)], .9, 0)
    return c


def carangoco():
    """O caranguejo de pinças para cima."""
    c = corda()
    for s in (-1, 1):
        c.risco([(16 + s * 5, 18), (16 + s * 8.4, 15), (16 + s * 7.6, 12)], 1.6)               # o braço e a pinça
        c.bola(16 + s * 6.8, 9.8, 3.1, 3.4)
        c.forma([(16 + s * 6.6, 10.4), (16 + s * 4.6, 5.4), (16 + s * 7.6, 5.6)], 0)
        for y, longe, cai in ((18.6, 9.6, 1.4), (20.4, 9, 3), (21.8, 7, 3.6)):                # as patas
            c.risco([(16 + s * 4, y), (16 + s * longe, y + cai)], 1.2)
        c.risco([(16 + s * 2, 16), (16 + s * 2, 13)], 1.2)                                    # os olhos em pé
        c.bola(16 + s * 2, 12.6, 1.1)
    c.bola(16, 19, 6, 4.2)
    c.risco([(13.4, 20.6), (16, 21.4), (18.6, 20.6)], .9, 0)
    return c


def castoroco():
    """A cara do castor, com os dois dentões."""
    c = corda()
    for s in (-1, 1):
        c.bola(16 + s * 6.6, 8.4, 2.4), c.bola(16 + s * 6.6, 8.4, .9, cor=0)
    c.bola(16, 14.2, 8.8, 6.6)
    c.bola(11.6, 12.4, 1.2, 1.5, 0), c.bola(20.4, 12.4, 1.2, 1.5, 0)
    c.forma([(13.4, 13.6), (18.6, 13.6), (16, 16.4)], 0)
    c.forma([(11, 18), (21, 18), (21, 26), (11, 26)], 0)
    c.forma([(12, 19), (15.4, 19), (15.4, 24.4), (12.6, 24.4)]), c.forma([(16.8, 19), (20, 19), (19.4, 24.4), (16.8, 24.4)])
    return c


def quartzalo():
    """O cacho de cristais: três pontas, cada uma com uma face na sombra."""
    c = corda()
    for ponta, ombro, pe in (((7.6, 12.6), ((6.4, 16.6), (10.6, 15.4)), ((10.6, 25), (14.4, 25))), ((24.6, 11.6), ((21.6, 14.6), (25.8, 15.8)), ((17.8, 25), (21.6, 25))),
                             ((16, 4.8), ((12.4, 10), (19.6, 10)), ((12.8, 25), (19.2, 25)))):
        c.risco([ponta, ombro[1], pe[1], pe[0], ombro[0], ponta], 1.6, 0)
        c.forma([ponta, ombro[1], pe[1], pe[0], ombro[0]])
    c.risco([(16, 6), (17.4, 11), (17.4, 25)], 1, 0)
    c.risco([(8.4, 14.6), (12.4, 24)], .9, 0), c.risco([(23.6, 14), (19.6, 24)], .9, 0)
    c.risco([(9, 25.8), (23, 25.8)], 1.4)
    return c


def libeloco():
    """A libélula vista de cima."""
    c = corda()
    for s in (-1, 1):
        c.forma([(16 + s, 11.4), (16 + s * 5.6, 8.4), (16 + s * 10.4, 8.8), (16 + s * 10.2, 11), (16 + s * 5, 12.6)])
        c.forma([(16 + s, 13.6), (16 + s * 5, 13.8), (16 + s * 9.8, 16.4), (16 + s * 8.8, 18.4), (16 + s * 4.4, 16.8)])
        c.bola(16 + s * 1.9, 7.4, 1.8)
    c.bola(16, 11.8, 2.2, 3)
    c.risco([(16, 12), (16, 25.6)], 2)
    for y in (17, 20, 23):
        c.risco([(14, y), (18, y)], .9, 0)
    return c


def faiscoco():
    """O raio dentro da labareda."""
    c = corda()
    c.forma([(16.6, 4.6), (19.6, 8.4), (20.6, 11.2), (22.4, 9.4), (24.6, 14.6), (24, 20), (20.6, 24.6), (16, 26), (11.4, 24.6), (8, 20), (7.6, 14.8), (10.4, 11), (11.8, 13.4), (13.8, 9.4)])
    c.forma([(18.4, 10.6), (11.8, 18), (15.2, 18), (13.4, 24.2), (20.4, 16.2), (16.8, 16.2)], 0)
    return c


def insone():
    """Enfim, sono: o galo de olho fechado e touca de dormir, com o raio que o acordou bordado nela."""
    c = Carimbo()
    c.forma([(10.6, 22), (22.4, 19), (27, 32), (8, 32)])                                        # o pescoço
    for x in (13, 17.6, 22):
        c.risco([(x, 28.6), (x + .6, 32)], 1.3, 0)
    c.bola(15.8, 19.4, 7.4, 7)
    c.forma([(10, 16.4), (5.4, 17.6), (1.6, 23), (6, 22), (10, 23.6)])                          # o bico
    c.bola(8.4, 26.4, 3.6, 4.2, 0), c.bola(8.4, 26.6, 2.4, 3)                                   # a barbela
    c.risco([(11.6, 20), (13.6, 21.6), (17, 19.8)], 1.5, 0)                                     # o olho fechado
    c.forma([(7, 13), (10, 5), (17, .4), (24, 2.4), (30, 9), (31, 17), (26.6, 15), (24.4, 15.6)], 0)
    c.forma([(8.8, 11.4), (11.8, 5.2), (17, 1.4), (23.4, 3.4), (28.4, 9.4), (29.6, 16.4), (25.6, 12.6), (22.6, 11.4)])
    c.bola(28.4, 19.6, 3.8, cor=0), c.bola(28.4, 19.6, 2.8)                                     # a touca e o pompom
    c.risco([(6.4, 14.6), (15.6, 12), (24.6, 14.6)], 6, 0), c.risco([(7.4, 14.6), (15.6, 12.4), (23.6, 14.6)], 3)
    c.forma([(18.4, 2), (14.8, 6), (17, 6), (15.8, 9), (20.4, 5), (18.2, 5)], 0)                # o raio
    return c


TROFEUS = {f"mutirao_{f.__name__}": f for f in (mariposoco, carangoco, castoroco, quartzalo, libeloco, faiscoco)} | {"insone": insone}
