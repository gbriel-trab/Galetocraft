"""O quadro de pedidos e as coisas que a gente das vilas pede para um galeto resolver.

    python3 ferramentas/gerar_pedidos.py                      grava models/block/pedidos, textures/block/pedidos, items/pedidos e os estados
    python3 ferramentas/gerar_pedidos.py --ver FOLHA.png [coisa…]  só desenha a folha de conferência (antes e depois, lado a lado)

Cada coisa tem dois desenhos: como está quando alguém pede ajuda e como fica depois do serviço. A frente é -z. Nenhuma leva letra, e
nenhuma é de um povo só: a mesma coisa aparece no largo de qualquer vila do mundo.
"""
import json
import sys
from pathlib import Path

from PIL import Image

import render_geo
from gente import FACES, LADOS, RECURSOS, tom
from gerar_bancas import ACO, FERRO, LATAO, monte, saco
from gerar_postos import (BAMBU, CASCA, CLARA, CORDA, CREME, ESCURA, FOLHA, MADEIRA, OURO, PEDRA, PEDRA_NOVA, TERRA, TIJOLO, VERMELHO, agua, bambu, cesto,
                          moita, pau, pedra, tora)
from moveis import Movel, faces_do_bloco

BARRO, FOGO = "#C58358", ["#FFD34D", "#FF9A2E", "#F2642A", "#FFF0A0"]
FLORES = ["#E2574C", "#F2C038", "#F4F1E4", "#C86BC0", "#5C8FD6"]


def brasa(q, lado, x0, y0, linhas):
    """Fogo que brilha: 'a' amarelo, 'l' laranja, 'v' vermelho, 'c' quase branco."""
    q.desenho(lado, x0, y0, linhas, {"a": FOGO[0], "l": FOGO[1], "v": FOGO[2], "c": FOGO[3]}, brilha="alvc")


def flor(m, x, z, y, alto, cor, nome, murcha=False, g=0):
    verde = "#8C7A3E" if murcha else FOLHA
    q = m.peca((x, y, z), (1, alto, 1), f"{nome}_caule", -0.3, (0, 0, g), (x + 0.5, y, z + 0.5)).pintar(verde, "liso")
    f = m.peca((x - 1, y + alto - (1.6 if murcha else 0.4), z - 1), (3, 2, 3), f"{nome}_flor", -0.35, (28 if murcha else 0, 20, g), (x + 0.5, y + alto, z + 0.5))
    f.pintar(tom("#9B7B52", 0.05) if murcha else cor, "pena")
    f.ponto("cima", 1, 1, "#6A5233" if murcha else tom(OURO, 0.2))
    return q


def balaustre(m, x, z, alto, nome, cor=ESCURA):
    return pau(m, (x, 0, z), (1, alto, 1), nome, cor)


# ---------------------------------------------------------------- os elementos

