"""As cinco Penas de Captura: o ícone 32x32 (com o brilho que corre) e a pena esculpida que se vê na mão.

Desenhadas à mão a partir da ficha oficial do dono (modelos/referencias_jogo/pena_captura_niveis.png). Cada pena é uma fita
com haste: uma linha central, largura dos dois lados, listras em bico (como as barbas da pena) e luz de cima, à esquerda. O
desenho é feito 12 vezes maior e reduzido escolhendo o tom da paleta, nunca por média de cor.

Uso: python ferramentas/gerar_pena_captura.py [prancha.png]    (grava as texturas e os modelos; com um nome, também a prancha)
"""
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft"
N, K = 32, 12

PALETAS = {  # (claros do mais claro ao mais escuro), (escuros ...), contorno
    1: (("#FFF9E6", "#F2E4C6", "#D9C29A", "#B0946E"), ("#A8957F", "#85705D", "#665345", "#4A3A32"), "#2A1C1A"),
    2: (("#FFF2A0", "#FFD23A", "#F0A41A", "#C47412"), ("#B87A26", "#8E5516", "#683A10", "#45240C"), "#2A1408"),
    3: (("#DCFF9A", "#94EE4C", "#4FC936", "#2A9A34"), ("#2C8A44", "#14683A", "#0A4A30", "#063024"), "#04201C"),
    4: (("#BFF1FF", "#62CBFF", "#2A97F4", "#1C6AD6"), ("#2E5AD0", "#1B3CA6", "#12277C", "#0B1854"), "#070E34"),
    5: (("#FBE4FF", "#DDAAFF", "#B474F0", "#8C4CD4"), ("#7A3CC0", "#562096", "#3C126E", "#28084C"), "#17042E"),
}
RUBI = {"b": "#4A0414", "e": "#8E0A26", "m": "#C81236", "v": "#F0284A", "c": "#FF7A88", "w": "#FFE9EA"}
ACO = ("#F2F7FB", "#B4C2CE", "#7C8A99", "#47525F")
FIO = ("#FF5A5E", "#D41C34", "#8C0C22")


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def curva(pontos, n=400):
    """Catmull-Rom centrípeta pelos pontos (x, y)."""
    p = [np.array(q, float) for q in pontos]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    saida = []
    for i in range(1, len(p) - 2):
        p0, p1, p2, p3 = p[i - 1:i + 3]
        for k in range(n):
            t = k / n
            saida.append(0.5 * ((2 * p1) + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t ** 3))
    saida.append(p[-2])
    a = np.array(saida)
    d = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(a, axis=0).T))])
    s = np.linspace(0, d[-1], 900)
    return np.stack([np.interp(s, d, a[:, 0]), np.interp(s, d, a[:, 1])], 1), d[-1]


def passo(a, b, x):
    k = np.clip((x - a) / (b - a), 0, 1)
    return k * k * (3 - 2 * k)


def perfil(pontos):
    xs, ys = zip(*pontos)
    return lambda s: np.interp(s, xs, ys)


