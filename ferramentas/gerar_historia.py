"""As folhas da história do galo que não cantou (cartão "cordel"; textos em idiomas/historia.json).

Nove folhas, uma por Mestre, e a do final. Cada terra jura que foi lá que o galo não cantou, e cada folha é feita na arte de um
povo, com o material que combina com o Mestre que a conta:

    braseiro   barro pintado de preto, Grécia antiga       ventania   pano costurado, Abomé (Benim)
    mare       gravura em madeira colorida, Japão antigo   faisca     papel vermelho recortado, China
    verdejar   pintura em papiro, Egito antigo             terreiro   xilogravura, Brasil
    cascalho   desenho riscado no chão, Nasca (Peru)       granizo    risco em marfim, povos do Ártico
    penumbra   teatro de sombras, Java (Indonésia)         final      a roda dos galos, cada um na arte da sua terra

Nada escrito, nenhum símbolo sagrado, nenhuma obra copiada: os desenhos são todos daqui. Cada um é feito em tamanho grande e
reduzido duas vezes: 234×150 para a fogueira e 156×100 para o Galetário (livro_nome.png).

Uso: python3 ferramentas/gerar_historia.py [nome …] [--ver FOLHA.png]
"""
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SAIDA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/historia"
L, A = 234, 150
S = 6          # quantos pontos do desenho grande viram um da fogueira
LIVRO = 9      # e um do livro


def cor(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mistura(a, b, t):
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def bezier(*p, n=24):
    out = []
    for i in range(n + 1):
        t, q = i / n, list(p)
        while len(q) > 1:
            q = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t) for a, b in zip(q, q[1:])]
        out.append(q[0])
    return out


def _trecho(p, n):
    """Curva que passa por todos os pontos (Catmull-Rom), sem quina."""
    if len(p) < 3:
        return list(p)
    q = [(2 * p[0][0] - p[1][0], 2 * p[0][1] - p[1][1])] + list(p) + [(2 * p[-1][0] - p[-2][0], 2 * p[-1][1] - p[-2][1])]
    out = []
    for a, b, c, d in zip(q, q[1:], q[2:], q[3:]):
        for i in range(n):
            t = i / n
            out.append(tuple(0.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3) for k in (0, 1)))
    return out + [p[-1]]


def curva(pontos, fecha=False, n=10):
    """Linha macia pelos pontos; um ponto com terceiro valor (x, y, 1) é uma quina."""
    p = [tuple(q) for q in pontos]
    if fecha:
        quinas = [i for i, q in enumerate(p) if len(q) > 2]
        if quinas:
            p = p[quinas[0]:] + p[:quinas[0]] + [p[quinas[0]]]
        else:  # sem quina nenhuma: dá uma volta a mais e fica com o meio
            v = _trecho([q[:2] for q in p[-3:] + p + p[:4]], n)
            return v[3 * n:-(3 * n)]
    out, de = [], 0
    for i in range(1, len(p)):
        if len(p[i]) > 2 or i == len(p) - 1:
            out += _trecho([q[:2] for q in p[de:i + 1]], n)
            de = i
    return out


def girar(pontos, cx, cy, graus, e=1.0, ex=None):
    a = math.radians(graus)
    c, s, ex = math.cos(a), math.sin(a), e if ex is None else ex
    return [(cx + (q[0] * c * ex - q[1] * s * e), cy + (q[0] * s * ex + q[1] * c * e)) + tuple(q[2:]) for q in pontos]


