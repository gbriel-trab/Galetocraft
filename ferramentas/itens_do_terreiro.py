"""Os itens do mod, um por função, desenhados com o ateliê (itens.py).

Uso: python ferramentas/itens_do_terreiro.py                 grava tudo
     python ferramentas/itens_do_terreiro.py --ver folha.png [nome ...]   só a folha de conferência
"""
import math
import sys

import numpy as np

import itens
from itens import Item, mistura

GRAO, MILHO, PALHA, FUBA = "#F6B92E", "#F2C230", "#DDB866", "#EFB545"
CUIA, BARRO, MADEIRA, COURO = "#8A5230", "#B8623A", "#9A6238", "#8A5230"
VERDE, FOLHA, RUBRO, CREME, FERRO, LATAO = "#5E9E3A", "#4C8A38", "#CF2F36", "#F4E4C2", "#8E9AA8", "#E2A93A"


# ---------------------------------------------------------------- comida de Rinha

def broa_de_fuba():
    i = Item("broa_de_fuba")
    i.bola(16, 20, 12.5, 8.6, "#D98A2B", "migalha")
    i.bola(16, 17.6, 11.4, 7.4, "#F0B040", "migalha")
    for a in (-1, 1):  # os cortes da broa, com o miolo à mostra
        i.cano([(9 + a, 21 - 3 * a), (15, 18 - 3 * a), (22 + a, 14.6 - 3 * a)], lambda s: 0.2 + 1.0 * np.sin(s * math.pi), "#FBE29A", "migalha", borda="#A8621C")
    for x, y in ((9, 15), (13, 13), (20, 20), (24, 19), (17, 23), (12, 23)):  # erva-doce
        i.ponto(x, y, "#5E7A2E"), i.ponto(x + 1, y, "#8AA53C")
    return i


def caldo_de_cana():
    i = Item("caldo_de_cana")
    i.cano([(19, 14), (23, 7), (27.5, 2.5)], 1.7, "#7FB23C", "liso")  # o gomo de cana
    i.linha(22, 9, 24, 10, "#4B6E22"), i.linha(25, 4, 27, 5, "#4B6E22")
    i.telha(14, 18.6, 16, 20, "#D8ECEC", "vidro", boca=1.18)
    i.telha(14, 20.2, 13, 16, "#B7CF52", "liso", boca=1.14, borda=False)
    i.bola(14, 12.2, 7.0, 1.9, "#E6EFA6", "liso", borda=False, k=0.1)
    for x, y in ((9, 12), (12, 11), (15, 12), (18, 12), (11, 13), (16, 11)):
        i.ponto(x, y, "#FBFFE2")
    i.desenho(8, 14, ["w", "w", "w", "w", ".", "w"], {"w": "#F6FFE8"})
    i.placa([(16, 17), (21, 14.6), (22.4, 18.4), (18, 21)], "#E6F6F4", "vidro", chanfro=1, borda="#8FC2BE")  # gelo
    return i


def cha_de_boldo():
    i = Item("cha_de_boldo")
    i.bola(24.5, 19, 4.6, 4.4, "#E9DCC0", "barro", corte=lambda u, v: (u / 2.5) ** 2 + (v / 2.4) ** 2 > 1)  # asa
    i.telha(14, 20, 18, 14, "#EADDC4", "barro", boca=1.16, barriga=0.05)
    i.bola(14, 13.4, 9.4, 2.9, "#CDBB98", "barro")
    i.bola(14, 13.7, 7.8, 2.0, "#7E9A34", "liso", borda="#4E5E1E")
    i.desenho(8, 19, ["g...g...g", ".g.g.g.g.", "..g...g.."], {"g": "#5C8A3E"})
    for x0, f in ((9.5, -1), (17.5, 1)):  # fumaça
        i.cano([(x0 + 1, 10.5), (x0 + 1 + f, 8), (x0 + 1 - f, 5), (x0 + 1 + f * .5, 2.2)], lambda s: 0.95 - 0.55 * s, "#F2F5EC", "liso", borda="#A9B3A0", k=0.2)
    i.bola(20.5, 12.4, 4.2, 1.9, "#6E9E44", "liso", giro=-28)
    i.linha(18, 13, 23, 11, "#B9D88A")
    return i


