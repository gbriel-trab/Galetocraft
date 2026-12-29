"""Mede os clipes de animação que estão no jogo: quantos são, quanto duram, como vão de uma pose à outra e em que ponto do golpe está a parte mais rápida.

Uso: python3 estudos/animacao_voxel/medir_clipes.py      (só lê; não muda nada)
"""
import json
import statistics as st
from collections import Counter, defaultdict
from pathlib import Path

PASTA = Path(__file__).resolve().parents[2] / "galetocraft/src/main/resources/assets/galetocraft/geckolib/animations/entity"


def valor(q):
    """Os três números de um quadro-chave; None quando é uma conta (molang)."""
    if isinstance(q, dict):
        q = q.get("post") or q.get("vector") or q.get("pre")
    if isinstance(q, dict):
        q = q.get("vector")
    try:
        return [float(x) for x in q]
    except (TypeError, ValueError):
        return None


def quadros(canal):
    """(tempo, quadro) de um canal, em ordem."""
    if not isinstance(canal, dict):
        return []
    r = []
    for t, q in canal.items():
        try:
            r.append((float(t), q))
        except ValueError:
            pass
    return sorted(r, key=lambda x: x[0])


def ritmo(clipe):
    """(duração, instante mais rápido, segundos quase parado), somando giro e posição de todos os ossos."""
    dura = clipe["animation_length"]
    n = int(dura * 60) + 1
    pressa = [0.0] * n
    for osso in clipe["bones"].values():
        for canal, peso in (("rotation", 1), ("position", 6)):
            pontos = [(t, valor(q)) for t, q in quadros(osso.get(canal))]
            pontos = [p for p in pontos if p[1]]
            for (t0, a), (t1, b) in zip(pontos, pontos[1:]):
                if t1 > t0:
                    v = sum(abs(x - y) for x, y in zip(a, b)) / (t1 - t0) * peso
                    for i in range(int(t0 * 60), min(n, int(t1 * 60) + 1)):
                        pressa[i] += v
    mais = max(pressa)
    return dura, pressa.index(mais) / 60, sum(v < mais * 0.03 for v in pressa) / 60


def main():
    curvas, especies, total, golpes = Counter(), set(), 0, defaultdict(list)
    for arquivo in sorted(PASTA.glob("*.animation.json")):
        especies.add(arquivo.name.split(".")[0].removesuffix("_vida"))
        for nome, clipe in json.loads(arquivo.read_text(encoding="utf-8"))["animations"].items():
            total += 1
            for osso in clipe.get("bones", {}).values():
                for canal in osso.values():
                    for _, q in quadros(canal):
                        curvas[q.get("lerp_mode") or q.get("easing") or "linear" if isinstance(q, dict) else "linear"] += 1
            curto = nome.split(".")[-1]
            if curto in ("ataque", "ataque_investida", "dor"):
                golpes[curto].append(ritmo(clipe))
    soma = sum(curvas.values())
    print("%d clipes de %d galetos; quadros-chave: %s" % (total, len(especies), ", ".join("%s %.0f%%" % (k, 100 * v / soma) for k, v in curvas.most_common())))
    for nome, l in golpes.items():
        dura, pico, parado = (st.median(x[i] for x in l) for i in range(3))
        print("%-17s dura %.2f s; mais rápido em %.2f s (%.0f%% do clipe); quase parado por %.2f s" % (nome, dura, pico, 100 * pico / dura, parado))


if __name__ == "__main__":
    main()
