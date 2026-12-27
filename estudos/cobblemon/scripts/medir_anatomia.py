"""Estudo 10: anatomia parte por parte dos bípedes e aves do Cobblemon (e dos nossos galetos).

Para cada modelo (.geo.json + 1º quadro do idle + textura), mede cada PARTE DO CORPO:
  cabeça (encaixe no pescoço/tronco), pescoço, tronco (peito × barriga × cintura, empilhamento), barriga pintada,
  ombro (onde o braço nasce), braço (braço / antebraço / mão / dedos), asa fechada, coxa, canela, pé e dedos, cauda;
e, por parte, as FORMAS: cubos sólidos, planos, cubos girados, inflate e espelho.

Medidas em unidades do modelo e em fração da altura (H). Repouso = geometria do arquivo; jogo = 1º quadro do idle.
Frente do modelo = -z.

Uso: python -I medir_anatomia.py <M> <T> <A> <saida.json> [--nossos]
     <M>/<pasta>/<x>.geo.json, <T>/<pasta>/<x>.png, <A>/<pasta>/<x>.animation.json
     --nossos: as pastas são os nossos galetos (nomes de osso em português).
"""
import glob
import json
import math
import os
import re
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from molang_amostra import amostrar  # noqa: E402

# ------------------------------------------------------------------ nomes
RX = {
    "cabeca": r"^head$|^head_?ai$|^head_?angle$|^head_?correction$|^head_?rotation$|^cabeca$",
    "pescoco": r"neck|pescoco",
    "tronco": r"^body$|torso|chest(?!hair|_?fluff|_?spike|_?feather)|belly|waist(?!_?fluff)|stomach|abdomen|pelvis|^hips?$"
              r"|^corpo$|^peito$|^barriga$|^upper_?body$|^lower_?body$|^cintura$",
    "perna": r"leg|thigh|shin|knee|calf|coxa|perna|canela|ankle",
    "pe": r"foot|feet|^pe(_|$)",
    "dedo_pe": r"toe|claw|talon|nail|dedo|unha|garra|digit",
    "braco": r"(?<!fore)arm(?!or)|forearm|shoulder|elbow|wrist|braco|antebraco|manga|ombro",
    "mao": r"hand|fist|palm|^mao",
    "dedo_mao": r"finger|thumb|claw|nail|dedo|knuckle",
    "asa": r"wing|^asa",
    "cauda": r"tail|cauda",
}
TRACO_ROSTO = (r"eye|lid|pupil|brow|mouth|jaw|beak|tongue|teeth|tooth|fang|ear|hair|crest|comb|feather|horn|antenna"
               r"|whisker|plume|fluff|tuft|flame|fire|bico|maxila|mandibula|palpebra|crista|barbela|topete|juba|mecha"
               r"|chifre|olho|bochecha|crina|cortina|cabelo|mane|emote|locator|aro|placa|penacho|v_d|v_e|petal|leaf|flower|spike|blush|tear|sweat")


def eh(cat, nome):
    return re.search(RX[cat], nome.lower()) is not None


def lado(nome):
    n = nome.lower()
    if re.search(r"right|(^|_)r($|_|\d)|_d($|_|\d)|direit", n):
        return "d"
    if re.search(r"left|(^|_)l($|_|\d)|_e($|_|\d)|esquer", n):
        return "e"
    return None


# ------------------------------------------------------------------ matemática
def rot(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def pct(v, q):
    v = [x for x in v if x is not None and not (isinstance(x, float) and math.isnan(x))]
    return round(float(np.percentile(v, q)), 3) if v else None


class Modelo:
    def __init__(self, geo_path, anim=None):
        g = json.load(open(geo_path, encoding="utf-8-sig"))["minecraft:geometry"][0]
        self.desc = g.get("description", {})
        self.ossos = {b["name"]: b for b in g["bones"]}
        self.ordem = [b["name"] for b in g["bones"]]
        self.filhos = {}
        for b in g["bones"]:
            self.filhos.setdefault(b.get("parent"), []).append(b["name"])
        self.anim = anim or {}
        self._cache = {}

    def mundo(self, nome, pose):
        k = (nome, pose)
        if k in self._cache:
            return self._cache[k]
        b = self.ossos[nome]
        piv = np.array(b.get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1])
        r = list(b.get("rotation", [0, 0, 0]))
        t = np.zeros(3)
        if pose == "j" and nome in self.anim:
            a = self.anim[nome]
            if "rotation" in a:
                r = [r[i] + a["rotation"][i] for i in range(3)]
            if "position" in a:
                p = a["position"]; t = np.array([-p[0], p[1], p[2]], float)
        R = rot(-r[0], -r[1], r[2])
        M = np.eye(4); M[:3, :3] = R; M[:3, 3] = piv - R @ piv + t
        pai = b.get("parent")
        out = (self.mundo(pai, pose) if pai in self.ossos else np.eye(4)) @ M
        self._cache[k] = out
        return out

    @staticmethod
    def cantos_local(c):
        o = np.array(c["origin"], float); s = np.array(c["size"], float); i = float(c.get("inflate", 0) or 0)
        o = np.array([-(o[0] + s[0]), o[1], o[2]])
        pts = np.array([[o[0] + s[0] * a, o[1] + s[1] * b, o[2] + s[2] * cc] for a in (0, 1) for b in (0, 1) for cc in (0, 1)])
        if "rotation" in c and any(abs(x) > 1e-9 for x in c["rotation"]):
            piv = np.array(c.get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1])
            r = c["rotation"]; R = rot(-r[0], -r[1], r[2])
            pts = (pts - piv) @ R.T + piv
        return pts

    def cantos(self, nome, c, pose):
        p = self.cantos_local(c)
        M = self.mundo(nome, pose)
        return (np.c_[p, np.ones(len(p))] @ M.T)[:, :3]

    def pivo(self, nome, pose):
        b = self.ossos[nome]
        piv = np.array(b.get("pivot", [0, 0, 0]), float) * np.array([-1, 1, 1])
        return (self.mundo(nome, pose) @ np.r_[piv, 1])[:3]

    def descendentes(self, nome):
        out = [nome]
        for f in self.filhos.get(nome, []):
            out += self.descendentes(f)
        return out

    def todos_pontos(self, pose, nomes=None, solidos=False):
        pts = []
        for n in (nomes or self.ordem):
            for c in self.ossos[n].get("cubes", []):
                if solidos and min(c["size"]) <= 0:
                    continue
                pts.append(self.cantos(n, c, pose))
        return np.concatenate(pts) if pts else None


