"""Os troféus da corrida da porteira: o relógio de quem baixou a própria marca e a bandeira de quem venceu a sombra de outra pessoa."""
import math

from gerar_estandarte import Carimbo


def relogio():
    c = Carimbo()
    c.forma([(13, 0.8), (19, 0.8), (19, 4), (13, 4)])                                   # a coroa de apertar
    c.forma([(14.7, 3.4), (17.3, 3.4), (17.3, 7), (14.7, 7)])
    c.risco([(25.6, 6.2), (28.2, 8.8)], 2.6)                                              # o botão do lado
    c.bola(16, 18.4, 12.6)
    c.bola(16, 18.4, 9.6, cor=0)
    for i in range(12):                                                                 # as marcas das horas
        a = i * math.pi / 6
        if i % 3 == 0:
            c.risco([(16 + 8.4 * math.sin(a), 18.4 - 8.4 * math.cos(a)), (16 + 10 * math.sin(a), 18.4 - 10 * math.cos(a))], 1.6)
    c.forma([(16, 18.4), (16, 11), (18.6, 11.4), (21, 13), (22.6, 15.6), (23, 18.4)])   # a fatia de tempo que sobrou
    c.bola(16, 18.4, 1.9)
    return c


def bandeira():
    c = Carimbo()
    c.risco([(5, 1.6), (5, 31)], 2.4)                                                   # o mastro
    c.bola(5, 2.2, 2)
    # o pano ao vento, em quadrados grandes, 4 por 3, com uma beirada em volta: cada coluna um pouco mais alta ou mais baixa
    onda = [0, 1.8, 1.6, -0.2, -0.8]
    x = [7.2 + 5.1 * i for i in range(5)]
    alto = lambda i, j: 5 + 5.6 * j + onda[i]
    c.forma([(x[i], alto(i, 0) - 2) for i in range(4)] + [(x[4] + 2, alto(4, 0) - 2), (x[4] + 2, alto(4, 3) + 2)] + [(x[i], alto(i, 3) + 2) for i in reversed(range(4))])
    for i in range(4):
        for j in range(3):
            if (i + j) % 2:
                c.forma([(x[i], alto(i, j)), (x[i + 1], alto(i + 1, j)), (x[i + 1], alto(i + 1, j + 1)), (x[i], alto(i, j + 1))], 0)
    return c


TROFEUS = {"corrida": relogio, "corrida_outro": bandeira}
