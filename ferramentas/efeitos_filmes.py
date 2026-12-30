"""Os filmes de cubinhos dos golpes: volumes que mudam de forma quadro a quadro, em vez de um modelo parado que cresce e encolhe.
A chama lambe, esfria, vira fumaça e se desfaz; o gelo brota, segura e estilhaça; a onda sobe, enrola e quebra. Cada elemento tem a sua
batida, coluna, bola, onda, aura e corte.

Eixos: y para cima. A batida, a bola e o corte apontam para +y (para onde o golpe vai); o "alto" de quem voa deitado é -x.
Tons: 1 a 5 na paleta do golpe (do escuro ao brilho), 6 e 7 = tons 3 e 4 transparentes; 8 a 12 na segunda paleta do elemento
(a fumaça do fogo, a espuma da água, a terra da planta), 13 e 14 = tons 3 e 4 dela, transparentes.

Quem usa: ferramentas/efeitos_golpes.py, que grava os usados em galetocraft_dados/efeitos_modelos.bin. Ver sem abrir o jogo:
    python3 efeitos_filmes.py saida.png fogo_batida agua_onda ...
"""
import functools
import math
import sys

import numpy as np

PI2 = 2 * math.pi


class Quadro:
    """Um instante do filme: os tons de cada cubinho e quantos cabem no tamanho inteiro."""
    def __init__(s, t, n, chao=False): s.t, s.n, s.chao = t.astype(np.uint8), n, chao


class Grade:
    """O espaço vazio, com o zero no meio do chão (y = 0 embaixo) ou no centro."""
    def __init__(s, nx, ny, nz, chao=False):
        s.d = (nx, ny, nz); s.n = max(s.d); s.chao = chao
        s.x, s.y, s.z = np.mgrid[0:nx, 0:ny, 0:nz].astype(np.float32) + 0.5
        s.x -= nx / 2; s.z -= nz / 2
        if not chao: s.y -= ny / 2
        s.r = np.hypot(s.x, s.z); s.a = np.arctan2(s.z, s.x)
        s.q = np.sqrt(s.x ** 2 + s.y ** 2 + s.z ** 2)

    def vazio(s, v=0.0): return np.full(s.d, v, np.float32)
    def pronto(s, t): return Quadro(t, s.n, s.chao)


# ------------------------------------------------------------------ ferramentas
_REDE = {}
def _rede(semente):
    if semente not in _REDE: _REDE[semente] = np.random.default_rng(1000 + semente).random((16, 16, 16)).astype(np.float32)
    return _REDE[semente]


def ruido(x, y, z, semente=0):
    """Ruído macio de 0 a 1, que se repete a cada 16 unidades."""
    L = _rede(semente); c = [np.floor(v).astype(int) for v in np.broadcast_arrays(x, y, z)]; f = [np.asarray(v - k, np.float32) for v, k in zip((x, y, z), c)]; f = [k * k * (3 - 2 * k) for k in f]
    (i, j, k), (u, v, w) = c, f; m = lambda a, b, e: L[(i + a) & 15, (j + b) & 15, (k + e) & 15]
    a = (m(0, 0, 0) * (1 - u) + m(1, 0, 0) * u) * (1 - v) + (m(0, 1, 0) * (1 - u) + m(1, 1, 0) * u) * v
    b = (m(0, 0, 1) * (1 - u) + m(1, 0, 1) * u) * (1 - v) + (m(0, 1, 1) * (1 - u) + m(1, 1, 1) * u) * v
    return a * (1 - w) + b * w


def nuvem(g, f, dy=0.0, semente=0, dx=0.0, dz=0.0):
    """Duas camadas de ruído: a mancha grande e o miúdo."""
    return 0.66 * ruido(g.x * f + dx, g.y * f + dy, g.z * f + dz, semente) + 0.34 * ruido(g.x * f * 2.3 + 5 + dx, g.y * f * 2.3 + dy * 2, g.z * f * 2.3 + 9 + dz, semente + 1)


def sai(t, p=3): t = min(1, max(0, t)); return 1 - (1 - t) ** p
def entra(t, p=2): return min(1, max(0, t)) ** p
def meio(t): t = min(1, max(0, t)); return t * t * (3 - 2 * t)
def entre(t, a, b): return min(1, max(0, (t - a) / (b - a)))
def pula(t): """Cresce, passa um pouco do ponto e assenta."""; t = min(1, max(0, t)); return 1 - math.exp(-6 * t) * math.cos(9 * t)


def lados(n, semente, sobe=0.0, achata=1.0):
    """n direções bem espalhadas em volta do meio."""
    r = np.random.default_rng(semente); k = np.arange(n) + 0.5; y = 1 - 2 * k / n; a = k * 2.39996 + r.normal(0, 0.25, n); h = np.sqrt(1 - y * y)
    v = np.stack([np.cos(a) * h, y * achata + sobe + r.normal(0, 0.08, n), np.sin(a) * h], 1); return v / np.linalg.norm(v, axis=1, keepdims=True)


def bolas(g, p, r, h, achata=1.0):
    """Junta bolas (centro, raio, calor): devolve a fundura (0 = fora, 1 = no centro) e o calor de cada cubinho."""
    d, c = g.vazio(), g.vazio(-9)
    ox, oy, oz = g.x[0, 0, 0], g.y[0, 0, 0], g.z[0, 0, 0]
    for (x, y, z), R, q in zip(p, r, h):
        if R <= 0.45: continue
        w = tuple(slice(max(0, int(c0 - o - R)), max(0, int(c0 - o + R) + 2)) for c0, o in zip((x, y, z), (ox, oy, oz)))
        if any(k.start >= m or k.stop <= 0 for k, m in zip(w, g.d)): continue
        f = 1 - np.sqrt((g.x[w] - x) ** 2 + ((g.y[w] - y) / achata) ** 2 + (g.z[w] - z) ** 2) / R
        m = f > d[w]; d[w] = np.where(m, f, d[w]); c[w] = np.where(m, q, c[w])
    return d, c


def tubo(g, p, r, h=None):
    """Uma linha grossa por estes pontos: fundura e o quanto do caminho já passou (ou o calor dado)."""
    d, c = g.vazio(), g.vazio(); n = len(p) - 1; r = np.broadcast_to(np.asarray(r, float), (len(p),)); h = np.linspace(0, 1, n + 1) if h is None else h
    for k in range(n):
        a, b = np.asarray(p[k], float), np.asarray(p[k + 1], float); m = max(r[k], r[k + 1], 0.5) + 1; lo, hi = np.minimum(a, b) - m, np.maximum(a, b) + m
        o = (g.x[0, 0, 0], g.y[0, 0, 0], g.z[0, 0, 0]); w = tuple(slice(max(0, int(lo[i] - o[i])), max(0, int(hi[i] - o[i]) + 2)) for i in range(3))
        if any(s.start >= s.stop or s.start >= m_ for s, m_ in zip(w, g.d)): continue
        v = b - a; q = float(v @ v) or 1; t = np.clip(((g.x[w] - a[0]) * v[0] + (g.y[w] - a[1]) * v[1] + (g.z[w] - a[2]) * v[2]) / q, 0, 1)
        f = 1 - np.sqrt((g.x[w] - a[0] - t * v[0]) ** 2 + (g.y[w] - a[1] - t * v[1]) ** 2 + (g.z[w] - a[2] - t * v[2]) ** 2) / np.maximum(0.55, r[k] + (r[k + 1] - r[k]) * t)
        e = f > d[w]; d[w] = np.where(e, f, d[w]); c[w] = np.where(e, h[k] + (h[k + 1] - h[k]) * t, c[w])
    return d, c


def bloco(g, c, l, giro, eixo):
    """Uma pedra: caixa torta girada em volta de um eixo."""
    k = np.asarray(eixo, float); k = k / (np.linalg.norm(k) or 1); co, si = math.cos(-giro), math.sin(-giro); v = (g.x - c[0], g.y - c[1], g.z - c[2]); e = k[0] * v[0] + k[1] * v[1] + k[2] * v[2]
    x = v[0] * co + (k[1] * v[2] - k[2] * v[1]) * si + k[0] * e * (1 - co); y = v[1] * co + (k[2] * v[0] - k[0] * v[2]) * si + k[1] * e * (1 - co); z = v[2] * co + (k[0] * v[1] - k[1] * v[0]) * si + k[2] * e * (1 - co)
    return (abs(x) <= l[0]) & (abs(y) <= l[1]) & (abs(z) <= l[2]) & (abs(x) / l[0] + abs(y) / l[1] + abs(z) / l[2] < 2.5)


def tons(calor, cortes=(0.18, 0.38, 0.58, 0.78)):
    """Do calor ao tom: quanto mais quente, mais claro."""
    return 1 + np.digitize(calor, cortes)


def rala(g, some, f=0.3, dy=0.0, semente=3):
    """Quem fica, enquanto o resto se desfaz em buracos que crescem ({some} de 0 a 1)."""
    if some <= 0: return np.ones(g.d, bool)
    return nuvem(g, f, dy, semente) > 0.18 + 0.68 * some


def raio(p0, p1, dentes, torto, rnd):
    """Um caminho em ziguezague, com dentes maiores no meio."""
    a, b = np.asarray(p0, float), np.asarray(p1, float); p = [a]; v = b - a; c = np.linalg.norm(v) or 1; u = np.cross(v / c, (0.3, 0.2, 0.9)); u /= np.linalg.norm(u) or 1; w = np.cross(v / c, u)
    for k in range(1, dentes): m = math.sin(math.pi * k / dentes) ** 0.5 * torto; p.append(a + v * (k + rnd.uniform(-0.25, 0.25)) / dentes + u * rnd.uniform(-m, m) + w * rnd.uniform(-m, m))
    return p + [b]


FILMES = {}
def filme(quadros, nome=None):
    """Registra um filme: a função recebe o quadro e o tempo de 0 a 1 e devolve o instante."""
    def liga(f):
        FILMES[nome or f.__name__] = functools.lru_cache(None)(lambda: [f(k, k / quadros) for k in range(quadros)]); return f
    return liga


# ------------------------------------------------------------------ FOGO: lambe para cima, esfria do branco ao vermelho e vira fumaça
def _fogo(d, h, g, t, fumo=0.12):
    """Pinta fogo: o calor manda no tom, e o que esfriou demais vira fumaça (segunda paleta)."""
    n = nuvem(g, 0.34, -t * 9, 11); c = h + 0.3 * d + 0.42 * (n - 0.5); t1 = tons(c, (0.2, 0.36, 0.56, 0.76)); frio = c < fumo
    return np.where(d > 0, np.where(frio, 9 + (n > 0.42) + (n > 0.6), t1), 0)


@filme(16)
def fogo_batida(k, t):
    g = Grade(40, 40, 40); r = np.random.default_rng(4); n = 46; v = lados(n, 2, 0.35); v[:, 1] *= 1.25; f = r.uniform(0.35, 1, n); s = sai(t * 1.15, 3.2)
    p = v * (17.5 * f * s)[:, None]; p[:, 0] -= 7 * t * t * f; R = (5.4 - 2.4 * f) * min(1, 0.55 + t * 7) * (1 - 0.72 * entra(t, 1.6)); h = 1.12 - 1.35 * t - 0.42 * f + r.uniform(-0.12, 0.12, n)
    d, c = bolas(g, p, R, h); m = 8.5 * min(1, 0.6 + 4 * t) * (1 - entre(t, 0.12, 0.42)); d2, _ = bolas(g, [(0, 0, 0)], [m], [1.2]); c = np.where(d2 > d, 1.25 - t, c); d = np.maximum(d, d2)
    return g.pronto(np.where(rala(g, entre(t, 0.3, 1), 0.3, -t * 5), _fogo(d, c, g, t, 0.16), 0))


@filme(18)
def fogo_coluna(k, t):
    g = Grade(26, 48, 26, True); sobe = sai(t * 3.4, 2); alto = 47 * sobe; base = 40 * entra(entre(t, 0.55, 1), 1.7); y = g.y; u = np.clip((y - base) / max(1, alto - base), 0, 1)
    torce = y * 0.17 - t * 11; onda = 1 + 0.22 * np.sin(g.a * 3 + torce * 1.6); lingua = nuvem(g, 0.24, -t * 13, 21); larg = (4.6 + 4.6 * np.exp(-y / 5) + 1.6 * np.sin(y * 0.2 - t * 12)) * onda * (1.12 - u) ** 0.42 * (1 - 0.45 * entre(t, 0.5, 1))
    cx, cz = 1.7 * np.sin(y * 0.19 - t * 9), 1.7 * np.cos(y * 0.23 - t * 8); q = np.hypot(g.x - cx, g.z - cz); d = 1 - q / np.maximum(0.6, larg * (0.62 + 0.72 * lingua)); d = np.where((y > base) & (y < alto), d, 0)
    d = np.maximum(d, 0); c = 0.82 - 0.5 * u - 0.5 * entre(t, 0.4, 1) + 0.75 * (nuvem(g, 0.3, -t * 15, 23) - 0.5) + 0.25 * (y < 9); anel = (abs(g.r - (6 + 9 * sai(t * 2.2))) < 1.6) & (y < 4.5 * (1 - t) * (0.4 + 1.2 * nuvem(g, 0.4, -t * 8, 5)))
    c = np.where(anel & (d <= 0), 0.75 - t * 0.6, c); d = np.where(anel, np.maximum(d, 0.1), d)
    return g.pronto(np.where(rala(g, entre(t, 0.5, 1), 0.28, -t * 9), _fogo(d, c, g, t, 0.1), 0))


@filme(8)
def fogo_bola(k, t):
    g = Grade(18, 36, 18); y = g.y - 9; n = nuvem(g, 0.32, t * 16 * 0.32 * 3.125, 31); cauda = np.clip(-y / 24, 0, 1); larg = np.where(y > 0, np.sqrt(np.clip(1 - (y / 7.5) ** 2, 0, 1)) * 7.2, 7.2 * (1 - cauda) ** 0.75)
    d = 1 - np.hypot(g.x, g.z) / np.maximum(0.5, larg * (1 - 0.95 * cauda * n * 1.3)); d = np.where(y > -24, np.maximum(d, 0), 0); d = np.where(n < 0.2 + 0.55 * cauda ** 1.3, 0, d); nucleo = np.sqrt(g.x ** 2 + (y - 0.5) ** 2 + g.z ** 2) < 5.6
    giro_ = np.sin(g.a * 2 + y * 0.42 + t * PI2); c = 0.74 - 0.8 * cauda + 0.55 * (n - 0.5) + 0.2 * giro_ + 0.2 * (y > 5); d = np.where((giro_ < -0.55) & (y > -9) & (np.hypot(g.x, g.z) > larg - 1.3), 0, d)
    return g.pronto(np.where(d > 0, np.where(nucleo & (giro_ < -0.4), 5, tons(c, (0.2, 0.36, 0.56, 0.8))), 0))


@filme(16)
def fogo_onda(k, t):
    """Uma parede de labaredas que se deita para +z e passa."""
    g = Grade(48, 26, 22, True); y = g.y; n = nuvem(g, 0.2, -t * 10, 41); s = pula(t * 2.4) * (1 - entra(entre(t, 0.5, 1), 1.6)); arco = np.clip(1 - (g.x / 24) ** 2, 0, 1); dentes = 0.55 + 0.75 * ruido(g.x * 0.24, t * 3, 0 * g.z, 7)
    alto = 24 * s * arco ** 0.6 * dentes; u = np.clip(y / np.maximum(1, alto), 0, 1); zc = -5 + 11 * u ** 1.8 + 5 * t; esp = (5.2 * (1 - u) ** 0.7 + 0.8) * (0.6 + 0.8 * n)
    d = np.where((u < 1) & (alto > 1), 1 - abs(g.z - zc) / np.maximum(0.6, esp), 0); d = np.maximum(d, 0); c = 0.92 - 0.6 * u - 0.45 * entre(t, 0.4, 1) + 0.2 * d + 0.55 * (n - 0.5)
    return g.pronto(np.where(rala(g, entre(t, 0.45, 1), 0.3, -t * 8), _fogo(d, c, g, t, 0.1), 0))


@filme(10)
def fogo_aura(k, t):
    g = Grade(32, 36, 32, True); y = g.y; f = 0.25; rola = t * 16; n = 0.6 * ruido(g.x * f, y * f * 0.7 - rola, g.z * f, 51) + 0.4 * ruido(g.x * f * 2, y * f * 1.4 - rola, g.z * f * 2, 52); u = y / 36
    R = 12.6 - 3.4 * u; larg = 2.7 * (1 - u) ** 0.8; d = 1 - abs(g.r - R) / np.maximum(0.6, larg); lingua = 0.5 + 0.5 * np.sin(g.a * 7 + 2.2 * np.sin(g.a * 2 + t * PI2)); vivo = (n > 0.3 + 0.62 * u ** 0.8 - 0.1 * lingua) & (u < 0.2 + 0.75 * lingua); d = np.where(vivo & (d > 0), d, 0); c = 0.86 - 0.95 * u + 1.0 * (n - 0.5) - 0.2 * lingua
    return g.pronto(np.where(d > 0, tons(c, (0.18, 0.36, 0.58, 0.84)), 0))


