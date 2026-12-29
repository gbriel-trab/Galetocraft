"""Desenhos da cena de evolução: a pena de luz, o facho que gira atrás do galeto e a ponta que diz "vira".

Uso: python3 ferramentas/gerar_evolucao.py [folha.png]
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

SAIDA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/evolucao"


def pena():
    """Uma pena de 24 x 10, deitada, clara: a cor quem dá é a tela."""
    im = Image.new("RGBA", (24, 10), (0, 0, 0, 0))
    p = im.load()
    for x in range(24):
        t = x / 23
        cima = 0 if t < 0.16 else round(4.2 * math.sin(math.pi * min(1, (t - 0.1) / 0.92)) ** 0.7)
        baixo = 0 if t < 0.2 else round(3.4 * math.sin(math.pi * min(1, (t - 0.14) / 0.9)) ** 0.8)
        if x % 7 == 5 and cima > 2:
            cima -= 2
        if x % 8 == 3 and baixo > 2:
            baixo -= 1
        for y in range(-cima, baixo + 1):
            borda = y in (-cima, baixo)
            v = 205 if borda else 245 if y < 0 else 226
            p[x, 5 + y] = (v, v, v, 255)
        p[x, 5] = (168, 168, 168, 255)
    return im


def facho():
    """Raios em volta de um ponto, 128 x 128, sumindo na beira."""
    n = 128
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    p = im.load()
    for y in range(n):
        for x in range(n):
            dx, dy = x - n / 2 + 0.5, y - n / 2 + 0.5
            r = math.hypot(dx, dy) / (n / 2)
            if r >= 1:
                continue
            a = (math.atan2(dy, dx) / (2 * math.pi) * 14) % 1
            largo = 0.42 if int((math.atan2(dy, dx) / (2 * math.pi) * 14) % 14) % 2 else 0.26
            raio = a < largo
            luz = (1 - r) ** 1.4 * (0.9 if raio else 0.18)
            luz = round(luz * 8) / 8  # em degraus, como o resto da arte
            p[x, y] = (255, 255, 255, int(255 * luz))
    return im


def ponta():
    """A seta gorda do pequeno para o grande, 20 x 18."""
    im = Image.new("RGBA", (20, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for cor, f in (((58, 32, 14, 255), 0), ((255, 194, 61, 255), 1)):
        d.polygon([(f, 5 + f), (10, 5 + f), (10, f * 2), (19 - f, 9), (10, 17 - f * 2), (10, 12 - f), (f, 12 - f)], fill=cor)
    d.line([(2, 7), (11, 7)], fill=(255, 226, 138, 255))
    return im


if __name__ == "__main__":
    SAIDA.mkdir(parents=True, exist_ok=True)
    tudo = {"pena": pena(), "facho": facho(), "ponta": ponta()}
    for nome, im in tudo.items():
        im.save(SAIDA / f"{nome}.png")
    if len(sys.argv) > 1:
        folha = Image.new("RGBA", (128 * 3 + 40, 128 * 3 + 20), (40, 24, 14, 255))
        x = 10
        for nome, im in tudo.items():
            k = 3 if nome == "facho" else 5
            g = im.resize((im.width * k // (1 if nome != "facho" else 2), im.height * k // (1 if nome != "facho" else 2)), Image.NEAREST)
            folha.alpha_composite(g, (x, 10))
            x += g.width + 10
        folha.save(sys.argv[1])