class Chapa:
    """O desenho grande. As medidas são sempre em pontos da fogueira (234×150)."""

    def __init__(self, fundo, semente=1):
        self.im = Image.new("RGB", (L * S, A * S), fundo)
        self.d = ImageDraw.Draw(self.im)
        self.r = random.Random(semente)
        self.n = np.random.default_rng(semente)

    # ---- tinta
    def forma(self, pontos, tinta, macia=True):
        self.d.polygon([(x * S, y * S) for x, y, *_ in (curva(pontos, True) if macia else pontos)], fill=tinta)

    def poli(self, pontos, tinta):
        self.forma(pontos, tinta, False)

    def bola(self, x, y, rx, ry=None, tinta=(0, 0, 0)):
        ry = rx if ry is None else ry
        self.d.ellipse(((x - rx) * S, (y - ry) * S, (x + rx) * S, (y + ry) * S), fill=tinta)

    def ret(self, x0, y0, x1, y1, tinta):
        self.d.rectangle((x0 * S, y0 * S, x1 * S - 1, y1 * S - 1), fill=tinta)

    def traco(self, pontos, g0, tinta, g1=None, macio=True, barriga=0.0):
        """Risco de grossura g0 → g1 (barriga engorda o meio)."""
        p = curva(pontos) if macio else [tuple(q[:2]) for q in pontos]
        g1 = g0 if g1 is None else g1
        soma = [0.0]
        for a, b in zip(p, p[1:]):
            soma.append(soma[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
        total = max(soma[-1], 1e-6)
        for i, (a, b) in enumerate(zip(p, p[1:])):
            passos = max(1, int((soma[i + 1] - soma[i]) * S / 1.5))
            for k in range(passos + 1):
                t = k / passos
                u = (soma[i] + (soma[i + 1] - soma[i]) * t) / total
                r = (g0 + (g1 - g0) * u + barriga * math.sin(math.pi * u)) * S / 2
                x, y = (a[0] + (b[0] - a[0]) * t) * S, (a[1] + (b[1] - a[1]) * t) * S
                self.d.ellipse((x - r, y - r, x + r, y + r), fill=tinta)

    def pluma(self, q, larg, tinta, fio=None, nervo=True, fina=0.9):
        """Pena comprida por uma curva de Bézier: nasce estreita, engorda e acaba redonda. fio = a cor que a separa das vizinhas."""
        p = bezier(*q, n=30)
        for g, cor_ in ((1.1, fio), (0, tinta)):
            if cor_ is not None:
                self.traco(p, fina * 2 + g, cor_, fina * 2.2 + g, macio=False, barriga=larg - fina * 2)
        if nervo and fio is not None:
            self.traco(p[3:-3], 0.5, fio, 0.4, macio=False)

    def contorno(self, pontos, g, tinta, macio=True):
        p = curva(pontos, True) if macio else list(pontos)
        self.traco(p + [p[0]], g, tinta, macio=False)

    # ---- máscaras e texturas
    def mascara(self, pontos, macia=True):
        m = Image.new("1", self.im.size)
        ImageDraw.Draw(m).polygon([(x * S, y * S) for x, y, *_ in (curva(pontos, True) if macia else pontos)], fill=1)
        return np.array(m)

    def grade(self):
        y, x = np.mgrid[0:A * S, 0:L * S].astype(np.float32) / S
        return x, y

    def mudar(self, f):
        """f(pixels em 0–255, x, y) → pixels."""
        x, y = self.grade()
        p = f(np.asarray(self.im, dtype=np.float32), x, y)
        self.im.paste(Image.fromarray(np.clip(p, 0, 255).astype(np.uint8)))

    def colar(self, outra, m):
        self.im.paste(outra.im, (0, 0), Image.fromarray((m * 255).astype(np.uint8)))

    def ruido(self, celula, semente=0):
        """Manchas macias de −1 a 1, com este tamanho em pontos."""
        r = np.random.default_rng(self.r.randrange(1 << 30) + semente)
        b = Image.fromarray((r.random((int(A / celula) + 3, int(L / celula) + 3)) * 255).astype(np.uint8))
        return np.asarray(b.resize(self.im.size, Image.BICUBIC), dtype=np.float32) / 127.5 - 1

    # ---- fim
    def salvar(self, nome, cores=40):
        SAIDA.mkdir(parents=True, exist_ok=True)
        prontas = []
        for passo, prefixo in ((S, ""), (LIVRO, "livro_")):
            q = np.asarray(self.im, dtype=np.float32).reshape(A * S // passo, passo, L * S // passo, passo, 3).mean(axis=(1, 3))
            im = Image.fromarray(np.clip(q, 0, 255).astype(np.uint8)).filter(ImageFilter.UnsharpMask(0.8, 45, 0))
            im = im.quantize(cores, Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGBA")
            im.save(SAIDA / f"{prefixo}{nome}.png", optimize=True)
            prontas.append(im)
        return prontas


FOLHAS = {}


def folha(f):
    FOLHAS[f.__name__] = f
    return f


# ---------------------------------------------------------------------------------------------- Grécia: o forno do oleiro

@folha
def braseiro():
    """Figuras pretas no barro, com risco de estilete e um pouco de vermelho e branco: o galo dorme na telha, ao calor do forno."""
    BARRO, PRETO, VINHO, BRANCO = cor("#D0702F"), cor("#1C1412"), cor("#8E2A22"), cor("#EBD9B4")
    c = Chapa(BARRO, 3)
    fio = lambda p, g=0.55, macio=True: c.traco(p, g, BARRO, macio=macio)
    CHAO = 122
    # a barra de cima: línguas pretas e vermelhas
    c.ret(0, 0, L, 3, PRETO)
    for i in range(27):
        x = i * 9 - 3
        c.forma([(x, 3.6, 1), (x + 7.4, 3.6, 1), (x + 7.4, 10), (x + 3.7, 14.4), (x, 10)], VINHO if i % 2 else PRETO)
    c.ret(0, 16.2, L, 17.4, PRETO)
    # a barra de baixo: chão e raios
    c.ret(0, CHAO, L, CHAO + 2.2, PRETO)
    c.ret(0, CHAO + 3.4, L, CHAO + 4.2, PRETO)
    for i in range(22):
        x = i * 11 - 4
        c.poli([(x, A), (x + 5.5, CHAO + 6.5), (x + 11, A)], PRETO)

    # ------------------------------------------------ o forno: uma colmeia de barro com a boca acesa
    c.forma([(14, CHAO, 1), (14, 92), (22, 68), (38, 55), (47, 53), (56, 55), (72, 68), (80, 92), (80, CHAO, 1)], PRETO)
    c.forma([(40, 55, 1), (41, 47, 1), (54, 47, 1), (55, 55, 1)], PRETO)
    for y, k in ((66, 0.0), (77, 0.5), (88, 0.0), (99, 0.5), (110, 0.0)):   # fiadas de barro
        larg = 33 * math.sqrt(max(0.0, 1 - ((CHAO - 4 - y) / 66) ** 2))
        fio([(47 - larg + 2, y + 2), (47, y + 0.2), (47 + larg - 2, y + 2)], 0.5)
        for j in range(-4, 5):
            x = 47 + (j + k) * 10
            if abs(x - 47) < larg - 3:
                fio([(x, y + 1.4), (x, y + 10)], 0.5)
    # a boca, com três camadas de fogo
    c.forma([(33, CHAO, 1), (33, 106), (40, 97), (47, 95), (54, 97), (61, 106), (61, CHAO, 1)], BARRO)
    c.forma([(35, CHAO, 1), (35, 107), (41, 99), (47, 97), (53, 99), (59, 107), (59, CHAO, 1)], VINHO)
    for x, h, t in ((40, 14, BARRO), (47, 20, BARRO), (54, 13, BARRO), (43.5, 10, BRANCO), (50.5, 9, BRANCO), (47, 12, BRANCO)):
        c.forma([(x - 3.2, CHAO, 1), (x - 3.4, CHAO - h * 0.4), (x + 0.6, CHAO - h, 1), (x + 3.2, CHAO - h * 0.35), (x + 2.8, CHAO, 1)], t)
    # fogo que sai por cima, e a fumaça em caracol
    for x, h, inc, t in ((44, 13, -2, VINHO), (51, 15, 3, VINHO), (47.5, 19, 1, VINHO)):
        c.forma([(x - 3, 47.5, 1), (x - 3.4 + inc * 0.3, 47 - h * 0.45), (x + inc, 47 - h, 1), (x + 3.2 + inc * 0.4, 47 - h * 0.4), (x + 3, 47.5, 1)], t)
    fio([(47.5, 46), (47.2, 40), (48.6, 33)], 0.5)
    # lenha
    for x, y in ((18, 118.6), (24, 118.6), (21, 113.4)):
        c.bola(x - 8, y, 3.2, tinta=PRETO)
        c.bola(x - 8, y, 2.1, tinta=BARRO)
        c.bola(x - 8, y, 1.4, tinta=PRETO)

    # ------------------------------------------------ o oleiro, agachado, com a vara na boca do forno
    c.forma([(94, CHAO, 1), (95, 113), (104, 108), (113, 111), (113, 116), (106, 116), (101, CHAO, 1)], PRETO)                   # perna da frente
    c.forma([(104, CHAO, 1), (108, 118), (116, 112), (119, 104), (113, 101), (108, 106), (103, 113)], PRETO)
    c.poli([(90.5, CHAO), (91, CHAO - 2.2), (101.5, CHAO - 2.8), (101.5, CHAO)], PRETO)                                              # pés
    c.poli([(102, CHAO), (103, CHAO - 2.4), (112, CHAO - 2.8), (112.5, CHAO)], PRETO)
    c.forma([(108, 109), (105, 98), (103, 87), (107, 80), (115, 80), (120, 88), (121, 100), (119, 109)], VINHO)                  # roupa curta
    c.contorno([(108, 109), (105, 98), (103, 87), (107, 80), (115, 80), (120, 88), (121, 100), (119, 109)], 0.6, PRETO)
    for k in range(4):
        c.traco([(107.6 + k * 3.4, 84 + k * 0.6), (108 + k * 3.3, 96), (109 + k * 3, 108)], 0.5, PRETO)
    c.traco([(108, 85), (98, 92), (88, 96)], 3.9, PRETO, 2.7)                                                                        # braço
    c.traco([(55, 113), (90, 94.5), (99, 88.5)], 2.3, BARRO)                                                                         # vara
    c.traco([(55, 113), (90, 94.5), (99, 88.5)], 1.2, PRETO)
    c.traco([(108, 85), (98, 92), (88, 96)], 3.9, PRETO, 2.7)
    c.forma([(103.5, 79), (101, 73), (102, 66), (108, 63), (114, 65.5), (116, 72), (112, 79), (108, 82)], PRETO)                 # cabeça
    c.forma([(101.6, 71.4, 1), (99, 74.6, 1), (101.8, 75.6), (101, 80), (104, 84, 1), (108, 80, 1), (106, 74)], PRETO)           # nariz e barba
    fio([(103, 70.8), (104.8, 69.6), (106.6, 70.8), (104.8, 71.8), (103, 70.8)], 0.5)                                             # olho
    fio([(107.6, 77.5), (109.6, 73.4), (108.6, 67.6), (103, 66.6)], 0.5)
    c.traco([(102.4, 67.4), (108, 65.4), (115.4, 69)], 1.5, VINHO)                                                                   # fita no cabelo
    for q in ((112, 72), (113.4, 76), (110, 79)):
        fio([(q[0] - 1.6, q[1]), (q[0] + 1.4, q[1] + 0.6)], 0.45)

    # ------------------------------------------------ a coberta: duas colunas, jarros embaixo, telha em cima
    for x in (143, 219):
        c.poli([(x - 4.2, CHAO), (x - 3.4, 93), (x + 3.4, 93), (x + 4.2, CHAO)], PRETO)
        c.poli([(x - 3.4, 93), (x - 7, 88.4), (x + 7, 88.4), (x + 3.4, 93)], PRETO)
        for k in (-1.7, 0, 1.7):
            fio([(x + k * 1.15, CHAO - 1), (x + k, 94)], 0.5)
    c.ret(133, 84, 229, 88.4, PRETO)
    for i in range(12):                                                                                                                # telhas de ponta redonda
        x = 133 + i * 8
        c.forma([(x + 0.3, 78, 1), (x + 7.7, 78, 1), (x + 7.7, 84), (x + 4, 87), (x + 0.3, 84)], PRETO if i % 2 else VINHO)
        fio([(x, 78), (x, 85)], 0.5)
    c.ret(133, 75.6, 229, 78.6, PRETO)
    # jarros de duas alças
    for x, e, faixa in ((163, 1.0, VINHO), (184, 1.18, BRANCO), (204, 0.9, VINHO)):
        y = CHAO
        j = lambda a, b: (x + a * e, y - b * e)
        for lado in (-1, 1):
            c.traco([j(3.0 * lado, 25), j(7.0 * lado, 25), j(6.6 * lado, 19)], 1.3 * e, PRETO)
        c.forma([j(-3, 0) + (1,), j(-1.8, 2) + (1,), j(-6.6, 11), j(-6.8, 17), j(-2.6, 22) + (1,), j(-2.6, 26) + (1,), j(-4, 28) + (1,), j(4, 28) + (1,), j(2.6, 26) + (1,), j(2.6, 22) + (1,), j(6.8, 17), j(6.6, 11), j(1.8, 2) + (1,), j(3, 0) + (1,)], PRETO)
        c.traco([j(-6.2, 14), j(0, 13.4), j(6.2, 14)], 2.4 * e, faixa)
        fio([j(-6.4, 17.4), j(0, 16.8), j(6.4, 17.4)], 0.5)
        fio([j(-5, 9), j(0, 8.4), j(5, 9)], 0.5)

    # ------------------------------------------------ o galo: sentado na telha, de olho fechado
    # cauda em foice: cada pena com um fio de barro em volta
    for q in (((203, 66), (214, 60), (224, 62), (226, 74)), ((202, 63), (214, 46), (232, 50), (231, 68)), ((201, 61), (208, 32), (231, 32), (231, 55)),
              ((199, 60), (199, 26), (220, 18), (227, 36)), ((197, 60), (188, 34), (199, 19), (214, 23))):
        c.pluma(q, 6.6, PRETO, BARRO)
    c.forma([(158, 75.8, 1), (155, 66), (158, 55), (165, 49), (176, 50), (188, 55), (200, 56), (207, 61), (205, 70), (197, 75.8, 1)], PRETO)   # corpo
    c.forma([(158, 68), (152, 60), (150, 49), (153, 41), (160, 39), (167, 43), (172, 52), (172, 62), (166, 70)], PRETO)                          # pescoço
    c.forma([(147.5, 51), (146, 44), (149, 38), (156, 36), (161, 40), (160, 48), (154, 52)], PRETO)                                                 # cabeça baixa
    c.forma([(147.4, 44, 1), (140.4, 50.4, 1), (143.4, 51), (148.6, 51, 1)], PRETO)                                                                   # bico no peito
    c.forma([(147, 40, 1), (145.4, 34), (148.4, 34.8, 1), (149, 30), (152.6, 33.4, 1), (155, 29.4), (157.4, 34, 1), (161.4, 32.4), (161, 39, 1), (155, 37)], VINHO)   # crista
    c.forma([(146.6, 51, 1), (145, 57), (148.6, 60), (151.4, 56), (150.6, 51, 1)], VINHO)                                                           # barbela
    fio([(150, 45.6), (152.4, 47), (155, 45.4)], 0.7)                                                                                                     # olho fechado
    for k in range(6):                                                                                                                                     # penas do pescoço
        fio([(152.4 + k * 3.1, 53 + k * 1.2 + abs(k - 2.5) * 0.4), (153.4 + k * 3.0, 60 + k), (152 + k * 3.4, 66.6 + k * 0.7)], 0.5)
    # asa: ombro vermelho, uma fieira de pontos brancos e penas compridas
    c.forma([(170, 58), (177, 54), (187, 57), (190, 63), (184, 69), (174, 68)], VINHO)
    c.traco([(188, 56.6), (191.4, 62.6), (186.4, 70)], 0.6, BARRO)
    for t in range(6):
        a = -1.2 + t * 0.46
        c.bola(187.2 + math.cos(a) * 6.4, 63.4 + math.sin(a) * 7.2, 0.75, tinta=BRANCO)
    for k in range(5):
        fio([(195.4 - k * 0.9, 59.6 + k * 2.7), (201 - k, 60.4 + k * 2.8), (206 - k * 1.6, 62 + k * 2.6)], 0.5)
    c.traco([(199.6, 57), (203.4, 62), (202, 69)], 1.8, VINHO)
    # barro usado: a borda escurece e o esmalte tem falhas miúdas
    m1, m2 = c.ruido(26), c.ruido(1.1)
    c.mudar(lambda p, x, y: p * (1 - 0.16 * ((x - L / 2) / (L / 2)) ** 2 + 0.05 * m1 + 0.035 * m2)[..., None])
    return c.salvar("braseiro")


# ---------------------------------------------------------------------------------------------- Japão: o barco na onda

@folha
def mare():
    """Gravura de muitas chapas: céu que se apaga de azul, onda em faixas, espuma, e o sol esperando embaixo d'água."""
    PAPEL, INDIGO, AZUL, CLARO, AGUA = cor("#EFE3C6"), cor("#1C2F55"), cor("#2F5B8C"), cor("#7FA9BE"), cor("#C3D6CE")
    VERMELHO, ROSA, PALHA, MADEIRA, PRETO = cor("#CC4631"), cor("#DE8B6A"), cor("#DDB768"), cor("#A9743F"), cor("#23222A")
    c = Chapa(PAPEL, 5)
    MAR = 70

    def ceu(p, x, y):                                                                  # a tinta azul é passada à mão: forte em cima, some no papel
        t = np.clip(y / 46, 0, 1)[..., None] ** 0.8
        q = np.array(INDIGO, np.float32) * (1 - t) + np.array(PAPEL, np.float32) * t
        r = np.clip((y - 40) / 30, 0, 1)[..., None] * 0.45
        return np.where((y < MAR)[..., None], q * (1 - r) + np.array(ROSA, np.float32) * r * 0.6 + np.array(PAPEL, np.float32) * r * 0.4, p)
    c.mudar(ceu)
    # nuvens em tiras compridas
    for x, y, l in ((26, 37, 46), (52, 41.5, 60), (150, 33, 54), (176, 37.5, 44), (108, 47, 34)):
        c.traco([(x - l / 2, y), (x, y - 0.5), (x + l / 2, y)], 1.0, PAPEL, 1.0, barriga=2.6)
    # ilhas ao longe
    c.forma([(168, MAR, 1), (178, 62), (188, 57), (196, 60), (205, 54), (214, 58), (224, 63), (236, MAR, 1)], CLARO)
    c.forma([(196, MAR, 1), (207, 64), (216, 62), (236, 66, 1), (236, MAR, 1)], AZUL)
    c.ret(0, MAR, L, A, AZUL)
    # o sol lá embaixo, visto pela água
    c.bola(168, 104, 25, tinta=ROSA)
    c.bola(168, 104, 21.5, tinta=VERMELHO)
    # água: faixas onduladas que passam por cima do sol
    for k in range(11):
        y = MAR + 3 + k * 6.6
        t = k / 10
        onda = lambda x, y=y, k=k, t=t: y + (1.0 + 1.4 * t) * math.sin(x / (9 + 7 * t) + k * 2.1) + 0.8 * math.sin(x / 23 + k)
        c.traco([(x, onda(x)) for x in range(-4, L + 6, 5)], 1.3 + 1.6 * t, CLARO if k % 2 else INDIGO)
        if k % 3 == 1:
            c.traco([(x, onda(x) + 2.4) for x in range(-4, L + 6, 5)], 0.7, AGUA)

    # ------------------------------------------------ o barco sobe na onda
    BX, BY, G = 122, 83, -7
    b = lambda *q: girar(q, BX, BY, G)
    # a onda que o levanta
    onda = [(28, A + 6, 1), (34, 128), (50, 108), (74, 97), (100, 93), (128, 91), (150, 95), (166, 107), (176, 124), (184, A + 6, 1)]
    o = Chapa(AZUL, 6)
    for k, (tinta, g) in enumerate(((INDIGO, 4.6), (CLARO, 1.5), (INDIGO, 1.0), (AGUA, 2.4), (INDIGO, 1.6), (CLARO, 1.2), (INDIGO, 2.6), (AGUA, 1.6), (INDIGO, 1.2), (CLARO, 2.2), (INDIGO, 2.0))):
        o.traco([(x + k * 1.6, y + 1.4 + k * 5.0 - 0.02 * k * abs(x - 110)) for x, y, *_ in [(16, 158)] + onda[1:-1] + [(200, 158)]], g, tinta)
    c.colar(o, c.mascara(onda))
    # casco
    casco = b((-49, -13, 1), (-40, -5.4), (-10, -1.6), (18, -3), (36, -9), (47, -18, 1), (44, -6), (30, 5.4), (0, 9), (-28, 6.6), (-43, -1))
    c.forma(casco, MADEIRA)
    c.contorno(casco, 1.0, PRETO)
    c.traco(b((-47, -10.6), (-36, -2), (-10, 1.6), (18, 0.4), (36, -5.4), (45.4, -14)), 0.8, PRETO)
    c.traco(b((-41, -1.4), (-26, 4), (0, 6), (28, 2.4), (41, -5.6)), 0.6, PRETO)
    for x in (-30, -12, 6, 24):
        c.traco(b((x, 1.0 if x < 10 else -0.4), (x + 0.6, 7.4 if x < 10 else 5)), 0.55, PRETO)
    c.traco(b((-38, -4.6), (38, -8.6)), 1.9, MADEIRA)
    # quem rema: chapéu de palha, casaco azul de losangos, lanterna na vara
    c.traco(b((-46, -8), (-39, -30), (-34, -47)), 1.4, PRETO)                                      # vara
    c.traco(b((-34, -47), (-29, -50), (-25, -47)), 1.0, PRETO)
    c.bola(*b((-25, -39))[0], 11.5, tinta=mistura(PALHA, PAPEL, 0.45))                          # clarão da lanterna
    c.forma(b((-28.6, -46, 1), (-21.4, -46, 1), (-19.8, -39), (-21.4, -32, 1), (-28.6, -32, 1), (-30.2, -39)), PAPEL)
    c.contorno(b((-28.6, -46, 1), (-21.4, -46, 1), (-19.8, -39), (-21.4, -32, 1), (-28.6, -32, 1), (-30.2, -39)), 0.7, PRETO)
    for y in (-42.5, -39, -35.5):
        c.traco(b((-29.6, y), (-20.4, y)), 0.5, VERMELHO)
    corpo = b((-26, -4, 1), (-25, -14), (-20, -24), (-12, -26), (-5, -21), (-1, -10), (1, -4.6, 1))
    c.forma(corpo, AZUL)
    c.contorno(corpo, 0.9, PRETO)
    for i in range(4):
        for j in range(3):
            x, y = -20 + i * 5 + (j % 2) * 2.4, -19 + j * 5.2
            c.poli(b((x, y - 1.3), (x + 1.2, y), (x, y + 1.3), (x - 1.2, y)), PAPEL)
    c.forma(b((-16, -20), (-8, -18), (1, -12), (4, -8), (0, -6.6), (-8, -11), (-17, -14)), INDIGO)      # manga, braço no joelho
    c.contorno(b((-16, -20), (-8, -18), (1, -12), (4, -8), (0, -6.6), (-8, -11), (-17, -14)), 0.7, PRETO)
    c.bola(*b((4.4, -8.2))[0], 1.9, tinta=cor("#E3B48A"))
    c.forma(b((-14, -25), (-14.6, -32), (-8, -34), (-4.4, -31), (-4, -26.6), (-8, -24)), cor("#E3B48A"))  # rosto
    c.contorno(b((-14, -25), (-14.6, -32), (-8, -34), (-4.4, -31), (-4, -26.6), (-8, -24)), 0.6, PRETO)
    c.traco(b((-6.8, -28.6), (-5.2, -28.6)), 0.6, PRETO)
    chapeu = b((-22, -29, 1), (-9.4, -39.4, 1), (1.6, -29.6, 1), (-9, -28))
    c.forma(chapeu, PALHA)
    c.contorno(chapeu, 0.8, PRETO)
    for x in (-17.4, -13, -8.6, -4):
        c.traco(b((-9.4, -39), (x, -29)), 0.45, MADEIRA)

    # ------------------------------------------------ o galo na proa, olhando a água: branco, com a cauda preta
    G2 = lambda *q: girar(q, *b((31, -9.4))[0], -4, 0.98)
    for q in (((-9, -13), (-22, -12), (-28, -22), (-23, -33)), ((-9, -14), (-20, -18), (-24, -31), (-16, -39)), ((-9, -15), (-17, -24), (-17, -36), (-8, -41)),
              ((-8, -16), (-13, -27), (-10, -35), (-2, -37))):
        c.pluma(G2(*q), 5.4, PRETO, CLARO)
    for x, k in ((-1, 0), (4.6, 1.2)):                                                              # pernas
        c.traco(G2((x, -9), (x + 0.4, -4), (x - 0.4 + k * 0.4, 0)), 1.7, PALHA)
        c.traco(G2((x - 3, 0.2), (x + 4, 0.2)), 1.2, PALHA)
        c.traco(G2((x - 3.2, 0.9), (x + 4.4, 0.9)), 0.5, PRETO)
    galo = G2((-10, -14), (-6, -8), (2, -6.4), (9, -9), (13, -15), (14.4, -23), (16.4, -30), (14.6, -36), (9.4, -37.4), (5.6, -33), (4.4, -25), (-1, -20.6), (-8, -20))
    c.forma(galo, PAPEL)
    c.contorno(galo, 0.95, PRETO)
    for k in range(5):                                                                                 # penas do pescoço
        c.traco(G2((6.6 + k * 1.7, -28 + k * 0.6), (5 + k * 2, -21 + k * 0.5), (3 + k * 2.4, -17 + k * 0.4)), 0.5, INDIGO)
    asa = G2((-7, -17), (0, -18.4), (6, -16), (4, -11.4), (-3, -9.6), (-9, -12))
    c.forma(asa, AGUA)
    c.contorno(asa, 0.7, PRETO)
    for k in range(3):
        c.traco(G2((-7 + k * 1.2, -15.4 + k * 1.9), (-1, -15.8 + k * 1.9), (3.6 - k, -14.4 + k * 1.7)), 0.5, INDIGO)
    c.forma(G2((8, -36.6, 1), (5.4, -42), (9, -40.8, 1), (10, -45), (12.6, -41, 1), (15.6, -43), (15.6, -37, 1), (12, -38)), VERMELHO)
    c.forma(G2((14.6, -31, 1), (13.6, -26), (16.4, -23.6), (18.2, -27), (17, -31.4, 1)), VERMELHO)
    c.forma(G2((15.4, -34.6, 1), (21.4, -30.6, 1), (15.6, -30.6, 1)), PALHA)
    c.contorno(G2((15.4, -34.6, 1), (21.4, -30.6, 1), (15.6, -30.6, 1)), 0.6, PRETO, macio=False)
    c.bola(*G2((12.6, -33))[0], 1.0, tinta=PRETO)

    # ------------------------------------------------ espuma: bolinhas em cacho na beira da onda da frente
    frente = [(-6, 104), (14, 99), (36, 104), (54, 116), (76, 125), (104, 128), (132, 124), (156, 127), (180, 136), (206, 138), (240, 131)]
    massa = [(-8, A + 8, 1), (-8, 104, 1)] + frente[1:-1] + [(242, 131, 1), (242, A + 8, 1)]
    c.forma(massa, AZUL)
    for k, t in enumerate((CLARO, INDIGO, AGUA, AZUL, INDIGO)):
        d = 5.4 + k * 6.6
        c.traco([(x + k * 2.2, y + d + 0.6 * math.sin(i * 1.7 + k)) for i, (x, y) in enumerate(frente)], 2.7, t)
    p = curva(frente, n=14)
    for i, (x, y) in enumerate(p[::3]):
        r = 1.7 + 1.5 * abs(math.sin(i * 0.9)) + 0.8 * abs(math.sin(i * 2.3))
        c.bola(x, y + 0.6, r + 0.65, tinta=INDIGO)
    for i, (x, y) in enumerate(p[::3]):
        r = 1.7 + 1.5 * abs(math.sin(i * 0.9)) + 0.8 * abs(math.sin(i * 2.3))
        c.bola(x, y + 0.6, r, tinta=PAPEL)
        c.bola(x + 0.4, y + 3.4, r * 0.7, tinta=PAPEL)
    for i in range(26):                                                                                 # respingos
        x = c.r.uniform(2, 60)
        c.bola(x, 100 - c.r.uniform(2, 15) + abs(x - 14) * 0.16, c.r.uniform(0.5, 1.1), tinta=PAPEL)
    # a fibra do papel e o veio da madeira na tinta lisa
    veio, fibra = c.ruido(34), c.ruido(0.9)
    c.mudar(lambda p, x, y: p * (1 + 0.035 * np.sin(y * 2.1 + veio * 5) * (y < MAR + 90) + 0.02 * fibra)[..., None])
    im = c
    im.ret(0, 0, L, 2.5, PAPEL); im.ret(0, A - 2.5, L, A, PAPEL); im.ret(0, 0, 2.5, A, PAPEL); im.ret(L - 2.5, 0, L, A, PAPEL)
    return c.salvar("mare", 48)


# ---------------------------------------------------------------------------------------------- Egito: o lótus que dormia

def papiro(c, claro, escuro):
    """Tiras de planta cruzadas, com fibra e uma emenda."""
    a, b, m = c.ruido(1.0), c.ruido(3.4), c.ruido(30)
    linhas, colunas = c.n.random(A * S // 5 + 2) - 0.5, c.n.random(L * S // 5 + 2) - 0.5

    def f(p, x, y):
        v = linhas[(y * S / 5).astype(int)] * 0.05 + colunas[(x * S / 5).astype(int)] * 0.045
        v = v + 0.03 * ((x / 13).astype(int) % 2) + 0.03 * ((y / 11).astype(int) % 2) + 0.02 * a + 0.025 * b + 0.05 * m
        d = np.minimum(np.minimum(x, L - x), np.minimum(y, A - y))
        v = v - 0.16 * np.exp(-d / 5)
        return p * (1 + v)[..., None]
    c.mudar(f)


@folha
def verdejar():
    """Pintura em papiro: todo mundo de perfil, chão em linha reta, água em zigue-zague, e o galo na ponta do pé."""
    PAPEL, PRETO, OCRE, AZUL, VERDE, CLARO = cor("#DDBB7C"), cor("#2A1D18"), cor("#A9462B"), cor("#2E6A8E"), cor("#4E7B4A"), cor("#F0E3C0")
    PELE, AMARELO, AGUA = cor("#9C5230"), cor("#D9982F"), cor("#7DB0AE")
    c = Chapa(PAPEL, 11)
    linha = lambda p, g=0.75, macio=True, tinta=PRETO: c.traco(p, g, tinta, macio=macio)

    def pinta(p, tinta, g=0.75, macia=True):
        c.forma(p, tinta, macia)
        c.contorno(p, g, PRETO, macia)
    # moldura de pastilhas de cor
    M0, M1 = 4, 8.4
    c.ret(M0 - 0.9, M0 - 0.9, L - M0 + 0.9, A - M0 + 0.9, PRETO)
    pastilhas = (AZUL, CLARO, OCRE, CLARO, VERDE, CLARO)
    for i in range(38):
        x = M0 + i * (L - 2 * M0) / 38
        for y in (M0, A - M1):
            c.ret(x, y, x + (L - 2 * M0) / 38 - 0.7, y + M1 - M0, pastilhas[i % 6])
    for i in range(23):
        y = M0 + i * (A - 2 * M0) / 23
        for x in (M0, L - M1):
            c.ret(x, y, x + M1 - M0, y + (A - 2 * M0) / 23 - 0.7, pastilhas[(i + 3) % 6])
    c.ret(M1, M1, L - M1, A - M1, PRETO)
    c.ret(M1 + 0.8, M1 + 0.8, L - M1 - 0.8, A - M1 - 0.8, PAPEL)
    X0, X1, Y1 = M1 + 0.8, L - M1 - 0.8, A - M1 - 0.8

    # ------------------------------------------------ o rio
    AG = 118
    c.ret(X0, AG, X1, Y1, AGUA)
    c.ret(X0, AG - 0.8, X1, AG, PRETO)
    for k in range(4):
        y = AG + 4 + k * 5.4
        c.traco([(X0 + i * 2.6, y + (1.5 if i % 2 else -1.5)) for i in range(int((X1 - X0) / 2.6) + 1)], 0.85, AZUL, macio=False)
    for x, y, v in ((66, 131, 1), (150, 134, -1)):                                      # peixes
        f = lambda *q: [(x + a * v, y + b) + tuple(r) for a, b, *r in q]
        pinta(f((-8, 0, 1), (-3, -3.8), (4, -3), (8, 0, 1), (4, 3), (-3, 3.4)), CLARO, 0.6)
        pinta(f((-7, 0, 1), (-12, -3.4, 1), (-10.6, 0, 1), (-12, 3.4, 1)), OCRE, 0.6, False)
        c.bola(x + 5 * v, y - 0.8, 0.7, tinta=PRETO)
        linha(f((1.6, -3), (0.4, 0), (1.6, 3)), 0.5)
    # a margem onde ele pisa
    c.ret(X0, AG - 5, 97, AG - 0.8, OCRE)
    c.ret(X0, AG - 5.8, 97, AG - 5, PRETO)
    c.ret(96.4, AG - 5.8, 97.2, AG, PRETO)
    for i in range(21):
        c.bola(X0 + 3 + i * 4.1, AG - 2.7 + (i % 2) * 0.9, 0.5, tinta=PAPEL)

    # ------------------------------------------------ lótus: três fechados e um botão enorme, dormindo de cabeça baixa
    def folha_do_lotus(x, y, l):
        pinta([(x - l, y, 1), (x - l * 0.7, y + 3.6), (x, y + 4.6), (x + l * 0.7, y + 3.6), (x + l, y, 1)], VERDE, 0.7)

    def botao(x0, y0, x1, y1, alto, giro, curvo):
        """Haste da água até o botão fechado, que se inclina como quem cochila."""
        haste = bezier((x0, y0), (x0 + curvo, y0 - (y0 - y1) * 0.6), (x1 - math.sin(math.radians(giro)) * 14, y1 + 14), (x1, y1), n=20)
        c.traco(haste, 2.9, PRETO, macio=False)
        c.traco(haste, 1.6, VERDE, macio=False)
        g = lambda *q: girar(q, x1, y1, giro, alto / 30)
        fora = ((-2.4, 0.6, 1), (-7.6, -8), (-6.4, -19), (0, -31, 1), (6.4, -19), (7.6, -8), (2.4, 0.6, 1))
        c.forma(g(*fora), AZUL)
        for k in (-1, 1):                                                          # o azul das pétalas aparece entre as folhas de fora
            c.forma(g((1.2 * k, -2, 1), (4.4 * k, -12), (1.0 * k, -29, 1)), mistura(AZUL, CLARO, 0.62))
        for q in (((-2.4, 0.6, 1), (-7.6, -8), (-6.4, -19), (-1.4, -28.6, 1), (-4.0, -14), (-1.4, -1, 1)), ((2.4, 0.6, 1), (7.6, -8), (6.4, -19), (1.4, -28.6, 1), (4.0, -14), (1.4, -1, 1)),
                  ((-1.8, 0, 1), (-2.6, -9), (0, -22, 1), (2.6, -9), (1.8, 0, 1))):
            pinta(g(*q), VERDE, 0.6)
        c.contorno(g(*fora), 0.85, PRETO)
        c.forma(g((-3.2, 1.6), (0, -1.8), (3.2, 1.6), (0, 2.6)), VERDE)
    folha_do_lotus(117, AG - 1, 13)
    folha_do_lotus(154, AG - 1, 10)
    botao(127, AG, 124, 76, 41, -9, 9)
    botao(143, AG, 151, 90, 25, 17, -5)
    botao(112, AG, 106, 101, 19, -16, 3)
    for q, l in (((121.6, AG), 5), ((147, AG), 5)):
        folha_do_lotus(q[0], q[1] - 1, l)

    # ------------------------------------------------ moita de papiro, à direita
    for x, h, inc in ((174, 70, -4), (182, 86, -1), (190, 77, 3), (199, 90, 3), (207, 74, 5), (214, 60, 1)):
        topo = (x + inc, AG - h)
        c.traco([(x, AG), (x + inc * 0.3, AG - h * 0.5), topo], 2.0, PRETO)
        c.traco([(x, AG), (x + inc * 0.3, AG - h * 0.5), topo], 1.0, VERDE)
        pinta([topo + (1,), (topo[0] - 9, topo[1] - 8.6, 1), (topo[0] - 5, topo[1] - 11), (topo[0], topo[1] - 11.8), (topo[0] + 5, topo[1] - 11), (topo[0] + 9, topo[1] - 8.6, 1)], VERDE, 0.7)
        for k in range(-3, 4):
            linha([topo, (topo[0] + k * 2.3, topo[1] - 10 + abs(k) * 0.5)], 0.45, False, mistura(VERDE, CLARO, 0.45))
        c.forma([(topo[0] - 1.8, topo[1] + 0.8), (topo[0], topo[1] - 3), (topo[0] + 1.8, topo[1] + 0.8)], OCRE)
    # abelhas que esperam a flor abrir
    for x, y, v in ((146, 46, -1), (156, 32, -1), (138, 25, -1), (107, 38, 1)):
        for dx in (-1.6, 1.0):
            pinta([(x + dx * v, y - 1.4, 1), (x + (dx - 1.8) * v, y - 6), (x + (dx + 1.6) * v, y - 6.4)], CLARO, 0.5)
        pinta([(x - 4.4, y), (x, y - 2.5), (x + 4.4, y), (x, y + 2.5)], AMARELO, 0.6)
        for k in (-1.7, 0.4, 2.3):
            linha([(x + k * -v, y - 1.9), (x + k * -v, y + 1.9)], 0.9, False)
        c.bola(x + 4.4 * v, y, 1.4, tinta=PRETO)

    # ------------------------------------------------ o galo: de perfil, uma pata no ar, bico bem fechado
    CH = AG - 5.8
    g = lambda *q: [(65 + a * 1.1, CH - b * 1.1) + tuple(r) for a, b, *r in q]
    for i, (q, t) in enumerate((((( -16, 30), (-32, 28), (-40, 20), (-38, 6)), VERDE), (((-16, 32), (-32, 35), (-43, 31), (-42, 15)), AZUL), (((-15, 34), (-30, 46), (-44, 45), (-45, 28)), VERDE),
                                (((-13, 35), (-22, 54), (-39, 60), (-45, 43)), AZUL), (((-11, 36), (-15, 56), (-29, 68), (-40, 57)), OCRE))):
        p = g(*q)
        c.pluma(p, 7.6, PRETO, None, fina=1.5)
        c.pluma(p, 6.0, t, None, fina=0.8)
        c.traco(bezier(*p, n=20)[2:-2], 0.55, CLARO, macio=False)
    # pernas: uma no chão, a outra dobrada
    for q in (g((-1, 17), (0, 10), (-2, 1)), g((6, 18), (13, 13), (11, 6))):
        c.traco(q, 3.0, PRETO)
        c.traco(q, 1.7, AMARELO)
    for q in (g((-7, 0.8), (-2, 1), (7, 0.8)), g((-2, 1), (4, 3.2)), g((11, 6), (16.6, 6.6)), g((11, 6), (15.4, 2.6)), g((11, 6), (10, 1.8))):
        c.traco(q, 2.2, PRETO, 1.6, macio=False)
        c.traco(q, 1.1, AMARELO, 0.7, macio=False)
    corpo = g((-19, 33), (-15, 22), (-5, 15.6), (6, 16), (14, 22), (17.6, 32), (17, 44), (20, 54), (19.6, 60), (13, 63), (7, 59), (5, 48), (-1, 39), (-9, 35.6))
    pinta(corpo, OCRE, 1.0)
    # gola larga de penas coloridas, em fieiras
    for k, t in enumerate((AMARELO, AZUL, CLARO, VERDE)):
        a = 47.4 - k * 4.4
        faixa = g((5.2 - k * 2.0, a + 3.6, 1), (10 - k * 0.8, a - 0.6), (17.4 + k * 0.1, a - 1.6, 1), (17.6 + k * 0.05, a - 5.6, 1), (9 - k * 1.2, a - 5.2), (3.2 - k * 2.1, a - 0.8, 1))
        pinta(faixa, t, 0.55)
        for j in range(5):
            u = (j + 0.5) / 5
            x = (4.4 - k * 2.05) + (13 + k * 2.1) * u
            y = a - 0.4 - 1.4 * math.sin(math.pi * u * 0.9)
            linha(g((x, y + 0.8), (x + 0.5, y - 2.8)), 0.45, False)
    # asa em três andares
    pinta(g((-15, 32), (-8, 34.4), (3, 32), (9, 26.4), (5, 21), (-6, 20.6), (-19, 25, 1)), AZUL, 0.8)
    pinta(g((-9, 33.4), (3, 31.4), (8, 26.6), (3, 24.6), (-7, 27)), CLARO, 0.6)
    pinta(g((-3, 33), (4, 31), (7.6, 27.4), (2, 27.6), (-3, 29.6)), VERDE, 0.6)
    for k in range(5):
        linha(g((-15 + k * 4.2, 26.6 - k * 0.3), (-16.6 + k * 4.4, 23.2 - k * 0.4)), 0.5, False)
    # cabeça: crista, barbela, olho de frente num rosto de lado
    pinta(g((7.6, 60, 1), (5.4, 67), (9, 66, 1), (10, 71), (13, 67, 1), (16.4, 70.6), (17.4, 65, 1), (20.4, 65.4), (19.6, 60.4, 1), (13, 62)), OCRE, 0.7)
    c.forma(g((8.6, 61.4), (13, 64.6), (18.6, 61.4), (18, 55.6), (12, 53.4), (8, 56)), OCRE)
    pinta(g((18.6, 60.4, 1), (27.4, 56.4, 1), (18.8, 55, 1)), AMARELO, 0.7, False)
    linha(g((18.8, 57.4), (26, 56.8)), 0.5, False)
    pinta(g((17, 55, 1), (15.8, 49.4), (18.6, 47), (20.6, 50.4), (19.4, 55, 1)), OCRE, 0.65)
    olho = g((11, 58.8, 1), (13.6, 60.6), (16.8, 58.8, 1), (13.8, 57.4))
    pinta(olho, CLARO, 0.55)
    c.bola(*g((13.9, 59))[0], 0.95, tinta=PRETO)
    papiro(c, PAPEL, OCRE)
    return c.salvar("verdejar", 48)


# ---------------------------------------------------------------------------------------------- Nasca: o galo do tamanho do vale

@folha
def cascalho():
    """O deserto visto do alto: tira-se o cascalho escuro e aparece o chão claro. O galo é um risco só, que começa e acaba na cauda."""
    CHAO, CLARO = cor("#8E5E48"), cor("#EBCDA0")
    c = Chapa(CHAO, 21)
    # planície de cascalho, morros gastos nos cantos e leitos secos
    grande, medio, miudo, grao = c.ruido(46), c.ruido(15), c.ruido(3.2), c.ruido(0.75)
    leito = c.ruido(20)

    def terra(p, x, y):
        morro = np.clip((x - 176 - 16 * np.sin(y / 19) + 0.5 * (y - 40) * (y < 40)) / 34, 0, 1) * np.clip((74 - y) / 60, 0, 1) + np.clip((26 - x + 9 * np.sin(y / 13)) / 26, 0, 1) * np.clip((y - 92) / 40, 0, 1)
        v = 0.055 * grande + 0.05 * medio + 0.035 * miudo + 0.05 * grao
        nervura = np.abs(np.sin((x * 0.42 - y * 0.75) / 5.2 + 1.6 * leito + 0.9 * medio))
        v = v + morro * (nervura * 0.5 - 0.34)
        q = np.array(CHAO, np.float32) * (1 + v)[..., None]
        # leito seco: faixa mais clara que serpenteia
        for a, b, larg, f in ((132, -0.10, 3.4, 0.17), (139, -0.13, 1.8, 0.12), (15, 0.06, 2.2, 0.11)):
            meio = a + b * x + 3.2 * np.sin(x / 17 + a) + 1.5 * leito
            q = q + np.exp(-((y - meio) / larg) ** 2)[..., None] * f * np.array((120, 104, 84), np.float32)
        frio = np.clip((x * 0.35 + y * 0.8) / 150, 0, 1)[..., None]                                                     # ainda é noite: azula para baixo
        return q * (1 - 0.30 * frio * np.array((1.0, 0.72, 0.30), np.float32))
    c.mudar(terra)
    limpo = c.im.copy()

    # ------------------------------------------------ os riscos: caminhos retos compridos e o galo
    risco = Image.new("L", c.im.size, 0)
    dr = ImageDraw.Draw(risco)

    def passa(p, g, forte=255):
        for a, b in zip(p, p[1:]):
            n = max(1, int(math.hypot(b[0] - a[0], b[1] - a[1]) * S / 1.5))
            for k in range(n + 1):
                x, y = (a[0] + (b[0] - a[0]) * k / n) * S, (a[1] + (b[1] - a[1]) * k / n) * S
                r = g * S / 2
                dr.ellipse((x - r, y - r, x + r, y + r), fill=forte)
    for p, g, f in ((((-4, 47), (240, 8)), 0.9, 120), (((-4, 52), (240, 88)), 0.8, 95), (((20, -4), (92, 154)), 0.8, 90), (((226, -4), (168, 154)), 0.8, 90)):
        passa(p, g, f)
    dr.polygon([(x * S, y * S) for x, y in ((176, 154), (240, 121), (240, 129), (190, 154))], fill=92)      # um campo limpo, comprido
    X, Y, E = 116, 128, 1.17
    g = lambda *q: [(X + a * E, Y - b * E) + tuple(r) for a, b, *r in q]
    risca = []
    # cauda: sete penas em alça, de baixo para cima
    raiz = [(-20, 32), (-21, 36), (-21.6, 40), (-21.4, 44), (-20, 48), (-17.6, 51.6), (-14, 54.4)]
    ponta = [(-62, 24), (-68, 38), (-69, 53), (-64, 68), (-54, 80), (-41, 88), (-26, 91)]
    for (rx, ry), (px, py) in zip(raiz, ponta):
        d = math.hypot(px - rx, py - ry)
        nx, ny = -(py - ry) / d * 2.5, (px - rx) / d * 2.5
        ux, uy = (px - rx) / d, (py - ry) / d
        ida = [(rx + nx * 0.45, ry + ny * 0.45, 1), (px + nx - ux * 3, py + ny - uy * 3), (px, py), (px - nx - ux * 3, py - ny - uy * 3), (rx - nx * 0.45, ry - ny * 0.45, 1)]
        risca += curva(g(*reversed(ida)))
    # dorso, pescoço, crista em quatro dentes, bico, barbela, peito, pernas e barriga: sem levantar a mão
    risca += curva(g((-13, 55, 1), (-4, 50.6), (6, 53), (12, 62), (14.4, 73), (15, 80, 1), (12.4, 88.4, 1), (17.6, 84, 1), (18.6, 93, 1), (22.6, 85.6, 1), (26, 93, 1), (28, 84.6, 1), (32.4, 88, 1), (31, 79.4, 1),
                     (41, 74.4, 1), (31, 71.6, 1), (33, 66), (31.6, 61.6), (28.6, 63), (28, 68.4, 1), (29, 58), (30, 47), (27, 36), (20, 28), (14.4, 25, 1),
                     (15.4, 9.4, 1), (27, 3.4, 1), (16.6, 6.2, 1), (22, -3, 1), (13, 4.4, 1), (8.6, -4.6, 1), (11.4, 9.4, 1), (10.4, 23, 1),
                     (1.6, 22.4, 1), (0.6, 9.4, 1), (10.6, 1.4, 1), (0.6, 5.6, 1), (3, -5.4, 1), (-2.6, 4.6, 1), (-9, -3.6, 1), (-3.4, 9.4, 1), (-2.6, 23, 1), (-12, 26), (-20, 30.6, 1)))
    passa(risca, 1.75)
    passa(curva(g((21.4, 77.6), (23.4, 79.4), (25.4, 77.6), (23.4, 75.8), (21.4, 77.6))), 1.1)                                                       # o olho
    passa(curva(g((-15, 46), (-6, 47), (5, 44), (13, 37), (6, 31.6), (-4, 32), (-13, 36))), 1.5)                                                       # a asa, em alças como as da cauda
    for a, b in (((-9, 43.6), (4, 40.6)), ((-9, 39.8), (3, 36.8))):
        passa(g(a, b), 1.1)
    # o risco é raso: a borda de cima faz sombra e a de baixo tem o cascalho empilhado
    m = np.asarray(risco, dtype=np.float32) / 255
    subida, descida = np.roll(m, 4, axis=(0)), np.roll(m, -4, axis=(0))
    luz = np.asarray(limpo, dtype=np.float32)
    falha = 1 - 0.20 * np.clip(miudo + 0.4 * grao, 0, 1)
    q = luz * (1 - 0.34 * np.clip(descida - m, 0, 1))[..., None] * (1 - 0.24 * np.clip(subida - m, 0, 1))[..., None]
    k = (m * falha)[..., None]
    frio = np.array((0.93, 0.93, 1.0), np.float32)
    q = q * (1 - k) + np.array(CLARO, np.float32) * frio * k
    c.im.paste(Image.fromarray(np.clip(q, 0, 255).astype(np.uint8)))

    # ------------------------------------------------ gente com tocha, do tamanho de formiga, varrendo o caminho
    def pessoa(x, y, roupa, v):
        """v = para que lado leva a tocha; 0 = está varrendo."""
        x, y = g((x, y))[0]
        c.traco([(x + 0.4, y + 0.2), (x + 6.4, y + 2.8)], 1.6, cor("#4A2F28"), 0.8, macio=False)                     # a sombra comprida
        if v:
            brilho(c, x + 2.6 * v, y - 5.4, 12, (255, 150, 62), 0.75)
        for k in (-0.8, 0.8):
            c.traco([(x + k * 0.5, y - 2.2), (x + k, y)], 1.0, cor("#3A241C"), macio=False)
        c.forma([(x - 1.0, y - 5.2, 1), (x + 1.0, y - 5.2, 1), (x + 1.8, y - 1.6, 1), (x - 1.8, y - 1.6, 1)], roupa)
        c.bola(x, y - 6.4, 1.35, tinta=cor("#3A241C"))
        if v:
            c.traco([(x + 0.8 * v, y - 4.6), (x + 2.6 * v, y - 4.2)], 0.9, cor("#3A241C"), macio=False)
            c.traco([(x + 2.6 * v, y - 3.2), (x + 2.6 * v, y - 6)], 0.8, cor("#5B3A22"), macio=False)
            c.bola(x + 2.6 * v, y - 6.8, 1.25, 1.6, tinta=(255, 190, 72))
        else:
            c.traco([(x + 0.8, y - 4.4), (x + 3.4, y - 0.2)], 0.8, cor("#5B3A22"), macio=False)
            c.traco([(x + 2.6, y + 0.1), (x + 4.4, y - 0.5)], 1.3, CLARO, macio=False)
    for i, q in enumerate(((-52, 12, 1), (-76, 58, 1), (-40, 98, -1), (-1, 66, 0), (44, 84, -1), (41, 52, 0), (54, 30, 1), (29, 10, 1), (-22, 8, 0), (63, 28, 0), (70, 31, -1))):
        pessoa(q[0], q[1], (cor("#D8452F"), cor("#F2E6C8"), cor("#4E8C94"), cor("#E8A93A"))[i % 4], q[2])
    return c.salvar("cascalho", 110)


def brilho(c, x, y, raio, tinta, forca):
    """Clarão redondo que some devagar."""
    x0, y0, x1, y1 = (int(v * S) for v in (x - raio, y - raio, x + raio, y + raio))
    x0, y0, x1, y1 = max(0, x0), max(0, y0), min(L * S, x1), min(A * S, y1)
    if x1 <= x0 or y1 <= y0:
        return
    p = np.asarray(c.im.crop((x0, y0, x1, y1)), dtype=np.float32)
    yy, xx = np.mgrid[y0:y1, x0:x1].astype(np.float32) / S
    k = np.clip(1 - np.hypot(xx - x, yy - y) / raio, 0, 1)[..., None] ** 1.7 * forca
    q = p + (255 - p) * k * np.array(tinta, np.float32) / 255
    c.im.paste(Image.fromarray(np.clip(q, 0, 255).astype(np.uint8)), (x0, y0))


# ---------------------------------------------------------------------------------------------- Abomé: o canto que voou

@folha
def ventania():
    """Pano preto com figuras de pano colorido costuradas por cima, ponto a ponto. O galo canta contra o vento, e o canto vai embora por trás dele."""
    PRETO, CREME, VERM, AMAR, AZUL, VERDE, ROSA, CEU, TERRA, PELE = (cor(h) for h in ("#1A1613", "#F1E4C6", "#C9352C", "#EDB02E", "#2C62A3", "#3F8A55", "#DE7A8C", "#8CC4D6", "#B4662C", "#5A3524"))
    c = Chapa(PRETO, 31)

    def costura(p, tinta, passo=3.1):
        """Os pontos que prendem a beirada: riscos miúdos, atravessados."""
        anda, alvo = 0.0, passo / 2
        for a, b in zip(p, p[1:] + p[:1]):
            d = math.hypot(b[0] - a[0], b[1] - a[1])
            while d > 0 and alvo <= anda + d:
                k = (alvo - anda) / d
                x, y, nx, ny = a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, -(b[1] - a[1]) / d, (b[0] - a[0]) / d
                c.traco([(x - nx * 0.9, y - ny * 0.9), (x + nx * 0.9, y + ny * 0.9)], 0.62, tinta, macio=False)
                alvo += passo
            anda += d

    def pano(q, tinta, macia=True, linha=None, passo=3.1):
        p = curva(q, True) if macia else [r[:2] for r in q]
        c.poli([(x + 0.5, y + 0.9) for x, y in p], cor("#0B0908"))
        c.poli(p, tinta)
        costura(p, linha or (mistura(tinta, CREME, 0.62) if sum(tinta) < 420 else mistura(tinta, PRETO, 0.5)), passo)

    def tira(p, larg, tinta, ponta=0.35, linha=None, passo=3.4):
        """Tira de pano ao longo de uma linha, mais fina nas pontas."""
        q = curva(p, n=8)
        fora, dentro = [], []
        for i, (x, y) in enumerate(q):
            a, b = q[max(0, i - 1)], q[min(len(q) - 1, i + 1)]
            d = math.hypot(b[0] - a[0], b[1] - a[1]) or 1
            u = i / (len(q) - 1)
            r = larg / 2 * (ponta + (1 - ponta) * math.sin(math.pi * min(1, 0.12 + u * 0.88)) ** 0.5)
            fora.append((x - (b[1] - a[1]) / d * r, y + (b[0] - a[0]) / d * r))
            dentro.append((x + (b[1] - a[1]) / d * r, y - (b[0] - a[0]) / d * r))
        pano(fora + dentro[::-1], tinta, False, linha, passo)
    # barra de dentes coloridos em toda a volta
    roda = (VERM, AMAR, CREME, AZUL, VERDE)
    for i in range(18):
        x = i * 13
        for y, v in ((0, 1), (A, -1)):
            c.poli([(x, y), (x + 13, y), (x + 6.5, y + 7.4 * v)], roda[(i + (v < 0) * 2) % 5])
    for i in range(1, 11):
        y = 3.5 + i * 13
        for x, v in ((0, 1), (L, -1)):
            c.poli([(x, y - 6.5), (x, y + 6.5), (x + 7.4 * v, y)], roda[(i + (v < 0) * 3) % 5])
    for q in ((8.6, 8.6, L - 8.6, 10), (8.6, A - 10, L - 8.6, A - 8.6), (8.6, 8.6, 10, A - 8.6), (L - 10, 8.6, L - 8.6, A - 8.6)):
        c.ret(*q, AMAR)
    X0, X1, Y1 = 11, L - 11, A - 11

    # ------------------------------------------------ o sol, ainda baixo atrás do morro
    for k in range(9):
        a = math.radians(180 + k * 22.5)
        pano([(202 + math.cos(a + d) * r, 121 + math.sin(a + d) * r) for d, r in ((-0.13, 18), (0.13, 18), (0, 26))], AMAR, False, passo=5)
    pano([(202 + math.cos(k / 24 * math.tau) * 15.5, 121 + math.sin(k / 24 * math.tau) * 15.5) for k in range(24)], cor("#E8742C"), False)
    # morros
    pano([(X0, Y1, 1), (X0, 122, 1), (54, 116), (112, 119), (168, 125), (X1, 119, 1), (X1, Y1, 1)], TERRA)
    pano([(X0, Y1, 1), (X0, 132, 1), (60, 128), (130, 133), (190, 129), (X1, 133, 1), (X1, Y1, 1)], VERDE)

    # ------------------------------------------------ a casa redonda e o telhado de palha onde ele canta
    pano([(47, 121, 1), (48, 99, 1), (92, 99, 1), (93, 121, 1)], cor("#A8402C"), False)
    pano([(63, 121, 1), (63, 110), (70, 105.4), (77, 110), (77, 121, 1)], PRETO, linha=AMAR)
    for x in (54, 86):
        pano([(x - 2.6, 107), (x + 2.6, 107), (x + 2.6, 113), (x - 2.6, 113)], CREME, False, passo=3)
    pano([(36, 102, 1), (53, 89), (65, 78, 1), (75, 78, 1), (87, 89), (104, 102, 1), (70, 104.5)], AMAR)
    for k in range(-3, 4):
        c.traco([(70 + k * 1.5, 80), (70 + k * 9.2, 101.4)], 0.7, TERRA, macio=False)
    for y, l in ((86.4, 12.5), (94, 21.5)):
        c.traco([(70 - l, y), (70, y + 1.6), (70 + l, y)], 0.8, TERRA)

    # ------------------------------------------------ o canto: um pano comprido que sai do bico, dá a volta e vai embora
    canto = [(39.5, 37), (30, 39), (21, 33), (20, 23), (31, 17), (52, 16.6), (76, 19), (100, 27), (126, 28), (152, 20), (180, 16.6), (203, 24), (212, 40), (204, 55), (189, 56), (183, 46), (190, 39), (197, 43)]
    tira(canto, 7.6, CREME, 0.3)
    q = curva(canto, n=8)
    soma, prox, k = 0.0, 5.0, 0
    for a, b in zip(q, q[1:]):                                                       # losangos e bolas costurados nele: é a música
        soma += math.hypot(b[0] - a[0], b[1] - a[1])
        if soma > prox and prox < 268:
            tinta = (VERM, AZUL, VERDE, AMAR, ROSA)[k % 5]
            if k % 2:
                c.bola(a[0], a[1], 1.75, tinta=tinta)
            else:
                g = math.degrees(math.atan2(b[1] - a[1], b[0] - a[0]))
                c.poli(girar([(-3, 0), (0, -2.1), (3, 0), (0, 2.1)], a[0], a[1], g), tinta)
            k += 1
            prox += 8.4
    # o vento, em cordões que se enrolam
    for p in ([(14, 60), (24, 57), (33, 62), (32, 69), (25, 69), (25.6, 64.6)], [(14, 84), (24, 82), (33, 78)], [(112, 62), (128, 58), (142, 63), (143, 72), (134, 74), (132, 68), (136.4, 66.6)],
              [(104, 82), (118, 80), (128, 84)], [(140, 46), (154, 42), (166, 45)]):
        c.traco([(x + 0.4, y + 0.8) for x, y in p], 1.9, cor("#0B0908"))
        c.traco(p, 1.7, CEU, 1.3)
        w = curva(p, n=6)
        for a in w[2::4]:
            c.bola(a[0], a[1], 0.42, tinta=AZUL)

    # ------------------------------------------------ o galo, de peito para o vento e cauda solta para trás
    g = lambda *q: [(70 - a * 0.96, 78.2 - b * 0.96) + tuple(r) for a, b, *r in q]
    for i, (q, t) in enumerate((((( -10, 19), (-26, 17), (-40, 22), (-54, 17)), AZUL), (((-11, 23), (-28, 24), (-44, 30), (-60, 27)), CREME), (((-11, 27), (-28, 31), (-42, 38.5), (-57, 37)), VERDE),
                                (((-9, 30), (-24, 36.6), (-38, 44), (-53, 44)), ROSA), (((-6, 32), (-18, 40), (-31, 48), (-45, 49)), AMAR))):
        tira(g(*q), 6.6, t, 0.35)
    for q in (g((-2, 11), (-3, 5), (-2, 0)), g((6, 11), (6.6, 5), (6, 0))):
        c.traco(q, 2.2, AMAR)
        x, y = q[-1]
        for dx in (-4.2, 0.4, 3.4):
            c.traco([(x, y - 0.4), (x + dx, y + 1.1)], 1.5, AMAR, 0.9, macio=False)
    pano(g((-13, 22, 1), (-9, 13), (1, 9.6), (11, 13), (17, 23), (16.4, 34), (17.6, 42), (14, 47.4), (8, 46), (4, 37), (-3, 29.6), (-12, 28.6, 1)), VERM)
    # faixas do pescoço e do peito
    for k, t in enumerate((CREME, AZUL, AMAR)):
        y = 37 - k * 5.6
        pano(g((4.4 - k * 2.0, y + 1.2, 1), (10, y - 1.4), (17.0 - k * 0.1, y - 0.4, 1), (17.0 - k * 0.1, y - 3.0, 1), (9.6, y - 4.2), (2.6 - k * 2.2, y - 1.7, 1)), t, passo=3.6)
    pano(g((-12, 23.6, 1), (-3, 25.4), (6, 21.6), (8, 16), (0, 13.4), (-9, 16)), VERDE)
    for k in range(3):
        pano(g((-9 + k * 4.4, 22 - k * 0.8, 1), (-5.8 + k * 4.4, 21.8 - k * 0.8), (-5.4 + k * 4.2, 17 - k * 0.2), (-8.6 + k * 4.2, 17.4 - k * 0.2, 1)), (AMAR, CREME, AMAR)[k], passo=4)
    pano(g((6.4, 45.4, 1), (3.4, 50), (6.8, 50.4, 1), (6.4, 55.4), (10.4, 52.6, 1), (12.6, 56.6), (14.4, 51.6, 1), (17.6, 53), (16.4, 46.6, 1)), ROSA, passo=3.4)
    pano(g((16.4, 45.6, 1), (28.4, 50.4, 1), (17.8, 41.6, 1)), AMAR, False, passo=4)
    pano(g((17.6, 41.0, 1), (26.6, 37.2, 1), (16.4, 37.6, 1)), AMAR, False, passo=4)
    pano(g((13.4, 38, 1), (15.8, 38.2, 1), (18.6, 32.4), (15.6, 29.6), (12.6, 32.6)), ROSA, passo=3.4)
    c.bola(*g((12.4, 43.6))[0], 2.6, tinta=CREME)
    c.bola(*g((13.0, 43.6))[0], 1.35, tinta=PRETO)

    # ------------------------------------------------ a palmeira torta
    tira([(143, 127), (146, 110), (154, 94), (167, 82)], 5.4, cor("#8A5A34"), 0.75)
    for q, t in (([(166, 82), (174, 71), (187, 67), (200, 69)], VERDE), ([(167, 82), (180, 76), (194, 77), (207, 82)], cor("#69A84F")), ([(167, 82), (180, 82), (192, 87), (201, 95)], VERDE),
                 ([(166, 82), (165, 72), (171, 63), (182, 58)], cor("#69A84F")), ([(167, 83), (175, 88), (182, 96), (185, 105)], cor("#69A84F"))):
        tira(q, 6.2, t, 0.2)
        c.traco(q, 0.6, cor("#23492F"))
    for x, y in ((164.6, 86), (169, 87.4)):
        c.bola(x + 0.3, y + 0.6, 2.7, tinta=cor("#0B0908"))
        c.bola(x, y, 2.5, tinta=TERRA)

    # ------------------------------------------------ quem corre atrás do canto, de braços para a frente
    h = lambda *q: [(120 + a, 127 - b) + tuple(r) for a, b, *r in q]
    for q in (h((-1, 13), (-7, 9.4), (-14, 9.6)), h((2, 13), (8, 8.4), (8.4, 0.6))):                # pernas
        c.traco([(x + 0.4, y + 0.8) for x, y in q], 3.6, cor("#0B0908"))
        c.traco(q, 3.4, PELE, 2.6)
    c.traco(h((-14, 9.6), (-15.6, 12.4)), 2.4, PELE, macio=False)
    c.traco(h((8.4, 0.8), (12, 0.8)), 2.4, PELE, macio=False)
    pano(h((-6.5, 9.6, 1), (-3, 18), (0, 28.6, 1), (7.6, 27.6, 1), (8.4, 18), (9.6, 10.6, 1), (2, 12.6)), CREME)
    for k in range(3):
        c.traco(h((-3.4 + k * 0.6, 14.6 + k * 4.4), (8.2 - k * 0.1, 14.2 + k * 4.4)), 1.6, (AZUL, VERM, AZUL)[k], macio=False)
    for q in (h((6, 26), (12.4, 25), (18.4, 29.4)), h((5, 25.4), (11.6, 21.6), (18, 23.4))):          # braços
        c.traco([(x + 0.3, y + 0.7) for x, y in q], 2.9, cor("#0B0908"))
        c.traco(q, 2.7, PELE, 2.2)
    c.bola(6.0 + 120, 127 - 33.4, 4.5, 4.8, tinta=PELE)
    pano(h((1.4, 34.6, 1), (3.4, 39.6), (8.6, 39.8), (10.6, 35.8, 1), (6, 36.4)), AMAR, passo=3)
    tira(h((2, 36.4), (-5, 36), (-11, 39), (-17, 37)), 3.2, AMAR, 0.35)
    c.bola(8.4 + 120, 127 - 33.2, 0.9, 1.0, tinta=CREME)
    c.bola(8.7 + 120, 127 - 33.2, 0.5, 0.6, tinta=PRETO)

    trama, dobra = c.ruido(0.9), c.ruido(26)
    c.mudar(lambda p, x, y: p * (1 + 0.045 * np.sin(x * math.pi * 1.02) * np.sin(y * math.pi * 1.02) + 0.05 * trama + 0.06 * dobra)[..., None] + (5 + 4 * trama)[..., None])
    return c.salvar("ventania", 48)


# ---------------------------------------------------------------------------------------------- China: o galo da janela

@folha
def faisca():
    """Papel vermelho recortado e colado na janela. O relâmpago acende tudo por trás; de dentro do quarto escuro, o galo de verdade olha."""
    NOITE, PAPEL, LUZ, VERM, FUNDO, MAD = cor("#141019"), cor("#C9D4DE"), cor("#F7FBFF"), cor("#D2232A"), cor("#7E1118"), cor("#2A1820")
    c = Chapa(NOITE, 41)
    J0, J1, K0, K1 = 30, 204, 9, 116                                                       # a janela
    c.ret(J0, K0, J1, K1, PAPEL)

    # ------------------------------------------------ a claridade: nuvem, chuva e o raio, vistos através do papel
    nuvem, veu = c.ruido(24), c.ruido(6)

    def ceu(p, x, y):
        dentro = ((x > J0) & (x < J1) & (y > K0) & (y < K1))[..., None]
        luz = np.exp(-(((x - 168) / 46) ** 2 + ((y - 40) / 40) ** 2))
        v = (0.50 + 0.50 * luz + 0.07 * nuvem + 0.03 * veu)[..., None]
        q = np.array(cor("#8FA6C0"), np.float32) * (1 - v) + np.array(LUZ, np.float32) * v
        return np.where(dentro, q, p)
    c.mudar(ceu)
    for q in (((170, 9), (163, 24), (171, 30), (160, 48), (168, 54), (152, 82), (157, 86), (146, 116)), ((168, 54), (181, 66), (178, 74), (190, 92)), ((163, 24), (150, 33), (152, 41), (143, 50))):
        g = 2.6 if len(q) > 5 else 1.4
        c.traco(q, g + 3.4, mistura(PAPEL, LUZ, 0.75), 1.6, macio=False)
        c.traco(q, g, (255, 255, 255), 0.7, macio=False)

    # ------------------------------------------------ a treliça da janela
    def ripa(x0, y0, x1, y1, g=2.0):
        c.ret(x0 - (g / 2 if x0 == x1 else 0), y0 - (g / 2 if y0 == y1 else 0), x1 + (g / 2 if x0 == x1 else 0), y1 + (g / 2 if y0 == y1 else 0), MAD)
    for x in (J0 + 12, J0 + 24, J1 - 24, J1 - 12):
        ripa(x, K0, x, K1, 1.7)
    for y in (K0 + 11, K1 - 11):
        ripa(J0, y, J1, y, 1.7)
    for y in (K0 + 27, K0 + 43, K0 + 64, K0 + 80):
        ripa(J0, y, J0 + 24, y, 1.7)
        ripa(J1 - 24, y, J1, y, 1.7)
    for x in (J0 + 44, J0 + 66, J1 - 66, J1 - 44):
        ripa(x, K0, x, K0 + 11, 1.7)
        ripa(x, K1 - 11, x, K1, 1.7)
    for g, t in ((5.2, cor("#3A222A")), (2.2, MAD)):
        c.ret(J0 - g, K0 - g, J1 + g, K0, t)
        c.ret(J0 - g, K1, J1 + g, K1 + g, t)
        c.ret(J0 - g, K0 - g, J0, K1 + g, t)
        c.ret(J1, K0 - g, J1 + g, K1 + g, t)
    vidro = c.im.copy()

    # ------------------------------------------------ o galo de papel: tudo o que é furo deixa ver a janela
    corte = Image.new("L", c.im.size, 0)
    k = ImageDraw.Draw(corte)

    def mais(p, v=255, macia=True):
        k.polygon([(x * S, y * S) for x, y, *_ in (curva(p, True) if macia else p)], fill=v)

    def roda(x, y, r, v=0):
        k.ellipse(((x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S), fill=v)

    def lua(x, y, r, giro, abre=0.62):
        """Meia-lua recortada: o corte mais comum."""
        mais(girar([(-r, 0, 1), (-r * 0.6, -r * 0.62), (0, -r * 0.86), (r * 0.6, -r * 0.62), (r, 0, 1), (r * 0.5, -r * 0.86 * (1 - abre)), (0, -r * 0.86 * (1 - abre) * 1.25), (-r * 0.5, -r * 0.86 * (1 - abre))], x, y, giro), 0)

    def dentes(p, fundo_, passo=2.5):
        """Dentes de serra ao longo de uma linha."""
        q = curva(p)
        anda, alvo = 0.0, passo / 2
        for a, b in zip(q, q[1:]):
            d = math.hypot(b[0] - a[0], b[1] - a[1])
            while d > 0 and alvo <= anda + d:
                e = (alvo - anda) / d
                x, y, ux, uy = a[0] + (b[0] - a[0]) * e, a[1] + (b[1] - a[1]) * e, (b[0] - a[0]) / d, (b[1] - a[1]) / d
                mais([(x - ux * passo * 0.36, y - uy * passo * 0.36), (x + ux * passo * 0.36, y + uy * passo * 0.36), (x + uy * fundo_, y - ux * fundo_)], 0, False)
                alvo += passo
            anda += d

    def flor(x, y, r):
        for i in range(6):
            a = math.tau * i / 6 + 0.26
            mais(girar([(0, -r * 0.34, 1), (r * 0.28, -r * 0.7), (0, -r, 1), (-r * 0.28, -r * 0.7)], x, y, math.degrees(a)), 0)
        roda(x, y, r * 0.17)
    g = lambda *q: [(112 + a * 1.10, 103 - b * 1.10) + tuple(r) for a, b, *r in q]
    P = lambda a, b: g((a, b))[0]
    # cauda em sete penas que se enrolam na ponta
    for q, l in ((((-15, 30), (-30, 25), (-42, 16), (-40, 5)), 6.4), (((-16, 34), (-36, 34), (-50, 26), (-50, 12)), 7.0), (((-15, 38), (-38, 44), (-55, 38), (-56, 23)), 7.2), (((-13, 42), (-34, 54), (-53, 53), (-57, 38)), 7.2),
                 (((-11, 45), (-27, 62), (-47, 67), (-54, 53)), 7.0), (((-8, 47), (-17, 68), (-36, 78), (-47, 67)), 6.6), (((-5, 49), (-7, 70), (-21, 83), (-34, 78)), 6.0)):
        p = bezier(*g(*q), n=30)
        soma = len(p) - 1
        fora, dentro = [], []
        for i, (x, y) in enumerate(p):
            a, b = p[max(0, i - 1)], p[min(soma, i + 1)]
            d = math.hypot(b[0] - a[0], b[1] - a[1]) or 1
            r = l / 2 * (0.42 + 0.58 * math.sin(math.pi * (0.08 + 0.84 * i / soma)))
            fora.append((x - (b[1] - a[1]) / d * r, y + (b[0] - a[0]) / d * r))
            dentro.append((x + (b[1] - a[1]) / d * r, y - (b[0] - a[0]) / d * r))
        mais(fora + dentro[::-1], 255, False)
        roda(p[-1][0], p[-1][1], l * 0.42, 255)
        for i in range(8, soma - 1, 4):                                                       # fileira de gotas no meio de cada pena
            x, y = p[i]
            a, b = p[i - 1], p[i + 1]
            mais(girar([(-1.9, 0, 1), (0, -0.95), (1.7, 0, 1), (0, 0.95)], x, y, math.degrees(math.atan2(b[1] - a[1], b[0] - a[0]))), 0)
    # pernas com espora, em cima de um ramo florido
    for q in (g((-3, 15), (-4, 8), (-3, 0)), g((6, 15), (8, 8), (7, 0))):
        for a, b in zip(q, q[1:]):
            k.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=255, width=int(3.2 * S))
        x, y = q[-1]
        for dx, dy in ((-5.5, 1.2), (0.4, 2.4), (5.8, 1.2)):
            k.line([(x * S, y * S), ((x + dx) * S, (y + dy) * S)], fill=255, width=int(2.2 * S))
    mais(g((-19, 34, 1), (-14, 21), (-3, 13.6), (9, 15), (17.6, 25), (19.6, 38), (18.4, 50), (20.6, 60), (17.6, 67), (10.4, 68), (4.6, 62), (1.4, 52), (-6, 45.4), (-16, 42, 1)))
    mais(g((4.4, 64, 1), (0.6, 71), (5.2, 70.6, 1), (4.6, 78), (9.6, 73.4, 1), (12.4, 80, 1), (15.0, 73, 1), (20.6, 76.4), (19.6, 69.4, 1), (23, 69), (19.4, 64, 1)))
    mais(g((18.8, 64.6, 1), (28.6, 60.6, 1), (19.4, 57.6, 1)), 255, False)
    mais(g((14.6, 57, 1), (13.6, 49), (17, 45), (21.4, 48.6), (19.8, 57, 1)))
    roda(*P(13.4, 62.4), 2.3)
    roda(*P(13.8, 62.4), 1.05, 255)
    lua(*P(17.4, 50.6), 1.9, 180)
    for a, b in ((7.2, 71.4), (12.2, 72.6), (17, 71)):
        mais(girar([(0, -2.4, 1), (0.9, 0), (0, 1.4, 1), (-0.9, 0)], *P(a, b), 0), 0)
    dentes(g((3.6, 58.4), (8.4, 55.0), (13.6, 54.6)), 2.7, 2.6)
    dentes(g((0.4, 51.6), (7.4, 47.4), (16.4, 46.6)), 2.9, 2.6)
    dentes(g((-4.4, 45.6), (5.6, 40.4), (17.4, 38.6)), 3.0, 2.6)
    for a, b, r_, gi in ((14.8, 33.4, 2.6, 118), (14, 27.4, 2.6, 135), (10.2, 21.6, 2.6, 160), (3.6, 18.2, 2.6, 184), (-3.4, 18.6, 2.5, 204), (-9.4, 22.6, 2.4, 222)):
        lua(*P(a, b), r_, gi)
    flor(*P(1.6, 29.6), 7.2)                                                                  # a asa: uma flor e o risco que a separa do corpo
    q = curva(g((-15, 34), (-7, 38.6), (4, 38.8), (11, 32), (8.4, 23.6), (-1, 21.0), (-9, 25)))
    for a, b in zip(q, q[1:]):
        k.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=0, width=int(1.25 * S))
    for a, b in ((-11.6, 30.6), (-9.6, 34.2), (-7.0, 27.6)):
        lua(*P(a, b), 2.0, 250)
    # o ramo de ameixeira
    ramo = curva([(64, 108), (84, 104.6), (108, 107), (132, 103.6), (152, 98), (163, 88)])
    for a, b in zip(ramo, ramo[1:]):
        k.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=255, width=int(2.9 * S))
    for q in (((140, 101), (146, 108), (156, 109)), ((82, 105), (76, 98), (70, 97)), ((156, 95), (166, 97), (172, 93))):
        w = curva(q)
        for a, b in zip(w, w[1:]):
            k.line([(a[0] * S, a[1] * S), (b[0] * S, b[1] * S)], fill=255, width=int(2.0 * S))
    for x, y, r in ((163, 84, 6.6), (173, 92, 5.0), (157, 109, 4.8), (69, 95.6, 5.4), (63, 107.4, 4.4), (150, 92.4, 4.2)):
        for i in range(5):
            a = math.tau * i / 5 - math.pi / 2
            roda(x + math.cos(a) * r * 0.56, y + math.sin(a) * r * 0.56, r * 0.46, 255)
        for i in range(5):
            a = math.tau * i / 5 - math.pi / 2
            roda(x + math.cos(a) * r * 0.56, y + math.sin(a) * r * 0.56, r * 0.17)
        roda(x, y, r * 0.24)
    m = np.asarray(corte, dtype=np.float32) / 255
    sombra = np.roll(np.roll(m, int(1.3 * S), 0), int(-1.2 * S), 1)
    chao = np.asarray(vidro, dtype=np.float32)
    fibra, claro = c.ruido(1.1), c.ruido(30)
    chao = chao * (1 - 0.34 * np.clip(sombra - m, 0, 1))[..., None]
    x, y = c.grade()
    luz = np.exp(-(((x - 168) / 60) ** 2 + ((y - 42) / 54) ** 2))
    tinta = np.array(VERM, np.float32) * (0.76 + 0.42 * luz + 0.04 * fibra + 0.05 * claro)[..., None] + (luz * 26)[..., None]
    c.im.paste(Image.fromarray(np.clip(chao * (1 - m[..., None]) + tinta * m[..., None], 0, 255).astype(np.uint8)))

    # ------------------------------------------------ o quarto: peitoril, vaso, e o galo de verdade de boca fechada
    c.ret(0, K1 + 7, L, A, cor("#1D141F"))
    c.ret(14, K1 + 5.2, L - 14, K1 + 10, cor("#4A2C33"))
    c.ret(14, K1 + 5.2, L - 14, K1 + 6.2, cor("#9DB0C6"))
    BORDA = cor("#A9C0DA")
    h = lambda *q: [(196 - a * 1.0, 152 - b * 1.0) + tuple(r) for a, b, *r in q]
    corpo = h((-34, -6, 1), (-26, 14), (-14, 24), (-3, 30), (5, 42), (9, 52), (15, 55), (20.6, 51), (21, 45), (20, 37), (23, 26), (21, 10), (14, -6, 1))
    crista = h((7.6, 50, 1), (4.4, 56), (8.6, 56.2, 1), (8.8, 62), (12.8, 58, 1), (16.0, 62.6), (17.4, 56.4, 1), (21.4, 57), (19.6, 51, 1))
    cauda = [h((-20, 18), (-30, 32), (-42, 34), (-50, 22)), h((-24, 14), (-36, 22), (-46, 20), (-52, 8)), h((-15, 23), (-22, 40), (-34, 46), (-44, 38))]
    for q in cauda:                                                                            # a claridade da janela bate na beirada dele
        c.pluma(q, 8.6, BORDA, None, fina=2)
    c.forma([(x - 0.9, y - 0.8) + tuple(r) for x, y, *r in corpo], BORDA)
    c.forma([(x - 0.7, y - 0.8) + tuple(r) for x, y, *r in crista], cor("#E0707A"))
    for q in cauda:
        c.pluma([(x + 0.7, y + 0.9) for x, y in q], 7.6, cor("#16111C"), None, fina=1.6)
    c.forma(corpo, cor("#1B1522"))
    c.forma(crista, cor("#6E1C28"))
    c.forma(h((20.4, 50.6, 1), (30, 47.4, 1), (20.6, 45.4, 1)), cor("#C99A4A"), False)
    c.traco(h((20.8, 48), (29, 47.4)), 0.6, cor("#3A2618"), macio=False)
    c.forma(h((18, 45, 1), (16.8, 38.6), (20, 36.6), (22.6, 40), (21, 45, 1)), cor("#7A2230"))
    c.bola(*h((14.8, 50))[0], 2.7, tinta=cor("#F2F7FF"))
    c.bola(*h((16.0, 50.2))[0], 1.5, tinta=cor("#1B1522"))
    c.bola(*h((16.6, 50.9))[0], 0.5, tinta=(255, 255, 255))
    for i in range(4):
        c.traco(h((4 + i * 2.6, 36 - i * 3.6), (10 + i * 2.2, 31 - i * 3.4), (19, 31.6 - i * 3.0)), 0.5, cor("#4C5A74"))
    # vaso com um galho
    c.forma([(24, 128, 1), (21, 119), (25, 111), (31, 109), (37, 111), (41, 119), (38, 128, 1)], cor("#3B566E"))
    c.forma([(24.6, 124), (23.4, 118), (27, 112), (29, 112), (25.4, 118), (26.6, 124)], cor("#8DB2CB"))
    for y in (114.6, 121.4):
        c.traco([(24.4 - (y > 118) * 1.6, y), (31, y + 1.6), (37.6 + (y > 118) * 1.6, y)], 0.8, cor("#C8DCE8"))
    c.ret(27, 105.6, 35, 109.6, cor("#2F475C"))
    c.traco([(30, 106), (22, 88), (14, 74), (15, 58)], 1.7, cor("#0E0B12"))
    c.traco([(22, 88), (11, 86), (7, 78)], 1.2, cor("#0E0B12"))
    for x, y in ((15, 57), (12, 70), (7, 77), (18, 80), (20, 66)):
        for i in range(5):
            a = math.tau * i / 5
            c.bola(x + math.cos(a) * 1.7, y + math.sin(a) * 1.7, 1.35, tinta=cor("#E9B7C3"))
        c.bola(x, y, 0.9, tinta=cor("#B0455A"))
    # um clarão frio que entra pelo quarto
    c.mudar(lambda p, x, y: p + (np.clip(1 - np.abs(x - 110 - (y - 116) * 0.4) / 92, 0, 1) * np.clip((y - K1 - 6) / 10, 0, 1) * 16)[..., None] * np.array((0.7, 0.85, 1.1), np.float32))
    return c.salvar("faisca", 60)


# ---------------------------------------------------------------------------------------------- Brasil: a cozinha que espera

@folha
def terreiro():
    """Xilogravura: preto no papel creme, com a marca da goiva, e um vermelho só. Todo mundo espera o galo, e o galo espera o café."""
    PAPEL, PRETO, VERM = cor("#EFE0BE"), cor("#1B1614"), cor("#CB2A1E")
    c = Chapa(PAPEL, 51)

    def preto(p, macia=True):
        c.forma(p, PRETO, macia)

    def goiva(p, g=0.85, macio=True, tinta=PAPEL):
        """Um corte: entra fino, engorda e sai fino."""
        c.traco(p, g * 0.35, tinta, g * 0.25, macio=macio, barriga=g * 0.75)

    def risca(x0, y0, x1, y1, passo, g=0.7, torto=0.5, tinta=PAPEL):
        """Cortes deitados, um embaixo do outro, com falhas."""
        y = y0
        while y < y1:
            x = x0 + c.r.uniform(0, 4)
            while x < x1 - 3:
                l = c.r.uniform(7, 20)
                goiva([(x, y + c.r.uniform(-torto, torto)), (min(x1, x + l), y + c.r.uniform(-torto, torto))], g, False, tinta)
                x += l + c.r.uniform(1.4, 3.4)
            y += passo
    # restos de goiva no papel, em volta das figuras
    for _ in range(150):
        x, y = c.r.uniform(8, L - 8), c.r.uniform(8, 122)
        goiva([(x, y), (x + c.r.uniform(3, 7), y + c.r.uniform(-0.6, 0.6))], 0.5, False, PRETO)
    CH = 126
    # chão de tábua
    c.ret(4, CH, L - 4, A - 4, PRETO)
    risca(6, CH + 3.6, L - 6, A - 5, 4.1, 0.8)
    for x in (40, 88, 131, 170, 209):
        goiva([(x, CH + 1), (x - 4, A - 5)], 0.7, False)

    # ------------------------------------------------ a janela com a noite e a lua cheia: um vão só, com as duas folhas abertas
    c.ret(23, 11, 53, 43, PRETO)
    c.contorno([(25, 13), (51, 13), (51, 41), (25, 41)], 0.8, PAPEL, False)
    c.bola(42, 22.6, 5.6, tinta=PAPEL)
    for a in range(0, 360, 30):
        r = math.radians(a + 8)
        goiva([(42 + math.cos(r) * 6.9, 22.6 + math.sin(r) * 6.9), (42 + math.cos(r) * 9.0, 22.6 + math.sin(r) * 9.0)], 0.6, False)
    for x, y in ((28, 17), (31, 23), (28, 29), (35, 32), (48, 33), (29.4, 35), (43, 35.6)):
        goiva([(x - 1.0, y + 0.6), (x + 1.0, y - 0.6)], 1.0, False)
    goiva([(26, 40), (33, 36.8), (40, 39), (50, 36.6)], 0.8)
    for x0, x1 in ((13, 22), (54, 63)):
        c.poli([(x0, 11 + (x0 < 23) * 2.4), (x1, 11 + (x0 > 23) * 2.4), (x1, 43 - (x0 > 23) * 2.4), (x0, 43 - (x0 < 23) * 2.4)], PRETO)
        for k in range(3):
            goiva([(x0 + 2 + k * 2.4, 16), (x0 + 2 + k * 2.4, 38.6)], 0.8, False)
    c.ret(20, 43, 56, 46, PRETO)

    # ------------------------------------------------ o lampião, entre a mesa e o poleiro
    X, Y = 146, 25
    c.traco([(X, 4), (X, Y - 12)], 0.9, PRETO, macio=False)
    preto([(X - 6, Y - 6, 1), (X - 2.6, Y - 12.4, 1), (X + 2.6, Y - 12.4, 1), (X + 6, Y - 6, 1)], False)
    preto([(X - 4.8, Y - 6, 1), (X - 6, Y + 1), (X - 4, Y + 6.4, 1), (X + 4, Y + 6.4, 1), (X + 6, Y + 1), (X + 4.8, Y - 6, 1)])
    c.forma([(X - 3.1, Y - 4.6, 1), (X - 4, Y + 1), (X - 2.6, Y + 5, 1), (X + 2.6, Y + 5, 1), (X + 4, Y + 1), (X + 3.1, Y - 4.6, 1)], PAPEL)
    c.forma([(X, Y - 3.8, 1), (X - 2, Y + 1.2), (X, Y + 4.4), (X + 2, Y + 1.2)], VERM)
    preto([(X - 6.4, Y + 6, 1), (X + 6.4, Y + 6, 1), (X + 4.8, Y + 9, 1), (X - 4.8, Y + 9, 1)], False)
    for a in list(range(-28, 30, 14)) + list(range(152, 210, 14)):
        r = math.radians(a)
        goiva([(X + math.cos(r) * 10.4, Y + math.sin(r) * 10.4), (X + math.cos(r) * 16.4, Y + math.sin(r) * 16.4)], 1.3, False, PRETO)

    # ------------------------------------------------ quem espera, atrás da mesa
    MESA = 88
    # a menina do meio, com as duas mãos no rosto
    preto([(88, MESA, 1), (89, 78), (95, 71), (105, 69), (115, 71), (121, 78), (122, MESA, 1)])
    for k in range(5):
        goiva([(92 + k * 6.4, MESA - 1), (93.6 + k * 5.6, 76)], 1.0, False)
    preto([(91.6, 57), (92, 48), (98, 42.6), (105, 41.4), (112, 42.6), (118, 48), (118.4, 57), (115, 67), (105, 71.6), (95, 67)])
    c.forma([(94.6, 57), (95.4, 51.6), (100, 49.4), (105, 50.6, 1), (110, 49.4), (114.6, 51.6), (115.4, 57), (112.4, 65), (105, 69), (97.6, 65)], PAPEL)
    for v in (-1, 1):                                                                      # olho quase fechado, sobrancelha caída, trança
        x = 105 + 4.9 * v
        c.traco([(x - 2.4, 57.4), (x, 58.8), (x + 2.4, 57.4)], 1.0, PRETO)
        c.traco([(x - 2.0, 60.4), (x, 61.0), (x + 2.0, 60.4)], 0.45, PRETO)
        c.traco([(x - 2.4 * v, 53.4), (x + 2.6 * v, 54.6)], 0.8, PRETO)
        for i in range(4):
            c.bola(105 + (14.4 + i * 1.1) * v, 58 + i * 5.0, 2.9, 3.0, tinta=PRETO)
            goiva([(105 + (13 + i * 1.1) * v, 57 + i * 5.0), (105 + (15.6 + i * 1.1) * v, 59 + i * 5.0)], 0.7, False)
        c.poli([(105 + 17 * v, 76), (105 + 20.4 * v, 80), (105 + 16 * v, 80)], VERM)
        # antebraço e mão que amassa a bochecha
        c.traco([(105 + 16.4 * v, MESA + 0.6), (105 + 11.4 * v, 68)], 6.6, PRETO, 5.6, macio=False)
        c.bola(105 + 10.8 * v, 64.6, 4.5, 4.9, tinta=PRETO)
        c.traco([(105 + 16.4 * v, MESA + 0.6), (105 + 11.4 * v, 68)], 4.6, PAPEL, 3.6, macio=False)
        c.bola(105 + 10.8 * v, 64.6, 3.4, 3.8, tinta=PAPEL)
        for k in range(3):
            c.traco([(105 + (8.6 + k * 1.7) * v, 61.6), (105 + (9.2 + k * 1.3) * v, 65.4)], 0.55, PRETO, macio=False)
    c.traco([(104.6, 58), (103.8, 62), (105.4, 62.4)], 0.6, PRETO)
    c.traco([(102.4, 65.6), (105, 65.0), (107.6, 65.6)], 0.8, PRETO)
    for k in range(-3, 4):
        goiva([(105 + k * 0.5, 42.6), (105 + k * 3.4, 48.6 + abs(k) * 0.3)], 0.6)

    # ------------------------------------------------ a mesa
    c.ret(56, MESA, 158, MESA + 4.6, PRETO)
    goiva([(58, MESA + 2), (102, MESA + 1.8)], 0.9, False)
    goiva([(106, MESA + 2), (156, MESA + 2.2)], 0.9, False)
    for x in (62, 146):
        c.ret(x, MESA + 4.6, x + 6, CH, PRETO)
        goiva([(x + 2.4, MESA + 8), (x + 2.6, CH - 3)], 1.1, False)
    for i in range(16):                                                                    # renda na beira da toalha
        x = 57 + i * 6.3
        c.forma([(x, MESA + 4.4, 1), (x + 3.15, MESA + 10.4), (x + 6.3, MESA + 4.4, 1)], VERM)
        c.contorno([(x, MESA + 4.4), (x + 3.15, MESA + 10.8), (x + 6.3, MESA + 4.4)], 0.6, PRETO, False)
        c.bola(x + 3.15, MESA + 6.6, 0.8, tinta=PAPEL)

    # ------------------------------------------------ de um lado, o avô de perfil, queixo na mão
    h = lambda *q: [(47 + a, 108 - b) + tuple(r) for a, b, *r in q]
    c.ret(28, 108, 60, 111, PRETO)                                                         # banco
    for x in (31, 54):
        c.ret(x, 110, x + 3.4, CH, PRETO)
    preto(h((-13, 0, 1), (-14.6, 14), (-10, 27), (-2, 32), (6, 29), (9.6, 18), (10.6, 0, 1)))
    for k in range(6):
        goiva(h((-11 + k * 3.4, 2), (-11.6 + k * 3.2, 14), (-7.6 + k * 2.2, 26)), 1.1)
    for q, g in ((h((2, 2), (15, 0), (18.4, -9), (18, -18)), 8.6), (h((18, -17.4), (23, -17.4)), 4.4)):   # perna e pé
        c.traco(q, g, PRETO, g * 0.8)
    goiva(h((4, 3), (15, 1.4), (19.4, -8)), 1.0)
    preto(h((-7, 33), (-8, 42), (-3, 50), (5, 51), (10.8, 47), (11.6, 42.6, 1), (15.2, 38.6, 1), (11.6, 37.4, 1), (11.8, 34.2), (9.4, 30), (2, 29)))
    c.forma(h((0.4, 47.4, 1), (9.4, 46.6), (10.4, 42.4, 1), (13.0, 39.2, 1), (10.4, 38.6, 1), (10.4, 34.6), (8.4, 31.6), (3, 32), (0, 38)), PAPEL)
    c.traco(h((5.6, 42.2), (7.8, 41.0), (9.8, 41.6)), 0.9, PRETO)                              # olho de sono
    c.traco(h((5.2, 44.8), (7.6, 45.0), (9.6, 44.2)), 1.2, PRETO)
    c.traco(h((7.4, 35.4), (10.0, 36.0)), 0.8, PRETO)
    c.forma(h((6.4, 37.0, 1), (11.8, 37.6, 1), (10.4, 36.0), (7, 34.6)), PRETO)                  # bigode
    c.traco(h((3.0, 38.6), (3.6, 36.4), (2.2, 35.8)), 0.7, PRETO)                              # orelha
    preto(h((-12, 46.4, 1), (-7.6, 48), (-5.4, 57), (2, 58.6), (8.4, 56), (10, 49.4), (17, 48.4, 1), (10, 46.2), (0, 46)))   # chapéu
    c.traco(h((-6.4, 49.4), (2, 48.8), (9.6, 50)), 1.5, VERM)
    for k in range(3):
        goiva(h((-3.6 + k * 4, 52.6), (-2.6 + k * 3.8, 56.4)), 0.8, False)
    for q, g0, g1, tinta in ((h((1, 25), (9, 18), (17.4, 20.4)), 8.4, 7.0, PAPEL), (h((1, 25), (9, 18), (17.4, 20.4)), 6.8, 5.4, PRETO), (h((17.6, 20.0), (12.4, 31.4)), 6.8, 6.4, PRETO), (h((17.6, 20.4), (12.6, 31.4)), 4.8, 4.2, PAPEL)):
        c.traco(q, g0, tinta, g1)
    goiva(h((3, 24), (10, 19.6), (15.4, 21.0)), 0.9)
    for k in range(3):
        c.traco(h((13.8 - k * 1.5, 33.0 - k * 0.2), (14.2 - k * 1.3, 29.6)), 0.5, PRETO, macio=False)

    # ------------------------------------------------ do outro, a moça que já dormiu em cima do braço
    m = lambda *q: [(158 - a, 108 - b) + tuple(r) for a, b, *r in q]
    c.ret(146, 108, 178, 111, PRETO)
    for x in (149, 172):
        c.ret(x, 110, x + 3.4, CH, PRETO)
    preto(m((-14, 0, 1), (-15, 12), (-9, 24), (2, 29.6), (12, 29), (16, 22), (8, 14), (9, 0, 1)))
    for k in range(6):
        goiva(m((-11.4 + k * 3.2, 2), (-12 + k * 3.2, 13), (-5.6 + k * 2.6, 23.4)), 1.1)
    for q, g in ((m((0, 2), (13, 0), (15.6, -9), (15, -18)), 8.2), (m((15, -17.4), (20, -17.4)), 4.2)):
        c.traco(q, g, PRETO, g * 0.8)
    goiva(m((2, 3), (13, 1.4), (16.8, -8)), 1.0)
    preto(m((3, 30), (5, 38.6), (12, 42.6), (20, 41.4), (25, 36), (25.6, 29), (22, 23.6), (12, 22.6), (5, 24)))      # cabelo
    c.bola(158 - 3.4, 108 - 37.4, 5.0, tinta=PRETO)                                            # coque
    goiva(m((0, 39), (3.4, 40.6), (6.4, 38.6)), 0.8)
    goiva(m((1, 36), (3.4, 37.4), (6, 35.6)), 0.8)
    rosto = m((13, 37.0, 1), (20.6, 38), (24.2, 34), (26.2, 30.6, 1), (23.8, 29.8, 1), (23, 25.6), (17, 23.6), (12.4, 27))
    preto(rosto)                                                                             # rosto escuro: os traços são cortes claros
    c.contorno(rosto, 0.9, PAPEL)
    c.traco(m((17.2, 33.4), (19.8, 32.0), (22.4, 33.2)), 1.1, PAPEL)
    c.traco(m((17.2, 36.0), (19.8, 36.4), (22, 35.6)), 0.8, PAPEL)
    c.traco(m((20.0, 27.4), (22.6, 27.8)), 0.9, PAPEL)
    c.traco(m((15.4, 30.4), (17.2, 29.0), (19.2, 29.2)), 0.7, PAPEL)
    for k in range(4):
        goiva(m((6 + k * 2.2, 26 + k * 0.6), (7 + k * 2.0, 33), (10 + k * 2.4, 39.4)), 0.7)
    c.traco(m((3, 24), (12, 21.4), (27, 21.6), (33, 21.6)), 6.6, PAPEL, 4.8)
    c.traco(m((3, 24), (12, 21.4), (27, 21.6), (33, 21.6)), 5.4, PRETO, 3.6)
    goiva(m((6, 23.6), (14, 22), (30, 22.2)), 0.9)
    # canecas vazias e o pão
    for x in (76.5, 126):
        preto([(x, MESA, 1), (x - 0.8, MESA - 7.6, 1), (x + 7.4, MESA - 7.6, 1), (x + 6.6, MESA, 1)], False)
        c.traco([(x + 7, MESA - 6), (x + 10, MESA - 5.6), (x + 9.6, MESA - 2.4), (x + 6.8, MESA - 2)], 0.9, PRETO)
        goiva([(x + 1.6, MESA - 6), (x + 2, MESA - 1.4)], 1.0, False)
        goiva([(x + 0.4, MESA - 6.8), (x + 6.2, MESA - 6.8)], 0.7, False)

    # ------------------------------------------------ o fogão de barro, o fogo e o bule
    c.forma([(181, CH, 1), (182, 101, 1), (227, 101, 1), (228, CH, 1)], PRETO)
    c.ret(178, 98, 230, 102, PRETO)
    goiva([(180, 100), (228, 100.2)], 0.9, False)
    c.forma([(192, CH, 1), (192, 115), (199, 108.6), (206, 115), (206, CH, 1)], PAPEL)
    c.forma([(193.4, CH, 1), (194, 119), (196.6, 121, 1), (199, 111, 1), (201.6, 120, 1), (204, 117), (204.8, CH, 1)], VERM)
    c.traco([(192.4, CH - 1), (205.6, CH - 3)], 2.2, PRETO, macio=False)
    c.traco([(192.6, CH - 3.4), (205.4, CH - 0.8)], 2.0, PRETO, macio=False)
    for y, q in ((106.6, (184, 190)), (106.6, (209, 226)), (112, (184, 189)), (112, (210, 226)), (117.6, (184, 189)), (117.6, (210, 226)), (122.6, (184, 189)), (122.6, (210, 226))):
        goiva([(q[0], y), (q[1], y + 0.3)], 0.9, False)
    b = lambda *q: [(205 + a, 98 - e) + tuple(r) for a, e, *r in q]
    preto(b((-8.6, 0, 1), (-7.6, 9), (-4.4, 16.4, 1), (4.4, 16.4, 1), (7.6, 9), (8.6, 0, 1)))
    preto(b((-6.8, 4, 1), (-12.4, 9), (-16.4, 15.4, 1), (-13.4, 15.4, 1), (-9.4, 11), (-5.6, 10, 1)))
    preto(b((-5, 16.6, 1), (0, 20.4), (5, 16.6, 1)))
    c.bola(205, 98 - 20.8, 1.3, tinta=PRETO)
    c.traco(b((4.6, 14.6), (12.4, 14.4), (12, 5.6), (7.6, 4.4)), 1.8, PRETO)
    goiva(b((-4.6, 2), (-3.8, 9), (-1.8, 14.6)), 1.4)
    goiva(b((-0.6, 2), (0, 8)), 0.9, False)
    goiva(b((-4.4, 16.2), (4.2, 16.2)), 0.7, False)
    for q in ([(190, 80), (186.4, 75), (189, 70), (185.4, 64.6)], [(194.4, 78), (192, 74), (194.6, 70)]):
        c.traco(q, 1.5, PRETO, 0.4, barriga=0.7)

    # ------------------------------------------------ no poleiro, o galo: um olho meio aberto, de olho no bule
    c.ret(166, 58, 230, 61.4, PRETO)
    goiva([(168, 59.6), (196, 59.4)], 0.9, False)
    goiva([(200, 59.8), (228, 59.6)], 0.9, False)
    for x in (171, 224):
        c.traco([(x, 58), (x - 2 if x < 200 else x + 2, 4)], 1.3, PRETO, macio=False)
    g = lambda *q: [(195 - a * 0.98, 58 - e * 0.98) + tuple(r) for a, e, *r in q]
    for q in (((-10, 16), (-24, 22), (-31, 14), (-29, -4)), ((-10, 19), (-24, 30), (-34, 22), (-33.6, 4)), ((-9, 22), (-22, 37), (-34, 33), (-36, 14)), ((-10, 13), (-20, 14), (-25, 6), (-23, -8))):
        w = g(*q)
        c.pluma(w, 7.4, PRETO, PAPEL, None, fina=1.4)
        goiva(bezier(*w, n=16)[3:-2], 1.0, False)
    preto(g((-14, 14, 1), (-10, 4), (0, 0), (10, 2), (16.6, 11), (17.4, 22), (18.6, 31), (17, 38), (10.6, 40.6), (4.6, 37), (2.4, 29), (-4, 23.6), (-12, 22, 1)))
    c.forma(g((5.6, 37.6, 1), (1.4, 41), (4.4, 42.6, 1), (3.6, 47), (8.2, 44.6, 1), (10.6, 48.6), (13, 44.4, 1), (17.6, 46), (16.8, 39.4, 1)), VERM)   # crista tombada
    c.contorno(g((5.6, 37.6, 1), (1.4, 41), (4.4, 42.6, 1), (3.6, 47), (8.2, 44.6, 1), (10.6, 48.6), (13, 44.4, 1), (17.6, 46), (16.8, 39.4, 1)), 0.7, PRETO)
    preto(g((16.6, 36.6, 1), (24.8, 32.0, 1), (17, 30.6, 1)), False)
    goiva(g((17.6, 33.4), (23.4, 32.4)), 0.6, False)
    c.forma(g((14.4, 30.6, 1), (13.6, 24.4), (16.8, 22.6), (18.8, 26), (18, 30.6, 1)), VERM)
    c.bola(*g((12.6, 35.0))[0], 2.7, tinta=PAPEL)
    c.forma(g((9.4, 35.2, 1), (12.4, 38.8), (15.9, 35.2, 1)), PRETO)                             # a pálpebra desce até a metade
    c.bola(*g((13.4, 34.3))[0], 1.05, 0.9, tinta=PRETO)
    c.traco(g((9.8, 35.2), (15.6, 35.2)), 0.7, PAPEL, macio=False)
    for k in range(4):
        for j in range(4 - (k == 0)):
            a, e = 13.6 - k * 3.5 - j * 0.4, 25.6 - j * 5.4 + k * 0.4
            goiva(g((a + 1.7, e + 1.4), (a, e - 0.6), (a - 1.7, e + 1.2)), 0.9)
    goiva(g((-12, 18), (-3, 20), (5, 14), (2, 6), (-7, 7)), 1.1)
    for k in range(3):
        goiva(g((-9.6 + k * 3.6, 16.4 - k * 0.5), (-8.4 + k * 3.4, 10)), 0.9, False)
    for a in (-1, 5):
        for dx in (-1.9, 0, 1.9):
            c.traco(g((a + dx * 0.4, 1), (a + dx, -2.4)), 1.3, PRETO, 0.8, macio=False)

    # moldura torta, de tábua cortada à mão
    beira = 4
    c.ret(0, 0, L, beira, PAPEL); c.ret(0, A - beira, L, A, PAPEL); c.ret(0, 0, beira, A, PAPEL); c.ret(L - beira, 0, L, A, PAPEL)
    q = [(3.4, 3.8), (60, 3.0), (118, 3.9), (180, 3.2), (L - 3.2, 3.8), (L - 3.8, 52), (L - 3.1, 100), (L - 3.7, A - 3.4), (170, A - 3.9), (110, A - 3.1), (52, A - 3.8), (3.8, A - 3.2), (3.1, 98), (3.9, 48)]
    c.traco(q + [q[0]], 2.0, PRETO, macio=False)
    # a tinta falha um pouco, e o papel tem fibra
    falha, fibra, mancha = c.ruido(0.8), c.ruido(0.7), c.ruido(17)

    def imprime(p, x, y):
        escuro = (p.sum(axis=2) < 200)
        v = np.where(escuro, np.where(falha + 0.35 * mancha > 0.78, 1, 0), 0)[..., None]
        q = p * (1 - v * 0.55) + np.array(PAPEL, np.float32) * v * 0.55
        return q * (1 + np.where(escuro, 0, 0.03 * fibra + 0.035 * mancha))[..., None]
    c.mudar(imprime)
    return c.salvar("terreiro", 72)


# ---------------------------------------------------------------------------------------------- o final: a roda dos galos

LARG, ALTO = L / 6, A / 4          # um quadro da roda


def galo(x, y, e, v, cauda=5, peito=0.0, abre=1.0):
    """As partes de um galo que canta, para cada arte pintar do seu jeito. (x, y) = onde pisa; v = 1 olha para a direita. cauda = quantas penas."""
    g = lambda q: [(x + a * e * v, y - b * e) + tuple(r) for a, b, *r in q]
    partes = {
        "corpo": g([(-12, 21, 1), (-10, 11), (-1, 6.6), (8, 8.6), (13 + peito, 17), (13.4 + peito, 26), (15.4, 33), (14.6, 38.4), (9.6, 40), (5, 36.6), (2.6, 29), (-3, 24.6), (-10, 25, 1)]),
        "asa": g([(-10, 21.6, 1), (-3, 23.4), (5, 20.4), (7, 14.6), (0, 11.6), (-7.6, 14)]),
        "crista": g([(6.4, 38, 1), (4.0, 42), (7.4, 42, 1), (7.4, 46.4), (10.6, 43.4, 1), (13.0, 47.0), (14.2, 42.6, 1), (17.4, 43.4), (15.8, 37.8, 1)]),
        "bico": (g([(15.0, 37.6, 1), (22.6, 40.2 + abre, 1), (15.6, 34.6, 1)]), g([(15.4, 34.4, 1), (21.6, 32.0 - abre, 1), (14.6, 31.6, 1)])),
        "barbela": g([(12.6, 32.4, 1), (12.4, 27.4), (15.4, 26.4), (16.6, 29.6), (15.4, 32.6, 1)]),
        "olho": g([(11.8, 36.2)])[0],
        "pernas": (g([(0, 7.6), (-0.6, 3.6), (0.4, 0)]), g([(6, 8.6), (6.6, 4), (6, 0)])),
        "pes": [g([(a, 0.4), (a + d, -0.4)]) for a in (0.4, 6) for d in (-3.2, 0.6, 3.4)],
        "gola": [g([(4.4 - k * 1.9, 33.6 - k * 4.0), (9, 31.0 - k * 4.2), (14.4 + peito * 0.6, 31.6 - k * 4.4)]) for k in range(3)],
        "cauda": [g(q) for q in ([(-10, 18), (-18, 16), (-23, 9), (-21, 2)], [(-11, 20), (-23, 20), (-29, 12), (-28, 3)], [(-11, 22), (-26, 26), (-33, 19), (-33, 9)], [(-10, 24), (-24, 33), (-33, 29), (-35, 18)], [(-8, 25), (-19, 39), (-30, 39), (-34, 29)],
                                 [(-6, 26), (-11, 42), (-22, 46), (-29, 40)])[:cauda]],
    }
    return partes


@folha
def final():
    """Uma manta de dezesseis galos em volta do sol que nasce. Cada um canta na arte da sua terra, e o canto passa de um para o outro."""
    c = Chapa(cor("#1E1A22"), 61)
    P = {k: cor(v) for k, v in dict(preto="#1C1512", creme="#F1E2C2", verm="#C6352B", ouro="#E7A62E", azul="#2B5F96", verde="#46815A", ceu="#8CC1CF", terra="#A85A33", rosa="#DB7C8B", noite="#1F2B45").items()}

    def pinta(g, corpo, cauda, asa=None, crista=P["verm"], bico=P["ouro"], perna=None, olho=(P["creme"], P["preto"]), gola=None, fio=None, larg=5.2, e=0.74, g_fio=0.8, g_gola=1.9, entre=None):
        """O jeito comum; as artes mais diferentes fazem o seu."""
        perna = perna or bico
        for i, q in enumerate(g["cauda"]):
            t = cauda[i % len(cauda)]
            if fio:
                c.pluma(q, larg * e + g_fio * 1.6, fio, None, fina=1.0)
            c.pluma(q, larg * e, t, None, fina=0.6)
            if entre:                                                                        # um fio claro separa uma pena da outra
                c.traco(bezier(*q, n=12)[2:-1], 0.7, entre, macio=False)
        for q in g["pernas"]:
            c.traco(q, 1.7, perna)
        for q in g["pes"]:
            c.traco(q, 1.2, perna, 0.8, macio=False)
        for nome, t in (("corpo", corpo), ("crista", crista), ("barbela", crista)):
            c.forma(g[nome], t)
            if fio:
                c.contorno(g[nome], g_fio, fio)
        for q in g["bico"]:
            c.forma(q, bico, False)
            if fio:
                c.contorno([r[:2] for r in q], g_fio * 0.8, fio, False)
        if asa:
            c.forma(g["asa"], asa)
            if fio:
                c.contorno(g["asa"], g_fio * 0.9, fio)
        for q, t in zip(g["gola"], gola or ()):
            c.traco(q, g_gola, t)
        x, y = g["olho"]
        c.bola(x, y, 1.45, tinta=olho[0])
        c.bola(x, y, 0.75, tinta=olho[1])

    # ------------------------------------------------ as dezesseis artes; cada uma recebe o canto do quadro e para onde o galo olha
    def fundo(x, y, t):
        c.ret(x, y, x + LARG, y + ALTO, t)

    def grego(x, y, v):
        fundo(x, y, cor("#D0702F"))
        for i in range(8):
            c.poli([(x + i * 5, y + ALTO), (x + i * 5 + 2.5, y + ALTO - 4.4), (x + i * 5 + 5, y + ALTO)], P["preto"])
        c.ret(x, y + ALTO - 5.6, x + LARG, y + ALTO - 4.8, P["preto"])
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 6, 0.62, v)
        pinta(g, P["preto"], [P["preto"]], cor("#8E2A22"), cor("#8E2A22"), P["preto"], olho=(cor("#D0702F"), P["preto"]), gola=[cor("#D0702F")] * 0, fio=cor("#D0702F"), g_fio=0.5)
        for q in g["gola"][1:]:
            c.traco(q, 0.6, cor("#D0702F"))

    def japones(x, y, v):
        for i in range(12):
            c.ret(x, y + i * ALTO / 12, x + LARG, y + (i + 1) * ALTO / 12, mistura(cor("#3F6F9C"), cor("#F0E6CC"), min(1, i / 7)))
        for k in range(3):
            c.traco([(x - 1 + i * 4.2, y + ALTO - 5 + k * 2.6 + (i % 2) * 1.5) for i in range(11)], 1.5, (cor("#24538A"), cor("#8DB8CF"), cor("#24538A"))[k])
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 5.4, 0.62, v)
        pinta(g, cor("#F7F1E2"), [cor("#20365E")], cor("#D9E4E4"), P["verm"], cor("#D89B45"), fio=cor("#20365E"), g_fio=0.6, olho=(cor("#F7F1E2"), cor("#20365E")), entre=cor("#8DB8CF"))

    def egipcio(x, y, v):
        fundo(x, y, cor("#DDBB7C"))
        for i in range(8):
            c.ret(x + i * 4.9, y, x + i * 4.9 + 4.3, y + 2.6, (cor("#2E6A8E"), cor("#F0E3C0"), cor("#A9462B"), cor("#4E7B4A"))[i % 4])
        c.traco([(x + i * 2.6, y + ALTO - 2.2 + (i % 2) * 1.6) for i in range(16)], 1.0, cor("#2E6A8E"), macio=False)
        c.ret(x, y + ALTO - 5, x + LARG, y + ALTO - 4, cor("#2A1D18"))
        g = galo(x + LARG / 2 + 2.8 * v, y + ALTO - 5.2, 0.60, v)
        pinta(g, cor("#A9462B"), [cor("#2E6A8E"), cor("#4E7B4A"), cor("#A9462B")], cor("#2E6A8E"), cor("#A9462B"), cor("#D9982F"), fio=cor("#2A1D18"), g_fio=0.6, gola=[cor("#D9982F"), cor("#F0E3C0"), cor("#4E7B4A")])

    def nasca(x, y, v):
        fundo(x, y, cor("#7F5444"))
        for q in (((x, y + 9), (x + LARG, y + 3)), ((x + 30, y), (x + 20, y + ALTO))):
            c.traco(q, 0.6, cor("#A98468"), macio=False)
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 3.6, 0.63, v)
        claro = cor("#EBCDA0")
        for q in g["cauda"]:
            for d in (-1, 1):
                c.traco([(a, b + d * 1.0 * (1 - k / 3)) for k, (a, b) in enumerate(q)], 0.8, claro)
        for q in (g["corpo"], g["crista"]):
            c.contorno(q, 1.05, claro)
        for q in g["bico"]:
            c.contorno([r[:2] for r in q], 0.9, claro, False)
        for q in g["pernas"] + tuple(g["pes"]):
            c.traco(q, 0.9, claro)
        c.contorno(g["asa"], 0.8, claro)
        c.bola(*g["olho"], 0.9, tinta=claro)

    def abome(x, y, v):
        fundo(x, y, P["preto"])
        for i in range(6):
            for yy, s_ in ((y, 1), (y + ALTO, -1)):
                c.poli([(x + i * 6.5, yy), (x + i * 6.5 + 6.5, yy), (x + i * 6.5 + 3.25, yy + 3.4 * s_)], (P["verm"], P["ouro"], P["creme"], cor("#2C62A3"), cor("#3F8A55"))[(i + (s_ < 0) * 2) % 5])
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 5, 0.58, v)
        pinta(g, P["verm"], [cor("#2C62A3"), P["creme"], cor("#3F8A55"), P["rosa"], P["ouro"]], cor("#3F8A55"), P["rosa"], P["ouro"], gola=[P["creme"], P["ouro"]], larg=5.8)
        for q in (g["corpo"], g["asa"]):
            w = curva(q, True)
            for a in w[::7]:
                c.bola(a[0], a[1], 0.42, tinta=P["creme"])

    def chines(x, y, v):
        fundo(x, y, cor("#DDE6EC"))
        for k in (0.0, 1.0):
            c.ret(x + 2.6 + k * (LARG - 6.2), y, x + 3.6 + k * (LARG - 6.2), y + ALTO, cor("#3A242C"))
            c.ret(x, y + 2.6 + k * (ALTO - 6.2), x + LARG, y + 3.6 + k * (ALTO - 6.2), cor("#3A242C"))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 5, 0.60, v)
        V, B = cor("#D2232A"), cor("#DDE6EC")
        pinta(g, V, [V], None, V, V, olho=(B, V), larg=5.4)
        for q in g["cauda"]:
            for a in bezier(*q, n=10)[3:9:2]:
                c.bola(a[0], a[1], 0.6, tinta=B)
        for q in g["gola"][:2]:
            for a in curva(q)[2::4]:
                c.poli([(a[0] - 0.8, a[1] - 0.6), (a[0] + 0.8, a[1] - 0.6), (a[0], a[1] + 1.3)], B)
        a = g["asa"]
        mx, my = sum(q[0] for q in a) / len(a), sum(q[1] for q in a) / len(a)
        for i in range(6):
            c.bola(mx + math.cos(math.tau * i / 6) * 2.3, my + math.sin(math.tau * i / 6) * 2.3, 0.85, tinta=B)
        c.bola(mx, my, 0.7, tinta=B)

    def cordel(x, y, v):
        fundo(x, y, cor("#EFE0BE"))
        for _ in range(16):
            a, b = x + c.r.uniform(1, LARG - 5), y + c.r.uniform(2, ALTO - 8)
            c.traco([(a, b), (a + 3, b + 0.3)], 0.45, P["preto"], macio=False)
        c.ret(x, y + ALTO - 5, x + LARG, y + ALTO, P["preto"])
        c.traco([(x + 2, y + ALTO - 2.6), (x + 17, y + ALTO - 2.9)], 0.7, cor("#EFE0BE"), macio=False)
        c.traco([(x + 20, y + ALTO - 2.2), (x + 36, y + ALTO - 2.5)], 0.7, cor("#EFE0BE"), macio=False)
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 5, 0.62, v)
        pinta(g, P["preto"], [P["preto"]], None, cor("#CB2A1E"), P["preto"], olho=(cor("#EFE0BE"), P["preto"]), fio=cor("#EFE0BE"), g_fio=0.5, gola=[cor("#EFE0BE")] * 0)
        for q in g["cauda"]:
            c.traco(bezier(*q, n=12)[3:-2], 0.6, cor("#EFE0BE"), macio=False)
        for k, q in enumerate(g["gola"]):
            w = curva(q)
            for a in w[1::4]:
                c.traco([(a[0] - 0.9, a[1] - 0.6), (a[0], a[1] + 0.8), (a[0] + 0.9, a[1] - 0.6)], 0.5, cor("#EFE0BE"), macio=False)
        c.contorno(g["asa"], 0.6, cor("#EFE0BE"))

    def feltro(x, y, v):
        """Mongólia: feltro cortado, com cordão claro na beirada e bainha de espirais."""
        fundo(x, y, cor("#8C2F2A"))
        for i in range(4):
            a = x + 4.9 + i * 9.8
            for d in (-1, 1):
                c.traco([(a, y + ALTO - 1), (a + 3.4 * d, y + ALTO - 2.4), (a + 3.0 * d, y + ALTO - 5.4), (a + 1.2 * d, y + ALTO - 4.6), (a + 1.9 * d, y + ALTO - 3.4)], 1.0, cor("#E9D9B4"))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 7, 0.58, v, peito=1.6)
        pinta(g, cor("#E9D9B4"), [cor("#2F6E7E"), cor("#D99A34"), cor("#2F6E7E")], cor("#2F6E7E"), cor("#D9632F"), cor("#D99A34"), fio=cor("#3A1614"), g_fio=0.7, larg=6.4, olho=(cor("#3A1614"), cor("#E9D9B4")))

    def siapo(x, y, v):
        """Samoa: pano de entrecasca, estampado com tinta de barro."""
        fundo(x, y, cor("#D9B98A"))
        M = cor("#4A2A1C")
        for i in range(8):
            for yy in (y + 0.4, y + ALTO - 4.8):
                c.poli([(x + i * 4.9 + 0.3, yy), (x + i * 4.9 + 4.6, yy), (x + i * 4.9 + 0.3, yy + 4.2)], M if (i % 2) else cor("#9C5A30"))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 6, 0.57, v)
        pinta(g, M, [M, cor("#9C5A30")], cor("#D9B98A"), cor("#9C5A30"), M, olho=(cor("#D9B98A"), M), larg=5.6)
        for q in g["gola"][1:]:
            c.traco(q, 0.6, cor("#D9B98A"))
        w = curva(g["asa"], True)
        for a in w[::5]:
            c.bola(a[0], a[1], 0.5, tinta=M)

    def entalhe(x, y, v):
        """Noruega: madeira escura entalhada, em fitas que se cruzam."""
        fundo(x, y, cor("#4B3222"))
        for k in range(5):
            c.traco([(x, y + 4 + k * 8.2), (x + 13, y + 5.6 + k * 8.0), (x + 26, y + 3.8 + k * 8.2), (x + LARG, y + 5 + k * 8.1)], 0.7, cor("#3A2518"))
        claro, meio = cor("#D8A868"), cor("#9A693C")
        q = [(x + 1 + i * 3.4, y + ALTO - 3 + (1.6 if i % 2 else -1.6)) for i in range(12)]
        for k, t in ((0, meio), (1, claro)):
            c.traco([(a, b if (i + k) % 2 else 2 * (y + ALTO - 3) - b) for i, (a, b) in enumerate(q)], 1.2, t)
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 6.4, 0.60, v)
        for q in g["cauda"]:
            p = [(a, b) for a, b in q] + [(q[-1][0] + 3.0 * v, q[-1][1] - 1.6), (q[-1][0] + 2.0 * v, q[-1][1] - 4.0)]
            c.traco([(a + 0.5, b + 0.9) for a, b in p], 2.6, cor("#2B1A10"))
            c.traco(p, 2.4, claro, 1.6)
            c.traco(p, 0.6, meio)
        for nome in ("corpo", "crista", "barbela"):
            c.forma([(a + 0.5, b + 0.9) + tuple(r) for a, b, *r in g[nome]], cor("#2B1A10"))
            c.forma(g[nome], claro)
        for q in g["bico"]:
            c.forma(q, claro, False)
        for q in g["pernas"] + tuple(g["pes"]):
            c.traco(q, 1.5, claro)
        a = g["asa"]
        c.contorno(a, 1.0, cor("#5E3B22"))
        mx, my = sum(q[0] for q in a) / len(a), sum(q[1] for q in a) / len(a)
        c.traco([(mx - 3 * v, my), (mx, my - 1.8), (mx + 2.4 * v, my + 0.4), (mx, my + 1.6), (mx - 0.8 * v, my + 0.2)], 0.9, cor("#5E3B22"))
        for q in g["gola"]:
            c.traco(q, 0.8, cor("#5E3B22"))
        c.bola(*g["olho"], 1.3, tinta=cor("#2B1A10"))

    def pontinhos(x, y, v):
        """Rajastão: tecido amarrado ponto a ponto antes de tingir."""
        fundo(x, y, cor("#B3243F"))
        claro, sol = cor("#FBE6C8"), cor("#F2B134")
        for i in range(10):
            for yy in (y + 2, y + ALTO - 2):
                c.bola(x + 2 + i * 3.9, yy, 0.95, tinta=sol if i % 2 else claro)
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 5, 0.60, v, peito=1.0)
        pinta(g, cor("#7C1230"), [cor("#7C1230")], None, sol, sol, olho=(claro, cor("#7C1230")), larg=5.6)
        for i, q in enumerate(g["cauda"]):
            for a in bezier(*q, n=9)[2:]:
                c.bola(a[0], a[1], 0.82, tinta=sol if i % 2 else claro)
        for nome in ("corpo", "asa"):
            w = curva(g[nome], True)
            for a in w[::6]:
                c.bola(a[0], a[1], 0.72, tinta=claro if nome == "corpo" else sol)

    def azulejo(x, y, v):
        """Pérsia: azulejo esmaltado, com ramos."""
        fundo(x, y, cor("#1F5E93"))
        c.traco([(x + 1, y + 30), (x + 7, y + 20), (x + 3, y + 10), (x + 10, y + 3)], 0.8, cor("#7FC8C4"))
        c.traco([(x + LARG - 1, y + 27), (x + LARG - 6, y + 17), (x + LARG - 3, y + 8)], 0.8, cor("#7FC8C4"))
        for a, b in ((6, 20), (3.4, 10), (9.6, 3.6), (33, 17), (36, 8), (35.6, 27)):
            for i in range(5):
                c.bola(x + a + math.cos(math.tau * i / 5 + 0.3) * 1.5, y + b + math.sin(math.tau * i / 5 + 0.3) * 1.5, 0.95, tinta=cor("#F3EFE2"))
            c.bola(x + a, y + b, 0.8, tinta=cor("#E9A93A"))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 3.6, 0.60, v)
        pinta(g, cor("#F3EFE2"), [cor("#49B3AE"), cor("#F3EFE2"), cor("#E9A93A")], cor("#49B3AE"), cor("#D2573C"), cor("#E9A93A"), fio=cor("#13304E"), g_fio=0.6, gola=[cor("#49B3AE"), cor("#E9A93A")])
        for k in (0, LARG):
            c.ret(x + k - 0.5, y, x + k + 0.5, y + ALTO, cor("#DCE4DC"))

    def tear(x, y, v):
        """Andes: tecido no tear; tudo vira degrau."""
        faixas = (("#C2243B", 3), ("#F2B134", 2), ("#7A1E5A", 27.5), ("#F2B134", 2), ("#2F8F83", 3))
        b = y
        for t, h in faixas:
            c.ret(x, b, x + LARG, b + h, cor(t))
            b += h
        for i in range(8):
            c.poli([(x + i * 4.9 + 2.4, y + 0.3), (x + i * 4.9 + 4.2, y + 1.5), (x + i * 4.9 + 2.4, y + 2.7), (x + i * 4.9 + 0.6, y + 1.5)], cor("#FBE9C9"))
            c.poli([(x + i * 4.9 + 2.4, y + ALTO - 2.7), (x + i * 4.9 + 4.2, y + ALTO - 1.5), (x + i * 4.9 + 2.4, y + ALTO - 0.3), (x + i * 4.9 + 0.6, y + ALTO - 1.5)], cor("#FBE9C9"))
        desenho = ("..............r.r...", "b.b..........rrrrr..", "bb.b.........wwww...", ".bb.b........wkwwo..", "o.bb.bb......wwwwoo.", "oo.bb.bb.....wwwrr..", ".oo.bb.bb...wwwwr...", "r.oo.bbbbwwwwwww....", "rr.oobbwwttttwww....",
                   ".rr.oowwttttwwww....", "..rr.owwwttwwwww....", "...rrrwwwwwwwww.....", "....rr.wwwwwww......", "........wwwww.......", ".........o.o........", ".........o.o........", "........oo.oo.......")
        cores_ = dict(r="#E2453A", w="#FBE9C9", k="#1C1512", o="#F2B134", b="#4FA7D8", t="#2F8F83", g="#E2453A")
        for j, l in enumerate(desenho):
            for i, k in enumerate(l):
                if k != ".":
                    a = (i if v > 0 else 19 - i) * 1.66 + x + 3.2
                    c.ret(a, y + 5.6 + j * 1.56, a + 1.7, y + 5.6 + (j + 1) * 1.56 + 0.05, cor(cores_[k]))

    def barro(x, y, v):
        """Kassena: parede de barro pintada de preto, branco e vermelho."""
        fundo(x, y, cor("#B5623C"))
        for i in range(7):
            a = x + i * 5.6
            c.poli([(a, y + ALTO), (a + 2.8, y + ALTO - 7), (a + 5.6, y + ALTO)], (P["preto"], cor("#EFE6D6"))[i % 2])
        for yy, t in ((y, P["preto"]), (y + 2.2, cor("#EFE6D6"))):
            c.ret(x, yy, x + LARG, yy + (2.2 if t == P["preto"] else 1.0), t)
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 7.4, 0.58, v)
        pinta(g, P["preto"], [P["preto"], cor("#EFE6D6")], cor("#EFE6D6"), cor("#7C2A1E"), cor("#EFE6D6"), olho=(cor("#EFE6D6"), P["preto"]), gola=[cor("#EFE6D6"), cor("#7C2A1E"), cor("#EFE6D6")], larg=5.6)
        w = curva(g["asa"], True)
        for a in w[::6]:
            c.bola(a[0], a[1], 0.6, tinta=P["preto"])

    def amate(x, y, v):
        """México: papel de casca, pintado com cores vivas entre flores."""
        fundo(x, y, cor("#C79A64"))
        for _ in range(26):
            a, b = x + c.r.uniform(0, LARG - 6), y + c.r.uniform(0, ALTO)
            c.traco([(a, b), (a + c.r.uniform(3, 7), b + c.r.uniform(-1, 1))], 0.5, cor("#AE8250"), macio=False)
        for a, b, t in ((5, 7, "#E23D7B"), (34, 6, "#F2A91E"), (4.6, 31, "#F2A91E"), (35, 30, "#E23D7B"), (19, 4, "#3D9BD1")):
            for i in range(7):
                c.bola(x + a + math.cos(math.tau * i / 7) * 2.0, y + b + math.sin(math.tau * i / 7) * 2.0, 1.05, tinta=cor(t))
            c.bola(x + a, y + b, 1.0, tinta=cor("#FBF0D4"))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 3.4, 0.60, v)
        pinta(g, cor("#1F7A5C"), [cor("#E23D7B"), cor("#F2A91E"), cor("#3D9BD1"), cor("#7B3FA0")], cor("#F2A91E"), cor("#D8302B"), cor("#F2A91E"), fio=cor("#3A2314"), g_fio=0.55, gola=[cor("#E23D7B"), cor("#3D9BD1")])

    def vidro(x, y, v):
        """O amanhã: vidro que guarda a luz do sol, cortado em cacos."""
        fundo(x, y, cor("#0F2B3A"))
        for i, t in enumerate(("#14404E", "#12364A", "#184C55", "#123247")):
            c.poli([(x + i * 9.8, y), (x + i * 9.8 + 13, y), (x + i * 9.8 + 4, y + ALTO), (x + i * 9.8 - 8 if i else x, y + ALTO)], cor(t))
        g = galo(x + LARG / 2 + 2.6 * v, y + ALTO - 4, 0.61, v)
        pinta(g, cor("#7FF0D0"), [cor("#46C9E8"), cor("#B6F27C"), cor("#FFD86B")], cor("#46C9E8"), cor("#FF8A6B"), cor("#FFD86B"), fio=cor("#0A1D28"), g_fio=0.7, olho=(cor("#0A1D28"), cor("#FFFFFF")), gola=[cor("#DDFBEF"), cor("#46C9E8")])
        for a, b in ((4, 6), (33, 5), (36, 24), (3, 27)):
            c.bola(x + a, y + b, 0.7, tinta=cor("#DDFBEF"))

    # a volta inteira, no sentido do relógio: cada quadro vira para o vizinho que responde
    volta = [(0, 0, grego), (1, 0, azulejo), (2, 0, cordel), (3, 0, feltro), (4, 0, egipcio), (5, 0, abome), (5, 1, japones), (5, 2, siapo), (5, 3, pontinhos), (4, 3, nasca), (3, 3, amate), (2, 3, entalhe), (1, 3, vidro), (0, 3, chines), (0, 2, barro), (0, 1, tear)]
    for i, j, f in volta:
        f(i * LARG, j * ALTO, 1 if j == 0 or (j < 3 and i == 0) else -1)

    # ------------------------------------------------ o meio: o céu que fica vermelho e o sol que enfim levanta
    x0, x1, y0, y1 = LARG, L - LARG, ALTO, A - ALTO
    mx, hz = (x0 + x1) / 2, y1 - 17
    m = np.zeros((A * S, L * S), bool)
    m[int(y0 * S):int(y1 * S), int(x0 * S):int(x1 * S)] = True
    q = Chapa(cor("#F2B25A"), 62)
    faixas = [cor(h) for h in ("#7E2A3E", "#9E3340", "#BF4440", "#D9603F", "#E98245", "#F2A44F", "#F7C467", "#FBDC8C")]
    for i in range(24):                                                                      # raios largos que saem do sol
        a0, a1 = math.pi + math.pi * i / 24, math.pi + math.pi * (i + 1) / 24
        for k, t in enumerate(faixas):
            r = 118 - k * 13.2
            q.poli([(mx, hz)] + [(mx + math.cos(a0 + (a1 - a0) * w / 4) * r * 1.08, hz + math.sin(a0 + (a1 - a0) * w / 4) * r * 0.72) for w in range(5)], mistura(t, cor("#FFF3CF"), 0.16) if i % 2 else t)
    # as ondas do canto, que chegam de todos os lados
    for k in range(3):
        for i in range(0, 60):
            a = math.pi + math.pi * (i + 0.5) / 60
            if i % 3 != 2:
                r = 45 + k * 11
                q.bola(mx + math.cos(a) * r * 1.18, hz + math.sin(a) * r * 0.80, 0.75, tinta=cor("#FFF0C2"))
    q.bola(mx, hz + 1, 27.6, tinta=cor("#FFE7A2"))
    q.bola(mx, hz + 1, 25.2, tinta=cor("#F6A02C"))
    q.bola(mx, hz + 1, 22.2, tinta=cor("#F9B83F"))
    q.bola(mx, hz + 1, 16.6, tinta=cor("#FCD05F"))
    # a terra inteira numa linha: dunas, mar, morros, telhados
    q.forma([(x0 - 4, y1 + 4, 1), (x0 - 4, hz + 2, 1), (x0 + 14, hz - 7), (x0 + 27, hz + 1), (x0 + 38, hz - 4), (x0 + 52, hz + 3, 1), (x0 + 52, y1 + 4, 1)], cor("#6D2C3C"))
    q.forma([(x1 + 4, y1 + 4, 1), (x1 + 4, hz - 6, 1), (x1 - 9, hz - 12, 1), (x1 - 20, hz - 2, 1), (x1 - 30, hz - 9, 1), (x1 - 44, hz + 2, 1), (x1 - 56, hz + 3, 1), (x1 - 56, y1 + 4, 1)], cor("#6D2C3C"), False)
    q.ret(x0 + 40, hz + 2.4, x1 - 40, y1 + 1, cor("#A63F45"))
    for k in range(6):                                                                       # o sol se estica na água
        w = 25 - k * 3.4 + (k % 2) * 3
        q.traco([(mx - w, hz + 4 + k * 2.4), (mx, hz + 4.5 + k * 2.4), (mx + w, hz + 4 + k * 2.4)], 1.35, cor("#F9B83F") if k % 2 else cor("#FCD98A"))
    q.forma([(x0 - 4, y1 + 4, 1), (x0 - 4, y1 - 9, 1), (x0 + 24, y1 - 10), (x0 + 52, y1 - 4), (x0 + 74, y1 + 1, 1), (x0 + 74, y1 + 4, 1)], cor("#2E1A2B"))
    q.forma([(x1 + 4, y1 + 4, 1), (x1 + 4, y1 - 10, 1), (x1 - 24, y1 - 9), (x1 - 54, y1 - 3), (x1 - 76, y1 + 1, 1), (x1 - 76, y1 + 4, 1)], cor("#2E1A2B"))
    E = cor("#2E1A2B")
    # casas de muitos lugares, só a sombra: ger, cone de palha, sobrado de telhado alto, torre de vento, cúpula de terra
    for f in ([(6, 9), (6, 13), (12, 17), (18, 13), (18, 9)], [(21, 9), (21, 15), (19, 15), (25.5, 23), (32, 15), (30, 15), (30, 9)], [(35, 8), (35, 17), (33, 17), (37, 21), (44, 21), (48, 17), (46, 17), (46, 7)]):
        q.poli([(x0 + a, y1 - b) for a, b in f], E)
    for f in ([(8, 9), (8, 19), (6.6, 19), (12.4, 26), (18.2, 19), (17, 19), (17, 9)], [(21, 9), (21, 24), (20, 24), (20, 26), (28, 26), (28, 24), (27, 24), (27, 9)], [(31, 8), (31, 13), (33, 17), (37, 19), (41, 17), (43, 13), (43, 7)]):
        q.poli([(x1 - a, y1 - b) for a, b in f], E)
    for a, b in ((12, 11.4), (25.5, 12), (38, 13), (43, 13)):
        q.ret(x0 + a - 0.8, y1 - b - 1.4, x0 + a + 0.8, y1 - b + 0.6, cor("#FCD05F"))
    for a, b in ((12.4, 15), (24, 20), (37, 12)):
        q.ret(x1 - a - 0.8, y1 - b - 1.4, x1 - a + 0.8, y1 - b + 0.6, cor("#FCD05F"))
    c.colar(q, m)
    # a costura entre os quadros
    linha = cor("#F3E3BE")
    for i in range(1, 6):
        for j in (0, 3):
            c.ret(i * LARG - 0.55, j * ALTO, i * LARG + 0.55, (j + 1) * ALTO, linha)
    for j in (1, 2, 3):
        for i in (0, 5):
            c.ret(i * LARG, j * ALTO - 0.55, (i + 1) * LARG, j * ALTO + 0.55, linha)
    for w in ((x0 - 0.8, y0 - 0.8, x1 + 0.8, y0 + 0.8), (x0 - 0.8, y1 - 0.8, x1 + 0.8, y1 + 0.8), (x0 - 0.8, y0 - 0.8, x0 + 0.8, y1 + 0.8), (x1 - 0.8, y0 - 0.8, x1 + 0.8, y1 + 0.8)):
        c.ret(*w, linha)
    for w in ((0, 0, L, 1), (0, A - 1, L, A), (0, 0, 1, A), (L - 1, 0, L, A)):
        c.ret(*w, linha)
    trama = c.ruido(0.8)
    c.mudar(lambda p, x, y: p * (1 + 0.03 * trama)[..., None])
    return c.salvar("final", 160)


