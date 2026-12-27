"""O palco do concurso de canto: um caixote por povo, com o pano dele em cima e a tábua do último campeão na frente.

    python3 ferramentas/gerar_palco.py                 grava tudo
    python3 ferramentas/gerar_palco.py --ver FOLHA.png só desenha a folha de conferência

A frente é -z e o caixote tem 14 x 8 x 14; o pano passa um pouco e cai dos lados. Na tábua não há letra: quem escreve o nome é o jogo.
Povo novo? Uma função aqui, com o nome dele, que pinta o caixote e o pano (CantoTest cobra).
"""
import json
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import render_geo
from gente import RECURSOS, tom
from gerar_bancas import LATAO
from gerar_postos import CLARA, CREME, ESCURA, MADEIRA, PALHA, tora
from moveis import Movel, faces_do_bloco

LADOS = ("frente", "direita", "tras", "esquerda")


# ---------------------------------------------------------------- o que se repete

def desenho(q, lado, linhas, cores, x0=0, y0=0):
    for y, l in enumerate(linhas):
        for x, c in enumerate(l):
            if c in cores:
                q.ponto(lado, x0 + x, y0 + y, cores[c])


def moldura(q, lado, cor, fora=0, k=0.0):
    w, h = q.medida(lado)
    for x in range(fora, w - fora):
        for y in range(fora, h - fora):
            if x in (fora, w - 1 - fora) or y in (fora, h - 1 - fora):
                q.ponto(lado, x, y, tom(cor, k + (0.08 if (x + y) % 2 else -0.05)))


def tabuas(q, cor, fresta=None, passo=3):
    """Caixote de ripas deitadas, com um montante em cada quina."""
    q.pintar(cor, "madeira")
    for lado in LADOS:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                if y % passo == passo - 1:
                    q.ponto(lado, x, y, fresta or tom(cor, -0.5))
        for y in range(h):
            for x in (0, 1, w - 2, w - 1):
                q.ponto(lado, x, y, tom(cor, 0.1 if x in (0, w - 2) else -0.1))
        for x in (0, w - 1):
            for y in (1, h - 2):
                q.ponto(lado, x, y, tom(cor, -0.45))