# ---------------------------------------------------------------- marmita

def angu_reforcado():
    i = Item("angu_reforcado")
    i.telha(16, 21.5, 24, 13, "#A9572F", "barro", boca=1.12, barriga=0.10)
    i.bola(16, 15.2, 13.6, 4.4, "#8C4424", "barro")
    i.bola(16, 14.0, 11.8, 5.0, "#F5BE3A", "liso", k=0.05)
    i.bola(12.6, 11.4, 5.2, 3.0, "#FBD567", "liso", borda=False)
    i.bola(19.6, 12.6, 4.4, 2.2, "#C8402E", "liso", borda="#7A1E14")
    for x, y, c in ((17, 11, "#6FA83A"), (21, 13, "#6FA83A"), (19, 14, "#F0D8A0"), (15, 15, "#5C9432"), (11, 14, "#5C9432"), (23, 12, "#F0D8A0")):
        i.ponto(x, y, c)
    i.desenho(6, 20, ["c.c.c.c.c.c.c.c.c.c", ".c.c.c.c.c.c.c.c.c."], {"c": "#E8C79A"})
    return i


def pimenta_malagueta():
    i = Item("pimenta_malagueta")
    for pts, r, k in (([(20, 7.5), (24.5, 13), (25.5, 20), (22.5, 27.5)], 3.1, -0.08), ([(17, 8), (16.5, 14), (12.5, 21), (6.5, 26.5)], 3.6, 0.0)):
        i.cano(pts, lambda s, r=r: r * np.clip(1.05 - s ** 2.2, 0.12, 1) * np.clip(0.55 + s * 4, 0, 1), "#E0262C", "metal", k=k)
    i.cano([(14, 8.2), (18.5, 6.2), (22.4, 7.6)], 1.9, "#5E9E3A", "liso")
    i.cano([(18.4, 6), (18, 3.4), (21, 1.6)], 1.0, "#7DB04A", "liso")
    i.desenho(9, 18, ["...w", "..w.", ".w..", "w..."], {"w": "#FFB3A2"})
    return i


def rapadura():
    i = Item("rapadura")
    i.placa([(3, 16), (17, 9.6), (29, 14.6), (15, 21.6)], "#D08A3C", "migalha", chanfro=1.2, inclina=(-0.1, -0.55), contraste=0.8)
    i.placa([(3, 16), (15, 21.6), (15, 28.6), (3, 23)], "#B26A2C", "migalha", chanfro=0.8, inclina=(-0.5, 0.2), contraste=0.8)
    i.placa([(15, 21.6), (29, 14.6), (29, 21.6), (15, 28.6)], "#8E4C20", "migalha", chanfro=0.8, inclina=(0.55, 0.35), contraste=0.8)
    # a palha de bananeira que embrulha metade, amarrada
    i.placa([(2.4, 15.6), (10, 12), (22, 17.4), (22, 25.2), (15, 28.8), (2.4, 23.2)], "#A9B25A", "fibra", chanfro=1.6)
    i.linha(15, 21, 15, 28, "#5C6A2C"), i.linha(3, 16, 14, 21, "#C9D07E"), i.linha(16, 21, 21, 18, "#C9D07E")
    i.cano([(6.4, 14), (12.4, 16.6), (18.6, 19.4), (18.6, 26.8)], 0.8, "#E3C27A", "fibra")
    i.cano([(6.8, 17.8), (6.8, 25)], 0.8, "#E3C27A", "fibra")
    i.bola(9.6, 13.6, 2.6, 1.7, "#EBCB86", "fibra", giro=30), i.bola(13.8, 13.0, 2.6, 1.7, "#EBCB86", "fibra", giro=-34)
    i.bola(11.8, 14.8, 1.5, 1.4, "#C9A45A", "fibra")
    i.desenho(23, 14, ["..w", ".w.", "w.."], {"w": "#F8D598"})
    return i


# ---------------------------------------------------------------- adereço

