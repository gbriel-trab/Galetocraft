"""As abas do mod no modo criativo e a moldura da ficha de cada item, na madeira do Terreiro.

Cada assunto (captura, rinha, casa, comida, vila, galetos) tem uma cor. Ela está no filete da moldura e na luz atrás do item, para a pessoa
saber que tipo de coisa é antes de ler.

Saída, em galetocraft/src/main/resources/assets/galetocraft/textures/gui/:
  aba_do_criativo.png                  a janela (195×136 num quadro de 256×256, com os mesmos lugares da janela do jogo)
  sprites/aba/{cima,baixo}[_aberta]_N  as orelhas das abas, uma por coluna: o veio da madeira continua o da janela
  sprites/tooltip/<assunto>_*          a moldura da ficha
  sprites/ficha/{luz,sombra,nicho}     o que fica atrás do item que gira

Uso: python -I -X utf8 ferramentas/gerar_abas_e_fichas.py
"""
import json
import math
import random
from pathlib import Path
from PIL import Image

GUI = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui"
ESCURO, BORDA, FILETE = (30, 18, 12), (58, 36, 24), (106, 74, 42)
OURO, OURO_ESCURO = (255, 194, 61), (154, 106, 20)
TABUA = [(96, 63, 41), (90, 58, 38), (101, 67, 44), (87, 56, 36)]
CORES = {"captura": OURO, "rinha": (236, 96, 70), "casa": (226, 150, 88), "comida": (146, 204, 92), "vila": (104, 190, 208), "galetos": (206, 156, 236)}
L, A = 195, 136


