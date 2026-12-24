"""Pixel art da escada do galinheiro e do espantalho desafiante: o que aparece nas telas e as fitas amarradas no mundo.

Saída (em galetocraft/src/main/resources/assets/galetocraft/textures/):
  gui/sprites/desafio/
    casinha.png            a casinha caiada no alto da escada
    degrau_1..3.png        um pedaço da escada com uma travessa (empilham de 15 em 15 px)
    chao.png               o terreiro com palha, no pé da escada
    fita_<cor>.png         a fita do jogador, com laço e duas pontas
    fitinha_<cor>.png      a mesma, pequena, para os recordes dos amigos
    ovo.png                o recorde
    papel.png              o bilhete do chapéu (nine-slice)
    alfinete.png           a pena que prende o bilhete
  entity/desafio/fita_<cor>.png    a pele do laço 3D amarrado na escada (client/desafio/EscadaRenderer)

As cores da madeira, da telha, da cal e do papel são as dos blocos (arte_blocos.py). Aprovadas pelo dono em 23/12/2026.
Uso: python3 ferramentas/gerar_sprites_desafios.py
"""
import json

from PIL import Image

from arte_blocos import ATIVOS, rgb

GUI = ATIVOS / "textures/gui/sprites/desafio"
PELE = ATIVOS / "textures/entity/desafio"
GUI.mkdir(parents=True, exist_ok=True)
PELE.mkdir(parents=True, exist_ok=True)
TINTA = (38, 22, 12, 255)

# do escuro ao claro
FITAS = {
    "crua": ("8F7F60", "C4B48F", "EFE3C6", "FFFAEA"),
    "verde": ("2F5A1C", "4E8A2A", "74B43C", "A9DB6B"),
    "azul": ("1C4680", "2C66B0", "3F86D8", "82B8F2"),
    "vermelha": ("6E1712", "9C2620", "C8362A", "EC7A62"),
    "dourada": ("8A5A0C", "C98A17", "FFC23D", "FFF0A0"),
    "estrelada": ("2A1A5E", "46319A", "6A4FD0", "A591F2"),
}
FESTA = ("vermelha", "dourada", "verde", "azul")


