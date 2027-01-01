"""Os troféus das Lendas: a serpente emplumada de perfil, com a coroa de penas aberta, e a bocarra do Nidhárok de frente."""
import math

from gerar_estandarte import Carimbo


def lenda():
    c = Carimbo()
    x0, y0 = 14.5, 19
    for graus, longe in ((-16, 16.6), (15, 18), (46, 17.4), (77, 16), (108, 14.4)):  # as penas da coroa, uma folha comprida cada
        a = math.radians(graus)
        dx, dy = math.sin(a), -math.cos(a)
        beira = [(k / 10, 2.5 * math.sin(math.pi * min(1, .12 + k / 10 * .88)) ** .6) for k in range(11)]
        um = [(x0 + dx * (6 + (longe - 6) * t) - dy * w, y0 + dy * (6 + (longe - 6) * t) + dx * w) for t, w in beira]
        outro = [(x0 + dx * (6 + (longe - 6) * t) + dy * w, y0 + dy * (6 + (longe - 6) * t) - dx * w) for t, w in beira]
        c.forma(um + outro[::-1])
        c.risco([(x0 + dx * 9, y0 + dy * 9), (x0 + dx * (longe - 4), y0 + dy * (longe - 4))], .9, 0)
    c.bola(14, 19.4, 8.2, 7, 0)
    c.bola(14, 19.4, 7, 5.8)                                       # a cabeça
    c.forma([(10, 14.4), (1.2, 19), (1.8, 22), (10, 24)])          # o focinho
    c.risco([(1.4, 21.6), (7.6, 21.2), (12, 22.4)], 1.1, 0)        # a boca
    c.forma([(3.4, 23), (10, 22.8), (13, 26.4), (6.4, 26)])
    c.forma([(12, 24), (21, 21), (24, 31.4), (11, 31.4), (13, 28)])  # o pescoço
    c.risco([(14.4, 27.4), (17.6, 28.8), (21.4, 27)], 1, 0)        # as escamas dele
    c.bola(12.6, 17.8, 1.9, cor=0)
    c.ponto(12, 17, 1, 1, 255)
    c.ponto(4, 19, 1, 1)
    return c


def abismo():
    c = Carimbo()
    for s in (-1, 1):
        x = lambda v, s=s: 16 + s * v
        c.forma([(x(4), 12), (x(9.5), 9.6), (x(12.4), 4.4), (x(10.6), 0.6), (x(15.6), 4), (x(15.4), 10.6), (x(11.4), 15.6), (x(6.4), 17)])  # os chifres
        c.forma([(x(1), 10.6), (x(1.6), 3), (x(4.4), 7.4), (x(5), 12)])                       # a crista
        c.forma([(x(0), 9.6), (x(6), 11.4), (x(8.6), 16), (x(7), 20.4), (x(0), 21.4)])         # a testa e o focinho
        c.forma([(x(8.8), 17.6), (x(10.8), 20), (x(8.6), 27.4), (x(4), 31.2), (x(0), 31.2), (x(0), 28.4), (x(3.6), 27.6), (x(6.6), 24), (x(7), 20.6)])  # o queixo
        c.forma([(x(2.2), 15.4), (x(6.6), 13.4), (x(5.6), 16.6)], 0)                           # o olho
        c.risco([(x(1.2), 18.4), (x(1.8), 18.4)], .9, 0)
        for meio, desce in ((1.9, 25), (5, 25.8)):                                             # os dentes de cima
            c.forma([(x(meio - 1.3), 20), (x(meio + 1.3), 20), (x(meio), desce)])
        c.forma([(x(2.2), 29), (x(4.8), 28), (x(3.3), 24.4)])                                  # e os de baixo
    return c


TROFEUS = {"lenda": lenda, "abismo": abismo}
