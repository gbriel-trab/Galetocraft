"""Estudo 6: prancha geometria (como o arquivo é modelado: braços abertos) × pose do jogo (1º quadro do idle),
e a mesma geometria com cada PARTE em vista explodida (cabeça, tronco, braços, pernas afastados), para ver os blocos
separados. Uso: python prancha_partes.py <saida.png>"""
import json, sys, re
sys.path.insert(0, r"C:/Users/rafae/Desktop/GALETOCRAFT/ferramentas")
sys.path.insert(0, r"C:/Users/rafae/Desktop/GALETOCRAFT/estudos/cobblemon/scripts")
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import render_geo as rg
import prancha_leitura as pl
from medir_partes import parte, lado

C = "C:/Users/rafae/Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos/"
M = [("Blaziken", "0257_blaziken/blaziken_male", "0257_blaziken/blaziken"), ("Machamp", "0068_machamp/machamp", None),
     ("Infernape", "0392_infernape/infernape", None), ("Quaquaval", "0914_quaquaval/quaquaval", None),
     ("Emboar", "0500_emboar/emboar", None)]
ALT = 300

def idle(base):
    try:
        an = json.load(open(base + ".animation.json", encoding="utf-8-sig"))["animations"]
        return next((n for n in an if re.search(r"\.(ground_)?idle$", n)), None)
    except OSError:
        return None

def explodir(geo, d=6.0):
    """desloca cada parte para longe do centro (cabeça sobe, braços abrem, pernas descem/abrem)"""
    g = json.loads(json.dumps(geo)); G = g["minecraft:geometry"][0]
    cat, ld = {}, {}
    for b in G["bones"]:
        p = parte(b["name"]); cat[b["name"]] = p or cat.get(b.get("parent")); ld[b["name"]] = lado(b["name"]) or ld.get(b.get("parent"))
    raiz = lambda b: cat[b["name"]] != cat.get(b.get("parent"))   # 1º osso de cada parte
    mov = {"cabeca": (0, 1.2, 0), "pescoco": (0, 0.6, 0), "braco": (1, 0.3, 0), "asa": (1, 0.3, 0), "coxa": (0.5, -0.8, 0), "cauda": (0, 0, 1)}
    for b in G["bones"]:
        if not raiz(b) or cat[b["name"]] not in mov: continue
        mx, my, mz = mov[cat[b["name"]]]
        sx = 1 if ld[b["name"]] == "e" else -1 if ld[b["name"]] == "d" else 0
        dx, dy, dz = sx * mx * d, my * d, mz * d
        # desloca o osso e todos os filhos
        filhos = {b["name"]}
        for bb in G["bones"]:
            if bb.get("parent") in filhos: filhos.add(bb["name"])
        for bb in G["bones"]:
            if bb["name"] in filhos:
                if "pivot" in bb: bb["pivot"] = [bb["pivot"][0] + dx, bb["pivot"][1] + dy, bb["pivot"][2] + dz]
                for c in bb.get("cubes", []):
                    c["origin"] = [c["origin"][0] + dx, c["origin"][1] + dy, c["origin"][2] + dz]
                    if "pivot" in c: c["pivot"] = [c["pivot"][0] + dx, c["pivot"][1] + dy, c["pivot"][2] + dz]
    return g

def render(geo, png, anim_path, anim_nome, yaw=0, pitch=0):
    tex = np.asarray(Image.open(png).convert("RGBA")).astype(np.float32)
    faces = rg.faces_do_modelo(geo, rg.carregar_animacao(anim_path, anim_nome) if anim_nome else {})
    im = pl.recorta(rg.desenhar(faces, tex, yaw, pitch, 8))
    k = ALT / im.height
    return im.resize((max(1, round(im.width * k)), ALT), Image.NEAREST)

f = ImageFont.truetype("arialbd.ttf", 18); f2 = ImageFont.truetype("arial.ttf", 16)
linhas = []
for nome, geo_rel, anim_rel in M:
    base = C + geo_rel; ab = C + (anim_rel or geo_rel)
    geo = json.load(open(base + ".geo.json", encoding="utf-8-sig"))
    png = (C + (anim_rel or geo_rel)) + ".png"
    an = idle(ab)
    a = render(geo, png, None, None)                       # geometria, como modelada
    b = render(explodir(geo), png, None, None)             # partes separadas
    c = render(geo, png, ab + ".animation.json", an)       # pose do jogo
    linhas.append((nome, [a, b, c]))
tit = ["geometria (como é modelado)", "as partes separadas", "no jogo (idle)"]
W = 20 + max(sum(i.width + 30 for i in ims) for _, ims in linhas) + 120
H = 50 + len(linhas) * (ALT + 20)
out = Image.new("RGB", (W, H), pl.FUNDO); d = ImageDraw.Draw(out)
for k, t in enumerate(tit): pass
y = 40
for nome, ims in linhas:
    d.text((10, y + ALT // 2), nome, fill=(20, 20, 20), font=f)
    x = 130
    for k, im in enumerate(ims):
        if y == 40: d.text((x, 10), tit[k], fill=(20, 20, 20), font=f)
        out.paste(im, (x, y)); x += im.width + 30
    y += ALT + 20
out.save(sys.argv[1]); print(out.size)
