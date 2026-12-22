"""Estudo 10: o "molde de proporção" — uma ave bípede montada em caixas com as MEDIANAS dos adultos do Cobblemon.

Dois moldes de 48 u de altura (3 blocos):
  A) ave adulta com asa (30 aves adultas: Pidgeot, Braviary, Talonflame, Staraptor, Corviknight…)
  B) ave adulta com braço (10: Blaziken, Decidueye, Quaquaval, Empoleon, Delibird, Archeops…)
Cada parte numa cor; frente | lado | 3/4 (render do ferramentas/render_geo.py), com as medidas ao lado.
As medianas vêm de espécies diferentes e não fecham sozinhas: a perna foi encaixada (coxa entrando no tronco,
canela e pé até o chão) mantendo as razões entre os segmentos.

Uso: python -I prancha_molde.py <ferramentas/> <saida.png>
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

CORES = {"tronco": (196, 120, 70), "peito": (226, 196, 150), "cabeca": (200, 70, 60), "pescoco": (170, 60, 55),
         "bico": (240, 190, 40), "olho": (25, 25, 30), "coxa": (150, 90, 60), "canela": (225, 170, 60),
         "pe": (235, 185, 70), "asa": (120, 70, 50), "cauda": (70, 60, 90), "crista": (220, 40, 40),
         "braco": (200, 110, 70), "antebraco": (230, 150, 90)}
ORDEM = list(CORES)


def textura():
    t = np.zeros((2, len(ORDEM), 4), np.uint8)
    for i, k in enumerate(ORDEM):
        t[:, i, :3] = CORES[k]; t[:, i, 3] = 255
    return t


def cubo(parte, de, tam, rot=None, piv=None):
    i = ORDEM.index(parte)
    uv = {f: {"uv": [i, 0], "uv_size": [1, 1]} for f in ("north", "south", "east", "west", "up", "down")}
    c = {"origin": list(de), "size": list(tam), "uv": uv}
    if rot:
        c["rotation"] = list(rot); c["pivot"] = list(piv)
    return c


def espelho(c):
    d = json.loads(json.dumps(c))
    d["origin"][0] = -(c["origin"][0] + c["size"][0])
    if "rotation" in d:
        d["pivot"][0] = -c["pivot"][0]; d["rotation"][1] *= -1; d["rotation"][2] *= -1
    return d


def molde_asa():
    C = []
    xq = 4.0
    for s in (1, -1):
        L = []
        L.append(cubo("pe", (xq - 1.5, 0, -2), (3, 2, 4)))
        L.append(cubo("pe", (xq - 0.5, 0, -8), (1, 1, 6)))
        L.append(cubo("pe", (xq - 0.5, 0, -7), (1, 1, 5), (0, 14, 0), (xq, 0, -2)))
        L.append(cubo("pe", (xq - 0.5, 0, -7), (1, 1, 5), (0, -14, 0), (xq, 0, -2)))
        L.append(cubo("pe", (xq - 0.5, 0, 2), (1, 1, 3)))
        L.append(cubo("canela", (xq - 1, 2, -1), (2, 5, 2)))
        L.append(cubo("coxa", (xq - 2, 6, -3), (4, 8, 6)))
        L.append(cubo("asa", (7, 14, -3), (1, 10, 17), (-10, 0, 0), (7.5, 24, -3)))
        C += L if s == 1 else [espelho(c) for c in L]
    C.append(cubo("tronco", (-6, 9, -9), (12, 10, 18)))
    C.append(cubo("tronco", (-7, 19, -10), (14, 10, 18)))
    C.append(cubo("peito", (-5, 11, -10.02), (10, 16, 0)))  # barriga pintada (decalque na frente)
    C.append(cubo("pescoco", (-3.5, 25, -10.5), (7, 7, 7)))
    C.append(cubo("cabeca", (-4.5, 30, -11.5), (9, 10, 11)))
    C.append(cubo("bico", (-2, 32, -15.5), (4, 3, 4)))
    C.append(cubo("bico", (-1.5, 31, -14.5), (3, 1, 3)))
    for s in (1, -1):
        C.append(cubo("olho", (s * 4.52 - (0 if s > 0 else 0), 36, -9), (0, 2, 2)))
    C.append(cubo("crista", (0, 40, -9), (0, 7, 7)))
    C.append(cubo("crista", (0, 40, -8), (0, 6, 5), (0, 0, 22), (0, 40, -6)))
    C.append(cubo("crista", (0, 40, -8), (0, 6, 5), (0, 0, -22), (0, 40, -6)))
    for a in (0, 25, -25):
        C.append(cubo("cauda", (-2.5, 16, 9), (5, 0, 20), (-8, a, 0), (0, 16, 9)))
    return C


def molde_braco():
    C = []
    xq = 4.5
    for s in (1, -1):
        L = [cubo("pe", (xq - 2, 0, -3), (4, 2, 5)), cubo("pe", (xq - 0.5, 0, -8), (1, 1, 5)),
             cubo("pe", (xq - 0.5, 0, -7), (1, 1, 4), (0, 18, 0), (xq, 0, -3)),
             cubo("pe", (xq - 0.5, 0, -7), (1, 1, 4), (0, -18, 0), (xq, 0, -3)),
             cubo("canela", (xq - 1.5, 2, -1.5), (3, 7, 3)), cubo("coxa", (xq - 2.5, 8, -3), (5, 8, 6))]
        C += L if s == 1 else [espelho(c) for c in L]
    C.append(cubo("tronco", (-6.5, 12, -5.5), (13, 9, 11)))
    C.append(cubo("tronco", (-5.5, 21, -5), (11, 8, 10)))
    C.append(cubo("peito", (-4, 14, -5.52), (8, 14, 0)))
    C.append(cubo("pescoco", (-3.5, 27, -4), (7, 6, 6)))
    C.append(cubo("cabeca", (-5, 31, -6.5), (10, 10, 11)))
    C.append(cubo("bico", (-2, 32.5, -10.5), (4, 3, 4)))
    C.append(cubo("bico", (-1.5, 31.5, -9.5), (3, 1, 3)))
    for s in (1, -1):
        C.append(cubo("olho", (s * 5.02, 36, -5), (0, 2, 2)))
    C.append(cubo("crista", (0, 41, -5), (0, 7, 7)))
    C.append(cubo("crista", (0, 41, -4), (0, 6, 5), (0, 0, 22), (0, 41, -2)))
    C.append(cubo("crista", (0, 41, -4), (0, 6, 5), (0, 0, -22), (0, 41, -2)))
    for a in (0, 22, -22):
        C.append(cubo("cauda", (-2.5, 15, 5), (5, 0, 19), (-20, a, 0), (0, 15, 5)))
    return C


def bones_braco():
    """Braços em ossos: ombro a 0,83 da meia largura e a 0,86 da altura do tronco; abertos 41° no idle."""
    out = []
    for s, nome in ((1, "d"), (-1, "e")):
        px, py = s * 5.4, 26.6
        ar = {"name": "braco_" + nome, "parent": "molde", "pivot": [px, py, 0], "rotation": [0, 0, s * 49],
              "cubes": [cubo("braco", (min(px, px + s * 10), py - 3, -2), (10, 3, 4))]}
        fx = px + s * 10
        fa = {"name": "antebraco_" + nome, "parent": "braco_" + nome, "pivot": [fx, py - 1.5, 0], "rotation": [0, 0, s * 20],
              "cubes": [cubo("antebraco", (min(fx, fx + s * 10), py - 3.5, -2.5), (10, 4, 5))]}
        out += [ar, fa]
    return out


def geo(cubos, extra=()):
    bones = [{"name": "molde", "pivot": [0, 0, 0], "cubes": cubos}] + list(extra)
    return {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.molde",
            "texture_width": len(ORDEM), "texture_height": 2}, "bones": bones}]}


TEXTO_A = ["A) AVE ADULTA COM ASA (30 aves)", "altura 48 u = 1,0", "cabeça 0,20 alt · 0,18 larg · 0,25 fundo",
           "pescoço quase escondido (0,00 à mostra)", "  largura = 0,83 da cabeça", "tronco 0,42 alt · 0,30 larg",
           "  fundo = 1,4 × a largura (ave é funda)", "  2 caixas; a de cima (peito) mais larga",
           "  começa a 0,18 do chão", "coxa 0,18 alt · 0,09 larg, DENTRO do tronco", "canela 0,13 · fina (0,05)",
           "pé 0,27 de comprimento · 0,04 de altura", "  3 dedos ±14° + dedo de trás", "asa fechada 0,59 de comp.",
           "  nasce a 0,75 da altura do tronco,", "  no terço da frente; ponta a 0,12 do chão", "cauda 0,41 · leque de 3 planos"]
TEXTO_B = ["B) AVE ADULTA COM BRAÇO (10 aves)", "altura 48 u = 1,0", "cabeça 0,20 alt · 0,20 larg · 0,22 fundo",
           "pescoço à mostra 0,05 · larg 0,70 da cabeça", "tronco 0,36 alt · 0,26 larg · fundo ≈ larg",
           "  2–3 caixas; começa a 0,24 do chão", "ombro: 0,83 da meia largura, 0,86 da altura",
           "braço 0,20 + antebraço 0,22 (mais grosso)", "  idle aberto 41° (geometria em T, 86°)",
           "coxa 0,19 alt · 0,11 larg · 15% fora do tronco", "canela 0,18 · grossura 0,11", "pé 0,23 · 0,04 de altura",
           "cauda 0,39 · leque de planos"]


def fonte(t):
    for f in ("arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(f, t)
        except OSError:
            pass
    return ImageFont.load_default()


if __name__ == "__main__":
    sys.path.insert(0, sys.argv[1])
    import render_geo as RG  # noqa: E402
    tex = textura().astype(np.float32)
    vistas = [(0, 0, "frente"), (90, 0, "lado"), (35, -15, "3/4")]
    blocos = []
    for g, txt in ((geo(molde_asa()), TEXTO_A), (geo(molde_braco(), bones_braco()), TEXTO_B)):
        fc = RG.faces_do_modelo(g, {})
        ims = [RG.desenhar(fc, tex, y, p, 7, fundo=(238, 238, 234)) for y, p, _ in vistas]
        h = max(i.height for i in ims) + 20
        w = sum(i.width for i in ims) + 330
        b = Image.new("RGB", (w, max(h, 22 * len(txt) + 20)), (238, 238, 234))
        d = ImageDraw.Draw(b)
        x = 0
        for im, (_, _, n) in zip(ims, vistas):
            b.paste(im, (x, 20)); d.text((x + 4, 2), n, fill=(40, 40, 40), font=fonte(13)); x += im.width
        for i, t in enumerate(txt):
            d.text((x + 12, 6 + 21 * i), t, fill=(150, 20, 20) if i == 0 else (30, 30, 30), font=fonte(15 if i == 0 else 14))
        blocos.append(b)
    W = max(b.width for b in blocos); H = sum(b.height for b in blocos) + 34
    out = Image.new("RGB", (W, H), (238, 238, 234))
    ImageDraw.Draw(out).text((8, 8), "Estudo 10 · molde de proporção: medianas dos ADULTOS do Cobblemon (frações da altura)",
                             fill=(20, 20, 20), font=fonte(16))
    y = 34
    for b in blocos:
        out.paste(b, (0, y)); y += b.height
    out.save(sys.argv[2])
    print("gravado", sys.argv[2], out.size)
