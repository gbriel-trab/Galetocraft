"""Sprites em pixel art do Bando e do Plantel: o galinheiro onde os galetos esperam a vez.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/bando/
  ninho_1..3.png      caixote de ninho com palha, um por galeto do Plantel (34×34, encostam um no outro)
  poleiro.png         a vara onde o Bando fica (nine-slice na horizontal)
  milho.png           a espiga que corre na barra de rolagem (nine-slice na vertical)
  estrela.png / estrela_vazia.png      favorito e não favorito
  grao.png / grao_vazio.png            quem aprende na vitória (Dividir XP)
  tampa.png, tampa_sobre.png, tampa_off.png    a plaquinha de uma caixa no quadro de todas (32×18, de uma pincelada só: são cinquenta)
  lupa.png, tudo.png, guardar.png, certo.png, voltar.png       ícones dos botões
Uso: python3 ferramentas/gerar_sprites_bando.py
"""
import json
import random
from pathlib import Path

from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/bando"
SAIDA.mkdir(parents=True, exist_ok=True)
rnd = random.Random(30)
ESCURO = (34, 18, 8, 255)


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


def fatias(nome, im, esquerda, cima, direita, baixo):
    im.save(SAIDA / f"{nome}.png")
    borda = {"left": esquerda, "top": cima, "right": direita, "bottom": baixo}
    meta = {"gui": {"scaling": {"type": "nine_slice", "width": im.width, "height": im.height, "border": borda}}}
    (SAIDA / f"{nome}.png.mcmeta").write_text(json.dumps(meta) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- caixote de ninho
PALHA = [(140, 98, 36), (178, 132, 52), (214, 170, 80), (240, 206, 124)]


def ninho():
    L = 34
    im = Image.new("RGBA", (L, L))
    for y in range(L):
        for x in range(L):
            # fundo do caixote: mais escuro em cima, com uma fresta entre as tábuas de trás
            base = (38 + y // 3, 23 + y // 4, 13 + y // 6)
            v = rnd.randint(-2, 2) - (7 if y in (12, 23) else 0) - (6 if y < 4 else 0) - (4 if x < 3 or x > L - 4 else 0)
            im.putpixel((x, y), tom(base, v))
    # palha: um colchão e, por cima, fios curtos deitados e tortos, os de trás escuros e os da frente claros
    for x in range(1, L - 1):
        for y in range(26 + rnd.randint(0, 1), L - 1):
            im.putpixel((x, y), tom(PALHA[0 if y < 29 else 1], rnd.randint(-12, 6)))
    for camada, (topo, fios) in enumerate(((25, 16), (27, 20), (29, 24), (31, 20))):
        for _ in range(fios):
            x, y, comp, cai = rnd.randint(-2, L - 3), topo + rnd.randint(-1, 2), rnd.randint(4, 8), rnd.choice((-1, 0, 0, 1))
            for i in range(comp):
                px, py = x + i, y + (cai if i > comp // 2 else 0)
                if 1 <= px < L - 1 and py < L - 1:
                    im.putpixel((px, py), tom(PALHA[camada], rnd.randint(-8, 8)))
    # fio solto espetado para cima
    for _ in range(3):
        x, y = rnd.randint(4, L - 5), 25
        for i in range(rnd.randint(2, 4)):
            im.putpixel((x + (i // 2) * rnd.choice((-1, 1)), y - i), tom(PALHA[2], -10))
    # moldura de madeira: a luz em cima e à esquerda, a sombra dentro
    for i in range(L):
        for (x, y, c) in ((i, 0, (122, 84, 52)), (0, i, (110, 74, 45)), (i, L - 1, (92, 60, 35)), (L - 1, i, (84, 54, 32))):
            im.putpixel((x, y), tom(c, rnd.randint(-5, 5)))
    for i in range(1, L - 1):
        im.putpixel((i, 1), (24, 13, 7, 255))
        im.putpixel((1, i), (24, 13, 7, 255))
    return im


for n in (1, 2, 3):
    ninho().save(SAIDA / f"ninho_{n}.png")

# ---------------------------------------------------------------- poleiro
L, A = 32, 9
vara = Image.new("RGBA", (L, A), (0, 0, 0, 0))
CORES_VARA = [(206, 156, 100), (184, 134, 82), (162, 114, 66), (144, 98, 54), (122, 80, 42), (98, 62, 32)]
veio = [rnd.randint(-6, 6) for _ in range(L)]
for x in range(L):
    for k, c in enumerate(CORES_VARA):
        vara.putpixel((x, k + 1), tom(c, veio[(x // 2 + k * 5) % L] // 2 + rnd.randint(-3, 3)))
    vara.putpixel((x, 0), ESCURO)
    vara.putpixel((x, 7), ESCURO)
    vara.putpixel((x, 8), (0, 0, 0, 90))
# nós da madeira
for (x, y) in ((11, 3), (12, 3), (12, 4), (21, 2), (21, 3), (22, 3)):
    vara.putpixel((x, y), (104, 66, 34, 255))
# pontas serradas, com os anéis do tronco
for x0, passo in ((0, 1), (L - 1, -1)):
    for (dx, linha) in ((0, "..####.."), (1, ".#cccc#."), (2, "#caaaac#"), (3, "#caaaac#"), (4, "#cccccc#"), (5, "########")):
        for y, letra in enumerate(linha):
            cor = {"#": ESCURO, "c": (226, 186, 130, 255), "a": (188, 138, 84, 255), ".": (0, 0, 0, 0)}[letra]
            vara.putpixel((x0 + passo * dx, y), cor)
    vara.putpixel((x0, 8), (0, 0, 0, 0))
fatias("poleiro", vara, 6, 1, 6, 2)

# ---------------------------------------------------------------- espiga da rolagem
L, A = 8, 24
espiga = Image.new("RGBA", (L, A), (0, 0, 0, 0))
CASCA, CASCA_LUZ, CASCA_SOMBRA = (92, 142, 52, 255), (134, 182, 78, 255), (56, 98, 38, 255)
for y in range(A):
    for x in range(1, L - 1):
        fila = y // 2 + (x - 1) // 2
        claro = (x - 1) % 2 == 0 and y % 2 == 0
        c = (255, 226, 130) if claro and x < 4 else (250, 200, 76) if claro else (232, 168, 50) if fila % 2 else (214, 146, 40)
        espiga.putpixel((x, y), tom(c, -26 if x == L - 2 else 0))
    espiga.putpixel((0, y), (92, 54, 14, 255))
    espiga.putpixel((L - 1, y), (74, 42, 10, 255))
for y, linha in enumerate(("..####..", ".#yyyy#.", "#ylyyyo#")):
    for x, letra in enumerate(linha):
        espiga.putpixel((x, y), {".": (0, 0, 0, 0), "#": (92, 54, 14, 255), "y": (250, 200, 76, 255), "l": (255, 236, 160, 255),
                                 "o": (214, 146, 40, 255)}[letra])
for y, linha in enumerate(("v......v", "vl....sv", "vll..ssv", "vlll.ssv", "vlllsssv", ".vllssv.", "..vvvv..")):
    for x, letra in enumerate(linha):
        if letra != "." or y >= 5:
            espiga.putpixel((x, A - 7 + y), {".": (0, 0, 0, 0), "v": (34, 62, 24, 255), "l": CASCA_LUZ, "s": CASCA_SOMBRA}[letra])
espiga.putpixel((4, A - 4), CASCA)
fatias("milho", espiga, 2, 4, 2, 8)

# ---------------------------------------------------------------- ícones
OURO = {"#": (96, 54, 8, 255), "w": (255, 246, 196, 255), "y": (255, 206, 74, 255), "o": (226, 150, 34, 255)}
ESTRELA = [".....#.....",
           "....#w#....",
           "....#y#....",
           "#####y#####",
           "#wyyyyyyyo#",
           ".#yyyyyyo#.",
           "..#yyyyo#..",
           "..#yyyyo#..",
           ".#yyo#yyo#.",
           ".#o##.##o#.",
           ".##.....##."]
mapa("estrela", ESTRELA, OURO)
VAZIO = {"#": (240, 220, 180, 255), "w": (34, 18, 8, 190), "y": (34, 18, 8, 190), "o": (34, 18, 8, 190)}
mapa("estrela_vazia", ESTRELA, VAZIO)

GRAO = [".####.",
        "#wyyy#",
        "#yyyy#",
        "#yyyy#",
        "#oyyo#",
        ".#oo#.",
        "..##.."]
mapa("grao", GRAO, OURO)
mapa("grao_vazio", GRAO, {"#": (150, 118, 84, 255), "w": (34, 18, 8, 150), "y": (34, 18, 8, 150), "o": (34, 18, 8, 150)})

mapa("lupa", ["...####.....",
              "..#oooo#....",
              ".#owwcco#...",
              ".#owccco#...",
              ".#occcco#...",
              ".#occcdo#...",
              "..#oooo##...",
              "...####hh#..",
              ".......#hh#.",
              "........#hh#",
              ".........#h#",
              "..........#."],
     {"#": (64, 34, 12, 255), "o": (222, 164, 58, 255), "w": (255, 255, 240, 255), "c": (236, 222, 184, 255),
      "d": (206, 186, 140, 255), "h": (158, 104, 58, 255)})

# seis pintas, uma de cada elemento, em roda
tudo = Image.new("RGBA", (12, 12), (0, 0, 0, 0))
PINTAS = {(4, 0): (232, 84, 46), (8, 2): (217, 165, 90), (8, 6): (255, 224, 74), (4, 8): (91, 203, 76), (0, 6): (74, 155, 255), (0, 2): (214, 240, 244)}
for (px, py), c in PINTAS.items():
    for dx in range(4):
        for dy in range(4):
            if not (dx in (0, 3) and dy in (0, 3)):
                tudo.putpixel((px + dx, py + dy), tom(c, 30 if (dx, dy) == (1, 1) else -34 if dy == 3 or dx == 3 else 0))
tudo.save(SAIDA / "tudo.png")

mapa("guardar", ["....####....",
                 "....#wy#....",
                 "....#yy#....",
                 "..###yy###..",
                 "..#yyyyyo#..",
                 "...#yyyo#...",
                 "##..#yo#..##",
                 "#m#..##..#m#",
                 "#mm######mm#",
                 "#lmmmmmmmmm#",
                 "#mmmmmmmmms#",
                 "############"],
     {"#": (52, 28, 10, 255), "w": (255, 246, 196, 255), "y": (255, 206, 74, 255), "o": (226, 150, 34, 255),
      "m": (164, 112, 64, 255), "l": (196, 146, 92, 255), "s": (124, 80, 42, 255)})

mapa("certo", ["............",
               "..........#.",
               ".........#w#",
               "........#wv#",
               ".#.....#wv#.",
               "#w#...#wv#..",
               "#wv#.#wv#...",
               ".#wv#wv#....",
               "..#wvv#.....",
               "...#v#......",
               "....#.......",
               "............"], {"#": (22, 46, 14, 255), "w": (170, 230, 110, 255), "v": (110, 184, 64, 255)})

mapa("voltar", ["...#...",
                "..##...",
                ".######",
                "#######",
                ".######",
                "..##...",
                "...#..."], {"#": (255, 240, 216, 255)})
print("sprites do Bando:", sorted(p.name for p in SAIDA.glob("*.png")))


# ---------------------------------------------------------------- plaquinha do quadro das caixas
def tampa(placa, w=32, h=18, borda=3):
    """A placa da Rinha já no tamanho certo, com o trilho onde corre o tanto que a caixa está cheia."""
    de = Image.open(SAIDA.parent / f"rinha/{placa}.png").convert("RGBA")
    miolo = de.width - 2 * borda

    def fonte(v, tamanho):
        return v if v < borda else de.width - (tamanho - v) if v >= tamanho - borda else borda + (v - borda) % miolo

    im = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            c = de.getpixel((fonte(x, w), fonte(y, h)))
            if 4 <= x < w - 4 and 13 <= y < 15:
                c = tuple(round(a * 0.31 + b * 0.69) for a, b in zip(c[:3], (20, 10, 4))) + (255,)
            im.putpixel((x, y), c)
    return im


for estado in ("", "_sobre", "_off"):
    tampa("placa" + estado).save(SAIDA / f"tampa{estado}.png")
