"""A luz das pedras da coroa do Alectarion: cinza no arquivo, com a cor do elemento posta pelo jogo (client/CoroaAcesa).

O modelo e a textura aprovados só são lidos: daqui saem a pedra e o rubi do mesmo tamanho dos dele, clareados, e o clarão em volta.

Uso: python3 ferramentas/gerar_coroa.py
"""
import math
from pathlib import Path

from PIL import Image

TEXTURAS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft/textures/entity"
#: onde cada uma está na textura dele: x, y, largura, altura
PEDRA, RUBI = (66, 30, 11, 9), (65, 60, 10, 14)
#: quantos pontos de clarão passam da pedra para cada lado
BORDA = 4


def clarear(im, onde):
    """A mesma pedra em tons de cinza bem claros: o desenho continua lá quando a cor do elemento entra."""
    x, y, l, a = onde
    r = im.crop((x, y, x + l, y + a))
    pontos = {(i, j): r.getpixel((i, j)) for i in range(l) for j in range(a)}
    luz = {q: p[0] * 0.3 + p[1] * 0.59 + p[2] * 0.11 for q, p in pontos.items() if p[3]}
    menor, maior = min(luz.values()), max(luz.values())
    for q in pontos:
        r.putpixel(q, (*(round(190 + 65 * (luz[q] - menor) / (maior - menor)),) * 3, 255) if q in luz else (0, 0, 0, 0))
    return r


def clarao(onde):
    _, _, l, a = onde
    r = Image.new("RGBA", (l + 2 * BORDA, a + 2 * BORDA))
    meio = ((r.width - 1) / 2, (r.height - 1) / 2)
    for y in range(r.height):
        for x in range(r.width):
            d = math.hypot((x - meio[0]) / (r.width / 2), (y - meio[1]) / (r.height / 2))
            # três degraus de luz, para o clarão ter pontos como o resto do desenho
            forca = 120 if d < 0.55 else 74 if d < 0.78 else 36 if d < 1 else 0
            r.putpixel((x, y), (255, 255, 255, forca) if forca else (0, 0, 0, 0))
    return r


def main():
    im = Image.open(TEXTURAS / "alectarion.png").convert("RGBA")
    pasta = TEXTURAS / "coroa"
    pasta.mkdir(exist_ok=True)
    for nome, onde in (("pedra", PEDRA), ("rubi", RUBI)):
        clarear(im, onde).save(pasta / f"{nome}.png")
        clarao(onde).save(pasta / f"{nome}_clarao.png")
        print("coroa/" + nome)


if __name__ == "__main__":
    main()
