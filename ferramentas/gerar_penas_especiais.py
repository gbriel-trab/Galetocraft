"""As onze penas especiais, na mesma família da Pena de Captura (gerar_pena_captura.py): cálamo de aço, fio vermelho e uma
pedra na base. Cada uma tem a silhueta e o enfeite dela, para se reconhecer no meio da mochila sem ler o nome.

Uso: python ferramentas/gerar_penas_especiais.py [--ver prancha.png]
"""
import json
import math
import sys

import numpy as np

import gerar_pena_captura as base
from gerar_pena_captura import ACO, FIO, N, PALETAS, RAIZ, Tela, cano, fio, linha, passo, perfil, rgb

PALETAS.update({  # como as da Pena: claros, escuros, contorno. Número negativo: sem o brilho que corre pela fita
    -1: (("#C9D4FF", "#8E9CF0", "#5E68C8", "#3E4596"), ("#4A4FA8", "#343884", "#232660", "#171A44"), "#0C0E2A"),  # sereno
    -2: (("#D8CFC4", "#AFA396", "#857A70", "#5F564F"), ("#6E635A", "#524943", "#3B3430", "#292422"), "#171210"),  # toca
    -3: (("#C8FFF4", "#7BE8DC", "#38BFC2", "#1E8FA2"), ("#22889C", "#14667E", "#0C4A62", "#073348"), "#04202E"),  # molhada
    -4: (("#EEF2F6", "#BCC6D0", "#8C98A6", "#646F7D"), ("#6C7684", "#4F5865", "#39414C", "#282E37"), "#14181E"),  # chumbo
    -5: (("#FFFFFF", "#E4F6FF", "#B4E2F8", "#7FC0E4"), ("#8FD0EE", "#5CACD8", "#3C86B8", "#2A6490"), "#173A56"),  # pé de vento
    -6: (("#FFE88A", "#FFC53A", "#F59A24", "#D36F18"), ("#4CC4E8", "#2A9AD0", "#1C74AE", "#135684"), "#2A1C3A"),  # figurinha
    -7: (("#5C6478", "#434A5E", "#303648", "#222735"), ("#394054", "#2A3040", "#1E222F", "#151822"), "#0A0C12"),  # pintada
    -8: (("#FFC0A0", "#FF8458", "#EE5030", "#C0301E"), ("#B83020", "#921E18", "#6C1210", "#4A0A0A"), "#2C0606"),  # teimosa
    -9: (("#FFFBE0", "#FFE98A", "#FFCB3C", "#E89E18"), ("#F2643A", "#D83A24", "#AE2018", "#7E1210"), "#3A1206"),  # de primeira
    -10: (("#FFF6F2", "#FFDFE2", "#FFBFCB", "#F094AA"), ("#FFCCD6", "#F7A6B8", "#E07E98", "#B9577A"), "#5A2038"),  # cafuné
    -11: (("#D8FFB0", "#8EE86A", "#3FBE64", "#1E8E60"), ("#2C9C84", "#147468", "#0C5450", "#083A3C"), "#052422"),  # mestra
})


def pedra(t, x, y, linhas, cores, grossura=1.5, acesa=True):
    """Uma pedrinha desenhada pixel a pixel, que atravessa a pena e aparece dos dois lados."""
    h, w = len(linhas), max(map(len, linhas))
    for j, l in enumerate(linhas):
        for i, c in enumerate(l):
            if c != ".":
                longe = max(abs(i - (w - 1) / 2) / (w / 2), abs(j - (h - 1) / 2) / (h / 2))
                t.ponto(x + i, y + j, cores[c], meia=max(0.75, grossura * (1.5 - longe)), brasa=acesa)


def bolinha(t, cx, cy, r, cores, borda, z=0.0, grossura=1.0):
    """Uma bola com luz de cima, à esquerda. {@code cores}: do claro ao escuro."""
    for y in range(int(cy - r - 2), int(cy + r + 3)):
        for x in range(int(cx - r - 2), int(cx + r + 3)):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d <= r:
                k = ((x + 0.5 - cx) * 0.62 + (y + 0.5 - cy) * 0.78) / r
                t.ponto(x, y, cores[min(len(cores) - 1, int((k + 1) / 2 * len(cores)))], meia=math.sqrt(max(0.3, r * r - d * d)) * grossura, z=z)
            elif d <= r + 1.05 and not (0 <= x < N and 0 <= y < N and t.out[y, x, 3] and d > r + 0.8):
                t.ponto(x, y, borda, meia=0.75, z=z)


