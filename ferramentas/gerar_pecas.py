"""As peças de todas as telas do mod, em pixel art: o painel de madeira entalhada, o cartão, os botões, o nicho, a barra e a fita.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/peca/
Uso: python -I -X utf8 ferramentas/gerar_pecas.py [pasta de saída]

A luz vem sempre do alto à esquerda. O entalhe da moldura é a pena do galo, a mesma do pano: escamas que se repetem a cada 8 pontos.
"""
import json
import math
import random
import sys
from pathlib import Path
from PIL import Image

SAIDA = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/peca"
SAIDA.mkdir(parents=True, exist_ok=True)

PRETO = (22, 12, 7)
MADEIRA = [(36, 21, 13), (50, 30, 18), (66, 41, 24), (84, 54, 32), (104, 69, 41), (130, 90, 54), (162, 118, 72), (196, 150, 96)]
OURO = [(92, 56, 12), (150, 98, 24), (214, 152, 40), (255, 194, 61), (255, 230, 154)]
VERDE = [(16, 44, 24), (28, 70, 38), (44, 104, 56), (66, 140, 76), (112, 184, 112)]
VERMELHO = [(52, 12, 10), (92, 22, 18), (142, 38, 30), (186, 62, 48), (228, 116, 92)]


def mistura(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def ajuste(c, v):
    return tuple(max(0, min(255, x + v)) for x in c)


class Tela:
    def __init__(self, l, a):
        self.im = Image.new("RGBA", (l, a))
        self.l, self.a = l, a

    def p(self, x, y, c, alfa=255):
        if 0 <= x < self.l and 0 <= y < self.a:
            self.im.putpixel((x, y), tuple(c[:3]) + (alfa,))

    def cor(self, x, y):
        return self.im.getpixel((x, y))[:3]

    def caixa(self, x, y, l, a, c, alfa=255):
        for j in range(y, y + a):
            for i in range(x, x + l):
                self.p(i, j, c, alfa)

    def contorno(self, x, y, l, a, c, alfa=255):
        for i in range(x, x + l):
            self.p(i, y, c, alfa)
            self.p(i, y + a - 1, c, alfa)
        for j in range(y, y + a):
            self.p(x, j, c, alfa)
            self.p(x + l - 1, j, c, alfa)

    def guardar(self, nome, borda=None, esticar=False):
        self.im.save(SAIDA / f"{nome}.png")
        if borda is not None:
            e = {"type": "nine_slice", "width": self.l, "height": self.a, "border": borda}
            if esticar:
                e["stretch_inner"] = True
            (SAIDA / f"{nome}.png.mcmeta").write_text(json.dumps({"gui": {"scaling": e}}) + "\n", encoding="utf-8")


def veios(l, a, semente, tabua, tons, fresta):
    """Tábuas deitadas que se repetem sem emenda: veio comprido e macio, um nó ou outro e a fresta entre elas."""
    rnd = random.Random(semente)
    t = Tela(l, a)
    ondas = [(rnd.choice((1, 2)), rnd.random() * 6.28, rnd.uniform(0.3, 0.8)) for _ in range(4)]
    nos = [(rnd.randrange(l), k * tabua + tabua // 2 + rnd.randint(-1, 1), rnd.uniform(2, 3)) for k in range(a // tabua) if rnd.random() < 0.45]
    for y in range(a):
        k, dy = divmod(y, tabua)
        tom = (-5, 4, -1, 6, -3)[k % 5]
        for x in range(l):
            desvio = sum(f * math.sin(2 * math.pi * n * x / l + fase + k * 1.7) for n, fase, f in ondas)
            perto = 0
            for nx, ny, r in nos:
                dx = min(abs(x - nx), l - abs(x - nx))
                d = math.hypot(dx / 2.2, y - ny)
                desvio += 2.2 * math.exp(-(d / r) ** 2) * (1 if y >= ny else -1)
                if d < r * 0.5:
                    perto = 1
            v = math.sin((dy + desvio * 0.6) * 1.25 + k * 2.3)
            c = mistura(tons[1], tons[2], 0.62 + 0.16 * v)
            if v > 0.9:
                c = mistura(tons[2], tons[3], 0.16)
            elif v < -0.95:
                c = mistura(tons[1], tons[2], 0.3)
            if perto:
                c = mistura(tons[0], tons[1], 0.7)
            c = ajuste(c, tom)
            if dy == 0:
                c = mistura(c, tons[3], 0.45)
            elif dy == tabua - 2:
                c = mistura(c, tons[0], 0.45)
            elif dy == tabua - 1:
                c = fresta
            t.p(x, y, c)
    return t


def prego(t, x, y, tons=((40, 36, 34), (92, 86, 80), (150, 144, 136), (206, 200, 190))):
    t.caixa(x, y, 3, 3, tons[1])
    t.p(x, y, tons[2])
    t.p(x + 1, y, tons[2])
    t.p(x, y + 1, tons[2])
    t.p(x + 1, y + 1, tons[3])
    t.p(x + 2, y + 2, tons[0])
    t.p(x + 2, y + 1, tons[0])
    t.p(x + 1, y + 2, tons[0])


# --------------------------------------------------------------- o painel: moldura entalhada de penas, filete de ouro e cantoneiras

def moldura(t, tons):
    """A viga de 8 pontos em volta: escama de pena a cada 8, clara no alto e à esquerda, escura embaixo e à direita."""
    l, a = t.l, t.a

    def viga(u, v, lado):
        # u = ao longo da viga, v = de fora (0) para dentro (7). Cada pena ocupa 8 pontos: a ponta clara, a haste e a sombra na de baixo
        alto = lado in "ce"
        if v in (0, 7):
            return PRETO
        if v == 1:
            return tons[6] if alto else tons[4]
        if v == 6:
            return tons[1] if alto else tons[0]
        m = u % 8
        ponta = {2: (), 3: (3, 4), 4: (1, 2, 5, 6), 5: (0, 7)}[v]
        if m in ponta:
            return tons[6] if alto else tons[5]
        dentro = {2: True, 3: m not in (0, 1, 6, 7) or True, 4: m in (3, 4), 5: 1 <= m <= 6}[v]
        if v >= 4 and not (m in (3, 4) if v == 4 else False):
            return tons[2] if v == 5 or m in (0, 7) else tons[4]
        if m in (3, 4) and v == 2:
            return tons[3] if alto else tons[2]
        return ajuste(tons[4] if alto else tons[3], 4 if dentro else 0)

    for x in range(l):
        for v in range(8):
            if v <= x < l - v:
                t.p(x, v, viga(x, v, "c"))
                t.p(x, a - 1 - v, viga(x, v, "b"))
    for y in range(a):
        for v in range(8):
            if v < y < a - 1 - v:
                t.p(v, y, viga(y, v, "e"))
                t.p(l - 1 - v, y, viga(y, v, "d"))


def cantoneira(t, x0, y0, dx, dy):
    """A chapa de latão do canto: duas abas que acabam em ponta de pena, o prego no meio e um rubi da crista na dobra."""
    forma = ["0000000000000",
             "0lllllllllll0",
             "0lmmmmmmmme0.",
             "0lmmmmmmme0..",
             "0lmmrrmmee0..",
             "0lmmrrmme0...",
             "0lmmmmme0....",
             "0lmmmme0.....",
             "0lmmme0......",
             "0lmme0.......",
             "0lme0........",
             "0le0.........",
             "000.........."]
    cor = {"0": PRETO, "l": OURO[4], "m": OURO[2], "e": OURO[1], "r": VERMELHO[3]}
    for j, fila in enumerate(forma):
        for i, k in enumerate(fila):
            if k == ".":
                continue
            c = cor[k]
            if k == "l" and not (dy > 0 and j == 1 or dx > 0 and i == 1):
                c = OURO[1]
            if k == "m" and (i + j) % 4 == 0:
                c = OURO[3]
            if k == "r":
                c = (255, 176, 150) if (i, j) == ((4, 4) if dx > 0 and dy > 0 else (5, 4) if dx < 0 and dy > 0 else (4, 5) if dx > 0 else (5, 5)) else VERMELHO[2]
            t.p(x0 + dx * i, y0 + dy * j, c)
    for i, j in ((3, 4), (4, 3), (5, 3), (6, 4), (6, 5), (5, 6), (4, 6), (3, 5)):
        t.p(x0 + dx * i, y0 + dy * j, OURO[0])


def painel(nome, tons, semente, fresta):
    L, B = 96, 16
    ladrilho = veios(L - 2 * B, L - 2 * B, semente, 16, tons, fresta)
    t = Tela(L, L)
    for y in range(L):
        for x in range(L):
            t.p(x, y, ladrilho.cor((x - B) % ladrilho.l, (y - B) % ladrilho.a))
    # o miolo fica mais escuro perto da moldura: ela faz sombra
    for y in range(L):
        for x in range(L):
            d = min(x - 9, y - 9, L - 10 - x, L - 10 - y)
            if 0 <= d < 6:
                alto = y - 9 == d or x - 9 == d
                t.p(x, y, mistura(t.cor(x, y), PRETO, (0.42 if alto else 0.24) * (1 - d / 6)))
    moldura(t, tons)
    t.contorno(8, 8, L - 16, L - 16, OURO[1])
    for i in range(8, L - 8):
        t.p(i, 8, OURO[3] if i % 8 in (3, 4) else OURO[2])
        t.p(8, i, OURO[3] if i % 8 in (3, 4) else OURO[2])
    for x0, dx in ((0, 1), (L - 1, -1)):
        for y0, dy in ((0, 1), (L - 1, -1)):
            cantoneira(t, x0, y0, dx, dy)
    for c in ((0, 0), (L - 1, 0), (0, L - 1), (L - 1, L - 1)):
        t.p(*c, PRETO, 0)
    t.guardar(nome, 16)


painel("painel", MADEIRA, 7, PRETO)
painel("painel_vermelho", [mistura(m, v, 0.62) for m, v in zip(MADEIRA, [VERMELHO[0], VERMELHO[0], VERMELHO[1], VERMELHO[2], VERMELHO[2], VERMELHO[3], VERMELHO[4], VERMELHO[4]])], 9, VERMELHO[0])


# --------------------------------------------------------------- o cartão: uma tábua só, com o canto cortado

def cartao(nome, tons, semente, filete, brilho=0):
    L, B = 76, 6
    ladrilho = veios(L - 2 * B, L - 2 * B, semente, 32, [ajuste(c, brilho) for c in tons], ajuste(tons[1], brilho))
    t = Tela(L, L)
    for y in range(L):
        for x in range(L):
            t.p(x, y, ladrilho.cor((x - B) % ladrilho.l, (y - B) % ladrilho.a))
    for y in range(L):
        for x in range(L):
            d = min(x, y, L - 1 - x, L - 1 - y)
            if d == 0:
                t.p(x, y, PRETO)
            elif d == 1:
                t.p(x, y, filete[0] if y == 1 or x == 1 else filete[1])
            elif d == 2:
                t.p(x, y, mistura(t.cor(x, y), PRETO, 0.5))
            elif d == 3 and (y == 3 or x == 3):
                t.p(x, y, mistura(t.cor(x, y), PRETO, 0.22))
    for cx, sx in ((0, 1), (L - 1, -1)):
        for cy, sy in ((0, 1), (L - 1, -1)):
            t.p(cx, cy, PRETO, 0)
            t.p(cx + sx, cy, PRETO, 0)
            t.p(cx, cy + sy, PRETO, 0)
            t.p(cx + sx, cy + sy, PRETO)
            t.p(cx + 2 * sx, cy + 2 * sy, filete[0] if sy > 0 or sx > 0 else filete[1])
    t.guardar(nome, 6)


cartao("cartao", MADEIRA, 3, (MADEIRA[6], MADEIRA[4]))
cartao("cartao_sobre", MADEIRA, 3, (OURO[4], OURO[3]), 14)
cartao("cartao_vermelho", [mistura(m, VERMELHO[2], 0.6) for m in MADEIRA], 5, (VERMELHO[4], VERMELHO[3]))


# --------------------------------------------------------------- os botões: tábua clara, boleada, com a beira de baixo à mostra

def botao(nome, tons, estado):
    """estado: normal, sobre (aceso), fundo (apertado) ou off. tons = [sombra, escuro, meio, claro, luz]."""
    L, A = 48, 20
    t = Tela(L, A)
    rnd = random.Random(21)
    pe = 1 if estado == "fundo" else 3
    topo = 2 if estado == "fundo" else 0
    for y in range(topo, A):
        for x in range(L):
            canto = min(x, L - 1 - x) + min(y - topo, A - 1 - y)
            if canto < 2:
                continue
            borda = x in (0, L - 1) or y in (topo, A - 1) or canto == 2
            if borda:
                c = OURO[3] if estado == "sobre" else PRETO
            elif y >= A - 1 - pe:
                c = mistura(tons[0], tons[1], 0.45 if y == A - 1 - pe else 0.1)
            else:
                u = (y - topo - 1) / (A - 3 - pe - topo)
                c = mistura(tons[3], tons[2], min(1, 0.25 + u))
                v = math.sin(y * 1.35 + 1.1 * math.sin(2 * math.pi * x / L) + 0.7 * math.sin(4 * math.pi * x / L + 2))
                c = ajuste(c, round(4 * v) + rnd.randint(-1, 1))
                if y == topo + 1:
                    c = tons[4]
                elif y == topo + 2:
                    c = mistura(c, tons[4], 0.28)
                elif x == 1:
                    c = mistura(c, tons[4], 0.5)
                elif x == L - 2:
                    c = mistura(c, tons[1], 0.6)
            t.p(x, y, c)
    t.guardar(nome, {"left": 6, "right": 6, "top": 5, "bottom": 6})


CLARA = [MADEIRA[0], MADEIRA[2], MADEIRA[4], MADEIRA[5], MADEIRA[7]]
for apelido, tons in (("", CLARA), ("_verde", VERDE), ("_vermelho", VERMELHO)):
    botao("botao" + apelido, tons, "normal")
    botao("botao" + apelido + "_sobre", [ajuste(c, 20) for c in tons], "sobre")
    botao("botao" + apelido + "_fundo", [ajuste(c, -4) for c in tons], "fundo")
cinza = [mistura(c, (70, 64, 58), 0.62) for c in CLARA]
botao("botao_off", [ajuste(c, -22) for c in cinza], "off")


# --------------------------------------------------------------- o nicho: um buraco na madeira onde mora uma coisa

def nicho(nome, fundo, filete=None):
    L = 24
    t = Tela(L, L)
    for y in range(L):
        for x in range(L):
            d = min(x, y, L - 1 - x, L - 1 - y)
            if d == 0:
                c = filete or (MADEIRA[1] if y == 0 or x == 0 else MADEIRA[5])
            elif d == 1:
                c = PRETO
            else:
                c = mistura(fundo[0], fundo[1], y / L)
                if y in (2, 3) or x == 2:
                    c = mistura(c, PRETO, 0.45 if y == 2 or x == 2 else 0.2)
            t.p(x, y, c)
    for c in ((0, 0), (L - 1, 0), (0, L - 1), (L - 1, L - 1)):
        t.p(*c, PRETO, 0)
    t.guardar(nome, 5, True)


nicho("nicho", ((26, 15, 9), (40, 25, 15)))
nicho("nicho_sobre", ((58, 37, 20), (78, 52, 28)), OURO[3])


# --------------------------------------------------------------- a plaquinha da tela de fora: madeira escura que deixa ver o mundo por trás

def plaquinha(nome, beira, prego, luz):
    L, A = 32, 20
    t = Tela(L, A)
    rng = random.Random(7)
    veio = [rng.choice((0, 0, 0, 1, 2)) for _ in range(A)]
    for y in range(A):
        for x in range(L):
            fora = min(x, L - 1 - x) + min(y, A - 1 - y)
            if fora < 1:
                continue
            d = min(x, y, L - 1 - x, A - 1 - y)
            if d == 0:
                t.p(x, y, beira[0] if y == 0 or x == 0 else beira[1], 235)
            elif d == 1:
                t.p(x, y, luz if y == 1 else PRETO if y == A - 2 else mistura(MADEIRA[1], MADEIRA[2], 0.5), 215)
            else:
                c = mistura(MADEIRA[3], MADEIRA[1], (y - 2) / (A - 4))
                t.p(x, y, mistura(c, MADEIRA[0], veio[y] * 0.22), 226)
    for x, y in ((2, 2), (L - 3, 2), (2, A - 3), (L - 3, A - 3)):
        t.p(x, y, prego, 235)
    t.guardar(nome, 4, True)


plaquinha("plaquinha", (MADEIRA[0], PRETO), OURO[1], MADEIRA[4])
plaquinha("plaquinha_ouro", (OURO[3], OURO[2]), OURO[4], MADEIRA[5])


# --------------------------------------------------------------- a barra: um canudo de madeira e o que corre dentro dele

def canudo():
    t = Tela(16, 9)
    for y in range(9):
        for x in range(16):
            if min(x, 15 - x) + min(y, 8 - y) < 1:
                continue
            fora = x in (0, 15) or y in (0, 8)
            t.p(x, y, (MADEIRA[6] if y == 0 else MADEIRA[4]) if fora else PRETO if y == 1 else (34, 22, 15))
    t.guardar("canudo", 2, True)
    # o brilho por cima da cor: claro no alto, escuro no pé
    t = Tela(8, 8)
    for y in range(8):
        for x in range(8):
            if y <= 1:
                t.p(x, y, (255, 255, 255), 96 if y == 0 else 52)
            elif y >= 6:
                t.p(x, y, (0, 0, 0), 46 if y == 6 else 84)
    t.guardar("brilho", 2, True)


canudo()


# --------------------------------------------------------------- a fita do título: o pano com as pontas em V e a costura

def fita():
    """Em cinza, para tomar a cor de cada título; a costura dourada e as dobras vão por cima, na outra."""
    L, A = 72, 22
    t, o = Tela(L, A), Tela(L, A)
    for y in range(A):
        for x in range(L):
            b = min(x, L - 1 - x)
            rabo = b < 13
            topo, pe = (3, A - 1) if rabo else (0, A - 4)
            if not topo <= y <= pe:
                continue
            meio = (topo + pe) / 2
            corte = max(0, 6 - abs(y - meio) * 0.72) if rabo else 0
            if b < corte:
                continue
            borda = y in (topo, pe) or rabo and b < corte + 1 or not rabo and b == 13
            k = 1.0 - 0.3 * (y - topo) / (pe - topo)
            if rabo:
                k *= 0.66 if b < 9 else 0.5
            # as penas do pano, bem de leve
            m, n = (x + (4 if (y // 5) % 2 else 0)) % 8, y % 5
            if not rabo and (m, n) in ((3, 4), (4, 4), (2, 3), (5, 3), (1, 2), (6, 2)):
                k *= 1.09
            if y == topo + 1 and not borda:
                k = min(1, k * 1.35)
            c = round(255 * (0.3 if borda else k))
            t.p(x, y, (min(255, c),) * 3)
            if not rabo and y in (topo + 3, pe - 3) and x % 4 in (1, 2) and b > 15:
                o.p(x, y, OURO[3] if y == topo + 3 else OURO[2])
    t.guardar("fita", {"left": 20, "right": 20, "top": 5, "bottom": 7})
    o.guardar("fita_costura", {"left": 20, "right": 20, "top": 5, "bottom": 7})


fita()


# --------------------------------------------------------------- o livro: capa de couro gravada a ouro e página de pergaminho

LIVRO = SAIDA.parent / "galetario"
COURO = [(38, 14, 10), (62, 24, 16), (88, 36, 22), (112, 50, 30), (142, 70, 42), (176, 98, 60)]
PAPEL = [(150, 112, 62), (188, 150, 94), (214, 182, 124), (232, 206, 152), (241, 222, 176), (248, 234, 198)]


def no_livro(t, nome, borda):
    LIVRO.mkdir(parents=True, exist_ok=True)
    t.im.save(LIVRO / f"{nome}.png")
    (LIVRO / f"{nome}.png.mcmeta").write_text(json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": t.l, "height": t.a, "border": borda}}}) + "\n", encoding="utf-8")


def capa():
    L = 96
    t, rnd = Tela(L, L), random.Random(5)
    graos = [[rnd.random() for _ in range(64)] for _ in range(64)]
    for y in range(L):
        for x in range(L):
            d = min(x, y, L - 1 - x, L - 1 - y)
            canto = min(x, L - 1 - x) + min(y, L - 1 - y)
            if canto < 3:
                continue
            g = graos[(y - 16) % 64][(x - 16) % 64]
            viz = graos[(y - 15) % 64][(x - 15) % 64]
            c = mistura(COURO[2], COURO[1], 0.25)
            c = mistura(c, COURO[3], 0.3) if g > 0.8 else mistura(c, COURO[0], 0.35) if viz > 0.8 else c     # o grão do couro, com a luz de um lado
            if d == 0 or canto == 3:
                c = PRETO
            elif d == 1:
                c = COURO[4] if y == 1 or x == 1 else COURO[1]
            elif d == 2:
                c = COURO[3] if y == 2 or x == 2 else COURO[0]
            elif d == 4:                                       # o filete de ouro batido
                m = (x if y in (4, L - 5) else y) % 8
                c = OURO[3] if m in (3, 4) else OURO[2]
            elif d == 5:
                c = COURO[0]
            t.p(x, y, c)
    for x0, dx in ((0, 1), (L - 1, -1)):
        for y0, dy in ((0, 1), (L - 1, -1)):
            cantoneira(t, x0, y0, dx, dy)
            t.p(x0, y0, PRETO, 0)
            t.p(x0 + dx, y0, PRETO, 0)
            t.p(x0, y0 + dy, PRETO, 0)
            t.p(x0 + dx, y0 + dy, PRETO)
    no_livro(t, "livro_capa", 16)


def pagina():
    L = 96
    t, rnd = Tela(L, L), random.Random(11)
    ondas = [(rnd.randint(1, 3), rnd.randint(1, 3), rnd.random() * 6.28) for _ in range(5)]
    for y in range(L):
        for x in range(L):
            d = min(x, y, L - 1 - x, L - 1 - y)
            u, w = (x - 12) % 72 / 72, (y - 12) % 72 / 72
            n = sum(math.sin(2 * math.pi * (a * u + b * w) + f) for a, b, f in ondas) / 5
            c = mistura(PAPEL[4], PAPEL[5], 0.45 + 0.4 * n)
            if (x * 7 + y * 13) % 37 == 0:
                c = ajuste(c, -5)
            if (x * 5 - y * 11) % 53 == 0:
                c = ajuste(c, 4)
            beira = d + 1.2 * math.sin((x + y) * 0.9) * 0.6
            if d == 0:
                c = PAPEL[0]
            elif d == 1:
                c = PAPEL[1] if (x * 3 + y * 5) % 7 else PAPEL[2]
            elif beira < 7:
                c = mistura(PAPEL[2], c, max(0, min(1, (beira - 0.6) / 6)) ** 0.7)
            t.p(x, y, c)
    for _ in range(7):                                         # fibras do papel
        x, y, dx = rnd.randrange(14, 82), rnd.randrange(14, 82), rnd.choice((-1, 1))
        for k in range(rnd.randint(2, 4)):
            t.p(x + k, y + (k * dx) // 2, mistura(t.cor(x, y), PAPEL[2], 0.28))
    # a voltinha de pena riscada a tinta em cada canto
    risco = ((3, 9), (3, 8), (3, 7), (3, 6), (4, 5), (4, 4), (5, 4), (6, 3), (7, 3), (8, 3), (9, 3), (5, 6), (6, 5), (6, 6), (7, 5), (5, 7))
    for x0, dx in ((0, 1), (L - 1, -1)):
        for y0, dy in ((0, 1), (L - 1, -1)):
            for i, j in risco:
                t.p(x0 + dx * i, y0 + dy * j, mistura(t.cor(x0 + dx * i, y0 + dy * j), (138, 92, 44), 0.55))
    no_livro(t, "livro_pagina", 12)


def vinheta():
    """O escuro que fecha os cantos da janela, para o olho ficar no painel."""
    L = 64
    t = Tela(L, L)
    for y in range(L):
        for x in range(L):
            d = math.hypot((x - 31.5) / 31.5, (y - 31.5) / 31.5)
            t.p(x, y, (10, 5, 2), round(190 * max(0, min(1, (d - 0.55) / 0.85)) ** 1.5))
    t.im.save(SAIDA / "vinheta.png")


def penas():
    """Duas penas soltas, em cinza, para tomar qualquer cor."""
    for nome, desenho in (("pena_1", ("......34.", "....3442.", "...34421.", "..344212.", ".3442123.", ".342123..", ".24123...", ".1213....", "1........")),
                          ("pena_2", ("..343....", ".34423...", ".344123..", ".2441233.", "..241234.", "...21234.", "....1123.", "......12.", "........1"))):
        t = Tela(9, 9)
        for y, fila in enumerate(desenho):
            for x, k in enumerate(fila):
                if k != ".":
                    t.p(x, y, ((0, 0, 0), (118, 118, 118), (176, 176, 176), (222, 222, 222), (255, 255, 255))[int(k)])
        t.guardar(nome)


capa()
pagina()
vinheta()
penas()
print("peças:", len(list(SAIDA.glob("*.png"))))