def guizo():
    i = Item("guizo")
    i.cano([(9, 6.5), (12, 3.2), (16, 2.4), (20, 3.2), (23, 6.5), (20, 9.4), (16, 10), (12, 9.4), (9, 6.5)], 1.5, RUBRO, "pano")
    i.bola(16, 19.5, 9.6, 9.3, LATAO, "metal")
    i.cano([(6.8, 19.4), (11, 21.2), (16, 21.9), (21, 21.2), (25.2, 19.4)], 1.0, "#F7D06A", "metal", borda="#7A4A10")
    i.cano([(16, 23.6), (16, 27.6)], 0.9, "#5A3208", "liso", borda=False, k=-0.4)
    i.bola(16, 27.0, 1.5, 1.3, "#5A3208", "liso", borda=False, k=-0.4), i.bola(11.6, 25.2, 1.2, 1.2, "#5A3208", "liso", borda=False, k=-0.4), i.bola(20.4, 25.2, 1.2, 1.2, "#5A3208", "liso", borda=False, k=-0.4)
    i.bola(16, 10.4, 2.4, 1.9, "#C98A24", "metal")
    return i


def chapeu_de_palha():
    i = Item("chapeu_de_palha")
    i.bola(16, 21, 14.6, 6.4, PALHA, "palha", chato=0.6)
    i.telha(16, 14.6, 16, 13, "#E6C478", "palha", boca=0.80, barriga=0.06)
    i.bola(16, 8.6, 6.6, 2.4, "#EFD291", "palha", chato=0.7)
    i.cano([(8.2, 18.2), (12, 20.2), (16, 20.8), (20, 20.2), (23.8, 18.2)], 1.5, RUBRO, "pano")
    i.cano([(22, 18.6), (24.4, 13), (28, 8.6)], lambda s: 1.9 * np.sin(np.clip(s * 1.05 + 0.12, 0, 1) * math.pi) + 0.2, "#3E8E62", "pena")
    for x, y in ((3, 23), (6, 25), (25, 25), (28, 23), (11, 27)):  # fiapos
        i.ponto(x, y, "#F6E0A4")
    return i


def lenco_no_pescoco():
    i = Item("lenco_no_pescoco")
    i.placa([(3, 9), (29, 9), (25, 15), (16.5, 29), (8, 16)], "#D8323A", "pano", chanfro=2.4)
    i.cano([(3, 9.4), (9, 7.2), (16, 8.4), (23, 7.2), (29, 9.4)], 2.2, "#E8474A", "pano")
    for x, y in ((8, 13), (13, 13), (18, 13), (23, 13), (11, 17), (16, 17), (21, 17), (14, 21), (18, 21), (16, 25)):  # bolinhas
        i.desenho(x, y, ["ww", "ww"], {"w": "#FFF0D8"})
    i.bola(16, 8.4, 3.0, 2.6, "#B8222C", "pano")
    i.cano([(14, 10), (10.6, 13.2), (8.4, 14)], lambda s: 1.0 + 1.0 * s, "#E8474A", "pano"), i.cano([(18, 10), (21.4, 13.2), (23.6, 14)], lambda s: 1.0 + 1.0 * s, "#E8474A", "pano")
    return i


def botina():
    i = Item("botina")
    i.placa([(3, 25), (29, 25), (29, 28.6), (3, 28.6)], "#4A2E1C", "couro", chanfro=1.0)
    i.placa([(9, 5), (19.4, 4), (19.6, 14.5), (26, 18.4), (29, 22.4), (28.6, 25.6), (3.6, 25.6), (4.4, 20), (8.4, 15)], "#A2602F", "couro", chanfro=3.6)
    i.bola(24, 21.6, 4.8, 4.2, "#B8733A", "couro", borda=False, corte=lambda u, v: v < 3.8)
    i.placa([(8, 3.4), (20.2, 2.6), (20.4, 7), (8.4, 7.8)], "#7A4422", "couro", chanfro=1.2)
    for k in range(4):  # cadarço
        i.linha(17 + (k > 2), 9 + 3 * k, 20 + k, 10 + 3 * k, "#F2DDB0")
    i.linha(4, 24, 27, 24, "#E0B878", passo=2)
    i.desenho(9, 9, ["l", "l", "l", ".", "l"], {"l": "#D79A5C"})
    return i


