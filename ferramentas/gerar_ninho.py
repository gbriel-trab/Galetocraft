"""O ninho de choco e o ovo que se vê nele.

O ninho é um caixote de feira com palha dentro (as peças de arte_blocos.py e a palha trançada do ninho do mato). O ovo é um só, em
tons de cinza, com as pintas noutra folha: o jogo pinta as duas com as cores da casca do ovo gerador de cada espécie, que saem daqui
em galetocraft_dados/ovo_cores.json.

Saem daqui também a anilha (o item em três metais, o desenho pequeno das telas e o anel que vai no pé), a sombra de quem está dentro do
ovo contra a luz e o ovo na cestinha, que é como ele viaja na mão.

Uso: python3 ferramentas/gerar_ninho.py
"""
import json

from PIL import Image

import gerar_ovos
from arte_blocos import ATIVOS, Folha, Modelo, Tela, aplicar, giro, gravar, gravar_folhas, gravar_json, topo_cortado, tora, tufo, vara_lado, vezes
from gerar_roca import tranca
from itens import Item

DADOS = ATIVOS.parents[1] / "galetocraft_dados"


def ninho():
    m = Modelo(Folha("ninho_de_choco", 64, ("madeira", 4)), Folha("ninho_de_choco_recorte", 64), "galetocraft:block/ninho_de_choco")
    # quatro pés e, em cada lado, duas ripas com um vão entre elas
    for i, (x, z) in enumerate(((1.6, 1.6), (12.4, 1.6), (1.6, 12.4), (12.4, 12.4))):
        lado = tora(2, 7, 3 * i, 2 * i, -1)
        m.caixa((x, 0, z), (x + 2, 7, z + 2), {**{l: lado for l in ("north", "south", "west", "east")}, "up": topo_cortado(2, 2), "down": topo_cortado(2, 2)})
    for k in range(4):
        r = giro(0, 90 * k)
        for j, (y, torta) in enumerate(((1.7, 0), (4.9, 1.6 if k % 2 else -1.4))):
            d = aplicar(r, (0, 0, -6.6))
            larga = vara_lado(14, 2, 5 * k + 3 * j, 3 * j + k, j)
            m.solta((8 + d[0], y, 8 + d[2]), (14.2, 2.4, 0.8), {"north": larga, "south": vara_lado(14, 2, 2 * k, j, -2), "up": vara_lado(14, 1, k, j, 2),
                                                               "down": vara_lado(14, 1, k, j, -2), "west": topo_cortado(1, 2), "east": topo_cortado(1, 2)}, vezes(r, giro(0, 0, torta)))
            # um prego em cada ponta
            for lado in (-1, 1):
                e = aplicar(vezes(r, giro(0, 0, torta)), (5.9 * lado, 0, -0.55))
                m.solta((8 + d[0] + e[0], y + e[1], 8 + d[2] + e[2]), (0.8, 0.8, 0.3), {"north": Tela(1, 1).liso("madeira", 0)}, r)
    # a palha: o fundo e a roda, em oito gomos
    m.placa((8, 2.6, 8), 12, 12, tranca(12, 12, 2, -1), deitada=True)
    for k in range(8):
        r = giro(0, 45 * k)
        d = aplicar(r, (0, 0, -4.5))
        alto = 3.4 + 0.5 * (k % 2)
        faces = {"north": tranca(5, 4, 3 * k), "south": tranca(5, 4, 3 * k + 7, -1), "up": tranca(5, 3, 5 * k, 1), "west": tranca(3, 4, k), "east": tranca(3, 4, k + 4)}
        m.solta((8 + d[0], 2.2 + alto / 2, 8 + d[2]), (4.6, alto, 2.6), faces, vezes(r, giro(-10)))
    for k in range(8):
        lado = 45 * k + 22
        r = giro(0, -lado)
        d = aplicar(r, (0, 0, -5.6))
        t = tufo().recorte(1 + k % 3, 2, 8, 6)
        m.palha((8 + d[0], 6.2, 8 + d[2]), 7, 5, t if k % 2 else t.espelho(), vezes(r, giro(-44 - 8 * (k % 2))))
    # e a que sai pelo vão das ripas
    for x, lado in ((4.6, 0), (10.6, 0), (6.2, 180), (11.2, 90), (5, 270)):
        r = giro(0, lado)
        d = aplicar(r, (x - 8, 0, -7.2))
        m.palha((8 + d[0], 3.0, 8 + d[2]), 4, 4, tufo().recorte(2, 3, 5, 5), vezes(r, giro(-62)))
    return m


# ---------------------------------------------------------------- o ovo

