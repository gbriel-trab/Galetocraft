"""Os oito quadros das alas: a turma de cada ala posando num canto do terreiro ou do sertão.

Os galetos são os modelos aprovados do jogo, com a pele deles (só leitura), num cenário montado de cubos; a luz, a sombra e o reflexo
são da mesma cena (ferramentas/pintura3d.py). Depois a foto vira pintura: contorno, poucas tintas e a moldura.

Saída: textures/painting/ala_<ala>.png, com 64 pixels por bloco, e data/galetocraft/painting_variant/ala_<ala>.json (o tamanho na parede).
Uso: python3 ferramentas/gerar_quadros.py [ala ...] [--ampliado PASTA]   (sem nome: as oito; ampliado: cópia 4x para olhar)
"""
import json
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pintura3d import AGUA, RAIZ, RECURSOS, Camera, Cena, borrar, cor, iluminar, mistura, render_geo, suave

PIXELS = 64  # por bloco de parede
VEZES = 4    # cada pixel do quadro é a média de 4x4
MOLDURA = 5
DADOS = RAIZ / "galetocraft/src/main/resources/data/galetocraft/painting_variant"
SAIDA = RECURSOS / "textures/painting"


# ---------------------------------------------------------------- ruído e céu

def ruido(x, y, semente=0):
    """Ruído suave de 0 a 1 em pontos quaisquer."""
    tab = np.random.default_rng(semente).random((256, 256)).astype(np.float32)
    xi, yi = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - xi, y - yi
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = tab[yi % 256, xi % 256], tab[yi % 256, (xi + 1) % 256]
    c, d = tab[(yi + 1) % 256, xi % 256], tab[(yi + 1) % 256, (xi + 1) % 256]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


def nuvem(x, y, semente=0, oitavas=5):
    s, p, t = 0, 0.5, 0
    for k in range(oitavas):
        s, t, p = s + p * ruido(x * 2 ** k, y * 2 ** k, semente + k), t + p, p / 2
    return s / t


def degrade(v, paradas):
    """Cor de cada valor: {@code paradas} = [(valor, '#cor'), ...] em ordem crescente."""
    vs = [p[0] for p in paradas]
    cs = np.array([cor(p[1]) for p in paradas])
    return np.dstack([np.interp(v, vs, cs[:, k]) for k in range(3)]).astype(np.float32)


class Ceu:
    """O fundo pintado: cor pela altura do olhar, sol ou lua, nuvens e serras ao longe."""

    def __init__(self, paradas, disco=None, nuvens=(), serras=(), estrelas=0, degraus=26):
        self.paradas, self.disco, self.nuvens, self.serras, self.estrelas, self.degraus = paradas, disco, nuvens, serras, estrelas, degraus

    def __call__(self, raios):
        r = raios / np.linalg.norm(raios, axis=-1, keepdims=True)
        az, el = np.degrees(np.arctan2(r[..., 0], r[..., 2])), np.degrees(np.arcsin(r[..., 1]))
        # pinceladas: o degradê anda em degraus tortos, como tinta passada em faixas
        torto = el + (nuvem(az * 0.12, el * 0.5, 91, 3) - 0.5) * 5
        passo = (self.paradas[-1][0] - self.paradas[0][0]) / self.degraus
        im = degrade(np.floor(torto / passo) * passo, self.paradas)
        if self.estrelas:
            q = 0.55
            cx, cy = np.floor(az / q), np.floor(el / q)
            s = ruido(cx * 7.13 + 0.5, cy * 3.77 + 0.5, 5) * ruido(cx * 1.9 + 11.5, cy * 9.1 + 3.5, 6)
            forte = (s > 1 - self.estrelas) * suave(4, 22, el)
            im = mistura(im, cor("#fff3cf"), forte * (0.45 + 0.55 * ruido(cx, cy, 8)))
        if self.disco:
            d_az, d_el, raio, c, halo, alcance, manchas = self.disco
            d = np.hypot((az - d_az) * np.cos(np.radians(el)), el - d_el)
            im = im + cor(halo) * (np.exp(-np.clip(d - raio, 0, None) / alcance) * 0.75)[..., None]
            face = np.broadcast_to(cor(c), im.shape)
            if manchas:
                m = nuvem((az - d_az) * 0.35 + 9, (el - d_el) * 0.35 + 9, 33, 4)
                face = face * (1 - 0.2 * suave(0.5, 0.6, m) - 0.08 * suave(raio * 0.7, raio, d))[..., None]
            im = np.where((d < raio)[..., None], face if manchas else np.maximum(face * 1.35, im), im)
        for base, espessura, escala, cheio, clara, escura, semente in self.nuvens:
            n = nuvem(az * escala, el * escala * 2.6, semente)
            forma = n - (np.abs(el - base) / espessura) ** 2 * 0.35
            corpo = suave(1 - cheio, 1 - cheio + 0.05, forma)
            # a barriga da nuvem é mais escura que o topo
            acima = nuvem(az * escala, (el + espessura * 0.16) * escala * 2.6, semente)
            luz = suave(-0.05, 0.12, n - acima)
            luz = np.floor(luz * 4) / 4
            im = mistura(im, mistura(np.broadcast_to(cor(escura), im.shape), cor(clara), luz), corpo * 0.95)
        for topo, onda, escala, c, luz_c, semente, *chapada in self.serras:
            f = (nuvem(az * escala, az * 0 + semente, semente, 5) - 0.5) * 2
            if chapada:  # topo reto e encosta em pé
                f = np.clip(f * 5, -0.9, 0.75) + f * 0.35
            f = topo + f * onda
            f = np.round(f / 0.3) * 0.3
            dentro = el < f
            encosta = nuvem(az * escala * 5 + el * 0.5, el * 0.55, semente + 3, 3)
            tinta = mistura(np.broadcast_to(cor(c), im.shape), cor(luz_c), np.floor(suave(0.42, 0.62, encosta) * 3) / 3 * 0.8)
            im = np.where(dentro[..., None], tinta, im)
        return im


# ---------------------------------------------------------------- cenário

