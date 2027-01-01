"""Os cenários atrás do galeto nas telas: um para cada região do mundo, em três camadas que andam um pouco cada uma.

  <regiao>_ceu    o céu e o que está longe (sem buraco nenhum)
  <regiao>_meio   o que está no meio do caminho
  <regiao>_chao   o chão onde o galeto pisa e as plantas da beira

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/cenario/
Uso: python -I -X utf8 ferramentas/gerar_cenarios.py [pasta de saída] [--so campina,neve]

Cada camada tem 192×128. A linha do chão passa em y = 92; o meio (x = 96) fica livre, que é onde o galeto está. A luz vem do alto à
esquerda, as sombras puxam para o azul, e o que está longe toma a cor do céu.
"""
import math
import sys
import zlib
from pathlib import Path

import numpy as np
from PIL import Image

L, A, CHAO, MEIO = 192, 128, 92, 96
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - 15 / 32


def rgb(c):
    return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) if isinstance(c, str) else np.array(c, float)


def mistura(a, b, t):
    return rgb(a) + (rgb(b) - rgb(a)) * t


def rampa(c, sombra="1A2040", luz="FFF6D0"):
    """Cinco tons de uma cor: a sombra esfria e a luz esquenta."""
    return [mistura(c, sombra, 0.56), mistura(c, sombra, 0.3), rgb(c), mistura(c, luz, 0.24), mistura(c, luz, 0.48)]


