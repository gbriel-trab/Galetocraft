"""Desenhos da tela do Poleiro de casa (cartão 7), em pixel art.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/
  sprites/casa/entardecer.png   o terreiro no fim da tarde, atrás de quem mora no poleiro (nine-slice na horizontal: o sol fica
                                no canto direito e a cerca se repete)
  sprites/casa/pluma_presa.png  pluma de palha: a vaga que um Mestre ainda guarda
  sprites/casa/pluma.png        a mesma pluma, dourada (o aviso de que vencer abre mais uma)
  sprites/casa/mora.png         já mora neste poleiro
  sprites/casa/outro.png        mora em outro poleiro
  sprites/casa/bando.png        anda no Bando
  sprites/casa/balaio_*.png     marquinhas do degrau do presente: raridade (balaio), sangue (balaio com a trouxa vermelha), falta (só a sombra)
Uso: python3 ferramentas/gerar_sprites_poleiro.py
"""
import json
import random
from pathlib import Path

from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/casa"
SAIDA.mkdir(parents=True, exist_ok=True)
rnd = random.Random(7)


def tom(c, v):
    return tuple(max(0, min(255, x + v)) for x in c[:3]) + (255,)


def mapa(nome, linhas, cores):
    assert len({len(l) for l in linhas}) == 1, nome
    im = Image.new("RGBA", (len(linhas[0]), len(linhas)), (0, 0, 0, 0))
    for y, linha in enumerate(linhas):
        for x, letra in enumerate(linha):
            if letra != ".":
                im.putpixel((x, y), cores[letra])
    im.save(SAIDA / f"{nome}.png")


# ---------------------------------------------------------------- o terreiro no fim da tarde
PASSO = 32          # largura do pedaço que se repete
ESQ, DIR, A = 8, 64, 60
L = ESQ + PASSO * 2 + DIR
CEU = [(122, 46, 26), (148, 58, 28), (176, 74, 32), (202, 96, 38), (222, 122, 48), (236, 150, 64), (246, 178, 88), (250, 200, 116)]
im = Image.new("RGBA", (L, A))
CHAO = 46
BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))
for y in range(CHAO):
    faixa = y * (len(CEU) - 1) / (CHAO - 1)
    for x in range(L):
        # passagem de uma cor para a outra em pontos, como nos céus de pixel art
        k = int(faixa)
        if faixa - k > (BAYER[y % 4][x % 4] + 0.5) / 16:
            k += 1
        im.putpixel((x, y), CEU[min(k, len(CEU) - 1)] + (255,))
# o sol baixando, com o brilho em volta (canto direito, que não se repete)
SX, SY, R = L - 34, 36, 9
for y in range(CHAO):
    for x in range(L - DIR, L):
        d = ((x - SX) ** 2 + (y - SY) ** 2) ** 0.5
        if d <= R:
            im.putpixel((x, y), (255, 240, 190, 255) if d < R - 2 else (255, 224, 146, 255))
        elif d < R + 7 and (x + y) % 2 == 0:
            im.putpixel((x, y), (252, 208, 120, 255))
# nuvens compridas
for (nx, ny, nl) in ((L - 60, 9, 15), (L - 30, 15, 19), (L - 50, 21, 9)):
    for i in range(nl):
        im.putpixel((nx + i, ny), (232, 138, 74, 255))
        if 2 <= i < nl - 4:
            im.putpixel((nx + i, ny - 1), (246, 172, 100, 255))
        if 4 <= i < nl - 1:
            im.putpixel((nx + i, ny + 1), (190, 92, 50, 255))
# morro ao longe: sobe e desce num ciclo inteiro de PASSO, para emendar
import math
for x in range(L):
    alto = 5 + 1.6 * math.sin(2 * math.pi * (x - ESQ) / PASSO) + 1.1 * math.sin(4 * math.pi * (x - ESQ) / PASSO + 1)
    for y in range(CHAO - int(round(alto)), CHAO):
        im.putpixel((x, y), (112, 52, 30, 255))
# cerca de varas
CERCA = (66, 34, 20, 255)
for x in range(L):
    for y in (CHAO - 7, CHAO - 3):
        im.putpixel((x, y), CERCA)
    if (x - ESQ) % 8 == 0:
        for y in range(CHAO - 10, CHAO):
            im.putpixel((x, y), CERCA)
            if x + 1 < L:
                im.putpixel((x + 1, y), (84, 46, 26, 255))
