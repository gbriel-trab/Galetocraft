"""Mede as animações dos galetos: peso, passo, cabeça, voltas que fecham e gestos de golpe.

Uso: python3 estudos/animacao_voxel/medir_clipes.py                    (o que está no jogo)
     python3 estudos/animacao_voxel/medir_clipes.py pasta1 pasta2…      (outra versão, para comparar)
Só lê; não muda nada.
"""
import json
import statistics as st
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np

RAIZ = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(RAIZ / "ferramentas/animacao"))
import bedrock  # noqa: E402

GECKO = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/geckolib"
bedrock.ESTRITO = False


def giro(r):
    """Matriz de um giro em graus, na ordem do GeckoLib (Z, depois Y, depois X)."""
    a, b, c = np.radians(r)
    ca, sa, cb, sb, cc, sc = np.cos(a), np.sin(a), np.cos(b), np.sin(b), np.cos(c), np.sin(c)
    return np.array([[cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa], [sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa], [-sb, cb * sa, cb * ca]])


def pose(ossos, ordem, clipe, t):
    """Onde cada osso está: {osso: (giro no mundo, deslocamento)}; um ponto p do modelo vai para giro @ p + deslocamento."""
    a = clipe.amostrar(t) if clipe else {}
    m = {}
    for n in ordem:
        o = ossos[n]
        r, p, s = a.get(n, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
        R = giro(np.array(o["rot"], float) + r) @ np.diag(s)
        piv = np.array(o["pivo"], float)
        d = piv + np.array(p, float) - R @ piv
        if o["pai"] in m:
            Rp, dp = m[o["pai"]]
            R, d = Rp @ R, Rp @ d + dp
        m[n] = (R, d)
    return m


def ordena(ossos):
    ordem, vistos = [], set()
    def vai(n):
        if n in vistos or n not in ossos:
            return
        vai(ossos[n]["pai"])
        vistos.add(n)
        ordem.append(n)
    for n in ossos:
        vai(n)
    return ordem


def abaixo(ossos, n):
    """O osso e tudo que está pendurado nele."""
    r = {n}
    mudou = True
    while mudou:
        novos = {k for k, o in ossos.items() if o["pai"] in r} - r
        r |= novos
        mudou = bool(novos)
    return r


def cantos(ossos, nomes):
    return {n: np.array([[x, y, z] for c in ossos[n]["cubos"] for x in (c["de"][0], c["ate"][0]) for y in (c["de"][1], c["ate"][1]) for z in (c["de"][2], c["ate"][2])], float) for n in nomes if ossos[n]["cubos"]}


def rastro(ossos, ordem, clipe, pecas, voltas=1, n=48):
    """O ponto mais baixo de um conjunto de peças, instante a instante."""
    r = []
    for i in range(n * voltas):
        m = pose(ossos, ordem, clipe, clipe.duracao * i / n)
        pontos = np.concatenate([(m[k][0] @ c.T).T + m[k][1] for k, c in pecas.items()])
        r.append(pontos[pontos[:, 1].argmin()])
    return np.array(r)


def mede(trabalho):
    pastas, bicho = trabalho
    ossos, _ = bedrock.carregar_geo(GECKO / f"models/entity/{bicho}.geo.json")
    ordem = ordena(ossos)
    clipes, chaves = {}, 0
    for p in pastas:
        for f in (p / f"{bicho}.animation.json", p / f"{bicho}_vida.animation.json"):
            if f.exists():
                for k, a in json.loads(f.read_text(encoding="utf-8"))["animations"].items():
                    clipes[k.split(".")[-1]] = bedrock.Animacao(k, a)
                    chaves += sum(len(c) if isinstance(c, dict) else 1 for o in a.get("bones", {}).values() for c in o.values())
    ys = [y for o in ossos.values() for c in o["cubos"] for y in (c["de"][1], c["ate"][1])]
    alto = max(ys) - min(0, min(ys))
    r = {"bicho": bicho, "clipes": len(clipes), "chaves": chaves}
    pes = [n for n in ("pe_e", "pe_d") if n in ossos]
    pecas = [cantos(ossos, abaixo(ossos, p)) for p in pes]
    for nome in ("walk", "corrida"):
        c = clipes.get(nome)
        if c is None or not pecas or not all(pecas):
            continue
        passo = max(np.ptp(rastro(ossos, ordem, c, q)[:, 2]) for q in pecas)
        r[nome + "_passo"], r[nome + "_dura"] = passo / alto, c.duracao
    if "walk" in clipes and "corrida" in clipes:
        # quanto a pose da corrida se afasta da pose do andar, no mesmo ponto da volta
        d = []
        for i in range(12):
            a, b = (pose(ossos, ordem, clipes[k], clipes[k].duracao * i / 12) for k in ("walk", "corrida"))
            d.append(np.mean([np.linalg.norm((a[n][0] - b[n][0]) @ np.array(ossos[n]["pivo"], float) + a[n][1] - b[n][1]) for n in ordem if ossos[n]["cubos"]]))
        r["corrida_difere"] = st.mean(d) / alto
    # as voltas: o fim tem de encostar no começo
    pior = 0
    for k in ("idle", "walk", "corrida", "dormir", "voo"):
        c = clipes.get(k)
        if c is None or not c.loop:
            continue
        a, b = c.amostrar(0), c.amostrar(c.duracao - 1e-4)
        for n in a:
            q = np.array(ossos[n]["rot"], float) if n in ossos else np.zeros(3)
            volta = np.trace(giro(q + a[n][0]).T @ giro(q + b[n][0]))
            pior = max(pior, np.degrees(np.arccos(np.clip((volta - 1) / 2, -1, 1))))
    r["volta"] = pior
    # os gestos de golpe: clipes diferentes que servem de golpe
    r["golpes"] = sum(1 for k in clipes if k.startswith(("golpe_", "apoio_")) or k in ("ataque", "ataque_investida"))
    for k in ("ataque", "golpe_corpo"):
        if k in clipes:
            c = clipes[k]
            n = 50
            w = [pose(ossos, ordem, c, c.duracao * i / n) for i in range(n + 1)]
            cab = "cabeca" if "cabeca" in ossos else "corpo"
            f = np.array([m[cab][0] @ np.array(ossos[cab]["pivo"], float) + m[cab][1] for m in w])
            bate = int(f[:, 2].argmin())                        # a cabeça mais à frente
            r["bote"] = np.linalg.norm(f[bate] - f[0]) / alto
            r["arma"] = max(np.linalg.norm(x - f[0]) for x in f[:max(1, bate * 3 // 5)]) / alto      # o quanto sai do lugar para tomar impulso, antes de atacar
    return r


def main():
    pastas = [Path(p) for p in sys.argv[1:]] or [GECKO / "animations/entity"]
    bichos = sorted({f.name.split(".")[0].removesuffix("_vida") for p in pastas for f in p.glob("*.animation.json")})
    with Pool(3) as p:
        l = p.map(mede, [(pastas, b) for b in bichos])
    meio = lambda k: st.median(x[k] for x in l if k in x)
    print("%d galetos, %d clipes, %d quadros-chave" % (len(l), sum(x["clipes"] for x in l), sum(x["chaves"] for x in l)))
    print("passada andando: %.0f%% da altura em %.2f s; correndo: %.0f%% em %.2f s" % (100 * meio("walk_passo"), meio("walk_dura"), 100 * meio("corrida_passo"), meio("corrida_dura")))
    print("a corrida se afasta do andar: %.1f%% da altura (o menos: %s)" % (100 * meio("corrida_difere"), min((x["corrida_difere"], x["bicho"]) for x in l if "corrida_difere" in x)[1]))
    abre = [x for x in l if x["volta"] > 2]
    print("voltas que não fecham (mais de 2 graus): %d galetos%s" % (len(abre), "; a pior: %.0f graus, %s" % max((x["volta"], x["bicho"]) for x in abre) if abre else ""))
    print("gestos de golpe por galeto: %.0f (de %d a %d)" % (meio("golpes"), min(x["golpes"] for x in l), max(x["golpes"] for x in l)))
    print("no golpe de corpo, a cabeça se arma %.0f%% da altura antes e viaja %.0f%% até bater" % (100 * meio("arma"), 100 * meio("bote")))


if __name__ == "__main__":
    main()
