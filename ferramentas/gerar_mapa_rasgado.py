"""A arte do mapa rasgado: os sinais que o cartógrafo carimba no papel (árvore, morro, onda, casa, X), o item Pedaço de Mapa, os riscos de unha
no chão e o baú enterrado.

O desenho de cada folha é feito no jogo, com o terreno de verdade daquele lugar (client/rasgado/Cartografo.java); aqui ficam só os carimbos.

Uso: python3 ferramentas/gerar_mapa_rasgado.py            grava tudo
     python3 ferramentas/gerar_mapa_rasgado.py --ver X.png  mostra os carimbos ampliados, sem gravar nada
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

from gente import FACES, LADOS, tom
from gerar_enfeites_do_mapa import GIROS, OURO, VERMELHO, Peca, escrever
from itens import Item
from moveis import ver_bloco

RECURSOS = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft"

CORES = {
    "k": "4A2C18", "n": "7A5230", "p": "F6E9C6",
    "g": "A3AF6B", "G": "78894C", "t": "83A07F", "T": "587561", "j": "8DB664", "J": "5A8747", "s": "C9B55F", "S": "9C8B41",
    "w": "FFF9EA", "W": "D8D3C8", "c": "7FA05C", "o": "DB9660", "O": "AC653C",
    "r": "C8402C", "R": "8E2A1E", "f": "E79BAA", "y": "E9B840", "b": "6F97A3", "l": "B9A886", "L": "8F7F62",
}

# Cada um fica numa casa de 16 por 16, com o pé no meio da beira de baixo. A ordem é a do enum Sinal, no Cartografo.
SINAIS = {
    "arvore": """
