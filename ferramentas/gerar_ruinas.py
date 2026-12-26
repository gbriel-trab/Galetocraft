#!/usr/bin/env python3
"""
Os quatro quadros da porta das ruínas (textures/gui/ruina/<id>.png, 302×92): o templo do deserto no pôr do sol, o casarão da mata escura, o
navio encalhado na praia e a torre de vigia de madeira. Os dois lados ficam livres: é lá que o jogo põe quem mora ali.

E a tigela vazia das comidas que ainda cabem na visita (textures/gui/sprites/ruina/tigela.png).

Uso: python3 ferramentas/gerar_ruinas.py [--ver FOLHA.png]
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

import gerar_casa as casa
import gerar_lojas as loja

L, A = casa.L, casa.A = 302, 92
RAIZ = Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/ruina"
tom = loja.tom


def novo():
    return loja.Tela(L, A, "#000000")


def morro(t, base, cor, altos, semente, claro=0.18):
    """Uma linha de morros ou dunas, com a borda de cima mais clara. altos: [(x, quanto sobe, largura)…]."""
    r = random.Random(semente)
    for x in range(L):
        y = base - max(h * math.exp(-((x - cx) / w) ** 2) for cx, h, w in altos)
        y = round(y)
        t.ret(x, y, 1, A - y, cor)
        t.ponto(x, y, tom(cor, claro))
        if r.random() < 0.3:
            t.ponto(x, y + 1, tom(cor, claro * 0.6))


def chao(t, y, cor, semente, mancha=0.1, n=420):
    t.ret(0, y, L, A - y, cor)
    r = random.Random(semente)
    t.ret(0, y, L, 1, tom(cor, 0.22))
    for _ in range(n):
        x, yy = r.randrange(L), r.randrange(y + 1, A)
        t.ret(x, yy, r.randint(1, 4), 1, tom(cor, r.uniform(-mancha, mancha)))
    for k in range(4):                                                      # mais escuro na beira de baixo
        t.ret(0, A - 1 - k, L, 1, tom(cor, -0.24 + 0.05 * k))


def blocos(t, x, y, w, h, cor, semente, lado=5, alto=4, junta=0.2):
    """Parede de pedra em fiadas, com a luz vindo da direita."""
    r = random.Random(semente)
    t.ret(x, y, w, h, cor)
    for j in range(0, h, alto):
        for i in range(-(j // alto % 2) * (lado // 2), w, lado):
            a, b = max(0, i), min(w, i + lado)
            if b > a:
                t.ret(x + a, y + j, b - a, min(alto, h - j), tom(cor, r.uniform(-0.09, 0.09)))
                if i > 0:
                    t.ret(x + i, y + j, 1, min(alto, h - j), tom(cor, -junta))
        t.ret(x, y + j, w, 1, tom(cor, -junta * 0.7))
    t.ret(x + w - 1, y, 1, h, tom(cor, 0.2)), t.ret(x, y, 1, h, tom(cor, -0.24))


def tufo(t, x, y, cor, n=5, h=5, semente=1):
    r = random.Random(semente + x)
    for i in range(n):
        t.linha([(x + i, y), (x + i + r.choice((-1, 0, 1)), y - r.randint(2, h))], tom(cor, r.uniform(-0.2, 0.25)))


# ---------------------------------------------------------------- templo do deserto

def templo():
    t, r = novo(), random.Random(5)
    casa.ceu(t, "#5B4A86", "#F7B25E", 74)
    for y in range(66):                                                     # o sol grande atrás da pirâmide, com o clarão em volta
        for x in range(150, 260):
            d = math.hypot(x - 204, y - 38)
            if d < 50:
                t.ponto(x, y, "#FFC56E", 150 - 36 * (int(d - 15) // 9) if d > 15 else 255)
    t.oval(189, 23, 219, 53, "#FFEDB4")
    for x, y, w in ((22, 14, 46), (60, 19, 30), (232, 12, 52), (120, 8, 28), (262, 22, 30)):   # nuvens compridas
        t.ret(x, y, w, 2, "#E88C78"), t.ret(x + 5, y - 1, w - 14, 1, "#F6B08A")
    morro(t, 66, "#C98654", [(20, 16, 40), (96, 7, 34), (190, 9, 50), (280, 20, 46)], 3)
    morro(t, 71, "#D9A05E", [(0, 9, 44), (140, 4, 60), (246, 9, 36)], 4)
    # a pirâmide em degraus
    pedra = "#E2BE7C"
    for i in range(12):
        w, y = 104 - i * 8, 70 - i * 4
        x = 151 - w // 2
        t.ret(x, y, w, 4, tom(pedra, -0.10 if i % 2 else -0.02))
        t.ret(x, y, w, 1, tom(pedra, 0.2)), t.ret(x + w - 5, y, 5, 4, tom(pedra, 0.22)), t.ret(x, y, 6, 4, tom(pedra, -0.26))
        for q in range(x + 8, x + w - 6, 9):
            t.ponto(q + (i % 2) * 4, y + 2, tom(pedra, -0.25))
    # as duas torres da frente e o portal, com o desenho de barro
    for x in (90, 194):
        blocos(t, x, 36, 18, 38, pedra, 30 + x, 6, 4)
        t.ret(x - 1, 34, 20, 3, tom(pedra, 0.12)), t.ret(x - 1, 34, 20, 1, tom(pedra, 0.3))
        for q in (x, x + 7, x + 14):
            t.ret(q, 31, 4, 3, tom(pedra, 0.06))
        t.desenho(x + 5, 43, ["...o...", "..o.o..", ".o.a.o.", "o.aaa.o", ".o.a.o.", "..o.o..", "...o..."], {"o": "#C8642E", "a": "#3E7E96"})
        t.ret(x + 7, 56, 4, 8, "#4A3226"), t.ret(x + 7, 56, 4, 1, tom(pedra, -0.35))
    blocos(t, 129, 44, 44, 30, tom(pedra, 0.04), 77, 7, 5)
    t.ret(127, 42, 48, 3, tom(pedra, 0.2)), t.ret(127, 44, 48, 1, tom(pedra, -0.25))
    for q in range(131, 172, 6):
        t.desenho(q, 46, [".o.", "oao", ".o."], {"o": "#C8642E", "a": "#F2D9A0"})
    t.ret(144, 54, 14, 20, "#2E2030"), t.ret(145, 53, 12, 1, "#2E2030"), t.ret(147, 58, 8, 16, "#1C1424")
    t.ret(142, 54, 2, 20, tom(pedra, -0.18)), t.ret(158, 54, 2, 20, tom(pedra, 0.22))
    for x in (140, 161):                                                    # duas tochas acesas
        t.ret(x, 60, 1, 5, "#5A3A22"), t.oval(x - 1, 56, x + 1, 60, "#FFD25A"), t.ponto(x, 57, "#FFF6D0")
    chao(t, 73, "#E3BC78", 9)
    t.poli([(144, 74), (158, 74), (176, 92), (126, 92)], tom("#E3BC78", 0.1))     # o caminho até a porta
    for y in range(76, 92, 4):
        t.ret(150 - (y - 70), y, 2 * (y - 70), 1, tom("#E3BC78", -0.1))
    for x, h in ((30, 17), (276, 21)):                                      # cactos longe
        t.ret(x, 74 - h, 4, h, "#4E7F46"), t.ret(x, 74 - h, 1, h, "#6FA45C"), t.ret(x - 4, 74 - h + 6, 4, 2, "#4E7F46"), t.ret(x - 4, 74 - h + 2, 2, 5, "#4E7F46")
        t.ret(x + 4, 74 - h + 9, 4, 2, "#3F6B3A"), t.ret(x + 6, 74 - h + 5, 2, 5, "#4E7F46")
    for x in (8, 108, 214, 292):
        tufo(t, x, 80, "#8A5A32", 5, 6)
    for _ in range(14):                                                     # caquinhos de barro na areia
        t.ret(r.randrange(L), r.randrange(80, 90), 2, 1, r.choice(("#C8642E", "#A8573A", "#3E7E96")))
    return t.im


# ---------------------------------------------------------------- casarão da mata escura

def mansao():
    t, r = novo(), random.Random(11)
    casa.ceu(t, "#141B38", "#3C4F72", 74)
    casa.estrelas(t, r, 46, 40)
    casa.luar(t, 236, 17, 9)
    for x in range(-6, L, 15):                                              # a mata de trás
        casa.tronco(t, r, x + r.randrange(6), 4, 34, 74, "#1E2430")
    casa.copa(t, r, 0, 26, L - 1, 18, "#1F3A34")
    # o casarão: alicerce de pedra, paredes de tábua clara com esteio escuro, telhados íngremes
    for x, w, y, h in ((92, 118, 40, 34), (118, 66, 24, 50)):
        t.ret(x, y, w, h, "#6B5138")
        for q in range(x, x + w, 3):
            t.ret(q, y, 1, h, tom("#6B5138", r.uniform(-0.12, 0.08)))
        for q in range(x, x + w + 1, 13):
            t.ret(q, y, 2, h, "#3A271A"), t.ret(q, y, 1, h, "#523824")
        t.ret(x, y + h - 9, w, 9, "#5E6068")
        blocos(t, x, y + h - 9, w, 9, "#666A72", 40 + x, 6, 3)
    def telhado(x0, x1, y, alto, cor="#4A3324"):
        for j in range(alto):
            k = j / alto
            a, b = round(x0 + (x1 - x0) * 0.5 * k * 0.8), round(x1 - (x1 - x0) * 0.5 * k * 0.8)
            t.ret(a, y - j, b - a, 1, tom(cor, 0.16 if j % 4 == 0 else -0.06 + 0.1 * k))
            t.ponto(a, y - j, tom(cor, -0.4)), t.ponto(b - 1, y - j, tom(cor, 0.3))
    telhado(86, 130, 41, 15), telhado(172, 216, 41, 15), telhado(110, 192, 25, 19)
    t.ret(180, 6, 6, 15, "#666A72"), t.ret(179, 5, 8, 2, "#7E828A")          # chaminé com fumaça
    for i, (x, y) in enumerate(((184, 2), (187, 0))):
        t.oval(x - 2, y - 2, x + 3, y + 2, "#8A94A8")
    for x, y in ((100, 48), (113, 48), (186, 48), (199, 48), (128, 32), (142, 32), (156, 32), (170, 32), (128, 48), (170, 48)):
        t.ret(x, y, 7, 9, "#2A1B12"), t.ret(x + 1, y + 1, 5, 7, "#F6C65A"), t.ret(x + 3, y + 1, 1, 7, "#8A5A2C"), t.ret(x + 1, y + 4, 5, 1, "#8A5A2C"), t.ponto(x + 1, y + 1, "#FFF1B8")
    t.ret(143, 52, 16, 22, "#2A1B12"), t.ret(145, 54, 12, 20, "#5A3A22"), t.ret(150, 54, 2, 20, "#2A1B12")     # a porta dupla
    t.ponto(149, 64, "#E0B04A"), t.ponto(152, 64, "#E0B04A"), t.ret(141, 50, 20, 2, "#7E828A")
    for x in (138, 163):
        t.oval(x - 3, 55, x + 3, 61, "#8A6A3A"), t.ret(x - 1, 56, 3, 5, "#FFD978")
    chao(t, 73, "#2F4A34", 12)
    t.poli([(144, 74), (158, 74), (172, 92), (130, 92)], "#5E6068")
    for y in range(76, 92, 4):
        t.ret(151 - (y - 66) // 2 - 2, y, (y - 66) + 4, 1, "#4A4C54")
    for x, h, raio, cor, p in ((18, 40, 17, "#8E2F2A", ((-9, -6), (-2, -12), (5, -6), (10, -4))), (286, 34, 15, "#8A6440", ()), (82, 15, 7, "#8E2F2A", ((-3, -3), (2, -5))),
                               (224, 13, 6, "#7A4F96", ((-2, -3), (2, -2)))):
        casa.cogumelo(t, x, 76, h, raio, cor, p)
    casa.tronco(t, r, 40, 9, 0, 78, "#2C221E"), casa.tronco(t, r, 256, 10, 0, 78, "#2C221E")
    casa.copa(t, r, 0, -3, 96, 14, "#264A3A"), casa.copa(t, r, 212, -3, 89, 15, "#264A3A")
    casa.vagalumes(t, r, 16, 44, 84)
    for x in (6, 68, 104, 196, 236, 292):
        tufo(t, x, 80, "#4E7A4A", 5, 5)
    return t.im


# ---------------------------------------------------------------- navio encalhado

def navio():
    t, r = novo(), random.Random(21)
    casa.ceu(t, "#5FA6D8", "#DDF0EE", 50)
    for x, y, w in ((34, 12, 36), (96, 7, 22), (214, 13, 40), (258, 20, 26)):
        t.oval(x, y, x + w, y + 7, "#FFFFFF"), t.oval(x + w // 4, y - 4, x + 3 * w // 4, y + 4, "#FFFFFF"), t.ret(x + 3, y + 5, w - 5, 2, "#D3E6EC")
    mar = "#2F8FB0"
    for y in range(44, 66):                                                 # o mar, mais claro perto da areia
        t.ret(0, y, L, 1, tom(mar, (y - 44) * 0.018 - 0.05))
    for _ in range(90):
        x, y = r.randrange(L), r.randrange(45, 65)
        t.ret(x, y, r.randint(3, 9), 1, tom(mar, 0.36 if r.random() < 0.6 else -0.16))
    t.poli([(0, 40), (22, 36), (44, 41), (60, 45), (0, 45)], "#5E8C6A"), t.poli([(262, 45), (280, 37), (302, 34), (302, 45)], "#5E8C6A")   # terra longe
    areia = "#EAD39A"
    for x in range(L):                                                      # a beira da água, ondulada e com espuma
        y = round(65 + 2 * math.sin(x / 19) + math.sin(x / 7))
        t.ret(x, y, 1, A - y, areia), t.ret(x, y - 2, 1, 2, "#F4FBFA"), t.ret(x, y, 1, 1, tom(areia, -0.16)), t.ret(x, y + 1, 1, 1, tom(areia, -0.08))
    for _ in range(420):
        x, y = r.randrange(L), r.randrange(70, A)
        t.ret(x, y, r.randint(1, 3), 1, tom(areia, r.uniform(-0.12, 0.12)))
    # o casco tombado para a direita: a popa alta à esquerda, a proa enterrada
    m = "#7A5232"
    casco = [(88, 30), (106, 34), (112, 44), (188, 50), (214, 42), (206, 62), (190, 74), (108, 74), (94, 58)]
    t.poli(casco, m)
    im = t.im.convert("RGB")
    dentro = lambda x, y: _dentro(casco, x, y)
    for y in range(28, 76):
        for x in range(86, 216):
            if dentro(x, y):
                f = (y - (x - 88) * 0.06)
                t.ponto(x, y, tom(m, -0.30 if int(f) % 5 == 0 else 0.10 - (y - 34) * 0.007 + (0.06 if (x * 7 + y * 3) % 11 == 0 else 0)))
    t.linha([(88, 30), (106, 34), (112, 44), (188, 50), (214, 42)], tom(m, 0.34), 2)
    for x, y0 in ((94, 33), (100, 35), (118, 46), (134, 47), (150, 48), (166, 49), (182, 50), (198, 48)):   # a amurada
        t.ret(x, y0 - 5, 2, 5, tom(m, -0.12))
    t.linha([(94, 28), (106, 31)], tom(m, 0.2)), t.linha([(118, 41), (184, 46)], tom(m, 0.2))
    # o rombo, com as costelas aparecendo
    rombo = [(138, 54), (150, 51), (168, 53), (176, 60), (170, 70), (146, 71), (134, 63)]
    t.poli(rombo, "#24180F")
    for x in (143, 152, 161, 170):
        t.linha([(x, 51), (x - 2, 71)], "#5A3A22", 2)
    for x, y in ((99, 45), (107, 50)):                                      # as janelas da popa
        t.ret(x - 2, y - 2, 6, 6, tom(m, -0.4)), t.ret(x - 1, y - 1, 4, 4, "#F6D67A"), t.ret(x + 1, y - 1, 1, 4, tom(m, -0.3))
    # o mastro quebrado e um pedaço de vela
    t.poli([(140, 48), (145, 48), (133, 6), (130, 7)], "#6A4629"), t.linha([(140, 48), (130, 7)], tom("#6A4629", 0.3))
    t.linha([(118, 15), (152, 10)], "#5A3A22", 2)
    t.poli([(121, 16), (149, 11), (146, 24), (141, 21), (137, 31), (131, 25), (126, 33)], "#F1E6CE")
    for a, b in (((128, 16), (128, 27)), ((136, 14), (136, 28)), ((143, 13), (142, 21))):
        t.linha([a, b], "#D6C5A2")
    t.linha([(131, 8), (108, 34)], "#C9B283"), t.linha([(133, 8), (184, 48)], "#C9B283")
    for x in range(L):                                                      # a areia que cobre a quilha
        if 92 < x < 208:
            y = round(72 - 3 * math.sin((x - 92) / 116 * math.pi) * (0.4 + 0.3 * math.sin(x / 9)))
            t.ret(x, y, 1, 4, areia), t.ponto(x, y, tom(areia, 0.2))
    t.ret(222, 68, 13, 10, "#8A5E36"), t.ret(222, 68, 13, 1, tom("#8A5E36", 0.3)), t.ret(222, 72, 13, 1, "#4A4E54"), t.ret(227, 71, 3, 3, "#E0B04A")   # um baú na areia
    t.oval(74, 69, 84, 79, "#8A5E36"), t.ret(74, 72, 11, 1, "#4A4E54"), t.ret(74, 76, 11, 1, "#4A4E54")                     # um barril
    for x, y, cor in ((14, 84, "#F29A7A"), (112, 86, "#F6C6B4"), (196, 85, "#F29A7A"), (288, 82, "#F6EBD4")):               # conchas
        t.oval(x, y, x + 4, y + 3, cor), t.ponto(x + 2, y + 1, tom(cor, -0.3))
    for x in (4, 60, 246, 294):
        tufo(t, x, 76, "#8FA85A", 6, 7)
    return t.im


def _dentro(poli, x, y):
    d, n = False, len(poli)
    for i in range(n):
        (x0, y0), (x1, y1) = poli[i], poli[i - 1]
        if (y0 > y) != (y1 > y) and x < (x1 - x0) * (y - y0) / (y1 - y0) + x0:
            d = not d
    return d


# ---------------------------------------------------------------- torre de vigia

def torre():
    t, r = novo(), random.Random(31)
    casa.ceu(t, "#7FB6DC", "#F6E3BE", 66)
    for x, y, w in ((16, 16, 34), (70, 8, 26), (206, 10, 36), (254, 18, 30)):
        t.oval(x, y, x + w, y + 6, "#FFF6E4"), t.oval(x + w // 4, y - 3, x + 3 * w // 4, y + 4, "#FFFBF0")
    morro(t, 62, "#8DAF8E", [(30, 18, 44), (110, 10, 40), (230, 22, 50)], 2)
    morro(t, 68, "#7DA662", [(0, 10, 50), (90, 6, 40), (200, 8, 44), (300, 14, 46)], 6)
    chao(t, 70, "#86AE58", 8)
    esc, tab = "#4A2F1E", "#8A6240"
    for x in (112, 114, 187, 189):                                          # os quatro esteios
        t.ret(x, 32, 2, 44, tom(esc, 0.1 if x % 2 else -0.05))
    # o pé de pedra e o corpo de tábua
    blocos(t, 118, 58, 66, 16, "#7C8078", 52, 7, 4)
    t.ret(124, 34, 54, 25, tab)
    for y in range(34, 59, 4):
        t.ret(124, y, 54, 1, tom(tab, -0.25))
    for x in (124, 141, 159, 176):
        t.ret(x, 34, 3, 25, esc), t.ret(x, 34, 1, 25, tom(esc, 0.25))
    for x in (131, 166):
        t.ret(x, 41, 6, 9, "#2A1B12"), t.ret(x + 1, 42, 4, 7, "#6E8FA0"), t.ret(x + 1, 45, 4, 1, "#2A1B12")
    t.ret(145, 58, 13, 16, "#2A1B12"), t.ret(147, 60, 9, 14, "#6A4629"), t.ret(151, 60, 1, 14, "#2A1B12"), t.ponto(154, 67, "#E0B04A")
    # a varanda de cima, a guarda e o telhado
    t.ret(106, 30, 90, 4, esc), t.ret(106, 30, 90, 1, tom(esc, 0.35))
    for x in range(107, 196, 6):
        t.ret(x, 23, 2, 7, tab)
    t.ret(106, 22, 90, 2, tom(tab, 0.12))
    for x in (110, 148, 190):
        t.ret(x, 12, 3, 18, esc)
    for j in range(13):
        a, b = 100 + j * 4, 202 - j * 4
        t.ret(a, 13 - j, b - a, 1, tom("#5B3B25", 0.2 if j % 3 == 0 else -0.05)), t.ponto(a, 13 - j, tom("#5B3B25", -0.35)), t.ponto(b - 1, 13 - j, tom("#5B3B25", 0.35))
    for x in (122, 176):                                                    # lampiões na varanda
        t.ret(x, 14, 1, 3, "#3A3A40"), t.ret(x - 1, 17, 3, 4, "#FFD978")
    # a biruta no alto do lado, a escada de mão, o feno e a cerca
    t.linha([(204, 74), (204, 14)], "#EFE3C6", 2)
    for i, (w, c) in enumerate(((7, "#B93A2E"), (6, "#F3E7C8"), (5, "#B93A2E"), (4, "#F3E7C8"))):
        t.ret(206 + i * 6, 15 + i, 6, w, c), t.ret(206 + i * 6, 15 + i, 6, 1, tom(c, 0.2))
    for x in (100, 106):
        t.ret(x, 34, 1, 40, "#B98A56")
    for y in range(37, 74, 5):
        t.ret(100, y, 7, 1, "#B98A56")
    for x, y in ((78, 66), (88, 66), (83, 58)):
        t.ret(x, y, 10, 8, "#D9B04A"), t.ret(x, y, 10, 1, "#F2CF6E"), t.ret(x + 3, y, 1, 8, "#A8742E"), t.ret(x + 7, y, 1, 8, "#A8742E")
    for x in range(222, 270, 12):
        t.ret(x, 62, 2, 13, "#6A4629")
    t.ret(220, 65, 40, 2, "#7E5633"), t.ret(220, 70, 40, 2, "#7E5633")
    t.poli([(145, 74), (158, 74), (174, 92), (128, 92)], "#C9B27A")
    for _ in range(40):
        t.ret(r.randrange(136, 166), r.randrange(76, 91), 2, 1, tom("#C9B27A", r.uniform(-0.15, 0.12)))
    for x in (6, 34, 66, 116, 188, 236, 284):
        tufo(t, x, 80, "#6E9A46", 6, 6)
    for x, y, c in ((24, 82, "#F2C95A"), (58, 85, "#E8604A"), (212, 83, "#F2C95A"), (262, 86, "#FFFFFF"), (290, 84, "#E8604A"), (100, 86, "#FFFFFF")):
        t.ret(x, y, 1, 3, "#4E7A34"), t.ret(x - 1, y - 1, 3, 2, c)
    return t.im


TIGELA = ["................",
          "................",
          "................",
          "................",
          "................",
          "................",
          "..cccccccccccc..",
          ".cKKKKKKKKKKKKc.",
          ".cKKKKKKKKKKKKc.",
          ".aCccccccccccCa.",
          ".aaCCaCCaCCaCaa.",
          "..aaAaaAaaAaaa..",
          "...aaaaaaaaaa...",
          ".....AAAAAA.....",
          "................",
          "................"]


def tigela():
    cores = {"c": (224, 176, 112, 150), "C": (196, 140, 84, 150), "a": (160, 104, 60, 150), "A": (116, 72, 40, 150), "K": (52, 30, 20, 170)}
    im = Image.new("RGBA", (16, 16))
    for y, linha in enumerate(TIGELA):
        for x, q in enumerate(linha):
            if q in cores:
                im.putpixel((x, y), cores[q])
    return im


QUADROS = {"templo": templo, "mansao": mansao, "navio": navio, "torre": torre}

if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        f = Image.new("RGB", (L * 2 + 6, A * 2 + 6), "#222222")
        for i, q in enumerate(QUADROS.values()):
            f.paste(q().convert("RGB"), ((i % 2) * (L + 6), (i // 2) * (A + 6)))
        f.resize((f.width * 3, f.height * 3), Image.NEAREST).save(sys.argv[2])
    else:
        SAIDA.mkdir(parents=True, exist_ok=True)
        for nome, q in QUADROS.items():
            q().convert("RGB").save(SAIDA / f"{nome}.png", optimize=True)
        sprites = SAIDA.parent / "sprites/ruina"
        sprites.mkdir(parents=True, exist_ok=True)
        tigela().save(sprites / "tigela.png", optimize=True)
