"""Gravuras dos lugares onde cada Mestre acampa (Galetário, fita "Plumas"; ideias 19 e 20).

Onze desenhos no traço de gravura antiga, em tinta sépia sobre o papel do livro (o fundo é transparente): um por Mestre,
conforme os biomas dele em galetocraft_dados/aprendizado.json, o da fumaça da fogueira, que abre a página, e o da
Noite dos Mestres (cartão 23), que aparece com o estandarte completo.

Cada desenho é feito em tamanho grande com linhas de buril (a sombra é a linha que engrossa), reduzido e passado para
quatro tons de tinta. Para mudar um lugar, mexa na função dele e rode de novo.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/plumas/lugar_<id>.png (156×100)
Uso: python3 ferramentas/gerar_lugares.py            (todos)
     python3 ferramentas/gerar_lugares.py mare       (só esse)
"""
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

SAIDA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/plumas"
L, A = 156, 100
# quantos pontos do desenho grande viram um pixel do livro
S = 6
# do traço mais claro (longe) ao mais escuro (perto); o papel é transparente
TINTAS = [(190, 158, 110), (150, 114, 70), (104, 70, 38), (56, 33, 18)]


class Gravura:
    """Uma chapa: 1 = papel, 0 = tinta cheia. As medidas são sempre em pixels do livro."""

    def __init__(self, semente):
        self.p = np.ones((A * S, L * S), dtype=np.float32)
        self.y, self.x = np.mgrid[0:A * S, 0:L * S].astype(np.float32) / S
        self.r = random.Random(semente)
        self.n = np.random.default_rng(semente)

    # ---- formas
    def poli(self, pontos):
        im = Image.new("1", (L * S, A * S))
        ImageDraw.Draw(im).polygon([(x * S, y * S) for x, y in pontos], fill=1)
        return np.array(im)

    def elipse(self, cx, cy, rx, ry=None):
        return ((self.x - cx) / rx) ** 2 + ((self.y - cy) / (ry or rx)) ** 2 <= 1

    def abaixo(self, f):
        """Tudo o que está abaixo da linha y = f(x)."""
        return self.y >= f(self.x)

    # ---- tinta
    def limpar(self, m):
        self.p[m] = 1

    def tinta(self, m, forca=1.0):
        self.p[m] = np.minimum(self.p[m], 1 - forca)

    def buril(self, m, tom, ang, passo=2.6, forca=1.0, onda=0.0, compr=17.0):
        """Linhas paralelas dentro da máscara. A grossura de cada uma acompanha o tom (0 = papel, 1 = cheio)."""
        a = math.radians(ang)
        d = -self.x * math.sin(a) + self.y * math.cos(a)
        ao_longo = self.x * math.cos(a) + self.y * math.sin(a)
        if onda:
            d = d + onda * np.sin(ao_longo / compr * 2 * math.pi + np.floor(d / passo) * 1.7)
        fase = np.abs((d / passo) % 1 - 0.5) * 2  # 0 no meio da linha, 1 entre duas
        t = np.broadcast_to(np.asarray(tom, dtype=np.float32), self.p.shape)
        self.tinta(m & (fase < t) & (t > 0.06), forca)

    def curvas(self, m, tom, campo, passo=2.6, forca=1.0):
        """Linhas que seguem um campo qualquer (as curvas de nível dele), com a grossura do tom."""
        fase = np.abs((campo / passo) % 1 - 0.5) * 2
        t = np.broadcast_to(np.asarray(tom, dtype=np.float32), self.p.shape)
        self.tinta(m & (fase < t) & (t > 0.06), forca)

    def pontilhar(self, m, quantos, r0=0.25, r1=0.5, forca=1.0):
        ys, xs = np.nonzero(m)
        if len(ys) == 0:
            return
        for k in self.n.integers(0, len(ys), quantos):
            self.ponto(xs[k] / S, ys[k] / S, self.r.uniform(r0, r1), forca)

    def ponto(self, x, y, r, forca=1.0):
        x0, x1, y0, y1 = (int(max(0, v)) for v in ((x - r) * S - 1, (x + r) * S + 2, (y - r) * S - 1, (y + r) * S + 2))
        parte = (self.x[y0:y1, x0:x1] - x) ** 2 + (self.y[y0:y1, x0:x1] - y) ** 2 <= r * r
        j = self.p[y0:y1, x0:x1]
        j[parte] = np.minimum(j[parte], 1 - forca)

    def traco(self, pontos, g0=0.6, g1=None, forca=1.0, papel=False):
        """Traço de grossura variável por uma lista de pontos (g0 no começo, g1 no fim). papel = risca em branco."""
        g1 = g0 if g1 is None else g1
        im = Image.new("1", (L * S, A * S))
        d = ImageDraw.Draw(im)
        tam = [0.0]
        for (x0, y0), (x1, y1) in zip(pontos, pontos[1:]):
            tam.append(tam[-1] + math.hypot(x1 - x0, y1 - y0))
        total = max(tam[-1], 1e-6)
        for i, ((x0, y0), (x1, y1)) in enumerate(zip(pontos, pontos[1:])):
            n = max(2, int((tam[i + 1] - tam[i]) * S / 2))
            for k in range(n + 1):
                t = k / n
                g = g0 + (g1 - g0) * (tam[i] + (tam[i + 1] - tam[i]) * t) / total
                x, y, r = (x0 + (x1 - x0) * t) * S, (y0 + (y1 - y0) * t) * S, g * S / 2
                d.ellipse((x - r, y - r, x + r, y + r), fill=1)
        m = np.array(im)
        if papel:
            self.limpar(m)
        else:
            self.tinta(m, forca)

    def contorno(self, pontos, g=0.7, forca=1.0, fechar=True):
        self.traco(list(pontos) + ([pontos[0]] if fechar else []), g, g, forca)

    # ---- fim
    def salvar(self, nome, vinheta=True):
        q = self.p.reshape(A, S, L, S).mean(axis=(1, 3))
        im = Image.new("RGBA", (L, A), (0, 0, 0, 0))
        for y in range(A):
            for x in range(L):
                t = 1 - q[y, x]
                k = 0 if t < 0.2 else 1 if t < 0.4 else 2 if t < 0.62 else 3 if t < 0.84 else 4
                if k:
                    im.putpixel((x, y), TINTAS[k - 1] + (255,))
        if vinheta:
            moldura(im)
        SAIDA.mkdir(parents=True, exist_ok=True)
        im.save(SAIDA / f"lugar_{nome}.png")
        return im


def moldura(im):
    """Filete duplo da prancha: um fio fora, um respiro de papel e um fio grosso dentro, com os cantos cortados."""
    for x in range(L):
        for y in range(A):
            d = min(x, y, L - 1 - x, A - 1 - y)
            if d == 0:
                im.putpixel((x, y), TINTAS[2] + (255,))
            elif d in (1, 2):
                im.putpixel((x, y), (0, 0, 0, 0))
            elif d == 3:
                im.putpixel((x, y), TINTAS[3] + (255,))
    for cx, cy, sx, sy in ((0, 0, 1, 1), (L - 1, 0, -1, 1), (0, A - 1, 1, -1), (L - 1, A - 1, -1, -1)):
        for a in range(6):
            for b in range(6):
                q = (cx + sx * a, cy + sy * b)
                if a + b < 4:
                    im.putpixel(q, (0, 0, 0, 0))
                elif a + b == 4:
                    im.putpixel(q, TINTAS[2] + (255,))
                elif a + b < 8:
                    im.putpixel(q, (0, 0, 0, 0))
                elif a + b == 8:
                    im.putpixel(q, TINTAS[3] + (255,))


def bezier(*p, n=24):
    """Curva de Bézier de 3 ou 4 pontos em n pedaços."""
    out = []
    for i in range(n + 1):
        t, q = i / n, list(p)
        while len(q) > 1:
            q = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t) for a, b in zip(q, q[1:])]
        out.append(q[0])
    return out


def ondular(x, *termos):
    """Soma de senos: (altura, comprimento, fase)."""
    return sum(h * np.sin(x / c * 2 * math.pi + f) for h, c, f in termos)


