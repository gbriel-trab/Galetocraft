"""O troféu da Lenda: a cabeça da serpente emplumada de perfil, com a coroa de penas aberta."""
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


TROFEUS = {"lenda": lenda}
