"""Sprites em pixel art do esquema de elementos do Galetário (aba Começo).

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario/
  disco.png / anel.png (36×36, brancos para tingir), seta.png (7×7, branca, aponta para a direita)
  e os ícones dos 8 elementos (12×12, coloridos).
  e o livro antigo: livro_capa.png (couro, costura e cantoneiras douradas), livro_pagina.png (pergaminho),
  ambos nine-slice, e selo.png (selo de cera, 22×22).
Uso: python -I -X utf8 ferramentas/gerar_sprites_galetario.py
"""
import json
import random
from pathlib import Path
from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario"
SAIDA.mkdir(parents=True, exist_ok=True)

def circulo(lado, dentro, fora):
    im = Image.new("RGBA", (lado, lado), (0, 0, 0, 0))
    c = (lado - 1) / 2
    for y in range(lado):
        for x in range(lado):
            d = ((x - c) ** 2 + (y - c) ** 2) ** 0.5
            if dentro <= d <= fora:
                im.putpixel((x, y), (255, 255, 255, 255))
    return im

circulo(36, 0, 17.6).save(SAIDA / "disco.png")
circulo(36, 15.8, 17.6).save(SAIDA / "anel.png")

def mapa(linhas, cores):
    im = Image.new("RGBA", (len(linhas[0]), len(linhas)), (0, 0, 0, 0))
    for y, l in enumerate(linhas):
        for x, ch in enumerate(l):
            if ch in cores:
                im.putpixel((x, y), cores[ch])
    return im

