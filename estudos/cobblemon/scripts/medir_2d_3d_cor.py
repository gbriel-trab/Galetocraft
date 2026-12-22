# Estudo 8: da cor da ARTE 2D oficial para os TONS da textura, material por material.
# Uso: python -I medir_2d_3d_cor.py <M/models> <T> <arte/> <saida.json> <saida_prancha.png>
# Para cada espécie com arte: separa a arte e a textura em MATERIAIS (famílias de matiz) e conta os TONS de cada um
# (cel shading da arte: luz / base / sombra / brilho) × (rampa da textura), a faixa de luz, o giro de matiz e a
# saturação da luz para a sombra, e quanto da arte é brilho quase branco e contorno.
import colorsys, json, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

MD, TD, AD, SAIDA, PR = sys.argv[1:6]


def hls_arr(rgb):
    out = np.array([colorsys.rgb_to_hls(*(c / 255.0)) for c in rgb])
    return out[:, 0] * 360, out[:, 1], out[:, 2]


def kmeans(px, k, it=20, seed=1):
    rng = np.random.default_rng(seed)
    c = px[rng.choice(len(px), min(k, len(px)), replace=False)].astype(float)
    for _ in range(it):
        lab = ((px[:, None, :] - c[None]) ** 2).sum(-1).argmin(1)
        c = np.array([px[lab == i].mean(0) if (lab == i).any() else c[i] for i in range(len(c))])
    return c, np.bincount(lab, minlength=len(c)) / len(px)


def familias(cores, pesos):
    """Agrupa cores em famílias de matiz (cinzas à parte). Devolve lista de famílias: [(rgb, peso, h, l, s)...]."""
    h, l, s = hls_arr(np.array(cores))
    itens = sorted(zip(cores, pesos, h, l, s), key=lambda t: -t[1])
    fams = []
    for it in itens:
        cinza = it[4] < 0.12 or it[3] > 0.95
        for f in fams:
            ref = f[0]
            rc = ref[4] < 0.12 or ref[3] > 0.95
            if cinza and rc:
                f.append(it); break
            if not cinza and not rc:
                dh = min(abs(it[2] - ref[2]), 360 - abs(it[2] - ref[2]))
                if dh < 28:
                    f.append(it); break
        else:
            fams.append([it])
    return fams


def tons(fam, minimo=0.04):
    tot = sum(t[1] for t in fam)
    ts = sorted([t for t in fam if t[1] / tot >= minimo], key=lambda t: -t[3])   # claro → escuro
    return ts, tot


def medir(arte_png, tex_png):
    a = np.array(Image.open(arte_png).convert("RGBA")); a = a[a[..., 3] > 200][:, :3].astype(float)
    lum = (0.2126 * a[:, 0] + 0.7152 * a[:, 1] + 0.0722 * a[:, 2]) / 255
    contorno = float((lum < 0.13).mean())
    a = a[lum >= 0.13]
    rng = np.random.default_rng(2)
    if len(a) > 30000: a = a[rng.choice(len(a), 30000, replace=False)]
    ca, pa = kmeans(a, 16)
    t = np.array(Image.open(tex_png).convert("RGBA")); t = t[t[..., 3] > 200][:, :3]
    cores, cnt = np.unique(t, axis=0, return_counts=True)
    fa = familias([tuple(c) for c in ca], list(pa))
    ft = familias([tuple(c) for c in cores.astype(float)], list(cnt / cnt.sum()))
    res = []
    for f in fa:
        ts_a, tot_a = tons(f)
        if tot_a < 0.06 or len(ts_a) == 0:
            continue
        base_a = max(ts_a, key=lambda x: x[1])
        # família da textura de matiz mais próximo (e mesma "cinzice")
        melhor, dmin = None, 1e9
        for g in ft:
            ts_t, tot_t = tons(g, 0.02)
            if tot_t < 0.03 or not ts_t: continue
            bt = max(ts_t, key=lambda x: x[1])
            cz_a, cz_t = base_a[4] < 0.12, bt[4] < 0.12
            dh = 0 if (cz_a and cz_t) else (min(abs(bt[2] - base_a[2]), 360 - abs(bt[2] - base_a[2])) if not (cz_a or cz_t) else 999)
            d = dh + 60 * abs(bt[3] - base_a[3])
            if d < dmin: dmin, melhor = d, (ts_t, tot_t, bt)
        if not melhor or dmin > 60: continue
        ts_t, tot_t, base_t = melhor
        def faixa(ts): return float(ts[0][3] - ts[-1][3]) if len(ts) > 1 else 0.0
        def giro(ts):
            if len(ts) < 2: return 0.0
            d = ts[-1][2] - ts[0][2]; d = (d + 180) % 360 - 180; return float(d)
        def dsat(ts): return float(ts[-1][4] - ts[0][4]) if len(ts) > 1 else 0.0
        brilho_a = sum(x[1] for x in f if x[3] > base_a[3] + 0.18) / tot_a
        brilho_t = sum(x[1] for x in tons(melhor and next(g for g in ft if any(y is base_t for y in g)), 0)[0] if x[3] > base_t[3] + 0.18) / tot_t if True else 0
        res.append({"arte_tons": len(ts_a), "tex_tons": len(ts_t), "arte_faixa": round(faixa(ts_a), 3), "tex_faixa": round(faixa(ts_t), 3),
                    "arte_giro": round(giro(ts_a), 1), "tex_giro": round(giro(ts_t), 1), "arte_dsat": round(dsat(ts_a), 3), "tex_dsat": round(dsat(ts_t), 3),
                    "arte_peso": round(tot_a, 3), "base_dl": round(base_t[3] - base_a[3], 3), "base_ds": round(base_t[4] - base_a[4], 3),
                    "brilho_arte": round(brilho_a, 3), "brilho_tex": round(brilho_t, 3),
                    "arte_rgb": [list(map(int, x[0])) for x in ts_a], "tex_rgb": [list(map(int, x[0])) for x in ts_t]})
    return {"contorno_arte": round(contorno, 3), "materiais": res}