def passo_suave(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ---------------------------------------------------------------------------------------------------- céus e peças

def ceu(g, ate, tom0=0.42, tom1=0.05, passo=2.6, forca=0.55, m=None):
    """Céu de gravura: riscas deitadas que afinam até sumir perto do horizonte."""
    onde = g.y < ate
    if m is not None:
        onde &= m
    g.buril(onde, tom0 + (tom1 - tom0) * g.y / ate, 0, passo, forca, onda=0.25, compr=60)


def nuvem(g, cx, cy, esc, forca=0.8, sombra=0.5):
    bolas = [(-9, 1, 4.6), (-4, -2.4, 5.6), (2.5, -3.4, 6.2), (8.5, -0.6, 4.8), (13, 1.6, 3.2), (-13, 2.2, 2.8)]
    m = np.zeros_like(g.p, dtype=bool)
    for bx, by, br in bolas:
        m |= g.elipse(cx + bx * esc, cy + by * esc, br * esc)
    m &= g.y < cy + 3.4 * esc
    borda = np.zeros_like(m)
    for bx, by, br in bolas:
        c = g.elipse(cx + bx * esc, cy + by * esc, br * esc + 0.35)
        borda |= c
    borda &= g.y < cy + 3.7 * esc
    g.limpar(borda)
    g.tinta(borda & ~m, forca)
    for bx, by, br in bolas[:5]:
        arco = [(cx + bx * esc + math.cos(a) * br * esc, cy + by * esc + math.sin(a) * br * esc)
                for a in np.linspace(-2.6, -0.5, 14)]
        g.traco(arco, 0.45, 0.45, forca)
    g.buril(m, sombra * passo_suave(cy - 2 * esc, cy + 3.4 * esc, g.y), 0, 1.9, forca * 0.8)


def tufo(g, x, y, h, inclina=0.0, n=5, forca=1.0):
    """Touceira de capim."""
    for i in range(n):
        f = (i - (n - 1) / 2) / max(1, n - 1)
        px = x + f * h * 1.1 + inclina * h
        g.traco(bezier((x + f * 1.4, y), (x + f * h * 0.5 + inclina * h * 0.3, y - h * 0.6), (px, y - h * (1 - abs(f) * 0.5)), n=8),
                0.7, 0.25, forca)


def pedra(g, cx, cy, rx, ry, forca=1.0, semente=0):
    """Pedra facetada, com a luz vindo da esquerda."""
    r = random.Random(semente * 7919 + int(cx * 31 + cy * 17))
    n = 9
    pts = []
    for i in range(n):
        a = math.pi + math.pi * i / (n - 1)
        k = r.uniform(0.86, 1.08)
        pts.append((cx + math.cos(a) * rx * k, cy + math.sin(a) * ry * k))
    m = g.poli(pts)
    g.limpar(m)
    topo = (cx - rx * 0.1 + r.uniform(-0.1, 0.1) * rx, cy - ry * r.uniform(0.5, 0.62))
    sombra = g.poli([topo, pts[n // 2 + 1], *pts[n // 2 + 2:], (cx + rx * 0.1, cy)])
    g.buril(m & sombra, 0.72, 62, 1.7, forca)
    g.buril(m & ~sombra & (g.y > cy - ry * 0.45), 0.3, 20, 2.0, forca * 0.7)
    g.contorno(pts, 0.7, forca)
    g.traco([topo, pts[n // 2 + 1]], 0.4, 0.4, forca)
    g.traco([topo, (cx + rx * 0.1, cy)], 0.5, 0.3, forca)
    g.traco([topo, pts[2]], 0.35, 0.3, forca)


# ---------------------------------------------------------------------------------------------------- os lugares

def braseiro():
    """Deserto e terra vermelha: mesas de pedra em camadas, mandacarus e um sol de cordel."""
    g = Gravura(1)
    sx, sy = 112, 27
    ang = np.arctan2(g.y - sy, g.x - sx)
    dist = np.hypot(g.x - sx, g.y - sy)
    # raios: riscas que saem do sol e afinam com a distância
    raio = np.abs((ang / (2 * math.pi) * 44) % 1 - 0.5) * 2
    g.tinta((g.y < 66) & (dist > 19) & (raio < 0.44 - dist / 330), 0.5)
    # o sol: coroa de pontas, disco e rosto sereno
    for i in range(16):
        a = i / 16 * 2 * math.pi
        r1, meia = (18.5, 0.17) if i % 2 == 0 else (15.5, 0.12)
        pts = [(sx + math.cos(a - meia) * 11.4, sy + math.sin(a - meia) * 11.4), (sx + math.cos(a) * r1, sy + math.sin(a) * r1),
               (sx + math.cos(a + meia) * 11.4, sy + math.sin(a + meia) * 11.4)]
        g.limpar(g.poli(pts))
        g.contorno(pts, 0.55, 0.95)
        g.tinta(g.poli([pts[1], pts[2], (sx + math.cos(a) * 11.4, sy + math.sin(a) * 11.4)]), 0.8)
    g.limpar(g.elipse(sx, sy, 10.4))
    g.tinta(g.elipse(sx, sy, 10.6) & ~g.elipse(sx, sy, 9.7), 1)
    g.tinta(g.elipse(sx, sy, 8.8) & ~g.elipse(sx, sy, 8.4), 0.7)
    for lado in (-1, 1):
        g.traco(bezier((sx + lado * 5.4, sy - 2.6), (sx + lado * 3.4, sy - 4.0), (sx + lado * 1.7, sy - 2.4)), 0.7, 0.6)
        g.traco(bezier((sx + lado * 5.0, sy - 0.7), (sx + lado * 3.4, sy + 0.5), (sx + lado * 2.0, sy - 0.7)), 0.6, 0.6)
    g.traco([(sx, sy - 2.2), (sx - 0.8, sy + 2.2), (sx + 0.7, sy + 2.4)], 0.5, 0.5)
    g.traco(bezier((sx - 3.2, sy + 4.0), (sx, sy + 6.2), (sx + 3.2, sy + 4.0)), 0.7, 0.7)

    def mesa(x0, x1, topo, base, forca, sem):
        """Mesa de pedra: topo reto, parede em camadas e saia de cascalho; a luz vem da direita."""
        r = random.Random(sem)
        esq, dire, n = [], [], 7
        for i in range(n + 1):
            t = i / n
            saia = max(0, t - 0.55) ** 1.5 * (x1 - x0) * 0.75
            esq.append((x0 - saia + r.uniform(-0.8, 0.8), topo + (base - topo) * t))
            dire.append((x1 + saia + r.uniform(-0.8, 0.8), topo + (base - topo) * t))
        pts = esq + dire[::-1]
        m = g.poli(pts)
        g.limpar(m)
        largura = x1 - x0
        luz = passo_suave(x0 + largura * 0.25, x0 + largura * 0.95, g.x + (g.y - topo) * 0.12)
        g.buril(m, (0.78 - 0.66 * luz), 84, 2.0, forca, onda=0.35, compr=13)
        for i in range(1, n):
            y = topo + (base - topo) * (i / n) ** 0.9
            faixa = m & (np.abs(g.y - y - ondular(g.x, (0.4, 11, i), (0.3, 5, i * 2))) < (0.75 if i % 2 else 0.4))
            g.limpar(faixa) if i % 3 == 0 else g.tinta(faixa, forca)
        g.contorno(pts, 0.8, forca)
        g.traco([esq[0], dire[0]], 1.0, 1.0, forca)

    mesa(130, 150, 46, 66, 0.55, 5)
    mesa(40, 82, 28, 70, 0.92, 4)
    mesa(88, 97, 44, 69, 0.75, 9)

    # dunas: a crista separa o lado do sol (papel limpo) do lado da sombra (riscas que descem a ladeira)
    def duna(f, forca, crista, sombra, passo=2.8):
        m = g.abaixo(f)
        g.limpar(m)
        for cx, larg in sombra:
            d = g.y - f(g.x)
            lado = m & (g.x > cx + d * 0.9) & (g.x < cx + larg - d * 0.5)
            g.curvas(lado, 0.62 - d / 40, g.x * 0.62 + d * 0.9, passo, forca)
            pe = [(cx + k * 0.9 * 1.0, float(f(np.float32(cx))) + k) for k in np.linspace(0, 12, 14)]
            g.traco(pe, 0.7, 0.3, forca)
        g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], crista, crista, forca)
        return m

    f1 = lambda x: 66 + ondular(x, (2.4, 90, 0.6), (0.8, 37, 2))
    m1 = duna(f1, 0.7, 0.8, [(28, 26), (84, 30)], 2.8)
    for k in (3.5, 6.5, 9.5):
        for x0 in range(0, L, 26):
            a = x0 + g.r.uniform(-6, 6)
            g.traco([(x, float(f1(np.float32(x))) + k + 0.5 * math.sin(x / 6)) for x in np.linspace(a, a + 14, 9)], 0.35, 0.35, 0.6)
    f2 = lambda x: 79 - 7.0 * np.exp(-((x - 44) / 24) ** 2) - 4.5 * np.exp(-((x - 121) / 20) ** 2)
    duna(f2, 0.92, 1.0, [(44, 44), (121, 34)], 2.8)
    # marcas do vento na areia limpa
    for x0, y0, c in ((28, 80, 12), (24, 84, 16), (92, 81, 12), (98, 85, 14), (104, 78, 9)):
        g.traco([(x, y0 + 0.7 * math.sin((x - x0) / 2.6)) for x in np.linspace(x0, x0 + c, 24)], 0.4, 0.4, 0.75)
    # chão rachado na frente
    f3 = lambda x: 89 + ondular(x, (0.8, 70, 1))
    g.limpar(g.abaixo(f3))
    g.traco([(x, float(f3(np.float32(x)))) for x in np.linspace(0, L, 60)], 0.8, 0.8)
    for x, y, c in ((36, 93, 9), (50, 97, 8), (112, 93, 10), (124, 97, 9), (66, 91, 5), (150, 92, 6)):
        a = (x + c * 0.5, y + g.r.uniform(-1.2, 1.2))
        g.traco([(x - c * 0.6, y + 1.0), (x, y), a, (x + c, y + 0.8)], 0.5, 0.45)
        g.traco([(x, y), (x + 1.5, y - 1.8)], 0.5, 0.4)
        g.traco([a, (a[0] + 2.2, a[1] + 2.4)], 0.5, 0.4)

    def mandacaru(x, base, alto, esc=1.0):
        """Mandacaru: tronco e braços com as quinas riscadas em branco."""
        def haste(pts, larg):
            g.traco(pts, larg * esc + 1.6, larg * esc + 1.2, 1, papel=True)
            g.traco(pts, larg * esc, larg * esc * 0.86)
            if esc > 0.8:
                for k in (-0.2, 0.2):
                    g.traco([(px + k * larg * esc, py) for px, py in pts], 0.6, 0.5, papel=True)
        haste([(x, base), (x - 0.4 * esc, base - alto * 0.5), (x, base - alto)], 6.4)
        haste(bezier((x + 2.4 * esc, base - alto * 0.34), (x + 11 * esc, base - alto * 0.32), (x + 10.6 * esc, base - alto * 0.5), (x + 10.6 * esc, base - alto * 0.8)), 4.6)
        haste(bezier((x - 2.4 * esc, base - alto * 0.48), (x - 10.6 * esc, base - alto * 0.47), (x - 10 * esc, base - alto * 0.6), (x - 10 * esc, base - alto * 0.94)), 4.4)
        for i in range(8):
            yy = base - alto * (0.12 + 0.11 * i)
            g.traco([(x - 3.0 * esc, yy), (x - 5.0 * esc, yy - 1.0 * esc)], 0.55, 0.4)
            g.traco([(x + 3.0 * esc, yy - 1), (x + 5.0 * esc, yy - 2.0 * esc)], 0.55, 0.4)
        for a in (-155, -122, -90, -58, -25):  # a flor, no alto
            r = math.radians(a)
            g.traco([(x, base - alto - 2.4 * esc), (x + math.cos(r) * 4 * esc, base - alto - 2.4 * esc + math.sin(r) * 4 * esc)], 0.9, 0.5)

    mandacaru(20, 96, 47, 1.05)
    mandacaru(140, 90, 22, 0.6)
    for x, y, h in ((60, 92, 8), (104, 91, 6)):  # mato seco
        for a in range(-66, 67, 22):
            r = math.radians(a - 90)
            g.traco([(x, y), (x + math.cos(r) * h * 0.6, y + math.sin(r) * h * 0.6), (x + math.cos(r + 0.25) * h, y + math.sin(r + 0.25) * h)], 0.6, 0.4)
    pedra(g, 80, 96, 7, 6, semente=2)
    pedra(g, 90, 97, 4.4, 3.4, semente=5)
    return g.salvar("braseiro")


def folhagem(g, cx, cy, rx, ry, forca=1.0, luz=(-0.5, -0.7), folha=2.6, semente=0, claro=0.18):
    """Copa de árvore: massa de folhinhas em meia-lua, miolo escuro do lado da sombra."""
    r = random.Random(semente * 101 + int(cx * 13 + cy * 7))
    n = 15
    borda = []
    for i in range(n):
        a = i / n * 2 * math.pi
        k = r.uniform(0.86, 1.08)
        borda.append((cx + math.cos(a) * rx * k, cy + math.sin(a) * ry * k))
    m = np.zeros_like(g.p, dtype=bool)
    m |= g.poli(borda)
    for i in range(n):
        (x0, y0), (x1, y1) = borda[i], borda[(i + 1) % n]
        m |= g.elipse((x0 + x1) / 2, (y0 + y1) / 2, math.hypot(x1 - x0, y1 - y0) * 0.56)
    dentro = m.copy()
    for _ in range(4):
        dentro[1:-1, 1:-1] = dentro[1:-1, 1:-1] & dentro[:-2, 1:-1] & dentro[2:, 1:-1] & dentro[1:-1, :-2] & dentro[1:-1, 2:]
    g.limpar(m)
    # sombra: do lado oposto à luz a tinta fecha e as folhas aparecem em branco
    s = ((g.x - cx) / rx * -luz[0] + (g.y - cy) / ry * -luz[1])
    g.tinta(dentro & (s > 0.42), forca)
    g.tinta(m & ~dentro, forca)
    passo = folha * 1.25
    for j in range(int(-ry / passo) - 1, int(ry / passo) + 2):
        for i in range(int(-rx / folha / 1.5) - 1, int(rx / folha / 1.5) + 2):
            x = cx + (i + (j % 2) * 0.5) * folha * 1.5 + r.uniform(-0.5, 0.5)
            y = cy + j * passo + r.uniform(-0.4, 0.4)
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 > 0.92:
                continue
            ss = ((x - cx) / rx * -luz[0] + (y - cy) / ry * -luz[1])
            if ss < -0.35 and r.random() < 0.62:
                continue
            arco = [(x + math.cos(b) * folha * 0.62, y + math.sin(b) * folha * 0.55) for b in np.linspace(math.pi * 1.05, math.pi * 1.95, 7)]
            g.traco(arco, 0.62, 0.45, forca, papel=ss > 0.42)
            if ss > 0.05 and ss <= 0.42:
                g.traco([(p[0] + 0.5, p[1] + 0.9) for p in arco[2:]], 0.5, 0.4, forca)
    return m


def tronco(g, eixo, forca=1.0, passo=2.6, luz=-1, raizes=()):
    """Tronco: eixo = [(x, y, meia_largura)] de cima para baixo; casca em riscas que seguem o tronco."""
    esq = [(x - w, y) for x, y, w in eixo]
    dire = [(x + w, y) for x, y, w in eixo]
    pts = esq + dire[::-1]
    m = g.poli(pts)
    for r0 in raizes:
        m |= g.poli(r0)
    g.limpar(m)
    ys = np.array([e[1] for e in eixo], dtype=np.float32)
    cx = np.interp(g.y, ys, [e[0] for e in eixo])
    w = np.maximum(np.interp(g.y, ys, [e[2] for e in eixo]), 0.3)
    u = np.clip((g.x - cx) / w, -1.6, 1.6)
    tom = np.clip(0.42 + 0.5 * u * -luz, 0.08, 0.95)
    g.curvas(m, tom, u * 4.2 + ondular(g.y, (0.32, 13, cx.mean()), (0.2, 6, 1)), passo * 0.62, forca)
    for r0 in raizes:
        g.contorno(r0, 0.7, forca)
        dentro = g.poli(r0)
        g.limpar(dentro & g.poli([(a + (0.9 if a < eixo[-1][0] else -0.9), b + 0.9) for a, b in r0]) & (np.abs(u) < 1.5) & False)
    g.traco(esq, 0.75, 0.75, forca)
    g.traco(dire, 1.0, 1.0, forca)
    return m


def samambaia(g, x, y, comp, ang, curva=0.7, papel=True, forca=1.0):
    """Folha de samambaia: nervura em arco com folíolos que encolhem até a ponta (em branco sobre fundo escuro)."""
    a = math.radians(ang)
    fim = (x + math.cos(a) * comp, y + math.sin(a) * comp + abs(math.cos(a)) * comp * curva * 0.55)
    meio = (x + math.cos(a) * comp * 0.42, y + math.sin(a) * comp * 0.85 - comp * 0.14)
    n = max(5, int(comp / 2.7))
    pts = bezier((x, y), meio, fim, n=n)
    g.traco(pts, 1.0, 0.6, forca, papel)
    for i in range(1, n):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        d = math.atan2(y1 - y0, x1 - x0)
        c = comp * 0.27 * math.sin(math.pi * (0.2 + 0.8 * i / n)) + 0.8
        for lado in (-1, 1):
            g.traco([(x0, y0), (x0 + math.cos(d + lado * 1.0) * c, y0 + math.sin(d + lado * 1.0) * c)], 1.25, 0.6, forca, papel)


def mare():
    """Praia, rio e mangue: raízes na água, taboas na margem e uma jangada lá fora."""
    g = Gravura(2)
    hz = 45
    ceu(g, hz, 0.4, 0.03, 2.8, 0.55)
    nuvem(g, 86, 18, 1.0, 0.7)
    nuvem(g, 132, 27, 0.72, 0.6, 0.4)
    # mar: riscas que engrossam no fundo e se abrem perto da praia
    praia = lambda x: 82 - 0.115 * (x - 40) + ondular(x, (1.5, 60, 0.4), (0.5, 19, 1))
    mar = (g.y > hz) & (g.y < praia(g.x))
    g.limpar(mar)
    dist = (g.y - hz) / 34
    onda = ondular(g.x + g.y * 1.3, (0.45, 13, 0), (0.25, 7, 1.3))
    corte = np.sin(g.x / 9.0 + np.floor((g.y + onda) / 2.8) * 2.4) + 0.5 * np.sin(g.x / 4.1 + np.floor((g.y + onda) / 2.8) * 5.1)
    g.curvas(mar & (corte > -0.9 + dist * 1.4), 0.78 - 0.42 * dist, g.y + onda, 2.8, 0.9)
    g.traco([(0, hz), (L, hz)], 0.9, 0.9)
    # ondas que chegam: crista em branco com a barriga riscada
    for y0, x0, x1 in ((60, 70, 112), (68, 92, 150), (66, 38, 74)):
        xs = np.linspace(x0, x1, 40)
        crista = [(x, y0 + 1.1 * math.sin((x - x0) / 5.2) - 1.6 * math.sin(math.pi * (x - x0) / (x1 - x0))) for x in xs]
        g.traco(crista, 3.2, 3.2, papel=True)
        g.traco(crista, 0.8, 0.5)
        g.traco([(x, y + 1.7) for x, y in crista[4:-4]], 0.5, 0.4)
    # jangada
    jx, jy = 112, 47
    g.limpar(g.poli([(jx - 10, jy - 27), (jx - 9, jy), (jx + 13, jy), (jx + 12, jy - 6)]))
    vela = bezier((jx - 6.5, jy - 26), (jx + 7, jy - 17), (jx + 10.5, jy - 4.5), n=16) + bezier((jx + 10.5, jy - 4.5), (jx + 1, jy - 3.2), (jx - 6, jy - 4), n=10)
    mv = g.poli(vela)
    g.limpar(mv)
    g.buril(mv & (g.x > jx + (g.y - jy) * 0.12 + 2), 0.42, 58, 2.6, 0.9)
    g.contorno(vela, 0.8)
    g.traco([(jx - 6.6, jy - 27.5), (jx - 6, jy + 0.5)], 1.0, 1.2)
    casco = [(jx - 12, jy - 1.4), (jx + 13, jy - 1.4), (jx + 10.5, jy + 1.6), (jx - 9.5, jy + 1.6)]
    g.tinta(g.poli(casco))
    g.traco([(jx - 10, jy - 0.3), (jx + 11, jy - 0.3)], 0.45, 0.45, papel=True)
    for k in range(4):
        g.traco([(jx - 9 + k * 1.5, jy + 4 + k * 2.4), (jx + 9 - k * 2, jy + 4 + k * 2.4)], 0.7, 0.5)
    # areia
    areia = g.abaixo(praia)
    g.limpar(areia)
    xs = np.linspace(0, L, 90)
    g.traco([(x, float(praia(np.float32(x))) - 1.6) for x in xs], 2.4, 2.4, papel=True)
    g.traco([(x, float(praia(np.float32(x)))) for x in xs], 0.9, 0.9)
    g.traco([(x, float(praia(np.float32(x))) + 2.2 + 0.5 * math.sin(x / 7)) for x in xs], 0.4, 0.4, 0.7)
    g.pontilhar(areia & (g.y > praia(g.x) + 4), 210, 0.28, 0.5, 0.9)
    # estrela-do-mar e concha
    ex, ey = 104, 88
    pts = []
    for i in range(10):
        a = math.radians(-100 + 36 * i)
        r = 6.2 if i % 2 == 0 else 2.4
        pts.append((ex + math.cos(a) * r, ey + math.sin(a) * r * 0.72))
    g.limpar(g.poli(pts))
    g.contorno(pts, 0.8)
    for i in range(0, 10, 2):
        g.traco([(ex, ey), (ex + (pts[i][0] - ex) * 0.7, ey + (pts[i][1] - ey) * 0.7)], 0.5, 0.4)
    cx, cy = 82, 92
    leque = [(cx + math.cos(a) * 5.4, cy + math.sin(a) * 5.2) for a in np.linspace(math.pi * 1.02, math.pi * 1.98, 13)] + [(cx + 1, cy + 1.4), (cx - 1, cy + 1.4)]
    g.limpar(g.poli(leque))
    g.contorno(leque, 0.8)
    for a in np.linspace(math.pi * 1.16, math.pi * 1.84, 5):
        g.traco([(cx, cy + 0.6), (cx + math.cos(a) * 4.6, cy + math.sin(a) * 4.4)], 0.55, 0.45)
    # mangue: raízes em arco, da água para o tronco
    tx, ty = 27, 58
    for dx, topo, g0 in ((-21, 0, 1.5), (-13, 3, 1.4), (-6, 5, 1.3), (7, 5, 1.3), (14, 3, 1.4), (22, 0, 1.6), (29, -3, 1.3)):
        pts = bezier((tx + dx * 0.12, ty - 8 + topo), (tx + dx * 0.9, ty - 6 + topo), (tx + dx, ty + 6), (tx + dx * 1.05, ty + 21 - abs(dx) * 0.16), n=20)
        g.traco(pts, g0 + 1.5, g0 + 1.2, papel=True)
        g.traco(pts, g0, g0 * 0.8)
        fim = pts[-1]
        g.traco([(fim[0] - 3, fim[1] + 0.4), (fim[0] + 3, fim[1] + 0.4)], 0.5, 0.5)
        g.traco([(fim[0] - 1.6, fim[1] + 2), (fim[0] + 1.8, fim[1] + 2)], 0.45, 0.45)
    tronco(g, [(24, 14, 2.6), (26, 34, 3.0), (27, 50, 4.4), (27, 57, 6.2)], luz=-1)
    for a, b, c in (((26, 36), (40, 26), (50, 20)), ((25, 32), (12, 26), (4, 24))):
        pts = bezier(a, b, c, n=12)
        g.traco(pts, 3.4, 2.2, papel=True)
        g.traco(pts, 2.2, 1.1)
    for k, (fx, fy, fr, fh) in enumerate(((50, 19, 13, 8), (4, 22, 13, 9), (36, 10, 16, 9), (15, 11, 15, 9), (27, 22, 12, 7))):
        folhagem(g, fx, fy, fr, fh, semente=k)
    # taboas na margem
    for x, inc in ((134, -9), (140, 8), (147, -7)):
        fol = bezier((x, 97), (x + inc * 0.1, 84), (x + inc * 1.3, 72), n=12)
        g.traco(fol, 3.6, 2.0, papel=True)
        g.traco(fol, 1.7, 0.5)
    for x, base, alto, cur in ((136, 97, 36, -2), (145, 97, 48, 2)):
        pts = bezier((x, base), (x + cur * 0.3, base - alto * 0.6), (x + cur, base - alto), n=14)
        g.traco(pts, 3.0, 2.4, papel=True)
        g.traco(pts, 1.0, 0.8)
        hx, hy = pts[-1]
        g.traco([(hx, hy + 10), (hx, hy + 1)], 6.4, 6.4, papel=True)
        g.traco([(hx, hy + 9.6), (hx, hy + 1)], 4.4, 4.2)
        g.traco([(hx, hy), (hx, hy - 4)], 0.8, 0.5)
        g.traco([(hx - 0.9, hy + 8.4), (hx - 0.9, hy + 2)], 0.6, 0.6, papel=True)
    return g.salvar("mare")


def verdejar():
    """Mata: troncos grossos, cipós, samambaias e a clareira no fim da trilha."""
    g = Gravura(3)
    # fundo: paredão de troncos finos, mais claros no meio, onde bate a luz
    centro = np.exp(-(((g.x - 78) / 25) ** 2 + ((g.y - 46) / 30) ** 2))
    g.buril(g.y < 74, 0.62 - 0.75 * centro, 90, 2.8, 0.5, onda=0.3, compr=22)
    for x, w, f in ((48, 1.6, 0.6), (56, 1.1, 0.45), (64, 0.9, 0.35), (92, 0.9, 0.35), (100, 1.2, 0.5), (109, 1.7, 0.6)):
        m = g.poli([(x - w, 8), (x + w, 8), (x + w * 1.5, 72), (x - w * 1.5, 72)])
        g.limpar(m)
        g.buril(m & (g.x > x), 0.7, 90, 1.6, f)
        g.traco([(x - w, 8), (x - w * 1.5, 72)], 0.55, 0.55, f)
        g.traco([(x + w, 8), (x + w * 1.5, 72)], 0.7, 0.7, f)
    # raios de luz cruzando a clareira
    for x0, w in ((57, 6), (72, 9), (91, 5)):
        g.limpar(g.poli([(x0, 14), (x0 + w, 14), (x0 + w * 1.6 + 12, 74), (x0 + 10, 74)]))
        for q in (0, 1):
            g.traco([(x0 + w * q, 16), (x0 + w * q * 1.6 + 10 + 2 * q, 72)], 0.4, 0.4, 0.5)
    # moitas do fundo
    for k, (x, y, rx, ry) in enumerate(((44, 72, 12, 6), (112, 72, 12, 6), (60, 74, 8, 4), (98, 74, 8, 4))):
        folhagem(g, x, y, rx, ry, 0.62, semente=20 + k, folha=2.2)
    # trilha
    chao = lambda x: 76 + ondular(x, (0.8, 60, 0))
    g.limpar(g.abaixo(chao))
    trilha = g.poli([(74, 74), (84, 74), (92, 82), (108, 97), (48, 97), (66, 83)])
    g.buril(g.abaixo(chao) & ~trilha, 0.5, 8, 2.8, 0.85, onda=0.5, compr=16)
    g.traco(bezier((74, 74), (68, 84), (46, 98)), 0.6, 0.9)
    g.traco(bezier((84, 74), (92, 84), (110, 98)), 0.6, 0.9)
    for y, a, b in ((80, 72, 80), (84, 78, 88), (88, 64, 74), (92, 80, 96), (94, 58, 70)):
        g.traco([(a, y), ((a + b) / 2, y + 0.7), (b, y)], 0.5, 0.4, 0.8)
    # copa em cima, fechando o quadro
    for k, (x, y, rx, ry) in enumerate(((64, 8, 15, 9), (96, 7, 16, 9), (80, 3, 14, 7), (44, 12, 14, 10), (116, 12, 14, 10))):
        folhagem(g, x, y, rx, ry, 0.85, semente=k)
    # as duas árvores grandes, com raiz em tábua
    tronco(g, [(21, 4, 8.5), (22, 40, 7.6), (22, 66, 9), (22, 80, 12.5), (22, 88, 17)], luz=1, passo=2.6)
    tronco(g, [(134, 4, 9.5), (133, 38, 8.6), (133, 64, 10), (134, 80, 14), (134, 88, 18.5)], luz=-1, passo=2.6)
    for x0, y0, x1, y1 in ((12, 74, 3, 92), (22, 78, 20, 94), (32, 74, 44, 92), (122, 74, 111, 92), (134, 78, 133, 94), (146, 74, 153, 90)):
        pts = bezier((x0, y0), ((x0 + x1) / 2, y0 + 6), (x1, y1), n=10)
        g.traco(pts, 3.2, 2.2, papel=True)
        g.traco(pts, 1.6, 0.7)
    # oco no tronco da esquerda
    g.tinta(g.elipse(24, 50, 3.2, 5.2))
    g.traco([(24 + math.cos(a) * 4.6, 50 + math.sin(a) * 6.8) for a in np.linspace(0, 2 * math.pi, 26)], 1.0, 1.0, papel=True)
    g.traco([(24 + math.cos(a) * 5.4, 50 + math.sin(a) * 7.8) for a in np.linspace(0, 2 * math.pi, 26)], 0.6, 0.6)
    for k, (x, y, rx, ry) in enumerate(((8, 10, 16, 12), (32, 6, 14, 9), (124, 6, 14, 9), (148, 11, 14, 12))):
        folhagem(g, x, y, rx, ry, 1.0, semente=40 + k, folha=3.0)
    # cipós
    for a, b, c, d in (((38, 14), (42, 40), (60, 44), (64, 16)), ((120, 15), (112, 48), (100, 40), (98, 15))):
        pts = bezier(a, b, c, d, n=26)
        g.traco(pts, 2.0, 2.0, papel=True)
        g.traco(pts, 0.9, 0.9)
        for i in range(3, 24, 3):
            x, y = pts[i]
            g.traco([(x, y), (x + (1.6 if i % 2 else -1.6), y + 2.4)], 1.3, 0.5)
    for x, y in ((112, 44), (118, 52)):
        g.traco(bezier((x, 14), (x + 1.5, y - 14), (x - 0.5, y)), 0.8, 0.6)
        g.traco([(x - 0.5, y), (x - 1.6, y + 2.6)], 1.2, 0.5)
    # samambaias na frente, abertas em branco no escuro da mata
    for x, lista in ((37, ((-158, 17), (-128, 22), (-97, 23), (-66, 22), (-36, 18))), (120, ((-146, 18), (-114, 22), (-84, 23), (-52, 21), (-22, 16))),
                     (4, ((-84, 17), (-50, 18))), (153, ((-130, 17), (-97, 17)))):
        moita = [(x + math.cos(a) * (15 + 2 * math.sin(a * 9)), 99 + math.sin(a) * (17 + 2 * math.sin(a * 7))) for a in np.linspace(math.pi, 2 * math.pi, 26)]
        g.tinta(g.poli(moita))
        for ang, c in lista:
            samambaia(g, x, 98, c, ang)
    return g.salvar("verdejar")


def pico(g, cume, base, forca=1.0, semente=0, neve=0.0, passo=2.6, luz=0.10):
    """Serra: cumes [(x, y)] da esquerda para a direita; cada um tem o lado da luz limpo e o da sombra riscado ladeira abaixo."""
    r = random.Random(semente)
    crista = [(cume[0][0], base)]
    for i, (x, y) in enumerate(cume):
        if i:
            x0, y0 = crista[-1]
            n = max(2, int(abs(x - x0) / 5))
            for k in range(1, n):
                crista.append((x0 + (x - x0) * k / n, y0 + (y - y0) * k / n + r.uniform(-1.5, 1.5)))
        crista.append((x, y))
    crista.append((cume[-1][0], base))
    xs = [c[0] for c in crista[1:-1]]
    topo = np.interp(g.x, xs, [c[1] for c in crista[1:-1]])
    m = g.poli(crista)
    g.limpar(m)
    fundo = g.y - topo
    for i in range(1, len(cume) - 1):
        (xa, ya), (x, y), (xb, yb) = cume[i - 1], cume[i], cume[i + 1]
        if not (y < ya and y < yb):
            continue
        # a quina do pico desce torta; tudo entre ela e o vale da direita é sombra
        quina = [(x, y)]
        while quina[-1][1] < base:
            quina.append((quina[-1][0] + r.uniform(-2.6, 3.2), quina[-1][1] + r.uniform(4, 7)))
        lado = g.poli(quina + [(xb + 6, base), (xb, yb)] + [c for c in crista if x < c[0] < xb][::-1])
        g.curvas(m & lado, 0.86 - fundo / 90, g.x * 0.80 - (g.y - y) * 0.52 + ondular(g.y, (0.5, 11, i)), passo, forca)
        g.traco(quina, 0.9, 0.5, forca)
        # sulcos soltos no lado da luz
        for _ in range(int((base - y) / 9)):
            sx = x - r.uniform(0.15, 0.8) * (x - xa)
            sy = float(np.interp(sx, xs, [c[1] for c in crista[1:-1]])) + r.uniform(5, 12)
            c = r.uniform(5, 11)
            g.traco([(sx, sy), (sx - c * 0.28, sy + c * 0.6), (sx - c * 0.3, sy + c)], 0.55, 0.35, forca)
        if neve and y == min(c[1] for c in cume):
            borda = []
            for k in range(9):
                bx = x - neve * 0.95 + k * neve * 0.24
                borda.append((bx, y + neve * (0.95 if k % 2 else 1.45) * (0.9 + 0.2 * r.random())))
            capa = g.poli([(x, y - 2), (x + neve * 1.6, y + neve * 1.2)] + borda[::-1] + [(x - neve * 1.6, y + neve * 1.2)]) & m
            g.limpar(capa)
            antes = g.p.copy()
            g.traco(borda, 0.9, 0.9, forca)
            g.p[~m] = antes[~m]
            g.curvas(capa & (g.x > x + fundo * 0.12), 0.5, g.x * 0.80 - (g.y - y) * 0.52, 2.8, forca * 0.85)
    g.traco(crista[1:-1], 1.0, 1.0, forca)
    return m


def cascalho():
    """Serra de pedra: picos com neve no alto, ladeira de cascalho e um totem de pedras empilhadas."""
    g = Gravura(4)
    ceu(g, 40, 0.42, 0.05, 2.8, 0.5)
    nuvem(g, 26, 21, 0.8, 0.6, 0.4)
    pico(g, [(-6, 56), (14, 40), (30, 52), (44, 44), (60, 58)], 72, 0.5, 3)
    pico(g, [(96, 60), (120, 34), (134, 47), (148, 33), (170, 60)], 72, 0.55, 6, neve=5)
    pico(g, [(26, 68), (56, 38), (66, 42), (86, 9), (104, 42), (114, 38), (142, 72)], 78, 0.95, 11, neve=11)
    # névoa no pé da serra
    g.limpar(g.y > 67 + ondular(g.x, (1.4, 26, 0), (0.7, 11, 2)))
    for y, x0, x1 in ((69, 8, 40), (71, 52, 84), (68.5, 100, 128), (72, 128, 150), (73, 20, 50)):
        g.traco([(x, y + 0.6 * math.sin(x / 5)) for x in np.linspace(x0, x1, 30)], 0.5, 0.5, 0.6)
    # ladeira de cascalho
    f = lambda x: 74 + 6 * np.sin(x / 34.0 + 0.4) + ondular(x, (0.8, 17, 0))
    m = g.abaixo(f)
    g.limpar(m)
    g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 1.0, 1.0)
    r = random.Random(8)
    for _ in range(120):
        x, y = r.uniform(5, 150), r.uniform(70, 96)
        d = y - float(f(np.float32(x)))
        if d < 2.5 or abs(x - 118) < 19:
            continue
        w = r.uniform(0.8, 1.5) * (0.7 + d / 22)
        g.traco([(x + math.cos(a) * w, y + math.sin(a) * w * 0.7) for a in np.linspace(-2.9, 0.6, 7)], 0.55, 0.7)
        if w > 1.3:
            g.traco([(x + 0.3, y + w * 0.6), (x + w * 1.1, y + w * 0.35)], 0.7, 0.5)
    for cx, cy, rx, ry, s in ((14, 95, 13, 13, 1), (33, 97, 9, 8, 2), (60, 90, 7, 6, 3), (149, 95, 7, 11, 4), (86, 97, 9, 7, 5), (75, 84, 4, 3.4, 6)):
        pedra(g, cx, cy, rx, ry, semente=s)
    # totem de pedras: a marca de quem passou
    tx, ty = 118, 97
    g.limpar(g.elipse(tx, 76, 15, 27) & (g.y < 97))
    g.traco([(tx - 19, 97), (tx + 19, 97)], 0.8, 0.8)
    g.buril(g.elipse(tx + 13, 96, 9, 2.4), 0.6, 0, 2.2)
    for w, h, dx in ((13.5, 8.4, 0), (10.0, 7.2, -1.4), (11.0, 5.6, 1.0), (7.2, 5.6, -0.8), (5.4, 4.6, 0.8), (3.2, 3.6, 0)):
        cy = ty - h / 2
        fora, dentro = g.elipse(tx + dx, cy, w, h / 2 + 0.2), g.elipse(tx + dx, cy, w - 1.0, h / 2 - 0.8)
        g.limpar(g.elipse(tx + dx, cy, w + 1.0, h / 2 + 0.9))
        g.tinta(fora & ~dentro)
        g.buril(dentro & (g.x > tx + dx + w * 0.22 - (g.y - cy) * 0.6), 0.62, 58, 2.8)
        g.traco([(tx + dx - w * 0.55, cy - h * 0.1), (tx + dx - w * 0.2, cy - h * 0.16)], 0.5, 0.4)
        ty -= h
    return g.salvar("cascalho")


def girassol(g, x, base, alto, inc, r):
    """Girassol tombado pelo vento: pétalas de papel, miolo de tinta."""
    pts = bezier((x, base), (x + inc * 0.1, base - alto * 0.6), (x + inc, base - alto), n=16)
    g.traco(pts, r * 0.5 + 1.2, r * 0.4 + 1.0, papel=True)
    g.traco(pts, 1.8, 1.4)
    for k, lado in ((5, -1), (8, 1)):
        fx, fy = pts[k]
        c = r * 0.95
        folha = bezier((fx, fy), (fx + lado * c * 0.6, fy - c * 0.7), (fx + c * 1.15 * lado + 1.5, fy - 1), n=8) \
            + bezier((fx + c * 1.15 * lado + 1.5, fy - 1), (fx + c * 0.6 * lado, fy + 1.8), (fx, fy), n=8)
        g.limpar(g.poli(folha))
        g.contorno(folha, 0.8)
        g.traco([(fx, fy), (fx + c * 0.8 * lado + 1, fy - 1.4)], 0.6, 0.5)
    cx, cy = pts[-1]
    n = 13
    g.limpar(g.elipse(cx, cy, r * 1.12))
    for i in range(n):
        a = (i + 0.5) / n * 2 * math.pi
        k = r * (1.0 + 0.12 * math.cos(a))  # as pétalas esticam para o lado do vento
        m = math.pi / n
        pet = [(cx + math.cos(a - m) * k * 0.56, cy + math.sin(a - m) * k * 0.56), (cx + math.cos(a - m * 0.9) * k * 0.8, cy + math.sin(a - m * 0.9) * k * 0.8),
               (cx + math.cos(a) * k * 1.12, cy + math.sin(a) * k * 1.12), (cx + math.cos(a + m * 0.9) * k * 0.8, cy + math.sin(a + m * 0.9) * k * 0.8),
               (cx + math.cos(a + m) * k * 0.56, cy + math.sin(a + m) * k * 0.56)]
        g.limpar(g.poli(pet))
        g.contorno(pet, 0.7)
    g.tinta(g.elipse(cx, cy, r * 0.55))
    for i in range(9 if r > 8 else 5):
        a, q = i * 2.4, r * 0.15 * math.sqrt(i + 0.4)
        g.traco([(cx + math.cos(a) * q, cy + math.sin(a) * q)] * 2, 0.8, 0.8, papel=True)


def rajada(g, x0, y0, x1, y1, volta, forca=0.95, grossura=1.1):
    """Vento de gravura: um risco longo que termina enrolado."""
    pts = bezier((x0, y0), ((x0 + x1) / 2, y0 - 5), ((x0 + x1) / 2 + 8, y1 + 5), (x1, y1), n=40)
    r, a = abs(volta), -math.pi / 2 if volta < 0 else math.pi / 2
    cx, cy = x1, y1 + (r if volta < 0 else -r)
    s = 1 if volta < 0 else -1
    for i in range(1, 46):
        t = i / 45
        b = a + s * t * math.pi * 2.6
        q = r * (1 - 0.72 * t)
        pts.append((cx + math.cos(b) * q, cy + math.sin(b) * q))
    g.traco(pts, grossura + 2.2, 2.0, papel=True)
    g.traco(pts, 0.4, grossura, forca)


def ventania():
    """Campo aberto e morros: capim deitado, girassóis tombados e o vento enrolado no céu."""
    g = Gravura(5)
    ceu(g, 50, 0.34, 0.03, 2.9, 0.42)
    nuvem(g, 30, 20, 0.95, 0.6, 0.4)
    nuvem(g, 122, 15, 0.8, 0.55, 0.35)

    def morro(f, forca, passo, tom, capim, alt, sem):
        m = g.abaixo(f)
        g.limpar(m)
        inclina = np.gradient(f(g.x[0]), 1 / S)[None, :]
        d = g.y - f(g.x)
        g.curvas(m, np.clip(tom * (0.5 + inclina * 1.6), 0, 0.9) * np.exp(-d / 26), d * 0.9 + g.x * 0.16, passo, forca)
        g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 0.9, 0.9, forca)
        r = random.Random(sem)
        for _ in range(capim):
            x, k = r.uniform(3, 150), r.uniform(0, 1) ** 1.4 * 22
            y = float(f(np.float32(x))) + k
            h = alt * r.uniform(0.7, 1.2) * (0.7 + k / 26)
            g.traco(bezier((x, y), (x + h * 0.35, y - h * 0.75), (x + h * 1.35, y - h * 0.72), n=6), 0.65, 0.35, forca)

    morro(lambda x: 52 - 10 * np.exp(-((x - 36) / 26) ** 2) - 6 * np.exp(-((x - 128) / 30) ** 2), 0.5, 2.8, 0.7, 40, 2.4, 1)
    # árvore sozinha no morro, vergada
    morro(lambda x: 66 - 13 * np.exp(-((x - 112) / 30) ** 2) - 3 * np.exp(-((x - 20) / 30) ** 2), 0.8, 2.8, 0.75, 60, 3.4, 2)
    tr = bezier((106, 54), (106, 44), (112, 36), (118, 31), n=16)
    g.traco(tr, 4.8, 3.2, papel=True)
    g.traco(tr, 3.2, 1.3)
    for b in (((108, 45), (103, 40), (102, 35)), ((112, 37), (110, 31), (113, 27))):
        g.traco(bezier(*b, n=8), 1.4, 0.7)
    for k, (x, y, rx, ry) in enumerate(((119, 27, 10, 6.5), (130, 26, 9, 5), (108, 30, 8, 5), (139, 27, 5.5, 3.2))):
        folhagem(g, x, y, rx, ry, semente=60 + k)
    rajada(g, 6, 34, 84, 26, 7.5)
    rajada(g, 34, 42, 92, 41, -5, 0.9, 0.95)
    rajada(g, 4, 12, 66, 11, -4.6, 0.8, 0.9)
    # folhas soltas no vento
    for x, y, a in ((146, 38, 20), (140, 46, -30), (96, 16, 10), (82, 44, 40), (147, 12, -15), (74, 33, 25)):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        pt = [(x + (u * c - v * s) * 3.4, y + (u * s + v * c) * 3.4) for u, v in ((-1, 0), (-0.2, -0.5), (0.9, -0.05), (-0.1, 0.45))]
        g.limpar(g.poli([(x + (q[0] - x) * 1.5, y + (q[1] - y) * 1.6) for q in pt]))
        g.contorno(pt, 0.7)
        g.tinta(g.poli([pt[0], pt[2], pt[3]]))
    # o campo da frente é papel limpo: só capim deitado e girassóis
    perto = lambda x: 80 + 3 * np.sin(x / 26.0 + 2.2)
    g.limpar(g.abaixo(perto))
    g.traco([(x, float(perto(np.float32(x)))) for x in np.linspace(0, L, 90)], 0.9, 0.9)
    for x in (92, 105, 118, 130, 142, 151):  # girassóis ao longe
        y = float(perto(np.float32(x))) - 3.5 + 1.6 * math.sin(x)
        g.traco([(x, y + 8), (x + 1.4, y + 1)], 1.0, 0.9)
        g.limpar(g.elipse(x + 1.6, y, 3.9))
        for i in range(8):
            a = i / 8 * 2 * math.pi
            g.traco([(x + 1.6 + math.cos(a) * 1.8, y + math.sin(a) * 1.8), (x + 1.6 + math.cos(a) * 3.8, y + math.sin(a) * 3.6)], 0.9, 0.7)
        g.traco([(x + 1.6, y)] * 2, 2.8, 2.8)
    r = random.Random(12)
    for j, y in enumerate((88, 92.5, 97.5)):
        for i in range(12):
            x = 3 + i * 13 + (6.5 if j % 2 else 0) + r.uniform(-2.5, 2.5)
            h = 5.5 + j * 1.5
            for k in range(3):
                g.traco(bezier((x + k * 2.6, y), (x + k * 2.6 + h * 0.3, y - h * 0.85), (x + k * 2.6 + h * 1.2, y - h * (0.7 + 0.12 * k)), n=8), 0.8, 0.4)
    girassol(g, 60, 99, 24, 7, 6.6)
    girassol(g, 38, 99, 37, 10, 8.6)
    girassol(g, 12, 99, 51, 11, 10.6)
    return g.salvar("ventania")


def acacia(g, x, base, alto, copa, forca=1.0, semente=0):
    """Árvore da savana: tronco torto que se abre e copa chata."""
    topo = base - alto
    for lado, ate in ((-1, 0.55), (1, 0.62), (0.15, 0.2)):
        pts = bezier((x, base), (x + lado * 0.6, base - alto * 0.45), (x + lado * copa * ate, topo + 2), n=14)
        g.traco(pts, alto * 0.1 + 2.0, 2.2, papel=True)
        g.traco(pts, alto * 0.1 + 0.6, 0.9, forca)
    folhagem(g, x - copa * 0.34, topo + 1.0, copa * 0.62, alto * 0.13 + 1.2, forca, semente=semente, folha=2.4)
    folhagem(g, x + copa * 0.42, topo - 0.5, copa * 0.6, alto * 0.13 + 1.0, forca, semente=semente + 1, folha=2.4)
    folhagem(g, x + copa * 0.02, topo - 3.0, copa * 0.62, alto * 0.14 + 1.0, forca, semente=semente + 2, folha=2.4)


def raio(g, pts, g0, g1):
    """Raio de papel com contorno de tinta."""
    g.traco(pts, g0 + 3.0, g1 + 2.0)
    g.traco(pts, g0, g1, papel=True)


def faisca():
    """Chapada na tempestade: nuvem carregada, o raio batendo na pedra e as acácias curvadas."""
    g = Gravura(6)
    # céu escuro em riscas cruzadas, mais fechado em volta do raio (o raio é o papel)
    cx = 98
    perto = np.exp(-(((g.x - cx) / 26) ** 2 + ((g.y - 36) / 26) ** 2))
    g.buril(g.y < 76, 0.6 + 0.34 * perto - 0.004 * g.y, -24, 2.8, 0.78, onda=0.3, compr=40)
    g.buril(g.y < 50, 0.34 + 0.5 * perto - 0.006 * g.y, 32, 2.9, 0.7)
    # nuvem carregada: uma massa só, com a barriga em tinta e rolos de papel por dentro
    r = random.Random(4)
    bolas = [(3, 12, 14), (22, 15, 11), (38, 11, 14), (57, 16, 11), (74, 12, 13), (90, 15, 11), (108, 12, 14), (127, 16, 11), (144, 12, 14), (158, 14, 12)]
    m = g.y < 10
    for bx, by, br in bolas:
        m |= g.elipse(bx, by, br, br * 0.8)
    fora = g.y < 10
    for bx, by, br in bolas:
        fora |= g.elipse(bx, by, br + 1.0, br * 0.8 + 1.0)
    g.tinta(fora)
    g.limpar(m)
    barriga = np.max([by + br * 0.8 * np.sqrt(np.clip(1 - ((g.x - bx) / br) ** 2, 0, 1)) for bx, by, br in bolas], axis=0)
    g.buril(m, np.clip(0.98 - (barriga - g.y) / 13, 0, 0.94), -14, 2.8, 0.95, onda=0.35, compr=18)
    for bx, by, br in bolas:  # rolos
        for q, esp in ((0.78, 0.9), (0.42, 0.7)):
            arco = [(bx + math.cos(a) * br * q, by - br * 0.12 + math.sin(a) * br * q * 0.74) for a in np.linspace(3.5, 6.0, 16)]
            g.traco(arco, 2.4, 1.8, papel=True)
            g.traco(arco, esp, 0.5)
    # chapadas ao longe
    for x0, x1, topo, f in ((-6, 38, 55, 0.6), (118, 150, 60, 0.55)):
        pts = [(x0 - 4, 78), (x0 + 3, topo), (x1 - 3, topo + 1), (x1 + 5, 78)]
        g.limpar(g.poli(pts))
        g.buril(g.poli(pts), 0.5, 80, 2.7, f, onda=0.4, compr=12)
        g.contorno(pts, 0.8, f)
    # o rochedo onde o raio bate
    pico(g, [(58, 80), (76, 60), (84, 66), (98, 47), (110, 62), (118, 58), (140, 82)], 86, 0.95, 21, passo=2.7)
    # o raio, com dois braços
    tronco_raio = [(92, 20), (102, 28), (94, 31), (104, 39), (97, 41.5), (99, 48)]
    for q in ([(102, 28), (111, 32), (108, 36), (118, 42)], [(94, 31), (84, 36), (87, 39), (77, 46)]):
        raio(g, q, 1.6, 0.5)
    raio(g, tronco_raio, 3.6, 1.8)
    for a in range(-170, 0, 28):  # estalo na pedra
        rr = math.radians(a)
        g.traco([(99 + math.cos(rr) * 5, 47 + math.sin(rr) * 4), (99 + math.cos(rr) * 9, 47 + math.sin(rr) * 7.5)], 0.9, 0.5)
    # capim alto da chapada, em papel
    f = lambda x: 80 + ondular(x, (1.6, 80, 1.0), (0.6, 21, 0))
    g.limpar(g.abaixo(f))
    g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 1.0, 1.0)
    for i in range(74):
        x, y = r.uniform(4, 148), r.uniform(83, 98)
        h = 3 + (y - 80) * 0.42
        g.traco(bezier((x, y), (x + h * 0.2, y - h * 0.8), (x + h * 1.0, y - h * 0.9), n=6), 0.9, 0.45)
    acacia(g, 27, 94, 44, 24, semente=70)
    acacia(g, 139, 88, 31, 15, semente=80)
    for cx, cy, rx, ry, s in ((62, 96, 9, 7, 1), (74, 97, 5, 4, 2), (116, 97, 8, 6, 3)):
        pedra(g, cx, cy, rx, ry, semente=s)
    # chuva ao fundo
    for i in range(26):
        x, y = r.uniform(40, 152), r.uniform(26, 66)
        if abs(x - 98) < 20:
            continue
        g.traco([(x, y), (x - 1.7, y + 5)], 0.8, 0.8, papel=True)
    return g.salvar("faisca")


def galo(g, x, y, e=1.0, vira=1):
    """Silhueta de galeto em pé (x, y = o pé)."""
    c = lambda a, b: (x + a * e * vira, y - b * e)
    corpo = [c(*q) for q in ((-1.6, 3.2), (-3.4, 5.0), (-4.2, 7.0), (-6.6, 8.2), (-8.2, 11.6), (-6.2, 13.0), (-3.8, 11.2), (-2.6, 8.8), (0.2, 8.6), (1.8, 10.2),
                              (2.2, 12.6), (3.4, 13.8), (4.8, 13.0), (5.0, 11.6), (4.2, 9.4), (4.2, 6.6), (2.6, 4.0), (0.6, 3.0))]
    g.limpar(g.poli([(x + (a - x) * 1.22, (y - 8 * e) + (b - (y - 8 * e)) * 1.2) for a, b in corpo]))
    g.tinta(g.poli(corpo))
    g.traco([c(4.8, 12.4), c(6.6, 11.9)], 1.2 * e, 0.4 * e)
    for a, b in ((2.8, 14.6), (3.8, 15.0), (4.7, 14.2)):
        g.traco([c(a, b)] * 2, 1.5 * e, 1.5 * e)
    for a in (-0.4, 1.4):
        g.traco([c(a, 3.4), c(a, 0.3)], 0.8 * e, 0.7 * e)
        g.traco([c(a - 0.9, 0.2), c(a + 1.2, 0.2)], 0.7 * e, 0.6 * e)
    g.traco([c(-2.4, 6.6), c(0.4, 5.4), c(2.4, 6.4)], 0.7 * e, 0.5 * e, papel=True)
    g.traco([c(-7.0, 11.4), c(-4.4, 8.2)], 0.6 * e, 0.5 * e, papel=True)


def terreiro():
    """Campo aberto com casa de taipa: terreiro varrido, cerca, poleiro, a árvore de sombra e um galeto na cerca."""
    g = Gravura(7)
    ceu(g, 50, 0.34, 0.03, 2.9, 0.45)
    nuvem(g, 66, 17, 0.95, 0.6, 0.4)
    nuvem(g, 24, 26, 0.7, 0.55, 0.35)
    # morros baixos
    for f, forca in ((lambda x: 54 - 7 * np.exp(-((x - 30) / 34) ** 2) - 4 * np.exp(-((x - 96) / 26) ** 2), 0.5),
                     (lambda x: 60 - 4 * np.exp(-((x - 74) / 40) ** 2), 0.7)):
        m = g.abaixo(f)
        g.limpar(m)
        g.curvas(m & (g.y < f(g.x) + 9), 0.42 - (g.y - f(g.x)) / 22, g.y - 0.55 * (f(g.x) - 54), 2.8, forca)
        g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 0.85, 0.85, forca)
    chao = lambda x: 67 + ondular(x, (0.7, 70, 0))
    g.limpar(g.abaixo(chao))
    g.traco([(x, float(chao(np.float32(x)))) for x in np.linspace(0, L, 60)], 0.7, 0.7, 0.8)
    # casa de taipa: parede de barro, cobertura de palha
    x0, x1, xl, topo, base = 34, 66, 88, 56, 80
    frente = [(x0, base), (x0, topo), ((x0 + x1) / 2, 36), (x1, topo), (x1, base)]
    lado = [(x1, base), (x1, topo), (xl, topo - 1), (xl, base - 3)]
    g.limpar(g.poli(frente) | g.poli(lado))
    g.buril(g.poli(lado), 0.5, 90, 2.7, 0.9)
    g.contorno(lado, 0.8)
    g.contorno(frente, 0.9)
    r = random.Random(3)
    for _ in range(26):  # barro na parede
        x, y = r.uniform(x0 + 2, x1 - 3), r.uniform(topo - 2, base - 2)
        g.traco([(x, y), (x + r.uniform(1, 3), y + r.uniform(-0.4, 0.4))], 0.5, 0.4, 0.75)
    palha = [(x0 - 5, topo + 3.5), ((x0 + x1) / 2 - 1, 32.5), (xl - 12, 31.5), (xl + 5, topo + 2), (x1 + 3, topo + 4), ((x0 + x1) / 2 + 1.5, 39)]
    g.limpar(g.poli(palha))
    aba = g.poli([((x0 + x1) / 2 - 1, 32.5), (xl - 12, 31.5), (xl + 5, topo + 2), (x1 + 3, topo + 4)])
    g.curvas(aba, 0.55, g.x * 0.92 - (g.y - 32) * 0.72 + ondular(g.y, (0.4, 7, 0)), 2.7)
    for k in (0.36, 0.7):
        g.traco([((x0 + x1) / 2 - 1 + (x1 + 4 - (x0 + x1) / 2) * k, 32.5 + (topo - 28.5) * k), (xl - 12 + 17 * k, 31.5 + (topo - 29.5) * k)], 1.5, 1.5, papel=True)
    g.curvas(g.poli([(x0 - 5, topo + 3.5), ((x0 + x1) / 2 - 1, 32.5), ((x0 + x1) / 2 + 1.5, 39), (x0 + 1, topo + 1.5)]), 0.5, g.x * 0.7 + g.y * 0.7, 2.5)
    g.contorno(palha, 0.9)
    for i in range(12):  # franja da palha
        a = x1 + 3 + (xl + 5 - x1 - 3) * i / 11
        b = topo + 4 - 2 * i / 11
        g.traco([(a, b), (a + 0.4, b + 2.2)], 0.8, 0.5)
    g.tinta(g.poli([(46, base), (46, 63), (54, 63), (54, base)]))   # porta
    g.traco([(45, base), (45, 62), (55, 62), (55, base)], 0.7, 0.7)
    g.tinta(g.poli([(73, 71), (73, 63), (80, 62.6), (80, 70.5)]))    # janela
    g.traco([(76.5, 62.8), (76.5, 71)], 0.7, 0.7, papel=True)
    # árvore de sombra
    tronco(g, [(127, 38, 3.0), (127, 60, 3.4), (127, 76, 4.6), (127, 82, 7.0)], luz=-1)
    for q in (((126, 46), (116, 38), (110, 34)), ((128, 44), (138, 36), (145, 33))):
        g.traco(bezier(*q, n=10), 2.4, 1.2)
    for k, (x, y, rx, ry) in enumerate(((110, 32, 13, 8), (143, 31, 13, 8), (127, 26, 18, 10), (116, 19, 12, 7), (138, 18, 12, 7))):
        folhagem(g, x, y, rx, ry, semente=90 + k)
    # terreiro varrido: arcos de vassoura
    for k in range(5):
        xs = np.linspace(74 - k * 7, 116 + k * 4, 24)
        g.traco([(x, 82 + k * 3.4 + 1.6 * math.sin((x - 74) / 11.0)) for x in xs], 0.5, 0.35, 0.7)
    g.buril(g.elipse(127, 85, 21, 3.4) & (g.y > 81), 0.55, 0, 2.2, 0.8)  # sombra da árvore
    # poleiro com escada
    px, py = 100, 86
    g.limpar(g.poli([(px - 12, py - 24), (px + 13, py - 24), (px + 13, py), (px - 12, py)]) & ~g.elipse(127, 60, 6, 30) & (g.y > 62))
    for x in (px - 9, px + 9):
        g.traco([(x, py), (x, py - 20)], 2.6, 2.6, papel=True)
        g.traco([(x, py), (x, py - 19)], 1.6, 1.4)
    g.traco([(px - 12, py - 17), (px + 12, py - 17)], 1.6, 1.6)
    g.traco([(px - 12, py - 9), (px + 12, py - 9)], 1.3, 1.3)
    galo(g, px - 3, py - 18, 0.95)
    # cerca de vara na frente
    for i, x in enumerate(range(3, 62, 9)):
        h = 17 + (i * 7 % 4)
        g.traco([(x, 99), (x + 0.4, 98 - h)], 4.4, 4.0, papel=True)
        g.traco([(x, 99), (x + 0.4, 98 - h)], 2.8, 2.2)
        g.traco([(x - 0.5, 97), (x - 0.2, 98 - h + 2)], 0.6, 0.6, papel=True)
    for y in (87, 93):
        pts = [(x, y + 0.5 * math.sin(x / 4.0)) for x in range(0, 61, 3)]
        g.traco(pts, 3.0, 3.0, papel=True)
        g.traco(pts, 1.6, 1.4)
    galo(g, 40, 81.5, 1.35, -1)
    for x, y in ((70, 97), (84, 98), (112, 97), (133, 98), (148, 96)):
        tufo(g, x, y, 6.5, 0.1, 5)
    for x, y in ((78, 91), (82, 94), (90, 92), (96, 96), (104, 93), (87, 97)):  # milho no chão
        g.traco([(x, y), (x + 0.8, y + 0.3)], 1.1, 0.9)
    return g.salvar("terreiro")


def pinheiro(g, x, base, alto, larg, forca=1.0, neve=True, semente=0):
    """Pinheiro em andares: cada saia tem a borda recortada, neve do lado da luz e sombra riscada do outro."""
    r = random.Random(semente * 17 + int(x))
    g.traco([(x, base), (x, base - alto * 0.2)], 2.2 * larg / 12, 2.0 * larg / 12, forca)
    n = 5
    for k in range(n):
        y1 = base - alto * (0.12 + 0.17 * k)
        y0 = y1 - alto * 0.30
        w = larg * (1 - k / (n + 0.6)) * 0.5
        borda = [(x + w * (1 - 2 * i / 8), y1 + (0.9 if i % 2 else -0.5) * (1 + w / 8) + r.uniform(-0.3, 0.3)) for i in range(9)]
        saia = [(x, y0)] + borda
        m = g.poli(saia)
        g.limpar(g.poli([(x, y0 - 0.8), (x + w + 0.9, y1 + 1.2), (x - w - 0.9, y1 + 1.2)]))
        g.buril(m & (g.x > x - w * 0.25 + (g.y - y0) * 0.1), 0.92, 74, 1.5, forca)
        g.buril(m & (g.y > y1 - 1.6), 0.95, 0, 1.3, forca)
        if not neve:
            g.buril(m, 0.7, 106, 1.6, forca)
        g.contorno(saia, 0.55, forca)


def cristal(g, x, base, alto, larg, tomba=0.0, forca=1.0):
    """Espinho de gelo: prisma de três faces, a da esquerda em branco, a do meio pautada e a da direita fechada."""
    px = x + tomba * alto
    ombro = base - alto * 0.74
    ox = x + tomba * alto * 0.74
    a, b, c, d = (x - larg, base), (x - larg * 0.25, base + 0.8), (x + larg * 0.45, base + 0.6), (x + larg, base)
    a1, b1, c1, d1 = (ox - larg * 0.8, ombro), (ox - larg * 0.2, ombro + 1.4), (ox + larg * 0.38, ombro + 1.0), (ox + larg * 0.8, ombro - 0.6)
    topo = (px, base - alto)
    fora = [a, a1, topo, d1, d, c, b]
    g.limpar(g.poli([(q[0] + (1 if q[0] > x else -1) * 0.9, q[1] - 0.6) for q in fora]))
    g.buril(g.poli([b, b1, c1, c]), 0.34, 90 - math.degrees(tomba), 1.9, forca * 0.8)
    g.buril(g.poli([c, c1, d1, d]), 0.95, 62, 1.7, forca)
    g.buril(g.poli([c1, topo, d1]), 0.72, 62, 1.9, forca)
    g.contorno(fora, 0.75, forca)
    g.traco([b, b1, topo], 0.45, 0.35, forca)
    g.traco([c, c1, topo], 0.5, 0.35, forca)
    g.traco([(x - larg * 0.62, base - alto * 0.22), (ox - larg * 0.56, ombro + alto * 0.1)], 0.5, 0.3, forca * 0.7)


def granizo():
    """Gelo: a cortina de luz no céu da noite, espinhos de gelo, pinheiros nevados e a pena presa no bloco que ele esculpe."""
    g = Gravura(51)
    # noite escura em riscas deitadas; as cortinas de luz são o papel que aparece
    g.buril(g.y < 66, 0.80 - g.y / 150, 0, 2.5, 0.92)
    meio = lambda x: 37 + 8.5 * np.sin(x / 15.5 + 0.9) * (0.55 + x / 260) - x * 0.03
    pe = meio(g.x)
    d = pe - g.y
    quanto = 21 + 5 * np.sin(g.x / 9.0)
    m = (d > -0.9) & (d < quanto) & (g.x < 150)
    g.limpar(m)
    # fios de luz em pé, que engrossam para cima até virar noite
    g.buril(m, 0.06 + np.clip(d / quanto, 0, 1) ** 1.7 * 0.84, 90, 2.9, 0.92)
    g.traco([(x, float(meio(np.float32(x))) + 1.2) for x in np.linspace(0, 150, 110)], 1.0, 1.0)
    r = random.Random(4)
    for x, y in ((13, 47), (40, 44), (66, 46), (97, 43), (124, 46), (146, 42), (28, 9.6), (82, 9.2), (134, 10)):
        q = r.choice((0.8, 1.2, 1.9))
        g.traco([(x - q, y), (x + q, y)], 0.9, 0.9, papel=True)
        g.traco([(x, y - q), (x, y + q)], 0.9, 0.9, papel=True)
    pico(g, [(-8, 62), (18, 45), (34, 54), (52, 42), (76, 63)], 72, 0.6, 61, neve=6)
    pico(g, [(66, 63), (94, 47), (112, 56), (136, 44), (166, 62)], 72, 0.6, 62, neve=6)
    # o campo de neve: quase só papel, com a sombra azul das ondas
    f = lambda x: 66 + 3.2 * np.sin(x / 41.0 + 1.1)
    m = g.abaixo(f)
    g.limpar(m)
    g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 0.8, 0.8)
    for k, (x, y, c) in enumerate(((10, 78, 30), (58, 73, 26), (96, 76, 20), (30, 88, 22), (128, 74, 22))):
        g.traco([(q, y + 0.9 * math.sin((q - x) / 6 + k)) for q in np.linspace(x, x + c, 24)], 0.3, 0.5, 0.6)
    for x, b, a, w, s in ((9, 76, 34, 15, 1), (24, 73, 25, 11, 2), (35, 71, 17, 8, 3), (149, 75, 32, 15, 4), (137, 72, 21, 10, 5)):
        pinheiro(g, x, b, a, w, semente=s)
    # lago gelado, rachado
    lago = g.elipse(74, 92, 50, 10.5)
    g.buril(lago, 0.3, 0, 2.4, 0.7)
    g.traco([(74 + 50 * math.cos(a), 92 + 10.5 * math.sin(a)) for a in np.linspace(math.pi, 2 * math.pi, 50)], 0.9, 0.9)
    for pts in ([(40, 90), (52, 92), (58, 90.5), (70, 95)], [(58, 90.5), (63, 86)], [(84, 86), (92, 90), (104, 90.5)], [(92, 90), (90, 96)]):
        g.traco(pts, 1.9, 1.4, papel=True)
        g.traco(pts, 0.6, 0.4)
    # espinhos de gelo
    for x, b, a, w, q in ((112, 84, 31, 4.2, 0.05), (128, 88, 44, 6.2, -0.04), (139, 92, 25, 4.6, 0.16), (119, 92, 21, 4.0, -0.2), (147, 97, 15, 4.0, 0.1)):
        cristal(g, x, b, a, w, q)
    # o bloco que ele esculpe, com a pena presa no gelo
    bx, by = 58, 88
    face, lado, topo = [(bx, by), (bx, by - 24), (bx + 17, by - 24), (bx + 17, by)], [(bx + 17, by), (bx + 17, by - 24), (bx + 23, by - 28), (bx + 23, by - 4)], [(bx, by - 24), (bx + 6, by - 28), (bx + 23, by - 28), (bx + 17, by - 24)]
    g.limpar(g.poli([(bx - 1.2, by + 1), (bx - 1.2, by - 24.6), (bx + 5.6, by - 29.2), (bx + 24.2, by - 29.2), (bx + 24.2, by - 3.6), (bx + 17.6, by + 1)]))
    g.buril(g.poli(lado), 0.8, 62, 1.8)
    for q in (face, lado, topo):
        g.contorno(q, 0.8)
    g.traco([(bx + 1.8, by - 6), (bx + 1.8, by - 21.5), (bx + 5, by - 22)], 0.6, 0.35, 0.7)
    eixo = bezier((bx + 5.4, by - 3.4), (bx + 7.4, by - 12), (bx + 12.6, by - 20.6), n=14)
    esq = [(x - 3.4 * math.sin(math.pi * min(1, (i + 1) / 13)) ** 0.7, y - 0.4) for i, (x, y) in enumerate(eixo) if i > 2]
    dire = [(x + 3.0 * math.sin(math.pi * min(1, (i + 1) / 13)) ** 0.7, y + 0.8) for i, (x, y) in enumerate(eixo) if i > 2]
    pena = esq + dire[::-1]
    g.tinta(g.poli(pena))
    g.traco(eixo[2:], 0.7, 0.4, papel=True)
    for i in (5, 8, 11):
        g.traco([eixo[i - 2], (eixo[i][0] + 2.6, eixo[i][1] + 0.4)], 0.5, 0.4, papel=True)
    g.traco(eixo[:3], 0.8, 0.8)
    for x, y in ((bx - 4, by + 1), (bx + 3, by + 2.4), (bx + 27, by - 1), (bx + 21, by + 1.6)):
        g.traco([(x, y), (x + 1.6, y - 1.3), (x + 2.8, y)], 0.6, 0.6)
    g.traco([(bx - 9, by + 2), (bx - 3.4, by - 11)], 0.9, 0.8)                                # o cinzel encostado
    g.traco([(bx - 4.1, by - 9.4), (bx - 2.6, by - 13)], 2.0, 1.4)
    galo(g, 35, 97, 1.05)
    # neve caindo na frente de tudo
    for _ in range(46):
        x, y = r.uniform(6, 150), r.uniform(8, 94)
        q = r.choice((0.45, 0.6, 0.8))
        g.limpar(g.elipse(x, y, q + 0.35))
        if y > 66:
            g.ponto(x, y, q * 0.55, 0.7)
    return g.salvar("granizo")