def caixa(P):
    if P is None or not len(P):
        return None
    lo, hi = P.min(0), P.max(0)
    return {"lo": lo, "hi": hi, "tam": hi - lo, "centro": (lo + hi) / 2}


def formas(m, nomes):
    """Contagem de formas geométricas numa parte."""
    n = {"solidos": 0, "planos": 0, "girados": 0, "inflate": 0, "espelho": 0, "lados_solidos": []}
    for o in nomes:
        b = m.ossos[o]
        for c in b.get("cubes", []):
            s = c["size"]
            if min(s) <= 0:
                n["planos"] += 1
            else:
                n["solidos"] += 1
                n["lados_solidos"].append(sorted(s))
            if c.get("rotation") and any(abs(x) > 1e-9 for x in c["rotation"]):
                n["girados"] += 1
            if c.get("inflate"):
                n["inflate"] += 1
            if c.get("mirror", b.get("mirror")):
                n["espelho"] += 1
    return n


# ------------------------------------------------------------------ cadeias
def cadeia(m, raiz, cats, excl):
    """Bones de um membro, do pai para o filho (segue os filhos da mesma família; dígitos ficam de fora)."""
    out = [raiz]
    atual = raiz
    while True:
        cand = [f for f in m.filhos.get(atual, []) if any(eh(c, f) for c in cats) and not any(eh(c, f) for c in excl)]
        if not cand:
            # pula containers sem nome de família mas com um filho que é (ex.: wrist)
            break
        # o filho com mais descendentes continua a cadeia
        cand.sort(key=lambda f: -len(m.descendentes(f)))
        atual = cand[0]
        out.append(atual)
    return out


def raizes(m, cats, excl, sem_pai_da_familia=True):
    rs = []
    for n in m.ordem:
        if not any(eh(c, n) for c in cats) or any(eh(c, n) for c in excl):
            continue
        if lado(n) != "d":
            continue
        pai = m.ossos[n].get("parent")
        # sobe: se algum ancestral já é da família com o mesmo lado, não é raiz
        anc, ok = pai, True
        while anc in m.ossos:
            if any(eh(c, anc) for c in cats) and lado(anc) == "d" and not any(eh(c, anc) for c in excl):
                ok = False; break
            anc = m.ossos[anc].get("parent")
        if ok:
            rs.append(n)
    return rs


def eixo_segmento(m, cad, i, pose):
    """Direção do segmento i: do pivô dele ao pivô do próximo; o último vai até o ponto mais longe."""
    p0 = m.pivo(cad[i], pose)
    if i + 1 < len(cad):
        d = m.pivo(cad[i + 1], pose) - p0
        if np.linalg.norm(d) > 0.5:
            return p0, d / np.linalg.norm(d)
    P = m.todos_pontos(pose, [cad[i]], solidos=True)
    if P is None:
        return p0, None
    d = P - p0
    k = np.argmax(np.linalg.norm(d, axis=1))
    v = d[k]
    return p0, (v / np.linalg.norm(v) if np.linalg.norm(v) > 0.3 else None)


def medir_segmento(m, nomes, p0, eixo, pose="r"):
    P = m.todos_pontos(pose, nomes, solidos=True)
    if P is None or eixo is None:
        return None
    a = eixo
    u = np.cross(a, [0, 0, 1.0]) if abs(a[2]) < 0.9 else np.cross(a, [1.0, 0, 0])
    u /= np.linalg.norm(u); v = np.cross(a, u)
    d = P - p0
    pa, pu, pv = d @ a, d @ u, d @ v
    return {"comp": float(pa.max() - pa.min()), "gross": float(max(pu.max() - pu.min(), pv.max() - pv.min())),
            "fina": float(min(pu.max() - pu.min(), pv.max() - pv.min()))}


