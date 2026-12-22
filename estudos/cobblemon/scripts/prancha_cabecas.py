# Estudo 9: pranchas de CABEÇAS, OLHOS e BICOS (só o osso da cabeça renderizado, pose do 1º quadro do idle).
# Uso: python -I prancha_cabecas.py <M/models> <T> <A> <ferramentas/> <cabecas.json> <saida/> <arte/> <rascunho/>
import json, math, os, re, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

MD, TD, AD, FERR, CJ, OUT, ARTE, RASC = sys.argv[1:9]
sys.path.insert(0, FERR); import render_geo as rg  # noqa: E402
os.makedirs(OUT, exist_ok=True); os.makedirs(RASC, exist_ok=True)
fb = ImageFont.truetype("arialbd.ttf", 14); fn = ImageFont.truetype("arial.ttf", 12)
DADOS = {r["id"]: r for r in json.load(open(CJ, encoding="utf-8"))}
FUNDO = (238, 240, 244)


def carregar(tid):
    pasta = os.path.join(MD, tid); gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
    geo = json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))
    tdir = os.path.join(TD, tid); tp = os.path.join(tdir, base + ".png")
    if not os.path.exists(tp):
        tp = os.path.join(tdir, [f for f in sorted(os.listdir(tdir)) if f.endswith(".png") and "shiny" not in f and "alpha" not in f and "emissive" not in f][0])
    tex = np.asarray(Image.open(tp).convert("RGBA")).astype(np.float32)
    pose = {}
    adir = os.path.join(AD, tid)
    if os.path.isdir(adir):
        ap = next((os.path.join(adir, f) for f in os.listdir(adir) if f.endswith(".json")), None)
        if ap:
            an = json.load(open(ap, encoding="utf-8-sig")).get("animations", {})
            nm = next((k for k in an if k.endswith("ground_idle")), next((k for k in an if "idle" in k), None))
            if nm: pose = rg.carregar_animacao(ap, nm)
    return geo, tex, pose


def so_cabeca(geo, extra_ocultos=()):
    ossos = {b["name"]: b for b in geo["minecraft:geometry"][0]["bones"]}
    cab = next((n for n in ("head", "Head", "cabeca") if n in ossos), None)
    caminho = []; n = cab
    while n: caminho.append(n); n = ossos[n].get("parent")
    filhos = {}
    for b in ossos.values(): filhos.setdefault(b.get("parent"), []).append(b["name"])
    ocultos = set(extra_ocultos)
    for no in caminho[1:] + [None]:
        for c in filhos.get(no, []):
            if c not in caminho: ocultos.add(c)
    ocultos |= {b for b in ossos if "ditto" in b.lower()}
    return ocultos


def sem_ancestrais(geo):
    """Cópia do modelo em que os ossos ACIMA da cabeça (corpo, pescoço...) não desenham os próprios cubos."""
    import copy
    g2 = copy.deepcopy(geo); bones = g2["minecraft:geometry"][0]["bones"]; ossos = {b["name"]: b for b in bones}
    cab = next((n for n in ("head", "Head", "cabeca") if n in ossos), None)
    n = ossos[cab].get("parent")
    while n:
        ossos[n]["cubes"] = []; n = ossos[n].get("parent")
    return g2


def vistas_cabeca(tid, esc=None, alvo=150):
    geo, tex, pose = carregar(tid)
    oc = so_cabeca(geo)
    F = rg.faces_do_modelo(sem_ancestrais(geo), pose, ocultos=oc)
    r = DADOS.get(tid); larg = max(r["cabeca"]) if r else 10
    e = esc or max(3, min(14, alvo / max(larg * 1.6, 6)))
    return [rg.desenhar(F, tex, y, p, e, fundo=FUNDO, margem=4) for y, p in ((0, 0), (35, -12), (90, 0))], e


def nome(t): return t.split("_", 1)[1] if t[:4].isdigit() else t


