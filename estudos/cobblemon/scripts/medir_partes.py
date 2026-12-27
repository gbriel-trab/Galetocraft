"""Estudo 6: como o Cobblemon divide o corpo em PARTES SEPARADAS e em que pose a geometria é modelada.

Para cada modelo (.geo.json + .animation.json do Cobblemon):
  - partes: cabeça, pescoço, tronco, braço (segmentos: braço / antebraço / mão), perna (coxa / canela / pé), cauda, asa;
    quantas caixas sólidas cada parte tem e o tamanho da caixa principal em relação à altura;
  - pose da GEOMETRIA × pose do JOGO: ângulo do braço (do ombro até a mão) em relação à vertical, de frente
    (0° = pendurado, 90° = na horizontal, em T), no repouso do arquivo e no 1º quadro do idle do jogo.

Uso: python -I medir_partes.py <pasta com NNNN_especie/> <saida.json>
"""
import glob
import json
import math
import os
import re
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from molang_amostra import amostrar  # noqa: E402


def rot(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


PARTE = [  # (parte, regex no nome do osso) — a 1ª que casar
    ("olho_etc", r"eye|pupil|lid|brow|mouth|jaw|tongue|beak|teeth|fang"),
    ("mao", r"hand|finger|claw|thumb|palm|fist"),
    ("antebraco", r"forearm|lower_?arm|arm_?(left|right|l|r)?_?2|arm2|elbow"),
    ("braco", r"shoulder|upper_?arm|^arm|_arm|arm_"),
    ("asa", r"wing"),
    ("pe", r"foot|feet|toe|talon|ankle|heel"),
    ("canela", r"shin|lower_?leg|leg_?(left|right|l|r)?_?2|leg2|knee|calf"),
    ("coxa", r"thigh|upper_?leg|^leg|_leg|leg_|hip_(left|right)"),
    ("cauda", r"tail"),
    ("pescoco", r"neck"),
    ("cabeca", r"^head|head$|head_?ai|^head\d"),
    ("tronco", r"^body$|torso|chest|belly|waist|stomach|abdomen|pelvis|^hip$|^hips$|^upper_?body|^lower_?body"),
]


def parte(nome):
    n = nome.lower()
    for p, rx in PARTE:
        if re.search(rx, n):
            return p
    return None


def lado(nome):
    n = nome.lower()
    if re.search(r"right|_r$|_r_|^r_|direit", n):
        return "d"
    if re.search(r"left|_l$|_l_|^l_|esquer", n):
        return "e"
    return None


def carregar_idle(pasta, ident):
    for f in glob.glob(os.path.join(pasta, "*.animation.json")):
        try:
            an = json.load(open(f, encoding="utf-8-sig"))["animations"]
        except Exception:
            continue
        for nome, a in an.items():
            if re.search(r"\.(ground_)?idle$", nome):
                out = {}
                for b, d in a.get("bones", {}).items():
                    if "rotation" in d:
                        s = amostrar(d["rotation"], None, np.array([0.0]))
                        if s:
                            out[b] = [float(v[0]) for v in s[0]]
                return out
    return {}


def medir(geo_path, idle):
    g = json.load(open(geo_path, encoding="utf-8-sig"))["minecraft:geometry"][0]
    ossos = {b["name"]: b for b in g["bones"]}
    # partes por osso (herdam do pai quando o nome não diz)
    cat, ld = {}, {}
    for b in g["bones"]:
        p = parte(b["name"])
        pai = b.get("parent")
        cat[b["name"]] = p or cat.get(pai)
        ld[b["name"]] = lado(b["name"]) or ld.get(pai)

    def mundo(nome, anim):
        b = ossos[nome]
        piv = np.array(b.get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1])
        r = list(b.get("rotation", [0, 0, 0]))
        if anim and nome in anim:
            r = [r[i] + anim[nome][i] for i in range(3)]
        R = rot(-r[0], -r[1], r[2])
        M = np.eye(4); M[:3, :3] = R; M[:3, 3] = piv - R @ piv
        pai = b.get("parent")
        return (mundo(pai, anim) if pai in ossos else np.eye(4)) @ M

    def cantos(c):
        o = np.array(c["origin"], float); s = np.array(c["size"], float)
        o = np.array([-(o[0] + s[0]), o[1], o[2]])
        pts = np.array([[o[0] + s[0] * i, o[1] + s[1] * j, o[2] + s[2] * k] for i in (0, 1) for j in (0, 1) for k in (0, 1)])
        if "rotation" in c:
            piv = np.array(c.get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1])
            r = c["rotation"]; R = rot(-r[0], -r[1], r[2])
            pts = (pts - piv) @ R.T + piv
        return pts

    todos = []
    por_parte = {}
    for b in g["bones"]:
        M = mundo(b["name"], None)
        for c in b.get("cubes", []):
            p = cantos(c)
            p = (np.c_[p, np.ones(len(p))] @ M.T)[:, :3]
            todos.append(p)
            if min(c["size"]) > 0 and cat[b["name"]]:
                por_parte.setdefault(cat[b["name"]], []).append((c["size"], ld[b["name"]]))
    P = np.concatenate(todos)
    H = P[:, 1].max() - P[:, 1].min()

    res = {"altura": round(float(H), 1), "ossos": len(ossos)}
    for p in ("cabeca", "pescoco", "tronco", "braco", "antebraco", "mao", "asa", "coxa", "canela", "pe", "cauda"):
        cubos = por_parte.get(p, [])
        if p in ("braco", "antebraco", "mao", "coxa", "canela", "pe", "asa"):
            cubos = [c for c in cubos if c[1] != "e"]      # só um lado
        res[p] = len(cubos)
        if cubos:
            maior = max(cubos, key=lambda c: c[0][0] * c[0][1] * c[0][2])[0]
            res[p + "_maior"] = [round(v / H, 2) for v in maior]

    # abertura do braço: do 1º osso do braço (ombro) à ponta mais distante da cadeia, no lado direito
    def cadeia(raiz):
        out = [raiz]
        for b in g["bones"]:
            if b.get("parent") in out and cat[b["name"]] in ("braco", "antebraco", "mao", "asa"):
                out.append(b["name"])
        return out

    raizes = [b["name"] for b in g["bones"] if cat[b["name"]] in ("braco", "asa") and ld[b["name"]] == "d"
              and cat.get(b.get("parent")) not in ("braco", "antebraco", "mao", "asa")]
    ang = {}
    for modo, anim in (("geometria", None), ("jogo", idle)):
        vals = []
        for r0 in raizes[:1]:
            ch = cadeia(r0)
            ombro = mundo(r0, anim) @ np.r_[np.array(ossos[r0].get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1]), 1]
            pts = []
            for n in ch:
                M = mundo(n, anim)
                for c in ossos[n].get("cubes", []):
                    p = cantos(c); pts.append((np.c_[p, np.ones(len(p))] @ M.T)[:, :3])
            if not pts:
                continue
            pts = np.concatenate(pts)
            d = pts - ombro[:3]
            k = np.argmax(np.linalg.norm(d[:, :2], axis=1))      # ponta mais longe, vista de frente
            dx, dy = abs(d[k, 0]), d[k, 1]
            vals.append(round(math.degrees(math.atan2(dx, -dy)), 0))
        ang[modo] = vals[0] if vals else None
    res["braco_aberto_geometria"] = ang["geometria"]
    res["braco_aberto_jogo"] = ang["jogo"]
    return res


if __name__ == "__main__":
    base, saida = sys.argv[1], sys.argv[2]
    tudo = {}
    for pasta in sorted(glob.glob(os.path.join(base, "*_*"))):
        geos = [f for f in glob.glob(os.path.join(pasta, "*.geo.json")) if "female" not in f and "galar" not in f]
        if not geos:
            continue
        nome = os.path.basename(pasta)
        try:
            tudo[nome] = medir(geos[0], carregar_idle(pasta, nome))
        except Exception as e:
            tudo[nome] = {"erro": str(e)}
    json.dump(tudo, open(saida, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    cols = ["cabeca", "pescoco", "tronco", "braco", "antebraco", "mao", "coxa", "canela", "pe", "braco_aberto_geometria", "braco_aberto_jogo"]
    print("modelo".ljust(18) + "".join(c[:9].rjust(10) for c in cols))
    for n, r in tudo.items():
        print(n[:18].ljust(18) + "".join(str(r.get(c, "-"))[:9].rjust(10) for c in cols))
