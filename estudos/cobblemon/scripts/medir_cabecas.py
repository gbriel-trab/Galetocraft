# Estudo 9: CABEÇAS, OLHOS e BICOS do Cobblemon — construção, proporção, peças e pintura.
# Uso: python -I medir_cabecas.py <M/models> <T> <saida.json>
# Por modelo (pose de repouso da geometria, sem animação):
#  - CABEÇA: o osso "head" e tudo abaixo dele; a MASSA (cubos sólidos que não são olho/pálpebra/boca/bico/orelha/
#    crista) → caixa (largura, altura, fundo), nº de cubos, cubos girados, inflate; altura da cabeça ÷ altura do bicho.
#  - OLHOS: cubos dos ossos eye/pupil/iris; tamanho, de frente ou de lado, quanto saltam da face, altura na cabeça,
#    distância entre os olhos; pálpebras (variantes de expressão); pintura da face de fora (cores, branco, brilho).
#  - BOCA: mandíbula/boca à parte.
#  - BICO: cubos dos ossos beak/bill (+ mandíbula de ave); comprimento, largura na base e na ponta, nº de peças,
#    gancho (cubo girado para baixo), posição na cabeça, cores e luz por face.
import json, math, os, re, sys
from collections import Counter
import numpy as np
from PIL import Image

MD, TD, SAIDA = sys.argv[1:4]


