"""Os ovos geradores, um por espécie: cada ovo já tem a cara, a crista e a pele do galeto que sai dele.

    python3 ferramentas/gerar_ovos.py                 grava as texturas (os modelos não mudam)
    python3 ferramentas/gerar_ovos.py --ver SAIDA.png só desenha a folha de conferência
"""
import math
import sys

import numpy as np

from itens import LUZ, N, Item, mistura, prancha, rampa, rgb

BICO, VERMELHO, OURO, OSSO = "#F2A62E", "#D8322E", "#F2C23A", "#F6EBD2"


class Ovo(Item):
    """Um item que sabe que é ovo: guarda o tom de cada pixel da casca para a estampa sair iluminada junto com ela."""

    def casca(self, cor, cy=17.6, rx=9.3, ry=11.6):
        u, v = self.x - 16, self.y - cy
        meia = rx * (1 + 0.17 * v / ry)
        r2 = (u / meia) ** 2 + (v / ry) ** 2
        nz = np.sqrt(np.clip(1 - r2, 0, 1))
        self.tons = rampa(cor, 1.1)
        self._pintar(r2 <= 1, u / meia, v / ry, nz, cor, "liso", u, v, tons=self.tons)
        self.pele = {(int(x), int(y)): min(range(6), key=lambda t: sum(abs(int(a) - b) for a, b in zip(self.out[y, x, :3], self.tons[t])))
                     for y, x in np.argwhere(self.peca == self.n)}
        return self

    def estampa(self, cor, onde, contraste=1.0):
        """Pinta de outra cor os pixels da casca escolhidos por {@code onde(x, y)}, no mesmo tom de luz."""
        pal = rampa(cor, contraste)
        for (x, y), t in self.pele.items():
            if onde(x, y):
                self.ponto(x, y, pal[t])
        return self

    def carimbo(self, x, y, linhas, cor):
        """Um desenho de letras na casca: 'x' = cor, no tom da luz."""
        pontos = {(x + i, y + j) for j, l in enumerate(linhas) for i, c in enumerate(l) if c == "x"}
        return self.estampa(cor, lambda a, b: (a, b) in pontos)

    def cara(self, olho=OURO, bico=BICO, sobra="#1E1218", y=15, pele=None, papada=None, brilha=False):
        """Sobrancelha brava, olho e bico. {@code pele}: a mancha clara em volta. {@code papada}: a barbela."""
        if pele:
            self.estampa(pele, lambda a, b: ((a - 15.5) / 6.6) ** 2 + ((b - y - 2) / 5.2) ** 2 <= 1)
        for lado in (-1, 1):
            q = lambda a, b, c, br=False: self.ponto(int(15.5 + lado * (a + 0.5)), b, c, br)
            q(2, y - 1, sobra), q(3, y - 2, sobra), q(4, y - 2, sobra), q(5, y - 3, sobra), q(5, y - 2, sobra), q(3, y - 1, sobra), q(4, y - 1, sobra)
            q(2, y, sobra), q(3, y, olho, brilha), q(4, y, mistura(olho, "#FFFFFF", 0.75)), q(5, y, sobra), q(3, y + 1, mistura(olho, sobra, 0.35)), q(4, y + 1, sobra)
        claro, escuro = mistura(bico, "#FFFFFF", 0.35), mistura(bico, "#5A2A08", 0.45)
        for x in (14, 15, 16, 17):
            self.ponto(x, y + 2, claro if x < 16 else bico)
        self.ponto(15, y + 1, claro), self.ponto(16, y + 1, bico), self.ponto(15, y + 3, bico), self.ponto(16, y + 3, escuro), self.ponto(14, y + 3, escuro), self.ponto(17, y + 3, escuro)
        if papada:
            self.ponto(15, y + 4, papada), self.ponto(16, y + 4, mistura(papada, "#2A0810", 0.3)), self.ponto(15, y + 5, mistura(papada, "#2A0810", 0.35)), self.ponto(16, y + 5, mistura(papada, "#2A0810", 0.5))
        return self


# ---------------------------------------------------------------- cristas (vão por trás da casca)

def crista(i, cor=VERMELHO, alto=0.0, tam=1.0):
    for x, y, r in ((20.4, 6.6, 2.5), (11.8, 6.8, 2.3), (16, 5, 3.1)):
        i.bola(x, y - alto, r * tam, r * 1.15 * tam, cor)
    return i


def topete(i, cor, fios, raio=1.7):
    """Penas penteadas: cada fio é uma lista de pontos, da raiz para a ponta."""
    for f in fios:
        i.cano(f, lambda s, r=raio: r * (1 - 0.72 * s), cor)
    return i




# ---------------------------------------------------------------- as espécies

def cocorak(i):
    crista(i)
    i.casca("#F0DDB0")
    i.carimbo(7, 20, ["..xxx.", ".x...x", "x..x.x", "x...x.", ".x....", "..xxx."], "#5E2F8E").carimbo(18, 20, [".xxx..", "x...x.", "x.x..x", ".x...x", "....x.", ".xxx.."], "#5E2F8E")
    i.carimbo(6, 14, ["xx", ".x", "xx"], "#5E2F8E").carimbo(24, 14, ["xx", "x.", "xx"], "#5E2F8E")
    i.cara("#F2C23A", papada=VERMELHO)