def penumbra():
    """Mata escura: troncos retorcidos, a lua fina, lanternas de papel e o pano aceso onde a sombra de um galeto cresce."""
    g = Gravura(61)
    lx, ly = 32, 20
    g.buril(g.y < 84, 0.92 - g.y / 400, 0, 2.4)
    lua = g.elipse(lx, ly, 8.2) & ~g.elipse(lx + 4.2, ly - 1.8, 6.6)
    g.limpar(lua)
    r = random.Random(12)
    for x, y in ((14, 14), (50, 12), (58, 24), (18, 33), (46, 31), (70, 13), (104, 12), (118, 20)):
        q = r.choice((0.8, 1.3, 1.9))
        g.traco([(x - q, y), (x + q, y)], 0.9, 0.9, papel=True)
        g.traco([(x, y - q), (x, y + q)], 0.9, 0.9, papel=True)
    # troncos finos do fundo, um tom mais claro
    for x, w in ((44, 1.5), (55, 1.1), (112, 1.2), (122, 1.6)):
        m = g.poli([(x - w, 6), (x + w, 6), (x + w * 1.7, 78), (x - w * 1.7, 78)])
        g.limpar(m)
        g.buril(m, 0.7, 90, 1.5, 0.75)
    # o chão
    chao = lambda x: 78 + ondular(x, (1.0, 47, 0.4))
    g.limpar(g.abaixo(chao))
    luz = np.hypot((g.x - 83) / 2.5, (g.y - 84))
    g.buril(g.abaixo(chao), np.clip((luz - 9) / 22, 0, 0.9), 3, 2.3, 1, onda=0.3, compr=22)
    g.traco([(x, float(chao(np.float32(x)))) for x in np.linspace(0, L, 80)], 0.8, 0.8)
    # o pano aceso, entre dois esteios
    x0, x1, y0, y1 = 58, 108, 34, 77
    g.limpar(g.poli([(x0 - 7, y0 - 7), (x1 + 7, y0 - 7), (x1 + 7, y1 + 1), (x0 - 7, y1 + 1)]) & (np.hypot((g.x - 83) / 1.25, g.y - 55) < 31))
    for a in np.linspace(0, 2 * math.pi, 44, endpoint=False):                                # raios da lamparina atrás do pano
        c, s = math.cos(a), math.sin(a)
        k = min(abs(27 / c) if abs(c) > 1e-6 else 99, abs(23.5 / s) if abs(s) > 1e-6 else 99)
        g.traco([(83 + c * (k + 1.2), 55.5 + s * (k + 1.2)), (83 + c * (k + 4.6), 55.5 + s * (k + 4.6))], 0.55, 0.3, 0.85)
    pano = g.poli([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])
    g.limpar(pano)
    for x in (x0 - 1.4, x1 + 1.4):
        g.traco([(x, y0 - 5), (x, 82)], 3.4, 3.4, papel=True)
        g.traco([(x, y0 - 4), (x, 81)], 2.2, 2.4)
    g.traco([(x0 - 6, y0 - 2), (x1 + 6, y0 - 2)], 3.6, 3.6, papel=True)
    g.traco([(x0 - 5, y0 - 2), (x1 + 5, y0 - 2)], 2.4, 2.4)
    g.traco([(x0, y1), (x1, y1)], 1.4, 1.4)
    for x in np.arange(x0 + 2, x1, 4.1):                                                     # franja do alto
        g.tinta(g.poli([(x - 1.9, y0 - 1), (x + 1.9, y0 - 1), (x, y0 + 3)]))
    # a sombra de um galeto de cauda em leque, recortada como boneco de couro, com as varetas
    sx, sy = 84, 73
    for k, (dx, dy) in enumerate(((-15, -12), (-17, -19), (-15, -26), (-10, -31), (-4.6, -32))):
        q = bezier((sx - 4, sy - 13), (sx + dx * 0.9, sy + dy * 0.62), (sx + dx, sy + dy), n=16)
        g.traco(q, 1.6, 4.4)
        g.traco(q[5:], 0.5, 0.9, papel=True)
        g.limpar(g.elipse(*q[-1], 1.0))
    corpo = [(sx - 6, sy - 12), (sx - 5, sy - 6.5), (sx, sy - 4), (sx + 6, sy - 6), (sx + 8.4, sy - 12), (sx + 9.4, sy - 19), (sx + 13, sy - 24), (sx + 12.6, sy - 28.4), (sx + 9, sy - 30),
             (sx + 5.4, sy - 28), (sx + 3.6, sy - 22), (sx + 1, sy - 16.4)]
    g.tinta(g.poli(bezier(*corpo[:4], n=8) + corpo[4:]))
    g.traco([(sx + 12.4, sy - 27), (sx + 17, sy - 25.6)], 2.0, 0.5)
    for dx, dy in ((5.6, -31.6), (8.4, -33.6), (11.2, -32.2)):
        g.traco([(sx + 8.6, sy - 28.6), (sx + dx, sy + dy)], 2.2, 1.5)
    g.limpar(g.elipse(sx + 10.4, sy - 27, 0.95))
    for q in ((-2.4, -10), (1.2, -8), (4.6, -10), (5.6, -14.4)):                             # os furos do couro
        g.limpar(g.elipse(sx + q[0], sy + q[1], 0.95))
    g.traco(bezier((sx + 4.6, sy - 19), (sx + 7.6, sy - 17.6), (sx + 8, sy - 14)), 0.9, 0.7, papel=True)
    for dx in (-1, 4):
        g.traco([(sx + dx, sy - 5), (sx + dx - 0.8, sy - 0.6), (sx + dx + 2.2, sy - 0.4)], 1.2, 0.8)
    g.traco([(sx - 1.4, sy - 7), (sx - 7, y1 + 9)], 0.9, 0.9)
    g.traco([(sx + 8.6, sy - 21), (sx + 17, y1 + 9)], 0.9, 0.9)
    # troncos grandes, retorcidos, fechando a cena
    tronco(g, [(12, 2, 7), (9, 24, 6.2), (13, 46, 7), (11, 66, 9), (10, 82, 13), (10, 94, 18)], luz=1, passo=2.2)
    tronco(g, [(141, 2, 8), (145, 26, 7), (140, 48, 7.6), (143, 68, 10), (144, 82, 14), (144, 94, 19)], luz=-1, passo=2.2)
    for cx, cy, rx, ry in ((11, 50, 2.6, 4.4), (142, 40, 2.4, 3.8)):                         # ocos com dois olhinhos
        g.limpar(g.elipse(cx, cy, rx + 1.3, ry + 1.3))
        g.tinta(g.elipse(cx, cy, rx + 0.6, ry + 0.6))
        for s in (-1, 1):
            g.limpar(g.elipse(cx + s * 1.15, cy, 0.62, 0.8))
    for pts in (((16, 30), (28, 33), (37, 42), (46, 39)), ((137, 24), (128, 25), (120, 33), (113, 31)), ((18, 42), (28, 48), (34, 47))):
        q = bezier(*pts, n=18)
        g.traco(q, 4.4, 1.6, papel=True)
        g.traco(q, 3.0, 0.7)
    for k, (x, y, rx, ry) in enumerate(((5, 6, 18, 10), (30, 2, 15, 6), (150, 7, 18, 11), (124, 2, 16, 6))):
        folhagem(g, x, y, rx, ry, 1.0, semente=71 + k, folha=2.8, luz=(0.5, 0.7))
    # lanternas de papel nos galhos
    for x, y, e in ((38, 42, 1.0), (27, 48, 0.8), (121, 34, 1.0), (130, 27, 0.75)):
        h = 7 * e
        g.traco([(x, y - 1), (x, y + 3 * e)], 0.7, 0.7)
        cy = y + 3 * e + h * 0.8
        g.limpar(g.elipse(x, cy, 6.4 * e, 7.4 * e))
        g.contorno([(x + 3.9 * e * math.cos(a), cy + 4.9 * e * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 26)], 0.9)
        for k in (-0.5, 0, 0.5):
            w = 3.8 * e * math.sqrt(1 - k * k * 0.9)
            g.traco([(x - w, cy + k * 4.9 * e), (x, cy + k * 4.9 * e + 0.5), (x + w, cy + k * 4.9 * e)], 0.4, 0.4, 0.8)
        for s in (-1, 1):
            g.traco([(x - 1.7 * e, cy + s * 4.8 * e), (x + 1.7 * e, cy + s * 4.8 * e)], 1.3, 1.3)
        g.traco([(x, cy + 5 * e), (x, cy + 8 * e)], 0.7, 0.5)
    # cogumelos e o galeto que assiste
    for x, y, e in ((31, 95, 1.3), (37, 96.4, 0.9), (121, 95, 1.2), (115, 96, 0.8), (46, 88, 0.7)):
        g.limpar(g.elipse(x, y - 3 * e, 4.4 * e, 3.6 * e))
        g.traco([(x, y), (x, y - 3 * e)], 1.8 * e, 1.5 * e)
        g.tinta(g.elipse(x, y - 3 * e, 3.8 * e, 2.9 * e) & (g.y < y - 2.7 * e))
        for dx, dy in ((-1.6, -4), (0.4, -5), (1.9, -3.8)):
            g.limpar(g.elipse(x + dx * e, y + dy * e, 0.6 * e))
    galo(g, 68, 97, 1.1)
    for x, y in ((22, 97), (54, 95), (96, 96), (130, 97)):
        tufo(g, x, y, 5.5, 0.1, 5)
    return g.salvar("penumbra")