def _corte(k, t, g, borda=0.0, raio_=19.0, grosso=1.0, largo=6.4):
    """A meia-lua de um golpe que corre de um lado ao outro (de -x a +x, olhando para +y): devolve a fundura, a posição no arco (0 atrás, 1 na ponta) e a distância à beira de fora (0 a 1)."""
    ang = np.arctan2(g.x, g.y + 8); r = np.hypot(g.x, g.y + 8); ini, fim = -1.75 + 2.6 * entra(entre(t, 0.18, 0.95), 1.4), -1.75 + 3.6 * sai(t * 2.6, 2.2); u = np.clip((ang - ini) / max(0.05, fim - ini), 0, 1)
    dentro = (ang >= ini) & (ang <= fim); w = largo * np.sin(math.pi * np.clip(u, 0.02, 0.98) ** 1.5) ** 0.85 * (1 - 0.35 * t); R = raio_ + 1.6 * t + borda; fora = (R - r) / np.maximum(0.6, w)
    esp = grosso * (0.8 + 1.9 * np.clip(fora, 0, 1)) * (1 - 0.3 * t); d = np.where(dentro & (fora >= 0) & (fora <= 1) & (abs(g.z) <= esp), 1 - abs(fora - 0.35), 0); return d, u, np.clip(fora, 0, 1)


@filme(10)
def fogo_corte(k, t):
    g = Grade(46, 34, 10); n = nuvem(g, 0.3, -t * 6, 61); d, u, f = _corte(k, t, g, 5.5 * (n - 0.45), 17.5, 1.1, 8); c = 1.1 - 0.75 * (1 - u) - 0.45 * f - 0.55 * t + 0.4 * (n - 0.5)
    return g.pronto(np.where((d > 0) & rala(g, entre(t, 0.35, 1), 0.34, -t * 4), tons(c, (0.05, 0.25, 0.48, 0.7)), 0))


# ------------------------------------------------------------------ ÁGUA: coroa, gêiser, onda que enrola; a espuma é a segunda paleta
def _agua(d, c, g, espuma, t=0.0, vidro=False):
    """Pinta água: azul que clareia para fora e espuma onde ela quebra."""
    n = nuvem(g, 0.3, t * 6, 71); m = tons(c + 0.35 * (n - 0.5), (0.1, 0.34, 0.62, 0.88)); m = np.where(vidro & (m == 3), 6, m) if vidro is not False else m
    return np.where(d > 0, np.where(espuma, 11 + (n > 0.5), m), 0)


@filme(16)
def agua_batida(k, t):
    """A coroa: uma parede de água que abre em volta da pancada, com pingos nas pontas."""
    g = Grade(44, 34, 44); y = g.y + 11; s = sai(t * 1.5, 2.4); cai = entre(t, 0.35, 1); R = 5 + 13 * s; dentes = 0.5 + 0.5 * np.cos(g.a * 11 + 0.8 * np.sin(g.a * 3)); alto = (15 * math.sin(math.pi * min(1, 0.16 + t * 0.92))) * (0.62 + 0.42 * dentes)
    u = np.clip(y / max(0.8, float(alto.max())), 0, 1); Rc = R + 3.6 * u ** 1.6 * (1 + t); d = np.where((y >= 0) & (y < alto), 1 - abs(g.r - Rc) / (2.1 - 0.9 * u), 0); esp = (y > alto - 2.2) | (dentes > 0.86) & (y > alto * 0.62); c = 0.2 + 0.75 * u
    r = np.random.default_rng(8); a = np.arange(22) * PI2 / 22 + r.normal(0, 0.1, 22); v = r.uniform(0.7, 1.15, 22); h = -8 + 34 * v * t - 40 * t * t + 4; p = np.stack([np.cos(a) * (6 + 17 * v * s), h, np.sin(a) * (6 + 17 * v * s)], 1); d2, _ = bolas(g, p, (2.2 * (1 - 0.7 * t)) * v, v, 1.25)
    jato = np.where((g.r < 3.4 * (1 - 0.25 * y / 24) * (1 - cai * 0.6)) & (y >= 0) & (y < 24 * math.sin(math.pi * min(1, t * 1.05 + 0.05))), 0.6, 0); tudo = np.maximum(np.maximum(d, d2), jato); c = np.where(d2 > np.maximum(d, jato), 0.85, np.where(jato > d, 0.55 + 0.02 * y, c))
    return g.pronto(np.where(rala(g, entre(t, 0.55, 1) * 0.9, 0.32, t * 3), _agua(tudo, c, g, esp & (d >= jato) & (d >= d2) | (jato > 0) & (y > 24 * math.sin(math.pi * min(1, t * 1.05 + 0.05)) - 3), t), 0))


@filme(18)
def agua_coluna(k, t):
    g = Grade(30, 48, 30, True); y = g.y; alto = 44 * sai(t * 2.8, 2.2) * (1 - 0.35 * entre(t, 0.6, 1)); base = 34 * entra(entre(t, 0.62, 1), 1.8); u = np.clip((y - base) / max(1, alto - base), 0, 1); fio = np.sin(g.a * 3 - y * 0.32 + t * 26); larg = (5.2 + 3 * np.exp(-y / 4) + 1.1 * fio) * (1 - 0.35 * u)
    topo = np.clip((y - alto + 9) / 9, 0, 1); larg = larg + 6.5 * np.sin(topo * math.pi) ** 1.2 * (0.8 + 0.5 * nuvem(g, 0.3, t * 9, 72)); d = np.where((y >= base) & (y < alto + 1), 1 - g.r / np.maximum(0.6, larg), 0); d = np.maximum(d, 0)
    r = np.random.default_rng(5); n = 26; a = r.uniform(0, PI2, n); f = (r.random(n) + t * 2.2) % 1; p = np.stack([np.cos(a) * (5 + 8.5 * f), alto - 2 + 6 * f - 34 * f * f, np.sin(a) * (5 + 8.5 * f)], 1); d2, _ = bolas(g, p, np.full(n, 1.7) * (1 - 0.5 * f), f, 1.5); d2 = d2 * (t > 0.18)
    anel = abs(g.r - (6 + 8.5 * sai(t * 2))) < 1.4; anel &= y < 4.4 * (1 - t); c = 0.38 + 0.34 * fio + 0.2 * u; c = np.where(d2 > d, 0.8, c); tudo = np.maximum(np.maximum(d, d2), anel * 0.2)
    return g.pronto(np.where(rala(g, entre(t, 0.55, 1), 0.3, t * 9), _agua(tudo, c, g, (topo > 0.35) & (d >= d2) | anel & (d <= 0) | (fio > 0.93), t), 0))


@filme(8)
def agua_bola(k, t):
    g = Grade(18, 34, 18); y = g.y - 8; onda = 0.7 * np.sin(g.a * 2 + y * 0.5 - t * PI2); larg = np.where(y > 0, np.sqrt(np.clip(1 - (y / 7.6) ** 2, 0, 1)) * 7.4, 7.4 * np.clip(1 + y / 19, 0, 1) ** 1.3) + onda; d = np.where(y > -19, 1 - g.r / np.maximum(0.5, larg), 0); d = np.maximum(d, 0)
    fita = np.cos(g.a * 2 + y * 0.42 + t * PI2); c = 0.42 + 0.45 * fita; r = np.random.default_rng(3); n = 9; f = (np.arange(n) / n + t) % 1; a = r.uniform(0, PI2, n); p = np.stack([np.cos(a) * (3 + 4 * f), -4 - 17 * f + 8 - 8, np.sin(a) * (3 + 4 * f)], 1); d2, _ = bolas(g, p, 1.7 * (1 - f) + 0.5, f)
    return g.pronto(_agua(np.maximum(d, d2), np.where(d2 > d, 0.8, c), g, (fita > 0.9) & (d > 0) | (y > 5.4) & (g.x < 0) & (d > 0)))


@filme(18)
def agua_onda(k, t):
    """Ela sobe, enrola a crista para a frente (+z) e desaba em espuma."""
    g = Grade(56, 28, 34, True); y, z = g.y, g.z + 4; s = sai(t * 2.1, 2) * (1 - entra(entre(t, 0.62, 1), 1.5)); arco = np.clip(1 - (abs(g.x) / 28) ** 2.6, 0, 1); m = 0.88 + 0.2 * np.sin(g.x * 0.23 + 1) * np.cos(g.x * 0.11); H = 22 * s * arco ** 0.55 * m; enrola = entre(t, 0.16, 0.62)
    zc = -7 + 12 * t; atras = z - zc; costas = H * np.exp(-np.clip(-atras, 0, 99) ** 1.5 / 34); frente = H * np.clip(1 - np.clip(atras, 0, 99) / 7, 0, 1) ** 2.1; corpo = (y < np.where(atras < 0, costas, frente)) & (H > 1)
    cz, cy, cr = zc + 3.2 + 3.5 * enrola, H * 0.66, H * 0.34; q = np.hypot(z - cz, y - cy); ang = np.arctan2(y - cy, z - cz); vai = 2.6 - 3.7 * enrola; labio = (abs(q - cr) < 1.5 + 0.07 * H) & (ang > vai) & (ang < 2.9) & (H > 5); oco = (q < cr - 1.3) & (atras > -1) & (H > 5); corpo = (corpo & ~oco) | labio
    pe = (abs(z - zc - 7.5 - 6 * enrola) < 2.2 + 3 * enrola) & (y < (1.5 + 7 * entre(t, 0.5, 0.7) * nuvem(g, 0.4, t * 5, 73)) * arco * min(1, s * 2)); esp = pe | labio & (ang < vai + 0.4) & (q > cr - 0.6) | (y > H - 1.4) & (atras > -2.5) & corpo & (nuvem(g, 0.5, t * 4, 75) > 0.42); risco = np.sin(y * 0.9 - atras * 0.5 + 1.2 * np.sin(g.x * 0.35)) > 0.55
    r = np.random.default_rng(6); n = 30; f = (r.random(n) + t * 1.7) % 1; xs = r.uniform(-24, 24, n); p = np.stack([xs, 20 * s * np.clip(1 - (abs(xs) / 28) ** 2.6, 0, 1) ** 0.55 + 3 + 6 * f - 12 * f * f, zc - 4 + 3 + 11 * f], 1); d2, _ = bolas(g, p, (1.5 * (1 - 0.6 * f)) * (s > 0.35), f)
    d = np.where(corpo | pe, 0.5, 0); c = 0.18 + 0.5 * y / np.maximum(2, H) + 0.28 * risco + 0.2 * (atras > 0); return g.pronto(np.where(rala(g, entre(t, 0.62, 1) * 0.95, 0.3, t * 4) | (d2 > 0), _agua(np.maximum(d, d2), np.where(d2 > d, 0.9, c), g, esp, t), 0))


@filme(12)
def agua_aura(k, t):
    """Duas fitas de água que sobem em volta do corpo."""
    g = Grade(36, 36, 36, True); y = g.y; d, c, e = g.vazio(), g.vazio(), np.zeros(g.d, bool)
    for l in (0, 1):
        a = y * 0.19 - t * PI2 + l * math.pi; R = 14 - 0.12 * y; f = np.sin(math.pi * np.clip(y / 35, 0, 1)) ** 0.5; da = np.angle(np.exp(1j * (g.a - a))); q = np.sqrt((da * R * 0.42) ** 2 + (g.r - R) ** 2); w = 2.5 * f + 0.4; m = 1 - q / w; c = np.where(m > d, 0.5 + 0.5 * np.sin(da * 5), c); e |= (m > 0) & (da > 0.36) & (m > d); d = np.maximum(d, m)
    r = np.random.default_rng(9); n = 14; f = (r.random(n) + t) % 1; a = r.uniform(0, PI2, n) + t; p = np.stack([np.cos(a) * 12, 34 * f, np.sin(a) * 12], 1); d2, _ = bolas(g, p, 1.3 * np.sin(math.pi * f) + 0.3, f); return g.pronto(_agua(np.maximum(d, d2), np.where(d2 > d, 0.75, c), g, e & (d >= d2)))


@filme(10)
def agua_corte(k, t):
    g = Grade(46, 34, 10); n = nuvem(g, 0.35, t * 4, 74); d, u, f = _corte(k, t, g, 3 * (n - 0.5), 17.5, 1.2, 7.4); e = (f < 0.24) | (u > 0.94); r = np.random.default_rng(2); m = 16; b = r.uniform(-1.2, 1.2, m); q = 18 + 9 * t * r.uniform(0.4, 1, m); p = np.stack([np.sin(b) * q, np.cos(b) * q - 8, r.uniform(-2, 2, m)], 1); d2, _ = bolas(g, p, 1.6 * (1 - 0.7 * t) * (t > 0.2) * np.ones(m), b)
    return g.pronto(np.where(rala(g, entre(t, 0.4, 1), 0.34, 0) | (d2 > 0), _agua(np.maximum(d, d2), np.where(d2 > d, 0.85, 0.85 - 0.75 * f), g, e & (d > 0)), 0))


# ------------------------------------------------------------------ PLANTA: brota, enrola, abre folha; a madeira é a segunda paleta
def folhas(g, p, v, tam, abre=1.0, vira=0.0):
    """Folhas de verdade (ponta fina, nervura) plantadas em p, apontando para v: tom de cada cubinho (0 = nada)."""
    t = np.zeros(g.d, np.uint8); ox, oy, oz = g.x[0, 0, 0], g.y[0, 0, 0], g.z[0, 0, 0]; tam = np.broadcast_to(np.asarray(tam, float), (len(p),))
    for c, u, T in zip(p, v, tam):
        if T < 1.2: continue
        u = np.asarray(u, float); u = u / (np.linalg.norm(u) or 1); w = np.cross(u, (0.02, 1, 0.03)); w /= np.linalg.norm(w) or 1; w = w * math.cos(vira) + np.cross(u, w) * math.sin(vira); n = np.cross(u, w); lo, hi = np.minimum(c, c + u * T) - T * 0.45 - 1, np.maximum(c, c + u * T) + T * 0.45 + 1
        s = tuple(slice(max(0, int(lo[i] - o)), max(0, int(hi[i] - o) + 1)) for i, o in enumerate((ox, oy, oz)))
        if any(k.start >= k.stop or k.start >= m for k, m in zip(s, g.d)): continue
        X, Y, Z = g.x[s] - c[0], g.y[s] - c[1], g.z[s] - c[2]; l = X * u[0] + Y * u[1] + Z * u[2]; a = abs(X * w[0] + Y * w[1] + Z * w[2]); h = X * n[0] + Y * n[1] + Z * n[2] - 0.16 * a; q = np.clip(l / T, 0, 1); larg = T * 0.36 * abre * np.sin(math.pi * q ** 0.72) ** 0.9
        m = (l >= 0) & (l <= T) & (a <= larg + 0.35) & (abs(h) <= 0.72); t[s] = np.where(m, np.where(a < 0.6, 2, np.where((h > 0) | (a > larg - 0.9), 4, 3)), t[s])
    return t


def cipo_(g, p, r, espinho=0.0, semente=1):
    """Um cipó: madeira viva, com nó claro e espinhos."""
    d, u = tubo(g, p, r); n = nuvem(g, 0.5, 0, 81); t = np.where(d > 0, np.where(np.sin(u * 40) > 0.8, 4, np.where(n > 0.5, 3, 2)), 0)
    if espinho:
        rnd = np.random.default_rng(semente)
        for k in range(1, len(p) - 1):
            v = np.asarray(p[k + 1]) - np.asarray(p[k - 1]); w = np.cross(v, rnd.normal(0, 1, 3)); w /= np.linalg.norm(w) or 1; e, _ = tubo(g, [np.asarray(p[k]), np.asarray(p[k]) + w * espinho], [1.1, 0.3]); t = np.where((e > 0) & (t == 0), 5, t)
    return t


