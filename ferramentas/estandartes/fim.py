"""O troféu do velho do Fim: ele de costas, com o manto de retalhos, e as estrelas que ele olha."""
from gerar_estandarte import Carimbo


def fim():
    c = Carimbo()
    c.bola(11, 12.6, 4, 4.2)
    c.forma([(6.4, 17), (15.6, 17), (22, 31.4), (.4, 31.4)])
    c.risco([(4, 17), (18, 17)], 1.3, 0)                                          # a gola separa a cabeça do manto
    c.risco([(0, 24), (24, 24)], 1.3, 0)                                          # as costuras: os panos não se alinham
    c.risco([(11, 17), (11, 24)], 1.3, 0)
    c.risco([(7.4, 24), (6.8, 32)], 1.3, 0), c.risco([(15, 24), (16, 32)], 1.3, 0)
    c.bola(7.8, 20.8, 1.1, cor=0)                                                 # cada pano com o desenho dele: pingo, risca, bico
    c.risco([(13, 22.8), (15.4, 18.4)], 1.1, 0)
    c.risco([(2.4, 29.6), (3.6, 27), (4.8, 29.6)], 1.1, 0)
    c.risco([(8.6, 27.8), (14, 27.8)], 1.1, 0)
    c.bola(18.6, 28, 1.1, cor=0)
    for x, y, r in ((18.4, 5, 1.7), (24.2, 2.6, 1.3), (29.2, 7, 2), (24.6, 12.6, 1.5)):
        c.bola(x, y, r)
    return c


TROFEUS = {"fim": fim}
