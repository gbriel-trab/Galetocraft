"""A arte da Copa dos Espantalhos: o espantalho grande que segura a chave na lousa, a taça do campeão, o espantalho que luta no lugar de quem
não está ali e os rostos de toda a gente dos povos, para a tela da chave.

    python3 ferramentas/gerar_copa.py                 grava tudo
    python3 ferramentas/gerar_copa.py --ver PASTA     só desenha as folhas de conferência

O bloco tem três de largura por três de altura e um modelo só, no bloco do meio. A frente é -z. Nenhum desenho leva letra: o nome do campeão é
o jogo que escreve na plaqueta, e o da taça também.
"""
import json
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import gente_do_povo
import render_geo
import roupeiro
from gente import FACES, RECURSOS, Boneco, mistura, tom
from gerar_bancas import LATAO
from gerar_postos import CORDA, CREME, ESCURA, MADEIRA, OURO, PALHA, VERMELHO, pau, tora
from moveis import Movel, faces_do_bloco

CAMISA, ESTOPA, CHAPEU, FITA = "#4687A0", "#CDAE74", "#DDB548", "#A8332A"
REMENDO = ["#C98F2E", "#A9503A", "#5E8F4A", "#7B5BA6", "#D9738A"]
LOUSA, GIZ = "#2F4A44", "#EDEBDD"
# a cor da fita de cada elemento, como no jogo (dados/Elemento)
ELEMENTOS = {"fogo": "#E8602C", "agua": "#3F8FD6", "planta": "#5FA645", "terra": "#A9713B", "ar": "#A9C7D8", "eletrico": "#F0C530", "nexo": "#A45BD0", "neutro": "#B9AE9C",
             "gelo": "#4FC4D8", "escuridao": "#5B4E8C"}  # estes dois no fim: a chita usa os sete primeiros
BOTAO = "#2B1D14"


# ---------------------------------------------------------------- pano, saco e palha

def xadrez(q, cor=CAMISA, passo=4):
    """Camisa de xadrez: duas listras claras e duas escuras que se cruzam."""
    q.pintar(cor, "pano")
    for lado in FACES:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                if (x % passo == 1) != (y % passo == 1):
                    q.ponto(lado, x, y, tom(cor, 0.26))
                elif x % passo == 1:
                    q.ponto(lado, x, y, tom(cor, 0.5))
                elif x % passo == 3 or y % passo == 3:
                    q.ponto(lado, x, y, tom(cor, -0.16))
    return q


def remendo(q, lado, x, y, w, h, cor):
    """Um pedaço de outro pano, com os pontos da costura em volta."""
    for j in range(h):
        for i in range(w):
            borda = i in (0, w - 1) or j in (0, h - 1)
            q.ponto(lado, x + i, y + j, tom(cor, 0.35 if borda and (i + j) % 2 == 0 else -0.08 if borda else 0.05))


ROSTO = ["..........",
         "..ss..ss..",
         "..Bc..Bc..",
         "..BB..BB..",
         ".rr....rr.",
         ".rp....pr.",
         "...pBBp...",
         ".........."]


def saco(q, rosto=True):
    """O saco de estopa da cabeça; o rosto é costurado: dois botões, as bochechas e um sorriso em pontos."""
    q.pintar(ESTOPA, "linho")
    if rosto:
        w, _ = q.medida("frente")
        dx = (w - 10) // 2
        q.desenho("frente", dx, 0, ROSTO, {"B": BOTAO, "c": "#F6EFDF", "p": tom(BOTAO, 0.18), "r": mistura(ESTOPA, "#C8553C", 0.55), "s": tom(ESTOPA, -0.32)})
    return q


