# Estudo 8: pranchas ampliadas da pintura, pixel a pixel.
# Uso: python -I prancha_pintura.py <M/models> <T> <saida/> <ids separados por vírgula> [nossos_M nossos_T ids_nossos]
#  faces_<grupo>.png: para cada espécie, a maior face de frente do tronco e a maior de lado, ampliadas, em 3 colunas:
#     pixels originais | MAPA DE TONS (cada material em cinza: claro → escuro) | manchas de 1 px marcadas
#  olhos.png: as texturas dos olhos (ossos eye/pupil/eyelid) ampliadas
import colorsys, json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

MD, TD, OUT, IDS = sys.argv[1:5]
EXTRA = sys.argv[5:8] if len(sys.argv) >= 8 else None
os.makedirs(OUT, exist_ok=True)
fb = ImageFont.truetype("arialbd.ttf", 14); fn = ImageFont.truetype("arial.ttf", 12)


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


def arquivos(md, td, tid):
    pasta = os.path.join(md, tid); gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
    tp = os.path.join(td, tid, base + ".png")
    if not os.path.exists(tp):
        tp = os.path.join(td, tid, [f for f in sorted(os.listdir(os.path.join(td, tid))) if f.endswith(".png") and "shiny" not in f and "alpha" not in f and "emissive" not in f][0])
    return json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))["minecraft:geometry"][0], np.array(Image.open(tp).convert("RGBA"))


def faces(geo, tex, filtro):
    d = geo["description"]; ex, ey = tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0])
    out = []
    for b in geo["bones"]:
        if not filtro(b["name"].lower()): continue
        for c in b.get("cubes", []):
            s = [abs(x) for x in c["size"]]
            uv = c.get("uv", [0, 0])
            rets = ({k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]] for k, f in uv.items()}
                    if isinstance(uv, dict) else uv_caixa(uv[0], uv[1], s, c.get("mirror", b.get("mirror", False))))
            for nome, r in rets.items():
                x1, x2 = sorted((r[0] * ex, r[2] * ex)); y1, y2 = sorted((r[1] * ey, r[3] * ey))
                k = (round(x1), round(y1), round(x2), round(y2))
                if k[2] - k[0] < 2 or k[3] - k[1] < 2: continue
                out.append((b["name"], nome, tex[k[1]:k[3], k[0]:k[2]]))
    return out