class Tela:
    def __init__(self, nivel):
        self.nivel = nivel
        self.g = N * K
        self.cam = []  # camadas: (mascara, listra 0/1, tom 0..1)
        yy, xx = np.mgrid[0:self.g, 0:self.g]
        self.x, self.y = (xx + 0.5) / K, (yy + 0.5) / K

    def fita(self, pontos, esq, dir_, passo, fase=0.0, s0=0.0, s1=1.0, bico=0.8, serra=1.3, escuro=0, sombra=None, raque=0.62, semente=1, z=lambda s: 0 * s):
        """Uma lâmina de pena. {@code esq}/{@code dir_}: meia largura de cada lado ao longo de s. Cada tufo de barbas tem {@code passo}
        pixels, uma cor só e a ponta virada para a ponta da pena: é ele que faz a listra e o serrilhado da borda."""
        c, L = curva(pontos)
        s = np.linspace(0, 1, len(c))
        tg = np.gradient(c, axis=0)
        tg /= np.maximum(np.hypot(tg[:, 0], tg[:, 1]), 1e-9)[:, None]
        nm = np.stack([tg[:, 1], -tg[:, 0]], 1)  # à esquerda de quem anda pela haste
        P = np.stack([self.x.ravel(), self.y.ravel()], 1)
        melhor, ind = np.full(len(P), 1e9), np.zeros(len(P), int)
        for bloco in np.array_split(np.arange(0, len(c), 2), 15):
            d2 = ((P[:, None, :] - c[bloco][None]) ** 2).sum(-1)
            k = d2.argmin(1)
            v = d2[np.arange(len(P)), k]
            m = v < melhor
            melhor[m], ind[m] = v[m], bloco[k[m]]
        rel = P - c[ind]
        lado, ao_longo, ss = (rel * nm[ind]).sum(1), (rel * tg[ind]).sum(1), s[ind]
        t = np.abs(lado)
        u = ss * L + ao_longo - t * bico + fase
        j = np.floor(u / passo).astype(int)
        frac = u / passo - j
        r = random.Random(semente)
        dente = np.array([r.uniform(0.75, 1.15) for _ in range(120)])[np.clip(j + 30, 0, 119)]
        largura = np.where(lado > 0, esq(ss), dir_(ss))
        dentro = (t <= largura - serra * dente * (1 - frac)) & (ss >= s0) & (ss <= s1) & (np.abs(ao_longo) < 0.9)
        faixa = (j + escuro) % 2
        # luz de cima, à esquerda: a lâmina é um telhado de duas águas
        luz = np.array([-0.62, -0.78])
        rn = lado / np.maximum(largura, 0.01)
        tom = 0.55 + 0.30 * np.sign(lado) * (nm[ind] @ luz) * (0.55 + 0.45 * np.abs(rn))
        tom += 0.16 * (frac - 0.5)  # cada tufo clareia para a ponta e some por baixo do seguinte
        tom = np.where((t < raque), np.maximum(tom, 0.80), tom)
        if sombra is not None:
            tom = tom - sombra(ss)
        g = self.g
        self.cam.append((dentro.reshape(g, g), faixa.reshape(g, g), np.clip(tom, 0, 1).reshape(g, g), ss.reshape(g, g), np.abs(rn).reshape(g, g), z))
        return c

    def reduzir(self):
        """Uma camada por cima da outra; cada uma leva o contorno dela por cima da que ficou embaixo (é o que mostra o cruzado da fita)."""
        claros, escuros, borda = PALETAS[self.nivel]
        claros, escuros, borda = [rgb(c) for c in claros], [rgb(c) for c in escuros], rgb(borda)
        self.out = out = np.zeros((N, N, 4), np.uint8)
        self.frente, self.fundo = np.full((N, N), -99.0), np.full((N, N), 99.0)  # onde começa e acaba cada pixel na grossura, em pixels
        self.volta = np.full((N, N), -1.0)  # em que altura da fita está o pixel (para o brilho que corre)
        self.brasa = np.zeros((N, N), bool)  # pixels do rubi
        media = lambda m, v: np.where(m, v, 0).reshape(N, K, N, K).sum((1, 3)) / np.maximum(m.reshape(N, K, N, K).sum((1, 3)), 1)
        for m, f, t, s, r, z in self.cam:
            cheio = m.reshape(N, K, N, K).mean((1, 3)) >= 0.5
            ff, tt, sm, rm = media(m, f), media(m, t), media(m, s), media(m, r)
            for y in range(N):
                for x in range(N):
                    if cheio[y, x]:
                        pal = escuros if ff[y, x] > 0.5 else claros
                        k = tt[y, x]
                        out[y, x] = (*pal[0 if k > 0.74 else 1 if k > 0.52 else 2 if k > 0.32 else 3], 255)
                        meio = z(sm[y, x]) - (0 if rm[y, x] < 0.45 else 0.5 if rm[y, x] < 0.8 else 1.0)
                        self.volta[y, x] = sm[y, x]
                    else:
                        viz = [(y + a, x + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= y + a < N and 0 <= x + b < N and cheio[y + a, x + b]]
                        if not viz:
                            continue
                        out[y, x] = (*borda, 255)
                        meio = z(sm[viz[0]]) - 1.0
                        self.volta[y, x] = -1
                    self.fundo[y, x], self.frente[y, x] = meio - 0.5, meio + 0.5
        return out

    def ponto(self, x, y, h, meia=0.5, z=0.0, brasa=False):
        """Um pixel por cima do que houver, com {@code meia} grossura para cada lado de {@code z}."""
        if 0 <= x < N and 0 <= y < N:
            self.out[y, x] = (*rgb(h), 255)
            self.fundo[y, x], self.frente[y, x], self.volta[y, x], self.brasa[y, x] = z - meia, z + meia, -1, brasa


def rubi(t, x, y):
    """O rubi: um octaedro de cubinhos, que passa pela pena e aparece dos dois lados. {@code (x, y)}: canto do desenho."""
    for j, l in enumerate(RUBI_G):
        for i, c in enumerate(l):
            if c != ".":
                t.ponto(x + i, y + j, RUBI[c], meia=max(0.5, (4 - abs(i - 3) - abs(j - 3)) * 0.75), z=0, brasa=True)


RUBI_G = ["...b...",
          "..bcb..",
          ".bcwvb.",
          "bcvvmmb",
          ".bvmeb.",
          "..beb..",
          "...b..."]

def linha(x0, y0, x1, y1):
    """Pixels de uma linha reta, sem cantos dobrados."""
    dx, dy = x1 - x0, y1 - y0
    n = max(abs(dx), abs(dy))
    return [(round(x0 + dx * k / n), round(y0 + dy * k / n)) for k in range(n + 1)]


def cano(t, x0, y0, x1, y1, x2, y2):
    """O cálamo de aço: da ponta (x0, y0) ao fim do fio (x1, y1) ele é grosso, com contorno; daí ao rubi é um fio sobre a pena."""
    borda = PALETAS[t.nivel][2]
    grosso = linha(x0, y0, x1, y1)
    dois = set(grosso) | {(x + 1, y) for x, y in grosso}
    for x, y in dois:
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + a, y + b) not in dois:
                t.ponto(x + a, y + b, borda)
    for x, y in dois:
        t.ponto(x, y, ACO[2] if (x, y) not in grosso else ACO[1], meia=1)
    t.ponto(x0, y0, ACO[2], meia=1), t.ponto(x0 + 1, y0, ACO[3], meia=1)
    for x, y in linha(x1, y1, x2, y2)[1:]:
        t.ponto(x, y, ACO[1], meia=1)
        if t.out[y][x + 1][3]:
            t.ponto(x + 1, y, ACO[3], meia=0.75)