def matraca():
    i = Item("matraca")
    i.placa([(6, 3), (22, 1.6), (25, 21), (9, 23)], "#A86A36", "madeira", chanfro=1.6)
    i.placa([(9, 23), (25, 21), (25.4, 23.4), (9.4, 25.6)], "#7A4826", "madeira", chanfro=0.6, inclina=(0, 0.6))
    i.cano([(15.4, 21), (17, 30)], 2.0, "#8A5630", "madeira")
    i.cano([(10, 14.6), (9.6, 9), (15, 6.2), (20.4, 8), (21.4, 13.4)], 1.35, FERRO, "metal")  # a argola de ferro que bate
    i.bola(9.9, 14.8, 1.8, 1.8, "#6A7480", "metal"), i.bola(21.4, 13.6, 1.8, 1.8, "#6A7480", "metal")
    for x, y in ((8, 5), (21, 4), (11, 20), (23, 19)):
        i.ponto(x, y, "#F0D9A0")
    return i


def laco_do_ninho():
    """O laço do ninho onde ele nasceu: pano tingido, barra de palha trançada e uma pena da mãe no nó."""
    i = Item("laco_do_ninho")
    i.placa([(13.4, 16), (17, 17.6), (13.4, 30), (10.8, 27), (7, 28.6)], "#237A74", "pano", chanfro=1.2)
    i.placa([(18.6, 16), (15, 17.6), (18.6, 30), (21.2, 27), (25, 28.6)], "#2B8D85", "pano", chanfro=1.2)
    i.placa([(15.4, 12.2), (5.4, 4.6), (1.8, 7.6), (1.6, 17.4), (5.2, 21), (15.4, 17)], "#34A399", "pano", chanfro=2.6)
    i.placa([(16.6, 12.2), (26.6, 4.6), (30.2, 7.6), (30.4, 17.4), (26.8, 21), (16.6, 17)], "#3DB3A7", "pano", chanfro=2.6)
    i.bola(6.4, 12.8, 2.9, 4.4, "#1C625E", "pano", borda=False), i.bola(25.6, 12.8, 2.9, 4.4, "#1F6C67", "pano", borda=False)
    for lado in (-1, 1):  # a barra de palha
        x = 16 + lado * 11.6
        i.cano([(16 + lado * 3, 11.6), (x, 5.8), (x + lado * 2.4, 8.6), (x + lado * 2.4, 17.2), (x, 19.8), (16 + lado * 3, 17.6)], 0.85, "#E9C876", "palha")
    i.cano([(16.6, 12), (19.4, 6.4), (23.4, 1.6)], lambda s: 1.9 * np.sin(np.clip(s * 1.05 + 0.12, 0, 1) * math.pi) + 0.2, "#D9562F", "pena")
    i.bola(16, 14.6, 3.7, 3.9, PALHA, "palha")
    for y in (12, 14, 16):
        i.linha(13, y + 1, 18, y, "#A9812F")
    return i


# ---------------------------------------------------------------- do mato

def quirera():
    i = Item("quirera")
    i.telha(16, 19.6, 20, 19, "#CDAE78", "pano", boca=0.86, barriga=0.20)
    i.bola(16, 11.0, 9.2, 4.0, "#A98650", "pano")
    i.bola(16, 9.6, 8.0, 4.6, "#F2BC36", "grao")
    i.cano([(6.6, 13), (11, 15.2), (16, 15.8), (21, 15.2), (25.4, 13)], 1.0, "#8A5230", "liso")
    i.desenho(12, 19, ["..rr....", ".rrrr.r.", "yrwrrrrr", "..rrrrr.", "...rrr..", "...y.y.."], {"r": "#A8322A", "w": "#FFF3D6", "y": "#C98A24"})
    for x, y in ((5, 28), (8, 29), (25, 29), (28, 27)):
        i.desenho(x, y, ["ab"], {"a": "#FBD567", "b": "#D9952A"})
    return i


