# Funções comuns do Estudo 8 (UV em caixa e separação em materiais/tons), sem efeito ao importar.
import colorsys, math
import numpy as np


def uv_caixa(u, v, tam, espelho):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    f = {"east": [u, v + d, u + d, v + d + h], "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
         "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d],
         "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h]}
    if espelho: f["east"], f["west"] = f["west"], f["east"]
    return f


def hls(c):
    h, l, s = colorsys.rgb_to_hls(*(np.array(c[:3]) / 255.0)); return h * 360, l, s


def materiais(cores):
    info = {c: hls(c) for c in cores}; pai = {c: c for c in cores}
    def raiz(c):
        while pai[c] != c: pai[c] = pai[pai[c]]; c = pai[c]
        return c
    L = list(cores)
    for i, a in enumerate(L):
        ha, la, sa = info[a]
        for b in L[i + 1:]:
            hb, lb, sb = info[b]
            ca, cb = sa < 0.12 or la < 0.08 or la > 0.95, sb < 0.12 or lb < 0.08 or lb > 0.95
            j = (ca and cb) or (not ca and not cb and min(abs(ha - hb), 360 - abs(ha - hb)) < 25 and abs(sa - sb) < 0.3)
            if j: pai[raiz(a)] = raiz(b)
    g = {}
    for c in cores: g.setdefault(raiz(c), []).append(c)
    mat = {}
    for k, cs in enumerate(g.values()):
        cs = sorted(cs, key=lambda c: info[c][1], reverse=True)
        for t, c in enumerate(cs): mat[c] = (k, t, len(cs))
    return mat


