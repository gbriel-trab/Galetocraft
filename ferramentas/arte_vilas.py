"""Os blocos pequenos das vilas: ladrilho do galo, capacho, placa com o nome, e o estado dos balcões (a arte deles vem de gerar_bancas.py).

Uso: python3 ferramentas/arte_vilas.py
"""
import json
import math
from pathlib import Path

from PIL import Image

from vilas.barracas import OFICIOS

ASSETS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
AZUL, CEU, BRANCO, CREME, OCRE, BARRO, NADA = (38, 82, 148), (96, 146, 196), (246, 243, 232), (232, 221, 193), (205, 146, 52), (186, 72, 48), (0, 0, 0, 0)
GALO = """
......RR..........
.....RRRR.........
.....BBBB.....BB..
....BBWBB....BBBB.
..YYBBBBB...BBCBBB
...YBBBB...BBCCBBB
....RBBBB..BCCBB.B
....RBBBBB.BBBB..B
.....BBBBBBBBB....
.....BBCCCBBB.....
.....BBCCCCBB.....
......BBCCBBB.....
......BBBBBB......
.......BBBB.......
........YY........
.......Y..Y.......
......YY.YY.......
"""
GALINHO = """
..R.......
.RR.......
.BB....BB.
YBB...BBBB
.BBB..BC.B
.BBBBCBB..
..BBCCBB..
..BBBBB...
...BBB....
....Y.....
...YY.....
"""
TINTA = {"R": BARRO, "B": AZUL, "W": BRANCO, "C": CEU, "Y": OCRE}


def carimbar(im, desenho, x0, y0):
    for y, linha in enumerate(desenho.strip("\n").split("\n")):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x0 + x, y0 + y), TINTA[c] + (255,))


def escurecer(cor, k):
    return tuple(max(0, min(255, round(v * k))) for v in cor)


def grao(x, y, s=0):
    """Um pouco de sujeira de forno: cada azulejo sai com um tom."""
    return 1 + (((x * 73856093 ^ y * 19349663 ^ s * 83492791) >> 5) % 7 - 3) * .012


def mosaico():
    """Quarenta e oito por quarenta e oito: aro de ocre, coroa de losangos, estrela de oito pontas e o galo no meio."""
    im = Image.new("RGBA", (48, 48), NADA)
    for y in range(48):
        for x in range(48):
            dx, dy = x - 23.5, y - 23.5
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if d > 23.6:
                continue
            if d > 22.2:
                c = escurecer(OCRE, .72)
            elif d > 20.6:
                c = OCRE
            elif d > 17.4:
                v = (a / (2 * math.pi) * 24) % 1
                c = CREME if abs(v - .5) * 2 + abs(d - 19) / 1.7 < .95 else AZUL
            elif d > 16.5:
                c = OCRE
            else:
                ponta = abs(((a + math.pi / 8) % (math.pi / 4)) - math.pi / 8) / (math.pi / 8)
                longa = abs(((a + math.pi / 4) % (math.pi / 2)) - math.pi / 4) / (math.pi / 4)
                if d < 11.6:
                    c = BRANCO if d < 10.7 else AZUL
                elif d < 16.4 - 4.8 * longa:
                    c = AZUL if (a % (math.pi / 2)) < math.pi / 4 else escurecer(AZUL, .8)
                elif d < 14.6 - 3 * ponta:
                    c = CEU
                else:
                    c = CREME
            im.putpixel((x, y), escurecer(c, grao(x, y)) + (255,))
    carimbar(im, GALO, 15, 15)
    return im


def azulejo():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            b = min(x, y, 15 - x, 15 - y)
            c = escurecer(CREME, .72) if b == 0 else AZUL if b == 1 else BRANCO
            if b == 1 and (x in (1, 14)) and (y in (1, 14)):
                c = OCRE
            im.putpixel((x, y), escurecer(c, grao(x, y, 3)) + (255,))
    carimbar(im, GALINHO, 3, 3)
    return im


