"""Caderneta do galista (ideia 24): 20 metas curtas na tela Progressos do Minecraft, cada uma com um verso.

Escreve, a partir da lista METAS e dos desenhos abaixo:
  data/galetocraft/advancement/caderneta/<id>.json      a meta (a tela, o aviso e a gravação são do Minecraft)
  assets/galetocraft/textures/item/caderneta/<id>.png   o ícone, 16x16
  assets/galetocraft/{items,models/item}/caderneta/     o que o Minecraft pede para mostrar o ícone sem criar item novo
Os textos ficam em ferramentas/idiomas/caderneta.json (titulo, verso e como). Quem marca a meta é meta/Caderneta.java.

A tela mostra, em cada fila, a próxima meta e a seguinte; o resto aparece conforme se avança.

Uso: python3 ferramentas/gerar_caderneta.py [folha.png]   (com folha.png, junta os ícones ampliados para olhar)
"""
import json
import sys
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1]
RECURSOS = RAIZ / "galetocraft/src/main/resources"
METAS_DIR = RECURSOS / "data/galetocraft/advancement/caderneta"
ATIVOS = RECURSOS / "assets/galetocraft"

# quatro filas, cada uma do mais simples ao mais difícil; a moldura diz o peso da conquista
FILAS = [
    ["inicial", "pena", "noturno", "bando", "mato"],
    ["rinha", "vantagem", "inedito", "embalo", "revanche"],
    ["colo", "poleiro", "apelido", "compadres", "escada"],
    ["galista", "pluma", "cadeira", "sete_plumas", "noite"],
]
MOLDURA = {"embalo": "goal", "revanche": "goal", "pluma": "goal", "escada": "goal", "sete_plumas": "challenge", "noite": "challenge"}

CORES = {
    "k": (46, 18, 22), "W": (246, 246, 242), "w": (204, 206, 220), "g": (148, 150, 168),
    "R": (214, 44, 42), "r": (142, 22, 32), "Y": (252, 208, 68), "y": (214, 146, 34), "O": (240, 124, 44),
    "B": (150, 98, 52), "b": (100, 62, 34), "T": (206, 160, 98), "t": (240, 214, 158),
    "G": (92, 184, 68), "d": (46, 120, 52), "U": (70, 146, 244), "u": (36, 82, 178), "C": (142, 222, 244),
    "P": (146, 88, 198), "p": (92, 48, 138), "n": (38, 44, 92), "N": (62, 74, 138),
}