def base_da_pena(t, x2=13, y2=16):
    """O cálamo de aço e as duas voltas de fio, iguais em todas."""
    cano(t, 3, 29, 7, 24, x2, y2)
    fio(t, 5, 25), fio(t, 7, 23)


def sereno():
    """Uma lua minguante de penas, com orvalho."""
    t = Tela(-1)
    t.fita([(7.4, 25.0), (7.4, 17.0), (12.4, 9.4), (20.8, 5.0), (29.0, 6.4)],
           perfil([(0, 2.0), (.08, 3.4), (.3, 5.4), (.55, 5.8), (.8, 3.8), (1, .3)]),
           perfil([(0, 2.0), (.08, 2.6), (.3, 2.4), (.6, 2.0), (.85, 1.2), (1, .2)]), 3.4, fase=0.5)
    t.reduzir()
    base_da_pena(t, 11, 17)
    pedra(t, 10, 11, ["..yy...", ".yw....", "yww....", "yww...y", "ywwwwwy", ".yywwy.", "...yy.."], {"y": "#E8B84A", "w": "#FFF6C4"}, 1.4)
    for x, y in ((19, 13), (24, 11), (15, 21), (28, 14), (21, 19)):  # gotas de orvalho
        t.ponto(x, y, "#BFE4FF", meia=1), t.ponto(x, y + 1, "#6CB0F0", meia=1)
    return t


def de_toca():
    """Pena de pedra, rachada, com cristais saindo da ponta."""
    t = Tela(-2)
    for pts, l in (([(19.0, 10.4), (23.4, 6.4), (29.6, 1.6)], 2.3), ([(18.4, 8.8), (19.6, 5.0), (20.8, 1.0)], 1.7), ([(21.0, 12.4), (25.6, 11.4), (30.4, 9.4)], 1.7)):
        t.fita(pts, perfil([(0, l), (.7, l), (1, .3)]), perfil([(0, l), (.7, l), (1, .3)]), 40, serra=0, raque=0, bico=0)
    t.fita([(7.6, 25.0), (10.8, 18.8), (15.4, 13.0), (21.6, 8.2)],
           perfil([(0, 2.4), (.1, 4.0), (.4, 5.6), (.7, 5.2), (.92, 3.6), (1, 2.2)]), perfil([(0, 2.6), (.1, 4.4), (.4, 5.6), (.7, 5.0), (.92, 3.4), (1, 2.0)]), 4.0, fase=0.4, serra=1.9, bico=0.5)
    t.reduzir()
    cristal = [rgb(c) for c in ("#F6E2FF", "#D2A0FF", "#A066E8", "#6E3CB8")]
    claros = {rgb(c): cristal[i] for i, c in enumerate(PALETAS[-2][0])}
    escuros = {rgb(c): cristal[i] for i, c in enumerate(PALETAS[-2][1])}
    for y in range(N):
        for x in range(N):
            if x - y * 0.9 > 13.4 and t.out[y, x, 3]:
                p = tuple(int(v) for v in t.out[y, x, :3])
                t.out[y, x, :3] = claros.get(p) or escuros.get(p) or rgb("#241038")
    for x, y in ((11, 19), (12, 18), (12, 17), (13, 17), (18, 13), (18, 14), (19, 14), (17, 12)):  # rachaduras
        t.ponto(x, y, "#2C2622")
    base_da_pena(t, 11, 19)
    pedra(t, 10, 12, ["..aaa..", ".abbba.", "abwwbba", "abwbbca", "abbbcca", ".abcca.", "..aaa.."], {"a": "#5A2E08", "b": "#FFB02E", "w": "#FFF0B0", "c": "#E07A14"}, 1.6)
    return t


