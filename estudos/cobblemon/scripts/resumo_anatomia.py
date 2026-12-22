"""Estudo 10: medianas (p25–p75) de cada medida de anatomia por grupo, e os nossos ao lado.

Uso: python -I resumo_anatomia.py <anatomia_cob.json> <anatomia_nossos.json> <saida.txt> <saida.json> [<pasta species>]
Com a pasta de espécies (data/cobblemon/species), separa adultos (última evolução ou espécie sem evolução) e
filhotes (1º estágio de uma linha).
Grupos: bípedes (2 pernas, não quadrúpede), aves (bípede com bico), humanoides (bípede com braço),
        aves com asa fechada.
"""
import json
import sys

import numpy as np


def achatar(d, pre=""):
    out = {}
    for k, v in d.items():
        kk = pre + k
        if isinstance(v, dict):
            out.update(achatar(v, kk + "."))
        elif isinstance(v, bool):
            out[kk] = 1.0 if v else 0.0
        elif isinstance(v, (int, float)) and v is not None:
            out[kk] = float(v)
        elif isinstance(v, list) and kk.endswith(("faixas_larg", "faixas_recuo", "mancha_larg_tercos")):
            for i, x in enumerate(v):
                if isinstance(x, (int, float)):
                    out[f"{kk}[{i}]"] = float(x)
    return out


AVES = set(list(range(16, 19)) + [21, 22, 83, 84, 85, 144, 145, 146, 163, 164, 177, 178, 198, 225, 227, 250]
           + list(range(255, 258)) + [276, 277, 278, 279, 333, 334] + list(range(393, 399)) + [430, 441]
           + list(range(519, 522)) + [566, 567, 580, 581] + list(range(627, 631)) + list(range(661, 664)) + [701]
           + list(range(722, 725)) + list(range(731, 734)) + [741] + list(range(821, 824)) + [845, 865]
           + list(range(912, 915)) + [931, 940, 941, 962, 973])


def estagios(pasta):
    import glob
    import os
    out = {}
    for f in glob.glob(os.path.join(pasta, "*", "*.json")):
        try:
            e = json.load(open(f, encoding="utf-8"))
        except Exception:
            continue
        n = e.get("nationalPokedexNumber")
        if n is None:
            continue
        if not e.get("evolutions"):
            out[n] = "adulto"
        elif not e.get("preEvolution"):
            out[n] = "filhote"
        else:
            out[n] = "meio"
    return out


def grupos(d, est=None):
    g = {"bipedes": [], "humanoides": [], "aves": [], "aves_asa": [], "aves_braco": []}
    if est:
        g.update({"bipedes_adultos": [], "aves_adultas": [], "aves_filhotes": []})
    for k, v in d.items():
        if "erro" in v or v.get("quadrupede") or v.get("pernas_d", 0) < 1 or "perna" not in v or "cabeca" not in v:
            continue
        # tronco acima do chão e perna embaixo dele: bípede de pé
        if v["tronco"].get("base_jogo", 0) < 0.04:
            continue
        g["bipedes"].append(k)
        braco = v.get("tem_braco") and "braco" in v
        if braco:
            g["humanoides"].append(k)
        e = est.get(int(k[:4])) if est else None
        if e == "adulto":
            g["bipedes_adultos"].append(k)
        if int(k[:4]) in AVES:
            g["aves"].append(k)
            if e == "adulto":
                g["aves_adultas"].append(k)
            elif e == "filhote":
                g["aves_filhotes"].append(k)
            if braco:
                g["aves_braco"].append(k)
            elif "asa" in v:
                g["aves_asa"].append(k)
    return g


if __name__ == "__main__":
    cob = json.load(open(sys.argv[1], encoding="utf-8"))
    nos = json.load(open(sys.argv[2], encoding="utf-8"))
    G = grupos(cob, estagios(sys.argv[5]) if len(sys.argv) > 5 else None)
    planos = {k: achatar(v) for k, v in cob.items() if "erro" not in v}
    pn = {k: achatar(v) for k, v in nos.items() if "erro" not in v}
    chaves = sorted({c for k in G["bipedes"] for c in planos[k]})
    res = {"n": {g: len(v) for g, v in G.items()}, "grupos": G, "stats": {}, "nossos": pn}
    linhas = [f"n: {res['n']}", ""]
    cab = "medida".ljust(38) + "".join(g.rjust(24) for g in G) + "".join(k[:9].rjust(10) for k in pn)
    linhas.append(cab)
    for c in chaves:
        st = {}
        txt = c.ljust(38)
        for g, ks in G.items():
            vals = [planos[k][c] for k in ks if c in planos[k]]
            if len(vals) < 5:
                txt += "-".rjust(24); continue
            p25, p50, p75 = (float(np.percentile(vals, q)) for q in (25, 50, 75))
            st[g] = {"n": len(vals), "p25": round(p25, 3), "p50": round(p50, 3), "p75": round(p75, 3),
                     "media": round(float(np.mean(vals)), 3)}
            txt += f" | {p50:.2f} ({p25:.2f}–{p75:.2f}) n{len(vals)}".rjust(24)
        for k in pn:
            v = pn[k].get(c)
            txt += (" | " + (f"{v:.2f}" if v is not None else "-")).rjust(10)
        res["stats"][c] = st
        linhas.append(txt)
    open(sys.argv[3], "w", encoding="utf-8").write("\n".join(linhas))
    json.dump(res, open(sys.argv[4], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(res["n"])