def pedras(q, cor, sorte=4):
    """Pedras cortadas para encaixar umas nas outras, sem massa."""
    r = random.Random(sorte)
    q.pintar(cor, "pedra")
    juntas = ([(0, 5), (0, 9), (3, 3), (3, 11)], [(0, 3), (0, 11), (3, 7)], [(0, 6), (3, 2), (3, 9)], [(0, 4), (0, 10), (3, 6)])
    for lado, j in zip(LADOS, juntas):
        w, h = q.medida(lado)
        for y in (3, 6):
            for x in range(w):
                q.ponto(lado, x, y - (1 if (x // 4) % 2 and y == 3 else 0), tom(cor, -0.42))
        for y0, x in j:
            for y in range(y0, y0 + 3):
                q.ponto(lado, x, y, tom(cor, -0.42))
        for _ in range(9):
            q.ponto(lado, r.randrange(w), r.randrange(h), tom(cor, r.choice((0.16, 0.1))))


def triangulos(q, lado, y, alto, a, b, w, vira=False):
    """Uma faixa de triângulos, um para cima e um para baixo."""
    for x in range(w):
        for k in range(alto):
            dentro = abs((x % (2 * alto)) - alto + 0.5) < alto - (k if not vira else alto - 1 - k)
            q.ponto(lado, x, y + k, tom(a if dentro else b, 0.05 if (x + k) % 3 else -0.06))


def franja(m, cores, alto=5):
    """O pano que cai dos dois lados e atrás, com a ponta desfiada."""
    for nome, origem, tam, giro in (("queda_d", (-8.15, 8 - alto, -8), (0, alto, 16), None), ("queda_e", (8.15, 8 - alto, -8), (0, alto, 16), None), ("queda_t", (-8, 8 - alto, 8.15), (16, alto, 0), None)):
        p = m.peca(origem, tam, nome)
        lados = ("direita", "esquerda") if "t" not in nome[-1] else ("frente", "tras")
        for lado in lados:
            w, h = p.medida(lado)
            for x in range(w):
                for y in range(h):
                    if y == h - 1 and x % 2:
                        continue
                    p.ponto(lado, x, y, tom(cores[y % len(cores)] if y < h - 1 else cores[-1], 0.06 if x % 2 else -0.08))


def base(m, pinta):
    q = m.peca((-7, 0, -7), (14, 8, 14), "caixote")
    pinta(q)
    return q


def pano(m):
    return m.peca((-8, 7.5, -8), (16, 1, 16), "pano")


def beira(q, cor, k=-0.12):
    for lado in LADOS:
        for x in range(16):
            q.ponto(lado, x, 0, tom(cor, k + (0.08 if x % 2 else 0)))


def tabua_do_campeao(m, cor=MADEIRA):
    p = m.peca((-7, 1, -8), (14, 6, 1), "tabua").pintar(tom(cor, 0.24), "madeira")
    for x in range(14):
        p.ponto("frente", x, 0, tom(cor, 0.42)), p.ponto("frente", x, 5, tom(cor, -0.24))
    for y in range(6):
        p.ponto("frente", 0, y, tom(cor, -0.1)), p.ponto("frente", 13, y, tom(cor, -0.1))
    for i, x in enumerate((-6.8, 5.8)):
        m.peca((x, 5.4, -8.5), (1, 1, 1), f"prego{i}", -0.2).pintar(LATAO, "metal")


# ---------------------------------------------------------------- um por povo

def estepe(m):
    """Arca pintada e feltro acolchoado com beira vermelha."""
    laranja, azul, feltro, vinho = "#C8562A", "#2E6E8E", "#E8DCC2", "#9E2F2B"

    def arca(q):
        q.pintar(laranja, "madeira")
        for lado in LADOS:
            moldura(q, lado, "#E3A63A"), moldura(q, lado, azul, 1)
            desenho(q, lado, ["y....y", ".yyyy.", "y....y"], {"y": "#F0C65A"}, 4, 3)
    base(m, arca)
    p = pano(m).pintar(feltro, "linho")
    moldura(p, "cima", vinho), moldura(p, "cima", vinho, 1, -0.2)
    for x in range(2, 14):                                              # a costura do acolchoado, em losangos dentro de losangos
        for y in range(2, 14):
            longe = int(abs(x - 7.5) + abs(y - 7.5))
            if longe in (3, 6, 9) or longe == 0:
                p.ponto("cima", x, y, vinho if longe == 3 else azul if longe == 0 else tom(feltro, -0.26))
    beira(p, vinho), franja(m, [feltro, vinho, vinho])


def nilo(m):
    """Tijolos de barro e esteira de junco."""
    barro, junco, azul = "#B98B5E", "#CDB46A", "#2F7F9E"

    def tijolos(q):
        q.pintar(barro, "pedra")
        for lado in LADOS:
            for y in range(8):
                for x in range(14):
                    if y % 3 == 2 or (x + (3 if y // 3 % 2 else 0)) % 6 == 5:
                        q.ponto(lado, x, y, tom(barro, -0.32))
    base(m, tijolos)
    p = pano(m).pintar(junco, "palha")
    for x in range(16):
        for y in range(16):
            p.ponto("cima", x, y, tom(junco, (0.14, 0.02, -0.16, 0.02)[(x + y * (1 if x // 4 % 2 else 3)) % 4]))
    for x in (3, 4, 11, 12):
        for y in range(16):
            p.ponto("cima", x, y, tom(azul if x in (3, 12) else "#B5522F", 0.1 if y % 2 else -0.05))
    beira(p, junco, -0.25), franja(m, [junco, tom(junco, -0.14)], 3)


def edo(m):
    """Tablado de madeira clara com quinas pretas e o pano vermelho das varandas de chá."""
    clara, laca, vermelho = "#D9B47C", "#2A2523", "#BC2F28"

    def tablado(q):
        q.pintar(clara, "madeira")
        for lado in LADOS:
            for x in range(14):
                q.ponto(lado, x, 0, tom(laca, 0.12)), q.ponto(lado, x, 7, laca)
            for y in range(8):
                for x in (0, 13):
                    q.ponto(lado, x, y, laca)
                for x in (4, 9):
                    q.ponto(lado, x, y, tom(clara, -0.36))
    base(m, tablado)
    p = pano(m).pintar(vermelho, "pano")
    r = random.Random(8)
    for x in range(16):
        for y in range(16):
            p.ponto("cima", x, y, tom(vermelho, r.uniform(-0.07, 0.07) + (0.06 if (x + y) % 2 else 0)))
    for y in range(16):                                                 # a beira verde da esteira aparece dos dois lados
        for x in (0, 15):
            p.ponto("cima", x, y, tom("#40573A", 0.2 if y % 4 == 1 else 0))
        for x in (1, 14):
            p.ponto("cima", x, y, tom("#C9C08A", 0.08 if y % 2 else -0.08))
    beira(p, vermelho), franja(m, [vermelho, tom(vermelho, -0.1), tom(vermelho, -0.2)], 4)


def amanha(m):
    """Caixa clara, com folha nas quinas e a luz que se acende no pano."""
    claro, verde, luz = "#E6ECE8", "#4E9E62", "#8FF0D2"

    def caixa(q):
        q.pintar(claro, "liso")
        for lado in LADOS:
            for x in range(14):
                q.ponto(lado, x, 7, tom("#9FB0AC", -0.1)), q.ponto(lado, x, 5, tom(verde, 0.1 if x % 3 else -0.15))
            for y in range(8):
                for x in (0, 13):
                    q.ponto(lado, x, y, tom(claro, -0.16))
    base(m, caixa)
    p = pano(m).pintar(tom(claro, -0.06), "pano")
    for x in range(16):                                                 # anéis, como os de um lago
        for y in range(16):
            longe = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            p.ponto("cima", x, y, tom(verde, 0.12) if 5.6 < longe < 6.7 else tom("#A9C8BE", 0.05) if int(longe) % 3 == 2 else tom(claro, -0.05 if longe > 7 else 0))
    moldura(p, "cima", verde)
    beira(p, verde), franja(m, [claro, "#A9C8BE", verde], 3)
    for i, (x, z) in enumerate(((-6, -6), (5, -6), (-6, 5), (5, 5), (-0.5, -0.5))):
        m.peca((x, 7.7, z), (1, 1, 1), f"luz{i}", 0.05).pintar(luz, "liso", brilha=True)


def kassena(m):
    """Barro pintado de triângulos, e uma esteira de palha com a mesma beira."""
    preto, branco, barro, palha = "#2B2422", "#E9E0CE", "#A2492F", "#D8B870"

    def parede(q):
        q.pintar(barro, "pedra")
        for lado in LADOS:
            triangulos(q, lado, 0, 3, branco, preto, 14), triangulos(q, lado, 5, 3, preto, branco, 14, True)
            for x in range(14):
                q.ponto(lado, x, 3, tom(barro, 0.05)), q.ponto(lado, x, 4, tom(barro, -0.1))
    base(m, parede)
    p = pano(m).pintar(palha, "palha")
    for x in range(16):
        for y in range(16):
            p.ponto("cima", x, y, tom(palha, 0.12 if (x // 2 + y // 2) % 2 else -0.08))
    triangulos(p, "cima", 1, 3, preto, barro, 16), triangulos(p, "cima", 12, 3, barro, preto, 16, True)
    beira(p, palha, -0.2), franja(m, [palha, tom(palha, -0.16)], 3)


def andes(m):
    """Pedra encaixada sem massa e a manta de riscas."""
    rosa, laranja, verde, roxo = "#C2315E", "#E0862F", "#4F8A4C", "#5A3470"
    base(m, lambda q: pedras(q, "#8C8A84"))
    p = pano(m).pintar(rosa, "pano")
    riscas = [roxo, laranja, rosa, rosa, verde, CREME, roxo, roxo, roxo, roxo, CREME, verde, rosa, rosa, laranja, roxo]
    for x in range(16):
        for y in range(16):
            p.ponto("cima", x, y, tom(riscas[x], 0.08 if y % 2 else -0.06))
    for y in range(16):                                                 # losangos na faixa do meio
        for x in (7, 8):
            if y % 4 in (1, 2):
                p.ponto("cima", x, y, "#F0C24A")
        for x in (6, 9):
            if y % 4 in (0, 3):
                p.ponto("cima", x, y, tom("#E0862F", 0.1))
    beira(p, rosa), franja(m, [rosa, laranja, roxo, verde], 5)


def fiorde(m):
    """Uma arca de bordo, de tábua sobre tábua com a trança entalhada, e um pedaço de vela."""
    escuro, vermelho, azul, ouro = "#6E4A2E", "#B2382E", "#35689E", "#DDA63A"

    def casco(q):
        q.pintar(escuro, "madeira")
        for lado in LADOS:
            for x in range(14):
                for y, k in ((0, 0.16), (2, -0.42), (6, -0.42), (7, 0.12)):         # as tábuas, uma por cima da outra
                    q.ponto(lado, x, y, tom(escuro, k))
            for x in range(14):                                                    # as duas fitas
                a, b = ((3, 5), (4, 4), (5, 3), (4, 4))[x % 4]
                q.ponto(lado, x, a, vermelho), q.ponto(lado, x, b, ouro if a != b or x % 8 < 4 else vermelho)
    base(m, casco)
    p = pano(m).pintar(CREME, "pano")
    for x in range(16):
        for y in range(16):
            if x // 2 % 2 == 0:
                p.ponto("cima", x, y, tom(vermelho, 0.06 if y % 2 else -0.06))
    for x in range(16):                                                            # a fita tecida, costurada no meio
        for y in range(5, 11):
            p.ponto("cima", x, y, tom(azul, -0.06 if y % 2 else 0.05))
        p.ponto("cima", x, 5, tom(ouro, -0.1)), p.ponto("cima", x, 10, tom(ouro, -0.1))
        s = (6, 7, 8, 9, 9, 8, 7, 6)[x % 8]
        p.ponto("cima", x, s, ouro), p.ponto("cima", x, 15 - s, CREME)
    beira(p, vermelho), franja(m, [CREME, vermelho], 4)


def samoa(m):
    """Um tronco de coqueiro cavado, amarrado com corda de coco, e um pano de siapo."""
    barro, cafe, creme, corda = "#A85F32", "#4A2E20", "#EAD9B2", "#C8A468"

    def tronco(q):
        q.pintar("#8E5A32", "madeira")
        for lado in LADOS:
            for x in range(14):
                q.ponto(lado, x, 0, tom("#8E5A32", 0.2)), q.ponto(lado, x, 7, tom("#8E5A32", -0.3))
            for x in range(1, 13):                                                 # a fenda por onde o som sai
                q.ponto(lado, x, 3, cafe), q.ponto(lado, x, 4, tom(cafe, -0.3))
            for x in (2, 3, 10, 11):                                               # as duas amarras
                for y in range(8):
                    q.ponto(lado, x, y, tom(corda, 0.1 if (x + y) % 2 else -0.22))
    base(m, tronco)
    p = pano(m).pintar(creme, "linho")
    for x in range(16):
        for y in range(16):
            a, b, qual = x % 5, y % 5, (x // 5 + y // 5) % 2
            if a == 0 or b == 0:                                                   # nove quadrinhos: com quatro, a linha do meio viraria uma cruz
                p.ponto("cima", x, y, tom(cafe, 0.12))
            elif not qual and a <= b:                                              # quadro sim, quadro não: o triângulo
                p.ponto("cima", x, y, tom(barro, 0.06 if (a + b) % 2 else -0.06))
            elif qual and (a + b) % 2:                                             # e a trama da rede
                p.ponto("cima", x, y, tom(barro, 0.2))
    beira(p, cafe), franja(m, [creme, barro], 4)


def vietna(m):
    """Um cesto de bambu trançado de boca para baixo e o pano xadrez do delta."""
    bambu, escuro, preto, branco = "#C9A35A", "#7A5628", "#2A2C36", "#F0EADC"

    def cesto(q):
        q.pintar(bambu, "madeira")
        for lado in LADOS:
            for x in range(14):
                for y in range(1, 7):                                              # a trama: uma tira por cima, outra por baixo
                    alto = (x // 2 + y // 2) % 2
                    q.ponto(lado, x, y, tom(bambu, (0.14 if alto else -0.16) + (0.05 if (x if alto else y) % 2 else 0)))
                q.ponto(lado, x, 0, tom(escuro, 0.1 if x % 3 else -0.2)), q.ponto(lado, x, 7, tom(escuro, 0 if x % 3 else -0.25))
    base(m, cesto)
    p = pano(m).pintar(branco, "linho")
    for x in range(16):
        for y in range(16):
            a, b = x % 4 < 2, y % 4 < 2                                            # duas listras que se cruzam: preto no preto, cinza no meio
            if a and b:
                p.ponto("cima", x, y, preto)
            elif a or b:
                p.ponto("cima", x, y, tom("#8C8A8C", 0.06 if (x + y) % 2 else -0.08))
    beira(p, preto), franja(m, [branco, preto], 4)


def persia(m):
    """Um bloco de barro com faixa de azulejo e o tapete das galinhas."""
    barro, azul, claro, roma, ouro, turquesa = "#CFA573", "#24488E", "#F1E7D2", "#A8243C", "#E8A422", "#2FA3B4"

    def bloco(q):
        q.pintar(barro, "madeira")
        for lado in LADOS:
            for x in range(14):
                for y in range(8):
                    if y in (0, 7):
                        q.ponto(lado, x, y, tom(barro, -0.3 if y else 0.14))
                    elif y in (2, 3, 4, 5):                                        # o azulejo: losangos claros no azul
                        k = abs(x % 6 - 2.5) + abs(y - 3.5)
                        q.ponto(lado, x, y, claro if k < 1.6 else turquesa if k < 2.6 else azul)
                    else:
                        q.ponto(lado, x, y, tom(barro, 0.1 if (x * 3 + y) % 5 == 0 else -0.06 if (x + y) % 3 == 0 else 0))
    base(m, bloco)
    p = pano(m).pintar(azul, "linho")
    for x0, y0, cor in ((2, 2, claro), (9, 2, ouro), (2, 9, "#E58FA0"), (9, 9, claro)):  # quatro galinhas de ponto quadrado
        for y, l in enumerate(("..a..", "b.a.a", "aaaaa", ".aaa.", "..b..")):
            for x, ch in enumerate(l):
                if ch != ".":
                    p.ponto("cima", x0 + x, y0 + y, cor if ch == "a" else ouro if cor != ouro else claro)
    for i in (7, 8):
        for q in (7, 8):
            p.ponto("cima", i, q, turquesa)
    beira(p, roma), franja(m, [claro, roma], 4)


def maia(m):
    """Uma mesa de pedra caiada com faixa vermelha e o pano branco bordado de flor."""
    cal, faixa, branco, verde = "#E4DFD0", "#A8342C", "#F7F3E8", "#3F8E46"
    flores = ("#C8322E", "#2F62B0", "#E46A93", "#EDB52E", "#7C4AA0", "#E8792E")

    def bloco(q):
        q.pintar(cal, "pedra")
        for lado in LADOS:
            for x in range(14):
                q.ponto(lado, x, 1, faixa), q.ponto(lado, x, 6, faixa)
                for y in (2, 3, 4, 5):                                             # a treliça de pedra
                    q.ponto(lado, x, y, tom(cal, -0.24) if (x + y) % 4 == 0 or (x - y) % 4 == 0 else tom(cal, 0.06))
    base(m, bloco)
    p = pano(m).pintar(branco, "linho")
    for i, (x0, y0) in enumerate(((2, 2), (6, 2), (11, 2), (2, 6), (11, 6), (2, 11), (6, 11), (11, 11))):
        cor = flores[i % 6]
        for x in range(3):
            for y in range(3):
                p.ponto("cima", x0 + x, y0 + y, tom(cor, 0.5) if x == y == 1 else tom(cor, -0.14) if (x + y) % 2 == 0 else cor)
        p.ponto("cima", x0 + 3, y0 + 1, verde) if x0 < 11 else p.ponto("cima", x0 - 1, y0 + 1, verde)
    beira(p, "#C8322E"), franja(m, [branco, "#2F62B0"], 4)


def fazenda(m):
    """Caixote de feira e pano de chita."""
    fundo = "#E2B33C"
    base(m, lambda q: tabuas(q, "#B98A54"))
    p = pano(m).pintar(fundo, "pano")
    for x0, y0, cor in ((1, 1, "#C8324A"), (9, 2, "#E9EDE4"), (4, 8, "#E9EDE4"), (11, 9, "#C8324A"), (0, 12, "#D9629A")):
        desenho(p, "cima", [".aa.f", "abba.", "abca.", ".aa.f", "f...."], {"a": cor, "b": tom(cor, -0.18), "c": "#F6D65A", "f": "#3F7D45"}, x0, y0)
    moldura(p, "cima", "#A5283A")
    beira(p, "#A5283A"), franja(m, [fundo, "#C8324A", fundo, "#3F7D45"], 5)


def praia(m):
    """Caixote de peixe azul e canga de ondas."""
    base(m, lambda q: tabuas(q, "#4E8FA8", "#23495A"))
    p = pano(m).pintar("#F2EDE0", "pano")
    onda = (0, 0, 1, 1, 1, 1, 0, 0)
    for x in range(16):
        for y in range(16):
            k = (y + onda[x % 8]) % 6
            p.ponto("cima", x, y, tom(("#2F8FA8", "#2F8FA8", "#F2EDE0", "#EE7D5A", "#EE7D5A", "#F2EDE0")[k], 0.05 if (x + y) % 2 else -0.04))
    beira(p, "#2F8FA8"), franja(m, ["#F2EDE0", "#2F8FA8", "#EE7D5A", "#F2EDE0"], 5)


def rio(m):
    """Toras amarradas, como uma jangada, e trançado de palha."""
    escura, clara = "#6B4A2B", "#D9BC7E"

    def toras(q):
        q.pintar(tom(ESCURA, -0.2), "madeira")
        for lado in LADOS:
            for x in range(14):
                for y in range(8):
                    if lado in ("frente", "tras"):                      # a ponta das toras
                        dx, dy = x % 7 - 3, y - 3.5
                        r = (dx * dx + dy * dy) ** 0.5
                        q.ponto(lado, x, y, tom("#C79A5C", 0.1 if int(r) % 2 else -0.12) if r < 3.2 else tom("#5E4024", -0.1) if r < 4 else "#2E2015")
                    else:
                        q.ponto(lado, x, y, tom("#7A5533", (-0.34, 0.06, 0.12, 0.02, -0.34, 0.06, 0.12, 0.02)[y] - (0.1 if x % 5 == 0 else 0)))
            if lado not in ("frente", "tras"):
                for x in (3, 10):
                    for y in range(8):
                        q.ponto(lado, x, y, tom(PALHA, 0.1 if y % 2 else -0.15))
    base(m, toras)
    p = pano(m).pintar(clara, "palha")
    for x in range(16):
        for y in range(16):
            p.ponto("cima", x, y, tom(escura if (x + abs(y % 8 - 4)) % 6 < 2 else clara, 0.08 if (x + y) % 2 else -0.06))
    moldura(p, "cima", escura)
    beira(p, clara, -0.2), franja(m, [clara, escura, clara], 3)


def colonia(m):
    """Caixote de tábua com flor pintada e toalha de xadrez."""
    vermelho = "#B8352F"

    def florido(q):
        tabuas(q, "#A97845", "#5B3B20", 4)
        for lado in LADOS:
            desenho(q, lado, ["f.a.f", ".aba.", "f.a.f"], {"a": "#E9E2D0", "b": "#E2B33C", "f": "#4B7F4A"}, 4, 4)
    base(m, florido)
    p = pano(m).pintar("#F1ECDF", "pano")
    for x in range(16):
        for y in range(16):
            n = (x % 4 < 2) + (y % 4 < 2)
            p.ponto("cima", x, y, ("#F1ECDF", tom(vermelho, 0.42), vermelho)[n])
    beira(p, vermelho), franja(m, ["#F1ECDF", vermelho, "#F1ECDF", vermelho], 5)


def sertao(m):
    """Baú de couro com tachas e o couro pespontado."""
    couro, ponto = "#9A5B2E", "#F0D9A8"

    def bau(q):
        q.pintar(tom(couro, -0.16), "couro")
        for lado in LADOS:
            for y in range(8):
                for x in (3, 10):
                    q.ponto(lado, x, y, tom("#5A3218", 0.05))
            for x in range(1, 14, 2):
                q.ponto(lado, x, 1, LATAO), q.ponto(lado, x, 6, LATAO)
    base(m, bau)
    p = pano(m).pintar(couro, "couro")
    moldura(p, "cima", "#6B3C1C")
    for i in range(2, 14, 2):
        for x, y in ((i, 2), (i, 13), (2, i), (13, i)):
            p.ponto("cima", x, y, ponto)
    for y in (5, 8, 11):                                                # três ondas de ponto corrido
        for x in range(3, 13):
            if x % 3 != 2:
                p.ponto("cima", x, y + (0, 1, 1, 0, -1, -1)[(x + (3 if y == 8 else 0)) % 6], ponto)
    beira(p, "#6B3C1C"), franja(m, [couro, "#6B3C1C", couro], 4)


def serra(m):
    """Caixote de tábua velha e colcha de retalhos."""
    base(m, lambda q: tabuas(q, "#8C6B47", "#3E2C1B", 3))
    p = pano(m).pintar("#8FA7B5", "pano")
    panos = ["#B5523F", "#D9C28A", "#5F7F6A", "#7A5B8C", "#CF8A3C", "#5E86A6", "#E4DCC8", "#A3485E"]
    r = random.Random(12)
    for i in range(4):
        for k in range(4):
            cor = panos[(i * 3 + k * 5) % 8]
            jeito = r.randrange(3)
            for x in range(4):
                for y in range(4):
                    claro = (x + y) % 4 == 0 if jeito == 0 else x % 2 == 0 if jeito == 1 else False
                    p.ponto("cima", i * 4 + x, k * 4 + y, tom(cor, 0.28 if claro else -0.22 if x == 3 or y == 3 else 0))
    beira(p, "#5E86A6"), franja(m, ["#5E86A6", "#E4DCC8", "#5E86A6"], 4)


def estilos():
    """Os que têm palco: um para cada função deste arquivo com o nome de um estilo de vila."""
    aqui = Path(__file__).parent / "vilas/estilos"
    return [f.stem for f in sorted(aqui.glob("*.py")) if callable(globals().get(f.stem))]


def palco(estilo):
    m = Movel(estilo, 128)
    globals()[estilo](m)
    tabua_do_campeao(m, {"edo": CLARA, "amanha": "#B9A47E", "nilo": CLARA}.get(estilo, MADEIRA))
    return m


# ---------------------------------------------------------------- tudo

def _escrever(onde, dado):
    onde.parent.mkdir(parents=True, exist_ok=True)
    onde.write_text(json.dumps(dado, separators=(",", ":")) + "\n", encoding="utf-8")


def gravar():
    v = {}
    todos = estilos()
    for e in todos:
        palco(e).salvar_bloco("palco")
        for lado, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items():
            v[f"facing={lado},povo={e}"] = {"model": f"galetocraft:block/palco/{e}", **({"y": y} if y else {})}
    _escrever(RECURSOS / "blockstates/palco.json", {"variants": v})
    _escrever(RECURSOS / "items/palco.json", {"model": {"type": "minecraft:model", "model": "galetocraft:block/palco/fazenda"}})
    print(len(todos), "palcos:", " ".join(todos))


def ver(saida):
    fundo, ims = (150, 176, 140), []
    for e in estilos():
        m = palco(e)
        faces, tex = faces_do_bloco(m.bloco("x"), m.lado), np.asarray(m.img).astype(np.float32)
        ims.append([render_geo.desenhar(faces, tex, y, p, 9, fundo) for y, p in ((28, -34), (200, -30), (0, -80))])
    larg, alt = sum(max(l[k].width for l in ims) for k in range(3)) + 12, max(i.height for l in ims for i in l) + 8
    folha = Image.new("RGB", (larg * 4, alt * -(-len(ims) // 4)), fundo)
    for i, l in enumerate(ims):
        x = i % 4 * larg
        for im in l:
            folha.paste(im, (x, i // 4 * alt + (alt - im.height) // 2))
            x += im.width + 4
    folha.save(saida)
    print(saida, folha.size, estilos())


if __name__ == "__main__":
    ver(sys.argv[2]) if sys.argv[1:2] == ["--ver"] else gravar()