@filme(16)
def planta_batida(k, t):
    """Folhas grandes abrem de uma vez em volta da pancada, e soltam pétalas de folha que rodam para longe."""
    g = Grade(44, 36, 44); s = pula(t * 2.6); some = entre(t, 0.55, 1); n = 10; a = np.arange(n) * PI2 / n; sobe = 0.12 + 0.75 * (np.arange(n) % 2); v = np.stack([np.cos(a), sobe, np.sin(a)], 1); T = folhas(g, v * 3 * s, v, (18.5 - 3.5 * (np.arange(n) % 2)) * s * (1 - 0.25 * some), 1.0); T = np.where((T > 0) & (g.r > 15.5 * s), np.minimum(5, T + 1), T)
    r = np.random.default_rng(12); m = 16; b = r.uniform(0, PI2, m); f = r.uniform(0.5, 1, m); q = 4 + 17 * f * sai(t * 1.4, 2); p = np.stack([np.cos(b + t) * q, 9 * f * math.sin(math.pi * min(1, t * 1.1)) - 5 * t, np.sin(b + t) * q], 1); V = np.stack([np.cos(b + t * 9 * f), np.sin(t * 8 + b) * 0.6, np.sin(b + t * 9 * f)], 1)
    F = folhas(g, p, V, 5.5 * (1 - 0.5 * entre(t, 0.6, 1)) * np.ones(m) * (t > 0.06), 1, t * 6); cen, _ = bolas(g, [(0, 0, 0)], [7.5 * (1 - entre(t, 0.05, 0.3))], [1]); T = np.where(cen > 0, 5, T); T = np.where(rala(g, some, 0.3), T, 0); return g.pronto(np.where(F > 0, F, T))


@filme(18)
def planta_coluna(k, t):
    """Três cipós sobem trançados, abrem folhas e uma flor em cima; depois murcham em folhinhas."""
    g = Grade(34, 48, 34, True); alto = 40 * sai(t * 2.2, 2); some = entre(t, 0.62, 1); T = np.zeros(g.d, np.uint8)
    for l in range(3):
        m = 16; q = np.linspace(0, 1, m) * alto; a = q * 0.2 + l * PI2 / 3; R = 5.2 * (1 - 0.3 * q / 40) + 5 * np.exp(-q / 4); p = np.stack([np.cos(a) * R, q, np.sin(a) * R], 1); c = cipo_(g, p, np.linspace(3.3, 1.7, m), 3.6, l); T = np.where(c > 0, c, T)
        j = np.arange(2 + l, m, 4); e = np.clip((alto - q[j]) / 9, 0, 1); v = np.stack([np.cos(a[j]), np.full(len(j), 0.55), np.sin(a[j])], 1); F = folhas(g, p[j], v, 11 * e); T = np.where((F > 0) & (T == 0), F, T)
    ab = entre(t, 0.3, 0.5); n = 8; a = np.arange(n) * PI2 / n; v = np.stack([np.cos(a), np.full(n, 1.5 - 1.25 * ab), np.sin(a)], 1); F = folhas(g, np.tile([0, alto - 1, 0], (n, 1)) + v * 1.5, v, 12.5 * pula(ab) * np.ones(n), 1.15); T = np.where(F > 0, np.minimum(5, F + 1), T); mi, _ = bolas(g, [(0, alto + 1, 0)], [3.2 * ab], [1]); T = np.where(mi > 0, 12, T)
    return g.pronto(np.where(rala(g, some, 0.3), T, 0))


@filme(8)
def planta_bola(k, t):
    """Um broto que voa girando as folhas como broca."""
    g = Grade(22, 34, 22); n = 9; f = np.arange(n) / n; a = f * PI2 * 2 + t * PI2 / 1; y = 13 - 21 * f; R = 1.5 + 3.4 * f; p = np.stack([np.cos(a) * R, y, np.sin(a) * R], 1); v = np.stack([np.cos(a + 0.9) * 0.8, np.full(n, -0.85), np.sin(a + 0.9) * 0.8], 1); T = folhas(g, p, v, 7 + 3 * f, 1.1)
    d, u = tubo(g, [(0, 16, 0), (0, 9, 0), (0, -10, 0)], [0.5, 3.8, 1.4]); return g.pronto(np.where(T > 0, T, np.where(d > 0, np.where(g.y > 10, 5, 2 + (np.sin(g.a * 3 + g.y * 0.6 + t * PI2) > 0)), 0)))


@filme(16)
def planta_onda(k, t):
    """Raízes espinhentas furam o chão em arcos, uma atrás da outra."""
    g = Grade(50, 24, 26, True); T = np.zeros(g.d, np.uint8); r = np.random.default_rng(3); some = entre(t, 0.6, 1)
    for l in range(6):
        x0 = -19 + 7.6 * l + r.uniform(-1, 1); c = entre(t, 0.02 + 0.03 * abs(l - 2.5), 0.3 + 0.03 * abs(l - 2.5)); s = pula(c); H = (22 - 2 * abs(l - 2.5)) * s; m = 9; q = np.linspace(0, 1, m); p = np.stack([x0 + 3 * np.sin(q * 3 + l), H * np.sin(q * 2.2), -9 + 17 * q ** 1.2 * s + r.uniform(-2, 2)], 1)
        if H < 2: continue
        z = cipo_(g, p, np.linspace(3.6, 0.6, m), 4.2, l); T = np.where(z > 0, z, T)
    terra = (g.y < 3.2 * nuvem(g, 0.35, 0, 82) * min(1, t * 5)) & (abs(g.z + 7) < 5) & (abs(g.x) < 23); T = np.where(terra & (T == 0), 9 + (nuvem(g, 0.6, 0, 83) > 0.5), T); return g.pronto(np.where(rala(g, some, 0.3), T, 0))


@filme(12)
def planta_aura(k, t):
    g = Grade(36, 36, 36, True); T = np.zeros(g.d, np.uint8); n = 22; f = (np.arange(n) / n + t / 2 * 2 / 1) % 1; a = np.arange(n) * 2.39996 + f * 5; R = 13.5 - 2 * f + 1.5 * np.sin(f * 9); p = np.stack([np.cos(a) * R, 1 + 33 * f, np.sin(a) * R], 1); v = np.stack([-np.sin(a), 0.5 + 0.4 * np.sin(f * 12 + a), np.cos(a)], 1); e = np.sin(math.pi * f) ** 0.5
    return g.pronto(folhas(g, p, v, 7.6 * e, 1.05, 0.5))


@filme(10)
def planta_corte(k, t):
    """A meia-lua é uma folha comprida, serrilhada, com a nervura clara."""
    g = Grade(46, 34, 10); serra = 1.7 * (np.arctan2(g.x, g.y + 8) * 9 % 1); d, u, f = _corte(k, t, g, serra - 0.8, 17.5, 1.0, 8.4); c = np.where(abs(f - 0.5) < 0.1, 5, np.where((np.arctan2(g.x, g.y + 8) * 16 + f * 3) % 1 < 0.22, 2, np.where(f < 0.16, 5, np.where(f < 0.5, 4, 3)))); r = np.random.default_rng(4); m = 9
    b = np.linspace(-1.1, 1.2, m); q = 15 + 8 * t * r.uniform(0.3, 1, m); p = np.stack([np.sin(b) * q, np.cos(b) * q - 8 - 5 * t, r.uniform(-1, 1, m)], 1); F = folhas(g, p, np.stack([np.cos(b + 7 * t), np.sin(b + 7 * t), 0.3 * np.ones(m)], 1), 5 * (t > 0.3) * np.ones(m), 1, 1.2); return g.pronto(np.where((d > 0) & rala(g, entre(t, 0.4, 1), 0.36), c, F))


# ------------------------------------------------------------------ TERRA: pedra que salta, espigão, chão que se levanta; a areia é a poeira
def pedras(g, p, l, giro, eixos, tom=3):
    t = np.zeros(g.d, np.uint8); n = nuvem(g, 0.45, 0, 91)
    for c, L, a, e in zip(p, l, giro, eixos):
        m = bloco(g, c, (L, L * 0.8, L * 0.9), a, e) if L > 0.7 else None
        if m is not None: t = np.where(m, np.clip(tom + (n > 0.58) - (n < 0.36) + (g.y > c[1] + L * 0.35), 1, 5), t)
    return t


def poeira(g, p, r, some, semente=92):
    d, _ = bolas(g, p, r, np.ones(len(p)), 0.75); n = nuvem(g, 0.36, 0, semente); return np.where((d > 0) & (n > 0.24 + 0.7 * some), 9 + (n > 0.42) + (n > 0.6), 0)


@filme(16)
def terra_batida(k, t):
    g = Grade(44, 36, 44); r = np.random.default_rng(14); n = 26; v = lados(n, 5, 0.42, 0.8); f = r.uniform(0.45, 1, n); s = sai(t * 1.3, 2.6); p = v * (20 * f * s)[:, None]; p[:, 1] += 9 * f * t - 27 * t * t * f; T = pedras(g, p, (5.6 - 3.0 * f) * (1 - 0.8 * entre(t, 0.62, 1)), t * 7 * f + f * 9, r.normal(0, 1, (n, 3)))
    m = 12; w = lados(m, 6, -0.1, 0.35); P = poeira(g, w * (6 + 13 * sai(t * 1.5)), np.full(m, (4.8 * min(1, 0.4 + t * 3)) * (1 - 0.45 * t)), entre(t, 0.05, 0.75)); mi, _ = bolas(g, [(0, 0, 0)], [8 * (1 - entre(t, 0.06, 0.26))], [1]); return g.pronto(np.where(mi > 0, 5, np.where(T > 0, T, P)))


@filme(18)
def terra_coluna(k, t):
    """O espigão fura o chão, treme e desmorona em pedaços."""
    g = Grade(36, 46, 36, True); r = np.random.default_rng(15); s = pula(entre(t, 0.02, 0.3) * 1.0); cai = entre(t, 0.58, 1); T = np.zeros(g.d, np.uint8); n = nuvem(g, 0.4, 0, 93)
    for j, (a, R, H, L) in enumerate([(0, 0, 40, 6.2)] + [(k_ * PI2 / 6 + 0.3, 7.5, 17 + 5 * (k_ % 3), 3.9) for k_ in range(6)]):
        h = H * pula(entre(t, 0.02 + 0.02 * j, 0.24 + 0.02 * j)); ix, iz = math.cos(a) * R, math.sin(a) * R; tx, tz = math.cos(a) * 0.3 if R else 0.04, math.sin(a) * 0.3 if R else 0.03; y = g.y; cx, cz = ix + tx * y, iz + tz * y; u = np.clip(y / max(1, h), 0, 1); q = np.maximum(abs(g.x - cx) + 0.45 * abs(g.z - cz), abs(g.z - cz) + 0.45 * abs(g.x - cx)); m = (y < h) & (q < L * (1 - u ** 1.25) + 0.45) & (h > 2)
        T = np.where(m, np.clip(2 + (g.x - cx > 0) + (n > 0.52) + (u > 0.82), 1, 5), T)
    if cai > 0:                                         # quebra em blocos, e cada um cai no seu tempo
        b = 6; ci = np.floor((g.x + 18) / b) + 7 * np.floor(g.y / b) + 61 * np.floor((g.z + 18) / b); h = np.sin(ci * 12.9898) * 43758.5453; h = h - np.floor(h); alt = np.floor(g.y / b) / 8; T = np.where(cai * 1.5 > h * 0.8 + 0.4 * (1 - alt) , 0, T); m = 18; f = np.clip(cai * 1.4 - r.random(m) * 0.4, 0, 1); a = r.uniform(0, PI2, m); y0 = r.uniform(8, 34, m); p = np.stack([np.cos(a) * (4 + 11 * f), np.maximum(1.5, y0 - 40 * f * f), np.sin(a) * (4 + 11 * f)], 1); q = pedras(g, p, np.full(m, 2.6) * (f > 0) * (1 - 0.7 * entre(cai, 0.7, 1)), f * 6 + a, r.normal(0, 1, (m, 3))); T = np.where(q > 0, q, T)
    m = 16; a = np.arange(m) * PI2 / m; P = poeira(g, np.stack([np.cos(a) * (7 + 9 * sai(t * 2)), np.full(m, 2.0), np.sin(a) * (7 + 9 * sai(t * 2))], 1), np.full(m, 4.6 * min(1, t * 6) * (1 - 0.5 * t)), entre(t, 0.2, 0.95)); return g.pronto(np.where(T > 0, T, P))


@filme(8)
def terra_bola(k, t):
    g = Grade(22, 32, 22); r = np.random.default_rng(16); a = t * PI2; y = g.y - 7; c, s = math.cos(a), math.sin(a); u, v = y * c - g.x * s, y * s + g.x * c; q = np.sqrt((u / 8.6) ** 2 + (v / 8) ** 2 + (g.z / 7.6) ** 2); n = 0.66 * ruido(u * 0.3 + 3, v * 0.3, g.z * 0.3, 94) + 0.34 * ruido(u * 0.7, v * 0.7, g.z * 0.7, 95); m = q + 0.36 * (n - 0.5) < 1; T = np.where(m, np.clip(3 + (n > 0.6) - (n < 0.38) - (n < 0.3) + (y > 5), 1, 5), 0)
    e = 7; f = (np.arange(e) / e + t) % 1; b = np.arange(e) * 2.4; p = np.stack([np.cos(b) * (3 + 3 * f), 1 - 16 * f, np.sin(b) * (3 + 3 * f)], 1); P = pedras(g, p, 2 * (1 - 0.6 * f), b + f * 6, r.normal(0, 1, (e, 3)), 2); return g.pronto(np.where(T > 0, T, P))


@filme(16)
def terra_onda(k, t):
    """O chão levanta em lajes que tombam para a frente, com poeira."""
    g = Grade(52, 26, 26, True); T = np.zeros(g.d, np.uint8); r = np.random.default_rng(17); some = entre(t, 0.62, 1); n = nuvem(g, 0.42, 0, 96)
    for l in range(7):
        x0 = -21 + 7 * l; e = 0.035 * abs(l - 3); s = pula(entre(t, e, e + 0.26)); H = (27 - 2.6 * abs(l - 3) + 3 * (l % 2)) * s * (1 - 0.8 * some); a = -0.2 - 0.3 * s + r.uniform(-0.12, 0.12); y, z = g.y, g.z + 8 - 2 * s; v, w = y * math.cos(a) + z * math.sin(a), z * math.cos(a) - y * math.sin(a); m = (abs(g.x - x0 - r.uniform(-1, 1)) < 3.6 - 0.07 * v) & (v < H + 1.4 * np.sin(g.x * 0.9 + l)) & (v > -6) & (abs(w) < 3.2 - 0.07 * v) & (H > 2)
        T = np.where(m, np.clip(3 + (v > H - 2.5) + (n > 0.6) - (n < 0.36) - (w < -1.4), 1, 5), T)
    m = 15; x = np.linspace(-22, 22, m); P = poeira(g, np.stack([x, 2 + 3 * t + r.uniform(0, 2, m), 2 + 8 * t + r.uniform(-2, 2, m)], 1), np.full(m, 3.6 * min(1, t * 5) * (1 - 0.4 * t)), entre(t, 0.15, 0.9)); return g.pronto(np.where(np.where(rala(g, some * 0.8, 0.3), T, 0) > 0, T, P))


@filme(12)
def terra_aura(k, t):
    g = Grade(36, 30, 36, True); r = np.random.default_rng(18); n = 9; a = np.arange(n) * PI2 / n + t * PI2 / n * 3; y = 9 + 9 * np.sin(np.arange(n) * 1.7) * 0.7 + 2 * np.sin(t * PI2 + np.arange(n)); p = np.stack([np.cos(a) * 14, y + 3, np.sin(a) * 14], 1); T = pedras(g, p, 2.2 + 0.9 * (np.arange(n) % 3), np.arange(n) + t * PI2, r.normal(0, 1, (n, 3)))
    m = 14; b = np.arange(m) * PI2 / m - t * PI2 / m; P = poeira(g, np.stack([np.cos(b) * 13, 1.5 + np.sin(b * 3), np.sin(b) * 13], 1), np.full(m, 3.4), 0.42); return g.pronto(np.where(T > 0, T, P))


@filme(10)
def terra_corte(k, t):
    g = Grade(46, 34, 10); a = np.arctan2(g.x, g.y + 8); q = np.floor(a * 7); h = np.sin(q * 91.7) * 43758.5; h -= np.floor(h); d, u, f = _corte(k, t, g, 3.4 * h - 1.2, 17.5, 1.5, 7.6); junta = (a * 7) % 1 < 0.14; n = nuvem(g, 0.5, 0, 97); T = np.where((d > 0) & ~junta, np.clip(4 - (f > 0.45) - (n < 0.4) + (f < 0.14), 1, 5), 0)
    vai = entre(t, 0.4, 1); T = np.where(h * 0.9 + 0.1 > vai, T, 0); r = np.random.default_rng(19); m = 12; b = r.uniform(-1.3, 1.3, m); s = 17 + 9 * vai * r.uniform(0.4, 1, m); p = np.stack([np.sin(b) * s, np.cos(b) * s - 8 - 9 * vai * vai, r.uniform(-1, 1, m)], 1); P = pedras(g, p, 1.9 * (vai > 0) * (1 - 0.7 * vai) * np.ones(m), b * 5 + vai * 6, r.normal(0, 1, (m, 3))); return g.pronto(np.where(T > 0, T, P))