def palhas(q, lado, x0, y0, x1, y1, quantas, sorte, torto=2):
    """Fios de palha que vão de uma ponta à outra do pedaço, uns por cima dos outros; o resto fica furado."""
    r = random.Random(sorte)
    w, h = q.medida(lado)
    for _ in range(quantas):
        cor = tom(PALHA, r.choice((-0.28, -0.12, 0.05, 0.2, 0.38)))
        if abs(x1 - x0) >= abs(y1 - y0):
            y, d = r.uniform(y0, y1), r.uniform(-torto, torto)
            ate = r.uniform(0.62, 1)
            n = int(abs(x1 - x0) * ate)
            for i in range(n):
                q.ponto(lado, *_dentro(x0 + (i if x1 > x0 else -i), round(y + d * i / max(1, n)), w, h), cor)
        else:
            x, d = r.uniform(x0, x1), r.uniform(-torto, torto)
            n = int(abs(y1 - y0) * r.uniform(0.62, 1))
            for i in range(n):
                q.ponto(lado, *_dentro(round(x + d * i / max(1, n)), y0 + (i if y1 > y0 else -i), w, h), cor)
    return q


def _dentro(x, y, w, h):
    return min(max(int(x), 0), w - 1), min(max(int(y), 0), h - 1)


def chapeu(q_aba, q_copa, q_fita=None):
    for q in (q_aba, q_copa):
        q.pintar(CHAPEU, "palha")
    w, h = q_aba.medida("cima")
    for i in range(w):
        for j in range(h):
            if min(i, j, w - 1 - i, h - 1 - j) == 0 and (i * 7 + j * 5) % 4 != 0:
                q_aba.ponto("cima", i, j, tom(CHAPEU, 0.3))
            elif max(abs(i - w / 2 + 0.5), abs(j - h / 2 + 0.5)) % 3 < 1:
                q_aba.ponto("cima", i, j, tom(CHAPEU, -0.16))
    if q_fita:
        q_fita.pintar(FITA, "pano")


# ---------------------------------------------------------------- a chave na lousa

