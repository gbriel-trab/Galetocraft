"""As fitas dos aprendizes: quem vence cinco vezes o aprendiz de uma vila ganha um desenho da terra dele. Povo novo põe o dele aqui."""
import math

from gerar_estandarte import Carimbo


def arco(x, y, rx, ry, de, ate, n=24):
    """Pontos de um arco, em graus: 0 = direita, 90 = cima."""
    return [(x + rx * math.cos(math.radians(de + (ate - de) * k / n)), y - ry * math.sin(math.radians(de + (ate - de) * k / n))) for k in range(n + 1)]


def estepe():
    """A tenda redonda, com o anel do alto, as cintas e a porta."""
    c = Carimbo()
    c.forma([(3, 16.4), (29, 16.4), (28, 28), (4, 28)])                          # a parede de feltro
    c.forma([(1.6, 16.8)] + arco(16, 17, 14.4, 10.6, 168, 12) + [(30.4, 16.8)])  # o telhado
    c.forma([(12.4, 5), (19.6, 5), (20.6, 8.4), (11.4, 8.4)])                    # o anel do alto
    c.risco([(10.6, 8.8), (21.4, 8.8)], 1.1, 0)
    c.risco([(1, 17), (31, 17)], 1.1, 0)
    for de, ate in (((13, 9.4), (6.4, 16.6)), ((19, 9.4), (25.6, 16.6))):        # as cordas
        c.risco([de, ate], 1, 0)
    for a in ((4, 21.6), (4, 25)):                                               # as cintas
        c.risco([a, (28, a[1])], .9, 0)
    c.forma([(11, 18), (21, 18), (21, 28), (11, 28)], 0)
    c.forma([(12.2, 19.2), (19.8, 19.2), (19.8, 28), (12.2, 28)])                # a porta de duas folhas
    c.risco([(16, 19.4), (16, 28)], .9, 0)
    c.bola(14.4, 23.8, .7, cor=0)
    c.bola(17.6, 23.8, .7, cor=0)
    return c


def nilo():
    """O barco de junco com a vela aberta, em cima da água."""
    c = Carimbo()
    c.forma([(1, 10.6), (4.6, 9.4)] + arco(16, 13.4, 11, 8.6, 188, 352) + [(27.4, 9.4), (31, 10.6)] + arco(16, 13.4, 14, 13.6, 350, 190))  # o casco, de pontas levantadas
    for x in (9.6, 22.4):                                                        # as amarras dos juncos
        c.risco([(x, 18), (x + (x - 16) * .16, 27)], .9, 0)
    c.risco([(16, 2), (16, 24)], 1.4)
    c.forma([(8.4, 3.6), (23.6, 3.6), (22, 16.4), (10, 16.4)])                   # a vela
    c.risco([(8, 6.2), (24, 6.2)], .9, 0)
    c.risco([(9, 9.8), (23, 9.8)], .9, 0)
    c.risco([(9.4, 13.4), (22.6, 13.4)], .9, 0)
    c.risco([(2 + k, 29.4 + .8 * math.sin(k * 1.15)) for k in range(29)], 1.3)   # a água
    return c


def edo():
    """O leque aberto, com o papel em dobras, a barra de cima e as varetas."""
    c = Carimbo()
    x, y = 16, 24
    def raio(graus, de, ate, largura, cor=255):
        a = math.radians(graus)
        c.risco([(x + de * math.cos(a), y - de * math.sin(a)), (x + ate * math.cos(a), y - ate * math.sin(a))], largura, cor)
    c.forma(arco(x, y, 15.2, 17, 168, 12) + arco(x, y, 7.6, 8.4, 12, 168))       # o papel
    for graus in (42, 66, 90, 114, 138):                                         # as dobras
        raio(graus, 8.6, 14.6, .9, 0)
    for graus in (14, 52, 90, 128, 166):                                         # as varetas
        raio(graus, 0, 8.6, 1.4)
    c.bola(x, y + .6, 2.4)
    c.bola(x, y + .6, .8, cor=0)
    return c


def amanha():
    """O broto na cúpula de vidro."""
    c = Carimbo()
    c.risco([(2.6, 25)] + arco(16, 14.4, 13.4, 13, 180, 0) + [(29.4, 25)], 1.4)  # o vidro
    c.forma([(1, 25.4), (31, 25.4), (29.4, 30.4), (2.6, 30.4)])                  # o pé
    c.risco([(5, 28), (27, 28)], .9, 0)
    c.risco([(16, 25), (16, 13.6)], 1.8)                                         # o talo
    c.forma([(16, 18.6), (13, 18.4), (9.4, 16), (7.6, 11.6), (12, 12.2), (15, 14.8)])       # a folha de cá, e a de lá
    c.forma([(16, 14.6), (16.8, 10.6), (19.6, 7.6), (24.4, 7), (23, 11.6), (19.8, 14.2)])
    c.risco([(13.6, 16.4), (10.6, 13.8)], .8, 0)
    c.risco([(18.6, 12), (21.6, 9.2)], .8, 0)
    return c