def cafe_coado():
    i = Item("cafe_coado")
    i.bola(24.6, 21, 4.6, 4.4, "#E8E4DA", "barro", corte=lambda u, v: (u / 2.5) ** 2 + (v / 2.4) ** 2 > 1)
    i.telha(14.6, 21.6, 17, 13, "#F1EEE4", "barro", boca=1.14, barriga=0.04)
    i.bola(14.6, 15.6, 9.0, 2.7, "#D4CDBB", "barro")
    i.bola(14.6, 15.9, 7.4, 1.8, "#4A2A18", "liso", borda="#2A160C")
    i.desenho(7, 24, ["b" * 15], {"b": "#3E78B4"}), i.desenho(8, 20, ["b.b.b.b.b.b.b"], {"b": "#3E78B4"})
    for x0, f, y0 in ((10, 1, 3.4), (14.6, -1, 1.6), (19.2, 1, 3.4)):
        i.cano([(x0, 12.8), (x0 + f * 1.3, 10), (x0 - f * 1.1, 7), (x0 + f * .4, y0)], lambda s: 0.95 - 0.5 * s, "#F6F2EA", "liso", borda="#A89C8C", k=0.2)
    i.desenho(9, 15, ["..d", "d.."], {"d": "#8A5A36"})
    return i


def _espiga(i, casca, grao, queimado=None):
    """Uma espiga deitada na diagonal, com a palha aberta embaixo."""
    i.placa([(3.5, 28.5), (5, 19), (12, 14.6), (17.6, 20.4), (13, 27)], casca[0], "fibra", chanfro=1.8)
    i.bola(18.2, 13.8, 6.4, 11.4, grao, "grao", giro=45)
    i.placa([(3.5, 28.5), (3.6, 17.4), (8.6, 12), (12.4, 19.6), (9.6, 26)], casca[1], "fibra", chanfro=1.6)
    i.placa([(3.5, 28.5), (13.4, 20.2), (20.6, 22.8), (15, 28.6)], casca[1], "fibra", chanfro=1.6)
    if queimado:
        for x, y in ((14, 14), (18, 17), (20, 10), (24, 12), (17, 10), (22, 15), (24, 7), (21, 6)):
            i.desenho(x, y, ["ab"], {"a": queimado[0], "b": queimado[1]})
    else:  # o cabelo do milho
        i.cano([(25, 7), (28, 5.4), (29.6, 6.8)], 0.7, "#C98A3A", "fibra", borda=False)
        i.cano([(24.4, 6.4), (26.4, 3), (29, 2.4)], 0.7, "#E2B05C", "fibra", borda=False)
    return i


def milho():
    return _espiga(Item("milho"), ("#4C8A38", "#74B24E"), "#F6C636")


def milho_assado():
    i = _espiga(Item("milho_assado"), ("#93792C", "#C9A648"), "#EFA52C", ("#7A3E16", "#A85E22"))
    i.placa([(16.4, 9.4), (20.6, 8), (22, 11.6), (18.4, 13.6)], "#FFF1B8", "liso", chanfro=1.2)  # a manteiga
    return i


def vassoura():
    i = Item("vassoura")
    i.cano([(27.5, 2.5), (13.6, 17.6)], 1.35, "#A86C3A", "madeira")
    leque = [(15.6, 15.8), (19.4, 19.6), (15, 30), (9.6, 29.4), (5.4, 26.6), (2.4, 22), (2, 16.4), (11.8, 12.4)]
    i.placa(leque, "#D9AE54", "fibra", chanfro=2.0)
    for (x0, y0), (x1, y1) in (((14, 18), (14, 28)), ((13, 18), (9, 27)), ((13, 17), (5, 23)), ((13, 16), (3, 18))):
        i.linha(x0, y0, x1, y1, "#A87A2C", passo=1)
    i.cano([(11.4, 14.2), (17.4, 20.2)], 1.6, RUBRO, "pano")
    i.cano([(9.4, 16.4), (15.2, 22.2)], 0.7, "#8C1E28", "pano", borda=False)
    return i


