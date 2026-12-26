"""Desenhos das coisas do mato: o bloco Vassoura Atrás da Porta, os grãos da quirera no chão e o ícone do efeito do Café Coado.

A vassoura é a mesma do ícone do item (textures/item/vassoura.png), com as cores dele, de cabeça para baixo numa ripa com dois
pinos. Usa as peças de arte_blocos.py: medidas em pixels, a frente do bloco olha para o norte e a parede fica em z = 16.

Uso: python3 ferramentas/arte_do_mato.py
"""
from PIL import Image

from arte_blocos import ATIVOS, CORES, Folha, Modelo, Tela, aplicar, giro, gravar, gravar_folhas, gravar_json, soma, topo_cortado, tubo, variantes, vara_lado, vezes

CORES.update({
    "cabo": ("331F10", "5A2F17", "773722", "92522E", "A86C3A", "C3955A", "D3BB8B"),
    "piacava": ("6B3412", "8E5A20", "B07C2C", "CB8E30", "DAAE54", "DFC479", "EEE0AE"),
    "pano": ("3F0D10", "741829", "9A1F38", "B8283B", "D23A3E", "E4605A"),
    "linha": ("3F0D10", "B8283B", "E4605A"),
})

LADOS_TODOS = ("north", "south", "west", "east", "up", "down")
PENDE = giro(0, 0, -5)  # ela não fica bem reta: está encostada
PINO = (8, 10.6, 13.3)  # o meio do pano, onde a ripa a segura

# palha em pé: cada coluna é um fio, mais escuro onde um passa por trás do outro
FIOS = """
4534524354254342
5534524354355342
4534524454354342
4523534354354253
4524534354344253
3524534253344354
4524434253445354
4534424353445343
4534524353435342
"""
# a ponta da palha, que nunca fica certinha
PONTAS = """
..6....5...6.
6.5..6.56..5.
56546.546.56.
4554655465456
3454544545345
4354534534534
"""


def palha(larg, alt, dx=0, dy=0, tom=0):
    fios = [[int(c) for c in l] for l in FIOS.split()]
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, "piacava", fios[(y + dy) % len(fios)][(x + dx) % len(fios[0])] + tom)
    return t


def pontas(larg, dx=0, tom=0):
    linhas = PONTAS.strip("\n").split("\n")
    t = Tela(larg, len(linhas))
    for y, l in enumerate(linhas):
        for x in range(larg):
            c = l[(x + dx) % len(l)]
            if c != ".":
                t.p(x, y, "piacava", int(c) + tom)
    return t


def cabo(larg, alt, dx=0):
    """Pau roliço, liso de tanto uso: sol na quina esquerda, sombra na direita e um nó."""
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, "cabo", 4 + (1 if x == 0 else 0) - (1 if x == larg - 1 else 0) - (1 if (y * 3 + x + dx) % 8 == 0 else 0))
    return t


def pano(larg, alt, dx=0):
    """O pano vermelho que amarra: dobra clara em cima, sombra embaixo e um fio claro no meio."""
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, "pano", (3, 3, 4, 3, 2)[(x + dx + y) % 5])
    t.linha(0, 1).linha(alt - 1, -1)
    return t