out = {}
for f in sorted(os.listdir(AD)):
    n = int(f.split(".")[0])
    pasta = next((p for p in os.listdir(MD) if p.startswith(f"{n:04d}_")), None)
    if not pasta: continue
    tdir = os.path.join(TD, pasta)
    gs = sorted(x for x in os.listdir(os.path.join(MD, pasta)) if x.endswith(".geo.json"))
    base = next((x for x in gs if "_male" in x), gs[0])[:-9]
    tp = os.path.join(tdir, base + ".png")
    if not os.path.exists(tp):
        tp = os.path.join(tdir, [x for x in sorted(os.listdir(tdir)) if x.endswith(".png") and "shiny" not in x and "alpha" not in x and "emissive" not in x][0])
    out[pasta] = medir(os.path.join(AD, f), tp)
json.dump(out, open(SAIDA, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
M = [m for v in out.values() for m in v["materiais"]]
med = lambda k: float(np.median([m[k] for m in M]))
print(f"espécies {len(out)} · materiais casados {len(M)}")
print(f"tons por material: arte {med('arte_tons'):.0f} · textura {med('tex_tons'):.0f}")
print(f"faixa de luz (claro−escuro): arte {med('arte_faixa'):.3f} · textura {med('tex_faixa'):.3f}")
print(f"giro de matiz claro→escuro: arte {med('arte_giro'):+.1f}° · textura {med('tex_giro'):+.1f}°")
print(f"saturação claro→escuro: arte {med('arte_dsat'):+.3f} · textura {med('tex_dsat'):+.3f}")
print(f"base da textura − base da arte: luz {med('base_dl'):+.3f} · saturação {med('base_ds'):+.3f}")
print(f"brilho quase branco (> base+0,18): arte {med('brilho_arte'):.3f} · textura {med('brilho_tex'):.3f} (média arte {np.mean([m['brilho_arte'] for m in M]):.3f} · textura {np.mean([m['brilho_tex'] for m in M]):.3f})")
print(f"contorno preto na arte (mediana) {np.median([v['contorno_arte'] for v in out.values()]):.3f}")
# prancha de paletas: por espécie, cada material: tons da arte | tons da textura
fn = ImageFont.truetype("arial.ttf", 13); fb = ImageFont.truetype("arialbd.ttf", 14)
linhas = [(k, m) for k, v in out.items() for m in v["materiais"]]
H = 30 * len(linhas) + 40
o = Image.new("RGB", (900, H), (255, 255, 255)); d = ImageDraw.Draw(o)
d.text((10, 8), "Paleta por material: tons da ARTE 2D (esq., claro → escuro) | tons da TEXTURA do Cobblemon (dir.)", font=fb, fill=(0, 0, 0))
y = 34; ant = None
for k, m in linhas:
    if k != ant: d.text((10, y + 7), k.split("_", 1)[1], font=fb, fill=(150, 0, 0)); ant = k
    x = 150
    for c in m["arte_rgb"]: d.rectangle([x, y, x + 26, y + 24], fill=tuple(c)); x += 28
    x = 480
    for c in m["tex_rgb"]: d.rectangle([x, y, x + 26, y + 24], fill=tuple(c)); x += 28
    d.text((440, y + 6), "→", font=fb, fill=(0, 0, 0))
    y += 30
o.save(PR)
