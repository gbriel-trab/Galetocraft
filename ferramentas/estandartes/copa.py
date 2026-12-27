"""O troféu da Copa dos Espantalhos: uma taça com a cara e o chapéu do espantalho."""
from gerar_estandarte import Carimbo


def copa():
    c = Carimbo()
    c.bola(16, 6.4, 5.4, 5.4)                                                     # a copa do chapéu e a aba
    c.bola(16, 10, 12.4, 2.3)
    c.risco([(10.4, 7.2), (21.6, 7.2)], 1.3, 0)                                   # a fita
    c.forma([(7.4, 13.4), (24.6, 13.4), (22.8, 21.6), (18.6, 25), (13.4, 25), (9.2, 21.6)])
    c.risco([(8, 14.6), (3.6, 14.6), (3.2, 18.4), (5.4, 20.8), (9.6, 21)], 1.7)   # as alças
    c.risco([(24, 14.6), (28.4, 14.6), (28.8, 18.4), (26.6, 20.8), (22.4, 21)], 1.7)
    c.bola(12.6, 17, 1.4, cor=0), c.bola(19.4, 17, 1.4, cor=0)
    c.risco([(11.4, 19.8), (13.6, 22), (18.4, 22), (20.6, 19.8)], 1.3, 0)         # o sorriso
    c.forma([(14.2, 25), (17.8, 25), (17.8, 28), (14.2, 28)])
    c.forma([(10.4, 28), (21.6, 28), (23, 31.4), (9, 31.4)])
    return c


TROFEUS = {"copa": copa}