def fio(t, x, y):
    """Uma volta de linha vermelha em volta do cálamo, atravessada: {@code (x, y)} é o pixel da esquerda."""
    for dx, dy, c in ((0, 0, FIO[0]), (1, 0, FIO[1]), (2, 1, FIO[2])):
        t.ponto(x + dx, y + dy, c, meia=1.5)


def pena1():
    t = Tela(1)
    t.fita([(7.6, 25.0), (11.2, 18.6), (16.8, 11.4), (26.6, 2.6)],
           perfil([(0, 2.2), (.08, 3.6), (.3, 5.0), (.55, 5.2), (.78, 4.0), (.92, 2.2), (1, .5)]),
           perfil([(0, 2.4), (.08, 4.0), (.3, 5.2), (.55, 5.0), (.78, 3.8), (.92, 2.0), (1, .5)]),
           3.5, fase=0.6)
    t.reduzir()
    cano(t, 3, 29, 7, 24, 14, 15)
    fio(t, 5, 25), fio(t, 7, 23)
    rubi(t, 12, 10)
    return t


def pena2():
    t = Tela(2)
    t.fita([(13.0, 15.5), (17.2, 10.2), (22.6, 6.6), (30.2, 6.4)],  # a segunda ponta, por baixo
           perfil([(0, 2.6), (.5, 2.9), (.8, 2.2), (1, .3)]), perfil([(0, 2.4), (.5, 2.4), (.8, 1.6), (1, .3)]), 3.3, fase=0.4, serra=1.0, escuro=1, z=lambda s: -1 - 1.5 * s)
    t.fita([(7.6, 25.0), (10.2, 18.0), (14.0, 10.6), (20.4, 2.2)],
           perfil([(0, 2.2), (.08, 3.4), (.3, 4.8), (.6, 5.0), (.82, 3.6), (.94, 2.0), (1, .5)]),
           perfil([(0, 2.4), (.08, 4.0), (.3, 5.2), (.6, 4.8), (.82, 3.2), (.94, 1.8), (1, .5)]), 3.4, fase=0.6)
    t.reduzir()
    cano(t, 3, 29, 7, 24, 12, 16)
    fio(t, 5, 25), fio(t, 7, 23)
    rubi(t, 10, 11)
    return t