def molhada():
    """Encharcada: a ponta caída e pingando."""
    t = Tela(-3)
    t.fita([(7.4, 25.0), (7.6, 16.6), (12.6, 9.2), (20.0, 6.8), (26.0, 10.2), (27.6, 18.0)],
           perfil([(0, 2.0), (.07, 3.2), (.3, 4.4), (.6, 4.2), (.82, 3.0), (1, .3)]), perfil([(0, 2.2), (.07, 3.6), (.3, 4.4), (.6, 4.0), (.82, 2.8), (1, .3)]), 3.6, fase=0.4, serra=0.7, bico=1.0)
    t.reduzir()
    base_da_pena(t, 12, 17)
    pedra(t, 11, 10, ["...d...", "..dcd..", ".dwccd.", "dwwcccd", "dwccccd", "dccccfd", ".dcffd.", "..ddd.."], {"d": "#063E5C", "c": "#4CC8F4", "w": "#F0FEFF", "f": "#1E86C8"}, 1.5)
    for x, y in ((27, 21), (22, 20), (29, 26)):  # pingos
        for (a, b), c in {(0, 0): "#0A4A6A", (0, 1): "#BFF6FF", (-1, 1): "#0A4A6A", (1, 1): "#0A4A6A", (0, 2): "#3CB4DC", (-1, 2): "#0A4A6A", (1, 2): "#0A4A6A", (0, 3): "#0A4A6A"}.items():
            t.ponto(x + a, y + b, c, meia=0.75)
    return t


def de_chumbo():
    """De metal, com rebites, e um peso pendurado na corrente."""
    t = Tela(-4)
    t.fita([(7.6, 25.0), (12.0, 18.4), (17.8, 11.0), (25.6, 3.4)],
           perfil([(0, 2.4), (.08, 4.2), (.35, 5.4), (.75, 5.2), (.93, 3.2), (1, .5)]), perfil([(0, 2.6), (.08, 4.6), (.35, 5.6), (.75, 5.0), (.93, 3.0), (1, .5)]), 4.6, fase=0.6, serra=0.5, bico=0.55)
    t.reduzir()
    for x, y in ((14, 12), (18, 8), (22, 4), (16, 20), (20, 16), (24, 11)):  # rebites
        t.ponto(x, y, "#FFFFFF", meia=1.25), t.ponto(x + 1, y + 1, "#2A303A", meia=1)
    base_da_pena(t, 12, 18)
    pedra(t, 11, 12, base.RUBI_G, {"b": "#2A1206", "e": "#8A4310", "m": "#C46A1C", "v": "#EE9A34", "c": "#FFD08A", "w": "#FFF6E0"}, 1.4)
    for x, y in ((17, 19), (18, 20), (19, 20), (20, 21)):
        t.ponto(x, y, ACO[1] if (x + y) % 2 else ACO[3], meia=0.75)
    bolinha(t, 24, 25, 4.6, ("#C6D0DC", "#8E9AAA", "#626D7C", "#424B58", "#2C333D"), "#101318", grossura=0.6)
    t.ponto(22, 22, "#FFFFFF", meia=2.6), t.ponto(23, 22, "#EEF4FA", meia=2.6)
    return t


def pe_de_vento():
    """Três lâminas finas, varridas, e dois riscos de vento."""
    t = Tela(-5)
    l = lambda q: perfil([(0, q * .8), (.3, q), (.7, q * .75), (1, .2)])
    for pts, q, e, fora in (([(8.4, 24.4), (15.4, 21.2), (22.6, 18.8), (30.4, 18.0)], 2.2, 1, -2), ([(7.6, 24.8), (9.6, 17.2), (13.6, 9.8), (19.4, 1.6)], 2.6, 1, 2), ([(7.8, 24.8), (13.4, 17.6), (20.8, 11.6), (30.6, 7.6)], 3.3, 0, 0)):
        t.fita(pts, l(q), l(q), 3.6, fase=0.4, serra=0.8, escuro=e, bico=1.3, z=lambda s, f=fora: f * s)
    t.reduzir()
    base_da_pena(t, 13, 18)
    pedra(t, 11, 13, ["..bbb..", ".bcccb.", "bcwbbcb", "bcbccwb", "bccbbcb", ".bcccb.", "..bbb.."], {"b": "#2C6E9C", "c": "#9CE0FA", "w": "#FFFFFF"}, 1.4)
    for pts in (((23, 26), (24, 26), (25, 26), (26, 26), (27, 26), (28, 25), (28, 24), (27, 23), (26, 24)), ((17, 28), (18, 28), (19, 28), (20, 28), (21, 28)), ((25, 2), (26, 2), (27, 2), (28, 3), (28, 4), (27, 5), (26, 4))):
        for x, y in pts:
            t.ponto(x, y, "#D6F2FF", meia=0.5)
    return t