# ------------------------------------------------------------------ AR: quase nada é sólido; quem aparece são as faixas que giram
@filme(14)
def ar_batida(k, t):
    """Três meias-voltas de vento abrem em caracol, e um cone de ar sai do outro lado."""
    g = Grade(46, 30, 46); d, c = g.vazio(), g.vazio(); s = sai(t * 1.2, 2.2)
    for l in range(5):
        R = (6 + 3.2 * l) * (0.35 + 0.95 * s); y0 = -7 + 4.2 * l - 3 * (1 - s); ini = l * 2.2 + t * 8; comp = 3.6 * (1 - 0.72 * entre(t, 0.3, 1)); a = np.mod(g.a - ini, PI2); u = a / comp; w = (2.3 - 0.2 * l) * np.sin(math.pi * np.clip(u, 0, 1)) ** 0.7 * (1 - 0.55 * t); q = np.hypot(g.r - R, (g.y - y0) * 1.1); m = np.where((u < 1) & (w > 0.45), 1 - q / np.maximum(w, 0.5), 0); c = np.where(m > d, u, c); d = np.maximum(d, m)
    mi, _ = bolas(g, [(0, 0, 0)], [7.5 * (1 - entre(t, 0.05, 0.25))], [1]); return g.pronto(np.where(mi > 0, 5, np.where(d > 0, np.where(c > 0.72, 5, np.where(c > 0.4, 4, np.where(c > 0.2, 3, 6))), 0)))


@filme(16)
def ar_coluna(k, t):
    """Um redemoinho de faixas: estreito no chão, largo em cima, com o que ele arranca do chão girando junto."""
    g = Grade(40, 48, 40, True); y = g.y; s = sai(t * 2.6, 2); u = y / 47; R = (3.2 + 14 * u ** 1.35) * (0.5 + 0.5 * s); gira = t * 22; cx, cz = 2.2 * np.sin(y * 0.16 - gira * 0.4) * u, 2.2 * np.cos(y * 0.16 - gira * 0.4) * u; r = np.hypot(g.x - cx, g.z - cz); a = np.arctan2(g.z - cz, g.x - cx); faixa = np.sin(2 * a - y * 0.55 + gira); casca = abs(r - R) < 1.5 + 0.6 * u; some = entre(t, 0.58, 1)
    v = casca & (faixa > 0.05 + 0.9 * some) & (y < 47 * s); c = np.where(faixa > 0.82, 5, np.where(faixa > 0.5, 4, np.where(faixa > 0.25, 3, 6))); rd = np.random.default_rng(21); n = 20; f = (rd.random(n) + t * 1.2) % 1; b = rd.uniform(0, PI2, n) + gira * 0.6; Rn = 6 + 15 * f; p = np.stack([np.cos(b) * Rn, 44 * f, np.sin(b) * Rn], 1); P = pedras(g, p, 1.5 * (1 - some) * np.ones(n) * (f < s), b, rd.normal(0, 1, (n, 3)))
    return g.pronto(np.where(P > 0, P + 7, np.where(v, c, 0)))


@filme(8)
def ar_bola(k, t):
    """Uma broca de vento."""
    g = Grade(20, 36, 20); y = g.y + 16; u = np.clip(y / 32, 0, 1); R = 8.6 * (1 - u) ** 0.7 + 0.6; h = np.cos(g.a * 3 + y * 0.42 - t * PI2); casca = (g.r < R) & (g.r > R - 2.4); m = casca & (h > -0.1) & (y >= 0); return g.pronto(np.where(m, np.where((h > 0.8) | (u > 0.82), 5, np.where(h > 0.4, 4, np.where(h > 0.15, 3, 6))), 0))


@filme(14)
def ar_onda(k, t):
    """Lufadas compridas que passam enrolando a ponta."""
    g = Grade(50, 26, 34, True); d, c = g.vazio(), g.vazio(); rd = np.random.default_rng(22)
    for l in range(9):
        x0, y0, e = -21 + 5.2 * l + rd.uniform(-1, 1), 3 + 18 * rd.random(), rd.uniform(0, 0.22); s = entre(t, e, e + 0.62); m = 15; q = np.linspace(0, 1, m); z = -17 + 34 * np.clip(s * 1.5 - 0.55 * (1 - q), 0, 1); en = np.clip((q - 0.72) / 0.28, 0, 1) * 4.6; p = np.stack([x0 + 1.6 * np.sin(z * 0.2 + l), y0 + 1.4 * np.sin(z * 0.18 + l) + 3 * np.sin(en), z - 2 * (1 - np.cos(en))], 1); w = 2.1 * np.sin(math.pi * np.clip(q * 0.94 + 0.06, 0, 1)) ** 0.6 * (math.sin(math.pi * s) ** 0.6 if 0 < s < 1 else 0)
        if s <= 0.02 or s >= 0.97: continue
        a, h = tubo(g, p, w + 0.01); a = np.where(a > 0, a, 0); c = np.where(a > d, h, c); d = np.maximum(d, a)
    return g.pronto(np.where(d > 0, np.where(c > 0.75, 5, np.where(c > 0.5, 4, np.where(c > 0.3, 3, 6))), 0))


@filme(12)
def ar_aura(k, t):
    g = Grade(38, 34, 38, True); T = np.zeros(g.d, np.uint8)
    for l in range(6):
        y0, R = 2.5 + 5.6 * l, 15.5 - 1.1 * l + 1.2 * math.sin(l * 2.1); a = np.mod(g.a - l * 2.4 - t * PI2 * (1 if l % 2 else 2), PI2); u = a / (2.5 + 0.5 * (l % 3)); w = 1.7 * np.sin(math.pi * np.clip(u, 0, 1)) ** 0.7; m = (u < 1) & (w > 0.4) & (np.hypot(g.r - R, g.y - y0 - 1.5 * u) < w); T = np.where(m, np.where(u > 0.75, 5, np.where(u > 0.5, 4, np.where(u > 0.25, 3, 6))), T)
    return g.pronto(T)


@filme(10)
def ar_corte(k, t):
    g = Grade(48, 34, 10); T = np.zeros(g.d, np.uint8)
    for l in range(3):
        d, u, f = _corte(k, min(1, max(0, t * 1.12 - 0.05 * l)), g, -5.4 * l, 20, 0.75, 3.4 - 0.6 * l); T = np.where((d > 0) & (T == 0), np.where(u > 0.72, 5, np.where(u > 0.45, 4, np.where(u > 0.2, 3, 6))), T)
    return g.pronto(T)


# ------------------------------------------------------------------ ELÉTRICO: nada fica parado; a cada dois quadros o raio é outro
def _raios(g, lista, r, beira=3):
    T = np.zeros(g.d, np.uint8)
    for p, e in lista:
        d, u = tubo(g, p, np.linspace(e, e * 0.45, len(p))); T = np.where(d > 0, np.maximum(T, np.where(d > 0.4, 5, np.where(d > 0.12, 4, beira if e > 1.3 else 3))), T)
    return T