..kkk..
.kggGk.
kgggGGk
kggGGGk
kgGGGGk
.kkkkk.
...n...
...n...
""", "arvorezinha": """
.kkk.
kggGk
kgGGk
.kkk.
..n..
""", "pinheiro": """
...k...
..ktk..
..kTk..
.kttTk.
..kTk..
.kttTk.
ktttTTk
.kkkkk.
...n...
""", "pinheirinho": """
..k..
.ktk.
.kTk.
ktTTk
ktTTk
.kkk.
..n..
""", "pinheiro_nevado": """
...k...
..kwk..
..kTk..
.kwwTk.
..kTk..
.kwwTk.
kwwwTTk
.kkkkk.
...n...
""", "selva": """
..kk.kk..
.kjjkjJk.
kjjkjkJJk
kk.kjk.kk
....n....
....n....
...nn....
...n.....
""", "savana": """
..kkkkk..
.ksssSSk.
kssssSSSk
.kkkkkkk.
...n.n...
....n....
....n....
""", "cacto": """
..kk...
..kckk.
k.kckck
ckkckck
kcccck.
.kkck..
..kck..
..kck..
""", "junco": """
..k....
..k..k.
k.k..k.
k.n..k.
n.n..n.
n.n..n.
""", "flor": """
.f.
fyf
.f.
.G.
""", "cogumelo": """
..kkk..
.krrrk.
krwrrRk
kkkkkkk
..kpk..
..kkk..
""", "morro": """
....kkkk....
..kkpppnkk..
.kpppppnnnk.
kppp.ppn.nnk
""", "montanha": """
.......k......
......kpk.....
.....kppnk....
....kpppnnk...
....kppnnnk...
...kpppknnnk..
..kppkp.nnnk..
..kppp.pnnnnk.
.kpp.kppnnnnk.
kppppppnnnnnnk
""", "montanha_nevada": """
.......k......
......kwk.....
.....kwwWk....
....kwwwWWk...
....kwkwnWk...
...kpppknnnk..
..kppkp.nnnk..
..kppp.pnnnnk.
.kpp.kppnnnnk.
kppppppnnnnnnk
""", "duna": """
...kkkk...
.kk....nn.
k........n
""", "onda": """
.bb...bb.
b..bbb..b
""", "barranco": """
..kkkkkkk..
..koooOOk..
.kkkkkkkkk.
.kooooOOOk.
kkkkkkkkkkk
kooooooOOOk
kooooooOOOk
""", "pedra": """
..kkk..
.kllLk.
klllLLk
kkkkkkk
""", "casa": """
....k....
...krk...
..krrRk..
.krrrRRk.
krrrrRRRk
.kppknnk.
.kppknnk.
.kkkkkkk.
""", "xis": """
rr.......rr
rrr.....rrr
.rrr...rrR.
..rrr.rrR..
...rrrrR...
....rrR....
...rrrrR...
..rrR.rrr..
.rrR...rrr.
rrR.....rrR
rR.......RR
""",
}
CASA = 16


def rgba(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def letras(texto, cores=CORES):
    """O desenho de um punhado de linhas de letras; ponto = nada."""
    linhas = texto.strip("\n").split("\n")
    larg = max(len(l) for l in linhas)
    im = Image.new("RGBA", (larg, len(linhas)))
    for y, l in enumerate(linhas):
        for x, c in enumerate(l):
            if c != ".":
                im.putpixel((x, y), rgba(cores[c]))
    return im


def sinais():
    folha = Image.new("RGBA", (CASA * len(SINAIS), CASA))
    for i, (nome, texto) in enumerate(SINAIS.items()):
        d = letras(texto)
        assert d.width <= CASA and d.height <= CASA, f"{nome} não cabe na casa: {d.size}"
        folha.alpha_composite(d, (i * CASA + (CASA - d.width) // 2, CASA - d.height))
    return folha


# ---------------------------------------------------------------- o item: um quarto do mapa, com duas beiras inteiras e duas rasgadas

def pedaco():
    it = Item("pedaco_de_mapa")
    papel = "#E8D3A2"
    it.placa([(3, 3), (26, 2), (28, 6), (25.4, 9), (28.6, 13), (26, 16.4), (29, 20), (26.4, 24), (28.4, 27.4), (23, 26), (19.4, 29.4), (15, 26.6), (11, 29.6), (7.6, 27), (4, 29)], papel, "liso", chanfro=1.0)
    for i in range(5, 27):                                                  # a moldura, dos dois lados que ficaram inteiros
        it.ponto(i, 5, "#7A5230" if i % 4 < 2 else "#C79A5A")
    for i in range(6, 27):
        it.ponto(5, i, "#7A5230" if i % 4 < 2 else "#C79A5A")
    agua = {8: 15, 9: 14, 10: 14, 11: 13, 12: 12, 13: 12, 14: 11, 15: 10, 16: 10, 17: 9, 18: 8, 19: 8}
    for y, ate in agua.items():                                             # um canto de mar, com a beira riscada
        for x in range(7, ate):
            it.ponto(x, y, "#6FA8B8" if (x + 2 * y) % 5 else "#A5CCD2")
        it.ponto(ate, y, "#4A2C18")
    for x in range(7, 15):
        it.ponto(x, 7, "#6FA8B8")
    it.ponto(15, 7, "#4A2C18")
    for x, y in ((19, 7), (22, 11), (8, 22), (13, 21)):                     # quatro árvores
        it.desenho(x, y, [".kk.", "kgGk", "kGGk", ".kk.", "..n."], {"k": "#3E3A20", "g": "#8FA653", "G": "#647D38", "n": "#6B4526"})
    for x, y in ((15, 25), (16, 24), (17, 22), (18, 21), (19, 19), (20, 18)):     # a trilha, que acaba num pedaço do X
        it.ponto(x, y, "#C8402C")
    for d in range(6):
        it.ponto(20 + d, 14 + d, "#A82A1E"), it.ponto(21 + d, 14 + d, "#E0573E")
        it.ponto(25 - d, 14 + d, "#A82A1E"), it.ponto(26 - d, 14 + d, "#E0573E")
    return it


# ---------------------------------------------------------------- o X no chão: seis riscos de unha, e a pena fincada no meio

def riscos():
    """Um X cavado com as unhas: dois riscos que acabam em pé de galo. 48 pontos de lado para quase dois blocos; de longe, ainda é um X."""
    r, n = random.Random(7), 48
    longe = [[99.0] * n for _ in range(n)]                                   # a que distância da beira de um risco (dentro = negativo)

    def risco(de, ate, grosso, fino, curva):
        dx, dy = ate[0] - de[0], ate[1] - de[1]
        comp = math.hypot(dx, dy)
        for k in range(121):
            q = k / 120
            f, g = curva * math.sin(math.pi * q), grosso + (fino - grosso) * q
            x, y = de[0] + dx * q - dy / comp * f, de[1] + dy * q + dx / comp * f
            for j in range(max(0, int(y) - 5), min(n, int(y) + 6)):
                for i in range(max(0, int(x) - 5), min(n, int(x) + 6)):
                    longe[j][i] = min(longe[j][i], math.hypot(i + 0.5 - x, j + 0.5 - y) - g)

    for ux, uy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
        ux, uy = ux * 0.7071, uy * 0.7071
        junta = 24 + ux * 11.7, 24 + uy * 11.7
        risco((24, 24), junta, 1.9, 1.8, r.uniform(-0.6, 0.6))
        for unha in (-1, 0, 1):
            c, lado = 22.5 * (0.93 if unha else 1), unha * 3.7
            risco(junta, (24 + ux * c - uy * lado, 24 + uy * c + ux * lado), 1.5, 0.25, unha * 0.5)
    im = Image.new("RGBA", (n, n))
    for j in range(n):
        for i in range(n):
            d = longe[j][i]
            if d < 0:
                im.putpixel((i, j), rgba("24150C" if d < -0.9 else "3A2415"))
            elif d < 1 and r.random() < 0.55 or d < 2.4 and r.random() < 0.05:  # a terra que saiu, em volta
                im.putpixel((i, j), rgba(r.choice(("8A6440", "9A7450", "7A5636"))))
    return im


PENA = """
......rr..
.....rRr..
....rrRr..
....rRrr..
...rrRr...
...rRrr...
..rrRr....
..wRrw....
..wRww....
.wwWw.....
.wWww.....
.wWw......
..W.......
..W.......
.W........
.W........
"""


# ---------------------------------------------------------------- o baú: de madeira velha, com a marca de um pé de galeto no fecho

def bau(p):
    tabua, ferro, latao, palha = "#8E6038", "#4E4A48", "#D9A63E", "#D8B45C"
    r = random.Random(3)

    def sujo(q, quanto):                                                    # ficou anos debaixo da terra: terra seca e musgo
        for lado in FACES:
            w, h = q.medida(lado)
            for _ in range(int(w * h * quanto)):
                x, y = r.randrange(w), r.randrange(h)
                q.ponto(lado, x, y, tom(r.choice(("#5E4630", "#6E5236", "#6F7F3E")), r.uniform(-0.12, 0.1)))

    def tabuas(q):
        for lado in LADOS:
            w, h = q.medida(lado)
            for y in range(3, h, 4):
                for x in range(w):
                    q.ponto(lado, x, y, tom(tabua, -0.32))
        for x in range(q.medida("cima")[0]):
            for z in range(3, q.medida("cima")[1], 4):
                q.ponto("cima", x, z, tom(tabua, -0.3))
    q = p.por(None, (-7, 0, -6), (14, 8, 12), "caixa", tabua, "madeira")
    if q:
        tabuas(q), sujo(q, 0.07)
        for x in range(1, 13):                                              # por dentro: escuro, com a palha do ninho
            for z in range(1, 11):
                q.ponto("cima", x, z, tom(palha, r.uniform(-0.45, -0.1)))
    for x in (-6, 4):
        q = p.por(None, (x, 0, -6), (2, 8, 12), f"cinta{x}", ferro, "metal", 0.3)
        if q:
            for z in range(1, 11):
                for a in range(2):
                    q.ponto("cima", a, z, None)
            for lado in ("frente", "tras"):
                q.ponto(lado, 0, 2, tom(ferro, 0.35)), q.ponto(lado, 1, 6, tom(ferro, 0.35))
    for i, (x, z, cor, g) in enumerate(((-3.5, -2, "#F4E8C8", 12), (1.5, 1, VERMELHO, -20), (-1, 2.4, OURO, 34))):       # o que se vê dentro: um rolo e duas penas
        if i == 0:
            q = p.por(None, (x, 7.4, z), (6, 2, 2), "rolo", cor, "liso", -0.1, (0, g, 0))
            if q:
                for lado in ("frente", "tras", "cima"):
                    q.coluna(lado, 3, VERMELHO)
        else:
            p.por(None, (x, 7.7, z), (5, 1, 1), f"pena{i}", cor, "pena", -0.2, (0, g, 8))
    p.osso("tampa", (0, 8, 6))
    a = p.por("tampa", (-7, 8, -6), (14, 3, 12), "tampa", tabua, "madeira", 0.05)
    b = p.por("tampa", (-7, 11, -4.5), (14, 2, 9), "tampa2", tabua, "madeira", 0.05)
    for q in (a, b):
        if q:
            tabuas(q), sujo(q, 0.12)
    if a:
        a.pintar(tom(tabua, -0.5), "madeira", "baixo")
    for x in (-6, 4):
        for i, (y, h, z, d) in enumerate(((8, 3, -6, 12), (11, 2, -4.5, 9))):
            q = p.por("tampa", (x, y, z), (2, h, d), f"arco{x}_{i}", ferro, "metal", 0.35)
            if q and i == 1:
                q.ponto("cima", 0, 2, tom(ferro, 0.35)), q.ponto("cima", 1, 6, tom(ferro, 0.35))
    q = p.por("tampa", (-2.5, 6, -7), (5, 5, 1), "fecho", latao, "metal", 0.0)
    if q:
        q.desenho("frente", 0, 0, ["k.k.k", "k.k.k", ".kkk.", "..k..", "..k.."], {"k": "#5A3A14"})


def gravar(im, nome):
    destino = RECURSOS / nome
    destino.parent.mkdir(parents=True, exist_ok=True)
    im.save(destino)
    return destino


def fazer_bau(quais="tudo"):
    p = Peca("bau_do_galeto", quais)
    bau(p)
    return p.m


def tudo():
    print(gravar(sinais(), "textures/gui/rasgado/sinais.png"), len(SINAIS), "sinais")
    pedaco().salvar()
    gravar(riscos(), "textures/misc/rasgado_xis.png")
    gravar(letras(PENA, {"r": "D8483A", "R": "8E2A1E", "w": "F6EEDC", "W": "B9A98C"}), "textures/misc/rasgado_pena.png")
    fazer_bau("parado").salvar_bloco("enfeite_do_mapa")
    fazer_bau("mexe").salvar("enfeite")
    fazer_bau().salvar_bloco("enfeite_do_mapa", "_inteiro")
    escrever(RECURSOS / "blockstates/bau_do_galeto.json", {"variants": {f"facing={l}": {"model": "galetocraft:block/enfeite_do_mapa/bau_do_galeto"} | ({"y": y} if y else {}) for l, y in GIROS}})
    escrever(RECURSOS / "models/item/bau_do_galeto.json", {"parent": "galetocraft:block/enfeite_do_mapa/bau_do_galeto_inteiro", "display": {
        "gui": {"rotation": [26, 212, 0], "translation": [0, -0.2, 0], "scale": [0.66] * 3}}})
    escrever(RECURSOS / "items/bau_do_galeto.json", {"model": {"type": "minecraft:model", "model": "galetocraft:item/bau_do_galeto"}})


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "--ver":
        f = sinais()
        fundo = Image.new("RGBA", f.size, rgba("E4CF9E"))
        fundo.alpha_composite(f)
        metade = f.width // 2
        folha = Image.new("RGB", (metade, 2 * CASA + 2), "white")
        folha.paste(fundo.crop((0, 0, metade, CASA)), (0, 0))
        folha.paste(fundo.crop((metade, 0, f.width, CASA)), (0, CASA + 2))
        partes = [folha.resize((folha.width * 6, folha.height * 6), Image.NEAREST)]
        for im, cor in ((pedaco().imagem(), "8B8B8B"), (riscos(), "7CA651"), (riscos(), "E0D0A0"), (letras(PENA, {"r": "D8483A", "R": "8E2A1E", "w": "F6EEDC", "W": "B9A98C"}), "7CA651")):
            q = Image.new("RGBA", im.size, rgba(cor))
            q.alpha_composite(im)
            partes.append(q.convert("RGB").resize((im.width * 7, im.height * 7), Image.NEAREST))
        caixa = Path(sys.argv[2]).with_name("_bau.png")
        partes += [ver_bloco(fazer_bau(), caixa, 9, ((0, -8), (32, -24))), ver_bloco(fazer_bau("parado"), caixa, 9, ((32, -40),))]
        caixa.unlink()
        w, x, y, alto, lugares = partes[0].width, 0, 0, 0, []
        for q in partes:
            if x and x + q.width > w:
                x, y, alto = 0, y + alto + 4, 0
            lugares.append((x, y))
            x, alto = x + q.width + 4, max(alto, q.height)
        saida = Image.new("RGB", (w, y + alto), "white")
        for q, onde in zip(partes, lugares):
            saida.paste(q, onde)
        saida.save(sys.argv[2])
    else:
        tudo()