def figurinha():
    """Recortada como figurinha de álbum: beira branca e um canto descolando."""
    t = Tela(-6)
    t.fita([(9.6, 23.4), (12.4, 17.6), (16.8, 11.8), (24.4, 5.6)],
           perfil([(0, 1.8), (.1, 3.2), (.35, 4.3), (.6, 4.2), (.85, 2.8), (1, .5)]), perfil([(0, 2.0), (.1, 3.4), (.35, 4.3), (.6, 4.0), (.85, 2.6), (1, .5)]), 3.4, fase=0.5, serra=1.0)
    t.reduzir()
    cano(t, 6, 27, 9, 23, 13, 17)
    fio(t, 8, 23)
    pedra(t, 12, 12, ["..r.r..", ".rwrrr.", "rwwrrrr", "rrrrrre", ".rrrre.", "..rre..", "...e..."], {"r": "#F0284A", "w": "#FFE9EA", "e": "#8E0A26"}, 1.2)
    for cor, vezes in (("#FFFFFF", 2), ("#3A3048", 1)):  # a beira branca e o corte
        for _ in range(vezes):
            cheio = {(x, y) for y, x in np.argwhere(t.out[:, :, 3] > 0)}
            for x, y in cheio:
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) + (((1, 1), (-1, -1), (1, -1), (-1, 1)) if cor == "#FFFFFF" and _ == 0 else ()):
                    if (x + a, y + b) not in cheio:
                        t.ponto(x + a, y + b, cor, meia=0.5)
    for y in range(N):  # o canto que descola
        for x in range(N):
            if t.out[y, x, 3] and x + y > 0 and (x - y) > 20.5:
                t.out[y, x, :3] = rgb("#DAD6E6") if (x - y) < 22.5 else rgb("#B9B2CC")
    return t


def pintada():
    """De galinha-d'angola: preta, redonda e cheia de pintas."""
    t = Tela(-7)
    t.fita([(7.6, 25.0), (10.8, 18.4), (16.0, 11.4), (24.4, 4.6)],
           perfil([(0, 2.4), (.08, 4.4), (.35, 6.0), (.65, 6.4), (.88, 5.0), (.97, 3.0), (1, 1.4)]), perfil([(0, 2.6), (.08, 4.8), (.35, 6.2), (.65, 6.2), (.88, 4.8), (.97, 2.8), (1, 1.4)]), 40, serra=0.2, bico=0.4)
    t.reduzir()
    r = np.array([0.76, -0.65])
    n = np.array([0.65, 0.76])
    for a in range(-1, 10):
        for b in (-5.6, -2.9, 2.9, 5.6):
            p = np.array([8.2, 22.6]) + r * (a * 3.1 + (1.5 if abs(b) > 4 else 0)) + n * b
            x, y = int(round(p[0])), int(round(p[1]))
            if 1 <= x < N - 1 and 1 <= y < N - 1 and all(t.out[y + j, x + i, 3] and t.volta[y + j, x + i] >= 0 for i, j in ((0, 0), (1, 0), (0, 1), (1, 1))):
                for (i, j), c in {(0, 0): "#FFFFFF", (1, 0): "#EEF0F8", (0, 1): "#D6DAEA", (1, 1): "#AAB0C8"}.items():
                    t.out[y + j, x + i, :3] = rgb(c)
    base_da_pena(t, 21, 8)
    pedra(t, 11, 12, [".r.b.g.", "rrbbbgg", ".rbwbg.", "yywwwpp", ".ybwbp.", "yyooopp", ".y.o.p."], {"r": "#F0483A", "b": "#3C8CF0", "g": "#4CB848", "y": "#F6C23A", "o": "#A8703C", "p": "#B480F0", "w": "#FFFFFF"}, 1.2)
    return t