@filme(12)
def eletrico_batida(k, t):
    g = Grade(44, 40, 44); rd = np.random.default_rng(100 + k // 2); f = k // 2; L = []; n = (9, 13, 12, 9, 6, 3)[f]; alcance = (12, 20, 21, 21, 20, 18)[f]
    for v in lados(n, 30 + f, 0.2):
        fim = v * alcance * rd.uniform(0.7, 1); com = v * (2 if f < 3 else 3 + 3 * (f - 2)); p = raio(com, fim, 5, 4.2, rd); e = (2.3, 1.9, 1.5, 1.15, 0.9, 0.7)[f]; L.append((p, e))
        if f < 5: q = p[rd.integers(1, 4)]; L.append((raio(q, q + (v + rd.normal(0, 0.8, 3)) * 7, 3, 2, rd), e * 0.6))
    T = _raios(g, L, rd); R = (8.5, 7.5, 5.5, 3.5, 0, 0)[f] * (1 if k % 2 == 0 else 0.82); mi, _ = bolas(g, [(0, 0, 0)], [R], [1]); n = nuvem(g, 0.5, k, 101); T = np.where(mi > 0, np.where(n > 0.45, 5, 4), T); return g.pronto(T)


@filme(14)
def eletrico_coluna(k, t):
    """O raio desce: o fio, o clarão grosso, o eco que treme e some; no pé, ele se espalha pelo chão."""
    g = Grade(40, 48, 40, True); f = k // 2; rd = np.random.default_rng(120 + f); L = []; e = (0.7, 1.4, 0.7, 1.2, 0.9, 0.7, 0.5)[f]; p = raio((rd.uniform(-5, 5), 48, rd.uniform(-5, 5)), (0, 0, 0), 11, 6.2, rd); L.append((p, e))
    for q in p[2:10:2] if f not in (0, 2, 6) else []: a = rd.uniform(0, PI2); L.append((raio(q, q + np.array([math.cos(a) * 15, -9, math.sin(a) * 15]), 6, 4, rd), e * 0.5))
    if f > 0:
        n = 5 if f < 5 else 3
        for j in range(n): a = PI2 * j / n + rd.uniform(-0.3, 0.3); R = (9, 16, 15, 16, 14, 11, 8)[f]; L.append((raio((0, 1.2, 0), (math.cos(a) * R, 1.0 + rd.uniform(0, 3), math.sin(a) * R), 6, 3, rd), max(0.7, e * 0.45)))
    T = _raios(g, L, rd, 10); mi, _ = bolas(g, [(0, 1, 0)], [(2, 7, 4, 5.5, 4, 0, 0)[f]], [1], 0.8); n = nuvem(g, 0.4, k, 102); return g.pronto(np.where(mi > 0, np.where(n > 0.45, 5, 4), T))


@filme(8)
def eletrico_bola(k, t):
    g = Grade(24, 32, 24); rd = np.random.default_rng(140 + k); L = [(raio(v * 4 + (0, 5, 0), v * rd.uniform(8, 11.5) + (0, 5, 0), 4, 2.6, rd), 0.95) for v in lados(7, 141 + k)]; L += [(raio((0, 0, 0), (rd.uniform(-5, 5), -15, rd.uniform(-5, 5)), 6, 3, rd), 1.1) for _ in range(2)]; T = _raios(g, L, rd)
    q = np.sqrt(g.x ** 2 + (g.y - 5) ** 2 + g.z ** 2); n = nuvem(g, 0.42, k * 1.7, 142); return g.pronto(np.where(q < 6 + 0.8 * (k % 2), np.where(n > 0.55, 5, np.where(n > 0.4, 4, 3)), T))


@filme(12)
def eletrico_onda(k, t):
    """A corrente corre pelo chão e salta em arcos."""
    g = Grade(50, 20, 34, True); f = k // 2; rd = np.random.default_rng(150 + f); L = []; vai = sai((f + 1) / 5, 1.6)
    for j in range(6): x = -20 + 8 * j + rd.uniform(-2, 2); L.append((raio((x, 1, -16), (x + rd.uniform(-5, 5), 1, -16 + 32 * vai), 8, 3.4, rd), (1.5, 1.7, 1.6, 1.3, 1.0, 0.7)[f]))
    for j in range(7 if f < 5 else 3):
        x, z = rd.uniform(-20, 20), rd.uniform(-14, -14 + 28 * vai); q = np.linspace(0, 1, 6); h = rd.uniform(7, 16) * (1 - f / 7); a = rd.uniform(0, PI2); p = [np.array([x + math.cos(a) * 11 * (w - 0.5) + rd.uniform(-1, 1), 1 + h * math.sin(math.pi * w), z + math.sin(a) * 11 * (w - 0.5) + rd.uniform(-1, 1)]) for w in q]; L.append((p, 1.05))
    return g.pronto(_raios(g, L, rd))


@filme(10)
def eletrico_aura(k, t):
    g = Grade(36, 36, 36, True); f = k // 2; rd = np.random.default_rng(160 + f); L = []
    for j in range(6):
        a, y = rd.uniform(0, PI2), rd.uniform(3, 28); m = 6; q = np.linspace(0, 1, m); b = a + q * rd.uniform(1.2, 2.4) * rd.choice([-1, 1]); R = 14 + rd.uniform(-1.6, 1.6, m); L.append(([np.array([math.cos(x) * r_, y + 8 * w * rd.uniform(-0.4, 1) + rd.uniform(-1.4, 1.4), math.sin(x) * r_]) for x, r_, w in zip(b, R, q)], 1.15 if k % 2 == 0 else 0.8))
    return g.pronto(_raios(g, L, rd))


@filme(8)
def eletrico_corte(k, t):
    g = Grade(46, 34, 10); f = k // 2; rd = np.random.default_rng(170 + f); L = []; ini, fim = (-1.7, -1.5, -0.9, -0.1)[f], (0.3, 1.8, 1.85, 1.85)[f]
    for l in range(3): m = 11; b = np.linspace(ini, fim, m); R = 17.5 - 2.6 * l + rd.uniform(-1.9, 1.9, m); e = np.sin(math.pi * np.linspace(0.06, 0.94, m)); L.append((np.stack([np.sin(b) * R, np.cos(b) * R - 8, rd.uniform(-1.4, 1.4, m)], 1), (1.9 - 0.55 * l) * (1 - 0.18 * f)))
    return g.pronto(_raios(g, L, rd))


# ------------------------------------------------------------------ GELO: brota de uma vez, fica parado, trinca e estilhaça
def cristal(g, a, v, h, L, ponta=0.32):
    """Um cristal de seis lados, de ponta fina, do ponto a na direção v."""
    v = np.asarray(v, float); v = v / np.linalg.norm(v); w = np.cross(v, (0.31, 0.2, 0.93)); w /= np.linalg.norm(w); n = np.cross(v, w); X, Y, Z = g.x - a[0], g.y - a[1], g.z - a[2]; l = X * v[0] + Y * v[1] + Z * v[2]; p, q = X * w[0] + Y * w[1] + Z * w[2], X * n[0] + Y * n[1] + Z * n[2]; r = np.maximum(abs(p), 0.5 * abs(p) + 0.866 * abs(q)); u = l / max(0.1, h); larg = L * np.where(u < 1 - ponta, 0.82 + 0.18 * u / (1 - ponta), (1 - u) / ponta); m = (u >= 0) & (u <= 1) & (r <= np.maximum(larg, 0.4))
    face = np.where(p > 0.35 * L, 4, np.where(p < -0.35 * L, 2, 3)); face = np.where(u > 1 - 0.42 * ponta, 5, face); face = np.where((abs(p) > larg - 0.75) & (u < 1 - ponta), np.minimum(5, face + 1), face); return np.where(m, face, 0)


def _estilhaca(g, T, some, semente, para=(0, 0, 0), b=5.0, queda=10):
    """Quebra o que está pronto em blocos tortos que se afastam do meio, giram pouco e caem."""
    if some <= 0: return T
    d = nuvem(g, 0.2, 0, semente) * 6; ci = [np.floor((v + d) / b) for v in (g.x, g.y, g.z)]; N = np.zeros_like(T); P = np.argwhere(T > 0)
    if not len(P): return T
    c = np.stack([k[tuple(P.T)] for k in ci], 1); h = np.modf(abs(np.sin(c @ np.array([12.9, 78.2, 37.7])) * 43758.5))[0]; meio_ = (c + 0.5) * b; v = meio_ - np.array(para); v = v / np.maximum(1, np.linalg.norm(v, axis=1, keepdims=True)); vivo = h * 0.75 + 0.25 > entra(some, 1.8); ds = np.round(v * (13 * sai(some, 1.7) * (0.45 + h))[:, None] + np.array([0, -queda, 0]) * (some * some * (0.5 + h))[:, None]).astype(int)
    dentro = (abs(P - (meio_ - [g.x[0, 0, 0], g.y[0, 0, 0], g.z[0, 0, 0]])).max(1) < b * (0.95 - 0.5 * some)); Q = (P + ds)[vivo & dentro]; o = ((Q >= 0) & (Q < np.array(T.shape))).all(1); Q = Q[o]; N[tuple(Q.T)] = T[tuple(P[vivo & dentro][o].T)]; return N


@filme(16)
def gelo_batida(k, t):
    g = Grade(46, 42, 46); T = np.zeros(g.d, np.uint8); rd = np.random.default_rng(32)
    for j, v in enumerate(lados(15, 33, 0.25)):
        s = pula(entre(t, 0.01 * (j % 5), 0.16 + 0.01 * (j % 5))); h = rd.uniform(11, 20) * s; C = cristal(g, v * 1.5, v, h, rd.uniform(2.4, 3.6) * min(1, s), 0.55) if h > 1.5 else 0; T = np.where((C > 0) & (T < C), C, T)
    mi, _ = bolas(g, [(0, 0, 0)], [8 * (1 - entre(t, 0.04, 0.2))], [1]); T = np.where(mi > 0, 5, T); return g.pronto(_estilhaca(g, T, entre(t, 0.42, 1), 103, b=5.5))


@filme(18)
def gelo_coluna(k, t):
    g = Grade(38, 48, 38, True); T = np.zeros(g.d, np.uint8)
    for j, (R, h, L, a) in enumerate([(0, 45, 7, 0), (7, 30, 4.8, 0.4), (8, 25, 4.4, 1.7), (7.5, 34, 4.6, 2.9), (8, 21, 4.2, 4.1), (7, 28, 4.4, 5.3), (13, 13, 3, 1.0), (13, 15, 3, 3.5), (13, 12, 3, 4.9)]):
        s = pula(entre(t, 0.015 * j, 0.2 + 0.015 * j)); C = cristal(g, (math.cos(a) * R, -1, math.sin(a) * R), (math.cos(a) * 0.028 * R, 1, math.sin(a) * 0.028 * R), h * s, L * min(1, 0.4 + s), 0.42) if s > 0.05 else 0; T = np.where((C > 0), C, T)
    tr = entre(t, 0.46, 0.6); n = abs(nuvem(g, 0.16, 0, 104) - 0.5); T = np.where((T > 0) & (n < 0.018 + 0.02 * tr) & (tr > 0), 13 if tr < 1 else 5, T); nevoa, _ = bolas(g, [(math.cos(a) * (9 + 9 * sai(t * 2)), 2, math.sin(a) * (9 + 9 * sai(t * 2))) for a in np.arange(12) * PI2 / 12], [4.2 * min(1, t * 6) * (1 - 0.5 * t)] * 12, [1] * 12, 0.6); q = (nevoa > 0) & (nuvem(g, 0.4, t * 3, 105) > 0.25 + 0.7 * t)
    T = _estilhaca(g, T, entre(t, 0.6, 1), 106, (0, 14, 0), 6, 16); return g.pronto(np.where(T > 0, T, np.where(q, 11, 0)))


@filme(8)
def gelo_bola(k, t):
    g = Grade(18, 38, 18); a = t * PI2 / 6; T = np.zeros(g.d, np.uint8); C = cristal(g, (0, -11, 0), (0, 1, 0), 30, 4.1, 0.62); T = np.where(C > 0, C, T)
    for j in range(3): b = PI2 * j / 3 + a * 2; C = cristal(g, (math.cos(b) * 1.5, -2, math.sin(b) * 1.5), (math.cos(b) * 0.7, -1, math.sin(b) * 0.7), 12, 1.9, 0.6); T = np.where((C > 0) & (T == 0), C, T)
    rd = np.random.default_rng(34); n = 10; f = (np.arange(n) / n + t) % 1; b = rd.uniform(0, PI2, n); d, _ = bolas(g, np.stack([np.cos(b) * (2 + 4 * f), -7 - 12 * f, np.sin(b) * (2 + 4 * f)], 1), 1.5 * (1 - f) + 0.4, f); return g.pronto(np.where(T > 0, T, np.where(d > 0, 12, 0)))


@filme(18)
def gelo_onda(k, t):
    """Uma crista de cristais inclinados corre para +z, um atrás do outro."""
    g = Grade(46, 28, 40, True); T = np.zeros(g.d, np.uint8); rd = np.random.default_rng(35)
    for f in range(5):
        for j in range(4 + f % 2):
            x = (j - (3 + f % 2) / 2) * 9 + rd.uniform(-2, 2); z = -16 + 8 * f; s = pula(entre(t, 0.05 * f, 0.05 * f + 0.16)); h = (12 + 3.2 * f) * rd.uniform(0.75, 1.1) * (1 - 0.018 * abs(x)); L = rd.uniform(2.1, 3)
            if s < 0.05: continue
            C = cristal(g, (x, -1, z), (x * 0.012, 1, 0.55), h * s, L, 0.5); T = np.where(C > 0, C, T)
    ch = (g.y < 1.2) & (nuvem(g, 0.3, 0, 107) > 0.42) & (g.z < -18 + 44 * sai(t * 2.6)) & (abs(g.x) < 21); T = np.where((T == 0) & ch, 11, T); return g.pronto(_estilhaca(g, T, entre(t, 0.6, 1), 108, (0, 0, 0), 5.5, 9))


@filme(12)
def gelo_aura(k, t):
    """Cristais pequenos e flocos em volta, com névoa rente ao chão."""
    g = Grade(38, 34, 38, True); T = np.zeros(g.d, np.uint8); n = 8
    for j in range(n):
        a = PI2 * j / n + t * PI2 / n; y = 10 + 7 * math.sin(j * 2.3) + 1.5 * math.sin(t * PI2 + j); b = t * PI2 / 2 * (1 if j % 2 else -1) + j; C = cristal(g, (math.cos(a) * 15, y, math.sin(a) * 15), (0.35 * math.cos(b), 1, 0.35 * math.sin(b)), 8.5, 2.3); T = np.where(C > 0, C, T)
    m = 16; c = np.arange(m) * PI2 / m - t * PI2 / m; d, _ = bolas(g, np.stack([np.cos(c) * 13.5, 1.4 + 0.8 * np.sin(c * 4), np.sin(c) * 13.5], 1), np.full(m, 3.2), np.ones(m), 0.6); return g.pronto(np.where(T > 0, T, np.where((d > 0) & (nuvem(g, 0.45, 0, 109) > 0.48), 11, 0)))


@filme(12)
def gelo_corte(k, t):
    g = Grade(46, 34, 12); a = np.arctan2(g.x, g.y + 8); q = np.floor(a * 6); h = np.modf(abs(np.sin(q * 47.3) * 43758.5))[0]; e = abs((a * 6) % 1 - 0.5) * 2; d, u, f = _corte(k, min(1, t * 1.5), g, 4.2 * h * (1 - e) - 0.5, 17, 1.1, 8); T = np.where(d > 0, np.where(f < 0.16, 5, np.where((a * 6) % 1 < 0.5, 4, 3) - (f > 0.62)), 0); return g.pronto(_estilhaca(g, T, entre(t, 0.5, 1), 110, (0, -8, 0), 4.5, 6))


# ------------------------------------------------------------------ ESCURIDÃO: puxa para dentro; o miolo é breu e só a beira acende
def _breu(d, g, t, beira=0.3, semente=111):
    n = nuvem(g, 0.3, -t * 5, semente); v = abs(nuvem(g, 0.2, -t * 4, semente + 5) - 0.5); w = 0.035 + 0.05 * beira; return np.where(d > 0, np.where(v < w * 0.4, 5, np.where(v < w * 0.8, 4, np.where(v < w * 1.25, 3, 1 + (n > 0.56)))), 0)


def _garras(g, n, com, vai, R, grosso, torce, sobe, rd):
    d = g.vazio()
    for j in range(n):
        a = PI2 * j / n + rd.uniform(-0.2, 0.2); m = 9; q = np.linspace(com, vai, m); b = a + torce * q; p = np.stack([np.cos(b) * R * q, sobe * np.sin(q * math.pi) * rd.uniform(0.4, 1.3) + sobe * 0.2 * q, np.sin(b) * R * q], 1); e, _ = tubo(g, p, grosso * np.sin(math.pi * np.linspace(0.32, 0.98, m)) + 0.3); d = np.maximum(d, e)
    return d


@filme(16)
def escuridao_batida(k, t):
    """Tudo é sugado para um ponto, o ponto vira um olho de breu, e dele estouram garras."""
    g = Grade(46, 40, 46); rd = np.random.default_rng(36)
    if t < 0.2: s = 1 - t / 0.2; d = np.maximum(0, 1 - abs(g.q - (4 + 13 * s)) / 1.5) * ((np.sin(g.a * 4 + 9 * s + g.y * 0.35) + 0.5 * np.sin(g.y * 0.7 + g.a * 2)) > 0.85); mi, _ = bolas(g, [(0, 0, 0)], [4 + 7 * t], [1]); return g.pronto(np.where(mi > 0, np.where(mi < 0.22, 5, 1), np.where(d > 0, 4 - (d < 0.4), 0)))
    s = entre(t, 0.2, 1); R = 11.5 * (pula(s * 3) if s < 0.33 else 1) * (1 - entra(entre(s, 0.35, 0.95), 1.6)); n = nuvem(g, 0.24, -t * 6, 112); b = np.maximum(0, 1 - g.q / np.maximum(0.6, R * (0.72 + 0.6 * n))); f = _garras(g, 9, 0.25 + 0.6 * entra(s, 1.3), 0.25 + 0.8 * sai(s * 1.6), 21, 3.1 * (1 - 0.55 * s), 1.9 + 1.5 * s, 9, rd); T = _breu(b, g, t, 0.42); return g.pronto(np.where(rala(g, entre(s, 0.5, 1), 0.32, -t * 3), np.where(T > 0, T, _breu(f, g, t, 0.8)), 0))


@filme(18)
def escuridao_coluna(k, t):
    """Uma coluna de breu sobe do chão e se abre em mãos compridas."""
    g = Grade(40, 48, 40, True); y = g.y; s = sai(t * 2.4, 2); alto = 42 * s; some = entre(t, 0.55, 1); n = nuvem(g, 0.2, -t * 10, 113); u = np.clip(y / max(1, alto), 0, 1); R = (6.4 + 7 * np.exp(-y / 4.5)) * (1 - 0.35 * u) * (0.62 + 0.75 * n) * (1 - 0.6 * some); cx, cz = 1.8 * np.sin(y * 0.17 - t * 7), 1.8 * np.cos(y * 0.2 - t * 6); d = np.where(y < alto, np.maximum(0, 1 - np.hypot(g.x - cx, g.z - cz) / np.maximum(0.6, R)), 0); rd = np.random.default_rng(37)
    for j in range(6):
        a = PI2 * j / 6 + 0.4; q = np.linspace(0, 1, 8); ab = pula(entre(t, 0.22, 0.42)) * (1 - 0.4 * some); y0 = min(alto, 22 + 2.6 * j); p = np.stack([np.cos(a + q * 0.8) * (3 + 14 * ab * q), y0 + 9 * np.sin(q * 2.6) * ab - 7 * q * q * ab, np.sin(a + q * 0.8) * (3 + 14 * ab * q)], 1); e, _ = tubo(g, p, np.linspace(2.9, 0.5, 8)); d = np.maximum(d, e if ab > 0.05 else 0)
        if ab > 0.4:
            for z in (-0.5, 0, 0.5): e, _ = tubo(g, [p[-1], p[-1] + (math.cos(a + 0.8 + z) * 4.5, -3.2, math.sin(a + 0.8 + z) * 4.5)], [0.95, 0.35]); d = np.maximum(d, e * 0.3)
    return g.pronto(np.where(rala(g, some, 0.28, t * 6), _breu(d, g, t, 0.45), 0))


@filme(8)
def escuridao_bola(k, t):
    g = Grade(26, 34, 26); y = g.y - 6; q = np.sqrt(g.x ** 2 + y ** 2 + g.z ** 2); braco = np.cos(2 * g.a - 0.55 * g.r + t * PI2); disco = (abs(y - 0.12 * g.x) < 1.1) & (g.r > 7.5) & (g.r < 12.6) & (braco > 0.1); n = 0.6 * ruido(g.x * 0.3, y * 0.3 + t * 16 * 0.3 * 3.334, g.z * 0.3, 114) + 0.2; cauda = np.where((y < 0) & (y > -20), 1 - g.r / np.maximum(0.5, 6.4 * (1 + y / 21) * (0.4 + n)), 0); bola_ = np.where(q < 7.2, 1 - q / 7.2, 0); T = np.where(bola_ > 0, np.where(n > 0.66, 2, 1), _breu(np.maximum(0, cauda), g, 0, 0.7)); T = np.where((q < 6.4) & (np.hypot(g.x, y) < 2.6) & (abs(g.z) > 5), 5, T); return g.pronto(np.where(disco & (T == 0), np.where(braco > 0.7, 5, 4), T))


@filme(16)
def escuridao_onda(k, t):
    """A sombra corre rente ao chão e levanta garras."""
    g = Grade(50, 24, 38, True); vai = sai(t * 1.7, 1.7); n = nuvem(g, 0.2, 0, 115); frente = -18 + 38 * vai; some = entre(t, 0.55, 1); poca = (g.y < 1.6) & (g.z < frente + 7 * (n - 0.5) * 2) & (abs(g.x) < 22 - 5 * (n - 0.5) * 2) & (g.z > -18 + 30 * entra(some)); d = np.where(poca, 0.3 + 0.7 * np.clip((frente - g.z) / 8, 0, 1), 0); T = np.where(d > 0, np.where(d < 0.4 + 0.1 * n, 5, np.where(d < 0.5, 3, 1 + (n > 0.62))), 0); rd = np.random.default_rng(38)
    for j in range(8):
        x, z = -19 + 5.4 * j + rd.uniform(-2, 2), rd.uniform(-10, 15); s = pula(entre(vai, (z + 18) / 38 - 0.02, (z + 18) / 38 + 0.2)) * (1 - entra(some, 1.5)); h = rd.uniform(13, 21) * s
        if h < 2: continue
        q = np.linspace(0, 1, 7); p = np.stack([x + 2 * np.sin(q * 4 + j), h * q, z + 6.5 * q ** 2.4 * s], 1); e, _ = tubo(g, p, np.linspace(3, 0.4, 7)); T = np.where(e > 0, _breu(e, g, t, 0.55), T)
    return g.pronto(np.where(rala(g, some * 0.8, 0.3), T, 0))


@filme(12)
def escuridao_aura(k, t):
    g = Grade(38, 36, 38, True); d = g.vazio()
    for j in range(7):
        a = PI2 * j / 7; f = (j * 0.37 + t) % 1; q = np.linspace(0, 1, 9); al = 30 * np.clip(q * 1.0, 0, 1); b = a + 1.3 * q + t * PI2 / 7; R = 14 - 5 * q ** 2 + 1.6 * np.sin(q * 9 - t * PI2 + j); w = 2.7 * np.sin(math.pi * np.clip(q * 0.8 + 0.2, 0, 1)) * (0.65 + 0.35 * np.cos(q * 8 - t * PI2 + j)); e, _ = tubo(g, np.stack([np.cos(b) * R, al * (0.7 + 0.3 * math.sin(j)), np.sin(b) * R], 1), w + 0.2); d = np.maximum(d, e)
    n = nuvem(g, 0.42, 0, 116); return g.pronto(np.where(d > 0, np.where(n > 0.72, 4, np.where(n > 0.62, 3, 1 + (n > 0.45))), 0))


@filme(10)
def escuridao_corte(k, t):
    g = Grade(48, 34, 10); n = nuvem(g, 0.42, -t * 5, 117); d, u, f = _corte(k, t, g, 4 * (n - 0.5), 17.5, 1.2, 9 + 5 * (n - 0.5)); T = np.where(d > 0, np.where(f < 0.13, 5, np.where(f < 0.24, 4, np.where(f > 0.84, 3, 1 + (n > 0.62)))), 0); return g.pronto(np.where(rala(g, entre(t, 0.35, 1), 0.34, -t * 4), T, 0))


# ------------------------------------------------------------------ NEUTRO: a pancada seca: estrela, anel de choque e poeira
@filme(12)
def neutro_batida(k, t):
    g = Grade(46, 32, 46); T = np.zeros(g.d, np.uint8); rd = np.random.default_rng(39); s = sai(t * 2.2, 2.6); some = entre(t, 0.25, 0.85)
    for j in range(12):
        a = PI2 * j / 12 + 0.1 * (j % 3); R = (22 if j % 2 == 0 else 15) * s; v = np.array([math.cos(a), 0.5 if j % 2 else 0.0, math.sin(a)]); com = 21 * entra(some, 1.4) if j % 2 == 0 else 14.5 * some
        if R - com < 1: continue
        e, u = tubo(g, [v * com, v * (com + (R - com) * 0.3), v * R], [0.5 + 1.0 * some, 2.7 * (1 - some * 0.8), 0.3]); T = np.where(e > 0, np.where((e > 0.45) | (j % 2 == 0), 5, 3), T)
    R = 5 + 17 * sai(t * 1.3, 2); anel = np.hypot(g.r - R, g.y * 1.2) < 1.9 * (1 - t) + 0.3; T = np.where(anel & (T == 0) & (np.sin(g.a * 9 + 3 * np.sin(g.a * 2)) > -0.7 + 1.5 * t), 4, T); mi, _ = bolas(g, [(0, 0, 0)], [7.5 * (1 - entre(t, 0.05, 0.3))], [1]); T = np.where(mi > 0, np.where(nuvem(g, 0.45, k, 88) > 0.55, 4, 5), T)
    m = 9; v = lados(m, 40, -0.35, 0.4); P = poeira(g, v * (6 + 13 * sai(t * 1.6)), np.full(m, 3.4 * min(1, t * 6) * (1 - 0.4 * t)), entre(t, 0.1, 0.9)); return g.pronto(np.where(T > 0, T, P))


@filme(14)
def neutro_coluna(k, t):
    """O baque no chão: anéis de poeira que sobem e riscos de ar."""
    g = Grade(46, 40, 46, True); rd = np.random.default_rng(41); T = np.zeros(g.d, np.uint8); m = 22; a = np.arange(m) * PI2 / m; f = rd.uniform(0.7, 1.1, m); R = 5 + 15 * sai(t * 1.5, 2.2); P = poeira(g, np.stack([np.cos(a) * R * f, 2 + 8 * f * sai(t * 1.2) * (np.arange(m) % 2), np.sin(a) * R * f], 1), 5.2 * min(1, 0.4 + 4 * t) * (1 - 0.45 * t) * np.ones(m), entre(t, 0.2, 1))
    for j in range(9):
        b = PI2 * j / 9 + 0.2; h = 36 * sai(t * 2 * rd.uniform(0.8, 1.2)); com = 34 * entra(entre(t, 0.12, 0.75), 1.3); r_ = 7 + 3 * (j % 3)
        if h - com > 2: e, _ = tubo(g, [(math.cos(b) * r_, com, math.sin(b) * r_), (math.cos(b) * (r_ + 1), h, math.sin(b) * (r_ + 1))], [1.5, 0.5]); T = np.where(e > 0, 5, T)
    return g.pronto(np.where(T > 0, T, P))


@filme(8)
def neutro_bola(k, t):
    """Ar batido: a ponta redonda, aberta atrás, com anéis que ficam."""
    g = Grade(24, 34, 24); y = g.y - 6; q = np.sqrt(g.x ** 2 + (y * 0.9) ** 2 + g.z ** 2); casca = (q < 9) & (q > 7) & (y > 2.4 + 1.6 * np.sin(g.a * 4 + t * PI2)); T = np.where(casca, np.where(y > 6, 5, 4), 0); mi = np.hypot(g.r * 1.2, np.where(y > 0, y, y * 0.42)) < 4.4; T = np.where(mi, np.where(y > -3, 5, 4), T)
    for l in range(3): f = (l / 3 + t) % 1; an = np.hypot(g.r - (8.5 - 5.5 * f), y + 3 + 17 * f) < 1.3 * (1 - 0.5 * f); T = np.where(an & (T == 0), np.where(f < 0.4, 4, 3), T)
    return g.pronto(T)


@filme(16)
def neutro_onda(k, t):
    g = Grade(50, 22, 34, True); rd = np.random.default_rng(42); m = 26; x = rd.uniform(-22, 22, m); f = rd.uniform(0.6, 1.1, m); z = -14 + 28 * sai(t * 1.3 * f.mean(), 1.8) * f; y = 2 + 10 * rd.random(m) * np.sin(math.pi * min(1, t * 1.2)); P = poeira(g, np.stack([x, y, z], 1), 5 * min(1, 0.3 + 4 * t) * (1 - 0.4 * t) * np.ones(m), entre(t, 0.25, 1)); arco = (abs(g.z - (-14 + 32 * sai(t * 1.5, 1.8)) + (g.x / 9) ** 2 * 0.9) < 1.6 * (1 - t) + 0.2) & (g.y < 13 * (1 - t) * (1 - (g.x / 24) ** 2)); return g.pronto(np.where(arco, 5, P))


@filme(10)
def neutro_aura(k, t):
    """Riscos de força subindo em volta do corpo."""
    g = Grade(34, 38, 34, True); T = np.zeros(g.d, np.uint8); n = 16
    for j in range(n):
        f = (j * 0.618 + t) % 1; a = PI2 * j / n; R = 12.5 + 1.8 * math.sin(j * 2.2); c = 9 * math.sin(math.pi * f) + 1; y = -4 + 38 * f; e, u = tubo(g, [(math.cos(a) * R, y, math.sin(a) * R), (math.cos(a) * R * 0.94, y + c, math.sin(a) * R * 0.94)], [1.5 * math.sin(math.pi * f) + 0.3, 0.4]); T = np.where(e > 0, np.where(u > 0.55, 5, 4), T)
    return g.pronto(T)


@filme(8)
def neutro_corte(k, t):
    g = Grade(48, 34, 10); d, u, f = _corte(k, t, g, 0, 20, 1.0, 7.4); T = np.where(d > 0, np.where(f < 0.3, 5, np.where(f < 0.62, 4, 3)) - (u < 0.3), 0); return g.pronto(np.where(rala(g, entre(t, 0.5, 1), 0.3), T, 0))


# ------------------------------------------------------------------ LUZ (ouro): raios que abrem devagar, estrela de quatro pontas
@filme(14)
def luz_batida(k, t):
    g = Grade(46, 46, 46); T = np.zeros(g.d, np.uint8); s = sai(t * 1.8, 2.4); some = entre(t, 0.4, 1)
    for j, v in enumerate(lados(16, 43)):
        R = (22 if j % 2 else 15) * s; com = 20 * entra(some, 1.3) * (1 if j % 2 else 0.7)
        if R - com > 1.2: e, u = tubo(g, [v * (com + 1), v * (com + (R - com) * 0.45), v * R], [0.5, 1.9 * (1 - 0.7 * some), 0.3]); T = np.where(e > 0, np.where(e > 0.4, 5, 4 - (u > 0.7)), T)
    X, Y, Z = abs(g.x), abs(g.y), abs(g.z); L = 22 * pula(min(1, t * 3)) * (1 - entra(some, 1.4)); w = 4.8; cruz = ((np.hypot(Y, Z) < w * (1 - X / max(1, L))) | (np.hypot(X, Z) < w * (1 - Y / max(1, L))) | (np.hypot(X, Y) < w * (1 - Z / max(1, L)))); T = np.where(cruz & (L > 2), 5, T); R = 4 + 18 * sai(t * 1.2); an = (np.hypot(g.r - R, g.y) < 1.5 * (1 - t) + 0.3) & (np.sin(g.a * 12) > -0.6 + 1.4 * t); return g.pronto(np.where(an & (T == 0), 4, T))


@filme(18)
def luz_coluna(k, t):
    """Um facho de ouro cai do alto, com anéis e centelhas subindo por dentro."""
    g = Grade(32, 48, 32, True); y = g.y; s = sai(t * 3, 2); some = entre(t, 0.55, 1); R = 8.5 * s * (1 - 0.9 * entra(some, 1.4)); fio = np.sin(g.a * 8 + 1.5) ; casca = (abs(g.r - R) < 1.0) & (y > 48 * (1 - min(1, t * 6))) & (fio > -0.2 + 0.8 * some); T = np.where(casca, np.where(fio > 0.93, 5, 7), 0); mi = g.r < 2.4 * s * (1 - entre(t, 0.12, 0.5)); T = np.where(mi, 5, T)
    for l in range(3): f = (l / 3 + t * 1.5) % 1; an = np.hypot(g.r - (R + 3.5), y - 46 * f) < 1.2 * (1 - some); T = np.where(an, 4, T)
    rd = np.random.default_rng(44); n = 18; f = (rd.random(n) + t * 1.4) % 1; a = rd.uniform(0, PI2, n); d, _ = bolas(g, np.stack([np.cos(a) * 13, 46 * f, np.sin(a) * 13], 1), 1.7 * np.sin(math.pi * f) * (1 - some) + 0.01, f); T = np.where((d > 0) & (T == 0), 5, T); ch = (y < 1.4) & (abs(g.r - (6 + 10 * sai(t * 1.6))) < 1.5 * (1 - t) + 0.4); return g.pronto(np.where(ch, 5, T))


@filme(8)
def luz_bola(k, t):
    g = Grade(24, 34, 24); a = t * PI2 / 4; x, z = g.x * math.cos(a) - g.z * math.sin(a), g.x * math.sin(a) + g.z * math.cos(a); y = g.y - 6; X, Y, Z = abs(x), abs(y), abs(z); L = 11; w = 3.6; T = np.where((np.hypot(Y, Z) < w * (1 - X / L)) | (np.hypot(X, Z) < w * (1 - Y / L)) | (np.hypot(X, Y) < w * (1 - Z / L)), 5, 0); q = np.sqrt(x * x + y * y + z * z); T = np.where((q < 5) & (T == 0), 4, T)
    for l in range(7): f = (l / 7 + t) % 1; b = l * 2.4; p = (math.cos(b) * 3.4 * f, 2 - 20 * f, math.sin(b) * 3.4 * f); m = abs(g.x - p[0]) + abs(g.y - p[1]) + abs(g.z - p[2]) < 2.6 * (1 - f) + 0.6; T = np.where(m & (T == 0), 4 if l % 2 else 3, T)
    return g.pronto(T)


@filme(14)
def luz_onda(k, t):
    """Uma aurora: cortina de luz que anda e ondula."""
    g = Grade(50, 28, 30, True); z0 = -11 + 22 * sai(t * 1.3, 1.6); s = pula(t * 2.4); some = entre(t, 0.5, 1); alto = 25 * s * np.clip(1 - (g.x / 25) ** 2, 0, 1) ** 0.5 * (0.75 + 0.3 * np.sin(g.x * 0.5 + 1)); d = abs(g.z - z0 - 3 * np.sin(g.x * 0.27 + t * 7)); fio = np.sin(g.x * 1.6 + 2 * np.sin(g.x * 0.4)); m = (d < 1.3) & (g.y < alto) & (fio > -0.5 + 1.4 * some); u = g.y / np.maximum(1, alto); return g.pronto(np.where(m, np.where(u < 0.3, 5, np.where(u < 0.65, 4, 3)), 0))


@filme(12)
def luz_aura(k, t):
    g = Grade(36, 38, 36, True); T = np.zeros(g.d, np.uint8); n = 13
    for j in range(n):
        f = (j * 0.618 + t) % 1; a = PI2 * j / n + 0.8 * f; R = 14 - 2 * f; L = 4.8 * math.sin(math.pi * f) + 0.4; X, Y, Z = abs(g.x - math.cos(a) * R), abs(g.y - 36 * f), abs(g.z - math.sin(a) * R); w = 1.35; m = (np.hypot(X, Z) < w * (1 - Y / L)) | (np.hypot(Y, Z) < w * (1 - X / (L * 0.6))) | (np.hypot(X, Y) < w * (1 - Z / (L * 0.6))); T = np.where(m, 5 if j % 2 else 4, T)
    an = (np.hypot(g.r - 15.5, g.y - 1.2) < 1.1) & (np.sin(g.a * 8 + t * PI2) > -0.4); return g.pronto(np.where(an & (T == 0), 4, T))


@filme(10)
def luz_corte(k, t):
    g = Grade(48, 34, 10); d, u, f = _corte(k, t, g, 0, 20, 1.2, 8.2); T = np.where(d > 0, np.where(f < 0.42, 5, np.where(np.sin(np.arctan2(g.x, g.y + 8) * 30) > 0, 4, 3)), 0); T = np.where(rala(g, entre(t, 0.4, 1), 0.36), T, 0); rd = np.random.default_rng(45)
    for j in range(9): b = -1.2 + 0.32 * j; q = 20 + 5 * t * rd.uniform(0.2, 1); L = 3.6 * math.sin(math.pi * entre(t, 0.1 + 0.05 * j, 0.65 + 0.04 * j)) + 0.01; X, Y, Z = abs(g.x - math.sin(b) * q), abs(g.y + 8 - math.cos(b) * q), abs(g.z); T = np.where(((X + Z < 1.1 * (1 - Y / L)) | (Y + Z < 1.1 * (1 - X / L))) & (L > 0.6), 5, T)
    return g.pronto(T)


# ------------------------------------------------------------------ VENENO: grosso, cheio de bolha que incha e estoura
def _gosma(d, g, t, bolha=None):
    n = nuvem(g, 0.3, t * 2, 118); T = np.where(d > 0, np.where(n > 0.66, 4, np.where(n > 0.46, 3, 2 - (n < 0.3))), 0); return T if bolha is None else np.where(bolha > 0, np.where(bolha > 0.62, 5, 4), T)


@filme(16)
def veneno_batida(k, t):
    g = Grade(44, 36, 44); rd = np.random.default_rng(46); n = 18; v = lados(n, 47, 0.35); f = rd.uniform(0.5, 1, n); s = sai(t * 1.5, 2.6); p = v * (17 * f * s)[:, None]; p[:, 1] += 6 * t * f - 22 * t * t * f; R = (5.6 - 2.4 * f) * (1 - 0.7 * entre(t, 0.5, 1)); d, _ = bolas(g, p, R, f)
    for q, r_ in zip(p, R): e, _ = tubo(g, [q * 0.35, q], [2.4 * (1 - entre(t, 0.12, 0.5)), r_ * 0.55]); d = np.maximum(d, e * 0.5)
    c, _ = bolas(g, [(0, 0, 0)], [9.5 * (1 - 0.8 * entre(t, 0.15, 0.7))], [1]); d = np.maximum(d, c); m = 12; w = lados(m, 48, 0.4); i = np.arange(m) / m; e = np.array([entre(t, 0.12 + 0.4 * x, 0.42 + 0.4 * x) for x in i]); b, _ = bolas(g, w * (8 + 8 * e)[:, None], 3.6 * np.sin(math.pi * np.clip(e, 0, 0.8)) + 0.01, e); return g.pronto(np.where(rala(g, entre(t, 0.55, 1), 0.3) | (b > 0), _gosma(d, g, t, b), 0))


@filme(18)
def veneno_coluna(k, t):
    g = Grade(34, 46, 34, True); y = g.y; s = sai(t * 2.3, 2); alto = 36 * s * (1 - 0.7 * entra(entre(t, 0.55, 1))); n = nuvem(g, 0.2, -t * 6, 119); u = np.clip(y / max(1, alto), 0, 1); R = (4.4 + 9 * np.exp(-y / 4) + 3.2 * np.sin(u * math.pi) ** 3) * (0.7 + 0.6 * n) * (1.05 - 0.3 * u); d = np.where(y < alto, np.maximum(0, 1 - g.r / R), 0); rd = np.random.default_rng(49); m = 20; f = (rd.random(m) + t * 1.4) % 1; a = rd.uniform(0, PI2, m); b, _ = bolas(g, np.stack([np.cos(a) * (6 + 7 * f), 2 + 40 * f * s, np.sin(a) * (6 + 7 * f)], 1), (3.1 * np.sin(math.pi * np.clip(f, 0, 0.85)) + 0.2) * (1 - entre(t, 0.7, 1)), f); return g.pronto(np.where(rala(g, entre(t, 0.6, 1), 0.3) | (b > 0), _gosma(d, g, t, b), 0))


@filme(8)
def veneno_bola(k, t):
    g = Grade(20, 34, 20); y = g.y - 7; inc = 1.2 * np.sin(g.a * 3 + y * 0.5 + t * PI2) * 0.7; d = np.maximum(0, 1 - np.sqrt(g.x ** 2 + y ** 2 + g.z ** 2) / (7.6 + inc)); rd = np.random.default_rng(50); n = 8; f = (np.arange(n) / n + t) % 1; a = rd.uniform(0, PI2, n); e, _ = bolas(g, np.stack([np.cos(a) * 3 * f, 0 - 18 * f, np.sin(a) * 3 * f], 1), 3.6 * (1 - f) + 0.5, f); b, _ = bolas(g, np.stack([np.cos(a + 1) * 6.5, 6 - 9 * f, np.sin(a + 1) * 6.5], 1), 2.4 * np.sin(math.pi * f), f); T = _gosma(np.maximum(d, e), g, 0, b); return g.pronto(T)


@filme(16)
def veneno_onda(k, t):
    g = Grade(48, 20, 34, True); vai = sai(t * 1.6, 1.7); n = nuvem(g, 0.17, 0, 120); some = entre(t, 0.55, 1); fr = -14 + 30 * vai; H = 7.5 * np.clip((fr - g.z) / 5, 0, 1) * (0.5 + n) * (1 - 0.75 * some) * np.clip(1 - (g.x / 24) ** 4, 0, 1); H = np.where(g.z > -16 + 22 * entra(some), H, 0); H += 4.5 * np.exp(-((g.z - fr + 3) / 2.6) ** 2) * (1 - some); d = np.where(g.y < H, 0.4, 0); rd = np.random.default_rng(51); m = 18; f = (rd.random(m) + t * 1.8) % 1; b, _ = bolas(g, np.stack([rd.uniform(-20, 20, m), 3 + 13 * f, -13 + rd.random(m) * (fr + 13)], 1), (3.2 * np.sin(math.pi * np.clip(f, 0, 0.85))) * (1 - some) + 0.01, f); return g.pronto(_gosma(d, g, t, b))


@filme(12)
def veneno_aura(k, t):
    g = Grade(36, 34, 36, True); rd = np.random.default_rng(52); n = 18; f = (np.arange(n) * 0.618 + t) % 1; a = rd.uniform(0, PI2, n); R = 13 + rd.uniform(-1.5, 1.5, n) + 1.2 * np.sin(f * 9); b, _ = bolas(g, np.stack([np.cos(a) * R, 1 + 30 * f, np.sin(a) * R], 1), 3.1 * np.sin(math.pi * np.clip(f, 0, 0.88)) + 0.2, f); poca = (g.y < 1.5) & (abs(g.r - 13) < 3 * nuvem(g, 0.3, 0, 121)); return g.pronto(np.where(b > 0, np.where(b > 0.55, 5, np.where(b > 0.3, 4, 3)), np.where(poca, 2, 0)))


# ------------------------------------------------------------------ SOM: cascas que se afastam
@filme(14)
def som_batida(k, t):
    g = Grade(48, 36, 48); T = np.zeros(g.d, np.uint8)
    for l in range(3):
        s = entre(t, 0.13 * l, 0.62 + 0.13 * l)
        if 0 < s < 1: R = 4 + 19 * sai(s, 1.8); q = np.sqrt(g.x ** 2 + (g.y * 1.35) ** 2 + g.z ** 2); gom = np.sin(g.a * 6 + l) > -0.35 + 1.1 * s; m = (abs(q - R) < 1.3 * (1 - 0.5 * s)) & gom & (abs(np.sin(g.y * 0.42 + l)) > 0.25); T = np.where(m & (T == 0), 5 - l, T)
    mi, _ = bolas(g, [(0, 0, 0)], [6.5 * (1 - entre(t, 0.1, 0.4))], [1]); return g.pronto(np.where(mi > 0, 5, T))


@filme(8)
def som_bola(k, t):
    """Anéis de som em fila, do pequeno ao grande."""
    g = Grade(26, 32, 26); T = np.zeros(g.d, np.uint8)
    for l in range(4): f = (l + t) / 4; m = np.hypot(g.r - (2.5 + 8.8 * f), g.y - 15 + 29 * (1 - f)) < 1.25; T = np.where(m, 2 + round(3 * f), T)
    return g.pronto(T)


# ------------------------------------------------------------------ SOPROS: um cone que sai do bico (y = 0) e vai até quem leva (y = 56). Laço de 8 quadros
def _cone(t, f, R0=1.4, R1=11.5, passo=16, semente=130, torce=0.0):
    """Densidade de um jorro que anda para +y; o ruído se repete a cada `passo` cubinhos, então o laço não tem emenda."""
    g = Grade(28, 56, 28, True); y = g.y; u = y / 56; a = g.a + torce * y; R = (R0 + (R1 - R0) * u ** 0.85) * f; X, Z = np.cos(a) * g.r, np.sin(a) * g.r; yy = np.mod(y - t * passo, passo * 2); w = np.clip(yy / (passo * 2), 0, 1)
    def n(e, k): A = ruido(X * e, yy * e, Z * e, semente + k); B = ruido(X * e, (yy - passo * 2) * e, Z * e, semente + k); return A * (1 - w) + B * w
    m = 0.62 * n(0.2, 0) + 0.38 * n(0.42, 1); R = R * (1 + 0.22 * np.sin((y - t * passo) * PI2 / passo)) * np.clip((1.12 - u) / 0.3, 0.25, 1) ** 0.5; m = np.where(u > 0.8, m + 0.5 * (u - 0.8), m); return g, u, R, m


def _meio_passo(t): return t * 2


@filme(8)
def fogo_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 1.0); d = 1 - g.r / R; v = d > 0.12 + 2.6 * (n - 0.45) * (0.25 + u); c = 1.18 - 1.15 * u + 1.1 * (0.5 - n) + 0.35 * np.clip(d, 0, 1); return g.pronto(np.where(v & (d > 0), np.where(c > 1.16, 5, np.where(c > 0.86, 4, np.where(c > 0.52, 3, np.where(c > 0.28, 2, np.where(n > 0.46, 9, 0))))), 0))