# ---------------------------------------------------------------------------------------------- Ártico: risco em marfim

def hachura(c, pontos, graus, passo, g, tinta, macia=True):
    """Riscos paralelos de buril dentro de uma forma."""
    m = c.mascara(pontos, macia)
    a = math.radians(graus)
    c.mudar(lambda p, x, y: np.where((m & (((x * math.sin(a) - y * math.cos(a)) % passo) < g))[..., None], np.float32(tinta), p))


@folha
def granizo():
    """Plaqueta curva de marfim riscada a buril, com tinta escura e ocre nos riscos: o canto saiu do bico, gelou no ar e pinga."""
    MARFIM, RISCO, OCRE, GELO = cor("#EADCBB"), cor("#2A2019"), cor("#A8452A"), cor("#4B7E9B")
    c = Chapa(cor("#28323D"), 31)
    # o couro de foca embaixo da peça: pelo curto, todo para o mesmo lado
    for _ in range(2600):
        x, y = c.r.uniform(0, L), c.r.uniform(0, A)
        k = c.r.uniform(1.6, 3.4)
        c.traco([(x, y), (x + k, y + k * 0.45)], 0.45, mistura(cor("#1C242D"), cor("#45525F"), c.r.random() ** 1.5), 0.2, macio=False)
    cai = lambda x: 11 * ((x - 117) / 117) ** 2
    v = lambda pts: [(q[0], q[1] + cai(q[0])) + tuple(q[2:]) for q in pts]
    reta = lambda x0, x1, y, n=24: v([(x0 + (x1 - x0) * i / n, y) for i in range(n + 1)])
    peca = lambda f: reta(5 - f, L - 5 + f, 6 - f) + v([(L - 2 + f, 12), (L - 1 + f, 66), (L - 2 + f, 122)]) + reta(L - 5 + f, 5 - f, 131 + f) + v([(2 - f, 122), (1 - f, 66), (2 - f, 12)])
    c.forma([(x + 2.6, y + 3.4) for x, y in peca(0)], cor("#12181F"))
    c.forma(peca(0), MARFIM)
    m = c.mascara(peca(0))
    veio, grosso, fino = c.ruido(40), c.ruido(14), c.ruido(1.2)
    def marfim(p, x, y):
        h = (y - cai(x) - 68) / 64
        luz = 1.03 - 0.20 * np.abs(h) ** 2.6 - 0.05 * (h > 0) * h + 0.035 * veio + 0.02 * grosso + 0.018 * fino
        fio = 0.03 * np.sin((y - cai(x)) * 1.9 + 2.4 * grosso)
        q = p * (luz + fio)[..., None] * np.array([1, 1 - 0.02, 1 - 0.07], dtype=np.float32) ** (np.abs(h) ** 2)[..., None]
        return np.where(m[..., None], q, p)
    c.mudar(marfim)
    for x, y, k in ((20, 30, 46), (150, 18, 60), (60, 126, 50), (176, 121, 34), (96, 84, 16)):          # rachaduras finas do tempo
        c.traco([(a, b + 0.5 * math.sin(a / 4)) for a, b in reta(x, x + k, y, 10)], 0.35, mistura(MARFIM, RISCO, 0.42), 0.15)
    # as barras: dois fios, dentes e os olhos de broca
    for y, s in ((12, 1), (125, -1)):
        c.traco(reta(9, L - 9, y), 0.7, RISCO, macio=False)
        c.traco(reta(9, L - 9, y + 7.4 * s), 0.7, RISCO, macio=False)
        for i in range(28):
            x = 11.5 + i * 7.8
            if i % 2:
                c.poli(v([(x - 2.3, y + 0.4 * s), (x + 2.3, y + 0.4 * s), (x, y + 4.6 * s)]), RISCO)
                c.poli(v([(x - 1.9, y + 7.2 * s), (x + 1.9, y + 7.2 * s), (x, y + 5.0 * s)]), OCRE)
            else:
                (px, py), = v([(x, y + 3.7 * s)])
                c.bola(px, py, 2.1, tinta=RISCO)
                c.bola(px, py, 1.4, tinta=MARFIM)
                c.bola(px, py, 0.65, tinta=OCRE)
    CHAO = 110
    # serra ao longe: linha quebrada, com a sombra riscada de um lado
    serra = [(10, 84), (28, 66), (36, 73), (50, 58)], [(92, 82), (112, 60), (124, 72), (138, 54), (158, 78), (172, 62), (190, 76), (206, 58), (224, 80)]
    claro = mistura(MARFIM, RISCO, 0.5)
    for s in serra[1:]:
        c.traco(v(s), 0.5, claro, macio=False)
        for a, b in zip(s, s[1:]):
            if b[1] > a[1]:
                hachura(c, v([a, b, (a[0] + (b[0] - a[0]) * 0.35, b[1])]), 62, 1.7, 0.45, claro, False)
    # o chão e a neve pisada
    c.traco(reta(9, L - 9, CHAO), 0.9, RISCO, macio=False)
    for i in range(40):
        x = 12 + i * 5.4 + c.r.uniform(-1.4, 1.4)
        y = CHAO + c.r.uniform(2, 11)
        c.traco(v([(x, y), (x + c.r.uniform(1.6, 3.4), y + 0.2)]), 0.45, RISCO, 0.2)

    # ------------------------------------------------ a casa de neve, com o galo no alto
    casa = [(14, CHAO, 1), (15, 96), (24, 83), (39, 76), (52, 75), (65, 77), (79, 85), (87, 97), (88, CHAO, 1)]
    c.forma(v(casa), MARFIM)
    hachura(c, v([(66, CHAO, 1), (72, 92), (66, 78), (79, 85), (87, 97), (88, CHAO, 1)]), 58, 1.5, 0.5, RISCO)
    c.contorno(v(casa), 0.9, RISCO)
    for y, xs in ((102, (24, 36, 48, 84)), (94, (18, 30, 42, 54, 78)), (86, (34, 46, 60, 72)), (80, (40, 52, 64))):
        larg = 36.5 * math.sqrt(max(0.05, 1 - ((CHAO - y) / 36.0) ** 2))
        c.traco(v([(51 - larg, y + 1.6), (51, y), (51 + larg, y + 1.6)]), 0.55, RISCO)
        for x in xs:
            c.traco(v([(x, y + 1), (x + (x - 51) * 0.05, y + 7.4)]), 0.5, RISCO)
    porta = [(52, CHAO, 1), (52, 101), (57, 94.6), (64, 93), (71, 94.6), (76, 101), (76, CHAO, 1)]
    c.forma(v(porta), MARFIM)
    c.contorno(v(porta), 0.9, RISCO)
    c.forma(v([(56, CHAO, 1), (56, 103), (60, 98.4), (64, 97.4), (68, 98.4), (72, 103), (72, CHAO, 1)]), RISCO)
    c.forma(v([(61.4, CHAO, 1), (61.6, 106.4), (64, 101.6, 1), (66.4, 106.4), (66.6, CHAO, 1)]), OCRE)   # a lamparina lá dentro

    # o galo: contorno cheio, riscos dentro
    for k, q in enumerate((((36, 60), (24, 62), (16, 56), (15, 46)), ((36, 57), (20, 56), (13, 44), (17, 34)), ((37, 54), (21, 46), (17, 33), (25, 26)), ((39, 52), (28, 42), (26, 31), (35, 27)))):
        c.pluma(v(q), 5.8, MARFIM, RISCO, nervo=False)
        b = bezier(*v(q), n=12)
        for i in range(3, 12):
            dx, dy = b[i][0] - b[i - 1][0], b[i][1] - b[i - 1][1]
            n = math.hypot(dx, dy) or 1
            c.traco([(b[i][0] - dy / n * 1.9, b[i][1] + dx / n * 1.9), (b[i][0] + dx / n * 1.2, b[i][1] + dy / n * 1.2), (b[i][0] + dy / n * 1.9, b[i][1] - dx / n * 1.9)], 0.45, RISCO if k % 2 else OCRE, macio=False)
    corpo = [(33, 57), (35, 51), (43, 50), (51, 50), (56, 43), (58.4, 34), (63, 29.4), (69, 30), (71.6, 35), (70, 41), (69.6, 50), (67, 60), (59, 66.6), (48, 67.4), (38, 64)]
    c.forma(v(corpo), MARFIM)
    hachura(c, v([(36, 62), (46, 63.6), (58, 62), (66, 54), (68, 52), (66.4, 60), (59, 66.6), (48, 67.4), (38, 64)]), -32, 1.35, 0.55, RISCO)
    for k in range(5):                                                                                    # gola de penas
        y = 40.5 + k * 3.0
        c.traco(v([(56.6 - k * 0.8, y), (59.5, y + 2.6), (62.4, y + 0.6), (65.4, y + 2.8), (69.4, y + 0.4)]), 0.55, OCRE if k in (1, 3) else RISCO, macio=False)
    asa = [(40, 55), (48, 52.6), (57, 55), (59, 59.4), (52, 62.6), (43, 61)]
    c.forma(v(asa), MARFIM)
    c.contorno(v(asa), 0.75, RISCO)
    for k in range(4):
        c.traco(v([(43 + k * 3.6, 55.4), (45 + k * 3.6, 58), (43.6 + k * 3.6, 61)]), 0.5, RISCO)
    c.contorno(v(corpo), 0.95, RISCO)
    c.forma(v([(60, 30.6, 1), (58.4, 24.4), (62, 26.6, 1), (63.4, 21.4), (66.2, 26, 1), (70, 22.4), (70.6, 30.8, 1), (66, 29)]), OCRE)
    c.contorno(v([(60, 30.6, 1), (58.4, 24.4), (62, 26.6, 1), (63.4, 21.4), (66.2, 26, 1), (70, 22.4), (70.6, 30.8, 1), (66, 29)]), 0.5, RISCO)
    c.forma(v([(70.4, 31.6, 1), (79, 28.6, 1), (72.4, 35.4, 1)]), RISCO)                                   # o bico aberto
    c.forma(v([(71.6, 36, 1), (77.6, 38.4, 1), (70.6, 39.6, 1)]), RISCO)
    c.forma(v([(69.4, 40, 1), (71.8, 44.6), (69.2, 47.4), (67.2, 43.6)]), OCRE)
    (ox, oy), = v([(66.4, 34.4)])
    c.bola(ox, oy, 1.5, tinta=RISCO)
    c.bola(ox, oy, 0.65, tinta=MARFIM)
    for x in (48.6, 55):
        c.traco(v([(x, 66.6), (x + 0.6, 75.4)]), 1.2, RISCO)
        for d in (-3, 0.4, 3.4):
            c.traco(v([(x + 0.6, 74.6), (x + d, 76.8)]), 0.8, RISCO, 0.5)

    # ------------------------------------------------ o canto gelado: a fita sai do bico, dá suas voltas e cria pingente
    fita = v([(81, 34.6), (92, 27.6), (106, 30), (119, 38.6), (134, 38), (147, 29.6), (162, 28), (177, 34.4), (190, 38.4), (204, 34), (210, 26.6), (204.6, 23.4), (199.4, 27), (202, 30.4)])
    q = curva(fita)
    def no(x):
        return min((p for p in q[:len(q) * 4 // 5]), key=lambda p: abs(p[0] - x))[1]
    for x, h, w in ((88, 9, 1.9), (94, 17, 2.5), (100.6, 11, 2.1), (108, 22, 2.8), (115, 12, 2.2), (122, 18, 2.5), (129, 9, 2.0), (136, 14, 2.3), (143, 25, 2.9), (150, 13, 2.2), (157, 20, 2.6),
                    (164.6, 10, 2.1), (172, 16, 2.5), (180, 24, 2.8), (187.4, 11, 2.1), (194.6, 15, 2.3)):
        y = no(x) + 1
        ping = [(x - w, y - 1, 1), (x - w * 0.55, y + h * 0.5), (x, y + h, 1), (x + w * 0.55, y + h * 0.5), (x + w, y - 1, 1)]
        c.forma(ping, mistura(MARFIM, GELO, 0.34))
        hachura(c, [(x + w * 0.1, y - 1, 1), (x + w * 0.1, y + h * 0.5), (x, y + h, 1), (x + w * 0.55, y + h * 0.5), (x + w, y - 1, 1)], 70, 1.2, 0.5, GELO)
        c.contorno(ping, 0.6, RISCO)
    c.traco(fita, 2.6, RISCO, 2.0, barriga=3.6)
    c.traco(fita, 1.3, mistura(MARFIM, GELO, 0.2), 0.8, barriga=3.6)
    for i in range(6, len(q) - 10, 5):
        c.bola(q[i][0], q[i][1], 0.75, tinta=OCRE if i % 2 else RISCO)
    gota = lambda x, y, e=1.0: (c.forma([(x, y - 2.7 * e, 1), (x + 1.5 * e, y + 0.3 * e), (x, y + 1.7 * e), (x - 1.5 * e, y + 0.3 * e)], GELO), c.contorno([(x, y - 2.7 * e, 1), (x + 1.5 * e, y + 0.3 * e), (x, y + 1.7 * e), (x - 1.5 * e, y + 0.3 * e)], 0.4, RISCO))

    # ------------------------------------------------ gente de casaco de pele aparando os pingos
    def pessoa(x, e, vira, pose, barra=OCRE):
        j = lambda a, b, *r: (x + a * e * vira, CHAO - b * e + cai(x)) + r
        for a in (-3.1, 2.1):                                                                             # botas de pele
            c.forma([j(a - 1.7, 0, 1), j(a - 1.5, 7.4, 1), j(a + 1.9, 7.4, 1), j(a + 1.8, 2), j(a + 4.0, 1.5), j(a + 3.8, 0, 1)], RISCO)
            c.traco([j(a - 1.4, 5), j(a + 1.8, 5)], 0.6 * e, MARFIM)
        for ombro, mao in pose:                                                                           # braços e luvas
            c.traco([j(*ombro), j((ombro[0] + mao[0]) / 2 + 0.6, (ombro[1] + mao[1]) / 2 - 1.2), j(*mao)], 4.4 * e, RISCO, 3.8 * e)
            c.traco([j(*ombro), j((ombro[0] + mao[0]) / 2 + 0.6, (ombro[1] + mao[1]) / 2 - 1.2), j(*mao)], 3.1 * e, MARFIM, 2.6 * e)
            mx, my, *_ = j(*mao)
            c.bola(mx, my, 1.9 * e, tinta=RISCO)
        casaco = [j(-5.0, 6, 1), j(-5.6, 13), j(-4.0, 20.6), j(0, 22.6), j(4.0, 20.6), j(5.6, 13), j(5.0, 6, 1)]
        c.forma(casaco, MARFIM)
        hachura(c, [j(0.6, 7, 1), j(1.6, 14), j(1.4, 21.6), j(4.0, 20.6), j(5.6, 13), j(5.0, 6, 1)], 66, 1.25, 0.5, RISCO)
        c.contorno(casaco, 0.85, RISCO)
        c.forma([j(-5.3, 6.4, 1), j(-5.4, 9.4, 1), j(5.4, 9.4, 1), j(5.3, 6.4, 1)], barra)
        for k in range(5):
            bx, by, *_ = j(-4.2 + k * 2.1, 7.9)
            c.bola(bx, by, 0.6 * e, tinta=MARFIM)
        c.traco([j(-5.3, 6.2), j(5.3, 6.2)], 1.3 * e, RISCO)
        hx, hy, *_ = j(0.6, 26)
        for a in np.linspace(0, 2 * math.pi, 17, endpoint=False):                                         # pelo do capuz
            c.traco([(hx + math.cos(a) * 4.4 * e, hy + math.sin(a) * 4.6 * e), (hx + math.cos(a) * 6.3 * e, hy + math.sin(a) * 6.5 * e)], 0.8 * e, RISCO, 0.4 * e)
        c.bola(hx, hy, 4.9 * e, 5.1 * e, RISCO)
        c.bola(hx, hy, 3.9 * e, 4.1 * e, mistura(MARFIM, OCRE, 0.22))
        for s in (-1.3, 1.5):
            c.bola(hx + (s + 0.6 * vira) * e, hy - 0.9 * e, 0.62 * e, tinta=RISCO)
        c.bola(hx + 0.5 * vira * e, hy + 1.7 * e, 1.0 * e, 0.8 * e, RISCO)                                # de boca aberta

    def cuia(x, y, w):
        y += cai(x)
        c.forma([(x - w, y, 1), (x - w * 0.8, y + w * 0.75), (x, y + w * 1.05), (x + w * 0.8, y + w * 0.75), (x + w, y, 1)], OCRE)
        c.contorno([(x - w, y, 1), (x - w * 0.8, y + w * 0.75), (x, y + w * 1.05), (x + w * 0.8, y + w * 0.75), (x + w, y, 1)], 0.6, RISCO)
        c.traco([(x - w, y), (x + w, y)], 1.0, GELO)

    pessoa(107, 1.0, 1, (((-4.0, 18), (-8.2, 32)), ((4.0, 18), (9.0, 32))))
    cuia(107.4, 73.4, 7.4)
    pessoa(131, 0.7, 1, (((3, 18), (9.6, 28)), ((-3.4, 18), (-7.4, 12))), GELO)                              # a criança aponta
    pessoa(181, 1.04, -1, (((-3.4, 17), (-7.6, 22)), ((3.6, 17), (9.4, 22.6))))
    # o cachorro, sentado, de língua de fora
    d = lambda a, b, *r: (154 + a, CHAO - b + cai(154)) + r
    cao = [d(-7, 0, 1), d(-7.4, 7), d(-3.6, 13.4), d(0.6, 17), d(0.4, 22.4, 1), d(1.6, 27.4, 1), d(4, 23.4, 1), d(6.4, 27, 1), d(7.4, 22), d(13.4, 20.4, 1), d(13, 17.6), d(7.6, 16), d(7.2, 9), d(8.4, 1.6), d(9.6, 0, 1), d(3.4, 0, 1)]
    c.forma(cao, MARFIM)
    hachura(c, [d(-7, 0, 1), d(-7.4, 7), d(-3.6, 13.4), d(0.6, 17), d(2.4, 10), d(1, 2), d(3.4, 0, 1)], 48, 1.3, 0.55, RISCO)
    c.contorno(cao, 0.85, RISCO)
    c.traco([d(-6.4, 2), d(-11, 4), d(-12.4, 9.4), d(-9.4, 12.6), d(-7.4, 10.4)], 3.4, RISCO, 2.2)
    c.traco([d(-6.4, 2), d(-11, 4), d(-12.4, 9.4), d(-9.4, 12.6), d(-7.4, 10.4)], 1.9, MARFIM, 1.0)
    c.traco([d(11, 17), d(12, 13.6)], 1.9, OCRE, 1.3)
    for a, b, r in ((6, 21.2, 0.75), (13, 20, 1.0)):
        x, y, *_ = d(a, b)
        c.bola(x, y, r, tinta=RISCO)
    # o trenó, com um balaio de pingente
    t_ = lambda a, b, *r: (208 + a, CHAO - b + cai(208)) + r
    c.traco([t_(-14, 1.4), t_(10, 1.4), t_(15, 5.4), t_(14, 9.6)], 1.3, RISCO)
    for a in (-10, -2, 6):
        c.traco([t_(a, 1.4), t_(a, 8)], 1.0, RISCO)
    c.traco([t_(-13, 8), t_(13, 8)], 1.4, RISCO)
    c.traco([t_(-12, 8), t_(-15, 20)], 1.2, RISCO)
    for a, h in ((-7, 13), (-3.6, 17), (0.4, 14), (4, 18), (7.4, 12)):
        pi = [t_(a - 2, 8, 1), t_(a - 1.6, 8 + h * 0.55), t_(a + 0.6, 8 + h, 1), t_(a + 1.8, 8 + h * 0.5), t_(a + 2, 8, 1)]
        c.forma(pi, mistura(MARFIM, GELO, 0.34))
        c.contorno(pi, 0.6, RISCO)
    c.traco([t_(-10, 11.4), t_(0, 13), t_(10, 11.4)], 1.0, OCRE)
    for x, y in ((107.8, 64), (143, 70), (142.6, 77), (180.4, 72), (156.8, 64)):
        gota(x, y + cai(x), 1.0)
    return c.salvar("granizo")


# ---------------------------------------------------------------------------------------------- Java: a sombra no pano

@folha
def penumbra():
    """Teatro de sombras: no pano aceso, o galo de couro furado, grande e enfeitado; no escuro, as mãos que o levam e o de verdade, dormindo."""
    NOITE, COURO, LUZ, BORDA, OURO, RIMA = cor("#140C1F"), cor("#2A0E12"), cor("#FFE9A6"), cor("#6E1B26"), cor("#E0A93E"), cor("#8E6CC9")
    c = Chapa(NOITE, 37)
    X0, Y0, X1, Y1 = 20, 8, 214, 113
    # o pano, com a barra vermelha de florzinhas
    c.ret(X0 - 9, Y0 - 8, X1 + 9, Y1, BORDA)
    for i in range(27):
        x = X0 - 5 + i * 7.9
        for y in (Y0 - 3.6,):
            c.poli([(x - 2, y), (x, y - 2), (x + 2, y), (x, y + 2)], OURO)
    for i in range(13):
        y = Y0 + 4 + i * 8
        for x in (X0 - 4.6, X1 + 4.6):
            c.poli([(x - 2, y), (x, y - 2), (x + 2, y), (x, y + 2)], OURO)
    c.ret(X0 - 0.8, Y0 - 0.8, X1 + 0.8, Y1, cor("#3A0F16"))
    pano = [(X0, Y0), (X1, Y0), (X1, Y1), (X0, Y1)]
    c.poli(pano, LUZ)
    m = c.mascara(pano, False)
    mancha, fio = c.ruido(30), c.ruido(0.5)
    tons = np.array([cor("#FFF6D2"), cor("#FFDF8E"), cor("#F4AE4C"), cor("#CF6E2C"), cor("#8A3A22")], dtype=np.float32)
    def aceso(p, x, y):
        d = np.hypot((x - 117) / 1.42, y - 40) / 84 + 0.035 * mancha
        k = np.clip(d, 0, 0.999) * 4
        i = np.minimum(k.astype(int), 3)
        q = tons[i] + (tons[i + 1] - tons[i]) * (k - i)[..., None]
        q = q * (1 + 0.03 * fio + 0.018 * np.sin(x * 7.2) + 0.018 * np.sin(y * 7.2))[..., None]
        return np.where(m[..., None], q, p)
    c.mudar(aceso)
    luz = c.im.copy()                                        # o pano limpo: é ele que aparece nos furos do couro
    furos = Image.new("1", c.im.size)
    fd = ImageDraw.Draw(furos)
    def furo(x, y, r, ry=None):
        ry = r if ry is None else ry
        fd.ellipse(((x - r) * S, (y - ry) * S, (x + r) * S, (y + ry) * S), fill=1)
    def corte(pts, g=0.9, g1=None):
        q = curva(pts)
        g1 = g if g1 is None else g1
        for i, (a, b) in enumerate(zip(q, q[1:])):
            for k in range(6):
                t = k / 6
                r = (g + (g1 - g) * (i + t) / len(q)) * S / 2
                x, y = (a[0] + (b[0] - a[0]) * t) * S, (a[1] + (b[1] - a[1]) * t) * S
                fd.ellipse((x - r, y - r, x + r, y + r), fill=1)
    def flor(x, y, e):
        furo(x, y, 0.55 * e)
        for k in range(6):
            a = k * math.pi / 3
            furo(x + math.cos(a) * 1.9 * e, y + math.sin(a) * 1.9 * e, 0.72 * e)

    # ------------------------------------------------ o galo de couro
    # a cauda: sete penas que acabam em caracol, cada uma com a sua fieira de furos
    for k, (a, b, d, r) in enumerate((((74, 76), (52, 84), (40, 78), 5.2), ((75, 72), (44, 74), (31, 62), 5.8), ((77, 67), (42, 60), (30, 43), 6.2), ((80, 63), (47, 44), (40, 25), 6.4), ((84, 60), (60, 34), (59, 15.5), 6.4),
                                      ((88, 59), (76, 34), (79, 18), 5.8))):
        q = bezier(a, b, d, n=22)
        gira = math.atan2(q[-1][1] - q[-4][1], q[-1][0] - q[-4][0])
        lado = 1 if k > 1 else -1
        ponta = [(q[-1][0] + math.cos(gira + lado * s * 0.62) * r * (0.12 + 0.13 * s), q[-1][1] + math.sin(gira + lado * s * 0.62) * r * (0.12 + 0.13 * s)) for s in range(1, 7)]
        c.traco(q, 3.0, COURO, 7.6, macio=False)
        c.bola(*q[-1], 4.5, tinta=COURO)
        for s in np.linspace(-2.1, 2.1, 7):                                                                    # babado da ponta
            c.bola(q[-1][0] + math.cos(gira + s) * 4.5, q[-1][1] + math.sin(gira + s) * 4.5, 1.25, tinta=COURO)
        corte([(q[-1][0] + math.cos(gira + 2.6 - s * 0.72) * (3.1 - s * 0.36), q[-1][1] + math.sin(gira + 2.6 - s * 0.72) * (3.1 - s * 0.36)) for s in range(8)], 1.05, 0.8)
        for i in range(6, 19, 3):
            furo(*q[i], 0.85 + i * 0.03)
        for i in range(7, 19, 2):
            dx, dy = q[i + 1][0] - q[i - 1][0], q[i + 1][1] - q[i - 1][1]
            n = math.hypot(dx, dy)
            e = (3.0 + 4.6 * i / 22) / 2 - 0.9
            for s in (-1, 1):
                furo(q[i][0] - dy / n * e * s, q[i][1] + dx / n * e * s, 0.36)
    corpo = [(70, 72), (76, 62), (88, 58), (101, 61), (112, 60), (119, 51), (121, 39), (126, 30), (134, 26.6), (143, 29), (147, 36), (145.4, 44), (142, 51), (141, 62), (136, 76), (124, 86), (106, 89), (88, 86), (76, 80)]
    c.forma(corpo, COURO)
    for i in range(10):                                                                                        # babado do peito
        t = i / 9
        x, y = bezier((141.4, 53), (142.6, 74), (126, 86), (106, 89.4), n=9)[i]
        c.bola(x, y, 1.9, tinta=COURO)
        furo(x - 0.6 * (1 - t), y - 0.6, 0.55)
    for k in range(5):                                                                                         # gola em meia-lua
        y = 46 + k * 4.6
        x0, x1 = 120.6 - k * 2.4, 142.6 - k * 0.5
        n = 5 + k // 2
        for i in range(n):
            u = (i + 0.5) / n
            x = x0 + (x1 - x0) * u
            corte([(x - 1.5, y + 0.4 * math.sin(u * 3)), (x, y + 2.0), (x + 1.5, y + 0.4 * math.sin(u * 3))], 0.72)
    flor(97, 73, 2.0)
    corte([(80, 71), (84, 64.6), (93, 62.6), (103, 64.6), (109, 70.6), (108, 78), (101, 82), (92, 82.6), (83, 79), (80, 71)], 0.85)  # a asa
    for i in range(7):
        a = 2.5 - i * 0.44
        corte([(98 + math.cos(a) * 9.4, 73 + math.sin(a) * 7.0), (98 + math.cos(a + 0.16) * 14.4, 73 + math.sin(a + 0.16) * 11.2)], 0.8, 0.5)
    for i in range(6):
        flor(116 + (i % 3) * 7.6 - (i // 3) * 3.4, 69.4 + (i // 3) * 7.4, 0.66)
    # cabeça: crista em chama, brinco de flor, olho comprido de sono
    for dx, dy, g in ((-9, -4, 3.4), (-5.4, -11, 4.0), (0.4, -14.6, 4.4), (6.4, -11.6, 3.8)):
        c.traco([(133 + dx * 0.4, 30), (133 + dx * 0.9, 30 + dy * 0.55), (133 + dx + 2.4, 30 + dy)], g + 1.6, COURO, 1.3)
        corte([(133 + dx * 0.5, 27), (133 + dx * 0.9 + 0.3, 29.4 + dy * 0.5), (133 + dx + 1.5, 31 + dy * 0.82)], 0.95, 0.5)
    c.forma([(145, 31.4, 1), (152, 32.6), (160, 38.6, 1), (152.4, 38.4), (146.6, 39.4, 1)], COURO)
    c.forma([(146.4, 40, 1), (151, 40.4), (154, 43, 1), (149, 43.6), (145, 43, 1)], COURO)
    c.forma([(144.6, 42.6, 1), (149.6, 47.4), (148.4, 54), (144.4, 54.6), (142.4, 48.6)], COURO)
    corte([(145.2, 46.4), (146.8, 50), (145.6, 52.6)], 1.0, 0.7)
    corte([(135.6, 35.6), (139.4, 33.4), (143.6, 35.4), (139.6, 37), (135.6, 35.6)], 0.7)
    furo(139.8, 35.4, 0.6)
    corte([(147.6, 36), (152, 36)], 0.6, 0.4)
    flor(131, 39.6, 0.62)
    # pernas
    for x, y, d in ((104, 86, -1), (118, 86, 4)):
        c.traco([(x, y), (x + d, 95), (x + d + 1, 104)], 3.6, COURO, 2.4)
        for a in (-6, 0.6, 7):
            c.traco([(x + d + 1, 103), (x + d + 1 + a * 0.6, 104.6), (x + d + 1 + a, 107)], 2.0, COURO, 1.0)
        for k in range(3):
            furo(x + d * (0.4 + k * 0.25), y + 5.4 + k * 4, 0.5)
    # a lua e as estrelas furadas num leque de couro, e duas galinhas de couro que bocejam
    c.traco([(188, 21), (181, 29), (183, 39), (192, 44), (200, 41)], 2.2, COURO, 1.6, barriga=5.4)
    for i in range(5):
        a = 2.05 + i * 0.5
        furo(193 + math.cos(-a) * 9.4, 31 - math.sin(-a) * -9.6, 0.7)
    for x, y, e in ((198, 27, 1.0), (171, 20, 0.8), (26.5, 20, 0.0)):
        if e:
            for k in range(4):
                a = k * math.pi / 2
                c.poli([(x + math.cos(a) * 4 * e, y + math.sin(a) * 4 * e), (x + math.cos(a + 0.8) * 1.2 * e, y + math.sin(a + 0.8) * 1.2 * e), (x + math.cos(a - 0.8) * 1.2 * e, y + math.sin(a - 0.8) * 1.2 * e)], COURO)
            c.bola(x, y, 1.1 * e, tinta=COURO)
    def galinha(x, e, sobe):
        j = lambda a, b, *r: (x - a * e, 110 - b * e) + r
        for a, b in ((-12.6, 17), (-14, 13), (-13.4, 9)):
            c.traco([j(-5, 8), j(a * 0.8, b * 0.9), j(a, b)], 3.2 * e, COURO, 3.8 * e)
            furo(*j(a * 0.92, b * 0.95)[:2], 0.7 * e)
        c.forma([j(-7, 9), j(-3, 12), j(1.6, 12.6), j(4.6, 17), j(6.0, 21.6), j(9.4, 22), j(10.4, 18), j(9.2, 11), j(5, 4.6), j(-2.6, 3.6)], COURO)
        c.forma([j(9.6, 21.4, 1), j(15, 23.4 + sobe, 1), j(10.4, 19, 1)], COURO)
        c.forma([j(10, 18.6, 1), j(13.6, 16.4, 1), j(9.6, 16.4, 1)], COURO)
        for a, b in ((5.6, 23.6), (7.8, 24.6), (9.6, 23.6)):
            c.bola(*j(a, b)[:2], 1.5 * e, tinta=COURO)
        corte([j(6.6, 19.4), j(7.8, 18.8), j(9.0, 19.4)], 0.55)
        corte([j(-4, 9), j(0, 10), j(4, 8.6), j(2, 6), j(-2.4, 6), j(-4, 9)], 0.6)
        furo(*j(0.6, 8)[:2], 0.8 * e)
        for a in (-0.6, 2.8):
            c.traco([j(a, 4.4), j(a, 0)], 1.1 * e, COURO)
    galinha(191, 0.98, 1.2)
    galinha(167, 0.72, 0.4)
    c.im.paste(luz, (0, 0), furos)
    # a sombra não é toda preta: o couro pintado deixa passar um pouco de vermelho perto da luz
    s = np.asarray(c.im, dtype=np.float32)
    preto = (np.abs(s - np.float32(COURO)).sum(axis=2) < 6) & m
    c.mudar(lambda p, x, y: np.where(preto[..., None], p + (np.clip(1 - np.hypot(x - 117, y - 40) / 84, 0, 1) ** 1.3)[..., None] * np.float32([66, 16, 10]), p))

    # ------------------------------------------------ do lado de cá do pano
    c.ret(0, Y1, L, A, NOITE)
    c.ret(4, Y1 - 1, L - 4, Y1 + 10, cor("#2C3A22"))                                                        # o tronco de bananeira que segura as varetas
    for i in range(44):
        x = 6 + i * 5.2
        c.traco([(x, Y1 - 0.4), (x + 1.4, Y1 + 4), (x, Y1 + 9.6)], 0.5, cor("#1B2616"))
    c.ret(4, Y1 - 1, L - 4, Y1 + 0.3, cor("#6E8A48"))
    # as varetas de osso
    OSSO = cor("#E8D5A8")
    for a, b, g in (((110, 86), (106, 133), 1.5), ((139, 62), (152, 131), 1.2)):
        c.traco([a, b], g + 1.0, COURO, macio=False)
        c.traco([a, b], g * 0.55, mistura(COURO, OSSO, 0.35), macio=False)
        t = (Y1 - a[1]) / (b[1] - a[1])
        c.traco([(a[0] + (b[0] - a[0]) * t, Y1), b], g, OSSO, macio=False)
    # as mãos: punho de manga roxa, dedos fechados em volta da vareta, com a luz do pano na beira
    def mao(x, y, v):
        j = lambda a, b, *r: (x + a * v, y + b) + r
        manga = [j(-7, 7, 1), j(-15, 16), j(-25, 23, 1), j(6, 23, 1), j(4, 12), j(3, 6, 1)]
        c.forma(manga, cor("#3B2560"))
        c.traco([j(-7, 7), j(-15, 16), j(-25, 23)], 0.9, RIMA)
        c.traco([j(-6.6, 8.8), j(-1, 10), j(3.4, 8)], 1.3, OURO)
        PELE, ESC = cor("#8A5236"), cor("#5E3322")
        c.forma([j(-6.6, 8), j(-7.6, 0), j(-4.6, -5), j(1, -6), j(4.4, -2), j(3.6, 7)], ESC)
        for k in range(4):
            yy = -5.6 + k * 3.1
            c.traco([j(-6.6 + k * 0.3, yy + 0.6), j(-1.6, yy - 0.8), j(3.6 - k * 0.3, yy + 1.0)], 3.3, ESC, 2.9)
            c.traco([j(-6.0 + k * 0.3, yy), j(-1.6, yy - 1.3), j(3.0 - k * 0.3, yy + 0.4)], 2.0, PELE, 1.7)
            c.traco([j(-5.6 + k * 0.3, yy - 1.1), j(-1.6, yy - 2.3), j(2.6 - k * 0.3, yy - 0.7)], 0.5, cor("#F0B070"))
        c.traco([j(-5.6, 3.6), j(-3.4, -3), j(0.4, -8.4)], 3.4, ESC, 2.6)
        c.traco([j(-5.2, 3.2), j(-3.2, -3.2), j(0.3, -8.4)], 2.0, PELE, 1.5)
        c.bola(*j(0.9, -9.2)[:2], 0.8, tinta=cor("#F6C890"))
    mao(106, 131, 1)
    mao(152.4, 131, -1)
    # o galo de verdade, enrolado de sono, com o bico debaixo da asa
    g = lambda a, b, *r: (40 + a, A - b) + r
    PRETO = cor("#0C0714")
    for q in ((g(-14, 10), g(-30, 16), g(-38, 10), g(-38, 2)), (g(-14, 14), g(-28, 25), g(-38, 20), g(-41, 9)), (g(-12, 18), g(-22, 33), g(-35, 31), g(-41, 20))):
        c.pluma([p_[:2] for p_ in q], 6.4, PRETO, RIMA, nervo=False)
    ave = [g(-18, 0, 1), g(-20, 9), g(-14, 18), g(-4, 21), g(4, 26), g(13, 29.4), g(22, 26), g(26, 18), g(25, 8), g(22, 0, 1)]
    c.forma(ave, PRETO)
    c.traco([q[:2] for q in ave[1:9]], 1.0, RIMA)
    for dx, h in ((5.4, 5.4), (9.6, 7.0), (14, 6.0)):                                                            # crista caída
        c.traco([g(dx + 3, 27), g(dx + 1.2, 27.6 + h * 0.5), g(dx - 1.6, 27 + h * 0.9)], 3.4, cor("#7E2436"), 2.0)
    c.traco([g(3.4, 26), g(13, 29.4), g(21, 27)], 0.8, RIMA)
    c.forma([g(-10, 3), g(-8, 13), g(2, 17), g(13, 15.4), g(18, 9), g(10, 3.6), g(0, 1)], cor("#1D1230"))         # a asa por cima do bico
    c.traco([g(-10, 3), g(-8, 13), g(2, 17), g(13, 15.4), g(18, 9)], 0.9, RIMA)
    for k in range(4):
        c.traco([g(-5 + k * 5, 12.4 - k * 0.5), g(-3 + k * 5, 8), g(-5.4 + k * 5, 4)], 0.6, mistura(RIMA, NOITE, 0.45))
    c.traco([g(8.4, 21.4), g(10.8, 20), g(13.4, 21.6)], 1.1, cor("#E8D5A8"))                                       # o olho fechado
    # a lamparina no chão, do outro lado
    b = lambda a, h, *r: (204 + a, A - h) + r
    for r_, k in ((17, 0.16), (11, 0.22), (6.5, 0.3)):
        c.mudar(lambda p, x, y, r_=r_, k=k: p + (np.clip(1 - np.hypot(x - 204, y - (A - 17)) / r_, 0, 1) * 255 * k)[..., None] * np.float32([1.0, 0.62, 0.2]))
    c.forma([b(-9, 9, 1), b(-6, 2.6), b(0, 1), b(6, 2.6), b(9, 9, 1)], cor("#8C5A22"))
    c.traco([b(-9, 9), b(9, 9)], 1.5, OURO)
    c.traco([b(-6.6, 5), b(0, 3.2), b(6.6, 5)], 0.7, cor("#5A3614"))
    c.forma([b(-2.4, 9.6, 1), b(-3.2, 13.6), b(0.6, 21, 1), b(3.2, 13.4), b(2.2, 9.6, 1)], cor("#F4AE4C"))
    c.forma([b(-1.2, 9.8, 1), b(-1.5, 12.4), b(0.3, 16.6, 1), b(1.6, 12.4), b(1.1, 9.8, 1)], cor("#FFF6D2"))
    return c.salvar("penumbra", 48)


# ---------------------------------------------------------------------------------------------------------------- tudo

def principal(args):
    ver = args[args.index("--ver") + 1] if "--ver" in args else None
    nomes = [a for a in args if a in FOLHAS] or list(FOLHAS)
    prontas = [(n, FOLHAS[n]()) for n in nomes]
    if ver:
        z = 4 if len(prontas) == 1 else 2
        larg = (L * z + 12) * (1 if len(prontas) == 1 else 2)
        linhas = (len(prontas) + (0 if len(prontas) == 1 else 1)) // (1 if len(prontas) == 1 else 2)
        alto = A * z + 12 + (100 * z + 12 if len(prontas) == 1 else 0)
        f = Image.new("RGB", (larg, alto * linhas), (40, 34, 30))
        for i, (_, (grande, livro)) in enumerate(prontas):
            x, y = (i % 2) * (L * z + 12) + 6 if len(prontas) > 1 else 6, i // 2 * alto + 6 if len(prontas) > 1 else 6
            f.paste(grande.convert("RGB").resize((L * z, A * z), Image.NEAREST), (x, y))
            if len(prontas) == 1:
                f.paste(livro.convert("RGB").resize((156 * z, 100 * z), Image.NEAREST), (x, y + A * z + 12))
        f.save(ver)
    print({n: [p.size for p in ps] for n, ps in prontas})


if __name__ == "__main__":
    principal(sys.argv[1:])
