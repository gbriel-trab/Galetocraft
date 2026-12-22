"""Árvore de ossos (nome, nº de peças) de cada modelo."""
import json
import sys
from comum import NOSSOS, cob, nosso

for n in sys.argv[1].split(","):
    m = nosso(n) if n in NOSSOS else cob(n)
    g = json.load(open(m["geo"], encoding="utf-8-sig"))["minecraft:geometry"][0]
    filhos = {}
    info = {}
    for b in g["bones"]:
        filhos.setdefault(b.get("parent"), []).append(b["name"])
        info[b["name"]] = len(b.get("cubes", []))
    print("==", n, g["description"].get("texture_width"), g["description"].get("texture_height"))

    def andar(x, p):
        tot = info[x]
        linhas = []
        for f in filhos.get(x, []):
            t, l = andar(f, p + 1)
            tot += t; linhas += l
        return tot, ["%s%s(%d/%d)" % ("  " * p, x, info[x], tot)] + linhas

    for r in filhos.get(None, []):
        t, l = andar(r, 0)
        # só até a profundidade 3 para caber
        print(" ".join(x.strip() for x in l if len(x) - len(x.lstrip()) <= int(sys.argv[2]) * 2))