# 1) CABEÇAS: frente | 3/4 | lado, cada cabeça no seu tamanho de cela; medidas embaixo
def prancha_cabecas(ids, arq, titulo):
    cel = []
    for t in ids:
        try: ims, e = vistas_cabeca(t)
        except Exception as ex: print("falhou", t, ex); continue
        H = 160; ims = [i.resize((max(1, int(i.width * H / i.height)), H)) for i in ims]
        r = DADOS.get(t, {})
        W = sum(i.width for i in ims) + 8; c = Image.new("RGB", (max(W, 300), H + 40), (255, 255, 255)); d = ImageDraw.Draw(c)
        d.text((4, 2), nome(t), font=fb, fill=(150, 0, 0)); x = 0
        for i in ims: c.paste(i, (x, 18)); x += i.width + 4
        if r:
            ol = r.get("olho", {})
            d.text((4, H + 22), f"cabeça {r['cab_alt_rel']:.2f} da altura · massa {r['massa_cubos']} cubo(s) · {r['cab_pecas']} peças · olho {ol.get('direcao','—')} {'×'.join(str(int(round(v))) for v in ol.get('tam', []))}", font=fn, fill=(60, 60, 60))
        cel.append(c)
    cols = 2; cw = max(c.width for c in cel); ch = max(c.height for c in cel)
    o = Image.new("RGB", (cols * (cw + 10), math.ceil(len(cel) / cols) * (ch + 8) + 30), (255, 255, 255)); d = ImageDraw.Draw(o)
    d.text((6, 6), titulo, font=fb, fill=(0, 0, 0))
    for k, c in enumerate(cel): o.paste(c, ((k % cols) * (cw + 10), 30 + (k // cols) * (ch + 8)))
    o.save(os.path.join(OUT, arq)); print(arq, o.size)


# 2) OLHOS: frente da cabeça bem de perto + as texturas das peças do olho (olho, pupila, pálpebras)
def prancha_olhos(ids, arq):
    cel = []
    for t in ids:
        try:
            geo, tex, pose = carregar(t)
        except Exception: continue
        bones = geo["minecraft:geometry"][0]["bones"]
        d0 = geo["minecraft:geometry"][0]["description"]
        ex, ey = tex.shape[1] / d0.get("texture_width", tex.shape[1]), tex.shape[0] / d0.get("texture_height", tex.shape[0])
        peças = []
        for b in bones:
            n = b["name"].lower()
            if not re.search(r"eye|pupil|lid", n) or "ditto" in n or "locator" in n or "right" in n or n.endswith("_r"): continue
            for c in b.get("cubes", []):
                s = [abs(v) for v in c["size"]]
                uv = c.get("uv", [0, 0])
                if isinstance(uv, dict): continue
                rets = rg.uv_caixa(uv[0], uv[1], s, False)
                fino = int(np.argmin(s)); face = {0: "east", 1: "up", 2: "north"}[fino]
                rr = rets[face]
                x1, x2 = sorted((rr[0] * ex, rr[2] * ex)); y1, y2 = sorted((rr[1] * ey, rr[3] * ey))
                px = tex[int(round(y1)):int(round(y2)), int(round(x1)):int(round(x2))]
                if px.size and (px[..., 3] > 0).any(): peças.append((b["name"], px.astype(np.uint8)))
        if not peças: continue
        try:
            ims, e = vistas_cabeca(t, alvo=260)
            frente = ims[0]
        except Exception: continue
        z = 16; tiles = []
        for nm_, px in peças[:6]:
            im = Image.fromarray(px, "RGBA").resize((px.shape[1] * z, px.shape[0] * z), Image.NEAREST)
            bg = Image.new("RGBA", im.size, (90, 90, 96, 255)); bg.alpha_composite(im); tiles.append((nm_, bg.convert("RGB")))
        H = max(frente.height, max(t_[1].height for t_ in tiles) + 16)
        W = frente.width + sum(t_[1].width + 8 for t_ in tiles) + 20
        c = Image.new("RGB", (W, H + 20), (255, 255, 255)); d = ImageDraw.Draw(c)
        d.text((4, 2), nome(t), font=fb, fill=(150, 0, 0)); c.paste(frente, (0, 20)); x = frente.width + 12
        for nm_, im in tiles:
            c.paste(im, (x, 36)); d.text((x, 20), nm_.replace("_left", "")[:14], font=fn, fill=(60, 60, 60)); x += im.width + 8
        cel.append(c)
    Wt = max(c.width for c in cel); o = Image.new("RGB", (Wt, sum(c.height + 10 for c in cel) + 30), (255, 255, 255)); d = ImageDraw.Draw(o)
    d.text((6, 6), "OLHOS: frente da cabeça | texturas das peças do olho (lado esquerdo; olho, pupila e pálpebras de cada expressão)", font=fb, fill=(0, 0, 0)); y = 30
    for c in cel: o.paste(c, (0, y)); y += c.height + 10
    o.save(os.path.join(OUT, arq)); print(arq, o.size)


# 3) BICOS: a cabeça de lado e de frente, grande, recortada no bico
def prancha_bicos(ids, arq):
    cel = []
    for t in ids:
        r = DADOS.get(t, {}); b = r.get("bico")
        if not b: continue
        try: ims, e = vistas_cabeca(t, alvo=300)
        except Exception: continue
        fr, tq, la = ims
        H = 180; ims2 = [i.resize((max(1, int(i.width * H / i.height)), H)) for i in (la, fr, tq)]
        W = sum(i.width for i in ims2) + 12; c = Image.new("RGB", (W, H + 42), (255, 255, 255)); d = ImageDraw.Draw(c)
        d.text((4, 2), nome(t), font=fb, fill=(150, 0, 0)); x = 0
        for i in ims2: c.paste(i, (x, 18)); x += i.width + 6
        d.text((4, H + 22), f"{b['pecas']} peças ({b['cubos']} cubos, {b['planos']} planos) · gancho/ângulo: {'sim' if b['girados'] else 'não'} · mandíbula à parte: {'sim' if b['mandibula'] else 'não'} · comp {b['comp_rel']:.2f} do fundo · larg {b['larg_rel']:.2f} · centro a {b['y_rel']:.2f} da altura", font=fn, fill=(60, 60, 60))
        cel.append(c)
    cols = 2; cw = max(c.width for c in cel); ch = max(c.height for c in cel)
    o = Image.new("RGB", (cols * (cw + 10), math.ceil(len(cel) / cols) * (ch + 8) + 30), (255, 255, 255)); d = ImageDraw.Draw(o)
    d.text((6, 6), "BICOS: cabeça de lado | de frente | 3/4 (só o osso da cabeça)", font=fb, fill=(0, 0, 0))
    for k, c in enumerate(cel): o.paste(c, ((k % cols) * (cw + 10), 30 + (k // cols) * (ch + 8)))
    o.save(os.path.join(OUT, arq)); print(arq, o.size)


# 4) ARTE 2D × CABEÇA 3D (arte oficial → só no rascunho)
def prancha_arte(ids, arq):
    cel = []
    for t in ids:
        dex = int(t.split("_")[0]); ap = os.path.join(ARTE, f"{dex}.png")
        if not os.path.exists(ap): continue
        a = Image.open(ap).convert("RGBA"); bg = Image.new("RGBA", a.size, (255, 255, 255, 255)); bg.alpha_composite(a); a = bg.convert("RGB")
        try: ims, e = vistas_cabeca(t, alvo=260)
        except Exception: continue
        H = 220; partes = [a.resize((int(a.width * H / a.height), H))] + [i.resize((max(1, int(i.width * H / i.height)), H)) for i in ims[:2]]
        W = sum(p.width for p in partes) + 12; c = Image.new("RGB", (W, H + 20), (255, 255, 255)); d = ImageDraw.Draw(c)
        d.text((4, 2), nome(t), font=fb, fill=(150, 0, 0)); x = 0
        for p in partes: c.paste(p, (x, 20)); x += p.width + 6
        cel.append(c)
    cols = 2; cw = max(c.width for c in cel); ch = max(c.height for c in cel)
    o = Image.new("RGB", (cols * (cw + 10), math.ceil(len(cel) / cols) * (ch + 8) + 30), (255, 255, 255)); d = ImageDraw.Draw(o)
    d.text((6, 6), "Arte 2D oficial | cabeça do modelo de frente | em 3/4", font=fb, fill=(0, 0, 0))
    for k, c in enumerate(cel): o.paste(c, ((k % cols) * (cw + 10), 30 + (k // cols) * (ch + 8)))
    o.save(os.path.join(RASC, arq)); print(arq, o.size)


if len(sys.argv) > 9:   # só as nossas cabeças: ids separados por vírgula
    prancha_cabecas(sys.argv[9].split(","), "prancha_cabecas_nossos.png", "NOSSAS CABEÇAS (mesmo método): frente | 3/4 | lado")
    sys.exit(0)
AVES = ["0016_pidgey", "0018_pidgeot", "0083_farfetchd", "0865_sirfetchd", "0255_torchic", "0256_combusken", "0257_blaziken", "0627_rufflet",
        "0628_braviary", "0663_talonflame", "0701_hawlucha", "0722_rowlet", "0724_decidueye", "0398_staraptor", "0823_corviknight", "0914_quaquaval",
        "0733_toucannon", "0277_swellow", "0430_honchkrow", "0395_empoleon"]
OUTROS = ["0025_pikachu", "0133_eevee", "0006_charizard", "0001_bulbasaur", "0007_squirtle", "0143_snorlax", "0448_lucario", "0282_gardevoir"]
prancha_cabecas(AVES, "prancha_cabecas_aves.png", "CABEÇAS DE AVE: frente | 3/4 | lado (só o osso da cabeça, pose do idle)")
prancha_cabecas(OUTROS, "prancha_cabecas_outros.png", "OUTRAS CABEÇAS: frente | 3/4 | lado")
prancha_olhos(AVES[:12] + OUTROS[:6], "prancha_olhos.png")
prancha_bicos(AVES, "prancha_bicos.png")
prancha_arte(["0018_pidgeot", "0083_farfetchd", "0255_torchic", "0256_combusken", "0257_blaziken", "0628_braviary", "0663_talonflame",
              "0701_hawlucha", "0722_rowlet", "0724_decidueye", "0025_pikachu", "0133_eevee", "0006_charizard", "0001_bulbasaur"], "arte_x_cabeca.png")
