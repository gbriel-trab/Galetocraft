"""Ateliê de itens: ícones 32x32 no mesmo estilo das Penas de Captura.

Cada peça do desenho é uma forma com volume (bola, cano, placa, telha...), iluminada de cima, à esquerda. O desenho é feito 10
vezes maior e reduzido escolhendo o tom da rampa de cor, nunca por média de cor. Cada peça leva o contorno dela, na cor dela,
por cima do que estava embaixo. Detalhe miúdo (olho, semente, costura) entra no fim, pixel por pixel, com ponto() e desenho().

    from itens import Item
    i = Item("broa")
    i.bola(16, 18, 11, 8, "#E9A93A", "migalha")
    i.salvar()

Medidas em pixels do ícone, com (0, 0) no canto de cima à esquerda.
"""
import colorsys
import json
import math
import random
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft"
N, K = 32, 10
LUZ = np.array([-0.50, -0.62, 0.60])
LUZ /= np.linalg.norm(LUZ)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) if isinstance(h, str) else tuple(h[:3])


def mistura(a, b, k):
    return tuple(round(x + (y - x) * k) for x, y in zip(rgb(a), rgb(b)))


def rampa(cor, contraste=1.0):
    """Seis tons, do mais escuro ao mais claro, em volta da cor. A sombra puxa para o frio e a luz para o amarelo, como na ficha das penas."""
    h, l, s = colorsys.rgb_to_hls(*(v / 255 for v in rgb(cor)))
    saida = []
    for k in (-0.40, -0.26, -0.12, 0.0, 0.13, 0.27):
        k *= contraste
        frio, quente = 0.70, 0.14
        alvo = frio if k < 0 else quente
        d = ((alvo - h + 0.5) % 1) - 0.5
        h2 = (h + max(-0.045, min(0.045, d)) * min(1, abs(k) * 3)) % 1
        l2 = l * (1 + k * 1.25) if k < 0 else l + (0.97 - l) * k * 1.7
        s2 = min(1, s * (1 + (0.18 if k < 0 else -0.10) * abs(k) * 3))
        saida.append(tuple(round(v * 255) for v in colorsys.hls_to_rgb(h2, max(0, min(1, l2)), s2)))
    return saida


def contorno(cor):
    """Quase preto, mas da cor da peça."""
    h, l, s = colorsys.rgb_to_hls(*(v / 255 for v in rgb(cor)))
    return tuple(round(v * 255) for v in colorsys.hls_to_rgb(h, min(0.16, l * 0.30), min(1, s * 0.9 + 0.08)))


def _ruido(x, y, escala, semente):
    """Ruído suave de 0 a 1."""
    r = np.random.RandomState(semente % (2 ** 31))
    g = r.rand(64, 64)
    u, v = x / escala + 7, y / escala + 7
    i, j = np.floor(u).astype(int), np.floor(v).astype(int)
    fu, fv = u - i, v - j
    fu, fv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)
    q = lambda a, b: g[a % 64, b % 64]
    return (q(i, j) * (1 - fu) + q(i + 1, j) * fu) * (1 - fv) + (q(i, j + 1) * (1 - fu) + q(i + 1, j + 1) * fu) * fv


def _pontos(x, y, passo, semente, raio=0.5):
    """1 no centro de cada pontinho espalhado, 0 longe."""
    r = np.random.RandomState(semente % (2 ** 31))
    d = np.full(x.shape, 9.0)
    for a in np.arange(-passo, N + passo, passo):
        for b in np.arange(-passo, N + passo, passo):
            px, py = a + r.rand() * passo, b + r.rand() * passo
            d = np.minimum(d, np.hypot(x - px, y - py))
    return (d < raio).astype(float)