@filme(8)
def agua_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 0.62, 2.2, 9, torce=0.05); d = 1 - g.r / R; v = d > 0.1 + 1.25 * (n - 0.5) * u * 1.4; c = n + 0.35 * d - 0.15 * u; T = np.where(v & (d > 0), np.where(c > 0.74, 5, np.where(c > 0.6, 4, np.where(c > 0.42, 3, 2))), 0); esp = (d > -0.7) & (d <= 0.05) & (n > 0.66) & (u > 0.3); return g.pronto(np.where((T == 0) & esp, 5, T))


@filme(8)
def ar_sopro(k, t):
    g, u, R, n = _cone(0, 1.05); h = np.cos(2 * g.a + g.y * 0.34 - t * PI2 * 2); casca = abs(g.r - R * 0.86) < 1.25 + 0.5 * u; m = casca & (h > 0.15 + 0.25 * u); mi = (g.r < R * 0.42) & (np.cos(3 * g.a - g.y * 0.5 + t * PI2 * 2) > 0.55) & (g.r > R * 0.25); return g.pronto(np.where(m, np.where(h > 0.85, 5, np.where(h > 0.5, 4, 6)), np.where(mi, 4, 0)))


@filme(8)
def terra_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 1.0); d = 1 - g.r / R; P = np.where((d > 0) & (n > 0.53 + 0.06 * u), np.where(n > 0.68, 5, np.where(n > 0.58, 4, 3)), 0); m = 22; rd = np.random.default_rng(131); f = (rd.random(m) + t) % 1; a = rd.uniform(0, PI2, m); q = rd.uniform(0.4, 1.1, m); R1 = (1.4 + 10 * f) * q; p = np.stack([np.cos(a) * R1, 56 * f, np.sin(a) * R1], 1); B = pedras(g, p, rd.uniform(1.6, 3.2, m) * np.minimum(1, f * 6), a + t * PI2, rd.normal(0, 1, (m, 3))); return g.pronto(np.where(B > 0, B, P))