def angulo_vertical(v, plano="sagital"):
    """Inclinação de um vetor 'para cima' do osso: sagital (+ = para a frente, -z) ou frontal (+ = para fora)."""
    if plano == "sagital":
        return math.degrees(math.atan2(-v[2], v[1]))
    if plano == "baixo":   # vetor que aponta para baixo: + = ponta para a frente
        return math.degrees(math.atan2(-v[2], -v[1]))
    return math.degrees(math.atan2(abs(v[0]), v[1]))


def dir_mundo(m, nome, pose, v=(0, 1, 0)):
    return m.mundo(nome, pose)[:3, :3] @ np.array(v, float)


# ------------------------------------------------------------------ textura (barriga pintada)
def uv_caixa(u, v, tam, espelho):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    f = {"east": [u, v + d, u + d, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h],
         "west": [u + d + w, v + d, u + 2 * d + w, v + d + h]}
    if espelho:
        f["east"], f["west"] = f["west"], f["east"]
    return f


def recorte(tex, ret):
    u1, v1, u2, v2 = [int(round(x)) for x in ret]
    u1, u2 = sorted((u1, u2)); v1, v2 = sorted((v1, v2))
    return tex[v1:v2, u1:u2]


def barriga(m, tex, cubo, osso):
    if tex is None:
        return None
    uv = cubo.get("uv", [0, 0])
    if isinstance(uv, dict):
        if "north" not in uv or "east" not in uv:
            return None
        r = {k: [uv[k]["uv"][0], uv[k]["uv"][1], uv[k]["uv"][0] + uv[k]["uv_size"][0], uv[k]["uv"][1] + uv[k]["uv_size"][1]]
             for k in ("north", "east", "west") if k in uv}
    else:
        r = uv_caixa(uv[0], uv[1], cubo["size"], cubo.get("mirror", m.ossos[osso].get("mirror", False)))
    fr = recorte(tex, r["north"]); la = recorte(tex, r["east"])
    if fr.size == 0 or la.size == 0:
        return None
    fr_ok = fr[..., 3] > 0; la_ok = la[..., 3] > 0
    if fr_ok.mean() < 0.8 or la_ok.mean() < 0.8:
        return None
    lum = lambda a: a[..., 0] * 0.299 + a[..., 1] * 0.587 + a[..., 2] * 0.114  # noqa: E731
    lado_med = np.median(la[la_ok][:, :3], axis=0)
    dist = np.linalg.norm(fr[..., :3] - lado_med, axis=-1)
    mancha = fr_ok & (dist > 45) & (lum(fr) > lum(lado_med[None, None, :]) + 10)
    out = {"luz_frente_lado": round(float(lum(fr[fr_ok]).mean() / max(lum(la[la_ok]).mean(), 1)), 3),
           "mancha_clara": round(float(mancha.mean()), 3)}
    if mancha.mean() > 0.08:
        ys, xs = np.nonzero(mancha)
        h, w = mancha.shape
        out["mancha_larg"] = round((xs.max() - xs.min() + 1) / w, 2)
        out["mancha_alt"] = round((ys.max() - ys.min() + 1) / h, 2)
        out["mancha_topo"] = round(ys.min() / h, 2)
        out["mancha_base"] = round((ys.max() + 1) / h, 2)
        # forma: largura da mancha por terço de altura (oval/escudo/faixa)
        terc = []
        for k in range(3):
            fa = mancha[int(h * k / 3):int(h * (k + 1) / 3)]
            col = np.nonzero(fa.any(0))[0]
            terc.append(round((col.max() - col.min() + 1) / w, 2) if len(col) else 0)
        out["mancha_larg_tercos"] = terc
        lin = mancha[ys.min():ys.max() + 1]
        dentes = sum(1 for y in range(1, len(lin)) if np.nonzero(lin[y])[0].size and np.nonzero(lin[y - 1])[0].size
                     and np.nonzero(lin[y])[0].min() != np.nonzero(lin[y - 1])[0].min())
        out["mancha_borda_degraus"] = round(dentes / max(len(lin) - 1, 1), 2)
    return out


