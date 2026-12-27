"""O troféu de "Sumiu o milho!": o saco com uma espiga pintada e o furo no fundo, por onde o grão foi embora."""
from gerar_estandarte import Carimbo


def trio():
    c = Carimbo()
    c.forma([(9.6, 8.6), (17.2, 8.6), (23.6, 13.6), (25.2, 20.4), (22.4, 25.6), (4.4, 25.6), (1.8, 20.4), (3.2, 13.6)])
    c.forma([(8, 2.6), (11, 4.4), (13.4, 2.2), (15.8, 4.4), (18.8, 2.6), (17, 7.8), (9.8, 7.8)])    # a boca amarrada
    c.risco([(8.8, 8.2), (18, 8.2)], 1.3, 0)
    c.risco([(13.4, 12.4), (13.4, 23)], 1.4, 0)                                                      # a espiga
    for y in (14.6, 17.6, 20.6):
        c.risco([(13.4, y + 1.4), (9.4, y - 1)], 1.6, 0), c.risco([(13.4, y + 1.4), (17.4, y - 1)], 1.6, 0)
    c.forma([(19.4, 26.4), (22.2, 21.6), (26.4, 24.4), (24, 27)], 0)                                 # o furo, e o que cai dele
    c.bola(24.4, 26.2, 1.5, 1.3), c.bola(27.8, 29.4, 1.6, 1.4), c.bola(22.4, 30, 1.6, 1.4), c.bola(30.4, 25.6, 1.3, 1.2)
    return c


TROFEUS = {"trio": trio}
