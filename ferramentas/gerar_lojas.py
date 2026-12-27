"""Desenhos da tela da loja (client/tela/TelaLoja): o fundo de cada ofício, o toldo, a janela de noite e as peças em comum.

Cada ofício tem o seu cenário: a parede com as coisas dele, o toldo no pano da banca (ferramentas/gerar_bancas.py) e, para
depois que a loja fecha, a mesma casa vista da rua, com a janela acesa. Quem vende e a banca são em 3D, desenhados pelo jogo
entre o fundo e o toldo: por isso o meio do cenário fica livre. Um pixel daqui é um ponto da tela.

Saída (em galetocraft/src/main/resources/assets/galetocraft/textures/gui/):
    loja/<oficio>.png   256×256: (0,0) fundo 128×128 · (128,0) fundo de noite 128×128 · (0,128) toldo 128×32 · (0,160) varal de cima 128×16
    sprites/loja/*.png  as peças em comum: prateleira, etiqueta, caixote, carimbos, balão, notícias e as galinhas do Papo

Uso: python3 ferramentas/gerar_lojas.py            (tudo)
     python3 ferramentas/gerar_lojas.py bodega     (só esse; "pecas" = só as peças em comum)
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import itens  # noqa: E402

SAIDA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/loja"
L = 128
MADEIRA, PALHA, LATAO, FERRO, CAL = "#9A6438", "#D8B26A", "#E8B23A", "#4A4A56", "#F2E8D2"


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(c, str) else tuple(c[:3])


def tom(c, k):
    """Mais claro (k > 0, puxando para o amarelo) ou mais escuro (k < 0, puxando para o roxo da sombra)."""
    alvo = (255, 246, 216) if k > 0 else (34, 18, 34)
    return tuple(round(a + (b - a) * abs(k)) for a, b in zip(rgb(c), alvo))


class Tela:
    """Um papel de w×h pixels. As formas levam luz em cima, à esquerda, e contorno da própria cor."""

    def __init__(self, w=L, h=L, fundo=None):
        self.im = Image.new("RGBA", (w, h), (*rgb(fundo), 255) if fundo else (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
        self.w, self.h = w, h

    def ponto(self, x, y, c, a=255):
        if 0 <= x < self.w and 0 <= y < self.h:
            if a == 255:
                self.im.putpixel((x, y), (*rgb(c), 255))
            else:
                p = self.im.getpixel((x, y))
                self.im.putpixel((x, y), (*(round(o + (n - o) * a / 255) for o, n in zip(p, rgb(c))), max(p[3], a)))

    def ret(self, x, y, w, h, c):
        if w > 0 and h > 0:
            self.d.rectangle((x, y, x + w - 1, y + h - 1), fill=(*rgb(c), 255))

    def linha(self, pontos, c, grossura=1):
        self.d.line(pontos, fill=(*rgb(c), 255), width=grossura)

    def poli(self, pontos, c, contorno=None):
        self.d.polygon(pontos, fill=(*rgb(c), 255), outline=(*rgb(contorno), 255) if contorno else None)

    def oval(self, x0, y0, x1, y1, c, contorno=None):
        self.d.ellipse((x0, y0, x1, y1), fill=(*rgb(c), 255), outline=(*rgb(contorno), 255) if contorno else None)

    def sombra(self, x, y, w, h, forca, c=(24, 12, 20)):
        for j in range(y, y + h):
            for i in range(x, x + w):
                self.ponto(i, j, c, forca(i, j) if callable(forca) else forca)

    def caixa(self, x, y, w, h, c, borda=-0.5):
        """Um bloco com volume: contorno, brilho em cima e à esquerda, sombra embaixo e à direita."""
        self.ret(x, y, w, h, tom(c, borda))
        self.ret(x + 1, y + 1, w - 2, h - 2, c)
        if w > 3 and h > 3:
            self.ret(x + 1, y + 1, w - 2, 1, tom(c, 0.3))
            self.ret(x + 1, y + 1, 1, h - 2, tom(c, 0.2))
            self.ret(x + 2, y + h - 2, w - 3, 1, tom(c, -0.22))
            self.ret(x + w - 2, y + 2, 1, h - 3, tom(c, -0.15))

    def desenho(self, x, y, linhas, cores):
        for j, l in enumerate(linhas):
            for i, ch in enumerate(l):
                if ch in cores:
                    self.ponto(x + i, y + j, cores[ch])

    def colar(self, outra, x, y):
        self.im.alpha_composite(outra.im, (x, y))


# ---------------------------------------------------------------- paredes

def reboco(t, cor, y0=0, y1=L, semente=1, forca=0.05):
    r = random.Random(semente)
    t.ret(0, y0, t.w, y1 - y0, cor)
    for _ in range((y1 - y0) * 5):
        x, y = r.randrange(t.w), r.randrange(y0, y1)
        k = r.choice((-forca, forca, -forca * 1.6))
        for i in range(r.randint(1, 4)):
            t.ponto(min(t.w - 1, x + i), y, tom(cor, k))


def tabuado(t, cor, y0=0, y1=L, passo=10, em_pe=False, semente=2):
    r = random.Random(semente)
    fim = t.w if em_pe else y1
    for a in range(0 if em_pe else y0, fim, passo):
        c = tom(cor, r.uniform(-0.12, 0.08))
        b = min(a + passo, fim)
        (t.ret(a, y0, b - a, y1 - y0, c) if em_pe else t.ret(0, a, t.w, b - a, c))
        (t.ret(a, y0, 1, y1 - y0, tom(c, -0.45)) if em_pe else t.ret(0, a, t.w, 1, tom(c, -0.45)))
        (t.ret(a + 1, y0, 1, y1 - y0, tom(c, 0.12)) if em_pe else t.ret(0, a + 1, t.w, 1, tom(c, 0.12)))
        for _ in range(6):  # o veio
            u, v = r.randrange(a + 2, max(a + 3, b)), r.randrange(y0 if em_pe else 0, y1 if em_pe else t.w)
            for i in range(r.randint(4, 14)):
                (t.ponto(u, min(y1 - 1, v + i), tom(c, -0.16)) if em_pe else t.ponto(v + i, u, tom(c, -0.16)))


def tijolo(t, cor, junta, y0=0, y1=L, w=12, h=6, semente=3):
    r = random.Random(semente)
    t.ret(0, y0, t.w, y1 - y0, junta)
    for j, y in enumerate(range(y0, y1, h)):
        for x in range(-(w // 2) * (j % 2), t.w, w):
            c = tom(cor, r.uniform(-0.18, 0.1))
            t.ret(max(0, x), y, min(w - 1, x + w - 1) if x < 0 else w - 1, h - 1, c)
            t.ret(max(0, x), y, min(w - 1, x + w - 1) if x < 0 else w - 1, 1, tom(c, 0.16))


def azulejo(t, a, b, y0, y1, lado=10, desenho=None):
    for j, y in enumerate(range(y0, y1, lado)):
        for i, x in enumerate(range(0, t.w, lado)):
            c = a if (i + j) % 2 == 0 else b
            t.ret(x, y, lado, min(lado, y1 - y), c)
            t.ret(x, y, lado, 1, tom(c, 0.35)), t.ret(x, y + lado - 1, lado, 1 if y + lado <= y1 else 0, tom(c, -0.2))
            t.ret(x + lado - 1, y, 1, min(lado, y1 - y), tom(c, -0.12))
            if desenho:
                desenho(t, x, y, i + j)


def rodape(t, y, cor):
    t.ret(0, y, t.w, 3, cor), t.ret(0, y, t.w, 1, tom(cor, 0.35)), t.ret(0, y + 2, t.w, 1, tom(cor, -0.4))


def chao(t, cor, y=108):
    """O chão da loja, com as tábuas fugindo para o fundo."""
    t.ret(0, y, t.w, t.h - y, cor)
    for k in range(-14, 15):
        t.linha([(64 + k * 9, y), (64 + k * 17, t.h)], tom(cor, -0.3))
    t.ret(0, y, t.w, 1, tom(cor, -0.5))
    t.sombra(0, y, t.w, 6, lambda x, j: 90 - (j - y) * 14)


# ---------------------------------------------------------------- coisas

def tabuinha(t, x, y, w, cor=MADEIRA):
    """Uma prateleira pequena de parede, com mão-francesa."""
    t.sombra(x, y + 4, w, 3, 60)
    t.caixa(x, y, w, 4, cor)
    for k in (x + 3, x + w - 6):
        t.poli([(k, y + 4), (k + 2, y + 4), (k, y + 8)], tom(cor, -0.25))


def pote(t, x, y, w, h, dentro, tampa="#B23A2E", cheio=0.75):
    vidro = "#C8E0DC"
    t.caixa(x, y + 2, w, h - 2, vidro, -0.45)
    a = max(2, round((h - 4) * cheio))
    t.ret(x + 1, y + h - 1 - a, w - 2, a, dentro)
    t.ret(x + 1, y + h - 1 - a, w - 2, 1, tom(dentro, 0.35))
    t.ret(x + w - 2, y + h - 1 - a, 1, a, tom(dentro, -0.2))
    t.ret(x + 2, y + 4, 1, h - 7, tom(vidro, 0.7))
    t.caixa(x, y, w, 3, tampa)


def garrafa(t, x, y, h, cor, w=6, rotulo=None):
    g = h // 3
    t.ret(x + w // 2 - 1, y, 2, g, tom(cor, -0.3)), t.ret(x + w // 2 - 1, y, 2, 2, "#B88A5A")
    t.caixa(x, y + g, w, h - g, cor)
    t.ponto(x + 1, y + g, (0, 0, 0), 0), t.ponto(x + 2, y + g + 2, tom(cor, 0.7)), t.ponto(x + 2, y + g + 3, tom(cor, 0.6))
    if rotulo:
        t.ret(x + 1, y + g + (h - g) // 2, w - 2, max(2, (h - g) // 4), rotulo)


def lata(t, x, y, w, h, cor, faixa=CAL):
    t.caixa(x, y, w, h, cor)
    t.ret(x + 1, y + h // 2 - 1, w - 2, 3, faixa)
    t.ret(x + w - 2, y + h // 2 - 1, 1, 3, tom(faixa, -0.2))


def caixote(t, x, y, w, h, cor=MADEIRA):
    t.caixa(x, y, w, h, cor)
    for j in range(y + 4, y + h - 2, 4):
        t.ret(x + 1, j, w - 2, 1, tom(cor, -0.35))
    for i in (x + 1, x + w - 3):
        t.ret(i, y + 1, 2, h - 2, tom(cor, 0.12))


def saco(t, x, y, w, h, listra=None, graos=None, pano="#C9A36A"):
    t.poli([(x + 1, y + 3), (x + w - 2, y + 3), (x + w - 1, y + h - 1), (x, y + h - 1)], pano, tom(pano, -0.5))
    t.ret(x + 2, y + 5, 1, h - 8, tom(pano, 0.3)), t.ret(x + w - 3, y + 5, 2, h - 7, tom(pano, -0.18))
    if listra:
        for i in range(x + w // 2 - 3, x + w // 2 + 4, 3):
            t.ret(i, y + 5, 1, h - 7, listra)
    t.caixa(x, y + 1, w, 4, tom(pano, 0.1))
    if graos:
        t.oval(x + 2, y - 2, x + w - 3, y + 4, graos, tom(graos, -0.45))
        for i in range(x + 4, x + w - 4, 3):
            t.ponto(i, y, tom(graos, 0.5))
        t.ret(x + 1, y + 3, w - 2, 1, tom(pano, 0.35))


def prato(t, cx, cy, r, cor, miolo=None):
    t.oval(cx - r, cy - r, cx + r, cy + r, cor, tom(cor, -0.5))
    t.oval(cx - r + 3, cy - r + 3, cx + r - 3, cy + r - 3, miolo or tom(cor, -0.12))
    t.ponto(cx - r + 2, cy - r + 3, tom(cor, 0.8)), t.ponto(cx - r + 3, cy - r + 2, tom(cor, 0.8))


def penca(t, x, y, cor, alto=16, larg=9, flor=None, semente=0):
    """Um maço de erva pendurado de cabeça para baixo."""
    r = random.Random(semente * 7 + x)
    t.ret(x + larg // 2, y, 1, 4, "#D8C08A")
    for i in range(larg):
        a = alto - abs(i - larg // 2) * 2 - r.randint(0, 3)
        for j in range(3, max(4, a)):
            t.ponto(x + i, y + j, tom(cor, r.uniform(-0.32, 0.28)))
    t.ret(x + larg // 2 - 2, y + 4, 5, 2, "#C8503A")
    if flor:
        for _ in range(5):
            fx, fy = x + r.randrange(larg), y + r.randint(7, alto - 3)
            t.ponto(fx, fy, flor), t.ponto(fx + 1, fy, tom(flor, 0.3))


def alho(t, x, y, n=5, cor="#F0E6D8", ponta="#B8708A"):
    for i in range(n):
        for s in (-1, 1):
            t.oval(x + s * 2 - 2, y + i * 5, x + s * 2 + 2, y + i * 5 + 4, cor, tom(cor, -0.45))
            t.ponto(x + s * 2, y + i * 5, ponta)


def pimentas(t, x, y, n=6):
    for i in range(n):
        for s in (-1, 1):
            t.linha([(x, y + i * 4), (x + s * 3, y + i * 4 + 3)], "#C8281E", 2), t.ponto(x + s * 2, y + i * 4 + 1, "#F2705A")
        t.ponto(x, y + i * 4, "#4E8A3E")


def lampiao(t, x, y, aceso=True, cor=FERRO):
    t.linha([(x + 2, y), (x + 4, y - 3), (x + 6, y)], tom(cor, 0.2))
    t.caixa(x, y, 9, 3, cor)
    t.caixa(x + 1, y + 3, 7, 8, "#F2C24A" if aceso else "#7E8A92")
    t.ret(x + 3, y + 5, 3, 4, "#FFF6C8" if aceso else "#A8B4BA")
    t.caixa(x, y + 11, 9, 3, cor)
    if aceso:
        t.sombra(x - 7, y - 4, 23, 22, lambda i, j: max(0, 60 - int(math.hypot(i - x - 4, j - y - 7) * 6)), (255, 214, 120))


def rolo(t, x, y, w, h, cor, estampa=None):
    t.caixa(x, y, w, h, cor)
    t.ret(x + 1, y + 1, w - 2, 2, tom(cor, 0.5)), t.ret(x + w // 2 - 1, y + 1, 2, 1, tom(cor, -0.5))
    if estampa:
        for j in range(y + 5, y + h - 2, 4):
            for i in range(x + 2 + (j // 4) % 2 * 2, x + w - 2, 4):
                t.ponto(i, j, estampa)


def vaso(t, x, y, w, h, cor, faixa=None, planta=None):
    g = max(2, w // 4)
    t.poli([(x + g, y + 2), (x + w - g - 1, y + 2), (x + w - 1, y + h // 2), (x + w - g, y + h - 1), (x + g - 1, y + h - 1), (x, y + h // 2)], cor, tom(cor, -0.5))
    t.caixa(x + g - 1, y, w - 2 * g + 2, 3, tom(cor, 0.08))
    t.linha([(x + 3, y + h // 2 - 2), (x + 3, y + h // 2 + 3)], tom(cor, 0.45)), t.linha([(x + w - 4, y + 5), (x + w - 4, y + h - 4)], tom(cor, -0.18))
    if faixa:
        for i in range(x + 2, x + w - 2):
            t.ponto(i, y + h // 2 + (i % 2), faixa)
    if planta:
        r = random.Random(x + y)
        for _ in range(16):
            a, d = r.uniform(-2.7, -0.4), r.uniform(3, 9)
            t.linha([(x + w // 2, y), (x + w // 2 + round(math.cos(a) * d), y + round(math.sin(a) * d))], tom(planta, r.uniform(-0.3, 0.3)))


def flores(t, x, y, cores, folha="#4E8A3E", n=5):
    r = random.Random(x * 3 + y)
    for i in range(n):
        a = -math.pi / 2 + (i - (n - 1) / 2) * 0.42
        px, py = x + round(math.cos(a) * 9), y + round(math.sin(a) * 9) - r.randint(0, 2)
        t.linha([(x, y), (px, py)], folha)
        c = cores[i % len(cores)]
        t.ret(px - 1, py - 1, 3, 3, c), t.ponto(px, py, "#FFE27A")


def quadro(t, x, y, w, h, fundo, moldura=MADEIRA, pinta=None):
    t.sombra(x + 1, y + 2, w, h, 60)
    t.caixa(x, y, w, h, moldura), t.ret(x + 2, y + 2, w - 4, h - 4, fundo)
    if pinta:
        pinta(x + 2, y + 2, w - 4, h - 4)


GALETO = ["...rr....", "..ggg....", ".oggg...g", "..ggggggg", "...gggggg", "...ggggg.", "....p.p.."]


def folheto(t, x, y, cor, qual=0):
    """Um folheto de cordel preso no barbante, com a xilogravura na capa."""
    tinta = "#2E2026"
    t.sombra(x + 1, y + 2, 12, 16, 50)
    t.caixa(x, y, 12, 16, cor)
    t.ret(x + 5, y - 2, 2, 4, "#C89A5A")
    capas = (["..kk..k.", ".kkk.kk.", "kkkkkkk.", ".kkkkk..", "..kkk...", "..k.k..."], ["...kk...", "k.kkkk.k", ".kkkkkk.", "k.kkkk.k", "...kk...", "..k..k.."],
             ["....k...", "...kkk..", "..k.k.k.", "....k...", "....k...", ".kkkkkk."], [".k....k.", "kkk..kkk", ".kkkkkk.", "..kkkk..", ".kk..kk.", "kk....kk"])
    t.ret(x + 2, y + 3, 8, 1, tinta)
    t.desenho(x + 2, y + 6, capas[qual % len(capas)], {"k": tinta})


def cristal(t, x, y, h, cor):
    for i, (dx, a, w) in enumerate(((0, h, 5), (-4, h * 0.6, 4), (5, h * 0.7, 4))):
        a = round(a)
        px = x + dx
        t.poli([(px, y), (px, y - a + 3), (px + w // 2, y - a), (px + w - 1, y - a + 3), (px + w - 1, y)], cor, tom(cor, -0.45))
        t.linha([(px + 1, y - 1), (px + 1, y - a + 4)], tom(cor, 0.55))


def nuvem(t, x, y, w=22, cor="#FFFFFF"):
    for i, (dx, dy, r) in enumerate(((0, 2, 4), (6, 0, 5), (13, 1, 5), (18, 3, 3))):
        t.oval(x + dx * w // 22, y + dy, x + (dx + 2 * r) * w // 22, y + dy + r + 2, cor)
    t.ret(x + 1, y + 7, w, 2, tom(cor, -0.08))


# ---------------------------------------------------------------- toldos

def toldo(cor_a, cor_b=None, estampa=None, barra=None, faixa=16):
    """O toldo visto de frente: o pano esticado em cima e a barra recortada embaixo."""
    t = Tela(L, 32)
    b = cor_b or cor_a
    for x in range(L):
        c = cor_a if (x // faixa) % 2 == 0 else b
        fundo = 15 + round(6 * math.sin(math.pi * ((x % 16) + 0.5) / 16))
        for y in range(fundo + 1):
            k = 0.16 - y * 0.022 if y < 13 else (0.02 if y < fundo - 1 else -0.18)
            k += 0.07 * math.sin(math.pi * 2 * (x + 4) / 16)
            t.ponto(x, y, tom(c, k))
        if barra:
            t.ponto(x, fundo - 2, tom(barra, 0.1)), t.ponto(x, fundo - 1, barra)
        t.ponto(x, fundo + 1, tom(c, -0.55))
        t.ponto(x, 13, tom(c, -0.3)), t.ponto(x, 14, tom(c, 0.16))
    if estampa:
        estampa(t)
    return t


def bolinhas(cor, passo=8, x0=3, y0=3, ate=20, r=1):
    def f(t):
        for j, y in enumerate(range(y0, ate, passo - 2)):
            for x in range(x0 + (j % 2) * passo // 2, L, passo):
                if t.im.getpixel((x, min(31, y + 1)))[3]:
                    t.ret(x, y, r + 1, r + 1, cor)
    return f


def chita(cores, folha="#4E9A4E"):
    def f(t):
        r = random.Random(5)
        for y in range(3, 18, 7):
            for x in range(2 + (y % 2) * 6, L - 3, 12):
                c = r.choice(cores)
                t.ret(x, y + 1, 3, 1, c), t.ret(x + 1, y, 1, 3, c), t.ponto(x + 1, y + 1, "#FFE27A")
                t.ponto(x + 4, y + 2, folha), t.ponto(x - 1, y + 3, folha)
    return f


def xadrez(cor):
    def f(t):
        for y in range(21):
            for x in range(L):
                p = t.im.getpixel((x, y))
                if p[3] and ((x // 4) % 2 == 0) != ((y // 4) % 2 == 0):
                    t.ponto(x, y, cor, 120)
                elif p[3] and (x // 4) % 2 == 0 and (y // 4) % 2 == 0:
                    t.ponto(x, y, cor)
    return f


def renda(cor="#FBF6EA"):
    """Um bico de renda por cima da barra."""
    def f(t):
        for x in range(L):
            fundo = 17 + round(4 * abs(math.sin(math.pi * (x + 0.5) / 8)))
            for y in range(13, fundo + 1):
                if not ((x % 8 in (3, 4)) and y in (16, 17)) and not (x % 4 == 0 and y == 19):
                    t.ponto(x, y, tom(cor, -0.02 * (y - 13)))
            t.ponto(x, fundo + 1, tom(cor, -0.5))
            t.ponto(x, 13, tom(cor, -0.25))
    return f


# ---------------------------------------------------------------- os cenários

def bodega():
    t = Tela(fundo="#EAD9B0")
    reboco(t, "#EAD9B0")
    tabuado(t, "#2F7250", 72, L, 8, em_pe=True)
    rodape(t, 70, "#8A5630")
    for x in (1, 91):
        tabuinha(t, x, 46, 36), tabuinha(t, x, 72, 36), tabuinha(t, x, 98, 36)
    lata(t, 3, 34, 8, 12, "#C8402E"), lata(t, 12, 34, 8, 12, "#2E7A9A"), lata(t, 21, 36, 7, 10, "#E8B23A"), pote(t, 29, 33, 7, 13, "#8A4A2A")
    garrafa(t, 3, 54, 18, "#4E9A6A", rotulo=CAL), garrafa(t, 10, 56, 16, "#B8642E", rotulo=CAL), caixote(t, 18, 60, 18, 12)
    t.oval(20, 57, 25, 62, "#C8402E", "#6A1E1A"), t.oval(26, 56, 31, 61, "#E8A23A", "#7A4A1A"), t.oval(30, 58, 34, 62, "#C8402E", "#6A1E1A")
    saco(t, 3, 81, 15, 17, graos="#F2E2B0"), saco(t, 20, 83, 14, 15, graos="#7A3E22")
    pote(t, 93, 33, 8, 13, "#E8B23A"), pote(t, 102, 33, 8, 13, "#C8402E", "#2F6B4A"), pote(t, 111, 35, 8, 11, "#F2EEE0"), lata(t, 120, 35, 6, 11, "#2F6B4A")
    caixote(t, 93, 60, 16, 12, "#B8824A"), garrafa(t, 111, 55, 17, "#E8C46A", rotulo="#C8402E"), garrafa(t, 119, 53, 19, "#5A8AA8", rotulo=CAL)
    t.ret(95, 56, 12, 4, "#F2D28A"), t.ret(95, 56, 12, 1, "#FFF2C0"), t.ret(100, 57, 1, 3, "#B8824A")
    lata(t, 94, 86, 10, 12, "#E0D4B8", "#C8402E"), caixote(t, 107, 84, 18, 14)
    alho(t, 42, 22), pimentas(t, 86, 22)
    lampiao(t, 60, 26)
    return t


def quitutes():
    t = Tela(fundo="#F6EEDC")
    reboco(t, "#F6EEDC")
    azulejo(t, "#F2EEE0", "#E8B04A", 76, L, 12, lambda q, x, y, k: (q.ret(x + 4, y + 4, 4, 4, "#C8402E" if k % 2 == 0 else CAL), q.ponto(x + 5, y + 5, "#FFE8A0")))
    rodape(t, 74, "#C8402E")
    for i, (x, y, c, m) in enumerate(((13, 34, "#2E7A9A", "#F6EEDC"), (31, 30, "#C8402E", "#F6D88A"), (98, 30, "#4E8A3E", "#F6EEDC"), (115, 35, "#E8A23A", "#C8402E"))):
        prato(t, x, y, 8, c, m)
    tabuinha(t, 1, 66, 37), tabuinha(t, 90, 66, 37)
    vaso(t, 3, 50, 14, 16, "#B8562E", "#F2D9A0"), pote(t, 19, 52, 8, 14, "#C8281E"), pote(t, 28, 54, 8, 12, "#E8B23A", "#4E8A3E")
    for x, c in ((92, "#B8783A"), (100, "#C88A46"), (96, "#D89A56")):
        t.oval(x, 58 if x != 96 else 53, x + 9, 65 if x != 96 else 60, c, tom(c, -0.5)), t.ponto(x + 3, 60 if x != 96 else 55, tom(c, 0.6))
    vaso(t, 111, 50, 14, 16, "#8A3E22", "#E8B23A")
    pimentas(t, 45, 23, 8), alho(t, 84, 23, 6)
    # a panela de barro no fogão a lenha
    t.caixa(0, 92, 36, 36, "#B0523A"), t.ret(6, 104, 22, 16, "#2A1218"), t.poli([(9, 119), (13, 108), (17, 114), (21, 106), (25, 119)], "#F28A2A"), t.poli([(13, 119), (17, 112), (21, 119)], "#FFE27A")
    vaso(t, 7, 78, 20, 14, "#5A2E22")
    caixote(t, 92, 104, 34, 20, "#B8824A")
    for i in range(6):
        t.oval(94 + i * 5, 98 + (i % 2) * 2, 99 + i * 5, 104 + (i % 2) * 2, ("#4E9A3E", "#E8A23A", "#C8402E")[i % 3], "#3A2A1A")
    return t


def racao():
    t = Tela()
    tabuado(t, "#B07A46", 0, L, 11)
    t.ret(0, 22, L, 5, "#6A4024"), t.ret(0, 22, L, 1, "#9A6A3E")
    for i, x in enumerate((6, 15, 24, 33, 90, 99, 108, 117)):  # espigas de milho na viga
        y = 28 + (i % 2) * 3
        t.linha([(x + 2, 26), (x + 2, y)], "#E8D8A0")
        t.oval(x, y + 3, x + 5, y + 15, "#F2BE3A", "#8A5A1A")
        for j in range(y + 5, y + 14, 2):
            t.ponto(x + 2, j, "#FFE88A"), t.ponto(x + 4, j + 1, "#C88A22")
        t.poli([(x - 1, y), (x + 6, y), (x + 4, y + 6), (x + 1, y + 6)], "#7AA84A", "#3E6A2A")
    tabuinha(t, 1, 72, 36), tabuinha(t, 91, 72, 36)
    saco(t, 2, 55, 16, 17, "#C8402E", "#F2C24A"), saco(t, 20, 58, 14, 14, "#2E5E9A", "#E8D8B0")
    pote(t, 93, 57, 9, 15, "#F2C24A", "#2E5E9A"), pote(t, 103, 59, 9, 13, "#8A5A2A", "#2E5E9A"), lata(t, 114, 58, 11, 14, "#2E5E9A", "#F2C24A")
    saco(t, 0, 92, 22, 34, "#2E5E9A", "#F2C24A"), saco(t, 19, 100, 19, 28, "#C8402E", "#C89A5A")
    saco(t, 90, 98, 19, 30, "#C8402E", "#F2E2B0"), saco(t, 106, 90, 22, 38, "#2E5E9A", "#F2C24A")
    t.linha([(56, 60), (60, 44)], "#8A5630", 2), t.poli([(57, 44), (66, 40), (68, 47), (59, 49)], "#C8D0D8", "#5A626E")
    return t


def ferraria():
    t = Tela()
    tijolo(t, "#5E5A6A", "#3A3644", w=14, h=8)
    t.sombra(0, 0, L, L, lambda x, y: int(min(90, math.hypot(x - 20, y - 100) * 0.9)), (18, 12, 24))
    t.caixa(0, 26, L, 5, "#5A3A24")
    for x, tipo in ((6, "m"), (18, "t"), (28, "p"), (94, "p"), (106, "m"), (118, "t")):  # as ferramentas no gancho
        t.ponto(x + 2, 31, LATAO)
        if tipo == "m":
            t.ret(x + 2, 33, 2, 18, "#8A5630"), t.caixa(x - 1, 49, 8, 6, "#8A92A0")
        elif tipo == "t":
            t.linha([(x, 33), (x + 4, 47), (x + 1, 56)], "#8A92A0"), t.linha([(x + 4, 33), (x, 47), (x + 3, 56)], "#6E7684")
        else:
            t.ret(x + 3, 34, 2, 20, "#8A5630"), t.poli([(x - 1, 38), (x + 4, 33), (x + 9, 38), (x + 4, 36)], "#A8B0BE", "#4A4E5A")
    # a forja
    t.caixa(0, 74, 38, 54, "#6E6270"), t.poli([(6, 128), (6, 96), (12, 88), (26, 88), (32, 96), (32, 128)], "#1E0E14")
    r = random.Random(4)
    for i in range(46):
        x, y = r.randint(8, 30), r.randint(110, 126)
        t.ret(x, y, 3, 2, r.choice(("#F2701E", "#F2A22A", "#C83A1A", "#FFD65A")))
    t.poli([(10, 112), (13, 98), (17, 108), (20, 94), (25, 108), (28, 101), (30, 112)], "#F2701E"), t.poli([(14, 112), (17, 104), (20, 100), (24, 112)], "#FFD65A")
    t.sombra(0, 60, 60, 68, lambda x, y: int(max(0, 110 - math.hypot(x - 19, y - 108) * 2.4)), (255, 150, 60))
    tabuinha(t, 90, 74, 37, "#6A4426")
    for i, (x, c) in enumerate(((93, LATAO), (105, "#C8782E"), (117, LATAO))):  # sinos
        t.poli([(x, 73), (x + 1, 66), (x + 3, 63), (x + 6, 63), (x + 8, 66), (x + 9, 73)], c, tom(c, -0.5)), t.ret(x + 2, 66, 1, 6, tom(c, 0.6)), t.ret(x + 4, 61, 2, 2, tom(c, -0.3))
    t.caixa(94, 100, 30, 9, "#4A4E5A"), t.poli([(100, 109), (118, 109), (114, 118), (104, 118)], "#3E424E"), t.caixa(98, 118, 22, 8, "#4A4E5A")
    return t


def raizes():
    t = Tela(fundo="#DCE2B8")
    reboco(t, "#DCE2B8")
    tabuado(t, "#5E8A46", 78, L, 9, em_pe=True)
    rodape(t, 76, "#8A5630")
    t.caixa(0, 22, L, 5, "#7A4E2A")
    for i, (x, c, f) in enumerate(((1, "#4E8A3E", None), (12, "#8AA84A", "#F2E27A"), (23, "#3E7A5A", "#B87AC8"), (34, "#6A9A3E", None), (84, "#4E8A3E", "#F2F0E0"), (95, "#7AA04A", None), (106, "#3E7A4A", "#E87A9A"), (117, "#8AA84A", "#F2C24A"))):
        penca(t, x, 26, c, 22 + (i % 3) * 3, 10, f, i)
    tabuinha(t, 1, 72, 36), tabuinha(t, 91, 72, 36)
    garrafa(t, 3, 54, 18, "#4E8A5A", 7, CAL), garrafa(t, 12, 56, 16, "#B8782E", 7, CAL), pote(t, 21, 59, 8, 13, "#8A5A2A", "#4E8A3E"), vaso(t, 30, 61, 7, 11, "#B8562E")
    pote(t, 93, 57, 9, 15, "#C8A03A", "#4E8A3E"), pote(t, 103, 59, 8, 13, "#A83A2E", "#4E8A3E"), garrafa(t, 113, 55, 17, "#7A5AA0", 7, CAL), vaso(t, 120, 62, 7, 10, "#C8703A")
    for k in range(2):  # gavetinhas de erva
        for x in (2, 14, 26, 92, 104, 116):
            t.caixa(x, 88 + k * 15, 11, 13, "#A8703E"), t.ret(x + 3, 92 + k * 15, 5, 4, CAL), t.ret(x + 5, 98 + k * 15, 2, 2, LATAO)
    return t


def armarinho():
    t = Tela(fundo="#F2DCC8")
    reboco(t, "#F2DCC8")
    for y in range(28, 70, 9):  # papel de parede de florzinha
        for x in range(4 + (y // 9 % 2) * 6, L, 12):
            t.ret(x, y + 1, 3, 1, "#D88A9A"), t.ret(x + 1, y, 1, 3, "#D88A9A"), t.ponto(x + 1, y + 1, "#FFE8B0")
    tabuado(t, "#2E8A8A", 78, L, 9, em_pe=True)
    rodape(t, 76, "#F6EEDC")
    for x in (0, 90):
        t.caixa(x, 30, 38, 46, "#8A5630"), t.ret(x + 2, 32, 34, 42, "#5A3420"), t.ret(x + 2, 52, 34, 3, "#A8703E"), t.ret(x + 2, 52, 34, 1, "#C8905A")
    cores = ("#C8402E", "#E8A23A", "#2E7A9A", "#7A5AA0", "#4E9A5A", "#E87A9A")
    for i in range(6):
        rolo(t, 3 + i * 5 + i // 6, 35 + i % 2, 6, 17 - i % 2, cores[i], tom(cores[i], 0.6) if i % 2 == 0 else None)
        rolo(t, 93 + i * 5, 36 - i % 2, 6, 16 + i % 2, cores[(i + 3) % 6], tom(cores[(i + 3) % 6], 0.6) if i % 2 else None)
    for i in range(4):  # carretéis
        for x0 in (3, 93):
            c = cores[(i * 2 + x0) % 6]
            t.ret(x0 + i * 8, 63, 7, 2, "#E8C88A"), t.ret(x0 + 1 + i * 8, 65, 5, 6, c), t.ret(x0 + 1 + i * 8, 66, 5, 1, tom(c, 0.4)), t.ret(x0 + 1 + i * 8, 68, 5, 1, tom(c, -0.3)), t.ret(x0 + i * 8, 71, 7, 2, "#E8C88A")
    for x, y, c in ((11, 92, "#E2C26A"), (107, 90, "#C8402E")):  # chapéus no gancho
        t.oval(x - 9, y + 5, x + 16, y + 13, c, tom(c, -0.5)), t.oval(x - 2, y - 2, x + 9, y + 9, tom(c, 0.12), tom(c, -0.45)), t.ret(x - 1, y + 6, 10, 2, "#7A2E3A")
    t.oval(50, 26, 78, 62, "#E8B23A", "#7A4E1A"), t.oval(53, 29, 75, 59, "#BEE0E0"), t.linha([(58, 48), (68, 34)], "#F2FFFF", 2)
    return t


def olaria():
    t = Tela()
    tijolo(t, "#C8704A", "#E8C8A0", w=13, h=7)
    t.sombra(0, 0, L, L, 26, (90, 40, 30))
    for y in (50, 76):
        tabuinha(t, 1, y, 37), tabuinha(t, 90, y, 37)
    vaso(t, 2, 34, 12, 16, "#C8643A", "#F2D9A0"), vaso(t, 15, 38, 10, 12, "#8A3E26"), vaso(t, 26, 33, 11, 17, "#D88A56", "#5A2A1E")
    vaso(t, 3, 60, 16, 16, "#D8784A", "#2E7A9A"), vaso(t, 21, 62, 14, 14, "#A84E2E", "#F2D9A0")
    vaso(t, 92, 35, 14, 15, "#A84E2E", "#F2EEE0"), vaso(t, 108, 32, 9, 18, "#D8925E", "#8A3E26"), vaso(t, 118, 38, 9, 12, "#C8643A")
    for i, c in enumerate(("#2E6EB0", "#F2C24A", "#4E9A8A")):  # azulejos em pé
        t.caixa(92 + i * 11, 63, 11, 13, CAL), t.ret(94 + i * 11, 65, 7, 9, c), t.poli([(97 + i * 11, 65), (100 + i * 11, 69), (97 + i * 11, 73), (94 + i * 11, 69)], CAL)
    # a boca do forno
    t.oval(-6, 88, 40, 140, "#8A4430", "#5A2A20"), t.oval(4, 99, 30, 136, "#2A1016")
    t.sombra(4, 100, 27, 28, lambda x, y: int(max(0, 230 - math.hypot(x - 17, y - 126) * 9)), (255, 140, 40))
    for x, y in ((94, 112), (106, 112), (100, 102), (112, 102), (118, 112)):  # telhas empilhadas
        t.poli([(x, y + 12), (x + 1, y + 3), (x + 6, y), (x + 11, y + 3), (x + 12, y + 12), (x + 9, y + 12), (x + 6, y + 5), (x + 3, y + 12)], "#D8784A", "#7A3420")
    return t


def barbearia():
    t = Tela(fundo="#DCEAEE")
    reboco(t, "#DCEAEE", forca=0.03)
    azulejo(t, "#F6F4EC", "#5A9AC8", 68, L, 10)
    rodape(t, 66, "#C8402E")
    for x in (3, 91):  # espelhos
        t.caixa(x, 28, 33, 36, "#9A6438"), t.ret(x + 3, 31, 27, 30, "#A8D0DC"), t.poli([(x + 3, 50), (x + 22, 31), (x + 28, 31), (x + 3, 57)], "#CDE8EE"), t.poli([(x + 18, 60), (x + 29, 48), (x + 29, 54), (x + 24, 60)], "#CDE8EE")
        for i in range(4):
            t.oval(x + 3 + i * 8, 26, x + 7 + i * 8, 30, "#FFF2B8", "#B8823A")
    tabuinha(t, 1, 84, 37, "#F2EEE0"), tabuinha(t, 90, 84, 37, "#F2EEE0")
    garrafa(t, 3, 67, 17, "#2E7A9A", 7, CAL), garrafa(t, 12, 69, 15, "#C8402E", 7, CAL), garrafa(t, 21, 66, 18, "#4E9A6A", 7, CAL), t.caixa(29, 77, 8, 7, "#F2EEE0")
    for i, c in enumerate(("#C8402E", "#F6F4EC", "#2E5E9A")):  # toalhas
        t.caixa(92, 72 + i * 4, 15, 5, c)
    pote(t, 110, 70, 7, 14, "#7ABEE0", "#8A92A0"), garrafa(t, 119, 68, 16, "#E8B23A", 7, CAL)
    for x in (6, 112):  # o poste que gira
        t.caixa(x, 96, 10, 32, "#F6F4EC")
        for y in range(97, 134, 4):
            t.linha([(x + 1, min(127, y + 4)), (x + 8, min(127, y))], "#C8402E" if (y // 4) % 2 else "#2E5E9A", 2)
        t.caixa(x - 1, 92, 12, 5, LATAO)
    return t


def cordel():
    t = Tela(fundo="#F2C95A")
    reboco(t, "#F2C95A")
    tabuado(t, "#8A5230", 88, L, 9, em_pe=True)
    rodape(t, 86, "#C8402E")
    papeis = ("#F6E7C8", "#E8A0A8", "#A8D0C0", "#F2D07A", "#A8C0E0", "#F6E7C8")
    for y0, k in ((28, 0), (56, 3)):  # os varais
        for lado in (0, 90):
            t.linha([(lado, y0 - 1), (lado + 19, y0 + 2), (lado + 38, y0 - 1)], "#7A5A34")
            for i in range(3):
                folheto(t, lado + 1 + i * 12, y0 + (2 if i == 1 else 1), papeis[(k + i + lado // 45) % 6], k + i + lado // 30)
    # a viola na parede
    v = "#B8662E"
    t.oval(97, 101, 114, 116, v, tom(v, -0.5)), t.oval(95, 108, 116, 127, v, tom(v, -0.5)), t.oval(98, 103, 113, 124, v), t.oval(102, 108, 109, 115, "#3A1E16", "#F2C95A")
    t.ret(104, 84, 4, 22, "#5A3420"), t.caixa(102, 78, 8, 8, "#7A4A2A")
    for x in (105, 106):
        t.linha([(x, 86), (x, 120)], "#F2E2B0")
    caixote(t, 2, 104, 34, 22, "#A8703E")
    for i, c in enumerate(papeis[:5]):
        t.caixa(5 + i * 6, 96 - (i % 2) * 2, 6, 10 + (i % 2) * 2, c)
    return t


def garimpo():
    t = Tela()
    r = random.Random(9)
    t.ret(0, 0, L, L, "#5A5660")
    for _ in range(230):  # pedra em blocos
        x, y, w, h = r.randint(-6, L), r.randint(-4, L), r.randint(6, 16), r.randint(4, 9)
        c = tom("#5E5A64", r.uniform(-0.28, 0.12))
        t.ret(x, y, w, h, c), t.ret(x, y, w, 1, tom(c, 0.14)), t.ret(x, y + h - 1, w, 1, tom(c, -0.3))
    for x, y, c in ((8, 60, "#46D8B8"), (24, 88, LATAO), (104, 58, "#B878E0"), (118, 84, "#46D8B8"), (100, 96, LATAO), (14, 112, "#B878E0")):  # o veio na pedra
        for _ in range(9):
            i, j = x + r.randint(-5, 5), y + r.randint(-4, 4)
            t.ret(i, j, 2, 2, c), t.ponto(i, j, tom(c, 0.6))
    for x in (0, 38, 84, 120):  # o escoramento da mina
        if x in (0, 120):
            t.caixa(x, 22, 8, 106, "#8A5630")
    t.caixa(0, 22, L, 8, "#9A6438")
    for x in (10, 60, 114):
        t.ponto(x, 26, "#4A4A56"), t.ponto(x + 1, 26, "#4A4A56")
    lampiao(t, 18, 33), lampiao(t, 101, 33)
    tabuinha(t, 9, 78, 29), tabuinha(t, 90, 78, 30)
    cristal(t, 16, 78, 18, "#46D8B8"), cristal(t, 29, 78, 14, "#B878E0"), cristal(t, 98, 78, 15, "#F2C24A"), cristal(t, 111, 78, 18, "#E86A8A")
    t.linha([(12, 126), (32, 98)], "#8A5630", 3), t.linha([(12, 98), (24, 95), (36, 104)], "#A8B0BE", 3)
    caixote(t, 92, 106, 28, 20, "#7A4E2A")
    for i in range(5):
        t.oval(94 + i * 5, 101 + i % 2, 99 + i * 5, 106 + i % 2, ("#8A8490", LATAO)[i % 2], "#3A3640")
    return t


def botequim():
    t = Tela(fundo="#7A2A30")
    tabuado(t, "#7E2C30", 0, 80, 10, em_pe=True)
    azulejo(t, "#F2EAD8", "#B83A34", 82, L, 10)
    rodape(t, 80, "#5A3420")
    for x in range(4, L, 12):  # as luzinhas
        y = 25 + round(3 * math.sin(x / 9))
        t.ponto(x - 4, y - 1, "#3A2A2A"), t.ponto(x - 2, y, "#3A2A2A"), t.ret(x, y, 3, 4, "#FFD86A"), t.ponto(x + 1, y + 1, "#FFFBE0")
        t.sombra(x - 4, y - 4, 11, 12, lambda i, j, a=x, b=y: max(0, 70 - int(math.hypot(i - a - 1, j - b - 2) * 13)), (255, 220, 120))
    tabuinha(t, 1, 54, 36), tabuinha(t, 91, 54, 36), tabuinha(t, 1, 76, 36), tabuinha(t, 91, 76, 36)
    xic = ["wwwwwww..", "wbbbbbwww", "wwwwwww.w", "wwwwwwww.", ".wwwww..."]
    for i, x in enumerate((3, 14, 25, 93, 104, 115)):
        t.desenho(x, 49, xic, {"w": ("#F6F0E2", "#7AB8D8", "#F2C24A")[i % 3], "b": "#5A3020"})
    for x, c in ((3, "#5A8AB8"), (92, "#C8402E")):  # bules de ágata
        t.oval(x, 63, x + 13, 76, c, tom(c, -0.5)), t.ret(x + 4, 60, 6, 4, tom(c, 0.1)), t.ponto(x + 6, 59, "#2A1A1A"), t.ponto(x + 7, 59, "#2A1A1A")
        t.linha([(x + 13, 70), (x + 17, 64)], tom(c, -0.1), 2), t.ponto(x + 3, 66, "#FFFFFF"), t.ponto(x + 4, 65, "#FFFFFF")
    lata(t, 23, 63, 11, 13, "#E8B23A", "#7E2C30"), pote(t, 112, 62, 7, 14, "#5A3020"), pote(t, 120, 64, 6, 12, "#F2EEE0")
    quadro(t, 2, 90, 32, 30, "#24382E", pinta=lambda x, y, w, h: (t.desenho(x + 9, y + 9, xic, {"w": "#E8F0E0", "b": "#E8F0E0"}),
           [t.ponto(x + 11 + i * 3, y + 5 - (i % 2), "#E8F0E0") for i in range(3)], t.ret(x + 5, y + 18, 18, 1, "#C8D8C8"), t.ret(x + 5, y + 21, 12, 1, "#C8D8C8")))
    t.caixa(94, 104, 26, 4, "#9A6438"), t.ret(97, 108, 3, 20, "#7A4A2A"), t.ret(114, 108, 3, 20, "#7A4A2A"), t.ret(97, 90, 3, 14, "#8A5630"), t.ret(114, 90, 3, 14, "#8A5630"), t.caixa(96, 90, 22, 5, "#9A6438")
    return t


def ceu(t, alto, baixo, ate, estrelas=False):
    for y in range(ate):
        k = y / max(1, ate - 1)
        t.ret(0, y, t.w, 1, tuple(round(a + (b - a) * k) for a, b in zip(rgb(alto), rgb(baixo))))
    if estrelas:
        r = random.Random(12)
        for _ in range(26):
            t.ponto(r.randrange(t.w), r.randrange(ate - 6), "#FFF6D0", r.choice((120, 190, 255)))


def estrada(noite=False):
    """O mascate não tem parede: atrás dele é a estrada."""
    t = Tela()
    ceu(t, *(("#141C3E", "#3A4A7A") if noite else ("#5AAAD8", "#D8EEDC")), 84, noite)
    k = -0.5 if noite else 0
    if noite:
        t.oval(94, 28, 108, 42, "#F6F0D0"), t.oval(99, 26, 111, 38, "#24305A")
    else:
        nuvem(t, 6, 30, 26), nuvem(t, 92, 36, 24)
    for x0, y0, w, h, c in ((-20, 58, 80, 60, "#7AB08A"), (60, 54, 96, 60, "#8ABA8A"), (24, 66, 90, 50, "#5E9A5E")):
        t.oval(x0, y0, x0 + w, y0 + h, tom(c, k))
    t.ret(0, 86, L, 42, tom("#8AAE4E", k))
    t.poli([(50, 128), (112, 128), (86, 98), (98, 88), (92, 80), (89, 80), (91, 88), (74, 98)], tom("#D8A86A", k)), t.linha([(50, 128), (74, 98), (91, 88)], tom("#B8824A", k))
    r = random.Random(3)
    for _ in range(70):
        x, y = r.randrange(L), r.randrange(88, L)
        if t.im.getpixel((x, y))[:3] == tom("#8AAE4E", k):
            t.ponto(x, y, tom("#A8C864", k)), t.ponto(x, y - 1, tom("#6E9A3E", k))
    # a placa de caminhos e o ipê
    t.ret(15, 62, 3, 60, tom("#7A4A2A", k)), t.poli([(6, 66), (28, 66), (33, 70), (28, 74), (6, 74)], tom("#C8905A", k), tom("#6A3E22", k)), t.poli([(27, 78), (9, 78), (3, 82), (9, 86), (27, 86)], tom("#B87E4A", k), tom("#6A3E22", k))
    t.linha([(112, 118), (113, 84), (108, 70)], tom("#6A4426", k), 3), t.linha([(113, 84), (120, 68)], tom("#6A4426", k), 2)
    for _ in range(90):
        x, y = round(r.gauss(112, 7)), round(r.gauss(66, 6))
        t.ret(x, y, 2, 2, tom(r.choice(("#F2C21E", "#FFDC4A", "#E0A21A")), k * 0.8))
    return t


def rio(noite=False):
    """O regatão fala da canoa: atrás dele é o rio e a mata da outra margem."""
    t = Tela()
    ceu(t, *(("#101A3A", "#34507A") if noite else ("#6ABADA", "#F2E8C0")), 66, noite)
    k = -0.5 if noite else 0
    r = random.Random(6)
    if noite:
        t.oval(16, 27, 30, 41, "#F6F0D0"), t.oval(21, 25, 33, 37, "#1E2A54")
    else:
        t.oval(14, 30, 26, 42, "#FFF0A8"), nuvem(t, 88, 28, 26)
    for x in range(-4, L, 7):  # a mata do outro lado
        h = r.randint(14, 26)
        c = tom(r.choice(("#3E7A4A", "#2F6A44", "#4E8A4A")), k)
        t.oval(x, 70 - h, x + 13, 80, c), t.sombra(x + 7, 72 - h, 5, h, 40)
    for x in (8, 113):  # açaizeiros
        t.linha([(x, 74), (x + 1, 34)], tom("#8A6A4A", k), 2)
        for a in range(8):
            g = a * math.pi / 4 + 0.2
            t.linha([(x + 1, 34), (x + 1 + round(math.cos(g) * 9), 33 + round(math.sin(g) * 6)), (x + 1 + round(math.cos(g) * 13), 38 + round(math.sin(g) * 6))], tom("#4E9A4E", k), 2)
    t.ret(0, 74, L, 54, tom("#2E8AA0", k)), t.ret(0, 74, L, 2, tom("#1E5A6A", k))
    for _ in range(120):
        x, y, w = r.randrange(L), r.randrange(77, L), r.randint(3, 11)
        t.ret(x, y, w, 1, tom("#2E8AA0", k + r.choice((0.28, 0.16, -0.18))) if not noite else tom("#2E8AA0", r.choice((-0.62, -0.42, -0.3))))
    for x, y in ((20, 96), (104, 104), (28, 118), (98, 88)):  # vitórias-régias
        t.oval(x - 8, y - 3, x + 8, y + 3, tom("#5EA84E", k), tom("#2F6A34", k)), t.poli([(x, y), (x + 9, y - 2), (x + 9, y + 1)], tom("#2E8AA0", k))
    for x, y in ((22, 94), (100, 86)):
        t.ret(x - 1, y - 2, 4, 2, tom("#F2A0B8", k)), t.ponto(x, y - 3, tom("#FFE0E8", k))
    return t


def benzedeira():
    t = Tela(fundo="#F2F0E6")
    reboco(t, "#F2F0E6", forca=0.03)
    t.ret(0, 80, L, 48, "#9AC0D8"), reboco(t, "#9AC0D8", 80, L, 4)
    rodape(t, 78, "#F6F2E6")
    # a janelinha com cortina de renda
    for x in (4, 94):
        t.caixa(x, 30, 30, 34, "#7AA8C8"), t.ret(x + 3, 33, 24, 28, "#C8E8F0"), t.oval(x + 1, 50, x + 20, 70, "#8AC08A"), t.ret(x + 3, 61, 24, 3, "#7AA8C8"), t.ret(x, 64, 30, 6, "#F2F0E6")
        t.ret(x + 14, 33, 2, 28, "#7AA8C8"), t.ret(x + 3, 46, 24, 2, "#7AA8C8")
        for i in range(24):
            a = 4 + abs(i - 12) // 2 + (i % 3 == 0)
            t.ret(x + 3 + i, 33, 1, a, "#FBF8F0"), t.ponto(x + 3 + i, 33 + a, "#C8D0D8")
        t.caixa(x - 2, 64, 34, 4, "#8ABAD8")
        vaso(t, x + 9, 56, 11, 9, "#C8703A", planta="#5E9A4E")
    for i, (x, c, f) in enumerate(((42, "#6A9A5A", "#F2E27A"), (54, "#8AAE6A", None), (66, "#5A8A5A", "#F2F0FF"), (78, "#7AA85A", "#C8A0E0"))):
        penca(t, x, 23, c, 17 + i % 2 * 3, 9, f, i + 3)
    tabuinha(t, 1, 98, 36, "#D8C8A8"), tabuinha(t, 91, 98, 36, "#D8C8A8")
    vaso(t, 4, 86, 10, 12, "#F2F0E6", "#5A8AB8", "#5E9A4E"), t.caixa(18, 88, 4, 10, "#FBF4DC"), t.poli([(19, 87), (20, 83), (21, 87)], "#F2A22A"), garrafa(t, 26, 82, 16, "#A8D8D0", 7, CAL)
    vaso(t, 95, 85, 11, 13, "#5A8AB8", "#F2F0E6"), flores(t, 100, 85, ("#F2F0E6", "#E8A0B8", "#F2D27A")), pote(t, 111, 84, 7, 14, "#8AAE6A", "#F2F0E6"), vaso(t, 119, 87, 8, 11, "#F2F0E6", "#5A8AB8")
    return t


def janela(pano, parede, moldura, tabuas=False, semente=1, folha=None, dentro=None):
    """A mesma casa de noite, vista da rua: a janela aberta, com a luz de dentro. O vão da janela é VAO.

    A casa de outro povo muda o que quiser: {@code parede} é uma cor, ou uma função (tela) que pinta a de fora; {@code folha(t, x, y, w, h, lado)}
    desenha cada folha aberta (lado: -1 a da esquerda, 1 a da direita); {@code dentro(t, x, y, w, h)}, o que se vê no fundo, no lugar da prateleira.
    """
    t = Tela()
    parede(t) if callable(parede) else (tabuado(t, parede, 0, L, 10) if tabuas else reboco(t, parede, semente=semente, forca=0.04))
    t.sombra(0, 0, L, L, lambda x, y: int(min(205, 120 + max(0, math.hypot((x - 64) * 1.05, y - 72) - 40) * 1.7)), (22, 26, 66))
    x, y, w, h = VAO
    # a luz que sai da janela
    t.sombra(0, 0, L, L, lambda i, j: int(max(0, 120 - max(0, math.hypot(i - 64, (j - 74) * 0.95) - 34) * 3)), (255, 190, 90))
    t.caixa(x - 5, y - 5, w + 10, h + 10, moldura)
    for j in range(h):  # dentro: a parede morna, com uma prateleira ao fundo
        for i in range(w):
            k = math.hypot(i - w / 2, j - h * 0.35) / w
            t.ponto(x + i, y + j, tuple(round(a + (b - a) * min(1, k)) for a, b in zip(rgb("#FFDF9A"), rgb("#B8683A"))))
    if dentro:
        dentro(t, x, y, w, h)
    else:
        tabuinha(t, x + 1, y + 24, w - 2, "#8A5230")
        r = random.Random(semente)
        for i in range(6):
            c = r.choice((pano, "#C8402E", "#E8A23A", "#4E8A6A", "#5A7AA8"))
            (pote if i % 2 else lata)(t, x + 3 + i * 11, y + 14 + i % 2, 8, 10 - i % 2, c)
    # as folhas da janela, abertas para fora, no pano da casa
    for px in (x - 25, x + w + 6):
        if folha:
            folha(t, px, y - 4, 19, h + 8, -1 if px < x else 1)
            t.sombra(px, y - 4, 19, h + 8, 46, (20, 16, 50))
            continue
        t.caixa(px, y - 4, 19, h + 8, pano)
        t.sombra(px, y - 4, 19, h + 8, 46, (20, 16, 50))
        for j in range(y, y + h - 2, 5):
            t.ret(px + 3, j, 13, 2, tom(pano, -0.42)), t.ret(px + 3, j + 2, 13, 1, tom(pano, -0.02))
        t.ret(px + (16 if px < x else 1), y + h // 2, 2, 4, LATAO)
    # o parapeito, com flor
    t.caixa(x - 9, y + h + 3, w + 18, 6, tom(moldura, 0.14))
    for px, c in ((x - 20, ("#E87A9A", "#F6EEDC")), (x + w + 8, ("#F2C24A", "#F6EEDC"))):
        vaso(t, px, y + h + 12, 13, 12, "#B8562E", "#F2D9A0")
        flores(t, px + 6, y + h + 12, c, n=5)
        t.sombra(px - 3, y + h, 19, 25, 60, (20, 16, 50))
    return t


# o vão da janela de noite: a tela desenha a pessoa só aqui dentro
VAO = (30, 34, 68, 72)


# ---------------------------------------------------------------- o varal de coisas do ofício, dos dois lados do nome

def varal(itens_, corda="#C8A06A", passo=16, desce=2):
    """Uma cordinha com coisas penduradas, que se repete de 128 em 128."""
    t = Tela(L, 16)
    for x in range(L):
        y = 1 + round(desce * math.sin(math.pi * (x % passo + 0.5) / passo))
        t.ponto(x, y, corda), t.ponto(x, y + 1, tom(corda, -0.4))
    for i, x in enumerate(range(passo // 2, L, passo)):
        itens_[i % len(itens_)](t, x, 2 + desce)
    return t


def _peca(linhas, cores):
    return lambda t, x, y: t.desenho(x - len(linhas[0]) // 2, y, linhas, cores)


def _folha(cor, flor=None):
    return _peca(["..a..", ".aba.", "aabaa", ".aba.", "..f.."], {"a": cor, "b": tom(cor, 0.35), "f": flor or cor})


ENFEITE = {
    "bodega": lambda: varal([_peca([".g.", "wow", "www", "ppp"], {"g": "#8AA84A", "w": "#F2EADC", "o": "#D8C8C0", "p": "#C89AB0"}),
                             _peca([".g..", "rr..", ".rr.", "..rr", "...r"], {"g": "#4E8A3E", "r": "#D8321E"})]),
    "quitutes": lambda: varal([_peca(["..t..", ".ttt.", "ttttt", "rrrrr", "ttttt", ".ttt."], {"t": "#B8562E", "r": "#F2D9A0"}),
                               _peca(["..s..", "..s..", ".sss.", "sssss", ".sss."], {"s": "#A8703E"}),
                               _peca([".g..", "rr..", ".rr.", "..rr", "...r"], {"g": "#4E8A3E", "r": "#D8321E"})], "#E8D8B0"),
    "racao": lambda: varal([_peca([".gg.", "gyyg", "yyyy", "yoyy", "yyoy", ".yy."], {"g": "#6EA04A", "y": "#F2BE3A", "o": "#C88A22"}),
                            _peca(["bbbb", "bwwb", "bbbb", ".bb."], {"b": "#2E5E9A", "w": "#F2C24A"})]),
    "ferraria": lambda: varal([_peca([".aa.", "aaaa", "abaa", "abaa", "aaaa", "..d."], {"a": "#E8B23A", "b": "#FFE9A0", "d": "#8A5A1A"}),
                               _peca(["..s.", ".s.s", ".s.s", "..s."], {"s": "#9AA2B0"})], "#6E7684"),
    "raizes": lambda: varal([_folha("#5E9A46", "#F2E27A"), _folha("#3E7A5A", "#B87AC8"), _folha("#8AA84A", "#F2F0E0")], "#7A8A4A"),
    "armarinho": lambda: varal([_peca(["rr.rr", "rrRrr", ".rRr.", "rr.rr"], {"r": "#E0506A", "R": "#A8304A"}),
                                _peca([".bbb.", "bBbBb", "bbbbb", "bBbBb", ".bbb."], {"b": "#2E8A8A", "B": "#F4EEE0"}),
                                _peca(["yy.yy", "yyYyy", ".yYy.", "yy.yy"], {"y": "#F2C24A", "Y": "#B8782A"})], "#F2EADC"),
    "olaria": lambda: varal([_peca(["ttttt", "twbwt", "tbwbt", "twbwt", "ttttt"], {"t": "#C8643A", "w": "#F6EEDC", "b": "#2E6EB0"}),
                             _peca([".tt.", "tttt", "taat", "tttt", ".tt."], {"t": "#D8784A", "a": "#F2D9A0"})]),
    "barbearia": lambda: varal([_peca(["k...k", ".k.k.", "..k..", ".r.r.", "r.r.r", ".r.r."], {"k": "#A8B4C0", "r": "#C8402E"}),
                                _peca(["bbbbbb", "bbbbbb", "b.b.b.", "b.b.b."], {"b": "#2E5E9A"}),
                                _peca([".ww.", "wwww", "wwww", ".aa.", ".aa.", ".aa."], {"w": "#F6F4EC", "a": "#C8402E"})], "#F6F4EC"),
    "cordel": lambda: varal([_peca(["kkkkkk", "kpkkpk", "kppppk", "kpkppk", "kppkpk", "kkkkkk"], {"k": "#3A2A22", "p": c}) for c in ("#F6E7C8", "#E8A0A8", "#A8D0C0", "#A8C0E0")], "#7A5A34", desce=1),
    "garimpo": lambda: varal([_peca(["..c..", ".cCc.", "ccCcc", ".cCc.", "..c.."], {"c": a, "C": tom(a, 0.6)}) for a in ("#46D8B8", "#F2C24A", "#B878E0")], "#8A8490"),
    "botequim": lambda: varal([_peca([".kk.", "yyyy", "yWyy", ".yy."], {"k": "#3A2A2A", "y": "#FFD24A", "W": "#FFFBE0"}),
                               _peca([".kk.", "rrrr", "rWrr", ".rr."], {"k": "#3A2A2A", "r": "#F2705A", "W": "#FFE8D8"}),
                               _peca([".kk.", "gggg", "gWgg", ".gg."], {"k": "#3A2A2A", "g": "#7AC88A", "W": "#EFFFE8"})], "#3A2A2A"),
    "mascate": lambda: varal([_peca([".yy.", "y..y", "y..y", ".yy.", ".rr.", ".rr."], {"y": "#F2C24A", "r": "#C8306A"}),
                              _peca([".yyy.", "ywwwy", "ywkwy", "ywwwy", ".yyy."], {"y": "#C8902E", "w": "#F6F0E0", "k": "#3A2A2A"}),
                              _peca(["..y..", ".yyy.", ".yyy.", "yyyyy", "..d.."], {"y": "#E8B23A", "d": "#7A4E1A"})], "#E8B23A"),
    "regatao": lambda: varal([_peca([".www..w", "wkwwwww", ".wwww.w"], {"w": "#C8D8E0", "k": "#1E2A3A"}), _peca([".rrr.", "rwwwr", "rwbwr", "rwwwr", ".rrr."], {"r": "#C8402E", "w": "#F6F4EC", "b": "#2E7AA8"})], "#D8C08A"),
    "benzedeira": lambda: varal([_folha("#6AA05A", "#F6F2FF"), _peca([".w.w.", "wwyww", ".www.", "w.g.w", "..g.."], {"w": "#FBF6F0", "y": "#F2C24A", "g": "#6AA05A"})], "#E8F0F4"),
}

LOJAS = {
    # cenário, toldo, (pano da janela, parede de fora, moldura, de tábua?)
    "bodega": (bodega, lambda: toldo("#2F7250", "#F2EAD6", barra="#E8B23A"), ("#2F7250", "#EAD9B0", "#8A5630")),
    "quitutes": (quitutes, lambda: toldo("#C8321E", estampa=lambda t: (chita(("#F2C24A", "#F6EEDC", "#E87A5A"))(t), renda()(t))), ("#C8321E", "#F6EEDC", "#F2EADC")),
    "racao": (racao, lambda: toldo("#2E5E9A", "#F2C24A", barra="#F6EEDC"), ("#2E5E9A", "#B07A46", "#6A4024", True)),
    "ferraria": (ferraria, lambda: toldo("#5A3A2A", "#6E4A34", barra="#F2802A"), ("#5A3A2A", "#6E6A7A", "#4A4A56")),
    "raizes": (raizes, lambda: toldo("#5E9A46", "#4A8238", barra="#F2E27A", faixa=8), ("#4E8A3E", "#DCE2B8", "#7A4E2A")),
    "armarinho": (armarinho, lambda: toldo("#2E8A8A", estampa=bolinhas("#F4EEE0"), barra="#E0506A"), ("#2E8A8A", "#F2DCC8", "#F6EEDC")),
    "olaria": (olaria, lambda: toldo("#C8643A", "#E0A070", barra="#F6EEDC", faixa=8), ("#A84E2E", "#E8C8A0", "#7A3E26")),
    "barbearia": (barbearia, lambda: toldo("#C8402E", "#F6F4EC", barra="#2E5E9A", faixa=8), ("#2E5E9A", "#DCEAEE", "#F6F4EC")),
    "cordel": (cordel, lambda: toldo("#F2B632", estampa=bolinhas("#8A4A1E", 10), barra="#C8402E"), ("#C8402E", "#F2C95A", "#7A4A2A")),
    "garimpo": (garimpo, lambda: toldo("#3E5A44", "#34503C", barra=LATAO), ("#3E5A44", "#8A5630", "#5A3A24", True)),
    "botequim": (botequim, lambda: toldo("#F6EEDC", estampa=xadrez("#C8321E")), ("#B83A34", "#F2D9B0", "#5A3420")),
    "benzedeira": (benzedeira, lambda: toldo("#F6F4EE", "#A8CCE0", estampa=renda("#FFFFFF")), ("#8ABAD8", "#F2F0E6", "#F6F2E6")),
    "mascate": (estrada, lambda: toldo("#8A2A4A", "#F2C24A", barra="#5A1A34"), None),
    "regatao": (rio, lambda: toldo("#2E7AA8", "#F6F4EC", barra="#C8402E"), None),
}


# ---------------------------------------------------------------- as peças em comum (textures/gui/sprites/loja)

TINTA, PAPEL = "#3A2420", "#F8EED6"


def papel(w, h, cor=PAPEL, contorno="#9A7448", canto=2):
    t = Tela(w, h)
    t.d.rounded_rectangle((0, 0, w - 1, h - 1), canto, fill=(*rgb(cor), 255), outline=(*rgb(contorno), 255))
    t.ret(canto, 1, w - 2 * canto, 1, tom(cor, 0.6))
    t.ret(canto, h - 2, w - 2 * canto, 1, tom(cor, -0.12))
    return t


def estante():
    """O fundo da prateleira: a moldura clara e as tábuas escuras em pé, com a sombra da moldura."""
    t = Tela(48, 48, "#4C2D1B")
    for i, x in enumerate(range(4, 44, 8)):
        c = tom("#54331F", (0, 0.05, -0.05, 0.03, -0.03)[i])
        t.ret(x, 4, 8, 40, c), t.ret(x, 4, 1, 40, tom(c, -0.4)), t.ret(x + 1, 4, 1, 40, tom(c, 0.08))
    for k in range(4):
        t.sombra(4, 4 + k, 40, 1, 80 - k * 20)
        t.sombra(4 + k, 4, 1, 40, 50 - k * 12)
    m = "#A06A3A"
    for a, c in enumerate((tom(m, -0.6), tom(m, 0.28), m, tom(m, -0.35))):
        t.d.rectangle((a, a, 47 - a, 47 - a), outline=(*rgb(c), 255))
    t.ret(1, 46, 46, 1, tom(m, -0.2)), t.ret(46, 1, 1, 46, tom(m, -0.2))
    for x, y in ((2, 2), (45, 2), (2, 45), (45, 45)):
        t.ponto(x, y, "#5A3A20")
    return t


def tabua():
    """A tábua onde as coisas ficam em pé: a parte de cima, onde elas pousam, e a frente."""
    m = "#B87C46"
    t = Tela(48, 8)
    t.ret(0, 0, 48, 3, tom(m, 0.22)), t.ret(0, 0, 48, 1, tom(m, -0.1)), t.ret(0, 3, 48, 4, m), t.ret(0, 3, 48, 1, tom(m, 0.38)), t.ret(0, 6, 48, 1, tom(m, -0.25)), t.ret(0, 7, 48, 1, tom(m, -0.65))
    for x, w in ((6, 9), (22, 6), (33, 10)):
        t.ret(x, 5, w, 1, tom(m, -0.16))
    for x in (0, 47):
        t.ret(x, 0, 1, 8, tom(m, -0.6))
    return t


def etiqueta():
    """O preço, no papel preso com uma tachinha na beira da tábua."""
    t = papel(24, 13)
    t.sombra(1, 11, 22, 1, 30, (120, 80, 40))
    return t


def oferta(cor):
    """O estouro de papel das ofertas de feira."""
    w, h = 34, 15
    t = Tela(w, h)
    pontas = []
    for i in range(36):
        a = 2 * math.pi * i / 36
        k = 1 if i % 2 == 0 else 0.80
        pontas.append((w / 2 - 0.5 + math.cos(a) * (w / 2 - 0.5) * k, h / 2 - 0.5 + math.sin(a) * (h / 2 - 0.5) * (k if i % 2 else 1)))
    t.poli(pontas, cor, tom(cor, -0.5))
    t.oval(4, 2, w - 5, h - 3, tom(cor, 0.12))
    return t


def caixote_de_feira():
    """A frente do caixote do que ela compra: a coisa aparece por cima da beira, e o preço vai pintado na tábua."""
    t = Tela(28, 14)
    m = "#A8703E"
    t.caixa(1, 0, 26, 7, tom(m, 0.06), -0.6), t.caixa(1, 7, 26, 7, tom(m, -0.06), -0.6)
    for x in (0, 25):
        t.caixa(x, 0, 3, 14, tom(m, 0.2), -0.6)
        for y in (3, 10):
            t.ponto(x + 1, y, "#4A3A30")
    return t


CARIMBO = ["....rr...", "...rrr...", "..rrkrr..", "..rrrrrr.", "r..rrr...", "rr.rrrr..", "rrrrrrrr.", ".rrrrrrr.", "..rrrrr..", "...r.r..."]


def carimbo(cor=None, ouro=False):
    t = Tela(12, 13)
    if ouro:
        t.oval(0, 0, 11, 12, "#F6D67A", "#B8822A")
    elif cor is None:
        t.oval(0, 0, 11, 12, "#EEDDB8", "#CDB488")
    if cor:
        t.desenho(1, 1, CARIMBO, {"r": cor, "k": PAPEL if not ouro else "#F6D67A"})
    return t


GRAO = [".ooooo.", "oyyyyyo", "oyWyyyo", "oyyyydo", "oyyyydo", ".oyydo.", ".owwwo.", "..ooo.."]
GRAO_CORES = {"o": "#8A5210", "y": "#F8C234", "W": "#FFF4C0", "d": "#DE9A1E", "w": "#FFF2D0"}
MOCHILA = ["..mmm..", ".m...m.", "mmmmmmm", "mlllllm", "mddyddm", "mlllllm", "mlllllm", ".mmmmm."]
LUA = ["...ll..", "..ll...", ".lll...", ".lll...", ".llll.l", "..llll.", "...ll.."]
SOL = ["....o....", ".o..o..o.", "..ooooo..", "..oyyyo..", "ooyyyyyoo", "..oyyyo..", "..ooooo..", ".o..o..o.", "....o...."]
SETAS = ["......a......", ".....aaa.....", "aaaaaaaaaa...", "......aaa....", "......a......", "......b......", "....bbb......", "...bbbbbbbbbb", ".....bbb.....", "......b......"]


def balao():
    return papel(24, 24, "#FFF8E6", "#6A4A2E", 4)


def rabo():
    """O bico do balão, para a boca de quem fala."""
    t = Tela(9, 11)
    for i in range(9):
        a = round(i * 0.62)
        for y in range(5 - a // 1 if a < 5 else 0, 5 + a // 2 + 1):
            t.ponto(i, y, "#FFF8E6")
    for i in range(9):
        a = round(i * 0.62)
        t.ponto(i, 5 - a, "#6A4A2E"), t.ponto(i, 5 + a // 2 + 1, "#6A4A2E")
    t.ponto(0, 5, "#6A4A2E")
    return t


def lousa():
    t = Tela(32, 32, "#2C4038")
    r = random.Random(2)
    for _ in range(60):
        x, y = r.randint(3, 28), r.randint(3, 28)
        t.ret(x, y, r.randint(1, 4), 1, tom("#2C4038", r.choice((0.06, -0.08))))
    for a, c in enumerate(("#4E3018", "#C89058", "#A06A3A")):
        t.d.rectangle((a, a, 31 - a, 31 - a), outline=(*rgb(c), 255))
    t.sombra(3, 3, 26, 1, 70), t.sombra(3, 3, 1, 26, 50)
    return t


def rendado():
    """A toalha da Benzedeira: o pano branco com bico de renda azul."""
    t = Tela(32, 14)
    for x in range(32):
        fundo = 9 + round(3 * abs(math.sin(math.pi * (x + 0.5) / 8)))
        for y in range(fundo + 1):
            if not (x % 8 in (3, 4) and y == 8):
                t.ponto(x, y, "#FBF8F0" if y not in (3, 4) else ("#8ABAD8" if (x + y) % 2 else "#FBF8F0"))
        t.ponto(x, fundo + 1, "#A8B4C0")
    return t


def xilo(qual):
    """As notícias do barbeiro, em xilogravura: tinta escura no papel, com os riscos da goiva."""
    t = Tela(68, 50)
    k = TINTA

    def capim(x, y, h, n, lado=0):
        for i in range(n):
            px = x + i * 3
            t.linha([(px, y), (px + (i % 3 - 1) * 2 + lado, y - h + (i * 5) % 6)], k, 2)

    def risco(*pontos):
        t.linha([*pontos], PAPEL)

    if qual == "galeto":
        t.desenho(55, 2, ["..kkkkk..", ".kkkkkkk.", "kkk...kkk", "kk.....kk", "......kkk", ".....kkk.", "....kkk..", "...kkk...", "...kk....", ".........", "...kk....", "...kk...."], {"k": k})
        t.oval(17, 19, 41, 40, k)  # o galeto de costas para a gente, escondido no mato
        t.poli([(34, 32), (33, 14), (39, 9), (45, 12), (46, 20), (41, 32)], k), t.poli([(45, 13), (51, 16), (45, 18)], k)
        for x, y in ((36, 9), (39, 6), (42, 8)):
            t.oval(x - 2, y - 2, x + 2, y + 3, k)
        t.poli([(20, 32), (8, 24), (5, 12), (11, 9), (12, 18), (16, 7), (19, 8), (19, 18), (24, 12), (27, 20)], k)
        t.oval(40, 12, 43, 15, PAPEL), t.ponto(41, 13, k), t.ponto(42, 14, k)
        risco((10, 13), (13, 25)), risco((17, 11), (18, 25)), risco((23, 26), (33, 27)), risco((22, 30), (34, 31)), risco((25, 34), (35, 34)), risco((36, 20), (43, 21)), risco((36, 24), (42, 25))
        capim(1, 49, 17, 9), capim(24, 49, 12, 7), capim(42, 49, 19, 9)
        t.ret(0, 47, 68, 3, k)
    elif qual == "mestre":
        t.oval(54, 1, 64, 11, k), t.oval(58, -1, 67, 8, PAPEL)  # a lua
        for x, y in ((47, 4), (43, 13), (65, 19), (3, 6)):
            t.linha([(x - 1, y), (x + 1, y)], k), t.linha([(x, y - 1), (x, y + 1)], k)
        t.ret(5, 37, 20, 10, k), risco((7, 40), (22, 40)), risco((9, 43), (24, 43))  # sentado no toco, de poncho
        t.poli([(11, 21), (23, 20), (28, 27), (30, 37), (4, 37), (7, 27)], k)
        t.poli([(16, 33), (35, 33), (36, 45), (31, 45), (30, 38), (16, 38)], k), t.ret(31, 44, 9, 3, k)
        risco((9, 29), (25, 29)), risco((7, 33), (27, 33))
        for x in range(6, 30, 3):
            t.ponto(x, 36, PAPEL)
        t.ret(12, 10, 12, 11, k), t.ret(16, 11, 7, 6, PAPEL), t.ret(23, 13, 2, 3, PAPEL), t.ponto(21, 13, k), t.ret(18, 17, 3, 1, PAPEL)  # a cabeça de lado, com barba
        t.ret(5, 8, 24, 2, k), t.ret(4, 7, 2, 2, k), t.ret(28, 7, 2, 2, k), t.poli([(12, 8), (13, 2), (22, 2), (24, 8)], k), risco((12, 6), (23, 6))
        t.poli([(24, 17), (31, 17), (37, 13), (40, 5), (46, 9), (42, 18), (34, 23), (24, 20)], k), t.poli([(28, 19), (33, 19), (39, 15), (42, 9), (43, 10), (40, 17), (34, 21)], PAPEL)  # tocando o berrante
        t.linha([(19, 25), (28, 28), (33, 22)], k, 3), risco((20, 27), (28, 30), (30, 28))
        t.poli([(44, 45), (46, 37), (49, 40), (52, 27), (57, 38), (60, 34), (63, 45)], k), t.poli([(49, 45), (52, 37), (55, 41), (57, 45)], PAPEL)  # a fogueira dele
        t.linha([(42, 47), (65, 43)], k, 3), t.linha([(42, 43), (65, 47)], k, 3)
        t.ponto(50, 23, k), t.ponto(56, 25, k), t.ponto(60, 29, k)
        t.ret(0, 48, 68, 2, k)
    else:
        t.oval(48, 1, 60, 13, k), t.oval(50, 3, 58, 11, PAPEL)
        for x, y, w, h in ((3, 26, 18, 20), (23, 30, 15, 16), (42, 27, 20, 19)):  # as casas
            t.ret(x, y, w, h, k), t.poli([(x - 3, y), (x + w // 2, y - 10), (x + w + 2, y)], k), t.ret(x + 3, y + 4, 4, 5, PAPEL), t.ret(x + w - 7, y + 7, 5, h - 7, PAPEL), t.ret(x + 5, y + 4, 1, 5, k)
            risco((x + 1, y - 2), (x + w - 1, y - 2)), risco((x + 4, y - 5), (x + w - 5, y - 5))
        t.linha([(32, 24), (31, 9)], k, 2)  # o coqueiro
        for a in range(6):
            g = a * math.pi / 3 + 0.35
            t.linha([(31, 8), (31 + round(math.cos(g) * 7), 7 + round(math.sin(g) * 4)), (31 + round(math.cos(g) * 10), 11 + round(math.sin(g) * 4))], k, 2)
        t.poli([(28, 49), (40, 49), (37, 46), (31, 46)], PAPEL), t.ret(0, 46, 28, 4, k), t.ret(41, 46, 27, 4, k)
    return t


def historia():
    """O folheto aberto do cordelista, com o galeto na página e a pena de escrever."""
    t = Tela(48, 34)
    t.sombra(3, 28, 42, 5, 70)
    t.poli([(2, 6), (22, 9), (22, 31), (2, 28)], "#F6E7C8", "#7A5634"), t.poli([(44, 6), (24, 9), (24, 31), (44, 28)], "#FBF2DC", "#7A5634")
    t.ret(22, 9, 2, 22, "#B8906A")
    t.desenho(6, 11, ["....k....", "...kkk...", "..kkk....", "k..kkk...", "kkkkkkk..", ".kkkkkk..", "..kkkk...", "...k.k..."], {"k": TINTA})
    for y in (22, 25):
        t.linha([(5, y), (18, y + 2)], "#A88A66")
    for i, y in enumerate((13, 16, 19, 22, 25)):
        t.linha([(27, y + 1), (40 - i % 2 * 4, y - 1)], "#A88A66")
    t.linha([(30, 26), (44, 4)], "#C8402E", 2), t.linha([(33, 20), (45, 2)], "#F2705A"), t.linha([(28, 29), (30, 26)], TINTA)
    return t


def galinha(cheio, abre):
    """O Papo: a galinha guarda-grãos. O papo dela cresce com o que há guardado. Olha para a direita, para a loja."""
    velho, itens.N = itens.N, 48
    try:
        i = itens.Item("papo")
        corpo, claro, escuro = "#D8894A", "#F6C98A", "#8A4224"
        r = (3.5, 6.5, 8.5, 10.5, 12.5)[cheio]
        sobe = (0, 0, 0.5, 1, 1.5)[cheio]
        for (x0, y0), (x1, y1), g, c in (((12, 29), (3, 15), 3.2, escuro), ((13, 28), (8, 11), 3.2, "#A8542C"), ((15, 28), (14, 10), 3.0, escuro)):  # o rabo
            i.cano([(x0, y0), ((x0 + x1) / 2 - 1, (y0 + y1) / 2), (x1, y1)], lambda s, a=g: a * (1 - 0.35 * s), c)
        for x in (18, 25):  # os pés
            i.cano([(x, 38), (x, 44)], 1.1, "#F2A02E"), i.cano([(x - 2, 45), (x + 4, 45)], 1.0, "#F2A02E")
        i.bola(20, 30, 13.5, 11, corpo)
        i.cano([(26, 27), (30, 19), (31, 13)], lambda s: 7 - 2.2 * s, corpo)  # o pescoço
        i.bola(27 + r * 0.42, 30 - r * 0.24 - sobe, r, r * 0.98, claro)  # o papo
        if cheio:
            cx, cy = 27 + r * 0.42, 30 - r * 0.24 - sobe
            sorte = random.Random(3)
            for _ in range((0, 5, 9, 15, 24)[cheio]):  # os grãos aparecendo por baixo das penas
                a, d = sorte.uniform(0, 6.28), sorte.uniform(0, 0.72) * r
                x, y = round(cx + math.cos(a) * d), round(cy + math.sin(a) * d)
                i.ponto(x, y, "#F2B02A"), i.ponto(x + 1, y, "#FFDC6A"), i.ponto(x, y + 1, "#C8821E")
        i.bola(31, 11, 6.2, 5.8, corpo)  # a cabeça
        for x, y, q in ((27, 5, 2.2), (30.5, 3.6, 2.6), (34, 5, 2.1)):  # a crista
            i.bola(x, y, q, q + 0.5, "#D8342A")
        if abre:
            i.placa([(36, 9), (43, 7), (37, 12)], "#F2A02E", chanfro=1), i.placa([(36, 12), (42, 16), (35, 15)], "#D8841E", chanfro=1)
        else:
            i.placa([(36, 9), (43.5, 12), (36, 14.5)], "#F2A02E", chanfro=1.2)
        i.bola(35.5, 17 + (1 if abre else 0), 1.8, 2.8, "#D8342A")  # a barbela
        i.cano([(12, 27), (18, 33), (24, 31)], lambda s: 5.2 - 3 * s, "#B8622E")  # a asa
        for x, y in ((14, 30), (17, 33), (20, 34)):
            i.linha(x, y, x + 3, y + 1, "#8A4224")
        i.ponto(32, 9, "#2A1612").ponto(33, 9, "#2A1612").ponto(32, 10, "#2A1612").ponto(33, 10, "#2A1612").ponto(32, 9, "#FFFFFF")
        i.ponto(29, 12, "#F2A08A").ponto(30, 12, "#F2A08A")
        i.contornar("#4A2214")
        return i.imagem()
    finally:
        itens.N = velho


def touca():
    """A touca de dormir de quem atende de noite (a textura do modelo block/touca)."""
    t = Tela(16, 16, "#F2EEE0")
    for y in range(16):
        for x in range(16):
            t.ponto(x, y, tom("#5A8AC8" if (x // 2 + y // 4) % 2 else "#F2EEE0", 0.06 if y % 4 == 0 else 0))
    t.ret(0, 12, 16, 4, "#F6F2E6"), t.ret(0, 12, 16, 1, "#FFFFFF"), t.ret(0, 15, 16, 1, "#C8C4B8")
    return t


NOVE = {"estante": 5, "etiqueta": 3, "balao": 6, "lousa": 5}
LADO_A_LADO = {"tabua": {"left": 2, "right": 2, "top": 0, "bottom": 0}}
PECAS = {
    "estante": estante, "tabua": tabua, "etiqueta": etiqueta, "caixote": caixote_de_feira, "balao": balao, "rabo": rabo, "lousa": lousa, "rendado": rendado, "historia": historia,
    "oferta": lambda: oferta("#D8342A"), "terra": lambda: oferta("#3E8A4A"), "fregues": lambda: oferta("#B8761E"), "xepa": lambda: oferta("#D86A1E"),
    "carimbo_falta": lambda: carimbo(), "carimbo": lambda: carimbo("#B8342A"), "carimbo_ouro_falta": lambda: carimbo(ouro=True), "carimbo_ouro": lambda: carimbo("#A82A22", True),
    "noticia_galeto": lambda: xilo("galeto"), "noticia_mestre": lambda: xilo("mestre"), "noticia_vila": lambda: xilo("vila"),
}


def desenhinho(linhas, cores):
    t = Tela(len(linhas[0]), len(linhas))
    t.desenho(0, 0, linhas, cores)
    return t


PECAS["grao"] = lambda: desenhinho(GRAO, GRAO_CORES)
PECAS["mochila"] = lambda: desenhinho(MOCHILA, {"m": "#6A3E22", "l": "#C88A4E", "d": "#9A6438", "y": "#FFD24A"})
PECAS["lua"] = lambda: desenhinho(LUA, {"l": "#8A7AA8"})
PECAS["hoje"] = lambda: desenhinho(SOL, {"o": "#E8921E", "y": "#FFDC5A"})
PECAS["trocar"] = lambda: desenhinho(SETAS, {"a": "#FFC23D", "b": "#E8A06A"})


def pecas():
    pasta = SAIDA.parent / "sprites/loja"
    pasta.mkdir(parents=True, exist_ok=True)
    for nome, faz in PECAS.items():
        im = faz().im
        im.save(pasta / f"{nome}.png", optimize=True)
        borda = NOVE.get(nome) or LADO_A_LADO.get(nome)
        if borda:
            regra = {"type": "nine_slice", "width": im.width, "height": im.height, "border": borda}
            (pasta / f"{nome}.png.mcmeta").write_text(json.dumps({"gui": {"scaling": regra}}) + "\n", encoding="utf-8")
    for cheio in range(5):
        for abre in (False, True):
            galinha(cheio, abre).save(pasta / f"papo_{'abre_' if abre else ''}{cheio}.png", optimize=True)
    touca().im.save(SAIDA.parents[1] / "block/touca.png", optimize=True)


def loja(nome):
    fundo, pano, casa = LOJAS[nome]
    folha = Tela(256, 256)
    folha.colar(fundo(), 0, 0)
    folha.colar(fundo(noite=True) if casa is None else janela(*casa, **{"semente": len(nome)}), 128, 0)
    folha.colar(pano(), 0, 128)
    folha.colar(ENFEITE[nome](), 0, 160)
    return folha.im


def salvar(im, nome):
    a = SAIDA / f"{nome}.png"
    a.parent.mkdir(parents=True, exist_ok=True)
    im.save(a, optimize=True)


if __name__ == "__main__":
    pedidos = sys.argv[1:] or [*LOJAS, "pecas"]
    for nome in pedidos:
        salvar(loja(nome), nome) if nome in LOJAS else pecas()
    print(len(pedidos), "desenhos em", SAIDA)
