"""Sprites em pixel art do esquema de elementos do Galetário (aba Começo).

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/galetario/
  disco.png / anel.png (36×36, brancos para tingir), seta.png (7×7, branca, aponta para a direita)
  e os ícones dos 6 elementos (12×12, coloridos).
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
    "ar": (["............",
            "......aaa...",
            "..aaaaa..a..",
            "..........a.",
            "aaaaaaaaaa..",
            "............",
            ".aaaaaaaaaa.",
            "...........a",
            "..aaaaaa..a.",
            ".......aaa..",
            "............",
            "............"], {"a": "C8F0F8"}),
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
}
for nome, (linhas, cores) in ICONES.items():
    mapa(linhas, {k: hexa(v) for k, v in cores.items()}).save(SAIDA / f"{nome}.png")
print("sprites:", sorted(p.name for p in SAIDA.glob("*.png")))