class Camada:
    def __init__(self, r):
        self.c = np.zeros((A, L, 4))
        self.r = r

    def ponto(self, x, y, c, alfa=1.0):
        x, y = math.floor(x + 0.5), math.floor(y + 0.5)
        if 0 <= x < L and 0 <= y < A:
            velho = self.c[y, x]
            if alfa >= 1 or velho[3] == 0:
                self.c[y, x] = [*rgb(c), 255 * alfa if velho[3] == 0 else 255]
            else:
                self.c[y, x, :3] = velho[:3] + (rgb(c) - velho[:3]) * alfa

    def caixa(self, x, y, w, h, c, alfa=1.0):
        for j in range(int(h)):
            for i in range(int(w)):
                self.ponto(x + i, y + j, c, alfa)

    # ---- céu ----
    def ceu(self, *faixas, ate=CHAO + 6):
        """De cima para baixo, com a passagem pontilhada entre uma faixa e outra."""
        n = len(faixas) - 1
        passos = n * 4
        for y in range(A):
            for x in range(L):
                t = min(1, y / ate) * passos + BAYER[y % 4, x % 4] * 0.9
                t = max(0, min(passos, round(t))) / 4
                i = min(int(t), n - 1)
                self.c[y, x] = [*mistura(faixas[i], faixas[i + 1], t - i), 255]

    def astro(self, x, y, raio, c, halo, aneis=3, crateras=False):
        for k in range(aneis, 0, -1):
            rr = raio + k * 5
            for j in range(-rr, rr + 1):
                for i in range(-rr, rr + 1):
                    if math.hypot(i, j) <= rr:
                        self.ponto(x + i, y + j, halo, 0.16)
        for j in range(-raio, raio + 1):
            for i in range(-raio, raio + 1):
                d = math.hypot(i, j)
                if d <= raio + 0.2:
                    self.ponto(x + i, y + j, mistura(c, "FFFFFF", 0.5) if d < raio * 0.62 and i + j < raio * 0.5 else c)
        if crateras:
            for i, j, q in ((-3, -2, 2), (3, 2, 2), (2, -4, 1), (-2, 4, 1)):
                for dx in range(q):
                    for dy in range(q):
                        self.ponto(x + i + dx, y + j + dy, mistura(c, "60607A", 0.24))

    def estrelas(self, n, ate, cores=("FFFFFF", "C8D0F0", "FFE8B8")):
        for _ in range(n):
            x, y = self.r.integers(L), self.r.integers(ate)
            self.ponto(x, y, cores[self.r.integers(len(cores))], 0.45 + 0.5 * self.r.random())

    def nuvem(self, x, y, w, c="FFFFFF", sombra="A9C6DE", cheia=1.0):
        """Montes redondos sobre um pé reto: claro em cima, sombra embaixo."""
        bolas = []
        n = max(3, w // 7)
        for k in range(n):
            t = (k + 0.5) / n
            raio = (0.35 + 0.65 * math.sin(math.pi * t)) * w * 0.17 * cheia + self.r.random() * 1.6
            bolas.append((x + t * w, y - raio * 0.25, raio))
        for j in range(int(y - w * 0.3), y + 3):
            for i in range(int(x - 4), int(x + w + 5)):
                d = max((1 - math.hypot(i - a, (j - b) * 1.05) / q for a, b, q in bolas), default=-1)
                if d >= 0 and j <= y + 1:
                    alto = min(math.hypot(i - a, (j - b) * 1.05) / q + (j - b) / q * 0.75 + (i - a) / q * 0.25 for a, b, q in bolas if math.hypot(i - a, (j - b) * 1.05) <= q)
                    self.ponto(i, j, sombra if j >= y or alto > 0.95 else mistura(c, sombra, 0.42) if alto > 0.5 else c)

    # ---- relevo ----
    def perfil(self, base, alto, bicos, fase, aspero=0.0):
        """A linha de um morro: ondas de tamanhos diferentes e, se for pedra, quebrada."""
        x = np.arange(L)
        y = sum(math.pow(0.55, k) * np.sin(x / (34 / (k + 1)) * bicos + fase * (k + 1.7)) for k in range(4)) / 2.2
        if aspero:
            y = y + np.repeat(self.r.normal(0, aspero, L // 3 + 1), 3)[:L]
        return np.round(base - alto * (0.5 + 0.5 * np.clip(y, -1, 1))).astype(int)

    def morro(self, perfil, tons, ate=A, manchas=0.1):
        """Cheio do perfil para baixo: a beira acesa, a encosta virada para a luz mais clara."""
        for x in range(L):
            topo = perfil[x]
            sobe = perfil[max(0, x - 3)] - perfil[min(L - 1, x + 3)]
            for y in range(max(0, topo), ate):
                f = y - topo
                funda = 7 + 4 * math.sin(x / 5.3) + 2 * math.sin(x / 2.1)   # a sombra da encosta acaba em dobras, não em listras
                t = 3 if f == 0 else 1 if sobe < 0 and f < funda * min(1, -sobe / 2) else 2
                if f == 1 and sobe >= 0 and (x % 3):
                    t = 3
                if f > 1 and self.r.random() < manchas:
                    t = max(0, t - 1) if self.r.random() < 0.6 else min(3, t + 1)
                self.ponto(x, y, tons[t])

    def pico(self, cx, base, alto, larga, tons, neve=None, quanto=0.3):
        """Uma montanha de faces: quinas que descem em zigue-zague, neve escorrendo no alto."""
        quina = cx
        for j in range(alto):
            y = base - alto + j
            meia = larga / 2 * ((j + 1) / alto) ** 0.92
            quina += self.r.choice([-1, 0, 0, 1, 1]) * (0.8 if j > 2 else 0.2)
            esq, dir_ = cx - meia + self.r.integers(-1, 2) * (j > 4), cx + meia + self.r.integers(-1, 2) * (j > 4)
            for x in range(int(esq), int(dir_) + 1):
                t = 3 if x < quina - meia * 0.45 and self.r.random() < 0.8 else 2 if x < quina else 1 if x < quina + meia * 0.55 else 0
                risco = (x * 2 + y * 3 + int(cx)) % 17 < 2
                c = tons[max(0, t - risco)]
                if neve is not None:
                    limite = alto * quanto + 4 * math.sin(x * 0.9 + cx) + 3 * math.sin(x * 0.37)
                    if j < limite:
                        c = neve[2] if x < quina else neve[1] if j < limite - 2 else neve[0]
                self.ponto(x, y, c)

    # ---- plantas ----
    def copa(self, cx, cy, raio, tons, achatada=1.0, bolas=7, flor=None, quantas=0.05):
        """Uma copa de folhas: montes que se cobrem, cada um com a sua luz."""
        lista = [(cx, cy, raio * 0.72)]
        for k in range(bolas):
            ang = 2 * math.pi * k / bolas + self.r.random() * 0.7
            lista.append((cx + math.cos(ang) * raio * 0.56, cy + math.sin(ang) * raio * 0.5 * achatada, raio * (0.4 + 0.16 * self.r.random())))
        lista.sort(key=lambda b: b[1])
        x0, x1 = int(cx - raio * 1.3), int(cx + raio * 1.3) + 1
        y0, y1 = int(cy - raio * 1.3), int(cy + raio * 1.3) + 1
        for y in range(y0, y1):
            for x in range(x0, x1):
                dentro = None
                for a, b, q in lista:
                    dx, dy = (x - a) / q, (y - b) / (q * achatada)
                    d = math.hypot(dx, dy)
                    if d <= 1 - 0.16 * self.r.random():
                        dentro = (dx * 0.55 + dy * 0.85, d)
                if dentro is None:
                    continue
                geral = ((x - cx) * 0.4 + (y - cy) * 0.8) / raio
                v = dentro[0] * 0.75 + geral * 0.55 + BAYER[y % 4, x % 4] * 0.34
                t = 4 if v < -0.72 else 3 if v < -0.28 else 2 if v < 0.24 else 1 if v < 0.72 else 0
                c = tons[t]
                if flor is not None and self.r.random() < quantas:
                    c = flor
                self.ponto(x, y, c)

    def tronco(self, x, pe, alto, grosso, tons, torto=0.0, raiz=True):
        for j in range(int(alto)):
            t = j / alto
            cx = x + torto * math.sin(t * 2.2) * 6
            g = grosso * (1 - 0.34 * t) + (max(0, 3 - j) * 0.7 if raiz else 0)
            for i in range(int(round(cx - g / 2)), int(round(cx + g / 2)) + 1):
                v = (i - cx) / max(1, g / 2)
                k = 3 if v < -0.45 else 2 if v < 0.25 else 1 if v < 0.75 else 0
                if (i * 3 + j) % 7 == 0:
                    k = max(0, k - 1)
                self.ponto(i, pe - j, tons[k])
        return x + torto * math.sin(2.2) * 6

    def arvore(self, x, pe, alto, raio, folha, casca, torto=0.0, achatada=0.9, flor=None, quantas=0.05):
        topo = self.tronco(x, pe, alto, max(2, raio / 4), casca, torto)
        self.copa(topo, pe - alto - raio * 0.34, raio, folha, achatada, flor=flor, quantas=quantas)

    def pinheiro(self, x, pe, alto, tons, casca, neve=None):
        self.caixa(x - 1, pe - 4, 3, 5, casca[1])
        self.caixa(x - 1, pe - 4, 1, 5, casca[3])
        andares = max(3, alto // 7)
        for k in range(andares):
            y0 = pe - 3 - alto + k * alto / (andares + 0.6)
            h = alto / andares * 1.5
            larga = 2 + (k + 1) / andares * alto * 0.27
            for j in range(int(h)):
                meia = larga * (j + 1) / h
                y = int(y0 + j)
                for i in range(-int(round(meia)), int(round(meia)) + 1):
                    v = i / max(1, meia)
                    t = 3 if v < -0.55 else 2 if v < 0.1 else 1 if v < 0.65 else 0
                    if j > h - 2.2:
                        if (i + k) % 3 == 0:
                            continue
                        t = max(0, t - 1)
                    c = tons[t]
                    if neve is not None and j < h * 0.42 + (i % 3) and j > 0 and v < 0.55:
                        c = neve[2] if v < 0.1 else neve[1]
                    self.ponto(x + i, y, c)

    def capim(self, x, pe, alto, tons, folhas=5):
        for k in range(folhas):
            lado = (k - (folhas - 1) / 2) / max(1, folhas - 1) * 2
            h = alto * (1 - 0.3 * abs(lado)) * (0.8 + 0.4 * self.r.random())
            for j in range(int(h)):
                self.ponto(x + lado * (j / max(1, h)) ** 1.6 * h * 0.5 + (k - folhas // 2) * 0.6, pe - j, tons[min(4, 1 + int(j / h * 3.4))])

    def flor(self, x, pe, c, alto=4, miolo="FFE27A", haste="4A8A3A"):
        for j in range(alto):
            self.ponto(x, pe - j, haste)
        y = pe - alto
        for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            self.ponto(x + i, y + j, mistura(c, "FFFFFF", 0.25) if i + j < 0 else c)
        self.ponto(x, y, miolo)

    def pedra(self, x, pe, w, h, tons, musgo=None):
        for j in range(h):
            meia = w / 2 * math.sqrt(max(0, 1 - ((h - 1 - j - h * 0.15) / h) ** 2)) if j < h * 0.8 else w / 2
            for i in range(-int(meia), int(meia) + 1):
                v = i / (w / 2) * 0.6 + (j / h - 0.5)
                t = 4 if v < -0.66 else 3 if v < -0.28 else 2 if v < 0.2 else 1 if v < 0.55 else 0
                c = tons[t]
                if musgo is not None and j < h * 0.34 + (i * 7 % 3):
                    c = musgo[3 if v < -0.3 else 2]
                self.ponto(x + i, pe - h + 1 + j, c)

    # ---- chão ----
    def chao(self, tons, terra=None, beira=None, clareira=True, tufos=70, riscos=0.0):
        """O chão em faixas que se alargam para perto, a clareira mais clara no meio e a beira da frente na sombra."""
        ondas = np.round(1.2 * np.sin(np.arange(L) / 9) + 0.8 * np.sin(np.arange(L) / 3.7)).astype(int)
        for x in range(L):
            for y in range(CHAO + ondas[x], A):
                f = (y - CHAO) / (A - CHAO)
                v = 0.52 - f * 0.5 + 0.13 * math.sin(x / 7 + y * 0.9) * math.sin(y / 2.3 + x / 21) + BAYER[y % 4, x % 4] * 0.22
                dist = math.hypot((x - MEIO) / 46, (y - CHAO - 16) / 12)
                if clareira and dist < 1:
                    v += 0.26 * (1 - dist) ** 0.5
                t = 4 if v > 0.86 else 3 if v > 0.56 else 2 if v > 0.3 else 1 if v > 0.06 else 0
                c = tons[t]
                if terra is not None and clareira and dist < 0.93 + 0.05 * math.sin(abs(x - MEIO) / 2.6) + 0.05 * math.sin(y * 2.1 + x * 0.8):
                    c = terra[min(4, t)]
                if riscos and (y * 5 + int(3 * math.sin(x / 11))) % 9 == 0 and self.r.random() < riscos:
                    c = tons[max(0, t - 1)]
                self.ponto(x, y, c)
            self.ponto(x, CHAO + ondas[x], (beira or tons)[4 if x % 5 else 3])
        for _ in range(tufos):
            x, y = self.r.integers(L), self.r.integers(CHAO + 2, A)
            if math.hypot((x - MEIO) / 42, (y - CHAO - 16) / 11) < 1:
                continue
            k = min(4, 3 - int((y - CHAO) / 14))
            self.ponto(x, y, tons[k]), self.ponto(x + 1, y - 1, tons[k]), self.ponto(x - 1, y - 1, tons[max(0, k - 1)])
        return ondas

    def agua(self, topo, tons, ate=A, brilho="FFFFFF", quanto=1.0):
        for y in range(topo, ate):
            f = (y - topo) / max(1, ate - topo)
            for x in range(L):
                v = 0.9 - f + BAYER[y % 4, x % 4] * 0.3
                self.ponto(x, y, tons[4 if v > 0.9 else 3 if v > 0.62 else 2 if v > 0.36 else 1 if v > 0.1 else 0])
        for _ in range(int((ate - topo) * 2.4 * quanto)):
            y = self.r.integers(topo + 1, ate)
            f = (y - topo) / max(1, ate - topo)
            self.caixa(self.r.integers(L), y, self.r.integers(3, 6 + int(f * 12)), 1, mistura(tons[3], brilho, 0.5), 0.8)
        self.caixa(0, topo, L, 1, mistura(tons[4], brilho, 0.55))

    def imagem(self):
        return Image.fromarray(np.clip(np.round(self.c), 0, 255).astype(np.uint8), "RGBA")


CASCA, CASCA_ESCURA = rampa("7A5232"), rampa("54382A")
PEDRA = rampa("8C929C", "20264A", "FFFFFF")


def campina(ceu, meio, chao):
    ceu.ceu("4F9FE0", "7CC0EE", "B4DFF4", "F4F0D2"), ceu.astro(142, 24, 9, "FFE27A", "FFF3BE")
    ceu.nuvem(18, 34, 46), ceu.nuvem(84, 22, 30), ceu.nuvem(128, 54, 40)
    ceu.morro(ceu.perfil(84, 18, 0.7, 1.0), [mistura(t, "A9D4E6", 0.5) for t in rampa("7DB660")])
    ceu.morro(ceu.perfil(92, 15, 1.0, 3.1), [mistura(t, "A9D4E6", 0.24) for t in rampa("74B04E")])
    meio.morro(meio.perfil(96, 10, 1.3, 5.0), rampa("66A844"))
    casca = CASCA
    meio.arvore(34, 92, 13, 13, rampa("4F9440"), casca), meio.arvore(160, 93, 11, 11, rampa("5CA046"), casca)
    for x in (128, 141):                                          # fardos de feno
        for j in range(8):
            for i in range(11):
                t = 4 if j == 0 else 3 if i < 4 else 2 if i < 8 else 1
                meio.ponto(x + i, 86 + j, rampa("E2AE44")[t] if i not in (3, 7) else rampa("B4442E")[t])
    for x in range(52, 82, 7):                                    # a cerca
        meio.caixa(x, 84, 2, 9, casca[2]), meio.caixa(x, 84, 1, 9, casca[3])
    meio.caixa(50, 86, 32, 1, casca[3]), meio.caixa(50, 89, 32, 1, casca[2])
    chao.chao(rampa("5FA83E"), rampa("C79A5C"))
    for x, y, c in ((40, 104, "F0533C"), (46, 109, "FFFFFF"), (52, 101, "FFD23E"), (141, 103, "FFFFFF"), (147, 109, "FFD23E"), (152, 102, "F0533C"), (36, 116, "FFD23E"), (158, 117, "F0533C"),
                    (58, 120, "FFFFFF"), (134, 121, "FFD23E"), (22, 106, "FFFFFF"), (172, 108, "FFD23E")):
        chao.flor(x, y, c)
    for x, y in ((30, 112), (48, 118), (150, 116), (164, 112), (12, 118), (182, 120), (64, 125), (128, 126)):
        chao.capim(x, y, 9, rampa("5FA83E"))


def bosque(ceu, meio, chao):
    ceu.ceu("78B8EA", "AAD4F2", "F2DCEC", "FFEFE4"), ceu.nuvem(108, 30, 42, "FFFFFF", "D8C4DC"), ceu.nuvem(24, 44, 30, "FFFFFF", "D8C4DC")
    ceu.morro(ceu.perfil(84, 20, 0.8, 2.2), [mistura(t, "DCD6EC", 0.55) for t in rampa("8FBF74")])
    for x, r in ((20, 10), (46, 8), (70, 9), (124, 9), (150, 8), (176, 10)):
        ceu.copa(x, 82 - r * 0.3, r, [mistura(t, "E6DCEE", 0.42) for t in rampa("F09CC2", "6A3A78")])
    meio.morro(meio.perfil(97, 8, 1.1, 0.6), rampa("78B454"))
    rosa, palida = rampa("F29AC0", "7A3A78", "FFFFFF"), rampa("F8BCD4", "8A4A84", "FFFFFF")
    meio.arvore(30, 95, 21, 19, rosa, CASCA_ESCURA, 0.5, flor=rgb("FFF2F8")), meio.arvore(164, 95, 19, 18, palida, CASCA_ESCURA, -0.5, flor=rgb("FFF2F8"))
    branca = rampa("E4E2DA", "4A4A62", "FFFFFF")
    topo = meio.tronco(134, 94, 20, 3, branca)
    for j in (4, 9, 15):
        meio.caixa(133, 94 - j, 2, 1, "3A3440")
    meio.copa(topo, 70, 11, rampa("86BE4C"))
    chao.chao(rampa("6CB048"), rampa("B98E64"))
    for _ in range(150):                                          # pétalas no chão
        x, y = chao.r.integers(L), chao.r.integers(CHAO + 1, A)
        chao.ponto(x, y, ("F8C0D8", "F09CC0", "FFF2F8")[chao.r.integers(3)]), chao.ponto(x + 1, y, "F8C0D8")
    for x, y, c in ((42, 106, "B46AE0"), (48, 112, "FFFFFF"), (148, 106, "FFFFFF"), (154, 113, "B46AE0"), (36, 119, "F06AA0"), (160, 121, "F06AA0")):
        chao.flor(x, y, c)
    for x, y in ((30, 110), (162, 112), (54, 122), (138, 124)):
        chao.capim(x, y, 8, rampa("6CB048"))


def mata_escura(ceu, meio, chao):
    ceu.ceu("1E1A3C", "3A2E5E", "66507E", "A07C90"), ceu.estrelas(30, 50), ceu.astro(146, 26, 10, "F0E6CC", "B8A4D0", 3, True)
    ceu.morro(ceu.perfil(82, 16, 1.0, 0.8), [mistura(t, "66507E", 0.5) for t in rampa("3A3458", "0E0C22", "A898D0")])
    for x, r in ((16, 13), (42, 11), (66, 12), (122, 11), (152, 13), (178, 12)):
        ceu.copa(x, 78, r, [mistura(t, "55446E", 0.5) for t in rampa("3E5A46", "14122C", "9AA8C8")])
    meio.morro(meio.perfil(97, 6, 1.2, 1.5), rampa("3C4E38", "100E20", "A8B890"))
    verde = rampa("3A6238", "0E1024", "B8C890")
    meio.arvore(28, 95, 24, 21, verde, rampa("4A342A", "0E0C1C")), meio.arvore(168, 95, 23, 20, verde, rampa("4A342A", "0E0C1C"))
    caule = rampa("E0D2B4", "2A2040")
    for x, alto, r, c in ((58, 19, 13, "CC3E30"), (136, 15, 11, "A87448")):  # cogumelos gigantes
        for j in range(alto):
            for i in range(-2, 3):
                meio.ponto(x + i, 94 - j, caule[3 if i < -1 else 2 if i < 1 else 1])
        tons = rampa(c, "24122E")
        for j in range(r):
            meia = r * math.sin(math.acos(1 - (j + 1) / r)) if j < r * 0.7 else r
            for i in range(-int(meia), int(meia) + 1):
                v = i / r * 0.6 + j / r - 0.5
                meio.ponto(x + i, 94 - alto - r + j + 3, tons[4 if v < -0.6 else 3 if v < -0.2 else 2 if v < 0.25 else 1])
        meio.caixa(x - r + 1, 94 - alto + 3, r * 2 - 1, 1, tons[0])
        if r == 13:
            for a, b in ((-7, -5), (-1, -8), (5, -4), (-3, -3), (8, -2)):
                meio.caixa(x + a, 94 - alto + b + 2, 2, 2, "F6ECDC")
    chao.chao(rampa("4A6238", "100E20", "C8CC90"), rampa("6A523E", "141022"))
    for x, y in ((40, 108), (150, 110)):                          # abóboras acesas
        tons = rampa("E4882A", "3A1428")
        for j in range(9):
            for i in range(11):
                if (i in (0, 10)) and j in (0, 8):
                    continue
                chao.ponto(x + i, y - 9 + j, tons[3 if i < 3 or j == 0 else 1 if i > 8 or i in (5,) and j < 2 else 2])
        for i, j in ((2, 3), (3, 3), (7, 3), (8, 3), (3, 2), (7, 2), (2, 6), (3, 6), (4, 6), (5, 6), (6, 6), (7, 6), (8, 6), (4, 5), (6, 5)):
            chao.ponto(x + i, y - 9 + j, "FFF0A0")
        chao.caixa(x + 5, y - 11, 1, 2, "5E8A3A")
    for x, y, c in ((60, 120, "CC3E30"), (66, 123, "CC3E30"), (130, 121, "C89A68"), (28, 118, "C89A68")):
        chao.caixa(x, y - 3, 2, 4, "E4D8C0"), chao.caixa(x - 2, y - 5, 6, 2, c), chao.caixa(x - 1, y - 6, 4, 1, mistura(c, "FFFFFF", 0.3))
    for x, y in ((22, 112), (168, 114), (48, 125), (142, 126)):
        chao.capim(x, y, 8, rampa("4A6238", "100E20", "C8CC90"))


def brejo(ceu, meio, chao):
    ceu.ceu("6E9478", "94B08A", "C4CA9C", "E6DEB0"), ceu.astro(60, 32, 8, "F6EEC0", "EEE8B8", 2)
    ceu.morro(ceu.perfil(84, 16, 0.9, 4.0), [mistura(t, "B4C094", 0.5) for t in rampa("5E7C4C", "1E2A34")])
    for x, r in ((14, 12), (40, 9), (128, 10), (150, 9), (180, 12)):
        ceu.copa(x, 78, r, [mistura(t, "AEBC90", 0.42) for t in rampa("5A7A42", "1E2A34")])
    meio.agua(86, rampa("6E8E62", "1A2C34", "E8EEB8"), 98, "F4F4C8", 1.4)
    folha, casca = rampa("587A38", "16242C"), rampa("5E4A34", "141A24")
    for x, r, t in ((28, 20, 0.6), (166, 19, -0.6)):
        meio.arvore(x, 97, 24, r, folha, casca, t, 0.75)
        for i in range(-r + 2, r, 3):                             # cipós pendurados
            topo = 76 - int(abs(i) * 0.2)
            for j in range(7 + int(meio.r.integers(13))):
                meio.ponto(x + t * 5 + i + (j // 5) % 2, topo + j, folha[3 if j % 3 else 2])
    for x in (116, 124):
        meio.tronco(x, 96, 9, 3, casca)
    verde = rampa("5E7E3C", "16242C")
    chao.chao(verde, rampa("7E6A44", "1A2028"))
    for x in (34, 39, 44, 150, 156, 161, 20, 176):                # taboas
        h = 18 + int(chao.r.integers(9))
        for j in range(h):
            chao.ponto(x + (j // 9), 106 - j, verde[4 if j % 4 else 3])
        chao.caixa(x + h // 9 - 1, 106 - h - 4, 2, 6, "6E4528"), chao.caixa(x + h // 9 - 1, 106 - h - 4, 1, 6, "96683E")
    for x, y in ((46, 121), (138, 123), (66, 126)):               # folhas de ninfeia numa poça
        chao.caixa(x - 7, y - 1, 18, 3, "4E7468"), chao.caixa(x - 5, y - 2, 14, 1, "88AC8C"), chao.caixa(x - 5, y, 7, 2, "6FAE4A"), chao.caixa(x - 5, y, 7, 1, "96CC66"), chao.caixa(x + 4, y + 1, 4, 1, "6FAE4A")
        chao.ponto(x - 2, y - 1, "F8C8DC"), chao.ponto(x - 1, y - 1, "F8C8DC"), chao.ponto(x - 2, y - 2, "FFFFFF")
    for x, y in ((28, 114), (164, 116), (56, 112), (136, 111)):
        chao.capim(x, y, 9, verde)


def taiga(ceu, meio, chao):
    ceu.ceu("6C9AB8", "98BCCC", "C8DAD4", "ECE8D0"), ceu.nuvem(20, 30, 40, "F4F8F4", "AFC6CE"), ceu.nuvem(120, 40, 46, "F4F8F4", "AFC6CE")
    pedra, neve = [mistura(t, "B4CCD0", 0.42) for t in rampa("788896", "20304A", "FFFFFF")], [rgb("B8D0DC"), rgb("DCEAEE"), rgb("FFFFFF")]
    ceu.pico(52, 92, 52, 92, pedra, neve, 0.22), ceu.pico(138, 92, 60, 100, pedra, neve, 0.24)
    ceu.caixa(0, 91, L, 8, mistura("56764A", "A8C2C6", 0.3))
    longe = [mistura(t, "A8C2C6", 0.38) for t in rampa("3E6A56", "14283A")]
    for x in range(-2, L + 6, 9):
        ceu.pinheiro(x + int(ceu.r.integers(-2, 3)), 92, 18 + int(ceu.r.integers(9)), longe, longe)
    meio.morro(meio.perfil(97, 6, 1.1, 2.0), rampa("56764A", "14283A"))
    verde = rampa("2F6048", "0E1E34", "D0E8A8")
    for x, h in ((18, 44), (40, 54), (58, 32), (136, 34), (152, 56), (176, 46)):
        meio.pinheiro(x, 95, h, verde, CASCA)
    chao.chao(rampa("5A7E42", "14283A"), rampa("8A6844", "1A1E34"))
    for x, y, w, h in ((40, 110, 15, 9), (154, 113, 18, 11), (30, 122, 10, 6)):
        chao.pedra(x, y, w, h, PEDRA, rampa("6A9A48"))
    for x, y in ((54, 117), (138, 118), (166, 124), (24, 112)):   # moitas de frutinhas
        chao.copa(x, y - 3, 6, rampa("3E7438", "0E1E34"), 0.8, 5, rgb("E0402E"), 0.1)
    for x, y in ((48, 125), (146, 126), (62, 108), (132, 107)):
        chao.capim(x, y, 8, rampa("5A7E42", "14283A"))


def neve(ceu, meio, chao):
    ceu.ceu("5C9AD4", "8CC0E6", "C4E0F2", "F2F6F6"), ceu.nuvem(112, 26, 44, "FFFFFF", "B4D0E6")
    for k, (c, y) in enumerate((("8CF0C8", 22), ("A8B8FF", 30))):   # a aurora, mesmo de dia, bem fraca
        for x in range(L):
            topo = y + 7 * math.sin(x / 17 + k * 2) + 3 * math.sin(x / 6)
            for j in range(13):
                if (x + j) % 2 == 0 or j < 5:
                    ceu.ponto(x, topo - j, c, 0.34 * (1 - j / 13))
    gelo = [mistura(t, "C4DCEE", 0.34) for t in rampa("8CAED0", "2A4478", "FFFFFF")]
    branco = [rgb("B4D0EA"), rgb("DCECF8"), rgb("FFFFFF")]
    ceu.pico(40, 92, 48, 84, gelo, branco, 0.5), ceu.pico(150, 92, 58, 96, gelo, branco, 0.5), ceu.pico(96, 92, 34, 70, gelo, branco, 0.6)
    tons = rampa("DCEBF8", "4A78B4", "FFFFFF")
    meio.morro(meio.perfil(96, 9, 1.0, 0.3), tons, manchas=0.04)
    verde = rampa("3C6E66", "12284A", "D8F0F0")
    for x, h in ((20, 40), (42, 48), (162, 50), (182, 38)):
        meio.pinheiro(x, 95, h, verde, CASCA_ESCURA, branco)
    cristal = rampa("7CC8F0", "2A5AA0", "FFFFFF")
    for x, h, w in ((128, 26, 7), (136, 36, 9), (145, 20, 6)):     # pontas de gelo
        for j in range(h):
            meia = w / 2 * min(1, (j + 1) / (h * 0.55))
            for i in range(-int(meia), int(meia) + 1):
                v = i / max(1, w / 2)
                meio.ponto(x + i + (h - j) // 9, 95 - h + j, cristal[4 if v < -0.5 else 3 if v < 0 else 2 if v < 0.55 else 1])
    chao.chao(tons, rampa("C4DAEE", "4A78B4", "FFFFFF"), tufos=0)
    for x, y, w, h in ((38, 111, 16, 8), (156, 114, 18, 9)):
        chao.pedra(x, y, w, h, rampa("8C9CB4", "22345E", "FFFFFF"))
        chao.caixa(x - w // 2 + 3, y - h, w - 6, 2, "FFFFFF"), chao.caixa(x - w // 2 + 2, y - h + 2, w - 5, 1, "E4F0FA")
    for _ in range(40):
        x, y = chao.r.integers(L), chao.r.integers(CHAO + 2, A)
        chao.ponto(x, y, "FFFFFF"), chao.ponto(x + 1, y, "FFFFFF")
    for x, y in ((56, 120), (136, 122), (26, 120)):
        chao.capim(x, y, 7, rampa("A8C4D8", "3A5A8A", "FFFFFF"), 3)


def picos(ceu, meio, chao):
    ceu.ceu("3E74B4", "6AA2D2", "A8CEE6", "E4EEEE"), ceu.nuvem(8, 72, 50), ceu.nuvem(134, 66, 54), ceu.nuvem(76, 30, 26)
    azul, branco = [mistura(t, "A8CEE6", 0.38) for t in rampa("7886A0", "1E2C58", "FFFFFF")], [rgb("B0C8E0"), rgb("DCE8F2"), rgb("FFFFFF")]
    ceu.pico(30, 92, 50, 76, azul, branco, 0.36), ceu.pico(164, 92, 58, 84, azul, branco, 0.36), ceu.pico(98, 92, 74, 96, azul, branco, 0.34)
    cinza = rampa("78808E", "1C2244", "FFFFFF")
    meio.pico(20, 100, 46, 64, cinza, branco, 0.24), meio.pico(176, 100, 52, 70, cinza, branco, 0.26)
    meio.nuvem(36, 88, 40, "FFFFFF", "B8D0E4"), meio.nuvem(118, 90, 44, "FFFFFF", "B8D0E4")
    cobre = rampa("D08A54", "3A2040")
    meio.caixa(140, 52, 2, 40, cobre[2]), meio.caixa(140, 52, 1, 40, cobre[4]), meio.caixa(138, 50, 6, 3, cobre[3]), meio.caixa(140, 44, 2, 6, cobre[4])
    chao.chao(rampa("868C98", "1C2244", "FFFFFF"), rampa("A09A94", "262648", "FFFFFF"), tufos=20)
    for x, y, w, h in ((36, 110, 20, 13), (158, 112, 22, 15), (54, 120, 11, 6), (140, 122, 12, 7), (22, 122, 14, 9)):
        chao.pedra(x, y, w, h, PEDRA)
        chao.caixa(x - w // 2 + 4, y - h + 1, w - 8, 1, "FFFFFF")
    for x, y in ((48, 112), (147, 114), (66, 124), (30, 125)):
        chao.capim(x, y, 7, rampa("8AAA6A", "1C2A44"), 4)


def savana(ceu, meio, chao):
    ceu.ceu("E8823C", "F4A850", "FACB78", "FDE8B0"), ceu.astro(96, 62, 17, "FFEFB0", "FFE09A", 4)
    ceu.nuvem(14, 30, 48, "FFD79A", "E8945A", 0.6), ceu.nuvem(126, 22, 50, "FFD79A", "E8945A", 0.6)
    ceu.morro(ceu.perfil(88, 11, 0.6, 1.4), [mistura(t, "F8C878", 0.42) for t in rampa("B8843E", "5A2848")])
    for x, h in ((62, 7), (70, 9), (122, 8)):
        ceu.tronco(x, 88, h, 1, [mistura("7A5040", "F0B868", 0.3)] * 5, raiz=False)
        ceu.copa(x, 88 - h, 6, [mistura(t, "F0B868", 0.35) for t in rampa("7C8434", "4A2848")], 0.36, 5)
    seco, folha = rampa("D2A24A", "5A2848"), rampa("86923A", "3A2444", "FFE89A")
    meio.morro(meio.perfil(97, 7, 0.9, 0.2), seco)
    for x, h, r, t in ((32, 31, 23, 0.7), (164, 35, 25, -0.7)):
        topo = meio.tronco(x, 95, h, 4, rampa("7A5A44", "2E1A3A"), t)
        for lado in (-1, 1):
            for j in range(10):
                meio.caixa(topo + lado * j, 95 - h + 7 - j, 2, 1, rampa("7A5A44", "2E1A3A")[2])
        meio.copa(topo, 95 - h - 1, r, folha, 0.3, 8)
    chao.chao(seco, rampa("C88A54", "4A2444"))
    for x, y in ((24, 108), (36, 112), (48, 106), (146, 107), (156, 112), (170, 109), (30, 122), (58, 124), (136, 125), (162, 124)):
        chao.capim(x, y, 13, rampa("E0B858", "6A3048"), 6)
    barro = rampa("B4683E", "3A1A3A")                            # o cupinzeiro
    for j in range(19):
        meia = 2 + j * 0.28 + math.sin(j * 1.1) * 0.7
        for i in range(-int(meia), int(meia) + 1):
            chao.ponto(144 + i, 90 + j, barro[4 if i / meia < -0.5 else 3 if i / meia < 0 else 2 if i / meia < 0.5 else 1])


def terras_secas(ceu, meio, chao):
    ceu.ceu("4A9CD8", "84C0E4", "D0E0DC", "FBE0B4"), ceu.astro(46, 24, 9, "FFF0A8", "FFF8D8"), ceu.nuvem(118, 26, 34)
    faixas = ("D8743C", "C05A30", "E8A060", "B04A2C", "E4C090", "CC6836")

    def mesa(q, x, w, topo, longe):
        altura = CHAO + 4 - topo
        for j in range(altura):
            a = (j // 5) * 2 - (1 if j < 2 else 0)
            c = faixas[(j // 3 + (j // 7)) % 6]
            for i in range(x - a, x + w + a):
                t = (i - x + a) / (w + 2 * a)
                racha = (i * 7 + int(x)) % 13 == 0 and j % 9 > 2
                cor = mistura(c, "FFE8B8", 0.24) if t < 0.2 or j == 0 else mistura(c, "4A1838", 0.34) if t > 0.72 else rgb(c)
                q.ponto(i, topo + j, mistura(mistura(cor, "4A1838", 0.25) if racha else cor, "E8D8C4", longe))

    mesa(ceu, 78, 34, 58, 0.45), mesa(ceu, 10, 26, 64, 0.42), mesa(ceu, 158, 40, 54, 0.4)
    mesa(meio, 2, 34, 46, 0), mesa(meio, 148, 46, 38, 0)
    areia = rampa("E6A65A", "6A2848")
    chao.chao(areia, rampa("F0BE78", "7A3450"), tufos=10, riscos=0.6)
    for x, y, h in ((44, 108, 30), (148, 110, 25), (28, 120, 14)):  # cactos de braço
        verde = rampa("4E9440", "12283A", "E8F0A0")
        for j in range(h):
            for i in range(6):
                if j < 1 and i in (0, 5):
                    continue
                chao.ponto(x + i, y - h + j, verde[4 if i == 1 else 3 if i < 3 else 2 if i < 4 else 1 if i < 5 else 0] if not (i == 2 and j % 4 == 2) else rgb("F4F0C8"))
        if h > 20:
            for lado, alto, desce in ((-1, 9, 12), (1, 7, 9)):
                for k in range(5):
                    chao.caixa(x + (-k - 1 if lado < 0 else 6 + k), y - h + desce + alto - 3, 1, 4, verde[2 if lado < 0 else 1])
                chao.caixa(x + (-7 if lado < 0 else 10), y - h + desce, 4, alto + 1, verde[2]), chao.caixa(x + (-7 if lado < 0 else 10), y - h + desce + 1, 1, alto - 1, verde[4]), chao.caixa(x + (-4 if lado < 0 else 13), y - h + desce + 1, 1, alto, verde[0])
            chao.caixa(x + 1, y - h - 2, 3, 2, "F06A9A"), chao.ponto(x + 2, y - h - 3, "FFC0D8")
    for x, y, w, h in ((60, 121, 12, 6), (134, 122, 14, 8), (166, 118, 11, 7)):
        chao.pedra(x, y, w, h, rampa("B8603A", "3A1838"))


def selva(ceu, meio, chao):
    ceu.ceu("4CA890", "7CC49C", "B8DCA8", "E8F0C0"), ceu.astro(60, 24, 8, "FFF8C8", "F0F8C8", 3)
    ceu.morro(ceu.perfil(82, 30, 0.9, 1.0), [mistura(t, "A4D4A8", 0.5) for t in rampa("3E8A58", "0E3040")])
    for x, r in ((12, 14), (38, 11), (62, 12), (126, 12), (150, 11), (178, 14)):
        ceu.copa(x, 78, r, [mistura(t, "8CC898", 0.4) for t in rampa("3E8A48", "0E3040")])
    pedra = rampa("6E8478", "123040", "F4FFE8")
    for x in range(106, 138):                                     # o paredão e a cachoeira
        topo = 46 + int(3 * math.sin(x / 4)) + (abs(x - 121) > 12) * 9
        for y in range(topo, 96):
            meio.ponto(x, y, pedra[3 if (x + y * 2) % 11 < 2 else 2 if x < 120 else 1])
        meio.caixa(x, topo - 2, 1, 3, rampa("5CB048")[3])
    for y in range(44, 96):
        for x in range(116, 127):
            v = (x * 5 + y * 2) % 13
            meio.ponto(x, y, "FFFFFF" if v < 3 else "D4F2F6" if v < 7 else "A0DCEA")
    for x in range(108, 136):
        for y in range(90, 97):
            if meio.r.random() < 0.55:
                meio.ponto(x, y, "FFFFFF" if meio.r.random() < 0.5 else "C8EEF4")
    meio.morro(meio.perfil(99, 5, 1.2, 2.6), rampa("4A9A3C", "0E3040"))
    folha = rampa("34903C", "0A2A40", "F0F8A0")
    meio.arvore(24, 97, 42, 24, folha, CASCA, 0.4, 0.7), meio.arvore(172, 97, 38, 23, folha, CASCA, -0.4, 0.7)
    for x, a in ((10, 54), (19, 50), (33, 56), (158, 58), (168, 54), (181, 60)):  # cipós
        for j in range(18 + int(meio.r.integers(12))):
            meio.ponto(x + round(math.sin(j / 4)), a + j, folha[3 if j % 4 else 4])
    bambu = rampa("A4CC4A", "1E4A34")
    for x, h in ((146, 48), (150, 56), (155, 44)):
        for j in range(h):
            meio.ponto(x, 96 - j, bambu[1] if j % 8 == 0 else bambu[4]), meio.ponto(x + 1, 96 - j, bambu[1] if j % 8 == 0 else bambu[2])
            if j % 16 == 12 or j > h - 3:
                meio.caixa(x + 2, 96 - j, 5, 1, bambu[3]), meio.caixa(x - 5, 97 - j, 5, 1, bambu[2])
    chao.chao(rampa("46963A", "0A2A40"), rampa("8A7048", "16283A"))
    for x, y, lado in ((26, 120, 1), (40, 112, 1), (166, 122, -1), (152, 112, -1), (54, 126, 1), (140, 127, -1)):  # folhas largas
        for k in range(5):
            ang = math.radians(-90 + (k - 2) * 34)
            for j in range(15):
                larga = math.sin(math.pi * (j + 1) / 16) * 2.6
                for i in range(-int(larga), int(larga) + 1):
                    px, py = x + math.cos(ang) * j - math.sin(ang) * i, y + math.sin(ang) * j * 0.8 + math.cos(ang) * i + (j / 15) ** 2 * 5
                    chao.ponto(px, py, folha[4 if i == 0 else 3 if i < 0 else 2 if k % 2 else 1])
    for x, y, c in ((46, 104, "F0508A"), (146, 105, "FFB43C"), (32, 107, "FFB43C"), (160, 108, "F0508A")):
        chao.flor(x, y, c, 5)


def mar_quente(ceu, meio, chao):
    ceu.ceu("2E9CE0", "64C0EE", "A8E2F2", "EAF8EC"), ceu.astro(48, 24, 9, "FFF0A0", "FFFAD8"), ceu.nuvem(86, 34, 44), ceu.nuvem(140, 50, 40), ceu.nuvem(6, 56, 34)
    ceu.agua(68, rampa("2EB4C8", "145A90", "E8FFF0"), 96, "FFFFFF", 1.2)
    for x0, w in ((130, 46), (10, 24)):                           # ilhas ao longe
        for x in range(w):
            h = int(5 * math.sin(math.pi * x / w) * (1 + 0.3 * math.sin(x)))
            ceu.caixa(x0 + x, 68 - h, 1, h, mistura("4E9A5A", "A8E2F2", 0.35)), ceu.ponto(x0 + x, 67, mistura("F0DCA0", "A8E2F2", 0.2))
    casca, folha = rampa("A07048", "3A2848"), rampa("4AA446", "0E3A50", "F8FFA0")
    for x, h, t in ((30, 52, 1.1), (168, 46, -1.2)):              # coqueiros
        topo = meio.tronco(x, 98, h, 3, casca, t)
        cx, cy = topo, 98 - h
        for k in range(8):
            ang = math.pi * (k + 0.5) / 8 * 2
            for j in range(22):
                d = j / 22
                px, py = cx + math.cos(ang) * j, cy - 3 + math.sin(ang) * j * 0.34 - 4 * math.sin(d * math.pi) + 11 * d * d
                meio.caixa(px, py, 2, 1 + (j % 2 == 0) * int(4 * (1 - d) + 1), folha[4 if k > 3 and j % 2 else 3 if k % 2 else 2 if k > 3 else 1])
        for i, j in ((-3, 1), (1, 2), (-1, 3)):
            meio.caixa(cx + i, cy + j, 3, 3, "8A5A34"), meio.ponto(cx + i, cy + j, "C08A58")
    areia = rampa("F2DCA0", "9A5E58", "FFFFFF")
    chao.chao(areia, rampa("FAE8B8", "B07A60", "FFFFFF"), tufos=12)
    for x in range(L):                                            # a espuma que chega na areia
        y = CHAO + round(1.6 * math.sin(x / 8) + 1.2 * math.sin(x / 3.3))
        chao.caixa(x, CHAO - 2, 1, y - CHAO + 2, "58CCD4"), chao.caixa(x, y, 1, 2, "FFFFFF"), chao.ponto(x, y + 2, "D8C48E")
    for x, y, c in ((40, 112, "F0627E"), (154, 114, "F2A83C"), (60, 122, "F2A83C")):  # estrelas-do-mar
        for i, j in ((0, -2), (0, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (1, 1), (-2, 2), (2, 2)):
            chao.ponto(x + i, y + j, mistura(c, "FFFFFF", 0.3) if i + j < 0 else c)
    for x, y in ((136, 121), (30, 121), (166, 106)):               # conchas
        chao.caixa(x - 2, y - 2, 5, 3, "FFF0EC"), chao.caixa(x - 1, y - 3, 3, 1, "FFF0EC"), chao.ponto(x - 1, y - 1, "E8A8A8"), chao.ponto(x + 1, y - 1, "E8A8A8"), chao.caixa(x - 1, y + 1, 3, 1, "D8A898")
    for x, y in ((22, 110), (176, 114), (50, 104)):
        chao.capim(x, y, 10, rampa("7CB450", "2A4A50"), 5)


def mar_frio(ceu, meio, chao):
    ceu.ceu("3A5E8A", "6088AE", "98B4C8", "D4DEDC"), ceu.nuvem(8, 30, 60, "DCE4EA", "8CA4B8"), ceu.nuvem(108, 24, 66, "DCE4EA", "8CA4B8"), ceu.nuvem(62, 46, 44, "E8EEF0", "9CB2C2")
    ceu.agua(70, rampa("38709E", "12284E", "E0F0F4"), 98, "E8F4F8", 1.4)
    gelo, branco = rampa("9CC8E4", "2A5088", "FFFFFF"), [rgb("C4DEF0"), rgb("E4F2FA"), rgb("FFFFFF")]
    meio.pico(146, 90, 42, 54, gelo, branco, 0.5), meio.pico(122, 90, 22, 30, gelo, branco, 0.55), meio.pico(30, 89, 26, 38, gelo, branco, 0.5)
    for x0, x1 in ((106, 174), (10, 50)):
        for x in range(x0, x1):
            meio.ponto(x, 90, "FFFFFF"), meio.caixa(x, 91, 1, 2, gelo[3], 0.8), meio.ponto(x, 93 + x % 2, gelo[1], 0.6)
    madeira = rampa("6A5A54", "141E38", "E0E8F0")                  # restos de navio
    for k, (x, h) in enumerate(((66, 20), (72, 26), (79, 22), (86, 14))):
        for j in range(h):
            meio.caixa(x + int(3 * math.sin(j / h * 2)), 96 - j, 2, 1, madeira[3 if k < 2 else 2])
    meio.caixa(62, 88, 28, 3, madeira[2]), meio.caixa(62, 88, 28, 1, madeira[4])
    pedra = rampa("7E8894", "14203E", "FFFFFF")
    chao.chao(pedra, rampa("9AA0A4", "1E2A48", "FFFFFF"), tufos=20)
    for x in range(L):
        y = CHAO + round(1.5 * math.sin(x / 7) + math.sin(x / 2.9))
        chao.caixa(x, CHAO - 2, 1, y - CHAO + 2, "5C90B4"), chao.caixa(x, y, 1, 2, "FFFFFF")
    for x, y, w, h in ((38, 110, 17, 10), (156, 113, 20, 12), (58, 122, 12, 6), (136, 123, 11, 6), (22, 122, 15, 9)):
        chao.pedra(x, y, w, h, pedra, rampa("5A8A6A", "14203E"))
    for x, y in ((48, 114), (146, 116), (30, 126), (168, 125)):   # algas jogadas
        chao.capim(x, y, 8, rampa("4E9468", "0E2040"), 4)


def cavernas(ceu, meio, chao):
    ceu.ceu("14122A", "201C3C", "2E2850", "3C3462")
    rocha = rampa("423A60", "0C0A1E", "B8A8E8")
    ceu.morro(ceu.perfil(90, 30, 0.9, 1.0, 0.06), [mistura(t, "201C3C", 0.45) for t in rocha], manchas=0.16)
    for x, y, a in ((58, 40, 20), (70, 46, 14), (128, 38, 22)):   # raios de luz fraca
        for j in range(46):
            ceu.caixa(x - j // 4, y + j, a // 2 + j // 3, 1, "8C7CC8", 0.07)
    frente = rampa("564C76", "0E0C22", "D0C0F8")
    teto = meio.perfil(34, 20, 1.5, 0.4, 0.08)
    for x in range(L):
        for y in range(teto[x]):
            f = teto[x] - y
            meio.ponto(x, y, frente[3] if f == 1 else frente[1 if (x * 3 + y * 5) % 11 < 3 else 2 if f < 5 else 1 if f < 12 else 0])
    for x, h in ((22, 30), (34, 16), (46, 22), (74, 10), (118, 12), (142, 20), (156, 30), (172, 18)):  # pingos de pedra
        y0, cal = int(teto[x]) - 2, rampa("94806E", "1E1630")
        for j in range(h):
            meia = 4 * (1 - j / h)
            for i in range(-int(meia), int(meia) + 1):
                meio.ponto(x + i, y0 + j, cal[3 if i < 0 else 2 if i < 2 else 1])
    for x, a in ((54, 12), (106, 8), (132, 14), (164, 10), (12, 12)):   # trepadeiras acesas
        for j in range(a + 16):
            y = int(teto[x]) + j
            meio.ponto(x + (j // 5) % 2, y, "6EA84C")
            if j % 7 == 5:
                meio.caixa(x - 1, y, 3, 3, "FFC860"), meio.ponto(x, y, "FFF6C0")
    roxo = rampa("9A62DC", "2A1460", "FFFFFF")
    for x, y, h, t in ((32, 96, 30, -0.25), (40, 97, 20, 0.2), (24, 97, 17, -0.5), (156, 97, 26, 0.3), (164, 98, 34, -0.1), (172, 98, 18, 0.5)):  # cristais
        for j in range(h):
            meia = 3.4 * min(1, (h - j) / 7)
            for i in range(-int(meia), int(meia) + 1):
                meio.ponto(x + i + t * j, y - j, roxo[4 if i < -1 else 3 if i < 1 else 2 if i < 3 else 1])
    chao.chao(rampa("5A5078", "0E0C22", "D8CCF8"), rampa("7A6C90", "161230", "F0E4FF"), tufos=16)
    for x, y, w, h in ((42, 111, 16, 9), (152, 113, 18, 10), (60, 123, 10, 5)):
        chao.pedra(x, y, w, h, rampa("6A6088", "0E0C22", "E8DCFF"), rampa("5E9A48", "14122A"))
    for x, y, h in ((30, 118, 11), (36, 120, 7), (164, 121, 12), (170, 122, 8)):
        for j in range(h):
            chao.caixa(x - (j < h - 3), y - j, 2 if j < h - 3 else 1, 1, roxo[3]), chao.ponto(x - (j < h - 3), y - j, roxo[4])
    for x, y in ((50, 106), (142, 107), (134, 123)):               # minério brilhando
        chao.caixa(x, y, 2, 2, "6AE8E0"), chao.ponto(x, y, "E0FFFF"), chao.ponto(x + 3, y + 1, "3AB8C0")


def nether(ceu, meio, chao):
    ceu.ceu("2A080E", "561418", "96281E", "E06A28")
    brasa = rampa("5A1A1E", "18040C", "FF9A50")
    ceu.morro(ceu.perfil(80, 34, 1.1, 0.7, 0.07), [mistura(t, "7A2020", 0.3) for t in brasa], manchas=0.16)
    ceu.agua(86, rampa("F0761E", "9A1E14", "FFF6A0"), 100, "FFF2A0", 1.2)
    for x, w, y0 in ((52, 7, 10), (134, 9, 4)):                   # a lava que cai
        for y in range(y0, 92):
            for i in range(w):
                v = (i * 7 + y * 3) % 17
                ceu.ponto(x + i, y, "FFF0A0" if v < 3 and 0 < i < w - 1 else "FFC040" if v < 9 and 0 < i < w - 1 else "F07A1E" if 0 < i < w - 1 else "B83A18")
    teto = meio.perfil(20, 16, 1.4, 2.0, 0.08)
    for x in range(L):
        for y in range(teto[x]):
            meio.ponto(x, y, brasa[3] if y == teto[x] - 1 else brasa[1 if (x * 5 + y * 3) % 13 < 4 else 0 if y < teto[x] - 8 else 2])
    for x, w in ((40, 2), (88, 3), (118, 2), (160, 2)):            # pedra luminosa
        meio.caixa(x - w, teto[x] - 1, w * 2, 5, "FFD27A"), meio.caixa(x - w, teto[x] - 1, 2, 2, "FFF6D0"), meio.caixa(x + w - 2, teto[x] + 2, 2, 2, "C88A3A")
    for x, h, r, c in ((26, 36, 15, "C02C34"), (168, 42, 17, "1EA090"), (148, 24, 10, "C02C34")):  # fungos gigantes
        caule, tons = rampa(mistura(c, "40202C", 0.5), "18040C"), rampa(c, "24081C")
        for j in range(h):
            for i in range(-2, 2):
                meio.ponto(x + i, 98 - j, caule[3 if i < -1 else 2 if i < 1 else 1])
        for j in range(11):
            meia = r * (0.55 + 0.45 * min(1, j / 4))
            for i in range(-int(meia), int(meia) + 1):
                if j > 6 and (i * 5 + x) % 7 < 3:
                    continue
                v = i / r * 0.6 + j / 11 - 0.5
                meio.ponto(x + i, 98 - h - 7 + j, "FFD88A" if (i * 11 + j * 7 + x) % 29 == 0 else tons[4 if v < -0.6 else 3 if v < -0.2 else 2 if v < 0.25 else 1])
    chao.chao(rampa("8A2A2E", "1C0610", "FFA060"), rampa("6A3034", "1C0610", "FFA878"), tufos=46)
    for x, y in ((38, 108), (50, 120), (150, 110), (138, 122), (166, 122), (26, 121)):
        chao.capim(x, y, 9, rampa("C83038" if x < 96 else "1EA090", "24081C"), 4)
    for x, y, w, h in ((30, 112, 13, 8), (160, 116, 15, 9)):
        chao.pedra(x, y, w, h, rampa("4A3A48", "10060E", "FFB080"))
    for x, y in ((60, 110), (132, 109), (68, 124), (124, 125)):    # brasas no chão
        chao.caixa(x, y, 4, 1, "FFB040"), chao.caixa(x + 1, y + 1, 4, 1, "F0601E"), chao.ponto(x + 1, y, "FFF0A0")


def fim(ceu, meio, chao):
    ceu.ceu("08061A", "120E2A", "1E1740", "32245C"), ceu.estrelas(130, 100, ("FFFFFF", "B8A0F0", "8C74D0", "E8D0FF"))
    for _ in range(300):                                          # a névoa de estrelas
        x = ceu.r.integers(L)
        ceu.ponto(x, 34 + 0.2 * (x - 96) + ceu.r.normal(0, 9), ("5A4890", "7A60B8", "3E3270")[ceu.r.integers(3)], 0.5)
    ilha = rampa("D0C48A", "3A2858", "FFFFF0")

    def solta(q, cx, y, w, fundo, longe):
        for x in range(-w // 2, w // 2 + 1):
            f = (1 - (2 * x / w) ** 2)
            h = int(f * fundo + 1.5 * math.sin(x * 1.3) + 2)
            for j in range(h):
                v = x / w + j / max(1, h) - 0.2
                q.ponto(cx + x, y + j, mistura(ilha[4 if j == 0 else 3 if v < 0 else 2 if v < 0.4 else 1 if v < 0.75 else 0], "1E1740", longe))

    solta(ceu, 150, 40, 30, 8, 0.45), solta(ceu, 24, 54, 24, 7, 0.45), solta(ceu, 86, 24, 14, 4, 0.55)
    coro, flor = rampa("8A5C98", "1E1038", "FFE8FF"), rampa("C49CD0", "3A2058", "FFFFFF")
    pur = rampa("B084B4", "2A1848", "FFFFFF")
    solta(meio, 152, 90, 76, 26, 0.0), solta(meio, 26, 92, 60, 22, 0.0)
    for j in range(46):                                           # a torre de púrpura
        for i in range(15):
            t = 4 if i < 2 else 3 if i < 6 else 2 if i < 11 else 1
            meio.ponto(150 + i, 90 - j, pur[max(0, t - ((j % 6 == 0) or (i + (j // 6) * 4) % 8 == 0))])
    meio.caixa(147, 42, 21, 3, pur[3]), meio.caixa(147, 42, 21, 1, pur[4])
    for i in (147, 153, 159, 165):
        meio.caixa(i, 38, 3, 4, pur[3]), meio.caixa(i, 38, 1, 4, pur[4])
    for x, y in ((155, 56), (155, 72)):
        meio.caixa(x, y, 5, 7, "FFF0C0"), meio.caixa(x, y, 5, 1, pur[0]), meio.caixa(x + 2, y, 1, 7, pur[1])
    for x, h in ((20, 34), (38, 24), (132, 20)):                   # plantas do coro
        meio.caixa(x, 92 - h, 3, h, coro[2]), meio.caixa(x, 92 - h, 1, h, coro[4])
        for lado, a, b in ((-1, 0.35, 9), (1, 0.55, 12), (-1, 0.72, 7)):
            y = 92 - int(h * a)
            meio.caixa(x + (-7 if lado < 0 else 3), y, 7, 3, coro[2]), meio.caixa(x + (-7 if lado < 0 else 3), y, 7, 1, coro[4])
            meio.caixa(x + (-7 if lado < 0 else 7), y - b, 3, b, coro[2]), meio.caixa(x + (-7 if lado < 0 else 7), y - b, 1, b, coro[4])
            meio.caixa(x + (-8 if lado < 0 else 6), y - b - 4, 5, 5, flor[3]), meio.caixa(x + (-8 if lado < 0 else 6), y - b - 4, 5, 1, flor[4]), meio.ponto(x + (-6 if lado < 0 else 8), y - b - 2, "FFFFFF")
    chao.chao(ilha, rampa("E0D8A4", "4A3668", "FFFFFF"), tufos=30)
    for x, y, w, h in ((40, 110, 13, 7), (156, 113, 15, 8), (58, 123, 9, 5), (30, 123, 11, 6)):
        chao.pedra(x, y, w, h, ilha)
    for x, y in ((48, 116), (146, 118), (136, 125)):               # varinhas de luz
        chao.caixa(x, y - 9, 1, 9, "FFFFFF"), chao.caixa(x + 1, y - 9, 1, 9, "E4D0F0"), chao.caixa(x - 1, y - 1, 4, 2, pur[2])


TODAS = (campina, bosque, mata_escura, brejo, taiga, neve, picos, savana, terras_secas, selva, mar_quente, mar_frio, cavernas, nether, fim)


def pintar(f):
    camadas = [Camada(np.random.default_rng(zlib.crc32(f"{f.__name__}{k}".encode()))) for k in range(3)]
    f(*camadas)
    return [c.imagem() for c in camadas]


def main():
    args = [a for a in sys.argv[1:]]
    so = args.pop(args.index("--so") + 1).split(",") if "--so" in args else None
    args = [a for a in args if a != "--so"]
    saida = Path(args[0]) if args else Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/cenario"
    saida.mkdir(parents=True, exist_ok=True)
    for f in TODAS:
        if so and f.__name__ not in so:
            continue
        for nome, im in zip(("ceu", "meio", "chao"), pintar(f)):
            (im.convert("RGB") if nome == "ceu" else im).save(saida / f"{f.__name__}_{nome}.png", optimize=True)


if __name__ == "__main__":
    main()
