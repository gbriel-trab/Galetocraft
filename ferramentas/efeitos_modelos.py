"""Os modelos 3D dos efeitos dos golpes, em cubinhos. Cada um é montado uma vez só, em cinco tons (do escuro ao brilho), e pintado no jogo
com a paleta do elemento: a mesma garra pode ser de fogo, de gelo ou de pedra. Nada aqui é figura chapada: tudo tem frente, lado e fundo.

Eixos: y para cima. O que tem direção (bico, garra, lança, raio...) aponta para +y, e o "alto" dele, quando voa deitado, é -x. O que fica de
pé e tem cara (olho, carta, espelho...) olha para +z. O que deita no chão (redemoinho, rachadura) está no plano xz.
Tons: 1 a 5 são sólidos; 6 é o tom 3 transparente e 7 é o tom 4 transparente (a pele da bolha, o halo do raio).

Quem usa: ferramentas/efeitos_golpes.py, que grava os usados em galetocraft_dados/efeitos_modelos.bin.
"""
import gzip
import math
import struct

import numpy as np

# ------------------------------------------------------------------ paletas: contorno, escuro, médio, claro, brilho
PALETAS = {
    "fogo": "#8A1C08 #D43A0E #FF6A1E #FFAE30 #FFF0A0", "agua": "#123A8C #1F5FD0 #3A8DFF #8FD0FF #F0FBFF",
    "planta": "#1C5A26 #2F8A3C #4CC24C #A6E86A #F4FFD0", "terra": "#4A2C14 #7A4A22 #A9703A #D29E5C #F2D8A0",
    "ar": "#3F7E9C #68AECA #9EDCEC #D6F5FB #FFFFFF", "eletrico": "#B06800 #F0A000 #FFD83A #FFF08A #FFFFFF",
    "gelo": "#1E7E9E #35A8CC #5CDCEC #B8F6FB #FFFFFF", "escuridao": "#1A1236 #38286A #6A55B0 #A99BE0 #F0E8FF",
    "neutro": "#4C5066 #8088A2 #BDC3D2 #F1E8D4 #FFFCF0", "ouro": "#8A5206 #C8841A #F0B428 #FFE27A #FFFCE0",
    "areia": "#7A5426 #AA8040 #D6AA5C #EECC88 #FBEBBE", "magma": "#3A1410 #8A2010 #E8480F #FF9A2A #FFF0A0",
    "veneno": "#3A1658 #6A2A94 #9A46C8 #B8E04A #F0FFB0", "lodo": "#33241A #56402A #7E6038 #AC8E5C #DCC898",
    "rosa": "#8E2858 #CC4684 #F480B0 #FFC0DC #FFF4FA", "sangue_frio": "#1C3A50 #3E647E #6A94AC #B4D4E0 #F4FCFF",
    "cobre": "#5A2A12 #96501E #D07838 #F4B070 #FFE8C8", "cinza": "#2C2828 #524A49 #7C7472 #B4ACA8 #ECE6E0",
    "cristal": "#52288A #8450C8 #B282F0 #DCC0FF #FBF4FF", "porcelana": "#3A62A0 #7EA0D0 #DCE6F0 #F6F8FA #FFFFFF",
    "som": "#3C2A80 #5B48C8 #6FB4FF #BDF0FF #FFFFFF", "madeira": "#3C2412 #64401E #946234 #C89458 #F0D0A0",
}


class Forma:
    """Um bloco de cubinhos vazio, com o zero no meio. {n}: quantos cubinhos cabem no tamanho inteiro do efeito."""
    def __init__(s, n, nx=None, ny=None, nz=None):
        s.n = n; d = (nx or n, ny or n, nz or n); s.x, s.y, s.z = (np.mgrid[0:d[0], 0:d[1], 0:d[2]].astype(float) + 0.5 - np.array(d).reshape(3, 1, 1, 1) / 2); s.t = np.zeros(d, np.uint8)

    def loc(s, c, rot=(0, 0, 0)):
        p = [s.x - c[0], s.y - c[1], s.z - c[2]]
        for e, (i, j) in ((2, (0, 1)), (1, (2, 0)), (0, (1, 2))):  # desfaz z, y, x
            a = math.radians(-rot[e]); p[i], p[j] = p[i] * math.cos(a) - p[j] * math.sin(a), p[i] * math.sin(a) + p[j] * math.cos(a)
        return p

    def caixa(s, c, l, rot=(0, 0, 0)): u = s.loc(c, rot); return (abs(u[0]) <= l[0] / 2) & (abs(u[1]) <= l[1] / 2) & (abs(u[2]) <= l[2] / 2)
    def ovo(s, c, r, rot=(0, 0, 0)): u = s.loc(c, rot); r = r if hasattr(r, "__len__") else (r, r, r); return (u[0] / r[0]) ** 2 + (u[1] / r[1]) ** 2 + (u[2] / r[2]) ** 2 <= 1

    def seg(s, a, b, ra, rb=None):
        """Um bastão de a até b, que afina de ra para rb."""
        rb = ra if rb is None else rb; d = [b[i] - a[i] for i in range(3)]; q = sum(k * k for k in d) or 1
        t = np.clip(((s.x - a[0]) * d[0] + (s.y - a[1]) * d[1] + (s.z - a[2]) * d[2]) / q, 0, 1)
        return np.sqrt((s.x - a[0] - t * d[0]) ** 2 + (s.y - a[1] - t * d[1]) ** 2 + (s.z - a[2] - t * d[2]) ** 2) <= ra + (rb - ra) * t

    def fita(s, pontos, raios):
        m = np.zeros(s.t.shape, bool)
        for (a, b), (ra, rb) in zip(zip(pontos, pontos[1:]), zip(raios, raios[1:])): m |= s.seg(a, b, ra, rb)
        return m

    def rev(s, f): return np.hypot(s.x, s.z) <= f(s.y)

    def prisma(s, pontos, z0, z1, u=None, v=None):
        """Um polígono do plano xy com grossura."""
        u = s.x if u is None else u; v = s.y if v is None else v; m = np.zeros(s.t.shape, bool)
        for (x0, y0), (x1, y1) in zip(pontos, pontos[1:] + pontos[:1]):
            with np.errstate(divide="ignore", invalid="ignore"): m ^= ((y0 > v) != (y1 > v)) & (u < (x1 - x0) * (v - y0) / ((y1 - y0) or 1e-9) + x0)
        return m & (s.z >= z0) & (s.z <= z1)

    def toro(s, c, R, r, eixo="y"):
        x, y, z = s.x - c[0], s.y - c[1], s.z - c[2]; a, b, k = {"y": (x, z, y), "z": (x, y, z), "x": (y, z, x)}[eixo]; return (np.hypot(a, b) - R) ** 2 + k ** 2 <= r * r

    def poe(s, m, tom): s.t = np.where(m, tom, s.t).astype(np.uint8); return s

    def pele(s, semente=1, ruido=0.12, bordas=True):
        """O tom de cada cubinho: um pouco mais claro em cima, mais escuro embaixo, e uns salpicos, como a textura de um bicho do jogo."""
        t = s.t.astype(int); cheio = (t > 0) & (t < 6); r = np.random.default_rng(semente).random(t.shape); g = np.pad(t > 0, 1)
        if bordas: t = np.where(cheio & ~g[1:-1, 2:, 1:-1] & (r < 0.6), t + 1, t); t = np.where(cheio & ~g[1:-1, :-2, 1:-1], t - 1, t)
        q = np.random.default_rng(semente + 77).random(t.shape); t = np.where(cheio & (q < ruido / 2), t - 1, np.where(cheio & (q > 1 - ruido / 2), t + 1, t))
        s.t = np.where(cheio, np.clip(t, 1, 5), s.t).astype(np.uint8); return s


F = Forma
def roda(n, r, y=0, a0=0): return [(r * math.cos(a0 + 2 * math.pi * k / n), y, r * math.sin(a0 + 2 * math.pi * k / n)) for k in range(n)]
def curva(f, n=9): return [f(k / (n - 1)) for k in range(n)]
def bagunca(f, k=1.7, fase=0.0): return np.sin(f.x * 0.9 * k + fase) * np.cos(f.y * 0.8 * k - fase) + np.sin(f.z * 1.1 * k + 1 + fase) * np.cos(f.x * 0.7 * k)


# ------------------------------------------------------------------ o corpo do galo em luz
def bico():
    q = []
    for abre in (26, 13, 0):
        f = F(22, 18, 24, 10); a = math.radians(abre)
        for lado, comp, r in ((-1, 21, 4.2), (1, 15, 3.2)):
            def ponta(t, c=comp, l=lado): u, w = c * t, l * (1.6 + (1.4 * math.sin(t * 3) if l < 0 else 0)) * (1 - t * 0.9); return (u * math.sin(a) * l + w * math.cos(a), -11 + u * math.cos(a), 0)
            p = curva(ponta, 8); m = f.fita(p, [r * (1 - 0.8 * k / 7) for k in range(8)]); f.poe(m, 3 if lado > 0 else 4)
            if lado < 0: f.poe(m & (f.y > 5), 5)
        f.poe((f.t > 0) & (f.y < -9), 2).poe((f.t > 0) & (abs(f.y + 5) < 1.2) & (abs(f.z) > 2.6) & (f.x < -1), 1); q.append(f.pele(3))
    return q


def espora():
    f = F(20, 14, 22, 8); p = curva(lambda t: (5 - 9 * t * t, -10 + 20 * t, 0), 9)
    return [f.poe(f.fita(p, [3.6 - 3.0 * k / 8 for k in range(9)]), 4).poe((f.t > 0) & (f.y > 5), 5).poe((f.t > 0) & (f.y < -7), 2).poe((f.t > 0) & (abs(f.y + 5.5) < 1), 3).pele(5)]


def pata():
    f = F(22, 22, 24, 14); f.poe(f.seg((0, -12, 0), (0, -2, 0), 2.6, 3), 3)
    for x, z, c in ((-8, 2, 11), (0, 4, 12), (8, 2, 11)):
        a, b, p = (x * 0.3, -1, 0), (x * 0.8, c * 0.45, z), (x, c * 0.72, z * 0.7); f.poe(f.fita([a, b, p], [2.7, 2.2, 1.9]), 3).poe(f.seg(p, (x * 1.12, c, -1), 1.7, 0.4), 5)
    f.poe(f.fita([(0, -2, -1), (0, -5, -5), (0, -7, -6)], [2.3, 1.9, 0.5]), 4)
    return [f.poe((f.t == 3) & (np.floor(f.y) % 4 == 0), 2).pele(7)]