def chao(cena, xs, zs, altura, tinta, cel=0.25, graos=8, semente=3, grao=0.16):
    """O terreno em degraus de cubo. {@code altura(x, z)} e {@code tinta(x, z, y)} recebem matrizes."""
    nx, nz = round((xs[1] - xs[0]) / cel), round((zs[1] - zs[0]) / cel)
    X, Z = np.meshgrid(xs[0] + (np.arange(nx) + 0.5) * cel, zs[0] + (np.arange(nz) + 0.5) * cel)
    H = np.round(altura(X, Z) / 0.0625) * 0.0625
    k = max(1, round(cel * graos))
    fx, fz = np.meshgrid(xs[0] + (np.arange(nx * k) + 0.5) * cel / k, zs[0] + (np.arange(nz * k) + 0.5) * cel / k)
    T = tinta(fx, fz, np.repeat(np.repeat(H, k, 0), k, 1))
    r = np.random.default_rng(semente)
    T = T * (1 + (r.random(T.shape[:2]) - 0.5) * 2 * grao)[..., None]
    T = np.dstack([T.clip(0, 1), np.ones(T.shape[:2])]).astype(np.float32)
    for j in range(nz):
        for i in range(nx):
            x, z, y = xs[0] + i * cel, zs[0] + j * cel, H[j, i]
            cena.face((x, y, z), (cel, 0, 0), (0, 0, cel), (0, 1, 0), (T, None), (i * k, j * k, (i + 1) * k, (j + 1) * k))
            c = T[j * k + k // 2, i * k + k // 2, :3] * 0.8
            frente = H[j - 1, i] if j else y - 1
            if y - frente > 1e-3:
                cena.face((x, frente, z), (cel, 0, 0), (0, y - frente, 0), (0, 0, -1), c=c)
            for d, xx in ((-1, x), (1, x + cel)):
                viz = H[j, i + d] if 0 <= i + d < nx else y - 0.5
                if y - viz > 1e-3:
                    cena.face((xx, viz, z), (0, 0, cel), (0, y - viz, 0), (d, 0, 0), c=c)


def agua(cena, xs, zs, y, cel=1.0):
    for x in np.arange(xs[0], xs[1], cel):
        for z in np.arange(zs[0], zs[1], cel):
            cena.face((x, y, z), (cel, 0, 0), (0, 0, cel), (0, 1, 0), c=(0.1, 0.3, 0.35), materia=AGUA)


def pedra(cena, x, y, z, raios, tinta, semente=1, lado=0.14, rugas=0.22, musgo=None, faixas=0.0):
    """Um lajedo redondo, talhado em cubinhos."""
    a, b, c = raios
    n = [int(np.ceil(2 * v / lado)) + 2 for v in raios]
    g = np.stack(np.meshgrid(*[(np.arange(k) + 0.5 - k / 2) * lado for k in n], indexing="ij"), -1)
    torto = nuvem(g[..., 0] * 1.1 + g[..., 2] * 0.7 + semente, g[..., 1] * 1.3 + g[..., 2] * 0.5, semente, 3) - 0.5
    d = (np.abs(g[..., 0] / a) ** 2.4 + np.abs(g[..., 1] / b) ** 2.4 + np.abs(g[..., 2] / c) ** 2.4) ** (1 / 2.4)
    cheio = d + torto * rugas * 2 < 0.98
    r = np.random.default_rng(semente)
    m = nuvem(g[..., 0] * 2 + g[..., 2] * 2, g[..., 1] * 3, semente + 5, 3)
    base = cor(tinta) * (0.8 + 0.4 * m + (r.random(m.shape) - 0.5) * 0.14 + faixas * np.sin(g[..., 1] * 9 + torto * 6))[..., None]
    if musgo:
        verde = suave(0.45, 0.7, m + g[..., 1] / b * 0.25)
        base = mistura(base, cor(musgo) * (0.8 + 0.4 * r.random(m.shape))[..., None], verde * 0.8)
    cena.voxels(cheio, base.clip(0, 1), (x - n[0] * lado / 2, y - n[1] * lado / 2, z - n[2] * lado / 2), lado)


def pilar(cena, base, lado, alt, tex, giro=(0, 0, 0), topo=None):
    """Um poste de quatro lados com a mesma pele em cada um (tronco, braço de cacto, mourão)."""
    M = render_geo.rot(*giro)
    base = np.asarray(base, float)
    h, w = tex.shape[:2]
    l = lado / 2
    for n, o, e in (((0, 0, -1), (-l, alt, -l), (lado, 0, 0)), ((1, 0, 0), (l, alt, -l), (0, 0, lado)),
                    ((-1, 0, 0), (-l, alt, l), (0, 0, -lado)), ((0, 0, 1), (l, alt, l), (-lado, 0, 0))):
        cena.face(M @ np.array(o, float) + base, M @ np.array(e, float), M @ np.array((0, -alt, 0), float), M @ np.array(n, float), (tex, None), (0, 0, w, h))
    c = tex[0, w // 2, :3] if topo is None else cor(topo)
    for y, n in ((alt, 1), (0, -1)):
        cena.face(M @ np.array((-l, y, -l), float) + base, M @ np.array((lado, 0, 0), float), M @ np.array((0, 0, lado), float), M @ np.array((0, n, 0), float), c=c)


def tex_cacto(lado, alt, verde="#4f7d3a", semente=0, graos=14):
    w, h = max(5, round(lado * graos)), max(4, round(alt * graos))
    r = np.random.default_rng(semente)
    m = np.ones((h, w)) + (r.random((h, w)) - 0.5) * 0.16
    for x in range(w):
        m[:, x] *= (1.18, 0.74, 1.05)[x % 3]
    t = cor(verde) * m[..., None]
    for x in range(0, w, 3):
        for y in range(x % 2, h, 3):
            t[y, x] = cor("#e9dfae")
    return np.dstack([t.clip(0, 1), np.ones((h, w))]).astype(np.float32)


def mandacaru(cena, x, y, z, alt, bracos, semente=0, lado=0.34, flor=None, verde="#4f7d3a"):
    """O cacto-candelabro do sertão. {@code bracos}: (altura de onde sai, para que lado, comprimento, altura do braço)."""
    pilar(cena, (x, y, z), lado, alt, tex_cacto(lado, alt, verde, semente), topo="#7fae52")
    for k, (h, para, sai, sobe) in enumerate(bracos):
        l = lado * 0.82
        dx, dz = np.sin(np.radians(para)), -np.cos(np.radians(para))
        for j in np.arange(0, sai, l * 0.5):
            cena.caixa((x + dx * (lado / 2 + j), y + h, z + dz * (lado / 2 + j)), (l, l, l), cor(verde) * 0.9, (0, -para, 0), graos=10, sorte=np.random.default_rng(k))
        px, pz = x + dx * (lado / 2 + sai), z + dz * (lado / 2 + sai)
        pilar(cena, (px, y + h - l / 2, pz), l, sobe, tex_cacto(l, sobe, verde, semente + k + 1), topo="#7fae52")
        if flor and k % 2 == 0:
            cena.caixa((px, y + h - l / 2 + sobe + 0.06, pz), (0.16, 0.14, 0.16), cor(flor))
    if flor:
        cena.caixa((x, y + alt + 0.07, z), (0.2, 0.16, 0.2), cor(flor))


def mato(desenho, tintas):
    """Uma planta de papel (como as do Minecraft) desenhada em letras."""
    linhas = [l for l in desenho.strip("\n").split("\n")]
    w = max(map(len, linhas))
    t = np.zeros((len(linhas), w, 4), np.float32)
    for j, l in enumerate(linhas):
        for i, ch in enumerate(l):
            if ch in tintas:
                t[j, i] = (*cor(tintas[ch]), 1)
    return t


CAPIM = r"""
....a.......
.b..a...a...
.b.aa..a..b.
.bb.a..a.bb.
..b.ab.a.b..
b.bba.ba.b.a
bb.ba.ba.b.a
.b.babbabbaa
.bbbabbabba.
..bbabbabb..
"""
FLORZINHA = r"""
...f......f.
..fmf....fmf
...f......f.
...a..f...a.
.b.a.fmf..a.
.b.a..f..ba.
.bb.a.a.bba.
..b.a.a.b.a.
..bbabaabba.
...babbabb..
"""
AGAVE = r"""
.......a........
...a...a....a...
...aa..ab..aa...
a...ab.ab.ab....
aa..aab.abab..aa
.aa..aababb.aab.
..aab.aabab.ab..
...aabaabbaab...
....aabaabab....
.....abababb....
......abab......
"""
SAMAMBAIA = r"""
......b.........
..bb..a..bb.....
bbaab.ab.aabb...
b..baabaab..bb..
.bbb.aaab.bbb.b.
bb.baabaabab..b.
b...bb.ab.b.ab..
..bbaaabaaabbb..
.bb..bbab..b..b.
.b..b.aab.bb..b.
.....baab.......
"""


def planta(cena, x, y, z, tex, larg, giro=20, cruz=True):
    alt = larg * tex.shape[0] / tex.shape[1]
    for g in ((giro, giro + 90) if cruz else (giro,)):
        M = render_geo.rot(0, g, 0)
        e = M @ np.array((larg, 0, 0), float)
        # a luz de uma folha vem de cima: a normal aponta para o alto, senão ela pisca clara e escura
        cena.face(np.array((x, y + alt, z)) - e / 2, e, (0, -alt, 0), M @ np.array((0, 0.75, -0.65)), (tex, None), (0, 0, tex.shape[1], tex.shape[0]))


def canteiro(cena, r, quantos, xs, zs, altura, texs, larg=(0.35, 0.6), fora=()):
    """Espalha plantas pelo chão, menos em cima de quem posa ({@code fora}: (x, z, raio))."""
    for _ in range(quantos):
        x, z = r.uniform(*xs), r.uniform(*zs)
        if any((x - a) ** 2 + (z - b) ** 2 < c * c for a, b, c in fora):
            continue
        planta(cena, x, float(altura(np.array(x), np.array(z))) - 0.02, z, texs[r.integers(len(texs))], r.uniform(*larg), r.uniform(0, 90))


def tex_madeira(w, h, tinta="#7a5433", semente=0, deitada=False):
    r = np.random.default_rng(semente)
    veio = np.repeat((r.random((1, w)) - 0.5) * 0.36, h, 0) + (r.random((h, w)) - 0.5) * 0.14
    t = cor(tinta) * (1 + veio)[..., None]
    for _ in range(max(1, w * h // 60)):
        a, b = r.integers(h), r.integers(w)
        t[a:a + r.integers(2, 6), b] *= 0.68
    t = np.dstack([t.clip(0, 1), np.ones((h, w))]).astype(np.float32)
    return t.transpose(1, 0, 2) if deitada else t


def folha_palmeira(n=26):
    """A palha de uma carnaúba ou coqueiro, de lado: talo no meio e franja caindo."""
    t = np.zeros((14, n, 4), np.float32)
    for i in range(n):
        cai = int(3 + 9 * np.sin(np.pi * min(1, (i + 3) / n)) * (0.75 + 0.25 * (i % 2)))
        meio = 2
        t[meio, i] = (*cor("#a8b45a"), 1)
        for j in range(1, cai):
            if (i + j) % 4 != 3:
                t[min(13, meio + j), i] = (*(cor("#5f8a3c") * (1.1 - 0.045 * j)), 1)
        if i % 3:
            t[meio - 1, i] = (*cor("#7ea24a"), 1)
    return t


def coqueiro(cena, x, y, z, alt, inclina=8, semente=0, folhas=9, comp=2.0):
    r = np.random.default_rng(semente)
    p = np.array((x, y, z), float)
    pedacos = 10
    for k in range(pedacos):
        g = inclina * (k / pedacos) ** 1.2
        passo = alt / pedacos
        pilar(cena, p, 0.3 - 0.008 * k, passo * 1.05, tex_madeira(5, 7, "#8d7452" if k % 2 else "#7d6547", k), (0, 0, -g))
        p = p + render_geo.rot(0, 0, -g) @ np.array((0, passo, 0))
    tex = folha_palmeira()
    for k in range(folhas):
        g = 360 / folhas * k + r.uniform(-10, 10)
        for parte, (cai, l) in enumerate(((-12, 0.55), (22, 0.6))):
            pass
        q = p.copy()
        for parte, cai in enumerate((-22, 12, 44)):
            M = render_geo.rot(0, g, 0) @ render_geo.rot(0, 0, -cai)
            l = comp / 3
            u = (parte * 26 / 3, (parte + 1) * 26 / 3)
            for lado in (-38, 38):
                N = M @ render_geo.rot(lado, 0, 0)
                cena.face(q + N @ np.array((0, 0.08, 0)), N @ np.array((l * 1.04, 0, 0)), N @ np.array((0, -0.62, 0)), N @ np.array((0, 0.6, -0.8 if lado > 0 else 0.8)), (tex, None), (u[0], 0, u[1], 14))
            q = q + M @ np.array((l, 0, 0))
    for k in range(4):
        cena.caixa(p + np.array((np.cos(k * 1.7) * 0.2, -0.12, np.sin(k * 1.7) * 0.2)), (0.2, 0.22, 0.2), cor("#6d8a35" if k % 2 else "#8a6a35"), (0, k * 30, 0))


# ---------------------------------------------------------------- da foto à pintura

def refletir(im, g, P, cena, cam, luz, fundo, nivel, funda, clara, forca=0.62, onda=1.0):
    """A água: o mundo de cabeça para baixo, tremido em ondas."""
    onde = (g["materia"] == AGUA) & (g["dono"] == 0)
    if not onde.any():
        return im
    raios = cam.raios()
    ceu = fundo(raios * (1, -1, 1))
    rev, _, _ = iluminar(cena, cam, luz, ceu, espelho=nivel)
    alt, larg = onde.shape
    X, Y = np.meshgrid(np.arange(larg), np.arange(alt))
    perto = cam.foco / np.maximum(g["z"], 0.1)
    n1 = nuvem(P[..., 0] * 0.9, P[..., 2] * 3.2, 71, 3)
    dx = np.sin(P[..., 2] * 9 + n1 * 9) * perto * 0.045 * onda + (n1 - 0.5) * perto * 0.16 * onda
    dy = (n1 - 0.5) * perto * 0.10 * onda
    ok = np.where(onde)
    xi = (X + np.where(onde, dx, 0)).astype(int).clip(0, larg - 1)
    yi = (Y + np.where(onde, dy, 0)).astype(int).clip(0, alt - 1)
    r = rev[yi, xi]
    perto_ = np.clip(1 - g["z"] / 26, 0, 1)
    corpo = mistura(np.broadcast_to(cor(clara), im.shape), cor(funda), perto_)
    q = forca * (0.75 + 0.25 * perto_)
    agua_ = mistura(corpo, r, q)
    brilho = suave(0.66, 0.72, nuvem(P[..., 0] * 1.6, P[..., 2] * 7.5, 77, 3)) * 0.5
    agua_ = mistura(agua_, cor(clara) * 1.25, brilho)
    saida = im.copy()
    saida[ok] = agua_[ok]
    return saida


def espuma(im, g, P, aneis, nivel, tinta="#f4f2df"):
    """Anéis na água em volta de quem está dentro dela."""
    onde = (g["materia"] == AGUA) & (g["dono"] == 0)
    for x, z, raio in aneis:
        d = np.hypot(P[..., 0] - x, P[..., 2] - z) + (nuvem(P[..., 0] * 4, P[..., 2] * 4, 55, 2) - 0.5) * 0.22
        for k, f in ((0, 0.85), (0.24, 0.55), (0.52, 0.3)):
            im = mistura(im, cor(tinta), onde * (np.abs(d - raio - k) < 0.045) * f)
    return im


def pincel(im, r):
    """Kuwahara: junta as cores vizinhas em manchas de pincel, sem borrar as bordas."""
    lum = im @ np.array((0.3, 0.59, 0.11), np.float32)
    k = 2 * r + 1

    def media(a):
        w = [(r, r), (r, r)] + [(0, 0)] * (a.ndim - 2)
        b = np.pad(a, w, mode="edge").astype(np.float64)
        c = np.cumsum(np.cumsum(np.pad(b, [(1, 0), (1, 0)] + [(0, 0)] * (a.ndim - 2)), 0), 1)
        n = r + 1
        q = (c[n:, n:] - c[:-n, n:] - c[n:, :-n] + c[:-n, :-n]) / n ** 2
        return [q[dy:dy + a.shape[0], dx:dx + a.shape[1]] for dy in (0, r) for dx in (0, r)]
    ms, ls, qs = media(im), media(lum), media(lum ** 2)
    var = np.stack([q - l ** 2 for q, l in zip(qs, ls)])
    esc = var.argmin(0)
    return np.take_along_axis(np.stack(ms), esc[None, ..., None], 0)[0].astype(np.float32)


def pintar(im, g, larg, alt, tintas=72, contraste=1.1, viveza=1.12, contorno=0.85, vinheta=0.22, fundo_pincel=3):
    """Do 3D grande ao quadro: pinceladas no fundo, contorno em quem posa, poucas tintas."""
    im = im.clip(0, 1.6)
    im = im / (1 + np.clip(im - 0.8, 0, None) * 0.55)  # segura os claros sem estourar
    quem = g["dono"]
    borrado = pincel(im, fundo_pincel)
    im = np.where((quem > 0)[..., None], im, borrado)
    lum = im @ np.array((0.3, 0.59, 0.11), np.float32)
    im = lum[..., None] + (im - lum[..., None]) * viveza
    im = (im - 0.42) * contraste + 0.42
    v = VEZES

    def reduz(a):
        return a.reshape(alt, v, larg, v, *a.shape[2:]).mean((1, 3))
    p = reduz(im.clip(0, 1))
    # contorno: o pixel do fundo (ou de quem está atrás) encostado em quem está na frente
    z = np.where(np.isfinite(g["z"]), g["z"], 999.0)
    mostra = (slice(v // 2, None, v), slice(v // 2, None, v))
    q, zz = quem[mostra], z[mostra]
    linha = np.zeros((alt, larg), bool)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        vq, vz = np.roll(q, (dy, dx), (0, 1)), np.roll(zz, (dy, dx), (0, 1))
        linha |= (vq > 0) & (vq != q) & (vz < zz)
    linha[[0, -1]] = linha[:, [0, -1]] = False
    p = mistura(p, p * 0.25 + cor("#2a120c") * 0.35, linha * contorno)
    Y, X = np.mgrid[0:alt, 0:larg]
    d = np.hypot((X / larg - 0.5) * 1.25, Y / alt - 0.5)
    p = p * (1 - vinheta * suave(0.38, 0.78, d))[..., None]
    foto = Image.fromarray((p.clip(0, 1) * 255).round().astype(np.uint8))
    paleta = foto.quantize(tintas, method=Image.Quantize.MAXCOVERAGE if tintas > 256 else Image.Quantize.MEDIANCUT, kmeans=2, dither=Image.Dither.NONE)
    return paleta.convert("RGB")


def moldura(im):
    """Madeira escura com o filete dourado do bico e as cantoneiras; por dentro, a sombra que a moldura faz na tela."""
    a = np.asarray(im).astype(np.float32) / 255
    alt, larg = a.shape[:2]
    Y, X = np.mgrid[0:alt, 0:larg]
    d = np.minimum(np.minimum(X, larg - 1 - X), np.minimum(Y, alt - 1 - Y))
    deitado = np.minimum(Y, alt - 1 - Y) < np.minimum(X, larg - 1 - X)
    ao_longo = np.where(deitado, X, Y)
    baixo_dir = np.where(deitado, Y > alt / 2, X > larg / 2)
    tons = [cor(c) for c in ("#2b170d", "#6b4123", "#8a5a30", "#5a351b", "#d9a441")]
    veio = np.random.default_rng(4).random((max(alt, larg) // 3 + 2, 6))
    for k in range(MOLDURA):
        c = np.broadcast_to(tons[k], a.shape)
        f = np.ones_like(X, float)
        if 0 < k < 4:
            f = 0.86 + 0.28 * veio[ao_longo // 3, k]
        f = f * np.where(baixo_dir, 0.8, 1.08)
        a = np.where((d == k)[..., None], c * f[..., None], a)
    for k, s in ((0, 0.62), (1, 0.82)):  # sombra na tela, só em cima e à esquerda
        m = (d == MOLDURA + k) & ~baixo_dir
        a = np.where(m[..., None], a * s, a)
    # cantoneira: um grão de milho em cada canto
    for cy in (0, 1):
        for cx in (0, 1):
            for y in range(7):
                for x in range(7):
                    if x + y < 9 and min(x, y) < 6:
                        c = cor("#2b170d") if min(x, y) == 0 or x + y == 8 else cor("#f0c65c") if x + y < 5 else cor("#c98a2c")
                        a[alt - 1 - y if cy else y, larg - 1 - x if cx else x] = c
    return Image.fromarray((a.clip(0, 1) * 255).round().astype(np.uint8))


# ---------------------------------------------------------------- as oito cenas

def tronco(cena, pontos, grosso, fino, tinta="#6d4f33", semente=0):
    """Um galho que segue os {@code pontos}, afinando da base para a ponta."""
    P = [np.asarray(p, float) for p in pontos]
    total = sum(np.linalg.norm(b - a) for a, b in zip(P, P[1:]))
    andou = 0
    for k, (a, b) in enumerate(zip(P, P[1:])):
        d = b - a
        comp = np.linalg.norm(d)
        l = grosso + (fino - grosso) * andou / total
        andou += comp
        # leva o eixo y até a direção do galho
        tz = np.degrees(np.arctan2(-d[0], d[1]))
        tx = np.degrees(np.arcsin(np.clip(d[2] / comp, -1, 1)))
        M = render_geo.rot(0, 0, tz) @ render_geo.rot(tx, 0, 0)
        w, h = max(4, round(l * 12)), max(4, round(comp * 12))
        tex = tex_madeira(w, h, tinta, semente + k)
        m = l / 2
        for n, o, e in (((0, 0, -1), (-m, comp + m * 0.6, -m), (l, 0, 0)), ((1, 0, 0), (m, comp + m * 0.6, -m), (0, 0, l)),
                        ((-1, 0, 0), (-m, comp + m * 0.6, m), (0, 0, -l)), ((0, 0, 1), (m, comp + m * 0.6, m), (-l, 0, 0))):
            cena.face(M @ np.array(o, float) + a, M @ np.array(e, float), M @ np.array((0, -comp - m * 0.6, 0), float), M @ np.array(n, float), (tex, None), (0, 0, w, h))


def copa(cena, x, y, z, raios, tinta, semente=0, lado=0.24, furos=0.42, pontos=None):
    """Uma bola de folhas em cubinhos, cheia de falhas; {@code pontos}: cor das flores ou frutas espalhadas."""
    n = [int(np.ceil(2 * v / lado)) + 1 for v in raios]
    g = np.stack(np.meshgrid(*[(np.arange(k) + 0.5 - k / 2) * lado for k in n], indexing="ij"), -1)
    r = np.random.default_rng(semente)
    d = np.sqrt(sum((g[..., k] / raios[k]) ** 2 for k in range(3)))
    m = nuvem(g[..., 0] * 1.5 + g[..., 2] * 1.1 + semente, g[..., 1] * 1.7 + g[..., 2], semente, 3)
    cheio = (d + (m - 0.5) * 0.9 < 0.95) & (r.random(d.shape) > furos * suave(0.45, 1.0, d))
    c = cor(tinta) * (0.62 + 0.5 * m + 0.22 * g[..., 1] / raios[1] + (r.random(d.shape) - 0.5) * 0.3)[..., None]
    if pontos:
        c = np.where((r.random(d.shape) < 0.05)[..., None], cor(pontos), c)
    cena.voxels(cheio, c.clip(0, 1), (x - n[0] * lado / 2, y - n[1] * lado / 2, z - n[2] * lado / 2), lado)


def nuvem_fofa(cena, x, y, z, raios, clara="#fff1dc", semente=0, lado=0.22):
    copa(cena, x, y, z, raios, clara, semente, lado, furos=0.0)


def pilha(x, z):
    return np.array(x, float), np.array(z, float)


def hidromorfos(larg, alt):
    """Manhã na beira do mar: jangada ao longe, coqueiros, a turma nas pedras e na água rasa."""
    c = Cena()
    nivel = 0.0

    def altura(x, z):
        return -0.5 + 0.66 * suave(-0.9, -3.0, z + 0.3 * np.sin(x * 0.9 + 0.6)) + 0.08 * nuvem(x * 1.3, z * 1.3, 4, 2)

    def tinta(x, z, y):
        t = suave(0.02, 0.12, y)
        return mistura(np.broadcast_to(cor("#a87d4e"), (*x.shape, 3)), cor("#e8c987"), t) * (0.9 + 0.2 * nuvem(x * 3, z * 3, 8, 2))[..., None]
    chao(c, (-6, 6), (-4.6, 0.6), altura, tinta)
    agua(c, (-16, 16), (-3.4, 40), nivel, 2.0)
    pedra(c, 2.75, 0.1, 2.3, (1.25, 1.0, 0.8), "#8f7c68", 3, musgo="#6b8a3e")
    pedra(c, -2.75, 0.05, 2.3, (1.35, 0.9, 0.9), "#85735f", 5, musgo="#6b8a3e")
    pedra(c, 4.6, -0.1, 3.6, (0.9, 0.7, 0.7), "#7d6d5c", 6)
    # o capitão na proa do navio dele, que chega de trás
    r = np.random.default_rng(12)
    for k in range(7):
        w = 0.5 + 0.34 * k
        c.caixa((0.28, 0.25 + 0.27 * k, 5.2 - 0.1 * k), (w, 0.26, 2.6), cor("#5a3a24" if k % 2 else "#6b4730"), graos=8, forca=0.2, sorte=r)
    c.caixa((0.28, 2.16, 5.0), (2.9, 0.12, 2.9), cor("#c9962e"), graos=8, sorte=r)
    for x in (-1.1, 1.66):
        c.caixa((x, 2.5, 4.0), (0.1, 0.7, 0.1), cor("#4a2f1e"), graos=6, sorte=r)
    c.galeto("abissario", 0.28, 2.2, 4.6, giro=8, clipe="exibir", t=0.3, tamanho=1.12)
    c.galeto("morsgard", -2.7, 0.85, 2.1, giro=16, clipe="cantar", t=0.3)                     # o guardião em cima da pedra dele
    c.galeto("cocorrego", -0.75, -0.1, 2.2, giro=10, clipe="cantar", t=0.3)
    c.galeto("medusiria", 1.0, 0.75, 2.6, giro=-8, clipe="exibir", t=0.3)                      # dança sem encostar na água
    c.galeto("sirenoco", 2.75, 1.0, 2.2, giro=-24, clipe="cantar", t=0.3, tamanho=0.93)
    c.galeto("martelion", -1.72, 0.12, 0.2, giro=12, clipe="briga", t=0.3, tamanho=1.05)
    c.galeto("abissolume", 1.75, 0.05, 0.4, giro=-24, clipe="briga", t=0.3, tamanho=1.05)
    c.galeto("tartugalo", -1.84, 0.03, -2.5, giro=20, clipe="cantar", t=0.3)
    c.galeto("axococo", -0.6, -0.1, -1.7, giro=8, clipe="cantar", t=0.3)
    c.galeto("baiaco", 0.5, -0.16, -1.7, giro=-6, clipe="briga", t=0.3, tamanho=1.05)
    c.galeto("polvoco", 1.86, 0.03, -2.5, giro=-14, clipe="cantar", t=0.3)
    coqueiro(c, -4.5, 0.0, 4.6, 4.2, inclina=16, semente=2, comp=2.3)
    coqueiro(c, -5.9, 0.0, 6.6, 5.0, inclina=-8, semente=4, comp=2.1)
    # a jangada: vela triangular de pano cru
    jx, jz = -3.4, 24.0
    c.caixa((jx, 0.12, jz), (2.8, 0.2, 0.8), cor("#8a5c34"), graos=6)
    c.caixa((jx - 0.55, 1.9, jz), (0.12, 3.6, 0.1), cor("#5b3a20"))
    for k in range(14):
        w = 2.3 * (1 - k / 14) + 0.1
        c.caixa((jx - 0.45 + w / 2, 0.55 + k * 0.24, jz), (w, 0.25, 0.03), cor("#f6e9c8" if k not in (5, 6) else "#c8452c"))
    r = np.random.default_rng(3)
    verde = mato(CAPIM, {"a": "#a9b84d", "b": "#6d8a3b"})
    for x, z in ((-3.1, -3.0), (-2.8, -3.5), (-3.4, -3.4), (3.0, -3.2), (2.75, -3.6), (3.35, -3.0)):
        planta(c, x, float(altura(*pilha(x, z))) - 0.02, z, verde, r.uniform(0.35, 0.5), r.uniform(0, 90))
    cam = Camera((0.0, 2.2, -8.9), (0.0, 1.5, 0), 34, larg, alt)
    ceu = Ceu([(-3, "#ffe0a0"), (1.5, "#ffd890"), (4, "#ffe9bd"), (7, "#a9dccb"), (11, "#4fb0b8"), (18, "#2a7f9c")],
              nuvens=((5.0, 2.4, 0.16, 0.50, "#fffaf0", "#f0b98a", 12), (10.5, 3, 0.15, 0.52, "#ffffff", "#9fd6cf", 29)),
              serras=((0.7, 0.7, 0.09, "#4f8f86", "#7fb08c", 5),))
    luz = dict(sol=(-0.55, 0.7, -0.62), cor_sol=(1.0, 0.86, 0.62), ceu=(0.52, 0.58, 0.60), chao=(0.40, 0.36, 0.28), centro=(0, 1, 1), raio=6.5,
               contra=((0.6, 0.4, 0.7), (0.35, 0.26, 0.14)), nevoa=(cor("#ffe3ae"), 12, 40, 0.45))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    im = refletir(im, g, P, c, cam, luz, ceu, nivel, "#0f7f8c", "#5fc4bd", forca=0.40)
    im = espuma(im, g, P, ((-0.6, -1.7, 0.40), (0.5, -1.7, 0.44), (-1.72, 0.2, 0.5), (1.75, 0.4, 0.62), (-0.75, 2.2, 0.7), (2.75, 2.3, 1.4), (-2.75, 2.3, 1.5)), nivel)
    return im, g, {}


def fitomorfos(larg, alt):
    """Onde a caatinga encosta na mata: mandacaru de um lado, árvore e samambaia do outro."""
    c = Cena()
    quem = ((-1.95, 0.9, 1.0), (2.35, 0.2, 0.7), (2.35, -0.7, 0.55), (-1.05, -1.1, 0.8), (1.35, -1.5, 0.8), (0.4, -0.2, 0.8))

    def altura(x, z):
        return 0.28 * nuvem(x * 0.7 + 3, z * 0.7, 14, 2) + 0.12 * suave(1.5, 4, z) * 3

    def tinta(x, z, y):
        terra, relva = cor("#b77a45"), cor("#6f9a3c")
        n = nuvem(x * 1.1 + 5, z * 1.1, 6, 3)
        t = suave(0.40, 0.58, n + x * 0.06)
        return mistura(np.broadcast_to(terra, (*x.shape, 3)), relva, np.floor(t * 4) / 4) * (0.85 + 0.3 * nuvem(x * 4, z * 4, 9, 2))[..., None]
    chao(c, (-5.5, 5.5), (-3.2, 7), altura, tinta)
    y0 = lambda x, z: float(altura(*pilha(x, z)))
    c.galeto("cabacoco", -1.95, y0(-1.95, 0.9), 0.9, giro=12, clipe="cantar", t=0.3)
    c.galeto("esporoco", 2.35, y0(2.35, 0.2) + 0.06, 0.2, giro=-4, clipe="cantar", t=0.3, tamanho=1.2)
    c.galeto("castoroco", -1.0, y0(-1.0, -0.8), -1.1, giro=8, clipe="cantar", t=0.3)
    c.galeto("espinhoco", 1.4, y0(1.4, -1.5), -1.5, giro=-12, clipe="cantar", t=0.3, tamanho=0.96)
    c.galeto("esporacus", 0.4, y0(0.4, -0.1), 0.0, giro=-14, clipe="exibir", t=0.3)
    mandacaru(c, -3.35, 0.1, 2.0, 3.0, ((1.0, 90, 0.35, 1.3), (1.45, -90, 0.3, 1.1)), 3, flor="#e8455a")
    mandacaru(c, -4.3, 0.1, 3.6, 3.7, ((1.5, 90, 0.3, 1.5), (1.9, -80, 0.3, 1.0)), 9, flor="#f7e9d0")
    tronco(c, ((3.1, 0, 2.6), (3.0, 1.3, 2.5), (2.8, 2.4, 2.4), (2.3, 3.4, 2.5)), 0.62, 0.34, "#6b4a30", 2)
    tronco(c, ((2.9, 2.1, 2.45), (3.6, 3.2, 2.4)), 0.32, 0.2, "#6b4a30", 5)
    copa(c, 2.6, 3.75, 2.5, (1.7, 0.95, 1.2), "#4f8a35", 4, pontos="#f2b53a")
    copa(c, 4.0, 3.3, 3.1, (1.3, 0.9, 1.1), "#427a34", 7)
    for k, (x, z, h) in enumerate(((-1.9, 5.6, 2.6), (-0.4, 6.4, 3.0), (0.9, 5.8, 2.7), (1.9, 6.6, 3.2))):
        tronco(c, ((x, 0, z), (x + 0.1, h * 0.6, z), (x - 0.1, h, z)), 0.34, 0.22, "#7a5a3c", 11 + k)
        copa(c, x, h + 0.1, z, (1.25, 0.95, 0.8), ("#4c8a42", "#5d9a3f", "#3f7a3f", "#548c37")[k], 20 + k, lado=0.27)
    r = np.random.default_rng(12)
    verde, flor = mato(CAPIM, {"a": "#9cc04c", "b": "#5c8f35"}), mato(FLORZINHA, {"a": "#8fb84a", "b": "#5c8f35", "f": "#f3d14b", "m": "#c8452c"})
    sam, agv = mato(SAMAMBAIA, {"a": "#8cc152", "b": "#4b8a3a"}), mato(AGAVE, {"a": "#a9c17a", "b": "#5f8a58"})
    canteiro(c, r, 60, (0.2, 4.6), (-2.2, 4), altura, (verde, sam, flor, verde), fora=quem)
    canteiro(c, r, 16, (-4.4, 0), (-2.2, 4), altura, (verde, flor), fora=quem)
    planta(c, -2.75, y0(-2.75, -0.5), -0.6, agv, 0.95, 10)
    planta(c, -2.35, y0(-2.35, -1.8), -1.9, agv, 0.6, 40)
    pedra(c, -3.4, 0.2, 0.7, (0.5, 0.35, 0.4), "#9a8468", 8, lado=0.12)
    cam = Camera((0.1, 1.75, -8.2), (0.1, 1.42, 0), 31, larg, alt)
    ceu = Ceu([(-2, "#f4e6b0"), (6, "#e9e8b8"), (12, "#b7dcb4"), (22, "#6fb8a4")], nuvens=((9, 5, 0.12, 0.48, "#fffbe8", "#c9d8a8", 41),),
              serras=((3.4, 1.6, 0.10, "#7fa884", "#a3bf8c", 9), (2.2, 1.2, 0.16, "#5d8a5c", "#7ea364", 3)))
    luz = dict(sol=(-0.5, 0.62, -0.75), cor_sol=(1.02, 0.92, 0.66), ceu=(0.50, 0.58, 0.50), chao=(0.36, 0.34, 0.22), centro=(0, 1.2, 1.5), raio=7,
               contra=((0.5, 0.6, 0.6), (0.30, 0.30, 0.12)), nevoa=(cor("#dfe6b4"), 9, 18, 0.45))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {}


def colossais(larg, alt):
    """No alto da serra, vistos de baixo: os maiores de todos contra o céu, com as chapadas lá atrás."""
    c = Cena()

    def altura(x, z):
        return 0.5 * suave(3.8, 0.5, np.hypot(x * 0.8, z - 1.2)) + 0.22 * nuvem(x * 0.9, z * 0.9, 4, 3) - 1.6 * suave(3.6, 5.2, np.hypot(x * 0.8, z - 1))

    def tinta(x, z, y):
        n = nuvem(x * 1.4, z * 1.4, 6, 3)
        base = mistura(np.broadcast_to(cor("#9a6a48"), (*x.shape, 3)), cor("#c79a66"), suave(0.35, 0.65, n))
        return mistura(base, cor("#8a9a45"), suave(0.60, 0.68, nuvem(x * 1.2 + 9, z * 1.2, 16, 3)) * 0.85) * (0.86 + 0.28 * nuvem(x * 5, z * 5, 9, 2))[..., None]
    chao(c, (-6, 6), (-3.4, 5), altura, tinta)
    for x, y, z, raios, k in ((-2.15, 0.7, 3.5, (1.9, 1.25, 1.1), 31), (0.3, 0.9, 3.6, (1.5, 1.25, 1.0), 35), (2.75, 0.7, 3.4, (1.7, 1.25, 1.1), 38)):
        pedra(c, x, y, z, raios, "#a2714c", k, faixas=0.08)                                     # o degrau de cima
    c.galeto("glacibala", -2.0, 1.9, 3.1, giro=20, clipe="cantar", t=0.3)
    c.galeto("cocorak", 0.35, 2.1, 3.3, giro=-6, clipe="exibir", t=0.12)
    c.galeto("orcarrasco", 2.6, 1.9, 3.0, giro=-24, clipe="exibir", t=0.3)
    c.galeto("frankoco", -2.45, 0.42, 0.3, giro=12, clipe="cantar", t=0.3)
    c.galeto("alectarion", 0.0, 0.45, -0.2, giro=4, clipe="briga", t=0.3)
    c.galeto("cocorrego", 2.4, 0.42, 0.1, giro=-14, clipe="briga", t=0.3)
    pedra(c, -3.9, 0.1, 1.6, (0.9, 0.7, 0.7), "#a2714c", 3, faixas=0.08)
    pedra(c, 4.0, 0.0, 1.8, (0.9, 0.9, 0.7), "#a2714c", 8, faixas=0.08)
    pedra(c, -0.9, 0.2, -1.9, (0.34, 0.24, 0.3), "#b08258", 6, lado=0.1)
    pedra(c, 3.0, 0.15, -1.6, (0.4, 0.28, 0.3), "#a67850", 9, lado=0.1)
    r = np.random.default_rng(5)
    seco, agv = mato(CAPIM, {"a": "#e0bf5a", "b": "#a98a3c"}), mato(AGAVE, {"a": "#a9b86a", "b": "#64824a"})
    canteiro(c, r, 26, (-3.6, 3.6), (-2.6, 1), altura, (seco, seco, agv), (0.4, 0.7), ((0, 1.5, 1.6), (-2.25, -0.4, 1.9), (2.25, -0.4, 1.7)))
    mandacaru(c, -3.55, 0.6, 3.0, 2.3, ((0.8, 90, 0.3, 0.9), (1.1, -90, 0.3, 0.8)), 3, flor="#e8455a")
    cam = Camera((0, 1.2, -8.9), (0, 2.3, 0), 36, larg, alt)
    ceu = Ceu([(-6, "#ffb36a"), (3, "#ffc67c"), (9, "#ffdf9c"), (14, "#cfe0b8"), (20, "#74bfb8"), (32, "#2f7f92")],
              nuvens=((9, 4, 0.08, 0.50, "#fff3d8", "#f2a06a", 15), (18, 5, 0.08, 0.50, "#fffdf2", "#f0c79a", 28)),
              serras=((7.0, 3.6, 0.09, "#d9a077", "#eabb8a", 6, 1), (4.2, 3.2, 0.12, "#b5745a", "#d49a6a", 14, 1), (0.6, 2.4, 0.15, "#7d6a44", "#a08a50", 23)))
    luz = dict(sol=(-0.6, 0.5, -0.75), cor_sol=(1.04, 0.84, 0.58), ceu=(0.50, 0.50, 0.50), chao=(0.46, 0.34, 0.24), centro=(0, 1.6, 1), raio=7, frente=0.08,
               contra=((0.7, 0.4, 0.6), (0.45, 0.28, 0.12)))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {}


def galiformes(larg, alt):
    """O terreiro de casa: a cerca de varas, a casa de taipa e milho pelo chão, com o sol nascendo."""
    c = Cena()

    def altura(x, z):
        return 0.10 * nuvem(x * 0.8, z * 0.8, 4, 2)

    def tinta(x, z, y):
        n = nuvem(x * 1.2, z * 1.2, 6, 3)
        base = mistura(np.broadcast_to(cor("#c98a50"), (*x.shape, 3)), cor("#e3b376"), suave(0.35, 0.65, n))
        return mistura(base, cor("#8fa045"), suave(2.4, 3.4, z + n * 2 - 1) * 0.9) * (0.88 + 0.24 * nuvem(x * 5, z * 5, 9, 2))[..., None]
    chao(c, (-6, 6), (-3.4, 8), altura, tinta)
    c.galeto("cocorvolt", 0.3, 0.06, 1.3, giro=-6, clipe="cantar", t=0.3, tamanho=0.98)
    c.galeto("cocorion", -2.8, 0.06, 0.0, giro=20, clipe="briga", t=0.3, tamanho=1.08)
    c.galeto("alvorante", -1.45, 0.06, 0.7, giro=12, clipe="cantar", t=0.3)
    c.galeto("faiscoco", 2.95, 0.06, 0.0, giro=-24, clipe="cantar", t=0.3, tamanho=1.15)
    c.galeto("garnaparte", -0.1, 0.06, -1.3, giro=6, clipe="exibir", t=0.3, tamanho=1.05)
    c.galeto("esporacus", 1.7, 0.06, -0.3, giro=-14, clipe="exibir", t=0.3)
    # a cerca de varas
    r = np.random.default_rng(4)
    for x in np.arange(-5.2, 5.4, 0.29):
        h = 1.25 + r.uniform(-0.16, 0.16)
        pilar(c, (x, 0, 2.1), 0.17, h, tex_madeira(3, 15, ("#a87c50", "#94683f", "#b58a5c")[r.integers(3)], r.integers(99)), (0, 0, r.uniform(-4, 4)), topo="#d9b27c")
    for y in (0.42, 0.98):
        c.caixa((0, y, 2.0), (11, 0.10, 0.08), cor("#7d5735"), graos=10, sorte=r)
    # a casa: taipa caiada, porta verde, telha de barro
    hx, hz = 3.0, 5.6
    c.caixa((hx, 1.1, hz), (3.6, 2.2, 2.2), cor("#f2e3c2"), graos=8, forca=0.06, sorte=r)
    c.caixa((hx, 0.16, hz - 1.13), (3.6, 0.32, 0.05), cor("#b5543a"), graos=8, sorte=r)
    c.caixa((hx - 0.75, 0.85, hz - 1.13), (0.75, 1.6, 0.06), cor("#4d7a3c"), graos=8, sorte=r)
    c.caixa((hx + 0.75, 1.25, hz - 1.13), (0.7, 0.7, 0.06), cor("#4d7a3c"), graos=8, sorte=r)
    for k in range(9):
        for lado in (-1,):
            c.caixa((hx, 2.18 + k * 0.13, hz - 1.35 + k * 0.17), (4.1, 0.14, 0.26), cor("#c25b38" if k % 2 else "#a94a2e"), graos=8, forca=0.2, sorte=r)
    # um pé de umbu do outro lado
    tronco(c, ((-3.5, 0, 4.6), (-3.4, 1.0, 4.6), (-3.0, 1.9, 4.6)), 0.5, 0.3, "#7a5a3c", 2)
    tronco(c, ((-3.4, 1.0, 4.6), (-4.1, 1.9, 4.6)), 0.34, 0.24, "#7a5a3c", 3)
    copa(c, -3.5, 2.5, 4.7, (1.9, 0.85, 1.2), "#6a9a3c", 6, pontos="#d9d15a")
    # milho no chão, um pote de barro
    for _ in range(46):
        x, z = r.normal(0.1, 1.2), r.normal(-1.95, 0.25)
        c.caixa((x, float(altura(*pilha(x, z))) + 0.03, z), (0.075, 0.06, 0.065), cor(("#f6c945", "#eab02e", "#ffdc72")[r.integers(3)]), (0, r.uniform(0, 90), 0))
    for y, l in ((0.09, 0.34), (0.22, 0.5), (0.36, 0.56), (0.5, 0.46), (0.6, 0.3), (0.67, 0.38)):
        c.caixa((3.75, y, 1.1), (l, 0.15, l), cor("#b5643a"), graos=12, sorte=r)
    verde = mato(CAPIM, {"a": "#b9bf4f", "b": "#7f9440"})
    canteiro(c, r, 34, (-4.4, 4.4), (1.4, 4), altura, (verde,), (0.35, 0.6))
    canteiro(c, r, 10, (-3, -2), (-2.4, 0.6), altura, (verde,), (0.3, 0.45))
    cam = Camera((0, 1.62, -8.4), (0, 1.42, 0), 32.5, larg, alt)
    ceu = Ceu([(-2, "#ffb35c"), (4, "#ffc873"), (8, "#ffe1a0"), (13, "#cfe0b8"), (22, "#6bb6ae")],
              disco=(-1.5, 7.2, 2.5, "#fff3c4", "#ffae4a", 4, False),
              nuvens=((8, 3, 0.11, 0.46, "#fff2d0", "#f29a5c", 19), (14, 4, 0.12, 0.50, "#fffbe8", "#e9c08c", 33)),
              serras=((3.2, 1.4, 0.11, "#c98a5e", "#dba56e", 8), (2.2, 1.0, 0.16, "#8f8a4c", "#a9a55a", 13)))
    luz = dict(sol=(0.62, 0.62, -0.62), cor_sol=(1.02, 0.82, 0.55), ceu=(0.50, 0.50, 0.48), chao=(0.44, 0.34, 0.24), centro=(0, 1.2, 1.5), raio=7,
               contra=((-0.4, 0.5, 0.7), (0.55, 0.36, 0.14)), nevoa=(cor("#ffd58c"), 11, 20, 0.35),
               lampioes=((2.4, 0.75, -0.9, (0.9, 0.5, 0.15), 0.5),))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {}


def couracados(larg, alt):
    """No lajedo: pedras redondas do tamanho de casa, xique-xique e o sol da tarde."""
    c = Cena()

    def altura(x, z):
        return 0.45 * suave(0.2, 0.9, z + 0.25 * np.sin(x * 1.1)) + 0.14 * nuvem(x * 0.6, z * 0.6, 4, 2)

    def tinta(x, z, y):
        n = nuvem(x * 0.9, z * 1.4, 6, 4)
        base = mistura(np.broadcast_to(cor("#a98f74"), (*x.shape, 3)), cor("#d3b793"), suave(0.35, 0.65, n))
        return mistura(base, cor("#c9743c"), suave(0.60, 0.66, nuvem(x * 1.6 + 9, z * 1.6, 16, 3)) * 0.5) * (0.86 + 0.28 * nuvem(x * 5, z * 5, 9, 2))[..., None]
    chao(c, (-7.5, 7.5), (-3.2, 8), altura, tinta)
    c.galeto("quartzalo", -1.72, 0.5, 1.1, giro=14, clipe="cantar", t=0.3, tamanho=1.12)
    c.galeto("carangoco", 1.78, 0.5, 1.1, giro=-12, clipe="exibir", t=0.3, tamanho=1.12)
    c.galeto("taturico", -2.4, 0.08, -0.5, giro=20, clipe="exibir", t=0.3, tamanho=1.05)
    c.galeto("espinhoco", 2.45, 0.08, -0.5, giro=-22, clipe="cantar", t=0.3, tamanho=1.05)
    c.galeto("salambrasa", 0.05, 0.08, -0.7, giro=-4, clipe="exibir", t=0.3, tamanho=1.12)
    c.galeto("kintsugema", 0.98, 0.5, 1.5, giro=-8, clipe="exibir", t=0.3, tamanho=1.08)
    c.galeto("cisnevao", -0.92, 0.5, 2.0, giro=10, clipe="briga", t=0.3, tamanho=0.96)
    c.galeto("alectarion", 0.08, 0.22, 2.4, giro=-4, clipe="briga", t=0.3, tamanho=0.94)
    c.galeto("vesperon", 3.1, 0.55, 2.1, giro=-18, clipe="briga", t=0.3, tamanho=0.96)
    c.galeto("tartugalo", -1.16, 0.05, -1.3, giro=16, clipe="cantar", t=0.3, tamanho=0.95)
    pedra(c, -4.7, 1.2, 4.4, (1.7, 1.6, 1.5), "#c09a80", 3, lado=0.15, rugas=0.05)
    pedra(c, 4.5, 1.05, 4.6, (1.75, 1.35, 1.5), "#b8937a", 9, lado=0.15, rugas=0.05)
    pedra(c, 3.8, 2.75, 4.7, (0.95, 0.62, 0.9), "#caa58a", 12, lado=0.14, rugas=0.05)
    pedra(c, 0.15, 0.7, 7.5, (1.3, 0.85, 1.0), "#c4a088", 17, lado=0.15, rugas=0.05)
    for k, (x, z, h) in enumerate(((-3.95, 1.7, 1.0), (-3.6, 1.9, 1.4), (-3.3, 1.6, 0.8), (3.75, 1.5, 0.9), (4.05, 1.8, 1.35), (4.4, 1.5, 1.05))):
        pilar(c, (x, 0.4, z), 0.24, h, tex_cacto(0.24, h, "#6d8a48", k), (0, 0, (k % 3 - 1) * -9), topo="#a9bf6a")
        if k % 2:
            c.caixa((x + (k % 3 - 1) * h * 0.16, 0.44 + h, z), (0.14, 0.12, 0.14), cor("#e8455a"))
    r = np.random.default_rng(5)
    seco, agv = mato(CAPIM, {"a": "#d9b95a", "b": "#9a8a3c"}), mato(AGAVE, {"a": "#b9c47a", "b": "#6f8a50"})
    canteiro(c, r, 30, (-5, 5), (-2, 4), altura, (seco, agv, seco), (0.35, 0.6),
             ((-1.2, 1.1, 0.9), (1.2, 1.1, 0.9), (-2.35, -0.5, 1.1), (2.5, -0.5, 1), (0, -0.7, 1.1)))
    cam = Camera((0, 1.7, -9.0), (0, 1.3, 0), 21.5, larg, alt)
    ceu = Ceu([(-3, "#fbe3a8"), (2, "#f8e6b4"), (4.5, "#b9e0cc"), (8, "#62bcbc"), (13, "#2f8a9e")],
              nuvens=((4.2, 1.7, 0.16, 0.54, "#fffdf2", "#e3c59a", 11), (8, 1.8, 0.15, 0.5, "#ffffff", "#a8d6cc", 24)),
              serras=((2.0, 1.6, 0.11, "#a3a878", "#bdbd86", 9), (1.0, 1.0, 0.15, "#7f8f52", "#9fa862", 6)))
    luz = dict(sol=(-0.55, 0.85, -0.5), cor_sol=(1.05, 0.90, 0.64), ceu=(0.50, 0.53, 0.52), chao=(0.46, 0.38, 0.28), centro=(0, 1.0, 1.5), raio=7.5,
               contra=((0.6, 0.5, 0.6), (0.35, 0.25, 0.12)), nevoa=(cor("#f8e2b0"), 13, 24, 0.3))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {}


def aligeros(larg, alt):
    """No alto, no fim da tarde: a turma que voa entre nuvens acesas, com o sertão e o rio lá embaixo."""
    c = Cena()
    c.galeto("sirenoco", 0.05, 0.15, 1.4, giro=-14, clipe="exibir", t=0.3, tamanho=1.12, tomba=(0, 4))
    c.galeto("mariposoco", -2.05, 1.35, 0.4, giro=16, clipe="exibir", t=0.3, tamanho=1.1, tomba=(0, -6))
    c.galeto("libeloco", 2.25, 1.45, 0.3, giro=-22, clipe="exibir", t=0.3, tamanho=1.22, tomba=(0, 8))
    c.galeto("vagalo", -1.5, -0.62, -0.7, giro=18, clipe="exibir", t=0.3, tamanho=1.05, tomba=(0, -5))
    c.galeto("morcegalo", 1.75, -0.55, -0.6, giro=-16, clipe="exibir", t=0.3, tamanho=1.12, tomba=(0, 5))
    for k, (x, y, z, r_) in enumerate(((-3.7, -0.9, 2.2, (1.7, 0.5, 1.0)), (3.9, -0.9, 2.6, (1.8, 0.55, 1.0)), (0.2, -1.25, 1.4, (1.7, 0.42, 0.9)),
                                      (-4.2, 2.9, 5.0, (1.6, 0.42, 0.9)), (4.8, 3.5, 6.0, (1.7, 0.45, 0.9)), (-2.2, -1.55, -0.9, (1.3, 0.34, 0.8)),
                                      (2.5, -1.5, -0.8, (1.35, 0.36, 0.8)))):
        nuvem_fofa(c, x, y, z, r_, "#ffeedd", 30 + k, 0.15)
    cam = Camera((0, 1.0, -9.2), (0, 1.12, 0), 31, larg, alt)
    azul = Ceu([(-16, "#e89a56"), (-3, "#ffbd6a"), (1, "#ffd27c"), (5, "#ffb765"), (10, "#f0865a"), (16, "#c85a5c"), (24, "#7a3f5c"), (32, "#4a2a4e")],
               disco=(3.5, 1.6, 2.6, "#fff4c0", "#ffc95a", 5, False),
               nuvens=((6, 2.6, 0.09, 0.50, "#ffe6a4", "#d8604e", 15), (12, 3.4, 0.08, 0.50, "#ffc27a", "#a8485a", 28)), degraus=34)

    def ceu(raios):
        """Abaixo do horizonte, a terra vista de cima: roçado, caatinga e o rio espelhando o sol."""
        im = azul(raios)
        y = raios[..., 1]
        baixo = y < -0.004
        t = 30 / np.maximum(-y, 0.004)
        x, z = raios[..., 0] * t, raios[..., 2] * t
        n = nuvem(x * 0.045, z * 0.03, 51, 5)
        terra = degrade(np.floor(n * 9) / 9, [(0.25, "#5a3a3a"), (0.42, "#7a4a34"), (0.52, "#a8683c"), (0.62, "#6d6a34"), (0.8, "#8a8240")])
        meio = 30 * np.sin(z * 0.030 + 2.4) + 14 * np.sin(z * 0.075) - 4 + z * 0.05
        larg_rio = 4.5 + z * 0.012
        rio = np.abs(x - meio) < larg_rio
        terra = np.where(rio[..., None], mistura(np.broadcast_to(cor("#ffcf7a"), im.shape), cor("#fff0b8"), suave(0.5, 0.7, nuvem(x * 0.1, z * 0.03, 52, 2))), terra)
        longe = suave(120, 1500, t)
        return np.where(baixo[..., None], mistura(terra, cor("#ffbd6a"), longe), im)
    luz = dict(sol=(-0.35, 0.65, -0.75), cor_sol=(0.92, 0.70, 0.52), ceu=(0.58, 0.46, 0.50), chao=(0.50, 0.34, 0.26), centro=(0, 1.2, 1), raio=6.5,
               contra=((0.35, 0.25, 0.9), (1.15, 0.72, 0.28)), brilho=1.0,
               lampioes=((-1.75, -0.25, -1.2, (0.5, 0.5, 0.15), 0.5),))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {}


RUPESTRE = r"""
..................
...rr.......r.....
..rrrr.....rrr....
...rrr....r.r.r...
r..rrrrr....r.....
rr.rrrrrr..r.r....
.rrrrrrr...r.r....
..rrrrr...........
...r.r.......rr...
...r.r......rrrr..
..rr.rr...r.rrr...
...........rrrrr..
.r..r..r....rrr...
.rr.rr.rr...r.r...
.r..r..r...rr.rr..
..................
"""


def arcanos(larg, alt):
    """Debaixo da lua cheia, entre pedras antigas pintadas: quem mexe com mistério acende a noite."""
    c = Cena()
    quem = ((-2.6, 1.0, 1.1), (-0.65, 1.7, 0.8), (1.0, 1.4, 0.8), (-1.5, -0.8, 0.7), (2.7, 0.0, 0.8), (0.1, -1.0, 0.8), (1.6, -0.9, 0.8))

    def altura(x, z):
        return 0.16 * nuvem(x * 0.8, z * 0.8, 4, 2) + 0.3 * suave(2, 5, z)

    def tinta(x, z, y):
        n = nuvem(x * 1.2, z * 1.2, 6, 3)
        base = mistura(np.broadcast_to(cor("#6f6a58"), (*x.shape, 3)), cor("#9a8f74"), suave(0.35, 0.65, n))
        return mistura(base, cor("#5f7a48"), suave(0.50, 0.60, nuvem(x * 1.1 + 9, z * 1.1, 16, 3))) * (0.86 + 0.28 * nuvem(x * 5, z * 5, 9, 2))[..., None]
    chao(c, (-6, 6), (-3.4, 7), altura, tinta)
    c.galeto("cabacoco", -2.6, 0.1, 0.9, giro=14, clipe="cantar", t=0.3)
    c.galeto("medusiria", -1.75, 1.75, 3.0, giro=14, clipe="exibir", t=0.3, tamanho=0.95)                        # paira acima do telhado, do lado da lua
    c.galeto("alvorante", -0.65, 0.1, 1.7, giro=8, clipe="exibir", t=0.3)
    c.galeto("renacoco", 1.0, 0.1, 1.4, giro=-10, clipe="exibir", t=0.3)
    pedra(c, 0.12, 0.5, 3.3, (0.95, 1.0, 0.7), "#7d7464", 21, lado=0.15, rugas=0.05)
    c.galeto("corveu", 0.12, 1.5, 3.2, giro=4, clipe="exibir", t=0.3, tamanho=1.08)                             # no alto da pedra, contra a lua
    c.galeto("pirococo", 2.75, 0.1, 0.0, giro=-16, clipe="exibir", t=0.3, tamanho=1.02)
    c.galeto("quartzalo", -1.5, 0.08, -0.9, giro=12, clipe="cantar", t=0.3, tamanho=1.0)
    c.galeto("kintsugema", 0.0, 0.08, -1.0, giro=4, clipe="exibir", t=0.3)
    c.galeto("karakanto", 1.55, 0.08, -0.9, giro=-24, clipe="cantar", t=0.3)
    pedra(c, 2.05, 0.45, 3.2, (0.95, 0.95, 0.7), "#7d7464", 27, lado=0.15, rugas=0.05)
    c.galeto("vesperon", 2.05, 1.4, 3.1, giro=-10, clipe="exibir", t=0.3, tamanho=1.05)                         # um degrau abaixo dele, na sombra das pedras
    desenho = mato(RUPESTRE, {"r": "#c9553a"})
    r = np.random.default_rng(8)
    for x, z, l, h, g, risco in ((-3.75, 2.6, 1.3, 3.3, 12, True), (3.55, 2.6, 1.35, 3.6, -10, True), (1.9, 4.6, 0.9, 2.3, -4, True), (-1.9, 5.0, 0.9, 2.0, 6, False), (-0.2, 5.4, 0.8, 1.6, 2, False)):
        w, hh = round(l * 16), round(h * 16)
        t = cor("#8a7f70") * (0.86 + 0.28 * nuvem(*np.meshgrid(np.arange(w) * 0.2 + x * 3, np.arange(hh) * 0.16), 3, 3) + (r.random((hh, w)) - 0.5) * 0.12)[..., None]
        if risco:
            a, b = desenho.shape[:2]
            y0, x0 = round(hh * 0.24), max(0, (w - b) // 2)
            p = desenho[:, :min(b, w - x0)]
            alvo = t[y0:y0 + a, x0:x0 + p.shape[1]]
            t[y0:y0 + a, x0:x0 + p.shape[1]] = np.where(p[..., 3:] > 0, p[..., :3] * 1.1, alvo)
        t = np.dstack([t.clip(0, 1), np.ones((hh, w))]).astype(np.float32)
        pilar(c, (x, 0.0, z), l, h, t, (0, g, 0), topo="#a99d8a")
    verde, flor = mato(CAPIM, {"a": "#7fa05a", "b": "#4c7348"}), mato(FLORZINHA, {"a": "#7fa05a", "b": "#4c7348", "f": "#f7ead0", "m": "#f3c14b"})
    canteiro(c, r, 46, (-4.4, 4.4), (-2.2, 3.4), altura, (verde, verde, flor), (0.3, 0.5), quem)
    mandacaru(c, 4.15, 0.2, 4.0, 2.7, ((1.0, 90, 0.3, 1.0), (1.3, -90, 0.3, 0.9)), 3, flor="#f7e9d0", verde="#4f7350")
    cam = Camera((0, 1.6, -8.9), (0, 1.75, 0), 36, larg, alt)
    ceu = Ceu([(-2, "#3f5a54"), (4, "#33504f"), (10, "#23403f"), (20, "#182c33"), (30, "#0e1822")],
              disco=(-0.4, 14.2, 4.6, "#fff0c2", "#c9b67a", 5, True), estrelas=0.34,
              nuvens=((5.4, 1.7, 0.12, 0.50, "#8fa48a", "#3b5753", 9), (20.5, 2.2, 0.10, 0.48, "#7f9484", "#2c4547", 22)),
              serras=((3.0, 1.5, 0.12, "#24403c", "#2f4d44", 8), (2.0, 1.0, 0.17, "#182e2c", "#223c35", 13)))
    luz = dict(sol=(-0.5, 0.75, -0.65), cor_sol=(0.60, 0.64, 0.58), ceu=(0.38, 0.46, 0.46), chao=(0.28, 0.24, 0.20), centro=(0, 1.2, 1.5), raio=7,
               contra=((0.0, 0.7, 0.8), (0.95, 0.88, 0.62)), brilho=1.15, nevoa=(cor("#3f5a54"), 10, 18, 0.4),
               lampioes=((-2.5, 0.9, 0.0, (1.0, 0.68, 0.22), 0.8), (-0.5, 0.9, 0.0, (1.0, 0.68, 0.22), 0.8), (2.4, 1.1, -1.5, (1.25, 0.55, 0.22), 0.9),
                         (0.9, 0.2, -1.8, (0.9, 0.5, 0.25), 0.9)))
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {"viveza": 1.18}


def zoomorfos(larg, alt):
    """A turma maior, toda junta debaixo do cajueiro : quem voa em cima, quem anda embaixo."""
    c = Cena()

    def altura(x, z):
        m = 0.2 + 0.12 * nuvem(x * 0.8, z * 0.8, 4, 2)
        return m + 0.42 * suave(0.6, 1.2, z + 0.2 * np.sin(x * 0.8 + 1))

    def tinta(x, z, y):
        terra, relva = cor("#b98350"), cor("#7fa03f")
        t = suave(0.36, 0.52, nuvem(x * 1.1 + 5, z * 1.1, 6, 3) + suave(0.1, 0.35, y) * 0.12)
        return mistura(np.broadcast_to(terra, (*x.shape, 3)), relva, np.floor(t * 4) / 4) * (0.85 + 0.3 * nuvem(x * 4, z * 4, 9, 2))[..., None]
    chao(c, (-6, 6), (-3.6, 7), altura, tinta)
    # o cajueiro: tronco grosso atrás e um galho deitado, que serve de poleiro
    tronco(c, ((-3.3, 0.3, 2.9), (-3.0, 1.4, 2.8), (-2.5, 2.5, 2.5), (-1.7, 3.15, 2.2), (-0.4, 3.35, 2.0), (1.0, 3.45, 2.0), (2.2, 3.75, 2.1)), 0.8, 0.26, "#8a6a4a", 2)
    tronco(c, ((-2.8, 1.9, 2.7), (-3.9, 3.2, 2.7)), 0.45, 0.3, "#8a6a4a", 7)
    copa(c, -3.7, 4.3, 2.9, (2.0, 0.95, 1.4), "#5f9438", 4)
    copa(c, -0.9, 4.75, 2.9, (2.1, 0.75, 1.3), "#6da040", 5)
    copa(c, 2.3, 4.85, 2.7, (2.0, 0.8, 1.3), "#5a8e36", 9)
    copa(c, 2.75, 3.75, 2.0, (0.75, 0.45, 0.6), "#76a83f", 12, lado=0.16)
    copa(c, -4.2, 3.5, 2.5, (0.9, 0.5, 0.7), "#76a83f", 14, lado=0.16)
    # os cajus: a castanha pendurada embaixo da fruta
    for x, y, z in ((-2.9, 3.62, 1.7), (-3.6, 3.3, 1.7), (0.15, 3.95, 1.5), (1.75, 4.0, 1.5), (3.1, 3.3, 1.5), (-1.7, 3.98, 1.5), (2.6, 3.95, 1.4)):
        c.caixa((x, y + 0.14, z), (0.03, 0.16, 0.03), cor("#6b8a35"))
        c.caixa((x, y, z), (0.19, 0.24, 0.19), cor("#f0672c"), graos=16)
        c.caixa((x, y - 0.15, z), (0.1, 0.09, 0.1), cor("#6d6a50"))
    c.galeto("vagalo", -0.75, 3.5, 1.95, giro=10, clipe="cantar", t=0.3, tamanho=0.86)
    c.galeto("morcegalo", 0.95, 3.52, 1.8, giro=8, clipe="cantar", t=0.3, tamanho=0.98, tomba=(0, 180))
    c.galeto("mariposoco", -2.05, 1.95, 1.3, giro=16, clipe="exibir", t=0.3, tamanho=0.92, tomba=(0, -5))
    c.galeto("libeloco", 2.55, 1.75, 1.0, giro=-24, clipe="exibir", t=0.3, tamanho=1.0, tomba=(0, 6))
    c.galeto("castoroco", -0.95, 0.66, 1.4, giro=8, clipe="cantar", t=0.3, tamanho=1.08)
    c.galeto("karakanto", 0.42, 0.66, 2.0, giro=-26, clipe="cantar", t=0.3, tamanho=1.05)
    c.galeto("carangoco", 1.75, 0.66, 1.3, giro=-12, clipe="exibir", t=0.3, tamanho=0.98)
    c.galeto("taturico", -2.15, 0.26, -0.35, giro=20, clipe="exibir", t=0.3, tamanho=0.98)
    c.galeto("salambrasa", 2.2, 0.26, -0.4, giro=-20, clipe="exibir", t=0.3, tamanho=1.05)
    c.galeto("axococo", 0.1, 0.18, -1.0, giro=-6, clipe="cantar", t=0.3, tamanho=1.02)
    r = np.random.default_rng(6)
    verde, flor = mato(CAPIM, {"a": "#a9c24c", "b": "#628f35"}), mato(FLORZINHA, {"a": "#9cb84a", "b": "#628f35", "f": "#f7ead0", "m": "#e8a03a"})
    canteiro(c, r, 60, (-4.6, 4.6), (-1.6, 4), altura, (verde, verde, flor, mato(SAMAMBAIA, {"a": "#9ccc52", "b": "#558f3a"})), (0.32, 0.58),
             ((-0.95, 1.4, 1), (0.42, 2.0, 0.8), (1.75, 1.3, 1), (-2.15, -0.35, 1.1), (2.2, -0.4, 1.1), (0.1, -1, 0.75)))
    mandacaru(c, 4.2, 0.6, 3.6, 2.6, ((0.9, 90, 0.3, 1.0), (1.2, -90, 0.3, 0.9)), 3, flor="#e8455a")
    pedra(c, 3.7, 0.2, 0.9, (0.6, 0.42, 0.5), "#a08a6c", 8, lado=0.12, musgo="#7f9a45")
    pedra(c, -3.6, 0.0, -1.4, (0.45, 0.3, 0.4), "#a08a6c", 5, lado=0.12, musgo="#7f9a45")
    cam = Camera((0, 2.3, -9.6), (0, 2.02, 0), 31, larg, alt)
    ceu = Ceu([(-3, "#fbe6a6"), (4, "#f6e8b4"), (9, "#cfe4bc"), (16, "#86c9b8"), (28, "#459aa4")],
              nuvens=((7.5, 3.4, 0.10, 0.52, "#fffdf0", "#dccb9a", 11), (15, 4, 0.10, 0.48, "#ffffff", "#a8d6c0", 24)),
              serras=((2.2, 1.6, 0.11, "#8fae84", "#adc28c", 6), (0.9, 1.0, 0.17, "#6d9560", "#8fae68", 13)))
    luz = dict(sol=(0.5, 0.8, -0.62), cor_sol=(1.0, 0.88, 0.62), ceu=(0.52, 0.57, 0.52), chao=(0.42, 0.38, 0.26), centro=(0, 2.2, 1.2), raio=7,
               contra=((-0.5, 0.5, 0.7), (0.38, 0.30, 0.12)), nevoa=(cor("#eee7b4"), 12, 20, 0.4), brilho=0.95)
    im, g, P = iluminar(c, cam, luz, ceu(cam.raios()))
    return im, g, {"tintas": 96}


ALAS = {  # ala: (blocos de largura, blocos de altura, cena)
    "arcanos": (4, 3, arcanos), "hidromorfos": (4, 3, hidromorfos), "colossais": (4, 3, colossais), "fitomorfos": (3, 2, fitomorfos),
    "galiformes": (3, 2, galiformes), "couracados": (4, 2, couracados), "zoomorfos": (4, 3, zoomorfos), "aligeros": (4, 3, aligeros),
}


def quadro(nome):
    bl, ba, cena = ALAS[nome]
    larg, alt = bl * PIXELS, ba * PIXELS
    im, g, jeito = cena(larg * VEZES, alt * VEZES)
    return moldura(pintar(im, g, larg, alt, **jeito))


def fazer(nome):
    im = quadro(nome)
    SAIDA.mkdir(parents=True, exist_ok=True)
    DADOS.mkdir(parents=True, exist_ok=True)
    im.save(SAIDA / f"ala_{nome}.png", optimize=True)
    # no Galetário ele aparece menor: suavizar ao reduzir (na parede, a textura vem do atlas e fica nítida)
    (SAIDA / f"ala_{nome}.png.mcmeta").write_text(json.dumps({"texture": {"blur": True}}) + "\n", encoding="utf-8")
    bl, ba, _ = ALAS[nome]
    (DADOS / f"ala_{nome}.json").write_text(json.dumps({"asset_id": f"galetocraft:ala_{nome}", "width": bl, "height": ba,
            "title": {"translate": f"galetocraft.alas.pintura.{nome}", "color": "yellow"},
            "author": {"translate": "galetocraft.alas.autor", "color": "gray"}}, indent=2) + "\n", encoding="utf-8")
    return nome, im


if __name__ == "__main__":
    args = sys.argv[1:]
    pasta = None
    if "--ampliado" in args:
        k = args.index("--ampliado")
        pasta = Path(args[k + 1])
        args = args[:k] + args[k + 2:]
        pasta.mkdir(parents=True, exist_ok=True)
    with Pool(4) as p:
        for nome, im in p.imap_unordered(fazer, args or list(ALAS)):
            if pasta:
                im.resize((im.width * 4, im.height * 4), Image.NEAREST).save(pasta / f"quadro_{nome}.png")
            print("quadro", nome, im.size)
