"""Desenha a pena dourada que voa (partícula galetocraft:pena_dourada), em pixel art 8 × 8, 3 desenhos.

Usada no canto raro e onde mais o jogo soltar a mesma pena (br.galetocraft.mundo.PenaDourada).
Saída: assets/galetocraft/textures/particle/pena_dourada_{0,1,2}.png e assets/galetocraft/particles/pena_dourada.json

Uso: python3 ferramentas/gerar_pena_dourada.py [--previa arquivo.png]   (a prévia é a folha ampliada, para conferir)
"""
import json
import sys
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
CORES = {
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


def desenhar(linhas):
    im = Image.new("RGBA", (8, 8))
    for y, linha in enumerate(linhas):
        assert len(linha) == 8, linha
        for x, c in enumerate(linha):
            im.putpixel((x, y), CORES[c])
    return im


def main():
    ims = [desenhar(p) for p in PENAS]
    (RAIZ / "textures/particle").mkdir(parents=True, exist_ok=True)
    (RAIZ / "particles").mkdir(parents=True, exist_ok=True)
    for i, im in enumerate(ims):
        im.save(RAIZ / f"textures/particle/pena_dourada_{i}.png", optimize=True)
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