def asa():
    f = F(26, 24, 28, 8)
    for k in range(7):
        a = math.radians(-12 + 13 * k); c = 24 - 1.9 * k; o = (-8, -10); d = (math.sin(a), math.cos(a)); z = (k - 3) * 0.55
        f.poe(f.caixa((o[0] + d[0] * c / 2, o[1] + d[1] * c / 2, z), (4.4, c, 1.6), (0, 0, -math.degrees(a))), 4 if k % 2 else 3); f.poe(f.caixa((o[0] + d[0] * (c - 2), o[1] + d[1] * (c - 2), z), (4.4, 4, 1.6), (0, 0, -math.degrees(a))), 5)
    f.poe(f.seg((-9, -11, 0), (6, -7, 0), 3.4, 2), 2).poe(f.seg((-8, -8, 0), (-3, 3, 0), 3.4, 1.8), 3)
    return [f.pele(9, 0.1)]


def pluma():
    f = F(22, 12, 24, 6); z = f.z - (f.y / 12) ** 2 * 1.6; larg = np.interp(f.y, [-9, -6, 0, 6, 11.5], [0, 3.6, 5, 4, 0.4]); m = (abs(f.x) <= larg) & (abs(z) <= 1)
    f.poe(m, 4).poe(m & ((np.floor(f.y - abs(f.x) * 0.8) % 4) == 0), 3).poe(m & (f.y > 6), 5).poe((abs(f.x) <= 0.9) & (abs(z) <= 1.5) & (f.y < 9), 2)
    return [f.pele(4, 0.06, False)]


def cauda():
    f = F(26, 24, 26, 10)
    for k in range(5):
        d = (k - 2) * 1.5; f.poe(f.fita(curva(lambda t: (-9 + (5 + 4.5 * k) * t ** 1.6, -12 + (24 - 2.6 * k) * math.sin(t * 1.75), d * (0.4 + t)), 9), [1.6, 2, 2.2, 2.3, 2.3, 2.1, 1.8, 1.3, 0.6]), 3 + k % 2)
    return [f.poe((f.t > 0) & (f.y > 7), 5).poe(f.ovo((-9, -11, 0), 3.4), 2).pele(11)]


def punho():
    f = F(18, 16, 20, 14); f.poe(f.caixa((0, 1, 0), (12, 9, 11)), 3)
    for k in range(4): f.poe(f.caixa((-4.6 + 3.1 * k, 6.2, 0.6), (2.6, 4.6, 10.4)), 4).poe(f.caixa((-4.6 + 3.1 * k, 3, 5.4), (2.6, 6, 2.6)), 4)
    return [f.poe(f.seg((-6.5, -1, 3), (1, 1, 6.4), 1.9), 5).poe(f.caixa((0, -7, 0), (9, 7, 8)), 3).poe(f.caixa((0, -5.4, 0), (11, 2.6, 10)), 5).pele(13, 0.08)]


def palma():
    """A mão aberta: a palma olha para +y, os dedos apontam para -x."""
    f = F(22, 24, 9, 18); f.poe(f.caixa((3, 0, 0), (11, 4.6, 13)), 3).poe(f.caixa((3, 2, 0), (8, 2, 9)), 4)
    for k, c in enumerate((8, 10, 9.4, 7)): z = -5 + 3.4 * k; f.poe(f.seg((-2, 0, z), (-2 - c, 0.8, z * 1.15), 1.7, 1.3), 4).poe(f.seg((-1 - c, 0.7, z * 1.15), (-2 - c, 0.8, z * 1.15), 1.5, 1.2), 5)
    return [f.poe(f.seg((5, 0, 6), (-1, 0.6, 9), 1.9, 1.3), 4).poe(f.seg((8, -1, 0), (12, -1, 0), 4.2, 4.6), 2).pele(15, 0.08)]


def pinca():
    q = []
    for a in (24, 3):
        f = F(22, 22, 24, 9); f.poe(f.ovo((0, -6, 0), (6.5, 6, 4)), 3)
        for l in (-1, 1):
            g = math.radians(a * l); p = curva(lambda t: ((l * 5.4 * math.sin(math.pi * (0.25 + 0.75 * t))) * math.cos(g) + 15 * t * math.sin(g), -5 + 16 * t * math.cos(g), 0), 8); f.poe(f.fita(p, [3.6 - 0.42 * k for k in range(8)]), 3 if l > 0 else 4)
        f.poe((f.t > 0) & (f.y > 6), 5).poe(f.seg((0, -12, 0), (0, -9, 0), 2.6), 2); q.append(f.pele(17))
    return q


def mandibula():
    f = F(22, 24, 14, 20); r = np.hypot(f.x / 10.5, (f.z + 6) / 13); arco = (r <= 1) & (r >= 0.66) & (f.z > -7); f.poe(arco & (f.y < -1), 3).poe(arco & (f.y < -4), 2)
    for k in range(9): a = math.pi * (0.06 + 0.88 * k / 8); x, z = 8.8 * math.cos(a), -6 + 10.8 * math.sin(a); f.poe(f.seg((x, -2, z), (x * 0.92, 5.5 if k % 2 == 0 else 3, z * 0.92 - 0.4), 1.8, 0.3), 5)
    return [f.pele(19, 0.1)]


# ------------------------------------------------------------------ coisas que batem
def lanca():
    f = F(26, 8, 28, 8); f.poe(f.seg((0, -14, 0), (0, 5, 0), 1.1), 2).poe(f.rev(lambda y: np.interp(y, [3.5, 4, 7.5, 13.8], [0, 1.4, 3.4, 0.2])), 4).poe((f.t == 4) & ((abs(f.x) < 0.8) | (f.y > 11)), 5)
    return [f.poe(f.toro((0, 3.4, 0), 1.6, 0.9), 5).poe((f.t == 2) & (np.floor(f.y) % 5 == 0), 3).pele(21, 0.05)]


def martelo():
    f = F(22, 20, 24, 12); f.poe(f.seg((0, -12, 0), (0, 4, 0), 1.4), 2).poe(f.caixa((0, 6, 0), (18, 9, 10)), 3).poe(f.caixa((-8, 6, 0), (3, 11, 12)), 4).poe(f.caixa((8, 6, 0), (3, 11, 12)), 4)
    return [f.poe(f.caixa((0, 6, 0), (3, 10, 11)), 5).pele(23)]


def bastao():
    f = F(28, 7, 28, 7); f.poe(f.seg((0, -13, 0), (0, 13, 0), 1.7), 3)
    for y in (-11.5, 11.5): f.poe(f.caixa((0, y, 0), (6, 5, 6)), 4)                                           # ponteira de ouro lavrada: friso, quinas claras e um sol no topo
    pont = (f.t > 0) & (abs(f.y) > 9); lx, lz = abs(f.x), abs(f.z); topo = pont & (abs(f.y) > 13)
    f.poe(pont & (np.floor(abs(f.y)) == 11), 2).poe(pont & (lx > 2) & (lz > 2), 5).poe(topo & (np.maximum(lx, lz) == 2), 2).poe(topo & (np.maximum(lx, lz) <= 1), 4)
    for y in (-8, 0, 8): f.poe(f.toro((0, y, 0), 1.6, 1.0), 4)
    return [f.pele(25, 0.06)]


def carta():
    f = F(20, 14, 20, 3); f.poe(f.caixa((0, 0, 0), (13, 19, 2.9)), 4).poe(f.caixa((0, 0, 0), (13, 19, 1)), 2)
    borda = (abs(f.x) > 5) | (abs(f.y) > 8); face = abs(f.z) > 0.9; f.poe(face & borda & (f.t > 0), 2).poe(face & (abs(f.x) + abs(f.y) * 0.75 < 4.4), 1).poe(face & (abs(f.x) + abs(f.y) * 0.75 < 2.2), 5)
    return [f]


def vela():
    q = []
    for chama in (True, False):
        f = F(20, 12, 24, 12); f.poe(f.rev(lambda y: np.where(y < -9.5, 5.6, np.where(y < 2, 3, 0))), 4).poe((f.y < -9.5) & (f.t > 0), 2).poe(f.seg((2.6, 2, 1), (2.8, -3, 1), 1.1), 5).poe(f.seg((-2.4, 2, -1.4), (-2.6, -1, -1.4), 1.1), 5).poe(f.seg((0, 2, 0), (0, 4, 0), 0.6), 1)
        if chama: f.poe(f.rev(lambda y: np.interp(y, [3.4, 5.5, 11], [0, 2.6, 0.1])), 4).poe(f.rev(lambda y: np.interp(y, [3, 5, 8], [1.6, 1.4, 0])), 5)
        else: f.poe(f.fita(curva(lambda t: (1.6 * math.sin(t * 6), 4.5 + 7 * t, 0)), [0.7] * 9), 7)
        q.append(f.pele(27, 0.05, False))
    return q


def porta():
    f = F(28, 18, 28, 6); m = f.caixa((0, 0, 0), (15, 27, 3)); f.poe(m, 3).poe(m & (np.floor(f.x + 7.5) % 4 == 0), 2)
    for y in (-8, 8): f.poe(f.caixa((0, y, 0), (15.8, 2.4, 4.4)), 1)
    for x, y, l in ((-8, 0, (2, 28, 5)), (8, 0, (2, 28, 5)), (0, 13, (17, 2, 5))): f.poe(f.caixa((x, y, 0), l), 2)
    return [f.poe(f.ovo((4.8, -1, 0), (1.3, 1.3, 3)), 5).pele(29, 0.14)]


def olho():
    q = []
    for k in (1, 0.5, 0.12):
        f = F(22, 22, 16, 12); bola = f.ovo((0, 0, 0), (10.5, 7.4, 5.4)); f.poe(bola, 2); abre = bola & (abs(f.y) < 6.2 * k * np.sqrt(np.clip(1 - (f.x / 10) ** 2, 0, 1))) & (abs(f.z) > 1.6); f.poe(abre, 5)
        f.poe(abre & (np.hypot(f.x, f.y) < 4.2), 3).poe(abre & (np.hypot(f.x / 0.5, f.y) < 3.6), 1).poe(abre & (np.hypot(f.x - 1.5, f.y - 1.8) < 1.1), 5); q.append(f)
    return q