def teimosa():
    """Quebrou, levou curativo e continua de pé."""
    t = Tela(-8)
    t.fita([(15.0, 14.6), (18.4, 9.8), (22.8, 6.6), (30.0, 3.4)], perfil([(0, 3.6), (.3, 4.6), (.7, 3.8), (.92, 2.0), (1, .4)]), perfil([(0, 3.6), (.3, 4.6), (.7, 3.6), (.92, 1.8), (1, .4)]), 3.4, fase=0.2, serra=1.4, z=lambda s: 1.5 * s)
    t.fita([(7.6, 25.0), (9.0, 19.4), (12.4, 15.6), (18.0, 15.4)], perfil([(0, 2.2), (.12, 3.8), (.5, 4.8), (.9, 4.4), (1, 3.4)]), perfil([(0, 2.4), (.12, 4.0), (.5, 4.8), (.9, 4.4), (1, 3.4)]), 3.4, fase=0.6, serra=1.3)
    t.reduzir()
    for x, y in ((13, 9), (14, 9), (15, 8), (12, 10)):  # barbas arrancadas
        t.out[y, x] = 0
        t.fundo[y, x], t.frente[y, x] = 99, -99
    for k in range(-5, 6):  # o curativo
        for g in range(-2, 3):
            x, y = round(19 + k * 0.72 + g * 0.69), round(13 + k * 0.69 - g * 0.72)
            beira = abs(k) == 5 or abs(g) == 2
            if t.out[y, x, 3] or not beira:
                t.ponto(x, y, "#B8895A" if beira else "#FFF4E2" if abs(k) <= 1 else "#EFC79A", meia=1.75, z=0.5)
    base_da_pena(t, 10, 19)
    pedra(t, 8, 13, ["bb...bb", ".bbbbb.", "bcbvbbb", "bckvkmb", ".bvmeb.", "..beb..", "...b..."], {"b": "#4A0414", "e": "#8E0A26", "m": "#C81236", "v": "#F0284A", "c": "#FF7A88", "k": "#FFFFFF"}, 1.4)
    return t


def de_primeira():
    """Reta como flecha, de ouro e brasa, com uma estrela."""
    t = Tela(-9)
    t.fita([(7.6, 24.8), (13.0, 18.6), (19.4, 11.8), (30.4, 1.0)],
           perfil([(0, 3.4), (.12, 5.0), (.45, 3.4), (.62, 2.6), (.63, 5.6), (.82, 3.0), (1, .2)]), perfil([(0, 3.4), (.12, 5.0), (.45, 3.4), (.62, 2.6), (.63, 5.6), (.82, 3.0), (1, .2)]), 3.0, fase=0.4, serra=0.9, bico=1.25)
    t.reduzir()
    base_da_pena(t, 12, 19)
    pedra(t, 9, 11, ["....b....", "...bwb...", "bbbbwybbb", "bwwwwyyyb", ".bywyyyb.", ".bwyyyob.", ".bybbbob.", "bybb.bbob", "bb.....bb"], {"b": "#7A3A06", "w": "#FFFFE6", "y": "#FFD84A", "o": "#F0A020"}, 1.3)
    return t


def de_cafune():
    """Penugem fofa, com um coração."""
    t = Tela(-10)
    fofo = lambda q: perfil([(0, q * .7), (.35, q), (.7, q * .92), (.93, q * .55), (1, .3)])
    for pts, q, e in (([(9.6, 20.6), (7.6, 14.4), (8.8, 7.0)], 3.4, 1), ([(11.6, 22.0), (18.6, 21.4), (25.0, 18.6)], 3.4, 1), ([(10.0, 21.0), (11.6, 12.6), (16.4, 4.8)], 3.8, 0), ([(10.8, 21.6), (18.2, 16.6), (26.6, 11.4)], 3.8, 0), ([(10.0, 21.8), (15.0, 14.6), (22.6, 6.6)], 4.4, 0)):
        t.fita(pts, fofo(q), fofo(q), 4.4, fase=0.3, serra=0.9, escuro=e, bico=1.1, raque=0.2, z=lambda s, f=e: (1 - f) * 1.5 * s)
    t.reduzir()
    base_da_pena(t, 11, 19)
    pedra(t, 9, 14, [".bb..bb.", "bvvbbvvb", "bvwvvvvb", "bvvvvvmb", ".bvvvmb.", "..bvmb..", "...bb..."], {"b": "#6A0E30", "v": "#FF5C86", "w": "#FFF0F4", "m": "#D42C5C"}, 1.4)
    return t