def fumaca():
    """A página de abertura: no alto do morro, a fogueira de um Mestre e a fumaça que se vê de longe."""
    g = Gravura(8)
    ceu(g, 70, 0.46, 0.05, 2.8, 0.5)
    nuvem(g, 128, 22, 0.9, 0.6, 0.4)
    nuvem(g, 22, 32, 0.8, 0.6, 0.4)
    pico(g, [(-10, 66), (14, 50), (26, 58), (40, 47), (62, 68)], 78, 0.5, 31)
    pico(g, [(100, 68), (122, 48), (134, 57), (148, 45), (170, 68)], 78, 0.5, 33)
    f = lambda x: 84 - 17 * np.exp(-((x - 80) / 33) ** 2) + ondular(x, (0.6, 24, 0))
    m = g.abaixo(f)
    g.limpar(m)
    d = g.y - f(g.x)
    g.curvas(m, np.clip(0.62 - d / 26 + (g.x - 80) / 150, 0, 0.8) * (g.x > 86), d * 0.9 + g.x * 0.5, 2.8)
    g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 1.0, 1.0)
    # a coluna de fumaça: rolos soltos que crescem e se inclinam com o vento
    r = random.Random(9)
    rolos = []
    for i in range(12):
        s = i / 11
        x, y, q = 78 + 4 * math.sin(s * 6.0) + 21 * s ** 2.0, 58 - 56 * s, 2.4 + 7.6 * s ** 0.9
        rolos.append((x + (q * 0.55 if i % 2 else -q * 0.55), y, q))
        rolos.append((x - (q * 0.75 if i % 2 else -q * 0.75), y + q * 0.35, q * 0.78))
    massa, fora = np.zeros_like(g.p, dtype=bool), np.zeros_like(g.p, dtype=bool)
    for x, y, q in rolos:
        massa |= g.elipse(x, y, q)
        fora |= g.elipse(x, y, q + 1.0)
    halo = np.zeros_like(massa)
    for x, y, q in rolos:
        halo |= g.elipse(x, y, q + 2.0)
    g.limpar(halo)
    g.tinta(fora & ~massa)
    for x, y, q in reversed(rolos):
        c = g.elipse(x, y, q)
        g.limpar(c)
        g.buril(c, np.clip(((g.x - x) * 0.8 + (g.y - y) * 0.55) / q * 0.85, 0, 0.8), 58, 2.7, 0.95)
        g.traco([(x + math.cos(a) * q * 0.96, y + math.sin(a) * q * 0.96) for a in np.linspace(math.pi * 0.82, math.pi * 1.85, 18)], 0.9, 0.6)
        if q > 5:
            g.traco([(x + math.cos(a) * q * 0.5, y + math.sin(a) * q * 0.5) for a in np.linspace(math.pi * 0.9, math.pi * 1.7, 10)], 0.7, 0.4)
    # fogueira
    fx, fy = 77, 68
    for a, b in (((fx - 7, fy + 1), (fx + 6, fy - 2.6)), ((fx + 7, fy + 1), (fx - 6, fy - 2.6)), ((fx - 8, fy), (fx + 8, fy))):
        g.traco([a, b], 3.4, 3.4, papel=True)
        g.traco([a, b], 2.2, 2.0)
    chama = bezier((fx - 5.5, fy - 2), (fx - 8.5, fy - 7), (fx - 4.6, fy - 11.5), n=8) + bezier((fx - 4.6, fy - 11.5), (fx - 4, fy - 8.4), (fx - 2.2, fy - 8), n=5) \
        + bezier((fx - 2.2, fy - 8), (fx - 2.4, fy - 13), (fx + 1.2, fy - 17), n=8) + bezier((fx + 1.2, fy - 17), (fx + 1, fy - 11), (fx + 3.4, fy - 9), n=6) \
        + bezier((fx + 3.4, fy - 9), (fx + 5, fy - 10), (fx + 5.6, fy - 12), n=4) + bezier((fx + 5.6, fy - 12), (fx + 8.4, fy - 6), (fx + 5.5, fy - 2), n=8)
    g.limpar(g.poli(chama))
    g.contorno(chama, 1.1)
    dentro = bezier((fx - 2.6, fy - 2.6), (fx - 3.6, fy - 6), (fx + 0.4, fy - 9.6), n=8) + bezier((fx + 0.4, fy - 9.6), (fx + 3.8, fy - 6), (fx + 2.6, fy - 2.6), n=8)
    g.buril(g.poli(dentro), 0.55, 90, 2.0)
    g.traco(dentro, 0.8, 0.8)
    # quem acampa: sentado no tronco, de chapéu, olhando o fogo
    bx, by = 97, 72
    g.limpar(g.elipse(bx, by - 11, 9, 12))
    g.traco([(bx - 7, by), (bx + 9, by + 1.6)], 5.4, 5.4, papel=True)
    g.traco([(bx - 6, by), (bx + 8, by + 1.6)], 4.0, 4.0)
    g.traco([(bx - 5, by - 0.8), (bx + 6, by + 0.6)], 0.7, 0.7, papel=True)
    corpo = [(bx - 3.4, by - 2), (bx - 3.6, by - 9), (bx - 0.6, by - 12.4), (bx + 3.0, by - 11), (bx + 4.6, by - 5), (bx + 4.6, by - 1.4)]
    g.tinta(g.poli(corpo))
    g.traco([(bx - 1, by - 3), (bx - 7, by - 3.6), (bx - 8, by + 2.6)], 3.0, 2.2)          # pernas
    g.traco([(bx, by - 9.6), (bx - 5, by - 6.6), (bx - 8.4, by - 8.4)], 1.9, 1.3)          # braço para o fogo
    g.limpar(g.elipse(bx - 1.4, by - 15, 3.0, 3.2))
    g.tinta(g.elipse(bx - 1.4, by - 15, 3.0, 3.2) & ~g.elipse(bx - 1.6, by - 15, 2.2, 2.4))
    g.traco([(bx - 7.4, by - 16.6), (bx + 4.8, by - 17.4)], 1.7, 1.7)                       # chapéu
    g.tinta(g.poli([(bx - 4.4, by - 17), (bx - 3.6, by - 21), (bx + 1.4, by - 21.4), (bx + 2.4, by - 17.4)]))
    galo(g, 57, 74.5, 1.0)
    # moitas e o viajante que ficou para trás: a trilha
    for y0, w in ((97, 9), (92, 7), (88, 5), (84.5, 3.6), (81.5, 2.6), (79, 2)):
        g.traco([(54 + (97 - y0) * 0.7 - w, y0), (54 + (97 - y0) * 0.7 + w, y0 - 0.6)], 0.7, 0.5)
    for k, (x, y, rx, ry) in enumerate(((10, 94, 14, 9), (146, 93, 15, 10), (28, 98, 9, 5), (126, 98, 10, 6))):
        folhagem(g, x, y, rx, ry, semente=110 + k)
    for x, y in ((40, 91), (72, 92), (90, 97), (106, 92)):
        tufo(g, x, y, 5.5, 0.1, 5)
    return g.salvar("fumaca")