def lua():
    q = []
    f = F(26, 26, 26, 12); f.poe(f.ovo((0, 0, 0), (8.6, 8.6, 5)), 1); a = np.arctan2(f.y, f.x); r = np.hypot(f.x, f.y); f.poe((r >= 8.4) & (r < 10.2 + 2.2 * np.maximum(0, np.sin(a * 9))) & (abs(f.z) < 1.6), 4).poe((r >= 8.4) & (r < 9.6) & (abs(f.z) < 2.4), 5); q.append(f)
    f = F(26, 26, 26, 12); q.append(f.poe(f.ovo((0, 0, 0), (11, 11, 5)) & ~f.ovo((5.4, 2.4, 0), (9.4, 9.4, 9)), 4).poe((f.t > 0) & (f.x < -7), 5).pele(33)); return q


def sol():
    q = []
    for g in (0, 15):
        f = F(28, 28, 28, 14); f.poe(f.ovo((0, 0, 0), (7.6, 7.6, 6.2)), 4)
        for k in range(12): a = math.radians(30 * k + g); c = 13.6 if k % 2 == 0 else 11; f.poe(f.seg((8.6 * math.cos(a), 8.6 * math.sin(a), 0), (c * math.cos(a), c * math.sin(a), 0), 1.9, 0.4), 3)
        q.append(f.poe(f.ovo((0, 0, 0), (7.8, 7.8, 6.4)) & (bagunca(f, 0.6) > 0.5), 5).pele(35, 0.08, False))
    return q


def engrenagem():
    f = F(22, 22, 22, 7); r, a = np.hypot(f.x, f.y), np.arctan2(f.y, f.x); m = (r < 8.4 + 2.3 * (np.sin(a * 8) > 0)) & (abs(f.z) < 2.6)
    return [f.poe(m, 3).poe((r < 7) & (r > 5) & (abs(f.z) < 1.8), 2).poe((r < 4) & (abs(f.z) < 3.4), 4).poe(r < 1.8, 0).pele(37)]


def ima():
    f = F(20, 20, 20, 7); r = np.hypot(f.x, f.y + 2); m = ((r < 8.6) & (r > 4) & (f.y < -2)) | ((abs(abs(f.x) - 6.3) < 2.3) & (f.y >= -2) & (f.y < 9)); return [f.poe(m & (abs(f.z) < 2.8), 3).poe(m & (abs(f.z) < 2.8) & (f.y > 5), 5).pele(39)]


def tranca():
    f = F(20, 18, 20, 9); f.poe(f.caixa((0, -4, 0), (15, 11, 7.6)), 3).poe(f.caixa((0, -4, 0), (15, 2.4, 8.6)), 2); r = np.hypot(f.x, f.y - 2); f.poe((r < 6.6) & (r > 3.8) & (f.y > 1) & (abs(f.z) < 1.6), 5)
    return [f.poe((np.hypot(f.x, f.y + 3) < 1.7) & (abs(f.z) > 2.8), 1).poe((abs(f.x) < 0.8) & (f.y < -3) & (f.y > -7) & (abs(f.z) > 2.8), 1).pele(41)]


def espelho():
    f = F(24, 16, 26, 5); r = np.hypot(f.x / 7.6, (f.y - 4) / 8.8); f.poe((r < 1) & (abs(f.z) < 2.4), 2).poe((r < 0.78) & (abs(f.z) < 2.4), 0).poe((r < 0.78) & (abs(f.z) < 1.4), 4).poe((r < 0.78) & (abs(f.z) < 1.4) & (abs((f.x + f.y) % 9 - 3) < 1.6), 5)
    return [f.poe(f.seg((0, -5, 0), (0, -12, 0), 1.7, 2), 3).pele(43, 0.05, False)]


def tambor():
    f = F(20, 18, 16, 18); r, a = np.hypot(f.x, f.z), np.arctan2(f.z, f.x); m = (r < 7.2 + 1.2 * np.cos(f.y / 5)) & (abs(f.y) < 7); f.poe(m, 3).poe(m & (abs(((a * 10 / math.pi) + f.y / 3.4) % 2 - 1) < 0.24), 5); return [f.poe((r < 8.6) & (abs(abs(f.y) - 6.4) < 1), 2).poe((r < 7.4) & (abs(f.y) > 6.8), 5).pele(45, 0.05, False)]


def sino():
    f = F(20, 18, 20, 18); f.poe(f.rev(lambda y: np.interp(y, [-8, -6, 0, 5, 7, 7.1], [8.4, 7, 5, 4.2, 1.6, 0])) & (f.y > -8), 3).poe((abs(f.y + 6.4) < 1.2) & (f.t > 0), 5).poe((abs(f.y - 1) < 0.8) & (f.t > 0), 4); f.poe(f.rev(lambda y: np.interp(y, [-8, -6, 0, 4], [6.4, 5, 3, 0])) & (f.y < 3), 0)
    return [f.poe(f.ovo((0, -7.4, 0), 2.1), 2).poe(f.toro((0, 8, 0), 1.6, 0.9, "z"), 4).pele(47)]


def rede():
    f = F(24, 24, 24, 9); z = 3.4 - (f.x ** 2 + f.y ** 2) / 30; m = (abs(f.z - z) < 1.1) & (np.hypot(f.x, f.y) < 11.6); f.poe(m & ((abs((f.x + f.y) % 6 - 3) > 2.2) | (abs((f.x - f.y) % 6 - 3) > 2.2)), 4).poe(m & (np.hypot(f.x, f.y) > 10.4), 5); return [f]


def bigorna():
    f = F(20, 22, 16, 11); f.poe(f.caixa((1, 4, 0), (15, 6, 8.6)), 3).poe(f.seg((-5, 5, 0), (-11, 6, 0), 3, 0.6) & (f.y < 7), 4).poe(f.caixa((0, -1.5, 0), (7, 6, 5.6)), 2).poe(f.caixa((0, -6, 0), (14, 4, 9.4)), 3).poe(f.caixa((1, 6.6, 0), (15, 1.2, 8.6)), 5); return [f.pele(49)]


def tesoura():
    q = []
    for a in (24, 4):
        f = F(26, 22, 28, 5)
        for l in (-1, 1):
            g = math.radians(a * l); u = f.x * math.cos(g) - (f.y + 3) * math.sin(g); v = f.x * math.sin(g) + (f.y + 3) * math.cos(g); z = f.z - l * 0.9; m = (abs(z) < 1) & (v > 0) & (v < 16) & (u * l > -0.6) & (u * l < 2.8 - v * 0.15)
            f.poe(m, 4).poe(m & (u * l < 0.5), 5); r = np.hypot(u + l * 3.2, v + 6.4); f.poe((r < 4) & (r > 2) & (abs(z) < 1.4), 3).poe((abs(u + l * 1.1 + v * 0.3 * l) < 1.2) & (v > -4) & (v <= 0) & (abs(z) < 1), 3)
        q.append(f.poe(f.ovo((0, -3, 0), (1.5, 1.5, 2.6)), 2))
    return q


# ------------------------------------------------------------------ aves que voam para +y; as costas são -x; as asas batem em z
def ave(asa_c, asa_l, rabo, corpo=3, crista=False, pescoco=0, tons=(2, 3, 5)):
    q = []
    for b in (0.75, 0.15, -0.55, 0.15):
        f = F(30, 24, 30, 2 * asa_c + 8); f.poe(f.ovo((1, 0, 0), (corpo, 7, corpo)), tons[1])
        cab = (-1.5 - pescoco * 0.35, 8.5 + pescoco, 0); f.poe(f.seg((0, 5, 0), cab, 2.2, 1.8), tons[1]).poe(f.ovo(cab, 2.7), tons[1]).poe(f.seg((cab[0] + 0.4, cab[1] + 2, 0), (cab[0] + 1, cab[1] + 5.4, 0), 1.3, 0.3), 5 if tons[2] < 5 else 1).poe(f.ovo((cab[0] - 0.8, cab[1] + 0.8, 0), (0.8, 0.8, 3)), tons[2])
        if crista:
            for k in (-1, 0, 1): f.poe(f.seg((cab[0] - 1, cab[1], k), (cab[0] - 6, cab[1] - 4 - abs(k), k * 3), 1.1, 0.4), 5)
        for k in range(-rabo[0], rabo[0] + 1): f.poe(f.seg((1, -5, 0), (1 - abs(k) * 0.6, -5 - rabo[1] + abs(k) * 1.6, k * rabo[2]), 1.5, 0.7), tons[0] if k % 2 else tons[2] if crista else tons[1])
        for l in (-1, 1):
            for k in range(8):
                s = k / 7; z = l * (2 + asa_c * s); x = 0.5 - b * asa_c * (s ** 1.25); c = asa_l * (1 - 0.45 * s); f.poe(f.caixa((x, 2.5 - c / 2 - 3.2 * s + (2.4 if 0.2 < s < 0.7 else 0), z), (1.9, c, asa_c / 7 + 1.2)), tons[1] if k % 2 else tons[0])
                f.poe(f.caixa((x, 2.5 - c - 3.2 * s + (2.4 if 0.2 < s < 0.7 else 0), z), (1.9, 3, asa_c / 7 + 1.2)), tons[2])
        q.append(f.pele(51, 0.06, False))
    return q


def corvo(): return ave(11, 9, (1, 6, 2.4), tons=(1, 2, 3))
def fenix(): return ave(13, 12, (2, 9, 3), 3.4, True, tons=(2, 3, 5))
def cisne(): return ave(13, 11, (1, 4, 2), 3.8, pescoco=4, tons=(4, 4, 5))


def galo():
    """O galo cantando, de corpo inteiro e de perfil: olha para +x."""
    f = F(28, 26, 28, 14); f.poe(f.ovo((-1, -3, 0), (7, 5.6, 4.6)), 3).poe(f.seg((3, -1, 0), (4, 6, 0), 4, 2.6), 4).poe(f.ovo((4.6, 7.6, 0), 2.9), 4)
    for x, y in ((2.6, 11), (4.8, 12), (7, 11)): f.poe(f.ovo((x, y, 0), (1.5, 2.2, 1)), 5)
    f.poe(f.seg((6.8, 8.6, 0), (11.6, 11, 0), 1.4, 0.4), 5).poe(f.seg((6.8, 7, 0), (10, 6.6, 0), 1.1, 0.4), 5).poe(f.ovo((7, 4.6, 0), (1.3, 2, 1)), 5).poe(f.ovo((5.6, 8.4, 0), (0.8, 0.8, 3.1)), 1)
    for k in range(4): f.poe(f.fita(curva(lambda t: (-6 - (3 + 1.6 * k) * math.sin(t * 2.4), -2 + (15 - 2.6 * k) * t, (k - 1.5) * 1.3), 7), [1.7, 1.8, 1.8, 1.6, 1.3, 1, 0.5]), 4 if k % 2 else 2)
    f.poe(f.ovo((-2, -2.4, 0), (4.6, 3, 5.4)), 2)
    for z in (-2, 2): f.poe(f.seg((0, -7, z), (0, -13, z), 0.9), 5).poe(f.caixa((1.4, -13.2, z), (4.6, 1.4, 2.4)), 5)
    return [f.pele(53, 0.1)]