def apito_de_taquara():
    i = Item("apito_de_taquara")
    i.cano([(5, 26.6), (25.4, 8.6)], 3.7, "#C9B04A", "fibra")
    i.cano([(24.0, 9.8), (28, 6.4)], 2.7, "#E6D27A", "fibra")
    i.cano([(10.2, 18.6), (13.6, 25.6)], 0.9, "#8A6A22", "liso", borda=False), i.cano([(18.4, 11.6), (21.6, 18.4)], 0.9, "#8A6A22", "liso", borda=False)
    i.bola(20.6, 12.6, 1.9, 1.3, "#3A2408", "liso", giro=-42, borda=False, k=-0.5)
    i.cano([(6.8, 23.4), (4, 19), (6, 13.4), (11.4, 11.4)], 0.8, RUBRO, "pano")
    i.cano([(11.4, 11.4), (14, 7.4), (13.2, 2.8)], lambda s: 1.9 * np.sin(np.clip(s + 0.1, 0, 1) * math.pi) + 0.2, "#E9A03A", "pena")
    return i


def racao_de_treino():
    i = Item("racao_de_treino")
    i.telha(16, 18.4, 21, 22, "#C9553A", "pano", boca=0.96, barriga=0.10)
    i.telha(16, 20, 15, 12, "#F6E6C4", "pano", boca=1.0, borda="#8A2E1E")
    i.placa([(6, 4), (26, 4), (25.4, 9.4), (6.6, 9.4)], "#A83E2A", "pano", chanfro=1.0)
    i.linha(7, 7, 25, 7, "#FBE2B0", passo=2)
    i.desenho(11, 15, ["....r.....", "...rrr....", "..rrwr....", "yyrrrr..r.", "..rrrrrrr.", "...rrrrr..", "....rrr...", "....y.y..."], {"r": "#B8322A", "w": "#2A160C", "y": "#E9A93A"})
    i.desenho(12, 24, ["k.k.k.k.k"], {"k": "#C98A24"})
    return i


# ---------------------------------------------------------------- comida de gente

def tapioca():
    i = Item("tapioca")
    i.bola(16, 20, 13.6, 8.0, "#EFE7D6", "migalha", corte=lambda u, v: v > -4.5)
    i.bola(16, 17.4, 11, 3.8, "#F4EBC8", "migalha", borda="#A08C68")
    i.bola(15, 16.6, 8.6, 2.6, "#F8D25A", "liso", borda=False)
    i.bola(16, 14.6, 13.4, 6.8, "#FBF6EA", "migalha", corte=lambda u, v: v < 2.2)
    for x, y in ((9, 11), (14, 10), (20, 11), (24, 13), (11, 14), (18, 13)):
        i.desenho(x, y, ["ab"], {"a": "#D9B98A", "b": "#EAD6B0"})
    return i


def coxinha_de_jaca():
    i = Item("coxinha_de_jaca")
    i.telha(16, 25.8, 15, 7, "#F4F0E4", "pano", boca=1.24)
    for x in range(8, 25, 3):
        i.linha(x, 24, x + (0 if x == 16 else 1 if x < 16 else -1), 28, "#C9C0AC")
    i.bola(16, 19, 10.2, 8.8, "#E0912E", "migalha", corte=lambda u, v: v < 5.2)
    i.cano([(16, 14), (16.6, 8), (17.4, 2.6)], lambda s: 6.6 * (1 - s) ** 0.9 + 0.7, "#E89C36", "migalha", borda=False)
    for y, l, r in ((3, 15, 19), (5, 14, 20), (7, 13, 21), (9, 11, 22), (11, 10, 23)):
        pass
    i.contornar("#6A380C")
    return i