# ------------------------------------------------------------------ medida de um modelo
def medir(geo, tex_path, anim):
    m = Modelo(geo, anim)
    tex = None
    if tex_path and os.path.exists(tex_path):
        tex = np.asarray(Image.open(tex_path).convert("RGBA")).astype(np.float32)
    Pall = m.todos_pontos("r")
    Pj = m.todos_pontos("j")
    H = float(Pj[:, 1].max() - Pj[:, 1].min())        # altura vista no jogo (normaliza tudo)
    chao = float(Pall[:, 1].min())
    chao_j = float(Pj[:, 1].min())
    res = {"H": round(H, 1), "H_repouso": round(float(Pall[:, 1].max() - Pall[:, 1].min()), 1), "tem_idle": bool(anim),
           "ossos": len(m.ossos)}
    nf = lambda x: round(float(x) / H, 3)  # noqa: E731

    # tipo de corpo
    pernas_raiz = raizes(m, ["perna"], ["dedo_pe", "pe"])
    pernas_raiz = [r for r in pernas_raiz if m.todos_pontos("r", [x for x in m.descendentes(r)], solidos=True) is not None]
    quatro = any(re.search(r"front|back|fore|hind|rear|_f_|_b_|frente|tras", r.lower()) for r in pernas_raiz)
    res["pernas_d"] = len(pernas_raiz)
    res["quadrupede"] = bool(quatro)
    res["tem_asa"] = any(eh("asa", n) for n in m.ordem)
    res["tem_bico"] = any(re.search(r"beak|bico", n.lower()) for n in m.ordem)
    braco_r = raizes(m, ["braco"], ["dedo_mao", "asa", "mao"])
    res["tem_braco"] = bool(braco_r)

    # ---- tronco
    tronco = [n for n in m.ordem if eh("tronco", n) and not eh("pescoco", n)]
    tcub = [(n, c) for n in tronco for c in m.ossos[n].get("cubes", []) if min(c["size"]) > 0]
    if not tcub:
        res["erro"] = "sem tronco"; return res
    T = caixa(np.concatenate([m.cantos(n, c, "r") for n, c in tcub]))
    Tj = caixa(np.concatenate([m.cantos(n, c, "j") for n, c in tcub]))
    res["tronco"] = {"base_jogo": nf(Tj["lo"][1] - chao_j), "topo_jogo": nf(Tj["hi"][1] - chao_j), "n_solidos": len(tcub), "larg": nf(T["tam"][0]), "alt": nf(T["tam"][1]), "fundo": nf(T["tam"][2]),
                     "fundo_larg": round(float(T["tam"][2] / T["tam"][0]), 2), "base": nf(T["lo"][1] - chao),
                     "topo": nf(T["hi"][1] - chao)}
    # empilhamento: cada cubo do tronco (de baixo para cima)
    pilha = []
    for n, c in tcub:
        B = caixa(m.cantos(n, c, "r"))
        pilha.append((float(B["centro"][1]), float(B["tam"][0]), float(B["tam"][1]), float(B["tam"][2]), float(B["lo"][2])))
    pilha.sort()
    res["tronco"]["pilha"] = [[nf(y - chao), nf(w), nf(h), nf(d)] for y, w, h, d, _ in pilha]
    maior = max(pilha, key=lambda p: p[1] * p[2] * p[3])
    res["tronco"]["maior"] = [nf(maior[1]), nf(maior[2]), nf(maior[3])]
    # perfil de largura do tronco em 4 faixas (baixo → cima)
    fx = []
    for k in range(4):
        y0 = T["lo"][1] + T["tam"][1] * k / 4; y1 = T["lo"][1] + T["tam"][1] * (k + 1) / 4
        ws = [];  fz = []
        for n, c in tcub:
            B = caixa(m.cantos(n, c, "r"))
            if B["hi"][1] > y0 + 0.01 and B["lo"][1] < y1 - 0.01:
                ws.append((B["lo"][0], B["hi"][0])); fz.append(B["lo"][2])
        fx.append([nf(max(b for a, b in ws) - min(a for a, b in ws)) if ws else None,
                   nf(min(fz) - T["lo"][2]) if fz else None])
    res["tronco"]["faixas_larg"] = [f[0] for f in fx]
    res["tronco"]["faixas_recuo"] = [f[1] for f in fx]
    # inclinação no jogo (do osso de tronco mais alto com cubo)
    tr_osso = max({n for n, _ in tcub}, key=lambda n: len(m.descendentes(n)))
    res["tronco"]["incl_jogo"] = round(angulo_vertical(dir_mundo(m, tr_osso, "j")), 1)
    top_osso = sorted({n for n, _ in tcub}, key=lambda n: -caixa(m.todos_pontos("r", [n], True))["hi"][1])[0]
    res["tronco"]["incl_jogo_peito"] = round(angulo_vertical(dir_mundo(m, top_osso, "j")), 1)
    res["tronco"]["formas"] = formas(m, tronco)
    planos_tronco = sum(1 for n in m.ordem if (m.ossos[n].get("parent") in tronco and re.search(TRACO_ROSTO + r"|fur|hair|fluff", n.lower()))
                        for c in m.ossos[n].get("cubes", []) if min(c["size"]) <= 0)
    res["tronco"]["planos_franja"] = planos_tronco
    # barriga pintada: maior cubo do tronco
    nb, cb = max(tcub, key=lambda x: x[1]["size"][0] * x[1]["size"][1] * x[1]["size"][2])
    res["barriga"] = barriga(m, tex, cb, nb)
    res["barriga_cubo"] = any(re.search(r"belly|stomach|barriga", n.lower()) for n, _ in tcub)

    # ---- cabeça
    cab = [n for n in m.ordem if eh("cabeca", n)]
    if cab:
        h0 = min(cab, key=lambda n: len(n))  # o 'head'
        while m.ossos[h0].get("parent") in cab:
            h0 = m.ossos[h0]["parent"]
        sub = m.descendentes(h0)
        massa = [n for n in sub if not re.search(TRACO_ROSTO, n.lower()) and not eh("pescoco", n)]
        Pc = m.todos_pontos("r", massa, solidos=True)
        if Pc is not None:
            C = caixa(Pc)
            res["cabeca"] = {"larg": nf(C["tam"][0]), "alt": nf(C["tam"][1]), "fundo": nf(C["tam"][2]),
                             "larg_tronco": round(float(C["tam"][0] / T["tam"][0]), 2),
                             # encaixe: base da cabeça − topo do tronco (negativo = afunda)
                             "folga_tronco": nf(C["lo"][1] - T["hi"][1]),
                             "afunda_frac_cab": round(float(max(0, T["hi"][1] - C["lo"][1]) / C["tam"][1]), 2),
                             "a_frente": round(float((T["centro"][2] - C["centro"][2]) / T["tam"][2]), 2),
                             "frente_vs_peito": nf(T["lo"][2] - C["lo"][2]),
                             "incl_jogo": round(angulo_vertical(dir_mundo(m, h0, "j")), 1)}
            piv = m.pivo(h0, "r")
            res["cabeca"]["pivo_alt"] = round(float((piv[1] - C["lo"][1]) / C["tam"][1]), 2)
            res["cabeca"]["pivo_fundo"] = round(float((piv[2] - C["lo"][2]) / C["tam"][2]), 2)
            Cj = caixa(m.todos_pontos("j", massa, solidos=True)); Tj = caixa(m.todos_pontos("j", [n for n, _ in tcub], True))
            res["cabeca"]["a_frente_jogo"] = round(float((Tj["centro"][2] - Cj["centro"][2]) / Tj["tam"][2]), 2)
            res["cabeca"]["formas"] = formas(m, massa)

    # ---- pescoço
    pes = [n for n in m.ordem if eh("pescoco", n)]
    pcub = [(n, c) for n in pes for c in m.ossos[n].get("cubes", []) if min(c["size"]) > 0
            and not re.search(TRACO_ROSTO, n.lower().replace("neck", ""))]
    res["pescoco"] = {"ossos": len(pes), "n_solidos": len(pcub)}
    if pcub:
        Pn = caixa(np.concatenate([m.cantos(n, c, "r") for n, c in pcub]))
        res["pescoco"].update({"larg": nf(Pn["tam"][0]), "alt": nf(Pn["tam"][1]), "fundo": nf(Pn["tam"][2]),
                               "larg_tronco": round(float(Pn["tam"][0] / T["tam"][0]), 2)})
        if "cabeca" in res:
            res["pescoco"]["larg_cabeca"] = round(float(Pn["tam"][0] / (res["cabeca"]["larg"] * H)), 2)
        # parte à mostra: acima do tronco e abaixo da cabeça
        if cab and Pc is not None:
            res["pescoco"]["a_mostra"] = nf(max(0.0, min(Pn["hi"][1], C["lo"][1]) - max(Pn["lo"][1], T["hi"][1])))
        pn0 = [n for n in pes if m.ossos[n].get("parent") not in pes][0]
        res["pescoco"]["incl_jogo"] = round(angulo_vertical(dir_mundo(m, pn0, "j")), 1)
        res["pescoco"]["pivo_no_tronco_alt"] = round(float((m.pivo(pn0, "r")[1] - T["lo"][1]) / T["tam"][1]), 2)
        res["pescoco"]["formas"] = formas(m, pes)
    res["pescoco"]["planos_gola"] = sum(1 for n in m.ordem if m.ossos[n].get("parent") in pes and not eh("cabeca", n)
                                        for c in m.ossos[n].get("cubes", []) if min(c["size"]) <= 0)

    # ---- braço e ombro
    if braco_r:
        r0 = braco_r[0]
        cad = cadeia(m, r0, ["braco", "mao"], ["dedo_mao", "asa"])
        segs = [n for n in cad if any(min(c["size"]) > 0 for c in m.ossos[n].get("cubes", []))]
        mao = [n for n in segs if eh("mao", n)]
        ombro = [n for n in segs if re.search(r"shoulder|ombro", n.lower())]
        resto = [n for n in segs if n not in mao and n not in ombro]
        b = {"segs": len(segs), "ombreira": bool(ombro), "mao_peca": bool(mao)}
        piv = m.pivo(cad[0], "r")
        b["ombro_x"] = round(float(abs(piv[0] - T["centro"][0]) / (T["tam"][0] / 2)), 2)
        b["ombro_y"] = round(float((piv[1] - T["lo"][1]) / T["tam"][1]), 2)
        b["ombro_z"] = round(float((piv[2] - T["lo"][2]) / T["tam"][2]), 2)
        # quanto o 1º segmento entra no tronco (em x)
        P1 = m.todos_pontos("r", [resto[0] if resto else segs[0]], True) if segs else None
        if P1 is not None:
            B1 = caixa(P1)
            dentro = max(0.0, min(B1["hi"][0], T["hi"][0]) - max(B1["lo"][0], T["lo"][0]))
            b["entra_tronco"] = round(float(dentro), 1)
            b["entra_frac"] = round(float(dentro / max(B1["tam"][0], 1e-6)), 2)
        partes = {}
        if ombro:
            p0, e = eixo_segmento(m, cad, cad.index(ombro[0]), "r")
            partes["ombreira"] = medir_segmento(m, ombro, p0, e)
        if resto:
            p0, e = eixo_segmento(m, cad, cad.index(resto[0]), "r")
            partes["braco"] = medir_segmento(m, [resto[0]], p0, e)
            if len(resto) > 1:
                p0, e = eixo_segmento(m, cad, cad.index(resto[1]), "r")
                partes["antebraco"] = medir_segmento(m, resto[1:], p0, e)
        if mao:
            p0, e = eixo_segmento(m, cad, cad.index(mao[0]), "r")
            partes["mao"] = medir_segmento(m, mao, p0, e)
        for k, v in partes.items():
            if v:
                b[k] = {kk: nf(vv) for kk, vv in v.items()}
        # dedos
        dedos = [n for n in m.descendentes(cad[-1]) if eh("dedo_mao", n)]
        raizes_dedo = [n for n in dedos if m.ossos[n].get("parent") not in dedos]
        b["dedos"] = len(raizes_dedo)
        f = formas(m, dedos); b["dedos_planos"] = f["planos"]; b["dedos_solidos"] = f["solidos"]
        # comprimento total do braço e abertura (geometria × jogo)
        Pb = m.todos_pontos("r", m.descendentes(r0), True)
        if Pb is not None:
            d = Pb - piv
            b["comp_total"] = nf(np.linalg.norm(d, axis=1).max())
        for pose in ("r", "j"):
            Pb = m.todos_pontos(pose, m.descendentes(r0), True)
            if Pb is None:
                continue
            pv = m.pivo(cad[0], pose)
            d = Pb - pv
            k = np.argmax(np.linalg.norm(d[:, :2], axis=1))
            b["abertura_" + pose] = round(math.degrees(math.atan2(abs(d[k, 0]), -d[k, 1])), 0)
            b["ponta_y_" + pose] = nf(Pb[np.argmax(np.linalg.norm(d, axis=1)), 1] - (chao if pose == "r" else chao_j))
        b["formas"] = formas(m, m.descendentes(r0))
        res["braco"] = b

    # ---- asa
    asa_r = raizes(m, ["asa"], ["dedo_mao"])
    if asa_r:
        fechada = [r for r in asa_r if re.search(r"clos|fech", r.lower())]
        r0 = (fechada or [r for r in asa_r if not re.search(r"open|abert", r.lower())] or asa_r)[0]
        sub = [n for n in m.descendentes(r0)]
        f = formas(m, sub)
        a = {"raiz": r0, "fechada_separada": bool(fechada or any(re.search(r"open", n.lower()) for n in m.ordem)),
             "solidos": f["solidos"], "planos": f["planos"], "segs": len(cadeia(m, r0, ["asa"], ["dedo_mao"]))}
        piv = m.pivo(r0, "r")
        a["raiz_y"] = round(float((piv[1] - T["lo"][1]) / T["tam"][1]), 2)
        a["raiz_z"] = round(float((piv[2] - T["lo"][2]) / T["tam"][2]), 2)
        a["raiz_x"] = round(float(abs(piv[0] - T["centro"][0]) / (T["tam"][0] / 2)), 2)
        for pose in ("r", "j"):
            Pa = m.todos_pontos(pose, sub)
            if Pa is None:
                continue
            A = caixa(Pa)
            pv = m.pivo(r0, pose)
            d = Pa - pv
            a["comp_" + pose] = nf(np.linalg.norm(d, axis=1).max())
            a["ponta_baixo_" + pose] = nf(A["lo"][1] - (chao if pose == "r" else chao_j))
            a["atras_" + pose] = nf(A["hi"][2] - T["hi"][2])   # quanto passa das costas
            k = np.argmax(np.linalg.norm(d[:, :2], axis=1))
            a["abertura_" + pose] = round(math.degrees(math.atan2(abs(d[k, 0]), -d[k, 1])), 0)
        if f["lados_solidos"]:
            a["solido_fino"] = nf(np.median([s[0] for s in f["lados_solidos"]]))
        res["asa"] = a

    # ---- pernas: coxa / canela / pé / dedos
    if pernas_raiz and not quatro:
        r0 = pernas_raiz[0]
        cad = cadeia(m, r0, ["perna", "pe"], ["dedo_pe"])
        segs = [n for n in cad if any(min(c["size"]) > 0 for c in m.ossos[n].get("cubes", []))]
        pe = [n for n in segs if eh("pe", n)]
        pernas = [n for n in segs if n not in pe]
        p = {"segs": len(segs), "pe_peca": bool(pe)}
        piv = m.pivo(cad[0], "r")
        p["quadril_x"] = round(float(abs(piv[0] - T["centro"][0]) / (T["tam"][0] / 2)), 2)
        p["quadril_y"] = round(float((piv[1] - T["lo"][1]) / T["tam"][1]), 2)
        p["quadril_z"] = round(float((piv[2] - T["lo"][2]) / T["tam"][2]), 2)
        p["pai"] = m.ossos[r0].get("parent")
        p["filha_do_tronco"] = p["pai"] in tronco and any(m.ossos[p["pai"]].get("cubes", []))
        if pernas:
            # coxa = 1º segmento
            Cx = caixa(m.todos_pontos("r", [pernas[0]], True))
            p["coxa"] = {"larg": nf(Cx["tam"][0]), "alt": nf(Cx["tam"][1]), "fundo": nf(Cx["tam"][2]),
                         "larg_tronco": round(float(Cx["tam"][0] / T["tam"][0]), 2),
                         "fora_tronco": round(float(max(0, Cx["hi"][0] - T["hi"][0], T["lo"][0] - Cx["lo"][0]) / Cx["tam"][0]), 2),
                         "sobe_no_tronco": nf(max(0.0, Cx["hi"][1] - T["lo"][1])),
                         "topo": nf(Cx["hi"][1] - chao), "n_solidos": formas(m, [pernas[0]])["solidos"]}
            if len(pernas) > 1:
                p0, e = eixo_segmento(m, cad, cad.index(pernas[1]), "r")
                s = medir_segmento(m, pernas[1:], p0, e)
                if s:
                    p["canela"] = {k: nf(v) for k, v in s.items()}
                    p["canela"]["sobre_coxa"] = round(s["gross"] / max(Cx["tam"][0], Cx["tam"][2]), 2)
            # ângulos no jogo
            p["ang_coxa_jogo"] = round(angulo_vertical(dir_mundo(m, pernas[0], "j", (0, -1, 0)), "baixo"), 1)
            if len(pernas) > 1:
                p["ang_canela_jogo"] = round(angulo_vertical(dir_mundo(m, pernas[1], "j", (0, -1, 0)), "baixo"), 1)
        # vão entre as pernas (no jogo)
        Pd = m.todos_pontos("r", [n for n in m.descendentes(r0)], True)
        Dd = caixa(Pd)
        p["vao_entre"] = nf(2 * (min(abs(Dd["lo"][0] - T["centro"][0]), abs(Dd["hi"][0] - T["centro"][0]))))
        p["perna_a_mostra"] = nf(Tj["lo"][1] - chao_j)
        if pe:
            Pp = caixa(m.todos_pontos("r", pe, True))
            dedos = [n for n in m.descendentes(pe[0]) if eh("dedo_pe", n) and n not in pe]
            Pt = m.todos_pontos("r", pe + dedos)
            Ap = caixa(Pt)
            p["pe"] = {"comp": nf(Ap["tam"][2]), "larg": nf(Ap["tam"][0]), "alt": nf(Pp["tam"][1]),
                       "comp_sem_dedos": nf(Pp["tam"][2]), "n_solidos": formas(m, pe)["solidos"],
                       "a_frente": nf(T["lo"][2] - Ap["lo"][2]), "atras": nf(Ap["hi"][2] - piv[2])}
            rd = [n for n in dedos if m.ossos[n].get("parent") not in dedos]
            unhas = [n for n in dedos if re.search(r"claw|talon|nail|unha|garra", n.lower())]
            rd = [n for n in rd if n not in unhas] or rd
            p["pe"]["dedos"] = len(rd)
            p["pe"]["dedo_tras"] = any(re.search(r"back|rear|tras|hallux", n.lower()) for n in rd) or \
                any(caixa(m.todos_pontos("r", m.descendentes(n)))["hi"][2] > Pp["hi"][2] + 0.5 for n in rd
                    if m.todos_pontos("r", m.descendentes(n)) is not None)
            fd = formas(m, dedos)
            p["pe"]["dedos_solidos"], p["pe"]["dedos_planos"], p["pe"]["dedos_girados"] = fd["solidos"], fd["planos"], fd["girados"]
            # abertura dos dedos: ângulo y do osso ou do cubo
            angs = []
            for n in rd:
                ry = (m.ossos[n].get("rotation") or [0, 0, 0])[1]
                cs = m.ossos[n].get("cubes", [])
                if abs(ry) < 1e-6 and cs and cs[0].get("rotation"):
                    ry = cs[0]["rotation"][1]
                angs.append(abs(ry))
            p["pe"]["abertura_dedos"] = max(angs) if angs else None
            p["pe"]["ang_pe_jogo"] = round(math.degrees(math.atan2(dir_mundo(m, pe[0], "j", (0, 0, -1))[0],
                                                                  -dir_mundo(m, pe[0], "j", (0, 0, -1))[2])), 1)
        elif segs:
            # pé dentro do último segmento: o que fica à frente do pivô
            Pl = caixa(m.todos_pontos("r", [segs[-1]]))
            p["pe"] = {"comp": nf(Pl["tam"][2]), "larg": nf(Pl["tam"][0]), "dentro_da_perna": True,
                       "dedos": len([n for n in m.descendentes(segs[-1]) if eh("dedo_pe", n)
                                     and m.ossos[n].get("parent") == segs[-1]])}
        p["formas"] = formas(m, m.descendentes(r0))
        res["perna"] = p

    # ---- cauda
    cr = [n for n in m.ordem if eh("cauda", n) and not eh("cauda", m.ossos[n].get("parent") or "")]
    if cr:
        r0 = cr[0]
        sub = m.descendentes(r0)
        cad = cadeia(m, r0, ["cauda"], [])
        f = formas(m, sub)
        Pt = m.todos_pontos("j", sub)
        c = {"ossos": len(sub), "elos": len(cad), "solidos": f["solidos"], "planos": f["planos"]}
        if Pt is not None:
            pv = m.pivo(r0, "j")
            d = Pt - pv
            k = np.argmax(np.linalg.norm(d, axis=1))
            c["comp"] = nf(np.linalg.norm(d[k]))
            c["elevacao"] = round(math.degrees(math.atan2(d[k, 1], abs(d[k, 2]) + 1e-6)), 0)
            c["raiz_y"] = round(float((m.pivo(r0, "r")[1] - T["lo"][1]) / T["tam"][1]), 2)
        ls = [caixa(m.todos_pontos("r", [n], True)) for n in cad if m.todos_pontos("r", [n], True) is not None]
        if len(ls) >= 2:
            c["afina"] = round(float(ls[-1]["tam"][0] / max(ls[0]["tam"][0], 1e-6)), 2)
            c["base_larg_tronco"] = round(float(ls[0]["tam"][0] / T["tam"][0]), 2)
        res["cauda"] = c
    return res