# (largura, altura, fundura, u, v): de baixo para cima; as mesmas caixas estão em NinhoRenderer
CAIXAS = ((4, 1, 4, 0, 11), (6, 5, 6, 0, 0), (5, 2, 5, 0, 16), (3, 1, 3, 0, 23))
PINTAS = ((2, 3), (3, 3), (2, 4), (5, 1), (8, 3), (8, 4), (9, 4), (12, 2), (11, 1), (14, 4), (15, 3), (17, 1), (17, 0), (19, 3), (20, 4), (22, 1), (6, 4), (13, 0), (23, 3))
RACHAS = ((0, 3), (1, 2), (2, 3), (3, 3), (4, 2), (5, 1), (6, 2), (7, 3), (8, 3), (9, 2), (10, 1), (11, 2), (12, 3), (13, 2), (14, 2), (15, 3), (16, 2), (17, 1), (18, 2), (19, 3), (20, 3),
          (21, 2), (22, 1), (23, 2), (4, 1), (9, 3), (9, 4), (15, 1), (15, 0), (20, 4), (3, 4), (12, 4))


def ovo():
    base, pintas, racha = (Image.new("RGBA", (32, 32)) for _ in range(3))
    for n, (l, a, f, u, v) in enumerate(CAIXAS):
        for x in range(f, f + l):  # em cima e embaixo
            for y in range(f):
                base.putpixel((u + x, v + y), (255, 255, 255, 255))
                base.putpixel((u + x + l, v + y), (150, 146, 156, 255))
        for x in range(2 * (l + f)):
            for y in range(a):
                tom = {0: 178, 1: (250, 244, 236, 222, 200)[y] if a == 5 else 0, 2: (255, 252)[y % 2], 3: 255}[n]
                if (x * 7 + y * 5) % 11 == 0:
                    tom -= 9
                base.putpixel((u + x, v + f + y), (tom, tom, min(255, tom + 2), 255))
    l, a, f, u, v = CAIXAS[1]
    for x, y in PINTAS:
        pintas.putpixel((u + x, v + f + y), (255, 255, 255, 255))
    for x, y in RACHAS:
        racha.putpixel((u + x, v + f + y), (38, 24, 20, 255))
    l, a, f, u, v = CAIXAS[2]
    for x, y in ((1, 0), (2, 0), (5, 1), (9, 0), (10, 1), (14, 0), (17, 1), (18, 0)):
        pintas.putpixel((u + x, v + f + y), (255, 255, 255, 255))
    for x, y in ((3, 1), (4, 0), (9, 1), (10, 0), (15, 1), (15, 0)):
        racha.putpixel((u + x, v + f + y), (38, 24, 20, 255))
    return {"ovo": base, "ovo_pintas": pintas, "ovo_racha": racha}


# quem está lá dentro, encolhido, contra a luz: duas poses, nas quatro faces da caixa do meio
SOMBRAS = (("...##.", "...###", "#.###.", "#####.", ".###.."), ("......", "...##.", "#.####", "#####.", ".###.."))


def sombras():
    saida = {}
    l, a, f, u, v = CAIXAS[1]
    for n, pose in enumerate(SOMBRAS):
        im = Image.new("RGBA", (32, 32))
        for lado in range(4):
            for y, linha in enumerate(pose):
                for x, c in enumerate(linha if lado % 2 == 0 else linha[::-1]):
                    if c == "#":
                        im.putpixel((u + 6 * lado + x, v + f + y), (96, 40, 22, 255))
        saida[f"ovo_sombra_{n + 1}"] = im
    return saida


# ---------------------------------------------------------------- a anilha

METAIS = {"cobre": "#D9774A", "ferro": "#C9D0D6", "ouro": "#F2BE2E"}


def anilha(metal, cor):
    """O anel deitado, visto de cima: a borda de trás, a faixa da frente e a plaquinha do criador."""
    i = Item(f"anilha_de_{metal}")
    i.cano([(5.5, 14), (8, 9.5), (16, 7.5), (24, 9.5), (26.5, 14)], 2.0, cor, "metal")
    i.telha(16, 18.5, 23, 9, cor, "metal", corte=None)
    i.cano([(5.5, 14), (8, 17.5), (16, 19), (24, 17.5), (26.5, 14)], 1.7, cor, "metal")
    i.placa([(11.5, 18.5), (20.5, 18.5), (20.5, 25), (11.5, 25)], cor, "metal", chanfro=1.2, inclina=(0, 0.15))
    for x, y in ((14, 21), (16, 21), (18, 21), (15, 22), (17, 22)):
        i.ponto(x, y, "#3A2A20")
    return i


def anilha_pequena():
    """12 × 12, em tons de branco: a tela a pinta com a cor do metal."""
    im = Image.new("RGBA", (12, 12))
    for y, linha in enumerate(("............", "...777777...", "..79999997..", ".7964444697.", ".7944444497.", ".7996444997.", ".7899999986.", ".7888888886.", "..68888886..",
                               "...666666...", "............", "............")):
        for x, c in enumerate(linha):
            if c.isdigit():
                k = {"4": 60, "6": 140, "7": 176, "8": 214, "9": 255}[c]
                im.putpixel((x, y), (k, k, k, 255))
    return im