def mistura(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def madeira(x, y, tom=0.0):
    """Tábuas deitadas de 17 pontos, com veio e emenda: a mesma conta vale fora da janela, e as orelhas continuam o desenho."""
    tabua = y // 17
    r = random.Random(tabua * 977 + 13)
    cor = TABUA[tabua % 4]
    emenda = r.randrange(20, 180)
    if y % 17 == 16:
        cor = mistura(cor, ESCURO, 0.45)
    elif y % 17 == 0:
        cor = mistura(cor, (255, 214, 160), 0.12)
    elif x == emenda:
        cor = mistura(cor, ESCURO, 0.4)
    else:
        onda = math.sin(x / 9 + tabua * 2.1) * 1.6
        if (y % 17 + round(onda)) % 5 == 2 and random.Random(tabua * 31 + (x // 6) * 7).random() < 0.72:
            cor = mistura(cor, ESCURO, 0.16)
    return mistura(cor, ESCURO, tom)


def casa(im, x, y, w, h):
    """Um lugar de item: fundo, sombra em cima e à esquerda, luz embaixo e à direita."""
    for j in range(h):
        for i in range(w):
            if (i, j) in ((w - 1, 0), (0, h - 1)):
                c = (66, 43, 29)
            elif i == 0 or j == 0:
                c = (36, 22, 15)
            elif i == w - 1 or j == h - 1:
                c = (134, 96, 60)
            else:
                c = mistura((58, 38, 27), (70, 47, 33), j / h)
            im.putpixel((x + i, y + j), c + (255,))


def janela(im, ox, oy):
    for y in range(A):
        for x in range(L):
            fora = min(x, L - 1 - x), min(y, A - 1 - y)
            if sum(fora) < 2:
                continue
            m = min(fora)
            c = ESCURO if m == 0 or sum(fora) == 2 else OURO_ESCURO if m == 1 else BORDA if m == 2 else madeira(x, y)
            if m == 1:  # a luz vem de cima
                c = mistura(OURO_ESCURO, OURO, 0.4 * (1 - y / A))
            im.putpixel((ox + x, oy + y), c + (255,))
    for linha in range(5):
        for coluna in range(9):
            casa(im, ox + 8 + coluna * 18, oy + 17 + linha * 18, 18, 18)
    for coluna in range(9):
        casa(im, ox + 8 + coluna * 18, oy + 111, 18, 18)
    casa(im, ox + 174, oy + 17, 14, 112)
    for (px, py) in ((4, 4), (L - 6, 4), (4, A - 6), (L - 6, A - 6)):  # pregos
        for i in range(2):
            for j in range(2):
                im.putpixel((ox + px + i, oy + py + j), (OURO if i + j == 0 else OURO_ESCURO) + (255,))


def orelha(quadro, ox, oy, coluna, cima, aberta):
    """Desenha a orelha encostada na janela e recorta os 26×32 dela."""
    im = quadro.copy() if aberta else Image.new("RGBA", quadro.size)
    x0, y0 = ox + coluna * 27, oy - 28 if cima else oy + A - 4
    for j in range(32):
        for i in range(26):
            fundo = j if cima else 31 - j  # 0 = a ponta de fora
            lado = min(i, 25 - i)
            if lado + fundo < 2:
                continue
            x, y = x0 + i, y0 + j
            m = min(lado, fundo)
            tom = 0.0 if aberta else 0.38
            c = ESCURO if m == 0 or lado + fundo == 2 else (mistura(OURO_ESCURO, OURO, 0.35) if aberta else FILETE) if m == 1 else BORDA if m == 2 else madeira(x - ox, y - oy + 170, tom)
            if fundo >= 28:  # em cima da janela
                if not aberta:
                    continue
                if coluna > 0 and lado < 2 or coluna == 0 and i > 23:
                    if fundo - 28 <= lado or lado == 0:
                        continue
                if m >= 2 and not (coluna == 0 and i < 3):
                    c = madeira(x - ox, y - oy)
            im.putpixel((x, y), c + (255,))
    return im.crop((x0, y0, x0 + 26, y0 + 32))


def molde(pasta, nome, im, borda, esticar=False):
    im.save(pasta / f"{nome}.png")
    escala = {"type": "nine_slice", "width": im.width, "height": im.height, "border": borda}
    if esticar:
        escala["stretch_inner"] = True
    (pasta / f"{nome}.png.mcmeta").write_text(json.dumps({"gui": {"scaling": escala}}, indent=2) + "\n", encoding="utf-8")


def ficha(cor):
    fundo, beira = Image.new("RGBA", (100, 100)), Image.new("RGBA", (100, 100))
    for y in range(8, 92):
        for x in range(8, 92):
            if (x in (8, 91)) and (y in (8, 91)):
                continue
            veio = y % 5 == 2 and (x + y) % 7 != 0
            fundo.putpixel((x, y), ((52, 34, 23) if veio else (43, 27, 19)) + (246,))
    claro, escuro = cor, mistura(cor, ESCURO, 0.5)
    for i in range(10, 90):
        t = (i - 10) / 79
        for (x, y, c) in ((i, 9, claro), (i, 90, escuro), (9, i, mistura(claro, escuro, t)), (90, i, mistura(claro, escuro, t))):
            beira.putpixel((x, y), c + (255,))
        if 11 <= i <= 88:
            for (x, y) in ((i, 10), (i, 89), (10, i), (89, i)):
                beira.putpixel((x, y), mistura(cor, ESCURO, 0.72) + (255,))
    for (x, y, dx, dy) in ((10, 10, 1, 1), (89, 10, -1, 1), (10, 89, 1, -1), (89, 89, -1, -1)):
        beira.putpixel((x, y), claro + (255,))
        beira.putpixel((x + dx, y + dy), escuro + (255,))
    return fundo, beira


def redondo(w, h, forca, dureza):
    """Mancha branca oval, em degraus, para o jogo pintar da cor que quiser."""
    im = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            d = math.hypot((x + 0.5 - w / 2) / (w / 2), (y + 0.5 - h / 2) / (h / 2))
            a = max(0, 1 - d) ** dureza
            im.putpixel((x, y), (255, 255, 255, round(255 * forca * round(a * 9) / 9)))
    return im


def nicho():
    """O vão escuro onde o item gira."""
    im = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            m = min(x, y, 31 - x, 31 - y)
            if min(x, 31 - x) + min(y, 31 - y) < 1:
                continue
            c = (20, 12, 8) if m == 0 else mistura((24, 15, 10), (50, 32, 22), y / 31)
            if (y == 31 or x == 31) and m == 0:
                c = (92, 64, 40)
            im.putpixel((x, y), c + (255,))
    return im


def main():
    quadro = Image.new("RGBA", (300, 240))
    janela(quadro, 40, 50)
    tela = Image.new("RGBA", (256, 256))
    tela.paste(quadro.crop((40, 50, 40 + L, 50 + A)), (0, 0))
    tela.save(GUI / "aba_do_criativo.png")
    abas = GUI / "sprites/aba"
    abas.mkdir(parents=True, exist_ok=True)
    for coluna in range(5):
        for cima in (True, False):
            for aberta in (True, False):
                orelha(quadro, 40, 50, coluna, cima, aberta).save(abas / f"{'cima' if cima else 'baixo'}{'_aberta' if aberta else ''}_{coluna + 1}.png")
    for nome, cor in CORES.items():
        fundo, beira = ficha(cor)
        molde(GUI / "sprites/tooltip", f"{nome}_background", fundo, 9)
        molde(GUI / "sprites/tooltip", f"{nome}_frame", beira, 14, True)
    pasta = GUI / "sprites/ficha"
    pasta.mkdir(parents=True, exist_ok=True)
    redondo(64, 40, 0.62, 1.3).save(pasta / "luz.png")
    redondo(40, 10, 0.8, 0.8).save(pasta / "sombra.png")
    molde(pasta, "nicho", nicho(), 4, True)


if __name__ == "__main__":
    main()