DESENHOS = {
    "raiz": """
................
..kkkkkkkkkkk...
.kbBBBBBBBBBBk..
.kbBkkkkkkkBBtk.
.kbBkttttTkBBtk.
.kbBktkkttkBBtk.
.kbBkttttTkBBtk.
.kbBktkkkTkBBtk.
.kbBktttTTkBBtk.
.kbBkkkkkkkBBtk.
.kbBBBBRRBBBBtk.
.kbBBBRRrBBBBtk.
.kbBBBRrBBBBBtk.
.kbbbbbbbbbbbtk.
..kttttttttttk..
...kkkkkkkkkk...""",
    "inicial": """
................
.....kkkkk......
....kYYYYYk.....
...kYYYYYYYk....
...kYkYYYkYk....
...kYYYOYYYk....
...kYYOOOYYk....
..kkYYYYYYYkk...
.kWkYYkYYkYkWk..
.kWWkkWkkWkWWk..
.kWWWWWWWWWWwk..
.kWWWWWWWWWwwk..
..kWWWWWWWwwk...
..kwWWWWWwwwk...
...kkwwwwwkk....
.....kkkkk......""",
    "noturno": """
................
.....kkkkkk.....
...kknnnnnnkk...
..knnttNnnnNnk..
..knttNnnnWnnk..
.knttTnnnnnnnnk.
.knttTnnnnnnWnk.
.knttTTnnnnnnnk.
.knttttTnnnnTnk.
.knnttttTTTTTnk.
.knnnttttttTnnk.
..knnnntttTnnk..
..knWnnnnnnnnk..
...kknnnnnnkk...
.....kkkkkk.....
................""",
    "bando": """
................
.......kk.......
..kkk.kYYk.kkk..
.kRRRkkYYkkGGGk.
.kRrRkYYyYkGdGk.
.kRrRkYYyYkGdGk.
.kkRrkYYyYkdGkk.
kUUkRkYYyYkGkPPk
kUuUkkkYykkkPpPk
kUuUUk.kk.kPPpPk
.kUuUUkttkPPpPk.
..kUuUkttkPpPk..
...kkukttkpkk...
.....kkttkk.....
......kttk......
.......kk.......""",
    "mato": """
................
................
.....kkkk.......
....kGGGGkkk....
..kkGGGGGGGGk...
.kGGGdGGGGGGGk..
.kGGGGGGGdGGGk..
kGGkkkGGkkkGGGk.
kGGkYkGGkYkGGGk.
kGdkkkGGkkkGdGk.
kGGGGGOOGGGGGGk.
kdGGGdOOGGdGGdk.
.kddGGGdGGGddk..
..kkddddddddk...
....kkkkkkkk....
................""",
    "vantagem": """
................
...k........k...
..kUk......kOk..
..kUk......kOOk.
.kUUUk....kOOk..
.kUUUk...kOOOk..
kUCUUUk..kOYOOk.
kUCUUUk.kOOYYOOk
kUCUUUk.kOYYYYOk
kUUUUuk.kOYttYOk
kuUUUuk.kOYttYOk
.kuuuk..kOOYYOOk
..kkk....kOOOOk.
..........kkkk..
................
................""",
    "inedito": """
................
..kkkkkkkkkkkk..
.kWWWWWWWWWWWWk.
kWWWWWRRRRWWWWWk
kWWWWWRRRrWWWWWk
kWWWWWRRRrWWWWWk
kWWWWWRRRrWWWWWk
kWWWWWWRrWWWWWwk
kWWWWWWWWWWWWWwk
kWWWWWWRRWWWWwwk
kWWWWWWRrWWWwwwk
.kwwwwwwwwwwwwk.
..kkkkwwkkkkkk..
.....kwk........
.....kk.........
................""",
    "embalo": """
.............kk.
............kttk
..kkkkkkkk..kTtk
.kttttttttkkbkk.
kttttttttttkbk..
kttWttttttTkk...
kTttttttttTk....
kkTTTTTTTTkk....
kYkkkkkkkkYk....
kRYRRYYRRYRk....
kRRYYRRYYRRk....
kRYRRYYRRYRk....
kYRRRRRRRRYk....
.kyyyyyyyyk.....
..kkkkkkkk......
................""",
    "revanche": """
..kkkk..........
.kPPPPkkkk......
.kPpPPPPPPk.....
..kkPPpPPPPk....
...kPPPPppPPk...
..kkkBBBBPPPk...
..kBBBBBBBkPk...
.kBBkWBBBBBkk...
kYYBkkBBBBBbk...
kyYYBBBBBBBbk...
.kkkRBBBBBBbk...
..kRRkBBBBBbbk..
..kRrkTBTBTbbk..
...kkTTTBTTBbbk.
....kTTTTTTTbbk.
....kkkkkkkkkkk.""",
    "colo": """
................
...kkk....kkk...
..kRRRk..kRRRk..
.kRWWRRkkRRRRRk.
.kRWRRRRRRRRRRk.
.kRRRRRRRRRRRrk.
.kRRRRRRRRRRRrk.
..kRRRRRRRRRrk..
...kRRRRRRRrk...
....kRRRRRrk....
.....kRRRrk.....
..kk..kRrk..kk..
.kttk..kk..kttk.
.ktttkkkkkktttk.
..kkttttttttkk..
....kkkkkkkk....""",
    "poleiro": """
.....kk.........
....kRRkk.......
...kWWWRk.......
..kYkWWWk..kk...
...kWWWWkkkWwk..
...kRWWWWWWWwk..
....kWWWWWWwk...
.....kkOkOkk....
kkkkkkkOkOkkkkk.
kTTTTTTTTTTTTTk.
kkkkkkbBBkkkkkk.
.....kbBBk......
..kkkkbBBkkkkkk.
..kTTTTTTTTTTTk.
..kkkkbBBkkkkkk.
.....kkkkk......""",
    "apelido": """
................
.kk.............
kttk............
.kttkkkkkkkkkkk.
..kkttttttttttTk
..kttttttYttttTk
.ktkktttYYYtttTk
.kt..ktYYYYYttTk
.kt..kttYYYtttTk
.ktkkttYYtYYttTk
..ktttttttttttTk
..kttttttttttTTk
...kTTTTTTTTTTTk
....kkkkkkkkkkk.
................
................""",
    "compadres": """
...........kkk..
.........kkYYYk.
........kYYyYYyk
.......kYyYYyYYk
.......kYYyYYyYk
......kYyYYyYYk.
..kkk.kYYyYYyYk.
.kGGGkYyYYyYYk..
.kGdGGkYyYYyk...
..kGdGGkYYkkkk..
...kGdGGkkGGGGk.
....kGGdGGGddGk.
...kkkGGGddGGk..
..kGGkkkkkkkk...
.kGdk...........
..kk............""",
    "escada": """
..kkk......kkk..
..kBk......kBk..
..kBkkkkkkkkBk..
..kBTTTTTTTTBk..
..kBkkkkkkkkBk..
..kBk......kBk..
..kBkkkkkkkkBk..
..kBTTTTTTTTBk..
..kBkkkkkkkkBk..
..kBk......kBk..
..kBkkkkkkkkBk..
..kBTTTTTTTTBk..
..kBkkkkkkkkBk..
..kBk......kBk..
..kBk......kBk..
..kkk......kkk..""",
    "galista": """
................
....kkkkkkkk....
.kkkBBBBBBBBkkk.
kBBBBBBYYBBBBBBk
kBTBBBBYYBBBBTBk
kBBBYYYYYYYYBBBk
.kBBBYYYYYYBBBk.
.kBBBYYBBYYBBBk.
..kBBYBBBBYBBk..
...kkkkkkkkkk...
...kBBBBBBBBk...
...kbbbbbbbbk...
....kkkkkkkk....
....k......k....
.....k....k.....
......kkkk......""",
    "pluma": """
...........kkk..
.........kkOOOk.
.......kkOOOYOk.
......kROOOYOOk.
.....kRROOYOOk..
....kRRROYOOOk..
...kRRRRYOOOk...
...kRRRYROOk....
..kRRRYRRRk.....
..kRRYRRRk......
..kRYRRkk.......
.kkYRkk.........
.ktkk...........
ktk.............
ktk.............
.k..............""",
    "cadeira": """
..kkkkkkkkkk....
.kwwwwwwwwwwk...
.kwUYRUYRUYwk...
.kwUYRUYRUYwk...
.kwUYRUYRUYwk...
.kwUYRUYRUYwk...
.kwUYRUYRUYwk...
.kwwwwwwwwwwkk..
.kwkUYRUYRUYwwk.
.kwkkUYRUYRUYwwk
.kwkkkwwwwwwwwwk
.kwk.kkwkkkkkkwk
.kwk..kwk....kwk
.kkk..kwk....kwk
......kwk....kwk
......kkk....kkk""",
    "sete_plumas": """
.kkkkkkkkkkkkkk.
kTTTTTTTTTTTTTTk
.kkkkkkkkkkkkkk.
..kGGGGGGGGGGk..
..kGRGGYYGGUGk..
..kGRGGYYGGUGk..
..kGRGGYYGGUGk..
..kGGGGGGGGGGk..
..kGGOGGGGCGGk..
..kGGOGGGGCGGk..
..kGPGGWWGGBGk..
..kGPGGWWGGBGk..
..kdGGGkkGGGdk..
..kdGGk..kGGdk..
..kdGk....kGdk..
..kkk......kkk..""",
    "noite": """
...kkkkkkkkkkk..
..kttttttttttTk.
..ktttttkktttTk.
..kttttkkkkttTk.
..ktttkktkkttTk.
..kttkkkkkttkTk.
..ktttttkkktkTk.
..kttttkkkkkkTk.
..ktkkkkkkkktTk.
..kttkkkkkktTTk.
..ktttktktttTTk.
..kttkktkktTTTk.
..kttttttttTTTk.
..kRRRRRRRRRRrk.
..krrrrrrrrrrrk.
...kkkkkkkkkkk..""",
}
# a Pena já é um item do jogo, e as garras já são o desenho da Rinha
ITEM_PRONTO = {"pena": "galetocraft:pena_captura"}
SPRITE_PRONTO = {"rinha": ATIVOS / "textures/gui/sprites/rinha/garras.png"}


