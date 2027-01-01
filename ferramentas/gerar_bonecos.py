"""Os bonecos de barro dos nove Mestres, para enfeitar a casa: o modelo de cada um (gente/mestre), pequeno, cabeçudo e com uma pose só dele.

Lê o corpo e a pintura prontos (gente_mestres.py) e escreve models/block/boneco/<mestre>.json e textures/block/boneco/<mestre>.png,
de frente para o norte, em pé num prato de barro, mais o blockstate, o item e a queda de cada um. Mudou um Mestre? Rode de novo.

Uso: python3 ferramentas/gerar_bonecos.py [--ver FOLHA.png]
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import render_geo
from gente import RECURSOS
from moveis import CANTOS, faces_do_bloco

# o corpo de 32 pontos fica com ESCALA * 32; a cabeça cresce mais um tanto, como em boneco de feira
ESCALA, CABECA, PRATO, BARRO = 0.36, 1.34, 1.0, (176, 96, 60)

# {osso: giro em graus, como numa animação}: x para a frente (negativo levanta), z abre o braço
POSES = {
    "braseiro": {"right_arm": (0, 0, 12), "left_arm": (-34, 0, -34), "head": (0, 10, 0)},
    "mare": {"right_arm": (-62, -20, 0), "left_arm": (-62, 20, 0), "head": (6, 0, 0)},
    "verdejar": {"right_arm": (-88, 10, 0), "left_arm": (0, 0, -16), "head": (0, -12, 4)},
    "cascalho": {"right_arm": (-10, 0, 20), "left_arm": (-10, 0, -20), "head": (0, -8, 0)},
    "ventania": {"right_arm": (0, 0, 74), "left_arm": (0, 0, -74), "head": (-8, 0, 0)},
    "faisca": {"right_arm": (-20, 0, 148), "left_arm": (-20, 0, -30), "head": (-6, -10, 0)},
    "granizo": {"right_arm": (-70, -12, 10), "left_arm": (-20, 0, -30), "head": (0, -10, 0)},
    "penumbra": {"right_arm": (-74, 24, 30), "left_arm": (-58, 10, -26), "head": (4, 12, 0)},
    "terreiro": {"right_arm": (-46, 0, 8), "left_arm": (0, 0, -10), "head": (4, 8, 0)},
}


def euler(R):
    """Os graus x, y, z de R = Rz·Ry·Rx, a ordem do jogo."""
    y = math.asin(max(-1, min(1, -R[2, 0])))
    if abs(math.cos(y)) > 1e-6:
        x, z = math.atan2(R[2, 1], R[2, 2]), math.atan2(R[1, 0], R[0, 0])
    else:
        x, z = math.atan2(-R[1, 2], R[1, 1]), 0.0
    g = [math.degrees(v) for v in (x, y, z)]
    assert np.allclose(render_geo.rot(*g), R, atol=1e-6)
    return g


def pecas(geo, pose):
    """Cada caixa com o meio, o tamanho e o giro que ela tem no boneco: (meio, tamanho, giro 3×3, recortes da folha)."""
    g = geo["minecraft:geometry"][0]
    filhos = {}
    for o in g["bones"]:
        filhos.setdefault(o.get("parent"), []).append(o)
    prontas = []

    def andar(o, R, t, k):
        p, r = np.array(o.get("pivot", (0, 0, 0)), float) * (-1, 1, 1), np.array(o.get("rotation", (0, 0, 0)), float) + pose.get(o["name"], (0, 0, 0))
        giro, cresce = render_geo.rot(-r[0], -r[1], r[2]), CABECA if o["name"] == "head" else 1
        # x -> k R x + t, primeiro em volta do eixo do osso
        t = k * R @ (p - cresce * giro @ p) + t
        R, k = R @ giro, k * cresce
        for c in o.get("cubes", ()):
            de, tam, i = np.array(c["origin"], float), np.array(c["size"], float), c.get("inflate", 0)
            meio, Rc = (de + tam / 2) * (-1, 1, 1), np.eye(3)
            if any(c.get("rotation", ())):
                a, b, z = c["rotation"]
                Rc, q = render_geo.rot(-a, -b, z), np.array(c["pivot"], float) * (-1, 1, 1)
                meio = Rc @ (meio - q) + q
            prontas.append((k * R @ meio + t, k * (tam + 2 * i), R @ Rc, render_geo.uv_caixa(*c["uv"], c["size"], c.get("mirror", False))))
        for f in filhos.get(o["name"], ()):
            andar(f, R, t, k)

    for raiz in filhos[None]:
        andar(raiz, np.eye(3), np.zeros(3), 1.0)
    return prontas


def modelo(mestre, geo, img):
    lado, px = img.width, img.load()
    num = lambda v: round(float(v), 3) + 0.0
    elementos = [{"from": [2.5, 0, 2.5], "to": [13.5, PRATO, 13.5], "faces": {f: {"uv": [2.5, 2.5, 13.5, 13.5] if f in ("up", "down") else [2, 6, 13, 7], "texture": "#barro"}
                                                                            for f in ("up", "down", "north", "south", "east", "west")}},
                 {"from": [3.5, 0, 1.5], "to": [12.5, PRATO, 14.5], "faces": {f: {"uv": [3.5, 1.5, 12.5, 14.5] if f in ("up", "down") else [3, 6, 12, 7], "texture": "#barro"}
                                                                            for f in ("up", "down", "north", "south")}},
                 {"from": [1.5, 0, 3.5], "to": [14.5, PRATO, 12.5], "faces": {f: {"uv": [1.5, 3.5, 14.5, 12.5] if f in ("up", "down") else [3, 6, 12, 7], "texture": "#barro"}
                                                                            for f in ("up", "down", "east", "west")}}]
    for e, y in zip(elementos, (0, 0.02, 0.04)):  # três tábuas do prato na mesma altura piscariam
        e["to"][1] = num(PRATO - y)
    for meio, tam, R, folha in pecas(geo, POSES[mestre]):
        m, t = meio * ESCALA + (8, PRATO, 8), tam * ESCALA
        faces = {}
        for nome, (u1, v1, u2, v2) in folha.items():
            x0, x1, y0, y1 = int(min(u1, u2)), int(max(u1, u2)), int(min(v1, v2)), int(max(v1, v2))
            if x0 == x1 or y0 == y1 or not any(px[a, b][3] for a in range(x0, x1) for b in range(y0, y1)):
                continue
            p0, pu, pv = (np.array(render_geo.canto(nome, (0, 0, 0), (1, 1, 1), a, b), float) for a, b in ((0, 0), (1, 0), (0, 1)))
            uv = [(float(np.dot(np.array(q) - p0, pu - p0)), float(np.dot(np.array(q) - p0, pv - p0))) for q in CANTOS[nome]]
            faces[nome] = {"uv": [num(v * 16 / lado) for a, b in (uv[0], uv[2]) for v in (u1 + a * (u2 - u1), v1 + b * (v2 - v1))], "texture": "#boneco"}
        if not faces:
            continue
        e = {"from": [num(v) for v in m - t / 2], "to": [num(v) for v in m + t / 2], "faces": faces}
        g = euler(R)
        if any(abs(v) > 1e-3 for v in g):
            e["rotation"] = {"origin": [num(v) for v in m], "x": num(g[0]), "y": num(g[1]), "z": num(g[2])}
        elementos.append(e)
    return {"parent": "minecraft:block/block", "ambientocclusion": False, "gui_light": "front",
            "display": {"gui": {"rotation": [18, 205, 0], "translation": [0, -0.6, 0], "scale": [0.86, 0.86, 0.86]}, "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                        "fixed": {"rotation": [0, 180, 0], "scale": [0.9, 0.9, 0.9]},
                        "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
                        "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
                        "thirdperson_righthand": {"rotation": [0, 180, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
                        "thirdperson_lefthand": {"rotation": [0, 180, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]}},
            "textures": {"particle": "minecraft:block/terracotta", "barro": "minecraft:block/terracotta", "boneco": f"galetocraft:block/boneco/{mestre}"}, "elements": elementos}


def pintura(img):
    """Tinta sobre barro: um tom da terra por baixo de tudo e as cores em degraus, como de pincel."""
    a = np.asarray(img.convert("RGBA")).astype(float)
    cor = a[..., :3] * 0.88 + np.array(BARRO) * 0.12
    a[..., :3] = np.round(cor / 12) * 12
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def gravar(caminho, dados):
    caminho.write_text(json.dumps(dados, indent="\t") + "\n", encoding="utf-8")


def main():
    fotos = []
    for d in ("models/block/boneco", "textures/block/boneco"):
        (RECURSOS / d).mkdir(parents=True, exist_ok=True)
    for mestre in POSES:
        geo = json.loads((RECURSOS / f"gente/mestre/{mestre}.geo.json").read_text(encoding="utf-8"))
        img = pintura(Image.open(RECURSOS / f"textures/entity/mestre/{mestre}.png"))
        m = modelo(mestre, geo, img)
        for e in m["elements"]:
            assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), (mestre, e)
        (RECURSOS / f"models/block/boneco/{mestre}.json").write_text(json.dumps(m, separators=(",", ":")) + "\n", encoding="utf-8")
        img.save(RECURSOS / f"textures/block/boneco/{mestre}.png", optimize=True)
        bloco, qual = f"boneco_{mestre}", {"model": f"galetocraft:block/boneco/{mestre}"}
        gravar(RECURSOS / f"blockstates/{bloco}.json", {"variants": {f"facing={lado}": {**qual, **({"y": y} if y else {})} for lado, y in
                                                                     (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        gravar(RECURSOS / f"items/{bloco}.json", {"model": {"type": "minecraft:model", **qual}})
        gravar(RECURSOS.parents[1] / f"data/galetocraft/loot_table/blocks/{bloco}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"galetocraft:{bloco}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        corpo = {**m, "elements": m["elements"][3:]}
        fotos.append([render_geo.desenhar(faces_do_bloco(corpo, img.width), np.asarray(img).astype(np.float32), y, p, 18, (150, 176, 140)) for y, p in ((0, 0), (30, -16), (-30, -16), (180, -8))])
        print(mestre, len(m["elements"]), "peças, altura", round(max(e["to"][1] for e in m["elements"]), 1))
    if len(sys.argv) > 2 and sys.argv[1] == "--ver":
        L, A = max(i.width for l in fotos for i in l), max(i.height for l in fotos for i in l)
        f = Image.new("RGB", (L * 4 * 2, A * ((len(fotos) + 1) // 2)), (150, 176, 140))
        for n, l in enumerate(fotos):
            for k, i in enumerate(l):
                f.paste(i, ((n % 2 * 4 + k) * L + (L - i.width) // 2, n // 2 * A + A - i.height))
        f.save(sys.argv[2])


if __name__ == "__main__":
    main()