def pena3():
    t = Tela(3)
    t.fita([(8.6, 25.2), (14.8, 23.0), (20.6, 19.2), (26.4, 13.6)],
           perfil([(0, 1.6), (.3, 2.9), (.6, 3.0), (.85, 1.8), (1, .3)]), perfil([(0, 1.8), (.3, 3.2), (.6, 3.0), (.85, 1.8), (1, .3)]), 3.3, fase=0.2, serra=1.0, escuro=1, z=lambda s: 2 * s)
    t.fita([(7.4, 25.0), (7.6, 17.6), (11.4, 9.6), (18.6, 5.0), (25.4, 5.8), (28.8, 13.4)],
           perfil([(0, 2.0), (.06, 3.0), (.25, 3.9), (.55, 4.2), (.78, 3.4), (.92, 1.8), (1, .3)]),
           perfil([(0, 2.4), (.06, 3.4), (.25, 4.2), (.55, 3.9), (.78, 2.8), (.92, 1.5), (1, .3)]), 3.5, fase=0.5)
    t.reduzir()
    cano(t, 3, 29, 7, 24, 12, 17)
    fio(t, 5, 25), fio(t, 7, 23)
    rubi(t, 11, 11)
    return t


def pena4():
    t = Tela(4)
    t.fita([(8.4, 25.0), (14.6, 23.2), (21.4, 19.4), (26.0, 13.0)],
           perfil([(0, 1.8), (.2, 3.0), (.6, 3.4), (1, 3.4)]), perfil([(0, 1.8), (.2, 3.2), (.6, 3.4), (1, 3.4)]), 3.4, fase=0.2, serra=0.9, escuro=1, bico=0.6, z=lambda s: -1.5 * passo(.45, .8, s))
    t.fita([(7.2, 25.0), (6.6, 17.6), (10.6, 9.6), (17.8, 5.0), (25.0, 6.2), (27.4, 12.6), (24.8, 18.6)],
           perfil([(0, 2.0), (.06, 3.0), (.2, 3.5), (.5, 3.6), (.8, 3.4), (.95, 2.6), (1, 1.6)]),
           perfil([(0, 2.2), (.06, 3.0), (.2, 3.4), (.5, 3.2), (.8, 3.0), (.95, 2.4), (1, 1.4)]), 3.5, fase=0.5, bico=0.6, serra=0.9, z=lambda s: 1.5 * passo(.6, .85, s))
    t.reduzir()
    cano(t, 3, 29, 7, 24, 11, 20)
    fio(t, 5, 25), fio(t, 7, 23)
    cordas(t, 11, 21, 14)
    rubi(t, 13, 11)
    return t


def cordas(t, x0, x1, y):
    for x in range(x0, x1 + 1):
        t.ponto(x, y, FIO[1])