# ------------------------------------------------------------------ carregar
def idle(pasta_a, nossos):
    for f in glob.glob(os.path.join(pasta_a, "*.animation.json")):
        try:
            an = json.load(open(f, encoding="utf-8-sig"))["animations"]
        except Exception:
            continue
        for nome, a in an.items():
            if (nossos and nome.endswith(".idle")) or (not nossos and nome.endswith(".ground_idle")):
                out = {}
                for b, d in a.get("bones", {}).items():
                    out[b] = {}
                    for k in ("rotation", "position"):
                        if k in d:
                            s = amostrar(d[k], None, np.array([0.0]))
                            if s:
                                out[b][k] = [float(v[0]) for v in s[0]]
                return out
    return {}


EXCL = r"female|galar|hisui|alola|paldea|mega|gmax|_shiny|_alpha|wooden|aquatic|blaze|_combat|valencian|_tera"


def escolher_geo(pasta):
    geos = [g for g in glob.glob(os.path.join(pasta, "*.geo.json")) if not re.search(EXCL, os.path.basename(g))]
    if not geos:
        return None
    return sorted(geos, key=lambda g: len(os.path.basename(g)))[0]


def escolher_tex(pasta_t, geo):
    g = json.load(open(geo, encoding="utf-8-sig"))["minecraft:geometry"][0]["description"]
    tw, th = g.get("texture_width"), g.get("texture_height")
    base = os.path.basename(geo).replace(".geo.json", "").replace("_male", "")
    cands = [p for p in glob.glob(os.path.join(pasta_t, "*.png"))
             if not re.search(r"shiny|emissive|alpha|glow|_eyes|_e\d|_\d$|_mouth|_blink", os.path.basename(p))]
    cands.sort(key=lambda p: (os.path.basename(p).replace(".png", "") != base, len(p)))
    for p in cands:
        try:
            with Image.open(p) as im:
                if (im.width, im.height) == (tw, th):
                    return p
        except Exception:
            pass
    return cands[0] if cands else None


if __name__ == "__main__":
    M, T_, A, saida = sys.argv[1:5]
    nossos = "--nossos" in sys.argv
    tudo = {}
    for pasta in sorted(glob.glob(os.path.join(M, "*"))):
        nome = os.path.basename(pasta)
        geo = escolher_geo(pasta)
        if not geo:
            continue
        try:
            tex = escolher_tex(os.path.join(T_, nome), geo)
            tudo[nome] = medir(geo, tex, idle(os.path.join(A, nome), nossos))
        except Exception as e:  # noqa: BLE001
            tudo[nome] = {"erro": repr(e)[:200]}
    json.dump(tudo, open(saida, "w", encoding="utf-8"), ensure_ascii=False, indent=1, default=float)
    ok = [k for k, v in tudo.items() if "erro" not in v]
    print(len(tudo), "modelos,", len(ok), "medidos;", sum(1 for k in ok if not tudo[k]["quadrupede"] and tudo[k]["pernas_d"] >= 1), "com 2 pernas")