def mestre_sentado(g, x, y, e, vira, copa):
    """Um Mestre na cadeira, visto de longe: encosto alto, corpo escuro e o chapéu (ou lenço) de cada um."""
    p = lambda dx, dy: (x + dx * e * vira, y + dy * e)
    g.limpar(g.elipse(x, y - 9 * e, 6.4 * e, 13 * e))
    for dx in (3.6, 5.0):                                                                  # a cadeira
        g.traco([p(dx, 0), p(dx, -13)], 0.9 * e, 0.9 * e)
    for dy in (-13, -10.4, -5):
        g.traco([p(3.4, dy), p(5.2, dy)], 0.8 * e, 0.8 * e)
    g.traco([p(-3.4, 0), p(-3.4, -5)], 0.8 * e, 0.8 * e)
    g.traco([p(-3.8, -5), p(5, -5)], 1.2 * e, 1.2 * e)
    g.tinta(g.poli([p(-2.2, -5), p(-2.4, -10), p(-0.8, -12.4), p(2.0, -12.4), p(3.0, -9.6), p(3.0, -5)]))
    g.traco([p(1, -6), p(-4.6, -6.2), p(-5.0, 0)], 2.4 * e, 1.6 * e)                       # as pernas
    g.traco([p(-0.6, -10.4), p(-4.4, -8.0)], 1.5 * e, 1.1 * e)
    cx, cy = p(0.2, -15)
    g.limpar(g.elipse(cx, cy, 2.9 * e, 3.0 * e))
    g.tinta(g.elipse(cx, cy, 2.9 * e, 3.0 * e) & ~g.elipse(cx - 0.8 * e * vira, cy, 2.0 * e, 2.2 * e))
    if copa == "largo":
        g.traco([p(-5.4, -16.6), p(5.6, -16.9)], 1.5 * e, 1.5 * e)
        g.tinta(g.poli([p(-2.6, -17), p(-2.0, -20.6), p(2.4, -20.8), p(3.0, -17)]))
    elif copa == "palha":
        g.traco([p(-4.6, -16.6), p(4.8, -16.8)], 1.1 * e, 1.1 * e)
        g.contorno([p(-2.6, -17), p(-1.6, -19.8), p(2.0, -20), p(3.0, -17)], 0.8 * e)
    elif copa == "lenco":
        g.tinta(g.poli([p(-2.9, -16), p(0.2, -19), p(3.2, -16.2), p(4.8, -12.6), p(2.6, -14.4)]))
    elif copa == "capuz":                                                                  # a pele do capuz em volta do rosto
        g.contorno([(cx + 3.7 * e * math.cos(a), cy + 3.9 * e * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 16)], 1.5 * e)
        for a in np.linspace(math.pi, 2 * math.pi, 7):
            g.traco([(cx + 3.6 * e * math.cos(a), cy + 3.8 * e * math.sin(a)), (cx + 5.0 * e * math.cos(a), cy + 5.2 * e * math.sin(a))], 0.9 * e, 0.4 * e)
    elif copa == "lua":                                                                    # o chapéu com a lua em pé
        g.traco([p(-4.8, -16.7), p(5.0, -16.9)], 1.4 * e, 1.4 * e)
        g.traco([p(3.4 * math.cos(a) + 0.4, -20.8 + 3.2 * math.sin(a)) for a in np.linspace(0.9, 4.7, 16)], 1.2 * e, 1.2 * e)
    else:                                                                                  # cabelo em pé
        for dx, dy in ((-2.6, -18.6), (-1.0, -20.6), (0.8, -21), (2.6, -20), (3.8, -17.6)):
            g.traco([p(0.4 + dx * 0.4, -16), p(dx, dy)], 1.5 * e, 0.4 * e)