def kassena():
    """O celeiro de barro pintado: chapéu de palha, losangos na parede e pedras embaixo, para o rato não subir."""
    c = Carimbo()
    c.forma([(16, .6), (18, 3), (24, 8), (30.4, 13), (1.6, 13), (8, 8), (14, 3)])   # o chapéu de palha
    for x, fim in ((12.6, 7.6), (16, 9.4), (19.4, 24.4)):
        c.risco([(16 + (x - 16) * .5, 5), (fim if x != 16 else 16, 12)], 1.1, 0)
    c.forma([(6.4, 14.4), (25.6, 14.4), (27.4, 27), (4.6, 27)])                     # o corpo, mais largo embaixo
    for x in (9.6, 16, 22.4):                                                       # os losangos
        c.forma([(x, 15.6), (x + 2.9, 18.9), (x, 22.2), (x - 2.9, 18.9)], 0)
        c.forma([(x, 17.6), (x + 1.2, 18.9), (x, 20.2), (x - 1.2, 18.9)])
    c.risco([(5, 23.6), (27, 23.6)], .8, 0)
    for x in (7.4, 11.7, 16, 20.3, 24.6):                                           # os dentes
        c.forma([(x - 1.5, 27.2), (x, 24.8), (x + 1.5, 27.2)], 0)
    for x in (8.2, 16, 23.8):                                                       # as pedras
        c.bola(x, 29.6, 2.5, 1.7)
    return c


def andes():
    """A ponte de corda: duas torres de pedra e, entre elas, o tabuleiro que faz barriga, o corrimão e os laços."""
    c = Carimbo()
    for s in (-1, 1):
        x = lambda v: 16 + s * v
        c.forma([(x(16), 31.6), (x(15), 8), (x(9.4), 8), (x(8.4), 31.6)])              # a torre, mais larga no pé
        c.forma([(x(16), 8.4), (x(12.2), .6), (x(8.4), 8.4)])                          # a palha
        c.risco([(x(15), 9.6), (x(9), 9.6)], .9, 0)
        c.forma([(x(13), 12.4), (x(11.2), 12.4), (x(10.6), 18.6), (x(13.6), 18.6)], 0) # o portal em trapézio
        c.risco([(x(15), 23), (x(9), 23)], .8, 0), c.risco([(x(12), 23), (x(12), 27.4)], .8, 0), c.risco([(x(15), 27.4), (x(9), 27.4)], .8, 0)
    barriga = lambda y, funda: [(7.4 + 17.2 * t / 16, y + funda * (1 - (t / 8 - 1) ** 2)) for t in range(17)]
    c.risco(barriga(18.6, 7), 2.4)
    c.risco(barriga(9.8, 7), 1.3)
    for t in (5, 11):
        c.risco([barriga(9.8, 7)[t], barriga(18.6, 7)[t]], 1.1)
    return c


def fiorde():
    """A proa do barco de carga: a tábua que sobe do casco, enrola em caracol e fica de olho nas ondas."""
    c = Carimbo()
    c.forma([(0, 15.4), (8, 18.6), (14.4, 18.4), (18.4, 15), (20.4, 9.6), (25.6, 10.4), (24.8, 17), (21.4, 22.6), (16, 26.4), (0, 26.4)])   # o casco e o pescoço
    c.risco([(0, 19.6), (8, 22.2), (15.4, 21.4), (19.4, 18)], 1.3, 0)               # a emenda das tábuas
    volta = [(16.8 + (7 - 5.5 * t / 34) * math.cos(math.radians(-10 + 15.6 * t)), 8.6 - (7 - 5.5 * t / 34) * math.sin(math.radians(-10 + 15.6 * t))) for t in range(35)]
    c.risco(volta, 2.5)                                                             # o caracol
    c.risco([(x, 29.6 + 1.1 * math.sin(x * math.pi / 4)) for x in range(0, 33)], 2.1)                    # a onda
    return c