@filme(8)
def eletrico_sopro(k, t):
    g = Grade(28, 56, 28, True); rd = np.random.default_rng(180 + k); L = []
    for j in range(4): a = rd.uniform(0, PI2); q = rd.uniform(1, 8); fim = np.array([math.cos(a) * q, 55, math.sin(a) * q]); p = raio((0, 0, 0), fim, 9, 5.5, rd); L.append((p, 1.7 if j < 2 else 1.0)); q = p[rd.integers(3, 7)]; L.append((raio(q, q + np.array([rd.uniform(-8, 8), 14, rd.uniform(-8, 8)]), 4, 3, rd), 0.8))
    return g.pronto(_raios(g, L, rd))


@filme(8)
def gelo_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 1.0); d = 1 - g.r / R; P = np.where((d > 0) & (n > 0.6), np.where(n > 0.68, 12, 11), 0); T = np.zeros(g.d, np.uint8); rd = np.random.default_rng(132); m = 13
    for j in range(m):
        f = (j / m + t) % 1; a = j * 2.4; q = rd.uniform(0.15, 0.8); R1 = (1.2 + 10 * f) * q; v = np.array([math.cos(a) * 0.2 * q, 1, math.sin(a) * 0.2 * q]); C = cristal(g, (math.cos(a) * R1, 56 * f - 4, math.sin(a) * R1), v, 9 * min(1, f * 5 + 0.3), 1.9, 0.6); T = np.where(C > 0, C, T)
    return g.pronto(np.where(T > 0, T, P))


@filme(8)
def escuridao_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 1.0, torce=0.06); d = 1 - g.r / R; v = d > 0.1 + 1.5 * (n - 0.45) * (0.5 + u); T = np.where(v & (d > 0), np.where(n > 0.6, 4, np.where(n > 0.53, 3, 1 + (n > 0.4))), 0); return g.pronto(np.where((T > 0) & (n > 0.66), 5, T))


@filme(8)
def veneno_sopro(k, t):
    g, u, R, n = _cone(_meio_passo(t), 1.0); d = 1 - g.r / R; T = np.where((d > 0) & (n > 0.46 + 0.05 * u), np.where(n > 0.66, 4, np.where(n > 0.55, 3, 2)), 0); rd = np.random.default_rng(133); m = 18; f = (rd.random(m) + t) % 1; a = rd.uniform(0, PI2, m); b, _ = bolas(g, np.stack([np.cos(a) * (1 + 10 * f), 56 * f, np.sin(a) * (1 + 10 * f)], 1), 3 * np.sin(math.pi * np.clip(f, 0, 0.9)) + 0.3, f); return g.pronto(np.where(b > 0, np.where(b > 0.6, 5, 4), T))


@filme(8)
def planta_sopro(k, t):
    """Folhas e pólen num rodopio."""
    g = Grade(28, 56, 28, True); rd = np.random.default_rng(134); T = np.zeros(g.d, np.uint8); m = 26
    for j in range(m):
        f = (j / m + t) % 1; a = j * 2.4 + 5 * f; R1 = 1.5 + 9.5 * f * rd.uniform(0.4, 1); p = np.array([[math.cos(a) * R1, 56 * f, math.sin(a) * R1]]); v = np.array([[-math.sin(a) * 0.8, 0.7, math.cos(a) * 0.8]]); F = folhas(g, p, v, 7.5 * min(1, f * 5 + 0.2)); T = np.where(F > 0, F, T)
    return g.pronto(T)


@filme(8)
def luz_sopro(k, t):
    g = Grade(28, 56, 28, True); u = g.y / 56; R = 1.4 + 8 * u ** 0.8; fio = np.cos(5 * g.a + t * PI2) ; m = (abs(g.r - R) < 1.0) & (fio > 0.35); n = np.cos((g.y - t * 28) * PI2 / 28); mi = g.r < 1.6 + 1.4 * u; T = np.where(mi, 5, np.where(m, np.where(n > 0, 5, 4), 0)); an = (abs(np.mod(g.y - t * 28, 28) - 14) < 1.2) & (abs(g.r - R - 1.5) < 1.2); return g.pronto(np.where(an & (T == 0), 3, T))


# ------------------------------------------------------------------ FEIXES: um gomo de 24 cubinhos que emenda no próximo; o desenho repete quantos couberem
def _gomo(t, voltas, n_fios, larg, R, sentido=1):
    g = Grade(17, 24, 17, True); q = g.y * PI2 / 24; h = np.cos(n_fios * g.a - voltas * q * sentido + t * PI2); return g, h, abs(g.r - R) < larg


@filme(6)
def fogo_feixe(k, t):
    g, h, casca = _gomo(t, 1, 2, 1.3, 5.6); n = nuvem(g, 0.0001, 0, 135); pul = 3.6 + 0.8 * np.cos(g.y * PI2 / 12 - t * PI2); T = np.where(g.r < pul * 0.62, 5, np.where(g.r < pul, 4, 0)); return g.pronto(np.where(casca & (h > 0.35), np.where(h > 0.75, 3, 2), T))


@filme(6)
def agua_feixe(k, t):
    g, h, casca = _gomo(t, 1, 3, 1.4, 4.6); T = np.where(g.r < 3.4, np.where(np.cos(3 * g.a - g.y * PI2 / 24 + t * PI2) > 0.3, 4, 3), 0); T = np.where(casca & (h > 0.1), np.where(h > 0.7, 5, 2 + (h > 0.4)), T); return g.pronto(T)


@filme(6)
def luz_feixe(k, t):
    g, h, casca = _gomo(t, 1, 2, 1.1, 6.3); T = np.where(g.r < 2.6, 5, np.where(g.r < 3.7, 4, 0)); an = (abs(g.y - 24 * t - 0) < 1.4) & (abs(g.r - 5.2) < 1.2); return g.pronto(np.where(an, 5, np.where(casca & (h > 0.5), 3, T)))


@filme(6)
def eletrico_feixe(k, t):
    g = Grade(17, 24, 17, True); rd = np.random.default_rng(190 + k); L = []
    for j in range(3): m = raio((0, -0.5, 0), (0, 24.5, 0), 6, 5.0, rd); L.append((m, 1.9 if j == 0 else 1.0))
    return g.pronto(_raios(g, L, rd))


@filme(6)
def gelo_feixe(k, t):
    g, h, casca = _gomo(t, 1, 2, 1.2, 5.6); f = np.maximum(abs(g.x), 0.5 * abs(g.x) + 0.866 * abs(g.z)); T = np.where(f < 3.4, np.where(g.x > 1, 5, np.where(g.x < -1, 3, 4)), 0); return g.pronto(np.where(casca & (h > 0.6) & (np.sin(g.y * PI2 / 6) > -0.2), 12, T))


@filme(6)
def escuridao_feixe(k, t):
    g, h, casca = _gomo(t, 1, 3, 1.5, 4.9); T = np.where(g.r < 3.6, 1, 0); T = np.where((g.r < 3.6) & (np.cos(2 * g.a + 2 * g.y * PI2 / 24 - t * PI2) > 0.72), 4, T); return g.pronto(np.where(casca & (h > 0.35), np.where(h > 0.85, 5, 3 - (h < 0.6)), T))


@filme(6)
def planta_feixe(k, t):
    """Cipó trançado, com espinho."""
    g, h, casca = _gomo(0, 1, 3, 1.9, 3.0); q = g.y * PI2 / 24; T = np.where(casca & (h > -0.15), np.where(h > 0.72, 4, np.where(h > 0.2, 3, 2)), 0); e = (g.r > 4.6) & (g.r < 8) & (np.mod(g.y, 8) < 2.6 - 0.36 * (g.r - 4.6)) & (np.cos(g.a - np.floor(g.y / 8) * 2.1) > 0.94); return g.pronto(np.where(e & (T == 0), 5, T))


# ------------------------------------------------------------------ os que valem para qualquer elemento
@filme(12)
def anel(k, t):
    """A onda de choque no chão: um aro que levanta, corre para fora e se parte."""
    g = Grade(56, 9, 56, True); s = sai(t * 1.05, 1.9); R = 5 + 21.5 * s; n = nuvem(g, 0.24, 0, 140); H = (7.5 * (1 - s) + 1.4) * (0.5 + n); d = abs(g.r - R + 1.5 * (n - 0.5)); larg = 2.6 * (1 - 0.55 * s); T = np.where((d < larg) & (g.y < H * (1 - (d / np.maximum(0.2, larg)) ** 2) + 0.6), np.where(g.y > H * 0.6, 5, np.where(g.r > R, 4, 3)), 0); return g.pronto(np.where(rala(g, entre(t, 0.35, 1), 0.3), T, 0))


@filme(22)
def nuvem_solta(k, t):
    """Um tufo de fumaça que cresce, rola e se desmancha em fiapos."""
    g = Grade(44, 38, 44); m = 15; v = lados(m, 141, -0.4); rd = np.random.default_rng(142); f = rd.uniform(0.55, 1, m); R = 4 + 11 * sai(t * 1.3, 2); P = v * (R * f)[:, None]; P[:, 1] = P[:, 1] * 0.6 + 7 * t; tam = (4.2 + 5.5 * sai(t * 1.6)) * f * (1 - 0.45 * entre(t, 0.5, 1)); n = nuvem(g, 0.27, t * 5, 143); d, _ = bolas(g, P, tam, np.ones(m)); some = entre(t, 0.42, 1); T = np.where((d > 0.02 + 0.3 * n) & (n > 0.15 + 0.75 * some), np.where(g.y - 7 * t > 5 + 8 * (n - 0.5), 5, np.where(n > 0.52, 4, np.where(g.y - 7 * t < -5, 2, 3))), 0); return g.pronto(T)


@filme(20)
def escudo(k, t):
    """Placas de seis lados fecham uma redoma, de baixo para cima; um brilho corre por elas e a redoma se abre em cacos."""
    g = Grade(46, 44, 46, True); q = np.sqrt(g.x ** 2 + (g.y * 1.02) ** 2 + g.z ** 2); casca = abs(q - 20.5) < 1.05; el = np.arcsin(np.clip(g.y / np.maximum(1, q), 0, 1)); fila = np.floor(el / 0.33); larg = np.array([10, 9, 7, 5, 1])[np.clip(fila, 0, 4).astype(int)]; az = np.mod(g.a / PI2 + 0.5 * (fila % 2) / larg, 1) * larg; dx = abs(az % 1 - 0.5) * 2 * (PI2 / larg / 2) * 20.5 * np.cos(el); dy = abs((el / 0.33) % 1 - 0.5) * 0.33 * 20.5
    beira = np.minimum(3.38 - dy, np.maximum(0, (PI2 / larg / 2) * 20.5 * np.cos(el) - dx)); chega = 0.05 * fila + 0.02 * np.floor(az) % 0.1; s = np.clip((t - chega) / 0.1, 0, 1); lugar = (beira > 0.55 + 3 * (1 - s)) & (s > 0); luz = np.exp(-((g.y - 48 * (t - 0.28) * 2.6 + 4) / 4.2) ** 2); borda = beira < 1.75; some = entre(t, 0.7, 1); T = np.where(casca & lugar, np.where(borda, np.where(luz > 0.3, 5, 4), np.where(luz > 0.42, 5, 6)), 0); h = np.modf(abs(np.sin(fila * 12.9 + np.floor(az) * 78.2) * 43758.5))[0]; return g.pronto(np.where(h > some * 1.05 - 0.02, T, 0))