def desenhar(ident):
    if ident in SPRITE_PRONTO:
        return Image.open(SPRITE_PRONTO[ident]).convert("RGBA")
    linhas = DESENHOS[ident].strip("\n").split("\n")
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), (ident, len(linhas), [len(l) for l in linhas])
    im = Image.new("RGBA", (16, 16))
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), CORES[c] + (255,))
    return im


def texto(ident):
    base = f"galetocraft.caderneta.{ident}."
    return {"translate": base + "titulo"}, {"text": "", "extra": [
        {"translate": base + "verso", "color": "gold", "italic": True}, "\n", {"translate": base + "como", "color": "white"}]}


def escrever(caminho, dados):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(json.dumps(dados, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def meta(ident, pai):
    titulo, descricao = texto(ident)
    icone = {"id": ITEM_PRONTO[ident]} if ident in ITEM_PRONTO else {
        "id": "minecraft:paper", "components": {"minecraft:item_model": f"galetocraft:caderneta/{ident}"}}
    mostrar = {"icon": icone, "title": titulo, "description": descricao, "frame": MOLDURA.get(ident, "task"),
               "announce_to_chat": MOLDURA.get(ident) == "challenge"}
    if pai is None:
        mostrar["background"] = "minecraft:block/packed_mud"
        return {"display": mostrar, "criteria": {"entrou": {"trigger": "minecraft:tick"}}}
    return {"parent": f"galetocraft:caderneta/{pai}", "display": mostrar, "criteria": {"feito": {"trigger": "minecraft:impossible"}}}


def main():
    for f in FILAS:
        assert len(f) == 5
    pais = {"raiz": None}
    for fila in FILAS:
        for anterior, ident in zip(["raiz"] + fila, fila):
            pais[ident] = anterior
    for ident, pai in pais.items():
        escrever(METAS_DIR / f"{ident}.json", meta(ident, pai))
        if ident in ITEM_PRONTO:
            continue
        png = ATIVOS / f"textures/item/caderneta/{ident}.png"
        png.parent.mkdir(parents=True, exist_ok=True)
        desenhar(ident).save(png)
        escrever(ATIVOS / f"models/item/caderneta/{ident}.json",
                 {"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/caderneta/{ident}"}})
        escrever(ATIVOS / f"items/caderneta/{ident}.json",
                 {"model": {"type": "minecraft:model", "model": f"galetocraft:item/caderneta/{ident}"}})
    print(f"{len(pais) - 1} metas e a capa")
    if len(sys.argv) > 1:
        ids = [i for i in pais if i not in ITEM_PRONTO]
        folha = Image.new("RGBA", (7 * 140, (len(ids) + 6) // 7 * 140), (139, 118, 92, 255))
        for n, i in enumerate(ids):
            im = desenhar(i).resize((128, 128), 0)
            folha.paste(im, (n % 7 * 140 + 6, n // 7 * 140 + 6), im)
        folha.save(sys.argv[1])


if __name__ == "__main__":
    main()