def capacho():
    """Palha trançada com duas barras e um pé de galinha. A frente (quem chega) é a de cima da imagem."""
    im = Image.new("RGBA", (16, 16), NADA)
    palha, barra, escuro = (201, 162, 94), (156, 62, 44), (92, 62, 34)
    for y in range(10):
        for x in range(14):
            c = escurecer(palha, 1.05 if (x + y) % 2 else .92)
            if y in (1, 8):
                c = escurecer(barra, 1 if x % 2 else .88)
            if x in (0, 13):
                c = escurecer(palha, .7 if y % 2 else 1.1)
            im.putpixel((x, y), c + (255,))
    for x, y in ((4, 3), (7, 3), (10, 3), (5, 4), (7, 4), (9, 4), (6, 5), (7, 5), (8, 5), (7, 6)):
        im.putpixel((x, y), escuro + (255,))
    for y in range(12, 14):
        for x in range(16):
            im.putpixel((x, y), escurecer(palha, .62 if x % 2 else .74) + (255,))
    return im


def tabua():
    """A placa: moldura escura, miolo de tábua clara onde vai o nome, e os elos da corrente embaixo."""
    im = Image.new("RGBA", (64, 32), NADA)
    escura, clara = (92, 60, 34), (214, 178, 118)
    for y in range(14):
        for x in range(46):
            b = min(x, y, 45 - x, 13 - y)
            if b < 2:
                c = escurecer(escura, 1.18 if b == 1 and (y < 2 or x < 2) else .92 if (x + 2 * y) % 5 else 1.02)
            else:
                c = escurecer(clara, (.95 if y in (6, 7) else 1.03) * (1 + ((x * 7 + (y // 4) * 13) % 9 - 4) * .008))
                if y == 6:
                    c = escurecer(clara, .86)
            im.putpixel((x, y), c + (255,))
    for x, y in ((3, 3), (42, 3), (3, 10), (42, 10)):
        im.putpixel((x, y), (60, 60, 66, 255))
    for y in range(4):                                                          # corrente
        for x in range(3):
            if (x == 1) != (y % 2 == 0):
                im.putpixel((48 + x, y), (58, 62, 72, 255))
    for y in range(16, 19):
        for x in range(46):
            im.putpixel((x, y), escurecer(escura, .8 if x % 3 else .9) + (255,))
    return im


def escrever(cam, d):
    f = ASSETS / cam
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(json.dumps(d, indent="\t") + "\n", encoding="utf-8")


def faces(uv, textura, menos=()):
    return {l: dict(uv=u, texture=textura) for l, u in uv.items() if l not in menos}


def modelos():
    chao = dict(up=[0, 0, 16, 16], down=[0, 0, 16, 16], north=[0, 0, 16, 1], south=[0, 0, 16, 1], east=[0, 0, 16, 1], west=[0, 0, 16, 1])
    lados = dict(north=[0, 0, 16, 16], south=[0, 0, 16, 16], east=[0, 0, 16, 16], west=[0, 0, 16, 16], down=[0, 0, 16, 16])
    cubo = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {l: dict(uv=u, texture="#lado", cullface=l) for l, u in lados.items()}}
    pequeno = dict(cubo, faces=dict(cubo["faces"], up=dict(uv=[0, 0, 16, 16], texture="#galo", cullface="up")))
    escrever("models/block/ladrilho.json", {"parent": "block/block", "textures": {"particle": "minecraft:block/polished_andesite", "lado": "minecraft:block/polished_andesite",
             "galo": "galetocraft:block/vila/ladrilho"}, "elements": [pequeno]})
    grande = dict(cubo, faces=dict(cubo["faces"], up=dict(uv=[0, 0, 16, 16], texture="#lado", cullface="up")))
    escrever("models/block/ladrilho_grande.json", {"parent": "block/block", "ambientocclusion": False, "textures": {"particle": "minecraft:block/polished_andesite",
             "lado": "minecraft:block/polished_andesite", "galo": "galetocraft:block/vila/ladrilho_grande"},
             "elements": [grande, {"from": [-16, 16, -16], "to": [32, 16.25, 32], "shade": False, "faces": {"up": dict(uv=[0, 0, 16, 16], texture="#galo")}}]})
    escrever("models/block/capacho.json", {"parent": "block/block", "textures": {"particle": "galetocraft:block/vila/capacho", "capacho": "galetocraft:block/vila/capacho"},
             "elements": [{"from": [1, 0, 3], "to": [15, 1, 13], "faces": dict(
                 up=dict(uv=[0, 0, 14, 10], texture="#capacho"), down=dict(uv=[0, 0, 14, 10], texture="#capacho", cullface="down"),
                 north=dict(uv=[0, 12, 14, 13], texture="#capacho"), south=dict(uv=[0, 12, 14, 13], texture="#capacho"),
                 east=dict(uv=[0, 12, 10, 13], texture="#capacho"), west=dict(uv=[0, 12, 10, 13], texture="#capacho"))}]})
    u = lambda *v: [v[0] / 4, v[1] / 2, v[2] / 4, v[3] / 2]                     # a folha tem 64 por 32
    corrente = lambda x: {"from": [x, 13.5, 8], "to": [x + 3, 17.5, 8], "shade": False, "faces": {l: dict(uv=u(48, 0, 51, 4), texture="#placa") for l in ("north", "south")}}
    escrever("models/block/placa_da_vila.json", {"parent": "block/block", "ambientocclusion": False, "textures": {"particle": "minecraft:block/spruce_planks", "placa": "galetocraft:block/vila/placa"},
             "elements": [{"from": [-15, 0, 7], "to": [31, 14, 9], "faces": dict(
                 north=dict(uv=u(0, 0, 46, 14), texture="#placa"), south=dict(uv=u(0, 0, 46, 14), texture="#placa"),
                 up=dict(uv=u(0, 16, 46, 18), texture="#placa"), down=dict(uv=u(0, 16, 46, 18), texture="#placa"),
                 east=dict(uv=u(0, 16, 2, 19), texture="#placa"), west=dict(uv=u(0, 16, 2, 19), texture="#placa"))},
                 corrente(-9), corrente(22)]})


def virado(modelo, lado):
    y = 90 * ("north", "east", "south", "west").index(lado)
    return dict(model="galetocraft:block/" + modelo, **({"y": y} if y else {}))


def estados():
    lados = ("north", "east", "south", "west")
    for nome in ("capacho", "placa_da_vila"):
        escrever("blockstates/%s.json" % nome, {"variants": {"facing=" + l: virado(nome, l) for l in lados}})
    escrever("blockstates/ladrilho.json", {"variants": {"facing=%s,grande=%s" % (l, str(g).lower()): virado("ladrilho_grande" if g else "ladrilho", l) for g in (False, True) for l in lados}})
    escrever("blockstates/banca.json", {"variants": {"aberta=%s,facing=%s,oficio=%s" % (str(a).lower(), l, o): virado("banca/" + o + ("" if a else "_fechada"), l)
             for o in OFICIOS + ("benzedeira", "mascate", "regatao") for a in (True, False) for l in lados}})
    for item, modelo in (("capacho", "capacho"), ("ladrilho", "ladrilho"), ("placa_da_vila", "placa_da_vila"), ("banca", "banca/bodega")):
        escrever("items/%s.json" % item, {"model": {"type": "minecraft:model", "model": "galetocraft:block/" + modelo}})


if __name__ == "__main__":
    pasta = ASSETS / "textures/block/vila"
    pasta.mkdir(parents=True, exist_ok=True)
    for nome, im in dict(ladrilho=azulejo(), ladrilho_grande=mosaico(), capacho=capacho(), placa=tabua()).items():
        im.save(pasta / (nome + ".png"), optimize=True)
    modelos()
    estados()
