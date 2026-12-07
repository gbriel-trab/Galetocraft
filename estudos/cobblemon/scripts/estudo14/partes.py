"""Estudo 14 — DESMONTE: cada parte (cabeça, tronco, asa/braço, perna, cauda) sozinha, nossos × Cobblemon,
na escala do JOGO (mesmo nº de pixels de tela por pixel do Minecraft), e a tabela de proporções por parte."""
import glob
import json
import os
import sys

import numpy as np

from comum import COB, NOSSOS, RG, SAIDA, carregar, cob, grade, nosso
from medir_divergencia import ESCALA_NOSSA

MAPA = {
    "cocorak": dict(cabeca=(["cabeca"], []), tronco=(["corpo"], ["cabeca", "asa_d", "asa_e", "cauda"]), asa=(["asa_e"], []),
                    perna=(["coxa_e"], []), cauda=(["cauda"], [])),
    "cocorion": dict(cabeca=(["cabeca"], []), tronco=(["corpo"], ["cabeca", "ombro_d", "ombro_e", "cauda"]), asa=(["ombro_e"], []),
                     perna=(["coxa_e"], []), cauda=(["cauda"], [])),
    "pirococo": dict(cabeca=(["cabeca"], []), tronco=(["corpo"], ["cabeca", "asa_d", "asa_e", "cauda"]), asa=(["asa_e"], []),
                     perna=(["coxa_e"], []), cauda=(["cauda"], [])),
    "cocorrego": dict(cabeca=(["cabeca"], []), tronco=(["corpo"], ["cabeca", "manga_d", "manga_e"]), asa=(["manga_e"], []),
                      perna=(["perna_e"], []), cauda=([], [])),
    "esporoco": dict(cabeca=(["cabeca"], []), tronco=(["corpo"], ["cabeca", "asa_d", "asa_e", "cauda", "cipo"]), asa=(["asa_e"], []),
                     perna=(["perna_e"], []), cauda=(["cauda", "cipo"], [])),
}


def mapa_cob(geo):
    nomes = [b["name"] for b in geo["minecraft:geometry"][0]["bones"]]

    def prim(*c):
        for x in c:
            if x in nomes:
                return [x]
        return []
    cab = prim("head", "head_ai", "neck")
    asa = prim("wing_left", "arm_left", "wing_left1", "wings")
    asa_d = prim("wing_right", "arm_right", "wing_right1")
    per = prim("thigh_left", "leg_left")
    per_d = prim("thigh_right", "leg_right")
    cau = prim("tail", "tail1")
    return dict(cabeca=(cab, []), tronco=(["body"], cab + asa + asa_d + per + per_d + cau), asa=(asa, []), perna=(per, []), cauda=(cau, []))


def faces_parte(geo, anim, incluir, excluir):
    """Como RG.faces_do_modelo, mas só emite as peças dos ossos dentro de `incluir` (com filhos) e fora de `excluir`."""
    g = geo["minecraft:geometry"][0]
    ossos = {b["name"]: b for b in g["bones"]}
    filhos = {}
    for b in g["bones"]:
        filhos.setdefault(b.get("parent"), []).append(b["name"])
    faces = []; caixas = []

    def andar(nome, M, dentro):
        b = ossos[nome]
        if nome in excluir:
            dentro = False
        elif nome in incluir:
            dentro = True
        a = anim.get(nome, {})
        p = b.get("pivot", [0, 0, 0]); r = b.get("rotation", [0, 0, 0]); ar = a.get("rotation", [0, 0, 0])
        sc = a.get("scale", [1, 1, 1]); pos = a.get("position", [0, 0, 0])
        if min(abs(x) for x in sc) < 1e-3:
            return
        A = RG.rot(-(r[0] + ar[0]), -(r[1] + ar[1]), r[2] + ar[2]) @ np.diag(sc)
        Mn = RG.compor(M, RG.em_volta(A, (-p[0], p[1], p[2]), (-pos[0], pos[1], pos[2])))
        if dentro:
            for c in b.get("cubes", []):
                o, s, i = c["origin"], c["size"], c.get("inflate", 0)
                de = [-(o[0] + s[0]) - i, o[1] - i, o[2] - i]; ate = [-o[0] + i, o[1] + s[1] + i, o[2] + s[2] + i]
                Mc = Mn
                cr = c.get("rotation")
                if cr and any(abs(x) > 1e-9 for x in cr):
                    cp = c.get("pivot", [0, 0, 0])
                    Mc = RG.compor(Mn, RG.em_volta(RG.rot(-cr[0], -cr[1], cr[2]), (-cp[0], cp[1], cp[2])))
                uv = c.get("uv", [0, 0])
                if isinstance(uv, dict):
                    rets = {k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]] for k, f in uv.items()}
                else:
                    rets = RG.uv_caixa(uv[0], uv[1], s, c.get("mirror", b.get("mirror", False)))
                pts8 = np.array([[x, y, z] for x in (de[0], ate[0]) for y in (de[1], ate[1]) for z in (de[2], ate[2])]) @ Mc[0].T + Mc[1]
                caixas.append((pts8, [abs(v) for v in s]))
                for face, ret in rets.items():
                    if abs(ret[2] - ret[0]) < 1e-6 or abs(ret[3] - ret[1]) < 1e-6:
                        continue
                    pts = [Mc[0] @ np.array(RG.canto(face, de, ate, u, v), float) + Mc[1] for u, v in ((0, 0), (1, 0), (0, 1))]
                    faces.append((pts, ret, Mc[0] @ np.array(RG.NORMAL[face], float)))
        for f in filhos.get(nome, []):
            andar(f, Mn, dentro)

    for raiz in filhos.get(None, []):
        andar(raiz, (np.eye(3), np.zeros(3)), False)
    return faces, caixas


