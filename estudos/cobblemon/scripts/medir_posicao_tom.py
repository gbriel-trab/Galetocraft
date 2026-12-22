# Estudo 8: ONDE cai cada tom numa face (perfil por linha e por coluna, quina × beira × miolo), no material dominante.
# Uso: python -I medir_posicao_tom.py <M/models> <T> <n_aleatorios> [ids fixos] [--nossos]
# Tom normalizado: 0 = tom mais claro do material na face, 1 = mais escuro.
import json, math, os, random, sys
import numpy as np
from collections import Counter
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from prancha_pintura_util import uv_caixa, materiais  # noqa: E402

MD, TD, NAL = sys.argv[1], sys.argv[2], int(sys.argv[3])
FIX = sys.argv[4].split(",") if len(sys.argv) > 4 and sys.argv[4] else []
LIN, COL = np.zeros(5), np.zeros(5); NL, NC = np.zeros(5), np.zeros(5)
zona = {"quina": [], "beira": [], "miolo": []}
lados = {"north": [], "east": [], "west": [], "south": []}


def face(px, nome="north"):
    H, W = px.shape[:2]
    if H < 6 or W < 6:
        return None
    cores = [tuple(int(v) for v in p[:3]) for p in px.reshape(-1, 4)]
    mat = materiais(list(set(cores)))
    M = np.array([mat[c][0] for c in cores]).reshape(H, W)
    T = np.array([mat[c][1] / max(1, mat[c][2] - 1) for c in cores]).reshape(H, W)
    m0 = Counter(M.ravel().tolist()).most_common(1)[0][0]
    if max(mat[c][2] for c in cores if mat[c][0] == m0) < 3:
        return None
    sel = M == m0
    yy, xx = np.mgrid[0:H, 0:W]
    for k in range(5):
        a = sel & (np.floor(yy / H * 5) == k)
        if a.any(): LIN[k] += T[a].mean(); NL[k] += 1
        dc = np.abs(xx - (W - 1) / 2) / ((W - 1) / 2)           # 0 no meio, 1 na beira
        b = sel & (np.minimum(np.floor(dc * 5), 4) == k)
        if b.any(): COL[k] += T[b].mean(); NC[k] += 1
    t3 = max(1, W // 3)
    esq, dir_ = sel[:, :t3], sel[:, W - t3:]
    if esq.any() and dir_.any() and nome in lados:
        lados[nome].append(T[:, :t3][esq].mean() - T[:, W - t3:][dir_].mean())   # >0: esquerda mais escura
    borda = (yy == 0) | (yy == H - 1) | (xx == 0) | (xx == W - 1)
    quina = ((yy == 0) | (yy == H - 1)) & ((xx == 0) | (xx == W - 1))
    for nome, m in (("quina", quina), ("beira", borda & ~quina), ("miolo", ~borda)):
        if (sel & m).any(): zona[nome].append(T[sel & m].mean())
    return True


todos = sorted(os.listdir(MD)); random.seed(7)
esc = [t for t in todos if t in FIX] + (random.sample([t for t in todos if t not in FIX], min(NAL, len(todos))) if NAL else [])
nf = 0
for tid in esc:
    try:
        pasta = os.path.join(MD, tid); gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
        g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
        tdir = os.path.join(TD, tid); tp = os.path.join(tdir, base + ".png")
        if not os.path.exists(tp):
            tp = os.path.join(tdir, [f for f in sorted(os.listdir(tdir)) if f.endswith(".png") and "shiny" not in f and "alpha" not in f and "emissive" not in f][0])
        geo = json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))["minecraft:geometry"][0]
        tex = np.array(Image.open(tp).convert("RGBA"))
    except Exception:
        continue
    d = geo["description"]; ex, ey = tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0])
    vistos = set()
    for b in geo["bones"]:
        if any(k in b["name"].lower() for k in ("eye", "pupil", "lid", "ditto", "mouth", "locator")): continue
        for c in b.get("cubes", []):
            s = [abs(x) for x in c["size"]]
            if min(s) < 2: continue
            uv = c.get("uv", [0, 0])
            rets = ({k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]] for k, f in uv.items()}
                    if isinstance(uv, dict) else uv_caixa(uv[0], uv[1], s, c.get("mirror", b.get("mirror", False))))
            for nome, r in rets.items():
                if nome not in ("north", "east", "west", "south"): continue
                x1, x2 = sorted((r[0] * ex, r[2] * ex)); y1, y2 = sorted((r[1] * ey, r[3] * ey))
                k = (round(x1), round(y1), round(x2), round(y2))
                if k in vistos or k[2] - k[0] < 6 or k[3] - k[1] < 6: continue
                vistos.add(k); px = tex[k[1]:k[3], k[0]:k[2]]
                if (px[..., 3] < 250).any(): continue
                if face(px, nome): nf += 1
print(f"faces com ≥3 tons no material dominante: {nf}")
print("tom médio por FAIXA DE ALTURA (topo → base):", " ".join(f"{v:.2f}" for v in LIN / np.maximum(NL, 1)))
print("tom médio do MEIO para a BEIRA (colunas):   ", " ".join(f"{v:.2f}" for v in COL / np.maximum(NC, 1)))
print("tom médio: quina %.2f · beira %.2f · miolo %.2f" % tuple(np.mean(zona[k]) for k in ("quina", "beira", "miolo")))
for k, v in lados.items():
    if v: print(f"  face {k:5s}: tom(terço esquerdo) − tom(terço direito) med {np.median(v):+.3f} · média {np.mean(v):+.3f} (n={len(v)})")