# ------------------------------------------------------------------ o que brota, cai e voa
def pedra_grande(): f = F(18); return [f.poe(np.sqrt((f.x / 8.4) ** 2 + (f.y / 7.4) ** 2 + (f.z / 8) ** 2) + 0.07 * bagunca(f, 0.5) < 1, 3).poe((f.t > 0) & (bagunca(f, 0.8, 2) > 0.8), 2).poe((f.t > 0) & (bagunca(f, 0.7, 4) < -1), 4).pele(55, 0.16)]


def pico():
    q = []
    for k in (0.45, 0.8, 1):
        f = F(22, 18, 22, 18)
        for x, z, h, r, tx in ((0, 0, 21, 4.6, 0), (-5, 2, 13, 3, -2), (4.6, -3, 14, 3.2, 2.4), (2, 5, 9, 2.6, 1)): f.poe(f.seg((x, -11, z), (x + tx, -11 + h * k, z), r, 0.4), 3 if x == 0 else 2)
        f.poe((f.t > 0) & (f.x + f.z * 0.5 < -0.6 + 0 * f.y) & (f.t == 3), 4).poe((f.t > 0) & (f.y > -11 + 17 * k), 5); q.append(f.pele(57, 0.1))
    return q


def raiz():
    q = []
    for k in (0.45, 0.8, 1):
        f = F(24, 20, 24, 16)
        for a, s in ((0, 1), (2.2, -1), (4.2, 1)): f.poe(f.fita(curva(lambda t: ((2.5 + 5 * math.sin(t * 2.6)) * math.cos(a + s * t * 2.4), -12 + 23 * t * k, (2.5 + 5 * math.sin(t * 2.6)) * math.sin(a + s * t * 2.4)), 11), [2.5 - 0.2 * j for j in range(11)]), 3 if s > 0 else 2)
        q.append(f.pele(59, 0.2))
    return q


def flor():
    """Abre para +y: seis pétalas em roda e o miolo."""
    q = []
    for ab in (18, 48, 76):
        f = F(26, 26, 20, 26); g = math.radians(ab)
        for fila, (n, c, tn) in enumerate(((6, 12.5, 3), (6, 9, 4))):
            for k in range(n):
                a = 2 * math.pi * (k + 0.5 * fila) / n; h = g * (1 - 0.3 * fila); p = [(math.sin(h * (0.5 + 0.5 * t)) * c * t * math.cos(a), -8 + math.cos(h * (0.5 + 0.5 * t)) * c * t, math.sin(h * (0.5 + 0.5 * t)) * c * t * math.sin(a)) for t in (0, 0.35, 0.7, 1)]
                f.poe(f.fita(p, [1.2, 2.4, 3, 1.2]), tn).poe(f.ovo(p[3], 1.7), 5)
        q.append(f.poe(f.ovo((0, -6, 0), 2.6), 5).poe(f.seg((0, -10, 0), (0, -8, 0), 1.4), 1).pele(61, 0.08, False))
    return q


def tronco(): f = F(24, 14, 24, 14); r = np.hypot(f.x, f.z); m = (r < 5.2 + 0.5 * np.sin(np.arctan2(f.z, f.x) * 6)) & (abs(f.y) < 11.5); return [f.poe(m, 2).poe(m & (np.sin(np.arctan2(f.z, f.x) * 9 + np.sin(f.y * 0.5)) > 0.5), 3).poe(m & (abs(f.y) > 10.4) & (r < 4.6), 4).poe(m & (abs(f.y) > 10.4) & (abs(r % 2 - 1) < 0.4) & (r < 4.6), 3).poe(f.seg((3, 3, 0), (6.6, 6, 0), 1.8, 1.5), 2).pele(63, 0.15, False)]


def onda():
    """A onda que quebra: corre para +z, larga em x, com a crista enrolada por cima."""
    q = []
    for k in range(3):
        f = F(24, 24, 22, 22); y = f.y + 11; o = 1.1 * np.sin(f.x * 0.55 + k * 2.1); costas = np.interp(y, [0, 6, 12, 16, 20], [-10.5, -8, -5, -2.6, 0]) + o * 0.5; frente = np.interp(y, [0, 3, 8, 12, 14.5, 16.5, 19.5], [4.5, 0.6, -1.4, 0.4, 3, 8.6, 5]) + o; topo = 18.4 + o
        m = (f.z >= costas) & (f.z <= frente) & (y <= topo); m |= (np.hypot(f.z - 6.8 - o, y - 13.6) < 2.3); f.poe(m, 3).poe(m & (np.sin(y * 0.9 + f.x * 0.35 + k * 2) > 0.7), 2).poe(m & (y > 10) & (f.t == 3), 4)
        r = np.random.default_rng(65 + k).random(f.t.shape); f.poe(m & ((y > topo - 2.6) | (f.z > 6.4) | ((y < 2) & (f.z > 0))) & (r < 0.86), 5).poe(~m & (y > topo) & (y < topo + 2.2) & (r[:, :1, :] < 0.2) & (abs(f.z - 3) < 4), 5); q.append(f)
    return q


def coluna():
    q = []
    for k in range(4):
        f = F(18); r, a = np.hypot(f.x, f.z), np.arctan2(f.z, f.x); y = f.y * math.pi / 9; g = k * math.pi / 2  # emenda com a de cima e com o quadro seguinte
        e = 0.5 * np.sin(2 * a + y - g) + 0.42 * np.sin(3 * a - 2 * y + g) + 0.34 * np.sin(5 * a + 3 * y - 2 * g); R = 5.7 + 1.9 * e; m = r < R
        f.poe(m, 3).poe(m & (e > -0.35), 4).poe(m & (e > 0.42), 5).poe(m & (e < -0.8), 2).poe((r < 8.7) & (r >= R + 0.6) & (r > 7) & (np.sin(3 * a - y + g) + np.sin(4 * a + 2 * y - g) > 1.25), 7); q.append(f)
    return q


def labareda():
    """Uma chama: funda e clara embaixo, línguas que mudam de lugar em cima."""
    q = []
    for k in range(4):
        f = F(18, 14, 20, 14); m = np.zeros(f.t.shape, bool)
        for j, (h, r, d) in enumerate(((19, 4.8, 0), (13, 3, 4), (11, 2.8, 4), (12, 2.8, 4))):
            a = j * 2.1 + k * 0.5; b = math.sin(k * math.pi / 2 + j * 1.7) * 1.7; h2 = h + 1.4 * math.cos(k * math.pi / 2 + j * 2.2); m |= f.fita([(d * math.cos(a) * 0.8, -9, d * math.sin(a) * 0.8), (d * math.cos(a) - b * 0.5, -9 + h2 * 0.45, d * math.sin(a)), (d * math.cos(a) * 0.9 + b, -9 + h2, d * math.sin(a) * 0.9)], [r, r * 0.8, 0.4])
        y = f.y + 10 + np.random.default_rng(67 + k).random(f.t.shape) * 2.4; f.poe(m, 2).poe(m & (y < 15), 3).poe(m & (y < 9.5), 4).poe(m & (y < 5), 5); q.append(f)
    return q


def redemoinho():
    """Três braços de vento em espiral, deitados."""
    f = F(28, 28, 5, 28); r, a = np.hypot(f.x, f.z), np.arctan2(f.z, f.x); e = np.cos(3 * a - r * 0.42); m = (r < 13.4) & (r > 4) & (e > 0.62 + 0.02 * r) & (abs(f.y) < 0.8 + r * 0.12); return [f.poe(m, 4).poe(m & (e > 0.93), 5).poe(m & (r > 11.6), 3)]


def raio():
    q = []
    for k in range(4):
        f = F(16, 9, 16, 9); p = [(0, -8.5, 0), (1.3 * (-1) ** k, -3, 1.2 * (k % 3 - 1)), (-1.3 * (-1) ** k, 3, 1.2 * ((k + 1) % 3 - 1)), (0, 8.5, 0)]; f.poe(f.fita(p, [2.7] * 4), 6).poe(f.fita(p, [1.25] * 4), 5); q.append(f)
    return q


def cipo(): f = F(14, 9, 14, 9); p = curva(lambda t: (1.1 * math.cos(t * 6.28), -7.5 + 15 * t, 1.1 * math.sin(t * 6.28)), 9); return [f.poe(f.fita(p, [1.6] * 9), 2).poe(f.fita([(-a, b, -c) for a, b, c in p], [1.3] * 9), 3).poe(f.ovo((3, 1, 0), (2.2, 1.3, 0.9), (0, 0, 30)), 4).pele(69, 0.12, False)]


def corrente():
    f = F(14, 8, 14, 8); r = np.hypot(f.x / 0.72, np.maximum(abs(f.y + 3) - 1.6, 0)); f.poe((r < 3.9) & (r > 1.7) & (abs(f.z) < 1.1), 3); r = np.hypot(f.z / 0.72, np.maximum(abs((f.y - 4) + 0) - 1.6, 0)); f.poe((r < 3.9) & (r > 1.7) & (abs(f.x) < 1.1), 4); return [f.pele(71, 0.1, False)]


def fio(): f = F(16, 3, 16, 3); return [f.poe((abs(f.x) < 0.6) & (abs(f.z) < 0.6), 4).poe((abs(f.x) < 0.6) & (abs(f.z) < 0.6) & (np.floor(f.y) % 4 == 0), 5)]


def jato():
    q = []
    for k in range(4):
        f = F(16, 14, 16, 14); r, a = np.hypot(f.x, f.z), np.arctan2(f.z, f.x); y = f.y * math.pi / 8; g = k * math.pi / 2  # riscos compridos que correm para a frente
        e = 0.5 * np.sin(4 * a + 1.3 * np.sin(y - g)) + 0.45 * np.sin(3 * a + 1 + y - g) + 0.3 * np.sin(7 * a - 2 * y + 2 * g); R = 4.4 + 1.3 * e; m = r < R
        f.poe(m, 3).poe(m & (e > -0.5), 4).poe(m & (e > 0.3), 5).poe((r >= R + 0.7) & (r < 6.7) & (r > 5) & (np.sin(2 * a + 2 * y - 2 * g) + np.sin(5 * a - y + g) > 1.2), 7); q.append(f)
    return q


