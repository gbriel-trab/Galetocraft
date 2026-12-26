"""O troféu do concurso de canto: a nota musical em cima do caixote, com o rastro de quem a segurou até o fim."""
from gerar_estandarte import Carimbo


def canto():
    c = Carimbo()
    c.bola(9.4, 17.4, 4.6, 3.6)                                                      # a cabeça da nota
    c.risco([(12.8, 17), (12.8, 3.4)], 2.4)                                          # a haste
    c.forma([(11.7, 2.2), (17.4, 5), (22.6, 5.4), (20.6, 9), (15.6, 9), (11.7, 6.8)])  # a bandeira ao vento
    for y, x in ((12, 18), (15.4, 17.2), (18.8, 16)):                                # o fôlego que não acaba
        c.risco([(x, y), (x + 3.4, y - 1.2), (x + 6.8, y), (x + 10.2, y - 1.2), (x + 13, y - 0.4)], 1.4)
    c.forma([(3.4, 23.6), (28.6, 23.6), (28.6, 26), (3.4, 26)])                      # o caixote
    c.forma([(5, 27.2), (27, 27.2), (26, 31.6), (6, 31.6)])
    c.risco([(12.2, 27.2), (12.6, 31.6)], 1.3, 0), c.risco([(19.8, 27.2), (19.4, 31.6)], 1.3, 0)
    return c


TROFEUS = {"canto": canto}
