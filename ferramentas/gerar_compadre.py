"""O que o compadre mostra na primeira página do Galetário ("E agora, compadre?").

Saída, em galetocraft/src/main/resources/assets/galetocraft/textures/gui:
  plumas/em_pe_<mestre>.png (28×62): a pluma de cada Mestre sozinha, em pé, na mesma tinta das do leque;
  plumas/leque.png (90×47): as nove abertas;
  sprites/galetario/carimbo_<lutar|passear|cuidar>.png (20×20): brancos, para a tela dar a cor da tinta.
Uso: python3 ferramentas/gerar_compadre.py [--ver FOLHA.png]
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

import gerar_plumas as P

GUI = P.RAIZ / "textures/gui"

# cada um cabe na roda do carimbo: # = tinta
CARIMBOS = {
    # a cabeça de um galo de perfil: a crista cheia, o resto só no traço
    "lutar": ["...##.##.##...",
              "...########...",
              "..##########..",
              "..#.......#...",
              ".#.........#..",
              ".#.....##..##.",
              ".#.....##..###",
              ".#.........##.",
              ".#........##..",
              ".#.......###..",
              "#........##...",
              "#.........#..."],
    # as pegadas dele, uma depois da outra
    "passear": [".....#..#..#",
                ".....##.#.##",
                "......#####.",
                ".......###..",
                "........#...",
                "........##..",
                "#..#..#.....",
                "##.#.##.....",
                ".#####......",
                "..###.......",
                "...#........",
                "...##......."],
    "cuidar": ["..###..###..",
               ".##########.",
               "############",
               "############",
               "############",
               ".##########.",
               "..########..",
               "...######...",
               "....####....",
               ".....##....."],
}


def carimbo(nome):
    """Uma roda de borracha com o desenho no meio; a tinta falha um pouco na beira, sempre nos mesmos pontos."""
    n, sorte = 20, random.Random(nome)
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            d = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2)
            if 8.6 <= d <= 9.9 and sorte.random() > 0.07:
                im.putpixel((x, y), (255, 255, 255, 255))
    desenho = CARIMBOS[nome]
    x0, y0 = (n - len(desenho[0])) // 2, (n - len(desenho) + 1) // 2
    for y, linha in enumerate(desenho):
        for x, c in enumerate(linha):
            if c == "#":
                im.putpixel((x0 + x, y0 + y), (255, 255, 255, 255))
    return im


def plumas():
    um = P.Leque(28, 62, (14, 61.5), 60, 10.6, P.PASSO, 0.7, ((-1, 0.36, 0.45), (1, 0.52, 0.55)))
    todas = P.Leque(90, 47, (45, 46.5), 45, 5.9, P.PASSO, 0.75, ((-1, 0.36, 0.45), (1, 0.52, 0.55)))
    leque = Image.new("RGBA", (90, 47), (0, 0, 0, 0))
    saem = {}
    for i, m in enumerate(P.ORDEM):
        saem[f"em_pe_{m}"] = um.pintar(P.MEIO, m)
        leque.alpha_composite(todas.pintar(i, m))
    return saem | {"leque": leque}


def main():
    saem = {GUI / f"plumas/{k}.png": im for k, im in plumas().items()} | {GUI / f"sprites/galetario/carimbo_{k}.png": carimbo(k) for k in CARIMBOS}
    if "--ver" in sys.argv:
        folha, x = Image.new("RGBA", (sum(im.width + 6 for im in saem.values()) + 6, 74), (0xE8, 0xD3, 0xA2, 255)), 6
        for caminho, im in saem.items():
            if "carimbo" in caminho.name:
                tinta = Image.new("RGBA", im.size, (0x8A, 0x14, 0x14, 255))
                folha.paste(tinta, (x, 68 - im.height), im)
            else:
                folha.alpha_composite(im, (x, 68 - im.height))
            x += im.width + 6
        folha.resize((folha.width * 4, folha.height * 4), Image.NEAREST).save(sys.argv[sys.argv.index("--ver") + 1])
        return
    for caminho, im in saem.items():
        im.save(caminho)


if __name__ == "__main__":
    main()
