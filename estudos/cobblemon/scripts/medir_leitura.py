"""Estudo 5: o que faz um modelo "ler" como criatura no jogo.

Mede, nos nossos aprovados e nos bípedes do Cobblemon, as grandezas que separam a Esporocó (nota 10 do dono)
do Cocórrego e do Pirococó: anatomia visível (pescoço, perna exposta, cabeça separada), caixote (quanto a
silhueta enche o retângulo), planos e paleta.

Uso: python -I medir_leitura.py <saida.json> <id>=<geo.json>[|<png>] ...
"""
import json
import math
import sys

import numpy as np
from PIL import Image


def rot_matrix(rx, ry, rz):
    rx, ry, rz = (math.radians(v) for v in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


CAT = [
    ("cabeca", ("head", "cabeca", "skull")),
    ("pescoco", ("neck", "pescoco")),
    ("perna", ("leg", "perna", "foot", "pe_", "toe", "dedo", "ankle", "thigh", "coxa")),
    ("braco", ("arm", "asa", "wing", "manga", "hand", "mao", "finger")),
    ("tronco", ("body", "torso", "chest", "corpo", "belly", "hip", "waist", "capuz")),
]


def categoria(nome, pai_cat):
    n = nome.lower()
    for cat, chaves in CAT:
        if cat == "pescoco" and any(k in n for k in chaves):
            return cat
    for cat, chaves in CAT:
        if any(n.startswith(k) or ("_" + k) in n or k == n for k in chaves):
            return cat
    return pai_cat


def carregar(caminho):
    g = json.load(open(caminho, encoding="utf-8"))["minecraft:geometry"][0]
    ossos = {b["name"]: b for b in g["bones"]}
    return g, ossos


def mundo(ossos, nome, cache):
    if nome in cache:
        return cache[nome]
    b = ossos[nome]
    piv = np.array(b.get("pivot", [0, 0, 0]), float)
    R = rot_matrix(*b.get("rotation", [0, 0, 0]))
    local = (R, piv)
    pai = b.get("parent")
    cadeia = [local] + (mundo(ossos, pai, cache) if pai in ossos else [])
    cache[nome] = cadeia
    return cadeia


def aplicar(cadeia, pts):
    for R, piv in cadeia:
        pts = (pts - piv) @ R.T + piv
    return pts


def pontos_cubo(c):
    o = np.array(c["origin"], float)
    s = np.array(c["size"], float)
    inf = c.get("inflate", 0)
    o, s = o - inf, s + 2 * inf
    eixos = [np.linspace(0, max(v, 0.0), max(2, int(math.ceil(v * 2)) + 1)) for v in s]
    gx, gy, gz = np.meshgrid(*eixos, indexing="ij")
    p = np.stack([gx.ravel(), gy.ravel(), gz.ravel()], 1) + o
    if "rotation" in c:
        piv = np.array(c.get("pivot", o + s / 2), float)
        p = (p - piv) @ rot_matrix(*c["rotation"]).T + piv
    return p


def medir(caminho, png=None):
    g, ossos = carregar(caminho)
    cache, cats = {}, {}
    for b in g["bones"]:
        pai = b.get("parent")
        cats[b["name"]] = categoria(b["name"], cats.get(pai, "outro"))
    todos, por_cat, cubos, planos, vols = [], {}, 0, 0, []
    tronco_proprio = []
    for b in g["bones"]:
        cad = mundo(ossos, b["name"], cache)
        for c in b.get("cubes", []):
            cubos += 1
            s = c["size"]
            if min(s) == 0:
                planos += 1
            else:
                vols.append(s[0] * s[1] * s[2])
            p = aplicar(cad, pontos_cubo(c))
            todos.append(p)
            por_cat.setdefault(cats[b["name"]], []).append(p)
            if cats[b["name"]] == "tronco" and min(s) > 0:
                tronco_proprio.append(p)
    P = np.concatenate(todos)
    y0 = P[:, 1].min()
    H = P[:, 1].max() - y0

    def bbox(lst):
        if not lst:
            return None
        q = np.concatenate(lst)
        return q.min(0), q.max(0)

    def silhueta(eixo_h):
        q = P[:, [eixo_h, 1]]
        q = np.floor(q - q.min(0)).astype(int)
        m = np.zeros(q.max(0) + 1, bool)
        m[q[:, 0], q[:, 1]] = True
        area = m.sum()
        # perímetro em pixels (bordas expostas)
        pad = np.pad(m, 1)
        per = sum((pad[1:-1, 1:-1] & ~np.roll(pad, s, a)[1:-1, 1:-1]).sum() for a in (0, 1) for s in (1, -1))
        larg = m.sum(0)  # largura por linha (y)
        return m, area, per, larg

    mf, af, pf, larg = silhueta(0)
    ml, al, pl, _ = silhueta(2)
    W = mf.shape[0]
    D = ml.shape[0]

    r = {"cubos": cubos, "planos_pct": round(100 * planos / max(cubos, 1)), "altura_u": round(H, 1),
         "larg_sobre_alt": round(W / H, 2), "prof_sobre_alt": round(D / H, 2),
         "caixote_frente": round(af / (mf.shape[0] * mf.shape[1]), 2),
         "caixote_lado": round(al / (ml.shape[0] * ml.shape[1]), 2),
         "recorte_frente": round(pf / math.sqrt(af), 1),
         "maior_cubo_pct_vol": round(100 * max(vols) / sum(vols)) if vols else 0}

    # perfil de largura em 10 faixas (de baixo para cima), normalizado pela largura máxima
    faixas = np.array_split(larg, 10)
    r["perfil_largura"] = [round(float(f.max()) / W, 2) for f in faixas]
    r["base_larg"] = round(float(np.mean(r["perfil_largura"][:3])), 2)  # terço de baixo / maior largura
    # simetria da silhueta de frente (1 = estátua espelhada)
    r["simetria"] = round(float((mf & mf[::-1]).sum() / (mf | mf[::-1]).sum()), 2)
    # cintura: menor largura entre 25% e 60% da altura relativa à maior largura acima
    meio = larg[int(len(larg) * .25):int(len(larg) * .6)]
    acima = larg[int(len(larg) * .6):]
    r["cintura"] = round(float(meio.min()) / max(float(acima.max()), 1), 2) if len(meio) and len(acima) else None

    bc = bbox(por_cat.get("cabeca", []))
    bt = bbox(tronco_proprio)
    bp = bbox(por_cat.get("perna", []))
    if bc:
        # crânio = só os cubos sólidos do osso da cabeça (sem cabelo/crista)
        nomes_cab = [b["name"] for b in g["bones"] if b["name"].lower() in ("head", "cabeca")]
        cr = []
        for n in nomes_cab:
            cad = mundo(ossos, n, cache)
            for c in ossos[n].get("cubes", []):
                if min(c["size"]) > 0:
                    cr.append(aplicar(cad, pontos_cubo(c)))
        if cr:
            q = np.concatenate(cr)
            r["cranio_alt_sobre_H"] = round((q[:, 1].max() - q[:, 1].min()) / H, 2)
            r["cranio_larg_u"] = round(q[:, 0].max() - q[:, 0].min(), 1)
            r["cranio_larg_sobre_H"] = round((q[:, 0].max() - q[:, 0].min()) / H, 2)
            if bt:
                r["cranio_larg_sobre_tronco"] = round((q[:, 0].max() - q[:, 0].min()) / (bt[1][0] - bt[0][0]), 2)
                r["vao_cabeca_tronco_sobre_H"] = round((q[:, 1].min() - bt[1][1]) / H, 2)
        r["cabeca_total_alt_sobre_H"] = round((bc[1][1] - bc[0][1]) / H, 2)
    if bt:
        r["tronco_base_sobre_H"] = round((bt[0][1] - y0) / H, 2)  # quanto de perna aparece
        r["tronco_alt_sobre_H"] = round((bt[1][1] - bt[0][1]) / H, 2)
        r["tronco_larg_sobre_H"] = round((bt[1][0] - bt[0][0]) / H, 2)
    if bp:
        # perna fina? menor largura x dos cubos sólidos de perna acima do pé
        pass
    r["tem_pescoco"] = "pescoco" in por_cat
    if png:
        r.update(paleta(png))
    return r


def paleta(png):
    im = np.asarray(Image.open(png).convert("RGBA")).reshape(-1, 4)
    im = im[im[:, 3] > 128][:, :3] / 255.0
    mx, mn = im.max(1), im.min(1)
    v = mx
    s = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1e-6), 0)
    rgb = im
    h = np.zeros(len(im))
    d = np.maximum(mx - mn, 1e-6)
    r_, g_, b_ = rgb.T
    h = np.where(mx == r_, ((g_ - b_) / d) % 6, np.where(mx == g_, (b_ - r_) / d + 2, (r_ - g_) / d + 4)) * 60
    croma = s > 0.25
    bins = np.histogram(h[croma], bins=12, range=(0, 360))[0]
    frac = bins / max(len(im), 1)
    familias = int((frac > 0.06).sum())
    # luminância relativa e contraste
    L = 0.2126 * r_ + 0.7152 * g_ + 0.0722 * b_
    return {"familias_de_cor": familias, "sat_media": round(float(s.mean()), 2),
            "pct_muito_saturado": round(100 * float((s > 0.7).mean())),
            "pct_quase_branco": round(100 * float((L > 0.8).mean())),
            "pct_escuro": round(100 * float((L < 0.15).mean())),
            "desvio_luz": round(float(L.std()), 3)}