def coroa_de_chefe():
    f = F(26, 26, 18, 26); r = np.hypot(f.x, f.z); a = np.arctan2(f.z, f.x); d = np.abs((a / (2 * np.pi / 5) + 0.5) % 1 - 0.5) * (2 * np.pi / 5) * r
    faixa = (r < 11.6) & (r > 9.2) & (f.y > -8) & (f.y < -2.6); dentes = (r < 11.6) & (r > 9.4) & (f.y >= -2.6) & (f.y < 5) & (d < np.interp(f.y, [-2.6, 5], [6.6, 0.7])); f.poe(faixa | dentes, 3).poe(faixa & (f.y < -6.6) & (r > 10.4), 2).poe(faixa & (f.y > -3.8) & (r > 10.4), 4)
    for i in range(5):
        g = i * 2 * np.pi / 5; f.poe(f.ovo((10.4 * np.cos(g), 6.4, 10.4 * np.sin(g)), 1.9), 5); g += np.pi / 5; f.poe(f.ovo((11.2 * np.cos(g), -5.2, 11.2 * np.sin(g)), 1.7), 5)
    return [f]
def placa():
    f = F(16, 14, 16, 5); h = np.maximum(abs(f.y), abs(f.x) * 0.866 + abs(f.y) * 0.5); f.poe((h < 7.4) & (abs(f.z) < 1.2), 3).poe((h < 7.4) & (h > 5.6) & (abs(f.z) < 2.2), 5).poe((h < 2.8) & (abs(f.z) < 2.4), 4); return [f.pele(73, 0.06, False)]


def ninho(): f = F(24, 24, 10, 24); r = np.hypot(f.x, f.z); m = ((r - 8) / 3.6) ** 2 + (f.y / 4) ** 2 < 1; m |= (r < 8) & (f.y < -2) & (f.y > -4.4); t = np.random.default_rng(75).integers(2, 5, f.t.shape); return [f.poe(m, 3).poe(m & (np.sin(np.arctan2(f.z, f.x) * 14 + f.y * 1.5) > 0.2), t)]


def concha():
    f = F(18, 18, 16, 8); r, a = np.hypot(f.x, f.y + 6), np.arctan2(f.x, f.y + 6); z = 3 * np.sqrt(np.clip(1 - (r / 13.4) ** 2, 0, 1)); m = (r < 13 + 0.7 * np.cos(a * 14)) & (abs(a) < 1.15) & (abs(f.z - z + 1) < 1.5 + 0.5 * np.cos(a * 14)); return [f.poe(m, 4).poe(m & (np.cos(a * 14) < -0.2), 3).poe(m & (r > 11.4), 5).poe(f.caixa((0, -6, 0), (7, 3, 4)), 2)]


def caco(): f = F(14, 14, 14, 6); z = 2 - (f.x ** 2) / 18; m = f.prisma([(-6, -5), (-2, 6.5), (3, 3), (6.5, 5), (4, -3), (0, -6.5)], -9, 9) & (abs(f.z - z + 1) < 1); return [f.poe(m, 4).poe(m & (abs(f.y - f.x * 0.4) < 1), 1).poe(m & (abs(f.y - f.x * 0.4 - 3) < 0.6), 2)]


def bolha():
    f = F(18); r = np.sqrt(f.x ** 2 + f.y ** 2 + f.z ** 2); f.poe((r < 8.6) & (r > 7.5), 6)
    for x, y, z in ((-4.6, 5.4, 4), (4.6, 5.4, -4), (4, 5, 5)): f.poe(f.ovo((x, y, z), 1.8) & (r < 8.6) & (r > 6.8), 5)
    g = F(18); [g.poe(g.seg((5 * a, 5 * b, 5 * c), (8.6 * a / math.sqrt(abs(a) + abs(b) + abs(c)), 8.6 * b / math.sqrt(abs(a) + abs(b) + abs(c)), 8.6 * c / math.sqrt(abs(a) + abs(b) + abs(c))), 0.9), 5) for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1), (0.8, 0.8, 0.8), (-0.8, 0.8, 0.8), (0.8, -0.8, 0.8), (-0.8, -0.8, -0.8))]; return [f, f, f, g]


def fumaca():
    q = []
    for k in range(3):
        f = F(14); r = np.random.default_rng(80 + k); m = f.ovo((0, 0, 0), 4.4)
        for _ in range(7): d = r.normal(size=3); d = d / np.linalg.norm(d) * 3; m |= f.ovo(tuple(d), 2.4 + r.random() * 1.4)
        q.append(f.poe(m, 3).poe(m & (f.y > 1.4), 4).poe(m & (f.y < -3), 2).pele(81 + k, 0.14, False))
    return q


def bola():
    q = []
    for k in range(3):
        f = F(16); r = np.sqrt(f.x ** 2 + f.y ** 2 + f.z ** 2); b = bagunca(f, 0.45, k * 2.1); f.poe(r < 7.8, 6).poe(r + 0.8 * b < 5.6, 4).poe((r + 0.8 * b < 5.6) & (b > 0.35), 5).poe((r + 0.8 * b < 5.6) & (b < -0.8), 3).poe((r < 7.6) & (r > 6) & (bagunca(f, 0.6, k * 2.1 + 3) > 1.25), 3); q.append(f)
    return q


DIRECOES = [(x, y, z) for x in (-1, 0, 1) for y in (-1, 0, 1) for z in (-1, 0, 1) if (x, y, z) != (0, 0, 0)]
def pontas(f, n, longe, grosso, tom, semente, miolo):
    r = np.random.default_rng(semente)
    for k in range(n):
        y = 1 - 2 * (k + 0.5) / n; a = k * 2.39996 + semente; h = math.sqrt(1 - y * y); c = longe * (0.62 + 0.38 * r.random()); f.poe(f.seg((0, 0, 0), (h * math.cos(a) * c, y * c, h * math.sin(a) * c), grosso, 0.3), tom)
    return f.poe(f.ovo((0, 0, 0), miolo), 5)


def estrela(): return [pontas(F(28), 16, 14, 2.6, 4, 3, 5.4).poe(np.zeros((28,) * 3, bool), 0), pontas(F(28), 16, 14, 1.8, 3, 3, 3.4)]
def clarao(): return [pontas(F(18), 14, 8.8, 2, 4, 5, 4.6), pontas(F(18), 14, 8.8, 1.7, 4, 6, 3.8), pontas(F(18), 14, 8.8, 1.3, 3, 7, 2.8)]
def lasca(): f = F(16, 5, 16, 5); return [f.poe(f.rev(lambda y: np.interp(y, [-8, -3, 8], [0.3, 2.2, 0.2])), 4).poe(f.rev(lambda y: np.interp(y, [-5, -2, 8], [0, 1.4, 0.2])), 5)]


def corte():
    """A lâmina de vento que voa: uma lua com o fio para a frente (+y) e grossura no meio."""
    f = F(26, 26, 14, 7); r = np.hypot(f.x, f.y + 8); q = np.hypot(f.x / 1.06, f.y + 12.6); m = (r < 13.4) & (q > 13) & (f.y > -6); g = np.clip((13.4 - r) / 3, 0.25, 1) * 2.4
    m &= abs(f.z) < g; return [f.poe(m, 3).poe(m & (r > 10.6), 4).poe(m & (r > 12), 5)]


def racha():
    """O chão aberto: sulcos escuros e lascas de chão levantadas em volta."""
    q = []
    for k in (0.5, 0.85, 1):
        f = F(32, 32, 9, 32)
        for j in range(7):
            a = j * 0.9 + 0.3; c = (15 - 3 * (j % 3)) * k; p = [(0, -4, 0), (c * 0.4 * math.cos(a), -4, c * 0.4 * math.sin(a)), (c * 0.7 * math.cos(a + 0.3), -4, c * 0.7 * math.sin(a + 0.3)), (c * math.cos(a), -4, c * math.sin(a))]; f.poe(f.fita(p, [2, 1.7, 1.2, 0.4]) & (f.y < -3), 1)
            b = a + 0.45; d = c * 0.55; f.poe(f.caixa((d * math.cos(b), -3 + 1.6 * k, d * math.sin(b)), (5.4 - j % 3, 2, 5), (0, -math.degrees(b), 32 * k)) & (f.y > -4.4), 3 + j % 2)
        q.append(f.pele(83, 0.18))
    return q


# ------------------------------------------------------------------ miúdos
def mi(n, *poe, d=None, s=None):
    """Um miúdo: pares de (máscara, tom) sobre um bloco pequeno."""
    f = F(n, *(d or ()))
    for m, t in poe: f.poe(m(f), t)
    return f if s is None else f.pele(s, 0.2)


