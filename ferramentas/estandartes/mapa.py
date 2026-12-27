"""Os troféus do mapa rasgado: os oito desenhos de mapa antigo que estavam enrolados nos baús."""
import math

from gerar_estandarte import Carimbo


def montanha():
    c = Carimbo()
    c.forma([(22.5, 12), (31, 26), (14, 26)])                                             # o monte de trás
    c.risco([(20.6, 11), (27.4, 25.4)], 1.5, 0)
    c.forma([(13, 3), (14.6, 3), (27, 26), (0.6, 26)])                                    # o monte grande, de pico nevado
    c.risco([(7.4, 14.6), (10, 12.4), (11.8, 15), (13.8, 12), (16, 15.2), (17.8, 12.6), (20.6, 15)], 1.6, 0)
    c.risco([(2, 29.4), (9, 28.4), (16, 29.8), (23, 28.4), (30, 29.4)], 1.7)                 # a névoa no pé
    return c


def rosa():
    c = Carimbo()
    ponto = lambda a, r: (16 + r * math.sin(a), 16 - r * math.cos(a))
    for i in (1, 3, 5, 7, 0, 2, 4, 6):                                                  # oito pontas: as quatro do meio por trás das quatro compridas
        a, fora, dentro = i * math.pi / 4, (15.6 if i % 2 == 0 else 13.2), (5.6 if i % 2 == 0 else 6.4)
        c.forma([ponto(a - math.pi / 6, dentro), ponto(a, fora), ponto(a + math.pi / 6, dentro), (16, 16)])
        if i % 2 == 0:                                                                  # um lado de cada ponta comprida fica na sombra
            c.forma([ponto(a + 0.05, 5.2), ponto(a + 0.04, 13.4), ponto(a + math.pi / 7.4, 5.6)], 0)
    c.bola(16, 16, 3.4, cor=0)
    c.bola(16, 16, 1.7)
    return c


def sol():
    c = Carimbo()
    for i in range(16):                                                                 # raios compridos e curtos
        a, fora = i * math.pi / 8, (15.2 if i % 2 == 0 else 12)
        c.forma([(16 + 8 * math.sin(a - 0.17), 16 - 8 * math.cos(a - 0.17)), (16 + fora * math.sin(a), 16 - fora * math.cos(a)), (16 + 8 * math.sin(a + 0.17), 16 - 8 * math.cos(a + 0.17))])
    c.bola(16, 16, 8.6, cor=0)
    c.bola(16, 16, 7)
    c.risco([(16 + 1.2 * k * math.sin(k * 1.35), 16 - 1.2 * k * math.cos(k * 1.35)) for k in [q / 6 for q in range(2, 24)]], 1.3, 0)      # um caracol
    return c


def farol():
    c = Carimbo()
    c.forma([(12.6, 9.6), (19.4, 9.6), (21.6, 27), (10.4, 27)])                           # a torre, com duas faixas
    c.forma([(12, 13.4), (20, 13.4), (20.4, 16.4), (11.6, 16.4)], 0)
    c.forma([(11.2, 20), (20.8, 20), (21.2, 23), (10.8, 23)], 0)
    c.forma([(10.8, 8.4), (21.2, 8.4), (21.2, 10.4), (10.8, 10.4)])
    c.forma([(13.4, 4.4), (18.6, 4.4), (18.6, 8), (13.4, 8)])
    c.forma([(12, 4.6), (16, 0.8), (20, 4.6)])
    c.bola(16, 6.4, 1.2, cor=0)
    for v in (-1, 1):                                                                   # a luz, para os dois lados
        c.forma([(16 + v * 5, 5.8), (16 + v * 15.4, 1.4), (16 + v * 15.4, 5)])
        c.forma([(16 + v * 5, 6.8), (16 + v * 15.4, 7.4), (16 + v * 15.4, 11)])
    c.forma([(4, 31), (6.4, 27.6), (11, 26), (21, 26), (25.6, 27.6), (28, 31)])           # a pedra
    return c


