"""As constelações do Fim, uma por espécie: o contorno de cada galeto, tirado do modelo aprovado e reduzido a poucas estrelas ligadas por fios.

Cada uma sai de uma vista do modelo ({@code VISTA}: quanto ele está virado); o contorno é simplificado até sobrar o número de estrelas pedido.
O olho é a estrela mais forte. Atrás dos fios vai a figura do galeto, feita de luz fraca, como nos mapas do céu antigos.

Grava galetocraft_dados/constelacoes.json, com as estrelas numa folha de -1 a 1 (x para a direita, y para cima), textures/ceu/<id>.png, a
figura nessa mesma folha, e textures/ceu/estrela.png.

Uso: python3 ferramentas/constelacoes.py [--ver FOLHA.png]
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import render_geo

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources"
MODELOS = RAIZ / "assets/galetocraft/geckolib"

ORDEM = ["pirococo", "cocorrego", "esporoco", "cocorak", "cocorion", "cocorvolt", "taturico", "axococo", "vagalo", "morcegalo", "espinhoco", "salambrasa",
         "quartzalo", "carangoco", "faiscoco", "libeloco", "castoroco", "mariposoco", "renacoco", "frankoco", "cabacoco", "sirenoco", "quetzalcoco", "wukoco",
         "garnaparte", "karakanto", "alvorante", "esporacus", "kintsugema", "cisnevao", "corveu", "alectarion", "vesperon", "abissario",
         "tartugalo", "polvoco", "baiaco", "martelion", "morsgard", "medusiria", "abissolume", "glacibala", "orcarrasco", "nidharok"]
# quanto o galeto está virado e quantas estrelas ficam no contorno
VISTA = {e: (52, 15) for e in ORDEM} | dict(cocorak=(90, 16), cocorvolt=(90, 16), taturico=(74, 15), axococo=(90, 15), salambrasa=(90, 15), castoroco=(90, 16), frankoco=(90, 15),
        sirenoco=(78, 16), quetzalcoco=(90, 17), carangoco=(52, 17), libeloco=(52, 17), cabacoco=(52, 17), wukoco=(52, 19), quartzalo=(66, 15),
        karakanto=(90, 16), alvorante=(90, 17), esporacus=(66, 16), kintsugema=(90, 17), cisnevao=(90, 17), corveu=(90, 17), alectarion=(90, 18), vesperon=(90, 18), abissario=(52, 19),
        pirococo=(90, 18), tartugalo=(90, 16), polvoco=(30, 17), baiaco=(66, 17), martelion=(90, 17), morsgard=(66, 16), medusiria=(0, 23), abissolume=(90, 18),
        glacibala=(90, 17), orcarrasco=(90, 19), nidharok=(90, 22))


def faces(especie):
    geo = json.loads((MODELOS / "models/entity" / f"{especie}.geo.json").read_text(encoding="utf-8"))
    tex = np.asarray(Image.open(RAIZ / f"assets/galetocraft/textures/entity/{especie}.png").convert("RGBA")).astype(np.float32)
    return render_geo.faces_do_modelo(geo), tex


def sombra(especie, yaw):
    """A sombra do galeto, como uma máscara, e quantos pontos ela tem por unidade."""
    f, tex = faces(especie)
    cheia = tex.copy()
    cheia[..., :3] = 0
    im = np.asarray(render_geo.desenhar(f, cheia, yaw, 0, 4, (255, 255, 255), 6, 1).convert("L"))
    return im < 128


def figura(especie, yaw, lado=64):
    """O galeto de luz: só claro e escuro, sem as cores dele, numa folha quadrada que casa com as estrelas."""
    f, tex = faces(especie)
    meia = np.dstack([tex[..., :3], tex[..., 3:]])
    im = np.asarray(render_geo.desenhar(f, meia, yaw, 0, 4, (0, 0, 0), 6, 1)).astype(np.float32)
    m = sombra(especie, yaw)
    luz = im @ np.array([.35, .5, .15], np.float32)
    dentro = luz[m]
    luz = np.clip((luz - np.percentile(dentro, 4)) / max(1, np.percentile(dentro, 97) - np.percentile(dentro, 4)), 0, 1)
    return m, luz


def folha(especie, yaw, meio, k, lado=64):
    m, luz = figura(especie, yaw)
    ys, xs = np.mgrid[0:lado, 0:lado]
    x = meio[0] + ((xs + .5) / lado * 2 - 1) * k
    y = meio[1] + ((ys + .5) / lado * 2 - 1) * k
    a, b = np.floor(y).astype(int), np.floor(x).astype(int)
    vale = (a >= 0) & (b >= 0) & (a < m.shape[0]) & (b < m.shape[1])
    a, b = a.clip(0, m.shape[0] - 1), b.clip(0, m.shape[1] - 1)
    tem = vale & m[a, b]
    im = np.zeros((lado, lado, 4), np.uint8)
    im[..., :3] = 255
    im[..., 3] = np.where(tem, 70 + 185 * luz[a, b] ** 1.3, 0).astype(np.uint8)
    return Image.fromarray(im)


def contorno(m):
    """O contorno de fora da maior mancha, ponto a ponto (Moore)."""
    H, W = m.shape
    m = np.pad(m, 1)
    vista, melhor = np.zeros_like(m), None
    for y, x in zip(*np.nonzero(m)):
        if vista[y, x]:
            continue
        pilha, mancha = [(y, x)], []
        vista[y, x] = True
        while pilha:
            a, b = pilha.pop()
            mancha.append((a, b))
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    if m[a + dy, b + dx] and not vista[a + dy, b + dx]:
                        vista[a + dy, b + dx] = True
                        pilha.append((a + dy, b + dx))
        if melhor is None or len(mancha) > len(melhor):
            melhor = mancha
    so = np.zeros_like(m)
    for a, b in melhor:
        so[a, b] = True
    volta = [(0, -1), (-1, -1), (-1, 0), (-1, 1), (0, 1), (1, 1), (1, 0), (1, -1)]
    y, x = min(melhor)
    comeco, de, l = (y, x), 0, [(x - 1, y - 1)]
    for _ in range(20000):
        for k in range(8):
            j = (de + k) % 8
            a, b = y + volta[j][0], x + volta[j][1]
            if so[a, b]:
                de = (j + 6) % 8 if j % 2 == 0 else (j + 5) % 8
                y, x = a, b
                break
        if (y, x) == comeco:
            break
        l.append((x - 1, y - 1))
    return l


def simplificar(l, n):
    """Tira do contorno, um por um, o ponto que menos faz falta (a menor área com os vizinhos), até sobrarem n."""
    l = [np.array(p, float) for p in l]
    def area(i):
        (ax, ay), (bx, by) = l[i] - l[i - 1], l[(i + 1) % len(l)] - l[i - 1]
        return abs(ax * by - ay * bx)
    a = [area(i) for i in range(len(l))]
    while len(l) > n:
        i = int(np.argmin(a))
        del l[i], a[i]
        for j in (i - 1, i % len(l)):
            a[j] = area(j)
    return l


def olho(especie, yaw):
    """O meio da pálpebra deste lado, na mesma conta da sombra."""
    f, _ = faces(especie)
    geo = json.loads((MODELOS / "models/entity" / f"{especie}.geo.json").read_text(encoding="utf-8"))
    g = geo["minecraft:geometry"][0]
    V = render_geo.rot(0, yaw, 0)
    pts = [V @ p for q, _, _ in f for p in q + [q[1] + q[2] - q[0]]]
    x0, y0 = min(-p[0] for p in pts), min(-p[1] for p in pts)
    ossos = {b["name"]: b for b in g["bones"]}
    cubos = [c for n in ossos if n.startswith(("palpebra", "piscar")) for c in ossos[n].get("cubes", [])]
    cubos = cubos or next(ossos[n]["cubes"] for n in ("cabeca", "rosto", "volume") if ossos.get(n, {}).get("cubes"))[:1]
    meios = []
    for c in cubos:
        o, s = c["origin"], c["size"]
        meios.append(V @ np.array([-(o[0] + s[0] / 2), o[1] + s[1] / 2, o[2] + s[2] / 2]))
    p = min(meios, key=lambda q: q[2])                                            # o que está mais perto de quem olha
    return np.array([(-p[0] - x0) * 4 + 6, (-p[1] - y0) * 4 + 6])


def fazer(especie):
    yaw, n = VISTA[especie]
    l = simplificar(contorno(sombra(especie, yaw)), n)
    o = olho(especie, yaw)
    tudo = np.array(l + [o])
    meio, k = (tudo.min(0) + tudo.max(0)) / 2, (tudo.max(0) - tudo.min(0)).max() / 2
    pontos = [((p - meio) / k * (1, -1)).round(3).tolist() for p in l]
    return {"estrelas": pontos, "olho": ((o - meio) / k * (1, -1)).round(3).tolist()}, folha(especie, yaw, meio, k)


def estrela(lado=16):
    """Uma estrela: um ponto de luz redondo. A coluna do meio dela, esticada, é o fio que liga duas."""
    y, x = (np.mgrid[0:lado, 0:lado] + .5) / lado * 2 - 1
    r = np.hypot(x, y)
    im = np.full((lado, lado, 4), 255, np.uint8)
    im[..., 3] = (np.clip(1 - r, 0, 1) ** 1.6 * 255 + np.clip(1 - r / .42, 0, 1) * 160).clip(0, 255).astype(np.uint8)
    return Image.fromarray(im)


def ver(tudo, saida):
    lado, col = 230, 8
    im = Image.new("RGB", (lado * col, (lado + 14) * -(-len(tudo) // col)), (16, 12, 28))
    d = ImageDraw.Draw(im)
    for i, (e, (c, luz)) in enumerate(tudo.items()):
        x0, y0 = i % col * lado, i // col * (lado + 14)
        g = luz.resize((round(lado * .84),) * 2, Image.NEAREST)
        a = g.getchannel("A").point(lambda v: v * 3 // 10)
        im.paste(Image.new("RGB", g.size, (150, 130, 230)), (round(x0 + lado * .08), round(y0 + lado * .08)), a)
        em = lambda p: (x0 + lado / 2 + p[0] * lado * .42, y0 + lado / 2 - p[1] * lado * .42)
        l = [em(p) for p in c["estrelas"]]
        d.line(l + l[:1], fill=(96, 84, 150), width=1)
        for p in l:
            d.ellipse([p[0] - 2, p[1] - 2, p[0] + 2, p[1] + 2], fill=(236, 230, 255))
        p = em(c["olho"])
        d.ellipse([p[0] - 4, p[1] - 4, p[0] + 4, p[1] + 4], fill=(255, 220, 130))
        d.text((x0 + 6, y0 + lado), f"{i + 1} {e} {len(l)}", fill=(200, 200, 210))
    im.save(saida)
    print(saida, im.size)


if __name__ == "__main__":
    tudo = {e: fazer(e) for e in ORDEM}
    if "--ver" in sys.argv:
        ver(tudo, sys.argv[sys.argv.index("--ver") + 1])
    else:
        corpo = ",\n".join('    "%s": %s' % (e, json.dumps(c)) for e, (c, _) in tudo.items())
        pasta = RAIZ / "assets/galetocraft/textures/ceu"
        pasta.mkdir(parents=True, exist_ok=True)
        for e, (_, luz) in tudo.items():
            luz.save(pasta / f"{e}.png", optimize=True)
        (RAIZ / "galetocraft_dados/constelacoes.json").write_text('{\n  "_leia": "Feito por ferramentas/constelacoes.py: as estrelas de cada galeto no céu do Fim, de -1 a 1.",\n  "especies": {\n%s\n  }\n}\n' % corpo, encoding="utf-8")
        estrela().save(pasta / "estrela.png", optimize=True)
        print("ok", len(tudo))