# o que cada material faz com o tom (soma) e com o brilho; u, v = lugar na peça, em pixels
MATERIAIS = {
    "liso": lambda u, v, s: 0 * u,
    "pano": lambda u, v, s: 0.05 * np.sign(np.sin(u * 3.14) * np.sin(v * 3.14)),
    "couro": lambda u, v, s: 0.16 * (_ruido(u, v, 2.2, s) - 0.5) - 0.10 * _pontos(u, v, 4, s, 0.45),
    "palha": lambda u, v, s: 0.17 * np.sign(np.sin(v * 2.1 + np.round(u / 2) * 3.14)) + 0.08 * (_ruido(u, v, 1.0, s) - 0.5),
    "fibra": lambda u, v, s: 0.26 * (_ruido(u * 3, v * 0.5, 1.6, s) - 0.5),
    "madeira": lambda u, v, s: 0.24 * (_ruido(u * 0.35, v * 2.4, 1.6, s) - 0.5),
    "migalha": lambda u, v, s: 0.24 * (_ruido(u, v, 1.5, s) - 0.5) + 0.16 * _pontos(u, v, 3.2, s, 0.5) - 0.12 * _pontos(u, v, 4, s + 1, 0.5),
    "grao": lambda u, v, s: 0.34 * (_pontos(u, v, 1.9, s, 0.72) - 0.45),
    "metal": lambda u, v, s: 0 * u,
    "vidro": lambda u, v, s: 0 * u,
    "barro": lambda u, v, s: 0.07 * np.sin(v * 2.6) + 0.10 * (_ruido(u, v, 2.0, s) - 0.5),
    "pena": lambda u, v, s: 0.18 * np.sign(np.sin((v + np.abs(u) * 0.9) * 2.0)),
    "gema": lambda u, v, s: 0 * u,
}
LUSTRE = {"metal": 0.55, "vidro": 0.6, "gema": 0.5, "liso": 0.22, "barro": 0.15, "couro": 0.12}