# chão de terra batida, com palha caída
linha = {x: rnd.randint(-5, 5) for x in range(PASSO)}
for y in range(CHAO, A):
    for x in range(L):
        k = (x - ESQ) % PASSO
        im.putpixel((x, y), tom((122, 74, 44), linha[(k * 7 + y * 5) % PASSO] - (y - CHAO) * 2 + (12 if y == CHAO else 0)))
for _ in range(7):
    k, y = rnd.randint(0, PASSO - 5), rnd.randint(CHAO + 2, A - 2)
    for i in range(rnd.randint(2, 4)):
        for x in range(ESQ + k + i - PASSO, L, PASSO):
            if x >= 0:
                im.putpixel((x, y), (206, 160, 82, 255))
im.save(SAIDA / "entardecer.png")
meta = {"gui": {"scaling": {"type": "nine_slice", "width": L, "height": A, "border": {"left": ESQ, "top": 1, "right": DIR, "bottom": 1}}}}
(SAIDA / "entardecer.png.mcmeta").write_text(json.dumps(meta) + "\n", encoding="utf-8")

# ---------------------------------------------------------------- plumas e marcas
PLUMA = ["......##...",
         ".....#ab#..",
         "....#aabb#.",
         "...#aabhb#.",
         "...#aabhbc#",
         "..#aaabhbc#",
         "..#aabhbbc#",
         "..#aabhbc#.",
         ".#aaabhbc#.",
         ".#aabhbbc#.",
         ".#aabhbc#..",
         ".#abbhbc#..",
         ".#abhbc#...",
         "..#bhb#....",
         "...#h#.....",
         "...#h#.....",
         "..#h#......",
         "..#h#......"]
mapa("pluma_presa", PLUMA, {"#": (52, 30, 16, 255), "a": (150, 122, 88, 255), "b": (124, 98, 68, 255), "c": (98, 74, 48, 255), "h": (182, 154, 114, 255)})
mapa("pluma", PLUMA, {"#": (92, 50, 8, 255), "a": (255, 226, 120, 255), "b": (246, 184, 54, 255), "c": (214, 140, 28, 255), "h": (255, 246, 200, 255)})
MORA = ["...........",
        "...#.......",
        "..#r#..#...",
        ".#oyy##y#..",
        "..#yyyyy#..",
        "..#yyyo#...",
        "...####....",
        "###########",
        "#mlmmmlmmm#",
        "###########"]
CORES = {"#": (44, 22, 8, 255), "r": (214, 58, 40, 255), "o": (240, 140, 30, 255), "y": (255, 220, 110, 255), "m": (150, 100, 54, 255), "l": (196, 146, 92, 255)}
mapa("mora", MORA, CORES)
CINZAS = {"#": (44, 22, 8, 255), "r": (150, 122, 92, 255), "o": (150, 122, 92, 255), "y": (206, 182, 146, 255), "m": (112, 84, 56, 255), "l": (144, 114, 80, 255)}
mapa("outro", MORA, CINZAS)
mapa("bando", ["#######",
               "#gggGG#",
               "#gggGG#",
               "#ggGGd#",
               "#gG#Gd#",
               "#G#.#d#",
               "##...##"], {"#": (22, 40, 20, 255), "g": (92, 168, 84, 255), "G": (64, 132, 64, 255), "d": (46, 100, 50, 255)})

# ---------------------------------------------------------------- o degrau do presente, em balaios
VAZIO = ["..........",
         "..........",
         ".########.",
         "#PPPPPPPP#",
         "#p#pp#pp##",
         "##pp#pp#p#",
         ".#p#pp#p#.",
         "..######.."]
CHEIO = ["...####...",
         ".##rrcr##.",
         "#rcrrrrcr#",
         "#PPPPPPPP#",
         "#p#pp#pp##",
         "##pp#pp#p#",
         ".#p#pp#p#.",
         "..######.."]
VIME = {"#": (62, 34, 12, 255), "P": (255, 226, 140, 255), "p": (226, 164, 60, 255), "r": (214, 58, 40, 255), "c": (255, 240, 214, 255)}
mapa("balaio_raridade", VAZIO, VIME)
mapa("balaio_sangue", CHEIO, VIME)
mapa("balaio_falta", VAZIO, {"#": (74, 50, 32, 255), "P": (96, 68, 46, 255), "p": (62, 40, 26, 255)})
