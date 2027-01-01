"""As quinze paisagens das regiões do mundo: uma janelinha de 54×26 para cada uma, usada no Atlas, no marco do recanto e nas viagens.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/regiao/<id>.png
Uso: python -I -X utf8 ferramentas/gerar_regioes.py [--ver FOLHA.png]
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/regiao"
L, A = 54, 26


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def mistura(a, b, t):
    a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


class Quadro:
    """Uma paisagem, pintada do fundo para a frente."""

    def __init__(self, nome):
        self.im = Image.new("RGB", (L, A))
        self.p = self.im.load()
        self.r = random.Random(nome)

    def ponto(self, x, y, c):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < L and 0 <= y < A:
            self.p[x, y] = rgb(c) if isinstance(c, str) else c

    def caixa(self, x, y, w, h, c):
        for i in range(w):
            for j in range(h):
                self.ponto(x + i, y + j, c)
        return self

    def ceu(self, *faixas):
        """De cima para baixo, com a passagem pontilhada."""
        n = len(faixas) - 1
        for y in range(A):
            t = y / (A - 1) * n
            i = min(int(t), n - 1)
            for x in range(L):
                f = t - i + (0.16 if (x + y) % 2 else -0.16)
                self.ponto(x, y, mistura(faixas[i], faixas[i + 1], 0 if f < 0.34 else 0.5 if f < 0.67 else 1))
        return self

    def sol(self, x, y, r, c, halo=None):
        for i in range(-r - 2, r + 3):
            for j in range(-r - 2, r + 3):
                d = math.hypot(i, j)
                if d <= r + 0.3:
                    self.ponto(x + i, y + j, c)
                elif halo and d <= r + 1.8 and (i + j) % 2:
                    self.ponto(x + i, y + j, halo)
        return self

    def nuvem(self, x, y, w, c="FFFFFF"):
        self.caixa(x, y, w, 2, c).caixa(x + 2, y - 1, w - 5, 1, c).caixa(x - 1, y + 1, w + 2, 1, mistura(c, "A8C4D8", 0.35))
        return self

    def morro(self, base, alto, passo, fase, c, luz=None, rude=0.0):
        """Um perfil ondulado cheio até embaixo, com a beira acesa."""
        for x in range(L):
            y = base - alto * (0.5 + 0.5 * math.sin(x / passo + fase)) - (self.r.random() * rude if rude else 0)
            y = int(round(y))
            self.caixa(x, y, 1, A - y, c)
            if luz:
                self.ponto(x, y, luz)
        return self

    def chao(self, y, c, pintas=(), quantas=0.16):
        for j in range(y, A):
            for x in range(L):
                self.ponto(x, j, self.r.choice(pintas) if pintas and self.r.random() < quantas else c)
        return self

    def serra(self, base, picos, c, luz, neve=None, ate=3):
        """Montanhas de ponta, com a luz vindo da esquerda."""
        for x0, alto, larga in picos:
            for j in range(alto):
                meia = larga * (j + 1) / alto / 2
                for x in range(int(x0 - meia), int(x0 + meia) + 1):
                    self.ponto(x, base - alto + j, (neve if neve and j < ate + (x % 3 == 0) else None) or (luz if x < x0 - meia * 0.1 else c))
                if neve and j < ate:
                    for x in range(int(x0 + 1), int(x0 + meia) + 1):
                        self.ponto(x, base - alto + j, mistura(neve, "7E9AB8", 0.35))
            self.caixa(0, base, 0, 0, c)
        return self

    def redonda(self, x, y, r, folha, tronco="6E4528", alto=4):
        """Árvore de copa redonda; (x, y) é o pé dela."""
        self.caixa(x, y - alto, 1 if r < 4 else 2, alto, tronco)
        cy = y - alto - r + 1
        for i in range(-r, r + 1):
            for j in range(-r, r + 1):
                d = math.hypot(i, j * 1.1)
                if d <= r + 0.2:
                    t = (i + j) / (2 * r)
                    self.ponto(x + i, cy + j, mistura(folha, "FFFFFF", 0.26) if t < -0.32 else mistura(folha, "0E1A10", 0.3) if t > 0.3 else folha)
        for _ in range(r * 2):
            i, j = self.r.randint(-r + 1, r - 1), self.r.randint(-r + 1, r - 1)
            if math.hypot(i, j) < r - 0.5:
                self.ponto(x + i, cy + j, mistura(folha, "0E1A10", 0.16))
        return self

    def pinheiro(self, x, y, alto, folha, neve=None, tronco="5A3A22"):
        self.caixa(x, y - 2, 1, 2, tronco)
        for j in range(alto):
            meia = (j % 3 + 1 + j // 3) * 0.8 if j else 0
            for i in range(-int(meia), int(meia) + 1):
                self.ponto(x + i, y - 2 - alto + j, mistura(folha, "FFFFFF", 0.16) if i < 0 else folha if i == 0 else mistura(folha, "0A1612", 0.28))
            if neve and j % 3 != 1:
                self.ponto(x - int(meia), y - 2 - alto + j, neve), self.ponto(x - int(meia) + 1, y - 2 - alto + j, neve)
        return self

    def acacia(self, x, y, alto, folha, lado=1):
        for j in range(alto):
            self.ponto(x + (j * lado) // 3, y - 1 - j, "7A5A44")
        topo, cx = y - alto - 1, x + alto * lado // 3
        self.caixa(cx - 5, topo, 11, 2, folha).caixa(cx - 3, topo - 1, 7, 1, mistura(folha, "FFFFFF", 0.25)).caixa(cx - 5, topo + 1, 11, 1, mistura(folha, "14180A", 0.28))
        return self

    def espelho(self, y, c, brilho, fundo=None, quanto=0.1):
        """Água: a linha clara no alto, riscos de luz e o fundo mais escuro."""
        for j in range(y, A):
            for x in range(L):
                self.ponto(x, j, mistura(c, fundo or c, (j - y) / max(1, A - y)))
        for _ in range(int(L * (A - y) * quanto / 3)):
            x, j = self.r.randrange(L), self.r.randrange(y, A)
            self.caixa(x, j, self.r.randint(2, 4), 1, mistura(c, brilho, 0.55))
        self.caixa(0, y, L, 1, brilho)
        return self

    def flor(self, x, y, c, haste="3E7A34"):
        self.ponto(x, y, haste), self.ponto(x, y - 1, c)
        return self


def campina(q):
    q.ceu("78BDEB", "A6D8F4", "DDF0F2").sol(44, 5, 3, "FFE27A", "FFF3BE").nuvem(8, 5, 11).nuvem(25, 3, 7)
    q.morro(15, 3, 8, 0.5, "7FB85A", "9CCF6E").morro(19, 3, 11, 2.4, "6AA84A", "8CC85E")
    q.chao(20, "5E9C40", ("6FB04C", "4F8A36"))
    q.redonda(8, 18, 4, "4F8F3A")
    for x, y in ((35, 20), (40, 21), (45, 20)):                 # fardos de feno
        q.caixa(x - 2, y - 2, 4, 3, "E0B040").caixa(x - 2, y - 2, 4, 1, "F4CF6A").caixa(x - 1, y - 2, 1, 3, "B8442E")
    for x, y, c in ((16, 23, "FFD23E"), (20, 24, "FFFFFF"), (24, 22, "FFD23E"), (29, 24, "E0503C"), (33, 24, "FFD23E"), (48, 24, "FFFFFF"), (4, 23, "E0503C"), (11, 24, "FFD23E")):
        q.flor(x, y, c)


def bosque(q):
    q.ceu("8CC8EC", "C4E4F0", "F6E2E6").nuvem(22, 4, 9)
    q.morro(16, 4, 7, 1, "8FB86E", "A8CC82").chao(19, "6CA84E", ("7CB85C", "588E40"))
    q.redonda(5, 19, 5, "F0A0C0", "5A3A32", 4).redonda(49, 20, 5, "F0A0C0", "5A3A32", 4)
    q.redonda(16, 18, 4, "7CB04C", "E8E4D8", 5).redonda(39, 18, 4, "5E9A3E", "6E4528", 4).redonda(28, 20, 5, "F4B2CC", "5A3A32", 5)
    for i in range(20):
        q.ponto(q.r.randrange(L), q.r.randrange(18, A), q.r.choice(("F8C8DA", "F0A0C0", "FFF0F4")))


def mata_escura(q):
    q.ceu("3A2E5A", "5A4470", "8A6A80").sol(40, 5, 3, "E8DCC8", "9C88A0")
    q.morro(15, 4, 6, 2, "3A3350", "4A4062").chao(20, "3E4A34", ("4A583C", "32402C"))
    for x, r in ((6, 5), (18, 5), (48, 5)):
        q.redonda(x, 21, r, "34502E", "3E2A20", 5)
    for x, y, t, c in ((29, 22, 4, "C8402E"), (38, 21, 3, "A8754A")):    # cogumelos gigantes
        q.caixa(x - 1, y - t * 2 + 1, 2, t * 2, "E4D8C0")
        q.caixa(x - t - 1, y - t * 2 - 1, t * 2 + 2, 3, c).caixa(x - t, y - t * 2 - 2, t * 2, 1, mistura(c, "FFFFFF", 0.22)).caixa(x - t - 1, y - t * 2 + 1, t * 2 + 2, 1, mistura(c, "000000", 0.3))
        if t == 4:
            for a, b in ((-3, -9), (0, -10), (3, -9)):
                q.ponto(x + a, y + b + 1, "F4ECE0")
    q.caixa(12, 22, 4, 3, "E08A2A").caixa(12, 22, 4, 1, "F0A848").ponto(13, 23, "FFF2A0"), q.ponto(15, 23, "FFF2A0"), q.ponto(14, 24, "FFF2A0")
    for x, y in ((22, 12), (33, 9), (44, 16), (11, 14)):
        q.ponto(x, y, "FFF6A8")


def brejo(q):
    q.ceu("7E9A7A", "A8BC8E", "D0CFA0").morro(15, 4, 6, 0.4, "5A7448", "6A8654")
    q.espelho(18, "5E7E5A", "A4BC86", "3C5840", 0.08)
    for x, r in ((8, 5), (44, 5)):
        q.redonda(x, 20, r, "4C6A34", "5A4630", 5)
        for i in range(-r, r + 1, 2):                            # cipós pendurados
            q.caixa(x + i, 14, 1, 2 + abs(i) % 3, "6E8C48")
    q.redonda(26, 18, 3, "56763C", "5A4630", 3)
    for x, y in ((17, 22), (22, 24), (33, 21), (37, 24), (28, 22)):
        q.caixa(x, y, 4, 1, "6FA84A").ponto(x + 1, y - 1 if x in (22, 33) else y, "F4C4D8" if x in (22, 33) else "86C05C")
    for x in (2, 4, 51, 49):
        q.caixa(x, 16, 1, 7, "8CAA50").caixa(x, 15, 1, 2, "6E4528")


def taiga(q):
    q.ceu("8AB0C4", "B4CCD0", "DCE0CC").serra(17, ((14, 9, 22), (36, 11, 26)), "7C93A0", "93A9B2")
    q.morro(18, 3, 7, 1, "4E7A58", "5E8C66").chao(21, "5A6E3C", ("6A8046", "6E5436"))
    for x, y, h in ((4, 22, 13), (11, 21, 10), (19, 22, 14), (28, 21, 10), (47, 22, 14), (40, 21, 11), (52, 22, 9)):
        q.pinheiro(x, y, h, "35604A")
    for x in (24, 33, 35):
        q.caixa(x, 22, 3, 2, "4A7A3A").ponto(x + 1, 22, "D8402E")


def neve(q):
    q.ceu("7FB2DC", "B6D8EE", "EAF4F8").serra(17, ((10, 8, 20), (40, 10, 26)), "9AB8D0", "C4DAE8", "FFFFFF", 4)
    q.chao(18, "F2F8FC", ("FFFFFF", "DCEAF4")).morro(21, 3, 9, 1.2, "E6F1F8", "FFFFFF")
    for x, y, h in ((6, 21, 11), (14, 20, 8), (49, 21, 11)):
        q.pinheiro(x, y, h, "3E6A5C", "FFFFFF")
    for x, h in ((27, 13), (32, 9), (23, 7)):                    # pontas de gelo
        for j in range(h):
            q.caixa(x - j // 5, 22 - h + j, 1 + j // 3, 1, "8FD0EE").ponto(x - j // 5, 22 - h + j, "DDF4FF")
    for _ in range(18):
        q.ponto(q.r.randrange(L), q.r.randrange(0, 20), "FFFFFF")


def picos(q):
    q.ceu("5E8FC0", "93BEDD", "D4E6EC").nuvem(3, 11, 12).nuvem(41, 13, 12)
    q.serra(25, ((12, 15, 26), (44, 17, 26)), "6E7680", "8F98A2", "FFFFFF", 4).serra(26, ((28, 23, 32),), "7E8690", "A4ADB6", "FFFFFF", 6)
    q.chao(24, "7A8088", ("8C929A", "686E76"))
    q.caixa(28, 0, 1, 3, "D08850")
    for x, y in ((31, 0), (30, 1), (31, 2), (30, 3), (29, 4)):   # o raio
        q.ponto(x, y, "FFF4A0")


def savana(q):
    q.ceu("F0B060", "F8CC80", "FCE8B4").sol(28, 10, 5, "FFF4C4", "FFE09A")
    q.morro(18, 3, 9, 0.2, "C89A48", "DCB05A").chao(19, "C8A04A", ("DCB65E", "B08A3A"))
    q.acacia(8, 21, 9, "7E8E36").acacia(43, 22, 11, "74842E", -1).acacia(20, 19, 5, "8C9A42")
    q.caixa(30, 22, 5, 1, "6E4528").caixa(31, 20, 3, 2, "F08A2A").ponto(32, 19, "FFD23E"), q.ponto(32, 21, "FFF2A0")
    for x in range(0, L, 5):
        q.caixa(x + q.r.randrange(3), 23, 1, 2, "E4C470")


def terras_secas(q):
    q.ceu("6FB0DC", "B0D4E4", "F6DCB0").sol(8, 5, 3, "FFF0A8", "FFF8D8")
    for x, w, y in ((28, 20, 7), (4, 15, 13)):                   # mesas de barro em listras
        for j in range(y, 21):
            lista = ("D8743C", "C05A30", "E8A060", "B04A2C", "E4C090")[(j * 2 + j // 3) % 5]
            a = (j - y) // 4
            q.caixa(x - a, j, w + 2 * a, 1, lista).caixa(x + w + a - 3, j, 3, 1, mistura(lista, "5A2418", 0.3))
    q.chao(20, "E4A85A", ("F0BC70", "D08E44"))
    for x, y, h in ((22, 23, 8), (49, 24, 6)):                   # cactos de braço
        q.caixa(x, y - h, 2, h, "4E8A3E").caixa(x, y - h, 1, h, "6AAA50").caixa(x - 2, y - h + 2, 1, 3, "4E8A3E").caixa(x - 1, y - h + 4, 1, 1, "4E8A3E").caixa(x + 3, y - h + 1, 1, 3, "4E8A3E").ponto(x + 2, y - h + 3, "4E8A3E")
    q.caixa(36, 22, 3, 3, "B8603A").caixa(36, 22, 3, 1, "D88050").caixa(37, 21, 1, 1, "8A4428")


def selva(q):
    q.ceu("5EAE8E", "96CC9E", "D4E8B4").morro(15, 5, 5, 0.6, "3E8450", "54A062")
    q.chao(20, "3E7E34", ("4E9640", "2E6628"))
    q.caixa(25, 9, 5, 12, "BCE4F0").caixa(26, 9, 1, 12, "FFFFFF").caixa(23, 20, 9, 2, "8CCCE4")  # a cachoeira
    q.redonda(6, 21, 6, "3A8A34", "6A4A2A", 6).redonda(46, 21, 6, "3A8A34", "6A4A2A", 6).redonda(17, 20, 4, "4C9E3E", "6A4A2A", 4)
    for x in (33, 35, 38):                                       # bambus
        q.caixa(x, 7 + x % 4, 1, 15, "9CC44C").ponto(x, 11, "6E9434"), q.ponto(x, 16, "6E9434"), q.caixa(x + 1, 8 + x % 4, 2, 1, "6EAA3C")
    q.caixa(13, 22, 4, 3, "7EB43C").caixa(14, 22, 1, 3, "B8DA60")
    for x, y, c in ((2, 9, "E8402E"), (49, 11, "FFC23D"), (20, 23, "F06AA0"), (41, 24, "FFC23D")):
        q.ponto(x, y, c), q.ponto(x + 1, y, c)


def mar_quente(q):
    q.ceu("58B8E8", "9CDCF0", "E2F6EE").sol(12, 5, 3, "FFF0A0", "FFFAD8").nuvem(30, 4, 10)
    q.espelho(11, "3CC6CC", "C8F8F0", "1E8EA8", 0.08)
    for x in range(L):                                           # a praia que entra pelo canto
        y = 24 - max(0, (x - 24) / 3.4)
        q.caixa(x, int(y), 1, A - int(y), "F0DCA0").ponto(x, int(y), "FFFFFF")
    for j in range(11):                                          # o coqueiro
        q.ponto(45 - j // 4, 17 - j, "8A5E3A")
    for dx, dy in ((-5, 1), (-4, 0), (-3, -1), (-2, -1), (-1, 0), (1, 0), (2, -1), (3, -1), (4, 0), (5, 1), (0, -1), (-4, 1), (4, 1), (-2, 1), (2, 1)):
        q.ponto(42 + dx, 6 + dy, "4E9A3E" if dy < 1 else "36782C")
    for x, y, c in ((4, 22, "F06A8E"), (8, 24, "F2A83C"), (12, 21, "A064D8"), (17, 24, "F06A8E")):  # corais
        q.caixa(x, y - 2, 1, 3, c).caixa(x - 1, y - 2, 1, 1, c).caixa(x + 1, y - 1, 1, 1, c)


def mar_frio(q):
    q.ceu("4A6E94", "7E9EB8", "C0CED2").nuvem(6, 5, 14, "D4DCE2").nuvem(33, 7, 12, "D4DCE2")
    q.espelho(13, "2F5F92", "9CC4DC", "16305A", 0.12)
    for j in range(8):                                           # o gelo que flutua
        q.caixa(37 - j, 7 + j, 4 + j * 2, 1, "E8F4FA").caixa(38 + j // 2, 7 + j, 3 + j // 2, 1, "B4D2E4")
    q.caixa(29, 14, 20, 1, "7CB0D0")
    for x, h in ((6, 9), (11, 7), (16, 10), (22, 6)):           # algas
        for j in range(h):
            q.ponto(x + (j // 2) % 2, A - 1 - j, "4E8A4E" if j % 2 else "6AA860")
    q.caixa(44, 21, 6, 5, "4E9A90").caixa(44, 21, 6, 1, "7CC8BC").caixa(46, 23, 2, 2, "E8FFF4")


def cavernas(q):
    q.caixa(0, 0, L, A, "1C1830")
    for x in range(L):
        t = 4 + 3 * math.sin(x / 4) + 2 * math.sin(x / 2.1 + 1)
        b = 20 + 2 * math.sin(x / 5 + 2)
        for y in range(A):
            if y < t or y > b:
                borda = abs(y - t) < 1.2 or abs(y - b) < 1.2
                q.ponto(x, y, "6E6688" if borda else q.r.choice(("3A3450", "443C5C", "3A3450")))
    for x, h in ((9, 7), (16, 4), (40, 6), (47, 9)):            # pingos de pedra
        for j in range(h):
            q.caixa(x - (h - j) // 4, 4 + j, 1 + (h - j) // 3, 1, "8A7A6E").ponto(x - (h - j) // 4, 4 + j, "A89684")
    for x, y, h in ((25, 22, 9), (29, 23, 6), (22, 23, 5), (33, 22, 4)):  # cristais
        for j in range(h):
            q.caixa(x - (j > 1), y - h + j, 2 if j > 1 else 1, 1, "A06AE0").ponto(x - (j > 1), y - h + j, "DCB4FF")
    for x, y in ((4, 11), (13, 15), (37, 13), (44, 17), (50, 12), (19, 10)):
        q.ponto(x, y, "FFD27A"), q.ponto(x, y - 1, "6EA84C")


def nether(q):
    q.ceu("3A0E14", "6A1A1C", "B8442A").morro(13, 6, 4, 0.8, "4A1418", "6A2022", 2)
    for x, h in ((10, 15), (38, 12)):                            # lava que cai
        q.caixa(x, 0, 3, h + 6, "F08A24").caixa(x + 1, 0, 1, h + 6, "FFD860")
    q.espelho(19, "F07A1E", "FFE070", "C8401A", 0.14)
    q.morro(24, 3, 6, 2, "5E1C20", "8A2E2C")
    for x, c in ((20, "B8282E"), (47, "1E9A8C"), (29, "B8282E")):  # fungos gigantes
        q.caixa(x, 13, 2, 11, mistura(c, "20101C", 0.45)).caixa(x - 4, 10, 10, 3, c).caixa(x - 3, 9, 8, 1, mistura(c, "FFFFFF", 0.2)).caixa(x - 4, 13, 2, 2, c).caixa(x + 4, 13, 2, 3, c)
        q.ponto(x - 2, 11, "FFD27A"), q.ponto(x + 3, 12, "FFD27A")


def fim(q):
    q.caixa(0, 0, L, A, "100C1E")
    for _ in range(40):
        q.ponto(q.r.randrange(L), q.r.randrange(A), q.r.choice(("3E3460", "6A5A94", "B8A8E0")))
    for x0, w, y in ((27, 38, 17), (6, 10, 9), (48, 9, 7)):    # ilhas soltas
        for x in range(-w // 2, w // 2 + 1):
            fundo = int((1 - (2 * x / w) ** 2) * w / 5 + 1)
            q.caixa(x0 + x, y, 1, fundo + 1, "C8BC84").ponto(x0 + x, y, "F0E8B0"), q.ponto(x0 + x, y + fundo, "8E8458")
    for x, h in ((18, 9), (36, 7)):                              # plantas do coro
        q.caixa(x, 17 - h, 1, h, "8A5E96").caixa(x - 2, 17 - h + 2, 2, 1, "8A5E96").caixa(x - 2, 17 - h, 1, 2, "B48AC0").caixa(x + 1, 17 - h + 4, 2, 1, "8A5E96").caixa(x + 2, 17 - h + 2, 1, 2, "B48AC0").ponto(x, 16 - h, "E4C8F0")
    for x in (25, 30):                                           # a torre de púrpura
        q.caixa(x, 8, 1, 9, "B080B0")
    q.caixa(25, 7, 6, 10, "A878AC").caixa(25, 7, 2, 10, "C49CC8").caixa(24, 6, 8, 1, "D8B4DC").caixa(27, 12, 2, 2, "F4E8FF").ponto(27, 3, "FFFFFF"), q.caixa(27, 4, 1, 2, "E8E0D0")


TODAS = (campina, bosque, mata_escura, brejo, taiga, neve, picos, savana, terras_secas, selva, mar_quente, mar_frio, cavernas, nether, fim)


def main():
    SAIDA.mkdir(parents=True, exist_ok=True)
    feitas = []
    for f in TODAS:
        q = Quadro(f.__name__)
        f(q)
        q.im.save(SAIDA / f"{f.__name__}.png")
        feitas.append(q.im)
    if sys.argv[1:2] == ["--ver"]:
        folha = Image.new("RGB", (3 * (L + 4) * 5, 5 * (A + 4) * 5), (240, 225, 190))
        for i, im in enumerate(feitas):
            folha.paste(im.resize((L * 5, A * 5), Image.NEAREST), (i % 3 * (L + 4) * 5 + 10, i // 3 * (A + 4) * 5 + 10))
        folha.save(sys.argv[2])


if __name__ == "__main__":
    main()