def cocorion(i):
    topete(i, "#E6D8EE", (((19, 8), (22, 5), (27, 4)), ((17, 7), (19, 3), (24, 1.4)), ((15, 7), (15, 3), (18.5, 0.8))), 2.1)
    i.casca("#F2EFF2")
    i.estampa("#3E7A4E", lambda x, y: (y + x // 3) % 4 < 2 and y > 21 and x < 15)
    i.estampa("#C83A3A", lambda x, y: (y - x // 4) % 5 < 2 and y > 23 and x > 16)
    i.carimbo(20, 17, ["x.x", ".x.", "x.x"], "#D8483E")
    i.cara("#7AC05A")


def cocorrego(i):
    topete(i, "#26407E", (((12, 8), (11, 4), (7, 2.4)), ((15, 7), (15, 3), (11, 0.9)), ((18, 7), (20, 3.4), (17, 1))), 2.2)
    i.bola(21, 6.6, 1.9, 2.2, VERMELHO)
    i.casca("#F07428")
    i.estampa("#4A7EC4", lambda x, y: y < 20 - abs(x - 15.5) * 0.35)
    i.estampa("#F6F0E4", lambda x, y: y > 24 and y - 26 <= 1.4 * math.sin(x * 1.25) and y - 26 > 1.4 * math.sin(x * 1.25) - 1.3)
    i.estampa(OURO, lambda x, y: y in (22, 23) and (x + y) % 3), i.carimbo(14, 22, ["xxxx", "x..x", "x..x"], OURO)
    i.cara("#F2D24A", papada=VERMELHO)


def esporoco(i):
    i.bola(15, 7.5, 7, 5, "#C4283A")
    topete(i, "#C4283A", (((10, 8), (6, 7), (4, 11)), ((13, 5), (9, 1.6), (5, 3)), ((17, 5), (20, 1.2), (24.4, 2.4))), 2.0)
    i.casca("#2E5A3A")
    for x, y in ((8, 21), (12, 24), (17, 22), (21, 25), (22, 19)):
        i.carimbo(x, y, [".xx", "xxx", "xx."], "#8EBE4E")
    i.cara("#8AD04A", pele="#F2E2C4")
    for a, b in ((0, -2.4), (2.3, -0.7), (1.4, 2), (-1.4, 2), (-2.3, -0.7)):  # a flor na têmpora
        i.bola(24.4 + a, 9.6 + b, 1.7, 1.7, "#E8568A")
    i.bola(24.4, 9.6, 1.3, 1.3, OURO)


def pirococo(i):
    for p in (((9, 10), (5.6, 5.4), (4.4, 0.8)), ((23, 10), (26.4, 5.4), (27.6, 0.8))):  # as duas penas de ouro
        i.cano(p, lambda s: 1.4 - 0.9 * s, OURO)
    topete(i, "#D0202C", (((12, 8), (10.6, 4), (11, 0.8)), ((16, 7), (16, 3), (16, 0.2)), ((20, 8), (21.4, 4), (21, 0.8))), 2.5)
    i.casca("#C4202C")
    i.estampa("#8E1420", lambda x, y: (x * 2 + y) % 7 < 2 and y > 24), i.estampa("#F2A62E", lambda x, y: y > 25 and abs(x - 15.5) > 5 and (x + y) % 5 == 0)
    i.estampa("#F6E6C4", lambda x, y: y > 22 and abs(x - 15.5) < 4.6 - (y - 22) * 0.2)  # o peito claro
    i.estampa("#F4EEF8", lambda x, y: 20 <= y - abs(x - 15.5) * 0.12 * -1 <= 23), i.estampa("#8A3CB4", lambda x, y: 21 <= y + abs(x - 15.5) * 0.12 <= 22.4 and x % 5 == 1)  # a gola de gala
    i.carimbo(14, 23, [".xx.", "xxxx", ".xx."], OURO), i.ponto(15, 24, "#FF7A1E", True), i.ponto(16, 24, "#FFB83A", True)  # a medalha de brasa
    i.cara("#F2A62E", pele="#F6E6C4", papada=VERMELHO)
    i.estampa("#9A4CC8", lambda x, y: y in (11, 12) and abs(x - 15.5) < 7.4 and (y == 11 or abs(x - 15.5) > 2))  # a máscara roxa da testa


def axococo(i):
    for lado in (-1, 1):  # as brânquias
        for y0, y1, x1 in ((12, 6.4, 11.6), (15, 12, 13.4), (18, 18.4, 13)):
            i.cano(((16 + lado * 7, y0), (16 + lado * 10, (y0 + y1) / 2 - 0.5), (16 + lado * x1, y1)), lambda s: 1.8 - 0.7 * s, "#4A9AE4")
    crista(i, "#E87AA8", 0.2, 0.9)
    i.casca("#F4AECA")
    i.estampa("#FBE8E4", lambda x, y: ((x - 15.5) / 6) ** 2 + ((y - 25) / 5.4) ** 2 <= 1)
    i.estampa("#E06A9E", lambda x, y: (x * 5 + y * 7) % 19 == 0 and y < 22)
    i.cara("#6AD0F2", papada="#E06A9E")


def cabacoco(i):
    i.casca("#7A2A46")
    i.estampa("#E8C9A8", lambda x, y: y > 21 and (x + y) % 5 == 0 and x not in (14, 15, 16, 17))
    i.cara("#FFD85A", brilha=True)
    for y in range(21, 26):  # a janela acesa
        for x in range(13, 19):
            i.ponto(x, y, "#4A2A1E" if x in (13, 18) or y in (21, 25) else "#FFE48A" if (x + y) % 3 else "#F2A63A", True)
    # o telhado de palha roxa
    i.placa(((16, 0.8), (29, 11.4), (26.4, 13), (16, 8), (5.6, 13), (3, 11.4)), "#7A3E8E", "palha")
    i.cano(((14.6, 1.6), (17.4, 1.6)), 1.4, "#B07AC4"), i.cano(((22, 4.6), (22, 1.4), (25, 0.8)), 1.0, "#9A6ABA")


def carangoco(i):
    for lado in (-1, 1):  # as pinças
        x = 16 + lado * 11.4
        i.cano(((16 + lado * 8, 22), (x, 20)), 1.5, "#C83E2E"), i.bola(x + lado * 0.6, 16.6, 3.2, 3.9, "#E8553C")
        i.placa(((x + lado * 0.4, 16.4), (x - lado * 0.8, 11.6), (x + lado * 2.2, 11.6)), "#2A0E12", chanfro=0.2, borda=False)
    crista(i)
    i.casca("#E8553C")
    i.estampa("#F6E6CC", lambda x, y: ((x - 15.5) / 5.6) ** 2 + ((y - 26) / 5) ** 2 <= 1)
    i.estampa("#D8B894", lambda x, y: y in (24, 27) and abs(x - 15.5) < 5)
    i.estampa("#3E6AB4", lambda x, y: y < 11 and (x - 9) ** 2 + (y - 9) ** 2 < 14 or x > 20 and (x - 24) ** 2 + (y - 11) ** 2 < 7)
    i.cara("#F6EBD2", papada=VERMELHO)


def castoroco(i):
    for x in (8.6, 23.4):
        i.bola(x, 9, 2.4, 2.6, "#7A4626"), i.bola(x, 9.4, 1.1, 1.2, "#D8A07A", borda=False)
    crista(i, tam=0.95)
    i.casca("#8E5832")
    i.estampa("#4A2C1C", lambda x, y: y > 23), i.estampa("#6E4630", lambda x, y: y > 24 and (x + y) % 3 == 0)
    i.cara("#F2D8A0", pele="#EFD9B4")
    for x in (15, 16):
        i.ponto(x, 19, "#FFFFFF"), i.ponto(x, 20, "#E8E4DC")


def cocorvolt(i):
    i.casca("#454068")
    i.carimbo(8, 20, ["..xx", ".xx.", "xxxx", "..xx", ".xx.", ".x.."], "#FFD83A").carimbo(20, 20, ["xx..", ".xx.", "xxx.", ".xx.", "..x."], "#FFD83A")
    i.estampa("#5E6AA8", lambda x, y: 13 <= y <= 19 and 9 < x < 22)
    i.cara("#6AE8F2", y=16, brilha=True)
    i.placa(((16, 1.2), (30, 10.6), (28.4, 12.8), (3.6, 12.8), (2, 10.6)), "#5A4A86", "palha")  # o chapéu largo
    i.cano(((2.6, 12), (29.4, 12)), 1.0, OURO), i.bola(16, 2.4, 1.8, 1.6, OURO)


def espinhoco(i):
    for x0, y0, x1, y1 in ((8, 11, 3.4, 8), (7, 16, 2, 15.4), (24, 11, 28.6, 8), (25, 16, 30, 15.4), (12, 7, 9, 2), (20, 7, 23, 2)):
        i.cano(((x0, y0), (x1, y1)), lambda s: 1.5 - 1.1 * s, "#C98A62")
    crista(i, alto=0.3, tam=0.95)
    i.casca("#66A03E")
    i.estampa("#4A7A2E", lambda x, y: x in (9, 13, 18, 22))
    i.estampa("#F6EBC8", lambda x, y: (x in (11, 20) and y % 4 == 1 or x in (7, 15, 24) and y % 4 == 3) and y > 18)
    i.cara("#F2D24A", papada=VERMELHO)
    i.desenho(22, 10, [".p.", "pyp", ".p."], {"p": "#F27AAE", "y": OURO})


def faiscoco(i):
    topete(i, "#D8322E", (((12, 8), (8, 5), (6, 1.6)), ((16, 7), (14, 3), (15.6, 0.4)), ((20, 8), (24, 5), (26, 1.8))), 2.5)
    i.casca("#C82E2C")
    i.carimbo(7, 20, ["xxxxx", "x...x", "x.x.x", "x.xxx", "x....", "xxxx."], OURO).carimbo(20, 20, ["xxxxx", "x...x", "x.x.x", "xxx.x", "....x"], OURO)
    i.estampa(OURO, lambda x, y: y == 10 or y == 11 and x % 3 == 0)
    i.cara("#FFE27A", y=15)
    for x, y in ((15, 23), (16, 23), (14, 24), (15, 24), (16, 24), (17, 24), (14, 25), (17, 25), (15, 25), (16, 25), (15, 26), (16, 26)):  # a lanterninha
        i.ponto(x, y, "#FFF2B0" if y == 24 else "#FFC23A", True)


def frankoco(i):
    for x, s in ((5.4, -1), (26.6, 1)):  # os parafusos
        i.cano(((x, 18), (x + s * 2, 18)), 1.3, "#A8AEB8", "metal"), i.cano(((x + s * 2.6, 16.4), (x + s * 2.6, 19.6)), 1.0, "#C8CED8", "metal")
    crista(i, "#D8322E")
    i.casca("#3E3A46")
    i.estampa("#9ABE52", lambda x, y: y < 21)
    i.estampa("#1E1A22", lambda x, y: y == 21 or y in (20, 22) and x % 3 == 0)
    i.estampa("#E8E4D8", lambda x, y: y > 23 and abs(x - 15.5) < 4 - (y - 23) * 0.4)
    i.carimbo(20, 9, ["x.x", "xxx", "x.x"], "#1E1A22")
    i.cara("#F2D24A", papada=VERMELHO)


def libeloco(i):
    for lado in (-1, 1):
        for y1, w in ((9.4, 2.7), (18, 2.2)):
            x0, x1 = 16 + lado * 6, 16 + lado * 14
            i.cano(((x0, 15), ((x0 + x1) / 2, (15 + y1) / 2 - 1), (x1, y1)), lambda s, w=w: w * (0.45 + 0.8 * np.sin(s * 2.6)), "#A8E8F2", "vidro")
    crista(i)
    i.casca("#2E52A8")
    i.estampa("#3AC8E0", lambda x, y: y > 21 and y % 3 == 0)
    i.cara("#5AF0E8", pele="#4A7ED0", papada=VERMELHO, brilha=True)


def mariposoco(i):
    for s in (-1, 1):  # as antenas de pluma
        i.cano(((16 + s * 3, 8), (16 + s * 5, 3), (16 + s * 11, 1.8)), 1.0, "#F2E2BE")
        for k in range(4):
            i.ponto(int(16 + s * (6 + k * 1.6)), 4 + (k == 0), "#F2E2BE"), i.ponto(int(16 + s * (6 + k * 1.6)), 5 + (k == 0), "#C8A878")
    crista(i, "#E87A2E", tam=0.8)
    i.casca("#74304E")
    i.estampa("#F2963A", lambda x, y: y > 20 and (x - 9.5) ** 2 + (y - 23.5) ** 2 < 9 or y > 20 and (x - 21.5) ** 2 + (y - 23.5) ** 2 < 9)
    for x in (9, 21):
        i.carimbo(x, 23, ["xx", "xx"], "#2A1420")
    i.estampa("#F2E2BE", lambda x, y: y > 26 and x % 3 == 0)
    i.cara("#B07AF2", pele="#F2B05A")


def morcegalo(i):
    for s in (-1, 1):
        i.placa(((16 + s * 3, 9), (16 + s * 9.4, 0.8), (16 + s * 9.6, 12)), "#4A3262"), i.placa(((16 + s * 5, 9), (16 + s * 8.4, 4), (16 + s * 8.4, 11)), "#C8407A", borda=False)
    i.casca("#4A3262")
    i.estampa("#D83A5E", lambda x, y: ((x - 15.5) / 5) ** 2 + ((y - 23) / 3.6) ** 2 <= 1 and (y + x % 2) > 20)
    i.estampa("#33224A", lambda x, y: y > 20 and (x < 10 or x > 21) and (x + y) % 4 == 0)
    i.cara("#FFE23A", brilha=True)
    i.ponto(13, 18, "#FFFFFF"), i.ponto(18, 18, "#FFFFFF"), i.ponto(13, 19, "#E0D8E8"), i.ponto(18, 19, "#E0D8E8")


def quartzalo(i):
    for x, y, w, h, c in ((11.4, 6.6, 1.9, 4.6, "#D8C8F2"), (20.6, 6.4, 1.9, 4.8, "#C8B0EE"), (16, 4.4, 2.4, 5.6, "#EDE4FA")):  # cristais
        i.placa(((x, y - h), (x + w, y - h * 0.3), (x + w * 0.8, y + h * 0.7), (x - w * 0.8, y + h * 0.7), (x - w, y - h * 0.3)), c, "gema", chanfro=1.0)
    i.casca("#7E4228")
    i.estampa("#F2E2C2", lambda x, y: 22 <= y <= 26 and abs((x - 15.5 + 24) % 8 - 4) + abs(y - 24) < 2.6)
    i.estampa("#2A1A1E", lambda x, y: y in (21, 27))
    i.cara("#D8B8FF", pele="#E8C89E")


def quetzalcoco(i):
    topete(i, "#4AB06A", (((9, 11), (4.6, 9), (2.6, 4)), ((23, 11), (27.4, 9), (29.4, 4))), 1.9)
    crista(i, "#D8322E", 0.2, 1.05)
    i.casca("#1E7058")
    i.carimbo(7, 20, ["xxx.", "x.x.", "xx..", "..xx", ".x.x"], OURO).carimbo(21, 20, [".xxx", ".x.x", "..xx", "xx..", "x.x."], OURO)
    i.estampa("#F6F0DC", lambda x, y: y > 20 and abs(x - 15.5) < 4.4 - (y - 21) * 0.5), i.carimbo(14, 23, ["x..x", ".xx."], "#4AB06A")
    i.cara("#F2D24A", papada=VERMELHO)


def renacoco(i):
    topete(i, "#A8D0F2", (((12, 8), (9.6, 4), (11, 0.8)), ((16, 7), (15, 2.6), (17.4, 0.2)), ((20, 8), (22.4, 4), (21.6, 1))), 2.3)
    i.casca("#EDE6D2")
    i.estampa("#8E3470", lambda x, y: y > 21 + (x - 6) * 0.22 or y > 19 and x < 9), i.estampa(OURO, lambda x, y: 0 <= y - (21 + (x - 6) * 0.22) < 1.1 and x >= 9)
    i.carimbo(15, 21, ["x.x", ".x.", ".x."], "#2E4EA8")
    i.cara("#6AB8FF", bico="#E8B84A", brilha=True)
    i.estampa(OURO, lambda x, y: y == 9)


def salambrasa(i):
    crista(i, "#D83A2A", 0.2, 1.05)
    i.casca("#6E2A24")
    for x, y, d in ((7, 19, ["x....", ".xx..", "...x.", "..x..", ".x..."]), (19, 21, ["..xx", ".x..", "xx..", "..x.", "..xx"]), (12, 25, ["x..x", ".xx.", ".x.."])):
        for j, l in enumerate(d):
            for k, c in enumerate(l):
                if c == "x" and (x + k, y + j) in i.pele:
                    i.ponto(x + k, y + j, "#FFB23A" if (j + k) % 2 else "#FF7A1E", True)
    i.cara("#FFC23A", brilha=True)
    i.desenho(13, 19, ["ww..ww", "wwwwww", ".wwww.", "..ww.."], {"w": "#EDE6DA"})


def sirenoco(i):
    for x, y, r in ((9.4, 8, 2.8), (13, 5, 3.0), (18.6, 4.6, 3.2), (22.8, 7.6, 2.8)):  # o cabelo em cachos
        i.bola(x, y, r, r, "#2E86D0"), i.bola(x + 0.3, y + 0.3, r * 0.35, r * 0.35, "#174E86", borda=False)
    i.casca("#26468A")
    i.estampa("#4A86D8", lambda x, y: y > 20 and ((x + (y // 3) % 2 * 2) % 4 + y % 3) == 1)
    i.estampa(OURO, lambda x, y: round(20.6 + ((x - 15.5) / 6) ** 2 * -1.6 + 1.6) == y)
    for x in (10, 15, 20):
        i.ponto(x, 23, "#E8F6FF"), i.ponto(x, 24, "#A8D0EE")
    i.cara("#8AE8FF", pele="#E8DCD0", papada="#2E86D0"), i.estampa(OURO, lambda x, y: y == 9 and x % 2)


def taturico(i):
    for x in (9.4, 22.6):
        i.bola(x, 7.4, 1.9, 3.0, "#8E4A2A")
    crista(i, tam=0.9)
    i.casca("#B0643A")
    i.estampa("#6E3420", lambda x, y: y in (20, 23, 26)), i.estampa("#D08A58", lambda x, y: y in (21, 24, 27) and x % 3 != 1)
    i.estampa("#8E4A2A", lambda x, y: y < 12 and (x + y) % 3 == 0)
    i.cara("#F2D8A0", pele="#F2D8A8")


def vagalo(i):
    for s in (-1, 1):  # as lanternas
        i.cano(((16 + s * 4, 8), (16 + s * 7, 4), (16 + s * 10, 4)), 0.9, "#24505A")
        i.bola(16 + s * 11, 4.6, 2.3, 2.3, "#FFE23A")
        for a, b in ((0, 0), (-1, 0), (0, 1), (-1, 1), (0, -1)):
            i.ponto(int(16 + s * 11) + a, 4 + b, "#FFF8C0", True)
    crista(i, tam=0.9)
    i.casca("#24505A")
    for (x, y) in i.pele:  # a barriga acesa
        d = ((x - 15.5) / 6.4) ** 2 + ((y - 27) / 5) ** 2
        if d <= 1:
            i.ponto(x, y, "#F6FFA0" if d < 0.3 else "#D8F04A" if d < 0.7 else "#8EC83A", True)
    i.estampa("#17353E", lambda x, y: y > 18 and (x < 9 or x > 22) and y % 3 == 0)
    i.cara("#FFE23A", pele="#F2E2C4", brilha=True)


def wukoco(i):
    i.bola(16, 7.6, 8.4, 5.4, "#C8322A")
    topete(i, "#C8322A", (((10, 7), (6, 4), (3.4, 5.4)), ((14, 4), (12, 1.2), (8, 0.8)), ((18, 4), (21, 1.2), (25, 1.4)), ((22, 7), (26, 5), (28.6, 7))), 2.0)
    i.casca("#C8885A")
    i.estampa("#3E2A24", lambda x, y: y > 20 and (x + y) % 7 < 2), i.estampa("#2E7E86", lambda x, y: y in (21, 22))
    i.estampa("#C8322A", lambda x, y: y < 9)
    i.cara("#FFD84A", pele="#F2D0A0")
    for x in range(8, 24):  # a tiara de ouro
        if (x, 9) in i.pele:
            i.ponto(x, 9, "#FFE48A" if x % 4 == 1 else OURO), i.ponto(x, 10, "#C88A1E")
    for x, y, r in ((7.4, 28, 3), (12, 29.4, 3.2), (20, 29.4, 3.2), (24.6, 28, 3), (16, 28.8, 3.2)):  # a nuvem
        i.bola(x, y, r, r * 0.8, "#F6E8B0")


def garnaparte(i):
    for x, y, r in ((8.4, 9.6, 4.6), (23.6, 9.6, 4.6), (16, 6.4, 5.6)):  # a crista de três gomos, larga como um chapéu
        i.bola(x, y, r, r, VERMELHO)
    i.casca("#2E8A86")
    i.estampa("#1E3E5A", lambda x, y: y > 18 and (x < 9 or x > 22))
    i.estampa("#F2C65A", lambda x, y: 12 <= y <= 25 and abs(x - 15.5) < 7.6 - max(0, y - 19) * 1.2 and not (y > 21 and x % 3 == 0))
    i.estampa("#6E3A1E", lambda x, y: 0 <= y - (20 + (x - 15) * 0.6) < 2 and x > 17)
    i.cara("#C23A2A", papada=VERMELHO)
    i.placa(((21, 25.6), (28.6, 24), (29.2, 27), (21.6, 28.6)), "#8E5A2E", "madeira")  # o banquinho


def karakanto(i):
    i.cano(((24, 21), (30, 14.6), (29, 6), (22, 2.4)), 2.1, "#6A3220")  # a cauda de escorpião
    for x, y in ((28.6, 17), (30, 11.6), (27.6, 5.4)):
        i.bola(x, y, 1.1, 1.1, OURO)
    i.placa(((23, 0.4), (14.6, 2.4), (22, 5.2)), "#E0282E")
    topete(i, "#C2222E", (((19, 8), (13, 5), (7, 8.4)), ((17, 7), (10, 7.4), (5.6, 12.4)), ((18, 7), (15, 3.6), (10, 3.6))), 2.4)
    i.casca("#B0222C")
    i.estampa("#4A2418", lambda x, y: y > 26)
    i.estampa("#F0D2A0", lambda x, y: ((x - 15.5) / 5) ** 2 + ((y - 23) / 4.4) ** 2 <= 1)
    i.cara(OURO, pele="#F0D2A0", papada=VERMELHO)
    i.desenho(14, 22, [".rr.", "rvvr", "rrrr", ".rr."], {"r": "#C2182A", "v": "#FF7A7A"})


def alvorante(i):
    topete(i, "#C21E48", (((18, 8), (21, 4), (27, 3)), ((19, 8), (24, 6), (28.6, 8))), 2.2)
    i.cano(((16, 7), (11, 2.4), (5, 4.4), (4.6, 9.4), (8, 10.4)), lambda s: 2.3 - 1.2 * s, "#F6EEDE")  # o caracol
    i.casca("#F6EFE6")
    i.estampa("#C6A8D2", lambda x, y: y > 24 or y > 22 and (x < 9 or x > 22)), i.estampa("#7E4E96", lambda x, y: y > 26 + x % 2)
    i.estampa("#9AA2C6", lambda x, y: 21 <= y - abs(x - 15.5) * -0.12 < 23.4), i.estampa("#4A4E7E", lambda x, y: 23.4 <= y - abs(x - 15.5) * -0.12 < 24.2)
    i.cara("#4AC8F2", bico="#E6A8A0", papada=VERMELHO, brilha=True)
    i.desenho(14, 21, [".rr.", "rvrr", ".rr."], {"r": "#D01E34", "v": "#FF8A8A"})


def esporacus(i):
    i.cano(((24, 16), (30, 4)), 1.2, "#7A4A28"), i.cano(((29, 6), (30.4, 3)), 1.5, "#C88A4A")  # o espeto
    topete(i, "#E0402A", (((12, 8), (7, 6), (4, 7.4)), ((15, 7), (11, 2.6), (6, 2.4)), ((18, 7), (17, 2.4), (13, 0.8)), ((20, 8), (22.4, 4), (20, 1.4))), 2.2)
    i.casca("#A24A2A")
    i.estampa("#F0D6AC", lambda x, y: ((x - 15.5) / 6) ** 2 + ((y - 23.4) / 4.8) ** 2 <= 1)
    i.estampa("#3E8E3A", lambda x, y: abs(abs(x - 15.5) - abs(y - 24) * 1.1) < 1 and y > 19)
    i.estampa("#D89A42", lambda x, y: x < 9 and y > 15 and y % 3 != 0)  # as três lâminas da asa
    i.cara("#F2D24A", pele="#E8B06A", papada=VERMELHO)
    i.estampa("#7A4620", lambda x, y: y == 11 and 9 < x < 22)
    i.bola(22, 28, 2.0, 1.7, "#8E96A6", "metal"), i.bola(26, 29.2, 1.7, 1.4, "#A8B0BE", "metal")  # o grilhão


def kintsugema(i):
    topete(i, "#2A4EC0", (((14, 8), (11, 4), (6, 3.4)), ((16, 7), (15, 2), (11, 0.8))), 2.2)
    topete(i, "#F4F2EC", (((18, 7), (19, 2.6), (16, 0.6)), ((20, 8), (24, 4), (23, 1.2))), 2.2)
    i.casca("#F4F3EE")
    onda = lambda x: 23.4 + 1.5 * math.sin(x * 1.1)
    i.estampa("#2A4EC0", lambda x, y: y > onda(x)), i.estampa("#8AB0F2", lambda x, y: 2.2 <= y - onda(x) < 3.2)
    for t in (((7, 12), (9, 14), (8, 17), (11, 20)), ((24, 13), (22, 16), (24, 19), (21, 22), (22, 26)), ((11, 20), (9, 24), (12, 27))):  # as emendas de ouro
        for (x0, y0), (x1, y1) in zip(t, t[1:]):
            for k in range(13):
                p = (round(x0 + (x1 - x0) * k / 12), round(y0 + (y1 - y0) * k / 12))
                if p in i.pele:
                    i.ponto(*p, "#F2B92E")
    i.cara("#2E3A66", bico=OURO)
    i.bola(16, 23.4, 2.6, 2.6, OURO, "gema")  # a gema


def cisnevao(i):
    topete(i, "#3FB4F2", (((19, 8), (24, 4), (29, 4.4)), ((18, 7), (22, 1.8), (27, 0.8)), ((20, 9), (25, 8), (29.4, 9.6))), 2.2)  # as plumas de gelo
    i.casca("#EEF2FA")
    i.estampa("#B9C6E2", lambda x, y: y > 25 and (x + y) % 5 < 2), i.estampa("#5CC4F6", lambda x, y: y > 28)
    i.estampa("#A9B4D0", lambda x, y: y < 9)
    i.cara("#4AD0FF", bico=OURO, papada="#2C7FE0", brilha=True)
    for x in range(8, 24):  # a viseira do elmo
        if (x, 9) in i.pele:
            i.ponto(x, 9, "#FFE48A" if x % 5 == 1 else OURO), i.ponto(x, 10, "#B9C6E2")
    i.estampa(OURO, lambda x, y: abs(x - 15.5) / 4.4 + abs(y - 24) / 4.6 <= 1), i.estampa("#2E9BF0", lambda x, y: abs(x - 15.5) / 3 + abs(y - 24) / 3.4 <= 1)  # o diamante do peito
    i.estampa("#B8F0FF", lambda x, y: abs(x - 14.6) + abs(y - 23) <= 1)


def corveu(i):
    topete(i, "#D0182E", (((18, 8), (11, 3.4), (4.4, 5)), ((19, 8), (14, 1.6), (8, 0.8)), ((20, 8), (19, 1.6), (14.6, 0.4)), ((21, 9), (24.6, 4.4), (22, 1)), ((17, 9), (9, 7.4), (4, 10.4))), 2.3)
    i.casca("#2C2440")
    i.estampa("#4A3A6E", lambda x, y: (x * 2 + y) % 7 < 2 and y > 12), i.estampa("#16101F", lambda x, y: y > 27 + (x % 3 == 0))
    i.cara("#FF3A48", pele="#1E182C", bico="#8E88A0", papada="#C2182C", brilha=True)
    i.estampa("#E8283C", lambda x, y: 9.4 <= (x - 15.5) ** 2 + (y - 24.2) ** 2 <= 21 and not (x > 16 and y > 25))  # o eclipse aberto do manto
    i.estampa("#E8283C", lambda x, y: abs(x - 14.4 - (y - 27) * 0.4) < 1 and 27 < y < 31)


def alectarion(i):
    topete(i, "#C1173E", (((18, 8), (12, 3.6), (5.4, 5.4)), ((19, 8), (15, 1.8), (9, 0.8)), ((20, 8), (19.6, 2), (15.4, 0.4)), ((21, 9), (24.4, 5), (22.4, 1.4))), 2.4)
    i.casca("#F1E6EA")
    i.cara("#F1E6EA", pele="#F1E6EA", bico=OURO, papada="#C1173E")
    for x in range(7, 25):  # o véu de penas no lugar dos olhos, com as pontas subindo para fora
        fim = round(18.4 - abs(x - 15.5) * 0.36)
        for y in range(fim - 6, fim):
            if (x, y) in i.pele and not (13 <= x <= 18 and y > 16):
                i.ponto(x, y, "#9C8092" if y == fim - 1 else "#C9B2BF" if (x - y) % 4 == 0 else "#FFFAF4")
    i.estampa("#3E343E", lambda x, y: abs(abs(x - 15.5) - (24.4 - y)) < 1 and 19 < y < 25)  # a marca em V do peito
    i.estampa(OURO, lambda x, y: y in (25, 26)), i.estampa("#D98F22", lambda x, y: y == 26 and x % 3 == 0)  # o cordão da cintura
    i.estampa("#51464F", lambda x, y: y > 26), i.estampa(OURO, lambda x, y: y in (27, 28, 29) and x in (13, 14, 17, 18))  # a saia escura e os dois pingentes


def vesperon(i):
    topete(i, "#4B2BB0", (((18, 8), (12, 3.4), (5.6, 5.2)), ((19, 8), (14.6, 1.8), (8.6, 1)), ((21, 8), (22.4, 4), (20.6, 1))), 2.2)  # a crista roxa, soprada para trás
    i.casca("#26254A")
    i.estampa("#38386C", lambda x, y: (x * 2 + y) % 7 < 2 and y > 21), i.estampa("#15142B", lambda x, y: y > 27 + (x % 3 == 0))
    i.estampa("#6B3AD0", lambda x, y: x > 20 and (x + y) % 6 < 2 and y > 14)  # a asa caída, só de um lado
    i.cara("#58DCFF", pele="#1C1B36", bico="#8E88A0", papada="#C2182C", brilha=True)
    for x in range(8, 24):  # a viseira aberta do elmo
        if (x, 9) in i.pele:
            i.ponto(x, 9, "#EDE8F2"), i.ponto(x, 10, "#A79CB4")
    i.estampa("#1E44D8", lambda x, y: y in (20, 21)), i.estampa("#4E86FF", lambda x, y: y == 20 and x % 4 < 2)  # o cachecol
    for k in range(9):  # a asa-espada, com o fio de gelo no meio
        for p, c in (((6 + k // 2, 30 - k), "#B9B4C8"), ((7 + k // 2, 30 - k), "#6FE3FF"), ((8 + k // 2, 30 - k), "#8E88A0")):
            if p in i.pele:
                i.ponto(*p, c)


def abissario(i):
    topete(i, "#A8202C", (((17, 7), (19, 1.6), (22.6, 1.4)), ((18, 7.4), (23, 3), (26, 4.4))), 2)  # a pluma vermelha do chapéu
    i.casca("#39464F")
    i.estampa("#52636C", lambda x, y: (x + y * 2) % 7 < 2 and y > 15), i.estampa("#222B33", lambda x, y: y > 27 + (x % 3 == 0))
    i.cara("#FFC83A", pele="#46545C", bico="#F0A028", papada="#B8222E", brilha=True)
    i.estampa("#1B2029", lambda x, y: y < 11), i.estampa("#2A313D", lambda x, y: y < 8 and (x + y) % 5 == 0)  # o tricórnio
    for x in range(2, 30):  # a aba larga, com o galão de ouro
        y = 10.4 - 0.022 * (x - 15.5) ** 2
        i.ponto(x, round(y), "#1B2029"), i.ponto(x, round(y) - 1, "#F0B428" if x % 5 else "#FFE27A")
    for p, c in (((15, 5), "#F0B428"), ((16, 5), "#FFE27A"), ((14, 6), "#F0B428"), ((17, 6), "#F0B428"), ((15, 7), "#F0B428"), ((16, 7), "#F0B428")):  # o emblema
        i.ponto(*p, c)
    i.estampa("#2FA896", lambda x, y: 17 < y < 23 and x in (11, 13, 18, 20) and (x + y) % 3 != 0), i.estampa("#8FF0DC", lambda x, y: 17 < y < 23 and x in (11, 20) and y % 3 == 0)  # a barba de tentáculos
    i.estampa("#B8222E", lambda x, y: y in (24, 25)), i.estampa("#F0B428", lambda x, y: y in (24, 25) and x in (15, 16))  # a faixa e a bússola


def tartugalo(i):
    crista(i)
    i.casca("#4F9A2C")
    i.estampa("#2F6E1C", lambda x, y: y < 24 and ((x + (y // 5 % 2) * 4) % 8 == 0 or y % 5 == 0))  # as placas do casco
    for x, y in ((8, 21), (22, 21), (15, 6)):
        i.carimbo(x, y, [".x.", "xxx", ".x."], "#F2D24A")  # as estrelas do mar
    i.estampa("#F0DFB4", lambda x, y: y in (24, 25)), i.estampa("#D8B77A", lambda x, y: y > 25), i.estampa("#F0DFB4", lambda x, y: y > 25 and x % 5 == 0)
    i.cara("#8A4A1C", pele="#27A893", papada=VERMELHO)
    i.carimbo(9, 18, ["x.", "xx"], "#9CE8D0"), i.carimbo(21, 18, [".x", "xx"], "#9CE8D0")


def polvoco(i):
    i.cano(((11, 9), (12, 4.6), (18, 3), (22.4, 5), (21, 8), (18.6, 6.4)), lambda s: 3 - 1.3 * s, "#D83A4C")  # o topete em caracol
    i.casca("#8E34C8")
    i.estampa("#6A1EA0", lambda x, y: y < 12 and (x * 3 + y * 5) % 11 < 2), i.estampa("#B45CF0", lambda x, y: y > 21 and x % 5 < 2)
    i.estampa("#F6E6BC", lambda x, y: 20 <= y <= 24 and abs(abs(x - 15.5) - (24.4 - y) * 1.5) < 1.1)  # o decote claro
    for x in (8, 12, 18, 22):  # as ventosas
        i.carimbo(x, 26, ["xx", "xx"], "#F4A08A"), i.carimbo(x, 26, ["x"], "#FFD8C8")
    i.cara("#54F0A4", bico=BICO, papada="#F4A08A", brilha=True)


def baiaco(i):
    for a in range(-150, 331, 30):  # os espinhos, todos para fora
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        if not (-110 < a < -70):
            i.cano(((16 + 8 * c, 17.6 + 10 * s), (16 + 12.4 * c, 17.6 + 13.6 * s)), lambda q: 1.3 - 0.9 * q, "#1E8E8A")
    crista(i, "#DC3448", tam=0.96)
    i.casca("#F2C81E")
    i.estampa("#F2E3BC", lambda x, y: y > 20 + (x % 4 == 0)), i.estampa("#157A78", lambda x, y: y < 11 and (x * 2 + y * 3) % 9 < 2)
    i.cara("#F4F0F8", papada=VERMELHO)
    for lado in (-1, 1):  # o olhão bravo
        for a, b in ((4, 15), (4, 16), (3, 16), (5, 16)):
            i.ponto(int(15.5 + lado * (a + 0.5)), b, "#F4F0F8")


def martelion(i):
    crista(i, alto=0.6)
    i.casca("#1E7A74")
    i.estampa("#12585A", lambda x, y: (x * 2 + y) % 6 < 2 and y > 20), i.estampa("#F2DDB4", lambda x, y: y > 19 and abs(x - 15.5) < 4.6 - (y - 24) * 0.25 - (y % 3 == 0))
    i.estampa("#4A5A78", lambda x, y: y > 27)
    i.placa(((0.8, 12.6), (4, 11.4), (16, 12.8), (28, 11.4), (31.2, 12.6), (30.4, 18.8), (26, 19.4), (16, 17.8), (6, 19.4), (1.6, 18.8)), "#C47A3A")  # a cabeça de martelo
    for lado in (-1, 1):  # os olhos moram nas pontas
        q = lambda a, b, c, br=False: i.ponto(int(15.5 + lado * (a + 0.5)), b, c, br)
        for a in range(8, 15):
            q(a, 14 if a < 11 else 13, "#2A1410")
        for a in range(9, 14):
            q(a, 15, "#1E1218" if a in (9, 11) else "#FFE46A"), q(a, 16, "#1E1218" if a in (9, 11, 13) else OURO), q(a, 17, "#2A1410")
        for a in (11, 12, 13):
            q(a, 14, "#1E1218" if a == 11 else "#FFE46A")
        q(5, 16, "#A8321E"), q(6, 15, "#A8321E"), q(7, 16, "#A8321E"), q(6, 17, "#A8321E")  # a pintura de guerra
    for x, y, c in ((14, 15, "#FFE48A"), (15, 15, "#FFE48A"), (16, 15, OURO), (17, 15, OURO), (15, 16, OURO), (16, 16, "#C47E14"), (15, 17, VERMELHO), (16, 17, "#8E1C1C"), (15, 18, "#A82420"), (16, 18, "#8E1C1C")):
        i.ponto(x, y, c)


def morsgard(i):
    for x, y, a in ((11, 8, 8.4), (21, 8, 23.6), (16, 6, 16)):  # a crista de gelo
        i.placa(((x - 2.2, y + 3), (a - 0.8, y - 5.4), (a + 0.8, y - 5.4), (x + 2.2, y + 3)), "#4FC0F2")
    i.casca("#7A3E24")
    i.estampa("#55281A", lambda x, y: (x + y * 2) % 7 < 2 and y > 11), i.estampa("#6C87A8", lambda x, y: y in (9, 10)), i.estampa("#9DB4CE", lambda x, y: y == 9)
    i.cara("#58D0FF", pele="#F0DDB8", bico=OURO, brilha=True)
    i.estampa("#F6E8CC", lambda x, y: 18 <= y <= 21 and 2 < abs(x - 15.5) < 8.4 - (y - 18) * 0.4), i.estampa("#D8BC8C", lambda x, y: 18 <= y <= 21 and 2 < abs(x - 15.5) < 8 and (x + y) % 3 == 0)  # o bigodão
    for y in range(20, 29):  # a barba trançada, com o anel de ouro na ponta
        for x in (14, 15, 16, 17):
            i.ponto(x, y, (OURO if x < 16 else "#C8901C") if y > 26 else "#C4502A" if (x + y) % 3 else "#8E3016")
    for lado in (-1, 1):  # as runas
        for a, b in ((7, 23), (7, 24), (6, 24), (6, 25), (7, 26)):
            i.ponto(int(15.5 + lado * (a + 0.5)), b, "#7ADCF8")


def medusiria(i):
    for k, (x, c) in enumerate(((7.4, "#8E4AD8"), (11, "#38C4E8"), (16, "#8E4AD8"), (21, "#38C4E8"), (24.6, "#8E4AD8"))):  # as fitas, balançando embaixo
        w = -1.6 if k % 2 else 1.6
        i.cano(((x, 25), (x + w, 28), (x - w * 0.4, 31.2)), lambda s: 1.5 - 0.6 * s, c), i.ponto(round(x - w * 0.4), 31, "#FFE04A")
    for x, y, r in ((16, 4.4, 2.6), (12.4, 5.4, 2), (19.6, 5.4, 2)):
        i.bola(x, y, r, r, "#F078B0")
    i.casca("#DCC6F6", cy=17, ry=10.8)
    i.estampa("#8E4AD8", lambda x, y: y < 11 - 0.03 * (x - 15.5) ** 2 + 2), i.estampa("#C89AF6", lambda x, y: y < 10 and (x * 3 + y * 4) % 10 < 3)  # o sino
    i.estampa("#F2A84A", lambda x, y: y in (12, 13) and abs(y - 12.6 + 0.03 * (x - 15.5) ** 2 - 0.9) < 1.4), i.estampa("#F078B0", lambda x, y: y == 11 and x % 4 < 2)
    i.estampa("#2A9BE4", lambda x, y: y > 17 and abs(x - 15.5) > 6.4), i.estampa("#FFE04A", lambda x, y: y > 17 and abs(x - 15.5) > 6.4 and (x + y * 2) % 7 == 0)  # as asas e os raios nelas
    i.estampa("#F4B4D8", lambda x, y: y > 24 and (x + y) % 3 == 0)
    i.cara("#F060B8", sobra="#3A1E5A", bico=OURO, papada="#F078B0", y=16, brilha=True)


def abissolume(i):
    topete(i, "#A8163E", (((18, 8), (13, 3.6), (7.4, 4.4)), ((19, 8), (16, 2), (11, 0.8)), ((21, 9), (22.4, 4), (19.6, 1.4))), 2.3)
    i.casca("#1E2A50")
    i.estampa("#0F4E6E", lambda x, y: (x * 2 + y) % 6 < 3 and y > 21), i.estampa("#1FA6C4", lambda x, y: y > 26 and (x + y) % 4 == 0), i.estampa("#121A36", lambda x, y: y < 12 and (x * 3 + y) % 7 < 2)
    i.cara("#3CF0F0", bico="#4A4460", brilha=True)
    i.estampa("#7A1438", lambda x, y: 19 <= y <= 22 and abs(x - 15.5) < 5.6)  # a bocarra
    for x in range(10, 22):
        if x % 2 == 0:
            i.ponto(x, 19, "#F4E6D0"), i.ponto(x + 1, 22, "#E8CFB0")
    i.cano(((14, 8), (8, 4.6), (3.6, 9), (4.4, 14)), 0.9, "#A8163E")  # a isca, com a lanterna na ponta
    i.bola(4.6, 17, 2.5, 3.1, "#3CF0F0", "gema")
    i.ponto(4, 16, "#E8FFFF", True), i.ponto(5, 17, "#9CFFFF", True), i.ponto(4, 18, "#5CF8F8", True)


def glacibala(i):
    for x, a, h in ((9.4, 7, 3.4), (22.6, 25, 3.4), (16, 16, 0.4)):  # a ilha de gelo nas costas
        i.placa(((x - 3.2, 10), (a - 1, h), (a + 1, h), (x + 3.2, 10)), "#A8E4F8")
    i.casca("#E4ECF6")
    i.estampa("#1E6EC4", lambda x, y: 8 <= y <= 13 and abs(x - 15.5) < 7.6), i.estampa("#58BCF2", lambda x, y: 8 <= y <= 13 and abs(x - 15.5) < 7.6 and (x + y) % 5 < 2)  # a testa de gelo
    i.estampa("#22466E", lambda x, y: y > 17 and abs(x - 15.5) > 7), i.estampa("#B4C4DC", lambda x, y: y > 20 and (x + (y // 3) * 2) % 4 == 0 and abs(x - 15.5) < 7)
    i.cara("#B4762A", bico=OURO)
    for x, c in ((14, 3), (16, 4), (17, 2)):  # os pingentes de gelo no lugar da barbela
        for k in range(c):
            i.ponto(x, 19 + k, "#5CE4F0" if k < c - 1 else "#C8FFFF")


def orcarrasco(i):
    for x, y, r in ((10, 4.4, 2), (21.6, 4, 2.1), (16, 2.6, 2.4)):  # o vapor
        i.bola(x, y, r, r, "#F2F0F4")
    i.casca("#1E2444")
    i.estampa("#F2EEF2", lambda x, y: y > 19 and abs(x - 15.5) < 6.4 - (y % 3 == 0)), i.estampa("#C4C2D2", lambda x, y: y > 20 and abs(x - 15.5) < 6 and (x * 2 + y) % 7 == 0)
    i.estampa("#F28A1E", lambda x, y: y > 18 and abs(x - 15.5) > 6.8 and (x + y) % 4 == 0), i.estampa("#D8321E", lambda x, y: y > 18 and abs(x - 15.5) > 6.8 and (x + y) % 4 == 1)
    i.cara("#FFC83A", pele="#14172E", bico="#E8B03A", papada=VERMELHO, brilha=True)
    i.estampa("#C41E22", lambda x, y: y < 13), i.estampa("#8A1018", lambda x, y: y == 12 or y < 12 and (x + y * 2) % 8 == 0)  # o capuz do carrasco
    i.placa(((3, 25.4), (12, 28.4), (22, 27), (29.4, 22.4), (28, 29.6), (16, 31.6), (5, 30.6)), "#C41E22")  # a lâmina
    for k in range(14):
        i.ponto(8 + k, round(29.6 - 0.018 * (k - 4) ** 2), "#F4F0F4" if k % 4 else "#C4C2D2")


def nidharok(i):
    for p in (((10, 9), (4.6, 7), (3, 1.6)), ((22, 9), (27.4, 7), (29, 1.6))):  # os chifres de osso
        i.cano(p, lambda s: 2.1 - 1.5 * s, "#E2BCA4")
    topete(i, "#8E1848", (((13, 8), (11, 3.6), (9.4, 0.8)), ((16, 8), (16, 3), (16, 0.2)), ((19, 8), (21, 3.6), (22.6, 0.8))), 2)
    i.casca("#3E2C78")
    i.estampa("#5A46A4", lambda x, y: (x * 2 + y * 3) % 9 < 3 and y > 11), i.estampa("#24174C", lambda x, y: y > 26 + (x % 3 == 0))
    i.cara("#D46CFF", pele="#22163E", bico="#5A4C74", papada="#A8163E", brilha=True)
    for x, y in ((9, 20), (10, 21), (10, 22), (9, 23), (10, 24), (11, 25), (10, 26), (11, 21), (8, 24)):  # a brasa que racha o peito
        if (x, y) in i.pele:
            i.ponto(x, y, "#FFB020" if (x + y) % 3 else "#FF6A14", True)
    for x in (10, 15, 20):  # as garras
        i.cano(((x, 27.4), (x + 1, 31)), lambda s: 1.5 - 0.9 * s, "#E2BCA4")


def cinerim(i):
    for x in (11.2, 20.8):  # a coroinha vermelha, com o buraco no meio
        i.bola(x, 6.6, 2.5, 3.6, "#E23A46")
    topete(i, "#E23A46", (((18, 8), (21, 4.4), (23.6, 0.8)),), 2.2)
    i.casca("#6E2450")
    i.estampa(OURO, lambda x, y: y in (9, 10) and 3 < abs(x - 15.5) < 8 and (y == 9) == (abs(x - 15.5) > 5))  # os fios de ouro da testa
    i.carimbo(15, 7, [".x.", "xxx", ".x."], "#B06AE8")
    i.estampa("#F4E2C2", lambda x, y: y > 20 and y - 20 < 7 - abs(x - 15.5) * 0.9 + (x % 3 == 0))  # o peito claro
    i.cara("#C46A1E", pele="#F4E2C2", papada=VERMELHO)


def marulino(i):
    i.bola(12, 6.4, 3.4, 3.8, "#2E78D8")
    topete(i, "#E8F4FC", (((13, 6), (17, 1.4), (22.6, 5.4)),), 2.3)  # a onda na cabeça
    i.casca("#57A0E8")
    i.estampa("#F08A28", lambda x, y: y > 20 and abs(x - 15.5) > (24 - y) * 0.9)
    i.estampa("#24407A", lambda x, y: 20 < y < 25 and abs(abs(x - 15.5) - (24 - y) * 0.9) < 1.3)
    i.estampa("#F6F0E4", lambda x, y: y > 25 and y - 26 <= 1.4 * math.sin(x * 1.25) and y - 26 > 1.4 * math.sin(x * 1.25) - 1.3)
    i.carimbo(14, 23, ["xxxx", ".xx.", "x..x"], OURO)
    i.cara("#B0601C", papada=VERMELHO)
    i.carimbo(7, 18, ["xxx", "x.x", "x.."], "#D8F0FF"), i.carimbo(22, 18, ["xxx", "x.x", "..x"], "#D8F0FF")  # os caracóis do rosto


def oleana(i):
    i.cano(((22, 9), (27, 4), (29, 11)), lambda s: 1.2, "#8EBE3A")  # a haste e o botão, ainda fechado
    i.bola(29, 13.6, 2.1, 2.9, "#C8246A")
    i.bola(15, 7, 6.4, 4.4, "#D8344A")
    topete(i, "#D8344A", (((19, 7), (22, 5), (23.4, 2)),), 1.9)
    i.casca("#F2E4CC")
    i.estampa("#1F5A40", lambda x, y: y > 18 and abs(x - 15.5) > 4.6 + (y - 18) * 0.12)
    i.estampa("#A8CC34", lambda x, y: y > 25 - (x % 3 == 0))
    i.cara("#7AC03A", papada=VERMELHO)


def dunico(i):
    topete(i, VERMELHO, (((18, 8), (13, 4), (8.6, 4.8)), ((19, 8), (16, 2.2), (11, 1.6)), ((20, 8.4), (20.4, 3), (17, 1))), 2.3)
    i.casca("#EBCF95")
    i.estampa("#C87A2C", lambda x, y: y > 21 and abs(x - 15.5) > 7.4 - (y - 21) * 0.1 - (y % 3 == 0))  # a ponta das asas
    i.carimbo(12, 21, ["...xx...", "..x..x..", ".x.xx.x.", "x.x.x.x.", ".x.x.x..", "..x....x", "...xxxx."], "#4A2018")  # a espiral do peito
    i.estampa("#4A2018", lambda x, y: 12 <= y <= 14 and 1.6 < abs(x - 15.5) < 8 and y - 12 < (abs(x - 15.5) - 1) * 0.7)  # a máscara
    i.cara("#F28A1E", papada=VERMELHO)


def ventisco(i):
    topete(i, "#EFD8F6", (((19, 8), (22, 4.6), (27.6, 4.4)), ((17, 7), (19, 2.6), (24.6, 1.2)), ((14, 7), (14, 2.6), (18.6, 0.6)), ((10.4, 8.4), (8.6, 4.4), (10.4, 1.8))), 2.2)
    i.casca("#EBDDF2")
    i.estampa("#146A34", lambda x, y: y > 19 and abs(x - 15.5) > (25 - y) * 0.8)
    i.estampa("#D8283C", lambda x, y: y in (25, 26, 27))  # a faixa
    i.estampa("#E23A46", lambda x, y: 8 < y < 13 and abs(abs(x - 15.5) - (13 - y) * 1.1) < 1)  # o bico de viúva
    i.cara("#2EC23A", bico=OURO)
    i.carimbo(8, 18, ["xx", ".x"], "#E23A46"), i.carimbo(22, 18, ["xx", "x."], "#E23A46")


def trovim(i):
    i.casca("#8A5C98")
    i.estampa("#4E2C5A", lambda x, y: y > 22)
    i.estampa("#8A4A34", lambda x, y: y in (24, 25)), i.carimbo(13, 23, ["xxxxxx", "x....x", "x....x", "xxxxxx"], OURO), i.carimbo(15, 24, ["x.", ".x"], "#FFE75A")
    i.cara("#3AA8F2", papada=VERMELHO, brilha=True)
    i.placa(((16, 1.4), (30, 10.8), (28.4, 12.8), (3.6, 12.8), (2, 10.8)), "#6B3478", "palha")  # o chapéu de palha roxa
    i.cano(((9, 9.6), (13, 7.4), (14.6, 9.4), (19, 6.4), (23, 9.8)), 0.9, "#FFD92E")  # o raio do chapéu
    i.cano(((2.6, 12), (29.4, 12)), 1.0, "#FFD92E"), i.bola(16, 2.6, 1.8, 1.6, OURO)
    for x in (4.4, 27.6):
        i.cano(((x, 13), (x, 16.4)), 1.2, OURO)  # os talismãs


def cisneve(i):
    topete(i, "#38D2F8", (((14, 8), (9.6, 4.4), (5, 4.4)), ((15, 8), (12, 2.8), (7.6, 1.4))), 2.1)
    i.cano(((18.4, 9), (21.4, 6.2), (18.2, 3.6), (20.6, 1.8), (23.4, 3)), lambda s: 1.5 - 0.3 * s, "#F6F4FC"), i.cano(((23.6, 3.2), (25.8, 4)), 0.7, OURO)  # o cisne da crista
    i.casca("#F4F4FC")
    i.estampa("#1E9BF2", lambda x, y: y > 24 and abs(x - 15.5) > 5.4 - (y % 3 == 0)), i.estampa("#4CE2F8", lambda x, y: 20 < y <= 24 and abs(x - 15.5) > 7)
    i.cara("#1E5AE0", papada="#4CD8F8")
    i.estampa(OURO, lambda x, y: abs(x - 15.5) / 2.6 + abs(y - 25.5) / 3.6 <= 1), i.estampa("#1E6EF0", lambda x, y: abs(x - 15.5) / 1.6 + abs(y - 25.5) / 2.4 <= 1)  # o cristal do peito


def corvino(i):
    topete(i, "#F0244A", (((18, 8), (12.6, 4), (7.4, 5)), ((18, 8), (15, 2), (10, 1.2)), ((20, 8), (20, 2.4), (16.6, 0.6)), ((21, 9), (25.4, 5.4), (26.4, 1.8))), 2.2)
    i.casca("#33254E")
    i.estampa("#6A4098", lambda x, y: y > 19 and abs(abs(x - 15.5) - (y - 19) * 0.75) < 0.9)  # o manto cruzado
    i.estampa("#C2183C", lambda x, y: y > 22 and abs(x - 15.5) > 7.2 - (y % 2))
    i.cara("#FF3450", pele="#241A36", bico="#A79CB4", papada=VERMELHO, brilha=True)
    i.carimbo(11, 18, ["x", "x"], "#F0244A"), i.carimbo(20, 18, ["x", "x"], "#F0244A")  # as marcas sob os olhos


ESPECIES = (cocorak, cocorion, cocorrego, esporoco, pirococo, axococo, cabacoco, carangoco, castoroco, cocorvolt, espinhoco, faiscoco, frankoco, libeloco, mariposoco, morcegalo,
            quartzalo, quetzalcoco, renacoco, salambrasa, sirenoco, taturico, vagalo, wukoco,
            garnaparte, karakanto, alvorante, esporacus, kintsugema, cisnevao, corveu, alectarion, vesperon, abissario, tartugalo, polvoco, baiaco, martelion, morsgard, medusiria,
            abissolume, glacibala, orcarrasco, nidharok, cinerim, marulino, oleana, dunico, ventisco, trovim, cisneve, corvino)


def fazer(f):
    i = Ovo(f"{f.__name__}_spawn_egg")
    f(i)
    return i


if __name__ == "__main__":
    ovos = [fazer(f) for f in ESPECIES]
    if sys.argv[1:2] == ["--ver"]:
        print(prancha(ovos, sys.argv[2]).size)
    else:
        for o in ovos:
            o.salvar(mao=None)
        print(len(ovos), "ovos")
