"""Desenha a pena dourada que voa (partícula galetocraft:pena_dourada), em pixel art 8 × 8, 3 desenhos.

Usada no canto raro e onde mais o jogo soltar a mesma pena (br.galetocraft.mundo.PenaDourada).
Saída: assets/galetocraft/textures/particle/pena_dourada_{0,1,2}.png e assets/galetocraft/particles/pena_dourada.json;
textures/gui/sprites/bando/pena_dourada.png (12 × 12): a peninha ao lado do nome, na ficha de quem solta penas ao andar.

Uso: python3 ferramentas/gerar_pena_dourada.py [--previa arquivo.png]   (a prévia é a folha ampliada, para conferir)
"""
import json
import sys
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
PENAS = [
    # aberta, virada para cima e para a direita
    [".....OYL",
     "....YYLY",
     "...YYLYO",
     "..YYLYOE",
     "..YLY.E.",
     ".OLYOE..",
     ".CEE....",
     "C......."],
    # curva, como quem leva vento
    ["...YYYO.",
     "..YLLYYE",
     ".YLYYO.E",
     ".LYYOE..",
     "YLYO....",
     "LYOE....",
     "CE......",
     "C......."],
    # de lado, fininha
    ["........",
     "....YYYO",
     "..YYLLLY",
     ".YLLYYOE",
     "YLYYO.E.",
     "CEEE....",
     "C.......",
     "........"],
]
# o sinal das telas: maior, com o fio do meio e uma falha na barba; o contorno (contornar) faz ler no pergaminho e na madeira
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
    ims = [desenhar(p) for p in PENAS]
    (RAIZ / "textures/particle").mkdir(parents=True, exist_ok=True)
    (RAIZ / "particles").mkdir(parents=True, exist_ok=True)
    for i, im in enumerate(ims):
        im.save(RAIZ / f"textures/particle/pena_dourada_{i}.png", optimize=True)
    contornar(desenhar(SINAL)).save(RAIZ / "textures/gui/sprites/bando/pena_dourada.png", optimize=True)
    nomes = {"textures": [f"galetocraft:pena_dourada_{i}" for i in range(len(ims))]}
    (RAIZ / "particles/pena_dourada.json").write_text(json.dumps(nomes, indent=2) + "\n", encoding="utf-8")
    if "--previa" in sys.argv:
        z = 30
        folha = Image.new("RGB", (z * 10 * len(ims), z * 20), (120, 170, 90))
        folha.paste((24, 28, 44), (0, z * 10, folha.width, z * 20))
        for i, im in enumerate(ims):
            g = im.resize((8 * z, 8 * z), Image.NEAREST)
            for y in (z, z * 11):
                folha.paste(g, (i * 10 * z + z, y), g)
        folha.save(sys.argv[sys.argv.index("--previa") + 1])
    print(len(ims), "penas em", RAIZ / "textures/particle")


if __name__ == "__main__":
    main()