def hexa(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

mapa(["x......", "xxx....", "xxxxx..", "xxxxxxx", "xxxxx..", "xxx....", "x......"], {"x": (255, 255, 255, 255)}).save(SAIDA / "seta.png")

ICONES = {
    "fogo": (["....r.......",
              "....rr......",
              "...rorr.....",
              "...roorr.r..",
              "..rroyorrr..",
              "..royyyorr..",
              ".rroyyyyor..",
              ".royyyyyorr.",
              ".royyyyyyor.",
              ".rooyyyyoor.",
              "..rrooooor..",
              "...rrrrrr..."], {"r": "D8452A", "o": "FF8A3D", "y": "FFE27A"}),
    "agua": ([".....b......",
              ".....bb.....",
              "....bbbb....",
              "....bbbb....",
              "...bbbbbb...",
              "..bbbbbbbb..",
              "..bwbbbbbb..",
              ".bwbbbbbbbb.",
              ".bwbbbbbbbb.",
              ".bbwbbbbbbd.",
              "..bbbbbbdd..",
              "...dddddd..."], {"b": "4A9BFF", "w": "D8ECFF", "d": "2B6CC4"}),
    "planta": ([".........gg.",
                ".......gggg.",
                ".....ggggvg.",
                "....gggggvg.",
                "...ggggggvg.",
                "...gggggvgg.",
                "..ggggvvggg.",
                "..gggvgggg..",
                "..ggvggggg..",
                "..gvgggg....",
                ".v..........",
                "v..........."], {"g": "5BCB4C", "v": "2E7D32"}),
    "terra": ([".....w......",
               "....wtw.....",
               "....tttt....",
               "...ttttt....",
               "...tttttd...",
               "..tttttddd..",
               "..ttttddddw.",
               ".ttttdddddd.",
               ".tttddddddd.",
               "tttdddddddd.",
               "tttdddddddd.",
               "............"], {"w": "FFF0D0", "t": "D9A55A", "d": "9A6A36"}),
    # a rajada escurece até a voltinha: toda clara, ela quase some no papel creme
    "ar": (["............",
            "......mmm...",
            "..lmmmm..d..",
            "..........d.",
            "llmmmmmmmd..",
            "............",
            ".llmmmmmmmm.",
            "...........d",
            "..lmmmmm..d.",
            ".......ddd..",
            "............",
            "............"], {"l": "8FD3E6", "m": "5FB0CE", "d": "3A87A8"}),
    "eletrico": (["......yyyy..",
                  ".....yyyy...",
                  "....yyyy....",
                  "...yyyy.....",
                  "..yyyyyyyy..",
                  "..ooooyyy...",
                  ".....yyy....",
                  "....yyo.....",
                  "...yyo......",
                  "...yo.......",
                  "..yo........",
                  "..o........."], {"y": "FFE04A", "o": "D99A20"}),
    "gelo": ([".....ww.....",
              "...c.ww.c...",
              "..c.cwwc.c..",
              ".c.c.ww.c.c.",
              "..c.cwwc.c..",
              "wwwwwwwwwwww",
              "ddwwwwwwwwdd",
              "..c.cwwc.c..",
              ".c.c.ww.c.c.",
              "..c.cwwc.c..",
              "...c.dd.c...",
              ".....dd....."], {"w": "E8FCFF", "c": "6FE3F0", "d": "2FA6BC"}),
    "escuridao": (["....mmmm....",
                   "..mmmm......",
                   ".mmmd....s..",
                   ".mmd........",
                   "mmmd..s.....",
                   "mmd.........",
                   "mmmd.......s",
                   "mmmd........",
                   ".mmmd......m",
                   ".mmmmddddmm.",
                   "..mmmmmmmm..",
                   "....mmmm...."], {"m": "B8A8F0", "d": "7462B4", "s": "F4EEFF"}),
}
for nome, (linhas, cores) in ICONES.items():
    mapa(linhas, {k: hexa(v) for k, v in cores.items()}).save(SAIDA / f"{nome}.png")
# ---------------------------------------------------------------- livro antigo
rnd = random.Random(7)

def ruido(base, amp):
    v = rnd.randint(-amp, amp)
    return tuple(max(0, min(255, c + v)) for c in base) + (255,)

def nine_slice(nome, im, borda):
    im.save(SAIDA / f"{nome}.png")
    meta = {"gui": {"scaling": {"type": "nine_slice", "width": im.width, "height": im.height, "border": borda}}}
    (SAIDA / f"{nome}.png.mcmeta").write_text(json.dumps(meta) + "\n", encoding="utf-8")

# capa de couro 32×32, borda 8: couro com ruído, contorno escuro, costura tracejada e cantoneiras douradas
L = 32
capa = Image.new("RGBA", (L, L))
for y in range(L):
    for x in range(L):
        capa.putpixel((x, y), ruido((92, 46, 26), 7))
for i in range(L):
    for (x, y) in ((i, 0), (i, L - 1), (0, i), (L - 1, i)):
        capa.putpixel((x, y), (36, 16, 8, 255))
    for (x, y) in ((i, 1), (i, L - 2), (1, i), (L - 2, i)):
        capa.putpixel((x, y), (66, 32, 16, 255))
for i in range(4, L - 4):
    if (i // 2) % 2 == 0:
        for (x, y) in ((i, 4), (i, L - 5), (4, i), (L - 5, i)):
            capa.putpixel((x, y), (200, 160, 96, 255))
ouro, brilho, sombra = (230, 180, 70, 255), (255, 228, 140, 255), (150, 100, 30, 255)
for (cx, cy, sx, sy) in ((0, 0, 1, 1), (L - 1, 0, -1, 1), (0, L - 1, 1, -1), (L - 1, L - 1, -1, -1)):
    for a in range(7):
        for b in range(7 - a):
            cor = brilho if a + b <= 1 else sombra if a + b == 6 - 0 else ouro
            capa.putpixel((cx + sx * a, cy + sy * b), cor)
    capa.putpixel((cx + sx * 2, cy + sy * 2), (120, 70, 20, 255))
nine_slice("livro_capa", capa, 8)

# página de pergaminho 32×32, borda 4: miolo claro com manchas leves e beirada gasta
pag = Image.new("RGBA", (L, L))
for y in range(L):
    for x in range(L):
        pag.putpixel((x, y), ruido((240, 223, 182), 4))
for _ in range(6):
    x, y = rnd.randint(5, L - 6), rnd.randint(5, L - 6)
    pag.putpixel((x, y), (226, 205, 160, 255))
beiras = [(176, 136, 80), (214, 186, 134), (228, 206, 158), (234, 216, 170)]
for d, cor in enumerate(beiras):
    for i in range(d, L - d):
        for (x, y) in ((i, d), (i, L - 1 - d), (d, i), (L - 1 - d, i)):
            pag.putpixel((x, y), ruido(cor, 3))
nine_slice("livro_pagina", pag, 4)

# selo de cera 22×22: borda ondulada, anel interno e brilho
import math
selo = Image.new("RGBA", (22, 22), (0, 0, 0, 0))
for y in range(22):
    for x in range(22):
        dx, dy = x - 10.5, y - 10.5
        d = math.hypot(dx, dy)
        borda = 10.2 + 0.8 * math.sin(math.atan2(dy, dx) * 9)
        if d <= borda:
            cor = (150, 28, 24)
            if 6.6 <= d <= 7.6:
                cor = (104, 16, 14)
            elif d < 6.6 and dx + dy < -6:
                cor = (186, 56, 46)
            elif d > borda - 1.2:
                cor = (110, 18, 14)
            selo.putpixel((x, y), cor + (255,))
selo.save(SAIDA / "selo.png")

print("sprites:", sorted(p.name for p in SAIDA.glob("*.png")))
