"""Desenha a peninha dourada das telas (12 × 12): o sinal ao lado do nome de quem solta penas ao andar.

A pena que voa no mundo é um modelo 3D (ferramentas/efeitos_modelos.py, "pena"). Saída: textures/gui/sprites/bando/pena_dourada.png.

Uso: python3 ferramentas/gerar_pena_dourada.py
"""
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
CORES = {
    "#": (70, 38, 8, 255),      # contorno do sinal das telas
    ".": (0, 0, 0, 0),
    "E": (138, 84, 18, 255),    # contorno, na sombra
    "O": (206, 140, 30, 255),   # ouro velho
    "Y": (247, 196, 58, 255),   # ouro
    "L": (255, 236, 150, 255),  # luz
    "H": (255, 250, 220, 255),  # brilho
    "C": (236, 210, 160, 255),  # cálamo (o cabinho)
}
SINAL = ["........YY",
         "......YYLO",
         "....YYLEYO",
         "...YLLEYO.",
         "..YLHEYO..",
         "..YLEYO.O.",
         "..YEYOOO..",
         "..EY.OO...",
         ".C........",
         "C........."]


def contornar(im):
    """O mesmo desenho com um ponto de contorno escuro em volta."""
    dentro = Image.new("RGBA", (im.width + 2, im.height + 2))
    dentro.paste(im, (1, 1))
    fora = dentro.copy()
    for y in range(fora.height):
        for x in range(fora.width):
            vizinhos = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if not dentro.getpixel((x, y))[3] and any(
                    0 <= a < fora.width and 0 <= b < fora.height and dentro.getpixel((a, b))[3] for a, b in vizinhos):
                fora.putpixel((x, y), CORES["#"])
    return fora


def desenhar(linhas):
    largura = len(linhas[0])
    im = Image.new("RGBA", (largura, len(linhas)))
    for y, linha in enumerate(linhas):
        assert len(linha) == largura, linha
        for x, c in enumerate(linha):
            im.putpixel((x, y), CORES[c])
    return im


def main():
    contornar(desenhar(SINAL)).save(RAIZ / "textures/gui/sprites/bando/pena_dourada.png", optimize=True)


if __name__ == "__main__":
    main()