def chave_na_lousa(q):
    """Quatro riscos de cada lado que se juntam dois a dois até a taça do meio. O giz falha aqui e ali."""
    r = random.Random(8)
    giz = lambda x, y, k=0.0: q.ponto("frente", x, y, tom(GIZ, k + r.uniform(-0.22, 0.02)))
    w, _ = q.medida("frente")
    for espelho in (False, True):
        px = lambda x: w - 1 - x if espelho else x
        for y in (2, 6, 12, 16):
            for x in range(2, 7):
                giz(px(x), y)
        for a, b in ((2, 6), (12, 16)):
            for y in range(a, b + 1):
                giz(px(7), y)
            for x in range(8, 11):
                giz(px(x), (a + b) // 2)
        for y in range(4, 15):
            giz(px(11), y)
        for x in range(12, 14):
            giz(px(x), 9)
        for i, y in enumerate((2, 6, 12, 16)):                       # um pingo de cor em cada Bando
            cor = list(ELEMENTOS.values())[(i + (4 if espelho else 0)) % 7]
            q.ponto("frente", px(1), y, tom(cor, 0.12)), q.ponto("frente", px(2), y, tom(cor, 0.2)), q.ponto("frente", px(1), y - 1, tom(cor, 0.25)), q.ponto("frente", px(2), y - 1, tom(cor, 0.3))
    taca = ["aaaaaa", "ayyyya", "ayyyya", ".ayya.", "..aa..", "..aa..", ".aaaa."]
    q.desenho("frente", w // 2 - 3, 5, taca, {"a": "#E8B43A", "y": "#FBE28C"})
    for x, y in ((w // 2 - 5, 3), (w // 2 + 4, 4), (w // 2 - 5, 12), (w // 2 + 5, 13)):  # brilhos em volta dela
        q.ponto("frente", x, y, "#FBE9A8")
    for x, y, n in ((14, 15, 3), (20, 2, 4), (24, 15, 2)):           # pó de giz esfregado com a manga
        for i in range(n):
            q.ponto("frente", x + i, y, tom(LOUSA, 0.14))


# ---------------------------------------------------------------- o bloco

def espantalho_da_copa(m):
    # o fardo em que a estaca se finca
    f = m.peca((-14, 0, -2), (28, 7, 9), "fardo").pintar(PALHA, "palha")
    for lado in ("frente", "tras", "cima", "baixo"):
        for x in (6, 21):
            f.coluna(lado, x, VERMELHO, k=-0.05)
    for lado in ("direita", "esquerda"):
        for y in range(0, 7, 2):
            for x in range(9):
                f.ponto(lado, x, y, tom(PALHA, -0.2 if (x + y) % 3 else 0.2))
    for i, (x, z, g) in enumerate(((-16, -3.2, 24), (9, -3.4, -18), (-3, 6.4, 8))):   # palha solta em volta
        palhas(m.peca((x, 0, z), (8, 4, 0), f"solta{i}", 0, (0, g, 0)), "frente", 0, 3, 7, 0, 16, 30 + i, 1)
    # a plaqueta do campeão, pregada no fardo
    p = m.peca((-12, 0.6, -3.2), (24, 6, 1), "plaqueta").pintar(tom(MADEIRA, 0.22), "madeira")
    for x in range(24):
        p.ponto("frente", x, 0, tom(MADEIRA, 0.4)), p.ponto("frente", x, 5, tom(MADEIRA, -0.2))
    for x in (0, 23):
        for y in range(6):
            p.ponto("frente", x, y, tom(MADEIRA, -0.12))
    for i, (x, y) in enumerate(((-11.6, 5.2), (10.6, 5.2), (-11.6, 1.0), (10.6, 1.0))):
        m.peca((x, y, -3.7), (1, 1, 1), f"prego{i}", -0.15).pintar(LATAO, "metal")
    tora(m, (-1.5, 7, 2.6), (3, 26, 3), "estaca")

    # o corpo, atrás da lousa
    t = xadrez(m.peca((-6, 25, 1.4), (12, 11, 5), "tronco"))
    remendo(t, "frente", 2, 1, 3, 3, REMENDO[0]), remendo(t, "tras", 5, 4, 4, 4, REMENDO[1]), remendo(t, "tras", 1, 1, 3, 3, REMENDO[2])
    b = m.peca((-6, 24, 1.4), (12, 1, 5), "cinto", 0.25).pintar(CORDA, "linho")
    for lado in ("frente", "tras", "direita", "esquerda"):
        for x in range(12):
            b.ponto(lado, x, 0, tom(CORDA, 0.2 if x % 2 else -0.15))
    for i, (z, g) in enumerate(((1.6, 10), (6.2, -10))):
        palhas(m.peca((-6, 19, z), (12, 6, 0), f"saia{i}", 0, (g, 0, 0), (0, 25, z)), "frente", 0, 0, 11, 5, 26, 50 + i, 1)
    pau(m, (-22, 33.4, 3.2), (44, 2, 2), "vara", ESCURA)
    for l in (-1, 1):
        s = xadrez(m.peca((-6 - 10 if l < 0 else 6, 31.6, 1.7), (10, 5, 5), f"manga{l}", 0, (0, 0, 5 * l), (6 * l, 34.4, 4)))
        remendo(s, "frente", 4, 1, 3, 3, REMENDO[3 if l < 0 else 4])
        fora = 0 if l < 0 else 9
        for lado in ("frente", "tras"):
            for y in range(5):
                s.ponto(lado, fora if lado == "frente" else 9 - fora, y, tom(CAMISA, -0.3))
        x0 = -24 if l < 0 else 15                                                        # as mãos: tufos em cruz e outro que cai por cima da moldura
        de, ate = (8, 0) if l < 0 else (0, 8)
        palhas(m.peca((x0, 30.5, 4.2), (9, 8, 0), f"mao{l}", 0), "frente", de, 2, ate, 6, 22, 70 + l, 3)
        palhas(m.peca((x0, 34.4, -0.2), (9, 0, 9), f"maoz{l}", 0), "cima", de, 2, ate, 6, 22, 80 + l, 3)
        palhas(m.peca((-21 if l < 0 else 14, 26, -1.5), (7, 8, 0), f"dedos{l}", 0), "frente", 1, 0, 5, 7, 18, 90 + l, 2)

    # a lousa
    q = m.peca((-18, 12, 0), (36, 19, 1), "lousa").pintar(LOUSA, "liso")
    r = random.Random(3)
    for lado in ("frente", "tras"):
        for y in range(19):
            for x in range(36):
                q.ponto(lado, x, y, tom(LOUSA, r.uniform(-0.05, 0.07) + (0.05 if (x + y // 2) % 9 < 3 else 0)) if lado == "frente" else tom(MADEIRA, (-0.2, -0.1, -0.14)[x // 3 % 3]))
    chave_na_lousa(q)
    pau(m, (-20, 30.4, -0.8), (40, 2, 3), "moldura_a", MADEIRA), pau(m, (-20, 10.6, -0.8), (40, 2, 3), "moldura_b", MADEIRA)
    for x in (-20, 18):
        pau(m, (x, 12, -0.7), (2, 19, 3), f"moldura{x}", tom(MADEIRA, -0.06))
    m.peca((9, 12.5, -1.9), (3, 1, 1), "giz", -0.15).pintar(GIZ, "liso"), m.peca((-12, 12.5, -2.2), (4, 1, 2), "apagador", -0.1).pintar("#8A5A86", "pano")

    # as bandeirinhas, penduradas da moldura: uma cor para cada um dos oito Bandos
    for i, cor in enumerate(list(ELEMENTOS.values())[:7] + ["#D9527A"]):
        b = m.peca((-20 + i * 5, 7.6, -0.3), (5, 3, 0), f"bandeira{i}")
        for y, (a, z) in enumerate(((0, 4), (1, 3), (2, 2))):
            for x in range(a, z + 1):
                b.ponto("frente", x, y, tom(cor, 0.16 - 0.1 * y))

    # a cabeça
    g = (0, 0, -4)
    saco(m.peca((-5, 36, -0.6), (10, 8, 8), "cabeca", 0, g, (0, 36, 3.4)))
    m.peca((-3.5, 35.4, 1), (7, 1, 5), "gola", 0.3).pintar(CORDA, "linho")
    aba = m.peca((-9, 43.2, -5.6), (18, 1, 18), "aba", 0, (4, 0, -6), (0, 43.6, 3.4))
    copa = m.peca((-5, 44, -1.6), (10, 4, 10), "copa", 0, (4, 0, -6), (0, 43.6, 3.4))
    fita = m.peca((-5, 44, -1.6), (10, 1, 10), "fita", 0.25, (4, 0, -6), (0, 43.6, 3.4))
    chapeu(aba, copa, fita)
    pena = m.peca((5.2, 43, 1), (3, 5, 0), "pena", 0, (0, 20, -24), (5.5, 44, 1))
    pena.desenho("frente", 0, 0, [".o.", "aoo", "roa", "rr.", ".r."], {"o": "#F2A93A", "a": "#E2572E", "r": "#A3231F"})
    for l in (-1, 1):                                                                    # palha escapando debaixo do chapéu
        palhas(m.peca((-6.6 if l < 0 else 5.2, 37.4, 1.6), (2, 6, 0), f"cabelo{l}", 0, g, (0, 36, 3.4)), "frente", 0, 0, 1, 5, 6, 40 + l, 1)


# ---------------------------------------------------------------- a taça

GALO = ["...v.v..",
        "..vvvvv.",
        "..eeee..",
        "bbeoee..",
        ".veeee..",
        ".veeeee."]


def taca(m, cor):
    """Uma taça de latão num pé de madeira, com o galo em relevo, duas asas de alça e a fita do elemento de quem deu o último golpe."""
    pe = m.peca((-5, 0, -5), (10, 3, 10), "pe").pintar(ESCURA, "madeira")
    for lado in ("frente", "tras", "direita", "esquerda"):
        for x in range(10):
            pe.ponto(lado, x, 0, tom(ESCURA, 0.24)), pe.ponto(lado, x, 2, tom(ESCURA, -0.3))
    m.peca((-4, 0.5, -5.3), (8, 2, 1), "chapa", -0.05).pintar(LATAO, "metal")
    m.peca((-3, 3, -3), (6, 1, 6), "sola").pintar(OURO, "metal")
    m.peca((-1, 4, -1), (2, 3, 2), "haste").pintar(OURO, "metal")
    m.peca((-2, 5, -2), (4, 1, 4), "no", 0.1).pintar(tom(OURO, 0.1), "metal")
    f = m.peca((-2, 5, -2), (4, 1, 4), "fita", 0.45).pintar(cor, "pano")
    for x in range(4):
        f.ponto("frente", x, 0, tom(cor, 0.2 if x % 2 else 0))
    for i, (x, g) in enumerate(((-2.6, -16), (0.2, 14))):                                  # as duas pontas da fita, caídas na frente do pé
        p = m.peca((x, 1.2, -2.9), (2, 5, 0), f"ponta{i}", 0, (14, 0, g), (0, 6, -2.4))
        p.pintar(cor, "pano", "frente").ponto("frente", 0 if i else 1, 4, None)
    m.peca((-3, 7, -3), (6, 1, 6), "fundo").pintar(tom(OURO, -0.1), "metal")
    b = m.peca((-4, 8, -4), (8, 7, 8), "bojo").pintar(tom(OURO, -0.06), "metal")
    b.pintar(tom(OURO, -0.22), "liso", "frente", x0=1, y0=1, x1=6)
    b.desenho("frente", 0, 1, GALO, {"v": "#C23A2C", "e": "#FFF0BE", "b": "#F39A2B", "o": BOTAO})
    r = m.peca((-5, 14.6, -5), (10, 1, 10), "beira").pintar(tom(OURO, 0.14), "metal")
    for x in range(1, 9):                                                                  # o fundo escuro da boca
        for z in range(1, 9):
            r.ponto("cima", x, z, tom(OURO, -0.62 if 2 <= x <= 7 and 2 <= z <= 7 else -0.4))
    asa = ["yy....", "ayyy..", ".aayyy", ".yaaay", "..yyaa", "...aaa"]
    for l in (-1, 1):
        q = m.peca((-10 if l < 0 else 4, 8.6, 0), (6, 6, 0), f"asa{l}", 0, (0, 7 * l, 6 * l), (4 * l, 11, 0))
        linhas = asa if l < 0 else [x[::-1] for x in asa]
        q.desenho("frente", 0, 0, linhas, {"y": tom(OURO, 0.3), "a": tom(OURO, -0.18)})


# ---------------------------------------------------------------- o espantalho que luta

def boneco():
    """No lugar de quem não está ali fica um espantalho do tamanho de gente, com a mesma cara do grande."""
    k = Boneco("copa_0")
    c = k.corpo(tronco=(8, 12, 4), braco=(4, 12, 4), cabeca=(10, 8, 8))
    saco(c["cabeca"])
    xadrez(c["corpo"])
    remendo(c["corpo"], "frente", 1, 6, 3, 3, REMENDO[0]), remendo(c["corpo"], "tras", 3, 3, 4, 4, REMENDO[1])
    for i, n in enumerate(("bd", "be")):
        xadrez(c[n])
        c[n].pintar(PALHA, "palha", y0=9, y1=11), c[n].linha(8, tom(CORDA, 0.1)), remendo(c[n], "frente", 1, 3, 3, 3, REMENDO[2 + i])
        for lado in ("frente", "tras", "direita", "esquerda"):
            c[n].franja(lado, sorte=i * 7 + len(lado), maximo=2)
    for i, n in enumerate(("pd", "pe")):
        c[n].pintar("#7A5A3C", "pano"), c[n].pintar(PALHA, "palha", y0=9, y1=11), c[n].linha(8, tom(CORDA, 0.1))
        remendo(c[n], "frente", 1 if i else 0, 4 if i else 1, 3, 3, REMENDO[4 if i else 0])
        for lado in ("frente", "tras", "direita", "esquerda"):
            c[n].franja(lado, sorte=40 + i * 7 + len(lado), maximo=1)
    k.caixa("body", (-4, 13, -2), (8, 1, 4), "corda", 0.35).pintar(CORDA, "linho")
    k.caixa("head", (-3.5, 23.5, -2.5), (7, 1, 5), "gola", 0.3).pintar(CORDA, "linho")
    aba, copa, fita = (k.caixa("hat", o, t, n, i, (-4, 0, 5), (0, 31.4, 0)) for o, t, n, i in
                       (((-8, 31.2, -8), (16, 1, 16), "aba", 0), ((-5, 32, -5), (10, 4, 10), "copa", 0), ((-5, 32, -5), (10, 1, 10), "fita", 0.25)))
    chapeu(aba, copa, fita)
    pena = k.caixa("hat", (5, 31, -1), (3, 5, 0), "pena", 0, (0, 20, -24), (5.5, 32, -1))
    pena.desenho("frente", 0, 0, [".o.", "aoo", "roa", "rr.", ".r."], {"o": "#F2A93A", "a": "#E2572E", "r": "#A3231F"})
    for l in (-1, 1):
        palhas(k.caixa("head", (-6.4 if l < 0 else 5, 25, 1), (2, 6, 0), f"cabelo{l}"), "frente", 0, 0, 1, 5, 6, 40 + l, 1)
    return k


# ---------------------------------------------------------------- os rostos

LADO_DO_ROSTO, ABAIXO_DO_QUEIXO = 32, 1.6
LUZ = 0.78  # a tela é de madeira escura: todo retrato recebe a mesma luz, para os traços de cada um aparecerem


def rosto_na_tela(k, escala=2.7):
    """A cabeça de alguém, um pouco de lado, num quadradinho de fundo vazio, com o queixo sempre no mesmo lugar. Trança e barba compridas saem
    cortadas ali; quem tem chapéu grande aparece menor, para caber."""
    geo = k.geo()
    fica = {"head"}
    for o in geo["minecraft:geometry"][0]["bones"]:
        if o.get("parent") in fica:
            fica.add(o["name"])
        if o["name"] not in fica:
            o.pop("cubes", None)
    faces, tex = render_geo.faces_do_modelo(geo, {}), np.asarray(k.img).astype(np.float32)
    V = render_geo.rot(-6, 0, 0) @ render_geo.rot(0, 18, 0)
    pontos = [V @ q for P, _, _ in faces for q in [*P, P[1] + P[2] - P[0]]]
    queixo, x0, y0 = V @ np.array((0, k.topo, 0)), min(-q[0] for q in pontos), min(-q[1] for q in pontos)
    alto = -queixo[1] - y0 + ABAIXO_DO_QUEIXO
    lado = 2 * max(abs(-q[0] + queixo[0]) for q in pontos if q[1] > queixo[1] + 1)
    s = min(escala, LADO_DO_ROSTO / alto, LADO_DO_ROSTO / lado)
    preto, branco = (np.asarray(render_geo.desenhar(faces, tex, 18, -6, s, f, 0)).astype(np.float32) for f in ((0, 0, 0), (255, 255, 255)))
    alfa = 1 - (branco - preto).mean(axis=2) / 255
    cor = np.where(alfa[..., None] > 0.02, preto / np.maximum(alfa[..., None], 0.02), 0)
    cor = 255 * (cor.clip(0, 255) / 255) ** LUZ
    im = Image.fromarray(np.dstack([cor.clip(0, 255), np.where(alfa > 0.5, 255, 0)]).astype(np.uint8), "RGBA")
    t = Image.new("RGBA", (LADO_DO_ROSTO, LADO_DO_ROSTO))
    t.paste(im, (round(LADO_DO_ROSTO / 2 - (-queixo[0] - x0) * s), round(LADO_DO_ROSTO - alto * s)))
    return t


def gente_toda():
    """(nome do desenho, a pessoa) de todos os povos do mundo e da gente de sempre."""
    for f in sorted((RECURSOS.parent.parent / "galetocraft_dados/povos").glob("*.json")):
        yield from ((p.nome, p) for p in roupeiro.gente(f.stem))
    for v in range(6 + len(gente_do_povo.VIZINHOS)):
        yield f"morador_{v}", gente_do_povo.POVO["morador"](v)


# ---------------------------------------------------------------- tudo

def grande():
    m = Movel("espantalho_da_copa", 256)
    espantalho_da_copa(m)
    return m


def modelo_grande(m):
    """Como Movel.bloco, para três blocos de altura."""
    num = 16
    for o in m.ossos["movel"]["cubes"]:
        o["origin"][1] -= num
        if "pivot" in o:
            o["pivot"][1] -= num
    modelo = m.bloco("galetocraft:block/copa/espantalho")
    for o in m.ossos["movel"]["cubes"]:
        o["origin"][1] += num
        if "pivot" in o:
            o["pivot"][1] += num
    return modelo


def a_taca(elemento):
    m = Movel("taca", 64)
    taca(m, ELEMENTOS[elemento])
    return m


def _escrever(onde, dado):
    onde.parent.mkdir(parents=True, exist_ok=True)
    onde.write_text(json.dumps(dado, separators=(",", ":")) + "\n", encoding="utf-8")


def gravar():
    modelos, texturas, itens = RECURSOS / "models/block/copa", RECURSOS / "textures/block/copa", RECURSOS / "items"
    texturas.mkdir(parents=True, exist_ok=True)
    m = grande()
    modelo = modelo_grande(m)
    modelo["display"] = {"gui": {"rotation": [14, 208, 0], "translation": [0, 0, 0], "scale": [0.32, 0.32, 0.32]}, "ground": {"scale": [0.2, 0.2, 0.2]},
                         "firstperson_righthand": {"rotation": [0, 160, 0], "scale": [0.22, 0.22, 0.22]}}
    _escrever(modelos / "espantalho.json", modelo)
    m.img.save(texturas / "espantalho.png", optimize=True)
    _escrever(modelos / "vazio.json", {"textures": {"particle": "minecraft:block/hay_block_side"}})
    lados = {"north": 0, "east": 90, "south": 180, "west": 270}
    v = {}
    for lado, y in lados.items():
        for parte in range(9):
            v[f"facing={lado},parte={parte}"] = {"model": "galetocraft:block/copa/" + ("espantalho" if parte == 4 else "vazio"), **({"y": y} if y and parte == 4 else {})}
    _escrever(RECURSOS / "blockstates/copa_dos_espantalhos.json", {"variants": v})
    _escrever(itens / "copa_dos_espantalhos.json", {"model": {"type": "minecraft:model", "model": "galetocraft:block/copa/espantalho"}})

    v, casos = {}, []
    for i, e in enumerate(ELEMENTOS):
        t = a_taca(e)
        nome = "taca" if e == "neutro" else f"taca_{e}"
        t.img.save(texturas / f"{nome}.png", optimize=True)
        if e == "neutro":
            b = t.bloco("galetocraft:block/copa/taca")
            b["display"]["gui"] = {"rotation": [18, 204, 0], "translation": [0, 0.2, 0], "scale": [0.86, 0.86, 0.86]}
            b["display"]["firstperson_righthand"] = {"rotation": [0, 160, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]}
            b["display"]["thirdperson_righthand"] = {"rotation": [60, 180, 0], "translation": [0, 2.5, 1], "scale": [0.5, 0.5, 0.5]}
            b["display"].pop("firstperson_lefthand", None)
            _escrever(modelos / "taca.json", b)
        else:
            _escrever(modelos / f"{nome}.json", {"parent": "galetocraft:block/copa/taca", "textures": {"particle": f"galetocraft:block/copa/{nome}", "movel": f"galetocraft:block/copa/{nome}"}})
            casos.append({"when": e, "model": {"type": "minecraft:model", "model": f"galetocraft:block/copa/{nome}"}})
        for lado, y in lados.items():
            v[f"facing={lado},fita={e}"] = {"model": f"galetocraft:block/copa/{nome}", **({"y": y} if y else {})}
    _escrever(RECURSOS / "blockstates/taca_da_copa.json", {"variants": v})
    _escrever(itens / "taca_da_copa.json", {"model": {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "fita", "cases": casos,
                                                      "fallback": {"type": "minecraft:model", "model": "galetocraft:block/copa/taca"}}})

    boneco().salvar("povos")
    rostos = RECURSOS / "textures/gui/rosto"
    rostos.mkdir(parents=True, exist_ok=True)
    for velho in rostos.glob("*.png"):
        if not velho.name.startswith("trio_"):   # os do Trio são de gerar_trio.py
            velho.unlink()
    n = 0
    for nome, p in gente_toda():
        rosto_na_tela(p).save(rostos / f"{nome}.png", optimize=True)
        n += 1
    rosto_na_tela(boneco()).save(rostos / "copa_0.png", optimize=True)
    print("o espantalho, a taça de", len(ELEMENTOS), "fitas, o boneco e", n + 1, "rostos")


def ver(pasta):
    pasta = Path(pasta)
    pasta.mkdir(parents=True, exist_ok=True)
    fundo = (150, 176, 140)
    m = grande()
    faces, tex = faces_do_bloco(modelo_grande(m), m.lado), np.asarray(m.img).astype(np.float32)
    juntar([render_geo.desenhar(faces, tex, y, p, 9, fundo) for y, p in ((0, 0), (32, -14), (180, -10))]).save(pasta / "espantalho.png")
    ims = []
    for e in ("fogo", "agua", "eletrico", "neutro"):
        t = a_taca(e)
        faces, tex = faces_do_bloco(t.bloco("x"), t.lado), np.asarray(t.img).astype(np.float32)
        ims += [render_geo.desenhar(faces, tex, y, p, 14, fundo) for y, p in (((0, 0), (32, -22)) if e == "fogo" else ((28, -16),))]
    juntar(ims).save(pasta / "taca.png")
    b = boneco()
    juntar([b.vista(y, p, 11, roupeiro.BRACO) for y, p in ((0, 0), (32, -12), (180, 0))]).save(pasta / "boneco.png")
    todos = [("copa_0", b), *gente_toda()]
    folha = Image.new("RGB", (14 * 72, -(-len(todos) // 14) * 72), (243, 232, 204))
    for i, (_, p) in enumerate(todos):
        r = rosto_na_tela(p).resize((64, 64), Image.NEAREST)
        folha.paste(r, (i % 14 * 72 + 4, i // 14 * 72 + 4), r)
    folha.save(pasta / "rostos.png")


def juntar(ims, fundo=(150, 176, 140)):
    f = Image.new("RGB", (sum(i.width for i in ims), max(i.height for i in ims)), fundo)
    x = 0
    for i in ims:
        f.paste(i, (x, f.height - i.height))
        x += i.width
    return f


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "--ver":
        ver(sys.argv[2])
    else:
        gravar()
