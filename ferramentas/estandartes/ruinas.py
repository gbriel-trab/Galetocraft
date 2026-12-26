"""Os troféus das quatro ruínas: a pirâmide, o cogumelo do vitral, a âncora e a torre de vigia."""
from gerar_estandarte import Carimbo


def templo():
    c = Carimbo()
    c.bola(23.4, 8.6, 4.4), c.bola(23.4, 8.6, 2.6, cor=0), c.bola(23.4, 8.6, 1.6)        # o sol
    c.forma([(13, 6), (27.6, 27), (1.6, 27)], 0)
    c.forma([(13, 7.4), (26.4, 26.6), (2.6, 26.6)])
    for y in (12.4, 17.2, 22):                                                          # os degraus
        c.risco([(2, y), (28, y)], 1, 0)
    c.forma([(10.4, 26.6), (10.4, 20.6), (13, 18.6), (15.6, 20.6), (15.6, 26.6)], 0)
    c.forma([(11.8, 26.6), (11.8, 21.4), (13, 20.4), (14.2, 21.4), (14.2, 26.6)])
    c.risco([(2, 29.4), (30, 29.4)], 1.4)
    return c


def mansao():
    c = Carimbo()
    c.forma([(4, 30.6), (4, 12), (8.6, 4.8), (16, 1.6), (23.4, 4.8), (28, 12), (28, 30.6)])   # a janela em arco
    c.forma([(6, 28.8), (6, 12.6), (9.8, 6.6), (16, 3.8), (22.2, 6.6), (26, 12.6), (26, 28.8)], 0)
    c.forma([(7.8, 18.8), (8.4, 14.8), (11, 11.2), (16, 9.2), (21, 11.2), (23.6, 14.8), (24.2, 18.8)])   # o cogumelo
    for x, y, w in ((11, 13, 3), (17, 11, 2), (19, 16, 2)):                               # as pintas, nunca duas na mesma altura
        c.ponto(x, y, w, 2, 0)
    c.forma([(14.2, 20.4), (17.8, 20.4), (19, 28.8), (13, 28.8)])
    c.risco([(6, 28.6), (26, 28.6)], 1.2)
    return c


def navio():
    c = Carimbo()
    c.bola(16, 5, 3.6), c.bola(16, 5, 1.7, cor=0)                                        # a âncora
    c.risco([(16, 8), (16, 28.6)], 2.8)
    c.risco([(9.6, 11.4), (22.4, 11.4)], 2.4)
    c.risco([(4.6, 19), (5.8, 24), (9.8, 27.6), (16, 29.2), (22.2, 27.6), (26.2, 24), (27.4, 19)], 2.8)
    c.forma([(1.8, 21.2), (4.6, 15.4), (8.6, 20.6)]), c.forma([(30.2, 21.2), (27.4, 15.4), (23.4, 20.6)])
    c.risco([(13, 14.6), (19.4, 17), (12.8, 20), (19.2, 23)], 1.3, 0)                     # a corda enrolada
    return c


def torre():
    c = Carimbo()
    c.forma([(16, 1.6), (28.6, 9.6), (3.4, 9.6)])                                        # o telhado
    for x in (7, 14.8, 22.6):
        c.forma([(x, 9), (x + 2.4, 9), (x + 2.4, 15), (x, 15)])
    c.forma([(3.6, 14.4), (28.4, 14.4), (28.4, 18), (3.6, 18)])                            # a varanda
    for x in range(6, 28, 4):
        c.ponto(x, 15, 1, 2, 0)
    c.forma([(8.4, 18), (23.6, 18), (24.8, 30.4), (7.2, 30.4)])
    c.risco([(8.4, 19), (24, 29.6)], 1.1, 0), c.risco([(23.6, 19), (8, 29.6)], 1.1, 0)     # as travessas cruzadas
    c.forma([(13, 30.4), (13, 25), (16, 23), (19, 25), (19, 30.4)], 0)
    c.forma([(14.4, 30.4), (14.4, 25.8), (16, 24.6), (17.6, 25.8), (17.6, 30.4)])
    return c


TROFEUS = {"ruina_templo": templo, "ruina_mansao": mansao, "ruina_navio": navio, "ruina_torre": torre}