def mestra():
    """O olho do pavão e as nove contas, uma por Mestre."""
    t = Tela(-11)
    t.fita([(7.4, 25.0), (9.6, 18.4), (13.4, 12.6), (19.6, 8.2)], perfil([(0, 2.0), (.1, 3.4), (.45, 4.2), (.8, 5.0), (1, 5.0)]), perfil([(0, 2.2), (.1, 3.6), (.45, 4.4), (.8, 5.2), (1, 5.0)]), 2.8, fase=0.3, serra=1.9, bico=1.2)
    t.reduzir()
    for r, cores in ((8.0, ("#C8F48A", "#7ED45A", "#3FA858", "#1E7A54")), (6.2, ("#FFF3A0", "#FFD24A", "#EFA624", "#C47812")), (4.6, ("#8CF4F0", "#3CCADC", "#1E9CC8", "#1470A4")), (2.9, ("#6C7CF0", "#4048C8", "#2A2C94", "#1C1A62"))):
        for y in range(N):
            for x in range(N):
                dx, dy = (x + 0.5 - 22.2), (y + 0.5 - 9.2)
                u, v = (dx * 0.72 - dy * 0.69) / 1.10, dx * 0.69 + dy * 0.72
                d = math.hypot(u, v)
                if d <= r:
                    k = (dx * 0.62 + dy * 0.78) / r
                    t.ponto(x, y, cores[min(3, int((k + 1) * 2))], meia=0.75 + (8 - r) * 0.12, z=0)
                elif r == 8.0 and d <= 9.1:
                    t.ponto(x, y, "#052422", meia=0.5)
    t.ponto(20, 7, "#FFFFFF", meia=1.5, brasa=True), t.ponto(21, 7, "#DDE6FF", meia=1.5, brasa=True), t.ponto(20, 8, "#DDE6FF", meia=1.5, brasa=True)
    base_da_pena(t, 11, 18)
    contas = ("#FF6A2A", "#3A8CF4", "#58B83A", "#B07A44", "#E4F2F2", "#FFD83A", "#5FD8EE", "#8A52D0", "#F0E0C0")
    for i, c in enumerate(contas):  # em arco, em volta do olho
        a = math.radians(250 - i * 27)
        x, y = 22.2 + math.cos(a) * 8.3, 9.4 - math.sin(a) * 8.3
        x, y = int(round(x - 0.5)), int(round(y - 0.5))
        for (p, q), k in {(0, 0): 0.35, (1, 0): 0, (0, 1): 0, (1, 1): -0.3}.items():
            cor = tuple(round(v + ((255 if k > 0 else 0) - v) * abs(k)) for v in rgb(c))
            t.ponto(x + p, y + q, "#%02X%02X%02X" % cor, meia=1.25, brasa=True)
    pedra(t, 9, 15, ["..bbb..", ".bwcwb.", "bwcwccb", ".bccdb.", "..bdb..", "...b..."], {"b": "#3A4A66", "w": "#FFFFFF", "c": "#C8ECFF", "d": "#8CB8E8"}, 1.4)
    return t


PENAS = {"pena_sereno": sereno, "pena_toca": de_toca, "pena_molhada": molhada, "pena_chumbo": de_chumbo, "pena_vento": pe_de_vento, "pena_figurinha": figurinha,
         "pena_pintada": pintada, "pena_teimosa": teimosa, "pena_primeira": de_primeira, "pena_cafune": de_cafune, "pena_mestra": mestra}

if __name__ == "__main__":
    if "--ver" in sys.argv:
        base.prancha([base.Image.fromarray(f().out, "RGBA") for f in PENAS.values()], sys.argv[sys.argv.index("--ver") + 1], 6)
    else:
        for nome, f in PENAS.items():
            base.salvar(f(), nome)
            (RAIZ / f"models/item/{nome}.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/{nome}"}}, indent=2) + "\n")
            (RAIZ / f"items/{nome}.json").write_text(json.dumps({"model": {"type": "minecraft:select", "property": "minecraft:display_context", "cases": [
                {"when": "gui", "model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}}],
                "fallback": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}_na_mao"}}}, indent=2) + "\n")
