# Estudo 8: os MENORES detalhes da pintura do Cobblemon, pixel a pixel, nas faces sólidas grandes.
# Uso: python -I medir_pintura_fina.py <M/models> <T> <saida.json> <n_aleatorios> [ids fixos separados por vírgula]
# Para cada face sólida de pelo menos 6×6 px (cubo com os 3 lados ≥ 2), mede:
#   - MATERIAIS da face (cores do mesmo matiz agrupadas) e TONS de cada material (cores ordenadas pela luz);
#   - SALTOS entre vizinhos do mesmo material: 1 tom, 2 tons, 3+ (a pintura pula degraus?);
#   - MANCHAS (componentes da mesma cor): tamanho, forma (comprida na horizontal ou na vertical), pixel isolado;
#   - XADREZ: blocos 2×2 em ABAB (pontilhado clássico) × manchas;
#   - ONDE fica o tom mais claro e o mais escuro (altura na face, distância do centro → "travesseiro"?);
#   - FRONTEIRA entre materiais: comprimento dos trechos retos e serrilhado; a borda escurece?;
#   - BRILHO pontual: pixel 2+ tons acima do tom mais comum do material.
import colorsys, json, math, os, random, sys
from collections import Counter, deque
import numpy as np
from PIL import Image

MD, TD, SAIDA, NAL = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4])
FIXOS = sys.argv[5].split(",") if len(sys.argv) > 5 and sys.argv[5] else []


