"""Os desenhos dos efeitos dos golpes, em pixel art. Cada um é feito uma vez só, em cinco tons (do contorno ao brilho), e pintado
com a paleta de cada elemento: por isso a mesma garra pode ser de fogo, de gelo ou de pedra.

Convenção: o que tem direção (bico, garra, lança, raio...) é desenhado apontando para CIMA. O jogo gira na direção do golpe.

Quem usa: ferramentas/efeitos_golpes.py, que escolhe o que cada golpe mostra e grava só as pinturas usadas.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

# ------------------------------------------------------------------ paletas: contorno, escuro, médio, claro, brilho
PALETAS = {
    "fogo": "#5A1408 #C4300F #FF6A2A #FFB43A #FFF3B0", "agua": "#0F2A66 #1F5FD0 #3A8DFF #8FD0FF #F0FBFF",
    "planta": "#14401C #2A7A34 #4CC24C #A6E86A #F4FFD0", "terra": "#3A2412 #7A4E24 #C08A40 #E8C67A #FFF0CC",
    "ar": "#3E7488 #7DB8CC #B8E6F0 #E0F8FC #FFFFFF", "eletrico": "#6A3C00 #E08A00 #FFD83A #FFF08A #FFFFFF",
    "gelo": "#14506A #2A9CC0 #4FD8E8 #B0F4FA #FFFFFF", "escuridao": "#120C26 #38286A #6A55B0 #A99BE0 #F0E8FF",
    "neutro": "#3E3E46 #82828C #C4C4CC #ECECF0 #FFFFFF", "ouro": "#5A3200 #B87414 #F0B428 #FFE27A #FFFCE0",
    "areia": "#6A4A20 #A88040 #DCB464 #F4DC9C #FFF8DC", "magma": "#2E0E0A #7A1C0C #E8480F #FF9A2A #FFF0A0",
    "veneno": "#2A1040 #5E2488 #9A46C8 #B8E04A #F0FFB0", "lodo": "#24180E #4E3820 #7E6038 #AC8E5C #DCC898",
    "rosa": "#5E1838 #C03C78 #F480B0 #FFC0DC #FFF4FA", "sangue_frio": "#0E2030 #2E5068 #6A94AC #B4D4E0 #F4FCFF",
    "cobre": "#3C1A0C #8A4420 #D07838 #F4B070 #FFE8C8", "cinza": "#1E1A1C #46403F #7C7472 #B4ACA8 #ECE6E0",
    "cristal": "#3A1C5A #7A48B8 #B88AF0 #E4CCFF #FFFFFF", "porcelana": "#2A4470 #6A8CC0 #DCE6F0 #F6F8FA #FFFFFF",
    "som": "#2C1A5E #5B48C8 #6FB4FF #BDF0FF #FFFFFF", "madeira": "#2E1A0C #5E3A1C #946234 #C89458 #F0D0A0",
}


def paleta(nome): return [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,) for c in PALETAS[nome].split()]


def pintar(tons, cores):
    """Tons 0 (nada) a 5 (brilho) viram uma imagem com as cores da paleta."""
    a = np.zeros(tons.shape + (4,), np.uint8)
    for k, c in enumerate(cores, 1): a[tons == k] = c
    return Image.fromarray(a, "RGBA")


# ------------------------------------------------------------------ pincéis
def tela(n=32): return np.zeros((n, n), np.uint8)
def grade(n): return np.mgrid[0:n, 0:n].astype(float)[::-1] + 0.5      # x, y do meio de cada pixel


def poligono(pontos, n=32):
    im = Image.new("L", (n * 4, n * 4)); ImageDraw.Draw(im).polygon([(x * 4, y * 4) for x, y in pontos], fill=255)
    return np.asarray(im.resize((n, n), Image.BOX)) > 127


def espelho(pontos, n=32): return poligono(pontos, n) | poligono([(n - x, y) for x, y in pontos], n)
def disco(cx, cy, r, n=32): x, y = grade(n); return np.hypot(x - cx, y - cy) <= r
def elipse(cx, cy, a, b, n=32): x, y = grade(n); return ((x - cx) / a) ** 2 + ((y - cy) / b) ** 2 <= 1


def linha(pontos, larguras, n=32):
    """Um traço grosso que passa pelos pontos; a largura muda de um para o outro."""
    m = np.zeros((n, n), bool); x, y = grade(n)
    if not hasattr(larguras, "__len__"): larguras = [larguras] * len(pontos)
    for (a, b), (la, lb) in zip(zip(pontos, pontos[1:]), zip(larguras, larguras[1:])):
        dx, dy = b[0] - a[0], b[1] - a[1]; c = dx * dx + dy * dy or 1
        t = np.clip(((x - a[0]) * dx + (y - a[1]) * dy) / c, 0, 1)
        m |= np.hypot(x - a[0] - t * dx, y - a[1] - t * dy) <= (la + (lb - la) * t) / 2
    return m


def fundo(mask):
    """A quantos pixels da beirada cada pixel está (1 = na beirada)."""
    d = np.zeros(mask.shape, int); m = mask.copy(); k = 0
    while m.any():
        k += 1; d[m] = k
        p = np.pad(m, 1); m = m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    return d


def luz(mask, claro=5, contorno=True, passo=None):
    """Forma acesa por dentro: contorno escuro, meio brilhante."""
    d = fundo(mask); m = d.max() or 1; t = np.zeros(mask.shape, np.uint8)
    base = 1 if contorno else 2
    if m == 1: t[mask] = max(base, claro - 2); return t
    f = (d - 1) / (m - 1) if passo is None else np.minimum(1, (d - 1) / passo)
    t[mask] = np.clip(np.round(base + f * (claro - base)), base, claro)[mask]
    return t


def solido(mask, luz_de=(-0.6, -0.8), claro=4):
    """Forma de verdade, com a luz vindo do alto à esquerda: contorno, sombra embaixo e brilho em cima."""
    n = mask.shape[0]; x, y = grade(n); d = fundo(mask); t = np.zeros(mask.shape, np.uint8)
    if not mask.any(): return t
    cx, cy = x[mask].mean(), y[mask].mean(); r = max(1, np.hypot(x[mask] - cx, y[mask] - cy).max())
    f = ((x - cx) * luz_de[0] + (y - cy) * luz_de[1]) / r
    t[mask] = np.where(f > 0.3, claro, np.where(f > -0.25, 3, 2))[mask]
    t[mask & (d == 1)] = 1
    return t


def por(*camadas):
    """Uma por cima da outra."""
    r = camadas[0].copy()
    for c in camadas[1:]: r[c > 0] = c[c > 0]
    return r


def tom(mask, k): return np.where(mask, k, 0).astype(np.uint8)
def tirar(t, mask): r = t.copy(); r[mask] = 0; return r
def girar(t, graus): return np.asarray(Image.fromarray(t).rotate(-graus, Image.NEAREST))
def sorte(semente): return np.random.default_rng(semente)


def letras(texto):
    """Mapa de letras: . nada, 1 a 5 os tons."""
    l = [s.strip() for s in texto.strip().splitlines()]
    return np.array([[0 if c == "." else int(c) for c in s] for s in l], np.uint8)


# ------------------------------------------------------------------ o que corta, bate e estoura
def corte():
    """Uma lua fina que nasce numa ponta, atravessa e some na outra."""
    q = []; x, y = grade(48)
    f = (np.arctan2(y - 27, x - 24) + math.pi * 1.12) / (math.pi * 1.24)                  # 0 na ponta esquerda, 1 na direita
    f = np.where(f > 1.4, f - 2 / 1.24, f); r = np.hypot(x - 24, y - 27)
    for de, ate, gordo in ((0.0, 0.42, 6), (0.0, 0.86, 10), (0.08, 1.0, 11), (0.42, 1.0, 7), (0.72, 1.0, 3.6)):
        meio = np.sin(np.clip((f - de) / (ate - de), 0, 1) * math.pi) ** 0.75 * gordo; fora = 23.4 - r
        m = (f > de) & (f < ate) & (fora > 0) & (fora < meio); g = np.where(m, fora / np.maximum(meio, 1e-6), 0)
        t = tela(48); t[m] = np.where(g < 0.12, 3, np.where(g < 0.46, 5, np.where(g < 0.66, 4, np.where(g < 0.85, 3, 2))))[m]
        q.append(t)
    return q


def garra():
    """Três riscos lado a lado, abertos em leque."""
    q = []
    for de, ate, g in ((0.55, 1.0, 3), (0.1, 1.0, 4.6), (0.0, 0.9, 4.2), (0.0, 0.55, 2.8), (0.0, 0.25, 1.6)):
        m = np.zeros((32, 32), bool)
        for k in (-1, 0, 1):
            pts = [(16 + k * (8.5 + 1.5 * f) + 3.5 * math.sin(f * math.pi) * (1 if k >= 0 else -1) * (k != 0) + (2.5 * math.sin(f * math.pi) if k == 0 else 0), 30 - 28 * f + abs(k) * 2)
                   for f in np.linspace(de, ate, 8)]
            m |= linha(pts, [g * math.sin(max(0.12, min(0.95, i / 7)) * math.pi) + 0.6 for i in range(8)])
        q.append(luz(m, contorno=True, passo=1.3))
    return q


def estrela():
    """O estalo da pancada: uma estrela torta de pontas grossas que abre, fica oca e some."""
    q = []; compr = (1, 0.72, 0.9, 0.66, 1, 0.78, 0.94, 0.7)
    def forma(fora, dentro, vira):
        p = []
        for k in range(16):
            b = k * math.pi / 8 + vira; r = fora * compr[k // 2] if k % 2 == 0 else dentro; p.append((16 + r * math.cos(b), 16 + r * math.sin(b)))
        return poligono(p)
    for fora, dentro, oco, vira in ((8, 4, None, 0.2), (15.8, 7.4, None, 0.3), (16, 8.2, (11.5, 5.6), 0.38), (16, 8, (15, 7.2), 0.44)):
        m = forma(fora, dentro, vira)
        if oco: m &= ~forma(*oco, vira)
        q.append(luz(m, passo=3 if not oco else 1.2))
    return q


def anel():
    """Onda de choque: um anel que alarga e afina."""
    x, y = grade(48); r = np.hypot(x - 24, y - 24); q = []
    for raio, g in ((8, 6), (14, 6), (19, 4.6), (22, 3), (23.4, 1.6)):
        m = (r <= raio) & (r > raio - g); f = (raio - r) / g; t = np.zeros((48, 48), np.uint8)
        t[m] = np.where(f < 0.2, 2, np.where(f < 0.45, 5, np.where(f < 0.7, 4, np.where(f < 0.88, 3, 2))))[m]
        q.append(t)
    return q


def aro():
    """Um aro fino, para ondas de som e para o que se fecha em volta."""
    x, y = grade(32); r = np.hypot(x - 16, y - 16); t = tom((r < 15.6) & (r > 12), 2)
    t = por(t, tom((r < 15) & (r > 13), 4)); t[(r < 14.4) & (r > 13.6)] = 5
    return [t]


def circulo():
    """O círculo do terreiro no chão: dois aros, oito penas e o pé de galinha no meio."""
    q = []
    for vez in range(2):
        x, y = grade(48); r = np.hypot(x - 24, y - 24); a = np.arctan2(y - 24, x - 24)
        t = tom((r < 23.6) & (r > 21.6), 3); t = por(t, tom((r < 23) & (r > 22), 5), tom((r < 15.4) & (r > 14.2), 4))
        for k in range(8):
            b = k * math.pi / 4 + vez * math.pi / 8
            p = [(24 + d * math.cos(b), 24 + d * math.sin(b)) for d in (15.5, 18, 21.5)]
            t = por(t, tom(linha(p, [1, 2.6, 0.6], 48), 4))
        pe = np.zeros((48, 48), bool)
        for g in (-38, 0, 38):
            b = math.radians(g - 90); pe |= linha([(24, 27), (24 + 11 * math.cos(b), 27 + 11 * math.sin(b))], [2.6, 1.2], 48)
        pe |= linha([(24, 27), (24, 34)], [2.6, 1.2], 48)
        q.append(por(t, tom(pe, 5 if vez else 4)))
    return q


def racha():
    """O chão rachando a partir do meio."""
    q = []; rn = sorte(7); galhos = []
    for k in range(7):
        a = k * 2 * math.pi / 7 + rn.uniform(-0.25, 0.25); p = [(24.0, 24.0)]
        for _ in range(5): a += rn.uniform(-0.5, 0.5); p.append((p[-1][0] + 4.4 * math.cos(a), p[-1][1] + 4.4 * math.sin(a)))
        galhos.append(p)
    for quanto in (2, 4, 6):
        m = np.zeros((48, 48), bool); f = m.copy()
        for p in galhos:
            m |= linha(p[:quanto], [4.2 - 3 * i / 6 for i in range(quanto)], 48); f |= linha(p[:quanto], [2 - 1.4 * i / 6 for i in range(quanto)], 48)
        q.append(por(tom(m, 1), tom(f, 4 if quanto < 6 else 3)))
    return q


def clarao():
    x, y = grade(32); r = np.hypot(x - 16, y - 16) + 1.2 * np.sin(np.arctan2(y - 16, x - 16) * 6)
    return [por(tom(r < R, 3), tom(r < R * 0.78, 4), tom(r < R * 0.5, 5)) for R in (6, 11, 15)] + [por(tom((r < 15.5) & (r > 10), 3), tom((r < 14) & (r > 11.5), 4))]


# ------------------------------------------------------------------ o corpo do galo em luz: bico, espora, pé, asa...
def bico():
    """Um bico enorme: aberto, meio aberto e fechado."""
    q = []
    for abre in (30, 16, 0):
        def meia(lado, gordo, ponta):
            p = [(16, 30), (16 + lado * gordo, 30), (16 + lado * (gordo + 1.5), 20), (16 + lado * gordo * 0.7, 9), (16 - lado * 0.6, ponta), (16 - lado * 0.2, 16)]
            g = math.radians(abre * lado); return [(16 + (px - 16) * math.cos(g) - (py - 30) * math.sin(g), 30 + (px - 16) * math.sin(g) + (py - 30) * math.cos(g)) for px, py in p]
        cima, baixo = solido(poligono(meia(-1, 8.5, 2))), solido(poligono(meia(1, 6.5, 5)), claro=3)
        narina = tom(disco(16 + (10.5 - 16) * math.cos(math.radians(-abre)) + 8 * math.sin(math.radians(-abre)), 22, 1.1), 1)
        q.append(por(baixo, cima, narina if abre < 20 else tela()))
    return q


def espora():
    m = poligono([(9, 30), (22, 30), (24, 22), (22.5, 13), (17, 2), (17.2, 10), (14, 18), (9, 24)])
    aro_ = tom(poligono([(7, 25), (25, 25), (25, 29), (7, 29)]), 2)
    return [por(solido(m), tirar(aro_, ~poligono([(7, 25), (25, 25), (25, 29), (7, 29)])), tom(linha([(18.5, 8), (19.5, 15), (18.5, 21)], [0.6, 1.8, 1.2]), 5))]


def pata():
    """O pé de galinha visto de cima, com as unhas."""
    m = np.zeros((32, 32), bool); u = m.copy()
    for g in (-46, 0, 46):
        b = math.radians(g - 90); d = 15.5 if g else 17.5
        def em(r): return (16 + r * math.cos(b), 20 + r * math.sin(b))
        m |= linha([em(0), em(d * 0.4), em(d * 0.72)], [5.4, 4.6, 5]); u |= linha([em(d * 0.76), em(d * 1.1)], [3.6, 0.8])
    m |= disco(16, 20.5, 4) | linha([(16, 21), (16, 27)], [5, 4.4]); u |= linha([(16, 27.4), (16, 31.4)], [3.4, 0.8])
    t = por(luz(u, claro=5, passo=1), solido(m))
    for g in (-46, 0, 46): b = math.radians(g - 90); t = por(t, tom(linha([(16 + 5.5 * math.cos(b), 20 + 5.5 * math.sin(b)), (16 + 7.5 * math.cos(b), 20 + 7.5 * math.sin(b))], 1.4), 5))
    return [t]


def asa():
    """Uma asa aberta em leque: a raiz embaixo, as penas para cima."""
    q = []
    for fecha in (0.62, 1.0):
        t = tela()
        for k in range(6):
            b = math.radians(-90 + (-46 + k * 21) * fecha); d = 27 - abs(k - 2.2) * 2.2
            p = [(13 + r * math.cos(b), 29 + r * math.sin(b)) for r in (3, d * 0.6, d)]
            t = por(t, solido(linha(p, [3, 6.4, 3.2]), claro=4), tom(linha([p[0], (13 + d * 0.86 * math.cos(b), 29 + d * 0.86 * math.sin(b))], 0.9), 5 if k % 2 else 4))
        q.append(por(t, solido(disco(13.5, 27, 4))))
    return q


def pluma():
    """Uma pena grande e afiada, com a ponta para cima."""
    m = poligono([(16, 0.5), (21, 7), (22.5, 15), (20.5, 23), (16.8, 27), (15.2, 27), (11.5, 23), (9.5, 15), (11, 7)]); t = luz(m, claro=4, passo=3)
    for y in (9, 13, 17, 21): t = por(t, np.where(m, tom(linha([(16, y + 2), (10, y - 2)], 0.9) | linha([(16, y + 2), (22, y - 2)], 0.9), 2), 0).astype(np.uint8))
    return [por(t, tom(linha([(16, 3), (16, 31)], [0.8, 1.8]), 5), tom(linha([(16, 28), (16, 31.5)], 1.6), 1))]


def cauda():
    """Um gomo da cauda ou do chicote, para emendar no seguinte."""
    m = poligono([(4.5, 16), (4.5, 0), (11.5, 0), (11.5, 16)], 16); t = tom(m, 3)
    t[:, 4:6] = 1; t[:, 5:6] = 2; t[:, 10:11] = 2; t[:, 11:12] = 1; t[:, 4] = 0; t[:, 7:9] = 4
    for y in range(0, 16, 8): t[y, 5:11] = 1; t[y + 3, 7:9] = 5
    return [t]


def punho():
    b = poligono([(6, 6), (9, 3), (24, 3), (27, 7), (27, 18), (23, 22), (9, 22), (5, 18)])
    t = solido(b)
    for x in (11, 16, 21): t = por(t, tom(linha([(x, 4), (x, 12)], 1), 1))
    t = por(t, solido(poligono([(4, 11), (15, 11), (17, 14), (15, 17), (4, 17)])), solido(poligono([(8, 21), (24, 21), (25, 30), (7, 30)]), claro=3))
    return [por(t, tom(poligono([(7, 24), (25, 24), (25, 26), (7, 26)]), 4), tom(linha([(9, 5), (13, 5)], 1), 5))]


def palma():
    m = poligono([(8, 16), (24, 16), (24, 26), (20, 30), (12, 30), (8, 26)])
    for x, y in ((9.8, 6), (14, 3), (18.2, 3.4), (22.3, 6.6)): m |= linha([(x, 20), (x, y)], [4.2, 3])
    m |= linha([(24, 25), (28.5, 17)], [4.4, 3])
    x, y = grade(32); r = np.hypot(x - 16, y - 22)
    return [por(luz(m, claro=4), tom((r < 4.4) & (r > 3), 5), tom(r < 1.3, 5))]


def pinca():
    """A pinça do caranguejo, aberta e fechada."""
    q = []
    for abre in (18, 0):
        def dedo(lado, g):
            p = [(16, 22), (16 + lado * 9.5, 20), (16 + lado * 10.5, 11), (16 + lado * 5, 3), (16 + lado * 1.4, 2), (16 + lado * 4.4, 11)]
            g = math.radians(g * lado); return [(16 + (px - 16) * math.cos(g) - (py - 22) * math.sin(g), 22 + (px - 16) * math.sin(g) + (py - 22) * math.cos(g)) for px, py in p]
        q.append(por(solido(poligono([(12, 20), (20, 20), (21, 31), (11, 31)]), claro=3), solido(poligono(dedo(-1, abre))), solido(poligono(dedo(1, abre * 0.7)), claro=3)))
    return q


def mandibula():
    """Metade de uma boca, com os dentes para cima."""
    g = solido(poligono([(1, 31), (2, 20), (30, 20), (31, 31)]), claro=3)
    for k, x in enumerate((4.5, 10.2, 16, 21.8, 27.5)):
        h = 6 if k in (0, 4) else 9; g = por(g, luz(poligono([(x - 3, 21.5), (x + 3, 21.5), (x, 20 - h)]), claro=5, passo=1.2))
    return [g]


# ------------------------------------------------------------------ armas e coisas
def lanca():
    c = solido(poligono([(14.3, 14), (17.7, 14), (17.7, 32), (14.3, 32)]), claro=3)
    p = luz(poligono([(16, 0.5), (21.5, 10), (19, 15), (13, 15), (10.5, 10)]), claro=5)
    return [por(c, p, tom(poligono([(12.5, 14.5), (19.5, 14.5), (19.5, 16.5), (12.5, 16.5)]), 2))]


def martelo():
    c = solido(poligono([(14, 12), (18, 12), (18, 32), (14, 32)]), claro=3)
    k = solido(poligono([(3, 3), (29, 3), (30.5, 5), (30.5, 13), (29, 15), (3, 15), (1.5, 13), (1.5, 5)]))
    return [por(c, k, tom(poligono([(6, 5), (26, 5), (26, 6.4), (6, 6.4)]), 5), tom(poligono([(7, 3.6), (8.2, 3.6), (8.2, 14), (7, 14)]) | poligono([(23.8, 3.6), (25, 3.6), (25, 14), (23.8, 14)]), 2))]


def bastao():
    """Um gomo do bastão e a ponta dele."""
    t = tela(16)
    for x, k in ((5, 1), (6, 2), (7, 4), (8, 5), (9, 3), (10, 1)): t[:, x] = k
    p = t.copy(); p[0:2] = 0; p[2:11, 4:12] = 3; p[2:11, 4] = 1; p[2:11, 11] = 1; p[2, 4:12] = 1; p[10, 4:12] = 1; p[3:10, 6:8] = 5; p[6, 5:11] = 2
    return [t, p]


def carta():
    q = []
    for l in (10, 5.5, 1.6):
        m = poligono([(16 - l, 2), (16 + l, 2), (16 + l, 30), (16 - l, 30)]); t = tom(m, 5); t[m & (fundo(m) == 1)] = 1
        if l > 5: t[m & (fundo(m) == 2)] = 4
        if l == 10:
            pe = np.zeros((32, 32), bool)
            for g in (-36, 0, 36): b = math.radians(g - 90); pe |= linha([(16, 18), (16 + 7 * math.cos(b), 18 + 7 * math.sin(b))], [2.4, 1.2])
            t = por(t, tom(pe | linha([(16, 18), (16, 23)], [2.4, 1.2]), 2))
        q.append(t)
    return q


def vela():
    c = solido(poligono([(12, 16), (20, 16), (20, 31), (12, 31)])); c = por(c, tom(linha([(16, 16), (16, 13)], 1), 1), tom(linha([(19, 16), (19, 21)], 1.4), 5))
    f = luz(poligono([(16, 2), (19.5, 8), (19, 12), (16, 14), (13, 12), (12.5, 8)]), claro=5)
    s = tom(linha([(16, 12), (14, 9), (17, 6), (15, 2)], [1.4, 2.2, 2, 1]), 3)
    return [por(c, f), por(c, s)]


def porta():
    m = poligono([(4, 31), (4, 8), (8, 3), (24, 3), (28, 8), (28, 31)]); t = solido(m, claro=3)
    for x in (10, 16, 22): t = por(t, tom(linha([(x, 5), (x, 30)], 1), 1))
    for y in (10, 24): t = por(t, tom(poligono([(5, y), (27, y), (27, y + 2.5), (5, y + 2.5)]), 2), tom(disco(7, y + 1.2, 0.8) | disco(25, y + 1.2, 0.8), 5))
    return [por(t, tom(disco(24, 18, 1.8), 5))]


def olho():
    q = []
    for h in (8, 3, 0.8):
        m = elipse(16, 16, 14.5, h); t = luz(m, claro=3, passo=2)
        if h > 1: t = por(t, np.where(m, tom(disco(16, 16, 6), 5), 0).astype(np.uint8), np.where(m, tom(elipse(16, 16, 1.8, 6), 1), 0).astype(np.uint8))
        q.append(t)
    return q


def lua():
    """O eclipse: um disco escuro com a coroa acesa em volta; e a lua fina."""
    x, y = grade(48); r = np.hypot(x - 24, y - 24); a = np.arctan2(y - 24, x - 24); c = r - 2.4 * np.abs(np.sin(a * 7)) * (r > 15)
    e = por(tom(c < 21, 3), tom(c < 18.6, 4), tom(r < 16.6, 5), tom(r < 15, 1))
    return [e, luz((r < 20) & (np.hypot(x - 32, y - 20) > 17), claro=5)]


def sol():
    x, y = grade(48); r = np.hypot(x - 24, y - 24); a = np.arctan2(y - 24, x - 24); q = []
    for v in (0, 0.5):
        f = np.abs(((a / (2 * math.pi) * 12 + v) % 1) * 2 - 1); raios = (r < 13 + 10.5 * f ** 1.5) & (r > 13)
        q.append(por(tom(raios, 3), tom((r < 12 + 6 * f ** 1.5) & (r > 12), 4), tom(r < 14, 2), tom(r < 13, 4), tom(r < 10.5, 5)))
    return q


def engrenagem():
    x, y = grade(32); r = np.hypot(x - 16, y - 16); a = np.arctan2(y - 16, x - 16)
    m = (r < 11) | ((r < 15.4) & (np.cos(a * 8) > 0.1)); m &= r > 4
    return [por(solido(m), tom((r < 8.4) & (r > 7.2), 2))]


def ima():
    x, y = grade(32); r = np.hypot(x - 16, y - 18)
    m = ((r < 13) & (r > 6.4) & (y > 18)) | (((x > 3) & (x < 9.6) | (x > 22.4) & (x < 29)) & (y > 4) & (y <= 18))
    return [por(solido(m), tom(m & (y < 9), 5), tom(m & (y < 9) & (fundo(m) == 1), 1))]


def tranca():
    x, y = grade(32); r = np.hypot(x - 16, y - 12)
    arco = ((r < 8.6) & (r > 5) & (y < 12)) | ((y >= 12) & (y < 17) & (np.abs(np.abs(x - 16) - 6.8) < 1.8))
    return [por(solido(arco), solido(poligono([(4, 15), (28, 15), (28, 30), (4, 30)])), tom(disco(16, 21, 2.4) | poligono([(15, 21), (17, 21), (17.6, 27), (14.4, 27)]), 1))]


def espelho_():
    m = elipse(16, 13, 10, 12); d = elipse(16, 13, 7.6, 9.6)
    c = solido(poligono([(14, 23), (18, 23), (19, 31), (13, 31)]), claro=3)
    return [por(c, solido(m, claro=3), tom(d, 4), np.where(d, tom(linha([(10, 18), (20, 5)], 3) | linha([(15, 21), (23, 10)], 1.2), 5), 0).astype(np.uint8))]


def tambor():
    t = solido(poligono([(4, 10), (28, 10), (25, 28), (7, 28)]), claro=3)
    for a, b in (((5, 12), (12, 27)), ((12, 27), (18, 12)), ((18, 12), (24, 27))): t = por(t, tom(linha([a, b], 1.2), 4))
    return [por(t, solido(elipse(16, 10, 13, 5)), tom(elipse(16, 10, 9, 3), 5))]


def sino():
    m = poligono([(16, 3), (20, 5), (22, 14), (24, 22), (28, 26), (4, 26), (8, 22), (10, 14), (12, 5)])
    return [por(solido(m), tom(disco(16, 28, 2.6), 2), tom(linha([(12, 9), (10.5, 20)], 1.6), 5))]


def rede():
    x, y = grade(32); a = np.abs(((x + y) % 7) - 3.5); b = np.abs(((x - y) % 7) - 3.5); m = disco(16, 16, 15.4)
    return [por(tom(m & (np.minimum(a, b) < 0.9), 3), tom(m & (np.minimum(a, b) < 0.45), 5), tom(m & (fundo(m) <= 1), 2))]


def bigorna():
    m = poligono([(2, 6), (30, 6), (30, 12), (22, 15), (20, 21), (26, 26), (26, 30), (6, 30), (6, 26), (12, 21), (10, 15), (2, 10)])
    return [por(solido(m), tom(poligono([(4, 7), (28, 7), (28, 8.4), (4, 8.4)]), 5))]


def tesoura():
    q = []
    for abre in (26, 0):
        t = tela()
        for lado in (-1, 1):
            g = math.radians(abre * lado)
            def r(p): return [(16 + (px - 16) * math.cos(g) - (py - 22) * math.sin(g), 22 + (px - 16) * math.sin(g) + (py - 22) * math.cos(g)) for px, py in p]
            t = por(t, luz(poligono(r([(16 - lado * 0.6, 1), (16 + lado * 5.5, 8), (16 + lado * 4.5, 24), (16 - lado * 0.6, 24)])), claro=5, passo=2))
        q.append(por(t, solido(disco(16, 23, 3.4)), solido(disco(10, 28, 3.6) | disco(22, 28, 3.6)), tom(disco(10, 28, 1.4) | disco(22, 28, 1.4), 1)))
    return q


# ------------------------------------------------------------------ bichos de luz (asas abertas, voando para cima)
def ave(cabeca, corpo, pena, rabo, cristas=()):
    """(asas erguidas, asas abertas)"""
    q = []
    for v in (0, 1):
        t = tela(48)
        for lado in (-1, 1):
            for k in range(6):
                b = math.radians(-90 + lado * ((22 if v else 8) + k * (17 if v else 13))); d = pena - abs(k - 2) * 1.8
                p = [(24 + lado * 3 + r * math.cos(b), 26 + r * math.sin(b)) for r in (2, d * 0.62, d)]
                t = por(t, luz(linha(p, [3, 6, 1.6], 48), claro=4, passo=2))
        for k, (g, c) in enumerate(rabo):
            b = math.radians(90 + g); t = por(t, luz(linha([(24, 30), (24 + c * 0.6 * math.cos(b), 30 + c * 0.6 * math.sin(b)), (24 + c * math.cos(b), 30 + c * math.sin(b))], [4, 4.6, 0.8], 48), claro=4, passo=2))
        t = por(t, luz(elipse(24, 26, 4.6, 8.5, 48), claro=5), cabeca(t))
        for a, b in cristas: t = por(t, tom(linha([a, b], [2, 0.8], 48), 5))
        q.append(t)
    return q


def corvo(): return ave(lambda t: por(luz(disco(24, 14.5, 4.2, 48), claro=3), luz(poligono([(22, 11), (26, 11), (24, 4)], 48), claro=4), tom(disco(22.4, 13, 0.9, 48) | disco(25.6, 13, 0.9, 48), 5)), 0, 19, [(-14, 13), (0, 15), (14, 13)])
def fenix(): return ave(lambda t: por(luz(disco(24, 14.5, 4, 48), claro=5), luz(poligono([(22.4, 11.5), (25.6, 11.5), (24, 6)], 48), claro=4)), 0, 21, [(-30, 15), (-12, 17), (12, 17), (30, 15)], [((22, 12), (19, 5)), ((26, 12), (29, 5)), ((24, 11), (24, 2))])
def cisne(): return ave(lambda t: por(luz(linha([(24, 22), (21.5, 15), (24, 9)], [4, 3.2, 3], 48), claro=5, passo=1.4), luz(disco(24.2, 8, 3.2, 48), claro=5), tom(poligono([(23, 5.5), (25.6, 5.5), (24.4, 1)], 48), 2)), 0, 20, [(-10, 9), (10, 9)])


def galo():
    """O perfil do galo cantando: crista de três gomos, bico aberto para cima, barbela e o colar de penas."""
    pescoco = poligono([(11, 13), (20, 14), (20, 19), (23, 25), (25, 31), (3, 31), (6, 24), (9, 18)]); cabeca = disco(15.5, 11.5, 5.6)
    crista = disco(8.6, 8, 2.3) | disco(11.4, 3.8, 2.4) | disco(16.4, 2.8, 2.5) | poligono([(8, 9), (12, 5), (17, 4), (18, 8), (11, 12)]); cima = poligono([(19, 6.5), (29, 3), (21, 11)]); baixo = poligono([(20.5, 12), (27, 13), (19.5, 15.5)])
    colar = [tom(linha([(x, 22), (x - 1.5 + i, 30)], [0.8, 1.4]), 2) for i, x in enumerate((9, 13, 17, 21))]
    corpo = luz(pescoco | cabeca, claro=4, passo=2)
    return [por(luz(crista, claro=3, passo=2), corpo, *[np.where(pescoco & (fundo(pescoco) > 1), c, 0).astype(np.uint8) for c in colar], tom(disco(15, 10.5, 3.2), 5), luz(cima, claro=5, passo=1.4), luz(baixo, claro=5, passo=1.4),
                luz(elipse(20.2, 18.4, 2, 3.2), claro=3, passo=1.4), tom(disco(16.4, 10.2, 1.2), 1))]


def bola():
    """Uma bola de força: miolo aceso, casca de duas cores e línguas que mudam de lugar."""
    x, y = grade(32); d = np.hypot(x - 16, y - 16); a = np.arctan2(y - 16, x - 16); q = []
    for k in range(3):
        r = d + 0.7 * np.sin(a * 5 + k * 2.1) + 0.6 * np.sin(a * 3 - k * 2.1 + 1)
        m = r < 12.6; dentro = np.hypot(x - 14.4, y - 14) + 0.8 * np.sin(a * 4 + k * 1.6)
        q.append(por(tom(m, 1), tom(r < 11.4, 2), tom(r < 9.6, 3), tom(dentro < 7, 4), tom(dentro < 4.2, 5)))
    return q


# ------------------------------------------------------------------ o que brota, cai e voa
def pedra_grande():
    m = poligono([(6, 8), (13, 2), (23, 3), (30, 11), (29, 22), (21, 30), (9, 29), (2, 20)]); t = solido(m)
    return [por(t, tom(linha([(12, 5), (15, 12), (11, 18)], 1), 1), tom(linha([(21, 14), (25, 20), (21, 26)], 1), 1), tom(linha([(8, 10), (11, 6)], 1.6), 5))]


def pico():
    """Um pico que sai do chão: pedra, gelo ou cristal, em três tamanhos."""
    q = []
    for h in (0.4, 0.75, 1.0):
        t = tela()
        for x, l, a, inc in ((9, 6, 17, -3), (23, 6, 15, 3), (16, 8.5, 30, 0)):
            y = 32 - a * h; m = poligono([(x - l * 0.6, 32), (x - l * 0.42, y + a * h * 0.45), (x + inc, y), (x + l * 0.5, y + a * h * 0.4), (x + l * 0.62, 32)])
            lado = poligono([(x + inc, y), (x + l * 0.5, y + a * h * 0.4), (x + l * 0.62, 32), (x + 0.6, 32)])
            t = por(t, tom(m, 4), np.where(m, tom(lado, 3), 0).astype(np.uint8), tom(m & (fundo(m) == 1), 1), np.where(m, tom(linha([(x + inc * 0.7, y + 3), (x - l * 0.25, 30)], [0.6, 1.2]), 5), 0).astype(np.uint8))
        q.append(t)
    return q


def raiz():
    q = []
    for h in (0.4, 0.75, 1.0):
        t = tela()
        for x, a, c in ((8, 17, 4), (24, 19, -5), (16, 29, 3)):
            p = [(x + c * math.sin(f * 2.6) , 32 - a * h * f) for f in np.linspace(0, 1, 7)]; t = por(t, solido(linha(p, [6.4 - 5.4 * i / 6 for i in range(7)]), claro=4))
            for i in (2, 4): t = por(t, tom(linha([p[i], (p[i][0] + (3 if i == 2 else -3), p[i][1] - 2.4)], [1.6, 0.6]), 2))
        q.append(t)
    return q


def flor():
    """Um botão que abre."""
    q = [luz(poligono([(16, 6), (21, 14), (19, 24), (13, 24), (11, 14)]), claro=4)]
    for r, n in ((9, 6), (14.5, 8)):
        t = tela()
        for k in range(n): b = k * 2 * math.pi / n; t = por(t, luz(elipse(16 + r * 0.6 * math.cos(b), 16 + r * 0.6 * math.sin(b), r * 0.36, r * 0.36), claro=4, passo=2))
        q.append(por(t, luz(disco(16, 16, r * 0.34), claro=5, passo=2)))
    return q


def tronco():
    m = poligono([(9, 3), (23, 3), (23, 31), (9, 31)]); t = solido(m, claro=3)
    for x, a, b in ((12, 8, 20), (15.5, 12, 29), (19, 6, 16), (20.5, 19, 28)): t = por(t, tom(linha([(x, a), (x + 0.6, b)], 1), 1))
    return [por(t, solido(elipse(16, 4, 7, 3)), tom(elipse(16, 4, 4, 1.6), 5), tom(elipse(16, 4, 1.6, 0.7), 2), luz(poligono([(23, 14), (29, 10), (27, 17)]), claro=4))]


def onda():
    """A crista de uma onda, em três balanços."""
    q = []
    for v in (0, 1, 2):
        x, y = grade(32); topo = 8 + 1.6 * np.sin(x / 32 * 2 * math.pi + v * 2.1); corpo = y > topo
        t = np.where(corpo, np.clip(4 - ((y - topo) / 7).astype(int), 2, 4), 0).astype(np.uint8)
        t[corpo & (y - topo < 3 + 1.5 * np.sin(x * 1.1 + v * 2))] = 5; t[(y - topo > -1) & (y - topo < 0)] = 1
        for k in range(3): t = por(t, tom((np.abs(y - topo - 9 - k * 6 - 1.5 * np.sin(x * 0.5 + k * 2 + v * 2)) < 0.8) & corpo, 5 if k == 0 else 4))
        for k in range(4): t = por(t, luz(disco(4 + k * 8 + v * 1.5, 5 - (k + v) % 2 * 2, 2.4), claro=5, passo=1))
        q.append(t)
    return q


def coluna():
    """Um pedaço de coluna (fogo, água, vento ou luz) que emenda em cima e embaixo."""
    q = []; x, y = grade(32)
    for v in range(4):
        f = (y / 32 + v / 4) * 2 * math.pi; meia = 11 + 1.8 * np.sin(f) + 1.2 * np.sin(2 * f + x * 0); d = np.abs(x - 16 - 1.6 * np.sin(f + 1))
        t = np.where(d < meia, 2, 0).astype(np.uint8); t[d < meia - 1.6] = 3; t[d < meia - 4.4 - np.sin(3 * f + x)] = 4; t[d < meia - 7.4 - 1.4 * np.sin(2 * f - x)] = 5
        q.append(t)
    return q


def labareda():
    q = []
    for v in range(4):
        s = math.sin(v * math.pi / 2); c = math.cos(v * math.pi / 2)
        m = poligono([(6, 31), (3.5, 22), (7 + s, 14), (9, 18), (11 + c, 8), (15 + 2 * s, 2), (18, 11), (21 + s, 7 + 2 * c), (22, 15), (26 - s, 13 + c), (28.5, 22), (25, 31)])
        d = poligono([(10, 31), (9, 24), (13 + s, 17), (16 + c, 11), (19, 19), (22, 24), (21, 31)]); e = poligono([(13, 31), (13, 26), (16, 20 + s), (19, 26), (18.5, 31)])
        t = tom(m, 3); t[m & (fundo(np.pad(m, ((0, 6), (0, 0)), constant_values=True)[:38, :])[:32, :] == 1)] = 2
        q.append(por(t, tom(d, 4), tom(e, 5)))
    return q


def redemoinho():
    """Um giro visto de cima."""
    q = []; x, y = grade(48); r = np.hypot(x - 24, y - 24); a = np.arctan2(y - 24, x - 24)
    for v in range(4):
        f = ((a + r * 0.17 - v * math.pi / 6) / (2 * math.pi) * 3) % 1; m = (r < 23) & (r > 4.5) & (f < 0.5 * (1 - r / 34))
        t = tom(m, 3); t[m & (f < 0.3 * (1 - r / 34))] = 4; t[m & (f < 0.13)] = 5; t[m & (r > 20)] = 2
        q.append(t)
    return q


def raio():
    """Um pedaço de raio, em quatro tortos diferentes: entra e sai pelo meio."""
    q = []
    for p in (((8, 0), (4, 5), (11, 9), (8, 16)), ((8, 0), (12, 4), (5, 10), (8, 16)), ((8, 0), (5, 3), (10, 7), (6, 12), (8, 16)), ((8, 0), (11, 6), (7, 8), (10, 13), (8, 16))):
        q.append(por(tom(linha(p, 4.4, 16), 2), tom(linha(p, 3, 16), 3), tom(linha(p, 1.4, 16), 5)))
    return q


def cipo():
    t = tela(16); x, y = grade(16); c = 8 + 1.6 * np.sin(y / 16 * 2 * math.pi); m = np.abs(x - c) < 2
    t = por(tom(np.abs(x - c) < 2.6, 1), tom(m, 3), tom(np.abs(x - c + 0.8) < 0.7, 4))
    return [por(t, luz(poligono([(9.5, 6), (15, 2), (14.5, 7)], 16), claro=4, passo=1), luz(poligono([(6.5, 14), (1, 10), (2, 15)], 16), claro=4, passo=1))]


def corrente():
    x, y = grade(16); r = np.hypot((x - 8) / 4.2, (y - 5.2) / 5.6); m = (r < 1) & (r > 0.5)
    return [por(tom((np.abs(x - 8) < 1.5) & (y > 8), 2), tom((np.abs(x - 7.6) < 0.7) & (y > 8), 4), solido(m))]


def fio(): t = tela(16); t[:, 7] = 3; t[:, 8] = 5; return [t]


def jato():
    q = []; x, y = grade(16)
    for v in range(2):
        d = np.abs(x - 8 - 0.8 * np.sin((y / 16 + v / 2) * 2 * math.pi)); q.append(por(tom(d < 5.4, 2), tom(d < 4.2, 3), tom(d < 2.8 + np.sin((y / 16 + v / 2) * 4 * math.pi), 4), tom(d < 1.4, 5)))
    return q


def placa():
    """Uma escama do escudo."""
    m = poligono([(16, 1), (28, 6), (28, 18), (16, 31), (4, 18), (4, 6)]); d = fundo(m); t = tom(m, 2); t[d >= 2] = 3; t[d == 1] = 5; t[d == 4] = 4
    return [por(t, tom(np.where(m, linha([(8, 8), (15, 5)], 1.6), False), 5))]


def ninho():
    t = tela(); rn = sorte(3)
    for _ in range(26): a, b = rn.uniform(3, 12), rn.uniform(18, 28); t = por(t, tom(linha([(a, b), (a + rn.uniform(10, 17), b + rn.uniform(-4, 4))], 1.5), int(rn.integers(1, 5))))
    return [por(solido(elipse(16, 23, 14, 7), claro=3), np.where(elipse(16, 23, 14.6, 7.6), t, 0).astype(np.uint8), tom(elipse(16, 19, 9, 3), 1))]


def concha():
    m = poligono([(16, 29), (4, 17), (4, 10), (9, 4), (16, 2), (23, 4), (28, 10), (28, 17)]); t = solido(m)
    for x in (6, 11, 16, 21, 26): t = por(t, np.where(m, tom(linha([(16, 28), (x, 4)], 1), 1), 0).astype(np.uint8))
    return [t]


def caco():
    """Um caco de louça, com a emenda de ouro no meio."""
    m = poligono([(5, 9), (17, 2), (27, 12), (23, 27), (9, 29)]); t = solido(m)
    return [por(t, tom(linha([(6, 12), (14, 15), (18, 11), (25, 20)], 2.2), 2), tom(linha([(6, 12), (14, 15), (18, 11), (25, 20)], 1), 5))]


def bolha():
    m = disco(16, 16, 13); d = fundo(m); t = tela(); t[d == 1] = 3; t[d == 2] = 4
    return [por(t, tom(linha([(9, 13), (12, 8), (17, 6)], [1.6, 2.6, 1.6]), 5), tom(linha([(20, 25), (24, 21)], 1.6), 4)), por(tela(), *[tom(linha([(16 + 9 * math.cos(k), 16 + 9 * math.sin(k)), (16 + 14 * math.cos(k), 16 + 14 * math.sin(k))], 1.8), 5) for k in np.arange(0, 6.2, 0.785)])]


# ------------------------------------------------------------------ miúdos
MIUDOS = {
    "brasa": ["""
        ...33...
        ..3443..
        .344543.
        .345543.
        .345543.
        .334433.
        ..2332..
        ...22...""", """
        ........
        ...3....
        ..343...
        ..3543..
        ..3453..
        ...33...
        ...2....
        ........"""],
    "gota": ["""
        ...4....
        ...44...
        ..3453..
        ..3443..
        .334433.
        .345433.
        .233332.
        ..2222.."""],
    "folha": ["""
        .......4
        ....3344
        ..334543
        .3345433
        .3454332
        .345332.
        .25332..
        2.22...."""],
    "petala": ["""
        ........
        ..344...
        .34554..
        .345544.
        .334543.
        ..33433.
        ...2332.
        ....22.."""],
    "espinho": ["""
        ...4....
        ...5....
        ..45....
        ..453...
        ..453...
        .34532..
        .34532..
        .23321.."""],
    "polen": ["""
        ........
        ..2432..
        .245542.
        .355453.
        .345543.
        .245542.
        ..2332..
        ........""", """
        ........
        ........
        ...34...
        ..3553..
        ..3543..
        ...33...
        ........
        ........"""],
    "pedra": ["""
        ........
        ..1111..
        .134431.
        13543321
        13433321
        12333221
        .122221.
        ..1111..""", """
        ........
        ........
        ..111...
        .13431..
        .134331.
        .123321.
        ..1111..
        ........"""],
    "areia": ["""
        ........
        ...4....
        ..343...
        ...3..4.
        .4...3..
        .33.....
        ....43..
        ........"""],
    "cristal": ["""
        ...5....
        ..454...
        ..4543..
        .34543..
        .345432.
        .334332.
        ..3322..
        ...22..."""],
    "risco": ["""
        ...4....
        ...5....
        ...5....
        ...55...
        ...55...
        ...54...
        ...44...
        ....3..."""],
    "pena": ["""
        ......44
        ....3455
        ..334543
        .3345433
        .345433.
        .35433..
        .333....
        2......."""],
    "faisca": ["""
        ....5...
        ...55...
        ..455...
        .455554.
        ...554..
        ...55...
        ..45....
        ..4.....""", """
        ...4....
        ...5....
        .4.5.4..
        ..555...
        4555554.
        ..555...
        .4.5.4..
        ...4...."""],
    "floco": ["""
        ...5....
        .4.5.4..
        ..454...
        5545455.
        ..454...
        .4.5.4..
        ...5....
        ........""", """
        ........
        ...4....
        ...5....
        .45554..
        ...5....
        ...4....
        ........
        ........"""],
    "nota": ["""
        ...5555.
        ...5555.
        ...5..5.
        ...5..5.
        ...5..5.
        .444.444
        .444.444
        ........""", """
        ...55...
        ...545..
        ...5.55.
        ...5..5.
        ...5....
        .4444...
        .4444...
        ........"""],
    "estrelinha": ["""
        ...4....
        ...5....
        ..454...
        4555554.
        .45554..
        .45.54..
        4.....4.
        ........"""],
    "coracao": ["""
        .33..33.
        34533443
        35544443
        34444443
        .344443.
        ..3443..
        ...33...
        ........"""],
    "seta": ["""
        ...55...
        ..5445..
        .544445.
        54444445
        ..3443..
        ..3443..
        ..3333..
        ..2222.."""],
    "barro": ["""
        ........
        ..3443..
        .344332.
        .3433332
        23333322
        .2333322
        ..2222..
        ........"""],
    "rebite": ["""
        ........
        ..1111..
        .134431.
        .145431.
        .134321.
        .123221.
        ..1111..
        ........"""],
    "confete": ["""
        ........
        ..444...
        ..4554..
        ..3444..
        ...333..
        ........
        ........
        ........"""],
    "caquinho": ["""
        ........
        ..144...
        .14455..
        .13552..
        ..1521..
        ...21...
        ........
        ........"""],
    "sombrinha": ["""
        ..3.....
        ..33....
        .3443...
        .34443..
        .234432.
        ..23322.
        ...222..
        ........"""],
}


def fumaca():
    q = []; rn = sorte(11)
    bolas = [(rn.uniform(5, 11), rn.uniform(5, 11), rn.uniform(2.6, 4.6)) for _ in range(7)]
    for k, r in enumerate((0.75, 1.0, 1.05, 0.95)):
        m = np.zeros((16, 16), bool)
        for x, y, b in bolas: m |= disco(8 + (x - 8) * (0.8 + k * 0.22), 8 + (y - 8) * (0.8 + k * 0.22), b * r, 16)
        for x, y, b in bolas[:k * 2]: m &= ~disco(8 + (x - 8) * 1.3, 8 + (y - 8) * 1.3, b * 0.28 * k, 16)
        q.append(solido(m))
    return q


# nome → função que devolve os quadros (listas de tons 0 a 5)
GRANDES = {f.__name__.rstrip("_"): f for f in (corte, garra, estrela, anel, aro, circulo, racha, clarao, bico, espora, pata, asa, pluma, bola, cauda, punho, palma, pinca, mandibula, lanca, martelo, bastao, carta, vela, porta,
           olho, lua, sol, engrenagem, ima, tranca, espelho_, tambor, sino, rede, bigorna, tesoura, corvo, fenix, cisne, galo, pedra_grande, pico, raiz, flor, tronco, onda, coluna, labareda, redemoinho, raio,
           cipo, corrente, fio, jato, placa, ninho, concha, caco, bolha, fumaca)}
_feitos = {}


def quadros(nome):
    if nome not in _feitos: _feitos[nome] = [letras(t) for t in MIUDOS[nome]] if nome in MIUDOS else GRANDES[nome]()
    return _feitos[nome]


def previa(arquivo, colunas=16, k=4):
    """Todos os desenhos numa folha, cada um numa paleta que combina."""
    todos = [(n, i, q) for n in list(GRANDES) + list(MIUDOS) for i, q in enumerate(quadros(n))]
    lado = 48 * k // 2; linhas = -(-len(todos) // colunas); folha = Image.new("RGBA", (colunas * lado, linhas * (lado + 12)), (70, 96, 70, 255)); d = ImageDraw.Draw(folha); p = list(PALETAS)
    for j, (n, i, q) in enumerate(todos):
        cor = p[(list(GRANDES) + list(MIUDOS)).index(n) % len(p)]
        im = pintar(q, paleta(cor)); e = max(1, (lado - 6) // q.shape[0]); im = im.resize((q.shape[1] * e, q.shape[0] * e), Image.NEAREST)
        x, y = j % colunas * lado, j // colunas * (lado + 12); folha.alpha_composite(im, (x + 3, y + 2)); d.text((x + 3, y + lado), f"{n}{i}", fill="white")
    folha.convert("RGB").save(arquivo)


if __name__ == "__main__":
    import sys
    previa(sys.argv[1])
