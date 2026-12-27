"""Os desenhos da cartela do terreiro: um por meta (24x24), o carimbo de pé de galinha e a folha de papel.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/cartela/*.png
Uso: python -I -X utf8 ferramentas/gerar_cartela.py [folha.png]   (com o nome, grava também uma folha ampliada para olhar)

Cada desenho é feito de formas chapadas; o contorno de tinta entra sozinho em volta de tudo (contorno()). O nome da função é o
id da meta em meta/MetaDaCartela.java.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/cartela"
N = 24
T = {"k": "2E1A0C", "K": "57351C", "c": "FFF3D6", "s": "E0C48C", "v": "D2402F", "V": "92231A", "r": "F07A5A", "o": "FFC83D", "O": "D08A1C", "y": "FFE88A",
     "g": "5BA341", "G": "376F2C", "l": "93D45A", "b": "B5672E", "B": "844419", "n": "D98A48", "m": "8C5A2E", "M": "63391A", "p": "C99150", "a": "4C93D9",
     "A": "2C64A6", "w": "A8D8F4", "z": "9A9184", "Z": "69625A", "x": "C9C1B2", "e": "F2B98A", "E": "C98458", "W": "FFFFFF", "t": "3E8F7E", "T": "2A675B", "u": "6B5BA8", "U": "453A78"}
DESENHOS = {}


def cor(ch):
    return tuple(bytes.fromhex(T[ch])) + (255,)


def contorno(im, tinta="k"):
    """Uma linha de tinta em volta de tudo o que foi pintado (menos do que já é tinta)."""
    o = im.copy()
    p, q = im.load(), o.load()
    for y in range(N):
        for x in range(N):
            if p[x, y][3] == 0 and any(0 <= i < N and 0 <= j < N and p[i, j][3] and p[i, j] != cor("k") for i, j in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))):
                q[x, y] = cor(tinta)
    return o


class Folha:
    def __init__(self):
        self.im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)

    def pol(self, ch, *pts):
        self.d.polygon(pts, fill=cor(ch))

    def ret(self, ch, x0, y0, x1, y1):
        self.d.rectangle((x0, y0, x1, y1), fill=cor(ch))

    def oval(self, ch, x0, y0, x1, y1):
        self.d.ellipse((x0, y0, x1, y1), fill=cor(ch))

    def lin(self, ch, *pts, l=1):
        self.d.line(pts, fill=cor(ch), width=l)

    def pt(self, ch, *pts):
        for p in pts:
            if 0 <= p[0] < N and 0 <= p[1] < N:
                self.im.putpixel(p, cor(ch))

    def cola(self, linhas, x, y, troca=None, vira=False):
        """Cola um desenho feito de letras ('.' = nada), trocando cores e virando se for o caso."""
        for j, linha in enumerate(linhas):
            for i, ch in enumerate(linha[::-1] if vira else linha):
                if ch != "." and 0 <= x + i < N and 0 <= y + j < N:
                    self.im.putpixel((x + i, y + j), cor((troca or {}).get(ch, ch)))

    def fecha(self):
        self.im = contorno(self.im)
        self.d = ImageDraw.Draw(self.im)


def desenho(f):
    DESENHOS[f.__name__] = f
    return f


# ---------------------------------------------------------------- os galos

GALO = ["............v.v......",
        "...........vvvvv.....",
        "...........vvvvv.....",
        "...........nnnnn.....",
        ".gg........nnnkn.....",
        "gllg......nnnnnnoo...",
        "glglg.....nnnnnnooo..",
        "GggllG....bnnnnvv....",
        ".GgglG...bbnnnnvv....",
        "..GgglG.bbbbnnnnv....",
        "..GGggGbbbbbbbnnn....",
        "...GGgbbbBBBbbbnn....",
        "....GbbbBBBBBbbbb....",
        ".....bbbbBBBbbbbb....",
        ".....BbbbbbbbbbbB....",
        "......BBbbbbbbBB.....",
        "........BBbbBB.......",
        ".........o..o........",
        ".........o..o........",
        "........ooo.ooo......"]

GALINHO = ["......v.v.",
           "......vvv.",
           ".g....nnn.",
           "gl....nknoo",
           "ggl..nnnnv.",
           ".Gglbbnnnv.",
           ".GbbbBBbnn.",
           "..bbBBBbb..",
           "..BbbbbbB..",
           "...BBbBB...",
           "....o.o....",
           "...oo.oo..."]

CABECA = ["....v..v..v...",
          "...vvv.vv.vv..",
          "...vvvvvvvvv..",
          "....vvvvvvv...",
          "....nnnnnnn...",
          "...nnnnnnnnn..",
          "...nnnnnnnnn..",
          "...nnnnnnnnnoo",
          "..bnnnnnnnnooo",
          "..bnnnnnnnnoO.",
          "..bbnnnnnnvv..",
          ".bbbbnnnnnvvv.",
          ".bbbbbnnnnnvv.",
          "bbbbbbbnnnnv..",
          "bbbbbbbbnnnn.."]

MATO = {}                                                       # as cores do desenho, como estão
CINZA = {"v": "x", "n": "x", "b": "z", "B": "Z", "g": "z", "G": "Z", "l": "x", "o": "z"}
BRANCO = {"n": "c", "b": "s", "B": "p", "g": "s", "G": "p", "l": "c"}
VERDE = {"n": "l", "b": "g", "B": "G", "g": "o", "G": "O", "l": "y"}
VERMELHO = {"n": "r", "b": "v", "B": "V", "g": "k", "G": "k", "l": "Z"}


# ---------------------------------------------------------------- elementos

@desenho
def fogo(f):
    f.pol("v", (12, 1), (15, 6), (19, 11), (20, 16), (17, 21), (12, 22), (7, 21), (4, 16), (5, 11), (8, 9), (9, 5))
    f.pol("o", (12, 8), (15, 13), (16, 17), (14, 21), (9, 21), (7, 17), (8, 14), (10, 13))
    f.pol("y", (12, 14), (14, 18), (12, 21), (10, 20), (10, 17))
    f.pt("r", (7, 13), (6, 15), (6, 16), (10, 6), (10, 7), (9, 9))


@desenho
def agua(f):
    f.pol("a", (12, 1), (16, 8), (19, 13), (19, 17), (16, 21), (12, 22), (8, 21), (5, 17), (5, 13), (8, 8))
    f.pol("A", (19, 14), (19, 17), (16, 21), (12, 22), (9, 21), (14, 19), (17, 16))
    f.lin("w", (8, 12), (7, 15), (8, 17), l=2)
    f.pt("W", (8, 12), (8, 13), (11, 6), (10, 8))


@desenho
def planta(f):
    f.pol("g", (3, 20), (3, 13), (6, 7), (12, 3), (21, 2), (20, 11), (16, 17), (10, 20))
    f.pol("G", (3, 20), (21, 2), (20, 11), (16, 17), (10, 20))
    f.lin("l", (2, 21), (18, 5))
    for x in (6, 9, 12, 15):
        f.lin("l", (x, 23 - x), (x, 18 - x))
        f.lin("l", (x, 23 - x), (x + 4, 23 - x))
    f.lin("m", (1, 22), (4, 19), l=2)


@desenho
def terra(f):
    f.pol("p", (1, 21), (6, 11), (9, 13), (14, 3), (18, 9), (22, 21))
    f.pol("m", (14, 3), (18, 9), (22, 21), (12, 21), (15, 13), (13, 9))
    f.pol("M", (6, 11), (9, 15), (8, 21), (12, 21), (11, 16), (9, 13))
    f.lin("s", (13, 5), (10, 12))
    f.lin("s", (5, 13), (3, 18))
    f.pt("s", (12, 7), (4, 15), (17, 15), (18, 17), (17, 18))
    f.ret("g", 1, 20, 22, 21)
    f.pt("l", (3, 19), (4, 20), (9, 19), (16, 19), (20, 19), (12, 20))


@desenho
def ar(f):
    f.d.arc((8, 2, 17, 10), 180, 90, fill=cor("w"), width=2)
    f.lin("w", (2, 10), (13, 10), l=2)
    f.d.arc((14, 6, 22, 14), 230, 90, fill=cor("c"), width=2)
    f.lin("c", (1, 14), (18, 14), l=2)
    f.d.arc((8, 14, 15, 21), 270, 180, fill=cor("w"), width=2)
    f.lin("w", (4, 18), (8, 18), l=1)


@desenho
def eletrico(f):
    f.pol("o", (13, 1), (4, 13), (10, 13), (7, 22), (20, 9), (13, 9), (18, 1))
    f.pol("y", (13, 1), (5, 12), (8, 12), (16, 2))
    f.lin("O", (8, 21), (19, 9))


@desenho
def escuridao(f):
    f.oval("U", 2, 2, 21, 21)
    f.oval("u", 3, 3, 18, 18)
    f.oval("y", 5, 4, 17, 16)
    f.oval("u", 9, 3, 19, 13)
    f.pt("W", (13, 6), (17, 8), (14, 10), (18, 14), (12, 19), (6, 18))
    f.pt("o", (6, 12), (7, 13), (8, 14), (10, 15), (9, 14))


# ---------------------------------------------------------------- na luta

@desenho
def sem_trocar(f):
    f.cola(GALO, 2, 2)


@desenho
def dois(f):
    f.cola(GALINHO, 0, 11, VERDE)
    f.fecha()
    f.cola(GALINHO, 12, 11, MATO, vira=True)
    # as setas da troca
    f.lin("v", (7, 3), (15, 3), l=2)
    f.pol("v", (15, 1), (15, 6), (18, 3))
    f.lin("o", (8, 8), (16, 8), l=2)
    f.pol("o", (8, 6), (8, 11), (5, 8))


@desenho
def rapida(f):
    # em disparada: o pescoço esticado, as penas para trás
    f.pol("G", (1, 8), (9, 12), (7, 15))
    f.pol("g", (1, 11), (9, 12), (7, 16), (3, 14))
    f.oval("b", 6, 9, 17, 17)
    f.pol("n", (13, 10), (17, 5), (21, 6), (20, 10), (16, 15))
    f.ret("n", 17, 4, 20, 8)
    f.pol("v", (15, 2), (17, 4), (20, 4), (18, 1), (17, 2))
    f.pol("o", (21, 6), (23, 7), (21, 8))
    f.pt("k", (19, 5))
    f.pol("B", (8, 12), (14, 12), (9, 15))
    f.pt("v", (20, 9), (20, 10))
    f.lin("o", (9, 17), (6, 20), (4, 20))
    f.lin("o", (14, 17), (17, 19), (19, 18))
    f.fecha()
    for y, a, b in ((3, 3, 10), (6, 5, 11), (22, 7, 14)):
        f.lin("m", (a, y), (b, y))


@desenho
def folgado(f):
    f.oval("v", 3, 1, 12, 10)
    f.oval("v", 11, 1, 20, 10)
    f.pol("v", (3, 7), (20, 7), (12, 15), (11, 15))
    f.pol("V", (20, 6), (20, 8), (12, 15), (12, 13), (17, 9))
    f.ret("r", 6, 3, 8, 4)
    f.pt("r", (5, 5), (5, 6))
    f.pt("c", (6, 3), (7, 3))
    f.fecha()
    # a barra do Vigor, quase cheia
    f.ret("k", 1, 17, 22, 22)
    f.ret("s", 2, 18, 21, 21)
    f.ret("g", 2, 18, 16, 21)
    f.ret("l", 2, 18, 16, 19)


@desenho
def super_eficaz(f):
    import math
    pts = []
    for i in range(20):
        r = 11 if i % 2 == 0 else 6.2
        a = math.pi * i / 10 - math.pi / 2
        pts.append((round(11.5 + r * math.cos(a)), round(11.5 + r * math.sin(a))))
    f.pol("v", *pts)
    f.pol("o", *[(round(11.5 + (x - 11.5) * .68), round(11.5 + (y - 11.5) * .68)) for x, y in pts])
    f.oval("y", 8, 8, 15, 15)
    f.ret("k", 11, 7, 12, 13)
    f.ret("k", 11, 15, 12, 16)


@desenho
def concentracao(f):
    f.cola(CABECA, 0, 7)
    f.fecha()
    f.lin("k", (6, 14), (7, 15), (9, 15), (10, 14))
    # o sopro
    f.oval("c", 14, 4, 18, 8)
    f.oval("c", 16, 1, 21, 6)
    f.oval("c", 18, 4, 22, 9)
    f.ret("c", 16, 5, 20, 9)
    im = contorno(f.im)
    f.im = im
    f.d = ImageDraw.Draw(im)
    f.pt("s", (16, 9), (17, 9), (18, 9), (19, 9), (20, 8), (21, 7), (15, 7))
    f.pt("c", (15, 12))
    f.pt("k", (14, 12), (15, 11), (16, 12), (15, 13))


@desenho
def suporte(f):
    # o escudo de madeira com a folha que cura
    f.pol("p", (3, 3), (11, 1), (12, 1), (20, 3), (20, 12), (17, 18), (12, 22), (11, 22), (6, 18), (3, 12))
    f.pol("m", (12, 1), (20, 3), (20, 12), (17, 18), (12, 22))
    f.pol("c", (5, 5), (11, 3), (12, 3), (18, 5), (18, 12), (15, 17), (12, 20), (11, 20), (8, 17), (5, 12))
    f.pol("s", (12, 3), (18, 5), (18, 12), (15, 17), (12, 20))
    f.ret("g", 10, 6, 13, 16)
    f.ret("g", 7, 9, 16, 12)
    f.ret("l", 10, 6, 11, 11)
    f.ret("l", 7, 9, 11, 10)


@desenho
def quatro_golpes(f):
    for x, y, a, b in ((1, 1, "v", "V"), (13, 1, "o", "O"), (1, 13, "g", "G"), (13, 13, "a", "A")):
        f.ret(b, x, y, x + 9, y + 9)
        f.ret(a, x, y, x + 9, y + 7)
    f.fecha()
    f.pol("y", (6, 2), (8, 6), (7, 8), (4, 8), (3, 6))                       # chama
    f.pol("c", (18, 2), (15, 6), (17, 6), (16, 9), (20, 5), (18, 5))        # raio
    f.pol("c", (3, 20), (3, 16), (8, 15), (7, 19))                          # folha
    f.pol("w", (18, 14), (20, 18), (18, 20), (16, 18))                      # gota
    f.lin("g", (3, 20), (6, 17))


@desenho
def ultimo_de_pe(f):
    # quem caiu, de pernas para o ar, e quem ficou
    f.cola(GALINHO[::-1], 0, 12, CINZA, vira=True)
    f.fecha()
    f.cola(GALO, 5, 0)


@desenho
def mais_forte(f):
    f.cola(GALINHO, 0, 11, BRANCO)
    f.pol("v", (17, 1), (23, 8), (20, 8), (20, 22), (14, 22), (14, 8), (11, 8))
    f.pol("V", (17, 1), (23, 8), (20, 8), (20, 22), (18, 22), (18, 7))
    f.lin("r", (17, 3), (13, 7))
    f.lin("r", (15, 8), (15, 20))


@desenho
def pesado(f):
    f.d.ellipse((7, 1, 16, 10), outline=cor("z"), width=2)
    f.pol("z", (6, 8), (17, 8), (22, 22), (1, 22))
    f.pol("Z", (14, 8), (17, 8), (22, 22), (16, 22))
    f.lin("x", (7, 10), (4, 20))
    f.ret("Z", 1, 20, 22, 22)
    f.cola(["y.y..yy", "y.y.y..", "yy..y.y", "y.y.y.y", "y.y..yy"], 8, 13, {"y": "c"})


@desenho
def menos_lutou(f):
    f.cola(CABECA, 0, 8, BRANCO)
    f.fecha()
    f.lin("k", (6, 15), (7, 16), (9, 16), (10, 15))
    for x, y, t in ((13, 7, 4), (17, 1, 6)):
        f.lin("t", (x, y), (x + t - 1, y))
        f.lin("t", (x + t - 1, y), (x, y + t - 1))
        f.lin("t", (x, y + t - 1), (x + t - 1, y + t - 1))


@desenho
def estado(f):
    f.cola(CABECA, 1, 9)
    f.fecha()
    f.lin("k", (7, 14), (10, 17))
    f.lin("k", (10, 14), (7, 17))
    for x, y in ((3, 5), (12, 2), (20, 6)):
        f.pol("o", (x, y - 3), (x + 1, y - 1), (x + 3, y), (x + 1, y + 1), (x, y + 3), (x - 1, y + 1), (x - 3, y), (x - 1, y - 1))
        f.pt("y", (x, y))


@desenho
def embalo(f):
    # a Torcida de pé no feno
    for x, y, t in ((0, 7, BRANCO), (13, 7, VERMELHO), (6, 5, MATO)):
        f.cola(["...v.v...", "...vvv...", "..nnnnn..", "..nknkn..", "..nnonn..", ".nnnonnn.", ".bnnvnnb.", "bbnnnnnbb", "bbbnnnbbb", "bbbbbbbbb"], x, y, t)
        f.fecha()
    f.ret("o", 0, 16, 23, 22)
    f.ret("O", 0, 20, 23, 22)
    for x in range(1, 23, 3):
        f.pt("y", (x, 17), (x + 1, 18))
        f.pt("m", (x, 19), (x + 2, 21))
    f.lin("k", (0, 15), (23, 15))
    f.lin("k", (0, 23), (23, 23))
    # nota
    for x in (3, 18):
        f.lin("v", (x + 1, 0), (x + 1, 4))
        f.ret("v", x - 1, 4, x + 1, 5)
        f.pt("v", (x + 2, 1), (x + 3, 2))


# ---------------------------------------------------------------- com quem

@desenho
def caipira(f):
    f.cola(CABECA, 2, 8, MATO)
    f.fecha()
    # chapéu de palha
    f.pol("o", (7, 8), (8, 3), (14, 3), (15, 8))
    f.oval("o", 1, 7, 21, 12)
    f.oval("O", 3, 10, 19, 12)
    f.ret("v", 7, 6, 15, 8)
    f.lin("y", (9, 4), (13, 4))
    f.lin("y", (3, 9), (8, 9))
    f.fecha()
    f.ret("k", 10, 14, 11, 15)


@desenho
def raro(f):
    # a medalha: estrela na roseta
    f.pol("v", (6, 13), (10, 15), (7, 23), (5, 20), (2, 21))
    f.pol("v", (17, 13), (13, 15), (16, 23), (18, 20), (21, 21))
    f.oval("O", 3, 0, 20, 17)
    f.oval("o", 4, 1, 19, 15)
    f.oval("c", 6, 3, 17, 14)
    f.pol("v", (12, 3), (13, 7), (17, 7), (14, 9), (15, 13), (12, 11), (11, 11), (8, 13), (9, 9), (6, 7), (10, 7), (11, 3))


@desenho
def falta_no_livro(f):
    # a página da espécie, ainda só com a sombra dela
    f.pol("m", (1, 4), (11, 3), (12, 3), (22, 4), (22, 21), (12, 22), (11, 22), (1, 21))
    f.pol("c", (2, 4), (10, 3), (11, 5), (11, 20), (2, 19))
    f.pol("c", (21, 4), (13, 3), (12, 5), (12, 20), (21, 19))
    f.lin("s", (11, 5), (11, 20))
    f.lin("s", (12, 5), (12, 20))
    f.fecha()
    f.cola(["...v.", "..vvv", "v.vvvv", "vvvvv", ".vvvv", ".vvv.", "..v.."], 4, 8, {"v": "K"})
    for a, b in (((14, 8), (19, 8)), ((14, 11), (19, 11)), ((14, 14), (17, 14))):
        f.lin("p", a, b)
    f.ret("v", 17, 0, 19, 6)
    f.pt("V", (17, 7), (19, 7), (17, 6), (19, 6))


@desenho
def galista(f):
    f.pol("g", (2, 23), (4, 19), (9, 17), (15, 17), (20, 19), (22, 23))
    f.oval("e", 6, 7, 17, 18)
    f.pol("v", (7, 17), (16, 17), (12, 22))
    f.pol("K", (8, 14), (11, 13), (12, 13), (15, 14), (15, 15), (12, 14), (11, 14), (8, 15))
    f.fecha()
    f.pt("k", (9, 11), (14, 11), (9, 12), (14, 12))
    # o chapéu de couro, de aba virada
    f.pol("b", (2, 8), (5, 3), (9, 1), (14, 1), (18, 3), (21, 8), (18, 9), (12, 7), (11, 7), (5, 9))
    f.pol("B", (2, 8), (5, 9), (11, 7), (12, 7), (18, 9), (21, 8), (18, 6), (12, 5), (11, 5), (5, 6))
    f.pt("o", (7, 6), (11, 4), (12, 4), (16, 6), (11, 3), (12, 3))
    f.fecha()


# ---------------------------------------------------------------- fora da luta e o tempo

@desenho
def captura(f):
    # a Pena, com o rubi na base
    f.pol("c", (6, 17), (7, 10), (12, 4), (21, 1), (20, 9), (15, 15), (9, 18))
    f.pol("v", (12, 4), (21, 1), (20, 9), (17, 12), (15, 7))
    f.pol("s", (20, 9), (15, 15), (9, 18), (8, 17), (17, 7))
    f.pol("V", (21, 1), (20, 9), (17, 12), (17, 7))
    f.lin("O", (4, 20), (19, 3))
    f.pt("k", (10, 8), (11, 9), (16, 13), (15, 12))
    f.lin("O", (1, 23), (6, 18), l=2)
    f.oval("r", 3, 17, 7, 21)
    f.ret("v", 4, 18, 6, 20)
    f.pt("c", (4, 18))


@desenho
def colo(f):
    f.cola(GALINHO, 7, 2)
    f.fecha()
    # o braço dobrado
    f.pol("e", (3, 14), (17, 14), (21, 13), (22, 16), (20, 18), (8, 19), (3, 19))
    f.pol("E", (4, 17), (20, 17), (19, 18), (8, 19), (3, 19))
    f.pol("g", (0, 8), (4, 8), (7, 14), (10, 14), (10, 20), (2, 21), (0, 19))
    f.pol("G", (0, 18), (10, 18), (10, 20), (2, 21))
    f.pt("E", (20, 14), (20, 15))
    f.fecha()


@desenho
def dia(f):
    for a, b in (((11, 0), (11, 3)), ((11, 20), (11, 23)), ((0, 11), (3, 11)), ((20, 11), (23, 11)), ((3, 3), (5, 5)), ((18, 18), (20, 20)), ((3, 20), (5, 18)), ((18, 5), (20, 3))):
        f.lin("o", a, b, l=2)
    f.fecha()
    f.oval("o", 5, 5, 18, 18)
    f.oval("y", 7, 7, 15, 15)
    f.fecha()
    f.pt("k", (9, 11), (14, 11), (9, 10), (14, 10))
    f.lin("k", (9, 14), (10, 15), (13, 15), (14, 14))


@desenho
def noite(f):
    f.oval("y", 2, 3, 19, 20)
    im = f.im.load()
    corte = Image.new("L", (N, N), 0)
    ImageDraw.Draw(corte).ellipse((8, 0, 23, 15), fill=255)
    for y in range(N):
        for x in range(N):
            if corte.getpixel((x, y)):
                im[x, y] = (0, 0, 0, 0)
    f.lin("O", (5, 17), (10, 20), (15, 18))
    f.pt("O", (4, 9), (6, 12), (5, 13), (9, 17))
    for x, y, t in ((16, 7, 3), (21, 14, 1)):
        f.lin("c", (x - t, y), (x + t, y))
        f.lin("c", (x, y - t), (x, y + t))
        if t > 1:
            f.ret("c", x - 1, y - 1, x + 1, y + 1)


@desenho
def chuva(f):
    f.oval("x", 1, 5, 11, 14)
    f.oval("x", 6, 1, 17, 13)
    f.oval("x", 13, 5, 22, 14)
    f.ret("x", 5, 9, 18, 14)
    f.oval("W", 8, 2, 14, 7)
    f.ret("z", 4, 13, 19, 14)
    f.pt("z", (3, 12), (20, 12), (12, 11), (13, 11), (14, 10))
    for x, y in ((5, 17), (11, 18), (17, 17)):
        f.lin("a", (x, y), (x - 2, y + 4), l=2)
        f.pt("w", (x, y))


@desenho
def escada(f):
    for x in (1, 11):
        f.ret("p", x, 1, x + 1, 22)
        f.ret("m", x + 1, 1, x + 1, 22)
    for y in (3, 8, 13, 18):
        f.ret("n", 1, y, 12, y + 1)
        f.ret("m", 1, y + 1, 12, y + 1)
    f.fecha()
    f.pol("g", (19, 2), (23, 8), (21, 8), (21, 15), (17, 15), (17, 8), (15, 8))
    f.lin("l", (19, 4), (16, 7))
    f.lin("l", (18, 8), (18, 14))


# ---------------------------------------------------------------- o carimbo e as peças da folha

CARIMBO = ["...........tt...........",
           "...........tt...........",
           "..........tttt..........",
           "..........tttt..........",
           "..........tTtt..........",
           "...........tt...........",
           "tt.........tt.........tt",
           "ttt........tt........ttt",
           ".tttt.....tttt.....tttt.",
           ".ttttt....tttt....tttTt.",
           "..tTttt...tttt...tttttt.",
           "...ttttt..tttt..ttttt...",
           "....ttttt.tttt.ttttt....",
           "......tttttttttttt......",
           "........ttttTttt........",
           ".........tttttt.........",
           ".........ttTttt.........",
           "..........tttt..........",
           "...........tt...........",
           "...........tt...........",
           "..........tttt..........",
           "..........tttt..........",
           "...........tt...........",
           "...........tt..........."]


# a tinta e a sombra dela; a vermelha é a de sempre e as outras vêm com 5, 10, 25 e 50 cartelas fechadas (meta/Tinta)
TINTAS = {"": ((176, 28, 20), (150, 20, 14)), "_azul": ((32, 82, 184), (24, 62, 146)), "_verde": ((42, 124, 38), (30, 98, 28)),
          "_dourada": ((214, 146, 10), (244, 194, 60))}


def carimbo(tinta=""):
    """O pé de galinha, com as falhas de um carimbo de verdade. O de festa muda de cor de dedo para dedo."""
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for y, linha in enumerate(CARIMBO):
        for x, ch in enumerate(linha):
            if ch == "t" and (x * 7 + y * 11 + x * y) % 29:
                dedo = "_azul" if x < 9 and y < 14 else "_verde" if x > 14 and y < 14 else "" if y < 13 else "_dourada"
                cheia, sombra = TINTAS[dedo if tinta == "_de_festa" else tinta]
                im.putpixel((x, y), (cheia if (x + y) % 9 else sombra) + (255,))
    return im


def papel():
    """A folha, de borda gasta, para esticar em nove partes (margem de 8)."""
    t = 32
    im = Image.new("RGBA", (t, t), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, t - 1, t - 1), fill=(142, 108, 62, 255))
    d.rectangle((1, 1, t - 2, t - 2), fill=(251, 243, 220, 255))
    d.line((2, t - 2, t - 2, t - 2), fill=(214, 190, 140, 255))
    d.line((t - 2, 2, t - 2, t - 2), fill=(226, 204, 158, 255))
    # os cantos comidos e as dobras
    for cx, cy, sx, sy in ((0, 0, 1, 1), (t - 1, 0, -1, 1), (0, t - 1, 1, -1), (t - 1, t - 1, -1, -1)):
        for i, j in ((0, 0), (1, 0), (0, 1), (2, 0), (0, 2)):
            im.putpixel((cx + i * sx, cy + j * sy), (0, 0, 0, 0))
        for i, j in ((1, 1), (3, 0), (2, 1), (1, 2), (0, 3)):
            im.putpixel((cx + i * sx, cy + j * sy), (142, 108, 62, 255))
        for i, j in ((2, 2), (3, 1), (1, 3), (4, 1)):
            im.putpixel((cx + i * sx, cy + j * sy), (232, 214, 170, 255))
    return im


TACHINHA = ["..kkkk..", ".kvvvvk.", "kvrrvvVk", "kvrvvvVk", "kvvvvvVk", "kVvvvVVk", ".kVVVVk.", "..kkkk.."]


def letras(linhas):
    im = Image.new("RGBA", (max(map(len, linhas)), len(linhas)), (0, 0, 0, 0))
    for y, linha in enumerate(linhas):
        for x, ch in enumerate(linha):
            if ch != ".":
                im.putpixel((x, y), cor(ch))
    return im


# a pilha das cartelas fechadas, a de cima com o pé de galinha
PILHA = ["....kkkkkkkkkkkk",
         "....kscsscsscssk",
         "..kkkkkkkkkkkksk",
         "..kscsscsscssksk",
         "kkkkkkkkkkkkskck",
         "kccccvvccccksksk",
         "kvccvvccvcckskck",
         "kcvvcvvcvvckcksk",
         "kccvvvvvvccksksk",
         "kccccvvccccksk..",
         "kccccvvccccksk..",
         "kccccvvccccksk..",
         "kccccccccccck...",
         "kkkkkkkkkkkk...."]


def main():
    SAIDA.mkdir(parents=True, exist_ok=True)
    feitos = {}
    for nome, f in DESENHOS.items():
        folha = Folha()
        f(folha)
        feitos[nome] = contorno(folha.im)
        feitos[nome].save(SAIDA / f"{nome}.png")
    for tinta in (*TINTAS, "_de_festa"):
        carimbo(tinta).save(SAIDA / f"carimbo{tinta}.png")
    papel().save(SAIDA / "papel.png")
    (SAIDA / "papel.png.mcmeta").write_text('{ "gui": { "scaling": { "type": "nine_slice", "width": 32, "height": 32, "border": 8 } } }\n')
    letras(TACHINHA).save(SAIDA / "tachinha.png")
    letras(PILHA).save(SAIDA / "pilha.png")
    if len(sys.argv) > 1:
        z, colunas = 4, 6
        lado = N * z + 14
        o = Image.new("RGB", (colunas * lado + 14, -(-len(feitos) // colunas) * lado + 14), "#EAD7A8")
        for i, im in enumerate(feitos.values()):
            g = im.resize((N * z, N * z), Image.NEAREST)
            o.paste(g, (14 + i % colunas * lado, 14 + i // colunas * lado), g)
        o.save(sys.argv[1])
    print(len(feitos), "desenhos:", ", ".join(feitos))


main()