def brasa(): return [mi(6, (lambda f: f.ovo((0, 0, 0), 2.9), 3), (lambda f: f.ovo((0, 0, 0), 2.2) | (abs(f.x) + abs(f.z) < 1.2), 5)), mi(6, (lambda f: f.caixa((0, 0, 0), (4, 4, 4)), 4), (lambda f: f.caixa((0, 0, 0), (2, 6, 2)), 5))]
def gota(): return [mi(10, (lambda f: f.rev(lambda y: np.interp(y, [-4.6, -3.6, -1.6, 4.8], [1, 2.4, 3, 0.3])), 3), (lambda f: (f.t > 0) & (f.y < -1.6) & (f.x < 0), 4), (lambda f: (f.t > 0) & (f.x < -0.9) & (abs(f.y + 1) < 1.2), 5), d=(7, 10, 7))]
def folha(): return [mi(12, (lambda f: (abs(f.x) < np.interp(f.y, [-4, -1, 2, 5.6], [0.6, 3, 2.6, 0.4])) & (abs(f.z - f.x ** 2 * 0.12) < 0.8), 3), (lambda f: (abs(f.x) < 0.6) & (abs(f.z) < 0.8) & (f.y < 5), 5), (lambda f: (f.t == 3) & (f.x > 1.4), 4), d=(7, 12, 3))]
def petala(): return [mi(9, (lambda f: (abs(f.x) < np.interp(f.y, [-4, 0, 3, 4.4], [0.7, 2.6, 3, 1.6])) & (abs(f.z + 0.6 - f.y ** 2 * 0.08) < 0.9), 4), (lambda f: (f.t > 0) & (f.y < -1), 3), (lambda f: (f.t > 0) & (f.y > 2.4), 5), d=(7, 9, 4))]
def espinho(): return [mi(14, (lambda f: f.rev(lambda y: np.interp(y, [-6.8, 6.8], [2.1, 0.2])), 3), (lambda f: (f.t > 0) & (f.y > 1.6), 5), (lambda f: (f.t > 0) & (f.y < -4.6), 2), d=(5, 14, 5))]
def polen(): return [mi(5, (lambda f: f.ovo((0, 0, 0), 1.9), 4), (lambda f: abs(f.x) + abs(f.y) + abs(f.z) > 9, 0), (lambda f: (abs(f.x) < 0.6) & (abs(f.z) < 0.6) | (abs(f.y) < 0.6) & (abs(f.z) < 0.6) | (abs(f.x) < 0.6) & (abs(f.y) < 0.6), 5))]
def pedra(): return [mi(8, (lambda f: f.caixa((0, 0, 0), (6, 5, 5), (12, 30, 8)), 3), s=91), mi(8, (lambda f: f.caixa((0, 0, 0), (4, 6, 5), (20, 10, 34)), 3), s=93)]
def areia(): return [mi(4, (lambda f: f.caixa((0, 0, 0), (2, 2, 2)), 3), (lambda f: f.caixa((1, 0, 0), (1, 2, 2)), 4))]
def cristal(): return [mi(12, (lambda f: f.rev(lambda y: np.interp(y, [-5.8, -2.6, 2.4, 5.8], [0.3, 2.6, 2.2, 0.2])), 3), (lambda f: (f.t > 0) & (f.x < 0) & (f.z < 0), 5), (lambda f: (f.t > 0) & (f.x > 0) & (f.z < 0), 4), d=(6, 12, 6)), mi(12, (lambda f: f.rev(lambda y: np.interp(y, [-4, -1, 5.8], [0.3, 2.2, 0.2])), 4), (lambda f: (f.t > 0) & (f.x < 0), 5), d=(6, 12, 6))]
def risco(): return [mi(20, (lambda f: f.rev(lambda y: np.interp(abs(y), [0, 6, 10], [1.2, 1.1, 0.4])), 4), (lambda f: (f.t > 0) & (abs(f.y) < 5), 5), d=(3, 20, 3))]
def pena(): return [mi(14, (lambda f: (abs(f.x) < np.interp(f.y, [-4, -2, 3, 6.8], [0.4, 2.4, 2.6, 0.5])) & (abs(f.z - f.y ** 2 * 0.03) < 0.8), 4), (lambda f: (f.t > 0) & (np.floor(f.y - abs(f.x)) % 3 == 0), 3), (lambda f: (abs(f.x) < 0.6) & (abs(f.z - f.y ** 2 * 0.03) < 0.8), 2), (lambda f: (f.t > 0) & (f.y > 4), 5), d=(6, 14, 3))]
def faisca(): return [mi(9, (lambda f: f.fita([(-1.6, 4, 0), (1.2, 0.6, 1), (-1, -0.4, -1), (1.4, -4, 0)], [0.8] * 4), 5)), mi(9, (lambda f: f.seg((0, 0, 0), (3.6, 2, 1), 0.8) | f.seg((0, 0, 0), (-3, 2.6, -1), 0.8) | f.seg((0, 0, 0), (0, -3.6, 1.6), 0.8), 4), (lambda f: f.ovo((0, 0, 0), 1.5), 5))]
def floco():
    f = F(11, 11, 11, 11)
    for a in range(3):
        c, s = math.cos(a * math.pi / 3), math.sin(a * math.pi / 3); f.poe(f.seg((-5 * c, -5 * s, 0), (5 * c, 5 * s, 0), 0.75), 4)
        for l in (-1, 1):
            for d in (-0.7, 0.7): f.poe(f.seg((3 * l * c, 3 * l * s, 0), (3 * l * c + 2 * l * math.cos(a * math.pi / 3 + d), 3 * l * s + 2 * l * math.sin(a * math.pi / 3 + d), 0), 0.6), 5)
    return [f.poe(f.seg((0, 0, -3), (0, 0, 3), 0.75), 4).poe(f.ovo((0, 0, 0), 1.6), 5)]
def nota():
    a = mi(12, (lambda f: f.ovo((-1.6, -3.6, 0), (2.6, 2, 1.8), (0, 0, 20)), 4), (lambda f: f.caixa((0.6, 1, 0), (1.2, 9, 1.4)), 3), (lambda f: f.seg((0.6, 5, 0), (4, 1.6, 0), 1.2, 0.7), 5), d=(10, 12, 5))
    b = mi(14, (lambda f: f.ovo((-4, -4, 0), (2.4, 1.9, 1.8), (0, 0, 20)) | f.ovo((3, -3, 0), (2.4, 1.9, 1.8), (0, 0, 20)), 4), (lambda f: f.caixa((-2, 0.6, 0), (1.2, 9, 1.4)) | f.caixa((5, 1.4, 0), (1.2, 9, 1.4)), 3), (lambda f: f.seg((-2, 5, 0), (5, 6, 0), 1.3), 5), d=(14, 14, 5)); return [a, b]
def estrelinha(): return [mi(11, (lambda f: np.abs(f.x / 5.4) ** 0.62 + np.abs(f.y / 5.4) ** 0.62 + np.abs(f.z / 5.4) ** 0.62 < 1, 4), (lambda f: f.ovo((0, 0, 0), 2.2) | (abs(f.x) < 0.6) & (abs(f.z) < 0.6) & (abs(f.y) < 5.2), 5)), mi(7, (lambda f: np.abs(f.x / 3.4) ** 0.7 + np.abs(f.y / 3.4) ** 0.7 + np.abs(f.z / 3.4) ** 0.7 < 1.1, 5))]
def coracao():
    f = F(14, 14, 13, 8); x, y = f.x / 5.6, (f.y + 0.4) / 5.2; h = (x * x + y * y - 1) ** 3 - x * x * y ** 3; d = np.sqrt(np.clip(-h, 0, None)); return [f.poe((h < 0) & (abs(f.z) < 0.8 + 3.2 * d), 3).poe((h < 0) & (abs(f.z) < 0.8 + 3.2 * d) & (f.y > 0) & (f.x < -1), 4).poe((f.t > 0) & f.ovo((-2.8, 2.4, 0), (1.3, 1.3, 9)), 5).pele(95, 0.05, False)]
def seta(): return [mi(14, (lambda f: (np.maximum(abs(f.x), abs(f.z) * 1.6) < np.interp(f.y, [-0.6, -0.5, 6.6], [0, 5.6, 0.2])) & (f.y > -0.6), 4), (lambda f: f.caixa((0, -3.6, 0), (4, 6.4, 3)), 3), (lambda f: (f.t > 0) & (f.y > 3), 5), (lambda f: (f.t > 0) & (f.y < -5), 2), d=(12, 14, 8))]
def barro(): return [mi(8, (lambda f: f.ovo((0, 0, 0), (3.4, 2.6, 3.2)) | f.ovo((1.6, 1, 1), 2), 3), s=97), mi(8, (lambda f: f.ovo((0, -0.6, 0), (3.8, 1.8, 2.8)), 3), s=99)]
def rebite(): return [mi(8, (lambda f: f.ovo((0, 1, 0), (3.2, 2, 3.2)) & (f.y > 0), 4), (lambda f: f.caixa((0, -2, 0), (2.4, 4, 2.4)), 2), s=101), mi(8, (lambda f: (np.maximum(abs(f.x), abs(f.x) * 0.5 + abs(f.z) * 0.866) < 3.2) & (abs(f.y) < 1.4) & (np.hypot(f.x, f.z) > 1.3), 3), s=103)]
def confete(): return [mi(8, (lambda f: f.caixa((0, 0, 0), (4, 6, 1.2), (0, 0, 14)), 3), d=(8, 8, 2)), mi(8, (lambda f: f.caixa((0, 0, 0), (6, 3, 1.2), (0, 0, -20)), 5), d=(8, 8, 2))]
def caquinho(): return [mi(8, (lambda f: f.prisma([(-3.4, -3), (0, 3.6), (3.4, -1.4)], -1, 1), 4), (lambda f: (f.t > 0) & (f.y < -1), 2), d=(8, 8, 2)), mi(8, (lambda f: f.prisma([(-3, 2), (2.6, 3.4), (1, -3.6)], -1, 1), 4), (lambda f: (f.t > 0) & (f.x > 0.4), 5), d=(8, 8, 2))]
def sombrinha(): return [mi(7, (lambda f: f.ovo((0, 0, 0), 3) & (bagunca(f, 1) < 0.9), 2), (lambda f: f.caixa((0, 0, 0), (3, 3, 3)), 1), (lambda f: (f.t > 0) & (f.y > 1.6), 3))]


# ------------------------------------------------------------------ as coisas dos eventos dos Encantados (evento/encantado)
def graveto():
    """Um feixe de gravetos amarrado, deitado: o que alimenta o ninho em brasa."""
    f = F(22, 12, 22, 12); r = np.random.default_rng(3)
    for k, (x, z) in enumerate(((-2.4, -1.4), (0, -2.4), (2.4, -1.2), (-1.4, 1.2), (1.4, 1.4), (0, 0))):
        d = r.random(4) * 1.6 - 0.8; f.poe(f.seg((x + d[0], -8.6 + (k % 3), z + d[1]), (x + d[2], 8.4 - (k % 2) * 1.6, z + d[3]), 1.3, 0.9), 2 + k % 3)
    f.poe(f.seg((2.4, 2, -1.2), (5, 5.4, -2), 0.8, 0.5), 3).poe(f.seg((-2.2, -2, 1), (-4.8, 1, 2.6), 0.8, 0.5), 3)
    return [f.poe((np.hypot(f.x, f.z) < 4.3) & (abs(f.y) < 1.3) & (np.hypot(f.x, f.z) > 1.2), 5).pele(81, 0.18)]


