"""O livro da Noite dos sete (cartão 23): o ícone do cordel, um folheto de papel com a capa em xilogravura.

A capa é um galo cantando para a lua, talhado em preto, numa folha creme com a barra de cor em cima e embaixo (como os
folhetos de feira), presa por um barbante. Cada letra do desenho é um pixel; mude aqui e rode de novo.

Saída: assets/galetocraft/{textures/item/cordel.png, models/item/cordel.json, items/cordel.json}
Uso: python3 ferramentas/gerar_cordel.py
"""
import json
from pathlib import Path

from PIL import Image

PASTA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
CORES = {
    ".": (0, 0, 0, 0),
    "b": (74, 44, 22, 255),      # a beira do papel
    "s": (201, 164, 104, 255),   # papel na sombra
    "c": (240, 217, 164, 255),   # papel
    "C": (252, 237, 196, 255),   # papel na luz
    "v": (178, 48, 34, 255),     # a barra vermelha
    "V": (214, 78, 48, 255),
    "d": (112, 28, 24, 255),
    "p": (38, 24, 18, 255),      # a tinta preta
    "o": (246, 190, 66, 255),    # a lua
    "O": (255, 224, 128, 255),
    "f": (222, 190, 130, 255),   # as folhas de dentro
    "g": (150, 112, 64, 255),
}
DESENHO = """
................
..bbbbbbbbbbb...
..bVVVVVVVVvbb..
..bvCvvCvvCdbfb.
..bCvvCCCCCcbgb.
..bCppCCCOocbfb.
..bpppCCOOocbgb.
..bCpppCCoocbfb.
..bCpppCCCpcbgb.
..bCCppppppcbfb.
..bCCpppppccbgb.
..bCcCpppccsbfb.
..bccCpcpccsbgb.
..bvvvvvvvvdbfb.
..bddddddddbbb..
..bbbbbbbbbb....
""".split()

if __name__ == "__main__":
    im = Image.new("RGBA", (16, 16))
    for y, linha in enumerate(DESENHO):
        for x, c in enumerate(linha):
            im.putpixel((x, y), CORES[c])
    im.save(PASTA / "textures/item/cordel.png")
    (PASTA / "models/item/cordel.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "galetocraft:item/cordel"}}, indent="\t") + "\n")
    (PASTA / "items/cordel.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": "galetocraft:item/cordel"}}, indent="\t") + "\n")
    print("cordel")