def uv_caixa(u, v, tam, espelho):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    f = {"east": [u, v + d, u + d, v + d + h], "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
         "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d],
         "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h]}
    if espelho:
        f["east"], f["west"] = f["west"], f["east"]
    return f


def hls(rgb):
    h, l, s = colorsys.rgb_to_hls(*(np.array(rgb[:3]) / 255.0))
    return h * 360, l, s


def materiais(cores):
    """Agrupa cores (RGB únicos) em materiais: matiz a menos de 25° e saturação parecida; cinzas juntos."""
    info = {c: hls(c) for c in cores}
    pai = {c: c for c in cores}

    def raiz(c):
        while pai[c] != c:
            pai[c] = pai[pai[c]]; c = pai[c]
        return c
    lista = list(cores)
    for i, a in enumerate(lista):
        ha, la, sa = info[a]
        for b in lista[i + 1:]:
            hb, lb, sb = info[b]
            cinza_a, cinza_b = sa < 0.12 or la < 0.08 or la > 0.95, sb < 0.12 or lb < 0.08 or lb > 0.95
            if cinza_a and cinza_b:
                junta = True
            elif cinza_a or cinza_b:
                junta = False
            else:
                dh = min(abs(ha - hb), 360 - abs(ha - hb))
                junta = dh < 25 and abs(sa - sb) < 0.3
            if junta:
                pai[raiz(a)] = raiz(b)
    grupos = {}
    for c in cores:
        grupos.setdefault(raiz(c), []).append(c)
    mat = {}
    for k, (r, cs) in enumerate(grupos.items()):
        cs = sorted(cs, key=lambda c: info[c][1], reverse=True)       # tom 0 = mais claro
        for t, c in enumerate(cs):
            mat[c] = (k, t, len(cs))
    return mat, info


def componentes(chaves):
    """Componentes 4-conexos de valores iguais. chaves: matriz de inteiros. Devolve lista de (valor, pixels)."""
    H, W = chaves.shape
    visto = np.zeros((H, W), bool); out = []
    for y in range(H):
        for x in range(W):
            if visto[y, x]:
                continue
            v = chaves[y, x]; fila = deque([(y, x)]); visto[y, x] = True; px = []
            while fila:
                a, b = fila.popleft(); px.append((a, b))
                for da, db in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    na, nb = a + da, b + db
                    if 0 <= na < H and 0 <= nb < W and not visto[na, nb] and chaves[na, nb] == v:
                        visto[na, nb] = True; fila.append((na, nb))
            out.append((v, px))
    return out


def medir_face(px):
    H, W = px.shape[:2]
    cores_l = [tuple(int(v) for v in p) for p in px.reshape(-1, 4)[:, :3]]
    cnt = Counter(cores_l)
    mat, info = materiais(list(cnt))
    ids = {c: i for i, c in enumerate(cnt)}
    chave = np.array([ids[c] for c in cores_l]).reshape(H, W)
    M = np.array([mat[c][0] for c in cores_l]).reshape(H, W)
    T = np.array([mat[c][1] for c in cores_l]).reshape(H, W)
    L = np.array([info[c][1] for c in cores_l]).reshape(H, W)
    r = {"area": H * W, "cores": len(cnt), "materiais": len(set(M.ravel()))}
    # tons por material (só materiais com ≥ 6% da face)
    tons = []
    for m in set(M.ravel()):
        sel = M == m
        if sel.mean() >= 0.06:
            tons.append(len(set(T[sel].ravel())))
    r["tons_por_material"] = tons
    # saltos entre vizinhos do mesmo material
    saltos = Counter()
    for dy, dx in ((0, 1), (1, 0)):
        a_m, b_m = M[:H - dy, :W - dx], M[dy:, dx:]
        a_t, b_t = T[:H - dy, :W - dx], T[dy:, dx:]
        mesmo = a_m == b_m
        d = np.abs(a_t - b_t)[mesmo]
        for k, v in Counter(d.tolist()).items():
            saltos[min(k, 3)] += v
    r["saltos"] = {str(k): v for k, v in saltos.items()}
    # manchas
    comp = componentes(chave)
    tam = [len(p) for _, p in comp]
    r["manchas_tam"] = Counter(min(t, 9) for t in tam)
    hor = ver = 0
    for _, p in comp:
        if len(p) < 3:
            continue
        ys = [a for a, _ in p]; xs = [b for _, b in p]
        dy, dx = max(ys) - min(ys) + 1, max(xs) - min(xs) + 1
        if dx >= 1.5 * dy: hor += 1
        elif dy >= 1.5 * dx: ver += 1
    r["manchas_hor"], r["manchas_ver"] = hor, ver
    # xadrez 2×2 (ABAB)
    a, b, c, d = chave[:-1, :-1], chave[:-1, 1:], chave[1:, :-1], chave[1:, 1:]
    r["xadrez"] = float(((a == d) & (b == c) & (a != b)).mean())
    # posição do tom mais claro / mais escuro do material dominante
    m0 = Counter(M.ravel().tolist()).most_common(1)[0][0]
    sel = M == m0
    tmax = T[sel].max()
    yy, xx = np.mgrid[0:H, 0:W]
    claro = sel & (T == 0); escuro = sel & (T == tmax)
    if tmax > 0 and claro.any() and escuro.any():
        r["claro_y"] = float((yy[claro] / max(1, H - 1)).mean()); r["escuro_y"] = float((yy[escuro] / max(1, H - 1)).mean())
        cen = lambda m: float(np.hypot((yy[m] - (H - 1) / 2) / H, (xx[m] - (W - 1) / 2) / W).mean())
        r["claro_centro"], r["escuro_centro"], r["media_centro"] = cen(claro), cen(escuro), cen(sel)
    # fronteira entre materiais: trechos retos ao longo de cada linha/coluna
    if r["materiais"] > 1:
        bh = M[:, 1:] != M[:, :-1]          # fronteira vertical entre colunas
        bv = M[1:, :] != M[:-1, :]          # fronteira horizontal entre linhas
        runs = []
        for col in range(bh.shape[1]):      # trechos contínuos da mesma fronteira vertical
            k = 0
            for y in range(H):
                if bh[y, col]: k += 1
                elif k: runs.append(k); k = 0
            if k: runs.append(k)
        for row in range(bv.shape[0]):
            k = 0
            for x in range(W):
                if bv[row, x]: k += 1
                elif k: runs.append(k); k = 0
            if k: runs.append(k)
        r["fronteira_trecho_med"] = float(np.median(runs)) if runs else None
        r["fronteira_trechos"] = len(runs)
        # a borda do material escurece? (pixel do material vizinho de outro material × miolo)
        borda = np.zeros((H, W), bool)
        borda[:, 1:] |= bh; borda[:, :-1] |= bh; borda[1:, :] |= bv; borda[:-1, :] |= bv
        bs, ms = sel & borda, sel & ~borda
        if bs.sum() >= 3 and ms.sum() >= 3:
            r["borda_lum"] = float(L[bs].mean() - L[ms].mean())
    # brilho pontual: pixel 2+ tons acima do tom mais comum do material dominante
    moda = Counter(T[sel].tolist()).most_common(1)[0][0]
    r["brilho_pontual"] = float((sel & (T <= moda - 2)).sum() / max(1, sel.sum()))
    r["sombra_pontual"] = float((sel & (T >= moda + 2)).sum() / max(1, sel.sum()))
    return r


def medir_modelo(pasta, tdir):
    gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    if not gs:
        return None
    g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
    tp = os.path.join(tdir, base + ".png")
    if not os.path.exists(tp):
        cand = [f for f in sorted(os.listdir(tdir)) if f.endswith(".png") and "shiny" not in f and "alpha" not in f and "emissive" not in f]
        if not cand:
            return None
        tp = os.path.join(tdir, cand[0])
    geo = json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))["minecraft:geometry"][0]
    tex = np.array(Image.open(tp).convert("RGBA"))
    d = geo["description"]
    ex, ey = tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0])
    faces, vistos = [], set()
    for b in geo["bones"]:
        if any(k in b["name"].lower() for k in ("eye", "pupil", "lid", "ditto", "mouth")):
            continue
        for c in b.get("cubes", []):
            s = [abs(x) for x in c["size"]]
            if min(s) < 2:
                continue
            uv = c.get("uv", [0, 0])
            if isinstance(uv, dict):
                rets = {k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]] for k, f in uv.items()}
            else:
                rets = uv_caixa(uv[0], uv[1], s, c.get("mirror", b.get("mirror", False)))
            for nome, rr in rets.items():
                if nome in ("up", "down"):
                    continue
                x1, x2 = sorted((rr[0] * ex, rr[2] * ex)); y1, y2 = sorted((rr[1] * ey, rr[3] * ey))
                k = (round(x1), round(y1), round(x2), round(y2))
                if k in vistos or k[2] - k[0] < 6 or k[3] - k[1] < 6:
                    continue
                vistos.add(k)
                px = tex[k[1]:k[3], k[0]:k[2]]
                if px.shape[0] < 6 or px.shape[1] < 6 or (px[..., 3] < 250).any():
                    continue
                try:
                    f = medir_face(px)
                except Exception:
                    continue
                f["lado"] = nome; faces.append(f)
    return {"faces": faces}