def forno(m, f):
    pedra(m, (-7, 0, -5), (14, 4, 12), "base"), pau(m, (-6, 4, -8), (12, 1, 4), "beirada", MADEIRA)
    for i, (x, y, z, w, h, d) in enumerate(((-6, 4, -4, 12, 5, 11), (-5, 9, -3, 10, 3, 9), (-3, 12, -1, 6, 1, 5))):
        q = m.peca((x, y, z), (w, h, d), f"domo{i}").pintar(tom(BARRO, 0.05 * i), "pedra")
        for lado in LADOS:
            a, b = q.medida(lado)
            for _ in range(a * b // 12):
                q.ponto(lado, q.r.randrange(a), q.r.randrange(b), tom(BARRO, -0.2))
    m.peca((1, 12, 1), (3, 4, 3), "chamine").pintar(TIJOLO, "pedra").pintar("#2A1E1A", "liso", "cima")
    b = m.peca((-3, 4, -5), (6, 5, 1), "boca").pintar("#241814", "liso")
    b.desenho("frente", 0, 0, ["tttttt", "t....t", "t....t", "t....t", "t....t"], {"t": TIJOLO})
    if f:
        brasa(b, "frente", 1, 1, [".aa.", "alla", "lvvl", "vccv"])
        for i, x in enumerate((-5, -1, 3)):
            p = m.peca((x, 5, -7.6), (3, 2, 3), f"pao{i}", -0.1).pintar("#D9994A", "couro")
            p.linha(0, "#EBC27C"), p.ponto("cima", 1, 1, "#F5DEA6")
    else:
        tora(m, (-5, 5, -7), (7, 2, 2), "lenha", (0, 14, 0), (0, 5, -6)), m.peca((3, 5, -7), (3, 1, 3), "cinza", -0.1).pintar("#77716C", "pedra")


def cisterna(m, f):
    c = "#9C5B3E"
    m.peca((-4, 0, -4), (8, 2, 8), "pe").pintar(tom(c, -0.15), "pedra")
    q = m.peca((-6, 2, -6), (12, 8, 12), "bojo").pintar(c, "pedra")
    m.peca((-7, 4, -5), (14, 4, 10), "barriga").pintar(c, "pedra"), m.peca((-5, 4, -7), (10, 4, 14), "barriga2").pintar(c, "pedra")
    for n in ("barriga", "barriga2", "bojo"):
        m.caixas[n].linha(1, CREME, passo=2), m.caixas[n].linha(2, tom(c, -0.35))
    m.peca((-5, 10, -5), (10, 2, 10), "gola").pintar(tom(c, 0.1), "pedra")
    for i, (x, z, w, d) in enumerate(((-6, -6, 12, 2), (-6, 4, 12, 2), (-6, -4, 2, 8), (4, -4, 2, 8))):
        m.peca((x, 12, z), (w, 2, d), f"beira{i}").pintar(tom(c, 0.18), "pedra")
    dentro = m.peca((-4, 11.4 if f else 9, -4), (8, 1, 8), "dentro")
    if f:
        agua(dentro, FACES)
        dentro.caixa = None
        m.peca((-3, 12.3, -1), (4, 0, 4), "folha").desenho("cima", 0, 0, [".vv.", "vvvv", "v.vv", ".vv."], {"v": FOLHA})
        flor_ = m.peca((-1.6, 12.4, 0), (2, 1, 2), "nenufar", -0.1).pintar("#F2A7C3", "pena")
        flor_.ponto("cima", 0, 0, OURO)
        for i, (x, z) in enumerate(((-7.2, -2), (5.6, -7.1))):
            agua(m.peca((x, 7, z), (1, 5, 1), f"pingo{i}", -0.2))
    else:
        dentro.pintar("#2B1C16", "liso")
        q.desenho("frente", 7, 2, ["r..", ".r.", ".rr", "r..", ".r."], {"r": "#4A281B"}), m.caixas["barriga2"].desenho("frente", 6, 0, ["r.", ".r", "r.", ".r"], {"r": "#4A281B"})
        m.peca((-7, 0, -8), (4, 3, 3), "balde", 0, (0, 0, 78), (-5, 1, -7)).pintar(MADEIRA, "madeira").linha(1, FERRO)


def muda(m, f):
    m.peca((-4, 0, -4), (8, 6, 8), "vaso").pintar(BARRO, "pedra").linha(3, tom(BARRO, 0.25), passo=2)
    m.peca((-5, 6, -5), (10, 2, 10), "beira").pintar(tom(BARRO, 0.12), "pedra").pintar(TERRA, "pedra", "cima", 1, 1, 8, 8)
    if f:
        tora(m, (-1, 8, -1), (2, 5, 2), "tronco")
        moita(m, -5, 12, -5, 10, 6, 10, "copa"), moita(m, -3, 17, -3, 6, 3, 6, "alto", tom(FOLHA, 0.12))
        for i, (x, y, z) in enumerate(((-5.6, 14, -3), (-1, 15, -5.7), (3, 13, -5.6), (4.7, 15, 1), (-2, 19.4, 0), (1.5, 18, -3.6))):
            m.peca((x, y, z), (2, 2, 2), f"flor{i}", -0.3).pintar(FLORES[i % 5], "pena")
    else:
        pau(m, (-0.5, 8, -0.5), (1, 5, 1), "caule", "#8A8245", (0, 0, 12), (0, 8, 0)), pau(m, (-2.4, 12, -0.5), (3, 1, 1), "ponta", "#8A8245", (0, 0, 26), (-1, 12, 0))
        for i, (x, y, g) in enumerate(((-4, 10.4, 40), (1, 9.6, -46), (-5.4, 8.8, 64))):
            m.peca((x, y, -1), (3, 1, 2), f"folha{i}", -0.2, (0, 0, g), (x + 1.5, y, 0)).pintar("#A79A4E", "cabelo")


def buraco(m, f):
    q = m.peca((-7, 0, -7), (14, 1, 14), "chao", -0.02).pintar("#8B8178", "pedra")
    pedras = ((-8, -4, 3, 3), (-6, -8, 4, 3), (-1, -8, 4, 2), (4, -7, 3, 4), (5.6, -2, 2, 4), (4, 4, 4, 3), (-1, 6, 4, 2), (-6, 5, 4, 3), (-8, 1, 2, 4))
    if f:
        for x in range(14):
            for z in range(14):
                beira = (x + (z // 4 % 2) * 2) % 5 == 0 or z % 4 == 0
                q.ponto("cima", x, z, tom("#B7AC9E", -0.32 if beira else q.r.uniform(-0.08, 0.1)))
        for i, (x, z) in enumerate(((-7, 5), (6, -6))):
            flor(m, x, z, 0.6, 4, FLORES[i], f"flor{i}")
        m.peca((3, 0.8, 3), (4, 2, 2), "soquete", 0, (0, 30, 0), (5, 1, 4)).pintar(FERRO, "metal"), pau(m, (4.6, 2.6, 3.6), (1, 9, 1), "cabo", CLARA, (-14, 30, 10), (5, 2.6, 4))
    else:
        for x in range(14):
            for z in range(14):
                d = ((x - 6.5) ** 2 + (z - 6.5) ** 2) ** 0.5 + ((x * 7 + z * 5) % 3) * 0.5
                q.ponto("cima", x, z, "#120D0B" if d < 4.2 else "#2B1F19" if d < 5.6 else "#5A463A" if d < 6.8 else None)
        for i, (x, z, w, d) in enumerate(pedras):
            pedra(m, (x, 0, z), (w, 1 + i % 2, d), f"pedra{i}", tom("#A39B90", -0.08 * (i % 3)), (0, 17 * i % 40 - 20, 0), (x + w / 2, 0, z + d / 2))
        pau(m, (5, 0, 5), (1, 11, 1), "estaca", CLARA, (0, 0, -7), (5.5, 0, 5.5))
        b = m.peca((0.4, 8, 5.3), (5, 3, 0), "bandeira", 0, (0, 0, -7), (5.5, 0, 5.5))
        for lado in ("frente", "tras"):
            b.pintar(VERMELHO, "pano", lado).pintar(CREME, "pano", lado, 0, 1, 99, 1)


def varal(m, f):
    for x in (-8, 7):
        bambu(m, (x, 0, 0), (1, 15, 1), f"vara{x}"), pau(m, (x - 0.5, 0, -1), (2, 1, 3), f"pe{x}", ESCURA)
    m.peca((-7, 13.4, 0), (14, 1, 1), "corda", -0.3).pintar(CORDA, "palha")
    panos = ((-6.6, 4, 8, "#D8574B"), (-2, 5, 10, "#F0E6CC"), (3.4, 3, 7, "#4C86B8"))
    for i, (x, w, h, cor) in enumerate(panos):
        c = cor if f else tom(cor, -0.34)
        q = m.peca((x, 13.6 - h, 0.4), (w, h, 0), f"pano{i}", 0, ((-58, -70, -48)[i] if f else 0, 0, 0), (0, 13.6, 0.4))
        for lado in ("frente", "tras"):
            q.pintar(c, "pano", lado), q.pintar(tom(c, 0.3 if f else -0.18), "pano", lado, 0, h - 2, 99, h - 2)
        for p in (x, x + w - 1):
            m.peca((p, 13, -0.2), (1, 2, 1), f"prendedor{p}", -0.15).pintar(CLARA, "madeira")
        if not f:
            for k in range(2):
                agua(m.peca((x + k * 2 + 0.3, 13.6 - h - 2.5 - k, 0), (1, 1, 1), f"gota{i}{k}", -0.25), FACES, 0.2)
    if f:
        cesto(m, -3, 0, -7, 6, 4, 5, ["#F0E6CC", "#4C86B8", "#D8574B"], "cesta")
    else:
        p = m.peca((-6, 0, -3), (12, 0, 7), "poca")
        for x in range(12):
            for z in range(7):
                if ((x - 5.5) / 6) ** 2 + ((z - 3) / 3.5) ** 2 < 1:
                    p.ponto("cima", x, z, tom("#5FA3C4", 0.2 if (x + z) % 4 == 0 else -0.06))


def luminaria(m, f):
    pedra(m, (-3, 0, -3), (6, 2, 6), "pe"), pau(m, (-1, 2, -1), (2, 16, 2), "poste", ESCURA)
    pau(m, (-1, 16, -7), (2, 1, 7), "braco", ESCURA), pau(m, (-0.5, 12, -3.4), (1, 5, 1), "mao", ESCURA, (45, 0, 0), (0, 14, -3))
    m.peca((-0.5, 14, -6), (1, 2, 1), "gancho", -0.2).pintar(FERRO, "metal")
    m.peca((-3, 13, -8), (6, 1, 6), "tampa").pintar(FERRO, "metal"), m.peca((-3, 6, -8), (6, 1, 6), "fundo").pintar(FERRO, "metal")
    v = m.peca((-2, 7, -7), (4, 6, 4), "vidro", 0.3)
    if f:
        v.pintar("#FFD766", "liso", k=0.1, brilha=True)
        for lado in LADOS:
            v.desenho(lado, 1, 1, [".c.", "cac", "ala", "lvl"], {"a": FOGO[0], "l": FOGO[1], "v": FOGO[2], "c": "#FFFBE0"}, brilha="alvc")
        for i, (x, y, z) in enumerate(((-5, 9, -6), (4, 11, -5), (3, 8, -9))):
            m.peca((x, y, z), (1, 1, 1), f"mariposa{i}", -0.2, (0, 30, 40), (x, y, z)).pintar(CREME, "pena")
    else:
        v.pintar("#6E7F86", "liso", k=0.1)
        for lado in LADOS:
            v.desenho(lado, 0, 0, ["..b.", ".b..", "...."], {"b": "#A9BBC1"})
    for x in (-3, 2):
        for z in (-8, -3):
            m.peca((x, 7, z), (1, 6, 1), f"grade{x}{z}", -0.1).pintar(FERRO, "metal")


# ---------------------------------------------------------------- os trabalhos

def toras(m, f):
    if not f:
        for i, (x, y, z, g) in enumerate(((-7, 0, -4, 6), (-7, 0, 0, -4), (-6, 0, 4, 3), (-6, 3, -2, -7), (-7, 3, 2, 5), (-6, 6, 0, -3))):
            tora(m, (x, y, z), (13, 3, 3), f"tora{i}", (0, g, 0), (0, y, z + 1.5))
        pau(m, (4, 5, -7), (1, 9, 1), "cabo", CLARA, (-30, 0, 12), (4.5, 5, -6)), m.peca((2.6, 5, -8), (4, 3, 1), "lamina", 0, (-30, 0, 12), (4.5, 5, -6)).pintar(ACO, "metal")
        return
    for x in (-8, 7):
        for z in (-3, 3):
            pau(m, (x, 0, z), (1, 12, 1), f"mourao{x}{z}", ESCURA)
    for y in range(4):
        for i in range(5):
            x = -6.8 + i * 2.8
            q = m.peca((x, y * 2.7, -4 + (i + y) % 2 * 0.6), (2, 2, 8), f"acha{y}{i}", 0.3).pintar(CASCA, "madeira")
            for lado in ("frente", "tras"):
                q.pintar(tom(CLARA, 0.05 * ((i + y) % 3 - 1)), "madeira", lado)
            if y == 3 or (i + y) % 2:
                q.pintar(CLARA, "madeira", "cima")


def roda_de_carro(m, x, z, nome, lado_z=False):
    q = m.peca((x, 0, z), (1, 9, 9), nome).pintar(None or MADEIRA, "madeira")
    for lado in ("direita", "esquerda"):
        for a in range(9):
            for b in range(9):
                d = ((a - 4) ** 2 + (b - 4) ** 2) ** 0.5
                raio = a == 4 or b == 4
                q.ponto(lado, a, b, None if d > 4.6 else ESCURA if d > 3.4 else OURO if d < 1.2 else CLARA if raio else None)
    for lado in ("frente", "tras", "cima", "baixo"):
        w, h = q.medida(lado)
        for a in range(w):
            for b in range(h):
                q.ponto(lado, a, b, ESCURA if 3 <= (b if lado in ("frente", "tras") else (b if w == 1 else a)) <= 5 else None)


def carroca(m, f):
    for x in (-8, 7):
        roda_de_carro(m, x, -3, f"roda{x}")
    pau(m, (-7, 4, 1), (14, 1, 1), "eixo", ESCURA)
    for i in range(4):
        pau(m, (-6 + i * 3, 6, -7), (3, 1, 14), f"tabua{i}", (MADEIRA, CLARA)[i % 2])
    for x in (-6, 5):
        pau(m, (x, 7, -7), (1, 3, 14), f"lado{x}", MADEIRA), pau(m, (x, 5, -16), (1, 1, 10), f"varal{x}", ESCURA, (10, 0, 0), (x, 6, -7))
    pau(m, (-5, 7, 6), (10, 3, 1), "fundo", MADEIRA)
    if f:
        pau(m, (-4, 7, -2), (3, 1, 1), "sobra", CORDA)
        for i, (x, y, w) in enumerate(((9, 0, 6), (9.5, 6, 5))):
            q = m.peca((x, y, 0), (w, w, w), f"caixa{i}", -0.05, (0, 8 * i, 0), (12, 0, 3)).pintar(CLARA, "madeira")
            for lado in FACES:
                q.desenho(lado, 0, 0, ["e" * w] + ["e" + "." * (w - 2) + "e"] * (w - 2) + ["e" * w], {"e": MADEIRA})
        return
    for i, (x, y, z, w) in enumerate(((-5, 7, -1, 6), (1, 7, 0, 5), (-3, 13, 0, 5))):
        q = m.peca((x, y, z), (w, w, w), f"caixa{i}", -0.05, (0, 5 * i - 4, 0), (x + w / 2, y, z + w / 2)).pintar(CLARA, "madeira")
        for lado in FACES:
            q.desenho(lado, 0, 0, ["e" * w] + ["e" + "." * (w - 2) + "e"] * (w - 2) + ["e" * w], {"e": MADEIRA})
    saco(m, -1, 7, -6, ["#D9B65A", "#C9A24A"], 5, 5, 5, nome="saco0"), saco(m, 2, 12, 0, ["#7A5236"], 4, 5, 4, "#B98B5C", nome="saco1")


def _tijolos(q, claro=0.0):
    for lado in FACES:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                junta = y % 3 == 2 or (x + (y // 3 % 2) * 3) % 6 == 5
                q.ponto(lado, x, y, tom("#D8CDBB", -0.05) if junta else tom(TIJOLO, claro + ((x // 6 + y // 3) % 3 - 1) * 0.09))


def parede(m, f):
    if f:
        for i, (x, y, w, h) in enumerate(((-8, 0, 16, 5), (-8, 5, 5, 6), (3, 5, 5, 6), (-8, 11, 16, 3))):
            _tijolos(m.peca((x, y, -2), (w, h, 4), f"muro{i}"))
        pau(m, (-9, 14, -3), (18, 1, 6), "capa", CLARA)
        for x in (-3, 2):
            pau(m, (x, 5, -2.4), (1, 6, 5), f"batente{x}", CREME)
        pau(m, (-3, 5, -4), (6, 1, 7), "peitoril", CREME)
        for i, x in enumerate((-2.4, -0.4, 1.4)):
            flor(m, x, -3.4, 6, 3, FLORES[i], f"flor{i}")
        return
    for i, (x, w, h) in enumerate(((-8, 5, 10), (-3, 5, 7), (2, 3, 5), (5, 3, 2))):
        _tijolos(m.peca((x, 0, -2), (w, h, 4), f"muro{i}"))
    for i, (x, y, z, g) in enumerate(((3, 0, -7, 14), (5.4, 0, -6, -22), (4, 2, -6.4, 6))):
        _tijolos(m.peca((x, y, z), (4, 2, 2), f"tijolo{i}", 0, (0, g, 0), (x + 2, y, z + 1)))
    m.peca((-7, 0, -8), (4, 4, 4), "balde").pintar(FERRO, "metal").pintar("#CFC6B8", "pedra", "cima")
    m.peca((-2, 7, -3), (3, 1, 2), "colher", -0.2, (0, 20, 0), (0, 7, -2)).pintar(ACO, "metal"), pau(m, (0.8, 7.2, -3), (2, 1, 1), "cabo", ESCURA, (0, 20, 0), (0, 7, -2))


def pedregulho(m, f):
    cor = "#87847F"
    if not f:
        for i, (x, y, z, w, h, d, g) in enumerate(((-7, 0, -6, 14, 8, 12, 0), (-5, 8, -4, 10, 4, 9, 6), (-3, 11, -3, 6, 2, 5, -8), (-8, 1, -3, 2, 5, 7, 0), (6, 0, -4, 3, 6, 6, 5))):
            pedra(m, (x, y, z), (w, h, d), f"rocha{i}", tom(cor, 0.04 * (i % 3)), (0, g, 0), (0, y, 0))
        for i, (x, y, z, w, d) in enumerate(((-6, 8, -5, 5, 3), (1, 11.9, -2, 4, 4))):
            m.peca((x, y, z), (w, 1, d), f"musgo{i}", 0.1).pintar("#66803F", "cabelo")
        return
    for i, (x, y, z, w, h, d) in enumerate(((-7, 0, -3, 5, 3, 5), (-2, 0, 1, 6, 4, 5), (3, 0, -5, 4, 2, 4), (-3, 0, -7, 3, 2, 3), (-1, 4, 2, 3, 2, 3), (-7, 3, -2, 3, 1, 3), (5, 0, 2, 2, 2, 3))):
        pedra(m, (x, y, z), (w, h, d), f"caco{i}", tom(cor, 0.05), (0, 23 * i % 50 - 25, 0), (x + w / 2, y, z + d / 2), nova=("cima", "frente"))
    for i, (x, z, h, g) in enumerate(((-1, -3, 4, -12), (0.6, -2.4, 6, 6), (2, -3.4, 3, 20))):
        q = m.peca((x, 0, z), (1, h, 1), f"cristal{i}", 0.3, (0, 0, g), (x, 0, z)).pintar("#8FD8E8", "vidro" if False else "liso")
        q.linha(0, "#E6FBFF", brilha=True)
    pau(m, (5, 0, -7), (1, 12, 1), "cabo", CLARA, (-24, 0, 18), (5.5, 0, -6.5)), m.peca((1.4, 11, -7.2), (8, 1, 1), "pico", 0.1, (-24, 0, 18), (5.5, 0, -6.5)).pintar(ACO, "metal")


def _peixe(m, x, y, z, nome, cor, giro, pivo):
    q = m.peca((x, y, z), (5, 2, 1), nome, 0.1, giro, pivo).pintar(cor, "pena").linha(0, tom(cor, -0.25))
    q.ponto("frente", 4, 0, "#1C1C1C"), q.ponto("tras", 0, 0, "#1C1C1C")
    r = m.peca((x - 2, y - 0.5, z + 0.5), (2, 3, 0), f"{nome}_rabo", 0, giro, pivo)
    for lado in ("frente", "tras"):
        r.pintar(tom(cor, -0.2), "pena", lado)


def peixe(m, f):
    for y, i in ((0, -0.4), (3, 0.1), (6, -0.2)):
        q = m.peca((-6, y, -3), (9, 3, 9), f"barril{y}", i).pintar(MADEIRA, "madeira")
        for lado in LADOS:
            for x in range(2, 9, 3):
                for k in range(3):
                    q.ponto(lado, x, k, tom(MADEIRA, -0.3))
    for y in (1.6, 6.6):
        m.peca((-6, y, -3), (9, 1, 9), f"arco{y}", 0.2).pintar(FERRO, "metal")
    agua(m.peca((-5, 8.2, -2), (7, 1, 7), "agua", 0.1), ("cima",))
    if f:
        cesto(m, 2, 0, -8, 6, 4, 5, ["#D98A4A", "#8FB3C7"], "cesta", cheio=False)
        for i, (x, g, c) in enumerate(((2, 40, "#D98A4A"), (3.4, 70, "#8FB3C7"), (3, 105, "#E2B24C"))):
            _peixe(m, x, 4, -6 + i * 0.7, f"peixe{i}", c, (0, 0, g), (5, 4.4, -5.5))
        pau(m, (-7, 0, -5), (1, 15, 1), "vara", "#B98A44", (0, 0, -10), (-6.5, 0, -4.5))
    else:
        r = m.peca((-3, 9, 1), (4, 5, 0), "rabo", 0, (0, 30, 8), (-1, 9, 1))
        for lado in ("frente", "tras"):
            r.desenho(lado, 0, 0, ["r..r", "rrrr", ".rr.", ".rr.", ".rr."], {"r": "#D98A4A"})
        for i, (x, y, z) in enumerate(((-4, 11, -1), (1, 12, 2), (2, 10, -1), (-1, 14, 0))):
            agua(m.peca((x, y, z), (1, 1, 1), f"gota{i}", -0.1), FACES, 0.25)
        cesto(m, 2, 0, -8, 6, 4, 5, ["#5A3A22"], "cesta", cheio=False)


def _cama_de_terra(m, molhada=False):
    for i, (x, z, w, d) in enumerate(((-8, -7, 16, 1), (-8, 6, 16, 1), (-8, -6, 1, 12), (7, -6, 1, 12))):
        pau(m, (x, 0, z), (w, 4, d), f"tabua{i}", (MADEIRA, CLARA)[i % 2])
    c = tom(TERRA, -0.24 if molhada else 0.12)
    q = m.peca((-7, 0, -6), (14, 3, 12), "terra").pintar(c, "pedra", "cima")
    for x in range(14):
        for z in range(0, 12, 4):
            q.ponto("cima", x, z, tom(c, -0.25))
    return q


def canteiro(m, f):
    _cama_de_terra(m)
    if f:
        for i, (x, z) in enumerate(((-6, -5), (-1.5, -5), (3, -5))):          # repolhos na frente, cenouras no meio, milho atrás
            m.peca((x, 3, z), (4, 3, 4), f"repolho{i}").pintar("#8DBB5A", "cabelo").pintar("#C6DD8C", "cabelo", "cima", 1, 1, 2, 2)
            m.peca((x - 0.5, 3, z - 0.5), (5, 1, 5), f"folhas{i}").pintar("#5E9440", "cabelo")
        for i, x in enumerate((-6, -3, 0, 3, 5.6)):
            m.peca((x, 2.6, 0), (1, 1, 1), f"cenoura{i}", 0.3).pintar("#E8833A", "liso"), m.peca((x - 1, 3.6, -0.4), (3, 3, 2), f"rama{i}", -0.3).pintar("#6FA548", "cabelo")
        for i, x in enumerate((-5.6, -1.6, 2.4, 5.4)):
            m.peca((x, 3, 4), (1, 11, 1), f"pe{i}").pintar("#7BAA4A", "cabelo"), m.peca((x + 0.4, 8, 3.4), (2, 4, 2), f"espiga{i}", -0.2).pintar(OURO, "pena").pintar("#8DB357", "cabelo", LADOS, 0, 2)
        return
    for i, (x, z, g) in enumerate(((-6, -4, 10), (-2, 1, -14), (4, -3, 20), (2, 4, -8), (-5, 4, 6), (6, 1, 0))):
        for k in (0, 60, 120):
            q = m.peca((x, 3, z), (3, 3 + i % 3, 0), f"mato{i}{k}", 0, (0, g + k, 0), (x + 1.5, 3, z))
            for lado in ("frente", "tras"):
                w, h = q.medida(lado)
                for a in range(w):
                    for b in range(h):
                        if (a + b * 2 + k // 60) % 3 == 0 or b == h - 1:
                            q.ponto(lado, a, b, tom("#8E9048", 0.1 * (b % 2)))
    saco(m, 8.4, 0, -3, ["#D9B65A", "#E8D7A0"], 5, 5, 5, nome="sementes")


def flores(m, f):
    q = _cama_de_terra(m, f)
    lugares = [(-6, -5), (-2, -4), (2, -5), (5, -3), (-4, 0), (0, 0), (4, 1), (-6, 3), (-2, 4), (2, 4), (6, 4)]
    for i, (x, z) in enumerate(lugares):
        flor(m, x, z, 3, 5 + i * 3 % 4, FLORES[i % 5], f"flor{i}", murcha=not f, g=(18 if i % 2 else -22) if not f else 0)
        if f:
            m.peca((x - 1, 3, z - 1), (3, 2, 3), f"pe{i}", -0.4).pintar(FOLHA, "cabelo")
    if f:
        for x in range(0, 14, 3):
            q.ponto("cima", x, (x * 5) % 12, "#6FB3D0")
    m.peca((8.6, 0, -4), (4, 5, 5), "regador", 0, (0, 0, 0 if f else -80), (10, 1, -2)).pintar("#5E8C8A", "metal").linha(1, tom("#5E8C8A", 0.3))
    m.peca((9.6, 3, -8), (1, 1, 5), "bico", 0, (-28, 0, 0 if f else -80), (10, 1, -2)).pintar("#5E8C8A", "metal")


def assadeira(m, f):
    for x in (-7, 5):
        for z in (-5, 4):
            pau(m, (x, 0, z), (2, 8, 2), f"pe{x}{z}", ESCURA)
    pau(m, (-8, 8, -6), (16, 1, 13), "tampo", CLARA), pau(m, (-7, 4, 0), (14, 1, 1), "travessa", ESCURA)
    m.peca((-6, 9, -5), (12, 1, 8), "tabuleiro").pintar(FERRO, "metal")
    for i, (x, z) in enumerate(((-5.5, -4), (-1.5, -4.4), (2.5, -4), (-3.5, -0.6), (0.7, -0.6))):
        q = m.peca((x, 10, z), (3, 3 if f else 2, 3), f"pao{i}", 0.2 if f else 0)
        q.pintar("#CF8A3C" if f else "#F1E4C8", "couro" if f else "liso")
        if f:
            q.desenho("cima", 0, 0, ["c.c", ".c.", "c.c"], {"c": "#F0C982"}), q.linha(0, "#E2A655")
    if f:
        m.peca((-8.2, 7.4, -6.3), (7, 2, 1), "pano", 0).pintar(VERMELHO, "pano").linha(1, CREME, passo=2)
        for i, x in enumerate((-4, 0, 3)):
            m.peca((x, 14, -3), (1, 3, 1), f"vapor{i}", -0.3, (0, 0, 14 - 12 * i), (x, 14, -3)).pintar("#F4F1EA", "liso")
    else:
        q = m.peca((-5, 9.2, 4), (10, 2, 2), "rolo").pintar(MADEIRA, "madeira")
        for x in (-7, 5):
            pau(m, (x, 9.7, 4.5), (2, 1, 1), f"cabo{x}", ESCURA)
        m.peca((3, 9, 1), (4, 1, 3), "farinha", -0.2).pintar("#FBF7EC", "pedra")


def banquinho(m, f):
    for x in (-5, 3):
        for z in (-3, 3):
            pau(m, (x, 0, z), (2, 6, 2), f"pe{x}{z}", ESCURA)
    pau(m, (-6, 6, -4), (12, 2, 10), "assento", MADEIRA), m.peca((-5, 8, -3), (10, 1, 8), "almofada").pintar("#6E9BB5", "pano").linha(0, CREME)
    m.peca((-8, 0, -8), (7, 3, 4), "bacia").pintar(LATAO, "metal"), agua(m.peca((-7, 2.3, -7), (5, 1, 2), "agua"), ("cima",))
    if f:
        m.peca((-2, 9, 0), (4, 4, 4), "jarra").pintar("#E9E2D0", "pedra").linha(1, "#4C86B8")
        for i, (x, z, g) in enumerate(((-2, 1, 14), (0, 2, 0), (1.4, 1, -14))):
            flor(m, x, z, 12.5, 4, FLORES[i], f"flor{i}", g=g)
        pau(m, (2, 0, -7), (12, 1, 1), "muleta", CLARA, (0, 18, 0), (6, 0, -6)), m.peca((1, 0, -8), (1, 2, 4), "apoio", 0, (0, 18, 0), (6, 0, -6)).pintar(VERMELHO, "pano")
    else:
        m.peca((-3, 9, -1), (3, 3, 3), "rolo_de_pano").pintar(CREME, "linho").pintar(tom(CREME, -0.2), "linho", "cima")
        fita = m.peca((0, 9, -3.4), (3, 0, 5), "fita")
        fita.pintar(CREME, "linho", "cima")
        m.peca((-4.6, 6.4, -4.4), (3, 3, 0), "ponta").pintar(CREME, "linho", ("frente", "tras"))
        pau(m, (7, 0, -2), (1, 15, 1), "muleta", CLARA, (0, 0, 16), (7.5, 0, -1.5)), m.peca((6, 14.6, -2), (4, 1, 1), "apoio", 0.2, (0, 0, 16), (7.5, 0, -1.5)).pintar(VERMELHO, "pano")
        moita(m, -7, 3.2, -7, 2, 1, 2, "erva")


# ---------------------------------------------------------------- o peso de cada um

def ponte(m, f):
    agua(m.peca((-5, 0, -8), (10, 0, 16), "corrego"), ("cima",), 0.05)
    for x in (-8, 5):
        pedra(m, (x, 0, -5), (3, 3, 10), f"cabeceira{x}")
    for i in range(5):
        falta = not f and i == 3
        if falta:
            pau(m, (1, 0.2, -7), (8, 1, 2), "solta", CLARA, (0, 24, 0), (5, 0, -6))
            continue
        y = 3 if f else (3, 2.4, 2, 0, 2.8)[i]
        pau(m, (-8, y, -5 + i * 2), (16, 1, 2), f"tabua{i}", (CLARA, MADEIRA)[i % 2] if f else tom(MADEIRA, -0.08 * i), (0, 0, 0 if f else (1, -3, 2, 0, -2)[i]), (0, y, 0))
    for x in (-8, 7):
        for z in (-5, 4):
            pau(m, (x, 3, z), (1, 8 if f else (8, 5)[z > 0], 1), f"mourao{x}{z}", ESCURA)
    if f:
        for z in (-5, 4):
            pau(m, (-8, 9, z), (16, 1, 1), f"corrimao{z}", MADEIRA)
            for i, x in enumerate(range(-6, 7, 3)):
                b = m.peca((x, 6.4, z - 0.1 if z < 0 else z + 1.1), (2, 3, 0), f"fita{x}{z}")
                for lado in ("frente", "tras"):
                    b.pintar(FLORES[i % 5], "pano", lado), b.ponto(lado, 0, 2, None)
    else:
        m.peca((-8, 9, -4.6), (15, 1, 1), "corda", -0.3, (0, 0, -14), (-8, 9, -4)).pintar(CORDA, "palha")


def pipa(m, f):
    pau(m, (-1, 0, 2), (2, 14, 2), "poste", ESCURA), pau(m, (-3, 0, 1), (6, 1, 4), "pe", ESCURA)
    for lado, x, g in (("d", -9, -34), ("e", 0, 34)):
        q = pau(m, (x, 14, -4), (9, 1, 13), f"agua_{lado}", "#A9503A", (0, 0, g), (0, 17, 0))
        for a in range(9):
            for b in range(13):
                q.ponto("cima", a, b, tom("#A9503A", -0.28 if b % 3 == 2 else 0.1 if a % 2 else 0))
    m.peca((-1, 16.6, -4), (2, 1, 13), "cumeeira").pintar("#8E3F2D", "pedra")
    pau(m, (-5, 12, -1), (10, 1, 1), "viga", MADEIRA), pau(m, (-5, 12, 5), (10, 1, 1), "viga2", MADEIRA)
    pau(m, (-0.5, 13, -3), (1, 4, 1), "pontal", ESCURA)
    giro, pivo, x, y, z = ((0, 24, 45), (0, 22, -1), -4, 18, -1) if not f else ((-16, 0, 45), (4, 5, -5), 0, 1, -5)
    q = m.peca((x, y, z), (8, 8, 0), "pipa", 0, giro, pivo)
    for lado in ("frente", "tras"):
        for a in range(8):
            for b in range(8):
                q.ponto(lado, a, b, ESCURA if a == b or a + b == 7 else (VERMELHO if (a < 4) == (b < 4) else OURO))
    cauda = ((0, 16.4, -1.2), (1.4, 14.6, -4.4), (1, 12.4, -4.6), (1.6, 10.2, -4.4)) if not f else ((3, 0, -7), (0.6, 0, -8), (-1.8, 0, -7.4), (-4, 0, -8))
    for i, (a, b, c) in enumerate(cauda):
        m.peca((a, b, c), (2, 1, 1), f"laco{i}", 0, (0, 20 * i, 20 * (i % 2)), (a + 1, b, c)).pintar(FLORES[i], "pano")


def balanca(m, f):
    pau(m, (-4, 0, -3), (8, 1, 6), "base", ESCURA), pau(m, (-3, 1, -2), (6, 1, 4), "base2", MADEIRA)
    m.peca((-0.5, 2, -0.5), (1, 14, 1), "haste", 0.25).pintar(LATAO, "metal")
    g = 0 if f else 16
    b = m.peca((-8, 15, -0.5), (16, 1, 1), "braco", 0.1, (0, 0, g), (0, 15.5, 0)).pintar(LATAO, "metal")
    m.peca((-1, 15, -1), (2, 3, 2), "cabeca").pintar(tom(LATAO, 0.15), "metal"), m.peca((-0.5, 12, -1.4), (1, 3, 0), "ponteiro", 0, (0, 0, g), (0, 15.5, 0)).pintar(VERMELHO, "liso")
    desce = 0 if f else 2.2
    for lado, x, dy in (("d", -8, desce), ("e", 7, -desce)):
        y = 6 + dy
        for k in (-2, 2):
            pau(m, (x, y + 1, -0.5), (1, 9, 1), f"cordao{lado}{k}", CORDA, (0, 0, 14 if k > 0 else -14), (x + 0.5, y + 10, 0))
        m.peca((x - 2.5, y, -3), (6, 1, 6), f"prato{lado}").pintar(LATAO, "metal"), m.peca((x - 1.5, y - 1, -2), (4, 1, 4), f"fundo{lado}").pintar(tom(LATAO, -0.2), "metal")
    saco(m, 5, 7 - desce, -2, ["#D9B65A"], 4, 4, 4, nome="saco")
    if f:
        for i, (x, w) in enumerate(((-10, 3), (-7, 2))):
            m.peca((x, 7, -1.5), (w, w, w), f"peso{i}").pintar(FERRO, "metal").linha(0, tom(FERRO, 0.3))
        m.peca((-9, 9.6, -0.5), (1, 1, 1), "argola", 0.1).pintar(ACO, "metal")


# ---------------------------------------------------------------- colo, canto e encomenda

def banco(m, f):
    for x in (-7, 5):
        pau(m, (x, 0, -2), (2, 5, 2), f"pe_f{x}", ESCURA), pau(m, (x, 0, 4), (2, 13, 2), f"pe_t{x}", ESCURA)
    for i in range(3):
        pau(m, (-8, 5, -3 + i * 3), (16, 1, 3), f"assento{i}", (MADEIRA, CLARA, MADEIRA)[i])
    for y in (8, 11):
        pau(m, (-8, y, 4.6), (16, 2, 1), f"encosto{y}", CLARA)
    if f:
        for i, (x, y, z, g) in enumerate(((-7, 17, 4, 8), (-4.4, 19, 5, -4), (-2, 17, 3.6, -12))):
            m.peca((x, y, z), (3, 4, 3), f"balao{i}", 0.3, (0, 0, g), (-5, 12, 5)).pintar(FLORES[i], "liso").desenho("frente", 0, 0, ["b..", "..."], {"b": "#FFFFFF"})
            pau(m, (x + 1, 12, z + 1), (1, 6, 1), f"fio{i}", CREME, (0, 0, g), (-5, 12, 5))
        m.peca((3, 6, -1), (4, 3, 4), "jarra").pintar("#E9E2D0", "pedra").linha(1, VERMELHO)
        for i, (x, z, g) in enumerate(((3, 0, 16), (5, 1, 0), (6.4, 0, -14))):
            flor(m, x, z, 8.6, 4, FLORES[(i + 2) % 5], f"flor{i}", g=g)
    else:
        q = m.peca((-6, 6, -2), (5, 1, 6), "lenco", 0.1, (0, 14, 0), (-4, 6, 1)).pintar("#7D8794", "pano")
        q.linha(0, tom("#7D8794", -0.3)), m.peca((-7, 2, -3.4), (3, 4, 1), "lenco_cai").pintar("#7D8794", "pano").franja("frente")
        m.peca((3, 0, -7), (4, 3, 4), "jarra", 0, (0, 20, 84), (5, 1, -5)).pintar("#B9B2A2", "pedra")
        for i, (x, g) in enumerate(((1, 78), (0, 96))):
            flor(m, x, -6 + i * 2, 0.4, 5, FLORES[0], f"flor{i}", murcha=True, g=g)
        p = m.peca((-8, 0, -8), (9, 0, 6), "poca")
        for x in range(9):
            for z in range(6):
                if ((x - 4) / 4.6) ** 2 + ((z - 2.5) / 3) ** 2 < 1:
                    p.ponto("cima", x, z, tom("#6E93A6", 0.18 if (x + z) % 4 == 0 else 0))


def berco(m, f):
    for z in (-4, 3):
        for x, g in ((-7, 14), (3, -14)):
            pau(m, (x, 0.4, z), (4, 1, 1), f"balanco{x}{z}", ESCURA, (0, 0, g), (x + 2, 0, z))
        pau(m, (-4, 0, z), (8, 1, 1), f"meio{z}", ESCURA)
    for x in (-7, 6):
        pau(m, (x, 1, -4), (1, 11, 8), f"cabeceira{x}", MADEIRA)
    for z in (-5, 4):
        pau(m, (-7, 2, z), (14, 1, 1), f"baixo{z}", MADEIRA), pau(m, (-7, 9, z), (14, 1, 1), f"alto{z}", CLARA)
        for x in range(-5, 6, 2):
            pau(m, (x, 3, z), (1, 6, 1), f"grade{x}{z}", CLARA)
    m.peca((-6, 3, -4), (12, 2, 8), "colchao").pintar(CREME, "linho"), m.peca((3, 5, -3), (3, 1, 6), "travesseiro", 0.1).pintar("#FFFFFF", "linho")
    if f:
        c = m.peca((-6, 5, -4), (8, 2, 8), "coberta", 0.05).pintar("#E9A94C", "pano")
        for x in range(0, 8, 2):
            for z in range(0, 8, 2):
                c.ponto("cima", x, z, tom("#E9A94C", 0.35))
        m.peca((2, 6, -1), (3, 2, 3), "cabecinha").pintar("#B98058", "pele").pintar("#2E1E16", "cabelo", "cima")
        pau(m, (6, 12, 0), (1, 6, 1), "haste", ESCURA), pau(m, (-2, 17, 0), (9, 1, 1), "braco", ESCURA)
        for i, (x, h) in enumerate(((-2, 4), (1, 3), (4, 4))):
            pau(m, (x, 17 - h, 0), (1, h, 1), f"fio{i}", CREME), m.peca((x - 1, 15 - h, -0.5), (3, 2, 2), f"passarinho{i}", -0.1).pintar(FLORES[i], "pena")
    else:
        m.peca((-6, 5, -4), (6, 3, 4), "coberta", 0.1, (0, 18, 12), (-3, 5, -2)).pintar("#E9A94C", "pano"), m.peca((-8, 1, -6.4), (6, 5, 1), "caida", 0, (0, 0, 10), (-5, 4, -6)).pintar("#E9A94C", "pano")
        m.peca((2, 6, -1), (3, 3, 3), "cabecinha").pintar("#B98058", "pele").pintar("#2E1E16", "cabelo", "cima").desenho("frente", 0, 1, ["o.o", ".v."], {"o": "#22160F", "v": VERMELHO})
        m.peca((3, 0, -8), (3, 3, 3), "chocalho", 0, (0, 30, 40), (4, 1, -7)).pintar("#4C86B8", "liso").linha(1, CREME), pau(m, (6, 0.6, -7), (4, 1, 1), "cabo", CLARA, (0, 30, 12), (4, 1, -7))


def encomenda(m, f):
    q = m.peca((-6, 0, -5), (12, 9, 10), "caixa").pintar("#C99A62", "madeira")
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in range(w):
            for y in (0, h - 1):
                q.ponto(lado, x, y, tom("#C99A62", -0.2))
    if f:
        q.pintar("#3A2618", "liso", "cima", 1, 1, 10, 8)
        for i, (x, z, w, d, g) in enumerate(((-6, -5, 12, 0, 40), (-6, 5, 12, 0, -40))):
            a = m.peca((x, 9, z), (w, 5, 0), f"aba{i}", 0, (g, 0, 0), (0, 9, z))
            for lado in ("frente", "tras"):
                a.pintar(tom("#C99A62", 0.1), "madeira", lado)
        for i, (x, z, c) in enumerate(((-5, -3, CREME), (-1, -4, "#CFE0E8"), (2, 0, CREME), (-3, 1, "#F0DDB0"))):
            m.peca((x, 8, z), (4, 3, 4), f"papel{i}", -0.2, (10 * i, 25 * i, 8), (x + 2, 8, z + 2)).pintar(c, "linho")
        m.peca((-2, 10, -2), (4, 5, 4), "pote").pintar("#4C86B8", "liso").linha(0, tom("#4C86B8", 0.35)), m.peca((-1, 15, -1), (2, 1, 2), "tampa", 0.3).pintar(CLARA, "madeira")
        return
    for nome, o, t in (("fita_a", (-1, 0, -5), (2, 9, 10)), ("fita_b", (-6, 0, -1), (12, 9, 2))):
        m.peca(o, t, nome, 0.12).pintar(VERMELHO, "pano")
    for i, g in enumerate((38, -38)):
        m.peca((-1 if g < 0 else -4, 9, -1.5), (5, 3, 3), f"laco{i}", -0.2, (0, 0, g), (0, 9, 0)).pintar(tom(VERMELHO, 0.1), "pano")
    m.peca((-1.5, 9, -1.5), (3, 2, 3), "no").pintar(tom(VERMELHO, 0.22), "pano")
    e = m.peca((3, 9.4, -4), (3, 0, 4), "etiqueta", 0, (0, 16, 0), (4, 9, -2))
    e.desenho("cima", 0, 0, ["ccc", "cfc", "cfc", "ccc"], {"c": CREME, "f": FOLHA})


def sino(m, f):
    for x in (-7, 6):
        pau(m, (x, 0, -0.5), (1, 15, 1), f"poste{x}", ESCURA, (0, 0, 0)), pau(m, (x - 0.5, 0, -3), (2, 1, 6), f"pe{x}", MADEIRA)
    pau(m, (-8, 14, -1), (16, 2, 2), "travessa", MADEIRA)
    g = 0 if f else 34
    p = (0, 13.5, 0)
    m.peca((-1, 12, -1), (2, 2, 2), "asa", 0, (0, 0, g), p).pintar(FERRO, "metal")
    c = LATAO if f else tom(LATAO, -0.22)
    for i, (x, y, w, h) in enumerate(((-2, 10, 4, 2), (-3, 6, 6, 4), (-4, 4, 8, 2))):
        m.peca((x, y, x), (w, h, w), f"sino{i}", 0, (0, 0, g), p).pintar(tom(c, 0.06 * i), "metal").linha(0, tom(c, 0.35))
    if f:
        m.peca((-1, 2, -1), (2, 2, 2), "badalo").pintar(FERRO, "metal")
        pau(m, (-0.5, -0.0, -0.5), (1, 2, 1), "corda", CORDA)
        for x in (-6, 3):
            b = m.peca((x, 9, -1.1), (3, 5, 0), f"fita{x}", 0, (0, 0, 8 if x < 0 else -8), (x, 14, -1))
            for lado in ("frente", "tras"):
                b.pintar(VERMELHO, "pano", lado).pintar(CREME, "pano", lado, 1, 0, 1, 9)
    else:
        m.caixas["sino1"].desenho("frente", 2, 0, ["r..", ".r.", "r..", ".r."], {"r": "#4A3A1C"})
        m.peca((2, 0, -6), (2, 2, 2), "badalo", 0, (0, 20, 0), (3, 0, -5)).pintar(FERRO, "metal")
        for i, (x, z, g2) in enumerate(((-5, -6, 10), (-2, -5, -30), (-4, -4, 60))):
            m.peca((x, 0, z), (4, 1, 1), f"corda{i}", -0.1, (0, g2, 0), (x + 2, 0, z)).pintar(CORDA, "palha")


def palquinho(m, f):
    for i in range(4):
        pau(m, (-8 + i * 4, 3, -7), (4, 1, 14), f"tabua{i}", (CLARA, MADEIRA)[i % 2])
    for i, (x, z, w, d) in enumerate(((-8, -7, 16, 1), (-8, 6, 16, 1), (-8, -6, 1, 12), (7, -6, 1, 12))):
        pau(m, (x, 0, z), (w, 3, d), f"saia{i}", MADEIRA if f else tom(MADEIRA, -0.1))
    pau(m, (-3, 0, -10), (6, 1, 3), "degrau", ESCURA)
    if f:
        for x in (-8, 7):
            pau(m, (x, 4, 6), (1, 15, 1), f"mastro{x}", ESCURA), m.peca((x - 0.5, 19, 5.5), (2, 2, 2), f"bola{x}", 0.1).pintar(OURO, "liso", brilha=True)
        pau(m, (-7, 17, 6), (14, 1, 1), "fio", CORDA)
        for i, x in enumerate(range(-7, 7, 2)):
            b = m.peca((x, 14, 6.4), (2, 3, 0), f"bandeirinha{i}")
            for lado in ("frente", "tras"):
                b.pintar(FLORES[i % 5], "pano", lado)
                b.ponto(lado, 0, 2, None) if i % 2 else b.ponto(lado, 1, 2, None)
        for i, x in enumerate(range(-7, 7, 3)):
            m.peca((x, 1, -7.6), (2, 2, 1), f"guirlanda{i}").pintar(FLORES[(i + 1) % 5], "pena")
        m.peca((-3, 4, -3), (6, 1, 6), "tapete", -0.2).pintar(VERMELHO, "pano").linha(0, OURO)
    else:
        pau(m, (3, 4, 2), (1, 13, 1), "cabo", CLARA, (0, 0, -14), (3.5, 4, 2.5)), m.peca((1.5, 4, 1), (4, 3, 3), "piacava", 0, (0, 0, -14), (3.5, 4, 2.5)).pintar("#D9B65A", "cabelo")
        for i, (x, z) in enumerate(((-6, -4), (-2, 1), (0, -5), (-5, 3))):
            m.peca((x, 4, z), (2, 0, 2), f"folha{i}", 0, (0, 30 * i, 0), (x + 1, 4, z + 1)).pintar(("#B5763A", "#8E9048")[i % 2], "cabelo", "cima")


def estante(m, f):
    for g in (0, 120, 240):
        pau(m, (-0.5, 0, -5), (1, 1, 5), f"pe{g}", ESCURA, (0, g, 0), (0, 0, 0))
    m.peca((-0.5, 0, -0.5), (1, 12, 1), "haste", 0.1).pintar(LATAO, "metal")
    giro, pivo = (24, 0, 0), (0, 12, 0)
    pau(m, (-6, 11, -1), (12, 9, 1), "tampo", MADEIRA, giro, pivo), pau(m, (-6, 11, -2.4), (12, 1, 2), "beira", ESCURA, giro, pivo)
    if f:
        q = m.peca((-5, 12, -1.3), (10, 8, 0), "folha", 0, giro, pivo).pintar(CREME, "linho", "frente")
        for y in (1, 3, 5):
            q.pintar("#B9A98A", "liso", "frente", 0, y, 99, y)
        for x, y in ((1, 2), (3, 4), (5, 1), (7, 3), (8, 5)):
            q.ponto("frente", x, y, "#2A1A12"), q.ponto("frente", x, y - 1, "#5A3A2A")
        pau(m, (7, 0, 3), (1, 10, 1), "pe_do_poleirinho", ESCURA), pau(m, (4.6, 10, 3), (6, 1, 1), "poleirinho", CLARA)
        m.peca((6.6, 10.8, 2.6), (2, 3, 0), "fita").pintar(VERMELHO, "pano", ("frente", "tras"))
        for i, (x, z) in enumerate(((-6, -4), (4, -5), (-7, 2))):
            flor(m, x, z, 0, 5, FLORES[i], f"flor{i}")
    else:
        for i, (x, z, g) in enumerate(((-7, -7, 14), (1, -8, -20), (3, -3, 40))):
            q = m.peca((x, 0.1 + i * 0.1, z), (5, 0, 6), f"folha{i}", 0, (0, g, 0), (x + 2, 0, z + 3)).pintar(tom(CREME, -0.06), "linho", "cima")
            for y in (1, 3):
                q.pintar("#CDBE9E", "liso", "cima", 1, y, 3, y)
        pau(m, (7, 0, 3), (1, 10, 1), "pe_do_poleirinho", ESCURA), pau(m, (4.6, 10, 3), (6, 1, 1), "poleirinho", CLARA)


COISAS = {n: globals()[n] for n in ("forno cisterna muda buraco varal luminaria toras carroca parede pedregulho peixe canteiro flores assadeira banquinho ponte pipa balanca banco berco "
                                    "encomenda sino palquinho estante").split()}


# ---------------------------------------------------------------- o quadro

def quadro(m, _):
    """Três papéis pregados numa tábua com telhadinho: a chama, a tora e a gota dizem que ali se pede serviço."""
    for x in (-23, 20):
        tora(m, (x, 0, 0), (3, 27, 3), f"poste{x}"), pedra(m, (x - 0.5, 0, -0.5), (4, 2, 4), f"pe{x}")
    for i, y in enumerate((8, 13, 18)):
        pau(m, (-20, y, 1), (40, 5, 1), f"tabua{i}", (MADEIRA, tom(MADEIRA, 0.08), tom(MADEIRA, -0.06))[i])
    pau(m, (-21, 7, 0.4), (42, 1, 2), "beira_b", ESCURA), pau(m, (-21, 23, 0.4), (42, 1, 2), "beira_a", ESCURA)
    for nome, z, g in (("frente", -4, -26), ("tras", 1.5, 26)):               # as duas águas do telhadinho
        q = m.peca((-24, 26, z), (48, 1, 6), f"agua_{nome}", 0, (g, 0, 0), (0, 28, 1.5))
        q.pintar("#8C4A34", "madeira")
        for x in range(48):
            for d in range(6):
                q.ponto("cima", x, d, tom("#A85A3E", (-0.3 if d % 3 == 2 or (x + d // 3 * 2) % 4 == 3 else 0.06)))
    m.peca((-23, 28, 1), (46, 1, 1), "cumeeira", 0.2).pintar("#6E3826", "madeira")
    desenhos = (["...a....", "..aa....", "..ala.a.", ".alllaa.", ".alvlla.", ".lvcvla.", "..vccv..", "..tttt.."],
                ["........", ".mmmmmm.", "mccccccm", "mcemmecm", "mccccccm", ".mmmmmm.", "..ff....", "........"],
                ["...g....", "...gg...", "..gggg..", ".gbggggg", ".gbggggg", ".ggbgggg", "..ggggg.", "...ggg.."])
    paleta = {"a": "#F2B33A", "l": "#E8792C", "v": "#C9402A", "c": "#E9CFA0", "t": "#6E4528", "m": "#7A4E2C", "e": "#B98A55", "f": "#5E9440", "g": "#4E9CC6", "b": "#D3EEF8"}
    for i, x in enumerate((-18, -5, 8)):
        g, p = (0, 0, (2, -1, 1.4)[i]), (x + 5, 22, 0)
        q = m.peca((x, 10, 0.6), (10, 12, 0), f"papel{i}", 0, g, p).pintar("#F3E8CC", "linho", "frente")
        for a in range(10):
            q.ponto("frente", a, 11, tom("#F3E8CC", -0.14)), q.ponto("frente", a, 0, tom("#F3E8CC", 0.1))
        q.desenho("frente", 1, 2, desenhos[i], paleta)
        m.peca((x + 4.5, 20.4, -0.2), (1, 1, 1), f"prego{i}", 0.1, g, p).pintar((VERMELHO, OURO, "#3E7E8C")[i], "liso")
    for x in (-22.5, 20.5):                                                   # duas lanterninhas, uma na frente de cada poste
        m.peca((x, 23.6, -3.4), (2, 1, 2), f"lampiao_t{x}", 0.2).pintar(FERRO, "metal"), m.peca((x, 21, -3.4), (2, 3, 2), f"lampiao{x}").pintar("#FFD766", "liso", brilha=True)
    # o galinho do alto
    g = m.peca((-3, 28.6, 1.5), (7, 3, 0), "galo", 0)
    for lado, linhas in (("frente", [".v...p.", "aoppppp", "..ppp.."]), ("tras", [".p...v.", "pppppoa", "..ppp.."])):
        g.desenho(lado, 0, 0, linhas, {"v": VERMELHO, "p": "#3A3A44", "a": OURO, "o": "#3A3A44"})


# ---------------------------------------------------------------- tudo

def fazer(nome, f, folha=64):
    m = Movel(nome, folha)
    (quadro if nome == "quadro" else COISAS[nome])(m, f)
    return m


def fazer_cabendo(nome, f):
    for folha in (64, 128, 256):
        try:
            return fazer(nome, f, folha)
        except Exception as e:                                                # a folha encheu: tenta a maior
            erro = e
    raise erro


def ver(saida, nomes):
    ims = []
    for n in nomes:
        for f in ((0,) if n == "quadro" else (0, 1)):
            m = fazer_cabendo(n, f)
            faces = faces_do_bloco(m.bloco("x"), m.lado)
            im = render_geo.desenhar(faces, __import__("numpy").asarray(m.img).astype("float32"), 28, -20, 8, (150, 176, 140))
            im.thumbnail((230, 260))
            q = Image.new("RGB", (236, 264), (150, 176, 140))
            q.paste(im, ((236 - im.width) // 2, 262 - im.height))
            ims.append(q)
    col = 8
    folha = Image.new("RGB", (236 * min(col, len(ims)), 264 * (-(-len(ims) // col))), (90, 110, 84))
    for i, im in enumerate(ims):
        folha.paste(im, (i % col * 236, i // col * 264))
    folha.save(saida)


CANTO = ["........................",
         "......kkk.kk............",
         ".....krrkrrk......kkkkk.",
         "....krrrrrrrk.....kRRRk.",
         "....krrrrrrrrk....kRkkk.",
         "...kkrrwwwwrkk....kRk...",
         "..kwwwwwwwwwwk..kkkRk...",
         "..kwwwwwwwwwwkk.kRRRk...",
         ".kwwwwwwkkkwwook.kkk....",
         ".kwwwwwwwwwwwoook.......",
         ".kwwwwwwwwwwwokk...kkkkk",
         ".kwwwwwwwwwwwk.....kRRRk",
         ".kwwwwwwwwwwwokk...kRkkk",
         ".kwwwwwwwwwwOOok...kRk..",
         ".kswwwwwwwwkrkk..kkkRk..",
         ".kswwwwwwwwkrrk..kRRRk..",
         ".kswwwwwwwwwkrk...kkk...",
         ".kssswwwwwwwwkk.........",
         "..ksssswwwwwwk..........",
         "..kksssssswwwk..........",
         "...kkssssssskk..........",
         ".....kkkkkkk............",
         "........................",
         "........................"]


def canto():
    """O selo de quem precisa de um canto: um galo de bico aberto e duas notas, no traço dos desenhos da cartela."""
    cores = {"k": "24140A", "r": "D23A2E", "R": "C9402A", "w": "FFF3DA", "s": "E3C9A0", "o": "FFB02E", "O": "D9821C"}
    im = Image.new("RGBA", (24, 24))
    for y, linha in enumerate(CANTO):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), (*bytes.fromhex(cores[c]), 255))
    return im


def gravar():
    lados = {"north": 0, "east": 90, "south": 180, "west": 270}
    partes = []
    for n in COISAS:
        for f in (0, 1):
            m = fazer_cabendo(n, f)
            suf = "_feito" if f else ""
            m.salvar_bloco("pedidos", suf)
            for lado, y in lados.items():
                partes.append((f"coisa={n},facing={lado},feito={'true' if f else 'false'}", {"model": f"galetocraft:block/pedidos/{n}{suf}", **({"y": y} if y else {})}))
        itens = RECURSOS / "items/pedidos"
        itens.mkdir(parents=True, exist_ok=True)
        (itens / f"{n}.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"galetocraft:block/pedidos/{n}"}}) + "\n", encoding="utf-8")
        (itens / f"{n}_feito.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"galetocraft:block/pedidos/{n}_feito"}}) + "\n", encoding="utf-8")
        print(n, flush=True)
    estados = RECURSOS / "blockstates"
    (estados / "coisa_da_vila.json").write_text(json.dumps({"variants": dict(partes)}, indent=1) + "\n", encoding="utf-8")
    fazer_cabendo("quadro", 0).salvar_bloco("pedidos")
    for bloco, modelo in (("coisa_da_vila", "forno"), ("quadro_de_pedidos", "quadro")):      # na mão, os dois blocos
        (RECURSOS / f"items/{bloco}.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"galetocraft:block/pedidos/{modelo}"}}) + "\n", encoding="utf-8")
    sprites = RECURSOS / "textures/gui/sprites/pedido"
    sprites.mkdir(parents=True, exist_ok=True)
    canto().save(sprites / "canto.png")
    (RECURSOS / "models/block/pedidos/vazio.json").write_text(json.dumps({"textures": {"particle": "minecraft:block/spruce_planks"}}) + "\n", encoding="utf-8")
    v = {}
    for lado, y in lados.items():
        for parte in range(3):
            for alto in ("false", "true"):
                meu = parte == 1 and alto == "false"
                v[f"alto={alto},facing={lado},parte={parte}"] = {"model": "galetocraft:block/pedidos/" + ("quadro" if meu else "vazio"), **({"y": y} if y and meu else {})}
    (estados / "quadro_de_pedidos.json").write_text(json.dumps({"variants": v}, indent=1) + "\n", encoding="utf-8")


if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        ver(sys.argv[2], sys.argv[3:] or [*COISAS, "quadro"])
    else:
        gravar()