def tres(px, z):
    H, W = px.shape[:2]
    cores = [tuple(int(v) for v in p[:3]) for p in px.reshape(-1, 4)]
    mat = materiais(list(set(cores)))
    orig = Image.fromarray(px.astype(np.uint8), "RGBA").resize((W * z, H * z), Image.NEAREST)
    mapa = Image.new("RGB", (W * z, H * z)); dm = ImageDraw.Draw(mapa)
    sing = Image.fromarray(px[..., :3].astype(np.uint8)).convert("L").convert("RGB").resize((W * z, H * z), Image.NEAREST)
    ds = ImageDraw.Draw(sing)
    ids = {c: i for i, c in enumerate(set(cores))}
    C = np.array([ids[c] for c in cores]).reshape(H, W)
    for y in range(H):
        for x in range(W):
            k, t, n = mat[cores[y * W + x]]
            v = int(250 - 200 * (t / max(1, n - 1)))
            tint = [(255, 235, 235), (235, 245, 255), (240, 255, 235), (255, 250, 225), (245, 235, 255)][k % 5]
            dm.rectangle([x * z, y * z, x * z + z - 1, y * z + z - 1], fill=tuple(int(v * c / 255) for c in tint))
            dm.text((x * z + z // 2 - 3, y * z + z // 2 - 7), str(t), font=fn, fill=(255, 0, 0) if v < 130 else (120, 0, 0))
            viz = [C[y + dy, x + dx] for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= y + dy < H and 0 <= x + dx < W]
            if all(v2 != C[y, x] for v2 in viz):
                ds.rectangle([x * z + 2, y * z + 2, x * z + z - 3, y * z + z - 3], outline=(255, 40, 40), width=2)
    for im in (orig, mapa, sing):
        g = ImageDraw.Draw(im)
        for x in range(0, W * z + 1, z): g.line([x, 0, x, H * z], fill=(0, 0, 0, 60) if im.mode == "RGBA" else (90, 90, 90))
        for y in range(0, H * z + 1, z): g.line([0, y, W * z, y], fill=(0, 0, 0, 60) if im.mode == "RGBA" else (90, 90, 90))
    return orig.convert("RGB"), mapa, sing


CORPO = lambda n: any(k in n for k in ("torso", "body", "chest", "belly", "waist", "abdomen", "peito", "corpo", "tronco")) and not any(k in n for k in ("locator", "fluff", "jacket"))


def prancha(md, td, ids, nome, z=16):
    blocos = []
    for tid in ids:
        geo, tex = arquivos(md, td, tid)
        fs = [f for f in faces(geo, tex, CORPO) if (f[2][..., 3] > 250).all() and f[2].shape[0] >= 5 and f[2].shape[1] >= 5]
        if not fs:
            fs = [f for f in faces(geo, tex, lambda n: "locator" not in n) if (f[2][..., 3] > 250).all() and f[2].shape[0] >= 6 and f[2].shape[1] >= 6]
        fs.sort(key=lambda f: -f[2].shape[0] * f[2].shape[1])
        esc = [f for f in fs if f[1] == "north"][:1] + [f for f in fs if f[1] in ("east", "west")][:1]
        for osso, lado, px in esc:
            if px.shape[1] > 16: px = px[:, :16]
            if px.shape[0] > 16: px = px[:16]
            a, b, c = tres(px, z)
            W = a.width * 3 + 40; H = a.height + 24
            bl = Image.new("RGB", (W, H), (255, 255, 255)); d = ImageDraw.Draw(bl)
            d.text((4, 4), f"{tid.split('_', 1)[-1]} · {osso} · face {lado} ({px.shape[1]}×{px.shape[0]} px)", font=fb, fill=(0, 0, 0))
            bl.paste(a, (0, 24)); bl.paste(b, (a.width + 20, 24)); bl.paste(c, (2 * a.width + 40, 24))
            blocos.append(bl)
    if not blocos: return
    Wt = max(b.width for b in blocos); Ht = sum(b.height + 14 for b in blocos) + 40
    o = Image.new("RGB", (Wt, Ht), (255, 255, 255)); d = ImageDraw.Draw(o)
    d.text((6, 8), "pixels originais | MAPA DE TONS (0 = mais claro do material; cada material numa cor de fundo) | pixels isolados (sem vizinho da mesma cor) em vermelho", font=fb, fill=(0, 0, 0))
    y = 36
    for b in blocos: o.paste(b, (0, y)); y += b.height + 14
    o.save(os.path.join(OUT, f"faces_{nome}.png")); print(nome, o.size)


def olhos(md, td, ids, z=14):
    cel = []
    for tid in ids:
        geo, tex = arquivos(md, td, tid)
        fs = faces(geo, tex, lambda n: ("eye" in n or "pupil" in n) and "lid" not in n and "locator" not in n and "ditto" not in n)
        fs = [f for f in fs if f[1] in ("north", "east", "west") and (f[2][..., 3] > 0).any()]
        fs.sort(key=lambda f: -f[2].shape[0] * f[2].shape[1])
        if not fs: continue
        ims = []
        for _, _, px in fs[:3]:
            ims.append(Image.fromarray(px.astype(np.uint8), "RGBA").resize((px.shape[1] * z, px.shape[0] * z), Image.NEAREST))
        W = sum(i.width for i in ims) + 8 * len(ims) + 10; H = max(i.height for i in ims) + 22
        c = Image.new("RGB", (max(W, 120), H), (60, 64, 72)); d = ImageDraw.Draw(c); d.text((4, 3), tid.split("_", 1)[-1], font=fb, fill=(255, 255, 255))
        x = 4
        for i in ims: c.paste(i, (x, 20), i); x += i.width + 8
        cel.append(c)
    cols = 4; cw = max(c.width for c in cel); ch = max(c.height for c in cel)
    o = Image.new("RGB", (cols * (cw + 6), math.ceil(len(cel) / cols) * (ch + 6) + 30), (60, 64, 72)); d = ImageDraw.Draw(o)
    d.text((6, 6), "Olhos do Cobblemon (olho, pupila: peças à parte, texturas ampliadas)", font=fb, fill=(255, 255, 255))
    for k, c in enumerate(cel): o.paste(c, ((k % cols) * (cw + 6), 30 + (k // cols) * (ch + 6)))
    o.save(os.path.join(OUT, "olhos.png")); print("olhos", o.size)


ids = IDS.split(",")
prancha(MD, TD, ids[:6], "a"); prancha(MD, TD, ids[6:12], "b")
olhos(MD, TD, ids + ["0001_bulbasaur", "0004_charmander", "0007_squirtle", "0025_pikachu", "0133_eevee", "0393_piplup", "0155_cyndaquil", "0158_totodile"])
if EXTRA:
    prancha(EXTRA[0], EXTRA[1], EXTRA[2].split(","), "nossos")