todos = sorted(os.listdir(MD))
random.seed(7)
esc = [t for t in todos if t in FIXOS] + random.sample([t for t in todos if t not in FIXOS], min(NAL, len(todos)))
res = {}
for t in esc:
    tdir = os.path.join(TD, t)
    if not os.path.isdir(tdir):
        continue
    try:
        m = medir_modelo(os.path.join(MD, t), tdir)
    except Exception as e:
        print("falhou", t, e); continue
    if m and m["faces"]:
        res[t] = m
json.dump(res, open(SAIDA, "w", encoding="utf-8"), default=lambda o: dict(o) if isinstance(o, Counter) else str(o))

# ---------------- resumo ----------------
F = [f for m in res.values() for f in m["faces"]]
print(f"modelos {len(res)} · faces {len(F)}")
def med(v, p=50): v = [x for x in v if x is not None]; return float(np.percentile(v, p)) if v else float("nan")
print("cores por face med", med([f["cores"] for f in F]), "| materiais por face med", med([f["materiais"] for f in F]))
tp = [t for f in F for t in f["tons_por_material"]]
print("tons por material (≥6% da face): med", med(tp), "p75", med(tp, 75), "| distribuição", Counter(min(t, 6) for t in tp))
S = Counter()
for f in F:
    for k, v in f["saltos"].items(): S[k] += v
tot = sum(v for k, v in S.items() if k != "0")
print("saltos entre vizinhos do mesmo material (sem contar iguais): 1 tom %.0f%% · 2 tons %.0f%% · 3+ %.0f%% | iguais %.0f%% do total" %
      (100 * S["1"] / tot, 100 * S["2"] / tot, 100 * S["3"] / tot, 100 * S["0"] / sum(S.values())))
MT = Counter()
for f in F:
    for k, v in f["manchas_tam"].items(): MT[int(k)] += v
tm = sum(MT.values())
print("manchas (mesma cor, 4-conexas) por tamanho:", {k: f"{100*v/tm:.0f}%" for k, v in sorted(MT.items())}, "(9 = 9+)")
h, v = sum(f["manchas_hor"] for f in F), sum(f["manchas_ver"] for f in F)
print("manchas compridas (≥3 px): horizontais %d · verticais %d (razão %.2f)" % (h, v, h / max(1, v)))
print("xadrez 2×2 ABAB: med %.3f · p90 %.3f · faces com algum %.0f%%" % (med([f["xadrez"] for f in F]), med([f["xadrez"] for f in F], 90), 100 * np.mean([f["xadrez"] > 0 for f in F])))
print("tom mais claro: altura média %.2f (0 = topo) · mais escuro %.2f" % (med([f.get("claro_y") for f in F]), med([f.get("escuro_y") for f in F])))
print("distância do centro: claro %.3f · escuro %.3f · média do material %.3f" % (med([f.get("claro_centro") for f in F]), med([f.get("escuro_centro") for f in F]), med([f.get("media_centro") for f in F])))
print("fronteira entre materiais: trecho reto med %.1f px · borda do material: Δluz med %+.3f" % (med([f.get("fronteira_trecho_med") for f in F]), med([f.get("borda_lum") for f in F])))
print("brilho pontual (2+ tons acima da moda) med %.3f p90 %.3f · sombra pontual med %.3f p90 %.3f" % (med([f["brilho_pontual"] for f in F]), med([f["brilho_pontual"] for f in F], 90), med([f["sombra_pontual"] for f in F]), med([f["sombra_pontual"] for f in F], 90)))
for lado in ("north", "east", "west", "south"):
    G = [f for f in F if f["lado"] == lado]
    if G:
        print(f"  {lado:5s} n={len(G):5d} claro_y {med([f.get('claro_y') for f in G]):.2f} escuro_y {med([f.get('escuro_y') for f in G]):.2f}")
