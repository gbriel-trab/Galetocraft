"""Sprites em pixel art dos laços: a espiga que os compadres dividem e os ícones de compadre e de reduto.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/lacos/
  espiga.png                       a espiga inteira, deitada (72×26)
  espiga_esquerda/direita.png      as duas metades, com o sabugo à mostra na quebra (do mesmo tamanho da inteira)
  grao.png                         um grão que voa quando ela se parte
  compadre.png                     a espiguinha ao lado do golpe que um compadre ensinou (9×9)
  reduto.png                       o ninho no capim, na lista de redutos (13×11)
Uso: python3 ferramentas/gerar_sprites_lacos.py
"""
import math
from pathlib import Path

from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/lacos"
SAIDA.mkdir(parents=True, exist_ok=True)
L, A = 72, 26
NADA = (0, 0, 0, 0)
BEIRA = (92, 50, 12, 255)
# do brilho para a sombra
MILHO = [(255, 240, 158), (255, 218, 96), (248, 192, 62), (226, 156, 42), (190, 116, 28), (146, 82, 20)]
PALHA = [(196, 214, 110), (150, 186, 74), (108, 152, 56), (74, 116, 42), (46, 80, 32)]
BEIRA_PALHA = (30, 52, 22, 255)


def mapa(nome, linhas, cores):
    assert len({len(l) for l in linhas}) == 1, nome
    im = Image.new("RGBA", (len(linhas[0]), len(linhas)), NADA)
    for y, linha in enumerate(linhas):
        for x, letra in enumerate(linha):
            if letra != ".":
                im.putpixel((x, y), cores[letra])
    im.save(SAIDA / f"{nome}.png")


def meia_altura(x):
    """Metade da grossura da espiga em cada coluna: cheia no meio, arredondada na ponta."""
    if x < 12 or x > 68:
        return 0
    t = (x - 12) / 56
    ponta = math.sqrt(max(0.05, 1 - max(0, (t - 0.84) / 0.16) ** 2))
    return 9.6 * (1 - max(0, t - 0.5) ** 2 * 1.9) * min(1, 0.80 + t * 1.2) * ponta


def graos():
    im = Image.new("RGBA", (L, A), NADA)
    meio = 13
    for x in range(14, 69):
        m = meia_altura(x)
        for y in range(A):
            d = (y + 0.5 - meio) / m if m else 9
            if abs(d) > 1:
                continue
            # as fileiras de grão correm ao longo da espiga; vistas de lado, apertam em cima e embaixo
            volta = math.asin(max(-1, min(1, d))) / (math.pi / 2)      # -1 em cima, 1 embaixo
            fila = (volta + 1) * 3.5
            n, dentro = int(fila), fila - int(fila)
            coluna = (x + (n % 2) * 2) % 4
            tom = 1 + abs(volta + 0.35) * 2.6 + (0.9 if volta > 0.45 else 0)
            if coluna == 3:
                tom += 1.3                                            # a fresta entre dois grãos
            elif coluna == 0 and dentro < 0.55 and volta < 0.5:
                tom -= 1.0                                            # o brilho do grão
            if dentro > 0.86:
                tom += 1.0
            im.putpixel((x, y), MILHO[max(0, min(5, int(tom)))] + (255,))
    return im


def contorno(im, cor):
    fora = im.copy()
    for y in range(im.height):
        for x in range(im.width):
            if im.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < im.width and 0 <= y + dy < im.height and im.getpixel((x + dx, y + dy))[3]:
                    fora.putpixel((x, y), cor)
                    break
    return fora


def folha(im, x0, y0, comprimento, curva, grossura, clara):
    """Uma folha da palha: sai do cabo, abraça a espiga e abre para fora na ponta."""
    pontos = []
    for i in range(comprimento * 2):
        t = i / (comprimento * 2 - 1)
        x, y = x0 + t * comprimento, y0 + curva * math.sin(t * math.pi * 0.62) * 1.15
        g = grossura * math.sin(min(1, t * 2.2 + 0.28) * math.pi / 2) * (1 - t ** 2.4)
        pontos.append((x, y, g))
    for x, y, g in pontos:
        for k in range(-int(g) - 1, int(g) + 2):
            if abs(k) > g + 0.3 or not (0 <= int(x) < L and 0 <= round(y + k) < A):
                continue
            tom = clara + (0 if k < -g * 0.3 else 1 if k < g * 0.4 else 2) + (1 if k == 0 and g > 1.5 else 0)
            im.putpixel((int(x), int(round(y + k))), PALHA[min(4, tom)] + (255,))