class Item:
    def __init__(self, nome):
        self.nome = nome
        yy, xx = np.mgrid[0:N * K, 0:N * K]
        self.x, self.y = (xx + 0.5) / K, (yy + 0.5) / K
        self.out = np.zeros((N, N, 4), np.uint8)
        self.brasa = np.zeros((N, N), bool)
        self.n = 0
        self.peca = np.full((N, N), -1)

    # ------------------------------------------------------------ formas: cada uma dá máscara, normal e (u, v)

    def _pintar(self, m, nx, ny, nz, cor, material, u=None, v=None, borda=True, k=0.0, contraste=1.0, tons=None, sombra=None, seco=False):
        """Ilumina, reduz e põe por cima. {@code borda}: contorno próprio (True), nenhum (False) ou uma cor."""
        self.n += 1
        u, v = (self.x if u is None else u), (self.y if v is None else v)
        s = sum(map(ord, self.nome)) * 31 + self.n * 97
        luz = nx * LUZ[0] + ny * LUZ[1] + nz * LUZ[2]
        tom = 0.16 + 0.72 * np.clip(luz, 0, 1) + MATERIAIS[material](u, v, s) + k
        brilho = LUSTRE.get(material, 0) * np.clip(2 * luz * nz - LUZ[2], 0, 1) ** 14  # reflexo para quem olha de frente
        tom = np.clip(tom + brilho * 1.2, 0, 0.999)
        cheio, media = self._reduzir(m, tom)
        pal = tons or rampa(cor, contraste)
        pal = [rgb(c) for c in pal]
        feito = np.zeros((N, N), bool)
        for y, x in np.argwhere(cheio):
            self.out[y, x] = (*pal[min(len(pal) - 1, int(media[y, x] * len(pal)))], 255)
            feito[y, x] = True
        if borda is not False:
            b = contorno(cor) if borda is True else rgb(borda)
            for y, x in np.argwhere(feito):
                for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= y + a < N and 0 <= x + c < N and not feito[y + a, x + c]:
                        self.out[y + a, x + c] = (*b, 255)
                        self.peca[y + a, x + c] = -1
        self.peca[feito] = self.n
        self.brasa[feito] = False
        return self

    @staticmethod
    def _reduzir(m, tom):
        q = m.reshape(N, K, N, K)
        soma = q.sum((1, 3))
        return soma >= K * K * 0.5, np.where(m, tom, 0).reshape(N, K, N, K).sum((1, 3)) / np.maximum(soma, 1)

    def _local(self, cx, cy, giro):
        a = math.radians(giro)
        dx, dy = self.x - cx, self.y - cy
        return dx * math.cos(a) + dy * math.sin(a), -dx * math.sin(a) + dy * math.cos(a), a

    @staticmethod
    def _gira(nx, ny, a):
        return nx * math.cos(a) - ny * math.sin(a), nx * math.sin(a) + ny * math.cos(a)

    def bola(self, cx, cy, rx, ry, cor, material="liso", giro=0, corte=None, chato=1.0, **o):
        """Elipse gordinha. {@code corte}: função(u, v) que diz o que fica. {@code chato} < 1 achata o volume."""
        u, v, a = self._local(cx, cy, giro)
        r2 = (u / rx) ** 2 + (v / ry) ** 2
        m = r2 <= 1
        if corte:
            m &= corte(u, v)
        nz = np.sqrt(np.clip(1 - r2, 0, 1))
        nx, ny = u / rx * chato, v / ry * chato
        n = np.sqrt(nx ** 2 + ny ** 2 + nz ** 2) + 1e-9
        gx, gy = self._gira(nx / n, ny / n, a)
        return self._pintar(m, gx, gy, nz / n, cor, material, u, v, **o)

    def cano(self, pontos, raio, cor, material="liso", **o):
        """Um tubo pelos pontos. {@code raio}: número, ou função de 0 a 1."""
        c = curva(pontos) if len(pontos) > 2 else np.linspace(pontos[0], pontos[1], 240)
        tg = np.gradient(c, axis=0)
        tg /= np.maximum(np.hypot(*tg.T), 1e-9)[:, None]
        P = np.stack([self.x.ravel(), self.y.ravel()], 1)
        d2 = ((P[:, None, :] - c[None, ::3]) ** 2).sum(-1)
        i = d2.argmin(1) * 3
        rel = P - c[i]
        lado = rel[:, 0] * -tg[i, 1] + rel[:, 1] * tg[i, 0]
        s = i / (len(c) - 1)
        r = raio(s) if callable(raio) else np.full(len(s), float(raio))
        d = np.sqrt(d2.min(1))
        m = d <= r
        f = np.clip(lado / np.maximum(r, 1e-6), -1, 1)
        nx, ny, nz = -tg[i, 1] * f, tg[i, 0] * f, np.sqrt(np.clip(1 - f * f, 0, 1))
        comp = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(c, axis=0).T))])
        g = self.x.shape
        return self._pintar(m.reshape(g), nx.reshape(g), ny.reshape(g), nz.reshape(g), cor, material, lado.reshape(g), comp[i].reshape(g), **o)

    def placa(self, pontos, cor, material="liso", chanfro=1.6, inclina=(0, 0), **o):
        """Polígono com a beirada arredondada. {@code inclina}: para onde a face olha, (x, y) de -1 a 1."""
        p = np.array(pontos, float)
        X, Y = self.x, self.y
        dentro = np.zeros(X.shape, bool)
        dist, gx, gy = np.full(X.shape, 1e9), np.zeros(X.shape), np.zeros(X.shape)
        for (x0, y0), (x1, y1) in zip(p, np.roll(p, -1, 0)):
            cruza = ((y0 > Y) != (y1 > Y)) & (X < (x1 - x0) * (Y - y0) / ((y1 - y0) or 1e-9) + x0)
            dentro ^= cruza
            ex, ey = x1 - x0, y1 - y0
            t = np.clip(((X - x0) * ex + (Y - y0) * ey) / (ex * ex + ey * ey + 1e-9), 0, 1)
            qx, qy = X - (x0 + t * ex), Y - (y0 + t * ey)
            d = np.hypot(qx, qy)
            perto = d < dist
            dist = np.where(perto, d, dist)
            gx, gy = np.where(perto, -qx, gx), np.where(perto, -qy, gy)
        gn = np.maximum(np.hypot(gx, gy), 1e-9)
        f = np.clip(1 - dist / max(chanfro, 1e-6), 0, 1)
        nx, ny = gx / gn * f * 0.9 + inclina[0] * (1 - f), gy / gn * f * 0.9 + inclina[1] * (1 - f)
        nz = np.sqrt(np.clip(1 - nx ** 2 - ny ** 2, 0.02, 1))
        return self._pintar(dentro, nx, ny, nz, cor, material, **o)

    def telha(self, cx, cy, w, h, cor, material="liso", giro=0, boca=1.0, barriga=0.0, corte=None, **o):
        """Vaso, copo, saco: um corpo redondo em pé. {@code boca}: largura em cima em relação à base; {@code barriga} engorda o meio."""
        u, v, a = self._local(cx, cy, giro)
        t = v / h + 0.5
        meia = w / 2 * (boca + (1 - boca) * np.clip(t, 0, 1) + barriga * np.sin(np.clip(t, 0, 1) * math.pi))
        fundo = 0.16 * h * 0.35 * np.sqrt(np.clip(1 - (u / np.maximum(meia, 1e-6)) ** 2, 0, 1))
        m = (np.abs(u) <= meia) & (t >= 0) & (v <= h / 2 + fundo - 0.16 * h * 0.35)
        if corte:
            m &= corte(u, v)
        f = np.clip(u / np.maximum(meia, 1e-6), -1, 1)
        ny = 0.30 * (t - 0.35)
        nx, nz = f * 0.95, np.sqrt(np.clip(1 - (f * 0.95) ** 2, 0.02, 1))
        gx, gy = self._gira(nx, ny, a)
        return self._pintar(m, gx, gy, nz, cor, material, u, v, **o)

    # ------------------------------------------------------------ miudezas

    def ponto(self, x, y, cor, brasa=False):
        if 0 <= x < N and 0 <= y < N:
            self.out[y, x] = (*rgb(cor), 255) if cor is not None else 0
            self.brasa[y, x] = brasa
        return self

    def desenho(self, x, y, linhas, cores, brasa=""):
        for j, l in enumerate(linhas):
            for i, c in enumerate(l):
                if c != "." and c in cores:
                    self.ponto(x + i, y + j, cores[c], c in brasa)
        return self

    def linha(self, x0, y0, x1, y1, cor, passo=1):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for k in range(0, n + 1, passo):
            self.ponto(round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n), cor)
        return self

    def tingir(self, onde, cor, k):
        """Mistura uma cor no que já está pintado. {@code onde}: função(x, y) sobre os pixels."""
        for y in range(N):
            for x in range(N):
                if self.out[y, x, 3] and onde(x, y):
                    self.out[y, x, :3] = mistura(self.out[y, x, :3], cor, k)
        return self

    def contornar(self, cor):
        """Um contorno só em volta de tudo o que já foi desenhado."""
        cheio = {(x, y) for y, x in np.argwhere(self.out[:, :, 3] > 0)}
        for x, y in cheio:
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if (x + a, y + b) not in cheio:
                    self.ponto(x + a, y + b, cor)
        return self

    # ------------------------------------------------------------ saída

    def imagem(self):
        return Image.fromarray(self.out, "RGBA")

    def salvar(self, mao="generated", pasta="item"):
        """Grava a textura, o modelo e a definição do item. {@code mao}: generated, handheld ou None (só a textura)."""
        t = RAIZ / f"textures/{pasta}/{self.nome}.png"
        t.parent.mkdir(parents=True, exist_ok=True)
        self.imagem().save(t, optimize=True)
        if mao:
            for lugar, conteudo in ((f"models/item/{self.nome}.json", {"parent": f"minecraft:item/{mao}", "textures": {"layer0": f"galetocraft:{pasta}/{self.nome}"}}),
                                    (f"items/{self.nome}.json", {"model": {"type": "minecraft:model", "model": f"galetocraft:item/{self.nome}"}})):
                a = RAIZ / lugar
                if lugar.startswith("items/") and a.exists():
                    continue  # pode ter mudado à mão, como a do Apito, que vai à boca
                a.parent.mkdir(parents=True, exist_ok=True)
                a.write_text(json.dumps(conteudo, indent=2) + "\n", encoding="utf-8")
        return self