def cogumelo():
    """Gordo e de chapéu pintado; no segundo quadro, amassado por quem pulou nele."""
    q = []
    for achata in (1.0, 0.5):
        f = F(26); chao = -12; topo = chao + 19 * achata; largo = 10.6 if achata == 1 else 12.6
        f.poe((np.hypot(f.x, f.z) <= np.interp(f.y, [chao, chao + 3, topo - 5], [4.6, 3.6, 3.2]) * (1.35 if achata < 1 else 1)) & (f.y > chao) & (f.y < topo - 3), 5)
        h = 9.5 * (0.55 + 0.45 * achata); cap = ((f.x / largo) ** 2 + (f.z / largo) ** 2 + ((f.y - topo + h) / h) ** 2 <= 1) & (f.y >= topo - h); f.poe(cap, 3).poe(cap & (f.y < topo - h + 1.2), 2)
        for a, y, t in ((0.3, 0.45, 2.5), (1.9, 0.3, 2.2), (3.3, 0.55, 2.7), (4.6, 0.3, 2.3), (5.6, 0.62, 1.9), (0, 0.98, 2.9)):
            R = largo * math.sqrt(1 - y * y); f.poe(cap & f.ovo((R * math.cos(a), topo - h + h * y, R * math.sin(a)), t), 5)
        q.append(f.pele(82, 0.1, False))
    return q


def monte():
    """Alguma coisa anda por baixo da areia: a corcova, com as rachas em volta."""
    f = F(30, 30, 16, 30); r = np.hypot(f.x, f.z); a = np.arctan2(f.z, f.x)
    m = f.y + 7.5 < 11 * np.exp(-(r / 7.4) ** 2) + 1.1 * np.sin(a * 5) * np.exp(-((r - 8) / 3) ** 2) + 0.4; m &= (r < 14.2) & (f.y > -7.6)
    f.poe(m, 3).poe(m & (np.sin(r * 1.5 + np.sin(a * 3)) > 0.55), 4).poe(m & (r < 11) & (r > 2.5) & (abs(np.sin(a * 2.5 + r * 0.12)) < 0.13), 1)
    return [f.pele(83, 0.2)]


def haste():
    """Uma haste de cobre fincada numa pedra; no segundo quadro, carregada."""
    q = []
    for acesa in (False, True):
        f = F(30, 14, 30, 14); r = np.hypot(f.x, f.z); f.poe(f.caixa((0, -13, 0), (11, 4, 11)) | f.caixa((0, -10, 0), (7, 3, 7)), 1).poe(r < np.interp(f.y, [-9, 9], [1.7, 1.2]) * ((f.y > -9) & (f.y < 9)), 3)
        for y in (-5, -1, 3): f.poe(f.toro((0, y, 0), 2.6, 0.9), 4 if not acesa else 5)
        f.poe(f.ovo((0, 10.6, 0), 3.4 if not acesa else 4.1), 4 if not acesa else 5)
        if acesa: f.poe((f.t > 0) & (r < 2) & (f.y > -8), 5)
        q.append(f.pele(84, 0.1))
    return q


def braseiro():
    """Uma bacia de ferro com três pés; no segundo quadro, com a brasa viva por dentro."""
    q = []
    for aceso in (False, True):
        f = F(24, 20, 20, 20); r = np.hypot(f.x, f.z); casca = np.interp(f.y, [-2, 1, 6], [3.6, 7.6, 8.8])
        for x, _, z in roda(3, 6.2): f.poe(f.seg((x * 1.18, -9.4, z * 1.18), (x * 0.8, 0, z * 0.8), 1.2), 1)
        f.poe((r <= casca) & (f.y > -3) & (f.y < 6), 2).poe((r <= casca - 1.7) & (f.y > 0.5), 0).poe((r <= casca - 1.7) & (f.y > 0.5) & (f.y < 3.4 + 0.8 * bagunca(f, 1.1)), 4 if aceso else 1)
        f.poe(f.toro((0, 5.8, 0), 8.3, 1.1), 3); q.append(f.pele(85, 0.14))
    return q


def argola():
    """Uma argola de vento em pé, de braços torcidos: passa-se por dentro dela, no rumo de z."""
    f = F(34, 34, 34, 8); r = np.hypot(f.x, f.y); a = np.arctan2(f.y, f.x); m = np.zeros(f.t.shape, bool)
    for k in range(3):
        g = a * 3 + k * 2 * math.pi / 3; m |= (r - 13.4 - 1.5 * np.cos(g)) ** 2 + (f.z - 1.6 * np.sin(g)) ** 2 < 2.1; f.poe((r - 13.4 - 1.5 * np.cos(g)) ** 2 + (f.z - 1.6 * np.sin(g)) ** 2 < 2.1, 3 + k)
    return [f]


# ------------------------------------------------------------------ as coisas do Capitão dos Naufrágios
def casco():
    """O navio que bateu no costão, adernado e meio enterrado: proa para +x, a popa arrancada, as costelas de fora."""
    f = F(64, 64, 34, 30); x = f.x + 32; y = f.y + 17; boca = np.interp(x, [0, 30, 48, 60], [11.5, 12.5, 9, .6]); sobe = np.interp(x, [0, 26, 50, 62], [0, 0, 3.2, 8]); alto = np.interp(x, [0, 20, 44, 62], [17, 15.5, 18.5, 25]); r = np.random.default_rng(41)
    fundo = np.clip((y - sobe) / 13, 0, 1) ** .42; l = boca * fundo; costas = (abs(f.z) <= l) & (abs(f.z) > l - 2.1) & (y >= sobe) & (y <= alto); costas |= (abs(f.z) <= l) & (y >= sobe) & (y < sobe + 2)
    falta = (x < 10 + 4.5 * np.sin(np.floor(y / 3) * 2.3)) | (np.hypot((x - 31) / 6.5, (y - 9) / 4.6) < 1 + .16 * np.sin(np.floor(y / 3) * 4)) & (f.z > 0)
    f.poe(costas & ~falta, 3).poe(costas & ~falta & (np.floor(y) % 3 == 0), 2).poe(costas & ~falta & (abs(y - alto) < 1.3), 5).poe(costas & ~falta & (abs(y - alto + 4.4) < .9), 4)
    for k in range(3, 60, 6):  # as costelas, à vista onde a tábua caiu
        c = (abs(x - k) < 1.1) & (abs(f.z) <= l - 1.2) & (abs(f.z) > l - 3.6) & (y >= sobe) & (y <= alto + (2.6 if k < 14 else .4)); f.poe(c, 2)
    f.poe((abs(y - 11.5) < 1.1) & (abs(f.z) < l - 2) & (x > 12) & (x < 52) & (r.random(f.t.shape[0])[:, None, None] < .84), 3).poe((abs(y - 11.5) < 1.1) & (abs(f.z) < l - 2) & (x > 12) & (x < 52) & (np.floor(f.z) % 4 == 0) & (f.t == 3), 2)
    f.poe(f.seg((22, 7, 0), (31.5, 15.5, 0), 1.5, .9), 2).poe(f.ovo((29, 3, 0), (2.6, 4.4, 2.4)), 4).poe(f.ovo((30.5, 7, 0), 2.1), 5); f.poe((abs(x - 3) < 1.6) & (abs(f.z) < 1.6) & (y < 21), 2)
    return [f.pele(301, .2)]


def mastro():
    """O mastro partido, com a verga torta, a vela em farrapos e o cesto da gávea."""
    f = F(56, 40, 56, 14); f.poe(f.seg((0, -28, 0), (1.4, 25, 0), 1.9, 1.2), 2).poe(f.seg((-17, 15.5, 1.6), (17, 19, 1.6), 1.1), 2)
    v = (abs(f.x) < 15.5) & (f.y < 15.5 + f.x * .1) & (abs(f.z - 2.6 - 2.2 * np.cos(f.x * .1) * np.clip((16 - f.y) / 12, 0, 1)) < .9); baixo = -6 + 5.5 * np.sin(np.floor(f.x / 3) * 1.9) + 2.5 * np.sin(np.floor(f.x / 2) * 4.1)
    v &= (f.y > baixo) & ~(np.hypot(f.x + 6, (f.y - 6) * .8) < 2.7) & ~(np.hypot((f.x - 8) * .8, f.y - 1) < 3); f.poe(v, 4).poe(v & (np.floor(f.x) % 6 == 0), 3).poe(v & (f.y > 13 + f.x * .1), 5)
    f.poe((f.rev(lambda y: np.where((y > 19) & (y < 24), 4.6, 0))) & ~(f.rev(lambda y: np.where(y > 20.5, 3.3, 0))), 3).poe(f.toro((1.2, 24, 0), 4.3, .9), 5)
    b = (abs(f.z) < .8) & (f.x > 1) & (f.x < 11 - abs(f.y - 27.4) * .0) & (abs(f.y - 26.4 - .7 * np.sin(f.x * .7)) < 1.9) & ~((f.x > 8) & (abs(f.y - 26.4) < .8)); return [f.poe(b, 1).pele(302, .12)]


def navio():
    """O navio fantasma inteiro, de velas cheias: navega para +z."""
    f = F(40, 20, 40, 40); z = f.z + 20; y = f.y + 20; boca = np.interp(z, [0, 4, 24, 36, 40], [5, 6.4, 6.6, 2.6, .3]); sobe = np.interp(z, [0, 8, 28, 40], [2, 0, 0, 7]); alto = np.interp(z, [0, 9, 10, 30, 40], [14, 13, 9.5, 9.5, 14]); l = boca * np.clip((y - sobe) / 7, 0, 1) ** .45
    m = (abs(f.x) <= l) & (y >= sobe) & (y <= alto) & ((abs(f.x) > l - 1.4) | (y < alto - 2)); f.poe(m, 2).poe(m & (np.floor(y) % 3 == 0), 1).poe(m & (abs(y - alto) < 1.1), 4).poe((abs(f.x) > l - 1.2) & m & (abs(y - 6.4) < 1) & (np.floor(z) % 5 == 2) & (z > 7) & (z < 31), 5)
    f.poe(f.seg((0, -9, 16), (0, -2, 21), .9), 2)
    for c, h, w in ((-9, 33, 7.4), (2, 39, 9), (12, 31, 6.4)):
        f.poe(f.seg((0, -12, c), (0, h - 20, c), .9), 2)
        for a, b, g in ((.34, .66, 1), (.69, .95, .74)):
            ya, yb = a * h, b * h; u = np.clip((y - ya) / (yb - ya), 0, 1); v = (y > ya + 1.2 * np.sin(np.floor(f.x / 2) * 2.6 + c)) & (y < yb) & (abs(f.x) < w * g * (1.06 - .14 * u)) & (abs(f.z - c - 1.2 - 2.4 * np.sin(u * math.pi) * (1 - (f.x / (w * 1.3)) ** 2)) < .8); f.poe(v, 4).poe(v & (u > .84), 5).poe(v & (np.floor(f.x) % 5 == 0), 3)
    return [f.poe(f.caixa((0, 19, 4), (.9, 1.8, 5)), 5).pele(303, .1, False)]