def escala_de(m):
    if m["nosso"]:
        return ESCALA_NOSSA[m["id"]]
    sp = glob.glob(os.path.join(COB, "S", "**", m["id"] + ".json"), recursive=True)
    return json.load(open(sp[0], encoding="utf-8")).get("baseScale", 1.0) if sp else 1.0


def main():
    pares = [x.split(":") for x in sys.argv[1].split(",")]
    k = float(sys.argv[2]) if len(sys.argv) > 2 else 10.0
    vistas = dict(cabeca=((0, 0, "frente"), (90, 0, "perfil"), (35, -15, "3/4")), tronco=((0, 0, "frente"), (90, 0, "perfil")),
                  asa=((0, 0, "frente"), (90, 0, "perfil")), perna=((0, 0, "frente"), (90, 0, "perfil")),
                  cauda=((90, 0, "perfil"), (180, 0, "costas")))
    tab = []
    for parte, vs in vistas.items():
        cel = []
        for par in pares:
            for n in par:
                m = nosso(n) if n in NOSSOS else cob(n)
                geo, tex, an = carregar(m)
                mp = MAPA[n] if m["nosso"] else mapa_cob(geo)
                inc, exc = mp[parte]
                esc = escala_de(m)
                todas, cx_t = faces_parte(geo, an, [geo["minecraft:geometry"][0]["bones"][0]["name"]], [])
                tudo = np.vstack([c[0] for c in cx_t]); alt = tudo[:, 1].max() - min(0, tudo[:, 1].min())
                fs, cx = faces_parte(geo, an, inc, exc) if inc else ([], [])
                if cx:
                    P = np.vstack([c[0] for c in cx])
                    d = P.max(0) - P.min(0)
                    sol = [c for c in cx if min(c[1]) > 0]; pl = [c for c in cx if min(c[1]) == 0]
                    vols = sorted((c[1][0] * c[1][1] * c[1][2] for c in sol), reverse=True)
                    maior = max(sol, key=lambda c: c[1][0] * c[1][1] * c[1][2])[1] if sol else [0, 0, 0]
                    tab.append(dict(id=n, nosso=m["nosso"], parte=parte, pecas=len(cx), solidos=len(sol), planos=len(pl),
                                    larg=round(float(d[0]), 1), alt=round(float(d[1]), 1), fundo=round(float(d[2]), 1),
                                    alt_rel=round(float(d[1] / alt), 2), larg_rel=round(float(d[0] / alt), 2), fundo_rel=round(float(d[2] / alt), 2),
                                    px_jogo=[round(float(x * esc), 1) for x in d], maior=maior,
                                    maior_pct_vol=round(100 * vols[0] / max(sum(vols), 1e-9)) if vols else 0))
                for y, p, r in vs:
                    if fs:
                        im = RG.desenhar(fs, tex, y, p, k * esc)
                    else:
                        from PIL import Image
                        im = Image.new("RGB", (30, 30), (235, 235, 230))
                    cel.append((im, ("NOSSO " if m["nosso"] else "cobblemon ") + n + " " + r))
        grade(cel, len(vs) * 2, os.path.join(SAIDA, "p_%s.png" % parte), titulo="%s — escala do JOGO (%d px de tela por pixel do Minecraft)" % (parte.upper(), k))
    json.dump(tab, open(os.path.join(SAIDA, "partes.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    for parte in vistas:
        print("==", parte)
        for t in tab:
            if t["parte"] == parte:
                print("  %-10s %s pç %3d (sól %2d pl %2d) LxAxF %5.1f x %5.1f x %5.1f u | rel alt %.2f larg %.2f fundo %.2f | no jogo %s px | maior sólido %s = %d%% do volume"
                      % (t["id"], "N" if t["nosso"] else "c", t["pecas"], t["solidos"], t["planos"], t["larg"], t["alt"], t["fundo"],
                         t["alt_rel"], t["larg_rel"], t["fundo_rel"], t["px_jogo"], t["maior"], t["maior_pct_vol"]))


main()
