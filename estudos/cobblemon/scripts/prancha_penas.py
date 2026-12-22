# Estudo 7: pranchas das penas do Cobblemon.
# Uso: python -I prancha_penas.py <pasta_de_trabalho> <penas.json> <ferramentas/> <saida/> <arte/>
#  1) texturas_<id>.png: cada plano de pena recortado da textura e ampliado (região, osso, tamanho em unidades)
#  2) vistas_<id>.png: arte 2D oficial | 3/4 | lado | 3/4 SEM planos (o que os planos acrescentam à silhueta)
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw

RAIZ, PJ, FERR, SAIDA, ARTE = sys.argv[1:6]
sys.path.insert(0, FERR)
import render_geo as rg  # noqa: E402

os.makedirs(SAIDA, exist_ok=True)
dados = {r["id"]: r for r in json.load(open(PJ, encoding="utf-8"))}
REGS = ("crista", "asa", "cauda", "gola_peito", "braco", "perna")
NAO = ("claw", "nail", "toe", "eye", "pupil", "lid", "brow", "mouth", "ditto", "fire", "flame", "spark")


def arquivos(tid):
    pasta = os.path.join(RAIZ, "M", tid)
    g = next(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    base = g[:-9]
    t = os.path.join(RAIZ, "T", tid, base + ".png")
    if not os.path.exists(t):
        t = os.path.join(RAIZ, "T", tid, [f for f in os.listdir(os.path.join(RAIZ, "T", tid)) if "shiny" not in f and "alpha" not in f][0])
    ap = os.path.join(RAIZ, "A", tid)
    a = next((os.path.join(ap, f) for f in os.listdir(ap) if f.endswith(".json")), None) if os.path.isdir(ap) else None
    return os.path.join(pasta, g), t, a


def recortes(tid, maximo=40):
    gpath, tpath, _ = arquivos(tid)
    geo = json.load(open(gpath, encoding="utf-8-sig"))["minecraft:geometry"][0]
    tex = Image.open(tpath).convert("RGBA")
    d = geo["description"]
    ex, ey = tex.width / d.get("texture_width", tex.width), tex.height / d.get("texture_height", tex.height)
    regs = {p["osso"]: p["reg"] for p in dados[tid]["pecas"]}
    vistos, out = set(), []
    for b in geo["bones"]:
        if any(k in b["name"].lower() for k in NAO):
            continue
        reg = regs.get(b["name"])
        if reg not in REGS:
            continue
        for c in b.get("cubes", []):
            s = [abs(x) for x in c["size"]]
            zero = [i for i in range(3) if s[i] < 1e-6]
            if len(zero) != 1:
                continue
            face = {2: "north", 1: "up", 0: "east"}[zero[0]]
            uv = c.get("uv", [0, 0])
            if isinstance(uv, dict):
                f = uv.get(face) or next(iter(uv.values()))
                r = [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]]
            else:
                r = rg.uv_caixa(uv[0], uv[1], s, False)[face]
            x1, x2 = sorted((r[0] * ex, r[2] * ex)); y1, y2 = sorted((r[1] * ey, r[3] * ey))
            chave = (round(x1), round(y1), round(x2), round(y2))
            if chave in vistos or x2 - x1 < 2 or y2 - y1 < 2:
                continue
            vistos.add(chave)
            im = tex.crop(chave)
            out.append((reg, b["name"], [round(v, 1) for v in s], im))
    out.sort(key=lambda t: (REGS.index(t[0]), -t[3].width * t[3].height))
    return out[:maximo]


def prancha_texturas(tid):
    rs = recortes(tid)
    if not rs:
        return
    cel = 150
    cols = 6
    linhas = math.ceil(len(rs) / cols)
    o = Image.new("RGB", (cols * cel, linhas * (cel + 26) + 26), (40, 44, 52))
    d = ImageDraw.Draw(o)
    d.text((6, 6), f"{tid}: planos de pena (textura ampliada; xadrez = transparente)", fill=(255, 255, 255))
    for k, (reg, osso, s, im) in enumerate(rs):
        x, y = (k % cols) * cel, 26 + (k // cols) * (cel + 26)
        z = max(1, min((cel - 10) // im.width, (cel - 10) // im.height))
        big = im.resize((im.width * z, im.height * z), Image.NEAREST)
        xad = Image.new("RGBA", big.size, (90, 90, 90, 255))
        dd = ImageDraw.Draw(xad)
        for i in range(0, big.width, z):
            for j in range(0, big.height, z):
                if ((i // z) + (j // z)) % 2:
                    dd.rectangle([i, j, i + z - 1, j + z - 1], fill=(120, 120, 120, 255))
        xad.alpha_composite(big)
        o.paste(xad.convert("RGB"), (x + 5, y + 2))
        d.text((x + 5, y + cel - 6), f"{reg} {osso[:14]}", fill=(230, 230, 230))
        d.text((x + 5, y + cel + 7), f"{s[0]:g}x{s[1]:g}x{s[2]:g} u  {im.width}x{im.height}px", fill=(170, 200, 255))
    o.save(os.path.join(SAIDA, f"texturas_{tid}.png"))


def prancha_vistas(tid, dex):
    gpath, tpath, apath = arquivos(tid)
    geo = json.load(open(gpath, encoding="utf-8-sig"))
    tex = np.asarray(Image.open(tpath).convert("RGBA")).astype(np.float32)
    anim = {}
    if apath:
        an = json.load(open(apath, encoding="utf-8-sig")).get("animations", {})
        nome = next((k for k in an if k.endswith("ground_idle")), next((k for k in an if "idle" in k), None))
        if nome:
            anim = rg.carregar_animacao(apath, nome)
    alt = dados[tid]["altura"]
    esc = max(2.0, min(8.0, 380 / max(alt, 10)))
    cheio = rg.faces_do_modelo(geo, anim)
    sem = rg.faces_do_modelo(geo, anim, sem_planos=True)
    v34 = rg.desenhar(cheio, tex, 35, -20, esc, fundo=(236, 238, 242))
    lado = rg.desenhar(cheio, tex, 90, 0, esc, fundo=(236, 238, 242))
    s34 = rg.desenhar(sem, tex, 35, -20, esc, fundo=(236, 238, 242))
    ims = []
    ap = os.path.join(ARTE, f"{dex}.png")
    if os.path.exists(ap):
        a = Image.open(ap).convert("RGBA"); fundo = Image.new("RGBA", a.size, (255, 255, 255, 255)); fundo.alpha_composite(a)
        ims.append(("arte 2D oficial", fundo.convert("RGB")))
    ims += [("3/4", v34), ("lado", lado), ("3/4 SEM planos", s34)]
    H = 420
    ims = [(t, im.resize((max(1, int(im.width * H / im.height)), H))) for t, im in ims]
    W = sum(im.width for _, im in ims) + 6 * (len(ims) - 1)
    o = Image.new("RGB", (W, H + 22), (255, 255, 255)); d = ImageDraw.Draw(o); x = 0
    for t, im in ims:
        o.paste(im, (x, 22)); d.text((x + 4, 5), t, fill=(0, 0, 0)); x += im.width + 6
    o.save(os.path.join(SAIDA, f"vistas_{tid}.png"))


for tid in sorted(dados):
    dex = int(tid.split("_")[0])
    prancha_texturas(tid)
    try:
        prancha_vistas(tid, dex)
    except Exception as e:
        print("vistas falhou", tid, e)
print("ok")