def anilha_no_pe():
    """A caixa 4 × 2 × 4 do anel, em branco: o brilho corre pela borda de cima."""
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(6):
            if y >= 4 or 4 <= x < 12:
                k = (255 if x % 4 < 2 else 236) if y == 4 else 190 + 14 * (x % 2) if y == 5 else 226
                im.putpixel((x, y), (k, k, k, 255))
    return im


# ---------------------------------------------------------------- o ovo na cestinha

def cestinha():
    """O que vai por cima do ovo gerador: a cesta de palha com a alça."""
    i = Item("ovo/cesta")
    i.cano([(4, 21), (5.5, 9), (16, 3), (26.5, 9), (28, 21)], 1.3, "#A8752F", "palha")
    i.telha(16, 25.2, 23, 10.5, "#C79A4B", "palha", boca=1.0, barriga=0.12)
    i.cano([(4.4, 20.6), (16, 22), (27.6, 20.6)], 1.7, "#DDB768", "palha")
    for x, y in ((7, 18), (10, 19), (23, 18), (21, 19)):
        i.linha(x, y, x + (1 if x < 16 else -1), y - 2, "#EACB60")
    return i


def itens_do_ovo():
    """Um modelo por espécie, com a casca dela dentro da cesta."""
    ids = [f.__name__ for f in gerar_ovos.ESPECIES]
    for e in ids:
        ovo = Image.open(ATIVOS / f"textures/item/{e}_spawn_egg.png").convert("RGBA").resize((26, 26), Image.NEAREST)
        dentro = Image.new("RGBA", (32, 32))
        dentro.paste(ovo, (3, 0))
        gravar(dentro, ATIVOS / f"textures/item/ovo/{e}.png")
        gravar_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/ovo/{e}", "layer1": "galetocraft:item/ovo/cesta"}},
                    ATIVOS / f"models/item/ovo/{e}.json")
    modelo = lambda e: {"type": "minecraft:model", "model": f"galetocraft:item/ovo/{e}"}
    gravar_json({"model": {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
                           "cases": [{"when": e, "model": modelo(e)} for e in ids], "fallback": modelo("faiscoco")}}, ATIVOS / "items/ovo_de_galeto.json")


class SoCores(gerar_ovos.Ovo):
    """O ovo gerador que só diz de que cores é: a casca e a primeira estampa que se vê bem nela."""

    def __init__(self, nome):
        super().__init__(nome)
        self.cores = []

    def casca(self, cor, *a, **k):
        self.cores.insert(0, cor)
        return super().casca(cor, *a, **k)

    def estampa(self, cor, *a, **k):
        if hasattr(self, "tons"):
            self.cores.append(cor)
        return super().estampa(cor, *a, **k)


def cores():
    saida = {}
    for f in gerar_ovos.ESPECIES:
        i = SoCores(f.__name__)
        f(i)
        tons = [tuple(int(c[k:k + 2], 16) for k in (1, 3, 5)) for c in i.cores]
        longe = lambda c: sum(abs(a - b) for a, b in zip(c, tons[0]))
        pintas = next((c for c in tons[1:] if longe(c) > 150), max(tons[1:], key=longe, default=tons[0]))
        if longe(pintas) < 60:  # sem estampa: a própria casca, mais escura
            pintas = tuple(int(c * 0.6) for c in tons[0])
        saida[f.__name__] = ["%02X%02X%02X" % c for c in (tons[0], pintas)]
    return saida


if __name__ == "__main__":
    m = ninho()
    gravar_json({"parent": "minecraft:block/block", **m.json()}, ATIVOS / "models/block/ninho_de_choco.json")
    gravar_folhas(m)
    gravar_json({"variants": {"": [{"model": "galetocraft:block/ninho_de_choco"}]}}, ATIVOS / "blockstates/ninho_de_choco.json")
    gravar_json({"model": {"type": "minecraft:model", "model": "galetocraft:block/ninho_de_choco"}}, ATIVOS / "items/ninho_de_choco.json")
    for nome, im in {**ovo(), **sombras(), "anilha": anilha_no_pe()}.items():
        gravar(im, ATIVOS / f"textures/entity/{nome}.png")
    linhas = ",\n".join(f"\t{json.dumps(k)}: {json.dumps(v)}" for k, v in cores().items())
    (DADOS / "ovo_cores.json").write_text("{\n" + linhas + "\n}\n", encoding="utf-8")
    for metal, cor in METAIS.items():
        anilha(metal, cor).salvar()
    gravar(anilha_pequena(), ATIVOS / "textures/gui/sprites/bando/anilha.png")
    cestinha().salvar(mao=None)
    itens_do_ovo()
    print("ninho de choco desenhado")