def lanterna():
    """A lanterna do navio: apagada, com craca; no segundo quadro, acesa."""
    q = []
    for acesa in (False, True):
        f = F(22, 14, 22, 14); vidro = (abs(f.x) < 3.6) & (abs(f.z) < 3.6) & (abs(f.y + 1.4) < 4.6); f.poe(vidro, 4 if acesa else 1)
        if acesa: f.poe(vidro & (np.hypot(f.x, f.z) < 3 - abs(f.y + 1.6) * .35) | vidro & (abs(f.y + 1.4) < 2), 5)
        for x in (-1, 1):
            for z in (-1, 1): f.poe(f.caixa((x * 4, -1.4, z * 4), (1.4, 10, 1.4)), 2)
        f.poe(f.caixa((0, -7.4, 0), (11, 2.4, 11)), 2).poe(f.caixa((0, -9.4, 0), (8, 1.8, 8)), 1).poe((np.maximum(abs(f.x), abs(f.z)) < 5.8 - (f.y - 3.4) * 1.1) & (f.y > 3.4) & (f.y < 7.4), 3).poe(f.toro((0, 8.2, 0), 2.3, .8, "z"), 3)
        if not acesa: [f.poe(f.ovo(c, 1.5), 4) for c in ((4.4, -4.6, 2), (-3.4, -6.4, 4.4), (1.6, 4.4, 4))]
        q.append(f.pele(304, .1))
    return q


def bussola():
    """A caixa da bússola do capitão, aberta e deitada: a rosa dos ventos olha para +y, o norte é +z."""
    f = F(28, 28, 8, 28); r, a = np.hypot(f.x, f.z), np.arctan2(f.x, f.z); f.poe((r < 12.6) & (abs(f.y + 1.6) < 2), 2).poe((r < 10.6) & (abs(f.y + .2) < .8), 4).poe(f.toro((0, .6, 0), 11.8, 1.5), 3)
    c = (f.y > -.9) & (f.y < .7) & (r < 10.4)
    f.poe(f.toro((0, .4, -13.2), 2, .8), 3).pele(305, .05); return [f.poe(c, 5).poe(c & (r < 9.8 * np.clip(1 - abs((((a + math.pi / 4) * 2 / math.pi) % 1) - .5) * 2.8, 0, 1)), 2).poe(c & (r < 6.4 * np.clip(1 - abs(((a * 2 / math.pi) % 1) - .5) * 2.8, 0, 1)), 3).poe(c & (r > 9.6) & (np.floor((a + math.pi) * 8 / math.pi + .5) % 2 == 0), 2)]


def ponteiro():
    """A agulha da bússola: a seta vermelha aponta para +y."""
    f = F(22, 11, 22, 4); return [f.poe((abs(f.x) < 1.1) & (abs(f.z) < 1) & (abs(f.y) < 9), 1).poe((abs(f.x) < np.interp(f.y, [1.6, 1.7, 10.8], [0, 4.6, .3])) & (abs(f.z) < 1.2) & (f.y > 1.6), 2).poe((abs(f.x) < np.interp(f.y, [1.6, 8], [1.6, .2])) & (abs(f.z) < 1.9) & (f.y > 1.8), 3).poe(f.ovo((0, 0, 0), (2, 2, 2.2)), 5)]


def ancora():
    """A âncora: as unhas para +y (é a parte que bate), a argola atrás."""
    f = F(30, 26, 30, 7); f.poe(f.seg((0, -9, 0), (0, 11, 0), 1.9, 2.3), 3).poe(f.caixa((0, -7, 0), (15, 2.8, 3.4)), 2).poe(f.toro((0, -11.8, 0), 2.9, 1.2, "z"), 4)
    for l in (-1, 1): f.poe(f.fita([(0, 12.4, 0), (l * 5, 11.6, 0), (l * 9, 7.6, 0), (l * 10.6, 2, 0)], [2.3, 2.1, 1.8, 1.4]), 3).poe(f.prisma([(l * 7.4, 4), (l * 12.8, 4), (l * 11, -2.6)], -2.4, 2.4), 5).poe(f.ovo((l * 7.6, -7, 0), 1.8), 4)
    return [f.poe(f.ovo((0, 12.6, 0), (2.8, 2.4, 2.6)), 5).pele(306, .14)]


def leme():
    """A roda do leme, de pé, olhando para +z."""
    f = F(30, 30, 30, 6); f.poe(f.toro((0, 0, 0), 9.4, 1.5, "z"), 3)
    for k in range(8):
        a = k * math.pi / 4; d = (math.cos(a), math.sin(a)); f.poe(f.seg((0, 0, 0), (d[0] * 13.6, d[1] * 13.6, 0), 1), 2).poe(f.seg((d[0] * 11.4, d[1] * 11.4, 0), (d[0] * 14, d[1] * 14, 0), 1.4), 4).poe(f.ovo((d[0] * 9.4, d[1] * 9.4, 1.2), 1.2), 5)
    return [f.poe(f.ovo((0, 0, 0), (3.2, 3.2, 2.6)), 4).poe(f.ovo((0, 0, 1.6), 1.6), 5).pele(307, .08)]


GRANDES = {f.__name__: f for f in (estrela, lasca, corte, racha, clarao, bico, espora, pata, asa, pluma, bola, cauda, punho, palma, pinca, mandibula, lanca, martelo, bastao, carta, vela, porta, olho, lua, sol, engrenagem, ima, tranca,
                                   espelho, tambor, sino, rede, bigorna, tesoura, corvo, fenix, cisne, galo, pedra_grande, pico, raiz, flor, tronco, onda, coluna, labareda, redemoinho, raio, cipo, corrente, fio, jato, coroa_de_chefe, placa, ninho, concha, caco, bolha, fumaca, graveto, cogumelo, monte, haste,
                                   braseiro, argola, casco, mastro, navio, lanterna, bussola, ponteiro, ancora, leme)}
MIUDOS = {f.__name__: f for f in (brasa, gota, folha, petala, espinho, polen, pedra, areia, cristal, risco, pena, faisca, floco, nota, estrelinha, coracao, seta, barro, rebite, confete, caquinho, sombrinha)}
RODAS = ("anel", "aro", "circulo")  # estes o jogo monta pedra por pedra, em roda: crescem sem engrossar


def grava(arquivo, nomes):
    """Todos num arquivo só: nome, quantos cubinhos no tamanho inteiro, medidas, quadros e os tons, um byte por cubinho."""
    b = [struct.pack(">H", len(nomes))]
    for nome in nomes:
        q = (GRANDES.get(nome) or MIUDOS[nome])(); n = nome.encode(); b.append(struct.pack(">B", len(n)) + n + struct.pack(">BB", q[0].n, len(q)))
        for f in q: b.append(struct.pack(">BBB", *f.t.shape) + f.t.tobytes())
    dados = gzip.compress(b"".join(b), 9, mtime=0); arquivo.write_bytes(dados); return len(dados)


# ------------------------------------------------------------------ ver sem abrir o jogo
def foto(t, cores, lado=150, giro=35, desce=25):
    """Um retrato do modelo, com luz e sombra, para conferir a forma."""
    from PIL import Image
    a, b = math.radians(giro), math.radians(desce); cheio = np.pad(t > 0, 1); P = np.argwhere(t > 0); c = np.array(t.shape) / 2; esc = lado * 0.92 / (np.linalg.norm(t.shape) * 0.86); im = np.zeros((lado, lado, 4), np.uint8); fundo = np.full((lado, lado), -1e9)
    def rot(v): x, y, z = v[..., 0], v[..., 1], v[..., 2]; x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a); return np.stack([x, y * math.cos(b) - z * math.sin(b) * -1 * -1, y * math.sin(b) + z * math.cos(b)], -1)
    for n, sombra in (((0, 1, 0), 1), ((0, -1, 0), 0.55), ((0, 0, 1), 0.86), ((0, 0, -1), 0.8), ((1, 0, 0), 0.72), ((-1, 0, 0), 0.68)):
        if rot(np.array(n, float))[2] <= 0: continue
        q = P[~cheio[P[:, 0] + 1 + n[0], P[:, 1] + 1 + n[1], P[:, 2] + 1 + n[2]]]
        if not len(q): continue
        u, v = [np.array(e, float) for e in ((1, 0, 0), (0, 1, 0), (0, 0, 1)) if abs(np.dot(e, n)) < 0.5]; k = max(2, int(esc) + 2)
        for i in range(k):
            for j in range(k):
                w = rot(q + 0.5 - c + np.array(n) * 0.5 + u * ((i + 0.5) / k - 0.5) + v * ((j + 0.5) / k - 0.5)); X = np.clip((lado / 2 + w[:, 0] * esc).astype(int), 0, lado - 1); Y = np.clip((lado / 2 - w[:, 1] * esc).astype(int), 0, lado - 1)
                o = np.argsort(w[:, 2]); X, Y, Z, T = X[o], Y[o], w[o, 2], t[tuple(q[o].T)]; ok = Z > fundo[Y, X]; X, Y, Z, T = X[ok], Y[ok], Z[ok], T[ok]; fundo[Y, X] = Z; cor = np.array(cores)[np.where(T == 6, 2, np.where(T == 7, 3, T - 1))]; im[Y, X, :3] = cor * sombra; im[Y, X, 3] = 255
    return Image.fromarray(im, "RGBA")


def cores(nome): return [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in PALETAS[nome].split()]


def previa(arquivo, pares, colunas=10, lado=150):
    """pares: (modelo, paleta). Uma folha com todos, cada quadro ao lado do outro."""
    from PIL import Image, ImageDraw
    cel = [(f"{n}{i or ''}", foto(f.t, cores(p), lado)) for n, p in pares for i, f in enumerate((GRANDES.get(n) or MIUDOS[n])())]; folha = Image.new("RGB", (colunas * lado, -(-len(cel) // colunas) * lado), (96, 128, 88))
    for k, (n, im) in enumerate(cel): x, y = k % colunas * lado, k // colunas * lado; folha.paste(im, (x, y), im); ImageDraw.Draw(folha).text((x + 3, y + 2), n, fill=(255, 255, 255))
    folha.save(arquivo); print(arquivo, folha.size, len(cel))
