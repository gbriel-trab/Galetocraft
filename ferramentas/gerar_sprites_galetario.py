"""Sprites em pixel art do esquema de elementos do Galetário (aba Começo).

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario/
  disco.png / anel.png (36×36, brancos para tingir), seta.png (7×7, branca, aponta para a direita)
  e os ícones dos 8 elementos (12×12, coloridos).
  e selo.png (selo de cera, 22×22). A capa e a página do livro são de gerar_pecas.py.
Uso: python -I -X utf8 ferramentas/gerar_sprites_galetario.py
"""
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
