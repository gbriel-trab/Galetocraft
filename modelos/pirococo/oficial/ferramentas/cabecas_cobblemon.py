"""Estudo das CABEÇAS de aves do Cobblemon (20/11/2026), para refazer o rosto do Pirococó v10.
Renderiza só a subárvore do osso da cabeça de cada modelo (frente, 3/4 e lado), todos no tamanho que têm DENTRO DO
JOGO (pixels do Minecraft), e mede a caixa da cabeça. Usa ferramentas/render_geo.py (sem Blockbench).
Uso: python cabecas_cobblemon.py <saida.png> [grupo]   (grupo: cobblemon | nossos)"""
import json
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, r'C:/Users/rafae/Desktop/GALETOCRAFT/ferramentas')
import render_geo as rg  # noqa: E402

A = r'C:/Users/rafae/Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos/'
M = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
# (rótulo, geo, textura, osso da cabeça, pixels do Minecraft por unidade do modelo)
COBBLEMON = [
    ("Blaziken", A + '0257_blaziken/blaziken_male.geo.json', A + '0257_blaziken/blaziken.png', 'head', 1.0),
    ("Combusken", A + '0256_combusken/combusken_male.geo.json', A + '0256_combusken/combusken.png', 'head', 0.7),
    ("Decidueye", A + '0724_decidueye/decidueye.geo.json', A + '0724_decidueye/decidueye.png', 'head', 0.65),
    ("Braviary", A + '0628_braviary/braviary.geo.json', A + '0628_braviary/braviary.png', 'head', 0.8),
    ("Talonflame", A + '0663_talonflame/talonflame.geo.json', A + '0663_talonflame/talonflame.png', 'head', 0.8),
    ("Staraptor", A + '0398_staraptor/staraptor.geo.json', A + '0398_staraptor/staraptor.png', 'head', 1.0),
    ("Quaquaval", A + '0914_quaquaval/quaquaval.geo.json', A + '0914_quaquaval/quaquaval.png', 'head', 0.6),
]
NOSSOS = [
    ("Cocórrego v25 (10/10 do dono)", M + 'cocorrego/oficial/cocorrego.geo.json', M + 'cocorrego/oficial/cocorrego.png', 'cabeca', 44 / 64),
    ("Esporocó v12 (aprovada)", M + 'esporoco/oficial/esporoco.geo.json', M + 'esporoco/oficial/esporoco.png', 'cabeca', 28 / 46),
    ("Pirococó r22 (oficial)", M + 'pirococo/oficial/pirococo.geo.json', M + 'pirococo/oficial/pirococo.png', 'cabeca', 32 / 52.2),
]
K = 14       # pixels da imagem por pixel do Minecraft


def so_cabeca(geo, osso):
    g = geo["minecraft:geometry"][0]
    pais = {b["name"]: b.get("parent") for b in g["bones"]}
    nomes = [b["name"] for b in g["bones"]]
    if osso is None:
        osso = next((n for n in nomes if n.lower() in ("cabeca", "head", "cabeça")), None) or next(n for n in nomes if "cab" in n.lower() or "head" in n.lower())

    def dentro(n):
        while n:
            if n == osso:
                return True
            n = pais.get(n)
        return False
    alt = 0
    for b in g["bones"]:
        for c in b.get("cubes", []):
            alt = max(alt, c["origin"][1] + c["size"][1])
        if not dentro(b["name"]):
            b.pop("cubes", None)
    return geo, alt, osso


def caixa(faces):
    pts = np.array([q for P, _, _ in faces for q in P + [P[1] + P[2] - P[0]]])
    return pts.max(0) - pts.min(0)


def main():
    saida = sys.argv[1]
    grupo = sys.argv[2] if len(sys.argv) > 2 else 'cobblemon'
    lista = NOSSOS if grupo == 'nossos' else COBBLEMON
    if grupo == 'dono':      # prancha curta para o dono: 3 do Cobblemon, o Cocórrego e o Pirococó de agora
        lista = [COBBLEMON[4], COBBLEMON[1], COBBLEMON[2], NOSSOS[0], NOSSOS[2]]
    f = ImageFont.truetype('arialbd.ttf', 18); f2 = ImageFont.truetype('arial.ttf', 15)
    linhas = []
    for rot, gp, tp, osso, mc in lista:
        geo, alt, osso = so_cabeca(json.load(open(gp, encoding='utf-8-sig')), osso)
        tex = np.asarray(Image.open(tp).convert('RGBA')).astype(np.float32)
        faces = rg.faces_do_modelo(geo)
        cx = caixa(faces)
        imgs = [rg.desenhar(faces, tex, y, p, escala=K * mc, fundo=(238, 238, 238), margem=6) for y, p in ((0, 0), (35, -15), (90, 0))]
        txt = "%s — cabeça %.0f × %.0f × %.0f u = %.1f × %.1f px do Minecraft (L × A); modelo %.0f u; cabeça = %.0f%% da altura" % (
            rot, cx[0], cx[1], cx[2], cx[0] * mc, cx[1] * mc, alt, cx[1] / alt * 100)
        print(txt)
        linhas.append((txt, imgs))
    W = max(sum(i.width for i in imgs) + 40 for _, imgs in linhas); W = max(W, 900)
    H = sum(max(i.height for i in imgs) + 34 for _, imgs in linhas) + 10
    im = Image.new('RGB', (W, H), (238, 238, 238)); d = ImageDraw.Draw(im); y = 6
    for txt, imgs in linhas:
        d.text((8, y), txt, fill=(120, 20, 20), font=f2); y += 24
        x = 10; h = max(i.height for i in imgs)
        for i in imgs:
            im.paste(i, (x, y + h - i.height)); x += i.width + 14
        y += h + 10
    im.save(saida); print(saida, im.size)


main()