def palha():
    im = Image.new("RGBA", (L, A), NADA)
    for x in range(1, 8):                                             # cabo
        for y in range(11, 16):
            im.putpixel((x, y), PALHA[1 if y == 11 else 2 if y < 14 else 3] + (255,))
    im.putpixel((1, 11), NADA)
    im.putpixel((1, 15), NADA)
    folha(im, 5, 13, 30, -10.5, 3.2, 1)
    folha(im, 5, 13, 30, 10.5, 3.2, 2)
    folha(im, 4, 13, 23, -5.2, 3.0, 0)
    folha(im, 4, 13, 23, 5.4, 3.0, 1)
    folha(im, 3, 13, 19, 0, 3.4, 0)
    return im


def inteira():
    im = contorno(graos(), BEIRA)
    p = contorno(palha(), BEIRA_PALHA)
    im.alpha_composite(p)
    return im


espiga = inteira()
espiga.save(SAIDA / "espiga.png")

# a quebra: um zigue-zague no meio, com o sabugo claro aparecendo dos dois lados
MEIO = 41
DENTE = [0, 1, 2, 1, 0, -1, -2, -1, 0, 1, 1, 2, 1, 0, -1, -1, -2, -1, 0, 1, 2, 1, 0, -1, 0, 1]
SABUGO = [(250, 238, 204, 255), (232, 208, 158, 255), (198, 160, 104, 255)]
for lado, nome in ((-1, "esquerda"), (1, "direita")):
    m = Image.new("RGBA", (L, A), NADA)
    for y in range(A):
        corte = MEIO + DENTE[y]
        for x in range(L):
            if (x < corte if lado < 0 else x >= corte):
                m.putpixel((x, y), espiga.getpixel((x, y)))
        if not espiga.getpixel((corte, y))[3]:
            continue
        borda = corte - 1 if lado < 0 else corte
        for k in range(3):
            x = borda + lado * -k if lado > 0 else borda - k
            x = borda - k if lado < 0 else borda + k
            if m.getpixel((x, y))[3]:
                m.putpixel((x, y), SABUGO[k] if 7 <= y <= 18 else MILHO[4] + (255,) if k == 0 else m.getpixel((x, y)))
        x = borda + 1 if lado < 0 else borda - 1
        if 0 <= x < L:
            m.putpixel((x, y), BEIRA)
    m.save(SAIDA / f"espiga_{nome}.png")

mapa("grao", [".##.", "#yo#", "#oo#", ".##."], {"#": BEIRA, "y": (255, 236, 150, 255), "o": (246, 188, 60, 255)})
mapa("compadre", ["......##.",
                  ".....#wy#",
                  "...##yoy#",
                  "..#wyoyo#",
                  ".#voyoy#.",
                  "#vgvoo#..",
                  "#vggv#...",
                  ".#vg#....",
                  "..##....."], {"#": (84, 48, 12, 255), "w": (255, 244, 176, 255), "y": (255, 214, 88, 255), "o": (228, 158, 42, 255),
                                "v": (146, 186, 72, 255), "g": (84, 128, 46, 255)})
mapa("reduto", ["...#.....#...",
                "..#g#...#g#..",
                ".#gvg###gvg#.",
                ".#gv#wwy#vg#.",
                "..#g#wyy#g#..",
                ".##mm#o#mm##.",
                "#mplppmpplpm#",
                "#lpmplpplpml#",
                ".#mlpmpplmm#.",
                "..##mmmmm##..",
                "....#####...."], {"#": (52, 28, 10, 255), "g": (92, 142, 52, 255), "v": (142, 186, 80, 255), "w": (255, 248, 224, 255),
                                    "y": (240, 220, 178, 255), "o": (214, 188, 142, 255), "m": (150, 104, 44, 255), "p": (200, 152, 70, 255),
                                    "l": (236, 200, 116, 255)})
print("sprites dos laços:", sorted(p.name for p in SAIDA.glob("*.png")))