def navio():
    c = Carimbo()
    c.forma([(1.4, 20.6), (5.4, 22), (26, 22), (30.8, 18.6), (28.6, 24.4), (25, 27.4), (7, 27.4), (3.4, 25)])    # o casco
    c.risco([(5, 24.6), (27, 24.6)], 1.1, 0)
    for x, topo in ((10.4, 3.4), (20, 1.2)):
        c.risco([(x, topo), (x, 22)], 1.4)
        c.forma([(x, topo), (x + 5, topo + 1.4), (x, topo + 2.8)])                         # a flâmula
    for x, y, l, a in ((10.4, 7, 4, 5), (10.4, 13.4, 5, 6), (20, 5, 4, 5.6), (20, 12, 5.4, 7.4)):      # as velas cheias de vento
        c.forma([(x - l, y), (x + l, y), (x + l + 1.4, y + a / 2), (x + l, y + a), (x - l, y + a), (x - l + 1.4, y + a / 2)])
    c.risco([(2, 30.4), (6, 29.2), (10, 30.4), (14, 29.2), (18, 30.4), (22, 29.2), (26, 30.4), (30, 29.2)], 1.5)
    return c


def luneta():
    c = Carimbo()
    a = math.radians(-35)
    ex, ey = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    p = lambda u, v: (15.6 + u * ex[0] + v * ey[0], 13.6 + u * ex[1] + v * ey[1])
    for de, ate, alto in ((-15.4, -6, 2.6), (-6, 4, 3.8), (4, 14.6, 5.2)):                 # três canudos, um dentro do outro
        c.forma([p(de, -alto), p(ate, -alto), p(ate, alto), p(de, alto)])
    for u, alto in ((-6, 4), (4, 5.4), (11.4, 5.4)):
        c.risco([p(u, -alto), p(u, alto)], 1.5, 0)
    c.risco([(15, 17), (8.6, 30.6)], 2)                                                  # o pé de três pernas
    c.risco([(16.4, 17), (16.4, 30.6)], 2)
    c.risco([(17.8, 17), (24.4, 30.6)], 2)
    return c


def ilha():
    c = Carimbo()
    c.forma([(3, 26), (7, 22.4), (13, 20.4), (19, 20.4), (25, 22.4), (29, 26)])           # a areia
    tronco = [(17.4, 21), (17, 16.6), (15.8, 12.6), (14, 9)]
    c.risco(tronco, 2.4)
    for pontas in (((9.6, 5.2), (4, 6.6), (1.6, 11)), ((11, 2.4), (6.6, 1), (2.8, 2)), ((16.4, 3), (21, 0.8), (25.4, 1.8)), ((19, 5.8), (24.4, 6.4), (27.6, 10.4)), ((11.4, 11), (9, 14), (8.6, 17.4))):
        c.risco([(14, 8.4), *pontas], 2.5)                                                # as folhas da palmeira
    c.bola(12.6, 10.4, 1.4), c.bola(15.8, 10.8, 1.4)
    c.risco([(2, 29.6), (6, 28.4), (10, 29.6), (14, 28.4), (18, 29.6), (22, 28.4), (26, 29.6), (30, 28.4)], 1.6)
    return c


def serpente():
    c = Carimbo()
    pescoco = [(8.4, 24), (10.2, 19), (9.6, 13.6), (7.4, 10), (7.6, 6.6)]
    c.risco(pescoco, 4)
    c.forma([(1.2, 8.2), (4, 4.4), (8, 2.6), (11, 4.4), (11, 8), (8, 9.8), (4.6, 9), (1.8, 10.4)])      # a cabeça, com a boca entreaberta
    c.ponto(6, 5, 2, 2)
    for x, y in ((10.4, 2.2), (12.6, 7), (13, 12)):                                       # a crista das costas
        c.forma([(x - 0.4, y), (x + 3, y - 0.4), (x + 0.4, y + 3)])
    for x, r in ((17.6, 5.2), (26, 3.8)):                                                 # as costas que saem da água
        c.bola(x, 24.4, r, r * 1.5)
        c.bola(x, 25.2, r - 3.2 if r > 4 else 0.8, (r - 3.2) * 1.7 if r > 4 else 1.2, cor=0)
    c.forma([(0, 24.6), (32, 24.6), (32, 32), (0, 32)], 0)
    c.risco([(1, 27), (5, 25.6), (9, 27), (13, 25.6), (17, 27), (21, 25.6), (25, 27), (29, 25.6), (31, 26.4)], 1.6)
    c.risco([(5, 30.4), (9, 29.2), (13, 30.4), (17, 29.2), (21, 30.4), (25, 29.2), (28, 30)], 1.5)
    return c


TROFEUS = {"mapa_montanha": montanha, "mapa_rosa": rosa, "mapa_sol": sol, "mapa_farol": farol, "mapa_navio": navio, "mapa_luneta": luneta, "mapa_ilha": ilha, "mapa_serpente": serpente}