def vassoura():
    m = Modelo(Folha("vassoura", 64, ("piacava", 3)), Folha("vassoura_recorte", 64), "galetocraft:block/vassoura")

    def peca(centro, tam, faces, gira=(0, 0, 0), **mais):
        c = soma(PINO, aplicar(PENDE, soma(centro, PINO, -1)))
        m.solta(c, tam, faces, vezes(PENDE, giro(*gira)), **mais)

    # a ripa na parede e os dois pinos em que a palha descansa: estes ficam retos
    f = {"north": vara_lado(9, 3, 4), **{l: vara_lado(9, 1, k * 5) for k, l in enumerate(("up", "down"))}, **{l: topo_cortado(1, 3) for l in ("west", "east")}}
    m.caixa((3.5, 7.4, 15), (12.5, 10.4, 16), f)
    for x in (4.5, 11.5):
        f = {**{l: vara_lado(3, 1, 2) for l in ("west", "east")}, **{l: Tela(1, 3).liso("madeira", t) for l, t in (("up", 5), ("down", 2))}, "north": Tela(1, 1).liso("madeira", 6)}
        m.caixa((x - .5, 8.9, 12), (x + .5, 9.9, 15), f, gira=(8, 0, 0), eixo=(x, 9.4, 15))

    # o cabo, redondo (duas caixas cruzadas), e o laço de cordão na ponta
    lados = ("north", "west", "south", "east")
    for giro_y, grosso in ((0, 1.7), (45, 1.6)):
        f = {l: cabo(2, 8, 3 * k + giro_y) for k, l in enumerate(lados)}
        f["down"] = topo_cortado(2, 2)
        peca((8, 6, 13.3), (grosso, 8, grosso), f, (0, giro_y, 0))
    volta = [(8, 2.7, 12.3), (9.1, 1.7, 12.2), (8.8, .3, 12.2), (7.2, .3, 12.2), (6.9, 1.7, 12.2)]
    tubo(m, [soma(PINO, aplicar(PENDE, soma(p, PINO, -1))) for p in volta], ("linha", 1), g=.5, fechado=True)

    # o pano vermelho, mais largo onde a palha abre
    for y, larg, fundo, alt in ((10.2, 4.4, 3.1, 1.6), (11.9, 5.8, 3.4, 2.2)):
        f = {"north": pano(6, 3, 1), "south": pano(6, 3, 2), "west": pano(4, 3, 3), "east": pano(4, 3, 1), "up": Tela(6, 4).liso("pano", 1), "down": Tela(6, 4).liso("pano", 1)}
        peca((8, y, 13.3), (larg, alt, fundo), f)
    # o nó da amarração
    f = {l: Tela(2, 2).liso("pano", 4).linha(1, -1) for l in LADOS_TODOS}
    peca((8.4, 11.2, 11.5), (1.5, 1.5, .8), f, (0, 0, 20))
    for x, gira in ((7.6, 28), (9.5, -24)):
        fita = Tela(1, 4).liso("pano", 3).linha(0, 1).linha(3, -1)
        peca((x, 9.3, 11.4), (1, 3.2, .3), {"north": fita, "south": fita, "west": fita, "east": fita, "down": Tela(1, 1).liso("pano", 2)}, (0, 0, gira))

    # a palha: o miolo e uma asa de cada lado, que abrem para cima
    f = {"north": palha(6, 7), "south": palha(6, 7, 5), "west": palha(3, 7, 2, tom=-1), "east": palha(3, 7, 9, tom=-1), "up": Tela(6, 3).liso("piacava", 1)}
    peca((8, 16, 13.3), (5.6, 6.6, 3), f)
    for lado in (-1, 1):
        f = {"north": palha(4, 8, 7 if lado > 0 else 11), "south": palha(4, 8, 3), "west": palha(3, 8, 1, tom=-1), "east": palha(3, 8, 6, tom=-1), "up": Tela(4, 3).liso("piacava", 1)}
        peca((8 + 2.75 * lado, 15.7, 13.3), (3.2, 7, 2.7), f, (0, 0, -15 * lado))
    # as pontas soltas, em três camadas
    for z, dx, y, tom in ((12.2, 0, 20.2, 0), (13.3, 5, 21, -1), (14.4, 9, 20.4, -1)):
        peca((8, y, z), (6, 6, 0), {"north": pontas(6, dx, tom), "south": pontas(6, dx + 2, tom)}, recorte=True, shade=False)
    for lado in (-1, 1):
        for z, dx, tom in ((12.6, 3, 0), (13.9, 8, -1)):
            peca((8 + 3.75 * lado, 19.2, z), (4, 6, 0), {"north": pontas(4, dx + 4 * lado, tom), "south": pontas(4, dx, tom)}, (0, 0, -17 * lado), recorte=True, shade=False)
        peca((8 + 4.3 * lado, 19.0, 13.2), (0, 6, 3), {"west": pontas(3, 2, -1), "east": pontas(3, 6, -1)}, (0, 0, -17 * lado), recorte=True, shade=False)

    gravar_json(m.json(), ATIVOS / "models/block/vassoura.json")
    gravar_folhas(m)
    variantes("vassoura", {"": "vassoura"})


# quatro grãos quebrados, cada um de um jeito: em cima o topo, embaixo o lado
GRAOS = """
3233232332332232
2332233323322333
1221211212211121
0110010110100110
"""
CAFE = """
.....s..s..s......
....s..s..s.......
.....s..s..s......
....s..s..s.......
.....s..s..s......
..kkkkkkkkkkkk....
.kfffffffffffck...
.kwccccccccccwkkk.
.kwwcccccccwwskook
.kwwwwwwwwwwsSk.ok
.kwbwbwbwbwbsSk.ok
.kwwwwwwwwwwsSk.ok
.kwwwwwwwwwwsSkook
.kwbbbbbbbbbsSkkk.
.kwwwwwwwwwssSk...
..kwwwwwwwwsSk....
...kkkkkkkkkk.....
..................
"""
CORES_DO_CAFE = {"k": "38311A", "s": "D8D0C0", "f": "7A4A28", "c": "3A1D0F", "w": "F3F1E8", "o": "C1A27B", "b": "3E78B4", "S": "C1A27B"}


def graos():
    t = Tela(16, 4)
    for y, l in enumerate(GRAOS.split()):
        for x, c in enumerate(l):
            t.p(x, y, "milho", int(c))
    gravar(t.imagem(), ATIVOS / "textures/misc/milho.png")
    # e o de qualquer cor, para o saco furado do Trio: o jogo pinta com a do que a vila guarda
    im = t.imagem().convert("RGBA")
    claro = max(sum(p[:3]) for p in im.getdata())
    im.putdata([(c, c, c, p[3]) for p in im.getdata() for c in (round(255 * (0.25 + 0.75 * sum(p[:3]) / claro)),)])
    gravar(im, ATIVOS / "textures/misc/grao.png")


def cafe():
    im = Image.new("RGBA", (18, 18))
    for y, l in enumerate(CAFE.split()):
        for x, c in enumerate(l):
            if c != ".":
                im.putpixel((x, y), tuple(bytes.fromhex(CORES_DO_CAFE[c])) + (255,))
    gravar(im, ATIVOS / "textures/mob_effect/cafe_coado.png")


if __name__ == "__main__":
    vassoura()
    graos()
    cafe()
    print("coisas do mato desenhadas")
