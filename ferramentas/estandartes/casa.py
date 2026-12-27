"""O troféu da casa que não estava ali ontem: uma cabana de telhado de cogumelo, de olhos abertos, em cima de dois pés de galo."""
from gerar_estandarte import Carimbo


def casa():
    c = Carimbo()
    c.forma([(8.4, 12), (23.6, 12), (22.6, 24.4), (9.4, 24.4)])                 # as paredes
    c.forma([(2.2, 13.4), (4.6, 7.6), (10.4, 3.2), (16, 2.2), (21.6, 3.2), (27.4, 7.6), (29.8, 13.4), (22, 12.2), (16, 11.6), (10, 12.2)], 0)
    c.forma([(3, 12.4), (5.4, 7.6), (10.8, 3.8), (16, 2.8), (21.2, 3.8), (26.6, 7.6), (29, 12.4), (22, 10.8), (16, 10.2), (10, 10.8)])  # o telhado
    for x, y, r in ((9.4, 8, 1.5), (16, 6, 1.9), (22.6, 8, 1.5)):
        c.bola(x, y, r, cor=0)
    c.forma([(24, 1.6), (27.2, 1.6), (27.2, 6.6), (24, 4.4)])                   # a chaminé
    for x in (12.4, 19.6):                                                       # os olhos: duas janelas
        c.bola(x, 15.4, 2.1, cor=0)
        c.ponto(round(x - .6), 15, 1, 1, 255)
    c.forma([(13.8, 24.4), (13.8, 19.8), (16, 17.8), (18.2, 19.8), (18.2, 24.4)], 0)  # a porta
    c.forma([(14.9, 24.4), (14.9, 20.4), (16, 19.4), (17.1, 20.4), (17.1, 24.4)])
    for x, k in ((11.6, -1), (20.4, 1)):                                         # os pés
        c.risco([(x, 24), (x, 28)], 1.6)
        for d in (-3, 0, 3):
            c.risco([(x, 27.6), (x + d, 30.4)], 1.3)
    return c


TROFEUS = {"casa": casa}
