"""Gera um GIF de uma animação Bedrock/GeckoLib (.geo.json + .png + .animation.json), sem abrir o jogo.

Usa o render_geo.py (mesma projeção, mesmo sombreamento do Minecraft) e avalia cada canal no tempo t:
- expressões Molang com q.anim_time (seno/cosseno em graus, como no jogo);
- quadros-chave com interpolação linear.
O enquadramento é fixo em todos os quadros (o modelo não "pula" quando uma peça se mexe).

Uso:
  python ferramentas/animar_geo.py modelo.geo.json textura.png anim.json NOME saida.gif [--vista 3/4|frente|lado]
         [--escala 5] [--fps 15] [--voltas 1] [--antes anim_antiga.json] [--chao R]
  --antes: põe a animação antiga à esquerda e a nova à direita, no mesmo quadro ("antes | depois").
  --chao R: desenha o chão (y 0, quadrado de meio lado R u) com a sombra redonda no meio; prova o vão de quem voa.
"""
import json
import math
import re
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, __import__("os").path.dirname(__file__))
import render_geo as rg  # noqa: E402

VISTAS = {"frente": (0, 0), "lado": (90, 0), "3/4": (35, -15), "tras": (180, 0)}


def no_tempo(expr, t):
    if isinstance(expr, (int, float)):
        return float(expr)
    s = re.sub(r"(query|q)\.anim_time", f"({t:.5f})", str(expr), flags=re.I)
    return rg.molang(s)


def canal_no_tempo(canal, t):
    if isinstance(canal, dict) and not ({"pre", "post", "vector"} & set(canal)):
        ks = sorted(canal, key=float)
        def val(k):
            v = canal[k]
            if isinstance(v, dict):
                v = v.get("post", v.get("pre", v.get("vector", [0, 0, 0])))
            return v if isinstance(v, list) else [v] * 3
        tk = [float(k) for k in ks]
        if t <= tk[0]:
            return [no_tempo(x, t) for x in val(ks[0])]
        if t >= tk[-1]:
            return [no_tempo(x, t) for x in val(ks[-1])]
        i = max(j for j in range(len(tk)) if tk[j] <= t)
        a, b = val(ks[i]), val(ks[i + 1]); f = (t - tk[i]) / (tk[i + 1] - tk[i])
        return [no_tempo(x, t) * (1 - f) + no_tempo(y, t) * f for x, y in zip(a, b)]
    if isinstance(canal, dict):
        canal = canal.get("post", canal.get("pre", canal.get("vector", [0, 0, 0])))
    if not isinstance(canal, list):
        canal = [canal] * 3
    return [no_tempo(x, t) for x in canal]


def pose(anim_path, nome, t):
    an = json.load(open(anim_path, encoding="utf-8-sig"))["animations"][nome]
    return {b: {k: canal_no_tempo(v, t) for k, v in d.items() if k in ("rotation", "position", "scale")}
            for b, d in an.get("bones", {}).items()}, float(an.get("animation_length", 4.0))


def quadros(geo, tex, anim_path, nome, vista, escala, fps, voltas):
    _, L = pose(anim_path, nome, 0)
    n = max(2, int(round(L * fps * voltas)))
    todas = []
    for i in range(n):
        t = (i / fps) % L
        todas.append(rg.faces_do_modelo(geo, pose(anim_path, nome, t)[0]))
    return todas


def desenhar_fixo(lista_faces, tex, vista, escala):
    """Desenha todos os quadros com o mesmo enquadramento: duas faces invisíveis nos cantos da caixa total."""
    yaw, pitch = VISTAS[vista]
    V = rg.rot(pitch, 0, 0) @ rg.rot(0, yaw, 0)
    pts = np.array([V @ p for faces in lista_faces for P, _, _ in faces for p in P])
    lo, hi = pts.min(0) - 1, pts.max(0) + 1
    Vi = V.T
    th, tw = tex.shape[:2]
    tex2 = np.concatenate([tex, np.zeros((th, 1, 4), tex.dtype)], 1)   # coluna transparente para as faces-guia
    guia = [([Vi @ np.array(c, float) for c in ((x, y, 0), (x + .01, y, 0), (x, y + .01, 0))], [tw, 0, tw + 1, 1], np.array([0, 0, -1.0]))
            for x, y in ((lo[0], lo[1]), (hi[0], hi[1]))]
    return [rg.desenhar(f + guia, tex2, yaw, pitch, escala) for f in lista_faces]


def chao(tex, R):
    """Textura + um ladrilho 16 × 16 de grama com a sombra redonda no meio; devolve a textura nova e a face do chão."""
    th, tw = tex.shape[:2]
    T = np.zeros((max(th, 16), 16, 4), np.float32)
    for j in range(16):
        for i in range(16):
            d = math.hypot((i - 7.5) / 5, (j - 7.5) / 5)
            T[j, i] = (98, 132, 76, 255) if d < 1 else (141, 179, 106, 255)
    if th < 16:
        tex = np.concatenate([tex, np.zeros((16 - th, tw, 4), np.float32)], 0)
    face = ([np.array(c, float) for c in ((-R, 0, -R), (R, 0, -R), (-R, 0, R))], [tw, 0, tw + 16, 16], np.array([0, 1.0, 0]))
    return np.concatenate([tex, T[:tex.shape[0]]], 1), face


def gif(geo_path, png_path, anim_path, nome, saida, vista="3/4", escala=5, fps=15, voltas=1, antes=None, rotulos=("antes", "depois"), chao_r=None):
    geo = json.load(open(geo_path, encoding="utf-8-sig"))
    tex = np.asarray(Image.open(png_path).convert("RGBA")).astype(np.float32)
    colunas = []
    for ap in ([antes] if antes else []) + [anim_path]:
        colunas.append(quadros(geo, tex, ap, nome, vista, escala, fps, voltas))
    if chao_r:
        tex, f_chao = chao(tex, chao_r)
        colunas = [[fs + [f_chao] for fs in c] for c in colunas]
    n = min(len(c) for c in colunas)
    todas = desenhar_fixo([f for c in colunas for f in c[:n]], tex, vista, escala)
    blocos = [todas[i * n:(i + 1) * n] for i in range(len(colunas))]
    W = sum(b[0].width for b in blocos) + 8 * (len(blocos) - 1); H = blocos[0][0].height + (22 if antes else 0)
    frames = []
    for i in range(n):
        im = Image.new("RGB", (W, H), (235, 235, 230)); d = ImageDraw.Draw(im); x = 0
        for k, b in enumerate(blocos):
            im.paste(b[i], (x, H - b[i].height))
            if antes:
                d.text((x + 6, 4), rotulos[k], fill=(30, 30, 30))
            x += b[i].width + 8
        frames.append(im.convert("P", palette=Image.ADAPTIVE, colors=255))
    frames[0].save(saida, save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, optimize=True)
    return saida


if __name__ == "__main__":
    a = sys.argv[1:]
    if len(a) < 5:
        sys.exit(__doc__)
    def opt(k, d):
        return a[a.index(k) + 1] if k in a else d
    print(gif(a[0], a[1], a[2], a[3], a[4], opt("--vista", "3/4"), float(opt("--escala", 5)), int(opt("--fps", 15)),
              int(opt("--voltas", 1)), opt("--antes", None), chao_r=float(opt("--chao", 0)) or None))