def pena5():
    t = Tela(5)
    ponta = lambda l: perfil([(0, l * .9), (.45, l), (.75, l * .7), (1, .25)])
    for pts, l, e, fora in (([(21.4, 10.4), (22.0, 6.2), (18.8, 2.0)], 1.9, 0, 2.5), ([(23.0, 11.4), (27.6, 9.6), (31.2, 5.0)], 1.9, 0, -2.5), ([(22.4, 10.6), (26.2, 6.4), (25.6, 0.6)], 2.2, 1, 0)):
        t.fita(pts, ponta(l), ponta(l), 3.6, fase=0.2, serra=0.3, escuro=e, bico=0.5, raque=0, z=lambda s, f=fora: f * s)
    t.fita([(8.2, 26.0), (13.4, 24.8), (19.2, 22.0), (23.4, 16.6)],
           perfil([(0, 1.8), (.2, 3.0), (.6, 3.2), (1, 3.0)]), perfil([(0, 1.8), (.2, 3.1), (.6, 3.2), (1, 3.0)]), 3.4, fase=0.2, serra=0.8, escuro=1, bico=0.6, z=lambda s: -1.5 * passo(.45, .8, s))
    t.fita([(7.2, 25.6), (5.8, 19.2), (8.8, 12.4), (15.2, 8.4), (21.8, 9.4), (24.4, 15.0), (22.6, 21.0)],
           perfil([(0, 2.0), (.06, 3.0), (.2, 3.3), (.5, 3.5), (.8, 3.2), (.95, 2.6), (1, 1.8)]),
           perfil([(0, 2.2), (.06, 3.0), (.2, 3.2), (.5, 3.0), (.8, 2.8), (.95, 2.3), (1, 1.6)]), 3.5, fase=0.5, bico=0.6, serra=0.8, z=lambda s: 1.5 * passo(.6, .85, s))
    t.reduzir()
    cano(t, 3, 30, 7, 25, 10, 21)
    fio(t, 5, 26), fio(t, 7, 24)
    cordas(t, 9, 19, 16)
    rubi(t, 11, 13)
    return t


def clarear(px, k):
    return tuple(round(int(c) + (a - int(c)) * k) for c, a in zip(px[:3], (255, 246, 250))) + (int(px[3]),)


def quadros(t):
    """O desenho em movimento: quadro parado, o brilho que corre pela fita (níveis 4 e 5) e a faísca no rubi."""
    parado, saida = t.out.copy(), []
    n = 14 if t.nivel >= 4 else 6
    cy, cx = np.argwhere(t.brasa).mean(0)
    for q in range(n + 1):
        o = parado.copy()
        if q:
            for y, x in np.argwhere(t.brasa):  # um risco de luz atravessa o rubi
                d = abs((x - cx) + (y - cy) - (q * 2.6 - 8))
                if d < 1.2:
                    o[y, x] = clarear(o[y, x], 0.55)
            if t.nivel >= 4:
                onde = (q - 0.5) / n * 1.15 - 0.05
                for y, x in np.argwhere(t.volta >= 0):
                    d = abs(t.volta[y, x] - onde)
                    if d < 0.055:
                        o[y, x] = clarear(o[y, x], 0.60 if t.nivel == 5 else 0.38)
        saida.append(o)
    return saida


def salvar(t, nome):
    qs = quadros(t)
    Image.fromarray(np.concatenate(qs), "RGBA").save(RAIZ / f"textures/item/{nome}.png", optimize=True)
    (RAIZ / f"textures/item/{nome}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 2, "frames": [{"index": 0, "time": 50 if t.nivel < 4 else 34}, *range(1, len(qs))]}}) + "\n")
    (RAIZ / f"models/item/{nome}.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/{nome}"}}) + "\n")
    (RAIZ / f"models/item/{nome}_na_mao.json").write_text(modelo(t, nome))
    return Image.fromarray(t.out, "RGBA")


def pedacos(t):
    """Junta pixels vizinhos de mesma grossura em caixas (x0, y0, x1, y1, fundo, frente, brasa)."""
    q = lambda v: round(v * 2) / 2
    chave = {(x, y): (q(t.fundo[y, x]), q(t.frente[y, x]), bool(t.brasa[y, x])) for y, x in np.argwhere(t.out[:, :, 3] > 0)}
    livres, saida = set(chave), []
    for y in range(N):
        for x in range(N):
            if (x, y) not in livres:
                continue
            k, x1 = chave[x, y], x
            while (x1 + 1, y) in livres and chave[x1 + 1, y] == k:
                x1 += 1
            y1 = y
            while all((i, y1 + 1) in livres and chave[i, y1 + 1] == k for i in range(x, x1 + 1)):
                y1 += 1
            livres -= {(i, j) for i in range(x, x1 + 1) for j in range(y, y1 + 1)}
            saida.append((x, y, x1 + 1, y1 + 1, *k))
    return saida, chave


