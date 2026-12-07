"""Funções comuns do Estudo 14: achar modelo/textura/animação dos nossos e do Cobblemon e renderizar.

Antes de rodar qualquer script desta pasta:
  1. extrair o Cobblemon instalado para FORA do repositório:
       python -I ../extrair_cobblemon.py <Cobblemon-fabric-*.jar> <pasta>
  2. apontar as duas pastas (PowerShell):
       $env:COBBLEMON_EXTRAIDO = "<pasta>"        (tem M, T, A, S dentro)
       $env:E14_SAIDA = "<pasta de saída, fora do repositório>"
  3. rodar de dentro desta pasta, sem -I (os scripts importam uns aos outros).
Renders e texturas do Cobblemon têm licença não comercial: as pranchas ficam só na máquina, nunca no repositório.
"""
import glob
import json
import os
import sys
import tempfile

import numpy as np
from PIL import Image, ImageDraw, ImageFont

REPO = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", ".."))
COB = os.environ.get("COBBLEMON_EXTRAIDO", os.path.join(tempfile.gettempdir(), "cobblemon_extraido"))
SAIDA = os.environ.get("E14_SAIDA", os.path.join(tempfile.gettempdir(), "estudo14"))
os.makedirs(SAIDA, exist_ok=True)
sys.path.insert(0, os.path.join(REPO, "ferramentas"))
import render_geo as RG  # noqa: E402

MOD = os.path.join(REPO, "galetocraft", "src", "main", "resources", "assets", "galetocraft")
NOSSOS = ["cocorak", "cocorion", "pirococo", "cocorrego", "esporoco"]


def nosso(i):
    return dict(id=i, nome=i, nosso=True,
                geo=os.path.join(MOD, "geckolib", "models", "entity", i + ".geo.json"),
                png=os.path.join(MOD, "textures", "entity", i + ".png"),
                anim=os.path.join(MOD, "geckolib", "animations", "entity", i + ".animation.json"),
                idle="animation.%s.idle" % i)


def cob(nome, geo=None, png=None):
    """nome = 'blaziken'. Acha a pasta NNNN_nome e o geo/png principais."""
    pm = glob.glob(os.path.join(COB, "M", "*_" + nome))
    if not pm:
        raise SystemExit("sem modelo: " + nome)
    pm = pm[0]
    base = os.path.basename(pm)
    geos = sorted(glob.glob(os.path.join(pm, "*.geo.json")))
    g = None
    for cand in ([geo] if geo else []) + [nome + ".geo.json", nome + "_male.geo.json"]:
        c = os.path.join(pm, cand)
        if os.path.exists(c):
            g = c
            break
    g = g or geos[0]
    pt = os.path.join(COB, "T", base)
    p = None
    for cand in ([png] if png else []) + [nome + ".png", nome + "_male.png"]:
        c = os.path.join(pt, cand)
        if os.path.exists(c):
            p = c
            break
    if not p:
        ps = [x for x in sorted(glob.glob(os.path.join(pt, "*.png"))) if "shiny" not in x and "emissive" not in x]
        p = ps[0]
    pa = glob.glob(os.path.join(COB, "A", base, "*.animation.json"))
    a = pa[0] if pa else None
    idle = None
    if a:
        an = json.load(open(a, encoding="utf-8-sig"))["animations"]
        for k in ("ground_idle", "idle", "battle_idle", "air_idle"):
            c = [x for x in an if x.endswith("." + k)]
            if c:
                idle = c[0]
                break
    return dict(id=nome, nome=nome, nosso=False, geo=g, png=p, anim=a, idle=idle)


def carregar(m, pose=True):
    geo = json.load(open(m["geo"], encoding="utf-8-sig"))
    tex = np.asarray(Image.open(m["png"]).convert("RGBA")).astype(np.float32)
    an = RG.carregar_animacao(m["anim"], m["idle"]) if (pose and m.get("anim") and m.get("idle")) else {}
    return geo, tex, an


def render(m, yaw, pitch=0.0, escala=6, pose=True, sem_planos=False, fundo=(235, 235, 230), ocultos=()):
    geo, tex, an = carregar(m, pose)
    faces = RG.faces_do_modelo(geo, an, ocultos=ocultos, sem_planos=sem_planos)
    return RG.desenhar(faces, tex, yaw, pitch, escala, fundo=fundo)


def fonte(t=14):
    for f in ("arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(f, t)
        except OSError:
            pass
    return ImageFont.load_default()


def grade(celulas, colunas, saida, fundo=(235, 235, 230), titulo=None, pad=6):
    """celulas = [(imagem, rótulo)]; monta uma grade com rótulo em cima de cada uma."""
    f = fonte(14)
    linhas = [celulas[i:i + colunas] for i in range(0, len(celulas), colunas)]
    larg = [0] * colunas
    alts = []
    for ln in linhas:
        alts.append(max(c[0].height for c in ln) + 20)
        for j, c in enumerate(ln):
            larg[j] = max(larg[j], c[0].width)
    W = sum(larg) + pad * (colunas + 1)
    H = sum(alts) + pad * (len(linhas) + 1) + (26 if titulo else 0)
    out = Image.new("RGB", (W, H), fundo)
    d = ImageDraw.Draw(out)
    y = pad
    if titulo:
        d.text((pad, 4), titulo, fill=(20, 20, 20), font=fonte(17))
        y += 26
    for ln, a in zip(linhas, alts):
        x = pad
        for j, (im, rot) in enumerate(ln):
            d.text((x + 2, y), rot, fill=(30, 30, 30), font=f)
            out.paste(im, (x + (larg[j] - im.width) // 2, y + 20 + (a - 20 - im.height)))
            x += larg[j] + pad
        y += a + pad
    out.save(saida)
    return out