def curva(pontos, n=60):
    """Curva suave que passa pelos pontos (x, y), com passo igual."""
    p = [np.array(q, float) for q in pontos]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    s = []
    for i in range(1, len(p) - 2):
        a, b, c, d = p[i - 1:i + 3]
        for k in range(n):
            t = k / n
            s.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    s.append(p[-2])
    a = np.array(s)
    d = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(a, axis=0).T))])
    e = np.linspace(0, d[-1], 300)
    return np.stack([np.interp(e, d, a[:, 0]), np.interp(e, d, a[:, 1])], 1)


def prancha(itens, saida, colunas=8, e=5, fundo=(139, 139, 139)):
    """Folha de conferência: cada item grande e, embaixo, no tamanho em que aparece no jogo (escalas 2 e 1)."""
    L, A = N * e + 10, N * e + 78
    f = Image.new("RGB", (L * colunas, A * math.ceil(len(itens) / colunas)), fundo)
    for i, it in enumerate(itens):
        x, y = i % colunas * L + 5, i // colunas * A + 5
        im = it.imagem()
        for k, dx, dy in ((e, 0, 0), (2, 0, N * e + 3), (1, 70, N * e + 20)):
            z = im.resize((N * k, N * k), Image.NEAREST)
            f.paste(z, (x + dx, y + dy), z)
    f.save(saida)
    return f