def abara():
    """Massa de feijão-fradinho com dendê, cozida na folha de bananeira."""
    i = Item("abara")
    for pts, c in (([(12, 9), (9, 5), (4.6, 2.6)], "#8FB648"), ([(20, 9), (23, 5), (27.6, 2.6)], "#7FA63C"), ([(16, 9), (16.4, 5), (15, 1.6)], "#A9C85E")):
        i.cano(pts, lambda q: 2.6 - 2.0 * q, c, "fibra")  # as pontas da palha
    i.telha(16, 19.6, 19, 21, "#9DBE52", "fibra", boca=0.72, barriga=0.26)
    i.bola(16, 20, 5.0, 8.0, "#F2A63C", "migalha")  # a massa que aparece no meio
    i.placa([(6.6, 14), (13.6, 11), (14.4, 20), (12, 29.4), (7.4, 26.6)], "#B4CF68", "fibra", chanfro=1.8)
    i.placa([(25.4, 14), (18.8, 11), (18.4, 20), (20.4, 29.4), (24.6, 26.6)], "#86AA40", "fibra", chanfro=1.8)
    i.cano([(9.4, 10), (16, 11.6), (22.6, 10)], 1.3, "#E6C27A", "fibra")
    i.cano([(16, 11.4), (12.4, 14.6), (11.4, 17.4)], 0.8, "#E6C27A", "fibra"), i.cano([(16, 11.4), (19.4, 14.4), (20.8, 16.4)], 0.8, "#E6C27A", "fibra")
    i.bola(16, 11.4, 1.9, 1.6, "#CFA655", "fibra")
    return i


def pao_de_queijo():
    i = Item("pao_de_queijo")
    for x, y, r in ((21.6, 13.6, 7.2), (10.6, 14.6, 7.4), (16.4, 21.6, 7.8)):
        i.bola(x, y, r, r * 0.9, "#F0BE58", "migalha")
        for a, b in ((-3, -2), (1, -4), (3, 1), (-1, 3)):
            i.ponto(round(x + a), round(y + b), "#C98528")
    return i


def cocada():
    i = Item("cocada")
    for x, y, c in ((21.4, 12.4, "#C4843E"), (10.8, 14, "#F6F0E2"), (17, 21.6, "#EFA9B4")):
        i.bola(x, y, 8.2, 5.8, c, "fibra", giro=-8)
        for a, b in ((-4, -2), (0, -3), (4, 0), (-1, 1), (2, 2)):
            i.desenho(round(x + a), round(y + b), ["ab"], {"a": mistura(c, "#FFFFFF", 0.65), "b": mistura(c, "#6A3A20", 0.35)})
    return i


def cuscuz():
    i = Item("cuscuz")
    i.bola(16, 25.4, 14.4, 4.0, "#E8F0F2", "barro")
    i.telha(16, 17.6, 19, 16, "#F3C23E", "grao", boca=0.66)
    i.bola(16, 9.8, 6.2, 2.4, "#FBD864", "grao", borda=False)
    i.placa([(10.6, 7), (18, 5.6), (20.6, 9.4), (12.4, 11)], "#FFF6D0", "liso", chanfro=1.4)
    i.cano([(12.4, 11), (11.4, 15.4)], 0.9, "#FFF0B8", "liso", borda=False), i.cano([(20, 10), (21.4, 14.4)], 0.9, "#FFF0B8", "liso", borda=False)
    return i


# ---------------------------------------------------------------- moeda

def graos():
    i = Item("graos")
    def grao(x, y, g, r=1.0):
        a = math.radians(g)
        i.bola(x, y, 4.6 * r, 5.6 * r, GRAO, "gema", giro=g)
        bx, by = x - math.sin(a) * 3.6 * r, y + math.cos(a) * 3.6 * r
        i.bola(bx, by, 2.4 * r, 1.7 * r, "#FFF0C0", "liso", giro=g, borda=False)
    for x, y, g in ((8, 22, 30), (24, 21.6, -36), (16, 24, 4), (11.6, 14.6, -18), (20.6, 13.6, 22), (16, 7.6, 0)):
        grao(x, y, g)
    return i


TODOS = [f for f in list(globals().values()) if callable(f) and getattr(f, "__module__", "") == __name__ and f.__code__.co_argcount == 0]
NA_MAO = {"vassoura", "matraca", "apito_de_taquara"}

if __name__ == "__main__":
    if "--ver" in sys.argv:
        k = sys.argv.index("--ver")
        quais = sys.argv[k + 2:]
        itens.prancha([f() for f in TODOS if not quais or f.__name__ in quais], sys.argv[k + 1])
    else:
        for f in TODOS:
            f().salvar("handheld" if f.__name__ in NA_MAO else "generated")
        print(len(TODOS), "itens")