# Limites do Estudo 5 (Esporocó = nota 10 do dono; faixa dos bípedes do Cobblemon). (chave, mín, máx, porquê)
LIMITES = [
    ("planos_pct", 40, 100, "franjas e cartas recortadas dão a borda orgânica"),
    ("recorte_frente", 7.0, 99, "silhueta recortada, não caixa lisa"),
    ("base_larg", 0, 0.65, "base estreita: pernas e pés à mostra, nada de coluna até o chão"),
    ("tronco_base_sobre_H", 0.2, 1, "perna de ave à mostra"),
    ("cranio_larg_sobre_H", 0, 0.23, "crânio de adulto; acima disso vira mascote/filhote"),
    ("simetria", 0, 0.9, "pose ou design assimétrico; 0,97+ é estátua"),
    ("sat_media", 0, 0.62, "cor de pena, não plástico"),
    ("pct_muito_saturado", 0, 60, "saturação forte só nos acentos"),
]


def checar(r):
    falhas = []
    for k, lo, hi, porque in LIMITES:
        v = r.get(k)
        if v is not None and not (lo <= v <= hi):
            falhas.append(f"{k}={v} (faixa {lo}–{hi}: {porque})")
    return falhas


if __name__ == "__main__":
    saida = sys.argv[1]
    res = {}
    for arg in sys.argv[2:]:
        nome, resto = arg.split("=", 1)
        geo, _, png = resto.partition("|")
        png = png or None
        res[nome] = medir(geo, png)
    json.dump(res, open(saida, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    chaves = ["cubos", "planos_pct", "larg_sobre_alt", "caixote_frente", "caixote_lado", "recorte_frente",
              "cintura", "cranio_alt_sobre_H", "cranio_larg_sobre_tronco", "vao_cabeca_tronco_sobre_H",
              "tronco_base_sobre_H", "tronco_alt_sobre_H", "tem_pescoco", "maior_cubo_pct_vol",
              "familias_de_cor", "sat_media", "pct_muito_saturado", "desvio_luz"]
    print("modelo".ljust(14) + " ".join(k[:10].rjust(10) for k in chaves))
    for n, r in res.items():
        print(n.ljust(14) + " ".join(str(r.get(k, "-"))[:10].rjust(10) for k in chaves))
    print()
    print("Checagem do Estudo 5:")
    for n, r in res.items():
        f = checar(r)
        print(f"  {n}: " + ("OK" if not f else f"{len(f)} fora: " + "; ".join(f)))