@filme(16)
def laco(k, t):
    """Três voltas de corda sobem do chão rodando e apertam."""
    g = Grade(42, 40, 42, True); T = np.zeros(g.d, np.uint8); s = sai(t * 2.6, 2); some = entre(t, 0.8, 1); m = 34; q = np.linspace(0, 1, m) * s
    for l in range(2): a = q * PI2 * 1.6 + l * math.pi + 3 * (1 - s); R = 18.5 - 6 * entre(t, 0.2, 0.5) * np.ones(m) + 0.8 * np.sin(a * 3 + t * 20) * (1 - s); p = np.stack([np.cos(a) * R, 3 + 29 * q, np.sin(a) * R], 1); d, h = tubo(g, p, np.full(m, 1.7)); T = np.where(d > 0, np.where(np.sin(h * 90 - t * 30) > 0.86, 5, np.where(d > 0.4, 4, 3)), T)
    return g.pronto(np.where(rala(g, some, 0.4), T, 0))


@filme(16)
def cipoal(k, t):
    """O mesmo, com cipó de verdade: folha e espinho."""
    g = Grade(44, 42, 44, True); T = np.zeros(g.d, np.uint8); s = sai(t * 2.6, 2); some = entre(t, 0.8, 1); m = 30; q = np.linspace(0, 1, m) * s
    for l in range(3):
        a = q * PI2 * 1.5 + l * PI2 / 3 + 2 * (1 - s); R = 17.5 - 5.5 * entre(t, 0.2, 0.5) + 1.5 * np.sin(q * 11 + l); p = np.stack([np.cos(a) * R, 31 * q ** 0.9, np.sin(a) * R], 1); z = cipo_(g, p, np.linspace(2.5, 1.1, m), 3.2, l); T = np.where(z > 0, z, T); j = np.arange(4 + l, m, 7); v = np.stack([np.cos(a[j]), np.full(len(j), 0.5), np.sin(a[j])], 1); F = folhas(g, p[j], v, 8 * np.clip(s * 2 - q[j] * 1.2, 0, 1)); T = np.where((T == 0) & (F > 0), F, T)
    return g.pronto(np.where(rala(g, some, 0.4), T, 0))


@filme(18)
def cura(k, t):
    """Duas fitas de luz sobem trançando em volta do corpo, com cruzes de brilho."""
    g = Grade(38, 44, 38, True); T = np.zeros(g.d, np.uint8); s = sai(t * 1.5, 1.7); com = entra(entre(t, 0.35, 1), 1.3); m = 30; q = np.linspace(com, max(com + 0.02, s), m)
    if s - com > 0.04:
        for l in range(2): a = q * PI2 * 1.6 + l * math.pi; R = 15.5 - 5 * q; w = 2.0 * np.sin(math.pi * np.linspace(0.08, 0.92, m)); d, h = tubo(g, np.stack([np.cos(a) * R, 41 * q, np.sin(a) * R], 1), w); T = np.where(d > 0, np.where(d > 0.4, 5, np.where(h > 0.5, 4, 3)), T)
    for j in range(12):
        f = entre(t, 0.05 * j, 0.05 * j + 0.42); L = 3.3 * math.sin(math.pi * f)
        if L < 0.6: continue
        a = j * 2.4; X, Y, Z = abs(g.x - math.cos(a) * (12 + j % 3 * 2)), abs(g.y - 4 - 2.6 * j - 8 * f), abs(g.z - math.sin(a) * (12 + j % 3 * 2)); T = np.where(((X < 0.8) & (Z < 0.8) & (Y < L)) | ((Y < 0.8) & (Z < 0.8) & (X < L)) | ((Y < 0.8) & (X < 0.8) & (Z < L)), 5, T)
    return g.pronto(T)


@filme(16)
def forca(k, t):
    """Setas que sobem em caracol em volta dele, cada uma no seu tempo e com um risco atrás. Para fraqueza, o mesmo de cabeça para baixo."""
    g = Grade(40, 46, 40, True); T = np.zeros(g.d, np.uint8); casca = abs(g.r - 17) < 1.15
    for j in range(9):
        f = entre(t, 0.055 * j, 0.055 * j + 0.5)
        if not 0 < f < 1: continue
        az = np.mod(g.a / PI2 - 0.382 * j - 0.12 * f + 0.5, 1) - 0.5; dx = abs(az) * PI2 * 17; v = math.sin(math.pi * f) ** 0.6; y = 2 + 38 * sai(f, 1.7); b = g.y - y + dx
        for desce, larga in ((0, 5.2), (4.2, 3.6)):
            T = np.where(casca & (T == 0) & (abs(b + desce) < 1.7 * v) & (dx < larga * v), np.where(b + desce > 0.75 * v, 5, 4 if desce == 0 else 3), T)
        T = np.where(casca & (T == 0) & (dx < 0.8) & (g.y < y - 7) & (g.y > y - 7 - 15 * v), np.where(g.y > y - 12, 4, 3), T)
    return g.pronto(T)


@filme(10)
def junta(k, t):
    """A força se juntando: riscos em espiral que correm para o meio. Laço."""
    g = Grade(40, 40, 40); T = np.zeros(g.d, np.uint8)
    for j, v in enumerate(lados(16, 144)):
        f = (j * 0.618 + t) % 1; w = np.cross(v, (0.2, 1, 0.1)); w /= np.linalg.norm(w); q = np.linspace(f, min(1, f + 0.2), 5); R = 19.5 * (1 - q) ** 0.8; b = 2.2 * q; p = (v[None] * np.cos(b)[:, None] + w[None] * np.sin(b)[:, None]) * R[:, None]; d, h = tubo(g, p, np.linspace(0.4, 1.3, 5) * math.sin(math.pi * min(1, f * 1.1 + 0.08)) + 0.05); T = np.where(d > 0, np.where(h > 0.6, 5, np.where(h > 0.3, 4, 3)), T)
    return g.pronto(T)


@filme(7)
def pingo(k, t):
    """O respingo de uma gota: coroa de um instante."""
    g = Grade(16, 9, 16, True); T = np.zeros(g.d, np.uint8); R = 1.5 + 5.5 * sai(t * 1.2); m = (np.hypot(g.r - R, g.y) < 1.2 * (1 - 0.6 * t)); T = np.where(m & (np.sin(g.a * 5) > -0.6 + t), 4, T); a = np.arange(5) * PI2 / 5; d, _ = bolas(g, np.stack([np.cos(a) * R, 1 + 6 * math.sin(math.pi * min(1, t * 1.1)) * np.ones(5), np.sin(a) * R], 1), np.full(5, 1.1 * (1 - 0.5 * t)), np.ones(5)); return g.pronto(np.where(d > 0, 5, T))


@filme(14)
def flama(k, t):
    """Uma língua de fogo sozinha, que lambe e apaga no fim: a que fica presa em quem queima."""
    g = Grade(14, 24, 14, True); u = g.y / 23; n = nuvem(g, 0.34, 0, 145); n = 0.6 * ruido(g.x * 0.36, g.y * 0.3 - t * 14, g.z * 0.36, 146) + 0.4 * n; tam = min(1, t * 6 + 0.3) * (1 - 0.55 * entre(t, 0.6, 1)); R = 5.4 * tam * (1 - u / tam) ** 0.7 * (0.7 + 0.6 * n) if False else 5.4 * tam * np.clip(1 - u / max(0.1, tam), 0, 1) ** 0.7 * (0.65 + 0.7 * n); cx = 1.6 * np.sin(g.y * 0.35 - t * 12) * u; d = np.where(R > 0.4, 1 - np.hypot(g.x - cx, g.z) / np.maximum(R, 0.4), 0); c = 1.05 - u * 1.1 + 0.4 * (n - 0.5); return g.pronto(np.where(d > 0, np.where(c > 0.92, 5, np.where(c > 0.68, 4, np.where(c > 0.36, 3, 2))), 0))


@filme(11)
def garra(k, t):
    """Três rasgos lado a lado, um atrás do outro, finos nas pontas."""
    g = Grade(46, 34, 30); T = np.zeros(g.d, np.uint8); a = np.arctan2(g.x, g.y + 9)
    for l in range(3):
        tt = min(1, max(0, t * 1.15 - 0.045 * l)); vai, volta = -1.35 + 2.7 * sai(tt * 2.2, 2), -1.35 + 2.7 * entra(entre(tt, 0.35, 1), 1.5); R = 20 - 1.2 * abs(l - 1); u = np.clip((a - volta) / max(0.05, vai - volta), 0, 1); w = 2.6 * np.sin(math.pi * np.clip(0.06 + 0.94 * u, 0, 1)) ** 0.8; m = (a > volta) & (a < vai) & (np.hypot(np.hypot(g.x, g.y + 9) - R, g.z - (l - 1) * 9.5) < w); f = np.hypot(np.hypot(g.x, g.y + 9) - R, g.z - (l - 1) * 9.5) / np.maximum(w, 0.3); T = np.where(m, np.where((f < 0.62) & (u > 0.3), 5, np.where(u > 0.45, 4, np.where(u > 0.18, 3, 2))), T)
    return g.pronto(T)


@filme(6)
def halo(k, t):
    """Seis bolas, da grande à pequena: uma dentro da outra, somando claridade, fazem o brilho em degraus."""
    g = Grade(24, 24, 24); return g.pronto(np.where(g.q < (11.8, 9.9, 8.1, 6.4, 4.8, 3.3)[k], 5, 0))


# ------------------------------------------------------------------ para o jogo
#: a que família de filmes cada paleta pertence
FAMILIA = {"fogo": "fogo", "magma": "fogo", "agua": "agua", "sangue_frio": "agua", "planta": "planta", "rosa": "planta", "madeira": "planta", "terra": "terra", "areia": "terra", "lodo": "veneno", "veneno": "veneno", "ar": "ar", "som": "som",
           "eletrico": "eletrico", "cobre": "eletrico", "gelo": "gelo", "cristal": "gelo", "porcelana": "gelo", "escuridao": "escuridao", "neutro": "neutro", "cinza": "neutro", "ouro": "luz"}


def _um(nome):
    import struct
    import zlib
    q = FILMES[nome](); n = nome.encode(); z = zlib.compress(np.stack([f.t for f in q]).tobytes(), 9)
    return struct.pack(">B", len(n)) + n + struct.pack(">BBBBBI", len(q), q[0].chao, *q[0].t.shape, len(z)) + z


def grava_filmes(arquivo, nomes=None):
    """Um filme atrás do outro: nome, quadros, medidas e os tons comprimidos à parte, para o jogo abrir só o que precisar."""
    import multiprocessing
    import struct
    nomes = nomes or list(FILMES)
    with multiprocessing.Pool(4) as varios: partes = varios.map(_um, nomes)
    dados = struct.pack(">H", len(nomes)) + b"".join(partes); arquivo.write_bytes(dados); return len(dados)


# ------------------------------------------------------------------ ver sem abrir o jogo
def retrato(t, cores, lado=170, giro=32, desce=22, escala=None, aceso=True):
    """O instante visto de três quartos, com a mesma sombra que o jogo dá a cada face."""
    a, b = math.radians(giro), math.radians(desce); P = np.argwhere(t > 0); im = np.zeros((lado, lado, 4), np.uint8)
    if not len(P): return im
    cheio = np.pad((t > 0) & ~np.isin(t, (6, 7, 13, 14)), 1); c = np.array(t.shape) / 2; esc = escala or lado * 0.9 / (np.linalg.norm(t.shape) * 0.86); fundo = np.full((lado, lado), -1e9)
    def rot(v): x, y, z = v[..., 0], v[..., 1], v[..., 2]; x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a); return np.stack([x, y * math.cos(b) - z * math.sin(b), y * math.sin(b) + z * math.cos(b)], -1)
    for n, som in (((0, 1, 0), 1), ((0, 0, 1), 0.84), ((1, 0, 0), 0.7), ((-1, 0, 0), 0.7), ((0, 0, -1), 0.84)):
        if rot(np.array(n, float))[2] <= 0: continue
        q = P[~cheio[P[:, 0] + 1 + n[0], P[:, 1] + 1 + n[1], P[:, 2] + 1 + n[2]]]
        if not len(q): continue
        som = 1 - (1 - som) * 0.6 if aceso else som; u, v = [np.array(e, float) for e in ((1, 0, 0), (0, 1, 0), (0, 0, 1)) if abs(np.dot(e, n)) < 0.5]; m = max(2, int(esc) + 2)
        for i in range(m):
            for j in range(m):
                w = rot(q + 0.5 - c + np.array(n) * 0.5 + u * ((i + 0.5) / m - 0.5) + v * ((j + 0.5) / m - 0.5)); X = (lado / 2 + w[:, 0] * esc).astype(int); Y = (lado / 2 - w[:, 1] * esc).astype(int); ok = (X >= 0) & (X < lado) & (Y >= 0) & (Y < lado)
                X, Y, Z, T = X[ok], Y[ok], w[ok, 2], t[tuple(q[ok].T)]; o = np.argsort(Z); X, Y, Z, T = X[o], Y[o], Z[o], T[o]; ok = Z > fundo[Y, X]; X, Y, Z, T = X[ok], Y[ok], Z[ok], T[ok]; fundo[Y, X] = Z; im[Y, X, :3] = (cores[T] * som).astype(np.uint8); im[Y, X, 3] = 255
    return im


def tinta(primeira, segunda):
    from efeitos_modelos import PALETAS
    le = lambda p: [tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in PALETAS[p].split()]; a, b = le(primeira), le(segunda); return np.array([(0, 0, 0)] + a + [a[2], a[3]] + b + [b[2], b[3]], float)


SEGUNDA = {"fogo": "cinza", "magma": "cinza", "agua": "ar", "planta": "madeira", "terra": "areia", "areia": "terra", "ar": "neutro", "eletrico": "som", "gelo": "ar", "cristal": "ar", "porcelana": "ar", "escuridao": "cristal", "neutro": "areia",
           "ouro": "fogo", "veneno": "planta", "lodo": "agua", "rosa": "planta", "sangue_frio": "gelo", "cobre": "eletrico", "cinza": "fogo", "som": "ar", "madeira": "planta"}


def folha(arquivo, nomes, colunas=8, lado=190):
    from PIL import Image, ImageDraw
    linhas = []
    for nome in nomes:
        nome, _, pal = nome.partition(":"); q = FILMES[nome](); pal = pal or {"luz": "ouro"}.get(nome.split("_")[0], nome.split("_")[0]); cor = tinta(pal, SEGUNDA[pal or (lambda e: {"luz": "ouro"}.get(e, e))(nome.split("_")[0])]); esc = lado * 0.9 / (np.linalg.norm(q[0].t.shape) * 0.8)
        passo = [round(i * (len(q) - 1) / (colunas - 1)) for i in range(colunas)] if len(q) > colunas else range(len(q)); faces = [int((np.pad(f.t > 0, 1)[1:] != np.pad(f.t > 0, 1)[:-1]).sum()) for f in q]
        fita = Image.new("RGB", (lado * colunas, lado), (74, 96, 70)); d = ImageDraw.Draw(fita)
        for i, k in enumerate(passo): im = Image.fromarray(retrato(q[k].t, cor, lado, escala=esc), "RGBA"); fita.paste(im, (i * lado, 0), im); d.text((i * lado + 3, lado - 12), str(k), fill=(255, 255, 255))
        d.text((4, 3), f"{nome} {q[0].t.shape} faces x {max(faces)}", fill=(255, 255, 0)); linhas.append(fita)
    im = Image.new("RGB", (lado * colunas, lado * len(linhas)))
    for i, l in enumerate(linhas): im.paste(l, (0, i * lado))
    im.save(arquivo); print(arquivo, im.size)


if __name__ == "__main__":
    if sys.argv[1:] == ["--grava"]:
        from pathlib import Path
        print(len(FILMES), "filmes,", grava_filmes(Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados/efeitos_filmes.bin") // 1024, "KB")
    else: folha(sys.argv[1], sys.argv[2:] or list(FILMES))
