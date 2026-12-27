"""Estudo 14, adendo "modelo aberto": como o Cobblemon monta a asa/braço ABERTO desde a geometria, e como estão os nossos.

Para cada modelo: envergadura das asas/braços na geometria (sem animação) e em cada pose, em relação à largura do corpo
sem eles; peças e planos; ossos em corrente; se há DOIS conjuntos (wing_open + wing_closed) trocados pelo poser; e, nos
nossos, que ossos ficam escondidos (escala 0) em cada animação.

Uso (de dentro desta pasta, com COBBLEMON_EXTRAIDO apontado; ver comum.py):
  python asas_abertas.py [nome1,nome2,...]
"""
import glob
import json
import os
import re
import sys

import numpy as np

from comum import COB, NOSSOS, RG, carregar, cob, nosso
from medir_divergencia import cantos, cubos

AVES = ["staraptor", "talonflame", "swellow", "noctowl", "honchkrow", "unfezant", "braviary", "pidgeot", "decidueye",
        "corviknight", "blaziken", "combusken"]
RX_COB = r"wing|^arms?$|arm_(left|right)|forearm"
RX_NOSSO = r"^(asa|braco|manga|leque|ombro_[de]$)"


def analisar(m):
    rx = RX_NOSSO if m["nosso"] else RX_COB
    geo = json.load(open(m["geo"], encoding="utf-8-sig"))
    pai = {b["name"]: b.get("parent") for b in geo["minecraft:geometry"][0]["bones"]}
    filhos = {}
    for b, p in pai.items():
        filhos.setdefault(p, []).append(b)

    def cadeia(b):
        c = []
        while b:
            c.append(b)
            b = pai.get(b)
        return c

    def fundo(b):
        return 1 + max([fundo(f) for f in filhos.get(b, [])] or [0])

    def e_asa(c, r=rx):
        return any(re.search(r, o, re.I) for o in cadeia(c["osso"]))

    cs0, _ = cubos(geo, {})
    corpo = np.vstack([cantos(c) for c in cs0 if not e_asa(c)])[:, 0]
    larg = float(corpo.max() - corpo.min())

    def env(cs, r=rx):
        sel = [c for c in cs if e_asa(c, r)]
        if not sel:
            return None
        x = np.vstack([cantos(c) for c in sel])[:, 0]
        return float(x.max() - x.min()), len(sel), sum(1 for c in sel if min(c["tam"]) == 0)

    dois = any("wing_open" in b or "wings_open" in b for b in pai)
    raizes = [b for b in pai if re.search(rx, b, re.I) and not any(re.search(rx, o, re.I) for o in cadeia(pai.get(b)))]
    print("\n%s%s — largura do corpo sem asas/braços %.0f u — %s" % (
        "NOSSO " if m["nosso"] else "", m["id"], larg,
        "2 CONJUNTOS (asa aberta + asa fechada, trocados pelo poser)" if dois else "1 asa/braço que dobra"))
    grupos = [("aberta", r"wings?_open"), ("fechada", r"wings?_closed")] if dois else [("asa/braço", rx)]
    for rot, r in grupos:
        a = env(cs0, r)
        if a:
            print("  %-9s na geometria: envergadura %3.0f u = %.1f × corpo · %d peças (%d planos)" % (rot, a[0], a[0] / larg, a[1], a[2]))
    if raizes:
        print("  ossos em corrente: até %d (%s)" % (max(fundo(r) for r in raizes), ", ".join(sorted(raizes))[:90]))
    if m.get("anim"):
        nomes = list(json.load(open(m["anim"], encoding="utf-8-sig"))["animations"])
        if not m["nosso"]:
            nomes = [m["idle"]] if m.get("idle") else []
        for k in nomes:
            an = RG.carregar_animacao(m["anim"], k)
            cs, _ = cubos(geo, an)
            a = env(cs)
            esc = sorted(b for b, v in an.items() if "scale" in v and min(abs(x) for x in v["scale"]) < 1e-3)
            if a:
                print("  %-22s envergadura %3.0f u = %.1f × corpo%s" % (
                    k.split(".")[-1] + " (t = 0):", a[0], a[0] / larg, (" · escondidos (escala 0): " + ", ".join(esc)[:110]) if esc else ""))
    if dois:
        for p in glob.glob(os.path.join(COB, "P", "**", m["id"] + "*.json"), recursive=True):
            j = json.load(open(p, encoding="utf-8-sig"))
            ab = [n for n, pose in (j.get("poses") or {}).items()
                  if any("open" in t.get("part", "") and t.get("isVisible") is True for t in pose.get("transformedParts", []))]
            if ab:
                print("  poses que mostram a asa ABERTA:", ", ".join(ab)[:200])


if __name__ == "__main__":
    lista = sys.argv[1].split(",") if len(sys.argv) > 1 else AVES + NOSSOS
    for n in lista:
        analisar(nosso(n) if n in NOSSOS else cob(n))