def modelo(t, nome):
    """A pena esculpida: cada pixel do desenho vira um cubinho, com a grossura e o lugar que ele tem na pena."""
    caixas, chave = pedacos(t)
    tapa = lambda x, y, a, b: (x, y) in chave and chave[x, y][0] <= a and chave[x, y][1] >= b
    elementos = []
    for x0, y0, x1, y1, a, b, brasa in caixas:
        u = lambda *v: [round(k / N * 16, 4) for k in v]
        faces = {"south": {"uv": u(x0, y0, x1, y1), "texture": "#pena"}, "north": {"uv": u(x1, y0, x0, y1), "texture": "#pena"}}
        if not all(tapa(x0 - 1, y, a, b) for y in range(y0, y1)):
            faces["west"] = {"uv": u(x0, y0, x0 + 1, y1), "texture": "#pena"}
        if not all(tapa(x1, y, a, b) for y in range(y0, y1)):
            faces["east"] = {"uv": u(x1 - 1, y0, x1, y1), "texture": "#pena"}
        if not all(tapa(x, y0 - 1, a, b) for x in range(x0, x1)):
            faces["up"] = {"uv": u(x0, y0, x1, y0 + 1), "texture": "#pena"}
        if not all(tapa(x, y1, a, b) for x in range(x0, x1)):
            faces["down"] = {"uv": u(x0, y1 - 1, x1, y1), "texture": "#pena"}
        e = {"from": [x0 / 2, 16 - y1 / 2, 8 + a / 2], "to": [x1 / 2, 16 - y0 / 2, 8 + b / 2], "faces": faces}
        if brasa:
            e.update(light_emission=12, shade=False)
        elementos.append(e)
    m = {"parent": "galetocraft:item/pena_na_mao", "textures": {"particle": "#pena", "pena": f"galetocraft:item/{nome}"}, "elements": elementos}
    return json.dumps(m, separators=(",", ":")) + "\n"


NA_MAO = {  # segurada pelo cálamo, com a face virada para quem segura; no chão, no quadro e na cabeça, do tamanho de um item
    "gui_light": "front",
    "display": {
        "firstperson_righthand": {"rotation": [0, 160, 25], "translation": [-1, 4.5, -1], "scale": [0.6, 0.6, 0.6]},
        "firstperson_lefthand": {"rotation": [0, -20, -25], "translation": [-1, 4.5, -1], "scale": [0.6, 0.6, 0.6]},  # o jogo troca o sinal de x, y e z: vira o espelho da outra mão
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.5, 0.5], "scale": [0.85, 0.85, 0.85]},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.5, 0.5], "scale": [0.85, 0.85, 0.85]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    },
}


def prancha(ims, saida, e=12):
    W = len(ims) * (N * e + 12) + 12
    c = Image.new("RGBA", (W, N * e + 24 + N * 3 + 20), (139, 139, 139, 255))
    for i, im in enumerate(ims):
        z = im.resize((N * e, N * e), Image.NEAREST)
        c.alpha_composite(z, (12 + i * (N * e + 12), 12))
        x = 12 + i * (N * e + 12)
        for q in (1, 2, 3):
            z = im.resize((N * q, N * q), Image.NEAREST)
            c.alpha_composite(z, (x, N * e + 24))
            x += N * q + 10
    c.convert("RGB").save(saida)


if __name__ == "__main__":
    ims = [salvar(f(), f"pena_captura_{i}") for i, f in enumerate((pena1, pena2, pena3, pena4, pena5), 1)]
    (RAIZ / "models/item/pena_na_mao.json").write_text(json.dumps(NA_MAO, indent=2) + "\n")
    if len(sys.argv) > 1:
        prancha(ims, sys.argv[1])