def rot(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def em_volta(A, p):
    p = np.array(p, float); return A, p - A @ p


def compor(M, N):
    return M[0] @ N[0], M[0] @ N[1] + M[1]


def uv_caixa(u, v, tam):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    return {"east": [u, v + d, u + d, v + d + h], "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
            "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d],
            "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h]}


CAT = [("palpebra", r"lid|palpebra"), ("sobrancelha", r"brow|sobrancelha"), ("olho", r"eye|pupil|iris|olho"), ("bico", r"beak|bill|bico"),
       ("boca", r"mouth|jaw|tongue|teeth|tooth|fang|lip|barbela"), ("orelha", r"ear"),
       ("topo", r"hair|crest|plume|tuft|horn|feather|mane|fringe|antenna|spike|comb|leaf|flower|flame|fire|crista|penacho|mecha|topete")]


def cat(nome):
    n = nome.lower()
    for c, p in CAT:
        if re.search(p, n): return c
    return "massa"


def lum(px): return (0.2126 * px[..., 0] + 0.7152 * px[..., 1] + 0.0722 * px[..., 2]) / 255


def medir(tid):
    pasta = os.path.join(MD, tid); gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    if not gs: return None
    g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
    geo = json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))["minecraft:geometry"][0]
    ossos = {b["name"]: b for b in geo["bones"]}
    filhos = {}
    for b in geo["bones"]: filhos.setdefault(b.get("parent"), []).append(b["name"])
    cabeca = next((n for n in ("head", "Head", "cabeca") if n in ossos), None)
    if not cabeca:
        return None
    tex = None
    tdir = os.path.join(TD, tid)
    if os.path.isdir(tdir):
        tp = os.path.join(tdir, base + ".png")
        if not os.path.exists(tp):
            c = [f for f in sorted(os.listdir(tdir)) if f.endswith(".png") and "shiny" not in f and "alpha" not in f and "emissive" not in f]
            tp = os.path.join(tdir, c[0]) if c else None
        if tp: tex = np.array(Image.open(tp).convert("RGBA"))
    d = geo["description"]
    esc = (tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0])) if tex is not None else (1, 1)
    pecas = []

    def andar(nome, M, sob_cabeca, cat_pai):
        b = ossos[nome]
        if "ditto" in nome.lower() or nome.lower().startswith("locator"): return
        p = b.get("pivot", [0, 0, 0]); r = b.get("rotation", [0, 0, 0])
        Mn = compor(M, em_volta(rot(-r[0], -r[1], r[2]), (-p[0], p[1], p[2])))
        dentro = sob_cabeca or nome == cabeca
        c_aqui = cat(nome) if dentro and nome != cabeca else ("massa" if dentro else None)
        # filho sem nome próprio herda só olho/pálpebra (no Blaziken o rosto e a sobrancelha são filhos do BICO: não são bico)
        if cat_pai in ("olho", "palpebra") and c_aqui == "massa": c_aqui = cat_pai
        for c in b.get("cubes", []):
            o, s, i = c["origin"], [abs(v) for v in c["size"]], c.get("inflate", 0)
            de = np.array([-(o[0] + s[0]) - i, o[1] - i, o[2] - i]); ate = np.array([-o[0] + i, o[1] + s[1] + i, o[2] + s[2] + i])
            Mc = Mn; cr = c.get("rotation")
            if cr and any(abs(x) > 1e-9 for x in cr):
                cp = c.get("pivot", [0, 0, 0]); Mc = compor(Mn, em_volta(rot(-cr[0], -cr[1], cr[2]), (-cp[0], cp[1], cp[2])))
            cant = np.array([[x, y, z] for x in (de[0], ate[0]) for y in (de[1], ate[1]) for z in (de[2], ate[2])])
            W = (Mc[0] @ cant.T).T + Mc[1]
            pecas.append({"osso": nome, "cat": c_aqui, "tam": s, "plano": min(s) < 1e-6, "girado": bool(cr and any(abs(x) > 1e-9 for x in cr)),
                          "inflate": i, "min": W.min(0).tolist(), "max": W.max(0).tolist(), "uv": c.get("uv", [0, 0]),
                          "R": Mc[0].tolist()})
        for f in filhos.get(nome, []): andar(f, Mn, dentro, c_aqui if dentro and nome != cabeca else (None if not dentro else "massa"))

    for raiz in filhos.get(None, []): andar(raiz, (np.eye(3), np.zeros(3)), False, None)
    todos = [p for p in pecas]
    if not todos: return None
    ymin = min(p["min"][1] for p in todos); ymax = max(p["max"][1] for p in todos)
    H = ymax - ymin
    cab = [p for p in pecas if p["cat"] is not None]
    massa = [p for p in cab if p["cat"] == "massa" and not p["plano"]]
    if not massa: return None
    mn = np.min([p["min"] for p in massa], 0); mx = np.max([p["max"] for p in massa], 0)
    caixa = (mx - mn).tolist()
    cabe = np.min([p["min"] for p in cab], 0); cabx = np.max([p["max"] for p in cab], 0)
    r = {"id": tid, "altura": H, "cabeca": caixa, "cabeca_y": float((mn[1] - ymin) / H) if H else None,
         "cab_alt_rel": caixa[1] / H if H else None, "cab_larg_rel": caixa[0] / H if H else None,
         "massa_cubos": len(massa), "massa_girados": sum(p["girado"] for p in massa), "massa_inflate": sum(abs(p["inflate"]) > 0 for p in massa),
         "cab_pecas": len(cab), "cab_planos": sum(p["plano"] for p in cab),
         "cats": dict(Counter(p["cat"] for p in cab)), "palpebras": sorted({p["osso"] for p in cab if p["cat"] == "palpebra"})}
    # ---------- olhos: o maior cubo de olho de cada lado ----------
    olhos = [p for p in cab if p["cat"] == "olho"]
    if olhos:
        lados = {}
        for p in olhos:
            cx = (p["min"][0] + p["max"][0]) / 2; k = "e" if cx > (mn[0] + mx[0]) / 2 else "d"
            area = sorted(p["tam"])[-1] * sorted(p["tam"])[-2]
            if k not in lados or area > lados[k][0]: lados[k] = (area, p)
        ols = [v[1] for v in lados.values()]
        o = ols[0]; s = o["tam"]
        # de frente ou de lado: o lado fino do cubo do olho
        fino = int(np.argmin(s)) if min(s) <= 1 or True else None
        dirc = {0: "lado", 1: "cima", 2: "frente"}[int(np.argmin(s))]
        omin, omax = np.array(o["min"]), np.array(o["max"])
        larg = sorted(s)[-1]; alt = s[1] if dirc != "cima" else sorted(s)[-2]
        r["olho"] = {"n_cubos": len(olhos), "tam": s, "direcao": dirc, "alt_rel": float(s[1] / caixa[1]) if caixa[1] else None,
                     "larg_rel": float(s[0] / caixa[0]) if caixa[0] and dirc == "frente" else None,
                     "y_rel": float(((omin[1] + omax[1]) / 2 - mn[1]) / caixa[1]) if caixa[1] else None,
                     "salta": float(mn[2] - omin[2]) if dirc == "frente" else float(max(omax[0] - mx[0], mn[0] - omin[0])),
                     "separacao": float(abs((ols[0]["min"][0] + ols[0]["max"][0]) / 2 - (ols[1]["min"][0] + ols[1]["max"][0]) / 2) / caixa[0]) if len(ols) == 2 and caixa[0] else None}
        # pintura da face de fora do olho
        if tex is not None and not isinstance(o["uv"], dict):
            face = {"frente": "north", "lado": "east" if (omin[0] + omax[0]) / 2 > (mn[0] + mx[0]) / 2 else "west", "cima": "up"}[dirc]
            rr = uv_caixa(o["uv"][0], o["uv"][1], o["tam"])[face]
            x1, x2 = sorted((rr[0] * esc[0], rr[2] * esc[0])); y1, y2 = sorted((rr[1] * esc[1], rr[3] * esc[1]))
            px = tex[int(round(y1)):int(round(y2)), int(round(x1)):int(round(x2))]
            if px.size and (px[..., 3] > 0).any():
                op = px[px[..., 3] > 0][:, :3].astype(float); L = lum(op)
                cores = {tuple(c) for c in op.astype(int)}
                r["olho"]["pint"] = {"px": [px.shape[1], px.shape[0]], "cores": len(cores), "branco": float((L > 0.85).mean()),
                                     "escuro": float((L < 0.2).mean()), "colorido": float(((L >= 0.2) & (L <= 0.85)).mean())}
                # brilho: pixel muito claro com vizinho muito escuro (reflexo dentro da pupila/íris)
                LL = np.full(px.shape[:2], np.nan); m = px[..., 3] > 0; LL[m] = lum(px[m][:, :3].astype(float))
                brilho = 0
                for y in range(px.shape[0]):
                    for x in range(px.shape[1]):
                        if not (LL[y, x] > 0.85): continue
                        viz = [LL[y + a, x + b] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= y + a < px.shape[0] and 0 <= x + b < px.shape[1]]
                        if sum(1 for v in viz if v == v and v < 0.3) >= 2: brilho += 1
                r["olho"]["pint"]["brilho_px"] = brilho
    # ---------- boca ----------
    r["boca"] = sum(1 for p in cab if p["cat"] == "boca")
    # ---------- bico ----------
    bico = [p for p in cab if p["cat"] == "bico"]
    if bico:
        bmin = np.min([p["min"] for p in bico], 0); bmax = np.max([p["max"] for p in bico], 0)
        comp = float(mn[2] - bmin[2])                                     # quanto sai da frente da cabeça
        cubos = sorted([p for p in bico if not p["plano"]], key=lambda p: p["min"][2])
        ponta, base_ = (cubos[0], cubos[-1]) if cubos else (None, None)
        r["bico"] = {"pecas": len(bico), "cubos": len(cubos), "planos": sum(p["plano"] for p in bico), "girados": sum(p["girado"] for p in bico),
                     "comp": comp, "comp_rel": comp / caixa[2] if caixa[2] else None,
                     "larg_rel": float((bmax[0] - bmin[0]) / caixa[0]) if caixa[0] else None,
                     "alt_rel": float((bmax[1] - bmin[1]) / caixa[1]) if caixa[1] else None,
                     "y_rel": float(((bmin[1] + bmax[1]) / 2 - mn[1]) / caixa[1]) if caixa[1] else None,
                     "larg_base": float(base_["max"][0] - base_["min"][0]) if base_ else None,
                     "larg_ponta": float(ponta["max"][0] - ponta["min"][0]) if ponta else None,
                     "mandibula": any(p["cat"] == "boca" for p in cab)}
        # cor do bico: luz média por face do cubo maior (cima/frente/lado/baixo)
        if tex is not None and cubos:
            cb = max(cubos, key=lambda p: p["tam"][0] * p["tam"][1] * p["tam"][2])
            if not isinstance(cb["uv"], dict):
                luz = {}; cores = set()
                for f, rr in uv_caixa(cb["uv"][0], cb["uv"][1], cb["tam"]).items():
                    x1, x2 = sorted((rr[0] * esc[0], rr[2] * esc[0])); y1, y2 = sorted((rr[1] * esc[1], rr[3] * esc[1]))
                    px = tex[int(round(y1)):int(round(y2)), int(round(x1)):int(round(x2))]
                    if px.size and (px[..., 3] > 0).any():
                        op = px[px[..., 3] > 0][:, :3].astype(float); luz[f] = float(lum(op).mean())
                        cores |= {tuple(c) for c in op.astype(int)}
                        if f in ("east", "west") and px.shape[0] >= 2:
                            Lr = [float(lum(px[y][px[y][..., 3] > 0][:, :3].astype(float)).mean()) if (px[y][..., 3] > 0).any() else np.nan for y in range(px.shape[0])]
                            r["bico"].setdefault("linhas_lado", Lr)
                r["bico"]["luz"] = luz; r["bico"]["cores"] = len(cores)
    return r


res = []
for tid in sorted(os.listdir(MD)):
    try:
        m = medir(tid)
    except Exception as e:
        m = None
    if m: res.append(m)
json.dump(res, open(SAIDA, "w", encoding="utf-8"), ensure_ascii=False, indent=0, default=float)
print("modelos com osso head e massa:", len(res))