def noite():
    """A Noite dos Mestres: a meia-lua de cadeiras em volta do fogo, a lua alta e o jogador chegando com o galo dele."""
    g = Gravura(41)
    lx, ly = 118, 19
    d = np.hypot(g.x - lx, g.y - ly)
    # noite: linhas cheias, que afinam perto da lua e do horizonte
    g.buril(g.abaixo(lambda x: x * 0) & (g.y < 72), np.clip(0.86 - (g.y - 8) / 105 - 5.5 / np.maximum(d, 1), 0.12, 0.86), 0, 2.7, 0.9)
    g.limpar(g.elipse(lx, ly, 9.4))
    g.contorno([(lx + 9 * math.cos(a), ly + 9 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 40)], 0.8)
    for x, y, q in ((-3, -2, 1.7), (2.6, 2.6, 2.2), (3.2, -4, 1.1)):
        g.buril(g.elipse(lx + x, ly + y, q), 0.5, 45, 1.5, 0.6)
    r = random.Random(5)
    for _ in range(17):
        x, y = r.uniform(9, 147), r.uniform(8, 38)
        if math.hypot(x - lx, y - ly) > 15:
            q = r.choice((0.9, 1.4, 2.2))
            g.traco([(x - q, y), (x + q, y)], 1.0, 1.0, papel=True)
            g.traco([(x, y - q), (x, y + q)], 1.0, 1.0, papel=True)
    pico(g, [(-10, 62), (16, 48), (34, 57), (56, 50), (80, 62)], 72, 0.6, 51)
    pico(g, [(76, 62), (102, 51), (120, 58), (142, 47), (170, 62)], 72, 0.6, 53)
    f = lambda x: 66 + 5 * ((x - 78) / 78) ** 2
    m = g.abaixo(f)
    g.limpar(m)
    fx, fy = 78, 83
    perto = np.hypot((g.x - fx) / 1.9, g.y - fy)
    # o chão clareia em volta do fogo
    g.buril(m, np.clip((perto - 17) / 38, 0, 0.62), 4, 2.7, 0.8)
    g.traco([(x, float(f(np.float32(x)))) for x in np.linspace(0, L, 90)], 0.8, 0.8)
    # a meia-lua, dos de trás para os da frente
    for x, y, e, vira, copa in ((78, 70.5, 0.78, 1, "largo"), (61, 71.5, 0.82, -1, "lenco"), (95, 71.5, 0.82, 1, "palha"), (45, 74.5, 0.88, -1, "largo"),
                                (111, 74.5, 0.88, 1, "pe"), (31, 79.5, 0.96, -1, "capuz"), (125, 79.5, 0.96, 1, "lua"), (19, 86.5, 1.06, -1, "palha"), (137, 86.5, 1.06, 1, "lenco")):
        mestre_sentado(g, x, y, e, vira, copa)
    # o fogo
    g.limpar(g.elipse(fx, fy - 5, 9, 9.5))
    for a in ((-7, 1.4, 5, -2.4), (7, 1.4, -5, -2.4), (-3, 2.2, 2, -3)):
        g.traco([(fx + a[0], fy + a[1]), (fx + a[2], fy + a[3])], 2.2, 1.6)
    chama = bezier((fx - 5.6, fy - 2), (fx - 8, fy - 8), (fx - 2.4, fy - 11), (fx - 2, fy - 17), n=10) \
        + bezier((fx - 2, fy - 17), (fx + 2.4, fy - 13), (fx + 2.4, fy - 10), n=6) + bezier((fx + 3.6, fy - 13), (fx + 8.4, fy - 7), (fx + 5.6, fy - 2), n=8)
    g.limpar(g.poli(chama))
    g.contorno(chama, 1.1)
    dentro = bezier((fx - 2.6, fy - 2.4), (fx - 3.8, fy - 6), (fx + 0.4, fy - 10), n=8) + bezier((fx + 0.4, fy - 10), (fx + 3.8, fy - 6), (fx + 2.6, fy - 2.4), n=8)
    g.buril(g.poli(dentro), 0.55, 90, 2.0)
    g.traco(dentro, 0.8, 0.8)
    for x, y in ((fx - 1.5, fy - 21), (fx + 3.5, fy - 25), (fx + 0.4, fy - 30)):
        g.limpar(g.elipse(x, y, 1.5))
        g.ponto(x, y, 0.65)
    for k in range(9):
        a = math.pi * k / 8
        pedra(g, fx - 10 * math.cos(a), fy + 2.4 + 2.8 * math.sin(a), 1.9, 1.7, semente=60 + k)
    galo(g, 60, 95, 1.15)
    for x, y in ((14, 95), (92, 96), (108, 93.5), (144, 95), (36, 96)):
        tufo(g, x, y, 5.0, 0.1, 5)
    return g.salvar("noite")


LUGARES = {"braseiro": braseiro, "mare": mare, "verdejar": verdejar, "cascalho": cascalho, "ventania": ventania, "faisca": faisca,
           "terreiro": terreiro, "granizo": granizo, "penumbra": penumbra, "fumaca": fumaca, "noite": noite}


if __name__ == "__main__":
    pedidos = sys.argv[1:] or list(LUGARES)
    for nome in pedidos:
        LUGARES[nome]()
    print("lugares:", ", ".join(pedidos))