def cor(nome, t):
    c = FITAS[nome][max(0, min(3, t))]
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def da_fita(nome, t, x, y):
    """A fita de festa é listrada na diagonal com as cores das outras; a estrelada é a noite, com pontinhos de ouro."""
    if nome == "estrelada" and t and (x * 5 + y * 3) % 13 == 0:
        return cor("dourada", 3 if (x + y) % 2 else 2)
    return cor(nome if nome != "de_festa" else FESTA[((x + y) // 3) % len(FESTA)], t)


def nova(l, a):
    return Image.new("RGBA", (l, a), (0, 0, 0, 0))


def caixa(im, x, y, l, a, c):
    for i in range(max(0, x), min(im.width, x + l)):
        for j in range(max(0, y), min(im.height, y + a)):
            im.putpixel((i, j), c)


def contorno(im, c=TINTA):
    """Uma linha escura em volta do desenho (a imagem já tem 1 px de folga)."""
    antes = im.copy()
    for x in range(im.width):
        for y in range(im.height):
            if antes.getpixel((x, y))[3] == 0 and any(
                    0 <= x + dx < im.width and 0 <= y + dy < im.height and antes.getpixel((x + dx, y + dy))[3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), c)
    return im


def fibra(x, y, base, semente=0):
    """Tom da madeira deitada: veios compridos, com uma quebra aqui e ali."""
    v = (y * 7 + semente * 5) % 5
    t = base + (1 if v == 0 else -1 if v == 3 else 0)
    if (x + y * 13 + semente * 29) % 23 == 0:
        t -= 1
    return rgb("madeira", t)


# ------------------------------------------------------------------ a escada
LARG, PASSO = 96, 15
TABUA_X, TABUA_L = 22, 52


def degrau(n):
    im = nova(LARG, PASSO)
    # a tábua de trás, em três pranchas em pé
    for x in range(TABUA_L):
        prancha, dentro = divmod(x, 18)
        for y in range(PASSO):
            t = 2 + ((x * 3 + prancha * 7 + n) % 7 == 0) - ((x + prancha * 5) % 9 == 4)
            c = rgb("madeira", 0) if dentro == 17 else rgb("madeira", t - (y > 9) * 1)
            im.putpixel((TABUA_X + x, y), c)
    for y in range(PASSO):
        im.putpixel((TABUA_X, y), TINTA)
        im.putpixel((TABUA_X + TABUA_L - 1, y), TINTA)
    # a travessa, com luz em cima e pregos
    x0, x1, y0 = 5, LARG - 5, 2
    caixa(im, x0, y0, x1 - x0, 8, TINTA)
    for x in range(x0 + 1, x1 - 1):
        im.putpixel((x, y0 + 1), rgb("madeira", 7 if (x + n * 5) % 11 else 6))
        for y in range(y0 + 2, y0 + 6):
            im.putpixel((x, y), fibra(x, y, 5, n))
        im.putpixel((x, y0 + 6), rgb("madeira", 3))
    for px in (TABUA_X + 6, TABUA_X + TABUA_L - 8):
        caixa(im, px, y0 + 3, 2, 2, rgb("madeira", 1))
        im.putpixel((px, y0 + 3), rgb("creme", 2))
    # a sombra dela na tábua
    for x in range(TABUA_X + 1, TABUA_X + TABUA_L - 1):
        for y in (y0 + 8, y0 + 9):
            im.putpixel((x, y), rgb("madeira", 0))
    # nó na madeira, um lugar por desenho
    nx = (12, 74, 44)[n - 1]
    caixa(im, nx, y0 + 3, 3, 2, rgb("madeira", 3))
    im.putpixel((nx + 1, y0 + 3), rgb("madeira", 2))
    im.save(GUI / f"degrau_{n}.png")


def casinha():
    l, a = LARG, 50
    im = nova(l, a)
    meio = l // 2
    # parede caiada, com barra azul-esverdeada
    for x in range(20, l - 20):
        topo = 6 + abs(x - meio + .5) * .62
        for y in range(int(topo), 40):
            t = 3 - (x < 24) - (x > l - 26) + ((x * 5 + y * 3) % 17 == 0) - ((x * 7 + y * 5) % 19 == 0)
            c = rgb("cal", t)
            if y >= 33:
                c = rgb("barra", 2 - (y == 33) - (x > l - 26) + ((x * 3 + y) % 11 == 0))
            im.putpixel((x, y), c)
    # janelinha de respiro
    caixa(im, meio - 5, 13, 10, 5, TINTA)
    caixa(im, meio - 4, 14, 8, 3, rgb("breu", 0))
    # porta com o ovo dourado no ninho
    caixa(im, meio - 11, 21, 22, 19, TINTA)
    caixa(im, meio - 10, 22, 20, 18, rgb("breu", 1))
    for i, linha in enumerate(("..cc..", ".cddc.", "bcddcb", "bccccb", "abccba")):
        for j, q in enumerate(linha):
            if q != ".":
                im.putpixel((meio - 3 + j, 27 + i), rgb("ouro", "abcd".index(q)))
    im.putpixel((meio - 1, 28), rgb("ouro", 4))
    for x in range(meio - 10, meio + 10):
        h = 3 + (x * 7 % 5) // 2 + (1 if abs(x - meio) > 5 else 0)
        for k in range(h):
            im.putpixel((x, 39 - k), rgb("palha", 1 + (x * 3 + k * 5) % 4))
    # telhado de duas águas, com capa e bica
    for x in range(8, l - 8):
        y = 2 + int(abs(x - meio + .5) * .72)
        for k in range(8):
            t = (3, 4, 3, 2)[(x // 2) % 4] - (k > 5) * 1 - (k == 7)
            im.putpixel((x, y + k), rgb("telha", t))
        im.putpixel((x, y + 8), TINTA)
        im.putpixel((x, y - 1), TINTA)
    for x in (7, l - 8):
        y = 2 + int(abs(x - meio + .5) * .72)
        caixa(im, x, y, 1, 8, TINTA)
    caixa(im, meio - 5, 0, 10, 5, TINTA)
    caixa(im, meio - 4, 1, 8, 3, rgb("telha", 4))
    caixa(im, meio - 4, 3, 8, 1, rgb("telha", 1))
    # assoalho
    caixa(im, 12, 40, l - 24, 9, TINTA)
    for x in range(13, l - 13):
        im.putpixel((x, 41), rgb("madeira", 7))
        for y in range(42, 47):
            im.putpixel((x, y), fibra(x, y, 5, 3))
        im.putpixel((x, 47), rgb("madeira", 2))
    for x in range(20, l - 20):
        im.putpixel((x, 40), rgb("palha", 1 + x * 5 % 4) if x % 3 else TINTA)
    im.save(GUI / "casinha.png")


def chao():
    l, a = 128, 20
    im = nova(l, a)
    for x in range(l):
        topo = 7 + (x * 5 % 7) // 3
        for y in range(topo, a):
            t = 2 + ((x * 11 + y * 7) % 13 == 0) - ((x * 5 + y * 3) % 7 == 0)
            im.putpixel((x, y), rgb("barro", 1 if y > a - 4 else t if y > topo else 3))
    for i in range(46):
        x0, y0 = (i * 37) % (l - 8), 5 + (i * 11) % 9
        for k in range(5 + i % 4):
            x, y = x0 + k, y0 - (k * (i % 3 - 1)) // 2
            if 0 <= y < a and x < l:
                im.putpixel((x, y), rgb("palha", 2 + (i + k // 3) % 4))
    im.save(GUI / "chao.png")


# ------------------------------------------------------------------ fitas
# 0 a 3 = tom; o nó fica no meio, as duas alças para os lados e as pontas caem com o corte em V
LACO = """
..122.........221..
.12333.......33321.
.1233321...1233321.
.1200332121233002 .
.123332.232.233321.
.12322112321122321.
..111..21112..111..
......1220221......
.....1233.2332.....
.....1232.1232.....
....1233...2332....
....1232...1232....
...1233.....2332...
...1231.....1232...
...12.1.....1.21...
""".strip("\n").split("\n")
LACINHO = """
22.1.22
23323321
.21312.
..2.2..
.23.32.
.21.12.
""".strip("\n").split("\n")


def laco(nome, linhas, arquivo):
    l = max(len(q) for q in linhas)
    im = nova(l + 2, len(linhas) + 2)
    for y, linha in enumerate(linhas):
        for x, q in enumerate(linha):
            if q in "0123":
                im.putpixel((x + 1, y + 1), da_fita(nome, int(q), x, y))
    contorno(im).save(GUI / f"{arquivo}_{nome}.png")


def pele(nome):
    """32×16: tecido liso com brilho em diagonal; as caixas do laço pegam pedaços dele. O canto de baixo é o papel da etiqueta."""
    im = nova(32, 16)
    for x in range(32):
        for y in range(16):
            t = 2 + ((x - y) % 9 == 0) - ((x + 2 * y) % 7 == 0)
            im.putpixel((x, y), da_fita(nome, t, x, y))
    caixa(im, 16, 8, 16, 8, rgb("papel", 2))
    for x in range(16, 32):
        for y in range(8, 16):
            if (x * 5 + y * 3) % 11 == 0:
                im.putpixel((x, y), rgb("papel", 1))
    im.save(PELE / f"fita_{nome}.png")


# ------------------------------------------------------------------ recorde e bilhete
def ovo():
    linhas = """
...33...
..3443..
.344332.
.343332.
34333322
33333322
33333221
.332221.
..2111..
""".strip("\n").split("\n")
    im = nova(10, 11)
    for y, linha in enumerate(linhas):
        for x, q in enumerate(linha):
            if q != ".":
                im.putpixel((x + 1, y + 1), rgb("ouro", int(q)))
    contorno(im).save(GUI / "ovo.png")


def papel():
    l, a = 24, 20
    im = nova(l, a)
    caixa(im, 0, 0, l, a, rgb("papel", 0))
    for x in range(1, l - 1):
        for y in range(1, a - 1):
            im.putpixel((x, y), rgb("papel", 2))
    for x in range(1, l - 1):
        im.putpixel((x, 1), rgb("papel", 3))
        im.putpixel((x, a - 2), rgb("papel", 1))
    # canto dobrado e beirada roída
    for k in range(5):
        caixa(im, l - 5 + k, 0, 1, k + 1, (0, 0, 0, 0))
        im.putpixel((l - 5 + k, k), rgb("papel", 0))
    caixa(im, l - 5, 1, 1, 5, rgb("papel", 0))
    caixa(im, l - 5, 5, 5, 1, rgb("papel", 0))
    for k in range(1, 4):
        for y in range(k, 5):
            im.putpixel((l - 5 + k, y), rgb("papel", 1)) if y > k else None
    for x, y in ((0, 0), (0, a - 1), (l - 1, a - 1), (0, 7), (l - 1, 12)):
        im.putpixel((x, y), (0, 0, 0, 0))
    im.save(GUI / "papel.png")
    (GUI / "papel.png.mcmeta").write_text(json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": l, "height": a,
                                                                       "border": {"left": 4, "top": 7, "right": 7, "bottom": 6}}}}, indent=2) + "\n")


def alfinete():
    linhas = """
....23
...234
..123.
.1312.
.23...
1.....
""".strip("\n").split("\n")
    im = nova(8, 8)
    for y, linha in enumerate(linhas):
        for x, q in enumerate(linha):
            if q != ".":
                im.putpixel((x + 1, y + 1), rgb("pena", int(q)))
    contorno(im).save(GUI / "alfinete.png")


if __name__ == "__main__":
    for n in (1, 2, 3):
        degrau(n)
    casinha()
    chao()
    for nome in (*FITAS, "de_festa"):
        laco(nome, LACO, "fita")
        laco(nome, LACINHO, "fitinha")
        pele(nome)
    ovo()
    papel()
    alfinete()
    print("sprites da escada e do espantalho em", GUI)