def samoa():
    """A vela em bico da canoa dupla: duas varas que nascem juntas, a beira solta cavada e os dois cascos embaixo."""
    c = Carimbo()
    c.forma([(7, 22.6), (8.6, 14), (12.4, 6.6), (19.4, .4), (20.6, 6), (23.6, 10), (30.6, 12.6), (24.4, 17), (15.6, 21)])        # a esteira
    for x, y in ((18.4, 6.4), (24, 12.6)):                                          # as costuras das tiras
        c.risco([(9.6, 20.6), (x, y)], 1, 0)
    c.forma([(.6, 23.4), (4.6, 24.4), (27.4, 24.4), (31.4, 23.4), (28, 27.4), (4, 27.4)])   # um casco e, adiante, a beira do outro
    c.risco([(3.4, 29.2), (28.6, 29.2)], 1.3)
    c.risco([(8, 31.4), (24, 31.4)], 1)
    return c


def vietna():
    """A lanterna de seda: o bojo de gomos entre dois aros, a argola em cima e a borla embaixo."""
    c = Carimbo()
    c.risco([(16, .2), (16, 3.4)], 1.4)                                             # o fio
    c.forma([(11.6, 3), (20.4, 3), (20.4, 5.2), (11.6, 5.2)])                       # o aro de cima
    c.forma([(12, 6.2), (20, 6.2), (25.4, 9), (28.2, 13), (28.2, 15.6), (25.4, 19.4), (20, 22), (12, 22), (6.6, 19.4), (3.8, 15.6), (3.8, 13), (6.6, 9)])
    for k in (-1, 1):                                                               # as varetas
        c.risco([(16 + 2 * k, 6), (16 + 4.4 * k, 10), (16 + 4.8 * k, 14.2), (16 + 4.4 * k, 18), (16 + 2 * k, 22.2)], 1, 0)
    c.forma([(11.6, 23), (20.4, 23), (20.4, 25), (11.6, 25)])                       # o aro de baixo
    for x, y in ((13.2, 29.6), (16, 31.8), (18.8, 29.6)):
        c.risco([(x, 25), (x, y)], 1.3)
    return c


def persia():
    """A galinha do tapete: feita de pontos quadrados, com a crista, a asa em riscas de tear e a cauda em três dentes."""
    c = Carimbo()
    q = 2.0                                                                         # o tamanho de cada ponto do tecido
    des = ["..x.x..........", "..xxxx.......x.", "..xxxx....x..xx", "xxx.xx....xx.xx", ".xxxxx...xxxxxx", "..xxxxx.xxxxxxx", "..xxxxxxxxxxxx.",
           "..xxxxx....xxx.", "..xxxxxxxxxxx..", "...xxxxx..xxx..", "....xxxxxxxx...", ".....xxxxxx....", "......x..x.....", ".....xx.xx....."]
    for j, l in enumerate(des):
        for i, ch in enumerate(l):
            if ch == "x":
                x, y = 1 + i * q, 2 + j * q
                c.forma([(x, y), (x + q + .1, y), (x + q + .1, y + q + .1), (x, y + q + .1)])
    return c


def maia():
    """A abelha sem ferrão vista de cima: olhos grandes dos lados da cabeça, quatro asas finas abertas e a barriga redonda, listrada e sem ponta."""
    c = Carimbo()
    for s in (-1, 1):
        x = lambda v: 16 + s * v
        c.forma([(x(3), 11.4), (x(7), 8), (x(11.6), 6), (x(14), 6.4), (x(14.6), 8.6), (x(12.6), 11.4), (x(8), 13.8), (x(3), 14.4)])      # as asas de cima
        c.forma([(x(3), 16), (x(8), 16.6), (x(11.4), 18.4), (x(11.6), 20.6), (x(9.4), 21.6), (x(6), 20.2), (x(3), 17.6)])                 # as de baixo
        c.risco([(x(2), 4), (x(3.4), 2), (x(5.4), 1.8)], .9)                                            # a antena
    c.bola(16, 7, 5.2, 3.3), c.bola(16, 13, 3.8, 4), c.bola(16, 23.4, 5.2, 7)
    for s in (-1, 1):
        c.ponto(16 + s * 3 - (1 if s < 0 else 1), 6, 2, 2)                                                                    # os olhos
        c.risco([(16 + s * 5.4, 12.4), (16 + s * 11.6, 8.6)], .7, 0)
    c.risco([(13.4, 16.8), (18.6, 16.8)], .9, 0)                      # a cintura
    for y, l in ((20.6, 5), (24, 5.4), (27.2, 4.2)):                                                          # as listras
        c.risco([(16 - l, y), (16 + l, y)], 1.2, 0)
    return c


TROFEUS = {"povo_estepe": estepe, "povo_nilo": nilo, "povo_edo": edo, "povo_amanha": amanha, "povo_kassena": kassena, "povo_andes": andes, "povo_fiorde": fiorde, "povo_samoa": samoa, "povo_vietna": vietna, "povo_persia": persia, "povo_maia": maia}
