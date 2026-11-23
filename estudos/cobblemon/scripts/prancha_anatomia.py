"""Estudo 10: pranchas de cada PARTE DO CORPO isolada (só os ossos daquela parte), na pose do idle do jogo.

Uma prancha por parte; cada linha é uma espécie, cada coluna uma vista:
  pescoco  — tronco + pescoço + cabeça (lado | 3/4)
  tronco   — só o tronco (frente | lado | 3/4)
  braco    — tronco + braços (frente na geometria em T | frente no idle | lado no idle)
  asa      — tronco + asas (lado | costas | frente), no idle
  pernas   — tronco + pernas (frente | lado | 3/4), no idle
  pes      — só um pé com os dedos (cima | lado | frente), ampliado
  cauda    — tronco + cauda (lado | cima)

Uso: python -I prancha_anatomia.py <M> <T> <A> <ferramentas/> <saida/> <ids separados por vírgula> [--nossos]
"""
import copy
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
import medir_anatomia as MA  # noqa: E402

FUNDO = (236, 236, 232)


def fonte(t):
    for f in ("arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(f, t)
        except OSError:
            pass
    return ImageFont.load_default()


def conjuntos(geo_path):
    m = MA.Modelo(geo_path)
    desc = m.descendentes
    tronco = [n for n in m.ordem if MA.eh("tronco", n) and not MA.eh("pescoco", n)]
    pesc = [n for n in m.ordem if MA.eh("pescoco", n)]
    cab = [n for n in m.ordem if MA.eh("cabeca", n)]
    cabeca = []
    if cab:
        h0 = min(cab, key=len)
        while m.ossos[h0].get("parent") in cab:
            h0 = m.ossos[h0]["parent"]
        cabeca = desc(h0)
    pesc = [n for n in pesc if n not in cabeca]

    def dois_lados(cats, excl):
        out = []
        for n in m.ordem:
            if any(MA.eh(c, n) for c in cats) and not any(MA.eh(c, n) for c in excl):
                pai = m.ossos[n].get("parent")
                if not (pai in m.ossos and any(MA.eh(c, pai) for c in cats)):
                    out += desc(n)
        return out

    braco = [n for n in dois_lados(["braco"], ["dedo_mao", "asa"]) if n not in cabeca]
    asas_r = MA.raizes(m, ["asa"], ["dedo_mao"])
    asa = []
    if asas_r:
        fech = [r for r in asas_r if "clos" in r.lower()]
        r0 = (fech or [r for r in asas_r if "open" not in r.lower()] or asas_r)[0]
        esq = r0.replace("right", "left").replace("_d", "_e")
        asa = desc(r0) + (desc(esq) if esq in m.ossos else [])
    pernas = dois_lados(["perna"], ["dedo_pe", "pe"])
    pe = []
    pr = MA.raizes(m, ["perna"], ["dedo_pe", "pe"])
    if pr:
        cad = MA.cadeia(m, pr[0], ["perna", "pe"], ["dedo_pe"])
        pes = [n for n in cad if MA.eh("pe", n)]
        pe = desc(pes[0]) if pes else desc(cad[-1])
    cr = [n for n in m.ordem if MA.eh("cauda", n) and not MA.eh("cauda", m.ossos[n].get("parent") or "")]
    cauda = desc(cr[0]) if cr else []
    return {"tronco": tronco, "pescoco": pesc, "cabeca": cabeca, "braco": braco, "asa": asa, "pernas": pernas,
            "pe": pe, "cauda": cauda}


def so(geo, manter):
    g = copy.deepcopy(geo)
    for b in g["minecraft:geometry"][0]["bones"]:
        if b["name"] not in manter:
            b["cubes"] = []
    return g


PRANCHAS = {
    "pescoco": (["tronco", "pescoco", "cabeca"], [(90, 0, "lado", True), (35, -15, "3/4", True)]),
    "tronco": (["tronco"], [(0, 0, "frente", True), (90, 0, "lado", True), (35, -15, "3/4", True)]),
    "braco": (["tronco", "braco"], [(0, 0, "frente: geometria", False), (0, 0, "frente: idle", True), (90, 0, "lado: idle", True)]),
    "asa": (["tronco", "asa"], [(90, 0, "lado", True), (180, 0, "costas", True), (0, 0, "frente", True)]),
    "pernas": (["tronco", "pernas"], [(0, 0, "frente", True), (90, 0, "lado", True), (35, -15, "3/4", True)]),
    "pes": (["pe"], [(0, -89, "de cima", True), (90, 0, "lado", True), (0, 0, "frente", True)]),
    "cauda": (["tronco", "cauda"], [(90, 0, "lado", True), (0, -89, "de cima", True)]),
}


def rodar(M, T, A, ferr, saida, ids, nossos):
    sys.path.insert(0, ferr)
    import render_geo as RG  # noqa: E402
    os.makedirs(saida, exist_ok=True)
    f14, f11 = fonte(15), fonte(12)
    for nome_p, (partes, vistas) in PRANCHAS.items():
        linhas = []
        for ident in ids:
            pasta = os.path.join(M, ident)
            geo_p = MA.escolher_geo(pasta)
            if not geo_p:
                continue
            tex_p = MA.escolher_tex(os.path.join(T, ident), geo_p)
            geo = json.load(open(geo_p, encoding="utf-8-sig"))
            tex = np.asarray(Image.open(tex_p).convert("RGBA")).astype(np.float32)
            base = os.path.basename(geo_p).replace(".geo.json", "").replace("_male", "")
            anim_p = os.path.join(A, ident, base + ".animation.json")
            if not os.path.exists(anim_p):
                cand = [f for f in os.listdir(os.path.join(A, ident))] if os.path.isdir(os.path.join(A, ident)) else []
                anim_p = os.path.join(A, ident, cand[0]) if cand else None
            an_nome = None
            if anim_p:
                nomes = json.load(open(anim_p, encoding="utf-8-sig"))["animations"].keys()
                alvo = ".idle" if nossos else ".ground_idle"
                an_nome = next((n for n in nomes if n.endswith(alvo)), None)
            anim = RG.carregar_animacao(anim_p, an_nome) if an_nome else {}
            cj = conjuntos(geo_p)
            manter = set(sum((cj[p] for p in partes), []))
            if not any(cj[p] for p in (partes[1:] or partes)):
                continue
            g2 = so(geo, manter)
            # escala: a altura inteira do bicho vira ~210 px (pés: ~4x mais perto)
            Pall = MA.Modelo(geo_p).todos_pontos("r")
            H = float(Pall[:, 1].max() - Pall[:, 1].min())
            esc = (210 / H) * (3.2 if nome_p == "pes" else 1.0)
            imgs = []
            for yaw, pitch, rot, idle in vistas:
                fc = RG.faces_do_modelo(g2, anim if idle else {})
                im = RG.desenhar(fc, tex, yaw, pitch, esc, fundo=FUNDO)
                imgs.append((im, rot))
            hh = max(i.height for i, _ in imgs) + 18
            ww = sum(max(i.width, 90) for i, _ in imgs) + 150
            lin = Image.new("RGB", (ww, hh), FUNDO)
            d = ImageDraw.Draw(lin)
            d.text((6, 8), ident.split("_", 1)[-1], fill=(150, 20, 20), font=f14)
            x = 150
            for im, rot in imgs:
                lin.paste(im, (x, 18)); d.text((x + 3, 2), rot, fill=(40, 40, 40), font=f11)
                x += max(im.width, 90)
            linhas.append(lin)
        if not linhas:
            continue
        W = max(l.width for l in linhas); Ht = sum(l.height for l in linhas) + 30
        out = Image.new("RGB", (W, Ht), FUNDO)
        ImageDraw.Draw(out).text((6, 6), f"Estudo 10 · {nome_p} (só os ossos dessa parte; pose do idle salvo indicação)",
                                 fill=(20, 20, 20), font=f14)
        y = 30
        for l in linhas:
            out.paste(l, (0, y)); y += l.height
        out.save(os.path.join(saida, f"prancha_{nome_p}.png"))
        print("gravado", nome_p, out.size)


if __name__ == "__main__":
    M, T, A, ferr, saida, ids = sys.argv[1:7]
    rodar(M, T, A, ferr, saida, ids.split(","), "--nossos" in sys.argv)
