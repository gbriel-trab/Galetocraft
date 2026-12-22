"""Pré-visualização dos mapas da r20 (crista de perfil, juba de costas, juba de perfil) antes de ir ao Blockbench."""
import math
from PIL import Image, ImageDraw

R = {
    'verm': ["#ec5050", "#d73a40", "#c12631", "#9c1f31", "#701729"],
    'ameixa': ["#87406d", "#6d2f58", "#522040", "#3d1731", "#281021"],
}
hx = lambda h: tuple(int(h[k:k + 2], 16) for k in (1, 3, 5))
K = 14
OUT = r'C:/Users/rafae/AppData/Local/Temp/claude/99ca8a6c4cf998e6/f66f09a7-240b-4237-b64f-7d28c86830bc/scratchpad/piro/'


def de_mapa(linhas, rampa, cores):
    px = {}
    for j, l in enumerate(linhas):
        for i, ch in enumerate(l):
            if ch in cores:
                px[(i, j)] = hx(R[rampa][cores[ch]])
    return px, len(linhas[0]), len(linhas)


def costas():
    """juba de costas 22 x 12: sino com 5 mechas em leque e as 2 pontas de fora virando para cima (ficha)."""
    W, H, cx, y0 = 22, 12, 11.0, -4.0
    HW = [6, 6.5, 7, 7.5, 8, 8.5, 9.5, 10, 9.5, 9, 8, 7]          # meia-largura por linha
    edges = [-27, -9, 9, 27]                                         # bordas das 5 mechas (graus)
    px = {}

    def lock(i, j):
        a = math.degrees(math.atan2(i + 0.5 - cx, j + 0.5 - y0))
        k = sum(a > e for e in edges)
        lo = edges[k - 1] if k > 0 else -60
        hi = edges[k] if k < 4 else 60
        return k, a, lo, hi

    for j in range(H):
        hw = HW[j]
        for i in range(W):
            if abs(i + 0.5 - cx) > hw:
                continue
            k, a, lo, hi = lock(i, j)
            kl = lock(i - 1, j)[0] if i > 0 else k
            kr = lock(i + 1, j)[0] if i < W - 1 else k
            linha = (kl != k and i + 0.5 > cx) or (kr != k and i + 0.5 < cx)
            mid = (lo + hi) / 2 if 0 < k < 4 else (a if False else (lo + hi) / 2)
            if k == 0:
                mid = -36
            if k == 4:
                mid = 36
            # pontas: nas 2 últimas linhas fica só o miolo de cada mecha
            if j >= H - 2:
                larg = 7 if j == H - 2 else 3
                if abs(a - mid) > larg:
                    continue
            if j == H - 3 and linha:
                continue
            fora = abs(i + 0.5 - cx) > hw - 1
            if j == 0:
                t = 2
            elif linha:
                t = 2
            elif j >= H - 3:
                t = 2
            elif j <= 5 and ((i + 0.5 < cx and kr != k) or (i + 0.5 > cx and kl != k) or (k == 2 and abs(i + 0.5 - cx) < 1)):
                t = 0
            elif fora:
                t = 2
            else:
                t = 1
            px[(i, j)] = hx(R['ameixa'][t])
    # pontas de fora virando para cima (ficha): 2 px subindo para fora na altura do meio
    for (i, j, t) in [(0, 4, 0), (0, 5, 1), (1, 5, 1), (1, 6, 1)]:
        px[(i, j)] = hx(R['ameixa'][t])
        px[(W - 1 - i, j)] = hx(R['ameixa'][t])
    return px, W, H


CRISTA_P = [   # coluna 0 = FRENTE; 3 chamas varrendo para trás
    "......ab..",
    ".....abb..",
    "....abb..a",
    "...abbb.ab",
    "..abbb.abb",
    "..abb.abbc",
    ".abbbabbc.",
    ".bbbbbbcc.",
]
PERFIL = [     # coluna 0 = FRENTE (z 2,5); só as colunas >= 4 aparecem atrás da nuca
    "bbbbbbbaa...",
    "bbbbbabbbaa.",
    "bbbbbbabbbbc",
    "bbbbbbbcbbc.",
    "bbbbbbbbcbbb",
    "bbbbbbbbbcbc",
    "bbbbbbbcbbcc",
    "bbbbbbbbcbc.",
    "bbbbbbbbbc..",
    "bbbbbbbcc...",
    "bbbbbcc.....",
]


def desenha(px, W, H, nome):
    im = Image.new('RGB', (W * K, H * K), (238, 238, 238)); d = ImageDraw.Draw(im)
    for (i, j), c in px.items():
        d.rectangle((i * K, j * K, i * K + K - 1, j * K + K - 1), fill=c)
    im.save(OUT + nome); return im


a = desenha(*costas(), 'm_costas.png')
b = desenha(*de_mapa(CRISTA_P, 'verm', {'a': 0, 'b': 1, 'c': 2}), 'm_crista.png')
c = desenha(*de_mapa(PERFIL, 'ameixa', {'a': 0, 'b': 1, 'c': 2}), 'm_perfil.png')
im = Image.new('RGB', (a.width + b.width + c.width + 40, max(a.height, b.height, c.height) + 20), (255, 255, 255))
x = 10
for p in (a, b, c):
    im.paste(p, (x, 10)); x += p.width + 10
im.save(OUT + 'r20_mapas.png'); print(im.size)
