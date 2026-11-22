"""Estudo 5: prancha dos nossos aprovados ao lado de bípedes do Cobblemon, mesma altura, frente e 3/4,
mais a linha 'de longe' (silhueta e manchas de cor reduzidas). Uso: python prancha_leitura.py <saida.png>"""
import json, sys, re
sys.path.insert(0, r"C:/Users/rafae/Desktop/GALETOCRAFT/ferramentas")
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import render_geo as rg

C = "C:/Users/rafae/Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos/"
O = "C:/Users/rafae/Desktop/GALETOCRAFT/modelos/"
M = [("Esporocó (10)", O+"esporoco/oficial/esporoco", "esporoco"),
     ("Cocórrego", O+"cocorrego/oficial/cocorrego", "cocorrego"),
     ("Pirococó", O+"pirococo/oficial/pirococo", "pirococo"),
     ("Blaziken", C+"0257_blaziken/blaziken_male", "blaziken"),
     ("Quaquaval", C+"0914_quaquaval/quaquaval", "quaquaval"),
     ("Sirfetch'd", C+"0865_sirfetchd/sirfetchd", "sirfetchd"),
     ("Decidueye", C+"0724_decidueye/decidueye", "decidueye"),
     ("Delibird", C+"0225_delibird/delibird", "delibird")]
ALT = 330
FUNDO = (235, 235, 230)

def recorta(im):
    a = np.asarray(im).astype(int); m = (np.abs(a - FUNDO).sum(2) > 6)
    ys, xs = np.where(m); return im.crop((xs.min(), ys.min(), xs.max()+1, ys.max()+1))

def render(base, eid, yaw, pitch):
    geo = json.load(open(base + ".geo.json", encoding="utf-8-sig"))
    pasta = base.rsplit("/", 1)[0]
    png = base.replace("_male", "") + ".png"
    an_path = base.replace("_male", "") + ".animation.json"
    try:
        nomes = json.load(open(an_path, encoding="utf-8-sig"))["animations"].keys()
        nome = next((n for n in nomes if re.search(r"\.(ground_)?idle$", n)), None)
    except OSError:
        an_path, nome = None, None
    tex = np.asarray(Image.open(png).convert("RGBA")).astype(np.float32)
    faces = rg.faces_do_modelo(geo, rg.carregar_animacao(an_path, nome))
    im = recorta(rg.desenhar(faces, tex, yaw, pitch, 10))
    k = ALT / im.height
    return im.resize((max(1, round(im.width * k)), ALT), Image.NEAREST)

def de_longe(im):
    # como no jogo a ~12 blocos: ~40 px de altura, depois ampliado
    k = 40 / im.height
    p = im.resize((max(1, round(im.width*k)), 40), Image.BOX)
    return p.resize(im.size, Image.NEAREST)

def main():
    f = ImageFont.truetype("arialbd.ttf", 20)
    cols = []
    for nome, base, eid in M:
        fr = render(base, eid, 0, 0); q = render(base, eid, 35, -15)
        cols.append((nome, fr, q, de_longe(fr)))
    W = sum(max(c[1].width, c[2].width) + 30 for c in cols)
    H = 40 + 3 * (ALT + 20)
    out = Image.new("RGB", (W, H), FUNDO); d = ImageDraw.Draw(out); x = 10
    for nome, fr, q, lg in cols:
        w = max(fr.width, q.width)
        d.text((x, 8), nome, fill=(20, 20, 20), font=f)
        for i, im in enumerate((fr, q, lg)):
            out.paste(im, (x + (w - im.width)//2, 40 + i*(ALT+20)))
        x += w + 30
    out.save(sys.argv[1]); print(out.size)


if __name__ == "__main__":
    main()
