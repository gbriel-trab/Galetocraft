"""Os oito planos infalíveis do Trio do Papo Furado, desenhados por eles mesmos a giz de cera (evento 'milho').

    python3 gerar_planos.py                grava textures/gui/trio/<plano>.png
    python3 gerar_planos.py --ver FOLHA    só mostra os oito juntos

A folha tem 62 x 80 unidades, o tamanho em que aparece na tela, e é gravada com o dobro disso. Nada escrito: quem olha o desenho entende o
plano, e quase sempre entende também por que ele não vai dar certo.
"""
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

L, A, FINO, GRAVA = 62, 80, 6, 2
SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/trio"
VERDE, MATO, MARROM, AZUL, CEU, AMARELO, OURO, LARANJA, VERMELHO, ROXO, ROSA, PRETO, CINZA, TURQUESA = (
    "#4C9A3B", "#2F6E33", "#7A4B26", "#3C68B8", "#7FB4E0", "#F4C52C", "#D99A1C", "#EE8A2E", "#D23C32", "#7343A0", "#EE86A8", "#33302E", "#8C8F98", "#1F8482")


def rgb(cor):
    return np.array([int(cor[i:i + 2], 16) for i in (1, 3, 5)], float)


def _ruido(rnd, raio):
    n = Image.fromarray((rnd.random((A * FINO, L * FINO)) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(raio))
    n = np.asarray(n, float)
    return np.clip((n - n.mean()) / (n.std() * 4) + 0.5, 0, 1)


def curva(pontos, fecha=False):
    """Uma linha macia que passa por todos os pontos."""
    p = [np.array(q, float) for q in pontos]
    if len(p) < 3:
        return p
    p = [p[-1]] + p + p[:2] if fecha else [p[0]] + p + [p[-1]]
    s = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for t in np.linspace(0, 1, 10, endpoint=False):
            s.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    return s + [p[-2]]


def roda(cx, cy, rx, ry=None, n=14, de=0, ate=360):
    ry = ry or rx
    return [(cx + rx * math.cos(math.radians(a)), cy + ry * math.sin(math.radians(a))) for a in np.linspace(de, ate, n, endpoint=ate - de < 360)]


class Folha:
    """Uma folha arrancada do caderno e uma caixa de giz de cera."""

    def __init__(self, semente):
        self.r, self.n = random.Random(semente), np.random.default_rng(semente)
        self.grao, mancha = _ruido(self.n, 1.1), _ruido(self.n, 26)
        self.im = rgb("#F6EACB") * (0.955 + 0.05 * self.grao[..., None] + 0.05 * mancha[..., None])
        self.furos()

    def _giz(self, forma, cor, forca=1.0):
        """O giz pega nos altos do papel e falha nos baixos."""
        m = np.asarray(forma.filter(ImageFilter.GaussianBlur(1.3)), float) / 255
        a = (np.clip((m * 1.62 - self.grao * 0.95) * 2.2, 0, 1) * 0.94 * forca)[..., None]
        self.im = self.im * (1 - a) + a * rgb(cor) * (0.92 + 0.16 * (1 - self.grao[..., None]))

    def _nova(self):
        f = Image.new("L", (L * FINO, A * FINO))
        return f, ImageDraw.Draw(f)

    def _linha(self, d, p, grossa):
        p = [(x * FINO, y * FINO) for x, y in p]
        g = grossa * FINO
        d.line(p, 255, max(1, round(g)), "curve")
        for x, y in (p[0], p[-1]):
            d.ellipse((x - g / 2, y - g / 2, x + g / 2, y + g / 2), 255)

    def risco(self, pontos, cor=PRETO, grossa=1.5, fecha=False, treme=0.28, reto=False, vezes=1):
        for _ in range(vezes):
            p = [(x + self.r.uniform(-treme, treme), y + self.r.uniform(-treme, treme)) for x, y in pontos]
            f, d = self._nova()
            self._linha(d, (p + p[:1] if fecha else p) if reto else curva(p, fecha), grossa * self.r.uniform(0.9, 1.1))
            self._giz(f, cor)
        return self

    def encher(self, pontos, cor, giro=38, passo=1.75, grossa=1.8, reto=False, forca=0.95):
        """Vai e vem até cobrir, sem passar muito da beira."""
        f, d = self._nova()
        dentro, q = self._nova()
        p = pontos if reto else curva(pontos, True)
        q.polygon([(x * FINO, y * FINO) for x, y in p], 255)
        cx, cy = np.mean([x for x, _ in p]), np.mean([y for _, y in p])
        c, s = math.cos(math.radians(giro)), math.sin(math.radians(giro))
        longe = max(math.hypot(x - cx, y - cy) for x, y in p) + 3
        for i, k in enumerate(np.arange(-longe, longe, passo)):
            k += self.r.uniform(-0.25, 0.25)
            e = [(cx + c * t - s * k, cy + s * t + c * k) for t in (-longe, longe)]
            self._linha(d, e, grossa)
        dentro = dentro.filter(ImageFilter.GaussianBlur(FINO * 0.35))
        self._giz(Image.fromarray((np.asarray(f, float) * np.asarray(dentro, float) / 255).astype(np.uint8)), cor, forca)
        return self

    def forma(self, pontos, cor, contorno=None, grossa=1.3, giro=38, reto=False):
        self.encher(pontos, cor, giro, reto=reto)
        return self.risco(pontos, contorno or PRETO, grossa, True, 0.2, reto)

    def furos(self):
        """A beira de cima, arrancada da espiral."""
        self.alfa = np.ones((A * FINO, L * FINO))
        for x in np.arange(4, L, 6.0):
            y, xx = np.ogrid[:A * FINO, :L * FINO]
            self.alfa[((xx / FINO - x) ** 2 + (y / FINO - 1.9) ** 2) < 1.35 ** 2] = 0
            if self.r.random() < 0.6:
                self.alfa[(abs(xx / FINO - x) < 0.8) & (y / FINO < 1.9)] = 0
        dente = np.repeat([self.r.uniform(0, 0.55) for _ in range(L)], FINO)
        self.alfa[np.arange(A * FINO)[:, None] / FINO > A - dente[None]] = 0

    def pronta(self, vezes=GRAVA):
        h, w = self.alfa.shape
        lado = np.linspace(0, 1, w)[None, :, None]
        im = self.im * (1.0 - 0.10 * np.clip((lado - 0.9) / 0.1, 0, 1)) * (1 - 0.08 * np.clip((0.06 - lado) / 0.06, 0, 1))
        t = np.dstack([np.clip(im, 0, 255), self.alfa * 255]).astype(np.uint8)
        t = Image.fromarray(t, "RGBA").resize((L * vezes, A * vezes), Image.BOX)
        a = np.asarray(t).copy()
        a[..., 3] = np.where(a[..., 3] > 127, 255, 0)
        return Image.fromarray(a, "RGBA")


# ---------------------------------------------------------------- o que eles sabem desenhar

def chao(f, y=69, cor=VERDE):
    f.risco([(3, y), (16, y - 1), (32, y + 0.6), (47, y - 0.6), (59, y)], cor, 2.2, vezes=2)
    for x in range(6, 60, 7):
        f.risco([(x, y - 0.5), (x + 0.7, y - 3)], cor, 1, reto=True)


def sol(f, x=9, y=12):
    f.encher(roda(x, y, 4.6), AMARELO).risco(roda(x, y, 4.8), OURO, 1.2, True)
    for a in range(0, 360, 45):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        f.risco([(x + c * 6.6, y + s * 6.6), (x + c * 9, y + s * 9)], AMARELO, 1.3, reto=True)


def galeto(f, x, y, s, cor, olho="ponto", vira=1, contorno=PRETO, giro=0):
    """De perfil. {@code y} é o chão."""
    c, sn = math.cos(math.radians(giro)), math.sin(math.radians(giro))
    meio = (x, y - 1.75 * s)

    def p(px, py):
        px *= vira
        return meio[0] + (px * c - py * sn) * s, meio[1] + (px * sn + py * c) * s

    def poli(*pts):
        return [p(*q) for q in pts]
    for k in (-0.28, 0.3):
        f.risco(poli((k, 0.75), (k, 1.65), (k + 0.38, 1.7)), LARANJA, 1.15, reto=True)
    for dx, dy in ((-1.75, -1.05), (-1.95, -0.45), (-1.8, 0.1)):
        f.risco(poli((-0.7, 0), ((dx - 0.7) / 2, dy * 0.75), (dx, dy)), cor, 1.7)
    f.forma(poli(*roda(0, 0, 1.05, 0.88)), cor, contorno, 1.1)
    f.forma(poli(*roda(0.72, -1.05, 0.62, 0.62)), cor, contorno, 1.1)
    f.forma(poli((1.28, -1.25), (1.95, -0.95), (1.26, -0.75)), LARANJA, contorno, 0.8, reto=True)
    for k in range(3):
        f.encher(poli(*roda(0.38 + 0.32 * k, -1.78 + 0.1 * abs(k - 1), 0.23, 0.3)), VERMELHO, passo=0.9)
    f.risco(poli((-0.45, -0.1), (0, 0.35), (0.45, -0.05)), contorno, 1)
    olhar(f, *p(0.86, -1.15), s * 0.24, olho)


def olhar(f, x, y, r, jeito):
    if jeito == "tonto":  # um caracol
        f.encher(roda(x, y, r * 2), "#FFFFFF", passo=0.8)
        f.risco([(x + r * 0.28 * t * math.cos(t * 1.25), y + r * 0.28 * t * math.sin(t * 1.25)) for t in np.linspace(0, 7, 16)], PRETO, 0.7, treme=0)
    elif jeito == "dorme":
        f.risco([(x - r * 1.5, y), (x, y + r * 1.1), (x + r * 1.5, y)], PRETO, 0.9, treme=0.1)
    elif jeito == "aberto":
        f.encher(roda(x, y, r * 2), "#FFFFFF", passo=0.8).risco(roda(x, y, r * 2), PRETO, 0.8, True, 0.1)
        f.encher(roda(x + r * 0.4, y, r * 0.8), PRETO, passo=0.6)
    else:
        f.encher(roda(x, y, max(r, 0.75)), PRETO, passo=0.6)


def pessoa(f, x, y, quem, bracos=((-1, -0.6), (1, -0.6)), boca="ri", s=1.0):
    """Shirin, Otto e Ndidi, como eles se desenham. {@code y} é o chão; {@code bracos} = para onde vai cada mão, em blocos do tamanho do braço."""
    alto = {"shirin": 21, "otto": 16, "ndidi": 12.5}[quem] * s
    pele = {"shirin": "#C98F5E", "otto": "#F0C6A0", "ndidi": "#7A4A2A"}[quem]
    roupa = {"shirin": TURQUESA, "otto": AZUL, "ndidi": LARANJA}[quem]
    bota = ROXO if quem == "ndidi" else MARROM
    r = 3.1 * s if quem != "ndidi" else 3.3 * s
    topo = y - alto
    ombro, quadril = topo + 2 * r + 1.4 * s, y - 4 * s
    largo = {"shirin": 2.2, "otto": 5.2, "ndidi": 2.6}[quem] * s
    for k in (-1, 1):
        f.risco([(x + k * 1.5 * s, quadril), (x + k * 1.8 * s, y), (x + k * 3.2 * s, y)], bota, 1.5, reto=True)
    if quem == "otto":
        f.forma(roda(x, (ombro + quadril) / 2, largo, (quadril - ombro) / 2 + 1.2), roupa, PRETO, 1)
    else:
        f.forma([(x - largo * 0.7, ombro), (x + largo * 0.7, ombro), (x + largo * 1.5, quadril + 1), (x - largo * 1.5, quadril + 1)], roupa, PRETO, 1, reto=True)
    for k, (bx, by) in zip((-1, 1), bracos):
        f.risco([(x + k * largo * 0.7, ombro + 1), (x + k * largo * 0.7 + bx * 5.5 * s, ombro + 1 + by * 5.5 * s)], roupa, 1.5, reto=True)
        f.encher(roda(x + k * largo * 0.7 + bx * 6 * s, ombro + 1 + by * 6 * s, 0.9), pele, passo=0.8)
    cy = topo + r
    f.forma(roda(x, cy, r), pele, PRETO, 1)
    f.risco([(x - r * 0.9, ombro - 0.6), (x, ombro + 0.4), (x + r * 0.9, ombro - 0.6)], AMARELO, 1.8).risco([(x + r * 0.7, ombro), (x + r * 1.1, ombro + 4 * s)], ROXO, 1.5, reto=True)
    if quem == "shirin":
        f.forma([(x - r, topo + 1), (x - r * 0.8, topo - 5 * s), (x + r * 0.8, topo - 5 * s), (x + r, topo + 1)], TURQUESA, PRETO, 1, reto=True)
    elif quem == "otto":
        for k in range(-2, 3):
            f.risco([(x + k * 1.2 * s, topo + 0.6), (x + k * 1.7 * s, topo - 1.8 * s)], "#C4521E", 1.3, reto=True)
        f.risco([(x - 2.4 * s, cy + 1.7 * s), (x, cy + 0.9 * s), (x + 2.4 * s, cy + 1.7 * s)], "#C4521E", 1.3)
    else:
        for k in (-1, 1):
            f.encher(roda(x + k * r * 0.8, topo + 0.2, 1.6 * s), PRETO, passo=0.8)
    for k in (-1, 1):
        if quem == "ndidi":
            f.risco(roda(x + k * 1.35 * s, cy - 0.3, 1.1 * s), AMARELO, 0.9, True, 0.05)
        f.encher(roda(x + k * 1.35 * s, cy - 0.3, 0.55), PRETO, passo=0.5)
    if boca == "canta":
        f.encher(roda(x, cy + 2.1 * s, 1.1, 1.3), VERMELHO, passo=0.6)
    elif quem != "otto":
        b = 0.7 if boca == "ri" else -0.7
        f.risco([(x - 1.4 * s, cy + 1.6 * s - b), (x, cy + 1.6 * s + b * 0.6), (x + 1.4 * s, cy + 1.6 * s - b)], PRETO, 0.8, treme=0.05)


def pergunta(f, x, y, s=1.0, cor=VERMELHO):
    f.risco([(x - 1.8 * s, y - 3 * s), (x, y - 5 * s), (x + 1.9 * s, y - 3 * s), (x, y - 0.7 * s), (x, y + 0.8 * s)], cor, 1.5 * s)
    f.encher(roda(x, y + 3.2 * s, 0.9 * s), cor, passo=0.7)


def grito(f, x, y, giro=0, s=1.0, cor=VERMELHO):
    c, sn = math.sin(math.radians(giro)), -math.cos(math.radians(giro))
    f.risco([(x, y), (x + c * 4 * s, y + sn * 4 * s)], cor, 1.5, reto=True)


def seta(f, pontos, cor=VERMELHO, grossa=1.6):
    f.risco(pontos, cor, grossa, vezes=2)
    (ax, ay), (bx, by) = pontos[-2], pontos[-1]
    a = math.atan2(by - ay, bx - ax)
    for k in (2.5, -2.5):
        f.risco([(bx, by), (bx + 3.4 * math.cos(a + k), by + 3.4 * math.sin(a + k))], cor, grossa, reto=True)


def nota(f, x, y, cor=ROXO, dupla=False):
    f.encher(roda(x, y, 1.6, 1.2), cor, passo=0.7).risco([(x + 1.4, y), (x + 1.4, y - 6)], cor, 1.1, reto=True)
    if dupla:
        f.encher(roda(x + 5, y - 0.8, 1.6, 1.2), cor, passo=0.7).risco([(x + 6.4, y - 0.8), (x + 6.4, y - 6.8)], cor, 1.1, reto=True).risco([(x + 1.4, y - 6), (x + 6.4, y - 6.8)], cor, 1.8, reto=True)
    else:
        f.risco([(x + 1.4, y - 6), (x + 3.6, y - 4.4)], cor, 1.4)


# ---------------------------------------------------------------- os planos

def moita(f):
    sol(f)
    chao(f)
    borda = [(9, 66), (5, 57), (9, 49), (8, 40), (17, 34), (25, 29), (34, 33), (42, 38), (42, 48), (46, 57), (41, 66), (25, 69)]
    f.encher(borda, VERDE, 25).encher(borda, VERDE, 115, 2.6, forca=0.8)
    f.risco(borda, MATO, 1.8, True, 0.6, vezes=2)
    for x, y in ((15, 58), (35, 60), (13, 43), (37, 46), (25, 62)):
        f.risco([(x - 3, y), (x - 1, y - 2.6), (x + 1, y), (x + 3, y - 2.6)], MATO, 1.2)
    for k in range(3):
        f.encher(roda(21.5 + 3.4 * k, 29.5 - 1.6 * (k == 1), 2, 2.8), VERMELHO, passo=1)
    for x in (20, 31):
        f.encher(roda(x, 45, 4.2), "#FFFFFF", passo=1).risco(roda(x, 45, 4.2), PRETO, 1.1, True, 0.1).encher(roda(x + 1.5, 45.6, 1.6), PRETO, passo=0.6)
    f.forma([(22.5, 50.5), (28.5, 50.5), (25.5, 57)], LARANJA, PRETO, 1, reto=True)
    for k in (21, 31):
        f.risco([(k, 67), (k, 72.5), (k + 3, 73)], LARANJA, 1.5, reto=True)
    pergunta(f, 53, 35, 1.7)


def rede(f):
    f.risco([(1, 13), (14, 14), (27, 12), (43, 14)], MARROM, 4, vezes=2).risco([(30, 13), (38, 7)], MARROM, 2.4)
    for x, y in ((40, 7), (44, 10), (36, 5), (46, 14)):
        f.encher(roda(x, y, 3, 2.2), VERDE, passo=1.2)
    chao(f, 72)
    galeto(f, 14, 70, 5, AZUL, "tonto")
    galeto(f, 38, 70, 5, VERDE, "tonto", -1)
    galeto(f, 26, 57, 5.2, CINZA, "tonto")
    a, b, c, d = (21, 17), (28, 17), (49, 72), (2, 72)
    for t in np.linspace(0, 1, 7):
        topo, pe = a[0] + (b[0] - a[0]) * t, d[0] + (c[0] - d[0]) * t
        f.risco([(topo, 17), (topo + (pe - topo) * 0.36 + math.sin(t * 6), 36), (topo + (pe - topo) * 0.74, 55), (pe, 72 + abs(math.sin(t * 9)))], PRETO, 0.9, treme=0.4)
    for t in np.linspace(0.12, 1, 8):
        y, abre = 17 + 55 * t, t ** 1.08
        x0, x1 = a[0] + (d[0] - a[0]) * abre, b[0] + (c[0] - b[0]) * abre
        f.risco([(x0, y), ((x0 + x1) / 2, y + 1.6), (x1, y)], PRETO, 0.9, treme=0.4)
    pessoa(f, 54, 71, "shirin", ((-0.9, -0.5), (0.35, 0.9)), "triste", 0.95)
    f.risco([(28, 16), (41, 32), (47, 55)], LARANJA, 1.4)
    grito(f, 50, 38, -20), grito(f, 54, 37), grito(f, 58, 38, 20)


def rodizio(f):
    meio = (31, 42)
    for i, (cor, olho) in enumerate(((AZUL, "tonto"), (VERDE, "tonto"), (CINZA, "tonto"))):
        a = math.radians(-90 + 120 * i)
        galeto(f, meio[0] + 18.5 * math.cos(a) - (1 if i else 0), meio[1] + 21 * math.sin(a) + (11 if i else 6), 5.2, cor, olho, 1 if i != 1 else -1)
    for i in range(3):
        a = -90 + 120 * i
        seta(f, [(meio[0] + 25 * math.cos(math.radians(a + k)), meio[1] + 27 * math.sin(math.radians(a + k))) for k in (42, 56, 70, 80)] if i != 1 else
             [(44, 67), (36, 71), (27, 71), (19, 67)])
    # o apito, no meio de tudo
    f.forma(roda(29, 41, 4), AMARELO, PRETO, 1.1).forma([(29, 37), (38, 37), (38, 40.5), (32, 40.5)], AMARELO, PRETO, 1.1, reto=True)
    f.encher(roda(29, 41, 1.4), PRETO, passo=0.7)
    for k in (-1, 0, 1):
        grito(f, 24 + k * 3, 34 - abs(k) * -0.8, k * 26 - 12, 0.75)


def sabao(f):
    sol(f)
    f.encher([(2, 66), (20, 63), (42, 65), (60, 63), (60, 74), (30, 76), (2, 74)], CEU, 4, 2.4).risco([(2, 66), (16, 63.5), (32, 65), (46, 63.5), (60, 65)], AZUL, 1.3)
    galeto(f, 25, 63, 7.4, AZUL, "tonto", 1, giro=-128)
    for a, b in (((10, 60), (3, 55)), ((9, 64), (2, 62)), ((12, 55.5), (7, 49))):
        f.risco([a, b], VERMELHO, 1.4, reto=True)
    r = random.Random(4)
    for i in range(15):
        x, y, t = r.uniform(5, 58), r.uniform(24, 72), r.uniform(1.4, 3.6)
        if 14 < x < 40 and 32 < y < 64:
            continue
        f.encher(roda(x, y, t), "#FFFFFF", passo=1.1, forca=0.6).risco(roda(x, y, t), CEU if i % 3 else ROSA, 1.1, True, 0.1).risco(roda(x, y, t * 0.6, n=4, de=190, ate=260), AZUL, 0.7)
    f.forma([(44, 57), (57, 54), (59, 62), (46, 65)], ROSA, PRETO, 1.2, reto=True).risco([(48.5, 60.5), (54.5, 59)], "#FFFFFF", 1.4, reto=True)
    seta(f, [(45, 14), (39, 19), (35, 28)])


def regador(f):
    f.risco([(17, 72), (18, 55), (17, 38)], MARROM, 5.5, vezes=2)
    copa = [(3, 34), (6, 23), (15, 18), (27, 19), (34, 27), (32, 37), (22, 42), (9, 41)]
    f.encher(copa, VERDE, 20).encher(copa, VERDE, 110, 2.6, forca=0.8).risco(copa, MATO, 1.7, True, 0.5, vezes=2)
    chao(f, 72)
    for x, y, cor in ((8, 16.5, VERMELHO), (21, 14, AZUL), (33, 19.5, AMARELO)):
        f.forma([(x - 3.6, y - 4), (x + 3, y - 4), (x + 3.4, y + 3), (x - 4, y + 3)], cor, PRETO, 1.1, reto=True)
        f.risco([(x + 3, y + 1.4), (x + 7.4, y - 3.4)], cor, 1.8, reto=True).risco([(x + 6, y - 5), (x + 9, y - 2.4)], PRETO, 1.2, reto=True)
        f.risco([(x - 3.4, y - 3), (x - 6.4, y - 1), (x - 3.8, y + 2)], PRETO, 1.1)
    r = random.Random(2)
    for i in range(24):
        x, y = r.uniform(34, 60), r.uniform(17, 68)
        f.risco([(x, y), (x - 0.9, y + 3)], AZUL if i % 2 else CEU, 1.2, reto=True)
    f.encher([(36, 71), (47, 69), (59, 71), (57, 75), (40, 75)], CEU, 3, 1.8)
    pessoa(f, 48, 71, "shirin", ((-0.55, 0.85), (0.55, 0.85)), "triste", 1.25)


def claque(f):
    f.risco([(2, 71), (2, 34)], MARROM, 2, reto=True)
    peles = ["#7A4A2A", "#F0C6A0", "#C98F5E", "#4E2F1C", "#E0AC7C", "#A56B3E", "#F6D8BC", "#8A5732"]
    roupas = [VERMELHO, AZUL, VERDE, ROXO, AMARELO, TURQUESA, ROSA, LARANJA]
    i = 0
    for fila, y in enumerate((35, 49, 63)):
        for x in ((8, 18, 28) if fila % 2 == 0 else (13, 23, 33)):
            cor = roupas[(i * 3) % 8]
            f.risco([(x - 2.5, y + 5), (x - 5, y - 2)], cor, 1.5, reto=True).risco([(x + 2.5, y + 5), (x + 5, y - 2)], cor, 1.5, reto=True)
            f.encher([(x - 3, y + 3), (x + 3, y + 3), (x + 3.6, y + 8), (x - 3.6, y + 8)], cor, reto=True)
            f.forma(roda(x, y, 3.4), peles[i % 8], PRETO, 1)
            for k in (-1.2, 1.2):
                f.encher(roda(x + k, y - 0.8, 0.5), PRETO, passo=0.5)
            f.encher(roda(x, y + 1.4, 1.2, 1.1), VERMELHO, passo=0.6)
            i += 1
        f.risco([(2, y + 8.5), (20, y + 8), (39, y + 8.5)], MARROM, 2.4)
    pessoa(f, 53, 71, "ndidi", ((-0.4, 0.9), (0.4, 0.9)), "triste", 1.1)
    for a, b in ((-50, 6), (0, 9), (50, 6)):
        grito(f, 21 + a * 0.24, 27 - b * 0.35, a * 0.7, 1.3)
    seta(f, [(37, 22), (45, 17), (56, 17)], AZUL, 1.8)
    f.risco([(50, 36), (57, 45)], VERMELHO, 1.7, reto=True).risco([(57, 36), (50, 45)], VERMELHO, 1.7, reto=True)


def cantiga(f):
    f.encher([(47, 7), (54, 11), (55, 19), (48, 24), (51, 16)], AMARELO, passo=1.3).risco([(47, 7), (54, 11), (55, 19), (48, 24), (50.5, 16)], OURO, 1.2, True)
    for x, y in ((38, 9), (59, 28), (30, 16)):
        f.risco([(x - 1.6, y), (x + 1.6, y)], OURO, 1, reto=True).risco([(x, y - 1.6), (x, y + 1.6)], OURO, 1, reto=True)
    chao(f, 71)
    pessoa(f, 14, 70, "otto", ((-0.9, -0.2), (0.9, -0.5)), "canta", 1.55)
    nota(f, 27, 40), nota(f, 33, 31, AZUL, True), nota(f, 20, 27, VERMELHO)
    galeto(f, 43, 71, 7.2, CINZA, "dorme", 1)
    for x, y, r in ((55, 50, 1.1), (57, 45.5, 1.7), (57.5, 39, 2.4)):
        f.risco(roda(x, y, r), AZUL, 1, True, 0.1)


def fantasia(f):
    sol(f)
    chao(f)
    galeto(f, 17, 68, 8, LARANJA, "aberto", 1)
    galeto(f, 45, 68, 8, LARANJA, "ponto", -1, giro=0)
    # a costura do lado de fora, o remendo e as botas de quem está dentro
    for y in np.arange(48.5, 61, 2.6):
        f.risco([(44, y), (47.4, y + 0.6)], PRETO, 1.1, reto=True)
    f.risco([(45.6, 47), (45.4, 54), (45.8, 61.5)], PRETO, 0.9)
    f.forma([(49, 52), (53.4, 51.4), (54, 56), (49.6, 56.6)], AZUL, PRETO, 0.9, reto=True)
    for x in (42, 48.6):
        f.forma([(x - 1.6, 63), (x + 1.4, 63), (x + 1.4, 67), (x - 3.2, 69.6), (x - 4, 67.4), (x - 1.6, 66.4)], ROXO, PRETO, 1, reto=True)
    f.risco([(38.4, 44.6), (33.5, 45.4)], PRETO, 1, reto=True)
    pergunta(f, 31, 30, 2.1)


PLANOS = [moita, rede, rodizio, sabao, regador, claque, cantiga, fantasia]


def desenhar(plano):
    f = Folha(sum(map(ord, plano.__name__)))
    plano(f)
    return f


def main():
    if sys.argv[1:2] == ["--ver"]:
        v = 5
        folha = Image.new("RGB", (4 * (L * v + 12) + 12, 2 * (A * v + 12) + 12), "#3A2114")
        for i, p in enumerate(PLANOS):
            im = desenhar(p).pronta(GRAVA).resize((L * v, A * v), Image.LANCZOS)
            folha.paste(im, (12 + i % 4 * (L * v + 12), 12 + i // 4 * (A * v + 12)), im)
        folha.save(sys.argv[2])
        return
    SAIDA.mkdir(parents=True, exist_ok=True)
    for p in PLANOS:
        desenhar(p).pronta().save(SAIDA / (p.__name__ + ".png"), optimize=True)
    print(len(PLANOS), "planos em", SAIDA)


if __name__ == "__main__":
    main()
